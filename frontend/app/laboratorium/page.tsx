"use client";

import Link from "next/link";
import { LearningHeader } from "../../components/LearningHeader";
import { MathLabGallery } from "../../components/InteractiveMathLab";

export default function LaboratoryPage() {
  return (
    <main className="edu-app edu-laboratory-page">
      <LearningHeader />
      <section className="edu-laboratory-hero">
        <div className="edu-container">
          <div><span>Laboratorium matematyczne</span><h1>Najpierw zobacz.<br />Potem policz.</h1><p>Przesuwaj, buduj i sprawdzaj. Każda pomoc pokazuje sens działania, zanim pojawi się wzór.</p></div>
          <aside><strong>9</strong><span>interaktywnych pomocy</span><p>Od klasy 1 do 8</p></aside>
        </div>
      </section>
      <div className="edu-container edu-laboratory-shell">
        <div className="edu-laboratory-intro"><div><small>Wybierz narzędzie</small><h2>Co chcesz dzisiaj zobaczyć?</h2></div><p>Te same pomoce pojawiają się automatycznie w odpowiednich lekcjach.</p></div>
        <MathLabGallery />
        <div className="edu-laboratory-next"><div><small>Gotowy na lekcję?</small><strong>Wybierz swoją klasę i przejdź od obrazu do samodzielnych ćwiczeń.</strong></div><Link href="/#klasy">Zobacz klasy 1–8 <span>→</span></Link></div>
      </div>
    </main>
  );
}
