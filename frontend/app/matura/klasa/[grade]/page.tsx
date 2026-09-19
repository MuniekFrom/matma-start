import type { Metadata } from "next";
import Link from "next/link";
import { notFound } from "next/navigation";
import { LearningHeader } from "../../../../components/LearningHeader";
import { getSiteUrl } from "../../../../lib/site-url";
import { lessonBySlug, lessonsForGrade, maturaGrades, type MaturaLevel } from "../../../../lib/matura-curriculum";
import { chaptersForGrade } from "../../../../lib/matura-table-of-contents";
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
    title: "Matematyka, klasa " + number + " — spis treści, podstawa i rozszerzenie | Matma Start Matura",
    description: "Spis treści matematyki dla klasy " + number + " liceum zgodny z podstawą programową. Lekcje podstawowe i rozszerzone, przykłady oraz ćwiczenia.",
    alternates: { canonical: siteUrl + "/matura/klasa/" + number },
  };
}

function ContentsOverview({ grade }: { grade: number }) {
  const levels: MaturaLevel[] = ["podstawa", "rozszerzenie"];
  return <section className={styles.tocOverview} aria-labelledby="toc-heading">
    <div className={styles.tocTitle}>
      <div><span className={styles.eyebrow}>Plan nauki</span><h2 id="toc-heading">Spis treści klasy {grade}</h2></div>
      <p>Wybierz dział i przejdź do lekcji. Każda lekcja zawiera przykład krok po kroku oraz trzy ćwiczenia.</p>
    </div>
    <div className={styles.tocColumns}>
      {levels.map((level) => <div className={level === "rozszerzenie" ? styles.tocExtended : ""} key={level}>
        <h3>{level === "rozszerzenie" ? "Rozszerzenie" : "Podstawa"}</h3>
        <ol>{chaptersForGrade(grade, level).map((chapter) => <li key={chapter.id}>
          <a href={`#${level}-${chapter.id}`}><span>{chapter.title}</span><b>{chapter.lessonSlugs.length} {chapter.lessonSlugs.length === 1 ? "lekcja" : "lekcje"}</b></a>
        </li>)}</ol>
      </div>)}
    </div>
  </section>;
}

function LevelSection({ grade, level }: { grade: number; level: MaturaLevel }) {
  const extended = level === "rozszerzenie";
  const chapters = chaptersForGrade(grade, level);
  const lessonCount = lessonsForGrade(grade, level).length;
  return <section className={styles.levelSection + (extended ? " " + styles.extended : "")} id={level} aria-labelledby={level + "-heading"}>
    <div className={styles.levelHeader}>
      <span className={styles.levelMarker} aria-hidden="true">{extended ? "✦" : "✓"}</span>
      <div><span className={styles.eyebrow}>{extended ? "Poziom rozszerzony" : "Poziom podstawowy"}</span><h2 id={level + "-heading"}>{extended ? "Rozszerzenie" : "Podstawa"}</h2><p>{extended ? "Dodatkowe metody, trudniejsze równania i zadania wymagające łączenia pomysłów." : "Pojęcia i metody potrzebne każdemu uczniowi."} Łącznie {lessonCount} lekcji i {lessonCount * 3} ćwiczeń.</p></div>
    </div>
    <div className={styles.chapters}>
      {chapters.map((chapter, chapterIndex) => <section className={styles.chapter} id={`${level}-${chapter.id}`} key={chapter.id}>
        <header className={styles.chapterHeader}>
          <span>{String(chapterIndex + 1).padStart(2, "0")}</span>
          <div><h3>{chapter.title}</h3><p>{chapter.description}</p></div>
        </header>
        <div className={styles.lessonGrid}>
          {chapter.lessonSlugs.map((slug, index) => {
            const lesson = lessonBySlug(slug);
            if (!lesson) return null;
            return <Link className={styles.lessonCard + (extended ? " " + styles.extendedCard : "")} href={"/matura/lekcja/" + lesson.slug} key={lesson.slug}>
              <span className={styles.lessonIndex}>{extended ? "ROZSZERZENIE" : "PODSTAWA"} · {String(index + 1).padStart(2, "0")}</span>
              <h3>{lesson.title}</h3>
              <p>{lesson.intro}</p>
              <span className={styles.lessonMeta}>{lesson.practices.length} ćwiczenia</span>
              <span className={styles.lessonArrow} aria-hidden="true">→</span>
            </Link>;
          })}
        </div>
      </section>)}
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
      <ContentsOverview grade={number} />
      <LevelSection grade={number} level="podstawa" />
      <LevelSection grade={number} level="rozszerzenie" />
      <p className={styles.note}>To autorski plan nauki zgodny z <a href="https://zpe.gov.pl/podstawa-programowa/szkola-ponadpodstawowa/matematyka" target="_blank" rel="noopener noreferrer">podstawą programową matematyki</a> i zakresem opisanym przez <a href="https://bip.cke.gov.pl/artykul/211/1659/egzamin-maturalny-w-formule-2023" target="_blank" rel="noopener noreferrer">CKE</a>. Nie jest kopią spisu treści jednego wydawnictwa. Szkoły mogą realizować działy w innej kolejności.</p>
      <div className={styles.nextNav}><Link href="/matura">← Wszystkie klasy</Link>{number < 4 && <Link href={"/matura/klasa/" + (number + 1)}>Klasa {number + 1} →</Link>}</div>
    </div>
  </main>;
}