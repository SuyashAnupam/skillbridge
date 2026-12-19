package com.skillbridge.model;

import com.skillbridge.enums.SkillType;
import com.skillbridge.exceptions.InvalidSkillException;
import com.skillbridge.exceptions.ValidationException;
import com.skillbridge.interfaces.Notifiable;
import com.skillbridge.interfaces.Rateable;
import com.skillbridge.interfaces.Searchable;
import com.skillbridge.util.Validator;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * A student account. Inherits identity and password handling from {@link User}
 * and adds a profile, skills and ratings.
 */
public class Student extends User implements Searchable, Notifiable, Rateable {

    public static final int MIN_YEAR = 1;
    public static final int MAX_YEAR = 5;

    private String department;
    private int academicYear;
    private String bio = "";
    private final List<Skill> skills = new ArrayList<>(); // never handed out directly
    private int ratingTotal;
    private int ratingCount;

    /** Used by Jackson when loading students from disk. */
    private Student() {
        super();
    }

    /** Short constructor: department and year can be filled in later from the profile page. */
    public Student(String name, String email, String rawPassword) throws ValidationException {
        this(name, email, rawPassword, "Not specified", MIN_YEAR); // constructor chaining with this(...)
    }

    public Student(String name, String email, String rawPassword, String department, int academicYear)
            throws ValidationException {
        super(name, email, rawPassword); // chaining to the parent constructor with super(...)
        setDepartment(department);
        setAcademicYear(academicYear);
    }

    // ------------------------------------------------------------------ polymorphism

    @Override
    public String getRole() {
        return "STUDENT";
    }

    @Override
    public String getSummary() {
        return getName() + " - " + department + ", Year " + academicYear;
    }

    // ------------------------------------------------------------------ profile

    public String getDepartment() {
        return department;
    }

    public void setDepartment(String department) throws ValidationException {
        this.department = Validator.requireText(department, "Department", 2, 60);
    }

    public int getAcademicYear() {
        return academicYear;
    }

    public void setAcademicYear(int academicYear) throws ValidationException {
        this.academicYear = Validator.requireRange(academicYear, MIN_YEAR, MAX_YEAR, "Academic year");
    }

    public String getBio() {
        return bio;
    }

    public void setBio(String bio) throws ValidationException {
        this.bio = Validator.optionalText(bio, "Bio", 280);
    }

    // ------------------------------------------------------------------ skills

    /** Read-only view: callers cannot add or remove skills without going through addSkill/removeSkill. */
    public List<Skill> getSkills() {
        return Collections.unmodifiableList(skills);
    }

    public List<Skill> getSkills(SkillType type) {
        List<Skill> result = new ArrayList<>();
        for (Skill skill : skills) {
            if (skill.getType() == type) {
                result.add(skill);
            }
        }
        return Collections.unmodifiableList(result);
    }

    public List<Skill> getTeachSkills() {
        return getSkills(SkillType.TEACH);
    }

    public List<Skill> getLearnSkills() {
        return getSkills(SkillType.LEARN);
    }

    /** Adds a skill after checking that the same skill is not already in that list. */
    public void addSkill(Skill skill) throws InvalidSkillException {
        if (skill == null) {
            throw new InvalidSkillException("Skill is required.");
        }
        for (Skill existing : skills) {
            if (existing.getType() == skill.getType() && existing.isSameSkillAs(skill)) {
                String list = skill.getType() == SkillType.TEACH ? "Skills I Can Teach" : "Skills I Want to Learn";
                throw new InvalidSkillException("'" + skill.getName() + "' is already in " + list + ".");
            }
        }
        skills.add(skill);
    }

    public Optional<Skill> findSkill(long skillId) {
        return skills.stream().filter(s -> s.getId() == skillId).findFirst();
    }

    public boolean removeSkill(long skillId) {
        return skills.removeIf(s -> s.getId() == skillId);
    }

    /** Overloaded: does this student teach a skill with this name? */
    public boolean teaches(String skillName) {
        return getTeachSkillKeys().contains(Skill.normalize(skillName));
    }

    public boolean wantsToLearn(String skillName) {
        return getLearnSkillKeys().contains(Skill.normalize(skillName));
    }

    /** Normalised names of teachable skills, as a HashSet for fast look-ups in the matching engine. */
    public Set<String> getTeachSkillKeys() {
        return keysOf(SkillType.TEACH);
    }

    public Set<String> getLearnSkillKeys() {
        return keysOf(SkillType.LEARN);
    }

    private Set<String> keysOf(SkillType type) {
        Set<String> keys = new HashSet<>();
        for (Skill skill : skills) {
            if (skill.getType() == type) {
                keys.add(skill.getKey());
            }
        }
        return keys;
    }

    // ------------------------------------------------------------------ interfaces

    @Override
    public boolean matchesQuery(String normalizedQuery) {
        if (getName().toLowerCase().contains(normalizedQuery)
                || department.toLowerCase().contains(normalizedQuery)) {
            return true;
        }
        for (Skill skill : skills) {
            if (skill.getType() == SkillType.TEACH && skill.matchesQuery(normalizedQuery)) {
                return true;
            }
        }
        return false;
    }

    @Override
    public long getNotificationRecipientId() {
        return getId();
    }

    @Override
    public String getNotificationDisplayName() {
        return getName();
    }

    @Override
    public void addRating(int stars) throws ValidationException {
        Validator.requireRange(stars, MIN_RATING, MAX_RATING, "Rating");
        ratingTotal += stars;
        ratingCount++;
    }

    @Override
    public double getAverageRating() {
        if (ratingCount == 0) {
            return 0.0;
        }
        return Math.round((ratingTotal * 10.0) / ratingCount) / 10.0; // one decimal place
    }

    @Override
    public int getRatingCount() {
        return ratingCount;
    }
}
