import type { Metadata } from "next";
import Link from "next/link";
import { notFound } from "next/navigation";
import { LearningHeader } from "../../../../components/LearningHeader";
import { getSiteUrl } from "../../../../lib/site-url";
import { lessonBySlug, lessonsForGrade, maturaLessons } from "../../../../lib/matura-curriculum";
import { MaturaPractice } from "../../MaturaPractice";
import styles from "../../matura.module.css";

type Props = { params: Promise<{ slug: string }> };

export function generateStaticParams() {
  return maturaLessons.map((lesson) => ({ slug: lesson.slug }));
}

export async function generateMetadata({ params }: Props): Promise<Metadata> {
  const { slug } = await params;
  const lesson = lessonBySlug(slug);
  if (!lesson) return { title: "Nieznana lekcja" };
  const siteUrl = await getSiteUrl();
  const level = lesson.level === "rozszerzenie" ? "rozszerzenie" : "podstawa";
  return {
    title: lesson.title + " — klasa " + lesson.grade + ", " + level + " | Matma Start Matura",
    description: lesson.intro + " Wyjaśnienie, przykład krok po kroku i zestaw ćwiczeń.",
    alternates: { canonical: siteUrl + "/matura/lekcja/" + lesson.slug },
  };
}

export default async function MaturaLessonPage({ params }: Props) {
  const { slug } = await params;
  const lesson = lessonBySlug(slug);
  if (!lesson) notFound();
  const extended = lesson.level === "rozszerzenie";
  const siblings = lessonsForGrade(lesson.grade, lesson.level);
  const next = siblings[siblings.findIndex((item) => item.slug === slug) + 1];

  return <main className={"edu-app " + styles.page + " " + styles.detailPage + (extended ? " " + styles.extendedDetail : "")}>
    <LearningHeader />
    <div className={styles.container}>
      <nav className={styles.breadcrumbs} aria-label="Okruszki">
        <Link href="/">Start</Link><span>›</span><Link href="/matura">Matura</Link><span>›</span>
        <Link href={"/matura/klasa/" + lesson.grade}>Klasa {lesson.grade}</Link><span>›</span><span>{lesson.title}</span>
      </nav>
      <header className={styles.detailHero + (extended ? " " + styles.extendedHero : "")}>
        <span className={styles.kicker}>Klasa {lesson.grade} · {extended ? "Rozszerzenie" : "Podstawa"}</span>
        <h1>{lesson.title}</h1>
        <p>{lesson.intro}</p>
      </header>
      <p className={styles.detailSummary}>Najpierw poznaj zasadę, potem prześledź dwa kroki przykładu i rozwiąż trzy różne ćwiczenia samodzielnie.</p>
      <div className={styles.contentGrid}>
        <section className={styles.ruleCard}>
          <span className={styles.levelBadge + (extended ? " " + styles.extendedBadge : "")}>{extended ? "Rozszerzenie" : "Podstawa"}</span>
          <h2>Najważniejsza zasada</h2>
          <p>{lesson.rule}</p>
        </section>
        <section className={styles.exampleCard}>
          <span className={styles.eyebrow}>Przykład krok po kroku</span>
          <h2>{lesson.example.task}</h2>
          <ol>{lesson.example.steps.map((step) => <li key={step}>{step}</li>)}</ol>
          <div className={styles.answer}>Odpowiedź: {lesson.example.answer}</div>
        </section>
      </div>
      <MaturaPractice practices={lesson.practices} />
      <nav className={styles.nextNav} aria-label="Dalsza nauka">
        <Link href={"/matura/klasa/" + lesson.grade + "#" + lesson.level}>← Lekcje klasy {lesson.grade}</Link>
        {next && <Link href={"/matura/lekcja/" + next.slug}>Następna lekcja: {next.title} →</Link>}
      </nav>
    </div>
  </main>;
}
