"use client";

import Link from "next/link";
import { CSSProperties, useEffect, useState } from "react";
import { useAuth } from "../../components/AuthContext";
import { LearningHeader } from "../../components/LearningHeader";
import { api, PointSummary } from "../../lib/api";

const SOURCE_ICONS: Record<string, string> = {
  EXERCISE_CORRECT: "✓", LESSON_COMPLETED: "▤", TEST_COMPLETED: "◎", TEST_MEDAL: "★",
  DAILY_STUDY: "◆", STREAK_MILESTONE: "↗", MISTAKE_CORRECTED: "↻",
};

function formatDate(value: string) {
  return new Intl.DateTimeFormat("pl-PL", { day: "numeric", month: "long", year: "numeric", hour: "2-digit", minute: "2-digit" }).format(new Date(value));
}

export default function PointsPage() {
  const { user, loading: authLoading } = useAuth();
  const [summary, setSummary] = useState<PointSummary | null>(null);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    if (!user) return;
    api<PointSummary>("/api/points").then(setSummary).catch((reason) => setError(reason instanceof Error ? reason.message : "Nie udało się pobrać punktów."));
  }, [user]);

  if (authLoading) return <main className="edu-app edu-points-page"><LearningHeader /><div className="edu-state">Liczymy Twoje punkty…</div></main>;
  if (!user) return <main className="edu-app edu-points-page"><LearningHeader /><section className="edu-login-required"><span>◆</span><h1>Zaloguj się, aby zbierać punkty</h1><p>Punkty są naliczane na serwerze za prawdziwą naukę i zapisują się na Twoim koncie.</p><Link href="/logowanie">Przejdź do logowania →</Link></section></main>;

  const progressStyle = { "--point-progress": `${summary?.levelProgressPercent ?? 0}%` } as CSSProperties;

  return (
    <main className="edu-app edu-points-page">
      <LearningHeader />
      <section className="edu-points-hero"><div className="edu-container edu-points-hero-inner">
        <div className="edu-points-hero-copy"><span>Twój rozwój</span><h1>Punkty za <em>prawdziwą naukę.</em></h1><p>Każdy punkt pochodzi ze sprawdzonej odpowiedzi lub ukończonej aktywności. Wyniku nie da się dopisać w przeglądarce.</p></div>
        <aside className="edu-level-card"><div className="edu-level-badge"><small>Poziom</small><strong>{summary?.level ?? 1}</strong></div><div><small>{summary?.levelTitle ?? "Odkrywca liczb"}</small><strong>{summary?.totalPoints ?? 0} punktów</strong><div className="edu-level-progress" style={progressStyle}><span /></div><p>{summary?.pointsToNextLevel ?? 0} pkt do kolejnego poziomu</p></div></aside>
      </div></section>

      <div className="edu-container edu-points-content">
        {error && <div className="edu-form-error"><span>!</span><p>{error}</p></div>}
        {!summary && !error && <div className="edu-state">Pobieram historię punktów…</div>}
        {summary && <>
          <section className="edu-point-sources">
            <div className="edu-points-section-heading"><div><small>Skąd masz punkty</small><h2>Twoja praca w liczbach</h2></div><p>Punkty za tę samą czynność są przyznawane tylko raz.</p></div>
            <div className="edu-point-source-grid">
              {summary.sources.map((source) => <article key={source.type}><span>{SOURCE_ICONS[source.type] ?? "+"}</span><div><small>{source.label}</small><strong>{source.points} pkt</strong></div></article>)}
              {summary.sources.length === 0 && <div className="edu-points-empty"><span>◇</span><div><strong>Tu pojawią się pierwsze punkty</strong><p>Rozwiąż zadanie, ukończ lekcję albo popraw błąd.</p></div></div>}
            </div>
          </section>
          <section className="edu-point-history">
            <div className="edu-points-section-heading"><div><small>Dziennik aktywności</small><h2>Historia zdobywania punktów</h2></div><span>Ostatnie {summary.history.length} zdarzeń</span></div>
            {summary.history.length ? <div className="edu-point-timeline">{summary.history.map((event) => <article key={event.id}><span className={`type-${event.type.toLowerCase()}`}>{SOURCE_ICONS[event.type] ?? "+"}</span><div><small>{event.sourceLabel}</small><strong>{event.title}</strong><p>{event.description}</p><time dateTime={event.earnedAt}>{formatDate(event.earnedAt)}</time></div><b>+{event.points} pkt</b></article>)}</div> : <div className="edu-points-empty"><span>◎</span><div><strong>Historia jest jeszcze pusta</strong><p>Zacznij od planu na dziś. Pierwsza poprawna odpowiedź pojawi się tutaj automatycznie.</p><Link href="/dzisiaj">Otwórz plan na dziś →</Link></div></div>}
          </section>
          <section className="edu-points-security"><span>✓</span><div><strong>Punkty są chronione po stronie backendu</strong><p>React tylko je wyświetla. Serwer sprawdza odpowiedzi, wykrywa powtórzenia i zapisuje każde przyznanie w historii.</p></div></section>
        </>}
      </div>
    </main>
  );
}
