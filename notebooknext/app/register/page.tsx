"use client";

import { useState, type FormEvent } from "react";
import Link from "next/link";
import { useRouter } from "next/navigation";
import { FirebaseError } from "firebase/app";
import { createUserWithEmailAndPassword, signOut } from "firebase/auth";
import { auth } from "../../lib/firebase";

export default function RegisterPage() {
  const router = useRouter();
  const [email, setEmail] = useState("");
  const [password, setPassword] = useState("");
  const [confirmation, setConfirmation] = useState("");
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState("");

  async function handleRegister(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    setError("");

    if (!email.trim() || !password || !confirmation) {
      setError("Please fill in all fields.");
      return;
    }
    if (password.length < 6) {
      setError("Password must be at least 6 characters.");
      return;
    }
    if (password !== confirmation) {
      setError("Passwords do not match.");
      return;
    }

    setLoading(true);
    try {
      await createUserWithEmailAndPassword(auth, email, password);
    } catch (error) {
      setError(error instanceof FirebaseError && error.code === "auth/email-already-in-use"
        ? "Email already in use."
        : error instanceof Error ? error.message : "Couldn't create account.");
      setLoading(false);
      return;
    }

    try {
      await signOut(auth);
      router.push("/");
    } catch {
      setError("Account created, but couldn't sign out.");
    } finally {
      setLoading(false);
    }
  }

  return (
    <main className="flex min-h-screen items-center justify-center p-6">
      <form onSubmit={handleRegister} className="flex w-full max-w-sm flex-col gap-4">
        <h1 className="text-2xl font-semibold">Create account</h1>
        <label htmlFor="email">Email</label>
        <input id="email" type="email" value={email} onChange={(event) => setEmail(event.target.value)}
          autoComplete="email" required className="rounded border p-2" />
        <label htmlFor="password">Password</label>
        <input id="password" type="password" value={password} onChange={(event) => setPassword(event.target.value)}
          autoComplete="new-password" required className="rounded border p-2" />
        <label htmlFor="confirmation">Confirm password</label>
        <input id="confirmation" type="password" value={confirmation} onChange={(event) => setConfirmation(event.target.value)}
          autoComplete="new-password" required className="rounded border p-2" />
        <p>Password must be at least 6 characters.</p>
        {error && <p role="alert" className="text-red-600">{error}</p>}
        <button type="submit" disabled={loading} className="rounded border p-2 disabled:opacity-50">
          {loading ? "Creating account..." : "Create account"}
        </button>
        {!loading && <Link href="/" className="text-center underline">Return to login</Link>}
      </form>
    </main>
  );
}
