package com.soms.publisher.configuration;

import com.soms.core.application.port.in.PublishOutboxEventUseCase;
import com.soms.core.application.port.out.EventPublisherPort;
import com.soms.core.application.port.out.OutboxRepositoryPort;
import com.soms.core.application.service.PublishOutboxEventService;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.json.JsonMapper;

@Configuration
public class BeanConfiguration {

    @Bean
    public ObjectMapper objectMapper() {

        return JsonMapper.builder().build();
    }

    @Bean
    public PublishOutboxEventUseCase publishOutboxEventUseCase(
            EventPublisherPort eventPublisherPort,
            OutboxRepositoryPort outboxRepositoryPort
    ) {

        return new PublishOutboxEventService(
                eventPublisherPort,
                outboxRepositoryPort
        );
    }
}