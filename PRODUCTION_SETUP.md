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
- `RAZORPAY_KEY_ID`, `RAZORPAY_KEY_SECRET`, `RAZORPAY_WEBHOOK_SECRET`
  (currently TEST mode keys)
- `ADMIN_DASHBOARD_URL`, `OWNER_DASHBOARD_URL`, `CUSTOMER_WEB_URL`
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
  app name "Yadadri Stay Owner" (first version 1.0.0, version code 1).
- Login: mobile number + OTP, only for accounts with role `lodge_owner`. The
  backend `/api/auth/otp/request` and `/api/auth/otp/verify` accept an optional
  `role` field. A wrong role gets 403 and no OTP is sent.
- Screens: today's bookings (arrivals today and guests staying), all bookings,
  check-in for confirmed bookings, check-out for checked-in guests.
  Uses `GET /api/bookings/owner`, `POST /api/bookings/owner/:id/checkin`,
  `POST /api/bookings/owner/:id/checkout`.
- Booking alerts: the app checks `GET /api/notifications` every 20 seconds
  while it is logged in and shows a local phone notification plus a banner
  when a new booking notification arrives. This works while the app is running
  in the foreground or background. Alerts when the app is fully closed need
  Firebase push messaging (not set up yet).
- Build: `cd android-app && ./gradlew.bat :owner-app:assembleRelease` and
  `./gradlew.bat :owner-app:bundleRelease`. The APK is at
  `android-app/owner-app/build/outputs/apk/release/owner-app-release.apk` and
  the AAB is at `android-app/owner-app/build/outputs/bundle/release/owner-app-release.aab`.
- Owner accounts: an owner must exist with role `lodge_owner` (Admin web ->
  Users -> change role to Lodge Owner). The owner app has no registration.

## Still needed before real customers and real money

1. Add real lodges, room categories and lodge owners (with real phone numbers
   and real UPI IDs) through the admin web. The app lists no lodges until then.
2. Set a real platform UPI ID in Admin web -> Settings -> UPI (or `UPI_VPA` on
   Render). It is blank now, so manual UPI payments have no payee yet.
3. Razorpay is in TEST mode. Real-time online payments need LIVE keys from the
   Razorpay dashboard (KYC done), then set `RAZORPAY_KEY_ID`,
   `RAZORPAY_KEY_SECRET` and `RAZORPAY_WEBHOOK_SECRET` on Render. Set the
   Razorpay webhook URL to
   `https://yadadri-stay-backend.onrender.com/api/payments/webhook/razorpay`.
   Until then, payments use the manual UPI screenshot flow with admin approval.
4. Log in to the admin web with phone `7995289341` and send one real OTP to
   confirm the Sent API SMS template delivers. This was not tested end to end
   because it sends a real SMS.
5. Upload `app-release.aab` to the Play Console, then release it.

## Local notes

- `admin-web/.env.development` and `owner-web/.env.development` point to
  `http://localhost:5000/api`; production builds do not use them.
- Local uploads go under `backend/uploads/` and are ignored by git.
- The Vercel deploy job in the old CI workflow failed because the Vercel token
  was not valid, so the workflow now only runs backend tests and web builds.
