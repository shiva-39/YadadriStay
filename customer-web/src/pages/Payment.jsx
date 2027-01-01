import { useState, useEffect, useCallback } from 'react'
import { Link, useParams, useNavigate } from 'react-router-dom'
import { Loader2, CheckCircle, Shield, AlertCircle } from 'lucide-react'
import { bookingsAPI, paymentsAPI } from '../services/api'
import { useRealtime } from '../services/sync'
import { useAuth } from '../context/AuthContext'
import toast from 'react-hot-toast'

const RAZORPAY_SCRIPT = 'https://checkout.razorpay.com/v1/checkout.js'

const loadRazorpayScript = () => {
  return new Promise((resolve, reject) => {
    if (window.Razorpay) {
      resolve()
      return
    }
    const existing = document.querySelector(`script[src="${RAZORPAY_SCRIPT}"]`)
    if (existing) {
      existing.addEventListener('load', () => resolve(), { once: true })
      existing.addEventListener('error', () => reject(new Error('Could not load Razorpay checkout')), { once: true })
      return
    }
    const script = document.createElement('script')
    script.src = RAZORPAY_SCRIPT
    script.async = true
    script.onload = () => resolve()
    script.onerror = () => reject(new Error('Could not load Razorpay checkout'))
    document.body.appendChild(script)
  })
}

export default function Payment() {
  const { bookingId } = useParams()
  const { isAuthenticated } = useAuth()
  const navigate = useNavigate()
  const [loading, setLoading] = useState(true)
  const [processing, setProcessing] = useState(false)
  const [booking, setBooking] = useState(null)
  const [payment, setPayment] = useState(null)
  const [errorMessage, setErrorMessage] = useState('')

  const loadPaymentData = useCallback(async ({ silent = false } = {}) => {
    if (!silent) setLoading(true)
    try {
      const bookingRes = await bookingsAPI.getById(bookingId)
      const b = bookingRes.data.data?.booking || null
      setBooking(b)
      setPayment(b?.payment || null)
      try {
        const payRes = await paymentsAPI.getByBooking(bookingId)
        if (payRes.data.data?.payment) setPayment(payRes.data.data.payment)
      } catch {
        // No payment record yet; booking.payment is enough.
      }
    } catch (error) {
      console.error('Failed to load payment data:', error)
      if (!silent) toast.error(error.response?.data?.message || 'Failed to load booking')
      setBooking(null)
    } finally {
      setLoading(false)
    }
  }, [bookingId])

  useEffect(() => {
    if (isAuthenticated && bookingId) loadPaymentData()
  }, [isAuthenticated, bookingId, loadPaymentData])

  useRealtime(() => {
    if (isAuthenticated && bookingId) loadPaymentData({ silent: true })
  }, { entities: ['booking', 'payment'] })

  const handlePayNow = async () => {
    if (processing) return
    setProcessing(true)
    setErrorMessage('')
    try {
      await loadRazorpayScript()
      const orderRes = await paymentsAPI.createGatewayOrder(bookingId)
      const order = orderRes.data.data

      const checkout = new window.Razorpay({
        key: order.keyId,
        amount: order.amount,
        currency: order.currency || 'INR',
        name: 'Yadadri Stay',
        description: `Advance payment for booking ${order.bookingId}`,
        order_id: order.orderId,
        prefill: {
          name: order.prefill?.name || '',
          contact: order.prefill?.contact || '',
        },
        theme: { color: '#2D493B' },
        handler: async (response) => {
          try {
            await paymentsAPI.verifyGateway({
              razorpay_order_id: response.razorpay_order_id,
              razorpay_payment_id: response.razorpay_payment_id,
              razorpay_signature: response.razorpay_signature,
            })
            toast.success('Payment successful! Your booking is confirmed.')
            navigate(`/booking-confirmation/${bookingId}`)
          } catch (error) {
            console.error('Payment verification failed:', error)
            setErrorMessage(error.response?.data?.message || 'We could not confirm your payment yet. If money was debited, it will be confirmed automatically.')
            toast.error(error.response?.data?.message || 'Could not confirm payment')
            loadPaymentData({ silent: true })
          } finally {
            setProcessing(false)
          }
        },
        modal: {
          ondismiss: () => {
            setProcessing(false)
            toast('Payment cancelled. You can try again.')
            loadPaymentData({ silent: true })
          },
        },
      })

      checkout.on('payment.failed', (response) => {
        const description = response?.error?.description || 'Payment failed. Please try again.'
        setErrorMessage(description)
        toast.error(description)
        setProcessing(false)
        loadPaymentData({ silent: true })
      })

      checkout.open()
    } catch (error) {
      console.error('Failed to start payment:', error)
      const message = error.response?.data?.message || error.message || 'Could not start payment. Please try again.'
      setErrorMessage(message)
      toast.error(message)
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
  const verified = paymentStatus === 'verified'
  const expired = booking.status === 'expired' || (booking.expiresAt && new Date(booking.expiresAt).getTime() <= Date.now())
  const canPay = booking.status === 'pending_payment' && paymentStatus === 'awaiting_payment' && !expired
  const gatewayFailed = payment?.gateway?.status === 'failed'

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
                  {verified ? 'Payment Verified' : canPay ? 'Payment Pending' : String(booking.status).replace(/_/g, ' ')}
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

              {errorMessage && (
                <div className="bg-red-50 border border-red-200 rounded-lg p-4 text-sm text-red-800 flex items-start gap-3">
                  <AlertCircle className="w-5 h-5 flex-shrink-0 mt-0.5" />
                  <p>{errorMessage}</p>
                </div>
              )}

              {gatewayFailed && !verified && (
                <div className="bg-yellow-50 border border-yellow-200 rounded-lg p-4 text-sm text-yellow-800">
                  The last payment attempt did not complete. No money was taken. You can try again.
                </div>
              )}

              {canPay && (
                <>
                  <div className="bg-blue-50 border border-blue-200 rounded-lg p-4 space-y-2 text-sm text-blue-900">
                    <p className="font-semibold">Pay {formatCurrency(advanceAmount)} securely with Razorpay</p>
                    <p>Use UPI, card, net banking or wallet in the secure Razorpay checkout. Your booking is confirmed automatically after payment.</p>
                  </div>

                  <button
                    type="button"
                    onClick={handlePayNow}
                    disabled={processing}
                    className="btn-primary w-full py-3"
                  >
                    {processing ? (
                      <>
                        <Loader2 className="w-5 h-5 animate-spin mr-2 inline" /> Opening secure checkout...
                      </>
                    ) : (
                      `Pay ${formatCurrency(advanceAmount)} with Razorpay`
                    )}
                  </button>

                  <div className="flex items-center gap-3 p-4 bg-gray-50 rounded-lg">
                    <Shield className="w-5 h-5 text-gray-400" />
                    <div>
                      <p className="font-semibold text-sm">Secure Payment</p>
                      <p className="text-xs text-gray-500">Payments are processed by Razorpay. The booking is confirmed automatically.</p>
                    </div>
                  </div>
                </>
              )}

              {verified && (
                <div className="text-center py-6">
                  <CheckCircle className="w-16 h-16 text-green-500 mx-auto mb-4" />
                  <h3 className="text-xl font-semibold text-green-700 mb-2">Payment Verified</h3>
                  <p className="text-gray-600 mb-6">Your booking is confirmed.</p>
                  <Link to={`/booking/${bookingId}`} className="btn-primary inline-flex items-center gap-2">View Booking</Link>
                </div>
              )}

              {!canPay && !verified && (
                <div className="bg-yellow-50 border border-yellow-200 rounded-lg p-4 text-sm text-yellow-800">
                  {expired
                    ? 'This booking expired because the advance payment was not completed in time. Please book again.'
                    : `This booking cannot take a payment now. Status: ${String(booking.status).replace(/_/g, ' ')}.`}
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
