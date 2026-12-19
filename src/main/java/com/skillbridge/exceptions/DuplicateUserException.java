package com.skillbridge.exceptions;

/** Thrown when someone registers with an email that is already in use. (HTTP 409) */
public class DuplicateUserException extends SkillBridgeException {

    public DuplicateUserException(String message) {
        super(message);
    }

    @Override
    public int getStatusCode() {
        return 409;
    }
}
