/**
 * OTP Controller
 * Mobile number and OTP login, plus OTP based sign up for customers and lodge owners.
 * A customer or lodge owner never needs a password.
 * Admin accounts cannot sign up. Only the single admin account can log in to the admin app.
 */

const crypto = require('crypto');
const User = require('../models/User');
const LodgeOwner = require('../models/LodgeOwner');
const Otp = require('../models/Otp');
const ActivityLog = require('../models/ActivityLog');
const Notification = require('../models/Notification');
const { generateTokens } = require('../middleware/auth');
const sms = require('../services/smsService');
const { ownerAccessError, ensureLoginAllowed } = require('../utils/accountAccess');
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
const ALLOWED_REGISTER_ROLES = ['customer', 'lodge_owner'];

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
  const rawRole = req.body.role ? String(req.body.role) : null;
  const user = await User.findOne({ phone });

  if (purpose === 'register') {
    const registerRole = rawRole || 'customer';
    if (!ALLOWED_REGISTER_ROLES.includes(registerRole)) {
      throw new ForbiddenError('Admin accounts cannot be created from the app.');
    }
    if (user) {
      if (registerRole === 'lodge_owner' && user.role === 'lodge_owner') {
        const block = await ownerAccessError(user);
        if (block) throw block;
        throw new ConflictError('This mobile number is already registered as a lodge owner. Please log in.');
      }
      if (registerRole === 'lodge_owner' && user.role === 'customer') {
        throw new ConflictError('This mobile number is already registered as a customer. Use the Yadadri Stay app to book rooms.');
      }
      if (registerRole === 'customer' && user.role === 'lodge_owner') {
        throw new ConflictError('This mobile number is already registered as a lodge owner. Use the Yadadri Stay Owner app.');
      }
      throw new ConflictError('This mobile number is already registered. Please log in.');
    }
  } else {
    if (!user) throw new NotFoundError(NOT_REGISTERED_MESSAGE);
    if (!user.isActive) {
      throw new ForbiddenError('This account is not active. Please contact support.');
    }
    // Each app logs in with its own role. No role means the customer app.
    await ensureLoginAllowed(user, rawRole || 'customer');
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
 * Checks the code and logs the user in.
 * With purpose=register it creates the account first.
 * A lodge owner sign up creates a pending account for the admin to approve.
 */
const verifyOtp = async (req, res) => {
  const phone = String(req.body.phone || '').trim();
  const code = String(req.body.code || '').trim();
  const purpose = req.body.purpose === 'register' ? 'register' : 'login';
  const rawRole = req.body.role ? String(req.body.role) : null;
  const registerRole = rawRole || 'customer';

  if (!/^\d{6}$/.test(code)) {
    throw new BadRequestError('Enter the 6 digit OTP.');
  }

  if (purpose === 'register' && !ALLOWED_REGISTER_ROLES.includes(registerRole)) {
    throw new ForbiddenError('Admin accounts cannot be created from the app.');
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
  if (purpose === 'register') {
    if (user) {
      if (registerRole === 'lodge_owner' && user.role === 'customer') {
        throw new ConflictError('This mobile number is already registered as a customer. Use the Yadadri Stay app to book rooms.');
      }
      if (registerRole === 'customer' && user.role === 'lodge_owner') {
        throw new ConflictError('This mobile number is already registered as a lodge owner. Use the Yadadri Stay Owner app.');
      }
      throw new ConflictError('This mobile number is already registered. Please log in.');
    }
  } else {
    if (!user) throw new NotFoundError(NOT_REGISTERED_MESSAGE);
    if (!user.isActive) {
      throw new ForbiddenError('This account is not active. Please contact support.');
    }
    await ensureLoginAllowed(user, rawRole || 'customer');
  }

  otp.consumedAt = new Date();
  await otp.save();

  if (purpose === 'register') {
    if (registerRole === 'lodge_owner') {
      // Owners log in with an OTP. The random password only fills the required field.
      user = await User.create({
        phone,
        fullName,
        role: 'lodge_owner',
        isVerified: true,
        password: crypto.randomBytes(24).toString('hex'),
      });
      const ownerProfile = await LodgeOwner.findById(user._id);
      if (ownerProfile) {
        ownerProfile.verificationStatus = 'pending';
        await ownerProfile.save();
      }

      await Notification.createNotification({
        user: user._id,
        type: 'system_announcement',
        title: 'Request sent for approval',
        message: 'Your lodge owner account request is sent to the admin for approval. You can log in after the admin approves your account.',
        priority: 'normal',
      });

      const admins = await User.find({ role: 'super_admin', isActive: true });
      for (const admin of admins) {
        await Notification.createNotification({
          user: admin._id,
          type: 'system_announcement',
          title: 'New lodge owner request',
          message: `${fullName} (${phone}) asked for a lodge owner account. Review it in Owner approvals.`,
          priority: 'high',
        });
      }

      await ActivityLog.logAuth(user, 'owner_signup', true, {
        ip: req.ip,
        userAgent: req.get('user-agent'),
      });

      return res.status(201).json({
        success: true,
        message: 'Registration sent for admin approval',
        data: {
          user: publicUser(user),
          pendingApproval: true,
        },
      });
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
