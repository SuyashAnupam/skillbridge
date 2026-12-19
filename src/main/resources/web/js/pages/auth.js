/* Login and registration. Client-side checks give quick feedback; the Java backend validates everything again. */
SB.run(async function () {
  await SB.initShell({ auth: "guest" });

  function setError(id, message) {
    const input = SB.$("#" + id);
    const el = SB.$('[data-for="' + id + '"]');
    if (input) input.classList.toggle("invalid", !!message);
    if (el) el.textContent = message || "";
    return !message;
  }
  function showAlert(box, message, type) {
    SB.$(box).innerHTML = message ? '<div class="alert ' + (type || "error") + '" style="margin-top:16px">' + icon(type === "success" ? "check" : "alert") + "<div>" + SB.esc(message) + "</div></div>" : "";
  }
  const emailOk = (v) => /^[^\s@]+@[^\s@]+\.[A-Za-z]{2,}$/.test(v.trim());
  const next = () => {
    const n = SB.qs("next");
    return n && n.startsWith("/") && !n.startsWith("//") ? n : "/dashboard";
  };

  // ---------------------------------------------------------------- login
  const loginForm = SB.$("#login-form");
  if (loginForm) {
    if (SB.qs("loggedOut")) showAlert("#login-alert", "You have been logged out.", "success");
    SB.$("#use-demo").onclick = () => {
      SB.$("#email").value = "aarav@skillbridge.edu";
      SB.$("#password").value = "Demo@123";
      SB.toast("Demo credentials filled in", "info");
    };
    loginForm.onsubmit = async (e) => {
      e.preventDefault();
      const email = SB.$("#email").value, password = SB.$("#password").value;
      let ok = setError("email", emailOk(email) ? "" : "Enter a valid email address.");
      ok = setError("password", password ? "" : "Enter your password.") && ok;
      if (!ok) return;
      showAlert("#login-alert", "");
      await SB.withLoading(SB.$("#login-btn"), async () => {
        try {
          const data = await SB.api("/auth/login", { method: "POST", body: { email, password } });
          SB.toast("Welcome back, " + SB.firstName(data.user.name) + "!");
          location.href = next();
        } catch (err) {
          showAlert("#login-alert", err.message);
        }
      });
    };
  }

  // ---------------------------------------------------------------- register
  const regForm = SB.$("#register-form");
  if (regForm) {
    const pw = SB.$("#password");
    pw.oninput = () => {
      const v = pw.value;
      let score = 0;
      if (v.length >= 8) score++;
      if (/[A-Za-z]/.test(v) && /\d/.test(v)) score++;
      if (/[^A-Za-z0-9]/.test(v)) score++;
      if (v.length >= 12) score++;
      const labels = ["Too short", "Weak", "Okay", "Strong", "Very strong"];
      const colors = ["#E5566B", "#E5566B", "#E9A23B", "#77D6B1", "#2F9E74"];
      SB.$("#strength-bar").style.width = (v ? Math.max(10, score * 25) : 0) + "%";
      SB.$("#strength-bar").style.background = colors[score];
      SB.$("#strength-label").textContent = v ? labels[score] : "Use 8+ characters with letters and numbers.";
    };
    regForm.onsubmit = async (e) => {
      e.preventDefault();
      const body = {
        name: SB.$("#name").value.trim(),
        email: SB.$("#email").value.trim(),
        department: SB.$("#department").value.trim(),
        academicYear: Number(SB.$("#year").value),
        password: pw.value
      };
      let ok = setError("name", body.name.length >= 2 ? "" : "Enter your full name (at least 2 characters).");
      ok = setError("email", emailOk(body.email) ? "" : "Enter a valid email address.") && ok;
      ok = setError("department", body.department.length >= 2 ? "" : "Enter your department.") && ok;
      const strong = body.password.length >= 8 && /[A-Za-z]/.test(body.password) && /\d/.test(body.password);
      ok = setError("password", strong ? "" : "Use at least 8 characters with a letter and a number.") && ok;
      ok = setError("confirm", SB.$("#confirm").value === body.password ? "" : "Passwords do not match.") && ok;
      if (!ok) return;
      showAlert("#register-alert", "");
      await SB.withLoading(SB.$("#register-btn"), async () => {
        try {
          await SB.api("/auth/register", { method: "POST", body });
          SB.toast("Account created! Let's add your skills.");
          location.href = "/profile?welcome=1";
        } catch (err) {
          showAlert("#register-alert", err.message);
          if (err.status === 409) setError("email", "This email is already registered.");
        }
      });
    };
  }
});
