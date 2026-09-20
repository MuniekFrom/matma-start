"use client";

import Link from "next/link";
import { useEffect, useMemo, useState, useSyncExternalStore } from "react";
import { useAuth } from "../../../components/AuthContext";
import { api } from "../../../lib/api";
import {
  currentStreak,
  daysUntil,
  domainProgress,
  domainsForLevel,
  formulaCards,
  initialMaturaState,
  learningLessonsForLevel,
  localDate,
  medalCollection,
  maturaTaskBank,
  mistakeCategoryLabels,
  nextReviewDate,
  normalizeMaturaState,
  readinessScore,
  reasoningChallenges,
  scoreAnswers,
  selectBalancedTasks,
  taskById,
  todayPlan,
  weakestChapters,
  type MaturaAttempt,
  type MaturaLearningLesson,
  type MaturaTask,
  type MaturaTrainingMode,
  type MaturaTrainingState,
  type MistakeCategory,
} from "../../../lib/matura-training";
import styles from "./training.module.css";

type Tab = "start" | "nauka" | "diagnoza" | "plan" | "arkusz" | "zestawy" | "bledy" | "wzory";
type SyncResponse = { stateJson: string; updatedAt: string };
const STORAGE_KEY = "matmastart:matura-training-v1";
const emptySubscribe = () => () => {};
const clientReady = () => true;
const serverReady = () => false;

export function MaturaTrainer() {
  const { user } = useAuth();
  const [state, setState] = useState<MaturaTrainingState>(() => typeof window === "undefined" ? initialMaturaState() : readLocalState());
  const ready = useSyncExternalStore(emptySubscribe, clientReady, serverReady);
  const [tab, setTab] = useState<Tab>("start");
  const [syncStatus, setSyncStatus] = useState("Postęp zapisuje się na tym urządzeniu");
  const [remoteCheckedFor, setRemoteCheckedFor] = useState<number | null>(null);
  const [session, setSession] = useState<{ mode: MaturaTrainingMode; tasks: MaturaTask[]; reveal: boolean; title: string } | null>(null);

  useEffect(() => {
    if (!ready || !user) return;
    let active = true;
    const local = readLocalState();
    api<SyncResponse>("/api/matura/progress").then((remote) => {
      if (!active || !remote.stateJson || remote.stateJson === "{}") return;
      try {
        const remoteState = normalizeMaturaState(JSON.parse(remote.stateJson));
        if (new Date(remoteState.updatedAt).getTime() > new Date(local.updatedAt).getTime()) setState(remoteState);
        setSyncStatus("Postęp jest zsynchronizowany z kontem");
      } catch { setSyncStatus("Postęp zapisuje się lokalnie"); }
    }).catch(() => setSyncStatus("Postęp zapisuje się lokalnie"))
      .finally(() => { if (active) setRemoteCheckedFor(user.id); });
    return () => { active = false; };
  }, [ready, user]);

  useEffect(() => {
    if (!ready) return;
    localStorage.setItem(STORAGE_KEY, JSON.stringify(state));
    if (!user || remoteCheckedFor !== user.id) return;
    const timer = window.setTimeout(() => {
      setSyncStatus("Synchronizuję postęp…");
      api<SyncResponse>("/api/matura/progress", {
        method: "PUT",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({ stateJson: JSON.stringify(state) }),
      }).then(() => setSyncStatus("Postęp jest zsynchronizowany z kontem"))
        .catch(() => setSyncStatus("Postęp zapisany lokalnie — synchronizacja wróci później"));
    }, 800);
    return () => window.clearTimeout(timer);
  }, [state, ready, user, remoteCheckedFor]);

  const progress = useMemo(() => domainProgress(state), [state]);
  const readiness = useMemo(() => readinessScore(state), [state]);
  const plan = useMemo(() => todayPlan(state), [state]);
  const medals = useMemo(() => medalCollection(state), [state]);
  const openMistakes = state.mistakes.filter((item) => !item.resolvedAt);
  const latestDiagnostic = state.diagnostics.at(-1);
  const bestExam = Math.max(0, ...state.exams.map((item) => item.percent));

  function updateState(change: (current: MaturaTrainingState) => MaturaTrainingState) {
    setState((current) => ({ ...change(current), updatedAt: new Date().toISOString() }));
  }

  function finishSession(tasks: MaturaTask[], answers: Record<string, string>, hints: Record<string, number>, elapsed: number) {
    const now = new Date();
    const today = localDate(now);
    const mode = session?.mode ?? "zestaw";
    const attempts: MaturaAttempt[] = tasks.map((task) => ({
      taskId: task.id,
      selected: answers[task.id] ?? "",
      correct: answers[task.id] === task.answer,
      mode,
      hintsUsed: hints[task.id] ?? 0,
      answeredAt: now.toISOString(),
    }));
    const result = scoreAnswers(tasks, answers);
    updateState((current) => {
      const mistakes = [...current.mistakes];
      for (const attempt of attempts) {
        const openIndex = mistakes.findIndex((item) => item.taskId === attempt.taskId && !item.resolvedAt);
        if (!attempt.correct && openIndex < 0) mistakes.push({ taskId: attempt.taskId, category: "METODA", createdAt: now.toISOString(), reviewAfter: nextReviewDate(now), resolvedAt: null });
        if (attempt.correct && mode === "powtórka" && openIndex >= 0) mistakes[openIndex] = { ...mistakes[openIndex], resolvedAt: now.toISOString() };
      }
      const next: MaturaTrainingState = {
        ...current,
        attempts: [...current.attempts, ...attempts].slice(-600),
        mistakes: mistakes.slice(-200),
        activityDates: [...new Set([...current.activityDates, today])].slice(-90),
      };
      if (mode === "diagnoza") next.diagnostics = [...current.diagnostics, {
        completedAt: now.toISOString(), level: current.level, ...result,
        taskIds: tasks.map((task) => task.id), answers,
        weakestChapterIds: weakestChapters(tasks, answers),
      }].slice(-10);
      if (mode === "arkusz") next.exams = [...current.exams, {
        completedAt: now.toISOString(), level: current.level, ...result, durationSeconds: elapsed,
      }].slice(-20);
      return next;
    });
  }

  function startSession(mode: MaturaTrainingMode, tasks: MaturaTask[], reveal: boolean, title: string) {
    setSession({ mode, tasks, reveal, title });
  }

  if (!ready) return <section className={styles.trainerLoading}>Przygotowuję Twój plan…</section>;

  return <>
    <header className={styles.trainerHero}>
      <div className={styles.container}>
        <div className={styles.trainerHeroTop}>
          <div><span className={styles.kicker}>Centrum przygotowań</span><h1>Twój trening<br /><em>do matury.</em></h1><p>Lekcje krok po kroku, diagnoza, plan dnia, arkusze, powtórki błędów i karta wzorów w jednym miejscu.</p></div>
          <div className={styles.readinessDial} style={{ "--readiness": `${readiness * 3.6}deg` } as React.CSSProperties}><div><strong>{readiness}%</strong><span>gotowości</span></div></div>
        </div>
        <div className={styles.trainerStats}>
          <div><strong>{daysUntil(state.examDate)}</strong><span>dni do matury</span></div>
          <div><strong>{currentStreak(state.activityDates)}</strong><span>dni serii</span></div>
          <div><strong>{openMistakes.length}</strong><span>błędów do poprawy</span></div>
          <div><strong>{bestExam}%</strong><span>najlepszy arkusz</span></div>
        </div>
      </div>
    </header>

    <div className={styles.container}>
      <div className={styles.trainerControls}>
        <div className={styles.levelToggle} role="group" aria-label="Poziom matury">
          {(["podstawa", "rozszerzenie"] as const).map((level) => <button key={level} type="button" className={state.level === level ? styles.active : ""} onClick={() => updateState((current) => ({ ...current, level }))}>{level === "podstawa" ? "Poziom podstawowy" : "Poziom rozszerzony"}</button>)}
        </div>
        <span className={styles.syncStatus}>{user ? "☁ " : "⌂ "}{syncStatus}</span>
      </div>
      <nav className={styles.trainerNav} aria-label="Narzędzia maturalne">
        {([ ["start", "Pulpit"], ["nauka", "Nauka"], ["diagnoza", "Diagnoza"], ["plan", "Plan na dziś"], ["arkusz", "Arkusze"], ["zestawy", "Zestawy"], ["bledy", `Błędy ${openMistakes.length}`], ["wzory", "Wzory"] ] as [Tab, string][]).map(([id, label]) => <button key={id} type="button" className={tab === id ? styles.active : ""} onClick={() => { setTab(id); setSession(null); }}>{label}</button>)}
      </nav>

      {session ? <QuizSession key={`${session.mode}-${session.tasks.map((item) => item.id).join("-")}`} {...session} onBack={() => setSession(null)} onComplete={finishSession} /> : <>
        {tab === "start" && <Dashboard state={state} progress={progress} plan={plan} medals={medals} latestDiagnostic={latestDiagnostic?.percent} updateState={updateState} setTab={setTab} startSession={startSession} />}
        {tab === "nauka" && <LearningView state={state} recommendedTasks={plan} updateState={updateState} startSession={startSession} />}
        {tab === "diagnoza" && <DiagnosticIntro state={state} latest={latestDiagnostic?.percent} start={() => startSession("diagnoza", selectBalancedTasks(state.level, state.level === "podstawa" ? 24 : 30, `diagnoza-${Date.now()}`), false, "Diagnoza maturalna")} />}
        {tab === "plan" && <PlanView state={state} tasks={plan} start={() => startSession("plan", plan, true, "Plan na dziś")} updateState={updateState} setTab={setTab} />}
        {tab === "arkusz" && <ExamView state={state} startSession={startSession} />}
        {tab === "zestawy" && <SetsView state={state} startSession={startSession} />}
        {tab === "bledy" && <MistakesView state={state} updateState={updateState} startSession={startSession} />}
        {tab === "wzory" && <FormulaLab state={state} updateState={updateState} />}
      </>}
    </div>
  </>;
}

function readLocalState() {
  try { return normalizeMaturaState(JSON.parse(localStorage.getItem(STORAGE_KEY) ?? "{}")); }
  catch { return initialMaturaState(); }
}

type UpdateState = (change: (current: MaturaTrainingState) => MaturaTrainingState) => void;
type StartSession = (mode: MaturaTrainingMode, tasks: MaturaTask[], reveal: boolean, title: string) => void;

function Dashboard({ state, progress, plan, medals, latestDiagnostic, updateState, setTab, startSession }: {
  state: MaturaTrainingState; progress: ReturnType<typeof domainProgress>; plan: MaturaTask[]; medals: ReturnType<typeof medalCollection>;
  latestDiagnostic?: number; updateState: UpdateState; setTab: (tab: Tab) => void; startSession: StartSession;
}) {
  const weakest = [...progress].sort((a, b) => a.mastery - b.mastery).slice(0, 6);
  const learningTotal = learningLessonsForLevel(state.level).length;
  const learned = learningLessonsForLevel(state.level).filter((lesson) => state.learnedLessonSlugs.includes(lesson.slug)).length;
  return <div className={styles.trainerContent}>
    <section className={styles.learningPathBanner}>
      <div><span>Najpierw zrozum, potem licz</span><h2>Nauka krok po kroku przed ćwiczeniami</h2><p>Każdy temat ma krótkie wyjaśnienie, najważniejszą regułę, rozwiązany przykład i dopiero na końcu zadania.</p></div>
      <div className={styles.learningPathProgress}><strong>{learned}/{learningTotal}</strong><span>ukończonych lekcji</span><button type="button" onClick={() => setTab("nauka")}>{learned ? "Kontynuuj naukę" : "Zacznij naukę"} →</button></div>
    </section>
    <section className={styles.actionGrid}>
      <article className={styles.todayCard}><span>Dzisiaj · {plan.length} zadań</span><h2>Krótki trening dobrany do Ciebie</h2><p>Najpierw wracamy do błędów, potem ćwiczymy najsłabsze działy i utrwalamy starszy materiał.</p><button type="button" onClick={() => startSession("plan", plan, true, "Plan na dziś")}>Rozpocznij plan <b>→</b></button></article>
      <article className={styles.diagnosticCard}><span>Diagnoza</span><h2>{latestDiagnostic == null ? "Sprawdź punkt startu" : `Ostatni wynik: ${latestDiagnostic}%`}</h2><p>Otrzymasz wynik każdego działu i konkretną kolejność dalszej nauki.</p><button type="button" onClick={() => setTab("diagnoza")}>{latestDiagnostic == null ? "Rozpocznij diagnozę" : "Powtórz diagnozę"} <b>→</b></button></article>
    </section>

    <section className={styles.trainingSection}>
      <div className={styles.trainingHeading}><div><span>Mapa umiejętności</span><h2>Od tego zacznij</h2></div><p>Wynik łączy poprawność, samodzielność i liczbę poznanych wariantów.</p></div>
      <div className={styles.domainGrid}>{weakest.map((domain) => <article key={domain.id}><div><span>Klasa {domain.grade} · {domain.level === "rozszerzenie" ? "R" : "P"}</span><strong>{domain.mastery}%</strong></div><h3>{domain.title}</h3><div className={styles.miniProgress}><i style={{ width: `${domain.mastery}%` }} /></div><small>{domain.uniqueTasks} z {domain.taskCount} wariantów rozpoczętych</small><button type="button" onClick={() => startSession("zestaw", selectBalancedTasks(state.level, 6, `${domain.id}-${Date.now()}`, [domain.id]), true, domain.title)}>Ćwicz dział →</button></article>)}</div>
    </section>

    <section className={styles.trainingSection}>
      <div className={styles.trainingHeading}><div><span>Plan powtórek</span><h2>Dopasuj tempo</h2></div><p>Tryb zmienia liczbę i dobór codziennych zadań.</p></div>
      <div className={styles.revisionModes}>{([
        ["regular", "Regularnie", "4 zadania dziennie"], ["30dni", "30 dni", "Systematyczna powtórka działów"], ["7dni", "7 dni", "8 zadań i szybkie tempo"], ["ostatni-dzien", "Ostatni dzień", "Najważniejsze schematy"], ["pulapki", "Pułapki", "Błędy i trudne konstrukcje"],
      ] as const).map(([id, title, copy]) => <button key={id} type="button" className={state.revisionMode === id ? styles.active : ""} onClick={() => updateState((current) => ({ ...current, revisionMode: id }))}><strong>{title}</strong><span>{copy}</span></button>)}</div>
    </section>

    <section className={styles.trainingSection}>
      <div className={styles.trainingHeading}><div><span>Pełne rozwiązanie</span><h2>Ćwicz tok rozumowania</h2></div><p>Ułóż kroki we właściwej kolejności i sprawdź pełny tok uzasadnienia.</p></div>
      <div className={styles.reasoningGrid}>{reasoningChallenges.filter((item) => state.level === "rozszerzenie" || item.level === "podstawa").map((item) => <ReasoningCard key={item.id} item={item} completed={state.reasoningCompleted.includes(item.id)} onComplete={() => updateState((current) => ({ ...current, reasoningCompleted: [...new Set([...current.reasoningCompleted, item.id])] }))} />)}</div>
    </section>

    <section className={styles.trainingSection}>
      <div className={styles.trainingHeading}><div><span>Osiągnięcia</span><h2>Medale maturalne</h2></div><p>{medals.filter((item) => item.earned).length} z {medals.length} zdobytych</p></div>
      <div className={styles.maturaMedals}>{medals.map((medal) => <article key={medal.id} className={medal.earned ? styles.earned : ""}><span>{medal.icon}</span><div><strong>{medal.title}</strong><small>{medal.description}</small></div></article>)}</div>
    </section>

    <section className={styles.settingsCard}><div><span>Ustawienia planu</span><h2>Twój termin i rytm nauki</h2><p>Data oraz liczba wybranych dni zmieniają tempo codziennego zestawu.</p></div><div className={styles.settingsFields}><label><span>Data egzaminu</span><input type="date" value={state.examDate} onChange={(event) => updateState((current) => ({ ...current, examDate: event.target.value }))} /></label><fieldset className={styles.studyDays}><legend>Dni nauki w tygodniu</legend>{([[1, "Pn"], [2, "Wt"], [3, "Śr"], [4, "Cz"], [5, "Pt"], [6, "Sb"], [0, "Nd"]] as const).map(([day, label]) => <button type="button" key={day} className={state.studyDays.includes(day) ? styles.active : ""} onClick={() => updateState((current) => ({ ...current, studyDays: current.studyDays.includes(day) ? (current.studyDays.length > 1 ? current.studyDays.filter((item) => item !== day) : current.studyDays) : [...current.studyDays, day].sort() }))}>{label}</button>)}</fieldset></div></section>
  </div>;
}

function ReasoningCard({ item, completed, onComplete }: { item: (typeof reasoningChallenges)[number]; completed: boolean; onComplete: () => void }) {
  const [selected, setSelected] = useState<number[]>([]);
  const [message, setMessage] = useState("");
  const order = item.steps.map((_, index) => index).reverse();
  function choose(index: number) {
    if (selected.includes(index) || completed) return;
    setSelected((current) => [...current, index]);
    setMessage("");
  }
  function check() {
    const correct = selected.every((value, index) => value === index);
    if (correct && selected.length === item.steps.length) { setMessage("Dobrze — tok rozwiązania jest kompletny."); onComplete(); }
    else setMessage("Kolejność nie jest jeszcze poprawna. Spróbuj od początku.");
  }
  return <details className={completed ? styles.done : ""}><summary><span>{completed ? "✓" : "?"}</span><div><strong>{item.title}</strong><small>{item.task}</small></div></summary><div className={styles.reasoningSelected}><strong>Twoja kolejność</strong>{selected.length ? <ol>{selected.map((index) => <li key={index}>{item.steps[index]}</li>)}</ol> : <p>Wybieraj kroki od pierwszego do ostatniego.</p>}</div><div className={styles.reasoningOptions}>{order.filter((index) => !selected.includes(index)).map((index) => <button type="button" key={index} onClick={() => choose(index)}>{item.steps[index]}</button>)}</div><div className={styles.reasoningActions}><button type="button" onClick={() => { setSelected([]); setMessage(""); }} disabled={!selected.length || completed}>Zacznij od nowa</button><button type="button" className={styles.reasoningCheck} onClick={check} disabled={selected.length !== item.steps.length || completed}>Sprawdź kolejność</button></div>{message && <p className={message.startsWith("Dobrze") ? styles.reasoningSuccess : styles.reasoningError} role="status">{message}</p>}</details>;
}
function LearningView({ state, recommendedTasks, updateState, startSession }: {
  state: MaturaTrainingState; recommendedTasks: MaturaTask[]; updateState: UpdateState; startSession: StartSession;
}) {
  const lessons = learningLessonsForLevel(state.level);
  const recommendedSlugs = new Set(recommendedTasks.map((task) => task.lessonSlug));
  const [query, setQuery] = useState("");
  const [selectedSlug, setSelectedSlug] = useState<string | null>(null);
  const [revealedSteps, setRevealedSteps] = useState(0);
  const selected = lessons.find((lesson) => lesson.slug === selectedSlug);
  const learnedCount = lessons.filter((lesson) => state.learnedLessonSlugs.includes(lesson.slug)).length;

  if (selected) {
    const lessonTasks = maturaTaskBank.filter((task) => task.lessonSlug === selected.slug);
    const learned = state.learnedLessonSlugs.includes(selected.slug);
    const exampleComplete = revealedSteps >= selected.example.steps.length;
    return <div className={styles.trainerContent}>
      <button className={styles.studyBack} type="button" onClick={() => { setSelectedSlug(null); setRevealedSteps(0); }}>← Wróć do spisu nauki</button>
      <section className={styles.studyHero}>
        <div><span>Klasa {selected.grade} · {selected.level === "rozszerzenie" ? "Rozszerzenie" : "Poziom podstawowy"}</span><h2>{selected.title}</h2><p>{selected.intro}</p></div>
        <div className={learned ? styles.lessonDone : styles.lessonInProgress}>{learned ? "✓ Lekcja poznana" : "1. Nauka · 2. Przykład · 3. Ćwiczenia"}</div>
      </section>
      <div className={styles.studyLayout}>
        <article className={styles.conceptCard}>
          <span>Najważniejsza zasada</span><h3>Co trzeba zrozumieć?</h3><p>{selected.rule}</p>
          <div className={styles.studyTip}><strong>Jak o tym myśleć?</strong><p>{selected.intro}</p></div>
          <div className={styles.studyTrap}><strong>Na co uważać?</strong><p>{selected.practices[0]?.explanation}</p></div>
        </article>
        <article className={styles.exampleCard}>
          <span>Przykład rozwiązany krok po kroku</span><h3>{selected.example.task}</h3>
          <ol>{selected.example.steps.slice(0, revealedSteps).map((step, index) => <li key={step}><b>Krok {index + 1}</b><p>{step}</p></li>)}</ol>
          {!exampleComplete ? <button type="button" onClick={() => setRevealedSteps((value) => Math.min(selected.example.steps.length, value + 1))}>{revealedSteps ? "Pokaż kolejny krok" : "Pokaż pierwszy krok"} →</button> : <div className={styles.exampleAnswer}><span>Odpowiedź</span><strong>{selected.example.answer}</strong></div>}
        </article>
      </div>
      <section className={styles.studyFinish}>
        <div><span>Teraz sprawdź zrozumienie</span><h3>{lessonTasks.length} różne zadania z tego tematu</h3><p>Najpierw prześledź wszystkie kroki przykładu. Potem rozwiąż zadania samodzielnie, korzystając z podpowiedzi tylko wtedy, gdy ich potrzebujesz.</p></div>
        <div className={styles.studyActions}>
          <button type="button" disabled={!exampleComplete} className={styles.markLearned} onClick={() => updateState((current) => ({ ...current, learnedLessonSlugs: [...new Set([...current.learnedLessonSlugs, selected.slug])], activityDates: [...new Set([...current.activityDates, localDate(new Date())])].slice(-90) }))}>{learned ? "✓ Lekcja ukończona" : "Oznacz lekcję jako poznaną"}</button>
          <button type="button" disabled={!exampleComplete || !lessonTasks.length} className={styles.startPractice} onClick={() => startSession("zestaw", lessonTasks, true, `Ćwiczenia: ${selected.title}`)}>Ćwicz ten temat →</button>
          <Link href={`/matura/lekcja/${selected.slug}`}>Otwórz pełną stronę lekcji</Link>
        </div>
      </section>
    </div>;
  }

  const visible = lessons
    .filter((lesson) => `${lesson.title} ${lesson.chapterTitle} ${lesson.intro}`.toLowerCase().includes(query.trim().toLowerCase()))
    .sort((a, b) => Number(recommendedSlugs.has(b.slug)) - Number(recommendedSlugs.has(a.slug)) || Number(state.learnedLessonSlugs.includes(a.slug)) - Number(state.learnedLessonSlugs.includes(b.slug)) || a.grade - b.grade);
  return <div className={styles.trainerContent}>
    <section className={styles.toolIntro}><span>Akademia maturalna</span><h2>Najpierw nauka, potem ćwiczenia</h2><p>Wybierz temat i przejdź przez krótką lekcję: wyjaśnienie, zasadę oraz przykład odsłaniany krok po kroku. Zadania pojawią się dopiero po części uczącej.</p><div className={styles.toolFacts}><div><strong>{learnedCount}/{lessons.length}</strong><span>poznanych lekcji</span></div><div><strong>{recommendedSlugs.size}</strong><span>polecane dziś</span></div><div><strong>3</strong><span>zadania po lekcji</span></div></div><input className={styles.formulaSearch} value={query} onChange={(event) => setQuery(event.target.value)} placeholder="Szukaj tematu lub działu…" /></section>
    <div className={styles.learningGrid}>{visible.map((lesson: MaturaLearningLesson) => { const learned = state.learnedLessonSlugs.includes(lesson.slug); const recommended = recommendedSlugs.has(lesson.slug); return <article key={lesson.slug} className={learned ? styles.learnedCard : ""}><div><span>Klasa {lesson.grade} · {lesson.level === "rozszerzenie" ? "R" : "P"}</span>{recommended && <b>Polecane dziś</b>}</div><small>{lesson.chapterTitle}</small><h3>{lesson.title}</h3><p>{lesson.intro}</p><button type="button" onClick={() => { setSelectedSlug(lesson.slug); setRevealedSteps(0); }}>{learned ? "Powtórz lekcję" : "Rozpocznij naukę"} →</button>{learned && <i>✓ Poznane</i>}</article>; })}</div>
    {!visible.length && <section className={styles.emptyTool}><span>⌕</span><h2>Nie znaleziono tematu</h2><p>Spróbuj wpisać nazwę działu, np. funkcje, ciągi albo geometria.</p></section>}
  </div>;
}
function DiagnosticIntro({ state, latest, start }: { state: MaturaTrainingState; latest?: number; start: () => void }) {
  const count = state.level === "podstawa" ? 24 : 30;
  return <section className={styles.toolIntro}><span>Diagnoza maturalna</span><h2>Zobacz, co umiesz, a co wymaga pracy</h2><p>{count} pytań obejmuje wszystkie główne działy. Podczas diagnozy nie pokazujemy poprawnych odpowiedzi, aby raport był wiarygodny.</p><div className={styles.toolFacts}><div><strong>{count}</strong><span>pytań</span></div><div><strong>około {Math.ceil(count * 1.5)}</strong><span>minut</span></div><div><strong>{domainsForLevel(state.level).length}</strong><span>działów</span></div></div>{latest != null && <p className={styles.previousResult}>Ostatni wynik: <strong>{latest}%</strong></p>}<button className={styles.toolPrimary} type="button" onClick={start}>Rozpocznij diagnozę →</button></section>;
}

function PlanView({ state, tasks, start, updateState, setTab }: { state: MaturaTrainingState; tasks: MaturaTask[]; start: () => void; updateState: UpdateState; setTab: (tab: Tab) => void }) {
  return <div className={styles.trainerContent}><section className={styles.toolIntro}><span>Plan na dziś</span><h2>{tasks.length} zadań na około {tasks.length * 3} minut</h2><p>Zestaw jest stały przez cały dzień. Zawiera zaległe powtórki, słabe działy i jedno zadanie utrwalające.</p><div className={styles.toolActions}><button className={styles.secondaryTool} type="button" onClick={() => setTab("nauka")}>Najpierw powtórz teorię</button><button className={styles.toolPrimary} type="button" onClick={start}>Zacznij dzisiejszy trening →</button></div></section><div className={styles.planPreview}>{tasks.map((task, index) => <article key={task.id}><span>{String(index + 1).padStart(2, "0")}</span><div><strong>{task.lessonTitle}</strong><small>{task.chapterTitle} · {task.difficulty}</small></div><b>{task.points} pkt</b></article>)}</div><section className={styles.planModeNote}><strong>Aktywny tryb: {state.revisionMode}</strong><button type="button" onClick={() => updateState((current) => ({ ...current, revisionMode: "regular" }))}>Wróć do regularnego planu</button></section></div>;
}

function ExamView({ state, startSession }: { state: MaturaTrainingState; startSession: StartSession }) {
  const start = (count: number, label: string) => startSession("arkusz", selectBalancedTasks(state.level, count, `arkusz-${Date.now()}`), false, label);
  return <div className={styles.trainerContent}><section className={styles.toolIntro}><span>Symulator arkusza</span><h2>Pracuj bez natychmiastowych podpowiedzi</h2><p>Timer, punktacja i raport działów pojawiają się po oddaniu zestawu. Możesz korzystać z interaktywnej karty wzorów w osobnej zakładce.</p></section><div className={styles.examChoices}><article><span>Rozgrzewka</span><h3>Miniarkusz</h3><strong>10 zadań · około 25 minut</strong><p>Dobry do regularnego sprawdzania postępu w tygodniu.</p><button type="button" onClick={() => start(10, "Miniarkusz maturalny")}>Rozpocznij miniarkusz →</button></article><article className={styles.featured}><span>Pełny trening</span><h3>Arkusz przekrojowy</h3><strong>{state.level === "podstawa" ? 30 : 36} zadań · 180 minut</strong><p>Zadania ze wszystkich działów i punktacja zależna od trudności.</p><button type="button" onClick={() => start(state.level === "podstawa" ? 30 : 36, "Arkusz przekrojowy")}>Uruchom pełny trening →</button></article></div>{state.exams.length > 0 && <section className={styles.historyCard}><h3>Ostatnie wyniki</h3>{[...state.exams].reverse().slice(0, 5).map((exam) => <div key={exam.completedAt}><span>{new Date(exam.completedAt).toLocaleDateString("pl-PL")}</span><strong>{exam.percent}%</strong><small>{exam.points}/{exam.maxPoints} pkt · {Math.round(exam.durationSeconds / 60)} min</small></div>)}</section>}</div>;
}

function SetsView({ state, startSession }: { state: MaturaTrainingState; startSession: StartSession }) {
  const domains = domainsForLevel(state.level);
  return <div className={styles.trainerContent}><section className={styles.toolIntro}><span>Krótkie zestawy</span><h2>Jeden dział w 10–20 minut</h2><p>Każde uruchomienie losuje inną kolejność z banku 192 sprawdzonych ćwiczeń. Odpowiedź i wyjaśnienie zobaczysz od razu.</p></section><div className={styles.setsGrid}>{domains.map((domain) => <article key={domain.id}><span>Klasa {domain.grade} · {domain.level === "rozszerzenie" ? "Rozszerzenie" : "Podstawa"}</span><h3>{domain.title}</h3><p>{domain.taskCount} wariantów w banku</p><button type="button" onClick={() => startSession("zestaw", selectBalancedTasks(state.level, Math.min(6, domain.taskCount), `${domain.id}-${Date.now()}`, [domain.id]), true, domain.title)}>Losuj zestaw →</button></article>)}</div></div>;
}

function MistakesView({ state, updateState, startSession }: { state: MaturaTrainingState; updateState: UpdateState; startSession: StartSession }) {
  const mistakes = [...state.mistakes].reverse();
  if (!mistakes.length) return <section className={styles.emptyTool}><span>✓</span><h2>Zeszyt błędów jest pusty</h2><p>Błędne odpowiedzi z planów, zestawów, diagnoz i arkuszy pojawią się tutaj automatycznie.</p></section>;
  return <div className={styles.trainerContent}><section className={styles.toolIntro}><span>Dziennik błędów</span><h2>Poprawiaj przyczynę, nie tylko wynik</h2><p>Oznacz rodzaj pomyłki. Po dwóch dniach zadanie wróci do planu, a poprawna odpowiedź przeniesie je do opanowanych.</p></section><div className={styles.mistakeList}>{mistakes.map((mistake) => { const task = taskById(mistake.taskId); if (!task) return null; return <article key={`${mistake.taskId}-${mistake.createdAt}`} className={mistake.resolvedAt ? styles.resolved : ""}><div><span>{mistake.resolvedAt ? "✓ Opanowane" : `Powtórka: ${mistake.reviewAfter}`}</span><h3>{task.question}</h3><small>{task.lessonTitle} · {task.chapterTitle}</small></div><label><span>Przyczyna błędu</span><select value={mistake.category} disabled={Boolean(mistake.resolvedAt)} onChange={(event) => updateState((current) => ({ ...current, mistakes: current.mistakes.map((item) => item === mistake ? { ...item, category: event.target.value as MistakeCategory } : item) }))}>{Object.entries(mistakeCategoryLabels).map(([value, label]) => <option value={value} key={value}>{label}</option>)}</select></label>{!mistake.resolvedAt && <button type="button" onClick={() => startSession("powtórka", [task], true, "Powtórka błędu")}>Popraw zadanie →</button>}</article>; })}</div></div>;
}

function FormulaLab({ state, updateState }: { state: MaturaTrainingState; updateState: UpdateState }) {
  const [query, setQuery] = useState("");
  const [quizIndex, setQuizIndex] = useState(0);
  const [quizAnswer, setQuizAnswer] = useState<string | null>(null);
  const visible = formulaCards.filter((item) => `${item.title} ${item.group} ${item.usage}`.toLowerCase().includes(query.toLowerCase()));
  const quiz = formulaCards[quizIndex % formulaCards.length];
  const choices = [quiz, formulaCards[(quizIndex + 5) % formulaCards.length], formulaCards[(quizIndex + 9) % formulaCards.length]];
  return <div className={styles.trainerContent}><section className={styles.toolIntro}><span>Interaktywna karta wzorów</span><h2>Znajdź wzór i naucz się go używać</h2><p>Oznacz opanowane wzory oraz ćwicz szybkie dobieranie narzędzia do problemu. Oficjalne materiały znajdziesz również na <a href="https://bip.cke.gov.pl/artykul/211/1659/egzamin-maturalny-w-formule-2023" target="_blank" rel="noopener noreferrer">stronie CKE</a>.</p><input className={styles.formulaSearch} value={query} onChange={(event) => setQuery(event.target.value)} placeholder="Szukaj wzoru lub działu…" /></section><section className={styles.formulaQuiz}><span>Szybki quiz</span><h3>Którego wzoru użyjesz: {quiz.usage.toLowerCase()}</h3><div>{choices.map((item) => <button type="button" key={item.id} className={quizAnswer === item.id ? (item.id === quiz.id ? styles.correct : styles.incorrect) : ""} onClick={() => setQuizAnswer(item.id)}>{item.title}</button>)}</div>{quizAnswer && <p>{quizAnswer === quiz.id ? "Dobrze!" : `Poprawna odpowiedź: ${quiz.title}.`} <button type="button" onClick={() => { setQuizIndex((value) => value + 1); setQuizAnswer(null); }}>Następne pytanie →</button></p>}</section><div className={styles.formulaGrid}>{visible.map((item) => { const mastered = state.formulasMastered.includes(item.id); return <article key={item.id} className={mastered ? styles.mastered : ""}><span>{item.group}</span><h3>{item.title}</h3><strong>{item.formula}</strong><p>{item.usage}</p><button type="button" onClick={() => updateState((current) => ({ ...current, formulasMastered: mastered ? current.formulasMastered.filter((id) => id !== item.id) : [...current.formulasMastered, item.id] }))}>{mastered ? "✓ Opanowane" : "Oznacz jako opanowane"}</button></article>; })}</div></div>;
}

function QuizSession({ tasks, reveal, title, onBack, onComplete }: { mode: MaturaTrainingMode; tasks: MaturaTask[]; reveal: boolean; title: string; onBack: () => void; onComplete: (tasks: MaturaTask[], answers: Record<string, string>, hints: Record<string, number>, elapsed: number) => void }) {
  const [index, setIndex] = useState(0);
  const [answers, setAnswers] = useState<Record<string, string>>({});
  const [hints, setHints] = useState<Record<string, number>>({});
  const [locked, setLocked] = useState<Record<string, boolean>>({});
  const [finished, setFinished] = useState(false);
  const [seconds, setSeconds] = useState(0);
  const task = tasks[index];
  const selected = answers[task?.id];
  const checked = locked[task?.id];

  useEffect(() => {
    if (finished) return;
    const timer = window.setInterval(() => setSeconds((value) => value + 1), 1000);
    return () => window.clearInterval(timer);
  }, [finished]);

  function choose(option: string) {
    if (checked) return;
    setAnswers((current) => ({ ...current, [task.id]: option }));
    if (reveal) setLocked((current) => ({ ...current, [task.id]: true }));
  }

  function finish() {
    setFinished(true);
    onComplete(tasks, answers, hints, seconds);
  }

  if (finished) {
    const result = scoreAnswers(tasks, answers);
    const wrong = tasks.filter((item) => answers[item.id] !== item.answer);
    const domainResults = [...new Set(tasks.map((item) => item.chapterId))].map((chapterId) => {
      const domainTasks = tasks.filter((item) => item.chapterId === chapterId);
      const correct = domainTasks.filter((item) => answers[item.id] === item.answer).length;
      return { id: chapterId, title: domainTasks[0].chapterTitle, correct, total: domainTasks.length, percent: Math.round(correct * 100 / domainTasks.length) };
    }).sort((a, b) => a.percent - b.percent);
    return <section className={styles.sessionResult}><span>{result.percent >= 70 ? "★" : result.percent >= 50 ? "◆" : "↻"}</span><h2>{result.percent}%</h2><p>{result.correct} z {result.total} odpowiedzi · {result.points} z {result.maxPoints} punktów</p><div className={styles.resultActions}><button type="button" onClick={onBack}>Wróć do centrum</button><Link href={wrong[0] ? `/matura/lekcja/${wrong[0].lessonSlug}` : "/matura"}>{wrong.length ? "Powtórz pierwszą słabą lekcję" : "Zobacz kolejne lekcje"} →</Link></div><div className={styles.resultDomains}><h3>Wynik według działów</h3>{domainResults.map((domain) => <div key={domain.id}><span>{domain.title}</span><i><b style={{ width: `${domain.percent}%` }} /></i><strong>{domain.correct}/{domain.total}</strong></div>)}</div>{wrong.length > 0 && <div className={styles.answerReview}><h3>Odpowiedzi do poprawy</h3>{wrong.map((item) => <article key={item.id}><strong>{item.question}</strong><p>Poprawna odpowiedź: <b>{item.answer}</b></p><small>{item.explanation}</small></article>)}</div>}</section>;
  }

  return <section className={styles.quizShell}>
    <header><button type="button" onClick={onBack}>← Przerwij</button><div><span>{title}</span><h2>Zadanie {index + 1} z {tasks.length}</h2></div><strong>{Math.floor(seconds / 60)}:{String(seconds % 60).padStart(2, "0")}</strong></header>
    <div className={styles.quizProgress}><span style={{ width: `${((index + 1) / tasks.length) * 100}%` }} /></div>
    <div className={styles.quizLayout}>
      <aside><span>Mapa zadań</span><div>{tasks.map((item, itemIndex) => <button type="button" key={item.id} className={`${itemIndex === index ? styles.current : ""} ${answers[item.id] ? styles.answered : ""}`} onClick={() => setIndex(itemIndex)}>{itemIndex + 1}</button>)}</div><p>{Object.keys(answers).length} z {tasks.length} odpowiedzi</p></aside>
      <article className={styles.quizCard}><div className={styles.questionMeta}><span>{task.chapterTitle}</span><b>{task.difficulty} · {task.points} pkt</b></div><h3>{task.question}</h3><div className={styles.quizOptions}>{task.options.map((option) => <button type="button" key={option} className={checked && option === task.answer ? styles.correct : checked && option === selected ? styles.incorrect : selected === option ? styles.selected : ""} onClick={() => choose(option)}>{option}</button>)}</div>{reveal && checked && <div className={selected === task.answer ? styles.goodFeedback : styles.badFeedback}><strong>{selected === task.answer ? "Dobrze!" : "Jeszcze nie."}</strong><p>{task.explanation}</p></div>}<div className={styles.hintBox}><button type="button" disabled={(hints[task.id] ?? 0) >= 3} onClick={() => setHints((current) => ({ ...current, [task.id]: Math.min(3, (current[task.id] ?? 0) + 1) }))}>Podpowiedź {(hints[task.id] ?? 0) + 1}/3</button>{task.hints.slice(0, hints[task.id] ?? 0).map((hint, hintIndex) => <p key={hint}><b>{hintIndex + 1}.</b> {hint}</p>)}</div><footer><button type="button" disabled={index === 0} onClick={() => setIndex((value) => value - 1)}>← Poprzednie</button>{index < tasks.length - 1 ? <button type="button" className={styles.primaryQuiz} disabled={!selected} onClick={() => setIndex((value) => value + 1)}>Następne →</button> : <button type="button" className={styles.primaryQuiz} disabled={Object.keys(answers).length !== tasks.length} onClick={finish}>Zakończ i sprawdź</button>}</footer></article>
    </div>
  </section>;
}
