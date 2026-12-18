package com.yallafood.livraisonservice.messaging;

import org.junit.jupiter.api.Test;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

class CommandeEventConsumerTests {

    @Test
    void createsDeliveryRequestEventWhenCommandEventArrives() {
        LivraisonEventPublisher publisher = mock(LivraisonEventPublisher.class);
        CommandeEventConsumer consumer = new CommandeEventConsumer(publisher);

        consumer.receive("Commande validée : restaurantId=1, menuId=2");

        verify(publisher).publishRequested("Commande validée : restaurantId=1, menuId=2");
    }
}
