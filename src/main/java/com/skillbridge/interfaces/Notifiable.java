package com.skillbridge.interfaces;

/**
 * Anything that can receive an in-app notification.
 * {@code NotificationService} depends on this interface rather than on {@code Student},
 * so another kind of user (for example an administrator) could receive notifications
 * without changing the service.
 */
public interface Notifiable {

    long getNotificationRecipientId();

    String getNotificationDisplayName();
}
