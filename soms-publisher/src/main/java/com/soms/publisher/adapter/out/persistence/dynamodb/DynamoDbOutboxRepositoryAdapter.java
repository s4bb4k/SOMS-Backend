package com.soms.publisher.adapter.out.persistence.dynamodb;

import com.soms.core.application.port.out.OutboxRepositoryPort;
import com.soms.core.domain.model.OutboxEvent;
import com.soms.core.domain.model.OutboxStatus;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Repository;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.GetItemRequest;
import software.amazon.awssdk.services.dynamodb.model.UpdateItemRequest;

import java.time.Instant;
import java.util.Map;
import java.util.Optional;

@Repository
public class DynamoDbOutboxRepositoryAdapter
        implements OutboxRepositoryPort {

    private final DynamoDbClient dynamoDbClient;
    private final String tableName;

    public DynamoDbOutboxRepositoryAdapter(
            DynamoDbClient dynamoDbClient,
            @Value("${aws.dynamodb.table-name}") String tableName
    ) {
        this.dynamoDbClient = dynamoDbClient;
        this.tableName = tableName;
    }

    @Override
    public Optional<OutboxEvent> findById(
            String orderId,
            String eventId
    ) {

        GetItemRequest request = GetItemRequest.builder()
                .tableName(tableName)
                .key(buildKey(orderId, eventId))
                .consistentRead(true)
                .build();

        Map<String, AttributeValue> item =
                dynamoDbClient.getItem(request).item();

        if (item == null || item.isEmpty()) {
            return Optional.empty();
        }

        return Optional.of(mapToDomain(item));
    }

    @Override
    public void markAsPublished(
            String orderId,
            String eventId
    ) {

        UpdateItemRequest request = UpdateItemRequest.builder()
                .tableName(tableName)
                .key(buildKey(orderId, eventId))
                .updateExpression(
                        "SET #status = :published, publishedAt = :publishedAt"
                )
                .conditionExpression(
                        "attribute_exists(PK) AND #status = :pending"
                )
                .expressionAttributeNames(Map.of(
                        "#status", "status"
                ))
                .expressionAttributeValues(Map.of(
                        ":published", stringValue("PUBLISHED"),
                        ":pending", stringValue("PENDING"),
                        ":publishedAt", stringValue(Instant.now().toString())
                ))
                .build();

        dynamoDbClient.updateItem(request);
    }

    private Map<String, AttributeValue> buildKey(
            String orderId,
            String eventId
    ) {

        return Map.of(
                "PK", stringValue("ORDER#" + orderId),
                "SK", stringValue("OUTBOX#" + eventId)
        );
    }

    private OutboxEvent mapToDomain(
            Map<String, AttributeValue> item
    ) {

        return new OutboxEvent(
                item.get("eventId").s(),
                item.get("orderId").s(),
                item.get("eventType").s(),
                OutboxStatus.valueOf(item.get("status").s()),
                Instant.parse(item.get("createdAt").s())
        );
    }

    private AttributeValue stringValue(String value) {

        return AttributeValue.builder()
                .s(value)
                .build();
    }
}