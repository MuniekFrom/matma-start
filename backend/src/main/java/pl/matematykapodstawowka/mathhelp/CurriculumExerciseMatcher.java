package pl.matematykapodstawowka.mathhelp;

import org.springframework.stereotype.Component;
import pl.matematykapodstawowka.curriculum.persistence.ExerciseEntity;
import pl.matematykapodstawowka.curriculum.persistence.ExerciseRepository;

import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

@Component
public class CurriculumExerciseMatcher {
    private final ExerciseRepository exerciseRepository;

    public CurriculumExerciseMatcher(ExerciseRepository exerciseRepository) {
        this.exerciseRepository = exerciseRepository;
    }

    public Optional<MathHelpSolution> findVerifiedSolution(String rawQuestion) {
        String question = normalize(rawQuestion);
        if (question.length() < 8) return Optional.empty();

        return exerciseRepository.findAll().stream()
                .filter(ExerciseEntity::isPublished)
                .map(exercise -> new Candidate(exercise, normalize(exercise.getQuestion())))
                .filter(candidate -> candidate.normalizedQuestion().length() >= 8)
                .filter(candidate -> question.equals(candidate.normalizedQuestion()))
                .max(Comparator.comparingInt(candidate -> candidate.normalizedQuestion().length()))
                .map(Candidate::exercise)
                .map(this::toSolution);
    }

    private MathHelpSolution toSolution(ExerciseEntity exercise) {
        String answer = exercise.getAcceptedAnswers().stream()
                .filter(value -> value != null && !value.isBlank())
                .min(Comparator.comparingInt(String::length))
                .orElse("");
        String topicTitle = exercise.getTopic().getTitle();
        int grade = exercise.getTopic().getGradeNumber();
        return new MathHelpSolution(
                "PROGRAM KLASY " + grade,
                topicTitle,
                List.of(
                        "Rozpoznaję to zadanie w sprawdzonym programie MatmaStart dla klasy " + grade + ".",
                        "Podpowiedź: " + exercise.getHint(),
                        exercise.getExplanation()
                ),
                answer,
                "Rozwiąż ponownie podobne ćwiczenie z działu „" + topicTitle + "”.",
                true
        );
    }

    private static String normalize(String value) {
        return value.toLowerCase(Locale.ROOT)
                .replaceFirst("(?iu)^\\s*rozwiąż zadanie\\s*:\\s*", "")
                .replace('×', '·')
                .replace('*', '·')
                .replace('÷', ':')
                .replace('/', ':')
                .replace('−', '-')
                .replace(',', '.')
                .replaceAll("\\s+", "")
                .replaceAll("[.!?]+$", "");
    }

    private record Candidate(ExerciseEntity exercise, String normalizedQuestion) {}
}
