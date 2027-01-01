# Yadadri Stay - Production Setup

Checked on 22 Dec 2026.

## Live services

- Backend API (Render, Docker): `https://yadadri-stay-backend.onrender.com`
  - `GET /health` returns 200.
  - `GET /api/sync/state` returns 200, so live sync is running.
  - Commit `6f297a3` is deployed (includes the Home date carry fix, live sync,
    booking number notifications and OTP login).
- Customer web: `https://yadadri-stay-customer.onrender.com`
  - Privacy Policy: `https://yadadri-stay-customer.onrender.com/privacy`
  - Account deletion: `https://yadadri-stay-customer.onrender.com/delete-account`
  - These two URLs are public and do not need a login. Use them in the Play
    Console listing.
- Owner web: `https://yadadri-stay-owner.onrender.com`
- Admin web: `https://yadadri-stay-admin.onrender.com`
  - All three are Render static sites built from this repo (folders
    `customer-web`, `owner-web`, `admin-web`), with a rewrite to `index.html`
    so page refresh works on every route.
  - Each production build points to the Render backend API.
  - CORS on the backend allows these three origins (and the older Vercel URLs).
- Android release (built 22 Dec 2026, signed with the release key):
  - APK: `android-app/app/build/outputs/apk/release/app-release.apk`
  - AAB for Play Store: `android-app/app/build/outputs/bundle/release/app-release.aab`
  - Release build points to `https://yadadri-stay-backend.onrender.com/api/`.

## Render environment variables (backend)

Set on the Render service:

- `NODE_ENV=production`, `API_BASE_URL`, `MONGODB_URI`
- `JWT_SECRET`, `JWT_REFRESH_SECRET` (new strong random values set on 22 Dec;
  old sessions are logged out)
- `CLOUDINARY_CLOUD_NAME`, `CLOUDINARY_API_KEY`, `CLOUDINARY_API_SECRET`
- `SENT_API_KEY`, `SENT_OTP_TEMPLATE_ID`, `SENT_OTP_TEMPLATE_PARAM` (no
  `SMS_DEV_MODE` in production)
- `OTP_TTL_SECONDS`, `OTP_RESEND_SECONDS`, `OTP_MAX_PER_HOUR`
- `RAZORPAY_KEY_ID`, `RAZORPAY_KEY_SECRET`, `RAZORPAY_WEBHOOK_SECRET`
  (currently TEST mode keys). Razorpay is the only payment method.
- `ADMIN_DASHBOARD_URL`, `OWNER_DASHBOARD_URL`, `CUSTOMER_WEB_URL`
- Required production values also listed in `backend/.env.example`.
- `RATE_LIMIT_MAX_REQUESTS=300`, `AUTH_RATE_LIMIT_MAX_REQUESTS=50`,
  `DISABLE_RATE_LIMIT=false`

Render did not auto-deploy on the last push. Use the Render CLI:

```
render deploys create srv-dcdni1uk1f9s73999i40 --wait
```

Or redeploy the three static sites the same way:

```
render deploys create srv-dcl3j3bl550s7387vg1g --wait   # customer
render deploys create srv-dcl3jcvavr4c73edcrfg --wait   # owner
render deploys create srv-dcl3jdegekts73c8kmr0 --wait   # admin
```

## Database cleanup (22 Dec 2026)

- Removed all demo data from the production database: 3 demo lodges, 7 room
  categories, 630 inventory days, the demo owner `9988776655`, the demo customer
  `7995289341` (Ramesh Kumar), 5 test bookings, 5 test payments, 1 settlement,
  25 notifications and 56 activity logs.
- The only remaining account is the super admin. Its phone number is now
  `7995289341` (was `9876543210`), and old sessions were cleared.
- The platform UPI setting was reset to blank. It was the test value
  `9876543211@upi`.

## Lodge Owner Android app

- Separate module: `android-app/owner-app`, app ID `com.yadadristay.owner`,
  app name "Yadadri Stay Owner" (version 1.0.1, version code 2).
- Login: mobile number + OTP for approved accounts with role `lodge_owner`,
  and for the single platform `super_admin` account. The backend
  `/api/auth/otp/request` and `/api/auth/otp/verify` accept a `role` field. A
  wrong role gets 403 and no OTP is sent.
- Sign up: the app has Log in and Sign up tabs. Sign up takes full name, mobile
  number and OTP with `purpose: register` and `role: lodge_owner`. The new
  owner waits with status `pending`. Login before approval shows the pending
  message (`OWNER_PENDING_APPROVAL`) and sends no OTP. Rejected and suspended
  owners also get a clear message.
- Screens: dashboard summary (rooms occupied and available today, arrivals
  today, upcoming 7 days, total bookings, total rooms) from
  `GET /api/users/owner/stats`, today's bookings (arrivals today and guests
  staying), all bookings, check-in for confirmed bookings, check-out for
  checked-in guests. Uses `GET /api/bookings/owner`,
  `POST /api/bookings/owner/:id/checkin`, `POST /api/bookings/owner/:id/checkout`.
- Booking alerts: the app checks `GET /api/notifications` every 20 seconds
  while it is logged in and shows a local phone notification plus a banner
  when a new booking notification arrives. This works while the app is running
  in the foreground or background. Alerts when the app is fully closed need
  Firebase push messaging (not set up yet).
- Build: `cd android-app && ./gradlew.bat :owner-app:assembleRelease` and
  `./gradlew.bat :owner-app:bundleRelease`. The APK is at
  `android-app/owner-app/build/outputs/apk/release/owner-app-release.apk` and
  the AAB is at `android-app/owner-app/build/outputs/bundle/release/owner-app-release.aab`.
- Owner approval: the admin reviews new owner requests in the Admin app ->
  Owners tab, then approves, rejects or suspends. The admin can also change a
  customer to lodge owner in Users; that owner starts as pending approval.
  Approved owners can add lodges and use the owner app. If an owner is
  suspended, rejected or deactivated, or the role changes, live access tokens
  and refresh tokens stop working at once. The owner app logs out and shows
  the reason.

## Admin Android app

- Separate module: `android-app/admin-app`, app ID `com.yadadristay.admin`,
  app name "Yadadri Stay Admin" (version 1.0.1, version code 2).
- Login: mobile number + OTP, only for the single account with role
  `super_admin`. There is no admin sign up. The backend
  `/api/auth/otp/request` and `/api/auth/otp/verify` get `role: super_admin`.
  A customer or owner number gets 403 and no OTP is sent. The backend also
  blocks all admin logins when the platform does not have exactly one active
  super admin account. The app refuses to keep a session for any other role.
- The same super admin account can also log in to the customer app, owner app,
  customer web, and owner web. In the owner app and owner web it can manage
  lodges it creates. Admin-only actions still need the admin app or admin web.
- Screens and admin APIs used:
  - Home: `GET /api/admin/dashboard` (stats, pending owner count and quick
    actions).
  - Owners: `GET /api/admin/owners`, `PUT /api/admin/owners/:id/verification`
    (approve with optional notes, reject or suspend with a required reason).
    Filters: All, Pending, Approved, Rejected, Suspended.
- Owner approval: the admin cannot create owners from the owner app side;
  owner requests come from the Owner app sign up and wait in the Owners tab.
  - Lodges: `GET /api/admin/lodges`, `PUT /api/admin/lodges/:id/approve`,
    `PUT /api/admin/lodges/:id/reject`, `PUT /api/admin/lodges/:id/status`
    (suspend). Filters: All, Pending, Approved, Rejected, Suspended.
  - Payments: `GET /api/admin/payments` (read-only transactions list with
    Razorpay order ID, payment ID, status and booking reference; no manual
    approve/reject).
  - Users: `GET /api/admin/users` (search and role filter),
    `PUT /api/admin/users/:id` (activate/deactivate, change role between
    customer and lodge owner). Super admin accounts are never listed.
  - Settings: `GET /api/settings`, `PUT /api/settings` (business name only;
    Razorpay keys, commissions and other settings stay on the Admin web).
- Build: `cd android-app && ./gradlew.bat :admin-app:assembleRelease` and
  `./gradlew.bat :admin-app:bundleRelease`. The APK is at
  `android-app/admin-app/build/outputs/apk/release/admin-app-release.apk` and
  the AAB is at
  `android-app/admin-app/build/outputs/bundle/release/admin-app-release.aab`.
- Debug builds can point at a local backend with
  `-PapiBaseUrl=http://127.0.0.1:5000/api/` and `adb reverse tcp:5000 tcp:5000`,
  the same way as the owner app.

## Still needed before real customers and real money

1. Add real lodges, room categories and lodge owners (with real phone numbers
   and bank details) through the admin web. The app lists no lodges until then.
2. Razorpay is in TEST mode. Real online payments need LIVE keys from the
   Razorpay dashboard (KYC done), then set `RAZORPAY_KEY_ID`,
   `RAZORPAY_KEY_SECRET` and `RAZORPAY_WEBHOOK_SECRET` on Render. Set the
   Razorpay webhook URL to
   `https://yadadri-stay-backend.onrender.com/api/payments/webhook/razorpay`.
   Manual UPI screenshot payments are removed; Razorpay checkout is the only
   payment method.
3. Confirm these Render variables are set: `SENT_API_KEY`,
   `SENT_OTP_TEMPLATE_ID`, `RAZORPAY_KEY_ID`, `RAZORPAY_KEY_SECRET`,
   `RAZORPAY_WEBHOOK_SECRET`, `CUSTOMER_WEB_URL`, `OWNER_DASHBOARD_URL`,
   `ADMIN_DASHBOARD_URL`, `AUTH_RATE_LIMIT_MAX_REQUESTS`,
   `OTP_TTL_SECONDS`, `OTP_RESEND_SECONDS`, `OTP_MAX_PER_HOUR`.
4. Log in to the admin web with phone `7995289341` and send one real OTP to
   confirm the Sent API SMS template delivers. This was not tested end to end
   because it sends a real SMS.
5. Deploy the updated backend and the three web static sites.
6. Upload the fresh signed AABs to the Play Console: customer app versionCode
   10 / versionName 1.0.9, owner app versionCode 2 / versionName 1.0.1, admin
   app versionCode 2 / versionName 1.0.1.

## Local notes

- `admin-web/.env.development` and `owner-web/.env.development` point to
  `http://localhost:5000/api`; production builds do not use them.
- Local uploads go under `backend/uploads/` and are ignored by git.
- The Vercel deploy job in the old CI workflow failed because the Vercel token
  was not valid, so the workflow now only runs backend tests and web builds.
- Browser test for the customer Payment page: `cd backend && npm run test:browser`.
  It starts a temporary MongoDB, backend, customer web dev server and a local
  Razorpay checkout stub. It needs Chrome or Edge (set `CHROME_PATH` to override).
