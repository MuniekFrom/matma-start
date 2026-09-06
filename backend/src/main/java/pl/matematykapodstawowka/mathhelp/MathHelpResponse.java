package pl.matematykapodstawowka.mathhelp;

import java.time.Instant;
import java.util.List;

public record MathHelpResponse(
        long id,
        String question,
        String topic,
        String title,
        List<String> steps,
        String answer,
        String similarQuestion,
        List<String> similarQuestions,
        Instant createdAt,
        int remainingToday,
        boolean supported,
        MathHelpConfidence confidence
) {}
