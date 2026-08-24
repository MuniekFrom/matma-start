package pl.matematykapodstawowka.progress.persistence;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import pl.matematykapodstawowka.curriculum.persistence.ExerciseType;

import java.time.Instant;
import java.util.List;

public interface ExerciseAttemptRepository extends JpaRepository<ExerciseAttemptEntity, Long> {

    long countByUser_Id(Long userId);

    long countByUser_IdAndCorrectTrue(Long userId);

    List<ExerciseAttemptEntity> findByUser_IdAndCreatedAtBetween(Long userId, Instant start, Instant end);

    boolean existsByUser_IdAndExercise_IdAndCorrectTrue(Long userId, String exerciseId);

    @Query("""
            select attempt from ExerciseAttemptEntity attempt
            where attempt.user.id = :userId
              and attempt.exercise.lesson.id = :lessonId
              and attempt.exercise.exerciseType = :exerciseType
            order by attempt.createdAt desc, attempt.id desc
            """)
    List<ExerciseAttemptEntity> findLatestCandidatesForLesson(
            @Param("userId") Long userId,
            @Param("lessonId") String lessonId,
            @Param("exerciseType") ExerciseType exerciseType
    );

    @Query("""
            select attempt from ExerciseAttemptEntity attempt
            where attempt.user.id = :userId
              and attempt.exercise.topic.id = :topicId
              and attempt.exercise.exerciseType = :exerciseType
            order by attempt.createdAt desc, attempt.id desc
            """)
    List<ExerciseAttemptEntity> findLatestCandidatesForTopic(
            @Param("userId") Long userId,
            @Param("topicId") String topicId,
            @Param("exerciseType") ExerciseType exerciseType
    );
}
