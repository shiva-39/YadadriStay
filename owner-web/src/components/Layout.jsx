import { Outlet, NavLink, useNavigate } from 'react-router-dom';
import { useAuth } from '../context/AuthContext';
import api from '../services/api';
import { useRealtime } from '../services/sync';
import {
  LayoutDashboard,
  Building2,
  DoorOpen,
  CalendarDays,
  BookOpen,
  Users,
  LogOut,
  Menu,
  X,
  Bell,
  Settings,
  ChevronDown,
} from 'lucide-react';
import { useEffect, useState } from 'react';

const formatNotificationTime = (value) => {
  if (!value) return '';
  const date = new Date(value);
  if (Number.isNaN(date.getTime())) return '';
  return date.toLocaleString('en-IN', { day: 'numeric', month: 'short', hour: 'numeric', minute: '2-digit' });
};

const navigation = [
  { name: 'Dashboard', href: '/dashboard', icon: LayoutDashboard },
  { name: 'Property Profile', href: '/property-profile', icon: Building2 },
  { name: 'Room Categories', href: '/room-categories', icon: DoorOpen },
  { name: 'Inventory', href: '/inventory', icon: CalendarDays },
  { name: 'Bookings', href: '/bookings', icon: BookOpen },
  { name: 'Offline Bookings', href: '/offline-bookings', icon: Users },
];

export default function Layout() {
  const { user, logout } = useAuth();
  const navigate = useNavigate();
  const [sidebarOpen, setSidebarOpen] = useState(false);
  const [userMenuOpen, setUserMenuOpen] = useState(false);
  const [notificationsOpen, setNotificationsOpen] = useState(false);
  const [notifications, setNotifications] = useState([]);
  const [unreadCount, setUnreadCount] = useState(0);

  const loadNotifications = async () => {
    try {
      const response = await api.get('/notifications', { params: { limit: 10 } });
      setNotifications(response.data.data?.notifications || []);
      setUnreadCount(response.data.data?.unreadCount || 0);
    } catch (error) {
      // Keep the last known list when a refresh fails.
    }
  };

  useEffect(() => {
    loadNotifications();
  }, []);

  useRealtime(loadNotifications);

  const handleMarkAllRead = async () => {
    try {
      await api.put('/notifications/read-all');
      setNotifications((prev) => prev.map((item) => ({ ...item, isRead: true })));
      setUnreadCount(0);
    } catch (error) {
      // Ignore and let the next refresh retry.
    }
  };

  const handleLogout = () => {
    logout();
    navigate('/login');
  };

  return (
    <div className="min-h-screen bg-[#F3EADB]">
      {/* Mobile sidebar overlay */}
      <div
        className={`fixed inset-0 z-40 bg-[#20352B]/50 lg:hidden transition-opacity ${
          sidebarOpen ? 'opacity-100' : 'opacity-0 pointer-events-none'
        }`}
        onClick={() => setSidebarOpen(false)}
        aria-hidden="true"
      />

      {/* Sidebar */}
      <aside
        className={`fixed inset-y-0 left-0 z-50 w-64 bg-[#FFFBF4] border-r border-[#E6D8C4] transform transition-transform duration-300 ease-in-out lg:translate-x-0 ${
          sidebarOpen ? 'translate-x-0' : '-translate-x-full'
        }`}
        aria-label="Sidebar navigation"
      >
        <div className="flex flex-col h-full">
          {/* Logo */}
          <div className="flex items-center justify-between h-20 px-6 border-b border-[#EDE2D2]">
            <div className="flex items-center gap-3">
              <div className="relative w-11 h-11 bg-primary-600 rounded-2xl flex items-center justify-center shadow-[0_10px_24px_-14px_rgba(45,73,59,0.8)]">
                <Building2 className="w-5 h-5 text-white" />
                <span className="absolute -top-1 -right-1 w-3.5 h-3.5 rounded-full bg-accent border-2 border-[#FFFBF4]" />
              </div>
              <span className="leading-none">
                <span className="block font-display text-[22px] font-medium tracking-tight text-primary">Yadadri Stay</span>
                <span className="block text-[10px] font-bold uppercase tracking-[0.22em] text-accent mt-1">Owner</span>
              </span>
            </div>
            <button
              className="lg:hidden p-2 rounded-full text-primary/70 hover:bg-primary-50"
              onClick={() => setSidebarOpen(false)}
              aria-label="Close sidebar"
            >
              <X className="w-5 h-5" />
            </button>
          </div>

          {/* Navigation */}
          <nav className="flex-1 px-4 py-6 space-y-1.5 overflow-y-auto" aria-label="Main navigation">
            {navigation.map((item) => (
              <NavLink
                key={item.name}
                to={item.href}
                className={({ isActive }) =>
                  `flex items-center gap-3 px-4 py-3 rounded-full text-sm font-semibold transition-all duration-200 ${
                    isActive
                      ? 'bg-primary-600 text-white shadow-[0_12px_24px_-14px_rgba(45,73,59,0.8)]'
                      : 'text-gray-600 hover:bg-primary-50 hover:text-primary-700'
                  }`
                }
                onClick={() => setSidebarOpen(false)}
              >
                <item.icon className="w-5 h-5 flex-shrink-0" aria-hidden="true" />
                {item.name}
              </NavLink>
            ))}
          </nav>

          {/* User section */}
          <div className="p-4 border-t border-[#EDE2D2]">
            <div className="flex items-center gap-3 px-3 py-3 rounded-[20px] bg-[#F8F1E5] border border-[#EDE2D2]">
              <div className="w-10 h-10 bg-accent/25 rounded-full flex items-center justify-center">
                <Building2 className="w-5 h-5 text-primary-600" />
              </div>
              <div className="flex-1 min-w-0">
                <p className="text-sm font-semibold text-primary truncate">
                  {user?.fullName || 'Lodge Owner'}
                </p>
                <p className="text-xs text-gray-500 truncate">{user?.phone}</p>
              </div>
            </div>
          </div>
        </div>
      </aside>

      {/* Main content */}
      <div className="lg:pl-64">
        {/* Top header */}
        <header className="sticky top-0 z-30 bg-[#F3EADB]/90 backdrop-blur-xl border-b border-[#E4D5C0]">
          <div className="flex items-center justify-between h-20 px-4 sm:px-6 lg:px-8">
            {/* Mobile menu button */}
            <button
              className="lg:hidden p-2.5 rounded-full bg-[#FFFBF4] border border-[#E4D5C0] text-primary hover:bg-white"
              onClick={() => setSidebarOpen(true)}
              aria-label="Open sidebar"
            >
              <Menu className="w-5 h-5" />
            </button>

            {/* Page title */}
            <div className="flex-1 lg:flex-none pl-3 lg:pl-0">
              <h1 className="font-display text-xl sm:text-2xl font-medium text-primary">
                Owner Dashboard
              </h1>
              <p className="hidden sm:block text-[10px] font-bold uppercase tracking-[0.2em] text-accent mt-0.5">
                Yadadri Stay
              </p>
            </div>

            {/* Right side actions */}
            <div className="flex items-center gap-2 sm:gap-3">
              {/* Notifications */}
              <div className="relative">
                <button
                  className="relative p-2.5 rounded-full bg-[#FFFBF4] border border-[#E4D5C0] text-primary/70 hover:text-primary hover:bg-white transition-colors"
                  aria-label="Notifications"
                  aria-expanded={notificationsOpen}
                  onClick={() => setNotificationsOpen((open) => !open)}
                >
                  <Bell className="w-5 h-5" />
                  {unreadCount > 0 && (
                    <span className="absolute -top-1 -right-1 min-w-[18px] h-[18px] px-1 rounded-full bg-accent text-[10px] font-bold text-primary flex items-center justify-center ring-2 ring-[#FFFBF4]">
                      {unreadCount > 9 ? '9+' : unreadCount}
                    </span>
                  )}
                </button>
                {notificationsOpen && (
                  <div className="absolute right-0 mt-3 w-80 max-w-[calc(100vw-2rem)] bg-[#FFFBF4] rounded-[22px] shadow-[0_24px_60px_-24px_rgba(45,73,59,0.45)] border border-[#E6D8C4] z-50 overflow-hidden">
                    <div className="flex items-center justify-between px-4 py-3 border-b border-[#EDE2D2]">
                      <p className="text-sm font-semibold text-primary">Notifications</p>
                      {unreadCount > 0 && (
                        <button onClick={handleMarkAllRead} className="text-xs font-semibold text-accent hover:underline">
                          Mark all read
                        </button>
                      )}
                    </div>
                    <div className="max-h-96 overflow-y-auto">
                      {notifications.length === 0 ? (
                        <p className="px-4 py-6 text-sm text-gray-500 text-center">No notifications yet</p>
                      ) : (
                        notifications.map((item) => (
                          <div
                            key={item._id}
                            className={`px-4 py-3 border-b border-[#F1E7D8] last:border-b-0 ${item.isRead ? '' : 'bg-accent-soft/40'}`}
                          >
                            <div className="flex items-start justify-between gap-2">
                              <p className={`text-sm text-primary ${item.isRead ? 'font-medium' : 'font-bold'}`}>{item.title}</p>
                              {!item.isRead && <span className="mt-1.5 w-2 h-2 rounded-full bg-accent flex-shrink-0" />}
                            </div>
                            <p className="text-xs text-gray-600 mt-1 leading-5">{item.message}</p>
                            <p className="text-[10px] text-gray-400 mt-1">{formatNotificationTime(item.createdAt)}</p>
                          </div>
                        ))
                      )}
                    </div>
                  </div>
                )}
              </div>

              {/* Settings */}
              <button
                className="p-2.5 rounded-full bg-[#FFFBF4] border border-[#E4D5C0] text-primary/70 hover:text-primary hover:bg-white transition-colors"
                aria-label="Settings"
              >
                <Settings className="w-5 h-5" />
              </button>

              {/* User menu */}
              <div className="relative">
                <button
                  className="flex items-center gap-2 rounded-full bg-accent pl-1.5 pr-3 py-1.5 hover:bg-accent-light transition-colors shadow-[0_12px_26px_-14px_rgba(255,127,80,0.9)]"
                  onClick={() => setUserMenuOpen(!userMenuOpen)}
                  aria-expanded={userMenuOpen}
                  aria-haspopup="true"
                >
                  <div className="w-8 h-8 bg-primary rounded-full flex items-center justify-center">
                    <Building2 className="w-4 h-4 text-white" />
                  </div>
                  <span className="hidden sm:block text-sm font-bold text-primary max-w-[120px] truncate">
                    {user?.fullName || 'Owner'}
                  </span>
                  <ChevronDown className="w-4 h-4 text-primary" />
                </button>

                {userMenuOpen && (
                  <div className="absolute right-0 mt-3 w-56 bg-[#FFFBF4] rounded-[22px] shadow-[0_24px_60px_-24px_rgba(45,73,59,0.45)] border border-[#E6D8C4] p-2 z-50">
                    <div className="px-3 py-2.5 border-b border-[#EDE2D2] mb-1">
                      <p className="text-sm font-semibold text-primary">{user?.fullName}</p>
                      <p className="text-xs text-gray-500 mt-0.5">{user?.phone}</p>
                    </div>
                    <button
                      className="w-full flex items-center gap-2 px-3 py-2.5 text-sm text-primary/80 hover:bg-primary-50 rounded-full transition-colors"
                      onClick={() => { setUserMenuOpen(false); navigate('/property-profile'); }}
                    >
                      <Settings className="w-4 h-4" />
                      Property Settings
                    </button>
                    <button
                      className="w-full flex items-center gap-2 px-3 py-2.5 text-sm text-[#B4502F] hover:bg-[#FFF1EA] rounded-full transition-colors"
                      onClick={handleLogout}
                    >
                      <LogOut className="w-4 h-4" />
                      Sign Out
                    </button>
                  </div>
                )}
              </div>
            </div>
          </div>
        </header>

        {/* Page content */}
        <main className="p-4 sm:p-6 lg:p-8">
          <Outlet />
        </main>
      </div>
    </div>
  );
}
