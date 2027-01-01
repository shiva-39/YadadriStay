import { createContext, useContext, useState, useEffect, useCallback } from 'react';
import api from '../services/api';

const AuthContext = createContext(null);

export function AuthProvider({ children }) {
  const [user, setUser] = useState(null);
  const [loading, setLoading] = useState(true);

  const loadUser = useCallback(async () => {
    const token = localStorage.getItem('token');
    if (token) {
      try {
        const response = await api.get('/auth/me');
        setUser(response.data.data.user);
      } catch (error) {
        localStorage.removeItem('token');
        localStorage.removeItem('refreshToken');
        setUser(null);
      }
    }
    setLoading(false);
  }, []);

  useEffect(() => {
    loadUser();
  }, [loadUser]);

  // Step 1: send a 6 digit OTP to the owner mobile number.
  const requestOtp = async (phone) => {
    const response = await api.post('/auth/otp/request', { phone, purpose: 'login', role: 'lodge_owner' });
    return response.data.data;
  };

  // Sign up: send an OTP for a new lodge owner account.
  const requestRegisterOtp = async (phone) => {
    const response = await api.post('/auth/otp/request', { phone, purpose: 'register', role: 'lodge_owner' });
    return response.data.data;
  };

  // Sign up: verify the OTP and create the lodge owner account (waits for admin approval).
  const verifyRegisterOtp = async (phone, code, fullName) => {
    const response = await api.post('/auth/otp/verify', {
      phone,
      code,
      fullName,
      purpose: 'register',
      role: 'lodge_owner',
    });
    return response.data.data;
  };

  // Step 2: check the OTP and open the owner session.
  const verifyOtp = async (phone, code) => {
    const response = await api.post('/auth/otp/verify', { phone, code, purpose: 'login', role: 'lodge_owner' });
    const { user: userData, accessToken, token, refreshToken } = response.data.data;
    const authToken = accessToken || token;

    localStorage.setItem('token', authToken);
    localStorage.setItem('refreshToken', refreshToken);
    api.defaults.headers.common['Authorization'] = `Bearer ${authToken}`;

    setUser(userData);
    return response.data;
  };

  const logout = () => {
    localStorage.removeItem('token');
    localStorage.removeItem('refreshToken');
    delete api.defaults.headers.common['Authorization'];
    setUser(null);
  };

  const updateUser = (userData) => {
    setUser(prev => ({ ...prev, ...userData }));
  };

  const value = {
    user,
    loading,
    requestOtp,
    requestRegisterOtp,
    verifyRegisterOtp,
    verifyOtp,
    logout,
    updateUser,
    isAuthenticated: !!user,
  };

  return (
    <AuthContext.Provider value={value}>
      {children}
    </AuthContext.Provider>
  );
}

export function useAuth() {
  const context = useContext(AuthContext);
  if (!context) {
    throw new Error('useAuth must be used within an AuthProvider');
  }
  return context;
}
