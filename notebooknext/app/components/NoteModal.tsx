"use client";

import { useEffect, useRef, useState, type FormEvent } from "react";
import { auth } from "../../lib/firebase";

type NoteModalProps = {
  id: string | null;
  onClose: () => void;
  onSaved: () => void;
};

export default function NoteModal({ id, onClose, onSaved }: NoteModalProps) {
  const dialog = useRef<HTMLDialogElement>(null);
  const [title, setTitle] = useState("");
  const [content, setContent] = useState("");
  const [loading, setLoading] = useState(id !== null);
  const [ready, setReady] = useState(id === null);
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState("");

  useEffect(() => {
    const element = dialog.current;
    if (element && !element.open) element.showModal();
    return () => { if (element?.open) element.close(); };
  }, []);

  useEffect(() => {
    if (id === null) return;
    const controller = new AbortController();
    async function loadNote() {
      try {
        const user = auth.currentUser;
        if (!user) throw new Error("Not signed in");
        const token = await user.getIdToken();
        const response = await fetch(`http://localhost:3000/notes/${encodeURIComponent(id!)}`, {
          headers: { Authorization: `Bearer ${token}` }, signal: controller.signal,
        });
        if (!response.ok) throw new Error("Load failed");
        const note: { title: string; content: string } = await response.json();
        if (!controller.signal.aborted) {
          setTitle(note.title);
          setContent(note.content);
          setReady(true);
        }
      } catch {
        if (!controller.signal.aborted) setError("Couldn't load the note. Try again.");
      } finally {
        if (!controller.signal.aborted) setLoading(false);
      }
    }
    void loadNote();
    return () => controller.abort();
  }, [id]);

  async function save(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    if (!title.trim() || !content.trim()) {
      setError("Title and content cannot be empty.");
      return;
    }
    setError("");
    setBusy(true);
    try {
      const user = auth.currentUser;
      if (!user) throw new Error("Not signed in");
      const token = await user.getIdToken();
      const url = id === null ? "http://localhost:3000/notes" : `http://localhost:3000/notes/${encodeURIComponent(id)}`;
      const response = await fetch(url, {
        method: id === null ? "POST" : "PATCH",
        headers: { Authorization: `Bearer ${token}`, "Content-Type": "application/json" },
        body: JSON.stringify({ title, content }),
      });
      if (!response.ok) throw new Error("Save failed");
      onSaved();
    } catch {
      setError(id === null ? "Couldn't create the note. Try again." : "Couldn't save the note. Try again.");
      setBusy(false);
    }
  }

  async function remove() {
    if (id === null || !window.confirm("Delete this note?")) return;
    setError("");
    setBusy(true);
    try {
      const user = auth.currentUser;
      if (!user) throw new Error("Not signed in");
      const token = await user.getIdToken();
      const response = await fetch(`http://localhost:3000/notes/${encodeURIComponent(id)}`, {
        method: "DELETE", headers: { Authorization: `Bearer ${token}` },
      });
      if (!response.ok) throw new Error("Delete failed");
      onSaved();
    } catch {
      setError("Delete failed.");
      setBusy(false);
    }
  }

  return (
    <dialog ref={dialog} aria-labelledby="note-editor-title"
      onCancel={(event) => { event.preventDefault(); if (!busy) onClose(); }}
      className="fixed inset-0 m-auto max-h-[90dvh] w-[min(92vw,700px)] overflow-y-auto rounded-2xl bg-[#cfe0fa] p-6 text-[#181a20] shadow-2xl backdrop:bg-black/45 sm:p-8">
      <div className="mb-6 flex items-center justify-between gap-4">
        <h2 id="note-editor-title" className="text-xl font-bold">{id === null ? "New note" : "Edit note"}</h2>
        <button type="button" onClick={onClose} disabled={busy} aria-label="Close editor"
          className="rounded-full bg-white px-3 py-1 text-2xl leading-none disabled:opacity-50">×</button>
      </div>
      {loading && <p>Loading note...</p>}
      {error && <p role="alert" className="mb-4 text-red-700">{error}</p>}
      {ready && <form onSubmit={save} className="flex flex-col gap-4">
        <label htmlFor="note-title" className="font-semibold">Title</label>
        <input id="note-title" value={title} onChange={(event) => setTitle(event.target.value)} required
          disabled={busy} className="rounded-xl border border-slate-300 bg-white/75 p-3 text-lg font-semibold outline-[#3949db]" />
        <label htmlFor="note-content" className="font-semibold">Note</label>
        <textarea id="note-content" value={content} onChange={(event) => setContent(event.target.value)} required
          disabled={busy} rows={7} className="resize-y rounded-xl border border-slate-300 bg-white/75 p-3 outline-[#3949db]" />
        <div className="mt-4 flex flex-wrap items-center gap-3">
          {id !== null && <button type="button" onClick={remove} disabled={busy}
            className="mr-auto font-semibold text-red-700 disabled:opacity-50">Delete note</button>}
          <button type="button" onClick={onClose} disabled={busy}
            className="ml-auto rounded-xl border border-slate-400 px-5 py-3 font-semibold disabled:opacity-50">Cancel</button>
          <button type="submit" disabled={busy}
            className="rounded-xl bg-[#3949db] px-6 py-3 font-semibold text-white disabled:opacity-50">{busy ? "Please wait..." : "Save"}</button>
        </div>
      </form>}
    </dialog>
  );
}
