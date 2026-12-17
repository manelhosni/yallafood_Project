package com.yallafood.livraisonservice.messaging;

import com.yallafood.livraisonservice.config.RabbitMQConfiguration;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

@Component
public class CommandeEventConsumer {

    private static final Logger LOGGER = LoggerFactory.getLogger(CommandeEventConsumer.class);

    private final LivraisonEventPublisher eventPublisher;

    public CommandeEventConsumer(LivraisonEventPublisher eventPublisher) {
        this.eventPublisher = eventPublisher;
    }

    @RabbitListener(queues = RabbitMQConfiguration.COMMANDE_EVENTS_QUEUE)
    public void receive(String message) {
        LOGGER.info("Événement de commande reçu par Livraison-Service : {}", message);
        eventPublisher.publishRequested(message);
    }
}
