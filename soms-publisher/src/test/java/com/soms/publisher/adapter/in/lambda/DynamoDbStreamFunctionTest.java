package com.soms.publisher.adapter.in.lambda;

import com.amazonaws.services.lambda.runtime.events.DynamodbEvent;
import com.amazonaws.services.lambda.runtime.events.models.dynamodb.AttributeValue;
import com.amazonaws.services.lambda.runtime.events.models.dynamodb.StreamRecord;
import com.soms.core.application.port.in.PublishOutboxEventUseCase;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class DynamoDbStreamFunctionTest {

    private static final String ORDER_ID = "ORDER-001";
    private static final String EVENT_ID = "EVENT-001";

    @Mock
    private PublishOutboxEventUseCase publishOutboxEventUseCase;

    private DynamoDbStreamFunction function;

    @BeforeEach
    void setUp() {

        function = new DynamoDbStreamFunction(
                publishOutboxEventUseCase
        );
    }

    @Test
    void shouldProcessPendingOutboxInsert() {

        DynamodbEvent event = createEvent(
                "INSERT",
                "OUTBOX",
                "PENDING"
        );

        function.accept(event);

        verify(publishOutboxEventUseCase, times(1))
                .publish(ORDER_ID, EVENT_ID);
    }

    @Test
    void shouldIgnoreOrderInsert() {

        DynamodbEvent event = createEvent(
                "INSERT",
                "ORDER",
                "PENDING"
        );

        function.accept(event);

        verifyNoInteractions(publishOutboxEventUseCase);
    }

    @Test
    void shouldIgnoreOutboxModification() {

        DynamodbEvent event = createEvent(
                "MODIFY",
                "OUTBOX",
                "PENDING"
        );

        function.accept(event);

        verifyNoInteractions(publishOutboxEventUseCase);
    }

    @Test
    void shouldIgnorePublishedOutbox() {

        DynamodbEvent event = createEvent(
                "INSERT",
                "OUTBOX",
                "PUBLISHED"
        );

        function.accept(event);

        verifyNoInteractions(publishOutboxEventUseCase);
    }

    @Test
    void shouldRejectOutboxWithoutEventId() {

        DynamodbEvent event = createEvent(
                "INSERT",
                "OUTBOX",
                "PENDING"
        );

        event.getRecords()
                .getFirst()
                .getDynamodb()
                .getNewImage()
                .remove("eventId");

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> function.accept(event)
        );

        assertEquals(
                "Invalid Outbox stream record",
                exception.getMessage()
        );

        verifyNoInteractions(publishOutboxEventUseCase);
    }

    @Test
    void shouldPropagatePublicationFailure() {

        DynamodbEvent event = createEvent(
                "INSERT",
                "OUTBOX",
                "PENDING"
        );

        doThrow(new RuntimeException("Publication failed"))
                .when(publishOutboxEventUseCase)
                .publish(ORDER_ID, EVENT_ID);

        RuntimeException exception = assertThrows(
                RuntimeException.class,
                () -> function.accept(event)
        );

        assertEquals(
                "Publication failed",
                exception.getMessage()
        );

        verify(publishOutboxEventUseCase)
                .publish(ORDER_ID, EVENT_ID);
    }

    private DynamodbEvent createEvent(
            String operation,
            String entityType,
            String status
    ) {

        Map<String, AttributeValue> image = new HashMap<>();

        image.put("entityType", stringValue(entityType));
        image.put("eventType", stringValue("ORDER_CREATED"));
        image.put("status", stringValue(status));
        image.put("orderId", stringValue(ORDER_ID));
        image.put("eventId", stringValue(EVENT_ID));

        StreamRecord streamRecord = new StreamRecord();
        streamRecord.setNewImage(image);

        DynamodbEvent.DynamodbStreamRecord record =
                new DynamodbEvent.DynamodbStreamRecord();

        record.setEventName(operation);
        record.setDynamodb(streamRecord);

        DynamodbEvent event = new DynamodbEvent();
        event.setRecords(List.of(record));

        return event;
    }

    private AttributeValue stringValue(String value) {

        AttributeValue attribute = new AttributeValue();
        attribute.setS(value);

        return attribute;
    }
}