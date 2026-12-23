"""Phase 2 round 1 gate beasts: models, textures, glow layers and previews.

Run from the repo root:  python tools/mobs/beasts.py [--preview DIR]

For each beast this writes the createBodyLayer() body into client/mob/<Name>Model.java (between the GENERATED
markers), textures/entity/<id>.png and textures/entity/<id>_glow.png (lit parts only, drawn with RenderType.eyes).

All six are our own designs (roster "Phase 2 monster roster", AGENTS.md §3):
- Crystal Gnawer: a stocky dog-sized rodent, slate-grey fur, amethyst incisors and a ridge of crystal shards.
- Lantern Crawler: a centipede of rust-red plates whose front segments glow like paper lanterns.
- Silkfang Brood: hand-sized pale spiders with a faint blue silk sheen.
- Loom Matron: a hunched ash-white spider carrying a loom frame strung with glowing web on her back.
- Tusked Rampager: a cart-sized boar with a moss mantle and a violet rift crack down its spine.
- Gravemoth: a moth with broad grey dust wings marked by pale bands and a dark "grave-slab" spot.
"""
from __future__ import annotations

import math
import random
import sys
from pathlib import Path

import numpy as np
from PIL import Image

sys.path.insert(0, str(Path(__file__).parent))
from mobmodel import Part, pack, java_layer, render, face_regions  # noqa: E402

ROOT = Path(__file__).resolve().parents[2]
JAVA_DIR = ROOT / "src/main/java/com/projectzero/client/mob"
TEX_DIR = ROOT / "src/main/resources/assets/projectzero/textures/entity"

# material: (base, highlight, shadow, pattern, glows)
MATS = {
    "fur_slate": ((96, 98, 108), (130, 132, 142), (62, 62, 72), "fur", False),
    "fur_belly": ((150, 146, 140), (178, 174, 166), (110, 106, 100), "fur", False),
    "skin_pink": ((176, 120, 120), (204, 150, 146), (128, 84, 86), "skin", False),
    "amethyst": ((156, 96, 214), (214, 170, 255), (96, 52, 150), "crystal", True),
    "eye_violet": ((220, 160, 255), (250, 230, 255), (140, 80, 200), "eye", True),
    "plate_rust": ((132, 56, 40), (170, 84, 58), (82, 32, 24), "plate", False),
    "plate_dark": ((44, 32, 34), (70, 54, 54), (24, 16, 18), "plate", False),
    "lantern": ((250, 176, 70), (255, 226, 150), (200, 110, 40), "lantern", True),
    "leg_dark": ((56, 40, 36), (84, 62, 54), (34, 22, 20), "skin", False),
    "mandible": ((190, 150, 100), (226, 196, 148), (120, 90, 60), "smooth", False),
    "eye_ember": ((255, 120, 40), (255, 210, 150), (160, 50, 10), "eye", True),
    "silk_pale": ((214, 216, 222), (240, 242, 248), (160, 164, 176), "silk", False),
    "chitin_ash": ((176, 172, 170), (210, 206, 202), (120, 114, 114), "plate", False),
    "chitin_dark": ((60, 58, 66), (88, 86, 96), (36, 34, 40), "plate", False),
    "web_glow": ((170, 230, 255), (235, 250, 255), (110, 180, 220), "web", True),
    "loom_wood": ((96, 74, 56), (126, 100, 76), (62, 46, 34), "grain", False),
    "eye_blue": ((120, 220, 255), (220, 250, 255), (40, 120, 180), "eye", True),
    "fang": ((40, 36, 44), (80, 74, 86), (20, 18, 24), "smooth", False),
    "hide_boar": ((92, 70, 56), (122, 96, 76), (60, 44, 34), "fur", False),
    "moss": ((74, 112, 52), (104, 146, 70), (46, 74, 32), "moss", False),
    "rift": ((150, 90, 255), (220, 190, 255), (90, 40, 180), "rift", True),
    "tusk": ((226, 214, 184), (246, 238, 214), (168, 154, 124), "bands", False),
    "snout": ((140, 100, 92), (170, 128, 116), (96, 66, 60), "skin", False),
    "hoof": ((46, 40, 36), (72, 64, 58), (26, 22, 20), "smooth", False),
    "eye_amber": ((255, 180, 60), (255, 232, 160), (170, 100, 20), "eye", True),
    "moth_fuzz": ((112, 106, 96), (146, 140, 128), (72, 68, 60), "fur", False),
    "wing_dust": ((132, 128, 118), (168, 164, 152), (92, 88, 80), "wing", False),
    "wing_dark": ((70, 66, 62), (96, 92, 86), (44, 42, 38), "wing", False),
    "antenna": ((190, 180, 150), (220, 212, 184), (130, 120, 96), "smooth", False),
    "eye_moth": ((200, 220, 190), (245, 255, 235), (110, 130, 100), "eye", True),
}


def paint(root: Part, tw: int, th: int, seed: int):
    rng = random.Random(seed)
    img = np.zeros((th, tw, 4), np.uint8)
    glow = np.zeros((th, tw, 4), np.uint8)

    def lerp(a, b, t):
        t = max(0.0, min(1.0, t))
        return tuple(a[i] + (b[i] - a[i]) * t for i in range(3))

    for part in root.walk():
        for b in part.boxes:
            base, hi, lo, pat, glows = MATS[b.mat]
            for fname, (u0, v0, u1, v1) in face_regions(b).items():
                iu0, iv0 = int(math.floor(u0)), int(math.floor(v0))
                iu1, iv1 = max(iu0 + 1, int(math.ceil(u1))), max(iv0 + 1, int(math.ceil(v1)))
                fw, fh = iu1 - iu0, iv1 - iv0
                side = fname in ("west", "east", "north", "south")
                for y in range(iv0, iv1):
                    for x in range(iu0, iu1):
                        if not (0 <= x < tw and 0 <= y < th):
                            continue
                        fx = (x - iu0) / max(1, fw - 1)
                        fy = (y - iv0) / max(1, fh - 1)
                        c = base
                        # light from above: top faces bright, undersides dark, sides graded
                        if fname == "top":
                            c = lerp(c, hi, 0.35)
                        elif fname == "bottom":
                            c = lerp(c, lo, 0.5)
                        elif side:
                            c = lerp(c, hi, 0.3 * (1 - fy)) if fy < 0.5 else lerp(c, lo, 0.5 * (fy - 0.5))
                        r = rng.random()
                        if pat == "fur":
                            k = (x * 3 + y * 7) % 5
                            c = lerp(c, hi, 0.3) if k == 0 else lerp(c, lo, 0.3) if k == 3 else c
                            if side and (x + y * 2) % 7 == 0:
                                c = lerp(c, lo, 0.35)
                        elif pat == "pelt":
                            # overlapping locks of hair: each lock is lit along its middle and ends in a dark point
                            lx, ly = x - iu0, y - iv0
                            row = (ly + (2 if (lx // 3) % 2 else 0)) // 5
                            down = (ly + (2 if (lx // 3) % 2 else 0)) % 5
                            mid = lx % 3 == 1
                            shade = ((lx // 3) * 7 + row * 5) % 4
                            if down == 4:
                                c = lerp(c, lo, 0.75 if mid else 0.45)
                            elif down == 3 and not mid:
                                c = lerp(c, lo, 0.6)
                            elif mid:
                                c = lerp(c, hi, 0.42 - down * 0.08)
                            c = lerp(c, hi, 0.14) if shade == 0 else lerp(c, lo, 0.18) if shade == 3 else c
                        elif pat == "plate":
                            edge = fx < 0.12 or fx > 0.88 or fy < 0.15 or fy > 0.85
                            c = lerp(c, hi, 0.45) if (edge and fy < 0.2) else lerp(c, lo, 0.4) if edge else c
                            if r < 0.06:
                                c = lerp(c, lo, 0.5)
                        elif pat == "crystal":
                            c = lerp(c, hi, 0.6) if (x - y) % 3 == 0 else lerp(c, lo, 0.3) if (x + y) % 4 == 0 else c
                        elif pat == "lantern":
                            # paper ribs: bright panels split by dark rib lines
                            rib = (x - iu0) % 3 == 0
                            c = lerp(base, lo, 0.5) if rib else lerp(base, hi, 0.5 * (1 - abs(fy - 0.5) * 2))
                        elif pat == "eye":
                            c = hi if (fx < 0.5 and fy < 0.5) else base
                        elif pat == "silk":
                            c = lerp(c, (180, 200, 230), 0.2) if (x + y) % 3 == 0 else c
                        elif pat == "web":
                            line = (x - iu0) % 3 == 0 or (y - iv0) % 3 == 0 or (x - y) % 4 == 0
                            if not line:
                                continue                       # gaps between strands are see-through
                            c = hi if (x + y) % 5 == 0 else base
                        elif pat == "grain":
                            c = lerp(c, lo, 0.3) if (x + 2 * y) % 4 == 0 else c
                        elif pat == "moss":
                            c = lerp(c, hi, 0.5) if r < 0.25 else lerp(c, lo, 0.4) if r > 0.8 else c
                        elif pat == "rift":
                            c = hi if r < 0.3 else base
                        elif pat == "bands":
                            c = lerp(c, lo, 0.35) if (y - iv0) % 3 == 0 else c
                        elif pat == "wing":
                            # pale crossband, dark slab spot and scalloped margin: our own moth pattern
                            band = abs(fx - 0.55) < 0.07
                            spot = (fx - 0.3) ** 2 + (fy - 0.45) ** 2 < 0.03
                            margin = fx > 0.9 and (y % 2 == 0)
                            c = lerp(c, (214, 208, 192), 0.6) if band else c
                            c = lerp(c, (40, 38, 36), 0.8) if spot else c
                            c = lerp(c, lo, 0.6) if margin else c
                            if r < 0.15:
                                c = lerp(c, hi, 0.3)
                        elif pat == "skin":
                            c = lerp(c, lo, 0.25) if (x + 2 * y) % 6 == 0 else c
                        jitter = rng.uniform(-4, 4)
                        c = tuple(int(max(0, min(255, v + jitter))) for v in c)
                        img[y, x] = (*c, 255)
                        if glows:
                            glow[y, x] = (*c, 255)
    return Image.fromarray(img, "RGBA"), Image.fromarray(glow, "RGBA")


# ---------------------------------------------------------------- the beasts

def legs4(body: Part, mat_up, mat_lo, mat_foot, xs, zs, top_y, up_len, lo_len, w):
    for side, s in (("left", 1), ("right", -1)):
        m = side == "right"
        for end, z in (("front", zs[0]), ("hind", zs[1])):
            up = body.add(Part(f"{side}_{end}_leg", (s * xs, top_y, z), (0, 0, 0)))
            up.box(mat_up, -w / 2, -0.5, -w / 2, w, up_len + 0.5, w, m)
            lo = up.add(Part(f"{side}_{end}_shin", (0, up_len, 0), (0, 0, 0)))
            lo.box(mat_lo, -w / 2 + 0.25, 0, -w / 2 + 0.25, w - 0.5, lo_len, w - 0.5, m)
            lo.box(mat_foot, -w / 2, lo_len - 1, -w / 2 - 0.6, w, 1, w + 0.6, m)


def gnawer() -> Part:
    root = Part("root")
    body = root.add(Part("body", (0, 17.0, 1.0), (0.08, 0, 0)))
    body.box("fur_slate", -3.5, -3.5, -5.0, 7, 6.5, 10)
    body.box("fur_belly", -2.5, 2.6, -4.0, 5, 0.8, 8)
    for i, (z, h) in enumerate(((-3.5, 3.0), (-0.5, 3.8), (2.5, 2.6))):
        sh = body.add(Part(f"shard_{i}", (0, -3.4, z), (-0.25 + i * 0.2, 0, (i - 1) * 0.15)))
        sh.box("amethyst", -0.9, -h, -0.9, 1.8, h, 1.8)
    head = body.add(Part("head", (0, -0.5, -5.0), (0, 0, 0)))
    head.box("fur_slate", -2.6, -2.5, -4.5, 5.2, 4.6, 4.8)
    head.box("skin_pink", -1.3, -0.6, -6.0, 2.6, 1.8, 1.6)            # nose
    head.box("amethyst", -1.1, 1.0, -6.0, 0.9, 2.4, 0.8)               # incisors
    head.box("amethyst", 0.2, 1.0, -6.0, 0.9, 2.4, 0.8, True)
    head.box("eye_violet", -2.65, -1.4, -3.6, 0.2, 1.0, 1.0)
    head.box("eye_violet", 2.45, -1.4, -3.6, 0.2, 1.0, 1.0, True)
    for side, s in (("left", 1), ("right", -1)):
        ear = head.add(Part(f"{side}_ear", (s * 1.8, -2.4, -1.2), (-0.2, 0, s * 0.4)))
        ear.box("skin_pink", -1.0, -2.0, -0.3, 2.0, 2.0, 0.6, side == "right")
    jaw = head.add(Part("jaw", (0, 1.8, -1.0), (0, 0, 0)))
    jaw.box("fur_belly", -1.8, 0, -3.8, 3.6, 1.0, 3.8)
    legs4(body, "fur_slate", "fur_slate", "skin_pink", 2.6, (-3.0, 3.2), 2.0, 2.2, 2.2, 2.2)
    seg, pivot = body, (0, -1.0, 5.0)
    for k in range(3):
        t = seg.add(Part(f"tail{k + 1}", pivot, (-0.3 if k == 0 else 0.15, 0, 0)))
        t.box("skin_pink", -0.5, -0.5, 0, 1.0, 1.0, 3.2)
        seg, pivot = t, (0, 0, 3.0)
    return root


def crawler() -> Part:
    root = Part("root")
    head = root.add(Part("head", (0, 21.0, -12.0), (0, 0, 0)))
    head.box("plate_rust", -2.6, -1.8, -3.5, 5.2, 3.4, 3.8)
    head.box("lantern", -2.0, -2.6, -3.0, 4.0, 1.0, 3.0)
    head.box("eye_ember", -2.65, -1.2, -3.2, 0.2, 0.8, 0.8)
    head.box("eye_ember", 2.45, -1.2, -3.2, 0.2, 0.8, 0.8, True)
    for side, s in (("left", 1), ("right", -1)):
        md = head.add(Part(f"{side}_mandible", (s * 1.4, 0.8, -3.4), (0, s * -0.3, 0)))
        md.box("mandible", -0.4, -0.4, -2.4, 0.8, 0.8, 2.6, side == "right")
        an = head.add(Part(f"{side}_antenna", (s * 1.0, -1.8, -3.2), (-0.7, s * -0.4, 0)))
        an.box("leg_dark", -0.2, -0.2, -5.0, 0.4, 0.4, 5.0, side == "right")
    prev, pivot = head, (0, 0, 0.0)
    for i in range(8):
        lit = i in (0, 1, 2, 4, 6)       # the lead lanterns are armored; dark joints between the rear ones
        w = 5.4 - max(0, i - 4) * 0.5
        seg = prev.add(Part(f"seg{i}", pivot, (0, 0, 0)))
        seg.box("plate_rust", -w / 2, -1.6, 0, w, 3.2, 3.6)
        if lit:
            seg.box("lantern", -w / 2 + 0.6, -2.5, 0.4, w - 1.2, 1.0, 2.8)
        else:
            seg.box("plate_dark", -w / 2 + 0.3, -2.0, 0.3, w - 0.6, 0.6, 3.0)
        for side, s in (("left", 1), ("right", -1)):
            lg = seg.add(Part(f"leg{i}_{side}", (s * (w / 2), 0.6, 1.8), (0, 0, s * -0.7)))
            lg.box("leg_dark", -0.3 if s > 0 else -2.7, -0.3, -0.3, 3.0, 0.6, 0.6, side == "right")
        prev, pivot = seg, (0, 0, 3.6)
    tail = prev.add(Part("tail", (0, 0, 3.4), (0.2, 0, 0)))
    for side, s in (("left", 1), ("right", -1)):
        tail.box("mandible", s * 0.8 - 0.3, -0.3, 0, 0.6, 0.6, 3.0, side == "right")
    return root


def spider_legs(body: Part, mat_up, mat_lo, n_span, y, length, thick, spread_z, prefix=""):
    for side, s in (("left", 1), ("right", -1)):
        for i in range(4):
            z = -spread_z + i * (2 * spread_z / 3)
            yaw = s * (0.7 - i * 0.45)
            up = body.add(Part(f"{prefix}{side}_leg{i}", (s * n_span, y, z), (0, yaw, s * -0.75)))
            x0 = 0 if s > 0 else -length
            up.box(mat_up, x0, -thick / 2, -thick / 2, length, thick, thick, side == "right")
            lo = up.add(Part(f"{prefix}{side}_shin{i}", (s * length, 0, 0), (0, 0, s * 1.55)))
            lo.box(mat_lo, 0 if s > 0 else -length * 1.15, -thick * 0.4, -thick * 0.4, length * 1.15,
                   thick * 0.8, thick * 0.8, side == "right")


def brood() -> Part:
    root = Part("root")
    body = root.add(Part("body", (0, 21.5, 0), (0, 0, 0)))
    body.box("silk_pale", -1.5, -1.2, -1.8, 3, 2.2, 3)                # cephalothorax
    body.box("eye_blue", -1.0, -0.9, -1.85, 2.0, 0.6, 0.2)
    body.box("fang", -0.9, 0.6, -2.4, 0.6, 1.0, 0.6)
    body.box("fang", 0.3, 0.6, -2.4, 0.6, 1.0, 0.6, True)
    ab = body.add(Part("abdomen", (0, -0.6, 1.2), (-0.3, 0, 0)))
    ab.box("silk_pale", -2.2, -2.0, 0, 4.4, 3.6, 4.6)
    ab.box("chitin_ash", -1.2, -2.2, 0.8, 2.4, 0.4, 3.0)
    spider_legs(body, "chitin_ash", "silk_pale", 1.4, 0.2, 2.8, 0.6, 1.2)
    thread = root.add(Part("thread", (0, 19.6, 1.4), (0, 0, 0)))
    thread.box("silk_pale", -0.15, -48, -0.15, 0.3, 48, 0.3)
    return root


def matron() -> Part:
    root = Part("root")
    body = root.add(Part("body", (0, 14.0, -3.0), (0.12, 0, 0)))
    body.box("chitin_ash", -5.0, -3.5, -5.0, 10, 7, 9)
    body.box("chitin_dark", -4.0, -4.2, -4.0, 8, 1, 7)
    head = body.add(Part("head", (0, 0.0, -5.0), (0.2, 0, 0)))
    head.box("chitin_ash", -3.0, -2.6, -4.2, 6, 5, 4.4)
    for i, (x, y) in enumerate(((-1.8, -1.8), (-0.6, -2.2), (0.6, -2.2), (1.8, -1.8), (-1.2, -0.8), (1.2, -0.8))):
        head.box("eye_blue", x - 0.45, y - 0.45, -4.4, 0.9, 0.9, 0.3, x > 0)
    for side, s in (("left", 1), ("right", -1)):
        fg = head.add(Part(f"{side}_fang", (s * 1.2, 2.2, -3.6), (0.3, 0, s * 0.15)))
        fg.box("fang", -0.6, 0, -0.6, 1.2, 3.4, 1.2, side == "right")
        pp = head.add(Part(f"{side}_palp", (s * 2.4, 1.4, -3.8), (-0.4, 0, s * 0.2)))
        pp.box("chitin_dark", -0.5, -0.5, -3.0, 1.0, 1.0, 3.2, side == "right")
    ab = body.add(Part("abdomen", (0, -1.5, 4.0), (-0.45, 0, 0)))
    ab.box("silk_pale", -7.0, -6.0, 0, 14, 11, 14)
    ab.box("chitin_dark", -3.0, -6.6, 2.0, 6, 0.8, 10)
    ab.box("chitin_ash", -6.0, 4.6, 2.0, 12, 1.0, 10)
    loom = ab.add(Part("loom", (0, -6.4, 6.0), (0.35, 0, 0)))
    for side, s in (("left", 1), ("right", -1)):
        loom.box("loom_wood", s * 6.0 - 0.75, -11, -0.75, 1.5, 11, 1.5, side == "right")
    loom.box("loom_wood", -7.0, -12, -1.0, 14, 1.5, 2.0)
    loom.box("loom_wood", -6.0, -1.5, -0.6, 12, 1.0, 1.2)
    web = loom.add(Part("web", (0, -6, 0), (0, 0, 0)))
    web.box("web_glow", -5.2, -5, -0.1, 10.4, 9.5, 0.2)
    spider_legs(body, "chitin_ash", "chitin_dark", 4.6, 1.0, 9.0, 1.6, 3.5)
    return root


def rampager() -> Part:
    root = Part("root")
    body = root.add(Part("body", (0, 8.0, 0), (-0.05, 0, 0)))
    body.box("hide_boar", -8.0, -7.0, -12.0, 16, 15, 24)
    body.box("moss", -7.0, -8.8, -10.0, 14, 2.4, 19)                   # moss mantle
    body.box("moss", -8.4, -6.0, -9.0, 1.4, 6, 14)
    body.box("moss", 7.0, -6.0, -9.0, 1.4, 6, 14, True)
    body.box("rift", -0.8, -9.6, -11.0, 1.6, 1.4, 21)                  # the rift crack along the spine
    for i, z in enumerate((-9, -4, 1, 6)):
        body.box("hide_boar", -1.5, -11.0 + (i % 2), z, 3, 2.4, 2.5)   # bristle crest broken by the crack
    head = body.add(Part("head", (0, 1.0, -12.0), (0.25, 0, 0)))
    head.box("hide_boar", -6.0, -6.0, -9.0, 12, 11, 9)
    head.box("snout", -3.5, -1.5, -13.0, 7, 6, 4.5)
    head.box("hoof", -2.5, 0.0, -13.2, 1.4, 1.4, 0.3)
    head.box("hoof", 1.1, 0.0, -13.2, 1.4, 1.4, 0.3, True)
    head.box("eye_amber", -6.05, -3.0, -7.0, 0.2, 1.4, 1.6)
    head.box("eye_amber", 5.85, -3.0, -7.0, 0.2, 1.4, 1.6, True)
    for side, s in (("left", 1), ("right", -1)):
        m = side == "right"
        tk = head.add(Part(f"{side}_tusk", (s * 3.6, 3.0, -11.5), (-0.25, 0, s * 0.5)))
        tk.box("tusk", -0.9, -6.5, -0.9, 1.8, 6.5, 1.8, m)
        tip = tk.add(Part(f"{side}_tusk_tip", (0, -6.3, 0), (-0.45, 0, s * -0.35)))
        tip.box("tusk", -0.6, -3.5, -0.6, 1.2, 3.5, 1.2, m)
        ear = head.add(Part(f"{side}_ear", (s * 4.5, -5.6, -3.0), (0.3, 0, s * 0.6)))
        ear.box("hide_boar", -1.4, -3.4, -0.5, 2.8, 3.4, 1.0, m)
    jaw = head.add(Part("jaw", (0, 4.6, -6.0), (0, 0, 0)))
    jaw.box("snout", -3.0, 0, -6.0, 6, 2, 6)
    legs4(body, "hide_boar", "hide_boar", "hoof", 5.0, (-7.5, 8.0), 7.0, 4.5, 5.0, 4.4)
    tail = body.add(Part("tail", (0, -5.0, 12.0), (0.6, 0, 0)))
    tail.box("hide_boar", -0.6, 0, -0.6, 1.2, 5, 1.2)
    tail.box("moss", -1.0, 4, -1.0, 2.0, 2, 2.0)
    return root


def moth() -> Part:
    root = Part("root")
    body = root.add(Part("body", (0, 16.0, 0), (0.25, 0, 0)))
    body.box("moth_fuzz", -1.6, -1.6, -3.0, 3.2, 3.2, 4.0)
    ab = body.add(Part("abdomen", (0, 0, 1.0), (-0.2, 0, 0)))
    ab.box("moth_fuzz", -1.3, -1.3, 0, 2.6, 2.6, 6.0)
    ab.box("wing_dark", -1.4, -1.0, 1.5, 2.8, 0.4, 1.0)
    head = body.add(Part("head", (0, 0, -3.0), (0, 0, 0)))
    head.box("moth_fuzz", -1.4, -1.4, -2.6, 2.8, 2.8, 2.6)
    head.box("eye_moth", -1.5, -0.8, -2.2, 0.3, 1.2, 1.2)
    head.box("eye_moth", 1.2, -0.8, -2.2, 0.3, 1.2, 1.2, True)
    for side, s in (("left", 1), ("right", -1)):
        m = side == "right"
        an = head.add(Part(f"{side}_antenna", (s * 0.7, -1.3, -2.2), (-0.9, s * -0.35, 0)))
        an.box("antenna", -0.15, -0.15, -4.5, 0.3, 0.3, 4.5, m)
        an.box("antenna", -0.8 if s > 0 else -0.6, -0.1, -4.3, 1.4, 0.2, 3.0, m)   # feathered blade
        fw = body.add(Part(f"{side}_wing", (s * 1.4, -1.2, -1.5), (0, 0, 0)))
        fw.box("wing_dust", 0 if s > 0 else -12.0, -0.1, -2.0, 12.0, 0.2, 8.5, m)
        hw = body.add(Part(f"{side}_hindwing", (s * 1.2, -0.8, 1.5), (0, 0, 0)))
        hw.box("wing_dark", 0 if s > 0 else -8.5, -0.1, 0, 8.5, 0.2, 6.5, m)
        for i in range(3):
            lg = body.add(Part(f"{side}_leg{i}", (s * 1.2, 1.4, -2.0 + i * 1.4), (0, 0, s * -0.9)))
            lg.box("antenna", 0 if s > 0 else -3.0, -0.15, -0.15, 3.0, 0.3, 0.3, m)
    return root


BEASTS = [
    # id, Java model class, builder, texture size, preview scale/center
    ("crystal_gnawer", "CrystalGnawerModel", gnawer, (64, 64), 16.0, 17),
    ("lantern_crawler", "LanternCrawlerModel", crawler, (64, 64), 10.0, 20),
    ("silkfang_brood", "SilkfangBroodModel", brood, (64, 64), 26.0, 21),
    ("loom_matron", "LoomMatronModel", matron, (128, 128), 7.0, 10),
    ("tusked_rampager", "TuskedRampagerModel", rampager, (128, 128), 7.0, 8),
    ("gravemoth", "GravemothModel", moth, (64, 64), 14.0, 16),
]


def write_java(cls: str, root: Part, tw: int, th: int):
    path = JAVA_DIR / f"{cls}.java"
    src = path.read_text(encoding="utf-8")
    a = src.index("// GENERATED-START")
    b = src.index("// GENERATED-END")
    src = src[:a] + "// GENERATED-START (tools/mobs/beasts.py)\n" + java_layer(root, tw, th) + "\n        " + src[b:]
    path.write_text(src, encoding="utf-8")


def main():
    preview = None
    if "--preview" in sys.argv:
        preview = Path(sys.argv[sys.argv.index("--preview") + 1])
        preview.mkdir(parents=True, exist_ok=True)
    for i, (mid, cls, build, (tw, th), scale, cy) in enumerate(BEASTS):
        root = build()
        used = pack(root, tw, th)
        tex, glow = paint(root, tw, th, 100 + i)
        tex.save(TEX_DIR / f"{mid}.png")
        glow.save(TEX_DIR / f"{mid}_glow.png")
        write_java(cls, root, tw, th)
        print(f"{mid}: uv rows {used}/{th}")
        if preview:
            for name, view in (("front", (35, 15)), ("side", (90, 5)), ("back", (215, 20))):
                pose = {"thread": {"scale": (0, 0, 0)}} if mid == "silkfang_brood" else {}
                render(root, tex, pose, view=view, size=(700, 560), scale=scale,
                       center=np.array([0, cy, 0], float)).save(preview / f"{mid}_{name}.png")


if __name__ == "__main__":
    main()
