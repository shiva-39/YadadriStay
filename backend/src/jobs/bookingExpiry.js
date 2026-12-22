/**
 * Unpaid Booking Expiry Job
 *
 * Every pending_payment booking holds its rooms for 10 minutes.
 * This job runs on a short timer, marks overdue bookings as expired,
 * releases the held rooms and tells every client to refresh.
 */

const Booking = require('../models/Booking');
const Payment = require('../models/Payment');
const RoomInventory = require('../models/RoomInventory');
const Notification = require('../models/Notification');
const Lodge = require('../models/Lodge');
const { emitChange } = require('../utils/sync');

const DEFAULT_SWEEP_MS = 30 * 1000; // check every 30 seconds
const BATCH_SIZE = 100;

let timer = null;
let running = false;

const notifySafely = async (data) => {
  try {
    await Notification.createNotification(data);
  } catch (error) {
    console.warn('Expiry notification skipped:', error.message);
  }
};

const expireOne = async (candidate, io) => {
  const payment = candidate.payment ? await Payment.findById(candidate.payment) : null;

  // Never expire a booking whose payment is already confirmed.
  if (payment && payment.status === 'verified') {
    return false;
  }

  // Atomic claim: only one worker/tick can move pending_payment -> expired.
  const booking = await Booking.findOneAndUpdate(
    { _id: candidate._id, status: 'pending_payment' },
    { $set: { status: 'expired' } },
    { new: true }
  );
  if (!booking) {
    return false;
  }

  // Release the rooms held for this booking.
  await RoomInventory.releaseReservationUnified(
    booking.lodge,
    booking.roomCategory,
    booking.checkInDate,
    booking.checkOutDate,
    booking.rooms,
    booking._id
  );

  // Close the unpaid payment so it cannot be used later.
  if (payment && ['awaiting_payment', 'payment_submitted', 'pending_verification'].includes(payment.status)) {
    payment.status = 'expired';
    if (payment.verification) {
      payment.verification.verificationNotes = 'Booking expired: advance payment was not completed within 10 minutes';
    }
    await payment.save();
  }

  // Tell the customer.
  await notifySafely({
    user: booking.customer,
    type: 'booking_cancelled',
    title: 'Booking Expired',
    message: `Booking ${booking.bookingId} expired because the advance payment was not completed within 10 minutes. The held rooms are now released.`,
    relatedEntity: { entityType: 'booking', entityId: booking._id },
    priority: 'high',
  });

  // Tell the lodge owner.
  const lodge = await Lodge.findById(booking.lodge).select('owner name');
  if (lodge && lodge.owner) {
    await notifySafely({
      user: lodge.owner,
      type: 'booking_cancelled',
      title: 'Pending Booking Expired',
      message: `Booking ${booking.bookingId} expired because payment was not completed within 10 minutes. The held rooms were released.`,
      relatedEntity: { entityType: 'booking', entityId: booking._id },
      priority: 'normal',
      actionUrl: '/bookings',
      actionText: 'View Bookings',
    });
  }

  return true;
};

/**
 * Expire all pending_payment bookings whose hold time has passed.
 * Safe to call often: each booking is claimed atomically and released once.
 */
const expireUnpaidBookings = async (io) => {
  if (running) return { expired: 0 };
  running = true;

  try {
    const now = new Date();
    const candidates = await Booking.find({
      status: 'pending_payment',
      expiresAt: { $lte: now },
    }).limit(BATCH_SIZE);

    let expired = 0;
    for (const candidate of candidates) {
      try {
        if (await expireOne(candidate, io)) expired += 1;
      } catch (error) {
        console.error(`Failed to expire booking ${candidate.bookingId}:`, error.message);
      }
    }

    if (expired > 0) {
      emitChange(io, 'booking', 'expired');
      emitChange(io, 'inventory', 'released');
      emitChange(io, 'payment', 'expired');
    }

    return { expired };
  } finally {
    running = false;
  }
};

/**
 * Start the periodic sweep. Set BOOKING_EXPIRY_SWEEP_MS to change the timer.
 */
const startBookingExpiryJob = (io) => {
  const intervalMs = Number(process.env.BOOKING_EXPIRY_SWEEP_MS) || DEFAULT_SWEEP_MS;

  if (timer) clearInterval(timer);

  const run = async () => {
    try {
      const result = await expireUnpaidBookings(io);
      if (result.expired > 0) {
        console.log(`⏰ Expired ${result.expired} unpaid booking(s) and released their rooms`);
      }
    } catch (error) {
      console.error('Booking expiry job failed:', error.message);
    }
  };

  timer = setInterval(run, Math.max(1000, intervalMs));
  if (typeof timer.unref === 'function') timer.unref();

  // Run once at startup so bookings that expired while the server was down are cleaned.
  run();

  console.log(`🕒 Booking expiry job started (checks every ${Math.round(Math.max(1000, intervalMs) / 1000)}s)`);
  return timer;
};

const stopBookingExpiryJob = () => {
  if (timer) clearInterval(timer);
  timer = null;
};

module.exports = {
  expireUnpaidBookings,
  startBookingExpiryJob,
  stopBookingExpiryJob,
};
