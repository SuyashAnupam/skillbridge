package com.skillbridge.model;

import com.skillbridge.enums.ProficiencyLevel;
import com.skillbridge.enums.SkillCategory;
import com.skillbridge.enums.SkillType;
import com.skillbridge.exceptions.InvalidSkillException;
import com.skillbridge.exceptions.ValidationException;
import com.skillbridge.interfaces.Searchable;
import com.skillbridge.util.Validator;

/** A skill on a student's profile: either one they can teach or one they want to learn. */
public class Skill extends BaseEntity implements Searchable {

    private String name;
    private SkillCategory category;
    private ProficiencyLevel proficiency;
    private SkillType type;

    /** Used by Jackson only. */
    private Skill() {
        super();
    }

    /** Overloaded constructor: proficiency defaults to BEGINNER. */
    public Skill(String name, SkillCategory category, SkillType type) throws InvalidSkillException {
        this(name, category, ProficiencyLevel.BEGINNER, type);
    }

    public Skill(String name, SkillCategory category, ProficiencyLevel proficiency, SkillType type)
            throws InvalidSkillException {
        super();
        try {
            this.name = Validator.requireText(name, "Skill name", 2, 40);
        } catch (ValidationException e) {
            throw new InvalidSkillException(e.getMessage());
        }
        if (category == null || proficiency == null || type == null) {
            throw new InvalidSkillException("Skill category, proficiency and type are required.");
        }
        this.category = category;
        this.proficiency = proficiency;
        this.type = type;
    }

    /** "  ui/UX   Design " -> "ui/ux design". Two skills match when their keys are equal. */
    public static String normalize(String skillName) {
        return skillName == null ? "" : skillName.trim().replaceAll("\\s+", " ").toLowerCase();
    }

    public String getKey() {
        return normalize(name);
    }

    /** Overloaded: compare with another Skill ... */
    public boolean isSameSkillAs(Skill other) {
        return other != null && getKey().equals(other.getKey());
    }

    /** ... or with a plain skill name. */
    public boolean isSameSkillAs(String otherName) {
        return getKey().equals(normalize(otherName));
    }

    @Override
    public boolean matchesQuery(String normalizedQuery) {
        return getKey().contains(normalizedQuery)
                || category.getDisplayName().toLowerCase().contains(normalizedQuery);
    }

    public String getName() {
        return name;
    }

    public SkillCategory getCategory() {
        return category;
    }

    public ProficiencyLevel getProficiency() {
        return proficiency;
    }

    public void setProficiency(ProficiencyLevel proficiency) throws InvalidSkillException {
        if (proficiency == null) {
            throw new InvalidSkillException("Proficiency is required.");
        }
        this.proficiency = proficiency;
    }

    public SkillType getType() {
        return type;
    }

    @Override
    public String toString() {
        return name + " [" + category.getDisplayName() + ", " + proficiency.getDisplayName() + "]";
    }
}
