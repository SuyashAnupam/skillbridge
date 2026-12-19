package com.skillbridge.model;

import com.skillbridge.enums.ExchangeStatus;
import com.skillbridge.exceptions.InvalidExchangeStateException;
import com.skillbridge.exceptions.ValidationException;
import com.skillbridge.util.Validator;

/**
 * Created when a learning request is accepted. Tracks session progress until completion.
 */
public class LearningExchange extends BaseEntity {

    public static final int DEFAULT_PLANNED_SESSIONS = 4;

    private long requestId;
    private long learnerId;        // the original sender
    private long mentorId;         // the original receiver
    private String learnerLearns;  // skill the learner learns from the mentor
    private String mentorLearns;   // skill the mentor learns back (null for one-way exchanges)
    private int plannedSessions;
    private int completedSessions;
    private String lastNote = "";
    private ExchangeStatus status;
    private long completedAt;

    private LearningExchange() {
        super();
    }

    public LearningExchange(LearningRequest request) {
        this(request, DEFAULT_PLANNED_SESSIONS);
    }

    public LearningExchange(LearningRequest request, int plannedSessions) {
        super();
        this.requestId = request.getId();
        this.learnerId = request.getSenderId();
        this.mentorId = request.getReceiverId();
        this.learnerLearns = request.getRequestedSkill();
        this.mentorLearns = request.getOfferedSkill();
        this.plannedSessions = Math.max(1, plannedSessions);
        this.status = ExchangeStatus.ACTIVE;
    }

    public void recordSession(String note) throws InvalidExchangeStateException, ValidationException {
        requireActive();
        if (completedSessions >= plannedSessions) {
            throw new InvalidExchangeStateException(
                    "All " + plannedSessions + " planned sessions are done. Mark the exchange as completed.");
        }
        lastNote = Validator.optionalText(note, "Session note", 200);
        completedSessions++;
    }

    public void complete() throws InvalidExchangeStateException {
        requireActive();
        completedSessions = plannedSessions;
        status = ExchangeStatus.COMPLETED;
        completedAt = System.currentTimeMillis();
    }

    private void requireActive() throws InvalidExchangeStateException {
        if (status != ExchangeStatus.ACTIVE) {
            throw new InvalidExchangeStateException("This exchange is already completed.");
        }
    }

    public int getProgressPercent() {
        return (int) Math.round(completedSessions * 100.0 / plannedSessions);
    }

    public boolean involves(long userId) {
        return learnerId == userId || mentorId == userId;
    }

    public long getPartnerId(long userId) {
        return userId == learnerId ? mentorId : learnerId;
    }

    /** The skill this user is learning in the exchange. */
    public String skillLearnedBy(long userId) {
        return userId == learnerId ? learnerLearns : mentorLearns;
    }

    public boolean isCompleted() {
        return status == ExchangeStatus.COMPLETED;
    }

    public long getRequestId() {
        return requestId;
    }

    public long getLearnerId() {
        return learnerId;
    }

    public long getMentorId() {
        return mentorId;
    }

    public String getLearnerLearns() {
        return learnerLearns;
    }

    public String getMentorLearns() {
        return mentorLearns;
    }

    public int getPlannedSessions() {
        return plannedSessions;
    }

    public int getCompletedSessions() {
        return completedSessions;
    }

    public String getLastNote() {
        return lastNote;
    }

    public ExchangeStatus getStatus() {
        return status;
    }

    public long getCompletedAt() {
        return completedAt;
    }
}
