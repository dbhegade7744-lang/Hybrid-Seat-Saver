import React from 'react';

export function ToastList({ toasts }) {
  if (!toasts.length) return null;
  return (
    <div className="toast-container" aria-live="polite">
      {toasts.map((t) => (
        <div key={t.id} className={`toast ${t.type || ''}`}>
          {t.message}
        </div>
      ))}
    </div>
  );
}
