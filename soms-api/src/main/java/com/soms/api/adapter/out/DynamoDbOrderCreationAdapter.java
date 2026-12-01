package com.soms.api.adapter.out;

import com.soms.core.application.port.out.OrderCreationPort;
import com.soms.core.domain.model.Order;
import com.soms.core.domain.model.OutboxEvent;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Repository;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.Put;
import software.amazon.awssdk.services.dynamodb.model.TransactWriteItem;
import software.amazon.awssdk.services.dynamodb.model.TransactWriteItemsRequest;

import java.util.Map;

@Repository
public class DynamoDbOrderCreationAdapter implements OrderCreationPort {

    private final DynamoDbClient dynamoDbClient;
    private final String tableName;

    public DynamoDbOrderCreationAdapter(
            DynamoDbClient dynamoDbClient,
            @Value("${aws.dynamodb.table-name}") String tableName) {

        this.dynamoDbClient = dynamoDbClient;
        this.tableName = tableName;
    }

    @Override
    public void save(Order order, OutboxEvent event) {
        Map<String, AttributeValue> orderItem = Map.of(
                "PK", string("ORDER#" + order.orderId()),
                "SK", string("METADATA"),
                "entityType", string("ORDER"),
                "orderId", string(order.orderId()),
                "customerId", string(order.customerId()),
                "productId", string(order.productId()),
                "quantity", number(order.quantity()),
                "status", string(order.status().name()),
                "version", number(order.version())
        );

        Map<String, AttributeValue> outboxItem = Map.of(
                "PK", string("ORDER#" + event.orderId()),
                "SK", string("OUTBOX#" + event.eventId()),
                "entityType", string("OUTBOX"),
                "eventId", string(event.eventId()),
                "orderId", string(event.orderId()),
                "eventType", string(event.eventType()),
                "status", string(event.status().name()),
                "createdAt", string(event.createdAt().toString())
        );

        Put orderPut = Put.builder()
                .tableName(tableName)
                .item(orderItem)
                .conditionExpression("attribute_not_exists(PK)")
                .build();

        Put outboxPut = Put.builder()
                .tableName(tableName)
                .item(outboxItem)
                .conditionExpression("attribute_not_exists(PK)")
                .build();

        TransactWriteItemsRequest request =
                TransactWriteItemsRequest.builder()
                        .transactItems(
                                TransactWriteItem.builder()
                                        .put(orderPut)
                                        .build(),
                                TransactWriteItem.builder()
                                        .put(outboxPut)
                                        .build()
                        )
                        .build();

        dynamoDbClient.transactWriteItems(request);
    }

    private AttributeValue string(String value) {
        return AttributeValue.builder()
                .s(value)
                .build();
    }

    private AttributeValue number(long value) {
        return AttributeValue.builder()
                .n(String.valueOf(value))
                .build();
    }
}
