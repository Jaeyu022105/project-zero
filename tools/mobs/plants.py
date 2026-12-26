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
import anatomy as A  # noqa: E402
from anatomy import around, blob, drum, kid, lock, sb  # noqa: E402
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
PAL.update({
    "leaf_lit": ((96, 146, 62), (134, 186, 88), (58, 98, 40)),
    "root_dark": ((74, 56, 40), (98, 76, 56), (44, 32, 22)),
    "gum": ((168, 62, 78), (206, 100, 112), (108, 30, 44)),
    "petal_dark": ((124, 66, 118), (156, 96, 150), (76, 36, 74)),
    "pod_dark": ((108, 120, 48), (138, 150, 72), (66, 76, 28)),
    "stem_dark": ((60, 88, 40), (84, 114, 56), (36, 56, 24)),
    "bark_lit": ((66, 76, 54), (92, 104, 74), (40, 46, 32)),
    "hollow": ((14, 16, 12), (24, 26, 20), (6, 8, 6)),
    "rift_dark": ((32, 16, 44), (52, 28, 68), (16, 6, 24)),
    "rift_lit": ((84, 46, 112), (118, 74, 150), (50, 24, 70)),
})
GLOWS = {"vein", "eye"}


def leaf(p, mats, at, rot, w, l, curl=0.35, rib=True, up=False):
    """A leaf in two joints with a midrib; hangs from `at` (or stands on it), its tip curling away."""
    q = kid(p, at, rot)
    d = -1 if up else 1
    q.box(mats[0], -w * 0.36, min(0, d * l * 0.3), -0.2, w * 0.72, l * 0.3, 0.4)
    q.box(mats[0], -w / 2, min(d * l * 0.18, d * l * 0.62), -0.22, w, l * 0.44, 0.44)
    e = kid(q, (0, d * l * 0.58, 0), (curl * d, 0, 0))
    e.box(mats[0], -w * 0.36, min(0, d * l * 0.26), -0.18, w * 0.72, l * 0.26, 0.38)
    e.box(mats[1], -w * 0.16, min(d * l * 0.2, d * l * 0.44), -0.15, w * 0.32, l * 0.24, 0.32)
    if rib:
        q.box(mats[1], -w * 0.07, min(0, d * l * 0.6), 0.12, w * 0.14, l * 0.6, 0.25)
    return q


def thorn(p, at, rot, h, w=0.9, mat="thorn"):
    """A thorn that swells at the foot and hooks a little at the tip; stands on `at`."""
    q = kid(p, at, rot)
    q.box(mat, -w / 2, -h * 0.45, -w / 2, w, h * 0.5, w)
    q.box(mat, -w * 0.33, -h * 0.75, -w * 0.33, w * 0.66, h * 0.35, w * 0.66)
    kid(q, (0, -h * 0.72, 0), (0.35, 0, 0)).box(mat, -w * 0.17, -h * 0.34, -w * 0.17, w * 0.34, h * 0.34, w * 0.34)
    return q


def root_arm(p, mat, at, rot, segs, bend=0.35):
    """A root crawling out along +z in tapering joints, each dipping towards the floor."""
    q, pv, r = p, at, rot
    for i, (l, w) in enumerate(segs):
        q = kid(q, pv, r)
        q.box(mat, -w / 2, -w / 2, -0.3, w, w, l + 0.3)
        q.box("root_dark", -w * 0.28, -w * 0.62, 0, w * 0.4, w * 0.3, l * 0.85)
        pv, r = (0, 0.05, l), (-bend if i == 0 else bend * 0.8, 0.25 * (-1) ** i, 0)
    return q


# ------------------------------------------------------------------ Snapjaw

def snapjaw() -> Part:
    L, D, H = "leaf", "leaf_dark", "leaf_lit"
    root = Part("root")
    base = root.add(Part("base", (0, 24, 0), (0, 0, 0)))
    drum(base, "root", 3.6, -2.4, 2.4, "root_dark", 7)                       # a gnarled stool of roots
    for i, ry in enumerate((0.3, 1.9, 3.4, 5.0)):
        r = base.add(Part(f"root_{i}", (0, -1.6, 0), (0, ry, 0)))
        root_arm(r, "root", (0, 0, 2.6), (-0.1, 0, 0), ((3.2, 2.0), (3.0, 1.4), (2.2, 0.9)))
        root_arm(r, "root", (0.6, 0.6, 2.4), (-0.05, 0.75, 0), ((2.4, 1.3), (2.2, 0.8)))
    stalk = base.add(Part("stalk", (0, -2.0, 0), (0, 0, 0)))
    drum(stalk, "stem", 2.3, -1.5, 4.5, "stem_dark", 8)                      # reaches down into the roots so it can rise
    for i, q in around(stalk, 6, 2.3, -1.0, 0.7):
        leaf(q, (L, D), (0, 0, 0), (0, 0, 0), 2.0, 2.6)
    # the bush: a lower jaw cupped upward and an upper jaw dome hinged at the back
    lower = stalk.add(Part("lower_jaw", (0, -1.5, 0), (0, 0, 0)))
    for w, d in ((6.2, 4.2), (4.2, 6.2), (5.5, 5.5)):
        lower.box(L, -w, -2.9, -d, 2 * w, 2.9, 2 * d)
        lower.box("gum", -w * 0.97, -3.2, -d * 0.97, 2 * w * 0.97, 0.5, 2 * d * 0.97)       # fleshy lips
    lower.box(D, -4.6, -0.2, -4.6, 9.2, 1.2, 9.2)
    lower.box("maw", -4.6, -3.4, -4.4, 9.2, 0.4, 9.0)
    tongue = kid(lower, (0, -3.4, 3.6), (0.06, 0, 0))                          # a furrowed tongue with sticky beads
    for k, (w, z) in enumerate(((4.2, -2.6), (3.8, -5.0), (2.8, -6.8))):
        tongue.box("gum", -w / 2, -0.7 + k * 0.1, z, w, 0.8, 2.8)
        tongue.box("maw", -0.25, -0.85 + k * 0.1, z, 0.5, 0.3, 2.6)
        for sg in (1, -1):
            sb(tongue, "pod", sg, w * 0.28, -1.0 + k * 0.1, z + 0.6, 0.6, 0.5, 0.6)
    for i in range(13):                                                        # hooked teeth round the rim, long and short
        a = math.pi + (i - 6) * 0.38
        h = 2.2 if i % 2 == 0 else 1.4
        thorn(lower, (math.sin(a) * 5.4, -3.1, math.cos(a) * 5.4), (0.25, a, 0), h, 0.95, "tooth")
    for n, r, y, l, w, mats in ((12, 6.0, -2.6, 3.6, 3.4, (L, D)), (11, 5.6, -0.9, 3.0, 3.2, (D, L)), (8, 4.2, 0.4, 2.0, 2.6, (D, L))):
        for i, q in around(lower, n, r, y, 0.55 + 0.1 * (y > -1)):
            leaf(q, mats if i % 3 else (H, L), (0, 0, 0), (0, 0, 0.12 * (-1) ** i), w, l, 0.3)
    upper = lower.add(Part("upper_jaw", (0, -3.0, 6.0), (0, 0, 0)))             # hinge at the back edge
    dome_ = kid(upper, (0, 0, -6.0))
    for w, d in ((6.4, 4.3), (4.3, 6.4), (5.6, 5.6)):
        dome_.box(L, -w, -4.4, -d, 2 * w, 4.0, 2 * d)
        dome_.box("gum", -w * 0.96, -0.5, -d * 0.96, 2 * w * 0.96, 0.5, 2 * d * 0.96)
        dome_.box(D, -w * 0.82, -6.6, -d * 0.82, 2 * w * 0.82, 2.4, 2 * d * 0.82)
        dome_.box(L, -w * 0.52, -8.2, -d * 0.52, 2 * w * 0.52, 1.8, 2 * d * 0.52)
    dome_.box("maw", -4.5, -0.1, -4.6, 9.0, 0.3, 9.0)
    for k in range(4):                                                          # a ribbed palate and a dark gullet
        dome_.box("gum", -3.6 + k * 0.4, 0.1, -4.0 + k * 1.9, 7.2 - k * 0.8, 0.45, 0.7)
    dome_.box("hollow", -1.6, 0.05, 3.2, 3.2, 0.4, 1.4)
    for i in range(13):
        a = math.pi + (i - 6) * 0.38 + 0.19
        h = 2.4 if i % 2 == 0 else 1.5
        q = kid(dome_, (math.sin(a) * 5.6, 0, math.cos(a) * 5.6), (math.pi, 0, 0))
        thorn(q, (0, 0, 0), (0.15, -a, 0), h, 0.95, "tooth")
    for n, r, y, l, w, tilt, mats in ((13, 6.2, -2.2, 3.4, 3.3, 0.35, (L, D)), (12, 6.1, -4.2, 3.6, 3.4, 0.6, (D, L)),
                                      (10, 4.9, -6.2, 3.6, 3.3, 0.85, (L, D)), (8, 3.2, -7.7, 3.4, 3.0, 1.15, (D, H)), (5, 1.0, -8.6, 2.8, 2.4, 1.35, (H, L))):
        for i, q in around(dome_, n, r, y, tilt, a0=y):
            leaf(q, mats if i % 4 else (H, L), (0, 0, 0), (0.12 * ((i * 5) % 3 - 1), 0, 0.14 * (-1) ** i), w, l * (0.88 + 0.12 * (i % 3)), 0.3)
    for i, (x, z, rx, rz) in enumerate(((-5.0, -9.0, -0.3, 0.6), (4.5, -4.0, 0.2, -0.7), (0.0, -2.0, 0.6, 0.1), (-3.0, -3.0, 0.3, 0.5))):
        lf = upper.add(Part(f"leaf_{i}", (x * 0.8, -7.2, z), (rx, 0, rz)))       # loose sprigs that stir in the wind
        lf.box("root", -0.25, -2.6, -0.25, 0.5, 2.8, 0.5)
        for k in range(4):
            leaf(lf, (H, L) if k % 2 else (L, D), (0, -0.7 - k * 0.55, 0), (-0.75, k * 1.7, 0), 1.7, 2.6 - k * 0.2, 0.3, up=True)
    for x, z in ((2.6, -8.6), (-2.2, -5.2), (3.4, -3.6)):                       # a few bright berries as bait
        q = kid(upper, (x, -8.0, z))
        for k in range(3):
            blob(q, "maw", math.sin(k * 2.1) * 0.7, -0.4 - 0.3 * k, math.cos(k * 2.1) * 0.7, 0.65)
    return root


# ------------------------------------------------------------------ Spitbloom

def spitbloom() -> Part:
    root = Part("root")
    base = root.add(Part("base", (0, 24, 0), (0, 0, 0)))
    drum(base, "root", 3.0, -2.0, 2.0, "root_dark", 8)
    for i, q in around(base, 5, 2.4, -1.1, 0, a0=0.6):
        root_arm(q, "root", (0, 0, 0), (-0.12, 0, 0), ((2.4, 1.5), (2.4, 1.0), (1.6, 0.6)), 0.3)
    for i, ry in enumerate((0.0, 1.6, 3.1, 4.7)):                               # broad ribbed leaves, saw-edged, tips on the floor
        lf = base.add(Part(f"leaf_{i}", (0, -1.7, 0), (0.45, ry + 0.3, 0)))
        a = kid(lf, (0, 0, -1.5), (-0.95, 0, 0))
        a.box("leaf", -1.3, -0.2, -3.6, 2.6, 0.5, 3.8)
        c = kid(a, (0, 0, -3.4), (0.5, 0, 0))
        c.box("leaf", -2.5, -0.2, -4.0, 5.0, 0.5, 4.2)
        e = kid(c, (0, 0, -3.8), (0.55, 0, 0))
        e.box("leaf", -1.8, -0.2, -2.4, 3.6, 0.45, 2.6)
        e.box("leaf_dark", -0.8, -0.18, -3.8, 1.6, 0.4, 1.6)
        for q, l in ((a, 3.6), (c, 4.0), (e, 3.0)):
            q.box("leaf_lit", -0.3, -0.5, -l, 0.6, 0.45, l)                      # midrib
        for sg in (1, -1):
            for k in range(4):                                                  # side veins and teeth
                kid(c, (sg * 0.2, -0.3, -0.4 - k), (0, sg * 0.9, 0)).box("leaf_lit", -0.12, -0.1, -2.6, 0.24, 0.25, 2.6)
                kid(c, (sg * 2.4, 0, -0.5 - k), (0, sg * -0.7, 0)).box("leaf_dark", -0.4, -0.15, -0.9, 0.8, 0.4, 0.9)
    seg, piv = base, (0, -1.5, 0)
    for i, (w, h, rx) in enumerate(((3.4, 4.5, 0.05), (3.0, 4.5, -0.08), (2.7, 4.0, 0.06))):
        st = seg.add(Part("stem" if i == 0 else f"stem_{i + 1}", piv, (rx, 0, 0)))
        drum(st, "stem", w * 0.52, -h - 0.1, h + 0.4, "stem_dark", 7)
        drum(st, "stem_dark", w * 0.6, -h - 0.1, 0.8)                             # a node where the leaves sprang
        for k in range(2):
            leaf(st, ("leaf", "leaf_lit"), (0, -h + 0.4, 0), (-0.95, 1.2 + i * 1.3 + k * 2.9, 0), 2.0 - i * 0.25, 4.4 - i * 0.6, 0.6, up=True)
        for k in range(3):
            a = 0.5 + k * 2.1 + i
            thorn(st, (math.sin(a) * w * 0.5, -h * (0.25 + 0.2 * k), math.cos(a) * w * 0.5), (-1.15, a, 0), 1.3, 0.6)
        seg, piv = st, (0, -h + 0.2, 0)
    head = seg.add(Part("head", piv, (0, 0, 0)))
    for y, r, h in ((-1.4, 2.6, 1.4), (-3.0, 3.5, 1.8), (-5.4, 3.9, 2.6), (-7.0, 3.2, 1.8), (-8.0, 2.2, 1.2), (-8.6, 1.1, 0.8)):
        drum(head, "pod", r, y, h)                                              # a swollen, seamed pod
    for i, q in around(head, 8, 3.6, -5.4, 0, a0=0.39):
        q.box("pod_dark", -0.3, -0.4, -0.1, 0.6, 3.2, 0.5)
        kid(q, (0, -0.2, 0.1), (0.75, 0, 0)).box("pod_dark", -0.26, -2.4, -0.2, 0.52, 2.6, 0.5)
    for i, q in around(head, 7, 0.7, -8.4, -0.5):                                  # withered stigma on the crown
        q.box("petal_dark", -0.2, -1.8, -0.2, 0.4, 1.9, 0.4)
        q.box("tooth", -0.3, -2.3, -0.3, 0.6, 0.6, 0.6)
    for i, q in around(head, 8, 2.4, -1.0, 1.05):                                 # sepals
        leaf(q, ("leaf_dark", "leaf"), (0, 0, 0), (0, 0, 0), 2.0, 3.6, -0.5)
    for k in range(9):                                                          # blisters full of seed
        a, y = 0.8 + k * 0.62, -3.0 - (k * 5 % 4)
        blob(head, "pod_dark" if k % 2 else "pod", math.sin(a) * 3.6, y, -math.cos(a) * 3.6 if k > 2 else math.cos(a) * 3.6, 0.8)
    mouth = head.add(Part("mouth", (0, -4.0, -3.5), (0, 0, 0)))
    for w, h in ((2.0, 1.3), (1.3, 2.0), (1.7, 1.7)):
        mouth.box("pod", -w, -h, -1.8, 2 * w, 2 * h, 2.2)
        mouth.box("pod_dark", -w * 0.85, -h * 0.85, -2.6, 2 * w * 0.85, 2 * h * 0.85, 1.0)
    mouth.box("maw", -1.0, -1.0, -2.75, 2.0, 2.0, 0.4)
    mouth.box("hollow", -0.6, -0.6, -2.85, 1.2, 1.2, 0.4)
    for i in range(8):                                                          # puckered lips
        a = i * math.pi / 4
        kid(mouth, (math.sin(a) * 1.35, -math.cos(a) * 1.35, -2.5), (0, 0, a)).box("gum", -0.55, -0.5, -1.0, 1.1, 1.0, 1.4)
    for x, l in ((-0.5, 1.5), (0.35, 2.2)):                                      # spittle
        kid(mouth, (x, 1.3, -3.0), (0.05, 0, 0)).box("pod", -0.2, 0, -0.2, 0.4, l, 0.4)
    for i in range(6):
        a = i * math.pi / 3
        pt = head.add(Part(f"petal_{i}", (math.sin(a) * 3.0, -1.7, -math.cos(a) * 3.0), (0.9, -a + math.pi, 0)))
        pt.box("petal", -1.3, -0.25, -0.4, 2.6, 0.5, 2.2)
        m = kid(pt, (0, 0, 1.6), (-0.1, 0, 0))
        m.box("petal", -2.3, -0.25, 0, 4.6, 0.5, 2.8)
        t = kid(m, (0, 0, 2.6), (-0.7, 0, 0))                                     # the tip rolls back
        t.box("petal", -1.8, -0.22, 0, 3.6, 0.45, 1.5)
        t.box("petal_dark", -1.0, -0.2, 1.3, 2.0, 0.4, 1.0)
        for q, l in ((pt, 1.8), (m, 2.7), (t, 1.7)):
            q.box("petal_dark", -0.25, -0.42, 0, 0.5, 0.35, l)
        for sg in (1, -1):
            kid(m, (sg * 2.2, 0, 0.2), (0, 0, sg * -0.5)).box("petal_dark", -0.3 if sg > 0 else -0.7, -0.2, 0, 1.0, 0.4, 2.2)
            sb(m, "petal_dark", sg, 0.9, -0.36, 0.8, 0.6, 0.3, 0.6)
        inner = kid(head, (math.sin(a + 0.52) * 2.6, -1.2, -math.cos(a + 0.52) * 2.6), (0.35, -a - 0.52 + math.pi, 0))   # an under-ring of dark petals
        inner.box("petal_dark", -1.4, -0.2, 0, 2.8, 0.4, 3.6)
        kid(inner, (0, 0, 3.4), (-0.6, 0, 0)).box("petal_dark", -0.9, -0.18, 0, 1.8, 0.36, 1.8)
    return root


# ------------------------------------------------------------------ Thornwalker

def thornwalker() -> Part:
    B, BL, R, RD = "thorn_bark", "bark_lit", "root", "root_dark"
    root = Part("root")
    hips = root.add(Part("hips", (0, 9.0, 0.5), (0, 0, 0)))
    drum(hips, R, 3.4, -2.2, 4.2, RD, 9)
    for i, q in around(hips, 9, 3.0, 0.8, 0.14, squash=0.8):                      # a ragged kilt of rootlets and leaves
        l = 3.6 + (i * 5 % 4)
        lock(q, RD if i % 2 else R, (0, 0, 0), (0, 0, 0), 1.0, l, 0.6)
        leaf(q, ("leaf_dark", "leaf"), (0.7, -0.4, 0.2), (0.2, 0.2, 0.2), 1.8, 2.8)
    for side, s in (("left", 1), ("right", -1)):
        th = hips.add(Part(f"{side}_thigh", (s * 2.3, 1.5, 0), (-0.2, 0, s * -0.1)))
        for i, (x, z, w, rz, rx, l) in enumerate(((0, 0, 2.4, 0, 0, 8.0), (0.9, -0.9, 1.3, 0.09, 0.1, 7.8), (-0.9, 0.8, 1.3, -0.08, -0.1, 7.6),
                                                  (0.9, 0.9, 1.1, 0.12, -0.12, 6.6), (-0.8, -0.9, 1.0, -0.1, 0.12, 7.2))):   # strands wound into a leg
            q = kid(th, (s * x, -0.6, z), (rx, 0, s * rz))
            q.box(R if i % 2 == 0 else RD, -w / 2, 0, -w / 2, w, l, w)
        blob(th, RD, s * 0.2, 7.2, -0.4, 1.7)                                      # knuckle of a knee
        thorn(th, (s * 0.2, 7.0, -1.6), (1.1, 0, 0), 2.0)
        thorn(th, (s * 1.6, 3.0, 0), (0, 0, s * 1.1), 1.8)
        for i in range(2):
            kid(th, (s * 0.2, 1.6 + i * 2.6, -1.5), (0, 0, 0.5 * (-1) ** i)).box(RD, -1.7, -0.35, -0.3, 3.4, 0.7, 0.6)   # a binding root
        sh = th.add(Part(f"{side}_shin", (0, 7.4, 0), (0.35, 0, 0)))
        for i, (x, z, w, rz, rx, l) in enumerate(((0, 0, 1.9, 0, 0, 7.4), (0.7, -0.7, 1.1, -0.06, -0.06, 7.2), (-0.7, 0.7, 1.1, 0.06, 0.06, 7.0), (0.6, 0.8, 0.9, -0.1, 0.1, 6.4))):
            kid(sh, (s * x, -0.2, z), (rx, 0, s * rz)).box(R if i % 2 == 0 else RD, -w / 2, 0, -w / 2, w, l, w)
        thorn(sh, (0, 3.2, 1.1), (-1.2, 0, 0), 1.6)
        ft = sh.add(Part(f"{side}_foot", (0, 7.0, 0), (-0.15, 0, 0)))
        blob(ft, R, 0, 0.2, 0, 1.6, 0.7)
        for i, ry in enumerate((0.0, 0.8 * s, -0.8 * s, 3.14)):
            toe = ft.add(Part(f"{side}_toe_{i}", (0, 0.4, 0), (0.1, ry, 0)))        # root toes that grip the soil
            l = 2.4 if i < 3 else 1.8
            toe.box(R, -0.65, -0.65, -1.0 - l, 1.3, 1.2, l)
            t2 = kid(toe, (0, -0.1, -0.9 - l), (0.22, 0.12 * (i - 1), 0))
            t2.box(RD, -0.45, -0.4, -1.7, 0.9, 0.9, 1.9)
            t2.box("thorn", -0.25, -0.1, -2.5, 0.5, 0.5, 1.0)
            kid(toe, (0.3, -0.1, -1.4), (0.1, -0.7, 0)).box(RD, -0.3, -0.2, -1.8, 0.6, 0.6, 1.8)
    torso = hips.add(Part("torso", (0, -2.0, 0), (0.18, 0, 0)))
    drum(torso, B, 2.9, -10.0, 10.4)
    A.bark(torso, BL, 5.2, 9.6, 4.8, 11, -10.0, 5, B)
    for i in range(3):                                                            # vines wound round the waist, leaves on them
        q = kid(torso, (0, -2.2 - i * 2.9, 0), (0.08, 0, 0.32 * (-1) ** i))
        for w, d in ((3.4, 2.0), (2.0, 3.4), (2.8, 2.8)):
            q.box("stem_dark", -w, -0.4, -d, 2 * w, 0.8, 2 * d)
        for k in range(3):
            a = 0.8 + k * 2.1 + i
            leaf(q, ("leaf_dark", "leaf"), (math.sin(a) * 3.3, 0, math.cos(a) * 3.3), (0.6, a, 0), 1.7, 2.6)
    chest = torso.add(Part("chest", (0, -10.0, 0), (0.12, 0, -0.08)))              # a twist in the trunk
    drum(chest, B, 3.6, -8.2, 8.4)
    chest.box(B, -4.4, -7.8, -2.2, 8.8, 4.6, 4.6)
    A.bark(chest, BL, 7.0, 7.6, 5.4, 12, -7.8, 9, B)
    chest.box("hollow", -1.3, -4.6, -3.55, 2.6, 3.6, 0.5)                          # a rotted hollow behind wooden ribs
    chest.box("eye", -0.5, -3.4, -3.7, 1.0, 1.2, 0.3)
    for s in (1, -1):
        for k in range(4):
            r = kid(chest, (s * 0.6, -5.6 + k * 1.35, -3.5), (0, s * -0.32, s * (0.22 + 0.05 * k)))
            sb(r, BL, s, 0, -0.35, -0.6, 3.4 - k * 0.35, 0.7, 0.8)
        root_arm(chest, B, (s * 3.0, -7.4, -0.4), (0.35, s * 1.3, 0), ((2.6, 2.2), (2.4, 1.6)), 0.5)      # boughs for shoulders
        for k in range(3):
            thorn(chest, (s * (3.6 + k * 0.5), -7.6 + k * 0.5, 0.8 - k), (-0.3 + 0.2 * k, 0, s * (0.3 + 0.35 * k)), 2.6 - k * 0.3, 1.0)
            leaf(chest, ("leaf_dark", "leaf"), (s * (3.4 + 0.4 * k), -7.4, 1.6 - 1.4 * k), (0.4, 0, s * -0.9), 2.0, 3.0)
    head = chest.add(Part("head", (0, -8.0, -0.6), (-0.25, 0, 0)))
    head.box(B, -2.5, -5.0, -2.4, 5.0, 5.2, 4.8)
    head.box(B, -2.8, -4.2, -1.8, 5.6, 3.4, 3.8)
    A.bark(head, BL, 5.2, 4.8, 4.8, 9, -4.9, 13, B)
    head.box("hollow", -2.0, -3.6, -2.75, 4.0, 1.5, 0.5)                            # the split eye line
    for s in (1, -1):
        A.eye(head, s, (1.25, -2.8, -2.7), 1.3, 0.9, ("hollow", "eye"), yaw=0.22, tilt=0.28, brow=BL, blink=False)
        cheek = kid(head, (s * 1.9, -1.8, -2.5), (0.1, s * -0.35, s * 0.3))
        cheek.box(BL, -0.7, -0.6, -0.6, 1.4, 1.8, 1.0)
        thorn(head, (s * 2.7, -1.2, -0.6), (0.3, 0, s * 1.2), 2.0, 0.8)
    kid(head, (0, -2.9, -2.8), (-0.18, 0, 0)).box(BL, -0.45, 0, -0.7, 0.9, 1.9, 1.0)     # a broken-off twig of a nose
    head.box("hollow", -1.7, -0.9, -2.7, 3.4, 1.0, 0.5)                             # splintered mouth
    for k in range(5):
        thorn(kid(head, (-1.4 + k * 0.7, -0.95, -2.75), (math.pi, 0, 0)), (0, 0, 0), (0, 0, 0), 0.8 + 0.3 * (k % 2), 0.45, "tooth")
        thorn(head, (-1.1 + k * 0.6, 0.15, -2.7), (0, 0, 0), 0.6 + 0.3 * ((k + 1) % 2), 0.42, "tooth")
    jaw = kid(head, (0, 0.1, -1.8), (0.08, 0, 0))
    jaw.box(BL, -1.9, 0, -1.2, 3.8, 1.1, 2.4)
    for k in range(5):                                                            # a beard of moss and rootlets
        lock(jaw, "leaf_dark" if k % 2 else RD, (-1.4 + k * 0.7, 0.8, -0.8), (0.15, 0, (k - 2) * -0.07), 0.8, 2.6 + 1.2 * (k % 3), 0.5)
    for i, (x, z, rx, rz, h) in enumerate(((0, 0, -0.2, 0, 6), (-2.0, 0.5, -0.1, -0.6, 5), (2.0, 0.5, -0.1, 0.6, 5),
                                            (-1.0, 2.0, -0.8, -0.3, 4), (1.2, 2.0, -0.8, 0.3, 4))):
        cr = head.add(Part(f"crown_{i}", (x, -4.6, z), (rx, 0, rz)))               # thorn crown, each branch forking
        cr.box(B, -0.6, -h * 0.5, -0.6, 1.2, h * 0.5 + 0.3, 1.2)
        up = kid(cr, (0, -h * 0.45, 0), (-0.25, 0, rz * 0.4))
        up.box(BL, -0.45, -h * 0.5, -0.45, 0.9, h * 0.5, 0.9)
        thorn(up, (0, -h * 0.45, 0), (0.1, 0, 0), 2.0, 0.7)
        for k, sg in enumerate((1, -1)):
            tw = kid(cr, (0, -h * (0.35 + 0.2 * k), 0), (0.3 * sg, 0, sg * 0.85))
            tw.box(B, -0.3, -1.8, -0.3, 0.6, 1.9, 0.6)
            thorn(tw, (0, -1.7, 0), (0, 0, 0), 1.2, 0.5)
    # thorns all over the trunk
    k = 0
    for part, spots in ((torso, ((-2.9, -3, 0, 0, 0, 1.1), (2.9, -6, -1, 0, 0, -1.1), (0, -8, -2.8, -1.1, 0, 0),
                                 (1.5, -2, 2.6, 1.1, 0, 0), (-1.8, -7, 2.4, 1.0, 0, 0.4), (-1.4, -4.4, -2.7, -1.0, 0, 0.3))),
                        (chest, ((-3.8, -4, 0, 0, 0, 1.1), (3.8, -3, 1, 0, 0, -1.1), (-2.6, -6.4, -2.8, -1.1, 0, 0),
                                 (2.8, -1, -2.6, -1.0, 0, -0.3), (0, -7, 3.2, 1.1, 0, 0), (-2.4, -1, 3.0, 1.0, 0, 0.5), (1.8, -4.4, 3.2, 1.1, 0, -0.3)))):
        for x, y, z, rx, ry, rz in spots:
            t = part.add(Part(f"thorn_{k}", (x, y, z), (-rx, ry, -rz)))
            thorn(t, (0, 0.2, 0), (0, 0, 0), 3.4, 1.3)
            k += 1
    for side, s in (("left", 1), ("right", -1)):
        arm = chest.add(Part(f"{side}_arm", (s * 4.8, -6.5, 0), (-0.25, 0, s * -0.15)))
        blob(arm, B, 0, -0.2, 0, 1.8)
        for i, (x, z, w, rz) in enumerate(((0, 0, 1.9, 0), (0.7, -0.6, 1.1, 0.07), (-0.7, 0.6, 1.1, -0.07))):
            kid(arm, (s * x, -0.6, z), (0.05 * (-1) ** i, 0, s * rz)).box(B if i != 1 else BL, -w / 2, 0, -w / 2, w, 9.2, w)
        arm.add(Part(f"{side}_arm_thorn", (s * 1.0, 4.0, 0), (0, 0, s * 1.1)))
        thorn(arm, (s * 0.9, 3.8, 0), (0, 0, s * 1.15), 2.4, 0.9)
        thorn(arm, (0, 6.4, 1.0), (-1.2, 0, 0), 2.0, 0.8)
        blob(arm, BL, 0, 8.4, 0, 1.4)
        for i in range(2):
            leaf(arm, ("leaf_dark", "leaf"), (s * 0.8, 1.6 + i * 3.6, -0.6), (-0.3, 0.6, s * -0.6), 1.6, 2.6)
        seg, piv = arm, (0, 8.6, 0)
        for i in range(3):                                                         # the whip: three tapering canes, two strands each
            w = 2.0 - i * 0.45
            c = seg.add(Part(f"{side}_whip_{i}", piv, (-0.15, 0, 0)))
            c.box(B, -w * 0.4, 0, -w * 0.4, w * 0.8, 6.5, w * 0.8)
            kid(c, (s * w * 0.3, 0, -w * 0.3), (0.05, 0, s * 0.08)).box(BL, -w * 0.22, 0, -w * 0.22, w * 0.44, 6.4, w * 0.44)
            blob(c, B, 0, 6.3, 0, w * 0.5)
            for k, (y, a) in enumerate(((1.4, 2.6), (3.2, 0.2), (4.8, 4.4))):
                thorn(c, (math.sin(a) * w * 0.4, y, math.cos(a) * w * 0.4), (-1.15, a, 0), 1.7 - i * 0.2, 0.7)
            seg, piv = c, (0, 6.3, 0)
        for k in range(3):                                                         # it ends in three hooked canes, a hand of sorts
            f = kid(seg, (0, 6.2, 0), (-0.25 + 0.1 * k, k * 2.1, 0.32))
            f.box(BL, -0.3, 0, -0.3, 0.6, 2.2, 0.6)
            kid(f, (0, 2.0, 0), (0, 0, -0.6)).box("thorn", -0.22, 0, -0.22, 0.44, 1.8, 0.44)
    fit(root, 2.35 * 16)
    return root


def fit(root: Part, target_px: float):
    """Scales the tree about the ground so the top of the head (not the thorn crown) is target_px high."""
    tr = world_transforms(root, {})
    top = min(point(tr, p.name, (b.x, b.y, b.z))[1] for p in root.walk() if p.name == "head" for b in p.boxes)
    k = target_px / (24.0 - top)
    for p in root.walk():
        px, py, pz = p.pivot
        p.pivot = (round(px * k, 2), round(24.0 + (py - 24.0) * k, 2) if p in root.children else round(py * k, 2),
                   round(pz * k, 2))
        for b in p.boxes:
            b.x, b.y, b.z, b.w, b.h, b.d = (round(c * k, 2) for c in (b.x, b.y, b.z, b.w, b.h, b.d))


# ------------------------------------------------------------------ Rift-vine

def rift_vine() -> Part:
    V, VD, VL, G = "rift", "rift_dark", "rift_lit", "vein"
    root = Part("root")
    base = root.add(Part("base", (0, 24, 0), (0, 0, 0)))
    base.box(G, -4.6, -0.4, -4.6, 9.2, 0.3, 9.2)                                   # light in the cracks
    rng = random.Random(5)
    for ring_, (n, r, w) in enumerate(((5, 2.6, 3.2), (9, 5.0, 3.0), (11, 6.9, 2.2))):
        for i, q in around(base, n, r, 0, 0, a0=ring_ * 0.35):                       # clods of earth heaved up round the bulb
            h = rng.uniform(0.7, 1.7) * (1.2 - ring_ * 0.25)
            c = kid(q, (0, -h * 0.4, 0), (-0.22 - 0.1 * ring_, rng.uniform(-0.25, 0.25), rng.uniform(-0.12, 0.12)))
            ww, dd = w * rng.uniform(0.75, 0.98), w * rng.uniform(0.7, 0.95)
            c.box("ground", -ww / 2, -h * 0.6, -dd / 2, ww, h, dd)
            c.box("ground", -ww * 0.3, -h * 0.9, -dd * 0.3, ww * 0.55, h * 0.5, dd * 0.6)
    bulb = base.add(Part("bulb", (0, -1.0, 0), (0, 0, 0)))
    for y, r, h in ((-1.2, 3.0, 1.6), (-3.2, 3.6, 2.2), (-4.6, 3.1, 1.6), (-5.6, 2.2, 1.2)):
        drum(bulb, V, r, y, h)
    bulb.box(G, -2.7, -4.2, -2.7, 5.4, 2.6, 5.4)
    for i, q in around(bulb, 9, 3.4, -0.2, 0):                                      # onion scales over a glowing heart
        a = kid(q, (0, 0, 0), (0.16, 0, 0))
        a.box(VL if i % 3 == 0 else V, -1.1, -2.6, -0.3, 2.2, 2.8, 0.7)
        c = kid(a, (0, -2.5, 0), (0.42, 0, 0))
        c.box(V, -0.9, -2.0, -0.25, 1.8, 2.2, 0.6)
        kid(c, (0, -1.9, 0), (-0.9, 0, 0)).box("thorn", -0.35, -1.5, -0.2, 0.7, 1.6, 0.45)      # curled-out points
    for i, q in around(bulb, 7, 3.0, 0.4, 0, a0=0.4):                                # feeding roots with lit tips
        e = root_arm(q, V, (0, 0, 0), (-0.05, 0, 0), ((2.8, 1.4), (2.4, 1.0), (1.8, 0.6)), 0.25)
        e.box(G, -0.2, -0.2, 1.6, 0.4, 0.4, 0.8)
    for i, (x, z, n, rz, rx, main) in enumerate(((0.0, -0.5, 5, 0.05, -0.08, True), (-2.2, 1.5, 4, 0.35, 0.15, False),
                                                  (2.4, 1.2, 4, -0.4, 0.2, False))):
        seg, piv = bulb, (x, -5.0, z)
        name = "vine_main" if main else f"vine_{i}"
        for k in range(n):
            w = (2.6 if main else 2.0) - k * (0.25 if main else 0.3)
            h = 3.8 if main else 3.4
            v = seg.add(Part(f"{name}_{k}", piv, (rx if k == 0 else 0.0, 0, rz if k == 0 else 0.0)))
            drum(v, V, w * 0.46, -h - 0.1, h + 0.4)
            for sg in (1, -1):                                                      # two cords twisting round the stalk
                kid(v, (sg * w * 0.42, 0, 0), (0.18 * sg, 0, sg * -0.1)).box(VL if sg > 0 else VD, -w * 0.18, -h, -w * 0.18, w * 0.36, h, w * 0.36)
            for a in (0.4, 2.5, 4.6):
                kid(v, (math.sin(a) * w * 0.46, -h * 0.85, math.cos(a) * w * 0.46), (0, a, 0.06)).box(G, -0.17, 0, -0.1, 0.34, h * 0.65, 0.25)
            drum(v, VD, w * 0.56, -h * 0.56, 0.7)
            a = 1.1 + k * 2.3 + i
            thorn(v, (math.sin(a) * w * 0.45, -h * 0.5, math.cos(a) * w * 0.45), (-1.0, a, 0), 1.9, 0.75)
            leaf(v, (VL, G), (math.sin(a + 3) * w * 0.4, -h * 0.5, math.cos(a + 3) * w * 0.4), (-0.85, a + 3, 0), 1.6, 2.8, 0.7, up=True)
            if k % 2 == 1:                                                           # a tendril curling into a spiral
                q = kid(v, (math.sin(a + 1.5) * w * 0.4, -h * 0.7, math.cos(a + 1.5) * w * 0.4), (-1.0, a + 1.5, 0))
                for j in range(5):
                    q.box(VL, -0.22, -1.0 + j * 0.1, -0.22, 0.44, 1.1 - j * 0.1, 0.44)
                    q = kid(q, (0, -0.95 + j * 0.1, 0), (0.85, 0, 0.1))
            seg, piv = v, (0, -h + 0.2, 0)
        if main:
            bud = seg.add(Part("bud", piv, (0, 0, 0)))                                 # a hooded bud, half open on a burning eye
            drum(bud, V, 1.6, -3.4, 3.4)
            drum(bud, VD, 1.9, -1.0, 0.9)
            bud.box(G, -1.05, -3.0, -1.75, 2.1, 2.1, 0.5)
            bud.box(VD, -0.3, -2.8, -1.9, 0.6, 1.7, 0.3)
            for s in (1, -1):
                for y, rz in ((-3.0, 0.5), (-1.0, -0.4)):
                    kid(bud, (s * 1.2, y, -1.7), (0, s * -0.4, s * rz)).box(VL, -0.6, -0.6, -0.5, 1.2, 1.2, 1.0)          # lids
                thorn(bud, (s * 1.5, -2.0, 0.2), (-0.2, 0, s * 1.0), 2.2, 0.8)
            for i2, q in around(bud, 6, 1.4, -0.4, 0.7):
                leaf(q, (VL, V), (0, 0, 0), (0, 0, 0), 1.5, 2.2, -0.4)
            hood = kid(bud, (0, -3.2, 0.6), (0.35, 0, 0))
            hood.box(VL, -1.5, -0.9, -2.8, 3.0, 0.9, 3.2)
            hood.box(V, -1.0, -1.5, -2.2, 2.0, 0.9, 2.6)
            for k in range(5):
                thorn(hood, (-1.2 + 0.6 * k, 0.1, -2.7), (math.pi - 0.3, 0, 0), 0.9 + 0.3 * (k % 2), 0.4, "tooth")
            hook = bud.add(Part("hook", (0, -4.0, 0), (-0.9, 0, 0)))
            hook.box("thorn", -0.7, -1.6, -0.7, 1.4, 1.8, 1.4)
            hook.box("thorn", -0.55, -3.0, -0.55, 1.1, 1.6, 1.1)
            tip = hook.add(Part("hook_tip", (0, -3.0, 0), (-0.9, 0, 0)))
            tip.box("thorn", -0.4, -1.4, -0.4, 0.8, 1.6, 0.8)
            tip.box("tooth", -0.22, -2.3, -0.22, 0.44, 1.0, 0.44)
        else:
            tip = seg.add(Part(f"{name}_tip", piv, (0, 0, 0)))                          # small three-lipped buds
            for i2, q in around(tip, 3, 0.4, 0, -0.25):
                q.box(VL, -0.5, -1.6, -0.2, 1.0, 1.7, 0.5)
                q.box("thorn", -0.25, -2.4, -0.15, 0.5, 0.9, 0.4)
            tip.box(G, -0.35, -1.5, -0.35, 0.7, 1.4, 0.7)
    return root


# ------------------------------------------------------------------ poison seed

def seed() -> Part:
    root = Part("root")
    s = root.add(Part("seed", (0, 0, 0), (0, 0, 0)))
    for w, h, z, d in ((1.5, 1.0, -2.0, 4.0), (1.0, 1.5, -2.0, 4.0), (1.25, 1.25, -2.3, 4.6), (0.8, 0.8, 1.8, 1.0)):
        s.box("seed", -w, -h, z, 2 * w, 2 * h, d)
    for i in range(8):                                                              # husk ridges
        a = i * math.pi / 4
        kid(s, (math.sin(a) * 1.4, -math.cos(a) * 1.4, 0), (0, 0, a)).box("stem_dark", -0.2, -0.25, -1.9, 0.4, 0.5, 3.6)
    s.box("rift", -0.9, -0.9, -2.7, 1.8, 1.8, 0.7)
    s.box("vein", -0.5, -0.5, -3.2, 1, 1, 0.7)
    for i in range(5):                                                              # split lips round the glowing tip
        a = i * 1.257
        kid(s, (math.sin(a) * 0.8, -math.cos(a) * 0.8, -2.5), (0.35, 0, a)).box("rift_lit", -0.4, -0.3, -0.9, 0.8, 0.5, 1.0)
    for i, (rx, ry) in enumerate(((0, 0), (1.57, 0), (0, 1.57), (0.8, 0.8))):
        s.add(Part(f"spike_{i}", (0, 0, 0.5), (rx, ry, 0.785)))
    for j, z in enumerate((-1.2, 0.2, 1.6)):
        for i in range(6):
            a = i * math.pi / 3 + j * 0.5
            q = kid(s, (math.sin(a) * 1.3, -math.cos(a) * 1.3, z), (0, 0, a))
            thorn(q, (0, 0, 0), (-0.35, 0, 0), 1.7 - 0.2 * j, 0.55)
    for i in range(3):                                                              # a tail of fibres
        q = kid(s, (0, 0, 2.6), (0.25 * (i - 1), 0.25 * (-1) ** i, 0))
        q.box("root", -0.15, -0.15, 0, 0.3, 0.3, 1.8)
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
                        elif b.mat.startswith("petal"):
                            c = lerp(hi, base, fy)
                            if rng.random() < 0.12:
                                c = (90, 40, 80)                          # dark spots
                        elif b.mat in ("root", "root_dark", "thorn_bark", "bark_lit", "rift", "rift_dark", "stem", "stem_dark"):
                            c = lo if (x * 3 + (y // 3)) % 7 == 0 else base
                            if side:
                                c = lerp(c, hi, 0.3 * (1 - fy)) if fy < 0.5 else lerp(c, lo, 0.3 * (fy - 0.5))
                            if b.mat.startswith("rift") and rng.random() < 0.06:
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
