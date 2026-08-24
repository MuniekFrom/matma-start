package pl.matematykapodstawowka.admin.content;

import java.util.List;

public record AdminLessonResponse(
        String id,
        String topicId,
        int gradeNumber,
        int sortOrder,
        String title,
        String introduction,
        List<String> steps,
        List<String> examples,
        List<String> prerequisites,
        String conceptExplanation,
        List<AdminKeyTermRequest> keyTerms,
        String realLifeContext,
        String whyItWorks,
        String quickCheckQuestion,
        String quickCheckAnswer,
        int exerciseCount
) {
}
