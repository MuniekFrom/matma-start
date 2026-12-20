"use client";

import Link from "next/link";
import { useParams, useRouter, useSearchParams } from "next/navigation";
import { FormEvent, useEffect, useMemo, useState } from "react";
import { LearningHeader } from "../../../components/LearningHeader";
import { useAuth } from "../../../components/AuthContext";
import { MathText } from "../../../components/MathText";
import { SolutionSteps } from "../../../components/SolutionSteps";
import { LessonSummary } from "../../../components/LessonSummary";
import { AnswerResult, api, Exercise, LearningReward, Lesson, LessonProgressItem, Topic } from "../../../lib/api";

type FractionAnswer = { whole: string; numerator: string; denominator: string };
type PracticeMode = "ADAPTIVE" | "EASY" | "MEDIUM" | "HARD" | "LIFE" | "ERROR";

const EMPTY_FRACTION: FractionAnswer = { whole: "", numerator: "", denominator: "" };

const MODE_COPY: Record<PracticeMode, { title: string; label: string; description: string; icon: string }> = {
  ADAPTIVE: {
    title: "Pełna ścieżka",
    label: "Polecany",
    description: "Zaczniesz spokojnie, a każde kolejne zadanie będzie trochę trudniejsze.",
    icon: "◎",
  },
  EASY: {
    title: "Spokojny start",
    label: "Łatwe",
    description: "Najpierw utrwalisz podstawową zasadę i najprostsze obliczenia.",
    icon: "○",
  },
  MEDIUM: {
    title: "Trening",
    label: "Średnie",
    description: "Poćwiczysz samodzielne stosowanie poznanej metody.",
    icon: "◇",
  },
  HARD: {
    title: "Wyzwanie",
    label: "Trudne",
    description: "Sprawdzisz metodę w mniej oczywistych i bardziej złożonych przykładach.",
    icon: "△",
  },
  LIFE: {
    title: "Zadania z życia",
    label: "Praktyka",
    description: "Poćwiczysz na pieniądzach, czasie, pomiarach i danych z codziennych sytuacji.",
    icon: "⌂",
  },
  ERROR: {
    title: "Wykryj błąd",
    label: "Myślenie",
    description: "Sprawdzisz cudze rozwiązania, odnajdziesz pomyłkę i podasz poprawną odpowiedź.",
    icon: "!",
  },
};

function parseMode(value: string | null): PracticeMode {
  const normalized = value?.toUpperCase();
  return normalized === "EASY" || normalized === "MEDIUM" || normalized === "HARD" || normalized === "LIFE" || normalized === "ERROR" ? normalized : "ADAPTIVE";
}

function difficultyLabel(difficulty: string) {
  if (difficulty === "EASY") return "Na rozgrzewkę";
  if (difficulty === "HARD") return "Wyzwanie";
  return "Poziom średni";
}

export default function PracticePage() {
  const { lessonId } = useParams<{ lessonId: string }>();
  return <main className="edu-app edu-session-page edu-practice-page">
    <LearningHeader />
    <PracticeLesson key={lessonId} lessonId={lessonId} />
  </main>;
}

function PracticeLesson({ lessonId }: { lessonId: string }) {
  const searchParams = useSearchParams();
  const started = Boolean(searchParams.get("poziom"));
  const mode = parseMode(searchParams.get("poziom"));
  const sessionKey = searchParams.get("sesja") ?? "preview";
  const requestedExerciseId = searchParams.get("zadanie") ?? "";
  const fromDailyPlan = searchParams.get("plan") === "dzienny";
  const [lessonData, setLessonData] = useState<Lesson | null>(null);
  const [topic, setTopic] = useState<Topic | null>(null);
  const [nextLesson, setNextLesson] = useState<Lesson | null>();
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    const controller = new AbortController();
    const { signal } = controller;
    api<Lesson>(`/api/lessons/${lessonId}`, { signal })
      .then(async lesson => {
        if (signal.aborted) return;
        setLessonData(lesson);
        const topic = await api<Topic>(`/api/topics/${lesson.topicId}`, { signal });
        if (!signal.aborted) setTopic(topic);
      })
      .catch(reason => {
        if (!signal.aborted) setError(reason instanceof Error ? reason.message : "Nie udało się pobrać lekcji.");
      });
    return () => controller.abort();
  }, [lessonId]);

  // The next lesson is only needed in the summary. Never delay the first question for it.
  useEffect(() => {
    if (!started || !lessonData || fromDailyPlan || nextLesson !== undefined) return;
    const controller = new AbortController();
    api<Lesson[]>(`/api/topics/${lessonData.topicId}/lessons`, { signal: controller.signal })
      .then(lessons => {
        if (controller.signal.aborted) return;
        const index = lessons.findIndex(item => item.id === lessonData.id);
        if (index >= 0) setNextLesson(lessons[index + 1] ?? null);
      })
      .catch(() => { /* The summary links back to the topic if the list is unavailable. */ });
    return () => controller.abort();
  }, [started, lessonData, fromDailyPlan, nextLesson]);

  if (error) return <div className="edu-container"><div role="alert" className="edu-alert">{error}</div></div>;
  return <PracticeSession
    key={JSON.stringify([started, mode, sessionKey, requestedExerciseId])}
    lessonId={lessonId} lesson={lessonData} topic={topic} nextLesson={nextLesson}
    mode={mode} sessionKey={sessionKey} started={started}
    requestedExerciseId={requestedExerciseId} fromDailyPlan={fromDailyPlan}
  />;
}

type PracticeSessionProps = {
  lessonId: string;
  lesson: Lesson | null;
  topic: Topic | null;
  nextLesson: Lesson | null | undefined;
  mode: PracticeMode;
  sessionKey: string;
  started: boolean;
  requestedExerciseId: string;
  fromDailyPlan: boolean;
};

function PracticeSession({
  lessonId, lesson, topic, nextLesson, mode, sessionKey, started, requestedExerciseId, fromDailyPlan,
}: PracticeSessionProps) {
  const router = useRouter();
  const searchParams = useSearchParams();
  const { user } = useAuth();
  const notebookEntryId = Number(searchParams.get("zeszyt") ?? "0");
  const [exercises, setExercises] = useState<Exercise[]>([]);
  const [answerDrafts, setAnswerDrafts] = useState<Record<string, string>>({});
  const [fractionDrafts, setFractionDrafts] = useState<Record<string, FractionAnswer>>({});
  const [feedback, setFeedback] = useState<Record<string, AnswerResult>>({});
  const [results, setResults] = useState<Record<string, boolean>>({});
  const [attempts, setAttempts] = useState<Record<string, number>>({});
  const [solvedOnAttempt, setSolvedOnAttempt] = useState<Record<string, number>>({});
  const [hintUsed, setHintUsed] = useState<Record<string, boolean>>({});
  const [revealedSolutions, setRevealedSolutions] = useState<Record<string, boolean>>({});
  const [furthestIndex, setFurthestIndex] = useState(0);
  const [checking, setChecking] = useState(false);
  const [savingProgress, setSavingProgress] = useState(false);
  const [progressSaved, setProgressSaved] = useState(false);
  const [finished, setFinished] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [reviewResolved, setReviewResolved] = useState(false);
  const [sessionReward, setSessionReward] = useState<LearningReward | null>(null);

  const requestedNumber = Number(searchParams.get("nr") ?? "1");
  const currentIndex = Math.min(Math.max(requestedNumber - 1, 0), Math.max(exercises.length - 1, 0));
  const exercise = exercises[currentIndex];
  const answer = exercise ? answerDrafts[exercise.id] ?? "" : "";
  const fractionAnswer = exercise ? fractionDrafts[exercise.id] ?? EMPTY_FRACTION : EMPTY_FRACTION;
  const result = exercise ? feedback[exercise.id] : null;
  const attemptCount = exercise ? attempts[exercise.id] ?? 0 : 0;
  const isHintVisible = exercise ? Boolean(hintUsed[exercise.id]) : false;
  const isSolutionRevealed = exercise ? Boolean(revealedSolutions[exercise.id]) : false;
  const isSolved = Boolean(result?.correct);
  const canMoveOn = isSolved || isSolutionRevealed;
  const isLocked = canMoveOn;

  const correctCount = useMemo(() => exercises.filter((item) => results[item.id]).length, [exercises, results]);
  const firstTryCount = useMemo(
    () => exercises.filter((item) => solvedOnAttempt[item.id] === 1 && !hintUsed[item.id]).length,
    [exercises, solvedOnAttempt, hintUsed],
  );
  const learnedWithHelpCount = useMemo(
    () => exercises.filter((item) => results[item.id] && (solvedOnAttempt[item.id] > 1 || hintUsed[item.id])).length,
    [exercises, results, solvedOnAttempt, hintUsed],
  );
  const reviewCount = useMemo(
    () => exercises.filter((item) => revealedSolutions[item.id] && !results[item.id]).length,
    [exercises, revealedSolutions, results],
  );
  const progressPercent = exercises.length ? Math.round(((currentIndex + 1) / exercises.length) * 100) : 0;

  const isFractionAnswer = exercise?.answerType === "FRACTION";
  const submittedAnswer = isFractionAnswer
    ? `${fractionAnswer.whole.trim() ? `${fractionAnswer.whole.trim()} ` : ""}${fractionAnswer.numerator.trim()}/${fractionAnswer.denominator.trim()}`
    : answer.trim();
  const canSubmit = isFractionAnswer
    ? Boolean(fractionAnswer.numerator.trim() && fractionAnswer.denominator.trim() && fractionAnswer.denominator.trim() !== "0")
    : Boolean(answer.trim());

  useEffect(() => {
    if (!started) return;
    const controller = new AbortController();
    const { signal } = controller;
    const query = new URLSearchParams({ mode, session: sessionKey });
    if (requestedExerciseId) query.set("exerciseId", requestedExerciseId);
    api<Exercise[]>(`/api/lessons/${lessonId}/exercises?${query.toString()}`, { signal })
      .then(items => {
        if (signal.aborted) return;
        if (!items.length) setError("Brak ćwiczeń w tym trybie. Wybierz inny sposób nauki.");
        else setExercises(items);
      })
      .catch(reason => {
        if (!signal.aborted) setError(reason instanceof Error ? reason.message : "Nie udało się pobrać ćwiczeń.");
      });
    return () => controller.abort();
  }, [started, lessonId, mode, sessionKey, requestedExerciseId]);

  useEffect(() => {
    if (!user || !topic || !started || finished || !exercise || exercises.length === 0 || fromDailyPlan) return;

    const saveTimer = window.setTimeout(() => {
      api(`/api/progress/resume/lessons/${lessonId}`, {
        method: "PUT",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({
          exerciseId: exercise.id,
          exerciseNumber: currentIndex + 1,
          totalExercises: exercises.length,
          difficultyMode: mode,
        }),
      }).catch(() => {
        // Zapis wznowienia nie powinien przerywać rozwiązywania ćwiczenia.
      });
    }, 250);

    return () => window.clearTimeout(saveTimer);
  }, [user, topic, started, finished, exercise, currentIndex, exercises.length, mode, lessonId, fromDailyPlan]);

  const startSession = (selectedMode: PracticeMode) => {
    const nextSessionKey = crypto.randomUUID();
    const query = new URLSearchParams({
      poziom: selectedMode.toLowerCase(),
      nr: "1",
      sesja: nextSessionKey,
    });
    if (fromDailyPlan) query.set("plan", "dzienny");
    if (requestedExerciseId) query.set("zadanie", requestedExerciseId);
    router.replace(`/cwiczenia/${lessonId}?${query.toString()}`);
  };

  const sessionUrl = (index: number) => {
    const query = new URLSearchParams({
      poziom: mode.toLowerCase(),
      nr: String(index + 1),
      sesja: sessionKey,
    });
    if (fromDailyPlan) query.set("plan", "dzienny");
    if (requestedExerciseId) query.set("zadanie", requestedExerciseId);
    return `/cwiczenia/${lessonId}?${query.toString()}`;
  };

  const goTo = (index: number) => {
    if (index < 0 || index >= exercises.length || index > furthestIndex) return;
    setFinished(false);
    router.push(sessionUrl(index));
  };

  const goForward = async () => {
    if (!canMoveOn) return;
    if (currentIndex < exercises.length - 1) {
      const nextIndex = currentIndex + 1;
      setFurthestIndex((current) => Math.max(current, nextIndex));
      router.push(sessionUrl(nextIndex));
      return;
    }
    if (user && !fromDailyPlan) {
      setSavingProgress(true);
      try {
        const completion = await api<LessonProgressItem>(`/api/progress/lessons/${lessonId}/complete`, {
          method: "POST",
          headers: { "Content-Type": "application/json" },
          body: JSON.stringify({
            difficultyMode: mode,
            totalExercises: exercises.length,
            correctAnswers: correctCount,
            firstTryAnswers: firstTryCount,
            assistedAnswers: learnedWithHelpCount,
            reviewAnswers: reviewCount,
            exerciseIds: exercises.map((item) => item.id),
          }),
        });
        setSessionReward(completion.reward ?? null);
        setProgressSaved(true);
      } catch (reason) {
        setError(reason instanceof Error ? reason.message : "Nie udało się zapisać postępu.");
      } finally {
        setSavingProgress(false);
      }
    } else if (user) {
      // Sama odpowiedź została już zapisana przez endpoint sprawdzania zadania.
      // Jedno zadanie z planu nie powinno oznaczać ukończenia całej lekcji.
      setProgressSaved(true);
    }
    setFinished(true);
  };

  const updateFraction = (field: keyof FractionAnswer, value: string) => {
    if (!exercise || !/^-?\d*$/.test(value)) return;
    setFractionDrafts((current) => ({
      ...current,
      [exercise.id]: { ...(current[exercise.id] ?? EMPTY_FRACTION), [field]: value },
    }));
    setFeedback((current) => {
      const next = { ...current };
      delete next[exercise.id];
      return next;
    });
  };

  const updateTextAnswer = (value: string) => {
    if (!exercise) return;
    setAnswerDrafts((current) => ({ ...current, [exercise.id]: value }));
    setFeedback((current) => {
      const next = { ...current };
      delete next[exercise.id];
      return next;
    });
  };

  const showHint = () => {
    if (!exercise) return;
    setHintUsed((current) => ({ ...current, [exercise.id]: true }));
  };

  const revealSolution = () => {
    if (!exercise) return;
    setRevealedSolutions((current) => ({ ...current, [exercise.id]: true }));
    setResults((current) => ({ ...current, [exercise.id]: false }));
  };

  const check = async (event: FormEvent) => {
    event.preventDefault();
    if (!exercise || !canSubmit || isLocked) return;
    setChecking(true);
    const nextAttempt = attemptCount + 1;
    try {
      const answerResult = await api<AnswerResult>(`/api/exercises/${exercise.id}/check`, {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({
          answer: submittedAnswer,
          attemptNumber: nextAttempt,
          hintUsed: Boolean(hintUsed[exercise.id]),
          solutionRevealed: nextAttempt >= 3,
        }),
      });
      setAttempts((current) => ({ ...current, [exercise.id]: nextAttempt }));
      setFeedback((current) => ({ ...current, [exercise.id]: answerResult }));
      setResults((current) => ({ ...current, [exercise.id]: answerResult.correct }));

      if (answerResult.correct) {
        if (user && notebookEntryId > 0 && !reviewResolved) {
          try {
            await api<void>(`/api/mistake-notebook/${notebookEntryId}/resolve`, {
              method: "POST",
              headers: { "Content-Type": "application/json" },
              body: JSON.stringify({ resolutionExerciseId: exercise.id }),
            });
            setReviewResolved(true);
          } catch {
            setError("Odpowiedź jest poprawna, ale nie udało się jeszcze zaktualizować Zeszytu błędów.");
          }
        }
        setSolvedOnAttempt((current) => current[exercise.id]
          ? current
          : { ...current, [exercise.id]: nextAttempt });
      } else {
        setHintUsed((current) => ({ ...current, [exercise.id]: true }));
        if (nextAttempt >= 3) {
          setRevealedSolutions((current) => ({ ...current, [exercise.id]: true }));
        }
      }
    } catch (reason) {
      setError(reason instanceof Error ? reason.message : "Nie udało się sprawdzić odpowiedzi.");
    } finally {
      setChecking(false);
    }
  };

  const changeMode = () => {
    router.replace(`/cwiczenia/${lessonId}${fromDailyPlan ? "?plan=dzienny" : ""}`);
  };

  return (
    <>
      {error && <div className="edu-container"><div role="alert" className="edu-alert"><strong>Wystąpił problem.</strong><p>{error}</p>
        {!exercises.length && <button type="button" className="edu-button" onClick={changeMode}>Wróć do wyboru trybu</button>}
      </div></div>}
      {(!lesson || !topic || (started && !exercises.length)) && !error && <div className="edu-state" role="status">Przygotowuję ćwiczenia…</div>}

      {lesson && topic && (!started || exercises.length > 0) && (
        <div className="edu-container edu-session-shell">
          <header className="edu-session-header">
            <div>
              <Link href={fromDailyPlan ? "/dzisiaj" : notebookEntryId > 0 ? "/zeszyt-bledow" : `/lekcja/${lesson.id}`}>{fromDailyPlan ? "← Wróć do planu na dziś" : notebookEntryId > 0 ? "← Wróć do Zeszytu błędów" : "← Wróć do lekcji"}</Link>
              <span>Praktyka krok po kroku · klasa {topic.gradeNumber}</span>
              <h1>{lesson.title}</h1>
            </div>
            {started && !finished && (
              <div className="edu-session-score">
                <small>Opanowane</small>
                <strong>{correctCount}<span>/{exercises.length}</span></strong>
              </div>
            )}
          </header>

          {notebookEntryId > 0 && <div className={`edu-notebook-review-banner ${reviewResolved ? "resolved" : ""}`}><span>{reviewResolved ? "✓" : "↺"}</span><div><strong>{reviewResolved ? "Powtórka zaliczona" : "Zadanie z Zeszytu błędów"}</strong><p>{reviewResolved ? "Poprawne rozwiązanie przeniosło wpis do opanowanych." : "Rozwiąż zadanie samodzielnie. Poprawny wynik automatycznie zamknie powtórkę."}</p></div>{reviewResolved && <Link href="/zeszyt-bledow?widok=opanowane">Zobacz wpis →</Link>}</div>}

          {!started ? (
            <section className="edu-practice-setup">
              <div className="edu-setup-heading">
                <span className="edu-eyebrow">Wybierz sposób ćwiczenia</span>
                <h2>Jak chcesz dziś pracować?</h2>
                <p>Każdy tryb prowadzi po jednym zadaniu. Podpowiedzi pojawiają się stopniowo, żeby najpierw dać Ci szansę pomyśleć samodzielnie.</p>
              </div>
              <div className="edu-mode-grid">
                {(Object.keys(MODE_COPY) as PracticeMode[]).map((item) => {
                  const count = lesson.exerciseCount;
                  const copy = MODE_COPY[item];
                  const taskCount = item === "ERROR" ? "Krótka seria zadań" : item === "LIFE" ? "Zadania z kontekstem" : `${count} ${count === 1 ? "zadanie" : count < 5 ? "zadania" : "zadań"}`;
                  return (
                    <button key={item} type="button" className={`edu-mode-card ${item === "ADAPTIVE" ? "recommended" : ""}`} onClick={() => startSession(item)} disabled={count === 0}>
                      <span className="edu-mode-icon" aria-hidden="true">{copy.icon}</span>
                      <span className="edu-mode-label">{copy.label}</span>
                      <strong>{copy.title}</strong>
                      <p>{copy.description}</p>
                      <small>{taskCount}</small>
                    </button>
                  );
                })}
              </div>
              <div className="edu-setup-tip"><span>i</span><p><strong>Nie musisz trafiać za pierwszym razem.</strong> Ten tryb służy do nauki, dlatego błąd uruchomi podpowiedź, a potem pokaże metodę rozwiązania.</p></div>
            </section>
          ) : !finished && exercise ? (
            <>
              <div className="edu-session-progress" role="progressbar" aria-label="Postęp sesji" aria-valuemin={0} aria-valuemax={100} aria-valuenow={progressPercent}>
                <span style={{ width: `${progressPercent}%` }} />
              </div>
              <div className="edu-session-layout">
                <aside className="edu-progress-panel">
                  <div className="edu-progress-heading">
                    <div><small>Twój postęp</small><strong>{currentIndex + 1} z {exercises.length}</strong></div>
                    <button type="button" onClick={changeMode}>Zmień tryb</button>
                  </div>
                  <div className="edu-progress-list" aria-label={`Ćwiczenie ${currentIndex + 1} z ${exercises.length}`}>
                    {exercises.map((item, index) => {
                      const solved = Boolean(results[item.id]);
                      const revealed = Boolean(revealedSolutions[item.id]);
                      const tried = Boolean(attempts[item.id]);
                      const status = solved ? "correct" : revealed ? "review" : tried ? "trying" : "";
                      const disabled = index > furthestIndex;
                      const symbol = solved ? "✓" : revealed ? "↻" : tried ? "!" : index + 1;
                      return (
                        <button
                          key={item.id}
                          type="button"
                          onClick={() => goTo(index)}
                          disabled={disabled}
                          className={`${index === currentIndex ? "current" : ""} ${status}`}
                          aria-label={`Przejdź do ćwiczenia ${index + 1}`}
                        >{symbol}</button>
                      );
                    })}
                  </div>
                  <div className="edu-session-mini-stats">
                    <div><span className="independent" /><p><b>{firstTryCount}</b> samodzielnie</p></div>
                    <div><span className="assisted" /><p><b>{learnedWithHelpCount}</b> z pomocą</p></div>
                    <div><span className="review" /><p><b>{reviewCount}</b> do powtórki</p></div>
                  </div>
                  <div className="edu-mode-note"><span>?</span><div><b>Tryb nauki</b><p>Najpierw próbujesz, później dostajesz wskazówkę, metodę i pełne rozwiązanie.</p></div></div>
                </aside>

                <div>
                  <article className="edu-question-card">
                    <div className="edu-question-top">
                      <span>Ćwiczenie {currentIndex + 1}</span>
                      <div className="edu-question-meta"><small>Próba {Math.max(1, attemptCount + (isLocked ? 0 : 1))}</small><b className={`difficulty-${exercise.difficulty.toLowerCase()}`}>{difficultyLabel(exercise.difficulty)}</b></div>
                    </div>
                    <div className="edu-question-copy">
                      <p><MathText text={exercise.instruction} /></p>
                      <h2><MathText text={exercise.question} /></h2>
                    </div>

                    <form className="edu-answer-form" onSubmit={check}>
                      {isFractionAnswer ? (
                        <fieldset className="edu-fraction-fieldset" disabled={isLocked}>
                          <legend>Wpisz odpowiedź jako ułamek</legend>
                          <div className="edu-fraction-inputs">
                            <label><span>Część całkowita <small>(opcjonalnie)</small></span><input value={fractionAnswer.whole} onChange={(event) => updateFraction("whole", event.target.value)} inputMode="numeric" placeholder="1" autoFocus /></label>
                            <div className="edu-fraction-pair"><label><span>Licznik</span><input value={fractionAnswer.numerator} onChange={(event) => updateFraction("numerator", event.target.value)} inputMode="numeric" placeholder="2" /></label><i /><label><span>Mianownik</span><input value={fractionAnswer.denominator} onChange={(event) => updateFraction("denominator", event.target.value)} inputMode="numeric" placeholder="3" /></label></div>
                          </div>
                          <button type="submit" disabled={checking || !canSubmit || isLocked}>{checking ? "Sprawdzam…" : attemptCount ? "Sprawdź ponownie" : "Sprawdź odpowiedź"}</button>
                        </fieldset>
                      ) : (
                        <>
                          <label htmlFor="practice-answer">Twoja odpowiedź</label>
                          <div className="edu-answer-row"><input id="practice-answer" value={answer} onChange={(event) => updateTextAnswer(event.target.value)} placeholder="Wpisz wynik" autoFocus disabled={isLocked} /><button type="submit" disabled={checking || !canSubmit || isLocked}>{checking ? "Sprawdzam…" : attemptCount ? "Sprawdź ponownie" : "Sprawdź odpowiedź"}</button></div>
                        </>
                      )}
                    </form>

                    {!isLocked && attemptCount === 0 && (
                      <section className="edu-help-stage">
                        <button type="button" className="edu-hint-trigger" onClick={showHint} aria-expanded={isHintVisible}><span>?</span>{isHintVisible ? "Podpowiedź jest poniżej" : "Potrzebuję małej podpowiedzi"}</button>
                        {isHintVisible && <div className="edu-hint-content"><small>Mały krok we właściwą stronę</small><p><MathText text={exercise.hint} /></p></div>}
                      </section>
                    )}

                    {!isSolved && attemptCount === 1 && (
                      <section className="edu-coaching-card first" aria-live="polite">
                        <div className="edu-coaching-icon">1</div>
                        <div><small>Pierwsza próba</small><h3>Sprawdź jeden szczegół i spróbuj ponownie</h3><p><MathText text={exercise.hint} /></p></div>
                      </section>
                    )}

                    {!isSolved && attemptCount >= 2 && !isSolutionRevealed && (
                      <section className="edu-coaching-card method" aria-live="polite">
                        <div className="edu-coaching-icon">2</div>
                        <div className="edu-coaching-body">
                          <small>Drugi poziom pomocy</small>
                          <h3>Przejdź przez metodę krok po kroku</h3>
                          <ol>{lesson.steps.map((step, index) => <li key={step}><span>{index + 1}</span><MathText text={step} /></li>)}</ol>
                          <button type="button" onClick={revealSolution}>Pokaż pełne rozwiązanie</button>
                        </div>
                      </section>
                    )}

                    {(isSolved || isSolutionRevealed) && result && (
                      <section className={`edu-feedback ${isSolved ? "correct" : "learning"}`} aria-live="polite">
                        <div className="edu-feedback-title"><span>{isSolved ? "✓" : "↻"}</span><div><small>{isSolved ? (solvedOnAttempt[exercise.id] === 1 && !hintUsed[exercise.id] ? "Samodzielne rozwiązanie" : "Metoda opanowana") : "Uczymy się na przykładzie"}</small><h3>{isSolved ? "Dobra odpowiedź!" : "Przeanalizuj rozwiązanie i wróć do podobnego zadania."}</h3></div></div>
                        <div className="edu-feedback-solution"><b>Rozwiązanie krok po kroku</b><SolutionSteps text={result.explanation} compact /></div>
                      </section>
                    )}
                  </article>

                  <nav className="edu-question-nav">
                    <button type="button" disabled={currentIndex === 0} onClick={() => goTo(currentIndex - 1)}>← Poprzednie</button>
                    <span>{!canMoveOn ? "Rozwiąż zadanie lub skorzystaj z kolejnych etapów pomocy." : "Możesz przejść dalej."}</span>
                    <button className="primary" type="button" disabled={!canMoveOn || savingProgress} onClick={goForward}>{savingProgress ? "Zapisuję postęp…" : currentIndex < exercises.length - 1 ? "Następne ćwiczenie →" : "Zakończ sesję →"}</button>
                  </nav>
                </div>
              </div>
            </>
          ) : (
            <LessonSummary
              lesson={lesson}
              exercises={exercises}
              firstTryCount={firstTryCount}
              learnedWithHelpCount={learnedWithHelpCount}
              reviewCount={reviewCount}
              results={results}
              hintUsed={hintUsed}
              revealedSolutions={revealedSolutions}
              progressSaved={progressSaved}
              signedIn={Boolean(user)}
              fromDailyPlan={fromDailyPlan}
              nextLesson={nextLesson}
              topicId={topic.id}
              reward={sessionReward}
              onRepeat={() => startSession(mode)}
            />
          )}
        </div>
      )}
    </>
  );
}
