/**
 * Browser-level test for the customer web Payment page.
 *
 * Starts a temporary MongoDB, the backend API, a local Razorpay-compatible order
 * endpoint, and the customer web Vite dev server. Chrome then opens the real
 * /payment/:bookingId page and completes the flow through a local Razorpay
 * checkout stub (the external checkout.js is intercepted; the backend signature
 * check is real HMAC verification).
 *
 * Run from backend/: npm run test:browser
 * Optional: CHROME_PATH=/path/to/chrome npm run test:browser
 */
const assert = require('assert');
const crypto = require('crypto');
const fs = require('fs');
const http = require('http');
const net = require('net');
const path = require('path');
const { spawn } = require('child_process');

const backendDir = path.resolve(__dirname, '../..');
const repoDir = path.resolve(backendDir, '..');
const customerWebDir = path.join(repoDir, 'customer-web');

process.env.NODE_ENV = 'test';
process.env.JWT_SECRET = 'browser-test-jwt-secret-000000000000000000';
process.env.JWT_REFRESH_SECRET = 'browser-test-refresh-secret-000000000000';
process.env.JWT_EXPIRES_IN = '1d';
process.env.JWT_REFRESH_EXPIRES_IN = '7d';
process.env.RAZORPAY_KEY_ID = 'rzp_test_browser';
process.env.RAZORPAY_KEY_SECRET = 'browser_test_razorpay_secret';
process.env.RAZORPAY_WEBHOOK_SECRET = 'browser_test_webhook_secret';
process.env.SMS_DEV_MODE = 'true';
delete process.env.SENT_API_KEY;
delete process.env.SENT_OTP_TEMPLATE_ID;
process.env.OTP_TTL_SECONDS = '600';
process.env.OTP_RESEND_SECONDS = '1';
process.env.OTP_MAX_PER_HOUR = '100';
process.env.DISABLE_RATE_LIMIT = 'true';
process.env.CLOUDINARY_CLOUD_NAME = '';
process.env.CLOUDINARY_API_KEY = '';
process.env.CLOUDINARY_API_SECRET = '';

const mongoose = require('mongoose');
const { chromium } = require('playwright-core');
const { MongoMemoryServer } = require('mongodb-memory-server');

const { LodgeOwner, Lodge, RoomCategory, RoomInventory, Booking, Payment } = require('../../src/models');

const datePlus = (days) => {
  const d = new Date();
  d.setUTCHours(0, 0, 0, 0);
  d.setUTCDate(d.getUTCDate() + days);
  return d.toISOString().slice(0, 10);
};

const signPayment = (orderId, paymentId) =>
  crypto.createHmac('sha256', process.env.RAZORPAY_KEY_SECRET).update(`${orderId}|${paymentId}`).digest('hex');

const getFreePort = () =>
  new Promise((resolve, reject) => {
    const srv = net.createServer();
    srv.on('error', reject);
    srv.listen(0, '127.0.0.1', () => {
      const { port } = srv.address();
      srv.close(() => resolve(port));
    });
  });

const waitForHttp = async (url, timeoutMs = 30000) => {
  const start = Date.now();
  while (Date.now() - start < timeoutMs) {
    try {
      const res = await fetch(url);
      if (res.ok) return;
    } catch {
      // Server not ready yet.
    }
    await new Promise((resolve) => setTimeout(resolve, 300));
  }
  throw new Error(`Timed out waiting for ${url}`);
};

const findChrome = () => {
  const candidates = [
    process.env.CHROME_PATH,
    process.platform === 'win32' && 'C:\\Program Files\\Google\\Chrome\\Application\\chrome.exe',
    process.platform === 'win32' && 'C:\\Program Files (x86)\\Google\\Chrome\\Application\\chrome.exe',
    process.platform === 'win32' && 'C:\\Program Files (x86)\\Microsoft\\Edge\\Application\\msedge.exe',
    process.platform === 'win32' && 'C:\\Program Files\\Microsoft\\Edge\\Application\\msedge.exe',
    process.platform === 'darwin' && '/Applications/Google Chrome.app/Contents/MacOS/Google Chrome',
    process.platform === 'linux' && '/usr/bin/google-chrome',
    process.platform === 'linux' && '/usr/bin/chromium',
    process.platform === 'linux' && '/usr/bin/chromium-browser',
  ].filter(Boolean);
  return candidates.find((candidate) => fs.existsSync(candidate));
};

const main = async () => {
  let mongoServer;
  let apiServer;
  let razorpayStub;
  let viteProcess;
  let browser;
  const logs = [];

  try {
    // Local Razorpay-compatible order endpoint.
    const razorpayOrders = [];
    razorpayStub = http.createServer((req, res) => {
      if (req.method === 'POST' && req.url === '/orders') {
        const expectedAuth = `Basic ${Buffer.from(`${process.env.RAZORPAY_KEY_ID}:${process.env.RAZORPAY_KEY_SECRET}`).toString('base64')}`;
        if (req.headers.authorization !== expectedAuth) {
          res.writeHead(401, { 'Content-Type': 'application/json' });
          res.end(JSON.stringify({ error: { description: 'Invalid API key' } }));
          return;
        }
        let body = '';
        req.on('data', (chunk) => { body += chunk; });
        req.on('end', () => {
          const payload = JSON.parse(body || '{}');
          const order = {
            id: `order_test_browser_${razorpayOrders.length + 1}`,
            entity: 'order',
            amount: payload.amount,
            currency: payload.currency || 'INR',
            receipt: payload.receipt,
            status: 'created',
          };
          razorpayOrders.push({ order, payload });
          res.writeHead(200, { 'Content-Type': 'application/json' });
          res.end(JSON.stringify(order));
        });
        return;
      }
      res.writeHead(404, { 'Content-Type': 'application/json' });
      res.end(JSON.stringify({ error: { description: 'Not found' } }));
    });
    await new Promise((resolve) => razorpayStub.listen(0, '127.0.0.1', resolve));
    process.env.RAZORPAY_API_BASE_URL = `http://127.0.0.1:${razorpayStub.address().port}`;

    // Real MongoDB + real backend app, no mocked API layer.
    const systemBinary = process.env.MONGOMS_SYSTEM_BINARY || 'C:\\Program Files\\MongoDB\\Server\\8.0\\bin\\mongod.exe';
    const mongoOptions = fs.existsSync(systemBinary) ? { binary: { systemBinary } } : {};
    mongoServer = await MongoMemoryServer.create(mongoOptions);
    await mongoose.connect(mongoServer.getUri());

    const server = require('../../src/server');
    apiServer = server.httpServer;
    await new Promise((resolve) => apiServer.listen(0, '127.0.0.1', resolve));
    const apiBase = `http://127.0.0.1:${apiServer.address().port}`;

    // Fixtures: approved owner, lodge and room category with inventory.
    const owner = await LodgeOwner.create({
      phone: '9111100001',
      fullName: 'Browser Test Owner',
      password: 'OwnerPass123',
      isVerified: true,
      verificationStatus: 'approved',
    });
    const lodge = await Lodge.create({
      owner: owner._id,
      name: 'Browser Test Lodge',
      description: 'Lodge used by the Payment page browser test',
      shortDescription: 'Clean rooms near the temple',
      address: {
        street: 'Temple Road',
        city: 'Yadadri',
        state: 'Telangana',
        pincode: '508116',
        coordinates: [78.9417, 17.0833],
      },
      contact: { phone: '9876543210' },
      images: [{ url: 'https://example.test/lodge.jpg', publicId: 'test/lodge', isPrimary: true, order: 0 }],
      status: 'approved',
    });
    const category = await RoomCategory.create({
      lodge: lodge._id,
      name: 'Deluxe AC Room',
      type: 'deluxe',
      acType: 'ac',
      capacity: { adults: 2, children: 1, maxOccupancy: 3 },
      pricing: { basePrice: 1000, weekendPrice: 1200 },
      totalRooms: 6,
      pricingRules: { advancePercentage: 25 },
    });
    const inventoryStart = new Date();
    const inventoryEnd = new Date();
    inventoryEnd.setDate(inventoryEnd.getDate() + 60);
    await RoomInventory.ensureInventoryForRange(
      lodge._id,
      category._id,
      inventoryStart,
      inventoryEnd,
      category.totalRooms,
      { basePrice: 1000, weekendPrice: 1200, currency: 'INR' }
    );

    // Customer session and booking over the real API.
    const json = async (urlPath, options = {}) => {
      const res = await fetch(`${apiBase}${urlPath}`, {
        ...options,
        headers: { 'Content-Type': 'application/json', ...(options.headers || {}) },
      });
      const body = await res.json().catch(() => ({}));
      return { status: res.status, body };
    };
    const otpRes = await json('/api/auth/otp/request', {
      method: 'POST',
      body: JSON.stringify({ phone: '9000000101', purpose: 'register', role: 'customer' }),
    });
    assert.strictEqual(otpRes.status, 200, `OTP request failed: ${JSON.stringify(otpRes.body)}`);
    const verifyRes = await json('/api/auth/otp/verify', {
      method: 'POST',
      body: JSON.stringify({
        phone: '9000000101',
        code: otpRes.body.data.devCode,
        purpose: 'register',
        role: 'customer',
        fullName: 'Browser Customer',
      }),
    });
    assert.strictEqual(verifyRes.status, 200, `OTP verify failed: ${JSON.stringify(verifyRes.body)}`);
    const { accessToken, refreshToken, user } = verifyRes.body.data;

    const bookingRes = await json('/api/bookings', {
      method: 'POST',
      headers: { Authorization: `Bearer ${accessToken}` },
      body: JSON.stringify({
        lodgeId: String(lodge._id),
        roomCategoryId: String(category._id),
        guests: { adults: 2, children: 0 },
        rooms: 1,
        checkInDate: datePlus(5),
        checkOutDate: datePlus(7),
      }),
    });
    assert.strictEqual(bookingRes.status, 201, `Booking create failed: ${JSON.stringify(bookingRes.body)}`);
    const booking = bookingRes.body.data.booking;
    const advanceAmount = booking.pricing.advanceAmount;
    assert.ok(advanceAmount > 0, 'Advance amount must be positive');

    // Customer web dev server with the API pointed at the test backend.
    const webPort = await getFreePort();
    const webUrl = `http://127.0.0.1:${webPort}`;
    const viteBin = path.join(customerWebDir, 'node_modules', 'vite', 'bin', 'vite.js');
    viteProcess = spawn(
      process.execPath,
      [viteBin, '--host', '127.0.0.1', '--port', String(webPort), '--strictPort'],
      {
        cwd: customerWebDir,
        env: { ...process.env, VITE_API_URL: `${apiBase}/api` },
        stdio: ['ignore', 'pipe', 'pipe'],
      }
    );
    viteProcess.stdout.on('data', (chunk) => logs.push(String(chunk)));
    viteProcess.stderr.on('data', (chunk) => logs.push(String(chunk)));
    await waitForHttp(webUrl);

    const chromePath = findChrome();
    assert.ok(chromePath, 'Chrome/Edge not found. Set CHROME_PATH to run the browser test.');
    browser = await chromium.launch({ executablePath: chromePath, headless: true });
    const context = await browser.newContext();
    const page = await context.newPage();
    page.on('pageerror', (error) => logs.push(`PAGE ERROR: ${error.message}`));

    // Local Razorpay checkout script stub. It records the checkout config and
    // lets the test deliver the signed handler payload (or a failure event).
    const razorpayStubScript = `
      window.Razorpay = class {
        constructor(options) {
          this.options = options;
          this.handlers = {};
          window.__razorpayCheckout = this;
        }
        on(event, callback) {
          this.handlers[event] = callback;
        }
        open() {
          window.__razorpayOpened = true;
        }
      };
    `;
    await context.route('https://checkout.razorpay.com/v1/checkout.js', (route) =>
      route.fulfill({ status: 200, contentType: 'application/javascript', body: razorpayStubScript })
    );

    await context.addInitScript(({ token, refresh, customer }) => {
      localStorage.setItem('token', token);
      localStorage.setItem('refreshToken', refresh);
      localStorage.setItem('user', JSON.stringify(customer));
    }, { token: accessToken, refresh: refreshToken, customer: user });

    await page.goto(`${webUrl}/payment/${booking.id}`, { waitUntil: 'domcontentloaded' });
    await page.getByRole('heading', { name: 'Pay Advance' }).waitFor();
    await page.getByText(`Booking ${booking.bookingId}`).waitFor();

    const payButton = page.getByRole('button', { name: /with Razorpay/i });
    await payButton.waitFor();
    assert.match(await payButton.innerText(), /with Razorpay/i);
    const pageText = await page.locator('body').innerText();
    assert.ok(pageText.includes('Payments are processed by Razorpay'), 'Razorpay secure payment note is missing');
    assert.ok(!/UPI ID|upload screenshot|scan with UPI|payment screenshot/i.test(pageText), 'Legacy manual UPI UI text found');

    // Attempt 1: checkout opens with the backend order, then a bad signature is rejected.
    await payButton.click();
    await page.waitForFunction(() => window.__razorpayOpened === true && window.__razorpayCheckout);
    const firstCheckout = await page.evaluate(() => {
      const opts = window.__razorpayCheckout.options;
      return {
        key: opts.key,
        amount: opts.amount,
        currency: opts.currency,
        orderId: opts.order_id,
        description: opts.description,
        prefill: opts.prefill,
        hasDismiss: typeof opts.modal?.ondismiss === 'function',
        hasHandler: typeof opts.handler === 'function',
      };
    });
    assert.strictEqual(firstCheckout.key, process.env.RAZORPAY_KEY_ID);
    assert.strictEqual(firstCheckout.amount, advanceAmount * 100);
    assert.strictEqual(firstCheckout.currency, 'INR');
    assert.match(firstCheckout.orderId, /^order_test_browser_/);
    assert.strictEqual(firstCheckout.prefill.name, 'Browser Customer');
    assert.strictEqual(firstCheckout.prefill.contact, '9000000101');
    assert.ok(firstCheckout.hasDismiss && firstCheckout.hasHandler);
    assert.strictEqual(razorpayOrders.length, 1);
    assert.strictEqual(razorpayOrders[0].order.id, firstCheckout.orderId);
    assert.strictEqual(razorpayOrders[0].payload.amount, advanceAmount * 100);

    await page.evaluate(({ orderId }) => {
      window.__razorpayCheckout.options.handler({
        razorpay_order_id: orderId,
        razorpay_payment_id: 'pay_test_bad_signature',
        razorpay_signature: 'not-a-valid-signature',
      });
    }, { orderId: firstCheckout.orderId });
    await page.getByText('Payment could not be verified').first().waitFor();
    await page.waitForFunction(() => {
      const btn = Array.from(document.querySelectorAll('button')).find((b) => /with Razorpay/i.test(b.textContent));
      return btn && !btn.disabled;
    });
    const afterBadAttempt = await json(`/api/bookings/${booking.id}`, {
      headers: { Authorization: `Bearer ${accessToken}` },
    });
    assert.strictEqual(afterBadAttempt.body.data.booking.status, 'pending_payment');
    assert.strictEqual(afterBadAttempt.body.data.booking.payment.status, 'awaiting_payment');

    // Attempt 2: retry with a valid signature confirms the payment and redirects.
    await payButton.click();
    await page.waitForFunction(
      (previousOrderId) => window.__razorpayCheckout?.options?.order_id &&
        window.__razorpayCheckout.options.order_id !== previousOrderId,
      firstCheckout.orderId
    );
    const secondOrderId = await page.evaluate(() => window.__razorpayCheckout.options.order_id);
    assert.strictEqual(razorpayOrders.length, 2);
    const goodPaymentId = 'pay_test_browser_success';
    const signature = signPayment(secondOrderId, goodPaymentId);
    await page.evaluate(({ orderId, paymentId, sig }) => {
      window.__razorpayCheckout.options.handler({
        razorpay_order_id: orderId,
        razorpay_payment_id: paymentId,
        razorpay_signature: sig,
      });
    }, { orderId: secondOrderId, paymentId: goodPaymentId, sig: signature });

    await page.waitForURL(`**/booking-confirmation/${booking.id}`);
    await page.getByRole('heading', { name: 'Booking Details' }).waitFor();
    const confirmationText = await page.locator('body').innerText();
    assert.ok(confirmationText.includes('Confirmed'), 'Confirmed status is missing on confirmation page');
    assert.ok(confirmationText.includes(booking.bookingId), 'Booking ID is missing on confirmation page');

    const finalBooking = await json(`/api/bookings/${booking.id}`, {
      headers: { Authorization: `Bearer ${accessToken}` },
    });
    assert.strictEqual(finalBooking.body.data.booking.status, 'confirmed');
    assert.strictEqual(finalBooking.body.data.booking.payment.status, 'verified');

    const paymentRecord = await Payment.findOne({ 'gateway.orderId': secondOrderId });
    assert.ok(paymentRecord, 'Payment record must exist for the second order');
    assert.strictEqual(paymentRecord.status, 'verified');
    assert.strictEqual(paymentRecord.gateway.paymentId, goodPaymentId);
    assert.strictEqual(paymentRecord.gateway.status, 'captured');
    const bookingRecord = await Booking.findById(booking.id);
    assert.strictEqual(bookingRecord.status, 'confirmed');

    console.log('BROWSER_PAYMENT_PAGE_PASS');
    console.log(`- Opened real /payment/${booking.id} with customer session`);
    console.log(`- Razorpay checkout stub opened with key, amount ${advanceAmount * 100} paise, order ${firstCheckout.orderId}`);
    console.log('- Bad signature rejected on the page; booking stayed pending');
    console.log(`- Retry with order ${secondOrderId} and valid signature redirected to confirmation`);
    console.log('- Backend booking = confirmed, payment = verified/captured');
  } catch (error) {
    if (logs.length) {
      console.error('--- captured logs ---');
      console.error(logs.join('').slice(-4000));
    }
    throw error;
  } finally {
    if (browser) await browser.close().catch(() => {});
    if (viteProcess) {
      viteProcess.kill();
      if (process.platform === 'win32' && viteProcess.pid) {
        spawn('taskkill', ['/pid', String(viteProcess.pid), '/T', '/F'], { stdio: 'ignore' });
      }
    }
    if (apiServer && apiServer.listening) await new Promise((resolve) => apiServer.close(resolve));
    await mongoose.disconnect().catch(() => {});
    if (mongoServer) await mongoServer.stop().catch(() => {});
    if (razorpayStub) await new Promise((resolve) => razorpayStub.close(resolve)).catch(() => {});
  }
};

main().catch((error) => {
  console.error('BROWSER_PAYMENT_PAGE_FAIL');
  console.error(error);
  process.exit(1);
});
