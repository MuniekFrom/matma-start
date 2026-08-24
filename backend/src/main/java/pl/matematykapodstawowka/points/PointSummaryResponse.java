package pl.matematykapodstawowka.points;

import java.util.List;

public record PointSummaryResponse(
        long totalPoints,
        int level,
        String levelTitle,
        long currentLevelStartPoints,
        long nextLevelPoints,
        long pointsIntoLevel,
        long pointsToNextLevel,
        int levelProgressPercent,
        List<PointSourceSummaryResponse> sources,
        List<PointEventResponse> history
) {
}

