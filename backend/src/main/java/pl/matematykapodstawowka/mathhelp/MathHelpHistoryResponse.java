package pl.matematykapodstawowka.mathhelp;

import java.util.List;

public record MathHelpHistoryResponse(List<MathHelpResponse> requests, int remainingToday) {}
