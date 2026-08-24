package pl.matematykapodstawowka.admin.content;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;

import java.util.List;

public record AdminLessonRequest(
        @NotBlank @Size(max = 255) String title,
        @NotBlank @Size(max = 3000) String introduction,
        @NotEmpty List<@NotBlank @Size(max = 3000) String> steps,
        @NotEmpty List<@NotBlank @Size(max = 3000) String> examples,
        List<@NotBlank @Size(max = 1000) String> prerequisites,
        @NotBlank @Size(max = 3000) String conceptExplanation,
        List<@Valid AdminKeyTermRequest> keyTerms,
        @NotBlank @Size(max = 2000) String realLifeContext,
        @NotBlank @Size(max = 3000) String whyItWorks,
        @NotBlank @Size(max = 2000) String quickCheckQuestion,
        @NotBlank @Size(max = 3000) String quickCheckAnswer
) {
}
