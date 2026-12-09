"use client";

import { Suspense, use, useEffect, useState, type FormEvent } from "react";
import Link from "next/link";
import { useRouter } from "next/navigation";
import { onAuthStateChanged } from "firebase/auth";
import { auth } from "../../../lib/firebase";

type Note = { title: string; content: string };

export default function NotePage({ params }: { params: Promise<{ id: string }> }) {
  return (
    <Suspense fallback={<p>Loading note...</p>}>
      <NoteEditor params={params} />
    </Suspense>
  );
}

function NoteEditor({ params }: { params: Promise<{ id: string }> }) {
  const { id } = use(params);
  const router = useRouter();
  const [note, setNote] = useState<Note | null>(null);
  const [title, setTitle] = useState("");
  const [content, setContent] = useState("");
  const [saving, setSaving] = useState(false);
  const [deleting, setDeleting] = useState(false);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");

  useEffect(() => {
    let active = true;
    let currentRequest: AbortController | undefined;
    const unsubscribe = onAuthStateChanged(auth, (user) => {
      currentRequest?.abort();
      setNote(null);
      setError("");
      if (!user) {
        setLoading(false);
        setError("Please sign in to view this note.");
        return;
      }

      setLoading(true);
      const request = new AbortController();
      currentRequest = request;
      async function loadNote() {
        try {
          const token = await user!.getIdToken();
          const response = await fetch(`http://localhost:3000/notes/${encodeURIComponent(id)}`, {
            headers: { Authorization: `Bearer ${token}` },
            signal: request.signal,
          });
          if (!response.ok) throw new Error("Note request failed");
          const result: Note = await response.json();
          if (active && !request.signal.aborted) {
            setNote(result);
            setTitle(result.title);
            setContent(result.content);
          }
        } catch {
          if (active && !request.signal.aborted) setError("Couldn't load the note. Try again.");
        } finally {
          if (active && !request.signal.aborted) setLoading(false);
        }
      }
      void loadNote();
    });
    return () => {
      active = false;
      currentRequest?.abort();
      unsubscribe();
    };
  }, [id]);

  async function saveNote(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    if (!title.trim() || !content.trim()) {
      setError("Title and content cannot be empty.");
      return;
    }
    setError("");
    setSaving(true);
    try {
      const user = auth.currentUser;
      if (!user) throw new Error("Not signed in");
      const token = await user.getIdToken();
      const response = await fetch(`http://localhost:3000/notes/${encodeURIComponent(id)}`, {
        method: "PATCH",
        headers: { Authorization: `Bearer ${token}`, "Content-Type": "application/json" },
        body: JSON.stringify({ title, content }),
      });
      if (!response.ok) throw new Error("Save failed");
      router.push("/");
    } catch {
      setError("Couldn't save the note. Try again.");
    } finally {
      setSaving(false);
    }
  }

  async function deleteNote() {
    if (!window.confirm("Delete this note?")) return;
    setError("");
    setDeleting(true);
    try {
      const user = auth.currentUser;
      if (!user) throw new Error("Not signed in");
      const token = await user.getIdToken();
      const response = await fetch(`http://localhost:3000/notes/${encodeURIComponent(id)}`, {
        method: "DELETE",
        headers: { Authorization: `Bearer ${token}` },
      });
      if (!response.ok) throw new Error("Delete failed");
      router.push("/");
    } catch {
      setError("Delete failed.");
    } finally {
      setDeleting(false);
    }
  }

  return (
    <main className="mx-auto flex min-h-screen max-w-2xl flex-col gap-4 p-6">
      <Link href="/" className="underline">Back to notes</Link>
      {loading && <p>Loading note...</p>}
      {error && <p role="alert" className="text-red-600">{error}</p>}
      {note && (
        <form onSubmit={saveNote} className="flex flex-col gap-4">
          <label htmlFor="title">Title</label>
          <input id="title" value={title} onChange={(event) => setTitle(event.target.value)} required className="rounded border p-2" />
          <label htmlFor="content">Content</label>
          <textarea id="content" value={content} onChange={(event) => setContent(event.target.value)} required rows={12} className="rounded border p-2" />
          <button type="submit" disabled={saving || deleting} className="rounded border p-2 disabled:opacity-50">
            {saving ? "Saving..." : "Save"}
          </button>
          <button type="button" onClick={deleteNote} disabled={saving || deleting} className="rounded border p-2 disabled:opacity-50">
            {deleting ? "Deleting..." : "Delete"}
          </button>
        </form>
      )}
    </main>
  );
}
