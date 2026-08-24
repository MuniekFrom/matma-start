import { Fragment, ReactNode } from "react";

type MathTextProps = {
  text: string;
  className?: string;
};

export function MathText({ text, className }: MathTextProps) {
  const parts: ReactNode[] = [];
  let lastIndex = 0;
  let match: RegExpExecArray | null;
  let partIndex = 0;
  const fractionPattern = /(-?\d+\s+)?(\d+)\/(\d+)/g;

  while ((match = fractionPattern.exec(text)) !== null) {
    if (match.index > lastIndex) {
      parts.push(<Fragment key={`text-${partIndex++}`}>{text.slice(lastIndex, match.index)}</Fragment>);
    }

    const whole = match[1]?.trim();
    const numerator = match[2];
    const denominator = match[3];
    const spokenFraction = `${whole ? `${whole} i ` : ""}${numerator} przez ${denominator}`;

    parts.push(
      <span className="math-mixed-number" aria-label={spokenFraction} key={`fraction-${partIndex++}`}>
        {whole && <span className="math-whole">{whole}</span>}
        <span className="math-fraction" aria-hidden="true">
          <span className="math-numerator">{numerator}</span>
          <span className="math-denominator">{denominator}</span>
        </span>
      </span>,
    );
    lastIndex = match.index + match[0].length;
  }

  if (lastIndex < text.length) {
    parts.push(<Fragment key={`text-${partIndex}`}>{text.slice(lastIndex)}</Fragment>);
  }

  return <span className={className}>{parts.length ? parts : text}</span>;
}
