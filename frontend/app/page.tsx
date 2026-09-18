import Link from "next/link";
import { DailyChallengeTeaser } from "../components/DailyChallengeTeaser";
import { CSSProperties } from "react";
import { LearningHeader } from "../components/LearningHeader";
import { MathText } from "../components/MathText";
import { StructuredData } from "../components/StructuredData";
import { getPublicStatistics } from "../lib/public-statistics";
import { getSiteUrl } from "../lib/site-url";

const grades = Array.from({ length: 8 }, (_, index) => index + 1);
const gradeAccents = ["#f9735b", "#eaa72e", "#25a982", "#3d82f6", "#7c63e8", "#d65f91", "#128fa3", "#4259c7"];

const numberFormat = new Intl.NumberFormat("pl-PL");

function formatStatistic(value: number | undefined): string {
  return value === undefined ? "—" : numberFormat.format(value);
}

export default async function Home() {
  const [statistics, siteUrl] = await Promise.all([getPublicStatistics(), getSiteUrl()]);
  const websiteData = {
    "@context": "https://schema.org",
    "@type": "WebSite",
    "@id": `${siteUrl}/#website`,
    url: `${siteUrl}/`,
    name: "Matma Start",
    alternateName: ["MatmaStart", "matmastart.pl"],
    description: "Proste lekcje matematyki, przykłady krok po kroku i interaktywne zadania dla uczniów klas 1–8.",
    inLanguage: "pl-PL",
  };

  return (
    <main className="edu-app edu-home">
      <StructuredData data={websiteData} />
      <LearningHeader />

      <section className="edu-home-hero">
        <div className="edu-container edu-home-hero-grid">
          <div className="edu-home-copy">
            <span className="edu-eyebrow"><i /> Matematyka dla klas 1–8</span>
            <h1>Zrozum matematykę.<br /><em>Krok po kroku.</em></h1>
            <p>Każdy temat tłumaczymy prostym językiem, pokazujemy na rozwiązanych przykładach, a potem utrwalamy w krótkich ćwiczeniach.</p>
            <div className="edu-hero-actions">
              <Link className="edu-button edu-button-primary" href="#klasy">Wybierz swoją klasę <span>→</span></Link>
              <Link className="edu-button edu-button-quiet" href="#metoda">Zobacz metodę nauki</Link>
            </div>
            <div className="edu-trust-list" aria-label="Najważniejsze zalety">
              <span><b>{formatStatistic(statistics?.lessons)}</b> krótkie lekcje</span>
              <span><b>{formatStatistic(statistics?.exercises)}</b> ćwiczenia</span>
              <span><b>0</b> presji</span>
            </div>
          </div>

          <div className="edu-demo" aria-label="Przykład lekcji na platformie">
            <div className="edu-demo-top">
              <div><span className="edu-demo-dot" /><b>Mini lekcja</b></div>
              <span>Klasa 5</span>
            </div>
            <div className="edu-demo-content">
              <span className="edu-demo-label">Dodawanie ułamków</span>
              <h2>Jak dodać ułamki o różnych mianownikach?</h2>
              <div className="edu-demo-equation" aria-label="jedna druga plus jedna trzecia równa się pięć szóstych">
                <span className="edu-mini-fraction"><b>1</b><b>2</b></span>
                <i>+</i>
                <span className="edu-mini-fraction"><b>1</b><b>3</b></span>
                <i>=</i>
                <span className="edu-mini-fraction result"><b>5</b><b>6</b></span>
              </div>
              <ol className="edu-demo-steps">
                <li><span>1</span><p>Znajdź wspólny mianownik: <b>6</b></p></li>
                <li><span>2</span><p>Zamień ułamki: <b><MathText text="3/6 + 2/6" /></b></p></li>
                <li><span>3</span><p>Dodaj liczniki: <b><MathText text="5/6" /></b></p></li>
              </ol>
            </div>
            <div className="edu-demo-footer"><span>Najpierw rozumiesz</span><b>potem ćwiczysz →</b></div>
          </div>
        </div>
      </section>

      <DailyChallengeTeaser />
      <section className="edu-section edu-method" id="metoda">
        <div className="edu-container">
          <div className="edu-section-heading">
            <span className="edu-eyebrow"><i /> Skuteczna nauka</span>
            <h2>Jedna prosta ścieżka w każdym temacie</h2>
            <p>Uczeń zawsze wie, gdzie jest i co powinien zrobić dalej.</p>
          </div>
          <div className="edu-method-grid">
            <article><span className="edu-method-number">01</span><div className="edu-method-icon">?</div><h3>Zrozum zasadę</h3><p>Krótko wyjaśniamy pojęcie i pokazujemy stałą metodę rozwiązania.</p></article>
            <article><span className="edu-method-number">02</span><div className="edu-method-icon">≡</div><h3>Prześledź przykład</h3><p>Każde przekształcenie otrzymuje osobny krok, aby niczego nie trzeba było zgadywać.</p></article>
            <article><span className="edu-method-number">03</span><div className="edu-method-icon">✓</div><h3>Rozwiąż samodzielnie</h3><p>Ćwiczysz bez presji, korzystasz z podpowiedzi i od razu dostajesz wyjaśnienie.</p></article>
          </div>
        </div>
      </section>

      <section className="edu-section edu-grades-section" id="klasy">
        <div className="edu-container">
          <div className="edu-section-heading edu-heading-row">
            <div><span className="edu-eyebrow"><i /> Program szkoły podstawowej</span><h2>Wybierz swoją klasę</h2></div>
            <p>Możesz uczyć się po kolei albo od razu przejść do tematu, który właśnie omawiacie w szkole.</p>
          </div>
          <div className="edu-grade-grid">
            {grades.map((grade) => (
              <Link
                className="edu-grade-card"
                href={`/klasa/${grade}`}
                key={grade}
                style={{ "--grade-accent": gradeAccents[grade - 1] } as CSSProperties}
              >
                <span className="edu-grade-top">Klasa</span>
                <strong>{grade}</strong>
                <span className="edu-grade-link">Zobacz program <b>→</b></span>
              </Link>
            ))}
          </div>
        </div>
      </section>

      <section className="edu-matura-promo" aria-labelledby="matura-promo-heading">
        <div className="edu-container edu-matura-promo-inner">
          <div><span>Nowość · liceum</span><h2 id="matura-promo-heading">Matma Start Matura</h2><p>Klasy 1–4, poziom podstawowy i fioletowo oznaczone rozszerzenie. Krótkie lekcje, rozwiązane przykłady i pytania do przećwiczenia.</p><div><b>Podstawa</b><b>Rozszerzenie</b></div></div>
          <Link href="/matura">Odkryj ścieżkę maturalną <span aria-hidden="true">→</span></Link>
        </div>
      </section>
      <section className="edu-home-promise">
        <div className="edu-container edu-promise-grid">
          <div><span className="edu-eyebrow light"><i /> Bez stresu</span><h2>Błąd to informacja,<br />nie porażka.</h2></div>
          <div className="edu-promise-points">
            <p><span>✓</span> Podpowiedź dostępna w ćwiczeniach</p>
            <p><span>✓</span> Rozwiązanie pokazane po odpowiedzi</p>
            <p><span>✓</span> Możliwość poprawiania bez limitu</p>
          </div>
        </div>
      </section>

      <footer className="edu-footer">
        <div className="edu-container"><Link className="edu-brand" href="/"><span className="edu-brand-mark">π</span><span><strong>Matma</strong> Start</span></Link><p>Matematyka wyjaśniona po ludzku — od klasy 1 do 8.</p><span>Projekt edukacyjny · 2026</span></div>
      </footer>
    </main>
  );
}
