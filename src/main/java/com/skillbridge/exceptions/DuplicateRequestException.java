package com.skillbridge.exceptions;

/** Thrown when an active request already exists for the same exchange. (HTTP 409) */
public class DuplicateRequestException extends SkillBridgeException {

    public DuplicateRequestException(String message) {
        super(message);
    }

    @Override
    public int getStatusCode() {
        return 409;
    }
}
