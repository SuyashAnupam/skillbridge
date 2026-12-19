/* Documentation page: API table + TOC highlighting. */
SB.run(async function () {
  await SB.initShell({ active: "docs", auth: "optional" });
  const c = window.SITE_CONFIG;
  SB.$("#doc-sub").textContent = c.projectTitle + " · " + c.course + " · " + c.institution;

  const api = [
    ["POST", "/api/auth/register", "", "Create an account and log in. Body: name, email, password, department, academicYear", "201 / 400 / 409"],
    ["POST", "/api/auth/login", "", "Log in. Body: email, password. Sets HttpOnly SB_SESSION cookie", "200 / 401"],
    ["POST", "/api/auth/logout", "", "End the session", "200"],
    ["GET", "/api/auth/me", "🔒", "Current user (private profile) and unread notification count", "200 / 401"],
    ["GET", "/api/auth/session", "", "Same as /me but returns {authenticated:false} for guests (used by every page)", "200"],
    ["GET", "/api/students?q=&category=&level=", "", "Search students by teachable skills; includes match score when logged in", "200 / 400"],
    ["GET", "/api/students/{id}", "", "Public profile, feedback and (when logged in) match details", "200 / 404"],
    ["GET", "/api/students/me", "🔒", "Own profile", "200"],
    ["PUT", "/api/students/{id}", "🔒", "Update own profile. Body: name, department, academicYear, bio", "200 / 400 / 403"],
    ["GET", "/api/skills", "", "Skill catalogue with teacher/learner counts", "200"],
    ["GET", "/api/skills/meta", "", "Categories and proficiency levels (from Java enums)", "200"],
    ["POST", "/api/skills", "🔒", "Add a skill. Body: name, category, proficiency, type (TEACH/LEARN)", "201 / 400"],
    ["DELETE", "/api/skills/{id}", "🔒", "Remove one of your skills", "200 / 400"],
    ["GET", "/api/matches?category=", "🔒", "Your recommended matches, best first (optional RECIPROCAL / PARTIAL filter)", "200"],
    ["GET", "/api/matches/{studentId}", "🔒", "Match details with one student", "200 / 404"],
    ["GET", "/api/requests", "🔒", "Your received and sent requests", "200"],
    ["POST", "/api/requests", "🔒", "Send a request. Body: receiverId, requestedSkill, offeredSkill?, message?", "201 / 400 / 409"],
    ["PUT", "/api/requests/{id}/accept", "🔒", "Receiver accepts; creates an exchange", "200 / 403 / 409"],
    ["PUT", "/api/requests/{id}/reject", "🔒", "Receiver declines", "200 / 403 / 409"],
    ["PUT", "/api/requests/{id}/cancel", "🔒", "Sender cancels a pending request", "200 / 403 / 409"],
    ["GET", "/api/exchanges", "🔒", "Your exchanges (active first)", "200"],
    ["PUT", "/api/exchanges/{id}/progress", "🔒", "Record a session. Body: note?", "200 / 403 / 409"],
    ["PUT", "/api/exchanges/{id}/complete", "🔒", "Mark completed (also completes the request)", "200 / 403 / 409"],
    ["POST", "/api/feedback", "🔒", "Rate a completed exchange. Body: exchangeId, rating (1-5), comment?", "201 / 400 / 403 / 409"],
    ["GET", "/api/feedback/{studentId}", "", "Feedback received by a student and their average rating", "200 / 404"],
    ["GET", "/api/notifications", "🔒", "Latest notifications and unread count", "200"],
    ["PUT", "/api/notifications/{id}/read", "🔒", "Mark one notification read", "200 / 403 / 404"],
    ["PUT", "/api/notifications/read-all", "🔒", "Mark all as read", "200"],
    ["GET", "/api/dashboard", "🔒", "Dashboard counts, recommendations, active exchanges, recent activity", "200"],
    ["GET", "/api/stats", "", "Public platform statistics for the landing page", "200"]
  ];
  SB.$("#api-table").innerHTML = "<tr><th>Method</th><th>Endpoint</th><th>Description</th><th>Status codes</th></tr>" +
    api.map((r) => '<tr><td><span class="method ' + r[0].toLowerCase() + '">' + r[0] + "</span></td><td><code>" + SB.esc(r[1]) + "</code> " + r[2] + "</td><td>" + SB.esc(r[3]) + "</td><td>" + r[4] + "</td></tr>").join("");

  const links = SB.$$(".toc a");
  const io = new IntersectionObserver((entries) => entries.forEach((en) => {
    if (en.isIntersecting) links.forEach((a) => a.classList.toggle("active", a.getAttribute("href") === "#" + en.target.id));
  }), { rootMargin: "-40% 0px -55% 0px" });
  SB.$$(".prose section").forEach((s) => io.observe(s));
});
