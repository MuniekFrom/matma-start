package pl.matematykapodstawowka.progress;

import pl.matematykapodstawowka.account.UserResponse;

import java.util.List;

public record ProfileProgressResponse(
        UserResponse user,
        long completedLessons,
        long totalLessons,
        long exerciseAttempts,
        long correctAttempts,
        long completedTests,
        long goldMedals,
        long silverMedals,
        long bronzeMedals,
        LearningStreakResponse streak,
        LearningResumeResponse resume,
        List<TopicMasteryResponse> topicMastery,
        List<LessonProgressItemResponse> recentLessons,
        List<TopicResultItemResponse> recentTests
) {
}
