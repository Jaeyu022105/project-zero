"""Premultiply alpha for textures drawn with RenderType.eyes (additive, ONE/ONE blending).

Additive blending ignores alpha, so a pixel that is white but fully transparent still adds white:
the quad's square shows. Every additive texture must be premultiplied (rgb <= alpha). Pixels already
premultiplied (rgb <= alpha) are left alone, so running this twice changes nothing.

Usage: python tools/textures/premultiply.py            (all additive texture folders)
       python tools/textures/premultiply.py file.png ...
"""
import glob
import os
import sys

from PIL import Image

ROOT = os.path.join(os.path.dirname(__file__), "..", "..", "src", "main", "resources", "assets", "projectzero", "textures")
ADDITIVE_DIRS = ["entity/magic", "entity/magic/hd", "entity/fx"]


def premultiply(img):
    img = img.convert("RGBA")
    px = img.load()
    w, h = img.size
    changed = 0
    for y in range(h):
        for x in range(w):
            r, g, b, a = px[x, y]
            if max(r, g, b) > a:
                px[x, y] = (r * a // 255, g * a // 255, b * a // 255, a)
                changed += 1
    return img, changed


def run(paths):
    for p in paths:
        img, n = premultiply(Image.open(p))
        if n:
            img.save(p)
            print(f"premultiplied {os.path.relpath(p, ROOT)} ({n} px)")


if __name__ == "__main__":
    if len(sys.argv) > 1:
        run(sys.argv[1:])
    else:
        files = []
        for d in ADDITIVE_DIRS:
            files += sorted(glob.glob(os.path.join(ROOT, d, "*.png")))
        run(files)
