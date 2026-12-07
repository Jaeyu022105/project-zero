"""Mutated plants: Snapjaw, Spitbloom, Thornwalker, Rift-vine and the poison seed (DESIGN-DOCUMENT §22f, §23e).

Run from the repo root:  python tools/mobs/plants.py [--preview DIR]

Writes the createBodyLayer() bodies into client/mob/<Name>Model.java (between the GENERATED markers) and
textures/entity/<name>.png (+ <name>_glow.png where something glows).

  Snapjaw      0.85 blocks. Hidden, a round leafy bush on a knot of roots. Revealed, the bush splits into two
               leaf-covered jaws on a stubby stalk, wine-red inside with rows of pale thorn teeth.
  Spitbloom    1.25 blocks. A thick ribbed stem with broad leaves at its foot, topped by a swollen seed pod in
               a ring of spotted mauve petals; the pod's puckered mouth spits seeds.
  Thornwalker  2.35 blocks. A gaunt thornwood: a twisted black-green trunk bristling with thorns, legs of
               bundled roots, long whip-arms of thorny cane, a thorn crown with two ember eyes. Rooted, it sits
               low with its roots spread and arms wrapped round itself like a thicket.
  Rift-vine    1.8 blocks. Three vines grow from a corrupted bulb on rift-cracked ground: violet-black with
               glowing magenta veins, the tallest ending in a hooked thorn bud that lashes.
  Poison seed  a spiked green-violet seed with a glowing tip.
"""
from __future__ import annotations

import math
import random
import sys
from pathlib import Path

import numpy as np
from PIL import Image

sys.path.insert(0, str(Path(__file__).parent))
from mobmodel import Part, pack, face_regions, java_layer, render, world_transforms, point  # noqa: E402

ROOT = Path(__file__).resolve().parents[2]
MOB = ROOT / "src/main/java/com/projectzero/client/mob"
TEXDIR = ROOT / "src/main/resources/assets/projectzero/textures/entity"

PAL = {
    "leaf": ((62, 112, 48), (94, 148, 70), (34, 70, 28)),
    "leaf_dark": ((40, 84, 40), (60, 108, 56), (22, 50, 22)),
    "stem": ((86, 120, 56), (118, 150, 80), (52, 80, 34)),
    "root": ((104, 82, 58), (132, 108, 80), (66, 50, 34)),
    "maw": ((120, 30, 44), (160, 56, 70), (70, 14, 24)),
    "tooth": ((226, 218, 190), (244, 240, 220), (170, 160, 130)),
    "petal": ((170, 110, 160), (204, 150, 196), (110, 64, 104)),     # mauve, dark-spotted
    "pod": ((150, 160, 70), (186, 196, 100), (96, 106, 40)),
    "thorn_bark": ((44, 52, 38), (66, 76, 54), (24, 28, 20)),        # black-green thornwood
    "thorn": ((170, 150, 110), (200, 184, 146), (116, 98, 66)),
    "rift": ((52, 28, 70), (80, 48, 104), (28, 12, 40)),             # violet-black corrupted vine
    "vein": ((230, 70, 200), (255, 150, 240), (150, 30, 130)),       # glowing magenta
    "ground": ((70, 56, 64), (96, 80, 90), (40, 30, 36)),           # rift-cracked earth
    "eye": ((250, 140, 40), (255, 210, 120), (120, 40, 10)),
    "seed": ((96, 140, 60), (130, 176, 86), (60, 90, 36)),
}
GLOWS = {"vein", "eye"}


# ------------------------------------------------------------------ Snapjaw

def snapjaw() -> Part:
    root = Part("root")
    base = root.add(Part("base", (0, 24, 0), (0, 0, 0)))
    base.box("root", -4.0, -2.5, -4.0, 8, 2.5, 8)
    for i, ry in enumerate((0.3, 1.9, 3.4, 5.0)):
        r = base.add(Part(f"root_{i}", (0, -0.8, 0), (0.25, ry, 0)))
        r.box("root", -0.9, -0.6, -8.0, 1.8, 1.4, 5.0)
    stalk = base.add(Part("stalk", (0, -2.0, 0), (0, 0, 0)))
    stalk.box("stem", -2.2, -1.5, -2.2, 4.4, 4.5, 4.4)                # reaches down into the roots so it can rise
    # the bush: a lower jaw cupped upward and an upper jaw dome hinged at the back
    lower = stalk.add(Part("lower_jaw", (0, -1.5, 0), (0, 0, 0)))
    lower.box("leaf", -6.5, -3.0, -6.5, 13, 3.2, 13)
    lower.box("leaf_dark", -7.0, -1.2, -6.0, 14, 1.8, 12)
    lower.box("maw", -5.5, -3.2, -5.5, 11, 0.4, 11)                    # tongue-red floor of the mouth
    for i, x in enumerate((-4.5, -2.2, 0.0, 2.2, 4.5)):
        lower.box("tooth", x - 0.5, -4.4, -6.0, 1.0, 1.4, 1.0)         # front row
    for z in (-3.5, -1.0, 1.5, 4.0):
        lower.box("tooth", -6.0, -4.2, z - 0.5, 1.0, 1.2, 1.0)
        lower.box("tooth", 5.0, -4.2, z - 0.5, 1.0, 1.2, 1.0, True)
    upper = lower.add(Part("upper_jaw", (0, -3.0, 6.0), (0, 0, 0)))     # hinge at the back edge
    upper.box("leaf", -6.8, -6.5, -12.8, 13.6, 6.5, 13.6)
    upper.box("leaf_dark", -5.5, -8.0, -11.5, 11, 1.6, 11)
    upper.box("leaf", -3.5, -9.2, -9.0, 7, 1.4, 7)
    upper.box("maw", -5.8, -0.4, -12.2, 11.6, 0.4, 12)
    for i, x in enumerate((-4.5, -2.2, 0.0, 2.2, 4.5)):
        upper.box("tooth", x - 0.5, -0.2, -12.4, 1.0, 1.4, 1.0)
    for z in (-10.0, -7.5, -5.0, -2.5):
        upper.box("tooth", -6.3, -0.2, z, 1.0, 1.2, 1.0)
        upper.box("tooth", 5.3, -0.2, z, 1.0, 1.2, 1.0, True)
    upper.box("leaf_dark", -7.6, -4.6, -10.5, 1.2, 4.0, 8.0)          # bulges that round the bush off
    upper.box("leaf_dark", 6.4, -4.6, -10.0, 1.2, 4.0, 8.0, True)
    upper.box("leaf", -5.0, -5.0, -13.6, 10.0, 4.0, 1.0)
    lower.box("leaf", -7.4, -2.6, -5.0, 0.8, 2.4, 10.0)
    lower.box("leaf", 6.6, -2.6, -5.0, 0.8, 2.4, 10.0, True)
    for i, (x, z, rx, rz) in enumerate(((-5.0, -9.0, -0.3, 0.6), (4.5, -4.0, 0.2, -0.7), (0.0, -2.0, 0.6, 0.1),
                                         (-3.0, -3.0, 0.3, 0.5))):
        lf = upper.add(Part(f"leaf_{i}", (x, -6.0, z), (rx, 0, rz)))   # loose leaves that make it a bush
        lf.box("leaf" if i % 2 else "leaf_dark", -2.0, -0.6, -3.0, 4.0, 0.6, 6.0)
    return root


# ------------------------------------------------------------------ Spitbloom

def spitbloom() -> Part:
    root = Part("root")
    base = root.add(Part("base", (0, 24, 0), (0, 0, 0)))
    base.box("root", -3.5, -2.0, -3.5, 7, 2, 7)
    for i, ry in enumerate((0.0, 1.6, 3.1, 4.7)):
        lf = base.add(Part(f"leaf_{i}", (0, -1.5, 0), (0.45, ry + 0.3, 0)))
        lf.box("leaf", -2.5, -0.5, -9.0, 5.0, 0.6, 8.0)
        lf.box("leaf_dark", -0.4, -0.7, -8.5, 0.8, 0.4, 7.5)           # midrib
    seg, piv = base, (0, -1.5, 0)
    for i, (w, h, rx) in enumerate(((3.4, 4.5, 0.05), (3.0, 4.5, -0.08), (2.7, 4.0, 0.06))):
        st = seg.add(Part("stem" if i == 0 else f"stem_{i + 1}", piv, (rx, 0, 0)))
        st.box("stem", -w / 2, -h, -w / 2, w, h, w)
        st.box("leaf_dark", -w / 2 - 0.2, -h + 0.5, -0.4, 0.4, h - 1, 0.8)  # ribs
        seg, piv = st, (0, -h + 0.2, 0)
    head = seg.add(Part("head", piv, (0, 0, 0)))
    head.box("pod", -3.5, -7.0, -3.5, 7, 7, 7)
    head.box("pod", -2.6, -8.2, -2.6, 5.2, 1.4, 5.2)
    head.box("leaf_dark", -3.8, -1.2, -3.8, 7.6, 1.4, 7.6)            # sepals
    mouth = head.add(Part("mouth", (0, -4.0, -3.5), (0, 0, 0)))
    mouth.box("pod", -2.0, -2.0, -2.0, 4, 4, 2.2)
    mouth.box("maw", -1.0, -1.0, -2.2, 2, 2, 0.4)
    for i in range(6):
        a = i * math.pi / 3
        pt = head.add(Part(f"petal_{i}", (math.sin(a) * 3.4, -2.0, -math.cos(a) * 3.4), (0.9, -a + math.pi, 0)))
        pt.box("petal", -2.2, -0.3, 0, 4.4, 0.6, 6.0)
    return root


# ------------------------------------------------------------------ Thornwalker

def thornwalker() -> Part:
    root = Part("root")
    hips = root.add(Part("hips", (0, 9.0, 0.5), (0, 0, 0)))
    hips.box("root", -3.6, -2.0, -2.8, 7.2, 4.0, 5.6)
    for side, s in (("left", 1), ("right", -1)):
        m = side == "right"
        th = hips.add(Part(f"{side}_thigh", (s * 2.3, 1.5, 0), (-0.2, 0, s * -0.1)))
        th.box("root", -1.6, -0.5, -1.6, 3.2, 8.0, 3.2, m)
        th.box("thorn_bark", -1.9, 2.0, 0.6, 1.2, 4.0, 1.4, m)
        sh = th.add(Part(f"{side}_shin", (0, 7.4, 0), (0.35, 0, 0)))
        sh.box("root", -1.3, 0, -1.3, 2.6, 7.4, 2.6, m)
        ft = sh.add(Part(f"{side}_foot", (0, 7.0, 0), (-0.15, 0, 0)))
        ft.box("root", -1.6, 0, -1.6, 3.2, 1.2, 3.2, m)
        for i, ry in enumerate((0.0, 0.8 * s, -0.8 * s, 3.14)):
            toe = ft.add(Part(f"{side}_toe_{i}", (0, 0.6, 0), (0.1, ry, 0)))
            toe.box("root", -0.5, -0.4, -4.4, 1.0, 1.0, 3.6, m)
    torso = hips.add(Part("torso", (0, -2.0, 0), (0.18, 0, 0)))
    torso.box("thorn_bark", -3.2, -10.0, -2.6, 6.4, 10, 5.2)
    torso.box("thorn_bark", -2.0, -11.0, -1.6, 4.0, 2.0, 3.2)
    chest = torso.add(Part("chest", (0, -10.0, 0), (0.12, 0, -0.08)))   # a twist in the trunk
    chest.box("thorn_bark", -4.4, -8.0, -3.0, 8.8, 8, 6.0)
    head = chest.add(Part("head", (0, -8.0, -0.6), (-0.25, 0, 0)))
    head.box("thorn_bark", -2.8, -5.0, -3.0, 5.6, 5.4, 5.4)
    head.box("eye", -2.0, -3.2, -3.1, 1.4, 0.9, 0.2)
    head.box("eye", 0.6, -3.2, -3.1, 1.4, 0.9, 0.2, True)
    head.box("thorn_bark", -3.0, -4.0, -3.4, 6.0, 0.8, 0.8)             # brow ridge
    for i, (x, z, rx, rz, h) in enumerate(((0, 0, -0.2, 0, 6), (-2.0, 0.5, -0.1, -0.6, 5), (2.0, 0.5, -0.1, 0.6, 5),
                                            (-1.0, 2.0, -0.8, -0.3, 4), (1.2, 2.0, -0.8, 0.3, 4))):
        cr = head.add(Part(f"crown_{i}", (x, -4.6, z), (rx, 0, rz)))    # thorn crown
        cr.box("thorn_bark", -0.6, -h, -0.6, 1.2, h, 1.2)
        cr.box("thorn", -0.35, -h - 1.2, -0.35, 0.7, 1.4, 0.7)
    # thorns all over the trunk
    k = 0
    for part, spots in ((torso, ((-3.2, -3, 0, 0, 0, 1.1), (3.2, -6, -1, 0, 0, -1.1), (0, -8, -2.6, -1.1, 0, 0),
                                 (1.5, -2, 2.6, 1.1, 0, 0), (-2.0, -7, 2.6, 1.0, 0, 0.4))),
                        (chest, ((-4.4, -5, 0, 0, 0, 1.1), (4.4, -3, 1, 0, 0, -1.1), (-1.5, -6, -3.0, -1.1, 0, 0),
                                 (2.0, -2, -3.0, -1.0, 0, -0.3), (0, -7, 3.0, 1.1, 0, 0), (-3.0, -1, 3.0, 1.0, 0, 0.5)))):
        for x, y, z, rx, ry, rz in spots:
            t = part.add(Part(f"thorn_{k}", (x, y, z), (-rx, ry, -rz)))
            t.box("thorn", -0.7, -1.6, -0.7, 1.4, 1.6, 1.4)
            t.box("thorn", -0.4, -3.4, -0.4, 0.8, 1.8, 0.8)
            k += 1
    for side, s in (("left", 1), ("right", -1)):
        m = side == "right"
        arm = chest.add(Part(f"{side}_arm", (s * 4.8, -6.5, 0), (-0.25, 0, s * -0.15)))
        arm.box("thorn_bark", -1.3, -1.0, -1.3, 2.6, 9.0, 2.6, m)
        arm.add(Part(f"{side}_arm_thorn", (s * 1.3, 4.0, 0), (0, 0, s * 1.1))).box("thorn", -0.4, -2.0, -0.4, 0.8, 2.0, 0.8, m)
        seg, piv = arm, (0, 8.6, 0)
        for i in range(3):                                                # the whip: three tapering canes
            w = 2.0 - i * 0.45
            c = seg.add(Part(f"{side}_whip_{i}", piv, (-0.15, 0, 0)))
            c.box("thorn_bark", -w / 2, 0, -w / 2, w, 6.5, w, m)
            c.add(Part(f"{side}_whip_thorn_{i}", (0, 3.0, -w / 2), (1.0, 0, 0))).box("thorn", -0.35, -1.6, -0.35, 0.7, 1.6, 0.7, m)
            seg, piv = c, (0, 6.3, 0)
    fit(root, 2.35 * 16)
    return root


def fit(root: Part, target_px: float):
    """Scales the tree about the ground so the top of the head (not the thorn crown) is target_px high."""
    tr = world_transforms(root, {})
    top = min(point(tr, p.name, (b.x, b.y, b.z))[1] for p in root.walk() if p.name in tr and not
              p.name.startswith("crown") for b in p.boxes)
    k = target_px / (24.0 - top)
    for p in root.walk():
        px, py, pz = p.pivot
        p.pivot = (round(px * k, 2), round(24.0 + (py - 24.0) * k, 2) if p in root.children else round(py * k, 2),
                   round(pz * k, 2))
        for b in p.boxes:
            b.x, b.y, b.z, b.w, b.h, b.d = (round(c * k, 2) for c in (b.x, b.y, b.z, b.w, b.h, b.d))


# ------------------------------------------------------------------ Rift-vine

def rift_vine() -> Part:
    root = Part("root")
    base = root.add(Part("base", (0, 24, 0), (0, 0, 0)))
    base.box("ground", -6.0, -1.0, -6.0, 12, 1.0, 12)                   # cracked, corrupted earth
    base.box("vein", -5.0, -1.05, -0.3, 10, 0.1, 0.6)                  # glowing cracks
    base.box("vein", -0.3, -1.05, -5.0, 0.6, 0.1, 6)
    bulb = base.add(Part("bulb", (0, -1.0, 0), (0, 0, 0)))
    bulb.box("rift", -3.6, -4.0, -3.6, 7.2, 4.0, 7.2)
    bulb.box("rift", -2.6, -5.4, -2.6, 5.2, 1.6, 5.2)
    bulb.box("vein", -3.65, -3.0, -1.0, 0.1, 2.0, 2.0)
    bulb.box("vein", 3.55, -2.5, 0.0, 0.1, 1.6, 1.6)
    for i, (x, z, n, rz, rx, main) in enumerate(((0.0, -0.5, 5, 0.05, -0.08, True), (-2.2, 1.5, 4, 0.35, 0.15, False),
                                                  (2.4, 1.2, 4, -0.4, 0.2, False))):
        seg, piv = bulb, (x, -5.0, z)
        name = "vine_main" if main else f"vine_{i}"
        for k in range(n):
            w = (2.6 if main else 2.0) - k * (0.25 if main else 0.3)
            h = 3.8 if main else 3.4
            v = seg.add(Part(f"{name}_{k}", piv, (rx if k == 0 else 0.0, 0, rz if k == 0 else 0.0)))
            v.box("rift", -w / 2, -h, -w / 2, w, h, w)
            v.box("vein", -w / 2 - 0.05, -h + 0.6, -0.3, 0.1, h - 1.2, 0.6)
            if k % 2 == 1:
                v.add(Part(f"{name}_thorn_{k}", (w / 2, -h / 2, 0), (0, 0, 1.1))).box("thorn", -0.3, -1.4, -0.3, 0.6, 1.4, 0.6)
            seg, piv = v, (0, -h + 0.2, 0)
        if main:
            bud = seg.add(Part("bud", piv, (0, 0, 0)))
            bud.box("rift", -1.8, -4.0, -1.8, 3.6, 4.0, 3.6)
            bud.box("vein", -1.0, -3.0, -1.9, 2.0, 2.0, 0.1)
            hook = bud.add(Part("hook", (0, -4.0, 0), (-0.9, 0, 0)))
            hook.box("thorn", -0.6, -3.0, -0.6, 1.2, 3.0, 1.2)
            hook.add(Part("hook_tip", (0, -3.0, 0), (-0.9, 0, 0))).box("thorn", -0.4, -2.0, -0.4, 0.8, 2.0, 0.8)
        else:
            seg.add(Part(f"{name}_tip", piv, (0, 0, 0))).box("thorn", -0.4, -2.0, -0.4, 0.8, 2.0, 0.8)
    return root


# ------------------------------------------------------------------ poison seed

def seed() -> Part:
    root = Part("root")
    s = root.add(Part("seed", (0, 0, 0), (0, 0, 0)))
    s.box("seed", -1.5, -1.5, -2.0, 3, 3, 4)
    s.box("rift", -1.0, -1.0, -2.6, 2, 2, 0.8)
    s.box("vein", -0.5, -0.5, -3.0, 1, 1, 0.5)
    for i, (rx, ry) in enumerate(((0, 0), (1.57, 0), (0, 1.57), (0.8, 0.8))):
        s.add(Part(f"spike_{i}", (0, 0, 0.5), (rx, ry, 0.785))).box("thorn", -0.3, -2.6, -0.3, 0.6, 5.2, 0.6)
    return root


# ------------------------------------------------------------------ painter

def paint(root: Part, tw: int, th: int, seed_: int):
    rng = random.Random(seed_)
    img = np.zeros((th, tw, 4), np.uint8)
    glow = np.zeros((th, tw, 4), np.uint8)

    def lerp(a, b, t):
        t = max(0.0, min(1.0, t))
        return tuple(a[i] + (b[i] - a[i]) * t for i in range(3))

    for part in root.walk():
        for b in part.boxes:
            base, hi, lo = PAL[b.mat]
            for fname, (u0, v0, u1, v1) in face_regions(b).items():
                iu0, iv0 = int(math.floor(u0)), int(math.floor(v0))
                iu1, iv1 = max(iu0 + 1, int(math.ceil(u1))), max(iv0 + 1, int(math.ceil(v1)))
                fw, fh = iu1 - iu0, iv1 - iv0
                side = fname in ("west", "east", "north", "south")
                for y in range(iv0, iv1):
                    for x in range(iu0, iu1):
                        fx, fy = (x - iu0) / max(1, fw - 1), (y - iv0) / max(1, fh - 1)
                        if b.mat.startswith("leaf"):
                            q = rng.random()
                            c = hi if q > 0.72 else lo if q < 0.2 else base
                            if (x + y) % 4 == 0:
                                c = lerp(c, lo, 0.35)                    # leaf edges overlapping
                        elif b.mat == "petal":
                            c = lerp(hi, base, fy)
                            if rng.random() < 0.12:
                                c = (90, 40, 80)                          # dark spots
                        elif b.mat in ("root", "thorn_bark", "rift", "stem"):
                            c = lo if (x * 3 + (y // 3)) % 7 == 0 else base
                            if side:
                                c = lerp(c, hi, 0.3 * (1 - fy)) if fy < 0.5 else lerp(c, lo, 0.3 * (fy - 0.5))
                            if b.mat == "rift" and rng.random() < 0.06:
                                c = PAL["vein"][2]                       # specks of the corruption
                                glow[y, x] = (120, 20, 100, 255)
                        elif b.mat in ("vein", "eye"):
                            c = hi if rng.random() < 0.4 else base
                            glow[y, x] = (*[int(v) for v in c], 255)
                        elif b.mat == "maw":
                            c = lerp(base, lo, fy * 0.8)
                            if rng.random() < 0.1:
                                c = hi
                        elif b.mat == "ground":
                            c = base if rng.random() > 0.3 else (hi if rng.random() > 0.5 else lo)
                        else:
                            c = lerp(hi, lo, fy * 0.7) if side else hi
                        c = tuple(q + rng.uniform(-4, 4) for q in c)
                        if 0 <= x < tw and 0 <= y < th:
                            img[y, x] = (*[int(max(0, min(255, q))) for q in c], 255)
    return Image.fromarray(img, "RGBA"), Image.fromarray(glow, "RGBA")


def write_java(path: Path, root: Part, tw: int, th: int):
    layer = java_layer(root, tw, th)
    src = path.read_text()
    a = src.index("// GENERATED-START")
    b = src.index("// GENERATED-END")
    path.write_text(src[:a] + "// GENERATED-START (tools/mobs/plants.py)\n" + layer + "\n        " + src[b:])


MODELS = {
    # name: (builder, java class, tex size, has glow, preview scale)
    "snapjaw": (snapjaw, "SnapjawModel", (128, 64), False, 16.0),
    "spitbloom": (spitbloom, "SpitbloomModel", (64, 64), False, 14.0),
    "thornwalker": (thornwalker, "ThornwalkerModel", (64, 64), True, 9.0),
    "rift_vine": (rift_vine, "RiftVineModel", (64, 64), True, 12.0),
    "poison_seed": (seed, "PoisonSeedModel", (32, 32), True, 30.0),
}


def main():
    out = None
    if "--preview" in sys.argv:
        out = Path(sys.argv[sys.argv.index("--preview") + 1])
        out.mkdir(parents=True, exist_ok=True)
    tiles = []
    for i, (name, (fn, cls, (tw, th), has_glow, sc)) in enumerate(MODELS.items()):
        root = fn()
        while True:
            try:
                rows = pack(root, tw, th)
                break
            except SystemExit:
                th *= 2
        tex, glow = paint(root, tw, th, 60 + i)
        tex.save(TEXDIR / f"{name}.png")
        if has_glow:
            glow.save(TEXDIR / f"{name}_glow.png")
        write_java(MOB / f"{cls}.java", root, tw, th)
        tr = world_transforms(root, {})
        top = min(point(tr, p.name, (bx.x, bx.y + (0 if True else 0), bx.z))[1] for p in root.walk() if p.name in tr for bx in p.boxes)
        print(f"{name}: texture {tw}x{th}, uv rows {rows}, height {(24 - top) / 16:.2f} blocks")
        if out:
            center = np.array([0, 0 if name == "poison_seed" else 24 - (24 - top) / 2, 0], float)
            tiles.append(render(root, tex, {}, view=(35, 12), size=(380, 420), scale=sc, center=center,
                                ground=name != "poison_seed"))
    if out:
        sheet = Image.new("RGB", (380 * len(tiles), 420))
        for i, t in enumerate(tiles):
            sheet.paste(t, (i * 380, 0))
        sheet.save(out / "plants.png")


if __name__ == "__main__":
    main()
