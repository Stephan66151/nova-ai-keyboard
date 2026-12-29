"""Publish NOVA AI Keyboard 1.1.0 on GitHub: release assets + profile README.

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
SITE = "https://nova-ai-keyboard-m3kmv9.freebuff.site"
VERSION = "1.1.0"
TAG = "v" + VERSION
APK_SHA = "5f34f454eeda9f3e67914552310156c580e76c51a52a5f8d2b742c85b5ad5f28"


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


def api(method, url, data=None, content_type="application/json", timeout=300):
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
    url = f"{API}/repos/{OWNER}/{REPO}/releases/tags/{TAG}"
    code, rel = api("GET", url)
    if code == 404:
        body = {
            "tag_name": TAG,
            "target_commitish": "main",
            "name": f"NOVA AI Keyboard {VERSION}",
            "draft": False,
            "prerelease": False,
            "body": (
                f"NOVA AI Keyboard {VERSION} - languages update.\n\n"
                "**Download:** download `NOVA-AI-Keyboard-1.1.0.apk` below and open it on an Android 8.0+ phone.\n\n"
                "**New in 1.1.0**\n"
                "- Translate to any language: pick a target language in Translate and tap Translate to <language>\n"
                "- 40 languages for translation and NOVA Live Voice (20+ new: Gujarati, Punjabi, Odia, Urdu, Nepali, Sinhala, Indonesian, Malay, Vietnamese, Filipino, Turkish, Russian, Ukrainian, Polish, Dutch, Portuguese, Italian, Greek, Hebrew, Persian, Swedish, Czech, Romanian, Swahili)\n\n"
                "**Highlights**\n"
                "- 21 AI tools and 8 tones, preview with Insert / Reject\n"
                "- Tanglish to English, Tamil to English, English to Tamil, Mixed to English\n"
                "- iOS emoji picker, 8 themes, hold-to-speak voice typing with live translation\n"
                "- Your own Google Gemini, OpenAI or OpenAI-compatible key, encrypted with Android Keystore\n\n"
                f"**Website (always online):** {SITE}\n"
                "**Tutorial video:** `nova-gemini-api-key-tutorial.mp4` below\n"
                "**UGC short ad:** `nova-ugc-ad.mp4` below\n\n"
                f"SHA-256 of the APK: `{APK_SHA}`\n\n"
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
        (Path("C:/Users/user/Downloads/NOVA-AI-Keyboard-release-1.1.0.apk"),
         "NOVA-AI-Keyboard-1.1.0.apk", "application/vnd.android.package-archive"),
        (Path("C:/Users/user/Downloads/NOVA-AI-Keyboard-release-1.1.0.aab"),
         "NOVA-AI-Keyboard-1.1.0.aab", "application/octet-stream"),
        (ROOT / "docs/tutorial/nova-gemini-api-key-tutorial.mp4",
         "nova-gemini-api-key-tutorial.mp4", "video/mp4"),
        (ROOT / "docs/ugc/nova-ugc-ad.mp4",
         "nova-ugc-ad.mp4", "video/mp4"),
    ]
    for path, name, ctype in uploads:
        if name in existing:
            print("asset exists:", name, existing[name]["browser_download_url"])
            continue
        data = path.read_bytes()
        code, res = api("POST",
                        f"https://uploads.github.com/repos/{OWNER}/{REPO}/releases/{rel_id}/assets?name={name}",
                        data, content_type=ctype, timeout=600)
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


def replace_asset(asset_name, path, ctype):
    code, rel = api("GET", f"{API}/repos/{OWNER}/{REPO}/releases/tags/{TAG}")
    if code != 200:
        raise SystemExit(f"release not found: {code}")
    rel_id = rel["id"]
    code, assets = api("GET", f"{API}/repos/{OWNER}/{REPO}/releases/{rel_id}/assets")
    for a in assets if isinstance(assets, list) else []:
        if a["name"] == asset_name:
            code, _ = api("DELETE", f"{API}/repos/{OWNER}/{REPO}/releases/assets/{a['id']}")
            print("delete old", asset_name, "->", code)
    code, res = api("POST",
                    f"https://uploads.github.com/repos/{OWNER}/{REPO}/releases/{rel_id}/assets?name={asset_name}",
                    Path(path).read_bytes(), content_type=ctype, timeout=600)
    print("upload", asset_name, "->", code, (res or {}).get("browser_download_url") if isinstance(res, dict) else res)


def ugc_asset():
    replace_asset("nova-ugc-ad.mp4", ROOT / "docs/ugc/nova-ugc-ad.mp4", "video/mp4")


def profile():
    put_file(f"{OWNER}/{OWNER}", "README.md",
             (ROOT / "github-profile/README.md").read_bytes(),
             "Update profile for NOVA AI Keyboard 1.1.0 (40 languages, 21 AI tools)")


if __name__ == "__main__":
    steps = sys.argv[1:] or ["release", "profile"]
    if "release" in steps:
        release()
    if "profile" in steps:
        profile()
    if "ugc" in steps:
        ugc_asset()
