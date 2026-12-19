package com.skillbridge.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.skillbridge.config.AppContext;
import com.skillbridge.exceptions.SkillBridgeException;
import com.skillbridge.model.LearningExchange;
import com.skillbridge.model.LearningRequest;
import com.skillbridge.util.JsonUtil;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** GET/POST /api/requests and PUT /api/requests/{id}/accept|reject|cancel */
public class RequestController extends BaseController {

    public RequestController(AppContext app) {
        super(app, "/api/requests");
    }

    @Override
    protected ApiResponse route(ApiRequest req) throws SkillBridgeException {
        if (req.matches("GET")) {
            long me = req.requireUserId();
            Map<String, Object> body = new LinkedHashMap<>();
            body.put("received", views(app.getRequestManager().getReceivedRequests(me), me));
            body.put("sent", views(app.getRequestManager().getSentRequests(me), me));
            return ApiResponse.ok(body);
        }
        if (req.matches("POST")) {
            long me = req.requireUserId();
            JsonNode body = req.jsonBody();
            LearningRequest created = app.getRequestManager().sendRequest(me,
                    JsonUtil.requireLong(body, "receiverId"),
                    JsonUtil.text(body, "requestedSkill"),
                    JsonUtil.text(body, "offeredSkill"),
                    JsonUtil.text(body, "message"));
            return ApiResponse.created(Map.of("request", Views.request(created, me, app.getUserManager())));
        }
        if (req.matches("PUT", "{id}", "accept")) {
            long me = req.requireUserId();
            LearningExchange exchange = app.getRequestManager().accept(req.idAt(0), me);
            Map<String, Object> body = new LinkedHashMap<>();
            body.put("request", Views.request(app.getRequestManager().getRequest(req.idAt(0)), me, app.getUserManager()));
            body.put("exchange", Views.exchange(exchange, me, app.getUserManager(), false));
            return ApiResponse.ok(body);
        }
        if (req.matches("PUT", "{id}", "reject")) {
            long me = req.requireUserId();
            LearningRequest r = app.getRequestManager().reject(req.idAt(0), me);
            return ApiResponse.ok(Map.of("request", Views.request(r, me, app.getUserManager())));
        }
        if (req.matches("PUT", "{id}", "cancel")) {
            long me = req.requireUserId();
            LearningRequest r = app.getRequestManager().cancel(req.idAt(0), me);
            return ApiResponse.ok(Map.of("request", Views.request(r, me, app.getUserManager())));
        }
        return null;
    }

    private List<Map<String, Object>> views(List<LearningRequest> list, long me) {
        List<Map<String, Object>> out = new ArrayList<>();
        for (LearningRequest r : list) {
            out.add(Views.request(r, me, app.getUserManager()));
        }
        return out;
    }
}
