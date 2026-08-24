package pl.matematykapodstawowka.curriculum.persistence;

import org.springframework.data.jpa.repository.JpaRepository;

public interface LessonEnrichmentRepository extends JpaRepository<LessonEnrichmentEntity, String> {
}
