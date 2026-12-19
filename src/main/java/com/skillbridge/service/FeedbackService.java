package com.skillbridge.service;

import com.skillbridge.enums.NotificationType;
import com.skillbridge.exceptions.AccessDeniedException;
import com.skillbridge.exceptions.DuplicateFeedbackException;
import com.skillbridge.exceptions.InvalidExchangeStateException;
import com.skillbridge.exceptions.NotFoundException;
import com.skillbridge.exceptions.ValidationException;
import com.skillbridge.model.Feedback;
import com.skillbridge.model.LearningExchange;
import com.skillbridge.model.Student;
import com.skillbridge.notification.NotificationService;
import com.skillbridge.repository.Repository;

import java.util.Comparator;
import java.util.List;

/** Ratings and written feedback after a completed exchange. */
public class FeedbackService {

    private final Repository<Feedback> feedbackRepository;
    private final ExchangeManager exchanges;
    private final UserManager users;
    private final NotificationService notifications;

    public FeedbackService(Repository<Feedback> feedbackRepository, ExchangeManager exchanges,
                           UserManager users, NotificationService notifications) {
        this.feedbackRepository = feedbackRepository;
        this.exchanges = exchanges;
        this.users = users;
        this.notifications = notifications;
    }

    public synchronized Feedback submit(long exchangeId, long reviewerId, int rating, String comment)
            throws NotFoundException, AccessDeniedException, InvalidExchangeStateException,
            DuplicateFeedbackException, ValidationException {
        LearningExchange exchange = exchanges.getExchange(exchangeId);
        if (!exchange.involves(reviewerId)) {
            throw new AccessDeniedException("You can only review exchanges you took part in.");
        }
        if (!exchange.isCompleted()) {
            throw new InvalidExchangeStateException("Feedback can be given only after the exchange is completed.");
        }
        if (hasReviewed(exchangeId, reviewerId)) {
            throw new DuplicateFeedbackException("You have already left feedback for this exchange.");
        }
        long revieweeId = exchange.getPartnerId(reviewerId);
        Feedback feedback = new Feedback(exchangeId, reviewerId, revieweeId, rating, comment); // validates rating
        feedbackRepository.save(feedback);
        users.recordRating(revieweeId, rating);

        Student reviewer = users.getStudent(reviewerId);
        notifications.notify(users.getStudent(revieweeId), NotificationType.FEEDBACK_RECEIVED,
                reviewer.getName() + " rated your exchange " + rating + "/5.");
        return feedback;
    }

    public boolean hasReviewed(long exchangeId, long reviewerId) {
        return !feedbackRepository.findWhere(f -> f.getExchangeId() == exchangeId && f.getReviewerId() == reviewerId)
                .isEmpty();
    }

    public List<Feedback> getFeedbackFor(long studentId) {
        List<Feedback> list = feedbackRepository.findWhere(f -> f.getRevieweeId() == studentId);
        list.sort(Comparator.comparingLong(Feedback::getCreatedAt).reversed());
        return list;
    }

    public List<Feedback> getAllFeedback() {
        return feedbackRepository.findAll();
    }
}
