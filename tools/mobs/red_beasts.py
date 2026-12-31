"""The creatures of the later red gate worlds (DESIGN-DOCUMENT §28b and §29f).

The Underside: lattice husks, lamp husks and wire crawlers, all of them people and things the cables took, and the
Suspended Saint, whom they hang from. The Quiet After: pale walkers, wire shrikes, the Last Keeper of the lighthouse and
the Lingering. Not run on its own: tools/mobs/wave.py imports this last and appends MOBS.
"""
from __future__ import annotations

import math

import anatomy as A
import wave as W
from anatomy import kid, lock, sb
from den_beasts import side_box
from den_beasts_2 import LR, joint
from mobmodel import Part

W.MATS.update({
    "us_skin": ((146, 144, 142), (188, 186, 182), (92, 90, 92), "skin", False),
    "us_wrap": ((96, 96, 100), (134, 134, 138), (56, 56, 62), "cloth", False),
    "us_steel": ((122, 128, 136), (186, 194, 202), (66, 70, 80), "metal", False),
    "us_dark": ((52, 54, 62), (88, 92, 102), (26, 27, 34), "metal", False),
    "us_cable": ((40, 41, 46), (74, 76, 84), (20, 20, 24), "chain", False),
    "us_copper": ((168, 104, 66), (222, 160, 110), (104, 58, 38), "metal", False),
    "us_rust": ((126, 74, 50), (164, 106, 72), (76, 42, 32), "rock", False),
    "us_lamp": ((255, 240, 206), (255, 255, 246), (246, 204, 130), "flame", True),
    "us_wick": ((255, 150, 74), (255, 220, 160), (214, 84, 34), "flame", True),
    "us_glass": ((168, 176, 176), (214, 222, 220), (112, 120, 124), "glass", False),
    "us_robe": ((172, 168, 160), (208, 204, 196), (112, 108, 104), "cloth", False),
    "us_halo": ((206, 178, 118), (246, 226, 172), (138, 110, 66), "metal", False),
    "qa_skin": ((226, 222, 214), (246, 244, 238), (176, 170, 164), "skin", False),
    "qa_coat": ((184, 190, 200), (214, 220, 228), (128, 134, 148), "cloth", False),
    "qa_lining": ((150, 154, 170), (182, 186, 200), (102, 106, 122), "cloth", False),
    "qa_wheat": ((232, 218, 172), (252, 244, 212), (182, 162, 116), "leaf", False),
    "qa_straw": ((206, 188, 140), (236, 222, 182), (150, 130, 90), "grain", False),
    "qa_ribbon": ((206, 126, 130), (236, 172, 172), (146, 78, 88), "cloth", False),
    "qa_feather": ((214, 214, 220), (244, 244, 248), (150, 152, 166), "feather", False),
    "qa_feather_dk": ((132, 136, 152), (170, 174, 188), (84, 88, 104), "feather", False),
    "qa_beak": ((96, 92, 100), (146, 140, 148), (54, 50, 60), "smooth", False),
    "qa_eye": ((120, 168, 210), (232, 246, 255), (60, 100, 150), "eye", True),
    "qa_iron": ((96, 104, 116), (146, 156, 168), (54, 60, 72), "metal", False),
    "qa_brass": ((186, 160, 104), (232, 212, 158), (120, 98, 60), "metal", False),
    "qa_oil": ((74, 86, 104), (110, 124, 142), (44, 52, 68), "leather", False),
    "qa_light": ((214, 240, 255), (255, 255, 255), (150, 206, 244), "flame", True),
    "qa_hair": ((206, 198, 186), (234, 228, 218), (150, 140, 130), "fur", False),
    "qa_dress": ((222, 214, 212), (244, 238, 236), (170, 160, 164), "cloth", False),
    "qa_wood": ((142, 128, 114), (180, 166, 150), (96, 84, 76), "plank", False),
})
CB, ST, DK, CU = "us_cable", "us_steel", "us_dark", "us_copper"


def rod(p, mat, a, b, w):
    """A square bar from a to b."""
    d = [b[i] - a[i] for i in range(3)]
    n = math.sqrt(sum(v * v for v in d))
    q = kid(p, a, (math.asin(d[2] / n), 0, math.atan2(-d[0], d[1])))
    q.box(mat, -w / 2, 0, -w / 2, w, n, w)
    return q


def line(p, names, at, rot, seg, w, mat=CB, bend=0.12, end=None):
    """A hanging cable in named links (cable1, cable2 ...), so that it swings. names: an iterator of numbers."""
    for i, l in enumerate(seg):
        p = p.add(Part(f"cable{next(names)}", at, rot if i == 0 else (bend, 0, 0)))
        p.box(mat, -w / 2, 0, -w / 2, w, l + 0.2, w)
        p.box(DK, -w * 0.75, l - 0.5, -w * 0.75, w * 1.5, 0.6, w * 1.5)
        at = (0, l, 0)
    if end == "hook":
        p.box(ST, -0.35, at[1], -0.35, 0.7, 1.4, 0.7).box(ST, -0.35, at[1] + 1.2, -1.6, 0.7, 0.6, 1.9).box(ST, -0.35, at[1] + 0.3, -1.7, 0.7, 1.4, 0.6)
    if end == "plug":
        p.box(CU, -0.7, at[1], -0.7, 1.4, 1.6, 1.4).box(ST, -0.45, at[1] + 1.5, -0.2, 0.3, 0.9, 0.4).box(ST, 0.15, at[1] + 1.5, -0.2, 0.3, 0.9, 0.4)
    return p


def lattice(p, w, h, d, y, n, mat=ST, t=0.4):
    """Four corner posts from y up to y - h, with rungs and crossed braces on all sides: a mast."""
    for sx in (1, -1):
        for sz in (1, -1):
            p.box(mat, sx * w / 2 - t / 2, y - h, sz * d / 2 - t / 2, t, h, t)
    step = h / n
    for i in range(n + 1):
        yy = y - i * step
        for sz in (1, -1): p.box(mat, -w / 2, yy - t / 2, sz * d / 2 - t / 2, w, t, t)
        for sx in (1, -1): p.box(mat, sx * w / 2 - t / 2, yy - t / 2, -d / 2, t, t, d)
        if i == n: break
        f = 1 if i % 2 else -1
        for sz in (1, -1): rod(p, mat, (-f * sz * w / 2, yy, sz * d / 2), (f * sz * w / 2, yy - step, sz * d / 2), t * 0.7)
        for sx in (1, -1): rod(p, mat, (sx * w / 2, yy, -f * sx * d / 2), (sx * w / 2, yy - step, f * sx * d / 2), t * 0.7)


def bundle(p, l, w, seed=0, mat=CB):
    """A limb of twisted cable: four strands round a core, bound with clamps."""
    p.box(DK, -w * 0.28, 0, -w * 0.28, w * 0.56, l, w * 0.56)
    for i in range(4):
        a = i * math.pi / 2 + 0.6 + seed
        kid(p, (math.sin(a) * w * 0.32, 0, math.cos(a) * w * 0.32), (math.cos(a) * 0.03, 0.4 * i, -math.sin(a) * 0.03)).box(CU if (i + seed) % 5 == 0 else mat, -w * 0.21, 0, -w * 0.21, w * 0.42, l, w * 0.42)
    for f in (0.12, 0.88): p.box(ST, -w * 0.56, l * f - 0.35, -w * 0.56, w * 1.12, 0.7, w * 1.12)


def husk_leg(root, side, s, h, x, w):
    lg = root.add(Part(f"leg_{side}", (s * x, 24 - h, 0)))
    joint(lg, DK, 0, w * 0.6)
    th, sh, ft = A.leg(lg, s, h, [(-0.24, 0.5, w, w * 0.8, w, w * 0.8, "us_wrap"), (0.30, 0.5, w * 0.8, w * 0.55, w * 0.85, w * 0.55, "us_skin")])
    th.box(ST, -w * 0.62, 1.2, -w * 0.66, w * 1.24, 0.5, w * 1.3).box(ST, -w * 0.55, h * 0.36, -w * 0.58, w * 1.1, 0.5, w * 1.15)
    joint(sh, DK, 0, w * 0.5)
    sb(sh, ST, s, w * 0.28, 0.4, -0.2, 0.4, h * 0.40, 0.5)
    sb(sh, ST, s, -w * 0.28 - 0.4, 0.4, -0.2, 0.4, h * 0.40, 0.5)
    ft.box("us_wrap", -w * 0.5, -1.4, -w * 0.5, w, 1.4, w * 1.1)
    for i in range(3): ft.box("us_skin", -w * 0.52 + i * w * 0.36, -0.8, -w * 1.2, w * 0.3, 0.8, w * 0.9)
    return lg


def lattice_husk():
    """Somebody the cables took. The cage was put on them, and grew."""
    root, n = Part("root"), iter(range(1, 60))
    body = root.add(Part("body", (0, 11.4, 0), (0.12, 0, 0)))
    body.box("us_wrap", -2.4, -1.4, -1.4, 4.8, 2.4, 2.8)
    body.box("us_skin", -1.7, -5.2, -1.1, 3.4, 4.2, 2.2)                                                   # a waist with nothing in it
    body.box("us_skin", -2.9, -10.6, -1.6, 5.8, 5.6, 3.2)
    for i in range(4):
        for s in (1, -1):
            q = kid(body, (s * 0.5, -9.6 + i * 1.25, -1.6), (0, s * -0.12, s * 0.16))
            sb(q, "us_wrap" if i == 3 else "us_skin", s, 0, 0, -0.45, 2.4 - i * 0.2, 0.55, 0.7)
    body.box("us_dark", -0.35, -10.0, -2.0, 0.7, 5.2, 0.5)
    lattice(body, 8.0, 9.6, 5.4, -1.6, 3)                                                                   # the cage
    for s in (1, -1):
        rod(body, CU, (s * 1.6, -8.6, 1.4), (s * 3.9, -9.6, 2.6), 0.6)
        rod(body, DK, (s * 1.2, -4.0, -1.0), (s * 3.9, -4.8, -2.6), 0.5)
    body.box(DK, -1.4, -10.9, 1.2, 2.8, 8.0, 1.6)                                                           # the winch on its back
    for y in (-10.2, -7.4, -4.6): body.box(ST, -1.8, y, 1.0, 3.6, 0.8, 2.1)
    line(body, n, (-1.0, -10.6, 2.4), (2.7, 0, -0.35), (3.6, 3.2, 2.6), 0.6, bend=-0.38)                      # cables standing up and falling over
    line(body, n, (1.0, -10.6, 2.4), (2.85, 0, 0.30), (3.8, 3.0, 3.2), 0.6, bend=-0.42, end="hook")
    line(body, n, (2.4, -2.4, 2.4), (0.25, 0, -0.15), (3.0, 2.8), 0.5, end="plug")
    head = body.add(Part("head", (0, -10.8, -0.6), (0.18, 0, 0.10)))
    joint(head, DK, -0.6, 1.0)
    head.box("us_skin", -2.0, -6.4, -2.4, 4.0, 5.2, 4.4)
    head.box("us_skin", -1.6, -7.0, -1.9, 3.2, 0.9, 3.6)
    head.box("us_skin", -1.3, -1.6, -2.3, 2.6, 0.9, 2.4)
    head.box("us_wrap", -2.2, -5.4, -2.65, 4.4, 1.5, 4.9)                                                   # a blindfold
    head.box("us_wrap", -2.1, -5.0, -2.8, 4.2, 0.5, 0.4)
    for s in (1, -1):
        head.box("us_wick", s * 1.0 - 0.35, -4.95, -2.9, 0.7, 0.5, 0.3)                                       # and what still shines through it
        kid(head, (s * 2.1, -4.0, 0.2), (0, 0, s * 0.10)).box(CU, -0.3, -0.7, -0.7, 0.6, 1.4, 1.4)
        lock(head, "us_wrap", (s * 0.6, -4.4, 2.2), (0.35, 0, s * -0.2), 0.8, 4.4, 0.4)
    j = head.add(Part("jaw", (0, -1.9, -0.6), (0.16, 0, 0)))
    j.box("us_skin", -1.4, 0, -1.8, 2.8, 1.0, 2.2).box("socket", -1.0, -0.25, -1.7, 2.0, 0.4, 1.6)
    for x in (-0.9, -0.3, 0.3): j.box("tooth", x, -0.6, -1.85, 0.4, 0.7, 0.3)
    for a, b in (((-2.6, -6.8), (2.6, -6.8)), ((-2.6, -3.4), (2.6, -3.4)), ((-2.6, -0.9), (2.6, -0.9))): rod(head, ST, (a[0], a[1], -3.1), (b[0], b[1], -3.1), 0.4)
    for x in (-2.6, 0.0, 2.6): head.box(ST, x - 0.2, -7.2, -3.3, 0.4, 6.6, 0.4)
    for side, s in LR:
        a = body.add(Part(f"arm_{side}", (s * 4.4, -9.6, 0), (0.12, 0, s * -0.06)))
        joint(a, DK, 0, 1.3)
        a.box("us_skin", -0.8, 0.8, -0.8, 1.6, 5.6, 1.6, s < 0)
        a.box("us_wrap", -1.0, 2.0, -1.0, 2.0, 2.6, 2.0, s < 0)
        sb(a, ST, s, 0.8, 0.6, -0.25, 0.45, 5.8, 0.5)
        f = kid(a, (0, 6.3, 0), (-0.34, 0, s * 0.05))
        joint(f, DK, 0, 1.0)
        bundle(kid(f, (0, 0.6, 0)), 5.6, 1.6, seed=s + 1)
        h = kid(f, (0, 6.4, 0), (-0.1, 0, 0))
        joint(h, DK, 0, 0.9)
        for i in range(3):                                                                                 # hooks where the fingers were
            q = kid(h, (0, 0.6, (i - 1) * 0.75), ((i - 1) * 0.25, 0, s * 0.12))
            q.box(ST, -0.3, 0, -0.3, 0.6, 2.4, 0.6)
            kid(q, (0, 2.2, 0), (0, 0, s * 1.1)).box(ST, -0.25, 0, -0.25, 0.5, 1.7, 0.5)
        husk_leg(root, side, s, 12.8, 1.7, 2.1)
    return root


def lamp_husk():
    """A street lamp that learned to walk, or somebody who was bent into one."""
    root, n = Part("root"), iter(range(1, 60))
    body = root.add(Part("body", (0, 11.0, 0.6), (0.34, 0, 0)))
    body.box("us_wrap", -2.6, -1.6, -1.6, 5.2, 2.6, 3.2)
    body.box("us_skin", -2.2, -5.4, -1.4, 4.4, 4.2, 2.8)
    body.box("us_wrap", -3.3, -10.4, -1.9, 6.6, 5.4, 3.8)
    A.drape(body, "us_robe", 7.0, 6.8, 5, at=(0, -10.2, -2.0), rx=-0.10, rag=0.4, seed=4, alt="us_wrap")
    A.drape(body, "us_robe", 7.4, 10.5, 5, at=(0, -10.2, 2.0), rx=0.12, rag=0.35, seed=5, alt="us_wrap")
    body.box(DK, -1.2, -11.6, -0.4, 2.4, 9.6, 1.9)
    for y in (-11.2, -8.6, -6.0, -3.4): body.box(ST, -1.6, y, -0.6, 3.2, 0.7, 2.7)
    line(body, n, (1.8, -8.2, 1.8), (0.35, 0, -0.35), (3.2, 3.0, 2.4), 0.5, end="plug")
    line(body, n, (-1.9, -7.0, 1.9), (0.30, 0, 0.30), (3.4, 2.6), 0.5)
    neck = body.add(Part("neck", (0, -11.2, 0.4), (-0.62, 0, 0)))                                            # the post, bending over
    neck.box(DK, -0.8, -5.4, -0.8, 1.6, 5.8, 1.6)
    neck.box(ST, -1.1, -0.9, -1.1, 2.2, 0.8, 2.2).box(ST, -1.0, -5.2, -1.0, 2.0, 0.7, 2.0)
    rod(neck, CB, (0.9, 0.6, 0.6), (0.6, -5.2, 0.9), 0.45)
    n2 = neck.add(Part("neck2", (0, -5.2, 0), (0.92, 0, 0)))
    n2.box(DK, -0.7, -5.2, -0.7, 1.4, 5.6, 1.4)
    n2.box(ST, -0.95, -3.0, -0.95, 1.9, 0.6, 1.9)
    head = n2.add(Part("head", (0, -5.0, 0), (0.0, 0, 0)))
    head.rot = (0.62 - 0.92 - 0.34 + 0.28, 0, 0)
    A.dome(head, DK, 6.6, 2.4, 7.0, -0.2, steps=3, rim=ST)                                                   # the hood
    head.box(ST, -3.6, -0.5, -3.9, 7.2, 0.7, 7.8)
    head.box("us_lamp", -2.3, 0.1, -2.6, 4.6, 0.9, 5.2)
    head.box("us_lamp", -1.6, 0.9, -1.9, 3.2, 0.6, 3.8)
    for s in (1, -1):
        for z in (-2.6, 0.0, 2.6): kid(head, (s * 3.0, 0.1, z), (0, 0, s * 0.25)).box(ST, -0.2, 0, -0.2, 0.4, 2.2, 0.4)
        head.box(ST, s * 2.6 - 0.2, 2.0, -2.9, 0.4, 0.4, 5.8)
    for z in (-2.9, 2.5): head.box(ST, -2.7, 2.0, z, 5.4, 0.4, 0.4)
    head.box("us_wick", -0.5, 1.4, -0.5, 1.0, 1.2, 1.0)
    fl = head.add(Part("jaw", (0, -0.4, -3.7), (0.30, 0, 0)))                                                 # a loose shade that claps
    fl.box(DK, -2.8, -0.2, -1.9, 5.6, 0.5, 2.0).box(ST, -2.9, 0.1, -2.1, 5.8, 0.4, 0.4)
    for side, s in LR:
        a = body.add(Part(f"arm_{side}", (s * 3.9, -9.4, 0), (-0.42, 0, s * -0.05)))
        joint(a, DK, 0, 1.2)
        a.box("us_wrap", -0.95, 0.6, -0.95, 1.9, 6.4, 1.9, s < 0)
        a.box("us_robe", -1.3, 0.2, -1.3, 2.6, 3.6, 2.6, s < 0)
        f = kid(a, (0, 6.9, 0), (-0.45, 0, 0))
        joint(f, DK, 0, 0.9)
        f.box("us_skin", -0.7, 0.4, -0.7, 1.4, 5.6, 1.4, s < 0)
        for y in (1.6, 3.6): f.box(CB, -0.9, y, -0.9, 1.8, 0.5, 1.8, s < 0)
        A.hand(f, s, 1.9, "us_skin", nail=DK, fl=2.6, y=5.8, curl=0.3)
        husk_leg(root, side, s, 13.0, 1.8, 2.2)
    return root


def wire_crawler():
    """A cable drum on six hooks."""
    root, n = Part("root"), iter(range(1, 60))
    body = root.add(Part("body", (0, 15.6, 0)))
    body.box(DK, -2.6, -1.8, -6.4, 5.2, 3.2, 7.0)
    body.box(ST, -3.0, -2.3, -5.8, 6.0, 0.9, 5.6)
    for z in (-5.2, -3.0, -0.8):
        body.box(CU, -3.2, -2.6, z, 6.4, 0.6, 0.8)
        for s in (1, -1): body.box(DK, s * 2.9 - 0.3, -2.5, z + 0.1, 0.6, 2.6, 0.6)
    drum = body.add(Part("shell", (0, -2.2, 5.0)))                                                            # the spool it carries, axle across
    for x in (-4.8, 3.9):
        for a, b in ((1.0, 0.42), (0.42, 1.0), (0.74, 0.74)): drum.box("us_rust" if x < 0 else DK, x, -4.6 * a, -4.6 * b, 0.9, 9.2 * a, 9.2 * b)
        drum.box(ST, x - 0.2, -1.2, -1.2, 1.3, 2.4, 2.4)
    for i in range(6):
        x = -3.7 + i * 1.28
        r = 3.6 if i % 2 else 3.3
        for a, b in ((1.0, 0.42), (0.42, 1.0), (0.74, 0.74)): drum.box(CB if i != 2 else CU, x, -r * a, -r * b, 1.26, 2 * r * a, 2 * r * b)
    drum.box(ST, -5.4, -0.6, -0.6, 10.8, 1.2, 1.2)
    for s in (1, -1): rod(body, ST, (s * 2.4, -0.4, 0.2), (s * 5.2, -2.2, 5.0), 0.9)
    line(drum, n, (1.2, 2.6, 2.6), (0.7, 0, 0.1), (3.4, 3.2, 3.0), 0.6, end="hook")
    line(drum, n, (-2.0, 3.0, 2.0), (0.9, 0, -0.2), (3.0, 2.8), 0.5)
    head = body.add(Part("head", (0, -0.6, -6.2)))
    head.box(DK, -2.2, -1.9, -3.4, 4.4, 3.4, 3.8)
    head.box(ST, -2.6, -2.4, -3.0, 5.2, 0.9, 3.2)
    head.box("us_rust", -1.6, -2.8, -2.4, 3.2, 0.6, 2.4)
    for i, (x, y, r) in enumerate(((0, -0.5, 1.0), (1.6, -1.0, 0.55), (-1.6, -1.0, 0.55), (1.5, 0.4, 0.4), (-1.5, 0.4, 0.4))):
        head.box(ST, x - r - 0.25, y - r - 0.25, -3.75, 2 * r + 0.5, 2 * r + 0.5, 0.5)
        head.box("us_lamp" if i == 0 else "us_wick", x - r, y - r, -4.0, 2 * r, 2 * r, 0.6)
    for side, s in LR:
        m = head.add(Part(f"mand_{side}", (s * 1.7, 1.2, -3.0), (0.15, s * -0.3, 0)))                           # bolt cutters
        side_box(m, ST, s, -0.5, -0.5, -3.0, 1.0, 1.1, 3.4)
        q = kid(m, (s * 0.2, 0, -2.8), (0, s * 0.8, 0)); side_box(q, ST, s, -0.4, -0.45, -2.8, 0.8, 0.9, 3.0); side_box(q, CU, s, -0.45, -0.5, -0.6, 0.9, 1.0, 0.7)
    for i, z in enumerate((-4.8, -2.4, 0.0)):
        for side, s in LR:
            a = body.add(Part(f"step_{side}{i}", (s * 2.8, -0.6, z), (0, s * (0.55 - i * 0.55), s * -0.52)))
            side_box(a, DK, s, -0.6, -0.9, -0.9, 1.8, 1.8, 1.8)
            side_box(a, ST, s, 0.8, -0.55, -0.55, 6.0, 1.1, 1.1)
            side_box(a, CB, s, 1.0, -1.0, -0.3, 5.4, 0.5, 0.6)
            b = kid(a, (s * 6.8, 0, 0), (0, 0, s * 1.36))
            joint(b, DK, 0, 0.95)
            side_box(b, ST, s, 0.4, -0.45, -0.45, 6.4, 0.9, 0.9)
            c = kid(b, (s * 6.5, 0, 0), (0, 0, s * 0.5)); side_box(c, ST, s, -0.2, -0.3, -0.3, 3.0, 0.6, 0.6)
            q = kid(c, (s * 2.7, 0, 0), (0, 0, s * -1.7)); side_box(q, CU, s, 0, -0.25, -0.25, 1.5, 0.5, 0.5)
    return root


def suspended_saint():
    """The one they all hang from. Four cables hold it up under the other city; its face is a ring of lamps."""
    root, n = Part("root"), iter(range(1, 90))
    rb, rd = "us_robe", W.dk("us_robe")
    body = root.add(Part("body", (0, 9.0, 0)))
    A.lames(body, "us_skin", None, 4.0, 2.6, -3.4, 0.9, 4, flare=0.1)
    body.box("us_skin", -3.4, -11.6, -2.0, 6.8, 6.4, 4.0)                                                     # chest: open, with a loom of wire in it
    body.box("us_skin", -2.8, -5.6, -1.7, 5.6, 2.6, 3.4)
    body.box("socket", -1.5, -10.4, -2.25, 3.0, 5.0, 0.5)
    core = body.add(Part("core", (0, -7.9, -2.2)))
    core.box("us_wick", -0.9, -1.4, -0.5, 1.8, 2.8, 1.0).box("us_lamp", -0.5, -0.9, -0.8, 1.0, 1.8, 0.6)
    for i in range(5):
        for s in (1, -1):
            q = kid(body, (s * 1.3, -10.8 + i * 1.25, -2.2), (0, s * -0.18, s * 0.12))
            sb(q, "us_skin", s, 0, 0, -0.4, 2.3 - i * 0.12, 0.6, 0.8)
            rod(body, CU if i % 2 else ST, (s * 1.6, -10.4 + i * 1.2, -2.4), (0, -9.6 + i * 0.9, -2.6), 0.22)
    for s in (1, -1):                                                                                         # shoulder yokes, where the upper cables are made fast
        y = body.add(Part(f"pauldron_{'l' if s > 0 else 'r'}", (s * 3.8, -11.4, 0), (0, 0, s * -0.12)))
        side_box(y, DK, s, -0.8, -1.4, -1.9, 4.6, 1.8, 3.8)
        side_box(y, ST, s, -1.0, -1.9, -1.4, 4.0, 0.8, 2.8)
        side_box(y, "us_halo", s, 3.2, -2.0, -2.1, 0.9, 2.6, 4.2)
        for z in (-1.1, 1.1): kid(y, (s * 2.0, -1.8, z), (0, 0, 0)).box(ST, -0.7, -2.0, -0.35, 1.4, 2.0, 0.7).box("socket", -0.3, -1.6, -0.4, 0.6, 0.7, 0.8)
    body.box(DK, -1.7, -12.2, 1.4, 3.4, 10.6, 1.8)
    for i in range(5): body.box(ST, -2.3, -11.8 + i * 2.1, 1.2, 4.6, 0.8, 2.6)
    for s in (1, -1):
        A.drape(body, rb, 4.4, 9.0, 3, at=(s * 2.4, -11.4, -2.4), rx=-0.06, alt=rd, rag=0.2, seed=6 + s, hem=None)
        A.drape(body, rb, 5.0, 11.0, 4, at=(s * 2.6, -11.6, 2.4), rx=0.10, alt=rd, rag=0.25, seed=16 + s)
    A.belt(body, DK, "us_halo", 6.4, 4.4, -2.0, 1.2)
    for side, s in LR:                                                                                        # a stole that hangs far below the feet
        t = body.add(Part(f"coat_{side}", (s * 1.6, -2.0, -2.2), (-0.05, 0, s * -0.05)))
        A.drape(t, rb, 3.0, 13.5, 2, rx=0.0, alt=rd, rag=0.12, seed=30 + s, t=0.5)
        for i in range(4): t.box("us_halo", -1.0, 2.0 + i * 2.6, -0.55, 2.0, 0.35, 0.3).box("us_halo", -0.2, 1.4 + i * 2.6, -0.6, 0.4, 1.6, 0.3)
    back = body.add(Part("cape", (0, -3.0, 2.2), (0.10, 0, 0)))
    A.drape(back, rb, 7.6, 16.0, 6, rx=0.0, alt=rd, rag=0.2, seed=41, t=0.5)
    for i, (x, z, l) in enumerate(((-2.6, 0.8, 4.2), (-0.9, 1.4, 5.0), (0.9, 1.2, 4.6), (2.6, 0.7, 3.8), (0.0, -0.6, 4.4))):   # what is left of the hem: loose cable ends
        line(body, n, (x, -0.6, z), (0.05 * i - 0.1, 0, -x * 0.03), (l, l * 0.9, l * 0.8), 0.6, mat=CB if i % 2 else CU, bend=0.06, end="plug" if i % 2 else "hook")
    neck = body.add(Part("neck", (0, -12.0, -0.4), (0.14, 0, 0)))
    bundle(kid(neck, (0, -3.4, 0)), 3.6, 1.9)
    head = neck.add(Part("head", (0, -3.2, 0), (-0.02, 0, 0)))
    head.box("us_skin", -2.0, -5.4, -2.1, 4.0, 5.2, 4.2)
    head.box("us_skin", -1.6, -6.0, -1.6, 3.2, 0.9, 3.2)
    head.box("us_skin", -1.2, -0.6, -2.2, 2.4, 0.9, 2.0)
    A.human_face(head, {"skin": "us_skin", "dark": W.dk("us_skin"), "socket": "socket", "eye": "us_wick", "lip": W.dk("us_skin"), "blink": False}, 4.0, 5.4, 4.2, eye_w=1.1, eye_h=0.35, gaunt=True, brow=False, tilt=-0.22)
    for s in (1, -1):                                                                                         # tears of copper
        head.box(CU, s * 1.0 - 0.18, -2.7, -2.45, 0.36, 2.4, 0.3)
        A.drape(head, rb, 2.4, 6.4, 2, at=(s * 2.2, -5.6, 0.2), face=s * math.pi / 2, rx=0.0, alt=rd, seed=50)
    A.drape(head, rb, 4.6, 7.0, 3, at=(0, -5.8, 2.2), rx=0.12, alt=rd, seed=52)
    head.box(rb, -2.4, -6.5, -2.0, 4.8, 1.0, 4.6)
    ring = head.add(Part("mane", (0, -3.0, 2.0)))                                                            # the halo: a wheel of lamps
    N, R = 14, 7.4
    for i in range(N):
        a = i * 2 * math.pi / N
        x, y = math.sin(a) * R, -math.cos(a) * R
        q = kid(ring, (x, y, 0), (0, 0, a))
        q.box("us_halo", -1.75, -0.45, -0.45, 3.5, 0.9, 0.9)
        q.box(DK, -1.7, -0.95, -0.25, 3.4, 0.5, 0.5)
        if i % 2 == 0:
            q.box(ST, -0.8, -1.3, -0.9, 1.6, 1.7, 1.2)
            q.box("us_lamp", -0.55, -1.05, -1.25, 1.1, 1.2, 0.5)
            kid(q, (0, -1.2, 0), (0, 0, 0)).box("us_halo", -0.2, -2.0, -0.2, 0.4, 2.2, 0.4)
        else: rod(ring, ST, (x * 0.94, y * 0.94, 0), (math.sin(a) * 2.0, -math.cos(a) * 2.0, 0), 0.35)
    for side, s in LR:                                                                                        # two arms held out, two folded in front
        a = body.add(Part(f"arm_{side}", (s * 4.6, -10.6, 0), (-0.12, 0, s * -0.62)))
        joint(a, DK, 0, 1.5)
        a.box("us_skin", -0.95, 0.8, -0.95, 1.9, 7.6, 1.9, s < 0)
        A.skirt(a, rb, 2.8, 2.8, -0.2, 6.2, 2, lean=-0.06, alt=rd)
        f = kid(a, (0, 8.6, 0), (-0.5, 0, s * 0.30))
        joint(f, DK, 0, 1.1)
        bundle(kid(f, (0, 0.5, 0)), 7.4, 1.8, seed=s + 2)
        for y in (2.6, 5.2): f.box("us_halo", -1.2, y, -1.2, 2.4, 0.5, 2.4, s < 0)
        A.hand(f, s, 2.6, "us_skin", nail=ST, fl=3.6, y=8.0, curl=0.22, claw=1.4, splay=0.14)
        b = body.add(Part(f"arm2_{side}", (s * 3.0, -7.0, -1.6), (-0.95, s * 0.5, 0)))
        b.box("us_skin", -0.65, 0, -0.65, 1.3, 5.0, 1.3, s < 0)
        g = kid(b, (0, 4.8, 0), (-0.9, 0, s * 0.75))
        g.box("us_skin", -0.55, 0, -0.55, 1.1, 4.2, 1.1, s < 0)
        A.hand(g, s, 1.6, "us_skin", nail=ST, fl=2.2, y=4.0, curl=0.12)
        lg = root.add(Part(f"leg_{side}", (s * 1.7, 9.0, 0)))                                                    # thin feet that have not touched ground for a long time
        th, sh, ft = A.leg(lg, s, 15.0, [(-0.10, 0.5, 2.0, 1.6, 2.0, 1.6, "us_skin"), (0.16, 0.5, 1.6, 1.0, 1.6, 1.0, "us_skin")])
        joint(sh, DK, 0, 1.0)
        for y in (2.0, 4.6): sh.box(CB, -1.0, y, -1.0, 2.0, 0.6, 2.0)
        ft.box("us_skin", -0.8, -1.2, -1.0, 1.6, 1.2, 2.0)
        for i in range(3): ft.box(ST, -0.75 + i * 0.55, -0.6, -2.8, 0.4, 0.6, 2.2)
    return root


# ------------------------------------------------------------------------------------------------ the Quiet After

def wheat_ear(p, at, rot, l, k=1.0):
    q = kid(p, at, rot)
    q.box("qa_straw", -0.15, -l, -0.15, 0.3, l, 0.3)
    e = kid(q, (0, -l, 0), (0.35, 0, 0))
    for i in range(4):
        for s in (1, -1): kid(e, (s * 0.1, -i * 0.8 * k, 0), (0, 0, s * 0.5)).box("qa_wheat", -0.3 * k, -1.0 * k, -0.35 * k, 0.6 * k, 1.1 * k, 0.7 * k)
    e.box("qa_wheat", -0.25 * k, -4.0 * k, -0.25 * k, 0.5 * k, 1.2 * k, 0.5 * k)
    return q


def pale_walker():
    """It crosses the fields at the pace of somebody going home. Where the face was, the wheat has come up."""
    root = Part("root")
    c, ln = "qa_coat", "qa_lining"
    body = root.add(Part("body", (0, 9.6, 0), (0.06, 0, 0)))
    body.box(ln, -2.5, -11.6, -1.6, 5.0, 11.8, 3.2)
    body.box(c, -3.2, -12.0, -2.0, 6.4, 6.4, 4.0)
    body.box(c, -2.9, -6.0, -1.9, 5.8, 6.4, 3.8)
    for s in (1, -1):
        kid(body, (s * 1.5, -11.8, -2.1), (0.04, 0, s * 0.10)).box(ln, -0.9, 0, -0.35, 1.8, 6.0, 0.7)                # lapels
        for i in range(4): body.box("qa_brass", s * 0.9 - 0.2, -6.6 + i * 1.7, -2.3, 0.45, 0.45, 0.4)
        t = body.add(Part(f"coat_{'l' if s > 0 else 'r'}", (s * 1.7, 0.0, -1.6), (-0.04, 0, s * -0.06)))
        A.drape(t, c, 3.2, 9.4, 3, rx=0.0, alt=ln, rag=0.16, seed=3 + s, t=0.5)
        u = body.add(Part(f"kilt_{'l' if s > 0 else 'r'}", (s * 2.9, -0.2, 0), (0, 0, s * -0.07)))
        A.drape(u, c, 3.8, 9.2, 3, face=s * math.pi / 2, rx=0.0, alt=ln, rag=0.16, seed=7 + s, t=0.5)
    A.drape(body.add(Part("cape", (0, -0.2, 1.8), (0.07, 0, 0))), c, 6.0, 9.8, 5, rx=0.0, alt=ln, rag=0.18, seed=12, t=0.5)
    A.belt(body, "qa_oil", "qa_brass", 6.4, 4.2, -0.9, 1.1)
    kid(body, (0, -12.2, -0.2), (0.1, 0, 0)).box(ln, -2.3, -0.9, -1.9, 4.6, 1.6, 3.8)
    lock(body, "qa_ribbon", (1.0, -11.2, -2.5), (-0.05, 0, -0.2), 1.0, 4.6, 0.4)
    lock(body, "qa_ribbon", (0.3, -11.3, -2.5), (-0.05, 0, 0.12), 1.0, 5.4, 0.4)
    head = body.add(Part("head", (0, -12.8, -0.2)))
    head.box("qa_skin", -1.1, -1.4, -1.0, 2.2, 2.0, 2.0)
    head.box("qa_skin", -2.1, -6.6, -2.1, 4.2, 5.4, 4.2)
    head.box("qa_skin", -1.6, -1.6, -1.9, 3.2, 0.9, 3.0)
    head.box("socket", -1.7, -5.9, -2.25, 3.4, 4.2, 0.4)                                                         # hollow, and full of wheat
    for i in range(13):
        a = i * 2.4
        r = 0.35 + (i % 4) * 0.42
        wheat_ear(head, (math.cos(a) * r, -3.8 + math.sin(a) * r * 1.2, -2.0), (1.25 - math.sin(a) * 0.35 * r, 0, math.cos(a) * 0.35 * r), 1.2 + (i % 3) * 0.7, 0.8)
    for a, b in ((1.0, 0.7), (0.7, 1.0), (0.88, 0.88)): head.box("qa_straw", -4.6 * a, -7.0, -4.6 * b, 9.2 * a, 0.6, 9.2 * b)     # a wide straw hat
    A.dome(head, "qa_straw", 5.2, 2.6, 5.2, -6.9, steps=3)
    head.box("qa_ribbon", -2.75, -7.9, -2.75, 5.5, 0.9, 5.5)
    lock(head, "qa_ribbon", (0.6, -7.6, 2.8), (0.4, 0, -0.15), 1.0, 5.2, 0.4)
    lock(head, "qa_ribbon", (-0.5, -7.6, 2.8), (0.5, 0, 0.15), 1.0, 6.2, 0.4)
    for side, s in LR:
        a = body.add(Part(f"arm_{side}", (s * 3.9, -11.0, 0), (0.02, 0, s * -0.05)))
        a.box(c, -1.2, -0.8, -1.4, 2.4, 7.4, 2.8, s < 0)
        f = kid(a, (0, 6.4, 0), (-0.16, 0, 0))
        f.box(c, -1.05, -0.2, -1.2, 2.1, 7.0, 2.4, s < 0)
        f.box(ln, -1.25, 5.6, -1.4, 2.5, 1.5, 2.8, s < 0)
        A.hand(f, s, 2.0, "qa_skin", fl=4.0, y=6.8, curl=0.15, nail=ln, claw=0.9, thumb=True)
        lg = root.add(Part(f"leg_{side}", (s * 1.6, 9.6, 0)))
        th, sh, ft = A.leg(lg, s, 14.4, [(-0.10, 0.5, 2.4, 2.0, 2.4, 2.0, ln), (0.14, 0.5, 2.0, 1.6, 2.0, 1.6, ln)])
        A.boot(ft, s, 2.2, 3.8, "qa_oil", "qa_wood", h=3.0)
    h = arm(body, "r").add(Part("hand_r", (0, 15.0, -0.4), (1.45, 0, 0)))                                          # a scythe with the blade worn thin
    h.box("qa_wood", -0.4, -13.0, -0.4, 0.8, 22.0, 0.8)
    h.box("qa_iron", -0.6, -13.6, -0.7, 1.2, 1.6, 1.4)
    b = kid(h, (0, -13.0, -0.4), (0.15, 0, 0))
    for i in range(6):
        b.box("qa_iron", -0.18, -0.6 + i * 0.12 * i, -2.4 - i * 1.8, 0.36, 1.7 - i * 0.18, 2.1)
        b.box("qa_light", -0.1, 1.0 + i * 0.12 * i - i * 0.18, -2.4 - i * 1.8, 0.2, 0.25, 2.0)
    return root


def arm(body, side): return next(c for c in body.children if c.name == f"arm_{side}")


def wire_shrike():
    """They sit on the lines in rows and look the same way. When one lets go, they all do."""
    root = Part("root")
    f, dk = "qa_feather", "qa_feather_dk"
    body = root.add(Part("body", (0, 15.6, 0), (0.28, 0, 0)))
    A.barrel(body, f, 6.4, 6.4, 9.0, z=-4.6)
    A.barrel(body, f, 5.0, 5.0, 3.0, z=3.6, y=-0.4)
    for r in range(4):
        for i in range(5):
            a = (i - 2) * 0.42 + (0.2 if r % 2 else 0)
            q = kid(body, (math.sin(a) * 3.1, math.cos(a) * 2.9, -3.4 + r * 1.9), (1.15, a * 0.4, -a))
            q.box(f if (i + r) % 3 else W.dk(f, 0.25), -0.9, -0.3, -0.25, 1.8, 2.4, 0.5)
    tail = body.add(Part("tail1", (0, -0.8, 5.8), (-0.10, 0, 0)))
    for i in range(5):
        o = i - 2
        kid(tail, (o * 0.7, abs(o) * 0.15, 0), (0, o * 0.13, 0)).box(dk if i % 2 else f, -0.7, -0.25, 0, 1.4, 0.5, 8.4 - abs(o) * 1.0)
    neck = body.add(Part("neck", (0, -1.6, -4.0), (-0.62, 0, 0)))
    A.barrel(neck, f, 3.8, 3.8, 3.8, z=-3.4)
    head = neck.add(Part("head", (0, -0.2, -3.2), (0.40, 0, 0)))
    A.barrel(head, f, 4.4, 4.2, 4.6, z=-4.0)
    head.box(dk, -2.3, -1.0, -3.9, 4.6, 1.5, 4.0)                                                                # the mask of a shrike, and three eyes in it on each side
    for s in (1, -1):
        for i, (z, y, r) in enumerate(((-3.0, -0.8, 1.1), (-1.6, -1.1, 0.8), (-0.4, -1.2, 0.6))):
            sb(head, "socket", s, 2.1, y - 0.15, z - 0.15, 0.35, r + 0.3, r + 0.3); sb(head, "qa_eye", s, 2.25, y, z, 0.35, r, r)
        for i in range(3): lock(head, f, (s * (0.4 + i * 0.4), -1.9, 0.0 + i * 0.4), (-1.0, 0, s * 0.18), 0.7, 2.4, 0.4, up=True)
    head.box("qa_beak", -0.8, -0.7, -5.6, 1.6, 1.4, 2.0)
    k = kid(head, (0, -0.4, -5.4), (0.35, 0, 0)); k.box("qa_beak", -0.6, -0.3, -1.6, 1.2, 1.1, 1.8)
    kid(k, (0, 0.3, -1.4), (0.75, 0, 0)).box("qa_beak", -0.35, -0.4, -1.2, 0.7, 0.8, 1.4)
    j = head.add(Part("jaw", (0, 0.7, -3.8), (0.06, 0, 0))); j.box("qa_beak", -0.6, -0.2, -2.9, 1.2, 0.7, 3.2)
    for side, s in LR:
        w = body.add(Part(f"wing_{side}", (s * 2.8, -2.2, -2.6), (0, 0, s * 0.10)))
        side_box(w, f, s, -0.2, -0.7, -1.0, 6.6, 1.3, 2.6)
        for i in range(5): kid(w, (s * (0.8 + i * 1.3), 0, 1.2), (0, s * (0.05 + i * 0.05), 0)).box(f if i % 2 else dk, -0.8, -0.3, 0, 1.6, 0.5, 6.2)
        t = w.add(Part(f"wing_{side}_tip", (s * 6.2, 0, -0.4), (0, s * -0.18, s * 0.06)))
        side_box(t, f, s, -0.3, -0.55, -0.8, 5.4, 1.0, 2.0)
        for i in range(6): kid(t, (s * (0.4 + i * 1.0), 0, 0.8), (0, s * (0.2 + i * 0.16), 0)).box(dk if i % 2 else f, -0.65, -0.25, 0, 1.3, 0.4, 7.4 - i * 0.3)
        lg = root.add(Part(f"leg_{side}", (s * 1.7, 18.4, 0.8)))
        lg.box(f, -1.0, -1.2, -1.0, 2.0, 2.6, 2.0, s < 0)
        lg.box("qa_beak", -0.35, 1.2, -0.35, 0.7, 4.0, 0.7, s < 0)
        A.bird_foot(kid(lg, (0, 5.6, 0)), s, 3.0, "qa_beak", "claw", w=0.6)
    return root


def last_keeper():
    """The keeper of a light nobody needs. It still goes up every evening."""
    root, n = Part("root"), iter(range(1, 60))
    o, od, ir, br = "qa_oil", W.dk("qa_oil"), "qa_iron", "qa_brass"
    body = root.add(Part("body", (0, 9.6, 0), (0.12, 0, 0)))
    body.box(o, -4.2, -12.6, -2.8, 8.4, 7.4, 5.6)
    body.box(o, -3.8, -5.8, -2.6, 7.6, 6.2, 5.2)
    body.box(od, -4.6, -12.9, -1.9, 9.2, 2.6, 3.8)
    for i in range(4): body.box(br, -0.4, -10.4 + i * 2.4, -3.15, 0.8, 0.8, 0.5)
    for i in range(4): body.box("qa_straw", -1.6, -10.2 + i * 2.4, -3.05, 3.2, 0.35, 0.4)                          # toggles
    A.belt(body, "qa_wood", br, 8.2, 5.8, -1.6, 1.6, pouch=od)
    A.straps(body, "qa_wood", br, 8.6, 5.8, -12.2, -1.6)
    for s in (1, -1):
        t = body.add(Part(f"coat_{'l' if s > 0 else 'r'}", (s * 2.1, 0, -2.4), (-0.06, 0, s * -0.07)))
        A.drape(t, o, 4.2, 11.0, 3, rx=0.0, alt=od, rag=0.10, seed=3 + s, t=0.7)
        u = body.add(Part(f"kilt_{'l' if s > 0 else 'r'}", (s * 3.9, -0.2, 0), (0, 0, s * -0.10)))
        A.drape(u, o, 5.2, 10.8, 4, face=s * math.pi / 2, rx=0.0, alt=od, rag=0.10, seed=7 + s, t=0.7)
        A.pauldron(body, s, (4.6, -12.2, 0), 4.6, 5.0, od, ir, lames=3)
    A.drape(body.add(Part("cape", (0, -11.8, 3.0), (0.12, 0, 0))), o, 8.4, 22.0, 6, rx=0.0, alt=od, rag=0.14, seed=22, t=0.6, flare=0.3)
    col = body.add(Part("neck", (0, -12.8, -0.4), (0.02, 0, 0)))
    A.lames(col, od, br, 5.2, 4.6, -1.8, 0.9, 2, flare=0.4)
    head = col.add(Part("head", (0, -1.8, 0)))                                                                   # the lantern room of the tower
    head.box(ir, -3.4, -1.0, -3.4, 6.8, 1.0, 6.8).box(br, -3.0, -1.7, -3.0, 6.0, 0.8, 6.0)
    core = head.add(Part("core", (0, -5.0, 0)))
    core.box("qa_light", -1.5, -2.4, -1.5, 3.0, 4.8, 3.0).box("qa_light", -2.0, -1.4, -1.0, 4.0, 2.8, 2.0).box("qa_light", -1.0, -1.4, -2.0, 2.0, 2.8, 4.0)
    for i in range(8):                                                                                            # the cage
        a = i * math.pi / 4 + math.pi / 8
        kid(head, (math.sin(a) * 3.2, -1.4, -math.cos(a) * 3.2), (0, -a, 0)).box(ir, -0.35, -7.2, -0.35, 0.7, 7.4, 0.7)
    for y in (-3.6, -6.4): 
        for i in range(8):
            a = i * math.pi / 4
            kid(head, (math.sin(a) * 3.0, y, -math.cos(a) * 3.0), (0, -a, 0)).box(br, -1.3, -0.2, -0.2, 2.6, 0.4, 0.4)
    head.box(ir, -3.7, -9.0, -3.7, 7.4, 0.9, 7.4)
    A.dome(head, od, 6.6, 3.2, 6.6, -8.9, steps=4, rim=br)
    head.box(br, -0.6, -13.4, -0.6, 1.2, 1.6, 1.2).box(ir, -0.2, -16.2, -0.2, 0.4, 3.0, 0.4)
    kid(head, (0, -15.4, 0), (0, 0.5, 0)).box(br, -0.15, -0.6, -2.0, 0.3, 1.0, 3.4)                                  # a weather vane
    for i in range(6): lock(head, "qa_hair", ((i - 2.5) * 0.9, -0.6, -3.4), (-0.12, 0, (2.5 - i) * 0.05), 1.1, 6.5 - abs(i - 2.5) * 0.9, 0.7)   # a beard under the light
    for side, s in LR:
        a = body.add(Part(f"arm_{side}", (s * 5.3, -11.4, 0), (0.0, 0, s * -0.07)))
        a.box(o, -1.8, -0.6, -1.9, 3.6, 7.6, 3.8, s < 0)
        f = kid(a, (0, 6.6, 0), (-0.28, 0, 0))
        f.box(o, -1.6, -0.2, -1.7, 3.2, 6.4, 3.4, s < 0)
        A.cuff(f, s, od, br, 3.8, 2.6, 3.8)
        (A.fist(f, s, 2.9, "qa_wood", od, y=6.4, h=3.0) if s < 0 else A.hand(f, s, 2.9, "qa_wood", fl=2.6, y=6.4, nail=od))
        lg = root.add(Part(f"leg_{side}", (s * 2.2, 9.6, 0)))
        th, sh, ft = A.leg(lg, s, 14.4, [(-0.14, 0.5, 3.6, 3.0, 3.8, 3.2, od), (0.18, 0.5, 3.0, 2.6, 3.2, 2.6, od)])
        A.boot(ft, s, 3.4, 5.4, "qa_wood", ir, h=4.6)
    h = arm(body, "r").add(Part("hand_r", (0, 14.6, -1.2), (1.30, 0, 0)))                                          # a boat hook as long as a mast
    h.box("qa_wood", -0.6, -20.0, -0.6, 1.2, 31.0, 1.2)
    for y in (-16.0, -8.0, 3.0, 9.6): h.box(ir, -0.8, y, -0.8, 1.6, 0.9, 1.6)
    h.box(ir, -0.7, -22.4, -0.7, 1.4, 3.2, 1.4)
    kid(h, (0, -22.0, 0), (0, 0, 0)).box(ir, -0.45, -4.6, -0.45, 0.9, 4.8, 0.9)
    k = kid(h, (0, -21.4, -0.4), (0.9, 0, 0)); k.box(ir, -0.45, -3.8, -0.45, 0.9, 4.0, 0.9)
    k = kid(k, (0, -3.6, 0), (1.0, 0, 0)); k.box(ir, -0.4, -3.2, -0.4, 0.8, 3.4, 0.8)
    k = kid(k, (0, -3.0, 0), (0.8, 0, 0)); k.box(ir, -0.3, -2.6, -0.3, 0.6, 2.8, 0.6)
    bell = arm(body, "l").add(Part("bell", (0, 16.2, -0.6)))                                                       # and the fog bell
    bell.box(ir, -0.3, -0.6, -0.3, 0.6, 1.6, 0.6)
    A.drum(bell, br, 1.3, 1.0, 1.0); A.drum(bell, br, 1.9, 1.9, 1.8); A.drum(bell, br, 2.4, 3.6, 0.8)
    bell.box(ir, -0.5, 4.0, -0.5, 1.0, 1.4, 1.0)
    return root


def lingering():
    """She stands where you were not looking."""
    root = Part("root")
    d, dk, hair = "qa_dress", W.dk("qa_dress"), "qa_hair"
    body = root.add(Part("body", (0, 13.0, 0)))
    body.box(d, -2.0, -8.0, -1.3, 4.0, 5.0, 2.6).box(d, -1.7, -3.6, -1.2, 3.4, 3.4, 2.4)
    body.box("qa_ribbon", -2.0, -3.2, -1.5, 4.0, 1.0, 3.0)
    for s in (1, -1): lock(body, "qa_ribbon", (s * 0.6, -2.8, 1.5), (0.2, 0, s * -0.2), 0.9, 5.0, 0.3)
    A.drape(body, d, 3.6, 1.6, 4, at=(0, -8.0, -1.5), rx=-0.2, alt=dk)
    for i, (face, at, w) in enumerate(((0, (0, -0.6, -1.2), 4.4), (math.pi, (0, -0.6, 1.2), 4.4), (math.pi / 2, (1.8, -0.6, 0), 3.4), (-math.pi / 2, (-1.8, -0.6, 0), 3.4))):
        A.drape(body.add(Part(f"kilt{i}", at)), d, w, 7.4, 4, face=face, rx=-0.16, alt=dk, hem="qa_ribbon" if i < 2 else None, flare=0.4)
    head = body.add(Part("head", (0, -8.2, 0), (0.10, 0, 0)))
    head.box("qa_skin", -0.8, -0.8, -0.8, 1.6, 1.2, 1.6)
    head.box("qa_skin", -2.0, -5.6, -2.0, 4.0, 5.0, 4.0)
    A.human_face(head, {"skin": "qa_skin", "dark": W.dk("qa_skin", 0.25), "socket": W.dk("qa_skin", 0.6), "eye": "qa_eye", "lip": W.dk("qa_skin", 0.3)}, 4.0, 5.2, 4.0, eye_y=0.44, eye_w=0.8, eye_h=0.9, nose=0.45, tilt=0.0, brow=False, mouth=False)
    head.box("qa_ribbon", -0.5, -1.05, -2.15, 1.0, 0.3, 0.3)
    head.box(hair, -2.3, -6.1, -2.1, 4.6, 1.2, 4.5)
    for i in range(6): lock(head, hair, ((i - 2.5) * 0.8, -5.6, -2.2), (0.02, 0, (2.5 - i) * 0.08), 1.0, 1.7 + (i % 2) * 0.6, 0.5)
    for s in (1, -1):
        for i in range(3): lock(head, hair, (s * 2.15, -5.6, -1.4 + i * 1.3), (0.05, 0, s * -0.04), 1.4, 8.0 + i, 0.6)
    bk = head.add(Part("hair", (0, -5.6, 2.1), (0.08, 0, 0)))
    for i in range(5): lock(bk, hair, ((i - 2) * 0.95, 0, 0), (0.0, 0, (2 - i) * 0.04), 1.2, 10.5 - abs(i - 2), 0.7)
    lock(head, "qa_ribbon", (2.0, -5.8, 0.6), (0.2, 0, -0.5), 0.9, 2.8, 0.4); lock(head, "qa_ribbon", (2.2, -5.8, 0.2), (-0.2, 0, -0.9), 0.9, 2.2, 0.4)
    for side, s in LR:
        a = body.add(Part(f"arm_{side}", (s * 2.5, -7.4, 0), (0.0, 0, s * -0.10)))
        a.box(d, -0.9, -0.5, -0.9, 1.8, 2.8, 1.8, s < 0).box("qa_skin", -0.6, 2.0, -0.6, 1.2, 2.4, 1.2, s < 0)
        f = kid(a, (0, 4.2, 0), (-0.25, 0, 0)); f.box("qa_skin", -0.55, -0.2, -0.55, 1.1, 3.4, 1.1, s < 0)
        A.hand(f, s, 1.2, "qa_skin", fl=1.1, y=3.0, palm=1.0)
        lg = root.add(Part(f"leg_{side}", (s * 1.0, 13.0, 0)))
        th, sh, ft = A.leg(lg, s, 11.0, [(-0.06, 0.5, 1.5, 1.3, 1.5, 1.3, "qa_skin"), (0.08, 0.5, 1.3, 1.0, 1.3, 1.0, "qa_skin")])
        ft.box("qa_skin", -0.7, -0.8, -1.8, 1.4, 0.8, 2.6)
        for i in range(3): ft.box(W.dk("qa_skin", 0.25), -0.6 + i * 0.42, -0.5, -2.2, 0.36, 0.5, 0.6)
    return root


MOBS = [
    ("lattice_husk", lattice_husk, (128, 128), False, 9, 6),
    ("lamp_husk", lamp_husk, (128, 128), False, 9, 6),
    ("wire_crawler", wire_crawler, (128, 128), False, 9, 14),
    ("suspended_saint", suspended_saint, (256, 256), False, 7, 4),
    ("pale_walker", pale_walker, (128, 128), False, 8, 4),
    ("wire_shrike", wire_shrike, (128, 128), False, 10, 14),
    ("last_keeper", last_keeper, (256, 256), False, 7, 2),
    ("lingering", lingering, (128, 128), False, 10, 8),
]
