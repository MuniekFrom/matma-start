"use client";

import Link from "next/link";
import { useSearchParams } from "next/navigation";
import { FormEvent, useState } from "react";
import { LearningHeader } from "../../components/LearningHeader";
import { api } from "../../lib/api";

export default function GuardianConsentPage() {
  const token = useSearchParams().get("token") ?? "";
  const [guardianConfirmed, setGuardianConfirmed] = useState(false);
  const [termsAccepted, setTermsAccepted] = useState(false);
  const [privacyAccepted, setPrivacyAccepted] = useState(false);
  const [status, setStatus] = useState<"ready" | "sending" | "success" | "error">(token ? "ready" : "error");
  const [message, setMessage] = useState(token ? "" : "W linku brakuje tokenu bezpieczeństwa.");

  const submit = async (event: FormEvent) => {
    event.preventDefault();
    setStatus("sending");
    setMessage("");
    try {
      const result = await api<{ message: string }>("/api/auth/guardian-consent", {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({ token, guardianConfirmed, termsAccepted, privacyNoticeAcknowledged: privacyAccepted }),
      });
      setStatus("success");
      setMessage(result.message);
    } catch (reason) {
      setStatus("error");
      setMessage(reason instanceof Error ? reason.message : "Nie udało się zatwierdzić konta.");
    }
  };

  if (status === "success") {
    return <main className="edu-app edu-account-page"><LearningHeader /><section className="edu-verification-result is-success"><span>✓</span><small>Zgoda opiekuna</small><h1>Konto ucznia jest aktywne</h1><p>{message} Uczeń może teraz zalogować się swoim nickiem i hasłem.</p><Link href="/logowanie">Przejdź do logowania →</Link></section></main>;
  }

  return <main className="edu-app edu-account-page"><LearningHeader /><section className="edu-guardian-consent-card">
    <span className="edu-mail-symbol">✓</span>
    <small>Zatwierdzenie przez rodzica lub opiekuna</small>
    <h1>Sprawdź zasady konta ucznia</h1>
    <p>Matma Start zapisuje nick, klasę, postępy w nauce oraz wyniki ćwiczeń. Konto nie tworzy publicznego profilu i nie wymaga imienia ani dokładnej daty urodzenia.</p>
    <div className="edu-guardian-data-summary"><strong>Co zatwierdzasz?</strong><ul><li>utworzenie prywatnego konta ucznia,</li><li>zapisywanie postępów, wyników, punktów i medali,</li><li>użycie Twojego adresu do bezpieczeństwa i odzyskiwania konta.</li></ul></div>
    <form onSubmit={submit}>
      <div className="edu-consent-checks">
        <label><input type="checkbox" checked={guardianConfirmed} onChange={(event) => setGuardianConfirmed(event.target.checked)} required /><span>Potwierdzam, że jestem rodzicem lub opiekunem prawnym ucznia i zgadzam się na utworzenie konta.</span></label>
        <label><input type="checkbox" checked={termsAccepted} onChange={(event) => setTermsAccepted(event.target.checked)} required /><span>Akceptuję <Link href="/regulamin" target="_blank">regulamin Matma Start</Link>.</span></label>
        <label><input type="checkbox" checked={privacyAccepted} onChange={(event) => setPrivacyAccepted(event.target.checked)} required /><span>Zapoznałem(-am) się z <Link href="/polityka-prywatnosci" target="_blank">polityką prywatności</Link>.</span></label>
      </div>
      {status === "error" && <div className="edu-form-error" role="alert"><span>!</span><p>{message}</p></div>}
      <button type="submit" disabled={!token || status === "sending" || !guardianConfirmed || !termsAccepted || !privacyAccepted}>{status === "sending" ? "Zatwierdzam…" : "Zatwierdź i aktywuj konto"}<span>→</span></button>
    </form>
    <small>Jeżeli nie rozpoznajesz tej rejestracji, zamknij stronę — konto nie zostanie aktywowane.</small>
  </section></main>;
}
