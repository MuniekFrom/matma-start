package pl.matematykapodstawowka.mathhelp;

import org.junit.jupiter.api.Test;
import pl.matematykapodstawowka.curriculum.persistence.ExerciseEntity;
import pl.matematykapodstawowka.curriculum.persistence.ExerciseRepository;
import pl.matematykapodstawowka.curriculum.persistence.TopicEntity;

import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class CurriculumExerciseMatcherTest {

    @Test
    void usesPublishedExerciseWithVerifiedExplanation() {
        ExerciseRepository repository = mock(ExerciseRepository.class);
        ExerciseEntity exercise = mock(ExerciseEntity.class);
        TopicEntity topic = mock(TopicEntity.class);
        when(repository.findAll()).thenReturn(List.of(exercise));
        when(exercise.isPublished()).thenReturn(true);
        when(exercise.getQuestion()).thenReturn("Zapisz liczbę 14 znakami rzymskimi.");
        when(exercise.getAcceptedAnswers()).thenReturn(Set.of("xiv"));
        when(exercise.getHint()).thenReturn("10 to X, a 4 to IV.");
        when(exercise.getExplanation()).thenReturn("14 zapisujemy jako XIV.");
        when(exercise.getTopic()).thenReturn(topic);
        when(topic.getTitle()).thenReturn("Systemy zapisywania liczb");
        when(topic.getGradeNumber()).thenReturn(4);

        CurriculumExerciseMatcher matcher = new CurriculumExerciseMatcher(repository);
        MathHelpSolution result = matcher.findVerifiedSolution(
                "Rozwiąż zadanie: Zapisz liczbę 14 znakami rzymskimi."
        ).orElseThrow();

        assertThat(result.supported()).isTrue();
        assertThat(result.answer()).isEqualTo("xiv");
        assertThat(result.steps()).contains("14 zapisujemy jako XIV.");
        assertThat(result.title()).isEqualTo("Systemy zapisywania liczb");
    }

    @Test
    void ignoresUnpublishedAndUnrelatedExercises() {
        ExerciseRepository repository = mock(ExerciseRepository.class);
        ExerciseEntity exercise = mock(ExerciseEntity.class);
        when(repository.findAll()).thenReturn(List.of(exercise));
        when(exercise.isPublished()).thenReturn(false);

        CurriculumExerciseMatcher matcher = new CurriculumExerciseMatcher(repository);

        assertThat(matcher.findVerifiedSolution("Inne zadanie")).isEmpty();
    }
}
