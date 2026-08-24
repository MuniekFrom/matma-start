package pl.matematykapodstawowka.diagnostic;

import java.time.Instant;
import java.util.List;

public record DiagnosticStartResponse(
        long sessionId,
        int gradeNumber,
        int questionCount,
        int estimatedMinutes,
        Instant startedAt,
        List<DiagnosticQuestionResponse> questions
) {
}
