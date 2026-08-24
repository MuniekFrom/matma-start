package pl.matematykapodstawowka.points;

import pl.matematykapodstawowka.points.persistence.PointEventEntity;

import java.time.Instant;

public record PointEventResponse(
        long id,
        String type,
        String sourceLabel,
        int points,
        String title,
        String description,
        Instant earnedAt
) {
    public static PointEventResponse from(PointEventEntity event) {
        return new PointEventResponse(
                event.getId(),
                event.getEventType().name(),
                PointService.sourceLabel(event.getEventType()),
                event.getPoints(),
                event.getTitle(),
                event.getDescription(),
                event.getCreatedAt()
        );
    }
}

