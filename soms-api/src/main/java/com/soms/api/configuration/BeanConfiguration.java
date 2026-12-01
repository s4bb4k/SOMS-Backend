
package com.soms.api.configuration;

import com.soms.core.application.port.in.GetOrderUseCase;
import com.soms.core.application.port.in.CreateOrderUseCase;
import com.soms.core.application.port.out.OrderRepositoryPort;
import com.soms.core.application.port.out.OrderCreationPort;
import com.soms.core.application.service.GetOrderService;
import com.soms.core.application.service.CreateOrderService;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class BeanConfiguration {

    @Bean
    public GetOrderUseCase getOrderUseCase(
            OrderRepositoryPort repository) {

        return new GetOrderService(repository);
    }

    @Bean
    public CreateOrderUseCase createOrderUseCase(
            OrderCreationPort orderCreationPort) {

        return new CreateOrderService(orderCreationPort);
    }
}
