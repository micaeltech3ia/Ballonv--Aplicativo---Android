import React, { useState, useMemo } from 'react';
import { useData } from '../context/DataContext';
import DeviceCard from './DeviceCard';
import { getDestinationGradient } from './Modals/ChooseDestinationModal';

export default function ArenaControlView({ 
  arena, 
  onOpenLinkModal, 
  onOpenBatchHeightModal,
  onOpenDeleteGhostModal,
  onOpenSelectVideoModal,
  onOpenChooseDestinationModal
}) {
  const { 
    combinedDevices, 
    sendPlayCollective, 
    sendStopCollective, 
    sendPlayCommand,
    sendChooseCollective,
    setArenaFixedBalloon,
    unlinkDeviceFromArena 
  } = useData();

  const [searchQuery, setSearchQuery] = useState('');
  const [statusFilter, setStatusFilter] = useState('todos');
  const [selectedCodes, setSelectedCodes] = useState(new Set());

  // Filtra dispositivos vinculados à arena (por deviceCodes ou por arenaId)
  const targetCodes = useMemo(() => {
    return new Set((arena.deviceCodes || []).map(c => c.toUpperCase()));
  }, [arena.deviceCodes]);

  const arenaDevices = useMemo(() => {
    return combinedDevices.filter(d => 
      targetCodes.has(d.code) || (d.arenaId && d.arenaId === arena.id)
    );
  }, [combinedDevices, targetCodes, arena.id]);

  // Lista de destinos disponíveis nos óculos da arena ou destinos padrão
  const arenaDestinations = useMemo(() => {
    const defaultList = [
      { name: "Voo de Balão sobre Canela", tag: "360° 8K" },
      { name: "Parque do Caracol & Cascata", tag: "360° VR" },
      { name: "Lago Negro & Bosques", tag: "360° VR" },
      { name: "Criando Amigos (Modo Interativo)", tag: "Interativo" }
    ];

    const reported = new Set();
    const result = [];

    arenaDevices.forEach(d => {
      if (d.destinationOptions && Array.isArray(d.destinationOptions)) {
        d.destinationOptions.forEach(opt => {
          if (opt && !reported.has(opt)) {
            reported.add(opt);
            result.push({ name: opt, tag: "Destino VR • 360°" });
          }
        });
      }
      if (d.availableVideos && Array.isArray(d.availableVideos)) {
        d.availableVideos.forEach(v => {
          if (v && !reported.has(v)) {
            reported.add(v);
            result.push({ name: v, tag: "Experiência • 360°" });
          }
        });
      }
    });

    if (result.length === 0) return defaultList;

    // Garante que os padrões estejam incluídos caso não reportados
    defaultList.forEach(def => {
      if (!reported.has(def.name)) result.push(def);
    });

    return result;
  }, [arenaDevices]);

  // Vídeos em comum entre os óculos da arena
  const commonVideos = useMemo(() => {
    if (arenaDevices.length === 0) return [];
    const videoCounts = new Map();
    arenaDevices.forEach(d => {
      const vids = new Set(d.availableVideos || []);
      vids.forEach(v => {
        videoCounts.set(v, (videoCounts.get(v) || 0) + 1);
      });
    });
    const common = [];
    videoCounts.forEach((count, name) => {
      if (count === arenaDevices.length) common.push(name);
    });
    return common;
  }, [arenaDevices]);

  // KPIs
  const total = arenaDevices.length;
  const online = arenaDevices.filter(d => d.online).length;
  const playing = arenaDevices.filter(d => d.isPlaying || d.status === 'tocando').length;
  const choosing = arenaDevices.filter(d => d.online && (d.status === 'escolhendo' || d.status === 'pergunta_em_breve')).length;
  const ready = arenaDevices.filter(d => d.online && d.status === 'menu' && !d.isPlaying).length;
  const offline = total - online;

  // Filtragem
  const query = searchQuery.toLowerCase().trim();
  const filtered = arenaDevices.filter(d => {
    const matchesQuery = !query || 
      d.displayName.toLowerCase().includes(query) || 
      d.code.toLowerCase().includes(query) ||
      (d.currentDestination || '').toLowerCase().includes(query);

    let matchesFilter = true;
    if (statusFilter === "conectados") matchesFilter = d.online;
    else if (statusFilter === "tocando") matchesFilter = d.isPlaying || d.status === 'tocando';
    else if (statusFilter === "pergunta_em_breve") matchesFilter = d.online && d.status === "pergunta_em_breve";
    else if (statusFilter === "escolhendo") matchesFilter = d.online && d.status === "escolhendo";
    else if (statusFilter === "menu") matchesFilter = d.online && d.status === "menu";
    else if (statusFilter === "parado") matchesFilter = d.status === "parado";
    else if (statusFilter === "desconectado") matchesFilter = !d.online;

    return matchesQuery && matchesFilter;
  });

  // Seleção Múltipla
  const toggleSelectDevice = (code) => {
    setSelectedCodes(prev => {
      const next = new Set(prev);
      if (next.has(code)) next.delete(code);
      else next.add(code);
      return next;
    });
  };

  const handleSelectAll = (e) => {
    if (e.target.checked) {
      setSelectedCodes(new Set(filtered.map(d => d.code)));
    } else {
      setSelectedCodes(new Set());
    }
  };

  const selectedList = useMemo(() => Array.from(selectedCodes), [selectedCodes]);
  const activeCodesForAction = selectedList.length > 0 ? selectedList : (arena.deviceCodes || []);

  const handleUnlink = (code) => {
    if (window.confirm(`Deseja desvincular o óculos ${code} desta arena?`)) {
      unlinkDeviceFromArena(code, arena.id);
      setSelectedCodes(prev => {
        const next = new Set(prev);
        next.delete(code);
        return next;
      });
    }
  };

  // Alterna o balão fixo da arena
  const handleToggleFixedBalloon = () => {
    const current = Number(arena.fixedBalloonIndex) || 0;
    const next = current === 0 ? 1 : 0;
    setArenaFixedBalloon(arena.id, next);
  };

  const isArenaBalloonAmigos = Number(arena.fixedBalloonIndex) === 1;

  return (
    <div className="tab-content-container">
      {/* Barra de KPIs da Arena */}
      <div className="kpi-grid">
        <div className="kpi-card blue">
          <div className="kpi-card-header">
            <span className="kpi-title">Cadastrados</span>
            <span className="kpi-dot" />
          </div>
          <span className="kpi-value">{total}</span>
          <span className="kpi-subtext">Óculos vinculados</span>
        </div>

        <div className="kpi-card green">
          <div className="kpi-card-header">
            <span className="kpi-title">Conectados</span>
            <span className="kpi-dot" />
          </div>
          <span className="kpi-value">{online}</span>
          <span className="kpi-subtext">Online agora</span>
        </div>

        <div className="kpi-card purple">
          <div className="kpi-card-header">
            <span className="kpi-title">Reproduzindo</span>
            <span className="kpi-dot" />
          </div>
          <span className="kpi-value">{playing}</span>
          <span className="kpi-subtext">Em voo 360°</span>
        </div>

        <div className="kpi-card amber">
          <div className="kpi-card-header">
            <span className="kpi-title">Escolhendo</span>
            <span className="kpi-dot" />
          </div>
          <span className="kpi-value">{choosing}</span>
          <span className="kpi-subtext">Interação aberta</span>
        </div>

        <div className="kpi-card green">
          <div className="kpi-card-header">
            <span className="kpi-title">Prontos</span>
            <span className="kpi-dot" />
          </div>
          <span className="kpi-value">{ready}</span>
          <span className="kpi-subtext">No Menu</span>
        </div>

        <div className="kpi-card gray">
          <div className="kpi-card-header">
            <span className="kpi-title">Offline</span>
            <span className="kpi-dot" />
          </div>
          <span className="kpi-value">{offline}</span>
          <span className="kpi-subtext">Desconectados</span>
        </div>
      </div>

      {/* Faixa de Configuração Fixa da Arena (Vídeo e Balão) */}
      <div className="arena-config-strip">
        <div className="config-strip-left">
          <div className="config-strip-title">Configuração Fixa da Arena</div>
          <div className="config-strip-sub">
            {commonVideos.length > 0 
              ? `Vídeos em comum detectados nos óculos: ${commonVideos.length}`
              : `Vídeo atual: ${arena.fixedVideoId || "Voo de Balão sobre Canela"}`}
          </div>
        </div>

        <div className="config-strip-actions">
          {/* Alternador do Balão da Arena */}
          <button
            type="button"
            className={`btn-config-balloon ${isArenaBalloonAmigos ? 'amigos' : ''}`}
            onClick={handleToggleFixedBalloon}
            title="Alternar modelo 3D do Balão nesta Arena"
          >
            <img src="/assets/hot_air_balloon.svg" width="16" height="16" alt="" />
            <span>Balão: {isArenaBalloonAmigos ? 'Cria Amigos' : 'Air Balloon'}</span>
          </button>

          {/* Seletor de Vídeo Fixo da Arena */}
          <button
            type="button"
            className="btn-config-video"
            onClick={() => onOpenSelectVideoModal && onOpenSelectVideoModal({ arena })}
            title="Definir o vídeo padrão reproduzido nesta arena"
          >
            <svg width="15" height="15" fill="none" stroke="currentColor" strokeWidth="2" viewBox="0 0 24 24">
              <path strokeLinecap="round" strokeLinejoin="round" d="M15 10l4.553-2.276A1 1 0 0121 8.618v6.764a1 1 0 01-1.447.894L15 14M5 18h8a2 2 0 002-2V8a2 2 0 00-2-2H5a2 2 0 00-2 2v8a2 2 0 002 2z"/>
            </svg>
            <span>Vídeo: {arena.fixedVideoId || "Selecionar Vídeo"}</span>
          </button>
        </div>
      </div>

      {/* Barra de Filtros e Ações Coletivas / Múltiplas */}
      <div className="action-filter-bar">
        <div className="filter-group">
          <div className="search-box">
            <svg width="16" height="16" fill="currentColor" viewBox="0 0 16 16">
              <path d="M11.742 10.344a6.5 6.5 0 1 0-1.397 1.398h-.001c.03.04.062.078.098.115l3.85 3.85a1 1 0 0 0 1.415-1.414l-3.85-3.85a1.007 1.007 0 0 0-.115-.1zM12 6.5a5.5 5.5 0 1 1-11 0 5.5 5.5 0 0 1 11 0z"/>
            </svg>
            <input
              type="text"
              className="search-input"
              placeholder="Buscar por código ou nome..."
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
            <option value="conectados">Apenas Conectados</option>
            <option value="tocando">Em Reprodução</option>
            <option value="pergunta_em_breve">Pergunta em Breve</option>
            <option value="escolhendo">Escolhendo Destino</option>
            <option value="menu">Menu Principal</option>
            <option value="parado">Parados</option>
            <option value="desconectado">Desconectados</option>
          </select>

          {/* Toggle de Selecionar Todos */}
          {filtered.length > 0 && (
            <label className="select-all-label">
              <input
                type="checkbox"
                checked={selectedCodes.size > 0 && selectedCodes.size === filtered.length}
                onChange={handleSelectAll}
              />
              <span>
                {selectedCodes.size > 0 
                  ? `Selecionados (${selectedCodes.size}/${filtered.length})` 
                  : 'Selecionar todos'}
              </span>
            </label>
          )}
        </div>

        <div className="collective-actions-group">
          {/* Botão Altura da Arena */}
          <button
            type="button"
            className="btn-collective btn-collective-height"
            onClick={onOpenBatchHeightModal}
            title="Ajustar altura de todos os óculos desta arena"
          >
            <svg width="15" height="15" fill="none" stroke="currentColor" strokeWidth="2" viewBox="0 0 24 24">
              <path strokeLinecap="round" strokeLinejoin="round" d="M7 16V4m0 0L3 8m4-4l4 4m6 4v8m0 0l4-4m-4 4l-4-4"/>
            </svg>
            Altura da Arena
          </button>

          {/* Botão Selecionar / Desmarcar Todos */}
          <button
            type="button"
            className="btn-collective btn-collective-select-all"
            style={{
              background: 'var(--surface-white)',
              color: 'var(--brand-navy)',
              border: '1px solid var(--brand-navy)'
            }}
            onClick={() => {
              if (selectedCodes.size === filtered.length && filtered.length > 0) {
                setSelectedCodes(new Set());
              } else {
                setSelectedCodes(new Set(filtered.map(d => d.code)));
              }
            }}
          >
            {selectedCodes.size === filtered.length && filtered.length > 0 
              ? 'Desmarcar todos' 
              : 'Selecionar todos'}
          </button>

          {/* Botão Dinâmico Geral da Arena: Play Geral <-> Stop Geral (Idêntico ao Android) */}
          <button
            type="button"
            className={`btn-collective ${playing > 0 ? 'btn-collective-stop' : 'btn-collective-play'}`}
            style={{
              background: playing > 0 ? '#DC2626' : 'var(--brand-navy)',
              color: '#FFFFFF'
            }}
            onClick={() => {
              if (playing > 0) {
                sendStopCollective(activeCodesForAction);
              } else {
                sendPlayCollective(activeCodesForAction, arena.fixedVideoId || null);
              }
            }}
          >
            {playing > 0 ? (
              <>
                <svg width="16" height="16" fill="currentColor" viewBox="0 0 16 16">
                  <path d="M5 3.5h6A1.5 1.5 0 0 1 12.5 5v6a1.5 1.5 0 0 1-1.5 1.5H5A1.5 1.5 0 0 1 3.5 11V5A1.5 1.5 0 0 1 5 3.5z"/>
                </svg>
                Stop Geral
              </>
            ) : (
              <>
                <svg width="16" height="16" fill="currentColor" viewBox="0 0 16 16">
                  <path d="m11.596 8.697-6.363 3.692c-.54.313-1.233-.066-1.233-.697V4.308c0-.63.692-1.01 1.233-.696l6.363 3.692a.802.802 0 0 1 0 1.393z"/>
                </svg>
                Play Geral
              </>
            )}
          </button>

          {/* Botão Vincular Óculos */}
          <button
            type="button"
            className="btn-collective btn-collective-link"
            onClick={onOpenLinkModal}
          >
            <svg width="15" height="15" fill="none" stroke="currentColor" strokeWidth="2.5" viewBox="0 0 24 24">
              <path strokeLinecap="round" strokeLinejoin="round" d="M12 4v16m8-8H4"/>
            </svg>
            Vincular
          </button>
        </div>
      </div>

      {/* DIVISÃO PRINCIPAL: GRADE DE ÓCULOS (ESQUERDA) + DESTINOS DO ÓCULOS (DIREITA) */}
      <div className="arena-control-split-layout">
        {/* COLUNA ESQUERDA: GRADE DE CARDS DOS ÓCULOS */}
        <div className="arena-devices-col">
          {arenaDevices.length === 0 ? (
            <div className="empty-state-card">
              <div className="empty-state-icon">
                <img src="/assets/oculos_icon.svg" width="36" height="36" alt="" />
              </div>
              <h3 className="empty-state-title">Nenhum Óculos Vinculado a Esta Arena</h3>
              <p className="empty-state-desc">
                Vincule os headsets Meta Quest utilizando o código de 6 caracteres gerado pelo aplicativo nos óculos.
              </p>
              <button
                type="button"
                className="btn-collective btn-collective-link"
                onClick={onOpenLinkModal}
                style={{ marginTop: '0.75rem' }}
              >
                + Vincular Primeiro Óculos
              </button>
            </div>
          ) : filtered.length === 0 ? (
            <div className="empty-state-card" style={{ padding: '2rem' }}>
              <h3 className="empty-state-title">Nenhum Óculos Encontrado</h3>
              <p className="empty-state-desc">
                Nenhum dispositivo corresponde aos filtros aplicados.
              </p>
            </div>
          ) : (
            <div className="devices-grid">
              {filtered.map(dev => (
                <DeviceCard
                  key={dev.code}
                  device={dev}
                  isSelected={selectedCodes.has(dev.code)}
                  onToggleSelect={() => toggleSelectDevice(dev.code)}
                  onUnlink={handleUnlink}
                  onDeleteGhost={onOpenDeleteGhostModal}
                  onOpenSelectVideo={(device) => onOpenSelectVideoModal && onOpenSelectVideoModal({ device, arena })}
                />
              ))}
            </div>
          )}
        </div>

        {/* COLUNA DIREITA: DESTINOS E EXPERIÊNCIAS DO ÓCULOS (Painel Lateral Fiel ao Android) */}
        <div className="arena-destinations-sidebar">
          <div className="destinations-sidebar-header">
            <div style={{ display: 'flex', alignItems: 'center', gap: '0.5rem' }}>
              <svg width="20" height="20" fill="none" stroke="var(--brand-orange)" strokeWidth="2.5" viewBox="0 0 24 24">
                <circle cx="12" cy="12" r="10" />
                <polygon points="16.24 7.76 14.12 14.12 7.76 16.24 9.88 9.88 16.24 7.76" />
              </svg>
              <h3 className="destinations-sidebar-title">Destinos do Óculos</h3>
            </div>
            <span className="destinations-sidebar-subtitle">
              Dispare um destino em tempo real nos óculos da arena
            </span>
          </div>

          {choosing > 0 && (
            <div className="destinations-interaction-alert">
              <span className="pulsing-badge">🎯 Interação Ativa!</span>
              <span>{choosing} óculos aguardando escolha de rota no Quest</span>
            </div>
          )}

          <div className="destinations-cards-list">
            {arenaDestinations.length === 0 ? (
              <div style={{
                background: 'var(--bg-dashboard)',
                borderRadius: '12px',
                border: '1px solid var(--border-light)',
                padding: '1.25rem',
                textAlign: 'center',
                display: 'flex',
                flexDirection: 'column',
                alignItems: 'center',
                gap: '0.5rem'
              }}>
                <img src="/assets/oculos_icon.svg" width="32" height="32" alt="" />
                <span style={{ fontSize: '0.75rem', color: 'var(--text-muted)' }}>
                  Aguardando opções de destino do óculos...
                </span>
              </div>
            ) : (
              arenaDestinations.map((dest, idx) => {
                const isCurrentlyChosen = arenaDevices.some(
                  d => (d.currentDestination || '').toLowerCase() === dest.name.toLowerCase()
                );

                return (
                  <div
                    key={idx}
                    className={`dest-card-android ${isCurrentlyChosen ? 'selected' : ''}`}
                    style={{ background: getDestinationGradient(dest.name) }}
                    onClick={() => sendChooseCollective(activeCodesForAction, dest.name)}
                    title={`Clique para definir o destino "${dest.name}"`}
                  >
                    <div className="dest-card-android-info">
                      <span className="dest-card-android-title">{dest.name}</span>
                      <span className="dest-card-android-tag">{dest.tag || 'Experiência 360°'}</span>
                    </div>

                    <div className="dest-card-android-actions">
                      {isCurrentlyChosen && (
                        <div className="dest-card-check-badge" title="Destino ativo em óculos">
                          <svg width="14" height="14" fill="none" stroke="currentColor" strokeWidth="3" viewBox="0 0 24 24">
                            <path strokeLinecap="round" strokeLinejoin="round" d="M5 13l4 4L19 7" />
                          </svg>
                        </div>
                      )}

                      <button
                        type="button"
                        className="btn-dest-play-circle"
                        title={`Iniciar experiência "${dest.name}" em todos os óculos`}
                        onClick={(e) => {
                          e.stopPropagation();
                          sendChooseCollective(activeCodesForAction, dest.name);
                          sendPlayCollective(activeCodesForAction, dest.name);
                        }}
                      >
                        <svg width="14" height="14" fill="currentColor" viewBox="0 0 16 16">
                          <path d="m11.596 8.697-6.363 3.692c-.54.313-1.233-.066-1.233-.697V4.308c0-.63.692-1.01 1.233-.696l6.363 3.692a.802.802 0 0 1 0 1.393z"/>
                        </svg>
                      </button>
                    </div>
                  </div>
                );
              })
            )}
          </div>
        </div>
      </div>
    </div>
  );
}
