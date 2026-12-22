# Yadadri Stay - Production Setup

Checked on 22 Dec 2026.

## Live services

- Backend API (Render, Docker): `https://yadadri-stay-backend.onrender.com`
  - `GET /health` returns 200.
  - `GET /api/sync/state` returns 200, so live sync is running.
  - Commit `6f297a3` is deployed (includes the Home date carry fix, live sync,
    booking number notifications and OTP login).
- Customer web: `https://yadadri-stay-customer.onrender.com`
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

## Still needed before real customers and real money

1. Replace the demo data in the production database. It still holds the seed
   data: 3 demo lodges with stock photos, demo owner `9988776655` with UPI
   `rajeshkumar@upi`, demo customer `9876543211`, and 5 test bookings/payments.
   Add the real lodges, rooms, real owner UPI IDs and real admin phone before
   opening to the public.
2. Change the super admin phone from the seed number `9876543210` to your own
   number. With OTP login, whoever owns that phone number gets admin access.
3. Razorpay is in TEST mode. Real-time online payments need LIVE keys from the
   Razorpay dashboard (KYC done), then set `RAZORPAY_KEY_ID`,
   `RAZORPAY_KEY_SECRET` and `RAZORPAY_WEBHOOK_SECRET` on Render. Set the
   Razorpay webhook URL to
   `https://yadadri-stay-backend.onrender.com/api/payments/webhook/razorpay`.
   Until then, payments use the manual UPI screenshot flow with admin approval.
4. Set a real platform UPI ID (Admin web -> Settings -> UPI, or `UPI_VPA` on
   Render). Without it, payments fall back to the lodge owner's UPI ID.
5. Send one real OTP from the live site to confirm the Sent API SMS template
   delivers. This check was not run to avoid sending SMS to the demo numbers.
6. Upload `app-release.aab` to the Play Console, then release it.

## Local notes

- `admin-web/.env.development` and `owner-web/.env.development` point to
  `http://localhost:5000/api`; production builds do not use them.
- Local uploads go under `backend/uploads/` and are ignored by git.
- The Vercel deploy job in the old CI workflow failed because the Vercel token
  was not valid, so the workflow now only runs backend tests and web builds.
