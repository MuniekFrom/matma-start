package pl.matematykapodstawowka.account;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record ProfileUpdateRequest(
        @NotBlank(message = "Podaj nick")
        @Size(min = 3, max = 32, message = "Nick musi mieć od 3 do 32 znaków")
        @Pattern(regexp = "^[\\p{L}\\p{N}._-]+$", message = "Nick może zawierać litery, cyfry, kropkę, myślnik i podkreślenie")
        String nickname,

        @Min(value = 1, message = "Wybierz klasę od 1 do 8")
        @Max(value = 8, message = "Wybierz klasę od 1 do 8")
        Integer gradeNumber
) {
}
