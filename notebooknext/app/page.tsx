"use client";

import { useEffect, useState, type FormEvent } from "react";
import Link from "next/link";
import { FirebaseError } from "firebase/app";
import { onAuthStateChanged, signInWithEmailAndPassword, signOut } from "firebase/auth";
import { auth } from "../lib/firebase";
import NoteCard from "./components/NoteCard";

type Note = { id: string; title: string; content: string };

export default function Home() {
  const [email, setEmail] = useState("");
  const [password, setPassword] = useState("");
  const [passwordVisible, setPasswordVisible] = useState(false);
  const [loading, setLoading] = useState(false);
  const [loggedIn, setLoggedIn] = useState(false);
  const [checkingAuth, setCheckingAuth] = useState(true);
  const [error, setError] = useState("");
  const [notes, setNotes] = useState<Note[]>([]);
  const [notesLoading, setNotesLoading] = useState(false);
  const [notesError, setNotesError] = useState("");
  const [copyMessage, setCopyMessage] = useState("");

  useEffect(() => {
    let currentRequest: AbortController | undefined;
    let active = true;
    const unsubscribe = onAuthStateChanged(auth, (user) => {
      currentRequest?.abort();
      setLoggedIn(user !== null);
      setCheckingAuth(false);
      setNotes([]);
      setNotesError("");
      setNotesLoading(user !== null);
      if (!user) return;

      const request = new AbortController();
      currentRequest = request;
      async function loadNotes() {
        try {
          const token = await user!.getIdToken();
          const response = await fetch("http://localhost:3000/notes", {
            headers: { Authorization: `Bearer ${token}` },
            signal: request.signal,
          });
          if (!response.ok) throw new Error("Notes request failed");
          const result: Note[] = await response.json();
          if (active && !request.signal.aborted) setNotes(result);
        } catch {
          if (active && !request.signal.aborted) setNotesError("Couldn't load notes. Try again.");
        } finally {
          if (active && !request.signal.aborted) setNotesLoading(false);
        }
      }
      void loadNotes();
    });
    return () => {
      active = false;
      currentRequest?.abort();
      unsubscribe();
    };
  }, []);

  async function handleLogin(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    setError("");
    setLoading(true);

    try {
      await signInWithEmailAndPassword(auth, email, password);
      setLoggedIn(true);
    } catch (error) {
      if (error instanceof FirebaseError && error.code === "auth/network-request-failed") {
        setError("Couldn't connect. Try again.");
      } else if (error instanceof FirebaseError && [
        "auth/invalid-credential", "auth/invalid-email", "auth/user-not-found", "auth/wrong-password",
      ].includes(error.code)) {
        setError("Email or password was incorrect.");
      } else {
        setError("Couldn't sign in. Try again.");
      }
    } finally {
      setLoading(false);
    }
  }

  async function handleLogout() {
    setError("");
    try {
      await signOut(auth);
      setPassword("");
      setCopyMessage("");
      setLoggedIn(false);
    } catch {
      setError("Couldn't log out. Try again.");
    }
  }

  async function copyIdToken() {
    setCopyMessage("");
    try {
      const user = auth.currentUser;
      if (!user) throw new Error("No signed-in user");
      const token = await user.getIdToken();
      await navigator.clipboard.writeText(token);
      setCopyMessage("ID token copied.");
    } catch {
      setCopyMessage("Couldn't copy the token. Try again.");
    }
  }

  return (
    <main className="flex min-h-screen items-center justify-center p-6">
      {checkingAuth ? (
        <p>Checking sign-in...</p>
      ) : loggedIn ? (
        <div className="flex flex-col gap-4">
          <p>You&apos;ve logged in</p>
          <button type="button" onClick={copyIdToken} className="rounded border p-2">Copy ID token</button>
          {copyMessage && <p role="status">{copyMessage}</p>}
          <h1 className="text-2xl font-semibold">Pocket Notebook</h1>
          <Link href="/notes/new" className="rounded border p-2 text-center">Create note</Link>
          {notesLoading && <p>Loading notes...</p>}
          {notesError && <p role="alert" className="text-red-600">{notesError}</p>}
          {!notesLoading && !notesError && notes.length === 0 && <p>No notes yet</p>}
          {!notesLoading && !notesError && notes.map((note) => (
            <NoteCard key={note.id} id={note.id} title={note.title} content={note.content} />
          ))}
          {error && <p role="alert" className="text-red-600">{error}</p>}
          <button type="button" onClick={handleLogout} className="rounded border p-2">Log out</button>
        </div>
      ) : (
        <form onSubmit={handleLogin} className="flex w-full max-w-sm flex-col gap-4">
          <h1 className="text-2xl font-semibold">Login</h1>
          <label htmlFor="email">Email</label>
          <input id="email" type="email" value={email} onChange={(event) => setEmail(event.target.value)}
            autoComplete="email" required className="rounded border p-2" />
          <label htmlFor="password">Password</label>
          <div className="flex gap-2">
            <input id="password" type={passwordVisible ? "text" : "password"} value={password}
              onChange={(event) => setPassword(event.target.value)} autoComplete="current-password"
              required className="min-w-0 flex-1 rounded border p-2" />
            <button type="button" onClick={() => setPasswordVisible(!passwordVisible)}
              aria-label={passwordVisible ? "Hide password" : "Show password"} className="rounded border px-3">
              <svg aria-hidden="true" width="24" height="24" viewBox="0 0 24 24" fill={passwordVisible ? "currentColor" : "none"} stroke="currentColor" strokeWidth="2">
                <path d="M2 12s3.5-7 10-7 10 7 10 7-3.5 7-10 7S2 12 2 12Z" />
                <circle cx="12" cy="12" r="3" fill={passwordVisible ? "white" : "none"} />
              </svg>
            </button>
          </div>
          {error && <p role="alert" className="text-red-600">{error}</p>}
          <button type="submit" disabled={loading} className="rounded border p-2 disabled:opacity-50">
            {loading ? "Signing in..." : "Login"}
          </button>
          <Link href="/register" className="text-center underline">Create account</Link>
        </form>
      )}
    </main>
  );
}
