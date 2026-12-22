import { useState, useEffect } from 'react';
import api from '../services/api';
import { useRealtime } from '../services/sync';
import toast from 'react-hot-toast';
import {
  Search,
  CreditCard,
  Eye,
  MoreHorizontal,
  Check,
  ChevronLeft,
  ChevronRight,
  X,
  AlertTriangle,
} from 'lucide-react';
import { format, parseISO } from 'date-fns';

const STATUS_OPTIONS = [
  { value: '', label: 'All Statuses' },
  { value: 'pending_payment', label: 'Pending Payment' },
  { value: 'pending_verification', label: 'Pending Verification' },
  { value: 'confirmed', label: 'Confirmed' },
  { value: 'checked_in', label: 'Checked In' },
  { value: 'completed', label: 'Completed' },
  { value: 'cancelled', label: 'Cancelled' },
  { value: 'expired', label: 'Expired' },
  { value: 'no_show', label: 'No Show' },
];

const STATUS_CONFIG = {
  pending_payment: { label: 'Pending Payment', color: 'badge-warning' },
  pending_verification: { label: 'Pending Verification', color: 'badge-info' },
  confirmed: { label: 'Confirmed', color: 'badge-success' },
  checked_in: { label: 'Checked In', color: 'badge-info' },
  completed: { label: 'Completed', color: 'badge-gray' },
  cancelled: { label: 'Cancelled', color: 'badge-danger' },
  expired: { label: 'Expired', color: 'badge-gray' },
  refunded: { label: 'Refunded', color: 'badge-gray' },
  no_show: { label: 'No Show', color: 'badge-danger' },
};

const PAYMENT_BADGE = {
  awaiting_payment: 'badge-warning',
  payment_submitted: 'badge-info',
  pending_verification: 'badge-info',
  verified: 'badge-success',
  rejected: 'badge-danger',
  refund_pending: 'badge-warning',
  refunded: 'badge-gray',
  expired: 'badge-gray',
};

export default function Bookings() {
  const [bookings, setBookings] = useState([]);
  const [lodges, setLodges] = useState([]);
  const [selectedLodgeId, setSelectedLodgeId] = useState('');
  const [loading, setLoading] = useState(true);
  const [searchQuery, setSearchQuery] = useState('');
  const [statusFilter, setStatusFilter] = useState('');
  const [dateFilter, setDateFilter] = useState('');
  const [page, setPage] = useState(1);
  const [totalPages, setTotalPages] = useState(1);
  const [totalBookings, setTotalBookings] = useState(0);
  const [viewingBooking, setViewingBooking] = useState(null);
  const [updatingStatus, setUpdatingStatus] = useState({});

  useEffect(() => {
    fetchLodges();
  }, []);

  useEffect(() => {
    if (selectedLodgeId) fetchBookings();
  }, [selectedLodgeId, statusFilter, page]);

  const fetchLodges = async () => {
    try {
      const response = await api.get('/lodges/owner');
      const lodgesData = response.data.data?.lodges || [];
      setLodges(lodgesData);
      if (lodgesData.length > 0) setSelectedLodgeId(lodgesData[0]._id);
      else setLoading(false);
    } catch (error) {
      console.error('Failed to fetch properties:', error);
      toast.error('Failed to load properties');
      setLoading(false);
    }
  };

  const fetchBookings = async ({ silent = false } = {}) => {
    if (!silent) setLoading(true);
    try {
      const params = { lodgeId: selectedLodgeId, page, limit: 20 };
      if (statusFilter) params.status = statusFilter;
      const response = await api.get('/bookings/owner', { params });
      setBookings(response.data.data?.bookings || []);
      setTotalPages(response.data.data?.pagination?.pages || 1);
      setTotalBookings(response.data.data?.pagination?.total || 0);
    } catch (error) {
      console.error('Failed to fetch bookings:', error);
      if (!silent) toast.error('Failed to load bookings');
    } finally {
      setLoading(false);
    }
  };

  useRealtime(() => {
    if (selectedLodgeId) fetchBookings({ silent: true });
  }, { entities: ['booking', 'payment', 'inventory', 'lodge', 'room_category'] });

  const handleAction = async (bookingId, type) => {
    if (type === 'check_in' && !window.confirm('Check in this guest?')) return;
    if (type === 'check_out' && !window.confirm('Check out this guest?')) return;
    setUpdatingStatus(prev => ({ ...prev, [bookingId]: true }));
    try {
      const endpoint = type === 'check_in'
        ? `/bookings/owner/${bookingId}/checkin`
        : `/bookings/owner/${bookingId}/checkout`;
      await api.post(endpoint);
      toast.success(type === 'check_in' ? 'Guest checked in' : 'Guest checked out');
      setViewingBooking(null);
      fetchBookings({ silent: true });
    } catch (error) {
      console.error('Failed to update booking:', error);
      toast.error(error.response?.data?.message || 'Failed to update booking');
    } finally {
      setUpdatingStatus(prev => ({ ...prev, [bookingId]: false }));
    }
  };

  const filteredBookings = bookings.filter((booking) => {
    if (searchQuery) {
      const q = searchQuery.toLowerCase();
      const match =
        booking.bookingId?.toLowerCase().includes(q) ||
        booking.customer?.fullName?.toLowerCase().includes(q) ||
        booking.customer?.phone?.includes(q);
      if (!match) return false;
    }
    if (dateFilter && booking.checkInDate?.slice(0, 10) !== dateFilter) return false;
    return true;
  });

  const statusOf = (s) => STATUS_CONFIG[s] || { label: s, color: 'badge-gray' };

  if (loading) {
    return (
      <div className="flex items-center justify-center h-64">
        <div className="animate-spin rounded-full h-12 w-12 border-4 border-primary-600 border-t-transparent" />
      </div>
    );
  }

  return (
    <div className="space-y-6">
      <div className="flex flex-col sm:flex-row sm:items-center sm:justify-between gap-4">
        <div>
          <h1 className="text-2xl font-bold text-gray-900">Online Bookings</h1>
          <p className="text-gray-600 mt-1">View and manage online bookings for your properties</p>
        </div>
        <select
          value={selectedLodgeId}
          onChange={(e) => { setSelectedLodgeId(e.target.value); setPage(1); }}
          className="input-field w-auto"
        >
          {lodges.map(lodge => (
            <option key={lodge._id} value={lodge._id}>{lodge.name}</option>
          ))}
        </select>
      </div>

      <div className="card">
        <div className="card-body">
          <div className="flex flex-col sm:flex-row gap-4">
            <div className="relative flex-1 max-w-md">
              <Search className="absolute left-3 top-1/2 -translate-y-1/2 w-5 h-5 text-gray-400" />
              <input
                type="text"
                placeholder="Search by booking #, guest name, phone..."
                value={searchQuery}
                onChange={(e) => setSearchQuery(e.target.value)}
                className="input-field pl-10"
              />
            </div>
            <select
              value={statusFilter}
              onChange={(e) => { setStatusFilter(e.target.value); setPage(1); }}
              className="input-field w-auto"
            >
              {STATUS_OPTIONS.map(opt => (
                <option key={opt.value} value={opt.value}>{opt.label}</option>
              ))}
            </select>
            <input
              type="date"
              value={dateFilter}
              onChange={(e) => setDateFilter(e.target.value)}
              className="input-field w-auto"
              placeholder="Filter by check-in date"
            />
          </div>
        </div>
      </div>

      <div className="card">
        <div className="card-body p-0">
          {filteredBookings.length === 0 ? (
            <div className="p-12 text-center">
              <CreditCard className="w-16 h-16 mx-auto text-gray-300 mb-4" />
              <h3 className="text-lg font-medium text-gray-900 mb-2">No bookings found</h3>
              <p className="text-gray-500">No online bookings match your current filters</p>
            </div>
          ) : (
            <>
              <div className="overflow-x-auto">
                <table className="w-full">
                  <thead>
                    <tr className="bg-gray-50 border-b border-gray-100">
                      <th className="px-6 py-3 text-left text-xs font-medium text-gray-500 uppercase tracking-wider">Booking #</th>
                      <th className="px-6 py-3 text-left text-xs font-medium text-gray-500 uppercase tracking-wider">Guest</th>
                      <th className="px-6 py-3 text-left text-xs font-medium text-gray-500 uppercase tracking-wider">Room</th>
                      <th className="px-6 py-3 text-left text-xs font-medium text-gray-500 uppercase tracking-wider">Dates</th>
                      <th className="px-6 py-3 text-left text-xs font-medium text-gray-500 uppercase tracking-wider">Rooms</th>
                      <th className="px-6 py-3 text-left text-xs font-medium text-gray-500 uppercase tracking-wider">Amount</th>
                      <th className="px-6 py-3 text-left text-xs font-medium text-gray-500 uppercase tracking-wider">Payment</th>
                      <th className="px-6 py-3 text-left text-xs font-medium text-gray-500 uppercase tracking-wider">Status</th>
                      <th className="px-6 py-3 text-right text-xs font-medium text-gray-500 uppercase tracking-wider">Actions</th>
                    </tr>
                  </thead>
                  <tbody className="divide-y divide-gray-100">
                    {filteredBookings.map((booking) => {
                      const statusConfig = statusOf(booking.status);
                      const isUpdating = updatingStatus[booking._id];
                      const paymentStatus = booking.payment?.status || 'awaiting_payment';
                      return (
                        <tr key={booking._id} className="hover:bg-gray-50">
                          <td className="px-6 py-4">
                            <p className="font-medium text-gray-900">{booking.bookingId || 'N/A'}</p>
                            <p className="text-xs text-gray-500">
                              {booking.createdAt ? format(parseISO(booking.createdAt), 'dd MMM, hh:mm a') : ''}
                            </p>
                          </td>
                          <td className="px-6 py-4">
                            <p className="font-medium text-gray-900">{booking.customer?.fullName || 'Unknown'}</p>
                            <p className="text-sm text-gray-500">{booking.customer?.phone || 'N/A'}</p>
                            {booking.customer?.email && <p className="text-xs text-gray-400">{booking.customer.email}</p>}
                          </td>
                          <td className="px-6 py-4">
                            <p className="text-sm text-gray-700">{booking.roomCategory?.name || 'N/A'}</p>
                            <p className="text-xs text-gray-500">{booking.lodge?.name || 'N/A'}</p>
                          </td>
                          <td className="px-6 py-4 text-sm text-gray-700">
                            {format(parseISO(booking.checkInDate), 'dd MMM yyyy')} - {format(parseISO(booking.checkOutDate), 'dd MMM yyyy')}
                          </td>
                          <td className="px-6 py-4 text-sm text-gray-700">
                            {booking.rooms} room{booking.rooms > 1 ? 's' : ''} • {booking.guests?.total || ((booking.guests?.adults || 0) + (booking.guests?.children || 0))} guest{((booking.guests?.total) || 1) > 1 ? 's' : ''}
                          </td>
                          <td className="px-6 py-4 text-sm font-medium text-gray-900">
                            ₹{(booking.pricing?.totalAmount || 0).toLocaleString('en-IN')}
                            {(booking.pricing?.advanceAmount || 0) > 0 && (
                              <p className="text-xs text-gray-500 font-normal">Advance: ₹{(booking.pricing.advanceAmount || 0).toLocaleString('en-IN')}</p>
                            )}
                          </td>
                          <td className="px-6 py-4">
                            <span className={`badge ${PAYMENT_BADGE[paymentStatus] || 'badge-gray'}`}>
                              {paymentStatus.replace(/_/g, ' ')}
                            </span>
                          </td>
                          <td className="px-6 py-4">
                            <span className={statusConfig.color}>{statusConfig.label}</span>
                          </td>
                          <td className="px-6 py-4 text-right">
                            <div className="flex items-center justify-end gap-2">
                              <button
                                onClick={() => setViewingBooking(booking)}
                                className="p-2 text-gray-500 hover:text-primary-600 hover:bg-primary-50 rounded-lg transition-colors"
                                aria-label="View booking details"
                              >
                                <Eye className="w-4 h-4" />
                              </button>
                              {booking.status === 'confirmed' && (
                                <button
                                  onClick={() => handleAction(booking._id, 'check_in')}
                                  disabled={isUpdating}
                                  className="btn-primary text-sm px-3 py-1.5"
                                >
                                  <AlertTriangle className="w-4 h-4" /> Check In
                                </button>
                              )}
                              {booking.status === 'checked_in' && (
                                <button
                                  onClick={() => handleAction(booking._id, 'check_out')}
                                  disabled={isUpdating}
                                  className="btn-primary text-sm px-3 py-1.5"
                                >
                                  <Check className="w-4 h-4" /> Check Out
                                </button>
                              )}
                            </div>
                          </td>
                        </tr>
                      );
                    })}
                  </tbody>
                </table>
              </div>

              {totalPages > 1 && (
                <div className="px-6 py-4 border-t border-gray-100 flex items-center justify-between">
                  <p className="text-sm text-gray-600">
                    Showing {(page - 1) * 20 + 1} to {Math.min(page * 20, totalBookings)} of {totalBookings} bookings
                  </p>
                  <div className="flex items-center gap-2">
                    <button
                      onClick={() => setPage(p => Math.max(1, p - 1))}
                      disabled={page === 1}
                      className="p-2 rounded-lg border border-gray-200 disabled:opacity-50 disabled:cursor-not-allowed hover:bg-gray-50"
                    >
                      <ChevronLeft className="w-5 h-5" />
                    </button>
                    <span className="px-3 text-sm text-gray-700">Page {page} of {totalPages}</span>
                    <button
                      onClick={() => setPage(p => Math.min(totalPages, p + 1))}
                      disabled={page === totalPages}
                      className="p-2 rounded-lg border border-gray-200 disabled:opacity-50 disabled:cursor-not-allowed hover:bg-gray-50"
                    >
                      <ChevronRight className="w-5 h-5" />
                    </button>
                  </div>
                </div>
              )}
            </>
          )}
        </div>
      </div>

      {viewingBooking && (
        <div className="fixed inset-0 z-50 overflow-y-auto" role="dialog" aria-modal="true" aria-labelledby="view-modal-title">
          <div className="flex min-h-full items-center justify-center p-4">
            <div className="fixed inset-0 bg-black/50" onClick={() => setViewingBooking(null)} aria-hidden="true" />
            <div className="relative bg-white rounded-xl shadow-xl max-w-3xl w-full max-h-[90vh] overflow-y-auto">
              <div className="sticky top-0 bg-white border-b border-gray-200 p-4 flex items-center justify-between">
                <h2 id="view-modal-title" className="text-xl font-semibold text-gray-900">
                  Booking Details: {viewingBooking.bookingId || 'N/A'}
                </h2>
                <button onClick={() => setViewingBooking(null)} className="p-2 text-gray-500 hover:text-gray-700 rounded-lg hover:bg-gray-100">
                  <X className="w-5 h-5" />
                </button>
              </div>

              <div className="p-6 space-y-6">
                <div className="flex items-center gap-4 p-4 bg-gray-50 rounded-lg">
                  <span className={`${statusOf(viewingBooking.status).color} text-lg`}>
                    {statusOf(viewingBooking.status).label}
                  </span>
                  <span className={`badge ${PAYMENT_BADGE[viewingBooking.payment?.status] || 'badge-gray'}`}>
                    Payment: {(viewingBooking.payment?.status || 'awaiting_payment').replace(/_/g, ' ')}
                  </span>
                </div>

                <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
                  <div>
                    <h4 className="font-medium text-gray-900 mb-2">Guest Information</h4>
                    <dl className="space-y-2 text-sm">
                      <div className="flex justify-between">
                        <dt className="text-gray-500">Name</dt>
                        <dd className="font-medium">{viewingBooking.customer?.fullName || 'N/A'}</dd>
                      </div>
                      <div className="flex justify-between">
                        <dt className="text-gray-500">Phone</dt>
                        <dd>{viewingBooking.customer?.phone || viewingBooking.contactPhone || 'N/A'}</dd>
                      </div>
                      <div className="flex justify-between">
                        <dt className="text-gray-500">Email</dt>
                        <dd>{viewingBooking.customer?.email || viewingBooking.contactEmail || 'N/A'}</dd>
                      </div>
                    </dl>
                  </div>
                  <div>
                    <h4 className="font-medium text-gray-900 mb-2">Stay Details</h4>
                    <dl className="space-y-2 text-sm">
                      <div className="flex justify-between">
                        <dt className="text-gray-500">Check-in</dt>
                        <dd className="font-medium">{format(parseISO(viewingBooking.checkInDate), 'dd MMM yyyy')}</dd>
                      </div>
                      <div className="flex justify-between">
                        <dt className="text-gray-500">Check-out</dt>
                        <dd>{format(parseISO(viewingBooking.checkOutDate), 'dd MMM yyyy')}</dd>
                      </div>
                      <div className="flex justify-between">
                        <dt className="text-gray-500">Nights</dt>
                        <dd>{viewingBooking.nights || 1}</dd>
                      </div>
                      <div className="flex justify-between">
                        <dt className="text-gray-500">Rooms</dt>
                        <dd>{viewingBooking.rooms}</dd>
                      </div>
                      <div className="flex justify-between">
                        <dt className="text-gray-500">Guests</dt>
                        <dd>{viewingBooking.guests?.total || ((viewingBooking.guests?.adults || 0) + (viewingBooking.guests?.children || 0))}</dd>
                      </div>
                    </dl>
                  </div>
                </div>

                <div>
                  <h4 className="font-medium text-gray-900 mb-2">Room & Property</h4>
                  <dl className="space-y-2 text-sm">
                    <div className="flex justify-between">
                      <dt className="text-gray-500">Room Category</dt>
                      <dd className="font-medium">{viewingBooking.roomCategory?.name || 'N/A'}</dd>
                    </div>
                    <div className="flex justify-between">
                      <dt className="text-gray-500">Property</dt>
                      <dd>{viewingBooking.lodge?.name || 'N/A'}</dd>
                    </div>
                  </dl>
                </div>

                <div className="border-t border-gray-100 pt-4">
                  <h4 className="font-medium text-gray-900 mb-2">Payment Details</h4>
                  <dl className="space-y-2 text-sm">
                    <div className="flex justify-between">
                      <dt className="text-gray-500">Total Amount</dt>
                      <dd className="font-medium text-lg">₹{(viewingBooking.pricing?.totalAmount || 0).toLocaleString('en-IN')}</dd>
                    </div>
                    <div className="flex justify-between">
                      <dt className="text-gray-500">Advance Amount</dt>
                      <dd>₹{(viewingBooking.pricing?.advanceAmount || 0).toLocaleString('en-IN')}</dd>
                    </div>
                    <div className="flex justify-between">
                      <dt className="text-gray-500">Balance Due</dt>
                      <dd className="font-medium text-red-600">₹{(viewingBooking.pricing?.remainingAmount || 0).toLocaleString('en-IN')}</dd>
                    </div>
                    {viewingBooking.payment?.upi?.transactionRef && (
                      <div className="flex justify-between">
                        <dt className="text-gray-500">Transaction Ref</dt>
                        <dd className="font-mono">{viewingBooking.payment.upi.transactionRef}</dd>
                      </div>
                    )}
                  </dl>
                </div>

                {viewingBooking.specialRequests && (
                  <div>
                    <h4 className="font-medium text-gray-900 mb-2">Special Requests</h4>
                    <p className="text-gray-700 bg-gray-50 p-4 rounded-lg">{viewingBooking.specialRequests}</p>
                  </div>
                )}

                <div className="flex justify-end gap-3">
                  {viewingBooking.status === 'confirmed' && (
                    <button onClick={() => handleAction(viewingBooking._id, 'check_in')} className="btn-primary">
                      Check In
                    </button>
                  )}
                  {viewingBooking.status === 'checked_in' && (
                    <button onClick={() => handleAction(viewingBooking._id, 'check_out')} className="btn-primary">
                      Check Out
                    </button>
                  )}
                  <button onClick={() => setViewingBooking(null)} className="btn-secondary">Close</button>
                </div>
              </div>
            </div>
          </div>
        </div>
      )}
    </div>
  );
}
