import { useState, useEffect } from 'react'
import { Link, useNavigate } from 'react-router-dom'
import { Phone, AlertCircle, ArrowLeft } from 'lucide-react'
import { useAuth } from '../context/AuthContext'
import toast from 'react-hot-toast'

export default function Login() {
  const { requestOtp, login } = useAuth()
  const navigate = useNavigate()
  const [step, setStep] = useState('phone')
  const [phone, setPhone] = useState('')
  const [otp, setOtp] = useState('')
  const [cooldown, setCooldown] = useState(0)
  const [devCode, setDevCode] = useState('')
  const [errors, setErrors] = useState({})
  const [loading, setLoading] = useState(false)

  useEffect(() => {
    if (cooldown <= 0) return
    const timer = setTimeout(() => setCooldown((c) => (c <= 1 ? 0 : c - 1)), 1000)
    return () => clearTimeout(timer)
  }, [cooldown])

  const cleanPhone = phone.replace(/\D/g, '').slice(0, 10)

  // Step 1: ask the server to send an OTP to this mobile number.
  const handleSendOtp = async (e) => {
    if (e) e.preventDefault()
    if (!cleanPhone) {
      setErrors({ phone: 'Phone number is required' })
      return
    }
    if (!/^[6-9]\d{9}$/.test(cleanPhone)) {
      setErrors({ phone: 'Enter a valid 10-digit Indian phone number' })
      return
    }

    setLoading(true)
    setErrors({})
    try {
      const data = await requestOtp(cleanPhone, 'login')
      setStep('otp')
      setOtp('')
      setDevCode(data?.devCode || '')
      setCooldown(data?.resendAfterSeconds || 30)
      toast.success('OTP sent to your mobile number')
    } catch (error) {
      const message = error.response?.data?.message || 'Could not send OTP. Please try again.'
      setErrors({ form: message })
      toast.error(message)
    } finally {
      setLoading(false)
    }
  }

  // Step 2: check the OTP and sign in.
  const handleVerifyOtp = async (e) => {
    e.preventDefault()
    if (!/^\d{6}$/.test(otp)) {
      setErrors({ otp: 'Enter the 6 digit OTP' })
      return
    }

    setLoading(true)
    setErrors({})
    try {
      await login(cleanPhone, otp)
      toast.success('Welcome back!')
      navigate('/')
    } catch (error) {
      const message = error.response?.data?.message || 'Could not sign in. Please try again.'
      setErrors({ otp: message })
      toast.error(message)
    } finally {
      setLoading(false)
    }
  }

  const changeNumber = () => {
    setStep('phone')
    setOtp('')
    setDevCode('')
    setErrors({})
  }

  return (
    <div className="min-h-screen bg-gradient-to-br from-primary/5 via-white to-accent/5 flex items-center justify-center p-4">
      <div className="w-full max-w-md">
        <div className="text-center mb-8">
          <Link to="/" className="inline-flex items-center gap-2 mb-6">
            <span className="text-4xl" role="img" aria-label="Temple">🕉️</span>
            <span className="text-3xl font-bold text-primary">Yadadri Stay</span>
          </Link>
          <h1 className="text-3xl font-bold text-gray-900">Welcome Back</h1>
          <p className="text-gray-600 mt-2">
            {step === 'phone'
              ? 'Log in with your mobile number. No password is needed.'
              : 'Enter the 6 digit OTP sent to your mobile number.'}
          </p>
        </div>

        <div className="bg-white rounded-2xl shadow-xl p-8">
          {step === 'phone' && (
            <form onSubmit={handleSendOtp} className="space-y-6" noValidate>
              <div>
                <label htmlFor="phone" className="block text-sm font-medium text-gray-700 mb-1">
                  Phone Number
                </label>
                <div className="relative">
                  <Phone className="absolute left-3 top-1/2 -translate-y-1/2 w-5 h-5 text-gray-400" aria-hidden="true" />
                  <input
                    id="phone"
                    type="tel"
                    inputMode="numeric"
                    maxLength={10}
                    value={phone}
                    onChange={(e) => {
                      setPhone(e.target.value.replace(/\D/g, '').slice(0, 10))
                      if (errors.phone || errors.form) setErrors((prev) => ({ ...prev, phone: '', form: '' }))
                    }}
                    placeholder="9876543210"
                    className={`input-field pl-10 ${errors.phone ? 'border-red-500 focus:ring-red-500' : ''}`}
                    disabled={loading}
                    autoComplete="tel"
                  />
                </div>
                {errors.phone && <p className="mt-1 text-sm text-red-500 flex items-center gap-1"><AlertCircle className="w-4 h-4" />{errors.phone}</p>}
              </div>

              {errors.form && (
                <div className="bg-red-50 border border-red-200 text-red-700 px-4 py-3 rounded-lg text-sm flex items-center gap-2">
                  <AlertCircle className="w-5 h-5 flex-shrink-0" />
                  <div>
                    <p>{errors.form}</p>
                    {/not registered/i.test(errors.form) && (
                      <Link to="/register" className="font-semibold underline">Create an account with OTP</Link>
                    )}
                  </div>
                </div>
              )}

              <button
                type="submit"
                disabled={loading}
                className="btn-primary w-full py-3 text-lg disabled:opacity-50 disabled:cursor-not-allowed flex items-center justify-center gap-2"
              >
                {loading ? 'Sending OTP...' : 'Send OTP'}
              </button>

              <p className="text-center text-sm text-gray-600">
                Don't have an account?{' '}
                <Link to="/register" className="text-primary font-semibold hover:underline">
                  Sign Up
                </Link>
              </p>
            </form>
          )}

          {step === 'otp' && (
            <form onSubmit={handleVerifyOtp} className="space-y-6" noValidate>
              <div className="bg-primary/5 border border-primary/10 text-gray-700 px-4 py-3 rounded-lg text-sm">
                We sent a 6 digit code to <strong>+91 {cleanPhone}</strong>.
                {devCode && <p className="mt-1 font-mono">Development code: {devCode}</p>}
              </div>

              <div>
                <label htmlFor="otp" className="block text-sm font-medium text-gray-700 mb-1">
                  Enter OTP
                </label>
                <input
                  id="otp"
                  type="text"
                  inputMode="numeric"
                  maxLength={6}
                  autoComplete="one-time-code"
                  value={otp}
                  onChange={(e) => {
                    setOtp(e.target.value.replace(/\D/g, '').slice(0, 6))
                    if (errors.otp) setErrors((prev) => ({ ...prev, otp: '' }))
                  }}
                  placeholder="••••••"
                  className={`input-field text-center text-2xl tracking-[0.5em] font-mono ${errors.otp ? 'border-red-500 focus:ring-red-500' : ''}`}
                  disabled={loading}
                />
                {errors.otp && <p className="mt-1 text-sm text-red-500 flex items-center gap-1"><AlertCircle className="w-4 h-4" />{errors.otp}</p>}
              </div>

              <button
                type="submit"
                disabled={loading}
                className="btn-primary w-full py-3 text-lg disabled:opacity-50 disabled:cursor-not-allowed flex items-center justify-center gap-2"
              >
                {loading ? 'Verifying...' : 'Verify OTP & Sign In'}
              </button>

              <div className="flex items-center justify-between text-sm">
                <button
                  type="button"
                  onClick={changeNumber}
                  disabled={loading}
                  className="text-gray-600 hover:text-gray-900 font-medium flex items-center gap-1"
                >
                  <ArrowLeft className="w-4 h-4" />
                  Change number
                </button>
                <button
                  type="button"
                  onClick={handleSendOtp}
                  disabled={loading || cooldown > 0}
                  className="text-primary font-medium hover:underline disabled:text-gray-400 disabled:no-underline"
                >
                  {cooldown > 0 ? `Resend OTP in ${cooldown}s` : 'Resend OTP'}
                </button>
              </div>
            </form>
          )}

          <div className="mt-6 text-center text-sm text-gray-500">
            By continuing, you agree to our{' '}
            <Link to="/terms" className="text-primary hover:underline">Terms of Service</Link>
            {' '}and{' '}
            <Link to="/privacy" className="text-primary hover:underline">Privacy Policy</Link>
          </div>
        </div>
      </div>
    </div>
  )
}
