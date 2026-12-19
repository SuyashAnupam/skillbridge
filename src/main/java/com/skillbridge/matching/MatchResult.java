package com.skillbridge.matching;

import com.skillbridge.enums.MatchCategory;
import com.skillbridge.model.Student;

import java.util.Collections;
import java.util.List;

/**
 * Immutable result of comparing the current student ("me") with another student.
 * Implements Comparable so a list of results can be sorted best-first with Collections.sort.
 */
public class MatchResult implements Comparable<MatchResult> {

    private final Student candidate;
    private final double coverageForMe;     // share of MY learning goals the candidate can teach
    private final double coverageForThem;   // share of THEIR learning goals I can teach
    private final int score;                // 0-100
    private final MatchCategory category;
    private final List<String> theyCanTeachMe;
    private final List<String> iCanTeachThem;
    private final String explanation;

    public MatchResult(Student candidate, double coverageForMe, double coverageForThem, int score,
                       MatchCategory category, List<String> theyCanTeachMe, List<String> iCanTeachThem,
                       String explanation) {
        this.candidate = candidate;
        this.coverageForMe = coverageForMe;
        this.coverageForThem = coverageForThem;
        this.score = score;
        this.category = category;
        this.theyCanTeachMe = List.copyOf(theyCanTeachMe);
        this.iCanTeachThem = List.copyOf(iCanTeachThem);
        this.explanation = explanation;
    }

    /** Highest score first; ties: reciprocal before partial, then alphabetical by name. */
    @Override
    public int compareTo(MatchResult other) {
        if (score != other.score) {
            return Integer.compare(other.score, score);
        }
        if (category != other.category) {
            return Integer.compare(category.ordinal(), other.category.ordinal());
        }
        return candidate.getName().compareToIgnoreCase(other.candidate.getName());
    }

    public boolean isRecommended() {
        return category != MatchCategory.NONE;
    }

    public Student getCandidate() {
        return candidate;
    }

    public double getCoverageForMe() {
        return coverageForMe;
    }

    public double getCoverageForThem() {
        return coverageForThem;
    }

    public int getScore() {
        return score;
    }

    public MatchCategory getCategory() {
        return category;
    }

    public List<String> getTheyCanTeachMe() {
        return Collections.unmodifiableList(theyCanTeachMe);
    }

    public List<String> getICanTeachThem() {
        return Collections.unmodifiableList(iCanTeachThem);
    }

    public String getExplanation() {
        return explanation;
    }
}
