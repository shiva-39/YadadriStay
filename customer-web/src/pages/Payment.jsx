import { useState, useEffect } from 'react'
import { Link, useParams, useNavigate } from 'react-router-dom'
import { CreditCard, Loader2, CheckCircle, Shield } from 'lucide-react'
import { bookingsAPI, paymentsAPI } from '../services/api'
import { useRealtime } from '../services/sync'
import { useAuth } from '../context/AuthContext'
import toast from 'react-hot-toast'

export default function Payment() {
  const { bookingId } = useParams()
  const { isAuthenticated } = useAuth()
  const navigate = useNavigate()
  const [loading, setLoading] = useState(true)
  const [processing, setProcessing] = useState(false)
  const [booking, setBooking] = useState(null)
  const [payment, setPayment] = useState(null)
  const [options, setOptions] = useState(null)
  const [formData, setFormData] = useState({
    upiId: '',
    transactionId: '',
    screenshot: null,
  })
  const [preview, setPreview] = useState(null)

  const loadPaymentData = async ({ silent = false } = {}) => {
    if (!silent) setLoading(true)
    try {
      const bookingRes = await bookingsAPI.getById(bookingId)
      const b = bookingRes.data.data?.booking || null
      setBooking(b)
      setPayment(b?.payment || null)
      try {
        const payRes = await paymentsAPI.getByBooking(bookingId)
        if (payRes.data.data?.payment) setPayment(payRes.data.data.payment)
      } catch (e) {
        // No payment record yet; booking.payment is enough.
      }
      try {
        const optRes = await paymentsAPI.getOptions(bookingId)
        setOptions(optRes.data.data)
      } catch (e) {
        setOptions(null)
      }
    } catch (error) {
      console.error('Failed to load payment data:', error)
      if (!silent) toast.error(error.response?.data?.message || 'Failed to load booking')
      setBooking(null)
    } finally {
      setLoading(false)
    }
  }

  useEffect(() => {
    if (isAuthenticated && bookingId) loadPaymentData()
  }, [isAuthenticated, bookingId])

  useRealtime(() => {
    if (isAuthenticated && bookingId) loadPaymentData({ silent: true })
  }, { entities: ['booking', 'payment'] })

  const handleFileChange = (e) => {
    const file = e.target.files[0]
    if (file) {
      if (!file.type.startsWith('image/')) {
        toast.error('Please upload an image file')
        return
      }
      if (file.size > 5 * 1024 * 1024) {
        toast.error('File size must be less than 5MB')
        return
      }
      setFormData(prev => ({ ...prev, screenshot: file }))
      setPreview(URL.createObjectURL(file))
    }
  }

  const handleSubmit = async (e) => {
    e.preventDefault()
    if (!formData.screenshot) {
      toast.error('Please upload payment screenshot')
      return
    }
    if (formData.transactionId.trim().length < 10) {
      toast.error('Enter the full UPI transaction reference (at least 10 characters)')
      return
    }

    setProcessing(true)
    try {
      const form = new FormData()
      form.append('bookingId', bookingId)
      form.append('transactionId', formData.transactionId.trim())
      form.append('upi', JSON.stringify({
        vpa: options?.upiId || undefined,
        transactionRef: formData.transactionId.trim(),
        payerVPA: formData.upiId.trim() || undefined,
      }))
      form.append('screenshot', formData.screenshot)

      await paymentsAPI.create(form)
      toast.success('Payment submitted! The booking is confirmed after admin verification.')
      navigate(`/booking-confirmation/${bookingId}`)
    } catch (error) {
      toast.error(error.response?.data?.message || 'Payment submission failed')
    } finally {
      setProcessing(false)
    }
  }

  const formatCurrency = (amount) => {
    return new Intl.NumberFormat('en-IN', { style: 'currency', currency: 'INR', minimumFractionDigits: 0 }).format(amount || 0)
  }

  if (!isAuthenticated) {
    return (
      <div className="min-h-screen flex items-center justify-center p-4">
        <div className="text-center max-w-md">
          <h2 className="text-2xl font-bold text-gray-900 mb-2">Please Login</h2>
          <Link to="/login" className="btn-primary inline-block">Login / Sign Up</Link>
        </div>
      </div>
    )
  }

  if (loading) {
    return (
      <div className="min-h-screen flex items-center justify-center">
        <div className="animate-spin rounded-full h-12 w-12 border-4 border-primary border-t-transparent"></div>
      </div>
    )
  }

  if (!booking) {
    return (
      <div className="min-h-screen flex items-center justify-center p-4">
        <div className="text-center max-w-md">
          <h2 className="text-2xl font-bold text-gray-900 mb-2">Booking Not Found</h2>
          <Link to="/bookings" className="btn-primary inline-block mt-4">My Bookings</Link>
        </div>
      </div>
    )
  }

  const advanceAmount = booking.pricing?.advanceAmount || 0
  const totalAmount = booking.pricing?.totalAmount || 0
  const balanceAmount = booking.pricing?.remainingAmount ?? Math.max(0, totalAmount - advanceAmount)
  const paymentStatus = payment?.status || 'awaiting_payment'
  const canPay = booking.status === 'pending_payment' && ['awaiting_payment', 'rejected'].includes(paymentStatus)
  const submitted = ['payment_submitted', 'pending_verification'].includes(paymentStatus)
  const verified = paymentStatus === 'verified'

  return (
    <div className="min-h-screen bg-gray-50">
      <div className="container-custom py-8">
        <div className="max-w-2xl mx-auto">
          <Link to={`/booking/${bookingId}`} className="inline-flex items-center gap-2 text-primary hover:underline mb-6">
            ← Back to Booking
          </Link>

          <div className="card overflow-hidden">
            <div className="bg-primary text-white p-6">
              <div className="flex items-center justify-between mb-2">
                <h1 className="text-2xl font-bold">Pay Advance</h1>
                <span className="px-3 py-1 rounded-full text-xs font-semibold bg-white/20">
                  {verified ? 'Payment Verified' : submitted ? 'Under Verification' : canPay ? 'Payment Pending' : String(booking.status).replace(/_/g, ' ')}
                </span>
              </div>
              <p className="text-[#F3EADB]/75">Booking {booking.bookingId}</p>
            </div>

            <div className="p-6 space-y-6">
              <div className="bg-gray-50 rounded-lg p-4">
                <h3 className="section-title mb-4">Payment Summary</h3>
                <div className="space-y-2 text-sm">
                  <div className="flex justify-between">
                    <span className="text-gray-600">Advance to pay now</span>
                    <span className="font-semibold text-primary">{formatCurrency(advanceAmount)}</span>
                  </div>
                  <div className="flex justify-between">
                    <span className="text-gray-600">Balance at lodge</span>
                    <span className="font-semibold">{formatCurrency(balanceAmount)}</span>
                  </div>
                  <div className="flex justify-between">
                    <span className="text-gray-600">Total</span>
                    <span className="font-bold text-lg">{formatCurrency(totalAmount)}</span>
                  </div>
                </div>
              </div>

              {canPay && (
                <>
                  <div className="bg-blue-50 border border-blue-200 rounded-lg p-4 space-y-2 text-sm text-blue-900">
                    <p className="font-semibold">Pay {formatCurrency(advanceAmount)} by UPI</p>
                    {options?.upiId && (
                      <p>UPI ID: <span className="font-mono font-semibold">{options.upiId}</span></p>
                    )}
                    {options?.qrCodeUrl && (
                      <img src={options.qrCodeUrl} alt="UPI QR Code" className="w-40 h-40 bg-white p-2 rounded-lg" />
                    )}
                    <p>After paying, upload the screenshot and enter the transaction reference below.</p>
                  </div>

                  {paymentStatus === 'rejected' && payment?.verification?.rejectionReason && (
                    <div className="bg-red-50 border border-red-200 rounded-lg p-4 text-sm text-red-800">
                      Last payment was rejected: {payment.verification.rejectionReason}
                    </div>
                  )}

                  <form onSubmit={handleSubmit} className="space-y-5" encType="multipart/form-data">
                    <div>
                      <label htmlFor="pay-txn" className="block text-sm font-medium mb-2">Transaction ID / UTR *</label>
                      <input
                        id="pay-txn"
                        type="text"
                        value={formData.transactionId}
                        onChange={(e) => setFormData(prev => ({ ...prev, transactionId: e.target.value }))}
                        placeholder="Enter UPI transaction reference"
                        className="input-field"
                        required
                      />
                    </div>

                    <div>
                      <label htmlFor="pay-upi" className="block text-sm font-medium mb-2">Your UPI ID (optional)</label>
                      <input
                        id="pay-upi"
                        type="text"
                        value={formData.upiId}
                        onChange={(e) => setFormData(prev => ({ ...prev, upiId: e.target.value }))}
                        placeholder="yourname@upi"
                        className="input-field"
                      />
                    </div>

                    <div>
                      <label className="block text-sm font-medium mb-2">Payment Screenshot *</label>
                      <div className="border-2 border-dashed border-gray-300 rounded-lg p-6 text-center hover:border-primary/50 transition-colors">
                        <input
                          type="file"
                          accept="image/*"
                          onChange={handleFileChange}
                          className="hidden"
                          id="screenshot-upload"
                        />
                        <label htmlFor="screenshot-upload" className="cursor-pointer">
                          {preview ? (
                            <div className="relative w-32 h-32 mx-auto mb-2">
                              <img src={preview} alt="Preview" className="w-full h-full object-cover rounded" />
                            </div>
                          ) : (
                            <div>
                              <CreditCard className="w-12 h-12 mx-auto text-gray-400 mb-2" />
                              <p className="text-gray-600">Click to upload payment screenshot</p>
                              <p className="text-sm text-gray-500 mt-1">PNG, JPG up to 5MB</p>
                            </div>
                          )}
                        </label>
                      </div>
                    </div>

                    <button type="submit" disabled={processing || !formData.screenshot} className="btn-primary w-full py-3">
                      {processing ? (
                        <>
                          <Loader2 className="w-5 h-5 animate-spin mr-2" /> Submitting...
                        </>
                      ) : (
                        `Submit Payment ${formatCurrency(advanceAmount)}`
                      )}
                    </button>

                    <div className="flex items-center gap-3 p-4 bg-gray-50 rounded-lg">
                      <Shield className="w-5 h-5 text-gray-400" />
                      <div>
                        <p className="font-semibold text-sm">Secure Payment</p>
                        <p className="text-xs text-gray-500">The admin checks your screenshot and confirms the booking.</p>
                      </div>
                    </div>
                  </form>
                </>
              )}

              {submitted && (
                <div className="bg-blue-50 border border-blue-200 rounded-lg p-4 flex items-center gap-3">
                  <Loader2 className="w-6 h-6 text-blue-600 animate-spin flex-shrink-0" />
                  <div>
                    <p className="font-semibold text-blue-800">Payment Under Verification</p>
                    <p className="text-sm text-blue-700">The admin will verify your payment soon. This page updates live.</p>
                  </div>
                </div>
              )}

              {verified && (
                <div className="text-center py-6">
                  <CheckCircle className="w-16 h-16 text-green-500 mx-auto mb-4" />
                  <h3 className="text-xl font-semibold text-green-700 mb-2">Payment Verified</h3>
                  <p className="text-gray-600 mb-6">Your booking is confirmed.</p>
                  <Link to={`/booking/${bookingId}`} className="btn-primary inline-flex items-center gap-2">View Booking</Link>
                </div>
              )}

              {!canPay && !submitted && !verified && (
                <div className="bg-yellow-50 border border-yellow-200 rounded-lg p-4 text-sm text-yellow-800">
                  This booking cannot take a payment now. Status: {String(booking.status).replace(/_/g, ' ')}.
                  <div className="mt-3">
                    <Link to={`/booking/${bookingId}`} className="btn-primary inline-flex">View Booking</Link>
                  </div>
                </div>
              )}
            </div>
          </div>
        </div>
      </div>
    </div>
  )
}
