package com.soms.core.application.port.in;
import com.soms.core.domain.model.Order;
import java.util.Optional;
public interface GetOrderUseCase { Optional<Order> findById(String id); }
