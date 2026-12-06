package com.soms.worker.adapter.out.persistence.dynamodb;

import com.soms.core.domain.model.OrderProcessingResult;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.*;

import java.time.Instant;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import software.amazon.awssdk.awscore.exception.AwsServiceException;

@ExtendWith(MockitoExtension.class)
class DynamoDbOrderProcessingAdapterTest {

    private static final String TABLE_NAME = "soms-dev-orders";
    private static final String ORDER_ID = "ORDER-001";
    private static final String EVENT_ID = "EVENT-001";

    private static final Instant COMPLETED_AT =
            Instant.parse("2026-12-05T23:00:00Z");

    @Mock
    private DynamoDbClient dynamoDbClient;

    private DynamoDbOrderProcessingAdapter adapter;

    @BeforeEach
    void setUp() {
        adapter = new DynamoDbOrderProcessingAdapter(
                dynamoDbClient,
                TABLE_NAME
        );
    }

    @Test
    void shouldCompletePendingOrder() {

        when(dynamoDbClient.updateItem(
                any(UpdateItemRequest.class)
        )).thenReturn(
                UpdateItemResponse.builder().build()
        );

        OrderProcessingResult result = adapter.complete(
                ORDER_ID,
                EVENT_ID,
                COMPLETED_AT
        );

        assertEquals(
                OrderProcessingResult.COMPLETED,
                result
        );

        verify(dynamoDbClient, times(1))
                .updateItem(any(UpdateItemRequest.class));

        verify(dynamoDbClient, never())
                .getItem(any(GetItemRequest.class));
    }

    @Test
    void shouldBuildCorrectConditionalUpdate() {

        when(dynamoDbClient.updateItem(
                any(UpdateItemRequest.class)
        )).thenReturn(
                UpdateItemResponse.builder().build()
        );

        adapter.complete(
                ORDER_ID,
                EVENT_ID,
                COMPLETED_AT
        );

        ArgumentCaptor<UpdateItemRequest> captor =
                ArgumentCaptor.forClass(
                        UpdateItemRequest.class
                );

        verify(dynamoDbClient)
                .updateItem(captor.capture());

        UpdateItemRequest request = captor.getValue();

        assertEquals(TABLE_NAME, request.tableName());

        assertEquals(
                "ORDER#" + ORDER_ID,
                request.key().get("PK").s()
        );

        assertEquals(
                "METADATA",
                request.key().get("SK").s()
        );

        assertEquals(
                "attribute_exists(PK) " +
                        "AND entityType = :orderType " +
                        "AND #status = :pending " +
                        "AND attribute_exists(#version)",
                request.conditionExpression()
        );

        assertEquals(
                "SET #status = :completed, " +
                        "#version = #version + :increment, " +
                        "completedAt = :completedAt, " +
                        "processedEventId = :eventId",
                request.updateExpression()
        );

        assertEquals(
                "status",
                request.expressionAttributeNames()
                        .get("#status")
        );

        assertEquals(
                "version",
                request.expressionAttributeNames()
                        .get("#version")
        );

        Map<String, AttributeValue> values =
                request.expressionAttributeValues();

        assertEquals(
                "COMPLETED",
                values.get(":completed").s()
        );

        assertEquals(
                "PENDING",
                values.get(":pending").s()
        );

        assertEquals(
                "ORDER",
                values.get(":orderType").s()
        );

        assertEquals(
                "1",
                values.get(":increment").n()
        );

        assertEquals(
                EVENT_ID,
                values.get(":eventId").s()
        );

        assertEquals(
                COMPLETED_AT.toString(),
                values.get(":completedAt").s()
        );
    }

    @Test
    void shouldRecognizeAlreadyCompletedOrder() {

        simulateConditionalFailure();

        when(dynamoDbClient.getItem(
                any(GetItemRequest.class)
        )).thenReturn(
                GetItemResponse.builder()
                        .item(Map.of(
                                "entityType",
                                stringValue("ORDER"),
                                "status",
                                stringValue("COMPLETED")
                        ))
                        .build()
        );

        OrderProcessingResult result = adapter.complete(
                ORDER_ID,
                EVENT_ID,
                COMPLETED_AT
        );

        assertEquals(
                OrderProcessingResult.ALREADY_COMPLETED,
                result
        );

        verify(dynamoDbClient, times(1))
                .updateItem(any(UpdateItemRequest.class));

        verify(dynamoDbClient, times(1))
                .getItem(any(GetItemRequest.class));
    }

    @Test
    void shouldReturnNotFoundWhenOrderDoesNotExist() {

        simulateConditionalFailure();

        when(dynamoDbClient.getItem(
                any(GetItemRequest.class)
        )).thenReturn(
                GetItemResponse.builder().build()
        );

        OrderProcessingResult result = adapter.complete(
                ORDER_ID,
                EVENT_ID,
                COMPLETED_AT
        );

        assertEquals(
                OrderProcessingResult.NOT_FOUND,
                result
        );
    }

    @Test
    void shouldReturnInvalidStatus() {

        simulateConditionalFailure();

        when(dynamoDbClient.getItem(
                any(GetItemRequest.class)
        )).thenReturn(
                GetItemResponse.builder()
                        .item(Map.of(
                                "entityType",
                                stringValue("ORDER"),
                                "status",
                                stringValue("CANCELLED")
                        ))
                        .build()
        );

        OrderProcessingResult result = adapter.complete(
                ORDER_ID,
                EVENT_ID,
                COMPLETED_AT
        );

        assertEquals(
                OrderProcessingResult.INVALID_STATUS,
                result
        );
    }

    @Test
    void shouldRejectInvalidEntityType() {

        simulateConditionalFailure();

        when(dynamoDbClient.getItem(
                any(GetItemRequest.class)
        )).thenReturn(
                GetItemResponse.builder()
                        .item(Map.of(
                                "entityType",
                                stringValue("OUTBOX"),
                                "status",
                                stringValue("COMPLETED")
                        ))
                        .build()
        );

        OrderProcessingResult result = adapter.complete(
                ORDER_ID,
                EVENT_ID,
                COMPLETED_AT
        );

        assertEquals(
                OrderProcessingResult.INVALID_STATUS,
                result
        );
    }

    @Test
    void shouldUseConsistentReadAfterConditionalFailure() {

        simulateConditionalFailure();

        when(dynamoDbClient.getItem(
                any(GetItemRequest.class)
        )).thenReturn(
                GetItemResponse.builder().build()
        );

        adapter.complete(
                ORDER_ID,
                EVENT_ID,
                COMPLETED_AT
        );

        ArgumentCaptor<GetItemRequest> captor =
                ArgumentCaptor.forClass(
                        GetItemRequest.class
                );

        verify(dynamoDbClient)
                .getItem(captor.capture());

        GetItemRequest request = captor.getValue();

        assertTrue(request.consistentRead());

        assertEquals(TABLE_NAME, request.tableName());

        assertEquals(
                "ORDER#" + ORDER_ID,
                request.key().get("PK").s()
        );

        assertEquals(
                "METADATA",
                request.key().get("SK").s()
        );
    }

    @Test
    void shouldPropagateDynamoDbUpdateFailure() {

        AwsServiceException failure =
                DynamoDbException.builder()
                        .message("DynamoDB unavailable")
                        .build();

        when(dynamoDbClient.updateItem(
                any(UpdateItemRequest.class)
        )).thenThrow(failure);

        AwsServiceException exception = assertThrows(
                AwsServiceException.class,
                () -> adapter.complete(
                        ORDER_ID,
                        EVENT_ID,
                        COMPLETED_AT
                )
        );

        assertSame(failure, exception);

        verify(dynamoDbClient, never())
                .getItem(any(GetItemRequest.class));
    }

    @Test
    void shouldPropagateDynamoDbReadFailure() {

        simulateConditionalFailure();

        AwsServiceException failure =
                DynamoDbException.builder()
                        .message("DynamoDB read failed")
                        .build();

        when(dynamoDbClient.getItem(
                any(GetItemRequest.class)
        )).thenThrow(failure);

        AwsServiceException exception = assertThrows(
                AwsServiceException.class,
                () -> adapter.complete(
                        ORDER_ID,
                        EVENT_ID,
                        COMPLETED_AT
                )
        );

        assertSame(failure, exception);
    }

    private void simulateConditionalFailure() {

        when(dynamoDbClient.updateItem(
                any(UpdateItemRequest.class)
        )).thenThrow(
                ConditionalCheckFailedException.builder()
                        .message("Condition not satisfied")
                        .build()
        );
    }

    private AttributeValue stringValue(String value) {

        return AttributeValue.builder()
                .s(value)
                .build();
    }
}