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
                    String explanation = finishExplanation(render(recipe.explanation(), values), answer);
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
            case "CALCULATE" -> List.of("Oblicz wynik.", "Policz i sprawdź wynik.", "Wykonaj obliczenia.", "Policz krok po kroku.");
            case "INVERSE" -> List.of("Znajdź brakującą liczbę.", "Zacznij od wyniku.", "Spróbuj odwrócić działanie.", "Sprawdź, czy liczba pasuje do zadania.");
            case "ERROR" -> List.of("Sprawdź rozwiązanie.", "Poszukaj błędu.", "Porównaj zapis ze swoim wynikiem.", "Sprawdź każdy krok.");
            case "MODEL" -> List.of("Dobierz działanie do opisu.", "Pomyśl, jak to obliczyć.", "Możesz pomóc sobie rysunkiem.", "Ustal, co trzeba policzyć.");
            case "MULTISTEP" -> List.of("Rozwiąż zadanie etapami.", "Zacznij od pierwszego kroku.", "Ustal kolejność działań.", "Zapisz w zeszycie wyniki kolejnych działań.");
            case "COMPARE" -> List.of("Porównaj podane wartości.", "Sprawdź, czym różnią się dane.", "Przyjrzyj się liczbom.", "Zastanów się, co porównujesz.");
            case "UNITS" -> List.of("Zwróć uwagę na jednostki.", "Sprawdź, w jakiej jednostce podać wynik.", "Wpisz samą wartość liczbową.", "Pamiętaj o jednostkach podczas obliczeń.");
            case "CLASSIFY" -> List.of("Przypomnij sobie zasadę.", "Przyjrzyj się podanym informacjom.", "Zastanów się, jaka reguła tu pasuje.", "Sprawdź, co wynika z opisu.");
            case "DATA" -> List.of("Odczytaj potrzebne dane.", "Wybierz przydatne informacje.", "Sprawdź, o co chodzi w pytaniu.", "Uporządkuj dane.");
            case "CONSTRAINT" -> List.of("Uwzględnij wszystkie warunki.", "Sprawdź, czy wynik pasuje do opisu.", "Przeczytaj uważnie warunki zadania.", "Sprawdź każdy warunek po kolei.");
            case "ORDER" -> List.of("Sprawdź kolejność.", "Przyjrzyj się kolejnym liczbom.", "Zwróć uwagę na porządek liczb.", "Porównaj sąsiednie liczby.");
            default -> List.of("Przeczytaj zadanie i wpisz odpowiedź.");
        };
        return choices.get(Math.floorMod(variant, choices.size()));
    }

    private String finishExplanation(String explanation, String answer) {
        String base = sentence(explanation);
        // Keep the reduced fraction when the worked example ends with an equivalent unsimplified form.
        if (base.matches("(?s).*(?<![\\d/−-])" + Pattern.quote(answer) + "(?:\\s*(?:[a-zA-Z²³°%]+))?[.!]$")) return base;
        return base + " Odpowiedź: " + answer + ".";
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
