import React, { useState } from 'react';
import { useData } from '../context/DataContext';

export default function GlobalDevicesView({ 
  onOpenLinkModal, 
  onOpenDeleteGhostModal,
  onSelectArena
}) {
  const { 
    combinedDevices, 
    unlinkDeviceFromArena, 
    balloonIndex, 
    toggleBalloonIndex 
  } = useData();

  const [searchQuery, setSearchQuery] = useState('');
  const [statusFilter, setStatusFilter] = useState('todos');

  const query = searchQuery.toLowerCase().trim();
  const filtered = combinedDevices.filter(d => {
    const matchesQuery = !query || 
      d.displayName.toLowerCase().includes(query) || 
      d.code.toLowerCase().includes(query) ||
      (d.deviceModel || '').toLowerCase().includes(query) ||
      (d.arenaName || '').toLowerCase().includes(query);

    let matchesFilter = true;
    if (statusFilter === 'conectados') matchesFilter = d.online;
    else if (statusFilter === 'desconectado') matchesFilter = !d.online;

    return matchesQuery && matchesFilter;
  });

  const handleUnlink = (code, arenaId) => {
    if (window.confirm(`Deseja desvincular o óculos ${code} da arena atual?`)) {
      unlinkDeviceFromArena(code, arenaId);
    }
  };

  const getHeightLabel = (mode) => {
    switch (mode) {
      case 'crianca': return 'Criança';
      case 'adolescente': return 'Jovem';
      case 'sentado': return 'Sentado';
      default: return 'Adulto';
    }
  };

  return (
    <div className="tab-content-container">
      {/* Cabeçalho Idêntico ao Android OculosVrManagementTab */}
      <div className="oculos-management-header">
        <div>
          <h2 className="oculos-management-title">Gerenciamento de Óculos VR</h2>
          <p className="oculos-management-subtitle">
            {filtered.length} óculos registrados no Firebase Firestore
          </p>
        </div>

        <div className="oculos-management-top-actions">
          {/* Widget de Controle de Balão */}
          <div className="balloon-widget">
            <span className="balloon-widget-label">
              <img src="/assets/hot_air_balloon.svg" width="16" height="16" alt="" />
              Balão:
            </span>
            <span className={`balloon-badge-index ${balloonIndex === 1 ? 'amigos' : ''}`}>
              {balloonIndex === 1 ? 'Cria Amigos (1)' : 'Air Balloon (0)'}
            </span>
            <button
              type="button"
              className="btn-toggle-balloon"
              onClick={toggleBalloonIndex}
            >
              Alternar
            </button>
          </div>

          {/* Botão Cadastrar / Vincular Óculos */}
          <button
            type="button"
            className="btn-add-device-main"
            onClick={() => onOpenLinkModal && onOpenLinkModal({})}
          >
            <svg width="16" height="16" fill="none" stroke="currentColor" strokeWidth="2.5" viewBox="0 0 24 24">
              <path strokeLinecap="round" strokeLinejoin="round" d="M12 4v16m8-8H4"/>
            </svg>
            Cadastrar / Vincular Óculos
          </button>
        </div>
      </div>

      {/* Barra de Busca e Filtro */}
      <div className="action-filter-bar" style={{ margin: '1rem 0 1.25rem' }}>
        <div className="filter-group">
          <div className="search-box" style={{ width: '320px' }}>
            <svg width="16" height="16" fill="currentColor" viewBox="0 0 16 16">
              <path d="M11.742 10.344a6.5 6.5 0 1 0-1.397 1.398h-.001c.03.04.062.078.098.115l3.85 3.85a1 1 0 0 0 1.415-1.414l-3.85-3.85a1.007 1.007 0 0 0-.115-.1zM12 6.5a5.5 5.5 0 1 1-11 0 5.5 5.5 0 0 1 11 0z"/>
            </svg>
            <input
              type="text"
              className="search-input"
              placeholder="Buscar por código, modelo ou arena..."
              value={searchQuery}
              onChange={(e) => setSearchQuery(e.target.value)}
            />
          </div>

          <select
            className="filter-select"
            value={statusFilter}
            onChange={(e) => setStatusFilter(e.target.value)}
          >
            <option value="todos">Todos os Status</option>
            <option value="conectados">Apenas Online</option>
            <option value="desconectado">Apenas Offline</option>
          </select>
        </div>
      </div>

      {/* Lista de Óculos (Estilo OculosVrManagementTab do Android) */}
      {filtered.length === 0 ? (
        <div className="empty-state-card" style={{ padding: '3.5rem 2rem', textAlign: 'center' }}>
          <div className="empty-state-icon" style={{ width: '64px', height: '64px', margin: '0 auto 1rem' }}>
            <img src="/assets/oculos_icon.svg" width="48" height="48" alt="" />
          </div>
          <h3 className="empty-state-title" style={{ fontSize: '1.125rem' }}>
            Nenhum óculos registrado ainda no Firestore
          </h3>
          <p className="empty-state-desc" style={{ maxWidth: '440px', margin: '0.5rem auto 1rem' }}>
            Abra o app no Meta Quest para que ele gere o código de 6 dígitos e registre o dispositivo.
          </p>
          <button
            type="button"
            className="btn-add-device-main"
            onClick={() => onOpenLinkModal && onOpenLinkModal({})}
            style={{ margin: '0 auto' }}
          >
            + Vincular Manualmente
          </button>
        </div>
      ) : (
        <div className="oculos-inventory-list">
          {filtered.map(device => {
            const isLinked = Boolean(device.arenaId);

            return (
              <div key={device.code} className="oculos-inventory-row-card">
                {/* Lado Esquerdo: Ícone + Nome + Status + Detalhes Técnicos */}
                <div className="inventory-row-left">
                  <div className="inventory-icon-box">
                    <img src="/assets/oculos_icon.svg" width="36" height="36" alt="Quest" />
                  </div>

                  <div className="inventory-info-box">
                    <div className="inventory-title-row">
                      <span className="inventory-display-name">
                        {device.displayName || `Óculos ${device.code}`}
                      </span>

                      <span className={`inventory-status-pill ${device.online ? 'online' : 'offline'}`}>
                        {device.online ? 'ONLINE' : 'OFFLINE'}
                      </span>
                    </div>

                    <div className="inventory-meta-row">
                      <span>Código: <strong>{device.code}</strong></span>
                      <span className="meta-sep">•</span>
                      <span>Modelo: {device.deviceModel || 'Meta Quest 3'}</span>
                      <span className="meta-sep">•</span>
                      <span>Versão: {device.appVersion || '1.0'}</span>
                      <span className="meta-sep">•</span>
                      <span>Altura: {getHeightLabel(device.heightMode)}</span>
                      {device.batteryLevel > 0 && (
                        <>
                          <span className="meta-sep">•</span>
                          <span>Bateria: {device.batteryLevel}%</span>
                        </>
                      )}
                    </div>
                  </div>
                </div>

                {/* Lado Direito: Arena Vinculada ou Sem Arena + Ações */}
                <div className="inventory-row-right">
                  {!isLinked ? (
                    <div className="unlinked-arena-box">
                      <span className="unlinked-badge">Sem Arena</span>

                      {!device.online && onOpenDeleteGhostModal && (
                        <button
                          type="button"
                          className="btn-inventory-trash"
                          title="Excluir óculos offline"
                          onClick={() => onOpenDeleteGhostModal(device.code)}
                        >
                          <svg width="16" height="16" fill="none" stroke="currentColor" strokeWidth="2" viewBox="0 0 24 24">
                            <path strokeLinecap="round" strokeLinejoin="round" d="M19 7l-.867 12.142A2 2 0 0116.138 21H7.862a2 2 0 01-1.995-1.858L5 7m5 4v6m4-6v6m1-10V4a1 1 0 00-1-1h-4a1 1 0 00-1 1v3M4 7h16" />
                          </svg>
                        </button>
                      )}

                      <button
                        type="button"
                        className="btn-inventory-link"
                        onClick={() => onOpenLinkModal && onOpenLinkModal({
                          initialCode: device.code,
                          initialDisplayName: device.displayName
                        })}
                      >
                        <svg width="14" height="14" fill="none" stroke="currentColor" strokeWidth="2" viewBox="0 0 24 24">
                          <path strokeLinecap="round" strokeLinejoin="round" d="M13.828 10.172a4 4 0 00-5.656 0l-4 4a4 4 0 105.656 5.656l1.102-1.101m-.758-4.899a4 4 0 005.656 0l4-4a4 4 0 00-5.656-5.656l-1.1 1.1"/>
                        </svg>
                        Vincular
                      </button>
                    </div>
                  ) : (
                    <div className="linked-arena-box">
                      <div className="linked-arena-title-row">
                        {onSelectArena ? (
                          <button
                            type="button"
                            className="linked-arena-name"
                            style={{
                              background: 'transparent',
                              border: 'none',
                              padding: 0,
                              cursor: 'pointer',
                              display: 'inline-flex',
                              alignItems: 'center',
                              gap: '0.25rem',
                              color: 'var(--brand-navy)',
                              textAlign: 'left'
                            }}
                            onClick={() => onSelectArena(device.arenaId)}
                            title="Entrar nesta Arena para controlar o óculos"
                          >
                            <span>Arena: <strong>{device.arenaName || device.arenaId}</strong></span>
                            <svg width="12" height="12" fill="none" stroke="currentColor" strokeWidth="2.5" viewBox="0 0 24 24">
                              <path strokeLinecap="round" strokeLinejoin="round" d="M9 5l7 7-7 7"/>
                            </svg>
                          </button>
                        ) : (
                          <span className="linked-arena-name">
                            Arena: <strong>{device.arenaName || device.arenaId}</strong>
                          </span>
                        )}

                        <button
                          type="button"
                          className="btn-inventory-edit"
                          title="Alterar vínculo ou nome"
                          onClick={() => onOpenLinkModal && onOpenLinkModal({
                            initialCode: device.code,
                            initialDisplayName: device.displayName,
                            initialArenaId: device.arenaId
                          })}
                        >
                          <svg width="14" height="14" fill="none" stroke="currentColor" strokeWidth="2" viewBox="0 0 24 24">
                            <path strokeLinecap="round" strokeLinejoin="round" d="M15.232 5.232l3.536 3.536m-2.036-5.036a2.5 2.5 0 113.536 3.536L6.5 21.036H3v-3.572L16.732 3.732z"/>
                          </svg>
                        </button>

                        {!device.online && onOpenDeleteGhostModal && (
                          <button
                            type="button"
                            className="btn-inventory-trash"
                            title="Excluir óculos offline"
                            onClick={() => onOpenDeleteGhostModal(device.code)}
                          >
                            <svg width="15" height="15" fill="none" stroke="currentColor" strokeWidth="2" viewBox="0 0 24 24">
                              <path strokeLinecap="round" strokeLinejoin="round" d="M19 7l-.867 12.142A2 2 0 0116.138 21H7.862a2 2 0 01-1.995-1.858L5 7m5 4v6m4-6v6m1-10V4a1 1 0 00-1-1h-4a1 1 0 00-1 1v3M4 7h16" />
                            </svg>
                          </button>
                        )}
                      </div>

                      <button
                        type="button"
                        className="btn-inventory-unlink-text"
                        onClick={() => handleUnlink(device.code, device.arenaId)}
                      >
                        Desvincular
                      </button>
                    </div>
                  )}
                </div>
              </div>
            );
          })}
        </div>
      )}
    </div>
  );
}
