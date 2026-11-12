package pl.matematykapodstawowka.curriculum;

import org.junit.jupiter.api.Test;
import pl.matematykapodstawowka.curriculum.persistence.GradeEntity;
import pl.matematykapodstawowka.curriculum.persistence.ExerciseEntity;
import pl.matematykapodstawowka.curriculum.persistence.ExerciseQualityStatus;
import pl.matematykapodstawowka.curriculum.persistence.ExerciseType;
import pl.matematykapodstawowka.curriculum.persistence.LessonEntity;
import pl.matematykapodstawowka.curriculum.persistence.TopicEntity;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PracticeExerciseFactoryTest {
    private final PracticeExerciseFactory factory = new PracticeExerciseFactory();
    private final GradeEntity grade = new GradeEntity(4, "Klasa 4");
    private final TopicEntity topic = new TopicEntity("g4-fractions", grade, 1, "Ułamki", "Ułamki");

    @Test
    void mixedNumberExerciseAcceptsTheRequestedMixedNumber() {
        LessonEntity lesson = lesson("l4-ulamki-mieszane", "Liczby mieszane i ułamki niewłaściwe");
        for (int variant = 0; variant < 16; variant++) {
            var exercise = factory.create(topic, lesson, variant);
            assertTrue(exercise.acceptedAnswers().stream().allMatch(answer -> answer.matches("\\d+ \\d+/\\d+")),
                    () -> "Odpowiedź powinna być liczbą mieszaną: " + exercise.acceptedAnswers());
            assertTrue(exercise.acceptedAnswers().stream().allMatch(exercise.explanation()::contains));
            assertTrue(exercise.acceptedAnswers().stream().noneMatch(exercise.question()::contains));
        }
    }

    @Test
    void fractionalLengthQuestionUsesCorrectPolishInflection() {
        LessonEntity lesson = lesson("l4-dodawanie-odejmowanie-ulamkow", "Dodawanie i odejmowanie ułamków");
        var exercise = factory.create(topic, lesson, 3);
        assertTrue(exercise.question().contains("Ile metrów zostało?"));
        assertFalse(exercise.question().contains("Ile metra"));
    }

    @Test
    void refreshesExistingGeneratedCopyWithoutChangingItsIdentity() {
        LessonEntity lesson = lesson("l4-refresh", "Odświeżanie zadań");
        ExerciseEntity exercise = exercise(lesson);

        assertTrue(exercise.refreshGeneratedContent(
                "Oblicz uważnie.", "Ile to 7 + 5?", "MEDIUM", "Dodaj składniki.", Set.of("12"),
                "Siedem dodać pięć daje 12.", "addition:context", "CALCULATE"));
        assertEquals("practice-auto-stable", exercise.getId());
        assertEquals("Oblicz uważnie.", exercise.getInstruction());
        assertEquals(Set.of("12"), exercise.getAcceptedAnswers());
        assertFalse(exercise.refreshGeneratedContent(
                "Oblicz uważnie.", "Ile to 7 + 5?", "MEDIUM", "Dodaj składniki.", Set.of("12"),
                "Siedem dodać pięć daje 12.", "addition:context", "CALCULATE"));
    }

    @Test
    void neverOverwritesAdministratorExercise() {
        LessonEntity lesson = lesson("l4-admin", "Zadanie administratora");
        ExerciseEntity exercise = exercise(lesson);
        exercise.updateContent(ExerciseType.PRACTICE, "Własna instrukcja.", "Własne pytanie?", "HARD",
                "Własna podpowiedź.", Set.of("42"), "Własne rozwiązanie.", ExerciseQualityStatus.PUBLISHED);

        assertFalse(exercise.refreshGeneratedContent(
                "Nowa instrukcja.", "Nowe pytanie?", "EASY", "Nowa podpowiedź.", Set.of("1"),
                "Nowe rozwiązanie.", "generated", "CALCULATE"));
        assertEquals("Własna instrukcja.", exercise.getInstruction());
        assertEquals(Set.of("42"), exercise.getAcceptedAnswers());
    }

    private ExerciseEntity exercise(LessonEntity lesson) {
        return new ExerciseEntity("practice-auto-stable", topic, lesson, 1, ExerciseType.PRACTICE,
                "Stara instrukcja.", "Ile to 2 + 2?", "EASY", "Stara podpowiedź.", Set.of("4"),
                "Stare rozwiązanie.");
    }

    private LessonEntity lesson(String id, String title) {
        return new LessonEntity(id, topic, 1, title, "Opis", List.of("Krok"), List.of("Przykład"));
    }
}
