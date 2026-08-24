"use client";

import Link from "next/link";
import { FormEvent, useState } from "react";
import { LearningHeader } from "../../components/LearningHeader";
import { api } from "../../lib/api";

export default function ForgotPasswordPage() {
  const [email, setEmail] = useState("");
  const [submitting, setSubmitting] = useState(false);
  const [message, setMessage] = useState<string | null>(null);
  const [error, setError] = useState<string | null>(null);

  const submit = async (event: FormEvent) => {
    event.preventDefault();
    setSubmitting(true); setError(null);
    try {
      const result = await api<{ message: string }>("/api/auth/password/forgot", { method: "POST", headers: { "Content-Type": "application/json" }, body: JSON.stringify({ email }) });
      setMessage(result.message);
    } catch (reason) { setError(reason instanceof Error ? reason.message : "Nie udało się wysłać wiadomości."); }
    finally { setSubmitting(false); }
  };

  return <main className="edu-app edu-account-page"><LearningHeader /><div className="edu-account-shell compact">
    <section className="edu-account-intro"><span className="edu-eyebrow">Bezpieczny powrót do konta</span><h1>Ustaw nowe hasło bez pomocy administratora.</h1><p>Link działa tylko raz i wygasa po 30 minutach. Nie informujemy, czy podany adres znajduje się w bazie.</p></section>
    <section className="edu-auth-card"><div className="edu-auth-heading"><span>01</span><div><small>Odzyskiwanie konta</small><h2>Nie pamiętam hasła</h2></div></div>
      {message ? <div className="edu-security-success"><span>✓</span><div><strong>Sprawdź skrzynkę pocztową</strong><p>{message}</p><small>Jeżeli wiadomości nie ma, sprawdź folder spam lub odczekaj minutę przed kolejną próbą.</small></div></div> : <form className="edu-auth-form" onSubmit={submit}><label><span>Adres e-mail konta lub opiekuna</span><input type="email" autoComplete="email" value={email} onChange={(event) => setEmail(event.target.value)} required autoFocus /><small>Dla konta osoby poniżej 16 lat podaj adres użyty przez rodzica lub opiekuna.</small></label>{error && <div className="edu-form-error" role="alert"><span>!</span><p>{error}</p></div>}<button type="submit" disabled={submitting || !email.trim()}>{submitting ? "Wysyłam…" : "Wyślij bezpieczny link"}<span>→</span></button></form>}
      <p className="edu-auth-switch"><Link href="/logowanie">← Wróć do logowania</Link></p>
    </section>
  </div></main>;
}
