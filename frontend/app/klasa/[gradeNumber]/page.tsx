import Link from "next/link";
import { LearningHeader } from "../../../components/LearningHeader";
import { getGradeTopics } from "../../../lib/curriculum-seo";

export default async function GradePage({ params }: { params: Promise<{ gradeNumber: string }> }) {
  const gradeNumber = Number((await params).gradeNumber);
  const result = await getGradeTopics(gradeNumber);
  const topics = result ?? [];
  const totals = {
    lessons: topics.reduce((sum, topic) => sum + topic.lessonCount, 0),
    tests: topics.reduce((sum, topic) => sum + topic.exerciseCount, 0),
  };

  return (
    <main className="edu-app">
      <LearningHeader />
      <section className="edu-subhero">
        <div className="edu-container">
          <nav className="edu-breadcrumbs dark" aria-label="Okruszki"><Link href="/">Start</Link><span>›</span><b>Klasa {gradeNumber}</b></nav>
          <div className="edu-subhero-grid">
            <div>
              <span className="edu-eyebrow light"><i /> Program nauki</span>
              <h1>Matematyka<br /><em>klasa {gradeNumber}</em></h1>
              <p>Wybierz dział, a następnie konkretną lekcję. Każda lekcja prowadzi od wyjaśnienia do samodzielnych ćwiczeń.</p>
            </div>
            {result && <div className="edu-grade-summary">
              <span className="edu-grade-summary-number">{gradeNumber}</span>
              <div><small>W tej klasie</small><p><strong>{topics.length}</strong> działów</p><p><strong>{totals.lessons}</strong> lekcji</p><p><strong>{totals.tests}</strong> pytań testowych</p></div>
            </div>}
          </div>
        </div>
      </section>

      <section className="edu-grade-diagnostic-strip">
        <div className="edu-container"><div><span>Nie wiesz, od czego zacząć?</span><h2>Wykonaj diagnozę klasy {gradeNumber}</h2><p>Otrzymasz konkretny plan: co już umiesz, co tylko powtórzyć i czego nauczyć się od podstaw.</p></div><Link href={`/diagnoza?klasa=${gradeNumber}`}>Rozpocznij diagnozę <span>→</span></Link></div>
      </section>

      <section className="edu-section edu-curriculum">
        <div className="edu-container">
          <div className="edu-section-heading edu-heading-row">
            <div><span className="edu-eyebrow"><i /> Spis treści</span><h2>Działy w klasie {gradeNumber}</h2></div>
            <p>Zacznij od pierwszego działu lub wybierz materiał, który chcesz teraz powtórzyć.</p>
          </div>
          {!result && <div className="edu-alert" role="alert"><strong>Nie udało się pobrać działów.</strong><p>Odśwież stronę, aby spróbować ponownie.</p></div>}
          <div className="edu-topic-grid">
            {topics.map((topic, index) => (
              <Link className="edu-topic-card" href={`/dzial/${topic.id}`} key={topic.id}>
                <div className="edu-topic-card-top"><span>{String(index + 1).padStart(2, "0")}</span><b>Klasa {gradeNumber}</b></div>
                <h2>{topic.title}</h2>
                <p>{topic.description}</p>
                <div className="edu-topic-card-meta"><span><b>{topic.lessonCount}</b> lekcji</span><span><b>{topic.exerciseCount}</b> zadań w teście</span><i>→</i></div>
              </Link>
            ))}
          </div>
        </div>
      </section>
    </main>
  );
}
