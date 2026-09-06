package pl.matematykapodstawowka.mathhelp;

import java.time.Instant;

public record MathHelpFeedbackResponse(
        long requestId,
        MathHelpFeedbackType type,
        String message,
        Instant reportedAt
) {}
