import api from './api';

export const walletService = {
  getMyWallet: async () => {
    const response = await api.get('/api/wallets/my');
    return response.data;
  },

  createWallet: async (currency = 'INR') => {
    const response = await api.post('/api/wallets', { currency });
    return response.data;
  },

  getBalance: async (walletId) => {
    const response = await api.get(`/api/wallets/${walletId}/balance`);
    return response.data;
  },

  deposit: async (walletId, amount, description = 'Funds Deposit') => {
    const response = await api.post(`/api/wallets/${walletId}/deposit`, {
      amount: parseFloat(amount),
      description
    });
    return response.data;
  },

  withdraw: async (walletId, amount, description = 'Funds Withdrawal') => {
    const response = await api.post(`/api/wallets/${walletId}/withdraw`, {
      amount: parseFloat(amount),
      description
    });
    return response.data;
  },

  getAllWallets: async () => {
    const response = await api.get('/api/wallets/all');
    return response.data;
  }
};
