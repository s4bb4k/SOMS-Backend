package com.soms.publisher.adapter.out.persistence.dynamodb;

import com.soms.core.domain.model.OutboxEvent;
import com.soms.core.domain.model.OutboxStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.GetItemRequest;
import software.amazon.awssdk.services.dynamodb.model.GetItemResponse;
import software.amazon.awssdk.services.dynamodb.model.UpdateItemRequest;
import software.amazon.awssdk.services.dynamodb.model.UpdateItemResponse;
import software.amazon.awssdk.services.dynamodb.model.ConditionalCheckFailedException;

import java.time.Instant;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class DynamoDbOutboxRepositoryAdapterTest {

    private static final String TABLE_NAME = "soms-dev-orders";
    private static final String ORDER_ID = "ORDER-001";
    private static final String EVENT_ID = "EVENT-001";

    private static final Instant CREATED_AT =
            Instant.parse("2026-12-05T13:00:00Z");

    @Mock
    private DynamoDbClient dynamoDbClient;

    private DynamoDbOutboxRepositoryAdapter adapter;

    @BeforeEach
    void setUp() {

        adapter = new DynamoDbOutboxRepositoryAdapter(
                dynamoDbClient,
                TABLE_NAME
        );
    }

    @Test
    void shouldFindPendingOutboxEvent() {

        when(dynamoDbClient.getItem(any(GetItemRequest.class)))
                .thenReturn(
                        GetItemResponse.builder()
                                .item(createItem("PENDING"))
                                .build()
                );

        Optional<OutboxEvent> result =
                adapter.findById(ORDER_ID, EVENT_ID);

        assertTrue(result.isPresent());

        OutboxEvent event = result.orElseThrow();

        assertEquals(EVENT_ID, event.eventId());
        assertEquals(ORDER_ID, event.orderId());
        assertEquals("ORDER_CREATED", event.eventType());
        assertEquals(OutboxStatus.PENDING, event.status());
        assertEquals(CREATED_AT, event.createdAt());
    }

    @Test
    void shouldFindPublishedOutboxEvent() {

        when(dynamoDbClient.getItem(any(GetItemRequest.class)))
                .thenReturn(
                        GetItemResponse.builder()
                                .item(createItem("PUBLISHED"))
                                .build()
                );

        OutboxEvent event = adapter
                .findById(ORDER_ID, EVENT_ID)
                .orElseThrow();

        assertEquals(
                OutboxStatus.PUBLISHED,
                event.status()
        );
    }

    @Test
    void shouldReturnEmptyWhenEventDoesNotExist() {

        when(dynamoDbClient.getItem(any(GetItemRequest.class)))
                .thenReturn(
                        GetItemResponse.builder()
                                .item(Map.of())
                                .build()
                );

        Optional<OutboxEvent> result =
                adapter.findById(ORDER_ID, EVENT_ID);

        assertTrue(result.isEmpty());
    }

    @Test
    void shouldUseCorrectKeyAndConsistentRead() {

        when(dynamoDbClient.getItem(any(GetItemRequest.class)))
                .thenReturn(
                        GetItemResponse.builder()
                                .item(createItem("PENDING"))
                                .build()
                );

        adapter.findById(ORDER_ID, EVENT_ID);

        ArgumentCaptor<GetItemRequest> captor =
                ArgumentCaptor.forClass(GetItemRequest.class);

        verify(dynamoDbClient).getItem(captor.capture());

        GetItemRequest request = captor.getValue();

        assertEquals(TABLE_NAME, request.tableName());

        assertEquals(
                "ORDER#" + ORDER_ID,
                request.key().get("PK").s()
        );

        assertEquals(
                "OUTBOX#" + EVENT_ID,
                request.key().get("SK").s()
        );

        assertTrue(request.consistentRead());
    }

    @Test
    void shouldMarkOutboxAsPublished() {

        when(dynamoDbClient.updateItem(
                any(UpdateItemRequest.class)
        )).thenReturn(
                UpdateItemResponse.builder().build()
        );

        adapter.markAsPublished(ORDER_ID, EVENT_ID);

        ArgumentCaptor<UpdateItemRequest> captor =
                ArgumentCaptor.forClass(UpdateItemRequest.class);

        verify(dynamoDbClient).updateItem(captor.capture());

        UpdateItemRequest request = captor.getValue();

        assertEquals(TABLE_NAME, request.tableName());

        assertEquals(
                "ORDER#" + ORDER_ID,
                request.key().get("PK").s()
        );

        assertEquals(
                "OUTBOX#" + EVENT_ID,
                request.key().get("SK").s()
        );

        assertEquals(
                "SET #status = :published, publishedAt = :publishedAt",
                request.updateExpression()
        );

        assertEquals(
                "attribute_exists(PK) AND #status = :pending",
                request.conditionExpression()
        );

        assertEquals(
                "status",
                request.expressionAttributeNames().get("#status")
        );

        assertEquals(
                "PUBLISHED",
                request.expressionAttributeValues()
                        .get(":published").s()
        );

        assertEquals(
                "PENDING",
                request.expressionAttributeValues()
                        .get(":pending").s()
        );

        assertDoesNotThrow(() ->
                Instant.parse(
                        request.expressionAttributeValues()
                                .get(":publishedAt").s()
                )
        );
    }

    @Test
    void shouldPropagateConditionalUpdateFailure() {

        when(dynamoDbClient.updateItem(
                any(UpdateItemRequest.class)
        )).thenThrow(
                ConditionalCheckFailedException.builder()
                        .message("Outbox is not pending")
                        .build()
        );

        assertThrows(
                ConditionalCheckFailedException.class,
                () -> adapter.markAsPublished(
                        ORDER_ID,
                        EVENT_ID
                )
        );
    }

    @Test
    void shouldPropagateDynamoDbReadFailure() {

        when(dynamoDbClient.getItem(
                any(GetItemRequest.class)
        )).thenThrow(
                new RuntimeException("DynamoDB unavailable")
        );

        RuntimeException exception = assertThrows(
                RuntimeException.class,
                () -> adapter.findById(ORDER_ID, EVENT_ID)
        );

        assertEquals(
                "DynamoDB unavailable",
                exception.getMessage()
        );
    }

    private Map<String, AttributeValue> createItem(
            String status
    ) {

        return Map.of(
                "PK", stringValue("ORDER#" + ORDER_ID),
                "SK", stringValue("OUTBOX#" + EVENT_ID),
                "entityType", stringValue("OUTBOX"),
                "eventId", stringValue(EVENT_ID),
                "orderId", stringValue(ORDER_ID),
                "eventType", stringValue("ORDER_CREATED"),
                "status", stringValue(status),
                "createdAt", stringValue(CREATED_AT.toString())
        );
    }

    private AttributeValue stringValue(String value) {

        return AttributeValue.builder()
                .s(value)
                .build();
    }
}