package pl.matematykapodstawowka.account.security;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record GuardianConsentRequest(
        @NotBlank @Size(min = 20, max = 200) String token,
        @AssertTrue(message = "Potwierdź, że jesteś rodzicem lub opiekunem") boolean guardianConfirmed,
        @AssertTrue(message = "Zaakceptuj regulamin") boolean termsAccepted,
        @AssertTrue(message = "Potwierdź zapoznanie się z polityką prywatności") boolean privacyNoticeAcknowledged
) {
}
