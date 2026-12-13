/**
 * SMS Service
 * Sends the login OTP with the Sent API (https://docs.sent.dm).
 * Nothing is sent until SENT_API_KEY and SENT_OTP_TEMPLATE_ID are set.
 */

const axios = require('axios');
const { ServiceUnavailableError, ExternalServiceError } = require('../utils/errors');

const getConfig = () => {
  const apiKey = (process.env.SENT_API_KEY || '').trim();
  const templateId = (process.env.SENT_OTP_TEMPLATE_ID || '').trim();
  const baseUrl = (process.env.SENT_BASE_URL || 'https://api.sent.dm').trim().replace(/\/$/, '');
  return { apiKey, templateId, baseUrl, configured: Boolean(apiKey && templateId) };
};

const isConfigured = () => getConfig().configured;

/**
 * The database stores 10 digit Indian numbers; the API wants +91.
 */
const toE164 = (phone) => {
  const digits = String(phone || '').replace(/\D/g, '');
  return `+91${digits.slice(-10)}`;
};

/**
 * Sends the OTP text message. Throws when SMS is not set up or the send fails.
 */
const sendOtp = async (phone, code) => {
  const { apiKey, templateId, baseUrl, configured } = getConfig();
  if (!configured) {
    throw new ServiceUnavailableError(
      'SMS sending is not set up yet. Set SENT_API_KEY and SENT_OTP_TEMPLATE_ID.'
    );
  }

  try {
    const response = await axios.post(
      `${baseUrl}/v3/messages`,
      {
        to: [toE164(phone)],
        channel: ['sms'],
        template: {
          id: templateId,
          parameters: { otp: String(code), code: String(code) },
        },
      },
      {
        headers: {
          'x-api-key': apiKey,
          'Content-Type': 'application/json',
        },
        timeout: 20000,
      }
    );
    return response.data;
  } catch (error) {
    const detail =
      error.response?.data?.message ||
      error.response?.data?.error ||
      error.message ||
      'SMS provider error';
    throw new ExternalServiceError(`Could not send the OTP by SMS: ${detail}`);
  }
};

module.exports = {
  isConfigured,
  sendOtp,
  toE164,
};
