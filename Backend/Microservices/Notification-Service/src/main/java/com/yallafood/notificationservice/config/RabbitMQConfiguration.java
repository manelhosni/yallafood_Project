package com.yallafood.notificationservice.config;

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
    public static final String NOTIFICATION_EVENTS_QUEUE = "notification.events";

    @Bean
    public TopicExchange yallafoodEventsExchange() {
        return new TopicExchange(EVENTS_EXCHANGE, true, false);
    }

    @Bean
    public Queue notificationEventsQueue() {
        return QueueBuilder.durable(NOTIFICATION_EVENTS_QUEUE).build();
    }

    @Bean
    public Binding notificationEventsBinding(Queue notificationEventsQueue, TopicExchange yallafoodEventsExchange) {
        return BindingBuilder.bind(notificationEventsQueue).to(yallafoodEventsExchange).with("#");
    }
}
