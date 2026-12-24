import React, { useState } from 'react';
import { useData } from '../../context/DataContext';

export default function DeleteDeviceModal({ isOpen, onClose, deviceCode }) {
  const { combinedDevices, deleteDevice } = useData();
  const [submitting, setSubmitting] = useState(false);

  if (!isOpen || !deviceCode) return null;

  const dev = combinedDevices.find(d => d.code === deviceCode);

  const handleConfirm = async () => {
    setSubmitting(true);
    try {
      await deleteDevice(deviceCode, dev?.arenaId);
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
            Excluir Óculos Fantasma?
          </h3>
          <button type="button" className="btn-modal-close" onClick={onClose}>&times;</button>
        </div>

        <div className="modal-body">
          <p style={{ fontSize: '0.875rem', color: 'var(--text-dark)', fontWeight: 600 }}>
            Tem certeza que deseja excluir o óculos "{dev?.displayName || deviceCode}" ({deviceCode})?
          </p>
          <p style={{ fontSize: '0.8125rem', color: 'var(--text-muted)', lineHeight: 1.4 }}>
            Esta ação removerá o registro do banco de dados (Firestore e Realtime Database). Use para limpar códigos antigos após reinstalação.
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
            {submitting ? 'Excluindo...' : 'Excluir Registro'}
          </button>
        </div>
      </div>
    </div>
  );
}
