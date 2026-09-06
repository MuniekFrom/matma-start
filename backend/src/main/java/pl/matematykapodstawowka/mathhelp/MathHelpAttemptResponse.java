package pl.matematykapodstawowka.mathhelp;

public record MathHelpAttemptResponse(
        String status,
        String title,
        String message,
        String nextHint
) {}
