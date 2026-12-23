/**
 * OTP Controller
 * Mobile number and OTP login, plus OTP based registration for customers.
 * A customer never needs a password.
 */

const User = require('../models/User');
const Otp = require('../models/Otp');
const ActivityLog = require('../models/ActivityLog');
const Notification = require('../models/Notification');
const { generateTokens } = require('../middleware/auth');
const sms = require('../services/smsService');
const {
  BadRequestError,
  NotFoundError,
  ConflictError,
  ForbiddenError,
  TooManyRequestsError,
  ServiceUnavailableError,
} = require('../utils/errors');

const COOLDOWN_SECONDS = Number(process.env.OTP_RESEND_SECONDS) || 30;
const MAX_PER_HOUR = Number(process.env.OTP_MAX_PER_HOUR) || 5;
const NOT_REGISTERED_MESSAGE = 'This mobile number is not registered. Please register first.';

const isDevMode = () => process.env.SMS_DEV_MODE === 'true';

const publicUser = (user) => ({
  id: user._id,
  phone: user.phone,
  fullName: user.fullName,
  email: user.email,
  role: user.role,
  isVerified: user.isVerified,
});

const setRefreshCookie = (res, refreshToken) => {
  res.cookie('refreshToken', refreshToken, {
    httpOnly: true,
    secure: process.env.NODE_ENV === 'production',
    sameSite: 'lax',
    maxAge: 30 * 24 * 60 * 60 * 1000,
  });
};

const issueSession = async (user) => {
  const { accessToken, refreshToken } = generateTokens(user._id);
  user.refreshToken = refreshToken;
  user.lastLogin = new Date();
  await user.save();
  return { accessToken, refreshToken };
};

/**
 * POST /api/auth/otp/request
 * Sends a 6 digit code to a mobile number.
 */
const requestOtp = async (req, res) => {
  const phone = String(req.body.phone || '').trim();
  const purpose = req.body.purpose === 'register' ? 'register' : 'login';
  const requestedRole = req.body.role ? String(req.body.role) : null;
  const user = await User.findOne({ phone });

  if (purpose === 'login') {
    if (!user) throw new NotFoundError(NOT_REGISTERED_MESSAGE);
    if (!user.isActive) {
      throw new ForbiddenError('This account is not active. Please contact support.');
    }
    // An app can ask for one role only (for example the lodge owner app).
    if (requestedRole && user.role !== requestedRole) {
      throw new ForbiddenError(
        requestedRole === 'lodge_owner'
          ? 'This mobile number is not registered as a lodge owner. Use the Yadadri Stay app if you are a customer.'
          : 'This account is not allowed to use this app.'
      );
    }
  } else if (user) {
    throw new ConflictError('This mobile number is already registered. Please log in.');
  }

  // One code at a time, and only so many per hour.
  const last = await Otp.findOne({ phone, purpose }).sort({ createdAt: -1 });
  if (last) {
    const waited = Date.now() - new Date(last.createdAt).getTime();
    const waitMs = COOLDOWN_SECONDS * 1000 - waited;
    if (waitMs > 0) {
      throw new TooManyRequestsError(
        `Please wait ${Math.ceil(waitMs / 1000)} seconds before asking for another OTP.`
      );
    }
  }

  const hourAgo = new Date(Date.now() - 60 * 60 * 1000);
  const sentLastHour = await Otp.countDocuments({ phone, createdAt: { $gte: hourAgo } });
  if (sentLastHour >= MAX_PER_HOUR) {
    throw new TooManyRequestsError('Too many OTP requests for this number. Please try again after an hour.');
  }

  const { otp, code, ttlSeconds } = await Otp.issue({ phone, purpose, requestIp: req.ip });

  const data = {
    phone,
    purpose,
    expiresInSeconds: ttlSeconds,
    resendAfterSeconds: COOLDOWN_SECONDS,
    smsSent: false,
  };

  if (sms.isConfigured()) {
    try {
      await sms.sendOtp(phone, code);
    } catch (error) {
      // No SMS means no usable code, so do not leave one pending.
      await Otp.deleteOne({ _id: otp._id });
      throw error;
    }
    data.smsSent = true;
  } else if (isDevMode()) {
    // Only when SMS_DEV_MODE=true: no SMS provider is set, so log the code.
    console.warn(`[OTP][dev] Code for ${phone} (${purpose}) is ${code}`);
    data.devMode = true;
    data.devCode = code;
  } else {
    throw new ServiceUnavailableError(
      'SMS sending is not set up yet. Set SENT_API_KEY and SENT_OTP_TEMPLATE_ID.'
    );
  }

  res.json({
    success: true,
    message: data.smsSent ? 'OTP sent to your mobile number' : 'OTP generated in development mode',
    data,
  });
};

/**
 * POST /api/auth/otp/verify
 * Checks the code and logs the customer in. With purpose=register it creates the account first.
 */
const verifyOtp = async (req, res) => {
  const phone = String(req.body.phone || '').trim();
  const code = String(req.body.code || '').trim();
  const purpose = req.body.purpose === 'register' ? 'register' : 'login';
  const requestedRole = req.body.role ? String(req.body.role) : null;

  if (!/^\d{6}$/.test(code)) {
    throw new BadRequestError('Enter the 6 digit OTP.');
  }

  const fullName = String(req.body.fullName || '').trim();
  if (purpose === 'register' && fullName.length < 2) {
    throw new BadRequestError('Please enter your full name.');
  }

  const otp = await Otp.findOne({ phone, purpose, consumedAt: null })
    .sort({ createdAt: -1 })
    .select('+codeHash');

  if (!otp) {
    throw new BadRequestError('No OTP is pending for this number. Please ask for a new OTP.');
  }
  if (otp.expiresAt.getTime() < Date.now()) {
    throw new BadRequestError('This OTP has expired. Please ask for a new OTP.');
  }
  if (otp.attempts >= otp.maxAttempts) {
    throw new TooManyRequestsError('Too many wrong attempts. Please ask for a new OTP.');
  }
  if (!otp.matches(code)) {
    otp.attempts += 1;
    await otp.save();
    const left = Math.max(0, otp.maxAttempts - otp.attempts);
    throw new BadRequestError(`Incorrect OTP. ${left} attempts left.`);
  }

  let user = await User.findOne({ phone });

  // Do not consume the code or create a session for the wrong app role.
  if (purpose === 'login' && user && requestedRole && user.role !== requestedRole) {
    throw new ForbiddenError(
      requestedRole === 'lodge_owner'
        ? 'This mobile number is not registered as a lodge owner. Use the Yadadri Stay app if you are a customer.'
        : 'This account is not allowed to use this app.'
    );
  }

  otp.consumedAt = new Date();
  await otp.save();

  if (purpose === 'register') {
    if (user) {
      throw new ConflictError('This mobile number is already registered. Please log in.');
    }
    user = await User.create({
      phone,
      fullName,
      role: 'customer',
      isVerified: true,
    });

    await Notification.createNotification({
      user: user._id,
      type: 'system_announcement',
      title: 'Welcome to Yadadri Stay!',
      message: 'Your account has been created successfully. Start exploring lodges around Yadadri Temple.',
      priority: 'normal',
    });
  } else {
    if (!user) throw new NotFoundError(NOT_REGISTERED_MESSAGE);
    if (!user.isActive) {
      throw new ForbiddenError('This account is not active. Please contact support.');
    }
    user.isVerified = true;
  }

  const { accessToken, refreshToken } = await issueSession(user);

  await ActivityLog.logAuth(user, 'otp_login', true, {
    ip: req.ip,
    userAgent: req.get('user-agent'),
    purpose,
  });

  setRefreshCookie(res, refreshToken);

  res.json({
    success: true,
    message: purpose === 'register' ? 'Registration successful' : 'Login successful',
    data: {
      user: publicUser(user),
      accessToken,
      refreshToken,
    },
  });
};

module.exports = {
  requestOtp,
  verifyOtp,
  NOT_REGISTERED_MESSAGE,
};
