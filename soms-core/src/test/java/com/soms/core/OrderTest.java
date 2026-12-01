package com.soms.core;
import com.soms.core.domain.model.*;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
class OrderTest {
    @Test void createsPendingOrder() { assertEquals(OrderStatus.PENDING, Order.pending("001", "C001", "P001", 2).status()); }
    @Test void rejectsInvalidQuantity() { assertThrows(IllegalArgumentException.class, () -> Order.pending("001", "C001", "P001", 0)); }
}
