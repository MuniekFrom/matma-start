package pl.matematykapodstawowka.account;

import jakarta.validation.constraints.NotBlank;

public record AccountDeletionRequest(
        @NotBlank(message = "Podaj aktualne hasło") String currentPassword,
        @NotBlank(message = "Wpisz potwierdzenie usunięcia konta") String confirmation
) {
}

