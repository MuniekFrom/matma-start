package pl.matematykapodstawowka.mathhelp;

import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pl.matematykapodstawowka.account.persistence.UserAccountEntity;
import pl.matematykapodstawowka.account.persistence.UserAccountRepository;
import pl.matematykapodstawowka.common.error.ResourceNotFoundException;

import java.time.Instant;

@Service
public class MathHelpFeedbackService {
    private final MathHelpFeedbackRepository feedbackRepository;
    private final MathHelpRequestRepository requestRepository;
    private final UserAccountRepository userRepository;

    public MathHelpFeedbackService(
            MathHelpFeedbackRepository feedbackRepository,
            MathHelpRequestRepository requestRepository,
            UserAccountRepository userRepository
    ) {
        this.feedbackRepository = feedbackRepository;
        this.requestRepository = requestRepository;
        this.userRepository = userRepository;
    }

    @Transactional
    public MathHelpFeedbackResponse report(
            Authentication authentication,
            long requestId,
            MathHelpFeedbackType type,
            String rawComment
    ) {
        UserAccountEntity user = currentUser(authentication);
        MathHelpRequestEntity request = requestRepository.findByIdAndUserIdAndDeletedAtIsNull(requestId, user.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Nie znaleziono tego rozwiązania w Twojej historii."));

        String comment = normalizeComment(rawComment);
        Instant now = Instant.now();
        MathHelpFeedbackEntity feedback = feedbackRepository.findByRequestIdAndUserId(requestId, user.getId())
                .map(existing -> {
                    existing.update(type, comment, now);
                    return existing;
                })
                .orElseGet(() -> new MathHelpFeedbackEntity(
                        requestId,
                        user.getId(),
                        type,
                        request.getQuestion(),
                        request.getAnswer(),
                        comment,
                        now
                ));
        MathHelpFeedbackEntity saved = feedbackRepository.save(feedback);

        return new MathHelpFeedbackResponse(
                requestId,
                saved.getType(),
                "Dziękujemy. Zgłoszenie zostało zapisane do sprawdzenia.",
                saved.getReportedAt()
        );
    }

    private UserAccountEntity currentUser(Authentication authentication) {
        return userRepository.findBySecurityPrincipal(authentication.getName())
                .orElseThrow(() -> new IllegalStateException("Nie znaleziono konta użytkownika."));
    }

    private static String normalizeComment(String rawComment) {
        if (rawComment == null || rawComment.isBlank()) return null;
        return rawComment.trim().replaceAll("\\s+", " ");
    }
}

