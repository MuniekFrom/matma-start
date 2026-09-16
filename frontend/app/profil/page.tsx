"use client";

import Link from "next/link";
import { FormEvent, useEffect, useMemo, useState } from "react";
import { useAuth } from "../../components/AuthContext";
import { LearningHeader } from "../../components/LearningHeader";
import { AchievementCollection, api, PointSummary, ProfileProgress } from "../../lib/api";
import { MAX_PASSWORD_LENGTH, MIN_PASSWORD_LENGTH, PASSWORD_HINT } from "../../lib/password-policy";

const MODE_LABELS: Record<string, string> = { ADAPTIVE: "Pełna ścieżka", EASY: "Łatwe", MEDIUM: "Średnie", HARD: "Trudne", LIFE: "Zadania z życia", ERROR: "Wykryj błąd" };
const MEDAL_LABELS: Record<string, string> = { GOLD: "Złoty", SILVER: "Srebrny", BRONZE: "Brązowy", NONE: "Bez medalu" };
const MASTERY_SECTIONS = [
  { status: "MASTERED", label: "Umiem", description: "Tematy dobrze opanowane", symbol: "✓" },
  { status: "PRACTICING", label: "Ćwiczę", description: "Jesteś na dobrej drodze", symbol: "→" },
  { status: "REVIEW", label: "Muszę powtórzyć", description: "Warto wrócić do podstaw", symbol: "↻" },
] as const;

export default function ProfilePage() {
  const { user, loading, updateProfile, changePassword } = useAuth();
  const [progress, setProgress] = useState<ProfileProgress | null>(null);
  const [achievements, setAchievements] = useState<AchievementCollection | null>(null);
  const [points, setPoints] = useState<PointSummary | null>(null);
  const [nickname, setNickname] = useState("");
  const [gradeNumber, setGradeNumber] = useState<number | null>(null);
  const [editing, setEditing] = useState(false);
  const [saving, setSaving] = useState(false);
  const [message, setMessage] = useState<string | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [currentPassword, setCurrentPassword] = useState("");
  const [newPassword, setNewPassword] = useState("");
  const [confirmPassword, setConfirmPassword] = useState("");
  const [passwordSaving, setPasswordSaving] = useState(false);
  const [passwordMessage, setPasswordMessage] = useState<string | null>(null);
  const [passwordError, setPasswordError] = useState<string | null>(null);

  useEffect(() => {
    if (user) {
      api<ProfileProgress>("/api/progress/dashboard").then(setProgress).catch((reason) => setError(reason instanceof Error ? reason.message : "Nie udało się pobrać postępów."));
      api<AchievementCollection>("/api/achievements").then(setAchievements).catch((reason) => setError(reason instanceof Error ? reason.message : "Nie udało się pobrać medali."));
      api<PointSummary>("/api/points").then(setPoints).catch((reason) => setError(reason instanceof Error ? reason.message : "Nie udało się pobrać punktów."));
    }
  }, [user]);

  const beginEditing = () => {
    if (!user) return;
    setNickname(user.nickname);
    setGradeNumber(user.gradeNumber);
    setEditing(true);
  };

  const accuracy = useMemo(() => progress?.exerciseAttempts ? Math.round(progress.correctAttempts * 100 / progress.exerciseAttempts) : 0, [progress]);
  const resumeHref = progress?.resume
    ? `/cwiczenia/${progress.resume.lessonId}?poziom=${progress.resume.difficultyMode.toLowerCase()}&nr=${progress.resume.exerciseNumber}`
    : user?.gradeNumber ? `/klasa/${user.gradeNumber}` : "/#klasy";
  const notStartedTopics = useMemo(
    () => progress?.topicMastery.filter((topic) => topic.status === "NOT_STARTED").length ?? 0,
    [progress],
  );

  const saveProfile = async (event: FormEvent) => {
    event.preventDefault();
    setSaving(true);
    setError(null);
    try {
      await updateProfile(nickname, gradeNumber);
      setEditing(false);
      setMessage("Profil został zapisany.");
      setTimeout(() => setMessage(null), 3000);
    } catch (reason) {
      setError(reason instanceof Error ? reason.message : "Nie udało się zapisać profilu.");
    } finally {
      setSaving(false);
    }
  };

  const savePassword = async (event: FormEvent) => {
    event.preventDefault();
    setPasswordError(null);
    setPasswordMessage(null);
    if (newPassword !== confirmPassword) {
      setPasswordError("Nowe hasła nie są takie same.");
      return;
    }
    setPasswordSaving(true);
    try {
      await changePassword(currentPassword, newPassword);
      setCurrentPassword("");
      setNewPassword("");
      setConfirmPassword("");
      setPasswordMessage("Hasło zostało bezpiecznie zmienione.");
      setTimeout(() => setPasswordMessage(null), 3000);
    } catch (reason) {
      setPasswordError(reason instanceof Error ? reason.message : "Nie udało się zmienić hasła.");
    } finally {
      setPasswordSaving(false);
    }
  };

  if (loading) return <main className="edu-app"><LearningHeader /><div className="edu-state">Otwieram Twój profil…</div></main>;

  if (!user) {
    return <main className="edu-app edu-profile-page"><LearningHeader /><section className="edu-login-required"><span>◎</span><h1>Zaloguj się, aby zobaczyć postępy</h1><p>Twoje wyniki, ukończone lekcje i medale będą zapisywane na koncie.</p><Link href="/logowanie">Przejdź do logowania →</Link></section></main>;
  }

  return (
    <main className="edu-app edu-profile-page">
      <LearningHeader />
      <section className="edu-profile-hero">
        <div className="edu-container edu-profile-hero-inner">
          <div className="edu-profile-avatar">{user.nickname.slice(0, 1).toUpperCase()}</div>
          <div><span>{user.role === "ADMIN" ? "Profil administratora" : `Profil ucznia · klasa ${user.gradeNumber}`}</span><h1>Cześć, {user.nickname}!</h1><p>Tu zobaczysz swoją pracę, najlepsze wyniki i tematy, do których warto wrócić.</p></div>
          <Link href={user.role === "ADMIN" ? "/admin" : resumeHref}>{user.role === "ADMIN" ? "Otwórz administrację" : progress?.resume ? "Wróć do ćwiczeń" : "Kontynuuj naukę"} <span>→</span></Link>
        </div>
      </section>

      <div className="edu-container edu-profile-layout">
        <section className="edu-profile-main">
          {message && <div className="edu-profile-message">✓ {message}</div>}
          {error && <div className="edu-form-error"><span>!</span><p>{error}</p></div>}

          <div className="edu-learning-overview">
            {user.role !== "ADMIN" && (
              <Link className="edu-profile-today-card" href="/dzisiaj">
                <span>Dziś</span>
                <div>
                  <small>Codzienna nauka</small>
                  <strong>Otwórz plan na dziś</strong>
                  <p>Krótki zestaw z Twoich błędów, diagnozy, bieżącego materiału i powtórek.</p>
                </div>
                <b>Rozpocznij →</b>
              </Link>
            )}
            <section className={`edu-resume-card ${progress?.resume ? "has-progress" : "empty"}`}>
              <div className="edu-resume-copy">
                <small>{progress?.resume ? "Ostatnio przerwana sesja" : "Następny krok"}</small>
                <h2>{progress?.resume?.lessonTitle ?? "Wybierz lekcję na dziś"}</h2>
                <p>{progress?.resume
                  ? `${MODE_LABELS[progress.resume.difficultyMode]} · zadanie ${progress.resume.exerciseNumber} z ${progress.resume.totalExercises}`
                  : "Rozpocznij krótką sesję, a zapamiętamy dokładne miejsce, w którym skończysz."}</p>
              </div>
              {progress?.resume && <div className="edu-resume-progress" aria-label={`Zadanie ${progress.resume.exerciseNumber} z ${progress.resume.totalExercises}`}><span style={{ width: `${Math.round(progress.resume.exerciseNumber * 100 / progress.resume.totalExercises)}%` }} /></div>}
              <Link href={resumeHref}>{progress?.resume ? "Kontynuuj od tego miejsca" : "Przejdź do swojej klasy"}<span>→</span></Link>
            </section>

            <section className="edu-streak-card">
              <div className="edu-streak-heading">
                <div className={`edu-streak-flame ${progress?.streak.activeToday ? "active" : ""}`}>◆</div>
                <div><small>Seria nauki</small><strong>{progress?.streak.currentStreak ?? 0} <span>{progress?.streak.currentStreak === 1 ? "dzień" : "dni"}</span></strong></div>
                <p>Rekord <b>{progress?.streak.longestStreak ?? 0}</b></p>
              </div>
              <div className="edu-streak-days" aria-label="Aktywność z ostatnich 14 dni">
                {progress?.streak.recentDays.map((day) => {
                  const date = new Date(`${day.date}T12:00:00`);
                  const label = date.toLocaleDateString("pl-PL", { weekday: "short" }).replace(".", "").slice(0, 2);
                  return <div key={day.date} title={`${day.date}: ${day.exerciseAttempts} odpowiedzi`}><span className={day.active ? "active" : ""}>{day.active ? "✓" : ""}</span><small>{label}</small></div>;
                })}
              </div>
              <p className="edu-streak-note">{progress?.streak.activeToday
                ? `Dzisiejszy cel rozpoczęty · ${progress.streak.todayExerciseAttempts} odpowiedzi`
                : "Rozwiąż dziś choć jedno zadanie, aby rozpocząć lub podtrzymać serię."}</p>
            </section>
          </div>

          <Link className="edu-profile-points-card" href="/punkty">
            <div className="edu-profile-level"><small>Poziom</small><strong>{points?.level ?? 1}</strong></div>
            <div><small>{points?.levelTitle ?? "Odkrywca liczb"}</small><strong>{points?.totalPoints ?? 0} punktów</strong><div><span style={{ width: `${points?.levelProgressPercent ?? 0}%` }} /></div><p>{points?.pointsToNextLevel ?? 0} pkt do następnego poziomu</p></div>
            <b>Historia punktów →</b>
          </Link>

          <Link className="edu-profile-mistake-link" href="/zeszyt-bledow">
            <span>↺</span>
            <div><small>Nauka na własnych pomyłkach</small><strong>Otwórz Zeszyt błędów</strong><p>Porównaj odpowiedzi, prześledź rozwiązania i wykonaj dobrane zadania powtórkowe.</p></div>
            <b>Przejdź do powtórki →</b>
          </Link>

          <div className="edu-profile-section-heading"><div><small>Podsumowanie</small><h2>Twoje postępy</h2></div><span>Dane aktualizują się po zakończeniu sesji</span></div>
          <div className="edu-profile-stats">
            <article><span className="lessons">01</span><small>Ukończone lekcje</small><strong>{progress?.completedLessons ?? 0}<i>/{progress?.totalLessons ?? 294}</i></strong></article>
            <article><span className="accuracy">02</span><small>Poprawne odpowiedzi</small><strong>{accuracy}<i>%</i></strong></article>
            <article><span className="tests">03</span><small>Ukończone testy</small><strong>{progress?.completedTests ?? 0}</strong></article>
            <article><span className="medals">★</span><small>Zdobyte medale</small><strong>{achievements?.earnedCount ?? 0}<i>/{achievements?.totalCount ?? 24}</i></strong></article>
          </div>

          <div className="edu-profile-columns">
            <section className="edu-progress-card">
              <div className="edu-card-heading"><div><small>Ostatnia aktywność</small><h3>Ćwiczone lekcje</h3></div><span>{progress?.recentLessons.length ?? 0}</span></div>
              {progress?.recentLessons.length ? <div className="edu-progress-rows">{progress.recentLessons.map((item) => <Link href={`/lekcja/${item.lessonId}`} key={item.lessonId}><div className="edu-progress-ring" style={{ "--score": `${item.bestScorePercent * 3.6}deg` } as React.CSSProperties}><span>{item.bestScorePercent}%</span></div><div><strong>{item.lessonTitle}</strong><small>{MODE_LABELS[item.latestDifficultyMode]} · {item.sessionsCompleted} {item.sessionsCompleted === 1 ? "sesja" : "sesje"}</small></div><b>→</b></Link>)}</div> : <div className="edu-empty-progress"><span>○</span><p>Ukończ pierwszą sesję ćwiczeń, a pojawi się tutaj.</p><Link href={user.gradeNumber ? `/klasa/${user.gradeNumber}` : "/#klasy"}>Wybierz lekcję</Link></div>}
            </section>

            <section className="edu-progress-card medals-card">
              <div className="edu-card-heading"><div><small>Sprawdziany</small><h3>Ostatnie wyniki</h3></div><span>{progress?.completedTests ?? 0}</span></div>
              {progress?.recentTests.length ? <div className="edu-test-result-rows">{progress.recentTests.map((item) => <Link href={`/dzial/${item.topicId}`} key={item.topicId}><span className={`medal-${item.medal.toLowerCase()}`}>★</span><div><strong>{item.topicTitle}</strong><small>Klasa {item.gradeNumber} · {MEDAL_LABELS[item.medal]} medal</small></div><b>{item.bestScorePercent}%</b></Link>)}</div> : <div className="edu-empty-progress"><span>☆</span><p>Medale pojawią się po ukończeniu testów działowych.</p></div>}
            </section>
          </div>

          <section className="edu-mastery-section">
            <div className="edu-profile-section-heading">
              <div><small>Plan powtórek</small><h2>Mapa opanowania materiału</h2></div>
              <span>Wyliczana z lekcji i testów końcowych</span>
            </div>
            <div className="edu-mastery-grid">
              {MASTERY_SECTIONS.map((section) => {
                const topics = progress?.topicMastery.filter((topic) => topic.status === section.status) ?? [];
                return (
                  <article className={`edu-mastery-column status-${section.status.toLowerCase()}`} key={section.status}>
                    <header><span>{section.symbol}</span><div><h3>{section.label}</h3><p>{section.description}</p></div><b>{topics.length}</b></header>
                    <div className="edu-mastery-list">
                      {topics.length ? topics.map((topic) => (
                        <Link href={`/dzial/${topic.topicId}`} key={topic.topicId}>
                          <div><strong>{topic.topicTitle}</strong><small>{topic.completedLessons}/{topic.totalLessons} lekcji ukończonych</small></div>
                          <span>{topic.masteryScore}%</span>
                        </Link>
                      )) : <p className="edu-mastery-empty">Tu pojawią się tematy po zapisaniu pierwszych wyników.</p>}
                    </div>
                  </article>
                );
              })}
            </div>
            {notStartedTopics > 0 && <p className="edu-not-started-topics"><span>{notStartedTopics}</span> {notStartedTopics === 1 ? "temat czeka" : "tematów czeka"} jeszcze na rozpoczęcie w Twojej klasie.</p>}
            <Link className="edu-open-progress-map" href="/mapa-postepu"><span>Otwórz pełną mapę klas 1–8</span><b>Zobacz wszystkie lekcje →</b></Link>
          </section>
        </section>

        <aside className="edu-profile-sidebar">
          <section className="edu-settings-card">
            <div className="edu-card-heading"><div><small>Ustawienia</small><h3>Twój profil</h3></div><button type="button" onClick={() => editing ? setEditing(false) : beginEditing()}>{editing ? "Anuluj" : "Edytuj"}</button></div>
            {!editing ? <dl><div><dt>Nick</dt><dd>{user.nickname}</dd></div><div><dt>{user.guardianManaged ? "E-mail opiekuna" : "E-mail"}</dt><dd>{user.email}</dd></div><div><dt>Weryfikacja</dt><dd>{user.guardianManaged ? "✓ Konto zatwierdzone przez opiekuna" : user.emailVerified ? "✓ Adres potwierdzony" : "Adres niepotwierdzony"}</dd></div>{user.role === "ADMIN" && <div><dt>Ochrona administratora</dt><dd>✓ Kod e-mail obowiązkowy</dd></div>}<div><dt>Obecna klasa</dt><dd>{user.gradeNumber ? `Klasa ${user.gradeNumber}` : "Brak przypisanej klasy"}</dd></div></dl> : <form onSubmit={saveProfile} className="edu-profile-form"><label><span>Nick</span><input value={nickname} onChange={(event) => setNickname(event.target.value)} minLength={3} maxLength={32} required /></label><label><span>Klasa</span><select value={gradeNumber ?? ""} onChange={(event) => setGradeNumber(event.target.value ? Number(event.target.value) : null)}>{user.role === "ADMIN" && <option value="">Brak klasy</option>}{Array.from({ length: 8 }, (_, index) => index + 1).map((grade) => <option key={grade} value={grade}>Klasa {grade}</option>)}</select></label><small>Zmiana klasy nie usuwa wcześniejszych wyników.</small><button type="submit" disabled={saving}>{saving ? "Zapisuję…" : "Zapisz zmiany"}</button></form>}
          </section>
          <section className="edu-settings-card edu-password-card">
            <div className="edu-card-heading"><div><small>Bezpieczeństwo</small><h3>Zmień hasło</h3></div><span>•••</span></div>
            <form onSubmit={savePassword} className="edu-profile-form">
              {passwordMessage && <div className="edu-profile-message edu-password-message">✓ {passwordMessage}</div>}
              {passwordError && <div className="edu-form-error" role="alert"><span>!</span><p>{passwordError}</p></div>}
              <label><span>Obecne hasło</span><input type="password" value={currentPassword} onChange={(event) => setCurrentPassword(event.target.value)} autoComplete="current-password" required /></label>
              <label><span>Nowe hasło</span><input type="password" value={newPassword} onChange={(event) => setNewPassword(event.target.value)} autoComplete="new-password" minLength={MIN_PASSWORD_LENGTH} maxLength={MAX_PASSWORD_LENGTH} required /></label>
              <label><span>Powtórz nowe hasło</span><input type="password" value={confirmPassword} onChange={(event) => setConfirmPassword(event.target.value)} autoComplete="new-password" minLength={MIN_PASSWORD_LENGTH} maxLength={MAX_PASSWORD_LENGTH} required /></label>
              <small>{PASSWORD_HINT}</small>
              <button type="submit" disabled={passwordSaving}>{passwordSaving ? "Zmieniam…" : "Zmień hasło"}</button>
            </form>
          </section>
          <Link className="edu-privacy-profile-link" href="/prywatnosc"><span>⌾</span><div><strong>Prywatność i konto</strong><small>Pobierz dane, sprawdź zgody lub usuń konto</small></div><b>→</b></Link>
          <section className="edu-profile-achievement-showcase">
            <div><small>Wyróżnione medale</small><Link href="/medale">Edytuj</Link></div>
            <div>
              {achievements?.achievements.filter((medal) => medal.selected).map((medal) => <article className={`tier-${medal.tier.toLowerCase()}`} key={medal.id}><span>{medal.icon}</span><div><strong>{medal.title}</strong><small>Poziom {medal.level}</small></div></article>)}
              {!achievements?.selectedCount && <p>Wybierz zdobyte medale, które chcesz pokazać na profilu.</p>}
            </div>
            <Link href="/medale">Otwórz kolekcję {achievements?.earnedCount ?? 0}/{achievements?.totalCount ?? 24} →</Link>
          </section>
          {user.role === "ADMIN" && <Link className="edu-admin-profile-link" href="/admin"><span>Panel administratora</span><b>→</b></Link>}
        </aside>
      </div>
    </main>
  );
}
