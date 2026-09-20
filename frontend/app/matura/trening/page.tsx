import type { Metadata } from "next";
import { LearningHeader } from "../../../components/LearningHeader";
import { getSiteUrl } from "../../../lib/site-url";
import { MaturaTrainer } from "./MaturaTrainer";
import styles from "../matura.module.css";

export async function generateMetadata(): Promise<Metadata> {
  const siteUrl = await getSiteUrl();
  return {
    title: "Trening maturalny — diagnoza, plan i arkusze | Matma Start",
    description: "Osobisty plan nauki do matury z matematyki: diagnoza, codzienne zadania, arkusze, zeszyt błędów, wzory i analiza postępów.",
    alternates: { canonical: siteUrl + "/matura/trening" },
  };
}

export default function MaturaTrainingPage() {
  return <main className={`edu-app ${styles.page}`}>
    <LearningHeader />
    <MaturaTrainer />
  </main>;
}
