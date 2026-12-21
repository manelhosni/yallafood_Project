package com.yallafood.commandeservice.messaging;

import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
public class CommandeDomainEventListener {

    private final CommandeEventPublisher eventPublisher;

    public CommandeDomainEventListener(CommandeEventPublisher eventPublisher) {
        this.eventPublisher = eventPublisher;
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void afterCommandeCreated(CommandeLifecycleEvent event) {
        if (event.statut() == com.yallafood.commandeservice.entity.StatutCommande.EN_ATTENTE) {
            eventPublisher.publishOrderCreated(event);
        } else {
            eventPublisher.publishOrderStatusChanged(event);
        }
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void afterCommandeValidated(CommandeValidatedEvent event) {
        eventPublisher.publishOrderValidated(
                event.commandeId(), event.clientId(), event.restaurantId(), event.platIds());
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void afterCommandeDeleted(CommandeDeletedEvent event) {
        eventPublisher.publishOrderDeleted(event);
    }
}
