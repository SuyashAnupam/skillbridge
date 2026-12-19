package com.skillbridge.exceptions;

/** Thrown when a requested record does not exist. (HTTP 404) */
public class NotFoundException extends SkillBridgeException {

    public NotFoundException(String message) {
        super(message);
    }

    @Override
    public int getStatusCode() {
        return 404;
    }
}
