"""Build store graphics and website icons from the generated source images."""
from pathlib import Path
from PIL import Image

ROOT = Path(__file__).resolve().parent.parent
STORE = ROOT / "store"
WEB = ROOT / "website" / "public" / "assets"
WEB.mkdir(parents=True, exist_ok=True)

icon = Image.open(STORE / "icon-src.jpg").convert("RGB")
for size, path in [
    (512, STORE / "icon-512.png"),
    (512, WEB / "icon-512.png"),
    (192, WEB / "icon-192.png"),
    (64, WEB / "favicon.png"),
]:
    icon.resize((size, size), Image.LANCZOS).save(path, "PNG", optimize=True)

banner = Image.open(STORE / "banner-src.jpg").convert("RGB")
w, h = banner.size
crop_w = int(h * 1024 / 500)
left = max(0, (w - crop_w) // 2)
feature = banner.crop((left, 0, left + crop_w, h)).resize((1024, 500), Image.LANCZOS)
feature.save(STORE / "feature-graphic-1024x500.png", "PNG", optimize=True)

# 1200x630 social preview, padded from the banner.
og = Image.new("RGB", (1200, 630), "#05050c")
b = banner.resize((1200, int(h * 1200 / w)), Image.LANCZOS)
og.paste(b, (0, (630 - b.height) // 2))
og.save(WEB / "og-image.jpg", "JPEG", quality=88)

feature.save(WEB / "feature-graphic.jpg", "JPEG", quality=88)
print("assets written")
