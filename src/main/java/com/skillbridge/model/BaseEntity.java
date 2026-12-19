package com.skillbridge.model;

/**
 * Common parent of everything we store: it owns the unique id and the creation time.
 * It is abstract because a "plain entity" makes no sense on its own.
 */
public abstract class BaseEntity {

    private long id;          // 0 means "not saved yet"; the repository assigns real ids
    private long createdAt;   // epoch milliseconds

    protected BaseEntity() {
        this.createdAt = System.currentTimeMillis();
    }

    public long getId() {
        return id;
    }

    /** Called once by the repository when the entity is first saved. */
    public void assignId(long id) {
        if (this.id != 0 && this.id != id) {
            throw new IllegalStateException("Id is already assigned and cannot change");
        }
        if (id <= 0) {
            throw new IllegalArgumentException("Id must be positive");
        }
        this.id = id;
    }

    public boolean isNew() {
        return id == 0;
    }

    public long getCreatedAt() {
        return createdAt;
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (other == null || getClass() != other.getClass()) {
            return false;
        }
        BaseEntity that = (BaseEntity) other;
        return id != 0 && id == that.id;
    }

    @Override
    public int hashCode() {
        return Long.hashCode(id);
    }
}
