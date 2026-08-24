"use client";

import Link from "next/link";
import { useParams } from "next/navigation";
import { useEffect, useMemo, useState } from "react";
import { LearningHeader } from "../../../components/LearningHeader";
import { api, Lesson, Topic } from "../../../lib/api";

export default function TopicPage() {
  const params = useParams<{ topicId: string }>();
  const [topic, setTopic] = useState<Topic | null>(null);
  const [lessons, setLessons] = useState<Lesson[]>([]);
  const [error, setError] = useState<string | null>(null);
  const practiceCount = useMemo(() => lessons.reduce((sum, lesson) => sum + lesson.exerciseCount, 0), [lessons]);

  useEffect(() => {
    Promise.all([
      api<Topic>(`/api/topics/${params.topicId}`),
      api<Lesson[]>(`/api/topics/${params.topicId}/lessons`),
    ])
      .then(([topicData, lessonData]) => { setTopic(topicData); setLessons(lessonData); })
      .catch((reason) => setError(reason instanceof Error ? reason.message : "Nie udało się pobrać działu."));
  }, [params.topicId]);

  return (
    <main className="edu-app">
      <LearningHeader />
      <section className="edu-topic-hero">
        <div className="edu-container">
          <nav className="edu-breadcrumbs dark" aria-label="Okruszki"><Link href="/">Start</Link><span>›</span>{topic && <Link href={`/klasa/${topic.gradeNumber}`}>Klasa {topic.gradeNumber}</Link>}<span>›</span><b>Dział</b></nav>
          {error && <div className="edu-alert dark"><strong>Nie udało się otworzyć działu.</strong><p>{error}</p></div>}
          {!topic && !error && <div className="edu-state dark">Przygotowuję materiał…</div>}
          {topic && (
            <div className="edu-topic-hero-grid">
              <div><span className="edu-eyebrow light"><i /> Klasa {topic.gradeNumber}</span><h1>{topic.title}</h1><p>{topic.description}</p></div>
              <div className="edu-topic-stats"><div><strong>{lessons.length}</strong><span>lekcji</span></div><div><strong>{practiceCount}</strong><span>ćwiczeń</span></div><div><strong>{topic.exerciseCount}</strong><span>pytań w teście</span></div></div>
            </div>
          )}
        </div>
      </section>

      {topic && (
        <section className="edu-section edu-topic-content">
          <div className="edu-container edu-topic-layout">
            <div>
              <div className="edu-section-heading"><span className="edu-eyebrow"><i /> Ucz się po kolei</span><h2>Lekcje w tym dziale</h2><p>Każdy podpunkt zawiera prostą metodę, rozwiązane przykłady oraz 8 ćwiczeń.</p></div>
              <div className="edu-lesson-list">
                {lessons.map((lesson, index) => (
                  <Link className="edu-lesson-row" href={`/lekcja/${lesson.id}`} key={lesson.id}>
                    <span className="edu-lesson-index">{String(index + 1).padStart(2, "0")}</span>
                    <div><h3>{lesson.title}</h3><p>{lesson.introduction}</p><small><span>{lesson.steps.length} kroki metody</span><span>{lesson.examples.length} przykłady</span><span>{lesson.exerciseCount} ćwiczeń</span></small></div>
                    <b>Otwórz lekcję <i>→</i></b>
                  </Link>
                ))}
              </div>
            </div>
            <aside className="edu-test-aside">
              <span className="edu-aside-icon">★</span><small>Po ukończeniu lekcji</small><h2>Test całego działu</h2>
              <p>Sprawdź, czy potrafisz samodzielnie zastosować wiedzę ze wszystkich podpunktów.</p>
              <ul><li><span>✓</span>{topic.exerciseCount} pytań</li><li><span>✓</span>wynik końcowy</li><li><span>✓</span>medal za rezultat</li></ul>
              <Link className="edu-button edu-button-primary full" href={`/zadania/${topic.id}?nr=1`}>Rozpocznij test <span>→</span></Link>
              <small className="edu-aside-note">Najpierw przejdź lekcje i ćwiczenia. W teście nie pokazujemy podpowiedzi.</small>
            </aside>
          </div>
        </section>
      )}
    </main>
  );
}
