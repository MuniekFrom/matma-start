"use client";

import { useState } from "react";
import { MinigameCompletion } from "./MoreMinigames";

const rounds = [
  { expression: "36 + 27", correct: 63, choices: [53, 63, 73] },
  { expression: "84 − 29", correct: 55, choices: [45, 55, 65] },
  { expression: "7 · 8", correct: 56, choices: [48, 54, 56] },
  { expression: "72 : 9", correct: 8, choices: [7, 8, 9] },
  { expression: "125 + 75", correct: 200, choices: [190, 200, 210] },
];

export function ResultHunter() {
  const [run, setRun] = useState(0);
  return <ResultHunterRun key={run} onAgain={() => setRun(value => value + 1)} />;
}

function ResultHunterRun({ onAgain }: { onAgain: () => void }) {
  const [index, setIndex] = useState(0);
  const [answers, setAnswers] = useState<string[]>([]);
  const [chosen, setChosen] = useState<number | null>(null);
  const score = answers.filter((answer, position) => Number(answer) === rounds[position].correct).length;
  const round = rounds[index];
  function next() {
    if (chosen === null) return;
    setAnswers([...answers, String(chosen)]);
    setChosen(null);
    setIndex(index + 1);
  }
  return <section className="edu-number-builder" style={{ marginTop: 28 }} aria-label="Łowca wyniku">
    <header><span>Minigra 02</span><h2>Łowca wyniku</h2><p>Wybierz poprawny wynik. Do medalu potrzebujesz 4 z 5 trafień.</p></header>
    {round ? <>
      <div className="edu-builder-result"><small>Runda {index + 1}/5</small><strong>{round.expression} = ?</strong><p>Wynik: {score}</p></div>
      <div className="edu-tens-ones-question" style={{ marginTop: 16 }}><div role="group" aria-label="Wyniki do wyboru">{round.choices.map(value => <button key={value} className={chosen === value ? (value === round.correct ? "correct" : "incorrect") : ""} disabled={chosen !== null} onClick={() => setChosen(value)}>{value}</button>)}</div></div>
      {chosen !== null && <><p role="status">{chosen === round.correct ? "Trafione!" : "Poprawny wynik: " + round.correct}</p><button className="edu-button edu-button-primary" onClick={next}>{index === rounds.length - 1 ? "Zobacz wynik" : "Następna runda"}</button></>}
    </> : <>
      <h3>{score}/5 trafionych wyników</h3>
      {score >= 4 ? <MinigameCompletion id="RESULT_HUNTER" answers={answers} onAgain={onAgain} /> : <><p>Do medalu potrzeba co najmniej 4 trafień. Spróbuj ponownie.</p><button onClick={onAgain}>Zagraj ponownie</button></>}
    </>}
  </section>;
}
