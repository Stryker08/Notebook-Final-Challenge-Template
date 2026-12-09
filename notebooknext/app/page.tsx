"use client";

import { useEffect, useState, type FormEvent } from "react";
import Link from "next/link";
import { FirebaseError } from "firebase/app";
import { onAuthStateChanged, signInWithEmailAndPassword, signOut } from "firebase/auth";
import { auth } from "../lib/firebase";
import NoteCard from "./components/NoteCard";
import NoteModal from "./components/NoteModal";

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
  const [notesRefresh, setNotesRefresh] = useState(0);
  const [editor, setEditor] = useState<{ id: string | null } | null>(null);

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
  }, [notesRefresh]);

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
      setEditor(null);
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
    <main className="min-h-screen bg-[#f3f4f6] text-[#181a20]">
      {checkingAuth ? (
        <p className="p-8">Checking sign-in...</p>
      ) : loggedIn ? (
        <>
          <header className="flex flex-wrap items-center justify-between gap-4 border-b border-[#e1e3e8] bg-white px-6 py-5 sm:px-10">
            <div className="flex items-center gap-3">
              <NotebookIcon />
              <h1 className="text-xl font-bold sm:text-2xl">Pocket Notebook</h1>
            </div>
            <div className="flex flex-wrap items-center gap-4">
              <button type="button" onClick={() => setEditor({ id: null })}
                className="rounded-xl bg-[#3949db] px-5 py-3 font-semibold text-white hover:bg-[#303ec3]">+ New note</button>
              <button type="button" onClick={handleLogout} className="font-semibold text-[#3949db]">Log out</button>
            </div>
          </header>
          <section className="px-6 py-8 sm:px-10 sm:py-10">
            <h2 className="mb-5 text-sm font-bold tracking-wide text-[#616775]">NOTES</h2>
            {notesLoading && <p>Loading notes...</p>}
            {notesError && <p role="alert" className="text-red-700">{notesError}</p>}
            {!notesLoading && !notesError && notes.length === 0 && <p>No notes yet</p>}
            {!notesLoading && !notesError && <div className="grid grid-cols-1 items-start gap-4 sm:grid-cols-2 lg:grid-cols-3 xl:grid-cols-4">
              {notes.map((note) => <NoteCard key={note.id} id={note.id} title={note.title} content={note.content}
                onOpen={() => setEditor({ id: note.id })} />)}
            </div>}
            {error && <p role="alert" className="mt-4 text-red-700">{error}</p>}
            <div className="mt-8 text-sm">
              <button type="button" onClick={copyIdToken} className="text-[#3949db] underline">Copy ID token</button>
              {copyMessage && <p role="status">{copyMessage}</p>}
            </div>
          </section>
          {editor && <NoteModal id={editor.id} onClose={() => setEditor(null)} onSaved={() => {
            setEditor(null);
            setNotesRefresh((count) => count + 1);
          }} />}
        </>
      ) : (
        <div className="flex min-h-screen items-center justify-center p-6">
        <form onSubmit={handleLogin} className="flex w-full max-w-sm flex-col rounded-2xl border border-[#e2e4e9] bg-white p-8 shadow-sm">
          <div className="mb-7 flex items-center gap-2 font-bold"><NotebookIcon /><span>Pocket Notebook</span></div>
          <h1 className="text-2xl font-bold">Log in</h1>
          <p className="mt-1 mb-5 text-sm text-[#5f6572]">Your notes, on every device.</p>
          <label htmlFor="email" className="mb-1 text-sm font-semibold">Email</label>
          <input id="email" type="email" value={email} onChange={(event) => setEmail(event.target.value)}
            autoComplete="email" required className="mb-4 rounded-lg border border-[#d8dbe2] bg-white p-3 outline-[#3949db]" />
          <label htmlFor="password" className="mb-1 text-sm font-semibold">Password</label>
          <div className={`flex rounded-lg border ${error ? "border-red-600" : "border-[#d8dbe2]"}`}>
            <input id="password" type={passwordVisible ? "text" : "password"} value={password}
              onChange={(event) => setPassword(event.target.value)} autoComplete="current-password"
              required className="min-w-0 flex-1 rounded-lg bg-white p-3 outline-[#3949db]" />
            <button type="button" onClick={() => setPasswordVisible(!passwordVisible)}
              aria-label={passwordVisible ? "Hide password" : "Show password"} className="rounded-lg px-3 text-[#616775]">
              <svg aria-hidden="true" width="24" height="24" viewBox="0 0 24 24" fill={passwordVisible ? "currentColor" : "none"} stroke="currentColor" strokeWidth="2">
                <path d="M2 12s3.5-7 10-7 10 7 10 7-3.5 7-10 7S2 12 2 12Z" />
                <circle cx="12" cy="12" r="3" fill={passwordVisible ? "white" : "none"} />
              </svg>
            </button>
          </div>
          {error && <p role="alert" className="mt-2 text-sm text-red-700">{error}</p>}
          <button type="submit" disabled={loading} className="mt-5 rounded-lg bg-[#3949db] p-3 font-semibold text-white hover:bg-[#303ec3] disabled:opacity-50">
            {loading ? "Signing in..." : "Log in"}
          </button>
          <p className="mt-5 text-center text-sm text-[#5f6572]">No account yet? <Link href="/register" className="text-[#3949db] underline">Create one</Link></p>
        </form>
        </div>
      )}
    </main>
  );
}

function NotebookIcon() {
  return <svg aria-hidden="true" width="26" height="26" viewBox="0 0 24 24" fill="none" stroke="#3949db" strokeWidth="2" strokeLinecap="round" strokeLinejoin="round">
    <rect x="4" y="3" width="16" height="18" rx="2" /><path d="M9 3v18M12 8h5M12 12h5" />
  </svg>;
}
