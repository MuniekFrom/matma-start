package pl.matematykapodstawowka.admin;

import pl.matematykapodstawowka.account.persistence.UserAccountEntity;

import java.time.Instant;

public record AdminUserResponse(
        Long id,
        String email,
        String nickname,
        Integer gradeNumber,
        String role,
        boolean enabled,
        Instant createdAt,
        Instant updatedAt
) {
    public static AdminUserResponse from(UserAccountEntity user) {
        return new AdminUserResponse(
                user.getId(),
                user.getContactEmail(),
                user.getNickname(),
                user.getGradeNumber(),
                user.getRole().name(),
                user.isEnabled(),
                user.getCreatedAt(),
                user.getUpdatedAt()
        );
    }
}
