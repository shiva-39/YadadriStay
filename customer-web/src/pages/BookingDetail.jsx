import { useState, useEffect } from 'react'
import { Link, useParams } from 'react-router-dom'
import { Calendar, MapPin, Clock, Users } from 'lucide-react'
import { bookingsAPI } from '../services/api'
import { useRealtime } from '../services/sync'
import { useAuth } from '../context/AuthContext'
import toast from 'react-hot-toast'

const STATUS_COLORS = {
  pending_payment: 'bg-yellow-100 text-yellow-800',
  pending_verification: 'bg-blue-100 text-blue-800',
  confirmed: 'bg-green-100 text-green-800',
  checked_in: 'bg-purple-100 text-purple-800',
  completed: 'bg-gray-100 text-gray-800',
  cancelled: 'bg-red-100 text-red-800',
  expired: 'bg-red-100 text-red-800',
  refunded: 'bg-orange-100 text-orange-800',
  no_show: 'bg-red-100 text-red-800',
}

const STATUS_LABELS = {
  pending_payment: 'Pending Payment',
  pending_verification: 'Pending Verification',
  confirmed: 'Confirmed',
  checked_in: 'Checked In',
  completed: 'Completed',
  cancelled: 'Cancelled',
  expired: 'Expired',
  refunded: 'Refunded',
  no_show: 'No Show',
}

export default function BookingDetail() {
  const { id } = useParams()
  const { isAuthenticated } = useAuth()
  const [booking, setBooking] = useState(null)
  const [loading, setLoading] = useState(true)
  const [cancelling, setCancelling] = useState(false)

  const loadBooking = async ({ silent = false } = {}) => {
    if (!silent) setLoading(true)
    try {
      const response = await bookingsAPI.getById(id)
      setBooking(response.data.data?.booking || null)
    } catch (error) {
      console.error('Failed to load booking:', error)
      if (!silent) toast.error(error.response?.data?.message || 'Failed to load booking details')
      setBooking(null)
    } finally {
      setLoading(false)
    }
  }

  useEffect(() => {
    if (isAuthenticated && id) loadBooking()
  }, [isAuthenticated, id])

  useRealtime(() => {
    if (isAuthenticated && id) loadBooking({ silent: true })
  }, { entities: ['booking', 'payment'] })

  const handleCancel = async () => {
    const reason = window.prompt('Reason for cancelling (optional):')
    if (reason === null) return
    if (!window.confirm('Cancel this booking?')) return
    setCancelling(true)
    try {
      await bookingsAPI.cancel(id, reason || 'Cancelled by customer')
      toast.success('Booking cancelled')
      loadBooking({ silent: true })
    } catch (error) {
      toast.error(error.response?.data?.message || 'Failed to cancel booking')
    } finally {
      setCancelling(false)
    }
  }

  const formatDate = (dateStr) => {
    if (!dateStr) return ''
    return new Date(dateStr).toLocaleDateString('en-IN', {
      day: 'numeric',
      month: 'short',
      year: 'numeric',
    })
  }

  if (!isAuthenticated) {
    return (
      <div className="min-h-screen flex items-center justify-center p-4">
        <div className="text-center max-w-md">
          <h2 className="text-2xl font-bold text-gray-900 mb-2">Please Login</h2>
          <p className="text-gray-600 mb-6">You need to be logged in to view booking details</p>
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

  const payment = booking.payment
  const pricing = booking.pricing || {}
  const dateNights = Math.round((new Date(booking.checkOutDate) - new Date(booking.checkInDate)) / 86400000)
  const nights = Number.isFinite(dateNights) && dateNights > 0 ? dateNights : (booking.nights || 1)
  const payable = ['pending_payment'].includes(booking.status)
  const cancellable = ['pending_payment', 'pending_verification', 'confirmed'].includes(booking.status) &&
    new Date(booking.checkInDate) > new Date()

  return (
    <div className="min-h-screen bg-gray-50">
      <div className="container-custom py-8">
        <div className="max-w-3xl mx-auto">
          <Link to="/bookings" className="inline-flex items-center gap-2 text-primary hover:underline mb-6">
            ← Back to Bookings
          </Link>

          <div className="card overflow-hidden">
            <div className="p-6 border-b border-gray-100">
              <div className="flex items-center justify-between mb-4">
                <h1 className="text-2xl font-bold text-gray-900">Booking Details</h1>
                <span className={`px-3 py-1 rounded-full text-xs font-semibold ${STATUS_COLORS[booking.status] || 'bg-gray-100 text-gray-800'}`}>
                  {STATUS_LABELS[booking.status] || booking.status}
                </span>
              </div>
              <p className="text-sm text-gray-500">Booking ID: <span className="font-mono font-medium text-gray-700">{booking.bookingId}</span></p>
            </div>

            <div className="p-6 space-y-6">
              {booking.status === 'pending_payment' && (
                <div className="bg-yellow-50 border border-yellow-200 rounded-lg p-4 text-sm text-yellow-800">
                  Pay the advance before {booking.expiresAt ? new Date(booking.expiresAt).toLocaleTimeString('en-IN', { hour: '2-digit', minute: '2-digit' }) : '10 minutes pass'}. After that the booking expires and the rooms are released.
                </div>
              )}
              {booking.status === 'pending_verification' && (
                <div className="bg-blue-50 border border-blue-200 rounded-lg p-4 text-sm text-blue-800">
                  Your payment screenshot is with the admin. The booking is confirmed after the admin verifies the payment.
                </div>
              )}
              {booking.status === 'expired' && (
                <div className="bg-red-50 border border-red-200 rounded-lg p-4 text-sm text-red-800">
                  This booking expired because the advance payment was not completed in time.
                </div>
              )}

              <div className="grid grid-cols-1 md:grid-cols-3 gap-4 text-sm">
                <div className="p-4 bg-gray-50 rounded-lg">
                  <p className="text-gray-500 flex items-center gap-1"><Calendar className="w-4 h-4" /> Check-in</p>
                  <p className="font-semibold text-gray-900 mt-1">{formatDate(booking.checkInDate)}</p>
                </div>
                <div className="p-4 bg-gray-50 rounded-lg">
                  <p className="text-gray-500 flex items-center gap-1"><Calendar className="w-4 h-4" /> Check-out</p>
                  <p className="font-semibold text-gray-900 mt-1">{formatDate(booking.checkOutDate)}</p>
                </div>
                <div className="p-4 bg-gray-50 rounded-lg">
                  <p className="text-gray-500 flex items-center gap-1"><Clock className="w-4 h-4" /> Nights</p>
                  <p className="font-semibold text-gray-900 mt-1">{nights} night{nights > 1 ? 's' : ''}</p>
                </div>
              </div>

              <div className="border-t border-gray-100 pt-6">
                <h3 className="section-title mb-4">Lodge & Room</h3>
                <div className="flex gap-4">
                  <div className="w-24 h-24 bg-gray-100 rounded-lg overflow-hidden flex items-center justify-center flex-shrink-0">
                    {booking.lodge?.images?.[0]?.url ? (
                      <img src={booking.lodge.images[0].url} alt={booking.lodge?.name} className="w-full h-full object-cover" />
                    ) : (
                      <span className="text-3xl">🏨</span>
                    )}
                  </div>
                  <div className="flex-1">
                    <h4 className="font-semibold">{booking.lodge?.name || 'Lodge'}</h4>
                    <p className="text-gray-500 text-sm">{booking.roomCategory?.name || 'Room'}</p>
                    <p className="text-gray-500 text-sm mt-1 flex items-center gap-1">
                      <MapPin className="w-4 h-4" /> {booking.lodge?.address?.city}, {booking.lodge?.address?.state}
                    </p>
                    <p className="text-gray-500 text-sm mt-1 flex items-center gap-1">
                      <Users className="w-4 h-4" /> {booking.guests?.total || ((booking.guests?.adults || 0) + (booking.guests?.children || 0))} guest{(booking.guests?.total || 1) > 1 ? 's' : ''} • {booking.rooms} room{booking.rooms > 1 ? 's' : ''}
                    </p>
                  </div>
                </div>
                {booking.specialRequests && (
                  <p className="mt-4 text-sm text-gray-600 bg-gray-50 rounded-lg p-3">Special requests: {booking.specialRequests}</p>
                )}
              </div>

              <div className="border-t border-gray-100 pt-6">
                <h3 className="section-title mb-4">Payment Summary</h3>
                <div className="bg-gray-50 rounded-lg p-4 space-y-2 text-sm">
                  <div className="flex justify-between">
                    <span>Room Charges</span>
                    <span>₹{(pricing.totalRoomCharges || 0).toLocaleString('en-IN')}</span>
                  </div>
                  <div className="flex justify-between">
                    <span>Tax</span>
                    <span>₹{(pricing.taxAmount || 0).toLocaleString('en-IN')}</span>
                  </div>
                  {(pricing.serviceChargeAmount || 0) > 0 && (
                    <div className="flex justify-between">
                      <span>Service Charge</span>
                      <span>₹{pricing.serviceChargeAmount.toLocaleString('en-IN')}</span>
                    </div>
                  )}
                  <div className="flex justify-between">
                    <span>Advance ({pricing.advancePercentage || 0}%)</span>
                    <span className="font-semibold text-green-700">₹{(pricing.advanceAmount || 0).toLocaleString('en-IN')}</span>
                  </div>
                  <div className="flex justify-between">
                    <span>Balance (pay at lodge)</span>
                    <span>₹{(pricing.remainingAmount || 0).toLocaleString('en-IN')}</span>
                  </div>
                  <div className="border-t border-gray-200 pt-2 flex justify-between font-bold text-lg">
                    <span>Total</span>
                    <span>₹{(pricing.totalAmount || 0).toLocaleString('en-IN')}</span>
                  </div>
                  {payment && (
                    <div className="flex justify-between pt-2 text-gray-600">
                      <span>Payment status</span>
                      <span className="capitalize">{String(payment.status || '').replace(/_/g, ' ')}</span>
                    </div>
                  )}
                </div>
              </div>

              <div className="flex flex-wrap gap-4">
                {payable && (
                  <Link to={`/payment/${booking._id}`} className="btn-primary flex-1 text-center">
                    Pay Advance ₹{(pricing.advanceAmount || 0).toLocaleString('en-IN')}
                  </Link>
                )}
                {cancellable && (
                  <button onClick={handleCancel} disabled={cancelling} className="btn-outline flex-1 text-center text-red-600 border-red-200 hover:bg-red-50">
                    {cancelling ? 'Cancelling...' : 'Cancel Booking'}
                  </button>
                )}
                <Link to="/bookings" className="btn-outline flex-1 text-center">
                  Back to Bookings
                </Link>
              </div>
            </div>
          </div>
        </div>
      </div>
    </div>
  )
}
