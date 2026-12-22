import { Link } from 'react-router-dom'

const SUPPORT_EMAIL = 'support@yadadristay.com'

function LegalShell({ title, updated, children }) {
  return (
    <div className="max-w-3xl mx-auto px-4 py-10">
      <Link to="/" className="text-sm text-primary hover:underline">← Back to Yadadri Stay</Link>
      <h1 className="text-3xl font-bold text-gray-900 mt-4">{title}</h1>
      <p className="text-sm text-gray-500 mt-1">Last updated: December 2026</p>
      <div className="prose prose-gray mt-6 space-y-6 text-sm leading-6 text-gray-700">
        {children}
      </div>
    </div>
  )
}

function Points({ items }) {
  return (
    <ul className="list-disc pl-5 space-y-2">
      {items.map((item) => (
        <li key={item}>{item}</li>
      ))}
    </ul>
  )
}

export function Privacy() {
  return (
    <LegalShell title="Privacy Policy">
      <section>
        <h2 className="text-lg font-semibold text-gray-900 mb-2">Who we are</h2>
        <p>
          Yadadri Stay is a booking platform for lodges and transport services near the Yadadri
          Lakshmi Narasimha Swamy Temple, Telangana. This policy explains what data we collect
          and how we use it.
        </p>
      </section>
      <section>
        <h2 className="text-lg font-semibold text-gray-900 mb-2">Data we collect</h2>
        <Points
          items={[
            'Name, phone number, and email address that you give when you sign up or edit your profile.',
            'Booking details such as lodge, room type, dates, and number of guests.',
            'Payment references and screenshots that you upload for manual UPI payments.',
            'Location data only if you allow it on your device. We use it only to show lodges near the temple.',
            'Basic device and app data (for example app version and crash logs) to keep the service working.',
          ]}
        />
      </section>
      <section>
        <h2 className="text-lg font-semibold text-gray-900 mb-2">How we use your data</h2>
        <Points
          items={[
            'To send one-time passwords (OTP) and keep your account secure.',
            'To share your booking with the lodge that handles your stay, so the lodge can confirm and service it.',
            'Payment references and screenshots are shared only with the lodge that handles your booking.',
            'To send booking updates and payment updates on the app and on your phone.',
            'To meet accounting and legal requirements.',
          ]}
        />
      </section>
      <section>
        <h2 className="text-lg font-semibold text-gray-900 mb-2">What we do not do</h2>
        <p>
          We do not sell your personal data. We do not share it with advertisers. We share data
          only with the lodge for your booking, with service providers that host our app and send
          SMS (for example our cloud host, database host, and SMS provider), and when the law
          requires it.
        </p>
      </section>
      <section>
        <h2 className="text-lg font-semibold text-gray-900 mb-2">Data retention</h2>
        <p>
          We keep personal data while your account is active and for the period needed for
          accounting and legal requirements. After that, we delete it.
        </p>
      </section>
      <section>
        <h2 className="text-lg font-semibold text-gray-900 mb-2">Your choices</h2>
        <Points
          items={[
            'You can correct your profile details from the Edit Profile screen in the app or website.',
            'You can turn off location permission at any time in your device settings.',
            'You can ask us to delete your account and personal data. See the account deletion page.',
          ]}
        />
        <p className="mt-2">
          <Link to="/delete-account" className="text-primary hover:underline">How to delete your account</Link>
        </p>
      </section>
      <section>
        <h2 className="text-lg font-semibold text-gray-900 mb-2">Children</h2>
        <p>The service is not directed at children under 13. We do not knowingly collect their data.</p>
      </section>
      <section>
        <h2 className="text-lg font-semibold text-gray-900 mb-2">Contact</h2>
        <p>
          For any privacy question, email{' '}
          <a href={`mailto:${SUPPORT_EMAIL}`} className="text-primary hover:underline">{SUPPORT_EMAIL}</a>.
        </p>
      </section>
    </LegalShell>
  )
}

export function DeleteAccount() {
  return (
    <LegalShell title="Delete My Account and Data">
      <section>
        <p>
          You can ask Yadadri Stay to delete your account and the personal data linked to it.
          Your account is linked to your mobile number.
        </p>
      </section>
      <section>
        <h2 className="text-lg font-semibold text-gray-900 mb-2">How to request deletion</h2>
        <ol className="list-decimal pl-5 space-y-2">
          <li>
            Send an email from the email address on your profile to{' '}
            <a href={`mailto:${SUPPORT_EMAIL}?subject=Delete%20my%20Yadadri%20Stay%20account`} className="text-primary hover:underline">{SUPPORT_EMAIL}</a>{' '}
            with the subject "Delete my Yadadri Stay account".
          </li>
          <li>Write the mobile number that you use to log in to the app or website.</li>
          <li>We verify the request with an OTP on that mobile number.</li>
          <li>We delete your account within 7 working days and send you a confirmation email.</li>
        </ol>
      </section>
      <section>
        <h2 className="text-lg font-semibold text-gray-900 mb-2">What we delete</h2>
        <Points
          items={[
            'Your name, phone number, email address, and profile details.',
            'Your login and session data.',
            'Your app notifications and saved preferences.',
          ]}
        />
      </section>
      <section>
        <h2 className="text-lg font-semibold text-gray-900 mb-2">What we may keep</h2>
        <Points
          items={[
            'Booking and payment records that we must keep for accounting, tax, and legal requirements. We keep these only for the period the law requires.',
            'Reviews or complaints that we must keep to resolve a dispute with a lodge.',
          ]}
        />
      </section>
      <section>
        <h2 className="text-lg font-semibold text-gray-900 mb-2">Contact</h2>
        <p>
          Email{' '}
          <a href={`mailto:${SUPPORT_EMAIL}`} className="text-primary hover:underline">{SUPPORT_EMAIL}</a>{' '}
          for any question about this process.
        </p>
      </section>
    </LegalShell>
  )
}
