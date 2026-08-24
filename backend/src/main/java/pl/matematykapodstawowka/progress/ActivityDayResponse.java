package pl.matematykapodstawowka.progress;

import java.time.LocalDate;

public record ActivityDayResponse(
        LocalDate date,
        boolean active,
        int exerciseAttempts,
        int correctAttempts,
        int completedLessons,
        int completedTests
) {
}
