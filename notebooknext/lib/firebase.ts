import { initializeApp } from "firebase/app";
import { getAuth } from "firebase/auth";

const firebaseConfig = {
  apiKey: "AIzaSyDX-pOLQ_r9xhLnVd26pf-jhQwgxcsbo0w",
  authDomain: "pocket-notebook-f67c4.firebaseapp.com",
  projectId: "pocket-notebook-f67c4",
  storageBucket: "pocket-notebook-f67c4.firebasestorage.app",
  messagingSenderId: "184660417603",
  appId: "1:184660417603:web:4f862c2a9e792f0d1ac8f6",
};

const app = initializeApp(firebaseConfig);

export const auth = getAuth(app);
