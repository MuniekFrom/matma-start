package pl.matematykapodstawowka.points;

import java.util.List;

public record LearningRewardResponse(
        int pointsAwarded,
        long totalPoints,
        int level,
        boolean levelUp,
        List<String> reasons
) {
}

