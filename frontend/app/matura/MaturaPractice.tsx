"use client";

import { useState, useSyncExternalStore } from "react";
import type { MaturaLesson } from "../../lib/matura-curriculum";
import styles from "./matura.module.css";

const subscribe = () => () => {};
const clientReady = () => true;
const serverReady = () => false;

export function MaturaPractice({ practice }: { practice: MaturaLesson["practice"] }) {
  const [selected, setSelected] = useState<string | null>(null);
  const ready = useSyncExternalStore(subscribe, clientReady, serverReady);
  const solved = selected === practice.answer;

  return <section className={styles.exerciseCard} aria-label="Sprawdź się">
    <span className={styles.eyebrow}>Twoja kolej</span>
    <h2>Sprawdź się</h2>
    <p>{practice.question}</p>
    <div className={styles.options} role="group" aria-label="Odpowiedzi">
      {practice.options.map((option) => <button
        className={styles.option + (selected === option ? " " + (solved ? styles.correct : styles.incorrect) : "")}
        key={option} type="button" aria-pressed={selected === option} disabled={!ready || solved}
        onClick={() => setSelected(option)}
      >{option}</button>)}
    </div>
    {selected && <p className={styles.feedback + (solved ? " " + styles.success : "")} role="status">
      {solved ? "Dobrze! " + practice.explanation : "Jeszcze nie. Spójrz na zasadę i przykład, a potem wybierz inną odpowiedź."}
    </p>}
  </section>;
}
