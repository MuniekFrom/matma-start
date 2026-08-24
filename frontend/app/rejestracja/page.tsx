"use client";

import Link from "next/link";
import { useRouter } from "next/navigation";
import { FormEvent, useEffect, useState } from "react";
import { useAuth } from "../../components/AuthContext";
import { LearningHeader } from "../../components/LearningHeader";
import { MAX_PASSWORD_LENGTH, MIN_PASSWORD_LENGTH, PASSWORD_HINT } from "../../lib/password-policy";

export default function RegisterPage() {
  const router = useRouter();
  const { user, loading, register } = useAuth();
  const [ageGroup, setAgeGroup] = useState<"under16" | "16plus" | "">("");
  const [email, setEmail] = useState("");
  const [nickname, setNickname] = useState("");
  const [password, setPassword] = useState("");
  const [gradeNumber, setGradeNumber] = useState(4);
  const [termsAccepted, setTermsAccepted] = useState(false);
  const [privacyAccepted, setPrivacyAccepted] = useState(false);
  const [submitting, setSubmitting] = useState(false);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    if (!loading && user) router.replace("/profil");
  }, [loading, user, router]);

  const submit = async (event: FormEvent) => {
    event.preventDefault();
    setSubmitting(true);
    setError(null);
    try {
      const under16 = ageGroup === "under16";
      await register({
        email: under16 ? null : email,
        guardianEmail: under16 ? email : null,
        under16,
        nickname,
        password,
        gradeNumber,
        termsAccepted,
        privacyNoticeAcknowledged: privacyAccepted,
      });
      router.replace(`/sprawdz-email?email=${encodeURIComponent(email.trim())}${under16 ? "&guardian=true" : ""}`);
    } catch (reason) {
      setError(reason instanceof Error ? reason.message : "Nie udało się utworzyć konta.");
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <main className="edu-app edu-account-page">
      <LearningHeader />
      <div className="edu-account-shell register">
        <section className="edu-account-intro">
          <span className="edu-eyebrow">Bezpłatne konto ucznia</span>
          <h1>Twój osobisty plan nauki matematyki.</h1>
          <p>Potrzebujemy tylko podstawowych danych. Osoby poniżej 16 lat aktywują konto wspólnie z rodzicem lub opiekunem.</p>
          <div className="edu-privacy-note"><span>●</span><p><strong>Minimum danych.</strong> Nie prosimy o pełne imię, adres ani dokładną datę urodzenia.</p></div>
        </section>
        <section className="edu-auth-card">
          <div className="edu-auth-heading"><span>02</span><div><small>Nowe konto</small><h2>Zacznij zapisywać postępy</h2></div></div>
          <form onSubmit={submit} className="edu-auth-form">
            <fieldset className="edu-age-choice">
              <legend>Czy masz ukończone 16 lat?</legend>
              <div>
                <label className={ageGroup === "16plus" ? "selected" : ""}><input type="radio" name="ageGroup" value="16plus" checked={ageGroup === "16plus"} onChange={() => setAgeGroup("16plus")} required /><span><b>Tak, mam 16 lat lub więcej</b><small>Samodzielnie potwierdzisz swój adres e-mail.</small></span></label>
                <label className={ageGroup === "under16" ? "selected" : ""}><input type="radio" name="ageGroup" value="under16" checked={ageGroup === "under16"} onChange={() => setAgeGroup("under16")} required /><span><b>Nie, mam mniej niż 16 lat</b><small>Poprosimy opiekuna o zatwierdzenie konta.</small></span></label>
              </div>
            </fieldset>
            {ageGroup && <label><span>{ageGroup === "under16" ? "Adres e-mail rodzica lub opiekuna" : "Twój adres e-mail"}</span><input type="email" autoComplete="email" value={email} onChange={(event) => setEmail(event.target.value)} maxLength={254} required autoFocus /><small>{ageGroup === "under16" ? "Wyślemy na ten adres link ze zgodą. Nie podawaj własnego e-maila." : "Wyślemy na ten adres link aktywacyjny."}</small></label>}
            <label><span>Nick</span><input type="text" autoComplete="username" value={nickname} onChange={(event) => setNickname(event.target.value)} minLength={3} maxLength={32} pattern="[A-Za-zĄĆĘŁŃÓŚŹŻąćęłńóśźż0-9._-]+" required /></label>
            <div className="edu-auth-form-row">
              <label><span>Hasło</span><input type="password" autoComplete="new-password" value={password} onChange={(event) => setPassword(event.target.value)} minLength={MIN_PASSWORD_LENGTH} maxLength={MAX_PASSWORD_LENGTH} required /></label>
              <label><span>Obecna klasa</span><select value={gradeNumber} onChange={(event) => setGradeNumber(Number(event.target.value))}>{Array.from({ length: 8 }, (_, index) => index + 1).map((grade) => <option key={grade} value={grade}>Klasa {grade}</option>)}</select></label>
            </div>
            <small className="edu-password-note">{PASSWORD_HINT}</small>
            <div className="edu-consent-checks">
              <label><input type="checkbox" checked={termsAccepted} onChange={(event) => setTermsAccepted(event.target.checked)} required /><span>{ageGroup === "under16" ? "Zapoznałem(-am) się z " : "Akceptuję "}<Link href="/regulamin" target="_blank">regulaminem</Link>{ageGroup === "under16" ? ". Opiekun zaakceptuje go przy aktywacji." : "."}</span></label>
              <label><input type="checkbox" checked={privacyAccepted} onChange={(event) => setPrivacyAccepted(event.target.checked)} required /><span>Zapoznałem(-am) się z <Link href="/polityka-prywatnosci" target="_blank">polityką prywatności</Link>.</span></label>
            </div>
            {error && <div className="edu-form-error" role="alert"><span>!</span><p>{error}</p></div>}
            <button type="submit" disabled={submitting || !ageGroup || !email.trim() || !nickname.trim() || password.length < MIN_PASSWORD_LENGTH || !termsAccepted || !privacyAccepted}>{submitting ? "Tworzę konto…" : ageGroup === "under16" ? "Wyślij prośbę do opiekuna" : "Utwórz konto"}<span>→</span></button>
          </form>
          <div className="edu-auth-switch edu-existing-account-help">
            <p>Masz już konto? <Link href="/logowanie">Zaloguj się</Link></p>
            <p>Konto nie zostało aktywowane? <Link href={`/sprawdz-email${email.trim() ? `?email=${encodeURIComponent(email.trim())}` : ""}`}>Wyślij link ponownie</Link></p>
          </div>
        </section>
      </div>
    </main>
  );
}
