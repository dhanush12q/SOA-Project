import React, { createContext, useContext, useState, useEffect } from 'react';
import { authService } from '../services/authService';

const AuthContext = createContext(null);

export const AuthProvider = ({ children }) => {
  const [user, setUser] = useState(() => {
    const savedUser = localStorage.getItem('wallet_user_info');
    return savedUser ? JSON.parse(savedUser) : null;
  });
  const [token, setToken] = useState(() => localStorage.getItem('wallet_auth_token'));
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    if (token) {
      // Validate or sync current user
      authService.getCurrentUser()
        .then(userData => {
          setUser(userData);
          localStorage.setItem('wallet_user_info', JSON.stringify(userData));
        })
        .catch(() => {
          // Token invalid or expired
          logout();
        })
        .finally(() => setLoading(false));
    } else {
      setLoading(false);
    }
  }, [token]);

  const login = async (email, password) => {
    const response = await authService.login(email, password);
    const { accessToken, user: userInfo } = response;
    localStorage.setItem('wallet_auth_token', accessToken);
    localStorage.setItem('wallet_user_info', JSON.stringify(userInfo));
    setToken(accessToken);
    setUser(userInfo);
    return userInfo;
  };

  const register = async (userData) => {
    const response = await authService.register(userData);
    const { accessToken, user: userInfo } = response;
    if (accessToken && userInfo) {
      localStorage.setItem('wallet_auth_token', accessToken);
      localStorage.setItem('wallet_user_info', JSON.stringify(userInfo));
      setToken(accessToken);
      setUser(userInfo);
    }
    return response;
  };

  const logout = () => {
    localStorage.removeItem('wallet_auth_token');
    localStorage.removeItem('wallet_user_info');
    setToken(null);
    setUser(null);
  };

  const isAdmin = user?.role === 'ROLE_ADMIN' || user?.role === 'ADMIN';

  return (
    <AuthContext.Provider
      value={{
        user,
        token,
        loading,
        isAuthenticated: !!token && !!user,
        isAdmin,
        login,
        register,
        logout,
        setUser
      }}
    >
      {children}
    </AuthContext.Provider>
  );
};

export const useAuth = () => {
  const context = useContext(AuthContext);
  if (!context) {
    throw new Error('useAuth must be used within an AuthProvider');
  }
  return context;
};
