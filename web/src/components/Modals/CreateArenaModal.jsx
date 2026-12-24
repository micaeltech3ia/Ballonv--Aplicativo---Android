import React, { useState } from 'react';
import { useData } from '../../context/DataContext';

export default function CreateArenaModal({ isOpen, onClose }) {
  const { createArena } = useData();
  const [name, setName] = useState('');
  const [maps, setMaps] = useState('');
  const [capacity, setCapacity] = useState(4);
  const [user, setUser] = useState('');
  const [pass, setPass] = useState('');
  const [submitting, setSubmitting] = useState(false);

  if (!isOpen) return null;

  const handleSubmit = async (e) => {
    e.preventDefault();
    setSubmitting(true);
    try {
      await createArena(name, maps, capacity, user, pass);
      setName('');
      setMaps('');
      setCapacity(4);
      setUser('');
      setPass('');
      onClose();
    } catch (_) {
      // toast will display error
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <div className="modal-overlay" onClick={onClose}>
      <div className="modal-card" onClick={(e) => e.stopPropagation()}>
        <div className="modal-header">
          <h3 className="modal-header-title">
            <svg width="20" height="20" fill="none" stroke="currentColor" strokeWidth="2" viewBox="0 0 24 24">
              <path strokeLinecap="round" strokeLinejoin="round" d="M19 21V5a2 2 0 00-2-2H7a2 2 0 00-2 2v16m14 0h2m-2 0h-5m-9 0H3m2 0h5"/>
            </svg>
            Cadastrar Nova Arena
          </h3>
          <button type="button" className="btn-modal-close" onClick={onClose}>&times;</button>
        </div>

        <form onSubmit={handleSubmit}>
          <div className="modal-body">
            <div className="form-group">
              <label className="form-label" style={{ color: 'var(--text-dark)' }}>Nome da Arena *</label>
              <input
                type="text"
                className="login-input"
                style={{ background: '#F8FAFC', color: 'var(--text-dark)', borderColor: 'var(--border-light)', paddingLeft: '1rem' }}
                placeholder="ex: Arena Gramado Centro"
                value={name}
                onChange={(e) => setName(e.target.value)}
                required
              />
            </div>

            <div className="form-group">
              <label className="form-label" style={{ color: 'var(--text-dark)' }}>Link do Google Maps / Endereço</label>
              <input
                type="url"
                className="login-input"
                style={{ background: '#F8FAFC', color: 'var(--text-dark)', borderColor: 'var(--border-light)', paddingLeft: '1rem' }}
                placeholder="https://maps.google.com/..."
                value={maps}
                onChange={(e) => setMaps(e.target.value)}
              />
            </div>

            <div className="form-group">
              <label className="form-label" style={{ color: 'var(--text-dark)' }}>Quantidade de Óculos (Capacidade)</label>
              <div className="stepper-input-container">
                <button
                  type="button"
                  className="btn-stepper-control"
                  onClick={() => setCapacity(c => Math.max(1, c - 1))}
                >
                  -
                </button>
                <input
                  type="text"
                  className="stepper-value-input"
                  value={capacity}
                  readOnly
                />
                <button
                  type="button"
                  className="btn-stepper-control"
                  onClick={() => setCapacity(c => Math.min(20, c + 1))}
                >
                  +
                </button>
              </div>
            </div>

            <div className="form-group">
              <label className="form-label" style={{ color: 'var(--text-dark)' }}>Usuário / Login do Operador *</label>
              <input
                type="text"
                className="login-input"
                style={{ background: '#F8FAFC', color: 'var(--text-dark)', borderColor: 'var(--border-light)', paddingLeft: '1rem' }}
                placeholder="ex: operador_gramado"
                value={user}
                onChange={(e) => setUser(e.target.value)}
                required
              />
            </div>

            <div className="form-group">
              <label className="form-label" style={{ color: 'var(--text-dark)' }}>Senha do Operador *</label>
              <input
                type="password"
                className="login-input"
                style={{ background: '#F8FAFC', color: 'var(--text-dark)', borderColor: 'var(--border-light)', paddingLeft: '1rem' }}
                placeholder="Mínimo 6 caracteres"
                value={pass}
                onChange={(e) => setPass(e.target.value)}
                required
              />
            </div>
          </div>

          <div className="modal-footer">
            <button type="button" className="btn-modal-cancel" onClick={onClose}>Cancelar</button>
            <button type="submit" className="btn-modal-submit" disabled={submitting}>
              {submitting ? 'Criando...' : 'Criar Arena'}
            </button>
          </div>
        </form>
      </div>
    </div>
  );
}
