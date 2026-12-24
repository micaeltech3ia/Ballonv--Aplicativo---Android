import React, { useState } from 'react';
import { useAuth } from '../context/AuthContext';
import { useData } from '../context/DataContext';
import { useTheme } from '../context/ThemeContext';

export default function LoginScreen() {
  const { loginAdmin, loginOperator, enableDemo } = useAuth();
  const { arenas } = useData();
  const { isDark, toggleTheme } = useTheme();

  const [activeTab, setActiveTab] = useState('arena'); // 'arena' | 'admin'
  const [username, setUsername] = useState(localStorage.getItem('balloon_saved_user') || '');
  const [password, setPassword] = useState(localStorage.getItem('balloon_saved_pass') || '');
  const [showPassword, setShowPassword] = useState(false);
  const [remember, setRemember] = useState(true);
  const [loading, setLoading] = useState(false);
  const [errorMsg, setErrorMsg] = useState('');

  const handleSubmit = async (e) => {
    e.preventDefault();
    setErrorMsg('');
    setLoading(true);

    try {
      if (activeTab === 'admin') {
        if (!username.includes('@')) {
          // Se digitou sem @ na aba BalloonVR, tenta como operador antes de falhar
          try {
            await loginOperator(username, password, arenas, remember);
            return;
          } catch (_) {
            throw new Error('E-mail de administrador deve conter @ (ex: admin@balloonvr.com)');
          }
        }
        await loginAdmin(username, password, remember);
      } else {
        await loginOperator(username, password, arenas, remember);
      }
    } catch (err) {
      console.warn("Falha no login:", err);
      let friendly = err.message || "Erro ao efetuar login.";
      if (err.code === "auth/invalid-credential" || err.code === "auth/wrong-password" || err.code === "auth/user-not-found") {
        friendly = "E-mail ou senha incorretos.";
      } else if (err.code === "auth/invalid-email") {
        friendly = "Formato de e-mail inválido.";
      } else if (err.code === "auth/network-request-failed") {
        friendly = "Sem conexão com a internet. Verifique sua rede.";
      }
      setErrorMsg(friendly);
    } finally {
      setLoading(false);
    }
  };

  return (
    <div className="login-screen-wrapper">
      {/* Botão Flutuante de Dark Mode no Login */}
      <button
        type="button"
        className="btn-theme-toggle"
        onClick={toggleTheme}
        style={{
          position: 'absolute',
          top: '1.25rem',
          right: '1.25rem',
          zIndex: 10,
          background: 'rgba(30, 41, 59, 0.8)',
          borderColor: 'rgba(255, 255, 255, 0.2)',
          color: '#F8FAFC'
        }}
        title={isDark ? "Mudar para Modo Claro" : "Mudar para Modo Escuro"}
      >
        {isDark ? (
          <svg width="18" height="18" fill="none" stroke="currentColor" strokeWidth="2" viewBox="0 0 24 24">
            <path strokeLinecap="round" strokeLinejoin="round" d="M12 3v1m0 16v1m9-9h-1M4 12H3m15.364 6.364l-.707-.707M6.343 6.343l-.707-.707m12.728 0l-.707.707M6.343 17.657l-.707.707M16 12a4 4 0 11-8 0 4 4 0 018 0z" />
          </svg>
        ) : (
          <svg width="18" height="18" fill="none" stroke="currentColor" strokeWidth="2" viewBox="0 0 24 24">
            <path strokeLinecap="round" strokeLinejoin="round" d="M20.354 15.354A9 9 0 018.646 3.646 9.003 9.003 0 0012 21a9.003 9.003 0 008.354-5.646z" />
          </svg>
        )}
        <span className="theme-toggle-label">{isDark ? "Claro" : "Escuro"}</span>
      </button>

      <div className="login-card">
        <div className="login-logo-container">
          <img src="/assets/hot_air_balloon.svg" alt="Balloon VR Logo" />
        </div>

        <h1 className="login-title">BALLOON VR</h1>
        <p className="login-subtitle">
          {activeTab === 'arena' 
            ? 'Acesso do Operador da Arena' 
            : 'Acesso Administrativo Global (Firebase Auth)'}
        </p>

        {/* Alternador de Abas de Login */}
        <div className="login-tabs">
          <button
            type="button"
            className={`login-tab-btn ${activeTab === 'arena' ? 'active' : ''}`}
            onClick={() => {
              setActiveTab('arena');
              setErrorMsg('');
            }}
          >
            <svg width="16" height="16" fill="currentColor" viewBox="0 0 16 16">
              <path d="M8 8a3 3 0 1 0 0-6 3 3 0 0 0 0 6zm2-3a2 2 0 1 1-4 0 2 2 0 0 1 4 0zm4 8c0 1-1 1-1 1H3s-1 0-1-1 1-4 6-4 6 3 6 4zm-1-.004c-.001-.246-.154-.986-.832-1.664C11.516 10.68 10.289 10 8 10c-2.29 0-3.516.68-4.168 1.332-.678.678-.83 1.418-.832 1.664h10z"/>
            </svg>
            Arena
          </button>
          <button
            type="button"
            className={`login-tab-btn ${activeTab === 'admin' ? 'active' : ''}`}
            onClick={() => {
              setActiveTab('admin');
              setErrorMsg('');
            }}
          >
            <svg width="16" height="16" fill="currentColor" viewBox="0 0 16 16">
              <path d="M8 1a2 2 0 0 1 2 2v4H6V3a2 2 0 0 1 2-2zm3 6V3a3 3 0 0 0-6 0v4a2 2 0 0 0-2 2v5a2 2 0 0 0 2 2h6a2 2 0 0 0 2-2V9a2 2 0 0 0-2-2z"/>
            </svg>
            BalloonVR
          </button>
        </div>

        {/* Atalho de Arenas para o Operador/Colaborador */}
        {activeTab === 'arena' && arenas.length > 0 && (
          <div style={{ margin: '0 0 1rem', padding: '0.625rem 0.75rem', background: 'rgba(255,255,255,0.06)', borderRadius: '8px', border: '1px solid rgba(255,255,255,0.1)' }}>
            <span style={{ fontSize: '0.75rem', color: '#94A3B8', display: 'block', marginBottom: '0.4rem', fontWeight: 600 }}>
              Arenas encontradas (clique para autocompletar):
            </span>
            <div style={{ display: 'flex', flexWrap: 'wrap', gap: '0.4rem' }}>
              {arenas.map(a => (
                <button
                  key={a.id}
                  type="button"
                  onClick={() => {
                    setUsername(a.operatorUsername || '');
                    setPassword(a.operatorPassword || '');
                    setErrorMsg('');
                  }}
                  style={{
                    background: username === a.operatorUsername ? 'var(--brand-orange)' : 'rgba(255,255,255,0.12)',
                    color: '#FFFFFF',
                    border: 'none',
                    borderRadius: '4px',
                    padding: '0.25rem 0.5rem',
                    fontSize: '0.75rem',
                    fontWeight: 600,
                    cursor: 'pointer'
                  }}
                >
                  {a.name} ({a.operatorUsername || 'op'})
                </button>
              ))}
            </div>
          </div>
        )}

        {/* Banner de Erro */}
        {errorMsg && (
          <div className="login-error-banner" role="alert" style={{ marginBottom: '1rem', width: '100%' }}>
            <svg width="18" height="18" fill="currentColor" viewBox="0 0 16 16" style={{ flexShrink: 0 }}>
              <path d="M8 15A7 7 0 1 1 8 1a7 7 0 0 1 0 14zm0 1A8 8 0 1 0 8 0a8 8 0 0 0 0 16z"/>
              <path d="M7.002 11a1 1 0 1 1 2 0 1 1 0 0 1-2 0zM7.1 4.995a.905.905 0 1 1 1.8 0l-.35 3.507a.552.552 0 0 1-1.1 0L7.1 4.995z"/>
            </svg>
            <span>{errorMsg}</span>
          </div>
        )}

        {/* Formulário de Login */}
        <form className="login-form" onSubmit={handleSubmit} noValidate>
          <div className="form-group">
            <label className="form-label" htmlFor="login-username">
              {activeTab === 'arena' ? 'Usuário ou E-mail da Arena' : 'E-mail de Administrador'}
            </label>
            <div className="input-wrapper">
              <span className="input-icon-left">
                <svg width="16" height="16" fill="currentColor" viewBox="0 0 16 16">
                  <path d="M3 14s-1 0-1-1 1-4 6-4 6 3 6 4-1 1-1 1H3zm5-6a3 3 0 1 0 0-6 3 3 0 0 0 0 6z"/>
                </svg>
              </span>
              <input
                type={activeTab === 'admin' ? 'email' : 'text'}
                id="login-username"
                className="login-input"
                placeholder={activeTab === 'arena' ? 'ex: operador_gramado' : 'admin@balloonvr.com'}
                value={username}
                onChange={(e) => setUsername(e.target.value)}
                required
                autoComplete="username"
              />
            </div>
          </div>

          <div className="form-group">
            <label className="form-label" htmlFor="login-password">Senha</label>
            <div className="input-wrapper">
              <span className="input-icon-left">
                <svg width="16" height="16" fill="currentColor" viewBox="0 0 16 16">
                  <path d="M8 1a2 2 0 0 1 2 2v4H6V3a2 2 0 0 1 2-2zm3 6V3a3 3 0 0 0-6 0v4a2 2 0 0 0-2 2v5a2 2 0 0 0 2 2h6a2 2 0 0 0 2-2V9a2 2 0 0 0-2-2z"/>
                </svg>
              </span>
              <input
                type={showPassword ? 'text' : 'password'}
                id="login-password"
                className="login-input"
                placeholder="••••••••"
                value={password}
                onChange={(e) => setPassword(e.target.value)}
                required
                autoComplete="current-password"
              />
              <button
                type="button"
                className="input-icon-right"
                onClick={() => setShowPassword(!showPassword)}
                aria-label="Mostrar ou ocultar senha"
              >
                <svg width="16" height="16" fill="currentColor" viewBox="0 0 16 16">
                  <path d="M16 8s-3-5.5-8-5.5S0 8 0 8s3 5.5 8 5.5S16 8 16 8zM1.173 8a13.133 13.133 0 0 1 1.66-2.043C4.12 4.668 5.88 3.5 8 3.5c2.12 0 3.879 1.168 5.168 2.457A13.133 13.133 0 0 1 14.828 8c-.058.087-.122.183-.195.288-.335.48-.83 1.12-1.465 1.755C11.879 11.332 10.119 12.5 8 12.5c-2.12 0-3.879-1.168-5.168-2.457A13.134 13.134 0 0 1 1.172 8z"/>
                  <path d="M8 5.5a2.5 2.5 0 1 0 0 5 2.5 2.5 0 0 0 0-5zM4.5 8a3.5 3.5 0 1 1 7 0 3.5 3.5 0 0 1-7 0z"/>
                </svg>
              </button>
            </div>
          </div>

          <label className="remember-row">
            <input
              type="checkbox"
              checked={remember}
              onChange={(e) => setRemember(e.target.checked)}
            />
            <span>Lembrar credenciais neste dispositivo</span>
          </label>

          <button
            type="submit"
            className="btn-login-submit"
            disabled={loading}
          >
            {loading ? <div className="spinner" /> : <span>ACESSAR SISTEMA</span>}
          </button>

          <div style={{ marginTop: '1rem', textAlign: 'center' }}>
            <button
              type="button"
              onClick={enableDemo}
              style={{
                background: 'none',
                border: 'none',
                color: '#94A3B8',
                fontSize: '0.75rem',
                textDecoration: 'underline',
                cursor: 'pointer',
                transition: 'color 0.2s'
              }}
            >
              Visualizar com Dados de Exemplo (Modo Demonstração)
            </button>
          </div>
        </form>
      </div>
    </div>
  );
}
