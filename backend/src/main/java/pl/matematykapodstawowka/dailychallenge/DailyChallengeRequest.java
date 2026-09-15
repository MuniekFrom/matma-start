package pl.matematykapodstawowka.dailychallenge;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
public record DailyChallengeRequest(@NotNull LocalDate date,
        @NotBlank @Size(max = 100) String exerciseId,
        @NotBlank @Size(max = 255) String answer, boolean hintUsed) {}
