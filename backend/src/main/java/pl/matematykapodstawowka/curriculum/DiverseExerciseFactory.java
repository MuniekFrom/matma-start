package pl.matematykapodstawowka.curriculum;

import org.springframework.stereotype.Component;
import tools.jackson.databind.ObjectMapper;
import pl.matematykapodstawowka.curriculum.persistence.LessonEntity;
import java.io.InputStream;
import java.util.*;
import java.util.regex.Pattern;

@Component
class DiverseExerciseFactory {
    static final String ID_PREFIX = "practice-v2-";
    static final int VARIANTS_PER_RECIPE = 6;
    private static final Pattern SLOT = Pattern.compile("\\{([^{}]+)}");
    private final Catalog catalog;

    DiverseExerciseFactory() {
        try (InputStream input = getClass().getResourceAsStream("/curriculum/diverse-exercises.json")) {
            if (input == null) throw new IllegalStateException("Missing exercise catalog");
            catalog = new ObjectMapper().readValue(input, Catalog.class);
        } catch (Exception error) { throw new IllegalStateException("Invalid exercise catalog", error); }
    }

    Set<String> supportedLessons() { return catalog.lessons().keySet(); }

    List<Draft> createBank(LessonEntity lesson) {
        List<String> profiles = catalog.lessons().get(lesson.getId());
        if (profiles == null) return List.of(); // Custom lessons require their own authored exercises.
        List<Draft> bank = new ArrayList<>();
        Set<String> questions = new HashSet<>();
        Map<String, Integer> shapes = new HashMap<>();
        for (String profileKey : profiles) {
            Profile profile = Objects.requireNonNull(catalog.profiles().get(profileKey), profileKey);
            for (Recipe recipe : profile.recipes()) {
                for (int variant = 0; variant < VARIANTS_PER_RECIPE; variant++) {
                    Map<String, BankNumber> values = new LinkedHashMap<>();
                    values.put("i", BankNumber.of(variant));
                    values.put("a", BankNumber.of(2 + variant));
                    values.put("b", BankNumber.of(2 + (variant * 3 + 1) % 5));
                    values.put("c", BankNumber.of(1 + variant % 3));
                    for (var variable : profile.variables().entrySet()) values.put(variable.getKey(), BankNumber.evaluate(variable.getValue(), values));
                    String question = cleanText(render(recipe.question(), values));
                    String normalized = ExerciseSimilarity.exact(question);
                    String shape = ExerciseSimilarity.structure(question);
                    if (!questions.add(normalized) || shapes.getOrDefault(shape, 0) >= VARIANTS_PER_RECIPE) continue;
                    String answer = recipe.answer().startsWith("=")
                            ? BankNumber.evaluate(recipe.answer().substring(1), values).toString() : render(recipe.answer(), values);
                    String explanation = finishExplanation(render(recipe.explanation(), values), answer, variant);
                    String id = ID_PREFIX + lesson.getId() + "-" + profileKey + "-" + recipe.id() + "-" + variant;
                    if (id.length() > 100) throw new IllegalStateException("Exercise id too long: " + id);
                    var exercise = new PracticeExerciseFactory.GeneratedExercise(
                            variedInstruction(recipe.reasoning(), variant), question, recipe.difficulty(),
                            sentence(render(recipe.hint(), values)), Set.of(answer), explanation);
                    bank.add(new Draft(id, profileKey + ":" + recipe.id(), recipe.reasoning(), exercise,
                            recipe.answer().startsWith("=") ? substitute(recipe.answer().substring(1), values) : null));
                    shapes.merge(shape, 1, Integer::sum);
                }
            }
        }
        return List.copyOf(bank);
    }

    private String substitute(String expression, Map<String, BankNumber> values) {
        var matcher = Pattern.compile("[a-zA-Z][a-zA-Z0-9]*").matcher(expression);
        return matcher.replaceAll(m -> "(" + Objects.requireNonNull(values.get(m.group())) + ")");
    }
    private String render(String template, Map<String, BankNumber> values) {
        return SLOT.matcher(template).replaceAll(m -> java.util.regex.Matcher.quoteReplacement(BankNumber.evaluate(m.group(1), values).toString()));
    }

    private String variedInstruction(String reasoning, int variant) {
        List<String> choices = switch (reasoning) {
            case "CALCULATE" -> List.of(
                    "Oblicz dokładnie i wpisz wynik.",
                    "Wyznacz wartość, zapisując potrzebne działanie.",
                    "Wykonaj obliczenia i sprawdź otrzymany wynik.",
                    "Policz uważnie. Zwróć uwagę na kolejność działań."
            );
            case "INVERSE" -> List.of(
                    "Pracuj od wyniku do brakującej wartości.",
                    "Znajdź brakującą liczbę za pomocą działania odwrotnego.",
                    "Ustal niewiadomą i sprawdź ją w treści zadania.",
                    "Odtwórz brakującą wartość krok po kroku."
            );
            case "ERROR" -> List.of(
                    "Sprawdź rozumowanie i wskaż poprawną odpowiedź.",
                    "Znajdź błąd, a następnie podaj prawidłowy wynik.",
                    "Oceń rozwiązanie. Popraw krok, w którym pojawił się błąd.",
                    "Zdecyduj, czy rozwiązanie jest poprawne, i uzasadnij wybór."
            );
            case "MODEL" -> List.of(
                    "Zapisz sytuację matematycznie i oblicz wynik.",
                    "Dobierz działanie do treści, a potem odpowiedz na pytanie.",
                    "Utwórz model zadania i wykorzystaj go w obliczeniach.",
                    "Przełóż opis na działanie lub równanie i rozwiąż je."
            );
            case "MULTISTEP" -> List.of(
                    "Zaplanuj kolejne kroki i rozwiąż zadanie.",
                    "Podziel rozwiązanie na etapy. Zapisz wynik końcowy.",
                    "Wykonaj działania w logicznej kolejności.",
                    "Rozwiąż zadanie etapami i sprawdź, czy wynik pasuje do treści."
            );
            case "COMPARE" -> List.of(
                    "Porównaj dane i wybierz właściwą odpowiedź.",
                    "Ustal relację między wielkościami.",
                    "Wskaż większą, mniejszą albo równą wartość.",
                    "Porównaj obie wartości, korzystając z jednej wspólnej postaci."
            );
            case "UNITS" -> List.of(
                    "Oblicz i zapisz odpowiedź z właściwą jednostką.",
                    "Najpierw sprowadź jednostki do wspólnej postaci, a potem wykonaj obliczenia.",
                    "Zwróć uwagę na jednostki i podaj pełną odpowiedź.",
                    "Przelicz potrzebne jednostki przed rozwiązaniem zadania."
            );
            case "CLASSIFY" -> List.of(
                    "Rozpoznaj własność i przyporządkuj poprawną odpowiedź.",
                    "Zaklasyfikuj obiekt na podstawie podanych cech.",
                    "Wybierz kategorię, która spełnia wszystkie warunki.",
                    "Sprawdź cechy po kolei i wskaż właściwą klasę."
            );
            case "DATA" -> List.of(
                    "Odczytaj potrzebne dane i odpowiedz na pytanie.",
                    "Wybierz informacje potrzebne do obliczenia wyniku.",
                    "Przeanalizuj dane, a następnie wyciągnij wniosek.",
                    "Uporządkuj podane informacje i wykonaj obliczenia."
            );
            case "CONSTRAINT" -> List.of(
                    "Uwzględnij wszystkie warunki i znajdź rozwiązanie.",
                    "Sprawdź, która odpowiedź spełnia każdy podany warunek.",
                    "Odrzuć wartości niespełniające ograniczeń.",
                    "Połącz podane warunki i wyznacz dopuszczalny wynik."
            );
            case "ORDER" -> List.of(
                    "Ułóż wartości we właściwej kolejności.",
                    "Uporządkuj dane od najmniejszej wartości do największej.",
                    "Porównaj elementy i zapisz poprawną kolejność.",
                    "Znajdź regułę porządkującą i zastosuj ją do wszystkich danych."
            );
            default -> List.of("Przeczytaj uważnie treść i podaj odpowiedź.");
        };
        return choices.get(Math.floorMod(variant, choices.size()));
    }

    private String finishExplanation(String explanation, String answer, int variant) {
        String base = sentence(explanation);
        String closing = switch (Math.floorMod(variant, 6)) {
            case 0 -> "Odpowiedź: " + answer + ".";
            case 1 -> "Zatem poprawny wynik to " + answer + ".";
            case 2 -> "Po sprawdzeniu otrzymujemy " + answer + ".";
            case 3 -> "Wynik końcowy: " + answer + ".";
            case 4 -> "Ostatecznie otrzymujemy " + answer + ".";
            default -> "Poprawna odpowiedź to " + answer + ".";
        };
        return base + " " + closing;
    }

    private String sentence(String value) {
        String clean = cleanText(value);
        if (clean.isEmpty() || ".!?".indexOf(clean.charAt(clean.length() - 1)) >= 0) return clean;
        return clean + ".";
    }

    private String cleanText(String value) {
        return value.replaceAll("[\\t\\r\\n]+", " ")
                .replaceAll(" {2,}", " ")
                .replace("Ile metra zostało?", "Ile metrów zostało?")
                .trim();
    }
    record Catalog(Map<String, List<String>> lessons, Map<String, Profile> profiles) {}
    record Profile(Map<String, String> variables, List<Recipe> recipes) {}
    record Recipe(String id, String reasoning, String difficulty, String instruction, String question, String answer, String hint, String explanation) {}
    record Draft(String id, String family, String reasoning, PracticeExerciseFactory.GeneratedExercise exercise, String calculation) {}
}
