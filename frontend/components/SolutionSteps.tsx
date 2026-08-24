import { MathText } from "./MathText";

type SolutionStepsProps = {
  text: string;
  compact?: boolean;
};

function splitIntoSteps(text: string) {
  const normalized = text.trim();
  const arrowSteps = normalized
    .split(/\s*(?:→|⇒|⟶)\s*/)
    .map((step) => step.trim())
    .filter(Boolean);

  if (arrowSteps.length > 1) return arrowSteps;

  const sentenceSteps = normalized
    .split(/(?<=[.!?])\s+(?=[A-ZĄĆĘŁŃÓŚŹŻ0-9])/u)
    .map((step) => step.trim())
    .filter(Boolean);

  return sentenceSteps.length > 1 ? sentenceSteps : [normalized];
}

export function SolutionSteps({ text, compact = false }: SolutionStepsProps) {
  const steps = splitIntoSteps(text);

  return (
    <ol className={`edu-solution-steps ${compact ? "is-compact" : ""}`}>
      {steps.map((step, index) => (
        <li key={`${index}-${step}`}>
          <span>{index + 1}</span>
          <p><MathText text={step} /></p>
        </li>
      ))}
    </ol>
  );
}
