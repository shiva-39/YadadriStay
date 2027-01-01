import { useState, useEffect } from 'react'
import { Link } from 'react-router-dom'
import {
  Search, MapPin, Calendar, Heart, Star, Shield, Truck,
  Wifi, Utensils, Bed, Waves, ArrowRight, Sparkles, Clock
} from 'lucide-react'
import { lodgesAPI } from '../services/api'
import { useRealtime } from '../services/sync'
import toast from 'react-hot-toast'

function TempleIllustration() {
  return (
    <svg viewBox="0 0 520 520" className="w-full h-full" role="img" aria-label="Illustration of Yadadri temple and a nearby lodge">
      <defs>
        <linearGradient id="sky" x1="0" y1="0" x2="1" y2="1">
          <stop offset="0%" stopColor="#2D493B" />
          <stop offset="100%" stopColor="#20352B" />
        </linearGradient>
        <linearGradient id="sun" x1="0" y1="0" x2="1" y2="1">
          <stop offset="0%" stopColor="#FFB18D" />
          <stop offset="100%" stopColor="#FF7F50" />
        </linearGradient>
        <linearGradient id="temple" x1="0" y1="0" x2="0" y2="1">
          <stop offset="0%" stopColor="#FFF7EA" />
          <stop offset="100%" stopColor="#EDDCC2" />
        </linearGradient>
        <linearGradient id="hill" x1="0" y1="0" x2="0" y2="1">
          <stop offset="0%" stopColor="#3F6150" />
          <stop offset="100%" stopColor="#2A4638" />
        </linearGradient>
        <radialGradient id="glow" cx="50%" cy="50%" r="50%">
          <stop offset="0%" stopColor="#FF7F50" stopOpacity="0.55" />
          <stop offset="100%" stopColor="#FF7F50" stopOpacity="0" />
        </radialGradient>
      </defs>

      <rect width="520" height="520" fill="url(#sky)" />
      <circle cx="350" cy="150" r="160" fill="url(#glow)" />
      <circle cx="350" cy="150" r="78" fill="url(#sun)" />
      <circle cx="350" cy="150" r="104" fill="none" stroke="#FF7F50" strokeOpacity="0.35" strokeWidth="1.5" strokeDasharray="4 8" />

      {/* Soft stars */}
      <g fill="#F3EADB" opacity="0.65">
        <circle cx="70" cy="80" r="2" />
        <circle cx="135" cy="52" r="1.5" />
        <circle cx="235" cy="88" r="1.8" />
        <circle cx="458" cy="70" r="2" />
        <circle cx="410" cy="246" r="1.4" />
        <circle cx="58" cy="200" r="1.6" />
      </g>

      {/* Flock of birds */}
      <g stroke="#F3EADB" strokeOpacity="0.55" strokeWidth="2" fill="none" strokeLinecap="round">
        <path d="M270 118 q8 -8 16 0 q8 -8 16 0" />
        <path d="M312 92 q6 -6 12 0 q6 -6 12 0" />
        <path d="M232 152 q5 -5 10 0 q5 -5 10 0" />
      </g>

      {/* Hills */}
      <path d="M0 352 C80 310 150 318 230 342 C320 368 400 320 520 342 L520 520 L0 520 Z" fill="url(#hill)" />
      <path d="M0 392 C110 360 190 392 280 388 C370 384 430 360 520 382 L520 520 L0 520 Z" fill="#254032" />

      {/* Temple */}
      <g>
        {/* Kalash */}
        <path d="M176 176 L188 148 L200 176 Z" fill="#FF7F50" />
        <circle cx="188" cy="142" r="7" fill="#FF7F50" />
        <rect x="185" y="174" width="6" height="18" fill="#F3EADB" />

        {/* Upper tier */}
        <path d="M116 262 L188 204 L260 262 Z" fill="url(#temple)" />
        <path d="M138 262 L188 220 L238 262 Z" fill="#20352B" opacity="0.12" />
        <rect x="122" y="258" width="132" height="24" rx="6" fill="url(#temple)" />

        {/* Middle tier */}
        <path d="M92 324 L188 250 L284 324 Z" fill="url(#temple)" />
        <path d="M120 324 L188 268 L256 324 Z" fill="#FF7F50" opacity="0.14" />
        <rect x="98" y="320" width="180" height="30" rx="8" fill="url(#temple)" />

        {/* Lower tier */}
        <rect x="104" y="348" width="168" height="96" rx="8" fill="url(#temple)" />
        <rect x="104" y="348" width="168" height="12" rx="4" fill="#E3CFB3" />

        {/* Pillars */}
        <g fill="#D9C3A4">
          <rect x="118" y="368" width="9" height="72" rx="3" />
          <rect x="142" y="368" width="9" height="72" rx="3" />
          <rect x="225" y="368" width="9" height="72" rx="3" />
          <rect x="249" y="368" width="9" height="72" rx="3" />
        </g>

        {/* Doorway */}
        <path d="M164 444 L164 388 Q164 360 188 360 Q212 360 212 388 L212 444 Z" fill="#2D493B" />
        <path d="M172 444 L172 390 Q172 368 188 368 Q204 368 204 390 L204 444 Z" fill="#FF7F50" />
        <circle cx="196" cy="404" r="3" fill="#FFF7EA" />

        {/* Steps */}
        <rect x="86" y="444" width="204" height="12" rx="4" fill="#EADCC6" />
        <rect x="72" y="456" width="232" height="12" rx="4" fill="#DCCBB1" />
      </g>

      {/* Lodge building on the right */}
      <g transform="translate(320 300)">
        <rect x="24" y="58" width="126" height="128" rx="12" fill="#FFFBF4" />
        <path d="M10 64 L87 14 L164 64 Z" fill="#FF7F50" />
        <rect x="16" y="58" width="142" height="12" rx="6" fill="#E8663B" />
        <g fill="#2D493B">
          <rect x="42" y="88" width="24" height="24" rx="5" />
          <rect x="76" y="88" width="24" height="24" rx="5" />
          <rect x="110" y="88" width="24" height="24" rx="5" />
        </g>
        <g fill="#FFD8C3">
          <rect x="46" y="92" width="7" height="7" rx="2" />
          <rect x="55" y="92" width="7" height="7" rx="2" />
          <rect x="80" y="92" width="7" height="7" rx="2" />
          <rect x="89" y="92" width="7" height="7" rx="2" />
          <rect x="114" y="92" width="7" height="7" rx="2" />
          <rect x="123" y="92" width="7" height="7" rx="2" />
        </g>
        <rect x="64" y="132" width="42" height="54" rx="8" fill="#2D493B" />
        <rect x="72" y="142" width="26" height="30" rx="4" fill="#FFC7AE" />
        <circle cx="99" cy="169" r="2.5" fill="#FF7F50" />
        <rect x="30" y="126" width="24" height="16" rx="4" fill="#E8D8C1" />
        <rect x="116" y="126" width="24" height="16" rx="4" fill="#E8D8C1" />
      </g>

      {/* Trees */}
      <g>
        <rect x="302" y="420" width="8" height="42" rx="4" fill="#1D3026" />
        <circle cx="306" cy="404" r="30" fill="#3F6150" />
        <circle cx="288" cy="420" r="20" fill="#4A705B" />
        <circle cx="324" cy="422" r="18" fill="#355545" />

        <rect x="58" y="436" width="7" height="32" rx="3.5" fill="#1D3026" />
        <circle cx="61" cy="426" r="22" fill="#3F6150" />
        <circle cx="78" cy="438" r="15" fill="#4A705B" />
      </g>

      {/* Pathway */}
      <path d="M188 468 C190 486 176 500 168 520 L262 520 C240 500 216 488 212 468 Z" fill="#EADCC6" opacity="0.85" />
    </svg>
  )
}

export default function Home() {
  const [featuredLodges, setFeaturedLodges] = useState([])
  const [loading, setLoading] = useState(true)
  const [searchDates, setSearchDates] = useState({
    checkIn: '',
    checkOut: '',
  })

  const todayStr = new Date().toISOString().split('T')[0]

  useEffect(() => {
    loadFeaturedLodges()
    const tomorrow = new Date()
    tomorrow.setDate(tomorrow.getDate() + 1)
    const dayAfter = new Date(tomorrow)
    dayAfter.setDate(dayAfter.getDate() + 1)
    setSearchDates({
      checkIn: tomorrow.toISOString().split('T')[0],
      checkOut: dayAfter.toISOString().split('T')[0],
    })
  }, [])

  const loadFeaturedLodges = async () => {
    try {
      const response = await lodgesAPI.getFeatured()
      let list = response.data.data?.lodges || []
      if (list.length === 0) {
        const fallback = await lodgesAPI.search({ limit: 6, sort: 'rating' })
        list = fallback.data.data?.lodges || []
      }
      setFeaturedLodges(list)
    } catch (error) {
      console.error('Failed to load featured lodges:', error)
    } finally {
      setLoading(false)
    }
  }

  useRealtime(loadFeaturedLodges, { entities: ['lodge', 'room_category', 'settings'] })

  const handleSearch = (e) => {
    e.preventDefault()
    if (!searchDates.checkIn || !searchDates.checkOut) {
      toast.error('Please select check-in and check-out dates')
      return
    }
    window.location.href = `/search?checkIn=${searchDates.checkIn}&checkOut=${searchDates.checkOut}`
  }

  const amenities = [
    { icon: Wifi, label: 'Free WiFi' },
    { icon: Utensils, label: 'Restaurant' },
    { icon: Waves, label: 'Hot Water' },
    { icon: Bed, label: 'Comfortable Beds' },
    { icon: Shield, label: '24/7 Security' },
    { icon: Truck, label: 'Pickup Service' },
  ]

  const socialAvatars = [
    { initial: 'R', className: 'bg-[#2D493B] text-[#F3EADB]' },
    { initial: 'S', className: 'bg-[#FF7F50] text-[#20352B]' },
    { initial: 'A', className: 'bg-[#E9D6BC] text-[#2D493B]' },
    { initial: 'M', className: 'bg-[#9EBC9F] text-[#20352B]' },
  ]

  return (
    <div className="min-h-screen bg-[#F3EADB] overflow-x-hidden">
      {/* Hero */}
      <section className="relative overflow-hidden">
        {/* Oversized serif display word layered behind the visual */}
        <div className="pointer-events-none select-none absolute inset-x-0 top-2 sm:top-6 flex justify-center overflow-hidden" aria-hidden="true">
          <span className="font-display font-light leading-none tracking-[-0.06em] text-[24vw] text-primary/[0.055] whitespace-nowrap">
            YADADRI
          </span>
        </div>
        <div
          className="pointer-events-none absolute -left-24 top-40 w-72 h-72 rounded-full bg-accent/15 blur-3xl"
          aria-hidden="true"
        />

        <div className="relative container-custom pt-10 pb-10 lg:pt-16 lg:pb-14">
          <div className="grid lg:grid-cols-12 gap-12 lg:gap-8 items-center">
            {/* Left: headline and actions */}
            <div className="lg:col-span-6 relative z-10">
              <span className="inline-flex items-center gap-2 rounded-full border border-[#D9C8B1] bg-[#FFFBF4]/80 px-4 py-1.5 text-[11px] font-bold uppercase tracking-[0.2em] text-primary">
                <span className="w-1.5 h-1.5 rounded-full bg-accent" />
                Temple stays, made simple
              </span>

              <h1 className="mt-6 font-display text-[3.4rem] sm:text-7xl lg:text-[5.4rem] font-light leading-[0.95] tracking-[-0.04em] text-primary">
                Stay close to the{' '}
                <span className="italic text-accent">sacred temple.</span>
              </h1>

              <p className="mt-6 max-w-lg text-base sm:text-lg leading-relaxed text-[#586459]">
                Find verified, comfortable lodges near Yadadri Lakshmi Narasimha Swamy Temple.
                Clear prices, secure Razorpay payments and help whenever you need it.
              </p>

              <div className="mt-8 flex flex-wrap items-center gap-3">
                <Link to="/search" className="btn-primary px-7 py-4 text-base">
                  Find a stay
                  <ArrowRight className="w-4 h-4" aria-hidden="true" />
                </Link>
                <a href="#featured" className="btn-outline px-7 py-4 text-base">
                  Explore lodges
                </a>
              </div>

              {/* Date search */}
              <form
                onSubmit={handleSearch}
                className="mt-9 max-w-xl rounded-[30px] sm:rounded-full bg-[#FFFBF4] border border-[#E6D8C4] p-2 shadow-[0_24px_60px_-30px_rgba(45,73,59,0.45)]"
                aria-label="Search lodges by date"
              >
                <div className="flex flex-col sm:flex-row sm:items-center gap-2">
                  <div className="flex-1 flex items-center gap-2 px-4 py-2.5">
                    <Calendar className="w-4 h-4 text-accent flex-shrink-0" aria-hidden="true" />
                    <div className="min-w-0 flex-1">
                      <label htmlFor="home-checkIn" className="block text-[10px] font-bold uppercase tracking-[0.16em] text-primary/55">
                        Check-in
                      </label>
                      <input
                        id="home-checkIn"
                        type="date"
                        value={searchDates.checkIn}
                        onChange={(e) => setSearchDates((prev) => ({ ...prev, checkIn: e.target.value }))}
                        min={todayStr}
                        className="w-full bg-transparent text-sm font-semibold text-primary focus:outline-none"
                        required
                      />
                    </div>
                  </div>
                  <span className="hidden sm:block w-px h-8 bg-[#E6D8C4]" aria-hidden="true" />
                  <div className="flex-1 flex items-center gap-2 px-4 py-2.5">
                    <Calendar className="w-4 h-4 text-primary/45 flex-shrink-0" aria-hidden="true" />
                    <div className="min-w-0 flex-1">
                      <label htmlFor="home-checkOut" className="block text-[10px] font-bold uppercase tracking-[0.16em] text-primary/55">
                        Check-out
                      </label>
                      <input
                        id="home-checkOut"
                        type="date"
                        value={searchDates.checkOut}
                        onChange={(e) => setSearchDates((prev) => ({ ...prev, checkOut: e.target.value }))}
                        min={searchDates.checkIn || todayStr}
                        className="w-full bg-transparent text-sm font-semibold text-primary focus:outline-none"
                        required
                      />
                    </div>
                  </div>
                  <button type="submit" className="btn-primary sm:px-6 py-3.5 text-sm whitespace-nowrap">
                    <Search className="w-4 h-4" aria-hidden="true" />
                    Search
                  </button>
                </div>
              </form>
            </div>

            {/* Right: illustration and social proof */}
            <div className="lg:col-span-6 relative">
              <div className="relative mx-auto w-full max-w-[480px]">
                <div
                  className="absolute -inset-6 rounded-[56px] bg-accent/20 blur-2xl rotate-3"
                  aria-hidden="true"
                />
                <div className="relative rounded-[40px] overflow-hidden border border-[#3F6150] shadow-[0_40px_80px_-36px_rgba(32,53,43,0.65)] aspect-[1/1] bg-[#2D493B]">
                  <TempleIllustration />
                </div>

                {/* Floating tag */}
                <div className="absolute -left-2 sm:-left-6 top-8 rounded-full bg-[#FFFBF4] border border-[#E6D8C4] px-4 py-2 text-xs font-bold text-primary shadow-[0_16px_36px_-18px_rgba(32,53,43,0.5)] flex items-center gap-2">
                  <span className="w-6 h-6 rounded-full bg-primary text-white flex items-center justify-center">
                    <Shield className="w-3.5 h-3.5" aria-hidden="true" />
                  </span>
                  Verified lodges
                </div>

                {/* Coral live chip */}
                <div className="absolute -right-1 sm:-right-5 bottom-8 rounded-full bg-accent text-primary px-4 py-2 text-xs font-bold shadow-[0_18px_36px_-16px_rgba(255,127,80,0.95)] flex items-center gap-2">
                  <span className="relative flex w-2 h-2">
                    <span className="absolute inline-flex w-full h-full rounded-full bg-primary/40 animate-ping" />
                    <span className="relative inline-flex w-2 h-2 rounded-full bg-primary" />
                  </span>
                  Live availability
                </div>
              </div>

              {/* Overlapping avatars and active count pill */}
              <div className="mt-7 flex flex-wrap items-center justify-center lg:justify-start gap-4 lg:pl-6">
                <div className="flex -space-x-3" aria-hidden="true">
                  {socialAvatars.map((avatar) => (
                    <span
                      key={avatar.initial}
                      className={`w-10 h-10 rounded-full border-2 border-[#F3EADB] flex items-center justify-center text-sm font-bold ${avatar.className}`}
                    >
                      {avatar.initial}
                    </span>
                  ))}
                  <span className="w-10 h-10 rounded-full border-2 border-[#F3EADB] bg-[#FFFBF4] text-primary flex items-center justify-center text-sm font-bold">
                    +
                  </span>
                </div>
                <div className="inline-flex items-center gap-2 rounded-full bg-[#FFFBF4] border border-[#E6D8C4] px-4 py-2 text-xs sm:text-sm font-semibold text-primary shadow-[0_14px_32px_-22px_rgba(45,73,59,0.5)]">
                  <span className="w-2 h-2 rounded-full bg-accent" />
                  {loading
                    ? 'Loading stays near the temple'
                    : `${featuredLodges.length || 'Verified'} stay${featuredLodges.length === 1 ? '' : 's'} live now`}
                </div>
              </div>
            </div>
          </div>

          {/* Bento cards */}
          <div className="mt-14 lg:mt-16 grid md:grid-cols-3 gap-5">
            {/* Dark forest card */}
            <div className="relative overflow-hidden rounded-[32px] bg-[#2D493B] text-[#F3EADB] p-7 min-h-[230px] flex flex-col justify-between shadow-[0_28px_60px_-34px_rgba(32,53,43,0.8)]">
              <div className="absolute -right-10 -bottom-12 w-44 h-44 rounded-full border border-[#F3EADB]/10" aria-hidden="true" />
              <div className="absolute right-8 top-8 w-20 h-20 rounded-full bg-[#FF7F50]/20 blur-2xl" aria-hidden="true" />
              <div className="relative flex items-start justify-between gap-4">
                <div className="w-14 h-14 rounded-2xl bg-gradient-to-br from-[#FFB18D] to-[#FF7F50] flex items-center justify-center shadow-[inset_0_-6px_12px_rgba(154,63,34,0.3),0_14px_28px_-12px_rgba(255,127,80,0.9)]">
                  <MapPin className="w-7 h-7 text-[#20352B]" aria-hidden="true" />
                </div>
                <span className="rounded-full bg-white/10 border border-white/15 px-3 py-1 text-[10px] font-bold uppercase tracking-[0.18em] text-[#F3EADB]/80">
                  Near the temple
                </span>
              </div>
              <div className="relative mt-8">
                <h3 className="font-display text-3xl font-light leading-tight text-[#FFFBF4]">
                  Walk to darshan.
                </h3>
                <p className="mt-2 text-sm leading-relaxed text-[#F3EADB]/70">
                  Handpicked stays close to the temple gate, so your day starts with a short walk.
                </p>
              </div>
            </div>

            {/* Cream card with glowing coral visual */}
            <div className="relative overflow-hidden rounded-[32px] bg-[#FFFBF4] border border-[#E6D8C4] p-7 min-h-[230px] flex flex-col justify-between shadow-[0_28px_60px_-38px_rgba(45,73,59,0.45)]">
              <div className="relative flex items-start justify-between">
                <div className="relative w-16 h-16">
                  <span className="absolute inset-0 rounded-full bg-[#FF7F50] blur-xl opacity-70" aria-hidden="true" />
                  <span className="relative w-16 h-16 rounded-full bg-gradient-to-br from-[#FFC4A8] via-[#FF7F50] to-[#E8663B] flex items-center justify-center shadow-[inset_0_-8px_14px_rgba(154,63,34,0.35),inset_0_6px_10px_rgba(255,255,255,0.35),0_18px_30px_-12px_rgba(255,127,80,0.9)]">
                    <Calendar className="w-7 h-7 text-[#FFFBF4]" aria-hidden="true" />
                  </span>
                </div>
                <span className="rounded-full bg-[#F3EADB] border border-[#E6D8C4] px-3 py-1 text-[10px] font-bold uppercase tracking-[0.18em] text-primary/70">
                  Live rooms
                </span>
              </div>
              <div className="relative mt-8">
                <h3 className="font-display text-3xl font-light leading-tight text-primary">
                  Real availability.
                </h3>
                <p className="mt-2 text-sm leading-relaxed text-[#586459]">
                  Pick your dates and see rooms that are actually free. No surprises at check-in.
                </p>
              </div>
            </div>

            {/* Solid forest green metric card */}
            <div className="relative overflow-hidden rounded-[32px] bg-primary text-[#FFFBF4] p-7 min-h-[230px] flex flex-col justify-between shadow-[0_28px_60px_-34px_rgba(32,53,43,0.8)]">
              <div className="absolute -top-16 -right-16 w-48 h-48 rounded-full bg-[#FF7F50] blur-2xl opacity-30" aria-hidden="true" />
              <div className="relative flex items-start justify-between">
                <span className="inline-flex items-center gap-2 rounded-full bg-white/10 border border-white/15 px-3 py-1 text-[10px] font-bold uppercase tracking-[0.18em] text-[#F3EADB]/85">
                  <Sparkles className="w-3.5 h-3.5 text-accent" aria-hidden="true" />
                  Always here
                </span>
                <Clock className="w-6 h-6 text-accent" aria-hidden="true" />
              </div>
              <div className="relative mt-4">
                <p className="font-display text-6xl sm:text-7xl font-light leading-none tracking-[-0.04em]">
                  24<span className="text-accent">/</span>7
                </p>
                <p className="mt-3 text-sm leading-relaxed text-[#F3EADB]/75">
                  Support that stays awake. Call or message us any time before, during or after your stay.
                </p>
              </div>
            </div>
          </div>
        </div>
      </section>

      {/* Amenities */}
      <section className="py-16 lg:py-20 bg-[#FFFBF4]/65 border-y border-[#E8DBC8]">
        <div className="container-custom">
          <div className="text-center max-w-2xl mx-auto mb-10">
            <p className="text-[11px] font-bold uppercase tracking-[0.22em] text-accent">Everyday comfort</p>
            <h2 className="section-title mt-3">Everything you need for a peaceful stay</h2>
          </div>
          <div className="grid grid-cols-2 md:grid-cols-3 lg:grid-cols-6 gap-4">
            {amenities.map((amenity, index) => (
              <div
                key={index}
                className="group text-center p-6 bg-[#FFFBF4] border border-[#E6D8C4] rounded-[28px] hover:-translate-y-1 hover:border-primary/30 transition-all duration-300"
              >
                <div className="w-14 h-14 mx-auto mb-4 bg-primary/10 rounded-2xl flex items-center justify-center group-hover:bg-primary transition-colors">
                  <amenity.icon className="w-6 h-6 text-primary group-hover:text-[#FFFBF4] transition-colors" aria-hidden="true" />
                </div>
                <h3 className="font-sans text-sm font-semibold text-primary">{amenity.label}</h3>
              </div>
            ))}
          </div>
        </div>
      </section>

      {/* Featured Lodges */}
      <section id="featured" className="py-16 lg:py-24 bg-[#F3EADB]">
        <div className="container-custom">
          <div className="flex flex-col sm:flex-row sm:items-end justify-between gap-5 mb-10">
            <div>
              <p className="text-[11px] font-bold uppercase tracking-[0.22em] text-accent">Handpicked for pilgrims</p>
              <h2 className="page-title mt-3">
                Featured <span className="italic text-primary/70">lodges</span>
              </h2>
            </div>
            <Link to="/search" className="btn-outline self-start sm:self-auto">
              View all
              <ArrowRight className="w-4 h-4" aria-hidden="true" />
            </Link>
          </div>

          {loading ? (
            <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3 gap-6">
              {[1, 2, 3].map((i) => (
                <div key={i} className="card overflow-hidden">
                  <div className="skeleton h-52 w-full rounded-none" />
                  <div className="p-6 space-y-4">
                    <div className="skeleton h-6 w-3/4" />
                    <div className="skeleton h-4 w-1/2" />
                    <div className="skeleton h-4 w-1/3" />
                    <div className="skeleton h-10 w-full rounded-full" />
                  </div>
                </div>
              ))}
            </div>
          ) : featuredLodges.length === 0 ? (
            <div className="text-center py-14 rounded-[32px] bg-[#FFFBF4] border border-[#E6D8C4]">
              <p className="text-[#586459]">No featured lodges available at the moment.</p>
            </div>
          ) : (
            <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3 gap-6">
              {featuredLodges.slice(0, 6).map((lodge) => (
                <Link
                  to={`/lodge/${lodge._id}`}
                  key={lodge._id}
                  className="card overflow-hidden group flex flex-col"
                >
                  <div className="relative h-52 overflow-hidden">
                    {lodge.images?.[0]?.url ? (
                      <img
                        src={lodge.images[0].url}
                        alt={lodge.name}
                        className="w-full h-full object-cover group-hover:scale-105 transition-transform duration-500"
                        loading="lazy"
                      />
                    ) : (
                      <div className="w-full h-full bg-gradient-to-br from-primary/15 to-accent/25 flex items-center justify-center">
                        <span className="text-6xl" role="img" aria-label="Lodge">🏨</span>
                      </div>
                    )}
                    <div className="absolute top-4 left-4 bg-[#FFFBF4]/95 backdrop-blur-sm px-3 py-1.5 rounded-full text-xs font-semibold text-primary border border-white/60 shadow-sm">
                      {(lodge.address?.distanceFromTemple || lodge.distanceFromTemple)
                        ? `${lodge.address?.distanceFromTemple || lodge.distanceFromTemple} km from Temple`
                        : 'Near Temple'}
                    </div>
                  </div>
                  <div className="p-6 flex flex-col flex-1">
                    <h3 className="font-display text-2xl font-medium leading-tight text-primary group-hover:text-accent transition-colors mb-2">
                      {lodge.name}
                    </h3>
                    <p className="text-sm text-[#6F7468] mb-3 flex items-center gap-1.5">
                      <MapPin className="w-4 h-4 text-accent flex-shrink-0" aria-hidden="true" />
                      {lodge.address?.city}, {lodge.address?.state}
                    </p>
                    <div className="flex items-center gap-2 mb-5">
                      {(lodge.rating?.average || 0) > 0 ? (
                        <>
                          <Star className="w-4 h-4 fill-accent text-accent" aria-hidden="true" />
                          <span className="font-bold text-primary">{Number(lodge.rating.average).toFixed(1)}</span>
                          <span className="text-[#6F7468] text-sm">({lodge.rating?.count || 0} reviews)</span>
                        </>
                      ) : (
                        <span className="text-[#8A8D7E] text-sm">No reviews yet</span>
                      )}
                    </div>
                    <div className="mt-auto flex items-center justify-between gap-3 pt-4 border-t border-[#EDE2D2]">
                      <div>
                        <span className="font-display text-2xl font-medium text-primary">₹{lodge.pricing?.basePrice || lodge.basePrice || 0}</span>
                        <span className="text-[#6F7468] text-sm ml-1">/ night</span>
                      </div>
                      <span className="inline-flex items-center gap-1.5 rounded-full bg-primary px-4 py-2 text-xs font-semibold text-[#FFFBF4] group-hover:bg-accent group-hover:text-primary transition-colors">
                        Book now
                        <ArrowRight className="w-3.5 h-3.5" aria-hidden="true" />
                      </span>
                    </div>
                  </div>
                </Link>
              ))}
            </div>
          )}
        </div>
      </section>

      {/* Why Choose Us */}
      <section className="py-16 lg:py-24 bg-[#FFFBF4] border-y border-[#E8DBC8]">
        <div className="container-custom">
          <div className="text-center max-w-2xl mx-auto mb-12">
            <p className="text-[11px] font-bold uppercase tracking-[0.22em] text-accent">Peace of mind</p>
            <h2 className="page-title mt-3">Why choose Yadadri Stay?</h2>
          </div>
          <div className="grid grid-cols-1 md:grid-cols-3 gap-6">
            <div className="rounded-[32px] bg-[#F3EADB]/70 border border-[#E6D8C4] p-8 text-center">
              <div className="w-16 h-16 mx-auto mb-5 bg-primary rounded-2xl flex items-center justify-center shadow-[0_14px_28px_-16px_rgba(45,73,59,0.8)]">
                <Shield className="w-7 h-7 text-[#FFFBF4]" aria-hidden="true" />
              </div>
              <h3 className="font-display text-2xl font-medium text-primary mb-2">Verified properties</h3>
              <p className="text-[#586459] text-sm leading-relaxed">All lodges are personally verified for quality, safety and hygiene standards.</p>
            </div>
            <div className="rounded-[32px] bg-[#F3EADB]/70 border border-[#E6D8C4] p-8 text-center">
              <div className="w-16 h-16 mx-auto mb-5 bg-accent rounded-2xl flex items-center justify-center shadow-[0_14px_28px_-16px_rgba(255,127,80,0.9)]">
                <Heart className="w-7 h-7 text-[#20352B]" aria-hidden="true" />
              </div>
              <h3 className="font-display text-2xl font-medium text-primary mb-2">Secure payments</h3>
              <p className="text-[#586459] text-sm leading-relaxed">Secure advance payments through Razorpay. Your booking is confirmed automatically.</p>
            </div>
            <div className="rounded-[32px] bg-[#F3EADB]/70 border border-[#E6D8C4] p-8 text-center">
              <div className="w-16 h-16 mx-auto mb-5 bg-primary rounded-2xl flex items-center justify-center shadow-[0_14px_28px_-16px_rgba(45,73,59,0.8)]">
                <Truck className="w-7 h-7 text-[#FFFBF4]" aria-hidden="true" />
              </div>
              <h3 className="font-display text-2xl font-medium text-primary mb-2">24/7 support</h3>
              <p className="text-[#586459] text-sm leading-relaxed">Dedicated support for booking, payment and stay-related queries.</p>
            </div>
          </div>
        </div>
      </section>

      {/* CTA Section */}
      <section className="py-16 lg:py-20 bg-[#F3EADB]">
        <div className="container-custom">
          <div className="relative overflow-hidden rounded-[40px] bg-[#20352B] text-[#F3EADB] px-6 py-12 sm:p-12 lg:p-16 text-center shadow-[0_40px_80px_-42px_rgba(32,53,43,0.8)]">
            <div className="pointer-events-none select-none absolute inset-x-0 -top-3 flex justify-center overflow-hidden" aria-hidden="true">
              <span className="font-display font-light leading-none tracking-[-0.05em] text-[20vw] text-[#F3EADB]/[0.045] whitespace-nowrap">
                YADADRI
              </span>
            </div>
            <div className="pointer-events-none absolute -right-16 -bottom-20 w-72 h-72 rounded-full bg-[#FF7F50]/25 blur-3xl" aria-hidden="true" />
            <div className="pointer-events-none absolute -left-16 -top-16 w-56 h-56 rounded-full bg-[#FF7F50]/10 blur-3xl" aria-hidden="true" />

            <div className="relative">
              <span className="inline-flex items-center gap-2 rounded-full border border-[#F3EADB]/20 bg-white/5 px-4 py-1.5 text-[11px] font-bold uppercase tracking-[0.2em] text-[#FFA27A]">
                <Sparkles className="w-3.5 h-3.5" aria-hidden="true" />
                Plan your darshan
              </span>
              <h2 className="mt-5 font-display text-4xl sm:text-5xl lg:text-6xl font-light leading-[1.02] tracking-[-0.03em] text-[#FFFBF4]">
                Ready for your <span className="italic text-accent">pilgrimage?</span>
              </h2>
              <p className="mt-5 text-base sm:text-lg text-[#F3EADB]/70 mb-9 max-w-2xl mx-auto">
                Book your stay near Yadadri Temple today. Secure, comfortable and hassle-free.
              </p>
              <Link
                to="/search"
                className="inline-flex items-center justify-center gap-2 rounded-full bg-accent px-8 py-4 text-base font-bold text-[#20352B] hover:bg-accent-light transition-colors shadow-[0_18px_36px_-18px_rgba(255,127,80,0.95)]"
              >
                <Search className="w-5 h-5" aria-hidden="true" />
                Find your lodge
                <ArrowRight className="w-4 h-4" aria-hidden="true" />
              </Link>
            </div>
          </div>
        </div>
      </section>
    </div>
  )
}
