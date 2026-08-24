package pl.matematykapodstawowka.curriculum;

import pl.matematykapodstawowka.curriculum.persistence.ExerciseEntity;
import pl.matematykapodstawowka.curriculum.persistence.ExerciseRepository;
import pl.matematykapodstawowka.curriculum.persistence.ExerciseType;
import pl.matematykapodstawowka.curriculum.persistence.GradeEntity;
import pl.matematykapodstawowka.curriculum.persistence.GradeRepository;
import pl.matematykapodstawowka.curriculum.persistence.LessonEntity;
import pl.matematykapodstawowka.curriculum.persistence.LessonRepository;
import pl.matematykapodstawowka.curriculum.persistence.TopicEntity;
import pl.matematykapodstawowka.curriculum.persistence.TopicRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;
import org.springframework.core.annotation.Order;
import org.springframework.context.annotation.Profile;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

@Component
@Profile("!e2e")
@Order(1)
public class CurriculumDatabaseSeeder implements ApplicationRunner {

    private static final Logger LOGGER = LoggerFactory.getLogger(CurriculumDatabaseSeeder.class);

    private final CurriculumService curriculumService;
    private final GradeRepository gradeRepository;
    private final TopicRepository topicRepository;
    private final LessonRepository lessonRepository;
    private final ExerciseRepository exerciseRepository;

    public CurriculumDatabaseSeeder(
            CurriculumService curriculumService,
            GradeRepository gradeRepository,
            TopicRepository topicRepository,
            LessonRepository lessonRepository,
            ExerciseRepository exerciseRepository
    ) {
        this.curriculumService = curriculumService;
        this.gradeRepository = gradeRepository;
        this.topicRepository = topicRepository;
        this.lessonRepository = lessonRepository;
        this.exerciseRepository = exerciseRepository;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (topicRepository.count() > 0) {
            LOGGER.info("Baza programu nauczania zawiera już dane — pomijam import startowy.");
            return;
        }

        Map<Integer, GradeEntity> grades = gradeRepository.saveAll(
                        IntStream.rangeClosed(1, 8)
                                .mapToObj(number -> new GradeEntity(number, "Klasa " + number))
                                .toList()
                ).stream()
                .collect(Collectors.toMap(GradeEntity::getNumber, Function.identity()));

        List<TopicEntity> topicEntities = new ArrayList<>();
        List<LessonEntity> lessonEntities = new ArrayList<>();
        List<ExerciseEntity> exerciseEntities = new ArrayList<>();
        Map<Integer, Integer> topicPositions = new HashMap<>();

        for (CurriculumService.TopicContent topic : curriculumService.getSeedTopics()) {
            int topicPosition = topicPositions.merge(topic.gradeNumber(), 1, Integer::sum);
            TopicEntity topicEntity = new TopicEntity(
                    topic.id(),
                    grades.get(topic.gradeNumber()),
                    topicPosition,
                    topic.title(),
                    topic.description()
            );
            topicEntities.add(topicEntity);

            List<LessonEntity> topicLessons = new ArrayList<>();

            for (int lessonIndex = 0; lessonIndex < topic.lessons().size(); lessonIndex++) {
                CurriculumService.LessonContent lesson = topic.lessons().get(lessonIndex);
                LessonEntity lessonEntity = new LessonEntity(
                        lesson.id(),
                        topicEntity,
                        lessonIndex + 1,
                        lesson.title(),
                        lesson.introduction(),
                        lesson.steps(),
                        lesson.examples()
                );
                lessonEntities.add(lessonEntity);
                topicLessons.add(lessonEntity);
            }

            for (int exerciseIndex = 0; exerciseIndex < topic.exercises().size(); exerciseIndex++) {
                CurriculumService.ExerciseContent exercise = topic.exercises().get(exerciseIndex);
                int lessonIndex = Math.min(
                        exerciseIndex * topicLessons.size() / topic.exercises().size(),
                        topicLessons.size() - 1
                );
                exerciseEntities.add(new ExerciseEntity(
                        exercise.id(),
                        topicEntity,
                        topicLessons.get(lessonIndex),
                        exerciseIndex + 1,
                        ExerciseType.TEST,
                        exercise.instruction(),
                        exercise.question(),
                        exercise.difficulty(),
                        exercise.hint(),
                        exercise.acceptedAnswers(),
                        exercise.explanation()
                ));
                exerciseEntities.add(new ExerciseEntity(
                        "practice-" + exercise.id(),
                        topicEntity,
                        topicLessons.get(lessonIndex),
                        exerciseIndex + 1,
                        ExerciseType.PRACTICE,
                        exercise.instruction(),
                        exercise.question(),
                        exercise.difficulty(),
                        exercise.hint(),
                        exercise.acceptedAnswers(),
                        exercise.explanation()
                ));
            }
        }

        topicRepository.saveAll(topicEntities);
        lessonRepository.saveAll(lessonEntities);
        exerciseRepository.saveAll(exerciseEntities);

        LOGGER.info(
                "Zaimportowano program klas 1–8: {} działów, {} lekcji i {} zadań.",
                topicEntities.size(), lessonEntities.size(), exerciseEntities.size()
        );
    }
}
