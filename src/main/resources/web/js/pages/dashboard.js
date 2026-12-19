/* Student dashboard. Everything shown comes from GET /api/dashboard. */
SB.run(async function () {
  const KIND = {   // icon + colour for each activity type in the timeline
    PENDING: ["clock", "warm"], ACCEPTED: ["check", "mint"], REJECTED: ["x", "red"],
    CANCELLED: ["x", "gray"], COMPLETED: ["award", "mint"], FEEDBACK: ["star", "warm"]
  };
  await SB.initShell({ active: "dashboard", auth: "required" });
  await load();

  async function load() {
    let d;
    try {
      d = await SB.api("/dashboard");
    } catch (e) {
      SB.$("#stat-cards").innerHTML = '<div style="grid-column:1/-1" class="card">' + SB.errorState(e.message, load) + "</div>";
      return;
    }
    renderWelcome(d);
    renderStats(d.stats);
    renderRecommended(d.recommended, d.user);
    renderExchanges(d.activeExchanges);
    renderProfile(d.user);
    renderActivity(d.recentActivity);
    SB.animate(document);
  }

  function renderWelcome(d) {
    const hour = new Date().getHours();
    const greet = hour < 12 ? "Good morning" : hour < 17 ? "Good afternoon" : "Good evening";
    const pending = d.stats.pendingReceived;
    const sub = pending
      ? "You have " + pending + " learning request" + (pending === 1 ? "" : "s") + " waiting for your answer."
      : d.stats.reciprocalMatches
        ? d.stats.reciprocalMatches + " student" + (d.stats.reciprocalMatches === 1 ? " is" : "s are") + " a two-way match for you."
        : "Add more skills to your profile to unlock better matches.";
    SB.$("#welcome").innerHTML =
      '<div><div class="small" style="color:rgba(255,255,255,.6);margin-bottom:6px">' + new Date().toLocaleDateString(undefined, { weekday: "long", day: "numeric", month: "long" }) + "</div>" +
      "<h1>" + greet + ", " + SB.esc(SB.firstName(d.user.name)) + "</h1><p>" + SB.esc(sub) + "</p>" +
      '<div class="row wrap" style="margin-top:18px">' +
      (pending ? '<a href="/requests" class="btn btn-accent btn-sm">' + icon("inbox", "sm") + "Review requests</a>" : '<a href="/matches" class="btn btn-accent btn-sm">' + icon("sparkles", "sm") + "View matches</a>") +
      '<a href="/discover" class="btn btn-sm" style="background:rgba(255,255,255,.12);color:#fff">' + icon("compass", "sm") + "Discover skills</a></div></div>" +
      '<div class="row" style="gap:14px">' + SB.ring(d.profileCompleteness, "lg") +
      '<div><div style="font-weight:700">Profile strength</div><div class="small" style="color:rgba(255,255,255,.65);max-width:170px">' +
      (d.profileCompleteness < 100 ? '<a href="/profile" style="color:var(--mint)">Complete your profile</a> for better matches.' : "Your profile is complete.") + "</div></div></div>";
  }

  function renderStats(s) {
    const cards = [
      ["sparkles", "", s.totalMatches, "Total matches", s.reciprocalMatches + " reciprocal", "/matches"],
      ["inbox", "warm", s.pendingReceived + s.pendingSent, "Pending requests", s.pendingReceived + " received · " + s.pendingSent + " sent", "/requests"],
      ["handshake", "blue", s.acceptedExchanges, "Accepted exchanges", "Currently in progress", "/requests#exchanges"],
      ["award", "mint", s.completedExchanges, "Completed exchanges", "Finished and recorded", "/requests#exchanges"]
    ];
    SB.$("#stat-cards").innerHTML = cards.map((c, i) =>
      '<a href="' + c[5] + '" class="card hover stat-card reveal in' + (i ? " d" + Math.min(i, 3) : "") + '" style="color:inherit">' +
      '<div class="row between"><span class="stat-label">' + c[3] + '</span><span class="icon-wrap ' + c[1] + '" style="width:38px;height:38px">' + icon(c[0]) + "</span></div>" +
      '<div class="stat-value" data-count="' + c[2] + '">0</div><div class="stat-sub">' + SB.esc(c[4]) + "</div></a>").join("");
  }

  function renderRecommended(list, me) {
    const box = SB.$("#recommended");
    if (!list.length) {
      const hasSkills = me.teachSkills.length && me.learnSkills.length;
      box.innerHTML = SB.empty("sparkles", "No matches yet",
        hasSkills ? "Nobody teaches what you want to learn yet. Check back as more students join." : "Add skills you can teach and want to learn so the engine can find matches.",
        '<a href="/profile" class="btn btn-primary btn-sm">Update my skills</a>');
      return;
    }
    box.innerHTML = list.map((m) =>
      '<div class="row rec-row" style="padding:14px 0;border-bottom:1px solid var(--border);gap:14px;align-items:flex-start">' + SB.ring(m.score) +
      '<div class="grow"><div class="row wrap" style="gap:8px"><span class="person-name">' + SB.esc(m.student.name) + "</span>" +
      '<span class="badge ' + m.category.toLowerCase() + '">' + (m.category === "RECIPROCAL" ? "Reciprocal" : "Partial") + "</span></div>" +
      '<div class="small muted" style="margin:4px 0 8px">' + SB.esc(m.explanation) + "</div>" +
      '<div class="chips">' + m.theyCanTeachMe.map((n) => '<span class="chip match">' + SB.esc(n) + "</span>").join("") +
      m.iCanTeachThem.map((n) => '<span class="chip teach">You teach ' + SB.esc(n) + "</span>").join("") + "</div></div>" +
      '<div class="row rec-actions" style="gap:6px"><button class="btn btn-ghost btn-sm" data-view="' + m.student.id + '">View</button>' +
      '<button class="btn btn-primary btn-sm" data-request="' + m.student.id + '">' + icon("send", "sm") + "</button></div></div>").join("");
    SB.bindStudentActions(box, load);
  }

  function renderExchanges(list) {
    const box = SB.$("#active-exchanges");
    if (!list.length) {
      box.innerHTML = SB.empty("handshake", "No active exchanges", "When someone accepts your request, or you accept theirs, the exchange appears here.",
        '<a href="/discover" class="btn btn-ghost btn-sm">Find someone to learn from</a>');
      return;
    }
    box.innerHTML = list.map((e) =>
      '<div style="padding:14px 0;border-bottom:1px solid var(--border)"><div class="row between wrap"><div class="person">' + SB.avatar(e.partner, "sm") +
      '<div><div class="person-name" style="font-size:.95rem">' + SB.esc(e.partner.name) + '</div><div class="person-meta">' +
      [e.youLearn ? "You learn <b>" + SB.esc(e.youLearn) + "</b>" : "", e.youTeach ? "You teach <b>" + SB.esc(e.youTeach) + "</b>" : ""].filter(Boolean).join(" · ") +
      (e.youLearn && e.youTeach ? "" : ' <span class="chip outline" style="padding:1px 8px">one-way</span>') + "</div></div></div>" +
      '<span class="small muted">' + e.completedSessions + " / " + e.plannedSessions + ' sessions</span></div><div style="margin-top:10px">' + SB.progress(e.progressPercent, true) + "</div></div>").join("");
  }

  function renderProfile(u) {
    SB.$("#profile-card").innerHTML =
      '<div class="row" style="gap:14px;margin-bottom:16px">' + SB.avatar(u, "lg") + '<div class="grow"><div class="person-name" style="font-size:1.1rem">' + SB.esc(u.name) +
      '</div><div class="person-meta">' + SB.esc(u.department) + " · " + SB.yearLabel(u.academicYear) + '</div><div style="margin-top:4px">' + SB.rating(u.averageRating, u.ratingCount) + "</div></div>" +
      '<a href="/profile" class="btn btn-ghost btn-icon" aria-label="Edit profile">' + icon("edit") + "</a></div>" +
      '<div class="skill-label">Skills I can teach</div><div style="margin-bottom:14px">' + SB.chips(u.teachSkills, "teach", "Add a skill you can teach") + "</div>" +
      '<div class="skill-label">Skills I want to learn</div>' + SB.chips(u.learnSkills, "learn", "Add a skill you want to learn");
  }

  function renderActivity(items) {
    const box = SB.$("#activity");
    if (!items.length) {
      box.innerHTML = '<p class="muted small" style="margin:0">No activity yet. Send your first learning request to get started.</p>';
      return;
    }
    box.innerHTML = items.map((a) => {
      const k = KIND[a.kind] || ["info", ""];
      return '<div class="timeline-item"><div class="timeline-dot ' + k[1] + '">' + icon(k[0], "sm") + '</div><div><div class="timeline-text">' + SB.esc(a.text) +
        '</div><div class="timeline-time">' + SB.timeAgo(a.time) + "</div></div></div>";
    }).join("");
  }
});
