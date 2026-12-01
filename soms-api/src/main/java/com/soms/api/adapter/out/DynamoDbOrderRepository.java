package com.soms.api.adapter.out;

import com.soms.core.application.port.out.OrderRepositoryPort;
import com.soms.core.domain.model.Order;
import com.soms.core.domain.model.OrderStatus;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Repository;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.GetItemRequest;

import java.util.Map;
import java.util.Optional;

@Repository
public class DynamoDbOrderRepository implements OrderRepositoryPort {

    private final DynamoDbClient dynamoDbClient;
    private final String tableName;

    public DynamoDbOrderRepository(
            DynamoDbClient dynamoDbClient,
            @Value("${aws.dynamodb.table-name}") String tableName) {

        this.dynamoDbClient = dynamoDbClient;
        this.tableName = tableName;
    }

    @Override
    public Optional<Order> findById(String id) {

        Map<String, AttributeValue> key = Map.of(
                "PK", AttributeValue.builder()
                        .s("ORDER#" + id).build(),
                "SK", AttributeValue.builder()
                        .s("METADATA").build()
        );

        GetItemRequest request = GetItemRequest.builder()
                .tableName(tableName)
                .key(key)
                .consistentRead(true)
                .build();

        var response = dynamoDbClient.getItem(request);

        if (!response.hasItem() || response.item().isEmpty()) {
            return Optional.empty();
        }

        var item = response.item();

        Order order = new Order(
                item.get("orderId").s(),
                item.get("customerId").s(),
                item.get("productId").s(),
                Integer.parseInt(item.get("quantity").n()),
                OrderStatus.valueOf(item.get("status").s()),
                Long.parseLong(item.get("version").n())
        );

        return Optional.of(order);
    }

}
