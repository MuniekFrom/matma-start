package pl.matematykapodstawowka.curriculum;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import pl.matematykapodstawowka.curriculum.persistence.ExerciseEntity;
import pl.matematykapodstawowka.curriculum.persistence.ExerciseRepository;
import pl.matematykapodstawowka.curriculum.persistence.ExerciseType;
import pl.matematykapodstawowka.curriculum.persistence.LessonEntity;
import pl.matematykapodstawowka.curriculum.persistence.LessonRepository;

import java.util.List;

@Component
@Profile("!e2e")
@Order(4)
public class PracticeExerciseDifficultySeeder implements ApplicationRunner {

    private static final Logger LOGGER = LoggerFactory.getLogger(PracticeExerciseDifficultySeeder.class);

    private final LessonRepository lessonRepository;
    private final ExerciseRepository exerciseRepository;

    public PracticeExerciseDifficultySeeder(
            LessonRepository lessonRepository,
            ExerciseRepository exerciseRepository
    ) {
        this.lessonRepository = lessonRepository;
        this.exerciseRepository = exerciseRepository;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        int updatedExercises = 0;

        for (LessonEntity lesson : lessonRepository.findAll()) {
            List<ExerciseEntity> exercises = exerciseRepository
                    .findByLesson_IdAndExerciseTypeOrderBySortOrderAsc(lesson.getId(), ExerciseType.PRACTICE);

            for (int index = 0; index < exercises.size(); index++) {
                ExerciseEntity exercise = exercises.get(index);
                if (exercise.isAdminManaged() || exercise.getStructureFamily() != null) {
                    continue;
                }
                String expectedDifficulty = difficultyFor(index, exercises.size());
                if (!expectedDifficulty.equals(exercise.getDifficulty())) {
                    exercise.changeDifficulty(expectedDifficulty);
                    updatedExercises++;
                }
            }
        }

        LOGGER.info("Uporządkowano poziomy trudności w banku ćwiczeń: zmieniono {} rekordów.", updatedExercises);
    }

    private String difficultyFor(int index, int exerciseCount) {
        int easyCount = Math.max(1, (int) Math.ceil(exerciseCount * 0.375));
        int mediumCount = Math.max(1, (int) Math.ceil(exerciseCount * 0.375));

        if (index < easyCount) {
            return "EASY";
        }
        if (index < easyCount + mediumCount || exerciseCount < 3) {
            return "MEDIUM";
        }
        return "HARD";
    }
}
