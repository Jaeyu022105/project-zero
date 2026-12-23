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
import anatomy as A  # noqa: E402
from anatomy import kid, sb, lock  # noqa: E402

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
    "socket": ((16, 12, 14), (28, 22, 26), (8, 6, 8), "smooth", False),
    "lip": ((40, 30, 32), (62, 48, 50), (22, 16, 18), "smooth", False),
    "nose": ((52, 40, 42), (92, 74, 76), (28, 20, 22), "smooth", False),
    "mouth": ((138, 58, 62), (176, 88, 88), (84, 30, 36), "skin", False),
    "tongue": ((180, 88, 92), (214, 124, 122), (122, 50, 58), "skin", False),
    "ivory": ((224, 216, 194), (246, 240, 224), (166, 156, 132), "smooth", False),
    "claw": ((66, 58, 58), (112, 102, 98), (34, 28, 30), "smooth", False),
    "slate_dark": ((66, 67, 78), (96, 98, 110), (40, 40, 50), "pelt", False),
    "slate_pelt": ((98, 100, 110), (138, 140, 150), (62, 62, 74), "pelt", False),
    "belly_pelt": ((152, 148, 142), (184, 180, 172), (108, 104, 100), "pelt", False),
    "boar_pelt": ((96, 72, 57), (134, 104, 82), (58, 42, 33), "pelt", False),
    "boar_dark": ((58, 44, 38), (86, 66, 54), (34, 25, 22), "pelt", False),
    "moss_dark": ((52, 82, 40), (78, 112, 54), (32, 52, 26), "moss", False),
    "hoof": ((46, 40, 36), (72, 64, 58), (26, 22, 20), "smooth", False),
    "silk_hair": ((196, 200, 210), (232, 236, 244), (142, 148, 164), "pelt", False),
    "silk_blue": ((132, 164, 196), (178, 206, 230), (88, 114, 146), "silk", False),
    "ash_dark": ((128, 122, 124), (160, 154, 154), (84, 78, 82), "plate", False),
    "fuzz_pelt": ((116, 110, 99), (160, 154, 140), (70, 66, 58), "pelt", False),
    "fuzz_pale": ((190, 184, 166), (222, 216, 200), (138, 132, 116), "pelt", False),
    "wing_vein": ((88, 82, 74), (116, 110, 100), (58, 54, 48), "smooth", False),
    "wing_pale": ((198, 192, 174), (224, 218, 202), (150, 144, 128), "wingcell", False),
    "wing_cell": ((136, 131, 120), (172, 167, 154), (96, 92, 83), "wingcell", False),
    "wing_shade": ((74, 70, 66), (102, 98, 92), (46, 43, 40), "wingcell", False),
    "wing_grave": ((38, 35, 36), (66, 62, 62), (20, 18, 20), "wingcell", False),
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
                        elif pat == "wingcell":
                            # powdery scales in rows, a little darker towards the outer edge
                            c = lerp(c, lo, 0.35 * fy)
                            c = lerp(c, hi, 0.4) if (x + (y % 2) * 2) % 4 == 0 else lerp(c, lo, 0.3) if (x + y * 3) % 5 == 0 else c
                        elif pat == "skin":
                            c = lerp(c, lo, 0.25) if (x + 2 * y) % 6 == 0 else c
                        jitter = rng.uniform(-4, 4)
                        c = tuple(int(max(0, min(255, v + jitter))) for v in c)
                        img[y, x] = (*c, 255)
                        if glows:
                            glow[y, x] = (*c, 255)
    return Image.fromarray(img, "RGBA"), Image.fromarray(glow, "RGBA")


# ---------------------------------------------------------------- the beasts

SOFT = {"socket": "socket", "lip": "lip", "nose": "nose", "tooth": "ivory", "mouth": "mouth", "tongue": "tongue"}


def gnawer() -> Part:
    """A stocky rodent: loaf-shaped back, round cheeks, amethyst chisels, a ridge of crystal, naked paws and tail."""
    root = Part("root")
    fur, dark = "slate_pelt", "slate_dark"
    body = root.add(Part("body", (0, 17.0, 1.0), (0.08, 0, 0)))
    body.box(fur, -3.2, -3.0, -5.0, 6.4, 5.6, 5.0)
    body.box(fur, -3.7, -3.7, -1.0, 7.4, 6.6, 5.4)
    body.box(fur, -3.0, -2.8, 3.6, 6.0, 5.2, 2.0)
    body.box(dark, -2.4, -4.3, -2.6, 4.8, 1.0, 6.4)
    body.box("belly_pelt", -2.5, 2.4, -4.4, 5.0, 1.0, 8.6)
    A.coat(body, fur, 3.5, (-1.8, 0.2), (-3.6, 3.8, 5), 2.9, 1.9, 0.7, lean=0.7, out=0.2, tip=dark)
    for x, z in ((-1.4, -4.6), (1.4, -4.6), (0, -5.0)):                        # chest tuft
        lock(body, "belly_pelt", (x, 0.6, z), (0.15, 0, -x * 0.1), 1.7, 2.8, 0.8)
    for i, (z, h) in enumerate(((-3.5, 3.4), (-0.5, 4.4), (2.5, 3.0))):
        sh = body.add(Part(f"shard_{i}", (0, -3.6, z), (-0.35 - i * 0.12, 0, (i - 1) * 0.10)))
        sh.box("amethyst", -0.95, -h * 0.7, -0.95, 1.9, h * 0.75, 1.9)
        sh.box("amethyst", -0.6, -h, -0.6, 1.2, h * 0.4, 1.2)
        for s in (1, -1):
            A.shard(sh, "amethyst", (s * 0.9, 0.2, 0.3), (-0.2, 0, s * 0.65), 1.0, h * 0.62)
            A.shard(sh, "amethyst", (s * 1.5, 0.7, 1.2), (-0.5, 0, s * 1.0), 0.7, h * 0.4)
    head = body.add(Part("head", (0, -0.5, -5.0), (0, 0, 0)))
    head.box(fur, -2.5, -2.7, -3.4, 5.0, 4.4, 3.9)
    head.box(fur, -1.9, -3.2, -2.6, 3.8, 0.8, 2.8)
    head.box(fur, -1.8, -1.9, -5.0, 3.6, 3.2, 2.0)                             # blunt muzzle
    head.box("belly_pelt", -1.5, -0.6, -5.9, 3.0, 2.0, 1.4)
    head.box(dark, -0.7, -2.3, -5.3, 1.4, 0.7, 3.0)
    head.box("skin_pink", -0.8, -1.5, -6.3, 1.6, 1.1, 0.9)                     # nose
    for s in (1, -1):
        sb(head, "socket", s, 0.2, -1.1, -6.4, 0.4, 0.4, 0.3)
        A.eye(head, s, (1.55, -1.45, -3.9), 1.15, 1.15, ("socket", "eye_violet"), yaw=0.75, tilt=0.1, brow=dark, slit=None)
        for i, (y, rz) in enumerate(((-0.6, -0.2), (0.6, 0.15))):              # cheek pouches with tufts
            c = kid(head, (s * 2.1, y, -3.0), (rz, s * 0.55, 0))
            c.box(fur, -0.7, -0.8, -0.3, 1.4, 1.7, 2.6, s < 0)
            c.box(dark, -0.4, -0.5, 2.0, 0.8, 1.0, 1.2, s < 0)
        for i in range(3):                                                     # whiskers
            h = kid(head, (s * 1.4, -0.3 + i * 0.45, -5.4), (0, s * (0.35 + i * 0.12), s * (-0.2 + i * 0.2)))
            sb(h, "belly_pelt", s, 0, -0.07, -0.07, 3.4, 0.14, 0.14)
        sb(head, "amethyst", s, 0.08, 1.1, -6.0, 0.95, 1.9, 0.8)               # chisel teeth
        sb(head, "amethyst", s, 0.14, 2.8, -5.9, 0.8, 0.9, 0.45)
        sb(head, "lip", s, 0.1, 0.9, -6.05, 1.3, 0.35, 1.2)
    for side, s in A.sides():
        ear = head.add(Part(f"{side}_ear", (s * 1.8, -2.4, -1.2), (-0.2, s * -0.35, s * 0.5)))
        ear.box(dark, -1.1, -1.7, -0.25, 2.2, 2.0, 0.7, s < 0)
        ear.box(dark, -0.8, -2.4, -0.2, 1.6, 0.9, 0.6, s < 0)
        ear.box("skin_pink", -0.75, -1.9, -0.42, 1.5, 1.9, 0.3, s < 0)
        sb(ear, fur, s, 0.2, -2.0, 0.0, 0.7, 0.4, 0.6)
    jaw = head.add(Part("jaw", (0, 1.8, -1.0), (0, 0, 0)))
    jaw.box("belly_pelt", -1.6, -0.3, -3.6, 3.2, 1.2, 3.8)
    jaw.box("belly_pelt", -1.1, -0.2, -4.4, 2.2, 0.9, 1.2)
    jaw.box("mouth", -1.0, -0.45, -4.0, 2.0, 0.4, 3.0)
    jaw.box("tongue", -0.6, -0.65, -3.6, 1.2, 0.4, 2.4)
    for s in (1, -1):
        sb(jaw, "amethyst", s, 0.08, -1.3, -4.3, 0.6, 1.3, 0.5)
    for side, s in A.sides():
        p = A.named_leg(body, (f"{side}_front_leg", f"{side}_front_shin"), (s * 2.6, 1.0, -3.4), s, 4.9,
                        [(0.42, 0.5, 2.3, 1.7, 2.5, 1.8, fur), (-0.38, 0.5, 1.6, 1.1, 1.7, 1.1, dark)], base=0.08)
        lock(p[0], dark, (0, 1.4, 0.8), (0.7, 0, 0), 1.3, 1.9, 0.7)
        A.paw(p[-1], s, 1.9, 1.9, "skin_pink", "skin_pink", "claw", toes=4, h=0.8, cl=0.8)
        p = A.named_leg(body, (f"{side}_hind_leg", f"{side}_hind_shin"), (s * 2.7, 0.2, 2.9), s, 6.0,
                        [(-0.62, 0.42, 3.0, 2.2, 3.8, 2.6, fur), (0.75, 0.34, 1.9, 1.3, 2.0, 1.3, fur), (-0.4, 0.2, 1.2, 1.2, 1.3, 1.2, "skin_pink")], base=0.08)
        lock(p[0], dark, (0, 0.8, 1.6), (0.7, 0, 0), 1.8, 2.6, 0.8)
        A.paw(p[-1], s, 1.9, 2.9, "skin_pink", "skin_pink", "claw", toes=4, h=0.8, cl=0.8)
    seg, pivot = body, (0, -1.0, 5.0)
    for k in range(3):
        w = 1.5 - k * 0.3
        t = seg.add(Part(f"tail{k + 1}", pivot, (-0.3 if k == 0 else 0.15, 0, 0)))
        t.box("skin_pink", -w / 2, -w / 2, 0, w, w, 3.3)
        for i in range(3):                                                     # ringed skin
            t.box("skin_pink", -w / 2 - 0.12, -w / 2 - 0.12, 0.3 + i * 1.05, w + 0.24, w + 0.24, 0.45)
        seg, pivot = t, (0, 0, 3.0)
    A.shard(seg, "amethyst", (0, 0, 2.8), (-1.5, 0, 0), 0.8, 1.8)
    return root


def crawler() -> Part:
    root = Part("root")
    head = root.add(Part("head", (0, 21.0, -12.0), (0, 0, 0)))
    head.box("plate_rust", -2.4, -1.6, -3.0, 4.8, 3.0, 3.4)
    head.box("plate_rust", -1.8, -1.3, -3.8, 3.6, 2.4, 1.2)
    head.box("plate_dark", -2.7, -1.9, -0.9, 5.4, 1.0, 1.4)                    # collar
    head.box("lantern", -1.7, -2.6, -2.7, 3.4, 1.2, 2.6)
    for x in (-1.8, -0.25, 1.3):
        head.box("plate_dark", x, -2.8, -2.8, 0.5, 1.4, 2.8)                   # ribs of the lantern
    head.box("mouth", -0.9, 0.5, -4.0, 1.8, 0.8, 0.6)
    for s in (1, -1):
        A.eye(head, s, (1.45, -0.7, -3.7), 1.1, 0.8, ("socket", "eye_ember"), yaw=0.5, tilt=0.25, brow="plate_dark")
        sb(head, "socket", s, 2.2, -0.8, -2.4, 0.5, 0.9, 0.9)                  # a second pair, on the sides
        sb(head, "eye_ember", s, 2.45, -0.65, -2.25, 0.4, 0.6, 0.6)
        q = kid(head, (s * 2.3, 0.3, -1.4), (0, s * 0.35, s * 0.25))           # cheek plate
        sb(q, "plate_rust", s, -0.4, -0.6, -1.2, 0.8, 1.7, 2.8)
        for i in range(2):                                                     # feelers under the mouth
            f = kid(head, (s * (0.5 + i * 0.6), 1.2, -3.4), (-0.6, s * -0.15, s * -0.2))
            f.box("mandible", -0.18, 0, -0.18, 0.36, 1.3 - i * 0.3, 0.36)
    for side, s in A.sides():
        md = head.add(Part(f"{side}_mandible", (s * 1.7, 0.8, -3.0), (0, s * -0.45, 0)))
        md.box("mandible", -0.55, -0.5, -1.7, 1.1, 1.0, 2.0, s < 0)
        q = kid(md, (0, 0, -1.6), (0, s * 0.55, 0))
        q.box("mandible", -0.42, -0.4, -1.5, 0.84, 0.8, 1.6, s < 0)
        r = kid(q, (0, 0, -1.4), (0, s * 0.6, 0))
        r.box("socket", -0.28, -0.26, -1.3, 0.56, 0.52, 1.4, s < 0)
        for i in range(2):
            sb(md, "ivory", -s, 0.4, -0.2, -1.3 + i * 0.8, 0.5, 0.4, 0.4)
        an = head.add(Part(f"{side}_antenna", (s * 1.0, -1.6, -3.4), (-0.6, s * -0.45, 0)))
        an.box("leg_dark", -0.3, -0.3, -2.0, 0.6, 0.6, 2.0, s < 0)
        q = an
        for i in range(3):
            q = kid(q, (0, 0, -1.9), (0.28, s * -0.12, 0))
            w = 0.44 - i * 0.08
            q.box("leg_dark" if i % 2 else "plate_rust", -w / 2, -w / 2, -2.0, w, w, 2.1, s < 0)
        q.box("lantern", -0.3, -0.3, -2.5, 0.6, 0.6, 0.7)
    prev, pivot = head, (0, 0, 0.0)
    for i in range(8):
        lit = i in (0, 1, 2, 4, 6)
        w = 5.4 - max(0, i - 4) * 0.5
        seg = prev.add(Part(f"seg{i}", pivot, (0, 0, 0)))
        seg.box("plate_dark", -w * 0.36, -1.3, -0.3, w * 0.72, 2.6, 4.2)       # soft joint
        seg.box("plate_rust", -w / 2, -1.4, 0.2, w, 2.2, 3.2)
        seg.box("plate_rust", -w * 0.42, -1.9, 0.0, w * 0.84, 0.8, 3.5)
        seg.box("mandible", -w * 0.34, 0.7, 0.4, w * 0.68, 0.9, 2.8)           # pale underside
        seg.box("plate_dark", -w * 0.44, -2.05, 3.1, w * 0.88, 0.6, 0.7)       # raised hind edge
        if lit:
            lw = w - 1.6
            seg.box("lantern", -lw / 2, -2.9, 0.4, lw, 1.3, 2.6)
            seg.box("lantern", -lw * 0.34, -3.3, 0.8, lw * 0.68, 0.6, 1.8)
            for x in (-lw / 2 - 0.15, -0.22, lw / 2 - 0.3):
                seg.box("plate_dark", x, -3.05, 0.3, 0.45, 1.3, 2.8)
        else:
            A.scutes(seg, "plate_dark", -1.7, (0.6, 2.4, 2), w * 0.6, 0.6, spike=0.9)
        for side, s in A.sides():
            q = kid(seg, (s * w / 2, -0.6, 2.4), (0, s * 0.3, s * 0.2))         # plate horn over each leg
            sb(q, "plate_rust", s, -0.5, -0.5, -1.0, 0.9, 1.3, 2.2)
            sb(q, "plate_dark", s, -0.2, -0.2, 0.9, 0.6, 0.7, 1.0)
            A.insect_leg(seg, (f"leg{i}_{side}",), (s * (w / 2 - 0.2), 0.5, 1.8), s, (0.35 - i * 0.1),
                         [(1.5, 0.85, -0.45, "plate_rust"), (1.5, 0.65, 0.85, "leg_dark"), (1.7, 0.45, 0.6, "leg_dark")], claw="mandible")
        prev, pivot = seg, (0, 0, 3.6)
    tail = prev.add(Part("tail", (0, 0, 3.4), (0.2, 0, 0)))
    tail.box("plate_dark", -1.3, -1.0, -0.2, 2.6, 1.8, 1.4)
    for side, s in A.sides():
        q = kid(tail, (s * 0.8, 0, 1.0), (0, s * 0.35, 0))
        q.box("mandible", -0.35, -0.35, 0, 0.7, 0.7, 2.2, s < 0)
        r = kid(q, (0, 0, 2.1), (-0.2, s * -0.25, 0))
        r.box("mandible", -0.22, -0.22, 0, 0.44, 0.44, 2.2, s < 0)
    return root


def spider_legs(body: Part, mats, at_x, y, length, thick, spread_z, spines, claw, reach=(1, 1, 1, 1)):
    """Eight legs: up from the hip, over a high knee, down through a shin and a foot. reach scales each pair, so that
    all feet meet the floor when the body is tilted."""
    up, lo = mats
    for side, s in A.sides():
        for i in range(4):
            z = -spread_z + i * (2 * spread_z / 3)
            A.insect_leg(body, (f"{side}_leg{i}", f"{side}_shin{i}"), (s * at_x, y, z), s, 0.7 - i * 0.45,
                         [(length * reach[i], thick, -0.5, up), (length * 0.92 * reach[i], thick * 0.86, 1.2, lo), (length * 0.98 * reach[i], thick * 0.6, 0.52, lo)],
                         spines=spines, claw=claw)


def brood() -> Part:
    root = Part("root")
    body = root.add(Part("body", (0, 21.5, 0), (0, 0, 0)))
    body.box("silk_hair", -1.5, -1.1, -1.7, 3.0, 2.0, 3.0)
    body.box("silk_pale", -1.1, -1.6, -1.2, 2.2, 0.7, 2.0)
    body.box("silk_blue", -0.3, -1.75, -1.1, 0.6, 0.4, 2.0)
    body.box("socket", -1.3, -1.0, -1.95, 2.6, 1.1, 0.5)
    for x, y, r in ((-0.42, -0.45, 0.62), (0.42, -0.45, 0.62), (-1.0, -0.6, 0.4), (1.0, -0.6, 0.4), (-0.35, -0.98, 0.34), (0.35, -0.98, 0.34)):
        body.box("eye_blue", x - r / 2, y - r / 2, -2.15, r, r, 0.4)
    for s in (1, -1):
        c = kid(body, (s * 0.5, 0.2, -1.9), (-0.25, 0, s * 0.1))                # jaws with a fang each
        c.box("silk_blue", -0.4, -0.2, -0.45, 0.8, 1.0, 0.8, s < 0)
        c.box("fang", -0.2, 0.7, -0.4, 0.4, 0.9, 0.4, s < 0)
        q = kid(body, (s * 1.1, 0.3, -1.6), (0.1, s * -0.2, 0))                 # palps
        q.box("silk_pale", -0.22, -0.22, -1.3, 0.44, 0.44, 1.4, s < 0)
        r = kid(q, (0, 0, -1.2), (0.9, 0, 0))
        r.box("silk_blue", -0.28, -0.25, -0.9, 0.56, 0.5, 1.0, s < 0)
        lock(body, "silk_hair", (s * 1.4, -0.9, 0.2), (0.8, 0, s * -0.4), 0.7, 1.4, 0.4)
    ab = body.add(Part("abdomen", (0, -0.6, 1.2), (-0.3, 0, 0)))
    ab.box("silk_hair", -1.7, -1.6, 0, 3.4, 3.0, 4.8)
    ab.box("silk_hair", -2.2, -1.9, 0.9, 4.4, 3.4, 3.0)
    ab.box("silk_hair", -1.5, -2.4, 1.0, 3.0, 0.8, 2.8)
    for i in range(3):                                                          # chevrons down the back
        for s in (1, -1):
            q = kid(ab, (0, -2.45 + i * 0.12, 1.1 + i * 1.0), (0, s * 0.6, s * 0.1))
            sb(q, "silk_blue", s, 0, -0.15, -0.2, 1.3 - i * 0.2, 0.4, 0.45)
    A.coat(ab, "silk_pale", 2.1, (-1.0, 0.4), (0.8, 3.2, 3), 1.5, 0.9, 0.4, lean=0.8, out=0.35)
    for x in (-0.5, 0.5):
        ab.box("ash_dark", x - 0.25, 0.2, 4.6, 0.5, 0.5, 0.9)                   # spinnerets
    spider_legs(body, ("ash_dark", "silk_pale"), 1.3, 0.2, 2.15, 0.62, 1.2, "silk_hair", None)
    thread = root.add(Part("thread", (0, 19.6, 1.4), (0, 0, 0)))
    thread.box("silk_pale", -0.15, -48, -0.15, 0.3, 48, 0.3)
    return root


def matron() -> Part:
    root = Part("root")
    body = root.add(Part("body", (0, 14.0, -3.0), (0.12, 0, 0)))
    body.box("chitin_ash", -4.4, -3.0, -5.0, 8.8, 6.0, 9.0)
    body.box("chitin_ash", -5.1, -2.2, -3.8, 10.2, 4.4, 6.6)
    body.box("chitin_dark", -2.8, 2.4, -4.2, 5.6, 1.4, 7.6)
    A.scutes(body, "ash_dark", -2.8, (-4.0, 2.4, 4), 3.0, 0.9, rows=3, lean=-0.2, edge="chitin_dark", spike=0.8)
    A.coat(body, "silk_hair", 5.0, (-1.2,), (-3.4, 2.8, 5), 3.2, 1.5, 0.7, lean=0.5, out=0.5)
    head = body.add(Part("head", (0, 0.0, -5.0), (0.2, 0, 0)))
    head.box("chitin_ash", -2.9, -2.4, -3.6, 5.8, 4.6, 4.0)
    head.box("chitin_ash", -2.2, -3.0, -3.0, 4.4, 1.0, 3.0)
    head.box("socket", -2.5, -2.5, -4.0, 5.0, 2.7, 0.8)
    for x, y, r in ((-0.75, -0.95, 1.25), (0.75, -0.95, 1.25), (-2.0, -1.3, 0.8), (2.0, -1.3, 0.8), (-0.6, -2.1, 0.7), (0.6, -2.1, 0.7), (-1.6, -2.2, 0.5), (1.6, -2.2, 0.5)):
        head.box("eye_blue", x - r / 2, y - r / 2, -4.35, r, r, 0.6)
    for s in (1, -1):
        b = kid(head, (s * 1.3, -2.7, -3.9), (0.25, s * -0.2, s * -0.18))       # brow plates, like a veil drawn back
        b.box("ash_dark", -1.6, -0.6, -0.7, 3.2, 0.9, 1.6, s < 0)
        b = kid(head, (s * 2.7, -0.6, -3.0), (0, s * 0.3, s * 0.1))
        sb(b, "ash_dark", s, -0.4, -1.4, -1.0, 0.9, 3.4, 3.2)
        for i in range(3):                                                     # long pale hair falling from the crown
            lock(head, "silk_hair", (s * (1.0 + i * 0.8), -2.6 + i * 0.5, -0.6 + i * 0.3), (0.55, 0, s * (-0.25 - i * 0.25)), 1.3, 5.0 - i * 0.6, 0.6)
    for side, s in A.sides():
        fg = head.add(Part(f"{side}_fang", (s * 1.2, 1.4, -3.6), (0.12, 0, s * 0.12)))
        fg.box("chitin_dark", -1.0, -0.8, -1.1, 2.0, 2.6, 2.0, s < 0)
        fg.box("silk_hair", -0.8, -1.0, -1.35, 1.6, 1.2, 0.6, s < 0)
        q = kid(fg, (0, 1.6, -0.4), (0.3, 0, s * -0.1))
        q.box("fang", -0.5, 0, -0.5, 1.0, 1.9, 1.0, s < 0)
        q = kid(q, (0, 1.8, 0), (0.4, 0, s * -0.15))
        q.box("fang", -0.32, 0, -0.32, 0.64, 1.7, 0.64, s < 0)
        for i in range(3):
            sb(fg, "ivory", -s, 0.7, 0.2 + i * 0.6, -0.9, 0.5, 0.35, 0.5)
        pp = head.add(Part(f"{side}_palp", (s * 2.4, 1.4, -3.4), (-0.35, s * -0.2, s * 0.2)))
        pp.box("chitin_dark", -0.55, -0.55, -2.2, 1.1, 1.1, 2.4, s < 0)
        q = kid(pp, (0, 0, -2.1), (0.75, 0, 0))
        q.box("chitin_ash", -0.5, -0.5, -2.0, 1.0, 1.0, 2.2, s < 0)
        q = kid(q, (0, 0, -1.9), (0.6, 0, 0))
        q.box("chitin_dark", -0.65, -0.6, -1.5, 1.3, 1.2, 1.6, s < 0)
        for a in (-0.3, 0.3):
            kid(q, (0, 0, -1.4), (0, a, 0)).box("fang", -0.15, -0.15, -0.9, 0.3, 0.3, 1.0)
    ab = body.add(Part("abdomen", (0, -1.5, 4.0), (-0.45, 0, 0)))
    ab.box("chitin_dark", -1.6, -1.4, -1.6, 3.2, 2.8, 2.4)                      # narrow waist
    ab.box("silk_hair", -5.4, -4.6, 0, 10.8, 8.6, 3.4)
    ab.box("silk_hair", -7.0, -5.6, 2.4, 14.0, 10.4, 8.8)
    ab.box("silk_hair", -6.0, -6.6, 3.4, 12.0, 12.2, 7.0)
    ab.box("silk_hair", -5.2, -4.8, 10.6, 10.4, 8.6, 3.0)
    ab.box("silk_hair", -3.2, -3.2, 13.2, 6.4, 5.4, 1.6)
    ab.box("chitin_ash", -4.6, 5.2, 2.6, 9.2, 0.9, 8.6)
    A.scutes(ab, "chitin_dark", -6.4, (1.6, 11.0, 6), 4.6, 0.8, lean=-0.12, edge="ash_dark")
    A.coat(ab, "silk_pale", 6.9, (-3.6, -0.8, 1.8), (2.4, 11.0, 6), 3.6, 1.8, 0.7, lean=0.9, out=0.28)
    for s in (1, -1):                                                          # pale marks like a mask on her back, silk glands behind
        for i in range(3):
            q = kid(ab, (s * (3.0 + i * 0.7), -6.3 + i * 0.7, 4.2 + i * 2.4), (0, s * 0.5, s * 0.35))
            sb(q, "chitin_dark", s, -0.8, -0.5, -1.2, 1.8, 0.5, 2.6)
        q = kid(ab, (s * 1.0, 1.4, 14.2), (0.4, s * 0.25, 0))
        q.box("ash_dark", -0.6, -0.6, 0, 1.2, 1.2, 1.8, s < 0)
        q.box("web_glow", -0.3, -0.3, 1.6, 0.6, 0.6, 1.0, s < 0)
    loom = ab.add(Part("loom", (0, -6.4, 6.0), (0.35, 0, 0)))
    for side, s in A.sides():
        for i in range(3):
            q = kid(loom, (s * (6.0 + 0.25 * math.sin(i * 2)), -3.7 * i, 0), (0, 0.15 * (i - 1), s * 0.03 * (i - 1)))
            q.box("loom_wood", -0.8 + i * 0.08, -4.0, -0.8 + i * 0.08, 1.6 - i * 0.16, 4.3, 1.6 - i * 0.16, s < 0)
            q.box("silk_pale", -0.95, -0.7, -0.95, 1.9, 0.7, 1.9, s < 0)         # lashings
        q = kid(loom, (s * 5.6, 0.2, 0.2), (0.5, 0, s * 0.3))                   # foot of the frame grown into her
        q.box("loom_wood", -0.7, -0.8, -0.7, 1.4, 2.6, 1.4, s < 0)
        for i in range(4):
            sb(loom, "ivory", s, 6.6, -9.6 + i * 2.3, -0.25, 0.9, 0.45, 0.5)     # pegs
        q = kid(loom, (s * 7.0, -11.4, 0), (0, 0, s * 0.75))                    # curled beam ends
        q.box("loom_wood", -0.7, -2.6, -0.8, 1.4, 2.8, 1.6, s < 0)
        q.box("loom_wood", -0.4, -3.6, -0.5, 0.8, 1.2, 1.0, s < 0)
    loom.box("loom_wood", -7.0, -12, -1.0, 14, 1.5, 2.0)
    loom.box("loom_wood", -5.6, -12.4, -0.6, 11.2, 0.6, 1.2)
    loom.box("loom_wood", -6.0, -1.5, -0.6, 12, 1.0, 1.2)
    for i in range(7):                                                         # bundles hanging off the beam: cocooned prey
        x, l = -5.0 + i * 1.66, 1.4 + (i * 5 % 4) * 0.7
        loom.box("silk_pale", x - 0.1, -10.6, 0.7, 0.2, l, 0.2)
        if i % 2:
            loom.box("silk_hair", x - 0.6, -10.6 + l, 0.2, 1.2, 1.9, 1.2)
            loom.box("silk_pale", x - 0.4, -10.8 + l, 0.4, 0.8, 2.5, 0.8)
    web = loom.add(Part("web", (0, -6, 0), (0, 0, 0)))
    web.box("web_glow", -5.2, -5, -0.1, 10.4, 9.5, 0.2)
    for i in range(6):                                                         # strands pulled across the frame
        a = i * math.pi / 6
        kid(web, (0, -0.3, -0.2), (0, 0, a)).box("web_glow", -0.12, -4.8, -0.12, 0.24, 9.6, 0.24)
    for r in (1.4, 2.8, 4.1):
        for i in range(8):
            a = i * math.pi / 4 + 0.2
            q = kid(web, (math.cos(a) * r, -0.3 + math.sin(a) * r, -0.25), (0, 0, a))
            q.box("web_glow", -0.1, -r * 0.42, -0.1, 0.2, r * 0.84, 0.2)
    spider_legs(body, ("chitin_ash", "chitin_dark"), 4.4, 1.0, 8.6, 1.7, 3.5, "silk_hair", "fang", (0.80, 0.92, 1.04, 1.16))
    return root


def rampager() -> Part:
    root = Part("root")
    fur, dark = "boar_pelt", "boar_dark"
    body = root.add(Part("body", (0, 8.0, 0), (-0.05, 0, 0)))
    body.box(fur, -7.6, -7.4, -12.0, 15.2, 14.6, 12.0)                         # huge shoulders, falling to a lean rump
    body.box(fur, -8.2, -4.8, -10.4, 16.4, 10.4, 9.0)
    body.box(fur, -6.8, -6.2, -1.0, 13.6, 13.0, 9.0)
    body.box(fur, -7.2, -5.2, 6.0, 14.4, 11.0, 6.0)
    body.box(dark, -5.6, -4.0, 11.4, 11.2, 8.6, 1.6)
    body.box(dark, -5.2, 6.4, -11.0, 10.4, 1.8, 20.0)
    A.coat(body, fur, 7.7, (-2.0, 1.6, 4.6), (-10.6, 10.0, 7), 5.4, 3.0, 1.1, lean=0.6, out=0.16, tip=dark)
    # moss mantle: slabs of it lying over the back with ragged hanging edges, small ferns and toadstools growing in it
    body.box("moss", -6.4, -9.0, -10.4, 12.8, 2.4, 11.0)
    body.box("moss", -5.4, -8.0, -0.2, 10.8, 2.4, 9.8)
    A.rubble(body, ["moss", "moss_dark"], (-6.4, -9.0, -10.6, 12.8, 2.0, 19.0), 16, 5, (2.0, 4.4), 1.3, ("u",))
    for s in (1, -1):
        for i in range(7):
            z = -9.8 + i * 2.8
            lock(body, "moss_dark" if i % 2 else "moss", (s * (6.6 if z < 0 else 6.0), -8.0 + (0.9 if z > 0 else 0), z), (0.12, 0, s * -0.12), 0.9, 5.4 - (i * 3 % 4) * 0.8, 1.0, up=False).rot = (0.1, 0, s * -0.10)
            q = kid(body, (s * (7.0 if z < 0 else 6.4), -7.6 + (0.9 if z > 0 else 0), z), (0.1, 0, s * -0.12))
            q.box("moss" if i % 2 else "moss_dark", -0.6, 0, -1.4, 1.2, 4.4 - (i * 3 % 4) * 0.8, 2.6, s < 0)
        for z, h in ((-6.5, 2.2), (3.0, 1.7)):                                 # toadstools
            q = kid(body, (s * 4.0, -8.8, z), (-0.1, 0, s * 0.3))
            q.box("ivory", -0.4, -h, -0.4, 0.8, h, 0.8)
            q.box("snout", -1.2, -h - 0.7, -1.2, 2.4, 0.9, 2.4)
            q.box("snout", -0.8, -h - 1.2, -0.8, 1.6, 0.6, 1.6)
    # the rift crack along the spine, jagged, and the bristle crest it splits
    for i in range(8):
        z = -11.4 + i * 2.7
        q = kid(body, (0.5 * (-1) ** i, -9.4 + (1.2 if z > -1 else 0), z), (0, 0.35 * (-1) ** i, 0))
        q.box("rift", -0.6, -0.5, -0.2, 1.2, 1.2, 3.2)
    for i in range(9):
        z, h = -11.6 + i * 2.5, 6.4 - i * 0.45
        for s in (1, -1):
            lock(body, dark, (s * 1.5, -8.4 + (1.0 if z > -1 else 0), z), (-0.75, 0, s * 0.16), 1.5, h * (1.0 if i % 2 else 0.85), 1.6, up=True)
    head = body.add(Part("head", (0, 1.0, -12.0), (0.25, 0, 0)))
    head.box(fur, -5.4, -6.0, -6.4, 10.8, 10.4, 7.0)
    head.box(fur, -4.4, -6.8, -5.0, 8.8, 1.4, 5.4)
    head.box(fur, -4.4, -3.6, -8.6, 8.8, 7.6, 3.0)                             # long wedge down to the snout
    head.box(fur, -3.6, -2.4, -11.0, 7.2, 6.0, 3.0)
    head.box("snout", -3.0, -1.7, -12.8, 6.0, 5.0, 2.4)
    head.box("snout", -3.5, -2.0, -13.8, 7.0, 5.4, 1.4)                        # the flat disc
    head.box("nose", -2.9, -2.3, -14.0, 5.8, 0.7, 1.4)
    br = kid(head, (0, -4.9, -6.2), (0.42, 0, 0))
    br.box(dark, -2.0, -0.5, -6.6, 4.0, 1.4, 7.0)
    for i in range(3):
        kid(head, (0, -2.9 + i * 0.7, -8.8 - i * 1.3), (0.5, 0, 0)).box(dark, -2.6 + i * 0.2, -0.5, -0.4, 5.2 - i * 0.4, 0.9, 0.9)
    for s in (1, -1):
        sb(head, "socket", s, 0.7, -0.6, -14.0, 1.6, 1.8, 0.4)                 # nostrils with a raised rim
        sb(head, "nose", s, 0.5, -0.9, -14.1, 2.0, 0.5, 0.5)
        A.eye(head, s, (3.5, -2.9, -8.6), 1.9, 1.25, ("socket", "eye_amber"), yaw=0.45, tilt=0.38, brow=dark, slit="socket")
        sb(head, "lip", s, 2.7, 2.7, -13.0, 0.9, 1.4, 7.4)
        for i, (y, l, rz) in enumerate(((-2.6, 5.0, -0.2), (0.4, 6.0, 0.05), (3.2, 5.0, 0.35))):
            c = kid(head, (s * 5.0, y, -4.8), (-rz * 0.9, s * 0.42, 0))
            c.box(fur, -0.9, -1.6, -0.6, 1.8, 3.2, l * 0.66, s < 0)
            c.box(dark, -0.55, -1.0, l * 0.6, 1.1, 2.0, l * 0.4, s < 0)
    for side, s in A.sides():
        m = s < 0
        tk = head.add(Part(f"{side}_tusk", (s * 3.5, 3.0, -11.2), (-0.15, 0, s * 0.72)))
        tk.box("snout", -1.3, -1.2, -1.3, 2.6, 2.2, 2.6, m)
        tk.box("tusk", -1.0, -4.4, -1.0, 2.0, 4.6, 2.0, m)
        mid = kid(tk, (0, -4.2, 0), (-0.15, 0, s * -0.38))
        mid.box("tusk", -0.8, -3.2, -0.8, 1.6, 3.4, 1.6, m)
        tip = mid.add(Part(f"{side}_tusk_tip", (0, -3.0, 0), (-0.2, 0, s * -0.42)))
        tip.box("tusk", -0.55, -2.4, -0.55, 1.1, 2.6, 1.1, m)
        tip.box("ivory", -0.3, -3.6, -0.3, 0.6, 1.4, 0.6, m)
        q = kid(head, (s * 2.9, 2.4, -12.4), (0.1, 0, s * 0.95))               # a shorter upper tusk
        q.box("tusk", -0.55, -2.4, -0.55, 1.1, 2.6, 1.1, m)
        q.box("ivory", -0.3, -3.2, -0.3, 0.6, 1.0, 0.6, m)
        ear = head.add(Part(f"{side}_ear", (s * 4.3, -5.8, -2.6), (0.25, s * -0.3, s * 0.65)))
        A.ear(ear, s, fur, "snout", 3.0, 4.2, 1.1, tip=dark, tuft=dark, notch=side == "left")
    jaw = head.add(Part("jaw", (0, 4.4, -6.0), (0, 0, 0)))
    A.lower_jaw(jaw, {**SOFT, "fur": fur, "dark": dark}, 6.4, 6.4, 4.4, h=2.2, tooth_n=3, fang_h=1.2)
    A.beard(jaw, dark, (0, 1.8, -5.0), 3, 4.4, 1.2, 1.4, 1.1, 0.4)
    for side, s in A.sides():
        p = A.named_leg(body, (f"{side}_front_leg", f"{side}_front_shin"), (s * 5.0, 3.4, -7.5), s, 10.4,
                        [(0.36, 0.48, 5.6, 4.2, 6.6, 4.8, fur), (-0.30, 0.36, 3.7, 2.7, 3.9, 2.8, fur), (0.10, 0.16, 2.5, 2.7, 2.6, 2.8, dark)], base=-0.05)
        for x in (-1.2, 1.2):
            lock(p[0], dark, (x, 3.4, 2.2), (0.55, 0, 0), 2.0, 4.6, 1.0)
        A.hoof(p[-1], s, 3.6, "hoof", "hoof", h=2.4, feather=dark)
        p = A.named_leg(body, (f"{side}_hind_leg", f"{side}_hind_shin"), (s * 5.0, 2.0, 8.0), s, 11.3,
                        [(-0.40, 0.44, 5.4, 4.2, 7.4, 5.0, fur), (0.62, 0.32, 3.6, 2.6, 4.0, 2.7, fur), (-0.18, 0.22, 2.4, 2.5, 2.6, 2.6, dark)], base=-0.05)
        for x in (-1.2, 1.2):
            lock(p[0], dark, (x, 2.4, 3.0), (0.7, 0, 0), 2.0, 4.8, 1.0)
        A.hoof(p[-1], s, 3.4, "hoof", "hoof", h=2.3, feather=dark)
    tail = body.add(Part("tail", (0, -3.4, 12.6), (0.6, 0, 0)))
    tail.box(fur, -0.7, 0, -0.7, 1.4, 4.4, 1.4)
    for i in range(4):
        a = i * math.pi / 2
        lock(tail, dark, (math.sin(a) * 0.4, 3.6, math.cos(a) * 0.4), (math.cos(a) * 0.3, 0, -math.sin(a) * 0.3), 1.1, 3.6, 0.8)
    tail.box("moss", -1.0, 3.2, -1.0, 2.0, 1.2, 2.0)
    return root


def moth_wing(w: Part, s, mats, veins, spot=None):
    """Panels side by side from root to tip: (x0, width, z0, z1). Pale crossband, dark margin, a raised vein between them."""
    base, band, edge = mats
    n = len(veins)
    for i, (x, ww, z0, z1) in enumerate(veins):
        m = band if i == n - 2 and n > 3 else base
        y = -0.12 + 0.05 * (i % 2)
        sb(w, m, s, x, y, z0, ww + 0.1, 0.24, (z1 - z0) * 0.72)
        sb(w, band if i % 2 == 0 else base, s, x, y + 0.02, z0 + (z1 - z0) * 0.70, ww + 0.1, 0.22, (z1 - z0) * 0.12)
        sb(w, edge, s, x + ww * 0.08, y + 0.01, z0 + (z1 - z0) * 0.80, ww * 0.84, 0.22, (z1 - z0) * 0.20)
        sb(w, edge, s, x + ww * 0.3, y + 0.02, z1 - 0.1, ww * 0.4, 0.2, 0.7)    # scalloped edge
        sb(w, "wing_vein", s, x - 0.12, y - 0.12, z0, 0.26, 0.45, (z1 - z0) * 0.86)
    if spot:                                                                   # the grave slab: an upright stone shape
        x, z = spot
        sb(w, "wing_grave", s, x - 1.1, -0.24, z - 1.2, 2.2, 0.46, 3.0)
        sb(w, "wing_grave", s, x - 0.7, -0.24, z - 1.7, 1.4, 0.46, 0.6)
        sb(w, "wing_pale", s, x - 0.5, -0.3, z - 0.6, 1.0, 0.56, 0.35)
        sb(w, "wing_pale", s, x - 0.5, -0.3, z + 0.2, 1.0, 0.56, 0.35)


def moth() -> Part:
    root = Part("root")
    fuzz, pale = "fuzz_pelt", "fuzz_pale"
    body = root.add(Part("body", (0, 16.0, 0), (0.25, 0, 0)))
    body.box(fuzz, -1.6, -1.7, -3.0, 3.2, 3.3, 4.2)
    body.box(fuzz, -2.0, -1.2, -2.4, 4.0, 2.4, 3.0)
    for i in range(7):                                                         # thick collar of hair
        a = -2.4 + i * 0.8
        lock(body, pale if i % 2 else fuzz, (1.3 * math.sin(a), -1.3 * math.cos(a), -2.6), (-0.5, 0, a), 1.3, 1.9, 0.7, up=True)
    for s in (1, -1):
        for i in range(3):
            lock(body, fuzz, (s * (0.5 + i * 0.5), -1.5 + i * 0.3, -1.6 + i * 0.4), (-1.25, s * 0.1, s * 0.3), 0.9, 2.8, 0.6, up=True)
    ab = body.add(Part("abdomen", (0, 0, 1.0), (-0.2, 0, 0)))
    for i in range(5):                                                         # ringed, tapering
        w = 2.9 - i * 0.34
        ab.box(fuzz, -w / 2, -w / 2, i * 1.25, w, w, 1.4)
        ab.box("wing_dark" if i % 2 else pale, -w / 2 - 0.12, -w / 2 - 0.12, i * 1.25 + 0.95, w + 0.24, w + 0.24, 0.4)
    for a in (-0.5, 0.0, 0.5):
        kid(ab, (0, 0, 6.0), (0, a, 0)).box(pale, -0.4, -0.4, 0, 0.8, 0.8, 1.6)
    head = body.add(Part("head", (0, 0, -3.0), (0, 0, 0)))
    head.box(fuzz, -1.3, -1.4, -2.2, 2.6, 2.6, 2.4)
    head.box(pale, -0.9, -1.7, -1.9, 1.8, 0.8, 1.8)
    head.box(pale, -0.6, 0.2, -2.6, 1.2, 1.0, 0.8)
    for s in (1, -1):
        e = kid(head, (s * 1.15, -0.4, -1.8), (0, s * -0.55, 0))                # big faceted eyes, seen from the front
        e.box("socket", -0.8, -0.95, -0.55, 1.6, 1.9, 1.1, s < 0)
        e.box("eye_moth", -0.6, -0.75, -0.8, 1.2, 1.5, 0.5, s < 0)
        e.box("eye_moth", -0.35, -0.45, -0.95, 0.7, 0.9, 0.4, s < 0)
        q = kid(head, (s * 0.4, 0.9, -2.3), (-0.3, s * -0.2, 0))
        q.box(pale, -0.25, 0, -0.25, 0.5, 1.1, 0.5, s < 0)
    c = kid(head, (0, 0.9, -2.5), (0.2, 0, 0))                                 # coiled tongue
    c.box("nose", -0.15, 0, -0.9, 0.3, 0.3, 1.0)
    c.box("nose", -0.15, 0, -1.1, 0.3, 1.2, 0.3)
    c.box("nose", -0.15, 0.9, -0.9, 0.3, 0.3, 0.8)
    c.box("nose", -0.15, 0.4, -0.4, 0.3, 0.7, 0.3)
    for side, s in A.sides():
        an = head.add(Part(f"{side}_antenna", (s * 0.7, -1.3, -1.8), (-0.8, s * -0.5, 0)))
        an.box("antenna", -0.18, -0.18, -4.6, 0.36, 0.36, 4.7, s < 0)
        for i in range(6):                                                     # comb of a feathered antenna
            l = 1.6 * math.sin(math.pi * (0.2 + i * 0.13))
            for k in (1, -1):
                q = kid(an, (0, 0, -0.8 - i * 0.62), (0, k * 0.5, 0))
                sb(q, "antenna", k, 0, -0.09, -0.13, l, 0.18, 0.26)
        fw = body.add(Part(f"{side}_wing", (s * 1.4, -1.2, -1.5), (0, 0, 0)))
        sb(fw, "fuzz_pelt", s, -0.3, -0.4, -1.2, 2.2, 0.9, 2.2)
        moth_wing(fw, s, ("wing_cell", "wing_pale", "wing_shade"),
                  ((0.0, 2.4, -1.2, 4.6), (2.4, 2.4, -1.7, 5.6), (4.8, 2.4, -2.1, 6.4), (7.2, 2.0, -2.4, 6.6), (9.2, 1.6, -2.4, 5.4), (10.8, 1.4, -2.2, 3.4)), (5.6, 1.6))
        for i, (x, l, z) in enumerate(((0, 4.2, -1.5), (4.0, 4.2, -2.1), (8.0, 4.0, -2.5))):
            sb(fw, "wing_vein", s, x, -0.35, z, l, 0.6, 0.6)
        hw = body.add(Part(f"{side}_hindwing", (s * 1.2, -0.8, 1.5), (0, 0, 0)))
        moth_wing(hw, s, ("wing_shade", "wing_pale", "wing_grave"),
                  ((0.0, 2.0, 0.0, 5.6), (2.0, 2.0, -0.2, 6.8), (4.0, 1.9, 0.0, 6.6), (5.9, 1.5, 0.4, 5.2), (7.4, 1.1, 0.9, 3.6)))
        for i in range(3):
            l = body.add(Part(f"{side}_leg{i}", (0, 0, 0), (0, 0, 0)))
            A.insect_leg(l, (), (s * 1.0, 1.2, -2.0 + i * 1.3), s, 0.5 - i * 0.5,
                         [(1.4, 0.5, 0.3, fuzz), (1.5, 0.36, 0.55, "antenna"), (1.2, 0.26, 0.5, "antenna")])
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
        while True:   # grow the texture until every box's UVs fit
            try:
                used = pack(root, tw, th)
                break
            except SystemExit:
                tw, th = (tw * 2, th) if tw <= th else (tw, th * 2)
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
