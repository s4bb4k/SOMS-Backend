package com.soms.api;

import com.soms.core.application.port.out.OrderCreationPort;
import com.soms.core.domain.model.Order;
import com.soms.core.domain.model.OrderStatus;
import com.soms.core.domain.model.OutboxEvent;
import com.soms.core.domain.model.OutboxStatus;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.GetItemRequest;
import software.amazon.awssdk.services.dynamodb.model.TransactionCanceledException;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
public class DynamoDbOrderCreationIT {

    @Autowired
    private OrderCreationPort orderCreationPort;

    @Autowired
    private DynamoDbClient dynamoDbClient;

    @Value("${aws.dynamodb.table-name}")
    private String tableName;

    @Test
    void shouldRollbackTransactionWhenOrderAlreadyExists() {

        String orderId =
                "0137951d-84cb-4b5f-bba2-738c8a734c0e";

        String eventId = UUID.randomUUID().toString();

        String pk = "ORDER#" + orderId;
        String outboxSk = "OUTBOX#" + eventId;

        // 1. Consultar el pedido original.
        Map<String, AttributeValue> originalOrder =
                getItem(pk, "METADATA");

        assertFalse(originalOrder.isEmpty(),
                "The original order must exist");

        assertTrue(getItem(pk, outboxSk).isEmpty(),
                "The new outbox event must not exist");

        // 2. Preparar un pedido con una clave existente.
        Order duplicatedOrder = new Order(
                orderId,
                "C999",
                "P999",
                99,
                OrderStatus.PENDING,
                1L
        );

        // 3. Preparar un nuevo evento Outbox.
        OutboxEvent newEvent = new OutboxEvent(
                eventId,
                orderId,
                "ORDER_CREATED",
                OutboxStatus.PENDING,
                Instant.now()
        );

        // 4. Ejecutar una transacción que debe fallar.
        TransactionCanceledException exception =
                assertThrows(
                        TransactionCanceledException.class,
                        () -> orderCreationPort.save(
                                duplicatedOrder,
                                newEvent
                        )
                );

        // 5. Verificar la causa de la cancelación.
        assertTrue(
                exception.cancellationReasons()
                        .stream()
                        .anyMatch(reason ->
                                "ConditionalCheckFailed"
                                        .equals(reason.code()))
        );

        // 6. Verificar que el pedido original no cambió.
        Map<String, AttributeValue> currentOrder =
                getItem(pk, "METADATA");

        assertEquals(originalOrder, currentOrder,
                "The original order must remain unchanged");

        // 7. Verificar que el nuevo evento no fue almacenado.
        assertTrue(getItem(pk, outboxSk).isEmpty(),
                "The outbox event must not be persisted");

        System.out.println("Transaction rollback validated");
        System.out.println("Order ID: " + orderId);
        System.out.println("Rejected event ID: " + eventId);
    }

    private Map<String, AttributeValue> getItem(
            String pk,
            String sk) {

        GetItemRequest request = GetItemRequest.builder()
                .tableName(tableName)
                .key(Map.of(
                        "PK", AttributeValue.builder()
                                .s(pk).build(),
                        "SK", AttributeValue.builder()
                                .s(sk).build()
                ))
                .consistentRead(true)
                .build();

        return dynamoDbClient.getItem(request).item();
    }

}
