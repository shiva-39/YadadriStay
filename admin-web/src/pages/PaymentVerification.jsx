import { useState, useEffect } from 'react';
import api from '../services/api';
import { useRealtime } from '../services/sync';
import toast from 'react-hot-toast';
import {
  Search,
  CreditCard,
  User,
  Calendar,
  CheckCircle,
  XCircle,
  Eye,
  Image,
  Download,
  MoreHorizontal,
  X,
} from 'lucide-react';
import { format } from 'date-fns';

export default function PaymentVerification() {
  const [payments, setPayments] = useState([]);
  const [loading, setLoading] = useState(true);
  const [searchQuery, setSearchQuery] = useState('');
  const [viewingPayment, setViewingPayment] = useState(null);
  const [updatingStatus, setUpdatingStatus] = useState({});

  const fetchPayments = async ({ silent = false } = {}) => {
    if (!silent) setLoading(true);
    try {
      const response = await api.get('/admin/payments/pending', { params: { limit: 100 } });
      setPayments(response.data.data?.payments || []);
    } catch (error) {
      console.error('Failed to fetch payments:', error);
      if (!silent) toast.error('Failed to load payments');
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    fetchPayments();
  }, []);

  useRealtime(() => fetchPayments({ silent: true }), { entities: ['payment', 'booking'] });

  const handleAction = async (paymentId, action, notes = '', rejectionReason = '') => {
    setUpdatingStatus(prev => ({ ...prev, [paymentId]: true }));
    try {
      await api.put(`/admin/payments/${paymentId}/verify`, {
        action,
        notes,
        rejectionReason: action === 'reject' ? rejectionReason : undefined,
      });
      toast.success(action === 'approve' ? 'Payment verified successfully!' : 'Payment rejected');
      setViewingPayment(null);
      fetchPayments();
    } catch (error) {
      console.error('Failed to update payment:', error);
      toast.error(error.response?.data?.message || 'Failed to update payment');
    } finally {
      setUpdatingStatus(prev => ({ ...prev, [paymentId]: false }));
    }
  };

  const handleVerify = (payment) => {
    const notes = window.prompt('Verification notes (optional):');
    if (notes === null) return;
    handleAction(payment._id, 'approve', notes);
  };

  const handleReject = (payment) => {
    const reason = window.prompt('Rejection reason (required):');
    if (reason === null) return;
    if (!reason.trim()) {
      toast.error('Rejection reason is required');
      return;
    }
    handleAction(payment._id, 'reject', '', reason.trim());
  };

  const formatAmount = (amount) => {
    return new Intl.NumberFormat('en-IN', {
      style: 'currency',
      currency: 'INR',
      minimumFractionDigits: 0,
      maximumFractionDigits: 0,
    }).format(amount || 0);
  };

  const filteredPayments = payments.filter((payment) => {
    if (!searchQuery) return true;
    const q = searchQuery.toLowerCase();
    return (
      payment.customer?.fullName?.toLowerCase().includes(q) ||
      payment.customer?.phone?.includes(q) ||
      payment.booking?.bookingId?.toLowerCase().includes(q) ||
      payment.lodge?.name?.toLowerCase().includes(q) ||
      payment.upi?.transactionRef?.toLowerCase().includes(q)
    );
  });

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
          <h1 className="text-2xl font-bold text-gray-900">Payment Verification</h1>
          <p className="text-gray-600 mt-1">Verify UPI payment screenshots submitted by customers</p>
        </div>
      </div>

      <div className="card">
        <div className="card-body">
          <div className="relative flex-1 max-w-md">
            <Search className="absolute left-3 top-1/2 -translate-y-1/2 w-5 h-5 text-gray-400" />
            <input
              type="text"
              placeholder="Search by customer, booking ID, lodge..."
              value={searchQuery}
              onChange={(e) => setSearchQuery(e.target.value)}
              className="input-field pl-10"
            />
          </div>
        </div>
      </div>

      <div className="card">
        <div className="card-body p-0">
          {filteredPayments.length === 0 ? (
            <div className="p-12 text-center">
              <CreditCard className="w-16 h-16 mx-auto text-gray-300 mb-4" />
              <h3 className="text-lg font-medium text-gray-900 mb-2">No payments pending</h3>
              <p className="text-gray-500">No payments match your current filters</p>
            </div>
          ) : (
            <div className="overflow-x-auto">
              <table className="w-full">
                <thead>
                  <tr className="bg-gray-50 border-b border-gray-100">
                    <th className="px-6 py-3 text-left text-xs font-medium text-gray-500 uppercase tracking-wider">Booking</th>
                    <th className="px-6 py-3 text-left text-xs font-medium text-gray-500 uppercase tracking-wider">Customer</th>
                    <th className="px-6 py-3 text-left text-xs font-medium text-gray-500 uppercase tracking-wider">Lodge</th>
                    <th className="px-6 py-3 text-right text-xs font-medium text-gray-500 uppercase tracking-wider">Amount</th>
                    <th className="px-6 py-3 text-left text-xs font-medium text-gray-500 uppercase tracking-wider">Transaction</th>
                    <th className="px-6 py-3 text-left text-xs font-medium text-gray-500 uppercase tracking-wider">Submitted</th>
                    <th className="px-6 py-3 text-right text-xs font-medium text-gray-500 uppercase tracking-wider">Actions</th>
                  </tr>
                </thead>
                <tbody className="divide-y divide-gray-100">
                  {filteredPayments.map((payment) => {
                    const isUpdating = updatingStatus[payment._id];
                    return (
                      <tr key={payment._id} className="hover:bg-gray-50">
                        <td className="px-6 py-4">
                          <p className="font-medium text-gray-900">#{payment.booking?.bookingId || 'N/A'}</p>
                          <p className="text-xs text-gray-500">
                            {payment.booking?.checkInDate ? format(new Date(payment.booking.checkInDate), 'dd MMM yyyy') : ''}
                            {payment.booking?.checkOutDate ? ` - ${format(new Date(payment.booking.checkOutDate), 'dd MMM yyyy')}` : ''}
                          </p>
                        </td>
                        <td className="px-6 py-4">
                          <div className="flex items-center gap-3">
                            <div className="w-8 h-8 bg-primary-100 rounded-full flex items-center justify-center">
                              <User className="w-4 h-4 text-primary-600" />
                            </div>
                            <div>
                              <p className="font-medium text-gray-900">{payment.customer?.fullName || 'Unknown'}</p>
                              <p className="text-xs text-gray-500">{payment.customer?.phone || 'N/A'}</p>
                            </div>
                          </div>
                        </td>
                        <td className="px-6 py-4 text-sm text-gray-700">
                          <p className="font-medium">{payment.lodge?.name || 'Unknown Lodge'}</p>
                        </td>
                        <td className="px-6 py-4 text-right font-medium text-gray-900">{formatAmount(payment.amount)}</td>
                        <td className="px-6 py-4 text-sm text-gray-700">
                          <p className="font-mono text-xs">{payment.upi?.transactionRef || 'N/A'}</p>
                          <p className="text-xs text-gray-500">UPI</p>
                        </td>
                        <td className="px-6 py-4 text-sm text-gray-700">
                          {format(new Date(payment.submittedAt || payment.createdAt), 'dd MMM yyyy, hh:mm a')}
                        </td>
                        <td className="px-6 py-4 text-right">
                          <div className="flex items-center justify-end gap-2">
                            <button
                              onClick={() => setViewingPayment(payment)}
                              disabled={isUpdating}
                              className="p-2 text-gray-500 hover:text-primary-600 hover:bg-primary-50 rounded-lg transition-colors disabled:opacity-50"
                              aria-label="View payment details"
                            >
                              <Eye className="w-4 h-4" />
                            </button>
                            <button
                              onClick={() => handleVerify(payment)}
                              disabled={isUpdating}
                              className="btn-success text-sm px-3 py-1.5"
                            >
                              <CheckCircle className="w-4 h-4" /> Verify
                            </button>
                            <button
                              onClick={() => handleReject(payment)}
                              disabled={isUpdating}
                              className="btn-danger text-sm px-3 py-1.5"
                            >
                              <XCircle className="w-4 h-4" /> Reject
                            </button>
                          </div>
                        </td>
                      </tr>
                    );
                  })}
                </tbody>
              </table>
            </div>
          )}
        </div>
      </div>

      {viewingPayment && (
        <div className="fixed inset-0 z-50 overflow-y-auto" role="dialog" aria-modal="true" aria-labelledby="payment-modal-title">
          <div className="flex min-h-full items-center justify-center p-4">
            <div className="fixed inset-0 bg-black/50" onClick={() => setViewingPayment(null)} aria-hidden="true" />
            <div className="relative bg-white rounded-xl shadow-xl max-w-3xl w-full max-h-[90vh] overflow-y-auto">
              <div className="sticky top-0 bg-white border-b border-gray-200 p-4 flex items-center justify-between">
                <h2 id="payment-modal-title" className="text-xl font-semibold text-gray-900">Payment Details</h2>
                <button onClick={() => setViewingPayment(null)} className="p-2 text-gray-500 hover:text-gray-700 rounded-lg hover:bg-gray-100">
                  <X className="w-5 h-5" />
                </button>
              </div>

              <div className="p-6 space-y-6">
                <div className="flex flex-col sm:flex-row sm:items-start sm:justify-between gap-4 p-4 bg-gray-50 rounded-lg">
                  <div>
                    <span className="badge-warning text-lg">Pending Verification</span>
                    <p className="text-sm text-gray-500 mt-1">
                      Submitted: {format(new Date(viewingPayment.submittedAt || viewingPayment.createdAt), 'dd MMM yyyy, hh:mm a')}
                    </p>
                  </div>
                  <div className="flex items-center gap-2">
                    <button onClick={() => handleVerify(viewingPayment)} className="btn-success text-sm">
                      <CheckCircle className="w-4 h-4" /> Verify
                    </button>
                    <button onClick={() => handleReject(viewingPayment)} className="btn-danger text-sm">
                      <XCircle className="w-4 h-4" /> Reject
                    </button>
                  </div>
                </div>

                {viewingPayment.screenshot?.url && (
                  <div>
                    <h4 className="font-medium text-gray-900 mb-3 flex items-center gap-2">
                      <Image className="w-5 h-5 text-primary-600" /> Payment Screenshot
                    </h4>
                    <div className="bg-gray-100 rounded-lg overflow-hidden">
                      <img
                        src={viewingPayment.screenshot.url}
                        alt="UPI Payment Screenshot"
                        className="w-full max-h-96 object-contain"
                      />
                    </div>
                    <div className="flex gap-3 mt-3">
                      <a
                        href={viewingPayment.screenshot.url}
                        target="_blank"
                        rel="noopener noreferrer"
                        className="btn-outline flex items-center gap-2"
                      >
                        <Download className="w-4 h-4" /> Open / Download
                      </a>
                    </div>
                  </div>
                )}

                <div className="grid grid-cols-1 md:grid-cols-2 gap-6">
                  <div>
                    <h4 className="font-medium text-gray-900 mb-3 flex items-center gap-2">
                      <CreditCard className="w-5 h-5 text-primary-600" /> Payment Information
                    </h4>
                    <dl className="space-y-3 text-sm">
                      <div className="flex justify-between">
                        <dt className="text-gray-500">Amount</dt>
                        <dd className="font-bold text-lg text-gray-900">{formatAmount(viewingPayment.amount)}</dd>
                      </div>
                      <div className="flex justify-between">
                        <dt className="text-gray-500">Transaction ID</dt>
                        <dd className="font-mono text-xs">{viewingPayment.upi?.transactionRef || 'N/A'}</dd>
                      </div>
                      <div className="flex justify-between">
                        <dt className="text-gray-500">UPI ID</dt>
                        <dd className="truncate max-w-xs">{viewingPayment.upi?.vpa || 'N/A'}</dd>
                      </div>
                      <div className="flex justify-between">
                        <dt className="text-gray-500">Status</dt>
                        <dd><span className="badge badge-warning">{viewingPayment.status}</span></dd>
                      </div>
                    </dl>
                  </div>

                  <div>
                    <h4 className="font-medium text-gray-900 mb-3 flex items-center gap-2">
                      <Calendar className="w-5 h-5 text-primary-600" /> Booking Details
                    </h4>
                    <dl className="space-y-3 text-sm">
                      <div className="flex justify-between">
                        <dt className="text-gray-500">Booking Number</dt>
                        <dd className="font-medium">#{viewingPayment.booking?.bookingId || 'N/A'}</dd>
                      </div>
                      <div className="flex justify-between">
                        <dt className="text-gray-500">Lodge</dt>
                        <dd>{viewingPayment.lodge?.name || 'N/A'}</dd>
                      </div>
                      <div className="flex justify-between">
                        <dt className="text-gray-500">Check-in</dt>
                        <dd>{viewingPayment.booking?.checkInDate ? format(new Date(viewingPayment.booking.checkInDate), 'dd MMM yyyy') : 'N/A'}</dd>
                      </div>
                      <div className="flex justify-between">
                        <dt className="text-gray-500">Check-out</dt>
                        <dd>{viewingPayment.booking?.checkOutDate ? format(new Date(viewingPayment.booking.checkOutDate), 'dd MMM yyyy') : 'N/A'}</dd>
                      </div>
                      <div className="flex justify-between">
                        <dt className="text-gray-500">Rooms</dt>
                        <dd>{viewingPayment.booking?.rooms || 'N/A'}</dd>
                      </div>
                    </dl>
                  </div>
                </div>

                <div className="border-t border-gray-100 pt-4">
                  <h4 className="font-medium text-gray-900 mb-3 flex items-center gap-2">
                    <User className="w-5 h-5 text-primary-600" /> Customer Information
                  </h4>
                  <dl className="grid grid-cols-1 md:grid-cols-2 gap-3 text-sm">
                    <div className="flex justify-between">
                      <dt className="text-gray-500">Name</dt>
                      <dd className="font-medium">{viewingPayment.customer?.fullName || 'N/A'}</dd>
                    </div>
                    <div className="flex justify-between">
                      <dt className="text-gray-500">Phone</dt>
                      <dd>{viewingPayment.customer?.phone || 'N/A'}</dd>
                    </div>
                    <div className="flex justify-between">
                      <dt className="text-gray-500">Email</dt>
                      <dd>{viewingPayment.customer?.email || 'N/A'}</dd>
                    </div>
                  </dl>
                </div>
              </div>

              <div className="sticky bottom-0 bg-white border-t border-gray-100 p-4 flex justify-end">
                <button onClick={() => setViewingPayment(null)} className="btn-secondary">Close</button>
              </div>
            </div>
          </div>
        </div>
      )}
    </div>
  );
}
