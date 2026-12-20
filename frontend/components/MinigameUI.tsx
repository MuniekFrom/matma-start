"use client";

import { useState, type ReactNode } from "react";
import Link from "next/link";
import { api } from "../lib/api";
import { useAuth } from "./AuthContext";

export function Stage({ title, intro, children }: { title: string; intro: string; children: ReactNode }) {
  return <section className="edu-number-builder edu-minigame-stage" aria-label={title}><h2>{title}</h2><p>{intro}</p>{children}</section>;
}

export function MinigameCompletion({ id, answers, onAgain }: { id: string; answers: string[]; onAgain: () => void }) {
  const { user } = useAuth();
  const [state, setState] = useState<"ready" | "saving" | "saved">("ready");
  const [error, setError] = useState("");
  async function save() {
    if (!user) { setState("saved"); return; }
    setState("saving");
    setError("");
    try {
      await api("/api/minigames/" + id + "/complete", { method: "POST", headers: { "Content-Type": "application/json" }, body: JSON.stringify({ answers }) });
      setState("saved");
    } catch {
      setError("Nie udało się zapisać medalu. Spróbuj ponownie.");
      setState("ready");
    }
  }
  if (state === "saved") return <div className="edu-tens-ones-feedback success" role="status"><strong>Minigra ukończona! ★</strong><p>{user ? "Ukończenie zapisane w Twojej kolekcji medali." : "Zaloguj się i zagraj ponownie, aby zapisać medal."}</p><button onClick={onAgain}>Zagraj ponownie</button> <Link href="/medale">Medale →</Link></div>;
  return <div className="edu-game-completion"><p>Wszystkie etapy ukończone.</p><button className="edu-button edu-button-primary" disabled={state === "saving"} onClick={save}>{state === "saving" ? "Zapisuję…" : user ? "Zapisz ukończenie i sprawdź medal ★" : "Zakończ grę"}</button>{error && <p role="alert">{error}</p>}</div>;
}
