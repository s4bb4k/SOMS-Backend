package com.soms.core.application.service;

import com.soms.core.application.port.in.ProcessOrderUseCase;
import com.soms.core.application.port.out.OrderProcessingPort;
import com.soms.core.domain.model.OrderProcessingResult;

import java.time.Instant;
import java.util.Objects;

public class ProcessOrderService implements ProcessOrderUseCase {

    private final OrderProcessingPort orderProcessingPort;

    public ProcessOrderService(
            OrderProcessingPort orderProcessingPort
    ) {
        this.orderProcessingPort = Objects.requireNonNull(
                orderProcessingPort,
                "OrderProcessingPort is required"
        );
    }

    @Override
    public OrderProcessingResult process(
            String orderId,
            String eventId
    ) {

        if (orderId == null || orderId.isBlank()) {
            throw new IllegalArgumentException(
                    "Order ID is required"
            );
        }

        if (eventId == null || eventId.isBlank()) {
            throw new IllegalArgumentException(
                    "Event ID is required"
            );
        }

        return orderProcessingPort.complete(
                orderId,
                eventId,
                Instant.now()
        );
    }
}