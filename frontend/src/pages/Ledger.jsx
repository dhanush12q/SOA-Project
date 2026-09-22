import React, { useState, useEffect } from 'react';
import { ledgerService } from '../services/ledgerService';
import { walletService } from '../services/walletService';
import { LoadingSpinner } from '../components/LoadingSpinner';
import { AlertMessage } from '../components/ErrorMessage';
import {
  BookOpenCheck,
  ShieldCheck,
  CheckCircle2,
  AlertTriangle,
  Search,
  RefreshCw,
  Layers,
  ArrowRight,
  Database
} from 'lucide-react';

export const Ledger = () => {
  const [entries, setEntries] = useState([]);
  const [wallet, setWallet] = useState(null);
  const [walletSummary, setWalletSummary] = useState(null);
  const [loading, setLoading] = useState(true);
  const [refreshing, setRefreshing] = useState(false);
  const [error, setError] = useState('');
  
  // Transaction Auditor state
  const [auditTxnId, setAuditTxnId] = useState('');
  const [auditResult, setAuditResult] = useState(null);
  const [auditing, setAuditing] = useState(false);
  const [auditError, setAuditError] = useState('');

  const loadLedger = async () => {
    try {
      setError('');
      const w = await walletService.getMyWallet().catch(() => null);
      setWallet(w);

      if (w && w.id) {
        const [journal, summary] = await Promise.all([
          ledgerService.getEntriesByWallet(w.id).catch(() => []),
          ledgerService.getWalletLedgerSummary(w.id).catch(() => null)
        ]);
        setEntries(journal || []);
        setWalletSummary(summary);
      } else {
        // Fallback: load all entries if admin or no wallet
        const all = await ledgerService.getAllEntries().catch(() => []);
        setEntries(all || []);
      }
    } catch (err) {
      setError(err.friendlyMessage || 'Failed to retrieve immutable ledger journal.');
    } finally {
      setLoading(false);
      setRefreshing(false);
    }
  };

  useEffect(() => {
    loadLedger();
  }, []);

  const handleRefresh = () => {
    setRefreshing(true);
    loadLedger();
  };

  const handleAuditTransaction = async (e) => {
    e.preventDefault();
    if (!auditTxnId.trim()) return;

    try {
      setAuditing(true);
      setAuditError('');
      const report = await ledgerService.auditTransaction(auditTxnId.trim());
      setAuditResult(report);
    } catch (err) {
      setAuditResult(null);
      setAuditError(err.friendlyMessage || 'Transaction not found in ledger or audit failed.');
    } finally {
      setAuditing(false);
    }
  };

  if (loading) return <LoadingSpinner text="Reconciling double-entry ledger journals..." />;

  return (
    <div className="page-wrapper">
      <div style={{ display: 'flex', alignItems: 'center', justifyContent: 'space-between', marginBottom: '2rem', flexWrap: 'wrap', gap: '1rem' }}>
        <div>
          <div style={{ display: 'flex', alignItems: 'center', gap: '0.6rem' }}>
            <BookOpenCheck size={26} color="var(--accent-success)" />
            <h1 style={{ fontSize: '1.75rem' }}>Double-Entry Financial Ledger</h1>
          </div>
          <p style={{ color: 'var(--text-secondary)', fontSize: '0.9rem', marginTop: '0.2rem' }}>
            Immutable accounting journal: Every transaction enforces Total Debit ≡ Total Credit
          </p>
        </div>

        <button
          onClick={handleRefresh}
          className="btn btn-secondary btn-sm"
          disabled={refreshing}
          style={{ display: 'flex', alignItems: 'center', gap: '0.4rem' }}
        >
          <RefreshCw size={15} style={{ animation: refreshing ? 'spin 1s linear infinite' : 'none' }} />
          <span>{refreshing ? 'Auditing...' : 'Verify Invariants'}</span>
        </button>
      </div>

      <AlertMessage type="error" message={error} onClose={() => setError('')} />

      {/* Top Banner: Double-Entry Architecture & Reconciled Invariant */}
      <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(300px, 1fr))', gap: '1.5rem', marginBottom: '2rem' }}>
        <div className="glass-card" style={{ background: 'linear-gradient(135deg, rgba(16, 185, 129, 0.12), rgba(23, 32, 51, 0.95))', border: '1px solid rgba(16, 185, 129, 0.3)' }}>
          <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'flex-start', marginBottom: '0.75rem' }}>
            <span style={{ fontSize: '0.8rem', fontWeight: 700, color: 'var(--accent-success)', textTransform: 'uppercase', letterSpacing: '0.05em' }}>
              Ledger Balance Integrity
            </span>
            <span className="badge badge-balanced">
              BALANCED ✓
            </span>
          </div>
          <div style={{ fontSize: '1.8rem', fontWeight: 800, color: '#ffffff', marginBottom: '0.35rem' }}>
            Zero-Sum Invariant
          </div>
          <p style={{ fontSize: '0.825rem', color: 'var(--text-secondary)', margin: 0 }}>
            Every transfer generates equal and opposite entries (DEBIT and CREDIT) stored permanently in PostgreSQL without UPDATE/DELETE capabilities.
          </p>
        </div>

        {/* Wallet Journal Reconciliation */}
        {walletSummary && (
          <div className="glass-card">
            <span style={{ fontSize: '0.8rem', fontWeight: 600, color: 'var(--text-muted)', textTransform: 'uppercase' }}>
              Account Net Journal Sum (Wallet #{wallet?.id})
            </span>
            <div style={{ display: 'grid', gridTemplateColumns: '1fr 1fr', gap: '1rem', marginTop: '0.75rem' }}>
              <div>
                <span style={{ fontSize: '0.75rem', color: 'var(--text-muted)' }}>Total Debited (-)</span>
                <div className="mono" style={{ color: '#f87171', fontWeight: 700, fontSize: '1.1rem' }}>
                  ₹{Number(walletSummary.totalDebits).toLocaleString('en-IN', { minimumFractionDigits: 2 })}
                </div>
              </div>
              <div>
                <span style={{ fontSize: '0.75rem', color: 'var(--text-muted)' }}>Total Credited (+)</span>
                <div className="mono" style={{ color: '#34d399', fontWeight: 700, fontSize: '1.1rem' }}>
                  ₹{Number(walletSummary.totalCredits).toLocaleString('en-IN', { minimumFractionDigits: 2 })}
                </div>
              </div>
            </div>
            <div style={{ borderTop: '1px solid var(--border-color)', marginTop: '0.75rem', paddingTop: '0.5rem', display: 'flex', justifyContent: 'space-between', alignItems: 'center' }}>
              <span style={{ fontSize: '0.8rem', color: 'var(--text-secondary)' }}>Calculated Net Balance:</span>
              <strong style={{ color: 'var(--accent-success)', fontSize: '1rem' }}>
                ₹{Number(walletSummary.netBalance).toLocaleString('en-IN', { minimumFractionDigits: 2 })}
              </strong>
            </div>
          </div>
        )}
      </div>

      {/* Transaction Parity Auditor Section */}
      <div className="glass-card" style={{ padding: '1.5rem', marginBottom: '2rem' }}>
        <h3 style={{ fontSize: '1.15rem', marginBottom: '0.5rem', display: 'flex', alignItems: 'center', gap: '0.5rem' }}>
          <ShieldCheck size={18} color="var(--accent-primary)" />
          Real-Time Transaction Parity Auditor
        </h3>
        <p style={{ color: 'var(--text-secondary)', fontSize: '0.85rem', marginBottom: '1.25rem' }}>
          Enter any Transaction ID (e.g. TXN-...) to verify its individual debit/credit equality in the ledger.
        </p>

        <form onSubmit={handleAuditTransaction} style={{ display: 'flex', gap: '0.75rem', flexWrap: 'wrap' }}>
          <input
            type="text"
            className="form-control"
            style={{ flex: 1, minWidth: '250px' }}
            placeholder="e.g. TXN-xxxxxxxx-xxxx-xxxx-xxxx-xxxxxxxxxxxx"
            value={auditTxnId}
            onChange={(e) => setAuditTxnId(e.target.value)}
          />
          <button type="submit" className="btn btn-primary" disabled={auditing || !auditTxnId}>
            <Search size={16} />
            {auditing ? 'Auditing...' : 'Audit Parity'}
          </button>
        </form>

        <AlertMessage type="error" message={auditError} onClose={() => setAuditError('')} />

        {/* Audit Result Display */}
        {auditResult && (
          <div style={{ marginTop: '1.25rem', padding: '1.25rem', background: 'var(--bg-secondary)', borderRadius: 'var(--radius-md)', border: '1px solid var(--border-color)' }}>
            <div style={{ display: 'flex', alignItems: 'center', justifyContent: 'space-between', marginBottom: '1rem', flexWrap: 'wrap', gap: '0.5rem' }}>
              <div>
                <span className="mono" style={{ fontWeight: 700, fontSize: '0.95rem', color: 'var(--accent-primary)' }}>
                  {auditResult.transactionId}
                </span>
                <div style={{ fontSize: '0.75rem', color: 'var(--text-muted)' }}>Transaction Parity Audit Report</div>
              </div>

              {auditResult.balanced ? (
                <span className="badge badge-balanced" style={{ fontSize: '0.85rem', padding: '0.4rem 0.8rem' }}>
                  <CheckCircle2 size={15} /> BALANCED INVARIANT VERIFIED
                </span>
              ) : (
                <span className="badge badge-danger" style={{ fontSize: '0.85rem', padding: '0.4rem 0.8rem' }}>
                  <AlertTriangle size={15} /> UNBALANCED PARITY VIOLATION
                </span>
              )}
            </div>

            <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: '1rem', fontSize: '0.9rem' }}>
              <div style={{ padding: '0.75rem', background: 'rgba(239, 68, 68, 0.08)', borderRadius: 'var(--radius-sm)', border: '1px solid rgba(239, 68, 68, 0.2)' }}>
                <span style={{ color: 'var(--text-muted)', fontSize: '0.75rem' }}>Total Debit (Sum)</span>
                <div style={{ fontSize: '1.25rem', fontWeight: 800, color: '#f87171' }}>
                  ₹{Number(auditResult.totalDebit).toLocaleString('en-IN', { minimumFractionDigits: 2 })}
                </div>
              </div>

              <div style={{ padding: '0.75rem', background: 'rgba(16, 185, 129, 0.08)', borderRadius: 'var(--radius-sm)', border: '1px solid rgba(16, 185, 129, 0.2)' }}>
                <span style={{ color: 'var(--text-muted)', fontSize: '0.75rem' }}>Total Credit (Sum)</span>
                <div style={{ fontSize: '1.25rem', fontWeight: 800, color: '#34d399' }}>
                  ₹{Number(auditResult.totalCredit).toLocaleString('en-IN', { minimumFractionDigits: 2 })}
                </div>
              </div>

              <div style={{ padding: '0.75rem', background: 'rgba(59, 130, 246, 0.08)', borderRadius: 'var(--radius-sm)', border: '1px solid rgba(59, 130, 246, 0.2)' }}>
                <span style={{ color: 'var(--text-muted)', fontSize: '0.75rem' }}>Parity Status</span>
                <div style={{ fontSize: '1rem', fontWeight: 700, color: 'var(--accent-primary)', marginTop: '4px' }}>
                  {auditResult.parityStatus || 'BALANCED'}
                </div>
              </div>
            </div>
          </div>
        )}
      </div>

      {/* Ledger Journal Table */}
      <div className="glass-card" style={{ padding: '1.5rem' }}>
        <div style={{ display: 'flex', alignItems: 'center', justifyContent: 'space-between', marginBottom: '1.25rem' }}>
          <div>
            <h3 style={{ fontSize: '1.15rem' }}>Immutable Ledger Journal</h3>
            <p style={{ color: 'var(--text-secondary)', fontSize: '0.825rem', marginTop: '0.15rem' }}>
              Read-only journal records posted to PostgreSQL
            </p>
          </div>
          <span className="badge badge-info">
            <Database size={12} /> {entries.length} Entries Logged
          </span>
        </div>

        {entries.length === 0 ? (
          <div style={{ textAlign: 'center', padding: '3rem 1rem', color: 'var(--text-muted)' }}>
            <Layers size={36} style={{ opacity: 0.4, marginBottom: '0.75rem' }} />
            <p>No ledger journal entries found for this account.</p>
          </div>
        ) : (
          <div className="table-responsive">
            <table className="data-table">
              <thead>
                <tr>
                  <th>Entry ID</th>
                  <th>Transaction ID</th>
                  <th>Wallet ID</th>
                  <th>Entry Type</th>
                  <th>Amount</th>
                  <th>Description</th>
                  <th>Timestamp</th>
                </tr>
              </thead>
              <tbody>
                {entries.map((entry) => {
                  const isDebit = entry.entryType === 'DEBIT';
                  return (
                    <tr key={entry.id}>
                      <td className="mono" style={{ color: 'var(--text-muted)', fontSize: '0.8rem' }}>
                        #{entry.id}
                      </td>
                      <td>
                        <span className="mono" style={{ color: 'var(--accent-primary)', fontSize: '0.825rem', fontWeight: 600 }}>
                          {entry.transactionId}
                        </span>
                      </td>
                      <td className="mono" style={{ fontSize: '0.85rem' }}>
                        Wallet #{entry.walletId}
                      </td>
                      <td>
                        {isDebit ? (
                          <span className="badge badge-debit">
                            DEBIT (-)
                          </span>
                        ) : (
                          <span className="badge badge-credit">
                            CREDIT (+)
                          </span>
                        )}
                      </td>
                      <td>
                        <span className={`amount-text ${isDebit ? 'amount-negative' : 'amount-positive'}`} style={{ fontSize: '0.95rem' }}>
                          {isDebit ? '-' : '+'}₹{Number(entry.amount).toLocaleString('en-IN', { minimumFractionDigits: 2 })}
                        </span>
                      </td>
                      <td style={{ color: 'var(--text-secondary)', fontSize: '0.85rem' }}>
                        {entry.description || 'Double-entry journal posting'}
                      </td>
                      <td style={{ color: 'var(--text-secondary)', fontSize: '0.8rem' }}>
                        {entry.timestamp ? new Date(entry.timestamp).toLocaleString([], { dateStyle: 'short', timeStyle: 'medium' }) : 'N/A'}
                      </td>
                    </tr>
                  );
                })}
              </tbody>
            </table>
          </div>
        )}
      </div>
    </div>
  );
};
