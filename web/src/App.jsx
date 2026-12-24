import React, { useState, useEffect } from 'react';
import { ThemeProvider } from './context/ThemeContext';
import { AuthProvider, useAuth } from './context/AuthContext';
import { DataProvider, useData } from './context/DataContext';

import LoginScreen from './components/LoginScreen';
import Sidebar from './components/Sidebar';
import Header from './components/Header';
import DashboardView from './components/DashboardView';
import ArenasView from './components/ArenasView';
import ArenaControlView from './components/ArenaControlView';
import GlobalDevicesView from './components/GlobalDevicesView';
import DestinationsView from './components/DestinationsView';
import ToastContainer from './components/ToastContainer';

import CreateArenaModal from './components/Modals/CreateArenaModal';
import LinkDeviceModal from './components/Modals/LinkDeviceModal';
import BatchHeightModal from './components/Modals/BatchHeightModal';
import EditOperatorModal from './components/Modals/EditOperatorModal';
import DeleteArenaModal from './components/Modals/DeleteArenaModal';
import DeleteDeviceModal from './components/Modals/DeleteDeviceModal';
import SelectVideoModal from './components/Modals/SelectVideoModal';
import ChooseDestinationModal from './components/Modals/ChooseDestinationModal';

function MainLayout() {
  const { isLoggedIn, operatorSession, isAdmin, enableDemo } = useAuth();
  const { arenas, permissionError } = useData();

  const [activeSection, setActiveSection] = useState('arenas'); // 'dashboard' | 'arenas' | 'oculos' | 'destinos'
  const [selectedArenaId, setSelectedArenaId] = useState('');
  const [mobileMenuOpen, setMobileMenuOpen] = useState(false);

  // Modais
  const [createArenaOpen, setCreateArenaOpen] = useState(false);
  const [linkDeviceOpen, setLinkDeviceOpen] = useState(false);
  const [linkDeviceInitialData, setLinkDeviceInitialData] = useState({ code: '', displayName: '', arenaId: '' });
  const [batchHeightOpen, setBatchHeightOpen] = useState(false);
  const [editOperatorOpen, setEditOperatorOpen] = useState(false);
  const [deleteArenaOpen, setDeleteArenaOpen] = useState(false);
  const [deleteDeviceOpen, setDeleteDeviceOpen] = useState(false);
  const [selectVideoModalOpen, setSelectVideoModalOpen] = useState(false);
  const [chooseDestinationOpen, setChooseDestinationOpen] = useState(false);
  const [destinationTargetInfo, setDestinationTargetInfo] = useState({ arena: null, targetCodes: [] });

  const [arenaForEdit, setArenaForEdit] = useState(null);
  const [arenaForDelete, setArenaForDelete] = useState(null);
  const [deviceForDelete, setDeviceForDelete] = useState(null);
  const [videoTargetDevice, setVideoTargetDevice] = useState(null);
  const [videoTargetArena, setVideoTargetArena] = useState(null);

  const handleOpenLinkModal = ({ initialCode = '', initialDisplayName = '', targetArenaId = '' } = {}) => {
    setLinkDeviceInitialData({
      code: initialCode,
      displayName: initialDisplayName,
      arenaId: targetArenaId || selectedArenaId
    });
    setLinkDeviceOpen(true);
  };

  const handleOpenSelectVideo = ({ device, arena } = {}) => {
    setVideoTargetDevice(device || null);
    const targetA = arena || arenas.find(a => a.id === selectedArenaId) || null;
    setVideoTargetArena(targetA);
    setSelectVideoModalOpen(true);
  };

  const handleOpenChooseDestination = ({ arena, targetCodes = [] } = {}) => {
    const targetA = arena || arenas.find(a => a.id === selectedArenaId) || null;
    setDestinationTargetInfo({ arena: targetA, targetCodes });
    setChooseDestinationOpen(true);
  };

  // Se for sessão de operador de arena, direciona direto para a arena dele
  useEffect(() => {
    if (operatorSession && operatorSession.arenaId) {
      setSelectedArenaId(operatorSession.arenaId);
    }
  }, [operatorSession]);

  if (!isLoggedIn) {
    return <LoginScreen />;
  }

  const selectedArena = arenas.find(a => a.id === selectedArenaId);

  // Título e Subtítulo dinâmicos no Header
  let headerTitle = "Unidades e Arenas";
  let headerSubtitle = "Selecione uma Arena para Acessar a Cabine de Comando";

  if (selectedArena) {
    headerTitle = selectedArena.name;
    headerSubtitle = selectedArena.googleMapsUrl 
      ? `Gramado Experience • Visualizar no Google Maps ↗`
      : `Gramado Experience • Painel de Disparo`;
  } else if (activeSection === 'dashboard' && isAdmin) {
    headerTitle = "Dashboard Executivo";
    headerSubtitle = "Visão Global • Estatísticas e Operações em Tempo Real";
  } else if (activeSection === 'oculos' && isAdmin) {
    headerTitle = "Gerenciamento de Óculos VR";
    headerSubtitle = "Todos os Headsets Meta Quest Cadastrados no Sistema";
  } else if (activeSection === 'destinos' && isAdmin) {
    headerTitle = "Experiências e Destinos VR";
    headerSubtitle = "Vídeos 360° Disponíveis nos Headsets";
  }

  return (
    <div className="dashboard-layout">
      {/* Sidebar Lateral */}
      <Sidebar
        activeSection={selectedArenaId ? '' : activeSection}
        onSelectSection={(sec) => {
          setSelectedArenaId('');
          setActiveSection(sec);
        }}
        isOpen={mobileMenuOpen}
        onClose={() => setMobileMenuOpen(false)}
      />

      {/* Conteúdo Principal */}
      <main className="app-main">
        <Header
          title={headerTitle}
          subtitle={headerSubtitle}
          mapsUrl={selectedArena?.googleMapsUrl}
          showBackButton={Boolean(selectedArena && isAdmin)}
          onBack={() => setSelectedArenaId('')}
          onToggleMenu={() => setMobileMenuOpen(!mobileMenuOpen)}
        />

        {/* Alerta Elegante para Permissões do Firestore */}
        {permissionError && (
          <div style={{ padding: '1rem 1.75rem 0' }}>
            <div className="permission-warning-banner">
              <div>
                <strong>Aviso de Permissões no Firebase:</strong> As regras de segurança do seu Firestore exigem login de administrador ou regra pública para leitura.
              </div>
              <button 
                type="button" 
                className="permission-warning-btn"
                onClick={enableDemo}
              >
                Alternar para Modo Demonstração
              </button>
            </div>
          </div>
        )}

        {/* Renderização Condicional de Vistas */}
        {selectedArena ? (
          <ArenaControlView
            arena={selectedArena}
            onOpenLinkModal={handleOpenLinkModal}
            onOpenBatchHeightModal={() => setBatchHeightOpen(true)}
            onOpenDeleteGhostModal={(code) => {
              setDeviceForDelete(code);
              setDeleteDeviceOpen(true);
            }}
            onOpenSelectVideoModal={handleOpenSelectVideo}
            onOpenChooseDestinationModal={handleOpenChooseDestination}
          />
        ) : activeSection === 'dashboard' && isAdmin ? (
          <DashboardView
            onSelectArena={(id) => setSelectedArenaId(id)}
            onOpenCreateModal={() => setCreateArenaOpen(true)}
            onOpenLinkModal={handleOpenLinkModal}
          />
        ) : activeSection === 'oculos' && isAdmin ? (
          <GlobalDevicesView
            onOpenLinkModal={handleOpenLinkModal}
            onOpenDeleteGhostModal={(code) => {
              setDeviceForDelete(code);
              setDeleteDeviceOpen(true);
            }}
            onOpenSelectVideoModal={handleOpenSelectVideo}
            onSelectArena={(id) => setSelectedArenaId(id)}
          />
        ) : activeSection === 'destinos' && isAdmin ? (
          <DestinationsView />
        ) : (
          <ArenasView
            onSelectArena={(id) => setSelectedArenaId(id)}
            onOpenCreateModal={() => setCreateArenaOpen(true)}
            onOpenEditOperatorModal={(id) => {
              const a = arenas.find(item => item.id === id);
              setArenaForEdit(a);
              setEditOperatorOpen(true);
            }}
            onOpenDeleteArenaModal={(id) => {
              const a = arenas.find(item => item.id === id);
              setArenaForDelete(a);
              setDeleteArenaOpen(true);
            }}
          />
        )}
      </main>

      {/* Modais Globais */}
      <CreateArenaModal
        isOpen={createArenaOpen}
        onClose={() => setCreateArenaOpen(false)}
      />

      <LinkDeviceModal
        isOpen={linkDeviceOpen}
        onClose={() => {
          setLinkDeviceOpen(false);
          setLinkDeviceInitialData({ code: '', displayName: '', arenaId: '' });
        }}
        preselectedArenaId={selectedArenaId}
        initialCode={linkDeviceInitialData.code}
        initialDisplayName={linkDeviceInitialData.displayName}
        initialArenaId={linkDeviceInitialData.arenaId}
      />

      <BatchHeightModal
        isOpen={batchHeightOpen}
        onClose={() => setBatchHeightOpen(false)}
        targetCodes={selectedArena?.deviceCodes || []}
      />

      <EditOperatorModal
        isOpen={editOperatorOpen}
        onClose={() => {
          setEditOperatorOpen(false);
          setArenaForEdit(null);
        }}
        arena={arenaForEdit}
      />

      <DeleteArenaModal
        isOpen={deleteArenaOpen}
        onClose={() => {
          setDeleteArenaOpen(false);
          setArenaForDelete(null);
        }}
        arena={arenaForDelete}
        onDeleted={(id) => {
          if (selectedArenaId === id) setSelectedArenaId('');
        }}
      />

      <DeleteDeviceModal
        isOpen={deleteDeviceOpen}
        onClose={() => {
          setDeleteDeviceOpen(false);
          setDeviceForDelete(null);
        }}
        deviceCode={deviceForDelete}
      />

      <SelectVideoModal
        isOpen={selectVideoModalOpen}
        onClose={() => {
          setSelectVideoModalOpen(false);
          setVideoTargetDevice(null);
          setVideoTargetArena(null);
        }}
        targetDevice={videoTargetDevice}
        targetArena={videoTargetArena}
      />

      <ChooseDestinationModal
        isOpen={chooseDestinationOpen}
        onClose={() => setChooseDestinationOpen(false)}
        arena={destinationTargetInfo.arena}
        targetCodes={destinationTargetInfo.targetCodes}
        destinations={[
          { name: "Voo de Balão sobre Canela", tag: "360° 8K" },
          { name: "Parque do Caracol & Cascata", tag: "360° VR" },
          { name: "Lago Negro & Bosques", tag: "360° VR" },
          { name: "Criando Amigos (Modo Interativo)", tag: "Interativo" }
        ]}
      />

      {/* Notificações Flutuantes */}
      <ToastContainer />
    </div>
  );
}

export default function App() {
  return (
    <ThemeProvider>
      <AuthProvider>
        <DataProvider>
          <MainLayout />
        </DataProvider>
      </AuthProvider>
    </ThemeProvider>
  );
}
