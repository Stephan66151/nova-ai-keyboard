/* NOVA AI Keyboard website - interactions, language gate and video subtitles */
(function () {
  "use strict";

  // ---------------------------------------------------------------- helpers
  var RTL = { ur: 1, ar: 1 };
  var NATIVE = {
    en: "English", ta: "தமிழ்", hi: "हिन्दी", te: "తెలుగు", ml: "മലയാളം", kn: "ಕನ್ನಡ",
    bn: "বাংলা", mr: "मराठी", gu: "ગુજરાતી", pa: "ਪੰਜਾਬੀ", or: "ଓଡ଼ିଆ", ur: "اردو",
    ar: "العربية", es: "Español", fr: "Français", de: "Deutsch", pt: "Português",
    it: "Italiano", ru: "Русский", tr: "Türkçe", id: "Bahasa Indonesia", th: "ไทย",
    vi: "Tiếng Việt", ja: "日本語", ko: "한국어", zh: "简体中文"
  };
  function sleep(ms) { return new Promise(function (r) { setTimeout(r, ms); }); }
  function $(id) { return document.getElementById(id); }

  var html = document.documentElement;
  var site = $("site");
  var reduceMotion = !!(window.matchMedia && window.matchMedia("(prefers-reduced-motion: reduce)").matches);

  // ------------------------------------------------------------ i18n state
  var mapCache = {};
  var currentMap = {};
  var currentLang = window.__NOVA_LANG || "en";
  var pendingLang = null;
  var ORIG_TEXT = new WeakMap();
  var ORIG_ATTR = new WeakMap();
  var ORIG_TITLE = document.title;

  function t(text) {
    var v = currentMap[text];
    return (v && v !== text) ? v : text;
  }

  function loadMap(code) {
    if (!code || code === "en") return Promise.resolve({});
    if (mapCache[code]) return Promise.resolve(mapCache[code]);
    return fetch("i18n/" + code + ".json")
      .then(function (r) { if (!r.ok) throw new Error("i18n"); return r.json(); })
      .then(function (data) { mapCache[code] = data || {}; return mapCache[code]; })
      .catch(function () { mapCache[code] = {}; return {}; });
  }

  function translateSite() {
    if (!site) return;
    // Text nodes
    var skipTags = { SCRIPT: 1, STYLE: 1, CODE: 1, PRE: 1, NOSCRIPT: 1, SVG: 1 };
    var walker = document.createTreeWalker(site, NodeFilter.SHOW_TEXT, null);
    var n;
    while ((n = walker.nextNode())) {
      var parent = n.parentNode;
      if (!parent || !parent.tagName || skipTags[parent.tagName]) continue;
      if (parent.closest && parent.closest("[data-noi18n]")) continue;
      var orig = ORIG_TEXT.get(n);
      if (orig === undefined) { orig = n.nodeValue; ORIG_TEXT.set(n, orig); }
      if (!/[A-Za-z]/.test(orig)) continue;
      var key = orig.trim();
      if (!key) continue;
      var tr = currentMap[key];
      if (tr && tr !== key) {
        var lead = orig.match(/^\s*/)[0];
        var trail = orig.match(/\s*$/)[0];
        n.nodeValue = lead + tr + trail;
      } else {
        n.nodeValue = orig;
      }
    }
    // Attributes (placeholder, aria-label, title, alt)
    var nodes = site.querySelectorAll("[placeholder],[aria-label],[title],[alt]");
    for (var i = 0; i < nodes.length; i++) {
      var el = nodes[i];
      if (el.closest && el.closest("[data-noi18n]")) continue;
      var attrs = ["placeholder", "aria-label", "title", "alt"];
      for (var j = 0; j < attrs.length; j++) {
        var attr = attrs[j];
        if (!el.hasAttribute(attr)) continue;
        var stored = ORIG_ATTR.get(el);
        if (!stored) { stored = {}; ORIG_ATTR.set(el, stored); }
        if (stored[attr] === undefined) stored[attr] = el.getAttribute(attr);
        var av = stored[attr];
        if (!av || !/[A-Za-z]/.test(av)) continue;
        var ak = av.trim();
        el.setAttribute(attr, currentMap[ak] || av);
      }
    }
    document.title = t(ORIG_TITLE);
  }

  // ---------------------------------------------------------- dynamic strings
  function refreshDynamic() {
    var tn = $("themeNote");
    if (tn && currentTheme && notes[currentTheme]) tn.textContent = t(notes[currentTheme]);
    if (typeof renderDemo === "function" && demoHost) renderDemo();
    var sb = $("subsBadge");
    if (sb) sb.textContent = t("Subtitles") + ": " + (NATIVE[currentLang] || currentLang);
  }

  // ------------------------------------------------------------ language gate
  var gate = $("langGate");
  var gateTitle = $("gateTitle");
  var gateSub = $("gateSub");
  var gateNote = $("gateNote");
  var gateContinue = $("gateContinue");
  var langGrid = $("langGrid");
  var langBtn = $("langBtn");
  var langBtnLabel = $("langBtnLabel");

  function setSelected(code) {
    if (!langGrid) return;
    var opts = langGrid.querySelectorAll(".lang-opt");
    for (var i = 0; i < opts.length; i++) opts[i].classList.toggle("selected", opts[i].dataset.lang === code);
  }

  function previewGate(code, map) {
    map = map || {};
    gate.setAttribute("dir", RTL[code] ? "rtl" : "ltr");
    if (gateTitle) gateTitle.textContent = map["Choose your language"] || "Choose your language";
    if (gateSub) gateSub.textContent = map["Select your language to enter the website. The tutorial video plays with subtitles in your language."] || "Select your language to enter the website. The tutorial video plays with subtitles in your language.";
    if (gateNote) gateNote.textContent = map["You can change the language any time from the top of the page."] || "You can change the language any time from the top of the page.";
    if (gateContinue) gateContinue.textContent = (map["Continue"] || "Continue") + " →";
  }

  function openGate(code) {
    if (!gate) return;
    pendingLang = code || currentLang || null;
    setSelected(pendingLang);
    html.classList.add("has-gate");
    document.body.classList.add("gate-open");
    gate.scrollTop = 0;
    if (gateContinue) gateContinue.disabled = !pendingLang;
    loadMap(pendingLang).then(function (map) {
      if (pendingLang === code || pendingLang) previewGate(pendingLang, map);
    });
  }

  function closeGate() {
    html.classList.remove("has-gate");
    document.body.classList.remove("gate-open");
    if (gate) gate.setAttribute("dir", "ltr");
  }

  function applyLanguage(code, map) {
    currentLang = code;
    currentMap = map || {};
    html.lang = code;
    html.dir = RTL[code] ? "rtl" : "ltr";
    if (langBtnLabel) langBtnLabel.textContent = code.toUpperCase();
    if (langBtn) langBtn.title = NATIVE[code] || code;
    translateSite();
    refreshDynamic();
    setupSubtitles(code);
  }

  if (langGrid) {
    langGrid.addEventListener("click", function (e) {
      var btn = e.target.closest ? e.target.closest(".lang-opt") : null;
      if (!btn) return;
      pendingLang = btn.dataset.lang;
      setSelected(pendingLang);
      if (gateContinue) gateContinue.disabled = true;
      var chosen = pendingLang;
      loadMap(chosen).then(function (map) {
        if (chosen !== pendingLang) return;
        previewGate(chosen, map);
        if (gateContinue) gateContinue.disabled = false;
      });
    });
  }

  if (gateContinue) {
    gateContinue.addEventListener("click", function () {
      if (!pendingLang) return;
      var code = pendingLang;
      try { localStorage.setItem("nova_lang", code); } catch (e) {}
      gateContinue.disabled = true;
      loadMap(code).then(function (map) {
        closeGate();
        applyLanguage(code, map || {});
        window.scrollTo(0, 0);
      });
    });
  }

  if (langBtn) {
    langBtn.addEventListener("click", function () { openGate(currentLang); });
  }

  document.addEventListener("keydown", function (e) {
    if (e.key === "Escape" && html.classList.contains("has-gate")) {
      var saved = null;
      try { saved = localStorage.getItem("nova_lang"); } catch (err) {}
      if (saved) closeGate();
    }
  });

  // Start: gate for new visitors, saved language for returning visitors.
  if (html.classList.contains("has-gate")) {
    document.body.classList.add("gate-open");
    pendingLang = null;
    if (gateContinue) gateContinue.disabled = true;
  } else {
    loadMap(currentLang).then(function (map) { applyLanguage(currentLang, map || {}); });
  }

  // ------------------------------------------------------------------- nav
  var nav = $("nav");
  var menuBtn = $("menuBtn");
  var navLinks = document.querySelector(".nav-links");
  if (nav) {
    var onScroll = function () { nav.classList.toggle("scrolled", window.scrollY > 12); };
    window.addEventListener("scroll", onScroll, { passive: true });
    onScroll();
  }
  if (menuBtn && navLinks) {
    menuBtn.addEventListener("click", function () { navLinks.classList.toggle("open"); });
    navLinks.querySelectorAll("a").forEach(function (a) {
      a.addEventListener("click", function () { navLinks.classList.remove("open"); });
    });
  }

  // --------------------------------------------------------- reveal on scroll
  var revealEls = document.querySelectorAll(".reveal");
  if ("IntersectionObserver" in window && !reduceMotion) {
    var io = new IntersectionObserver(function (entries) {
      entries.forEach(function (entry) {
        if (entry.isIntersecting) {
          entry.target.classList.add("in");
          io.unobserve(entry.target);
        }
      });
    }, { threshold: 0.08, rootMargin: "0px 0px -30px 0px" });
    revealEls.forEach(function (el, i) {
      el.style.transitionDelay = (i % 5) * 45 + "ms";
      io.observe(el);
    });
  } else {
    revealEls.forEach(function (el) { el.classList.add("in"); });
  }

  // ---------------------------------------------------------------- counters
  var counters = document.querySelectorAll("[data-count]");
  function runCounter(el) {
    var target = Number(el.dataset.count);
    if (target === 0) { el.textContent = "0"; return; }
    var start = performance.now();
    var dur = 1100;
    function tick(now) {
      var p = Math.min(1, (now - start) / dur);
      var eased = 1 - Math.pow(1 - p, 3);
      var value = Math.round(target * eased);
      el.textContent = target >= 1000 ? value.toLocaleString("en-US") : String(value);
      if (p < 1) requestAnimationFrame(tick);
    }
    requestAnimationFrame(tick);
  }
  if ("IntersectionObserver" in window && !reduceMotion) {
    var cio = new IntersectionObserver(function (entries) {
      entries.forEach(function (entry) {
        if (entry.isIntersecting) { runCounter(entry.target); cio.unobserve(entry.target); }
      });
    }, { threshold: 0.4 });
    counters.forEach(function (el) { cio.observe(el); });
  } else {
    counters.forEach(function (el) { el.textContent = Number(el.dataset.count).toLocaleString("en-US"); });
  }

  // ------------------------------------------------------- hero typing loop
  var heroInput = $("heroInput");
  var heroOutput = $("heroOutput");
  var heroResult = $("heroResult");
  var heroTag = heroResult ? heroResult.querySelector(".ai-tag") : null;
  var heroSection = document.querySelector(".hero");
  var heroVisible = true;
  if ("IntersectionObserver" in window && heroSection) {
    new IntersectionObserver(function (entries) { heroVisible = entries[0].isIntersecting; }, { threshold: 0.02 }).observe(heroSection);
  }
  var phrases = [
    { label: "✦ Tanglish → English", in: "naan inniku college pogala", out: "I didn't go to college today." },
    { label: "✦ Tanglish → English", in: "enna panra inniku?", out: "What are you doing today?" },
    { label: "✦ AI Grammar", in: "me and my friend is going to college", out: "My friend and I are going to college." },
    { label: "✦ English → Tamil", in: "Good morning, how are you?", out: "காலை வணக்கம், எப்படி இருக்கிறீர்கள்?" }
  ];
  var phraseIndex = 0;

  async function runHeroLoop() {
    if (!heroInput || !heroOutput || reduceMotion) return;
    while (true) {
      if (document.hidden || !heroVisible) { await sleep(300); continue; }
      var p = phrases[phraseIndex % phrases.length];
      phraseIndex++;
      if (heroResult) heroResult.classList.add("swap");
      await sleep(220);
      if (heroTag) heroTag.textContent = t(p.label);
      heroOutput.textContent = "…";
      if (heroResult) heroResult.classList.remove("swap");
      heroInput.textContent = "";
      var aborted = false;
      for (var i = 0; i < p.in.length; i++) {
        if (document.hidden || !heroVisible) { aborted = true; break; }
        heroInput.textContent += p.in.charAt(i);
        await sleep(38);
      }
      if (aborted) { await sleep(200); continue; }
      await sleep(650);
      heroOutput.textContent = "";
      for (var k = 0; k < p.out.length; k++) {
        if (document.hidden || !heroVisible) { aborted = true; break; }
        heroOutput.textContent += p.out.charAt(k);
        await sleep(22);
      }
      if (aborted) { await sleep(200); continue; }
      await sleep(2400);
    }
  }

  // ---------------------------------------------------------- keyboard builder
  var ROWS_LETTERS = ["qwertyuiop", "asdfghjkl"];
  var NUMBER_ROW = ["1", "2", "3", "4", "5", "6", "7", "8", "9", "0"];
  var SYMBOL_ROWS = [
    ["-", "/", ":", ";", "(", ")", "₹", "&", "@", "\""],
    [".", ",", "?", "!", "'", "\"", "#", "%", "+", "="]
  ];
  var EMOJIS = ["😭", "🔥", "✨", "😍", "🚀", "💜", "😂", "👏"];

  function escapeHtml(s) {
    return String(s).replace(/[&<>"']/g, function (c) { return { "&": "&amp;", "<": "&lt;", ">": "&gt;", '"': "&quot;", "'": "&#39;" }[c]; });
  }

  function buildHeroKeyboard() {
    var host = $("heroKeyboard");
    if (!host) return;
    var rows = [
      NUMBER_ROW.map(function (k) { return '<div class="kb-key num">' + k + '</div>'; }),
      ROWS_LETTERS[0].split("").map(function (k) { return '<div class="kb-key">' + k.toUpperCase() + '</div>'; }),
      ROWS_LETTERS[1].split("").map(function (k) { return '<div class="kb-key">' + k.toUpperCase() + '</div>'; }),
      ['<div class="kb-key fn">⇧</div>'].concat("zxcvbnm".split("").map(function (k) { return '<div class="kb-key">' + k.toUpperCase() + '</div>'; }), ['<div class="kb-key fn">⌫</div>']),
      ['<div class="kb-key fn">?123</div>', '<div class="kb-key fn">😀</div>', '<div class="kb-key">,</div>', '<div class="kb-key space">English (United States)</div>', '<div class="kb-key">.</div>', '<div class="kb-key accent">⏎</div>']
    ];
    host.innerHTML = '<div data-kb-theme="dark" style="--kb-radius:9px">' +
      rows.map(function (cells) { return '<div class="kb-row">' + cells.join("") + '</div>'; }).join("") + '</div>';
  }

  // ------------------------------------------------- interactive keyboard demo
  var state = {
    layout: 0, shift: false, caps: false,
    text: "naan inniku college pogala",
    badgeKey: "✦ NOVA AI · live demo",
    listening: false
  };
  var demoHost = $("demoKeyboard");
  var lastSig = "";
  var demoTimer = null;

  function key(cls, action, label) {
    return '<button type="button" class="kb-key ' + cls + '" data-key="' + escapeHtml(action) + '">' + escapeHtml(label) + '</button>';
  }

  function isUpper() { return state.shift || state.caps; }

  function kbHtml() {
    var rows = [];
    rows.push(NUMBER_ROW.map(function (k) { return key("num", k, k); }).join(""));
    if (state.layout === 0) {
      rows.push(ROWS_LETTERS[0].split("").map(function (k) { return key("", k, isUpper() ? k.toUpperCase() : k); }).join(""));
      rows.push(ROWS_LETTERS[1].split("").map(function (k) { return key("", k, isUpper() ? k.toUpperCase() : k); }).join(""));
      rows.push(
        key("fn", "shift", "⇧") + key("fn", "caps", "⇪") +
        "zxcvbnm".split("").map(function (k) { return key("", k, isUpper() ? k.toUpperCase() : k); }).join("") +
        key("fn", "back", "⌫")
      );
      rows.push(key("fn", "layout", "?123") + key("fn", "emoji", "😀") + key("", ",", ",") + key("space", "space", "English (United States)") + key("", ".", ".") + key("accent", "enter", "⏎"));
    } else {
      rows.push(SYMBOL_ROWS[0].map(function (k) { return key("", k, k); }).join(""));
      rows.push(SYMBOL_ROWS[1].map(function (k) { return key("", k, k); }).join("") + key("fn", "back", "⌫"));
      rows.push(key("fn", "layout", "ABC") + key("fn", "emoji", "😀") + key("", ",", ",") + key("space", "space", "English (United States)") + key("", ".", ".") + key("accent", "enter", "⏎"));
    }
    return '<div class="kb-output"><span class="ai-badge">' + escapeHtml(t(state.badgeKey)) + '</span><span id="demoText">' + escapeHtml(state.text) + '</span><span class="caret">▍</span></div>' +
      '<div class="kb">' + rows.map(function (r) { return '<div class="kb-row">' + r + '</div>'; }).join("") + '</div>';
  }

  function renderDemo(force) {
    if (!demoHost) return;
    var sig = state.layout + "|" + (state.shift ? 1 : 0) + "|" + (state.caps ? 1 : 0);
    if (force || sig !== lastSig) {
      demoHost.innerHTML = kbHtml();
      lastSig = sig;
    } else {
      var txt = $("demoText");
      if (txt) txt.textContent = state.text;
      var badge = demoHost.querySelector(".ai-badge");
      if (badge) badge.textContent = t(state.badgeKey);
    }
  }

  function handleKey(action, typed) {
    if (action === "shift") {
      state.shift = !state.shift;
      if (!state.shift) state.caps = false;
    } else if (action === "caps") {
      state.shift = false;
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
      state.text += typed;
      if (state.shift && !state.caps) state.shift = false;
    }
  }

  var translations = {
    "naan inniku college pogala": "I didn't go to college today.",
    "enna panra inniku?": "What are you doing today?",
    "enna panra inniku": "What are you doing today?",
    "epdi iruka": "How are you?",
    "naan inniku college pogala.": "I didn't go to college today."
  };
  var grammarFixes = { "naan inniku college pogala": "Naan inniku college pogala." };

  if (demoHost) {
    renderDemo(true);

    demoHost.addEventListener("click", function (e) {
      var btn = e.target.closest ? e.target.closest("[data-key]") : null;
      if (!btn) return;
      var action = btn.dataset.key;
      var isChar = action.length === 1;
      handleKey(isChar ? "char" : action, isChar ? action : null);
      renderDemo();
    });

    document.querySelectorAll(".tool[data-ai]").forEach(function (btn) {
      btn.addEventListener("click", function () {
        var kind = btn.dataset.ai;
        var raw = state.text.trim();
        if (kind === "Grammar") {
          state.text = grammarFixes[raw] || (raw ? raw.charAt(0).toUpperCase() + raw.slice(1) + (raw.endsWith(".") ? "" : ".") : "My friend and I are going to college tomorrow.");
          state.badgeKey = "✦ Grammar fixed · tap Insert to keep";
        } else if (kind === "Rewrite") {
          if (!raw) {
            state.text = "Tomorrow, my friend and I are heading to college.";
          } else {
            var cleaned = raw.replace(/[.!?]+$/, "");
            state.text = cleaned.charAt(0).toUpperCase() + cleaned.slice(1) + ", in a clearer way.";
          }
          state.badgeKey = "✦ Rewrite · preview";
        } else if (kind === "Translate") {
          var hit = translations[raw.toLowerCase()] || translations[raw.toLowerCase() + "."];
          state.text = hit || "I didn't go to college today.";
          state.badgeKey = "✦ Tanglish → English";
        }
        renderDemo();
      });
    });

    var mic = $("demoMic");
    if (mic) {
      mic.addEventListener("click", function () {
        if (state.listening) return;
        state.listening = true;
        mic.classList.add("disc");
        state.badgeKey = "🎙 Listening… speak now";
        renderDemo();
        if (demoTimer) clearTimeout(demoTimer);
        demoTimer = setTimeout(function () {
          state.listening = false;
          mic.classList.remove("disc");
          state.text += " vanakkam";
          state.badgeKey = "🎙 Voice typing · done";
          renderDemo();
        }, 1900);
      });
    }
  }

  // ----------------------------------------------------------- theme switcher
  var demoScreen = $("demoScreen");
  var themeChips = document.querySelectorAll("#themeChips button");
  var fluidPicker = $("fluidPicker");
  var themeNote = $("themeNote");
  var fluidChips = document.querySelectorAll(".fluid-chips button");
  var notes = {
    dark: "NOVA Dark: the signature deep black keyboard with violet glow.",
    pure: "Pure Black: true black keys for OLED screens and maximum battery saving.",
    purple: "Midnight Purple: royal violet keys with pink-purple accents.",
    ocean: "Ocean Blue: calm deep-sea blue keys with teal accents.",
    minimal: "Minimal Grey: clean light keyboard with soft shadows and crisp dark letters.",
    typewriter: "Typewriter: aged paper, inked keys, monospaced letters and a real mechanical key click on every tap.",
    frosted: "Frosted Glass: pastel light with milky translucent keys floating over soft colour blobs.",
    liquid: "Liquid Glass: glossy translucent keys on a moving fluid made of colour blobs."
  };
  var currentTheme = "dark";

  function applyTheme(theme) {
    currentTheme = theme;
    if (!demoScreen) return;
    demoScreen.dataset.kbTheme = theme;
    if (theme !== "liquid") delete demoScreen.dataset.fluid;
    if (fluidPicker) fluidPicker.hidden = theme !== "liquid";
    if (themeNote) themeNote.textContent = t(notes[theme] || "");
  }

  themeChips.forEach(function (chip) {
    chip.addEventListener("click", function () {
      themeChips.forEach(function (c) { c.classList.toggle("active", c === chip); });
      applyTheme(chip.dataset.theme);
    });
  });

  fluidChips.forEach(function (chip) {
    chip.addEventListener("click", function () {
      fluidChips.forEach(function (c) { c.classList.toggle("active", c === chip); });
      if (demoScreen) demoScreen.dataset.fluid = chip.dataset.fluid;
    });
  });

  // Animate Liquid Glass only while the demo is on screen.
  var themesSection = $("themes");
  if (themesSection && "IntersectionObserver" in window) {
    new IntersectionObserver(function (entries) {
      themesSection.classList.toggle("near", entries[0].isIntersecting);
    }, { threshold: 0.05 }).observe(themesSection);
  }

  // -------------------------------------------------------- video + subtitles
  var tutorialVideo = $("tutorialVideo");
  var subsBadge = $("subsBadge");

  function setupSubtitles(code) {
    if (!tutorialVideo) return;
    var lang = code || "en";
    var old = tutorialVideo.querySelectorAll("track");
    for (var i = 0; i < old.length; i++) old[i].remove();
    var tr = document.createElement("track");
    tr.kind = "subtitles";
    tr.srclang = lang;
    tr.label = NATIVE[lang] || lang;
    tr.src = "video/subs/" + lang + ".vtt";
    tr.default = true;
    tutorialVideo.appendChild(tr);
    var enable = function () {
      try {
        if (tutorialVideo.textTracks && tutorialVideo.textTracks.length) {
          tutorialVideo.textTracks[0].mode = "showing";
        }
      } catch (e) {}
    };
    tr.addEventListener("load", enable);
    tutorialVideo.addEventListener("loadedmetadata", enable);
    setTimeout(enable, 700);
    if (subsBadge) subsBadge.textContent = t("Subtitles") + ": " + (NATIVE[lang] || lang);
  }

  // Load video metadata only when the tutorial section is near the screen.
  if (tutorialVideo && "IntersectionObserver" in window) {
    var vio = new IntersectionObserver(function (entries) {
      if (entries[0].isIntersecting) {
        vio.disconnect();
        if (tutorialVideo.readyState === 0) {
          tutorialVideo.preload = "metadata";
          tutorialVideo.load();
        }
      }
    }, { rootMargin: "500px 0px" });
    vio.observe(tutorialVideo);
  } else if (tutorialVideo) {
    tutorialVideo.preload = "metadata";
  }

  buildHeroKeyboard();
  applyTheme("dark");
  runHeroLoop();
})();
