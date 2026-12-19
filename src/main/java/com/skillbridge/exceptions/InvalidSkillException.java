package com.skillbridge.exceptions;

/**
 * Thrown when a skill is invalid or duplicated on a profile.
 * It is a more specific kind of {@link ValidationException}, so it inherits the 400 status code.
 */
public class InvalidSkillException extends ValidationException {

    public InvalidSkillException(String message) {
        super(message);
    }
}
