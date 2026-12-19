package com.skillbridge.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.skillbridge.config.AppContext;
import com.skillbridge.enums.ProficiencyLevel;
import com.skillbridge.enums.SkillCategory;
import com.skillbridge.enums.SkillType;
import com.skillbridge.exceptions.SkillBridgeException;
import com.skillbridge.model.Skill;
import com.skillbridge.service.UserManager;
import com.skillbridge.util.EnumParser;
import com.skillbridge.util.JsonUtil;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** GET /api/skills, GET /api/skills/meta, POST /api/skills, DELETE /api/skills/{id} */
public class SkillController extends BaseController {

    public SkillController(AppContext app) {
        super(app, "/api/skills");
    }

    @Override
    protected ApiResponse route(ApiRequest req) throws SkillBridgeException {
        if (req.matches("GET")) {
            List<Map<String, Object>> rows = new ArrayList<>();
            for (UserManager.SkillSummary s : app.getUserManager().getSkillCatalog()) {
                Map<String, Object> row = new LinkedHashMap<>();
                row.put("name", s.getName());
                row.put("category", s.getCategory().name());
                row.put("categoryLabel", s.getCategory().getDisplayName());
                row.put("teacherCount", s.getTeacherCount());
                row.put("learnerCount", s.getLearnerCount());
                rows.add(row);
            }
            return ApiResponse.ok(Map.of("skills", rows));
        }
        if (req.matches("GET", "meta")) {
            return ApiResponse.ok(meta());
        }
        if (req.matches("POST")) {
            long userId = req.requireUserId();
            JsonNode body = req.jsonBody();
            Skill skill = app.getUserManager().addSkill(userId,
                    JsonUtil.text(body, "name"),
                    EnumParser.parse(SkillCategory.class, JsonUtil.text(body, "category"), "Category"),
                    EnumParser.parse(ProficiencyLevel.class, JsonUtil.text(body, "proficiency"), "Proficiency"),
                    EnumParser.parse(SkillType.class, JsonUtil.text(body, "type"), "Skill type"));
            Map<String, Object> out = new LinkedHashMap<>();
            out.put("skill", Views.skill(skill));
            out.put("user", Views.studentPrivate(app.getUserManager().getStudent(userId)));
            return ApiResponse.created(out);
        }
        if (req.matches("DELETE", "{id}")) {
            long userId = req.requireUserId();
            Skill removed = app.getUserManager().removeSkill(userId, req.idAt(0));
            Map<String, Object> out = new LinkedHashMap<>();
            out.put("message", "Removed " + removed.getName() + ".");
            out.put("user", Views.studentPrivate(app.getUserManager().getStudent(userId)));
            return ApiResponse.ok(out);
        }
        return null;
    }

    private Map<String, Object> meta() {
        List<Map<String, Object>> categories = new ArrayList<>();
        for (SkillCategory c : SkillCategory.values()) {
            categories.add(Map.of("value", c.name(), "label", c.getDisplayName()));
        }
        List<Map<String, Object>> levels = new ArrayList<>();
        for (ProficiencyLevel l : ProficiencyLevel.values()) {
            levels.add(Map.of("value", l.name(), "label", l.getDisplayName(), "rank", l.getRank()));
        }
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("categories", categories);
        out.put("levels", levels);
        return out;
    }
}
