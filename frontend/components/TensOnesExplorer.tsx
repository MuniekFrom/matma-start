"use client";

import { useState } from "react";

type Challenge = { number: number; prompt: string; answers: string[]; correct: string; explanation: string; };
type TileKind = "tens" | "ones";
const CHALLENGES: Challenge[] = [
  { number: 47, prompt: "Ile dziesiątek i jedności ma liczba 47?", answers: ["4 dziesiątki i 7 jedności", "7 dziesiątek i 4 jedności", "4 setki i 7 jedności"], correct: "4 dziesiątki i 7 jedności", explanation: "4 oznacza cztery pełne paczki po 10, czyli 40. Zostaje 7 pojedynczych jedności." },
  { number: 63, prompt: "Który zapis pokazuje liczbę 63?", answers: ["60 + 3", "6 + 30", "3 + 6"], correct: "60 + 3", explanation: "6 dziesiątek to 60, a 3 jedności to 3. Razem: 63." },
  { number: 80, prompt: "Ile jedności ma liczba 80?", answers: ["0 jedności", "8 jedności", "80 jedności"], correct: "0 jedności", explanation: "W 80 są 8 dziesiątek, czyli 80, i nie ma już pojedynczych jedności." },
  { number: 29, prompt: "Z jakich części składa się liczba 29?", answers: ["20 i 9", "2 i 9", "90 i 2"], correct: "20 i 9", explanation: "2 stoi na miejscu dziesiątek, więc oznacza 20. 9 stoi na miejscu jedności." }
];
function Blocks({ tens, ones }: { tens: number; ones: number }) { return <div className="edu-tens-ones-visual" aria-hidden="true"><div><small>Dziesiątki</small><div className="edu-tens-bars">{Array.from({ length: tens }, (_, item) => <span key={item}>10</span>)}</div></div><div><small>Jedności</small><div className="edu-ones-dots">{Array.from({ length: ones }, (_, item) => <i key={item} />)}</div></div></div>; }

export function TensOnesExplorer() {
  const [index, setIndex] = useState(0); const [selected, setSelected] = useState<string | null>(null);
  const [tensTiles, setTensTiles] = useState([1, 2, 3, 4]); const [onesTiles, setOnesTiles] = useState([5, 6, 7, 8, 9, 10, 11]);
  const [nextTile, setNextTile] = useState(12); const [removing, setRemoving] = useState<string | null>(null);
  const challenge = CHALLENGES[index]; const tens = Math.floor(challenge.number / 10); const ones = challenge.number % 10; const checked = selected !== null; const correct = selected === challenge.correct;
  const builtTens = tensTiles.length; const builtOnes = onesTiles.length; const builtNumber = builtTens * 10 + builtOnes;
  function nextChallenge() { setIndex((current) => (current + 1) % CHALLENGES.length); setSelected(null); }
  function addTile(kind: TileKind) { if ((kind === "tens" ? tensTiles : onesTiles).length >= 10) return; const id = nextTile; setNextTile((current) => current + 1); if (kind === "tens") setTensTiles((current) => [...current, id]); else setOnesTiles((current) => [...current, id]); }
  function removeTile(kind: TileKind, id: number) { const token = `${kind}-${id}`; setRemoving(token); window.setTimeout(() => { if (kind === "tens") setTensTiles((current) => current.filter((item) => item !== id)); else setOnesTiles((current) => current.filter((item) => item !== id)); setRemoving(null); }, 180); }
  return <section className="edu-tens-ones-explorer" id="cwiczenie-interaktywne" aria-labelledby="tens-ones-explorer-title">
    <header><span>Ćwiczenie interaktywne</span><h2 id="tens-ones-explorer-title">Zobacz liczbę, a potem ją rozłóż</h2><p>Każdy niebieski klocek to jedna dziesiątka. Żółte kropki to pojedyncze jedności.</p></header><div className="edu-tens-ones-workspace">
      <div className="edu-tens-ones-number" aria-label={`Liczba ${challenge.number}: ${tens} dziesiątek i ${ones} jedności`}><strong>{challenge.number}</strong><small>liczba do rozłożenia</small></div><Blocks tens={tens} ones={ones} />
      <div className="edu-tens-ones-question"><p>{challenge.prompt}</p><div role="group" aria-label="Wybierz odpowiedź">{challenge.answers.map((answer) => <button type="button" key={answer} className={checked && answer === challenge.correct ? "correct" : checked && answer === selected ? "incorrect" : ""} onClick={() => !checked && setSelected(answer)} disabled={checked}>{answer}</button>)}</div></div>
      {checked && <div className={`edu-tens-ones-feedback ${correct ? "success" : "retry"}`} role="status"><strong>{correct ? "Brawo! Dobra odpowiedź." : "Spróbuj jeszcze raz przy następnym przykładzie."}</strong><p>{challenge.explanation}</p><button type="button" onClick={nextChallenge}>{index === CHALLENGES.length - 1 ? "Zagraj jeszcze raz" : "Następny przykład →"}</button></div>}
      <section className="edu-number-builder" aria-labelledby="number-builder-title"><header><span>Twój kreator liczby</span><h3 id="number-builder-title">Klikaj kafelki i buduj własną liczbę</h3><p>Dodaj maksymalnie 10 dziesiątek i 10 jedności. Kliknij dodany kafelek, aby go odjąć.</p></header><div className="edu-builder-shelves"><div><div className="edu-builder-shelf-title"><strong>Dziesiątki: {builtTens}</strong><button type="button" onClick={() => addTile("tens")} disabled={builtTens === 10}>+ Dodaj dziesiątkę</button></div><div className="edu-builder-tiles">{tensTiles.map((id) => <button type="button" key={id} className={`edu-builder-tile ten ${removing === `tens-${id}` ? "removing" : ""}`} onClick={() => removeTile("tens", id)} aria-label="Usuń jedną dziesiątkę">10<i>−</i></button>)}</div></div><div><div className="edu-builder-shelf-title"><strong>Jedności: {builtOnes}</strong><button type="button" onClick={() => addTile("ones")} disabled={builtOnes === 10}>+ Dodaj jedność</button></div><div className="edu-builder-tiles">{onesTiles.map((id) => <button type="button" key={id} className={`edu-builder-tile one ${removing === `ones-${id}` ? "removing" : ""}`} onClick={() => removeTile("ones", id)} aria-label="Usuń jedną jedność"><i>−</i></button>)}</div></div></div><div className="edu-builder-result" aria-live="polite"><small>Twoja liczba</small><strong>{builtNumber}</strong><p>{builtTens} dziesiątek + {builtOnes} jedności = {builtNumber}</p>{builtOnes === 10 && <em>10 jedności można zamienić na kolejną dziesiątkę.</em>}</div></section>
    </div></section>;
}