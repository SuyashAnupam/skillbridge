package com.skillbridge.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.skillbridge.config.AppContext;
import com.skillbridge.exceptions.SkillBridgeException;
import com.skillbridge.model.Student;
import com.skillbridge.service.SessionManager;
import com.skillbridge.util.JsonUtil;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

/** POST /api/auth/register, POST /api/auth/login, POST /api/auth/logout, GET /api/auth/me, GET /api/auth/session */
public class AuthController extends BaseController {

    public AuthController(AppContext app) {
        super(app, "/api/auth");
    }

    @Override
    protected ApiResponse route(ApiRequest req) throws SkillBridgeException {
        if (req.matches("POST", "register")) {
            JsonNode body = req.jsonBody();
            Student student = app.getUserManager().register(
                    JsonUtil.text(body, "name"),
                    JsonUtil.text(body, "email"),
                    JsonUtil.text(body, "password"),
                    JsonUtil.text(body, "department"),
                    JsonUtil.requireInt(body, "academicYear"));
            return loggedIn(req, ApiResponse.created(userPayload(student)), student);
        }
        if (req.matches("POST", "login")) {
            JsonNode body = req.jsonBody();
            Student student = app.getUserManager().authenticate(
                    JsonUtil.text(body, "email"), JsonUtil.text(body, "password"));
            return loggedIn(req, ApiResponse.ok(userPayload(student)), student);
        }
        if (req.matches("POST", "logout")) {
            app.getSessionManager().invalidate(req.getSessionToken());
            return ApiResponse.message("Logged out.")
                    .withCookie(SessionManager.COOKIE_NAME + "=; Path=/; HttpOnly; SameSite=Lax; Max-Age=0");
        }
        if (req.matches("GET", "session")) {
            // Like /me, but answers 200 for guests too, so the browser does not log an error on public pages
            Map<String, Object> payload = new LinkedHashMap<>();
            Optional<Student> student = req.optionalUserId().flatMap(app.getUserManager()::findById);
            payload.put("authenticated", student.isPresent());
            if (student.isPresent()) {
                payload.put("user", Views.studentPrivate(student.get()));
                payload.put("unreadNotifications", app.getNotificationService().countUnread(student.get().getId()));
            }
            return ApiResponse.ok(payload);
        }
        if (req.matches("GET", "me")) {
            Student student = app.getUserManager().getStudent(req.requireUserId());
            Map<String, Object> payload = userPayload(student);
            payload.put("unreadNotifications", app.getNotificationService().countUnread(student.getId()));
            return ApiResponse.ok(payload);
        }
        return null;
    }

    private ApiResponse loggedIn(ApiRequest req, ApiResponse response, Student student) {
        String token = app.getSessionManager().createSession(student.getId());
        long maxAge = SessionManager.SESSION_LENGTH_MILLIS / 1000;
        // When deployed behind HTTPS (e.g. Render), mark the cookie Secure so it is never sent over plain HTTP
        String secure = req.isHttps() ? "; Secure" : "";
        return response.withCookie(SessionManager.COOKIE_NAME + "=" + token
                + "; Path=/; HttpOnly; SameSite=Lax; Max-Age=" + maxAge + secure);
    }

    private Map<String, Object> userPayload(Student student) {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("user", Views.studentPrivate(student));
        return payload;
    }
}
