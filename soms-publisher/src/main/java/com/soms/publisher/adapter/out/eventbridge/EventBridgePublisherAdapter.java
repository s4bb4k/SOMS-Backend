package com.soms.publisher.adapter.out.eventbridge;

import com.soms.core.application.port.out.EventPublisherPort;
import com.soms.core.domain.model.OutboxEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import software.amazon.awssdk.services.eventbridge.EventBridgeClient;
import software.amazon.awssdk.services.eventbridge.model.PutEventsRequest;
import software.amazon.awssdk.services.eventbridge.model.PutEventsRequestEntry;
import software.amazon.awssdk.services.eventbridge.model.PutEventsResponse;
import tools.jackson.databind.ObjectMapper;

import java.util.Map;

@Component
public class EventBridgePublisherAdapter implements EventPublisherPort {

    private static final Logger log =
            LoggerFactory.getLogger(EventBridgePublisherAdapter.class);

    private static final String EVENT_SOURCE = "soms.orders";

    private final EventBridgeClient eventBridgeClient;
    private final ObjectMapper objectMapper;
    private final String eventBusName;

    public EventBridgePublisherAdapter(
            EventBridgeClient eventBridgeClient,
            ObjectMapper objectMapper,
            @Value("${aws.eventbridge.bus-name}") String eventBusName
    ) {
        this.eventBridgeClient = eventBridgeClient;
        this.objectMapper = objectMapper;
        this.eventBusName = eventBusName;
    }

    @Override
    public void publish(OutboxEvent event) {

        String detail = buildEventDetail(event);

        PutEventsRequestEntry entry =
                PutEventsRequestEntry.builder()
                        .eventBusName(eventBusName)
                        .source(EVENT_SOURCE)
                        .detailType(event.eventType())
                        .detail(detail)
                        .time(event.createdAt())
                        .build();

        PutEventsRequest request =
                PutEventsRequest.builder()
                        .entries(entry)
                        .build();

        PutEventsResponse response =
                eventBridgeClient.putEvents(request);

        if (response.failedEntryCount() == null
                || response.failedEntryCount() > 0
                || response.entries().size() != 1
                || response.entries().getFirst().eventId() == null) {

            log.error(
                    "Event publication failed. eventId={}, response={}",
                    event.eventId(),
                    response
            );

            throw new IllegalStateException(
                    "EventBridge publication failed: " + event.eventId()
            );
        }

        log.info(
                "Event published successfully. orderId={}, eventId={}, awsEventId={}",
                event.orderId(),
                event.eventId(),
                response.entries().getFirst().eventId()
        );
    }

    private String buildEventDetail(OutboxEvent event) {

        return objectMapper.writeValueAsString(Map.of(
                "eventId", event.eventId(),
                "orderId", event.orderId(),
                "eventType", event.eventType(),
                "createdAt", event.createdAt().toString()
        ));
    }
}