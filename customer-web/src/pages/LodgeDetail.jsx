import { useState, useEffect } from 'react'
import { useParams, Link, useSearchParams, useNavigate } from 'react-router-dom'
import {
  MapPin, Star, Shield, Truck, Wifi, Utensils, Bed, Waves,
  ChevronLeft, ChevronRight, MapPin as MapPinIcon, Users, Check, X, Home as HomeIcon, Loader2
} from 'lucide-react'
import { lodgesAPI, bookingsAPI } from '../services/api'
import { useRealtime } from '../services/sync'
import { useAuth } from '../context/AuthContext'
import toast from 'react-hot-toast'

const FACILITY_LABELS = {
  parking: 'Parking',
  wifi: 'Free WiFi',
  ac: 'Air Conditioning',
  nonAc: 'Non-AC Rooms',
  restaurant: 'Restaurant',
  roomService: 'Room Service',
  laundry: 'Laundry',
  pickupDrop: 'Pickup / Drop',
  hotWater: 'Hot Water',
  powerBackup: 'Power Backup',
  security: 'Security',
  cctv: 'CCTV',
  lift: 'Lift',
}

export default function LodgeDetail() {
  const { id } = useParams()
  const navigate = useNavigate()
  const { isAuthenticated } = useAuth()
  const [searchParams, setSearchParams] = useSearchParams()
  const [lodge, setLodge] = useState(null)
  const [loading, setLoading] = useState(true)
  const [roomsLoading, setRoomsLoading] = useState(false)
  const [availableRooms, setAvailableRooms] = useState(null)
  const [activeImage, setActiveImage] = useState(0)
  const [selectedRoom, setSelectedRoom] = useState(null)
  const [checkIn, setCheckIn] = useState(searchParams.get('checkIn') || '')
  const [checkOut, setCheckOut] = useState(searchParams.get('checkOut') || '')
  const [guests, setGuests] = useState(1)
  const [bookingForm, setBookingForm] = useState({ children: 0, rooms: 1, specialRequests: '' })
  const [submitting, setSubmitting] = useState(false)

  const loadLodgeDetail = async ({ silent = false } = {}) => {
    if (!silent) setLoading(true)
    try {
      const response = await lodgesAPI.getById(id)
      setLodge(response.data.data?.lodge || null)
    } catch (error) {
      console.error('Failed to load lodge:', error)
      if (!silent) toast.error(error.response?.data?.message || 'Failed to load lodge details')
    } finally {
      setLoading(false)
    }
  }

  useEffect(() => {
    loadLodgeDetail()
  }, [id])

  const loadAvailability = async () => {
    if (!checkIn || !checkOut) {
      setAvailableRooms(null)
      return
    }
    setRoomsLoading(true)
    try {
      const response = await lodgesAPI.checkAvailability(id, {
        checkInDate: checkIn,
        checkOutDate: checkOut,
        adults: guests,
      })
      setAvailableRooms(response.data.data?.categories || [])
    } catch (error) {
      console.error('Failed to load availability:', error)
      setAvailableRooms(null)
    } finally {
      setRoomsLoading(false)
    }
  }

  useEffect(() => {
    if (checkIn && checkOut) loadAvailability()
    else setAvailableRooms(null)
  }, [id, checkIn, checkOut, guests])

  useRealtime(() => {
    loadLodgeDetail({ silent: true })
    if (checkIn && checkOut) loadAvailability()
  }, {
    entities: ['lodge', 'room_category', 'inventory', 'review', 'settings'],
  })

  const handleDateChange = (newCheckIn, newCheckOut) => {
    if (newCheckIn && newCheckOut && newCheckOut <= newCheckIn) {
      toast.error('Check-out date must be after check-in date')
      return
    }
    setCheckIn(newCheckIn)
    setCheckOut(newCheckOut)
    if (newCheckIn && newCheckOut) setSearchParams({ checkIn: newCheckIn, checkOut: newCheckOut })
  }

  const handleBookRoom = (room) => {
    if (!checkIn || !checkOut) {
      toast.error('Please select check-in and check-out dates first')
      return
    }
    if (!isAuthenticated) {
      toast.error('Please login to book')
      navigate('/login')
      return
    }
    setBookingForm({ children: 0, rooms: 1, specialRequests: '' })
    setSelectedRoom(room)
  }

  const handleConfirmBooking = async (e) => {
    e.preventDefault()
    if (!selectedRoom) return
    setSubmitting(true)
    try {
      const response = await bookingsAPI.create({
        lodgeId: id,
        roomCategoryId: selectedRoom._id,
        checkInDate: checkIn,
        checkOutDate: checkOut,
        guests: { adults: Number(guests) || 1, children: Number(bookingForm.children) || 0 },
        rooms: Number(bookingForm.rooms) || 1,
        specialRequests: bookingForm.specialRequests || undefined,
      })
      const booking = response.data.data?.booking
      const bookingId = booking?.id || booking?._id
      toast.success('Booking created. Please pay the advance within 10 minutes.')
      setSelectedRoom(null)
      navigate(`/payment/${bookingId}`)
    } catch (error) {
      console.error('Booking failed:', error)
      toast.error(error.response?.data?.message || 'Booking failed')
    } finally {
      setSubmitting(false)
    }
  }

  if (loading) {
    return (
      <div className="min-h-screen flex items-center justify-center">
        <div className="animate-spin rounded-full h-12 w-12 border-4 border-primary border-t-transparent"></div>
      </div>
    )
  }

  if (!lodge) {
    return (
      <div className="min-h-screen flex items-center justify-center">
        <div className="text-center">
          <h2 className="text-xl font-semibold text-gray-700 mb-2">Lodge not found</h2>
          <Link to="/search" className="btn-primary inline-block mt-4">Back to Search</Link>
        </div>
      </div>
    )
  }

  const images = lodge.images?.length ? lodge.images.map(img => img.url) : ['https://images.unsplash.com/photo-1566073771259-6a8506099945?w=800']
  const rooms = availableRooms !== null ? availableRooms : (lodge.roomCategories || [])
  const enabledFacilities = Object.entries(lodge.facilities || {})
    .filter(([_, v]) => v === true)
    .map(([key]) => FACILITY_LABELS[key] || key)
  const ratingAverage = lodge.rating?.average ?? lodge.averageRating ?? 0
  const ratingCount = lodge.rating?.count ?? lodge.reviewCount ?? 0
  const distance = lodge.address?.distanceFromTemple ?? lodge.distanceFromTemple

  return (
    <div className="min-h-screen bg-gray-50">
      <div className="relative h-[400px] md:h-[500px]">
        <div className="relative h-full">
          <img src={images[activeImage]} alt={lodge.name} className="w-full h-full object-cover" />
          {images.length > 1 && (
            <div className="absolute inset-y-0 left-0 right-0 flex items-center justify-between px-4 pointer-events-none">
              <button
                onClick={() => setActiveImage((activeImage - 1 + images.length) % images.length)}
                className="bg-white/90 backdrop-blur-sm p-2 rounded-full shadow-lg hover:bg-white transition-colors pointer-events-auto"
                aria-label="Previous image"
              >
                <ChevronLeft className="w-6 h-6 text-primary" />
              </button>
              <button
                onClick={() => setActiveImage((activeImage + 1) % images.length)}
                className="bg-white/90 backdrop-blur-sm p-2 rounded-full shadow-lg hover:bg-white transition-colors pointer-events-auto"
                aria-label="Next image"
              >
                <ChevronRight className="w-6 h-6 text-primary" />
              </button>
            </div>
          )}
          <div className="absolute bottom-4 left-1/2 -translate-x-1/2 flex gap-2">
            {images.map((_, index) => (
              <button
                key={index}
                onClick={() => setActiveImage(index)}
                className={`w-2 h-2 rounded-full transition-colors ${activeImage === index ? 'bg-white' : 'bg-white/50 hover:bg-white/75'}`}
                aria-label={`View image ${index + 1}`}
              />
            ))}
          </div>
        </div>
        <div className="absolute top-4 left-4 right-4 flex justify-between">
          <Link to="/search" className="bg-white/90 backdrop-blur-sm p-2 rounded-full shadow-lg hover:bg-white transition-colors">
            <MapPin className="w-5 h-5 text-primary" />
          </Link>
          <Link to="/search" className="bg-white/90 backdrop-blur-sm p-2 rounded-full shadow-lg hover:bg-white transition-colors">
            <X className="w-5 h-5 text-gray-600" />
          </Link>
        </div>
      </div>

      <div className="container-custom -mt-6 pb-16 relative z-10">
        <div className="bg-white rounded-2xl shadow-xl p-6 md:p-8">
          <div className="flex flex-col md:flex-row md:items-start md:justify-between gap-4 mb-6">
            <div>
              <div className="flex items-center gap-2 text-sm text-gray-500 mb-2">
                <MapPinIcon className="w-4 h-4" aria-hidden="true" />
                <span>{lodge.address?.city}, {lodge.address?.state} - {lodge.address?.pincode}</span>
                {distance ? (
                  <> | <span className="text-primary font-medium">{distance} km from Temple</span> </>
                ) : null}
              </div>
              <h1 className="text-3xl md:text-4xl font-bold text-gray-900">{lodge.name}</h1>
              <p className="text-gray-600 mt-2">{lodge.shortDescription || lodge.description}</p>
            </div>
            <div className="flex items-center gap-4">
              <div className="text-center bg-primary/10 rounded-xl px-4 py-3">
                <Star className="w-6 h-6 fill-yellow-400 text-yellow-400 mx-auto" aria-hidden="true" />
                <div className="text-2xl font-bold text-primary">{Number(ratingAverage).toFixed(1)}</div>
                <div className="text-sm text-gray-500">({ratingCount} reviews)</div>
              </div>
            </div>
          </div>

          {enabledFacilities.length > 0 && (
            <div className="mb-8">
              <h3 className="section-title mb-4">Amenities</h3>
              <div className="grid grid-cols-2 md:grid-cols-4 gap-3">
                {enabledFacilities.map((label) => (
                  <div key={label} className="flex items-center gap-2 p-3 bg-gray-50 rounded-lg">
                    <Check className="w-4 h-4 text-green-600" />
                    <span className="text-sm text-gray-700">{label}</span>
                  </div>
                ))}
              </div>
            </div>
          )}

          <div className="mb-8">
            <div className="flex flex-col md:flex-row md:items-center justify-between gap-4 mb-4">
              <h3 className="section-title">Available Rooms</h3>
              <div className="flex flex-wrap items-center gap-2">
                <label htmlFor="detail-checkIn" className="text-sm text-gray-600">Check-in</label>
                <input
                  id="detail-checkIn"
                  type="date"
                  value={checkIn}
                  min={new Date().toISOString().split('T')[0]}
                  onChange={(e) => handleDateChange(e.target.value, checkOut)}
                  className="input-field w-40 py-2"
                />
                <label htmlFor="detail-checkOut" className="text-sm text-gray-600">Check-out</label>
                <input
                  id="detail-checkOut"
                  type="date"
                  value={checkOut}
                  min={checkIn || new Date().toISOString().split('T')[0]}
                  onChange={(e) => handleDateChange(checkIn, e.target.value)}
                  className="input-field w-40 py-2"
                />
                <select value={guests} onChange={(e) => setGuests(parseInt(e.target.value))} className="input-field w-32 py-2">
                  {[1, 2, 3, 4, 5, 6, 7, 8].map(g => <option key={g} value={g}>{g} Guest{g > 1 ? 's' : ''}</option>)}
                </select>
              </div>
            </div>

            {roomsLoading ? (
              <div className="flex items-center justify-center py-10">
                <Loader2 className="w-8 h-8 animate-spin text-primary" />
              </div>
            ) : rooms.length === 0 ? (
              <div className="text-center py-10 bg-gray-50 rounded-xl">
                <p className="text-gray-600 font-medium">No rooms available for these dates</p>
                <p className="text-gray-500 text-sm mt-1">Try other dates or fewer guests.</p>
              </div>
            ) : (
              rooms.map(room => (
                <div key={room._id} className="card p-5 mb-4 group">
                  <div className="flex flex-col md:flex-row md:items-center md:justify-between gap-4">
                    <div className="flex-1">
                      <h4 className="font-semibold text-lg text-gray-900 mb-1">{room.name}</h4>
                      <p className="text-gray-600 text-sm mb-2">{room.description}</p>
                      <div className="flex flex-wrap gap-3 text-sm text-gray-500">
                        <span className="flex items-center gap-1"><Bed className="w-4 h-4" /> {room.capacity?.maxOccupancy || 2} Guests</span>
                        <span className="flex items-center gap-1"><Users className="w-4 h-4" /> {room.minAvailable !== undefined ? `${room.minAvailable} available` : `${room.totalRooms} rooms`}</span>
                        <span className="flex items-center gap-1"><HomeIcon className="w-4 h-4" /> {room.type} • {room.acType === 'non_ac' ? 'Non-AC' : room.acType?.toUpperCase()}</span>
                      </div>
                    </div>
                    <div className="flex items-center gap-4 md:w-64 md:flex-shrink-0">
                      <div className="text-right">
                        <div className="text-2xl font-bold text-primary">₹{room.pricing?.basePrice || 0}</div>
                        <div className="text-gray-500 text-sm">/ night</div>
                      </div>
                      <button
                        onClick={() => handleBookRoom(room)}
                        disabled={!checkIn || !checkOut}
                        className={`btn-primary w-full md:w-auto ${!checkIn || !checkOut ? 'opacity-50 cursor-not-allowed' : ''}`}
                      >
                        Book Now
                      </button>
                    </div>
                  </div>
                </div>
              ))
            )}
          </div>

          <div className="grid grid-cols-1 md:grid-cols-2 gap-6">
            <div className="card p-6">
              <h3 className="section-title mb-4">Policies</h3>
              <dl className="space-y-3">
                <div className="flex justify-between">
                  <dt className="text-gray-600">Check-in</dt>
                  <dd className="font-medium">{lodge.policies?.checkInTime || '12:00'}</dd>
                </div>
                <div className="flex justify-between">
                  <dt className="text-gray-600">Check-out</dt>
                  <dd className="font-medium">{lodge.policies?.checkOutTime || '11:00'}</dd>
                </div>
                <div className="flex justify-between">
                  <dt className="text-gray-600">Cancellation</dt>
                  <dd className="font-medium capitalize">{lodge.policies?.cancellationPolicy || 'moderate'}</dd>
                </div>
                <div className="flex justify-between">
                  <dt className="text-gray-600">Advance Payment</dt>
                  <dd className="font-medium">{lodge.policies?.advancePaymentPercentage || 20}%</dd>
                </div>
              </dl>
            </div>
            <div className="card p-6">
              <h3 className="section-title mb-4">House Rules</h3>
              <ul className="space-y-2 text-gray-600">
                <li className="flex items-center gap-2"><Check className="w-5 h-5 text-green-500" /> Carry a valid government ID at check-in</li>
                <li className="flex items-center gap-2"><Check className="w-5 h-5 text-green-500" /> Pets allowed: {lodge.policies?.allowPets ? 'Yes' : 'No'}</li>
                <li className="flex items-center gap-2"><Check className="w-5 h-5 text-green-500" /> Smoking allowed: {lodge.policies?.allowSmoking ? 'Yes' : 'No'}</li>
                <li className="flex items-center gap-2"><Check className="w-5 h-5 text-green-500" /> Complete payment of the advance within 10 minutes of booking</li>
              </ul>
            </div>
          </div>

          {lodge.reviews && lodge.reviews.length > 0 && (
            <div className="card p-6 mt-6">
              <h3 className="section-title mb-4">Recent Reviews</h3>
              <div className="space-y-4">
                {lodge.reviews.slice(0, 3).map((review, index) => (
                  <div key={index} className="border-b border-gray-100 pb-4 last:border-0">
                    <div className="flex items-center gap-3 mb-2">
                      <div className="w-10 h-10 rounded-full bg-primary/10 flex items-center justify-center">
                        <span className="font-semibold text-primary">{(review.customer?.fullName || 'G').charAt(0)}</span>
                      </div>
                      <div>
                        <p className="font-semibold">{review.customer?.fullName || 'Guest'}</p>
                        <div className="flex items-center gap-1 text-sm text-yellow-500">
                          {[...Array(5)].map((_, i) => (
                            <Star key={i} className={`w-4 h-4 ${i < (review.rating || 0) ? 'fill-yellow-400 text-yellow-400' : 'text-gray-300'}`} />
                          ))}
                        </div>
                      </div>
                    </div>
                    <p className="text-gray-600 mt-2">{review.comment}</p>
                  </div>
                ))}
              </div>
            </div>
          )}
        </div>
      </div>

      {selectedRoom && (
        <div className="fixed inset-0 z-50 overflow-y-auto" role="dialog" aria-modal="true" aria-labelledby="book-modal-title">
          <div className="flex min-h-full items-center justify-center p-4">
            <div className="fixed inset-0 bg-black/50" onClick={() => setSelectedRoom(null)} aria-hidden="true" />
            <div className="relative bg-white rounded-xl shadow-xl max-w-lg w-full">
              <div className="border-b border-gray-200 p-4 flex items-center justify-between">
                <h2 id="book-modal-title" className="text-xl font-semibold text-gray-900">Book {selectedRoom.name}</h2>
                <button onClick={() => setSelectedRoom(null)} className="p-2 text-gray-500 hover:text-gray-700 rounded-lg hover:bg-gray-100">
                  <X className="w-5 h-5" />
                </button>
              </div>
              <form onSubmit={handleConfirmBooking} className="p-6 space-y-4" noValidate>
                <div className="bg-gray-50 rounded-lg p-4 text-sm space-y-1">
                  <div className="flex justify-between"><span className="text-gray-500">Lodge</span><span className="font-medium">{lodge.name}</span></div>
                  <div className="flex justify-between"><span className="text-gray-500">Room</span><span className="font-medium">{selectedRoom.name}</span></div>
                  <div className="flex justify-between"><span className="text-gray-500">Check-in</span><span className="font-medium">{checkIn}</span></div>
                  <div className="flex justify-between"><span className="text-gray-500">Check-out</span><span className="font-medium">{checkOut}</span></div>
                  <div className="flex justify-between"><span className="text-gray-500">Price / night</span><span className="font-medium">₹{selectedRoom.pricing?.basePrice || 0}</span></div>
                </div>
                <div className="grid grid-cols-2 gap-4">
                  <div>
                    <label htmlFor="book-adults" className="block text-sm font-medium text-gray-700 mb-1">Adults</label>
                    <input id="book-adults" type="number" value={guests} readOnly className="input-field bg-gray-50" />
                  </div>
                  <div>
                    <label htmlFor="book-children" className="block text-sm font-medium text-gray-700 mb-1">Children</label>
                    <input
                      id="book-children"
                      type="number"
                      min="0"
                      max="5"
                      value={bookingForm.children}
                      onChange={(e) => setBookingForm(prev => ({ ...prev, children: parseInt(e.target.value) || 0 }))}
                      className="input-field"
                    />
                  </div>
                  <div>
                    <label htmlFor="book-rooms" className="block text-sm font-medium text-gray-700 mb-1">Rooms</label>
                    <input
                      id="book-rooms"
                      type="number"
                      min="1"
                      max={selectedRoom.minAvailable || selectedRoom.totalRooms || 1}
                      value={bookingForm.rooms}
                      onChange={(e) => setBookingForm(prev => ({ ...prev, rooms: parseInt(e.target.value) || 1 }))}
                      className="input-field"
                    />
                  </div>
                </div>
                <div>
                  <label htmlFor="book-requests" className="block text-sm font-medium text-gray-700 mb-1">Special requests (optional)</label>
                  <textarea
                    id="book-requests"
                    rows={2}
                    maxLength={1000}
                    value={bookingForm.specialRequests}
                    onChange={(e) => setBookingForm(prev => ({ ...prev, specialRequests: e.target.value }))}
                    className="input-field"
                    placeholder="Any special requests..."
                  />
                </div>
                <p className="text-xs text-gray-500">
                  The rooms are held for 10 minutes. Pay the advance to confirm your booking, or the booking expires and the rooms are released.
                </p>
                <div className="flex justify-end gap-3">
                  <button type="button" onClick={() => setSelectedRoom(null)} className="btn-secondary">Cancel</button>
                  <button type="submit" disabled={submitting} className="btn-primary">
                    {submitting ? <><Loader2 className="w-4 h-4 animate-spin" /> Booking...</> : 'Continue to Payment'}
                  </button>
                </div>
              </form>
            </div>
          </div>
        </div>
      )}
    </div>
  )
}
