package com.sam.profile.config;

import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;

@Configuration
public class KafkaTopicConfig {
    @Bean
    NewTopic registrationDltTopic(
            @Value("${app.kafka.topic-partitions:3}")
            int partitions,
            @Value("${app.kafka.topic-replicas:1}")
            int replicas,
            @Value("${app.kafka.registration-dlt-topic:user.registered.v1.dlt}")
            String name) {
        return TopicBuilder.name(name).partitions(partitions).replicas(replicas).build();
    }
}
