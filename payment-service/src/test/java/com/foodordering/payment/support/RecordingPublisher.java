package com.foodordering.payment.support;

import com.foodordering.payment.messaging.EventPublisher;

import java.util.ArrayList;
import java.util.List;

/** Test double: records published events instead of sending them to RabbitMQ. */
public class RecordingPublisher implements EventPublisher {

    public record Published(String routingKey, String orderId, Object event) {
    }

    public final List<Published> published = new ArrayList<>();

    @Override
    public void publish(String routingKey, String orderId, Object event) {
        published.add(new Published(routingKey, orderId, event));
    }

    public List<String> routingKeys() {
        return published.stream().map(Published::routingKey).toList();
    }

    public long count(String routingKey) {
        return published.stream().filter(p -> p.routingKey().equals(routingKey)).count();
    }
}
