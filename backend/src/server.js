/**
 * Yadadri Stay - Backend Server Entry Point
 * Main application bootstrap and configuration
 */

require('dotenv').config();

const express = require('express');
const mongoose = require('mongoose');
const cors = require('cors');
const helmet = require('helmet');
const compression = require('compression');
const morgan = require('morgan');
const cookieParser = require('cookie-parser');
const rateLimit = require('express-rate-limit');
const { createServer } = require('http');
const { Server } = require('socket.io');
const path = require('path');

// Import configurations and utilities
const { connectDB } = require('./config/database');
const { errorHandler, notFound } = require('./middleware/errorHandler');
const { setupSocketHandlers } = require('./utils/socket');
const syncRoutes = require('./routes/sync');
const { trackChanges } = require('./utils/sync');
const { startBookingExpiryJob, stopBookingExpiryJob } = require('./jobs/bookingExpiry');

// Import routes
const authRoutes = require('./routes/auth');
const userRoutes = require('./routes/users');
const lodgeRoutes = require('./routes/lodges');
const roomRoutes = require('./routes/rooms');
const inventoryRoutes = require('./routes/inventory');
const bookingRoutes = require('./routes/bookings');
const offlineBookingRoutes = require('./routes/offlineBookings');
const paymentRoutes = require('./routes/payments');
const settlementRoutes = require('./routes/settlements');
const reviewRoutes = require('./routes/reviews');
const transportRoutes = require('./routes/transport');
const complaintRoutes = require('./routes/complaints');
const notificationRoutes = require('./routes/notifications');
const adminRoutes = require('./routes/admin');
const reportRoutes = require('./routes/reports');
const settingsRoutes = require('./routes/settings');
const activityLogRoutes = require('./routes/activityLogs');
const uploadRoutes = require('./routes/upload');

// Initialize Express app
const app = express();
const httpServer = createServer(app);

// Socket.IO setup
// Live sync events carry no personal data, so every web/mobile origin may listen.
const io = new Server(httpServer, {
  cors: {
    origin: '*',
    methods: ['GET', 'POST'],
  },
});

// Make io accessible in routes
app.set('io', io);
// Tests call the HTTP app directly. Socket timers would keep Jest open.
if (process.env.NODE_ENV !== 'test') {
  setupSocketHandlers(io);
}

// Security middleware
app.use(helmet({
  crossOriginResourcePolicy: { policy: 'cross-origin' },
  contentSecurityPolicy: false, // Disable for development, configure for production
}));

// CORS configuration
const corsOptions = {
  origin: function (origin, callback) {
    const cleanOrigin = String(origin || '').replace(/\/$/, '');
    const allowedOrigins = [
      process.env.ADMIN_DASHBOARD_URL,
      process.env.OWNER_DASHBOARD_URL,
      process.env.CUSTOMER_WEB_URL,
      'http://localhost:3000',
      'http://localhost:5173',
      'http://localhost:5174',
      'http://localhost:5175',
      'http://localhost:5176',
      'http://localhost:5177',
    ]
      .filter(Boolean)
      .flatMap((value) => String(value).split(','))
      .map((value) => value.trim().replace(/\/$/, ''))
      .filter(Boolean);

    // Allow requests with no origin (mobile apps, Postman, etc.)
    if (!origin) return callback(null, true);

    const isLocalDevOrigin =
      process.env.NODE_ENV !== 'production' &&
      /^http:\/\/(localhost|127\.0\.0\.1)(:\d+)?$/i.test(cleanOrigin);

    if (allowedOrigins.includes(cleanOrigin) || isLocalDevOrigin) {
      callback(null, true);
    } else {
      callback(new Error('Not allowed by CORS'));
    }
  },
  credentials: true,
  methods: ['GET', 'POST', 'PUT', 'PATCH', 'DELETE', 'OPTIONS'],
  allowedHeaders: ['Content-Type', 'Authorization', 'X-Requested-With'],
};

app.use(cors(corsOptions));
app.options('*', cors(corsOptions));

// Gateway webhooks must be checked against the exact bytes sent, so keep the raw body
// for this one path before the JSON parser runs.
app.use('/api/payments/webhook/razorpay', express.raw({ type: '*/*', limit: '1mb' }));

// Body parsing middleware (MUST be before rate limiters)
app.use(express.json({ limit: '10mb' }));
app.use(express.urlencoded({ extended: true, limit: '10mb' }));
app.use(cookieParser());
app.use(compression());

// Live sync: public state endpoint (mounted before the rate limiter so
// clients can poll it cheaply) and a change broadcast after every write.
app.use('/api/sync', syncRoutes);
app.use('/api', trackChanges);

// Rate limiting configuration
const isTestEnv = process.env.NODE_ENV === 'test';
const isDevelopment = process.env.NODE_ENV === 'development';
const disableRateLimit = process.env.DISABLE_RATE_LIMIT === 'true';

// Skip rate limiting entirely if disabled
if (!disableRateLimit) {
  // Global rate limiter - relaxed for development and test environments
  const globalMaxRequests = isTestEnv ? 10000 : isDevelopment ? 1000 : (parseInt(process.env.RATE_LIMIT_MAX_REQUESTS) || 100);
  const limiter = rateLimit({
    windowMs: parseInt(process.env.RATE_LIMIT_WINDOW_MS) || 15 * 60 * 1000,
    max: globalMaxRequests,
    message: {
      success: false,
      message: 'Too many requests from this IP, please try again later.',
    },
    standardHeaders: true,
    legacyHeaders: false,
    // Skip successful requests from counting towards limit in development
    skipSuccessfulRequests: isDevelopment,
    // Skip failed requests from counting towards limit in development
    skipFailedRequests: isDevelopment,
  });
  app.use('/api/', limiter);

  // Stricter rate limiting for auth endpoints - relaxed for development and test
  const authMaxRequests = isTestEnv ? 1000 : isDevelopment ? 100 : (parseInt(process.env.AUTH_RATE_LIMIT_MAX_REQUESTS) || 50);
  const authLimiter = rateLimit({
    windowMs: 15 * 60 * 1000,
    max: authMaxRequests,
    message: {
      success: false,
      message: 'Too many authentication attempts, please try again later.',
    },
    skipSuccessfulRequests: isDevelopment,
    skipFailedRequests: isDevelopment,
  });
  app.use('/api/auth/login', authLimiter);
  app.use('/api/auth/register', authLimiter);
  app.use('/api/auth/otp/request', authLimiter);
  app.use('/api/auth/otp/verify', authLimiter);
}

// Logging
if (process.env.NODE_ENV !== 'test') {
  app.use(morgan('combined'));
}

// Static files for uploads
app.use('/uploads', express.static(path.join(__dirname, '../uploads')));

// Health check endpoint
app.get('/health', (req, res) => {
  res.status(200).json({
    success: true,
    message: 'Yadadri Stay API is running',
    timestamp: new Date().toISOString(),
    environment: process.env.NODE_ENV,
    version: process.env.npm_package_version || '1.0.0',
  });
});

// API Routes
app.use('/api/auth', authRoutes);
app.use('/api/users', userRoutes);
app.use('/api/lodges', lodgeRoutes);
app.use('/api/rooms', roomRoutes);
app.use('/api/inventory', inventoryRoutes);
app.use('/api/bookings', bookingRoutes);
app.use('/api/offline-bookings', offlineBookingRoutes);
app.use('/api/payments', paymentRoutes);
app.use('/api/settlements', settlementRoutes);
app.use('/api/reviews', reviewRoutes);
app.use('/api/transport', transportRoutes);
app.use('/api/complaints', complaintRoutes);
app.use('/api/notifications', notificationRoutes);
app.use('/api/admin', adminRoutes);
app.use('/api/reports', reportRoutes);
app.use('/api/settings', settingsRoutes);
app.use('/api/activity-logs', activityLogRoutes);
app.use('/api/upload', uploadRoutes);

// 404 handler
app.use(notFound);

// Global error handler
app.use(errorHandler);

// Connect to database and start server
const PORT = process.env.PORT || 5000;

const startServer = async () => {
  try {
    await connectDB();

    // Expire unpaid bookings after 10 minutes and release their rooms.
    startBookingExpiryJob(io);

    httpServer.listen(PORT, () => {
      console.log(`
╔══════════════════════════════════════════════════════════════╗
║                    YADADRI STAY BACKEND                       ║
╠══════════════════════════════════════════════════════════════╣
║  Server running on port ${PORT}                                 ║
║  Environment: ${process.env.NODE_ENV || 'development'}                            ║
║  API Base URL: ${process.env.API_BASE_URL || `http://localhost:${PORT}/api`}        ║
║  Health Check: http://localhost:${PORT}/health                        ║
╚══════════════════════════════════════════════════════════════╝
      `);
    });
  } catch (error) {
    console.error('Failed to start server:', error);
    process.exit(1);
  }
};

// Handle graceful shutdown
process.on('SIGTERM', async () => {
  console.log('SIGTERM received. Shutting down gracefully...');
  stopBookingExpiryJob();
  httpServer.close(async () => {
    await mongoose.connection.close();
    console.log('Server closed. Database connection closed.');
    process.exit(0);
  });
});

process.on('SIGINT', async () => {
  console.log('SIGINT received. Shutting down gracefully...');
  stopBookingExpiryJob();
  httpServer.close(async () => {
    await mongoose.connection.close();
    console.log('Server closed. Database connection closed.');
    process.exit(0);
  });
});

// Handle unhandled promise rejections
process.on('unhandledRejection', (err) => {
  console.error('Unhandled Rejection:', err);
  httpServer.close(async () => {
    await mongoose.connection.close();
    process.exit(1);
  });
});

// Handle uncaught exceptions
process.on('uncaughtException', (err) => {
  console.error('Uncaught Exception:', err);
  process.exit(1);
});

// Only start server if not in test mode (tests will import app and test directly)
if (process.env.NODE_ENV !== 'test') {
  startServer();
}

module.exports = { app, httpServer, io };