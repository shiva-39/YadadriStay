/**
 * Admin Controller
 * Super admin dashboard and management endpoints
 */

const User = require('../models/User');
const Customer = require('../models/Customer');
const LodgeOwner = require('../models/LodgeOwner');
const Lodge = require('../models/Lodge');
const RoomCategory = require('../models/RoomCategory');
const Booking = require('../models/Booking');
const Payment = require('../models/Payment');
const Complaint = require('../models/Complaint');
const TransportRequest = require('../models/TransportRequest');
const Review = require('../models/Review');
const Settlement = require('../models/Settlement');
const Notification = require('../models/Notification');
const AdminSettings = require('../models/AdminSettings');
const ActivityLog = require('../models/ActivityLog');
const { NotFoundError, BadRequestError } = require('../utils/errors');

/**
 * Get admin dashboard statistics
 */
const getDashboard = async (req, res) => {
  const [
    totalUsers,
    totalCustomers,
    totalLodgeOwners,
    totalLodges,
    approvedLodges,
    pendingLodges,
    totalBookings,
    confirmedBookings,
    pendingPaymentBookings,
    totalPayments,
    verifiedPayments,
    failedPayments,
    totalRevenue,
    totalComplaints,
    openComplaints,
    totalTransportRequests,
    pendingTransportRequests,
    totalReviews,
    pendingReviews,
    totalSettlements,
    pendingSettlements,
    pendingLodgeOwners,
  ] = await Promise.all([
    User.countDocuments({ role: { $ne: 'super_admin' } }),
    User.countDocuments({ role: 'customer' }),
    User.countDocuments({ role: 'lodge_owner' }),
    Lodge.countDocuments(),
    Lodge.countDocuments({ status: 'approved' }),
    Lodge.countDocuments({ status: 'pending_approval' }),
    Booking.countDocuments(),
    Booking.countDocuments({ status: 'confirmed' }),
    Booking.countDocuments({ status: 'pending_payment' }),
    Payment.countDocuments(),
    Payment.countDocuments({ status: 'verified' }),
    Payment.countDocuments({ 'gateway.status': 'failed' }),
    Payment.aggregate([
      { $match: { status: 'verified' } },
      { $group: { _id: null, total: { $sum: '$amount' } } },
    ]),
    Complaint.countDocuments(),
    Complaint.countDocuments({ status: { $in: ['open', 'in_progress', 'waiting_customer'] } }),
    TransportRequest.countDocuments(),
    TransportRequest.countDocuments({ status: { $in: ['pending', 'contacted'] } }),
    Review.countDocuments(),
    Review.countDocuments({ status: 'pending' }),
    Settlement.countDocuments(),
    Settlement.countDocuments({ status: 'pending' }),
    LodgeOwner.countDocuments({ verificationStatus: 'pending' }),
  ]);

  const revenue = totalRevenue[0]?.total || 0;

  // Recent activity
  const recentBookings = await Booking.find()
    .populate('customer', 'fullName')
    .populate('lodge', 'name')
    .populate('roomCategory', 'name')
    .sort({ createdAt: -1 })
    .limit(5);

  const recentPayments = await Payment.find({ status: 'verified' })
    .populate('customer', 'fullName')
    .populate('lodge', 'name')
    .sort({ createdAt: -1 })
    .limit(5);

  const recentComplaints = await Complaint.find({ status: { $in: ['open', 'in_progress'] } })
    .populate('customer', 'fullName')
    .populate('lodge', 'name')
    .sort({ createdAt: -1 })
    .limit(5);

  res.json({
    success: true,
    data: {
      stats: {
        users: {
          total: totalUsers,
          customers: totalCustomers,
          lodgeOwners: totalLodgeOwners,
          pendingLodgeOwners,
        },
        lodges: {
          total: totalLodges,
          approved: approvedLodges,
          pending: pendingLodges,
        },
        bookings: {
          total: totalBookings,
          confirmed: confirmedBookings,
          pendingPayment: pendingPaymentBookings,
        },
        payments: {
          total: totalPayments,
          verified: verifiedPayments,
          failed: failedPayments,
          totalRevenue: revenue,
        },
        complaints: {
          total: totalComplaints,
          open: openComplaints,
        },
        transport: {
          total: totalTransportRequests,
          pending: pendingTransportRequests,
        },
        reviews: {
          total: totalReviews,
          pending: pendingReviews,
        },
        settlements: {
          total: totalSettlements,
          pending: pendingSettlements,
        },
      },
      recent: {
        bookings: recentBookings,
        payments: recentPayments,
        complaints: recentComplaints,
      },
    },
  });
};

/**
 * Get all users
 */
const getUsers = async (req, res) => {
  const { role, isActive, page = 1, limit = 20, search } = req.query;

  const query = { role: { $ne: 'super_admin' } };
  if (role) query.role = role;
  if (isActive !== undefined) query.isActive = isActive === 'true';
  if (search) {
    query.$or = [
      { fullName: { $regex: search, $options: 'i' } },
      { phone: { $regex: search, $options: 'i' } },
      { email: { $regex: search, $options: 'i' } },
    ];
  }

  const users = await User.find(query)
    .select('-password -refreshToken')
    .sort({ createdAt: -1 })
    .skip((page - 1) * limit)
    .limit(parseInt(limit));

  const total = await User.countDocuments(query);
  const userIds = users.map((user) => user._id);

  const [customerProfiles, ownerProfiles, bookingStats, paymentStats, reviewStats] = await Promise.all([
    Customer.find({ _id: { $in: userIds } }).lean(),
    LodgeOwner.find({ _id: { $in: userIds } }).lean(),
    Booking.aggregate([
      { $match: { customer: { $in: userIds } } },
      {
        $group: {
          _id: '$customer',
          total: { $sum: 1 },
          completed: { $sum: { $cond: [{ $eq: ['$status', 'completed'] }, 1, 0] } },
          cancelled: { $sum: { $cond: [{ $in: ['$status', ['cancelled', 'refunded']] }, 1, 0] } },
        },
      },
    ]),
    Payment.aggregate([
      { $match: { customer: { $in: userIds }, status: 'verified' } },
      { $group: { _id: '$customer', totalSpent: { $sum: '$amount' } } },
    ]),
    Review.aggregate([
      { $match: { customer: { $in: userIds } } },
      { $group: { _id: '$customer', count: { $sum: 1 } } },
    ]),
  ]);

  const ownerLodges = await Lodge.find({ owner: { $in: userIds } })
    .select('_id owner status')
    .lean();
  const ownerLodgeIds = ownerLodges.map((lodge) => lodge._id);
  const ownerBookingStats = ownerLodgeIds.length
    ? await Booking.aggregate([
        { $match: { lodge: { $in: ownerLodgeIds } } },
        { $group: { _id: '$lodge', count: { $sum: 1 } } },
      ])
    : [];

  const customerMap = new Map(customerProfiles.map((profile) => [String(profile._id), profile]));
  const ownerMap = new Map(ownerProfiles.map((profile) => [String(profile._id), profile]));
  const bookingMap = new Map(bookingStats.map((item) => [String(item._id), item]));
  const spentMap = new Map(paymentStats.map((item) => [String(item._id), item.totalSpent || 0]));
  const reviewMap = new Map(reviewStats.map((item) => [String(item._id), item.count || 0]));
  const lodgeBookingMap = new Map(ownerBookingStats.map((item) => [String(item._id), item.count || 0]));

  const usersWithStats = users.map((user) => {
    const id = String(user._id);
    const doc = user.toObject();
    const profileData = user.role === 'customer'
      ? customerMap.get(id)
      : user.role === 'lodge_owner'
        ? ownerMap.get(id)
        : null;
    const merged = { ...doc, ...(profileData || {}) };

    if (user.role === 'customer') {
      const booking = bookingMap.get(id) || {};
      merged.totalBookings = booking.total || 0;
      merged.completedBookings = booking.completed || 0;
      merged.cancelledBookings = booking.cancelled || 0;
      merged.totalSpent = spentMap.get(id) || 0;
      merged.reviewsCount = reviewMap.get(id) || 0;
      merged.favoriteLodges = Array.isArray(merged.favoriteLodges) ? merged.favoriteLodges : [];
    } else if (user.role === 'lodge_owner') {
      const ownedLodges = ownerLodges.filter((lodge) => String(lodge.owner) === id);
      merged.lodgeCount = ownedLodges.length;
      merged.approvedLodgeCount = ownedLodges.filter((lodge) => lodge.status === 'approved').length;
      merged.pendingLodgeCount = ownedLodges.filter((lodge) => lodge.status === 'pending_approval').length;
      merged.totalBookings = ownedLodges.reduce(
        (sum, lodge) => sum + (lodgeBookingMap.get(String(lodge._id)) || 0),
        0
      );
    }

    return merged;
  });

  res.json({
    success: true,
    data: {
      users: usersWithStats,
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
 * Get user by ID
 */
const getUserById = async (req, res) => {
  const { id } = req.params;

  const user = await User.findById(id).select('-password -refreshToken');
  if (!user) {
    throw new NotFoundError('User not found');
  }

  let profileData = {};
  if (user.role === 'customer') {
    const customer = await require('../models/Customer').findById(id);
    profileData = customer ? customer.toObject() : {};
  } else if (user.role === 'lodge_owner') {
    const owner = await require('../models/LodgeOwner').findById(id);
    profileData = owner ? owner.toObject() : {};
  }

  res.json({
    success: true,
    data: {
      user: {
        ...user.toObject(),
        ...profileData,
      },
    },
  });
};

/**
 * Update user
 */
const updateUser = async (req, res) => {
  const { id } = req.params;
  const { isActive, role, verificationStatus, ...updates } = req.body;

  const user = await User.findById(id);
  if (!user) {
    throw new NotFoundError('User not found');
  }

  if (user.role === 'super_admin') {
    throw new BadRequestError('Cannot modify super admin');
  }

  const nextRole = role && role !== 'super_admin' && role !== user.role ? role : null;

  if (nextRole) {
    // Mongoose discriminators cannot switch role on a saved document, so write
    // the role change directly. A new lodge owner also needs a password for
    // later profile saves; OTP login stays the normal way in.
    const setFields = {};
    Object.keys(updates).forEach((key) => {
      if (key !== 'password' && key !== 'refreshToken') {
        setFields[key] = updates[key];
      }
    });
    if (isActive !== undefined) setFields.isActive = isActive;
    setFields.role = nextRole;
    if (nextRole === 'lodge_owner') {
      // A new owner must wait for approval, even when the role change comes from Users.
      setFields.verificationStatus = verificationStatus || 'pending';
      const existing = await User.findById(id).select('+password');
      if (!existing || !existing.password) {
        const bcrypt = require('bcryptjs');
        const crypto = require('crypto');
        setFields.password = await bcrypt.hash(crypto.randomBytes(24).toString('hex'), 12);
      }
    }
    const result = await User.collection.updateOne({ _id: user._id }, { $set: setFields });
    if (!result.matchedCount) {
      throw new NotFoundError('User not found');
    }
  } else {
    Object.keys(updates).forEach((key) => {
      if (key !== 'password' && key !== 'refreshToken') {
        user[key] = updates[key];
      }
    });

    if (isActive !== undefined) user.isActive = isActive;
    await user.save();
  }

  const finalRole = nextRole || user.role;
  if (finalRole === 'lodge_owner' && verificationStatus) {
    const owner = await require('../models/LodgeOwner').findById(id);
    if (owner) {
      owner.verificationStatus = verificationStatus;
      owner.verifiedBy = req.user._id;
      owner.verifiedAt = new Date();
      await owner.save();
    }
  }

  await ActivityLog.logAuth(req.user, 'admin_user_update', true, {
    targetUserId: id,
    changes: updates,
  });

  res.json({
    success: true,
    message: 'User updated successfully',
  });
};

/**
 * Delete/deactivate user
 */
const deleteUser = async (req, res) => {
  const { id } = req.params;

  const user = await User.findById(id);
  if (!user) {
    throw new NotFoundError('User not found');
  }

  if (user.role === 'super_admin') {
    throw new BadRequestError('Cannot delete super admin');
  }

  user.isActive = false;
  await user.save();

  await ActivityLog.logAuth(req.user, 'admin_user_delete', true, {
    targetUserId: id,
  });

  res.json({
    success: true,
    message: 'User deactivated successfully',
  });
};

/**
 * Get lodge owners (admin). Filter by verificationStatus to review requests.
 */
const getOwners = async (req, res) => {
  const { status, search, page = 1, limit = 50 } = req.query;

  const query = {};
  if (status) query.verificationStatus = status;
  if (search) {
    query.$or = [
      { fullName: { $regex: search, $options: 'i' } },
      { phone: { $regex: search, $options: 'i' } },
      { businessName: { $regex: search, $options: 'i' } },
    ];
  }

  const owners = await LodgeOwner.find(query)
    .select('-password -refreshToken')
    .sort({ createdAt: -1 })
    .skip((page - 1) * limit)
    .limit(parseInt(limit))
    .lean();

  const total = await LodgeOwner.countDocuments(query);
  const ownerIds = owners.map((owner) => owner._id);
  const lodges = ownerIds.length
    ? await Lodge.find({ owner: { $in: ownerIds } }).select('owner').lean()
    : [];
  const lodgeCount = new Map();
  lodges.forEach((lodge) => {
    const key = String(lodge.owner);
    lodgeCount.set(key, (lodgeCount.get(key) || 0) + 1);
  });

  res.json({
    success: true,
    data: {
      owners: owners.map((owner) => ({
        ...owner,
        lodgeCount: lodgeCount.get(String(owner._id)) || 0,
      })),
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
 * Approve, reject or suspend a lodge owner account (admin).
 */
const updateOwnerVerification = async (req, res) => {
  const { id } = req.params;
  const { action, notes, reason } = req.body;

  if (!['approve', 'reject', 'suspend'].includes(action)) {
    throw new BadRequestError('Invalid action');
  }

  const owner = await LodgeOwner.findById(id);
  if (!owner) {
    throw new NotFoundError('Lodge owner not found');
  }

  const note = String(notes || reason || '').trim();
  if (action !== 'approve' && !note) {
    throw new BadRequestError(action === 'reject' ? 'Rejection reason is required' : 'Suspend reason is required');
  }

  if (action === 'approve') {
    owner.verificationStatus = 'approved';
    if (note) owner.verificationNotes = note;
  } else {
    owner.verificationStatus = action === 'reject' ? 'rejected' : 'suspended';
    owner.verificationNotes = note;
  }
  owner.verifiedBy = req.user._id;
  owner.verifiedAt = new Date();
  await owner.save();

  const title = action === 'approve' ? 'Account Approved!' : action === 'reject' ? 'Account Request Rejected' : 'Account Suspended';
  const message = action === 'approve'
    ? 'The admin approved your lodge owner account. You can now log in to the Yadadri Stay Owner app and add your lodge.'
    : action === 'reject'
      ? `Your lodge owner request was rejected. Reason: ${note}`
      : `Your lodge owner account is suspended. Reason: ${note}`;

  await Notification.createNotification({
    user: owner._id,
    type: action === 'approve' ? 'owner_approved' : 'owner_rejected',
    title,
    message,
    priority: 'high',
  });

  await ActivityLog.logAuth(req.user, 'owner_verification', true, {
    targetUserId: id,
    action,
    notes: note,
    ip: req.ip,
  });

  res.json({
    success: true,
    message: action === 'approve' ? 'Lodge owner approved' : action === 'reject' ? 'Lodge owner request rejected' : 'Lodge owner suspended',
    data: { owner: { id: owner._id, verificationStatus: owner.verificationStatus } },
  });
};

/**
 * Get all lodges
 */
const getLodges = async (req, res) => {
  const { status, page = 1, limit = 20, search } = req.query;

  const query = {};
  if (status) query.status = status;
  if (search) {
    query.$or = [
      { name: { $regex: search, $options: 'i' } },
      { 'address.city': { $regex: search, $options: 'i' } },
    ];
  }

  const lodges = await Lodge.find(query)
    .populate('owner', 'fullName phone email verificationStatus')
    .sort({ createdAt: -1 })
    .skip((page - 1) * limit)
    .limit(parseInt(limit));

  const total = await Lodge.countDocuments(query);
  const lodgeIds = lodges.map((lodge) => lodge._id);

  const [roomCategories, bookingCounts] = await Promise.all([
    RoomCategory.find({ lodge: { $in: lodgeIds } }).sort({ displayOrder: 1, 'pricing.basePrice': 1 }),
    Booking.aggregate([
      { $match: { lodge: { $in: lodgeIds } } },
      { $group: { _id: '$lodge', count: { $sum: 1 } } },
    ]),
  ]);

  const categoriesByLodge = new Map();
  roomCategories.forEach((category) => {
    const key = String(category.lodge);
    if (!categoriesByLodge.has(key)) categoriesByLodge.set(key, []);
    categoriesByLodge.get(key).push(category);
  });
  const bookingCountMap = new Map(bookingCounts.map((item) => [String(item._id), item.count || 0]));

  const lodgesWithStats = lodges.map((lodge) => {
    const categories = categoriesByLodge.get(String(lodge._id)) || [];
    return {
      ...lodge.toObject(),
      roomCategories: categories,
      roomCount: categories.reduce((sum, category) => sum + (category.totalRooms || 0), 0),
      bookingCount: bookingCountMap.get(String(lodge._id)) || 0,
    };
  });

  res.json({
    success: true,
    data: {
      lodges: lodgesWithStats,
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
 * Get lodge by ID
 */
const getLodgeById = async (req, res) => {
  const { id } = req.params;

  const lodge = await Lodge.findById(id)
    .populate('owner', 'fullName phone email verificationStatus bankDetails')
    .populate('roomCategories');

  if (!lodge) {
    throw new NotFoundError('Lodge not found');
  }

  res.json({
    success: true,
    data: { lodge },
  });
};

/**
 * Approve lodge
 */
const approveLodge = async (req, res) => {
  const { id } = req.params;

  const lodge = await Lodge.findById(id);
  if (!lodge) {
    throw new NotFoundError('Lodge not found');
  }

  if (lodge.status === 'approved') {
    throw new BadRequestError('Lodge is already approved');
  }

  lodge.status = 'approved';
  lodge.approvedBy = req.user._id;
  lodge.approvedAt = new Date();
  lodge.publishedAt = new Date();
  await lodge.save();

  await Notification.createNotification({
    user: lodge.owner,
    type: 'lodge_approved',
    title: 'Lodge Approved!',
    message: `Your lodge "${lodge.name}" has been approved and is now visible to customers.`,
    relatedEntity: { entityType: 'lodge', entityId: lodge._id },
    priority: 'high',
  });

  const LodgeOwner = require('../models/LodgeOwner');
  const ownerProfile = await LodgeOwner.findOne({ _id: lodge.owner });
  if (ownerProfile) {
    ownerProfile.verificationStatus = 'approved';
    ownerProfile.verifiedBy = req.user._id;
    ownerProfile.verifiedAt = new Date();
    await ownerProfile.save();
  }

  await ActivityLog.logLodge(req.user, lodge, 'approve', { ip: req.ip });

  res.json({
    success: true,
    message: 'Lodge approved successfully',
    data: { lodge },
  });
};

/**
 * Reject lodge
 */
const rejectLodge = async (req, res) => {
  const { id } = req.params;
  const { reason } = req.body;

  if (!reason) {
    throw new BadRequestError('Rejection reason is required');
  }

  const lodge = await Lodge.findById(id);
  if (!lodge) {
    throw new NotFoundError('Lodge not found');
  }

  lodge.status = 'rejected';
  lodge.rejectedBy = req.user._id;
  lodge.rejectedAt = new Date();
  lodge.rejectionReason = reason;
  await lodge.save();

  await Notification.createNotification({
    user: lodge.owner,
    type: 'lodge_rejected',
    title: 'Lodge Rejected',
    message: `Your lodge "${lodge.name}" was rejected. Reason: ${reason}`,
    relatedEntity: { entityType: 'lodge', entityId: lodge._id },
    priority: 'high',
  });

  await ActivityLog.logLodge(req.user, lodge, 'reject', { rejectionReason: reason, ip: req.ip });

  res.json({
    success: true,
    message: 'Lodge rejected',
    data: { lodge },
  });
};

/**
 * Update lodge status
 */
const updateLodgeStatus = async (req, res) => {
  const { id } = req.params;
  const { status } = req.body;

  const validStatuses = ['draft', 'pending_approval', 'approved', 'rejected', 'suspended', 'deactivated'];
  if (!validStatuses.includes(status)) {
    throw new BadRequestError('Invalid status');
  }

  const lodge = await Lodge.findById(id);
  if (!lodge) {
    throw new NotFoundError('Lodge not found');
  }

  const oldStatus = lodge.status;
  lodge.status = status;

  if (status === 'approved' && oldStatus !== 'approved') {
    lodge.approvedBy = req.user._id;
    lodge.approvedAt = new Date();
    lodge.publishedAt = new Date();
  }

  await lodge.save();

  await ActivityLog.logLodge(req.user, lodge, 'status_change', {
    oldStatus,
    newStatus: status,
    ip: req.ip,
  });

  res.json({
    success: true,
    message: 'Lodge status updated',
    data: { lodge },
  });
};

/**
 * Get all bookings
 */
const getBookings = async (req, res) => {
  const { status, lodgeId, customerId, page = 1, limit = 50 } = req.query;

  const query = {};
  if (status) query.status = status;
  if (lodgeId) query.lodge = lodgeId;
  if (customerId) query.customer = customerId;

  const bookings = await Booking.find(query)
    .populate('customer', 'fullName phone email')
    .populate('lodge', 'name')
    .populate('roomCategory', 'name')
    .populate('payment', 'paymentId status amount')
    .sort({ createdAt: -1 })
    .skip((page - 1) * limit)
    .limit(parseInt(limit));

  const total = await Booking.countDocuments(query);

  res.json({
    success: true,
    data: {
      bookings,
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
 * Get all payments (read-only transactions list)
 */
const getPayments = async (req, res) => {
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
    .populate('booking', 'bookingId checkInDate checkOutDate status')
    .populate('customer', 'fullName phone email')
    .populate('lodge', 'name contact')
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
 * Get all complaints
 */
const getComplaints = async (req, res) => {
  const { status, category, priority, page = 1, limit = 50 } = req.query;

  const query = {};
  if (status) query.status = status;
  if (category) query.category = category;
  if (priority) query.priority = priority;

  const complaints = await Complaint.find(query)
    .populate('customer', 'fullName phone email')
    .populate('lodge', 'name')
    .populate('booking', 'bookingId')
    .populate('assignedTo', 'fullName')
    .sort({ priority: -1, createdAt: 1 })
    .skip((page - 1) * limit)
    .limit(parseInt(limit));

  const total = await Complaint.countDocuments(query);

  res.json({
    success: true,
    data: {
      complaints,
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
 * Get all transport requests
 */
const getTransportRequests = async (req, res) => {
  const { status, page = 1, limit = 50 } = req.query;

  const query = {};
  if (status) query.status = status;

  const requests = await TransportRequest.find(query)
    .populate('customer', 'fullName phone')
    .populate('booking', 'bookingId lodge')
    .populate('assignedTo', 'fullName')
    .sort({ preferredDateTime: 1 })
    .skip((page - 1) * limit)
    .limit(parseInt(limit));

  const total = await TransportRequest.countDocuments(query);

  res.json({
    success: true,
    data: {
      requests,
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
 * Get pending reviews
 */
const getPendingReviews = async (req, res) => {
  const { page = 1, limit = 20 } = req.query;

  const reviews = await Review.find({ status: 'pending' })
    .populate('customer', 'fullName phone')
    .populate('lodge', 'name')
    .populate('booking', 'checkInDate checkOutDate bookingId')
    .sort({ createdAt: 1 })
    .skip((page - 1) * limit)
    .limit(parseInt(limit));

  const total = await Review.countDocuments({ status: 'pending' });

  res.json({
    success: true,
    data: {
      reviews,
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
 * Approve review
 */
const approveReview = async (req, res) => {
  const { id } = req.params;
  const { notes } = req.body;

  const review = await Review.findById(id);
  if (!review) {
    throw new NotFoundError('Review not found');
  }

  await review.approve(req.user._id, notes || '');

  await Notification.createNotification({
    user: review.customer,
    type: 'review_approved',
    title: 'Review Approved',
    message: `Your review for ${review.lodge.name} has been approved and is now visible.`,
    relatedEntity: { entityType: 'review', entityId: review._id },
    priority: 'normal',
  });

  await ActivityLog.log({
    user: req.user._id,
    userRole: req.user.role,
    userName: req.user.fullName,
    action: 'approve_review',
    actionCategory: 'review',
    entityType: 'review',
    entityId: review._id,
    description: `Approved review for ${review.lodge.name}`,
    ip: req.ip,
  });

  res.json({
    success: true,
    message: 'Review approved successfully',
    data: { review },
  });
};

/**
 * Reject review
 */
const rejectReview = async (req, res) => {
  const { id } = req.params;
  const { notes } = req.body;

  if (!notes) {
    throw new BadRequestError('Rejection reason is required');
  }

  const review = await Review.findById(id);
  if (!review) {
    throw new NotFoundError('Review not found');
  }

  await review.reject(req.user._id, notes);

  await Notification.createNotification({
    user: review.customer,
    type: 'review_approved',
    title: 'Review Rejected',
    message: `Your review for ${review.lodge.name} was rejected. Reason: ${notes}`,
    relatedEntity: { entityType: 'review', entityId: review._id },
    priority: 'normal',
  });

  await ActivityLog.log({
    user: req.user._id,
    userRole: req.user.role,
    userName: req.user.fullName,
    action: 'reject_review',
    actionCategory: 'review',
    entityType: 'review',
    entityId: review._id,
    description: `Rejected review for ${review.lodge.name}. Reason: ${notes}`,
    ip: req.ip,
  });

  res.json({
    success: true,
    message: 'Review rejected',
    data: { review },
  });
};

/**
 * Get all settlements
 */
const getSettlements = async (req, res) => {
  const { status, lodgeOwnerId, lodgeId, page = 1, limit = 50 } = req.query;

  const query = {};
  if (status) query.status = status;
  if (lodgeOwnerId) query.lodgeOwner = lodgeOwnerId;
  if (lodgeId) query.lodge = lodgeId;

  const settlements = await Settlement.find(query)
    .populate('lodgeOwner', 'fullName phone email')
    .populate('lodge', 'name')
    .populate('booking', 'bookingId checkInDate checkOutDate')
    .populate('payment', 'paymentId')
    .populate('processedBy', 'fullName')
    .sort({ createdAt: -1 })
    .skip((page - 1) * limit)
    .limit(parseInt(limit));

  const total = await Settlement.countDocuments(query);

  res.json({
    success: true,
    data: {
      settlements,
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
 * Complete settlement
 */
const completeSettlement = async (req, res) => {
  const { id } = req.params;
  const { transactionRef, paymentMethod = 'bank_transfer' } = req.body;

  if (!transactionRef) {
    throw new BadRequestError('Transaction reference is required');
  }

  const settlement = await Settlement.findById(id);
  if (!settlement) {
    throw new NotFoundError('Settlement not found');
  }

  if (!['pending', 'processing'].includes(settlement.status)) {
    throw new BadRequestError('Settlement cannot be completed in current state');
  }

  await settlement.complete(req.user._id, transactionRef, paymentMethod);

  await Notification.createNotification({
    user: settlement.lodgeOwner,
    type: 'settlement_processed',
    title: 'Settlement Completed',
    message: `Settlement ${settlement.settlementId} of ₹${settlement.settlementAmount} has been processed.`,
    relatedEntity: { entityType: 'settlement', entityId: settlement._id },
    priority: 'high',
  });

  await ActivityLog.log({
    user: req.user._id,
    userRole: req.user.role,
    userName: req.user.fullName,
    action: 'complete_settlement',
    actionCategory: 'settlement',
    entityType: 'settlement',
    entityId: settlement._id,
    entityName: settlement.settlementId,
    description: `Completed settlement ${settlement.settlementId} with transaction ${transactionRef}`,
    metadata: { transactionRef, paymentMethod },
    ip: req.ip,
  });

  res.json({
    success: true,
    message: 'Settlement completed successfully',
    data: { settlement },
  });
};

module.exports = {
  getDashboard,
  getUsers,
  getUserById,
  updateUser,
  deleteUser,
  getOwners,
  updateOwnerVerification,
  getLodges,
  getLodgeById,
  approveLodge,
  rejectLodge,
  updateLodgeStatus,
  getBookings,
  getPayments,
  getComplaints,
  getTransportRequests,
  getPendingReviews,
  approveReview,
  rejectReview,
  getSettlements,
  completeSettlement,
};