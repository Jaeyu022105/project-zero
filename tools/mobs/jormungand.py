"""Jormungand, the World Serpent (DESIGN-DOCUMENT §36n): model, texture, drop icon and previews.

Run from the repo root:  python3 tools/mobs/jormungand.py [--preview DIR]

Writes client/mob/JormungandRig.java, textures/entity/jormungand.png and its glow, textures/item/world_serpent_fang.png.
JormungandRenderer places the pieces: one head, JormungandRules.LINKS body links (plain, or one of the "isle" links whose
back is overgrown so that a sleeping coil passes for a row of islets), a pair of breast fins and the tail.

Every piece is built round its own origin, nose toward -z, up toward -y, 1 px = JormungandRules.PX blocks. The look is
our own: sea-black scales with a pale lip, a crown of broken horns, a jaw hung with weed, runes that wake with its anger.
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
from mobmodel import Part, pack, face_regions, java_layer, render, world_transforms, rot_matrix  # noqa: E402
from rainmane import lerp, noise, face_axes, hash_name, bx, sides  # noqa: E402

ROOT = Path(__file__).resolve().parents[2]
JAVA = ROOT / "src/main/java/com/projectzero/client/mob/JormungandRig.java"
TEX = ROOT / "src/main/resources/assets/projectzero/textures"
W, H = 2048, 256
WEED_LINKS = 4
TAIL_LINKS = 4

PAL = {   # base, light, dark
    "hide": ((38, 58, 70), (104, 142, 142), (12, 20, 32)),
    "plate": ((50, 70, 78), (142, 168, 156), (18, 28, 40)),
    "belly": ((170, 172, 146), (214, 212, 184), (104, 108, 96)),
    "horn": ((168, 156, 128), (222, 212, 184), (84, 74, 62)),
    "tooth": ((222, 214, 184), (250, 246, 226), (150, 132, 98)),
    "mouth": ((104, 34, 58), (166, 70, 88), (44, 12, 28)),
    "dark": ((10, 14, 20), (24, 30, 38), (4, 6, 10)),
    "eye": ((206, 232, 70), (246, 255, 190), (104, 140, 20)),
    "rune": ((64, 190, 178), (190, 255, 240), (24, 92, 100)),
    "sail": ((44, 92, 98), (122, 178, 164), (16, 36, 48)),
    "rock": ((92, 94, 96), (138, 140, 136), (52, 54, 60)),
    "moss": ((84, 116, 52), (136, 166, 74), (46, 72, 38)),
    "weed": ((62, 88, 40), (118, 140, 58), (28, 48, 30)),
    "shell": ((178, 170, 156), (226, 220, 206), (110, 100, 96)),
}


# a beast that borrows this painter (tools/mobs/long_beasts.py) names its own materials here: {"band": "hide"}
ALIAS: dict = {}


# ---------------------------------------------------------------------------------------------- pieces

def blade(p, mat, at, rot, w, h, t=1.6):
    """A spine standing up (-y) out of a back: three steps to a point."""
    q = A.kid(p, at, rot)
    q.box(mat, -t / 2, -h * 0.45, -w / 2, t, h * 0.45 + 1.5, w)
    q.box(mat, -t * 0.4, -h * 0.78, -w * 0.28, t * 0.8, h * 0.36, w * 0.62)
    q.box(mat, -t * 0.28, -h, -w * 0.04, t * 0.56, h * 0.26, w * 0.32)
    return q


def barnacles(p, rnd, n, at):
    """Clusters of shells: small stepped cones on a surface given by at(rnd) -> (x, y, z, axis, sign)."""
    for _ in range(n):
        x, y, z, axis, s = at(rnd)
        r = rnd.uniform(1.3, 2.5)
        for k, (g, h) in enumerate(((1.0, 1.2), (0.7, 2.2))):
            w = 2 * r * g
            if axis == "x":
                p.box("shell", x if s > 0 else x - h, y - w / 2, z - w / 2, h, w, w)
            else:
                p.box("shell", x - w / 2, y if s > 0 else y - h, z - w / 2, w, h, w)


def build_head():
    root = Part("root")
    h = root.add(Part("head"))
    # skull: a wedge, widest behind the eyes
    h.box("hide", -21, -15, -34, 42, 26, 36)
    h.box("hide", -25, -9, -28, 50, 18, 30)
    h.box("hide", -16, -18.5, -32, 32, 5, 33)
    h.box("hide", -19, -15, 0, 38, 32, 14)
    h.box("hide", -14, -19, -2, 28, 6, 14)
    # snout, stepping down and in
    h.box("hide", -17, -10.5, -52, 34, 19, 20)
    h.box("hide", -14.5, -8, -70, 29, 15, 20)
    h.box("hide", -12, -5.5, -80, 24, 11.5, 12)
    h.box("hide", -9, -3.0, -84, 18, 8.5, 6)
    # shields along the bridge of the nose
    for k in range(5):
        w = 13 - k * 1.3
        h.box("plate", -w / 2, -17.0 + k * 2.3, -40 - k * 9.0, w, 7, 10.5)
    # upper lip and gum
    h.box("plate", -18, 6.5, -50, 36, 3.2, 26)
    h.box("plate", -15.3, 5.4, -69, 30.6, 3.0, 20)
    h.box("plate", -12.8, 4.2, -80.6, 25.6, 2.8, 12)
    h.box("mouth", -15.5, 8.4, -50, 31, 1.6, 40)
    h.box("mouth", -12.6, 7.4, -68, 25.2, 1.6, 20)
    h.box("mouth", -10.4, 6.0, -79, 20.8, 1.6, 12)
    for nm, s, m in sides():
        bx(h, "dark", s, 4.0, -2.6, -84.7, 3.4, 2.8, 1.2, m)
        # brow: a heavy ledge that hoods the eye
        bx(h, "plate", s, 13.0, -17.5, -45, 9.5, 5.5, 21, m)
        bx(h, "plate", s, 17.0, -15.0, -40, 8.5, 4.0, 17, m)
        bx(h, "dark", s, 14.5, -12.2, -42.5, 7.5, 8.6, 14.5, m)
        bx(h, "eye", s, 15.4, -11.0, -43.2, 7.6, 6.8, 12.6, m)
        A.eyelid(h, h.boxes[0].mat, (15.4 if s > 0 else -23.0, -11.0, -43.2, 7.6, 6.8, 12.6))
        bx(h, "plate", s, 15.0, -4.0, -43.5, 8.6, 2.8, 15, m)
        # cheek shields and the pit behind the nose
        for k in range(3):
            bx(h, "plate", s, 24.0 - k * 1.2, -7.0 + k * 1.2, -25 + k * 9.5, 2.6, 13 - k, 8.6, m)
        bx(h, "dark", s, 14.0, -1.8, -61, 1.2, 3.2, 5.5, m)
        # the great fangs, folded forward, and the rows behind them
        f = h.add(Part(f"{nm}_fang", (s * 9.0, 6.5, -75), (0.10, 0, s * -0.05)))
        f.box("tooth", -2.3, -1, -2.6, 4.6, 9, 5.2, m)
        f.box("tooth", -1.7, 7.5, -2.3, 3.4, 8, 4.2, m)
        f.box("tooth", -1.0, 15, -2.0, 2.0, 6.5, 2.8, m)
        for k in range(8):
            t = h.add(Part(f"{nm}_tooth{k}", (s * (11.6 + k * 0.62), 8.0 + min(k, 3) * 0.5, -66.5 + k * 5.4), (0.12, 0, s * -0.10)))
            ln = (7.5, 5.0, 6.8, 4.4, 6.0, 4.0, 5.2, 3.4)[k]
            t.box("tooth", -1.1, -0.6, -1.3, 2.2, ln * 0.6, 2.6, m)
            t.box("tooth", -0.6, ln * 0.5, -0.8, 1.2, ln * 0.5, 1.6, m)
        # crown: three pairs of horns swept back, the outer one broken off short on the left
        for k, (x, y, z, rx, ry, segs) in enumerate((
                (9, -16, -6, 0.62, 0.16, ((4.6, 17), (3.5, 16), (2.3, 13))),
                (17, -11, -7, 0.36, 0.44, ((5.2, 19), (4.0, 17), (2.8, 15), (1.5, 9))),
                (21, 0, -8, 0.02, 0.62, ((4.4, 14), (3.2, 13), (1.9, 10))))):
            if s > 0 and k == 1:
                segs = segs[:2]
            q, piv, rot = h, (s * x, y, z), (rx, s * ry, 0)
            for j, (r, l) in enumerate(segs):
                q = q.add(Part(f"{nm}_horn{k}_{j}", piv, rot))
                q.box("horn", -r, -r, -1.5, 2 * r, 2 * r, l + 1.5, m)
                q.box("horn", -r * 1.18, -r * 1.18, 0, 2.36 * r, 2.36 * r, 2.4, m)
                piv, rot = (0, 0, l - 0.5), (-0.24, s * -0.16, 0)
        # gill frill: three ribs with a sail between
        for k in range(3):
            fr = h.add(Part(f"{nm}_frill{k}", (s * 20, 4 + k * 4.5, -2 + k * 1.5), (-0.34 + k * -0.30, s * (0.72 - k * 0.06), 0)))
            fr.box("horn", -0.9, -0.9, 0, 1.8, 1.8, 24 - k * 3, m)
            fr.box("horn", -0.5, -0.5, 23 - k * 3, 1.0, 1.0, 7, m)
            fr.box("sail", -0.05, 0, 0, 0.1, 11, 27 - k * 3, m)
        # a rune cut into the cheek
        bx(h, "rune", s, 25.6, -2.0, -23, 1.2, 1.4, 5.0, m)
        bx(h, "rune", s, 25.6, -4.6, -20.6, 1.2, 6.8, 1.4, m)
    rnd = random.Random(5)
    barnacles(h, rnd, 5, lambda r: (r.uniform(-11, 11), -18.4, r.uniform(-24, 0), "y", -1))
    barnacles(h, rnd, 4, lambda r: (24.9, r.uniform(-7, 4), r.uniform(-14, -4), "x", 1))

    jaw = h.add(Part("jaw", (0, 9.5, -8), (0.06, 0, 0)))
    jaw.box("hide", -20, 0, -18, 40, 11, 24)
    jaw.box("hide", -15.5, 0.8, -44, 31, 9, 28)
    jaw.box("hide", -12.5, 1.2, -62, 25, 7.5, 20)
    jaw.box("hide", -9.5, 1.0, -70, 19, 6, 10)
    jaw.box("belly", -14, 9, -42, 28, 2.4, 46)
    jaw.box("belly", -9.5, 7.6, -62, 19, 2.0, 22)
    jaw.box("mouth", -13.2, 0.0, -60, 26.4, 1.4, 54)
    for k in range(3):
        jaw.box("plate", -5 + k * 0.6, 10.6 - k * 0.6, -34 - k * 9, 10 - k * 1.2, 2.4, 8)
    tongue = jaw.add(Part("tongue", (0, -0.4, -14), (-0.05, 0, 0)))
    tongue.box("mouth", -3.2, -1.4, -26, 6.4, 2.2, 26)
    t2 = tongue.add(Part("tongue2", (0, -0.2, -25.5), (0.10, 0, 0)))
    for nm, s, m in sides():
        bx(t2, "mouth", s, 0.3, -0.8, -14, 1.9, 1.4, 14.5, m)
        lf = jaw.add(Part(f"{nm}_low_fang", (s * 7.4, 2, -66), (-0.10, 0, 0)))
        lf.box("tooth", -1.6, -8, -1.8, 3.2, 9.5, 3.6, m)
        lf.box("tooth", -0.9, -12.5, -1.4, 1.8, 5, 2.2, m)
        for k in range(8):
            ln = (4.6, 6.2, 4.0, 5.6, 3.8, 4.8, 3.2, 3.6)[k]
            t = jaw.add(Part(f"{nm}_low{k}", (s * (10.4 + k * 0.55), 0.8, -58 + k * 5.4), (-0.10, 0, 0)))
            t.box("tooth", -1.0, -ln * 0.6, -1.2, 2.0, ln * 0.6 + 0.6, 2.4, m)
            t.box("tooth", -0.55, -ln, -0.7, 1.1, ln * 0.45, 1.4, m)
        # weed hung on the jaw: chains that trail
        for j, (x, z, l) in enumerate(((13, -40, 10), (17, -20, 12), (9, -58, 8))):
            q, piv, rot = jaw, (s * x, 8, z), (0.18, 0, 0)
            for k in range(WEED_LINKS):
                q = q.add(Part(f"{nm}_weed{j}_{k}", piv, rot))
                wd = 4.4 - k * 0.7
                q.box("weed", -wd / 2, 0, -0.35, wd, l + 0.6, 0.7, m)
                q.box("weed", wd / 2 - 0.4, 2 + k, -0.25, 2.2, 3.2, 0.5, m)
                q.box("weed", -wd / 2 - 1.8, 5 + k * 0.6, -0.25, 2.2, 3.0, 0.5, m)
                piv, rot = (0, l, 0), (0.05, 0, 0)
    return root


def barrel(b, r=22):
    """The girth of a link: a sixteen-sided stack, with a collar of scales over the next link."""
    b.box("hide", -r, -r * 0.42, -10.5, 2 * r, r * 0.84, 21)
    b.box("hide", -r * 0.42, -r, -10.5, r * 0.84, 2 * r, 21)
    b.box("hide", -r * 0.92, -r * 0.62, -10.3, r * 1.84, r * 1.24, 20.6)
    b.box("hide", -r * 0.62, -r * 0.92, -10.3, r * 1.24, r * 1.84, 20.6)
    b.box("hide", -r * 0.79, -r * 0.79, -10.1, r * 1.58, r * 1.58, 20.2)
    for k in range(2):
        z = -10.8 + k * 10.6
        b.box("belly", -r * 0.40, r * 0.93, z, r * 0.80, 3.4, 9.8)
        b.box("belly", -r * 0.66, r * 0.80, z + 0.5, r * 1.32, 2.8, 9.0)
    for nm, s, m in sides():
        for k in range(2):
            z = -9.6 + k * 10
            bx(b, "plate", s, r - 0.6, -r * 0.36, z, 2.4, r * 0.34, 8.8, m)
            bx(b, "plate", s, r - 0.6, r * 0.06, z + 3.6, 2.2, r * 0.32, 8.6, m)
            bx(b, "plate", s, r * 0.84, -r * 0.66, z + 3.0, 2.6, r * 0.28, 8.8, m)
            bx(b, "plate", s, r * 0.56, -r * 0.94, z, 7.0, 2.6, 8.8, m)
            bx(b, "plate", s, r * 0.84, r * 0.42, z, 2.2, r * 0.24, 8.4, m)


def build_body():
    root = Part("root")
    b = root.add(Part("link"))
    barrel(b)
    b.box("plate", -5.5, -24.8, -9.8, 11, 3.4, 9.0)
    b.box("plate", -5.0, -24.4, 0.4, 10, 3.0, 9.0)
    sp = b.add(Part("spine", (0, -23.5, -3)))
    blade(sp, "horn", (0, 0, 0), (-0.42, 0, 0), 11, 17, 3.0)
    sp.box("sail", -0.05, -9, 3, 0.1, 10, 17)
    for nm, s, m in sides():
        blade(b, "horn", (s * 12.5, -19.5, 3), (-0.55, 0, s * 0.55), 6, 8, 2.0)
    return root


def build_rune():
    """The band of runes down one flank of a link; a layer of its own, so that anger can light it."""
    root = Part("root")
    signs = ((( -6, -7, 1.6, 13), (-6, -7, 7, 1.6), (0, -7, 1.6, 7)), ((-4, -7, 1.6, 13), (-7.5, -2, 8.6, 1.6), (2.5, -5, 1.6, 8)))
    for nm, s, m in sides():
        r = root.add(Part(f"{nm}_rune"))
        for z, y, d, h in signs[0 if s > 0 else 1]:
            bx(r, "rune", s, 24.0, y, z, 0.9, h, d, m)
    return root


def build_isle():
    """A link whose back has lain in the sun for an age: rock crusted on it, turf on the rock."""
    root = Part("root")
    b = root.add(Part("isle"))
    rnd = random.Random(12)
    for k, (x, y, z, w, h, d) in enumerate(((-15, -27, -9, 14, 9, 17), (-2, -29, -10, 15, 11, 12), (3, -26, 0, 12, 8, 11), (-19, -20, -7, 9, 9, 13), (12, -21, -6, 8, 8, 14))):
        b.box("rock", x, y, z, w, h, d)
        b.box("moss", x - 0.5, y - 1.7, z - 0.5, w + 1, 2.0, d + 1)
        b.box("moss", x - 0.8, y - 0.6, z + d * 0.2, w * 0.4, 5.5, d * 0.85)
    b.box("rock", 2, -36, -8, 7, 8, 7)
    b.box("moss", 1.6, -37.4, -8.4, 7.8, 1.8, 7.8)
    b.box("rock", 4, -40, -6.5, 4, 4, 4)
    for k in range(9):
        t = A.kid(b, (rnd.uniform(-14, 10), -29.5, rnd.uniform(-7, 8)), (rnd.uniform(-0.2, 0.2), rnd.uniform(0, 3), rnd.uniform(-0.2, 0.2)))
        t.box("weed", -0.4, -rnd.uniform(3, 6), -0.4, 0.8, 6, 0.8)
    barnacles(b, rnd, 5, lambda r: (22.5, r.uniform(-12, 4), r.uniform(-7, 7), "x", 1))
    barnacles(b, rnd, 4, lambda r: (-22.5, r.uniform(-12, 4), r.uniform(-7, 7), "x", -1))
    return root


def build_fin():
    """The breast fins, one rig for both: ribs with a sail between them, spread to the sides."""
    root = Part("root")
    for nm, s, m in sides():
        f = root.add(Part(f"{nm}_fin", (s * 20, 8, -2)))
        bx(f, "hide", s, -4, -4, -6, 16, 8, 14, m)
        for k in range(4):
            r = f.add(Part(f"{nm}_rib{k}", (s * 8, 0, -4 + k * 3.5), (0, s * (-0.10 - k * 0.34), 0)))
            l = 52 - k * 7
            bx(r, "horn", s, 0, -1.6, -1.6, l * 0.55, 3.2, 3.2, m)
            bx(r, "horn", s, l * 0.5, -1.0, -1.0, l * 0.5, 2.0, 2.0, m)
            bx(r, "sail", s, 2, -0.05, 0, l * 0.88, 0.1, 17, m)
    return root


def build_tail():
    root = Part("root")
    parent, piv = root.add(Part("tip")), (0, 0, 0)
    parent.box("hide", -13, -13, -12, 26, 26, 18)
    parent.box("belly", -8, 12, -11, 16, 2.4, 16)
    piv = (0, 0, 5)
    for k in range(TAIL_LINKS):
        p = parent.add(Part(f"tail{k}", piv))
        r = 10.6 - k * 2.5
        p.box("hide", -r, -r, -2, 2 * r, 2 * r, 20)
        p.box("plate", -r * 0.5, -r - 1.6, -1, r, 2.4, 17)
        p.box("belly", -r * 0.6, r - 0.6, -1, r * 1.2, 1.8, 17)
        # flukes, tall and thin, longest near the end
        h = (11, 17, 22, 17)[k]
        p.box("sail", -0.05, -r - h, 0, 0.1, h + 1, 22)
        p.box("sail", -0.05, r - 1, 2, 0.1, h * 0.7, 20)
        blade(p, "horn", (0, -r + 1, 2), (-0.62, 0, 0), 5, h * 0.95, 1.8)
        q = A.kid(p, (0, r - 1, 3), (0.62, 0, math.pi))
        q.box("horn", -0.8, -h * 0.66, -1.5, 1.6, h * 0.66, 3)
        parent, piv = p, (0, 0, 17)
    e = parent.add(Part("tail_end", (0, 0, 16)))
    e.box("horn", -2.2, -2.2, -1, 4.4, 4.4, 11)
    e.box("horn", -1.2, -1.2, 9, 2.4, 2.4, 10)
    return root


# ---------------------------------------------------------------------------------------------- texture

def scales(c, along, across, size, hi, lo, rim):
    """Overlapping rounded scales, tips back: dark where one tucks under the last, pale at the lip."""
    row = np.floor(along / size)
    fc = np.mod(across / size + np.mod(row, 2) * 0.5, 1.0) - 0.5
    fa = along / size - row
    inside = fa / (0.60 + 0.40 * np.sqrt(np.clip(1 - (fc * 2) ** 2, 0, 1)))
    out = lerp(c, lo, 0.66 - inside * 0.8)
    out = lerp(out, hi, (inside - 0.5) * 0.7)
    out = np.where(((inside > 0.80) & (inside <= 1.0))[..., None], lerp(out, rim, np.full(fa.shape, 0.38)), out)
    return np.where((inside > 1.0)[..., None], lerp(c, lo, np.full(fa.shape, 0.9)), out)


def paint(roots, seed=23):
    rng = np.random.default_rng(seed)
    img, glow = np.zeros((H, W, 4), np.uint8), np.zeros((H, W, 4), np.uint8)
    for root in roots:
        tr = world_transforms(root, {})
        for part in root.walk():
            if part.name not in tr:
                continue
            R, t0 = tr[part.name]
            for b in part.boxes:
                base, hi, lo = PAL[b.mat]
                mat = ALIAS.get(b.mat, b.mat)
                axes = face_axes(b)
                for fname, (u0, v0, u1, v1) in face_regions(b).items():
                    iu0, iv0 = int(math.floor(u0)), int(math.floor(v0))
                    iu1, iv1 = min(max(iu0 + 1, math.ceil(u1)), W), min(max(iv0 + 1, math.ceil(v1)), H)
                    xs, ys = np.meshgrid(np.arange(iu0, iu1), np.arange(iv0, iv1))
                    a = np.clip((xs + 0.5 - u0) / max(1e-6, u1 - u0), 0, 1)
                    v = np.clip((ys + 0.5 - v0) / max(1e-6, v1 - v0), 0, 1)
                    if b.mirror:
                        a = 1 - a
                    o, du, dv, n = (np.array(q, float) for q in axes[fname])
                    L = o + a[..., None] * du + v[..., None] * dv
                    P = L @ R.T + t0
                    nw = R @ n
                    shape = a.shape
                    c = np.broadcast_to(np.array(base, float), shape + (3,)).copy()
                    nz, fine = noise(P, 0.16, 3.0), noise(P, 0.8, 9.0)
                    alpha, gl = np.ones(shape, bool), None
                    flat = min(b.w, b.h, b.d) < 0.2
                    if flat:
                        thin = 0 if b.w < 0.2 else 1
                        if fname not in (("west", "east") if thin == 0 else ("top", "bottom")):
                            continue
                        # a sail between ribs: torn along the hem, veined, paler where the light comes through
                        if thin == 0:
                            run, up = (L[..., 2] - b.z) / b.d, (L[..., 1] - b.y) / b.h
                            if part.name.startswith(("spine", "tail")) and b.y < 0:
                                up = 1 - up
                            hem = up
                        else:
                            run, hem = np.abs(L[..., 0] - (b.x if abs(b.x) < abs(b.x + b.w) else b.x + b.w)) / b.w, (L[..., 2] - b.z) / b.d
                        cut = 0.80 - 0.30 * run + 0.13 * np.sin(run * 17 + hash_name(part.name) % 7) + 0.05 * np.sin(run * 41)
                        alpha = (hem < cut) & (run < 0.97)
                        c = lerp(lerp(lo, base, hem * 1.8 + 0.1), hi, (hem - 0.35) * 0.9)
                        c = lerp(c, lo, 0.5 * (np.mod(run * 9 + hem * 1.4, 1.0) < 0.14))
                        c = lerp(c, lo, 0.25 * nz)
                    elif mat in ("hide", "plate"):
                        along = P[..., 2] if abs(nw[2]) < 0.7 else P[..., 1]
                        across = P[..., 0] if abs(nw[1]) > 0.7 or abs(nw[2]) > 0.7 else P[..., 1]
                        up = -nw[1]
                        c = lerp(base, lo, 0.45 * nz + 0.10)
                        if up > 0.5:
                            c = lerp(c, lo, np.full(shape, 0.30))
                        if mat == "hide":
                            c = scales(c, along + 400, across + 400, 7.0 if part.name == "link" else 5.0, hi, lo, (128, 160, 150))
                            if up < -0.6:
                                c = lerp(PAL["belly"][0], PAL["belly"][2], nz)
                        else:
                            back = (L[..., 2] - b.z) / b.d if abs(n[2]) < 0.5 else np.full(shape, 0.5)
                            c = lerp(lerp(lo, base, back * 1.4 + 0.1), hi, back * 0.6 - 0.12)
                            c = lerp(c, lo, 0.4 * (np.mod(across * 0.9 + fine, 3.0) < 0.5))
                            c = np.where((back > 1 - 1.4 / max(2.0, b.d))[..., None], np.array(hi, float), c)
                        # old scars, and the green of the sea low on the flanks
                        c = lerp(c, PAL["shell"][0], 0.55 * (np.abs(np.mod(P[..., 1] * 0.6 + P[..., 2] * 0.35 + 6 * nz, 37)) < 0.45))
                        c = lerp(c, PAL["weed"][0], 0.38 * np.clip((nz - 0.55) * 4, 0, 1) * (fine > 0.5))
                    elif mat == "belly":
                        band = np.mod(P[..., 2], 5.2)
                        c = lerp(lerp(base, hi, (band - 1.4) * 0.25), lo, 0.8 * (band < 1.0) + 0.3 * nz)
                    elif mat in ("horn", "tooth"):
                        t = (L[..., 2] - b.z) / b.d if b.d >= b.h else (L[..., 1] - b.y) / b.h
                        c = lerp(lerp(lo, base, 0.45 + nz * 0.7), hi, 0.5 * fine)
                        if mat == "horn":
                            c = lerp(c, lo, 0.42 * (np.mod((L[..., 2] if b.d >= b.h else L[..., 1]) + nz * 2, 4.2) < 1.1))
                        elif "fang" in part.name:
                            c = lerp(c, (150, 178, 60), np.clip(0.5 - np.abs(t - 0.2), 0, 1) * 0.35)      # venom in the groove
                    elif mat == "eye":
                        zc = (L[..., 2] - b.z) / b.d
                        c = lerp(hi, base, np.abs(zc - 0.42) * 2.4)
                        pupil = np.abs(zc - 0.42) < 0.11
                        c[pupil] = (12, 16, 6)
                        gl = np.where(pupil[..., None], 0, c)
                    elif mat == "rune":
                        c = lerp(base, hi, fine)
                        gl = c
                    elif mat in ("rock", "moss", "weed", "shell"):
                        g = np.floor(P * 0.7)
                        speck = np.mod(np.sin(g[..., 0] * 12.9 + g[..., 1] * 78.2 + g[..., 2] * 37.7) * 43758.5, 1.0)
                        c = lerp(lerp(base, lo, speck * 0.8), hi, (speck - 0.62) * 1.7)
                        if mat == "shell":
                            c = lerp(c, lo, 0.6 * (np.hypot(a - 0.5, v - 0.5) < 0.2))
                    elif mat == "mouth":
                        c = lerp(lerp(base, lo, nz), hi, 0.4 * (np.mod(P[..., 2], 6) < 1.5))
                    if not flat:
                        fw, fh = iu1 - iu0, iv1 - iv0
                        if fh > 3:
                            c[0], c[-1] = lerp(c[0], hi, np.full(fw, 0.18)), lerp(c[-1], lo, np.full(fw, 0.40))
                        if fw > 3:
                            c[:, 0], c[:, -1] = lerp(c[:, 0], lo, np.full(fh, 0.15)), lerp(c[:, -1], lo, np.full(fh, 0.15))
                    c = np.clip(c + rng.uniform(-3, 3, shape)[..., None], 0, 255)
                    sl = (slice(iv0, iv1), slice(iu0, iu1))
                    full = np.full(shape, 255.0)
                    img[sl] = np.where(alpha[..., None], np.dstack([c, full]), 0).astype(np.uint8)
                    if gl is not None:
                        glow[sl] = np.dstack([np.clip(gl, 0, 255), full]).astype(np.uint8)
    return Image.fromarray(img, "RGBA"), Image.fromarray(glow, "RGBA")


def fang_icon():
    """The drop: a curved fang as long as an arm, venom still in the groove."""
    im = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    px = im.load()
    mid = [(3, 2), (4, 2), (5, 3), (6, 3), (7, 4), (8, 5), (9, 6), (10, 7), (11, 8), (11, 9), (12, 10), (12, 11), (13, 12), (13, 13)]
    wide = [2.6, 2.6, 2.5, 2.4, 2.3, 2.1, 2.0, 1.8, 1.6, 1.4, 1.2, 1.0, 0.8, 0.5]
    for y in range(16):
        for x in range(16):
            d, k = min((math.hypot(x - mx, y - my) - w, i) for i, ((mx, my), w) in enumerate(zip(mid, wide)))
            if d <= 0:
                l = (x - mid[k][0] - (y - mid[k][1])) * 0.16 + 0.55 + k * 0.02
                px[x, y] = tuple(int(np.clip(p + (q - p) * np.clip(l, 0, 1), 0, 255)) for p, q in zip(PAL["tooth"][2], PAL["tooth"][1])) + (255,)
            elif d <= 0.75:
                px[x, y] = (70, 58, 46, 255)
    for x, y in ((5, 5), (6, 6), (7, 7), (8, 8), (9, 9), (9, 10), (10, 11)):
        px[x, y] = (150, 200, 62, 255)
    for x, y in ((1, 1), (2, 1), (1, 2), (0, 3), (1, 4), (3, 0), (4, 0)):
        px[x, y] = PAL["mouth"][0] + (255,)
    px[13, 15] = px[14, 14] = (176, 226, 72, 255)
    return im


# ---------------------------------------------------------------------------------------------- output

HEADER = '''package com.projectzero.client.mob;

import com.projectzero.ProjectZero;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;

/**
 * GENERATED by tools/mobs/jormungand.py: do not edit by hand. The pieces of Jormungand, the World Serpent
 * (DESIGN-DOCUMENT §36n), each around its own origin; {@link JormungandRenderer} places and animates them.
 */
public final class JormungandRig {
    private JormungandRig() {}

'''


def write_java(layers):
    out = [HEADER, f"    public static final int WEED_LINKS = {WEED_LINKS}, TAIL_LINKS = {TAIL_LINKS};\n\n"]
    for nm in layers:
        out.append(f'    public static final ModelLayerLocation {nm.upper()} = new ModelLayerLocation(ProjectZero.id("jormungand"), "{nm}");\n')
    for nm, root in layers.items():
        out.append(f"\n    public static LayerDefinition create{nm.capitalize()}() {{\n{java_layer(root, W, H)}\n    }}\n")
    out.append("}\n")
    JAVA.write_text("".join(out), encoding="utf-8")


def main():
    prev = Path(sys.argv[sys.argv.index("--preview") + 1]) if "--preview" in sys.argv else None
    layers = {"head": build_head(), "body": build_body(), "rune": build_rune(), "isle": build_isle(), "fin": build_fin(), "tail": build_tail()}
    allp = Part("root")
    for r in layers.values():
        allp.children += r.children
    print("uv rows", pack(allp, W, H), "of", H)
    tex, glow = paint(layers.values())
    tex.save(TEX / "entity/jormungand.png")
    glow.save(TEX / "entity/jormungand_glow.png")
    fang_icon().save(TEX / "item/world_serpent_fang.png")
    write_java(layers)
    print("wrote", JAVA)
    if prev:
        prev.mkdir(parents=True, exist_ok=True)
        both = Part("root", children=layers["body"].children + layers["rune"].children + layers["isle"].children)
        for nm, root, pose, view, ctr, sc in (
                ("head_a", layers["head"], {"jaw": (0.45, 0, 0)}, (40, 14), (0, 4, -30), 5.2), ("head_b", layers["head"], {"jaw": (0.45, 0, 0)}, (88, 4), (0, 6, -26), 5.2),
                ("head_c", layers["head"], {"jaw": (0.45, 0, 0)}, (8, 6), (0, 6, -30), 5.6), ("body", layers["body"], {}, (40, 18), (0, -4, 0), 8),
                ("isle", both, {}, (40, 18), (0, -8, 0), 8), ("fin", layers["fin"], {}, (20, 50), (0, 0, 0), 5), ("tail", layers["tail"], {}, (70, 20), (0, 0, 40), 5)):
            render(root, tex, pose, view=view, size=(720, 620), scale=sc, ground=False, bg=(150, 170, 190), center=np.array(ctr, float)).save(prev / f"{nm}.png")


if __name__ == "__main__":
    main()
