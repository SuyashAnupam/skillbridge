package com.skillbridge.controller;

import com.skillbridge.config.AppContext;
import com.skillbridge.enums.MatchCategory;
import com.skillbridge.exceptions.SkillBridgeException;
import com.skillbridge.matching.MatchResult;
import com.skillbridge.model.Feedback;
import com.skillbridge.model.LearningExchange;
import com.skillbridge.model.Skill;
import com.skillbridge.model.Student;
import com.skillbridge.service.UserManager;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** GET /api/stats - public platform numbers for the landing page, all computed live. */
public class StatsController extends BaseController {

    public StatsController(AppContext app) {
        super(app, "/api/stats");
    }

    @Override
    protected ApiResponse route(ApiRequest req) throws SkillBridgeException {
        if (!req.matches("GET")) {
            return null;
        }
        List<Student> students = app.getUserManager().getAllStudents();

        Set<String> teachable = new HashSet<>();
        EnumSet<com.skillbridge.enums.SkillCategory> categories = EnumSet.noneOf(com.skillbridge.enums.SkillCategory.class);
        for (Student s : students) {
            for (Skill skill : s.getTeachSkills()) {
                teachable.add(skill.getKey());
                categories.add(skill.getCategory());
            }
        }

        // every unordered pair once: count reciprocal pairs and remember the best one
        int reciprocalPairs = 0;
        MatchResult best = null;
        Student bestFrom = null;
        for (int i = 0; i < students.size(); i++) {
            for (int j = i + 1; j < students.size(); j++) {
                MatchResult r = app.getMatchEngine().calculate(students.get(i), students.get(j));
                if (r.getCategory() == MatchCategory.RECIPROCAL) {
                    reciprocalPairs++;
                    if (best == null || r.getScore() > best.getScore()) {
                        best = r;
                        bestFrom = students.get(i);
                    }
                }
            }
        }

        List<LearningExchange> exchanges = app.getExchangeManager().getAllExchanges();
        long completed = exchanges.stream().filter(LearningExchange::isCompleted).count();
        List<Feedback> feedback = app.getFeedbackService().getAllFeedback();
        double avgRating = feedback.stream().mapToInt(Feedback::getRating).average().orElse(0);

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("students", students.size());
        body.put("skillsOffered", teachable.size());
        body.put("categoriesCovered", categories.size());
        body.put("reciprocalPairs", reciprocalPairs);
        body.put("exchangesStarted", exchanges.size());
        body.put("exchangesCompleted", completed);
        body.put("averageRating", Math.round(avgRating * 10) / 10.0);

        if (best != null) {
            Map<String, Object> pair = new LinkedHashMap<>();
            pair.put("a", Views.studentPublic(bestFrom));
            pair.put("b", Views.studentPublic(best.getCandidate()));
            pair.put("score", best.getScore());
            pair.put("aLearns", best.getTheyCanTeachMe());
            pair.put("bLearns", best.getICanTeachThem());
            body.put("featuredPair", pair);
        }

        List<Map<String, Object>> topSkills = new ArrayList<>();
        for (UserManager.SkillSummary s : app.getUserManager().getSkillCatalog()) {
            if (s.getTeacherCount() == 0 || topSkills.size() >= 8) {
                continue;
            }
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("name", s.getName());
            row.put("category", s.getCategory().name());
            row.put("categoryLabel", s.getCategory().getDisplayName());
            row.put("teacherCount", s.getTeacherCount());
            row.put("learnerCount", s.getLearnerCount());
            topSkills.add(row);
        }
        body.put("featuredSkills", topSkills);

        List<Student> featured = new ArrayList<>(students);
        featured.removeIf(s -> s.getTeachSkills().isEmpty());
        featured.sort(Comparator.comparingDouble(Student::getAverageRating).reversed()
                .thenComparing(s -> -s.getTeachSkills().size()));
        List<Map<String, Object>> featuredStudents = new ArrayList<>();
        for (Student s : featured.subList(0, Math.min(3, featured.size()))) {
            featuredStudents.add(Views.studentPublic(s));
        }
        body.put("featuredStudents", featuredStudents);
        return ApiResponse.ok(body);
    }
}
