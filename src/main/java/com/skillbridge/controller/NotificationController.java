package com.skillbridge.controller;

import com.skillbridge.config.AppContext;
import com.skillbridge.exceptions.SkillBridgeException;
import com.skillbridge.model.Notification;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** GET /api/notifications, PUT /api/notifications/{id}/read, PUT /api/notifications/read-all */
public class NotificationController extends BaseController {

    public NotificationController(AppContext app) {
        super(app, "/api/notifications");
    }

    @Override
    protected ApiResponse route(ApiRequest req) throws SkillBridgeException {
        if (req.matches("GET")) {
            long me = req.requireUserId();
            List<Map<String, Object>> items = new ArrayList<>();
            for (Notification n : app.getNotificationService().getNotifications(me)) {
                if (items.size() >= 40) {
                    break;
                }
                items.add(Views.notification(n));
            }
            Map<String, Object> body = new LinkedHashMap<>();
            body.put("unreadCount", app.getNotificationService().countUnread(me));
            body.put("notifications", items);
            return ApiResponse.ok(body);
        }
        if (req.matches("PUT", "read-all")) {
            int changed = app.getNotificationService().markAllRead(req.requireUserId());
            return ApiResponse.ok(Map.of("updated", changed));
        }
        if (req.matches("PUT", "{id}", "read")) {
            Notification n = app.getNotificationService().markRead(req.idAt(0), req.requireUserId());
            return ApiResponse.ok(Map.of("notification", Views.notification(n)));
        }
        return null;
    }
}
