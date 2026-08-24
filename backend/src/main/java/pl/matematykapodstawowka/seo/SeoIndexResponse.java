package pl.matematykapodstawowka.seo;

import java.util.List;

public record SeoIndexResponse(
        List<Integer> grades,
        List<SeoTopicEntry> topics,
        List<SeoLessonEntry> lessons
) {
}
