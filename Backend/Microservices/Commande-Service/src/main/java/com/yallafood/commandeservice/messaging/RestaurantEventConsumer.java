package com.yallafood.commandeservice.messaging;

import com.yallafood.commandeservice.config.RabbitMQConfiguration;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

@Component
public class RestaurantEventConsumer {

    private static final Logger LOGGER = LoggerFactory.getLogger(RestaurantEventConsumer.class);

    @RabbitListener(queues = RabbitMQConfiguration.RESTAURANT_EVENTS_QUEUE)
    public void receive(String message) {
        LOGGER.info("Événement restaurant reçu pour le service Commande : {}", message);
    }
}
