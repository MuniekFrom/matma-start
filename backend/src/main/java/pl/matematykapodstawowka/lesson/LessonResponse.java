package pl.matematykapodstawowka.lesson;

import java.util.List;

public record LessonResponse(
        String id,
        String topicId,
        String title,
        String introduction,
        List<String> steps,
        String example,
        List<String> examples,
        String goal,
        String remember,
        String commonMistake,
        List<String> prerequisites,
        String conceptExplanation,
        List<LessonKeyTermResponse> keyTerms,
        String realLifeContext,
        String whyItWorks,
        LessonQuickCheckResponse quickCheck,
        int exerciseCount
) {
}
