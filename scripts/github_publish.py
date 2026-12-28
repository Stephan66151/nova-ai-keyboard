"""Create the GitHub release with the APK + tutorial video, and the profile repo.

Uses the git credential manager token for github.com. The token is never printed.
"""
import base64
import json
import os
import subprocess
import sys
import urllib.error
import urllib.request
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
API = "https://api.github.com"
OWNER = "Stephan66151"
REPO = "nova-ai-keyboard"
SITE = "https://nova-ai-keyboard-m3kmv9-preview.freebuff.site"


def get_token():
    env = dict(os.environ, GIT_TERMINAL_PROMPT="0")
    p = subprocess.run(
        ["git", "credential", "fill"],
        input="protocol=https\nhost=github.com\n\n",
        capture_output=True, text=True, cwd=ROOT, env=env,
    )
    for line in p.stdout.splitlines():
        if line.startswith("password="):
            return line.split("=", 1)[1]
    raise SystemExit("No GitHub credential found")


TOKEN = get_token()


def api(method, url, data=None, content_type="application/json", timeout=180):
    headers = {
        "Authorization": f"Bearer {TOKEN}",
        "Accept": "application/vnd.github+json",
        "X-GitHub-Api-Version": "2022-11-28",
        "User-Agent": "nova-release-script",
        "Content-Type": content_type,
    }
    if isinstance(data, (dict, list)):
        data = json.dumps(data).encode()
    req = urllib.request.Request(url, data=data, method=method, headers=headers)
    try:
        with urllib.request.urlopen(req, timeout=timeout) as r:
            body = r.read()
            return r.status, json.loads(body) if body else None
    except urllib.error.HTTPError as e:
        body = e.read()
        try:
            return e.code, json.loads(body)
        except Exception:
            return e.code, body.decode(errors="replace")


def release():
    url = f"{API}/repos/{OWNER}/{REPO}/releases/tags/v1.0.0"
    code, rel = api("GET", url)
    if code == 404:
        body = {
            "tag_name": "v1.0.0",
            "target_commitish": "main",
            "name": "NOVA AI Keyboard 1.0.0",
            "draft": False,
            "prerelease": False,
            "body": (
                "NOVA AI Keyboard 1.0.0 - first public release.\n\n"
                "**Download:** download `NOVA-AI-Keyboard-1.0.0.apk` below and open it on an Android 8.0+ phone.\n\n"
                "**Highlights**\n"
                "- 14 AI writing tools (Grammar, Spelling, Rewrite, Paraphrase, Summarize, Expand, Shorten, AI Reply)\n"
                "- Tanglish to English, Tamil to English, English to Tamil and Mixed to English translation\n"
                "- iOS 26.4 emoji picker with search, recents, favourites and skin tones\n"
                "- 8 themes: NOVA Dark, Pure Black, Midnight Purple, Ocean Blue, Minimal Grey, Typewriter, Frosted Glass, Liquid Glass\n"
                "- Hold-to-speak voice typing with an aurora mic effect\n"
                "- Google Gemini, OpenAI or any OpenAI-compatible provider (bring your own API key)\n\n"
                "**Gemini API key guide:** see the website or the tutorial video asset below.\n"
                f"**Website:** {SITE}\n\n"
                "SHA-256 of the APK: `3c07739db6d14a1cf3fc443377d871cf4c58919afada52694c4aa87f59ebfe2a`\n\n"
                "The APK is signed with the NOVA release key. The iOS emoji font is not part of the source repo."
            ),
        }
        code, rel = api("POST", f"{API}/repos/{OWNER}/{REPO}/releases", body)
        print("create release:", code)
    else:
        print("release exists:", code)
    if code not in (200, 201):
        raise SystemExit(f"release failed: {code} {rel}")
    rel_id = rel["id"]

    code, assets = api("GET", f"{API}/repos/{OWNER}/{REPO}/releases/{rel_id}/assets")
    existing = {a["name"]: a for a in assets} if isinstance(assets, list) else {}

    uploads = [
        (Path("C:/Users/user/Downloads/NOVA-AI-Keyboard-release-1.0.0.apk"),
         "NOVA-AI-Keyboard-1.0.0.apk", "application/vnd.android.package-archive"),
        (ROOT / "docs/tutorial/nova-gemini-api-key-tutorial.mp4",
         "nova-gemini-api-key-tutorial.mp4", "video/mp4"),
    ]
    for path, name, ctype in uploads:
        if name in existing:
            print("asset exists:", name, existing[name]["browser_download_url"])
            continue
        data = path.read_bytes()
        code, res = api("POST",
                        f"https://uploads.github.com/repos/{OWNER}/{REPO}/releases/{rel_id}/assets?name={name}",
                        data, content_type=ctype, timeout=300)
        print("upload", name, "->", code, (res or {}).get("browser_download_url") if isinstance(res, dict) else res)


def put_file(owner_repo, path, content_bytes, message):
    b64 = base64.b64encode(content_bytes).decode()
    url = f"{API}/repos/{owner_repo}/contents/{path}"
    code, cur = api("GET", url)
    body = {"message": message, "content": b64, "branch": "main"}
    if code == 200 and isinstance(cur, dict) and "sha" in cur:
        body["sha"] = cur["sha"]
    code, res = api("PUT", url, body)
    print("put", owner_repo, path, "->", code)
    if code not in (200, 201):
        print("  response:", res)


def profile():
    code, info = api("GET", f"{API}/repos/{OWNER}/{OWNER}")
    if code == 404:
        code, info = api("POST", f"{API}/user/repos", {
            "name": OWNER,
            "description": "GitHub profile - Android developer, creator of NOVA AI Keyboard",
            "homepage": SITE,
            "private": False,
            "auto_init": True,
        })
        print("create profile repo:", code)
    else:
        print("profile repo exists:", code)
    if code not in (200, 201):
        raise SystemExit(f"profile repo failed: {code} {info}")

    put_file(f"{OWNER}/{OWNER}", "README.md",
             (ROOT / "github-profile/README.md").read_bytes(),
             "Professional GitHub profile README")
    put_file(f"{OWNER}/{OWNER}", "assets/nova-icon.png",
             (ROOT / "store/icon-512.png").read_bytes(),
             "Add NOVA AI Keyboard icon")
    put_file(f"{OWNER}/{OWNER}", "assets/feature-graphic.jpg",
             (ROOT / "website/public/assets/feature-graphic.jpg").read_bytes(),
             "Add NOVA AI Keyboard feature graphic")


if __name__ == "__main__":
    steps = sys.argv[1:] or ["release", "profile"]
    if "release" in steps:
        release()
    if "profile" in steps:
        profile()
