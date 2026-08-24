"use client";

import Link from "next/link";
import { useParams, useRouter, useSearchParams } from "next/navigation";
import { FormEvent, useEffect, useMemo, useState } from "react";
import { LearningHeader } from "../../../components/LearningHeader";
import { useAuth } from "../../../components/AuthContext";
import { MathText } from "../../../components/MathText";
import { SolutionSteps } from "../../../components/SolutionSteps";
import { AnswerResult, api, Exercise, LearningReward, Topic, TopicResultItem } from "../../../lib/api";

type FractionAnswer = { whole: string; numerator: string; denominator: string };
type Medal = { name: string; className: "gold" | "silver" | "bronze" | "none"; description: string };
const EMPTY_FRACTION: FractionAnswer = { whole: "", numerator: "", denominator: "" };

function getMedal(correct: number, total: number): Medal {
  if (total > 0 && correct === total) return { name: "Złoty medal", className: "gold", description: "Znakomicie — cały dział masz opanowany." };
  if (total > 0 && correct >= Math.ceil(total * 0.75)) return { name: "Srebrny medal", className: "silver", description: "Bardzo dobry wynik. Warto powtórzyć tylko pojedyncze zagadnienia." };
  if (total > 0 && correct >= Math.ceil(total * 0.5)) return { name: "Brązowy medal", className: "bronze", description: "Podstawy są opanowane. Wróć do trudniejszych lekcji i spróbuj ponownie." };
  return { name: "Jeszcze bez medalu", className: "none", description: "To informacja, od czego zacząć powtórkę. Przejdź ponownie przez lekcje i ćwiczenia." };
}

export default function TestPage() {
  const params = useParams<{ topicId: string }>();
  const searchParams = useSearchParams();
  const router = useRouter();
  const { user } = useAuth();
  const [topic, setTopic] = useState<Topic | null>(null);
  const [exercises, setExercises] = useState<Exercise[]>([]);
  const [answerDrafts, setAnswerDrafts] = useState<Record<string, string>>({});
  const [fractionDrafts, setFractionDrafts] = useState<Record<string, FractionAnswer>>({});
  const [feedback, setFeedback] = useState<Record<string, AnswerResult>>({});
  const [results, setResults] = useState<Record<string, boolean>>({});
  const [checking, setChecking] = useState(false);
  const [savingProgress, setSavingProgress] = useState(false);
  const [progressSaved, setProgressSaved] = useState(false);
  const [finished, setFinished] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [testReward, setTestReward] = useState<LearningReward | null>(null);

  const requestedNumber = Number(searchParams.get("nr") ?? "1");
  const currentIndex = Math.min(Math.max(requestedNumber - 1, 0), Math.max(exercises.length - 1, 0));
  const exercise = exercises[currentIndex];
  const answer = exercise ? answerDrafts[exercise.id] ?? "" : "";
  const fractionAnswer = exercise ? fractionDrafts[exercise.id] ?? EMPTY_FRACTION : EMPTY_FRACTION;
  const result = exercise ? feedback[exercise.id] ?? null : null;
  const correctCount = useMemo(() => Object.values(results).filter(Boolean).length, [results]);
  const medal = useMemo(() => getMedal(correctCount, exercises.length), [correctCount, exercises.length]);
  const isFractionAnswer = exercise?.answerType === "FRACTION";
  const submittedAnswer = isFractionAnswer
    ? `${fractionAnswer.whole.trim() ? `${fractionAnswer.whole.trim()} ` : ""}${fractionAnswer.numerator.trim()}/${fractionAnswer.denominator.trim()}`
    : answer.trim();
  const canSubmit = isFractionAnswer
    ? Boolean(fractionAnswer.numerator.trim() && fractionAnswer.denominator.trim() && fractionAnswer.denominator.trim() !== "0")
    : Boolean(answer.trim());

  useEffect(() => {
    Promise.all([api<Topic>(`/api/topics/${params.topicId}`), api<Exercise[]>(`/api/topics/${params.topicId}/exercises`)])
      .then(([topicData, exerciseData]) => { setTopic(topicData); setExercises(exerciseData); })
      .catch((reason) => setError(reason instanceof Error ? reason.message : "Nie udało się pobrać testu."));
  }, [params.topicId]);
  const goTo = (index: number) => { setFinished(false); router.push(`/zadania/${params.topicId}?nr=${index + 1}`); };
  const updateFraction = (field: keyof FractionAnswer, value: string) => {
    if (!exercise || !/^-?\d*$/.test(value)) return;
    setFractionDrafts((current) => ({
      ...current,
      [exercise.id]: { ...(current[exercise.id] ?? EMPTY_FRACTION), [field]: value },
    }));
    clearCurrentResult();
  };
  const clearCurrentResult = () => {
    if (!exercise) return;
    setFeedback((current) => {
      const next = { ...current };
      delete next[exercise.id];
      return next;
    });
    setResults((current) => {
      const next = { ...current };
      delete next[exercise.id];
      return next;
    });
  };
  const updateTextAnswer = (value: string) => {
    if (!exercise) return;
    setAnswerDrafts((current) => ({ ...current, [exercise.id]: value }));
    clearCurrentResult();
  };
  const check = async (event: FormEvent) => {
    event.preventDefault();
    if (!exercise || !canSubmit) return;
    setChecking(true);
    try {
      const answerResult = await api<AnswerResult>(`/api/exercises/${exercise.id}/check`, { method: "POST", headers: { "Content-Type": "application/json" }, body: JSON.stringify({ answer: submittedAnswer }) });
      setFeedback((current) => ({ ...current, [exercise.id]: answerResult }));
      setResults((current) => ({ ...current, [exercise.id]: answerResult.correct }));
    } catch (reason) { setError(reason instanceof Error ? reason.message : "Nie udało się sprawdzić odpowiedzi."); }
    finally { setChecking(false); }
  };
  const tryAgain = () => {
    setResults({});
    setFeedback({});
    setAnswerDrafts({});
    setFractionDrafts({});
    setFinished(false);
    setProgressSaved(false);
    setTestReward(null);
    setError(null);
    goTo(0);
  };
  const finishTest = async () => {
    if (user) {
      setSavingProgress(true);
      try {
        const completion = await api<TopicResultItem>(`/api/progress/topics/${params.topicId}/complete`, {
          method: "POST",
          headers: { "Content-Type": "application/json" },
          body: JSON.stringify({ totalExercises: exercises.length, correctAnswers: correctCount }),
        });
        setTestReward(completion.reward ?? null);
        setProgressSaved(true);
      } catch (reason) {
        setError(reason instanceof Error ? reason.message : "Nie udało się zapisać wyniku testu.");
      } finally {
        setSavingProgress(false);
      }
    }
    setFinished(true);
  };

  return (
    <main className="edu-app edu-session-page edu-test-page">
      <LearningHeader />
      {error && <div className="edu-container"><div className="edu-alert"><strong>Wystąpił problem.</strong><p>{error}</p></div></div>}
      {!exercise && !error && <div className="edu-state">Przygotowuję test…</div>}

      {exercise && topic && (
        <div className="edu-container edu-session-shell">
          <header className="edu-session-header">
            <div><Link href={`/dzial/${topic.id}`}>← Wróć do działu</Link><span>Test końcowy · klasa {topic.gradeNumber}</span><h1>{topic.title}</h1></div>
            <div className="edu-session-score"><small>Poprawnie</small><strong>{correctCount}<span>/{exercises.length}</span></strong></div>
          </header>

          {!finished ? (
            <div className="edu-session-layout">
              <aside className="edu-progress-panel">
                <small>Postęp testu</small><strong>{currentIndex + 1} z {exercises.length}</strong>
                <div className="edu-progress-list" aria-label={`Zadanie ${currentIndex + 1} z ${exercises.length}`}>
                  {exercises.map((item, index) => {
                    const answered = Object.prototype.hasOwnProperty.call(results, item.id);
                    const status = answered ? (results[item.id] ? "correct" : "incorrect") : "";
                    return <button key={item.id} type="button" onClick={() => goTo(index)} className={`${index === currentIndex ? "current" : ""} ${status}`} aria-label={`Przejdź do zadania ${index + 1}`}>{answered ? (results[item.id] ? "✓" : "×") : index + 1}</button>;
                  })}
                </div>
                <div className="edu-mode-note test"><span>★</span><div><b>Tryb sprawdzianu</b><p>Rozwiązuj samodzielnie. Wyjaśnienie zobaczysz po odpowiedzi.</p></div></div>
              </aside>

              <div>
                <article className="edu-question-card">
                  <div className="edu-question-top"><span>Zadanie {currentIndex + 1}</span><b>{exercise.difficulty === "EASY" ? "Łatwe" : "Średnie"}</b></div>
                  <div className="edu-question-copy"><p><MathText text={exercise.instruction} /></p><h2><MathText text={exercise.question} /></h2></div>
                  <form className="edu-answer-form" onSubmit={check}>
                    {isFractionAnswer ? (
                      <fieldset className="edu-fraction-fieldset"><legend>Wpisz odpowiedź jako ułamek</legend><div className="edu-fraction-inputs"><label><span>Część całkowita <small>(opcjonalnie)</small></span><input value={fractionAnswer.whole} onChange={(event) => updateFraction("whole", event.target.value)} inputMode="numeric" placeholder="1" autoFocus /></label><div className="edu-fraction-pair"><label><span>Licznik</span><input value={fractionAnswer.numerator} onChange={(event) => updateFraction("numerator", event.target.value)} inputMode="numeric" placeholder="2" /></label><i /><label><span>Mianownik</span><input value={fractionAnswer.denominator} onChange={(event) => updateFraction("denominator", event.target.value)} inputMode="numeric" placeholder="3" /></label></div></div><button type="submit" disabled={checking || !canSubmit}>{checking ? "Sprawdzam…" : "Sprawdź odpowiedź"}</button></fieldset>
                    ) : (
                      <><label htmlFor="test-answer">Twoja odpowiedź</label><div className="edu-answer-row"><input id="test-answer" value={answer} onChange={(event) => updateTextAnswer(event.target.value)} placeholder="Wpisz wynik" autoFocus /><button type="submit" disabled={checking || !canSubmit}>{checking ? "Sprawdzam…" : "Sprawdź odpowiedź"}</button></div></>
                    )}
                  </form>
                  {result && <section className={`edu-feedback ${result.correct ? "correct" : "incorrect"}`} aria-live="polite"><div className="edu-feedback-title"><span>{result.correct ? "✓" : "!"}</span><div><small>{result.correct ? "Dobra odpowiedź" : "Nie tym razem"}</small><h3>{result.message}</h3></div></div><div className="edu-feedback-solution"><b>Poprawny tok rozwiązania</b><SolutionSteps text={result.explanation} compact /></div></section>}
                </article>
                <nav className="edu-question-nav"><button type="button" disabled={currentIndex === 0} onClick={() => goTo(currentIndex - 1)}>← Poprzednie</button>{currentIndex < exercises.length - 1 ? <button className="primary" type="button" disabled={!result} onClick={() => goTo(currentIndex + 1)}>Następne zadanie →</button> : <button className="primary" type="button" disabled={!result || savingProgress} onClick={finishTest}>{savingProgress ? "Zapisuję wynik…" : "Zakończ i zobacz wynik →"}</button>}</nav>
              </div>
            </div>
          ) : (
            <section className="edu-test-summary"><span className={`edu-medal ${medal.className}`}>★</span><small>Test ukończony</small><h1>{medal.name}</h1><div className="edu-summary-score"><strong>{correctCount}/{exercises.length}</strong><span>poprawnych odpowiedzi</span></div><p>{medal.description}</p>{testReward && <div className="edu-test-point-reward"><span>+{testReward.pointsAwarded} pkt</span><div><strong>{testReward.levelUp ? `Awans na poziom ${testReward.level}` : `Poziom ${testReward.level}`}</strong><p>Łącznie masz {testReward.totalPoints} punktów. {testReward.reasons.join(" · ")}</p></div><Link href="/punkty">Historia punktów →</Link></div>}<div className="edu-complete-actions"><button type="button" onClick={tryAgain}>Spróbuj jeszcze raz</button><Link href={`/dzial/${topic.id}`}>Wróć do działu</Link></div><small className="edu-summary-note">{user ? (progressSaved ? "Wynik, medal i bezpiecznie naliczone punkty zapisaliśmy w Twoim profilu." : "Nie udało się potwierdzić zapisu wyniku.") : "Zaloguj się przed następnym testem, aby medal został zapisany w profilu."}</small></section>
          )}
        </div>
      )}
    </main>
  );
}
