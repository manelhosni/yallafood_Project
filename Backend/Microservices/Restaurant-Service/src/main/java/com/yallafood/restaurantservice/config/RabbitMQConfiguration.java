package com.yallafood.restaurantservice.config;

import org.springframework.amqp.core.TopicExchange;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RabbitMQConfiguration {

    public static final String EVENTS_EXCHANGE = "yallafood.events";

    @Bean
    public TopicExchange yallafoodEventsExchange() {
        return new TopicExchange(EVENTS_EXCHANGE, true, false);
    }
}
