import { useState, useEffect, useCallback } from 'react';
import api from '../services/api';
import { useRealtime } from '../services/sync';
import toast from 'react-hot-toast';
import { Search, CreditCard, User } from 'lucide-react';
import { format } from 'date-fns';

const STATUS_OPTIONS = [
  { value: '', label: 'All statuses' },
  { value: 'verified', label: 'Verified' },
  { value: 'awaiting_payment', label: 'Awaiting payment' },
  { value: 'refund_pending', label: 'Refund pending' },
  { value: 'refunded', label: 'Refunded' },
  { value: 'expired', label: 'Expired' },
];

const statusClass = (status) => {
  switch (status) {
    case 'verified':
      return 'badge-success';
    case 'awaiting_payment':
      return 'badge-warning';
    case 'refund_pending':
      return 'badge-warning';
    case 'refunded':
      return 'badge-info';
    case 'expired':
      return 'badge-danger';
    default:
      return 'badge-info';
  }
};

const formatLabel = (value) => String(value || '').replace(/_/g, ' ');

export default function Payments() {
  const [payments, setPayments] = useState([]);
  const [loading, setLoading] = useState(true);
  const [searchQuery, setSearchQuery] = useState('');
  const [statusFilter, setStatusFilter] = useState('');

  const fetchPayments = useCallback(async ({ silent = false } = {}) => {
    if (!silent) setLoading(true);
    try {
      const params = { limit: 100 };
      if (statusFilter) params.status = statusFilter;
      const response = await api.get('/admin/payments', { params });
      setPayments(response.data.data?.payments || []);
    } catch (error) {
      console.error('Failed to fetch payments:', error);
      if (!silent) toast.error('Failed to load payments');
    } finally {
      setLoading(false);
    }
  }, [statusFilter]);

  useEffect(() => {
    fetchPayments();
  }, [fetchPayments]);

  useRealtime(() => fetchPayments({ silent: true }), { entities: ['payment', 'booking'] });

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
      payment.gateway?.orderId?.toLowerCase().includes(q) ||
      payment.gateway?.paymentId?.toLowerCase().includes(q)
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
      <div>
        <h1 className="text-2xl font-bold text-gray-900">Payments & Transactions</h1>
        <p className="text-gray-600 mt-1">Read-only list of Razorpay payments and their verification status</p>
      </div>

      <div className="card">
        <div className="card-body">
          <div className="flex flex-col sm:flex-row gap-3">
            <div className="relative flex-1 max-w-md">
              <Search className="absolute left-3 top-1/2 -translate-y-1/2 w-5 h-5 text-gray-400" />
              <input
                type="text"
                placeholder="Search by customer, booking ID, lodge, order ID..."
                value={searchQuery}
                onChange={(e) => setSearchQuery(e.target.value)}
                className="input-field pl-10"
              />
            </div>
            <select
              value={statusFilter}
              onChange={(e) => setStatusFilter(e.target.value)}
              className="input-field sm:w-56"
              aria-label="Filter by payment status"
            >
              {STATUS_OPTIONS.map((option) => (
                <option key={option.value} value={option.value}>{option.label}</option>
              ))}
            </select>
          </div>
        </div>
      </div>

      <div className="card">
        <div className="card-body p-0">
          {filteredPayments.length === 0 ? (
            <div className="p-12 text-center">
              <CreditCard className="w-16 h-16 mx-auto text-gray-300 mb-4" />
              <h3 className="text-lg font-medium text-gray-900 mb-2">No payments found</h3>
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
                    <th className="px-6 py-3 text-left text-xs font-medium text-gray-500 uppercase tracking-wider">Razorpay Order ID</th>
                    <th className="px-6 py-3 text-left text-xs font-medium text-gray-500 uppercase tracking-wider">Razorpay Payment ID</th>
                    <th className="px-6 py-3 text-left text-xs font-medium text-gray-500 uppercase tracking-wider">Status</th>
                    <th className="px-6 py-3 text-left text-xs font-medium text-gray-500 uppercase tracking-wider">Created</th>
                  </tr>
                </thead>
                <tbody className="divide-y divide-gray-100">
                  {filteredPayments.map((payment) => (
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
                        <p className="font-mono text-xs">{payment.gateway?.orderId || 'N/A'}</p>
                        <p className="text-xs text-gray-500">{payment.gateway?.provider || 'Razorpay'}</p>
                      </td>
                      <td className="px-6 py-4 text-sm text-gray-700">
                        <p className="font-mono text-xs">{payment.gateway?.paymentId || 'N/A'}</p>
                        <p className="text-xs text-gray-500 capitalize">{formatLabel(payment.gateway?.status || 'not started')}</p>
                      </td>
                      <td className="px-6 py-4">
                        <span className={`${statusClass(payment.status)} capitalize`}>{formatLabel(payment.status)}</span>
                        {payment.gateway?.failureReason && (
                          <p className="text-xs text-red-600 mt-1">{payment.gateway.failureReason}</p>
                        )}
                      </td>
                      <td className="px-6 py-4 text-sm text-gray-700">
                        {payment.createdAt ? format(new Date(payment.createdAt), 'dd MMM yyyy, hh:mm a') : 'N/A'}
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          )}
        </div>
      </div>
    </div>
  );
}
