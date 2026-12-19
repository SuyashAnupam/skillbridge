package com.skillbridge.enums;

/** Kinds of in-app notifications. The title is shown in the notification panel. */
public enum NotificationType {
    WELCOME("Welcome to SkillBridge"),
    REQUEST_RECEIVED("New learning request"),
    REQUEST_ACCEPTED("Request accepted"),
    REQUEST_REJECTED("Request declined"),
    REQUEST_CANCELLED("Request cancelled"),
    SESSION_RECORDED("Session recorded"),
    EXCHANGE_COMPLETED("Exchange completed"),
    FEEDBACK_RECEIVED("New feedback");

    private final String title;

    NotificationType(String title) {
        this.title = title;
    }

    public String getTitle() {
        return title;
    }
}
