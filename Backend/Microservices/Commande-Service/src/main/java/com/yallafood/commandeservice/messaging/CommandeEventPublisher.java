package com.yallafood.commandeservice.messaging;

import com.yallafood.commandeservice.config.RabbitMQConfiguration;
import org.springframework.amqp.core.MessageDeliveryMode;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.util.List;

@Service
public class CommandeEventPublisher {

    private final RabbitTemplate rabbitTemplate;

    public CommandeEventPublisher(RabbitTemplate rabbitTemplate) {
        this.rabbitTemplate = rabbitTemplate;
    }

    public void publishValidated(Integer restaurantId, Integer menuId) {
        publishValidated(restaurantId, menuId.toString());
    }

    public void publishValidated(Integer restaurantId, String menuId) {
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

    public void publishOrderCreated(CommandeLifecycleEvent event) {
        publishLifecycle("commande.created", event,
                "Nouvelle commande reçue");
    }

    public void publishOrderStatusChanged(CommandeLifecycleEvent event) {
        publishLifecycle("commande.status.changed", event,
                "COMMANDE_STATUT=" + event.statut().name());
    }

    public void publishOrderDeleted(CommandeDeletedEvent event) {
        publish("commande.deleted", "commande-" + event.commandeId() + "-DELETED",
                "commandeId=" + event.commandeId());
    }

    public void publishOrderValidated(
            Long commandeId, String clientId, Integer restaurantId, List<String> platIds) {
        String message = "COMMANDE_STATUT=ACCEPTEE, commandeId=" + commandeId
                + ", clientId=" + clientId
                + ", restaurantId=" + restaurantId
                + ", platIds=" + String.join(",", platIds);
        publish(        "commande.validated", "commande-" + commandeId + "-ACCEPTEE", message);
    }

    private void publishLifecycle(String routingKey, CommandeLifecycleEvent event, String title) {
        String message = title + ", COMMANDE_STATUT=" + event.statut().name()
                + ", commandeId=" + event.commandeId()
                + ", clientId=" + event.clientId()
                + ", restaurantId=" + event.restaurantId();
        publish(routingKey, "commande-" + event.commandeId() + "-" + event.statut().name(), message);
    }

    private void publish(String routingKey, String eventId, String message) {
        rabbitTemplate.convertAndSend(
                RabbitMQConfiguration.EVENTS_EXCHANGE,
                routingKey,
                message,
                outgoing -> {
                    outgoing.getMessageProperties().setDeliveryMode(MessageDeliveryMode.PERSISTENT);
                    outgoing.getMessageProperties().setMessageId(eventId);
                    outgoing.getMessageProperties().setContentType("text/plain");
                    outgoing.getMessageProperties().setContentEncoding(StandardCharsets.UTF_8.name());
                    return outgoing;
                });
    }
}
