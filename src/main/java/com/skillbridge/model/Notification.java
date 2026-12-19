package com.skillbridge.model;

import com.skillbridge.enums.NotificationType;

/** A stored in-app notification. (No real email or SMS is sent.) */
public class Notification extends BaseEntity {

    private long recipientId;
    private NotificationType type;
    private String message;
    private boolean read;

    private Notification() {
        super();
    }

    public Notification(long recipientId, NotificationType type, String message) {
        super();
        this.recipientId = recipientId;
        this.type = type;
        this.message = message;
        this.read = false;
    }

    public void markAsRead() {
        this.read = true;
    }

    public long getRecipientId() {
        return recipientId;
    }

    public NotificationType getType() {
        return type;
    }

    public String getTitle() {
        return type.getTitle();
    }

    public String getMessage() {
        return message;
    }

    public boolean isRead() {
        return read;
    }
}
