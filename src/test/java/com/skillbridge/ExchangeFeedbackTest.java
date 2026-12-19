package com.skillbridge;

import com.skillbridge.config.AppContext;
import com.skillbridge.enums.ProficiencyLevel;
import com.skillbridge.enums.RequestStatus;
import com.skillbridge.enums.SkillCategory;
import com.skillbridge.enums.SkillType;
import com.skillbridge.exceptions.AccessDeniedException;
import com.skillbridge.exceptions.DuplicateFeedbackException;
import com.skillbridge.exceptions.InvalidExchangeStateException;
import com.skillbridge.exceptions.ValidationException;
import com.skillbridge.model.LearningExchange;
import com.skillbridge.model.LearningRequest;
import com.skillbridge.model.Student;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import java.nio.file.Path;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

public class ExchangeFeedbackTest {

    private Path dir;
    private AppContext app;
    private Student mentor;
    private Student learner;
    private Student outsider;
    private LearningExchange exchange;

    @Before
    public void setUp() throws Exception {
        dir = TestSupport.tempDataDir();
        app = TestSupport.newContext(dir);
        mentor = app.getUserManager().register("Mentor Mehta", "mentor@college.edu", "Passw0rd1", "ECE", 4);
        learner = app.getUserManager().register("Learner Lal", "learner@college.edu", "Passw0rd1", "CSE", 1);
        outsider = app.getUserManager().register("Out Sider", "out@college.edu", "Passw0rd1", "Civil", 2);
        app.getUserManager().addSkill(mentor.getId(), "Photography", SkillCategory.PHOTOGRAPHY, ProficiencyLevel.EXPERT, SkillType.TEACH);
        LearningRequest r = app.getRequestManager().sendRequest(learner.getId(), mentor.getId(), "Photography", "please");
        exchange = app.getRequestManager().accept(r.getId(), mentor.getId());
    }

    @After
    public void tearDown() throws Exception {
        app.shutdown();
        TestSupport.deleteRecursively(dir);
    }

    @Test
    public void sessionsCanBeRecordedUpToThePlannedNumber() throws Exception {
        for (int i = 1; i <= LearningExchange.DEFAULT_PLANNED_SESSIONS; i++) {
            LearningExchange e = app.getExchangeManager().recordSession(exchange.getId(), mentor.getId(), "session " + i);
            assertEquals(i, e.getCompletedSessions());
        }
        assertEquals(100, app.getExchangeManager().getExchange(exchange.getId()).getProgressPercent());
        try {
            app.getExchangeManager().recordSession(exchange.getId(), learner.getId(), "too many");
            fail("cannot exceed planned sessions");
        } catch (InvalidExchangeStateException expected) {
            // expected
        }
    }

    @Test
    public void completingAnExchangeAlsoCompletesTheRequest() throws Exception {
        try {
            app.getExchangeManager().complete(exchange.getId(), outsider.getId());
            fail("outsiders cannot complete an exchange");
        } catch (AccessDeniedException expected) {
            // expected
        }
        LearningExchange done = app.getExchangeManager().complete(exchange.getId(), learner.getId());
        assertTrue(done.isCompleted());
        assertEquals(RequestStatus.COMPLETED, app.getRequestManager().getRequest(exchange.getRequestId()).getStatus());
        try {
            app.getExchangeManager().complete(exchange.getId(), mentor.getId());
            fail("cannot complete twice");
        } catch (InvalidExchangeStateException expected) {
            // expected
        }
    }

    @Test
    public void feedbackIsValidatedAndUpdatesTheAverageRating() throws Exception {
        try {
            app.getFeedbackService().submit(exchange.getId(), learner.getId(), 5, "too early");
            fail("feedback before completion must fail");
        } catch (InvalidExchangeStateException expected) {
            // expected
        }
        app.getExchangeManager().complete(exchange.getId(), mentor.getId());

        for (int bad : new int[]{0, 6, -1}) {
            try {
                app.getFeedbackService().submit(exchange.getId(), learner.getId(), bad, "bad rating");
                fail("rating " + bad + " must be rejected");
            } catch (ValidationException expected) {
                // expected
            }
        }
        try {
            app.getFeedbackService().submit(exchange.getId(), outsider.getId(), 4, "not mine");
            fail("outsiders cannot review");
        } catch (AccessDeniedException expected) {
            // expected
        }

        app.getFeedbackService().submit(exchange.getId(), learner.getId(), 4, "Great teacher");
        assertEquals(4.0, app.getUserManager().getStudent(mentor.getId()).getAverageRating(), 0.0);
        try {
            app.getFeedbackService().submit(exchange.getId(), learner.getId(), 5, "again");
            fail("duplicate feedback must be rejected");
        } catch (DuplicateFeedbackException expected) {
            // expected
        }
        app.getFeedbackService().submit(exchange.getId(), mentor.getId(), 5, "Keen learner");
        assertEquals(1, app.getFeedbackService().getFeedbackFor(mentor.getId()).size());
        assertEquals(5.0, app.getUserManager().getStudent(learner.getId()).getAverageRating(), 0.0);
    }
}
