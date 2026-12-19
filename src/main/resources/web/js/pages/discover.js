/* Skill discovery. Search and filters run on the server: GET /api/students?q=&category=&level= */
SB.run(async function () {
  const user = await SB.initShell({ active: "discover", auth: "optional" });

  const state = { q: SB.qs("q") || "", category: SB.qs("category") || "", level: "" };
  const search = SB.$("#search");
  search.value = state.q;

  if (!user) {
    SB.$("#login-hint").innerHTML = '<a href="/login?next=/discover">Log in</a> to see your match score and send requests.';
  }

  // categories and levels come from the Java enums (GET /api/skills/meta)
  try {
    const meta = await SB.api("/skills/meta");
    SB.$("#categories").innerHTML = '<button class="filter-chip" data-cat="">' + icon("grid", "sm") + "All categories</button>" +
      meta.categories.map((c) => '<button class="filter-chip" data-cat="' + c.value + '">' + icon(CATEGORY_ICONS[c.value] || "book", "sm") + SB.esc(c.label) + "</button>").join("");
    SB.$("#level").insertAdjacentHTML("beforeend", meta.levels.map((l) => '<option value="' + l.value + '">' + SB.esc(l.label) + " or above</option>").join(""));
    SB.$$("#categories .filter-chip").forEach((b) => b.onclick = () => { state.category = b.dataset.cat; load(); });
  } catch (e) {
    SB.toast(e.message, "error");
  }

  let timer;
  search.oninput = () => { clearTimeout(timer); timer = setTimeout(() => { state.q = search.value.trim(); load(); }, 250); };
  SB.$("#level").onchange = (e) => { state.level = e.target.value; load(); };
  SB.$("#clear-filters").onclick = () => {
    state.q = ""; state.category = ""; state.level = "";
    search.value = ""; SB.$("#level").value = "";
    load();
  };

  loadPopular();
  await load();

  async function load() {
    SB.$$("#categories .filter-chip").forEach((b) => b.classList.toggle("active", b.dataset.cat === state.category));
    const params = new URLSearchParams();
    if (state.q) params.set("q", state.q);
    if (state.category) params.set("category", state.category);
    if (state.level) params.set("level", state.level);
    history.replaceState(null, "", "/discover" + (state.q || state.category ? "?" + new URLSearchParams({ ...(state.q && { q: state.q }), ...(state.category && { category: state.category }) }) : ""));

    const box = SB.$("#results");
    box.innerHTML = SB.skeletonCards(3, 280);
    try {
      const data = await SB.api("/students?" + params.toString());
      SB.$("#result-count").textContent = data.count + " student" + (data.count === 1 ? "" : "s") + " found";
      if (!data.students.length) {
        box.innerHTML = '<div style="grid-column:1/-1" class="card">' +
          SB.empty("search", "No students match these filters", "Try a different skill name, another category, or a lower proficiency level.",
            '<button class="btn btn-ghost btn-sm" onclick="document.getElementById(\'clear-filters\').click()">Clear filters</button>') + "</div>";
        return;
      }
      box.innerHTML = data.students.map((s) => SB.studentCard(s, { highlight: state.q, hideRequest: !user })).join("");
      SB.bindStudentActions(box, load);
      SB.setupReveal();
    } catch (e) {
      SB.$("#result-count").textContent = "";
      box.innerHTML = '<div style="grid-column:1/-1" class="card">' + SB.errorState(e.message, load) + "</div>";
    }
  }

  async function loadPopular() {
    try {
      const data = await SB.api("/skills");
      SB.$("#popular").innerHTML = data.skills.slice(0, 24).map((s) =>
        '<button class="filter-chip" data-skill="' + SB.esc(s.name) + '" title="' + s.teacherCount + " teach · " + s.learnerCount + ' want to learn">' +
        SB.esc(s.name) + ' <span class="muted" style="font-weight:500">' + s.teacherCount + "/" + s.learnerCount + "</span></button>").join("");
      SB.$$("#popular [data-skill]").forEach((b) => b.onclick = () => {
        search.value = b.dataset.skill; state.q = b.dataset.skill; load();
        window.scrollTo({ top: 0, behavior: "smooth" });
      });
    } catch (e) {
      SB.$("#popular").innerHTML = '<span class="muted small">' + SB.esc(e.message) + "</span>";
    }
  }
});
