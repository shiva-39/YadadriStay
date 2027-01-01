/**
 * Settings Controller
 * Handles platform settings management
 */

const AdminSettings = require('../models/AdminSettings');
const Notification = require('../models/Notification');
const ActivityLog = require('../models/ActivityLog');
const { BadRequestError } = require('../utils/errors');

/**
 * Get all platform settings
 */
const getSettings = async (req, res) => {
  const settings = await AdminSettings.getSettings();

  res.json({
    success: true,
    data: { settings: settings.toObject() },
  });
};

/**
 * Get specific settings section
 */
const getSettingsSection = async (req, res) => {
  const { section } = req.params;

  const validSections = [
    'business', 'payments', 'timings', 'booking', 'cancellation',
    'commissions', 'lodgeApproval', 'reviews', 'notifications',
    'security', 'rateLimiting', 'upload', 'temple', 'features',
    'contact', 'legal',
  ];

  if (!validSections.includes(section)) {
    throw new BadRequestError('Invalid settings section');
  }

  const sectionData = await AdminSettings.getSection(section);

  res.json({
    success: true,
    data: { section, settings: sectionData },
  });
};

/**
 * Update platform settings
 */
const updateSettings = async (req, res) => {
  const settings = await AdminSettings.updateSettings(req.body, req.user._id);

  await ActivityLog.log({
    user: req.user._id,
    userRole: req.user.role,
    userName: req.user.fullName,
    action: 'update_settings',
    actionCategory: 'settings',
    entityType: 'admin_settings',
    // The settings document uses a fixed string id, so keep it as a name.
    entityName: String(settings._id),
    description: 'Updated platform settings',
    metadata: { sections: Object.keys(req.body) },
    ip: req.ip,
  });

  res.json({
    success: true,
    message: 'Settings updated successfully',
    data: { settings: settings.toObject() },
  });
};

/**
 * Update specific settings section
 */
const updateSettingsSection = async (req, res) => {
  const { section } = req.params;

  const validSections = [
    'business', 'payments', 'timings', 'booking', 'cancellation',
    'commissions', 'lodgeApproval', 'reviews', 'notifications',
    'security', 'rateLimiting', 'upload', 'temple', 'features',
    'contact', 'legal',
  ];

  if (!validSections.includes(section)) {
    throw new BadRequestError('Invalid settings section');
  }

  const updates = { [section]: req.body };
  const settings = await AdminSettings.updateSettings(updates, req.user._id);

  await ActivityLog.log({
    user: req.user._id,
    userRole: req.user.role,
    userName: req.user.fullName,
    action: 'update_settings_section',
    actionCategory: 'settings',
    entityType: 'admin_settings',
    // The settings document uses a fixed string id, so keep it as a name.
    entityName: String(settings._id),
    description: `Updated ${section} settings`,
    metadata: { section },
    ip: req.ip,
  });

  res.json({
    success: true,
    message: `${section} settings updated successfully`,
    data: { settings: settings.toObject() },
  });
};

/**
 * Get public platform settings (no auth required)
 */
const getPublicSettings = async (req, res) => {
  const settings = await AdminSettings.getSettings();

  // Return only public-safe settings
  const publicSettings = {
    platformName: settings.platformName,
    platformTagline: settings.platformTagline,
    supportEmail: settings.supportEmail,
    supportPhone: settings.supportPhone,
    defaultCommissionRate: settings.defaultCommissionRate,
    taxPercentage: settings.taxPercentage,
    platformFeePercentage: settings.platformFeePercentage,
    supportedLanguages: settings.supportedLanguages,
    defaultLanguage: settings.defaultLanguage,
    defaultCurrency: settings.defaultCurrency,
    payments: {
      defaultAdvancePercentage: settings.payments.defaultAdvancePercentage,
      acceptedMethods: settings.payments.acceptedMethods,
    },
    booking: {
      minAdvanceBookingDays: settings.booking.minAdvanceBookingDays,
      maxAdvanceBookingDays: settings.booking.maxAdvanceBookingDays,
      cancellationPolicy: settings.booking.cancellationPolicy,
    },
  };

  res.json({
    success: true,
    data: publicSettings,
  });
};

module.exports = {
  getSettings,
  getSettingsSection,
  updateSettings,
  updateSettingsSection,
  getPublicSettings,
};