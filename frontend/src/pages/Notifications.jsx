import React, { useState, useEffect } from 'react';
import { notificationService } from '../services/notificationService';
import { LoadingSpinner } from '../components/LoadingSpinner';
import { AlertMessage } from '../components/ErrorMessage';
import {
  Bell,
  CheckCircle2,
  ArrowRightLeft,
  ArrowDownCircle,
  ArrowUpCircle,
  AlertCircle,
  CheckCheck,
  RefreshCw,
  Clock
} from 'lucide-react';

export const Notifications = () => {
  const [notifications, setNotifications] = useState([]);
  const [loading, setLoading] = useState(true);
  const [refreshing, setRefreshing] = useState(false);
  const [error, setError] = useState('');

  const fetchNotifications = async () => {
    try {
      setError('');
      const data = await notificationService.getMyNotifications();
      setNotifications(data || []);
    } catch (err) {
      setError(err.friendlyMessage || 'Failed to fetch notifications.');
    } finally {
      setLoading(false);
      setRefreshing(false);
    }
  };

  useEffect(() => {
    fetchNotifications();
  }, []);

  const handleMarkRead = async (id) => {
    try {
      await notificationService.markAsRead(id);
      setNotifications(prev =>
        prev.map(n => (n.id === id ? { ...n, readStatus: true } : n))
      );
    } catch (err) {}
  };

  const handleMarkAllRead = async () => {
    try {
      await notificationService.markAllAsRead();
      setNotifications(prev => prev.map(n => ({ ...n, readStatus: true })));
    } catch (err) {}
  };

  const getIcon = (type) => {
    switch (type) {
      case 'TRANSFER_RECEIVED':
        return <ArrowDownCircle size={20} color="var(--accent-success)" />;
      case 'TRANSFER_SENT':
        return <ArrowRightLeft size={20} color="var(--accent-primary)" />;
      case 'DEPOSIT_SUCCESS':
        return <ArrowDownCircle size={20} color="var(--accent-success)" />;
      case 'WITHDRAWAL_SUCCESS':
        return <ArrowUpCircle size={20} color="var(--accent-danger)" />;
      default:
        return <Bell size={20} color="var(--accent-info)" />;
    }
  };

  if (loading) return <LoadingSpinner text="Connecting to notification journal service..." />;

  const unreadCount = notifications.filter(n => !n.readStatus).length;

  return (
    <div className="page-wrapper" style={{ maxWidth: '850px' }}>
      <div style={{ display: 'flex', alignItems: 'center', justifyContent: 'space-between', marginBottom: '2rem', flexWrap: 'wrap', gap: '1rem' }}>
        <div>
          <div style={{ display: 'flex', alignItems: 'center', gap: '0.6rem' }}>
            <Bell size={24} color="var(--accent-primary)" />
            <h1 style={{ fontSize: '1.75rem' }}>Financial Event Notifications</h1>
          </div>
          <p style={{ color: 'var(--text-secondary)', fontSize: '0.9rem', marginTop: '0.2rem' }}>
            Real-time notifications journal dispatched from distributed events
          </p>
        </div>

        <div style={{ display: 'flex', gap: '0.75rem' }}>
          {unreadCount > 0 && (
            <button onClick={handleMarkAllRead} className="btn btn-secondary btn-sm">
              <CheckCheck size={16} /> Mark All Read
            </button>
          )}
          <button
            onClick={() => {
              setRefreshing(true);
              fetchNotifications();
            }}
            className="btn btn-outline btn-sm"
            disabled={refreshing}
          >
            <RefreshCw size={15} style={{ animation: refreshing ? 'spin 1s linear infinite' : 'none' }} />
          </button>
        </div>
      </div>

      <AlertMessage type="error" message={error} onClose={() => setError('')} />

      {notifications.length === 0 ? (
        <div className="glass-card" style={{ textAlign: 'center', padding: '3.5rem 1rem', color: 'var(--text-muted)' }}>
          <Bell size={40} style={{ opacity: 0.3, marginBottom: '0.75rem' }} />
          <p>No notifications available yet.</p>
        </div>
      ) : (
        <div style={{ display: 'flex', flexDirection: 'column', gap: '0.75rem' }}>
          {notifications.map((notif) => (
            <div
              key={notif.id}
              className="glass-card"
              style={{
                padding: '1.25rem',
                background: notif.readStatus ? 'var(--bg-card)' : 'rgba(59, 130, 246, 0.08)',
                border: notif.readStatus ? '1px solid var(--border-color)' : '1px solid rgba(59, 130, 246, 0.3)',
                display: 'flex',
                alignItems: 'flex-start',
                gap: '1rem',
                transition: 'all 0.2s ease'
              }}
            >
              <div style={{
                padding: '0.6rem',
                borderRadius: 'var(--radius-md)',
                background: 'var(--bg-secondary)',
                display: 'flex',
                alignItems: 'center',
                justifyContent: 'center'
              }}>
                {getIcon(notif.type)}
              </div>

              <div style={{ flex: 1 }}>
                <div style={{ display: 'flex', alignItems: 'center', justifyContent: 'space-between', marginBottom: '0.25rem' }}>
                  <h4 style={{ fontSize: '0.95rem', fontWeight: 600 }}>{notif.title}</h4>
                  <span style={{ fontSize: '0.75rem', color: 'var(--text-muted)', display: 'flex', alignItems: 'center', gap: '3px' }}>
                    <Clock size={12} />
                    {notif.timestamp ? new Date(notif.timestamp).toLocaleString([], { dateStyle: 'short', timeStyle: 'short' }) : 'Recent'}
                  </span>
                </div>

                <p style={{ color: 'var(--text-secondary)', fontSize: '0.875rem', margin: '0 0 0.5rem 0' }}>
                  {notif.message}
                </p>

                <div style={{ display: 'flex', alignItems: 'center', justifyContent: 'space-between' }}>
                  {notif.referenceId && (
                    <span className="mono" style={{ fontSize: '0.75rem', color: 'var(--accent-primary)' }}>
                      Ref: {notif.referenceId}
                    </span>
                  )}

                  {!notif.readStatus && (
                    <button
                      onClick={() => handleMarkRead(notif.id)}
                      className="btn btn-outline btn-sm"
                      style={{ padding: '0.2rem 0.6rem', fontSize: '0.72rem' }}
                    >
                      Mark as read
                    </button>
                  )}
                </div>
              </div>
            </div>
          ))}
        </div>
      )}
    </div>
  );
};
