import React, { createContext, useContext, useState, useEffect } from 'react';
import {
  auth,
  signInWithEmailAndPassword,
  signInAnonymously,
  signOut,
  onAuthStateChanged
} from '../firebase/config';

const AuthContext = createContext(null);

export function AuthProvider({ children }) {
  const [currentUser, setCurrentUser] = useState(null);
  const [operatorSession, setOperatorSession] = useState(null);
  const [isDemoMode, setIsDemoMode] = useState(false);
  const [authLoading, setAuthLoading] = useState(true);

  // Restaura sessão salva
  useEffect(() => {
    const savedUser = localStorage.getItem('balloon_saved_user');
    const savedPass = localStorage.getItem('balloon_saved_pass');
    const savedArenaId = localStorage.getItem('balloon_saved_arena_id');
    const savedArenaName = localStorage.getItem('balloon_saved_arena_name');
    const lastTab = localStorage.getItem('balloon_last_tab');

    if (lastTab === 'arena' && savedUser && savedArenaId) {
      setOperatorSession({
        arenaId: savedArenaId,
        arenaName: savedArenaName || 'Arena',
        username: savedUser
      });
    }

    // Observa mudanças de estado no Firebase Auth
    const unsubscribe = onAuthStateChanged(auth, (user) => {
      if (user) {
        setCurrentUser(user);
      } else {
        setCurrentUser(null);
      }
      setAuthLoading(false);
    });

    return () => unsubscribe();
  }, []);

  const loginAdmin = async (email, password, remember = false) => {
    if (!email.includes('@')) {
      throw new Error('E-mail inválido. Por favor, digite um e-mail completo.');
    }
    const cred = await signInWithEmailAndPassword(auth, email.trim(), password.trim());
    setCurrentUser(cred.user);
    setOperatorSession(null);
    setIsDemoMode(false);

    if (remember) {
      localStorage.setItem('balloon_saved_user', email.trim());
      localStorage.setItem('balloon_last_tab', 'admin');
    }
    return cred.user;
  };

  const loginOperator = async (username, password, arenas = [], remember = false) => {
    const cleanUser = username.trim();
    const cleanPass = password.trim();

    // 1. Tenta autenticar contra a lista de arenas
    let matched = null;
    for (const arena of arenas) {
      const isUserMatch = arena.operatorUsername && (
        arena.operatorUsername.toLowerCase() === cleanUser.toLowerCase() ||
        arena.operatorUsername.split('@')[0].toLowerCase() === cleanUser.split('@')[0].toLowerCase()
      );
      const isPassMatch = arena.operatorPassword === cleanPass;

      if (isUserMatch && isPassMatch) {
        matched = {
          arenaId: arena.id,
          arenaName: arena.name,
          username: arena.operatorUsername
        };
        break;
      }
    }

    // 2. Se for formato de email e não bateu direto, tenta Firebase Auth
    let authUser = null;
    if (cleanUser.includes('@')) {
      try {
        const cred = await signInWithEmailAndPassword(auth, cleanUser, cleanPass);
        authUser = cred.user;
      } catch (err) {
        // Se falhou no Auth e não bateu com arena, repassa erro
        if (!matched) throw err;
      }
    }

    if (matched) {
      setOperatorSession(matched);
      setIsDemoMode(false);
      // Tenta login anônimo em background para satisfazer regras do Firestore que exigem auth != null
      if (!auth.currentUser) {
        try {
          await signInAnonymously(auth);
        } catch (_) { }
      }

      if (remember) {
        localStorage.setItem('balloon_saved_user', cleanUser);
        localStorage.setItem('balloon_saved_pass', cleanPass);
        localStorage.setItem('balloon_saved_arena_id', matched.arenaId);
        localStorage.setItem('balloon_saved_arena_name', matched.arenaName);
        localStorage.setItem('balloon_last_tab', 'arena');
      }
      return matched;
    }

    if (authUser) {
      setCurrentUser(authUser);
      setOperatorSession(null);
      return authUser;
    }

    throw new Error('Credenciais do operador incorretas ou arena não encontrada.');
  };

  const logout = async () => {
    try {
      await signOut(auth);
    } catch (_) { }
    setCurrentUser(null);
    setOperatorSession(null);
    setIsDemoMode(false);
    localStorage.removeItem('balloon_saved_arena_id');
    localStorage.removeItem('balloon_saved_arena_name');
  };

  const enableDemo = () => {
    setIsDemoMode(true);
    setCurrentUser({ email: 'admin@balloonvr.com' });
    setOperatorSession(null);
  };

  const isLoggedIn = Boolean(currentUser || operatorSession || isDemoMode);
  const isAdmin = Boolean((currentUser || isDemoMode) && !operatorSession);

  return (
    <AuthContext.Provider
      value={{
        currentUser,
        operatorSession,
        isDemoMode,
        isLoggedIn,
        isAdmin,
        authLoading,
        loginAdmin,
        loginOperator,
        logout,
        enableDemo
      }}
    >
      {children}
    </AuthContext.Provider>
  );
}

export function useAuth() {
  const context = useContext(AuthContext);
  if (!context) {
    throw new Error('useAuth deve ser utilizado dentro de AuthProvider');
  }
  return context;
}
