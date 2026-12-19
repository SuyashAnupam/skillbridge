package com.skillbridge.exceptions;

/**
 * Unchecked exception for problems reading or writing the data files
 * (disk full, corrupt JSON, missing permissions). These are infrastructure failures,
 * not business-rule violations, so they extend RuntimeException.
 */
public class StorageException extends RuntimeException {

    public StorageException(String message, Throwable cause) {
        super(message, cause);
    }
}
