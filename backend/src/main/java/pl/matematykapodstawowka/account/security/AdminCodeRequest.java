package pl.matematykapodstawowka.account.security;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record AdminCodeRequest(
        @NotBlank @Size(min = 36, max = 36) String challengeId,
        @NotBlank @Pattern(regexp = "^[0-9]{6}$", message = "Kod musi składać się z 6 cyfr") String code
) {
}
