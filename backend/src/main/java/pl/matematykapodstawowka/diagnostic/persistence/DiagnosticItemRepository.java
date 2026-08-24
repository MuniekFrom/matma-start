package pl.matematykapodstawowka.diagnostic.persistence;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface DiagnosticItemRepository extends JpaRepository<DiagnosticItemEntity, Long> {
    List<DiagnosticItemEntity> findBySession_IdOrderByQuestionOrderAsc(Long sessionId);
}
