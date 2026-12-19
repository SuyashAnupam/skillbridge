package com.skillbridge.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.skillbridge.config.AppContext;
import com.skillbridge.exceptions.SkillBridgeException;
import com.skillbridge.model.Feedback;
import com.skillbridge.model.Student;
import com.skillbridge.util.JsonUtil;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** POST /api/feedback, GET /api/feedback/{studentId} */
public class FeedbackController extends BaseController {

    public FeedbackController(AppContext app) {
        super(app, "/api/feedback");
    }

    @Override
    protected ApiResponse route(ApiRequest req) throws SkillBridgeException {
        if (req.matches("POST")) {
            long me = req.requireUserId();
            JsonNode body = req.jsonBody();
            Feedback f = app.getFeedbackService().submit(
                    JsonUtil.requireLong(body, "exchangeId"), me,
                    JsonUtil.requireInt(body, "rating"),
                    JsonUtil.text(body, "comment"));
            return ApiResponse.created(Map.of("feedback", Views.feedback(f, app.getUserManager())));
        }
        if (req.matches("GET", "{id}")) {
            Student student = app.getUserManager().getStudent(req.idAt(0));
            List<Map<String, Object>> items = new ArrayList<>();
            for (Feedback f : app.getFeedbackService().getFeedbackFor(student.getId())) {
                items.add(Views.feedback(f, app.getUserManager()));
            }
            Map<String, Object> body = new LinkedHashMap<>();
            body.put("averageRating", student.getAverageRating());
            body.put("ratingCount", student.getRatingCount());
            body.put("feedback", items);
            return ApiResponse.ok(body);
        }
        return null;
    }
}
