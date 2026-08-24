import Link from "next/link";
import { LearningHeader } from "../../components/LearningHeader";

export default function PrivacyPolicyPage() {
  return (
    <main className="edu-app edu-legal-page">
      <LearningHeader />
      <article>
        <div className="edu-legal-draft">Obowiązuje od 20.08.2026 · wersja 1.0</div>
        <span className="edu-eyebrow">Polityka prywatności</span>
        <h1>Twoje dane mają pomagać w nauce — i nic więcej.</h1>
        <div className="edu-child-summary">
          <strong>Najkrócej</strong>
          <p>Nie pokazujemy publicznie danych uczniów, nie sprzedajemy ich i nie używamy ich do reklam. Zapisujemy tylko informacje potrzebne do działania konta i nauki.</p>
        </div>

        <h2>1. Kto odpowiada za dane?</h2>
        <p>Administratorem danych jest <strong>Rafał Dobkowski</strong>. W każdej sprawie dotyczącej danych możesz napisać na <strong>matmastart.kontakt@gmail.com</strong>.</p>

        <h2>2. Jakie dane zapisujemy?</h2>
        <p>Dla użytkownika od 16 lat zapisujemy jego adres e-mail. Dla młodszego ucznia zapisujemy adres e-mail rodzica lub opiekuna oraz informację o wymaganiu i udzieleniu zgody. Zapisujemy również nick, wybraną klasę, bezpieczny skrót hasła, status weryfikacji, daty i wersje zaakceptowanych dokumentów oraz dane nauki: odpowiedzi, wyniki, postępy, diagnozy, punkty, medale, powtórki i zeszyt błędów. Dla bezpieczeństwa przetwarzamy także ograniczone dane techniczne, takie jak adres IP, informacje o sesji oraz liczniki nieudanych prób i żądań.</p>

        <h2>3. Po co i na jakiej podstawie?</h2>
        <p>Dane konta i postępów przetwarzamy, ponieważ są potrzebne do prowadzenia bezpłatnego konta i realizacji zasad opisanych w regulaminie (art. 6 ust. 1 lit. b RODO). Dane młodszego ucznia wymagające zgody przetwarzamy po zatwierdzeniu konta przez rodzica lub opiekuna (art. 6 ust. 1 lit. a oraz art. 8 RODO). Dane techniczne wykorzystujemy w prawnie uzasadnionym interesie ochrony użytkowników, zapobiegania nadużyciom i utrzymania działania serwisu (art. 6 ust. 1 lit. f RODO).</p>

        <h2>4. Kto może otrzymać dane?</h2>
        <p>Dostęp może mieć właściciel konta, rodzic lub opiekun zarządzający kontaktem oraz upoważniony administrator serwisu. W niezbędnym zakresie dane mogą przetwarzać dostawcy hostingu, bazy danych, poczty transakcyjnej, kopii zapasowych i monitoringu bezpieczeństwa. Działają oni na polecenie administratora i na podstawie odpowiednich umów. Dane nie są sprzedawane ani udostępniane reklamodawcom.</p>
        <p>Jeżeli dostawca techniczny przetwarza dane poza Europejskim Obszarem Gospodarczym, przekazanie odbywa się wyłącznie z zastosowaniem mechanizmu dozwolonego przez RODO, na przykład decyzji stwierdzającej odpowiedni poziom ochrony albo standardowych klauzul umownych. Informację o zastosowanym zabezpieczeniu można uzyskać pod adresem kontaktowym administratora.</p>

        <h2>5. Jak długo przechowujemy dane?</h2>
        <p>Dane aktywnego konta przechowujemy do jego usunięcia. Niepotwierdzone konto jest automatycznie usuwane po 30 dniach. Jednorazowy link aktywacyjny wygasa po 24 godzinach, link zmiany hasła po 30 minutach, a kod administratora po 10 minutach; wykorzystane lub wygasłe tokeny są usuwane automatycznie. Techniczne liczniki logowania i ograniczania żądań są przechowywane nie dłużej niż 24 godziny. Po usunięciu konta dane mogą pozostać przez ograniczony czas w rotacyjnych kopiach zapasowych albo dłużej wyłącznie wtedy, gdy wymaga tego prawo lub jest to konieczne do ustalenia, dochodzenia lub obrony roszczeń.</p>

        <h2>6. Pliki cookie</h2>
        <p>Serwis używa technicznego pliku cookie sesji potrzebnego do bezpiecznego logowania i utrzymania sesji. Nie używamy cookies reklamowych ani narzędzi śledzących do profilowania użytkowników.</p>

        <h2>7. Twoje prawa</h2>
        <p>Możesz poprosić o dostęp do danych, ich kopię, sprostowanie, usunięcie, ograniczenie przetwarzania lub przeniesienie, a także wnieść sprzeciw wobec przetwarzania opartego na prawnie uzasadnionym interesie. Zgodę można wycofać w dowolnym momencie bez wpływu na wcześniejszą zgodność przetwarzania z prawem. Możesz także złożyć skargę do Prezesa Urzędu Ochrony Danych Osobowych.</p>

        <h2>8. Czy podanie danych jest konieczne?</h2>
        <p>Z materiałów dostępnych publicznie można korzystać bez konta. Utworzenie konta jest dobrowolne, ale bez podania nicku, hasła, klasy oraz właściwego adresu e-mail nie można zapisywać indywidualnych postępów. Serwis nie podejmuje wobec użytkownika decyzji wywołujących skutki prawne w sposób wyłącznie automatyczny i nie tworzy profili reklamowych.</p>

        <h2>9. Pobranie i usunięcie danych</h2>
        <p>Po zalogowaniu przejdź do sekcji <Link href="/prywatnosc">Prywatność i konto</Link>. Możesz tam pobrać kopię swoich danych albo trwale usunąć konto. Rodzic lub opiekun może również wycofać zgodę, kontaktując się z administratorem.</p>

        <h2>10. Zmiany dokumentu</h2>
        <p>O istotnych zmianach poinformujemy w serwisie lub e-mailem przed ich wejściem w życie. Na początku dokumentu zawsze znajduje się data i numer obowiązującej wersji.</p>
      </article>
    </main>
  );
}
