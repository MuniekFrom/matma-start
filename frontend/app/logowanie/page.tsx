"use client";

import Link from "next/link";
import { useRouter } from "next/navigation";
import { FormEvent, useEffect, useState } from "react";
import { useAuth } from "../../components/AuthContext";
import { LearningHeader } from "../../components/LearningHeader";

export default function LoginPage() {
  const router = useRouter();
  const { user, loading, login, verifyAdminCode } = useAuth();
  const [identifier, setIdentifier] = useState("");
  const [password, setPassword] = useState("");
  const [submitting, setSubmitting] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [challengeId, setChallengeId] = useState<string | null>(null);
  const [maskedEmail, setMaskedEmail] = useState<string | null>(null);
  const [adminCode, setAdminCode] = useState("");

  useEffect(() => {
    if (!loading && user) router.replace("/profil");
  }, [loading, user, router]);

  const submit = async (event: FormEvent) => {
    event.preventDefault();
    setSubmitting(true);
    setError(null);
    try {
      const result = await login(identifier, password);
      if (result.requiresAdminCode) {
        setChallengeId(result.challengeId);
        setMaskedEmail(result.maskedEmail);
        setPassword("");
        return;
      }
      router.replace("/profil");
    } catch (reason) {
      setError(reason instanceof Error ? reason.message : "Nie udało się zalogować.");
    } finally {
      setSubmitting(false);
    }
  };

  const submitAdminCode = async (event: FormEvent) => {
    event.preventDefault();
    if (!challengeId) return;
    setSubmitting(true);
    setError(null);
    try {
      await verifyAdminCode(challengeId, adminCode);
      router.replace("/profil");
    } catch (reason) {
      setError(reason instanceof Error ? reason.message : "Nie udało się potwierdzić kodu.");
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <main className="edu-app edu-account-page">
      <LearningHeader />
      <div className="edu-account-shell">
        <section className="edu-account-intro">
          <span className="edu-eyebrow">Twoja nauka w jednym miejscu</span>
          <h1>Wróć dokładnie tam, gdzie skończyłeś.</h1>
          <p>Po zalogowaniu zapiszemy ukończone lekcje, próby w ćwiczeniach, najlepsze wyniki i zdobyte medale.</p>
          <ul><li><span>✓</span> Historia rozwiązywanych zadań</li><li><span>✓</span> Tematy wymagające powtórki</li><li><span>✓</span> Wyniki i medale z testów</li></ul>
        </section>
        <section className="edu-auth-card">
          <div className="edu-auth-heading"><span>{challengeId ? "02" : "01"}</span><div><small>{challengeId ? "Ochrona administratora" : "Logowanie ucznia"}</small><h2>{challengeId ? "Potwierdź logowanie" : "Dobrze Cię widzieć"}</h2></div></div>
          {!challengeId ? <form onSubmit={submit} className="edu-auth-form">
            <label><span>E-mail lub nick</span><input type="text" autoComplete="username" value={identifier} onChange={(event) => setIdentifier(event.target.value)} required autoFocus /></label>
            <label><span>Hasło</span><input type="password" autoComplete="current-password" value={password} onChange={(event) => setPassword(event.target.value)} required /></label>
            <div className="edu-auth-help-links">
              <Link href="/sprawdz-email">Wyślij ponownie link aktywacyjny</Link>
              <Link href="/nie-pamietam-hasla">Nie pamiętam hasła</Link>
            </div>
            {error && <div className="edu-form-error" role="alert"><span>!</span><p>{error}</p></div>}
            <button type="submit" disabled={submitting || !identifier.trim() || !password}>{submitting ? "Loguję…" : "Zaloguj się"}<span>→</span></button>
          </form> : <form onSubmit={submitAdminCode} className="edu-auth-form edu-admin-code-form">
            <div className="edu-security-explanation"><span>✉</span><p>Wysłaliśmy sześciocyfrowy kod na adres <strong>{maskedEmail}</strong>. Kod jest ważny przez 10 minut.</p></div>
            <label><span>Jednorazowy kod</span><input className="edu-code-input" type="text" inputMode="numeric" autoComplete="one-time-code" value={adminCode} onChange={(event) => setAdminCode(event.target.value.replace(/\D/g, "").slice(0, 6))} minLength={6} maxLength={6} required autoFocus /></label>
            {error && <div className="edu-form-error" role="alert"><span>!</span><p>{error}</p></div>}
            <button type="submit" disabled={submitting || adminCode.length !== 6}>{submitting ? "Sprawdzam…" : "Potwierdź i zaloguj"}<span>→</span></button>
            <button className="edu-auth-secondary-button" type="button" onClick={() => { setChallengeId(null); setAdminCode(""); setError(null); }}>Wróć do logowania hasłem</button>
          </form>}
          <p className="edu-auth-switch">Nie masz jeszcze konta? <Link href="/rejestracja">Utwórz je bezpłatnie</Link></p>
        </section>
      </div>
    </main>
  );
}
