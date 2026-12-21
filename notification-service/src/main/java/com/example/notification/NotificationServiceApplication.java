package com.example.notification;

import org.apache.kafka.clients.admin.NewTopic;
import org.apache.kafka.common.TopicPartition;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.listener.DeadLetterPublishingRecoverer;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.util.backoff.FixedBackOff;

import java.util.UUID;

@SpringBootApplication
public class NotificationServiceApplication {
    private static final Logger log = LoggerFactory.getLogger(NotificationServiceApplication.class);
    private static final String TOPIC = "order-placed";
    private static final String DLT = TOPIC + ".DLT";

    public static void main(String[] args) {
        SpringApplication.run(NotificationServiceApplication.class, args);
    }

    @KafkaListener(topics = TOPIC)
    public void receive(String message) {
        UUID orderId = UUID.fromString(message);
        log.info("Notification Service: order event received {}", orderId);
    }

    @Bean
    NewTopic orderPlacedDeadLetterTopic() {
        return new NewTopic(DLT, 1, (short) 1);
    }

    @Bean
    DefaultErrorHandler kafkaErrorHandler(KafkaTemplate<String, String> kafka) {
        var recoverer = new DeadLetterPublishingRecoverer(kafka,
                (record, error) -> new TopicPartition(DLT, record.partition()));
        return new DefaultErrorHandler(recoverer, new FixedBackOff(1000, 2));
    }
}
