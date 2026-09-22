import React from 'react';
import { NavLink } from 'react-router-dom';
import { useAuth } from '../context/AuthContext';
import {
  LayoutDashboard,
  Wallet,
  ArrowRightLeft,
  ArrowDownCircle,
  ArrowUpCircle,
  History,
  BookOpenCheck,
  Bell,
  User,
  ShieldCheck,
  Activity
} from 'lucide-react';

export const Sidebar = () => {
  const { isAdmin } = useAuth();

  const navItems = [
    { to: '/dashboard', label: 'Dashboard', icon: <LayoutDashboard size={19} /> },
    { to: '/wallet', label: 'My Wallet', icon: <Wallet size={19} /> },
    { to: '/transfer', label: 'Transfer Money', icon: <ArrowRightLeft size={19} /> },
    { to: '/deposit', label: 'Deposit', icon: <ArrowDownCircle size={19} /> },
    { to: '/withdraw', label: 'Withdraw', icon: <ArrowUpCircle size={19} /> },
    { to: '/transactions', label: 'Transactions', icon: <History size={19} /> },
    { to: '/ledger', label: 'Double-Entry Ledger', icon: <BookOpenCheck size={19} /> },
    { to: '/notifications', label: 'Notifications', icon: <Bell size={19} /> },
    { to: '/profile', label: 'Profile & KYC', icon: <User size={19} /> },
  ];

  return (
    <aside style={{
      width: '260px',
      background: 'var(--bg-secondary)',
      borderRight: '1px solid var(--border-color)',
      display: 'flex',
      flexDirection: 'column',
      minHeight: 'calc(100vh - 65px)',
      padding: '1.25rem 0.85rem'
    }}>
      <div style={{ flex: 1, display: 'flex', flexDirection: 'column', gap: '0.35rem' }}>
        <div style={{
          fontSize: '0.7rem',
          fontWeight: 700,
          color: 'var(--text-muted)',
          textTransform: 'uppercase',
          letterSpacing: '0.08em',
          padding: '0.5rem 0.75rem',
          marginBottom: '0.25rem'
        }}>
          Financial Operations
        </div>

        {navItems.map((item) => (
          <NavLink
            key={item.to}
            to={item.to}
            style={({ isActive }) => ({
              display: 'flex',
              alignItems: 'center',
              gap: '0.75rem',
              padding: '0.7rem 0.85rem',
              borderRadius: 'var(--radius-md)',
              fontSize: '0.9rem',
              fontWeight: isActive ? 600 : 500,
              color: isActive ? '#ffffff' : 'var(--text-secondary)',
              background: isActive ? 'linear-gradient(90deg, rgba(59, 130, 246, 0.2), rgba(59, 130, 246, 0.05))' : 'transparent',
              borderLeft: isActive ? '3px solid var(--accent-primary)' : '3px solid transparent',
              textDecoration: 'none',
              transition: 'all 0.15s ease'
            })}
          >
            {item.icon}
            <span>{item.label}</span>
          </NavLink>
        ))}

        {isAdmin && (
          <>
            <div style={{
              fontSize: '0.7rem',
              fontWeight: 700,
              color: 'var(--accent-info)',
              textTransform: 'uppercase',
              letterSpacing: '0.08em',
              padding: '1.25rem 0.75rem 0.5rem',
              borderTop: '1px solid var(--border-color)',
              marginTop: '0.75rem'
            }}>
              Administration
            </div>

            <NavLink
              to="/admin"
              style={({ isActive }) => ({
                display: 'flex',
                alignItems: 'center',
                gap: '0.75rem',
                padding: '0.7rem 0.85rem',
                borderRadius: 'var(--radius-md)',
                fontSize: '0.9rem',
                fontWeight: isActive ? 600 : 500,
                color: isActive ? '#38bdf8' : 'var(--text-secondary)',
                background: isActive ? 'rgba(6, 182, 212, 0.15)' : 'transparent',
                borderLeft: isActive ? '3px solid var(--accent-info)' : '3px solid transparent',
                textDecoration: 'none',
                transition: 'all 0.15s ease'
              })}
            >
              <ShieldCheck size={19} />
              <span>Admin Console</span>
            </NavLink>
          </>
        )}
      </div>

      {/* Microservice Architecture Status Card */}
      <div className="glass-card" style={{ padding: '0.85rem', marginTop: '1.5rem', background: 'rgba(0, 0, 0, 0.2)' }}>
        <div style={{ display: 'flex', alignItems: 'center', gap: '0.5rem', marginBottom: '0.4rem' }}>
          <Activity size={14} color="var(--accent-success)" />
          <span style={{ fontSize: '0.75rem', fontWeight: 700, color: 'var(--accent-success)', textTransform: 'uppercase', letterSpacing: '0.05em' }}>
            System Resilient
          </span>
        </div>
        <p style={{ fontSize: '0.72rem', color: 'var(--text-muted)', margin: 0, lineHeight: 1.3 }}>
          Gateway: 8080 • JWT Auth • Distributed Ledger
        </p>
      </div>
    </aside>
  );
};
