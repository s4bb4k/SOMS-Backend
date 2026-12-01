package com.soms.core.application.port.out;
import com.soms.core.domain.model.Order;
import java.util.Optional;
public interface OrderRepositoryPort { Optional<Order> findById(String id); }
