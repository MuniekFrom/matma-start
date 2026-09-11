import type { Metadata } from "next";
import Link from "next/link";
import Image from "next/image";
import { LearningHeader } from "../../components/LearningHeader";
import { InstallAppClient } from "./InstallAppClient";
import styles from "./aplikacja.module.css";

export const metadata: Metadata = {
  title: "Pobierz aplikację MatmaStart na telefon",
  description: "Zainstaluj MatmaStart bezpłatnie na iPhonie lub telefonie z Androidem.",
  alternates: { canonical: "/aplikacja" },
};

export default function AppDownloadPage() {
  return <main className={`edu-app ${styles.page}`}>
    <LearningHeader />
    <section className={styles.hero}>
      <div className={styles.heroCopy}>
        <span className={styles.eyebrow}>BEZPŁATNA APLIKACJA</span>
        <h1>Matematyka zawsze pod ręką.</h1>
        <p>Zainstaluj MatmaStart na ekranie głównym. Bez sklepu, bez opłat i bez osobnej rejestracji — korzystasz z tego samego konta i tych samych postępów.</p>
        <div className={styles.badges}><span>✓ iPhone</span><span>✓ Android</span><span>✓ Klasy 1–8</span></div>
      </div>
      <div className={styles.iconWrap}><Image src="/icons/icon-512.png" alt="Ikona aplikacji MatmaStart" width={220} height={220} priority unoptimized /><small>MatmaStart</small></div>
    </section>
    <section className={styles.content}>
      <div className={styles.heading}><span>INSTALACJA KROK PO KROKU</span><h2>Wybierz swój telefon</h2><p>Instalacja zajmuje mniej niż minutę.</p></div>
      <InstallAppClient />
      <div className={styles.features}>
        <article><span>01</span><strong>Ten sam materiał</strong><p>294 lekcje, ćwiczenia i Laboratorium.</p></article>
        <article><span>02</span><strong>Wspólne konto</strong><p>Postępy, punkty i medale synchronizują się ze stroną.</p></article>
        <article><span>03</span><strong>Pełny ekran</strong><p>Uruchamiasz MatmaStart jak zwykłą aplikację.</p></article>
      </div>
      <p className={styles.help}>Masz pytanie? <Link href="/">Wróć na stronę główną</Link>.</p>
    </section>
  </main>;
}



