package pl.matematykapodstawowka.account;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record PasswordChangeRequest(
        @NotBlank(message = "Podaj obecne hasło")
        String currentPassword,

        @NotBlank(message = "Podaj nowe hasło")
        @Size(min = PasswordPolicy.MIN_LENGTH, max = PasswordPolicy.MAX_LENGTH, message = PasswordPolicy.NEW_PASSWORD_MESSAGE)
        String newPassword
) {
}
