package com.skillbridge.controller;

import com.skillbridge.config.AppContext;
import com.skillbridge.enums.MatchCategory;
import com.skillbridge.enums.RequestStatus;
import com.skillbridge.exceptions.SkillBridgeException;
import com.skillbridge.matching.MatchResult;
import com.skillbridge.model.Feedback;
import com.skillbridge.model.LearningExchange;
import com.skillbridge.model.LearningRequest;
import com.skillbridge.model.Student;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** GET /api/dashboard - everything the dashboard page shows, computed from real data. */
public class DashboardController extends BaseController {

    public DashboardController(AppContext app) {
        super(app, "/api/dashboard");
    }

    @Override
    protected ApiResponse route(ApiRequest req) throws SkillBridgeException {
        if (!req.matches("GET")) {
            return null;
        }
        long me = req.requireUserId();
        Student student = app.getUserManager().getStudent(me);
        List<MatchResult> matches = app.getMatchEngine().findMatches(student, app.getUserManager().getAllStudents());
        List<LearningExchange> exchanges = app.getExchangeManager().getExchangesFor(me);

        long active = exchanges.stream().filter(e -> !e.isCompleted()).count();
        long completed = exchanges.size() - active;

        Map<String, Object> stats = new LinkedHashMap<>();
        stats.put("totalMatches", matches.size());
        stats.put("reciprocalMatches", matches.stream().filter(m -> m.getCategory() == MatchCategory.RECIPROCAL).count());
        stats.put("pendingReceived", app.getRequestManager().countReceivedPending(me));
        stats.put("pendingSent", app.getRequestManager().countSentPending(me));
        stats.put("acceptedExchanges", active);
        stats.put("completedExchanges", completed);
        stats.put("unreadNotifications", app.getNotificationService().countUnread(me));

        List<Map<String, Object>> recommended = new ArrayList<>();
        for (MatchResult m : matches.subList(0, Math.min(3, matches.size()))) {
            recommended.add(Views.match(m));
        }
        List<Map<String, Object>> activeExchanges = new ArrayList<>();
        for (LearningExchange e : exchanges) {
            if (!e.isCompleted() && activeExchanges.size() < 3) {
                activeExchanges.add(Views.exchange(e, me, app.getUserManager(), false));
            }
        }

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("user", Views.studentPrivate(student));
        body.put("stats", stats);
        body.put("profileCompleteness", completeness(student));
        body.put("recommended", recommended);
        body.put("activeExchanges", activeExchanges);
        body.put("recentActivity", recentActivity(me));
        return ApiResponse.ok(body);
    }

    private int completeness(Student s) {
        int score = 20; // name + email exist for every account
        if (!s.getDepartment().equals("Not specified")) {
            score += 20;
        }
        if (!s.getBio().isBlank()) {
            score += 20;
        }
        if (!s.getTeachSkills().isEmpty()) {
            score += 20;
        }
        if (!s.getLearnSkills().isEmpty()) {
            score += 20;
        }
        return score;
    }

    /** Builds a timeline from the user's requests, exchanges and feedback. */
    private List<Map<String, Object>> recentActivity(long me) {
        List<Map<String, Object>> items = new ArrayList<>();
        for (LearningRequest r : app.getRequestManager().getSentRequests(me)) {
            String who = name(r.getReceiverId());
            String skill = r.getRequestedSkill();
            String text;
            switch (r.getStatus()) {
                case PENDING: text = "You asked " + who + " to teach you " + skill; break;
                case ACCEPTED: text = who + " accepted your request to learn " + skill; break;
                case REJECTED: text = who + " declined your request to learn " + skill; break;
                case CANCELLED: text = "You cancelled your request to learn " + skill; break;
                default: text = "You completed learning " + skill + " with " + who; break;
            }
            items.add(activity(r.getStatus(), text, r.getUpdatedAt()));
        }
        for (LearningRequest r : app.getRequestManager().getReceivedRequests(me)) {
            String who = name(r.getSenderId());
            String skill = r.getRequestedSkill();
            String text;
            switch (r.getStatus()) {
                case PENDING: text = who + " wants to learn " + skill + " from you"; break;
                case ACCEPTED: text = "You accepted " + who + "'s request to learn " + skill; break;
                case REJECTED: text = "You declined " + who + "'s request to learn " + skill; break;
                case CANCELLED: text = who + " cancelled their request to learn " + skill; break;
                default: text = "You finished teaching " + skill + " to " + who; break;
            }
            items.add(activity(r.getStatus(), text, r.getUpdatedAt()));
        }
        for (Feedback f : app.getFeedbackService().getFeedbackFor(me)) {
            items.add(activity("FEEDBACK", name(f.getReviewerId()) + " rated you " + f.getRating() + "/5", f.getCreatedAt()));
        }
        items.sort(Comparator.comparingLong((Map<String, Object> m) -> (Long) m.get("time")).reversed());
        return items.subList(0, Math.min(8, items.size()));
    }

    private Map<String, Object> activity(Object kind, String text, long time) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("kind", kind instanceof RequestStatus ? ((RequestStatus) kind).name() : kind.toString());
        m.put("text", text);
        m.put("time", time);
        return m;
    }

    private String name(long id) {
        return app.getUserManager().findById(id).map(Student::getName).orElse("A student");
    }
}
