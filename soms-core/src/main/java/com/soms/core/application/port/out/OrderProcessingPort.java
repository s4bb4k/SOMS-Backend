package com.soms.core.application.port.out;

import com.soms.core.domain.model.OrderProcessingResult;

import java.time.Instant;

public interface OrderProcessingPort {

    OrderProcessingResult complete(
            String orderId,
            String eventId,
            Instant completedAt
    );

}