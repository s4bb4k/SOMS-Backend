package com.soms.core.application.service;

import com.soms.core.application.port.out.EventPublisherPort;
import com.soms.core.application.port.out.OutboxRepositoryPort;
import com.soms.core.domain.model.OutboxEvent;
import com.soms.core.domain.model.OutboxStatus;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PublishOutboxEventServiceTest {

    private static final String ORDER_ID = "ORDER-001";
    private static final String EVENT_ID = "EVENT-001";

    @Mock
    private EventPublisherPort eventPublisherPort;

    @Mock
    private OutboxRepositoryPort outboxRepositoryPort;

    private PublishOutboxEventService service;

    @BeforeEach
    void setUp() {
        service = new PublishOutboxEventService(
                eventPublisherPort,
                outboxRepositoryPort
        );
    }

    @Test
    void shouldPublishPendingEvent() {

        OutboxEvent event = createEvent(OutboxStatus.PENDING);

        when(outboxRepositoryPort.findById(ORDER_ID, EVENT_ID))
                .thenReturn(Optional.of(event));

        service.publish(ORDER_ID, EVENT_ID);

        InOrder inOrder = inOrder(
                outboxRepositoryPort,
                eventPublisherPort
        );

        inOrder.verify(outboxRepositoryPort)
                .findById(ORDER_ID, EVENT_ID);

        inOrder.verify(eventPublisherPort)
                .publish(event);

        inOrder.verify(outboxRepositoryPort)
                .markAsPublished(ORDER_ID, EVENT_ID);
    }

    @Test
    void shouldSkipAlreadyPublishedEvent() {

        OutboxEvent event = createEvent(OutboxStatus.PUBLISHED);

        when(outboxRepositoryPort.findById(ORDER_ID, EVENT_ID))
                .thenReturn(Optional.of(event));

        service.publish(ORDER_ID, EVENT_ID);

        verifyNoInteractions(eventPublisherPort);

        verify(outboxRepositoryPort, never())
                .markAsPublished(ORDER_ID, EVENT_ID);
    }

    @Test
    void shouldThrowExceptionWhenEventDoesNotExist() {

        when(outboxRepositoryPort.findById(ORDER_ID, EVENT_ID))
                .thenReturn(Optional.empty());

        IllegalStateException exception = assertThrows(
                IllegalStateException.class,
                () -> service.publish(ORDER_ID, EVENT_ID)
        );

        assertEquals(
                "Outbox event not found: " + EVENT_ID,
                exception.getMessage()
        );

        verifyNoInteractions(eventPublisherPort);

        verify(outboxRepositoryPort, never())
                .markAsPublished(ORDER_ID, EVENT_ID);
    }

    @Test
    void shouldNotMarkAsPublishedWhenPublicationFails() {

        OutboxEvent event = createEvent(OutboxStatus.PENDING);

        when(outboxRepositoryPort.findById(ORDER_ID, EVENT_ID))
                .thenReturn(Optional.of(event));

        doThrow(new RuntimeException("EventBridge unavailable"))
                .when(eventPublisherPort)
                .publish(event);

        RuntimeException exception = assertThrows(
                RuntimeException.class,
                () -> service.publish(ORDER_ID, EVENT_ID)
        );

        assertEquals(
                "EventBridge unavailable",
                exception.getMessage()
        );

        verify(eventPublisherPort).publish(event);

        verify(outboxRepositoryPort, never())
                .markAsPublished(ORDER_ID, EVENT_ID);
    }

    @Test
    void shouldPropagateExceptionWhenStatusUpdateFails() {

        OutboxEvent event = createEvent(OutboxStatus.PENDING);

        when(outboxRepositoryPort.findById(ORDER_ID, EVENT_ID))
                .thenReturn(Optional.of(event));

        doThrow(new RuntimeException("DynamoDB unavailable"))
                .when(outboxRepositoryPort)
                .markAsPublished(ORDER_ID, EVENT_ID);

        RuntimeException exception = assertThrows(
                RuntimeException.class,
                () -> service.publish(ORDER_ID, EVENT_ID)
        );

        assertEquals(
                "DynamoDB unavailable",
                exception.getMessage()
        );

        InOrder inOrder = inOrder(
                eventPublisherPort,
                outboxRepositoryPort
        );

        inOrder.verify(eventPublisherPort)
                .publish(event);

        inOrder.verify(outboxRepositoryPort)
                .markAsPublished(ORDER_ID, EVENT_ID);
    }

    private OutboxEvent createEvent(OutboxStatus status) {

        return new OutboxEvent(
                EVENT_ID,
                ORDER_ID,
                "ORDER_CREATED",
                status,
                Instant.parse("2026-12-05T13:00:00Z")
        );
    }
}