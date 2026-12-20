"use client";

import { useEffect, useState } from "react";
import { api } from "../lib/api";

export type MinigameRound = {
  id: string;
  kind: string;
  question: string;
  options: string[];
  answer: string;
  explanation: string;
  steps: string[];
  hint: string;
  visual: string;
};

export function useMinigameRounds(gameId: string) {
  const [rounds, setRounds] = useState<MinigameRound[] | null>(null);
  const [error, setError] = useState(false);

  useEffect(() => {
    const controller = new AbortController();
    const { signal } = controller;
    const key = "minigame-recent-" + gameId;
    let previous: string[] = [];
    try {
      previous = JSON.parse(sessionStorage.getItem(key) ?? "[]");
      if (!Array.isArray(previous)) previous = [];
    } catch {
      previous = [];
    }
    const exclude = previous.filter(value => typeof value === "string").slice(0, 40).join(",");
    api<MinigameRound[]>("/api/minigames/" + gameId + "/rounds?exclude=" + encodeURIComponent(exclude), { signal })
      .then(result => {
        if (signal.aborted) return;
        if (!result.length) {
          setError(true);
          return;
        }
        setRounds(result);
        try { sessionStorage.setItem(key, JSON.stringify(result.map(round => round.id))); } catch { /* Pamięć przeglądarki może być wyłączona. */ }
      })
      .catch(() => { if (!signal.aborted) setError(true); });
    return () => controller.abort();
  }, [gameId]);

  return { rounds, error };
}

export function roundProof(round: MinigameRound, answer: string) {
  return round.id + "|" + answer;
}
