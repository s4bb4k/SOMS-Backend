package com.soms.core.application.port.out;

import com.soms.core.domain.model.OutboxEvent;

import java.util.Optional;

public interface OutboxRepositoryPort {

    Optional<OutboxEvent> findById(
            String orderId,
            String eventId
    );

    void markAsPublished(
            String orderId,
            String eventId
    );

}
