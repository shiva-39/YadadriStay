import { useState, useEffect } from 'react';
import { useAuth } from '../context/AuthContext';
import api from '../services/api';
import { useRealtime } from '../services/sync';
import toast from 'react-hot-toast';
import {
  Building2,
  Users,
  CreditCard,
  Clock,
  TrendingUp,
  CheckCircle,
  AlertCircle,
  ChevronRight,
  Settings,
} from 'lucide-react';
import { format } from 'date-fns';

const statCards = [
  { name: 'Total Lodges', key: 'totalLodges', icon: Building2, color: 'bg-primary-600', bgColor: 'bg-primary-50' },
  { name: 'Pending Approval', key: 'pendingLodges', icon: AlertCircle, color: 'bg-[#D97706]', bgColor: 'bg-[#FFF4E5]' },
  { name: 'Total Owners', key: 'totalOwners', icon: Users, color: 'bg-primary-500', bgColor: 'bg-primary-100' },
  { name: 'Total Customers', key: 'totalCustomers', icon: Users, color: 'bg-primary-400', bgColor: 'bg-primary-50' },
  { name: 'Total Bookings', key: 'totalBookings', icon: Clock, color: 'bg-primary-700', bgColor: 'bg-primary-50' },
  { name: 'Failed Payments', key: 'failedPayments', icon: CreditCard, color: 'bg-accent', bgColor: 'bg-accent-soft' },
  { name: 'Total Revenue', key: 'totalRevenue', icon: TrendingUp, color: 'bg-primary-800', bgColor: 'bg-primary-100' },
  { name: 'Pending Settlements', key: 'pendingSettlements', icon: CreditCard, color: 'bg-[#B4502F]', bgColor: 'bg-accent-soft' },
];

export default function Dashboard() {
  const { user } = useAuth();
  const [stats, setStats] = useState({});
  const [loading, setLoading] = useState(true);
  const [recentLodges, setRecentLodges] = useState([]);
  const [recentPayments, setRecentPayments] = useState([]);

  const fetchDashboardData = async ({ silent = false } = {}) => {
    if (!silent) setLoading(true);
    try {
      const [dashRes, lodgesRes, paymentsRes] = await Promise.all([
        api.get('/admin/dashboard'),
        api.get('/admin/lodges', { params: { status: 'pending_approval', limit: 5 } }),
        api.get('/admin/payments', { params: { limit: 5 } }),
      ]);

      const data = dashRes.data.data || {};
      const s = data.stats || {};
      setStats({
        totalLodges: s.lodges?.total || 0,
        pendingLodges: s.lodges?.pending || 0,
        approvedLodges: s.lodges?.approved || 0,
        totalOwners: s.users?.lodgeOwners || 0,
        totalCustomers: s.users?.customers || 0,
        totalBookings: s.bookings?.total || 0,
        confirmedBookings: s.bookings?.confirmed || 0,
        failedPayments: s.payments?.failed || 0,
        totalRevenue: s.payments?.totalRevenue || 0,
        pendingSettlements: s.settlements?.pending || 0,
        openComplaints: s.complaints?.open || 0,
        pendingReviews: s.reviews?.pending || 0,
      });
      setRecentLodges(lodgesRes.data.data?.lodges || []);
      setRecentPayments(paymentsRes.data.data?.payments || []);
    } catch (error) {
      console.error('Failed to fetch dashboard data:', error);
      if (!silent) toast.error('Failed to load dashboard data');
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    fetchDashboardData();
  }, []);

  useRealtime(() => fetchDashboardData({ silent: true }), {
    entities: ['booking', 'payment', 'lodge', 'user', 'settlement', 'review', 'complaint'],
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
          <h1 className="text-2xl font-bold text-gray-900">
            Welcome, {user?.fullName?.split(' ')[0] || 'Admin'}!
          </h1>
          <p className="text-gray-600 mt-1">Here's an overview of the platform.</p>
        </div>
      </div>

      <div className="grid grid-cols-2 sm:grid-cols-3 lg:grid-cols-4 xl:grid-cols-8 gap-4">
        {statCards.map((stat) => (
          <div key={stat.key} className="card">
            <div className="card-body p-4">
              <div className="flex items-center justify-between">
                <div>
                  <p className="text-xs text-gray-500 font-medium">{stat.name}</p>
                  {stat.key === 'totalRevenue' ? (
                    <p className="text-2xl font-bold text-gray-900 mt-1">
                      ₹{(stats[stat.key] || 0).toLocaleString('en-IN')}
                    </p>
                  ) : (
                    <p className="text-2xl font-bold text-gray-900 mt-1">
                      {(stats[stat.key] || 0).toLocaleString('en-IN')}
                    </p>
                  )}
                </div>
                <div className={`w-10 h-10 rounded-xl flex items-center justify-center ${stat.bgColor}`}>
                  <stat.icon className={`w-5 h-5 ${stat.color.replace('bg-', 'text-')}`} />
                </div>
              </div>
            </div>
          </div>
        ))}
      </div>

      <div className="grid grid-cols-1 lg:grid-cols-2 gap-6">
        <div className="card">
          <div className="card-header flex items-center justify-between">
            <h3 className="font-semibold text-gray-900 flex items-center gap-2">
              <AlertCircle className="w-5 h-5 text-[#B4502F]" />
              Lodges Pending Approval
            </h3>
            <a href="/lodge-approvals" className="text-sm text-primary-600 hover:underline flex items-center gap-1">
              View all <ChevronRight className="w-4 h-4" />
            </a>
          </div>
          <div className="card-body p-0">
            {recentLodges.length === 0 ? (
              <div className="p-6 text-center text-gray-500">
                <CheckCircle className="w-12 h-12 mx-auto text-primary-400 mb-2" />
                <p>No lodges pending approval</p>
              </div>
            ) : (
              <ul className="divide-y divide-gray-100">
                {recentLodges.map((lodge) => (
                  <li key={lodge._id} className="px-4 py-3 hover:bg-gray-50">
                    <div className="flex items-start justify-between gap-4">
                      <div className="flex items-center gap-3 flex-1 min-w-0">
                        <div className="w-10 h-10 bg-accent-soft rounded-xl flex items-center justify-center flex-shrink-0">
                          <Building2 className="w-5 h-5 text-[#9A3F22]" />
                        </div>
                        <div className="min-w-0">
                          <p className="font-medium text-gray-900 truncate">{lodge.name}</p>
                          <p className="text-xs text-gray-500 truncate">
                            {lodge.address?.city}, {lodge.address?.state} • Owner: {lodge.owner?.fullName || 'N/A'}
                          </p>
                          <p className="text-xs text-gray-400">
                            Submitted: {format(new Date(lodge.createdAt), 'dd MMM yyyy')}
                          </p>
                        </div>
                      </div>
                      <a href="/lodge-approvals" className="btn-primary text-sm px-3 py-1.5 flex-shrink-0">
                        Review
                      </a>
                    </div>
                  </li>
                ))}
              </ul>
            )}
          </div>
        </div>

        <div className="card">
          <div className="card-header flex items-center justify-between">
            <h3 className="font-semibold text-gray-900 flex items-center gap-2">
              <CreditCard className="w-5 h-5 text-accent" />
              Recent Payments
            </h3>
            <a href="/payments" className="text-sm text-primary-600 hover:underline flex items-center gap-1">
              View all <ChevronRight className="w-4 h-4" />
            </a>
          </div>
          <div className="card-body p-0">
            {recentPayments.length === 0 ? (
              <div className="p-6 text-center text-gray-500">
                <CheckCircle className="w-12 h-12 mx-auto text-primary-400 mb-2" />
                <p>No payments yet</p>
              </div>
            ) : (
              <ul className="divide-y divide-gray-100">
                {recentPayments.map((payment) => (
                  <li key={payment._id} className="px-4 py-3 hover:bg-gray-50">
                    <div className="flex items-center justify-between gap-4">
                      <div className="flex items-center gap-3 flex-1 min-w-0">
                        <div className="w-10 h-10 bg-accent-soft rounded-xl flex items-center justify-center flex-shrink-0">
                          <CreditCard className="w-5 h-5 text-[#9A3F22]" />
                        </div>
                        <div className="min-w-0">
                          <p className="font-medium text-gray-900 truncate">
                            {payment.customer?.fullName || 'Unknown Guest'}
                          </p>
                          <p className="text-xs text-gray-500 truncate">
                            {payment.lodge?.name || 'Unknown Lodge'} • ₹{payment.amount?.toLocaleString('en-IN') || '0'}
                          </p>
                          <p className="text-xs text-gray-400">
                            {format(new Date(payment.createdAt), 'dd MMM yyyy, hh:mm a')} • {String(payment.status || '').replace(/_/g, ' ')}
                          </p>
                        </div>
                      </div>
                      <a href="/payments" className="btn-primary text-sm px-3 py-1.5 flex-shrink-0">
                        View
                      </a>
                    </div>
                  </li>
                ))}
              </ul>
            )}
          </div>
        </div>
      </div>

      <div className="grid grid-cols-1 lg:grid-cols-3 gap-6">
        <div className="card lg:col-span-2">
          <div className="card-header">
            <h3 className="font-semibold text-gray-900">Platform Health</h3>
          </div>
          <div className="card-body">
            <div className="grid grid-cols-2 md:grid-cols-4 gap-4">
              <div className="p-4 bg-primary-50 rounded-2xl">
                <p className="text-sm text-gray-500">Active Lodges</p>
                <p className="text-2xl font-bold text-primary-700 mt-1">{stats.approvedLodges || 0}</p>
              </div>
              <div className="p-4 bg-accent-soft rounded-2xl">
                <p className="text-sm text-gray-500">Pending Review</p>
                <p className="text-2xl font-bold text-[#9A3F22] mt-1">{stats.pendingLodges || 0}</p>
              </div>
              <div className="p-4 bg-[#FBE3DA] rounded-2xl">
                <p className="text-sm text-gray-500">Open Complaints</p>
                <p className="text-2xl font-bold text-[#8F3E25] mt-1">{stats.openComplaints || 0}</p>
              </div>
              <div className="p-4 bg-gray-50 rounded-2xl">
                <p className="text-sm text-gray-500">Pending Settlements</p>
                <p className="text-2xl font-bold text-primary-700 mt-1">{stats.pendingSettlements || 0}</p>
              </div>
            </div>
          </div>
        </div>

        <div className="card">
          <div className="card-header">
            <h3 className="font-semibold text-gray-900">Quick Actions</h3>
          </div>
          <div className="card-body space-y-2">
            <a href="/lodge-approvals" className="btn-outline w-full justify-start gap-3">
              <Building2 className="w-5 h-5" /> Review Lodges
            </a>
            <a href="/owner-approvals" className="btn-outline w-full justify-start gap-3">
              <Users className="w-5 h-5" /> Review Owners
            </a>
            <a href="/payments" className="btn-outline w-full justify-start gap-3">
              <CreditCard className="w-5 h-5" /> View Payments
            </a>
            <a href="/users" className="btn-outline w-full justify-start gap-3">
              <Users className="w-5 h-5" /> Manage Users
            </a>
            <a href="/settings" className="btn-outline w-full justify-start gap-3">
              <Settings className="w-5 h-5" /> Platform Settings
            </a>
          </div>
        </div>
      </div>
    </div>
  );
}
