import React, { useState, useEffect } from 'react';
import { useNavigate, Link } from 'react-router-dom';
import { walletService } from '../services/walletService';
import { transactionService } from '../services/transactionService';
import { ConfirmationModal } from '../components/ConfirmationModal';
import { AlertMessage } from '../components/ErrorMessage';
import { LoadingSpinner } from '../components/LoadingSpinner';
import { 
  ArrowRightLeft, 
  Send, 
  ShieldCheck, 
  Key, 
  CheckCircle2, 
  AlertCircle,
  HelpCircle,
  RefreshCw
} from 'lucide-react';

export const Transfer = () => {
  const navigate = useNavigate();
  const [wallet, setWallet] = useState(null);
  const [loading, setLoading] = useState(true);
  const [transferring, setTransferring] = useState(false);
  const [error, setError] = useState('');
  const [successTxn, setSuccessTxn] = useState(null);

  // Form Fields
  const [targetWalletId, setTargetWalletId] = useState('');
  const [amount, setAmount] = useState('');
  const [description, setDescription] = useState('P2P Transfer');
  const [idempotencyKey, setIdempotencyKey] = useState(() => 'idemp-' + crypto.randomUUID());

  // Modal State
  const [isConfirmOpen, setIsConfirmOpen] = useState(false);

  useEffect(() => {
    walletService.getMyWallet()
      .then(w => setWallet(w))
      .catch(err => {
        setError(err.friendlyMessage || 'Unable to load sender wallet. Please ensure your wallet exists.');
      })
      .finally(() => setLoading(false));
  }, []);

  const handleRegenerateKey = () => {
    setIdempotencyKey('idemp-' + crypto.randomUUID());
  };

  const handleOpenConfirm = (e) => {
    e.preventDefault();
    setError('');

    const transferAmount = parseFloat(amount);
    if (isNaN(transferAmount) || transferAmount <= 0) {
      setError('Please enter a valid transfer amount greater than 0');
      return;
    }

    if (!targetWalletId || targetWalletId.trim() === '') {
      setError('Please specify the recipient Wallet ID');
      return;
    }

    if (wallet && Number(targetWalletId) === Number(wallet.id)) {
      setError('Source and Destination wallet cannot be identical');
      return;
    }

    if (wallet && transferAmount > Number(wallet.balance)) {
      setError(`Insufficient balance. Your wallet balance is ₹${Number(wallet.balance).toFixed(2)}.`);
      return;
    }

    setIsConfirmOpen(true);
  };

  const handleExecuteTransfer = async () => {
    try {
      setTransferring(true);
      setError('');

      const payload = {
        sourceWalletId: Number(wallet.id),
        targetWalletId: Number(targetWalletId),
        amount: parseFloat(amount),
        currency: wallet.currency || 'INR',
        description: description || 'P2P Wallet Transfer'
      };

      const result = await transactionService.transfer(payload, idempotencyKey);
      setSuccessTxn(result);
      setIsConfirmOpen(false);

      // Refresh sender wallet balance in background
      try {
        const updatedWallet = await walletService.getMyWallet();
        setWallet(updatedWallet);
      } catch (e) {}

    } catch (err) {
      setIsConfirmOpen(false);
      setError(err.friendlyMessage || 'Transfer execution failed. Transaction rolled back safely.');
    } finally {
      setTransferring(false);
    }
  };

  if (loading) {
    return <LoadingSpinner text="Verifying source account and balance..." />;
  }

  return (
    <div className="page-wrapper" style={{ maxWidth: '800px' }}>
      <div style={{ marginBottom: '2rem' }}>
        <h1 style={{ fontSize: '1.75rem' }}>Transfer Money</h1>
        <p style={{ color: 'var(--text-secondary)', fontSize: '0.9rem', marginTop: '0.2rem' }}>
          Execute safe, idempotent fund transfers with automatic double-entry journal postings
        </p>
      </div>

      <AlertMessage type="error" message={error} onClose={() => setError('')} />

      {/* Success State View */}
      {successTxn ? (
        <div className="glass-card" style={{ padding: '2.5rem', textAlign: 'center', border: '1px solid rgba(16, 185, 129, 0.4)' }}>
          <div style={{
            width: '64px',
            height: '64px',
            borderRadius: '50%',
            background: 'var(--accent-success-bg)',
            display: 'inline-flex',
            alignItems: 'center',
            justifyContent: 'center',
            marginBottom: '1rem',
            boxShadow: '0 0 20px rgba(16, 185, 129, 0.3)'
          }}>
            <CheckCircle2 size={36} color="var(--accent-success)" />
          </div>

          <h2 style={{ fontSize: '1.5rem', color: 'var(--accent-success)', marginBottom: '0.25rem' }}>
            Transfer Completed Successfully!
          </h2>
          <p style={{ color: 'var(--text-secondary)', fontSize: '0.9rem', marginBottom: '1.75rem' }}>
            Money transferred safely and debited/credited across distributed ledgers.
          </p>

          <div style={{ background: 'var(--bg-secondary)', padding: '1.25rem', borderRadius: 'var(--radius-md)', textAlign: 'left', marginBottom: '1.75rem' }}>
            <div style={{ display: 'grid', gridTemplateColumns: '1fr 1fr', gap: '0.75rem', fontSize: '0.875rem' }}>
              <div>
                <span style={{ color: 'var(--text-muted)' }}>Transaction Reference:</span>
                <p className="mono" style={{ fontWeight: 700, color: 'var(--accent-primary)', margin: '2px 0 0' }}>{successTxn.id}</p>
              </div>
              <div>
                <span style={{ color: 'var(--text-muted)' }}>Amount Transferred:</span>
                <p style={{ fontWeight: 700, color: 'var(--accent-success)', margin: '2px 0 0' }}>
                  ₹{Number(successTxn.amount).toLocaleString('en-IN', { minimumFractionDigits: 2 })} {successTxn.currency}
                </p>
              </div>
              <div>
                <span style={{ color: 'var(--text-muted)' }}>Source Wallet:</span>
                <p style={{ fontWeight: 600, margin: '2px 0 0' }}>Wallet #{successTxn.sourceWalletId}</p>
              </div>
              <div>
                <span style={{ color: 'var(--text-muted)' }}>Destination Wallet:</span>
                <p style={{ fontWeight: 600, margin: '2px 0 0' }}>Wallet #{successTxn.targetWalletId}</p>
              </div>
            </div>
          </div>

          <div style={{ display: 'flex', gap: '1rem', justifyContent: 'center' }}>
            <button
              className="btn btn-primary"
              onClick={() => {
                setSuccessTxn(null);
                setAmount('');
                setTargetWalletId('');
                handleRegenerateKey();
              }}
            >
              Make Another Transfer
            </button>
            <Link to="/ledger" className="btn btn-secondary">
              View Double-Entry Ledger →
            </Link>
          </div>
        </div>
      ) : (
        /* Transfer Form */
        <div className="glass-card" style={{ padding: '2rem' }}>
          {/* Source Wallet Bar */}
          {wallet && (
            <div style={{
              display: 'flex',
              alignItems: 'center',
              justifyContent: 'space-between',
              padding: '1rem 1.25rem',
              background: 'rgba(59, 130, 246, 0.08)',
              border: '1px solid rgba(59, 130, 246, 0.2)',
              borderRadius: 'var(--radius-md)',
              marginBottom: '1.75rem'
            }}>
              <div>
                <span style={{ fontSize: '0.75rem', color: 'var(--text-muted)', textTransform: 'uppercase' }}>Transferring From</span>
                <div style={{ fontWeight: 700, fontSize: '1rem', color: 'var(--text-primary)' }}>
                  Wallet #{wallet.id}
                </div>
              </div>
              <div style={{ textAlign: 'right' }}>
                <span style={{ fontSize: '0.75rem', color: 'var(--text-muted)', textTransform: 'uppercase' }}>Current Balance</span>
                <div style={{ fontWeight: 800, fontSize: '1.2rem', color: 'var(--accent-success)' }}>
                  ₹{Number(wallet.balance).toLocaleString('en-IN', { minimumFractionDigits: 2 })}
                </div>
              </div>
            </div>
          )}

          <form onSubmit={handleOpenConfirm}>
            <div className="form-group">
              <label className="form-label">Recipient Wallet ID *</label>
              <input
                type="number"
                className="form-control"
                placeholder="e.g. 2 (Bob's Wallet)"
                value={targetWalletId}
                onChange={(e) => setTargetWalletId(e.target.value)}
                disabled={transferring}
                required
              />
              <span className="form-hint">Tip: Use Wallet ID <strong>3</strong> for Bob (₹5,000) in demo mode</span>
            </div>

            <div className="form-group">
              <label className="form-label">Amount (₹ INR) *</label>
              <div style={{ position: 'relative' }}>
                <span style={{ position: 'absolute', left: '12px', top: '50%', transform: 'translateY(-50%)', fontWeight: 700, color: 'var(--text-muted)' }}>₹</span>
                <input
                  type="number"
                  step="0.01"
                  min="0.01"
                  className="form-control"
                  style={{ paddingLeft: '2rem' }}
                  placeholder="1000.00"
                  value={amount}
                  onChange={(e) => setAmount(e.target.value)}
                  disabled={transferring}
                  required
                />
              </div>
            </div>

            <div className="form-group">
              <label className="form-label">Transaction Description</label>
              <input
                type="text"
                className="form-control"
                placeholder="e.g. Project Payment / Rent"
                value={description}
                onChange={(e) => setDescription(e.target.value)}
                disabled={transferring}
              />
            </div>

            {/* Idempotency Key Section */}
            <div className="form-group" style={{ marginTop: '1.5rem', padding: '1rem', background: 'var(--bg-secondary)', borderRadius: 'var(--radius-md)', border: '1px solid var(--border-color)' }}>
              <div style={{ display: 'flex', alignItems: 'center', justifyContent: 'space-between', marginBottom: '0.4rem' }}>
                <div style={{ display: 'flex', alignItems: 'center', gap: '0.4rem' }}>
                  <Key size={15} color="var(--accent-primary)" />
                  <label className="form-label" style={{ margin: 0, fontSize: '0.8rem', fontWeight: 600 }}>
                    Distributed Idempotency Key
                  </label>
                </div>
                <button
                  type="button"
                  onClick={handleRegenerateKey}
                  className="btn btn-outline btn-sm"
                  style={{ padding: '0.2rem 0.5rem', fontSize: '0.72rem' }}
                >
                  <RefreshCw size={12} /> Regenerate
                </button>
              </div>
              <input
                type="text"
                className="form-control mono"
                style={{ fontSize: '0.8rem', background: '#0a0f1d' }}
                value={idempotencyKey}
                onChange={(e) => setIdempotencyKey(e.target.value)}
                disabled={transferring}
              />
              <span className="form-hint" style={{ fontSize: '0.75rem' }}>
                Prevents duplicate money debits if network drops or user double-clicks submit.
              </span>
            </div>

            <button
              type="submit"
              className="btn btn-primary btn-lg"
              style={{ width: '100%', marginTop: '1.5rem' }}
              disabled={transferring || !wallet}
            >
              <Send size={18} />
              <span>Review & Execute Transfer</span>
            </button>
          </form>
        </div>
      )}

      {/* Confirmation Modal Safeguard */}
      <ConfirmationModal
        isOpen={isConfirmOpen}
        title="Confirm Funds Transfer"
        confirmText={transferring ? "Processing Transfer..." : "Confirm & Transfer ₹" + (amount || '0')}
        confirmVariant="success"
        loading={transferring}
        onConfirm={handleExecuteTransfer}
        onCancel={() => setIsConfirmOpen(false)}
      >
        <div style={{ display: 'flex', flexDirection: 'column', gap: '1rem' }}>
          <p style={{ color: 'var(--text-secondary)', fontSize: '0.9rem' }}>
            Please confirm the following transfer details before posting to the ledger:
          </p>

          <div style={{ background: 'var(--bg-secondary)', padding: '1rem', borderRadius: 'var(--radius-md)', display: 'flex', flexDirection: 'column', gap: '0.5rem', fontSize: '0.9rem' }}>
            <div style={{ display: 'flex', justifyContent: 'space-between' }}>
              <span style={{ color: 'var(--text-muted)' }}>From Account:</span>
              <span style={{ fontWeight: 600 }}>Wallet #{wallet?.id}</span>
            </div>
            <div style={{ display: 'flex', justifyContent: 'space-between' }}>
              <span style={{ color: 'var(--text-muted)' }}>To Account:</span>
              <span style={{ fontWeight: 600, color: 'var(--accent-primary)' }}>Wallet #{targetWalletId}</span>
            </div>
            <div style={{ display: 'flex', justifyContent: 'space-between' }}>
              <span style={{ color: 'var(--text-muted)' }}>Transfer Amount:</span>
              <span style={{ fontWeight: 800, color: 'var(--accent-success)' }}>
                ₹{parseFloat(amount || 0).toLocaleString('en-IN', { minimumFractionDigits: 2 })}
              </span>
            </div>
            <div style={{ display: 'flex', justifyContent: 'space-between' }}>
              <span style={{ color: 'var(--text-muted)' }}>Description:</span>
              <span>{description || 'P2P Transfer'}</span>
            </div>
          </div>

          <div style={{ display: 'flex', alignItems: 'center', gap: '0.5rem', color: 'var(--accent-warning)', fontSize: '0.8rem' }}>
            <AlertCircle size={15} />
            <span>This will immediately record immutable double-entry ledger postings.</span>
          </div>
        </div>
      </ConfirmationModal>
    </div>
  );
};
