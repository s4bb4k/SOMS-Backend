package com.soms.core.application.service;


import com.soms.core.application.port.in.PublishOutboxEventUseCase;
import com.soms.core.application.port.out.EventPublisherPort;
import com.soms.core.application.port.out.OutboxRepositoryPort;
import com.soms.core.domain.model.OutboxEvent;
import com.soms.core.domain.model.OutboxStatus;

public class PublishOutboxEventService implements PublishOutboxEventUseCase {

    private final EventPublisherPort eventPublisherPort;
    private final OutboxRepositoryPort outboxRepositoryPort;

    public PublishOutboxEventService(
            EventPublisherPort eventPublisherPort,
            OutboxRepositoryPort outboxRepositoryPort
    ) {
        this.eventPublisherPort = eventPublisherPort;
        this.outboxRepositoryPort = outboxRepositoryPort;
    }

    @Override
    public void publish(String orderId, String eventId) {

        OutboxEvent event = outboxRepositoryPort
                .findById(orderId, eventId)
                .orElseThrow(() -> new IllegalStateException(
                        "Outbox event not found: " + eventId
                ));

        if (event.status() == OutboxStatus.PUBLISHED) {
            return;
        }

        if (event.status() != OutboxStatus.PENDING) {
            throw new IllegalStateException(
                    "Invalid outbox status: " + event.status()
            );
        }

        eventPublisherPort.publish(event);

        outboxRepositoryPort.markAsPublished(
                orderId,
                eventId
        );
    }

}
