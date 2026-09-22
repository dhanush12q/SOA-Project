import React, { useState, useEffect } from 'react';
import { useNavigate, Link } from 'react-router-dom';
import { walletService } from '../services/walletService';
import { AlertMessage } from '../components/ErrorMessage';
import { LoadingSpinner } from '../components/LoadingSpinner';
import { ArrowUpCircle, CheckCircle2, Wallet, AlertCircle } from 'lucide-react';

export const Withdraw = () => {
  const navigate = useNavigate();
  const [wallet, setWallet] = useState(null);
  const [amount, setAmount] = useState('');
  const [description, setDescription] = useState('Account Payout / Withdrawal');
  const [loading, setLoading] = useState(true);
  const [withdrawing, setWithdrawing] = useState(false);
  const [error, setError] = useState('');
  const [success, setSuccess] = useState('');

  useEffect(() => {
    walletService.getMyWallet()
      .then(w => setWallet(w))
      .catch(err => setError(err.friendlyMessage || 'Wallet not found'))
      .finally(() => setLoading(false));
  }, []);

  const handleWithdraw = async (e) => {
    e.preventDefault();
    const withdrawAmount = parseFloat(amount);
    if (isNaN(withdrawAmount) || withdrawAmount <= 0) {
      setError('Please enter a valid withdrawal amount greater than 0');
      return;
    }

    if (wallet && withdrawAmount > Number(wallet.balance)) {
      setError(`Insufficient balance. Maximum withdrawable amount is ₹${Number(wallet.balance).toFixed(2)}.`);
      return;
    }

    try {
      setWithdrawing(true);
      setError('');
      const updatedWallet = await walletService.withdraw(wallet.id, withdrawAmount, description);
      setWallet(updatedWallet);
      setSuccess(`Successfully withdrawn ₹${withdrawAmount.toLocaleString('en-IN', { minimumFractionDigits: 2 })}!`);
      setAmount('');
    } catch (err) {
      setError(err.friendlyMessage || 'Withdrawal failed.');
    } finally {
      setWithdrawing(false);
    }
  };

  if (loading) return <LoadingSpinner text="Connecting to wallet balance service..." />;

  return (
    <div className="page-wrapper" style={{ maxWidth: '640px' }}>
      <div style={{ marginBottom: '2rem' }}>
        <h1 style={{ fontSize: '1.75rem' }}>Withdraw Funds</h1>
        <p style={{ color: 'var(--text-secondary)', fontSize: '0.9rem', marginTop: '0.2rem' }}>
          Transfer funds out of your digital wallet account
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
            background: 'rgba(239, 68, 68, 0.08)',
            border: '1px solid rgba(239, 68, 68, 0.2)',
            borderRadius: 'var(--radius-md)',
            marginBottom: '1.5rem'
          }}>
            <div>
              <span style={{ fontSize: '0.75rem', color: 'var(--text-muted)', textTransform: 'uppercase' }}>Available Balance</span>
              <div style={{ fontWeight: 800, fontSize: '1.4rem', color: '#f87171' }}>
                ₹{Number(wallet.balance).toLocaleString('en-IN', { minimumFractionDigits: 2 })}
              </div>
            </div>
            <span className="badge badge-info">Wallet #{wallet.id}</span>
          </div>
        )}

        <form onSubmit={handleWithdraw}>
          <div className="form-group">
            <label className="form-label">Withdrawal Amount (₹ INR) *</label>
            <div style={{ position: 'relative' }}>
              <span style={{ position: 'absolute', left: '12px', top: '50%', transform: 'translateY(-50%)', fontWeight: 700, color: 'var(--text-muted)' }}>₹</span>
              <input
                type="number"
                step="0.01"
                min="1"
                className="form-control"
                style={{ paddingLeft: '2rem', fontSize: '1.1rem', fontWeight: 600 }}
                placeholder="500.00"
                value={amount}
                onChange={(e) => setAmount(e.target.value)}
                disabled={withdrawing}
                required
              />
            </div>
          </div>

          <div className="form-group">
            <label className="form-label">Reason / Destination</label>
            <input
              type="text"
              className="form-control"
              placeholder="e.g. Bank Account Transfer"
              value={description}
              onChange={(e) => setDescription(e.target.value)}
              disabled={withdrawing}
            />
          </div>

          <button
            type="submit"
            className="btn btn-danger btn-lg"
            style={{ width: '100%', marginTop: '1rem' }}
            disabled={withdrawing || !wallet || Number(wallet.balance) <= 0}
          >
            <ArrowUpCircle size={18} />
            {withdrawing ? 'Processing Withdrawal...' : 'Withdraw Funds'}
          </button>
        </form>
      </div>
    </div>
  );
};
