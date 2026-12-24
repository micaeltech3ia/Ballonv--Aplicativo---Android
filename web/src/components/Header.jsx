import React, { useState, useEffect } from 'react';
import { useData } from '../context/DataContext';
import { useTheme } from '../context/ThemeContext';

export default function Header({ 
  title, 
  subtitle, 
  mapsUrl,
  showBackButton, 
  onBack, 
  onToggleMenu 
}) {
  const { balloonIndex, toggleBalloonIndex } = useData();
  const { isDark, toggleTheme } = useTheme();
  const [clockText, setClockText] = useState('');

  useEffect(() => {
    const updateTime = () => {
      const now = new Date();
      const day = String(now.getDate()).padStart(2, '0');
      const month = String(now.getMonth() + 1).padStart(2, '0');
      const hours = String(now.getHours()).padStart(2, '0');
      const minutes = String(now.getMinutes()).padStart(2, '0');
      setClockText(`Data de hoje • ${day}/${month} • ${hours}:${minutes}`);
    };

    updateTime();
    const timer = setInterval(updateTime, 1000);
    return () => clearInterval(timer);
  }, []);

  return (
    <header className="top-header-bar">
      <div className="header-left">
        <button
          type="button"
          className="btn-hamburger"
          onClick={onToggleMenu}
          aria-label="Abrir Menu"
        >
          <svg width="20" height="20" fill="none" stroke="currentColor" strokeWidth="2" viewBox="0 0 24 24">
            <path strokeLinecap="round" strokeLinejoin="round" d="M4 6h16M4 12h16M4 18h16"/>
          </svg>
        </button>

        <div className="header-title-box">
          <div className="header-title-row">
            {showBackButton && (
              <button
                type="button"
                className="btn-back-to-arenas"
                onClick={onBack}
              >
                <svg width="14" height="14" fill="none" stroke="currentColor" strokeWidth="2.5" viewBox="0 0 24 24">
                  <path strokeLinecap="round" strokeLinejoin="round" d="M15 19l-7-7 7-7"/>
                </svg>
                Arenas
              </button>
            )}
            <h2 className="header-main-title">{title}</h2>
          </div>
          {mapsUrl ? (
            <a 
              href={mapsUrl} 
              target="_blank" 
              rel="noopener noreferrer" 
              className="header-location-subtitle"
              style={{ textDecoration: 'none', color: 'var(--brand-cyan-dark)', display: 'inline-flex', alignItems: 'center', gap: '0.25rem' }}
              title="Abrir no Google Maps"
            >
              <span>{subtitle}</span>
            </a>
          ) : (
            <span className="header-location-subtitle">{subtitle}</span>
          )}
        </div>
      </div>

      <div className="header-right">
        {/* Botão de Alternância de Tema (Dark / Light Mode) */}
        <button
          type="button"
          className="btn-theme-toggle"
          onClick={toggleTheme}
          title={isDark ? "Mudar para Modo Claro" : "Mudar para Modo Escuro"}
          aria-label="Alternar Tema"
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
          <span className="theme-toggle-label">{isDark ? "Modo Claro" : "Dark Mode"}</span>
        </button>

        {/* Widget de Balão Ativo */}
        <div className="balloon-widget">
          <span className="balloon-widget-label">
            <img src="/assets/hot_air_balloon.svg" width="16" height="16" alt="" />
            Balão:
          </span>
          <span className={`balloon-badge-index ${balloonIndex === 1 ? 'amigos' : ''}`}>
            {balloonIndex === 1 ? 'Criando Amigos (1)' : 'Ar Quente (0)'}
          </span>
          <button
            type="button"
            className="btn-toggle-balloon"
            onClick={toggleBalloonIndex}
          >
            Alternar
          </button>
        </div>

        {/* Relógio Digital */}
        <div className="header-clock-date">
          <svg width="14" height="14" fill="currentColor" viewBox="0 0 16 16">
            <path d="M8 3.5a.5.5 0 0 0-1 0V9a.5.5 0 0 0 .252.434l3.5 2a.5.5 0 0 0 .496-.868L8 8.71V3.5z"/>
            <path d="M8 16A8 8 0 1 0 8 0a8 8 0 0 0 0 16zm7-8A7 7 0 1 1 1 8a7 7 0 0 1 14 0z"/>
          </svg>
          <span>{clockText}</span>
        </div>
      </div>
    </header>
  );
}
