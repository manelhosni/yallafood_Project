package com.yallafood.commandeservice.messaging;

import com.yallafood.commandeservice.config.RabbitMQConfiguration;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.rabbit.core.RabbitTemplate;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

class CommandeEventPublisherTests {

    @Test
    void publishesValidatedCommandForAsyncConsumers() {
        RabbitTemplate rabbitTemplate = mock(RabbitTemplate.class);
        CommandeEventPublisher publisher = new CommandeEventPublisher(rabbitTemplate);

        publisher.publishValidated(1, 2);

        verify(rabbitTemplate).convertAndSend(
                eq(RabbitMQConfiguration.EVENTS_EXCHANGE),
                eq("commande.validated"),
                eq("Commande validée : restaurantId=1, menuId=2"),
                any(org.springframework.amqp.core.MessagePostProcessor.class));
    }
}
