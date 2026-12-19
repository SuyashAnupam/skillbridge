package com.skillbridge.service;

import com.skillbridge.enums.NotificationType;
import com.skillbridge.enums.RequestStatus;
import com.skillbridge.exceptions.AccessDeniedException;
import com.skillbridge.exceptions.InvalidExchangeStateException;
import com.skillbridge.exceptions.InvalidRequestStatusException;
import com.skillbridge.exceptions.NotFoundException;
import com.skillbridge.exceptions.UserNotFoundException;
import com.skillbridge.exceptions.ValidationException;
import com.skillbridge.model.LearningExchange;
import com.skillbridge.model.LearningRequest;
import com.skillbridge.model.Student;
import com.skillbridge.notification.NotificationService;
import com.skillbridge.repository.Repository;

import java.util.Comparator;
import java.util.List;

/** Learning exchanges: created from accepted requests, progressed session by session, then completed. */
public class ExchangeManager {

    private final Repository<LearningExchange> exchanges;
    private final Repository<LearningRequest> requests;
    private final UserManager users;
    private final NotificationService notifications;

    public ExchangeManager(Repository<LearningExchange> exchanges, Repository<LearningRequest> requests,
                           UserManager users, NotificationService notifications) {
        this.exchanges = exchanges;
        this.requests = requests;
        this.users = users;
        this.notifications = notifications;
    }

    /** Called by RequestManager right after a request is accepted. */
    LearningExchange createFromRequest(LearningRequest request) {
        return exchanges.save(new LearningExchange(request));
    }

    public LearningExchange getExchange(long id) throws NotFoundException {
        return exchanges.findById(id).orElseThrow(() -> new NotFoundException("Exchange " + id + " not found."));
    }

    public List<LearningExchange> getExchangesFor(long userId) {
        List<LearningExchange> list = exchanges.findWhere(e -> e.involves(userId));
        list.sort(Comparator.comparing(LearningExchange::isCompleted)       // active first
                .thenComparing(Comparator.comparingLong(LearningExchange::getCreatedAt).reversed()));
        return list;
    }

    public List<LearningExchange> getAllExchanges() {
        return exchanges.findAll();
    }

    public synchronized LearningExchange recordSession(long exchangeId, long userId, String note)
            throws NotFoundException, AccessDeniedException, InvalidExchangeStateException,
            ValidationException {
        LearningExchange exchange = getParticipantExchange(exchangeId, userId);
        exchange.recordSession(note);
        exchanges.save(exchange);
        Student actor = users.getStudent(userId);
        Student partner = users.getStudent(exchange.getPartnerId(userId));
        notifications.notify(partner, NotificationType.SESSION_RECORDED,
                actor.getName() + " recorded session " + exchange.getCompletedSessions() + " of "
                        + exchange.getPlannedSessions() + " in your exchange.");
        return exchange;
    }

    public synchronized LearningExchange complete(long exchangeId, long userId)
            throws NotFoundException, AccessDeniedException, InvalidExchangeStateException,
            InvalidRequestStatusException, UserNotFoundException {
        LearningExchange exchange = getParticipantExchange(exchangeId, userId);
        exchange.complete();
        exchanges.save(exchange);

        LearningRequest request = requests.findById(exchange.getRequestId())
                .orElseThrow(() -> new NotFoundException("Original request for exchange " + exchangeId + " is missing."));
        request.transitionTo(RequestStatus.COMPLETED);
        requests.save(request);

        Student actor = users.getStudent(userId);
        Student partner = users.getStudent(exchange.getPartnerId(userId));
        notifications.notify(partner, NotificationType.EXCHANGE_COMPLETED,
                actor.getName() + " marked your exchange as completed. You can now leave feedback.");
        return exchange;
    }

    private LearningExchange getParticipantExchange(long exchangeId, long userId)
            throws NotFoundException, AccessDeniedException {
        LearningExchange exchange = getExchange(exchangeId);
        if (!exchange.involves(userId)) {
            throw new AccessDeniedException("You are not part of this exchange.");
        }
        return exchange;
    }
}
