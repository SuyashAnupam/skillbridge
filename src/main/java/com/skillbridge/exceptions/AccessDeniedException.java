package com.skillbridge.exceptions;

/** Thrown when a logged-in user tries to act on something that is not theirs. (HTTP 403) */
public class AccessDeniedException extends SkillBridgeException {

    public AccessDeniedException(String message) {
        super(message);
    }

    @Override
    public int getStatusCode() {
        return 403;
    }
}
