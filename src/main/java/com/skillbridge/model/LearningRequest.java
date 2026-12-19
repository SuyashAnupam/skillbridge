package com.skillbridge.model;

import com.skillbridge.enums.RequestStatus;
import com.skillbridge.exceptions.InvalidRequestStatusException;
import com.skillbridge.exceptions.ValidationException;
import com.skillbridge.util.Validator;

/**
 * A request from one student (sender) to learn a skill from another (receiver),
 * optionally offering one of their own skills in return.
 */
public class LearningRequest extends BaseEntity {

    private long senderId;
    private long receiverId;
    private String requestedSkill;  // what the sender wants to learn from the receiver
    private String offeredSkill;    // what the sender teaches back (null = one-way request)
    private String message;
    private RequestStatus status;
    private long updatedAt;

    private LearningRequest() {
        super();
    }

    /** One-way request (nothing offered in return). */
    public LearningRequest(long senderId, long receiverId, String requestedSkill, String message)
            throws ValidationException {
        this(senderId, receiverId, requestedSkill, null, message);
    }

    public LearningRequest(long senderId, long receiverId, String requestedSkill, String offeredSkill,
                           String message) throws ValidationException {
        super();
        if (senderId == receiverId) {
            throw new ValidationException("You cannot send a learning request to yourself.");
        }
        this.senderId = senderId;
        this.receiverId = receiverId;
        this.requestedSkill = Validator.requireText(requestedSkill, "Requested skill", 2, 40);
        this.offeredSkill = (offeredSkill == null || offeredSkill.isBlank())
                ? null : Validator.requireText(offeredSkill, "Offered skill", 2, 40);
        this.message = Validator.optionalText(message, "Message", 300);
        this.status = RequestStatus.PENDING;
        this.updatedAt = getCreatedAt();
    }

    /** The only way to change status - every change is validated against RequestStatus' rules. */
    public void transitionTo(RequestStatus next) throws InvalidRequestStatusException {
        if (!status.canTransitionTo(next)) {
            throw new InvalidRequestStatusException(
                    "Cannot change a " + status + " request to " + next + ".");
        }
        this.status = next;
        this.updatedAt = System.currentTimeMillis();
    }

    public boolean involves(long userId) {
        return senderId == userId || receiverId == userId;
    }

    public long getOtherParty(long userId) {
        return userId == senderId ? receiverId : senderId;
    }

    public boolean isReciprocal() {
        return offeredSkill != null;
    }

    public boolean isActive() {
        return status.isActive();
    }

    public long getSenderId() {
        return senderId;
    }

    public long getReceiverId() {
        return receiverId;
    }

    public String getRequestedSkill() {
        return requestedSkill;
    }

    public String getOfferedSkill() {
        return offeredSkill;
    }

    public String getMessage() {
        return message;
    }

    public RequestStatus getStatus() {
        return status;
    }

    public long getUpdatedAt() {
        return updatedAt;
    }
}
