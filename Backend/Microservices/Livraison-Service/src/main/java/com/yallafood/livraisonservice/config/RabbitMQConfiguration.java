package com.yallafood.livraisonservice.config;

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
    public static final String COMMANDE_EVENTS_QUEUE = "livraison.commande.events";

    @Bean
    public TopicExchange yallafoodEventsExchange() {
        return new TopicExchange(EVENTS_EXCHANGE, true, false);
    }

    @Bean
    public Queue livraisonCommandeEventsQueue() {
        return QueueBuilder.durable(COMMANDE_EVENTS_QUEUE).build();
    }

    @Bean
    public Binding livraisonCommandeEventsBinding(Queue livraisonCommandeEventsQueue, TopicExchange yallafoodEventsExchange) {
        return BindingBuilder.bind(livraisonCommandeEventsQueue).to(yallafoodEventsExchange).with("commande.validated");
    }
}
