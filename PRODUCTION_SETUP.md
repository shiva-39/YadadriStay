# Yadadri Stay - Production Setup

Checked on 20 Dec 2026.

## What is ready

- Customer web, Owner web and Admin web builds pass. Production builds use
  `https://yadadri-stay-backend.onrender.com/api` by default (or `VITE_API_URL`).
- Each web app has `vercel.json` SPA rewrites, so page refresh works on any route.
- Android release uses TLS URL `https://yadadri-stay-backend.onrender.com/api/`.
- Signed Android release build passes with `821` string ids matching the resources:
  - APK: `android-app/app/build/outputs/apk/release/app-release.apk`
  - AAB for Play Store: `android-app/app/build/outputs/bundle/release/app-release.aab`
- Backend live checks on `https://yadadri-stay-backend.onrender.com`:
  - `/health` returns 200.
  - `/api/sync/state` returns 404, `/api/auth/login` returns 401.
  - This means the Render service is still running the old backend. Redeploy the
    current `backend` code before launch.
- `https://yadadri-stay-customer.vercel.app`,
  `https://yadadri-stay-admin.vercel.app` and
  `https://yadadri-stay-owner.vercel.app` returned 404 during the check.

## Steps before launch

1. Deploy the current backend to Render (blueprint: `render.yaml`, Dockerfile:
   `backend/Dockerfile`). The service has `autoDeploy: true`, so a push to the
   Render branch redeploys it.
2. Set these Render environment variables:
   - `MONGODB_URI`, `JWT_SECRET`, `JWT_REFRESH_SECRET`
   - `CLOUDINARY_CLOUD_NAME`, `CLOUDINARY_API_KEY`, `CLOUDINARY_API_SECRET`
   - `SENT_API_KEY`, `SENT_OTP_TEMPLATE_ID` (real Sent API SMS key and template id;
     do not set `SMS_DEV_MODE` in production)
   - `ADMIN_DASHBOARD_URL`, `OWNER_DASHBOARD_URL`, `CUSTOMER_WEB_URL` (exact
     production web origins, no trailing slash)
   - `API_BASE_URL=https://yadadri-stay-backend.onrender.com/api`
   - Optional online payments: `RAZORPAY_KEY_ID`, `RAZORPAY_KEY_SECRET`,
     `RAZORPAY_WEBHOOK_SECRET`
   - `NODE_ENV=production`, `RATE_LIMIT_MAX_REQUESTS=300`,
     `AUTH_RATE_LIMIT_MAX_REQUESTS=50` (already in `render.yaml`)
3. Deploy the three web apps to Vercel from their folders:
   - `customer-web` -> project `yadadri-stay-customer`
   - `admin-web` -> project `yadadri-stay-admin`
   - `owner-web` -> project `yadadri-stay-owner`
   - Set `VITE_API_URL=https://yadadri-stay-backend.onrender.com/api` in Vercel
     (or leave unset; production builds default to this URL).
   - Put the final Vercel/custom domains into the Render CORS variables above.
4. After backend redeploy, check:
   - `GET /api/sync/state` returns 200.
   - OTP request on the live site sends the SMS and login works for admin, owner
     and customer.
   - Create/upload a lodge photo and payment screenshot, approve them in admin,
     and confirm the owner/customer pages update live.
5. Upload `app-release.aab` to Play Console. Keep
   `android-app/keystore.properties`, `android-app/keystore/yadadristay-release.jks`
   and `android-app/app/google-services.json` safe; the same signing key is
   needed for every future update.

## Local development

`admin-web/.env.development` and `owner-web/.env.development` point to
`http://localhost:5000/api`. Production builds do not use them. Copy
`.env.example` in each web folder when setting a custom API URL.
