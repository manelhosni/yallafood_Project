package com.yallafood.menuservice.messaging;

import com.yallafood.menuservice.config.RabbitMQConfiguration;
import org.springframework.amqp.core.MessageDeliveryMode;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Service;

@Service
public class MenuEventPublisher {

    private final RabbitTemplate rabbitTemplate;

    public MenuEventPublisher(RabbitTemplate rabbitTemplate) {
        this.rabbitTemplate = rabbitTemplate;
    }

    public void publishViewed(Long menuId, String menuName) {
        String message = "Menu consulté : " + menuName + " (id=" + menuId + ")";
        rabbitTemplate.convertAndSend(
                RabbitMQConfiguration.EVENTS_EXCHANGE,
                "menu.viewed",
                message,
                outgoing -> {
                    outgoing.getMessageProperties().setDeliveryMode(MessageDeliveryMode.PERSISTENT);
                    return outgoing;
                });
    }
}
