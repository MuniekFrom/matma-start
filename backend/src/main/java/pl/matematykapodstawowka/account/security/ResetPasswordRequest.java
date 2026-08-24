package pl.matematykapodstawowka.account.security;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ResetPasswordRequest(
        @NotBlank @Size(min = 20, max = 200) String token,
        @NotBlank @Size(min = 8, max = 64) String newPassword
) {
}
