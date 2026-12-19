package com.skillbridge.exceptions;

/** Thrown when the user is not logged in or the credentials are wrong. (HTTP 401) */
public class AuthenticationException extends SkillBridgeException {

    public AuthenticationException(String message) {
        super(message);
    }

    @Override
    public int getStatusCode() {
        return 401;
    }
}
