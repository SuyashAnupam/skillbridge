/* Smart matches. Scores, categories and explanations are produced by MatchEngine.java (GET /api/matches). */
SB.run(async function () {
  await SB.initShell({ active: "matches", auth: "required" });
  let category = "";

  SB.$$("#match-tabs .tab").forEach((t) => t.onclick = () => {
    category = t.dataset.cat;
    SB.$$("#match-tabs .tab").forEach((x) => x.classList.toggle("active", x === t));
    load();
  });
  SB.$("#how-btn").onclick = explainAlgorithm;
  await load();

  async function load() {
    const box = SB.$("#matches");
    box.innerHTML = SB.skeletonCards(3, 170);
    let data;
    try {
      data = await SB.api("/matches" + (category ? "?category=" + category : ""));
    } catch (e) {
      box.innerHTML = '<div class="card">' + SB.errorState(e.message, load) + "</div>";
      return;
    }
    SB.$("#c-all").textContent = data.total;
    SB.$("#c-rec").textContent = data.reciprocal;
    SB.$("#c-par").textContent = data.partial;

    if (!data.myTeachCount || !data.myLearnCount) {
      const missing = !data.myTeachCount && !data.myLearnCount ? "skills you can teach and skills you want to learn"
        : !data.myTeachCount ? "skills you can teach" : "skills you want to learn";
      box.insertAdjacentHTML("afterbegin", "");
      if (!data.matches.length) {
        box.innerHTML = '<div class="card">' + SB.empty("target", "Tell us about your skills first", "Add " + missing + " so the matching engine has something to compare.",
          '<a href="/profile" class="btn btn-primary">Add skills</a>') + "</div>";
        return;
      }
    }
    if (!data.matches.length) {
      box.innerHTML = '<div class="card">' + SB.empty("sparkles", category ? "No " + category.toLowerCase() + " matches yet" : "No matches yet",
        "Nobody currently teaches what you want to learn or wants what you teach. Try adding more skills, or check back as more students join.",
        '<a href="/profile" class="btn btn-ghost btn-sm">Edit my skills</a>') + "</div>";
      return;
    }
    box.innerHTML = data.matches.map(card).join("");
    SB.bindStudentActions(box, load);
    SB.animate(box);
    SB.setupReveal();
  }

  function card(m) {
    const s = m.student;
    return '<article class="card hover match-card reveal">' +
      '<div class="center">' + SB.ring(m.score, "lg") + '<div class="small muted" style="margin-top:6px">compatibility</div></div>' +
      '<div><div class="row between wrap" style="gap:10px"><div class="person">' + SB.avatar(s) +
      '<div><div class="person-name">' + SB.esc(s.name) + '</div><div class="person-meta">' + SB.esc(s.department) + " · " + SB.yearLabel(s.academicYear) + "</div></div></div>" +
      '<div class="row" style="gap:8px"><span class="badge ' + m.category.toLowerCase() + '">' + SB.esc(m.categoryLabel) + "</span>" + SB.rating(s.averageRating, s.ratingCount) + "</div></div>" +
      '<div class="match-dirs">' +
      '<div class="match-dir"><h4>' + SB.esc(SB.firstName(s.name)) + " can teach you <b>" + m.coverageForMe + "%</b></h4>" + SB.progress(m.coverageForMe, true) +
      '<div style="margin-top:10px">' + SB.chips(m.theyCanTeachMe, "match", "None of your learning goals") + "</div></div>" +
      '<div class="match-dir"><h4>You can teach ' + SB.esc(SB.firstName(s.name)) + " <b>" + m.coverageForThem + "%</b></h4>" + SB.progress(m.coverageForThem, true) +
      '<div style="margin-top:10px">' + SB.chips(m.iCanTeachThem, "teach", "None of their learning goals") + "</div></div></div>" +
      '<div class="explain">' + icon("lightbulb") + "<div>" + SB.esc(m.explanation) + "</div></div>" +
      '<div class="row wrap" style="margin-top:14px;gap:16px"><div class="grow small muted">Teaches: ' +
      (s.teachSkills.map((k) => SB.esc(k.name)).join(", ") || "nothing yet") + " · Wants: " + (s.learnSkills.map((k) => SB.esc(k.name)).join(", ") || "nothing yet") + "</div>" +
      '<button class="btn btn-ghost btn-sm" data-view="' + s.id + '">View details</button><button class="btn btn-primary btn-sm" data-request="' + s.id + '">' + icon("send", "sm") + "Send request</button></div></div></article>";
  }

  function explainAlgorithm() {
    SB.modal({
      title: "How match scores are calculated",
      body:
        '<p>For you (A) and another student (B), the Java <span class="code-inline">MatchEngine</span> compares skill names (ignoring case and extra spaces):</p>' +
        '<pre class="code"><code>coverage(A) = your goals that B teaches  ÷ your total learning goals\ncoverage(B) = B\'s goals that you teach  ÷ B\'s total learning goals\nscore       = (coverage(A) + coverage(B)) ÷ 2 × 100</code></pre>' +
        '<ul class="small"><li><b>Reciprocal</b>: both coverages are above zero, so you can swap skills.</li><li><b>Partial</b>: only one direction works.</li><li><b>No match</b>: neither direction works; these students are not recommended.</li>' +
        "<li>If someone has no learning goals, their coverage is 0 (no division by zero).</li><li>Results are sorted by score, then reciprocal before partial, then by name.</li></ul>" +
        '<p class="small muted" style="margin:0">This is a transparent rule-based algorithm, not AI or machine learning.</p>',
      footer: '<button class="btn btn-primary" data-close>Got it</button>'
    });
  }
});
