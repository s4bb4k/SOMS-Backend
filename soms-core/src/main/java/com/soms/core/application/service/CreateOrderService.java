package com.soms.core.application.service;

import com.soms.core.application.command.CreateOrderCommand;
import com.soms.core.application.port.in.CreateOrderUseCase;
import com.soms.core.application.port.out.OrderCreationPort;
import com.soms.core.domain.model.Order;
import com.soms.core.domain.model.OrderStatus;
import com.soms.core.domain.model.OutboxEvent;
import com.soms.core.domain.model.OutboxStatus;

import java.time.Instant;
import java.util.UUID;

public class CreateOrderService implements CreateOrderUseCase {

    private final OrderCreationPort orderCreationPort;

    public CreateOrderService(
            OrderCreationPort orderCreationPort) {
        this.orderCreationPort = orderCreationPort;
    }

    @Override
    public Order create(CreateOrderCommand command) {
        String orderId = UUID.randomUUID().toString();

        Order order = new Order(
                orderId,
                command.customerId(),
                command.productId(),
                command.quantity(),
                OrderStatus.PENDING,
                1L
        );

        OutboxEvent event = new OutboxEvent(
                UUID.randomUUID().toString(),
                orderId,
                "ORDER_CREATED",
                OutboxStatus.PENDING,
                Instant.now()
        );

        orderCreationPort.save(order, event);

        return order;
    }
}
