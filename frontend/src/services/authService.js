import api from './api';

export const authService = {
  login: async (email, password) => {
    // Backend LoginRequest uses 'identifier' field (accepts email or username)
    const response = await api.post('/api/auth/login', { identifier: email, password });
    return response.data;
  },

  register: async (userData) => {
    const response = await api.post('/api/auth/register', userData);
    return response.data;
  },

  getCurrentUser: async () => {
    const response = await api.get('/api/auth/me');
    return response.data;
  },

  getUserProfile: async () => {
    const response = await api.get('/api/users/profile');
    return response.data;
  },

  updateUserProfile: async (profileData) => {
    const response = await api.put('/api/users/profile', profileData);
    return response.data;
  },

  getAllUsers: async () => {
    const response = await api.get('/api/users/all');
    return response.data;
  }
};
