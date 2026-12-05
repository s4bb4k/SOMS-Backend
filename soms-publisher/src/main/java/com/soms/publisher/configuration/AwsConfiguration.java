package com.soms.publisher.configuration;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import software.amazon.awssdk.auth.credentials.DefaultCredentialsProvider;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.eventbridge.EventBridgeClient;

@Configuration
public class AwsConfiguration {

    @Bean
    public DynamoDbClient dynamoDbClient(
            @Value("${aws.region}") String region
    ) {

        return DynamoDbClient.builder()
                .region(Region.of(region))
                .credentialsProvider(
                        DefaultCredentialsProvider.builder().build()
                )
                .build();
    }

    @Bean
    public EventBridgeClient eventBridgeClient(
            @Value("${aws.region}") String region
    ) {

        return EventBridgeClient.builder()
                .region(Region.of(region))
                .credentialsProvider(
                        DefaultCredentialsProvider.builder().build()
                )
                .build();
    }
}
