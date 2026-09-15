package pl.matematykapodstawowka.e2e;

import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;
import pl.matematykapodstawowka.curriculum.persistence.ExerciseEntity;
import pl.matematykapodstawowka.curriculum.persistence.ExerciseRepository;
import pl.matematykapodstawowka.curriculum.persistence.ExerciseType;
import pl.matematykapodstawowka.curriculum.persistence.LessonRepository;
import pl.matematykapodstawowka.curriculum.persistence.TopicRepository;

import java.util.Comparator;
import java.util.List;

@RestController
@Profile("e2e")
@RequestMapping("/api/e2e")
public class E2eScenarioController {

    private final TopicRepository topicRepository;
    private final LessonRepository lessonRepository;
    private final ExerciseRepository exerciseRepository;

    public E2eScenarioController(
            TopicRepository topicRepository,
            LessonRepository lessonRepository,
            ExerciseRepository exerciseRepository
    ) {
        this.topicRepository = topicRepository;
        this.lessonRepository = lessonRepository;
        this.exerciseRepository = exerciseRepository;
    }

    @GetMapping("/scenario")
    @Transactional(readOnly = true)
    public E2eScenario scenario() {
        for (var topic : topicRepository.findByGrade_NumberOrderBySortOrderAsc(4)) {
            List<ExerciseEntity> tests = published(
                    exerciseRepository.findByTopic_IdAndExerciseTypeOrderBySortOrderAsc(
                            topic.getId(), ExerciseType.TEST
                    )
            );
            if (tests.isEmpty()) continue;

            for (var lesson : lessonRepository.findByTopic_IdOrderBySortOrderAsc(topic.getId())) {
                List<ExerciseEntity> practices = published(
                        exerciseRepository.findByLesson_IdAndExerciseTypeOrderBySortOrderAsc(
                                lesson.getId(), ExerciseType.PRACTICE
                        )
                );
                if (practices.size() < 2) continue;

                return new E2eScenario(
                        4,
                        topic.getId(),
                        topic.getTitle(),
                        lesson.getId(),
                        lesson.getTitle(),
                        practices.stream().map(this::toExercise).toList(),
                        tests.stream().map(this::toExercise).toList()
                );
            }
        }

        throw new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Brak opublikowanego materiału klasy 4 odpowiedniego do testu E2E."
        );
    }

    // Test-only controller under src/test; never packaged with production code.
    @GetMapping("/exercise/{id}")
    @Transactional(readOnly = true)
    public E2eExercise exercise(@org.springframework.web.bind.annotation.PathVariable String id) {
        return toExercise(exerciseRepository.findById(id).orElseThrow());
    }

    private List<ExerciseEntity> published(List<ExerciseEntity> exercises) {
        return exercises.stream().filter(ExerciseEntity::isPublished).toList();
    }

    private E2eExercise toExercise(ExerciseEntity exercise) {
        boolean fraction = exercise.getAcceptedAnswers().stream().anyMatch(answer -> answer.contains("/"));
        String answer = exercise.getAcceptedAnswers().stream()
                .filter(candidate -> !fraction || candidate.contains("/"))
                .sorted(Comparator.comparingInt(String::length).thenComparing(String::compareTo))
                .findFirst()
                .orElseThrow(() -> new IllegalStateException(
                        "Zadanie " + exercise.getId() + " nie ma odpowiedzi do testu E2E."
                ));
        return new E2eExercise(
                exercise.getId(),
                exercise.getQuestion(),
                fraction ? "FRACTION" : "TEXT",
                answer
        );
    }

    public record E2eScenario(
            int gradeNumber,
            String topicId,
            String topicTitle,
            String lessonId,
            String lessonTitle,
            List<E2eExercise> practiceExercises,
            List<E2eExercise> testExercises
    ) {
    }

    public record E2eExercise(String id, String question, String answerType, String answer) {
    }
}
