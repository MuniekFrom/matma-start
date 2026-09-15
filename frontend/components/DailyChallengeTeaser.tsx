import Link from "next/link";

export function DailyChallengeTeaser() {
  return <section className="edu-container" style={{ marginTop: 28, marginBottom: 28 }}>
    <Link href="/zadanie-dnia" style={{ display: "flex", flexWrap: "wrap", alignItems: "center", gap: 18, padding: "24px 28px", borderRadius: 22, border: "1px solid #f2d1ad", background: "#fff5e9", color: "#66381e", textDecoration: "none" }}>
      <span style={{ fontSize: 34 }} aria-hidden="true">🔥</span>
      <div style={{ flex: "1 1 220px" }}><strong style={{ fontSize: 21 }}>Zadanie dnia</strong>
        <p style={{ margin: "6px 0 0", lineHeight: 1.5 }}>Jedno zadanie dla Twojej klasy. Wracaj codziennie i buduj serię.</p></div>
      <strong>Rozwiąż dzisiejsze zadanie →</strong>
    </Link>
  </section>;
}
