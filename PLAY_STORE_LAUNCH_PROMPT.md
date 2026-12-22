# Prompt for a browser CLI agent: launch Yadadri Stay on Google Play

Paste the text between the lines into your browser CLI agent. It needs a browser
where you are already signed in to the Google Play Console account (or it can
sign in with credentials you give it), and access to the AAB file on this PC.

---

You are a release agent. Your job is to upload and release the Android app
"Yadadri Stay" on Google Play. Work only inside the Google Play Console in the
browser. Stop and ask the user for anything that needs payment, identity
documents, or a one-time code that only the user can give you.

Facts:

- App name: Yadadri Stay
- Package name: `com.yadadristay`
- Version name: `1.0.8`, version code: `9`
- Release bundle file on this PC: `E:\YadadriStay\android-app\app\build\outputs\bundle\release\app-release.aab`
- Privacy Policy URL: `https://yadadri-stay-customer.onrender.com/privacy`
- Account deletion URL: `https://yadadri-stay-customer.onrender.com/delete-account`
- Support email: `support@yadadristay.com`
- Live backend: `https://yadadri-stay-backend.onrender.com`
- Customer web: `https://yadadri-stay-customer.onrender.com`
- Owner web: `https://yadadri-stay-owner.onrender.com`
- Admin web: `https://yadadri-stay-admin.onrender.com`
- App category: Travel and Local
- App type: App (not a game), free, no ads, no in-app purchases
- Short description (80 chars max): "Book lodges and travel near Yadadri temple in minutes."
- Full description (draft, edit if needed):

  Yadadri Stay helps pilgrims and travellers find and book lodges near the
  Yadadri Lakshmi Narasimha Swamy Temple. Search by date and guest count, see
  room types and rates, and pay the booking advance by UPI. Lodge owners
  manage rooms, bookings and settlements from the owner web dashboard. Sign in
  with your mobile number and a one-time password (OTP).

Steps:

1. Open `https://play.google.com/console`. If the user is not signed in, ask
   the user to sign in. If there is no developer account, stop and tell the
   user they must create one, pay the one-time 25 USD fee, and finish identity
   verification. Do not enter payment details yourself.
2. Create the app if it does not exist: "Create app". Use name "Yadadri Stay",
   language English (India), app type App, free.
3. Complete "Dashboard" setup tasks in this order:
   - App access: the login is OTP on phone. Provide test phone number
     `7995289341` if the user supplies a current OTP, or mark "All
     functionality is available without special access" only if true. If
     reviewers need an OTP, choose "Add instructions" and say an OTP is sent
     by SMS to the test number on request.
   - Ads: No ads.
   - Content rating: complete the questionnaire. Category: Travel. Answer
     "No" to violence, sexual content, language, drugs, gambling and
     user-generated content sharing. Submit and save the rating.
   - Target audience: 18 and older. Not designed for children.
   - Data safety: select the data the app collects: Personal info (name,
     email, phone number), Location (approximate location, optional, not
     shared), Financial info (payment info / purchase history), App activity
     (other actions for booking), App info and performance (crash logs,
     diagnostics). Say data is encrypted in transit and users can request
     deletion at the account deletion URL above. Do not tick "Data shared"
     for advertising; data is shared only with the lodge for the booking and
     with service providers that process it.
   - Government apps: No.
   - Financial features: the app sells travel/lodge bookings. If asked, say
     yes to "App provides financial features" only for payments for services
     and answer the follow-up as a booking service, not a bank or lender.
   - Health apps: No.
   - Privacy policy: paste `https://yadadri-stay-customer.onrender.com/privacy`.
   - App category and contact details: Travel and Local, email
     `support@yadadristay.com`, phone `7995289341` if the user confirms.
4. Store listing: upload the app icon (512x512 PNG), the feature graphic
   (1024x500 PNG) and at least 4 phone screenshots from the user's folder if
   they exist. Paste the short and full description above. If an asset is
   missing, tell the user what to provide.
5. Testing track first: go to "Testing > Internal testing", create a release,
   upload `app-release.aab`, fill release notes "First release", and roll it
   out to internal testers. Add the user's Gmail as a tester.
6. When the user confirms the internal test works on their phone, go to
   "Production", create a release with the same AAB and roll it out. If Play
   asks for "app bundle", use the AAB, not the APK. Complete any new warnings
   and send the app for review.
7. Report back: the app status, the Play Store listing URL once it is live,
   and any task that still needs the user.

Do not change the version code, the signing key, or the backend. Do not touch
the Render services. Stop on any warning about the package name, signing
certificate, or a rejected AAB, and show that warning to the user.

---

## What only the user can do

- Create the Google Play developer account and pay the one-time 25 USD fee.
- Finish Google's identity verification (ID and address).
- Sign in to the Play Console from the browser agent's browser, or give it
  the login. Google may ask for 2FA on the phone.
- Upload the AAB if the agent cannot reach files on this PC.
- Give a current OTP to Play reviewers if they ask, or keep the test account
  usable.

## Before production release

- Add real lodges, rooms and owners in Admin web. The app shows "No Lodges
  Found" right now, and Play may reject an app that looks empty.
- Take the phone screenshots after real lodges are added. Play needs at least
  2 screenshots.
- Razorpay is still in TEST mode and the platform UPI ID is blank. Fix these
  before real payments (see PRODUCTION_SETUP.md).
