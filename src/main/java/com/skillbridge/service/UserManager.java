package com.skillbridge.service;

import com.skillbridge.enums.NotificationType;
import com.skillbridge.enums.ProficiencyLevel;
import com.skillbridge.enums.SkillCategory;
import com.skillbridge.enums.SkillType;
import com.skillbridge.exceptions.AuthenticationException;
import com.skillbridge.exceptions.DuplicateUserException;
import com.skillbridge.exceptions.InvalidSkillException;
import com.skillbridge.exceptions.UserNotFoundException;
import com.skillbridge.exceptions.ValidationException;
import com.skillbridge.model.Skill;
import com.skillbridge.model.Student;
import com.skillbridge.notification.NotificationService;
import com.skillbridge.repository.Repository;
import com.skillbridge.util.Validator;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicLong;

/** Registration, login, profile editing and skill management for students. */
public class UserManager {

    private final Repository<Student> students;
    private final NotificationService notifications;
    private final SearchService searchService = new SearchService();
    private final AtomicLong nextSkillId;

    public UserManager(Repository<Student> students, NotificationService notifications) {
        this.students = students;
        this.notifications = notifications;
        long maxSkillId = 0;
        for (Student s : students.findAll()) {
            for (Skill skill : s.getSkills()) {
                maxSkillId = Math.max(maxSkillId, skill.getId());
            }
        }
        this.nextSkillId = new AtomicLong(maxSkillId + 1); // skill ids stay unique after restarts
    }

    // ------------------------------------------------------------------ accounts

    public synchronized Student register(String name, String email, String password, String department, int year)
            throws ValidationException, DuplicateUserException {
        String normalizedEmail = Validator.requireEmail(email);
        if (findByEmail(normalizedEmail).isPresent()) {
            throw new DuplicateUserException("An account with " + normalizedEmail + " already exists. Try logging in.");
        }
        Student student = new Student(name, normalizedEmail, password, department, year);
        students.save(student);
        notifications.notify(student, NotificationType.WELCOME,
                "Hi " + student.getName().split(" ")[0] + "! Add the skills you can teach and want to learn to get matched.");
        return student;
    }

    public Student authenticate(String email, String password) throws AuthenticationException {
        if (email == null || password == null || email.isBlank() || password.isEmpty()) {
            throw new AuthenticationException("Email and password are required.");
        }
        Optional<Student> student = findByEmail(email.trim().toLowerCase());
        // Same message for "no such email" and "wrong password" so attackers can't probe for accounts
        if (student.isEmpty() || !student.get().checkPassword(password)) {
            throw new AuthenticationException("Incorrect email or password.");
        }
        return student.get();
    }

    public Optional<Student> findByEmail(String email) {
        String key = email == null ? "" : email.trim().toLowerCase();
        List<Student> found = students.findWhere(s -> s.getEmail().equals(key));
        return found.isEmpty() ? Optional.empty() : Optional.of(found.get(0));
    }

    public Student getStudent(long id) throws UserNotFoundException {
        return students.findById(id).orElseThrow(() -> new UserNotFoundException(id));
    }

    public Optional<Student> findById(long id) {
        return students.findById(id);
    }

    public List<Student> getAllStudents() {
        return students.findAll();
    }

    public int countStudents() {
        return students.count();
    }

    public synchronized Student updateProfile(long studentId, String name, String department, int year, String bio)
            throws ValidationException, UserNotFoundException {
        Student student = getStudent(studentId);
        // validate everything first so a bad field does not leave the profile half-updated
        String cleanName = Validator.requireText(name, "Name", 2, 60);
        String cleanDept = Validator.requireText(department, "Department", 2, 60);
        Validator.requireRange(year, Student.MIN_YEAR, Student.MAX_YEAR, "Academic year");
        String cleanBio = Validator.optionalText(bio, "Bio", 280);
        student.setName(cleanName);
        student.setDepartment(cleanDept);
        student.setAcademicYear(year);
        student.setBio(cleanBio);
        return students.save(student);
    }

    // ------------------------------------------------------------------ skills

    public synchronized Skill addSkill(long studentId, String name, SkillCategory category,
                                       ProficiencyLevel level, SkillType type)
            throws InvalidSkillException, UserNotFoundException {
        Student student = getStudent(studentId);
        if (student.getSkills(type).size() >= 15) {
            throw new InvalidSkillException("You can list at most 15 skills in each section.");
        }
        Skill skill = new Skill(name, category, level, type);
        student.addSkill(skill); // throws if it is a duplicate in that list
        skill.assignId(nextSkillId.getAndIncrement());
        students.save(student);
        return skill;
    }

    public synchronized Skill removeSkill(long studentId, long skillId)
            throws InvalidSkillException, UserNotFoundException {
        Student student = getStudent(studentId);
        Skill skill = student.findSkill(skillId)
                .orElseThrow(() -> new InvalidSkillException("Skill " + skillId + " is not on your profile."));
        student.removeSkill(skillId);
        students.save(student);
        return skill;
    }

    public synchronized void recordRating(long studentId, int stars) throws ValidationException, UserNotFoundException {
        Student student = getStudent(studentId);
        student.addRating(stars);
        students.save(student);
    }

    // ------------------------------------------------------------------ discovery

    /** Students whose TEACH skills match the text/category/level filters. */
    public List<Student> searchStudents(String query, SkillCategory category, ProficiencyLevel minLevel) {
        List<Student> result = new ArrayList<>();
        for (Student s : searchService.search(students.findAll(), query)) {
            if (category == null && minLevel == null) {
                result.add(s);
                continue;
            }
            for (Skill skill : s.getTeachSkills()) {
                boolean categoryOk = category == null || skill.getCategory() == category;
                boolean levelOk = minLevel == null || skill.getProficiency().isAtLeast(minLevel);
                if (categoryOk && levelOk) {
                    result.add(s);
                    break;
                }
            }
        }
        result.sort(Comparator.comparing(Student::getName, String.CASE_INSENSITIVE_ORDER));
        return result;
    }

    /** Aggregated catalogue: every distinct skill with how many students teach / want it. */
    public List<SkillSummary> getSkillCatalog() {
        Map<String, SkillSummary> byKey = new HashMap<>();
        for (Student s : students.findAll()) {
            for (Skill skill : s.getSkills()) {
                SkillSummary summary = byKey.computeIfAbsent(skill.getKey(),
                        k -> new SkillSummary(skill.getName(), skill.getCategory()));
                summary.count(skill.getType());
            }
        }
        List<SkillSummary> list = new ArrayList<>(byKey.values());
        list.sort(Comparator.comparingInt(SkillSummary::getTeacherCount).reversed()
                .thenComparing(SkillSummary::getLearnerCount, Comparator.reverseOrder())
                .thenComparing(SkillSummary::getName, String.CASE_INSENSITIVE_ORDER));
        return list;
    }

    /** One row of the skill catalogue. */
    public static class SkillSummary {
        private final String name;
        private final SkillCategory category;
        private int teacherCount;
        private int learnerCount;

        SkillSummary(String name, SkillCategory category) {
            this.name = name;
            this.category = category;
        }

        void count(SkillType type) {
            if (type == SkillType.TEACH) {
                teacherCount++;
            } else {
                learnerCount++;
            }
        }

        public String getName() {
            return name;
        }

        public SkillCategory getCategory() {
            return category;
        }

        public int getTeacherCount() {
            return teacherCount;
        }

        public int getLearnerCount() {
            return learnerCount;
        }
    }
}
