package pl.matematykapodstawowka.points;

public record PointAwardResponse(
        boolean awarded,
        int pointsAwarded,
        long totalPoints,
        int level,
        boolean levelUp,
        String title
) {
}

