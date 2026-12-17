package com.yallafood.restaurantservice.messaging;

import com.yallafood.restaurantservice.config.RabbitMQConfiguration;
import org.springframework.amqp.core.MessageDeliveryMode;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Service;

@Service
public class RestaurantEventPublisher {

    private final RabbitTemplate rabbitTemplate;

    public RestaurantEventPublisher(RabbitTemplate rabbitTemplate) {
        this.rabbitTemplate = rabbitTemplate;
    }

    public void publish(String routingKey, String message) {
        rabbitTemplate.convertAndSend(
                RabbitMQConfiguration.EVENTS_EXCHANGE,
                routingKey,
                message,
                outgoing -> {
                    outgoing.getMessageProperties().setDeliveryMode(MessageDeliveryMode.PERSISTENT);
                    return outgoing;
                });
    }
}
