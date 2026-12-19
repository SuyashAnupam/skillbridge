package com.skillbridge;

import com.skillbridge.config.AppContext;
import com.skillbridge.enums.ProficiencyLevel;
import com.skillbridge.enums.SkillCategory;
import com.skillbridge.enums.SkillType;
import com.skillbridge.exceptions.StorageException;
import com.skillbridge.model.Skill;
import com.skillbridge.model.Student;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

public class PersistenceTest {

    private Path dir;

    @Before
    public void setUp() throws Exception {
        dir = TestSupport.tempDataDir();
    }

    @After
    public void tearDown() throws Exception {
        TestSupport.deleteRecursively(dir);
    }

    @Test
    public void dataFilesAreCreatedAutomatically() {
        AppContext app = TestSupport.newContext(dir);
        app.shutdown();
        for (String file : new String[]{"students.json", "requests.json", "exchanges.json", "feedback.json", "notifications.json"}) {
            assertTrue(file + " should exist", Files.exists(dir.resolve(file)));
        }
    }

    @Test
    public void dataAndIdsSurviveARestart() throws Exception {
        AppContext first = TestSupport.newContext(dir);
        Student a = first.getUserManager().register("Restart One", "one@college.edu", "Passw0rd1", "CSE", 2);
        Student b = first.getUserManager().register("Restart Two", "two@college.edu", "Passw0rd1", "ECE", 3);
        Skill skill = first.getUserManager().addSkill(b.getId(), "Guitar", SkillCategory.MUSIC, ProficiencyLevel.ADVANCED, SkillType.TEACH);
        first.getRequestManager().sendRequest(a.getId(), b.getId(), "Guitar", "teach me");
        first.getNotificationService().flush();
        first.shutdown();

        // "restart": a brand-new context reading the same folder
        AppContext second = TestSupport.newContext(dir);
        try {
            assertEquals(2, second.getUserManager().countStudents());
            Student reloaded = second.getUserManager().authenticate("two@college.edu", "Passw0rd1");
            assertEquals("Guitar", reloaded.getTeachSkills().get(0).getName());
            assertEquals(1, second.getRequestManager().getReceivedRequests(b.getId()).size());
            assertTrue(second.getNotificationService().getNotifications(b.getId()).size() >= 2); // welcome + request

            Student c = second.getUserManager().register("Restart Three", "three@college.edu", "Passw0rd1", "Civil", 1);
            assertTrue("new ids continue after the highest stored id", c.getId() > b.getId());
            Skill newSkill = second.getUserManager().addSkill(c.getId(), "Chess", SkillCategory.ACADEMIC_SKILLS, ProficiencyLevel.BEGINNER, SkillType.TEACH);
            assertNotEquals(skill.getId(), newSkill.getId());
        } finally {
            second.shutdown();
        }
    }

    @Test
    public void savingOneEntityTypeDoesNotTouchOtherFiles() throws Exception {
        AppContext app = TestSupport.newContext(dir);
        app.getUserManager().register("File Check", "file@college.edu", "Passw0rd1", "CSE", 2);
        app.getNotificationService().flush();
        String requestsBefore = Files.readString(dir.resolve("requests.json"));
        app.getUserManager().register("File Check Two", "file2@college.edu", "Passw0rd1", "CSE", 2);
        app.getNotificationService().flush();
        assertEquals(requestsBefore, Files.readString(dir.resolve("requests.json")));
        app.shutdown();
    }

    @Test
    public void corruptDataFileGivesAMeaningfulError() throws Exception {
        Files.writeString(dir.resolve("students.json"), "[{ this is not valid json");
        try {
            TestSupport.newContext(dir);
            fail("corrupt file should be reported");
        } catch (StorageException expected) {
            assertTrue(expected.getMessage().contains("students.json"));
            assertTrue(expected.getMessage().contains("corrupt"));
        }
    }
}
