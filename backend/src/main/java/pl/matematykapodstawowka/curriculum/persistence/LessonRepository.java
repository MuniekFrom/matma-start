package pl.matematykapodstawowka.curriculum.persistence;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface LessonRepository extends JpaRepository<LessonEntity, String> {
    List<LessonEntity> findByTopic_IdOrderBySortOrderAsc(String topicId);

    long countByTopic_Id(String topicId);
}
