package com.skillbridge.exceptions;

/** Thrown when a request status change is not allowed (e.g. REJECTED -> ACCEPTED). (HTTP 409) */
public class InvalidRequestStatusException extends SkillBridgeException {

    public InvalidRequestStatusException(String message) {
        super(message);
    }

    @Override
    public int getStatusCode() {
        return 409;
    }
}
