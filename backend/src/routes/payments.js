/**
 * Payment Routes
 * Payment submission and verification
 */

const express = require('express');
const router = express.Router();

const paymentController = require('../controllers/paymentController');
const { authenticate } = require('../middleware/auth');
const { authorize, requireCustomer, requireSuperAdmin } = require('../middleware/authorization');
const { catchAsync } = require('../middleware/errorHandler');
const { handleValidation, rules } = require('../middleware/validation');
const { uploadPaymentScreenshot, handleUploadError } = require('../middleware/upload');

/**
 * @route POST /api/payments
 * @desc Submit payment evidence
 * @access Private (Customer)
 */
router.post('/', authenticate, requireCustomer, uploadPaymentScreenshot, handleUploadError, rules.submitPayment, handleValidation, catchAsync(paymentController.submitPayment));

/**
 * @route GET /api/payments
 * @desc Get user's payments
 * @access Private (Customer)
 */
router.get('/', authenticate, requireCustomer, catchAsync(paymentController.getMyPayments));

/**
 * @route GET /api/payments/:id
 * @desc Get payment details
 * @access Private (Customer, Lodge Owner, Admin)
 */
router.get('/:id', authenticate, catchAsync(paymentController.getPaymentById));

/**
 * @route GET /api/payments/booking/:bookingId
 * @desc Get payment for booking
 * @access Private (Customer, Lodge Owner, Admin)
 */
router.get('/booking/:bookingId', authenticate, catchAsync(paymentController.getPaymentByBooking));

/**
 * @route GET /api/payments/booking/:bookingId/options
 * @desc Get payment options for a booking
 * @access Private (Customer)
 */
router.get('/booking/:bookingId/options', authenticate, catchAsync(paymentController.getPaymentOptions));

/**
 * @route POST /api/payments/webhook/razorpay
 * @desc Gateway webhook: payment captured or failed (signature checked, no login)
 * @access Public
 */
router.post('/webhook/razorpay', catchAsync(paymentController.gatewayWebhook));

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
 * @route POST /api/payments/gateway/verify
 * @desc Confirm the payment from the signed checkout result
 * @access Private (Customer)
 */
router.post('/gateway/verify', authenticate, requireCustomer, catchAsync(paymentController.verifyGatewayPayment));

/**
 * @route POST /api/payments/:id/verify
 * @desc Verify or reject payment (Android app compatibility)
 * @access Private (Super Admin)
 */
router.post('/:id/verify', authenticate, requireSuperAdmin, rules.verifyPayment, handleValidation, catchAsync(paymentController.verifyPayment));

// Admin routes
router.use('/admin', authenticate, requireSuperAdmin);

/**
 * @route GET /api/payments/admin/pending
 * @desc Get pending payment verifications
 * @access Private (Super Admin)
 */
router.get('/admin/pending', catchAsync(paymentController.getPendingVerifications));

/**
 * @route PUT /api/payments/admin/:id/verify
 * @desc Verify or reject payment
 * @access Private (Super Admin)
 */
router.put('/admin/:id/verify', rules.verifyPayment, handleValidation, catchAsync(paymentController.verifyPayment));

/**
 * @route GET /api/payments/admin/stats
 * @desc Get payment statistics
 * @access Private (Super Admin)
 */
router.get('/admin/stats', catchAsync(paymentController.getPaymentStats));

module.exports = router;