package pl.matematykapodstawowka.mathhelp;

import java.util.List;

public record MathHelpSolution(
        String topic,
        String title,
        List<String> steps,
        String answer,
        String similarQuestion,
        boolean supported
) {}
