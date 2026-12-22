import { useState, useEffect } from 'react'
import { Link, useNavigate } from 'react-router-dom'
import { Phone, User, AlertCircle, ArrowLeft } from 'lucide-react'
import { useAuth } from '../context/AuthContext'
import toast from 'react-hot-toast'

export default function Register() {
  const { requestOtp, register } = useAuth()
  const navigate = useNavigate()
  const [step, setStep] = useState('details')
  const [formData, setFormData] = useState({ fullName: '', phone: '' })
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

  const cleanPhone = formData.phone.replace(/\D/g, '').slice(0, 10)

  // Step 1: check name and phone, then ask the server to send an OTP.
  const handleSendOtp = async (e) => {
    if (e) e.preventDefault()
    const newErrors = {}
    if (formData.fullName.trim().length < 2) newErrors.fullName = 'Full name is required'
    if (!cleanPhone) newErrors.phone = 'Phone number is required'
    else if (!/^[6-9]\d{9}$/.test(cleanPhone)) newErrors.phone = 'Enter a valid 10-digit Indian phone number'
    setErrors(newErrors)
    if (Object.keys(newErrors).length > 0) return

    setLoading(true)
    try {
      const data = await requestOtp(cleanPhone, 'register')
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

  // Step 2: check the OTP and create the account.
  const handleVerifyOtp = async (e) => {
    e.preventDefault()
    if (!/^\d{6}$/.test(otp)) {
      setErrors({ otp: 'Enter the 6 digit OTP' })
      return
    }

    setLoading(true)
    setErrors({})
    try {
      await register({ fullName: formData.fullName.trim(), phone: cleanPhone, code: otp })
      toast.success('Account created successfully!')
      navigate('/')
    } catch (error) {
      const message = error.response?.data?.message || 'Registration failed. Please try again.'
      setErrors({ otp: message })
      toast.error(message)
    } finally {
      setLoading(false)
    }
  }

  const changeDetails = () => {
    setStep('details')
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
          <div className="flex justify-center gap-2 mb-6">
            <div className={`w-16 h-1 rounded-full transition-colors ${step === 'details' ? 'bg-primary' : 'bg-gray-200'}`} />
            <div className="w-2 h-1 bg-gray-200 mx-1" />
            <div className={`w-16 h-1 rounded-full transition-colors ${step === 'otp' ? 'bg-primary' : 'bg-gray-200'}`} />
          </div>
          <h1 className="text-2xl font-bold text-gray-900">
            {step === 'details' ? 'Create Your Account' : 'Verify Your Mobile Number'}
          </h1>
          <p className="text-gray-600 mt-1">
            {step === 'details' ? 'Enter your name and mobile number. No password is needed.' : 'Enter the 6 digit OTP sent to your mobile number.'}
          </p>
        </div>

        <div className="bg-white rounded-2xl shadow-xl p-8">
          {step === 'details' && (
            <form onSubmit={handleSendOtp} className="space-y-5" noValidate>
              <div>
                <label htmlFor="fullName" className="block text-sm font-medium text-gray-700 mb-1">Full Name</label>
                <div className="relative">
                  <User className="absolute left-3 top-1/2 -translate-y-1/2 w-5 h-5 text-gray-400" />
                  <input
                    id="fullName"
                    type="text"
                    value={formData.fullName}
                    onChange={(e) => {
                      setFormData((prev) => ({ ...prev, fullName: e.target.value }))
                      if (errors.fullName) setErrors((prev) => ({ ...prev, fullName: '' }))
                    }}
                    placeholder="Full Name"
                    className={`input-field pl-10 ${errors.fullName ? 'border-red-500 focus:ring-red-500' : ''}`}
                    autoComplete="name"
                    disabled={loading}
                  />
                </div>
                {errors.fullName && <p className="mt-1 text-sm text-red-500">{errors.fullName}</p>}
              </div>
              <div>
                <label htmlFor="phone" className="block text-sm font-medium text-gray-700 mb-1">Phone Number</label>
                <div className="relative">
                  <Phone className="absolute left-3 top-1/2 -translate-y-1/2 w-5 h-5 text-gray-400" />
                  <input
                    id="phone"
                    type="tel"
                    inputMode="numeric"
                    value={formData.phone}
                    onChange={(e) => {
                      setFormData((prev) => ({ ...prev, phone: e.target.value.replace(/\D/g, '').slice(0, 10) }))
                      if (errors.phone || errors.form) setErrors((prev) => ({ ...prev, phone: '', form: '' }))
                    }}
                    placeholder="9876543210"
                    className={`input-field pl-10 ${errors.phone ? 'border-red-500 focus:ring-red-500' : ''}`}
                    maxLength={10}
                    autoComplete="tel"
                    disabled={loading}
                  />
                </div>
                {errors.phone && <p className="mt-1 text-sm text-red-500">{errors.phone}</p>}
              </div>

              {errors.form && (
                <div className="bg-red-50 border border-red-200 text-red-700 px-4 py-3 rounded-lg text-sm flex items-center gap-2">
                  <AlertCircle className="w-5 h-5 flex-shrink-0" />
                  <div>
                    <p>{errors.form}</p>
                    {/already registered/i.test(errors.form) && (
                      <Link to="/login" className="font-semibold underline">Go to login</Link>
                    )}
                  </div>
                </div>
              )}

              <button type="submit" disabled={loading} className="btn-primary w-full py-3 disabled:opacity-50">
                {loading ? 'Sending OTP...' : 'Send OTP'}
              </button>

              <p className="text-center text-sm text-gray-600">
                Already have an account?{' '}
                <Link to="/login" className="text-primary font-semibold hover:underline">Sign In</Link>
              </p>
            </form>
          )}

          {step === 'otp' && (
            <form onSubmit={handleVerifyOtp} className="space-y-5" noValidate>
              <div className="bg-primary/5 border border-primary/10 text-gray-700 px-4 py-3 rounded-lg text-sm">
                We sent a 6 digit code to <strong>+91 {cleanPhone}</strong>.
                {devCode && <p className="mt-1 font-mono">Development code: {devCode}</p>}
              </div>

              <div>
                <label htmlFor="otp" className="block text-sm font-medium text-gray-700 mb-1">Enter OTP</label>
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

              <button type="submit" disabled={loading} className="btn-primary w-full py-3 disabled:opacity-50">
                {loading ? 'Creating Account...' : 'Verify OTP & Create Account'}
              </button>

              <div className="flex items-center justify-between text-sm">
                <button
                  type="button"
                  onClick={changeDetails}
                  disabled={loading}
                  className="text-gray-600 hover:text-gray-900 font-medium flex items-center gap-1"
                >
                  <ArrowLeft className="w-4 h-4" />
                  Change details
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
        </div>
      </div>
    </div>
  )
}
