package pl.matematykapodstawowka.mathhelp;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pl.matematykapodstawowka.account.persistence.UserAccountEntity;
import pl.matematykapodstawowka.account.persistence.UserAccountRepository;

import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class MathHelpAdminFeedbackService {
    private final MathHelpFeedbackRepository feedbackRepository;
    private final UserAccountRepository userRepository;

    public MathHelpAdminFeedbackService(
            MathHelpFeedbackRepository feedbackRepository,
            UserAccountRepository userRepository
    ) {
        this.feedbackRepository = feedbackRepository;
        this.userRepository = userRepository;
    }

    @Transactional(readOnly = true)
    public MathHelpAdminFeedbackPageResponse findReports(MathHelpFeedbackType type, int page, int size) {
        int safePage = Math.max(0, page);
        int safeSize = Math.max(1, Math.min(size, 100));
        Pageable pageable = PageRequest.of(safePage, safeSize, Sort.by(Sort.Direction.DESC, "reportedAt"));
        Page<MathHelpFeedbackEntity> feedback = type == null
                ? feedbackRepository.findAllByOrderByReportedAtDesc(pageable)
                : feedbackRepository.findAllByTypeOrderByReportedAtDesc(type, pageable);
        Map<Long, UserAccountEntity> users = userRepository.findAllById(
                feedback.getContent().stream().map(MathHelpFeedbackEntity::getUserId).distinct().toList()
        ).stream().collect(Collectors.toMap(UserAccountEntity::getId, Function.identity()));

        return new MathHelpAdminFeedbackPageResponse(
                feedback.getContent().stream().map(item -> toResponse(item, users.get(item.getUserId()))).toList(),
                feedback.getNumber(),
                feedback.getSize(),
                feedback.getTotalElements(),
                feedback.getTotalPages(),
                feedbackRepository.count()
        );
    }

    private MathHelpAdminFeedbackResponse toResponse(MathHelpFeedbackEntity item, UserAccountEntity user) {
        return new MathHelpAdminFeedbackResponse(
                item.getId(), item.getRequestId(), item.getUserId(),
                user == null ? "Usunięte konto" : user.getNickname(),
                user == null ? "" : user.getContactEmail(),
                item.getType(), label(item.getType()), item.getQuestion(), item.getGivenAnswer(),
                item.getComment(), item.getReportedAt(), item.getUpdatedAt()
        );
    }

    private static String label(MathHelpFeedbackType type) {
        return switch (type) {
            case WRONG_ANSWER -> "Błędny wynik";
            case UNCLEAR_EXPLANATION -> "Niejasne wyjaśnienie";
            case UNSUPPORTED_TYPE -> "Nie rozpoznany typ zadania";
        };
    }
}
