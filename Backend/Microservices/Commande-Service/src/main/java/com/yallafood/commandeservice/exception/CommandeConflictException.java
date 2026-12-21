package com.yallafood.commandeservice.exception;

public class CommandeConflictException extends RuntimeException {

    public CommandeConflictException(String message) {
        super(message);
    }
}
