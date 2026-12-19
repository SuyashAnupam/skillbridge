package com.skillbridge;

import com.skillbridge.config.AppContext;
import com.skillbridge.enums.NotificationType;
import com.skillbridge.enums.ProficiencyLevel;
import com.skillbridge.enums.RequestStatus;
import com.skillbridge.enums.SkillCategory;
import com.skillbridge.enums.SkillType;
import com.skillbridge.exceptions.AccessDeniedException;
import com.skillbridge.exceptions.DuplicateRequestException;
import com.skillbridge.exceptions.InvalidRequestStatusException;
import com.skillbridge.exceptions.ValidationException;
import com.skillbridge.model.LearningExchange;
import com.skillbridge.model.LearningRequest;
import com.skillbridge.model.Student;
import com.skillbridge.service.RequestManager;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import java.nio.file.Path;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

public class RequestWorkflowTest {

    private Path dir;
    private AppContext app;
    private RequestManager requests;
    private Student alice;
    private Student bob;

    @Before
    public void setUp() throws Exception {
        dir = TestSupport.tempDataDir();
        app = TestSupport.newContext(dir);
        requests = app.getRequestManager();
        alice = app.getUserManager().register("Alice Kumar", "alice@college.edu", "Passw0rd1", "CSE", 2);
        bob = app.getUserManager().register("Bob Thomas", "bob@college.edu", "Passw0rd1", "Design", 3);
        app.getUserManager().addSkill(alice.getId(), "Java", SkillCategory.PROGRAMMING, ProficiencyLevel.ADVANCED, SkillType.TEACH);
        app.getUserManager().addSkill(alice.getId(), "UI/UX Design", SkillCategory.DESIGN, ProficiencyLevel.BEGINNER, SkillType.LEARN);
        app.getUserManager().addSkill(bob.getId(), "UI/UX Design", SkillCategory.DESIGN, ProficiencyLevel.EXPERT, SkillType.TEACH);
        app.getUserManager().addSkill(bob.getId(), "Java", SkillCategory.PROGRAMMING, ProficiencyLevel.BEGINNER, SkillType.LEARN);
    }

    @After
    public void tearDown() throws Exception {
        app.shutdown();
        TestSupport.deleteRecursively(dir);
    }

    @Test
    public void sendingARequestCreatesPendingRequestAndNotifiesReceiver() throws Exception {
        LearningRequest r = requests.sendRequest(alice.getId(), bob.getId(), "UI/UX Design", "Java", "Hi Bob!");
        app.getNotificationService().flush();

        assertEquals(RequestStatus.PENDING, r.getStatus());
        assertTrue(r.isReciprocal());
        assertEquals(1, requests.getReceivedRequests(bob.getId()).size());
        assertEquals(1, requests.getSentRequests(alice.getId()).size());
        assertTrue(app.getNotificationService().getNotifications(bob.getId()).stream()
                .anyMatch(n -> n.getType() == NotificationType.REQUEST_RECEIVED));
    }

    @Test
    public void invalidRequestsAreRejected() throws Exception {
        expect(ValidationException.class, () -> requests.sendRequest(alice.getId(), alice.getId(), "Java", "self"));
        expect(ValidationException.class, () -> requests.sendRequest(alice.getId(), bob.getId(), "Cooking", "not taught"));
        expect(ValidationException.class, () -> requests.sendRequest(alice.getId(), bob.getId(), "UI/UX Design", "Guitar", "offer not taught"));
    }

    @Test
    public void duplicateActiveRequestsAreBlocked() throws Exception {
        requests.sendRequest(alice.getId(), bob.getId(), "UI/UX Design", "Java", "first");
        expect(DuplicateRequestException.class, () -> requests.sendRequest(alice.getId(), bob.getId(), "ui/ux design", "second"));
        // the mirror-image proposal from Bob is also a duplicate of the same exchange
        expect(DuplicateRequestException.class, () -> requests.sendRequest(bob.getId(), alice.getId(), "Java", "UI/UX Design", "mirror"));
    }

    @Test
    public void aNewRequestIsAllowedAfterThePreviousOneWasRejected() throws Exception {
        LearningRequest first = requests.sendRequest(alice.getId(), bob.getId(), "UI/UX Design", "first");
        requests.reject(first.getId(), bob.getId());
        LearningRequest second = requests.sendRequest(alice.getId(), bob.getId(), "UI/UX Design", "trying again");
        assertEquals(RequestStatus.PENDING, second.getStatus());
    }

    @Test
    public void onlyTheReceiverCanAcceptAndAcceptingCreatesAnExchange() throws Exception {
        LearningRequest r = requests.sendRequest(alice.getId(), bob.getId(), "UI/UX Design", "Java", "swap?");
        expect(AccessDeniedException.class, () -> requests.accept(r.getId(), alice.getId()));

        LearningExchange ex = requests.accept(r.getId(), bob.getId());

        assertEquals(RequestStatus.ACCEPTED, requests.getRequest(r.getId()).getStatus());
        assertEquals(alice.getId(), ex.getLearnerId());
        assertEquals("UI/UX Design", ex.skillLearnedBy(alice.getId()));
        assertEquals("Java", ex.skillLearnedBy(bob.getId()));
        assertFalse(ex.isCompleted());
    }

    @Test
    public void invalidStatusTransitionsAreRejected() throws Exception {
        LearningRequest r = requests.sendRequest(alice.getId(), bob.getId(), "UI/UX Design", "hello");
        requests.accept(r.getId(), bob.getId());

        expect(InvalidRequestStatusException.class, () -> requests.reject(r.getId(), bob.getId()));
        expect(InvalidRequestStatusException.class, () -> requests.accept(r.getId(), bob.getId()));
        expect(InvalidRequestStatusException.class, () -> requests.cancel(r.getId(), alice.getId()));
    }

    @Test
    public void onlyTheSenderCanCancelAPendingRequest() throws Exception {
        LearningRequest r = requests.sendRequest(alice.getId(), bob.getId(), "UI/UX Design", "hello");
        expect(AccessDeniedException.class, () -> requests.cancel(r.getId(), bob.getId()));
        assertEquals(RequestStatus.CANCELLED, requests.cancel(r.getId(), alice.getId()).getStatus());
        expect(InvalidRequestStatusException.class, () -> requests.accept(r.getId(), bob.getId()));
    }

    @Test
    public void transitionTableMatchesTheSpecification() {
        assertTrue(RequestStatus.PENDING.canTransitionTo(RequestStatus.ACCEPTED));
        assertTrue(RequestStatus.PENDING.canTransitionTo(RequestStatus.REJECTED));
        assertTrue(RequestStatus.PENDING.canTransitionTo(RequestStatus.CANCELLED));
        assertFalse(RequestStatus.PENDING.canTransitionTo(RequestStatus.COMPLETED));
        assertTrue(RequestStatus.ACCEPTED.canTransitionTo(RequestStatus.COMPLETED));
        assertFalse(RequestStatus.ACCEPTED.canTransitionTo(RequestStatus.REJECTED));
        for (RequestStatus terminal : new RequestStatus[]{RequestStatus.REJECTED, RequestStatus.CANCELLED, RequestStatus.COMPLETED}) {
            assertTrue(terminal.allowedNextStatuses().isEmpty());
        }
    }

    private interface Action {
        void run() throws Exception;
    }

    private void expect(Class<? extends Exception> type, Action action) throws Exception {
        try {
            action.run();
            fail("expected " + type.getSimpleName());
        } catch (Exception e) {
            if (!type.isInstance(e)) {
                throw e;
            }
        }
    }
}
