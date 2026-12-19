package com.skillbridge;

import com.skillbridge.config.AppContext;
import com.skillbridge.enums.ProficiencyLevel;
import com.skillbridge.enums.SkillCategory;
import com.skillbridge.enums.SkillType;
import com.skillbridge.exceptions.AuthenticationException;
import com.skillbridge.exceptions.DuplicateUserException;
import com.skillbridge.exceptions.InvalidSkillException;
import com.skillbridge.exceptions.ValidationException;
import com.skillbridge.model.Skill;
import com.skillbridge.model.Student;
import com.skillbridge.service.UserManager;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

public class UserManagerTest {

    private Path dir;
    private AppContext app;
    private UserManager users;

    @Before
    public void setUp() throws Exception {
        dir = TestSupport.tempDataDir();
        app = TestSupport.newContext(dir);
        users = app.getUserManager();
    }

    @After
    public void tearDown() throws Exception {
        app.shutdown();
        TestSupport.deleteRecursively(dir);
    }

    @Test
    public void registerStoresHashedPasswordNotPlainText() throws Exception {
        Student s = users.register("Priya Menon", "Priya@College.edu", "MyPassw0rd!", "CSE", 2);

        assertEquals("priya@college.edu", s.getEmail());
        assertTrue(s.getId() > 0);
        assertTrue(s.checkPassword("MyPassw0rd!"));
        assertFalse(s.checkPassword("wrong-pass1"));
        String file = Files.readString(dir.resolve("students.json"));
        assertFalse("password must never be written in plain text", file.contains("MyPassw0rd!"));
        assertTrue(file.contains("passwordHash"));
    }

    @Test(expected = DuplicateUserException.class)
    public void duplicateEmailIsRejectedCaseInsensitively() throws Exception {
        users.register("First User", "same@college.edu", "Passw0rd1", "CSE", 1);
        users.register("Second User", "SAME@college.edu", "Passw0rd2", "ECE", 2);
    }

    @Test
    public void weakPasswordsAndBadInputAreRejected() throws Exception {
        expectValidation(() -> users.register("Short Pw", "a@b.edu", "abc", "CSE", 1));
        expectValidation(() -> users.register("No Digit", "c@d.edu", "abcdefghij", "CSE", 1));
        expectValidation(() -> users.register("Bad Email", "not-an-email", "Passw0rd1", "CSE", 1));
        expectValidation(() -> users.register("Bad Year", "e@f.edu", "Passw0rd1", "CSE", 9));
        expectValidation(() -> users.register("X", "g@h.edu", "Passw0rd1", "CSE", 1));
        assertEquals(0, users.countStudents());
    }

    @Test
    public void loginWorksOnlyWithCorrectPassword() throws Exception {
        users.register("Login Tester", "login@college.edu", "Passw0rd1", "CSE", 3);

        assertEquals("Login Tester", users.authenticate(" LOGIN@college.edu ", "Passw0rd1").getName());
        try {
            users.authenticate("login@college.edu", "Passw0rd2");
            fail("wrong password must fail");
        } catch (AuthenticationException expected) {
            assertEquals("Incorrect email or password.", expected.getMessage());
        }
        try {
            users.authenticate("nobody@college.edu", "Passw0rd1");
            fail("unknown email must fail");
        } catch (AuthenticationException expected) {
            assertEquals(401, expected.getStatusCode());
        }
    }

    @Test
    public void invalidProfileUpdateLeavesProfileUnchanged() throws Exception {
        Student s = users.register("Edit Me", "edit@college.edu", "Passw0rd1", "CSE", 2);
        users.updateProfile(s.getId(), "Edited Name", "Mechanical", 3, "Hello!");
        assertEquals("Edited Name", users.getStudent(s.getId()).getName());

        expectValidation(() -> users.updateProfile(s.getId(), "Another Name", "Mechanical", 7, ""));
        Student after = users.getStudent(s.getId());
        assertEquals("Edited Name", after.getName());
        assertEquals(3, after.getAcademicYear());
    }

    @Test
    public void skillsCanBeAddedRemovedAndAreNotDuplicated() throws Exception {
        Student s = users.register("Skill Owner", "skills@college.edu", "Passw0rd1", "CSE", 2);
        Skill java = users.addSkill(s.getId(), "Java", SkillCategory.PROGRAMMING, ProficiencyLevel.ADVANCED, SkillType.TEACH);
        // the same skill may appear once in each list
        users.addSkill(s.getId(), "Java", SkillCategory.PROGRAMMING, ProficiencyLevel.BEGINNER, SkillType.LEARN);

        try {
            users.addSkill(s.getId(), " JAVA ", SkillCategory.PROGRAMMING, ProficiencyLevel.EXPERT, SkillType.TEACH);
            fail("duplicate skill in the same list must be rejected");
        } catch (InvalidSkillException expected) {
            assertTrue(expected.getMessage().contains("already"));
        }
        assertEquals(1, users.getStudent(s.getId()).getTeachSkills().size());

        users.removeSkill(s.getId(), java.getId());
        assertTrue(users.getStudent(s.getId()).getTeachSkills().isEmpty());
        try {
            users.removeSkill(s.getId(), 9999);
            fail("removing an unknown skill must fail");
        } catch (InvalidSkillException expected) {
            // expected
        }
    }

    @Test
    public void studentSkillListCannotBeModifiedFromOutside() throws Exception {
        Student s = users.register("Encapsulated", "enc@college.edu", "Passw0rd1", "CSE", 2);
        try {
            s.getSkills().clear();
            fail("getSkills() must return a read-only view");
        } catch (UnsupportedOperationException expected) {
            // encapsulation works
        }
    }

    private interface Action {
        void run() throws Exception;
    }

    private void expectValidation(Action action) throws Exception {
        try {
            action.run();
            fail("expected ValidationException");
        } catch (ValidationException expected) {
            assertEquals(400, expected.getStatusCode());
        }
    }
}
