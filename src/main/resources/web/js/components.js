/*
 * Shared UI components: student profile modal, learning-request form, student card.
 * Used by Discover, Matches, Dashboard and the landing page.
 */
(function () {
  const SB = window.SB;

  /** Student card used in grids (Discover, landing page). */
  SB.studentCard = function (s, opts) {
    const o = opts || {};
    const score = s.matchScore != null && s.matchCategory !== "NONE"
      ? '<span class="score-pill ' + (s.matchCategory === "PARTIAL" ? "partial" : "") + '" title="Compatibility with you">' + s.matchScore + "%</span>"
      : "";
    const highlight = (o.highlight || "").toLowerCase();
    const teach = s.teachSkills.map((sk) => {
      const hit = highlight && (sk.name.toLowerCase().includes(highlight) || sk.categoryLabel.toLowerCase().includes(highlight));
      return SB.chip(sk, hit ? "match" : "teach");
    }).join("");
    return '<article class="card hover student-card reveal">' +
      '<div class="person">' + SB.avatar(s) + '<div class="grow"><div class="person-name">' + SB.esc(s.name) + '</div><div class="person-meta">' +
      SB.esc(s.department) + " · " + SB.yearLabel(s.academicYear) + "</div></div>" + score + "</div>" +
      (s.bio ? '<p class="bio">' + SB.esc(s.bio) + "</p>" : "") +
      '<div><div class="skill-label">Can teach</div><div class="chips">' + (teach || '<span class="muted small">Nothing listed yet</span>') + "</div></div>" +
      '<div><div class="skill-label">Wants to learn</div>' + SB.chips(s.learnSkills, "learn") + "</div>" +
      '<div class="row between">' + SB.rating(s.averageRating, s.ratingCount) + "</div>" +
      '<div class="card-actions"><button class="btn btn-ghost btn-sm" data-view="' + s.id + '">View profile</button>' +
      (o.hideRequest ? "" : '<button class="btn btn-primary btn-sm" data-request="' + s.id + '">' + icon("send", "sm") + "Request</button>") + "</div></article>";
  };

  /** Wires up [data-view] / [data-request] buttons inside a container. */
  SB.bindStudentActions = function (root, onChange) {
    SB.$$("[data-view]", root).forEach((b) => b.onclick = () => SB.openStudent(Number(b.dataset.view), { onChange }));
    SB.$$("[data-request]", root).forEach((b) => b.onclick = () => SB.openStudent(Number(b.dataset.request), { onChange, startWithRequest: true }));
  };

  function matchBlock(m) {
    if (!m) return "";
    if (m.category === "NONE") {
      return '<div class="alert info" style="margin-bottom:18px">' + icon("info") + "<div>" + SB.esc(m.explanation) + "</div></div>";
    }
    return '<div class="card" style="padding:18px;margin-bottom:18px;background:#FCFBFF">' +
      '<div class="row" style="gap:16px">' + SB.ring(m.score) + '<div class="grow"><span class="badge ' + m.category.toLowerCase() + '">' + SB.esc(m.categoryLabel) +
      '</span><p class="small" style="margin:8px 0 0">' + SB.esc(m.explanation) + "</p></div></div>" +
      '<div class="match-dirs" style="margin-bottom:0">' +
      '<div class="match-dir"><h4>They can teach you <b>' + m.coverageForMe + "%</b></h4>" + SB.chips(m.theyCanTeachMe, "match", "None of your goals") + "</div>" +
      '<div class="match-dir"><h4>You can teach them <b>' + m.coverageForThem + "%</b></h4>" + SB.chips(m.iCanTeachThem, "teach", "None of their goals") + "</div></div></div>";
  }

  /** Opens a student's profile in a modal (data from GET /api/students/{id}). */
  SB.openStudent = async function (id, opts) {
    const o = opts || {};
    const me = SB.currentUser;
    const modal = SB.modal({ title: "Student profile", wide: true, body: '<div class="skeleton" style="height:90px;margin-bottom:16px"></div><div class="skeleton" style="height:160px"></div>' });
    let data;
    try {
      data = await SB.api("/students/" + id);
    } catch (e) {
      SB.$(".modal-body", modal.root).innerHTML = SB.errorState(e.message);
      return;
    }
    const s = data.student;
    if (o.startWithRequest && me && me.id !== s.id) {
      modal.close();
      SB.openRequestForm(s, data.match, o.onChange);
      return;
    }
    const feedback = data.feedback.length
      ? data.feedback.map((f) => '<div class="row" style="align-items:flex-start;padding:12px 0;border-bottom:1px solid var(--border)">' + SB.avatar(f.reviewer, "sm") +
        '<div class="grow"><div class="row between"><b style="color:var(--navy);font-size:.9rem">' + SB.esc(f.reviewer.name) + '</b><span class="rating">' + icon("star") + f.rating + "/5</span></div>" +
        '<div class="small muted">' + SB.esc(f.comment || "No written feedback.") + '</div><div class="small" style="color:var(--faint)">' + SB.timeAgo(f.createdAt) + "</div></div></div>").join("")
      : '<p class="muted small">No feedback yet.</p>';

    const body = SB.$(".modal-body", modal.root);
    body.innerHTML =
      '<div class="row" style="gap:18px;margin-bottom:20px;align-items:flex-start">' + SB.avatar(s, "xl") + '<div class="grow">' +
      '<h2 style="font-size:1.5rem;margin-bottom:2px">' + SB.esc(s.name) + '</h2><div class="muted">' + SB.esc(s.department) + " · " + SB.yearLabel(s.academicYear) + "</div>" +
      '<div style="margin-top:6px">' + SB.rating(s.averageRating, s.ratingCount) + "</div>" +
      (s.bio ? '<p style="margin:10px 0 0">' + SB.esc(s.bio) + "</p>" : "") + "</div></div>" +
      matchBlock(data.match) +
      '<div class="grid grid-2" style="gap:16px;margin-bottom:20px"><div><div class="skill-label">Can teach</div>' + SB.chips(s.teachSkills, "teach") +
      '</div><div><div class="skill-label">Wants to learn</div>' + SB.chips(s.learnSkills, "learn") + "</div></div>" +
      '<div class="skill-label">Feedback from exchanges</div>' + feedback;

    const foot = document.createElement("div");
    foot.className = "modal-foot";
    if (!me) {
      foot.innerHTML = '<a class="btn btn-primary" href="/login?next=' + encodeURIComponent(location.pathname) + '">' + icon("user", "sm") + "Log in to send a request</a>";
    } else if (me.id === s.id) {
      foot.innerHTML = '<a class="btn btn-ghost" href="/profile">' + icon("edit", "sm") + "Edit my profile</a>";
    } else if (!s.teachSkills.length) {
      foot.innerHTML = '<span class="muted small">' + SB.esc(SB.firstName(s.name)) + " hasn't listed any skills to teach yet.</span>";
    } else {
      foot.innerHTML = '<button class="btn btn-ghost" data-close>Close</button><button class="btn btn-primary" id="open-request">' + icon("send", "sm") + "Send learning request</button>";
    }
    modal.root.appendChild(foot);
    SB.animate(modal.root);
    const btn = SB.$("#open-request", foot);
    if (btn) btn.onclick = () => { modal.close(); SB.openRequestForm(s, data.match, o.onChange); };
  };

  /** Learning-request form. POSTs to /api/requests; every rule is validated again by the Java backend. */
  SB.openRequestForm = function (student, match, onChange) {
    const me = SB.currentUser;
    const wanted = (match && match.theyCanTeachMe || []).map((n) => n.toLowerCase());
    const theyWant = (match && match.iCanTeachThem || []).map((n) => n.toLowerCase());
    const teachOptions = student.teachSkills.slice().sort((a, b) =>
      (wanted.includes(b.name.toLowerCase()) ? 1 : 0) - (wanted.includes(a.name.toLowerCase()) ? 1 : 0));
    const myTeach = (me.teachSkills || []).slice().sort((a, b) =>
      (theyWant.includes(b.name.toLowerCase()) ? 1 : 0) - (theyWant.includes(a.name.toLowerCase()) ? 1 : 0));

    SB.modal({
      title: "Request to learn from " + SB.firstName(student.name),
      body:
        '<div class="person" style="margin-bottom:18px">' + SB.avatar(student) + '<div><div class="person-name">' + SB.esc(student.name) + '</div><div class="person-meta">' + SB.esc(student.department) + "</div></div></div>" +
        '<form id="req-form" novalidate>' +
        '<div class="field"><label for="rq-skill">What do you want to learn?</label><select class="select" id="rq-skill" required>' +
        teachOptions.map((sk) => '<option value="' + SB.esc(sk.name) + '">' + SB.esc(sk.name) + " (" + SB.esc(sk.proficiencyLabel) + ")" + (wanted.includes(sk.name.toLowerCase()) ? " - on your learning list" : "") + "</option>").join("") +
        "</select></div>" +
        '<div class="field"><label for="rq-offer">Offer a skill in return <span class="muted">(optional)</span></label><select class="select" id="rq-offer">' +
        '<option value="">Nothing in return (one-way request)</option>' +
        myTeach.map((sk) => '<option value="' + SB.esc(sk.name) + '"' + (theyWant.includes(sk.name.toLowerCase()) && theyWant[0] === sk.name.toLowerCase() ? " selected" : "") + ">" + SB.esc(sk.name) + (theyWant.includes(sk.name.toLowerCase()) ? " - they want to learn this" : "") + "</option>").join("") +
        "</select>" + (myTeach.length ? "" : '<span class="hint">Add skills you can teach on your profile to offer an exchange.</span>') + "</div>" +
        '<div class="field"><label for="rq-msg">Message <span class="muted">(optional)</span></label><textarea class="textarea" id="rq-msg" maxlength="300" placeholder="Say hello and suggest when you could meet..."></textarea><span class="hint" id="rq-count">0 / 300</span></div>' +
        '<div class="field-error" id="rq-error" style="margin-top:12px"></div></form>',
      footer: '<button class="btn btn-ghost" data-close>Cancel</button><button class="btn btn-primary" id="rq-submit">' + icon("send", "sm") + "Send request</button>",
      onMount(root, close) {
        const msg = SB.$("#rq-msg", root);
        msg.oninput = () => { SB.$("#rq-count", root).textContent = msg.value.length + " / 300"; };
        const submit = SB.$("#rq-submit", root);
        submit.onclick = () => SB.withLoading(submit, async () => {
          SB.$("#rq-error", root).textContent = "";
          try {
            await SB.api("/requests", {
              method: "POST",
              body: {
                receiverId: student.id,
                requestedSkill: SB.$("#rq-skill", root).value,
                offeredSkill: SB.$("#rq-offer", root).value || null,
                message: msg.value
              }
            });
            close();
            SB.toast("Request sent to " + SB.firstName(student.name) + "!");
            if (onChange) onChange();
          } catch (e) {
            SB.$("#rq-error", root).textContent = e.message;
          }
        });
      }
    });
  };
})();
