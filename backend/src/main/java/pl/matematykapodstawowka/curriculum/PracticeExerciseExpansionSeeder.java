package pl.matematykapodstawowka.curriculum;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import pl.matematykapodstawowka.curriculum.persistence.*;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

@Component
@Profile("!e2e")
@Order(2)
public class PracticeExerciseExpansionSeeder implements ApplicationRunner {
    private static final Logger LOGGER = LoggerFactory.getLogger(PracticeExerciseExpansionSeeder.class);
    private final DiverseExerciseFactory exerciseFactory;
    private final TopicRepository topicRepository;
    private final LessonRepository lessonRepository;
    private final ExerciseRepository exerciseRepository;

    public PracticeExerciseExpansionSeeder(DiverseExerciseFactory exerciseFactory, TopicRepository topicRepository,
            LessonRepository lessonRepository, ExerciseRepository exerciseRepository) {
        this.exerciseFactory = exerciseFactory;
        this.topicRepository = topicRepository;
        this.lessonRepository = lessonRepository;
        this.exerciseRepository = exerciseRepository;
    }

    @Override @Transactional
    public void run(ApplicationArguments args) {
        Map<String, TopicEntity> topics = topicRepository.findAll().stream().collect(Collectors.toMap(TopicEntity::getId, Function.identity()));
        Map<Integer, Integer> byGrade = new TreeMap<>();
        int added = 0;
        int refreshed = 0;
        for (LessonEntity lesson : lessonRepository.findAll()) {
            if (lesson.isAdminManaged() || !exerciseFactory.supportedLessons().contains(lesson.getId())) continue;
            TopicEntity topic = topics.get(lesson.getTopicId());
            if (topic == null) continue;
            List<DiverseExerciseFactory.Draft> bank = exerciseFactory.createBank(lesson);
            // An incomplete new catalog must never retire a working legacy bank.
            if (bank.size() < 24) throw new IllegalStateException("Too few authored exercises: " + lesson.getId() + " (" + bank.size() + ")");
            List<ExerciseEntity> existing = exerciseRepository.findByLesson_IdAndExerciseTypeOrderBySortOrderAsc(lesson.getId(), ExerciseType.PRACTICE);
            Set<String> ids = existing.stream().map(ExerciseEntity::getId).collect(Collectors.toSet());
            Map<String, ExerciseEntity> existingById = existing.stream()
                    .collect(Collectors.toMap(ExerciseEntity::getId, Function.identity()));
            Map<String, ExerciseEntity> existingByQuestion = existing.stream()
                    .collect(Collectors.toMap(
                            exercise -> ExerciseSimilarity.exact(exercise.getQuestion()),
                            Function.identity(),
                            (first, ignored) -> first
                    ));
            int order = existing.stream().mapToInt(ExerciseEntity::getSortOrder).max().orElse(0) + 1;
            List<ExerciseEntity> additions = new ArrayList<>();
            for (var draft : bank) {
                if (ids.contains(draft.id())) {
                    ExerciseEntity current = existingById.get(draft.id());
                    var generated = draft.exercise();
                    if (current != null && current.refreshGeneratedContent(
                            generated.instruction(), generated.question(), generated.difficulty(), generated.hint(),
                            generated.acceptedAnswers(), generated.explanation(), draft.family(), draft.reasoning())) {
                        refreshed++;
                    }
                    continue;
                }
                String normalizedQuestion = ExerciseSimilarity.exact(draft.exercise().question());
                ExerciseEntity matching = existingByQuestion.get(normalizedQuestion);
                if (matching != null && !matching.getId().startsWith("practice-auto-")) {
                    if (!matching.isAdminManaged()) {
                        var generated = draft.exercise();
                        if (matching.refreshGeneratedContent(
                                generated.instruction(), generated.question(), generated.difficulty(), generated.hint(),
                                generated.acceptedAnswers(), generated.explanation(), draft.family(), draft.reasoning())) {
                            refreshed++;
                        }
                    }
                    continue;
                }
                var generated = draft.exercise();
                ExerciseEntity entity = new ExerciseEntity(draft.id(), topic, lesson, order++, ExerciseType.PRACTICE,
                        generated.instruction(), generated.question(), generated.difficulty(), generated.hint(), generated.acceptedAnswers(), generated.explanation());
                entity.describeGeneratedStructure(draft.family(), draft.reasoning());
                additions.add(entity);
                existingByQuestion.put(normalizedQuestion, entity);
            }
            exerciseRepository.saveAll(additions);
            long ready = existing.stream().filter(e -> e.getStructureFamily() != null && e.isPublished()).count() + additions.size();
            if (ready >= 24) existing.forEach(ExerciseEntity::retireLegacyGeneratedExercise);
            added += additions.size();
            byGrade.merge(topic.getGradeNumber(), additions.size(), Integer::sum);
        }
        LOGGER.info("Bank ćwiczeń v2: dodano {} i odświeżono {} zadań, według klas: {}. Zachowano historię i treści administratora.",
                added, refreshed, byGrade);
    }
}
