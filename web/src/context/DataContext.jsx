import React, { createContext, useContext, useState, useEffect, useCallback } from 'react';
import { 
  db, 
  rtdb, 
  collection, 
  doc, 
  onSnapshot, 
  updateDoc, 
  setDoc, 
  deleteDoc, 
  runTransaction, 
  writeBatch, 
  arrayUnion, 
  arrayRemove, 
  serverTimestamp,
  ref, 
  onValue, 
  set, 
  update, 
  remove 
} from '../firebase/config';
import { useAuth } from './AuthContext';

const DataContext = createContext(null);

// Dados Mock para o Modo Demonstração
const DEMO_ARENAS = [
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

export function DataProvider({ children }) {
  const { isLoggedIn, isDemoMode, operatorSession } = useAuth();

  const [arenas, setArenas] = useState(DEMO_ARENAS);
  const [firestoreDevicesMap, setFirestoreDevicesMap] = useState(new Map());
  const [rtdbDevicesMap, setRtdbDevicesMap] = useState(new Map());
  const [combinedDevices, setCombinedDevices] = useState([]);
  const [balloonIndex, setBalloonIndex] = useState(0);
  const [activelyPlayingCodes, setActivelyPlayingCodes] = useState(new Set());
  const [permissionError, setPermissionError] = useState(false);
  const [toasts, setToasts] = useState([]);

  // Toast Helper
  const addToast = useCallback((message, type = 'info') => {
    const id = Date.now() + Math.random().toString(36).substring(2, 6);
    setToasts(prev => [...prev, { id, message, type }]);
    setTimeout(() => {
      setToasts(prev => prev.filter(t => t.id !== id));
    }, 4500);
  }, []);

  const removeToast = useCallback((id) => {
    setToasts(prev => prev.filter(t => t.id !== id));
  }, []);

  // Utilitários de status e tempo
  const isOnline = (lastSeen) => {
    if (!lastSeen || lastSeen <= 0) return false;
    return (Date.now() - lastSeen) < 90000;
  };

  const normalizeStatus = (raw) => {
    const s = (raw || "menu").toString().trim().toLowerCase();
    if (s === "tocando" || s === "playing") return "tocando";
    if (s === "pergunta_em_breve" || s === "prompting_soon") return "pergunta_em_breve";
    if (s === "escolhendo" || s === "choosing") return "escolhendo";
    if (s === "parado" || s === "paused" || s === "stopped") return "parado";
    return "menu";
  };

  const calculateNextRequestId = (currentId) => {
    if (!currentId || currentId < 1) return 1;
    return Number(currentId) + 1;
  };

  // Combina dados do Firestore e Realtime Database (contrato idêntico ao Android)
  const combineDevicesList = useCallback((fMap, rMap, playingCodes) => {
    const allCodes = new Set([...fMap.keys(), ...rMap.keys()]);
    const list = [];

    for (const code of allCodes) {
      const f = fMap.get(code);
      const r = rMap.get(code);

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
        dev.isPlaying = dev.online && (dev.status === 'tocando' || playingCodes.has(dev.code));
        list.push(dev);
      }
    }

    setCombinedDevices(list);
  }, []);

  // Monitora alterações nos Maps e atualiza lista combinada
  useEffect(() => {
    if (!isDemoMode) {
      combineDevicesList(firestoreDevicesMap, rtdbDevicesMap, activelyPlayingCodes);
    }
  }, [firestoreDevicesMap, rtdbDevicesMap, activelyPlayingCodes, combineDevicesList, isDemoMode]);

  // Ticker de Batimento Cardíaco (reavalia online/offline a cada 10s)
  useEffect(() => {
    const interval = setInterval(() => {
      if (!isDemoMode) {
        combineDevicesList(firestoreDevicesMap, rtdbDevicesMap, activelyPlayingCodes);
      }
    }, 10000);
    return () => clearInterval(interval);
  }, [firestoreDevicesMap, rtdbDevicesMap, activelyPlayingCodes, combineDevicesList, isDemoMode]);

  // Efeito do Modo Demonstração
  useEffect(() => {
    if (isDemoMode) {
      setArenas(DEMO_ARENAS);
      const now = Date.now();
      const mockDevs = [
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
          availableVideos: ["Voo sobre Canela", "Parque do Caracol"],
          online: true,
          isPlaying: true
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
          availableVideos: ["Voo sobre Canela", "Parque do Caracol"],
          online: true,
          isPlaying: false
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
          availableVideos: ["Voo sobre Canela", "Parque do Caracol"],
          online: true,
          isPlaying: false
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
          availableVideos: ["Voo sobre Canela"],
          online: true,
          isPlaying: false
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
          availableVideos: [],
          online: false,
          isPlaying: false
        }
      ];
      setCombinedDevices(mockDevs);
    }
  }, [isDemoMode]);

  // LISTENERS EM TEMPO REAL (FIRESTORE & RTDB)
  useEffect(() => {
    if (isDemoMode) return;

    // 1. Arenas (Firestore)
    let unsubArenas = () => {};
    try {
      unsubArenas = onSnapshot(collection(db, "arenas"), (snapshot) => {
        setPermissionError(false);
        const list = snapshot.docs.map(docSnap => {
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
        setArenas(list);
      }, (err) => {
        console.warn("Permissão de leitura em 'arenas':", err.message);
        if (err.code === "permission-denied" || err.message.includes("permission")) {
          setPermissionError(true);
        }
      });
    } catch (e) {
      console.warn("Erro ao iniciar listener de arenas:", e);
    }

    // 2. Devices (Firestore)
    let unsubDevices = () => {};
    try {
      unsubDevices = onSnapshot(collection(db, "devices"), (snapshot) => {
        setPermissionError(false);
        const map = new Map();
        snapshot.docs.forEach(docSnap => {
          const data = docSnap.data();
          const code = (data.code || docSnap.id).toString().trim().toUpperCase();
          let lastSeenMillis = 0;
          if (data.lastSeen && typeof data.lastSeen.toDate === "function") {
            lastSeenMillis = data.lastSeen.toDate().getTime();
          } else if (typeof data.lastSeen === "number") {
            lastSeenMillis = data.lastSeen;
          }

          map.set(code, {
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
        setFirestoreDevicesMap(map);
      }, (err) => {
        console.warn("Permissão de leitura em 'devices' (Firestore):", err.message);
        if (err.code === "permission-denied" || err.message.includes("permission")) {
          setPermissionError(true);
        }
      });
    } catch (e) {
      console.warn("Erro ao iniciar listener de devices:", e);
    }

    // 3. Devices (Realtime Database RTDB)
    let unsubRtdb = () => {};
    try {
      const rtdbDevicesRef = ref(rtdb, "devices");
      unsubRtdb = onValue(rtdbDevicesRef, (snapshot) => {
        const val = snapshot.val();
        const map = new Map();
        if (val) {
          Object.entries(val).forEach(([key, data]) => {
            if (!data) return;
            const code = (data.code || key).toString().trim().toUpperCase();
            map.set(code, {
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
        setRtdbDevicesMap(map);
      }, (err) => {
        console.warn("RTDB Devices listener error:", err.message);
      });
    } catch (e) {
      console.warn("RTDB listeners não iniciados:", e);
    }

    // 4. Balão Index (Firestore control/balloon)
    let unsubBalloon = () => {};
    try {
      unsubBalloon = onSnapshot(doc(db, "control", "balloon"), (docSnap) => {
        if (docSnap.exists()) {
          setBalloonIndex(Number(docSnap.data().index) || 0);
        } else {
          setBalloonIndex(0);
        }
      }, () => {});
    } catch (_) {}

    return () => {
      unsubArenas();
      unsubDevices();
      if (typeof unsubRtdb === 'function') unsubRtdb();
      unsubBalloon();
    };
  }, [isDemoMode]);

  // COMANDOS REMOTOS (Contrato idêntico ao Android Kotlin)
  const sendPlayCommand = async (deviceId, videoId = null) => {
    const target = (deviceId || "balloonQuest").trim().toUpperCase();
    if (isDemoMode) {
      setActivelyPlayingCodes(prev => new Set(prev).add(target));
      addToast(`[Demo] Play disparado no óculos ${target}`, 'success');
      return 1;
    }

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

      setActivelyPlayingCodes(prev => new Set(prev).add(target));
      addToast(`Comando PLAY enviado para ${target} (#${nextRequestId})`, "success");
      return nextRequestId;
    } catch (error) {
      addToast(`Falha ao enviar Play para ${target}: ${error.message}`, "error");
      throw error;
    }
  };

  const sendStopCommand = async (deviceId) => {
    const target = (deviceId || "balloonQuest").trim().toUpperCase();
    if (isDemoMode) {
      setActivelyPlayingCodes(prev => {
        const next = new Set(prev);
        next.delete(target);
        return next;
      });
      addToast(`[Demo] Stop enviado para o óculos ${target}`, 'info');
      return 1;
    }

    const docRef = doc(db, "remoteCommands", target);
    try {
      const nextRequestId = await runTransaction(db, async (transaction) => {
        const sfDoc = await transaction.get(docRef);
        const currentId = sfDoc.exists() ? sfDoc.data().requestId : null;
        const nextId = calculateNextRequestId(currentId);

        const payload = {
          command: "stop",
          requestId: nextId
        };

        transaction.set(docRef, payload);
        return nextId;
      });

      setActivelyPlayingCodes(prev => {
        const next = new Set(prev);
        next.delete(target);
        return next;
      });
      addToast(`Comando STOP enviado para ${target} (#${nextRequestId})`, "success");
      return nextRequestId;
    } catch (error) {
      addToast(`Falha ao enviar Stop para ${target}: ${error.message}`, "error");
      throw error;
    }
  };

  const sendPlayCollective = async (deviceCodes, videoId = null) => {
    if (!deviceCodes || deviceCodes.length === 0) {
      addToast("Nenhum óculos selecionado para iniciar", "error");
      return;
    }

    addToast(`Iniciando ${deviceCodes.length} óculos simultaneamente...`, "info");
    let count = 0;
    for (const code of deviceCodes) {
      try {
        await sendPlayCommand(code, videoId);
        count++;
      } catch (_) {}
    }
    addToast(`${count} de ${deviceCodes.length} óculos iniciados com sucesso!`, "success");
  };

  const sendStopCollective = async (deviceCodes) => {
    if (!deviceCodes || deviceCodes.length === 0) {
      addToast("Nenhum óculos para parar", "error");
      return;
    }

    let count = 0;
    for (const code of deviceCodes) {
      try {
        await sendStopCommand(code);
        count++;
      } catch (_) {}
    }
    addToast(`${count} óculos parados com sucesso!`, "info");
  };

  const sendSelectVideoCommand = async (deviceId, videoId) => {
    const target = (deviceId || "balloonQuest").trim().toUpperCase();
    const vid = (videoId || "").trim();
    if (!vid) return;

    if (isDemoMode) {
      setCombinedDevices(prev => prev.map(d => d.code === target ? { ...d, currentDestination: vid } : d));
      addToast(`[Demo] Vídeo alterado para "${vid}" no óculos ${target}`, 'success');
      return 1;
    }

    const docRef = doc(db, "remoteCommands", target);
    try {
      const nextRequestId = await runTransaction(db, async (transaction) => {
        const sfDoc = await transaction.get(docRef);
        const currentId = sfDoc.exists() ? sfDoc.data().requestId : null;
        const nextId = calculateNextRequestId(currentId);

        const payload = {
          command: "select_video",
          requestId: nextId,
          videoId: vid
        };

        transaction.set(docRef, payload);
        return nextId;
      });

      addToast(`Vídeo alterado para "${vid}" no óculos ${target}`, "success");
      return nextRequestId;
    } catch (error) {
      addToast(`Falha ao alterar vídeo para ${target}: ${error.message}`, "error");
      throw error;
    }
  };

  const sendSelectVideoCollective = async (deviceCodes, videoId) => {
    if (!deviceCodes || deviceCodes.length === 0) return;
    const vid = (videoId || "").trim();
    if (!vid) return;

    addToast(`Alterando vídeo para "${vid}" em ${deviceCodes.length} óculos...`, "info");
    let count = 0;
    for (const code of deviceCodes) {
      try {
        await sendSelectVideoCommand(code, vid);
        count++;
      } catch (_) {}
    }
    addToast(`Vídeo alterado com sucesso em ${count} de ${deviceCodes.length} óculos!`, "success");
  };

  const updateArenaFixedVideo = async (arenaId, videoId) => {
    const vid = (videoId || "").trim();
    if (isDemoMode) {
      setArenas(prev => prev.map(a => a.id === arenaId ? { ...a, fixedVideoId: vid } : a));
      addToast(`[Demo] Vídeo padrão da arena atualizado para "${vid}"!`, "success");
      return;
    }

    try {
      await updateDoc(doc(db, "arenas", arenaId), {
        fixedVideoId: vid
      });

      try {
        await setDoc(doc(db, "control", arenaId), {
          videoId: vid,
          updatedAt: serverTimestamp()
        }, { merge: true });
      } catch (_) {}

      try {
        await update(ref(rtdb, `arenas/${arenaId}`), {
          fixedVideoId: vid
        });
      } catch (_) {}

      setArenas(prev => prev.map(a => a.id === arenaId ? { ...a, fixedVideoId: vid } : a));
      addToast(`Vídeo padrão da arena definido como "${vid}"!`, "success");
    } catch (e) {
      addToast(`Erro ao definir vídeo padrão: ${e.message}`, "error");
      throw e;
    }
  };

  const updateDeviceHeight = async (code, heightMode, heightFineCm) => {
    const sanitized = code.trim().toUpperCase();
    const clampedFine = Math.max(-30, Math.min(30, Number(heightFineCm) || 0));

    if (isDemoMode) {
      setCombinedDevices(prev => prev.map(d => d.code === sanitized ? { ...d, heightMode, heightFineCm: clampedFine } : d));
      addToast(`[Demo] Altura ajustada: ${heightMode} (${clampedFine > 0 ? "+" : ""}${clampedFine} cm)`, "success");
      return;
    }

    try {
      await updateDoc(doc(db, "devices", sanitized), {
        heightMode,
        heightFineCm: clampedFine
      });

      try {
        await update(ref(rtdb, `devices/${sanitized}`), {
          heightMode,
          heightFineCm: clampedFine
        });
      } catch (_) {}

      addToast(`Altura do óculos ${sanitized} ajustada: ${heightMode} (${clampedFine > 0 ? "+" : ""}${clampedFine} cm)`, "success");
    } catch (e) {
      addToast(`Erro ao calibrar altura: ${e.message}`, "error");
    }
  };

  const updateArenaDevicesHeight = async (deviceCodes, heightMode, heightFineCm = 0) => {
    if (!deviceCodes || deviceCodes.length === 0) return;
    const clampedFine = Math.max(-30, Math.min(30, Number(heightFineCm) || 0));

    if (isDemoMode) {
      const codeSet = new Set(deviceCodes.map(c => c.toUpperCase()));
      setCombinedDevices(prev => prev.map(d => codeSet.has(d.code) ? { ...d, heightMode, heightFineCm: clampedFine } : d));
      addToast(`[Demo] Altura em lote calibrada para ${deviceCodes.length} óculos!`, "success");
      return;
    }

    try {
      const batch = writeBatch(db);
      for (const code of deviceCodes) {
        const sanitized = code.trim().toUpperCase();
        batch.update(doc(db, "devices", sanitized), {
          heightMode,
          heightFineCm: clampedFine
        });
      }
      await batch.commit();

      for (const code of deviceCodes) {
        try {
          await update(ref(rtdb, `devices/${code.trim().toUpperCase()}`), {
            heightMode,
            heightFineCm: clampedFine
          });
        } catch (_) {}
      }

      addToast(`Altura calibrada para ${deviceCodes.length} óculos: ${heightMode.toUpperCase()}!`, "success");
    } catch (e) {
      addToast(`Erro na calibração em lote: ${e.message}`, "error");
    }
  };

  const sendChooseCommand = async (deviceId, destination) => {
    const target = (deviceId || "balloonQuest").trim().toUpperCase();
    const dest = (destination || "").trim();
    if (!dest) return;

    if (isDemoMode) {
      setCombinedDevices(prev => prev.map(d => d.code === target ? { 
        ...d, 
        currentDestination: dest,
        status: "tocando",
        isPlaying: true 
      } : d));
      addToast(`[Demo] Destino "${dest}" enviado para o óculos ${target}`, 'success');
      return 1;
    }

    const docRef = doc(db, "remoteCommands", target);
    try {
      const nextRequestId = await runTransaction(db, async (transaction) => {
        const sfDoc = await transaction.get(docRef);
        const currentId = sfDoc.exists() ? sfDoc.data().requestId : null;
        const nextId = calculateNextRequestId(currentId);

        const payload = {
          command: "choose",
          requestId: nextId,
          destination: dest.substring(0, 60)
        };

        transaction.set(docRef, payload);
        return nextId;
      });

      try {
        await updateDoc(doc(db, "devices", target), { currentDestination: dest });
      } catch (_) {}
      try {
        await update(ref(rtdb, `devices/${target}`), { currentDestination: dest });
      } catch (_) {}

      addToast(`Destino "${dest}" enviado para ${target} (#${nextRequestId})`, "success");
      return nextRequestId;
    } catch (error) {
      addToast(`Falha ao enviar destino para ${target}: ${error.message}`, "error");
      throw error;
    }
  };

  const sendChooseCollective = async (deviceCodes, destination) => {
    if (!deviceCodes || deviceCodes.length === 0) {
      addToast("Nenhum óculos selecionado para definir destino", "error");
      return;
    }
    const dest = (destination || "").trim();
    if (!dest) return;

    addToast(`Enviando destino "${dest}" para ${deviceCodes.length} óculos...`, "info");
    let count = 0;
    for (const code of deviceCodes) {
      try {
        await sendChooseCommand(code, dest);
        count++;
      } catch (_) {}
    }

    try {
      await sendChooseCommand("balloonQuest", dest);
    } catch (_) {}

    addToast(`Destino "${dest}" aplicado com sucesso a ${count} óculos!`, "success");
  };

  const setArenaFixedBalloon = async (arenaId, index) => {
    const next = Number(index) || 0;
    if (isDemoMode) {
      setArenas(prev => prev.map(a => a.id === arenaId ? { ...a, fixedBalloonIndex: next } : a));
      addToast(`[Demo] Balão fixo da arena alterado para: ${next === 1 ? "Criando Amigos (1)" : "Air Balloon (0)"}`, "success");
      return;
    }

    try {
      await updateDoc(doc(db, "arenas", arenaId), { fixedBalloonIndex: next });
      try {
        await setDoc(doc(db, "control", arenaId), {
          balloonIndex: next,
          updatedAt: serverTimestamp()
        }, { merge: true });
      } catch (_) {}
      try {
        await update(ref(rtdb, `arenas/${arenaId}`), { fixedBalloonIndex: next });
      } catch (_) {}

      setArenas(prev => prev.map(a => a.id === arenaId ? { ...a, fixedBalloonIndex: next } : a));
      addToast(`Balão da arena definido como: ${next === 1 ? "Criando Amigos (1)" : "Air Balloon (0)"}`, "success");
    } catch (e) {
      addToast(`Erro ao alterar balão da arena: ${e.message}`, "error");
    }
  };

  const toggleBalloonIndex = async () => {
    const next = balloonIndex === 0 ? 1 : 0;
    if (isDemoMode) {
      setBalloonIndex(next);
      addToast(`[Demo] Tema do Balão: ${next === 1 ? "Criando Amigos (1)" : "Ar Quente (0)"}`, "success");
      return;
    }

    try {
      await setDoc(doc(db, "control", "balloon"), { index: next }, { merge: true });
      setBalloonIndex(next);
      addToast(`Tema do Balão alterado para: ${next === 1 ? "Criando Amigos (1)" : "Ar Quente (0)"}`, "success");
    } catch (e) {
      addToast(`Erro ao alternar balão: ${e.message}`, "error");
    }
  };

  const createArena = async (name, googleMapsUrl, maxDevices, operatorUser, operatorPass) => {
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

    if (isDemoMode) {
      setArenas(prev => [...prev, { ...arenaData, id: arenaId }]);
      addToast(`[Demo] Arena "${name}" cadastrada!`, "success");
      return;
    }

    try {
      await setDoc(doc(db, "arenas", arenaId), arenaData);
      try {
        await set(ref(rtdb, `arenas/${arenaId}`), {
          ...arenaData,
          createdAt: Date.now()
        });
      } catch (_) {}

      addToast(`Arena "${name}" criada com sucesso!`, "success");
    } catch (e) {
      addToast(`Erro ao criar arena: ${e.message}`, "error");
      throw e;
    }
  };

  const linkDeviceToArena = async (code, arenaId, displayName = "") => {
    const sanitized = code.trim().toUpperCase();
    const arena = arenas.find(a => a.id === arenaId);
    const arenaName = arena ? arena.name : "Arena";

    const updates = {
      arenaId,
      arenaName
    };
    if (displayName.trim()) {
      updates.displayName = displayName.trim();
    }

    if (isDemoMode) {
      setArenas(prev => prev.map(a => a.id === arenaId ? { ...a, deviceCodes: [...(a.deviceCodes || []), sanitized] } : a));
      setCombinedDevices(prev => [...prev.filter(d => d.code !== sanitized), {
        code: sanitized,
        displayName: displayName.trim() || `Quest ${sanitized}`,
        arenaId,
        arenaName,
        heightMode: "adulto",
        heightFineCm: 0,
        status: "menu",
        lastSeen: Date.now(),
        online: true,
        isPlaying: false,
        batteryLevel: 100
      }]);
      addToast(`[Demo] Óculos ${sanitized} vinculado à ${arenaName}!`, "success");
      return;
    }

    try {
      try {
        await updateDoc(doc(db, "devices", sanitized), updates);
      } catch (_) {
        await setDoc(doc(db, "devices", sanitized), {
          code: sanitized,
          displayName: displayName.trim() || `Quest ${sanitized}`,
          arenaId,
          arenaName,
          heightMode: "adulto",
          heightFineCm: 0,
          status: "menu",
          lastSeen: Date.now()
        });
      }

      await updateDoc(doc(db, "arenas", arenaId), {
        deviceCodes: arrayUnion(sanitized)
      });

      try {
        await update(ref(rtdb, `devices/${sanitized}`), updates);
      } catch (_) {}

      addToast(`Óculos ${sanitized} vinculado com sucesso à ${arenaName}!`, "success");
    } catch (e) {
      addToast(`Erro ao vincular óculos: ${e.message}`, "error");
      throw e;
    }
  };

  const unlinkDeviceFromArena = async (code, arenaId) => {
    const sanitized = code.trim().toUpperCase();
    if (isDemoMode) {
      setArenas(prev => prev.map(a => a.id === arenaId ? { ...a, deviceCodes: (a.deviceCodes || []).filter(c => c !== sanitized) } : a));
      setCombinedDevices(prev => prev.map(d => d.code === sanitized ? { ...d, arenaId: "", arenaName: "" } : d));
      addToast(`[Demo] Óculos ${sanitized} desvinculado.`, "info");
      return;
    }

    try {
      await updateDoc(doc(db, "devices", sanitized), { arenaId: "", arenaName: "" });
      if (arenaId) {
        await updateDoc(doc(db, "arenas", arenaId), { deviceCodes: arrayRemove(sanitized) });
      }
      try {
        await update(ref(rtdb, `devices/${sanitized}`), { arenaId: "", arenaName: "" });
      } catch (_) {}

      addToast(`Óculos ${sanitized} desvinculado da arena.`, "info");
    } catch (e) {
      addToast(`Erro ao desvincular: ${e.message}`, "error");
    }
  };

  const deleteDevice = async (code, arenaId = null) => {
    const sanitized = code.trim().toUpperCase();
    if (isDemoMode) {
      setCombinedDevices(prev => prev.filter(d => d.code !== sanitized));
      addToast(`[Demo] Óculos fantasma ${sanitized} excluído.`, "success");
      return;
    }

    try {
      if (arenaId) {
        await updateDoc(doc(db, "arenas", arenaId), { deviceCodes: arrayRemove(sanitized) });
      }
      await deleteDoc(doc(db, "devices", sanitized));
      try { await remove(ref(rtdb, `devices/${sanitized}`)); } catch (_) {}
      try { await deleteDoc(doc(db, "remoteCommands", sanitized)); } catch (_) {}

      addToast(`Óculos fantasma ${sanitized} removido com sucesso.`, "success");
    } catch (e) {
      addToast(`Erro ao excluir óculos: ${e.message}`, "error");
    }
  };

  const deleteArena = async (arenaId) => {
    const arena = arenas.find(a => a.id === arenaId);
    if (!arena) return;

    if (isDemoMode) {
      setArenas(prev => prev.filter(a => a.id !== arenaId));
      addToast(`[Demo] Arena "${arena.name}" excluída.`, "info");
      return;
    }

    try {
      for (const code of (arena.deviceCodes || [])) {
        await unlinkDeviceFromArena(code, arenaId);
      }
      await deleteDoc(doc(db, "arenas", arenaId));
      try { await remove(ref(rtdb, `arenas/${arenaId}`)); } catch (_) {}

      addToast(`Arena "${arena.name}" excluída com sucesso.`, "info");
    } catch (e) {
      addToast(`Erro ao excluir arena: ${e.message}`, "error");
    }
  };

  const updateOperatorCredentials = async (arenaId, newUser, newPass) => {
    if (isDemoMode) {
      setArenas(prev => prev.map(a => a.id === arenaId ? { ...a, operatorUsername: newUser, ...(newPass ? { operatorPassword: newPass } : {}) } : a));
      addToast("[Demo] Credenciais atualizadas com sucesso!", "success");
      return;
    }

    try {
      const updates = { operatorUsername: newUser };
      if (newPass) updates.operatorPassword = newPass;

      await updateDoc(doc(db, "arenas", arenaId), updates);
      try { await update(ref(rtdb, `arenas/${arenaId}`), updates); } catch (_) {}

      addToast("Credenciais do operador atualizadas com sucesso!", "success");
    } catch (err) {
      addToast(`Erro ao atualizar operador: ${err.message}`, "error");
      throw err;
    }
  };

  return (
    <DataContext.Provider
      value={{
        arenas,
        combinedDevices,
        balloonIndex,
        permissionError,
        toasts,
        addToast,
        removeToast,
        sendPlayCommand,
        sendStopCommand,
        sendPlayCollective,
        sendStopCollective,
        sendSelectVideoCommand,
        sendSelectVideoCollective,
        updateArenaFixedVideo,
        updateDeviceHeight,
        updateArenaDevicesHeight,
        sendChooseCommand,
        sendChooseCollective,
        setArenaFixedBalloon,
        toggleBalloonIndex,
        createArena,
        linkDeviceToArena,
        unlinkDeviceFromArena,
        deleteDevice,
        deleteArena,
        updateOperatorCredentials
      }}
    >
      {children}
    </DataContext.Provider>
  );
}

export function useData() {
  const context = useContext(DataContext);
  if (!context) {
    throw new Error('useData deve ser utilizado dentro de DataProvider');
  }
  return context;
}
