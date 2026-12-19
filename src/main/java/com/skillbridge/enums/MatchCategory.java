package com.skillbridge.enums;

/** Result category produced by the matching engine. */
public enum MatchCategory {
    RECIPROCAL("Strong / Reciprocal Match"),
    PARTIAL("Partial Match"),
    NONE("No Match");

    private final String label;

    MatchCategory(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
