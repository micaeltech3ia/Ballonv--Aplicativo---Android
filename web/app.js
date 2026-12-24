/**
 * BALLOON VR — PAINEL OPERACIONAL WEB RESPONSIVO
 * Módulo JavaScript com Firebase Auth, Cloud Firestore e Realtime Database.
 * Compatibilidade estrita com o contrato do app Android e headsets Meta Quest.
 */

import { initializeApp } from "https://www.gstatic.com/firebasejs/10.12.2/firebase-app.js";
import { 
  getAuth, 
  signInWithEmailAndPassword, 
  signOut, 
  onAuthStateChanged 
} from "https://www.gstatic.com/firebasejs/10.12.2/firebase-auth.js";
import { 
  getFirestore, 
  collection, 
  doc, 
  onSnapshot, 
  getDoc, 
  getDocs, 
  updateDoc, 
  setDoc, 
  deleteDoc, 
  runTransaction, 
  writeBatch, 
  arrayUnion, 
  arrayRemove, 
  serverTimestamp 
} from "https://www.gstatic.com/firebasejs/10.12.2/firebase-firestore.js";
import { 
  getDatabase, 
  ref, 
  onValue, 
  set, 
  update, 
  remove 
} from "https://www.gstatic.com/firebasejs/10.12.2/firebase-database.js";

// Configuração do Firebase fornecida para o projeto ballon-vr
const firebaseConfig = {
  apiKey: "AIzaSyASik6UV780nx6gSHnxxRx4qkKRKGpacnc",
  authDomain: "ballon-vr.firebaseapp.com",
  databaseURL: "https://ballon-vr-default-rtdb.firebaseio.com",
  projectId: "ballon-vr",
  storageBucket: "ballon-vr.firebasestorage.app",
  messagingSenderId: "685301555100",
  appId: "1:685301555100:web:621bf5221bc3824dc6b259",
  measurementId: "G-96LWKFPEQ0"
};

// Inicialização dos Serviços do Firebase
const app = initializeApp(firebaseConfig);
const auth = getAuth(app);
const db = getFirestore(app);
const rtdb = getDatabase(app);

// Estado Global da Aplicação
const state = {
  // Autenticação & Sessão
  currentUser: null,
  operatorSession: null, // { arenaId, arenaName, username }
  selectedLoginTab: "arena", // 'arena' | 'admin'

  // Navegação
  activeNavSection: "arenas", // 'dashboard' | 'arenas' | 'oculos' | 'destinos'
  selectedArenaId: "",
  isInsideArena: false,

  // Dados em Tempo Real
  arenas: [],
  firestoreDevicesMap: new Map(),
  rtdbDevicesMap: new Map(),
  combinedDevices: [],
  balloonIndex: 0,

  // Filtros
  searchQuery: "",
  statusFilter: "todos",
  globalSearchQuery: "",
  globalStatusFilter: "todos",
  arenasSearchQuery: "",

  // Ações em lote
  activelyPlayingCodes: new Set(),
  batchSelectedHeightMode: "adulto",

  // Temporizadores
  clockTimer: null,
  heartbeatTimer: null
};

// ============================================================================
// 1. UTILITÁRIOS & FORMATAÇÃO (IDÊNTICOS AO KOTLIN)
// ============================================================================

function isOnline(lastSeen) {
  if (!lastSeen || lastSeen <= 0) return false;
  const now = Date.now();
  return (now - lastSeen) < 90000; // Online se batimento nos últimos 90 segundos
}

function normalizeStatus(raw) {
  const s = (raw || "menu").toString().trim().toLowerCase();
  if (s === "tocando" || s === "playing") return "tocando";
  if (s === "pergunta_em_breve" || s === "prompting_soon") return "pergunta_em_breve";
  if (s === "escolhendo" || s === "choosing") return "escolhendo";
  if (s === "parado" || s === "paused" || s === "stopped") return "parado";
  return "menu";
}

function formatLastSeen(lastSeen) {
  if (!lastSeen || lastSeen <= 0) return "Nunca visto";
  const diffMinutes = Math.floor((Date.now() - lastSeen) / 60000);
  if (diffMinutes < 1) return "Há poucos segundos";
  if (diffMinutes === 1) return "Há 1 minuto";
  if (diffMinutes < 60) return `Há ${diffMinutes} minutos`;
  return "Há mais de 1 hora";
}

function formatPlaybackTime(elapsedSeconds = 0, totalSeconds = 360) {
  const elMin = Math.floor(elapsedSeconds / 60).toString().padStart(2, "0");
  const elSec = (elapsedSeconds % 60).toString().padStart(2, "0");
  const totMin = Math.floor(totalSeconds / 60).toString().padStart(2, "0");
  const totSec = (totalSeconds % 60).toString().padStart(2, "0");
  return `${elMin}:${elSec} / ${totMin}:${totSec}`;
}

function calculateNextRequestId(currentId) {
  if (!currentId || currentId < 1) return 1;
  return Number(currentId) + 1;
}

// Notificações Toast
function showToast(message, type = "info") {
  const container = document.getElementById("toast-container");
  if (!container) return;

  const toast = document.createElement("div");
  toast.className = `toast-item ${type}`;
  toast.innerHTML = `
    <span>${escapeHtml(message)}</span>
    <button type="button" style="color:#FFFFFF; opacity:0.8; font-weight:700; margin-left:8px;" onclick="this.parentElement.remove()">&times;</button>
  `;
  container.appendChild(toast);

  setTimeout(() => {
    toast.style.opacity = "0";
    toast.style.transform = "translateY(8px)";
    toast.style.transition = "all 0.25s ease";
    setTimeout(() => toast.remove(), 250);
  }, 4000);
}

function escapeHtml(str) {
  if (!str) return "";
  const div = document.createElement("div");
  div.textContent = str;
  return div.innerHTML;
}

// ============================================================================
// 2. SINCRONIZAÇÃO EM TEMPO REAL (FIRESTORE + RTDB HÍBRIDO)
// ============================================================================

function combineDevices() {
  const allCodes = new Set([
    ...state.firestoreDevicesMap.keys(),
    ...state.rtdbDevicesMap.keys()
  ]);

  const list = [];
  for (const code of allCodes) {
    const f = state.firestoreDevicesMap.get(code);
    const r = state.rtdbDevicesMap.get(code);

    let dev = null;
    if (f && r) {
      dev = {
        ...f,
        lastSeen: Math.max(f.lastSeen || 0, r.lastSeen || 0),
        status: (f.status && f.status !== "menu") ? f.status : (r.status || f.status || "menu"),
        destinationOptions: (f.destinationOptions && f.destinationOptions.length > 0) ? f.destinationOptions : (r.destinationOptions || []),
        currentDestination: f.currentDestination || r.currentDestination || "",
        elapsedSeconds: (f.elapsedSeconds > 0) ? f.elapsedSeconds : (r.elapsedSeconds || 0),
        totalSeconds: (f.totalSeconds > 0) ? f.totalSeconds : (r.totalSeconds || 360),
        batteryLevel: (f.batteryLevel > 0) ? f.batteryLevel : (r.batteryLevel || 100),
        arenaId: f.arenaId || r.arenaId || "",
        arenaName: f.arenaName || r.arenaName || "",
        displayName: f.displayName || r.displayName || `Quest ${code}`,
        availableVideos: (f.availableVideos && f.availableVideos.length > 0) ? f.availableVideos : (r.availableVideos || [])
      };
    } else if (f) {
      dev = { ...f };
    } else if (r) {
      dev = { ...r };
    }

    if (dev) {
      dev.online = isOnline(dev.lastSeen);
      list.push(dev);
    }
  }

  state.combinedDevices = list;
  renderCurrentView();
}

function listenToRealtimeData() {
  // 1. Escuta Coleção 'arenas' no Firestore
  onSnapshot(collection(db, "arenas"), (snapshot) => {
    state.arenas = snapshot.docs.map(docSnap => {
      const data = docSnap.data();
      return {
        id: docSnap.id,
        name: data.name || "Arena",
        googleMapsUrl: data.googleMapsUrl || "",
        maxDevices: Number(data.maxDevices) || 4,
        deviceCodes: Array.isArray(data.deviceCodes) ? data.deviceCodes : [],
        operatorUsername: data.operatorUsername || "",
        operatorPassword: data.operatorPassword || "",
        fixedBalloonIndex: Number(data.fixedBalloonIndex) || 0,
        fixedVideoId: data.fixedVideoId || ""
      };
    });

    const badge = document.getElementById("nav-arenas-badge");
    if (badge) badge.textContent = state.arenas.length;

    // Se estiver em sessão de operador, garante que arena selecionada é a dele
    if (state.operatorSession) {
      state.selectedArenaId = state.operatorSession.arenaId;
      state.isInsideArena = true;
    }

    renderCurrentView();
    updateArenaSelectDropdowns();
  }, (err) => {
    console.error("Erro ao observar arenas:", err);
  });

  // 2. Escuta Coleção 'devices' no Firestore
  onSnapshot(collection(db, "devices"), (snapshot) => {
    state.firestoreDevicesMap.clear();
    snapshot.docs.forEach(docSnap => {
      const data = docSnap.data();
      const code = (data.code || docSnap.id).toString().trim().toUpperCase();
      let lastSeenMillis = 0;
      if (data.lastSeen && typeof data.lastSeen.toDate === "function") {
        lastSeenMillis = data.lastSeen.toDate().getTime();
      } else if (typeof data.lastSeen === "number") {
        lastSeenMillis = data.lastSeen;
      }

      state.firestoreDevicesMap.set(code, {
        code,
        displayName: data.displayName || `Quest ${code}`,
        deviceModel: data.deviceModel || "Meta Quest",
        appVersion: data.appVersion || "1.0",
        lastSeen: lastSeenMillis,
        arenaId: data.arenaId || "",
        arenaName: data.arenaName || "",
        heightMode: data.heightMode || "adulto",
        heightFineCm: Number(data.heightFineCm) || 0,
        status: normalizeStatus(data.status),
        destinationOptions: Array.isArray(data.destinationOptions) ? data.destinationOptions : [],
        currentDestination: data.currentDestination || "",
        elapsedSeconds: Number(data.elapsedSeconds) || 0,
        totalSeconds: Number(data.totalSeconds) || 360,
        batteryLevel: Number(data.batteryLevel) || 100,
        availableVideos: Array.isArray(data.availableVideos) ? data.availableVideos : []
      });
    });
    combineDevices();
  }, (err) => {
    console.error("Erro ao observar devices no Firestore:", err);
  });

  // 3. Escuta 'devices' no Realtime Database (RTDB)
  try {
    const rtdbDevicesRef = ref(rtdb, "devices");
    onValue(rtdbDevicesRef, (snapshot) => {
      state.rtdbDevicesMap.clear();
      const val = snapshot.val();
      if (val) {
        Object.entries(val).forEach(([key, data]) => {
          if (!data) return;
          const code = (data.code || key).toString().trim().toUpperCase();
          state.rtdbDevicesMap.set(code, {
            code,
            displayName: data.displayName || `Quest ${code}`,
            deviceModel: data.deviceModel || "Meta Quest",
            appVersion: data.appVersion || "1.0",
            lastSeen: Number(data.lastSeen) || 0,
            arenaId: data.arenaId || "",
            arenaName: data.arenaName || "",
            heightMode: data.heightMode || "adulto",
            heightFineCm: Number(data.heightFineCm) || 0,
            status: normalizeStatus(data.status),
            destinationOptions: Array.isArray(data.destinationOptions) ? data.destinationOptions : [],
            currentDestination: data.currentDestination || "",
            elapsedSeconds: Number(data.elapsedSeconds) || 0,
            totalSeconds: Number(data.totalSeconds) || 360,
            batteryLevel: Number(data.batteryLevel) || 100,
            availableVideos: Array.isArray(data.availableVideos) ? data.availableVideos : []
          });
        });
      }
      combineDevices();
    });
  } catch (e) {
    console.warn("RTDB listeners não iniciados:", e);
  }

  // 4. Escuta 'control/balloon' no Firestore
  onSnapshot(doc(db, "control", "balloon"), (docSnap) => {
    if (docSnap.exists()) {
      state.balloonIndex = Number(docSnap.data().index) || 0;
    } else {
      state.balloonIndex = 0;
    }
    updateBalloonWidgetUI();
  });
}

function updateBalloonWidgetUI() {
  const badge = document.getElementById("balloon-active-badge");
  if (!badge) return;
  if (state.balloonIndex === 1) {
    badge.textContent = "Criando Amigos (1)";
    badge.className = "balloon-badge-index amigos";
  } else {
    badge.textContent = "Ar Quente (0)";
    badge.className = "balloon-badge-index";
  }
}

async function toggleBalloonIndex() {
  const next = state.balloonIndex === 0 ? 1 : 0;
  try {
    await setDoc(doc(db, "control", "balloon"), { index: next }, { merge: true });
    showToast(`Tema do Balão alterado para: ${next === 1 ? "Criando Amigos (1)" : "Ar Quente (0)"}`, "success");
  } catch (e) {
    showToast(`Erro ao alternar balão: ${e.message}`, "error");
  }
}

// ============================================================================
// 3. COMANDOS REMOTOS (CONTRATO ESTRETO FIRESTORE)
// ============================================================================

async function sendPlayCommand(deviceId, videoId = null) {
  const target = (deviceId || "balloonQuest").trim().toUpperCase();
  const docRef = doc(db, "remoteCommands", target);

  try {
    const nextRequestId = await runTransaction(db, async (transaction) => {
      const sfDoc = await transaction.get(docRef);
      const currentId = sfDoc.exists() ? sfDoc.data().requestId : null;
      const nextId = calculateNextRequestId(currentId);
      
      const payload = {
        command: "play",
        requestId: nextId
      };
      if (videoId && videoId.trim()) {
        payload.videoId = videoId.trim();
      }

      transaction.set(docRef, payload);
      return nextId;
    });

    state.activelyPlayingCodes.add(target);
    showToast(`Comando PLAY enviado para ${target} (#${nextRequestId})`, "success");
    return nextRequestId;
  } catch (error) {
    showToast(`Falha ao enviar Play para ${target}: ${error.message}`, "error");
    throw error;
  }
}

async function sendStopCommand(deviceId) {
  const target = (deviceId || "balloonQuest").trim().toUpperCase();
  const docRef = doc(db, "remoteCommands", target);

  try {
    const nextRequestId = await runTransaction(db, async (transaction) => {
      const sfDoc = await transaction.get(docRef);
      const currentId = sfDoc.exists() ? sfDoc.data().requestId : null;
      const nextId = calculateNextRequestId(currentId);

      // Contrato estrito: estritamente apenas command e requestId
      const payload = {
        command: "stop",
        requestId: nextId
      };

      transaction.set(docRef, payload);
      return nextId;
    });

    state.activelyPlayingCodes.delete(target);
    showToast(`Comando STOP enviado para ${target} (#${nextRequestId})`, "success");
    return nextRequestId;
  } catch (error) {
    showToast(`Falha ao enviar Stop para ${target}: ${error.message}`, "error");
    throw error;
  }
}

async function sendPlayCollective(deviceCodes, videoId = null) {
  if (!deviceCodes || deviceCodes.length === 0) {
    showToast("Nenhum óculos disponível para iniciar", "error");
    return;
  }

  showToast(`Iniciando ${deviceCodes.length} óculos simultaneamente...`, "info");
  let successes = 0;
  for (const code of deviceCodes) {
    try {
      await sendPlayCommand(code, videoId);
      successes++;
    } catch (_) {}
  }
  showToast(`${successes} de ${deviceCodes.length} óculos iniciados com sucesso!`, "success");
}

async function sendStopCollective(deviceCodes) {
  if (!deviceCodes || deviceCodes.length === 0) {
    showToast("Nenhum óculos para parar", "error");
    return;
  }

  let successes = 0;
  for (const code of deviceCodes) {
    try {
      await sendStopCommand(code);
      successes++;
    } catch (_) {}
  }
  showToast(`${successes} óculos parados com sucesso!`, "info");
}

// ============================================================================
// 4. CALIBRAÇÃO DE ALTURA (INDIVIDUAL & COLETIVA)
// ============================================================================

async function updateDeviceHeight(code, heightMode, heightFineCm) {
  const sanitized = code.trim().toUpperCase();
  const clampedFine = Math.max(-30, Math.min(30, Number(heightFineCm) || 0));

  try {
    // 1. Atualiza no Firestore
    await updateDoc(doc(db, "devices", sanitized), {
      heightMode: heightMode,
      heightFineCm: clampedFine
    });

    // 2. Atualiza no RTDB
    try {
      await update(ref(rtdb, `devices/${sanitized}`), {
        heightMode: heightMode,
        heightFineCm: clampedFine
      });
    } catch (_) {}

    showToast(`Altura do óculos ${sanitized} ajustada: ${heightMode} (${clampedFine > 0 ? "+" : ""}${clampedFine} cm)`, "success");
  } catch (e) {
    showToast(`Erro ao calibrar altura: ${e.message}`, "error");
  }
}

async function updateArenaDevicesHeight(deviceCodes, heightMode, heightFineCm = 0) {
  if (!deviceCodes || deviceCodes.length === 0) return;
  const clampedFine = Math.max(-30, Math.min(30, Number(heightFineCm) || 0));

  try {
    const batch = writeBatch(db);
    for (const code of deviceCodes) {
      const sanitized = code.trim().toUpperCase();
      batch.update(doc(db, "devices", sanitized), {
        heightMode: heightMode,
        heightFineCm: clampedFine
      });
    }
    await batch.commit();

    // Sincroniza RTDB
    for (const code of deviceCodes) {
      try {
        await update(ref(rtdb, `devices/${code.trim().toUpperCase()}`), {
          heightMode: heightMode,
          heightFineCm: clampedFine
        });
      } catch (_) {}
    }

    showToast(`Altura calibrada para ${deviceCodes.length} óculos: ${heightMode.toUpperCase()}!`, "success");
  } catch (e) {
    showToast(`Erro na calibração em lote: ${e.message}`, "error");
  }
}

// ============================================================================
// 5. GESTÃO DE ARENAS & VINCULAÇÃO DE ÓCULOS
// ============================================================================

async function createArena(name, googleMapsUrl, maxDevices, operatorUser, operatorPass) {
  const arenaId = "arena_" + Date.now();
  const arenaData = {
    name: name.trim(),
    googleMapsUrl: googleMapsUrl.trim(),
    maxDevices: Number(maxDevices) || 4,
    deviceCodes: [],
    operatorUsername: operatorUser.trim(),
    operatorPassword: operatorPass.trim(),
    createdAt: serverTimestamp()
  };

  try {
    await setDoc(doc(db, "arenas", arenaId), arenaData);

    try {
      await set(ref(rtdb, `arenas/${arenaId}`), {
        ...arenaData,
        createdAt: Date.now()
      });
    } catch (_) {}

    showToast(`Arena "${name}" criada com sucesso!`, "success");
    closeAllModals();
  } catch (e) {
    showToast(`Erro ao criar arena: ${e.message}`, "error");
  }
}

async function linkDeviceToArena(code, arenaId, displayName = "") {
  const sanitized = code.trim().toUpperCase();
  const arena = state.arenas.find(a => a.id === arenaId);
  const arenaName = arena ? arena.name : "Arena";

  const updates = {
    arenaId: arenaId,
    arenaName: arenaName
  };
  if (displayName.trim()) {
    updates.displayName = displayName.trim();
  }

  try {
    // 1. Atualiza ou cria documento em devices/{code}
    try {
      await updateDoc(doc(db, "devices", sanitized), updates);
    } catch (_) {
      await setDoc(doc(db, "devices", sanitized), {
        code: sanitized,
        displayName: displayName.trim() || `Quest ${sanitized}`,
        arenaId: arenaId,
        arenaName: arenaName,
        heightMode: "adulto",
        heightFineCm: 0,
        status: "menu",
        lastSeen: Date.now()
      });
    }

    // 2. Adiciona ao array de deviceCodes da arena
    await updateDoc(doc(db, "arenas", arenaId), {
      deviceCodes: arrayUnion(sanitized)
    });

    // 3. Sincroniza RTDB
    try {
      await update(ref(rtdb, `devices/${sanitized}`), updates);
    } catch (_) {}

    showToast(`Óculos ${sanitized} vinculado com sucesso à ${arenaName}!`, "success");
    closeAllModals();
  } catch (e) {
    showToast(`Erro ao vincular óculos: ${e.message}`, "error");
  }
}

async function unlinkDeviceFromArena(code, arenaId) {
  const sanitized = code.trim().toUpperCase();
  try {
    await updateDoc(doc(db, "devices", sanitized), {
      arenaId: "",
      arenaName: ""
    });

    if (arenaId) {
      await updateDoc(doc(db, "arenas", arenaId), {
        deviceCodes: arrayRemove(sanitized)
      });
    }

    try {
      await update(ref(rtdb, `devices/${sanitized}`), {
        arenaId: "",
        arenaName: ""
      });
    } catch (_) {}

    showToast(`Óculos ${sanitized} desvinculado da arena.`, "info");
  } catch (e) {
    showToast(`Erro ao desvincular: ${e.message}`, "error");
  }
}

async function deleteDevice(code, arenaId = null) {
  const sanitized = code.trim().toUpperCase();
  try {
    if (arenaId) {
      await updateDoc(doc(db, "arenas", arenaId), {
        deviceCodes: arrayRemove(sanitized)
      });
    }

    await deleteDoc(doc(db, "devices", sanitized));

    try {
      await remove(ref(rtdb, `devices/${sanitized}`));
    } catch (_) {}

    try {
      await deleteDoc(doc(db, "remoteCommands", sanitized));
    } catch (_) {}

    showToast(`Óculos fantasma ${sanitized} removido com sucesso.`, "success");
    closeAllModals();
  } catch (e) {
    showToast(`Erro ao excluir óculos: ${e.message}`, "error");
  }
}

async function deleteArena(arenaId) {
  const arena = state.arenas.find(a => a.id === arenaId);
  if (!arena) return;

  try {
    // Desvincula todos os óculos da arena
    for (const code of arena.deviceCodes) {
      await unlinkDeviceFromArena(code, arenaId);
    }

    await deleteDoc(doc(db, "arenas", arenaId));

    try {
      await remove(ref(rtdb, `arenas/${arenaId}`));
    } catch (_) {}

    showToast(`Arena "${arena.name}" excluída.`, "info");
    closeAllModals();
    if (state.selectedArenaId === arenaId) {
      state.isInsideArena = false;
      state.selectedArenaId = "";
    }
  } catch (e) {
    showToast(`Erro ao excluir arena: ${e.message}`, "error");
  }
}

// ============================================================================
// 6. RENDERIZAÇÃO DE TELAS & COMPONENTES VISUAIS
// ============================================================================

function renderCurrentView() {
  if (!state.currentUser && !state.operatorSession) return;

  const isAdmin = !state.operatorSession;
  const isInside = state.isInsideArena;

  // Atualiza crachá do usuário na barra lateral
  const userDisplayName = document.getElementById("user-display-name");
  const userAvatar = document.getElementById("user-avatar");
  const userScopeLabel = document.getElementById("user-scope-label");

  if (state.operatorSession) {
    userDisplayName.textContent = state.operatorSession.username;
    userAvatar.textContent = state.operatorSession.username.charAt(0).toUpperCase();
    userScopeLabel.innerHTML = `<span class="dot"></span> <span>Operador (${escapeHtml(state.operatorSession.arenaName)})</span>`;
  } else {
    const adminEmail = state.currentUser?.email || "Admin";
    userDisplayName.textContent = adminEmail.split("@")[0];
    userAvatar.textContent = adminEmail.charAt(0).toUpperCase();
    userScopeLabel.innerHTML = `<span class="dot"></span> <span>Administrador Global</span>`;
  }

  // Controle de visibilidade dos itens de navegação para operador
  const navDashboard = document.getElementById("nav-dashboard");
  const navOculos = document.getElementById("nav-oculos");
  const navDestinos = document.getElementById("nav-destinos");

  if (navDashboard) navDashboard.style.display = isAdmin ? "flex" : "none";
  if (navOculos) navOculos.style.display = isAdmin ? "flex" : "none";
  if (navDestinos) navDestinos.style.display = isAdmin ? "flex" : "none";

  // Seções da visualização
  const secDashboard = document.getElementById("section-dashboard");
  const secArenas = document.getElementById("section-arenas");
  const secArenaControl = document.getElementById("section-arena-control");
  const secOculos = document.getElementById("section-oculos");
  const secDestinos = document.getElementById("section-destinos");

  secDashboard.style.display = "none";
  secArenas.style.display = "none";
  secArenaControl.style.display = "none";
  secOculos.style.display = "none";
  secDestinos.style.display = "none";

  const btnBack = document.getElementById("btn-back-to-arenas");
  const pageTitle = document.getElementById("header-page-title");
  const pageSubtitle = document.getElementById("header-page-subtitle");

  // Destaca item ativo na sidebar
  document.querySelectorAll(".nav-item").forEach(item => {
    item.classList.toggle("active", item.getAttribute("data-section") === state.activeNavSection);
  });

  if (isInside && state.selectedArenaId) {
    // 1. Painel de Controle de Arena Específica
    secArenaControl.style.display = "flex";
    btnBack.style.display = isAdmin ? "inline-flex" : "none";

    const currentArena = state.arenas.find(a => a.id === state.selectedArenaId) || { name: "Arena", googleMapsUrl: "" };
    pageTitle.textContent = currentArena.name;
    
    if (currentArena.googleMapsUrl) {
      pageSubtitle.innerHTML = `Gramado Experience • <a href="${escapeHtml(currentArena.googleMapsUrl)}" target="_blank" rel="noopener">Abrir no Google Maps ↗</a>`;
    } else {
      pageSubtitle.textContent = "Gramado Experience • Painel de Disparo";
    }

    renderArenaControlView(currentArena);
  } else if (state.activeNavSection === "dashboard" && isAdmin) {
    // 2. Dashboard Geral (Admin)
    secDashboard.style.display = "flex";
    btnBack.style.display = "none";
    pageTitle.textContent = "Dashboard Executivo";
    pageSubtitle.textContent = "Visão Global • Estatísticas e Operações em Tempo Real";
    renderDashboardView();
  } else if (state.activeNavSection === "oculos" && isAdmin) {
    // 3. Gestão Global de Óculos VR (Admin)
    secOculos.style.display = "flex";
    btnBack.style.display = "none";
    pageTitle.textContent = "Gerenciamento de Óculos VR";
    pageSubtitle.textContent = "Todos os Headsets Meta Quest Cadastrados no Sistema";
    renderGlobalDevicesView();
  } else if (state.activeNavSection === "destinos" && isAdmin) {
    // 4. Destinos 360° (Admin)
    secDestinos.style.display = "flex";
    btnBack.style.display = "none";
    pageTitle.textContent = "Experiências e Destinos VR";
    pageSubtitle.textContent = "Vídeos 360° Disponíveis nos Headsets";
    renderDestinationsView();
  } else {
    // 5. Lista de Arenas (Padrão)
    secArenas.style.display = "flex";
    btnBack.style.display = "none";
    pageTitle.textContent = "Unidades e Arenas";
    pageSubtitle.textContent = "Selecione uma Arena para Acessar a Cabine de Comando";
    renderArenasListView();
  }
}

// Renderiza Painel de Controle da Arena Selecionada
function renderArenaControlView(arena) {
  const targetCodes = new Set((arena.deviceCodes || []).map(c => c.toUpperCase()));
  const arenaDevices = state.combinedDevices.filter(d => targetCodes.has(d.code) || (d.arenaId && d.arenaId === arena.id));

  // Atualiza KPIs da Arena
  const total = arenaDevices.length;
  const online = arenaDevices.filter(d => d.online).length;
  const playing = arenaDevices.filter(d => d.online && (d.status === "tocando" || state.activelyPlayingCodes.has(d.code))).length;
  const choosing = arenaDevices.filter(d => d.online && (d.status === "escolhendo" || d.status === "pergunta_em_breve")).length;
  const ready = arenaDevices.filter(d => d.online && d.status === "menu" && !state.activelyPlayingCodes.has(d.code)).length;
  const offline = total - online;

  document.getElementById("arena-kpi-total").textContent = total;
  document.getElementById("arena-kpi-online").textContent = online;
  document.getElementById("arena-kpi-playing").textContent = playing;
  document.getElementById("arena-kpi-choosing").textContent = choosing;
  document.getElementById("arena-kpi-ready").textContent = ready;
  document.getElementById("arena-kpi-offline").textContent = offline;

  // Filtragem dos dispositivos
  const query = state.searchQuery.toLowerCase().trim();
  const filter = state.statusFilter;

  const filtered = arenaDevices.filter(d => {
    const matchesQuery = !query || 
      d.displayName.toLowerCase().includes(query) || 
      d.code.toLowerCase().includes(query) ||
      d.currentDestination.toLowerCase().includes(query);

    let matchesFilter = true;
    if (filter === "conectados") matchesFilter = d.online;
    else if (filter === "tocando") matchesFilter = d.online && (d.status === "tocando" || state.activelyPlayingCodes.has(d.code));
    else if (filter === "pergunta_em_breve") matchesFilter = d.online && d.status === "pergunta_em_breve";
    else if (filter === "escolhendo") matchesFilter = d.online && d.status === "escolhendo";
    else if (filter === "menu") matchesFilter = d.online && d.status === "menu";
    else if (filter === "parado") matchesFilter = d.status === "parado";
    else if (filter === "desconectado") matchesFilter = !d.online;

    return matchesQuery && matchesFilter;
  });

  const grid = document.getElementById("arena-devices-grid");
  const emptyView = document.getElementById("arena-empty-devices");

  if (arenaDevices.length === 0) {
    grid.innerHTML = "";
    emptyView.style.display = "flex";
    return;
  }
  emptyView.style.display = "none";

  grid.innerHTML = filtered.map(dev => renderDeviceCardHtml(dev)).join("");
  attachDeviceCardEventListeners();
}

// Renderiza HTML do Card de Óculos VR
function renderDeviceCardHtml(dev) {
  const isDevPlaying = dev.online && (dev.status === "tocando" || state.activelyPlayingCodes.has(dev.code));
  const cardClass = `device-card ${isDevPlaying ? "playing" : ""} ${!dev.online ? "offline" : ""}`;

  let badgeClass = "badge-menu";
  let statusText = "Menu Principal";

  if (!dev.online) {
    badgeClass = "badge-desconectado";
    statusText = "Desconectado";
  } else if (isDevPlaying) {
    badgeClass = "badge-tocando";
    statusText = "Reproduzindo";
  } else if (dev.status === "pergunta_em_breve") {
    badgeClass = "badge-escolhendo";
    statusText = "Pergunta em breve";
  } else if (dev.status === "escolhendo") {
    badgeClass = "badge-escolhendo";
    statusText = "Escolhendo destino";
  } else if (dev.status === "parado") {
    badgeClass = "badge-parado";
    statusText = "Parado";
  }

  const progressFraction = dev.totalSeconds > 0 ? Math.min(100, Math.max(0, (dev.elapsedSeconds / dev.totalSeconds) * 100)) : 0;
  const currentHeight = dev.heightMode || "adulto";
  const fineCm = Number(dev.heightFineCm) || 0;
  const formattedFine = fineCm > 0 ? `+${fineCm} cm` : `${fineCm} cm`;

  // Vídeos disponíveis se houver
  const videosOptions = (dev.availableVideos || []).map(v => 
    `<option value="${escapeHtml(v)}">${escapeHtml(v)}</option>`
  ).join("");

  return `
    <div class="${cardClass}" data-device-code="${dev.code}">
      <!-- Topo do Card -->
      <div class="device-card-header">
        <div class="device-identity">
          <div class="device-icon-box">
            <img src="assets/oculos_icon.svg" alt="Quest">
          </div>
          <div class="device-name-box">
            <span class="device-display-name">${escapeHtml(dev.displayName)}</span>
            <span class="device-code-tag">${dev.code}</span>
          </div>
        </div>
        <span class="device-status-badge ${badgeClass}">
          <span class="badge-dot"></span>
          ${statusText}
        </span>
      </div>

      <!-- Metadados: Bateria & Presença -->
      <div class="device-meta-row">
        <div class="meta-item battery-badge ${dev.batteryLevel <= 20 ? "low" : ""}">
          <svg width="14" height="14" fill="currentColor" viewBox="0 0 16 16">
            <path d="M2 6h10v4H2V6z"/>
            <path d="M2 4a2 2 0 0 0-2 2v4a2 2 0 0 0 2 2h10a2 2 0 0 0 2-2V6a2 2 0 0 0-2-2H2zm12 3v2h1a1 1 0 0 0 1-1v0a1 1 0 0 0-1-1h-1z"/>
          </svg>
          ${dev.batteryLevel}%
        </div>
        <div class="meta-item">
          v${dev.appVersion}
        </div>
        <div class="meta-item">
          ${formatLastSeen(dev.lastSeen)}
        </div>
      </div>

      <!-- Barra de Progresso de Vídeo -->
      <div class="device-progress-section">
        <div class="progress-header">
          <span class="current-dest-text">${escapeHtml(dev.currentDestination || "Destino Padrão")}</span>
          <span class="playback-time-text">${formatPlaybackTime(dev.elapsedSeconds, dev.totalSeconds)}</span>
        </div>
        <div class="progress-bar-bg">
          <div class="progress-bar-fill" style="width: ${progressFraction}%;"></div>
        </div>
      </div>

      ${videosOptions ? `
        <select class="device-video-selector" data-code="${dev.code}">
          <option value="">Vídeo Padrão da Experiência</option>
          ${videosOptions}
        </select>
      ` : ""}

      <!-- Calibração de Altura -->
      <div class="device-height-section">
        <div class="height-section-header">
          <span>Altura</span>
          <span class="height-fine-value">${formattedFine}</span>
        </div>
        <div class="height-modes-row">
          <button type="button" class="btn-height-mode ${currentHeight === "crianca" ? "active" : ""}" data-code="${dev.code}" data-mode="crianca">Criança</button>
          <button type="button" class="btn-height-mode ${currentHeight === "adolescente" ? "active" : ""}" data-code="${dev.code}" data-mode="adolescente">Jovem</button>
          <button type="button" class="btn-height-mode ${currentHeight === "adulto" ? "active" : ""}" data-code="${dev.code}" data-mode="adulto">Adulto</button>
        </div>
        <div class="height-fine-stepper-row">
          <button type="button" class="btn-stepper btn-fine-dec" data-code="${dev.code}" data-current-fine="${fineCm}">-5</button>
          <span class="stepper-label">Ajuste Fino</span>
          <button type="button" class="btn-stepper btn-fine-inc" data-code="${dev.code}" data-current-fine="${fineCm}">+5</button>
        </div>
      </div>

      <!-- Botões de Ação Principal -->
      <div class="device-actions-row">
        <button type="button" class="btn-device-action btn-device-play" data-action="play" data-code="${dev.code}" ${!dev.online ? "disabled" : ""}>
          <svg width="14" height="14" fill="currentColor" viewBox="0 0 16 16">
            <path d="m11.596 8.697-6.363 3.692c-.54.313-1.233-.066-1.233-.697V4.308c0-.63.692-1.01 1.233-.696l6.363 3.692a.802.802 0 0 1 0 1.393z"/>
          </svg>
          INICIAR
        </button>

        <button type="button" class="btn-device-action btn-device-stop" data-action="stop" data-code="${dev.code}" ${!dev.online ? "disabled" : ""}>
          <svg width="14" height="14" fill="currentColor" viewBox="0 0 16 16">
            <path d="M5 3.5h6A1.5 1.5 0 0 1 12.5 5v6a1.5 1.5 0 0 1-1.5 1.5H5A1.5 1.5 0 0 1 3.5 11V5A1.5 1.5 0 0 1 5 3.5z"/>
          </svg>
          PARAR
        </button>
      </div>

      <!-- Ações Secundárias (Desvincular / Excluir Fantasma) -->
      <div class="device-secondary-actions">
        <button type="button" class="btn-unlink-text" data-action="unlink" data-code="${dev.code}">
          Desvincular da Arena
        </button>
        ${!dev.online ? `
          <button type="button" class="btn-delete-ghost-text" data-action="delete-ghost" data-code="${dev.code}">
            Excluir Fantasma
          </button>
        ` : ""}
      </div>
    </div>
  `;
}

function attachDeviceCardEventListeners() {
  // Play
  document.querySelectorAll(".btn-device-play").forEach(btn => {
    btn.onclick = () => {
      const code = btn.getAttribute("data-code");
      const selector = document.querySelector(`.device-video-selector[data-code="${code}"]`);
      const videoId = selector ? selector.value : null;
      sendPlayCommand(code, videoId);
    };
  });

  // Stop
  document.querySelectorAll(".btn-device-stop").forEach(btn => {
    btn.onclick = () => {
      const code = btn.getAttribute("data-code");
      sendStopCommand(code);
    };
  });

  // Modo de Altura
  document.querySelectorAll(".btn-height-mode").forEach(btn => {
    btn.onclick = () => {
      const code = btn.getAttribute("data-code");
      const mode = btn.getAttribute("data-mode");
      if (code && mode) updateDeviceHeight(code, mode, 0);
    };
  });

  // Ajuste Fino (+ / - 5 cm)
  document.querySelectorAll(".btn-fine-dec").forEach(btn => {
    btn.onclick = () => {
      const code = btn.getAttribute("data-code");
      const current = Number(btn.getAttribute("data-current-fine")) || 0;
      const dev = state.combinedDevices.find(d => d.code === code);
      const mode = dev ? dev.heightMode : "adulto";
      updateDeviceHeight(code, mode, current - 5);
    };
  });

  document.querySelectorAll(".btn-fine-inc").forEach(btn => {
    btn.onclick = () => {
      const code = btn.getAttribute("data-code");
      const current = Number(btn.getAttribute("data-current-fine")) || 0;
      const dev = state.combinedDevices.find(d => d.code === code);
      const mode = dev ? dev.heightMode : "adulto";
      updateDeviceHeight(code, mode, current + 5);
    };
  });

  // Desvincular
  document.querySelectorAll(".btn-unlink-text").forEach(btn => {
    btn.onclick = () => {
      const code = btn.getAttribute("data-code");
      if (confirm(`Deseja desvincular o óculos ${code} desta arena?`)) {
        unlinkDeviceFromArena(code, state.selectedArenaId);
      }
    };
  });

  // Excluir Fantasma
  document.querySelectorAll(".btn-delete-ghost-text").forEach(btn => {
    btn.onclick = () => {
      const code = btn.getAttribute("data-code");
      openDeleteDeviceModal(code);
    };
  });
}

// Renderiza Lista de Arenas (Aba Arenas)
function renderArenasListView() {
  const grid = document.getElementById("arenas-cards-grid");
  const emptyState = document.getElementById("arenas-empty-state");
  const query = state.arenasSearchQuery.toLowerCase().trim();

  const filtered = state.arenas.filter(a => 
    !query || a.name.toLowerCase().includes(query) || (a.googleMapsUrl && a.googleMapsUrl.toLowerCase().includes(query))
  );

  if (state.arenas.length === 0) {
    grid.innerHTML = "";
    emptyState.style.display = "flex";
    return;
  }
  emptyState.style.display = "none";

  grid.innerHTML = filtered.map(arena => {
    const codes = new Set((arena.deviceCodes || []).map(c => c.toUpperCase()));
    const devices = state.combinedDevices.filter(d => codes.has(d.code) || d.arenaId === arena.id);
    const onlineCount = devices.filter(d => d.online).length;
    const playingCount = devices.filter(d => d.online && (d.status === "tocando" || state.activelyPlayingCodes.has(d.code))).length;

    return `
      <div class="arena-card" data-arena-id="${arena.id}">
        <div class="arena-card-top">
          <div>
            <h3 class="arena-card-title">${escapeHtml(arena.name)}</h3>
            ${arena.googleMapsUrl ? `
              <div class="arena-card-address">
                <svg width="12" height="12" fill="currentColor" viewBox="0 0 16 16">
                  <path d="M8 16s6-5.686 6-10A6 6 0 0 0 2 6c0 4.314 6 10 6 10zm0-7a3 3 0 1 1 0-6 3 3 0 0 1 0 6z"/>
                </svg>
                <a href="${escapeHtml(arena.googleMapsUrl)}" target="_blank" rel="noopener" onclick="event.stopPropagation()">Ver no Google Maps ↗</a>
              </div>
            ` : ""}
          </div>
          <span class="arena-badge-capacity">${devices.length}/${arena.maxDevices} Óculos</span>
        </div>

        <div class="arena-operator-info" onclick="event.stopPropagation()">
          <div class="operator-info-text">
            <span class="operator-info-label">Operador da Arena</span>
            <span class="operator-info-val">${escapeHtml(arena.operatorUsername || "Não configurado")}</span>
          </div>
          <button type="button" class="btn-card-icon" title="Editar Operador" onclick="openEditOperatorModal('${arena.id}')">
            <svg width="14" height="14" fill="currentColor" viewBox="0 0 16 16">
              <path d="M12.146.146a.5.5 0 0 1 .708 0l3 3a.5.5 0 0 1 0 .708l-10 10a.5.5 0 0 1-.168.11l-5 2a.5.5 0 0 1-.65-.65l2-5a.5.5 0 0 1 .11-.168l10-10zM11.207 2.5 13.5 4.793 14.793 3.5 12.5 1.207 11.207 2.5zm1.586 3L10.5 3.207 4 9.707V10h.5a.5.5 0 0 1 .5.5v.5h.5a.5.5 0 0 1 .5.5v.5h.293l6.5-6.5zm-9.761 5.175-.106.106-1.528 3.821 3.821-1.528.106-.106A.5.5 0 0 1 5 12.5V12h-.5a.5.5 0 0 1-.5-.5V11h-.5a.5.5 0 0 1-.5-.5V10h-.5a.5.5 0 0 1-.146-.354z"/>
            </svg>
          </button>
        </div>

        <div class="arena-stats-mini-row">
          <div>
            <div class="arena-mini-stat-val" style="color:var(--brand-navy);">${devices.length}</div>
            <div class="arena-mini-stat-label">Vinculados</div>
          </div>
          <div>
            <div class="arena-mini-stat-val" style="color:var(--status-green);">${onlineCount}</div>
            <div class="arena-mini-stat-label">Online</div>
          </div>
          <div>
            <div class="arena-mini-stat-val" style="color:var(--status-purple);">${playingCount}</div>
            <div class="arena-mini-stat-label">Tocando</div>
          </div>
        </div>

        <div class="arena-card-actions">
          <button type="button" class="btn-enter-arena" onclick="enterArena('${arena.id}')">
            Acessar Cabine de Controle
          </button>
          <button type="button" class="btn-card-icon delete" title="Excluir Arena" onclick="event.stopPropagation(); openDeleteArenaModal('${arena.id}')">
            <svg width="14" height="14" fill="currentColor" viewBox="0 0 16 16">
              <path d="M5.5 5.5A.5.5 0 0 1 6 6v6a.5.5 0 0 1-1 0V6a.5.5 0 0 1 .5-.5zm2.5 0a.5.5 0 0 1 .5.5v6a.5.5 0 0 1-1 0V6a.5.5 0 0 1 .5-.5zm3 .5a.5.5 0 0 0-1 0v6a.5.5 0 0 0 1 0V6z"/>
              <path fill-rule="evenodd" d="M14.5 3a1 1 0 0 1-1 1H13v9a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2V4h-.5a1 1 0 0 1-1-1V2a1 1 0 0 1 1-1H6a1 1 0 0 1 1-1h2a1 1 0 0 1 1 1h3.5a1 1 0 0 1 1 1v1zM4.118 4 4 4.059V13a1 1 0 0 0 1 1h6a1 1 0 0 0 1-1V4.059L11.882 4H4.118zM2.5 3V2h11v1h-11z"/>
            </svg>
          </button>
        </div>
      </div>
    `;
  }).join("");
}

// Renderiza Aba de Dashboard Geral
function renderDashboardView() {
  const totalArenas = state.arenas.length;
  const totalDevices = state.combinedDevices.length;
  const online = state.combinedDevices.filter(d => d.online).length;
  const playing = state.combinedDevices.filter(d => d.online && (d.status === "tocando" || state.activelyPlayingCodes.has(d.code))).length;
  const ready = state.combinedDevices.filter(d => d.online && d.status === "menu" && !state.activelyPlayingCodes.has(d.code)).length;
  const offline = totalDevices - online;
  const unlinked = state.combinedDevices.filter(d => !d.arenaId).length;

  document.getElementById("kpi-total-arenas").textContent = totalArenas;
  document.getElementById("kpi-total-online").textContent = online;
  document.getElementById("kpi-total-playing").textContent = playing;
  document.getElementById("kpi-total-ready").textContent = ready;
  document.getElementById("kpi-total-offline").textContent = offline;
  document.getElementById("kpi-total-unlinked").textContent = unlinked;

  const grid = document.getElementById("dashboard-arenas-grid");
  grid.innerHTML = state.arenas.map(arena => {
    const codes = new Set((arena.deviceCodes || []).map(c => c.toUpperCase()));
    const devs = state.combinedDevices.filter(d => codes.has(d.code) || d.arenaId === arena.id);
    const onl = devs.filter(d => d.online).length;

    return `
      <div class="arena-card" onclick="enterArena('${arena.id}')">
        <div class="arena-card-top">
          <h3 class="arena-card-title">${escapeHtml(arena.name)}</h3>
          <span class="arena-badge-capacity">${devs.length}/${arena.maxDevices} Óculos</span>
        </div>
        <div style="font-size:0.8125rem; color:var(--text-muted);">
          ${onl} conectados agora • Operador: <strong>${escapeHtml(arena.operatorUsername || "—")}</strong>
        </div>
        <button type="button" class="btn-enter-arena" style="margin-top:0.75rem;">
          Gerenciar Arena ↗
        </button>
      </div>
    `;
  }).join("");
}

// Renderiza Gestão Global de Óculos VR
function renderGlobalDevicesView() {
  const grid = document.getElementById("global-devices-grid");
  const query = state.globalSearchQuery.toLowerCase().trim();
  const filter = state.globalStatusFilter;

  const filtered = state.combinedDevices.filter(d => {
    const matchesQuery = !query || 
      d.displayName.toLowerCase().includes(query) || 
      d.code.toLowerCase().includes(query) ||
      (d.arenaName || "").toLowerCase().includes(query);

    let matchesFilter = true;
    if (filter === "conectados") matchesFilter = d.online;
    else if (filter === "desconectado") matchesFilter = !d.online;

    return matchesQuery && matchesFilter;
  });

  const devBadge = document.getElementById("nav-devices-badge");
  if (devBadge) devBadge.textContent = state.combinedDevices.length;

  grid.innerHTML = filtered.map(dev => renderDeviceCardHtml(dev)).join("");
  attachDeviceCardEventListeners();
}

// Renderiza Destinos VR
function renderDestinationsView() {
  const grid = document.getElementById("destinos-grid");
  const sampleDestinations = [
    { title: "Voo de Balão sobre Canela", tag: "360° 8K", desc: "Sobrevoo panorâmico ao nascer do sol sobre a Catedral de Pedra e os vales da Serra Gaúcha." },
    { title: "Parque do Caracol & Cascata", tag: "360° VR", desc: "Aproximação imersiva com sensação de altitude sobre as matas de araucárias." },
    { title: "Lago Negro & Bosques", tag: "360° VR", desc: "Voo calmo em altitude moderada com vistas deslumbrantes dos pedalinhos e bosques." },
    { title: "Criando Amigos (Modo Interativo)", tag: "Interativo", desc: "Voo com escolha dinâmica de rotas pelos visitantes nos controles do Quest." }
  ];

  grid.innerHTML = sampleDestinations.map(d => `
    <div class="arena-card" style="cursor:default;">
      <div class="arena-card-top">
        <h3 class="arena-card-title">${d.title}</h3>
        <span class="arena-badge-capacity">${d.tag}</span>
      </div>
      <p style="font-size:0.8125rem; color:var(--text-muted); line-height:1.4;">${d.desc}</p>
      <div style="margin-top:auto; padding-top:0.75rem; border-top:1px solid #F1F5F9; font-size:0.75rem; font-weight:700; color:var(--brand-navy);">
        Sincronizado nativamente no aplicativo Quest
      </div>
    </div>
  `).join("");
}

function updateArenaSelectDropdowns() {
  const select = document.getElementById("device-target-arena");
  if (!select) return;

  const currentVal = select.value;
  select.innerHTML = `<option value="">Selecione uma Arena...</option>` +
    state.arenas.map(a => `<option value="${a.id}">${escapeHtml(a.name)}</option>`).join("");
  if (currentVal) select.value = currentVal;
}

// ============================================================================
// 7. CONTROLES DE NAVEGAÇÃO & ENTRADA NA ARENA
// ============================================================================

window.enterArena = function(arenaId) {
  state.selectedArenaId = arenaId;
  state.isInsideArena = true;
  renderCurrentView();
};

function exitArena() {
  state.isInsideArena = false;
  state.selectedArenaId = "";
  renderCurrentView();
}

// ============================================================================
// 8. AUTENTICAÇÃO (ADMIN FIREBASE AUTH vs OPERADOR DA ARENA)
// ============================================================================

async function handleLoginSubmit(e) {
  e.preventDefault();
  const username = document.getElementById("login-username").value.trim();
  const password = document.getElementById("login-password").value.trim();
  const remember = document.getElementById("login-remember").checked;

  const errorBanner = document.getElementById("login-error-banner");
  const errorText = document.getElementById("login-error-text");
  const spinner = document.getElementById("login-spinner");
  const btnText = document.getElementById("login-btn-text");
  const submitBtn = document.getElementById("btn-submit-login");

  errorBanner.classList.remove("visible");
  submitBtn.disabled = true;
  spinner.style.display = "inline-block";
  btnText.style.display = "none";

  try {
    if (state.selectedLoginTab === "admin") {
      // 1. Login Administrativo via Firebase Auth (e-mail e senha)
      const userCred = await signInWithEmailAndPassword(auth, username, password);
      state.currentUser = userCred.user;
      state.operatorSession = null;
      if (remember) {
        localStorage.setItem("balloon_saved_user", username);
        localStorage.setItem("balloon_last_tab", "admin");
      }
      switchToDashboardScreen();
    } else {
      // 2. Login do Operador da Arena
      // Primeiro tenta Firebase Auth se a conta existir
      let authUser = null;
      try {
        const cred = await signInWithEmailAndPassword(auth, username, password);
        authUser = cred.user;
      } catch (_) {}

      // Busca na coleção 'arenas' para encontrar credenciais do operador
      let matched = null;
      for (const arena of state.arenas) {
        const isUserMatch = arena.operatorUsername && (
          arena.operatorUsername.toLowerCase() === username.toLowerCase() ||
          arena.operatorUsername.split("@")[0].toLowerCase() === username.split("@")[0].toLowerCase()
        );
        const isPassMatch = arena.operatorPassword === password;

        if (isUserMatch && isPassMatch) {
          matched = {
            arenaId: arena.id,
            arenaName: arena.name,
            username: arena.operatorUsername
          };
          break;
        }
      }

      if (matched) {
        state.operatorSession = matched;
        state.currentUser = authUser;
        state.selectedArenaId = matched.arenaId;
        state.isInsideArena = true;

        if (remember) {
          localStorage.setItem("balloon_saved_user", username);
          localStorage.setItem("balloon_saved_pass", password);
          localStorage.setItem("balloon_saved_arena_id", matched.arenaId);
          localStorage.setItem("balloon_saved_arena_name", matched.arenaName);
          localStorage.setItem("balloon_last_tab", "arena");
        }
        switchToDashboardScreen();
      } else if (authUser) {
        // Usuário existe no Auth mas não bateu com arena específica → entra como admin
        state.currentUser = authUser;
        state.operatorSession = null;
        switchToDashboardScreen();
      } else {
        throw new Error("Credenciais do operador não conferem com nenhuma arena cadastrada.");
      }
    }
  } catch (err) {
    let friendly = err.message;
    if (err.code === "auth/invalid-credential" || err.code === "auth/wrong-password" || err.code === "auth/user-not-found") {
      friendly = "E-mail ou senha incorretos.";
    } else if (err.code === "auth/network-request-failed") {
      friendly = "Sem conexão com a internet. Verifique sua rede.";
    }
    errorText.textContent = friendly;
    errorBanner.classList.add("visible");
  } finally {
    submitBtn.disabled = false;
    spinner.style.display = "none";
    btnText.style.display = "inline";
  }
}

async function handleLogout() {
  try {
    await signOut(auth);
  } catch (_) {}

  state.currentUser = null;
  state.operatorSession = null;
  localStorage.removeItem("balloon_saved_arena_id");

  document.getElementById("dashboard-screen").classList.remove("active");
  document.getElementById("login-screen").classList.add("active");
}

function switchToDashboardScreen() {
  document.getElementById("login-screen").classList.remove("active");
  document.getElementById("dashboard-screen").classList.add("active");
  renderCurrentView();
}

function restoreSavedSession() {
  const lastTab = localStorage.getItem("balloon_last_tab") || "arena";
  const savedUser = localStorage.getItem("balloon_saved_user") || "";
  const savedPass = localStorage.getItem("balloon_saved_pass") || "";
  const savedArenaId = localStorage.getItem("balloon_saved_arena_id") || "";
  const savedArenaName = localStorage.getItem("balloon_saved_arena_name") || "Arena";

  document.getElementById("login-username").value = savedUser;
  if (savedPass) document.getElementById("login-password").value = savedPass;

  if (lastTab === "arena" && savedUser && savedPass && savedArenaId) {
    state.operatorSession = {
      arenaId: savedArenaId,
      arenaName: savedArenaName,
      username: savedUser
    };
    state.selectedArenaId = savedArenaId;
    state.isInsideArena = true;
    switchToDashboardScreen();
  }
}

// ============================================================================
// 9. CONTROLE DE MODAIS FLUTUANTES
// ============================================================================

function closeAllModals() {
  document.querySelectorAll(".modal-overlay").forEach(m => m.classList.remove("active"));
}

window.openEditOperatorModal = function(arenaId) {
  const arena = state.arenas.find(a => a.id === arenaId);
  if (!arena) return;

  document.getElementById("edit-operator-arena-id").value = arena.id;
  document.getElementById("edit-operator-username").value = arena.operatorUsername || "";
  document.getElementById("edit-operator-password").value = "";
  document.getElementById("modal-edit-operator").classList.add("active");
};

window.openDeleteArenaModal = function(arenaId) {
  const arena = state.arenas.find(a => a.id === arenaId);
  if (!arena) return;

  const confirmText = document.getElementById("delete-arena-confirm-text");
  confirmText.textContent = `Tem certeza de que deseja excluir a arena "${arena.name}"?`;

  const btnConfirm = document.getElementById("btn-confirm-delete-arena");
  btnConfirm.onclick = () => deleteArena(arena.id);

  document.getElementById("modal-delete-arena").classList.add("active");
};

window.openDeleteDeviceModal = function(code) {
  const dev = state.combinedDevices.find(d => d.code === code);
  const confirmText = document.getElementById("delete-device-confirm-text");
  confirmText.textContent = `Tem certeza que deseja excluir o óculos "${dev?.displayName || code}" (${code})?`;

  const btnConfirm = document.getElementById("btn-confirm-delete-device");
  btnConfirm.onclick = () => deleteDevice(code, dev?.arenaId);

  document.getElementById("modal-delete-device").classList.add("active");
};

// ============================================================================
// 10. INICIALIZAÇÃO & EVENT LISTENERS DO DOM
// ============================================================================

document.addEventListener("DOMContentLoaded", () => {
  // 1. Relógio / Data Digital no Header
  function updateClock() {
    const now = new Date();
    const day = String(now.getDate()).padStart(2, "0");
    const month = String(now.getMonth() + 1).padStart(2, "0");
    const hours = String(now.getHours()).padStart(2, "0");
    const minutes = String(now.getMinutes()).padStart(2, "0");
    const clockEl = document.getElementById("current-clock-text");
    if (clockEl) {
      clockEl.textContent = `Data de hoje • ${day}/${month} • ${hours}:${minutes}`;
    }
  }
  updateClock();
  state.clockTimer = setInterval(updateClock, 1000);

  // 2. Ticker de Batimento Cardíaco (reavalia online/offline a cada 10s)
  state.heartbeatTimer = setInterval(() => {
    combineDevices();
  }, 10000);

  // 3. Alternância de Abas no Login (Arena vs BalloonVR)
  const tabArena = document.getElementById("tab-login-arena");
  const tabAdmin = document.getElementById("tab-login-admin");
  const subtitle = document.getElementById("login-subtitle");
  const userLabel = document.getElementById("login-user-label");
  const userInput = document.getElementById("login-username");

  tabArena.addEventListener("click", () => {
    state.selectedLoginTab = "arena";
    tabArena.classList.add("active");
    tabAdmin.classList.remove("active");
    subtitle.textContent = "Acesso do Operador da Arena";
    userLabel.textContent = "Usuário ou E-mail da Arena";
    userInput.placeholder = "ex: operador_gramado";
  });

  tabAdmin.addEventListener("click", () => {
    state.selectedLoginTab = "admin";
    tabAdmin.classList.add("active");
    tabArena.classList.remove("active");
    subtitle.textContent = "Acesso Administrativo Global (Firebase Auth)";
    userLabel.textContent = "E-mail de Administrador";
    userInput.placeholder = "admin@balloonvr.com";
  });

  // 4. Mostrar / Ocultar Senha no Login
  const btnTogglePass = document.getElementById("btn-toggle-password");
  const passInput = document.getElementById("login-password");
  btnTogglePass.addEventListener("click", () => {
    const isPass = passInput.type === "password";
    passInput.type = isPass ? "text" : "password";
  });

  // 5. Envio do Formulário de Login
  document.getElementById("login-form").addEventListener("submit", handleLoginSubmit);

  // 6. Botão de Logout
  document.getElementById("btn-logout").addEventListener("click", handleLogout);

  // 7. Navegação Lateral (Sidebar)
  document.querySelectorAll(".nav-item").forEach(item => {
    item.addEventListener("click", () => {
      const sec = item.getAttribute("data-section");
      state.activeNavSection = sec;
      state.isInsideArena = false; // sair da visão detalhada se clicar em item de menu
      renderCurrentView();

      // Fecha drawer no mobile
      document.getElementById("app-sidebar").classList.remove("open");
      document.getElementById("sidebar-backdrop").classList.remove("active");
    });
  });

  // 8. Mobile Menu (Hamburger e Backdrop)
  const btnHamburger = document.getElementById("btn-hamburger");
  const sidebar = document.getElementById("app-sidebar");
  const backdrop = document.getElementById("sidebar-backdrop");

  btnHamburger.addEventListener("click", () => {
    sidebar.classList.toggle("open");
    backdrop.classList.toggle("active");
  });

  backdrop.addEventListener("click", () => {
    sidebar.classList.remove("open");
    backdrop.classList.remove("active");
  });

  // 9. Botão de Voltar para Arenas (Header)
  document.getElementById("btn-back-to-arenas").addEventListener("click", exitArena);

  // 10. Alternador do Balão no Header
  document.getElementById("btn-toggle-balloon-widget").addEventListener("click", toggleBalloonIndex);

  // 11. Filtro e Busca de Óculos na Arena
  const searchInput = document.getElementById("device-search-input");
  const statusFilter = document.getElementById("device-status-filter");

  if (searchInput) {
    searchInput.addEventListener("input", (e) => {
      state.searchQuery = e.target.value;
      const arena = state.arenas.find(a => a.id === state.selectedArenaId);
      if (arena) renderArenaControlView(arena);
    });
  }

  if (statusFilter) {
    statusFilter.addEventListener("change", (e) => {
      state.statusFilter = e.target.value;
      const arena = state.arenas.find(a => a.id === state.selectedArenaId);
      if (arena) renderArenaControlView(arena);
    });
  }

  // 12. Busca de Arenas
  const arenasSearch = document.getElementById("arenas-search-input");
  if (arenasSearch) {
    arenasSearch.addEventListener("input", (e) => {
      state.arenasSearchQuery = e.target.value;
      renderArenasListView();
    });
  }

  // 13. Busca Global de Óculos
  const globalSearch = document.getElementById("global-devices-search");
  const globalFilter = document.getElementById("global-devices-filter-status");

  if (globalSearch) {
    globalSearch.addEventListener("input", (e) => {
      state.globalSearchQuery = e.target.value;
      renderGlobalDevicesView();
    });
  }

  if (globalFilter) {
    globalFilter.addEventListener("change", (e) => {
      state.globalStatusFilter = e.target.value;
      renderGlobalDevicesView();
    });
  }

  // 14. Ações Coletivas: Iniciar Todos & Parar Todos
  document.getElementById("btn-play-all-collective").addEventListener("click", () => {
    const arena = state.arenas.find(a => a.id === state.selectedArenaId);
    if (!arena) return;
    const targetCodes = arena.deviceCodes || [];
    sendPlayCollective(targetCodes, arena.fixedVideoId || null);
  });

  document.getElementById("btn-stop-all-collective").addEventListener("click", () => {
    const arena = state.arenas.find(a => a.id === state.selectedArenaId);
    if (!arena) return;
    sendStopCollective(arena.deviceCodes || []);
  });

  // 15. Modal: Calibração de Altura Coletiva
  document.getElementById("btn-batch-height").addEventListener("click", () => {
    document.getElementById("modal-batch-height").classList.add("active");
  });

  document.querySelectorAll("[data-batch-mode]").forEach(btn => {
    btn.addEventListener("click", () => {
      document.querySelectorAll("[data-batch-mode]").forEach(b => b.classList.remove("active"));
      btn.classList.add("active");
      state.batchSelectedHeightMode = btn.getAttribute("data-batch-mode");
    });
  });

  document.getElementById("btn-submit-batch-height").addEventListener("click", () => {
    const arena = state.arenas.find(a => a.id === state.selectedArenaId);
    if (!arena) return;
    updateArenaDevicesHeight(arena.deviceCodes || [], state.batchSelectedHeightMode, 0);
    closeAllModals();
  });

  // 16. Modal: Criar Arena
  const btnOpenCreateArena = document.getElementById("btn-open-create-arena");
  const btnQuickNewArena = document.getElementById("btn-quick-new-arena");
  const btnEmptyCreateArena = document.getElementById("btn-empty-create-arena");

  [btnOpenCreateArena, btnQuickNewArena, btnEmptyCreateArena].forEach(btn => {
    if (btn) btn.addEventListener("click", () => {
      document.getElementById("modal-create-arena").classList.add("active");
    });
  });

  // Stepper de capacidade da arena
  const capInput = document.getElementById("arena-capacity-input");
  document.getElementById("btn-arena-inc-capacity").addEventListener("click", () => {
    capInput.value = Math.min(20, (parseInt(capInput.value) || 4) + 1);
  });
  document.getElementById("btn-arena-dec-capacity").addEventListener("click", () => {
    capInput.value = Math.max(1, (parseInt(capInput.value) || 4) - 1);
  });

  document.getElementById("form-create-arena").addEventListener("submit", (e) => {
    e.preventDefault();
    const name = document.getElementById("arena-name-input").value;
    const maps = document.getElementById("arena-maps-input").value;
    const cap = capInput.value;
    const user = document.getElementById("arena-operator-user").value;
    const pass = document.getElementById("arena-operator-pass").value;
    createArena(name, maps, cap, user, pass);
  });

  // 17. Modal: Vincular Óculos
  const btnOpenLink = document.getElementById("btn-open-link-device");
  const btnQuickLink = document.getElementById("btn-quick-link-device");
  const btnEmptyLink = document.getElementById("btn-empty-link-device");
  const btnGlobalLink = document.getElementById("btn-global-link-device");

  [btnOpenLink, btnQuickLink, btnEmptyLink, btnGlobalLink].forEach(btn => {
    if (btn) btn.addEventListener("click", () => {
      updateArenaSelectDropdowns();
      if (state.selectedArenaId) {
        document.getElementById("device-target-arena").value = state.selectedArenaId;
      }
      document.getElementById("modal-link-device").classList.add("active");
    });
  });

  document.getElementById("form-link-device").addEventListener("submit", (e) => {
    e.preventDefault();
    const code = document.getElementById("device-code-input").value;
    const name = document.getElementById("device-name-input").value;
    const targetArenaId = document.getElementById("device-target-arena").value;
    if (!targetArenaId) {
      showToast("Selecione a arena de destino", "error");
      return;
    }
    linkDeviceToArena(code, targetArenaId, name);
  });

  // 18. Modal: Editar Operador
  document.getElementById("form-edit-operator").addEventListener("submit", async (e) => {
    e.preventDefault();
    const arenaId = document.getElementById("edit-operator-arena-id").value;
    const newUser = document.getElementById("edit-operator-username").value.trim();
    const newPass = document.getElementById("edit-operator-password").value.trim();

    try {
      const updates = { operatorUsername: newUser };
      if (newPass) updates.operatorPassword = newPass;

      await updateDoc(doc(db, "arenas", arenaId), updates);
      try {
        await update(ref(rtdb, `arenas/${arenaId}`), updates);
      } catch (_) {}

      showToast("Credenciais do operador atualizadas com sucesso!", "success");
      closeAllModals();
    } catch (err) {
      showToast(`Erro ao atualizar operador: ${err.message}`, "error");
    }
  });

  // 19. Fechamento de Modais
  document.querySelectorAll("[data-close-modal]").forEach(btn => {
    btn.addEventListener("click", closeAllModals);
  });

  document.querySelectorAll(".modal-overlay").forEach(overlay => {
    overlay.addEventListener("click", (e) => {
      if (e.target === overlay) closeAllModals();
    });
  });

  // 20. Inicializa Sessão Persistida e Listeners
  restoreSavedSession();
  listenToRealtimeData();

  // 21. Modo Demonstração
  const btnDemo = document.getElementById("btn-demo-mode");
  if (btnDemo) {
    btnDemo.addEventListener("click", () => {
      enableDemoMode();
    });
  }

  const urlParams = new URLSearchParams(window.location.search);
  if (urlParams.get("demo") === "true") {
    enableDemoMode();
  }

  // Observa mudanças de estado no Firebase Auth
  onAuthStateChanged(auth, (user) => {
    if (user && !state.operatorSession) {
      state.currentUser = user;
      switchToDashboardScreen();
    }
  });
});

function enableDemoMode() {
  state.currentUser = { email: "admin@balloonvr.com" };
  state.operatorSession = null;
  state.arenas = [
    {
      id: "arena_gramado",
      name: "Arena 01 • Gramado Centro",
      googleMapsUrl: "https://maps.google.com/?q=Gramado+RS",
      maxDevices: 4,
      deviceCodes: ["VR01", "VR02", "VR03", "VR04"],
      operatorUsername: "operador_gramado",
      operatorPassword: "123",
      fixedBalloonIndex: 0
    },
    {
      id: "arena_canela",
      name: "Arena 02 • Canela Parque",
      googleMapsUrl: "https://maps.google.com/?q=Canela+RS",
      maxDevices: 4,
      deviceCodes: ["VR05", "VR06"],
      operatorUsername: "operador_canela",
      operatorPassword: "123",
      fixedBalloonIndex: 1
    }
  ];

  const now = Date.now();
  const demoDevs = [
    {
      code: "VR01",
      displayName: "Óculos 01 (Laranja)",
      deviceModel: "Meta Quest 3",
      appVersion: "1.0",
      lastSeen: now - 5000,
      arenaId: "arena_gramado",
      arenaName: "Arena 01 • Gramado Centro",
      heightMode: "adulto",
      heightFineCm: 0,
      status: "tocando",
      destinationOptions: ["Voo sobre Canela", "Parque do Caracol"],
      currentDestination: "Voo de Balão sobre Canela",
      elapsedSeconds: 145,
      totalSeconds: 360,
      batteryLevel: 92,
      availableVideos: ["Voo sobre Canela", "Parque do Caracol"]
    },
    {
      code: "VR02",
      displayName: "Óculos 02 (Azul)",
      deviceModel: "Meta Quest 3",
      appVersion: "1.0",
      lastSeen: now - 12000,
      arenaId: "arena_gramado",
      arenaName: "Arena 01 • Gramado Centro",
      heightMode: "adolescente",
      heightFineCm: 5,
      status: "menu",
      destinationOptions: ["Voo sobre Canela", "Parque do Caracol"],
      currentDestination: "Menu Principal",
      elapsedSeconds: 0,
      totalSeconds: 360,
      batteryLevel: 88,
      availableVideos: ["Voo sobre Canela", "Parque do Caracol"]
    },
    {
      code: "VR03",
      displayName: "Óculos 03 (Verde)",
      deviceModel: "Meta Quest 3",
      appVersion: "1.0",
      lastSeen: now - 20000,
      arenaId: "arena_gramado",
      arenaName: "Arena 01 • Gramado Centro",
      heightMode: "crianca",
      heightFineCm: -5,
      status: "escolhendo",
      destinationOptions: ["Voo sobre Canela", "Parque do Caracol"],
      currentDestination: "Escolhendo Destino...",
      elapsedSeconds: 210,
      totalSeconds: 360,
      batteryLevel: 75,
      availableVideos: ["Voo sobre Canela", "Parque do Caracol"]
    },
    {
      code: "VR04",
      displayName: "Óculos 04 (Vermelho)",
      deviceModel: "Meta Quest 3",
      appVersion: "1.0",
      lastSeen: now - 35000,
      arenaId: "arena_gramado",
      arenaName: "Arena 01 • Gramado Centro",
      heightMode: "adulto",
      heightFineCm: 10,
      status: "parado",
      destinationOptions: ["Voo sobre Canela"],
      currentDestination: "Pausado",
      elapsedSeconds: 40,
      totalSeconds: 360,
      batteryLevel: 45,
      availableVideos: ["Voo sobre Canela"]
    },
    {
      code: "VR99",
      displayName: "Óculos Fantasma (Offline)",
      deviceModel: "Meta Quest 2",
      appVersion: "1.0",
      lastSeen: now - 10000000,
      arenaId: "",
      arenaName: "",
      heightMode: "adulto",
      heightFineCm: 0,
      status: "menu",
      destinationOptions: [],
      currentDestination: "",
      elapsedSeconds: 0,
      totalSeconds: 360,
      batteryLevel: 15,
      availableVideos: []
    }
  ];

  state.firestoreDevicesMap.clear();
  demoDevs.forEach(d => state.firestoreDevicesMap.set(d.code, d));
  combineDevices();

  state.selectedArenaId = "arena_gramado";
  state.isInsideArena = true;
  state.activeNavSection = "arenas";
  switchToDashboardScreen();
  showToast("Modo Demonstração carregado com dados de exemplo!", "info");
}

