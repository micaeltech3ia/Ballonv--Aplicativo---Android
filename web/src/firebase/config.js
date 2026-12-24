import { initializeApp } from 'firebase/app';
import { 
  getAuth, 
  signInWithEmailAndPassword, 
  signInAnonymously,
  signOut, 
  onAuthStateChanged 
} from 'firebase/auth';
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
} from 'firebase/firestore';
import { 
  getDatabase, 
  ref, 
  onValue, 
  set, 
  update, 
  remove 
} from 'firebase/database';

export const firebaseConfig = {
  apiKey: "AIzaSyASik6UV780nx6gSHnxxRx4qkKRKGpacnc",
  authDomain: "ballon-vr.firebaseapp.com",
  databaseURL: "https://ballon-vr-default-rtdb.firebaseio.com",
  projectId: "ballon-vr",
  storageBucket: "ballon-vr.firebasestorage.app",
  messagingSenderId: "685301555100",
  appId: "1:685301555100:web:621bf5221bc3824dc6b259",
  measurementId: "G-96LWKFPEQ0"
};

export const app = initializeApp(firebaseConfig);
export const auth = getAuth(app);
export const db = getFirestore(app);
export const rtdb = getDatabase(app);

export {
  signInWithEmailAndPassword,
  signInAnonymously,
  signOut,
  onAuthStateChanged,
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
  serverTimestamp,
  ref,
  onValue,
  set,
  update,
  remove
};
