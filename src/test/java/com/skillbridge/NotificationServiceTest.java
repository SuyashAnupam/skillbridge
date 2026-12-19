package com.skillbridge;

import com.skillbridge.enums.NotificationType;
import com.skillbridge.exceptions.AccessDeniedException;
import com.skillbridge.interfaces.Notifiable;
import com.skillbridge.model.Notification;
import com.skillbridge.notification.NotificationService;
import com.skillbridge.repository.FileStorageManager;
import com.skillbridge.repository.JsonFileRepository;
import com.skillbridge.repository.Repository;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Predicate;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

public class NotificationServiceTest {

    private Path dir;
    private NotificationService service;
    private final List<String> savingThreads = new CopyOnWriteArrayList<>();

    /** Wraps the real repository and records which thread performs each save. */
    private class RecordingRepository implements Repository<Notification> {
        private final Repository<Notification> inner;

        RecordingRepository(Repository<Notification> inner) {
            this.inner = inner;
        }

        @Override
        public Notification save(Notification n) {
            savingThreads.add(Thread.currentThread().getName());
            return inner.save(n);
        }

        @Override
        public Optional<Notification> findById(long id) {
            return inner.findById(id);
        }

        @Override
        public List<Notification> findAll() {
            return inner.findAll();
        }

        @Override
        public List<Notification> findWhere(Predicate<Notification> c) {
            return inner.findWhere(c);
        }

        @Override
        public boolean deleteById(long id) {
            return inner.deleteById(id);
        }

        @Override
        public int count() {
            return inner.count();
        }
    }

    private static Notifiable recipient(long id) {
        return new Notifiable() {   // anonymous class implementing the interface
            @Override
            public long getNotificationRecipientId() {
                return id;
            }

            @Override
            public String getNotificationDisplayName() {
                return "User " + id;
            }
        };
    }

    @Before
    public void setUp() throws Exception {
        dir = TestSupport.tempDataDir();
        Repository<Notification> repo = new JsonFileRepository<>(new FileStorageManager(dir), "notifications.json", Notification.class);
        service = new NotificationService(new RecordingRepository(repo));
    }

    @After
    public void tearDown() throws Exception {
        service.shutdown();
        TestSupport.deleteRecursively(dir);
    }

    @Test
    public void notificationsAreStoredOnTheBackgroundWorkerThread() {
        service.notify(recipient(1), NotificationType.REQUEST_RECEIVED, "first");
        service.notify(recipient(1), NotificationType.REQUEST_ACCEPTED, "second");
        service.notify(recipient(2), NotificationType.WELCOME, "other user");
        service.flush();

        assertEquals(3, service.getDeliveredCount());
        assertEquals(2, service.getNotifications(1).size());
        assertEquals("second", service.getNotifications(1).get(0).getMessage()); // newest first
        assertTrue(savingThreads.stream().allMatch(t -> t.equals("notification-worker")));
    }

    @Test
    public void markingReadIsLimitedToTheOwner() throws Exception {
        service.notify(recipient(7), NotificationType.FEEDBACK_RECEIVED, "rated 5/5");
        service.flush();
        long id = service.getNotifications(7).get(0).getId();
        assertEquals(1, service.countUnread(7));

        try {
            service.markRead(id, 8);
            fail("another user must not mark it read");
        } catch (AccessDeniedException expected) {
            // expected
        }
        service.markRead(id, 7);
        assertEquals(0, service.countUnread(7));
    }
}
