package pl.matematykapodstawowka.mathhelp;

import java.time.Instant;

public record MathHelpAdminFeedbackResponse(
        Long id,
        Long requestId,
        Long userId,
        String nickname,
        String email,
        MathHelpFeedbackType type,
        String typeLabel,
        String question,
        String givenAnswer,
        String comment,
        Instant reportedAt,
        Instant updatedAt
) {}
