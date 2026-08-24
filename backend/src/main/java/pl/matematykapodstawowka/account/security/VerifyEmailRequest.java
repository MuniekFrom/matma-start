package pl.matematykapodstawowka.account.security;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record VerifyEmailRequest(
        @NotBlank @Size(min = 20, max = 200) String token
) {
}
