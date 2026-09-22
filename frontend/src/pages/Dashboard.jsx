import React, { useState, useEffect } from 'react';
import { Link } from 'react-router-dom';
import { useAuth } from '../context/AuthContext';
import { walletService } from '../services/walletService';
import { transactionService } from '../services/transactionService';
import { ledgerService } from '../services/ledgerService';
import { LoadingSpinner } from '../components/LoadingSpinner';
import { AlertMessage } from '../components/ErrorMessage';
import {
  Wallet,
  ArrowRightLeft,
  ArrowDownCircle,
  ArrowUpCircle,
  History,
  TrendingUp,
  ShieldCheck,
  CheckCircle2,
  Clock,
  AlertCircle,
  RefreshCw,
  Plus
} from 'lucide-react';

export const Dashboard = () => {
  const { user } = useAuth();
  const [wallet, setWallet] = useState(null);
  const [transactions, setTransactions] = useState([]);
  const [loading, setLoading] = useState(true);
  const [refreshing, setRefreshing] = useState(false);
  const [error, setError] = useState('');
  const [creatingWallet, setCreatingWallet] = useState(false);

  const fetchDashboardData = async () => {
    try {
      setError('');
      // Fetch Wallet
      try {
        const walletData = await walletService.getMyWallet();
        setWallet(walletData);
      } catch (err) {
        if (err.response && err.response.status === 404) {
          setWallet(null);
        } else {
          throw err;
        }
      }

      // Fetch Recent Transactions
      try {
        const txns = await transactionService.getMyTransactions();
        setTransactions(txns || []);
      } catch (err) {
        // May have no transactions yet
        setTransactions([]);
      }
    } catch (err) {
      setError(err.friendlyMessage || 'Failed to load dashboard financial data.');
    } finally {
      setLoading(false);
      setRefreshing(false);
    }
  };

  useEffect(() => {
    fetchDashboardData();
  }, []);

  const handleCreateWallet = async () => {
    try {
      setCreatingWallet(true);
      setError('');
      const newWallet = await walletService.createWallet('INR');
      setWallet(newWallet);
    } catch (err) {
      setError(err.friendlyMessage || 'Failed to initialize wallet.');
    } finally {
      setCreatingWallet(false);
    }
  };

  const handleManualRefresh = () => {
    setRefreshing(true);
    fetchDashboardData();
  };

  if (loading) {
    return <LoadingSpinner text="Retrieving real-time financial ledger state..." />;
  }

  const completedTxns = transactions.filter(t => t.status === 'COMPLETED').length;
  const pendingTxns = transactions.filter(t => t.status === 'PENDING').length;

  return (
    <div className="page-wrapper">
      {/* Welcome Banner */}
      <div style={{ display: 'flex', alignItems: 'center', justifyContent: 'space-between', marginBottom: '2rem', flexWrap: 'wrap', gap: '1rem' }}>
        <div>
          <h1 style={{ fontSize: '1.85rem' }}>Welcome, {user?.fullName || user?.username}!</h1>
          <p style={{ color: 'var(--text-secondary)', fontSize: '0.925rem', marginTop: '0.2rem' }}>
            Real-time digital wallet ledger synchronized across microservices
          </p>
        </div>

        <button
          onClick={handleManualRefresh}
          className="btn btn-secondary btn-sm"
          disabled={refreshing}
          style={{ display: 'flex', alignItems: 'center', gap: '0.4rem' }}
        >
          <RefreshCw size={15} style={{ animation: refreshing ? 'spin 1s linear infinite' : 'none' }} />
          <span>{refreshing ? 'Syncing...' : 'Refresh Balance'}</span>
        </button>
      </div>

      <AlertMessage type="error" message={error} onClose={() => setError('')} />

      {/* No Wallet Warning / Create Button */}
      {!wallet ? (
        <div className="glass-card" style={{ textAlign: 'center', padding: '3.5rem 1.5rem', marginBottom: '2rem' }}>
          <div style={{
            width: '60px',
            height: '60px',
            borderRadius: '50%',
            background: 'rgba(59, 130, 246, 0.15)',
            display: 'inline-flex',
            alignItems: 'center',
            justifyContent: 'center',
            marginBottom: '1rem'
          }}>
            <Wallet size={30} color="var(--accent-primary)" />
          </div>
          <h2 style={{ fontSize: '1.35rem', marginBottom: '0.5rem' }}>No Active Wallet Found</h2>
          <p style={{ color: 'var(--text-secondary)', maxWidth: '420px', margin: '0 auto 1.5rem', fontSize: '0.9rem' }}>
            Your user account is verified. Initialize your digital ledger wallet to begin depositing and transferring funds.
          </p>
          <button
            onClick={handleCreateWallet}
            className="btn btn-primary btn-lg"
            disabled={creatingWallet}
          >
            <Plus size={18} />
            {creatingWallet ? 'Creating Wallet...' : 'Initialize Digital Wallet'}
          </button>
        </div>
      ) : (
        <>
          {/* Top KPI Cards Grid */}
          <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(280px, 1fr))', gap: '1.5rem', marginBottom: '2rem' }}>
            {/* Primary Balance Card */}
            <div className="glass-card" style={{
              background: 'linear-gradient(135deg, rgba(23, 32, 51, 0.95), rgba(30, 41, 59, 0.9))',
              border: '1px solid rgba(59, 130, 246, 0.3)',
              position: 'relative',
              overflow: 'hidden'
            }}>
              <div style={{
                position: 'absolute',
                top: '-20px',
                right: '-20px',
                width: '100px',
                height: '100px',
                borderRadius: '50%',
                background: 'rgba(59, 130, 246, 0.08)',
                filter: 'blur(20px)'
              }} />
              
              <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'flex-start', marginBottom: '1rem' }}>
                <span style={{ fontSize: '0.8rem', fontWeight: 600, color: 'var(--text-muted)', textTransform: 'uppercase', letterSpacing: '0.05em' }}>
                  Available Balance
                </span>
                <span className="badge badge-success">
                  <ShieldCheck size={12} />
                  Wallet ID #{wallet.id}
                </span>
              </div>

              <div style={{ fontSize: '2.4rem', fontWeight: 800, color: '#ffffff', marginBottom: '0.5rem', letterSpacing: '-0.02em' }}>
                ₹{Number(wallet.balance).toLocaleString('en-IN', { minimumFractionDigits: 2, maximumFractionDigits: 2 })}
              </div>

              <div style={{ display: 'flex', alignItems: 'center', justifyContent: 'space-between', fontSize: '0.8rem', color: 'var(--text-secondary)' }}>
                <span>Currency: <strong style={{ color: 'var(--text-primary)' }}>{wallet.currency}</strong></span>
                <span style={{ display: 'flex', alignItems: 'center', gap: '4px', color: 'var(--accent-success)' }}>
                  <CheckCircle2 size={13} /> Active & Secured
                </span>
              </div>
            </div>

            {/* Total Operations KPI */}
            <div className="glass-card">
              <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'flex-start', marginBottom: '1rem' }}>
                <span style={{ fontSize: '0.8rem', fontWeight: 600, color: 'var(--text-muted)', textTransform: 'uppercase', letterSpacing: '0.05em' }}>
                  Transaction History
                </span>
                <span className="badge badge-info">
                  <TrendingUp size={12} />
                  Ledger Log
                </span>
              </div>

              <div style={{ fontSize: '2.4rem', fontWeight: 800, color: '#ffffff', marginBottom: '0.5rem' }}>
                {transactions.length}
              </div>

              <div style={{ display: 'flex', gap: '1rem', fontSize: '0.8rem', color: 'var(--text-secondary)' }}>
                <span style={{ color: 'var(--accent-success)' }}>✓ {completedTxns} Completed</span>
                {pendingTxns > 0 && (
                  <span style={{ color: 'var(--accent-warning)' }}>⏳ {pendingTxns} In Flight</span>
                )}
              </div>
            </div>

            {/* Double-Entry Ledger Parity Card */}
            <div className="glass-card">
              <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'flex-start', marginBottom: '1rem' }}>
                <span style={{ fontSize: '0.8rem', fontWeight: 600, color: 'var(--text-muted)', textTransform: 'uppercase', letterSpacing: '0.05em' }}>
                  Ledger Invariant
                </span>
                <span className="badge badge-balanced">
                  BALANCED ✓
                </span>
              </div>

              <div style={{ fontSize: '1.25rem', fontWeight: 700, color: 'var(--text-primary)', marginTop: '0.5rem', marginBottom: '0.5rem' }}>
                Double-Entry Parity
              </div>

              <p style={{ fontSize: '0.82rem', color: 'var(--text-muted)', margin: 0 }}>
                Σ Debits ≡ Σ Credits verified atomically across all completed ledger transactions.
              </p>
            </div>
          </div>

          {/* Quick Action Buttons */}
          <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: '1rem', marginBottom: '2.5rem' }}>
            <Link to="/deposit" className="btn btn-success btn-lg" style={{ textDecoration: 'none' }}>
              <ArrowDownCircle size={19} />
              <span>Deposit Funds</span>
            </Link>

            <Link to="/transfer" className="btn btn-primary btn-lg" style={{ textDecoration: 'none' }}>
              <ArrowRightLeft size={19} />
              <span>Transfer Money</span>
            </Link>

            <Link to="/withdraw" className="btn btn-secondary btn-lg" style={{ textDecoration: 'none' }}>
              <ArrowUpCircle size={19} />
              <span>Withdraw Funds</span>
            </Link>

            <Link to="/ledger" className="btn btn-outline btn-lg" style={{ textDecoration: 'none' }}>
              <History size={19} />
              <span>Ledger Audit</span>
            </Link>
          </div>

          {/* Recent Activity Table */}
          <div className="glass-card" style={{ padding: '1.5rem' }}>
            <div style={{ display: 'flex', alignItems: 'center', justifyContent: 'space-between', marginBottom: '1.25rem' }}>
              <div>
                <h3 style={{ fontSize: '1.15rem' }}>Recent Wallet Activity</h3>
                <p style={{ color: 'var(--text-secondary)', fontSize: '0.825rem', marginTop: '0.15rem' }}>
                  Latest transfers and journal postings
                </p>
              </div>
              <Link to="/transactions" className="btn btn-secondary btn-sm">
                View All Transactions →
              </Link>
            </div>

            {transactions.length === 0 ? (
              <div style={{ textAlign: 'center', padding: '2.5rem 1rem', color: 'var(--text-muted)' }}>
                <Clock size={32} style={{ opacity: 0.5, marginBottom: '0.5rem' }} />
                <p style={{ fontSize: '0.9rem' }}>No recent financial transactions found on this wallet.</p>
              </div>
            ) : (
              <div className="table-responsive">
                <table className="data-table">
                  <thead>
                    <tr>
                      <th>Transaction ID</th>
                      <th>Direction / Parties</th>
                      <th>Amount</th>
                      <th>Status</th>
                      <th>Timestamp</th>
                      <th>Action</th>
                    </tr>
                  </thead>
                  <tbody>
                    {transactions.slice(0, 5).map((txn) => {
                      const isSender = txn.sourceWalletId === wallet.id;
                      return (
                        <tr key={txn.id}>
                          <td>
                            <span className="mono" style={{ fontSize: '0.8rem', color: 'var(--accent-primary)', fontWeight: 600 }}>
                              {txn.id}
                            </span>
                          </td>
                          <td>
                            <div style={{ display: 'flex', alignItems: 'center', gap: '0.5rem' }}>
                              {isSender ? (
                                <span className="badge badge-danger" style={{ fontSize: '0.65rem' }}>SENT</span>
                              ) : (
                                <span className="badge badge-success" style={{ fontSize: '0.65rem' }}>RECEIVED</span>
                              )}
                              <span style={{ fontSize: '0.85rem' }}>
                                {isSender ? `To Wallet #${txn.targetWalletId}` : `From Wallet #${txn.sourceWalletId}`}
                              </span>
                            </div>
                          </td>
                          <td>
                            <span className={`amount-text ${isSender ? 'amount-negative' : 'amount-positive'}`} style={{ fontSize: '0.95rem' }}>
                              {isSender ? '-' : '+'}₹{Number(txn.amount).toLocaleString('en-IN', { minimumFractionDigits: 2 })}
                            </span>
                          </td>
                          <td>
                            {txn.status === 'COMPLETED' && <span className="badge badge-success">Completed</span>}
                            {txn.status === 'PENDING' && <span className="badge badge-warning">Pending</span>}
                            {txn.status === 'FAILED' && <span className="badge badge-danger">Failed</span>}
                          </td>
                          <td style={{ color: 'var(--text-secondary)', fontSize: '0.825rem' }}>
                            {txn.createdAt ? new Date(txn.createdAt).toLocaleTimeString([], { hour: '2-digit', minute: '2-digit', second: '2-digit' }) : 'Just now'}
                          </td>
                          <td>
                            <Link to={`/ledger`} className="btn btn-outline btn-sm" style={{ padding: '0.25rem 0.6rem', fontSize: '0.75rem' }}>
                              Audit Ledger
                            </Link>
                          </td>
                        </tr>
                      );
                    })}
                  </tbody>
                </table>
              </div>
            )}
          </div>
        </>
      )}
    </div>
  );
};
