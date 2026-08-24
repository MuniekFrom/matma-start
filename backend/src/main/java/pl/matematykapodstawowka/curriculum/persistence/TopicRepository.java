package pl.matematykapodstawowka.curriculum.persistence;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface TopicRepository extends JpaRepository<TopicEntity, String> {
    List<TopicEntity> findByGrade_NumberOrderBySortOrderAsc(Integer gradeNumber);
}
