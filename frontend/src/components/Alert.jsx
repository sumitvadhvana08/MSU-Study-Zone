import React from 'react';
import { CloseIcon } from './Icons';

export default function Alert({ type = 'danger', message, onClose }) {
  if (!message) return null;

  return (
    <div
      className={`alert alert-${type}${onClose ? ' alert-dismissible' : ''}`}
      role={type === 'danger' ? 'alert' : 'status'}
      aria-live="polite"
    >
      <span>{message}</span>
      {onClose && (
        <button
          type="button"
          onClick={onClose}
          className="alert-close"
          aria-label="Dismiss message"
        >
          <CloseIcon size={16} />
        </button>
      )}
    </div>
  );
}
