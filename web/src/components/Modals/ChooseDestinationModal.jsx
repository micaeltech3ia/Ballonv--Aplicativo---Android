import React from 'react';
import { useData } from '../../context/DataContext';

export const PALETTE_GRADIENTS = [
  'linear-gradient(135deg, #0D47A1 0%, #1976D2 50%, #0288D1 100%)',
  'linear-gradient(135deg, #004D40 0%, #00796B 50%, #009688 100%)',
  'linear-gradient(135deg, #880E4F 0%, #AD1457 50%, #C2185B 100%)',
  'linear-gradient(135deg, #BF360C 0%, #E65100 50%, #F57C00 100%)',
  'linear-gradient(135deg, #4A148C 0%, #6A1B9A 50%, #7C3AED 100%)',
  'linear-gradient(135deg, #065F46 0%, #047857 50%, #10B981 100%)',
  'linear-gradient(135deg, #1E3A8A 0%, #2563EB 50%, #3B82F6 100%)',
  'linear-gradient(135deg, #701A75 0%, #86198F 50%, #A21CAF 100%)'
];

export function getDestinationGradient(name = '') {
  const clean = name.trim();
  if (!clean) return PALETTE_GRADIENTS[0];
  let hash = 0;
  for (let i = 0; i < clean.length; i++) {
    hash = (hash << 5) - hash + clean.charCodeAt(i);
    hash |= 0;
  }
  return PALETTE_GRADIENTS[Math.abs(hash) % PALETTE_GRADIENTS.length];
}

export default function ChooseDestinationModal({ 
  isOpen, 
  onClose, 
  arena, 
  targetCodes = [], 
  destinations = [] 
}) {
  const { sendChooseCollective } = useData();

  if (!isOpen) return null;

  const codesToApply = targetCodes.length > 0 ? targetCodes : (arena?.deviceCodes || []);

  const handleSelect = (destinationName) => {
    sendChooseCollective(codesToApply, destinationName);
    onClose();
  };

  return (
    <div className="modal-overlay" onClick={onClose}>
      <div className="modal-card" onClick={(e) => e.stopPropagation()} style={{ maxWidth: '580px' }}>
        <div className="modal-header">
          <div style={{ display: 'flex', alignItems: 'center', gap: '0.625rem' }}>
            <div style={{
              width: '32px',
              height: '32px',
              borderRadius: '8px',
              background: 'rgba(217, 119, 6, 0.12)',
              color: '#D97706',
              display: 'flex',
              alignItems: 'center',
              justifyContent: 'center'
            }}>
              <svg width="18" height="18" fill="none" stroke="currentColor" strokeWidth="2" viewBox="0 0 24 24">
                <circle cx="12" cy="12" r="10" />
                <polygon points="16.24 7.76 14.12 14.12 7.76 16.24 9.88 9.88 16.24 7.76" />
              </svg>
            </div>
            <div>
              <h3 className="modal-header-title">Escolher Destino Coletivo</h3>
              <span style={{ fontSize: '0.75rem', color: 'var(--text-muted)' }}>
                {codesToApply.length} óculos da arena selecionados
              </span>
            </div>
          </div>
          <button type="button" className="btn-modal-close" onClick={onClose}>&times;</button>
        </div>

        <div className="modal-body">
          <p style={{ fontSize: '0.8125rem', color: 'var(--text-slate)', marginBottom: '1rem' }}>
            Selecione a experiência ou rota para enviar simultaneamente a todos os óculos de <strong>{arena?.name || 'esta Arena'}</strong>:
          </p>

          <div style={{ display: 'flex', flexDirection: 'column', gap: '0.75rem' }}>
            {destinations.map((dest, idx) => (
              <button
                key={idx}
                type="button"
                className="destination-choice-card-btn"
                style={{
                  background: getDestinationGradient(dest.name || dest.title),
                  border: 'none',
                  borderRadius: '12px',
                  padding: '1rem 1.25rem',
                  color: '#FFFFFF',
                  cursor: 'pointer',
                  textAlign: 'left',
                  display: 'flex',
                  justifyContent: 'space-between',
                  alignItems: 'center',
                  boxShadow: '0 4px 12px rgba(0, 0, 0, 0.12)',
                  transition: 'all 0.18s ease'
                }}
                onClick={() => handleSelect(dest.name || dest.title)}
              >
                <div>
                  <div style={{ fontSize: '1rem', fontWeight: 800, marginBottom: '0.2rem' }}>
                    {dest.name || dest.title}
                  </div>
                  <div style={{ fontSize: '0.75rem', opacity: 0.9, fontWeight: 500 }}>
                    {dest.tag || 'Destino VR • 360°'}
                  </div>
                </div>

                <div style={{
                  display: 'flex',
                  alignItems: 'center',
                  gap: '0.4rem',
                  fontSize: '0.8125rem',
                  fontWeight: 700,
                  background: 'rgba(255, 255, 255, 0.22)',
                  padding: '0.45rem 0.85rem',
                  borderRadius: '8px',
                  backdropFilter: 'blur(4px)'
                }}>
                  <span>Enviar</span>
                  <svg width="14" height="14" fill="none" stroke="currentColor" strokeWidth="2.5" viewBox="0 0 24 24">
                    <path strokeLinecap="round" strokeLinejoin="round" d="M14 5l7 7m0 0l-7 7m7-7H3" />
                  </svg>
                </div>
              </button>
            ))}
          </div>
        </div>

        <div className="modal-footer">
          <button type="button" className="btn-modal-cancel" onClick={onClose}>
            Cancelar
          </button>
        </div>
      </div>
    </div>
  );
}
