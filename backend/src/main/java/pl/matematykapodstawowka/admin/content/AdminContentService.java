package pl.matematykapodstawowka.admin.content;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pl.matematykapodstawowka.common.error.ResourceNotFoundException;
import pl.matematykapodstawowka.curriculum.persistence.ExerciseEntity;
import pl.matematykapodstawowka.curriculum.persistence.ExerciseRepository;
import pl.matematykapodstawowka.curriculum.persistence.ExerciseQualityStatus;
import pl.matematykapodstawowka.curriculum.persistence.LessonEnrichmentEntity;
import pl.matematykapodstawowka.curriculum.persistence.LessonEnrichmentRepository;
import pl.matematykapodstawowka.curriculum.persistence.LessonEntity;
import pl.matematykapodstawowka.curriculum.persistence.LessonKeyTerm;
import pl.matematykapodstawowka.curriculum.persistence.LessonRepository;
import pl.matematykapodstawowka.curriculum.persistence.TopicEntity;
import pl.matematykapodstawowka.curriculum.persistence.TopicRepository;

import java.text.Normalizer;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

@Service
public class AdminContentService {

    private final TopicRepository topicRepository;
    private final LessonRepository lessonRepository;
    private final LessonEnrichmentRepository lessonEnrichmentRepository;
    private final ExerciseRepository exerciseRepository;

    public AdminContentService(
            TopicRepository topicRepository,
            LessonRepository lessonRepository,
            LessonEnrichmentRepository lessonEnrichmentRepository,
            ExerciseRepository exerciseRepository
    ) {
        this.topicRepository = topicRepository;
        this.lessonRepository = lessonRepository;
        this.lessonEnrichmentRepository = lessonEnrichmentRepository;
        this.exerciseRepository = exerciseRepository;
    }

    @Transactional(readOnly = true)
    public AdminContentOverviewResponse overview() {
        return new AdminContentOverviewResponse(
                topicRepository.count(),
                lessonRepository.count(),
                exerciseRepository.count(),
                exerciseRepository.countByQualityStatus(ExerciseQualityStatus.DRAFT),
                exerciseRepository.countByQualityStatus(ExerciseQualityStatus.VERIFIED),
                exerciseRepository.countByQualityStatus(ExerciseQualityStatus.PUBLISHED),
                exerciseRepository.countQualityIssues()
        );
    }

    @Transactional(readOnly = true)
    public AdminLessonResponse getLesson(String lessonId) {
        LessonEntity lesson = requireLesson(lessonId);
        LessonEnrichmentEntity enrichment = lessonEnrichmentRepository.findById(lessonId)
                .orElseThrow(() -> new ResourceNotFoundException("Nie znaleziono rozszerzonej treści lekcji: " + lessonId));
        return toLessonResponse(lesson, enrichment);
    }

    @Transactional(readOnly = true)
    public List<AdminExerciseResponse> getExercises(String lessonId) {
        requireLesson(lessonId);
        return exerciseRepository.findByLesson_IdOrderBySortOrderAsc(lessonId).stream()
                .map(this::toExerciseResponse)
                .toList();
    }

    @Transactional
    public AdminLessonResponse createLesson(String topicId, AdminLessonRequest request) {
        TopicEntity topic = topicRepository.findById(topicId)
                .orElseThrow(() -> new ResourceNotFoundException("Nie znaleziono działu: " + topicId));
        List<LessonEntity> topicLessons = lessonRepository.findByTopic_IdOrderBySortOrderAsc(topicId);
        int sortOrder = topicLessons.stream().mapToInt(LessonEntity::getSortOrder).max().orElse(-1) + 1;
        String id = uniqueLessonId(topic.getGradeNumber(), request.title());

        LessonEntity lesson = new LessonEntity(
                id,
                topic,
                sortOrder,
                clean(request.title()),
                clean(request.introduction()),
                cleanList(request.steps()),
                cleanList(request.examples())
        );
        lesson.updateContent(
                clean(request.title()),
                clean(request.introduction()),
                cleanList(request.steps()),
                cleanList(request.examples())
        );
        lesson = lessonRepository.save(lesson);
        LessonEnrichmentEntity enrichment = lessonEnrichmentRepository.save(new LessonEnrichmentEntity(
                id,
                cleanList(request.prerequisites()),
                clean(request.conceptExplanation()),
                keyTerms(request.keyTerms()),
                clean(request.realLifeContext()),
                clean(request.whyItWorks()),
                clean(request.quickCheckQuestion()),
                clean(request.quickCheckAnswer())
        ));
        return toLessonResponse(lesson, enrichment);
    }

    @Transactional
    public AdminLessonResponse updateLesson(String lessonId, AdminLessonRequest request) {
        LessonEntity lesson = requireLesson(lessonId);
        LessonEnrichmentEntity enrichment = lessonEnrichmentRepository.findById(lessonId)
                .orElseGet(() -> new LessonEnrichmentEntity(
                        lessonId, List.of(), "", List.of(), "", "", "", ""
                ));

        lesson.updateContent(
                clean(request.title()),
                clean(request.introduction()),
                cleanList(request.steps()),
                cleanList(request.examples())
        );
        enrichment.updateContent(
                cleanList(request.prerequisites()),
                clean(request.conceptExplanation()),
                keyTerms(request.keyTerms()),
                clean(request.realLifeContext()),
                clean(request.whyItWorks()),
                clean(request.quickCheckQuestion()),
                clean(request.quickCheckAnswer())
        );
        lessonEnrichmentRepository.save(enrichment);
        return toLessonResponse(lesson, enrichment);
    }

    @Transactional
    public AdminExerciseResponse createExercise(String lessonId, AdminExerciseRequest request) {
        LessonEntity lesson = requireLesson(lessonId);
        List<ExerciseEntity> lessonExercises = exerciseRepository.findByLesson_IdOrderBySortOrderAsc(lessonId);
        int sortOrder = lessonExercises.stream().mapToInt(ExerciseEntity::getSortOrder).max().orElse(-1) + 1;
        String id = "e" + lesson.getGradeNumber() + "-cms-" + UUID.randomUUID().toString().replace("-", "").substring(0, 12);

        ExerciseEntity exercise = new ExerciseEntity(
                id,
                lesson.getTopic(),
                lesson,
                sortOrder,
                request.exerciseType(),
                clean(request.instruction()),
                clean(request.question()),
                request.difficulty(),
                clean(request.hint()),
                answers(request.acceptedAnswers()),
                clean(request.explanation())
        );
        exercise.updateContent(
                request.exerciseType(),
                clean(request.instruction()),
                clean(request.question()),
                request.difficulty(),
                clean(request.hint()),
                answers(request.acceptedAnswers()),
                clean(request.explanation()),
                request.qualityStatus()
        );
        return toExerciseResponse(exerciseRepository.save(exercise));
    }

    @Transactional
    public AdminExerciseResponse updateExercise(String exerciseId, AdminExerciseRequest request) {
        ExerciseEntity exercise = exerciseRepository.findById(exerciseId)
                .orElseThrow(() -> new ResourceNotFoundException("Nie znaleziono zadania: " + exerciseId));
        exercise.updateContent(
                request.exerciseType(),
                clean(request.instruction()),
                clean(request.question()),
                request.difficulty(),
                clean(request.hint()),
                answers(request.acceptedAnswers()),
                clean(request.explanation()),
                request.qualityStatus()
        );
        return toExerciseResponse(exercise);
    }

    private LessonEntity requireLesson(String lessonId) {
        return lessonRepository.findById(lessonId)
                .orElseThrow(() -> new ResourceNotFoundException("Nie znaleziono lekcji: " + lessonId));
    }

    private AdminLessonResponse toLessonResponse(LessonEntity lesson, LessonEnrichmentEntity enrichment) {
        return new AdminLessonResponse(
                lesson.getId(),
                lesson.getTopicId(),
                lesson.getGradeNumber(),
                lesson.getSortOrder(),
                lesson.getTitle(),
                lesson.getIntroduction(),
                lesson.getSteps(),
                lesson.getExamples(),
                enrichment.getPrerequisites(),
                enrichment.getConceptExplanation(),
                enrichment.getKeyTerms().stream()
                        .map(term -> new AdminKeyTermRequest(term.getTerm(), term.getDefinition()))
                        .toList(),
                enrichment.getRealLifeContext(),
                enrichment.getWhyItWorks(),
                enrichment.getQuickCheckQuestion(),
                enrichment.getQuickCheckAnswer(),
                (int) exerciseRepository.countByLesson_IdAndExerciseType(lesson.getId(),
                        pl.matematykapodstawowka.curriculum.persistence.ExerciseType.PRACTICE)
        );
    }

    private AdminExerciseResponse toExerciseResponse(ExerciseEntity exercise) {
        return new AdminExerciseResponse(
                exercise.getId(),
                exercise.getTopicId(),
                exercise.getLessonId(),
                exercise.getSortOrder(),
                exercise.getExerciseType().name(),
                exercise.getInstruction(),
                exercise.getQuestion(),
                exercise.getDifficulty(),
                exercise.getHint(),
                exercise.getAcceptedAnswers().stream().sorted().toList(),
                exercise.getExplanation(),
                exercise.getQualityStatus().name(),
                exercise.qualityIssues().isEmpty(),
                exercise.qualityIssues()
        );
    }

    private String uniqueLessonId(int gradeNumber, String title) {
        String base = "l" + gradeNumber + "-cms-" + slug(title);
        if (base.length() > 86) base = base.substring(0, 86);
        String candidate = base;
        while (lessonRepository.existsById(candidate)) {
            candidate = base + "-" + UUID.randomUUID().toString().substring(0, 8);
        }
        return candidate;
    }

    private String slug(String value) {
        String normalized = Normalizer.normalize(value, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "")
                .toLowerCase(Locale.ROOT)
                .replaceAll("[^a-z0-9]+", "-")
                .replaceAll("(^-|-$)", "");
        return normalized.isBlank() ? "lekcja" : normalized;
    }

    private String clean(String value) {
        return value == null ? "" : value.trim();
    }

    private List<String> cleanList(List<String> values) {
        if (values == null) return List.of();
        return values.stream().map(this::clean).filter(value -> !value.isBlank()).toList();
    }

    private List<LessonKeyTerm> keyTerms(List<AdminKeyTermRequest> values) {
        if (values == null) return List.of();
        return values.stream()
                .map(value -> new LessonKeyTerm(clean(value.term()), clean(value.definition())))
                .toList();
    }

    private LinkedHashSet<String> answers(List<String> values) {
        return new LinkedHashSet<>(cleanList(values));
    }
}
