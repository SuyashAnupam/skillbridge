package com.skillbridge.interfaces;

/**
 * Anything that can be found with the search box.
 * Implemented by {@code Student} and {@code Skill}; {@code SearchService} filters any
 * collection of Searchable objects without knowing their concrete class.
 */
public interface Searchable {

    /** @param normalizedQuery lower-case, trimmed search text (never null or empty) */
    boolean matchesQuery(String normalizedQuery);
}
