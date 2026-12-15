"""Sinh toan bo icon app (iOS AppIcon.appiconset + Android + MIDlet) tu 1 anh nguon.

Dung: python tools/make_icons.py <duong_dan_anh_nguon>
Anh nguon nen la anh vuong (jpg/png). Icon iOS duoc xuat PNG 24bpp (khong alpha)
theo dung kich thuoc khai bao trong Media.xcassets/AppIcon.appiconset/Contents.json.
"""
import json
import os
import sys

from PIL import Image

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
ICONSET = os.path.join(ROOT, "ios", "data", "Media.xcassets", "AppIcon.appiconset")
ANDROID_ICON = os.path.join(ROOT, "android", "res", "drawable", "ic_launcher.png")
MIDLET_ICON = os.path.join(ROOT, "resources", "icon.png")


def px(size, scale):
    """Doi (size, scale) cua Xcode thanh pixel, lam tron len nhu Xcode."""
    return int(round(float(size.split("x")[0]) * int(scale.rstrip("x"))))


def main():
    if len(sys.argv) < 2:
        raise SystemExit("Thieu duong dan anh nguon")
    src_path = sys.argv[1]
    src = Image.open(src_path).convert("RGB")
    w, h = src.size
    if w != h:
        side = min(w, h)
        left = (w - side) // 2
        top = (h - side) // 2
        src = src.crop((left, top, left + side, top + side))
        print("Anh nguon khong vuong, da crop giua thanh %dx%d" % (side, side))

    with open(os.path.join(ICONSET, "Contents.json"), encoding="utf-8") as f:
        manifest = json.load(f)

    for entry in manifest["images"]:
        name = entry["filename"]
        size = px(entry["size"], entry["scale"])
        out = src.resize((size, size), Image.LANCZOS)
        # iOS: KHONG duoc co alpha channel
        out.convert("RGB").save(os.path.join(ICONSET, name), "PNG", optimize=True)
        print("ios  %-42s %dx%d" % (name, size, size))

    for path, size in ((ANDROID_ICON, 192), (MIDLET_ICON, 48)):
        out = src.resize((size, size), Image.LANCZOS).convert("RGBA")
        out.save(path, "PNG", optimize=True)
        print("%-5s %-41s %dx%d" % ("and" if "android" in path else "mid", os.path.relpath(path, ROOT), size, size))


if __name__ == "__main__":
    main()
