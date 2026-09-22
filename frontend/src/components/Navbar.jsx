import React, { useState, useEffect } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { useAuth } from '../context/AuthContext';
import { notificationService } from '../services/notificationService';
import { 
  Wallet, 
  Bell, 
  User as UserIcon, 
  LogOut, 
  ShieldCheck, 
  Activity,
  Layers
} from 'lucide-react';

export const Navbar = () => {
  const { user, logout, isAdmin } = useAuth();
  const navigate = useNavigate();
  const [unreadCount, setUnreadCount] = useState(0);

  useEffect(() => {
    if (user) {
      notificationService.getUnreadCount()
        .then(count => setUnreadCount(count))
        .catch(() => {});
      
      const interval = setInterval(() => {
        notificationService.getUnreadCount()
          .then(count => setUnreadCount(count))
          .catch(() => {});
      }, 10000);

      return () => clearInterval(interval);
    }
  }, [user]);

  const handleLogout = () => {
    logout();
    navigate('/login');
  };

  return (
    <header style={{
      background: 'var(--bg-glass)',
      backdropFilter: 'blur(16px)',
      borderBottom: '1px solid var(--border-color)',
      padding: '0.85rem 2rem',
      display: 'flex',
      alignItems: 'center',
      justifyContent: 'space-between',
      position: 'sticky',
      top: 0,
      zIndex: 100
    }}>
      {/* Brand Logo */}
      <Link to="/dashboard" style={{ display: 'flex', alignItems: 'center', gap: '0.75rem', textDecoration: 'none' }}>
        <div style={{
          width: '38px',
          height: '38px',
          borderRadius: 'var(--radius-md)',
          background: 'linear-gradient(135deg, #3b82f6, #10b981)',
          display: 'flex',
          alignItems: 'center',
          justifyContent: 'center',
          boxShadow: '0 0 15px rgba(59, 130, 246, 0.4)'
        }}>
          <Wallet color="#ffffff" size={22} />
        </div>
        <div>
          <h2 style={{ fontSize: '1.2rem', fontWeight: 800, margin: 0, letterSpacing: '-0.03em', background: 'linear-gradient(135deg, #f8fafc, #94a3b8)', WebkitBackgroundClip: 'text', WebkitTextFillColor: 'transparent' }}>
            FinLedger
          </h2>
          <span style={{ fontSize: '0.68rem', color: 'var(--accent-success)', textTransform: 'uppercase', letterSpacing: '0.08em', fontWeight: 700 }}>
            Microservices SOA
          </span>
        </div>
      </Link>

      {/* Right Controls */}
      <div style={{ display: 'flex', alignItems: 'center', gap: '1.25rem' }}>
        {isAdmin && (
          <span className="badge badge-info" style={{ display: 'flex', alignItems: 'center', gap: '4px' }}>
            <ShieldCheck size={13} />
            ADMIN CONSOLE
          </span>
        )}

        {/* Notifications Icon */}
        <Link 
          to="/notifications" 
          style={{
            position: 'relative',
            color: 'var(--text-secondary)',
            padding: '0.45rem',
            borderRadius: 'var(--radius-md)',
            display: 'flex',
            alignItems: 'center',
            justifyContent: 'center',
            background: 'rgba(255, 255, 255, 0.03)',
            border: '1px solid var(--border-color)',
            transition: 'all 0.2s ease'
          }}
        >
          <Bell size={19} />
          {unreadCount > 0 && (
            <span style={{
              position: 'absolute',
              top: '-4px',
              right: '-4px',
              background: 'var(--accent-danger)',
              color: '#ffffff',
              fontSize: '0.65rem',
              fontWeight: 800,
              width: '18px',
              height: '18px',
              borderRadius: '50%',
              display: 'flex',
              alignItems: 'center',
              justifyContent: 'center',
              boxShadow: '0 0 8px rgba(239, 68, 68, 0.6)'
            }}>
              {unreadCount > 9 ? '9+' : unreadCount}
            </span>
          )}
        </Link>

        {/* User Card & Logout */}
        <div style={{ display: 'flex', alignItems: 'center', gap: '0.75rem', paddingLeft: '0.5rem', borderLeft: '1px solid var(--border-color)' }}>
          <Link to="/profile" style={{ display: 'flex', alignItems: 'center', gap: '0.65rem', textDecoration: 'none' }}>
            <div style={{
              width: '34px',
              height: '34px',
              borderRadius: 'var(--radius-full)',
              background: 'linear-gradient(135deg, #1e293b, #334155)',
              border: '1px solid var(--border-color)',
              display: 'flex',
              alignItems: 'center',
              justifyContent: 'center',
              color: 'var(--text-primary)',
              fontWeight: 700,
              fontSize: '0.85rem'
            }}>
              {user?.fullName ? user.fullName.charAt(0).toUpperCase() : <UserIcon size={16} />}
            </div>
            <div style={{ display: 'none', flexDirection: 'column' }} className="user-text-md">
              <span style={{ fontSize: '0.875rem', fontWeight: 600, color: 'var(--text-primary)' }}>
                {user?.fullName || user?.username || 'User'}
              </span>
              <span style={{ fontSize: '0.72rem', color: 'var(--text-muted)' }}>
                {user?.email}
              </span>
            </div>
          </Link>

          <button
            onClick={handleLogout}
            className="btn btn-outline btn-sm"
            title="Sign Out"
            style={{ padding: '0.45rem 0.65rem' }}
          >
            <LogOut size={16} />
          </button>
        </div>
      </div>
    </header>
  );
};
