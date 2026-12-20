import Link from "next/link";
import { Suspense } from "react";
import { GradeArt } from "../components/GradeArt";
import { LearningHeader } from "../components/LearningHeader";
import { StudyIcon } from "../components/StudyIcon";
import { QuickStart } from "../components/QuickStart";
import { StructuredData } from "../components/StructuredData";
import { getPublicStatistics } from "../lib/public-statistics";
import { getSiteUrl } from "../lib/site-url";
import "./home.css";

const subjects = [
  "Liczby i liczenie", "Dziesiątki i jedności", "Mnożenie i dzielenie", "Ułamki zwykłe",
  "Pola figur", "Procenty i skala", "Równania i potęgi", "Egzamin ósmoklasisty",
];

async function StudyStats() {
  const stats = await getPublicStatistics();
  const number = new Intl.NumberFormat("pl-PL");
  return <div className="start-stats">
    <span><StudyIcon name="book" size={18} />{stats ? number.format(stats.lessons) + " lekcji" : "Lekcje z przykładami"}</span>
    <span><StudyIcon name="pen" size={17} />{stats ? number.format(stats.exercises) + " ćwiczeń" : "Ćwiczenia z podpowiedziami"}</span>
  </div>;
}

export default async function Home() {
  const siteUrl = await getSiteUrl();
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

      <section className="start-hero">
        <div className="edu-container start-grid">
          <div className="start-intro">
            <span className="start-eyeline"><StudyIcon name="cap" /> Matematyka dla klas 1–8</span>
            <h1>Zrozum matematykę.<br /><em>Krok po kroku.<svg viewBox="0 0 310 20" fill="none" preserveAspectRatio="none" aria-hidden="true">
              <path d="M3 16Q134 -6 307 10Q187 6 77 17" stroke="#ffbf31" strokeWidth="5" strokeLinecap="round" strokeLinejoin="round"/>
            </svg></em></h1>
            <p>Wybierz temat, zobacz rozwiązany przykład i spróbuj samodzielnie. Gdy utkniesz, skorzystaj z podpowiedzi.</p>
            <div className="start-actions">
              <Link className="edu-button edu-button-primary" href="#klasy">Wybierz klasę <StudyIcon name="arrow" /></Link>
              <Link className="edu-button start-alt" href="#rozgrzewka"><StudyIcon name="target" /> Spróbuj teraz</Link>
            </div>
            <Suspense fallback={<div className="start-stats" />}><StudyStats /></Suspense>
          </div>
          <div className="start-art" aria-hidden="true" />
        </div>
      </section>

      <section id="klasy" className="edu-container start-classes">
        <div className="start-row">
          <h2>Wybierz swoją klasę</h2>
          <Link href="/matura"><StudyIcon name="cap" /> Liceum i matura <StudyIcon name="arrow" size={17} /></Link>
        </div>
        <div className="start-cards">
          {subjects.map((subject, index) => (
            <Link href={"/klasa/" + (index + 1)} key={subject} prefetch={false}>
              <GradeArt grade={index + 1} />
              <strong>Klasa {index + 1}</strong>
              <span>{subject}</span>
              <StudyIcon name="arrow" size={21} />
            </Link>
          ))}
        </div>
      </section>
      <section className="edu-container start-explore" aria-label="Inne sposoby nauki">
        <Link href="/zadanie-dnia"><StudyIcon name="flame" size={28} /><div><h3>Zadanie dnia</h3><p>Rozwiąż zadanie dla swojej klasy i przedłuż serię.</p></div><StudyIcon name="next" /></Link>
        <Link href="/minigry"><StudyIcon name="game" size={28} /><div><h3>Minigry</h3><p>Upoluj wynik lub odkryj szyfr i zdobądź medal.</p></div><StudyIcon name="next" /></Link>
        <Link href="/laboratorium"><StudyIcon name="flask" size={28} /><div><h3>Laboratorium</h3><p>Buduj liczby, składaj bryły i badaj wykresy.</p></div><StudyIcon name="next" /></Link>
      </section>
      <section className="start-method" id="rozgrzewka">
        <div className="edu-container" id="metoda">
          <div>
            <h2>Jak się uczymy?</h2>
            <ol>
              <li><b>1</b><div><h3>Poznaj zasadę</h3><p>Krótki opis i przykład z życia pomagają zrozumieć temat.</p></div></li>
              <li><b>2</b><div><h3>Prześledź rozwiązanie</h3><p>Sprawdź, skąd bierze się każdy kolejny krok.</p></div></li>
              <li><b>3</b><div><h3>Teraz Twoja kolej</h3><p>Rozwiąż zadanie. Możesz poprawić odpowiedź i skorzystać ze wskazówki.</p></div></li>
            </ol>
          </div>
          <QuickStart />
        </div>
      </section>
      <section className="edu-container start-senior">
        <div><h2>Matma Start Matura</h2><p>Klasy 1–4 liceum. Wybierz podstawę lub rozszerzenie i ułóż swój plan powtórek.</p></div>
        <Link href="/matura" className="edu-button">Przejdź do matury <StudyIcon name="arrow" /></Link>
      </section>
    </main>
  );
}
