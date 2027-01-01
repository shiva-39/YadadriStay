import { useState, useEffect, useCallback } from 'react';
import api from '../services/api';
import { useRealtime } from '../services/sync';
import toast from 'react-hot-toast';
import { Search, UserCheck, Phone, Mail, Building2, Clock } from 'lucide-react';
import { format } from 'date-fns';

const FILTERS = [
  { value: '', label: 'All' },
  { value: 'pending', label: 'Pending' },
  { value: 'approved', label: 'Approved' },
  { value: 'rejected', label: 'Rejected' },
  { value: 'suspended', label: 'Suspended' },
];

const statusClass = (status) => {
  switch (status) {
    case 'approved':
      return 'badge-success';
    case 'pending':
      return 'badge-warning';
    case 'rejected':
    case 'suspended':
      return 'badge-danger';
    default:
      return 'badge-info';
  }
};

const statusLabel = (status) => {
  switch (status) {
    case 'approved':
      return 'Approved';
    case 'pending':
      return 'Pending approval';
    case 'rejected':
      return 'Rejected';
    case 'suspended':
      return 'Suspended';
    default:
      return String(status || '').replace(/_/g, ' ');
  }
};

export default function OwnerApprovals() {
  const [owners, setOwners] = useState([]);
  const [loading, setLoading] = useState(true);
  const [filter, setFilter] = useState('');
  const [searchQuery, setSearchQuery] = useState('');
  const [actingId, setActingId] = useState(null);

  const fetchOwners = useCallback(async ({ silent = false } = {}) => {
    if (!silent) setLoading(true);
    try {
      const params = { limit: 100 };
      if (filter) params.status = filter;
      const response = await api.get('/admin/owners', { params });
      setOwners(response.data.data?.owners || []);
    } catch (error) {
      console.error('Failed to fetch owners:', error);
      if (!silent) toast.error(error.response?.data?.message || 'Failed to load lodge owners');
    } finally {
      setLoading(false);
    }
  }, [filter]);

  useEffect(() => {
    fetchOwners();
  }, [fetchOwners]);

  useRealtime(() => fetchOwners({ silent: true }), { entities: ['user'] });

  const applyAction = async (owner, action, note) => {
    setActingId(owner._id);
    try {
      const body = action === 'approve' ? { action, notes: note || undefined } : { action, reason: note };
      await api.put(`/admin/owners/${owner._id}/verification`, body);
      toast.success(
        action === 'approve'
          ? 'Lodge owner approved'
          : action === 'reject'
            ? 'Lodge owner request rejected'
            : 'Lodge owner suspended'
      );
      fetchOwners({ silent: true });
    } catch (error) {
      console.error('Failed to update owner:', error);
      toast.error(error.response?.data?.message || 'Failed to update lodge owner');
    } finally {
      setActingId(null);
    }
  };

  const handleApprove = (owner) => {
    const notes = window.prompt('Approval notes (optional):', '');
    if (notes === null) return;
    applyAction(owner, 'approve', notes.trim());
  };

  const handleReject = (owner) => {
    const reason = window.prompt('Rejection reason (required):', '');
    if (reason === null) return;
    if (!reason.trim()) {
      toast.error('Rejection reason is required');
      return;
    }
    applyAction(owner, 'reject', reason.trim());
  };

  const handleSuspend = (owner) => {
    const reason = window.prompt('Suspend reason (required):', '');
    if (reason === null) return;
    if (!reason.trim()) {
      toast.error('Suspend reason is required');
      return;
    }
    applyAction(owner, 'suspend', reason.trim());
  };

  const filteredOwners = owners.filter((owner) => {
    if (!searchQuery) return true;
    const q = searchQuery.toLowerCase();
    return (
      owner.fullName?.toLowerCase().includes(q) ||
      owner.phone?.includes(q) ||
      owner.email?.toLowerCase().includes(q) ||
      owner.businessName?.toLowerCase().includes(q)
    );
  });

  return (
    <div className="space-y-6">
      <div>
        <h1 className="text-2xl font-bold text-gray-900">Owner Approvals</h1>
        <p className="text-gray-600 mt-1">Approve, reject or suspend lodge owner accounts from the web</p>
      </div>

      <div className="card">
        <div className="card-body space-y-4">
          <div className="flex flex-wrap gap-2">
            {FILTERS.map((item) => (
              <button
                key={item.value}
                type="button"
                onClick={() => setFilter(item.value)}
                className={`px-3 py-1.5 rounded-lg text-sm font-medium transition-colors ${
                  filter === item.value
                    ? 'bg-primary-600 text-white'
                    : 'bg-gray-100 text-gray-700 hover:bg-gray-200'
                }`}
              >
                {item.label}
              </button>
            ))}
          </div>
          <div className="relative flex-1 max-w-md">
            <Search className="absolute left-3 top-1/2 -translate-y-1/2 w-5 h-5 text-gray-400" />
            <input
              type="text"
              placeholder="Search by name, phone, business..."
              value={searchQuery}
              onChange={(e) => setSearchQuery(e.target.value)}
              className="input-field pl-10"
            />
          </div>
        </div>
      </div>

      {loading ? (
        <div className="flex items-center justify-center h-64">
          <div className="animate-spin rounded-full h-12 w-12 border-4 border-primary-600 border-t-transparent" />
        </div>
      ) : filteredOwners.length === 0 ? (
        <div className="card">
          <div className="card-body p-12 text-center">
            <UserCheck className="w-16 h-16 mx-auto text-gray-300 mb-4" />
            <h3 className="text-lg font-medium text-gray-900 mb-2">No lodge owners found</h3>
            <p className="text-gray-500">No owner accounts match your current filters</p>
          </div>
        </div>
      ) : (
        <div className="grid grid-cols-1 lg:grid-cols-2 gap-4">
          {filteredOwners.map((owner) => {
            const busy = actingId === owner._id;
            return (
              <div key={owner._id} className="card">
                <div className="card-body space-y-3">
                  <div className="flex items-start justify-between gap-3">
                    <div>
                      <h3 className="font-semibold text-gray-900">{owner.fullName || owner.phone}</h3>
                      {owner.businessName && (
                        <p className="text-sm text-gray-600 flex items-center gap-1 mt-0.5">
                          <Building2 className="w-4 h-4" /> {owner.businessName}
                        </p>
                      )}
                    </div>
                    <span className={statusClass(owner.verificationStatus)}>
                      {statusLabel(owner.verificationStatus)}
                    </span>
                  </div>

                  <div className="space-y-1 text-sm text-gray-600">
                    {owner.phone && (
                      <p className="flex items-center gap-2"><Phone className="w-4 h-4 text-gray-400" /> +91 {owner.phone}</p>
                    )}
                    {owner.email && (
                      <p className="flex items-center gap-2"><Mail className="w-4 h-4 text-gray-400" /> {owner.email}</p>
                    )}
                    <p className="flex items-center gap-2">
                      <Clock className="w-4 h-4 text-gray-400" />
                      Requested {owner.createdAt ? format(new Date(owner.createdAt), 'dd MMM yyyy, hh:mm a') : 'N/A'}
                      {typeof owner.lodgeCount === 'number' ? ` • ${owner.lodgeCount} lodge(s)` : ''}
                    </p>
                    {owner.verificationNotes && (
                      <p className="text-xs text-gray-500 pt-1">Note: {owner.verificationNotes}</p>
                    )}
                  </div>

                  <div className="flex flex-wrap gap-2 pt-2 border-t border-gray-100">
                    {owner.verificationStatus === 'pending' && (
                      <>
                        <button
                          type="button"
                          onClick={() => handleApprove(owner)}
                          disabled={busy}
                          className="btn-success text-sm px-3 py-1.5 disabled:opacity-50"
                        >
                          {busy ? 'Saving...' : 'Approve'}
                        </button>
                        <button
                          type="button"
                          onClick={() => handleReject(owner)}
                          disabled={busy}
                          className="btn-danger text-sm px-3 py-1.5 disabled:opacity-50"
                        >
                          Reject
                        </button>
                      </>
                    )}
                    {owner.verificationStatus === 'approved' && (
                      <button
                        type="button"
                        onClick={() => handleSuspend(owner)}
                        disabled={busy}
                        className="btn-danger text-sm px-3 py-1.5 disabled:opacity-50"
                      >
                        {busy ? 'Saving...' : 'Suspend owner'}
                      </button>
                    )}
                    {(owner.verificationStatus === 'rejected' || owner.verificationStatus === 'suspended') && (
                      <button
                        type="button"
                        onClick={() => handleApprove(owner)}
                        disabled={busy}
                        className="btn-success text-sm px-3 py-1.5 disabled:opacity-50"
                      >
                        {busy ? 'Saving...' : 'Approve owner'}
                      </button>
                    )}
                  </div>
                </div>
              </div>
            );
          })}
        </div>
      )}
    </div>
  );
}
