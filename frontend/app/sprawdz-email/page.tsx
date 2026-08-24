"use client";

import Link from "next/link";
import { useSearchParams } from "next/navigation";
import { useEffect, useState } from "react";
import { LearningHeader } from "../../components/LearningHeader";
import { api } from "../../lib/api";

export default function CheckEmailPage() {
  const emailFromRegistration = useSearchParams().get("email")?.trim() ?? "";
  const guardianFlow = useSearchParams().get("guardian") === "true";
  const [email, setEmail] = useState(emailFromRegistration);
  const [sending, setSending] = useState(false);
  const [message, setMessage] = useState<string | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [mailStatus, setMailStatus] = useState<{ deliveryEnabled: boolean; localPreviewEnabled: boolean } | null>(null);

  useEffect(() => {
    api<{ deliveryEnabled: boolean; localPreviewEnabled: boolean }>("/api/auth/mail-status")
      .then(setMailStatus)
      .catch(() => setMailStatus({ deliveryEnabled: false, localPreviewEnabled: false }));
  }, []);

  const resend = async () => {
    setSending(true);
    setError(null);
    setMessage(null);
    try {
      const result = await api<{ message: string }>("/api/auth/verification/resend", {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({ email }),
      });
      setMessage(mailStatus?.deliveryEnabled
        ? result.message
        : "Nowy link aktywacyjny pojawił się w konsoli backendu.");
    } catch (reason) {
      setError(reason instanceof Error ? reason.message : "Nie udało się przygotować nowego linku.");
    } finally {
      setSending(false);
    }
  };

  const checkingMail = mailStatus === null;
  const localPreview = mailStatus?.deliveryEnabled === false;
  const returningForActivation = !emailFromRegistration;

  return (
    <main className="edu-app edu-account-page">
      <LearningHeader />
      <section className="edu-email-check-card">
        <span className="edu-mail-symbol">✉</span>
        <small>{returningForActivation ? "Aktywacja istniejącego konta" : guardianFlow ? "Zgoda rodzica lub opiekuna" : "Ostatni krok rejestracji"}</small>
        <h1>{checkingMail ? "Sprawdzam konfigurację poczty…" : returningForActivation ? "Wyślij nowy link aktywacyjny" : guardianFlow ? "Poproś opiekuna o sprawdzenie poczty" : localPreview ? "Aktywuj konto z linku" : "Sprawdź swoją pocztę"}</h1>
        {!checkingMail && (
          <p>{returningForActivation
            ? "Wpisz adres użyty podczas rejestracji. Ze względów bezpieczeństwa odpowiedź nie ujawni, czy konto istnieje."
            : localPreview
            ? <>Wysyłka e-mail jest wyłączona w tym uruchomieniu. Link dla <strong>{email || "podanego adresu e-mail"}</strong> znajdziesz w konsoli backendu. Jest ważny przez 24 godziny.</>
            : guardianFlow
            ? <>Wysłaliśmy wiadomość na adres opiekuna <strong>{email || "podany podczas rejestracji"}</strong>. Konto zacznie działać dopiero po przeczytaniu informacji i zatwierdzeniu zgody.</>
            : <>Wysłaliśmy jednorazowy link aktywacyjny na <strong>{email || "podany adres e-mail"}</strong>. Link jest ważny przez 24 godziny.</>}
          </p>
        )}
        {!checkingMail && (
          <div className="edu-security-steps">
            {localPreview ? <>
              <span>1<b>Otwórz konsolę backendu</b></span>
              <span>2<b>Znajdź „LOKALNY PODGLĄD POCZTY”</b></span>
              <span>3<b>Otwórz link i zaloguj się</b></span>
            </> : <>
              <span>1<b>Otwórz wiadomość od Matma Start</b></span>
              <span>2<b>{guardianFlow ? "Opiekun czyta informacje i wyraża zgodę" : "Kliknij bezpieczny link"}</b></span>
              <span>3<b>{guardianFlow ? "Uczeń loguje się swoim nickiem" : "Zaloguj się na konto"}</b></span>
            </>}
          </div>
        )}
        <form className="edu-resend-verification-form" onSubmit={(event) => { event.preventDefault(); void resend(); }}>
          <label>
            <span>Adres e-mail konta lub opiekuna</span>
            <input type="email" autoComplete="email" value={email} onChange={(event) => setEmail(event.target.value)} maxLength={254} required />
          </label>
          <button type="submit" disabled={checkingMail || sending || !email.trim()}>
            {sending ? "Wysyłam…" : localPreview ? "Wygeneruj nowy link" : "Wyślij link aktywacyjny"}
          </button>
        </form>
        {message && <div className="edu-security-inline-message">✓ {message}</div>}
        {error && <div className="edu-form-error"><span>!</span><p>{error}</p></div>}
        <Link href="/logowanie">Przejdź do logowania</Link>
        {returningForActivation && <small>Dla konta ucznia poniżej 16 lat reset hasła nie zastępuje zgody opiekuna — konto zostanie aktywowane dopiero po użyciu linku zgody.</small>}
        {localPreview && <small>Aby otrzymywać prawdziwe wiadomości, skonfiguruj SMTP i uruchom ponownie backend.</small>}
      </section>
    </main>
  );
}
