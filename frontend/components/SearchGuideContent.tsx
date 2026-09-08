import Link from "next/link";
import type { SearchGuide } from "../lib/search-guides";

/** Server-rendered, visible additions, shared by lesson and topic pages. */
export function SearchGuideContent({ guide }: { guide: SearchGuide }) {
  return (
    <section className="edu-learning-block edu-search-guide" id="rozszerzenie" aria-labelledby="guide-heading">
      <h2 id="guide-heading">Wyjaśnienia i dodatkowe zadania</h2>
      {guide.sections.map((section) => (
        <section key={section.heading}>
          <h3>{section.heading}</h3>
          {section.paragraphs.map((paragraph) => <p key={paragraph}>{paragraph}</p>)}
        </section>
      ))}
      <section aria-labelledby="guide-exercises">
        <h3 id="guide-exercises">Zadania z rozwiązaniami</h3>
        <p>Najpierw spróbuj rozwiązać zadanie samodzielnie. Następnie rozwiń rozwiązanie i porównaj kolejne kroki.</p>
        {guide.exercises.map((exercise, index) => (
          <details className="edu-guide-exercise" key={exercise.question}>
            <summary><strong>Zadanie {index + 1}. {exercise.question}</strong><span>Rozwiązanie krok po kroku</span></summary>
            <ol>{exercise.steps.map((step) => <li key={step}>{step}</li>)}</ol>
            <p><strong>Odpowiedź:</strong> {exercise.answer}</p>
          </details>
        ))}
      </section>
      <section aria-labelledby="guide-faq">
        <h3 id="guide-faq">Częste pytania</h3>
        <dl>{guide.faq.map((item) => <div key={item.question}><dt>{item.question}</dt><dd>{item.answer}</dd></div>)}</dl>
      </section>
      <nav aria-label="Powiązane materiały">
        <h3>Ucz się dalej</h3>
        <ul>{guide.related.map((link) => <li key={link.href}><Link href={link.href}>{link.label}</Link></li>)}</ul>
      </nav>
    </section>
  );
}
