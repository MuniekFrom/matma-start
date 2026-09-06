"use client";

import { useEffect, useState } from "react";
import { AdminMathHelpFeedbackPage, api } from "../lib/api";

type FeedbackFilter = "" | "WRONG_ANSWER" | "UNCLEAR_EXPLANATION" | "UNSUPPORTED_TYPE";

const formatDate = (value: string) => new Intl.DateTimeFormat("pl-PL", {
  dateStyle: "medium",
  timeStyle: "short",
}).format(new Date(value));

export function AdminMathHelpFeedbackPanel() {
  const [filter, setFilter] = useState<FeedbackFilter>("");
  const [page, setPage] = useState(0);
  const [result, setResult] = useState<AdminMathHelpFeedbackPage | null>(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    let active = true;
    const params = new URLSearchParams({ page: String(page), size: "20" });
    if (filter) params.set("type", filter);
    api<AdminMathHelpFeedbackPage>(`/api/admin/math-help/feedback?${params}`)
      .then((data) => {
        if (!active) return;
        setResult(data);
        setError(null);
      })
      .catch((reason) => {
        if (active) setError(reason instanceof Error ? reason.message : "Nie udało się pobrać zgłoszeń.");
      })
      .finally(() => {
        if (active) setLoading(false);
      });
    return () => { active = false; };
  }, [filter, page]);

  const changeFilter = (value: FeedbackFilter) => {
    setFilter(value);
    setPage(0);
    setResult(null);
    setLoading(true);
  };

  const changePage = (value: number) => {
    setPage(value);
    setResult(null);
    setLoading(true);
  };

  return (
    <section className="edu-admin-feedback" aria-label="Zgłoszenia błędów asystenta matematycznego">
      <div className="edu-admin-feedback-intro">
        <div>
          <small>Kontrola jakości odpowiedzi</small>
          <h2>Zgłoszenia błędów</h2>
          <p>Sprawdzaj zadania, przy których użytkownicy zgłosili zły wynik albo niejasne wyjaśnienie.</p>
        </div>
        <div className="edu-admin-feedback-total"><strong>{result?.totalReports ?? "—"}</strong><span>wszystkich zgłoszeń</span></div>
      </div>

      <div className="edu-admin-feedback-toolbar">
        <label><span>Typ zgłoszenia</span><select value={filter} onChange={(event) => changeFilter(event.target.value as FeedbackFilter)}>
          <option value="">Wszystkie typy</option>
          <option value="WRONG_ANSWER">Błędny wynik</option>
          <option value="UNCLEAR_EXPLANATION">Niejasne wyjaśnienie</option>
          <option value="UNSUPPORTED_TYPE">Nie rozpoznany typ zadania</option>
        </select></label>
        <span className="edu-admin-feedback-count">{result?.totalElements ?? 0} na tym filtrze</span>
      </div>

      {error && <div className="edu-form-error"><span>!</span><p>{error}</p></div>}
      <div className={`edu-admin-feedback-list ${loading ? "is-loading" : ""}`}>
        {result?.reports.map((report) => (
          <article className="edu-admin-feedback-card" key={report.id}>
            <header>
              <div><span className={`edu-admin-feedback-badge ${report.type === "WRONG_ANSWER" ? "is-wrong" : report.type === "UNSUPPORTED_TYPE" ? "is-unsupported" : "is-unclear"}`}>{report.typeLabel}</span><strong>Zgłoszenie #{report.id}</strong></div>
              <time dateTime={report.reportedAt}>{formatDate(report.reportedAt)}</time>
            </header>
            <div className="edu-admin-feedback-user"><strong>{report.nickname}</strong><span>{report.email || "Brak adresu kontaktowego"}</span><span>Rozwiązanie #{report.requestId}</span></div>
            <div className="edu-admin-feedback-block"><small>Treść zadania</small><p>{report.question}</p></div>
            <div className="edu-admin-feedback-block"><small>Odpowiedź asystenta</small><p>{report.givenAnswer}</p></div>
            {report.comment && <div className="edu-admin-feedback-comment"><small>Komentarz użytkownika</small><p>„{report.comment}”</p></div>}
          </article>
        ))}
        {!loading && result?.reports.length === 0 && <div className="edu-admin-empty"><span>✓</span><h3>Brak zgłoszeń</h3><p>Na tym filtrze nie ma jeszcze żadnych problemów do sprawdzenia.</p></div>}
      </div>

      {(result?.totalPages ?? 0) > 1 && <nav className="edu-admin-pagination" aria-label="Strony zgłoszeń"><button type="button" disabled={page === 0 || loading} onClick={() => changePage(page - 1)}>← Poprzednia</button><span>Strona {page + 1} z {result?.totalPages}</span><button type="button" disabled={page + 1 >= (result?.totalPages ?? 0) || loading} onClick={() => changePage(page + 1)}>Następna →</button></nav>}
    </section>
  );
}
