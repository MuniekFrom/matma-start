import { useEffect, useState } from "react";
import { Stage, MinigameCompletion } from "./MinigameUI";
import type { Game } from "./MoreMinigames";
import { roundProof, type MinigameRound } from "./useMinigameRounds";

function QuizGame({ game, rounds, onAgain, initialAnswers = [] }: { game: Game; rounds: MinigameRound[]; onAgain: () => void; initialAnswers?: string[] }) {
  const [index, setIndex] = useState(0);
  const [answers, setAnswers] = useState<string[]>(initialAnswers);
  const [wrong, setWrong] = useState("");
  const [showHint, setShowHint] = useState(false);
  const [seconds, setSeconds] = useState(90);
  useEffect(() => {
    if (game.id !== "ROMAN_CIPHER" || index >= rounds.length || seconds === 0) return;
    const timer = window.setTimeout(() => setSeconds(value => value - 1), 1000);
    return () => window.clearTimeout(timer);
  }, [game.id, index, rounds.length, seconds]);
  const round = rounds[index];
  const escape = game.id === "ESCAPE_ROOM";
  return <Stage title={game.title} intro={game.description}>
    {round && game.id === "ROMAN_CIPHER" && seconds === 0 ? <div role="status"><h3>Czas minął</h3><p>Spróbuj ponownie i odczytaj nowe szyfry w 90 sekund.</p><button onClick={onAgain}>Zagraj ponownie</button></div> : round ? <>
      <p className="edu-game-progress">{escape ? "Drzwi" : "Runda"} {index + 1}/{rounds.length}</p>
      {game.id === "ROMAN_CIPHER" && <p className="edu-game-timer" aria-label={"Pozostały czas: " + seconds + " sekund"}>⏱ {seconds} s</p>}
      <h3>{round.question}</h3>
      {round.steps.length > 0 && <div className="edu-game-visual"><ol>{round.steps.map((step, position) => <li key={position}>{step}</li>)}</ol></div>}
      {round.visual && <div className="edu-game-visual">{round.visual}</div>}
      {escape && (showHint ? <p className="edu-game-clue">{round.hint}</p> : <button className="edu-game-hint" onClick={() => setShowHint(true)}>Pokaż podpowiedź</button>)}
      <div className="edu-game-options" role="group" aria-label="Odpowiedzi">
        {round.options.map(option => <button key={option} className={wrong === option ? "incorrect" : ""} onClick={() => {
          if (option === round.answer) { setAnswers([...answers, roundProof(round, option)]); setIndex(index + 1); setWrong(""); setShowHint(false); }
          else setWrong(option);
        }}>{option}</button>)}
      </div>
      {wrong && <p className="edu-game-error" role="status">To nie ten wynik. Spróbuj jeszcze raz.</p>}
      {index > 0 && <p className="edu-game-explanation">Poprzedni etap: {rounds[index - 1].explanation}</p>}
    </> : <MinigameCompletion id={game.id} answers={answers} onAgain={onAgain} />}
  </Stage>;
}

function Shop({ game, rounds, onAgain }: { game: Game; rounds: MinigameRound[]; onAgain: () => void }) {
  const [index, setIndex] = useState(0);
  const [money, setMoney] = useState<number[]>([]);
  const [answers, setAnswers] = useState<string[]>([]);
  const [feedback, setFeedback] = useState("");
  const denominations = [1, 2, 5, 10, 20, 50];
  const total = money.reduce((sum, value) => sum + value, 0);
  const round = rounds[index];
  function check() {
    if (!round) return;
    const target = Number(round.answer);
    if (total !== target) { setFeedback(total > target ? "Za dużo. Kliknij dodany nominał, aby go odjąć." : "To jeszcze nie jest właściwa kwota. Sprawdź obliczenie."); return; }
    setAnswers([...answers, roundProof(round, String(total))]);
    setIndex(index + 1);
    setMoney([]);
    setFeedback("Dobrze! " + round.explanation);
  }
  return <Stage title={game.title} intro="Dodawaj nominały, a kliknięciem usuwaj je z portfela. Monety: 1, 2 i 5 zł; banknoty: 10, 20 i 50 zł.">
    {round ? <>
      <p className="edu-game-progress">Zakup {index + 1}/{rounds.length}</p>
      <h3>{round.question}</h3>
      <div className="edu-builder-result"><strong>{total} zł</strong><p>{round.kind === "CHANGE" ? "Oblicz resztę i ułóż ją z nominałów." : "Ułóż dokładną kwotę z paragonu."}</p></div>
      <div className="edu-game-options" role="group" aria-label="Nominały do dodania">{denominations.map(value => <button key={value} onClick={() => { setMoney([...money, value]); setFeedback(""); }}>+ {value} zł</button>)}</div>
      <div className="edu-game-wallet" aria-label="Dodane nominały">{money.map((value, position) => <button key={position} aria-label={"Usuń " + value + " zł"} onClick={() => { setMoney(money.filter((_, i) => i !== position)); setFeedback(""); }}>{value} zł ×</button>)}</div>
      <button className="edu-button edu-button-primary" onClick={check}>Sprawdź kwotę</button>
      {feedback && <p role="status">{feedback}</p>}
    </> : <MinigameCompletion id={game.id} answers={answers} onAgain={onAgain} />}
  </Stage>;
}

function Runner({ game, rounds, onAgain }: { game: Game; rounds: MinigameRound[]; onAgain: () => void }) {
  const [index, setIndex] = useState(0);
  const [answers, setAnswers] = useState<string[]>([]);
  const [wrong, setWrong] = useState("");
  const round = rounds[index];
  return <Stage title={game.title} intro="Każda dobra odpowiedź przesuwa biegacza o jeden etap.">
    <div className="edu-game-track" aria-label={"Postęp: " + index + " z " + rounds.length + " etapów"}><i style={{ left: (4 + index * 88 / rounds.length) + "%" }}>🏃</i><span>START</span><span>META</span></div>
    {round && <div className="edu-number-axis" aria-label="Oś liczbowa z możliwymi wynikami">{[...round.options].sort((a, b) => Number(a) - Number(b)).map(value => <span key={value}>{value}</span>)}</div>}
    {round ? <><p className="edu-game-progress">Etap {index + 1}/{rounds.length}</p><h3>{round.question}</h3><div className="edu-game-options" role="group" aria-label="Wyniki">{round.options.map(option => <button key={option} className={wrong === option ? "incorrect" : ""} onClick={() => {
      if (option === round.answer) { setAnswers([...answers, roundProof(round, option)]); setIndex(index + 1); setWrong(""); }
      else setWrong(option);
    }}>{option}</button>)}</div>{wrong && <p role="status">Zły wynik — biegacz czeka. Spróbuj ponownie.</p>}</> : <MinigameCompletion id={game.id} answers={answers} onAgain={onAgain} />}
  </Stage>;
}

function Fraction({ game, rounds, onAgain }: { game: Game; rounds: MinigameRound[]; onAgain: () => void }) {
  const [index, setIndex] = useState(0);
  const [selected, setSelected] = useState<number[]>([]);
  const [answers, setAnswers] = useState<string[]>([]);
  const [feedback, setFeedback] = useState("");
  const round = rounds[index];
  const [numerator, denominator] = round?.kind === "PAINT" ? round.answer.split("/").map(Number) : [0, 0];
  function check() {
    if (!round) return;
    if (selected.length !== numerator) { setFeedback("Sprawdź liczbę zamalowanych części."); return; }
    setAnswers([...answers, roundProof(round, round.answer)]);
    setSelected([]);
    setIndex(index + 1);
    setFeedback("");
  }
  return <Stage title={game.title} intro="Dotykaj części, aby je zamalować lub odznaczyć. Każda próba przynosi inne ułamki.">
    {round?.kind === "PAINT" ? <>
      <p className="edu-game-progress">Figura {index + 1}/{rounds.length}</p>
      <h3>{round.question}</h3>
      <div className="edu-fraction-pizza" role="group" aria-label="Części figury">{Array.from({ length: denominator }, (_, part) => <button key={part} className={selected.includes(part) ? "on" : ""} aria-pressed={selected.includes(part)} aria-label={"Część " + (part + 1)} onClick={() => { setSelected(selected.includes(part) ? selected.filter(value => value !== part) : [...selected, part]); setFeedback(""); }}>{selected.includes(part) ? "●" : "○"}</button>)}</div>
      <p>Zamalowano {selected.length} z {denominator} równych części.</p>
      <button className="edu-button edu-button-primary" onClick={check}>Sprawdź ułamek</button>
      {feedback && <p role="status">{feedback}</p>}
    </> : round ? <>
      <p className="edu-game-progress">Porównanie {index + 1}/{rounds.length}</p>
      <h3>{round.question}</h3>
      <div className="edu-game-options" role="group" aria-label="Znaki porównania">{round.options.map(sign => <button key={sign} onClick={() => {
        if (sign === round.answer) { setAnswers([...answers, roundProof(round, sign)]); setIndex(index + 1); setFeedback(""); }
        else setFeedback("Sprawdź wielkość obu ułamków i spróbuj ponownie.");
      }}>{sign}</button>)}</div>
      {feedback && <p role="status">{feedback}</p>}
    </> : <MinigameCompletion id={game.id} answers={answers} onAgain={onAgain} />}
  </Stage>;
}

function Geometry({ game, rounds, onAgain }: { game: Game; rounds: MinigameRound[]; onAgain: () => void }) {
  const [points, setPoints] = useState<string[]>([]);
  const [built, setBuilt] = useState(false);
  const [error, setError] = useState("");
  const corners = ["0,0", "3,0", "3,2", "0,2"];
  function check() {
    if (points.length === 4 && corners.every(point => points.includes(point))) { setBuilt(true); setError(""); }
    else setError("Zaznacz cztery narożniki prostokąta: szerokość 3 kratki, wysokość 2 kratki.");
  }
  if (built) return <QuizGame game={game} rounds={rounds} initialAnswers={["0,0|3,0|3,2|0,2"]} onAgain={onAgain} />;
  return <Stage title={game.title} intro="Najpierw zbuduj prostokąt na siatce, później policz pole i obwód różnych figur.">
    <h3>Zaznacz cztery wierzchołki prostokąta o szerokości 3 kratek i wysokości 2 kratek. Zacznij w punkcie (0,0).</h3>
    <div className="edu-geometry-grid" role="group" aria-label="Siatka punktów">{Array.from({ length: 16 }, (_, index) => {
      const point = (index % 4) + "," + Math.floor(index / 4);
      return <button key={point} aria-label={"Punkt " + point} aria-pressed={points.includes(point)} onClick={() => { setPoints(points.includes(point) ? points.filter(value => value !== point) : [...points, point]); setError(""); }}><span>●</span></button>;
    })}</div>
    <p>Wybrano {points.length} punkty. Kliknij zaznaczony punkt, aby go usunąć.</p>
    <button className="edu-button edu-button-primary" onClick={check}>Sprawdź figurę</button>
    {error && <p className="edu-game-error" role="status">{error}</p>}
  </Stage>;
}

function Probability({ game, rounds, onAgain }: { game: Game; rounds: MinigameRound[]; onAgain: () => void }) {
  const [prediction, setPrediction] = useState("");
  const [rolls, setRolls] = useState<number[]>([]);
  const [guess, setGuess] = useState("");
  const round = rounds[0];
  const winning = new Set(round.visual.split(",").map(Number));
  const hits = rolls.filter(value => winning.has(value)).length;
  const complete = guess === hits + "/10";
  const options = [...new Set([Math.max(0, hits - 1), hits, Math.min(10, hits + 1)])].map(value => value + "/10");
  function roll() {
    if (rolls.length >= 10) return;
    const random = new Uint32Array(1);
    crypto.getRandomValues(random);
    setRolls([...rolls, random[0] % 6 + 1]);
  }
  return <Stage title={game.title} intro="Sprawdź, czy przewidywana szansa zgadza się z krótką serią losowań.">
    {!prediction ? <><h3>{round.question}</h3><div className="edu-game-options" role="group" aria-label="Przewidywana szansa">{round.options.map(value => <button key={value} onClick={() => { if (value === round.answer) { setPrediction(value); setGuess(""); } else setGuess("To jeszcze nie ta szansa. " + round.hint); }}>{value}</button>)}</div>{guess && <p role="status">{guess}</p>}</> : <>
      <p>Szansa teoretyczna: {round.answer}. Wynik dziesięciu rzutów może być inny.</p>
      <div className="edu-builder-result"><strong>{rolls.at(-1) ?? "?"}</strong><p>Rzuty: {rolls.length}/10 · Wygrane: {hits}</p></div>
      <div className="edu-game-dice" aria-label="Wyniki rzutów">{rolls.map((value, index) => <span key={index}>{value}</span>)}</div>
      {rolls.length < 10 ? <button className="edu-button edu-button-primary" onClick={roll}>Rzuć kostką</button> : !complete ? <>
        <h3>Jaka część dziesięciu wyników była wygrywająca?</h3>
        <div className="edu-game-options" role="group" aria-label="Częstość wygrywających wyników">{options.map(value => <button key={value} onClick={() => setGuess(value)}>{value}</button>)}</div>
        {guess && <p role="status">{guess === hits + "/10" ? "" : "Przelicz wygrywające wyniki i spróbuj ponownie."}</p>}
      </> : <><p>Zaobserwowano {hits}/10 wygrywających wyników. Mała próba nie musi dać dokładnie {round.answer}.</p><MinigameCompletion id={game.id} answers={[roundProof(round, prediction), ...rolls.map(String), guess]} onAgain={onAgain} /></>}
    </>}
  </Stage>;
}

export function GameView({ game, rounds, onAgain }: { game: Game; rounds: MinigameRound[]; onAgain: () => void }) {
  if (game.id === "PROBABILITY_LAB") return <Probability game={game} rounds={rounds} onAgain={onAgain} />;
  if (game.id === "MATH_SHOP") return <Shop game={game} rounds={rounds} onAgain={onAgain} />;
  if (game.id === "NUMBER_RUNNER") return <Runner game={game} rounds={rounds} onAgain={onAgain} />;
  if (game.id === "FRACTION_FACTORY") return <Fraction game={game} rounds={rounds} onAgain={onAgain} />;
  if (game.id === "GEOMETRY_MASTER") return <Geometry game={game} rounds={rounds} onAgain={onAgain} />;
  return <QuizGame game={game} rounds={rounds} onAgain={onAgain} />;
}
