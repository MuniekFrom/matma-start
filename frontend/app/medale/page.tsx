"use client";

import Link from "next/link";
import { CSSProperties, useEffect, useMemo, useState } from "react";
import { useAuth } from "../../components/AuthContext";
import { LearningHeader } from "../../components/LearningHeader";
import { Achievement, AchievementCollection, api } from "../../lib/api";

type MedalFilter = "ALL" | "EARNED" | "LOCKED";

const TIER_LABELS = { BRONZE: "Brązowy", SILVER: "Srebrny", GOLD: "Złoty", DIAMOND: "Diamentowy" } as const;

export default function MedalsPage() {
  const { user, loading: authLoading } = useAuth();
  const [collection, setCollection] = useState<AchievementCollection | null>(null);
  const [filter, setFilter] = useState<MedalFilter>("ALL");
  const [savingId, setSavingId] = useState<string | null>(null);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    if (!user) return;
    api<AchievementCollection>("/api/achievements")
      .then(setCollection)
      .catch((reason) => setError(reason instanceof Error ? reason.message : "Nie udało się pobrać medali."));
  }, [user]);

  const series = useMemo(() => {
    const visible = collection?.achievements.filter((medal) => filter === "ALL" || (filter === "EARNED" ? medal.earned : !medal.earned)) ?? [];
    return Array.from(new Set(visible.map((medal) => medal.series))).map((seriesId) => ({
      id: seriesId,
      title: visible.find((medal) => medal.series === seriesId)?.seriesTitle ?? seriesId,
      medals: visible.filter((medal) => medal.series === seriesId),
    }));
  }, [collection, filter]);

  const selectedMedals = collection?.achievements.filter((medal) => medal.selected) ?? [];

  const toggleShowcase = async (medal: Achievement) => {
    if (!collection || !medal.earned) return;
    const selectedIds = selectedMedals.map((item) => item.id);
    const nextIds = medal.selected
      ? selectedIds.filter((id) => id !== medal.id)
      : [...selectedIds, medal.id];
    if (nextIds.length > collection.selectionLimit) {
      setError(`Na profilu możesz wyróżnić maksymalnie ${collection.selectionLimit} medale.`);
      return;
    }
    setSavingId(medal.id);
    setError(null);
    try {
      const updated = await api<AchievementCollection>("/api/achievements/showcase", {
        method: "PUT",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({ achievementIds: nextIds }),
      });
      setCollection(updated);
    } catch (reason) {
      setError(reason instanceof Error ? reason.message : "Nie udało się zapisać wybranych medali.");
    } finally {
      setSavingId(null);
    }
  };

  if (authLoading) return <main className="edu-app edu-achievements-page"><LearningHeader /><div className="edu-state">Otwieram gablotę medali…</div></main>;
  if (!user) return <main className="edu-app edu-achievements-page"><LearningHeader /><section className="edu-login-required"><span>★</span><h1>Zaloguj się, aby zbierać medale</h1><p>Każdy medal wynika z Twoich rzeczywistych wyników i regularnej nauki.</p><Link href="/logowanie">Przejdź do logowania →</Link></section></main>;

  const ringStyle = { "--achievement-progress": `${collection?.collectionProgressPercent ?? 0}%` } as CSSProperties;

  return (
    <main className="edu-app edu-achievements-page">
      <LearningHeader />
      <section className="edu-achievement-hero">
        <div className="edu-container edu-achievement-hero-inner">
          <div><span>Twoja kolekcja osiągnięć</span><h1>Medale, które pokazują <em>prawdziwy postęp.</em></h1><p>Zdobywaj kolejne poziomy za lekcje, odpowiedzi, testy, systematyczność i poprawianie błędów.</p></div>
          <aside>
            <div className="edu-achievement-ring" style={ringStyle}><strong>{collection?.earnedCount ?? 0}</strong><span>z {collection?.totalCount ?? 28}</span></div>
            <div><small>Ukończenie kolekcji</small><strong>{collection?.collectionProgressPercent ?? 0}%</strong><p>Każdy poziom jest osobnym medalem.</p></div>
          </aside>
        </div>
      </section>

      <div className="edu-container edu-achievement-content">
        {error && <div className="edu-form-error"><span>!</span><p>{error}</p></div>}

        <section className="edu-showcase-editor">
          <div><small>Medale na Twoim profilu</small><h2>Wyróżniona trójka</h2><p>Kliknij zdobyty medal w kolekcji, aby dodać go tutaj. Możesz wybrać maksymalnie trzy.</p></div>
          <div className="edu-showcase-slots">
            {Array.from({ length: collection?.selectionLimit ?? 3 }, (_, index) => {
              const medal = selectedMedals[index];
              return medal ? <button type="button" className={`tier-${medal.tier.toLowerCase()}`} onClick={() => toggleShowcase(medal)} key={medal.id}><i>{medal.icon}</i><span><strong>{medal.title}</strong><small>Usuń z profilu</small></span></button> : <div className="empty" key={index}><i>+</i><span>Wolne miejsce</span></div>;
            })}
          </div>
        </section>

        <div className="edu-achievement-toolbar">
          <div><small>Gablotka ucznia</small><h2>Wszystkie medale</h2></div>
          <nav aria-label="Filtr kolekcji">
            <button type="button" className={filter === "ALL" ? "active" : ""} onClick={() => setFilter("ALL")}>Wszystkie <span>{collection?.totalCount ?? 0}</span></button>
            <button type="button" className={filter === "EARNED" ? "active" : ""} onClick={() => setFilter("EARNED")}>Zdobyte <span>{collection?.earnedCount ?? 0}</span></button>
            <button type="button" className={filter === "LOCKED" ? "active" : ""} onClick={() => setFilter("LOCKED")}>Do zdobycia <span>{(collection?.totalCount ?? 0) - (collection?.earnedCount ?? 0)}</span></button>
          </nav>
        </div>

        {!collection && !error && <div className="edu-state">Sprawdzam Twoje osiągnięcia…</div>}
        <div className="edu-achievement-series-list">
          {series.map((group) => (
            <section className="edu-achievement-series" key={group.id}>
              <header><div><span>{group.medals[0]?.icon}</span><div><small>Seria medali</small><h3>{group.title}</h3></div></div><b>{collection?.achievements.filter((medal) => medal.series === group.id && medal.earned).length ?? 0}/4</b></header>
              <div className="edu-achievement-grid">
                {group.medals.map((medal) => (
                  <article className={`edu-achievement-card tier-${medal.tier.toLowerCase()} ${medal.earned ? "is-earned" : "is-locked"} ${medal.selected ? "is-selected" : ""}`} key={medal.id}>
                    <span className="edu-achievement-state">{medal.earned ? "Zdobyty" : "Do zdobycia"}</span>
                    <div className="edu-medal-emblem"><span>{medal.icon}</span><i>{medal.level}</i></div>
                    <div className="edu-achievement-copy"><small>Poziom {medal.level} · {TIER_LABELS[medal.tier]}</small><h4>{medal.title}</h4><p>{medal.description}</p></div>
                    <div className="edu-achievement-progress"><div><span>{medal.earned ? "Zdobyty" : `${medal.currentValue} z ${medal.requirement}`}</span><b>{medal.progressPercent}%</b></div><div><span style={{ width: `${medal.progressPercent}%` }} /></div></div>
                    <button type="button" disabled={!medal.earned || savingId === medal.id} onClick={() => toggleShowcase(medal)}>{savingId === medal.id ? "Zapisuję…" : medal.selected ? "✓ Na profilu" : medal.earned ? "Wyróżnij na profilu" : "Jeszcze zablokowany"}</button>
                  </article>
                ))}
              </div>
            </section>
          ))}
        </div>
      </div>
    </main>
  );
}
