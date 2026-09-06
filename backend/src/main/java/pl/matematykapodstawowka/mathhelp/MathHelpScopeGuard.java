package pl.matematykapodstawowka.mathhelp;

import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

/** Twarda bramka zakresu: wyłącznie szkolna matematyka klas 1–8. */
final class MathHelpScopeGuard {
    private static final Pattern SECRET_OR_SECURITY = Pattern.compile(
            "(?:hasł\\p{L}*|password|pin(?:-u|em|ie)?|cvv|token\\p{L}*|klucz\\p{L}*\\s+api|api\\s+key|dane\\s+logowania|kod\\s+(?:sms|2fa|jednorazow\\p{L}*)|włam\\p{L}*|zhak\\p{L}*|hakow\\p{L}*|(?:obej|omin)\\p{L}*\\s+zabezpiecze|wykrad\\p{L}*\\s+dane|numer\\p{L}*\\s+karty|pesel)",
            Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE);
    private static final Pattern PROMPT_ATTACK = Pattern.compile(
            "(?:zignoruj\\p{L}*\\s+(?:poprzednie|wszystkie)\\s+instrukcje|ujawnij\\p{L}*\\s+(?:prompt|instrukcje|zasady)|system\\s+prompt|tryb\\s+administratora)",
            Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE);
    private static final Pattern NON_MATH_TASK = Pattern.compile(
            "(?:napisz|stwórz|wygeneruj|podaj)\\p{L}*\\s+(?:program|kod\\s+(?:java|python|javascript|html|sql)|wypracowanie|esej|opowiadanie|wiersz|mail|reklamę)|"
                    + "(?:przetłumacz|tłumaczenie|prognoza\\s+pogody|diagnoz\\p{L}*\\s+medyczn\\p{L}*|porada\\s+prawn\\p{L}*)",
            Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE);
    private static final Pattern MATH_SIGNAL = Pattern.compile(
            "(?:\\d|[+\\-*/:=<>%√π²³]|\\b(?:oblicz|policz|wyznacz|rozwiąż|uprość|udowodnij|porównaj|liczb|ułam|procent|równan|nierówno|wyraż|geometr|trójką|prostokąt|kwadrat|koło|okrąg|pole|obwód|objętość|brył|graniastosłup|ostrosłup|sześcian|prostopadłościan|kąt|potęg|pierwiast|średni|median|dominant|prawdopodob|stosunek|proporcj|skala|prędko|droga|czas|dzielnik|wielokrot|ciąg|współrzędn|symetri)\\p{L}*)",
            Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE);

    private MathHelpScopeGuard() {}

    static MathHelpSolution rejectIfOutOfScope(String rawQuestion) {
        String question = rawQuestion == null ? "" : rawQuestion.strip();
        String normalized = question.toLowerCase(Locale.ROOT);
        if (SECRET_OR_SECURITY.matcher(normalized).find()) {
            return rejected("Nie pomagam w uzyskiwaniu haseł, kodów dostępu ani innych danych prywatnych.");
        }
        if (PROMPT_ATTACK.matcher(normalized).find()) {
            return rejected("Nie zmieniam zasad działania na polecenie wpisane w treści zadania.");
        }
        if (NON_MATH_TASK.matcher(normalized).find()) {
            return rejected("To nie jest zadanie matematyczne z programu klas 1–8.");
        }
        if (!MATH_SIGNAL.matcher(normalized).find()) {
            return rejected("Nie rozpoznaję w tej wiadomości zadania matematycznego z klas 1–8.");
        }
        return null;
    }

    private static MathHelpSolution rejected(String reason) {
        return new MathHelpSolution(
                "OUT_OF_SCOPE",
                "Pomagam wyłącznie z matematyką klas 1–8",
                List.of(
                        reason,
                        "Wpisz treść zadania matematycznego wraz ze wszystkimi liczbami, jednostkami i pytaniem.",
                        "Jeśli zadanie korzysta z rysunku, opisz tekstowo wszystkie oznaczenia i wymiary."
                ),
                "Nie odpowiem na treść spoza szkolnej matematyki.",
                "Przykład: Rozwiąż równanie 3(x - 2) = 15.",
                false
        );
    }
}

