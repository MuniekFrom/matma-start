"use client";

import { useState, useSyncExternalStore } from "react";
import type { MaturaLesson } from "../../lib/matura-curriculum";
import styles from "./matura.module.css";

const subscribe = () => () => {};
const clientReady = () => true;
const serverReady = () => false;

export function MaturaPractice({ practices }: { practices: MaturaLesson["practices"] }) {
  const [exerciseIndex, setExerciseIndex] = useState(0);
  const [selected, setSelected] = useState<string | null>(null);
  const ready = useSyncExternalStore(subscribe, clientReady, serverReady);
  const practice = practices[exerciseIndex];
  const solved = selected === practice.answer;
  const completed = solved && exerciseIndex === practices.length - 1;

  function goToNextExercise() {
    setSelected(null);
    setExerciseIndex((current) => Math.min(current + 1, practices.length - 1));
  }

  return <section className={styles.exerciseCard} aria-label="Ćwiczenia do lekcji">
    <div className={styles.exerciseTop}>
      <div><span className={styles.eyebrow}>Twoja kolej</span><h2>Sprawdź się</h2></div>
      <strong>{exerciseIndex + 1} z {practices.length}</strong>
    </div>
    <div className={styles.exerciseProgress} aria-label={`Postęp: ${exerciseIndex + 1} z ${practices.length}`}>
      <span style={{ width: `${((exerciseIndex + 1) / practices.length) * 100}%` }} />
    </div>
    <p className={styles.exerciseQuestion}>{practice.question}</p>
    <div className={styles.options} role="group" aria-label={`Odpowiedzi do ćwiczenia ${exerciseIndex + 1}`}>
      {practice.options.map((option) => <button
        className={styles.option + (selected === option ? " " + (solved ? styles.correct : styles.incorrect) : "")}
        key={option} type="button" aria-pressed={selected === option} disabled={!ready || solved}
        onClick={() => setSelected(option)}
      >{option}</button>)}
    </div>
    {selected && <div className={styles.feedback + (solved ? " " + styles.success : "")} role="status">
      <p>{solved ? "Dobrze! " + practice.explanation : "Jeszcze nie. Spójrz na zasadę i przykład, a potem wybierz inną odpowiedź."}</p>
      {solved && !completed && <button className={styles.nextExercise} type="button" onClick={goToNextExercise}>Następne ćwiczenie →</button>}
      {completed && <strong className={styles.completed}>✓ Ukończono wszystkie ćwiczenia w tej lekcji</strong>}
    </div>}
  </section>;
}