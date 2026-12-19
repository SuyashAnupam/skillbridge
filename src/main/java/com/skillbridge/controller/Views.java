package com.skillbridge.controller;

import com.skillbridge.matching.MatchResult;
import com.skillbridge.model.Feedback;
import com.skillbridge.model.LearningExchange;
import com.skillbridge.model.LearningRequest;
import com.skillbridge.model.Notification;
import com.skillbridge.model.Skill;
import com.skillbridge.model.Student;
import com.skillbridge.service.UserManager;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Converts model objects into the JSON shapes the frontend expects.
 * Keeping this separate means sensitive fields (password hash, salt) are never sent by accident.
 */
public final class Views {

    private Views() {
    }

    public static Map<String, Object> skill(Skill s) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", s.getId());
        m.put("name", s.getName());
        m.put("category", s.getCategory().name());
        m.put("categoryLabel", s.getCategory().getDisplayName());
        m.put("proficiency", s.getProficiency().name());
        m.put("proficiencyLabel", s.getProficiency().getDisplayName());
        m.put("proficiencyRank", s.getProficiency().getRank());
        m.put("type", s.getType().name());
        return m;
    }

    public static List<Map<String, Object>> skills(List<Skill> list) {
        List<Map<String, Object>> out = new ArrayList<>();
        for (Skill s : list) {
            out.add(skill(s));
        }
        return out;
    }

    /** Small summary used inside requests, exchanges and feedback. */
    public static Map<String, Object> studentRef(Student s) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", s.getId());
        m.put("name", s.getName());
        m.put("initials", s.getInitials());
        m.put("department", s.getDepartment());
        m.put("academicYear", s.getAcademicYear());
        return m;
    }

    /** Public profile (no email). */
    public static Map<String, Object> studentPublic(Student s) {
        Map<String, Object> m = studentRef(s);
        m.put("bio", s.getBio());
        m.put("role", s.getRole());
        m.put("summary", s.getSummary());
        m.put("teachSkills", skills(s.getTeachSkills()));
        m.put("learnSkills", skills(s.getLearnSkills()));
        m.put("averageRating", s.getAverageRating());
        m.put("ratingCount", s.getRatingCount());
        m.put("memberSince", s.getCreatedAt());
        return m;
    }

    /** The logged-in user's own profile (includes email). */
    public static Map<String, Object> studentPrivate(Student s) {
        Map<String, Object> m = studentPublic(s);
        m.put("email", s.getEmail());
        return m;
    }

    public static Map<String, Object> match(MatchResult r) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("student", studentPublic(r.getCandidate()));
        m.put("score", r.getScore());
        m.put("category", r.getCategory().name());
        m.put("categoryLabel", r.getCategory().getLabel());
        m.put("coverageForMe", (int) Math.round(r.getCoverageForMe() * 100));
        m.put("coverageForThem", (int) Math.round(r.getCoverageForThem() * 100));
        m.put("theyCanTeachMe", r.getTheyCanTeachMe());
        m.put("iCanTeachThem", r.getICanTeachThem());
        m.put("explanation", r.getExplanation());
        return m;
    }

    public static Map<String, Object> request(LearningRequest r, long viewerId, UserManager users) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", r.getId());
        m.put("sender", ref(users, r.getSenderId()));
        m.put("receiver", ref(users, r.getReceiverId()));
        m.put("requestedSkill", r.getRequestedSkill());
        m.put("offeredSkill", r.getOfferedSkill());
        m.put("message", r.getMessage());
        m.put("status", r.getStatus().name());
        m.put("createdAt", r.getCreatedAt());
        m.put("updatedAt", r.getUpdatedAt());
        boolean pending = r.getStatus() == com.skillbridge.enums.RequestStatus.PENDING;
        m.put("canRespond", pending && r.getReceiverId() == viewerId);
        m.put("canCancel", pending && r.getSenderId() == viewerId);
        return m;
    }

    public static Map<String, Object> exchange(LearningExchange e, long viewerId, UserManager users,
                                               boolean feedbackGiven) {
        Map<String, Object> m = new LinkedHashMap<>();
        long partnerId = e.getPartnerId(viewerId);
        Map<String, Object> partner = ref(users, partnerId);
        // contact details are only shared with people you have an accepted exchange with
        users.findById(partnerId).ifPresent(s -> partner.put("email", s.getEmail()));
        m.put("id", e.getId());
        m.put("partner", partner);
        m.put("youLearn", e.skillLearnedBy(viewerId));
        m.put("youTeach", e.skillLearnedBy(partnerId));
        m.put("plannedSessions", e.getPlannedSessions());
        m.put("completedSessions", e.getCompletedSessions());
        m.put("progressPercent", e.getProgressPercent());
        m.put("lastNote", e.getLastNote());
        m.put("status", e.getStatus().name());
        m.put("createdAt", e.getCreatedAt());
        m.put("completedAt", e.getCompletedAt());
        m.put("feedbackGiven", feedbackGiven);
        return m;
    }

    public static Map<String, Object> feedback(Feedback f, UserManager users) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", f.getId());
        m.put("exchangeId", f.getExchangeId());
        m.put("reviewer", ref(users, f.getReviewerId()));
        m.put("rating", f.getRating());
        m.put("comment", f.getComment());
        m.put("createdAt", f.getCreatedAt());
        return m;
    }

    public static Map<String, Object> notification(Notification n) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", n.getId());
        m.put("type", n.getType().name());
        m.put("title", n.getTitle());
        m.put("message", n.getMessage());
        m.put("read", n.isRead());
        m.put("createdAt", n.getCreatedAt());
        return m;
    }

    /** Reference to a student, or a placeholder if the account no longer exists. */
    private static Map<String, Object> ref(UserManager users, long id) {
        Optional<Student> s = users.findById(id);
        if (s.isPresent()) {
            return studentRef(s.get());
        }
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", id);
        m.put("name", "Unknown student");
        m.put("initials", "?");
        return m;
    }
}
