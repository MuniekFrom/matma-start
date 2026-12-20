"use client";

import { useState } from "react";
import Link from "next/link";
import { StudyIcon } from "./StudyIcon";
import { useClientReady } from "./useClientReady";

const rounds = [
  { question: "Ile to jest połowa z 18?", options: [6, 9, 12], correct: 9, hint: "Podziel 18 na dwie równe części.", solution: "18 : 2 = 9. Dwie dziewiątki dają razem 18." },
  { question: "Ile boków mają razem trzy trójkąty?", options: [9, 6, 12], correct: 9, hint: "Każdy trójkąt ma trzy boki.", solution: "Trzy trójkąty po trzy boki dają 3 · 3 = 9 boków." },
  { question: "Ile minut trwa kwadrans?", options: [10, 20, 15], correct: 15, hint: "Kwadrans to ćwierć godziny.", solution: "Godzina ma 60 minut. Dzielimy 60 przez 4 i otrzymujemy 15." },
];

export function QuickStart() {
  const ready = useClientReady();
  const [index, setIndex] = useState(0);
  const [answer, setAnswer] = useState<number>();
  const round = rounds[index];
  const solved = answer === round.correct;
  const last = index === rounds.length - 1;

  return <section className="warmup" aria-labelledby="warmup-question">
    <strong>Rozgrzewka · {index + 1} z {rounds.length}</strong>
    <h3 id="warmup-question">{round.question}</h3>
    <div>{round.options.map(option => <button key={option} type="button" disabled={!ready || solved}
      onClick={() => setAnswer(option)} aria-pressed={option === answer}
      className={option === answer ? solved ? "success" : "retry" : undefined}>
      {option}{option === answer && <StudyIcon name={solved ? "check" : "close"} size={16} />}
    </button>)}</div>
    <p aria-live="polite">{solved ? "Brawo! " + round.solution : answer === undefined ? "Wybierz odpowiedź i sprawdź swój pomysł." : "Spróbuj jeszcze raz. " + round.hint}</p>
    {solved && (last ? <Link href="/minigry">Zagraj w minigry <StudyIcon name="arrow" /></Link> :
      <button type="button" onClick={() => { setIndex(index + 1); setAnswer(undefined); }}>Kolejne pytanie <StudyIcon name="arrow" /></button>)}
  </section>;
}
