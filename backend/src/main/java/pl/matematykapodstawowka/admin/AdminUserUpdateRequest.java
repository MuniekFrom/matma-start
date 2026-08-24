package pl.matematykapodstawowka.admin;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.AssertTrue;
import pl.matematykapodstawowka.account.persistence.UserRole;

public record AdminUserUpdateRequest(
        @NotNull(message = "Wybierz rolę użytkownika")
        UserRole role,

        @Min(value = 1, message = "Wybierz klasę od 1 do 8")
        @Max(value = 8, message = "Wybierz klasę od 1 do 8")
        Integer gradeNumber,

        boolean enabled
) {
    @AssertTrue(message = "Konto inne niż administrator musi mieć przypisaną klasę")
    public boolean isGradeAssignmentValid() {
        return role == UserRole.ADMIN || gradeNumber != null;
    }
}
