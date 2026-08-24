package pl.matematykapodstawowka.account;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record PasswordChangeRequest(
        @NotBlank(message = "Podaj obecne hasło")
        String currentPassword,

        @NotBlank(message = "Podaj nowe hasło")
        @Size(min = 8, max = 64, message = "Nowe hasło musi mieć od 8 do 64 znaków")
        String newPassword
) {
}
