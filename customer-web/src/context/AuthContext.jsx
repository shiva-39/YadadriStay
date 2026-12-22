import { createContext, useContext, useState, useEffect, useCallback } from 'react'
import { authAPI } from '../services/api'

const AuthContext = createContext(null)

export function AuthProvider({ children }) {
  const [user, setUser] = useState(null)
  const [token, setToken] = useState(() => localStorage.getItem('token'))
  const [loading, setLoading] = useState(true)

  useEffect(() => {
    const initAuth = async () => {
      const storedToken = localStorage.getItem('token')
      const storedUser = localStorage.getItem('user')
      
      if (storedToken && storedUser) {
        try {
          setUser(JSON.parse(storedUser))
        } catch {
          localStorage.removeItem('token')
          localStorage.removeItem('user')
        }
      }
      setLoading(false)
    }
    initAuth()
  }, [])

  // Step 1: send a 6 digit OTP. purpose is 'login' or 'register'.
  const requestOtp = useCallback(async (phone, purpose = 'login') => {
    const response = await authAPI.requestOtp({ phone, purpose })
    return response.data.data
  }, [])

  // Step 2: check the OTP and open the customer session.
  const login = useCallback(async (phone, code) => {
    const response = await authAPI.verifyOtp({ phone, code, purpose: 'login' })
    const { user, accessToken, refreshToken } = response.data.data
    
    localStorage.setItem('token', accessToken)
    localStorage.setItem('refreshToken', refreshToken)
    localStorage.setItem('user', JSON.stringify(user))
    
    setToken(accessToken)
    setUser(user)
    return response.data
  }, [])

  // Sign up with full name, phone and OTP. No password is needed.
  const register = useCallback(async ({ fullName, phone, code }) => {
    const response = await authAPI.verifyOtp({ fullName, phone, code, purpose: 'register' })
    const { user, accessToken, refreshToken } = response.data.data
    
    localStorage.setItem('token', accessToken)
    localStorage.setItem('refreshToken', refreshToken)
    localStorage.setItem('user', JSON.stringify(user))
    
    setToken(accessToken)
    setUser(user)
    return response.data
  }, [])

  const logout = useCallback(() => {
    localStorage.removeItem('token')
    localStorage.removeItem('refreshToken')
    localStorage.removeItem('user')
    setToken(null)
    setUser(null)
  }, [])

  const updateProfile = useCallback(async (data) => {
    const response = await authAPI.updateProfile(data)
    const updatedUser = response.data.data?.user || response.data.data
    localStorage.setItem('user', JSON.stringify(updatedUser))
    setUser(updatedUser)
    return response.data
  }, [])

  const value = {
    user,
    token,
    loading,
    requestOtp,
    login,
    register,
    logout,
    updateProfile,
    isAuthenticated: !!token && !!user,
  }

  return (
    <AuthContext.Provider value={value}>
      {children}
    </AuthContext.Provider>
  )
}

export function useAuth() {
  const context = useContext(AuthContext)
  if (!context) {
    throw new Error('useAuth must be used within AuthProvider')
  }
  return context
}
