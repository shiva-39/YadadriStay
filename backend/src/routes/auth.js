/**
 * Authentication Routes
 * Login, register, token refresh, logout
 */

const express = require('express');
const { body } = require('express-validator');
const router = express.Router();

const authController = require('../controllers/authController');
const otpController = require('../controllers/otpController');
const { authenticate } = require('../middleware/auth');
const { handleValidation, rules } = require('../middleware/validation');
const { catchAsync } = require('../middleware/errorHandler');

/**
 * @route POST /api/auth/register
 * @desc Password sign up is turned off. Customers sign up with an OTP.
 * @access Public
 */
router.post('/register', (req, res) => {
  res.status(410).json({
    success: false,
    message: 'Password sign up is turned off. Please sign up with an OTP.',
  });
});

/**
 * @route POST /api/auth/login
 * @desc Password login is turned off. Everyone logs in with an OTP.
 * @access Public
 */
router.post('/login', (req, res) => {
  res.status(410).json({
    success: false,
    message: 'Password login is turned off. Please log in with an OTP.',
  });
});

/**
 * @route POST /api/auth/otp/request
 * @desc Send a 6 digit login OTP to a mobile number
 * @access Public
 */
router.post('/otp/request', rules.otpRequest, handleValidation, catchAsync(otpController.requestOtp));

/**
 * @route POST /api/auth/otp/verify
 * @desc Check the OTP and log in, or register a new customer
 * @access Public
 */
router.post('/otp/verify', rules.otpVerify, handleValidation, catchAsync(otpController.verifyOtp));

/**
 * @route POST /api/auth/refresh
 * @desc Refresh access token
 * @access Public
 */
router.post('/refresh', rules.refreshToken, handleValidation, catchAsync(authController.refreshToken));

/**
 * @route POST /api/auth/logout
 * @desc Logout user
 * @access Private
 */
router.post('/logout', authenticate, catchAsync(authController.logout));

/**
 * @route GET /api/auth/me
 * @desc Get current user profile
 * @access Private
 */
router.get('/me', authenticate, catchAsync(authController.getMe));

/**
 * @route PUT /api/auth/me
 * @desc Update current user profile
 * @access Private
 */
router.put('/me', authenticate, rules.updateProfile, handleValidation, catchAsync(authController.updateProfile));

/**
 * @route PUT /api/auth/change-password
 * @desc Change password
 * @access Private
 */
router.put('/change-password', authenticate, (req, res) => {
  res.status(410).json({
    success: false,
    message: 'Passwords are not used. Please log in with an OTP.',
  });
});

/**
 * @route POST /api/auth/forgot-password
 * @desc Request password reset (placeholder - would need email/SMS)
 * @access Public
 */
router.post('/forgot-password', catchAsync(authController.forgotPassword));

/**
 * @route POST /api/auth/reset-password
 * @desc Reset password (placeholder)
 * @access Public
 */
router.post('/reset-password', catchAsync(authController.resetPassword));

module.exports = router;