package pl.matematykapodstawowka.progress.persistence;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface TopicResultRepository extends JpaRepository<TopicResultEntity, Long> {

    Optional<TopicResultEntity> findByUser_IdAndTopic_Id(Long userId, String topicId);

    long countByUser_Id(Long userId);

    long countByUser_IdAndMedal(Long userId, MedalType medal);

    List<TopicResultEntity> findTop6ByUser_IdOrderByUpdatedAtDesc(Long userId);

    List<TopicResultEntity> findByUser_Id(Long userId);
}
