package com.soms.worker.adapter.in.lambda;

import com.amazonaws.services.lambda.runtime.events.SQSEvent;
import com.amazonaws.services.lambda.runtime.events.SQSBatchResponse;
import com.soms.core.application.port.in.ProcessOrderUseCase;
import com.soms.core.domain.model.OrderProcessingResult;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

@Component("sqsOrderFunction")
public class SqsOrderFunction
        implements Function<SQSEvent, SQSBatchResponse> {

    private static final Logger log =
            LoggerFactory.getLogger(SqsOrderFunction.class);

    private final ProcessOrderUseCase processOrderUseCase;
    private final ObjectMapper objectMapper;

    public SqsOrderFunction(
            ProcessOrderUseCase processOrderUseCase,
            ObjectMapper objectMapper
    ) {
        this.processOrderUseCase = processOrderUseCase;
        this.objectMapper = objectMapper;
    }

    @Override
    public SQSBatchResponse apply(SQSEvent event) {

        List<SQSBatchResponse.BatchItemFailure> failures =
                new ArrayList<>();

        if (event == null || event.getRecords() == null) {
            return new SQSBatchResponse(failures);
        }

        log.info(
                "Received {} SQS messages",
                event.getRecords().size()
        );

        for (SQSEvent.SQSMessage message : event.getRecords()) {

            String messageId = message.getMessageId();

            try {

                processMessage(message);

            } catch (Exception exception) {

                log.error(
                        "Failed to process SQS message. messageId={}",
                        messageId,
                        exception
                );

                failures.add(
                        new SQSBatchResponse.BatchItemFailure(
                                messageId
                        )
                );
            }
        }

        log.info(
                "SQS batch finished. total={}, failed={}",
                event.getRecords().size(),
                failures.size()
        );

        return new SQSBatchResponse(failures);
    }

    private void processMessage(
            SQSEvent.SQSMessage message
    ) throws Exception {

        String body = message.getBody();

        if (body == null || body.isBlank()) {
            throw new IllegalArgumentException(
                    "SQS message body is required"
            );
        }

        JsonNode root = objectMapper.readTree(body);

        if (root == null || !root.isObject()) {
            throw new IllegalArgumentException(
                    "Invalid EventBridge message"
            );
        }

        String source = requiredText(root, "source");

        String detailType = requiredText(
                root,
                "detail-type"
        );

        if (!"soms.orders".equals(source)) {
            throw new IllegalArgumentException(
                    "Unsupported event source: " + source
            );
        }

        if (!"ORDER_CREATED".equals(detailType)) {
            throw new IllegalArgumentException(
                    "Unsupported event type: " + detailType
            );
        }

        JsonNode detail = root.get("detail");

        if (detail == null || !detail.isObject()) {
            throw new IllegalArgumentException(
                    "Event detail is required"
            );
        }

        String orderId = requiredText(detail, "orderId");
        String eventId = requiredText(detail, "eventId");
        String eventType = requiredText(detail, "eventType");

        if (!"ORDER_CREATED".equals(eventType)) {
            throw new IllegalArgumentException(
                    "Invalid detail event type: " + eventType
            );
        }

        log.info(
                "Processing order. orderId={}, eventId={}",
                orderId,
                eventId
        );

        OrderProcessingResult result =
                processOrderUseCase.process(
                        orderId,
                        eventId
                );

        switch (result) {

            case COMPLETED -> log.info(
                    "Order completed. orderId={}, eventId={}",
                    orderId,
                    eventId
            );

            case ALREADY_COMPLETED -> log.info(
                    "Order already completed. orderId={}, eventId={}",
                    orderId,
                    eventId
            );

            case NOT_FOUND -> throw new IllegalStateException(
                    "Order not found: " + orderId
            );

            case INVALID_STATUS -> throw new IllegalStateException(
                    "Invalid order status: " + orderId
            );
        }
    }

    private String requiredText(
            JsonNode node,
            String fieldName
    ) {

        JsonNode value = node.get(fieldName);

        if (value == null
                || !value.isTextual()
                || value.asText().isBlank()) {

            throw new IllegalArgumentException(
                    "Required field is missing or invalid: "
                            + fieldName
            );
        }

        return value.asText();
    }
}