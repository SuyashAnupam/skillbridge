package com.skillbridge.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.skillbridge.config.AppContext;
import com.skillbridge.enums.ProficiencyLevel;
import com.skillbridge.enums.SkillCategory;
import com.skillbridge.exceptions.AccessDeniedException;
import com.skillbridge.exceptions.SkillBridgeException;
import com.skillbridge.matching.MatchResult;
import com.skillbridge.model.Feedback;
import com.skillbridge.model.Student;
import com.skillbridge.util.EnumParser;
import com.skillbridge.util.JsonUtil;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** GET /api/students, GET /api/students/me, GET /api/students/{id}, PUT /api/students/{id} */
public class StudentController extends BaseController {

    public StudentController(AppContext app) {
        super(app, "/api/students");
    }

    @Override
    protected ApiResponse route(ApiRequest req) throws SkillBridgeException {
        if (req.matches("GET")) {
            return list(req);
        }
        if (req.matches("GET", "me")) {
            return ApiResponse.ok(Map.of("user", Views.studentPrivate(app.getUserManager().getStudent(req.requireUserId()))));
        }
        if (req.matches("PUT", "me")) {
            return update(req, req.requireUserId());
        }
        if (req.matches("GET", "{id}")) {
            return detail(req, req.idAt(0));
        }
        if (req.matches("PUT", "{id}")) {
            long id = req.idAt(0);
            if (id != req.requireUserId()) {
                throw new AccessDeniedException("You can only edit your own profile.");
            }
            return update(req, id);
        }
        return null;
    }

    private ApiResponse list(ApiRequest req) throws SkillBridgeException {
        SkillCategory category = req.query("category") == null ? null
                : EnumParser.parse(SkillCategory.class, req.query("category"), "Category");
        ProficiencyLevel level = req.query("level") == null ? null
                : EnumParser.parse(ProficiencyLevel.class, req.query("level"), "Level");
        Optional<Student> viewer = req.optionalUserId().flatMap(app.getUserManager()::findById);

        List<Map<String, Object>> items = new ArrayList<>();
        for (Student s : app.getUserManager().searchStudents(req.query("q"), category, level)) {
            if (viewer.isPresent() && viewer.get().getId() == s.getId()) {
                continue; // you don't need to discover yourself
            }
            Map<String, Object> view = Views.studentPublic(s);
            if (viewer.isPresent()) {
                MatchResult match = app.getMatchEngine().calculate(viewer.get(), s);
                view.put("matchScore", match.getScore());
                view.put("matchCategory", match.getCategory().name());
            }
            items.add(view);
        }
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("count", items.size());
        body.put("students", items);
        return ApiResponse.ok(body);
    }

    private ApiResponse detail(ApiRequest req, long id) throws SkillBridgeException {
        Student student = app.getUserManager().getStudent(id);
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("student", Views.studentPublic(student));
        List<Map<String, Object>> feedback = new ArrayList<>();
        for (Feedback f : app.getFeedbackService().getFeedbackFor(id)) {
            feedback.add(Views.feedback(f, app.getUserManager()));
        }
        body.put("feedback", feedback);
        if (req.isLoggedIn() && req.requireUserId() != id) {
            Student me = app.getUserManager().getStudent(req.requireUserId());
            body.put("match", Views.match(app.getMatchEngine().calculate(me, student)));
        }
        return ApiResponse.ok(body);
    }

    private ApiResponse update(ApiRequest req, long id) throws SkillBridgeException {
        JsonNode body = req.jsonBody();
        Student updated = app.getUserManager().updateProfile(id,
                JsonUtil.text(body, "name"),
                JsonUtil.text(body, "department"),
                JsonUtil.requireInt(body, "academicYear"),
                JsonUtil.text(body, "bio"));
        return ApiResponse.ok(Map.of("user", Views.studentPrivate(updated)));
    }
}
