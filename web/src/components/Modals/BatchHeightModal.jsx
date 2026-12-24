import React, { useState } from 'react';
import { useData } from '../../context/DataContext';

export default function BatchHeightModal({ isOpen, onClose, targetCodes = [] }) {
  const { updateArenaDevicesHeight } = useData();
  const [selectedMode, setSelectedMode] = useState('adulto');
  const [fineCm, setFineCm] = useState(0);

  if (!isOpen) return null;

  const handleFineAdjust = (delta) => {
    setFineCm(prev => Math.max(-30, Math.min(30, prev + delta)));
  };

  const handleApply = () => {
    updateArenaDevicesHeight(targetCodes, selectedMode, fineCm);
    onClose();
  };

  return (
    <div className="modal-overlay" onClick={onClose}>
      <div className="modal-card" onClick={(e) => e.stopPropagation()} style={{ maxWidth: '520px' }}>
        <div className="modal-header">
          <h3 className="modal-header-title">
            <svg width="20" height="20" fill="none" stroke="currentColor" strokeWidth="2" viewBox="0 0 24 24">
              <path strokeLinecap="round" strokeLinejoin="round" d="M7 16V4m0 0L3 8m4-4l4 4m6 4v8m0 0l4-4m-4 4l-4-4"/>
            </svg>
            Calibrar Altura da Arena
          </h3>
          <button type="button" className="btn-modal-close" onClick={onClose}>&times;</button>
        </div>

        <div className="modal-body">
          <p style={{ fontSize: '0.8125rem', color: 'var(--text-slate)', marginBottom: '0.75rem' }}>
            Selecione o perfil de altura para aplicar a <strong>todos os {targetCodes.length} óculos</strong> da arena simultaneamente:
          </p>

          <div style={{ display: 'grid', gridTemplateColumns: '1fr 1fr', gap: '0.625rem', marginBottom: '1.25rem' }}>
            <button
              type="button"
              className={`btn-height-mode ${selectedMode === 'crianca' ? 'active' : ''}`}
              style={{ padding: '0.875rem 0.5rem', fontSize: '0.8125rem' }}
              onClick={() => setSelectedMode('crianca')}
            >
              👶 Criança
            </button>
            <button
              type="button"
              className={`btn-height-mode ${selectedMode === 'adolescente' ? 'active' : ''}`}
              style={{ padding: '0.875rem 0.5rem', fontSize: '0.8125rem' }}
              onClick={() => setSelectedMode('adolescente')}
            >
              🧒 Jovem
            </button>
            <button
              type="button"
              className={`btn-height-mode ${selectedMode === 'adulto' ? 'active' : ''}`}
              style={{ padding: '0.875rem 0.5rem', fontSize: '0.8125rem' }}
              onClick={() => setSelectedMode('adulto')}
            >
              🧑 Adulto
            </button>
            <button
              type="button"
              className={`btn-height-mode ${selectedMode === 'sentado' ? 'active' : ''}`}
              style={{ padding: '0.875rem 0.5rem', fontSize: '0.8125rem' }}
              onClick={() => setSelectedMode('sentado')}
            >
              🪑 Sentado
            </button>
          </div>

          {/* Ajuste Fino Coletivo */}
          <div style={{
            background: 'var(--bg-dashboard)',
            padding: '1rem',
            borderRadius: '10px',
            border: '1px solid var(--border-light)'
          }}>
            <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: '0.75rem' }}>
              <span style={{ fontSize: '0.8125rem', fontWeight: 700, color: 'var(--text-dark)' }}>
                Ajuste Fino Coletivo
              </span>
              <span style={{
                fontSize: '0.875rem',
                fontWeight: 800,
                color: fineCm !== 0 ? 'var(--brand-orange)' : 'var(--text-slate)'
              }}>
                {fineCm > 0 ? `+${fineCm} cm` : `${fineCm} cm`}
              </span>
            </div>

            <div style={{ display: 'flex', alignItems: 'center', justifyContent: 'center', gap: '1rem' }}>
              <button
                type="button"
                className="btn-stepper"
                onClick={() => handleFineAdjust(-5)}
                disabled={fineCm <= -30}
                style={{ width: '48px', height: '40px', fontSize: '0.9375rem' }}
              >
                -5
              </button>

              <button
                type="button"
                onClick={() => setFineCm(0)}
                style={{
                  background: 'none',
                  border: '1px solid var(--border-light)',
                  padding: '0.4rem 0.75rem',
                  borderRadius: '6px',
                  fontSize: '0.75rem',
                  color: 'var(--text-muted)',
                  cursor: 'pointer'
                }}
              >
                Zerar
              </button>

              <button
                type="button"
                className="btn-stepper"
                onClick={() => handleFineAdjust(5)}
                disabled={fineCm >= 30}
                style={{ width: '48px', height: '40px', fontSize: '0.9375rem' }}
              >
                +5
              </button>
            </div>
          </div>
        </div>

        <div className="modal-footer">
          <button type="button" className="btn-modal-cancel" onClick={onClose}>Cancelar</button>
          <button type="button" className="btn-modal-submit" onClick={handleApply}>
            Aplicar Calibração Coletiva
          </button>
        </div>
      </div>
    </div>
  );
}
