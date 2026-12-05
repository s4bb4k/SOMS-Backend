package com.soms.publisher.adapter.in.lambda;

import com.amazonaws.services.lambda.runtime.events.DynamodbEvent;
import com.amazonaws.services.lambda.runtime.events.models.dynamodb.AttributeValue;
import com.soms.core.application.port.in.PublishOutboxEventUseCase;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.function.Consumer;

@Component("dynamoDbStreamFunction")
public class DynamoDbStreamFunction
        implements Consumer<DynamodbEvent> {

    private static final Logger log =
            LoggerFactory.getLogger(DynamoDbStreamFunction.class);

    private final PublishOutboxEventUseCase publishOutboxEventUseCase;

    public DynamoDbStreamFunction(
            PublishOutboxEventUseCase publishOutboxEventUseCase
    ) {
        this.publishOutboxEventUseCase = publishOutboxEventUseCase;
    }

    @Override
    public void accept(DynamodbEvent event) {

        if (event == null || event.getRecords() == null) {
            return;
        }

        log.info(
                "Received {} DynamoDB stream records",
                event.getRecords().size()
        );

        for (DynamodbEvent.DynamodbStreamRecord record
                : event.getRecords()) {

            processRecord(record);
        }
    }

    private void processRecord(
            DynamodbEvent.DynamodbStreamRecord record
    ) {

        if (!"INSERT".equals(record.getEventName())) {
            return;
        }

        if (record.getDynamodb() == null) {
            return;
        }

        Map<String, AttributeValue> image =
                record.getDynamodb().getNewImage();

        if (image == null || image.isEmpty()) {
            return;
        }

        String entityType = getString(image, "entityType");
        String eventType = getString(image, "eventType");
        String status = getString(image, "status");

        if (!"OUTBOX".equals(entityType)
                || !"ORDER_CREATED".equals(eventType)
                || !"PENDING".equals(status)) {
            return;
        }

        String orderId = getString(image, "orderId");
        String eventId = getString(image, "eventId");

        if (orderId == null || orderId.isBlank()
                || eventId == null || eventId.isBlank()) {

            throw new IllegalArgumentException(
                    "Invalid Outbox stream record"
            );
        }

        log.info(
                "Processing Outbox event. orderId={}, eventId={}",
                orderId,
                eventId
        );

        publishOutboxEventUseCase.publish(orderId, eventId);

        log.info(
                "Outbox event processed. orderId={}, eventId={}",
                orderId,
                eventId
        );
    }

    private String getString(
            Map<String, AttributeValue> image,
            String attributeName
    ) {

        AttributeValue attribute = image.get(attributeName);

        return attribute != null ? attribute.getS() : null;
    }
}