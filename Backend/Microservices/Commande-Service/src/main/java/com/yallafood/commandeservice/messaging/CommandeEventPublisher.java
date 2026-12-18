package com.yallafood.commandeservice.messaging;

import com.yallafood.commandeservice.config.RabbitMQConfiguration;
import org.springframework.amqp.core.MessageDeliveryMode;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Service;

@Service
public class CommandeEventPublisher {

    private final RabbitTemplate rabbitTemplate;

    public CommandeEventPublisher(RabbitTemplate rabbitTemplate) {
        this.rabbitTemplate = rabbitTemplate;
    }

    public void publishValidated(Integer restaurantId, Integer menuId) {
        String message = "Commande validée : restaurantId=" + restaurantId + ", menuId=" + menuId;
        rabbitTemplate.convertAndSend(
                RabbitMQConfiguration.EVENTS_EXCHANGE,
                "commande.validated",
                message,
                outgoing -> {
                    outgoing.getMessageProperties().setDeliveryMode(MessageDeliveryMode.PERSISTENT);
                    return outgoing;
                });
    }
}
