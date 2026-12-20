"use client";

import { useState } from "react";
import { LearningHeader } from "../../components/LearningHeader";
import { ResultHunter } from "../../components/ResultHunter";
import { MoreMinigames } from "../../components/MoreMinigames";
import { MinigameCompletion } from "../../components/MinigameUI";

export default function Minigry() {
  const [run, setRun] = useState(0);
  return <main className="edu-app"><LearningHeader/><section className="edu-container" style={{ paddingTop: 48, paddingBottom: 80 }}>
    <span className="edu-eyebrow">Minigry matematyczne</span>
    <h1 className="study-games-title">Graj, ucz się i zdobywaj medale</h1>
    <p>Ukończ minigry, aby rozwijać swoją kolekcję medali.</p>
    <PlaceValueGame key={run} onAgain={() => setRun(value => value + 1)} />
    <ResultHunter />
    <MoreMinigames />
  </section></main>;
}

function PlaceValueGame({ onAgain }: { onAgain: () => void }) {
  const [tens, setTens] = useState(0);
  const [ones, setOnes] = useState(0);
  const [done, setDone] = useState(false);
  const number = tens * 10 + ones;
  return <section className="edu-number-builder" style={{ marginTop: 28 }} aria-label="Zbuduj liczbę 110">
    <header><span>Minigra 01</span><h2>Zbuduj liczbę 110</h2><p>Dodaj 10 dziesiątek i 10 jedności. Kliknięcie kafelka je usuwa.</p></header>
    <div className="edu-builder-shelves">
      <div><div className="edu-builder-shelf-title"><strong>Dziesiątki: {tens}</strong><button disabled={tens === 10 || done} onClick={() => setTens(tens + 1)}>+ Dodaj</button></div>
        <div className="edu-builder-tiles">{Array.from({ length: tens }, (_, index) => <button aria-label={"Usuń dziesiątkę " + (index + 1)} className="edu-builder-tile ten" onClick={() => setTens(tens - 1)} disabled={done} key={index}>10</button>)}</div>
      </div>
      <div><div className="edu-builder-shelf-title"><strong>Jedności: {ones}</strong><button disabled={ones === 10 || done} onClick={() => setOnes(ones + 1)}>+ Dodaj</button></div>
        <div className="edu-builder-tiles">{Array.from({ length: ones }, (_, index) => <button aria-label={"Usuń jedność " + (index + 1)} className="edu-builder-tile one" onClick={() => setOnes(ones - 1)} disabled={done} key={index}/>)}</div>
      </div>
    </div>
    <div className="edu-builder-result"><small>Twoja liczba</small><strong>{number}</strong><p>{tens} dziesiątek + {ones} jedności = {number}</p></div>
    {number === 110 && !done && <button className="edu-button edu-button-primary" style={{ marginTop: 18 }} onClick={() => setDone(true)}>Sprawdź liczbę 110</button>}
    {done && <MinigameCompletion id="PLACE_VALUE_BUILDER" answers={[String(tens), String(ones)]} onAgain={onAgain} />}
  </section>;
}
