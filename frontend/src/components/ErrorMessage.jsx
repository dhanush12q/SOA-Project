import React from 'react';
import { AlertTriangle, XCircle, CheckCircle, Info } from 'lucide-react';

export const AlertMessage = ({ type = 'error', message, onClose }) => {
  if (!message) return null;

  const config = {
    error: {
      bg: 'var(--accent-danger-bg)',
      border: 'rgba(239, 68, 68, 0.3)',
      color: '#f87171',
      icon: <XCircle size={18} />
    },
    warning: {
      bg: 'var(--accent-warning-bg)',
      border: 'rgba(245, 158, 11, 0.3)',
      color: '#fbbf24',
      icon: <AlertTriangle size={18} />
    },
    success: {
      bg: 'var(--accent-success-bg)',
      border: 'rgba(16, 185, 129, 0.3)',
      color: '#34d399',
      icon: <CheckCircle size={18} />
    },
    info: {
      bg: 'var(--accent-info-bg)',
      border: 'rgba(6, 182, 212, 0.3)',
      color: '#38bdf8',
      icon: <Info size={18} />
    }
  };

  const current = config[type] || config.error;

  return (
    <div style={{
      background: current.bg,
      border: `1px solid ${current.border}`,
      color: current.color,
      padding: '0.85rem 1.15rem',
      borderRadius: 'var(--radius-md)',
      display: 'flex',
      alignItems: 'center',
      justifyContent: 'space-between',
      gap: '0.75rem',
      marginBottom: '1.25rem',
      fontSize: '0.9rem',
      fontWeight: 500
    }}>
      <div style={{ display: 'flex', alignItems: 'center', gap: '0.65rem' }}>
        {current.icon}
        <span>{message}</span>
      </div>
      {onClose && (
        <button
          onClick={onClose}
          style={{
            background: 'transparent',
            border: 'none',
            color: 'inherit',
            cursor: 'pointer',
            opacity: 0.7,
            padding: '2px'
          }}
        >
          ✕
        </button>
      )}
    </div>
  );
};
