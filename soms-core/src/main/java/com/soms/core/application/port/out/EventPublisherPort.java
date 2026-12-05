package com.soms.core.application.port.out;

import com.soms.core.domain.model.OutboxEvent;

public interface EventPublisherPort {

    void publish(OutboxEvent event);

}
