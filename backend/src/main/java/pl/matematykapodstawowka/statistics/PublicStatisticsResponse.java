package pl.matematykapodstawowka.statistics;

public record PublicStatisticsResponse(
        long grades,
        long topics,
        long lessons,
        long exercises
) {
}
