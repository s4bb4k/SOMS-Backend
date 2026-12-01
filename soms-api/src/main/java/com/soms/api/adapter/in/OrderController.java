
package com.soms.api.adapter.in;

import com.soms.api.dto.CreateOrderRequest;
import com.soms.core.application.command.CreateOrderCommand;
import com.soms.core.application.port.in.CreateOrderUseCase;
import com.soms.core.application.port.in.GetOrderUseCase;
import com.soms.core.domain.model.Order;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.net.URI;

@RestController
@RequestMapping("/orders")
public class OrderController {

    private final GetOrderUseCase getOrderUseCase;
    private final CreateOrderUseCase createOrderUseCase;


    public OrderController(
            GetOrderUseCase getOrderUseCase,
            CreateOrderUseCase createOrderUseCase) {

        this.getOrderUseCase = getOrderUseCase;
        this.createOrderUseCase = createOrderUseCase;
    }

    @GetMapping("/{id}")
    public ResponseEntity<Order> findById(
            @PathVariable("id") String id) {

        return getOrderUseCase.findById(id)
                .map(ResponseEntity::ok)
                .orElseGet(() ->
                        ResponseEntity.notFound().build()
                );
    }

    @PostMapping
    public ResponseEntity<Order> create(@RequestBody CreateOrderRequest request) {

        CreateOrderCommand command;

        try {
            command = new CreateOrderCommand(
                    request.customerId(),
                    request.productId(),
                    request.quantity()
            );
        } catch (IllegalArgumentException exception) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    exception.getMessage(),
                    exception
            );
        }

        Order order = createOrderUseCase.create(command);

        return ResponseEntity.accepted()
                .location(URI.create("/orders/" + order.orderId()))
                .body(order);
    }
}
