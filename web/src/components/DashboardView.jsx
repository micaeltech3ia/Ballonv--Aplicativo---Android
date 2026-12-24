import React from 'react';
import { useData } from '../context/DataContext';

export default function DashboardView({ 
  onSelectArena, 
  onOpenCreateModal, 
  onOpenLinkModal 
}) {
  const { arenas, combinedDevices } = useData();

  const totalArenas = arenas.length;
  const totalDevices = combinedDevices.length;
  const online = combinedDevices.filter(d => d.online).length;
  const playing = combinedDevices.filter(d => d.isPlaying).length;
  const ready = combinedDevices.filter(d => d.online && d.status === 'menu' && !d.isPlaying).length;
  const offline = totalDevices - online;
  const unlinked = combinedDevices.filter(d => !d.arenaId).length;

  return (
    <div className="tab-content-container">
      {/* KPIs Principais */}
      <div className="kpi-grid">
        <div className="kpi-card blue">
          <div className="kpi-card-header">
            <span className="kpi-title">Arenas Ativas</span>
            <span className="kpi-dot" />
          </div>
          <span className="kpi-value">{totalArenas}</span>
          <span className="kpi-subtext">Unidades cadastradas</span>
        </div>

        <div className="kpi-card green">
          <div className="kpi-card-header">
            <span className="kpi-title">Óculos Online</span>
            <span className="kpi-dot" />
          </div>
          <span className="kpi-value">{online}</span>
          <span className="kpi-subtext">Conectados agora</span>
        </div>

        <div className="kpi-card purple">
          <div className="kpi-card-header">
            <span className="kpi-title">Em Reprodução</span>
            <span className="kpi-dot" />
          </div>
          <span className="kpi-value">{playing}</span>
          <span className="kpi-subtext">Experiência ativa</span>
        </div>

        <div className="kpi-card green">
          <div className="kpi-card-header">
            <span className="kpi-title">Prontos no Menu</span>
            <span className="kpi-dot" />
          </div>
          <span className="kpi-value">{ready}</span>
          <span className="kpi-subtext">Aguardando play</span>
        </div>

        <div className="kpi-card gray">
          <div className="kpi-card-header">
            <span className="kpi-title">Desconectados</span>
            <span className="kpi-dot" />
          </div>
          <span className="kpi-value">{offline}</span>
          <span className="kpi-subtext">Headsets desligados</span>
        </div>

        <div className="kpi-card amber">
          <div className="kpi-card-header">
            <span className="kpi-title">Sem Arena</span>
            <span className="kpi-dot" />
          </div>
          <span className="kpi-value">{unlinked}</span>
          <span className="kpi-subtext">Não associados</span>
        </div>
      </div>

      {/* Ações Rápidas */}
      <div className="action-filter-bar">
        <div className="filter-group">
          <h3 style={{ fontSize: '1rem', fontWeight: 800, color: 'var(--text-dark)' }}>
            Resumo das Unidades Operacionais
          </h3>
        </div>
        <div className="collective-actions-group">
          <button
            type="button"
            className="btn-collective btn-collective-link"
            onClick={onOpenCreateModal}
          >
            <svg width="14" height="14" fill="none" stroke="currentColor" strokeWidth="2.5" viewBox="0 0 24 24">
              <path strokeLinecap="round" strokeLinejoin="round" d="M12 4v16m8-8H4"/>
            </svg>
            Nova Arena
          </button>
          <button
            type="button"
            className="btn-collective btn-collective-height"
            onClick={onOpenLinkModal}
          >
            <svg width="14" height="14" fill="none" stroke="currentColor" strokeWidth="2.5" viewBox="0 0 24 24">
              <path strokeLinecap="round" strokeLinejoin="round" d="M12 4v16m8-8H4"/>
            </svg>
            Vincular Óculos
          </button>
        </div>
      </div>

      {/* Grid Resumida de Arenas */}
      <div className="arenas-grid">
        {arenas.map(arena => {
          const codes = new Set((arena.deviceCodes || []).map(c => c.toUpperCase()));
          const devs = combinedDevices.filter(d => codes.has(d.code) || d.arenaId === arena.id);
          const onl = devs.filter(d => d.online).length;

          return (
            <div
              key={arena.id}
              className="arena-card"
              onClick={() => onSelectArena(arena.id)}
            >
              <div className="arena-card-top">
                <h3 className="arena-card-title">{arena.name}</h3>
                <span className="arena-badge-capacity">
                  {devs.length}/{arena.maxDevices} Óculos
                </span>
              </div>
              <div style={{ fontSize: '0.8125rem', color: 'var(--text-muted)' }}>
                {onl} conectados agora • Operador: <strong>{arena.operatorUsername || '—'}</strong>
              </div>
              <button
                type="button"
                className="btn-enter-arena"
                style={{ marginTop: '0.75rem' }}
              >
                Gerenciar Arena ↗
              </button>
            </div>
          );
        })}
      </div>
    </div>
  );
}
