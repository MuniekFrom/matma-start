package pl.matematykapodstawowka.admin.content;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import pl.matematykapodstawowka.curriculum.persistence.ExerciseType;
import pl.matematykapodstawowka.curriculum.persistence.ExerciseQualityStatus;

import java.util.List;

public record AdminExerciseRequest(
        @NotNull ExerciseType exerciseType,
        @NotBlank @Size(max = 500) String instruction,
        @NotBlank @Size(max = 2000) String question,
        @NotBlank @Pattern(regexp = "EASY|MEDIUM|HARD") String difficulty,
        @NotBlank @Size(max = 2000) String hint,
        @NotEmpty List<@NotBlank @Size(max = 255) String> acceptedAnswers,
        @NotBlank @Size(max = 3000) String explanation,
        @NotNull ExerciseQualityStatus qualityStatus
) {
}
