# SkillBridge

**A Peer-to-Peer Skill Exchange and Collaborative Learning Platform**
*Share What You Know. Learn What You Don't.*

SkillBridge is a campus web application where students list the skills they can teach and the skills they want to learn. A **rule-based reciprocal matching engine written in Java** finds classmates whose skills complement theirs. Students then send learning requests, run exchanges, track session progress and rate each other.

The business logic is plain Core Java (no Spring). The JDK's built-in `HttpServer` serves both the REST-style JSON API and the HTML/CSS/vanilla-JavaScript frontend from the same process, so there is no separate frontend server.

![Landing page](docs/screenshots/00-hero.png)

---

## 1. Prerequisites

| Tool | Version |
|---|---|
| JDK | 17 or later (`java -version`) |
| Maven | 3.8 or later (`mvn -version`) |
| Browser | Any modern browser |
| Internet | Needed **once** so Maven can download Jackson 2.16.1 and JUnit 4.13.2 |

## 2. Run it

```bash
cd SkillBridge
mvn clean package      # compiles, runs the 37 automated tests, builds target/skillbridge.jar
mvn exec:java          # starts the server
```

Open **http://localhost:8080**.

Other ways to start it:

```bash
java -jar target/skillbridge.jar        # after mvn package
./run.sh        (macOS/Linux)            # build without tests + start
run.bat         (Windows)
```

Stop the server with **Ctrl+C**. Data is saved in `data/` and is still there the next time you start it.

### Configuration (optional)

| Option | Default | Example |
|---|---|---|
| Port | `8080` | `mvn exec:java -Dexec.args="--port=9090"` or env `SKILLBRIDGE_PORT=9090` |
| Data folder | `./data` | `--data=my-data` or env `SKILLBRIDGE_DATA=my-data` |
| Demo data | on (only seeded when the data folder is empty) | `--no-demo` |

To **reset** to fresh demo data: stop the server, delete the `*.json` files in `data/`, then start again.

Team, guide and institution details shown on the About page and in the footer are kept in one file: **`src/main/resources/web/js/site-config.js`**.

## 3. Deploy online (free)

### Option A: Vercel (Container runtime, Hobby plan)

1. Sign in at https://vercel.com with GitHub (the free Hobby plan is enough).
2. **Add New → Project** → import `skillbridge`.
3. Check that **Framework Preset** is **Container** (it is detected from the root `Dockerfile`), then click **Deploy**. No environment variables are needed: the image listens on port 80, which is Vercel's default.

Notes: the Container runtime is in Beta. Vercel scales the app down after about 5 minutes without traffic; the next visit starts it again in a few seconds, with fresh demo data and everyone logged out. Under heavy traffic Vercel can start extra copies, and each copy keeps its own data, so this setup is meant for demos, not real users.

### Option B: Render

The repository also contains a `render.yaml` blueprint, so Render can build and host it with no extra setup.

1. Push this folder to a GitHub repository.
2. Open https://render.com/deploy?repo=https://github.com/SuyashAnupam/skillbridge (or Render dashboard → **New → Blueprint** → choose the repo) and click **Apply**.
3. Wait for the first build (about 5-10 minutes). Your site will be at `https://skillbridge-xxxx.onrender.com`.

Things to know about Render's free plan:
- The app **sleeps after 15 minutes without visitors**; the next visit takes about a minute to wake it. Open the site a few minutes before a demo.
- Free services have **no persistent disk**, so stored data is wiped whenever the app sleeps, restarts or redeploys. SkillBridge then re-creates the demo accounts automatically, so demos always start clean, but new registrations are not kept. For permanent data, use a paid instance with a persistent disk and set `SKILLBRIDGE_DATA` to the disk's mount path.
- HTTPS is automatic; the login cookie is marked `Secure` behind HTTPS.

Locally with Docker: `docker build -t skillbridge . && docker run -p 8080:80 skillbridge`

## 4. Demo login credentials

All demo accounts use the password **`Demo@123`**.

| Email | Profile | Why it is useful in a demo |
|---|---|---|
| `aarav@skillbridge.edu` | Teaches Java, Python · Wants UI/UX Design, Public Speaking | **Main demo account.** 75% reciprocal match with Meera, a pending request from Rohan, an active exchange with Dev |
| `meera@skillbridge.edu` | Teaches UI/UX Design, Figma · Wants Java | The other half of the reciprocal pair |
| `rohan@skillbridge.edu` | Teaches Photography, Video Editing · Wants Python, Digital Marketing | Reciprocal with Ananya; exchange in progress |
| `ananya@skillbridge.edu` | Teaches Public Speaking, Digital Marketing · Wants Photography, UI/UX | Has a pending request from Aarav |
| `kabir@skillbridge.edu` | Teaches Guitar, Music Production · Wants Video Editing, Entrepreneurship | Completed exchange with Dev, with feedback |
| `ishita@skillbridge.edu` | Teaches JavaScript, HTML & CSS, Data Structures · Wants Guitar, Public Speaking | Had a request declined by Kabir |
| `dev@skillbridge.edu` | Teaches Entrepreneurship, Pitch Deck Writing · Wants JavaScript, Music Production, Python | Ratings on profile |
| `sneha@skillbridge.edu` | Teaches Calculus, Sketching · Wants 3D Modelling | **No-match** example |

**Suggested 3-minute demo:** log in as Aarav → Dashboard → Matches (explain the 75% score) → send Meera a request offering Java → log out, log in as Meera → Requests → Accept → Exchanges → Record session → Mark completed → Leave feedback → open Aarav's profile to show the rating.

## 5. Features

- **Authentication:** registration, login, logout, PBKDF2 password hashing, duplicate-email prevention, HttpOnly session cookie
- **Profile management:** name, department, year, bio; skills to teach and to learn with proficiency levels; duplicate prevention per list
- **Skill discovery:** server-side search plus category and minimum-proficiency filters, popular-skills catalogue
- **Smart matching engine (Java):** directional coverage, 0-100 score, Reciprocal / Partial / No match, matched skills in each direction, plain-English explanation, sorted best first
- **Learning requests:** send (optionally offering a skill back), accept, reject, cancel, validated status transitions, duplicate and mirror-duplicate detection
- **Learning exchanges:** created on acceptance, session progress with notes, completion, history; partner's email is revealed only after acceptance
- **Ratings & feedback:** 1-5 stars and a comment after completion, one per reviewer per exchange, average shown on profiles
- **Notifications:** created on a background worker thread, stored, unread badge, mark read / mark all read
- **Persistence:** one JSON file per entity type, atomic writes, auto-created files, clear errors for corrupt files, ids stay unique after restarts
- **Pages:** landing, login, register, dashboard, discover, matches, requests & exchanges, profile, about (incl. OOP mapping and team), documentation, 404

## 6. The matching algorithm

For the current student A and another student B (skill names compared ignoring case and extra spaces):

```
coverage(A) = (A's learning goals that B teaches) / (A's total learning goals)    0 if A has none
coverage(B) = (B's learning goals that A teaches) / (B's total learning goals)    0 if B has none
score       = round((coverage(A) + coverage(B)) / 2 × 100)

both > 0  → RECIPROCAL      one > 0 → PARTIAL      none → NONE (not recommended)
```

Example from the demo data: Aarav wants 2 skills and Meera teaches 1 of them (0.5); Meera wants 1 skill and Aarav teaches it (1.0), so the score is (0.5 + 1.0) / 2 × 100 = **75%, Reciprocal**.
Code: `src/main/java/com/skillbridge/matching/MatchEngine.java`. This is rule-based logic, not AI or machine learning.

## 7. API overview

All responses are JSON. Errors have the form `{"error": "...", "status": 409}`. 🔒 = login required.

| Method | Endpoint | Purpose |
|---|---|---|
| POST | `/api/auth/register` | Create account (and log in) |
| POST | `/api/auth/login` · `/api/auth/logout` | Log in / out |
| GET | `/api/auth/me` 🔒 · `/api/auth/session` | Current user (`session` returns `authenticated:false` for guests) |
| GET | `/api/students?q=&category=&level=` | Search students |
| GET | `/api/students/{id}` · `/api/students/me` 🔒 | Profile (+ feedback, + match when logged in) |
| PUT | `/api/students/{id}` 🔒 | Update own profile |
| GET | `/api/skills` · `/api/skills/meta` | Skill catalogue · categories and levels |
| POST / DELETE | `/api/skills` · `/api/skills/{id}` 🔒 | Add / remove own skill |
| GET | `/api/matches?category=` · `/api/matches/{studentId}` 🔒 | Ranked matches · match details |
| GET / POST | `/api/requests` 🔒 | List received and sent · send a request |
| PUT | `/api/requests/{id}/accept` · `/reject` · `/cancel` 🔒 | Respond to or cancel a request |
| GET | `/api/exchanges` 🔒 | My exchanges |
| PUT | `/api/exchanges/{id}/progress` · `/complete` 🔒 | Record a session · complete |
| POST | `/api/feedback` 🔒 | Rate a completed exchange |
| GET | `/api/feedback/{studentId}` | Feedback and average rating |
| GET | `/api/notifications` 🔒 | Notifications and unread count |
| PUT | `/api/notifications/{id}/read` · `/read-all` 🔒 | Mark read |
| GET | `/api/dashboard` 🔒 · `/api/stats` | Dashboard data · public statistics |

Full table with status codes: the in-app **Docs** page (`/docs`).

## 8. Folder structure

```
SkillBridge/
├── pom.xml                      Maven build (Jackson, JUnit 4, shade + exec plugins)
├── README.md
├── run.sh / run.bat             build-and-start shortcuts
├── Dockerfile, render.yaml      container build and Render blueprint
├── data/                        JSON data files (created automatically)
├── docs/screenshots/            screenshots for the report
├── tools/ui_test.py             optional Playwright browser test
└── src/
    ├── main/java/com/skillbridge/
    │   ├── Main.java            entry point
    │   ├── config/              AppConfig, AppContext, WebServer, DemoDataInitializer
    │   ├── model/               BaseEntity, User, Student, Skill, LearningRequest, LearningExchange, Feedback, Notification
    │   ├── interfaces/          Searchable, Notifiable, Rateable
    │   ├── enums/               SkillCategory, ProficiencyLevel, SkillType, RequestStatus, ExchangeStatus, NotificationType, MatchCategory
    │   ├── exceptions/          SkillBridgeException + 11 custom exceptions, StorageException
    │   ├── repository/          Repository<T>, JsonFileRepository<T>, FileStorageManager
    │   ├── service/             UserManager, SessionManager, RequestManager, ExchangeManager, FeedbackService, SearchService
    │   ├── matching/            MatchEngine, MatchResult
    │   ├── notification/        NotificationService (background thread)
    │   ├── controller/          BaseController, ApiRequest, ApiResponse, Views, 11 controllers, StaticFileHandler
    │   └── util/                PasswordHasher, Validator, EnumParser, JsonUtil
    ├── main/resources/web/      index, login, register, dashboard, discover, matches, requests, profile, about, docs, 404
    │   ├── css/styles.css
    │   ├── js/                  app.js (API client + shell), components.js, icons.js, site-config.js, pages/*.js
    │   └── assets/favicon.svg
    └── test/java/com/skillbridge/   7 JUnit test classes (37 tests)
```

## 9. Java OOP concept mapping

| Concept | Where to show it |
|---|---|
| Classes & objects | `model/*`, `matching/MatchResult`; objects created in services, e.g. `UserManager.register()` |
| Encapsulation | Private fields everywhere; `Student.getSkills()` returns an unmodifiable list; `setAcademicYear()` validates; `LearningRequest.transitionTo()` is the only way to change status |
| Inheritance | `BaseEntity → User → Student`; `SkillBridgeException → ValidationException → InvalidSkillException`; `NotFoundException → UserNotFoundException`; `BaseController → *Controller` |
| Abstraction | Abstract `BaseEntity`, `User.getRole()`, `SkillBridgeException.getStatusCode()`, `BaseController.route()`; interface `Repository<T>` |
| Polymorphism | `List<BaseController>` in `WebServer`; `BaseController.handle()` calls the overridden `route()`; `catch (SkillBridgeException e) → e.getStatusCode()`; `Repository<Student> r = new JsonFileRepository<>(...)` |
| Overriding | `Student.getRole()`, `Student.getSummary()`, `matchesQuery()`, every `route()` |
| Overloading | `MatchEngine.findMatches()` ×3, `Validator.requireText()` ×2, `Skill.isSameSkillAs(Skill / String)`, `RequestManager.sendRequest()` ×2, `Student.getSkills()` ×2 |
| Constructors | `Student(name,email,pw)` → `this(...)` → `super(...)` → `User` → `this()` → `BaseEntity()`; `Skill` and `LearningExchange` chaining; private no-arg constructors for Jackson |
| Interfaces | `Searchable` (Student, Skill), `Notifiable` (Student, used by `NotificationService`), `Rateable` (Student; default method + constants), `Comparable<MatchResult>`, `HttpHandler` |
| Collections & generics | `HashMap`/`LinkedHashMap`, `HashSet`, `ArrayList`, `EnumMap`+`EnumSet` (`RequestStatus`), `ConcurrentHashMap` (`SessionManager`); `JsonFileRepository<T extends BaseEntity>`, `SearchService.search<T extends Searchable>`, `EnumParser.parse<E extends Enum<E>>` |
| Enums | 7 enums with fields and methods, e.g. `ProficiencyLevel.isAtLeast()`, `RequestStatus.canTransitionTo()` |
| Exception handling | 12 custom exceptions; `try/catch/finally` in `BaseController.handle()`, `FileStorageManager.writeList()`, `PasswordHasher.hash()`; `throw`/`throws` throughout the services |
| Multithreading | `NotificationService`: single-thread `ExecutorService` ("notification-worker"), `Future`-based `flush()`, `awaitTermination` shutdown; HTTP thread pool; `synchronized` repositories/services; shutdown-hook thread |

The About page (`/about#oop`) explains each row in more detail.

## 10. Testing summary

**Automated (JUnit 4): 37 tests in 7 classes, all passing.**

| Class | Tests | Covers |
|---|---|---|
| `MatchEngineTest` | 7 | Reciprocal (100%, 75%), partial, no match, no divide-by-zero, case/space-insensitive names, sorting and overloads |
| `UserManagerTest` | 7 | Registration, hashing (no plain-text password on disk), duplicate email, invalid input, login, atomic profile update, skill add/remove/duplicates, read-only skill list |
| `RequestWorkflowTest` | 8 | Request creation + notification, invalid requests, duplicate/mirror duplicates, re-request after rejection, accept → exchange, invalid transitions, cancel rules, transition table |
| `ExchangeFeedbackTest` | 3 | Session limit, completion, outsider access, feedback validation, duplicate feedback, average rating |
| `PersistenceTest` | 4 | Auto-created files, data and ids after restart, unrelated files untouched, corrupt-file error |
| `NotificationServiceTest` | 2 | Saved on the background thread, ordering, ownership when marking read |
| `ApiIntegrationTest` | 6 | Real HTTP server: static pages, auth flow and cookies, registration errors, sorted matches, full request → exchange → feedback lifecycle with 400/403/409 cases, ownership and search filters |

**Browser (Chrome via Playwright, `tools/ui_test.py`):** every page and main button flow was exercised against a running server: login (valid and invalid), dashboard, notifications, matches and tabs, sending and duplicate requests, accept, record session, complete, star feedback, cancel, profile edit, add/remove/duplicate skills, logout, registration and empty states. All internal links returned 200. There were no JavaScript errors; the only console messages were the browser's automatic logs for the deliberate 401/409 test cases. Mobile (390 px), tablet (820 px) and desktop (1366 px) layouts showed no horizontal overflow.

**Manual:** start-up seeding, restart with existing data (no duplicate seeding, accounts still log in), `curl` smoke tests.

> **About the build in this delivery:** the sandbox used to develop SkillBridge could not reach Maven Central. The code was therefore compiled with `javac --release 17`, and the tests were run with JUnitCore against the **same library versions the pom declares** (Jackson 2.16.1, JUnit 4.13.2). The `pom.xml` is a standard Maven configuration, but `mvn clean package` / `mvn exec:java` were not run there. Run them once on your machine before your demo.

## 11. Limitations

- Login sessions live in memory, so restarting the server logs everyone out (all data is kept).
- Skills match by exact name after normalising case and spaces (no synonyms such as "JS" = "JavaScript").
- JSON file storage is designed for one server and campus-scale data.
- No chat, video, email/SMS, payments or administrator role.
- Fonts load from Google Fonts. Offline, the page falls back to system fonts and still works.
