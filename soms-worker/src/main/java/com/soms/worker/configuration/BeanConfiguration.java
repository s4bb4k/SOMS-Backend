package com.soms.worker.configuration;

import com.soms.core.application.port.in.ProcessOrderUseCase;
import com.soms.core.application.port.out.OrderProcessingPort;
import com.soms.core.application.service.ProcessOrderService;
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
    public ProcessOrderUseCase processOrderUseCase(
            OrderProcessingPort orderProcessingPort
    ) {

        return new ProcessOrderService(
                orderProcessingPort
        );
    }
}