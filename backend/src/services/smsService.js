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
  const paramName = (process.env.SENT_OTP_TEMPLATE_PARAM || 'var_1').trim();
  const baseUrl = (process.env.SENT_BASE_URL || 'https://api.sent.dm').trim().replace(/\/$/, '');
  return { apiKey, templateId, paramName, baseUrl, configured: Boolean(apiKey && templateId) };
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
 * The API accepts a message and then blocks or drops it, so the reply alone is
 * not proof. Wait a moment and read the real status, and return the reason.
 */
const readBlockReason = async (messageId, apiKey, baseUrl) => {
  const headers = { 'x-api-key': apiKey };
  await new Promise((resolve) => setTimeout(resolve, 1500));

  const status = await axios.get(`${baseUrl}/v3/messages/${messageId}`, {
    headers,
    timeout: 10000,
  });
  const state = status.data?.data?.status;
  if (!state || !['BLOCKED', 'FAILED', 'CANCELLED'].includes(state)) {
    return null;
  }

  let reason = '';
  try {
    const activities = await axios.get(`${baseUrl}/v3/messages/${messageId}/activities`, {
      headers,
      timeout: 10000,
    });
    const list = activities.data?.data?.activities || [];
    const blocked = list.find((entry) => entry.reason || entry.reason_code);
    reason = [blocked?.reason_code, blocked?.reason].filter(Boolean).join(': ');
  } catch (error) {
    reason = '';
  }

  return `${state}${reason ? ` (${reason})` : ''}`;
};

/**
 * Sends the OTP text message. Throws when SMS is not set up or the send fails.
 */
const sendOtp = async (phone, code) => {
  const { apiKey, templateId, paramName, baseUrl, configured } = getConfig();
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
          // The template names its one variable; a wrong name sends an empty code.
          parameters: { [paramName]: String(code) },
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
    const messageId = response.data?.data?.recipients?.[0]?.message_id;
    if (messageId) {
      let blocked = null;
      try {
        blocked = await readBlockReason(messageId, apiKey, baseUrl);
      } catch (error) {
        blocked = null;
      }
      if (blocked) {
        console.error(`SMS to ${toE164(phone)} not delivered: ${blocked}`);
        throw new ExternalServiceError(
          `Could not send the OTP by SMS: the SMS service rejected the message (${blocked}).`
        );
      }
    }

    return response.data;
  } catch (error) {
    if (error instanceof ExternalServiceError) {
      throw error;
    }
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
