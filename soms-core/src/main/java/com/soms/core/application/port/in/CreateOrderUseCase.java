package com.soms.core.application.port.in;

import com.soms.core.application.command.CreateOrderCommand;
import com.soms.core.domain.model.Order;

public interface CreateOrderUseCase {
    Order create(CreateOrderCommand command);
}
