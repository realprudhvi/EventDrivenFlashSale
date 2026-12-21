package com.example.eventdrivenflashsale.event;

import com.example.eventdrivenflashsale.entity.SaleOrder;
import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.transaction.event.TransactionalEventListener;

@Configuration
public class OrderEvents {
    private static final String TOPIC = "order-placed";
    private final KafkaTemplate<String, String> kafka;

    public OrderEvents(KafkaTemplate<String, String> kafka) {
        this.kafka = kafka;
    }

    @Bean
    NewTopic orderPlacedTopic() {
        return new NewTopic(TOPIC, 1, (short) 1);
    }

    @TransactionalEventListener
    public void send(SaleOrder order) {
        kafka.send(TOPIC, order.id(), order.id());
    }
}
