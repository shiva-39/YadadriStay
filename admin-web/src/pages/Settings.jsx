import { useState, useEffect } from 'react';
import api from '../services/api';
import { useRealtime } from '../services/sync';
import toast from 'react-hot-toast';
import {
  Settings as SettingsIcon,
  CreditCard,
  Shield,
  Bell,
  Globe,
  Save,
  Loader2,
  Info,
} from 'lucide-react';

const TABS = [
  { id: 'general', label: 'General & Contact', icon: SettingsIcon },
  { id: 'payments', label: 'UPI & Payments', icon: CreditCard },
  { id: 'booking', label: 'Booking Rules', icon: Globe },
  { id: 'security', label: 'Security', icon: Shield },
  { id: 'notifications', label: 'Notifications', icon: Bell },
];

export default function Settings() {
  const [activeTab, setActiveTab] = useState('general');
  const [loading, setLoading] = useState(true);
  const [saving, setSaving] = useState(false);
  const [settings, setSettings] = useState({
    upi: { vpa: '', businessName: 'Yadadri Stay' },
    payments: { defaultAdvancePercentage: 10, verificationTimeoutHours: 24, refundPolicy: 'no_refund' },
    booking: { inventoryLockMinutes: 10, maxAdvanceBookingDays: 90, minStayDuration: 1, maxStayDuration: 30 },
    timings: { defaultCheckInTime: '12:00', defaultCheckOutTime: '11:00' },
    commissions: { platformCommissionPercentage: 0, gstOnCommission: 18, defaultSettlementCycle: 'monthly' },
    features: {
      maintenanceMode: false,
      maintenanceMessage: '',
      enableCustomerRegistration: true,
      enableLodgeRegistration: true,
      enableReviews: true,
      enableTransport: true,
      enableComplaints: true,
    },
    notifications: { enablePush: false, enableEmail: false, enableSMS: false, enableWhatsApp: false },
    security: {
      maxLoginAttempts: 5,
      lockoutDurationMinutes: 30,
      sessionTimeoutHours: 168,
      jwtExpiryDays: 7,
      refreshTokenExpiryDays: 30,
      requirePhoneVerification: false,
    },
    contact: { supportPhone: '', supportEmail: '', supportWhatsApp: '', officeAddress: '', officeHours: '' },
  });

  const fetchSettings = async ({ silent = false } = {}) => {
    if (!silent) setLoading(true);
    try {
      const response = await api.get('/settings');
      const data = response.data.data?.settings || {};
      setSettings((prev) => ({
        upi: { ...prev.upi, ...(data.upi || {}) },
        payments: { ...prev.payments, ...(data.payments || {}) },
        booking: { ...prev.booking, ...(data.booking || {}) },
        timings: { ...prev.timings, ...(data.timings || {}) },
        commissions: { ...prev.commissions, ...(data.commissions || {}) },
        features: { ...prev.features, ...(data.features || {}) },
        notifications: { ...prev.notifications, ...(data.notifications || {}) },
        security: { ...prev.security, ...(data.security || {}) },
        contact: { ...prev.contact, ...(data.contact || {}) },
      }));
    } catch (error) {
      console.error('Failed to fetch settings:', error);
      if (!silent) toast.error(error.response?.data?.message || 'Failed to load settings');
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    fetchSettings();
  }, []);

  useRealtime(() => fetchSettings({ silent: true }), { entities: ['settings'] });

  const handleSave = async () => {
    setSaving(true);
    try {
      await api.put('/settings', settings);
      toast.success('Settings saved successfully!');
    } catch (error) {
      console.error('Failed to save settings:', error);
      toast.error(error.response?.data?.message || 'Failed to save settings');
    } finally {
      setSaving(false);
    }
  };

  const setField = (section, key, value) => {
    setSettings((prev) => ({ ...prev, [section]: { ...prev[section], [key]: value } }));
  };

  const renderTabContent = () => {
    switch (activeTab) {
      case 'general':
        return (
          <div className="space-y-6">
            <div className="card">
              <div className="card-header">
                <h3 className="font-semibold text-gray-900">Feature Controls</h3>
              </div>
              <div className="card-body space-y-3">
                {[
                  ['enableCustomerRegistration', 'Allow new customer sign-ups'],
                  ['enableLodgeRegistration', 'Allow new lodge owner sign-ups'],
                  ['enableReviews', 'Allow customer reviews'],
                  ['enableTransport', 'Allow transport requests'],
                  ['enableComplaints', 'Allow complaints'],
                  ['maintenanceMode', 'Maintenance mode (disable bookings)'],
                ].map(([key, label]) => (
                  <label key={key} className="flex items-center gap-3 cursor-pointer">
                    <input
                      type="checkbox"
                      checked={!!settings.features[key]}
                      onChange={(e) => setField('features', key, e.target.checked)}
                      className="w-4 h-4 rounded border-gray-300 text-primary-600 focus:ring-primary-500"
                    />
                    <span className="text-sm text-gray-700">{label}</span>
                  </label>
                ))}
                <div>
                  <label className="label">Maintenance message</label>
                  <input
                    type="text"
                    value={settings.features.maintenanceMessage || ''}
                    onChange={(e) => setField('features', 'maintenanceMessage', e.target.value)}
                    className="input-field"
                  />
                </div>
              </div>
            </div>

            <div className="card">
              <div className="card-header">
                <h3 className="font-semibold text-gray-900">Contact & Support</h3>
              </div>
              <div className="card-body grid grid-cols-1 md:grid-cols-2 gap-4">
                <div>
                  <label className="label">Support phone</label>
                  <input
                    type="text"
                    value={settings.contact.supportPhone || ''}
                    onChange={(e) => setField('contact', 'supportPhone', e.target.value)}
                    className="input-field"
                  />
                </div>
                <div>
                  <label className="label">Support email</label>
                  <input
                    type="email"
                    value={settings.contact.supportEmail || ''}
                    onChange={(e) => setField('contact', 'supportEmail', e.target.value)}
                    className="input-field"
                  />
                </div>
                <div>
                  <label className="label">Support WhatsApp</label>
                  <input
                    type="text"
                    value={settings.contact.supportWhatsApp || ''}
                    onChange={(e) => setField('contact', 'supportWhatsApp', e.target.value)}
                    className="input-field"
                  />
                </div>
                <div>
                  <label className="label">Office hours</label>
                  <input
                    type="text"
                    value={settings.contact.officeHours || ''}
                    onChange={(e) => setField('contact', 'officeHours', e.target.value)}
                    className="input-field"
                  />
                </div>
                <div className="md:col-span-2">
                  <label className="label">Office address</label>
                  <textarea
                    value={settings.contact.officeAddress || ''}
                    onChange={(e) => setField('contact', 'officeAddress', e.target.value)}
                    className="input-field"
                    rows={2}
                  />
                </div>
              </div>
            </div>
          </div>
        );

      case 'payments':
        return (
          <div className="card">
            <div className="card-header">
              <h3 className="font-semibold text-gray-900 flex items-center gap-2">
                <CreditCard className="w-5 h-5 text-primary-600" /> UPI & Payment Settings
              </h3>
            </div>
            <div className="card-body grid grid-cols-1 md:grid-cols-2 gap-4">
              <div>
                <label className="label">Platform UPI ID (VPA)</label>
                <input
                  type="text"
                  value={settings.upi.vpa || ''}
                  onChange={(e) => setField('upi', 'vpa', e.target.value)}
                  className="input-field"
                  placeholder="yadadristay@upi"
                />
              </div>
              <div>
                <label className="label">Business name</label>
                <input
                  type="text"
                  value={settings.upi.businessName || ''}
                  onChange={(e) => setField('upi', 'businessName', e.target.value)}
                  className="input-field"
                />
              </div>
              <div>
                <label className="label">Advance percentage</label>
                <input
                  type="number"
                  min="0"
                  max="100"
                  value={settings.payments.defaultAdvancePercentage}
                  onChange={(e) => setField('payments', 'defaultAdvancePercentage', parseFloat(e.target.value) || 0)}
                  className="input-field"
                />
              </div>
              <div>
                <label className="label">Verification timeout (hours)</label>
                <input
                  type="number"
                  min="1"
                  max="168"
                  value={settings.payments.verificationTimeoutHours}
                  onChange={(e) => setField('payments', 'verificationTimeoutHours', parseInt(e.target.value) || 1)}
                  className="input-field"
                />
              </div>
              <div>
                <label className="label">Refund policy</label>
                <select
                  value={settings.payments.refundPolicy}
                  onChange={(e) => setField('payments', 'refundPolicy', e.target.value)}
                  className="input-field"
                >
                  <option value="no_refund">No refund</option>
                  <option value="partial_refund">Partial refund</option>
                  <option value="full_refund">Full refund</option>
                  <option value="custom">Custom</option>
                </select>
              </div>
              <div>
                <label className="label">Platform commission (%)</label>
                <input
                  type="number"
                  min="0"
                  max="50"
                  value={settings.commissions.platformCommissionPercentage}
                  onChange={(e) => setField('commissions', 'platformCommissionPercentage', parseFloat(e.target.value) || 0)}
                  className="input-field"
                />
              </div>
              <div className="md:col-span-2 p-4 bg-primary-50 rounded-2xl border border-primary-100">
                <h4 className="font-medium text-primary-800 mb-1 flex items-center gap-2">
                  <Info className="w-4 h-4" /> Payment flow
                </h4>
                <p className="text-sm text-primary-700">
                  Customers pay the advance by UPI, upload the screenshot, and the admin verifies it here.
                  Unpaid bookings expire after 10 minutes.
                </p>
              </div>
            </div>
          </div>
        );

      case 'booking':
        return (
          <div className="card">
            <div className="card-header">
              <h3 className="font-semibold text-gray-900 flex items-center gap-2">
                <Globe className="w-5 h-5 text-primary-600" /> Booking Rules & Timings
              </h3>
            </div>
            <div className="card-body grid grid-cols-1 md:grid-cols-2 gap-4">
              <div>
                <label className="label">Inventory lock (minutes)</label>
                <input
                  type="number"
                  min="5"
                  max="60"
                  value={settings.booking.inventoryLockMinutes}
                  onChange={(e) => setField('booking', 'inventoryLockMinutes', parseInt(e.target.value) || 10)}
                  className="input-field"
                />
              </div>
              <div>
                <label className="label">Max advance booking (days)</label>
                <input
                  type="number"
                  min="1"
                  max="365"
                  value={settings.booking.maxAdvanceBookingDays}
                  onChange={(e) => setField('booking', 'maxAdvanceBookingDays', parseInt(e.target.value) || 90)}
                  className="input-field"
                />
              </div>
              <div>
                <label className="label">Minimum stay (nights)</label>
                <input
                  type="number"
                  min="1"
                  value={settings.booking.minStayDuration}
                  onChange={(e) => setField('booking', 'minStayDuration', parseInt(e.target.value) || 1)}
                  className="input-field"
                />
              </div>
              <div>
                <label className="label">Maximum stay (nights)</label>
                <input
                  type="number"
                  min="1"
                  max="90"
                  value={settings.booking.maxStayDuration}
                  onChange={(e) => setField('booking', 'maxStayDuration', parseInt(e.target.value) || 30)}
                  className="input-field"
                />
              </div>
              <div>
                <label className="label">Default check-in time</label>
                <input
                  type="time"
                  value={settings.timings.defaultCheckInTime}
                  onChange={(e) => setField('timings', 'defaultCheckInTime', e.target.value)}
                  className="input-field"
                />
              </div>
              <div>
                <label className="label">Default check-out time</label>
                <input
                  type="time"
                  value={settings.timings.defaultCheckOutTime}
                  onChange={(e) => setField('timings', 'defaultCheckOutTime', e.target.value)}
                  className="input-field"
                />
              </div>
            </div>
          </div>
        );

      case 'security':
        return (
          <div className="card">
            <div className="card-header">
              <h3 className="font-semibold text-gray-900 flex items-center gap-2">
                <Shield className="w-5 h-5 text-primary-600" /> Security
              </h3>
            </div>
            <div className="card-body space-y-4">
              <p className="text-sm text-gray-600">
                All logins use OTP on the mobile number. Password login is disabled on the backend.
              </p>
              <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
                <div>
                  <label className="label">Max login attempts</label>
                  <input
                    type="number"
                    min="3"
                    max="10"
                    value={settings.security.maxLoginAttempts}
                    onChange={(e) => setField('security', 'maxLoginAttempts', parseInt(e.target.value) || 5)}
                    className="input-field"
                  />
                </div>
                <div>
                  <label className="label">Lockout duration (minutes)</label>
                  <input
                    type="number"
                    min="5"
                    max="1440"
                    value={settings.security.lockoutDurationMinutes}
                    onChange={(e) => setField('security', 'lockoutDurationMinutes', parseInt(e.target.value) || 30)}
                    className="input-field"
                  />
                </div>
                <div>
                  <label className="label">Session timeout (hours)</label>
                  <input
                    type="number"
                    min="1"
                    max="8760"
                    value={settings.security.sessionTimeoutHours}
                    onChange={(e) => setField('security', 'sessionTimeoutHours', parseInt(e.target.value) || 168)}
                    className="input-field"
                  />
                </div>
                <div>
                  <label className="label">JWT expiry (days)</label>
                  <input
                    type="number"
                    min="1"
                    max="90"
                    value={settings.security.jwtExpiryDays}
                    onChange={(e) => setField('security', 'jwtExpiryDays', parseInt(e.target.value) || 7)}
                    className="input-field"
                  />
                </div>
              </div>
              <label className="flex items-center gap-3 cursor-pointer">
                <input
                  type="checkbox"
                  checked={!!settings.security.requirePhoneVerification}
                  onChange={(e) => setField('security', 'requirePhoneVerification', e.target.checked)}
                  className="w-4 h-4 rounded border-gray-300 text-primary-600 focus:ring-primary-500"
                />
                <span className="text-sm text-gray-700">Require phone verification</span>
              </label>
            </div>
          </div>
        );

      case 'notifications':
        return (
          <div className="card">
            <div className="card-header">
              <h3 className="font-semibold text-gray-900 flex items-center gap-2">
                <Bell className="w-5 h-5 text-primary-600" /> Notification Channels
              </h3>
            </div>
            <div className="card-body space-y-3">
              {[
                ['enablePush', 'Push notifications'],
                ['enableEmail', 'Email notifications'],
                ['enableSMS', 'SMS notifications'],
                ['enableWhatsApp', 'WhatsApp notifications'],
              ].map(([key, label]) => (
                <label key={key} className="flex items-center gap-3 cursor-pointer">
                  <input
                    type="checkbox"
                    checked={!!settings.notifications[key]}
                    onChange={(e) => setField('notifications', key, e.target.checked)}
                    className="w-5 h-5 rounded border-gray-300 text-primary-600 focus:ring-primary-500"
                  />
                  <span className="text-sm text-gray-700">{label}</span>
                </label>
              ))}
            </div>
          </div>
        );

      default:
        return null;
    }
  };

  if (loading) {
    return (
      <div className="flex items-center justify-center h-64">
        <div className="animate-spin rounded-full h-12 w-12 border-4 border-primary-600 border-t-transparent" />
      </div>
    );
  }

  return (
    <div className="space-y-6">
      <div className="flex flex-col sm:flex-row sm:items-center sm:justify-between gap-4">
        <div>
          <h1 className="text-2xl font-bold text-gray-900">Settings</h1>
          <p className="text-gray-600 mt-1">Configure platform settings and preferences</p>
        </div>
        <button onClick={handleSave} disabled={saving} className="btn-primary flex items-center gap-2">
          {saving ? (
            <>
              <Loader2 className="w-4 h-4 animate-spin" /> Saving...
            </>
          ) : (
            <>
              <Save className="w-4 h-4" /> Save Changes
            </>
          )}
        </button>
      </div>

      <div className="card">
        <div className="border-b border-gray-200">
          <nav className="flex gap-1 px-4 overflow-x-auto" aria-label="Settings tabs">
            {TABS.map((tab) => (
              <button
                key={tab.id}
                onClick={() => setActiveTab(tab.id)}
                className={`flex items-center gap-2 px-4 py-3 text-sm font-medium rounded-t-lg transition-colors -mb-px border-b-2 whitespace-nowrap ${
                  activeTab === tab.id
                    ? 'border-primary-600 text-primary-600 bg-primary-50'
                    : 'border-transparent text-gray-500 hover:text-gray-700 hover:bg-gray-50'
                }`}
              >
                <tab.icon className="w-4 h-4" />
                {tab.label}
              </button>
            ))}
          </nav>
        </div>

        <div className="card-body pt-6">{renderTabContent()}</div>
      </div>
    </div>
  );
}
