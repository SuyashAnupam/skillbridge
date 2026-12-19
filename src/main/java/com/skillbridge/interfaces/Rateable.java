package com.skillbridge.interfaces;

import com.skillbridge.exceptions.ValidationException;

/** Something that collects 1-5 star ratings and exposes an average. Implemented by {@code Student}. */
public interface Rateable {

    int MIN_RATING = 1;
    int MAX_RATING = 5;

    void addRating(int stars) throws ValidationException;

    double getAverageRating();

    int getRatingCount();

    /** Default method: shared behaviour every Rateable gets for free. */
    default boolean hasRatings() {
        return getRatingCount() > 0;
    }
}
