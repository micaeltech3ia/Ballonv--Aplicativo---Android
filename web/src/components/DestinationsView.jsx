import React from 'react';

export default function DestinationsView() {
  const sampleDestinations = [
    { 
      title: "Voo de Balão sobre Canela", 
      tag: "360° 8K", 
      desc: "Sobrevoo panorâmico ao nascer do sol sobre a Catedral de Pedra e os vales da Serra Gaúcha." 
    },
    { 
      title: "Parque do Caracol & Cascata", 
      tag: "360° VR", 
      desc: "Aproximação imersiva com sensação de altitude sobre as matas de araucárias." 
    },
    { 
      title: "Lago Negro & Bosques", 
      tag: "360° VR", 
      desc: "Voo calmo em altitude moderada com vistas deslumbrantes dos pedalinhos e bosques." 
    },
    { 
      title: "Criando Amigos (Modo Interativo)", 
      tag: "Interativo", 
      desc: "Voo com escolha dinâmica de rotas pelos visitantes nos controles do Quest." 
    }
  ];

  return (
    <div className="tab-content-container">
      <div className="action-filter-bar">
        <div className="filter-group">
          <div>
            <h3 style={{ fontSize: '1rem', fontWeight: 800, color: 'var(--text-dark)' }}>
              Destinos e Vídeos 360°
            </h3>
            <span style={{ fontSize: '0.8125rem', color: 'var(--text-muted)' }}>
              Sincronizados em tempo real com o aplicativo Quest
            </span>
          </div>
        </div>
      </div>

      <div className="devices-grid">
        {sampleDestinations.map((d, idx) => (
          <div key={idx} className="arena-card" style={{ cursor: 'default' }}>
            <div className="arena-card-top">
              <h3 className="arena-card-title">{d.title}</h3>
              <span className="arena-badge-capacity">{d.tag}</span>
            </div>
            <p style={{ fontSize: '0.8125rem', color: 'var(--text-muted)', lineHeight: 1.4 }}>
              {d.desc}
            </p>
            <div style={{ marginTop: 'auto', paddingTop: '0.75rem', borderTop: '1px solid #F1F5F9', fontSize: '0.75rem', fontWeight: 700, color: 'var(--brand-navy)' }}>
              Sincronizado nativamente no aplicativo Quest
            </div>
          </div>
        ))}
      </div>
    </div>
  );
}
