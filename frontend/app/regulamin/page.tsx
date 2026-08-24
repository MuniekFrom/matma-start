import Link from "next/link";
import { LearningHeader } from "../../components/LearningHeader";

export default function TermsPage() {
  return (
    <main className="edu-app edu-legal-page">
      <LearningHeader />
      <article>
        <div className="edu-legal-draft">Obowiązuje od 20.08.2026 · wersja 1.0</div>
        <span className="edu-eyebrow">Regulamin Matma Start</span>
        <h1>Proste zasady bez drobnego druku.</h1>
        <div className="edu-child-summary">
          <strong>Najkrócej</strong>
          <p>Matma Start jest bezpłatnym i niekomercyjnym serwisem edukacyjnym. Uczysz się, zapisujesz postępy i dbasz o bezpieczeństwo konta. Nie sprzedajemy dostępu ani płatnych funkcji.</p>
        </div>

        <h2>1. Kto prowadzi serwis?</h2>
        <p>Serwis prowadzi <strong>Rafał Dobkowski</strong>. Kontakt: <strong>matmastart.kontakt@gmail.com</strong>.</p>

        <h2>2. Co oferuje Matma Start?</h2>
        <p>Serwis bezpłatnie udostępnia lekcje, ćwiczenia, testy, diagnozy, powtórki oraz możliwość zapisywania wyników dla klas 1–8. Materiały wspierają naukę, ale nie zastępują nauczyciela ani oficjalnej oceny szkolnej.</p>

        <h2>3. Wymagania techniczne</h2>
        <p>Do korzystania potrzebne są połączenie z internetem i aktualna przeglądarka. Do logowania i zapisywania postępów przeglądarka musi przyjmować techniczny plik cookie sesji. Użytkownik odpowiada za dostęp do internetu i swoje urządzenie.</p>

        <h2>4. Konto</h2>
        <p>Założenie konta jest dobrowolne i bezpłatne. Podczas rejestracji użytkownik wskazuje, czy ma ukończone 16 lat. Osoba w wieku co najmniej 16 lat potwierdza własny adres e-mail. Dla młodszego ucznia podawany jest adres rodzica lub opiekuna, który przed aktywacją zatwierdza utworzenie konta i akceptuje regulamin. Uczeń korzysta z nicku i hasła; nie prosimy o pełne imię ani dokładną datę urodzenia.</p>
        <p>Użytkownik powinien chronić hasło, nie udostępniać konta innym osobom i podawać prawdziwe informacje wymagane w formularzu. Jedna osoba nie powinna korzystać z cudzego konta.</p>

        <h2>5. Zasady korzystania</h2>
        <p>Nie wolno zakłócać działania serwisu, omijać zabezpieczeń, próbować uzyskać dostępu do cudzych danych, automatycznie kopiować materiałów ani wykorzystywać serwisu niezgodnie z prawem. Materiały Matma Start można wykorzystywać do własnej nauki; ich masowe kopiowanie lub publikowanie jako własnych jest zabronione.</p>

        <h2>6. Punkty i medale</h2>
        <p>Punkty, poziomy i medale mają wyłącznie charakter edukacyjny. Nie są środkiem płatniczym, nie mają wartości pieniężnej i nie można ich wymienić na pieniądze lub nagrody.</p>

        <h2>7. Dostępność i odpowiedzialność</h2>
        <p>Dokładamy starań, aby serwis działał poprawnie, ale mogą wystąpić przerwy techniczne, aktualizacje lub błędy. Nie gwarantujemy nieprzerwanej dostępności ani określonego wyniku w nauce. Błędy można zgłaszać na adres kontaktowy.</p>

        <h2>8. Zgłoszenia i reklamacje</h2>
        <p>Zgłoszenie wyślij na <strong>matmastart.kontakt@gmail.com</strong>. Podaj opis problemu oraz nick lub adres e-mail konta, jeśli jest to potrzebne do jego odnalezienia. Nie przesyłaj hasła. Odpowiedzi udzielimy bez zbędnej zwłoki, w miarę możliwości nie później niż w ciągu 14 dni.</p>

        <h2>9. Rezygnacja i zablokowanie konta</h2>
        <p>Konto można trwale usunąć w sekcji <Link href="/prywatnosc">Prywatność i konto</Link>. Usunięcie konta usuwa zapisane postępy i jest nieodwracalne. Możemy czasowo zablokować lub usunąć konto używane do atakowania serwisu, naruszania prawa albo uzyskiwania dostępu do cudzych danych.</p>

        <h2>10. Prywatność</h2>
        <p>Zasady przetwarzania danych, okresy przechowywania i prawa użytkownika opisuje <Link href="/polityka-prywatnosci">polityka prywatności</Link>. Dane ucznia nie są publicznie wyświetlane ani wykorzystywane do reklam.</p>

        <h2>11. Zmiany i prawo</h2>
        <p>Do regulaminu stosuje się prawo polskie. O istotnych zmianach poinformujemy w serwisie lub e-mailem przed ich wejściem w życie. Jeśli użytkownik nie akceptuje nowych zasad, może usunąć konto przed tą datą. Obowiązująca wersja i data znajdują się na początku dokumentu.</p>
      </article>
    </main>
  );
}
