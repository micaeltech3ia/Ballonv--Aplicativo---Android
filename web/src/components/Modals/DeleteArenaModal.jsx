import React, { useState } from 'react';
import { useData } from '../../context/DataContext';

export default function DeleteArenaModal({ isOpen, onClose, arena, onDeleted }) {
  const { deleteArena } = useData();
  const [submitting, setSubmitting] = useState(false);

  if (!isOpen || !arena) return null;

  const handleConfirm = async () => {
    setSubmitting(true);
    try {
      await deleteArena(arena.id);
      if (onDeleted) onDeleted(arena.id);
      onClose();
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <div className="modal-overlay" onClick={onClose}>
      <div className="modal-card" onClick={(e) => e.stopPropagation()}>
        <div className="modal-header">
          <h3 className="modal-header-title" style={{ color: 'var(--status-red)' }}>
            <svg width="20" height="20" fill="currentColor" viewBox="0 0 16 16">
              <path d="M5.5 5.5A.5.5 0 0 1 6 6v6a.5.5 0 0 1-1 0V6a.5.5 0 0 1 .5-.5zm2.5 0a.5.5 0 0 1 .5.5v6a.5.5 0 0 1-1 0V6a.5.5 0 0 1 .5-.5zm3 .5a.5.5 0 0 0-1 0v6a.5.5 0 0 0 1 0V6z"/>
              <path fillRule="evenodd" d="M14.5 3a1 1 0 0 1-1 1H13v9a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2V4h-.5a1 1 0 0 1-1-1V2a1 1 0 0 1 1-1H6a1 1 0 0 1 1-1h2a1 1 0 0 1 1 1h3.5a1 1 0 0 1 1 1v1zM4.118 4 4 4.059V13a1 1 0 0 0 1 1h6a1 1 0 0 0 1-1V4.059L11.882 4H4.118zM2.5 3V2h11v1h-11z"/>
            </svg>
            Excluir Arena?
          </h3>
          <button type="button" className="btn-modal-close" onClick={onClose}>&times;</button>
        </div>

        <div className="modal-body">
          <p style={{ fontSize: '0.875rem', color: 'var(--text-dark)', fontWeight: 600 }}>
            Tem certeza de que deseja excluir a arena "{arena.name}"?
          </p>
          <p style={{ fontSize: '0.8125rem', color: 'var(--text-muted)', lineHeight: 1.4 }}>
            Esta ação removerá a arena. Os óculos vinculados continuarão cadastrados no sistema, mas ficarão sem arena associada.
          </p>
        </div>

        <div className="modal-footer">
          <button type="button" className="btn-modal-cancel" onClick={onClose}>Cancelar</button>
          <button
            type="button"
            className="btn-modal-submit btn-modal-danger"
            disabled={submitting}
            onClick={handleConfirm}
          >
            {submitting ? 'Excluindo...' : 'Excluir Arena'}
          </button>
        </div>
      </div>
    </div>
  );
}
