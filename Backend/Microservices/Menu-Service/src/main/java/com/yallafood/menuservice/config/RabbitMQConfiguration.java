package com.yallafood.menuservice.config;

import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.amqp.rabbit.annotation.EnableRabbit;

@Configuration
@EnableRabbit
public class RabbitMQConfiguration {

    public static final String EVENTS_EXCHANGE = "yallafood.events";
    public static final String RESTAURANT_EVENTS_QUEUE = "menu.restaurant.events";

    @Bean
    public TopicExchange yallafoodEventsExchange() {
        return new TopicExchange(EVENTS_EXCHANGE, true, false);
    }

    @Bean
    public Queue menuRestaurantEventsQueue() {
        return QueueBuilder.durable(RESTAURANT_EVENTS_QUEUE).build();
    }

    @Bean
    public Binding menuRestaurantEventsBinding(Queue menuRestaurantEventsQueue, TopicExchange yallafoodEventsExchange) {
        return BindingBuilder.bind(menuRestaurantEventsQueue).to(yallafoodEventsExchange).with("restaurant.*");
    }
}
