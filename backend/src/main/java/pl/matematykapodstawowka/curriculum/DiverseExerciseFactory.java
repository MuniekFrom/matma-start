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
                    String question = render(recipe.question(), values);
                    String normalized = ExerciseSimilarity.exact(question);
                    String shape = ExerciseSimilarity.structure(question);
                    if (!questions.add(normalized) || shapes.getOrDefault(shape, 0) >= VARIANTS_PER_RECIPE) continue;
                    String answer = recipe.answer().startsWith("=")
                            ? BankNumber.evaluate(recipe.answer().substring(1), values).toString() : render(recipe.answer(), values);
                    String explanation = render(recipe.explanation(), values) + " Odpowiedź: " + answer + ".";
                    String id = ID_PREFIX + lesson.getId() + "-" + profileKey + "-" + recipe.id() + "-" + variant;
                    if (id.length() > 100) throw new IllegalStateException("Exercise id too long: " + id);
                    var exercise = new PracticeExerciseFactory.GeneratedExercise(
                            recipe.instruction(), question, recipe.difficulty(), render(recipe.hint(), values), Set.of(answer), explanation);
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
    record Catalog(Map<String, List<String>> lessons, Map<String, Profile> profiles) {}
    record Profile(Map<String, String> variables, List<Recipe> recipes) {}
    record Recipe(String id, String reasoning, String difficulty, String instruction, String question, String answer, String hint, String explanation) {}
    record Draft(String id, String family, String reasoning, PracticeExerciseFactory.GeneratedExercise exercise, String calculation) {}
}
