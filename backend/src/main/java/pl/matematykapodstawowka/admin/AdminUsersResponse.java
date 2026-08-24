package pl.matematykapodstawowka.admin;

import java.util.List;

public record AdminUsersResponse(
        List<AdminUserResponse> users,
        int page,
        int size,
        long totalElements,
        int totalPages
) {
}
