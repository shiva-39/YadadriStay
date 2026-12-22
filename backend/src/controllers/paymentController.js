/**
 * Payment Controller
 * Handles payment submission, verification, and management
 */

const Payment = require('../models/Payment');
const Booking = require('../models/Booking');
const RoomInventory = require('../models/RoomInventory');
const Settlement = require('../models/Settlement');
const Notification = require('../models/Notification');
const ActivityLog = require('../models/ActivityLog');
const { getFileUrl, getFileIdentifier, isCloudinaryConfigured } = require('../middleware/upload');
const gateway = require('../services/paymentGateway');
const { NotFoundError, ForbiddenError, BadRequestError, ConflictError, ServiceUnavailableError } = require('../utils/errors');

/**
 * Submit payment evidence
 */
const submitPayment = async (req, res) => {
  const customer = req.user;
  const { bookingId, upi, transactionId } = req.body;

  // Parse upi if it's a JSON string (from multipart/form-data)
  const parsedUpi = typeof upi === 'string' ? JSON.parse(upi) : (upi || {});

  // Support both formats: transactionId at root level (Android app) or upi.transactionRef (web)
  const transactionRef = transactionId || parsedUpi.transactionRef;

  if (!req.file) {
    throw new BadRequestError('Payment screenshot is required');
  }

  // Verify booking ownership
  const booking = await Booking.findOne({ _id: bookingId, customer: customer._id });
  if (!booking) {
    throw new NotFoundError('Booking not found');
  }

  // Check if payment already exists and has been submitted
  if (booking.payment) {
    const existingPayment = await Payment.findById(booking.payment);
    // Allow submission if payment is still awaiting_payment (customer hasn't submitted screenshot yet)
    // Block if already submitted, pending verification, or verified
    if (existingPayment && !['awaiting_payment', 'rejected'].includes(existingPayment.status)) {
      throw new ConflictError('Payment already submitted for this booking');
    }
  }

  // Check if booking is still valid
  if (booking.status !== 'pending_payment') {
    throw new BadRequestError('Booking is no longer pending payment');
  }

  // Check for duplicate transaction reference
  const isDuplicate = await Payment.isDuplicateTransactionRef(transactionRef);
  if (isDuplicate) {
    throw new ConflictError('Transaction reference already used');
  }

  // Get file URL and identifier (works for both Cloudinary and local storage)
  const screenshotUrl = getFileUrl(req.file);
  const screenshotPublicId = getFileIdentifier(req.file);
  const useCloudinary = isCloudinaryConfigured();

  if (!screenshotUrl) {
    throw new BadRequestError('Failed to process uploaded file');
  }

  // Payee UPI ID: platform setting first, then the submitted value, then the platform default.
  const isPlaceholderVpa = (value) => !value || /^yourbusiness@upi$/i.test(String(value).trim());
  let payeeVpa = parsedUpi.vpa;
  if (isPlaceholderVpa(payeeVpa)) {
    const upiSettings = await require('../models/AdminSettings').getSection('upi');
    payeeVpa = isPlaceholderVpa(upiSettings.vpa) ? '' : upiSettings.vpa;
  }
  if (!payeeVpa) {
    const lodge = await require('../models/Lodge').findById(booking.lodge);
    const owner = lodge ? await require('../models/LodgeOwner').findById(lodge.owner).select('upiId') : null;
    payeeVpa = (owner && owner.upiId ? owner.upiId : '').trim();
  }
  if (!payeeVpa) {
    const envVpa = (process.env.UPI_VPA || '').trim();
    payeeVpa = isPlaceholderVpa(envVpa) ? 'yadadristay@upi' : envVpa;
  }

  // Check if there's an existing payment in awaiting_payment status
  let payment;
  if (booking.payment) {
    const existingPayment = await Payment.findById(booking.payment);
    if (existingPayment && existingPayment.status === 'awaiting_payment') {
      // Update existing payment with screenshot and UPI details
      payment = existingPayment;
      payment.screenshot = {
        url: screenshotUrl,
        publicId: screenshotPublicId,
        uploadedAt: new Date(),
        fileSize: req.file.size,
        mimeType: req.file.mimetype,
        storageType: useCloudinary ? 'cloudinary' : 'local',
      };
      payment.upi = {
        vpa: payeeVpa,
        transactionRef: transactionRef,
        transactionDate: parsedUpi.transactionDate ? new Date(parsedUpi.transactionDate) : new Date(),
        payerName: parsedUpi.payerName,
        payerVPA: parsedUpi.payerVPA,
        bankReference: parsedUpi.bankReference,
      };
      payment.status = 'payment_submitted';
      await payment.save();
    }
  }

  // If no existing payment to update, create new one
  if (!payment) {
    payment = await Payment.create({
      booking: bookingId,
      customer: customer._id,
      lodge: booking.lodge,
      amount: booking.pricing.advanceAmount,
      upi: {
        vpa: payeeVpa,
        transactionRef: transactionRef,
        transactionDate: parsedUpi.transactionDate ? new Date(parsedUpi.transactionDate) : new Date(),
        payerName: parsedUpi.payerName,
        payerVPA: parsedUpi.payerVPA,
        bankReference: parsedUpi.bankReference,
      },
      screenshot: {
        url: screenshotUrl,
        publicId: screenshotPublicId,
        uploadedAt: new Date(),
        fileSize: req.file.size,
        mimeType: req.file.mimetype,
        storageType: useCloudinary ? 'cloudinary' : 'local',
      },
      status: 'payment_submitted',
    });
  }

  // Update booking status
  booking.status = 'pending_verification';
  booking.payment = payment._id;
  await booking.save();

  // Submit evidence (sets status to pending_verification and sets expiry)
  await payment.submitEvidence(
    screenshotUrl,
    screenshotPublicId,
    transactionRef,
    {
      transactionDate: parsedUpi.transactionDate ? new Date(parsedUpi.transactionDate) : new Date(),
      payerName: parsedUpi.payerName,
      payerVPA: parsedUpi.payerVPA,
      bankReference: parsedUpi.bankReference,
    }
  );

  // Booking, lodge and room details for a clear notification message
  const lodge = await require('../models/Lodge').findById(booking.lodge).select('name owner');
  const roomCategory = await require('../models/RoomCategory').findById(booking.roomCategory).select('name');
  const customerName = customer.fullName || 'A customer';
  const lodgeName = lodge ? lodge.name : 'the lodge';
  const roomName = roomCategory ? roomCategory.name : 'a room';

  // Notify admins
  const admins = await require('../models/User').find({ role: 'super_admin', isActive: true });
  for (const admin of admins) {
    await Notification.createNotification({
      user: admin._id,
      type: 'payment_pending',
      title: 'New Payment Submitted',
      message: `Payment ${payment.paymentId} for booking ${booking.bookingId} (${customerName}, ${roomName} at ${lodgeName}) requires verification.`,
      relatedEntity: { entityType: 'payment', entityId: payment._id },
      actionUrl: `/admin/payments/${payment._id}`,
      actionText: 'Verify',
      priority: 'high',
    });
  }

  // Notify lodge owner
  if (lodge) {
    await Notification.createNotification({
      user: lodge.owner,
      type: 'payment_received',
      title: 'Payment Submitted',
      message: `${customerName} submitted payment for booking ${booking.bookingId} (${roomName}). Awaiting verification.`,
      relatedEntity: { entityType: 'payment', entityId: payment._id },
      actionUrl: '/bookings',
      actionText: 'View Bookings',
      priority: 'normal',
    });
  }

  // Log activity
  await ActivityLog.logPayment(customer, payment, 'submit', { ip: req.ip });

  res.status(201).json({
    success: true,
    message: 'Payment submitted successfully. Awaiting admin verification.',
    data: { payment },
  });
};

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
 * Get payment by ID
 */
const getPaymentById = async (req, res) => {
  const { id } = req.params;

  const payment = await Payment.findById(id)
    .populate('booking', 'bookingId checkInDate checkOutDate status customer lodge roomCategory')
    .populate('customer', 'fullName phone email')
    .populate('lodge', 'name contact')
    .populate('verification.verifiedBy', 'fullName');

  if (!payment) {
    throw new NotFoundError('Payment not found');
  }

  // Check access
  const user = req.user;
  if (user.role === 'customer' && payment.customer._id.toString() !== user._id.toString()) {
    throw new ForbiddenError('Access denied');
  }
  if (user.role === 'lodge_owner') {
    const lodge = await require('../models/Lodge').findById(payment.lodge._id);
    if (lodge.owner.toString() !== user._id.toString()) {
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

  // Check access
  const user = req.user;
  if (user.role === 'customer' && booking.customer.toString() !== user._id.toString()) {
    throw new ForbiddenError('Access denied');
  }
  if (user.role === 'lodge_owner') {
    const lodge = await require('../models.Lodge').findById(booking.lodge);
    if (lodge.owner.toString() !== user._id.toString()) {
      throw new ForbiddenError('Access denied');
    }
  }

  if (!booking.payment) {
    throw new NotFoundError('No payment found for this booking');
  }

  const payment = await Payment.findById(booking.payment)
    .populate('booking', 'bookingId checkInDate checkOutDate status')
    .populate('lodge', 'name')
    .populate('verification.verifiedBy', 'fullName');

  res.json({
    success: true,
    data: { payment },
  });
};

/**
 * Get pending payment verifications (admin)
 */
const getPendingVerifications = async (req, res) => {
  const { page = 1, limit = 20, lodgeId, startDate, endDate } = req.query;

  const filters = {};
  if (lodgeId) filters.lodge = lodgeId;
  if (startDate || endDate) {
    filters.submittedAt = {};
    if (startDate) filters.submittedAt.$gte = new Date(startDate);
    if (endDate) filters.submittedAt.$lte = new Date(endDate);
  }

  const payments = await Payment.getPendingVerifications(filters);

  // Manual pagination since getPendingVerifications returns array
  const start = (page - 1) * limit;
  const end = start + parseInt(limit);
  const paginated = payments.slice(start, end);

  res.json({
    success: true,
    data: {
      payments: paginated,
      pagination: {
        page: parseInt(page),
        limit: parseInt(limit),
        total: payments.length,
        pages: Math.ceil(payments.length / limit),
      },
    },
  });
};

/**
 * Verify or reject payment (admin)
 */
const verifyPayment = async (req, res) => {
  const { id } = req.params;
  const { action, notes, rejectionReason } = req.body;

  const payment = await Payment.findById(id);
  if (!payment) {
    throw new NotFoundError('Payment not found');
  }

  if (!payment.canBeVerified) {
    throw new BadRequestError('Payment cannot be verified in current state');
  }

  let updatedPayment;
  if (action === 'approve') {
    updatedPayment = await payment.verify(req.user._id, notes || '');
  } else if (action === 'reject') {
    if (!rejectionReason) {
      throw new BadRequestError('Rejection reason is required');
    }
    updatedPayment = await payment.reject(req.user._id, rejectionReason);
  } else {
    throw new BadRequestError('Invalid action. Must be approve or reject');
  }

  // Notify customer
  const booking = await Booking.findById(payment.booking)
    .populate('lodge', 'name')
    .populate('roomCategory', 'name')
    .populate('customer', 'fullName')
    .select('bookingId lodge roomCategory customer');
  const bookingCode = (booking && booking.bookingId) || String(payment.booking);
  const roomName = booking && booking.roomCategory ? booking.roomCategory.name : '';
  const lodgeName = booking && booking.lodge ? booking.lodge.name : '';
  const customerName = booking && booking.customer ? booking.customer.fullName : '';
  const stayLabel = [lodgeName, roomName].filter(Boolean).join(' - ');
  await Notification.createNotification({
    user: payment.customer,
    type: action === 'approve' ? 'payment_verified' : 'payment_rejected',
    title: action === 'approve' ? 'Payment Verified' : 'Payment Rejected',
    message: action === 'approve'
      ? `Your payment for booking ${bookingCode}${stayLabel ? ` (${stayLabel})` : ''} has been verified. Your booking is now confirmed!`
      : `Your payment for booking ${bookingCode} was rejected. Reason: ${rejectionReason}`,
    relatedEntity: { entityType: 'payment', entityId: payment._id },
    actionUrl: `/bookings`,
    actionText: 'View Booking',
    priority: 'high',
  });

  // Notify lodge owner
  const lodge = await require('../models/Lodge').findById(payment.lodge);
  if (lodge) {
    await Notification.createNotification({
      user: lodge.owner,
      type: action === 'approve' ? 'payment_verified' : 'payment_rejected',
      title: action === 'approve' ? 'Payment Verified' : 'Payment Rejected',
      message: `Payment for booking ${bookingCode}${stayLabel ? ` (${stayLabel})` : ''}${customerName ? ` by ${customerName}` : ''} has been ${action === 'approve' ? 'verified' : 'rejected'}.`,
      relatedEntity: { entityType: 'payment', entityId: payment._id },
      actionUrl: '/bookings',
      actionText: 'View Bookings',
      priority: 'normal',
    });
  }

  // Log activity
  await ActivityLog.logPayment(req.user, updatedPayment, action === 'approve' ? 'verify' : 'reject', {
    notes,
    rejectionReason,
    ip: req.ip,
  });

  res.json({
    success: true,
    message: `Payment ${action === 'approve' ? 'verified' : 'rejected'} successfully`,
    data: { payment: updatedPayment },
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
    filters.createdAt = {};
    if (startDate) filters.createdAt.$gte = new Date(startDate);
    if (endDate) filters.createdAt.$lte = new Date(endDate);
  }

  const stats = await Payment.getStatistics(filters);

  // Also get totals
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
 * Get payment options for a booking
 */
const getPaymentOptions = async (req, res) => {
  const { bookingId } = req.params;

  const booking = await Booking.findById(bookingId);
  if (!booking) {
    throw new NotFoundError('Booking not found');
  }

  // Check access
  const user = req.user;
  if (user.role === 'customer' && booking.customer.toString() !== user._id.toString()) {
    throw new ForbiddenError('Access denied');
  }
  if (user.role === 'lodge_owner') {
    const lodge = await require('../models/Lodge').findById(booking.lodge);
    if (lodge.owner.toString() !== user._id.toString()) {
      throw new ForbiddenError('Access denied');
    }
  }

  if (!booking.payment) {
    throw new NotFoundError('No payment found for this booking');
  }

  const payment = await Payment.findById(booking.payment)
    .populate('booking', 'bookingId checkInDate checkOutDate status')
    .populate('lodge', 'name')
    .populate('verification.verifiedBy', 'fullName');

  // Get UPI settings
  const upiSettings = (await require('../models/AdminSettings').getSection('upi')) || {};

  // Fall back to the lodge owner's UPI ID when the platform UPI ID is not set
  // (or still holds the placeholder from the example env), so the customer always
  // gets a payable UPI ID.
  const isPlaceholderVpa = (value) => /^yourbusiness@upi$/i.test(String(value || '').trim());
  let vpa = (upiSettings.vpa || '').trim();
  if (isPlaceholderVpa(vpa)) vpa = '';
  if (!vpa) {
    const lodge = await require('../models/Lodge').findById(booking.lodge);
    // Read the discriminator document directly: populate on User does not select owner-only fields.
    const owner = lodge ? await require('../models/LodgeOwner').findById(lodge.owner).select('upiId') : null;
    vpa = (owner && owner.upiId ? owner.upiId : '').trim();
  }
  if (!vpa) {
    const envVpa = (process.env.UPI_VPA || '').trim();
    vpa = isPlaceholderVpa(envVpa) ? '' : envVpa;
  }
  if (!vpa) vpa = 'yadadristay@upi';

  res.json({
    success: true,
    data: {
      totalAmount: payment.amount,
      advanceAmount: booking.pricing?.advanceAmount || 0,
      upiId: vpa,
      qrCodeUrl: upiSettings.qrCodeUrl,
      upiApps: [
        { name: "GPay", icon: "🇮🇳" },
        { name: "PhonePe", icon: "📱" },
        { name: "Paytm", icon: "💰" },
        { name: "BHIM", icon: "🏛️" }
      ]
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
  const rawBody = Buffer.isBuffer(req.body) ? req.body : Buffer.from(JSON.stringify(req.body || {}));

  if (!gateway.verifyWebhookSignature(rawBody, signature)) {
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
    await payment.markPaidByGateway(entity.id, 'captured');
  } else if (event.event === 'payment.failed') {
    await payment.markFailedByGateway(entity.id, entity.error_description || 'Payment failed');
  }

  return res.json({ success: true, message: 'Webhook processed' });
};

module.exports = {
  submitPayment,
  getMyPayments,
  getPaymentById,
  getPaymentByBooking,
  getPaymentOptions,
  createGatewayOrder,
  verifyGatewayPayment,
  getGatewayStatus,
  gatewayWebhook,
  getPendingVerifications,
  verifyPayment,
  getPaymentStats,
};