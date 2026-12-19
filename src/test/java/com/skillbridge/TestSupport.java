package com.skillbridge;

import com.skillbridge.config.AppConfig;
import com.skillbridge.config.AppContext;
import com.skillbridge.enums.ProficiencyLevel;
import com.skillbridge.enums.SkillCategory;
import com.skillbridge.enums.SkillType;
import com.skillbridge.exceptions.InvalidSkillException;
import com.skillbridge.exceptions.ValidationException;
import com.skillbridge.model.Skill;
import com.skillbridge.model.Student;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.stream.Stream;

/** Helpers shared by the tests: temporary data folders and quick student builders. */
public final class TestSupport {

    public static final String PASSWORD = "Secret123";
    private static long nextId = 1000;

    private TestSupport() {
    }

    public static Path tempDataDir() throws IOException {
        return Files.createTempDirectory("skillbridge-test-");
    }

    public static AppContext newContext(Path dataDir) {
        return new AppContext(new AppConfig(0, dataDir, false));
    }

    public static void deleteRecursively(Path dir) throws IOException {
        if (dir == null || !Files.exists(dir)) {
            return;
        }
        try (Stream<Path> paths = Files.walk(dir)) {
            paths.sorted(Comparator.reverseOrder()).forEach(p -> p.toFile().delete());
        }
    }

    /** In-memory student (not saved) for pure matching-engine tests. */
    public static Student student(String name) throws ValidationException {
        Student s = new Student(name, name.toLowerCase().replace(" ", ".") + "@test.edu", PASSWORD, "Computer Science", 2);
        s.assignId(nextId++);
        return s;
    }

    public static Student teaches(Student s, String... skills) throws InvalidSkillException {
        for (String name : skills) {
            s.addSkill(new Skill(name, SkillCategory.PROGRAMMING, ProficiencyLevel.ADVANCED, SkillType.TEACH));
        }
        return s;
    }

    public static Student learns(Student s, String... skills) throws InvalidSkillException {
        for (String name : skills) {
            s.addSkill(new Skill(name, SkillCategory.PROGRAMMING, ProficiencyLevel.BEGINNER, SkillType.LEARN));
        }
        return s;
    }
}
