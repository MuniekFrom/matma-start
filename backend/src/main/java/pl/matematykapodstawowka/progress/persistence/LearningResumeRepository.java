package pl.matematykapodstawowka.progress.persistence;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface LearningResumeRepository extends JpaRepository<LearningResumeEntity, Long> {

    Optional<LearningResumeEntity> findByUser_Id(Long userId);

    void deleteByUser_Id(Long userId);
}
