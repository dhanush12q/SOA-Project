import React, { useState, useEffect } from 'react';
import { authService } from '../services/authService';
import { walletService } from '../services/walletService';
import { transactionService } from '../services/transactionService';
import { ledgerService } from '../services/ledgerService';
import { LoadingSpinner } from '../components/LoadingSpinner';
import { AlertMessage } from '../components/ErrorMessage';
import {
  ShieldCheck,
  Users,
  Wallet,
  ArrowRightLeft,
  BookOpenCheck,
  Activity,
  Server,
  RefreshCw,
  CheckCircle2
} from 'lucide-react';

export const AdminDashboard = () => {
  const [users, setUsers] = useState([]);
  const [wallets, setWallets] = useState([]);
  const [transactions, setTransactions] = useState([]);
  const [ledgerEntries, setLedgerEntries] = useState([]);
  const [loading, setLoading] = useState(true);
  const [refreshing, setRefreshing] = useState(false);
  const [error, setError] = useState('');
  const [activeTab, setActiveTab] = useState('users');

  const fetchAdminData = async () => {
    try {
      setError('');
      const [u, w, t, l] = await Promise.all([
        authService.getAllUsers().catch(() => []),
        walletService.getAllWallets().catch(() => []),
        transactionService.getAllTransactions().catch(() => []),
        ledgerService.getAllEntries().catch(() => [])
      ]);
      setUsers(u || []);
      setWallets(w || []);
      setTransactions(t || []);
      setLedgerEntries(l || []);
    } catch (err) {
      setError(err.friendlyMessage || 'Failed to fetch administrator console metrics.');
    } finally {
      setLoading(false);
      setRefreshing(false);
    }
  };

  useEffect(() => {
    fetchAdminData();
  }, []);

  const handleRefresh = () => {
    setRefreshing(true);
    fetchAdminData();
  };

  if (loading) return <LoadingSpinner text="Connecting to administrative services..." />;

  const totalVolume = transactions
    .filter(t => t.status === 'COMPLETED')
    .reduce((sum, t) => sum + Number(t.amount || 0), 0);

  const completedTxns = transactions.filter(t => t.status === 'COMPLETED').length;
  const failedTxns = transactions.filter(t => t.status === 'FAILED').length;

  return (
    <div className="page-wrapper">
      <div style={{ display: 'flex', alignItems: 'center', justifyContent: 'space-between', marginBottom: '2rem', flexWrap: 'wrap', gap: '1rem' }}>
        <div>
          <div style={{ display: 'flex', alignItems: 'center', gap: '0.6rem' }}>
            <ShieldCheck size={26} color="var(--accent-info)" />
            <h1 style={{ fontSize: '1.75rem' }}>System Administrator Console</h1>
          </div>
          <p style={{ color: 'var(--text-secondary)', fontSize: '0.9rem', marginTop: '0.2rem' }}>
            Global oversight of accounts, wallets, transactions, and distributed ledgers
          </p>
        </div>

        <button
          onClick={handleRefresh}
          className="btn btn-secondary btn-sm"
          disabled={refreshing}
          style={{ display: 'flex', alignItems: 'center', gap: '0.4rem' }}
        >
          <RefreshCw size={15} style={{ animation: refreshing ? 'spin 1s linear infinite' : 'none' }} />
          <span>{refreshing ? 'Updating...' : 'Sync System State'}</span>
        </button>
      </div>

      <AlertMessage type="error" message={error} onClose={() => setError('')} />

      {/* Admin Metric Cards */}
      <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(220px, 1fr))', gap: '1.25rem', marginBottom: '2rem' }}>
        <div className="glass-card">
          <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'flex-start' }}>
            <span style={{ fontSize: '0.75rem', fontWeight: 600, color: 'var(--text-muted)', textTransform: 'uppercase' }}>Registered Users</span>
            <Users size={16} color="var(--accent-primary)" />
          </div>
          <div style={{ fontSize: '2rem', fontWeight: 800, marginTop: '0.5rem' }}>{users.length}</div>
        </div>

        <div className="glass-card">
          <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'flex-start' }}>
            <span style={{ fontSize: '0.75rem', fontWeight: 600, color: 'var(--text-muted)', textTransform: 'uppercase' }}>Total Wallets</span>
            <Wallet size={16} color="var(--accent-success)" />
          </div>
          <div style={{ fontSize: '2rem', fontWeight: 800, marginTop: '0.5rem' }}>{wallets.length}</div>
        </div>

        <div className="glass-card">
          <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'flex-start' }}>
            <span style={{ fontSize: '0.75rem', fontWeight: 600, color: 'var(--text-muted)', textTransform: 'uppercase' }}>Transactions Count</span>
            <ArrowRightLeft size={16} color="var(--accent-info)" />
          </div>
          <div style={{ fontSize: '2rem', fontWeight: 800, marginTop: '0.5rem' }}>{transactions.length}</div>
          <div style={{ fontSize: '0.75rem', color: 'var(--text-muted)', marginTop: '0.25rem' }}>
            ✓ {completedTxns} Completed • ⚠ {failedTxns} Failed
          </div>
        </div>

        <div className="glass-card">
          <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'flex-start' }}>
            <span style={{ fontSize: '0.75rem', fontWeight: 600, color: 'var(--text-muted)', textTransform: 'uppercase' }}>Total Transfer Volume</span>
            <Activity size={16} color="var(--accent-warning)" />
          </div>
          <div style={{ fontSize: '1.75rem', fontWeight: 800, marginTop: '0.5rem', color: 'var(--accent-success)' }}>
            ₹{totalVolume.toLocaleString('en-IN', { minimumFractionDigits: 2, maximumFractionDigits: 2 })}
          </div>
        </div>
      </div>

      {/* Navigation Tabs */}
      <div style={{ display: 'flex', gap: '0.5rem', marginBottom: '1.5rem', borderBottom: '1px solid var(--border-color)', paddingBottom: '0.5rem' }}>
        {[
          { id: 'users', label: 'All Users', count: users.length },
          { id: 'wallets', label: 'All Wallets', count: wallets.length },
          { id: 'transactions', label: 'All Transactions', count: transactions.length },
          { id: 'ledger', label: 'System Ledger Journal', count: ledgerEntries.length },
          { id: 'services', label: 'Microservice Topology', count: 8 }
        ].map(tab => (
          <button
            key={tab.id}
            onClick={() => setActiveTab(tab.id)}
            className={`btn ${activeTab === tab.id ? 'btn-primary' : 'btn-secondary'} btn-sm`}
          >
            {tab.label} ({tab.count})
          </button>
        ))}
      </div>

      {/* Tab 1: Users */}
      {activeTab === 'users' && (
        <div className="glass-card" style={{ padding: '1.5rem' }}>
          <div className="table-responsive">
            <table className="data-table">
              <thead>
                <tr>
                  <th>User ID</th>
                  <th>Full Name</th>
                  <th>Email</th>
                  <th>Role</th>
                  <th>Status</th>
                  <th>Created At</th>
                </tr>
              </thead>
              <tbody>
                {users.map(u => (
                  <tr key={u.id}>
                    <td className="mono">#{u.id}</td>
                    <td style={{ fontWeight: 600 }}>{u.fullName || u.username}</td>
                    <td>{u.email}</td>
                    <td>
                      <span className={`badge ${u.role?.includes('ADMIN') ? 'badge-info' : 'badge-success'}`}>
                        {u.role}
                      </span>
                    </td>
                    <td>
                      <span className="badge badge-success">ACTIVE</span>
                    </td>
                    <td style={{ color: 'var(--text-secondary)', fontSize: '0.825rem' }}>
                      {u.createdAt ? new Date(u.createdAt).toLocaleDateString() : 'N/A'}
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        </div>
      )}

      {/* Tab 2: Wallets */}
      {activeTab === 'wallets' && (
        <div className="glass-card" style={{ padding: '1.5rem' }}>
          <div className="table-responsive">
            <table className="data-table">
              <thead>
                <tr>
                  <th>Wallet ID</th>
                  <th>User ID</th>
                  <th>Balance</th>
                  <th>Currency</th>
                  <th>Status</th>
                  <th>Version</th>
                </tr>
              </thead>
              <tbody>
                {wallets.map(w => (
                  <tr key={w.id}>
                    <td className="mono" style={{ fontWeight: 700, color: 'var(--accent-primary)' }}>Wallet #{w.id}</td>
                    <td className="mono">User #{w.userId}</td>
                    <td className="amount-text" style={{ fontSize: '1rem', color: 'var(--accent-success)' }}>
                      ₹{Number(w.balance).toLocaleString('en-IN', { minimumFractionDigits: 2 })}
                    </td>
                    <td>{w.currency}</td>
                    <td><span className="badge badge-success">{w.status}</span></td>
                    <td className="mono">{w.version || 0}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        </div>
      )}

      {/* Tab 3: Transactions */}
      {activeTab === 'transactions' && (
        <div className="glass-card" style={{ padding: '1.5rem' }}>
          <div className="table-responsive">
            <table className="data-table">
              <thead>
                <tr>
                  <th>Transaction Reference</th>
                  <th>From Wallet</th>
                  <th>To Wallet</th>
                  <th>Amount</th>
                  <th>Status</th>
                  <th>Idempotency Key</th>
                </tr>
              </thead>
              <tbody>
                {transactions.map(t => (
                  <tr key={t.id}>
                    <td className="mono" style={{ color: 'var(--accent-primary)', fontSize: '0.8rem' }}>{t.id}</td>
                    <td className="mono">Wallet #{t.sourceWalletId}</td>
                    <td className="mono">Wallet #{t.targetWalletId}</td>
                    <td className="amount-text">₹{Number(t.amount).toLocaleString('en-IN', { minimumFractionDigits: 2 })}</td>
                    <td>
                      {t.status === 'COMPLETED' && <span className="badge badge-success">COMPLETED</span>}
                      {t.status === 'PENDING' && <span className="badge badge-warning">PENDING</span>}
                      {t.status === 'FAILED' && <span className="badge badge-danger">FAILED</span>}
                    </td>
                    <td className="mono" style={{ fontSize: '0.72rem', color: 'var(--text-muted)' }}>{t.idempotencyKey || 'N/A'}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        </div>
      )}

      {/* Tab 4: System Ledger Journal */}
      {activeTab === 'ledger' && (
        <div className="glass-card" style={{ padding: '1.5rem' }}>
          <div className="table-responsive">
            <table className="data-table">
              <thead>
                <tr>
                  <th>Entry ID</th>
                  <th>Transaction ID</th>
                  <th>Wallet ID</th>
                  <th>Type</th>
                  <th>Amount</th>
                  <th>Description</th>
                </tr>
              </thead>
              <tbody>
                {ledgerEntries.map(e => (
                  <tr key={e.id}>
                    <td className="mono">#{e.id}</td>
                    <td className="mono" style={{ color: 'var(--accent-primary)', fontSize: '0.8rem' }}>{e.transactionId}</td>
                    <td className="mono">Wallet #{e.walletId}</td>
                    <td>
                      {e.entryType === 'DEBIT' ? (
                        <span className="badge badge-debit">DEBIT</span>
                      ) : (
                        <span className="badge badge-credit">CREDIT</span>
                      )}
                    </td>
                    <td className="amount-text">₹{Number(e.amount).toLocaleString('en-IN', { minimumFractionDigits: 2 })}</td>
                    <td style={{ color: 'var(--text-secondary)' }}>{e.description}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        </div>
      )}

      {/* Tab 5: Microservice Topology & Ports */}
      {activeTab === 'services' && (
        <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(280px, 1fr))', gap: '1rem' }}>
          {[
            { name: 'Service Registry (Eureka)', port: 8761, desc: 'Service discovery and instance heartbeats', db: 'In-Memory State' },
            { name: 'API Gateway', port: 8080, desc: 'JWT security validation & dynamic routing', db: 'N/A (Reactive)' },
            { name: 'Auth Service', port: 8081, desc: 'BCrypt hashing, JWT issuance & roles', db: 'wallet_auth_db' },
            { name: 'User Service', port: 8082, desc: 'Identity profile and KYC management', db: 'wallet_user_db' },
            { name: 'Wallet Service', port: 8083, desc: 'Pessimistic locking & balance mutation', db: 'wallet_balance_db' },
            { name: 'Transaction Service', port: 8084, desc: 'Orchestrator with Resilience4j circuit breakers', db: 'wallet_transaction_db' },
            { name: 'Ledger Service', port: 8085, desc: 'Double-entry immutable ledger journal', db: 'wallet_ledger_db' },
            { name: 'Notification Service', port: 8086, desc: 'Event dispatcher and notification feed', db: 'wallet_notification_db' }
          ].map(svc => (
            <div key={svc.port} className="glass-card" style={{ padding: '1.25rem' }}>
              <div style={{ display: 'flex', alignItems: 'center', justifyContent: 'space-between', marginBottom: '0.5rem' }}>
                <h4 style={{ fontSize: '1rem', margin: 0 }}>{svc.name}</h4>
                <span className="badge badge-info mono">:{svc.port}</span>
              </div>
              <p style={{ color: 'var(--text-secondary)', fontSize: '0.825rem', marginBottom: '0.75rem' }}>{svc.desc}</p>
              <div style={{ fontSize: '0.75rem', color: 'var(--text-muted)' }}>
                Database: <strong style={{ color: 'var(--accent-primary)' }}>{svc.db}</strong>
              </div>
            </div>
          ))}
        </div>
      )}
    </div>
  );
};
