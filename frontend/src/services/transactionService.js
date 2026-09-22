import api from './api';

export const transactionService = {
  transfer: async (transferData, idempotencyKey) => {
    const headers = {};
    if (idempotencyKey) {
      headers['Idempotency-Key'] = idempotencyKey;
    }
    const response = await api.post('/api/transactions/transfer', transferData, { headers });
    return response.data;
  },

  getMyTransactions: async () => {
    const response = await api.get('/api/transactions/my');
    return response.data;
  },

  getTransactionById: async (id) => {
    const response = await api.get(`/api/transactions/${id}`);
    return response.data;
  },

  getAllTransactions: async () => {
    const response = await api.get('/api/transactions/all');
    return response.data;
  }
};
