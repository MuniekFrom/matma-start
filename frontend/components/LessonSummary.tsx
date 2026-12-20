import Link from "next/link";
import { Exercise, LearningReward, Lesson } from "../lib/api";
import { MathText } from "./MathText";

type LessonSummaryProps = {
  lesson: Lesson;
  exercises: Exercise[];
  firstTryCount: number;
  learnedWithHelpCount: number;
  reviewCount: number;
  results: Record<string, boolean>;
  hintUsed: Record<string, boolean>;
  revealedSolutions: Record<string, boolean>;
  progressSaved: boolean;
  signedIn: boolean;
  fromDailyPlan: boolean;
  nextLesson: Lesson | null | undefined;
  topicId: string;
  reward: LearningReward | null;
  onRepeat: () => void;
};

type SessionReward = {
  name: string;
  message: string;
  tone: "gold" | "silver" | "bronze" | "effort";
  icon: string;
};

function sessionReward(firstTryCount: number, learnedWithHelpCount: number, reviewCount: number): SessionReward {
  const total = firstTryCount + learnedWithHelpCount + reviewCount;
  const quality = total === 0 ? 0 : Math.round(((firstTryCount + learnedWithHelpCount * 0.7 + reviewCount * 0.35) / total) * 100);

  if (quality >= 90) return { name: "Złoty medal samodzielności", message: "Rozwiązujesz pewnie i prawie bez pomocy.", tone: "gold", icon: "★" };
  if (quality >= 70) return { name: "Srebrny medal postępu", message: "Dobrze stosujesz metodę, a wskazówki szybko prowadzą Cię do wyniku.", tone: "silver", icon: "◆" };
  if (quality >= 50) return { name: "Brązowy medal wytrwałości", message: "Temat nabiera sensu. Jedna krótka powtórka utrwali metodę.", tone: "bronze", icon: "●" };
  return { name: "Medal dobrego początku", message: "Najważniejsze, że przeszedłeś przez rozwiązania i wiesz, od czego zacząć powtórkę.", tone: "effort", icon: "✦" };
}

export function LessonSummary({
  lesson,
  exercises,
  firstTryCount,
  learnedWithHelpCount,
  reviewCount,
  results,
  hintUsed,
  revealedSolutions,
  progressSaved,
  signedIn,
  fromDailyPlan,
  nextLesson,
  topicId,
  reward,
  onRepeat,
}: LessonSummaryProps) {
  const sessionMedal = sessionReward(firstTryCount, learnedWithHelpCount, reviewCount);
  const correctCount = exercises.filter((item) => results[item.id]).length;
  const difficultExercises = exercises.filter((item) => hintUsed[item.id] || revealedSolutions[item.id]);
  const continueHref = fromDailyPlan
    ? "/dzisiaj"
    : reviewCount > 0
      ? `/lekcja/${lesson.id}`
      : nextLesson
        ? `/lekcja/${nextLesson.id}`
        : nextLesson === null ? `/zadania/${topicId}?nr=1` : `/dzial/${topicId}`;
  const continueDescription = fromDailyPlan
    ? "Wróć do planu i wykonaj następny krok na dziś."
    : reviewCount > 0
      ? "Najpierw wróć do krótkiej teorii i przykładów z tej lekcji."
      : nextLesson
        ? `Następna lekcja: ${nextLesson.title}`
        : nextLesson === null
          ? "Masz za sobą ostatnią lekcję. Czas na test całego działu."
          : "Wróć do działu i wybierz kolejny temat.";

  return (
    <section className={`edu-lesson-summary reward-${sessionMedal.tone}`} aria-labelledby="lesson-summary-title">
      <header className="edu-lesson-summary-hero">
        <div className="edu-lesson-summary-copy">
          <span className="edu-eyebrow">Podsumowanie lekcji</span>
          <h1 id="lesson-summary-title">{reviewCount === 0 ? "Dobra robota — lekcja ukończona" : "Dobra praca — masz konkretny plan powtórki"}</h1>
          <p>Sprawdź, co już umiesz i na czym warto skupić się przy następnym podejściu.</p>
        </div>
        <div className="edu-session-reward" aria-label={`${sessionMedal.name}, ${reward?.pointsAwarded ?? 0} punktów zapisanych na koncie`}>
          <span className="edu-session-medal" aria-hidden="true">{sessionMedal.icon}</span>
          <div><small>Podsumowanie sesji</small><strong>{sessionMedal.name}</strong><p>{sessionMedal.message}</p></div>
          <div className="edu-session-points"><b>+{reward?.pointsAwarded ?? 0}</b><span>punktów na konto</span></div>
        </div>
        {reward && (
          <div className="edu-secure-reward-note">
            <span>{reward.levelUp ? "↑" : "✓"}</span>
            <p><strong>{reward.levelUp ? `Nowy poziom ${reward.level}!` : `Poziom ${reward.level}`}</strong> Masz łącznie {reward.totalPoints} punktów. {reward.reasons.join(" · ")}</p>
            <Link href="/punkty">Zobacz historię →</Link>
          </div>
        )}
      </header>

      <div className="edu-lesson-score-strip" aria-label="Wyniki sesji">
        <div><span className="independent">✓</span><p><strong>{firstTryCount}</strong><small>samodzielnie</small></p></div>
        <div><span className="assisted">↗</span><p><strong>{learnedWithHelpCount}</strong><small>z podpowiedzią</small></p></div>
        <div><span className="review">↻</span><p><strong>{reviewCount}</strong><small>do powtórki</small></p></div>
        <div><span className="total">Σ</span><p><strong>{correctCount}/{exercises.length}</strong><small>poprawnych</small></p></div>
      </div>

      <div className="edu-lesson-reflection-grid">
        <article className="learned">
          <div className="edu-reflection-heading"><span>✓</span><div><small>Już potrafisz</small><h2>Czego się nauczyłeś</h2></div></div>
          <p><MathText text={lesson.goal || `Ćwiczyłeś temat: ${lesson.title}.`} /></p>
          <div className="edu-reflection-note"><b>{firstTryCount > 0 ? `${firstTryCount} ${firstTryCount === 1 ? "zadanie" : "zadań"} bez pomocy` : "Pierwszy krok wykonany"}</b><span>{firstTryCount > 0 ? "To jest Twoja najmocniejsza część tej sesji." : "Po powtórce spróbuj rozwiązać zadania bez otwierania wskazówki."}</span></div>
        </article>

        <article className="challenge">
          <div className="edu-reflection-heading"><span>!</span><div><small>Warto przećwiczyć</small><h2>Z czym miałeś problem</h2></div></div>
          {difficultExercises.length > 0 ? (
            <>
              <p>{reviewCount > 0 ? "W tych przykładach potrzebne było pełne rozwiązanie lub dodatkowa pomoc:" : "Te przykłady wymagały podpowiedzi:"}</p>
              <ul>{difficultExercises.slice(0, 2).map((item) => <li key={item.id}><MathText text={item.question} /></li>)}</ul>
            </>
          ) : <p>Nie wykryliśmy wyraźnej trudności. Wszystkie zadania udało Ci się rozwiązać bez otwierania pomocy.</p>}
        </article>

        <article className="repeat">
          <div className="edu-reflection-heading"><span>↻</span><div><small>Następny krok</small><h2>Co powinieneś powtórzyć</h2></div></div>
          <p><MathText text={reviewCount > 0 || learnedWithHelpCount > 0 ? lesson.remember : "Wróć do tego tematu za kilka dni i rozwiąż jedno krótkie zadanie bez podpowiedzi."} /></p>
          {(reviewCount > 0 || learnedWithHelpCount > 0) && lesson.commonMistake && <div className="edu-reflection-warning"><b>Uważaj na częsty błąd</b><MathText text={lesson.commonMistake} /></div>}
        </article>
      </div>

      {signedIn ? (
        <div className={`edu-save-status ${progressSaved ? "saved" : "warning"}`}><span>{progressSaved ? "✓" : "!"}</span><p>{progressSaved ? "Wynik i ukończenie lekcji zapisaliśmy w Twoim profilu." : "Nie udało się potwierdzić zapisu wyniku. Możesz spróbować ponownie."}</p></div>
      ) : (
        <div className="edu-save-status"><span>i</span><p><Link href="/rejestracja">Utwórz konto</Link>, aby zapisywać ukończone lekcje, medale i historię nauki.</p></div>
      )}

      <footer className="edu-lesson-summary-footer">
        <div><small>Polecany kolejny krok</small><strong>{continueDescription}</strong></div>
        <div className="edu-lesson-summary-actions">
          <button type="button" onClick={onRepeat}>Powtórz ćwiczenia</button>
          <Link href="/punkty">Zobacz punkty</Link>
          <Link className="primary" href={continueHref}>Kontynuuj naukę <span>→</span></Link>
        </div>
      </footer>
    </section>
  );
}
