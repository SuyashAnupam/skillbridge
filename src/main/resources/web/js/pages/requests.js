/* Requests and exchanges: GET /api/requests, GET /api/exchanges and the PUT actions on each. */
SB.run(async function () {
  await SB.initShell({ active: "requests", auth: "required" });
  let tab = ["received", "sent", "exchanges"].includes(location.hash.slice(1)) ? location.hash.slice(1) : "received";
  let requests = { received: [], sent: [] };
  let exchanges = [];

  SB.$$("#req-tabs .tab").forEach((t) => t.onclick = () => { tab = t.dataset.tab; history.replaceState(null, "", "#" + tab); render(); });
  window.addEventListener("hashchange", () => { const h = location.hash.slice(1); if (h && h !== tab) { tab = h; render(); } });
  await load();

  async function load() {
    try {
      const [r, e] = await Promise.all([SB.api("/requests"), SB.api("/exchanges")]);
      requests = r;
      exchanges = e.exchanges;
    } catch (err) {
      SB.$("#panel").innerHTML = '<div class="card">' + SB.errorState(err.message, load) + "</div>";
      return;
    }
    SB.$("#c-received").textContent = requests.received.filter((x) => x.status === "PENDING").length || requests.received.length;
    SB.$("#c-sent").textContent = requests.sent.length;
    SB.$("#c-exchanges").textContent = exchanges.length;
    render();
    SB.refreshUnread();
  }

  function render() {
    SB.$$("#req-tabs .tab").forEach((t) => t.classList.toggle("active", t.dataset.tab === tab));
    const panel = SB.$("#panel");
    if (tab === "exchanges") {
      panel.innerHTML = exchanges.length ? exchanges.map(exchangeCard).join("")
        : '<div class="card">' + SB.empty("handshake", "No exchanges yet", "Exchanges start when a learning request is accepted.", '<a href="/matches" class="btn btn-primary btn-sm">Find a match</a>') + "</div>";
    } else {
      const list = requests[tab];
      panel.innerHTML = list.length ? list.map((r) => requestCard(r, tab)).join("")
        : '<div class="card">' + (tab === "received"
          ? SB.empty("inbox", "No requests received yet", "When another student wants to learn from you, their request appears here.", '<a href="/profile" class="btn btn-ghost btn-sm">Add skills you can teach</a>')
          : SB.empty("send", "You haven't sent any requests", "Find a student who teaches what you want to learn and send a request.", '<a href="/discover" class="btn btn-primary btn-sm">Discover skills</a>')) + "</div>";
    }
    bindActions(panel);
    SB.animate(panel);
  }

  function requestCard(r, kind) {
    const other = kind === "received" ? r.sender : r.receiver;
    const headline = kind === "received"
      ? "<b>" + SB.esc(other.name) + "</b> wants to learn <b>" + SB.esc(r.requestedSkill) + "</b> from you"
      : "You asked <b>" + SB.esc(other.name) + "</b> to teach you <b>" + SB.esc(r.requestedSkill) + "</b>";
    const offer = r.offeredSkill
      ? '<span class="chip teach">' + icon("arrowLeftRight", "sm") + (kind === "received" ? "Offers to teach you " : "You offered ") + SB.esc(r.offeredSkill) + "</span>"
      : '<span class="chip outline">One-way request</span>';
    let actions = "";
    if (r.canRespond) {
      actions = '<div class="request-actions"><button class="btn btn-primary btn-sm" data-act="accept" data-id="' + r.id + '">' + icon("check", "sm") + "Accept</button>" +
        '<button class="btn btn-danger btn-sm" data-act="reject" data-id="' + r.id + '">' + icon("x", "sm") + "Decline</button>" +
        '<button class="btn btn-ghost btn-sm" data-view="' + other.id + '">View profile</button></div>';
    } else if (r.canCancel) {
      actions = '<div class="request-actions"><button class="btn btn-ghost btn-sm" data-act="cancel" data-id="' + r.id + '">Cancel request</button>' +
        '<button class="btn btn-ghost btn-sm" data-view="' + other.id + '">View profile</button></div>';
    } else if (r.status === "ACCEPTED") {
      actions = '<div class="request-actions"><a class="btn btn-soft btn-sm" href="#exchanges">' + icon("handshake", "sm") + "Go to exchange</a></div>";
    }
    return '<article class="card request-card reveal in">' + SB.avatar(other) + '<div class="grow">' +
      '<div class="row between wrap" style="gap:8px"><div>' + headline + "</div>" + SB.statusBadge(r.status) + "</div>" +
      '<div class="row wrap small muted" style="margin-top:6px;gap:10px">' + offer + "<span>" + SB.esc(other.department || "") + "</span><span>· " + SB.timeAgo(r.updatedAt) + "</span></div>" +
      (r.message ? '<p class="quote">“' + SB.esc(r.message) + "”</p>" : "") + actions + "</div></article>";
  }

  function exchangeCard(e) {
    const done = e.status === "COMPLETED";
    let actions;
    if (!done) {
      actions = '<button class="btn btn-ghost btn-sm" data-ex="progress" data-id="' + e.id + '"' + (e.completedSessions >= e.plannedSessions ? " disabled" : "") + ">" + icon("plus", "sm") + "Record session</button>" +
        '<button class="btn btn-primary btn-sm" data-ex="complete" data-id="' + e.id + '">' + icon("check", "sm") + "Mark completed</button>";
    } else if (!e.feedbackGiven) {
      actions = '<button class="btn btn-lavender btn-sm" data-ex="feedback" data-id="' + e.id + '" data-name="' + SB.esc(e.partner.name) + '">' + icon("star", "sm") + "Leave feedback</button>";
    } else {
      actions = '<span class="chip teach">' + icon("check", "sm") + "Feedback submitted</span>";
    }
    return '<article class="card reveal in"><div class="row between wrap" style="gap:12px"><div class="person">' + SB.avatar(e.partner) +
      '<div><div class="person-name">' + SB.esc(e.partner.name) + '</div><div class="person-meta">' + icon("mail", "sm").replace('class="icon sm"', 'class="icon sm" style="display:inline;vertical-align:-3px"') +
      ' <a href="mailto:' + SB.esc(e.partner.email) + '">' + SB.esc(e.partner.email || "") + "</a></div></div></div>" + SB.statusBadge(e.status) + "</div>" +
      '<div class="match-dirs"><div class="match-dir"><h4>You learn</h4><span class="chip match">' + SB.esc(e.youLearn || "Nothing (one-way)") + "</span></div>" +
      '<div class="match-dir"><h4>You teach</h4><span class="chip teach">' + SB.esc(e.youTeach || "Nothing (one-way)") + "</span></div></div>" +
      '<div class="row between small" style="margin-bottom:6px"><b style="color:var(--navy)">Progress</b><span class="muted">' + e.completedSessions + " of " + e.plannedSessions + " sessions · " + e.progressPercent + "%</span></div>" +
      SB.progress(e.progressPercent) +
      (e.lastNote ? '<p class="quote">Last session: ' + SB.esc(e.lastNote) + "</p>" : "") +
      '<div class="row wrap between" style="margin-top:14px"><span class="small muted">' + (done ? "Completed " + SB.timeAgo(e.completedAt) : "Started " + SB.timeAgo(e.createdAt)) + "</span>" +
      '<div class="row wrap" style="gap:8px">' + actions + "</div></div></article>";
  }

  function bindActions(root) {
    SB.bindStudentActions(root, load);
    SB.$$("[data-act]", root).forEach((b) => b.onclick = async () => {
      const act = b.dataset.act;
      if (act === "reject" && !(await SB.confirm("Decline this request?", "The student will be notified that you declined.", "Decline", true))) return;
      if (act === "cancel" && !(await SB.confirm("Cancel this request?", "The other student will no longer see it as pending.", "Cancel request", true))) return;
      await SB.withLoading(b, async () => {
        try {
          await SB.api("/requests/" + b.dataset.id + "/" + act, { method: "PUT" });
          SB.toast(act === "accept" ? "Request accepted. Your exchange has started!" : act === "reject" ? "Request declined." : "Request cancelled.");
          if (act === "accept") { tab = "exchanges"; history.replaceState(null, "", "#exchanges"); }
          await load();
        } catch (e) { SB.toast(e.message, "error"); }
      });
    });
    SB.$$("[data-ex]", root).forEach((b) => b.onclick = () => {
      const id = b.dataset.id;
      if (b.dataset.ex === "progress") recordSession(id);
      if (b.dataset.ex === "complete") completeExchange(id, b);
      if (b.dataset.ex === "feedback") leaveFeedback(id, b.dataset.name);
    });
  }

  function recordSession(id) {
    SB.modal({
      title: "Record a session",
      body: '<div class="field"><label for="note">What did you cover? <span class="muted">(optional)</span></label><textarea class="textarea" id="note" maxlength="200" placeholder="e.g. Covered loops and functions"></textarea></div><div class="field-error" id="note-err" style="margin-top:8px"></div>',
      footer: '<button class="btn btn-ghost" data-close>Cancel</button><button class="btn btn-primary" id="save-note">Save session</button>',
      onMount(root, close) {
        const btn = SB.$("#save-note", root);
        btn.onclick = () => SB.withLoading(btn, async () => {
          try {
            await SB.api("/exchanges/" + id + "/progress", { method: "PUT", body: { note: SB.$("#note", root).value } });
            close();
            SB.toast("Session recorded.");
            await load();
          } catch (e) { SB.$("#note-err", root).textContent = e.message; }
        });
      }
    });
  }

  async function completeExchange(id, button) {
    if (!(await SB.confirm("Mark this exchange as completed?", "All planned sessions will be marked done and both of you can leave feedback.", "Mark completed"))) return;
    await SB.withLoading(button, async () => {
      try {
        await SB.api("/exchanges/" + id + "/complete", { method: "PUT" });
        SB.toast("Exchange completed. Don't forget to leave feedback!");
        await load();
      } catch (e) { SB.toast(e.message, "error"); }
    });
  }

  function leaveFeedback(id, name) {
    let rating = 0;
    SB.modal({
      title: "Rate your exchange with " + SB.firstName(name),
      body: '<p class="muted small">Your rating is added to their profile average.</p><div class="stars" id="stars">' +
        [1, 2, 3, 4, 5].map((n) => '<button class="star-btn" type="button" data-star="' + n + '" aria-label="' + n + ' star">' + icon("star") + "</button>").join("") + "</div>" +
        '<div class="field" style="margin-top:16px"><label for="fb">Written feedback <span class="muted">(optional)</span></label><textarea class="textarea" id="fb" maxlength="500" placeholder="What went well? What could be better?"></textarea></div>' +
        '<div class="field-error" id="fb-err" style="margin-top:8px"></div>',
      footer: '<button class="btn btn-ghost" data-close>Cancel</button><button class="btn btn-primary" id="send-fb">Submit feedback</button>',
      onMount(root, close) {
        SB.$$("[data-star]", root).forEach((s) => s.onclick = () => {
          rating = Number(s.dataset.star);
          SB.$$("[data-star]", root).forEach((x) => x.classList.toggle("on", Number(x.dataset.star) <= rating));
        });
        const btn = SB.$("#send-fb", root);
        btn.onclick = () => {
          if (!rating) { SB.$("#fb-err", root).textContent = "Please choose a rating from 1 to 5 stars."; return; }
          SB.withLoading(btn, async () => {
            try {
              await SB.api("/feedback", { method: "POST", body: { exchangeId: Number(id), rating, comment: SB.$("#fb", root).value } });
              close();
              SB.toast("Thanks! Your feedback was submitted.");
              await load();
            } catch (e) { SB.$("#fb-err", root).textContent = e.message; }
          });
        };
      }
    });
  }
});
