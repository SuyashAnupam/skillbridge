package com.skillbridge.enums;

/**
 * Categories a skill can belong to. Each constant carries a human readable label
 * that the frontend shows in dropdowns and tags.
 */
public enum SkillCategory {
    PROGRAMMING("Programming"),
    WEB_DEVELOPMENT("Web Development"),
    DESIGN("Design"),
    VIDEO_EDITING("Video Editing"),
    PHOTOGRAPHY("Photography"),
    COMMUNICATION("Communication"),
    PUBLIC_SPEAKING("Public Speaking"),
    MARKETING("Marketing"),
    MUSIC("Music"),
    ENTREPRENEURSHIP("Entrepreneurship"),
    ACADEMIC_SKILLS("Academic Skills");

    private final String displayName;

    SkillCategory(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }
}
