package pl.matematykapodstawowka.mathhelp;

import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Component
public class SimilarQuestionGenerator {
    private static final Pattern NUMBER = Pattern.compile("-?\\d+(?:[.,]\\d+)?");
    private final MathProblemSolver solver;
    private final MathHelpSafetyValidator validator;

    public SimilarQuestionGenerator(MathProblemSolver solver, MathHelpSafetyValidator validator) {
        this.solver = solver;
        this.validator = validator;
    }

    public List<String> generate(String originalQuestion, String topic, String title, String primaryQuestion) {
        String primary = clean(primaryQuestion);
        Set<String> candidates = new LinkedHashSet<>();
        addCandidate(candidates, originalQuestion, primary);
        if (!containsClock(primary)) {
            addCandidate(candidates, originalQuestion, varyNumbers(primary, 1));
            addCandidate(candidates, originalQuestion, varyNumbers(primary, 2));
            addCandidate(candidates, originalQuestion, varyNumbers(primary, 3));
        }
        for (String fallback : fallbacks(topic, title)) addCandidate(candidates, originalQuestion, fallback);
        return candidates.stream().limit(3).toList();
    }

    private void addCandidate(Set<String> accepted, String original, String candidate) {
        if (candidate == null || candidate.isBlank() || candidate.equalsIgnoreCase(original)) return;
        MathHelpSolution checked = validator.verify(candidate, solver.solve(candidate));
        if (checked.supported()) accepted.add(candidate);
    }

    private static String clean(String value) {
        if (value == null) return "";
        return value.trim().replaceFirst("(?iu)^spróbuj:\\s*", "");
    }

    private static boolean containsClock(String value) {
        return value != null && value.matches("(?s).*\\b[0-2]?\\d:[0-5]\\d\\b.*");
    }

    private static String varyNumbers(String text, int variant) {
        if (text == null || text.isBlank()) return "";
        Matcher matcher = NUMBER.matcher(text);
        StringBuffer changed = new StringBuffer();
        int index = 0;
        while (matcher.find()) {
            BigDecimal value = new BigDecimal(matcher.group().replace(',', '.'));
            BigDecimal replacement;
            if (value.compareTo(BigDecimal.ZERO) == 0 || value.compareTo(BigDecimal.ONE) == 0) {
                replacement = value;
            } else if (value.scale() > 0) {
                replacement = value.add(BigDecimal.valueOf(variant).movePointLeft(1));
            } else {
                replacement = value.add(BigDecimal.valueOf((long) variant * (index + 2)));
            }
            String formatted = replacement.stripTrailingZeros().toPlainString();
            if (matcher.group().contains(",")) formatted = formatted.replace('.', ',');
            matcher.appendReplacement(changed, Matcher.quoteReplacement(formatted));
            index++;
        }
        matcher.appendTail(changed);
        return changed.toString();
    }

    private static List<String> fallbacks(String topic, String title) {
        String key = ((topic == null ? "" : topic) + " " + (title == null ? "" : title)).toLowerCase(Locale.ROOT);
        List<String> result = new ArrayList<>();
        if (key.contains("czas")) {
            result.add("Zajęcia trwały od 09:20 do 11:05. Ile czasu trwały?");
            result.add("Zajęcia trwały od 12:10 do 13:55. Ile czasu trwały?");
            result.add("Podróż trwała od 23:35 do 01:05 następnego dnia. Ile trwała?");
        } else if (key.contains("procent")) {
            result.add("Ile to 25% z liczby 80?");
            result.add("Po obniżce o 20% cena wynosi 240 zł. Jaka była wcześniej?");
            result.add("Cena 200 zł wzrosła o 10%, a potem spadła o 10%. Ile wynosi teraz?");
        } else if (key.contains("równan")) {
            result.add("Rozwiąż równanie x + 13 = 31.");
            result.add("Rozwiąż równanie 4x = 36.");
            result.add("Rozwiąż równanie 3x + 5 = 26.");
        } else if (key.contains("ułam")) {
            result.add("Oblicz 2/3 + 1/6.");
            result.add("Oblicz 3/4 z liczby 28.");
            result.add("Skróć ułamek 18/24.");
        } else if (key.contains("geometr") || key.contains("pole") || key.contains("obwód")) {
            result.add("Prostokąt ma boki 9 cm i 5 cm. Oblicz pole.");
            result.add("Kwadrat ma bok 7 cm. Oblicz obwód.");
            result.add("Trójkąt ma podstawę 12 cm i wysokość 5 cm. Oblicz pole.");
        } else if (key.contains("średni")) {
            result.add("Oblicz średnią liczb 8, 12, 16 i 20.");
            result.add("Średnia pięciu liczb wynosi 14. Jaka jest ich suma?");
            result.add("Średnia liczb 7, 11 i x wynosi 10. Oblicz x.");
        } else if (key.contains("propor")) {
            result.add("Podziel 480 w stosunku 3:5. Podaj obie części.");
            result.add("Podziel 630 w stosunku 2:3:4. Podaj największą część.");
            result.add("Za 4 zeszyty zapłacono 28 zł. Ile kosztuje 7 takich zeszytów?");
        } else {
            result.add("Kasia miała 27 naklejek i dostała 16. Ile ma teraz?");
            result.add("W 6 pudełkach jest po 8 kredek i 5 kredek leży osobno. Ile jest ich razem?");
            result.add("Ola miała 90 zł. Wydała 24 zł, a potem 18 zł. Ile jej zostało?");
        }
        return result;
    }
}
