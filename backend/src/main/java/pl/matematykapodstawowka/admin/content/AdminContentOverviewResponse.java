package pl.matematykapodstawowka.admin.content;

public record AdminContentOverviewResponse(
        long topics,
        long lessons,
        long exercises,
        long draftExercises,
        long verifiedExercises,
        long publishedExercises,
        long qualityIssues
) {
}
