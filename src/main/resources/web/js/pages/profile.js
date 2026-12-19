/* Profile management: PUT /api/students/{id}, POST /api/skills, DELETE /api/skills/{id}. */
SB.run(async function () {
  let user = await SB.initShell({ active: "profile", auth: "required" });
  let meta = { categories: [], levels: [] };
  let catalog = [];

  if (SB.qs("welcome")) {
    SB.$("#welcome-tip").innerHTML = '<div class="alert info reveal in" style="margin-bottom:20px">' + icon("sparkles") +
      "<div><b>Welcome to SkillBridge!</b> Add at least one skill you can teach and one you want to learn. The matching engine will then find compatible students for you.</div></div>";
  }

  try {
    [meta, catalog] = await Promise.all([SB.api("/skills/meta"), SB.api("/skills").then((d) => d.skills)]);
  } catch (e) {
    SB.toast(e.message, "error");
  }

  fillForm();
  renderAll();
  loadFeedback();

  const bio = SB.$("#p-bio");
  bio.oninput = () => { SB.$("#bio-count").textContent = bio.value.length + " / 280"; };

  SB.$("#profile-form").onsubmit = async (e) => {
    e.preventDefault();
    const body = {
      name: SB.$("#p-name").value.trim(),
      department: SB.$("#p-dept").value.trim(),
      academicYear: Number(SB.$("#p-year").value),
      bio: bio.value.trim()
    };
    let ok = field("p-name", body.name.length >= 2 ? "" : "Name must be at least 2 characters.");
    ok = field("p-dept", body.department.length >= 2 ? "" : "Department must be at least 2 characters.") && ok;
    if (!ok) return;
    SB.$("#profile-error").textContent = "";
    await SB.withLoading(SB.$("#save-profile"), async () => {
      try {
        const data = await SB.api("/students/" + user.id, { method: "PUT", body });
        user = Object.assign(user, data.user);
        SB.currentUser = user;
        renderSummary();
        SB.toast("Profile updated.");
      } catch (err) {
        SB.$("#profile-error").textContent = err.message;
      }
    });
  };

  function field(id, msg) {
    SB.$("#" + id).classList.toggle("invalid", !!msg);
    SB.$('[data-for="' + id + '"]').textContent = msg;
    return !msg;
  }

  function fillForm() {
    SB.$("#p-name").value = user.name;
    SB.$("#p-email").value = user.email;
    SB.$("#p-dept").value = user.department;
    SB.$("#p-year").value = String(user.academicYear);
    SB.$("#p-bio").value = user.bio || "";
    SB.$("#bio-count").textContent = (user.bio || "").length + " / 280";
  }

  function renderAll() {
    renderSummary();
    renderSkillPanel("TEACH");
    renderSkillPanel("LEARN");
  }

  function renderSummary() {
    SB.$("#profile-summary").innerHTML = '<div class="row" style="gap:16px">' + SB.avatar(user, "xl") + '<div class="grow"><h2 style="font-size:1.35rem;margin-bottom:2px">' + SB.esc(user.name) +
      '</h2><div class="muted">' + SB.esc(user.department) + " · " + SB.yearLabel(user.academicYear) + '</div><div style="margin-top:6px">' + SB.rating(user.averageRating, user.ratingCount) + "</div></div></div>" +
      '<div class="row" style="gap:10px;margin-top:18px"><div class="card" style="flex:1;padding:14px;text-align:center"><div class="stat-value" style="font-family:var(--font-num);font-size:1.5rem;font-weight:800;color:var(--navy)">' +
      user.teachSkills.length + '</div><div class="small muted">can teach</div></div><div class="card" style="flex:1;padding:14px;text-align:center"><div style="font-family:var(--font-num);font-size:1.5rem;font-weight:800;color:var(--navy)">' +
      user.learnSkills.length + '</div><div class="small muted">want to learn</div></div></div>';
  }

  function renderSkillPanel(type) {
    const teach = type === "TEACH";
    const list = teach ? user.teachSkills : user.learnSkills;
    const panel = SB.$(teach ? "#teach-panel" : "#learn-panel");
    const prefix = teach ? "t" : "l";
    panel.innerHTML =
      '<div class="card-head"><div class="card-title"><span class="icon-wrap ' + (teach ? "mint" : "") + '">' + icon(teach ? "award" : "target") + "</span><div><h3>" +
      (teach ? "Skills I Can Teach" : "Skills I Want to Learn") + '</h3><div class="small muted">' + (teach ? "Your proficiency helps learners choose." : "Choose your current level for each goal.") + "</div></div></div>" +
      '<span class="chip outline">' + list.length + " / 15</span></div>" +
      '<div class="chips" style="margin-bottom:18px">' + (list.length ? list.map((s) =>
        SB.chip(s, teach ? "teach" : "learn", '<button class="x" data-remove="' + s.id + '" data-name="' + SB.esc(s.name) + '" aria-label="Remove ' + SB.esc(s.name) + '">' + icon("x", "sm") + "</button>")).join("")
        : '<span class="muted small">' + (teach ? "No skills yet. What could you help a classmate with?" : "No learning goals yet. What would you like to learn?") + "</span>") + "</div>" +
      '<form class="form-grid skill-form" data-type="' + type + '" novalidate>' +
      '<div class="field"><label for="' + prefix + '-name">Skill</label><input class="input" id="' + prefix + '-name" list="skill-suggestions" maxlength="40" placeholder="e.g. Python"></div>' +
      '<div class="field"><label for="' + prefix + '-cat">Category</label><select class="select" id="' + prefix + '-cat">' + meta.categories.map((c) => '<option value="' + c.value + '">' + SB.esc(c.label) + "</option>").join("") + "</select></div>" +
      '<div class="field"><label for="' + prefix + '-lvl">' + (teach ? "Proficiency" : "Current level") + '</label><select class="select" id="' + prefix + '-lvl">' + meta.levels.map((l) => '<option value="' + l.value + '"' + (teach && l.value === "INTERMEDIATE" ? " selected" : "") + ">" + SB.esc(l.label) + "</option>").join("") + "</select></div>" +
      '<button class="btn btn-primary" type="submit" aria-label="Add skill">' + icon("plus") + '<span class="show-mobile">Add skill</span></button>' +
      '<div class="field-error full" data-error></div></form>';

    if (!SB.$("#skill-suggestions")) {
      const dl = document.createElement("datalist");
      dl.id = "skill-suggestions";
      dl.innerHTML = catalog.map((s) => '<option value="' + SB.esc(s.name) + '">').join("");
      document.body.appendChild(dl);
    }
    const form = SB.$("form", panel);
    const nameInput = SB.$("#" + prefix + "-name", panel);
    nameInput.addEventListener("change", () => {      // pre-select the category of a known skill
      const known = catalog.find((s) => s.name.toLowerCase() === nameInput.value.trim().toLowerCase());
      if (known) SB.$("#" + prefix + "-cat", panel).value = known.category;
    });
    form.onsubmit = async (e) => {
      e.preventDefault();
      const errBox = SB.$("[data-error]", form);
      const name = nameInput.value.trim();
      if (name.length < 2) { errBox.textContent = "Skill name must be at least 2 characters."; return; }
      if (list.some((s) => s.name.toLowerCase() === name.toLowerCase())) { errBox.textContent = "'" + name + "' is already in this list."; return; }
      errBox.textContent = "";
      const btn = SB.$("button[type=submit]", form);
      await SB.withLoading(btn, async () => {
        try {
          const data = await SB.api("/skills", { method: "POST", body: { name, category: SB.$("#" + prefix + "-cat", panel).value, proficiency: SB.$("#" + prefix + "-lvl", panel).value, type } });
          user = Object.assign(user, data.user);
          SB.currentUser = user;
          SB.toast("Added " + data.skill.name + ".");
          renderAll();
          SB.$("#" + prefix + "-name").focus();
        } catch (err) { errBox.textContent = err.message; }
      });
    };
    SB.$$("[data-remove]", panel).forEach((b) => b.onclick = async () => {
      if (!(await SB.confirm("Remove " + b.dataset.name + "?", "It will no longer be used for matching.", "Remove", true))) return;
      try {
        const data = await SB.api("/skills/" + b.dataset.remove, { method: "DELETE" });
        user = Object.assign(user, data.user);
        SB.currentUser = user;
        SB.toast(data.message);
        renderAll();
      } catch (err) { SB.toast(err.message, "error"); }
    });
  }

  async function loadFeedback() {
    const box = SB.$("#my-feedback");
    try {
      const d = await SB.api("/feedback/" + user.id);
      box.innerHTML = d.feedback.length ? '<div style="margin-bottom:10px">' + SB.rating(d.averageRating, d.ratingCount) + "</div>" + d.feedback.map((f) =>
        '<div class="row" style="align-items:flex-start;padding:12px 0;border-top:1px solid var(--border)">' + SB.avatar(f.reviewer, "sm") +
        '<div class="grow"><div class="row between"><b style="color:var(--navy);font-size:.9rem">' + SB.esc(f.reviewer.name) + '</b><span class="rating">' + icon("star") + f.rating + "/5</span></div>" +
        '<div class="small muted">' + SB.esc(f.comment || "No written feedback.") + "</div></div></div>").join("")
        : '<p class="muted small" style="margin:0">Complete an exchange to receive your first rating.</p>';
    } catch (e) {
      box.innerHTML = '<p class="muted small">' + SB.esc(e.message) + "</p>";
    }
  }
});
