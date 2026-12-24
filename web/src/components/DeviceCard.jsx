import React, { useState } from 'react';
import { useData } from '../context/DataContext';

export default function DeviceCard({ 
  device, 
  isSelected = false,
  onToggleSelect,
  onUnlink, 
  onDeleteGhost,
  onOpenSelectVideo
}) {
  const { 
    sendPlayCommand, 
    sendStopCommand, 
    updateDeviceHeight,
    sendChooseCommand
  } = useData();

  const [selectedVideo, setSelectedVideo] = useState('');

  const formatLastSeen = (lastSeen) => {
    if (!lastSeen || lastSeen <= 0) return "Nunca visto";
    const diffMinutes = Math.floor((Date.now() - lastSeen) / 60000);
    if (diffMinutes < 1) return "Há poucos segundos";
    if (diffMinutes === 1) return "Há 1 min";
    if (diffMinutes < 60) return `Há ${diffMinutes} min`;
    return "Há mais de 1h";
  };

  const formatPlaybackTime = (elapsedSeconds = 0, totalSeconds = 360) => {
    const elMin = Math.floor(elapsedSeconds / 60).toString().padStart(2, "0");
    const elSec = (elapsedSeconds % 60).toString().padStart(2, "0");
    const totMin = Math.floor(totalSeconds / 60).toString().padStart(2, "0");
    const totSec = (totalSeconds % 60).toString().padStart(2, "0");
    return `${elMin}:${elSec} / ${totMin}:${totSec}`;
  };

  const isChoosing = device.status === 'escolhendo' || device.status === 'choosing';
  const isPromptingSoon = device.status === 'pergunta_em_breve' || device.status === 'prompting_soon';
  const isChoosingOrPrompting = isChoosing || isPromptingSoon;
  const isStopped = device.status === 'parado' || device.status === 'paused' || device.status === 'stopped';
  const isRunning = Boolean(device.isPlaying || device.status === 'tocando' || device.status === 'playing');

  // Status badge styling
  let badgeClass = "badge-menu";
  let statusText = "Menu Principal";

  if (!device.online) {
    badgeClass = "badge-desconectado";
    statusText = "Desconectado";
  } else if (isRunning) {
    badgeClass = "badge-tocando";
    statusText = "Reproduzindo";
  } else if (isPromptingSoon) {
    badgeClass = "badge-escolhendo";
    statusText = "Pergunta em breve";
  } else if (isChoosing) {
    badgeClass = "badge-escolhendo";
    statusText = "Escolhendo destino";
  } else if (isStopped) {
    badgeClass = "badge-parado";
    statusText = "Parado";
  }

  const progressFraction = device.totalSeconds > 0 
    ? Math.min(100, Math.max(0, (device.elapsedSeconds / device.totalSeconds) * 100)) 
    : 0;

  const currentHeight = device.heightMode || "adulto";
  const fineCm = Number(device.heightFineCm) || 0;
  const formattedFine = fineCm > 0 ? `+${fineCm} cm` : `${fineCm} cm`;

  const handleFineAdjust = (delta) => {
    updateDeviceHeight(device.code, currentHeight, fineCm + delta);
  };

  // Next choice calculation (similar to Android VrComponents.kt)
  const interactionAt = Number(device.interactionAt) || 0;
  const remainingInteraction = interactionAt > 0 ? (interactionAt - (device.elapsedSeconds || 0)) : null;
  const interactionMin = Math.floor(interactionAt / 60).toString().padStart(2, "0");
  const interactionSec = (interactionAt % 60).toString().padStart(2, "0");
  const formattedInteractionTime = `${interactionMin}:${interactionSec}`;

  return (
    <div className={`device-card ${isRunning ? 'playing' : ''} ${!device.online ? 'offline' : ''} ${isSelected ? 'selected' : ''}`}>
      {/* Topo do Card: Ícone + Título + Bateria + Lixeira (Ghost) + Checkbox */}
      <div className="device-card-header">
        <div className="device-identity">
          <div className="device-icon-box">
            <img src="/assets/oculos_icon.svg" alt="Quest" />
          </div>
          <div className="device-name-box">
            <div className="device-display-name-row">
              <span className="device-display-name">{device.displayName || `Quest ${device.code}`}</span>
            </div>
            <div className="device-sub-info">
              <span className="device-code-tag">{device.code}</span>
              {device.batteryLevel > 0 && (
                <span className={`device-battery-tag ${device.batteryLevel <= 20 ? 'low' : ''}`}>
                  ⚡ {device.batteryLevel}%
                </span>
              )}
            </div>
          </div>
        </div>

        <div className="device-card-header-actions">
          <span className={`device-status-badge ${badgeClass}`}>
            <span className="badge-dot" />
            {statusText}
          </span>

          {/* Lixeira para excluir óculos fantasma offline */}
          {!device.online && onDeleteGhost && (
            <button
              type="button"
              className="btn-delete-ghost-icon"
              title="Excluir óculos offline"
              onClick={() => onDeleteGhost(device.code)}
            >
              <svg width="15" height="15" fill="none" stroke="currentColor" strokeWidth="2" viewBox="0 0 24 24">
                <path strokeLinecap="round" strokeLinejoin="round" d="M19 7l-.867 12.142A2 2 0 0116.138 21H7.862a2 2 0 01-1.995-1.858L5 7m5 4v6m4-6v6m1-10V4a1 1 0 00-1-1h-4a1 1 0 00-1 1v3M4 7h16" />
              </svg>
            </button>
          )}

          {/* Checkbox de seleção múltipla */}
          {onToggleSelect && (
            <input
              type="checkbox"
              className="device-select-checkbox"
              checked={isSelected}
              onChange={onToggleSelect}
              title="Selecionar este óculos para comandos em lote"
            />
          )}
        </div>
      </div>

      {/* Metadados: Versão e Visto pela última vez */}
      <div className="device-meta-row">
        <span className="meta-item">v{device.appVersion || '1.0'}</span>
        <span className="meta-dot">•</span>
        <span className="meta-item">{formatLastSeen(device.lastSeen)}</span>
      </div>

      {/* Conteúdo Dinâmico por Status */}
      {isChoosingOrPrompting ? (
        <div className="device-alert-panel prompt">
          <div className="alert-panel-top">
            <span className="alert-panel-badge">
              {isChoosing ? "🎯 Escolha Aberta no Óculos!" : "⚡ Pergunta em Breve no Óculos!"}
            </span>
            <span className="alert-panel-time">
              {device.elapsedSeconds || 0}s / {device.totalSeconds || 360}s
            </span>
          </div>
          <div className="alert-panel-dest">
            <svg width="13" height="13" fill="currentColor" viewBox="0 0 16 16">
              <path d="M8 16s6-5.686 6-10A6 6 0 0 0 2 6c0 4.314 6 10 6 10zm0-7a3 3 0 1 1 0-6 3 3 0 0 1 0 6z"/>
            </svg>
            <span>
              {device.currentDestination 
                ? `Destino: ${device.currentDestination}` 
                : "Selecione o destino abaixo ou no painel lateral ▶"}
            </span>
          </div>

          {/* Chips de Escolha Direta das Opções do Óculos */}
          {((device.destinationOptions && device.destinationOptions.length > 0) || (device.availableVideos && device.availableVideos.length > 0)) && (
            <div className="device-options-chips-row" style={{ display: 'flex', flexWrap: 'wrap', gap: '0.375rem', margin: '0.5rem 0' }}>
              {(device.destinationOptions && device.destinationOptions.length > 0 ? device.destinationOptions : device.availableVideos).map((opt, idx) => (
                <button
                  key={idx}
                  type="button"
                  className={`btn-device-option-chip ${device.currentDestination === opt ? 'selected' : ''}`}
                  onClick={() => sendChooseCommand(device.code, opt)}
                  title={`Enviar rota "${opt}" para este óculos`}
                >
                  {opt}
                </button>
              ))}
            </div>
          )}

          <div className="progress-bar-bg amber">
            <div className="progress-bar-fill amber" style={{ width: `${progressFraction}%` }} />
          </div>
        </div>
      ) : isRunning ? (
        <div className="device-progress-section">
          <div className="progress-header">
            <div className="progress-dest-row">
              <svg width="13" height="13" fill="var(--brand-orange)" viewBox="0 0 16 16">
                <path d="M8 16s6-5.686 6-10A6 6 0 0 0 2 6c0 4.314 6 10 6 10zm0-7a3 3 0 1 1 0-6 3 3 0 0 1 0 6z"/>
              </svg>
              <span className="current-dest-text">{device.currentDestination || 'Voo 360°'}</span>
            </div>
            <span className="playback-time-text">
              {formatPlaybackTime(device.elapsedSeconds, device.totalSeconds)} ({Math.round(progressFraction)}%)
            </span>
          </div>

          {/* Aviso de Próxima Escolha (quando interactionAt > 0) */}
          {interactionAt > 0 && (
            <div className={`interaction-warning-strip ${remainingInteraction > 0 && remainingInteraction <= 15 ? 'imminent' : ''}`}>
              {remainingInteraction > 0 ? (
                <span>
                  ⚡ Próxima escolha em <strong>{remainingInteraction}s</strong> (aos {formattedInteractionTime})
                </span>
              ) : (
                <span>
                  ✅ Escolha realizada aos {formattedInteractionTime}
                </span>
              )}
            </div>
          )}

          <div className="progress-bar-bg">
            <div className="progress-bar-fill" style={{ width: `${progressFraction}%` }} />
          </div>
        </div>
      ) : (
        <div className="device-idle-status-row">
          <span className="idle-label">
            {isStopped ? "Pausado / Aguardando início" : (device.online ? "Pronto para iniciar" : "Aparelho desligado ou sem internet")}
          </span>
          {device.currentDestination && (
            <span className="idle-last-dest">Último: {device.currentDestination}</span>
          )}
        </div>
      )}

      {/* Calibração de Altura (4 modos: Criança, Jovem, Adulto, Sentado + Stepper) */}
      <div className="device-height-section">
        <div className="height-section-header">
          <span className="height-label">Altura do Jogador</span>
          <span className="height-fine-value">{formattedFine}</span>
        </div>
        <div className="height-modes-grid-4">
          <button 
            type="button" 
            className={`btn-height-mode ${currentHeight === 'crianca' ? 'active' : ''}`}
            onClick={() => updateDeviceHeight(device.code, 'crianca', 0)}
            title="Perfil Criança"
          >
            Criança
          </button>
          <button 
            type="button" 
            className={`btn-height-mode ${currentHeight === 'adolescente' ? 'active' : ''}`}
            onClick={() => updateDeviceHeight(device.code, 'adolescente', 0)}
            title="Perfil Jovem / Adolescente"
          >
            Jovem
          </button>
          <button 
            type="button" 
            className={`btn-height-mode ${currentHeight === 'adulto' ? 'active' : ''}`}
            onClick={() => updateDeviceHeight(device.code, 'adulto', 0)}
            title="Perfil Adulto"
          >
            Adulto
          </button>
          <button 
            type="button" 
            className={`btn-height-mode ${currentHeight === 'sentado' ? 'active' : ''}`}
            onClick={() => updateDeviceHeight(device.code, 'sentado', 0)}
            title="Perfil Sentado"
          >
            Sentado
          </button>
        </div>
        <div className="height-fine-stepper-row">
          <button 
            type="button" 
            className="btn-stepper"
            onClick={() => handleFineAdjust(-5)}
            title="Diminuir 5 cm"
          >
            -5 cm
          </button>
          <span className="stepper-label">Ajuste Fino</span>
          <button 
            type="button" 
            className="btn-stepper"
            onClick={() => handleFineAdjust(5)}
            title="Aumentar 5 cm"
          >
            +5 cm
          </button>
        </div>
      </div>

      {/* Botão de Ação Dinâmico: Alterna entre Iniciar e Parar com Cores e Ícones */}
      <div className="device-main-action-wrapper">
        <button
          type="button"
          className={`btn-device-main-action ${isRunning ? 'stop' : 'play'}`}
          disabled={!device.online && !isRunning}
          onClick={() => {
            if (isRunning) {
              sendStopCommand(device.code);
            } else {
              sendPlayCommand(device.code, selectedVideo || null);
            }
          }}
        >
          {isRunning ? (
            <>
              <svg width="15" height="15" fill="currentColor" viewBox="0 0 16 16">
                <path d="M5 3.5h6A1.5 1.5 0 0 1 12.5 5v6a1.5 1.5 0 0 1-1.5 1.5H5A1.5 1.5 0 0 1 3.5 11V5A1.5 1.5 0 0 1 5 3.5z"/>
              </svg>
              PARAR EXPERIÊNCIA
            </>
          ) : (
            <>
              <svg width="15" height="15" fill="currentColor" viewBox="0 0 16 16">
                <path d="m11.596 8.697-6.363 3.692c-.54.313-1.233-.066-1.233-.697V4.308c0-.63.692-1.01 1.233-.696l6.363 3.692a.802.802 0 0 1 0 1.393z"/>
              </svg>
              INICIAR EXPERIÊNCIA
            </>
          )}
        </button>
      </div>

      {/* Ações Secundárias */}
      <div className="device-secondary-actions">
        <button
          type="button"
          className="btn-card-link-action"
          onClick={() => onOpenSelectVideo && onOpenSelectVideo(device)}
        >
          <svg width="13" height="13" fill="none" stroke="currentColor" strokeWidth="2" viewBox="0 0 24 24">
            <path strokeLinecap="round" strokeLinejoin="round" d="M15 10l4.553-2.276A1 1 0 0121 8.618v6.764a1 1 0 01-1.447.894L15 14M5 18h8a2 2 0 002-2V8a2 2 0 00-2-2H5a2 2 0 00-2 2v8a2 2 0 002 2z"/>
          </svg>
          Trocar Vídeo
        </button>

        <button
          type="button"
          className="btn-unlink-text"
          onClick={() => onUnlink && onUnlink(device.code)}
        >
          Desvincular
        </button>
      </div>
    </div>
  );
}
