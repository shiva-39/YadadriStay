// Runs before any application module is loaded by Jest.
process.env.NODE_ENV = 'test';
process.env.JWT_SECRET = process.env.JWT_SECRET || 'test-jwt-secret-for-integration-suite-000000';
process.env.JWT_REFRESH_SECRET = process.env.JWT_REFRESH_SECRET || 'test-refresh-secret-for-integration-suite-0000';
process.env.JWT_EXPIRES_IN = '1d';
process.env.JWT_REFRESH_EXPIRES_IN = '7d';
process.env.RAZORPAY_KEY_ID = 'rzp_test_local_suite';
process.env.RAZORPAY_KEY_SECRET = 'test_razorpay_secret';
process.env.RAZORPAY_WEBHOOK_SECRET = 'test_razorpay_webhook_secret';
process.env.SMS_DEV_MODE = 'true';
delete process.env.SENT_API_KEY;
delete process.env.SENT_OTP_TEMPLATE_ID;
process.env.OTP_TTL_SECONDS = '300';
process.env.OTP_RESEND_SECONDS = '1';
process.env.OTP_MAX_PER_HOUR = '100';
process.env.DISABLE_RATE_LIMIT = 'true';
process.env.CLOUDINARY_CLOUD_NAME = '';
process.env.CLOUDINARY_API_KEY = '';
process.env.CLOUDINARY_API_SECRET = '';
