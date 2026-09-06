package pl.matematykapodstawowka.mathhelp;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.Optional;

public interface MathHelpFeedbackRepository extends JpaRepository<MathHelpFeedbackEntity, Long> {
    Optional<MathHelpFeedbackEntity> findByRequestIdAndUserId(Long requestId, Long userId);
    Page<MathHelpFeedbackEntity> findAllByOrderByReportedAtDesc(Pageable pageable);
    Page<MathHelpFeedbackEntity> findAllByTypeOrderByReportedAtDesc(MathHelpFeedbackType type, Pageable pageable);
    void deleteByRequestIdAndUserId(Long requestId, Long userId);
    void deleteByUserId(Long userId);
}
