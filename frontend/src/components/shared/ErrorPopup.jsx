import React, { useEffect } from 'react';
import { motion } from 'framer-motion';
import { AlertTriangle, X } from 'lucide-react';

/**
 * Extract a clear, uppercase message from an auth API error, mapping 401/403
 * login failures to an explicit incorrect-credentials prompt.
 */
export const getAuthErrorMessage = (err) => {
  const status = err?.response?.status;
  if (status === 401 || status === 403) {
    return 'INCORRECT EMAIL ID OR PASSWORD. PLEASE CHECK YOUR CREDENTIALS AND TRY AGAIN.';
  }
  const rawMsg = err?.response?.data?.message || err?.response?.data || err?.message;
  return typeof rawMsg === 'string' && rawMsg.trim()
    ? rawMsg.toUpperCase()
    : 'AUTHENTICATION FAILED.';
};

/**
 * Centered modal popup for surfacing authentication and credential errors.
 */
const ErrorPopup = ({ title = 'LOGIN FAILED', message, onClose }) => {
  useEffect(() => {
    const onKeyDown = (e) => {
      if (e.key === 'Escape') onClose();
    };
    window.addEventListener('keydown', onKeyDown);
    return () => window.removeEventListener('keydown', onKeyDown);
  }, [onClose]);

  if (!message) return null;

  return (
    <motion.div
      role="alertdialog"
      aria-modal="true"
      aria-labelledby="auth-error-popup-title"
      initial={{ opacity: 0 }}
      animate={{ opacity: 1 }}
      exit={{ opacity: 0 }}
      transition={{ duration: 0.1, ease: 'linear' }}
      onClick={onClose}
      style={{
        position: 'fixed',
        inset: 0,
        zIndex: 1000,
        display: 'flex',
        alignItems: 'center',
        justifyContent: 'center',
        background: 'rgba(0, 0, 0, 0.85)',
        padding: '1.5rem',
      }}
    >
      <motion.div
        initial={{ opacity: 0, y: 12 }}
        animate={{ opacity: 1, y: 0 }}
        exit={{ opacity: 0, y: 12 }}
        transition={{ duration: 0.1, ease: 'linear' }}
        onClick={(e) => e.stopPropagation()}
        style={{
          width: '100%',
          maxWidth: '420px',
          background: 'var(--anchor)',
          border: '2px solid var(--pop)',
          boxShadow: '10px 10px 0px var(--ink)',
        }}
      >
        <div
          style={{
            padding: '1.25rem 1.5rem',
            borderBottom: '1px solid var(--dim-border)',
            display: 'flex',
            alignItems: 'center',
            justifyContent: 'space-between',
          }}
        >
          <div style={{ display: 'flex', alignItems: 'center', gap: '0.625rem' }}>
            <AlertTriangle size={15} color="var(--pop)" />
            <span
              id="auth-error-popup-title"
              style={{
                fontFamily: "'IBM Plex Mono', monospace",
                fontSize: '0.5625rem',
                fontWeight: 700,
                letterSpacing: '0.16em',
                textTransform: 'uppercase',
                color: 'var(--pop)',
              }}
            >
              {title}
            </span>
          </div>
          <button
            type="button"
            onClick={onClose}
            aria-label="Close error popup"
            style={{
              background: 'transparent',
              border: '1px solid var(--dim-border)',
              color: 'var(--structure)',
              width: '1.75rem',
              height: '1.75rem',
              display: 'flex',
              alignItems: 'center',
              justifyContent: 'center',
              cursor: 'pointer',
            }}
          >
            <X size={12} />
          </button>
        </div>

        <div style={{ padding: '1.5rem' }}>
          <p
            style={{
              fontFamily: "'IBM Plex Mono', monospace",
              fontSize: '0.6875rem',
              color: 'var(--structure)',
              lineHeight: 1.7,
              letterSpacing: '0.04em',
              marginBottom: '1.5rem',
            }}
          >
            {message}
          </p>
          <button
            id="error-popup-dismiss"
            type="button"
            onClick={onClose}
            className="grit-btn"
            style={{
              width: '100%',
              height: '2.75rem',
              background: 'var(--pop)',
              border: '2px solid var(--pop)',
              color: 'var(--anchor)',
              fontFamily: "'IBM Plex Mono', monospace",
              fontSize: '0.5625rem',
              fontWeight: 700,
              letterSpacing: '0.14em',
              textTransform: 'uppercase',
              boxShadow: 'var(--shadow-sm)',
              cursor: 'pointer',
            }}
          >
            TRY AGAIN
          </button>
        </div>
      </motion.div>
    </motion.div>
  );
};

export default ErrorPopup;
