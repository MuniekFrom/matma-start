package pl.matematykapodstawowka.mathhelp;

import java.util.List;

public record MathHelpAdminFeedbackPageResponse(
        List<MathHelpAdminFeedbackResponse> reports,
        int page,
        int size,
        long totalElements,
        int totalPages,
        long totalReports
) {}
