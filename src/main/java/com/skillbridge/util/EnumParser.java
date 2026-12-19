package com.skillbridge.util;

import com.skillbridge.exceptions.ValidationException;

import java.util.Arrays;

/** Generic helper that turns text such as "web development" or "WEB_DEVELOPMENT" into an enum constant. */
public final class EnumParser {

    private EnumParser() {
    }

    /** A generic method: works for any enum type E. */
    public static <E extends Enum<E>> E parse(Class<E> type, String raw, String field) throws ValidationException {
        if (raw == null || raw.isBlank()) {
            throw new ValidationException(field + " is required.");
        }
        String key = raw.trim().toUpperCase().replaceAll("[^A-Z0-9]+", "_");
        try {
            return Enum.valueOf(type, key);
        } catch (IllegalArgumentException e) {
            throw new ValidationException("Invalid " + field.toLowerCase() + " '" + raw + "'. Allowed values: "
                    + Arrays.toString(type.getEnumConstants()));
        }
    }
}
