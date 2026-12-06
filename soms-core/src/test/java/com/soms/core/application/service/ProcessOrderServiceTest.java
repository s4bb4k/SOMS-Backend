package com.soms.core.application.service;

import com.soms.core.application.port.out.OrderProcessingPort;
import com.soms.core.domain.model.OrderProcessingResult;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ProcessOrderServiceTest {

    private static final String ORDER_ID = "ORDER-001";
    private static final String EVENT_ID = "EVENT-001";

    @Mock
    private OrderProcessingPort orderProcessingPort;

    private ProcessOrderService service;

    @BeforeEach
    void setUp() {
        service = new ProcessOrderService(orderProcessingPort);
    }

    @Test
    void shouldCompletePendingOrder() {

        when(orderProcessingPort.complete(
                eq(ORDER_ID),
                eq(EVENT_ID),
                any(Instant.class)
        )).thenReturn(OrderProcessingResult.COMPLETED);

        OrderProcessingResult result =
                service.process(ORDER_ID, EVENT_ID);

        assertEquals(
                OrderProcessingResult.COMPLETED,
                result
        );

        verify(orderProcessingPort, times(1))
                .complete(
                        eq(ORDER_ID),
                        eq(EVENT_ID),
                        any(Instant.class)
                );
    }

    @Test
    void shouldRecognizeAlreadyCompletedOrder() {

        when(orderProcessingPort.complete(
                eq(ORDER_ID),
                eq(EVENT_ID),
                any(Instant.class)
        )).thenReturn(
                OrderProcessingResult.ALREADY_COMPLETED
        );

        OrderProcessingResult result =
                service.process(ORDER_ID, EVENT_ID);

        assertEquals(
                OrderProcessingResult.ALREADY_COMPLETED,
                result
        );

        verify(orderProcessingPort, times(1))
                .complete(
                        eq(ORDER_ID),
                        eq(EVENT_ID),
                        any(Instant.class)
                );
    }

    @Test
    void shouldReturnNotFoundWhenOrderDoesNotExist() {

        when(orderProcessingPort.complete(
                eq(ORDER_ID),
                eq(EVENT_ID),
                any(Instant.class)
        )).thenReturn(OrderProcessingResult.NOT_FOUND);

        OrderProcessingResult result =
                service.process(ORDER_ID, EVENT_ID);

        assertEquals(
                OrderProcessingResult.NOT_FOUND,
                result
        );
    }

    @Test
    void shouldReturnInvalidStatus() {

        when(orderProcessingPort.complete(
                eq(ORDER_ID),
                eq(EVENT_ID),
                any(Instant.class)
        )).thenReturn(
                OrderProcessingResult.INVALID_STATUS
        );

        OrderProcessingResult result =
                service.process(ORDER_ID, EVENT_ID);

        assertEquals(
                OrderProcessingResult.INVALID_STATUS,
                result
        );
    }

    @Test
    void shouldRejectNullOrderId() {

        assertThrows(
                IllegalArgumentException.class,
                () -> service.process(null, EVENT_ID)
        );

        verifyNoInteractions(orderProcessingPort);
    }

    @Test
    void shouldRejectBlankOrderId() {

        assertThrows(
                IllegalArgumentException.class,
                () -> service.process(" ", EVENT_ID)
        );

        verifyNoInteractions(orderProcessingPort);
    }

    @Test
    void shouldRejectNullEventId() {

        assertThrows(
                IllegalArgumentException.class,
                () -> service.process(ORDER_ID, null)
        );

        verifyNoInteractions(orderProcessingPort);
    }

    @Test
    void shouldRejectBlankEventId() {

        assertThrows(
                IllegalArgumentException.class,
                () -> service.process(ORDER_ID, " ")
        );

        verifyNoInteractions(orderProcessingPort);
    }

    @Test
    void shouldPropagatePersistenceFailure() {

        when(orderProcessingPort.complete(
                eq(ORDER_ID),
                eq(EVENT_ID),
                any(Instant.class)
        )).thenThrow(
                new IllegalStateException(
                        "Persistence unavailable"
                )
        );

        IllegalStateException exception = assertThrows(
                IllegalStateException.class,
                () -> service.process(ORDER_ID, EVENT_ID)
        );

        assertEquals(
                "Persistence unavailable",
                exception.getMessage()
        );
    }
}