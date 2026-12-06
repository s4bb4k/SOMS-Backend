package com.soms.core.application.port.in;

import com.soms.core.domain.model.OrderProcessingResult;

public interface ProcessOrderUseCase {

    OrderProcessingResult process(
            String orderId,
            String eventId
    );

}