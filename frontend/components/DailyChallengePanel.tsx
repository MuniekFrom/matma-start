"use client";

import Link from "next/link";
import { FormEvent, useCallback, useEffect, useRef, useState } from "react";
import { useAuth } from "./AuthContext";
import { MathText } from "./MathText";
import { api } from "../lib/api";
import type { DailyChallenge, DailySubmission } from "../lib/daily-challenge";
import styles from "./DailyChallengePanel.module.css";

const endpoint = "/api/progress/daily-challenge";
function dateLabel(date: string) {
  return new Intl.DateTimeFormat("pl-PL", { day: "numeric", month: "long", timeZone: "Europe/Warsaw" })
    .format(new Date(date + "T12:00:00Z"));
}

export function DailyChallengePanel() {
  const { user, loading } = useAuth();
  if (loading) return <div className="edu-state">Ładuję zadanie dnia…</div>;
  if (!user) return <section className="edu-login-required">
    <span aria-hidden="true">🔥</span><h1>Zadanie dnia</h1>
    <p>Jedno zadanie dziennie dla Twojej klasy. Zaloguj się, aby zapisywać serię na swoim koncie.</p>
    <Link href="/logowanie">Zaloguj się i zacznij →</Link>
  </section>;
  return <Challenge key={user.id + ":" + user.gradeNumber} />;
}

function Challenge() {
  const [challenge, setChallenge] = useState<DailyChallenge | null>(null);
  const [answer, setAnswer] = useState("");
  const [hintUsed, setHintUsed] = useState(false);
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [feedback, setFeedback] = useState<string | null>(null);
  const current = useRef<DailyChallenge | null>(null);
  const requestVersion = useRef(0);
  const submitting = useRef(false);

  const apply = useCallback((data: DailyChallenge) => {
    if (current.current?.date !== data.date || current.current?.task?.exerciseId !== data.task?.exerciseId) {
      setAnswer(""); setHintUsed(false); setFeedback(null);
    }
    current.current = data;
    setChallenge(data);
  }, []);

  const refresh = useCallback(async () => {
    if (submitting.current) return;
    const version = ++requestVersion.current;
    try {
      const data = await api<DailyChallenge>(endpoint, { cache: "no-store" });
      if (version !== requestVersion.current) return;
      apply(data); setError(null);
    } catch (reason) {
      if (version === requestVersion.current)
        setError(reason instanceof Error ? reason.message : "Nie udało się pobrać zadania.");
    }
  }, [apply]);

  useEffect(() => {
    const versionCounter = requestVersion;
    const initial = window.setTimeout(() => void refresh(), 0);
    const onVisible = () => { if (document.visibilityState === "visible") void refresh(); };
    // Refresh an open tab after Polish midnight, also after waking a sleeping phone.
    const timer = window.setInterval(() => {
      if (!current.current || Date.now() >= Date.parse(current.current.nextRefreshAt)) void refresh();
    }, 15_000);
    document.addEventListener("visibilitychange", onVisible);
    window.addEventListener("focus", onVisible);
    return () => {
      versionCounter.current++;
      clearTimeout(initial);
      clearInterval(timer);
      document.removeEventListener("visibilitychange", onVisible);
      window.removeEventListener("focus", onVisible);
    };
  }, [refresh]);

  async function submit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    if (!challenge?.task || challenge.completed || submitting.current || !answer.trim()) return;
    submitting.current = true;
    const version = ++requestVersion.current;
    setBusy(true); setError(null); setFeedback(null);
    try {
      const result = await api<DailySubmission>(endpoint, {
        method: "POST", headers: { "Content-Type": "application/json" },
        body: JSON.stringify({ date: challenge.date, exerciseId: challenge.task.exerciseId, answer: answer.trim(), hintUsed }),
      });
      if (version === requestVersion.current) { apply(result.challenge); setFeedback(result.message); }
    } catch (reason) {
      if (version === requestVersion.current)
        setError(reason instanceof Error ? reason.message : "Nie udało się zapisać odpowiedzi. Spróbuj ponownie.");
    } finally {
      submitting.current = false;
      if (version === requestVersion.current) setBusy(false);
    }
  }

  const week = challenge ? Array.from({ length: 7 }, (_, index) => {
    const day = new Date(challenge.date + "T12:00:00Z");
    day.setUTCDate(day.getUTCDate() - 6 + index);
    return { date: day.toISOString().slice(0, 10), label: new Intl.DateTimeFormat("pl-PL", { weekday: "short", timeZone: "UTC" }).format(day) };
  }) : [];

  return <div className={styles.page}>
    <header className={styles.hero}>
      <span className={styles.eyebrow}>MAŁY KROK. KAŻDEGO DNIA.</span>
      <h1>Twoje <em>zadanie dnia</em></h1>
      <p>Jedno zadanie, kilka minut i kolejny dzień dobrej passy.</p>
    </header>
    {error && <div className={styles.error} role="alert"><p>{error}</p>
      <button type="button" onClick={() => void refresh()} disabled={busy}>Odśwież zadanie</button>
    </div>}
    {!challenge && !error && <div className="edu-state">Dobieram zadanie dla Twojej klasy…</div>}
    {challenge?.requiresGrade && <section className={styles.card}><h2>Wybierz swoją klasę</h2>
      <p>Ustaw klasę w profilu. Dobierzemy zadanie z jej materiału.</p><Link href="/profil">Przejdź do profilu →</Link></section>}
    {challenge && !challenge.requiresGrade && <div className={styles.grid}>
      <section className={styles.card} aria-label="Dzisiejsze zadanie">
        <div className={styles.meta}><span>{dateLabel(challenge.date)}</span><span>Klasa {challenge.gradeNumber}</span></div>
        {challenge.task ? <>
          <p className={styles.lesson}>{challenge.task.lessonTitle}</p>
          <h2><MathText text={challenge.task.instruction} /></h2>
          <div className={styles.question}><MathText text={challenge.task.question} /></div>
          {challenge.completed ? <div className={styles.success} role="status">
            <span aria-hidden="true">✓</span><h3>Dzień zaliczony!</h3>
            <p>Twoja seria: <strong>{challenge.currentStreak} {challenge.currentStreak === 1 ? "dzień" : "dni"}</strong>. Następne zadanie pojawi się jutro.</p>
          </div> : <form onSubmit={submit}>
            <label className={styles.label} htmlFor="daily-answer">Twoja odpowiedź</label>
            <input id="daily-answer" className={styles.input} value={answer} onChange={event => setAnswer(event.target.value)}
              maxLength={255} required autoComplete="off" placeholder="Wpisz odpowiedź…" disabled={busy} aria-describedby="daily-answer-help" />
            <p id="daily-answer-help" className={styles.help}>Ułamek możesz zapisać jako 1/2. Jeśli zadanie wymaga jednostki, dopisz ją do wyniku.</p>
            <div className={styles.actions}>
              <button className={styles.primary} type="submit" disabled={busy || !answer.trim()}>{busy ? "Sprawdzam…" : "Sprawdź odpowiedź →"}</button>
              <button className={styles.secondary} type="button" onClick={() => setHintUsed(true)} disabled={hintUsed || busy}>Podpowiedź</button>
            </div>
          </form>}
          {hintUsed && !challenge.completed && <aside className={styles.hint}><strong>Mała wskazówka</strong><p><MathText text={challenge.task.hint} /></p></aside>}
          {feedback && !challenge.completed && <p className={styles.feedback} role="status">{feedback}</p>}
          {challenge.completed && challenge.explanation && <details className={styles.solution}><summary>Zobacz wyjaśnienie</summary><MathText text={challenge.explanation} /></details>}
        </> : <><h2>Zadanie chwilowo niedostępne</h2><p>Nie ma teraz opublikowanego zadania dla tej klasy. Spróbuj ponownie później.</p></>}
        <p className={styles.reset}>Nowe zadanie codziennie o 00:00 czasu polskiego.</p>
      </section>
      <aside className={styles.card} aria-label="Twoja seria">
        <div className={styles.flame} aria-hidden="true">🔥</div>
        <h2 className={styles.streak}><b>{challenge.currentStreak}</b> {challenge.currentStreak === 1 ? "dzień serii" : "dni serii"}</h2>
        <p className={styles.best}>Twój rekord: <strong>{challenge.bestStreak} {challenge.bestStreak === 1 ? "dzień" : "dni"}</strong></p>
        <ol className={styles.week} aria-label="Ostatnie siedem dni">{week.map(day => {
          const done = challenge.recentCompletedDates.includes(day.date);
          return <li key={day.date} className={done ? styles.done : ""} aria-label={dateLabel(day.date) + (done ? ": zaliczone" : ": niezaliczone")}
            aria-current={day.date === challenge.date ? "date" : undefined}><span>{done ? "✓" : "·"}</span><small>{day.label}</small></li>;
        })}</ol>
        <p>{challenge.completed ? "Świetnie! Na dziś gotowe. Wróć jutro, aby przedłużyć serię." : challenge.currentStreak > 0 ? "Rozwiąż dzisiejsze zadanie, aby przedłużyć serię." : "Rozwiąż zadanie i rozpocznij swoją serię."}</p>
        <div className={styles.rules}><strong>Jak działa seria?</strong>
          <p>Poprawna odpowiedź = jeden zaliczony dzień. Dwa dni z rzędu = seria 2. Błędną odpowiedź możesz poprawić.</p>
          <p>Opuszczenie dnia przerywa serię, ale Twój rekord zostaje. Zmiana klasy nie daje dodatkowego zaliczenia tego samego dnia.</p>
        </div>
        <Link className={styles.more} href="/dzisiaj">Masz ochotę na więcej? Plan na dziś →</Link>
      </aside>
    </div>}
  </div>;
}
