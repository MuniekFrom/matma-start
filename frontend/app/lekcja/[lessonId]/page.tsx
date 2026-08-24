"use client";

import Link from "next/link";
import { useParams } from "next/navigation";
import { useEffect, useState } from "react";
import { LearningHeader } from "../../../components/LearningHeader";
import { InteractiveMathLab, detectMathLab } from "../../../components/InteractiveMathLab";
import { MathText } from "../../../components/MathText";
import { SolutionSteps } from "../../../components/SolutionSteps";
import { api, Lesson, Topic } from "../../../lib/api";

function exampleQuestion(example: string, index: number) {
  const firstStep = example.split(/\s*(?:→|⇒|⟶)\s*/)[0].trim().replace(/\.$/, "");
  const equalsIndex = firstStep.lastIndexOf("=");

  if (/[a-z]/i.test(firstStep) && equalsIndex > 0) return `Rozwiąż: ${firstStep}`;
  if (equalsIndex > 0) return `${firstStep.slice(0, equalsIndex).trim()} = ?`;
  return `Spróbuj rozwiązać przykład ${index + 1}`;
}

export default function LessonPage() {
  const params = useParams<{ lessonId: string }>();
  const [lesson, setLesson] = useState<Lesson | null>(null);
  const [topic, setTopic] = useState<Topic | null>(null);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    api<Lesson>(`/api/lessons/${params.lessonId}`)
      .then(async (lessonData) => {
        setLesson(lessonData);
        setTopic(await api<Topic>(`/api/topics/${lessonData.topicId}`));
      })
      .catch((reason) => setError(reason instanceof Error ? reason.message : "Nie udało się pobrać lekcji."));
  }, [params.lessonId]);

  const examples = lesson ? (lesson.examples?.length ? lesson.examples : [lesson.example]) : [];
  const hasLab = Boolean(lesson && detectMathLab(lesson.id, lesson.topicId, lesson.title));

  return (
    <main className="edu-app edu-lesson-page">
      <LearningHeader />
      <div className="edu-container edu-lesson-shell">
        <nav className="edu-breadcrumbs" aria-label="Okruszki">
          <Link href="/">Start</Link><span>›</span>
          {topic && <Link href={`/klasa/${topic.gradeNumber}`}>Klasa {topic.gradeNumber}</Link>}<span>›</span>
          {topic && <Link href={`/dzial/${topic.id}`}>{topic.title}</Link>}<span>›</span><b>Lekcja</b>
        </nav>

        {error && <div className="edu-alert"><strong>Nie udało się otworzyć lekcji.</strong><p>{error}</p></div>}
        {!lesson && !error && <div className="edu-state">Przygotowuję lekcję…</div>}

        {lesson && topic && (
          <>
            <header className="edu-lesson-hero">
              <div>
                <span className="edu-eyebrow light"><i /> Lekcja krok po kroku</span>
                <h1>{lesson.title}</h1>
                <p><MathText text={lesson.introduction} /></p>
                <div className="edu-lesson-meta"><span><b>{lesson.steps.length}</b> kroki</span><span><b>{examples.length}</b> przykłady</span><span><b>{lesson.exerciseCount}</b> ćwiczeń</span></div>
              </div>
              <div className="edu-lesson-goal"><span>Cel lekcji</span><p>{lesson.goal}</p></div>
            </header>

            <div className="edu-lesson-layout">
              <article className="edu-lesson-content">
                {hasLab && lesson && <InteractiveMathLab lessonId={lesson.id} topicId={lesson.topicId} lessonTitle={lesson.title} />}
                <section className="edu-learning-block edu-concept-block" id="pojecie">
                  <div className="edu-block-heading"><span>01</span><div><small>Zacznij od sensu</small><h2>Zrozum pojęcie</h2><p>Zanim użyjesz wzoru lub algorytmu, zobacz, co naprawdę oznacza ten temat.</p></div></div>
                  <div className="edu-concept-explanation"><span>Najprościej mówiąc</span><p><MathText text={lesson.conceptExplanation} /></p></div>
                  <div className="edu-rich-lesson-grid">
                    <div className="edu-prerequisites"><small>Przyda Ci się</small><ul>{lesson.prerequisites.map((item) => <li key={item}><span>✓</span>{item}</li>)}</ul></div>
                    <div className="edu-real-life"><small>Gdzie to spotkasz?</small><p>{lesson.realLifeContext}</p></div>
                  </div>
                  <div className="edu-key-terms"><small>Słowa, które warto znać</small><div>{lesson.keyTerms.map((item) => <article key={item.term}><strong>{item.term}</strong><p>{item.definition}</p></article>)}</div></div>
                </section>

                <section className="edu-learning-block" id="metoda">
                  <div className="edu-block-heading"><span>02</span><div><small>Teraz poznaj sposób</small><h2>Metoda rozwiązania</h2><p>W podobnych zadaniach wykonuj te czynności zawsze w tej samej kolejności.</p></div></div>
                  <ol className="edu-method-steps">
                    {lesson.steps.map((step, index) => (
                      <li key={`${index}-${step}`}><span>{index + 1}</span><div><small>Krok {index + 1}</small><p><MathText text={step} /></p></div></li>
                    ))}
                  </ol>
                  <div className="edu-why-card"><span>Dlaczego to działa?</span><p><MathText text={lesson.whyItWorks} /></p></div>
                </section>

                <section className="edu-learning-block edu-examples-block" id="przyklady">
                  <div className="edu-block-heading"><span>03</span><div><small>Zobacz na przykładzie</small><h2>Rozwiązania krok po kroku</h2><p>Najpierw spróbuj samodzielnie. Dopiero później rozwiń rozwiązanie.</p></div></div>
                  <div className="edu-example-list">
                    {examples.map((example, index) => (
                      <details className="edu-example" key={`${index}-${example}`} open={index === 0}>
                        <summary>
                          <span className="edu-example-index">{String(index + 1).padStart(2, "0")}</span>
                          <span><small>Przykład {index + 1}</small><strong><MathText text={exampleQuestion(example, index)} /></strong></span>
                          <b><span className="show-label">Pokaż rozwiązanie</span><span className="hide-label">Ukryj rozwiązanie</span><i>⌄</i></b>
                        </summary>
                        <div className="edu-example-solution">
                          <div className="edu-solution-heading"><span>Rozwiązanie</span><p>Przejdź po kolei przez każdy zapis.</p></div>
                          <SolutionSteps text={example} />
                        </div>
                      </details>
                    ))}
                  </div>
                </section>

                <section className="edu-learning-block" id="zapamietaj">
                  <div className="edu-block-heading"><span>04</span><div><small>Utrwal wiedzę</small><h2>Najważniejsze przed ćwiczeniami</h2></div></div>
                  <div className="edu-knowledge-grid">
                    <div className="edu-remember-card"><span>✓</span><div><small>Zapamiętaj</small><p><MathText text={lesson.remember} /></p></div></div>
                    <div className="edu-common-mistake-card"><span>!</span><div><small>Częsty błąd</small><p>{lesson.commonMistake}</p></div></div>
                  </div>
                  <details className="edu-quick-check">
                    <summary><span>?</span><div><small>Szybkie sprawdzenie</small><strong>{lesson.quickCheck.question}</strong></div><b>Sprawdź odpowiedź</b></summary>
                    <div><small>Odpowiedź</small><p><MathText text={lesson.quickCheck.answer} /></p></div>
                  </details>
                </section>
              </article>

              <aside className="edu-lesson-aside">
                <div className="edu-lesson-nav-card"><small>W tej lekcji</small>{hasLab && <a href="#laboratorium"><span>00</span>Zobacz działanie</a>}<a href="#pojecie"><span>01</span>Wyjaśnienie</a><a href="#metoda"><span>02</span>Metoda</a><a href="#przyklady"><span>03</span>Przykłady</a><a href="#zapamietaj"><span>04</span>Sprawdzenie</a></div>
                <div className="edu-practice-card"><span className="edu-aside-icon">✎</span><small>Teraz Twoja kolej</small><h2>Sprawdź, czy już umiesz</h2><p>Masz {lesson.exerciseCount} zadań z podpowiedziami i pełnym wyjaśnieniem.</p><Link className="edu-button edu-button-primary full" href={`/cwiczenia/${lesson.id}?nr=1`}>Rozpocznij ćwiczenia <span>→</span></Link></div>
              </aside>
            </div>

            <footer className="edu-lesson-footer"><Link href={`/dzial/${topic.id}`}>← Wróć do działu</Link><Link href={`/cwiczenia/${lesson.id}?nr=1`}>Przejdź do ćwiczeń →</Link></footer>
          </>
        )}
      </div>
    </main>
  );
}
