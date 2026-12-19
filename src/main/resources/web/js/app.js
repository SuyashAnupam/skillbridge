/*
 * SkillBridge shared frontend code: API client, page shell (navigation, footer,
 * notifications), toasts, modals and small rendering helpers.
 * Every page loads this file; all data comes from the Java backend via fetch().
 */
(function () {
  const SB = {};
  window.SB = SB;

  // ------------------------------------------------------------------ API client
  SB.api = async function (path, options) {
    const opts = options || {};
    const init = { method: opts.method || "GET", credentials: "same-origin", headers: {} };
    if (opts.body !== undefined) {
      init.headers["Content-Type"] = "application/json";
      init.body = JSON.stringify(opts.body);
    }
    let res;
    try {
      res = await fetch("/api" + path, init);
    } catch (networkError) {
      const err = new Error("Cannot reach the SkillBridge server. Is it running?");
      err.status = 0;
      throw err;
    }
    let data = null;
    try { data = await res.json(); } catch (e) { /* empty body */ }
    if (!res.ok) {
      const err = new Error((data && data.error) || ("Request failed (" + res.status + ")"));
      err.status = res.status;
      throw err;
    }
    return data;
  };

  /** Returns {user, unreadNotifications} when logged in, or null for guests (GET /api/auth/session never answers 401). */
  SB.getUser = async function () {
    const data = await SB.api("/auth/session");
    return data.authenticated ? data : null;
  };

  // ------------------------------------------------------------------ helpers
  SB.esc = function (value) {
    return String(value == null ? "" : value)
      .replace(/&/g, "&amp;").replace(/</g, "&lt;").replace(/>/g, "&gt;")
      .replace(/"/g, "&quot;").replace(/'/g, "&#39;");
  };
  SB.$ = (sel, root) => (root || document).querySelector(sel);
  SB.$$ = (sel, root) => Array.from((root || document).querySelectorAll(sel));
  SB.firstName = (name) => String(name || "").split(" ")[0];
  SB.qs = (key) => new URLSearchParams(location.search).get(key);
  /** Use in page scripts: ignores the intentional "redirecting" error thrown by initShell. */
  SB.run = function (fn) {
    fn().catch((e) => { if (e && e.message !== "redirecting") console.warn(e); });
  };

  SB.timeAgo = function (ms) {
    if (!ms) return "";
    const s = Math.max(1, Math.floor((Date.now() - ms) / 1000));
    if (s < 60) return "just now";
    const m = Math.floor(s / 60); if (m < 60) return m + "m ago";
    const h = Math.floor(m / 60); if (h < 24) return h + "h ago";
    const d = Math.floor(h / 24); if (d < 30) return d + "d ago";
    return new Date(ms).toLocaleDateString(undefined, { day: "numeric", month: "short", year: "numeric" });
  };

  const AVATAR_GRADIENTS = [
    ["#17233F", "#4B5C99"], ["#7B68D9", "#A99AEF"], ["#2F9E74", "#77D6B1"], ["#C2577A", "#EE9AB3"],
    ["#2F6FC0", "#78A8EC"], ["#B87414", "#E9B65C"], ["#4A3AA8", "#8C7FE0"], ["#1F7F8C", "#6CC7CF"]
  ];
  SB.avatar = function (person, size) {
    const g = AVATAR_GRADIENTS[(person.id || 0) % AVATAR_GRADIENTS.length];
    return '<div class="avatar ' + (size || "") + '" style="background:linear-gradient(135deg,' + g[0] + "," + g[1] + ')">' +
      SB.esc(person.initials || "?") + "</div>";
  };

  SB.chip = function (skill, variant, extra) {
    const lvl = skill.proficiencyLabel ? ' <span class="lvl">· ' + SB.esc(skill.proficiencyLabel) + "</span>" : "";
    return '<span class="chip ' + (variant || "") + '">' + SB.esc(skill.name) + lvl + (extra || "") + "</span>";
  };
  SB.chips = function (skills, variant, emptyText) {
    if (!skills || !skills.length) return '<span class="muted small">' + SB.esc(emptyText || "None listed yet") + "</span>";
    return '<div class="chips">' + skills.map((s) => SB.chip(typeof s === "string" ? { name: s } : s, variant)).join("") + "</div>";
  };

  SB.rating = function (avg, count) {
    if (!count) return '<span class="muted small">No ratings yet</span>';
    return '<span class="rating">' + icon("star") + avg.toFixed(1) + ' <span class="muted small">(' + count + ")</span></span>";
  };

  SB.statusBadge = (status) => '<span class="badge ' + status.toLowerCase() + '">' + status + "</span>";

  SB.yearLabel = (y) => ["", "1st", "2nd", "3rd", "4th", "5th"][y] + " year";

  // progress ring (call SB.animate(root) after inserting it)
  SB.ring = function (percent, size, label) {
    const r = 27, c = 2 * Math.PI * r;
    return '<div class="ring ' + (size || "") + '"><svg viewBox="0 0 64 64">' +
      '<circle class="track" cx="32" cy="32" r="' + r + '"/>' +
      '<circle class="value" cx="32" cy="32" r="' + r + '" stroke-dasharray="' + c.toFixed(2) + '" stroke-dashoffset="' + c.toFixed(2) + '" data-target="' + (c * (1 - Math.min(100, Math.max(0, percent)) / 100)).toFixed(2) + '"/>' +
      '</svg><div class="ring-label">' + (label != null ? label : percent + "%") + "</div></div>";
  };

  SB.progress = (percent, thin) => '<div class="progress ' + (thin ? "thin" : "") + '"><span data-width="' + percent + '"></span></div>';

  /** Starts ring, progress-bar and counter animations inside root. */
  SB.animate = function (root) {
    requestAnimationFrame(() => requestAnimationFrame(() => {
      SB.$$(".ring .value[data-target]", root).forEach((c) => { c.style.strokeDashoffset = c.dataset.target; });
      SB.$$(".progress > span[data-width]", root).forEach((s) => { s.style.width = s.dataset.width + "%"; });
    }));
    SB.$$("[data-count]", root).forEach((el) => SB.countUp(el, Number(el.dataset.count), el.dataset.decimals ? 1 : 0));
  };

  SB.countUp = function (el, target, decimals) {
    const duration = 1100, start = performance.now();
    function frame(now) {
      const t = Math.min(1, (now - start) / duration);
      const eased = 1 - Math.pow(1 - t, 3);
      el.textContent = (target * eased).toFixed(decimals || 0);
      if (t < 1) requestAnimationFrame(frame);
    }
    requestAnimationFrame(frame);
  };

  SB.skeletonCards = (n, height) => Array.from({ length: n }, () =>
    '<div class="skeleton sk-card" style="height:' + (height || 180) + 'px"></div>').join("");

  SB.empty = function (iconName, title, text, actionHtml) {
    return '<div class="empty"><div class="icon-wrap">' + icon(iconName, "lg") + "</div><h3>" + SB.esc(title) + "</h3><p>" +
      SB.esc(text) + "</p>" + (actionHtml || "") + "</div>";
  };

  SB.errorState = function (message, retryFn) {
    const id = "retry-" + Math.random().toString(36).slice(2);
    setTimeout(() => { const b = document.getElementById(id); if (b && retryFn) b.onclick = retryFn; });
    return '<div class="error-box"><div class="icon-wrap" style="margin:0 auto 12px;background:var(--danger-soft);color:#C23A50">' + icon("alert", "lg") +
      '</div><h3>Something went wrong</h3><p class="muted">' + SB.esc(message) + '</p>' +
      (retryFn ? '<button class="btn btn-ghost btn-sm" id="' + id + '">' + icon("refresh", "sm") + " Try again</button>" : "") + "</div>";
  };

  /** Puts a spinner in a button while an async action runs. */
  SB.withLoading = async function (button, fn) {
    const original = button.innerHTML;
    button.disabled = true;
    button.innerHTML = '<span class="spinner"></span>';
    try { return await fn(); } finally { button.disabled = false; button.innerHTML = original; }
  };

  // ------------------------------------------------------------------ toasts
  SB.toast = function (message, type) {
    let box = document.getElementById("toasts");
    if (!box) { box = document.createElement("div"); box.id = "toasts"; box.className = "toasts"; document.body.appendChild(box); }
    const kind = type || "success";
    const el = document.createElement("div");
    el.className = "toast " + kind;
    el.setAttribute("role", "status");
    el.innerHTML = icon(kind === "error" ? "alert" : kind === "info" ? "info" : "check") + "<div>" + SB.esc(message) + "</div>";
    box.appendChild(el);
    setTimeout(() => { el.classList.add("out"); setTimeout(() => el.remove(), 260); }, kind === "error" ? 5200 : 3400);
  };

  // ------------------------------------------------------------------ modal
  SB.modal = function (opts) {
    const backdrop = document.createElement("div");
    backdrop.className = "modal-backdrop";
    backdrop.innerHTML = '<div class="modal ' + (opts.wide ? "wide" : "") + '" role="dialog" aria-modal="true">' +
      '<div class="modal-head"><h3>' + SB.esc(opts.title || "") + '</h3><button class="btn btn-ghost btn-icon" data-close aria-label="Close">' + icon("x") + "</button></div>" +
      '<div class="modal-body">' + (opts.body || "") + "</div>" +
      (opts.footer ? '<div class="modal-foot">' + opts.footer + "</div>" : "") + "</div>";
    document.body.appendChild(backdrop);
    document.body.style.overflow = "hidden";
    function close() {
      backdrop.remove();
      if (!SB.$(".modal-backdrop")) document.body.style.overflow = "";
      document.removeEventListener("keydown", onKey);
    }
    function onKey(e) { if (e.key === "Escape") close(); }
    document.addEventListener("keydown", onKey);
    backdrop.addEventListener("click", (e) => { if (e.target === backdrop || e.target.closest("[data-close]")) close(); });
    const root = SB.$(".modal", backdrop);
    if (opts.onMount) opts.onMount(root, close);
    return { root, close };
  };

  SB.confirm = function (title, text, confirmLabel, danger) {
    return new Promise((resolve) => {
      let answered = false;
      const m = SB.modal({
        title,
        body: '<p class="muted" style="margin:0">' + SB.esc(text) + "</p>",
        footer: '<button class="btn btn-ghost" data-close>Cancel</button><button class="btn ' + (danger ? "btn-danger" : "btn-primary") + '" data-ok>' + SB.esc(confirmLabel || "Confirm") + "</button>",
        onMount(root, close) {
          SB.$("[data-ok]", root).onclick = () => { answered = true; close(); resolve(true); };
        }
      });
      const observer = new MutationObserver(() => { if (!document.body.contains(m.root)) { observer.disconnect(); if (!answered) resolve(false); } });
      observer.observe(document.body, { childList: true });
    });
  };

  // ------------------------------------------------------------------ shell
  const LOGO = '<span class="brand-mark"><svg viewBox="0 0 24 24" fill="none" stroke-linecap="round" stroke-linejoin="round"><path d="M3 17h18" stroke="#fff" stroke-width="2"/><path d="M5 17v-4M19 17v-4" stroke="#fff" stroke-width="2"/><path d="M3 12.5c3.5 0 5-5 9-5s5.5 5 9 5" stroke="#77D6B1" stroke-width="2.2"/><path d="M12 17V9.5" stroke="#A99AEF" stroke-width="2"/></svg></span>SkillBridge';

  const APP_LINKS = [
    ["dashboard", "/dashboard", "grid", "Dashboard"],
    ["discover", "/discover", "compass", "Discover"],
    ["matches", "/matches", "sparkles", "Matches"],
    ["requests", "/requests", "inbox", "Requests"],
    ["profile", "/profile", "user", "Profile"]
  ];
  const PUBLIC_LINKS = [
    ["home", "/", "home", "Home"],
    ["how", "/#how-it-works", "layers", "How It Works"],
    ["discover", "/discover", "compass", "Explore Skills"],
    ["about", "/about", "info", "About"],
    ["docs", "/docs", "file", "Docs"]
  ];

  function injectSvgDefs() {
    if (document.getElementById("sb-defs")) return;
    const defs = document.createElement("div");
    defs.id = "sb-defs";
    defs.style.cssText = "position:absolute;width:0;height:0;overflow:hidden";
    defs.innerHTML = '<svg><defs><linearGradient id="ringGrad" x1="0" y1="0" x2="1" y2="1"><stop offset="0%" stop-color="#A99AEF"/><stop offset="100%" stop-color="#77D6B1"/></linearGradient></defs></svg>';
    document.body.prepend(defs);
  }

  function renderNav(user, active) {
    const header = document.getElementById("nav");
    if (!header) return;
    const links = user ? APP_LINKS : PUBLIC_LINKS;
    const linkHtml = links.map((l) => '<a href="' + l[1] + '" class="' + (l[0] === active ? "active" : "") + '">' + icon(l[2], "sm") + l[3] + "</a>").join("");
    let actions;
    if (user) {
      actions =
        '<div class="bell" style="position:relative"><button class="btn btn-ghost btn-icon" id="bell-btn" aria-label="Notifications">' + icon("bell") +
        '<span class="badge-dot hidden" id="bell-count"></span></button></div>' +
        '<div style="position:relative"><button class="user-menu-btn" id="user-btn" aria-label="Account menu">' + SB.avatar(user, "sm") + icon("chevronDown", "sm") + "</button></div>";
    } else {
      actions = '<a href="/login" class="btn btn-ghost btn-sm hide-sm">Log in</a><a href="/register" class="btn btn-primary btn-sm">Get started</a>';
    }
    header.className = "nav";
    header.innerHTML = '<div class="container nav-inner"><a href="' + (user ? "/dashboard" : "/") + '" class="brand">' + LOGO + "</a>" +
      '<nav class="nav-links" id="nav-links">' + linkHtml + (user ? "" : '<a href="/login" class="show-sm">' + icon("user", "sm") + "Log in</a>") + "</nav>" +
      '<div class="nav-actions">' + actions + '<button class="nav-toggle" id="nav-toggle" aria-label="Menu">' + icon("menu") + "</button></div></div>";

    SB.$("#nav-toggle").onclick = () => SB.$("#nav-links").classList.toggle("open");
    window.addEventListener("scroll", () => header.classList.toggle("scrolled", window.scrollY > 8), { passive: true });
    SB.$$(".show-sm", header).forEach((a) => { if (window.innerWidth > 920) a.style.display = "none"; });

    if (user) {
      SB.$("#bell-btn").onclick = (e) => { e.stopPropagation(); toggleNotifications(); };
      SB.$("#user-btn").onclick = (e) => { e.stopPropagation(); toggleUserMenu(user); };
      document.addEventListener("click", (e) => {
        if (!e.target.closest(".dropdown")) SB.$$(".dropdown").forEach((d) => d.remove());
      });
      setUnread(user.unreadNotifications || 0);
      setInterval(refreshUnread, 30000);
    }
  }

  function setUnread(n) {
    const el = SB.$("#bell-count");
    if (!el) return;
    el.textContent = n > 9 ? "9+" : n;
    el.classList.toggle("hidden", !n);
  }

  async function refreshUnread() {
    try { const d = await SB.api("/notifications"); setUnread(d.unreadCount); } catch (e) { /* ignore background errors */ }
  }
  SB.refreshUnread = refreshUnread;

  const NOTIF_ICONS = {
    WELCOME: "sparkles", REQUEST_RECEIVED: "inbox", REQUEST_ACCEPTED: "check", REQUEST_REJECTED: "x",
    REQUEST_CANCELLED: "x", SESSION_RECORDED: "clock", EXCHANGE_COMPLETED: "award", FEEDBACK_RECEIVED: "star"
  };
  const NOTIF_LINKS = {
    REQUEST_RECEIVED: "/requests", REQUEST_ACCEPTED: "/requests#exchanges", REQUEST_REJECTED: "/requests#sent",
    REQUEST_CANCELLED: "/requests", SESSION_RECORDED: "/requests#exchanges", EXCHANGE_COMPLETED: "/requests#exchanges",
    FEEDBACK_RECEIVED: "/profile", WELCOME: "/profile"
  };

  async function toggleNotifications() {
    const existing = SB.$("#notif-dropdown");
    SB.$$(".dropdown").forEach((d) => d.remove());
    if (existing) return;
    const wrap = SB.$("#bell-btn").parentElement;
    const dd = document.createElement("div");
    dd.className = "dropdown";
    dd.id = "notif-dropdown";
    dd.innerHTML = '<div class="dropdown-head"><b style="color:var(--navy)">Notifications</b><button class="link-btn small" id="mark-all">Mark all read</button></div>' +
      '<div class="dropdown-list"><div style="padding:14px 16px">' + '<div class="skeleton sk-line"></div><div class="skeleton sk-line" style="width:70%"></div></div></div>';
    wrap.appendChild(dd);
    try {
      const data = await SB.api("/notifications");
      setUnread(data.unreadCount);
      const list = SB.$(".dropdown-list", dd);
      if (!data.notifications.length) {
        list.innerHTML = SB.empty("bell", "All caught up", "New requests and updates will show up here.");
      } else {
        list.innerHTML = data.notifications.map((n) =>
          '<div class="notif ' + (n.read ? "" : "unread") + '" data-id="' + n.id + '" data-type="' + n.type + '">' +
          '<div class="notif-icon">' + icon(NOTIF_ICONS[n.type] || "bell", "sm") + "</div><div>" +
          '<div class="notif-title">' + SB.esc(n.title) + '</div><div class="notif-msg">' + SB.esc(n.message) + '</div><div class="notif-time">' + SB.timeAgo(n.createdAt) + "</div></div></div>").join("");
        SB.$$(".notif", list).forEach((el) => el.onclick = async () => {
          try { await SB.api("/notifications/" + el.dataset.id + "/read", { method: "PUT" }); } catch (e) { /* still navigate */ }
          location.href = NOTIF_LINKS[el.dataset.type] || "/dashboard";
        });
      }
      SB.$("#mark-all", dd).onclick = async (e) => {
        e.stopPropagation();
        try {
          await SB.api("/notifications/read-all", { method: "PUT" });
          SB.$$(".notif.unread", dd).forEach((n) => n.classList.remove("unread"));
          setUnread(0);
        } catch (err) { SB.toast(err.message, "error"); }
      };
    } catch (e) {
      SB.$(".dropdown-list", dd).innerHTML = '<div style="padding:16px" class="muted small">' + SB.esc(e.message) + "</div>";
    }
  }

  function toggleUserMenu(user) {
    const existing = SB.$("#user-dropdown");
    SB.$$(".dropdown").forEach((d) => d.remove());
    if (existing) return;
    const wrap = SB.$("#user-btn").parentElement;
    const dd = document.createElement("div");
    dd.className = "dropdown";
    dd.id = "user-dropdown";
    dd.style.width = "250px";
    dd.innerHTML = '<div class="dropdown-head"><div class="person">' + SB.avatar(user, "sm") + '<div style="min-width:0"><div class="person-name" style="font-size:.9rem">' + SB.esc(user.name) +
      '</div><div class="person-meta">' + SB.esc(user.email) + "</div></div></div></div>" +
      '<a class="menu-item" href="/profile">' + icon("user", "sm") + "My profile</a>" +
      '<a class="menu-item" href="/about">' + icon("info", "sm") + "About SkillBridge</a>" +
      '<a class="menu-item" href="/docs">' + icon("file", "sm") + "Documentation</a>" +
      '<button class="menu-item" id="logout-btn" style="color:#C23A50">' + icon("logout", "sm") + "Log out</button>";
    wrap.appendChild(dd);
    SB.$("#logout-btn", dd).onclick = SB.logout;
  }

  SB.logout = async function () {
    try { await SB.api("/auth/logout", { method: "POST" }); } catch (e) { /* ignore */ }
    location.href = "/login?loggedOut=1";
  };

  function renderFooter() {
    const footer = document.getElementById("footer");
    if (!footer) return;
    const c = window.SITE_CONFIG || { contact: {} };
    footer.className = "footer";
    footer.innerHTML = '<div class="container"><div class="footer-grid">' +
      '<div><a href="/" class="brand" style="margin-bottom:14px">' + LOGO + '</a><p style="max-width:300px">' + SB.esc(c.tagline || "") +
      " A campus platform for reciprocal, peer-to-peer learning.</p></div>" +
      '<div><h4>Platform</h4><a href="/discover">Explore Skills</a><a href="/matches">Smart Matches</a><a href="/requests">Requests</a><a href="/dashboard">Dashboard</a></div>' +
      '<div><h4>Project</h4><a href="/about">About</a><a href="/about#oop">OOP in SkillBridge</a><a href="/docs">Documentation</a><a href="/about#team">Team</a></div>' +
      '<div><h4>Contact</h4><a href="mailto:' + SB.esc(c.contact.email) + '">' + SB.esc(c.contact.email) + "</a><span style=\"display:block;padding:4px 0\">" + SB.esc(c.contact.location) + "</span>" +
      '<a href="' + SB.esc(c.contact.repository) + '" target="_blank" rel="noopener">Source repository</a></div></div>' +
      '<div class="footer-bottom"><span>© ' + new Date().getFullYear() + " " + SB.esc(c.projectName || "SkillBridge") + " · " + SB.esc(c.institution || "") + '</span><span>Built with Core Java, HttpServer & vanilla JavaScript</span></div></div>';
  }

  function setupReveal() {
    const items = SB.$$(".reveal");
    if (!("IntersectionObserver" in window)) { items.forEach((i) => i.classList.add("in")); return; }
    const io = new IntersectionObserver((entries) => entries.forEach((en) => {
      if (en.isIntersecting) { en.target.classList.add("in"); io.unobserve(en.target); }
    }), { threshold: 0.12 });
    items.forEach((i) => io.observe(i));
  }
  SB.setupReveal = setupReveal;

  /**
   * Builds the page shell.
   * auth: "required" redirects to /login if not logged in; "optional" works for both; "guest" redirects logged-in users to the dashboard.
   */
  SB.initShell = async function (opts) {
    injectSvgDefs();
    renderFooter();
    let me = null;
    try {
      me = await SB.getUser();
    } catch (e) {
      renderNav(null, opts.active);
      if (opts.auth === "required") {
        const main = SB.$("main");
        if (main) main.innerHTML = '<div class="container" style="padding:80px 0">' + SB.errorState(e.message, () => location.reload()) + "</div>";
        throw e;
      }
    }
    if (!me && opts.auth === "required") {
      location.href = "/login?next=" + encodeURIComponent(location.pathname + location.hash);
      throw new Error("redirecting");
    }
    if (me && opts.auth === "guest") {
      location.href = SB.qs("next") || "/dashboard";
      throw new Error("redirecting");
    }
    const user = me ? Object.assign({}, me.user, { unreadNotifications: me.unreadNotifications }) : null;
    SB.currentUser = user;
    renderNav(user, opts.active);
    setupReveal();
    return user;
  };
})();
