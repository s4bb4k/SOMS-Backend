package com.soms.publisher.adapter.out.eventbridge;

import com.soms.core.domain.model.OutboxEvent;
import com.soms.core.domain.model.OutboxStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import software.amazon.awssdk.services.eventbridge.EventBridgeClient;
import software.amazon.awssdk.services.eventbridge.model.PutEventsRequest;
import software.amazon.awssdk.services.eventbridge.model.PutEventsRequestEntry;
import software.amazon.awssdk.services.eventbridge.model.PutEventsResponse;
import software.amazon.awssdk.services.eventbridge.model.PutEventsResultEntry;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.json.JsonMapper;

import java.time.Instant;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class EventBridgePublisherAdapterTest {

    private static final String BUS_NAME = "soms-dev-events";
    private static final String ORDER_ID = "ORDER-001";
    private static final String EVENT_ID = "EVENT-001";

    @Mock
    private EventBridgeClient eventBridgeClient;

    private ObjectMapper objectMapper;
    private EventBridgePublisherAdapter adapter;

    @BeforeEach
    void setUp() {

        objectMapper = JsonMapper.builder().build();

        adapter = new EventBridgePublisherAdapter(
                eventBridgeClient,
                objectMapper,
                BUS_NAME
        );
    }

    @Test
    void shouldPublishEventSuccessfully() {

        when(eventBridgeClient.putEvents(
                any(PutEventsRequest.class)
        )).thenReturn(successfulResponse());

        assertDoesNotThrow(() ->
                adapter.publish(createEvent())
        );

        verify(eventBridgeClient, times(1))
                .putEvents(any(PutEventsRequest.class));
    }

    @Test
    void shouldBuildCorrectEventBridgeRequest() {

        OutboxEvent event = createEvent();

        when(eventBridgeClient.putEvents(
                any(PutEventsRequest.class)
        )).thenReturn(successfulResponse());

        adapter.publish(event);

        ArgumentCaptor<PutEventsRequest> captor =
                ArgumentCaptor.forClass(PutEventsRequest.class);

        verify(eventBridgeClient).putEvents(captor.capture());

        PutEventsRequest request = captor.getValue();

        assertEquals(1, request.entries().size());

        PutEventsRequestEntry entry =
                request.entries().getFirst();

        assertEquals(BUS_NAME, entry.eventBusName());
        assertEquals("soms.orders", entry.source());
        assertEquals("ORDER_CREATED", entry.detailType());
        assertEquals(event.createdAt(), entry.time());
    }

    @Test
    void shouldSerializeEventDetailCorrectly() {

        OutboxEvent event = createEvent();

        when(eventBridgeClient.putEvents(
                any(PutEventsRequest.class)
        )).thenReturn(successfulResponse());

        adapter.publish(event);

        ArgumentCaptor<PutEventsRequest> captor =
                ArgumentCaptor.forClass(PutEventsRequest.class);

        verify(eventBridgeClient).putEvents(captor.capture());

        String detail = captor.getValue()
                .entries()
                .getFirst()
                .detail();

        JsonNode json = objectMapper.readTree(detail);

        assertEquals(EVENT_ID, json.get("eventId").asText());
        assertEquals(ORDER_ID, json.get("orderId").asText());

        assertEquals(
                "ORDER_CREATED",
                json.get("eventType").asText()
        );

        assertEquals(
                event.createdAt().toString(),
                json.get("createdAt").asText()
        );
    }

    @Test
    void shouldThrowExceptionWhenPublicationFails() {

        PutEventsResponse response =
                PutEventsResponse.builder()
                        .failedEntryCount(1)
                        .entries(
                                PutEventsResultEntry.builder()
                                        .errorCode("InternalFailure")
                                        .errorMessage("Publication failed")
                                        .build()
                        )
                        .build();

        when(eventBridgeClient.putEvents(
                any(PutEventsRequest.class)
        )).thenReturn(response);

        IllegalStateException exception = assertThrows(
                IllegalStateException.class,
                () -> adapter.publish(createEvent())
        );

        assertEquals(
                "EventBridge publication failed: " + EVENT_ID,
                exception.getMessage()
        );
    }

    @Test
    void shouldRejectResponseWithoutEventId() {

        PutEventsResponse response =
                PutEventsResponse.builder()
                        .failedEntryCount(0)
                        .entries(
                                PutEventsResultEntry.builder()
                                        .build()
                        )
                        .build();

        when(eventBridgeClient.putEvents(
                any(PutEventsRequest.class)
        )).thenReturn(response);

        assertThrows(
                IllegalStateException.class,
                () -> adapter.publish(createEvent())
        );
    }

    @Test
    void shouldPropagateClientException() {

        when(eventBridgeClient.putEvents(
                any(PutEventsRequest.class)
        )).thenThrow(
                new RuntimeException("EventBridge unavailable")
        );

        RuntimeException exception = assertThrows(
                RuntimeException.class,
                () -> adapter.publish(createEvent())
        );

        assertEquals(
                "EventBridge unavailable",
                exception.getMessage()
        );
    }

    private PutEventsResponse successfulResponse() {

        return PutEventsResponse.builder()
                .failedEntryCount(0)
                .entries(
                        PutEventsResultEntry.builder()
                                .eventId("AWS-EVENT-001")
                                .build()
                )
                .build();
    }

    private OutboxEvent createEvent() {

        return new OutboxEvent(
                EVENT_ID,
                ORDER_ID,
                "ORDER_CREATED",
                OutboxStatus.PENDING,
                Instant.parse("2026-12-05T13:00:00Z")
        );
    }
}