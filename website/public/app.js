/* NOVA AI Keyboard website - interactions */
(function () {
  "use strict";

  // ---------- Nav ----------
  const nav = document.getElementById("nav");
  const menuBtn = document.getElementById("menuBtn");
  const navLinks = document.querySelector(".nav-links");
  const onScroll = () => nav.classList.toggle("scrolled", window.scrollY > 12);
  window.addEventListener("scroll", onScroll, { passive: true });
  onScroll();
  if (menuBtn && navLinks) {
    menuBtn.addEventListener("click", () => navLinks.classList.toggle("open"));
    navLinks.querySelectorAll("a").forEach((a) =>
      a.addEventListener("click", () => navLinks.classList.remove("open"))
    );
  }

  // ---------- Cursor glow ----------
  const glow = document.getElementById("cursorGlow");
  if (glow && window.matchMedia("(pointer: fine)").matches) {
    window.addEventListener("pointermove", (e) => {
      glow.style.left = e.clientX + "px";
      glow.style.top = e.clientY + "px";
    }, { passive: true });
  } else if (glow) {
    glow.style.display = "none";
  }

  // ---------- Reveal on scroll ----------
  const revealEls = document.querySelectorAll(".reveal");
  if ("IntersectionObserver" in window) {
    const io = new IntersectionObserver((entries) => {
      entries.forEach((entry) => {
        if (entry.isIntersecting) {
          entry.target.classList.add("in");
          io.unobserve(entry.target);
        }
      });
    }, { threshold: 0.12, rootMargin: "0px 0px -40px 0px" });
    revealEls.forEach((el, i) => {
      el.style.transitionDelay = (i % 6) * 60 + "ms";
      io.observe(el);
    });
  } else {
    revealEls.forEach((el) => el.classList.add("in"));
  }

  // ---------- Counters ----------
  const counters = document.querySelectorAll("[data-count]");
  const runCounter = (el) => {
    const target = Number(el.dataset.count);
    const start = performance.now();
    const dur = 1400;
    const tick = (now) => {
      const p = Math.min(1, (now - start) / dur);
      const eased = 1 - Math.pow(1 - p, 3);
      const value = Math.round(target * eased);
      el.textContent = target >= 1000 ? value.toLocaleString("en-US") : String(value);
      if (p < 1) requestAnimationFrame(tick);
    };
    requestAnimationFrame(tick);
  };
  if ("IntersectionObserver" in window) {
    const cio = new IntersectionObserver((entries) => {
      entries.forEach((entry) => {
        if (entry.isIntersecting) {
          runCounter(entry.target);
          cio.unobserve(entry.target);
        }
      });
    }, { threshold: 0.5 });
    counters.forEach((el) => cio.observe(el));
  } else {
    counters.forEach((el) => (el.textContent = el.dataset.count));
  }

  // ---------- Hero typed loop ----------
  const heroInput = document.getElementById("heroInput");
  const heroOutput = document.getElementById("heroOutput");
  const heroResult = document.getElementById("heroResult");
  const heroTag = heroResult ? heroResult.querySelector(".ai-tag") : null;
  const phrases = [
    { label: "✦ Tanglish → English", in: "naan inniku college pogala", out: "I didn't go to college today." },
    { label: "✦ Tanglish → English", in: "enna panra inniku?", out: "What are you doing today?" },
    { label: "✦ AI Grammar", in: "me and my friend is going to college", out: "My friend and I are going to college." },
    { label: "✦ English → Tamil", in: "Good morning, how are you?", out: "காலை வணக்கம், எப்படி இருக்கிறீர்கள்?" },
  ];
  let phraseIndex = 0;

  function sleep(ms) {
    return new Promise((resolve) => setTimeout(resolve, ms));
  }

  async function runHeroLoop() {
    if (!heroInput || !heroOutput) return;
    // Do not animate off-screen and reduced motion
    if (window.matchMedia("(prefers-reduced-motion: reduce)").matches) return;
    while (true) {
      const p = phrases[phraseIndex % phrases.length];
      phraseIndex++;
      heroResult && heroResult.classList.add("swap");
      await sleep(280);
      heroTag && (heroTag.textContent = p.label);
      heroOutput.textContent = "…";
      heroResult && heroResult.classList.remove("swap");
      heroInput.textContent = "";
      for (const ch of p.in) {
        if (!document.hidden) heroInput.textContent += ch;
        await sleep(42);
      }
      await sleep(700);
      const outEl = heroOutput;
      if (outEl) outEl.textContent = "";
      for (const ch of p.out) {
        if (!document.hidden && outEl) outEl.textContent += ch;
        await sleep(24);
      }
      await sleep(2600);
    }
  }
  runHeroLoop();

  // ---------- Keyboard builder ----------
  const ROWS_LETTERS = ["qwertyuiop", "asdfghjkl"];
  const NUMBER_ROW = ["1", "2", "3", "4", "5", "6", "7", "8", "9", "0"];
  const SYMBOL_ROWS = [
    ["-", "/", ":", ";", "(", ")", "₹", "&", "@", "\""],
    [".", ",", "?", "!", "'", "\"", "#", "%", "+", "="],
  ];
  const EMOJIS = ["😭", "🔥", "✨", "😍", "🚀", "💜", "😂", "👏"];

  function buildHeroKeyboard() {
    const host = document.getElementById("heroKeyboard");
    if (!host) return;
    const rows = [
      NUMBER_ROW.map((k) => `<div class="kb-key num">${k}</div>`),
      ROWS_LETTERS[0].split("").map((k) => `<div class="kb-key">${k.toUpperCase()}</div>`),
      ROWS_LETTERS[1].split("").map((k) => `<div class="kb-key">${k.toUpperCase()}</div>`),
      [
        `<div class="kb-key fn">⇧</div>`,
        ..."zxcvbnm".split("").map((k) => `<div class="kb-key">${k.toUpperCase()}</div>`),
        `<div class="kb-key fn">⌫</div>`,
      ],
      [
        `<div class="kb-key fn">?123</div>`,
        `<div class="kb-key fn">😀</div>`,
        `<div class="kb-key">,</div>`,
        `<div class="kb-key space">English (United States)</div>`,
        `<div class="kb-key">.</div>`,
        `<div class="kb-key accent">⏎</div>`,
      ],
    ];
    host.innerHTML =
      `<div data-kb-theme="dark" style="--kb-radius:9px">` +
      rows.map((cells) => `<div class="kb-row">${cells.join("")}</div>`).join("") +
      `</div>`;
  }

  // Build helper for the interactive keyboard
  const state = {
    layout: 0, // 0 letters, 1 symbols
    shift: false,
    text: "naan inniku college pogala",
    badge: "✦ NOVA AI · live demo",
    listening: false,
  };

  function renderInteractiveKeyboard(host) {
    const rows = [];
    rows.push(NUMBER_ROW.map((k) => key("num", k, k)).join(""));
    if (state.layout === 0) {
      rows.push(ROWS_LETTERS[0].split("").map((k) => key("", k, state.shift ? k.toUpperCase() : k)).join(""));
      rows.push(ROWS_LETTERS[1].split("").map((k) => key("", k, state.shift ? k.toUpperCase() : k)).join(""));
      rows.push(
        key("fn", "shift", "⇧") +
          key("fn", "caps", "⇪") +
          "zxcvbnm".split("").map((k) => key("", k, state.shift ? k.toUpperCase() : k)).join("") +
          key("fn", "back", "⌫")
      );
      rows.push(
        key("fn", "layout", "?123") +
          key("fn", "emoji", "😀") +
          key("", ",", ",") +
          key("space", "space", "English (United States)") +
          key("", ".", ".") +
          key("accent", "enter", "⏎")
      );
    } else {
      rows.push(SYMBOL_ROWS[0].map((k) => key("", k, k)).join(""));
      rows.push(SYMBOL_ROWS[1].map((k) => key("", k, k)).join("") + key("fn", "back", "⌫"));
      rows.push(
        key("fn", "layout", "ABC") +
          key("fn", "emoji", "😀") +
          key("", ",", ",") +
          key("space", "space", "English (United States)") +
          key("", ".", ".") +
          key("accent", "enter", "⏎")
      );
    }
    const out = `<div class="kb-output"><span class="ai-badge">${escapeHtml(state.badge)}</span><span id="demoText">${escapeHtml(state.text)}</span><span class="caret">▍</span></div>`;
    host.innerHTML =
      out +
      `<div class="kb">` +
      rows.map((r) => `<div class="kb-row">${r}</div>`).join("") +
      `</div>`;
  }

  function key(cls, action, label) {
    return `<button type="button" class="kb-key ${cls}" data-key="${escapeHtml(action)}">${escapeHtml(label)}</button>`;
  }

  function escapeHtml(s) {
    return String(s).replace(/[&<>"']/g, (c) => ({ "&": "&amp;", "<": "&lt;", ">": "&gt;", '"': "&quot;", "'": "&#39;" }[c]));
  }

  const demoHost = document.getElementById("demoKeyboard");
  const demoTextUpdater = () => {
    renderInteractiveKeyboard(demoHost);
  };

  function handleKey(action, typed) {
    if (action === "shift") {
      state.shift = !state.shift;
    } else if (action === "caps") {
      state.shift = !state.shift;
      state.caps = !state.caps;
    } else if (action === "back") {
      state.text = state.text.slice(0, -1);
    } else if (action === "layout") {
      state.layout = state.layout === 0 ? 1 : 0;
    } else if (action === "emoji") {
      state.text += EMOJIS[Math.floor(Math.random() * EMOJIS.length)];
    } else if (action === "space") {
      state.text += " ";
    } else if (action === "enter") {
      state.text += "\n";
    } else if (typed) {
      const ch = state.shift ? typed.toUpperCase() : typed;
      state.text += ch;
      if (state.shift && !state.caps) state.shift = false;
    }
  }

  if (demoHost) {
    renderInteractiveKeyboard(demoHost);

    demoHost.addEventListener("click", (e) => {
      const btn = e.target.closest("[data-key]");
      if (!btn) return;
      const action = btn.dataset.key;
      const isChar = action.length === 1;
      handleKey(isChar ? "char" : action, isChar ? action : null);
      renderInteractiveKeyboard(demoHost);
    });

    const translations = {
      "naan inniku college pogala": "I didn't go to college today.",
      "enna panra inniku?": "What are you doing today?",
      "enna panra inniku": "What are you doing today?",
      "epdi iruka": "How are you?",
      "naan inniku college pogala.": "I didn't go to college today.",
    };
    const grammarFixes = {
      "naan inniku college pogala": "Naan inniku college pogala.",
    };

    document.querySelectorAll(".tool[data-ai]").forEach((btn) => {
      btn.addEventListener("click", () => {
        const kind = btn.dataset.ai;
        const raw = state.text.trim();
        if (kind === "Grammar") {
          let fixed = grammarFixes[raw] || (raw ? raw.charAt(0).toUpperCase() + raw.slice(1) + (raw.endsWith(".") ? "" : ".") : "My friend and I are going to college tomorrow.");
          state.text = fixed;
          state.badge = "✦ Grammar fixed · tap Insert to keep";
        } else if (kind === "Rewrite") {
          if (!raw) {
            state.text = "Tomorrow, my friend and I are heading to college.";
          } else {
            const cleaned = raw.replace(/[.!?]+$/, "");
            state.text = cleaned.charAt(0).toUpperCase() + cleaned.slice(1) + ", in a clearer way.";
          }
          state.badge = "✦ Rewrite · preview";
        } else if (kind === "Translate") {
          const hit = translations[raw.toLowerCase()] || translations[raw.toLowerCase() + "."];
          state.text = hit || "I didn't go to college today.";
          state.badge = "✦ Tanglish → English";
        }
        renderInteractiveKeyboard(demoHost);
      });
    });

    const mic = document.getElementById("demoMic");
    if (mic) {
      mic.addEventListener("click", () => {
        if (state.listening) return;
        state.listening = true;
        mic.classList.add("disc");
        state.badge = "🎙 Listening… speak now";
        renderInteractiveKeyboard(demoHost);
        setTimeout(() => {
          state.listening = false;
          mic.classList.remove("disc");
          state.text += " vanakkam";
          state.badge = "🎙 Voice typing · done";
          renderInteractiveKeyboard(demoHost);
        }, 2200);
      });
    }
  }

  // ---------- Theme switcher ----------
  const demoScreen = document.getElementById("demoScreen");
  const themeChips = document.querySelectorAll("#themeChips button");
  const fluidPicker = document.getElementById("fluidPicker");
  const themeNote = document.getElementById("themeNote");
  const fluidChips = document.querySelectorAll(".fluid-chips button");
  const notes = {
    dark: "NOVA Dark: the signature deep black keyboard with violet glow.",
    pure: "Pure Black: true black keys for OLED screens and maximum battery saving.",
    purple: "Midnight Purple: royal violet keys with pink-purple accents.",
    ocean: "Ocean Blue: calm deep-sea blue keys with teal accents.",
    minimal: "Minimal Grey: clean light keyboard with soft shadows and crisp dark letters.",
    typewriter: "Typewriter: aged paper, inked keys, monospaced letters and a real mechanical key click on every tap.",
    frosted: "Frosted Glass: pastel light with milky translucent keys floating over soft colour blobs.",
    liquid: "Liquid Glass: glossy translucent keys on a moving fluid made of colour blobs.",
  };

  function applyTheme(theme) {
    if (!demoScreen) return;
    demoScreen.dataset.kbTheme = theme;
    if (theme !== "liquid") delete demoScreen.dataset.fluid;
    if (fluidPicker) fluidPicker.hidden = theme !== "liquid";
    if (themeNote) themeNote.textContent = notes[theme] || "";
  }

  themeChips.forEach((chip) => {
    chip.addEventListener("click", () => {
      themeChips.forEach((c) => c.classList.toggle("active", c === chip));
      applyTheme(chip.dataset.theme);
    });
  });

  fluidChips.forEach((chip) => {
    chip.addEventListener("click", () => {
      fluidChips.forEach((c) => c.classList.toggle("active", c === chip));
      if (demoScreen) demoScreen.dataset.fluid = chip.dataset.fluid;
    });
  });

  buildHeroKeyboard();
})();
