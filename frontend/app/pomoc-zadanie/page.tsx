"use client";

import Link from "next/link";
import { FormEvent, useEffect, useRef, useState } from "react";
import { LearningHeader } from "../../components/LearningHeader";
import { useAuth } from "../../components/AuthContext";
import { api } from "../../lib/api";

type HelpResponse = {
  id: number;
  question: string;
  topic: string;
  title: string;
  steps: string[];
  answer: string;
  similarQuestion: string;
  similarQuestions?: string[];
  createdAt: string;
  remainingToday: number;
  supported: boolean;
  confidence?: "HIGH" | "CHECK" | "INSUFFICIENT";
};

type AttemptResponse = {
  status: "CORRECT" | "ALMOST" | "INCORRECT";
  title: string;
  message: string;
  nextHint: string;
};

type FeedbackType = "WRONG_ANSWER" | "UNCLEAR_EXPLANATION" | "UNSUPPORTED_TYPE";

type FeedbackResponse = {
  requestId: number;
  type: FeedbackType;
  message: string;
  reportedAt: string;
};

type HistoryResponse = {
  requests: HelpResponse[];
  remainingToday: number;
};

const examples = [
  "Ile to 20% z liczby 50?",
  "Rozwiąż równanie x + 7 = 19",
  "Prostokąt ma boki 6 cm i 4 cm. Oblicz pole.",
  "Kasia miała 18 naklejek i dostała 7. Ile ma teraz?",
  "Mama kupiła 4 paczki po 6 jogurtów i 3 pojedyncze jogurty. Ile kupiła razem?",
  "Po podwyżce o 20% cena wynosi 600 zł. Jaka była wcześniej?",
  "Zajęcia trwały od 08:35 do 10:05. Ile czasu trwały?",
  "Podziel 560 w stosunku 3:5. Podaj mniejszą część."
];

const confidenceInfo = {
  HIGH: { label: "Wysoka pewność", detail: "Wynik przeszedł dodatkową kontrolę obliczeń.", icon: "✓" },
  CHECK: { label: "Sprawdź dla pewności", detail: "Rozwiązanie jest logiczne, ale warto porównać je z zeszytem.", icon: "!" },
  INSUFFICIENT: { label: "Brak wystarczających danych", detail: "Nie zgaduję wyniku, gdy treść nie jest jednoznaczna.", icon: "i" },
} as const;

export default function MathHelpPage() {
  const { user, loading } = useAuth();
  const [question, setQuestion] = useState("");
  const [result, setResult] = useState<HelpResponse | null>(null);
  const [history, setHistory] = useState<HelpResponse[]>([]);
  const [remaining, setRemaining] = useState(10);
  const [working, setWorking] = useState(false);
  const [visibleStepCount, setVisibleStepCount] = useState(0);
  const [showAnswer, setShowAnswer] = useState(false);
  const [attempt, setAttempt] = useState("");
  const [attemptResult, setAttemptResult] = useState<AttemptResponse | null>(null);
  const [checkingAttempt, setCheckingAttempt] = useState(false);
  const [feedbackOpen, setFeedbackOpen] = useState(false);
  const [feedbackType, setFeedbackType] = useState<FeedbackType>("WRONG_ANSWER");
  const [feedbackComment, setFeedbackComment] = useState("");
  const [feedbackWorking, setFeedbackWorking] = useState(false);
  const [feedbackSent, setFeedbackSent] = useState<string | null>(null);
  const [feedbackError, setFeedbackError] = useState<string | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [deletingHistoryId, setDeletingHistoryId] = useState<number | null>(null);
  const formRef = useRef<HTMLElement>(null);
  const resultRef = useRef<HTMLElement>(null);

  useEffect(() => {
    if (!user) return;
    api<HistoryResponse>("/api/math-help/history")
      .then((data) => {
        setHistory(data.requests);
        setRemaining(data.remainingToday);
      })
      .catch(() => undefined);
  }, [user]);

  useEffect(() => {
    if (!result) return;
    resultRef.current?.scrollIntoView({ behavior: "smooth", block: "start" });
  }, [result]);

  const submit = async (event: FormEvent) => {
    event.preventDefault();
    if (!question.trim() || working) return;

    setWorking(true);
    setError(null);
    setResult(null);

    try {
      const response = await api<HelpResponse>("/api/math-help", {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({ question })
      });
      setResult(response);
      setVisibleStepCount(response.supported ? 0 : response.steps.length);
      setShowAnswer(!response.supported);
      setAttempt("");
      setAttemptResult(null);
      setFeedbackOpen(false);
      setFeedbackType("WRONG_ANSWER");
      setFeedbackComment("");
      setFeedbackSent(null);
      setFeedbackError(null);
      setHistory((current) => [response, ...current.filter((item) => item.id !== response.id)].slice(0, 20));
      setRemaining(response.remainingToday);
    } catch (reason) {
      setError(reason instanceof Error ? reason.message : "Nie udało się przygotować podpowiedzi.");
    } finally {
      setWorking(false);
    }
  };

  const selectSimilarQuestion = (value: string) => {
    setQuestion(value.replace(/^Spróbuj:\s*/i, ""));
    setResult(null);
    setError(null);
    window.setTimeout(() => formRef.current?.scrollIntoView({ behavior: "smooth", block: "center" }), 0);
  };

  const checkAttempt = async () => {
    if (!result?.supported || !attempt.trim() || checkingAttempt) return;
    setCheckingAttempt(true);
    setAttemptResult(null);
    try {
      const response = await api<AttemptResponse>(`/api/math-help/${result.id}/check`, {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({ attempt })
      });
      setAttemptResult(response);
      if (response.status === "CORRECT") setShowAnswer(true);
    } catch (reason) {
      setError(reason instanceof Error ? reason.message : "Nie udało się sprawdzić rozwiązania.");
    } finally {
      setCheckingAttempt(false);
    }
  };

  const submitFeedback = async (event: FormEvent) => {
    event.preventDefault();
    if (!result || feedbackWorking) return;
    setFeedbackWorking(true);
    setFeedbackError(null);
    try {
      const response = await api<FeedbackResponse>(`/api/math-help/${result.id}/feedback`, {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({ type: feedbackType, comment: feedbackComment.trim() || null })
      });
      setFeedbackSent(response.message);
      setFeedbackOpen(false);
    } catch (reason) {
      setFeedbackError(reason instanceof Error ? reason.message : "Nie udało się zapisać zgłoszenia.");
    } finally {
      setFeedbackWorking(false);
    }
  };

  const clearHistory = async () => {
    if (!window.confirm("Usunąć całą historię pomocy?")) return;
    try {
      await api<void>("/api/math-help/history", { method: "DELETE" });
      setHistory([]);
      setResult(null);
    } catch (reason) {
      setError(reason instanceof Error ? reason.message : "Nie udało się usunąć historii.");
    }
  };
  const deleteHistoryItem = async (item: HelpResponse) => {
    if (deletingHistoryId !== null || !window.confirm("Usunąć wybrane zadanie z historii?")) return;
    setDeletingHistoryId(item.id);
    setError(null);
    try {
      await api<void>("/api/math-help/history/" + item.id, { method: "DELETE" });
      setHistory((current) => current.filter((entry) => entry.id !== item.id));
      if (result?.id === item.id) setResult(null);
    } catch (reason) {
      setError(reason instanceof Error ? reason.message : "Nie udało się usunąć tego zadania.");
    } finally {
      setDeletingHistoryId(null);
    }
  };

  if (loading) {
    return <main className="edu-app"><LearningHeader /><div className="edu-state">Ładuję pomoc z zadaniem…</div></main>;
  }

  if (!user) {
    return <main className="edu-app"><LearningHeader /><section className="edu-login-required"><span>?</span><h1>Zaloguj się, aby skorzystać z pomocy</h1><p>Twoje pytania i rozwiązania zapisują się na koncie. Każde konto ma 10 bezpłatnych zapytań w ruchomym oknie 24 godzin.</p><Link href="/logowanie">Zaloguj się i zacznij →</Link></section></main>;
  }

  return <main className="edu-app edu-math-help-page">
    <LearningHeader />

    <section className="edu-math-help-hero">
      <div className="edu-container">
        <span>Pomoc z zadaniem</span>
        <h1>Zrozum rozwiązanie,<br /><em>krok po kroku.</em></h1>
        <p>Możesz wpisać działanie albo pełną treść zadania z klas 1–8. Asystent rozpoznaje naturalny język i działa bez zewnętrznego, płatnego AI.</p>
        <div className="edu-math-help-limit"><b>{remaining}</b><span>z 10 pytań pozostało<br /><small>odnawia się po 24 godzinach</small></span></div>
      </div>
    </section>

    <div className="edu-container edu-math-help-content">
      <section ref={formRef} className="edu-math-help-card">
        <div className="edu-math-help-card-heading"><div><small>Zadaj pytanie</small><h2>Napisz zadanie tak, jak masz je w zeszycie</h2></div><span>π</span></div>
        <form onSubmit={submit}>
          <label>
            <span>Treść zadania</span>
            <textarea
              value={question}
              onChange={(event) => setQuestion(event.target.value)}
              maxLength={1000}
              placeholder="Np. Ile to 20% z liczby 50? Albo: Ania miała 24 cukierki i oddała 9. Ile jej zostało?"
            />
            <small>{question.length}/1000</small>
          </label>
          {error && <div className="edu-form-error"><span>!</span><p>{error}</p></div>}
          <button type="submit" disabled={working || !question.trim() || remaining === 0}>
            {working ? "Czytam zadanie i układam rozwiązanie…" : remaining === 0 ? "Limit wykorzystany" : "Pokaż rozwiązanie →"}
          </button>
        </form>
        <div className="edu-math-help-examples">
          <small>Możesz kliknąć przykład</small>
          <div>{examples.map((example) => <button key={example} type="button" onClick={() => setQuestion(example)}>{example}</button>)}</div>
        </div>
      </section>

      {result && <section ref={resultRef} className={"edu-math-help-result" + (result.supported ? "" : " is-unsupported")} aria-live="polite">
        {(() => {
          const confidence = result.confidence ?? (result.supported ? "CHECK" : "INSUFFICIENT");
          return <>
        <header>
          <div>
            <small>{result.supported ? result.topic : result.title.includes("brakuje znaku równości") ? "Treść równania jest niepełna" : "Tego typu jeszcze nie obsługuję"}</small>
            <h2>{result.title}</h2>
            <p>{result.question}</p>
          </div>
          <span>{result.supported ? "✓" : "i"}</span>
        </header>

        <div className={`edu-math-help-confidence is-${confidence.toLowerCase()}`}>
          <span>{confidenceInfo[confidence].icon}</span>
          <div><strong>{confidenceInfo[confidence].label}</strong><small>{confidenceInfo[confidence].detail}</small></div>
        </div>

        {result.supported && visibleStepCount === 0 && <div className="edu-math-help-coach-intro">
          <span>1</span>
          <div><strong>Najpierw spróbuj samodzielnie</strong><p>Wpisz swoje obliczenia poniżej albo odsłoń tylko jedną wskazówkę. Odpowiedź pozostanie ukryta.</p></div>
        </div>}

        <div className="edu-math-help-result-steps">
          <h3>{result.supported ? "Podpowiedzi krok po kroku" : result.title.includes("brakuje znaku równości") ? "Co można zrobić z tym zapisem" : "Dlaczego nie podaję wyniku"}</h3>
          {visibleStepCount > 0
            ? <ol>{result.steps.slice(0, visibleStepCount).map((step, index) => <li key={index}><span>{index + 1}</span><p>{step}</p></li>)}</ol>
            : result.supported && <p className="edu-math-help-hidden-note">Nie odsłoniłeś jeszcze żadnej podpowiedzi.</p>}
          {result.supported && <div className="edu-math-help-step-actions">
            {visibleStepCount < result.steps.length && <button type="button" onClick={() => setVisibleStepCount((current) => Math.min(result.steps.length, current + 1))}>
              {visibleStepCount === 0 ? "Pokaż pierwszą podpowiedź" : "Pokaż następną podpowiedź"}
            </button>}
            {(visibleStepCount < result.steps.length || !showAnswer) && <button type="button" className="is-secondary" onClick={() => { setVisibleStepCount(result.steps.length); setShowAnswer(true); }}>Pokaż całe rozwiązanie</button>}
            {visibleStepCount === result.steps.length && !showAnswer && <button type="button" onClick={() => setShowAnswer(true)}>Pokaż odpowiedź</button>}
          </div>}
        </div>

        {result.supported && <section className="edu-math-help-attempt">
          <div><small>Sprawdź siebie</small><h3>Wpisz własne obliczenia lub odpowiedź</h3><p>Możesz zapisać kilka działań — każde w osobnym wierszu.</p></div>
          <form onSubmit={(event) => { event.preventDefault(); void checkAttempt(); }}>
            <textarea value={attempt} onChange={(event) => { setAttempt(event.target.value); setAttemptResult(null); }} maxLength={2000} placeholder="Np. 18 + 7 = 25, więc odpowiedź to 25." />
            <button type="submit" disabled={!attempt.trim() || checkingAttempt}>{checkingAttempt ? "Sprawdzam…" : "Sprawdź moje rozwiązanie"}</button>
          </form>
          {attemptResult && <div className={`edu-math-help-attempt-feedback is-${attemptResult.status.toLowerCase()}`}>
            <strong>{attemptResult.title}</strong><p>{attemptResult.message}</p><span>{attemptResult.nextHint}</span>
          </div>}
        </section>}

        {(!result.supported || showAnswer) ? <div className="edu-math-help-final-answer">
          <small>{result.supported ? "Odpowiedź" : "Informacja"}</small>
          <strong>{result.answer}</strong>
        </div> : <div className="edu-math-help-answer-locked"><span>?</span><p><strong>Odpowiedź jest jeszcze ukryta</strong><br />Spróbuj samodzielnie albo odsłaniaj kolejne podpowiedzi.</p></div>}

        {showAnswer && <section className="edu-math-help-feedback">
          <div>
            <small>Kontrola jakości</small>
            <h3>{result.supported ? "Coś się nie zgadza?" : "Nie rozpoznaję tego zadania?"}</h3>
            <p>{result.supported ? "Zgłoś błędny wynik lub niejasne wyjaśnienie. Zapiszemy dokładnie to zadanie do ręcznego sprawdzenia." : "Zgłoś, jeśli zadanie z klas 1–8 powinno być obsługiwane albo wymaga innego sposobu rozwiązania."}</p>
          </div>
          {feedbackSent ? <div className="edu-math-help-feedback-success" role="status"><span>✓</span><p>{feedbackSent}</p><button type="button" onClick={() => { setFeedbackSent(null); setFeedbackOpen(true); }}>Zmień zgłoszenie</button></div> : <>
            {!feedbackOpen && <button className="edu-math-help-report-button" type="button" onClick={() => setFeedbackOpen(true)}>Zgłoś problem z rozwiązaniem</button>}
            {feedbackOpen && <form onSubmit={submitFeedback}>
              <fieldset>
                <legend>Co wymaga poprawy?</legend>
                <label className={feedbackType === "WRONG_ANSWER" ? "is-selected" : ""}>
                  <input type="radio" name="feedbackType" value="WRONG_ANSWER" checked={feedbackType === "WRONG_ANSWER"} onChange={() => setFeedbackType("WRONG_ANSWER")} />
                  <span><strong>Wynik jest błędny</strong><small>Obliczenia albo odpowiedź nie zgadzają się z zadaniem.</small></span>
                </label>
                <label className={feedbackType === "UNCLEAR_EXPLANATION" ? "is-selected" : ""}>
                  <input type="radio" name="feedbackType" value="UNCLEAR_EXPLANATION" checked={feedbackType === "UNCLEAR_EXPLANATION"} onChange={() => setFeedbackType("UNCLEAR_EXPLANATION")} />
                  <span><strong>Wyjaśnienie jest niejasne</strong><small>Wynik może być dobry, ale kroki trudno zrozumieć.</small></span>
                </label>
                {!result.supported && <label className={feedbackType === "UNSUPPORTED_TYPE" ? "is-selected" : ""}>
                  <input type="radio" name="feedbackType" value="UNSUPPORTED_TYPE" checked={feedbackType === "UNSUPPORTED_TYPE"} onChange={() => setFeedbackType("UNSUPPORTED_TYPE")} />
                  <span><strong>Asystent nie rozpoznał typu zadania</strong><small>To zadanie powinno być dostępne, ale asystent nie podał rozwiązania.</small></span>
                </label>}
              </fieldset>
              <label className="edu-math-help-feedback-comment">
                <span>Co dokładnie zauważyłeś? <small>(opcjonalnie)</small></span>
                <textarea value={feedbackComment} onChange={(event) => setFeedbackComment(event.target.value)} maxLength={500} placeholder="Np. w drugim kroku powinno być odejmowanie, a nie dodawanie." />
                <small>{feedbackComment.length}/500</small>
              </label>
              {feedbackError && <p className="edu-math-help-feedback-error" role="alert">{feedbackError}</p>}
              <div className="edu-math-help-feedback-actions">
                <button type="button" onClick={() => { setFeedbackOpen(false); setFeedbackError(null); }}>Anuluj</button>
                <button type="submit" disabled={feedbackWorking}>{feedbackWorking ? "Zapisuję…" : "Wyślij zgłoszenie"}</button>
              </div>
            </form>}
          </>}
        </section>}

        {result.supported && showAnswer && <section className="edu-math-help-similar">
          <header><div><small>Trening tego samego sposobu</small><h3>Wybierz podobne zadanie</h3></div><span>3 warianty</span></header>
          <div>{(result.similarQuestions?.length ? result.similarQuestions : [result.similarQuestion]).map((similar, index) => <article key={similar}>
            <span>{index + 1}</span><p>{similar}</p><button type="button" onClick={() => selectSimilarQuestion(similar)}>Rozwiąż samodzielnie →</button>
          </article>)}</div>
        </section>}

        {!result.supported && <aside>
          <div><small>Przykład poprawnego pytania</small><strong>{result.similarQuestion}</strong></div>
          <button type="button" onClick={() => selectSimilarQuestion(result.similarQuestion)}>Wstaw przykład</button>
        </aside>}
          </>;
        })()}
      </section>}

      <section className="edu-math-help-scope">
        <div><span>✓</span><div><strong>Więcej rodzajów zadań</strong><p>Działania i zadania tekstowe: zakupy, czas, wiek, proporcje, procenty, ułamki, równania, statystyka oraz geometria.</p></div></div>
        <div><span>↻</span><div><strong>Podobne zadanie do ćwiczeń</strong><p>Po rozwiązaniu dostaniesz nowe liczby, aby przećwiczyć ten sam sposób samodzielnie.</p></div></div>
      </section>

      {history.length > 0 && <section className="edu-math-help-history">
        <header><div><small>Twoja historia</small><h2>Poprzednie rozwiązania</h2></div><button type="button" onClick={clearHistory}>Wyczyść historię</button></header>
        <div className="edu-math-help-history-list">{history.map((item) => <article className="edu-math-help-history-item" key={item.id}>
          <details>
            <summary><span>{item.supported ? "✓" : "i"}</span><div><strong>{item.question}</strong><small>{item.title}</small></div><b>⌄</b></summary>
            <div className="edu-math-help-answer"><ol>{item.steps.map((step, index) => <li key={index}>{step}</li>)}</ol><p><strong>Odpowiedź:</strong> {item.answer}</p><aside><small>Podobne zadanie</small><span>{item.similarQuestion}</span></aside></div>
          </details>
          <button
            className="edu-math-help-history-delete"
            type="button"
            onClick={() => void deleteHistoryItem(item)}
            disabled={deletingHistoryId !== null}
            aria-label={"Usuń zadanie z historii: " + item.question}
          >
            {deletingHistoryId === item.id ? "Usuwam…" : "Usuń"}
          </button>
        </article>)}</div>
      </section>}
    </div>
  </main>;
}

