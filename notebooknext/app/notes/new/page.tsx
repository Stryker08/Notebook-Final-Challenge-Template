"use client";

import { useState, type FormEvent } from "react";
import Link from "next/link";
import { useRouter } from "next/navigation";
import { auth } from "../../../lib/firebase";

export default function NewNotePage() {
  const router = useRouter();
  const [title, setTitle] = useState("");
  const [content, setContent] = useState("");
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState("");

  async function createNote(event: FormEvent<HTMLFormElement>) {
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
      const response = await fetch("http://localhost:3000/notes", {
        method: "POST",
        headers: { Authorization: `Bearer ${token}`, "Content-Type": "application/json" },
        body: JSON.stringify({ title, content }),
      });
      if (!response.ok) throw new Error("Create failed");
      router.push("/");
    } catch {
      setError("Couldn't create the note. Try again.");
    } finally {
      setSaving(false);
    }
  }

  return (
    <main className="mx-auto flex min-h-screen max-w-2xl flex-col gap-4 p-6">
      <Link href="/" className="underline" onClick={() => {
        setTitle("");
        setContent("");
        setError("");
      }}>Back to notes</Link>
      <h1 className="text-2xl font-semibold">Create note</h1>
      <form onSubmit={createNote} className="flex flex-col gap-4">
        <label htmlFor="title">Title</label>
        <input id="title" value={title} onChange={(event) => setTitle(event.target.value)} required className="rounded border p-2" />
        <label htmlFor="content">Content</label>
        <textarea id="content" value={content} onChange={(event) => setContent(event.target.value)} required rows={12} className="rounded border p-2" />
        {error && <p role="alert" className="text-red-600">{error}</p>}
        <button type="submit" disabled={saving} className="rounded border p-2 disabled:opacity-50">
          {saving ? "Saving..." : "Save"}
        </button>
      </form>
    </main>
  );
}
