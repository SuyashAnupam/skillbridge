package com.skillbridge.enums;

/** How good a student is at a skill. The rank lets us compare levels numerically. */
public enum ProficiencyLevel {
    BEGINNER(1, "Beginner"),
    INTERMEDIATE(2, "Intermediate"),
    ADVANCED(3, "Advanced"),
    EXPERT(4, "Expert");

    private final int rank;
    private final String displayName;

    ProficiencyLevel(int rank, String displayName) {
        this.rank = rank;
        this.displayName = displayName;
    }

    public int getRank() {
        return rank;
    }

    public String getDisplayName() {
        return displayName;
    }

    /** True if this level is the same as or higher than {@code other}. */
    public boolean isAtLeast(ProficiencyLevel other) {
        return this.rank >= other.rank;
    }
}
