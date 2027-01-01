/**
 * Payment Gateway Service
 * Razorpay orders, payment signature checks and webhook signature checks.
 * Nothing here runs until RAZORPAY_KEY_ID and RAZORPAY_KEY_SECRET are set.
 */

const crypto = require('crypto');
const axios = require('axios');

const DEFAULT_RAZORPAY_API = 'https://api.razorpay.com/v1';

const getConfig = () => {
  const keyId = (process.env.RAZORPAY_KEY_ID || '').trim();
  const keySecret = (process.env.RAZORPAY_KEY_SECRET || '').trim();
  const webhookSecret = (process.env.RAZORPAY_WEBHOOK_SECRET || '').trim();
  const apiBaseUrl = (process.env.RAZORPAY_API_BASE_URL || DEFAULT_RAZORPAY_API).trim().replace(/\/$/, '');
  return {
    keyId,
    keySecret,
    webhookSecret,
    apiBaseUrl,
    enabled: Boolean(keyId && keySecret),
  };
};

const isEnabled = () => getConfig().enabled;

/** Compares two hex strings without leaking timing information. */
const safeEqual = (a, b) => {
  const bufA = Buffer.from(String(a || ''), 'utf8');
  const bufB = Buffer.from(String(b || ''), 'utf8');
  if (bufA.length !== bufB.length) return false;
  return crypto.timingSafeEqual(bufA, bufB);
};

/**
 * Creates a Razorpay order. Amount must be in paise.
 */
const createOrder = async ({ amount, currency = 'INR', receipt, notes = {} }) => {
  const { keyId, keySecret, apiBaseUrl } = getConfig();
  if (!keyId || !keySecret) {
    throw new Error('Payment gateway is not configured');
  }

  const response = await axios.post(
    `${apiBaseUrl}/orders`,
    {
      amount: Math.round(amount),
      currency,
      receipt,
      notes,
      payment_capture: 1,
    },
    {
      auth: { username: keyId, password: keySecret },
      timeout: 15000,
    }
  );

  return response.data;
};

/**
 * Checks the signature the checkout sends back after a payment:
 * HMAC_SHA256(order_id + "|" + payment_id, key_secret)
 */
const verifyPaymentSignature = ({ orderId, paymentId, signature }) => {
  const { keySecret } = getConfig();
  if (!keySecret || !orderId || !paymentId || !signature) return false;

  const expected = crypto
    .createHmac('sha256', keySecret)
    .update(`${orderId}|${paymentId}`)
    .digest('hex');

  return safeEqual(expected, signature);
};

/**
 * Checks the X-Razorpay-Signature header of a webhook against the raw body.
 */
const verifyWebhookSignature = (rawBody, signature) => {
  const { webhookSecret } = getConfig();
  if (!webhookSecret || !signature || !rawBody) return false;

  const expected = crypto
    .createHmac('sha256', webhookSecret)
    .update(rawBody)
    .digest('hex');

  return safeEqual(expected, signature);
};

module.exports = {
  getConfig,
  isEnabled,
  createOrder,
  verifyPaymentSignature,
  verifyWebhookSignature,
};
