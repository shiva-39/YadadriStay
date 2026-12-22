import { Link, NavLink, useLocation, useNavigate, Outlet } from 'react-router-dom'
import { useState, useEffect } from 'react'
import {
  MapPin, LogIn, User, LogOut, Heart, Bell,
  Menu, X, ChevronDown, Settings, Home as HomeIcon, CalendarDays
} from 'lucide-react'
import { useAuth } from '../context/AuthContext'
import { notificationsAPI } from '../services/api'
import { useRealtime } from '../services/sync'

const formatNotificationTime = (value) => {
  if (!value) return ''
  const date = new Date(value)
  if (Number.isNaN(date.getTime())) return ''
  return date.toLocaleString('en-IN', { day: 'numeric', month: 'short', hour: 'numeric', minute: '2-digit' })
}

function LogoMark({ className = 'w-10 h-10' }) {
  return (
    <span className={`inline-flex items-center justify-center rounded-full bg-primary text-white shadow-[0_8px_20px_-10px_rgba(45,73,59,0.8)] ${className}`}>
      <svg viewBox="0 0 32 32" className="w-3/5 h-3/5" fill="none" aria-hidden="true">
        <path d="M16 4l2.4 3.2h-4.8L16 4z" fill="#FF7F50" />
        <path d="M16 7.2c-3 2.4-4.6 5.4-4.6 8.8h9.2c0-3.4-1.6-6.4-4.6-8.8z" fill="currentColor" />
        <rect x="9" y="16" width="14" height="2.6" rx="1" fill="currentColor" />
        <path d="M7 18.6h18l1.4 5.4H5.6L7 18.6z" fill="currentColor" />
        <rect x="14" y="21" width="4" height="8" rx="2" fill="#FF7F50" />
      </svg>
    </span>
  )
}

export default function Layout() {
  const { user, logout, isAuthenticated } = useAuth()
  const location = useLocation()
  const navigate = useNavigate()
  const [mobileMenuOpen, setMobileMenuOpen] = useState(false)
  const [profileDropdownOpen, setProfileDropdownOpen] = useState(false)
  const [searchDates, setSearchDates] = useState({ checkIn: '', checkOut: '' })

  const handleSearch = (e) => {
    e.preventDefault()
    if (!searchDates.checkIn || !searchDates.checkOut) {
      return
    }
    setMobileMenuOpen(false)
    navigate(`/search?checkIn=${searchDates.checkIn}&checkOut=${searchDates.checkOut}`)
  }

  const navLinkClass = ({ isActive }) =>
    `inline-flex items-center gap-2 rounded-full px-5 py-2.5 text-sm font-semibold transition-all duration-200 ${
      isActive
        ? 'bg-primary text-white shadow-[0_10px_24px_-14px_rgba(45,73,59,0.75)]'
        : 'text-primary/75 hover:bg-white/70 hover:text-primary'
    }`

  return (
    <div className="min-h-screen flex flex-col bg-[#F3EADB]">
      <header className="bg-[#F3EADB]/90 backdrop-blur-xl border-b border-[#E4D5C0] sticky top-0 z-50">
        <nav className="container-custom" aria-label="Main navigation">
          <div className="grid grid-cols-[1fr_auto] md:grid-cols-[1fr_auto_1fr] items-center h-20 gap-4">
            <Link to="/" className="flex items-center gap-3 justify-self-start" aria-label="Yadadri Stay Home">
              <LogoMark />
              <span className="leading-none">
                <span className="block font-display text-2xl font-medium tracking-tight text-primary">Yadadri Stay</span>
                <span className="hidden sm:block text-[10px] font-bold uppercase tracking-[0.22em] text-accent mt-1">Temple stays</span>
              </span>
            </Link>

            <div className="hidden md:flex items-center justify-center gap-1">
              <NavLink to="/" end className={navLinkClass}>
                <HomeIcon className="w-4 h-4" aria-hidden="true" />
                Home
              </NavLink>
              <NavLink to="/search" className={navLinkClass}>
                <MapPin className="w-4 h-4" aria-hidden="true" />
                Near Temple
              </NavLink>
              {isAuthenticated && (
                <NavLink to="/bookings" className={navLinkClass}>
                  <CalendarDays className="w-4 h-4" aria-hidden="true" />
                  My Bookings
                </NavLink>
              )}
            </div>

            <div className="hidden md:flex items-center justify-end gap-2">
              {isAuthenticated && <NotificationBell />}
              <AuthSection
                isAuthenticated={isAuthenticated}
                user={user}
                profileDropdownOpen={profileDropdownOpen}
                setProfileDropdownOpen={setProfileDropdownOpen}
                logout={logout}
              />
            </div>

            <button
              onClick={() => setMobileMenuOpen(!mobileMenuOpen)}
              className="md:hidden justify-self-end p-2.5 rounded-full bg-[#FFFBF4] border border-[#E4D5C0] text-primary hover:bg-white"
              aria-expanded={mobileMenuOpen}
              aria-controls="mobile-menu"
              aria-label={mobileMenuOpen ? 'Close menu' : 'Open menu'}
            >
              {mobileMenuOpen ? <X className="w-5 h-5" /> : <Menu className="w-5 h-5" />}
            </button>
          </div>
        </nav>

        {mobileMenuOpen && (
          <MobileMenu
            searchDates={searchDates}
            setSearchDates={setSearchDates}
            handleSearch={handleSearch}
            isAuthenticated={isAuthenticated}
            logout={logout}
            setMobileMenuOpen={setMobileMenuOpen}
          />
        )}
      </header>

      <main className="flex-1">
        <Outlet />
      </main>

      <footer className="bg-[#20352B] text-[#F3EADB] pt-14 pb-10">
        <div className="container-custom">
          <div className="grid grid-cols-1 md:grid-cols-4 gap-10">
            <div>
              <Link to="/" className="flex items-center gap-3 mb-4">
                <LogoMark className="w-10 h-10 bg-[#F3EADB] text-[#20352B]" />
                <span className="font-display text-2xl font-medium">Yadadri Stay</span>
              </Link>
              <p className="text-[#F3EADB]/65 text-sm leading-relaxed max-w-xs">
                Comfortable stays near Yadadri Temple for pilgrims and tourists.
              </p>
            </div>
            <div>
              <h4 className="text-xs font-bold uppercase tracking-[0.2em] text-accent mb-4">Quick Links</h4>
              <ul className="space-y-2.5 text-sm">
                <li><Link to="/search" className="text-[#F3EADB]/75 hover:text-white transition-colors">Search Lodges</Link></li>
                <li><Link to="/login" className="text-[#F3EADB]/75 hover:text-white transition-colors">Login</Link></li>
                <li><Link to="/register" className="text-[#F3EADB]/75 hover:text-white transition-colors">Sign Up</Link></li>
              </ul>
            </div>
            <div>
              <h4 className="text-xs font-bold uppercase tracking-[0.2em] text-accent mb-4">Support</h4>
              <ul className="space-y-2.5 text-sm">
                <li><a href="#" className="text-[#F3EADB]/75 hover:text-white transition-colors">Help Center</a></li>
                <li><a href="#" className="text-[#F3EADB]/75 hover:text-white transition-colors">Contact Us</a></li>
                <li><a href="#" className="text-[#F3EADB]/75 hover:text-white transition-colors">FAQ</a></li>
              </ul>
            </div>
            <div>
              <h4 className="text-xs font-bold uppercase tracking-[0.2em] text-accent mb-4">Contact</h4>
              <ul className="space-y-2.5 text-sm text-[#F3EADB]/75">
                <li>+91 98765 43210</li>
                <li>support@yadadristay.com</li>
                <li>Yadadri, Telangana</li>
              </ul>
            </div>
          </div>
          <div className="border-t border-[#F3EADB]/15 mt-10 pt-6 flex flex-col sm:flex-row items-center justify-between gap-3 text-xs text-[#F3EADB]/55">
            <span>© 2026 Yadadri Stay. All rights reserved.</span>
            <span>Made for pilgrims, with care.</span>
          </div>
        </div>
      </footer>
    </div>
  )
}

function AuthSection({ isAuthenticated, user, profileDropdownOpen, setProfileDropdownOpen, logout }) {
  if (isAuthenticated) {
    return (
      <div className="relative profile-dropdown">
        <button
          onClick={() => setProfileDropdownOpen(!profileDropdownOpen)}
          className="flex items-center gap-2 rounded-full bg-[#FFFBF4] border border-[#E4D5C0] pl-2 pr-3 py-1.5 hover:border-primary/40 transition-colors"
          aria-expanded={profileDropdownOpen}
          aria-haspopup="true"
          aria-label="User menu"
        >
          <div className="w-8 h-8 rounded-full bg-primary flex items-center justify-center text-white font-bold text-sm">
            {user?.fullName?.charAt(0)?.toUpperCase() || 'U'}
          </div>
          <span className="hidden lg:block text-sm font-semibold text-primary max-w-[110px] truncate">
            {user?.fullName?.split(' ')[0] || 'Account'}
          </span>
          <ChevronDown className="w-4 h-4 text-primary/60" aria-hidden="true" />
        </button>

        {profileDropdownOpen && (
          <div className="absolute right-0 mt-3 w-56 bg-[#FFFBF4] rounded-[22px] shadow-[0_24px_60px_-24px_rgba(45,73,59,0.45)] border border-[#E6D8C4] p-2 z-50">
            <div className="px-3 py-2.5 border-b border-[#EDE2D2] mb-1">
              <p className="font-semibold text-sm text-primary">{user?.fullName}</p>
              <p className="text-xs text-gray-500 mt-0.5">{user?.phone}</p>
            </div>
            <Link to="/profile" className="px-3 py-2.5 text-sm text-primary/80 hover:bg-primary-50 rounded-full flex items-center gap-2 transition-colors" onClick={() => setProfileDropdownOpen(false)}>
              <User className="w-4 h-4" aria-hidden="true" />
              My Profile
            </Link>
            <Link to="/bookings" className="px-3 py-2.5 text-sm text-primary/80 hover:bg-primary-50 rounded-full flex items-center gap-2 transition-colors" onClick={() => setProfileDropdownOpen(false)}>
              <Heart className="w-4 h-4" aria-hidden="true" />
              My Bookings
            </Link>
            <Link to="/settings" className="px-3 py-2.5 text-sm text-primary/80 hover:bg-primary-50 rounded-full flex items-center gap-2 transition-colors" onClick={() => setProfileDropdownOpen(false)}>
              <Settings className="w-4 h-4" aria-hidden="true" />
              Settings
            </Link>
            <hr className="my-1.5 border-[#EDE2D2]" />
            <button onClick={logout} className="w-full text-left px-3 py-2.5 text-sm text-[#B4502F] hover:bg-[#FFF1EA] rounded-full flex items-center gap-2 transition-colors">
              <LogOut className="w-4 h-4" aria-hidden="true" />
              Logout
            </button>
          </div>
        )}
      </div>
    )
  }

  return (
    <div className="flex items-center gap-2">
      <Link to="/login" className="inline-flex items-center gap-1.5 rounded-full px-4 py-2.5 text-sm font-semibold text-primary hover:bg-white/70 transition-colors">
        <LogIn className="w-4 h-4" aria-hidden="true" />
        Login
      </Link>
      <Link to="/register" className="inline-flex items-center gap-2 rounded-full bg-accent px-5 py-2.5 text-sm font-bold text-primary shadow-[0_12px_26px_-14px_rgba(255,127,80,0.9)] hover:bg-accent-light transition-colors">
        Sign Up
        <span aria-hidden="true">→</span>
      </Link>
    </div>
  )
}

function MobileMenu({ searchDates, setSearchDates, handleSearch, isAuthenticated, logout, setMobileMenuOpen }) {
  const linkClass = 'block px-4 py-3 text-primary font-semibold hover:bg-white/70 rounded-full transition-colors'
  return (
    <div id="mobile-menu" className="md:hidden bg-[#F3EADB] border-t border-[#E4D5C0] max-h-[calc(100vh-5rem)] overflow-y-auto">
      <div className="container-custom py-4">
        <form onSubmit={handleSearch} className="grid grid-cols-2 gap-2 mb-4" role="search">
          <div>
            <label htmlFor="mobile-checkIn" className="sr-only">Check-in date</label>
            <input
              id="mobile-checkIn"
              type="date"
              value={searchDates.checkIn}
              onChange={(e) => setSearchDates(prev => ({ ...prev, checkIn: e.target.value }))}
              min={new Date().toISOString().split('T')[0]}
              className="input-field text-sm"
              required
            />
          </div>
          <div>
            <label htmlFor="mobile-checkOut" className="sr-only">Check-out date</label>
            <input
              id="mobile-checkOut"
              type="date"
              value={searchDates.checkOut}
              onChange={(e) => setSearchDates(prev => ({ ...prev, checkOut: e.target.value }))}
              min={searchDates.checkIn || new Date().toISOString().split('T')[0]}
              className="input-field text-sm"
              required
            />
          </div>
          <button type="submit" className="btn-primary col-span-2 py-3">
            Search stays
          </button>
        </form>
        <div className="space-y-1">
          <Link to="/" className={linkClass} onClick={() => setMobileMenuOpen(false)}>
            Home
          </Link>
          <Link to="/search" className={linkClass} onClick={() => setMobileMenuOpen(false)}>
            Near Temple
          </Link>
          {isAuthenticated ? (
            <AuthenticatedMobileMenu logout={logout} setMobileMenuOpen={setMobileMenuOpen} />
          ) : (
            <UnauthenticatedMobileMenu setMobileMenuOpen={setMobileMenuOpen} />
          )}
        </div>
      </div>
    </div>
  )
}

function NotificationBell() {
  const [notificationsOpen, setNotificationsOpen] = useState(false)
  const [notifications, setNotifications] = useState([])
  const [unreadCount, setUnreadCount] = useState(0)

  const loadNotifications = async () => {
    try {
      const response = await notificationsAPI.getAll({ limit: 10 })
      setNotifications(response.data.data?.notifications || [])
      setUnreadCount(response.data.data?.unreadCount || 0)
    } catch (error) {
      // Keep the last known list when a refresh fails.
    }
  }

  useEffect(() => {
    loadNotifications()
  }, [])

  useRealtime(loadNotifications)

  const handleMarkAllRead = async () => {
    try {
      await notificationsAPI.markAllRead()
      setNotifications((prev) => prev.map((item) => ({ ...item, isRead: true })))
      setUnreadCount(0)
    } catch (error) {
      // Ignore and let the next refresh retry.
    }
  }

  return (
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
  )
}

function MobileNotifications() {
  const [showNotifications, setShowNotifications] = useState(false)
  const [notifications, setNotifications] = useState([])
  const [unreadCount, setUnreadCount] = useState(0)

  const loadNotifications = async () => {
    try {
      const response = await notificationsAPI.getAll({ limit: 10 })
      setNotifications(response.data.data?.notifications || [])
      setUnreadCount(response.data.data?.unreadCount || 0)
    } catch (error) {
      // Keep the last known list when a refresh fails.
    }
  }

  useEffect(() => {
    loadNotifications()
  }, [])

  useRealtime(loadNotifications)

  return (
    <div>
      <button
        onClick={() => setShowNotifications((open) => !open)}
        className="w-full flex items-center justify-between px-4 py-3 text-primary font-semibold hover:bg-white/70 rounded-full transition-colors"
      >
        <span className="flex items-center gap-2"><Bell className="w-4 h-4" /> Notifications</span>
        {unreadCount > 0 && (
          <span className="min-w-[20px] h-5 px-1.5 rounded-full bg-accent text-[10px] font-bold text-primary flex items-center justify-center">
            {unreadCount > 9 ? '9+' : unreadCount}
          </span>
        )}
      </button>
      {showNotifications && (
        <div className="mx-2 mb-2 rounded-[18px] bg-[#FFFBF4] border border-[#E6D8C4] overflow-hidden">
          {notifications.length === 0 ? (
            <p className="px-4 py-4 text-sm text-gray-500">No notifications yet</p>
          ) : (
            notifications.map((item) => (
              <div key={item._id} className="px-4 py-3 border-b border-[#F1E7D8] last:border-b-0">
                <p className={`text-sm text-primary ${item.isRead ? 'font-medium' : 'font-bold'}`}>{item.title}</p>
                <p className="text-xs text-gray-600 mt-1 leading-5">{item.message}</p>
                <p className="text-[10px] text-gray-400 mt-1">{formatNotificationTime(item.createdAt)}</p>
              </div>
            ))
          )}
        </div>
      )}
    </div>
  )
}

function AuthenticatedMobileMenu({ logout, setMobileMenuOpen }) {
  const linkClass = 'block px-4 py-3 text-primary font-semibold hover:bg-white/70 rounded-full transition-colors'
  return (
    <div className="space-y-1">
      <MobileNotifications />
      <Link to="/bookings" className={linkClass} onClick={() => setMobileMenuOpen(false)}>
        My Bookings
      </Link>
      <Link to="/profile" className={linkClass} onClick={() => setMobileMenuOpen(false)}>
        My Profile
      </Link>
      <Link to="/settings" className={linkClass} onClick={() => setMobileMenuOpen(false)}>
        Settings
      </Link>
      <button onClick={() => { logout(); setMobileMenuOpen(false); }} className="w-full text-left px-4 py-3 text-[#B4502F] font-semibold hover:bg-[#FFF1EA] rounded-full transition-colors">
        Logout
      </button>
    </div>
  )
}

function UnauthenticatedMobileMenu({ setMobileMenuOpen }) {
  return (
    <div className="grid grid-cols-2 gap-2 pt-2">
      <Link to="/login" className="btn-outline py-3 text-sm text-center" onClick={() => setMobileMenuOpen(false)}>
        Login
      </Link>
      <Link to="/register" className="btn-accent py-3 text-sm text-center" onClick={() => setMobileMenuOpen(false)}>
        Sign Up
      </Link>
    </div>
  )
}
