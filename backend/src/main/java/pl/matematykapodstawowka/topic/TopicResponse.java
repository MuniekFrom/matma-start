package pl.matematykapodstawowka.topic;

public record TopicResponse(
        String id,
        int gradeNumber,
        String title,
        String description,
        int lessonCount,
        int exerciseCount
) {
}
