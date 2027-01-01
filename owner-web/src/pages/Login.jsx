import { useState, useEffect } from 'react';
import { useNavigate } from 'react-router-dom';
import { useAuth } from '../context/AuthContext';
import { Building2, Loader2, AlertCircle, ArrowLeft, Clock } from 'lucide-react';
import toast from 'react-hot-toast';

export default function Login() {
  const [mode, setMode] = useState('login');
  const [step, setStep] = useState('phone');
  const [fullName, setFullName] = useState('');
  const [phone, setPhone] = useState('');
  const [otp, setOtp] = useState('');
  const [loading, setLoading] = useState(false);
  const [cooldown, setCooldown] = useState(0);
  const [devCode, setDevCode] = useState('');
  const [errors, setErrors] = useState({});
  const [pendingMessage, setPendingMessage] = useState('');

  const { requestOtp, requestRegisterOtp, verifyRegisterOtp, verifyOtp } = useAuth();
  const navigate = useNavigate();

  useEffect(() => {
    if (cooldown <= 0) return;
    const timer = setTimeout(() => setCooldown((c) => (c <= 1 ? 0 : c - 1)), 1000);
    return () => clearTimeout(timer);
  }, [cooldown]);

  const cleanPhone = phone.replace(/\D/g, '').slice(0, 10);
  const isRegister = mode === 'register';

  const validatePhone = () => {
    if (!cleanPhone) {
      setErrors({ phone: 'Phone number is required' });
      return false;
    }
    if (!/^[6-9]\d{9}$/.test(cleanPhone)) {
      setErrors({ phone: 'Please enter a valid 10-digit Indian phone number' });
      return false;
    }
    return true;
  };

  const validateName = () => {
    if (isRegister && fullName.trim().length < 2) {
      setErrors({ fullName: 'Enter your full name' });
      return false;
    }
    return true;
  };

  const switchMode = (nextMode) => {
    if (loading) return;
    setMode(nextMode);
    setStep('phone');
    setOtp('');
    setDevCode('');
    setErrors({});
  };

  // Step 1: ask for an OTP to the mobile number.
  const handleSendOtp = async (e) => {
    if (e) e.preventDefault();
    if (!validateName() || !validatePhone()) return;

    setLoading(true);
    setErrors({});
    try {
      const data = isRegister ? await requestRegisterOtp(cleanPhone) : await requestOtp(cleanPhone);
      setStep('otp');
      setOtp('');
      setDevCode(data?.devCode || '');
      setCooldown(data?.resendAfterSeconds || 30);
      toast.success('OTP sent to your mobile number');
    } catch (error) {
      const message = error.response?.data?.message || error.message || 'Could not send OTP. Please try again.';
      setErrors({ form: message });
      toast.error(message);
    } finally {
      setLoading(false);
    }
  };

  // Step 2: check the OTP and open the owner dashboard (or create the account).
  const handleVerifyOtp = async (e) => {
    e.preventDefault();
    if (!/^\d{6}$/.test(otp)) {
      setErrors({ otp: 'Enter the 6 digit OTP' });
      return;
    }

    setLoading(true);
    setErrors({});
    try {
      if (isRegister) {
        await verifyRegisterOtp(cleanPhone, otp, fullName.trim());
        setPendingMessage('Your lodge owner account request is sent to the admin for approval. You can log in after the admin approves your account.');
        setStep('pending');
        toast.success('Sign up complete. Waiting for admin approval.');
        return;
      }
      await verifyOtp(cleanPhone, otp);
      toast.success('Welcome back!');
      navigate('/dashboard');
    } catch (error) {
      const code = error.response?.data?.code;
      if (!isRegister && code === 'OWNER_PENDING_APPROVAL') {
        setPendingMessage(error.response?.data?.message || 'Your account is waiting for admin approval.');
        setStep('pending');
        return;
      }
      const message = error.response?.data?.message || error.message || 'Could not sign in. Please try again.';
      setErrors({ otp: message });
      toast.error(message);
    } finally {
      setLoading(false);
    }
  };

  const changeNumber = () => {
    setStep('phone');
    setOtp('');
    setDevCode('');
    setErrors({});
  };

  const backToLogin = () => {
    setMode('login');
    setStep('phone');
    setOtp('');
    setDevCode('');
    setErrors({});
    setPendingMessage('');
  };

  return (
    <div className="min-h-screen bg-gradient-to-br from-[#EEF3EC] via-[#F3EADB] to-[#FFE5D8] flex items-center justify-center p-4">
      <div className="w-full max-w-md">
        {/* Logo */}
        <div className="text-center mb-8">
          <div className="relative inline-flex items-center justify-center w-20 h-20 bg-primary-600 rounded-[24px] mb-4 shadow-[0_18px_36px_-18px_rgba(45,73,59,0.8)]">
            <Building2 className="w-10 h-10 text-white" />
            <span className="absolute -top-1 -right-1 w-5 h-5 rounded-full bg-accent border-4 border-[#F3EADB]" />
          </div>
          <h1 className="text-3xl font-bold text-gray-900">Yadadri Stay</h1>
          <p className="text-gray-600 mt-1">Lodge Owner Dashboard</p>
        </div>

        {/* Login Card */}
        <div className="bg-white rounded-2xl shadow-xl border border-gray-100 p-8">
          {step === 'pending' ? (
            <div className="text-center space-y-5">
              <div className="w-16 h-16 mx-auto rounded-full bg-amber-50 flex items-center justify-center">
                <Clock className="w-8 h-8 text-amber-600" />
              </div>
              <div>
                <h2 className="text-2xl font-bold text-gray-900 mb-2">Pending Approval</h2>
                <p className="text-gray-600 text-sm">{pendingMessage}</p>
              </div>
              <div className="p-4 bg-amber-50 border border-amber-200 rounded-lg text-sm text-amber-800 text-left">
                The admin reviews new lodge owner accounts in Owner Approvals. After approval, sign in with the same mobile number and OTP.
              </div>
              <button type="button" onClick={backToLogin} className="btn-primary w-full py-3">
                Back to Sign In
              </button>
            </div>
          ) : (
            <>
              <div className="flex gap-2 mb-6">
                <button
                  type="button"
                  onClick={() => switchMode('login')}
                  disabled={loading}
                  className={`flex-1 px-4 py-2 rounded-lg text-sm font-semibold transition-colors ${
                    !isRegister ? 'bg-primary-600 text-white' : 'bg-gray-100 text-gray-700 hover:bg-gray-200'
                  }`}
                >
                  Sign In
                </button>
                <button
                  type="button"
                  onClick={() => switchMode('register')}
                  disabled={loading}
                  className={`flex-1 px-4 py-2 rounded-lg text-sm font-semibold transition-colors ${
                    isRegister ? 'bg-primary-600 text-white' : 'bg-gray-100 text-gray-700 hover:bg-gray-200'
                  }`}
                >
                  Sign Up
                </button>
              </div>

              <h2 className="text-2xl font-bold text-gray-900 mb-2">
                {isRegister ? 'Create your owner account' : 'Sign in to your account'}
              </h2>
              <p className="text-gray-600 mb-8">
                {step === 'phone'
                  ? isRegister
                    ? 'Enter your name and mobile number. We send you a one-time code (OTP).'
                    : 'Enter your mobile number. We send you a one-time code (OTP).'
                  : isRegister
                    ? 'Enter the 6 digit code to send your account request for approval.'
                    : 'Enter the 6 digit code sent to your mobile number.'}
              </p>

              {step === 'phone' && (
                <form onSubmit={handleSendOtp} className="space-y-6" noValidate>
                  {isRegister && (
                    <div>
                      <label htmlFor="fullName" className="label">
                        Full Name
                      </label>
                      <input
                        type="text"
                        id="fullName"
                        name="fullName"
                        value={fullName}
                        onChange={(e) => {
                          setFullName(e.target.value);
                          if (errors.fullName || errors.form) setErrors((prev) => ({ ...prev, fullName: '', form: '' }));
                        }}
                        className={`input-field ${errors.fullName ? 'border-red-500 focus:ring-red-500' : ''}`}
                        placeholder="Your full name"
                        autoComplete="name"
                        disabled={loading}
                        aria-invalid={errors.fullName ? 'true' : 'false'}
                      />
                      {errors.fullName && (
                        <p className="mt-1 text-sm text-red-600 flex items-center gap-1">
                          <AlertCircle className="w-3 h-3" />
                          {errors.fullName}
                        </p>
                      )}
                    </div>
                  )}

                  <div>
                    <label htmlFor="phone" className="label">
                      Phone Number
                    </label>
                    <div className="relative">
                      <input
                        type="tel"
                        id="phone"
                        name="phone"
                        inputMode="numeric"
                        value={phone}
                        onChange={(e) => {
                          setPhone(e.target.value.replace(/\D/g, '').slice(0, 10));
                          if (errors.phone || errors.form) setErrors((prev) => ({ ...prev, phone: '', form: '' }));
                        }}
                        className={`input-field pl-10 ${errors.phone ? 'border-red-500 focus:ring-red-500' : ''}`}
                        placeholder="9876543210"
                        autoComplete="tel"
                        maxLength={10}
                        disabled={loading}
                        aria-invalid={errors.phone ? 'true' : 'false'}
                        aria-describedby={errors.phone ? 'phone-error' : undefined}
                      />
                      <div className="absolute left-3 top-1/2 -translate-y-1/2 text-gray-400">
                        <span className="text-sm font-medium">+91</span>
                      </div>
                    </div>
                    {errors.phone && (
                      <p id="phone-error" className="mt-1 text-sm text-red-600 flex items-center gap-1">
                        <AlertCircle className="w-3 h-3" />
                        {errors.phone}
                      </p>
                    )}
                  </div>

                  {errors.form && (
                    <div className="bg-red-50 border border-red-200 text-red-700 px-4 py-3 rounded-lg text-sm flex items-center gap-2">
                      <AlertCircle className="w-5 h-5 flex-shrink-0" />
                      <p>{errors.form}</p>
                    </div>
                  )}

                  <button type="submit" className="btn-primary w-full py-3" disabled={loading}>
                    {loading ? (
                      <span className="flex items-center justify-center gap-2">
                        <Loader2 className="w-5 h-5 animate-spin" />
                        Sending OTP...
                      </span>
                    ) : (
                      'Send OTP'
                    )}
                  </button>
                </form>
              )}

              {step === 'otp' && (
                <form onSubmit={handleVerifyOtp} className="space-y-6" noValidate>
                  <div className="p-4 bg-primary-50 border border-primary-100 rounded-lg text-sm text-gray-700">
                    We sent a 6 digit code to <strong>+91 {cleanPhone}</strong>.
                    {devCode && <p className="mt-1 font-mono">Development code: {devCode}</p>}
                  </div>

                  <div>
                    <label htmlFor="otp" className="label">
                      Enter OTP
                    </label>
                    <input
                      type="text"
                      id="otp"
                      name="otp"
                      inputMode="numeric"
                      autoComplete="one-time-code"
                      value={otp}
                      onChange={(e) => {
                        setOtp(e.target.value.replace(/\D/g, '').slice(0, 6));
                        if (errors.otp) setErrors((prev) => ({ ...prev, otp: '' }));
                      }}
                      className={`input-field text-center text-2xl tracking-[0.5em] font-mono ${errors.otp ? 'border-red-500 focus:ring-red-500' : ''}`}
                      placeholder="••••••"
                      maxLength={6}
                      disabled={loading}
                      aria-invalid={errors.otp ? 'true' : 'false'}
                      aria-describedby={errors.otp ? 'otp-error' : undefined}
                    />
                    {errors.otp && (
                      <p id="otp-error" className="mt-1 text-sm text-red-600 flex items-center gap-1">
                        <AlertCircle className="w-3 h-3" />
                        {errors.otp}
                      </p>
                    )}
                  </div>

                  <button type="submit" className="btn-primary w-full py-3" disabled={loading}>
                    {loading ? (
                      <span className="flex items-center justify-center gap-2">
                        <Loader2 className="w-5 h-5 animate-spin" />
                        Verifying...
                      </span>
                    ) : (
                      isRegister ? 'Verify OTP & Create Account' : 'Verify OTP & Sign In'
                    )}
                  </button>

                  <div className="flex items-center justify-between text-sm">
                    <button
                      type="button"
                      onClick={changeNumber}
                      className="text-gray-600 hover:text-gray-900 font-medium flex items-center gap-1"
                      disabled={loading}
                    >
                      <ArrowLeft className="w-4 h-4" />
                      Change number
                    </button>
                    <button
                      type="button"
                      onClick={handleSendOtp}
                      className="text-primary-600 hover:underline font-medium disabled:text-gray-400 disabled:no-underline"
                      disabled={loading || cooldown > 0}
                    >
                      {cooldown > 0 ? `Resend OTP in ${cooldown}s` : 'Resend OTP'}
                    </button>
                  </div>
                </form>
              )}

              <div className="mt-8 p-4 bg-gray-50 rounded-lg border border-gray-200">
                <p className="text-sm text-gray-600">
                  {isRegister
                    ? 'New lodge owner accounts go to the admin for approval. You can sign in after the admin approves your account.'
                    : 'No password is needed. Log in with the OTP sent to your registered mobile number.'}
                </p>
              </div>
            </>
          )}

          {/* Support link */}
          <div className="mt-6 text-center">
            <p className="text-sm text-gray-600">
              Need help?{' '}
              <a href="mailto:support@yadadristay.com" className="text-primary-600 hover:text-primary-700 font-medium">
                Contact Support
              </a>
            </p>
          </div>
        </div>

        {/* Footer */}
        <p className="text-center text-sm text-gray-500 mt-6">
          © {new Date().getFullYear()} Yadadri Stay. All rights reserved.
        </p>
      </div>
    </div>
  );
}
