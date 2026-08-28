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
import pl.matematykapodstawowka.curriculum.persistence.TopicEntity;
import pl.matematykapodstawowka.curriculum.persistence.TopicRepository;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

@Component
@Profile("!e2e")
@Order(2)
public class PracticeExerciseExpansionSeeder implements ApplicationRunner {

    static final int TARGET_EXERCISES_PER_LESSON = 40;
    private static final Logger LOGGER = LoggerFactory.getLogger(PracticeExerciseExpansionSeeder.class);

    private final PracticeExerciseFactory exerciseFactory;
    private final TopicRepository topicRepository;
    private final LessonRepository lessonRepository;
    private final ExerciseRepository exerciseRepository;

    public PracticeExerciseExpansionSeeder(
            PracticeExerciseFactory exerciseFactory,
            TopicRepository topicRepository,
            LessonRepository lessonRepository,
            ExerciseRepository exerciseRepository
    ) {
        this.exerciseFactory = exerciseFactory;
        this.topicRepository = topicRepository;
        this.lessonRepository = lessonRepository;
        this.exerciseRepository = exerciseRepository;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        Map<String, TopicEntity> topics = topicRepository.findAll().stream()
                .collect(Collectors.toMap(TopicEntity::getId, Function.identity()));
        List<ExerciseEntity> generatedExercises = new ArrayList<>();
        Map<Integer, Integer> additionsByGrade = new HashMap<>();

        for (LessonEntity lesson : lessonRepository.findAll()) {
            if (lesson.isAdminManaged()) {
                continue;
            }
            TopicEntity topic = topics.get(lesson.getTopicId());
            if (topic == null) {
                continue;
            }

            List<ExerciseEntity> existing = exerciseRepository
                    .findByLesson_IdAndExerciseTypeOrderBySortOrderAsc(lesson.getId(), ExerciseType.PRACTICE);
            if (existing.size() >= TARGET_EXERCISES_PER_LESSON) {
                continue;
            }

            Set<String> questions = existing.stream()
                    .map(ExerciseEntity::getQuestion)
                    .map(this::normalize)
                    .collect(Collectors.toCollection(HashSet::new));
            int nextSortOrder = existing.stream()
                    .mapToInt(ExerciseEntity::getSortOrder)
                    .max()
                    .orElse(0) + 1;
            int attempt = 0;

            while (existing.size() + generatedExercisesForLesson(generatedExercises, lesson.getId())
                    < TARGET_EXERCISES_PER_LESSON && attempt < 2_000) {
                PracticeExerciseFactory.GeneratedExercise generated = exerciseFactory.create(topic, lesson, attempt);
                String normalizedQuestion = normalize(generated.question());
                String exerciseId = "practice-auto-" + lesson.getId() + "-" + String.format(Locale.ROOT, "%03d", attempt + 1);
                attempt++;

                if (!questions.add(normalizedQuestion) || exerciseRepository.existsById(exerciseId)) {
                    continue;
                }

                generatedExercises.add(new ExerciseEntity(
                        exerciseId,
                        topic,
                        lesson,
                        nextSortOrder++,
                        ExerciseType.PRACTICE,
                        generated.instruction(),
                        generated.question(),
                        generated.difficulty(),
                        generated.hint(),
                        generated.acceptedAnswers(),
                        generated.explanation()
                ));
                additionsByGrade.merge(topic.getGradeNumber(), 1, Integer::sum);
            }
        }

        if (!generatedExercises.isEmpty()) {
            exerciseRepository.saveAll(generatedExercises);
        }

        LOGGER.info(
                "Rozbudowano bank ćwiczeń: dodano {} unikalnych zadań. Nowe zadania według klas: {}.",
                generatedExercises.size(), additionsByGrade
        );
    }

    private long generatedExercisesForLesson(List<ExerciseEntity> generatedExercises, String lessonId) {
        return generatedExercises.stream()
                .filter(exercise -> lessonId.equals(exercise.getLessonId()))
                .count();
    }

    private String normalize(String text) {
        return text.toLowerCase(Locale.ROOT)
                .replaceAll("\\s+", " ")
                .trim();
    }
}
