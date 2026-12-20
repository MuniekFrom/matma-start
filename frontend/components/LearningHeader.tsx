"use client";

import Link from "next/link";
import { usePathname, useRouter } from "next/navigation";
import { useEffect, useRef, useState } from "react";
import { useAuth } from "./AuthContext";

import { LessonSearch } from "./LessonSearch";
import { useClientReady } from "./useClientReady";
import { StudyIcon, Wordmark } from "./StudyIcon";

const primary = [
  ["/#klasy", "Klasy 1–8"], ["/matura", "Matura"], ["/minigry", "Minigry"],
  ["/laboratorium", "Laboratorium"], ["/zadanie-dnia", "Zadanie dnia"],
];

export function LearningHeader() {
  const ready = useClientReady();
  const router = useRouter();
  const path = usePathname();
  const navRef = useRef<HTMLDivElement>(null);
  const { user, loading, logout } = useAuth();
  const [mobileMenuOpen, setMobileMenuOpen] = useState(false);
  const [accountMenuOpen, setAccountMenuOpen] = useState(false);
  const [loggingOut, setLoggingOut] = useState(false);
  const [logoutError, setLogoutError] = useState<string | null>(null);
  const accountMenuRef = useRef<HTMLDivElement>(null);

  const closeMobileMenu = () => setMobileMenuOpen(false);
  const closeAccountMenu = () => setAccountMenuOpen(false);

  useEffect(() => {
    if (!accountMenuOpen && !mobileMenuOpen) return;
    const closeOutside = (event: PointerEvent) => {
      if (!navRef.current?.contains(event.target as Node)) closeMobileMenu();
      if (!accountMenuRef.current?.contains(event.target as Node)) closeAccountMenu();
    };
    const closeWithEscape = (event: KeyboardEvent) => {
      if (event.key !== "Escape") return;
      (mobileMenuOpen ? navRef : accountMenuRef).current?.querySelector("button")?.focus();
      closeMobileMenu();
      closeAccountMenu();
    };
    document.addEventListener("pointerdown", closeOutside);
    document.addEventListener("keydown", closeWithEscape);
    return () => {
      document.removeEventListener("pointerdown", closeOutside);
      document.removeEventListener("keydown", closeWithEscape);
    };
  }, [accountMenuOpen, mobileMenuOpen]);

  const signOut = async () => {
    setLoggingOut(true);
    setLogoutError(null);
    try {
      await logout();
      setAccountMenuOpen(false);
      setMobileMenuOpen(false);
      router.replace("/");
    } catch (reason) {
      setLogoutError(reason instanceof Error ? reason.message : "Nie udało się wylogować. Spróbuj ponownie.");
    } finally {
      setLoggingOut(false);
    }
  };

  return (
    <header className="edu-header">
      <div className="edu-header-inner">
        <Link className="edu-brand" href="/" aria-label="Matma Start — strona główna">
          <Wordmark />
        </Link>
        <div className="study-nav" ref={navRef} onBlur={event => {
          if (!event.currentTarget.contains(event.relatedTarget)) closeMobileMenu();
        }}>
          <nav className="study-main-links" aria-label="Główna nawigacja">
            {primary.map(([href, label]) => (
              <Link key={href} href={href} prefetch={false}
                aria-current={path === href ? "page" : undefined}
                className={href === "/#klasy" && /^\/(klasa|dzial|lekcja|cwiczenia|zadania)\//.test(path) || href === "/matura" && path.startsWith("/matura/") ? "is-section" : undefined}>
                {href === "/zadanie-dnia" && <StudyIcon name="flame" size={18} />}{label}
              </Link>
            ))}
          </nav>
          <button type="button" className="study-menu-toggle" disabled={!ready} aria-expanded={mobileMenuOpen} aria-controls="study-navigation"
            onClick={() => { setMobileMenuOpen(current => !current); closeAccountMenu(); }}>
            <span>Więcej <StudyIcon name="down" size={16} /></span>
            <span><i /><i /><i /><span className="sr-only">{mobileMenuOpen ? "Zamknij menu nawigacji" : "Otwórz menu nawigacji"}</span></span>
          </button>
          <nav id="study-navigation" className="study-menu" hidden={!mobileMenuOpen} aria-label="Skróty" onClick={closeMobileMenu}>
            {primary.map(([href, label]) => <Link className="study-small-link" key={href} href={href} prefetch={false}>{label}</Link>)}
            {user && <>
              <Link href="/dzisiaj">Dzisiaj</Link>
              <Link href="/mapa-postepu">Mapa postępu</Link>
              <Link href="/medale">Medale</Link>
              <Link href="/punkty">Punkty i poziom</Link>
              <Link href="/zeszyt-bledow">Zeszyt błędów</Link>
            </>}
            <Link href="/diagnoza">Diagnoza</Link>
            <Link href="/pomoc-zadanie">Pomoc z zadaniem</Link>
            <Link href="/aplikacja">Pobierz aplikację</Link>
            <Link href="/#metoda">Jak się uczymy</Link>
            {user?.role === "ADMIN" && <Link href="/admin">Administracja</Link>}
          </nav>
        </div>
        <LessonSearch ready={ready} />
        {user ? (
          <div className="edu-account-menu" ref={accountMenuRef}>
            <button
              className={`edu-header-action is-profile ${accountMenuOpen ? "is-open" : ""}`}
              type="button"
              aria-haspopup="menu"
              aria-expanded={accountMenuOpen}
              aria-controls="account-navigation"
              aria-label={`Menu konta, ${user.nickname}`}
              onClick={() => {
                setAccountMenuOpen((current) => !current);
                setMobileMenuOpen(false);
                setLogoutError(null);
              }}
            >
              <i>{user.nickname.slice(0, 1).toUpperCase()}</i>
              <span className="edu-account-name">{user.nickname}</span>
              <b aria-hidden="true">⌄</b>
            </button>
            {accountMenuOpen && (
              <div className="edu-account-dropdown" id="account-navigation" role="menu">
                <div className="edu-account-dropdown-user">
                  <i>{user.nickname.slice(0, 1).toUpperCase()}</i>
                  <div><strong>{user.nickname}</strong><small>{user.role === "ADMIN" ? "Administrator" : user.gradeNumber ? `Uczeń · klasa ${user.gradeNumber}` : "Konto ucznia"}</small></div>
                </div>
                <nav aria-label="Menu konta">
                  <Link href="/profil" role="menuitem" onClick={closeAccountMenu}><span>○</span><div><strong>Mój profil</strong><small>Postępy i ustawienia konta</small></div></Link>
                  <Link href="/mapa-postepu" role="menuitem" onClick={closeAccountMenu}><span>◇</span><div><strong>Mapa postępu</strong><small>Działy i lekcje klas 1–8</small></div></Link>
                  <Link href="/medale" role="menuitem" onClick={closeAccountMenu}><span>★</span><div><strong>Moje medale</strong><small>Kolekcja i wyróżnione nagrody</small></div></Link>
                  <Link href="/punkty" role="menuitem" onClick={closeAccountMenu}><span>◆</span><div><strong>Punkty i poziom</strong><small>Bilans oraz historia zdobywania</small></div></Link>
                  <Link href="/prywatnosc" role="menuitem" onClick={closeAccountMenu}><span>⌾</span><div><strong>Prywatność i konto</strong><small>Dane, zgody i usunięcie konta</small></div></Link>
                  {user.role === "ADMIN" ? (
                    <Link href="/admin" role="menuitem" onClick={closeAccountMenu}><span>◇</span><div><strong>Panel administratora</strong><small>Treści i użytkownicy</small></div></Link>
                  ) : (
                    <>
                      <Link href="/dzisiaj" role="menuitem" onClick={closeAccountMenu}><span>✓</span><div><strong>Plan na dziś</strong><small>Zadania i powtórki</small></div></Link>
                      <Link href="/zeszyt-bledow" role="menuitem" onClick={closeAccountMenu}><span>↻</span><div><strong>Zeszyt błędów</strong><small>Zadania do poprawy</small></div></Link>
                    </>
                  )}
                </nav>
                {logoutError && <p className="edu-account-logout-error" role="alert">{logoutError}</p>}
                <button className="edu-account-logout" type="button" role="menuitem" onClick={signOut} disabled={loggingOut}><span>↪</span>{loggingOut ? "Wylogowuję…" : "Wyloguj się"}</button>
              </div>
            )}
          </div>
        ) : (
          <Link className="edu-header-action" href="/logowanie" aria-busy={loading}>
            <StudyIcon name="user" size={18} /> Zaloguj się
          </Link>
        )}
      </div>
    </header>
  );
}

