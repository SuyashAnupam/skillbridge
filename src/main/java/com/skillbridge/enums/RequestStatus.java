package com.skillbridge.enums;

import java.util.Collections;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;

/**
 * Lifecycle of a learning request.
 *
 * <pre>
 * PENDING --accept--> ACCEPTED --complete--> COMPLETED
 *    |--reject--> REJECTED
 *    |--cancel--> CANCELLED
 * </pre>
 *
 * The allowed transitions are stored in an {@link EnumMap}, so every status change
 * in the application is validated against one single table.
 */
public enum RequestStatus {
    PENDING,
    ACCEPTED,
    REJECTED,
    CANCELLED,
    COMPLETED;

    private static final Map<RequestStatus, Set<RequestStatus>> ALLOWED_TRANSITIONS =
            new EnumMap<>(RequestStatus.class);

    static {
        ALLOWED_TRANSITIONS.put(PENDING, EnumSet.of(ACCEPTED, REJECTED, CANCELLED));
        ALLOWED_TRANSITIONS.put(ACCEPTED, EnumSet.of(COMPLETED));
        ALLOWED_TRANSITIONS.put(REJECTED, EnumSet.noneOf(RequestStatus.class));
        ALLOWED_TRANSITIONS.put(CANCELLED, EnumSet.noneOf(RequestStatus.class));
        ALLOWED_TRANSITIONS.put(COMPLETED, EnumSet.noneOf(RequestStatus.class));
    }

    public boolean canTransitionTo(RequestStatus next) {
        return ALLOWED_TRANSITIONS.get(this).contains(next);
    }

    public Set<RequestStatus> allowedNextStatuses() {
        return Collections.unmodifiableSet(ALLOWED_TRANSITIONS.get(this));
    }

    /** PENDING and ACCEPTED requests are "active": they block duplicates. */
    public boolean isActive() {
        return this == PENDING || this == ACCEPTED;
    }
}
