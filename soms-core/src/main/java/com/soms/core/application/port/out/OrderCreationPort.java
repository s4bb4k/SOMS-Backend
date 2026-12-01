package com.soms.core.application.port.out;

import com.soms.core.domain.model.Order;
import com.soms.core.domain.model.OutboxEvent;

public interface OrderCreationPort {
    void save(Order order, OutboxEvent event);
}
