package com.soms.api.dto;

public record CreateOrderRequest(
        String customerId,
        String productId,
        int quantity
) {
}
