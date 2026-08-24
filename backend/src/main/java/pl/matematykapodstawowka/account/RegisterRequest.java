package pl.matematykapodstawowka.account;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record RegisterRequest(
        @Email(message = "Podaj poprawny adres e-mail")
        @Size(max = 254, message = "Adres e-mail jest za długi")
        String email,

        @Email(message = "Podaj poprawny adres e-mail opiekuna")
        @Size(max = 254, message = "Adres e-mail opiekuna jest za długi")
        String guardianEmail,

        Boolean under16,

        @NotNull(message = "Podaj nick")
        @Size(min = 3, max = 32, message = "Nick musi mieć od 3 do 32 znaków")
        @Pattern(regexp = "^[\\p{L}\\p{N}._-]+$", message = "Nick może zawierać litery, cyfry, kropkę, myślnik i podkreślenie")
        String nickname,

        @NotNull(message = "Podaj hasło")
        @Size(min = PasswordPolicy.MIN_LENGTH, max = PasswordPolicy.MAX_LENGTH, message = PasswordPolicy.MESSAGE)
        String password,

        @Min(value = 1, message = "Wybierz klasę od 1 do 8")
        @Max(value = 8, message = "Wybierz klasę od 1 do 8")
        int gradeNumber,

        Boolean termsAccepted,

        Boolean privacyNoticeAcknowledged
) {
}
