package com.yallafood.livraisonservice.messaging;

import com.yallafood.livraisonservice.config.RabbitMQConfiguration;
import org.springframework.amqp.core.MessageDeliveryMode;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Service;

@Service
public class LivraisonEventPublisher {

    private final RabbitTemplate rabbitTemplate;

    public LivraisonEventPublisher(RabbitTemplate rabbitTemplate) {
        this.rabbitTemplate = rabbitTemplate;
    }

    public void publishRequested(String commandeEvent) {
        String message = "Livraison demandée après validation : " + commandeEvent;
        rabbitTemplate.convertAndSend(
                RabbitMQConfiguration.EVENTS_EXCHANGE,
                "livraison.requested",
                message,
                outgoing -> {
                    outgoing.getMessageProperties().setDeliveryMode(MessageDeliveryMode.PERSISTENT);
                    return outgoing;
                });
    }
}
