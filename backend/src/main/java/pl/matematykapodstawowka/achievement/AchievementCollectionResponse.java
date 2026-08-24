package pl.matematykapodstawowka.achievement;

import java.util.List;

public record AchievementCollectionResponse(
        int earnedCount,
        int totalCount,
        int collectionProgressPercent,
        int selectedCount,
        int selectionLimit,
        List<AchievementResponse> achievements
) {
}
