/* About page: static project write-up + team details from site-config.js. */
SB.run(async function () {
  await SB.initShell({ active: "about", auth: "optional" });
  const c = window.SITE_CONFIG;

  SB.$("#about-title").textContent = c.projectName + ": " + c.projectTitle;
  SB.$("#about-sub").textContent = c.tagline + " A " + c.course.toLowerCase() + ".";

  const features = [
    ["sparkles", "", "Reciprocal matching engine", "Java MatchEngine computes directional coverage, a 0-100 score, a category and a plain-English explanation."],
    ["compass", "mint", "Skill discovery", "Server-side search by skill, student or department, filtered by category and minimum proficiency."],
    ["inbox", "warm", "Request workflow", "PENDING → ACCEPTED / REJECTED / CANCELLED → COMPLETED, validated by an EnumMap transition table."],
    ["handshake", "blue", "Exchange tracking", "Accepted requests become exchanges with session progress, notes and completion."],
    ["star", "warm", "Ratings & feedback", "1-5 star ratings with comments after completion; duplicates are rejected."],
    ["bell", "", "Async notifications", "Created on a background ExecutorService thread and stored for the in-app bell."],
    ["shield", "mint", "Secure accounts", "PBKDF2 password hashing, HttpOnly session cookies, duplicate-email prevention."],
    ["file", "blue", "File persistence", "One JSON file per entity type with atomic writes; data and ids survive restarts."]
  ];
  SB.$("#feature-grid").innerHTML = features.map((f) =>
    '<div class="card" style="padding:18px"><div class="row" style="align-items:flex-start"><div class="icon-wrap ' + f[1] + '">' + icon(f[0]) + '</div><div><h4 style="margin-bottom:4px">' + f[2] +
    '</h4><p class="small muted" style="margin:0">' + f[3] + "</p></div></div></div>").join("");

  const oop = [
    ["Classes & objects", "<code>model/Student</code>, <code>Skill</code>, <code>LearningRequest</code>, <code>LearningExchange</code>, <code>Feedback</code>, <code>Notification</code>, <code>matching/MatchResult</code>",
      "Each real-world concept is a class. Objects are created in services, e.g. <code>UserManager.register()</code> does <code>new Student(...)</code>."],
    ["Encapsulation", "<code>Student</code>, <code>LearningRequest</code>, <code>JsonFileRepository</code>",
      "All fields are <code>private</code>. <code>Student.getSkills()</code> returns an unmodifiable list; skills change only through <code>addSkill()</code> (duplicate check) and <code>removeSkill()</code>. <code>setAcademicYear()</code> validates 1-5. A request's status changes only through <code>transitionTo()</code>."],
    ["Inheritance", "<code>BaseEntity → User → Student</code>; <code>BaseEntity → Skill, LearningRequest, ...</code>; <code>SkillBridgeException → ValidationException → InvalidSkillException</code>; <code>BaseController → AuthController, ...</code>",
      "Shared id/creation time live in <code>BaseEntity</code>; name, email and password logic live in <code>User</code>. <code>UserNotFoundException</code> inherits HTTP 404 from <code>NotFoundException</code>."],
    ["Abstraction", "abstract <code>User.getRole()</code>, <code>SkillBridgeException.getStatusCode()</code>, <code>BaseController.route()</code>; interface <code>Repository&lt;T&gt;</code>",
      "Services depend on the <code>Repository</code> interface, not on how JSON files are written. Controllers only describe their routes; the request/response plumbing is hidden in <code>BaseController.handle()</code>."],
    ["Polymorphism (runtime)", "<code>BaseController.handle()</code>, <code>config/WebServer</code>, <code>service/SearchService</code>",
      "<code>List&lt;BaseController&gt;</code> holds 11 different controller objects; <code>handle()</code> calls the overridden <code>route()</code>. <code>catch (SkillBridgeException e)</code> calls <code>e.getStatusCode()</code>, which resolves to 400/401/403/404/409 at runtime. <code>Repository&lt;Student&gt; r = new JsonFileRepository&lt;&gt;(...)</code>."],
    ["Method overriding", "<code>Student.getRole()</code>, <code>Student.getSummary()</code>, <code>Student.matchesQuery()</code>, every <code>XController.route()</code>",
      "<code>User.getSummary()</code> returns \"name (ROLE)\"; <code>Student</code> overrides it to add department and year."],
    ["Method overloading", "<code>MatchEngine.findMatches()</code> ×3, <code>Validator.requireText()</code> ×2, <code>Skill.isSameSkillAs(Skill|String)</code>, <code>RequestManager.sendRequest()</code> ×2, <code>Student.getSkills()</code> ×2, <code>ApiRequest.query()</code> ×2",
      "Same method name, different parameter lists: e.g. <code>findMatches(me, all)</code>, <code>findMatches(me, all, limit)</code>, <code>findMatches(me, all, MatchCategory)</code>."],
    ["Constructors & chaining", "<code>Student</code>, <code>User</code>, <code>Skill</code>, <code>LearningExchange</code>, <code>AppConfig</code>",
      "<code>new Student(name, email, pw)</code> → <code>this(name, email, pw, \"Not specified\", 1)</code> → <code>super(name, email, pw)</code> → <code>User: this()</code> → <code>BaseEntity()</code>. Private no-argument constructors let Jackson rebuild objects from files."],
    ["Interfaces", "<code>Searchable</code> (Student, Skill), <code>Notifiable</code> (Student), <code>Rateable</code> (Student), <code>Repository&lt;T&gt;</code>, <code>Comparable&lt;MatchResult&gt;</code>, <code>HttpHandler</code>",
      "<code>NotificationService.notify(Notifiable, ...)</code> works with any recipient type. <code>Rateable</code> has a <code>default hasRatings()</code> method and the <code>MIN_RATING</code>/<code>MAX_RATING</code> constants used by <code>Feedback</code>."],
    ["Collections & generics", "<code>JsonFileRepository&lt;T extends BaseEntity&gt;</code>, <code>SearchService.search&lt;T extends Searchable&gt;</code>, <code>EnumParser.parse&lt;E extends Enum&lt;E&gt;&gt;</code>",
      "<code>HashMap</code>/<code>LinkedHashMap</code> for id look-ups, <code>HashSet</code> of skill keys for fast matching, <code>ArrayList</code> results, <code>EnumMap</code>+<code>EnumSet</code> transition table in <code>RequestStatus</code>, <code>ConcurrentHashMap</code> sessions."],
    ["Enums", "<code>SkillCategory</code>, <code>ProficiencyLevel</code>, <code>SkillType</code>, <code>RequestStatus</code>, <code>ExchangeStatus</code>, <code>NotificationType</code>, <code>MatchCategory</code>",
      "Enums carry data and behaviour: <code>ProficiencyLevel.isAtLeast()</code> powers the level filter; <code>RequestStatus.canTransitionTo()</code> validates every status change."],
    ["Exception handling", "<code>exceptions/*</code>, <code>BaseController.handle()</code>, <code>FileStorageManager</code>, <code>PasswordHasher</code>",
      "12 custom exceptions. <code>throw</code> in <code>transitionTo()</code>; <code>throws</code> on service methods; <code>try/catch</code> maps errors to JSON; <code>finally</code> closes the HTTP exchange, deletes temp files and wipes password characters."],
    ["Multithreading", "<code>notification/NotificationService</code>, <code>config/WebServer</code>, <code>Main</code>",
      "Notifications are saved on a single-thread <code>ExecutorService</code> (\"notification-worker\") so requests return immediately; <code>flush()</code> waits on a <code>Future</code>; <code>shutdown()</code> uses <code>awaitTermination</code>. HTTP requests run on a fixed thread pool, shared data is protected with <code>synchronized</code> methods and <code>ConcurrentHashMap</code>, and a shutdown-hook thread stops everything cleanly."]
  ];
  SB.$("#oop-table").innerHTML = "<tr><th style=\"width:18%\">Concept</th><th style=\"width:34%\">Where (classes / methods)</th><th>How it is used</th></tr>" +
    oop.map((r) => "<tr><td><b style=\"color:var(--navy)\">" + r[0] + "</b></td><td>" + r[1] + "</td><td>" + r[2] + "</td></tr>").join("");

  SB.$("#team-meta").textContent = c.course + " · " + c.department + ", " + c.institution + " · Academic year " + c.academicYear;
  SB.$("#team-grid").innerHTML = c.team.map((m, i) =>
    '<div class="card team-card">' + SB.avatar({ id: i + 1, initials: m.name.split(" ").map((p) => p[0]).slice(0, 2).join("") }, "lg") +
    '<div class="person-name">' + SB.esc(m.name) + '</div><div class="detail">' + SB.esc(m.rollNumber) + "</div><div class=\"detail\">" + SB.esc(m.department) +
    '</div><span class="chip learn" style="margin-top:10px">' + SB.esc(m.role) + "</span></div>").join("");
  SB.$("#guide-card").innerHTML = '<div class="row"><div class="icon-wrap">' + icon("cap") + '</div><div><div class="small muted">Project guide</div><div class="person-name">' +
    SB.esc(c.projectGuide.name) + '</div><div class="small muted">' + SB.esc(c.projectGuide.designation) + "</div></div></div>";
  SB.$("#contact-card").innerHTML = '<div class="row wrap" style="gap:24px"><span class="row" style="gap:8px">' + icon("mail") + '<a href="mailto:' + SB.esc(c.contact.email) + '">' + SB.esc(c.contact.email) +
    '</a></span><span class="row" style="gap:8px">' + icon("mapPin") + SB.esc(c.contact.location) + '</span><span class="row" style="gap:8px">' + icon("github") +
    '<a href="' + SB.esc(c.contact.repository) + '" target="_blank" rel="noopener">Source repository</a></span></div>';

  // highlight the current section in the table of contents
  const links = SB.$$(".toc a");
  const io = new IntersectionObserver((entries) => entries.forEach((en) => {
    if (en.isIntersecting) links.forEach((a) => a.classList.toggle("active", a.getAttribute("href") === "#" + en.target.id));
  }), { rootMargin: "-40% 0px -55% 0px" });
  SB.$$(".prose section").forEach((s) => io.observe(s));
  if (location.hash) setTimeout(() => { const t = SB.$(location.hash); if (t) t.scrollIntoView(); }, 50);
});
