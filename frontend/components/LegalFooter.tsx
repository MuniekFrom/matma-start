import Link from "next/link";

export function LegalFooter() {
  return <footer className="edu-legal-footer"><div><span><strong>Matma</strong> Start</span><nav aria-label="Informacje prawne"><Link href="/regulamin">Regulamin</Link><Link href="/polityka-prywatnosci">Polityka prywatności</Link></nav><small>Dane uczniów nie są publicznie wyświetlane.</small></div></footer>;
}
