"use client";

import { useEffect, useState } from "react";
import styles from "./aplikacja.module.css";

type InstallPrompt = Event & {
  prompt: () => Promise<void>;
  userChoice: Promise<{ outcome: "accepted" | "dismissed" }>;
};

export function InstallAppClient() {
  const [installPrompt, setInstallPrompt] = useState<InstallPrompt | null>(null);
  const [isIos, setIsIos] = useState(false);
  const [isStandalone, setIsStandalone] = useState(false);
  const [message, setMessage] = useState("");

  useEffect(() => {
    const detection = window.setTimeout(() => {
      setIsIos(/iphone|ipad|ipod/i.test(navigator.userAgent));
      setIsStandalone(window.matchMedia("(display-mode: standalone)").matches || Boolean((navigator as Navigator & { standalone?: boolean }).standalone));
    }, 0);
    const capture = (event: Event) => {
      event.preventDefault();
      setInstallPrompt(event as InstallPrompt);
    };
    window.addEventListener("beforeinstallprompt", capture);
    return () => { window.clearTimeout(detection); window.removeEventListener("beforeinstallprompt", capture); };
  }, []);

  const install = async () => {
    if (!installPrompt) {
      setMessage("Otwórz menu przeglądarki i wybierz „Zainstaluj aplikację” lub „Dodaj do ekranu głównego”.");
      return;
    }
    await installPrompt.prompt();
    const choice = await installPrompt.userChoice;
    if (choice.outcome === "accepted") setMessage("Gotowe — MatmaStart pojawi się na ekranie aplikacji.");
    setInstallPrompt(null);
  };

  if (isStandalone) {
    return <div className={styles.installed}><span>✓</span><div><strong>MatmaStart jest już zainstalowany</strong><p>Możesz uruchamiać go bezpośrednio z ekranu głównego.</p></div></div>;
  }

  return <div className={styles.options}>
    <section className={styles.installCard}>
      <div className={styles.device}><span></span><div><small>iPhone</small><h2>Dodaj z Safari</h2></div></div>
      <ol>
        <li><b>1</b><span>Otwórz tę stronę w przeglądarce <strong>Safari</strong>.</span></li>
        <li><b>2</b><span>Naciśnij przycisk <strong>Udostępnij</strong> na dole ekranu.</span></li>
        <li><b>3</b><span>Wybierz <strong>Dodaj do ekranu początkowego</strong>, a potem „Dodaj”.</span></li>
      </ol>
      {isIos ? <p className={styles.detected}>Wykryliśmy iPhone’a — wykonaj trzy kroki powyżej.</p> : null}
    </section>

    <section className={styles.installCard}>
      <div className={styles.device}><span>◆</span><div><small>Android</small><h2>Zainstaluj jednym przyciskiem</h2></div></div>
      <p className={styles.cardText}>W Chrome aplikacja otworzy się na pełnym ekranie i pojawi się obok pozostałych aplikacji.</p>
      <button type="button" onClick={install}>Zainstaluj MatmaStart <span>↓</span></button>
      {message ? <p className={styles.message}>{message}</p> : null}
    </section>
  </div>;
}

