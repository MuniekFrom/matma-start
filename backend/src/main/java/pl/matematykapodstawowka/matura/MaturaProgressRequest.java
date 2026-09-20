package pl.matematykapodstawowka.matura;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record MaturaProgressRequest(
        @NotBlank @Size(max = 500000) String stateJson
) {}
