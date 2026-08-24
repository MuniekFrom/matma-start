package pl.matematykapodstawowka.account;

import pl.matematykapodstawowka.account.persistence.UserAccountEntity;

public record UserResponse(
        Long id,
        String email,
        String nickname,
        Integer gradeNumber,
        String role,
        boolean emailVerified,
        boolean guardianManaged,
        String parentalConsentStatus,
        boolean adminTwoFactorEnabled,
        boolean publicProfileEnabled
) {
    public static UserResponse from(UserAccountEntity user) {
        return new UserResponse(
                user.getId(),
                user.getContactEmail(),
                user.getNickname(),
                user.getGradeNumber(),
                user.getRole().name(),
                user.isEmailVerified(),
                user.isRequiresParentalConsent(),
                user.getParentalConsentStatus().name(),
                user.isAdminTwoFactorEnabled(),
                user.isPublicProfileEnabled()
        );
    }
}
