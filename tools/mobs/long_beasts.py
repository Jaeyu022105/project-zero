"""The long-bodied beasts (DESIGN-DOCUMENT §22e, §33): the Coil Beneath the Bay and the Veilwyrm.

Run from the repo root:  python3 tools/mobs/long_beasts.py [--preview DIR] [--only coil,veil]

Writes client/mob/LongRigs.java and textures/entity/long/<id>.png with <id>_glow.png. LongBeastRenderer places the pieces:
one head, LongShape.links body links (every other pair from the "band" piece), the fins and the tail. Each piece is built
round its own origin, nose toward -z, up toward -y, 1 px = LongShape.px blocks. Painting is tools/mobs/jormungand.py's.

Part names the renderer moves: jaw, <side>_hang<k>_<j> (chains that hang), <side>_frill<k> (spread with the jaw), sail (the
crest of a link), <side>_fin with <side>_rib<k>, tail0.., lid (a door of an eyelid).
"""
from __future__ import annotations

import math
import random
import sys
from pathlib import Path

import numpy as np

sys.path.insert(0, str(Path(__file__).parent))
import anatomy as A  # noqa: E402
import jormungand as J  # noqa: E402
from mobmodel import Part, pack, java_layer, render  # noqa: E402
from rainmane import bx, sides  # noqa: E402

ROOT = J.ROOT
JAVA = ROOT / "src/main/java/com/projectzero/client/mob/LongRigs.java"
TEX = J.TEX / "entity/long"
W, H = 1024, 512


def tube(b, mat, r, z0, z1, belly=None, under=None):
    """The girth of a link: a sixteen-sided stack."""
    d = z1 - z0
    for x, y in ((1, 0.42), (0.92, 0.62), (0.79, 0.79), (0.62, 0.92), (0.42, 1)):
        e = 0.4 * (1 - abs(x - y))
        b.box(mat, -r * x, -r * y, z0 + e, 2 * r * x, 2 * r * y, d - 2 * e)
    if belly:
        n = max(1, round(d / 8))
        for k in range(n):
            z, l = z0 + k * d / n, d / n
            b.box(belly, -r * 0.42, r * 0.95, z + 0.3, r * 0.84, 2.0, l - 0.6)
            b.box(belly, -r * 0.68, r * 0.80, z + 0.5, r * 1.36, 2.0, l - 1.0)


def needle(p, at, rot, l, w=1.6, up=False, mat="tooth", name=None):
    t = p.add(Part(name or "?", tuple(at), tuple(rot)))
    s = -1 if up else 1
    for k, (f, g) in enumerate(((0.0, 1.0), (0.45, 0.66), (0.78, 0.34))):
        h = l * (0.5 if k == 0 else 0.36 if k == 1 else 0.24)
        t.box(mat, -w * g / 2, (l * f if s > 0 else -l * f - h), -w * g / 2, w * g, h, w * g)
    return t


# ---------------------------------------------------------------------------------------------- the Coil

COIL = {
    "hide": ((34, 62, 78), (92, 140, 146), (10, 22, 36)),
    "band": ((186, 182, 156), (232, 228, 204), (112, 112, 104)),
    "plate": ((44, 78, 90), (134, 178, 172), (14, 30, 44)),
    "bone": ((204, 198, 172), (244, 238, 218), (122, 116, 100)),
    "belly": ((206, 196, 158), (240, 232, 200), (132, 120, 96)),
    "horn": ((206, 86, 72), (250, 158, 126), (112, 32, 40)),        # living coral, grown on it for an age
    "tooth": ((226, 220, 198), (252, 250, 234), (150, 138, 112)),
    "mouth": ((150, 58, 74), (208, 104, 112), (66, 18, 34)),
    "dark": ((12, 16, 22), (28, 34, 42), (4, 6, 10)),
    "eye": ((92, 224, 232), (224, 255, 252), (24, 108, 138)),
    "rune": ((92, 224, 232), (224, 255, 252), (24, 108, 138)),
    "sail": ((190, 66, 62), (248, 150, 112), (82, 18, 34)),
    "weed": ((64, 104, 60), (130, 164, 84), (26, 54, 38)),
    "shell": ((200, 194, 180), (238, 232, 218), (126, 118, 112)),
    "rock": ((92, 94, 96), (138, 140, 136), (52, 54, 60)),
    "moss": ((84, 116, 52), (136, 166, 74), (46, 72, 38)),
}


def coral(p, at, rot, h, w=2.4, seed=0):
    """A branch of coral: a stem with stubs, knobbed at the ends."""
    r = random.Random(seed)
    q = A.kid(p, at, rot)
    q.box("horn", -w / 2, -h * 0.55, -w / 2, w, h * 0.55 + 1, w)
    for k in range(3):
        c = A.kid(q, (0, -h * (0.28 + 0.16 * k), 0), (r.uniform(-0.8, 0.8), 0, (1 if k % 2 else -1) * r.uniform(0.5, 1.0)))
        l, g = h * r.uniform(0.32, 0.5), w * 0.62
        c.box("horn", -g / 2, -l, -g / 2, g, l + 0.5, g)
        c.box("horn", -g * 0.75, -l - g * 0.7, -g * 0.75, g * 1.5, g, g * 1.5)
    return q


def coil_head():
    root = Part("root")
    h = root.add(Part("head"))
    # a sea snake's head on a moray's muscle: blunt, deep, broad in the cheek
    h.box("hide", -16, -13, -20, 32, 22, 28)
    h.box("hide", -19.5, -9, -16, 39, 17, 22)
    h.box("hide", -12, -16.5, -18, 24, 5, 26)
    h.box("hide", -15, -14, 6, 30, 27, 10)
    h.box("hide", -14.5, -11, -36, 29, 17, 18)
    h.box("hide", -11, -13, -34, 22, 4, 18)
    h.box("hide", -12.5, -8.5, -47, 25, 13, 13)
    h.box("hide", -9.5, -6.5, -53, 19, 10, 8)
    h.box("hide", -6, -4.5, -56, 12, 7, 4)
    # head shields, big and smooth, lapping back
    for z, w, y in ((-46, 13, -10.4), (-36, 16, -13.8), (-25, 19, -17.4), (-13, 20, -18.0)):
        h.box("plate", -w / 2, y, z, w, 3.4, 11.5)
    for k in range(4):
        h.box("bone", -11.5 + k * 1.2, -14.6 - k * 1.1, -34 + k * 9, 2.6, 2.2, 7)       # a pale mask runs over the brow
        h.box("bone", 8.9 - k * 1.2, -14.6 - k * 1.1, -34 + k * 9, 2.6, 2.2, 7)
    # lips and gums
    h.box("bone", -15.2, 4.6, -35, 30.4, 3.0, 26)
    h.box("bone", -13.1, 3.0, -47.6, 26.2, 2.8, 14)
    h.box("bone", -10.1, 2.0, -53.6, 20.2, 2.6, 8)
    h.box("mouth", -13.0, 6.8, -35, 26, 1.6, 30)
    h.box("mouth", -10.6, 5.0, -47, 21.2, 1.6, 14)
    h.box("mouth", -7.8, 3.8, -52.6, 15.6, 1.4, 7)
    for nm, s, m in sides():
        # tubed nostrils
        n = A.kid(h, (s * 5.5, -5, -53.5), (0.7, s * -0.35, 0))
        n.box("plate", -1.7, -3.4, -1.7, 3.4, 4.4, 3.4, m)
        n.box("dark", -0.9, -3.6, -0.9, 1.8, 0.6, 1.8, m)
        # deep-set eyes that look ahead, a heavy brow over each
        e = h.add(Part(f"{nm}_socket", (s * 12.4, -6.6, -34.5), (0.06, s * -0.42, 0)))
        bx(e, "dark", s, -4.2, -3.6, -1.6, 8.6, 7.8, 6, m)
        bx(e, "eye", s, -2.9, -2.5, -2.4, 6.0, 5.4, 4, m)
        bx(e, "dark", s, -0.7, -2.1, -2.7, 1.4, 4.6, 0.6, m)
        A.eyelid(e, "hide", ((-2.9 if s > 0 else -3.1), -2.5, -2.4, 6.0, 5.4, 4))
        bx(e, "plate", s, -5.2, -6.2, -3.6, 11, 3.6, 9, m)
        bx(e, "plate", s, 3.6, -4.6, -2.6, 2.6, 8.6, 8, m)
        bx(e, "plate", s, -4.8, 3.2, -2.8, 9.6, 2.2, 7, m)
        for k in range(3):
            bx(h, "plate", s, 18.6 - k * 0.8, -6.4 + k * 0.9, -14 + k * 7, 2.4, 11 - k, 6.6, m)
        for k in range(2):
            bx(h, "bone", s, 14.8 + k * 2.2, 1 - k * 2, -30 + k * 14, 2.0, 3.0, 12, m)
        # teeth: long backward needles, three rows of them like a moray's
        needle(h, (s * 5.4, 4.6, -51), (0.16, 0, s * -0.08), 11, 2.6, name=f"{nm}_fang")
        needle(h, (s * 9.0, 5.6, -45), (0.20, 0, s * -0.08), 9, 2.4)
        for k in range(8):
            needle(h, (s * (11.0 + min(k, 3) * 0.5), 6.6, -39 + k * 4.0), (0.24, 0, s * -0.10), (7.4, 5.2, 6.6, 4.8, 5.8, 4.2, 4.6, 3.4)[k], 1.9)
        for k in range(4):
            needle(h, (s * 3.8, 6.2, -46 + k * 5), (0.30, 0, 0), 4.2, 1.5)
        # coral crown
        for k, (x, y, z, l, rx, rz) in enumerate(((7, -17, -10, 17, -0.55, 0.30), (12.5, -14, -4, 20, -0.75, 0.62), (16.5, -9, 1, 15, -0.9, 1.0), (5, -17, 2, 13, -0.7, 0.2))):
            coral(h, (s * x, y, z), (rx, 0, s * rz), l + (3 if s > 0 else 0), 2.8, seed=k * 2 + (s > 0))
        # cheek frill, three rays with red web
        for k in range(3):
            fr = h.add(Part(f"{nm}_frill{k}", (s * 17, -5 + k * 6, 4 + k), (0.30 - k * 0.30, s * (0.62 - k * 0.05), 0)))
            fr.box("horn", -0.9, -0.9, 0, 1.8, 1.8, 16 - k * 2, m)
            fr.box("horn", -0.5, -0.5, 15 - k * 2, 1.0, 1.0, 6, m)
            fr.box("sail", -0.05, 0, 0, 0.1, 9, 19 - k * 2, m)
    rnd = random.Random(8)
    J.barnacles(h, rnd, 5, lambda r: (r.uniform(-9, 9), -16.4, r.uniform(-10, 6), "y", -1))
    J.barnacles(h, rnd, 4, lambda r: (19.4, r.uniform(-7, 5), r.uniform(-10, 4), "x", 1))

    jaw = h.add(Part("jaw", (0, 7.0, -4), (0.05, 0, 0)))
    jaw.box("hide", -16, 0, -14, 32, 9, 20)
    jaw.box("hide", -13.5, 0.4, -34, 27, 8, 22)
    jaw.box("hide", -11, 0.6, -45, 22, 6.6, 13)
    jaw.box("hide", -7.5, 0.4, -51, 15, 5, 7)
    jaw.box("belly", -11.5, 7.4, -32, 23, 2.4, 36)
    jaw.box("belly", -8, 6.2, -45, 16, 1.8, 14)
    jaw.box("mouth", -11.8, -0.4, -43, 23.6, 1.2, 40)
    for k in range(4):
        jaw.box("bone", -4 + k * 0.4, 8.8 - k * 0.5, -22 - k * 7, 8 - k * 0.8, 2.0, 6)
    tongue = jaw.add(Part("tongue", (0, -0.4, -10), (-0.05, 0, 0)))
    tongue.box("mouth", -3.2, -1.6, -22, 6.4, 2.2, 22)
    for nm, s, m in sides():
        needle(jaw, (s * 5.8, 1, -48.6), (-0.12, 0, 0), 9, 2.4, up=True)
        for k in range(8):
            needle(jaw, (s * (8.6 + min(k, 4) * 0.55), 0.6, -42 + k * 4.4), (-0.14, 0, 0), (5.2, 6.4, 4.6, 5.6, 4.2, 5.0, 3.6, 3.2)[k], 1.8, up=True)
        for j, (x, z, l) in enumerate(((5, -48, 9), (10, -36, 7), (13, -20, 8))):
            q, piv, rot = jaw, (s * x, 6, z), (0.2, 0, 0)
            for k in range(4):
                q = q.add(Part(f"{nm}_hang{j}_{k}", piv, rot))
                g = 2.0 - k * 0.35
                q.box("horn" if j == 0 else "weed", -g / 2, 0, -g / 2, g, l + 0.5, g, m)
                if j:
                    q.box("weed", g / 2 - 0.3, 2 + k, -0.25, 2.2, 3.4, 0.5, m)
                piv, rot = (0, l, 0), (0.05, 0, 0)
    return root


def coil_link(hide, edge, r=19, half=12.4):
    root = Part("root")
    b = root.add(Part("link"))
    tube(b, hide, r, -half, half, "belly")
    for nm, s, m in sides():
        for k in range(3):
            z = -half + 0.6 + k * 8.2
            bx(b, edge, s, r - 0.7, -r * 0.34, z, 2.0, r * 0.32, 7.6, m)
            bx(b, edge, s, r - 0.7, r * 0.06, z + 2, 1.8, r * 0.30, 7.2, m)
            bx(b, edge, s, r * 0.84, -r * 0.66, z + 1.4, 2.2, r * 0.27, 7.4, m)
            bx(b, edge, s, r * 0.56, -r * 0.93, z, 6.0, 2.2, 7.6, m)
    b.box(edge, -4.6, -r - 1.8, -half + 0.6, 9.2, 2.6, 11)
    b.box(edge, -4.2, -r - 1.6, 0.8, 8.4, 2.4, 11)
    # the red crest along its whole back
    c = b.add(Part("sail", (0, -r - 0.6, -half + 2)))
    for k in range(3):
        q = A.kid(c, (0, 0, k * 8), (-0.62, 0, 0))
        l = (15, 17, 15)[k]
        q.box("horn", -0.8, -l * 0.6, -0.8, 1.6, l * 0.6 + 1, 1.6)
        q.box("horn", -0.5, -l, -0.5, 1.0, l * 0.45, 1.0)
    c.box("sail", -0.05, -14, 2, 0.1, 14.6, 25)
    return root


def coil_fin():
    root = Part("root")
    for nm, s, m in sides():
        f = root.add(Part(f"{nm}_fin", (s * 17, 7, -2)))
        bx(f, "hide", s, -4, -4, -5, 13, 7, 12, m)
        for k in range(4):
            r = f.add(Part(f"{nm}_rib{k}", (s * 7, 0, -3 + k * 3), (0, s * (-0.12 - k * 0.36), 0)))
            l = 38 - k * 5
            bx(r, "horn", s, 0, -1.3, -1.3, l * 0.55, 2.6, 2.6, m)
            bx(r, "horn", s, l * 0.5, -0.8, -0.8, l * 0.5, 1.6, 1.6, m)
            bx(r, "sail", s, 2, -0.05, 0, l * 0.88, 0.1, 13, m)
    return root


def coil_tail():
    root = Part("root")
    parent = root.add(Part("tip"))
    tube(parent, "hide", 12, -12, 6, "belly")
    piv = (0, 0, 5)
    for k in range(4):
        p = parent.add(Part(f"tail{k}", piv))
        r = 9.6 - k * 2.0
        tube(p, "band" if k % 2 == 0 else "hide", r, -2, 17, "belly")
        # a sea snake's paddle, deep and flat
        h = (7, 13, 17, 14)[k]
        for q, (y0, sg) in enumerate(((-r, -1), (r, 1))):
            p.box("sail", -0.05, y0 - h if sg < 0 else y0 - 1, 0, 0.1, h + 1, 19)
            for j in range(2):
                a = A.kid(p, (0, y0, 2 + j * 9), (-0.55 * -sg * -1, 0, 0))
                a.box("horn", -0.6, -h if sg < 0 else 0, -0.6, 1.2, h, 1.2)
        parent, piv = p, (0, 0, 16)
    return root


# ---------------------------------------------------------------------------------------------- the Veilwyrm

VEIL = {
    "hide": ((150, 196, 214), (222, 246, 250), (70, 112, 146)),
    "band": ((150, 196, 214), (222, 246, 250), (70, 112, 146)),
    "plate": ((176, 214, 228), (240, 252, 254), (92, 136, 168)),
    "belly": ((190, 222, 230), (240, 252, 252), (112, 156, 178)),
    "horn": ((186, 206, 216), (236, 246, 250), (106, 132, 152)),
    "tooth": ((214, 236, 240), (250, 255, 255), (124, 160, 178)),
    "mouth": ((108, 60, 130), (176, 110, 190), (44, 20, 66)),
    "dark": ((22, 24, 44), (44, 50, 78), (8, 8, 22)),
    "eye": ((255, 120, 170), (255, 220, 235), (140, 30, 80)),
    "rune": ((255, 104, 150), (255, 214, 228), (150, 24, 78)),       # the heart
    "gut": ((116, 74, 160), (178, 132, 214), (56, 28, 96)),
    "vein": ((104, 224, 240), (222, 255, 255), (30, 110, 160)),
    "sail": ((166, 214, 232), (236, 252, 255), (84, 130, 170)),
    "weed": ((104, 224, 240), (222, 255, 255), (30, 110, 160)),
    "shell": ((210, 230, 236), (246, 252, 252), (140, 168, 182)),
    "rock": ((92, 94, 96), (138, 140, 136), (52, 54, 60)),
    "moss": ((84, 116, 52), (136, 166, 74), (46, 72, 38)),
}


def veil_head():
    """Glass and needles: a long eyeless wedge that is nearly all mouth. Feelers do the looking."""
    root = Part("root")
    h = root.add(Part("head"))
    h.box("hide", -13, -11, -16, 26, 18, 26)
    h.box("hide", -16, -7, -12, 32, 13, 20)
    h.box("hide", -9, -14, -14, 18, 5, 24)
    h.box("hide", -12, -9, -34, 24, 13, 20)
    h.box("hide", -8, -11.4, -32, 16, 4, 20)
    h.box("hide", -9.5, -6.5, -48, 19, 9, 16)
    h.box("hide", -6.5, -4.5, -57, 13, 6, 11)
    h.box("hide", -3.5, -3, -62, 7, 4, 7)
    for k in range(6):
        h.box("plate", -3.4 + k * 0.25, -14.8 + max(0, 4 - k) * 0 + (0 if k < 2 else (k - 1) * 1.9), -8 - k * 9, 6.8 - k * 0.5, 2.4, 8)
    h.box("mouth", -10.8, 3.4, -34, 21.6, 1.6, 30)
    h.box("mouth", -8.4, 2.0, -48, 16.8, 1.4, 15)
    h.box("mouth", -5.4, 1.0, -57, 10.8, 1.2, 10)
    for nm, s, m in sides():
        # where eyes would be: smooth pits full of nerve light
        pit = h.add(Part(f"{nm}_socket", (s * 11.0, -5, -28), (0.05, s * -0.35, 0)))
        bx(pit, "dark", s, -2.8, -2.2, -1.2, 5.8, 4.6, 5, m)
        for k in range(3):
            bx(pit, "vein", s, -2.0 + k * 1.5, -1.2 + (k % 2) * 1.2, -1.7, 0.9, 0.9, 1.0, m)
        bx(pit, "plate", s, -4.2, -4.4, -2.2, 8.6, 2.4, 8, m)
        for k in range(6):
            bx(h, "vein", s, 13.2 - k * 1.0, -1.5 - (k % 2) * 1.5, -8 - k * 7, 1.0, 1.0, 5.4, m)
        needle(h, (s * 3.2, 1.6, -59), (0.10, 0, s * -0.06), 13, 1.9, name=f"{nm}_fang")
        for k in range(11):
            x = 5.4 + k * 0.62
            needle(h, (s * x, 2.0 + min(k * 0.35, 2.4), -55 + k * 4.4), (0.18, 0, s * -0.12), (10, 6.5, 11.5, 6, 9.5, 7.5, 5, 8, 4.6, 6, 3.6)[k], 1.35)
        # feelers, long as a man, that hang from the brow and the snout
        for j, (x, y, z, l) in enumerate(((5, -5, -58, 9), (9, -9, -42, 11), (12, -10, -24, 10))):
            q, piv, rot = h, (s * x, y, z), (0.5 - j * 0.15, 0, s * -0.55)
            for k in range(5):
                q = q.add(Part(f"{nm}_hang{j}_{k}", piv, rot))
                g = 1.5 - k * 0.2
                q.box("weed", -g / 2, 0, -g / 2, g, l + 0.4, g, m)
                if k == 4:
                    q.box("vein", -1.4, l, -1.4, 2.8, 2.8, 2.8, m)
                piv, rot = (0, l, 0), (0.06, 0, 0)
        for k in range(4):
            fr = h.add(Part(f"{nm}_frill{k}", (s * 14, -7 + k * 4.4, 6), (0.42 - k * 0.26, s * (0.50 - k * 0.04), 0)))
            fr.box("horn", -0.6, -0.6, 0, 1.2, 1.2, 22 - k * 2, m)
            fr.box("sail", -0.05, 0, 0, 0.1, 7.5, 22 - k * 2, m)
    jaw = h.add(Part("jaw", (0, 4.6, -6), (0.05, 0, 0)))
    jaw.box("hide", -13, 0, -10, 26, 7, 16)
    jaw.box("hide", -11, 0.4, -30, 22, 6, 21)
    jaw.box("hide", -8, 0.6, -44, 16, 5, 15)
    jaw.box("hide", -5, 0.6, -54, 10, 4, 11)
    jaw.box("mouth", -9.4, -0.5, -42, 18.8, 1.2, 38)
    tongue = jaw.add(Part("tongue", (0, -0.4, -8), (-0.05, 0, 0)))
    tongue.box("mouth", -2.4, -1.4, -26, 4.8, 1.8, 26)
    for nm, s, m in sides():
        needle(jaw, (s * 3.0, 0.8, -52), (-0.10, 0, 0), 12, 1.8, up=True)
        for k in range(10):
            needle(jaw, (s * (4.6 + k * 0.66), 0.6, -48 + k * 4.4), (-0.12, 0, 0), (7, 10, 5.5, 8.5, 6, 9, 5, 6.5, 4, 3.4)[k], 1.3, up=True)
        for k in range(4):
            bx(jaw, "vein", s, 10.6 - k * 1.8, 3.0, -8 - k * 11, 0.9, 0.9, 8, m)
    return root


def veil_link(r=17, half=11.6):
    root = Part("root")
    b = root.add(Part("link"))
    tube(b, "hide", r, -half, half)
    for nm, s, m in sides():
        bx(b, "plate", s, r - 0.8, -r * 0.30, -half + 1, 1.4, r * 0.6, half * 2 - 2, m)
    c = b.add(Part("sail", (0, -r + 0.6, -half)))
    for k in range(4):
        q = A.kid(c, (0, 0, k * 6), (-0.75, 0, 0))
        q.box("horn", -0.5, -11, -0.5, 1.0, 11.6, 1.0)
    c.box("sail", -0.05, -9, 0, 0.1, 9.6, 26)
    c.box("sail", -0.05, 2 * r - 1.6, 4, 0.1, 7, 20)
    return root


def veil_organs(half=11.6, heart=False):
    """What shows through the skin: spine and ribs, a gut that winds, veins; a heart in one link."""
    root = Part("root")
    b = root.add(Part("organs"))
    b.box("horn", -1.6, -9.6, -half, 3.2, 3.2, half * 2)
    for k in range(4):
        z = -half + 2 + k * 5.8
        b.box("horn", -2.6, -10.6, z, 5.2, 5.2, 2.4)
        for nm, s, m in sides():
            r = A.kid(b, (s * 2.2, -8, z + 1), (0.25, 0, s * -0.5))
            bx(r, "horn", s, 0, -0.5, -0.5, 9, 1.0, 1.0, m)
            r2 = A.kid(r, (s * 8.8, 0, 0), (0, 0, s * 1.0))
            bx(r2, "horn", s, 0, -0.4, -0.4, 8, 0.8, 0.8, m)
    for k in range(4):
        b.box("gut", -4.5 + 3 * math.sin(k * 1.6), 2 + 1.6 * math.cos(k * 1.6), -half + k * half / 2, 6.4, 6.0, half / 2 + 1)
    for nm, s, m in sides():
        bx(b, "vein", s, 7.6, -2, -half, 1.0, 1.0, half * 2, m)
        bx(b, "vein", s, 5.6, 7, -half, 0.8, 0.8, half * 2, m)
    if heart:
        c = b.add(Part("heart", (0, -1, 0)))
        c.box("rune", -5, -5, -5, 10, 9, 10)
        c.box("rune", -3.5, 3.5, -3.5, 7, 4, 7)
        c.box("rune", -6.4, -4, -3, 13, 6, 6)
        c.box("rune", -2, -8, -2, 3.4, 4, 3.4)
        c.box("rune", 1.6, -7, 0, 2.6, 3, 2.6)
    return root


def veil_fin():
    root = Part("root")
    for nm, s, m in sides():
        f = root.add(Part(f"{nm}_fin", (s * 15, 3, -2)))
        for k in range(6):
            r = f.add(Part(f"{nm}_rib{k}", (0, 0, -3 + k * 2), (0, s * (0.10 - k * 0.24), 0)))
            l = 46 - abs(k - 1) * 5
            bx(r, "horn", s, 0, -0.7, -0.7, l * 0.55, 1.4, 1.4, m)
            bx(r, "horn", s, l * 0.5, -0.4, -0.4, l * 0.5, 0.8, 0.8, m)
            bx(r, "sail", s, 1, -0.05, 0, l * 0.9, 0.1, 11, m)
    return root


def veil_tail():
    root = Part("root")
    parent = root.add(Part("tip"))
    tube(parent, "hide", 10, -11, 6)
    piv = (0, 0, 5)
    for k in range(4):
        p = parent.add(Part(f"tail{k}", piv))
        r = 8.0 - k * 1.9
        tube(p, "hide", r, -2, 19)
        p.box("vein", -0.5, -0.5 - r * 0.2, -1, 1, 1, 18)
        h = 10 - k
        p.box("sail", -0.05, -r - h, 0, 0.1, h + 1, 20)
        p.box("sail", -0.05, r - 1, 0, 0.1, h * 0.8, 20)
        parent, piv = p, (0, 0, 18)
    e = parent.add(Part("tail_end", (0, 0, 18)))
    e.box("vein", -1.6, -1.6, 0, 3.2, 3.2, 5)
    return root


BEASTS = {
    "coil": dict(pal=COIL, alias={"band": "hide", "bone": "plate"},
                 layers=lambda: {"head": coil_head(), "body": coil_link("hide", "plate"), "band": coil_link("band", "bone"), "fin": coil_fin(), "tail": coil_tail()}),
    "veil": dict(pal=VEIL, alias={"vein": "rune", "gut": "mouth"},
                 layers=lambda: {"head": veil_head(), "body": veil_link(), "organs": veil_organs(), "heart": veil_organs(heart=True), "fin": veil_fin(), "tail": veil_tail()}),
}

HEADER = '''package com.projectzero.client.mob;

import com.projectzero.ProjectZero;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraftforge.client.event.EntityRenderersEvent;

/**
 * GENERATED by tools/mobs/long_beasts.py: do not edit by hand. The pieces of the long-bodied beasts (DESIGN-DOCUMENT §22e,
 * §33), each around its own origin; {@link LongBeastRenderer} places and animates them.
 */
public final class LongRigs {
    private LongRigs() {}

'''


def main():
    arg = lambda k: sys.argv[sys.argv.index(k) + 1] if k in sys.argv else None
    prev = Path(arg("--preview")) if arg("--preview") else None
    only = arg("--only").split(",") if arg("--only") else list(BEASTS)
    TEX.mkdir(parents=True, exist_ok=True)
    decl, reg, code = [], [], []
    for bid, b in BEASTS.items():
        layers = b["layers"]()
        J.PAL, J.ALIAS, J.W, J.H = b["pal"], b["alias"], W, H
        allp = Part("root")
        for r in layers.values():
            allp.children += r.children
        rows = pack(allp, W, H)
        for nm, root in layers.items():
            K, C = f"{bid}_{nm}".upper(), f"create{bid.capitalize()}{nm.capitalize()}"
            decl.append(f'    public static final ModelLayerLocation {K} = new ModelLayerLocation(ProjectZero.id("long_{bid}"), "{nm}");\n')
            reg.append(f"        event.registerLayerDefinition({K}, LongRigs::{C});\n")
            code.append(f"\n    private static LayerDefinition {C}() {{\n{java_layer(root, W, H)}\n    }}\n")
        if bid not in only:
            continue
        print(bid, "uv rows", rows, "of", H)
        tex, glow = J.paint(layers.values(), seed=len(bid) * 7 + 3)
        tex.save(TEX / f"{bid}.png")
        glow.save(TEX / f"{bid}_glow.png")
        if prev:
            prev.mkdir(parents=True, exist_ok=True)
            open_ = {"jaw": (0.5, 0, 0)}
            for tag, nm, pose, view, ctr, sc in (("head_a", "head", open_, (40, 14), (0, 2, -22), 6.4), ("head_b", "head", open_, (88, 4), (0, 2, -20), 6.4),
                                                 ("head_c", "head", open_, (6, 6), (0, 2, -22), 7.5), ("body", "body", {}, (40, 18), (0, -4, 0), 9),
                                                 ("band", "band", {}, (40, 18), (0, -4, 0), 9), ("heart", "heart", {}, (40, 18), (0, -2, 0), 12),
                                                 ("fin", "fin", {}, (20, 50), (0, 0, 0), 6), ("tail", "tail", {}, (70, 20), (0, 0, 36), 6)):
                if nm in layers:
                    render(layers[nm], tex, pose, view=view, size=(640, 560), scale=sc, ground=False, bg=(150, 170, 190), center=np.array(ctr, float)).save(prev / f"{bid}_{tag}.png")
    JAVA.write_text(HEADER + "".join(decl) + "\n    public static void register(EntityRenderersEvent.RegisterLayerDefinitions event) {\n" + "".join(reg) + "    }\n"
                    + "".join(code) + "}\n", encoding="utf-8")
    print("wrote", JAVA)


if __name__ == "__main__":
    main()
