package pl.matematykapodstawowka.curriculum.persistence;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface ExerciseRepository extends JpaRepository<ExerciseEntity, String> {
    List<ExerciseEntity> findByTopic_IdAndExerciseTypeOrderBySortOrderAsc(String topicId, ExerciseType exerciseType);

    List<ExerciseEntity> findByLesson_IdAndExerciseTypeOrderBySortOrderAsc(String lessonId, ExerciseType exerciseType);

    List<ExerciseEntity> findByLesson_IdOrderBySortOrderAsc(String lessonId);

    long countByTopic_IdAndExerciseType(String topicId, ExerciseType exerciseType);

    long countByLesson_IdAndExerciseType(String lessonId, ExerciseType exerciseType);

    @Query("""
            select e.id from ExerciseEntity e join e.lesson l join e.topic t
            where t.grade.number = :grade
              and e.exerciseType = pl.matematykapodstawowka.curriculum.persistence.ExerciseType.PRACTICE
              and e.qualityStatus = pl.matematykapodstawowka.curriculum.persistence.ExerciseQualityStatus.PUBLISHED
              and trim(e.hint) <> '' and trim(e.explanation) <> '' and trim(e.difficulty) <> ''
              and exists (select a from ExerciseEntity x join x.acceptedAnswers a where x = e and trim(a) <> '')
            order by e.sortOrder, l.sortOrder, t.sortOrder, e.id
            """)
    List<String> dailyChallengeCandidates(@org.springframework.data.repository.query.Param("grade") int grade);

    long countByQualityStatus(ExerciseQualityStatus qualityStatus);

    @Query(value = """
            SELECT COUNT(*)
            FROM exercises e
            WHERE e.quality_status = 'PUBLISHED'
              AND e.lesson_id IS NOT NULL
              AND TRIM(e.difficulty) <> ''
              AND TRIM(e.hint) <> ''
              AND TRIM(e.explanation) <> ''
              AND EXISTS (
                    SELECT 1
                    FROM exercise_accepted_answers a
                    WHERE a.exercise_id = e.id
                      AND TRIM(a.answer) <> ''
              )
            """, nativeQuery = true)
    long countPublishedAndComplete();

    @Query(value = """
            SELECT COUNT(*)
            FROM exercises e
            WHERE e.lesson_id IS NULL
               OR TRIM(e.difficulty) = ''
               OR TRIM(e.hint) = ''
               OR TRIM(e.explanation) = ''
               OR NOT EXISTS (
                    SELECT 1
                    FROM exercise_accepted_answers a
                    WHERE a.exercise_id = e.id
                      AND TRIM(a.answer) <> ''
               )
            """, nativeQuery = true)
    long countQualityIssues();
}
