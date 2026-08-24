package pl.matematykapodstawowka.diagnostic;

import java.time.Instant;
import java.util.List;

public record DiagnosticReportResponse(
        long sessionId,
        int gradeNumber,
        int questionCount,
        int correctAnswers,
        String summary,
        String firstStepTopicId,
        String firstStepLessonId,
        String firstStepLessonTitle,
        Instant completedAt,
        List<DiagnosticTopicResultResponse> topicResults,
        List<DiagnosticAnswerReviewResponse> answerReview
) {
}
