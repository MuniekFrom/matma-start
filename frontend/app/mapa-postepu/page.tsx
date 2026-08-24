"use client";

import Link from "next/link";
import { CSSProperties, useEffect, useMemo, useState } from "react";
import { useAuth } from "../../components/AuthContext";
import { LearningHeader } from "../../components/LearningHeader";
import { api, ProgressMap, ProgressMapStatus } from "../../lib/api";

const STATUS_COPY: Record<ProgressMapStatus, { label: string; short: string; description: string; symbol: string }> = {
  NOT_STARTED: { label: "Nie rozpoczęto", short: "Czeka", description: "Lekcja czeka na pierwszy krok", symbol: "○" },
  LEARNING: { label: "Uczę się", short: "W toku", description: "Wynik rośnie wraz z ćwiczeniami", symbol: "→" },
  REVIEW: { label: "Do powtórki", short: "Powtórka", description: "Warto wrócić do wyjaśnienia", symbol: "↻" },
  MASTERED: { label: "Opanowano", short: "Umiem", description: "Materiał jest dobrze opanowany", symbol: "✓" },
  EXPERT: { label: "Mistrzostwo", short: "Mistrz", description: "Bardzo dobry wynik potwierdzony powtórką", symbol: "★" },
};

function lessonAction(status: ProgressMapStatus) {
  if (status === "REVIEW") return "Powtórz";
  if (status === "NOT_STARTED") return "Rozpocznij";
  if (status === "EXPERT") return "Utrwal";
  return "Ćwicz";
}

export default function ProgressMapPage() {
  const { user, loading: authLoading } = useAuth();
  const [gradeOverride, setGradeOverride] = useState<number | null>(null);
  const selectedGrade = gradeOverride ?? user?.gradeNumber ?? 1;
  const [mapState, setMapState] = useState<{ gradeNumber: number; data: ProgressMap | null; error: string | null } | null>(null);
  const [expandedTopics, setExpandedTopics] = useState<string[]>([]);

  const progressMap = mapState?.gradeNumber === selectedGrade ? mapState.data : null;
  const loading = Boolean(user) && mapState?.gradeNumber !== selectedGrade;
  const error = mapState?.gradeNumber === selectedGrade ? mapState.error : null;

  useEffect(() => {
    if (!user) return;
    let active = true;
    api<ProgressMap>(`/api/progress/map?gradeNumber=${selectedGrade}`)
      .then((data) => {
        if (!active) return;
        setMapState({ gradeNumber: selectedGrade, data, error: null });
        const firstOpen = data.recommendedTopicId ?? data.topics[0]?.topicId;
        setExpandedTopics(firstOpen ? [firstOpen] : []);
      })
      .catch((reason) => {
        if (!active) return;
        setMapState({
          gradeNumber: selectedGrade,
          data: null,
          error: reason instanceof Error ? reason.message : "Nie udało się pobrać mapy postępu.",
        });
      });
    return () => { active = false; };
  }, [selectedGrade, user]);

  const statusCounts = useMemo(() => progressMap ? [
    { status: "EXPERT" as const, count: progressMap.expertLessons },
    { status: "MASTERED" as const, count: progressMap.masteredLessons },
    { status: "LEARNING" as const, count: progressMap.learningLessons },
    { status: "REVIEW" as const, count: progressMap.reviewLessons },
    { status: "NOT_STARTED" as const, count: progressMap.notStartedLessons },
  ] : [], [progressMap]);

  const toggleTopic = (topicId: string) => {
    setExpandedTopics((current) => current.includes(topicId)
      ? current.filter((id) => id !== topicId)
      : [...current, topicId]);
  };

  if (authLoading) {
    return <main className="edu-app edu-progress-map-page"><LearningHeader /><div className="edu-state">Przygotowuję Twoją mapę…</div></main>;
  }

  if (!user) {
    return (
      <main className="edu-app edu-progress-map-page">
        <LearningHeader />
        <section className="edu-login-required">
          <span>◎</span>
          <h1>Zaloguj się, aby otworzyć mapę postępu</h1>
          <p>Mapa łączy wyniki lekcji i testów oraz wskazuje najlepszy kolejny krok.</p>
          <Link href="/logowanie">Przejdź do logowania →</Link>
        </section>
      </main>
    );
  }

  const progressStyle = { "--map-progress": `${progressMap?.progressPercent ?? 0}%` } as CSSProperties;

  return (
    <main className="edu-app edu-progress-map-page">
      <LearningHeader />

      <section className="edu-map-hero">
        <div className="edu-container edu-map-hero-inner">
          <div className="edu-map-hero-copy">
            <span>Twoja ścieżka nauki</span>
            <h1>Mapa postępu<br /><em>klasa {selectedGrade}</em></h1>
            <p>Zobacz cały program w jednym miejscu. Każda lekcja pokazuje, co już umiesz i czego warto nauczyć się teraz.</p>
          </div>
          <aside className="edu-map-overall-card">
            <div className="edu-map-ring" style={progressStyle}><span>{progressMap?.progressPercent ?? 0}%</span></div>
            <div><small>Opanowanie programu</small><strong>{progressMap?.completedLessons ?? 0} z {progressMap?.totalLessons ?? 0} lekcji</strong><p>Wynik uwzględnia jakość odpowiedzi, nie tylko ukończenie.</p></div>
          </aside>
        </div>
      </section>

      <section className="edu-map-grade-bar">
        <div className="edu-container">
          <div><small>Wybierz program</small><strong>Klasa</strong></div>
          <div className="edu-map-grade-tabs" role="tablist" aria-label="Wybierz klasę">
            {Array.from({ length: 8 }, (_, index) => index + 1).map((grade) => (
              <button
                type="button"
                role="tab"
                aria-selected={grade === selectedGrade}
                className={grade === selectedGrade ? "active" : ""}
                key={grade}
                onClick={() => setGradeOverride(grade)}
              >
                {grade}<span>{grade === user.gradeNumber ? "Twoja" : ""}</span>
              </button>
            ))}
          </div>
        </div>
      </section>

      <div className="edu-container edu-map-content">
        {loading && <div className="edu-map-loading"><span /><span /><span /><p>Układam działy i lekcje…</p></div>}
        {error && <div className="edu-alert"><strong>Nie udało się otworzyć mapy.</strong><p>{error}</p></div>}

        {!loading && progressMap && (
          <>
            <section className="edu-map-next-step">
              <span className="edu-map-next-icon">{progressMap.recommendedLessonId ? "→" : "★"}</span>
              <div>
                <small>{progressMap.recommendedLessonId ? "Najlepszy następny krok" : "Program ukończony"}</small>
                <h2>{progressMap.recommendedLessonTitle ?? `Klasa ${selectedGrade} opanowana`}</h2>
                <p>{progressMap.recommendation}</p>
              </div>
              <Link href={progressMap.recommendedLessonId ? `/lekcja/${progressMap.recommendedLessonId}` : `/klasa/${selectedGrade}`}>
                {progressMap.recommendedLessonId ? "Przejdź do lekcji" : "Powtórz program"}<span>→</span>
              </Link>
            </section>

            <section className="edu-map-summary" aria-label="Podsumowanie postępu">
              {statusCounts.map(({ status, count }) => (
                <article className={`status-${status.toLowerCase()}`} key={status}>
                  <span>{STATUS_COPY[status].symbol}</span>
                  <div><strong>{count}</strong><small>{STATUS_COPY[status].label}</small></div>
                </article>
              ))}
            </section>

            <section className="edu-map-roadmap-section">
              <div className="edu-map-section-heading">
                <div><span>Program klasy {selectedGrade}</span><h2>Działy i lekcje</h2></div>
                <p>Rozwiń dział, aby zobaczyć każdą lekcję i jej aktualny status.</p>
              </div>

              <div className="edu-map-legend" aria-label="Znaczenie statusów">
                {(Object.keys(STATUS_COPY) as ProgressMapStatus[]).map((status) => (
                  <span className={`status-${status.toLowerCase()}`} key={status}><i>{STATUS_COPY[status].symbol}</i>{STATUS_COPY[status].label}</span>
                ))}
              </div>

              <div className="edu-map-roadmap">
                {progressMap.topics.map((topic) => {
                  const open = expandedTopics.includes(topic.topicId);
                  const status = STATUS_COPY[topic.status];
                  return (
                    <article className={`edu-map-topic status-${topic.status.toLowerCase()} ${open ? "is-open" : ""}`} key={topic.topicId}>
                      <span className="edu-map-track" aria-hidden="true" />
                      <button type="button" className="edu-map-topic-toggle" aria-expanded={open} onClick={() => toggleTopic(topic.topicId)}>
                        <span className="edu-map-topic-number">{String(topic.topicNumber).padStart(2, "0")}</span>
                        <div className="edu-map-topic-copy">
                          <small>Dział {topic.topicNumber}</small>
                          <h3>{topic.topicTitle}</h3>
                          <div className="edu-map-topic-progress"><span style={{ width: `${topic.masteryScore}%` }} /></div>
                        </div>
                        <div className="edu-map-topic-result">
                          <span className="edu-map-status"><i>{status.symbol}</i>{status.label}</span>
                          <small>{topic.completedLessons}/{topic.totalLessons} lekcji · {topic.masteryScore}%</small>
                        </div>
                        <b aria-hidden="true">⌄</b>
                      </button>

                      {open && (
                        <div className="edu-map-topic-details">
                          <div className="edu-map-lessons">
                            {topic.lessons.map((lesson) => {
                              const lessonStatus = STATUS_COPY[lesson.status];
                              const recommended = lesson.lessonId === progressMap.recommendedLessonId;
                              return (
                                <Link className={`edu-map-lesson status-${lesson.status.toLowerCase()} ${recommended ? "is-recommended" : ""}`} href={`/lekcja/${lesson.lessonId}`} key={lesson.lessonId}>
                                  <span className="edu-map-lesson-state">{lessonStatus.symbol}</span>
                                  <div>
                                    <small>Lekcja {topic.topicNumber}.{lesson.lessonNumber}{recommended ? " · polecana teraz" : ""}</small>
                                    <strong>{lesson.lessonTitle}</strong>
                                    <p>{lessonStatus.description}</p>
                                  </div>
                                  <span className="edu-map-lesson-score">{lesson.status === "NOT_STARTED" ? "—" : `${lesson.bestScorePercent}%`}</span>
                                  <b>{lessonAction(lesson.status)} <span>→</span></b>
                                </Link>
                              );
                            })}
                          </div>
                          <footer>
                            <div><span>Test działowy</span><p>{topic.bestTestScorePercent == null ? "Jeszcze nieukończony" : `Najlepszy wynik: ${topic.bestTestScorePercent}%`}</p></div>
                            <Link href={`/zadania/${topic.topicId}`}>{topic.bestTestScorePercent == null ? "Sprawdź dział" : "Popraw wynik"} →</Link>
                          </footer>
                        </div>
                      )}
                    </article>
                  );
                })}
              </div>
            </section>
          </>
        )}
      </div>
    </main>
  );
}
