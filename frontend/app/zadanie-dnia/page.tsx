import type { Metadata } from "next";
import { LearningHeader } from "../../components/LearningHeader";
import { DailyChallengePanel } from "../../components/DailyChallengePanel";

export const metadata: Metadata = {
  title: "Zadanie dnia — codzienne wyzwanie | Matma Start",
  description: "Jedno zadanie matematyczne dziennie dla Twojej klasy. Rozwiązuj, zbieraj dni serii i obserwuj swoje postępy.",
};

export default function DailyChallengePage() {
  return <main className="edu-app"><LearningHeader /><DailyChallengePanel /></main>;
}
