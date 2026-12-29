"""Build the website language files and tutorial subtitle tracks.

Collects every visible English string from website/public/index.html plus the
strings used by app.js, translates them into the website languages through the
Google Translate web endpoint, and writes:

  website/public/i18n/<code>.json      text -> translated text
  website/public/video/subs/<code>.vtt  tutorial subtitles

Translations are cached in scripts/i18n_cache.json so a re-run is fast.
"""
import concurrent.futures
import json
import re
import sys
import time
import urllib.parse
import urllib.request
from html.parser import HTMLParser
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
PUBLIC = ROOT / "website" / "public"
CACHE = ROOT / "scripts" / "i18n_cache.json"

LANGS = [
    ("en", "English"), ("ta", "தமிழ்"), ("hi", "हिन्दी"), ("te", "తెలుగు"),
    ("ml", "മലയാളം"), ("kn", "ಕನ್ನಡ"), ("bn", "বাংলা"), ("mr", "मराठी"),
    ("gu", "ગુજરાતી"), ("pa", "ਪੰਜਾਬੀ"), ("or", "ଓଡ଼ିଆ"), ("ur", "اردو"),
    ("ar", "العربية"), ("es", "Español"), ("fr", "Français"), ("de", "Deutsch"),
    ("pt", "Português"), ("it", "Italiano"), ("ru", "Русский"), ("tr", "Türkçe"),
    ("id", "Bahasa Indonesia"), ("th", "ไทย"), ("vi", "Tiếng Việt"), ("ja", "日本語"),
    ("ko", "한국어"), ("zh", "简体中文"),
]
RTL = {"ur", "ar"}
SKIP_TAGS = {"script", "style", "code", "pre", "noscript", "svg"}
SKIP_STRINGS = {
    "NOVA", "NOVA AI", "NOVA AI Keyboard", "GitHub", "APK", "Gemini", "OpenAI",
    "Android", "AI", "English (United States)", "NOVA Dark", "Pure Black",
    "Midnight Purple", "Ocean Blue", "Minimal Grey", "Typewriter", "Frosted Glass",
    "Liquid Glass", "Aurora", "Ocean", "Sunset", "Candy", "Insert", "Reject",
    "Download", "Download APK", "GitHub", "Features", "Themes", "FAQ", "API key guide",
    "AI tools", "Privacy policy", "All releases on GitHub", "Beta",
}
ATTRS = ("placeholder", "aria-label", "title", "alt")

UI_STRINGS = [
    "NOVA AI Keyboard — AI keyboard for Android",
    "Choose your language",
    "Select your language to enter the website. The tutorial video plays with subtitles in your language.",
    "Continue",
    "You can change the language any time from the top of the page.",
    "Subtitles",
    "✦ NOVA AI · live demo",
    "✦ Grammar fixed · tap Insert to keep",
    "✦ Rewrite · preview",
    "✦ Tanglish → English",
    "🎙 Listening… speak now",
    "🎙 Voice typing · done",
    "✦ AI Grammar",
    "✦ English → Tamil",
    "NOVA Dark: the signature deep black keyboard with violet glow.",
    "Pure Black: true black keys for OLED screens and maximum battery saving.",
    "Midnight Purple: royal violet keys with pink-purple accents.",
    "Ocean Blue: calm deep-sea blue keys with teal accents.",
    "Minimal Grey: clean light keyboard with soft shadows and crisp dark letters.",
    "Typewriter: aged paper, inked keys, monospaced letters and a real mechanical key click on every tap.",
    "Frosted Glass: pastel light with milky translucent keys floating over soft colour blobs.",
    "Liquid Glass: glossy translucent keys on a moving fluid made of colour blobs.",
]

# Tutorial narration, timed to the existing voiceover.
CUES = [
    (0.0, 3.2, "How to get your free Google Gemini API key for NOVA AI Keyboard."),
    (3.2, 6.6, "It takes about one minute. First, open your browser."),
    (6.8, 12.9, "Go to aistudio.google.com/apikey."),
    (13.0, 16.6, "Sign in with your Google account. Now tap Create API key."),
    (16.7, 20.9, "Pick an existing project, or let Google create a new one for you."),
    (21.0, 25.3, "Copy the key. A Gemini key usually starts with AIza, or AQ."),
    (25.4, 28.1, "Keep it private."),
    (28.2, 31.1, "Next, open the NOVA AI Keyboard app and tap AI Settings."),
    (31.2, 35.9, "Choose Google Gemini. Paste your key, and tap Test connection."),
    (36.0, 40.8, "When the connection succeeds, you are ready."),
    (40.9, 46.3, "Open any text field, and try Grammar, Translate, or Rewrite."),
    (46.4, 50.9, "NOVA stores your key encrypted with Android Keystore, only on your phone."),
    (51.0, 53.3, "The Gemini free tier has daily limits."),
    (53.4, 55.9, "Now type smarter, with NOVA."),
]


OVERRIDES = {
    "hi": {"Continue": "जारी रखें", "Type. Think.": "टाइप करें. सोचें.", "Translate.": "अनुवाद करें.", "NOVA does the rest.": "बाकी NOVA करेगा."},
    "ar": {"Continue": "متابعة", "Subtitles": "ترجمات نصية"},
    "ja": {"Continue": "続ける"},
    "ko": {"Continue": "계속하기"},
    "zh": {"Continue": "继续"},
    "ru": {"Continue": "Продолжить"},
    "id": {"Continue": "Lanjutkan"},
    "th": {"Continue": "ดำเนินการต่อ"},
    "vi": {"Continue": "Tiếp tục"},
    "tr": {"Continue": "Devam et"},
    "ur": {"Continue": "جاری رکھیں"},
    "bn": {"Continue": "চালিয়ে যান"},
    "mr": {"Continue": "सुरू ठेवा"},
    "gu": {"Continue": "ચાલુ રાખો"},
    "pa": {"Continue": "ਜਾਰੀ ਰੱਖੋ"},
    "te": {"Continue": "కొనసాగించండి"},
    "ml": {"Continue": "തുടരുക"},
    "kn": {"Continue": "ಮುಂದುವರಿಸಿ"},
    "or": {"Continue": "ଜାରି ରଖନ୍ତୁ"},
    "ta": {"Continue": "தொடரவும்", "Type. Think.": "எழுது. யோசி.", "Translate.": "மொழிபெயர்.", "NOVA does the rest.": "மீதியை NOVA செய்யும்."},
    "es": {"Continue": "Continuar"},
    "fr": {"Continue": "Continuer"},
    "de": {"Continue": "Weiter"},
    "pt": {"Continue": "Continuar"},
    "it": {"Continue": "Continua"},
}


class Collector(HTMLParser):
    def __init__(self):
        super().__init__(convert_charrefs=True)
        self.skip_depth = 0
        self.stack = []
        self.texts = []
        self.attrs = []
        self.in_body = False

    def handle_starttag(self, tag, attrs):
        attrd = dict(attrs)
        skip = tag in SKIP_TAGS or "data-noi18n" in attrd
        self.stack.append((tag, skip))
        if tag == "body":
            self.in_body = True
        if skip:
            self.skip_depth += 1
        if not any(s for _, s in self.stack[:-1]) and "data-noi18n" not in attrd:
            for a in ATTRS:
                val = attrd.get(a)
                if val and re.search(r"[A-Za-z]", val):
                    self.attrs.append(val)

    def handle_startendtag(self, tag, attrs):
        attrd = dict(attrs)
        if not any(s for _, s in self.stack) and "data-noi18n" not in attrd:
            for a in ATTRS:
                val = attrd.get(a)
                if val and re.search(r"[A-Za-z]", val):
                    self.attrs.append(val)

    def handle_endtag(self, tag):
        while self.stack:
            t, skip = self.stack.pop()
            if skip:
                self.skip_depth = max(0, self.skip_depth - 1)
            if t == tag:
                break

    def handle_data(self, data):
        if self.skip_depth or not self.in_body or not self.stack:
            return
        s = data.strip()
        if not s or not re.search(r"[A-Za-z]", s):
            return
        self.texts.append(s)


def collect_strings():
    html = (PUBLIC / "index.html").read_text(encoding="utf-8")
    p = Collector()
    p.feed(html)
    found = []
    seen = set()
    for s in p.texts + p.attrs + UI_STRINGS:
        s = re.sub(r"\s+", " ", s).strip()
        if not s or s in seen or s in SKIP_STRINGS:
            continue
        if len(s) < 2 or not re.search(r"[A-Za-z]", s):
            continue
        seen.add(s)
        found.append(s)
    return found


def load_cache():
    if CACHE.exists():
        try:
            return json.loads(CACHE.read_text(encoding="utf-8"))
        except Exception:
            return {}
    return {}


def request_batch(lang, texts):
    params = [("client", "dict-chrome-ex"), ("sl", "en"), ("tl", lang)]
    for t in texts:
        params.append(("q", t))
    url = "https://clients5.google.com/translate_a/t?" + urllib.parse.urlencode(params)
    req = urllib.request.Request(url, headers={"User-Agent": "Mozilla/5.0 (NOVA site i18n)"})
    for attempt in range(3):
        try:
            raw = urllib.request.urlopen(req, timeout=25).read().decode("utf-8")
            data = json.loads(raw)
            if isinstance(data, str):
                data = [data]
            if isinstance(data, list) and len(data) == len(texts):
                out = []
                for item in data:
                    if isinstance(item, list):
                        item = "".join(x for x in item if isinstance(x, str))
                    if not isinstance(item, str):
                        raise ValueError("bad item")
                    out.append(re.sub(r"\s+", " ", item).strip())
                return out
            raise ValueError("length mismatch %r" % (len(data) if isinstance(data, list) else type(data),))
        except Exception as exc:  # noqa: BLE001
            if attempt == 2:
                print("  ! batch failed", lang, texts[0][:30], exc, flush=True)
                return None
            time.sleep(1.5 * (attempt + 1))
    return None


def batches_for(texts, limit=1300):
    out, cur, size = [], [], 0
    for t in texts:
        add = len(urllib.parse.quote(t)) + 8
        if cur and size + add > limit:
            out.append(cur)
            cur, size = [], 0
        cur.append(t)
        size += add
    if cur:
        out.append(cur)
    return out


def main():
    strings = collect_strings()
    cue_texts = [c[2] for c in CUES]
    all_texts = []
    seen = set()
    for s in strings + cue_texts:
        if s not in seen:
            seen.add(s)
            all_texts.append(s)
    print(f"{len(all_texts)} strings x {len(LANGS) - 1} languages", flush=True)
    cache = load_cache()
    jobs = []
    for lang, _ in LANGS:
        if lang == "en":
            continue
        missing = [s for s in all_texts if f"{lang}\t{s}" not in cache]
        for b in batches_for(missing):
            jobs.append((lang, b))
    print(f"{len(jobs)} batches to translate", flush=True)

    def work(job):
        lang, texts = job
        res = request_batch(lang, texts)
        if res is None and len(texts) > 1:
            res = []
            for t in texts:
                one = request_batch(lang, [t])
                res.append(one[0] if one else t)
        if res is None:
            res = list(texts)
        return lang, texts, res

    done = 0
    with concurrent.futures.ThreadPoolExecutor(max_workers=5) as ex:
        for lang, texts, res in ex.map(work, jobs):
            for t, tr in zip(texts, res):
                cache[f"{lang}\t{t}"] = tr
            done += 1
            if done % 8 == 0 or done == len(jobs):
                print(f"  {done}/{len(jobs)} batches", flush=True)
                CACHE.write_text(json.dumps(cache, ensure_ascii=False, indent=0), encoding="utf-8")

    CACHE.write_text(json.dumps(cache, ensure_ascii=False, indent=0), encoding="utf-8")

    i18n_dir = PUBLIC / "i18n"
    subs_dir = PUBLIC / "video" / "subs"
    i18n_dir.mkdir(parents=True, exist_ok=True)
    subs_dir.mkdir(parents=True, exist_ok=True)

    missing_count = 0
    for lang, _ in LANGS:
        mapping = {}
        for s in all_texts:
            if lang == "en":
                tr = s
            else:
                tr = cache.get(f"{lang}\t{s}")
                if not tr:
                    tr = s
                    missing_count += 1
            tr = OVERRIDES.get(lang, {}).get(s, tr)
            if tr != s:
                mapping[s] = tr
        if lang != "en":
            (i18n_dir / f"{lang}.json").write_text(
                json.dumps(mapping, ensure_ascii=False), encoding="utf-8"
            )
        # subtitles
        lines = ["WEBVTT", ""]
        for i, (st, en, text) in enumerate(CUES, 1):
            if lang == "en":
                tr = text
            else:
                tr = cache.get(f"{lang}\t{text}") or text
            tr = OVERRIDES.get(lang, {}).get(text, tr)
            tr = re.sub(r"\s+", " ", tr).strip()
            def ts(sec):
                ms = int(round(sec * 1000))
                h, ms = divmod(ms, 3600000)
                m, ms = divmod(ms, 60000)
                s, ms = divmod(ms, 1000)
                return f"{h:02d}:{m:02d}:{s:02d}.{ms:03d}"
            lines.append(f"{i}")
            lines.append(f"{ts(st)} --> {ts(en)}")
            lines.append(tr)
            lines.append("")
        (subs_dir / f"{lang}.vtt").write_text("\n".join(lines), encoding="utf-8")

    print(f"done. missing translations: {missing_count}", flush=True)


if __name__ == "__main__":
    main()
