package pl.matematykapodstawowka.achievement;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

public record AchievementShowcaseRequest(
        @NotNull
        @Size(max = 3)
        List<String> achievementIds
) {
}
