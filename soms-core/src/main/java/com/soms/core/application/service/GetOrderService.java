package com.soms.core.application.service;
import com.soms.core.application.port.in.GetOrderUseCase;
import com.soms.core.application.port.out.OrderRepositoryPort;
import com.soms.core.domain.model.Order;
import java.util.Optional;
public record GetOrderService(OrderRepositoryPort repository) implements GetOrderUseCase {
    public Optional<Order> findById(String id) { return repository.findById(id); }
}
