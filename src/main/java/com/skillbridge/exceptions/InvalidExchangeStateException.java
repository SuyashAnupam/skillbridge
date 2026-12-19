package com.skillbridge.exceptions;

/** Thrown when an exchange operation is not allowed in its current state. (HTTP 409) */
public class InvalidExchangeStateException extends SkillBridgeException {

    public InvalidExchangeStateException(String message) {
        super(message);
    }

    @Override
    public int getStatusCode() {
        return 409;
    }
}
