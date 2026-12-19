package com.skillbridge.config;

import com.skillbridge.enums.ProficiencyLevel;
import com.skillbridge.enums.SkillCategory;
import com.skillbridge.enums.SkillType;
import com.skillbridge.exceptions.SkillBridgeException;
import com.skillbridge.model.LearningExchange;
import com.skillbridge.model.LearningRequest;
import com.skillbridge.model.Student;
import com.skillbridge.service.UserManager;

import static com.skillbridge.enums.ProficiencyLevel.ADVANCED;
import static com.skillbridge.enums.ProficiencyLevel.BEGINNER;
import static com.skillbridge.enums.ProficiencyLevel.EXPERT;
import static com.skillbridge.enums.ProficiencyLevel.INTERMEDIATE;
import static com.skillbridge.enums.SkillType.LEARN;
import static com.skillbridge.enums.SkillType.TEACH;

/**
 * Fills an empty installation with 8 demo students and a few requests/exchanges.
 * Everything is created through the real services, so the demo data obeys the same rules
 * (validation, hashing, notifications) as data entered through the website.
 *
 * All demo accounts use the password {@value #DEMO_PASSWORD}.
 */
public class DemoDataInitializer {

    public static final String DEMO_PASSWORD = "Demo@123";

    private final AppContext app;

    public DemoDataInitializer(AppContext app) {
        this.app = app;
    }

    /** Seeds only when there are no students yet, so restarts never duplicate data. */
    public boolean seedIfEmpty() {
        if (app.getUserManager().countStudents() > 0) {
            return false;
        }
        try {
            seed();
            app.getNotificationService().flush();
            System.out.println("[demo] Created 8 demo students (password: " + DEMO_PASSWORD + ")");
            return true;
        } catch (SkillBridgeException e) {
            throw new IllegalStateException("Demo data could not be created: " + e.getMessage(), e);
        }
    }

    private void seed() throws SkillBridgeException {
        Student aarav = student("Aarav Sharma", "aarav@skillbridge.edu", "Computer Science & Engineering", 2,
                "Backend enthusiast. I love explaining Java and Python with small, practical examples.");
        skill(aarav, "Java", SkillCategory.PROGRAMMING, ADVANCED, TEACH);
        skill(aarav, "Python", SkillCategory.PROGRAMMING, INTERMEDIATE, TEACH);
        skill(aarav, "UI/UX Design", SkillCategory.DESIGN, BEGINNER, LEARN);
        skill(aarav, "Public Speaking", SkillCategory.PUBLIC_SPEAKING, BEGINNER, LEARN);

        Student meera = student("Meera Iyer", "meera@skillbridge.edu", "Information Science & Engineering", 3,
                "Product designer for two campus apps. Happy to review your Figma files.");
        skill(meera, "UI/UX Design", SkillCategory.DESIGN, EXPERT, TEACH);
        skill(meera, "Figma", SkillCategory.DESIGN, ADVANCED, TEACH);
        skill(meera, "Java", SkillCategory.PROGRAMMING, BEGINNER, LEARN);

        Student rohan = student("Rohan Verma", "rohan@skillbridge.edu", "Electronics & Communication", 3,
                "Photography club lead. I shoot events and edit short films.");
        skill(rohan, "Photography", SkillCategory.PHOTOGRAPHY, ADVANCED, TEACH);
        skill(rohan, "Video Editing", SkillCategory.VIDEO_EDITING, INTERMEDIATE, TEACH);
        skill(rohan, "Python", SkillCategory.PROGRAMMING, BEGINNER, LEARN);
        skill(rohan, "Digital Marketing", SkillCategory.MARKETING, BEGINNER, LEARN);

        Student ananya = student("Ananya Reddy", "ananya@skillbridge.edu", "Computer Science & Engineering", 4,
                "Debate captain and growth lead at a student startup.");
        skill(ananya, "Public Speaking", SkillCategory.PUBLIC_SPEAKING, EXPERT, TEACH);
        skill(ananya, "Digital Marketing", SkillCategory.MARKETING, ADVANCED, TEACH);
        skill(ananya, "Photography", SkillCategory.PHOTOGRAPHY, BEGINNER, LEARN);
        skill(ananya, "UI/UX Design", SkillCategory.DESIGN, BEGINNER, LEARN);

        Student kabir = student("Kabir Mehta", "kabir@skillbridge.edu", "Mechanical Engineering", 2,
                "Guitarist and bedroom music producer.");
        skill(kabir, "Guitar", SkillCategory.MUSIC, INTERMEDIATE, TEACH);
        skill(kabir, "Music Production", SkillCategory.MUSIC, ADVANCED, TEACH);
        skill(kabir, "Video Editing", SkillCategory.VIDEO_EDITING, BEGINNER, LEARN);
        skill(kabir, "Entrepreneurship", SkillCategory.ENTREPRENEURSHIP, BEGINNER, LEARN);

        Student ishita = student("Ishita Nair", "ishita@skillbridge.edu", "Computer Science & Engineering", 3,
                "Frontend developer and DSA mentor for juniors.");
        skill(ishita, "JavaScript", SkillCategory.WEB_DEVELOPMENT, ADVANCED, TEACH);
        skill(ishita, "HTML & CSS", SkillCategory.WEB_DEVELOPMENT, EXPERT, TEACH);
        skill(ishita, "Data Structures", SkillCategory.ACADEMIC_SKILLS, ADVANCED, TEACH);
        skill(ishita, "Guitar", SkillCategory.MUSIC, BEGINNER, LEARN);
        skill(ishita, "Public Speaking", SkillCategory.PUBLIC_SPEAKING, INTERMEDIATE, LEARN);

        Student dev = student("Dev Patel", "dev@skillbridge.edu", "Industrial Engineering & Management", 4,
                "Founder of a campus food-delivery startup. Ask me about pitching.");
        skill(dev, "Entrepreneurship", SkillCategory.ENTREPRENEURSHIP, EXPERT, TEACH);
        skill(dev, "Pitch Deck Writing", SkillCategory.COMMUNICATION, ADVANCED, TEACH);
        skill(dev, "JavaScript", SkillCategory.WEB_DEVELOPMENT, BEGINNER, LEARN);
        skill(dev, "Music Production", SkillCategory.MUSIC, BEGINNER, LEARN);
        skill(dev, "Python", SkillCategory.PROGRAMMING, BEGINNER, LEARN);

        Student sneha = student("Sneha Kulkarni", "sneha@skillbridge.edu", "Civil Engineering", 1,
                "First-year student. Good at maths, learning to model buildings in 3D.");
        skill(sneha, "Calculus", SkillCategory.ACADEMIC_SKILLS, ADVANCED, TEACH);
        skill(sneha, "Sketching", SkillCategory.DESIGN, INTERMEDIATE, TEACH);
        skill(sneha, "3D Modelling", SkillCategory.DESIGN, BEGINNER, LEARN);

        // --- a realistic mix of requests and exchanges ---
        var requests = app.getRequestManager();
        var exchanges = app.getExchangeManager();

        requests.sendRequest(rohan.getId(), aarav.getId(), "Python",
                "Hi Aarav! I need Python for my signal-processing project. Could we do weekend sessions?");
        requests.sendRequest(aarav.getId(), ananya.getId(), "Public Speaking",
                "I freeze during presentations - would love some tips before my seminar.");

        LearningRequest photo = requests.sendRequest(ananya.getId(), rohan.getId(), "Photography", "Digital Marketing",
                "Want to swap? I can help you run campaigns for the photography club.");
        LearningExchange photoExchange = requests.accept(photo.getId(), rohan.getId());
        exchanges.recordSession(photoExchange.getId(), rohan.getId(), "Covered exposure triangle and composition basics.");
        exchanges.recordSession(photoExchange.getId(), ananya.getId(), "Set up an Instagram content calendar.");

        LearningRequest startup = requests.sendRequest(kabir.getId(), dev.getId(), "Entrepreneurship", "Music Production",
                "I want to turn my beats into a small business. Happy to teach production in return!");
        LearningExchange startupExchange = requests.accept(startup.getId(), dev.getId());
        exchanges.complete(startupExchange.getId(), dev.getId());
        app.getFeedbackService().submit(startupExchange.getId(), kabir.getId(), 5,
                "Dev explained business models with real examples from his startup. Super practical.");
        app.getFeedbackService().submit(startupExchange.getId(), dev.getId(), 4,
                "Kabir is a patient teacher - I produced my first track in two sessions.");

        LearningRequest python = requests.sendRequest(dev.getId(), aarav.getId(), "Python",
                "I want to automate our order reports. Could you take me through Python basics?");
        LearningExchange pythonExchange = requests.accept(python.getId(), aarav.getId());
        exchanges.recordSession(pythonExchange.getId(), aarav.getId(), "Variables, loops and reading CSV files.");

        LearningRequest guitar = requests.sendRequest(ishita.getId(), kabir.getId(), "Guitar",
                "Could you teach me basic chords?");
        requests.reject(guitar.getId(), kabir.getId());
    }

    private Student student(String name, String email, String dept, int year, String bio) throws SkillBridgeException {
        UserManager users = app.getUserManager();
        Student s = users.register(name, email, DEMO_PASSWORD, dept, year);
        return users.updateProfile(s.getId(), name, dept, year, bio);
    }

    private void skill(Student s, String name, SkillCategory category, ProficiencyLevel level, SkillType type)
            throws SkillBridgeException {
        app.getUserManager().addSkill(s.getId(), name, category, level, type);
    }
}
