package pl.matematykapodstawowka.matura;

import java.time.Instant;

public record MaturaProgressResponse(String stateJson, Instant updatedAt) {}
