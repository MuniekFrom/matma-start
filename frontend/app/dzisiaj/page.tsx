"use client";

import Link from "next/link";
import { DailyChallengeTeaser } from "../../components/DailyChallengeTeaser";
import { CSSProperties, useEffect, useMemo, useState } from "react";
import { LearningHeader } from "../../components/LearningHeader";
import { MathText } from "../../components/MathText";
import { useAuth } from "../../components/AuthContext";
import { api, DailyPlan, DailyPlanTask } from "../../lib/api";

function difficultyLabel(difficulty: DailyPlanTask["difficulty"]) {
  if (difficulty === "EASY") return "Łagodne";
  if (difficulty === "HARD") return "Wyzwanie";
  return "Średnie";
}

function formatDate(date: string) {
  return new Intl.DateTimeFormat("pl-PL", {
    weekday: "long",
    day: "numeric",
    month: "long",
  }).format(new Date(`${date}T12:00:00`));
}

function reviewDateLabel(date: string) {
  const target = new Date(`${date}T12:00:00`);
  const today = new Date();
  today.setHours(12, 0, 0, 0);
  const difference = Math.round((target.getTime() - today.getTime()) / 86_400_000);
  if (difference === 0) return "dzisiaj";
  if (difference === 1) return "jutro";
  return new Intl.DateTimeFormat("pl-PL", { day: "numeric", month: "long" }).format(target);
}

export default function TodayPage() {
  const { user, loading } = useAuth();
  const [plan, setPlan] = useState<DailyPlan | null>(null);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    if (loading || !user) return;
    api<DailyPlan>("/api/progress/today")
      .then(setPlan)
      .catch((reason) => setError(reason instanceof Error ? reason.message : "Nie udało się przygotować planu na dziś."));
  }, [loading, user]);

  const progress = plan?.totalTasks
    ? Math.round((plan.completedTasks / plan.totalTasks) * 100)
    : 0;
  const nextTask = useMemo(() => plan?.tasks.find((task) => !task.completed) ?? null, [plan]);
  const progressStyle = { "--today-progress": `${progress}%` } as CSSProperties;

  return (
    <main className="edu-app edu-today-page">
      <LearningHeader />
      <DailyChallengeTeaser />

      {!loading && !user && (
        <section className="edu-login-required">
          <span>◇</span>
          <h1>Zaloguj się, aby otrzymać plan</h1>
          <p>Codzienny zestaw korzysta z Twojej diagnozy, błędów i zapisanych postępów.</p>
          <Link href="/logowanie">Zaloguj się i zacznij →</Link>
        </section>
      )}

      {(loading || (user && !plan && !error)) && <div className="edu-state">Układam Twój plan na dziś…</div>}

      {error && (
        <div className="edu-container">
          <div className="edu-alert"><strong>Nie udało się przygotować planu.</strong><p>{error}</p></div>
        </div>
      )}

      {user && plan?.requiresGrade && (
        <section className="edu-login-required">
          <span>4</span>
          <h1>Najpierw wybierz swoją klasę</h1>
          <p>Dzięki temu zadania będą zgodne z materiałem, którego obecnie się uczysz.</p>
          <Link href="/profil">Ustaw klasę w profilu →</Link>
        </section>
      )}

      {user && plan && !plan.requiresGrade && (
        <>
          <section className="edu-today-hero">
            <div className="edu-container edu-today-hero-inner">
              <div className="edu-today-hero-copy">
                <span>Plan nauki · {formatDate(plan.date)}</span>
                <h1>Twój plan<br /><em>na dzisiaj</em></h1>
                <p>{plan.summary}</p>
                <div className="edu-today-facts">
                  <span><b>{plan.totalTasks}</b> zadań</span>
                  <span><b>około {plan.estimatedMinutes}</b> minut</span>
                  <span><b>klasa {plan.gradeNumber}</b></span>
                </div>
              </div>

              <aside className="edu-today-progress-card">
                <div className="edu-today-ring" style={progressStyle} aria-label={`Wykonano ${progress}% planu`}>
                  <span>{progress}%</span>
                </div>
                <div>
                  <small>Dzisiejszy postęp</small>
                  <strong>{plan.completedTasks} z {plan.totalTasks} wykonanych</strong>
                  <p>{plan.completedTasks === plan.totalTasks ? "Plan zakończony — świetna robota." : "Każda próba przybliża Cię do celu."}</p>
                </div>
              </aside>
            </div>
          </section>

          <section className="edu-container edu-today-content">
            {nextTask ? (
              <div className="edu-today-next">
                <div><small>Następny krok</small><strong>{nextTask.lessonTitle}</strong><p>{nextTask.reason}</p></div>
                <Link href={`/cwiczenia/${nextTask.lessonId}?poziom=adaptive&nr=1&plan=dzienny&zadanie=${encodeURIComponent(nextTask.exerciseId)}`}>Kontynuuj plan →</Link>
              </div>
            ) : (
              <div className="edu-today-complete">
                <span>✓</span>
                <div><small>Plan wykonany</small><h2>Na dzisiaj wszystko gotowe</h2><p>Możesz odpocząć albo wybrać dowolną lekcję do dodatkowej powtórki.</p></div>
                <Link href={`/#klasy`}>Wybierz dodatkowy temat →</Link>
              </div>
            )}

            <div className="edu-today-heading">
              <div><span>Twoja kolejność</span><h2>Zadania dobrane z historii nauki</h2></div>
              <p>Najpierw poprawiasz najważniejsze braki, później przechodzisz do bieżącego materiału i krótkiej powtórki.</p>
            </div>

            <section className="edu-spaced-review-guide" aria-label="Jak działają inteligentne powtórki">
              <div className="edu-spaced-review-copy">
                <span>Inteligentne powtórki</span>
                <h3>Wracamy do materiału, zanim zdążysz go zapomnieć</h3>
                <p>Poprawne odpowiedzi wydłużają przerwę. Błąd skraca ją i przywraca temat już następnego dnia.</p>
              </div>
              <ol>
                {[1, 3, 7, 14].map((days, index) => (
                  <li key={days}><span>{index + 1}</span><b>{days}</b><small>{days === 1 ? "dzień" : "dni"}</small></li>
                ))}
              </ol>
            </section>

            <div className="edu-today-task-list">
              {plan.tasks.map((task) => (
                <article key={task.exerciseId} className={`edu-today-task ${task.completed ? "is-complete" : ""}`}>
                  <div className="edu-today-task-number">{task.completed ? "✓" : String(task.number).padStart(2, "0")}</div>
                  <div className="edu-today-task-copy">
                    <div className="edu-today-task-meta">
                      <span className={`source-${task.source.toLowerCase()}`}>{task.sourceLabel}</span>
                      <small>{task.topicTitle} · {difficultyLabel(task.difficulty)}</small>
                    </div>
                    <h3>{task.lessonTitle}</h3>
                    <p className="edu-today-question"><MathText text={task.question} /></p>
                    <p className="edu-today-reason"><span>Dlaczego?</span> {task.reason}</p>
                    {task.nextReviewDate && (
                      <p className="edu-today-review-date">
                        <span>↻</span>
                        {task.completed
                          ? `Następna powtórka: ${reviewDateLabel(task.nextReviewDate)}`
                          : task.source === "SPACED_REVIEW"
                            ? `Termin powtórki: ${reviewDateLabel(task.nextReviewDate)}`
                            : `Zaplanowany powrót: ${reviewDateLabel(task.nextReviewDate)}`}
                      </p>
                    )}
                  </div>
                  <div className="edu-today-task-action">
                    {task.completed && <small>{task.correctToday ? "Poprawnie wykonane" : "Próba zapisana"}</small>}
                    <Link href={`/cwiczenia/${task.lessonId}?poziom=adaptive&nr=1&plan=dzienny&zadanie=${encodeURIComponent(task.exerciseId)}`}>
                      {task.completed ? "Powtórz" : "Rozwiąż zadanie"} <span>→</span>
                    </Link>
                  </div>
                </article>
              ))}
            </div>

            <aside className="edu-today-method">
              <span>i</span>
              <div><small>Jak działa dobór?</small><p>Plan jest ustalany raz dziennie. Najpierw wybiera powtórki, których termin już nadszedł, a następnie korzysta z błędów, diagnozy i bieżącego materiału ucznia.</p></div>
            </aside>
          </section>
        </>
      )}
    </main>
  );
}
