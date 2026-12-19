/* Landing page: all numbers, skills, students and the hero pair come from GET /api/stats. */
SB.run(async function () {
  await SB.initShell({ active: "home", auth: "optional" });

  // --- static sections ---------------------------------------------------
  const steps = [
    ["user", "Create Your Profile", "Sign up with your department and year."],
    ["award", "Add Skills You Can Teach", "Java, guitar, design, public speaking..."],
    ["target", "Add Skills You Want to Learn", "Tell us your learning goals."],
    ["compass", "Discover Compatible Students", "The engine ranks your best matches."],
    ["send", "Send Learning Requests", "Offer a skill back for a two-way swap."],
    ["handshake", "Complete Knowledge Exchanges", "Track sessions until you're done."],
    ["star", "Share Feedback", "Rate the exchange and build trust."]
  ];
  SB.$("#steps").innerHTML = steps.map((s, i) =>
    '<div class="step reveal' + (i % 3 ? " d" + (i % 3) : "") + '"><div class="step-num">' + icon(s[0], "lg") + "<small>" + (i + 1) + "</small></div><h4>" + s[1] + "</h4><p>" + s[2] + "</p></div>").join("");

  const benefits = [
    ["arrowLeftRight", "", "Two-way value", "Reciprocal matches mean you teach and learn in the same exchange. Nobody is just a customer."],
    ["users", "mint", "Relatable teachers", "Peers remember what was confusing a semester ago, so explanations land faster."],
    ["clock", "warm", "Flexible pace", "Agree your own sessions and track progress without timetables or fees."],
    ["sparkles", "blue", "Hidden talent, visible", "Find the designers, musicians and coders who are already on your campus."],
    ["message", "", "Confidence through teaching", "Explaining a skill is the best way to master it, and it builds communication skills."],
    ["shield", "mint", "Trust built in", "Ratings after every completed exchange show who is reliable and helpful."]
  ];
  SB.$("#benefits").innerHTML = benefits.map((b, i) =>
    '<div class="card hover feature reveal' + (i % 3 ? " d" + (i % 3) : "") + '"><div class="icon-wrap ' + b[1] + '">' + icon(b[0], "lg") + "</div><h3>" + b[2] + "</h3><p>" + b[3] + "</p></div>").join("");

  SB.setupReveal();

  // --- live data -----------------------------------------------------------
  let stats;
  try {
    stats = await SB.api("/stats");
  } catch (e) {
    SB.$("#featured-skills").innerHTML = '<div style="grid-column:1/-1">' + SB.errorState(e.message, () => location.reload()) + "</div>";
    SB.$("#featured-students").innerHTML = "";
    SB.toast(e.message, "error");
    return;
  }

  const counters = [["#st-students", stats.students], ["#st-skills", stats.skillsOffered], ["#st-pairs", stats.reciprocalPairs], ["#st-exchanges", stats.exchangesStarted]];
  counters.forEach(([sel, val]) => { SB.$(sel).dataset.count = val; });
  SB.animate(SB.$("#stats-strip"));

  // hero: best reciprocal pair calculated by the Java matching engine
  const pair = stats.featuredPair;
  if (pair) {
    const card = (s, learns) => '<div class="row">' + SB.avatar(s) + '<div style="min-width:0"><div class="person-name">' + SB.esc(s.name) +
      '</div><div class="person-meta">' + SB.esc(s.department) + "</div></div></div>" +
      '<div class="skill-label">Can teach</div>' + SB.chips(s.teachSkills.slice(0, 3), "teach") +
      '<div class="skill-label">Wants to learn</div>' + SB.chips(s.learnSkills.slice(0, 3).map((k) => ({ name: k.name })), "learn");
    SB.$("#pair-a").innerHTML = card(pair.a);
    SB.$("#pair-b").innerHTML = card(pair.b);
    SB.$("#pair-score").dataset.count = pair.score;
    SB.$("#pair-score").insertAdjacentHTML("afterend", "");
    SB.countUp(SB.$("#pair-score"), pair.score);
    setTimeout(() => { SB.$("#pair-score").textContent = pair.score + "%"; }, 1150);
  } else {
    SB.$("#pair-a").innerHTML = '<p class="muted small" style="margin:0">Add students with complementary skills to see a live reciprocal match here.</p>';
    SB.$("#pair-b").innerHTML = '<p class="muted small" style="margin:0">No reciprocal pairs yet.</p>';
    SB.$("#pair-score").textContent = "0";
  }

  const trust = stats.featuredStudents;
  if (stats.students) {
    SB.$("#hero-trust").innerHTML = '<div class="avatar-stack">' + trust.map((s) => SB.avatar(s)).join("") + "</div><span><b style=\"color:var(--navy)\">" +
      stats.students + " students</b> already sharing " + stats.skillsOffered + " skills across " + stats.categoriesCovered + " categories</span>";
  }

  // featured skills
  SB.$("#featured-skills").innerHTML = stats.featuredSkills.length ? stats.featuredSkills.map((s, i) =>
    '<a href="/discover?q=' + encodeURIComponent(s.name) + '" class="card hover skill-tile reveal' + (i % 4 ? " d" + Math.min(3, i % 4) : "") + '" style="padding:18px">' +
    '<div class="icon-wrap ' + ["", "mint", "blue", "warm"][i % 4] + '">' + icon(CATEGORY_ICONS[s.category] || "book") + "</div>" +
    '<div style="min-width:0"><div class="person-name">' + SB.esc(s.name) + '</div><div class="meta">' + SB.esc(s.categoryLabel) + " · " + s.teacherCount + " teacher" + (s.teacherCount === 1 ? "" : "s") + "</div></div></a>").join("")
    : '<div style="grid-column:1/-1">' + SB.empty("book", "No skills yet", "Be the first to list a skill you can teach.") + "</div>";

  // featured students
  SB.$("#featured-students").innerHTML = stats.featuredStudents.length
    ? stats.featuredStudents.map((s) => SB.studentCard(s, { hideRequest: !SB.currentUser })).join("")
    : '<div style="grid-column:1/-1">' + SB.empty("users", "No students yet", "Register to become the first member.") + "</div>";
  SB.bindStudentActions(SB.$("#featured-students"));

  // about facts (live)
  const facts = [
    ["layers", "", stats.categoriesCovered, "skill categories covered"],
    ["handshake", "mint", stats.exchangesCompleted, "exchanges completed"],
    ["star", "warm", stats.averageRating ? stats.averageRating.toFixed(1) : "–", "average exchange rating"],
    ["code", "blue", "100%", "business logic in Java"]
  ];
  SB.$("#about-facts").innerHTML = facts.map((f) =>
    '<div class="card"><div class="icon-wrap ' + f[1] + '" style="margin-bottom:12px">' + icon(f[0]) + '</div><div class="stat-value" style="font-family:var(--font-num);font-size:1.8rem;font-weight:800;color:var(--navy)">' +
    f[2] + '</div><div class="muted small">' + f[3] + "</div></div>").join("");

  SB.setupReveal();
});
