package pl.matematykapodstawowka.diagnostic.persistence;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface DiagnosticSessionRepository extends JpaRepository<DiagnosticSessionEntity, Long> {
    Optional<DiagnosticSessionEntity> findByIdAndUser_Id(Long id, Long userId);
    Optional<DiagnosticSessionEntity> findTopByUser_IdAndStatusOrderByCompletedAtDesc(Long userId, DiagnosticStatus status);
}
