package pl.matematykapodstawowka.admin.content;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record AdminKeyTermRequest(
        @NotBlank @Size(max = 255) String term,
        @NotBlank @Size(max = 1500) String definition
) {
}
