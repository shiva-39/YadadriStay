/**
 * Payment Model
 * Tracks advance payments for online bookings
 */

const mongoose = require('mongoose');

const paymentSchema = new mongoose.Schema(
  {
    // Payment Reference
    paymentId: {
      type: String,
      unique: true,
      uppercase: true,
      trim: true,
    },
    // References
    booking: {
      type: mongoose.Schema.Types.ObjectId,
      ref: 'Booking',
      required: [true, 'Booking is required'],
      unique: true, // unique implies index
    },
    customer: {
      type: mongoose.Schema.Types.ObjectId,
      ref: 'User',
      required: [true, 'Customer is required'],
      index: true,
    },
    lodge: {
      type: mongoose.Schema.Types.ObjectId,
      ref: 'Lodge',
      required: [true, 'Lodge is required'],
      index: true,
    },
    // Amounts
    amount: {
      type: Number,
      required: [true, 'Payment amount is required'],
      min: 1,
    },
    currency: {
      type: String,
      default: 'INR',
    },
    // Payment gateway (Razorpay) reference
    gateway: {
      provider: {
        type: String,
        enum: ['razorpay', null],
        default: null,
      },
      orderId: String,
      paymentId: String,
      status: {
        type: String,
        enum: ['created', 'authorized', 'captured', 'failed', null],
        default: null,
      },
      failureReason: String,
      capturedAt: Date,
    },
    // Status
    status: {
      type: String,
      enum: [
        'awaiting_payment',
        'verified',
        'refund_pending',
        'refunded',
        'expired',
      ],
      default: 'awaiting_payment',
      index: true,
    },
    // Verification
    verification: {
      verifiedAt: Date,
      verifiedBy: {
        type: mongoose.Schema.Types.ObjectId,
        ref: 'User',
      },
      verificationNotes: String,
    },
    // Refund
    refund: {
      requestedAt: Date,
      requestedBy: {
        type: mongoose.Schema.Types.ObjectId,
        ref: 'User',
      },
      reason: String,
      amount: Number,
      processedAt: Date,
      processedBy: {
        type: mongoose.Schema.Types.ObjectId,
        ref: 'User',
      },
      transactionRef: String,
      status: {
        type: String,
        enum: ['none', 'pending', 'processed', 'failed'],
        default: 'none',
      },
    },
    // Timestamps
    expiresAt: Date,
  },
  {
    timestamps: true,
    toJSON: { virtuals: true },
    toObject: { virtuals: true },
  }
);

// Indexes
paymentSchema.index({ customer: 1, status: 1 });
paymentSchema.index({ lodge: 1, status: 1 });
paymentSchema.index({ status: 1, createdAt: -1 });
paymentSchema.index({ 'gateway.orderId': 1 }, { sparse: true });

// Pre-save middleware
paymentSchema.pre('save', function (next) {
  // Generate payment ID if not present
  if (!this.paymentId) {
    const prefix = 'PAY';
    const datePart = new Date().toISOString().slice(2, 10).replace(/-/g, '');
    const randomPart = Math.random().toString(36).substring(2, 8).toUpperCase();
    this.paymentId = `${prefix}${datePart}${randomPart}`;
  }

  // Set verifiedAt when status changes to verified
  if (this.isModified('status') && this.status === 'verified' && !this.verification.verifiedAt) {
    this.verification.verifiedAt = new Date();
  }

  next()
});

// Method to confirm a payment the gateway reported as captured.
paymentSchema.methods.markPaidByGateway = async function (gatewayPaymentId, gatewayStatus = 'captured') {
  // Webhook and app callback can both arrive: do nothing the second time.
  if (this.status === 'verified') {
    return this;
  }

  this.gateway = {
    ...(this.gateway || {}),
    provider: 'razorpay',
    paymentId: gatewayPaymentId,
    status: gatewayStatus,
    capturedAt: new Date(),
  };
  // Load models directly so the payment path also works in isolated workers and tests.
  const Booking = require('./Booking');
  const RoomInventory = require('./RoomInventory');
  const booking = await Booking.findById(this.booking).populate('roomCategory');

  // The hold may have expired (or been cancelled) just before the money landed.
  // Take the rooms again; if they are gone, flag the payment for a refund.
  if (booking && ['expired', 'cancelled'].includes(booking.status)) {
    let reacquired = false;
    if (booking.roomCategory) {
      try {
        await RoomInventory.reserveRoomsUnified(
          booking.lodge,
          booking.roomCategory._id,
          booking.checkInDate,
          booking.checkOutDate,
          booking.rooms,
          booking._id,
          2
        );
        await RoomInventory.confirmReservationUnified(
          booking.lodge,
          booking.roomCategory._id,
          booking.checkInDate,
          booking.checkOutDate,
          booking.rooms,
          booking._id,
          'online'
        );
        reacquired = true;
      } catch (error) {
        reacquired = false;
      }
    }

    if (!reacquired) {
      this.status = 'refund_pending';
      this.verification = {
        verifiedAt: new Date(),
        verifiedBy: null,
        verificationNotes: 'Payment arrived after the booking expired and the rooms were released. Refund needed.',
        rejectionReason: null,
      };
      this.refund = {
        requestedAt: new Date(),
        reason: 'Booking expired before the payment finished',
        amount: this.amount,
        status: 'pending',
      };
      return this.save();
    }
  }

  this.status = 'verified';
  this.verification = {
    verifiedAt: new Date(),
    verifiedBy: null,
    verificationNotes: 'Confirmed automatically by the payment gateway',
    rejectionReason: null,
  };

  await Booking.findByIdAndUpdate(this.booking, { status: 'confirmed', confirmedAt: new Date() });

  // Normal path: move the held rooms to booked rooms. If rooms were just
  // reacquired above they are already confirmed, so this is a harmless no-op.
  if (booking && booking.roomCategory && !['expired', 'cancelled'].includes(booking.status)) {
    await RoomInventory.confirmReservationUnified(
      booking.lodge,
      booking.roomCategory._id,
      booking.checkInDate,
      booking.checkOutDate,
      booking.rooms,
      booking._id,
      'online'
    );
  }

  const Settlement = require('./Settlement');
  await Settlement.createFromPayment(this);

  return this.save();
};

// Method to record a payment the gateway reported as failed.
paymentSchema.methods.markFailedByGateway = function (gatewayPaymentId, reason) {
  this.gateway = {
    ...(this.gateway || {}),
    provider: 'razorpay',
    paymentId: gatewayPaymentId || (this.gateway && this.gateway.paymentId),
    status: 'failed',
    failureReason: reason || 'Payment failed',
  };
  // Keep the payment open so the customer can try again.
  return this.save();
};

// Method to request refund
paymentSchema.methods.requestRefund = async function (requestedBy, reason, amount) {
  this.status = 'refund_pending';
  this.refund = {
    requestedAt: new Date(),
    requestedBy,
    reason,
    amount,
    status: 'pending',
  };
  return this.save();
};

// Method to process refund
paymentSchema.methods.processRefund = async function (processedBy, transactionRef) {
  this.status = 'refunded';
  this.refund = {
    ...this.refund,
    processedAt: new Date(),
    processedBy,
    transactionRef,
    status: 'processed',
  };
  return this.save();
};

// Static method to get payment statistics
paymentSchema.statics.getStatistics = async function (filters = {}) {
  const matchStage = {};

  if (filters.lodge) matchStage.lodge = filters.lodge;
  if (filters.customer) matchStage.customer = filters.customer;
  if (filters.startDate || filters.endDate) {
    matchStage.createdAt = {};
    if (filters.startDate) matchStage.createdAt.$gte = new Date(filters.startDate);
    if (filters.endDate) matchStage.createdAt.$lte = new Date(filters.endDate);
  }

  return this.aggregate([
    { $match: matchStage },
    {
      $group: {
        _id: '$status',
        count: { $sum: 1 },
        totalAmount: { $sum: '$amount' },
      },
    },
  ]);
};

// Static method to mark unpaid payments whose booking hold has passed as expired
paymentSchema.statics.cleanupExpired = async function () {
  const result = await this.updateMany(
    {
      status: 'awaiting_payment',
      expiresAt: { $lt: new Date() },
    },
    { $set: { status: 'expired' } }
  );

  return { cleaned: result.modifiedCount || 0 };
};

module.exports = mongoose.model('Payment', paymentSchema);