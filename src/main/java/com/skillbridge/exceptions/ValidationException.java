package com.skillbridge.exceptions;

/** Thrown when incoming data fails validation. (HTTP 400) */
public class ValidationException extends SkillBridgeException {

    public ValidationException(String message) {
        super(message);
    }

    @Override
    public int getStatusCode() {
        return 400;
    }
}
