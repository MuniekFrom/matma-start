"use client";

import { useEffect, useState } from "react";
import { Stage } from "./MinigameUI";
import { useMinigameRounds } from "./useMinigameRounds";

type GameId = "MATH_SHOP" | "NUMBER_RUNNER" | "FRACTION_FACTORY" | "ERROR_DETECTIVE" | "GEOMETRY_MASTER" | "PROPORTION_DUEL" | "ROMAN_CIPHER" | "PROBABILITY_LAB" | "ESCAPE_ROOM";
export type Game = { id: GameId; title: string; grade: string; icon: string; description: string };

const games: Game[] = [
  { id: "MATH_SHOP", title: "Sklep matematyczny", grade: "Klasy 1–4", icon: "🛒", description: "Płać, wydawaj resztę i poprawiaj kwoty." },
  { id: "NUMBER_RUNNER", title: "Wyścig po osi liczbowej", grade: "Klasy 2–6", icon: "🏃", description: "Przesuwaj pionek po dobrym obliczeniu." },
  { id: "FRACTION_FACTORY", title: "Fabryka ułamków", grade: "Klasy 4–6", icon: "🍕", description: "Zamaluj części i porównaj ułamki." },
  { id: "ERROR_DETECTIVE", title: "Detektyw błędów", grade: "Klasy 4–8", icon: "🔎", description: "Wskaż pierwszy błędny krok rozwiązania." },
  { id: "GEOMETRY_MASTER", title: "Mistrz geometrii", grade: "Klasy 4–8", icon: "📐", description: "Zbuduj figurę, potem licz pole i obwód." },
  { id: "PROPORTION_DUEL", title: "Pojedynek proporcji", grade: "Klasy 6–8", icon: "⚖️", description: "Rozwiąż problemy z przepisów, map i cen." },
  { id: "ROMAN_CIPHER", title: "Szyfr rzymski", grade: "Klasy 3–8", icon: "Ⅹ", description: "Odczytuj i zapisuj liczby rzymskie." },
  { id: "PROBABILITY_LAB", title: "Laboratorium prawdopodobieństwa", grade: "Klasy 7–8", icon: "🎲", description: "Przewiduj, losuj i porównaj wyniki." },
  { id: "ESCAPE_ROOM", title: "Matematyczny escape room", grade: "Klasy 4–8", icon: "🔐", description: "Otwórz trzy drzwi zmiennymi zagadkami." },
];

function GameSession({ game, onAgain }: { game: Game; onAgain: () => void }) {
  // Start loading the activities and their questions in parallel on selection.
  const { rounds, error } = useMinigameRounds(game.id);
  const [activities, setActivities] = useState<typeof import("./MinigameActivities") | null>(null);
  const [loadError, setLoadError] = useState(false);

  useEffect(() => {
    let active = true;
    import("./MinigameActivities")
      .then(module => { if (active) setActivities(module); })
      .catch(() => { if (active) setLoadError(true); });
    return () => { active = false; };
  }, []);

  if (loadError || error) return <Stage title={game.title} intro="Nie udało się wczytać gry."><button onClick={onAgain}>Spróbuj ponownie</button></Stage>;
  if (!rounds || !activities) return <Stage title={game.title} intro={game.description}><p role="status">Przygotowuję rundy…</p></Stage>;
  return <activities.GameView game={game} rounds={rounds} onAgain={onAgain} />;
}

export function MoreMinigames() {
  const [active, setActive] = useState<GameId | null>(null);
  const [run, setRun] = useState(0);
  const game = games.find(item => item.id === active);
  if (!game) return <section className="edu-minigame-grid" aria-label="Lista minigier">{games.map(item => <button key={item.id} onClick={() => setActive(item.id)}><span aria-hidden="true">{item.icon}</span><small>{item.grade}</small><strong>{item.title}</strong><p>{item.description}</p><b>Zagraj →</b></button>)}</section>;
  return <><button className="edu-game-back" onClick={() => { setActive(null); setRun(0); }}>← Wszystkie minigry</button><GameSession key={active + "-" + run} game={game} onAgain={() => setRun(value => value + 1)} /></>;
}
