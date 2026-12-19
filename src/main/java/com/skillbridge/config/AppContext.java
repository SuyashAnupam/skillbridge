package com.skillbridge.config;

import com.skillbridge.matching.MatchEngine;
import com.skillbridge.model.Feedback;
import com.skillbridge.model.LearningExchange;
import com.skillbridge.model.LearningRequest;
import com.skillbridge.model.Notification;
import com.skillbridge.model.Student;
import com.skillbridge.notification.NotificationService;
import com.skillbridge.repository.FileStorageManager;
import com.skillbridge.repository.JsonFileRepository;
import com.skillbridge.repository.Repository;
import com.skillbridge.service.ExchangeManager;
import com.skillbridge.service.FeedbackService;
import com.skillbridge.service.RequestManager;
import com.skillbridge.service.SessionManager;
import com.skillbridge.service.UserManager;

/**
 * Creates every object the application needs and connects them (the "composition root").
 * Controllers receive this context and ask it for the services they use.
 */
public class AppContext {

    private final FileStorageManager storage;
    private final NotificationService notificationService;
    private final UserManager userManager;
    private final ExchangeManager exchangeManager;
    private final RequestManager requestManager;
    private final FeedbackService feedbackService;
    private final SessionManager sessionManager = new SessionManager();
    private final MatchEngine matchEngine = new MatchEngine();

    public AppContext(AppConfig config) {
        this.storage = new FileStorageManager(config.getDataDirectory());

        // One generic repository class, five different entity types (generics)
        Repository<Student> students = new JsonFileRepository<>(storage, "students.json", Student.class);
        Repository<LearningRequest> requests = new JsonFileRepository<>(storage, "requests.json", LearningRequest.class);
        Repository<LearningExchange> exchanges = new JsonFileRepository<>(storage, "exchanges.json", LearningExchange.class);
        Repository<Feedback> feedback = new JsonFileRepository<>(storage, "feedback.json", Feedback.class);
        Repository<Notification> notifications = new JsonFileRepository<>(storage, "notifications.json", Notification.class);

        this.notificationService = new NotificationService(notifications);
        this.userManager = new UserManager(students, notificationService);
        this.exchangeManager = new ExchangeManager(exchanges, requests, userManager, notificationService);
        this.requestManager = new RequestManager(requests, exchangeManager, userManager, notificationService);
        this.feedbackService = new FeedbackService(feedback, exchangeManager, userManager, notificationService);
    }

    public void shutdown() {
        notificationService.shutdown();
    }

    public FileStorageManager getStorage() {
        return storage;
    }

    public NotificationService getNotificationService() {
        return notificationService;
    }

    public UserManager getUserManager() {
        return userManager;
    }

    public ExchangeManager getExchangeManager() {
        return exchangeManager;
    }

    public RequestManager getRequestManager() {
        return requestManager;
    }

    public FeedbackService getFeedbackService() {
        return feedbackService;
    }

    public SessionManager getSessionManager() {
        return sessionManager;
    }

    public MatchEngine getMatchEngine() {
        return matchEngine;
    }
}
