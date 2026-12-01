package com.soms.core.domain.model;

import java.time.Instant;

public record OutboxEvent(
        String eventId,
        String orderId,
        String eventType,
        OutboxStatus status,
        Instant createdAt
) {
}
