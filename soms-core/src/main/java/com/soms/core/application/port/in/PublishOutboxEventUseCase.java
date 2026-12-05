package com.soms.core.application.port.in;

public interface PublishOutboxEventUseCase {

    void publish(String orderId, String eventId);

}
