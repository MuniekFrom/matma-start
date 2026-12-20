package pl.matematykapodstawowka.curriculum;

import org.junit.jupiter.api.Test;
import pl.matematykapodstawowka.curriculum.persistence.GradeEntity;
import pl.matematykapodstawowka.curriculum.persistence.LessonEntity;
import pl.matematykapodstawowka.curriculum.persistence.TopicEntity;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DiverseExerciseFactoryTest {

    private final DiverseExerciseFactory factory = new DiverseExerciseFactory();

    @Test
    void buildsLargeStructurallyDiverseAndCorrectBankForEveryCurriculumLesson() {
        assertEquals(294, factory.supportedLessons().size(), "Katalog powinien jawnie obejmować każdą lekcję klas 1–8");
        GradeEntity grade = new GradeEntity(1, "Klasa 1");
        TopicEntity topic = new TopicEntity("test-topic", grade, 1, "Test", "Test");

        for (String lessonId : factory.supportedLessons().stream().sorted().toList()) {
            LessonEntity lesson = new LessonEntity(lessonId, topic, 1, lessonId, "Test", List.of("Krok"), List.of("Przykład"));
            List<DiverseExerciseFactory.Draft> bank = factory.createBank(lesson);

            assertTrue(bank.size() >= 40, () -> "Za mały bank dla " + lessonId + ": " + bank.size());
            assertEquals(bank.size(), bank.stream()
                    .map(draft -> ExerciseSimilarity.exact(draft.exercise().question()))
                    .distinct().count(), () -> "Powtórzone pytanie dla " + lessonId);
            assertEquals(8, bank.stream().map(DiverseExerciseFactory.Draft::family).distinct().count(),
                    () -> "Każda lekcja powinna mieć osiem konstrukcji: " + lessonId);
            assertTrue(bank.stream().map(DiverseExerciseFactory.Draft::reasoning).distinct().count() >= 6,
                    () -> "Za mało sposobów rozumowania dla " + lessonId);
            assertTrue(bank.stream().map(draft -> draft.exercise().instruction()).distinct().count() >= 20,
                    () -> "Polecenia są zbyt powtarzalne dla " + lessonId);
            assertEquals(Set.of("EASY", "MEDIUM", "HARD"), bank.stream()
                    .map(draft -> draft.exercise().difficulty()).collect(Collectors.toSet()),
                    () -> "Brak pełnego zakresu trudności dla " + lessonId);

            Map<String, List<DiverseExerciseFactory.Draft>> families = bank.stream()
                    .collect(Collectors.groupingBy(DiverseExerciseFactory.Draft::family));
            assertTrue(families.values().stream().allMatch(variants -> variants.size() == DiverseExerciseFactory.VARIANTS_PER_RECIPE),
                    () -> "Każda konstrukcja powinna mieć sześć wariantów dla " + lessonId);
            assertTrue(families.values().stream().allMatch(variants ->
                            variants.stream().allMatch(candidate -> ExerciseSimilarity.similar(
                                    variants.getFirst().exercise().question(), candidate.exercise().question()))),
                    () -> "Warianty tej samej konstrukcji powinny być rozpoznawane jako podobne dla " + lessonId);

            for (DiverseExerciseFactory.Draft draft : bank) {
                assertNotNull(draft.calculation(), () -> "Odpowiedź bez sprawdzalnego działania: " + draft.id());
                String calculated = BankNumber.evaluate(draft.calculation(), Map.of()).toString();
                assertEquals(Set.of(calculated), draft.exercise().acceptedAnswers(),
                        () -> "Błędna odpowiedź w " + draft.id() + ": " + draft.calculation());
                var exercise = draft.exercise();
                assertFalse(exercise.instruction().equals("Przeczytaj pytanie i wpisz odpowiedź."),
                        () -> "Ogólne, powtarzalne polecenie w " + draft.id());
                for (String text : List.of(exercise.instruction(), exercise.question(), exercise.hint(), exercise.explanation())) {
                    assertEquals(text.trim(), text, () -> "Zbędne odstępy w " + draft.id());
                    assertFalse(text.matches(".*\\s{2,}.*"), () -> "Podwójna spacja w " + draft.id());
                    assertFalse(text.matches(".*[.!?]{2,}.*"), () -> "Podwójna interpunkcja w " + draft.id());
                    assertFalse(text.matches("(?s).*\\b[234] (?:dziesiątek|setek|tysięcy)\\b.*"),
                            () -> "Niepoprawna odmiana liczebnika w " + draft.id() + ": " + text);
                    assertFalse(text.matches("(?s).*\\b[234] pełnych\\b.*"),
                            () -> "Niepoprawna odmiana przymiotnika w " + draft.id() + ": " + text);
                    assertFalse(text.matches("(?s).*\\b[234] uczniów (?:podało|zamieniło)\\b.*"),
                            () -> "Niepoprawna odmiana podmiotu w " + draft.id() + ": " + text);
                    assertFalse(text.matches("(?s).*\\b(?:5|6|7|8|9|10) (?:godziny|tygodnie|rzędy|kąty|paczki|sztuki|osoby)\\b.*"),
                            () -> "Niepoprawna odmiana rzeczownika w " + draft.id() + ": " + text);
                    assertFalse(text.contains("Ile minut mają") || text.contains("Ile dni mają"),
                            () -> "Nienaturalna konstrukcja pytania w " + draft.id() + ": " + text);
                    assertTrue(text.matches("(?s).*[.!?]$"), () -> "Brak końca zdania w " + draft.id() + ": " + text);
                }
                assertTrue(exercise.acceptedAnswers().stream().allMatch(exercise.explanation()::contains),
                        () -> "Wyjaśnienie nie zawiera odpowiedzi w " + draft.id());
            }
        }
    }
}
