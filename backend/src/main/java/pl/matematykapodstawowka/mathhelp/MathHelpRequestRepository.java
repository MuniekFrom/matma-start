package pl.matematykapodstawowka.mathhelp;

import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface MathHelpRequestRepository extends JpaRepository<MathHelpRequestEntity, Long> {
    List<MathHelpRequestEntity> findTop20ByUserIdOrderByCreatedAtDesc(Long userId);
    List<MathHelpRequestEntity> findTop20ByUserIdAndDeletedAtIsNullOrderByCreatedAtDesc(Long userId);
    List<MathHelpRequestEntity> findByUserIdAndDeletedAtIsNull(Long userId);
    Optional<MathHelpRequestEntity> findByIdAndUserIdAndDeletedAtIsNull(Long id, Long userId);
    long countByUserIdAndCreatedAtAfterAndTopicNot(Long userId, Instant cutoff, String topic);
}
