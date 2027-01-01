/**
 * Payment Routes
 * Razorpay gateway payments only
 */

const express = require('express');
const router = express.Router();

const paymentController = require('../controllers/paymentController');
const { authenticate } = require('../middleware/auth');
const { requireCustomer, requireSuperAdmin } = require('../middleware/authorization');
const { catchAsync } = require('../middleware/errorHandler');

/**
 * @route POST /api/payments/webhook/razorpay
 * @desc Gateway webhook: payment captured or failed (signature checked, no login, raw body)
 * @access Public
 */
router.post('/webhook/razorpay', catchAsync(paymentController.gatewayWebhook));

/**
 * @route GET /api/payments
 * @desc Get user's payments
 * @access Private (Customer)
 */
router.get('/', authenticate, requireCustomer, catchAsync(paymentController.getMyPayments));

// Admin routes (read-only payment history)
router.get('/admin', authenticate, requireSuperAdmin, catchAsync(paymentController.getAdminPayments));
router.get('/admin/stats', authenticate, requireSuperAdmin, catchAsync(paymentController.getPaymentStats));

/**
 * @route POST /api/payments/booking/:bookingId/gateway-order
 * @desc Create a gateway order for the advance amount
 * @access Private (Customer)
 */
router.post('/booking/:bookingId/gateway-order', authenticate, requireCustomer, catchAsync(paymentController.createGatewayOrder));

/**
 * @route GET /api/payments/booking/:bookingId/status
 * @desc Payment and booking state to poll after the checkout closes
 * @access Private (Customer, Lodge Owner, Admin)
 */
router.get('/booking/:bookingId/status', authenticate, catchAsync(paymentController.getGatewayStatus));

/**
 * @route GET /api/payments/booking/:bookingId
 * @desc Get payment for booking
 * @access Private (Customer, Lodge Owner, Admin)
 */
router.get('/booking/:bookingId', authenticate, catchAsync(paymentController.getPaymentByBooking));

/**
 * @route POST /api/payments/gateway/verify
 * @desc Confirm the payment from the signed checkout result
 * @access Private (Customer)
 */
router.post('/gateway/verify', authenticate, requireCustomer, catchAsync(paymentController.verifyGatewayPayment));

/**
 * @route GET /api/payments/:id
 * @desc Get payment details
 * @access Private (Customer, Lodge Owner, Admin)
 */
router.get('/:id', authenticate, catchAsync(paymentController.getPaymentById));

module.exports = router;
