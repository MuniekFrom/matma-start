"use client";

import Link from "next/link";
import { useSearchParams } from "next/navigation";
import { useEffect, useMemo, useState } from "react";
import { useAuth } from "../../components/AuthContext";
import { LearningHeader } from "../../components/LearningHeader";
import { MathText } from "../../components/MathText";
import { SolutionSteps } from "../../components/SolutionSteps";
import { api, DiagnosticReport, DiagnosticStart, DiagnosticTopicResult } from "../../lib/api";

type Stage = "setup" | "test" | "report";
type FractionDraft = { whole: string; numerator: string; denominator: string };

const LENGTH_OPTIONS = [
  { count: 18, name: "Diagnoza szybka", time: "około 25 minut", copy: "Pierwszy obraz mocnych i słabych stron. Po 2 pytania z większości działów." },
  { count: 30, name: "Diagnoza pełna", time: "około 40 minut", copy: "Najlepszy wybór na początek. Kilka poziomów trudności z każdego działu.", recommended: true },
  { count: 45, name: "Diagnoza dokładna", time: "około 60 minut", copy: "Najdokładniejszy plan. Więcej pytań pozwala pewniej rozróżnić brak wiedzy od pomyłki." },
];

const STATUS_COPY: Record<DiagnosticTopicResult["status"], { title: string; description: string; symbol: string }> = {
  STRONG: { title: "Dobrze opanowane", description: "Możesz przejść dalej", symbol: "✓" },
  REVIEW: { title: "Krótka powtórka", description: "Podstawy są, trzeba je utrwalić", symbol: "→" },
  LEARN: { title: "Nauka od podstaw", description: "Zacznij od pierwszej lekcji", symbol: "↻" },
};

function hasAnswer(answers: Record<string, string>, exerciseId: string) {
  return Object.prototype.hasOwnProperty.call(answers, exerciseId);
}

export default function DiagnosticPage() {
  const searchParams = useSearchParams();
  const { user, loading } = useAuth();
  const [stage, setStage] = useState<Stage>("setup");
  const requestedGrade = Number(searchParams.get("klasa"));
  const hasRequestedGrade = requestedGrade >= 1 && requestedGrade <= 8;
  const [selectedGrade, setSelectedGrade] = useState<number | null>(hasRequestedGrade ? requestedGrade : null);
  const gradeNumber = selectedGrade ?? user?.gradeNumber ?? 4;
  const [questionCount, setQuestionCount] = useState(30);
  const [session, setSession] = useState<DiagnosticStart | null>(null);
  const [report, setReport] = useState<DiagnosticReport | null>(null);
  const [latest, setLatest] = useState<DiagnosticReport | null>(null);
  const [answers, setAnswers] = useState<Record<string, string>>({});
  const [fractions, setFractions] = useState<Record<string, FractionDraft>>({});
  const [currentIndex, setCurrentIndex] = useState(0);
  const [starting, setStarting] = useState(false);
  const [finishing, setFinishing] = useState(false);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    if (!user) return;
    api<DiagnosticReport>("/api/diagnostics/latest").then(setLatest).catch(() => undefined);
  }, [user]);

  const currentQuestion = session?.questions[currentIndex];
  const answeredCount = useMemo(() => Object.keys(answers).length, [answers]);
  const groupedResults = useMemo(() => ({
    STRONG: report?.topicResults.filter((item) => item.status === "STRONG") ?? [],
    REVIEW: report?.topicResults.filter((item) => item.status === "REVIEW") ?? [],
    LEARN: report?.topicResults.filter((item) => item.status === "LEARN") ?? [],
  }), [report]);

  const startDiagnostic = async () => {
    setStarting(true);
    setError(null);
    try {
      const data = await api<DiagnosticStart>("/api/diagnostics/start", {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({ gradeNumber, questionCount }),
      });
      setSession(data);
      setAnswers({});
      setFractions({});
      setCurrentIndex(0);
      setStage("test");
      window.scrollTo({ top: 0, behavior: "smooth" });
    } catch (reason) {
      setError(reason instanceof Error ? reason.message : "Nie udało się rozpocząć diagnozy.");
    } finally {
      setStarting(false);
    }
  };

  const setTextAnswer = (value: string) => {
    if (!currentQuestion) return;
    setAnswers((current) => {
      const next = { ...current };
      if (value.trim()) next[currentQuestion.exerciseId] = value;
      else delete next[currentQuestion.exerciseId];
      return next;
    });
  };

  const updateFraction = (field: keyof FractionDraft, value: string) => {
    if (!currentQuestion || !/^-?\d*$/.test(value)) return;
    const next = { ...(fractions[currentQuestion.exerciseId] ?? { whole: "", numerator: "", denominator: "" }), [field]: value };
    setFractions((current) => ({ ...current, [currentQuestion.exerciseId]: next }));
    const assembled = next.numerator && next.denominator
      ? `${next.whole.trim() ? `${next.whole.trim()} ` : ""}${next.numerator}/${next.denominator}`
      : "";
    setAnswers((current) => {
      const answersNext = { ...current };
      if (assembled) answersNext[currentQuestion.exerciseId] = assembled;
      else delete answersNext[currentQuestion.exerciseId];
      return answersNext;
    });
  };

  const markUnknown = () => {
    if (!currentQuestion) return;
    setAnswers((current) => ({ ...current, [currentQuestion.exerciseId]: "" }));
  };

  const finishDiagnostic = async () => {
    if (!session || answeredCount !== session.questionCount) return;
    setFinishing(true);
    setError(null);
    try {
      const data = await api<DiagnosticReport>(`/api/diagnostics/${session.sessionId}/complete`, {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({ answers: session.questions.map((question) => ({ exerciseId: question.exerciseId, answer: answers[question.exerciseId] ?? "" })) }),
      });
      setReport(data);
      setLatest(data);
      setStage("report");
      window.scrollTo({ top: 0, behavior: "smooth" });
    } catch (reason) {
      setError(reason instanceof Error ? reason.message : "Nie udało się przygotować raportu.");
    } finally {
      setFinishing(false);
    }
  };

  const resetDiagnostic = () => {
    setStage("setup");
    setSession(null);
    setReport(null);
    setAnswers({});
    setFractions({});
    setCurrentIndex(0);
    setError(null);
    window.scrollTo({ top: 0, behavior: "smooth" });
  };

  if (loading) return <main className="edu-app"><LearningHeader /><div className="edu-state">Przygotowuję diagnozę…</div></main>;
  if (!user) return <main className="edu-app edu-diagnostic-page"><LearningHeader /><section className="edu-login-required"><span>◇</span><h1>Zaloguj się przed diagnozą</h1><p>Raport i indywidualny plan nauki zapisują się na koncie ucznia.</p><Link href="/logowanie">Zaloguj się i rozpocznij →</Link></section></main>;

  return (
    <main className="edu-app edu-diagnostic-page">
      <LearningHeader />

      {stage === "setup" && <>
        <section className="edu-diagnostic-hero"><div className="edu-container"><div><span>Test diagnostyczny</span><h1>Sprawdź, czego naprawdę potrzebujesz.</h1><p>Bez oceny i bez presji. Zbadamy każdy dział osobno, a na końcu otrzymasz konkretną kolejność nauki.</p></div><aside><strong>Nie tylko procent</strong><p>Raport nazwie mocne strony i wskaże dokładne lekcje do powtórki.</p></aside></div></section>
        <div className="edu-container edu-diagnostic-setup">
          {error && <div className="edu-form-error"><span>!</span><p>{error}</p></div>}
          {latest && <section className="edu-latest-diagnostic"><div><small>Ostatni zapisany plan · klasa {latest.gradeNumber}</small><strong>{latest.summary}</strong></div><button type="button" onClick={() => { setReport(latest); setStage("report"); }}>Zobacz poprzedni raport →</button></section>}
          <section className="edu-diagnostic-choice"><div className="edu-diagnostic-choice-heading"><span>01</span><div><small>Zakres materiału</small><h2>Wybierz klasę</h2><p>Możesz sprawdzić również materiał z poprzedniego roku.</p></div></div><div className="edu-diagnostic-grade-grid">{Array.from({ length: 8 }, (_, index) => index + 1).map((grade) => <button type="button" key={grade} className={gradeNumber === grade ? "active" : ""} onClick={() => setSelectedGrade(grade)}><span>Klasa</span><strong>{grade}</strong>{user.gradeNumber === grade && <small>Twoja</small>}</button>)}</div></section>
          <section className="edu-diagnostic-choice"><div className="edu-diagnostic-choice-heading"><span>02</span><div><small>Dokładność diagnozy</small><h2>Ile pytań chcesz rozwiązać?</h2><p>Domyślnie polecamy 30. Piętnaście pytań byłoby zbyt mało, aby rzetelnie sprawdzić wszystkie działy.</p></div></div><div className="edu-diagnostic-length-grid">{LENGTH_OPTIONS.map((option) => <button type="button" key={option.count} className={`${questionCount === option.count ? "active" : ""} ${option.recommended ? "recommended" : ""}`} onClick={() => setQuestionCount(option.count)}>{option.recommended && <i>Polecany</i>}<span>{option.count}<small>pytań</small></span><strong>{option.name}</strong><p>{option.copy}</p><b>{option.time}</b></button>)}</div></section>
          <section className="edu-diagnostic-rules"><div><span>✓</span><p><strong>Różne działy</strong> — pytania są rozłożone równomiernie.</p></div><div><span>✓</span><p><strong>Różne poziomy</strong> — łatwe, średnie i trudniejsze.</p></div><div><span>✓</span><p><strong>Możesz wybrać „Nie wiem”</strong> — to cenna informacja, nie kara.</p></div></section>
          <button className="edu-diagnostic-start" type="button" onClick={startDiagnostic} disabled={starting}>{starting ? "Układam zestaw…" : `Rozpocznij diagnozę klasy ${gradeNumber}`}<span>→</span></button>
        </div>
      </>}

      {stage === "test" && session && currentQuestion && <div className="edu-container edu-diagnostic-test-shell">
        <header className="edu-diagnostic-test-header"><div><small>Diagnoza klasy {session.gradeNumber}</small><h1>Pytanie {currentIndex + 1} z {session.questionCount}</h1></div><div><span>{answeredCount} odpowiedzi</span><b>około {session.estimatedMinutes} min</b></div></header>
        <div className="edu-diagnostic-progress"><span style={{ width: `${answeredCount * 100 / session.questionCount}%` }} /></div>
        {error && <div className="edu-form-error"><span>!</span><p>{error}</p></div>}
        <div className="edu-diagnostic-test-layout">
          <aside className="edu-diagnostic-map"><small>Mapa pytań</small><div>{session.questions.map((question, index) => <button type="button" key={question.exerciseId} className={`${index === currentIndex ? "current" : ""} ${hasAnswer(answers, question.exerciseId) ? answers[question.exerciseId] ? "answered" : "unknown" : ""}`} onClick={() => setCurrentIndex(index)}>{index + 1}</button>)}</div><p><span className="answered" /> odpowiedź <span className="unknown" /> nie wiem</p></aside>
          <section className="edu-diagnostic-question">
            <div className="edu-diagnostic-question-meta"><span>Obszar {currentIndex % 3 + 1}</span><b>{currentQuestion.difficulty === "EASY" ? "Podstawa" : currentQuestion.difficulty === "HARD" ? "Zastosowanie" : "Samodzielne obliczenie"}</b></div>
            <p><MathText text={currentQuestion.instruction} /></p><h2><MathText text={currentQuestion.question} /></h2>
            {currentQuestion.answerType === "FRACTION" ? <fieldset className="edu-diagnostic-fraction"><legend>Wpisz ułamek</legend><label><span>Całości <small>(opcjonalnie)</small></span><input value={fractions[currentQuestion.exerciseId]?.whole ?? ""} onChange={(event) => updateFraction("whole", event.target.value)} inputMode="numeric" /></label><div><label><span>Licznik</span><input value={fractions[currentQuestion.exerciseId]?.numerator ?? ""} onChange={(event) => updateFraction("numerator", event.target.value)} inputMode="numeric" /></label><i /><label><span>Mianownik</span><input value={fractions[currentQuestion.exerciseId]?.denominator ?? ""} onChange={(event) => updateFraction("denominator", event.target.value)} inputMode="numeric" /></label></div></fieldset> : <label className="edu-diagnostic-answer"><span>Twoja odpowiedź</span><input value={answers[currentQuestion.exerciseId] ?? ""} onChange={(event) => setTextAnswer(event.target.value)} placeholder="Wpisz wynik" autoFocus /></label>}
            <button type="button" className={`edu-dont-know ${hasAnswer(answers, currentQuestion.exerciseId) && !answers[currentQuestion.exerciseId] ? "selected" : ""}`} onClick={markUnknown}><span>?</span>Nie wiem — zaznacz do nauki od podstaw</button>
            <div className="edu-diagnostic-question-nav"><button type="button" disabled={currentIndex === 0} onClick={() => setCurrentIndex((value) => value - 1)}>← Poprzednie</button><p>Podczas diagnozy nie pokazujemy odpowiedzi. Pełne rozwiązania zobaczysz w raporcie.</p>{currentIndex < session.questionCount - 1 ? <button type="button" className="primary" disabled={!hasAnswer(answers, currentQuestion.exerciseId)} onClick={() => setCurrentIndex((value) => value + 1)}>Następne →</button> : <button type="button" className="primary" disabled={answeredCount !== session.questionCount || finishing} onClick={finishDiagnostic}>{finishing ? "Analizuję…" : "Zakończ i utwórz plan"}</button>}</div>
          </section>
        </div>
        {answeredCount === session.questionCount && currentIndex !== session.questionCount - 1 && <button className="edu-finish-floating" type="button" onClick={finishDiagnostic} disabled={finishing}>{finishing ? "Analizuję odpowiedzi…" : "Wszystkie odpowiedzi gotowe — utwórz plan →"}</button>}
      </div>}

      {stage === "report" && report && <>
        <section className="edu-diagnostic-report-hero"><div className="edu-container"><span>Twój plan nauki · klasa {report.gradeNumber}</span><h1>Diagnoza gotowa.</h1><p>{report.summary}</p><div><b>{groupedResults.STRONG.length}<small>opanowane</small></b><b>{groupedResults.REVIEW.length}<small>do powtórki</small></b><b>{groupedResults.LEARN.length}<small>od podstaw</small></b></div></div></section>
        <div className="edu-container edu-diagnostic-report">
          <section className="edu-first-step"><div><small>Zacznij tutaj</small><h2>{report.firstStepLessonTitle ?? "Pierwsza rekomendowana lekcja"}</h2><p>To obecnie najważniejszy krok. Po lekcji przejdź od razu do ćwiczeń z podpowiedziami.</p></div><div>{report.firstStepLessonId && <Link className="primary" href={`/lekcja/${report.firstStepLessonId}`}>Rozpocznij pierwszą lekcję <span>→</span></Link>}{report.firstStepTopicId && <Link href={`/dzial/${report.firstStepTopicId}`}>Zobacz cały dział</Link>}</div></section>
          <div className="edu-diagnostic-result-columns">{(["STRONG", "REVIEW", "LEARN"] as const).map((status) => { const copy = STATUS_COPY[status]; return <section className={`edu-diagnostic-result-column status-${status.toLowerCase()}`} key={status}><header><span>{copy.symbol}</span><div><h2>{copy.title}</h2><p>{copy.description}</p></div><b>{groupedResults[status].length}</b></header><div>{groupedResults[status].length ? groupedResults[status].map((item) => <article key={item.topicId}><div><strong>{item.topicTitle}</strong><small>{item.correctAnswers} z {item.totalQuestions} odpowiedzi · pewność {item.confidence === "HIGH" ? "wysoka" : item.confidence === "MEDIUM" ? "dobra" : "wstępna"}</small></div><span>{item.masteryScore}%</span>{item.recommendedLessonId && status !== "STRONG" && <Link href={`/lekcja/${item.recommendedLessonId}`}>Otwórz lekcję →</Link>}</article>) : <p className="empty">Brak tematów w tej grupie.</p>}</div></section>; })}</div>
          <section className="edu-diagnostic-actions"><div><small>Co chcesz zrobić teraz?</small><h2>Wybierz dalszą ścieżkę</h2></div><div>{report.firstStepLessonId && <Link className="primary" href={`/lekcja/${report.firstStepLessonId}`}>Plan krok po kroku</Link>}{report.firstStepLessonId && <Link href={`/cwiczenia/${report.firstStepLessonId}`}>Od razu poćwicz</Link>}<button type="button" onClick={resetDiagnostic}>Nowa diagnoza</button><Link href="/laboratorium">Zobacz laboratorium</Link><Link href="/profil">Wróć do profilu</Link></div></section>
          <details className="edu-diagnostic-review"><summary><div><small>Pełna analiza</small><strong>Zobacz wszystkie odpowiedzi i rozwiązania</strong></div><span>{report.answerReview.filter((item) => !item.correct).length} do sprawdzenia</span></summary><div>{report.answerReview.map((item) => <article className={item.correct ? "correct" : "incorrect"} key={item.exerciseId}><span>{item.correct ? "✓" : "!"}</span><div><small>Pytanie {item.number} · {item.topicTitle}</small><h3><MathText text={item.question} /></h3><p>Twoja odpowiedź: <b>{item.submittedAnswer}</b></p>{!item.correct && <div><strong>Rozwiązanie</strong><SolutionSteps text={item.explanation} compact /></div>}</div></article>)}</div></details>
        </div>
      </>}
    </main>
  );
}
