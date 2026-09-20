import type { Metadata } from "next";
import Link from "next/link";
import { LearningHeader } from "../../components/LearningHeader";
import { getSiteUrl } from "../../lib/site-url";
import { lessonsForGrade, maturaGrades, maturaLessons } from "../../lib/matura-curriculum";
import styles from "./matura.module.css";

const classDescriptions = [
  "Liczby, funkcje i pierwszy krok w myśleniu algebraicznym.",
  "Równania, ciągi oraz narzędzia do rozwiązywania zadań.",
  "Geometria, procenty i łączenie różnych metod.",
  "Powtórka maturalna, prawdopodobieństwo i optymalizacja.",
];

export async function generateMetadata(): Promise<Metadata> {
  const siteUrl = await getSiteUrl();
  return {
    title: "Matma Start Matura — matematyka dla klas 1–4",
    description: "Lekcje matematyki dla liceum: klasy 1–4, poziom podstawowy i wyraźnie oznaczone rozszerzenie. Przykłady krok po kroku i ćwiczenia.",
    alternates: { canonical: siteUrl + "/matura" },
    openGraph: { title: "Matma Start Matura", description: "Matematyka dla klas 1–4: podstawa i rozszerzenie.", url: siteUrl + "/matura" },
  };
}

export default function MaturaHome() {
  return <main className={"edu-app " + styles.page}>
    <LearningHeader />
    <section className={styles.hero}>
      <div className={styles.container + " " + styles.heroInner}>
        <div>
          <span className={styles.kicker}>Nowa ścieżka nauki</span>
          <h1>Matma Start<br /><em>Matura.</em></h1>
          <p className={styles.heroLead}>Matematyka w liceum nie musi być zbiorem niezrozumiałych wzorów. Wybierz klasę, przejdź od wyjaśnienia do przykładu i sprawdź się w serii krótkich ćwiczeń.</p>
          <div className={styles.heroActions}>
            <Link className={styles.primaryLink} href="/matura/trening">Otwórz centrum treningowe <span aria-hidden="true">→</span></Link>
            <Link className={styles.secondaryLink} href="#klasy-matura">Wybierz klasę</Link>
            <Link className={styles.secondaryLink} href="#jak-sie-uczyc">Jak działa ścieżka?</Link>
          </div>
        </div>
        <div className={styles.heroVisual} aria-hidden="true">
          <div className={styles.visualTop}><span>Matematyka krok po kroku</span><span>Rozszerzenie</span></div>
          <div className={styles.visualEquation}>f(x) = x<b>²</b> − 4x + 3</div>
          <div className={styles.visualFooter}><span>01 · Zrozum</span><span>02 · Przećwicz</span><span>03 · Zapamiętaj</span></div>
        </div>
      </div>
    </section>

    <section className={styles.section} id="klasy-matura">
      <div className={styles.container}>
        <div className={styles.sectionHeader}>
          <div><span className={styles.eyebrow}>Twoja droga do matury</span><h2>Wybierz klasę</h2></div>
          <p>Każda klasa ma lekcje podstawowe oraz oddzielnie oznaczone tematy rozszerzone. Możesz zacząć od dowolnego tematu.</p>
        </div>
        <div className={styles.classGrid}>
          {maturaGrades.map((grade, index) => <article className={styles.classCard} key={grade}>
            <div className={styles.classTop}><small>Liceum · klasa</small><small>{lessonsForGrade(grade).length} lekcji</small></div>
            <div className={styles.classNumber}>{grade}</div>
            <h3>Klasa {grade}</h3>
            <p>{classDescriptions[index]}</p>
            <div className={styles.classLinks}>
              <Link href={"/matura/klasa/" + grade + "#podstawa"}>Podstawa <span aria-hidden="true">↗</span></Link>
              <Link href={"/matura/klasa/" + grade + "#rozszerzenie"}>Rozszerzenie <span aria-hidden="true">↗</span></Link>
            </div>
          </article>)}
        </div>
        <p className={styles.note}>To proponowana kolejność nauki — szkoły mogą omawiać tematy w innym roku. Treści podzieliliśmy na podstawę i rozszerzenie według <a href="https://zpe.gov.pl/podstawa-programowa/szkola-ponadpodstawowa/matematyka" target="_blank" rel="noopener noreferrer">podstawy programowej matematyki</a>.</p>
      </div>
    </section>

    <section className={styles.section} id="jak-sie-uczyc" style={{ paddingTop: 0 }}>
      <div className={styles.container}>
        <div className={styles.sectionHeader}>
          <div><span className={styles.eyebrow}>Zacznij spokojnie</span><h2>Jedna metoda w każdej lekcji</h2></div>
          <p>{maturaLessons.length} lekcje na start. Każda zawiera zasadę, rozwiązany przykład i 3 ćwiczenia, które możesz poprawiać bez limitu.</p>
        </div>
        <div className={styles.lessonGrid}>
          <div className={styles.ruleCard}><span className={styles.levelBadge}>Podstawa</span><h2>Najpierw zrozumiesz regułę</h2><p>Widzisz krótki opis, a potem konkretne przekształcenia na przykładzie. Trzy różne ćwiczenia sprawdzają tę umiejętność krok po kroku.</p></div>
          <div className={styles.ruleCard} style={{ borderTopColor: "#8456d5" }}><span className={styles.levelBadge + " " + styles.extendedBadge}>Rozszerzenie</span><h2>Potem wejdziesz głębiej</h2><p>Fioletowa oprawa i stały napis „Rozszerzenie” pomagają odróżnić dodatkowy zakres na liście i wewnątrz lekcji.</p></div>
        </div>
      </div>
    </section>
  </main>;
}
