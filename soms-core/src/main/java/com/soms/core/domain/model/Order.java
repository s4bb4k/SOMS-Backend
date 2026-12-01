package com.soms.core.domain.model;

public record Order(String orderId, String customerId, String productId, int quantity, OrderStatus status,
                    long version) {
    public Order {
        if (orderId == null || orderId.isBlank() || customerId == null || customerId.isBlank() || productId == null || productId.isBlank() || quantity <= 0 || status == null || version < 1)
            throw new IllegalArgumentException("Invalid order");
    }

    public static Order pending(String id, String customer, String product, int quantity) {
        return new Order(id, customer, product, quantity, OrderStatus.PENDING, 1);
    }
}
