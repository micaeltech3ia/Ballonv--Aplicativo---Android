import React from 'react';
import { useData } from '../context/DataContext';

export default function ToastContainer() {
  const { toasts, removeToast } = useData();

  if (toasts.length === 0) return null;

  return (
    <div className="toast-container">
      {toasts.map(t => (
        <div key={t.id} className={`toast-item ${t.type}`}>
          <span>{t.message}</span>
          <button
            type="button"
            onClick={() => removeToast(t.id)}
            style={{ color: '#FFFFFF', opacity: 0.8, fontWeight: 700, marginLeft: '8px' }}
          >
            &times;
          </button>
        </div>
      ))}
    </div>
  );
}
