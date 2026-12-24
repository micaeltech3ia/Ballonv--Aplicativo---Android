import React, { useState, useEffect } from 'react';
import { useData } from '../../context/DataContext';

export default function SelectVideoModal({ 
  isOpen, 
  onClose, 
  targetDevice = null, 
  targetArena = null 
}) {
  const { 
    sendSelectVideoCommand, 
    sendSelectVideoCollective, 
    updateArenaFixedVideo,
    sendPlayCommand,
    sendPlayCollective
  } = useData();

  // Catálogo de experiências 360° conhecidas do Balloon VR
  const defaultExperiences = [
    {
      id: "Voo de Balão sobre Canela",
      title: "Voo de Balão sobre Canela",
      subtitle: "360° 8K • Catedral de Pedra e Vales da Serra Gaúcha",
      duration: "06:00"
    },
    {
      id: "Parque do Caracol & Cascata",
      title: "Parque do Caracol & Cascata",
      subtitle: "360° VR • Voo sobre as matas e cascata",
      duration: "05:30"
    },
    {
      id: "Lago Negro & Bosques",
      title: "Lago Negro & Bosques",
      subtitle: "360° VR • Voo suave sobre os pedalinhos",
      duration: "05:00"
    },
    {
      id: "Criando Amigos (Modo Interativo)",
      title: "Criando Amigos (Modo Interativo)",
      subtitle: "Interativo • Decisão dinâmica de rotas no Quest",
      duration: "07:00"
    }
  ];

  // Agrupa vídeos conhecidos + disponíveis no headset alvo
  const [availableList, setAvailableList] = useState(defaultExperiences);
  const [selectedVideoId, setSelectedVideoId] = useState('');
  const [customVideoId, setCustomVideoId] = useState('');
  const [submitting, setSubmitting] = useState(false);

  useEffect(() => {
    if (isOpen) {
      const extraVideos = (targetDevice?.availableVideos || []).map(vid => ({
        id: vid,
        title: vid,
        subtitle: "Vídeo sincronizado do Headset",
        duration: "—"
      }));

      // Combina sem duplicatas
      const map = new Map();
      defaultExperiences.forEach(item => map.set(item.id, item));
      extraVideos.forEach(item => {
        if (!map.has(item.id)) map.set(item.id, item);
      });

      const combined = Array.from(map.values());
      setAvailableList(combined);

      // Define valor inicial
      const initial = targetDevice?.currentDestination || targetArena?.fixedVideoId || defaultExperiences[0].id;
      setSelectedVideoId(initial);
      setCustomVideoId('');
    }
  }, [isOpen, targetDevice, targetArena]);

  if (!isOpen) return null;

  const activeVideo = customVideoId.trim() || selectedVideoId;

  // Apenas definir o vídeo (comando select_video ou fixedVideoId)
  const handleSelectVideo = async () => {
    if (!activeVideo) return;
    setSubmitting(true);
    try {
      if (targetDevice) {
        // Individual
        await sendSelectVideoCommand(targetDevice.code, activeVideo);
      } else if (targetArena) {
        // Coletivo da Arena
        await updateArenaFixedVideo(targetArena.id, activeVideo);
        if (targetArena.deviceCodes && targetArena.deviceCodes.length > 0) {
          await sendSelectVideoCollective(targetArena.deviceCodes, activeVideo);
        }
      }
      onClose();
    } catch (_) {
      // Toast exibe erro
    } finally {
      setSubmitting(false);
    }
  };

  // Definir e dar PLAY imediatamente
  const handleSelectAndPlay = async () => {
    if (!activeVideo) return;
    setSubmitting(true);
    try {
      if (targetDevice) {
        await sendPlayCommand(targetDevice.code, activeVideo);
      } else if (targetArena) {
        await updateArenaFixedVideo(targetArena.id, activeVideo);
        if (targetArena.deviceCodes && targetArena.deviceCodes.length > 0) {
          await sendPlayCollective(targetArena.deviceCodes, activeVideo);
        }
      }
      onClose();
    } catch (_) {
      // Toast exibe erro
    } finally {
      setSubmitting(false);
    }
  };

  const isCollective = !targetDevice && Boolean(targetArena);

  return (
    <div className="modal-overlay" onClick={onClose}>
      <div className="modal-card select-video-modal" onClick={(e) => e.stopPropagation()} style={{ maxWidth: '580px' }}>
        <div className="modal-header">
          <h3 className="modal-header-title">
            <svg width="22" height="22" fill="none" stroke="currentColor" strokeWidth="2" viewBox="0 0 24 24">
              <path strokeLinecap="round" strokeLinejoin="round" d="M15 10l4.553-2.276A1 1 0 0121 8.618v6.764a1 1 0 01-1.447.894L15 14M5 18h8a2 2 0 002-2V8a2 2 0 00-2-2H5a2 2 0 00-2 2v8a2 2 0 002 2z"/>
            </svg>
            {isCollective 
              ? `Alterar Vídeo da Arena (${targetArena.name})`
              : `Alterar Vídeo do Óculos (${targetDevice?.displayName || targetDevice?.code})`}
          </h3>
          <button type="button" className="btn-modal-close" onClick={onClose}>&times;</button>
        </div>

        <div className="modal-body">
          <p style={{ fontSize: '0.875rem', color: 'var(--text-slate)', marginBottom: '1rem' }}>
            {isCollective
              ? `Selecione a experiência 360° para fixar na arena e disparar para os ${targetArena?.deviceCodes?.length || 0} óculos vinculados:`
              : `Selecione ou insira o vídeo que o óculos ${targetDevice?.code} deve carregar:`}
          </p>

          {/* Lista de Experiências */}
          <div className="video-options-list" style={{ display: 'flex', flexDirection: 'column', gap: '0.625rem', marginBottom: '1.25rem' }}>
            {availableList.map((video) => {
              const isSelected = !customVideoId && selectedVideoId === video.id;
              return (
                <div
                  key={video.id}
                  className={`video-option-card ${isSelected ? 'selected' : ''}`}
                  onClick={() => {
                    setSelectedVideoId(video.id);
                    setCustomVideoId('');
                  }}
                  style={{
                    display: 'flex',
                    alignItems: 'center',
                    justifyContent: 'space-between',
                    padding: '0.875rem 1rem',
                    borderRadius: '10px',
                    border: isSelected ? '2px solid var(--brand-cyan-dark)' : '1px solid var(--border-light)',
                    background: isSelected ? 'var(--brand-blue-light)' : 'var(--surface-white)',
                    cursor: 'pointer',
                    transition: 'all 0.15s ease'
                  }}
                >
                  <div style={{ display: 'flex', alignItems: 'center', gap: '0.75rem' }}>
                    <div style={{
                      width: '36px',
                      height: '36px',
                      borderRadius: '8px',
                      background: isSelected ? 'var(--brand-navy)' : 'var(--bg-dashboard)',
                      color: isSelected ? '#FFFFFF' : 'var(--text-dark)',
                      display: 'flex',
                      alignItems: 'center',
                      justifyContent: 'center',
                      flexShrink: 0
                    }}>
                      <svg width="18" height="18" fill="currentColor" viewBox="0 0 16 16">
                        <path d="M11.596 8.697-6.363 3.692c-.54.313-1.233-.066-1.233-.697V4.308c0-.63.692-1.01 1.233-.696l6.363 3.692a.802.802 0 0 1 0 1.393z"/>
                      </svg>
                    </div>
                    <div>
                      <div style={{ fontWeight: 700, fontSize: '0.9375rem', color: 'var(--text-dark)' }}>
                        {video.title}
                      </div>
                      <div style={{ fontSize: '0.75rem', color: 'var(--text-muted)' }}>
                        {video.subtitle}
                      </div>
                    </div>
                  </div>

                  <div style={{ display: 'flex', alignItems: 'center', gap: '0.5rem' }}>
                    {video.duration !== '—' && (
                      <span style={{
                        fontSize: '0.75rem',
                        fontWeight: 700,
                        padding: '0.2rem 0.5rem',
                        borderRadius: '4px',
                        background: 'var(--bg-dashboard)',
                        color: 'var(--text-slate)'
                      }}>
                        {video.duration}
                      </span>
                    )}
                    <input
                      type="radio"
                      name="selected_video_radio"
                      checked={isSelected}
                      onChange={() => {
                        setSelectedVideoId(video.id);
                        setCustomVideoId('');
                      }}
                      style={{ accentColor: 'var(--brand-orange)', cursor: 'pointer' }}
                    />
                  </div>
                </div>
              );
            })}
          </div>

          {/* Campo para vídeo personalizado */}
          <div className="form-group" style={{ marginBottom: 0 }}>
            <label className="form-label" style={{ color: 'var(--text-dark)', fontSize: '0.8125rem' }}>
              Ou digite um ID / Nome de Arquivo específico (.mp4 / videoId):
            </label>
            <input
              type="text"
              className="login-input"
              style={{
                background: 'var(--bg-dashboard)',
                color: 'var(--text-dark)',
                borderColor: customVideoId ? 'var(--brand-orange)' : 'var(--border-light)',
                paddingLeft: '0.875rem'
              }}
              placeholder="ex: voo_personalizado_8k"
              value={customVideoId}
              onChange={(e) => setCustomVideoId(e.target.value)}
            />
          </div>
        </div>

        <div className="modal-footer" style={{ display: 'flex', justifyContent: 'flex-end', gap: '0.75rem', flexWrap: 'wrap' }}>
          <button type="button" className="btn-modal-cancel" onClick={onClose} disabled={submitting}>
            Cancelar
          </button>
          
          <button
            type="button"
            className="btn-modal-submit"
            onClick={handleSelectVideo}
            disabled={submitting || !activeVideo}
            style={{ background: 'var(--brand-navy)', borderColor: 'var(--brand-navy)' }}
          >
            {submitting ? 'Enviando...' : 'Apenas Alterar Vídeo'}
          </button>

          <button
            type="button"
            className="btn-modal-submit"
            onClick={handleSelectAndPlay}
            disabled={submitting || !activeVideo}
            style={{ background: 'var(--brand-orange)', borderColor: 'var(--brand-orange)', color: '#FFFFFF' }}
          >
            {submitting ? 'Iniciando...' : '▶ Alterar & Iniciar (PLAY)'}
          </button>
        </div>
      </div>
    </div>
  );
}
