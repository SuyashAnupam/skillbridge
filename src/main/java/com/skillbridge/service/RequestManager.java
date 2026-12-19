package com.skillbridge.service;

import com.skillbridge.enums.NotificationType;
import com.skillbridge.enums.RequestStatus;
import com.skillbridge.exceptions.AccessDeniedException;
import com.skillbridge.exceptions.DuplicateRequestException;
import com.skillbridge.exceptions.InvalidRequestStatusException;
import com.skillbridge.exceptions.NotFoundException;
import com.skillbridge.exceptions.UserNotFoundException;
import com.skillbridge.exceptions.ValidationException;
import com.skillbridge.model.LearningExchange;
import com.skillbridge.model.LearningRequest;
import com.skillbridge.model.Skill;
import com.skillbridge.model.Student;
import com.skillbridge.notification.NotificationService;
import com.skillbridge.repository.Repository;

import java.util.Comparator;
import java.util.List;

/** The learning-request workflow: send, accept, reject, cancel. */
public class RequestManager {

    private final Repository<LearningRequest> requests;
    private final ExchangeManager exchangeManager;
    private final UserManager users;
    private final NotificationService notifications;

    public RequestManager(Repository<LearningRequest> requests, ExchangeManager exchangeManager,
                          UserManager users, NotificationService notifications) {
        this.requests = requests;
        this.exchangeManager = exchangeManager;
        this.users = users;
        this.notifications = notifications;
    }

    /** Overload: one-way request, nothing offered in return. */
    public LearningRequest sendRequest(long senderId, long receiverId, String requestedSkill, String message)
            throws ValidationException, UserNotFoundException, DuplicateRequestException {
        return sendRequest(senderId, receiverId, requestedSkill, null, message);
    }

    public synchronized LearningRequest sendRequest(long senderId, long receiverId, String requestedSkill,
                                                    String offeredSkill, String message)
            throws ValidationException, UserNotFoundException, DuplicateRequestException {
        Student sender = users.getStudent(senderId);
        Student receiver = users.getStudent(receiverId);

        LearningRequest request = new LearningRequest(senderId, receiverId, requestedSkill, offeredSkill, message);

        if (!receiver.teaches(request.getRequestedSkill())) {
            throw new ValidationException(receiver.getName() + " does not list '" + request.getRequestedSkill()
                    + "' as a skill they can teach.");
        }
        if (request.getOfferedSkill() != null && !sender.teaches(request.getOfferedSkill())) {
            throw new ValidationException("Add '" + request.getOfferedSkill()
                    + "' to your Skills I Can Teach before offering it.");
        }
        checkForDuplicate(request);

        requests.save(request);
        String offer = request.isReciprocal() ? " and offered " + request.getOfferedSkill() + " in return" : "";
        notifications.notify(receiver, NotificationType.REQUEST_RECEIVED,
                sender.getName() + " wants to learn " + request.getRequestedSkill() + " from you" + offer + ".");
        return request;
    }

    /**
     * Blocks a second active request for the same exchange: same sender, receiver and requested skill,
     * or the mirror-image request the other student already sent.
     */
    private void checkForDuplicate(LearningRequest candidate) throws DuplicateRequestException {
        for (LearningRequest existing : requests.findWhere(LearningRequest::isActive)) {
            boolean sameDirection = existing.getSenderId() == candidate.getSenderId()
                    && existing.getReceiverId() == candidate.getReceiverId()
                    && Skill.normalize(existing.getRequestedSkill()).equals(Skill.normalize(candidate.getRequestedSkill()));
            if (sameDirection) {
                throw new DuplicateRequestException("You already have an active request to learn "
                        + candidate.getRequestedSkill() + " from this student (status " + existing.getStatus() + ").");
            }
            boolean mirror = candidate.getOfferedSkill() != null && existing.getOfferedSkill() != null
                    && existing.getSenderId() == candidate.getReceiverId()
                    && existing.getReceiverId() == candidate.getSenderId()
                    && Skill.normalize(existing.getRequestedSkill()).equals(Skill.normalize(candidate.getOfferedSkill()))
                    && Skill.normalize(existing.getOfferedSkill()).equals(Skill.normalize(candidate.getRequestedSkill()));
            if (mirror) {
                throw new DuplicateRequestException(
                        "This student has already proposed the same exchange to you. Check your received requests.");
            }
        }
    }

    public synchronized LearningExchange accept(long requestId, long userId)
            throws NotFoundException, AccessDeniedException, InvalidRequestStatusException, UserNotFoundException {
        LearningRequest request = getRequest(requestId);
        if (request.getReceiverId() != userId) {
            throw new AccessDeniedException("Only the student who received this request can accept it.");
        }
        request.transitionTo(RequestStatus.ACCEPTED);
        requests.save(request);
        LearningExchange exchange = exchangeManager.createFromRequest(request);

        Student receiver = users.getStudent(userId);
        notifications.notify(users.getStudent(request.getSenderId()), NotificationType.REQUEST_ACCEPTED,
                receiver.getName() + " accepted your request to learn " + request.getRequestedSkill()
                        + ". Your exchange has started.");
        return exchange;
    }

    public synchronized LearningRequest reject(long requestId, long userId)
            throws NotFoundException, AccessDeniedException, InvalidRequestStatusException, UserNotFoundException {
        LearningRequest request = getRequest(requestId);
        if (request.getReceiverId() != userId) {
            throw new AccessDeniedException("Only the student who received this request can decline it.");
        }
        request.transitionTo(RequestStatus.REJECTED);
        requests.save(request);
        notifications.notify(users.getStudent(request.getSenderId()), NotificationType.REQUEST_REJECTED,
                users.getStudent(userId).getName() + " declined your request to learn " + request.getRequestedSkill() + ".");
        return request;
    }

    public synchronized LearningRequest cancel(long requestId, long userId)
            throws NotFoundException, AccessDeniedException, InvalidRequestStatusException, UserNotFoundException {
        LearningRequest request = getRequest(requestId);
        if (request.getSenderId() != userId) {
            throw new AccessDeniedException("Only the student who sent this request can cancel it.");
        }
        request.transitionTo(RequestStatus.CANCELLED);
        requests.save(request);
        notifications.notify(users.getStudent(request.getReceiverId()), NotificationType.REQUEST_CANCELLED,
                users.getStudent(userId).getName() + " cancelled their request to learn " + request.getRequestedSkill() + ".");
        return request;
    }

    public LearningRequest getRequest(long requestId) throws NotFoundException {
        return requests.findById(requestId)
                .orElseThrow(() -> new NotFoundException("Request " + requestId + " not found."));
    }

    public List<LearningRequest> getSentRequests(long userId) {
        return sortedNewestFirst(requests.findWhere(r -> r.getSenderId() == userId));
    }

    public List<LearningRequest> getReceivedRequests(long userId) {
        return sortedNewestFirst(requests.findWhere(r -> r.getReceiverId() == userId));
    }

    public long countReceivedPending(long userId) {
        return requests.findWhere(r -> r.getReceiverId() == userId && r.getStatus() == RequestStatus.PENDING).size();
    }

    public long countSentPending(long userId) {
        return requests.findWhere(r -> r.getSenderId() == userId && r.getStatus() == RequestStatus.PENDING).size();
    }

    private List<LearningRequest> sortedNewestFirst(List<LearningRequest> list) {
        list.sort(Comparator.comparingLong(LearningRequest::getUpdatedAt).reversed()
                .thenComparing(Comparator.comparingLong(LearningRequest::getId).reversed()));
        return list;
    }
}
