"use client";

import Link from "next/link";
import { useSearchParams } from "next/navigation";
import { FormEvent, useState } from "react";
import { LearningHeader } from "../../components/LearningHeader";
import { api } from "../../lib/api";
import { MAX_PASSWORD_LENGTH, MIN_PASSWORD_LENGTH, PASSWORD_HINT } from "../../lib/password-policy";

export default function ResetPasswordPage() {
  const token = useSearchParams().get("token") ?? "";
  const [password, setPassword] = useState("");
  const [confirmation, setConfirmation] = useState("");
  const [submitting, setSubmitting] = useState(false);
  const [done, setDone] = useState(false);
  const [error, setError] = useState<string | null>(null);

  const submit = async (event: FormEvent) => {
    event.preventDefault(); setError(null);
    if (password !== confirmation) { setError("Hasła nie są takie same."); return; }
    setSubmitting(true);
    try { await api<{ message: string }>("/api/auth/password/reset", { method: "POST", headers: { "Content-Type": "application/json" }, body: JSON.stringify({ token, newPassword: password }) }); setDone(true); }
    catch (reason) { setError(reason instanceof Error ? reason.message : "Nie udało się zmienić hasła."); }
    finally { setSubmitting(false); }
  };

  return <main className="edu-app edu-account-page"><LearningHeader /><div className="edu-account-shell compact">
    <section className="edu-account-intro"><span className="edu-eyebrow">Nowe dane logowania</span><h1>Wybierz hasło, którego nie używasz nigdzie indziej.</h1><p>Po zmianie hasła wcześniejsze sesje zostaną zakończone. Linku nie będzie można wykorzystać ponownie.</p></section>
    <section className="edu-auth-card"><div className="edu-auth-heading"><span>02</span><div><small>Odzyskiwanie konta</small><h2>Ustaw nowe hasło</h2></div></div>
      {!token ? <div className="edu-form-error"><span>!</span><p>W linku brakuje tokenu bezpieczeństwa. Poproś o nową wiadomość.</p></div> : done ? <div className="edu-security-success"><span>✓</span><div><strong>Hasło zostało zmienione</strong><p>Możesz już zalogować się nowym hasłem.</p><Link href="/logowanie">Przejdź do logowania →</Link></div></div> : <form className="edu-auth-form" onSubmit={submit}><label><span>Nowe hasło</span><input type="password" autoComplete="new-password" minLength={MIN_PASSWORD_LENGTH} maxLength={MAX_PASSWORD_LENGTH} value={password} onChange={(event) => setPassword(event.target.value)} required autoFocus /></label><label><span>Powtórz nowe hasło</span><input type="password" autoComplete="new-password" minLength={MIN_PASSWORD_LENGTH} maxLength={MAX_PASSWORD_LENGTH} value={confirmation} onChange={(event) => setConfirmation(event.target.value)} required /></label><small className="edu-password-note">{PASSWORD_HINT}</small>{error && <div className="edu-form-error" role="alert"><span>!</span><p>{error}</p></div>}<button type="submit" disabled={submitting || password.length < MIN_PASSWORD_LENGTH || confirmation.length < MIN_PASSWORD_LENGTH}>{submitting ? "Zmieniam…" : "Zapisz nowe hasło"}<span>→</span></button></form>}
      {!done && <p className="edu-auth-switch"><Link href="/nie-pamietam-hasla">Poproś o nowy link</Link></p>}
    </section>
  </div></main>;
}
