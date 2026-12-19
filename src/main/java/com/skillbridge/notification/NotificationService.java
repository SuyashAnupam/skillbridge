package com.skillbridge.notification;

import com.skillbridge.enums.NotificationType;
import com.skillbridge.exceptions.AccessDeniedException;
import com.skillbridge.exceptions.NotFoundException;
import com.skillbridge.interfaces.Notifiable;
import com.skillbridge.model.Notification;
import com.skillbridge.repository.Repository;

import java.util.Comparator;
import java.util.List;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Creates and stores in-app notifications on a background worker thread.
 *
 * Why a background thread? Accepting a request should respond to the user immediately;
 * building and saving the notification (a disk write) happens asynchronously on a
 * single-threaded {@link ExecutorService}, which also keeps notifications in order.
 * No real email/SMS is sent.
 */
public class NotificationService {

    private final Repository<Notification> repository;
    private final ExecutorService worker;
    private final AtomicInteger delivered = new AtomicInteger();

    public NotificationService(Repository<Notification> repository) {
        this.repository = repository;
        this.worker = Executors.newSingleThreadExecutor(task -> {
            Thread thread = new Thread(task, "notification-worker");
            thread.setDaemon(true); // never keeps the JVM alive on its own
            return thread;
        });
    }

    /** Queues a notification and returns straight away (asynchronous). */
    public void notify(Notifiable recipient, NotificationType type, String message) {
        long recipientId = recipient.getNotificationRecipientId();
        String recipientName = recipient.getNotificationDisplayName();
        worker.submit(() -> {
            try {
                repository.save(new Notification(recipientId, type, message));
                delivered.incrementAndGet();
                System.out.println("[" + Thread.currentThread().getName() + "] " + type + " -> " + recipientName);
            } catch (RuntimeException e) {
                System.err.println("[notification-worker] Failed to store notification: " + e.getMessage());
            }
        });
    }

    public List<Notification> getNotifications(long userId) {
        List<Notification> list = repository.findWhere(n -> n.getRecipientId() == userId);
        list.sort(Comparator.comparingLong(Notification::getCreatedAt).reversed()
                .thenComparing(Comparator.comparingLong(Notification::getId).reversed()));
        return list;
    }

    public long countUnread(long userId) {
        return repository.findWhere(n -> n.getRecipientId() == userId && !n.isRead()).size();
    }

    public Notification markRead(long notificationId, long userId) throws NotFoundException, AccessDeniedException {
        Notification notification = repository.findById(notificationId)
                .orElseThrow(() -> new NotFoundException("Notification " + notificationId + " not found."));
        if (notification.getRecipientId() != userId) {
            throw new AccessDeniedException("This notification belongs to another user.");
        }
        notification.markAsRead();
        return repository.save(notification);
    }

    public int markAllRead(long userId) {
        int changed = 0;
        for (Notification n : repository.findWhere(n -> n.getRecipientId() == userId && !n.isRead())) {
            n.markAsRead();
            repository.save(n);
            changed++;
        }
        return changed;
    }

    public int getDeliveredCount() {
        return delivered.get();
    }

    /** Blocks until every notification queued so far has been stored (used by tests and the demo seeder). */
    public void flush() {
        try {
            worker.submit(() -> { }).get(5, TimeUnit.SECONDS); // single thread → runs after earlier tasks
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } catch (ExecutionException | TimeoutException e) {
            System.err.println("[notification-worker] flush did not finish: " + e.getMessage());
        }
    }

    /** Graceful shutdown: finish queued work, then stop the thread. */
    public void shutdown() {
        worker.shutdown();
        try {
            if (!worker.awaitTermination(5, TimeUnit.SECONDS)) {
                worker.shutdownNow();
            }
        } catch (InterruptedException e) {
            worker.shutdownNow();
            Thread.currentThread().interrupt();
        }
    }
}
