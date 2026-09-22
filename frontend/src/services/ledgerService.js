import api from './api';

export const ledgerService = {
  getEntriesByTransaction: async (transactionId) => {
    const response = await api.get(`/api/ledger/transaction/${transactionId}`);
    return response.data;
  },

  getEntriesByWallet: async (walletId) => {
    const response = await api.get(`/api/ledger/wallet/${walletId}`);
    return response.data;
  },

  auditTransaction: async (transactionId) => {
    const response = await api.get(`/api/ledger/audit/${transactionId}`);
    return response.data;
  },

  getWalletLedgerSummary: async (walletId) => {
    const response = await api.get(`/api/ledger/audit/wallet/${walletId}`);
    return response.data;
  },

  getAllEntries: async () => {
    const response = await api.get('/api/ledger/entries');
    return response.data;
  }
};
