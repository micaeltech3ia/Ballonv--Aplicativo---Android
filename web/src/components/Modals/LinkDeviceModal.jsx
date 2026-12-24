import React, { useState, useEffect } from 'react';
import { useData } from '../../context/DataContext';

export default function LinkDeviceModal({ 
  isOpen, 
  onClose, 
  preselectedArenaId = '',
  initialCode = '',
  initialDisplayName = '',
  initialArenaId = ''
}) {
  const { arenas, linkDeviceToArena } = useData();
  const [code, setCode] = useState('');
  const [displayName, setDisplayName] = useState('');
  const [targetArena, setTargetArena] = useState('');
  const [submitting, setSubmitting] = useState(false);
  const [errorMsg, setErrorMsg] = useState('');

  useEffect(() => {
    if (isOpen) {
      setCode(initialCode || '');
      setDisplayName(initialDisplayName || '');
      setTargetArena(initialArenaId || preselectedArenaId || (arenas.length > 0 ? arenas[0].id : ''));
      setErrorMsg('');
    }
  }, [isOpen, initialCode, initialDisplayName, initialArenaId, preselectedArenaId, arenas]);

  if (!isOpen) return null;

  const handleSubmit = async (e) => {
    e.preventDefault();
    setErrorMsg('');
    const sanitizedCode = code.trim().toUpperCase();
    if (sanitizedCode.length !== 6) {
      setErrorMsg('O código do óculos deve conter exatamente 6 caracteres.');
      return;
    }
    if (!targetArena) {
      setErrorMsg('Selecione uma arena de destino.');
      return;
    }

    setSubmitting(true);
    try {
      await linkDeviceToArena(sanitizedCode, targetArena, displayName.trim());
      onClose();
    } catch (err) {
      setErrorMsg(err.message || 'Erro ao vincular óculos.');
    } finally {
      setSubmitting(false);
    }
  };

  const selectedArenaObj = arenas.find(a => a.id === targetArena);

  return (
    <div className="modal-overlay" onClick={onClose}>
      <div className="modal-card" onClick={(e) => e.stopPropagation()} style={{ maxWidth: '440px' }}>
        <div className="modal-header">
          <div style={{ display: 'flex', alignItems: 'center', gap: '0.75rem' }}>
            <div style={{
              width: '38px',
              height: '38px',
              borderRadius: '10px',
              background: '#F1F5F9',
              display: 'flex',
              alignItems: 'center',
              justifyContent: 'center'
            }}>
              <img src="/assets/oculos_icon.svg" width="24" height="24" alt="Quest" />
            </div>
            <div>
              <h3 className="modal-header-title" style={{ fontSize: '1.0625rem' }}>
                Cadastrar / Vincular Óculos VR
              </h3>
              <span style={{ fontSize: '0.75rem', color: 'var(--text-muted)' }}>
                Defina o nome e o código gerado no óculos
              </span>
            </div>
          </div>
          <button type="button" className="btn-modal-close" onClick={onClose}>&times;</button>
        </div>

        <form onSubmit={handleSubmit}>
          <div className="modal-body" style={{ padding: '1.25rem 1.5rem', display: 'flex', flexDirection: 'column', gap: '1rem' }}>
            {/* Nome do Óculos */}
            <div className="form-group">
              <label className="form-label" style={{ fontWeight: 600, color: 'var(--text-dark)', marginBottom: '0.35rem' }}>
                Nome do Óculos:
              </label>
              <input
                type="text"
                className="login-input"
                style={{
                  background: 'var(--bg-dashboard)',
                  color: 'var(--text-dark)',
                  borderColor: 'var(--border-light)',
                  paddingLeft: '0.875rem'
                }}
                placeholder="Ex: Óculos 01"
                value={displayName}
                onChange={(e) => setDisplayName(e.target.value)}
              />
            </div>

            {/* Código de Identificação */}
            <div className="form-group">
              <label className="form-label" style={{ fontWeight: 600, color: 'var(--text-dark)', marginBottom: '0.35rem' }}>
                Código de Identificação do Produto (6 caracteres):
              </label>
              <input
                type="text"
                className="login-input"
                style={{
                  background: 'var(--bg-dashboard)',
                  color: 'var(--text-dark)',
                  borderColor: 'var(--border-light)',
                  fontFamily: 'monospace',
                  fontSize: '1.2rem',
                  fontWeight: 800,
                  textTransform: 'uppercase',
                  letterSpacing: '3px',
                  textAlign: 'center'
                }}
                placeholder="Ex: K7M2QX"
                maxLength={6}
                value={code}
                onChange={(e) => setCode(e.target.value.toUpperCase())}
                required
              />
              <span style={{ fontSize: '0.6875rem', color: 'var(--text-muted)', marginTop: '0.25rem' }}>
                Código alfanumérico exibido na tela inicial do headset Meta Quest
              </span>
            </div>

            {/* Selecionar Arena de Destino */}
            <div className="form-group">
              <label className="form-label" style={{ fontWeight: 600, color: 'var(--text-dark)', marginBottom: '0.35rem' }}>
                Selecionar Arena de Destino:
              </label>
              <select
                className="filter-select"
                style={{
                  width: '100%',
                  padding: '0.6875rem 0.875rem',
                  background: 'var(--bg-dashboard)',
                  color: 'var(--text-dark)',
                  borderColor: 'var(--border-light)',
                  borderRadius: '10px',
                  fontSize: '0.875rem',
                  fontWeight: 600
                }}
                value={targetArena}
                onChange={(e) => setTargetArena(e.target.value)}
                required
              >
                {arenas.length === 0 ? (
                  <option value="">Nenhuma arena cadastrada</option>
                ) : (
                  arenas.map(a => (
                    <option key={a.id} value={a.id}>
                      {a.name}
                    </option>
                  ))
                )}
              </select>
            </div>

            {errorMsg && (
              <div style={{
                color: '#DC2626',
                background: '#FEE2E2',
                padding: '0.5rem 0.75rem',
                borderRadius: '8px',
                fontSize: '0.75rem',
                fontWeight: 600
              }}>
                {errorMsg}
              </div>
            )}
          </div>

          <div className="modal-footer" style={{ padding: '1rem 1.5rem', background: '#F8FAFC', borderTop: '1px solid var(--border-light)' }}>
            <button
              type="button"
              className="btn-modal-cancel"
              onClick={onClose}
              disabled={submitting}
            >
              Cancelar
            </button>
            <button
              type="submit"
              className="btn-modal-submit"
              disabled={code.trim().length !== 6 || !targetArena || submitting}
              style={{
                background: 'var(--brand-navy)',
                color: '#FFFFFF',
                borderRadius: '8px',
                padding: '0.6rem 1.25rem',
                fontWeight: 700
              }}
            >
              {submitting ? 'Vinculando...' : 'Vincular à Arena'}
            </button>
          </div>
        </form>
      </div>
    </div>
  );
}
