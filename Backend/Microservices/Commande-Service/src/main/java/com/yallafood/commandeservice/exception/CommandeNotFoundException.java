package com.yallafood.commandeservice.exception;

public class CommandeNotFoundException extends RuntimeException {

    public CommandeNotFoundException(Long id) {
        super("Commande introuvable : " + id);
    }
}
