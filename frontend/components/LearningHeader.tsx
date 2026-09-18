"use client";

import Link from "next/link";
import { useRouter } from "next/navigation";
import { useEffect, useRef, useState } from "react";
import { useAuth } from "./AuthContext";

export function LearningHeader() {
  const router = useRouter();
  const { user, loading, logout } = useAuth();
  const [mobileMenuOpen, setMobileMenuOpen] = useState(false);
  const [accountMenuOpen, setAccountMenuOpen] = useState(false);
  const [loggingOut, setLoggingOut] = useState(false);
  const [logoutError, setLogoutError] = useState<string | null>(null);
  const accountMenuRef = useRef<HTMLDivElement>(null);

  const closeMobileMenu = () => setMobileMenuOpen(false);
  const closeAccountMenu = () => setAccountMenuOpen(false);

  useEffect(() => {
    if (!accountMenuOpen) return;
    const closeOutside = (event: PointerEvent) => {
      if (!accountMenuRef.current?.contains(event.target as Node)) closeAccountMenu();
    };
    const closeWithEscape = (event: KeyboardEvent) => {
      if (event.key === "Escape") closeAccountMenu();
    };
    document.addEventListener("pointerdown", closeOutside);
    document.addEventListener("keydown", closeWithEscape);
    return () => {
      document.removeEventListener("pointerdown", closeOutside);
      document.removeEventListener("keydown", closeWithEscape);
    };
  }, [accountMenuOpen]);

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
          <span className="edu-brand-mark">π</span>
          <span><strong>Matma</strong> Start</span>
        </Link>
        <nav className="edu-nav" aria-label="Główna nawigacja">
          <Link href="/zadanie-dnia">Zadanie dnia 🔥</Link>
          {user && <Link className="edu-today-nav-link" href="/dzisiaj">Dzisiaj</Link>}
          {user && <Link href="/mapa-postepu">Mapa postępu</Link>}
          {user && <Link href="/medale">Medale</Link>}
          <Link href="/#klasy">Klasy 1–8</Link>
          <Link href="/matura">Matma Start Matura</Link>
          <Link href="/diagnoza">Diagnoza</Link>
          <Link href="/pomoc-zadanie">Pomoc z zadaniem</Link>
          {user && <Link href="/zeszyt-bledow">Zeszyt błędów</Link>}
          <Link href="/minigry">Minigry</Link>
          <Link href="/laboratorium">Laboratorium</Link>
          <Link href="/aplikacja">Pobierz aplikację</Link>
          <Link href="/#metoda">Jak się uczymy</Link>
          {user?.role === "ADMIN" && <Link className="edu-admin-nav-link" href="/admin">Administracja</Link>}
        </nav>
        {user ? (
          <div className="edu-account-menu" ref={accountMenuRef}>
            <button
              className={`edu-header-action is-profile ${accountMenuOpen ? "is-open" : ""}`}
              type="button"
              aria-haspopup="menu"
              aria-expanded={accountMenuOpen}
              aria-controls="account-navigation"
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
          <Link className="edu-header-action" href="/logowanie">
            {loading ? "Konto" : "Zaloguj się"} <span>→</span>
          </Link>
        )}
        <div className={`edu-mobile-nav ${mobileMenuOpen ? "is-open" : ""}`}>
          <button type="button" aria-label={mobileMenuOpen ? "Zamknij menu nawigacji" : "Otwórz menu nawigacji"} aria-expanded={mobileMenuOpen} aria-controls="mobile-navigation" onClick={() => { setMobileMenuOpen((current) => !current); setAccountMenuOpen(false); }}><i /><i /><i /></button>
          {mobileMenuOpen && <nav id="mobile-navigation" aria-label="Nawigacja mobilna">
            <Link href="/zadanie-dnia" onClick={closeMobileMenu}>Zadanie dnia 🔥</Link>
            {user && <Link className="edu-today-nav-link" href="/dzisiaj" onClick={closeMobileMenu}>Dzisiaj</Link>}
            {user && <Link href="/mapa-postepu" onClick={closeMobileMenu}>Mapa postępu</Link>}
            {user && <Link href="/medale" onClick={closeMobileMenu}>Medale</Link>}
            {user && <Link href="/punkty" onClick={closeMobileMenu}>Punkty i poziom</Link>}
            <Link href="/#klasy" onClick={closeMobileMenu}>Klasy 1–8</Link>
            <Link href="/matura" onClick={closeMobileMenu}>Matma Start Matura</Link>
            <Link href="/diagnoza" onClick={closeMobileMenu}>Diagnoza</Link>
            <Link href="/pomoc-zadanie" onClick={closeMobileMenu}>Pomoc z zadaniem</Link>
            {user && <Link href="/zeszyt-bledow" onClick={closeMobileMenu}>Zeszyt błędów</Link>}
            <Link href="/minigry" onClick={closeMobileMenu}>Minigry</Link>
            <Link href="/laboratorium" onClick={closeMobileMenu}>Laboratorium</Link>
            <Link href="/aplikacja" onClick={closeMobileMenu}>Pobierz aplikację</Link>
            <Link href="/#metoda" onClick={closeMobileMenu}>Jak się uczymy</Link>
            {user?.role === "ADMIN" && <Link href="/admin" onClick={closeMobileMenu}>Administracja</Link>}
          </nav>}
        </div>
      </div>
    </header>
  );
}

