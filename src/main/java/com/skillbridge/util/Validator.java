package com.skillbridge.util;

import com.skillbridge.exceptions.ValidationException;

import java.util.regex.Pattern;

/** Reusable input checks used by models and services. All methods throw ValidationException. */
public final class Validator {

    private static final Pattern EMAIL =
            Pattern.compile("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$");

    private Validator() {
    }

    /** Overload 1: text with explicit length limits. Returns the trimmed value. */
    public static String requireText(String value, String field, int minLength, int maxLength)
            throws ValidationException {
        if (value == null || value.isBlank()) {
            throw new ValidationException(field + " is required.");
        }
        String trimmed = value.trim().replaceAll("\\s+", " ");
        if (trimmed.length() < minLength) {
            throw new ValidationException(field + " must be at least " + minLength + " characters.");
        }
        if (trimmed.length() > maxLength) {
            throw new ValidationException(field + " must be at most " + maxLength + " characters.");
        }
        return trimmed;
    }

    /** Overload 2: text with sensible defaults (1 to 100 characters). */
    public static String requireText(String value, String field) throws ValidationException {
        return requireText(value, field, 1, 100);
    }

    /** Optional text: null/blank becomes "", otherwise it must fit maxLength. */
    public static String optionalText(String value, String field, int maxLength) throws ValidationException {
        if (value == null || value.isBlank()) {
            return "";
        }
        String trimmed = value.trim();
        if (trimmed.length() > maxLength) {
            throw new ValidationException(field + " must be at most " + maxLength + " characters.");
        }
        return trimmed;
    }

    public static String requireEmail(String email) throws ValidationException {
        String value = requireText(email, "Email", 5, 120).toLowerCase();
        if (!EMAIL.matcher(value).matches()) {
            throw new ValidationException("Please enter a valid email address.");
        }
        return value;
    }

    /** At least 8 characters with at least one letter and one digit. */
    public static void requireStrongPassword(String password) throws ValidationException {
        if (password == null || password.length() < 8) {
            throw new ValidationException("Password must be at least 8 characters long.");
        }
        if (password.length() > 128) {
            throw new ValidationException("Password must be at most 128 characters long.");
        }
        if (!password.matches(".*[A-Za-z].*") || !password.matches(".*\\d.*")) {
            throw new ValidationException("Password must contain at least one letter and one number.");
        }
    }

    public static int requireRange(int value, int min, int max, String field) throws ValidationException {
        if (value < min || value > max) {
            throw new ValidationException(field + " must be between " + min + " and " + max + ".");
        }
        return value;
    }
}
