package com.skillbridge;

import com.skillbridge.enums.MatchCategory;
import com.skillbridge.matching.MatchEngine;
import com.skillbridge.matching.MatchResult;
import com.skillbridge.model.Student;
import org.junit.Test;

import java.util.Arrays;
import java.util.List;

import static com.skillbridge.TestSupport.learns;
import static com.skillbridge.TestSupport.student;
import static com.skillbridge.TestSupport.teaches;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class MatchEngineTest {

    private final MatchEngine engine = new MatchEngine();

    @Test
    public void perfectReciprocalMatchScores100() throws Exception {
        Student a = learns(teaches(student("Asha Rao"), "Java", "Python"), "UI/UX Design");
        Student b = learns(teaches(student("Bala Iyer"), "UI/UX Design"), "Java");

        MatchResult r = engine.calculate(a, b);

        assertEquals(MatchCategory.RECIPROCAL, r.getCategory());
        assertEquals(100, r.getScore());
        assertEquals(List.of("UI/UX Design"), r.getTheyCanTeachMe());
        assertEquals(List.of("Java"), r.getICanTeachThem());
        assertTrue(r.getExplanation().startsWith("Two-way exchange"));
    }

    @Test
    public void reciprocalScoreAveragesBothCoverages() throws Exception {
        // A wants 2 skills, B covers 1 (50%); B wants 1 skill, A covers it (100%) -> (0.5 + 1) / 2 = 75
        Student a = learns(teaches(student("Aarav S"), "Java"), "UI/UX Design", "Public Speaking");
        Student b = learns(teaches(student("Meera I"), "UI/UX Design", "Figma"), "Java");

        MatchResult r = engine.calculate(a, b);

        assertEquals(MatchCategory.RECIPROCAL, r.getCategory());
        assertEquals(75, r.getScore());
        assertEquals(0.5, r.getCoverageForMe(), 1e-9);
        assertEquals(1.0, r.getCoverageForThem(), 1e-9);
    }

    @Test
    public void oneDirectionOnlyIsPartial() throws Exception {
        Student a = learns(student("Learner One"), "Photography");
        Student b = learns(teaches(student("Teacher Two"), "Photography"), "Guitar");

        MatchResult r = engine.calculate(a, b);

        assertEquals(MatchCategory.PARTIAL, r.getCategory());
        assertEquals(50, r.getScore());
        assertTrue(r.getICanTeachThem().isEmpty());
    }

    @Test
    public void noOverlapIsNoMatchAndNotRecommended() throws Exception {
        Student a = learns(teaches(student("Civil Sneha"), "Calculus"), "3D Modelling");
        Student b = learns(teaches(student("Music Kabir"), "Guitar"), "Video Editing");

        MatchResult r = engine.calculate(a, b);

        assertEquals(MatchCategory.NONE, r.getCategory());
        assertEquals(0, r.getScore());
        assertFalse(r.isRecommended());
        assertTrue(engine.findMatches(a, Arrays.asList(a, b)).isEmpty());
    }

    @Test
    public void profilesWithoutLearningGoalsDoNotDivideByZero() throws Exception {
        Student a = teaches(student("Only Teacher"), "Java");
        Student b = teaches(student("Another Teacher"), "Java");

        MatchResult r = engine.calculate(a, b);

        assertEquals(0, r.getScore());
        assertEquals(MatchCategory.NONE, r.getCategory());
        assertEquals(0.0, r.getCoverageForMe(), 0.0);
    }

    @Test
    public void skillNamesAreComparedIgnoringCaseAndSpaces() throws Exception {
        Student a = learns(student("Case Tester"), "  ui/ux   DESIGN ");
        Student b = teaches(student("Design Pro"), "UI/UX Design");

        assertEquals(MatchCategory.PARTIAL, engine.calculate(a, b).getCategory());
    }

    @Test
    public void findMatchesSortsBestFirstAndExcludesSelf() throws Exception {
        Student me = learns(teaches(student("Me Myself"), "Java"), "Design", "Guitar");
        Student full = learns(teaches(student("Full Match"), "Design", "Guitar"), "Java");    // 100
        Student half = teaches(student("Half Match"), "Design");                              // 25 partial
        Student none = learns(teaches(student("No Match"), "Cooking"), "Dancing");           // excluded

        List<MatchResult> results = engine.findMatches(me, Arrays.asList(none, half, me, full));

        assertEquals(2, results.size());
        assertEquals("Full Match", results.get(0).getCandidate().getName());
        assertEquals(100, results.get(0).getScore());
        assertEquals("Half Match", results.get(1).getCandidate().getName());
        assertEquals(25, results.get(1).getScore());
        assertEquals(1, engine.findMatches(me, Arrays.asList(none, half, me, full), 1).size());
        assertEquals(1, engine.findMatches(me, Arrays.asList(none, half, me, full), MatchCategory.PARTIAL).size());
    }
}
