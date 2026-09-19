import type { Metadata } from "next";
import Link from "next/link";
import { notFound } from "next/navigation";
import { LearningHeader } from "../../../../components/LearningHeader";
import { getSiteUrl } from "../../../../lib/site-url";
import { lessonsForGrade, maturaGrades, type MaturaLevel } from "../../../../lib/matura-curriculum";
import styles from "../../matura.module.css";

type Props = { params: Promise<{ grade: string }> };

export function generateStaticParams() {
  return maturaGrades.map((grade) => ({ grade: String(grade) }));
}

export async function generateMetadata({ params }: Props): Promise<Metadata> {
  const { grade } = await params;
  const number = Number(grade);
  if (!maturaGrades.some((item) => item === number)) return { title: "Nieznana klasa" };
  const siteUrl = await getSiteUrl();
  return {
    title: "Matematyka, klasa " + number + " — podstawa i rozszerzenie | Matma Start Matura",
    description: "Lekcje matematyki dla klasy " + number + " liceum. Poziom podstawowy i wyraźnie oznaczone rozszerzenie, przykłady oraz ćwiczenia.",
    alternates: { canonical: siteUrl + "/matura/klasa/" + number },
  };
}

function LevelSection({ grade, level }: { grade: number; level: MaturaLevel }) {
  const extended = level === "rozszerzenie";
  const lessons = lessonsForGrade(grade, level);
  return <section className={styles.levelSection + (extended ? " " + styles.extended : "")} id={level} aria-labelledby={level + "-heading"}>
    <div className={styles.levelHeader}>
      <span className={styles.levelMarker} aria-hidden="true">{extended ? "✦" : "✓"}</span>
      <div><span className={styles.eyebrow}>{extended ? "Poziom rozszerzony" : "Poziom podstawowy"}</span><h2 id={level + "-heading"}>{extended ? "Rozszerzenie" : "Podstawa"}</h2><p>{extended ? "Dodatkowe metody, trudniejsze równania i zadania wymagające łączenia pomysłów." : "Pojęcia i metody potrzebne każdemu uczniowi."}</p></div>
    </div>
    <div className={styles.lessonGrid}>
      {lessons.map((lesson, index) => <Link className={styles.lessonCard + (extended ? " " + styles.extendedCard : "")} href={"/matura/lekcja/" + lesson.slug} key={lesson.slug}>
        <span className={styles.lessonIndex}>{extended ? "ROZSZERZENIE" : "PODSTAWA"} · {String(index + 1).padStart(2, "0")}</span>
        <h3>{lesson.title}</h3>
        <p>{lesson.intro}</p>
        <span className={styles.lessonMeta}>{lesson.practices.length} ćwiczenia</span>
        <span className={styles.lessonArrow} aria-hidden="true">→</span>
      </Link>)}
    </div>
  </section>;
}

export default async function MaturaGrade({ params }: Props) {
  const { grade } = await params;
  const number = Number(grade);
  if (!maturaGrades.some((item) => item === number)) notFound();
  return <main className={"edu-app " + styles.page + " " + styles.pathPage}>
    <LearningHeader />
    <div className={styles.container}>
      <nav className={styles.breadcrumbs} aria-label="Okruszki"><Link href="/">Start</Link><span>›</span><Link href="/matura">Matma Start Matura</Link><span>›</span><span>Klasa {number}</span></nav>
      <header className={styles.pathHero}>
        <span className={styles.kicker}>Ścieżka dla liceum</span>
        <h1>Matematyka · klasa {number}</h1>
        <p>Zacznij od podstawy albo wybierz fioletowo oznaczone rozszerzenie. Każdy temat ma rozwiązany przykład i trzy ćwiczenia do samodzielnego sprawdzenia.</p>
      </header>
      <LevelSection grade={number} level="podstawa" />
      <LevelSection grade={number} level="rozszerzenie" />
      <p className={styles.note}>Kolejność materiału może różnić się między szkołami. Możesz wrócić do dowolnej lekcji, niezależnie od klasy.</p>
      <div className={styles.nextNav}><Link href="/matura">← Wszystkie klasy</Link>{number < 4 && <Link href={"/matura/klasa/" + (number + 1)}>Klasa {number + 1} →</Link>}</div>
    </div>
  </main>;
}
