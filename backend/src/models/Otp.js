/**
 * OTP Model
 * A one-time code sent by SMS to a mobile number.
 * Only the hash of the code is stored, never the code itself.
 */

const mongoose = require('mongoose');
const crypto = require('crypto');

const otpSchema = new mongoose.Schema(
  {
    phone: {
      type: String,
      required: true,
      trim: true,
      match: [/^[6-9]\d{9}$/, 'Please provide a valid Indian phone number'],
      index: true,
    },
    purpose: {
      type: String,
      enum: ['login', 'register'],
      default: 'login',
      required: true,
    },
    codeHash: {
      type: String,
      required: true,
      select: false,
    },
    attempts: {
      type: Number,
      default: 0,
    },
    maxAttempts: {
      type: Number,
      default: 5,
    },
    consumedAt: {
      type: Date,
    },
    expiresAt: {
      type: Date,
      required: true,
    },
    requestIp: {
      type: String,
    },
  },
  { timestamps: true }
);

// MongoDB removes the document when the code expires.
otpSchema.index({ expiresAt: 1 }, { expireAfterSeconds: 0 });
otpSchema.index({ phone: 1, purpose: 1, createdAt: -1 });

const pepper = () => process.env.OTP_PEPPER || process.env.JWT_SECRET || 'yadadri-stay-otp';

otpSchema.statics.hashCode = function (code, phone) {
  return crypto.createHmac('sha256', pepper()).update(`${phone}:${code}`).digest('hex');
};

/**
 * Creates a fresh code for a phone number and cancels the older codes.
 * Returns the plain code, so the caller can put it in the SMS.
 */
otpSchema.statics.issue = async function ({ phone, purpose = 'login', requestIp }) {
  const ttlSeconds = Number(process.env.OTP_TTL_SECONDS) || 300;
  const code = String(crypto.randomInt(100000, 1000000));

  // Only one live code per phone and purpose.
  await this.deleteMany({ phone, purpose, consumedAt: null });

  const otp = await this.create({
    phone,
    purpose,
    codeHash: this.hashCode(code, phone),
    expiresAt: new Date(Date.now() + ttlSeconds * 1000),
    requestIp,
  });

  return { otp, code, ttlSeconds };
};

otpSchema.methods.matches = function (code) {
  const expected = this.constructor.hashCode(String(code).trim(), this.phone);
  const a = Buffer.from(expected, 'hex');
  const b = Buffer.from(this.codeHash || '', 'hex');
  return a.length === b.length && crypto.timingSafeEqual(a, b);
};

otpSchema.methods.isUsable = function () {
  return !this.consumedAt && this.expiresAt > new Date() && this.attempts < this.maxAttempts;
};

const Otp = mongoose.model('Otp', otpSchema);

module.exports = Otp;
