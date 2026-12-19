package com.skillbridge.controller;

import com.skillbridge.config.AppContext;
import com.skillbridge.enums.MatchCategory;
import com.skillbridge.exceptions.SkillBridgeException;
import com.skillbridge.exceptions.ValidationException;
import com.skillbridge.matching.MatchResult;
import com.skillbridge.model.Student;
import com.skillbridge.util.EnumParser;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** GET /api/matches (optionally ?category=RECIPROCAL|PARTIAL), GET /api/matches/{studentId} */
public class MatchController extends BaseController {

    public MatchController(AppContext app) {
        super(app, "/api/matches");
    }

    @Override
    protected ApiResponse route(ApiRequest req) throws SkillBridgeException {
        if (req.matches("GET")) {
            Student me = app.getUserManager().getStudent(req.requireUserId());
            List<Student> everyone = app.getUserManager().getAllStudents();
            List<MatchResult> all = app.getMatchEngine().findMatches(me, everyone);

            List<MatchResult> shown = all;
            if (req.query("category") != null) {
                MatchCategory category = EnumParser.parse(MatchCategory.class, req.query("category"), "Category");
                shown = app.getMatchEngine().findMatches(me, everyone, category);
            }
            List<Map<String, Object>> items = new ArrayList<>();
            for (MatchResult r : shown) {
                items.add(Views.match(r));
            }
            long reciprocal = all.stream().filter(r -> r.getCategory() == MatchCategory.RECIPROCAL).count();
            Map<String, Object> body = new LinkedHashMap<>();
            body.put("matches", items);
            body.put("total", all.size());
            body.put("reciprocal", reciprocal);
            body.put("partial", all.size() - reciprocal);
            body.put("myTeachCount", me.getTeachSkills().size());
            body.put("myLearnCount", me.getLearnSkills().size());
            return ApiResponse.ok(body);
        }
        if (req.matches("GET", "{id}")) {
            long meId = req.requireUserId();
            long otherId = req.idAt(0);
            if (meId == otherId) {
                throw new ValidationException("You cannot match with yourself.");
            }
            Student me = app.getUserManager().getStudent(meId);
            Student other = app.getUserManager().getStudent(otherId);
            return ApiResponse.ok(Views.match(app.getMatchEngine().calculate(me, other)));
        }
        return null;
    }
}
