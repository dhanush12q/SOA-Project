import React, { useState, useEffect } from 'react';
import { Link } from 'react-router-dom';
import { transactionService } from '../services/transactionService';
import { walletService } from '../services/walletService';
import { LoadingSpinner } from '../components/LoadingSpinner';
import { AlertMessage } from '../components/ErrorMessage';
import {
  History,
  Search,
  Filter,
  ArrowUpRight,
  ArrowDownLeft,
  CheckCircle2,
  Clock,
  XCircle,
  ExternalLink,
  BookOpenCheck,
  RefreshCw
} from 'lucide-react';

export const Transactions = () => {
  const [transactions, setTransactions] = useState([]);
  const [wallet, setWallet] = useState(null);
  const [loading, setLoading] = useState(true);
  const [refreshing, setRefreshing] = useState(false);
  const [error, setError] = useState('');
  
  // Search & Filters
  const [searchQuery, setSearchQuery] = useState('');
  const [statusFilter, setStatusFilter] = useState('ALL');
  const [selectedTxn, setSelectedTxn] = useState(null);

  const fetchTransactions = async () => {
    try {
      setError('');
      const [txns, w] = await Promise.all([
        transactionService.getMyTransactions(),
        walletService.getMyWallet().catch(() => null)
      ]);
      setTransactions(txns || []);
      setWallet(w);
    } catch (err) {
      setError(err.friendlyMessage || 'Failed to load transaction ledger.');
    } finally {
      setLoading(false);
      setRefreshing(false);
    }
  };

  useEffect(() => {
    fetchTransactions();
  }, []);

  const handleRefresh = () => {
    setRefreshing(true);
    fetchTransactions();
  };

  if (loading) return <LoadingSpinner text="Retrieving transaction audit history..." />;

  const filteredTxns = transactions.filter((t) => {
    const matchesStatus = statusFilter === 'ALL' || t.status === statusFilter;
    const matchesSearch =
      searchQuery === '' ||
      t.id.toLowerCase().includes(searchQuery.toLowerCase()) ||
      String(t.sourceWalletId).includes(searchQuery) ||
      String(t.targetWalletId).includes(searchQuery) ||
      (t.description && t.description.toLowerCase().includes(searchQuery.toLowerCase()));
    return matchesStatus && matchesSearch;
  });

  return (
    <div className="page-wrapper">
      <div style={{ display: 'flex', alignItems: 'center', justifyContent: 'space-between', marginBottom: '2rem', flexWrap: 'wrap', gap: '1rem' }}>
        <div>
          <h1 style={{ fontSize: '1.75rem' }}>Transaction History</h1>
          <p style={{ color: 'var(--text-secondary)', fontSize: '0.9rem', marginTop: '0.2rem' }}>
            Full audit journal of all transfers and movements
          </p>
        </div>

        <button
          onClick={handleRefresh}
          className="btn btn-secondary btn-sm"
          disabled={refreshing}
          style={{ display: 'flex', alignItems: 'center', gap: '0.4rem' }}
        >
          <RefreshCw size={15} style={{ animation: refreshing ? 'spin 1s linear infinite' : 'none' }} />
          <span>{refreshing ? 'Updating...' : 'Refresh Journal'}</span>
        </button>
      </div>

      <AlertMessage type="error" message={error} onClose={() => setError('')} />

      {/* Filter & Search Bar */}
      <div className="glass-card" style={{ padding: '1.25rem', marginBottom: '1.5rem', display: 'flex', gap: '1rem', flexWrap: 'wrap' }}>
        <div style={{ flex: 1, minWidth: '240px', position: 'relative' }}>
          <Search size={18} style={{ position: 'absolute', left: '12px', top: '50%', transform: 'translateY(-50%)', color: 'var(--text-muted)' }} />
          <input
            type="text"
            className="form-control"
            style={{ paddingLeft: '2.5rem' }}
            placeholder="Search by Transaction ID, Wallet #, or Description..."
            value={searchQuery}
            onChange={(e) => setSearchQuery(e.target.value)}
          />
        </div>

        <div style={{ display: 'flex', alignItems: 'center', gap: '0.5rem' }}>
          <Filter size={16} color="var(--text-muted)" />
          <select
            className="form-control"
            style={{ width: 'auto', minWidth: '150px' }}
            value={statusFilter}
            onChange={(e) => setStatusFilter(e.target.value)}
          >
            <option value="ALL">All Statuses</option>
            <option value="COMPLETED">Completed</option>
            <option value="PENDING">Pending</option>
            <option value="FAILED">Failed</option>
          </select>
        </div>
      </div>

      {/* Transactions Table */}
      <div className="glass-card" style={{ padding: '1.5rem' }}>
        {filteredTxns.length === 0 ? (
          <div style={{ textAlign: 'center', padding: '3rem 1rem', color: 'var(--text-muted)' }}>
            <History size={36} style={{ opacity: 0.4, marginBottom: '0.75rem' }} />
            <p>No transactions match the selected criteria.</p>
          </div>
        ) : (
          <div className="table-responsive">
            <table className="data-table">
              <thead>
                <tr>
                  <th>Transaction ID</th>
                  <th>Date & Time</th>
                  <th>Type / Direction</th>
                  <th>From Wallet</th>
                  <th>To Wallet</th>
                  <th>Amount</th>
                  <th>Status</th>
                  <th>Actions</th>
                </tr>
              </thead>
              <tbody>
                {filteredTxns.map((txn) => {
                  const isSender = wallet && txn.sourceWalletId === wallet.id;
                  return (
                    <tr key={txn.id}>
                      <td>
                        <span className="mono" style={{ color: 'var(--accent-primary)', fontWeight: 600, fontSize: '0.85rem' }}>
                          {txn.id}
                        </span>
                      </td>
                      <td style={{ color: 'var(--text-secondary)', fontSize: '0.85rem' }}>
                        {txn.createdAt ? new Date(txn.createdAt).toLocaleString([], { dateStyle: 'short', timeStyle: 'short' }) : 'N/A'}
                      </td>
                      <td>
                        {isSender ? (
                          <span className="badge badge-danger" style={{ display: 'inline-flex', alignItems: 'center', gap: '3px' }}>
                            <ArrowUpRight size={13} /> SENT
                          </span>
                        ) : (
                          <span className="badge badge-success" style={{ display: 'inline-flex', alignItems: 'center', gap: '3px' }}>
                            <ArrowDownLeft size={13} /> RECEIVED
                          </span>
                        )}
                      </td>
                      <td className="mono" style={{ fontSize: '0.85rem' }}>Wallet #{txn.sourceWalletId}</td>
                      <td className="mono" style={{ fontSize: '0.85rem' }}>Wallet #{txn.targetWalletId}</td>
                      <td>
                        <span className={`amount-text ${isSender ? 'amount-negative' : 'amount-positive'}`} style={{ fontSize: '1rem' }}>
                          {isSender ? '-' : '+'}₹{Number(txn.amount).toLocaleString('en-IN', { minimumFractionDigits: 2 })}
                        </span>
                      </td>
                      <td>
                        {txn.status === 'COMPLETED' && <span className="badge badge-success">Completed</span>}
                        {txn.status === 'PENDING' && <span className="badge badge-warning">Pending</span>}
                        {txn.status === 'FAILED' && <span className="badge badge-danger">Failed</span>}
                      </td>
                      <td>
                        <button
                          className="btn btn-secondary btn-sm"
                          style={{ padding: '0.3rem 0.65rem', fontSize: '0.78rem' }}
                          onClick={() => setSelectedTxn(txn)}
                        >
                          Details
                        </button>
                      </td>
                    </tr>
                  );
                })}
              </tbody>
            </table>
          </div>
        )}
      </div>

      {/* Transaction Detail Modal */}
      {selectedTxn && (
        <div className="modal-overlay" onClick={() => setSelectedTxn(null)}>
          <div className="modal-content" onClick={(e) => e.stopPropagation()}>
            <div className="modal-header">
              <div style={{ display: 'flex', alignItems: 'center', gap: '0.5rem' }}>
                <History size={20} color="var(--accent-primary)" />
                <h3>Transaction Breakdown</h3>
              </div>
              <button
                onClick={() => setSelectedTxn(null)}
                style={{ background: 'transparent', border: 'none', color: 'var(--text-muted)', fontSize: '1.25rem', cursor: 'pointer' }}
              >
                ✕
              </button>
            </div>

            <div className="modal-body" style={{ display: 'flex', flexDirection: 'column', gap: '1rem' }}>
              <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', padding: '1rem', background: 'var(--bg-secondary)', borderRadius: 'var(--radius-md)' }}>
                <div>
                  <span style={{ fontSize: '0.75rem', color: 'var(--text-muted)', textTransform: 'uppercase' }}>Total Amount</span>
                  <div style={{ fontSize: '1.6rem', fontWeight: 800, color: 'var(--accent-primary)' }}>
                    ₹{Number(selectedTxn.amount).toLocaleString('en-IN', { minimumFractionDigits: 2 })} {selectedTxn.currency}
                  </div>
                </div>
                <div>
                  {selectedTxn.status === 'COMPLETED' && <span className="badge badge-success">COMPLETED</span>}
                  {selectedTxn.status === 'PENDING' && <span className="badge badge-warning">PENDING</span>}
                  {selectedTxn.status === 'FAILED' && <span className="badge badge-danger">FAILED</span>}
                </div>
              </div>

              <div style={{ display: 'flex', flexDirection: 'column', gap: '0.65rem', fontSize: '0.875rem' }}>
                <div style={{ display: 'flex', justifyContent: 'space-between' }}>
                  <span style={{ color: 'var(--text-muted)' }}>Transaction Reference:</span>
                  <span className="mono" style={{ fontWeight: 600 }}>{selectedTxn.id}</span>
                </div>
                <div style={{ display: 'flex', justifyContent: 'space-between' }}>
                  <span style={{ color: 'var(--text-muted)' }}>Source Account:</span>
                  <span style={{ fontWeight: 600 }}>Wallet #{selectedTxn.sourceWalletId}</span>
                </div>
                <div style={{ display: 'flex', justifyContent: 'space-between' }}>
                  <span style={{ color: 'var(--text-muted)' }}>Destination Account:</span>
                  <span style={{ fontWeight: 600 }}>Wallet #{selectedTxn.targetWalletId}</span>
                </div>
                {selectedTxn.idempotencyKey && (
                  <div style={{ display: 'flex', justifyContent: 'space-between' }}>
                    <span style={{ color: 'var(--text-muted)' }}>Idempotency Key:</span>
                    <span className="mono" style={{ fontSize: '0.75rem', color: 'var(--accent-info)' }}>{selectedTxn.idempotencyKey}</span>
                  </div>
                )}
                <div style={{ display: 'flex', justifyContent: 'space-between' }}>
                  <span style={{ color: 'var(--text-muted)' }}>Description:</span>
                  <span>{selectedTxn.description || 'P2P Transfer'}</span>
                </div>
                {selectedTxn.failureReason && (
                  <div style={{ padding: '0.75rem', background: 'var(--accent-danger-bg)', borderRadius: 'var(--radius-sm)', color: '#f87171', fontSize: '0.8rem' }}>
                    <strong>Failure Reason:</strong> {selectedTxn.failureReason}
                  </div>
                )}
              </div>
            </div>

            <div className="modal-footer">
              <Link
                to={`/ledger`}
                className="btn btn-primary btn-sm"
                onClick={() => setSelectedTxn(null)}
              >
                <BookOpenCheck size={15} />
                Audit Double-Entry Ledger
              </Link>
              <button
                type="button"
                className="btn btn-secondary btn-sm"
                onClick={() => setSelectedTxn(null)}
              >
                Close
              </button>
            </div>
          </div>
        </div>
      )}
    </div>
  );
};
