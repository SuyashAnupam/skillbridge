package com.skillbridge.exceptions;

/**
 * Parent of every business-rule exception in SkillBridge.
 *
 * It is abstract: each subclass overrides {@link #getStatusCode()} to say which HTTP
 * status it maps to. The web layer only ever catches this parent type and asks the
 * object for its status code - that is runtime polymorphism in action.
 */
public abstract class SkillBridgeException extends Exception {

    protected SkillBridgeException(String message) {
        super(message);
    }

    protected SkillBridgeException(String message, Throwable cause) {
        super(message, cause);
    }

    /** HTTP status code the API should return for this error. */
    public abstract int getStatusCode();
}
