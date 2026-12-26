"""Rainmane, the Sky River (DESIGN-DOCUMENT §26g): the long Chinese dragon's model, texture and previews.

Run from the repo root:  python3 tools/mobs/rainmane.py [--preview DIR]

Writes client/mob/RainmaneRig.java, textures/entity/rainmane.png, textures/entity/rainmane_glow.png and
textures/item/sky_river_pearl.png. RainmaneRenderer places the pieces: one head, RainmaneRules.LINKS body
links, two pairs of clawed legs, the tail plume and the pearl.

Every piece is built around its own origin with the nose toward -z, up toward -y and 1 px = RainmaneRules.PX
blocks. The owner's reference (2026-12-22) was a rigging clip: one bone chain for the body, springs down the
chain, then the same again for legs, whiskers and mane. The look is our own: jade scales edged in gold, a
vermilion mane and plume, ivory-gold antlers, five gold claws on every foot.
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

ROOT = Path(__file__).resolve().parents[2]
JAVA = ROOT / "src/main/java/com/projectzero/client/mob/RainmaneRig.java"
TEX = ROOT / "src/main/resources/assets/projectzero/textures"
W, H = 1024, 512

WHISKER_LINKS = 11
PLUME_LINKS = 5
MANE_ROWS = 3

PAL = {   # base, light, dark
    "hide": ((34, 116, 98), (112, 192, 146), (12, 52, 52)),
    "plate": ((30, 98, 88), (168, 176, 96), (10, 42, 46)),
    "belly": ((222, 190, 122), (246, 226, 172), (158, 118, 66)),
    "gold": ((214, 164, 62), (255, 226, 138), (128, 80, 26)),
    "horn": ((226, 204, 152), (252, 240, 206), (150, 108, 58)),
    "mane": ((206, 46, 30), (255, 142, 56), (104, 12, 22)),
    "fin": ((214, 58, 32), (255, 170, 70), (112, 16, 22)),
    "brow": ((236, 180, 74), (255, 230, 150), (150, 92, 34)),
    "tooth": ((240, 232, 210), (255, 252, 240), (182, 166, 134)),
    "mouth": ((122, 26, 34), (176, 58, 60), (62, 10, 18)),
    "dark": ((14, 34, 36), (30, 60, 58), (4, 14, 16)),
    "eye": ((255, 208, 70), (255, 250, 200), (190, 96, 10)),
    "pearl": ((190, 236, 255), (255, 255, 255), (112, 178, 236)),
}


# ---------------------------------------------------------------------------------------------- pieces

def sides():
    return (("left", 1, False), ("right", -1, True))


def bx(part, mat, s, x, y, z, w, h, d, mirror=False):
    """A box whose x range is given for the left side and mirrored for the right."""
    part.box(mat, x if s > 0 else -x - w, y, z, w, h, d, mirror)


def lock(parent, name, pivot, rot, length, width, mat="mane"):
    """A lock of hair: two crossed cut-out planes on a thin solid root, pointing back (+z)."""
    p = parent.add(Part(name, pivot, rot))
    p.box(mat + "_solid", -0.9, -width * 0.22, -1.0, 1.8, width * 0.44, length * 0.42)
    p.box(mat, -0.03, -width / 2, 0, 0.06, width, length)
    p.box(mat, -width * 0.36, -0.03, 0, width * 0.72, 0.06, length)
    return p


def build_head():
    root = Part("root")
    h = root.add(Part("head"))
    # skull, cheeks and nape
    h.box("hide", -8, -7.5, -14, 16, 13, 15)
    h.box("hide", -9.2, -4.5, -11.5, 18.4, 8.5, 10)
    h.box("hide", -6.5, -8.8, -13, 13, 2, 12)
    h.box("hide", -7.5, -6.5, 0, 15, 13.5, 5)
    # long muzzle, stepping down to a round nose
    h.box("hide", -6.4, -4.6, -21, 12.8, 8.2, 8)
    h.box("hide", -5.6, -3.4, -31, 11.2, 6.6, 11)
    h.box("hide", -6.2, -4.6, -34.5, 12.4, 6.6, 5)
    h.box("plate", -4.6, -6.0, -34, 9.2, 1.8, 4)
    h.box("plate", -1.8, -5.2, -31, 3.6, 1.6, 17)
    for k in range(3):
        h.box("plate", -4.4 + k * 0.3, -4.4 - k * 0.2, -29.5 + k * 4.2, 8.8 - k * 0.6, 1.3, 3.0)
    # curled upper lip with a gold edge
    h.box("gold", -6.0, 2.4, -34, 12, 1.4, 20)
    h.box("mouth", -4.8, 3.2, -32.5, 9.6, 0.8, 22)
    for nm, s, m in sides():
        bx(h, "dark", s, 3.0, -3.4, -34.9, 2.0, 1.8, 0.8, m)                       # nostrils
        bx(h, "gold", s, 2.4, -4.5, -35.0, 3.4, 1.2, 3.4, m)
        bx(h, "gold", s, 5.6, -8.0, -19.0, 4.0, 2.4, 10.5, m)                       # brow ridge
        bx(h, "dark", s, 5.4, -5.8, -18.4, 3.0, 5.6, 7.4, m)                        # eye socket and eye
        bx(h, "eye", s, 6.0, -5.3, -18.8, 3.0, 4.4, 6.6, m)
        A.eyelid(h, h.boxes[0].mat, (6.0 if s > 0 else -9.0, -5.3, -18.8, 3.0, 4.4, 6.6))
        bx(h, "plate", s, 8.8, -3.4, -10.5, 1.2, 5.5, 3.6, m)                       # cheek plates
        bx(h, "plate", s, 8.9, -2.2, -6.4, 1.2, 5.0, 3.6, m)
        # two long fangs over the lip, then a row of teeth
        bx(h, "tooth", s, 4.2, 3.6, -32.6, 1.7, 6.4, 1.9, m)
        bx(h, "tooth", s, 4.5, 3.6, -27.4, 1.3, 4.2, 1.5, m)
        for k in range(4):
            bx(h, "tooth", s, 4.7, 3.6, -24.4 + k * 2.6, 0.9, 2.2 - k * 0.2, 1.1, m)
    jaw = h.add(Part("jaw", (0, 4.4, -9), (0.10, 0, 0)))
    jaw.box("hide", -7.0, 0, -7, 14, 4.6, 9)
    jaw.box("hide", -5.2, 0.4, -22.5, 10.4, 3.8, 16)
    jaw.box("belly", -4.2, 3.8, -21.5, 8.4, 1.2, 22)
    jaw.box("mouth", -4.3, 0.0, -21.8, 8.6, 0.8, 20)
    tongue = jaw.add(Part("tongue", (0, -0.2, -5), (-0.05, 0, 0)))
    tongue.box("mouth", -2.0, -0.9, -12, 4, 1.1, 12)
    for nm, s, m in sides():
        bx(jaw, "tooth", s, 3.4, -4.4, -21.6, 1.5, 4.9, 1.6, m)
        for k in range(4):
            bx(jaw, "tooth", s, 3.8, -1.8, -18.0 + k * 3.0, 0.9, 2.2, 1.1, m)
        lock(jaw, f"{nm}_jaw_lock", (s * 5.6, 2.6, -4), (-0.35, s * 0.45, 0), 15, 7)
    beard = jaw.add(Part("beard", (0, 4.2, -18.5), (-1.05, 0, 0)))
    lock(beard, "beard_a", (0, 0, 0), (0, 0, 0), 15, 8)
    lock(beard, "beard_b", (2.2, 0, 4), (0.12, 0.25, 0.5), 12, 6)
    lock(beard, "beard_c", (-2.2, 0, 4), (0.12, -0.25, -0.5), 12, 6)

    for nm, s, m in sides():
        # antlers: a beam in three bends with four tines, leaning out and back
        a = h.add(Part(f"{nm}_antler", (s * 4.6, -8.0, -7.5), (0.92, s * 0.42, 0)))
        a.box("horn", -1.7, -1.7, -1, 3.4, 3.4, 10, m)
        a.box("gold", -2.2, -2.2, -1.2, 4.4, 4.4, 1.8, m)
        t0 = a.add(Part(f"{nm}_tine0", (0, -1, 4.5), (0.95, 0, 0)))
        t0.box("horn", -0.9, -0.9, 0, 1.8, 1.8, 6.5, m)
        a2 = a.add(Part(f"{nm}_antler2", (0, 0, 8.4), (-0.42, s * 0.30, 0)))
        a2.box("horn", -1.35, -1.35, 0, 2.7, 2.7, 11, m)
        t1 = a2.add(Part(f"{nm}_tine1", (0, -0.6, 3.0), (0.95, s * 0.35, 0)))
        t1.box("horn", -0.8, -0.8, 0, 1.6, 1.6, 8.0, m)
        t1.box("horn", -0.45, -0.45, 7.6, 0.9, 0.9, 3.2, m)
        a3 = a2.add(Part(f"{nm}_antler3", (0, 0, 10.4), (0.38, s * -0.18, 0)))
        a3.box("horn", -1.0, -1.0, 0, 2.0, 2.0, 8.5, m)
        a3.box("horn", -0.55, -0.55, 8, 1.1, 1.1, 5.0, m)
        t2 = a3.add(Part(f"{nm}_tine2", (0, 0, 3.5), (0.75, s * 0.40, 0)))
        t2.box("horn", -0.65, -0.65, 0, 1.3, 1.3, 7.0, m)
        t3 = a2.add(Part(f"{nm}_tine3", (0, 0.4, 7.0), (-0.70, s * 0.35, 0)))
        t3.box("horn", -0.6, -0.6, 0, 1.2, 1.2, 5.5, m)
        # leaf ears
        e = h.add(Part(f"{nm}_ear", (s * 8.2, -5.2, -4), (0.18, s * 0.72, 0)))
        e.box("hide", -0.9, -2.4, 0, 1.8, 4.8, 6, m)
        e.box("belly", (0.55 if s > 0 else -1.25), -1.7, 1, 0.7, 3.4, 7, m)
        e.box("hide", -0.7, -1.5, 5.5, 1.4, 3.0, 4, m)
        # bushy gold eyebrows
        lock(h, f"{nm}_brow", (s * 7.6, -7.6, -15.5), (0.50, s * 0.42, 0), 14, 7, "brow")
        # whiskers: long springy chains from the side of the nose
        parent, piv, rot = h, (s * 6.0, -0.6, -31.5), (0.05, s * 1.05, 0)
        for k in range(WHISKER_LINKS):
            w = parent.add(Part(f"{nm}_whisker{k}", piv, rot))
            r = 0.80 - 0.058 * k
            w.box("gold", -r, -r, -0.4, 2 * r, 2 * r, 5.9, m)
            # an S: out and back past the cheek, dipping, then lifting to a curled tip
            parent, piv, rot = w, (0, 0, 5.2), (-0.10 if k < 4 else 0.13, s * (-0.17 if k < 4 else 0.06), 0)
        # mane: rows of locks swept back from the cheeks, up over the nape
        for row in range(MANE_ROWS):
            for k in range(5):
                ang = -1.35 + k * 0.58                       # -pi/2 is the crown, +1 the jaw line
                r = 7.6 + row * 0.5
                x, y = math.cos(ang) * r * 1.05, math.sin(ang) * r
                ln = (24, 21, 17)[row] - abs(k - 1.5) * 1.6
                splay = (0.34, 0.52, 0.72)[row]
                lock(h, f"{nm}_mane{row}_{k}", (s * x, y - 0.5, 2.6 - row * 3.6),
                     (-math.sin(ang) * splay, s * math.cos(ang) * splay, s * (ang * 0.5 + 0.4)), ln, 8.6)
    for row in range(3):
        lock(h, f"mane_top{row}", (0, -8.2, 2.0 - row * 4.2), (0.42 + row * 0.16, 0, 0), 25 - row * 4, 10)
    return root


def build_body():
    """One body link. Two shingled scale collars, belly plates, a gold-edged back ridge and the flame fin."""
    root = Part("root")
    b = root.add(Part("link"))
    b.box("hide", -10, -6.2, -6.4, 20, 12.4, 12.8)
    b.box("hide", -6.2, -10, -6.4, 12.4, 20, 12.8)
    b.box("hide", -8.5, -8.5, -6.2, 17, 17, 12.4)
    # collar of raised scales on the back half, so every link overlaps the next like armour
    b.box("hide", -10.6, -5.4, -1.2, 21.2, 10.2, 6.6)
    b.box("hide", -5.4, -10.6, -1.2, 10.8, 3.0, 6.6)
    b.box("hide", -9.1, -9.1, -0.8, 18.2, 15.0, 6.0)
    for k in range(2):
        b.box("belly", -5.8, 8.6, -6.6 + k * 6.4, 11.6, 2.4, 5.9)
        b.box("belly", -7.7, 7.2, -6.2 + k * 6.4, 15.4, 2.0, 5.3)
    b.box("plate", -3.0, -11.6, -6.2, 6.0, 1.6, 12.0)
    b.box("gold", -1.3, -12.6, -5.6, 2.6, 1.4, 10.8)
    for nm, s, m in sides():
        for k in range(2):                                   # big flank scales, two staggered rows
            bx(b, "plate", s, 9.7, -4.6, -5.8 + k * 6.0, 1.5, 4.2, 5.2, m)
            bx(b, "plate", s, 9.6, 0.4, -2.8 + k * 6.0, 1.4, 3.8, 5.2, m)
    fin = b.add(Part("fin", (0, -11.4, -5.5), (0, 0, 0)))
    fin.box("fin", -0.03, -11, 0, 0.06, 12, 17)
    fin.box("fin_solid", -0.7, -3.0, 0.5, 1.4, 4, 8)
    return root


def build_leg():
    """One clawed leg hanging straight down from its shoulder, toes forward (-z). Same rig for all four."""
    root = Part("root")
    for nm, s, m in sides():
        u = root.add(Part(f"{nm}_upper"))
        u.box("hide", -4.6, -5.0, -5.4, 9.2, 13, 10.8, m)
        u.box("hide", -3.8, 6, -4.4, 7.6, 10, 8.4, m)
        bx(u, "plate", s, 3.6, -4.0, -4.2, 1.8, 8.5, 8.4, m)
        bx(u, "plate", s, 3.0, 5.4, -3.4, 1.6, 7.0, 6.4, m)
        lock(u, f"{nm}_elbow_a", (s * 1.0, 12.5, 3.0), (-0.10, s * 0.20, 0), 19, 9)
        lock(u, f"{nm}_elbow_b", (s * 1.5, 8.5, 3.0), (0.25, s * 0.32, 0), 14, 7)
        lo = u.add(Part(f"{nm}_lower", (0, 14.5, 0), (0, 0, 0)))
        lo.box("hide", -3.2, -2.5, -3.4, 6.4, 9.5, 7.0, m)
        lo.box("hide", -2.7, 6, -2.8, 5.4, 8.5, 5.6, m)
        lo.box("gold", -3.1, 10.6, -3.2, 6.2, 1.8, 6.4, m)
        lo.box("plate", -2.2, -2.0, -4.3, 4.4, 11, 1.4, m)
        f = lo.add(Part(f"{nm}_foot", (0, 13.6, 0), (0, 0, 0)))
        f.box("hide", -4.6, -1.8, -6.0, 9.2, 4.4, 9.0, m)
        f.box("belly", -3.8, 2.2, -5.4, 7.6, 1.2, 8.0, m)
        f.box("plate", -3.4, -2.8, -5.4, 6.8, 1.4, 7.2, m)
        # five gold claws: four spread in front, one opposing thumb behind
        for k in range(5):
            back = k == 4
            if back:
                piv, rot = (0, 0.4, 2.4), (0.10, math.pi, 0)
            else:
                piv, rot = ((k - 1.5) * 2.7, 0.2, -5.2), (0.10, (1.5 - k) * 0.30, 0)
            t = f.add(Part(f"{nm}_toe{k}", piv, rot))
            t.box("hide", -1.5, -1.5, -6.2, 3.0, 3.2, 7.2, m)
            t.box("plate", -1.1, -2.1, -5.4, 2.2, 0.9, 5.4, m)
            c = t.add(Part(f"{nm}_claw{k}", (0, -0.2, -5.6), (0.42, 0, 0)))
            c.box("gold", -1.2, -1.3, -5.0, 2.4, 2.7, 5.6, m)
            c2 = c.add(Part(f"{nm}_clawtip{k}", (0, -0.1, -4.6), (0.52, 0, 0)))
            c2.box("gold", -0.8, -0.9, -4.6, 1.6, 1.8, 5.0, m)
            c2.box("gold", -0.4, -0.2, -6.8, 0.8, 0.9, 2.6, m)
    return root


def build_tail():
    """The tail tip and its flame plume: a chain of links, each with an upright and a flat blade of flame."""
    root = Part("root")
    t = root.add(Part("tip"))
    t.box("hide", -5.4, -5.4, -7, 10.8, 10.8, 10)
    t.box("hide", -4.0, -4.0, 2, 8, 8, 9)
    t.box("belly", -3.2, 4.6, -6.6, 6.4, 1.4, 9)
    t.box("gold", -4.6, -4.6, 8.4, 9.2, 9.2, 2.0)
    parent, piv = t, (0, 0, 9)
    for k in range(PLUME_LINKS):
        p = parent.add(Part(f"plume{k}", piv))
        r = 2.6 - 0.45 * k
        p.box("mane_solid", -r, -r, -1, 2 * r, 2 * r, 13)
        # tongues of flame that fan out from the link, longest in the middle of the plume
        ln = (24, 29, 30, 27, 24)[k]
        for j in range(4):
            a = j * math.pi / 2
            sp = (0.50, 0.44, 0.36, 0.28, 0.16)[k]
            lock(p, f"plume{k}_{j}", (0, 0, 1), (-math.sin(a) * sp, math.cos(a) * sp, a), ln, 12)
        parent, piv = p, (0, 0, 11.6)
    return root


def build_pearl():
    root = Part("root")
    p = root.add(Part("pearl"))
    # a sphere in steps: each slab a touch smaller than the one it sits on
    for a, b in ((4.8, 2.0), (4.4, 3.0), (3.7, 3.7)):
        for w, h, d in {(a, b, b), (b, a, b), (b, b, a), (a, b, b)} if a != b else {(a, a, a)}:
            p.box("pearl", -w, -h, -d, 2 * w, 2 * h, 2 * d)
    # flame licks swept back off it, joined at the root
    for k in range(4):
        f = root.add(Part(f"flame{k}", (0, 0, 0), (0.34, 0, k * math.pi / 2 + 0.4)))
        f.box("pearlfire", -0.03, -5.4, 1.5, 0.06, 5.4, 12)
    return root


# ---------------------------------------------------------------------------------------------- texture

def lerp(a, b, t):
    return np.asarray(a, float) + (np.asarray(b, float) - np.asarray(a, float)) * np.clip(t, 0, 1)[..., None]


def noise(P, f, seed):
    """Cheap smooth noise from a few sine products; good enough to break up flat colour."""
    x, y, z = P[..., 0] * f + seed, P[..., 1] * f + seed * 1.7, P[..., 2] * f + seed * 0.6
    return 0.5 + 0.25 * (np.sin(x * 1.7 + np.sin(z * 1.1)) * np.cos(y * 1.3 + x * 0.4)
                         + np.sin(z * 2.1 + y * 0.9) * np.cos(x * 0.8 - z * 0.5))


def face_axes(b):
    x0, y0, z0, x1, y1, z1 = b.x, b.y, b.z, b.x + b.w, b.y + b.h, b.z + b.d
    return {
        "top": ((x0, y0, z1), (x1 - x0, 0, 0), (0, 0, z0 - z1), (0, -1, 0)),
        "bottom": ((x0, y1, z1), (x1 - x0, 0, 0), (0, 0, z0 - z1), (0, 1, 0)),
        "west": ((x0, y0, z1), (0, 0, z0 - z1), (0, y1 - y0, 0), (-1, 0, 0)),
        "north": ((x0, y0, z0), (x1 - x0, 0, 0), (0, y1 - y0, 0), (0, 0, -1)),
        "east": ((x1, y0, z0), (0, 0, z1 - z0), (0, y1 - y0, 0), (1, 0, 0)),
        "south": ((x1, y0, z1), (x0 - x1, 0, 0), (0, y1 - y0, 0), (0, 0, 1)),
    }


def scales(c, along, across, size, hi, lo, rim):
    """Overlapping rounded scales, tips pointing back: dark where one tucks under the last, gold at the lip."""
    q = across / size
    row0 = np.floor(along / size)
    best = c
    row = row0
    odd = np.mod(row, 2) * 0.5
    fc = np.mod(q + odd, 1.0) - 0.5
    fa = along / size - row
    edge = 0.62 + 0.38 * np.sqrt(np.clip(1 - (fc * 2) ** 2, 0, 1))      # rounded lip
    inside = fa / edge
    c = lerp(best, lo, 0.62 - inside * 0.75)
    c = lerp(c, hi, (inside - 0.45) * 0.9)
    lip = (inside > 0.80) & (inside <= 1.0)
    c = np.where(lip[..., None], lerp(c, rim, np.full(fa.shape, 0.55)), c)
    c = np.where((inside > 1.0)[..., None], lerp(best, lo, np.full(fa.shape, 0.85)), c)
    return c


def paint(roots, seed=11):
    rng = np.random.default_rng(seed)
    img = np.zeros((H, W, 4), np.uint8)
    glow = np.zeros((H, W, 4), np.uint8)
    for root in roots:
        tr = world_transforms(root, {})
        for part in root.walk():
            if part.name not in tr:
                continue
            R, t0 = tr[part.name]
            for b in part.boxes:
                solid = b.mat.endswith("_solid")
                mat = b.mat[:-6] if solid else b.mat
                pal = PAL.get({"plume": "mane", "pearlfire": "pearl"}.get(mat, mat))
                base, hi, lo = pal
                regs, axes = face_regions(b), face_axes(b)
                for fname, (u0, v0, u1, v1) in regs.items():
                    iu0, iv0 = int(math.floor(u0)), int(math.floor(v0))
                    iu1, iv1 = max(iu0 + 1, math.ceil(u1)), max(iv0 + 1, math.ceil(v1))
                    iu1, iv1 = min(iu1, W), min(iv1, H)
                    xs, ys = np.meshgrid(np.arange(iu0, iu1), np.arange(iv0, iv1))
                    a = np.clip((xs + 0.5 - u0) / max(1e-6, u1 - u0), 0, 1)
                    v = np.clip((ys + 0.5 - v0) / max(1e-6, v1 - v0), 0, 1)
                    if b.mirror:
                        a = 1 - a
                    o, du, dv, n = (np.array(q, float) for q in axes[fname])
                    L = o + a[..., None] * du + v[..., None] * dv             # local point
                    P = L @ R.T + t0                                           # rest-pose point
                    nw = R @ n
                    shape = a.shape
                    c = np.broadcast_to(np.array(base, float), shape + (3,)).copy()
                    nz = noise(P, 0.35, 3.0)
                    alpha = np.ones(shape, bool)
                    gl = None
                    flat = min(b.w, b.h, b.d) < 0.2
                    if flat:
                        thin_x = b.w < 0.2
                        if (thin_x and fname not in ("west", "east")) or (not thin_x and fname not in ("top", "bottom")):
                            continue
                        t = (L[..., 2] - b.z) / b.d
                        k = ((L[..., 1] - b.y) / b.h if thin_x else (L[..., 0] - b.x) / b.w) - 0.5     # -0.5..0.5 across
                        phase = (abs(hash_name(part.name)) % 100) / 16.0
                        if mat == "fin":
                            # a swept flame: rises fast, hooks back to a point, with a smaller tongue behind
                            up = 0.5 - k
                            tip = 0.12 + 0.62 * up ** 0.75
                            alpha = (t > tip - 0.10 * (1 - up)) & (t < tip + 0.34 * (1 - up) ** 0.8)
                            alpha |= (up < 0.5) & (t > 0.55 + up * 0.45) & (t < 0.62 + up * 0.45 + 0.30 * (0.5 - up))
                            alpha |= up < 0.12
                            c = lerp(lerp(lo, base, up * 2.2), hi, up * 1.5 - 0.55)
                            c = lerp(c, lo, 0.5 * (np.mod(L[..., 2] - L[..., 1] * 0.6, 3.0) < 1.0))
                        elif mat == "pearlfire":
                            alpha = np.abs(k + 0.18 * np.sin(t * 6)) < 0.42 * (1 - t) ** 0.8
                            c = lerp(hi, lo, t)
                            gl = c * 0.35
                        else:
                            wav = 0.10 * np.sin(t * 5.2 + phase) * t
                            half = 0.5 * np.clip(1.05 - t, 0, 1) ** (0.62 if mat != "plume" else 0.45)
                            if mat == "plume":
                                half = half * np.clip(0.35 + t * 2.4, 0, 1)
                            d = np.abs(k - wav)
                            # split the edge into separate pointed strands
                            comb = 0.5 + 0.5 * np.sin((k * (b.h if thin_x else b.w)) * 1.9 + phase * 2)
                            alpha = d < half * (0.62 + 0.38 * comb * (1 - t * 0.25))
                            alpha &= t < 0.72 + 0.28 * comb
                            strand = np.mod(k * (b.h if thin_x else b.w) + np.sin(t * 5 + phase) * 1.2, 3.0)
                            c = lerp(lerp(lo, base, t * 2.4 + 0.15), hi, (t - 0.45) * 1.7)
                            c = lerp(c, hi, 0.32 * (strand < 1.0))
                            c = lerp(c, lo, 0.42 * (strand > 2.0))
                    elif mat in ("hide", "plate"):
                        along = P[..., 2] if abs(nw[2]) < 0.7 else P[..., 1]
                        if part.name.endswith(("upper", "lower")):
                            along = P[..., 1]
                        across = P[..., 0] if abs(nw[1]) > 0.7 or abs(nw[2]) > 0.7 else P[..., 1]
                        if part.name.endswith(("upper", "lower")):
                            across = P[..., 2] if abs(nw[0]) > 0.7 else P[..., 0]
                        c = lerp(base, lo, 0.35 * nz + 0.15)
                        up = -nw[1]
                        if up > 0.5:
                            c = lerp(c, lo, np.full(shape, 0.28))
                        if mat == "hide":
                            size = 5.0 if part.name == "link" else 3.0
                            c = scales(c, along + 200, across + 200, size, hi, lo, (150, 170, 92))
                            if up < -0.6 and part.name in ("link", "tip", "jaw", "head"):
                                c = lerp(PAL["belly"][0], PAL["belly"][2], nz)
                        else:       # plates: a gradient to a gold lip at the back edge
                            back = (L[..., 2] - b.z) / b.d if abs(n[2]) < 0.5 else np.full(shape, 0.5)
                            c = lerp(lerp(lo, base, back * 1.5), PAL["hide"][1], back * 0.75 - 0.1)
                            c = np.where((back > 1 - 1.3 / max(2.0, b.d))[..., None], np.array(PAL["gold"][0], float), c)
                    elif mat == "belly":
                        band = np.mod(P[..., 2], 3.2)
                        c = lerp(base, hi, (band - 1.0) * 0.5)
                        c = lerp(c, lo, 0.75 * (band < 0.8) + 0.25 * nz)
                    elif mat in ("horn", "gold", "tooth"):
                        t = (L[..., 2] - b.z) / b.d if b.d >= b.h else (L[..., 1] - b.y) / b.h
                        c = lerp(lerp(lo, base, 0.35 + v * -0.2 + nz), hi, (1 - v) * 0.75 if abs(n[1]) < 0.5 else np.full(shape, 0.45))
                        if mat == "horn":
                            c = lerp(c, lo, 0.35 * (np.mod(L[..., 2] + nz, 2.6) < 0.8))
                        if "claw" in part.name:                # claws: bright gold, dark at the root, pale tip
                            c = lerp(c, lo, 0.8 - 1.5 * (1 - t)) if "tip" not in part.name else lerp(c, hi, (1 - t) * 0.8)
                    elif mat == "eye":
                        # a slit pupil on a glowing amber eye
                        zc = (L[..., 2] - b.z) / b.d
                        c = lerp(hi, base, np.abs(zc - 0.42) * 2.4)
                        pupil = np.abs(zc - 0.42) < 0.13
                        c[pupil] = (28, 10, 6)
                        gl = np.where(pupil[..., None], 0, c)
                    elif mat == "pearl":
                        c = lerp(hi, lo, v * 0.7 + nz * 0.3)
                        gl = c * 0.22
                    elif mat == "mouth":
                        c = lerp(base, lo, nz)
                    if solid:
                        t = (L[..., 2] - b.z) / b.d
                        c = lerp(lo, base, t * 0.8 + 0.1)
                        c = lerp(c, lo, 0.4 * (np.mod(v * b.h * 1.4, 2.0) < 1.0))
                    if not flat:                                               # soft bevel gives each box depth
                        fw, fh = iu1 - iu0, iv1 - iv0
                        if fh > 3:
                            c[0] = lerp(c[0], hi, np.full(fw, 0.18))
                            c[-1] = lerp(c[-1], lo, np.full(fw, 0.38))
                        if fw > 3:
                            c[:, 0] = lerp(c[:, 0], lo, np.full(fh, 0.15))
                            c[:, -1] = lerp(c[:, -1], lo, np.full(fh, 0.15))
                    c = np.clip(c + rng.uniform(-3, 3, shape)[..., None], 0, 255)
                    sl = (slice(iv0, iv1), slice(iu0, iu1))
                    img[sl] = np.where(alpha[..., None], np.dstack([c, np.full(shape, 255.0)]), 0).astype(np.uint8)
                    if gl is not None:
                        glow[sl] = np.where(alpha[..., None], np.dstack([np.clip(gl, 0, 255), np.full(shape, 255.0)]), 0).astype(np.uint8)
    return Image.fromarray(img, "RGBA"), Image.fromarray(glow, "RGBA")


def hash_name(s):
    v = 7
    for ch in s:
        v = (v * 31 + ord(ch)) & 0xFFFF
    return v


def pearl_icon():
    """The drop: a pale storm-blue pearl held in a curl of vermilion flame with a gold claw under it."""
    im = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    px = im.load()
    cx, cy, r = 7.5, 8.0, 4.4
    for y in range(16):
        for x in range(16):
            d = math.hypot(x - cx, y - cy)
            if d <= r:
                l = max(0.0, 1 - math.hypot(x - cx + 1.6, y - cy + 1.8) / 6.2)
                px[x, y] = tuple(int(a + (b - a) * l) for a, b in zip((74, 128, 196), (238, 252, 255))) + (255,)
            elif d <= r + 1.0:
                px[x, y] = (32, 58, 104, 255)
    px[5, 5] = px[6, 5] = px[5, 6] = (255, 255, 255, 255)
    flame = {(11, 3): 1, (12, 2): 2, (12, 3): 1, (13, 4): 1, (12, 4): 0, (13, 5): 0, (13, 6): 1, (14, 6): 2, (13, 7): 0,
             (10, 2): 1, (10, 1): 2, (9, 2): 0, (3, 3): 1, (2, 4): 1, (2, 3): 2, (2, 5): 0, (1, 6): 1, (2, 6): 0, (1, 5): 2}
    for (x, y), k in flame.items():
        px[x, y] = ((168, 30, 26), (222, 70, 34), (255, 168, 72))[k] + (255,)
    claw = {(4, 13): 1, (5, 13): 1, (6, 14): 1, (7, 14): 2, (8, 14): 2, (9, 14): 1, (10, 13): 1, (11, 13): 1,
            (3, 12): 2, (12, 12): 2, (3, 11): 2, (12, 11): 2, (5, 14): 0, (10, 14): 0, (7, 15): 0, (8, 15): 0}
    for (x, y), k in claw.items():
        px[x, y] = ((122, 78, 28), (208, 156, 60), (255, 226, 138))[k] + (255,)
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
 * GENERATED by tools/mobs/rainmane.py: do not edit by hand. The pieces of Rainmane, the Sky River
 * (DESIGN-DOCUMENT §26g), each around its own origin; {@link RainmaneRenderer} places and animates them.
 */
public final class RainmaneRig {
    private RainmaneRig() {}

'''


def write_java(layers):
    out = [HEADER]
    out.append(f"    public static final int WHISKER_LINKS = {WHISKER_LINKS};\n")
    out.append(f"    public static final int PLUME_LINKS = {PLUME_LINKS};\n")
    out.append(f"    public static final int MANE_ROWS = {MANE_ROWS};\n\n")
    for nm in layers:
        out.append(f'    public static final ModelLayerLocation {nm.upper()} = new ModelLayerLocation(ProjectZero.id("rainmane"), "{nm}");\n')
    for nm, root in layers.items():
        out.append(f"\n    public static LayerDefinition create{nm.capitalize()}() {{\n{java_layer(root, W, H)}\n    }}\n")
    out.append("}\n")
    JAVA.write_text("".join(out), encoding="utf-8")


def assemble(layers, n=16, legs=(4, 12), step=10.6):
    """A static S-curve of the whole creature for previews (the renderer does this live)."""
    root = Part("root")

    def clone(p, tag):
        q = Part(p.name + tag, p.pivot, p.rot, p.boxes)
        q.children = [clone(c, tag) for c in p.children]
        return q

    pos, yaw = np.array([0.0, 0.0, 0.0]), 0.0
    root.children += [clone(c, "") for c in layers["head"].children]
    pitch = 0.0
    for i in range(n + 1):
        yaw = 0.75 * math.sin(i * 0.42)
        pitch = 0.45 * math.sin(i * 0.55 + 0.4)
        d = rot_matrix(pitch, yaw, 0) @ np.array([0, 0, step])
        pos = pos + d * (0.9 if i else 1.0)
        piece = layers["body"] if i < n else layers["tail"]
        holder = Part(f"h{i}", tuple(pos), (pitch, yaw, 0))
        holder.children = [clone(c, f"#{i}") for c in piece.children]
        if i in legs:
            for c in layers["leg"].children:
                s = 1 if c.name.startswith("left") else -1
                q = clone(c, f"#{i}")
                q.pivot, q.rot = (s * 8.5, 5.0, 0), (0.55, 0, s * -0.32)
                for sub in q.walk():
                    if "_lower" in sub.name:
                        sub.rot = (-0.75, 0, 0)
                    if "_foot" in sub.name:
                        sub.rot = (0.45, 0, 0)
                holder.children.append(q)
        root.children.append(holder)
    return root


def main():
    prev = Path(sys.argv[sys.argv.index("--preview") + 1]) if "--preview" in sys.argv else None
    layers = {"head": build_head(), "body": build_body(), "leg": build_leg(), "tail": build_tail(), "pearl": build_pearl()}
    allp = Part("root")
    for r in layers.values():
        allp.children += r.children
    print("uv rows", pack(allp, W, H), "of", H)
    tex, glow = paint(layers.values())
    (TEX / "entity").mkdir(parents=True, exist_ok=True)
    tex.save(TEX / "entity/rainmane.png")
    glow.save(TEX / "entity/rainmane_glow.png")
    pearl_icon().save(TEX / "item/sky_river_pearl.png")
    write_java(layers)
    print("wrote", JAVA)
    if prev:
        prev.mkdir(parents=True, exist_ok=True)
        bg = (150, 170, 190)
        for nm, view, ctr, sc in (("head", (40, 12), (0, -2, -10), 9), ("head", (90, 4), (0, -4, -6), 9), ("head", (8, 8), (0, -4, -6), 9),
                                  ("body", (40, 18), (0, 0, 0), 16), ("leg", (50, 8), (0, 16, 0), 11), ("tail", (60, 25), (0, 0, 30), 7)):
            root = layers[nm]
            if nm == "leg":
                root = Part("root", children=[c for c in root.children if c.name.startswith("left")])
            render(root, tex, {}, view=view, size=(720, 620), scale=sc, ground=False, bg=bg,
                   center=np.array(ctr, float)).save(prev / f"{nm}_{view[0]}.png")
        full = assemble(layers)
        render(full, tex, {}, view=(62, 14), size=(1500, 760), scale=5.6, ground=False, bg=bg,
               center=np.array([10, 5, 82], float)).save(prev / "full.png")


if __name__ == "__main__":
    main()
