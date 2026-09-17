"use client";

import { useEffect, useState, type ReactNode } from "react";
import Link from "next/link";
import { api } from "../lib/api";
import { useAuth } from "./AuthContext";

type GameId = "MATH_SHOP" | "NUMBER_RUNNER" | "FRACTION_FACTORY" | "ERROR_DETECTIVE" | "GEOMETRY_MASTER" | "PROPORTION_DUEL" | "ROMAN_CIPHER" | "PROBABILITY_LAB" | "ESCAPE_ROOM";
type Game = { id: GameId; title: string; grade: string; icon: string; description: string };
type Round = { question: string; options: string[]; answer: string; explanation: string; visual?: ReactNode };

const games: Game[] = [
  { id: "MATH_SHOP", title: "Sklep matematyczny", grade: "Klasy 1–4", icon: "🛒", description: "Płać, wydawaj resztę i poprawiaj kwoty." },
  { id: "NUMBER_RUNNER", title: "Wyścig po osi liczbowej", grade: "Klasy 2–6", icon: "🏃", description: "Przesuwaj pionek po dobrym obliczeniu." },
  { id: "FRACTION_FACTORY", title: "Fabryka ułamków", grade: "Klasy 4–6", icon: "🍕", description: "Zamaluj części i porównaj ułamki." },
  { id: "ERROR_DETECTIVE", title: "Detektyw błędów", grade: "Klasy 4–8", icon: "🔎", description: "Wskaż pierwszy błędny krok rozwiązania." },
  { id: "GEOMETRY_MASTER", title: "Mistrz geometrii", grade: "Klasy 4–8", icon: "📐", description: "Odczytaj boki i oblicz pole lub obwód." },
  { id: "PROPORTION_DUEL", title: "Pojedynek proporcji", grade: "Klasy 6–8", icon: "⚖️", description: "Rozwiąż trzy problemy z różnych sytuacji." },
  { id: "ROMAN_CIPHER", title: "Szyfr rzymski", grade: "Klasy 3–8", icon: "Ⅹ", description: "Odczytuj i zapisuj liczby rzymskie." },
  { id: "PROBABILITY_LAB", title: "Laboratorium prawdopodobieństwa", grade: "Klasy 7–8", icon: "🎲", description: "Przewiduj, losuj i porównaj wyniki." },
  { id: "ESCAPE_ROOM", title: "Matematyczny escape room", grade: "Klasy 4–8", icon: "🔐", description: "Rozwiąż zagadki, aby otworzyć trzy drzwi." },
];

const detectiveRounds: Round[] = [
  { question: "Ola liczy 48 : 6. Który krok jest pierwszy błędny?", options: ["Krok 1", "Krok 2", "Krok 3"], answer: "Krok 2", explanation: "48 : 6 = 8, bo 6 · 8 = 48.", visual: <ol><li>48 : 6 = ?</li><li>6 · 6 = 48</li><li>Zatem 48 : 6 = 6</li></ol> },
  { question: "Bartek oblicza 3/4 + 1/4. Który krok jest pierwszy błędny?", options: ["Krok 1", "Krok 2", "Krok 3"], answer: "Krok 3", explanation: "Przy wspólnym mianowniku dodajemy liczniki: 3/4 + 1/4 = 4/4 = 1.", visual: <ol><li>Mianowniki są jednakowe: 4.</li><li>Dodajemy liczniki: 3 + 1 = 4.</li><li>Wynik to 4/8.</li></ol> },
  { question: "Zosia liczy obwód kwadratu o boku 5 cm. Który krok jest pierwszy błędny?", options: ["Krok 1", "Krok 2", "Krok 3"], answer: "Krok 2", explanation: "Kwadrat ma cztery równe boki: 4 · 5 cm = 20 cm.", visual: <ol><li>Bok ma długość 5 cm.</li><li>Obwód to 5 cm · 5 cm.</li><li>Obwód wynosi 25 cm².</li></ol> },
];

const geometryRounds: Round[] = [
  { question: "Prostokąt ma boki 6 cm i 4 cm. Jakie ma pole?", options: ["10 cm²", "20 cm²", "24 cm²"], answer: "24 cm²", explanation: "Pole to długość razy szerokość: 6 · 4 = 24 cm².", visual: <div className="edu-game-rectangle">6 cm × 4 cm</div> },
  { question: "Prostokąt ma boki 6 cm i 4 cm. Jaki ma obwód?", options: ["10 cm", "20 cm", "24 cm"], answer: "20 cm", explanation: "Obwód to suma wszystkich boków: 6 + 4 + 6 + 4 = 20 cm.", visual: <div className="edu-game-rectangle">6 cm × 4 cm</div> },
  { question: "Kwadrat ma bok 4 cm. Jakie ma pole?", options: ["8 cm²", "16 cm²", "16 cm"], answer: "16 cm²", explanation: "Pole to 4 · 4 = 16 cm². Jednostką pola jest cm².", visual: <div className="edu-game-square">4 cm</div> },
];

const proportionRounds: Round[] = [
  { question: "Na 4 osoby potrzeba 300 g mąki. Ile potrzeba na 6 osób?", options: ["400 g", "450 g", "600 g"], answer: "450 g", explanation: "Na jedną osobę przypada 75 g, więc na 6 osób: 6 · 75 = 450 g." },
  { question: "Na mapie 2 cm odpowiadają 6 km. Ile kilometrów oznaczają 4 cm?", options: ["8 km", "12 km", "24 km"], answer: "12 km", explanation: "Długość na mapie podwoiła się, więc odległość też: 2 · 6 = 12 km." },
  { question: "3 kg jabłek kosztują 12 zł. Ile kosztuje 4,5 kg?", options: ["16 zł", "18 zł", "20 zł"], answer: "18 zł", explanation: "Kilogram kosztuje 4 zł. Za 4,5 kg zapłacisz 4,5 · 4 = 18 zł." },
];

const romanRounds: Round[] = [
  { question: "Co oznacza XLIV?", options: ["34", "44", "54"], answer: "44", explanation: "XL = 40, IV = 4, razem 44." },
  { question: "Jak zapisać 19 cyframi rzymskimi?", options: ["IXX", "XIX", "XVIV"], answer: "XIX", explanation: "19 to 10 + 9, czyli X + IX." },
  { question: "Co oznacza XC?", options: ["40", "90", "110"], answer: "90", explanation: "X przed C odejmuje 10 od 100." },
  { question: "Jak zapisać 48 cyframi rzymskimi?", options: ["XLVIII", "XXXXVIII", "IL"], answer: "XLVIII", explanation: "40 = XL i 8 = VIII." },
];

const escapeRounds: Round[] = [
  { question: "Drzwi 1: W skrzyni jest 5 kluczy, obok leżą 3. Ile jest kluczy razem?", options: ["7", "8", "9"], answer: "8", explanation: "5 + 3 = 8.", visual: <p className="edu-game-clue">Podpowiedź: policz wszystkie klucze.</p> },
  { question: "Drzwi 2: Na 6 półkach są po 7 książek. Ile książek jest razem?", options: ["36", "42", "48"], answer: "42", explanation: "6 · 7 = 42.", visual: <p className="edu-game-clue">Podpowiedź: użyj mnożenia.</p> },
  { question: "Drzwi 3: 48 kodów dzielimy równo między 4 strażników. Ile otrzyma każdy?", options: ["10", "12", "16"], answer: "12", explanation: "48 : 4 = 12.", visual: <p className="edu-game-clue">Podpowiedź: odwróć mnożenie 4 · ? = 48.</p> },
];

function Stage({ title, intro, children }: { title: string; intro: string; children: ReactNode }) {
  return <section className="edu-number-builder edu-minigame-stage" aria-label={title}><h2>{title}</h2><p>{intro}</p>{children}</section>;
}

export function MinigameCompletion({ id, answers, onAgain }: { id: string; answers: string[]; onAgain: () => void }) {
  const { user } = useAuth();
  const [state, setState] = useState<"ready" | "saving" | "saved">("ready");
  const [error, setError] = useState("");
  async function save() {
    if (!user) { setState("saved"); return; }
    setState("saving");
    setError("");
    try {
      await api("/api/minigames/" + id + "/complete", { method: "POST", headers: { "Content-Type": "application/json" }, body: JSON.stringify({ answers }) });
      setState("saved");
    } catch {
      setError("Nie udało się zapisać medalu. Spróbuj ponownie.");
      setState("ready");
    }
  }
  if (state === "saved") return <div className="edu-tens-ones-feedback success" role="status"><strong>Minigra ukończona! ★</strong><p>{user ? "Ukończenie zapisane w Twojej kolekcji medali." : "Zaloguj się i zagraj ponownie, aby zapisać medal."}</p><button onClick={onAgain}>Zagraj ponownie</button> <Link href="/medale">Medale →</Link></div>;
  return <div className="edu-game-completion"><p>Wszystkie etapy ukończone.</p><button className="edu-button edu-button-primary" disabled={state === "saving"} onClick={save}>{state === "saving" ? "Zapisuję…" : user ? "Zapisz ukończenie i sprawdź medal ★" : "Zakończ grę"}</button>{error && <p role="alert">{error}</p>}</div>;
}

function QuizGame({ game, rounds, onAgain, initialAnswers = [] }: { game: Game; rounds: Round[]; onAgain: () => void; initialAnswers?: string[] }) {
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
    {round && game.id === "ROMAN_CIPHER" && seconds === 0 ? <div role="status"><h3>Czas minął</h3><p>Spróbuj ponownie i odczytaj wszystkie szyfry w 90 sekund.</p><button onClick={onAgain}>Zagraj ponownie</button></div> : round ? <>
      <p className="edu-game-progress">{escape ? "Drzwi" : "Runda"} {index + 1}/{rounds.length}</p>
      {game.id === "ROMAN_CIPHER" && <p className="edu-game-timer" aria-label={"Pozostały czas: " + seconds + " sekund"}>⏱ {seconds} s</p>}
      <h3>{round.question}</h3>
      {round.visual && (!escape || showHint) && <div className="edu-game-visual">{round.visual}</div>}
      {escape && !showHint && <button className="edu-game-hint" onClick={() => setShowHint(true)}>Pokaż podpowiedź</button>}
      <div className="edu-game-options" role="group" aria-label="Odpowiedzi">
        {round.options.map(option => <button key={option} className={wrong === option ? "incorrect" : ""} onClick={() => {
          if (option === round.answer) { setAnswers([...answers, option.replace("Krok ", "")]); setIndex(index + 1); setWrong(""); setShowHint(false); }
          else setWrong(option);
        }}>{option}</button>)}
      </div>
      {wrong && <p className="edu-game-error" role="status">To nie ten wynik. Spróbuj jeszcze raz.</p>}
      {index > 0 && <p className="edu-game-explanation">Poprzedni etap: {rounds[index - 1].explanation}</p>}
    </> : <MinigameCompletion id={game.id} answers={answers} onAgain={onAgain} />}
  </Stage>;
}

function Shop({ game, onAgain }: { game: Game; onAgain: () => void }) {
  const [index, setIndex] = useState(0);
  const [money, setMoney] = useState<number[]>([]);
  const [answers, setAnswers] = useState<string[]>([]);
  const [feedback, setFeedback] = useState("");
  const targets = [27, 16];
  const denominations = [1, 2, 5, 10, 20, 50];
  const total = money.reduce((sum, value) => sum + value, 0);
  const target = targets[index];
  function check() {
    if (total !== target) { setFeedback(total > target ? "Za dużo. Kliknij dodany nominał, aby go odjąć." : "Brakuje jeszcze " + (target - total) + " zł."); return; }
    setAnswers([...answers, String(total)]);
    setIndex(index + 1);
    setMoney([]);
    setFeedback("Dobrze! " + (index === 0 ? "Teraz oblicz resztę." : "Wszystkie zakupy gotowe."));
  }
  return <Stage title={game.title} intro="Dodawaj nominały, a kliknięciem usuwaj je z portfela. Monety: 1, 2 i 5 zł; banknoty: 10, 20 i 50 zł.">
    {index < targets.length ? <>
      <p className="edu-game-progress">Zakup {index + 1}/2</p>
      <h3>{index === 0 ? "Sok kosztuje 27 zł. Ułóż dokładną kwotę." : "Płacisz 50 zł za zakupy warte 34 zł. Ułóż należną resztę."}</h3>
      <div className="edu-builder-result"><strong>{total} zł</strong><p>Cel: {target} zł</p></div>
      <div className="edu-game-options" role="group" aria-label="Nominały do dodania">{denominations.map(value => <button key={value} onClick={() => { setMoney([...money, value]); setFeedback(""); }}>+ {value} zł</button>)}</div>
      <div className="edu-game-wallet" aria-label="Dodane nominały">{money.map((value, position) => <button key={position} aria-label={"Usuń " + value + " zł"} onClick={() => { setMoney(money.filter((_, i) => i !== position)); setFeedback(""); }}>{value} zł ×</button>)}</div>
      <button className="edu-button edu-button-primary" onClick={check}>Sprawdź kwotę</button>
      {feedback && <p role="status">{feedback}</p>}
    </> : <MinigameCompletion id={game.id} answers={answers} onAgain={onAgain} />}
  </Stage>;
}

function Runner({ game, onAgain }: { game: Game; onAgain: () => void }) {
  const rounds: Round[] = [
    { question: "12 + 8 = ?", options: ["18", "20", "22"], answer: "20", explanation: "12 + 8 = 20." },
    { question: "35 − 9 = ?", options: ["24", "26", "28"], answer: "26", explanation: "35 − 9 = 26." },
    { question: "7 · 6 = ?", options: ["40", "42", "44"], answer: "42", explanation: "7 · 6 = 42." },
    { question: "48 : 6 = ?", options: ["6", "8", "10"], answer: "8", explanation: "48 : 6 = 8." },
  ];
  const [index, setIndex] = useState(0);
  const [answers, setAnswers] = useState<string[]>([]);
  const [wrong, setWrong] = useState("");
  const round = rounds[index];
  return <Stage title={game.title} intro="Każda dobra odpowiedź przesuwa biegacza o jeden etap.">
    <div className="edu-game-track" aria-label={"Postęp: " + index + " z 4 etapów"}><i style={{ left: (4 + index * 22) + "%" }}>🏃</i><span>START</span><span>META</span></div>
    {round && <div className="edu-number-axis" aria-label="Oś liczbowa z możliwymi wynikami">{round.options.map(value => <span key={value}>{value}</span>)}</div>}
    {round ? <><p className="edu-game-progress">Etap {index + 1}/4</p><h3>{round.question}</h3><div className="edu-game-options" role="group" aria-label="Wyniki">{round.options.map(option => <button key={option} className={wrong === option ? "incorrect" : ""} onClick={() => {
      if (option === round.answer) { setAnswers([...answers, option]); setIndex(index + 1); setWrong(""); }
      else setWrong(option);
    }}>{option}</button>)}</div>{wrong && <p role="status">Zły wynik — biegacz czeka. Spróbuj ponownie.</p>}</> : <MinigameCompletion id={game.id} answers={answers} onAgain={onAgain} />}
  </Stage>;
}

function Fraction({ game, onAgain }: { game: Game; onAgain: () => void }) {
  const [index, setIndex] = useState(0);
  const [selected, setSelected] = useState<number[]>([]);
  const [answers, setAnswers] = useState<string[]>([]);
  const [feedback, setFeedback] = useState("");
  const denominator = index === 0 ? 4 : 3;
  const target = index === 0 ? 3 : 2;
  function check() {
    if (selected.length !== target) { setFeedback("Sprawdź liczbę zamalowanych części."); return; }
    setAnswers([...answers, target + "/" + denominator]);
    setSelected([]);
    setIndex(index + 1);
    setFeedback("");
  }
  return <Stage title={game.title} intro="Dotykaj części, aby je zamalować lub odznaczyć.">
    {index < 2 ? <>
      <p className="edu-game-progress">Figura {index + 1}/3</p>
      <h3>Zamaluj {target}/{denominator} {index === 0 ? "pizzy" : "tabliczki czekolady"}.</h3>
      <div className="edu-fraction-pizza" role="group" aria-label="Części figury">{Array.from({ length: denominator }, (_, part) => <button key={part} className={selected.includes(part) ? "on" : ""} aria-pressed={selected.includes(part)} aria-label={"Część " + (part + 1)} onClick={() => { setSelected(selected.includes(part) ? selected.filter(v => v !== part) : [...selected, part]); setFeedback(""); }}>{selected.includes(part) ? "●" : "○"}</button>)}</div>
      <p>Zamalowano {selected.length} z {denominator} równych części.</p>
      <button className="edu-button edu-button-primary" onClick={check}>Sprawdź ułamek</button>
      {feedback && <p role="status">{feedback}</p>}
    </> : index === 2 ? <>
      <p className="edu-game-progress">Porównanie 3/3</p>
      <h3>Porównaj 1/2 i 2/4. Jaki znak wstawisz między nimi?</h3>
      <div className="edu-game-options" role="group" aria-label="Znaki porównania">{["<", "=", ">"].map(sign => <button key={sign} onClick={() => {
        if (sign === "=") { setAnswers([...answers, sign]); setIndex(3); setFeedback(""); }
        else setFeedback("Pomyśl: dwie ćwiartki to ile połówek?");
      }}>{sign}</button>)}</div>
      {feedback && <p role="status">{feedback}</p>}
    </> : <MinigameCompletion id={game.id} answers={answers} onAgain={onAgain} />}
  </Stage>;
}

function Geometry({ game, onAgain }: { game: Game; onAgain: () => void }) {
  const [points, setPoints] = useState<string[]>([]);
  const [built, setBuilt] = useState(false);
  const [error, setError] = useState("");
  const corners = ["0,0", "3,0", "3,2", "0,2"];
  function check() {
    if (points.length === 4 && corners.every(point => points.includes(point))) { setBuilt(true); setError(""); }
    else setError("Zaznacz cztery narożniki prostokąta: szerokość 3 kratki, wysokość 2 kratki.");
  }
  if (built) return <QuizGame game={game} rounds={geometryRounds} initialAnswers={["0,0|3,0|3,2|0,2"]} onAgain={onAgain} />;
  return <Stage title={game.title} intro="Najpierw zbuduj prostokąt na siatce, później policz pole i obwód innych figur.">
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

function Probability({ game, onAgain }: { game: Game; onAgain: () => void }) {
  const [prediction, setPrediction] = useState("");
  const [rolls, setRolls] = useState<number[]>([]);
  const [guess, setGuess] = useState("");
  const even = rolls.filter(value => value % 2 === 0).length;
  const complete = guess === even + "/10";
  const options = [...new Set([Math.max(0, even - 1), even, Math.min(10, even + 1)])].map(value => value + "/10");
  function roll() {
    if (rolls.length >= 10) return;
    const random = new Uint32Array(1);
    crypto.getRandomValues(random);
    setRolls([...rolls, random[0] % 6 + 1]);
  }
  return <Stage title={game.title} intro="Sprawdź, czy przewidywana szansa zgadza się z krótką serią losowań.">
    {!prediction ? <><h3>Jakie jest prawdopodobieństwo wyrzucenia liczby parzystej na uczciwej kostce?</h3><div className="edu-game-options" role="group" aria-label="Przewidywana szansa">{["1/6", "1/2", "5/6"].map(value => <button key={value} onClick={() => { if (value === "1/2") { setPrediction(value); setGuess(""); } else setGuess("Zła prognoza. Kostka ma trzy parzyste ścianki z sześciu."); }}>{value}</button>)}</div>{guess && <p role="status">{guess}</p>}</> : <>
      <p>Szansa teoretyczna: 3/6 = 1/2. Wynik dziesięciu rzutów może być inny.</p>
      <div className="edu-builder-result"><strong>{rolls.at(-1) ?? "?"}</strong><p>Rzuty: {rolls.length}/10 · Parzyste: {even}</p></div>
      <div className="edu-game-dice" aria-label="Wyniki rzutów">{rolls.map((value, index) => <span key={index}>{value}</span>)}</div>
      {rolls.length < 10 ? <button className="edu-button edu-button-primary" onClick={roll}>Rzuć kostką</button> : !complete ? <>
        <h3>Jaka część dziesięciu wyników była parzysta?</h3>
        <div className="edu-game-options" role="group" aria-label="Częstość parzystych wyników">{options.map(value => <button key={value} onClick={() => setGuess(value)}>{value}</button>)}</div>
        {guess && <p role="status">{guess === even + "/10" ? "" : "Przelicz parzyste wyniki i spróbuj ponownie."}</p>}
      </> : <><p>Zaobserwowano {even}/10 wyników parzystych. Mała próba nie musi dać dokładnie 1/2.</p><MinigameCompletion id={game.id} answers={[prediction, ...rolls.map(String), guess]} onAgain={onAgain} /></>}
    </>}
  </Stage>;
}

export function MoreMinigames() {
  const [active, setActive] = useState<GameId | null>(null);
  const [run, setRun] = useState(0);
  const game = games.find(item => item.id === active);
  if (!game) return <section className="edu-minigame-grid" aria-label="Lista minigier">{games.map(item => <button key={item.id} onClick={() => setActive(item.id)}><span aria-hidden="true">{item.icon}</span><small>{item.grade}</small><strong>{item.title}</strong><p>{item.description}</p><b>Zagraj →</b></button>)}</section>;
  const again = () => setRun(value => value + 1);
  let stage: ReactNode;
  if (game.id === "MATH_SHOP") stage = <Shop key={run} game={game} onAgain={again} />;
  else if (game.id === "NUMBER_RUNNER") stage = <Runner key={run} game={game} onAgain={again} />;
  else if (game.id === "FRACTION_FACTORY") stage = <Fraction key={run} game={game} onAgain={again} />;
  else if (game.id === "GEOMETRY_MASTER") stage = <Geometry key={run} game={game} onAgain={again} />;
  else if (game.id === "PROBABILITY_LAB") stage = <Probability key={run} game={game} onAgain={again} />;
  else {
    const rounds = game.id === "ERROR_DETECTIVE" ? detectiveRounds : game.id === "PROPORTION_DUEL" ? proportionRounds : game.id === "ROMAN_CIPHER" ? romanRounds : escapeRounds;
    stage = <QuizGame key={run} game={game} rounds={rounds} onAgain={again} />;
  }
  return <><button className="edu-game-back" onClick={() => { setActive(null); setRun(0); }}>← Wszystkie minigry</button>{stage}</>;
}
