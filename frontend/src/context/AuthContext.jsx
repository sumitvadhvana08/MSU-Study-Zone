import React, { createContext, useContext, useState, useEffect } from 'react';
import { request, clearCatalogCache } from '../api/client';

const AuthContext = createContext(null);

export function AuthProvider({ children }) {
  const [user, setUser] = useState(null);
  const [loading, setLoading] = useState(true);

  // Check active session on initial page load
  useEffect(() => {
    checkCurrentUser();
  }, []);

  async function checkCurrentUser() {
    try {
      const res = await request('/api/auth/me');
      if (res && res.data) {
        setUser(res.data);
      } else {
        setUser(null);
      }
    } catch (err) {
      setUser(null);
    } finally {
      setLoading(false);
    }
  }

  async function login(email, password) {
    const res = await request('/api/auth/login', {
      method: 'POST',
      body: JSON.stringify({ email, password }),
    });
    if (res && res.data) {
      clearCatalogCache();
      setUser(res.data);
      return res.data;
    }
    throw new Error('Authentication failed');
  }

  async function googleLogin(credential, branchId = null, semesterId = null) {
    const res = await request('/api/auth/google', {
      method: 'POST',
      body: JSON.stringify({ credential, branchId, semesterId }),
    });
    if (res && res.data) {
      clearCatalogCache();
      setUser(res.data);
      return res.data;
    }
    throw new Error('Google authentication failed');
  }

  async function register(studentData) {
    const res = await request('/api/auth/register', {
      method: 'POST',
      body: JSON.stringify(studentData),
    });
    return res;
  }

  async function logout() {
    try {
      await request('/api/auth/logout', { method: 'POST' });
    } finally {
      clearCatalogCache();
      setUser(null);
    }
  }

  return (
    <AuthContext.Provider
      value={{
        user,
        loading,
        login,
        googleLogin,
        register,
        logout,
        refreshUser: checkCurrentUser,
        isAuthenticated: !!user,
        isAdmin: user?.role === 'ADMIN',
        isStudent: user?.role === 'STUDENT',
      }}
    >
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
