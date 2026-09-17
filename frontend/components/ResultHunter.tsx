"use client";

import { useState } from "react";
import { MinigameCompletion } from "./MoreMinigames";
import { roundProof, useMinigameRounds } from "./useMinigameRounds";

export function ResultHunter() {
  const [run, setRun] = useState(0);
  return <ResultHunterRun key={run} onAgain={() => setRun(value => value + 1)} />;
}

function ResultHunterRun({ onAgain }: { onAgain: () => void }) {
  const { rounds, error } = useMinigameRounds("RESULT_HUNTER");
  const [index, setIndex] = useState(0);
  const [answers, setAnswers] = useState<string[]>([]);
  const [chosen, setChosen] = useState<string | null>(null);
  const score = rounds ? answers.filter((entry, position) => entry === roundProof(rounds[position], rounds[position].answer)).length : 0;
  const round = rounds?.[index];
  function next() {
    if (!round || chosen === null) return;
    setAnswers([...answers, roundProof(round, chosen)]);
    setChosen(null);
    setIndex(index + 1);
  }
  return <section className="edu-number-builder" style={{ marginTop: 28 }} aria-label="Łowca wyniku">
    <header><span>Minigra 02</span><h2>Łowca wyniku</h2><p>W każdej próbie dostaniesz inne działania. Do medalu potrzeba 4 z 5 trafień.</p></header>
    {error ? <button onClick={onAgain}>Spróbuj ponownie</button> : !rounds ? <p role="status">Losuję pięć nowych zadań…</p> : round ? <>
      <div className="edu-builder-result"><small>Runda {index + 1}/{rounds.length}</small><strong>{round.question}</strong><p>Wynik: {score}</p></div>
      <div className="edu-tens-ones-question" style={{ marginTop: 16 }}><div role="group" aria-label="Wyniki do wyboru">{round.options.map(value => <button key={value} className={chosen === value ? (value === round.answer ? "correct" : "incorrect") : ""} disabled={chosen !== null} onClick={() => setChosen(value)}>{value}</button>)}</div></div>
      {chosen !== null && <><p role="status">{chosen === round.answer ? "Trafione!" : "Poprawny wynik: " + round.answer}</p><button className="edu-button edu-button-primary" onClick={next}>{index === rounds.length - 1 ? "Zobacz wynik" : "Następna runda"}</button></>}
    </> : <>
      <h3>{score}/{rounds.length} trafionych wyników</h3>
      {score >= 4 ? <MinigameCompletion id="RESULT_HUNTER" answers={answers} onAgain={onAgain} /> : <><p>Do medalu potrzeba co najmniej 4 trafień. Spróbuj ponownie z innymi działaniami.</p><button onClick={onAgain}>Zagraj ponownie</button></>}
    </>}
  </section>;
}
