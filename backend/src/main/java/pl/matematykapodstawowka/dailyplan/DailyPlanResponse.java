package pl.matematykapodstawowka.dailyplan;

import java.time.LocalDate;
import java.util.List;

public record DailyPlanResponse(
        LocalDate date,
        Integer gradeNumber,
        boolean requiresGrade,
        int totalTasks,
        int completedTasks,
        int correctTasks,
        int estimatedMinutes,
        String summary,
        List<DailyPlanTaskResponse> tasks
) {
}
