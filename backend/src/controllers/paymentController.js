/**
 * Payment Controller
 * Razorpay order creation, signature verification, webhook and payment history.
 * Manual UPI screenshot submission and admin approval are not supported.
 */

const Payment = require('../models/Payment');
const Booking = require('../models/Booking');
const Notification = require('../models/Notification');
const ActivityLog = require('../models/ActivityLog');
const gateway = require('../services/paymentGateway');
const { NotFoundError, ForbiddenError, BadRequestError, ConflictError, ServiceUnavailableError } = require('../utils/errors');

const PAYMENT_POPULATE = [
  { path: 'booking', select: 'bookingId checkInDate checkOutDate status' },
  { path: 'customer', select: 'fullName phone email' },
  { path: 'lodge', select: 'name contact' },
];

/**
 * Get user's payments
 */
const getMyPayments = async (req, res) => {
  const { status, page = 1, limit = 20 } = req.query;

  const query = { customer: req.user._id };
  if (status) query.status = status;

  const payments = await Payment.find(query)
    .populate('booking', 'bookingId checkInDate checkOutDate status')
    .populate('lodge', 'name')
    .sort({ createdAt: -1 })
    .skip((page - 1) * limit)
    .limit(parseInt(limit));

  const total = await Payment.countDocuments(query);

  res.json({
    success: true,
    data: {
      payments,
      pagination: {
        page: parseInt(page),
        limit: parseInt(limit),
        total,
        pages: Math.ceil(total / limit),
      },
    },
  });
};

/**
 * Get all payments with gateway details (admin, read-only)
 */
const getAdminPayments = async (req, res) => {
  const { page = 1, limit = 20, status, lodgeId, startDate, endDate } = req.query;

  const query = {};
  if (status) query.status = status;
  if (lodgeId) query.lodge = lodgeId;
  if (startDate || endDate) {
    query.createdAt = {};
    if (startDate) query.createdAt.$gte = new Date(startDate);
    if (endDate) query.createdAt.$lte = new Date(endDate);
  }

  const payments = await Payment.find(query)
    .populate(PAYMENT_POPULATE)
    .sort({ createdAt: -1 })
    .skip((page - 1) * parseInt(limit))
    .limit(parseInt(limit));

  const total = await Payment.countDocuments(query);

  res.json({
    success: true,
    data: {
      payments,
      pagination: {
        page: parseInt(page),
        limit: parseInt(limit),
        total,
        pages: Math.ceil(total / parseInt(limit)),
      },
    },
  });
};

/**
 * Get payment by ID
 */
const getPaymentById = async (req, res) => {
  const { id } = req.params;

  const payment = await Payment.findById(id)
    .populate('booking', 'bookingId checkInDate checkOutDate status customer lodge roomCategory')
    .populate('customer', 'fullName phone email')
    .populate('lodge', 'name contact');

  if (!payment) {
    throw new NotFoundError('Payment not found');
  }

  const user = req.user;
  if (user.role === 'customer' && payment.customer._id.toString() !== user._id.toString()) {
    throw new ForbiddenError('Access denied');
  }
  if (user.role === 'lodge_owner') {
    const lodge = await require('../models/Lodge').findById(payment.lodge._id);
    if (!lodge || lodge.owner.toString() !== user._id.toString()) {
      throw new ForbiddenError('Access denied');
    }
  }

  res.json({
    success: true,
    data: { payment },
  });
};

/**
 * Get payment by booking ID
 */
const getPaymentByBooking = async (req, res) => {
  const { bookingId } = req.params;

  const booking = await Booking.findById(bookingId);
  if (!booking) {
    throw new NotFoundError('Booking not found');
  }

  const user = req.user;
  if (user.role === 'customer' && booking.customer.toString() !== user._id.toString()) {
    throw new ForbiddenError('Access denied');
  }
  if (user.role === 'lodge_owner') {
    const lodge = await require('../models/Lodge').findById(booking.lodge);
    if (!lodge || lodge.owner.toString() !== user._id.toString()) {
      throw new ForbiddenError('Access denied');
    }
  }

  if (!booking.payment) {
    throw new NotFoundError('No payment found for this booking');
  }

  const payment = await Payment.findById(booking.payment)
    .populate('booking', 'bookingId checkInDate checkOutDate status')
    .populate('lodge', 'name');

  res.json({
    success: true,
    data: { payment },
  });
};

/**
 * Get payment statistics (admin)
 */
const getPaymentStats = async (req, res) => {
  const { startDate, endDate, lodgeId } = req.query;

  const filters = {};
  if (lodgeId) filters.lodge = lodgeId;
  if (startDate || endDate) {
    filters.startDate = startDate;
    filters.endDate = endDate;
  }

  const stats = await Payment.getStatistics(filters);

  const totals = await Payment.aggregate([
    { $match: { status: { $in: ['verified', 'refunded'] } } },
    {
      $group: {
        _id: null,
        totalVerified: { $sum: { $cond: [{ $eq: ['$status', 'verified'] }, '$amount', 0] } },
        totalRefunded: { $sum: { $cond: [{ $eq: ['$status', 'refunded'] }, '$amount', 0] } },
        verifiedCount: { $sum: { $cond: [{ $eq: ['$status', 'verified'] }, 1, 0] } },
        refundedCount: { $sum: { $cond: [{ $eq: ['$status', 'refunded'] }, 1, 0] } },
      },
    },
  ]);

  res.json({
    success: true,
    data: {
      byStatus: stats,
      totals: totals[0] || {
        totalVerified: 0,
        totalRefunded: 0,
        verifiedCount: 0,
        refundedCount: 0,
      },
    },
  });
};

/**
 * Load a booking the signed-in customer owns, with its payment.
 */
const loadCustomerBooking = async (bookingId, user) => {
  const booking = await Booking.findById(bookingId);
  if (!booking) {
    throw new NotFoundError('Booking not found');
  }
  if (user.role === 'customer' && booking.customer.toString() !== user._id.toString()) {
    throw new ForbiddenError('Access denied');
  }
  if (!booking.payment) {
    throw new NotFoundError('No payment found for this booking');
  }
  const payment = await Payment.findById(booking.payment);
  if (!payment) {
    throw new NotFoundError('No payment found for this booking');
  }
  return { booking, payment };
};

/**
 * Create a gateway order for the advance amount.
 * POST /api/payments/booking/:bookingId/gateway-order
 */
const createGatewayOrder = async (req, res) => {
  if (!gateway.isEnabled()) {
    throw new ServiceUnavailableError('Payment gateway is not configured yet');
  }

  const { booking, payment } = await loadCustomerBooking(req.params.bookingId, req.user);

  if (payment.status === 'verified') {
    throw new ConflictError('Payment for this booking is already complete');
  }
  if (booking.status !== 'pending_payment') {
    throw new BadRequestError('Booking is no longer pending payment');
  }
  if (booking.expiresAt && new Date(booking.expiresAt).getTime() <= Date.now()) {
    throw new BadRequestError('This booking has expired because the advance payment was not completed within 10 minutes. Please book again.');
  }

  const advanceAmount = booking.pricing?.advanceAmount || 0;
  if (advanceAmount <= 0) {
    throw new BadRequestError('Advance amount is not set for this booking');
  }

  // Razorpay takes paise.
  const order = await gateway.createOrder({
    amount: advanceAmount * 100,
    currency: 'INR',
    receipt: booking.bookingId,
    notes: {
      bookingId: booking.bookingId,
      paymentId: payment.paymentId,
    },
  });

  payment.gateway = {
    provider: 'razorpay',
    orderId: order.id,
    status: 'created',
  };
  await payment.save();

  const { keyId } = gateway.getConfig();

  res.status(201).json({
    success: true,
    message: 'Payment order created',
    data: {
      provider: 'razorpay',
      keyId,
      orderId: order.id,
      amount: order.amount,
      advanceAmount,
      currency: order.currency || 'INR',
      bookingId: booking.bookingId,
      prefill: {
        name: req.user.fullName,
        contact: req.user.phone,
      },
    },
  });
};

/**
 * Confirm a payment after the checkout returns a signed result.
 * POST /api/payments/gateway/verify
 */
const verifyGatewayPayment = async (req, res) => {
  const orderId = req.body.razorpay_order_id || req.body.orderId;
  const paymentId = req.body.razorpay_payment_id || req.body.paymentId;
  const signature = req.body.razorpay_signature || req.body.signature;

  if (!orderId || !paymentId || !signature) {
    throw new BadRequestError('orderId, paymentId and signature are required');
  }

  const payment = await Payment.findOne({ 'gateway.orderId': orderId });
  if (!payment) {
    throw new NotFoundError('Payment not found for this order');
  }
  if (req.user.role === 'customer' && payment.customer.toString() !== req.user._id.toString()) {
    throw new ForbiddenError('Access denied');
  }

  if (!gateway.verifyPaymentSignature({ orderId, paymentId, signature })) {
    payment.gateway = {
      ...(payment.gateway || {}),
      status: 'failed',
      failureReason: 'Signature check failed',
    };
    await payment.save();
    throw new BadRequestError('Payment could not be verified');
  }

  await payment.markPaidByGateway(paymentId, 'captured');

  const booking = await Booking.findById(payment.booking).select('bookingId status');

  await ActivityLog.logPayment(req.user, payment, 'gateway_verified', { ip: req.ip });

  res.json({
    success: true,
    message: 'Payment confirmed',
    data: {
      paymentStatus: payment.status,
      booking: booking ? { bookingId: booking.bookingId, status: booking.status } : null,
    },
  });
};

/**
 * Payment state the app can poll after the checkout closes.
 * GET /api/payments/booking/:bookingId/status
 */
const getGatewayStatus = async (req, res) => {
  const { booking, payment } = await loadCustomerBooking(req.params.bookingId, req.user);

  res.json({
    success: true,
    data: {
      paymentStatus: payment.status,
      gatewayStatus: payment.gateway?.status || null,
      failureReason: payment.gateway?.failureReason || null,
      advanceAmount: booking.pricing?.advanceAmount || 0,
      bookingStatus: booking.status,
      paid: payment.status === 'verified',
    },
  });
};

/**
 * Razorpay webhook: the gateway tells us the final state of a payment.
 * POST /api/payments/webhook/razorpay  (no login, raw body, signature checked)
 */
const gatewayWebhook = async (req, res) => {
  const signature = req.headers['x-razorpay-signature'];
  const rawBody = Buffer.isBuffer(req.body) ? req.body : null;

  if (!rawBody || !signature || !gateway.verifyWebhookSignature(rawBody, signature)) {
    return res.status(400).json({ success: false, message: 'Invalid webhook signature' });
  }

  let event;
  try {
    event = JSON.parse(rawBody.toString('utf8'));
  } catch (err) {
    return res.status(400).json({ success: false, message: 'Invalid webhook body' });
  }

  const entity = event?.payload?.payment?.entity || event?.payload?.order?.entity || {};
  const orderId = entity.order_id || entity.id;
  if (!orderId) {
    return res.json({ success: true, message: 'Ignored: no order reference' });
  }

  const payment = await Payment.findOne({ 'gateway.orderId': orderId });
  if (!payment) {
    return res.json({ success: true, message: 'Ignored: unknown order' });
  }

  if (event.event === 'payment.captured' || event.event === 'order.paid') {
    const wasVerified = payment.status === 'verified';
    await payment.markPaidByGateway(entity.id, 'captured');
    if (!wasVerified) {
      await Notification.createNotification({
        user: payment.customer,
        type: 'payment_verified',
        title: 'Payment Confirmed',
        message: `Your advance payment of ₹${payment.amount} is confirmed. Your booking is now confirmed.`,
        relatedEntity: { entityType: 'payment', entityId: payment._id },
        actionUrl: '/bookings',
        actionText: 'View Booking',
        priority: 'high',
      }).catch(() => {});
    }
  } else if (event.event === 'payment.failed') {
    await payment.markFailedByGateway(entity.id, entity.error_description || 'Payment failed');
  }

  return res.json({ success: true, message: 'Webhook processed' });
};

module.exports = {
  getMyPayments,
  getAdminPayments,
  getPaymentById,
  getPaymentByBooking,
  createGatewayOrder,
  verifyGatewayPayment,
  getGatewayStatus,
  gatewayWebhook,
  getPaymentStats,
};
