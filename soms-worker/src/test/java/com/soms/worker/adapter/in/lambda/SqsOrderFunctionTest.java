package com.soms.worker.adapter.in.lambda;

import com.amazonaws.services.lambda.runtime.events.SQSEvent;
import com.amazonaws.services.lambda.runtime.events.SQSBatchResponse;
import com.soms.core.application.port.in.ProcessOrderUseCase;
import com.soms.core.domain.model.OrderProcessingResult;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import tools.jackson.databind.json.JsonMapper;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class SqsOrderFunctionTest {

    private static final String ORDER_ID = "ORDER-001";
    private static final String EVENT_ID = "EVENT-001";
    private static final String MESSAGE_ID = "MESSAGE-001";

    @Mock
    private ProcessOrderUseCase processOrderUseCase;

    private SqsOrderFunction function;

    @BeforeEach
    void setUp() {

        function = new SqsOrderFunction(
                processOrderUseCase,
                JsonMapper.builder().build()
        );
    }

    @Test
    void shouldProcessValidOrderCreatedEvent() {

        when(processOrderUseCase.process(
                ORDER_ID,
                EVENT_ID
        )).thenReturn(OrderProcessingResult.COMPLETED);

        SQSBatchResponse response = function.apply(
                createEvent(
                        createMessage(
                                MESSAGE_ID,
                                validBody(ORDER_ID, EVENT_ID)
                        )
                )
        );

        assertTrue(response.getBatchItemFailures().isEmpty());

        verify(processOrderUseCase, times(1))
                .process(ORDER_ID, EVENT_ID);
    }

    @Test
    void shouldAcceptAlreadyCompletedOrder() {

        when(processOrderUseCase.process(
                ORDER_ID,
                EVENT_ID
        )).thenReturn(
                OrderProcessingResult.ALREADY_COMPLETED
        );

        SQSBatchResponse response = function.apply(
                createEvent(
                        createMessage(
                                MESSAGE_ID,
                                validBody(ORDER_ID, EVENT_ID)
                        )
                )
        );

        assertTrue(response.getBatchItemFailures().isEmpty());

        verify(processOrderUseCase)
                .process(ORDER_ID, EVENT_ID);
    }

    @Test
    void shouldReportFailureWhenOrderDoesNotExist() {

        when(processOrderUseCase.process(
                ORDER_ID,
                EVENT_ID
        )).thenReturn(OrderProcessingResult.NOT_FOUND);

        SQSBatchResponse response = function.apply(
                createEvent(
                        createMessage(
                                MESSAGE_ID,
                                validBody(ORDER_ID, EVENT_ID)
                        )
                )
        );

        assertSingleFailure(response, MESSAGE_ID);
    }

    @Test
    void shouldReportFailureForInvalidOrderStatus() {

        when(processOrderUseCase.process(
                ORDER_ID,
                EVENT_ID
        )).thenReturn(
                OrderProcessingResult.INVALID_STATUS
        );

        SQSBatchResponse response = function.apply(
                createEvent(
                        createMessage(
                                MESSAGE_ID,
                                validBody(ORDER_ID, EVENT_ID)
                        )
                )
        );

        assertSingleFailure(response, MESSAGE_ID);
    }

    @Test
    void shouldReportFailureForInvalidJson() {

        SQSBatchResponse response = function.apply(
                createEvent(
                        createMessage(
                                MESSAGE_ID,
                                "{invalid-json"
                        )
                )
        );

        assertSingleFailure(response, MESSAGE_ID);

        verifyNoInteractions(processOrderUseCase);
    }

    @Test
    void shouldReportFailureForEmptyBody() {

        SQSBatchResponse response = function.apply(
                createEvent(
                        createMessage(MESSAGE_ID, " ")
                )
        );

        assertSingleFailure(response, MESSAGE_ID);

        verifyNoInteractions(processOrderUseCase);
    }

    @Test
    void shouldRejectUnsupportedEventSource() {

        String body = validBody(ORDER_ID, EVENT_ID)
                .replace("soms.orders", "unknown.source");

        SQSBatchResponse response = function.apply(
                createEvent(
                        createMessage(MESSAGE_ID, body)
                )
        );

        assertSingleFailure(response, MESSAGE_ID);

        verifyNoInteractions(processOrderUseCase);
    }

    @Test
    void shouldRejectUnsupportedEventType() {

        String body = validBody(ORDER_ID, EVENT_ID)
                .replace("ORDER_CREATED", "ORDER_CANCELLED");

        SQSBatchResponse response = function.apply(
                createEvent(
                        createMessage(MESSAGE_ID, body)
                )
        );

        assertSingleFailure(response, MESSAGE_ID);

        verifyNoInteractions(processOrderUseCase);
    }

    @Test
    void shouldRejectMissingOrderId() {

        SQSBatchResponse response = function.apply(
                createEvent(
                        createMessage(
                                MESSAGE_ID,
                                validBody("", EVENT_ID)
                        )
                )
        );

        assertSingleFailure(response, MESSAGE_ID);

        verifyNoInteractions(processOrderUseCase);
    }

    @Test
    void shouldRejectMissingEventId() {

        SQSBatchResponse response = function.apply(
                createEvent(
                        createMessage(
                                MESSAGE_ID,
                                validBody(ORDER_ID, "")
                        )
                )
        );

        assertSingleFailure(response, MESSAGE_ID);

        verifyNoInteractions(processOrderUseCase);
    }

    @Test
    void shouldReportPersistenceFailure() {

        when(processOrderUseCase.process(
                ORDER_ID,
                EVENT_ID
        )).thenThrow(
                new IllegalStateException(
                        "DynamoDB unavailable"
                )
        );

        SQSBatchResponse response = function.apply(
                createEvent(
                        createMessage(
                                MESSAGE_ID,
                                validBody(ORDER_ID, EVENT_ID)
                        )
                )
        );

        assertSingleFailure(response, MESSAGE_ID);
    }

    @Test
    void shouldReportOnlyFailedMessagesInBatch() {

        when(processOrderUseCase.process(
                "ORDER-001",
                "EVENT-001"
        )).thenReturn(OrderProcessingResult.COMPLETED);

        when(processOrderUseCase.process(
                "ORDER-002",
                "EVENT-002"
        )).thenThrow(
                new IllegalStateException(
                        "Temporary persistence failure"
                )
        );

        when(processOrderUseCase.process(
                "ORDER-003",
                "EVENT-003"
        )).thenReturn(
                OrderProcessingResult.ALREADY_COMPLETED
        );

        SQSEvent event = createEvent(
                createMessage(
                        "MESSAGE-001",
                        validBody("ORDER-001", "EVENT-001")
                ),
                createMessage(
                        "MESSAGE-002",
                        validBody("ORDER-002", "EVENT-002")
                ),
                createMessage(
                        "MESSAGE-003",
                        validBody("ORDER-003", "EVENT-003")
                )
        );

        SQSBatchResponse response = function.apply(event);

        assertSingleFailure(response, "MESSAGE-002");

        verify(processOrderUseCase)
                .process("ORDER-001", "EVENT-001");

        verify(processOrderUseCase)
                .process("ORDER-002", "EVENT-002");

        verify(processOrderUseCase)
                .process("ORDER-003", "EVENT-003");

        verifyNoMoreInteractions(processOrderUseCase);
    }

    @Test
    void shouldHandleEmptyBatch() {

        SQSBatchResponse response = function.apply(
                createEvent()
        );

        assertTrue(response.getBatchItemFailures().isEmpty());

        verifyNoInteractions(processOrderUseCase);
    }

    @Test
    void shouldHandleNullEvent() {

        SQSBatchResponse response = function.apply(null);

        assertTrue(response.getBatchItemFailures().isEmpty());

        verifyNoInteractions(processOrderUseCase);
    }

    private SQSEvent createEvent(
            SQSEvent.SQSMessage... messages
    ) {

        SQSEvent event = new SQSEvent();

        event.setRecords(List.of(messages));

        return event;
    }

    private SQSEvent.SQSMessage createMessage(
            String messageId,
            String body
    ) {

        SQSEvent.SQSMessage message =
                new SQSEvent.SQSMessage();

        message.setMessageId(messageId);
        message.setBody(body);

        return message;
    }

    private void assertSingleFailure(
            SQSBatchResponse response,
            String expectedMessageId
    ) {

        assertEquals(
                1,
                response.getBatchItemFailures().size()
        );

        assertEquals(
                expectedMessageId,
                response.getBatchItemFailures()
                        .get(0)
                        .getItemIdentifier()
        );
    }

    private String validBody(
            String orderId,
            String eventId
    ) {

        return """
                {
                  "version": "0",
                  "id": "EVENTBRIDGE-001",
                  "detail-type": "ORDER_CREATED",
                  "source": "soms.orders",
                  "detail": {
                    "eventType": "ORDER_CREATED",
                    "eventId": "%s",
                    "orderId": "%s",
                    "createdAt": "2026-12-05T23:00:00Z"
                  }
                }
                """.formatted(eventId, orderId);
    }
}