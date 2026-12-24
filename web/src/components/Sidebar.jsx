import React from 'react';
import { useAuth } from '../context/AuthContext';
import { useData } from '../context/DataContext';
import { useTheme } from '../context/ThemeContext';

export default function Sidebar({ activeSection, onSelectSection, isOpen, onClose }) {
  const { currentUser, operatorSession, isAdmin, logout } = useAuth();
  const { arenas, combinedDevices } = useData();
  const { isDark, toggleTheme } = useTheme();

  const userDisplayName = operatorSession 
    ? operatorSession.username 
    : (currentUser?.email?.split('@')[0] || 'Admin');
    
  const userAvatar = userDisplayName.charAt(0).toUpperCase();

  const handleNavClick = (section) => {
    onSelectSection(section);
    if (onClose) onClose();
  };

  return (
    <>
      <div 
        className={`sidebar-backdrop ${isOpen ? 'active' : ''}`} 
        onClick={onClose} 
      />
      <aside className={`app-sidebar ${isOpen ? 'open' : ''}`}>
        <div className="sidebar-header">
          <div className="sidebar-brand-icon">
            <img src="/assets/hot_air_balloon.svg" alt="Balloon VR" />
          </div>
          <div className="sidebar-brand-text">
            <span className="sidebar-brand-title">Balloon VR</span>
            <span className="sidebar-brand-subtitle">Painel de Controle</span>
          </div>
        </div>

        {/* Card do Usuário Autenticado */}
        <div className="sidebar-user-card">
          <div className="user-avatar-circle">{userAvatar}</div>
          <div className="user-details">
            <span className="user-name">{userDisplayName}</span>
            <span className="user-role-badge">
              <span className="dot" />
              <span>
                {operatorSession 
                  ? `Operador (${operatorSession.arenaName})` 
                  : 'Administrador Global'}
              </span>
            </span>
          </div>
        </div>

        {/* Links de Navegação */}
        <nav className="sidebar-nav">
          <span className="sidebar-section-title">Gerenciamento</span>

          {isAdmin && (
            <button
              type="button"
              className={`nav-item ${activeSection === 'dashboard' ? 'active' : ''}`}
              onClick={() => handleNavClick('dashboard')}
            >
              <svg fill="none" stroke="currentColor" strokeWidth="2" viewBox="0 0 24 24">
                <path strokeLinecap="round" strokeLinejoin="round" d="M4 6a2 2 0 012-2h2a2 2 0 012 2v2a2 2 0 01-2 2H6a2 2 0 01-2-2V6zM14 6a2 2 0 012-2h2a2 2 0 012 2v2a2 2 0 01-2 2h-2a2 2 0 01-2-2V6zM4 16a2 2 0 012-2h2a2 2 0 012 2v2a2 2 0 01-2 2H6a2 2 0 01-2-2v-2zM14 16a2 2 0 012-2h2a2 2 0 012 2v2a2 2 0 01-2 2h-2a2 2 0 01-2-2v-2z"/>
              </svg>
              Dashboard
            </button>
          )}

          <button
            type="button"
            className={`nav-item ${activeSection === 'arenas' ? 'active' : ''}`}
            onClick={() => handleNavClick('arenas')}
          >
            <svg fill="none" stroke="currentColor" strokeWidth="2" viewBox="0 0 24 24">
              <path strokeLinecap="round" strokeLinejoin="round" d="M19 21V5a2 2 0 00-2-2H7a2 2 0 00-2 2v16m14 0h2m-2 0h-5m-9 0H3m2 0h5M9 7h1m-1 4h1m4-4h1m-1 4h1m-5 10v-5a1 1 0 011-1h2a1 1 0 011 1v5m-4 0h4"/>
            </svg>
            Arenas
            <span className="badge-count">{arenas.length}</span>
          </button>

          {isAdmin && (
            <button
              type="button"
              className={`nav-item ${activeSection === 'oculos' ? 'active' : ''}`}
              onClick={() => handleNavClick('oculos')}
            >
              <svg fill="none" stroke="currentColor" strokeWidth="2" viewBox="0 0 24 24">
                <path strokeLinecap="round" strokeLinejoin="round" d="M9.75 17L9 20l-1 1h8l-1-1-.75-3M3 13h18M5 17h14a2 2 0 002-2V5a2 2 0 00-2-2H5a2 2 0 00-2 2v10a2 2 0 002 2z"/>
              </svg>
              Óculos VR
              <span className="badge-count">{combinedDevices.length}</span>
            </button>
          )}

          {isAdmin && (
            <button
              type="button"
              className={`nav-item ${activeSection === 'destinos' ? 'active' : ''}`}
              onClick={() => handleNavClick('destinos')}
            >
              <svg fill="none" stroke="currentColor" strokeWidth="2" viewBox="0 0 24 24">
                <path strokeLinecap="round" strokeLinejoin="round" d="M14.752 11.168l-3.197-2.132A1 1 0 0010 9.87v4.263a1 1 0 001.555.832l3.197-2.132a1 1 0 000-1.664z"/>
                <path strokeLinecap="round" strokeLinejoin="round" d="M21 12a9 9 0 11-18 0 9 9 0 0118 0z"/>
              </svg>
              Destinos 360°
            </button>
          )}
        </nav>

        {/* Botão de Tema & Logout */}
        <div className="sidebar-footer" style={{ display: 'flex', flexDirection: 'column', gap: '0.5rem' }}>
          <button 
            type="button" 
            className="btn-sidebar-theme-toggle"
            onClick={toggleTheme}
            style={{
              display: 'flex',
              alignItems: 'center',
              gap: '0.75rem',
              width: '100%',
              padding: '0.625rem 0.875rem',
              borderRadius: '8px',
              border: '1px solid var(--border-light)',
              background: 'rgba(255, 255, 255, 0.05)',
              color: 'var(--text-slate)',
              fontSize: '0.8125rem',
              fontWeight: 600,
              cursor: 'pointer',
              transition: 'all 0.15s ease'
            }}
          >
            {isDark ? (
              <svg width="16" height="16" fill="none" stroke="currentColor" strokeWidth="2" viewBox="0 0 24 24">
                <path strokeLinecap="round" strokeLinejoin="round" d="M12 3v1m0 16v1m9-9h-1M4 12H3m15.364 6.364l-.707-.707M6.343 6.343l-.707-.707m12.728 0l-.707.707M6.343 17.657l-.707.707M16 12a4 4 0 11-8 0 4 4 0 018 0z" />
              </svg>
            ) : (
              <svg width="16" height="16" fill="none" stroke="currentColor" strokeWidth="2" viewBox="0 0 24 24">
                <path strokeLinecap="round" strokeLinejoin="round" d="M20.354 15.354A9 9 0 018.646 3.646 9.003 9.003 0 0012 21a9.003 9.003 0 008.354-5.646z" />
              </svg>
            )}
            <span>{isDark ? 'Modo Claro' : 'Dark Mode'}</span>
          </button>

          <button type="button" className="btn-logout" onClick={logout}>
            <svg width="16" height="16" fill="currentColor" viewBox="0 0 16 16">
              <path fillRule="evenodd" d="M10 12.5a.5.5 0 0 1-.5.5h-8a.5.5 0 0 1-.5-.5v-9a.5.5 0 0 1 .5-.5h8a.5.5 0 0 1 .5.5v2a.5.5 0 0 0 1 0v-2A1.5 1.5 0 0 0 9.5 2h-8A1.5 1.5 0 0 0 0 3.5v9A1.5 1.5 0 0 0 1.5 14h8a1.5 1.5 0 0 0 1.5-1.5v-2a.5.5 0 0 0-1 0v2z"/>
              <path fillRule="evenodd" d="M15.854 8.354a.5.5 0 0 0 0-.708l-3-3a.5.5 0 0 0-.708.708L14.293 7.5H5.5a.5.5 0 0 0 0 1h8.793l-2.147 2.146a.5.5 0 0 0 .708.708l3-3z"/>
            </svg>
            Sair da Conta
          </button>
        </div>
      </aside>
    </>
  );
}
