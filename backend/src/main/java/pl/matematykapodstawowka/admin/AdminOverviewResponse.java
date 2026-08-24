package pl.matematykapodstawowka.admin;

public record AdminOverviewResponse(
        long totalUsers,
        long activeUsers,
        long students,
        long admins,
        long parents,
        long tutors
) {
}
