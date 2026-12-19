package com.skillbridge.exceptions;

/** Thrown when a reviewer submits feedback twice for the same exchange. (HTTP 409) */
public class DuplicateFeedbackException extends SkillBridgeException {

    public DuplicateFeedbackException(String message) {
        super(message);
    }

    @Override
    public int getStatusCode() {
        return 409;
    }
}
