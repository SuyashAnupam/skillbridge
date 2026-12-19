package com.skillbridge.matching;

import com.skillbridge.enums.MatchCategory;
import com.skillbridge.model.Skill;
import com.skillbridge.model.Student;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Set;

/**
 * Rule-based reciprocal skill matching (no AI / machine learning involved).
 *
 * For "me" (A) and another student (B):
 * <pre>
 *   coverage(A) = |A.learn ∩ B.teach| / |A.learn|    (0 if A has no learning goals)
 *   coverage(B) = |B.learn ∩ A.teach| / |B.learn|    (0 if B has no learning goals)
 *   score       = round((coverage(A) + coverage(B)) / 2 × 100)
 * </pre>
 * Category: both coverages > 0 → RECIPROCAL, exactly one > 0 → PARTIAL, none → NONE.
 * Skill names are compared case-insensitively after trimming extra spaces.
 */
public class MatchEngine {

    /** Compares two students and explains the result. */
    public MatchResult calculate(Student me, Student other) {
        List<String> theyCanTeachMe = intersection(me.getLearnSkills(), other.getTeachSkillKeys());
        List<String> iCanTeachThem = intersection(other.getLearnSkills(), me.getTeachSkillKeys());

        double coverageForMe = coverage(theyCanTeachMe.size(), me.getLearnSkillKeys().size());
        double coverageForThem = coverage(iCanTeachThem.size(), other.getLearnSkillKeys().size());
        int score = (int) Math.round(((coverageForMe + coverageForThem) / 2.0) * 100);

        MatchCategory category;
        if (coverageForMe > 0 && coverageForThem > 0) {
            category = MatchCategory.RECIPROCAL;
        } else if (coverageForMe > 0 || coverageForThem > 0) {
            category = MatchCategory.PARTIAL;
        } else {
            category = MatchCategory.NONE;
        }

        String explanation = explain(me, other, category, theyCanTeachMe, iCanTeachThem);
        return new MatchResult(other, coverageForMe, coverageForThem, score, category,
                theyCanTeachMe, iCanTeachThem, explanation);
    }

    /** Overload 1: all recommended matches (no NONE results, never yourself), best first. */
    public List<MatchResult> findMatches(Student me, Collection<Student> everyone) {
        List<MatchResult> results = new ArrayList<>();
        for (Student other : everyone) {
            if (other.getId() == me.getId()) {
                continue;
            }
            MatchResult result = calculate(me, other);
            if (result.isRecommended()) {
                results.add(result);
            }
        }
        Collections.sort(results); // uses MatchResult.compareTo
        return results;
    }

    /** Overload 2: only the top {@code limit} matches. */
    public List<MatchResult> findMatches(Student me, Collection<Student> everyone, int limit) {
        List<MatchResult> all = findMatches(me, everyone);
        return all.subList(0, Math.min(Math.max(limit, 0), all.size()));
    }

    /** Overload 3: only matches of one category (e.g. RECIPROCAL). */
    public List<MatchResult> findMatches(Student me, Collection<Student> everyone, MatchCategory category) {
        List<MatchResult> filtered = new ArrayList<>();
        for (MatchResult result : findMatches(me, everyone)) {
            if (result.getCategory() == category) {
                filtered.add(result);
            }
        }
        return filtered;
    }

    /** Safe division: a student with no learning goals has 0 coverage instead of a divide-by-zero error. */
    static double coverage(int satisfied, int total) {
        if (total == 0) {
            return 0.0;
        }
        return (double) satisfied / total;
    }

    /** Names of the wanted skills that appear in the offered set (keeps the learner's spelling). */
    private List<String> intersection(List<Skill> wanted, Set<String> offeredKeys) {
        List<String> matched = new ArrayList<>();
        for (Skill skill : wanted) {
            if (offeredKeys.contains(skill.getKey()) && !matched.contains(skill.getName())) {
                matched.add(skill.getName());
            }
        }
        return matched;
    }

    private String explain(Student me, Student other, MatchCategory category,
                           List<String> theyCanTeachMe, List<String> iCanTeachThem) {
        String first = other.getName().split(" ")[0];
        int myGoals = me.getLearnSkillKeys().size();
        int theirGoals = other.getLearnSkillKeys().size();

        switch (category) {
            case RECIPROCAL:
                return "Two-way exchange: " + first + " can teach you " + join(theyCanTeachMe)
                        + ", and you can teach " + first + " " + join(iCanTeachThem) + ". "
                        + first + " covers " + theyCanTeachMe.size() + " of your " + myGoals
                        + " learning goal" + plural(myGoals) + "; you cover " + iCanTeachThem.size()
                        + " of " + first + "'s " + theirGoals + ".";
            case PARTIAL:
                if (!theyCanTeachMe.isEmpty()) {
                    return "One-way match: " + first + " can teach you " + join(theyCanTeachMe)
                            + " (" + theyCanTeachMe.size() + " of your " + myGoals + " learning goal"
                            + plural(myGoals) + "). You don't teach anything " + first
                            + " wants to learn yet, so you could offer help in another way.";
                }
                return "One-way match: you can teach " + first + " " + join(iCanTeachThem)
                        + " (" + iCanTeachThem.size() + " of " + first + "'s " + theirGoals
                        + " learning goal" + plural(theirGoals) + "). " + first
                        + " doesn't teach any of your learning goals yet.";
            default:
                return "No overlap: neither of you teaches a skill the other wants to learn.";
        }
    }

    private static String join(List<String> names) {
        if (names.size() <= 1) {
            return names.isEmpty() ? "" : names.get(0);
        }
        return String.join(", ", names.subList(0, names.size() - 1)) + " and " + names.get(names.size() - 1);
    }

    private static String plural(int count) {
        return count == 1 ? "" : "s";
    }
}
