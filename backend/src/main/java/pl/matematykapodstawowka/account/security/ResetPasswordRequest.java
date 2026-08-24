package pl.matematykapodstawowka.account.security;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import pl.matematykapodstawowka.account.PasswordPolicy;

public record ResetPasswordRequest(
        @NotBlank @Size(min = 20, max = 200) String token,
        @NotBlank(message = "Podaj nowe hasło")
        @Size(min = PasswordPolicy.MIN_LENGTH, max = PasswordPolicy.MAX_LENGTH, message = PasswordPolicy.NEW_PASSWORD_MESSAGE)
        String newPassword
) {
}
