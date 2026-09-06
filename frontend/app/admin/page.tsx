"use client";

import Link from "next/link";
import { FormEvent, useEffect, useState } from "react";
import { useAuth } from "../../components/AuthContext";
import { LearningHeader } from "../../components/LearningHeader";
import { AdminContentPanel } from "../../components/AdminContentPanel";
import { AdminMathHelpFeedbackPanel } from "../../components/AdminMathHelpFeedbackPanel";
import { AdminOverview, AdminUser, AdminUsersResponse, api } from "../../lib/api";

type UserRole = AdminUser["role"];
type UserUpdate = { role: UserRole; gradeNumber: number | null; enabled: boolean };

const ROLE_LABELS: Record<UserRole, string> = {
  STUDENT: "Uczeń",
  ADMIN: "Administrator",
  PARENT: "Rodzic",
  TUTOR: "Korepetytor",
};

const ROLE_OPTIONS = Object.entries(ROLE_LABELS) as [UserRole, string][];

function AdminUserRow({
  account,
  currentUserId,
  busy,
  onSave,
  onDelete,
}: {
  account: AdminUser;
  currentUserId: number;
  busy: boolean;
  onSave: (id: number, update: UserUpdate) => Promise<void>;
  onDelete: (account: AdminUser) => Promise<void>;
}) {
  const [role, setRole] = useState<UserRole>(account.role);
  const [gradeNumber, setGradeNumber] = useState<number | null>(account.gradeNumber);
  const [enabled, setEnabled] = useState(account.enabled);
  const isCurrentUser = account.id === currentUserId;
  const changed = role !== account.role || gradeNumber !== account.gradeNumber || enabled !== account.enabled;

  return (
    <article className={`edu-admin-user ${account.enabled ? "" : "is-disabled"}`}>
      <div className="edu-admin-identity">
        <span>{account.nickname.slice(0, 1).toUpperCase()}</span>
        <div>
          <strong>{account.nickname}{isCurrentUser && <i>To Ty</i>}</strong>
          <small>{account.email}</small>
          <time dateTime={account.createdAt}>Dołączył: {new Intl.DateTimeFormat("pl-PL", { dateStyle: "medium" }).format(new Date(account.createdAt))}</time>
        </div>
      </div>

      <label>
        <span>Rola</span>
        <select value={role} onChange={(event) => {
          const nextRole = event.target.value as UserRole;
          setRole(nextRole);
          if (nextRole !== "ADMIN" && gradeNumber === null) setGradeNumber(1);
        }} disabled={busy || isCurrentUser}>
          {ROLE_OPTIONS.map(([value, label]) => <option key={value} value={value}>{label}</option>)}
        </select>
      </label>

      <label>
        <span>Klasa</span>
        <select value={gradeNumber ?? ""} onChange={(event) => setGradeNumber(event.target.value ? Number(event.target.value) : null)} disabled={busy}>
          {role === "ADMIN" && <option value="">Brak klasy</option>}
          {Array.from({ length: 8 }, (_, index) => index + 1).map((grade) => <option key={grade} value={grade}>{grade}</option>)}
        </select>
      </label>

      <label className="edu-admin-status">
        <span>Status konta</span>
        <button
          type="button"
          className={enabled ? "is-active" : "is-blocked"}
          onClick={() => setEnabled((value) => !value)}
          disabled={busy || isCurrentUser}
          aria-pressed={enabled}
        >
          <i /> {enabled ? "Aktywne" : "Zablokowane"}
        </button>
      </label>

      <div className="edu-admin-row-actions">
        <button type="button" className="save" disabled={!changed || busy} onClick={() => onSave(account.id, { role, gradeNumber, enabled })}>
          {busy ? "Zapisuję…" : "Zapisz"}
        </button>
        {!isCurrentUser && <button type="button" className="delete" disabled={busy} onClick={() => onDelete(account)}>Usuń</button>}
      </div>
    </article>
  );
}

export default function AdminPage() {
  const { user, loading } = useAuth();
  const [activeTab, setActiveTab] = useState<"users" | "content" | "feedback">("content");
  const [overview, setOverview] = useState<AdminOverview | null>(null);
  const [result, setResult] = useState<AdminUsersResponse | null>(null);
  const [query, setQuery] = useState("");
  const [role, setRole] = useState("");
  const [appliedQuery, setAppliedQuery] = useState("");
  const [appliedRole, setAppliedRole] = useState("");
  const [page, setPage] = useState(0);
  const [busyId, setBusyId] = useState<number | null>(null);
  const [panelLoading, setPanelLoading] = useState(true);
  const [refreshVersion, setRefreshVersion] = useState(0);
  const [error, setError] = useState<string | null>(null);
  const [message, setMessage] = useState<string | null>(null);

  useEffect(() => {
    if (user?.role !== "ADMIN" || activeTab !== "users") return;
    let active = true;
    const params = new URLSearchParams({ page: String(page), size: "20" });
    if (appliedQuery) params.set("query", appliedQuery);
    if (appliedRole) params.set("role", appliedRole);
    Promise.all([
      api<AdminOverview>("/api/admin/overview"),
      api<AdminUsersResponse>(`/api/admin/users?${params}`),
    ])
      .then(([overviewData, usersData]) => {
        if (!active) return;
        setError(null);
        setOverview(overviewData);
        setResult(usersData);
      })
      .catch((reason) => {
        if (active) setError(reason instanceof Error ? reason.message : "Nie udało się pobrać danych administratora.");
      })
      .finally(() => {
        if (active) setPanelLoading(false);
      });
    return () => {
      active = false;
    };
  }, [user, page, appliedQuery, appliedRole, refreshVersion, activeTab]);

  const search = (event: FormEvent) => {
    event.preventDefault();
    setPanelLoading(true);
    setPage(0);
    setAppliedQuery(query.trim());
    setAppliedRole(role);
  };

  const saveUser = async (id: number, update: UserUpdate) => {
    setBusyId(id);
    setError(null);
    try {
      await api<AdminUser>(`/api/admin/users/${id}`, {
        method: "PATCH",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify(update),
      });
      setMessage("Zmiany na koncie zostały zapisane.");
      setPanelLoading(true);
      setRefreshVersion((current) => current + 1);
    } catch (reason) {
      setError(reason instanceof Error ? reason.message : "Nie udało się zapisać zmian.");
    } finally {
      setBusyId(null);
    }
  };

  const deleteUser = async (account: AdminUser) => {
    const confirmed = window.confirm(`Usunąć konto „${account.nickname}” oraz wszystkie zapisane postępy? Tej operacji nie można cofnąć.`);
    if (!confirmed) return;
    setBusyId(account.id);
    setError(null);
    try {
      await api<void>(`/api/admin/users/${account.id}`, { method: "DELETE" });
      setMessage(`Konto „${account.nickname}” zostało usunięte.`);
      setPanelLoading(true);
      setRefreshVersion((current) => current + 1);
    } catch (reason) {
      setError(reason instanceof Error ? reason.message : "Nie udało się usunąć konta.");
    } finally {
      setBusyId(null);
    }
  };

  if (loading) return <main className="edu-app"><LearningHeader /><div className="edu-state">Sprawdzam uprawnienia…</div></main>;

  if (!user) {
    return <main className="edu-app"><LearningHeader /><section className="edu-login-required"><span>◇</span><h1>Zaloguj się jako administrator</h1><p>Panel zarządzania jest dostępny wyłącznie dla uprawnionych kont.</p><Link href="/logowanie">Przejdź do logowania →</Link></section></main>;
  }

  if (user.role !== "ADMIN") {
    return <main className="edu-app"><LearningHeader /><section className="edu-login-required edu-access-denied"><span>!</span><h1>Brak uprawnień</h1><p>To miejsce jest dostępne wyłącznie dla administratorów. Twoje konto i postępy są bezpieczne.</p><Link href="/profil">Wróć do profilu →</Link></section></main>;
  }

  return (
    <main className="edu-app edu-admin-page">
      <LearningHeader />
      <section className="edu-admin-hero">
        <div className="edu-container edu-admin-hero-inner">
          <div><span>Panel administracyjny</span><h1>Zarządzaj platformą</h1><p>Edytuj materiały edukacyjne oraz bezpiecznie zarządzaj kontami użytkowników.</p></div>
          <Link href="/profil">Twój profil <span>→</span></Link>
        </div>
      </section>

      <div className="edu-container edu-admin-content">
        <nav className="edu-admin-tabs" aria-label="Sekcje panelu administratora">
          <button type="button" className={activeTab === "content" ? "active" : ""} onClick={() => setActiveTab("content")}><span>01</span><div><strong>Treści edukacyjne</strong><small>Lekcje, zadania i odpowiedzi</small></div></button>
          <button type="button" className={activeTab === "users" ? "active" : ""} onClick={() => { setActiveTab("users"); setPanelLoading(true); }}><span>02</span><div><strong>Użytkownicy</strong><small>Role, blokowanie i usuwanie</small></div></button>
          <button type="button" className={activeTab === "feedback" ? "active" : ""} onClick={() => setActiveTab("feedback")}><span>03</span><div><strong>Zgłoszenia błędów</strong><small>Problemy z odpowiedziami</small></div></button>
        </nav>

        {activeTab === "content" && <AdminContentPanel />}

        {activeTab === "feedback" && <AdminMathHelpFeedbackPanel />}

        {activeTab === "users" && <>
        <section className="edu-admin-overview" aria-label="Statystyki użytkowników">
          <article><small>Wszystkie konta</small><strong>{overview?.totalUsers ?? "—"}</strong><span>zarejestrowanych</span></article>
          <article><small>Aktywne konta</small><strong>{overview?.activeUsers ?? "—"}</strong><span>mogą się zalogować</span></article>
          <article><small>Uczniowie</small><strong>{overview?.students ?? "—"}</strong><span>konta uczniowskie</span></article>
          <article><small>Administratorzy</small><strong>{overview?.admins ?? "—"}</strong><span>uprawnione konta</span></article>
        </section>

        {message && <div className="edu-profile-message">✓ {message}</div>}
        {error && <div className="edu-form-error"><span>!</span><p>{error}</p></div>}

        <section className="edu-admin-directory">
          <div className="edu-admin-heading">
            <div><small>Katalog kont</small><h2>Użytkownicy</h2><p>{result?.totalElements ?? 0} wyników</p></div>
            <form onSubmit={search} className="edu-admin-filters">
              <label><span className="sr-only">Szukaj użytkownika</span><input value={query} onChange={(event) => setQuery(event.target.value)} placeholder="E-mail lub nick…" /></label>
              <label><span className="sr-only">Filtruj według roli</span><select value={role} onChange={(event) => setRole(event.target.value)}><option value="">Wszystkie role</option>{ROLE_OPTIONS.map(([value, label]) => <option key={value} value={value}>{label}</option>)}</select></label>
              <button type="submit">Szukaj</button>
            </form>
          </div>

          <div className="edu-admin-column-labels" aria-hidden="true"><span>Użytkownik</span><span>Rola</span><span>Klasa</span><span>Status</span><span>Akcje</span></div>
          <div className={`edu-admin-users ${panelLoading ? "is-loading" : ""}`}>
            {result?.users.map((account) => <AdminUserRow key={`${account.id}:${account.role}:${account.gradeNumber ?? "none"}:${account.enabled}`} account={account} currentUserId={user.id} busy={busyId === account.id} onSave={saveUser} onDelete={deleteUser} />)}
            {!panelLoading && result?.users.length === 0 && <div className="edu-admin-empty"><span>⌕</span><h3>Brak użytkowników</h3><p>Zmień wyszukiwaną frazę lub filtr roli.</p></div>}
          </div>

          {(result?.totalPages ?? 0) > 1 && <nav className="edu-admin-pagination" aria-label="Strony użytkowników"><button type="button" disabled={page === 0 || panelLoading} onClick={() => { setPanelLoading(true); setPage((value) => value - 1); }}>← Poprzednia</button><span>Strona {page + 1} z {result?.totalPages}</span><button type="button" disabled={page + 1 >= (result?.totalPages ?? 0) || panelLoading} onClick={() => { setPanelLoading(true); setPage((value) => value + 1); }}>Następna →</button></nav>}
        </section>

        <aside className="edu-admin-safety"><span>i</span><div><strong>Bezpieczne zarządzanie</strong><p>Administrator nie widzi haseł. Zablokowanie konta zatrzymuje możliwość logowania bez kasowania wyników. Trwałe usunięcie usuwa również postępy użytkownika.</p></div></aside>
        </>}
      </div>
    </main>
  );
}
