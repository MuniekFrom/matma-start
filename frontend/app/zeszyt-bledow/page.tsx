"use client";

import Link from "next/link";
import { useSearchParams } from "next/navigation";
import { useEffect, useMemo, useState } from "react";
import { LearningHeader } from "../../components/LearningHeader";
import { MathText } from "../../components/MathText";
import { SolutionSteps } from "../../components/SolutionSteps";
import { useAuth } from "../../components/AuthContext";
import { api, MistakeNotebook, MistakeNotebookEntry } from "../../lib/api";

type NotebookStatus = "ACTIVE" | "RESOLVED" | "ALL";

const SOURCE_LABELS: Record<MistakeNotebookEntry["source"], string> = {
  PRACTICE: "Ćwiczenia",
  FINAL_TEST: "Test działu",
  DIAGNOSTIC: "Diagnoza",
};

const DIFFICULTY_LABELS: Record<MistakeNotebookEntry["difficulty"], string> = {
  EASY: "Podstawa",
  MEDIUM: "Trening",
  HARD: "Wyzwanie",
};

function formatDate(value: string) {
  return new Intl.DateTimeFormat("pl-PL", { day: "numeric", month: "long", year: "numeric" })
    .format(new Date(value));
}

export default function MistakeNotebookPage() {
  const searchParams = useSearchParams();
  const { user, loading } = useAuth();
  const [notebook, setNotebook] = useState<MistakeNotebook | null>(null);
  const [status, setStatus] = useState<NotebookStatus>(searchParams.get("widok") === "opanowane" ? "RESOLVED" : "ACTIVE");
  const [gradeNumber, setGradeNumber] = useState<number | "ALL">("ALL");
  const [query, setQuery] = useState("");
  const [fetching, setFetching] = useState(true);
  const [refreshVersion, setRefreshVersion] = useState(0);
  const [changingId, setChangingId] = useState<number | null>(null);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    if (!user) return;
    let active = true;
    const gradeQuery = gradeNumber === "ALL" ? "" : `&gradeNumber=${gradeNumber}`;
    api<MistakeNotebook>(`/api/mistake-notebook?status=${status}${gradeQuery}`)
      .then((data) => {
        if (active) setNotebook(data);
      })
      .catch((reason) => {
        if (active) setError(reason instanceof Error ? reason.message : "Nie udało się otworzyć zeszytu błędów.");
      })
      .finally(() => {
        if (active) setFetching(false);
      });
    return () => {
      active = false;
    };
  }, [user, status, gradeNumber, refreshVersion]);

  const visibleEntries = useMemo(() => {
    const normalized = query.trim().toLocaleLowerCase("pl-PL");
    if (!normalized) return notebook?.entries ?? [];
    return notebook?.entries.filter((entry) =>
      `${entry.topicTitle} ${entry.lessonTitle ?? ""} ${entry.question}`
        .toLocaleLowerCase("pl-PL")
        .includes(normalized),
    ) ?? [];
  }, [notebook, query]);

  const changeStatus = (nextStatus: NotebookStatus) => {
    if (nextStatus === status) return;
    setFetching(true);
    setError(null);
    setStatus(nextStatus);
  };

  const changeGrade = (value: string) => {
    const nextGrade = value === "ALL" ? "ALL" : Number(value);
    if (nextGrade === gradeNumber) return;
    setFetching(true);
    setError(null);
    setGradeNumber(nextGrade);
  };

  const updateEntry = async (entry: MistakeNotebookEntry) => {
    setChangingId(entry.id);
    setError(null);
    try {
      await api<void>(`/api/mistake-notebook/${entry.id}/${entry.resolved ? "reopen" : "resolve"}`, {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: entry.resolved ? undefined : JSON.stringify({}),
      });
      setFetching(true);
      setRefreshVersion((current) => current + 1);
    } catch (reason) {
      setError(reason instanceof Error ? reason.message : "Nie udało się zmienić statusu wpisu.");
    } finally {
      setChangingId(null);
    }
  };

  if (loading) {
    return <main className="edu-app"><LearningHeader /><div className="edu-state">Otwieram Twój zeszyt błędów…</div></main>;
  }

  if (!user) {
    return <main className="edu-app edu-mistake-page"><LearningHeader /><section className="edu-login-required"><span>↺</span><h1>Zaloguj się, aby prowadzić zeszyt błędów</h1><p>Pomyłki i opanowane powtórki są prywatne i zapisują się na koncie ucznia.</p><Link href="/logowanie">Zaloguj się i ucz na błędach →</Link></section></main>;
  }

  return (
    <main className="edu-app edu-mistake-page">
      <LearningHeader />
      <section className="edu-mistake-hero">
        <div className="edu-container edu-mistake-hero-inner">
          <div className="edu-mistake-hero-copy">
            <span>Zeszyt błędów · prywatny dla ucznia</span>
            <h1>Każdy błąd może stać się <em>opanowaną umiejętnością.</em></h1>
            <p>Nie chowamy pomyłek pod czerwonym komunikatem. Wracamy do kroku, który sprawił trudność, analizujemy rozwiązanie i od razu próbujemy podobnego zadania.</p>
          </div>
          <div className="edu-mistake-hero-stats">
            <article><small>Do przećwiczenia</small><strong>{notebook?.activeCount ?? 0}</strong><span>aktywnych wpisów</span></article>
            <article><small>Już opanowane</small><strong>{notebook?.resolvedCount ?? 0}</strong><span>zamkniętych błędów</span></article>
            <article><small>Skuteczność powtórek</small><strong>{notebook?.recoveryRate ?? 0}<i>%</i></strong><span>błędów poprawionych</span></article>
          </div>
        </div>
      </section>

      <div className="edu-container edu-mistake-layout">
        <aside className="edu-mistake-sidebar">
          <section>
            <small>Widok zeszytu</small>
            <nav aria-label="Filtr statusu wpisów">
              <button type="button" className={status === "ACTIVE" ? "active" : ""} onClick={() => changeStatus("ACTIVE")}><span>!</span><div><b>Do poprawy</b><small>{notebook?.activeCount ?? 0} zadań</small></div></button>
              <button type="button" className={status === "RESOLVED" ? "active" : ""} onClick={() => changeStatus("RESOLVED")}><span>✓</span><div><b>Opanowane</b><small>{notebook?.resolvedCount ?? 0} zadań</small></div></button>
              <button type="button" className={status === "ALL" ? "active" : ""} onClick={() => changeStatus("ALL")}><span>≡</span><div><b>Wszystkie</b><small>pełna historia</small></div></button>
            </nav>
          </section>
          <section className="edu-mistake-guide">
            <span>3</span><div><b>Jak pracować z błędem?</b><ol><li>Porównaj obie odpowiedzi.</li><li>Prześledź rozwiązanie.</li><li>Rozwiąż podobne zadanie.</li></ol></div>
          </section>
          <Link className="edu-mistake-diagnostic-link" href="/diagnoza"><span>◇</span><div><b>Nie wiesz, od czego zacząć?</b><small>Wykonaj diagnozę klasy</small></div><i>→</i></Link>
        </aside>

        <section className="edu-mistake-content">
          <header className="edu-mistake-toolbar">
            <div><small>{status === "ACTIVE" ? "Materiał do powtórki" : status === "RESOLVED" ? "Opanowane trudności" : "Cała historia"}</small><h2>{visibleEntries.length} {visibleEntries.length === 1 ? "zadanie" : "zadań"}</h2></div>
            <div>
              <label><span className="sr-only">Szukaj w zeszycie</span><input value={query} onChange={(event) => setQuery(event.target.value)} placeholder="Szukaj tematu lub zadania…" /></label>
              <label><span className="sr-only">Filtr klasy</span><select value={gradeNumber} onChange={(event) => changeGrade(event.target.value)}><option value="ALL">Wszystkie klasy</option>{Array.from({ length: 8 }, (_, index) => index + 1).map((grade) => <option value={grade} key={grade}>Klasa {grade}</option>)}</select></label>
            </div>
          </header>

          {error && <div className="edu-form-error"><span>!</span><p>{error}</p></div>}
          {fetching && !notebook && <div className="edu-state">Porządkuję zapisane pomyłki…</div>}

          {!fetching && notebook && visibleEntries.length === 0 && (
            <section className="edu-mistake-empty">
              <span>{status === "ACTIVE" ? "✓" : "○"}</span>
              <h2>{status === "ACTIVE" ? "Na tę chwilę zeszyt jest czysty" : "Brak wpisów w tym widoku"}</h2>
              <p>{status === "ACTIVE" ? "Nowa pomyłka z ćwiczeń, testu lub diagnozy pojawi się tutaj automatycznie. To nie kara — to gotowy plan kolejnej powtórki." : "Zmień filtr klasy albo wróć do zadań wymagających poprawy."}</p>
              <Link href={user.gradeNumber ? `/klasa/${user.gradeNumber}` : "/#klasy"}>Przejdź do nauki →</Link>
            </section>
          )}

          <div className={`edu-mistake-list ${fetching ? "is-loading" : ""}`}>
            {visibleEntries.map((entry, index) => {
              const similarHref = entry.similarLessonId && entry.similarExerciseId
                ? `/cwiczenia/${entry.similarLessonId}?poziom=adaptive&nr=1&zadanie=${encodeURIComponent(entry.similarExerciseId)}&zeszyt=${entry.id}`
                : entry.lessonId ? `/cwiczenia/${entry.lessonId}?poziom=adaptive&zeszyt=${entry.id}` : null;
              return (
                <article className={`edu-mistake-card ${entry.resolved ? "is-resolved" : ""}`} key={entry.id}>
                  <header>
                    <span className="edu-mistake-number">{String(index + 1).padStart(2, "0")}</span>
                    <div><small>Klasa {entry.gradeNumber} · {entry.topicTitle}</small><h3>{entry.lessonTitle ?? entry.instruction}</h3></div>
                    <div className="edu-mistake-tags"><span>{SOURCE_LABELS[entry.source]}</span><span>{DIFFICULTY_LABELS[entry.difficulty]}</span>{entry.mistakeCount > 1 && <span className="repeat">{entry.mistakeCount} próby</span>}</div>
                  </header>

                  <section className="edu-mistake-question"><small>Treść zadania</small><p><MathText text={entry.question} /></p></section>

                  <div className="edu-mistake-answers">
                    <section className="student"><small>Twoja odpowiedź</small><strong><MathText text={entry.submittedAnswer} /></strong><span>Tu pojawiła się trudność</span></section>
                    <div aria-hidden="true">→</div>
                    <section className="correct"><small>Poprawna odpowiedź</small><strong><MathText text={entry.correctAnswer} /></strong><span>Do tego wyniku dążymy</span></section>
                  </div>

                  <section className="edu-mistake-explanation"><span>!</span><div><small>Co warto poprawić?</small><p>{entry.mistakeExplanation}</p></div></section>

                  <details className="edu-mistake-solution">
                    <summary><div><span>≡</span><b>Zobacz pełne rozwiązanie krok po kroku</b></div><i>+</i></summary>
                    <div><SolutionSteps text={entry.solutionExplanation} compact /></div>
                  </details>

                  <footer>
                    <div><small>{entry.resolved ? `Opanowano ${entry.resolvedAt ? formatDate(entry.resolvedAt) : ""}` : `Ostatnia próba: ${formatDate(entry.lastMistakeAt)}`}</small>{entry.lessonId && <Link href={`/lekcja/${entry.lessonId}`}>Powtórz najpierw zasadę</Link>}</div>
                    <div><button type="button" className="secondary" disabled={changingId === entry.id} onClick={() => updateEntry(entry)}>{changingId === entry.id ? "Zapisuję…" : entry.resolved ? "Wróć do powtórki" : "Oznacz jako opanowane"}</button>{similarHref && <Link className="primary" href={similarHref}>{entry.resolved ? "Sprawdź się ponownie" : "Rozwiąż podobne zadanie"}<span>→</span></Link>}</div>
                  </footer>
                </article>
              );
            })}
          </div>
        </section>
      </div>
    </main>
  );
}
