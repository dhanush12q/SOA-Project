import React, { useState, useEffect } from 'react';
import { useNavigate, Link } from 'react-router-dom';
import { walletService } from '../services/walletService';
import { AlertMessage } from '../components/ErrorMessage';
import { LoadingSpinner } from '../components/LoadingSpinner';
import { ArrowDownCircle, CheckCircle2, Wallet, ArrowRight } from 'lucide-react';

export const Deposit = () => {
  const navigate = useNavigate();
  const [wallet, setWallet] = useState(null);
  const [amount, setAmount] = useState('');
  const [description, setDescription] = useState('Account Cash-in / Deposit');
  const [loading, setLoading] = useState(true);
  const [depositing, setDepositing] = useState(false);
  const [error, setError] = useState('');
  const [success, setSuccess] = useState('');

  useEffect(() => {
    walletService.getMyWallet()
      .then(w => setWallet(w))
      .catch(err => setError(err.friendlyMessage || 'Wallet not found'))
      .finally(() => setLoading(false));
  }, []);

  const handleDeposit = async (e) => {
    e.preventDefault();
    const depositAmount = parseFloat(amount);
    if (isNaN(depositAmount) || depositAmount <= 0) {
      setError('Please enter a valid deposit amount greater than 0');
      return;
    }

    try {
      setDepositing(true);
      setError('');
      const updatedWallet = await walletService.deposit(wallet.id, depositAmount, description);
      setWallet(updatedWallet);
      setSuccess(`Successfully credited ₹${depositAmount.toLocaleString('en-IN', { minimumFractionDigits: 2 })} to your wallet!`);
      setAmount('');
    } catch (err) {
      setError(err.friendlyMessage || 'Deposit failed.');
    } finally {
      setDepositing(false);
    }
  };

  if (loading) return <LoadingSpinner text="Connecting to wallet balance service..." />;

  return (
    <div className="page-wrapper" style={{ maxWidth: '640px' }}>
      <div style={{ marginBottom: '2rem' }}>
        <h1 style={{ fontSize: '1.75rem' }}>Deposit Funds</h1>
        <p style={{ color: 'var(--text-secondary)', fontSize: '0.9rem', marginTop: '0.2rem' }}>
          Add money to your verified digital wallet balance
        </p>
      </div>

      <AlertMessage type="error" message={error} onClose={() => setError('')} />
      <AlertMessage type="success" message={success} onClose={() => setSuccess('')} />

      <div className="glass-card" style={{ padding: '2rem' }}>
        {wallet && (
          <div style={{
            display: 'flex',
            alignItems: 'center',
            justifyContent: 'space-between',
            padding: '1rem',
            background: 'rgba(16, 185, 129, 0.08)',
            border: '1px solid rgba(16, 185, 129, 0.2)',
            borderRadius: 'var(--radius-md)',
            marginBottom: '1.5rem'
          }}>
            <div>
              <span style={{ fontSize: '0.75rem', color: 'var(--text-muted)', textTransform: 'uppercase' }}>Current Balance</span>
              <div style={{ fontWeight: 800, fontSize: '1.4rem', color: 'var(--accent-success)' }}>
                ₹{Number(wallet.balance).toLocaleString('en-IN', { minimumFractionDigits: 2 })}
              </div>
            </div>
            <span className="badge badge-success">Wallet #{wallet.id}</span>
          </div>
        )}

        <form onSubmit={handleDeposit}>
          <div className="form-group">
            <label className="form-label">Deposit Amount (₹ INR) *</label>
            <div style={{ position: 'relative' }}>
              <span style={{ position: 'absolute', left: '12px', top: '50%', transform: 'translateY(-50%)', fontWeight: 700, color: 'var(--text-muted)' }}>₹</span>
              <input
                type="number"
                step="0.01"
                min="1"
                className="form-control"
                style={{ paddingLeft: '2rem', fontSize: '1.1rem', fontWeight: 600 }}
                placeholder="10000.00"
                value={amount}
                onChange={(e) => setAmount(e.target.value)}
                disabled={depositing}
                required
              />
            </div>
          </div>

          <div className="form-group">
            <label className="form-label">Description / Reference</label>
            <input
              type="text"
              className="form-control"
              placeholder="e.g. Bank Top-up"
              value={description}
              onChange={(e) => setDescription(e.target.value)}
              disabled={depositing}
            />
          </div>

          <button
            type="submit"
            className="btn btn-success btn-lg"
            style={{ width: '100%', marginTop: '1rem' }}
            disabled={depositing || !wallet}
          >
            <ArrowDownCircle size={18} />
            {depositing ? 'Processing Deposit...' : 'Deposit Funds'}
          </button>
        </form>

        <div style={{ display: 'flex', gap: '0.5rem', marginTop: '1.25rem' }}>
          {[1000, 2000, 5000, 10000].map(val => (
            <button
              key={val}
              type="button"
              className="btn btn-secondary btn-sm"
              style={{ flex: 1 }}
              onClick={() => setAmount(val.toString())}
              disabled={depositing}
            >
              +₹{val.toLocaleString()}
            </button>
          ))}
        </div>
      </div>
    </div>
  );
};
