import React, { useState } from 'react';
import { useData } from '../context/DataContext';

export default function ArenasView({ 
  onSelectArena, 
  onOpenCreateModal, 
  onOpenEditOperatorModal, 
  onOpenDeleteArenaModal 
}) {
  const { arenas, combinedDevices } = useData();
  const [searchQuery, setSearchQuery] = useState('');

  const query = searchQuery.toLowerCase().trim();
  const filtered = arenas.filter(a => 
    !query || 
    a.name.toLowerCase().includes(query) || 
    (a.googleMapsUrl && a.googleMapsUrl.toLowerCase().includes(query))
  );

  return (
    <div className="tab-content-container">
      {/* Barra de Ações de Arenas */}
      <div className="action-filter-bar">
        <div className="filter-group">
          <div className="search-box">
            <svg width="16" height="16" fill="currentColor" viewBox="0 0 16 16">
              <path d="M11.742 10.344a6.5 6.5 0 1 0-1.397 1.398h-.001c.03.04.062.078.098.115l3.85 3.85a1 1 0 0 0 1.415-1.414l-3.85-3.85a1.007 1.007 0 0 0-.115-.1zM12 6.5a5.5 5.5 0 1 1-11 0 5.5 5.5 0 0 1 11 0z"/>
            </svg>
            <input
              type="text"
              className="search-input"
              placeholder="Buscar arena por nome ou endereço..."
              value={searchQuery}
              onChange={(e) => setSearchQuery(e.target.value)}
            />
          </div>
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
        </div>
      </div>

      {/* Grid de Arenas ou Empty State */}
      {arenas.length === 0 ? (
        <div className="empty-state-card">
          <div className="empty-state-icon">
            <svg width="32" height="32" fill="none" stroke="currentColor" strokeWidth="1.5" viewBox="0 0 24 24">
              <path strokeLinecap="round" strokeLinejoin="round" d="M19 21V5a2 2 0 00-2-2H7a2 2 0 00-2 2v16m14 0h2m-2 0h-5m-9 0H3m2 0h5M9 7h1m-1 4h1m4-4h1m-1 4h1m-5 10v-5a1 1 0 011-1h2a1 1 0 011 1v5m-4 0h4"/>
            </svg>
          </div>
          <h3 className="empty-state-title">Nenhuma Arena Cadastrada</h3>
          <p className="empty-state-desc">
            Crie a primeira arena de Balloon VR informando nome, endereço, capacidade de óculos e credenciais do operador.
          </p>
          <button
            type="button"
            className="btn-collective btn-collective-link"
            onClick={onOpenCreateModal}
            style={{ marginTop: '0.5rem' }}
          >
            + Cadastrar Primeira Arena
          </button>
        </div>
      ) : (
        <div className="arenas-grid">
          {filtered.map(arena => {
            const codes = new Set((arena.deviceCodes || []).map(c => c.toUpperCase()));
            const devices = combinedDevices.filter(d => codes.has(d.code) || d.arenaId === arena.id);
            const onlineCount = devices.filter(d => d.online).length;
            const playingCount = devices.filter(d => d.isPlaying).length;

            return (
              <div key={arena.id} className="arena-card">
                <div className="arena-card-top">
                  <div>
                    <h3 className="arena-card-title">{arena.name}</h3>
                    {arena.googleMapsUrl && (
                      <div className="arena-card-address">
                        <svg width="12" height="12" fill="currentColor" viewBox="0 0 16 16">
                          <path d="M8 16s6-5.686 6-10A6 6 0 0 0 2 6c0 4.314 6 10 6 10zm0-7a3 3 0 1 1 0-6 3 3 0 0 1 0 6z"/>
                        </svg>
                        <a 
                          href={arena.googleMapsUrl} 
                          target="_blank" 
                          rel="noopener noreferrer"
                          onClick={(e) => e.stopPropagation()}
                        >
                          Ver no Google Maps ↗
                        </a>
                      </div>
                    )}
                  </div>
                  <span className="arena-badge-capacity">
                    {devices.length}/{arena.maxDevices} Óculos
                  </span>
                </div>

                <div className="arena-operator-info" onClick={(e) => e.stopPropagation()}>
                  <div className="operator-info-text">
                    <span className="operator-info-label">Operador da Arena</span>
                    <span className="operator-info-val">{arena.operatorUsername || 'Não configurado'}</span>
                  </div>
                  <button
                    type="button"
                    className="btn-card-icon"
                    title="Editar Operador"
                    onClick={() => onOpenEditOperatorModal(arena.id)}
                  >
                    <svg width="14" height="14" fill="currentColor" viewBox="0 0 16 16">
                      <path d="M12.146.146a.5.5 0 0 1 .708 0l3 3a.5.5 0 0 1 0 .708l-10 10a.5.5 0 0 1-.168.11l-5 2a.5.5 0 0 1-.65-.65l2-5a.5.5 0 0 1 .11-.168l10-10zM11.207 2.5 13.5 4.793 14.793 3.5 12.5 1.207 11.207 2.5zm1.586 3L10.5 3.207 4 9.707V10h.5a.5.5 0 0 1 .5.5v.5h.5a.5.5 0 0 1 .5.5v.5h.293l6.5-6.5zm-9.761 5.175-.106.106-1.528 3.821 3.821-1.528.106-.106A.5.5 0 0 1 5 12.5V12h-.5a.5.5 0 0 1-.5-.5V11h-.5a.5.5 0 0 1-.5-.5V10h-.5a.5.5 0 0 1-.146-.354z"/>
                    </svg>
                  </button>
                </div>

                <div className="arena-stats-mini-row">
                  <div>
                    <div className="arena-mini-stat-val" style={{ color: 'var(--brand-navy)' }}>{devices.length}</div>
                    <div className="arena-mini-stat-label">Vinculados</div>
                  </div>
                  <div>
                    <div className="arena-mini-stat-val" style={{ color: 'var(--status-green)' }}>{onlineCount}</div>
                    <div className="arena-mini-stat-label">Online</div>
                  </div>
                  <div>
                    <div className="arena-mini-stat-val" style={{ color: 'var(--status-purple)' }}>{playingCount}</div>
                    <div className="arena-mini-stat-label">Tocando</div>
                  </div>
                </div>

                <div className="arena-card-actions">
                  <button
                    type="button"
                    className="btn-enter-arena"
                    onClick={() => onSelectArena(arena.id)}
                  >
                    Acessar Cabine de Controle
                  </button>
                  <button
                    type="button"
                    className="btn-card-icon delete"
                    title="Excluir Arena"
                    onClick={(e) => {
                      e.stopPropagation();
                      onOpenDeleteArenaModal(arena.id);
                    }}
                  >
                    <svg width="14" height="14" fill="currentColor" viewBox="0 0 16 16">
                      <path d="M5.5 5.5A.5.5 0 0 1 6 6v6a.5.5 0 0 1-1 0V6a.5.5 0 0 1 .5-.5zm2.5 0a.5.5 0 0 1 .5.5v6a.5.5 0 0 1-1 0V6a.5.5 0 0 1 .5-.5zm3 .5a.5.5 0 0 0-1 0v6a.5.5 0 0 0 1 0V6z"/>
                      <path fillRule="evenodd" d="M14.5 3a1 1 0 0 1-1 1H13v9a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2V4h-.5a1 1 0 0 1-1-1V2a1 1 0 0 1 1-1H6a1 1 0 0 1 1-1h2a1 1 0 0 1 1 1h3.5a1 1 0 0 1 1 1v1zM4.118 4 4 4.059V13a1 1 0 0 0 1 1h6a1 1 0 0 0 1-1V4.059L11.882 4H4.118zM2.5 3V2h11v1h-11z"/>
                    </svg>
                  </button>
                </div>
              </div>
            );
          })}
        </div>
      )}
    </div>
  );
}
