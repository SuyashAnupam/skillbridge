package com.skillbridge.service;

import java.security.SecureRandom;
import java.util.Base64;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Keeps track of who is logged in. A random token is stored in an HttpOnly cookie;
 * the server maps it to a user id. Sessions live in memory, so a server restart logs everyone out
 * (their accounts and data are kept on disk).
 */
public class SessionManager {

    public static final String COOKIE_NAME = "SB_SESSION";
    public static final long SESSION_LENGTH_MILLIS = 24L * 60 * 60 * 1000; // 24 hours

    private static final SecureRandom RANDOM = new SecureRandom();

    /** Small nested class: one login session. */
    private static final class Session {
        private final long userId;
        private final long expiresAt;

        private Session(long userId, long expiresAt) {
            this.userId = userId;
            this.expiresAt = expiresAt;
        }
    }

    // ConcurrentHashMap because many HTTP threads read and write sessions at the same time
    private final Map<String, Session> sessions = new ConcurrentHashMap<>();

    public String createSession(long userId) {
        byte[] bytes = new byte[32];
        RANDOM.nextBytes(bytes);
        String token = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        sessions.put(token, new Session(userId, System.currentTimeMillis() + SESSION_LENGTH_MILLIS));
        return token;
    }

    public Optional<Long> getUserId(String token) {
        if (token == null) {
            return Optional.empty();
        }
        Session session = sessions.get(token);
        if (session == null) {
            return Optional.empty();
        }
        if (session.expiresAt < System.currentTimeMillis()) {
            sessions.remove(token);
            return Optional.empty();
        }
        return Optional.of(session.userId);
    }

    public void invalidate(String token) {
        if (token != null) {
            sessions.remove(token);
        }
    }
}
