"""Wyvernhide armour as worn (textures/models/armor/wyvernhide_layer_1/2.png, 64x32 armour layout).

Run from the repo root:  python tools/textures/wyvernhide_armor.py [--preview out.png]

Owner 2026-12-12: the wyvern gear looked untextured (flat stripes). Matches the young wyvern's hide: overlapping
charcoal-oxblood scales on the outside of each piece, pale belly plates down the chest and shins, dark leather
straps and edging, swept horn ridges on the helm and a faint ember line along the seams.
"""
from __future__ import annotations

import random
import sys
from pathlib import Path

from PIL import Image

OUT = Path("src/main/resources/assets/projectzero/textures/models/armor")

SCALE = [(34, 24, 24), (52, 36, 34), (70, 50, 46), (92, 66, 58), (118, 88, 74)]
BELLY = [(84, 64, 50), (110, 84, 64), (134, 104, 80), (160, 128, 100), (184, 154, 122)]
LEATHER = [(40, 28, 22), (60, 42, 30), (82, 58, 40), (104, 74, 52), (124, 92, 66)]
HORN = [(120, 108, 90), (156, 142, 118), (190, 176, 150), (214, 202, 176), (234, 226, 204)]
EMBER = (232, 116, 40)

# armour boxes in the 64x32 layout: name -> (u, v, w, h, d)
LAYER1 = {"head": (0, 0, 8, 8, 8), "body": (16, 16, 8, 12, 4), "arm": (40, 16, 4, 12, 4), "boot": (0, 16, 4, 12, 4)}
LAYER2 = {"waist": (16, 16, 8, 12, 4), "leg": (0, 16, 4, 12, 4)}


def faces(u, v, w, h, d):
    return {"top": (u + d, v, w, d), "bottom": (u + d + w, v, w, d), "right": (u, v + d, d, h),
            "front": (u + d, v + d, w, h), "left": (u + d + w, v + d, d, h), "back": (u + 2 * d + w, v + d, w, h)}


def scales(img, x0, y0, w, h, rng, light=True):
    """Overlapping scale rows: each scale lit on its upper edge, shadowed where the next row tucks under."""
    for y in range(h):
        for x in range(w):
            row = y // 2
            off = (row % 2) * 1
            k = 2
            if y % 2 == 0:
                k += 1 if light else 0
            if (x + off) % 2 == 1 and y % 2 == 1:
                k -= 1                                             # gap between scales
            k += -1 if rng.random() < 0.08 else 1 if rng.random() < 0.06 else 0
            img.putpixel((x0 + x, y0 + y), SCALE[max(0, min(4, k))] + (255,))


def plates(img, x0, y0, w, h):
    for y in range(h):
        for x in range(w):
            k = 3 if y % 3 == 0 else 2 if y % 3 == 1 else 1
            if x in (0, w - 1):
                k -= 1
            img.putpixel((x0 + x, y0 + y), BELLY[max(0, k)] + (255,))


def hline(img, x0, x1, y, ramp, k=2):
    for x in range(x0, x1):
        img.putpixel((x, y), ramp[k] + (255,))


def piece(img, name, u, v, w, h, d, rng):
    F = faces(u, v, w, h, d)
    for fname, (x0, y0, fw, fh) in F.items():
        scales(img, x0, y0, fw, fh, rng, fname != "bottom")
    if name == "head":
        x0, y0, fw, fh = F["front"]
        for y in range(y0 + 4, y0 + fh):                           # open face: clear the eyes-to-chin area
            for x in range(x0 + 1, x0 + fw - 1):
                img.putpixel((x, y), (0, 0, 0, 0))
        hline(img, x0, x0 + fw, y0 + 3, LEATHER, 1)                # brow band
        img.putpixel((x0 + fw // 2 - 1, y0 + 2), EMBER + (255,))
        img.putpixel((x0 + fw // 2, y0 + 2), EMBER + (255,))
        tx, ty, tw, td = F["top"]
        for y in range(ty, ty + td):                               # horn ridge down the crown
            img.putpixel((tx + tw // 2 - 1, y), HORN[3] + (255,))
            img.putpixel((tx + tw // 2, y), HORN[1] + (255,))
        for side in ("left", "right"):                             # swept horns at the temples
            sx, sy, sw, sh = F[side]
            for i in range(4):
                img.putpixel((sx + 2 + i, sy + 1 + i // 2), HORN[3 - i // 2] + (255,))
    elif name in ("body", "waist"):
        x0, y0, fw, fh = F["front"]
        if name == "body":
            plates(img, x0 + 2, y0 + 1, fw - 4, fh - 3)            # belly plates down the chest
            for x, y in ((x0 + 1, y0), (x0 + fw - 2, y0), (x0 + 2, y0 + 1), (x0 + fw - 3, y0 + 1)):
                img.putpixel((x, y), LEATHER[2] + (255,))          # shoulder straps
            img.putpixel((x0 + fw // 2, y0 + 2), EMBER + (255,))
        hline(img, x0, x0 + fw, y0 + fh - 2, LEATHER, 2)           # belt
        hline(img, x0, x0 + fw, y0 + fh - 1, LEATHER, 1)
        bx, by, bw, bh = F["back"]
        hline(img, bx, bx + bw, by + bh - 2, LEATHER, 2)
        if name == "body":
            for y in range(by, by + bh - 2, 2):                    # spine ridge
                img.putpixel((bx + bw // 2, y), HORN[2] + (255,))
        for side in ("left", "right"):
            sx, sy, sw, sh = F[side]
            hline(img, sx, sx + sw, sy + sh - 2, LEATHER, 2)
        if name == "waist":                                        # leggings: only the belt and hip skirt show
            for fname in ("front", "back", "left", "right"):
                fx, fy, fw2, fh2 = F[fname]
                for y in range(fy, fy + fh2 - 4):
                    for x in range(fx, fx + fw2):
                        img.putpixel((x, y), (0, 0, 0, 0))
            for k in ("top", "bottom"):
                fx, fy, fw2, fh2 = F[k]
                for y in range(fy, fy + fh2):
                    for x in range(fx, fx + fw2):
                        img.putpixel((x, y), (0, 0, 0, 0))
    elif name == "arm":
        for fname in ("front", "left", "right", "back"):
            fx, fy, fw, fh = F[fname]
            hline(img, fx, fx + fw, fy + 4, LEATHER, 2)            # elbow strap
            hline(img, fx, fx + fw, fy + fh - 4, LEATHER, 1)       # bracer edge
            if fname == "left":
                img.putpixel((fx + 1, fy + 1), HORN[3] + (255,))   # shoulder spur
                img.putpixel((fx + 2, fy), HORN[2] + (255,))
        # Owner 2026-12-13: a bare hand under the sleeve read as a texture bug (skin poking out past the
        # bracer, with the wrist cap floating beyond it). The sleeve now ends in a leather glove.
        for fname in ("front", "left", "right", "back"):
            fx, fy, fw, fh = F[fname]
            for y in range(fy + 9, fy + 12):
                for x in range(fx, fx + fw):
                    k = 2 if y == fy + 9 else 1 if (x - fx + y) % 3 else 3   # cuff row, then stitched knuckles
                    img.putpixel((x, y), LEATHER[k] + (255,))
            hline(img, fx, fx + fw, fy + 9, LEATHER, 3)                    # glove cuff
        bx, by, bw, bh = F["bottom"]
        for y in range(by, by + bh):
            for x in range(bx, bx + bw):
                img.putpixel((x, y), LEATHER[1] + (255,))                  # palm
    elif name in ("boot", "leg"):
        fx, fy, fw, fh = F["front"]
        if name == "leg":
            plates(img, fx + 1, fy + 1, fw - 2, 6)                 # thigh plates
            hline(img, fx, fx + fw, fy, LEATHER, 2)
        else:
            for fname in ("front", "left", "right", "back", "top"):  # boots only cover the lower leg
                x0, y0, w0, h0 = F[fname]
                for y in range(y0, y0 + (h0 - 6 if fname != "top" else h0)):
                    for x in range(x0, x0 + w0):
                        img.putpixel((x, y), (0, 0, 0, 0))
            plates(img, fx + 1, fy + 7, fw - 2, 3)                 # shin plate
            for fname in ("front", "left", "right", "back"):
                x0, y0, w0, h0 = F[fname]
                hline(img, x0, x0 + w0, y0 + h0 - 6, LEATHER, 2)   # boot cuff
                hline(img, x0, x0 + w0, y0 + h0 - 1, LEATHER, 0)   # sole edge
            img.putpixel((fx + fw // 2, fy + fh - 6), EMBER + (255,))
            img.putpixel((fx, fy + fh - 1), HORN[3] + (255,))      # toe claw


def make(boxes, seed):
    rng = random.Random(seed)
    img = Image.new("RGBA", (64, 32), (0, 0, 0, 0))
    for name, (u, v, w, h, d) in boxes.items():
        piece(img, name, u, v, w, h, d, rng)
    return img


def main():
    OUT.mkdir(parents=True, exist_ok=True)
    l1, l2 = make(LAYER1, 11), make(LAYER2, 12)
    l1.save(OUT / "wyvernhide_layer_1.png")
    l2.save(OUT / "wyvernhide_layer_2.png")
    if "--preview" in sys.argv:
        p = Path(sys.argv[sys.argv.index("--preview") + 1])
        sheet = Image.new("RGBA", (64 * 8, 32 * 8 * 2 + 8), (150, 150, 150, 255))
        sheet.alpha_composite(l1.resize((512, 256), Image.NEAREST), (0, 0))
        sheet.alpha_composite(l2.resize((512, 256), Image.NEAREST), (0, 264))
        sheet.save(p)
    print("wrote wyvernhide_layer_1/2")


if __name__ == "__main__":
    main()
