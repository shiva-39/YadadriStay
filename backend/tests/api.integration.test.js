/**
 * Yadadri Stay API integration suite.
 * Uses a real in-memory MongoDB (real Mongoose models, no mocked layer) and a
 * local Razorpay-compatible order endpoint so the full payment flow is tested
 * over HTTP. Signature checks use real HMAC values from the test secrets.
 */
const http = require('http');
const crypto = require('crypto');
const request = require('supertest');
const mongoose = require('mongoose');
const { MongoMemoryServer } = require('mongodb-memory-server');

const models = require('../src/models');
const {
  User,
  SuperAdmin,
  LodgeOwner,
  Lodge,
  RoomCategory,
  RoomInventory,
  Booking,
  Payment,
  Settlement,
  AdminSettings,
} = models;

let app;
let mongoServer;
let razorpayStub;
let razorpayStubUrl;
let orderCounter = 0;

const api = () => request(app);
const authHeader = (token) => ({ Authorization: `Bearer ${token}` });

const datePlus = (days) => {
  const d = new Date();
  d.setUTCHours(0, 0, 0, 0);
  d.setUTCDate(d.getUTCDate() + days);
  return d.toISOString().slice(0, 10);
};

const signPayment = (orderId, paymentId) =>
  crypto.createHmac('sha256', process.env.RAZORPAY_KEY_SECRET).update(`${orderId}|${paymentId}`).digest('hex');

const signWebhook = (rawBody) =>
  crypto.createHmac('sha256', process.env.RAZORPAY_WEBHOOK_SECRET).update(rawBody).digest('hex');

async function requestOtpCode(phone, purpose = 'login', role) {
  const body = { phone, purpose };
  if (role) body.role = role;
  const res = await api().post('/api/auth/otp/request').send(body);
  expect(res.status).toBe(200);
  expect(res.body.data.devCode).toMatch(/^\d{6}$/);
  return res.body.data.devCode;
}

async function registerCustomer(phone, fullName = 'Test Customer') {
  const code = await requestOtpCode(phone, 'register', 'customer');
  const res = await api().post('/api/auth/otp/verify').send({
    phone,
    code,
    purpose: 'register',
    role: 'customer',
    fullName,
  });
  expect(res.status).toBe(200);
  return res.body.data;
}

async function loginOtp(phone, role) {
  const code = await requestOtpCode(phone, 'login', role);
  const res = await api().post('/api/auth/otp/verify').send({ phone, code, purpose: 'login', role });
  return res;
}

async function createBooking(customerToken, payload) {
  const res = await api()
    .post('/api/bookings')
    .set(authHeader(customerToken))
    .send(payload);
  expect(res.status).toBe(201);
  return res.body.data;
}

// Shared state across the ordered flow tests.
const state = {};

beforeAll(async () => {
  // Local Razorpay-compatible endpoint. It only creates orders and checks Basic auth.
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
        orderCounter += 1;
        res.writeHead(200, { 'Content-Type': 'application/json' });
        res.end(JSON.stringify({
          id: `order_test_${orderCounter}`,
          entity: 'order',
          amount: payload.amount,
          currency: payload.currency || 'INR',
          receipt: payload.receipt,
          status: 'created',
        }));
      });
      return;
    }
    res.writeHead(404, { 'Content-Type': 'application/json' });
    res.end(JSON.stringify({ error: { description: 'Not found' } }));
  });
  await new Promise((resolve) => razorpayStub.listen(0, '127.0.0.1', resolve));
  const { port } = razorpayStub.address();
  razorpayStubUrl = `http://127.0.0.1:${port}`;
  process.env.RAZORPAY_API_BASE_URL = razorpayStubUrl;

  const systemBinary = 'C:\\Program Files\\MongoDB\\Server\\8.0\\bin\\mongod.exe';
  try {
    mongoServer = await MongoMemoryServer.create({ binary: { systemBinary } });
  } catch (error) {
    mongoServer = await MongoMemoryServer.create();
  }
  await mongoose.connect(mongoServer.getUri());
  const server = require('../src/server');
  // Bind first: Node 26 sets the address asynchronously, so supertest needs a listening server.
  await new Promise((resolve) => server.httpServer.listen(0, '127.0.0.1', resolve));
  app = server.httpServer;
});

afterAll(async () => {
  if (app && app.listening) await new Promise((resolve) => app.close(resolve));
  await mongoose.disconnect();
  if (mongoServer) await mongoServer.stop();
  if (razorpayStub) await new Promise((resolve) => razorpayStub.close(resolve));
});

describe('Yadadri Stay production flows', () => {
  test('1. OTP auth: customer register, owner pending -> approve -> login, single admin rule', async () => {
    // Customer OTP sign up returns a session.
    const customer = await registerCustomer('9000000001', 'Asha Customer');
    state.customerToken = customer.accessToken;
    state.customerId = customer.user.id;
    expect(customer.user.role).toBe('customer');
    const me = await api().get('/api/auth/me').set(authHeader(state.customerToken));
    expect(me.status).toBe(200);
    expect(me.body.data.user.phone).toBe('9000000001');

    // Password routes are disabled.
    const oldLogin = await api().post('/api/auth/login').send({ phone: '9000000001', password: 'x' });
    expect(oldLogin.status).toBe(410);

    // Single admin account is seeded directly (first-time setup path).
    const admin = await SuperAdmin.create({
      phone: '9000000009',
      fullName: 'Platform Admin',
      password: 'AdminPass123',
      isVerified: true,
    });
    state.adminId = String(admin._id);
    const adminLogin = await loginOtp('9000000009', 'super_admin');
    expect(adminLogin.status).toBe(200);
    expect(adminLogin.body.data.user.role).toBe('super_admin');
    state.adminToken = adminLogin.body.data.accessToken;

    // Owner sign up goes to pending approval with no session.
    const ownerCode = await requestOtpCode('9000000002', 'register', 'lodge_owner');
    const ownerReg = await api().post('/api/auth/otp/verify').send({
      phone: '9000000002',
      code: ownerCode,
      purpose: 'register',
      role: 'lodge_owner',
      fullName: 'Ravi Owner',
    });
    expect(ownerReg.status).toBe(201);
    expect(ownerReg.body.data.pendingApproval).toBe(true);
    expect(ownerReg.body.data.accessToken).toBeUndefined();
    state.ownerId = ownerReg.body.data.user.id;
    state.ownerPhone = '9000000002';

    // Login before approval is blocked with OWNER_PENDING_APPROVAL.
    const pendingLogin = await api().post('/api/auth/otp/request').send({
      phone: state.ownerPhone,
      purpose: 'login',
      role: 'lodge_owner',
    });
    expect(pendingLogin.status).toBe(403);
    expect(pendingLogin.body.code).toBe('OWNER_PENDING_APPROVAL');

    // Admin lists pending owners and approves.
    const pendingOwners = await api()
      .get('/api/admin/owners?status=pending')
      .set(authHeader(state.adminToken));
    expect(pendingOwners.status).toBe(200);
    expect(pendingOwners.body.data.owners.some((o) => String(o._id || o.id) === state.ownerId)).toBe(true);

    const approve = await api()
      .put(`/api/admin/owners/${state.ownerId}/verification`)
      .set(authHeader(state.adminToken))
      .send({ action: 'approve' });
    expect(approve.status).toBe(200);
    expect(approve.body.data.owner.verificationStatus).toBe('approved');

    // Owner login works after approval.
    const ownerLogin = await loginOtp(state.ownerPhone, 'lodge_owner');
    expect(ownerLogin.status).toBe(200);
    expect(ownerLogin.body.data.user.role).toBe('lodge_owner');
    state.ownerToken = ownerLogin.body.data.accessToken;

    // Admin sign up from the app is forbidden.
    const adminReg = await api().post('/api/auth/otp/request').send({
      phone: '9000000008',
      purpose: 'register',
      role: 'super_admin',
    });
    expect(adminReg.status).toBe(403);

    // Single admin rule: a second active admin blocks admin access.
    const secondAdmin = await SuperAdmin.create({
      phone: '9000000010',
      fullName: 'Second Admin',
      password: 'AdminPass123',
      isVerified: true,
    });
    const blockedDashboard = await api().get('/api/admin/dashboard').set(authHeader(state.adminToken));
    expect(blockedDashboard.status).toBe(403);
    expect(blockedDashboard.body.code).toBe('ADMIN_LOGIN_BLOCKED');
    const blockedSecond = await api().post('/api/auth/otp/request').send({
      phone: '9000000010',
      purpose: 'login',
      role: 'super_admin',
    });
    expect(blockedSecond.status).toBe(403);
    expect(blockedSecond.body.code).toBe('ADMIN_LOGIN_BLOCKED');
    await secondAdmin.deleteOne();
    const restoredDashboard = await api().get('/api/admin/dashboard').set(authHeader(state.adminToken));
    expect(restoredDashboard.status).toBe(200);
  });

  test('2. Owner creates lodge and room category, submits, admin approves', async () => {
    // Customer cannot use owner lodge creation.
    const forbidden = await api()
      .post('/api/lodges/owner')
      .set(authHeader(state.customerToken))
      .send({ name: 'Nope' });
    expect(forbidden.status).toBe(403);

    const createLodge = await api()
      .post('/api/lodges/owner')
      .set(authHeader(state.ownerToken))
      .send({
        name: 'Integration Test Lodge',
        description: 'A lodge used by the automated test suite',
        address: {
          street: 'Temple Road',
          city: 'Yadadri',
          state: 'Telangana',
          pincode: '508116',
          coordinates: [78.9417, 17.0833],
        },
        contact: { phone: '9876543210' },
      });
    expect(createLodge.status).toBe(201);
    state.lodgeId = createLodge.body.data.lodge._id;
    expect(createLodge.body.data.lodge.status).toBe('draft');

    // A lodge needs at least one image before submission. Add a stored image record.
    await Lodge.updateOne(
      { _id: state.lodgeId },
      { $set: { images: [{ url: 'https://example.test/lodge.jpg', publicId: 'test/lodge', isPrimary: true, order: 0 }] } }
    );

    const createCategory = await api()
      .post('/api/rooms/owner')
      .set(authHeader(state.ownerToken))
      .send({
        lodgeId: state.lodgeId,
        name: 'Deluxe AC Room',
        type: 'deluxe',
        acType: 'ac',
        capacity: { adults: 2, children: 1, maxOccupancy: 3 },
        pricing: { basePrice: 1000, weekendPrice: 1200 },
        totalRooms: 6,
        pricingRules: { advancePercentage: 30 },
      });
    expect(createCategory.status).toBe(201);
    state.categoryId = createCategory.body.data.category._id;
    expect(createCategory.body.data.category.totalRooms).toBe(6);

    const inventoryCount = await RoomInventory.countDocuments({ roomCategory: state.categoryId });
    expect(inventoryCount).toBeGreaterThan(30);

    const submit = await api()
      .post(`/api/lodges/owner/${state.lodgeId}/submit-approval`)
      .set(authHeader(state.ownerToken));
    expect(submit.status).toBe(200);
    expect(submit.body.data.lodge.status).toBe('pending_approval');

    const approve = await api()
      .put(`/api/admin/lodges/${state.lodgeId}/approve`)
      .set(authHeader(state.adminToken));
    expect(approve.status).toBe(200);
    expect(approve.body.data.lodge.status).toBe('approved');

    const publicLodge = await api().get(`/api/lodges/${state.lodgeId}`);
    expect(publicLodge.status).toBe(200);
    expect(publicLodge.body.data.lodge.name).toBe('Integration Test Lodge');
  });

  test('3. Advance percentage: category -> AdminSettings -> 20% fallback', async () => {
    const baseBooking = {
      lodgeId: state.lodgeId,
      roomCategoryId: state.categoryId,
      guests: { adults: 2, children: 0 },
      rooms: 1,
    };

    // Category 30%.
    const first = await createBooking(state.customerToken, {
      ...baseBooking,
      checkInDate: datePlus(5),
      checkOutDate: datePlus(7),
    });
    expect(first.booking.pricing.advancePercentage).toBe(30);
    expect(first.booking.pricing.advanceAmount).toBe(
      Math.round((first.booking.pricing.totalRoomCharges * 30) / 100)
    );
    state.paymentBooking = first;

    // Category unset -> AdminSettings default 25%.
    await RoomCategory.updateOne({ _id: state.categoryId }, { $set: { 'pricingRules.advancePercentage': 0 } });
    const settings = await AdminSettings.getSettings();
    settings.payments.defaultAdvancePercentage = 25;
    await settings.save();
    const second = await createBooking(state.customerToken, {
      ...baseBooking,
      checkInDate: datePlus(12),
      checkOutDate: datePlus(14),
    });
    expect(second.booking.pricing.advancePercentage).toBe(25);
    expect(second.booking.pricing.advanceAmount).toBe(
      Math.round((second.booking.pricing.totalRoomCharges * 25) / 100)
    );

    // Category and AdminSettings both unset -> 20% fallback.
    settings.payments.defaultAdvancePercentage = 0;
    await settings.save();
    const third = await createBooking(state.customerToken, {
      ...baseBooking,
      checkInDate: datePlus(17),
      checkOutDate: datePlus(19),
    });
    expect(third.booking.pricing.advancePercentage).toBe(20);
    expect(third.booking.pricing.advanceAmount).toBe(
      Math.round((third.booking.pricing.totalRoomCharges * 20) / 100)
    );
  });

  test('4. Booking -> Razorpay order -> signature verify -> confirmed, inventory, settlement', async () => {
    // Owner-specific commission 12%, platform 10%, GST 18%.
    await LodgeOwner.updateOne({ _id: state.ownerId }, { $set: { commissionRate: 12 } });
    const settings = await AdminSettings.getSettings();
    settings.commissions.platformCommissionPercentage = 10;
    settings.commissions.gstOnCommission = 18;
    await settings.save();

    const booking = state.paymentBooking;
    const bookingId = booking.booking.id;
    const advanceAmount = booking.booking.pricing.advanceAmount;
    const checkInDate = booking.booking.checkInDate;
    const checkOutDate = booking.booking.checkOutDate;
    const initialInventory = await RoomInventory.find({
      roomCategory: state.categoryId,
      date: { $gte: new Date(checkInDate), $lt: new Date(checkOutDate) },
    }).sort({ date: 1 });
    expect(initialInventory.length).toBe(2);
    // The booking hold already took one room from each night.
    expect(initialInventory.every((inv) => inv.availableRooms === 5)).toBe(true);

    // Customer cannot see admin payment list.
    const adminListForbidden = await api()
      .get('/api/admin/payments')
      .set(authHeader(state.customerToken));
    expect(adminListForbidden.status).toBe(403);

    const orderRes = await api()
      .post(`/api/payments/booking/${bookingId}/gateway-order`)
      .set(authHeader(state.customerToken));
    expect(orderRes.status).toBe(201);
    expect(orderRes.body.data.provider).toBe('razorpay');
    expect(orderRes.body.data.keyId).toBe(process.env.RAZORPAY_KEY_ID);
    expect(orderRes.body.data.orderId).toMatch(/^order_test_/);
    expect(orderRes.body.data.amount).toBe(advanceAmount * 100);
    state.orderId = orderRes.body.data.orderId;
    state.razorpayPaymentId = 'pay_test_verified_1';

    // Wrong signature is rejected and does not confirm the booking.
    const badVerify = await api()
      .post('/api/payments/gateway/verify')
      .set(authHeader(state.customerToken))
      .send({
        razorpay_order_id: state.orderId,
        razorpay_payment_id: state.razorpayPaymentId,
        razorpay_signature: '0'.repeat(64),
      });
    expect(badVerify.status).toBe(400);
    expect((await Booking.findById(bookingId)).status).toBe('pending_payment');

    // Valid signature confirms booking, inventory and settlement.
    const verify = await api()
      .post('/api/payments/gateway/verify')
      .set(authHeader(state.customerToken))
      .send({
        razorpay_order_id: state.orderId,
        razorpay_payment_id: state.razorpayPaymentId,
        razorpay_signature: signPayment(state.orderId, state.razorpayPaymentId),
      });
    expect(verify.status).toBe(200);
    expect(verify.body.data.paymentStatus).toBe('verified');
    expect(verify.body.data.booking.status).toBe('confirmed');
    expect((await Booking.findById(bookingId)).status).toBe('confirmed');

    const afterInventory = await RoomInventory.find({
      roomCategory: state.categoryId,
      date: { $gte: new Date(checkInDate), $lt: new Date(checkOutDate) },
    }).sort({ date: 1 });
    expect(afterInventory.length).toBe(2);
    for (const inv of afterInventory) {
      expect(inv.availableRooms).toBe(5);
      expect(inv.reservedRooms.length).toBe(0);
      expect(inv.bookedRooms.some((b) => String(b.bookingId) === String(bookingId) && b.quantity === 1)).toBe(true);
    }

    const payment = await Payment.findById(booking.payment.id);
    expect(payment.status).toBe('verified');
    expect(payment.gateway.provider).toBe('razorpay');
    expect(payment.gateway.paymentId).toBe(state.razorpayPaymentId);

    const settlement = await Settlement.findOne({ payment: payment._id });
    expect(settlement).toBeTruthy();
    const fee = Math.round((advanceAmount * 12) / 100);
    const tax = Math.round((fee * 18) / 100);
    expect(settlement.advanceReceived).toBe(advanceAmount);
    expect(settlement.platformFee).toBe(fee);
    expect(settlement.taxOnFee).toBe(tax);
    expect(settlement.settlementAmount).toBe(advanceAmount - fee - tax);

    // Admin read-only transactions list.
    const adminList = await api().get('/api/admin/payments').set(authHeader(state.adminToken));
    expect(adminList.status).toBe(200);
    const listed = adminList.body.data.payments.find((p) => String(p._id) === String(payment._id));
    expect(listed).toBeTruthy();
    expect(listed.gateway.orderId).toBe(state.orderId);
    expect(listed.gateway.paymentId).toBe(state.razorpayPaymentId);
    expect(listed.status).toBe('verified');
    expect(listed.amount).toBe(advanceAmount);
    expect(listed.booking.bookingId).toBe(booking.booking.bookingId);

    // Manual verification routes are gone.
    const manualVerify = await api()
      .put(`/api/admin/payments/${payment._id}/verify`)
      .set(authHeader(state.adminToken))
      .send({ action: 'approve' });
    expect(manualVerify.status).toBe(404);

    // Platform commission fallback when owner commission is 0.
    await LodgeOwner.updateOne({ _id: state.ownerId }, { $set: { commissionRate: 0 } });
    const second = await createBooking(state.customerToken, {
      lodgeId: state.lodgeId,
      roomCategoryId: state.categoryId,
      guests: { adults: 2, children: 0 },
      rooms: 1,
      checkInDate: datePlus(22),
      checkOutDate: datePlus(24),
    });
    const secondOrder = await api()
      .post(`/api/payments/booking/${second.booking.id}/gateway-order`)
      .set(authHeader(state.customerToken));
    expect(secondOrder.status).toBe(201);
    const secondPayId = 'pay_test_verified_2';
    const secondVerify = await api()
      .post('/api/payments/gateway/verify')
      .set(authHeader(state.customerToken))
      .send({
        razorpay_order_id: secondOrder.body.data.orderId,
        razorpay_payment_id: secondPayId,
        razorpay_signature: signPayment(secondOrder.body.data.orderId, secondPayId),
      });
    expect(secondVerify.status).toBe(200);
    const secondPayment = await Payment.findById(second.payment.id);
    const secondSettlement = await Settlement.findOne({ payment: secondPayment._id });
    const secondAmount = second.booking.pricing.advanceAmount;
    const platformFee = Math.round((secondAmount * 10) / 100);
    const platformTax = Math.round((platformFee * 18) / 100);
    expect(secondSettlement.platformFee).toBe(platformFee);
    expect(secondSettlement.taxOnFee).toBe(platformTax);
    expect(secondSettlement.settlementAmount).toBe(secondAmount - platformFee - platformTax);
  });

  test('5. Raw-body Razorpay webhook: rejects missing/invalid signatures, accepts valid signature', async () => {
    const booking = await createBooking(state.customerToken, {
      lodgeId: state.lodgeId,
      roomCategoryId: state.categoryId,
      guests: { adults: 2, children: 0 },
      rooms: 1,
      checkInDate: datePlus(27),
      checkOutDate: datePlus(29),
    });
    const orderRes = await api()
      .post(`/api/payments/booking/${booking.booking.id}/gateway-order`)
      .set(authHeader(state.customerToken));
    expect(orderRes.status).toBe(201);
    const orderId = orderRes.body.data.orderId;

    const rawBody = JSON.stringify({
      entity: 'event',
      event: 'payment.captured',
      payload: {
        payment: {
          entity: {
            id: 'pay_test_webhook_1',
            order_id: orderId,
            amount: booking.booking.pricing.advanceAmount * 100,
            currency: 'INR',
            status: 'captured',
          },
        },
      },
    });

    const noSignature = await api()
      .post('/api/payments/webhook/razorpay')
      .set('Content-Type', 'application/json')
      .send(rawBody);
    expect(noSignature.status).toBe(400);

    const badSignature = await api()
      .post('/api/payments/webhook/razorpay')
      .set('Content-Type', 'application/json')
      .set('x-razorpay-signature', 'f'.repeat(64))
      .send(rawBody);
    expect(badSignature.status).toBe(400);

    const paymentBefore = await Payment.findById(booking.payment.id);
    expect(paymentBefore.status).toBe('awaiting_payment');

    const validSignature = await api()
      .post('/api/payments/webhook/razorpay')
      .set('Content-Type', 'application/json')
      .set('x-razorpay-signature', signWebhook(rawBody))
      .send(rawBody);
    expect(validSignature.status).toBe(200);

    const paymentAfter = await Payment.findById(booking.payment.id);
    expect(paymentAfter.status).toBe('verified');
    expect(paymentAfter.gateway.paymentId).toBe('pay_test_webhook_1');
    expect((await Booking.findById(booking.booking.id)).status).toBe('confirmed');
    const settlement = await Settlement.findOne({ payment: paymentAfter._id });
    expect(settlement).toBeTruthy();
  });

  test('6. RBAC and suspended owner blocking', async () => {
    // Customer cannot use owner or admin routes.
    const customerOwnerLodge = await api().get('/api/lodges/owner').set(authHeader(state.customerToken));
    expect([401, 403]).toContain(customerOwnerLodge.status);
    const customerOwnerBookings = await api().get('/api/bookings/owner').set(authHeader(state.customerToken));
    expect([401, 403]).toContain(customerOwnerBookings.status);
    const customerAdminOwners = await api().get('/api/admin/owners').set(authHeader(state.customerToken));
    expect([401, 403]).toContain(customerAdminOwners.status);
    const customerAdminPayments = await api().get('/api/admin/payments').set(authHeader(state.customerToken));
    expect(customerAdminPayments.status).toBe(403);

    // Owner cannot use customer booking creation or admin routes.
    const ownerCreateBooking = await api()
      .post('/api/bookings')
      .set(authHeader(state.ownerToken))
      .send({
        lodgeId: state.lodgeId,
        roomCategoryId: state.categoryId,
        guests: { adults: 1 },
        rooms: 1,
        checkInDate: datePlus(31),
        checkOutDate: datePlus(32),
      });
    expect(ownerCreateBooking.status).toBe(403);
    const ownerAdmin = await api().get('/api/admin/dashboard').set(authHeader(state.ownerToken));
    expect(ownerAdmin.status).toBe(403);

    // No token is rejected.
    const anon = await api().get('/api/bookings');
    expect(anon.status).toBe(401);

    // Suspended owner token stops working immediately with an OWNER_* code.
    const suspend = await api()
      .put(`/api/admin/owners/${state.ownerId}/verification`)
      .set(authHeader(state.adminToken))
      .send({ action: 'suspend', reason: 'Test suspension' });
    expect(suspend.status).toBe(200);
    expect(suspend.body.data.owner.verificationStatus).toBe('suspended');

    const suspendedAccess = await api().get('/api/lodges/owner').set(authHeader(state.ownerToken));
    expect([401, 403]).toContain(suspendedAccess.status);
    expect(suspendedAccess.body.code).toBe('OWNER_SUSPENDED');

    const suspendedLogin = await api().post('/api/auth/otp/request').send({
      phone: state.ownerPhone,
      purpose: 'login',
      role: 'lodge_owner',
    });
    expect([401, 403]).toContain(suspendedLogin.status);
    expect(suspendedLogin.body.code).toBe('OWNER_SUSPENDED');

    // Approve again so the account is left usable.
    const reapprove = await api()
      .put(`/api/admin/owners/${state.ownerId}/verification`)
      .set(authHeader(state.adminToken))
      .send({ action: 'approve' });
    expect(reapprove.status).toBe(200);
    const usable = await api().get('/api/lodges/owner').set(authHeader(state.ownerToken));
    expect(usable.status).toBe(200);
  });

  test('7. Super admin can use customer and owner apps with the same account', async () => {
    // Admin logs into the customer app (no role in the request).
    const customerLogin = await loginOtp('9000000009');
    expect(customerLogin.status).toBe(200);
    expect(customerLogin.body.data.user.role).toBe('super_admin');
    const adminCustomerToken = customerLogin.body.data.accessToken;

    const adminBookings = await api().get('/api/bookings').set(authHeader(adminCustomerToken));
    expect(adminBookings.status).toBe(200);

    const adminBooking = await api()
      .post('/api/bookings')
      .set(authHeader(adminCustomerToken))
      .send({
        lodgeId: state.lodgeId,
        roomCategoryId: state.categoryId,
        guests: { adults: 2, children: 0 },
        rooms: 1,
        checkInDate: datePlus(40),
        checkOutDate: datePlus(42),
      });
    expect(adminBooking.status).toBe(201);
    const savedAdminBooking = await Booking.findById(adminBooking.body.data.booking.id);
    expect(String(savedAdminBooking.customer)).toBe(state.adminId);

    const favAdd = await api()
      .post(`/api/users/favorites/${state.lodgeId}`)
      .set(authHeader(adminCustomerToken));
    expect(favAdd.status).toBe(200);
    expect(favAdd.body.data.isFavorite).toBe(true);
    const favList = await api().get('/api/users/favorites').set(authHeader(adminCustomerToken));
    expect(favList.status).toBe(200);
    expect(favList.body.data.favorites.map((lodge) => String(lodge._id))).toContain(state.lodgeId);
    const favRemove = await api()
      .post(`/api/users/favorites/${state.lodgeId}`)
      .set(authHeader(adminCustomerToken));
    expect(favRemove.status).toBe(200);
    expect(favRemove.body.data.isFavorite).toBe(false);

    await new Promise((resolve) => setTimeout(resolve, 1100));

    // Admin logs into the owner app with the lodge_owner role request.
    const ownerLogin = await loginOtp('9000000009', 'lodge_owner');
    expect(ownerLogin.status).toBe(200);
    expect(ownerLogin.body.data.user.role).toBe('super_admin');
    const adminOwnerToken = ownerLogin.body.data.accessToken;

    const stats = await api().get('/api/users/owner/stats').set(authHeader(adminOwnerToken));
    expect(stats.status).toBe(200);
    expect(stats.body.data.stats).toBeTruthy();
    const ownerBookings = await api().get('/api/bookings/owner').set(authHeader(adminOwnerToken));
    expect(ownerBookings.status).toBe(200);

    const adminLodge = await api()
      .post('/api/lodges/owner')
      .set(authHeader(adminOwnerToken))
      .send({
        name: 'Admin Owned Lodge',
        description: 'Created from the owner app by the platform admin',
        address: {
          street: 'Temple Road',
          city: 'Yadagirigutta',
          state: 'Telangana',
          pincode: '508115',
          coordinates: [78.9417, 17.0833],
        },
        contact: { phone: '9000000009' },
      });
    expect(adminLodge.status).toBe(201);
    expect(String(adminLodge.body.data.lodge.owner)).toBe(state.adminId);

    const adminRoom = await api()
      .post('/api/rooms/owner')
      .set(authHeader(adminOwnerToken))
      .send({
        lodgeId: adminLodge.body.data.lodge._id,
        name: 'Admin Room',
        type: 'double',
        acType: 'ac',
        capacity: { adults: 2, children: 0, maxOccupancy: 2 },
        pricing: { basePrice: 900, weekendPrice: 1000 },
        totalRooms: 2,
      });
    expect(adminRoom.status).toBe(201);

    const adminDashboard = await api().get('/api/admin/dashboard').set(authHeader(state.adminToken));
    expect(adminDashboard.status).toBe(200);
  });
});
