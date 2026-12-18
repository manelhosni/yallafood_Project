package com.yallafood.notificationservice.messaging;

import com.yallafood.notificationservice.config.RabbitMQConfiguration;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

@Component
public class NotificationEventConsumer {

    private static final Logger LOGGER = LoggerFactory.getLogger(NotificationEventConsumer.class);

    @RabbitListener(queues = RabbitMQConfiguration.NOTIFICATION_EVENTS_QUEUE)
    public void receive(String message) {
        LOGGER.info("Notification asynchrone reçue : {}", message);
    }
}
