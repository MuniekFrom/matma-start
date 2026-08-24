package pl.matematykapodstawowka.achievement;

public record AchievementResponse(
        String id,
        String series,
        String seriesTitle,
        int level,
        String tier,
        String title,
        String description,
        String icon,
        long requirement,
        long currentValue,
        int progressPercent,
        boolean earned,
        boolean selected
) {
}
