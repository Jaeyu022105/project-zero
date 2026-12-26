"""Charybdis (DESIGN-DOCUMENT §36o): model, texture, drop icon and previews.

Run from the repo root:  python3 tools/mobs/charybdis.py [--preview DIR]

Writes client/mob/CharybdisRig.java, textures/entity/charybdis.png and its glow, textures/item/heart_of_the_maelstrom.png.
CharybdisRenderer sets the pieces round the maw: segments of the lip, two rows of teeth that turn against each other, the
wall of the gullet, the mantle outside it with what is left of ships, eyes on stalks, and arms made of links.

A piece that stands in a ring faces outward with -z and up with -y; its origin lies on the ring. An arm's link points to the
tip with -z and has its suckers below (+y). 1 px = CharybdisRules.PX blocks. The look is our own: a mouth with no face, the
colour of a bruise, in a coat of shell and wreckage, lit from far down its throat.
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
from mobmodel import Part, pack, face_regions, java_layer, render, world_transforms  # noqa: E402
from rainmane import lerp, noise, face_axes, bx, sides  # noqa: E402

ROOT = Path(__file__).resolve().parents[2]
JAVA = ROOT / "src/main/java/com/projectzero/client/mob/CharybdisRig.java"
TEX = ROOT / "src/main/resources/assets/projectzero/textures"
W, H = 1024, 256

PAL = {   # base, light, dark
    "flesh": ((108, 50, 78), (172, 98, 116), (46, 18, 42)),
    "gum": ((150, 58, 74), (206, 108, 108), (74, 22, 40)),
    "skin": ((66, 52, 84), (116, 98, 128), (28, 22, 46)),
    "pale": ((176, 146, 142), (218, 194, 182), (112, 82, 92)),
    "sucker": ((206, 168, 158), (238, 212, 196), (120, 66, 78)),
    "shell": ((74, 84, 78), (128, 138, 118), (32, 40, 44)),
    "lime": ((186, 180, 164), (228, 224, 208), (114, 106, 100)),
    "tooth": ((218, 208, 176), (248, 242, 218), (138, 116, 86)),
    "wood": ((94, 68, 46), (136, 102, 70), (48, 34, 28)),
    "iron": ((92, 78, 72), (146, 104, 78), (46, 42, 46)),
    "weed": ((58, 84, 44), (112, 136, 60), (26, 46, 32)),
    "eye": ((240, 176, 58), (255, 232, 150), (150, 74, 16)),
    "glow": ((255, 118, 74), (255, 214, 140), (170, 34, 44)),
    "dark": ((18, 10, 20), (34, 20, 34), (6, 4, 10)),
}


# ---------------------------------------------------------------------------------------------- pieces

def tooth(p, at, rot, w, l, steps=4):
    """A tooth standing up (-y), square and stepped, leaning by {@code rot}."""
    q = A.kid(p, at, rot)
    for k in range(steps):
        r = w * (1 - k / steps * 0.82) / 2
        q.box("tooth", -r, -l * (k + 1) / steps, -r, 2 * r, l / steps + 0.4, 2 * r)
    return q


def limpets(p, rnd, n, at):
    for _ in range(n):
        x, y, z = at(rnd)
        r = rnd.uniform(1.6, 3.0)
        p.box("lime", x - r, y - 1.4, z - r, 2 * r, 1.8, 2 * r)
        p.box("lime", x - r * 0.62, y - 2.8, z - r * 0.62, 1.24 * r, 1.6, 1.24 * r)


def build_lip():
    """A fourteenth of the lip: a heavy roll of flesh, the first row of teeth inside its edge."""
    root = Part("root")
    p = root.add(Part("lip"))
    rnd = random.Random(3)
    p.box("flesh", -12, -6, -11, 24, 14, 20)
    p.box("flesh", -11, -10, -8, 22, 6, 14)
    p.box("flesh", -10.5, -2, -15, 21, 12, 8)
    p.box("skin", -11.4, 5, -13.5, 22.8, 14, 9)
    p.box("gum", -11.2, -7.5, 6, 22.4, 15, 6)
    p.box("gum", -10.4, 2, 10, 20.8, 16, 4)
    # folds over the roll, and the seam between two segments
    for k in range(3):
        p.box("pale" if k == 1 else "flesh", -10.8, -11.2 + k * 0.6, -6.5 + k * 4.6, 21.6, 2.2, 3.0)
    p.box("dark", 10.6, -8.6, -9.5, 1.8, 15, 18)
    for x, l, w in ((-7.6, 17, 5.4), (-0.4, 25, 6.8), (6.8, 14, 5.0)):
        tooth(p, (x, -6, 7.5), (-0.42, 0, x * 0.012), w, l)
    for x in (-4.0, 3.4):
        tooth(p, (x, -8, 2.6), (-0.16, 0, 0), 3.2, 9, 3)
    limpets(p, rnd, 3, lambda r: (r.uniform(-8, 8), -1.6, r.uniform(-14, -12)))
    # beard of weed on the outside
    for k in range(4):
        q = A.kid(p, (-8 + k * 5.2, 6, -14.6), (0.10, 0, 0.05 * (k - 1.5)))
        l = (15, 21, 12, 18)[k]
        q.box("weed", -1.7, 0, -0.4, 3.4, l * 0.6, 0.8)
        q.box("weed", -1.0, l * 0.55, -0.35, 2.0, l * 0.45, 0.7)
    return root


def build_teeth():
    """A piece of an inner row: gum with three hooked teeth that point down the throat."""
    root = Part("root")
    p = root.add(Part("row"))
    p.box("gum", -9, -2, -5, 18, 8, 9)
    p.box("gum", -8, -3.6, -3, 16, 3, 6)
    for x, l, w, z in ((-5.8, 11, 4.4, 1), (0, 16, 5.2, 0), (5.8, 10, 4.2, 1.4)):
        tooth(p, (x, -2, z), (-0.92, 0, x * -0.02), w, l)
    p.box("glow", -7.6, 5.4, 3.2, 15.2, 1.4, 1.2)
    return root


def build_gullet():
    """A plank of the gullet's wall, leaning in, ribbed, with light in the grooves."""
    root = Part("root")
    p = root.add(Part("wall", (0, 0, 0), (-0.20, 0, 0)))
    p.box("flesh", -11.5, 0, -4, 23, 34, 6)
    p.box("gum", -10, 32, -2, 20, 34, 6)
    p.box("dark", -8, 62, 1, 16, 30, 5)
    for k in range(6):
        w = 21 - k * 1.7
        p.box("gum", -w / 2, 5 + k * 11, 1.2 + k * 0.8, w, 4.6, 3.4)
        p.box("glow", -w / 2 + 1.4, 10.6 + k * 11, 1.0 + k * 0.8, w - 2.8, 1.3, 1.6)
    return root


def build_mantle():
    """The back round the maw: a slope of old shell plates, each lying over the next one out."""
    root = Part("root")
    p = root.add(Part("mantle", (0, 0, 0), (-0.42, 0, 0)))
    rnd = random.Random(8)
    for k in range(5):
        w, z = 25 + k * 8.5, -15 - k * 15
        p.box("shell", -w / 2, 1 + k * 1.2, z, w, 11, 19)
        p.box("shell", -w / 2 + 2, -1.6 + k * 1.2, z + 1.4, w - 4, 4, 12)
        p.box("lime", -w / 2 + 0.6, 0.4 + k * 1.2, z - 0.8, w - 1.2, 2.2, 2.4)
        A.shard(p, "shell", (rnd.uniform(-w / 3, w / 3), 0 + k * 1.2, z + 6), (-0.7, 0, rnd.uniform(-0.3, 0.3)), 6, 11 + k * 2, tip="lime")
    p.box("skin", -28, 11, -88, 56, 16, 92)
    limpets(p, rnd, 12, lambda r: (r.uniform(-14, 14), 0.8, r.uniform(-70, -6)))
    for k in range(7):
        q = A.kid(p, (rnd.uniform(-22, 22), 1, rnd.uniform(-76, -18)), (rnd.uniform(0.5, 1.2), 0, rnd.uniform(-0.4, 0.4)))
        q.box("weed", -1.6, -14, -0.4, 3.2, 14, 0.8)
        q.box("weed", -0.9, -23, -0.35, 1.8, 10, 0.7)
    return root


def build_wreck():
    """What is left of a ship, grown into the mantle: ribs, planks, a broken mast with its iron."""
    root = Part("root")
    p = root.add(Part("wreck", (0, -2, -38), (-0.30, 0.5, 0.22)))
    p.box("wood", -3, -5, -34, 6, 7, 68)
    for k in range(5):
        for nm, s, m in sides():
            if (k, s) in ((1, 1), (4, -1)):
                continue
            q = A.kid(p, (s * 2, -2, -26 + k * 13), (0, 0, s * 0.95))
            h = 30 - abs(k - 2) * 5
            q.box("wood", -1.8, -h * 0.6, -1.8, 3.6, h * 0.6, 3.6)
            r = A.kid(q, (0, -h * 0.58, 0), (0, 0, s * -0.5))
            r.box("wood", -1.5, -h * 0.5, -1.5, 3, h * 0.5, 3)
    for j, (y, z, l) in enumerate(((-9, -22, 40), (-14, -14, 26), (-19, -24, 20))):
        q = A.kid(p, (13 + j * 2.6, y, z), (0, 0, 0.5))
        q.box("wood", -0.9, -2.6, 0, 1.8, 5.2, l)
        q.box("iron", -1.4, -1.2, 3, 2.8, 2.2, 2.2)
    mast = A.kid(p, (0, -4, 6), (0.34, 0, -0.26))
    mast.box("wood", -2.6, -44, -2.6, 5.2, 44, 5.2)
    mast.box("iron", -3.2, -20, -3.2, 6.4, 3, 6.4)
    mast.box("iron", -3.2, -36, -3.2, 6.4, 2.4, 6.4)
    mast.box("wood", -1.6, -52, -1.0, 2.2, 9, 2.4)
    q = A.kid(p, (0, -4, -34), (-0.75, 0, 0))
    q.box("wood", -2.4, -24, -3, 4.8, 24, 6)
    q.box("wood", -2.0, -30, -8, 4.0, 7, 9)
    return root


def build_eye():
    """An eye on a short stalk; the ball is a part of its own, so that it can look about."""
    root = Part("root")
    s = root.add(Part("stalk"))
    s.box("skin", -4, -14, -4, 8, 16, 8)
    s.box("skin", -5, -5, -5, 10, 7, 10)
    s.box("pale", -4.6, -11, -4.6, 9.2, 1.6, 9.2)
    b = s.add(Part("ball", (0, -19, 0)))
    b.box("eye", -5.4, -5.4, -7, 10.8, 10.8, 13)
    b.box("skin", -7, -5.8, -4.8, 14, 11.6, 10.6)
    b.box("skin", -5.8, -7, -4.8, 11.6, 14, 10.6)
    b.box("flesh", -7.4, -8, -6.6, 14.8, 5.0, 11)
    b.box("flesh", -6.6, 4.4, -6.2, 13.2, 3.4, 10)
    return root


def build_arm():
    """A link of an arm: a round of muscle, warts along the back, two rows of suckers below."""
    root = Part("root")
    p = root.add(Part("arm"))
    r = 11.0
    p.box("skin", -r, -r * 0.5, -10, 2 * r, r, 20)
    p.box("skin", -r * 0.5, -r, -10, r, 2 * r, 20)
    p.box("skin", -r * 0.8, -r * 0.8, -9.8, 1.6 * r, 1.6 * r, 19.6)
    p.box("pale", -r * 0.66, r * 0.62, -9.6, r * 1.32, 4.0, 19.2)
    for nm, s, m in sides():
        for k in range(2):
            z = -8.6 + k * 9.6 + (0 if s > 0 else 2.4)
            bx(p, "sucker", s, 1.2, r * 0.92, z, 6.4, 3.2, 6.4, m)
            bx(p, "dark", s, 2.9, r * 0.92 + 2.7, z + 1.7, 3.0, 0.8, 3.0, m)
            bx(p, "lime", s, r - 1.0, -4 + k * 2, z + 1, 2.0, 3.4, 3.6, m)
    p.box("flesh", -3.4, -r - 1.8, -8.5, 6.8, 3, 7)
    p.box("flesh", -2.6, -r - 1.6, 1.5, 5.2, 2.8, 6)
    A.shard(p, "lime", (0, -r, -1), (0.75, 0, 0), 4.4, 8, tip="tooth")
    return root


def build_club():
    """The end of an arm: a broad pad set with suckers, three hooks round its edge."""
    root = Part("root")
    p = root.add(Part("club"))
    p.box("skin", -9, -6, -14, 18, 11, 26)
    p.box("skin", -13, -4.4, -34, 26, 8.6, 26)
    p.box("skin", -9, -3.4, -50, 18, 6.6, 18)
    p.box("flesh", -7, -7.6, -36, 14, 4, 30)
    p.box("pale", -11, 3.2, -35, 22, 2.6, 27)
    p.box("pale", -7, 2.6, -49, 14, 2.4, 16)
    for k in range(4):
        for nm, s, m in sides():
            z = -14 - k * 9
            bx(p, "sucker", s, 1.2, 5.0, z - 6.5, 6.6 - k * 0.6, 2.6, 6.6, m)
            bx(p, "dark", s, 3.0, 7.0, z - 4.8, 2.8, 0.8, 2.8, m)
    for x, z, ry, l in ((0, -48, 0, 24), (-11, -36, 0.62, 19), (11, -36, -0.62, 19)):
        q, piv, rot = p, (x, 0, z), (0.30, ry, 0)
        for j, w in enumerate((5.6, 4.2, 2.6)):
            q = A.kid(q, piv, rot)
            q.box("tooth", -w / 2, -w / 2, -l / 3 - 0.6, w, w, l / 3 + 1.4)
            piv, rot = (0, 0, -l / 3), (0.52, 0, 0)
    return root


def build_stone():
    """What she spits: a boulder crusted with shells, a plank still caught in it."""
    root = Part("root")
    p = root.add(Part("stone"))
    A.rock(p, "shell", -13, -13, -13, 26, 26, 26, c=0.2, seed=4)
    p.box("shell", -15.4, -8, -8, 30.8, 16, 17)
    p.box("shell", -8, -15, -9, 17, 30, 16)
    limpets(p, random.Random(5), 5, lambda r: (r.uniform(-7, 7), -14.6, r.uniform(-7, 7)))
    q = A.kid(p, (2, 3, 0), (0.3, 0.7, 0.4))
    q.box("wood", -26, -2.6, -1.2, 52, 5.2, 2.4)
    return root


# ---------------------------------------------------------------------------------------------- texture

def paint(roots, seed=31):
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
                    up = -(R @ n)[1]
                    shape, gl = a.shape, None
                    nz, fine = noise(P, 0.16, 3.0), noise(P, 0.8, 9.0)
                    full = np.ones(shape)
                    if b.mat in ("flesh", "gum", "skin", "pale"):
                        # wet skin: mottled, veined, darker below, a sheen along the top of every roll
                        c = lerp(lerp(base, lo, 0.55 * nz + 0.05), hi, 0.30 * np.clip(up, 0, 1) * full + 0.18 * (fine > 0.62))
                        vein = np.abs(np.sin(P[..., 0] * 0.31 + 3.1 * nz + P[..., 2] * 0.12) + np.sin(P[..., 1] * 0.27 - P[..., 2] * 0.21 + 2.2 * nz))
                        c = lerp(c, lo, 0.55 * (vein < 0.13))
                        spot = np.hypot(np.mod(P[..., 0] + 7 * nz, 9) - 4.5, np.mod(P[..., 1] + P[..., 2] + 5 * nz, 11) - 5.5)
                        if b.mat == "skin":
                            c = lerp(c, hi, 0.55 * ((spot > 1.4) & (spot < 2.4)))
                            c = lerp(c, PAL["flesh"][0], 0.5 * (spot <= 1.4))
                        if b.mat == "gum":
                            c = lerp(c, lo, 0.45 * (np.mod(P[..., 1] + 2 * nz, 5.0) < 1.0))
                    elif b.mat == "sucker":
                        d = np.hypot(a - 0.5, v - 0.5) if fname in ("top", "bottom") else full * 0.4
                        c = lerp(lerp(base, hi, (d > 0.30) * 0.7), lo, (d < 0.22) * 0.9 + 0.2 * nz)
                    elif b.mat == "shell":
                        ring = np.mod(P[..., 2] * 0.55 + P[..., 0] * 0.08 + 3 * nz, 4.0)
                        c = lerp(lerp(base, lo, 0.6 * nz), hi, 0.55 * (ring < 0.9) + 0.2 * np.clip(up, 0, 1))
                        c = lerp(c, PAL["weed"][0], 0.55 * np.clip((nz - 0.52) * 5, 0, 1) * (fine > 0.35))
                        c = lerp(c, PAL["skin"][0], 0.35 * (fine < 0.22))
                    elif b.mat == "lime":
                        c = lerp(lerp(base, lo, 0.5 * nz), hi, 0.5 * fine)
                        if fname in ("top", "bottom"):
                            c = lerp(c, lo, 0.8 * (np.hypot(a - 0.5, v - 0.5) < 0.17))
                    elif b.mat == "tooth":
                        c = lerp(lerp(lo, base, 0.4 + nz * 0.8), hi, 0.5 * fine)
                        c = lerp(c, PAL["gum"][2], 0.42 * (np.mod(L[..., 1] + L[..., 2] + nz * 3, 5.0) < 0.9))
                    elif b.mat == "wood":
                        run = max((b.w, 0), (b.h, 1), (b.d, 2))[1]
                        side = P[..., (run + 1) % 3] + P[..., (run + 2) % 3]
                        c = lerp(lerp(base, lo, 0.8 * (np.mod(side * 0.8 + 1.4 * nz, 2.6) < 0.7) + 0.2 * nz), hi, 0.35 * fine)
                        c = lerp(c, PAL["weed"][0], 0.45 * np.clip((nz - 0.55) * 5, 0, 1))
                    elif b.mat == "iron":
                        c = lerp(lerp(base, lo, nz), hi, 0.9 * (fine > 0.6))
                    elif b.mat == "weed":
                        c = lerp(lerp(base, lo, nz), hi, 0.8 * (np.abs(a - 0.5) < 0.12) + 0.2 * fine)
                    elif b.mat == "eye":
                        d = np.hypot((a - 0.5), (v - 0.5))
                        if fname == "north":
                            c = lerp(lerp(hi, base, d * 3.0), lo, np.clip(d - 0.30, 0, 1) * 3)
                            # a slit that lies on its side, like a goat's or an octopus'
                            slit = (np.abs(v - 0.5) < 0.10) & (np.abs(a - 0.5) < 0.34)
                            c[slit] = (16, 8, 12)
                            gl = np.where(slit[..., None], 0, c)
                        else:
                            c = lerp(lo, base, 0.4 * fine)
                    elif b.mat == "glow":
                        c = lerp(lerp(base, lo, 0.5 * nz), hi, 0.7 * fine)
                        gl = c
                    else:
                        c = lerp(base, hi, fine)
                    c = np.array(c, float)
                    fw, fh = iu1 - iu0, iv1 - iv0
                    if b.mat not in ("eye", "glow"):
                        if fh > 3:
                            c[0], c[-1] = lerp(c[0], hi, np.full(fw, 0.20)), lerp(c[-1], lo, np.full(fw, 0.40))
                        if fw > 3:
                            c[:, 0], c[:, -1] = lerp(c[:, 0], lo, np.full(fh, 0.18)), lerp(c[:, -1], lo, np.full(fh, 0.18))
                    c = np.clip(c + rng.uniform(-3, 3, shape)[..., None], 0, 255)
                    sl = (slice(iv0, iv1), slice(iu0, iu1))
                    img[sl] = np.dstack([c, np.full(shape, 255.0)]).astype(np.uint8)
                    if gl is not None:
                        glow[sl] = np.dstack([np.clip(gl, 0, 255), np.full(shape, 255.0)]).astype(np.uint8)
    return Image.fromarray(img, "RGBA"), Image.fromarray(glow, "RGBA")


def heart_icon():
    """The drop: a knot of muscle with a whirl of water still turning in it."""
    im = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    px = im.load()
    for y in range(16):
        for x in range(16):
            dx, dy = x - 7.6, y - 8.4
            r = math.hypot(dx, dy * 1.06)
            edge = 6.2 + 0.7 * math.sin(math.atan2(dy, dx) * 5 + 0.8)
            if r < edge:
                arm = math.sin(2 * math.atan2(dy, dx) - r * 1.35 + 1.0)
                if r < 1.3:
                    c = PAL["glow"][1]
                elif r < 4.4:
                    c = (206, 240, 240) if arm > 0.45 else (70, 158, 178) if arm > -0.3 else (26, 74, 104)
                else:
                    c = PAL["flesh"][1] if dx + dy < -4 else PAL["flesh"][0] if dx + dy < 4 else PAL["flesh"][2]
                px[x, y] = tuple(c) + (255,)
            elif r < edge + 0.85:
                px[x, y] = (30, 12, 28, 255)
    for x, y, c in ((5, 0, "pale"), (5, 1, "pale"), (6, 2, "flesh"), (10, 0, "flesh"), (10, 1, "pale"), (9, 2, "flesh"), (12, 2, "pale"), (3, 2, "flesh")):
        px[x, y] = PAL[c][0] + (255,)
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
 * GENERATED by tools/mobs/charybdis.py: do not edit by hand. The pieces of Charybdis (DESIGN-DOCUMENT §36o), each
 * around its own origin; {@link CharybdisRenderer} places and animates them.
 */
public final class CharybdisRig {
    private CharybdisRig() {}

'''


def write_java(layers):
    out = [HEADER]
    for nm in layers:
        out.append(f'    public static final ModelLayerLocation {nm.upper()} = new ModelLayerLocation(ProjectZero.id("charybdis"), "{nm}");\n')
    for nm, root in layers.items():
        out.append(f"\n    public static LayerDefinition create{nm.capitalize()}() {{\n{java_layer(root, W, H)}\n    }}\n")
    out.append("}\n")
    JAVA.write_text("".join(out), encoding="utf-8")


def main():
    prev = Path(sys.argv[sys.argv.index("--preview") + 1]) if "--preview" in sys.argv else None
    layers = {"lip": build_lip(), "teeth": build_teeth(), "gullet": build_gullet(), "mantle": build_mantle(), "wreck": build_wreck(),
              "eye": build_eye(), "arm": build_arm(), "club": build_club(), "stone": build_stone()}
    allp = Part("root")
    for r in layers.values():
        allp.children += r.children
    print("uv rows", pack(allp, W, H), "of", H)
    tex, glow = paint(layers.values())
    tex.save(TEX / "entity/charybdis.png")
    glow.save(TEX / "entity/charybdis_glow.png")
    heart_icon().save(TEX / "item/heart_of_the_maelstrom.png")
    write_java(layers)
    print("wrote", JAVA)
    if prev:
        prev.mkdir(parents=True, exist_ok=True)
        for nm, view, ctr, sc in (("lip", (140, 24), (0, 0, 0), 10), ("teeth", (150, 30), (0, 0, 0), 13), ("gullet", (160, 10), (0, 40, 0), 6), ("mantle", (30, 40), (0, 0, -40), 6),
                                  ("wreck", (50, 24), (0, -14, -38), 6), ("eye", (24, 10), (0, -12, 0), 12), ("arm", (40, -24), (0, 0, 0), 13), ("club", (40, -30), (0, 0, -30), 7), ("stone", (40, 20), (0, 0, 0), 8)):
            render(layers[nm], tex, {}, view=view, size=(480, 420), scale=sc, ground=False, bg=(150, 170, 190), center=np.array(ctr, float)).save(prev / f"{nm}.png")


if __name__ == "__main__":
    main()
