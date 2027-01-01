/**
 * Account access checks shared by OTP login, token auth and token refresh.
 * Keep these rules in one place so an owner block applies on every request.
 */

const User = require('../models/User');
const LodgeOwner = require('../models/LodgeOwner');
const { AppError, ForbiddenError } = require('./errors');

const wrongAppMessage = (appRole) => {
  if (appRole === 'lodge_owner') {
    return 'This mobile number is not registered as a lodge owner. Use the Yadadri Stay app if you are a customer.';
  }
  if (appRole === 'super_admin') {
    return 'This account is not allowed to use the admin app.';
  }
  return 'This account is not allowed to use the Yadadri Stay customer app.';
};

/** Returns an error when an owner account is not approved. */
const ownerAccessError = async (user) => {
  const owner = await LodgeOwner.findById(user._id);
  const status = owner ? owner.verificationStatus : 'pending';

  if (status === 'approved') return null;
  if (status === 'rejected') {
    const reason = owner && owner.verificationNotes ? ` Reason: ${owner.verificationNotes}` : '';
    return new AppError(`Your lodge owner request was rejected.${reason}`, 403, 'OWNER_REJECTED');
  }
  if (status === 'suspended') {
    return new AppError('Your lodge owner account is suspended. Please contact support.', 403, 'OWNER_SUSPENDED');
  }
  return new AppError(
    'Your registration is sent for admin approval. You can log in after the admin approves your account.',
    403,
    'OWNER_PENDING_APPROVAL'
  );
};

/** Admin access works only for the one active super admin account. */
const adminAccessError = async (user) => {
  const admins = await User.find({ role: 'super_admin', isActive: true }).select('_id');
  if (admins.length !== 1 || String(admins[0]._id) !== String(user._id)) {
    return new AppError('Admin login is only for the single platform admin account.', 403, 'ADMIN_LOGIN_BLOCKED');
  }
  return null;
};

/** Checks that the account role matches the app and the account may still use it. */
const ensureLoginAllowed = async (user, appRole) => {
  // The single platform admin can use all three apps with the same account.
  if (user.role === 'super_admin') {
    if (appRole === 'super_admin') {
      const error = await adminAccessError(user);
      if (error) throw error;
    }
    return;
  }
  if (user.role !== appRole) {
    throw new ForbiddenError(wrongAppMessage(appRole));
  }
  if (appRole === 'lodge_owner') {
    const error = await ownerAccessError(user);
    if (error) throw error;
  }
};

module.exports = {
  wrongAppMessage,
  ownerAccessError,
  adminAccessError,
  ensureLoginAllowed,
};
