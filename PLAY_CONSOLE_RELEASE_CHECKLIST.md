# Play Console Upload Checklist and Release Notes

Prepared on 1 Jan 2027 for commit `e637a62`.

All three AABs were built on 1 Jan 2027 from the release build type. They are
signed with the release key and point to the production API:
`https://yadadri-stay-backend.onrender.com/api/`.

## Release files

| App | Package ID | Version name | Version code | AAB path | Size | SHA-256 |
| --- | --- | --- | --- | --- | --- | --- |
| Yadadri Stay (customer) | `com.yadadristay` | 1.0.9 | 10 | `android-app/app/build/outputs/bundle/release/app-release.aab` | 18,805,843 bytes (17.93 MB) | `2abc4fad22aa887ba363b671519408d0ad21b366a0348b0e24ea2addeeef83a5` |
| Yadadri Stay Owner | `com.yadadristay.owner` | 1.0.1 | 2 | `android-app/owner-app/build/outputs/bundle/release/owner-app-release.aab` | 10,450,385 bytes (9.97 MB) | `872f6baec9f03459b857f1eddeecbbb1f886f5030fb260c2b3d1f3a2dcbfccc0` |
| Yadadri Stay Admin | `com.yadadristay.admin` | 1.0.1 | 2 | `android-app/admin-app/build/outputs/bundle/release/admin-app-release.aab` | 10,484,543 bytes (10.00 MB) | `addf95ed6b0e5c209a384c81e3089ec97f42e041d49a68d1b897d2309ed84175` |

Notes:

- The customer AAB replaces version 1.0.8 (version code 9).
- The owner AAB replaces version 1.0.0 (version code 1), if that version is
  already in Play Console.
- The admin app is a new module and a new Play Console app. Create it first if
  it does not exist. Its package ID must be `com.yadadristay.admin`.
- Do not reuse a version code. If Play Console reports that the code is already
  used, build a new AAB with a higher code.

## Before upload

- [ ] Confirm the production backend is deployed from commit `e637a62`. The
  apps use new endpoints for role-limited OTP login, owner sign up and approval,
  owner stats, lodge creation, admin owner/lodge actions, and Razorpay-only
  payments. Render did not auto-deploy on a recent push, so check the deploy.
- [ ] Confirm the customer, owner, and admin web sites are deployed from the
  same commit.
- [ ] Confirm the production backend has `SENT_API_KEY`, `SENT_OTP_TEMPLATE_ID`,
  and a working SMS template. Send one test OTP.
- [ ] Confirm Razorpay keys and webhook on Render. The setup notes say the keys
  are still in TEST mode. Set LIVE keys before real customers pay.
- [ ] Confirm the release keystore is available for future updates. Keep the
  existing Play App Signing setup.
- [ ] Check that each AAB SHA-256 matches the table above.
- [ ] Prepare reviewer login access. All three apps need mobile number + OTP.
  Add a reviewer test number and clear OTP steps in Play Console > App access.
  A reviewer must be able to complete login without your personal phone.
- [ ] Prepare store listing assets: 512 x 512 app icon, 1024 x 500 feature
  graphic, and at least 2 phone screenshots for each app.
- [ ] Complete App content declarations for each app: privacy policy, ads (no
  ads), data safety, content rating, target audience, and app access.
- [ ] Use this privacy policy URL for all three apps:
  `https://yadadri-stay-customer.onrender.com/privacy`
- [ ] Use this account deletion URL for the customer app and owner app:
  `https://yadadri-stay-customer.onrender.com/delete-account`
  The owner app has sign up. The admin app has no sign up.

## Play Console upload steps

For each app:

1. Open Play Console and select the app.
2. Go to **Test and release** > **Production** (or **Internal testing** first).
3. Click **Create new release**.
4. Upload the AAB from the table above.
5. Check that Play Console shows the correct version name and version code.
6. Paste the release notes for that app from the section below.
7. Check for errors, save the release, review it, and roll out.

For a new app:

1. Click **Create app**.
2. Set the app name, default language, **App**, **Free**, and the declarations.
3. Enter the package ID from the table. It must match the AAB package ID.
4. Complete the store listing and App content pages.
5. Upload the AAB only after the app is created.

## Store listing copy

Short description limit is 80 characters.

| App | App name | Short description |
| --- | --- | --- |
| Customer | Yadadri Stay | Book verified stays near Yadadri Temple with secure online payment. |
| Owner | Yadadri Stay Owner | Manage your Yadadri lodges, rooms, bookings and guest check-ins. |
| Admin | Yadadri Stay Admin | Approve owners and lodges, and review payments, users and settings. |

## Release notes

Paste one block per app into **What's new**. Each block is under 500 characters.

### Yadadri Stay 1.0.9 (version code 10)

```text
Yadadri Stay now uses Razorpay checkout for all online payments. Manual UPI QR and payment screenshot upload are removed. Pay the booking advance securely with UPI or wallet. The app confirms your booking automatically after Razorpay verifies the payment. This update also removes old payment screens and simplifies the review form. Network timeouts are improved.
```

### Yadadri Stay Owner 1.0.1 (version code 2)

```text
New in Yadadri Stay Owner: sign up and wait for admin approval before you log in. Approved owners can see room and booking stats, add a lodge with a room type, and send it for approval. Suspended or rejected accounts log out at once with a clear message. Check-in, check-out and booking alerts stay in the app. Network timeouts are improved. The platform admin can also log in with the same account.
```

### Yadadri Stay Admin 1.0.1 (version code 2)

```text
New app for Yadadri Stay admins. Log in with the super admin mobile number and OTP. See dashboard stats, approve, reject or suspend owners and lodges, view the read-only Razorpay payments list, find users, and update basic business settings. Network timeouts are improved.
```

## What changed in each app

All three apps now wait up to 60 seconds for a network reply. This covers a slow
backend wake-up and SMS sending.

### Yadadri Stay 1.0.9 (customer)

- Razorpay Checkout now handles all online advance payments. The app opens
  checkout for UPI or wallet, then confirms the signed result with the backend.
- Removed the manual UPI QR screen, UTR entry, and payment screenshot upload.
- Removed old payment-proof status text and the legacy payment endpoints.
- Removed review photo adding and cleaned up related text.

### Yadadri Stay Owner 1.0.1

- Added owner sign up with full name, mobile number, and OTP.
- New owners see a pending approval screen and cannot log in until the admin
  approves the account.
- Added dashboard stats: rooms occupied and available today, arrivals today,
  upcoming 7 days, total bookings, and total rooms.
- Added "Add lodge" with a first room type, optional photo, and submit for
  admin approval.
- Suspended, rejected, deactivated, or role-changed accounts log out at once
  and show the reason.
- Existing bookings, check-in, check-out, and booking alerts remain.

### Yadadri Stay Admin 1.0.1 (new app)

- OTP login for the single active super admin account only.
- Dashboard with platform stats and pending owner count.
- Owners tab: search, filter, approve, reject, or suspend lodge owners.
- Lodges tab: filter, approve, reject, or suspend lodges.
- Payments tab: read-only Razorpay payments list with order ID, payment ID,
  status, and booking reference. No manual approve or reject actions.
- Users tab: search and filter users, activate or deactivate accounts, and
  change role between customer and lodge owner.
- Settings tab: update the business name only.

## After upload

- [ ] Add the release to Internal testing first.
- [ ] Install all three apps from the Play testing link on a phone.
- [ ] Test login on each app with production OTP SMS.
- [ ] Test customer booking and Razorpay payment flow on the release build.
- [ ] Test owner sign up, admin approval, owner login, and one lodge flow.
- [ ] Check the Play Console pre-launch report for crashes.
- [ ] Promote the release to Production and roll out.

## Known launch blockers from `PRODUCTION_SETUP.md`

These are not Play Console upload errors, but fix them before public launch:

- Razorpay is still in TEST mode. Real payments need LIVE keys and a live
  webhook secret.
- Production OTP SMS delivery has not been checked end to end.
- Production has no real lodges or room categories yet.
- Reviewer access for OTP login must be arranged before Google reviews the apps.
