package pl.matematykapodstawowka.mathhelp;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record MathHelpFeedbackRequest(
        @NotNull MathHelpFeedbackType type,
        @Size(max = 500) String comment
) {}
