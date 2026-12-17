package com.yallafood.restaurantservice.messaging;

import com.yallafood.restaurantservice.config.RabbitMQConfiguration;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.rabbit.core.RabbitTemplate;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

class RestaurantEventPublisherTests {

    @Test
    void publishesRestaurantEventToTopicExchange() {
        RabbitTemplate rabbitTemplate = mock(RabbitTemplate.class);
        RestaurantEventPublisher publisher = new RestaurantEventPublisher(rabbitTemplate);

        publisher.publish("restaurant.created", "restaurant.created: Chez Yalla (id=1)");

        verify(rabbitTemplate).convertAndSend(
                eq(RabbitMQConfiguration.EVENTS_EXCHANGE),
                eq("restaurant.created"),
                eq("restaurant.created: Chez Yalla (id=1)"),
                any(org.springframework.amqp.core.MessagePostProcessor.class));
    }
}
