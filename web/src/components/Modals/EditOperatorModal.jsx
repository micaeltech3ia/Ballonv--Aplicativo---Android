import React, { useState, useEffect } from 'react';
import { useData } from '../../context/DataContext';

export default function EditOperatorModal({ isOpen, onClose, arena }) {
  const { updateOperatorCredentials } = useData();
  const [username, setUsername] = useState('');
  const [password, setPassword] = useState('');
  const [submitting, setSubmitting] = useState(false);

  useEffect(() => {
    if (arena) {
      setUsername(arena.operatorUsername || '');
      setPassword('');
    }
  }, [arena]);

  if (!isOpen || !arena) return null;

  const handleSubmit = async (e) => {
    e.preventDefault();
    setSubmitting(true);
    try {
      await updateOperatorCredentials(arena.id, username, password);
      onClose();
    } catch (_) {
      // toast will show error
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <div className="modal-overlay" onClick={onClose}>
      <div className="modal-card" onClick={(e) => e.stopPropagation()}>
        <div className="modal-header">
          <h3 className="modal-header-title">Editar Credenciais do Operador</h3>
          <button type="button" className="btn-modal-close" onClick={onClose}>&times;</button>
        </div>

        <form onSubmit={handleSubmit}>
          <div className="modal-body">
            <div className="form-group">
              <label className="form-label" style={{ color: 'var(--text-dark)' }}>Usuário do Operador</label>
              <input
                type="text"
                className="login-input"
                style={{ background: '#F8FAFC', color: 'var(--text-dark)', borderColor: 'var(--border-light)', paddingLeft: '1rem' }}
                value={username}
                onChange={(e) => setUsername(e.target.value)}
                required
              />
            </div>

            <div className="form-group">
              <label className="form-label" style={{ color: 'var(--text-dark)' }}>Nova Senha</label>
              <input
                type="password"
                className="login-input"
                style={{ background: '#F8FAFC', color: 'var(--text-dark)', borderColor: 'var(--border-light)', paddingLeft: '1rem' }}
                placeholder="Deixe em branco para manter a atual"
                value={password}
                onChange={(e) => setPassword(e.target.value)}
              />
            </div>
          </div>

          <div className="modal-footer">
            <button type="button" className="btn-modal-cancel" onClick={onClose}>Cancelar</button>
            <button type="submit" className="btn-modal-submit" disabled={submitting}>
              {submitting ? 'Salvando...' : 'Salvar Alterações'}
            </button>
          </div>
        </form>
      </div>
    </div>
  );
}
