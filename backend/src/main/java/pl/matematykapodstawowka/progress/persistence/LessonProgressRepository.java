package pl.matematykapodstawowka.progress.persistence;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface LessonProgressRepository extends JpaRepository<LessonProgressEntity, Long> {

    Optional<LessonProgressEntity> findByUser_IdAndLesson_Id(Long userId, String lessonId);

    long countByUser_Id(Long userId);

    List<LessonProgressEntity> findTop6ByUser_IdOrderByUpdatedAtDesc(Long userId);

    List<LessonProgressEntity> findByUser_Id(Long userId);
}
