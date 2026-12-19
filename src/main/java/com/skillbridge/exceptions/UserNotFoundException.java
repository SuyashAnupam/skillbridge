package com.skillbridge.exceptions;

/** Thrown when no student exists with the given id or email. Inherits HTTP 404 from {@link NotFoundException}. */
public class UserNotFoundException extends NotFoundException {

    public UserNotFoundException(long userId) {
        super("No student found with id " + userId);
    }

    public UserNotFoundException(String message) {
        super(message);
    }
}
