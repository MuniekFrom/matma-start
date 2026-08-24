"use client";

import Link from "next/link";
import { useSearchParams } from "next/navigation";
import { useEffect, useRef, useState } from "react";
import { LearningHeader } from "../../components/LearningHeader";
import { api } from "../../lib/api";

export default function VerifyEmailPage() {
  const token = useSearchParams().get("token") ?? "";
  const started = useRef(false);
  const [status, setStatus] = useState<"loading" | "success" | "error">(token ? "loading" : "error");
  const [message, setMessage] = useState(token ? "Potwierdzamy adres e-mail…" : "W linku brakuje tokenu bezpieczeństwa.");

  useEffect(() => {
    if (started.current) return; started.current = true;
    if (!token) return;
    api<{ message: string }>("/api/auth/verify-email", { method: "POST", headers: { "Content-Type": "application/json" }, body: JSON.stringify({ token }) }).then((result) => { setStatus("success"); setMessage(result.message); }).catch((reason) => { setStatus("error"); setMessage(reason instanceof Error ? reason.message : "Nie udało się potwierdzić adresu e-mail."); });
  }, [token]);

  return <main className="edu-app edu-account-page"><LearningHeader /><section className={`edu-verification-result is-${status}`}><span>{status === "loading" ? "…" : status === "success" ? "✓" : "!"}</span><small>Weryfikacja konta</small><h1>{status === "loading" ? "Jeszcze chwila" : status === "success" ? "Adres potwierdzony" : "Link nie zadziałał"}</h1><p>{message}</p>{status === "success" ? <Link href="/logowanie">Zaloguj się →</Link> : status === "error" ? <Link href="/sprawdz-email">Poproś o nowy link →</Link> : null}</section></main>;
}
