package com.soms.worker.adapter.out.persistence.dynamodb;

import com.soms.core.application.port.out.OrderProcessingPort;
import com.soms.core.domain.model.OrderProcessingResult;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Repository;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.ConditionalCheckFailedException;
import software.amazon.awssdk.services.dynamodb.model.GetItemRequest;
import software.amazon.awssdk.services.dynamodb.model.GetItemResponse;
import software.amazon.awssdk.services.dynamodb.model.UpdateItemRequest;

import java.time.Instant;
import java.util.Map;

@Repository
public class DynamoDbOrderProcessingAdapter
        implements OrderProcessingPort {

    private static final Logger log =
            LoggerFactory.getLogger(
                    DynamoDbOrderProcessingAdapter.class
            );

    private final DynamoDbClient dynamoDbClient;
    private final String tableName;

    public DynamoDbOrderProcessingAdapter(
            DynamoDbClient dynamoDbClient,
            @Value("${aws.dynamodb.table-name}")
            String tableName
    ) {
        this.dynamoDbClient = dynamoDbClient;
        this.tableName = tableName;
    }

    @Override
    public OrderProcessingResult complete(
            String orderId,
            String eventId,
            Instant completedAt
    ) {

        Map<String, AttributeValue> key = buildKey(orderId);

        UpdateItemRequest request = UpdateItemRequest.builder()
                .tableName(tableName)
                .key(key)
                .updateExpression(
                        "SET #status = :completed, " +
                                "#version = #version + :increment, " +
                                "completedAt = :completedAt, " +
                                "processedEventId = :eventId"
                )
                .conditionExpression(
                        "attribute_exists(PK) " +
                                "AND entityType = :orderType " +
                                "AND #status = :pending " +
                                "AND attribute_exists(#version)"
                )
                .expressionAttributeNames(Map.of(
                        "#status", "status",
                        "#version", "version"
                ))
                .expressionAttributeValues(Map.of(
                        ":completed", stringValue("COMPLETED"),
                        ":pending", stringValue("PENDING"),
                        ":orderType", stringValue("ORDER"),
                        ":increment", numberValue(1),
                        ":completedAt",
                        stringValue(completedAt.toString()),
                        ":eventId", stringValue(eventId)
                ))
                .build();

        try {

            dynamoDbClient.updateItem(request);

            log.info(
                    "Order completed successfully. " +
                            "orderId={}, eventId={}",
                    orderId,
                    eventId
            );

            return OrderProcessingResult.COMPLETED;

        } catch (ConditionalCheckFailedException exception) {

            return resolveConditionalFailure(
                    orderId,
                    eventId,
                    key
            );
        }
    }

    private OrderProcessingResult resolveConditionalFailure(
            String orderId,
            String eventId,
            Map<String, AttributeValue> key
    ) {

        GetItemRequest request = GetItemRequest.builder()
                .tableName(tableName)
                .key(key)
                .consistentRead(true)
                .build();

        GetItemResponse response =
                dynamoDbClient.getItem(request);

        if (!response.hasItem() || response.item().isEmpty()) {

            log.warn(
                    "Order not found. orderId={}, eventId={}",
                    orderId,
                    eventId
            );

            return OrderProcessingResult.NOT_FOUND;
        }

        Map<String, AttributeValue> item = response.item();

        String entityType = getString(item, "entityType");
        String status = getString(item, "status");

        if ("ORDER".equals(entityType)
                && "COMPLETED".equals(status)) {

            log.info(
                    "Order already completed. " +
                            "orderId={}, eventId={}",
                    orderId,
                    eventId
            );

            return OrderProcessingResult.ALREADY_COMPLETED;
        }

        log.warn(
                "Order cannot be completed. " +
                        "orderId={}, eventId={}, status={}",
                orderId,
                eventId,
                status
        );

        return OrderProcessingResult.INVALID_STATUS;
    }

    private Map<String, AttributeValue> buildKey(
            String orderId
    ) {

        return Map.of(
                "PK", stringValue("ORDER#" + orderId),
                "SK", stringValue("METADATA")
        );
    }

    private AttributeValue stringValue(String value) {

        return AttributeValue.builder()
                .s(value)
                .build();
    }

    private AttributeValue numberValue(long value) {

        return AttributeValue.builder()
                .n(Long.toString(value))
                .build();
    }

    private String getString(
            Map<String, AttributeValue> item,
            String attribute
    ) {

        AttributeValue value = item.get(attribute);

        return value != null ? value.s() : null;
    }
}