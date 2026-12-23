"""The monsters of the second four den gates (DESIGN-DOCUMENT §9e): the Drafted Halls' Plinthguard, Calliper and
Orvane; the Relic Tomb's Urnling, Gilt Warden and Merrakhen; the Last Playhouse's Stringling, Understudy and
Corvelle; the Swallowed Deep's Palecell, Lashworm and Ghorrum.

Not run on its own: tools/mobs/wave.py imports this after den_beasts and appends MOBS. Part names are the ones
WaveModel animates (see wave.py).
"""
from __future__ import annotations

import math

import wave as W
import anatomy as A
from anatomy import kid, sb, lock
from den_beasts import side_box, hull, lamp
from myth_beasts import ring
from mobmodel import Part

W.MATS.update({
    # Drafted Halls
    "dh_stone": ((124, 132, 148), (168, 176, 192), (78, 84, 100), "rock", False),
    "dh_dark": ((74, 82, 100), (108, 118, 138), (44, 50, 64), "rock", False),
    "dh_brass": ((196, 152, 74), (244, 210, 128), (124, 88, 38), "metal", False),
    "dh_steel": ((162, 170, 186), (222, 230, 242), (96, 102, 118), "metal", False),
    "dh_plan": ((54, 104, 196), (120, 170, 240), (30, 62, 136), "cloth", False),
    "dh_plan_dk": ((34, 62, 128), (66, 104, 180), (20, 38, 84), "cloth", False),
    "dh_line": ((196, 226, 255), (246, 252, 255), (120, 176, 244), "rune", True),
    "dh_lens": ((110, 190, 255), (232, 248, 255), (50, 120, 220), "eye", True),
    "dh_paper": ((226, 216, 190), (246, 240, 222), (180, 168, 140), "paper", False),
    # Relic Tomb
    "rt_clay": ((170, 96, 62), (212, 138, 96), (112, 58, 38), "smooth", False),
    "rt_band": ((44, 60, 66), (78, 98, 104), (26, 36, 42), "bands", False),
    "rt_gold": ((214, 164, 64), (255, 224, 132), (138, 96, 34), "metal", False),
    "rt_gold_dk": ((158, 114, 46), (206, 160, 78), (100, 68, 26), "metal", False),
    "rt_wrap": ((190, 178, 148), (222, 212, 184), (132, 120, 94), "bands", False),
    "rt_teal": ((38, 112, 118), (78, 164, 166), (20, 68, 76), "cloth", False),
    "rt_stone": ((56, 76, 78), (92, 116, 116), (32, 44, 48), "rock", False),
    "rt_soul": ((110, 232, 255), (228, 252, 255), (40, 150, 200), "flame", True),
    "rt_void": ((20, 24, 30), (46, 54, 62), (10, 12, 16), "smooth", False),
    # Last Playhouse
    "lp_wood": ((196, 150, 104), (230, 190, 144), (136, 98, 64), "grain", False),
    "lp_joint": ((132, 92, 58), (170, 126, 84), (86, 58, 36), "grain", False),
    "lp_blue": ((58, 92, 130), (98, 136, 174), (34, 58, 88), "cloth", False),
    "lp_yellow": ((206, 172, 88), (238, 210, 134), (150, 118, 52), "cloth", False),
    "lp_velvet": ((132, 24, 44), (182, 52, 70), (78, 12, 28), "cloth", False),
    "lp_black": ((38, 32, 44), (72, 62, 80), (20, 16, 26), "cloth", False),
    "lp_mask": ((236, 230, 222), (255, 252, 246), (178, 168, 162), "smooth", False),
    "lp_paint": ((176, 30, 46), (224, 74, 84), (116, 16, 30), "smooth", False),
    "lp_gold": ((206, 160, 72), (246, 212, 128), (136, 98, 40), "metal", False),
    "lp_string": ((226, 228, 240), (255, 255, 255), (170, 174, 196), "smooth", True),
    "lp_eye": ((255, 226, 120), (255, 250, 210), (220, 160, 50), "eye", True),
    "lp_plume": ((98, 36, 92), (150, 74, 140), (58, 18, 58), "feather", False),
    # Swallowed Deep
    "sd_pale": ((214, 206, 222), (244, 240, 248), (164, 150, 182), "slime", False),
    "sd_nucleus": ((146, 104, 206), (206, 172, 246), (92, 58, 150), "eye", True),
    "sd_flesh": ((178, 72, 74), (222, 118, 110), (118, 38, 46), "slime", False),
    "sd_dark": ((116, 34, 48), (158, 60, 68), (72, 16, 30), "slime", False),
    "sd_vein": ((92, 62, 120), (136, 98, 160), (56, 36, 80), "slime", False),
    "sd_artery": ((214, 60, 58), (250, 120, 98), (148, 28, 38), "bands", False),
    "sd_glow": ((255, 146, 92), (255, 224, 170), (230, 80, 50), "flame", True),
    "sd_tooth": ((232, 218, 186), (252, 246, 228), (176, 154, 118), "bone", False),
    "sd_bile": ((206, 220, 70), (246, 255, 160), (140, 158, 34), "flame", True),
})

LR = (("l", 1), ("r", -1))


def joint(p, mat, y, r):
    """A ball joint: three crossed blocks that read as round, with a pin through it."""
    p.box(mat, -r, y - r * 0.7, -r * 0.7, 2 * r, 1.4 * r, 1.4 * r)
    p.box(mat, -r * 0.7, y - r, -r * 0.7, 1.4 * r, 2 * r, 1.4 * r)
    p.box(mat, -r * 0.7, y - r * 0.7, -r, 1.4 * r, 1.4 * r, 2 * r)


def arm_of(body, side):
    return next(c for c in body.children if c.name == f"arm_{side}")


def leg_of(root, side):
    return next(c for c in root.children if c.name == f"leg_{side}")


def drum(p, mat, r, y, h, dark=None, flutes=0):
    """A column drum: round (three crossed blocks) with an optional ring of flutes."""
    for a, b in ((1.0, 0.45), (0.45, 1.0), (0.76, 0.76)):
        p.box(mat, -r * a, y, -r * b, 2 * r * a, h, 2 * r * b)
    for i in range(flutes):
        a = i * 2 * math.pi / flutes
        kid(p, (math.sin(a) * r * 0.97, y + h * 0.12, math.cos(a) * r * 0.97), (0, a, 0)).box(dark or mat, -r * 0.13, 0, -0.2, r * 0.26, h * 0.76, 0.5)


def chips(p, mat, pts, seed=1):
    """Broken corners: small turned blocks of the same stone."""
    for i, (x, y, z, r) in enumerate(pts):
        kid(p, (x, y, z), (0.5 * ((i * 3 + seed) % 4), 0.7 * i + seed, 0.4 * ((i + seed) % 3))).box(mat, -r, -r * 0.7, -r, 2 * r, r * 1.4, 2 * r)


# ---------------------------------------------------------------- the Drafted Halls

def plinthguard():
    """A mason's guard put together out of what was left of the building: a capital for shoulders, a keystone for a
    face, column drums for arms and two foundation blocks for fists. Chalk marks still show which piece goes where."""
    st, dk, br, line, lens = "dh_stone", "dh_dark", "dh_brass", "dh_line", "dh_lens"
    root = Part("root")
    body = root.add(Part("body", (0, 15, 0), (0.12, 0, 0)))
    for i, (w, d, y, h, m) in enumerate(((10.6, 8.6, -4.4, 5.2, dk), (12.4, 7.6, -6.6, 2.4, st), (13.2, 8.2, -9.0, 2.6, st), (12.6, 8.0, -11.4, 2.6, dk))):
        for k in range(3):                                                    # courses of cut blocks, joints staggered
            x = -w / 2 + k * w / 3 + (0.25 if k else 0)
            kid(body, (0, 0, 0), (0, 0, 0)).box(m if (i + k) % 3 else st, x, y + 0.08 * (k % 2), -d / 2 - 0.12 * ((i + k) % 3), w / 3 - 0.25, h - 0.2, d + 0.24 * ((i + k) % 3))
    body.box(dk, -5.0, -11.0, -3.6, 10.0, 11, 7.2)
    for y, w, d, h in ((-12.6, 15.6, 9.0, 1.0), (-13.6, 17.2, 9.8, 1.2), (-14.6, 18.6, 10.6, 1.1)):      # the capital steps outward
        body.box(st if h > 1.05 else dk, -w / 2, y, -d / 2, w, h, d)
    for i in range(9):                                                        # egg-and-dart under its lip
        for z in (-5.0, 5.0):
            body.box(dk if i % 2 else st, -7.4 + i * 1.7, -13.5, z - 0.4, 1.0, 1.4, 0.8)
    for s in (1, -1):                                                         # its rolled ends: a spiral in steps
        for z in (-4.9, 4.9):
            v = kid(body, (s * 8.6, -11.4, z), (0, 0, 0))
            for i in range(9):
                a = i * 0.72
                r = 2.3 - i * 0.22
                kid(v, (s * math.sin(a) * r, -math.cos(a) * r, 0), (0, 0, s * a)).box(st if i % 2 else dk, -0.95 + i * 0.05, -0.45, -0.8, 1.9 - i * 0.1, 0.9, 1.6)
            v.box(br, -0.5, -0.5, -0.95, 1.0, 1.0, 1.9)
        kid(body, (s * 8.6, -11.4, 0)).box(st, -1.9, -1.9, -4.6, 3.8, 3.8, 9.2)
        side_box(body, line, s, 1.6, -8.4, -4.55, 3.0, 0.4, 0.3)              # chalk ticks and numbers
        side_box(body, line, s, 4.2, -8.4, -4.55, 0.4, 2.2, 0.3)
        side_box(body, line, s, 2.4, -7.4, -4.55, 0.4, 0.9, 0.3)
        for i in range(2):
            kid(body, (s * 3.8, -3.2 + i * 1.5, -4.5), (0, 0, s * 0.5)).box(line, -0.8, -0.15, -0.1, 1.6, 0.3, 0.25)
        q = kid(body, (s * 6.5, -5.6, -3.0), (0, 0, s * 0.06))                 # iron cramps holding the courses
        q.box(br, -0.35, -1.6, -0.4, 0.8, 3.2, 0.8)
        q.box(br, -0.6, -1.9, -0.6, 1.2, 0.8, 1.2)
        q.box(br, -0.6, 1.1, -0.6, 1.2, 0.8, 1.2)
    boss = kid(body, (0, -5.3, -4.5))                                         # brass boss over the works, gear teeth round a lens
    for i in range(10):
        a = i * math.pi / 5
        kid(boss, (math.sin(a) * 2.2, math.cos(a) * 2.2, 0), (0, 0, -a)).box(br, -0.4, -0.5, -0.5, 0.8, 1.1, 1.0)
    boss.box(br, -1.9, -1.9, -0.7, 3.8, 3.8, 1.0)
    boss.box(W.dk(br), -1.4, -1.4, -0.95, 2.8, 2.8, 0.5)
    boss.box(lens, -0.9, -0.9, -1.2, 1.8, 1.8, 0.5)
    chips(body, st, ((-6.4, -10.0, -3.6, 0.9), (6.3, -4.6, 3.4, 1.0), (-5.0, -0.8, -3.9, 0.9), (4.6, 0.0, -3.6, 0.8), (-8.8, -14.8, 4.6, 0.9), (7.6, -14.9, -4.4, 0.8)))
    for i in range(6):                                                        # moss and a fern in the shoulder joints
        lock(body, "vine", (-7.6 + i * 3.0, -13.6, 5.1 if i % 2 else -5.0), (0.05, 0, 0.1 * (-1) ** i), 0.8, 2.0 + (i % 3), 0.4)
    head = body.add(Part("head", (0, -11.2, 0)))
    for i, (w, y, h) in enumerate(((7.4, -3.4, 2.4), (8.2, -5.4, 2.2), (8.8, -7.4, 2.2), (9.4, -9.0, 1.8), (10.2, -10.6, 1.8))):   # a keystone, wider upward
        head.box(st if i % 2 else dk if i == 0 else st, -w / 2, y, -7.0 - 0.1 * i, w, h, 6.8 + 0.1 * i)
    for i in range(3):
        kid(head, ((i - 1) * 3.3, -10.7, -3.6), (0.03 * (i - 1), 0, 0.03 * (1 - i))).box(st, -1.55, -0.5, -3.7, 3.1, 0.9, 7.2)
    for s in (1, -1):
        kid(head, (s * 0.2, -6.7, -7.4), (0.12, s * -0.10, s * -0.12)).box(dk, 0 if s > 0 else -4.6, -0.8, -0.8, 4.6, 1.5, 2.0, s < 0)      # brow
        side_box(head, "socket", s, 0.5, -5.4, -7.4, 3.2, 1.5, 0.6)
        kid(head, (s * 2.0, -4.7, -7.5), (0, 0, s * -0.12)).box(lens, -1.1, -0.45, -0.3, 2.2, 0.8, 0.5, s < 0)
        side_box(head, st, s, 3.2, -4.4, -7.6, 1.2, 2.6, 1.6)
        for i in range(3):
            side_box(head, line, s, 2.6, -9.8 + i * 0.7, -7.55, 1.4 - 0.4 * (i % 2), 0.25, 0.25)
    head.box(st, -0.8, -5.8, -8.1, 1.6, 2.4, 1.4)
    head.box("socket", -2.4, -2.9, -7.3, 4.8, 0.7, 0.5)
    for i in range(5):                                                        # a row of dentils for teeth
        head.box(st, -2.3 + i * 0.95, -3.0, -7.6, 0.7, 0.8 + 0.2 * (i % 2), 0.6)
    kid(head, (0, -2.2, -5.4), (0.08, 0, 0)).box(dk, -2.9, 0, -2.6, 5.8, 1.9, 3.8)
    chips(head, st, ((-4.8, -10.8, -6.4, 0.7), (4.4, -3.8, -1.0, 0.7), (5.0, -9.4, -1.2, 0.6)), 2)
    for side, s in LR:
        a = body.add(Part(f"arm_{side}", (s * 10.6, -11.0, -0.4), (0, 0, s * -0.08)))
        drum(a, dk, 2.9, -1.6, 2.4)
        drum(a, st, 2.5, 0.8, 3.6, dk, 10)
        drum(a, dk, 2.8, 4.3, 0.9)
        drum(a, br, 2.2, 5.1, 0.5)
        drum(a, dk, 2.8, 5.5, 0.9)
        drum(a, st, 2.4, 6.3, 3.4, dk, 10)
        fist = a.add(Part(f"hand_{side}", (0, 9.6, 0), (-0.25, 0, 0)))
        fist.box(st, -3.5, 0, -3.6, 7.0, 3.0, 7.4, s < 0)
        fist.box(dk, -3.8, 0.6, -3.9, 7.6, 1.2, 8.0, s < 0)
        for i in range(4):                                                    # four cut stones for fingers, one for a thumb
            z = -3.3 + i * 1.75
            side_box(fist, st if i % 2 else dk, s, -3.4, 2.8, z, 6.4, 3.4 - 0.2 * (i % 2), 1.6)
            side_box(fist, st, s, 1.8, 2.4, z + 0.05, 1.9, 2.2, 1.5)
        kid(fist, (-s * 1.4, 3.2, -3.9), (0.1, s * 0.1, s * -0.2)).box(st, -1.1, -0.6, -1.2, 2.2, 3.4, 1.8, s < 0)
        for q, r in (((0, 0.8), 0), ((0, 0.8), math.pi / 2)):
            kid(fist, (s * 3.85, 1.2, 0.2), (r, 0, 0)).box(line, -0.12, -0.15, -1.3, 0.25, 0.3, 2.6)
        chips(fist, st, ((s * 3.2, 5.9, 2.6, 0.7), (-s * 3.2, 0.4, 3.2, 0.7)), 3)
        lg = root.add(Part(f"leg_{side}", (s * 3.4, 15, 0)))
        lg.box(dk, -2.7, -0.8, -2.7, 5.4, 1.8, 5.4, s < 0)
        drum(lg, st, 2.7, 0.8, 2.6, dk, 10)
        drum(lg, dk, 3.0, 3.2, 0.9)
        kid(lg, (0, 3.4, -2.6), (0.1, 0, 0)).box(st, -1.7, -1.4, -0.9, 3.4, 2.6, 1.8, s < 0)
        drum(lg, st, 2.6, 4.0, 1.9)
        for i, (w, y, h) in enumerate(((6.0, 5.7, 1.0), (6.6, 6.6, 1.0), (7.4, 7.5, 1.5))):       # a moulded base for a foot
            lg.box(dk if i % 2 == 0 else st, -w / 2, y, -w / 2 - 0.4, w, h, w + 0.4, s < 0)
        for i in range(3):
            side_box(lg, st, 1, -3.0 + i * 2.1, 7.7, -4.6, 1.8, 1.3, 1.2)
    return root


def calliper():
    """A drafting tool that walks: four needle legs under a brass hinge, one lens, and a pair of measuring jaws that
    open to exactly the width of your neck."""
    br, bd, stl, sd, line = "dh_brass", W.dk("dh_brass"), "dh_steel", W.dk("dh_steel"), "dh_line"
    root = Part("root")
    body = root.add(Part("body", (0, 11, 0)))
    hull(body, br, 5.2, 5.2, 5.2, y=-0.4, z=-2.6)
    for i in range(10):                                                       # graduated wheel round the hinge
        a = i * math.pi / 5
        kid(body, (0, -0.4 - math.cos(a) * 2.9, math.sin(a) * 2.9), (-a, 0, 0)).box(stl if i % 2 else br, -3.0, -0.35, -0.6, 6.0, 0.7, 1.2)
    for s in (1, -1):                                                         # side bearings: disc, bolts, a gear behind
        q = kid(body, (s * 2.7, -0.4, 0))
        side_box(q, stl, s, 0, -1.5, -1.5, 0.6, 3.0, 3.0)
        side_box(q, bd, s, 0.4, -1.0, -1.0, 0.5, 2.0, 2.0)
        side_box(q, br, s, 0.7, -0.45, -0.45, 0.6, 0.9, 0.9)
        for i in range(8):
            a = i * math.pi / 4
            side_box(kid(q, (0, math.cos(a) * 1.7, math.sin(a) * 1.7), (-a, 0, 0)), br, s, 0.05, -0.3, -0.3, 0.5, 0.9, 0.6)
    for i in range(6):                                                        # the thumb grip, knurled
        w = 1.5 if i % 2 else 2.2
        kid(body, (0, -3.4 - i * 0.75, 0), (0, 0.4 * i, 0)).box(br if i % 2 else bd, -w / 2, -0.4, -w / 2, w, 0.8, w)
    body.box(stl, -1.3, -8.4, -1.3, 2.6, 0.9, 2.6)
    body.box(stl, -0.9, -9.0, -0.9, 1.8, 0.8, 1.8)
    body.box("dh_lens", -0.4, -9.4, -0.4, 0.8, 0.5, 0.8)
    pv, p = (0, -1.2, 2.4), body                                              # a trailing measuring tape, ticked and curling
    for k, (rx, l) in enumerate(((0.5, 4.4), (-0.5, 4.4), (-0.35, 3.4))):
        t = p.add(Part(f"tail{k + 1}", pv, (rx, 0, 0)))
        t.box("dh_paper", -0.9, -0.12, 0, 1.8, 0.24, l)
        for i in range(int(l)):
            t.box("rt_void", -0.9, -0.2, 0.3 + i, 0.9 if i % 2 else 0.5, 0.1, 0.18)
        p, pv = t, (0, 0, 4.2)
    p.box(br, -1.1, -0.35, 3.2, 2.2, 0.7, 0.5)
    kid(p, (0, 0, 3.6), (0.5, 0, 0)).box(stl, -0.7, -0.2, 0, 1.4, 0.4, 1.2)
    head = body.add(Part("head", (0, -1.4, -2.6)))
    hull(head, stl, 4.4, 4.4, 2.8, z=-2.4)
    for i in range(12):                                                       # lens ring with a tick at every hour
        a = i * math.pi / 6
        kid(head, (math.sin(a) * 2.35, math.cos(a) * 2.35, -2.0), (0, 0, -a)).box(br if i % 3 else line, -0.6, -0.35, -0.7, 1.2, 0.8, 1.4)
    head.box("socket", -1.7, -1.7, -2.6, 3.4, 3.4, 0.5)
    lamp(head, 1, 0, 0, -2.6, 2.8, bd, "dh_lens")
    for i in range(6):                                                        # iris blades
        a = i * math.pi / 3
        kid(head, (math.sin(a) * 1.4, math.cos(a) * 1.4, -3.0), (0, 0, -a + 0.5)).box(sd, -0.7, -0.15, -0.15, 1.4, 0.5, 0.3)
    kid(head, (0, -2.4, -2.4), (0.35, 0, 0)).box(br, -1.9, -0.4, -1.6, 3.8, 0.6, 2.4)     # a hood over the lens
    for n, s in LR:
        c = head.add(Part(f"claw_{n}", (s * 1.8, 1.8, -1.4), (0.35, s * -0.35, 0)))
        joint(c, br, 0, 1.0)
        c.box(stl, -0.45, -0.6, -4.0, 0.9, 1.2, 3.6, s < 0)
        c.box(stl, -0.35, -0.5, -6.4, 0.7, 1.0, 2.6, s < 0)
        for i in range(5):                                                    # a scale cut into the jaw
            side_box(c, line if i % 2 else sd, s, 0.3, -0.7, -1.6 - i * 0.95, 0.25, 0.7 if i % 2 else 0.4, 0.2)
        c.box(br, -0.65, -0.75, -3.2, 1.3, 1.5, 0.7, s < 0)
        A.shard(c, br, (0, -0.7, -2.9), (0, 0, 0), 0.6, 1.2)
        t = c.add(Part(f"claw_{n}_tip", (0, 0, -6.2), (0, s * 0.8, 0)))
        t.box(br, -0.6, -0.65, -0.6, 1.2, 1.3, 1.2, s < 0)
        t.box(stl, -0.4, -0.5, -2.2, 0.8, 1.0, 2.0, s < 0)
        t.box(stl, -0.28, -0.35, -3.6, 0.56, 0.7, 1.6, s < 0)
        t.box(line, -0.2, -0.2, -4.4, 0.4, 0.4, 1.0, s < 0)
    for name, s, zz in (("fl", 1, -1), ("fr", -1, -1), ("bl", 1, 1), ("br", -1, 1)):
        lg = root.add(Part(f"leg_{name}", (s * 2.4, 10.4, zz * 2.0), (0, s * -zz * 0.6, 0)))
        up = lg.add(Part(f"leg_{name}_up", (0, 0, 0), (0, 0, -s * 0.75)))
        side_box(up, br, s, -0.6, -0.9, -0.6, 1.9, 1.8, 1.2)
        side_box(up, br, s, -0.4, -0.6, -0.9, 1.6, 1.2, 1.8)
        for z in (-0.42, 0.42):                                               # twin rods with a rung, a screw between them
            side_box(up, stl, s, 0.8, -0.4, z - 0.25, 6.4, 0.8, 0.5)
        for i in range(5):
            side_box(up, bd, s, 1.8 + i * 0.95, -0.25, -0.3, 0.5, 0.5, 0.6)
        k = kid(up, (s * 7.4, 0, 0))
        joint(k, br, 0, 1.0)
        side_box(k, stl, s, -0.4, -0.4, -1.25, 0.8, 0.8, 2.5)
        lo = up.add(Part(f"leg_{name}_low", (s * 7.4, 0, 0), (0, 0, s * 0.55)))
        lo.box(stl, -0.6, 0.6, -0.6, 1.2, 4.0, 1.2, s < 0)
        lo.box(stl, -0.45, 4.4, -0.45, 0.9, 4.6, 0.9, s < 0)
        side_box(lo, sd, s, 0.35, 1.2, -0.3, 0.4, 5.4, 0.6)
        for i in range(3):
            lo.box(br if i % 2 else bd, -0.75 - 0.1 * (i % 2), 8.6 + i * 0.6, -0.75 - 0.1 * (i % 2), 1.5 + 0.2 * (i % 2), 0.55, 1.5 + 0.2 * (i % 2), s < 0)
        side_box(lo, br, s, 0.6, 9.0, -0.3, 1.0, 0.6, 0.6)                     # thumbscrew
        lo.box(stl, -0.36, 10.2, -0.36, 0.72, 4.6, 0.72, s < 0)
        lo.box(stl, -0.22, 14.6, -0.22, 0.44, 4.2, 0.44, s < 0)
    return root


def orvane():
    """The last draftsman: thin, stooped and four blocks tall, blueprint robes trailing on the floor, a mask that is
    all lens, rolled plans on the back, and a compass as tall as itself for a staff. Set squares circle it."""
    pl, pd, br, bd, stl, line, lens, pap = "dh_plan", "dh_plan_dk", "dh_brass", W.dk("dh_brass"), "dh_steel", "dh_line", "dh_lens", "dh_paper"
    root, body, head, e = W.person(13, 15, 8.4, 5.0, 14, 2.6, pd, "dh_dark", lean=0.16)
    for i in range(6):                                                        # wrapped robe in crossing folds
        q = kid(body, (0, -13.2 + i * 2.0, 0), (0.04, 0, 0.16 * (-1) ** i))
        w = 8.8 - 0.3 * min(i, 6 - i)
        q.box(pl if i % 2 else pd, -w / 2, -1.0, -2.9, w, 1.9, 5.8)
    A.skirt(body, pl, 9.8, 6.2, -15.4, 6.8, 5, lean=-0.10, alt=W.dk(pl), hem=br)          # shoulder mantle with a brass hem
    for s in (1, -1):
        kid(body, (s * 1.7, -15.4, -2.8), (0.05, 0, s * 0.32)).box(pd, -1.1, -0.6, -0.8, 2.2, 7.0, 1.0, s < 0)
        kid(body, (s * 2.6, -15.4, 0), (0, 0, s * 0.3)).box(pl, -2.6, -0.8, -2.8, 5.2, 1.6, 5.6, s < 0)
        for i in range(3):                                                    # plans drawn on the cloth
            kid(body, (s * 3.0, -12.8 + i * 1.7, -4.1 - i * 0.15), (0.10, 0, 0.78 * (i % 2))).box(line, -0.9, -0.12, -0.1, 1.8, 0.24, 0.25)
    d = kid(body, (0, -11.6, -4.3), (0.1, 0, 0.78))
    d.box(br, -1.2, -1.2, -0.3, 2.4, 2.4, 0.7)
    d.box(lens, -0.7, -0.7, -0.55, 1.4, 1.4, 0.5)
    A.belt(body, br, lens, 9.2, 6.2, -1.9, 1.7)
    for i, (x, h) in enumerate(((-3.6, 3.8), (-2.4, 2.8), (1.9, 3.2), (3.2, 4.4))):          # belt of tools
        q = kid(body, (x, -0.6, -3.5), (-0.06, 0, 0.05 * (i - 1.5)))
        q.box(br, -0.45, -0.5, -0.4, 0.9, 1.1, 0.8)
        q.box(stl, -0.32, 0.4, -0.3, 0.64, h * 0.6, 0.6)
        q.box(stl if i % 2 else line, -0.18, h * 0.6, -0.18, 0.36, h * 0.45, 0.36)
    kid(body, (-4.6, 0.4, -1.4), (0, 0.1, 0.08)).box("saddlebag", -0.8, -0.6, -1.4, 1.6, 2.8, 2.8)
    for i, (x, z, a) in enumerate(((0, -2.4, -0.10), (3.6, 0, 0), (-3.6, 0, 0), (0, 2.4, 0.16))):   # robe panels
        p = body.add(Part(f"robe{i}", (x, -0.4, z), (a - 0.16 if z else -0.16, 0, (-0.12 if x > 0 else 0.12) if x else 0)))
        if z:
            A.drape(p, pl, 7.8, 12.8, 5, rx=0.0, alt=W.dk(pl), hem=line, t=0.5)
            f = -0.75 if z < 0 else 0.65
            g = kid(p, (0, 5.6, f))                                             # a floor plan in light: walls, a door arc, a stair
            for (x0, y0, w, h) in ((-2.4, -3.0, 4.8, 0.3), (-2.4, 2.4, 4.8, 0.3), (-2.4, -3.0, 0.3, 5.6), (2.1, -3.0, 0.3, 3.2), (-0.4, -3.0, 0.3, 2.6), (-0.4, 0.6, 2.7, 0.3)):
                g.box(line, x0, y0, -0.1, w, h, 0.22)
            for j in range(4):
                g.box(line, -2.2, 0.6 + j * 0.45, -0.1, 1.2, 0.18, 0.22)
        else:
            A.drape(p, pd, 5.8, 12.2, 4, face=math.pi / 2, rx=0.0, alt=pl, hem=line, t=0.5)
    for i, (x, r) in enumerate(((-3.2, -0.35), (0.2, 0.05), (3.4, 0.4))):          # rolled plans on the back
        q = body.add(Part(f"scroll{i}", (x, -7, 3.8), (0.12, 0, r)))
        drum(q, pap, 1.2, -12, 14)
        for y in (-11.6, -5.4, 0.6):
            drum(q, br if y != -5.4 else "lp_paint", 1.4, y, 0.8)
        q.box("rt_void", -0.5, -12.15, -0.5, 1.0, 0.3, 1.0)
        kid(q, (0.9, -9.8, 0.9), (0, -0.7, 0)).box(pap, -0.1, 0, 0, 1.6, 8.6, 0.2)         # the loose edge
        for j in range(3):
            kid(q, (0, -9.0 + j * 1.3, 1.25), (0, 0, 0)).box(pl, -0.8, 0, -0.05, 1.6 - 0.4 * j, 0.25, 0.15)
    A.straps(body, "saddlebag", br, 9.0, 6.4, -14.0, -2.0)
    head.box("dh_dark", -1.2, -2.4, -1.2, 2.4, 3.2, 2.4)
    head.box("socket", -2.8, -8.6, -2.8, 5.6, 6.4, 5.4)
    for i in range(9):                                                        # the hood: folds round a brass frame, drooping peak
        a = -2.2 + i * 0.55
        q = kid(head, (math.sin(a) * 2.9, -5.6 - math.cos(a) * 3.3, -3.7), (0, 0, a))
        q.box(pl if i % 2 else pd, -1.15, -0.7, 0, 2.3, 1.1, 3.8)
        q.box(pd if i % 2 else pl, -1.05, -0.95, 3.0, 2.1, 1.1, 3.4)
        q.box(br, -1.15, -0.55, -0.35, 2.3, 0.7, 0.6)
    pk = kid(head, (0, -8.6, 2.4), (0.55, 0, 0))
    pk.box(pl, -1.9, -0.8, -0.6, 3.8, 1.9, 3.2)
    kid(pk, (0, 0.2, 2.4), (-0.6, 0, 0)).box(pd, -1.1, -0.6, 0, 2.2, 1.5, 3.0)
    A.drape(head, pl, 6.6, 5.6, 4, at=(0, -5.0, 3.2), rx=0.08, alt=pd, rag=0.1)
    m = kid(head, (0, -5.5, -3.6))                                             # the mask that is all lens: nested rings, iris, small dials
    for i in range(12):
        a = i * math.pi / 6
        kid(m, (math.sin(a) * 2.35, math.cos(a) * 2.35, -0.5), (0, 0, -a)).box(br if i % 3 else line, -0.65, -0.45, -0.6, 1.3, 0.9, 1.3)
    m.box(bd, -2.0, -2.0, -0.4, 4.0, 4.0, 0.8)
    lamp(m, 1, 0, 0, -0.8, 3.2, stl, lens)
    drum(kid(m, (0, 0, -1.0), (math.pi / 2, 0, 0)), stl, 1.05, -0.2, 0.0001 + 1.4)
    m.box(lens, -0.6, -0.6, -2.5, 1.2, 1.2, 0.5)
    m.box("glint", -0.45, -0.5, -2.65, 0.4, 0.4, 0.3)
    for s in (1, -1):
        q = kid(m, (s * 2.4, -1.9, -0.8), (0, s * -0.25, 0))
        q.box(br, -0.8, -0.8, -0.4, 1.6, 1.6, 0.8)
        q.box(lens, -0.45, -0.45, -0.6, 0.9, 0.9, 0.4)
    beard = head.add(Part("jaw", (0, -2.6, -3.6), (0.1, 0, 0)))                    # a beard of measuring tapes, ticked and curled at the end
    for i, (x, l) in enumerate(((-2.3, 6), (-1.3, 9), (-0.3, 10.4), (0.7, 7.4), (1.7, 5.4))):
        q = kid(beard, (x + 0.35, 0, -0.1 - 0.12 * (i % 2)), (0.04 * (i % 2), 0, 0.02 * (2 - i)))
        q.box(pap, -0.4, 0, -0.12, 0.8, l, 0.24)
        for j in range(int(l / 1.3)):
            q.box("rt_void", -0.4, 0.6 + j * 1.3, -0.18, 0.5 if j % 2 else 0.3, 0.16, 0.1)
        kid(q, (0, l - 0.1, 0), (-0.9, 0, 0)).box(pap, -0.4, 0, -0.12, 0.8, 1.2, 0.24)
        q.box(br, -0.5, l - 0.5, -0.2, 1.0, 0.4, 0.4)
    halo = head.add(Part("mane", (0, -6, 3.4)))                                    # a protractor behind the head
    for i in range(7):
        a = math.pi * i / 6
        r = halo.add(Part(f"halo{i}", (0, 0, 0), (0, 0, a - math.pi / 2)))
        r.box(br, -2.5, -9.6, -0.3, 5.0, 0.9, 0.7)
        r.box(bd, -2.1, -8.0, -0.2, 4.2, 0.4, 0.5)
        for j in range(5):
            kid(r, (0, 0, 0), (0, 0, (j - 2) * 0.10)).box(line if j == 2 else br, -0.16, -11.4 if j == 2 else -10.4, -0.1, 0.32, 1.8 if j == 2 else 0.9, 0.3)
        r.box(line, -0.12, -8.8, 0.0, 0.24, 7.6, 0.16)
    halo.box(br, -0.9, -0.9, -0.5, 1.8, 1.8, 1.0)
    for side, s in LR:
        a = arm_of(body, side)
        for i in range(3):
            kid(a, (0, 0.4 + i * 1.6, 0), (0.06, 0, s * 0.10 * (-1) ** i)).box(pl if i % 2 else pd, -1.9, -0.9, -1.9, 3.8, 1.8, 3.8, s < 0)
        f = e[f"fore_{side}"]
        A.skirt(f, pl, 3.2, 3.2, -1.6, 5.4, 2, lean=-0.16, alt=pd, hem=line)       # bell sleeves
        f.box(br, -1.2, 4.4, -1.2, 2.4, 0.9, 2.4, s < 0)
        A.hand(e[f"arm_{side}"], s, 2.0, "dh_dark", stl, fingers=4, fl=3.2, palm=1.5, curl=0.25, claw=1.8, y=-0.6)
        A.boot(e[f"leg_{side}"], s, 2.6, 4.2, "dh_dark", br, h=2.2)
    ra, la = arm_of(body, "r"), arm_of(body, "l")
    ra.rot, la.rot = (-0.75, 0, 0.3), (-0.35, 0, -0.12)
    st = ra.add(Part("hand_r", (0, 13.6, -0.8), (0.6, 0, -0.3)))                      # the great compass
    drum(st, br, 1.6, -22, 2.8)
    for i in range(8):
        a = i * math.pi / 4
        kid(st, (math.sin(a) * 1.7, -20.6, math.cos(a) * 1.7), (0, a, 0)).box(bd, -0.35, -0.9, -0.3, 0.7, 1.8, 0.7)
    drum(st, bd, 1.1, -22.8, 0.9)
    st.box(lens, -0.8, -24.0, -0.8, 1.6, 1.4, 1.6)
    kid(st, (0, -23.3, 0), (0, 0.78, 0)).box(lens, -0.7, -0.8, -0.7, 1.4, 1.6, 1.4)
    for i in range(4):
        w = 1.4 if i % 2 else 1.0
        st.box(br if i % 2 else bd, -w / 2, -25.0 - i * 0.75, -w / 2, w, 0.8, w)
    st.box(stl, -0.3, -28.6, -0.3, 0.6, 1.4, 0.6)
    for n, s in LR:
        l = st.add(Part(f"staff_{n}", (0, -20, 0), (0, 0, s * -0.11)))
        l.box(stl, -0.6, 0, -0.6, 1.2, 12, 1.2)
        l.box(stl, -0.45, 12, -0.45, 0.9, 12, 0.9)
        side_box(l, bd, s, 0.4, 1.0, -0.35, 0.4, 10, 0.7)
        for i in range(7):
            side_box(l, line, s, 0.7, 1.6 + i * 1.4, -0.2, 0.25, 0.2, 0.4 if i % 2 else 0.7)
        drum(l, br, 0.95, 11.8, 1.8)
        side_box(l, br, s, 0.8, 12.3, -0.3, 1.4, 0.7, 0.6)
        l.box(br, -0.7, 22.8, -0.7, 1.4, 1.0, 1.4)
        l.box(line if s > 0 else stl, -0.3, 23.8, -0.3, 0.6, 2.2, 0.6)
        l.box(line if s > 0 else stl, -0.16, 25.8, -0.16, 0.32, 1.7, 0.32)
    for i in range(5):                                                             # the arc between the legs
        a = (i - 2) * 0.05
        st.box(br, -2.6 + i * 1.05, -8 + abs(i - 2) * -0.25, -0.3, 1.05, 0.7, 0.6)
    st.box(stl, -0.4, -8.9, -0.5, 0.8, 0.9, 1.0)
    for i in range(3):                                                             # set squares in the air
        a = i * 2 * math.pi / 3
        o = body.add(Part(f"orb{i + 1}", (13 * math.cos(a), -14 + i * 3, 13 * math.sin(a)), (0, 0, 0.4 * i)))
        o.box(line, -2.6, 2.2, -0.2, 5.2, 0.7, 0.5)
        o.box(line, -2.6, -2.8, -0.2, 0.7, 5.2, 0.5)
        for j in range(4):
            o.box(line, -2.0 + j * 1.0, 1.7, -0.1, 0.2, 0.5, 0.3)
            o.box(line, -1.9, -2.0 + j * 1.0, -0.1, 0.5, 0.2, 0.3)
        o.box(br, -2.8, 2.0, -0.35, 1.0, 1.0, 0.8)
        dg = o.add(Part(f"square{i + 1}", (0, 0, 0), (0, 0, math.pi / 4)))
        dg.box(line, -3.4, -0.2, -0.2, 6.8, 0.7, 0.5)
        dg.box(line, -1.4, 1.0, -0.1, 2.8, 0.35, 0.3)
    for i in range(3):                                                             # phase two: more lines
        a = i * 2 * math.pi / 3 + 1
        o = body.add(Part(f"f2_orb{i + 1}", (16 * math.cos(a), -4 - i * 4, 16 * math.sin(a))))
        o.box(line, -0.3, -6, -0.3, 0.6, 12, 0.6)
        o.box(line, -2.4, -0.3, -0.3, 4.8, 0.6, 0.6)
        ring(o, line, 1.8, 10, (1.1, 0.3, 0.3))
        for y in (-5.0, -3.6, 3.6, 5.0):
            o.box(line, -0.9, y, -0.15, 1.8, 0.25, 0.3)
    return root


# ---------------------------------------------------------------- the Relic Tomb

def urnling():
    """A burial urn that waited long enough to get hungry. Legs folded and lid shut, it is one more urn on the shelf."""
    cl, cd, gold, band, soul = "rt_clay", W.dk("rt_clay"), "rt_gold", "rt_band", "rt_soul"
    root = Part("root")
    body = root.add(Part("body", (0, 21, 0)))
    for r, y, h, m in ((3.6, -1.2, 1.8, cd), (3.0, -2.0, 1.0, cl), (4.4, -3.6, 1.8, cl), (5.3, -5.6, 2.2, cl), (5.9, -8.2, 2.8, cl), (5.6, -9.8, 1.8, cl), (4.7, -11.2, 1.6, cl), (3.5, -12.2, 1.2, cd)):
        drum(body, m, r, y, h)                                                # thrown on a wheel: rounded in rings
    drum(body, "rt_void", 2.6, -12.6, 0.7)
    for i in range(16):                                                       # painted band, gold beads, zigzag under it
        a = i * math.pi / 8
        q = kid(body, (math.sin(a) * 5.75, -7.0, math.cos(a) * 5.75), (0, a, 0))
        q.box(band, -1.2, -1.2, -0.35, 2.4, 1.9, 0.6)
        q.box(gold, -0.35, 0.9, -0.2, 0.7, 0.5, 0.6)
        kid(q, (0, 2.2, -0.75), (-0.35, 0, 0.7 * (-1) ** i)).box(gold, -0.9, -0.15, -0.1, 1.8, 0.35, 0.4)
        if i % 2:
            q.box(gold, -0.25, -0.8, 0.12, 0.5, 1.1, 0.25)
    for s in (1, -1):                                                         # handles looped in five pieces, the painted eyes are not paint
        q = kid(body, (s * 5.0, -9.6, 0), (0, 0, 0))
        for i, (x, y, rz) in enumerate(((0.8, -0.2, -0.3), (2.0, 0.4, 0.5), (2.6, 1.7, 1.3), (2.3, 3.1, 1.9), (1.3, 4.0, 2.7))):
            kid(q, (s * x, y, 0), (0, 0, s * rz)).box(cd if i % 2 else cl, -0.95, -0.5, -0.8, 1.9, 1.0, 1.6)
        A.eye(body, s, (2.0, -7.2, -5.9), 2.2, 1.5, ("rt_void", soul), yaw=0.12, tilt=0.25, brow=gold, deep=0.7)
        kid(body, (s * 1.6, -5.9, -6.1), (0, 0, s * 0.2)).box(soul, -0.12, 0, -0.1, 0.24, 1.7, 0.3)
        kid(body, (s * 3.0, -3.8, -4.4), (0.4, 0, s * 0.5)).box("rt_void", -0.12, -1.2, -0.2, 0.24, 2.4, 0.5)     # cracks
        kid(body, (s * 3.5, -10.6, -4.0), (0.5, s * -0.5, s * -0.6)).box("rt_void", -0.1, -0.9, -0.2, 0.2, 1.8, 0.5)
    for i in range(11):                                                       # teeth all round the rim, longest in front
        a = i * 2 * math.pi / 11
        A.shard(body, "sd_tooth", (math.sin(a) * 2.9, -12.4, -math.cos(a) * 2.9), (math.cos(a) * 0.12, a, 0), 0.8, 1.9 + (math.cos(a) > 0.4) * 0.9)
    lid = body.add(Part("lid", (0, -12.2, 3.0)))
    L = kid(lid, (0, 0, -3.0))
    for r, y, h, m in ((3.7, -1.2, 1.1, cl), (3.0, -2.0, 0.9, band), (2.2, -2.7, 0.8, cl), (1.0, -3.4, 0.8, cd), (1.5, -4.6, 1.3, cl)):
        drum(L, m, r, y, h)
    for i in range(10):
        a = i * math.pi / 5
        kid(L, (math.sin(a) * 3.4, -1.3, math.cos(a) * 3.4), (0, a, 0)).box(gold, -0.4, -0.3, -0.3, 0.8, 0.5, 0.6)
        if i % 2 == 0:
            A.shard(L, "sd_tooth", (math.sin(a) * 2.8, -0.2, math.cos(a) * 2.8), (math.pi, a, 0), 0.8, 1.9)
    L.box(gold, -0.5, -5.1, -0.5, 1.0, 0.6, 1.0)
    ton = body.add(Part("tongue", (0, -12.0, -2.0), (-0.3, 0, 0)))
    ton.box(soul, -0.9, -0.3, -2.4, 1.8, 0.6, 2.8)
    q = kid(ton, (0, 0, -2.2), (0.25, 0, 0))
    q.box(soul, -0.75, -0.28, -2.6, 1.5, 0.56, 2.8)
    q = kid(q, (0, 0, -2.4), (0.35, 0, 0))
    q.box(soul, -1.0, -0.3, -1.4, 2.0, 0.6, 1.6)
    for s in (1, -1):
        kid(q, (s * 0.5, 0, -1.2), (0.1, s * -0.35, 0)).box(soul, -0.35, -0.22, -1.4, 0.7, 0.44, 1.6)
    for i in range(3):                                                        # wisps leaking from under the lid
        lock(body, soul, ((i - 1) * 1.8, -12.6, 1.6), (-0.5, 0, (i - 1) * 0.4), 0.6, 2.6 + (i % 2), 0.4, up=True)
    for name, s, zz in (("fl", 1, -1), ("fr", -1, -1), ("bl", 1, 1), ("br", -1, 1)):
        lg = root.add(Part(f"leg_{name}", (s * 2.8, 20.6, zz * 2.8), (0, s * -zz * 0.7, 0)))
        up = lg.add(Part(f"leg_{name}_up", (0, 0, 0), (0, 0, -s * 0.55)))
        side_box(up, "rt_wrap", s, 0, -0.75, -0.75, 4.8, 1.5, 1.5)
        for i in range(4):                                                    # wound bandages, a loose end
            kid(up, (s * (0.7 + i * 1.15), 0, 0), (0, 0, 0.2 * (-1) ** i)).box("rt_wrap" if i % 2 else W.dk("rt_wrap"), -0.5, -0.95, -0.95, 1.0, 1.9, 1.9)
        lock(up, "rt_wrap", (s * 2.6, 0.7, 0.6), (0.3, 0, s * 0.4), 0.7, 2.2, 0.2)
        lo = up.add(Part(f"leg_{name}_low", (s * 4.6, 0, 0), (0, 0, s * 0.45)))
        lo.box(gold, -0.95, -0.95, -0.95, 1.9, 1.7, 1.9, s < 0)
        lo.box("rt_wrap", -0.65, 0.4, -0.65, 1.3, 3.6, 1.3, s < 0)
        for i in range(2):
            kid(lo, (0, 1.4 + i * 1.2, 0), (0.15 * (-1) ** i, 0, 0.1)).box(W.dk("rt_wrap"), -0.8, -0.35, -0.8, 1.6, 0.7, 1.6)
        lo.box(gold, -0.6, 3.7, -0.8, 1.2, 1.2, 1.6, s < 0)
        for x in (-0.4, 0.4):
            kid(lo, (x, 4.7, -0.5), (0.1, 0, 0)).box(gold, -0.25, 0, -0.9, 0.5, 0.9, 1.3)
    return root


def burial_mask(head, k=1.0, glow="rt_soul"):
    """A beaten gold face over wrappings: eyes lined in enamel, cheeks, lips, braided beard, a striped cloth whose
    pleats fan behind the ears."""
    b = lambda p, m, x, y, z, w, h, d, mir=False: p.box(m, x * k, y * k, z * k, w * k, h * k, d * k, mir)   # noqa: E731
    gold, gd, teal, wr = "rt_gold", "rt_gold_dk", "rt_teal", "rt_wrap"
    for i in range(4):
        q = kid(head, (0, (-1.0 - i * 1.7) * k, 0), (0.05 * (-1) ** i, 0, 0.09 * (-1) ** i))
        b(q, wr if i % 2 else W.dk(wr), -2.7, -0.9, -2.6, 5.4, 1.8, 5.4)
    b(head, gold, -2.7, -7.2, -3.4, 5.4, 3.4, 1.4)                               # forehead, cheeks, jaw narrowing down
    b(head, gold, -2.9, -4.4, -3.3, 5.8, 2.6, 1.4)
    b(head, gold, -2.3, -2.2, -3.4, 4.6, 1.2, 1.4)
    b(head, gold, -1.6, -1.2, -3.5, 3.2, 1.0, 1.4)
    kid(head, (0, -5.6 * k, -3.5 * k), (-0.14, 0, 0)).box(gold, -0.45 * k, 0, -0.5 * k, 0.9 * k, 2.6 * k, 1.0 * k)      # nose
    b(head, gold, -0.75, -3.5, -4.3, 1.5, 0.7, 1.0)
    b(head, gd, -1.3, -2.25, -3.75, 2.6, 0.45, 0.6)
    b(head, gd, -1.0, -1.75, -3.7, 2.0, 0.4, 0.5)
    for i in range(4):                                                        # false beard, braided and hooked
        w = 1.4 - i * 0.12
        kid(head, (0, (-0.5 + i * 0.95) * k, (-3.6 - (i == 3) * 0.3) * k), (0.05, 0, 0)).box(gold if i % 2 else teal, -w * k / 2, 0, -0.55 * k, w * k, 0.9 * k, 1.1 * k)
    for i in range(7):                                                        # the headcloth: a brow band and pleats over the crown
        x = (i - 3) * 1.0
        kid(head, (x * k, -8.0 * k, 0), (0, 0, (i - 3) * 0.05)).box(teal if i % 2 else gold, -0.52 * k, (-0.35 + abs(i - 3) * 0.10) * k, -3.2 * k, 1.04 * k, 1.4 * k, 6.4 * k)
        b(head, teal if i % 2 else gold, x - 0.5, -7.2, 2.6, 1.0, 8.0 - abs(i - 3) * 0.3, 0.7)
    b(head, gd, -3.4, -7.4, -3.8, 6.8, 0.8, 1.2)
    b(head, gold, -0.5, -8.6, -4.2, 1.0, 1.8, 0.9)                               # a small serpent on the brow
    kid(head, (0, -8.5 * k, -4.0 * k), (0.4, 0, 0)).box(teal, -0.7 * k, -1.2 * k, -0.4 * k, 1.4 * k, 1.4 * k, 0.6 * k)
    for n, s in LR:
        A.eye(head, s, (1.4 * k, -4.9 * k, -3.6 * k), 1.6 * k, 0.75 * k, ("rt_band", glow), yaw=0.14, tilt=0.10, brow="rt_band", deep=0.5 * k)
        side_box(head, "rt_band", s, 2.1 * k, -4.7 * k, -3.65 * k, 0.9 * k, 0.35 * k, 0.6 * k)             # enamel tail of the eye
        kid(head, (s * 1.7 * k, -3.9 * k, -3.7 * k), (0, 0, s * -0.25)).box("rt_band", -0.12 * k, 0, -0.15 * k, 0.24 * k, 1.1 * k, 0.4 * k)
        kid(head, (s * 1.9 * k, -3.6 * k, -3.5 * k), (0.15, s * -0.2, 0)).box(gold, -0.8 * k, -0.4 * k, -0.4 * k, 1.6 * k, 1.1 * k, 0.8 * k, s < 0)
        b(head, gold, s * 3.05 - 0.35, -5.0, -2.2, 0.7, 1.8, 1.2)
        e = head.add(Part(f"ear_{n}", (s * 3.0 * k, -7.2 * k, -1.2 * k), (0, 0, s * -0.14)))   # cloth lappets, striped and pleated
        for q in range(7):
            y, w = q * 1.3, 1.3 + min(q, 3) * 0.22
            side_box(e, gold if q % 2 else teal, s, -0.1 * k, y * k, (-1.3 - 0.1 * min(q, 3)) * k, w * k, 1.35 * k, (3.0 + 0.2 * min(q, 3)) * k)
        side_box(e, gd, s, 0, 9.0 * k, -1.5 * k, 1.9 * k, 0.5 * k, 3.3 * k)
        for i in range(2):
            side_box(e, W.dk(teal), s, 1.0 * k, 0.6 * k, (-0.9 + i * 1.5) * k, 0.95 * k, 8.0 * k, 0.4 * k)


def broad_collar(body, w, d, y, rows, mats, z=0.0):
    """A necklace of beads in rows, wide over the shoulders."""
    for r in range(rows):
        n = 14
        rr = 0.40 + r * 0.075
        for i in range(n):
            a = i * 2 * math.pi / n + (r % 2) * math.pi / n
            q = kid(body, (math.sin(a) * w * rr, y + r * 0.85, z - math.cos(a) * d * (rr + 0.05)), (0, -a, 0))
            q.box(mats[r % len(mats)], -w * 0.10, -0.4, -0.45, w * 0.20, 1.0, 0.9)
            if r == rows - 1:
                q.box(mats[0], -0.35, 0.5, -0.35, 0.7, 1.0, 0.7)


def gilt_warden():
    """A tomb guard in beaten gold over grave wrappings: a kneeling statue until something is taken."""
    gold, gd, teal, wr, soul = "rt_gold", "rt_gold_dk", "rt_teal", "rt_wrap", "rt_soul"
    wd = W.dk(wr)
    root, body, head, e = W.person(12, 13, 8.6, 4.8, 12, 3.2, wr, wr, lean=0.04)
    for i in range(6):                                                        # wrappings showing at the waist
        kid(body, (0, -6.6 + i * 1.0, 0), (0.04, 0, 0.12 * (-1) ** i)).box(wr if i % 2 else wd, -3.9, -0.55, -2.4, 7.8, 1.0, 4.8)
    for s in (1, -1):                                                         # moulded breastplate and back, winged scarab
        q = kid(body, (s * 0.1, -13.2, -2.5), (0.08, s * -0.16, 0))
        side_box(q, gold, s, 0, 0, -0.9, 4.6, 4.4, 1.6)
        side_box(q, gd, s, 0.3, 4.2, -1.0, 4.0, 0.7, 1.4)
        side_box(q, gold, s, 0.2, 4.8, -0.7, 3.8, 1.4, 1.3)
        q = kid(body, (s * 0.1, -13.2, 2.4), (-0.05, s * 0.14, 0))
        side_box(q, gold, s, 0, 0, -0.5, 4.5, 6.0, 1.3)
        side_box(q, gd, s, 0.4, 1.0, 0.7, 0.4, 4.4, 0.4)
        for i in range(4):
            kid(body, (s * 0.9, -10.6 + i * 0.35, -3.7), (0.06, s * -0.16, s * (-0.5 + i * 0.30))).box((teal, gold, teal, gd)[i], 0 if s > 0 else -3.6 + i * 0.3, -0.35, -0.3 - i * 0.05, 3.6 - i * 0.3, 0.65, 0.5, s < 0)
        kid(body, (s * 2.6, -13.4, 0), (0, 0, s * 0.2)).box(gold, -2.0, -0.6, -2.6, 4.0, 1.3, 5.2, s < 0)
    body.box(teal, -0.9, -11.3, -4.3, 1.8, 2.4, 0.9)
    body.box(soul, -0.55, -12.4, -4.4, 1.1, 1.1, 0.8)
    broad_collar(body, 8.8, 5.6, -13.9, 2, (gold, teal))
    A.belt(body, gold, soul, 9.4, 5.6, -1.7, 1.6)
    kilt = body.add(Part("kilt", (0, 0, -2.6), (-0.1, 0, 0)))
    A.drape(kilt, teal, 3.8, 7.6, 3, rx=0.0, alt=W.dk(teal), hem=gold, t=0.5)
    for i in range(3):
        kid(kilt, (0, 1.4 + i * 2.0, -0.6), (0, 0, 0.78)).box(gold, -0.55, -0.55, -0.12, 1.1, 1.1, 0.3)
    for s in (1, -1):
        A.drape(body, wr, 3.4, 5.4, 3, at=(s * 3.0, -0.2, -2.5), rx=-0.10, alt=wd, hem=gold, t=0.4)
        A.drape(body, wr, 4.8, 5.6, 4, at=(s * 4.2, -0.2, 0), face=math.pi / 2, rx=0.1 * s, alt=wd, hem=gold, t=0.4)
        A.drape(body, wr, 4.2, 6.0, 3, at=(s * 2.1, -0.2, 2.6), rx=0.10, alt=wd, hem=gold, t=0.4)
    burial_mask(head)
    crest = head.add(Part("mane", (0, -8.2, 0)))
    for i in range(5):                                                        # crest of gold vanes with one lit stone
        q = kid(crest, (0, 0.2, -2.8 + i * 1.3), (-0.12 - i * 0.12, 0, 0))
        h = 4.2 - abs(i - 1) * 0.5
        q.box(gold, -0.4, -h, -0.55, 0.8, h, 1.1)
        q.box(gd, -0.55, -h * 0.5, -0.3, 1.1, h * 0.5, 0.6)
    crest.box(soul, -0.5, -2.0, -3.9, 1.0, 1.2, 0.9)
    for side, s in LR:
        a, f = arm_of(body, side), e[f"fore_{side}"]
        A.pauldron(a, s, (0.2, -1.4, 0), 4.2, 5.0, gold, gd, lames=3, tilt=0.2, h=1.4)
        for i in range(3):
            kid(a, (0, 1.6 + i * 1.3, 0), (0.05, 0, 0.14 * (-1) ** i)).box(wr if i % 2 else wd, -1.75, -0.7, -1.8, 3.5, 1.2, 3.6)
        A.cuff(f, s, gold, gd, 0.2, 4.2, 3.0, 3.2)
        f.box(teal, -1.75, 1.8, -1.8, 3.5, 0.8, 3.6, s < 0)
        w = e[f"arm_{side}"]
        if s < 0:
            A.fist(w, s, 2.6, wr, wd, y=-0.8, h=2.4)
        else:
            A.hand(w, s, 2.6, wr, gold, fingers=4, fl=2.4, palm=1.8, curl=0.3, claw=0.9, y=-0.6)
        sh = e[f"shin_{side}"]
        A.cuff(sh, s, gold, gd, 0.5, 4.4, 3.2, 3.4)
        kid(sh, (0, 0.2, -1.8), (0.25, 0, 0)).box(gold, -1.5, -1.4, -0.7, 3.0, 2.4, 1.4, s < 0)
        kid(sh, (0, -0.2, -2.5), (0.25, 0, 0.78)).box(teal, -0.6, -0.6, -0.2, 1.2, 1.2, 0.4)
        A.boot(e[f"leg_{side}"], s, 3.0, 4.6, wr, gold, h=1.8)
    h = arm_of(body, "r").add(Part("hand_r", (0, 10.2, -0.6), (1.45, 0, 0)))                       # halberd, held out in front
    for i in range(6):
        h.box(gd if i % 2 else gold, -0.6 + 0.05 * (i % 2), -16 + i * 4.3, -0.6 + 0.05 * (i % 2), 1.2 - 0.1 * (i % 2), 4.4, 1.2 - 0.1 * (i % 2))
    for y in (-1.6, -0.4, 0.8):
        kid(h, (0, y, 0), (0, 0, 0.14)).box(teal, -0.8, -0.4, -0.8, 1.6, 0.8, 1.6)
    drum(h, gold, 1.1, -17.2, 2.0)
    for i, (w, y, l) in enumerate(((1.8, -19.6, 2.6), (1.3, -21.6, 2.2), (0.8, -23.2, 1.8))):
        h.box(gold, -0.35, y, -w / 2, 0.7, l, w)
    for i, (z, y, hh) in enumerate(((-1.4, -15.6, 2.2), (-2.6, -16.4, 3.8), (-3.8, -17.2, 5.4), (-5.0, -18.0, 7.0), (-6.1, -18.8, 8.6), (-6.9, -18.2, 7.4))):     # a crescent axe blade
        h.box(gold if i < 4 else "dh_steel", -0.4 + 0.05 * i, y, z, 0.8 - 0.1 * i, hh, 1.25)
    kid(h, (0, -14.4, -3.4), (0.78, 0, 0)).box(soul, -0.55, -0.9, -0.9, 1.1, 1.8, 1.8)
    for i in range(3):
        h.box(gold, -0.35 + i * 0.04, -16.4 + i * 0.35, 0.6 + i * 1.2, 0.7 - i * 0.08, 2.4 - i * 0.7, 1.3)
    drum(h, gold, 0.9, 9.6, 1.2)
    for i in range(2):
        lock(h, teal, (0.3 * (-1) ** i, -14.8, 0.9), (1.2, 0, 0.2 * (-1) ** i), 0.8, 4.0, 0.25)
    return root


def merrakhen():
    """A king bricked up alive with everything he owned. The wall came with him: slabs of it hang from his shoulders
    and his own coffin lid is his shield. Four relics circle him; in phase two the rest of the hoard joins in."""
    gold, gd, teal, wr, soul, stn = "rt_gold", "rt_gold_dk", "rt_teal", "rt_wrap", "rt_soul", "rt_stone"
    wd, sd = W.dk(wr), W.dk(stn)
    root, body, head, e = W.person(14, 16, 11, 6.4, 15, 4.0, wr, wr, lean=0.08)
    for i in range(6):
        kid(body, (0, -8.4 + i * 1.3, 0), (0.04, 0, 0.10 * (-1) ** i)).box(wr if i % 2 else wd, -5.0, -0.75, -3.2, 10.0, 1.35, 6.4)
    for s in (1, -1):
        q = kid(body, (s * 0.1, -16.8, -3.3), (0.08, s * -0.15, 0))
        side_box(q, gold, s, 0, 0, -1.2, 6.0, 5.2, 2.0)
        side_box(q, gd, s, 0.4, 5.0, -1.3, 5.2, 0.8, 1.8)
        side_box(q, gold, s, 0.3, 5.7, -1.0, 4.8, 1.6, 1.6)
        q = kid(body, (s * 0.1, -16.8, 3.2), (-0.05, s * 0.12, 0))
        side_box(q, gold, s, 0, 0, -0.6, 5.8, 7.4, 1.5)
        for i in range(5):                                                    # wings of the sun disc on the chest
            kid(body, (s * 1.2, -11.2 + i * 0.3, -5.0), (0.06, s * -0.15, s * (-0.62 + i * 0.27))).box((teal, gold, teal, gd, teal)[i], 0 if s > 0 else -4.6 + i * 0.35, -0.4, -0.35 - i * 0.05, 4.6 - i * 0.35, 0.75, 0.6, s < 0)
    ring(kid(body, (0, -11.0, -5.2)), gold, 1.5, 10, (1.0, 0.5, 0.6))
    body.box(soul, -1.0, -12.0, -5.4, 2.0, 2.0, 0.8)
    broad_collar(body, 12.6, 8.0, -17.4, 4, (gold, teal, gd, soul))
    A.belt(body, gold, soul, 12.2, 7.6, -2.2, 2.0)
    for i, x in enumerate((-4.2, 0, 4.2)):
        k = body.add(Part(f"kilt{i}", (x, -0.4, -3.4), (-0.14, 0, 0)))
        l = 10.5 + (i % 2) * 1.5
        A.drape(k, teal if i % 2 else wr, 4.2, l, 3, rx=0.0, alt=W.dk(teal) if i % 2 else wd, hem=gold, t=0.5)
        if i % 2:
            for j in range(4):
                kid(k, (0, 1.6 + j * 2.3, -0.65), (0, 0, 0.78)).box(gold, -0.65, -0.65, -0.12, 1.3, 1.3, 0.3)
                k.box(soul, -0.25, 1.35 + j * 2.3, -0.9, 0.5, 0.5, 0.3)
    back = body.add(Part("kilt3", (0, -0.4, 3.2), (0.14, 0, 0)))
    A.drape(back, teal, 10.0, 12.0, 6, rx=0.0, alt=W.dk(teal), hem=gold, t=0.5)
    for s in (1, -1):
        A.drape(body, wr, 6.4, 10.6, 4, at=(s * 5.8, -0.4, 0), face=math.pi / 2, rx=0.08 * s, alt=wd, hem=gold, t=0.5)
        sh = kid(body, (s * 8.2, -17.8, 0), (0, 0, s * 0.10))                    # pieces of his wall: courses of brick, mortar, a torch bracket, carving
        for r in range(3):
            for c in range(3):
                w, z = 5.4 - r * 0.9, -4.4 + c * 2.95 - (r % 2) * 0.4
                kid(sh, (s * 0.3 * r, -r * 2.0, z), (0, 0.04 * (c - 1), 0.03 * (r - 1))).box(stn if (r + c) % 2 else sd, -w / 2, -2.0, 0, w, 1.9, 2.8)
        for r in range(2):
            for c in range(2):
                kid(sh, (s * 2.4, 0.4 + r * 1.9, -3.4 + c * 3.2 + r * 0.6), (0.04 * c, 0, s * -0.06)).box(stn if (r + c) % 2 else sd, -1.4, 0, 0, 2.8, 1.8, 3.0)
        sh.box(gold, -2.8, -0.15, -4.7, 5.6, 0.45, 9.4)
        chips(sh, stn, ((s * 1.6, -6.4, -2.0, 1.0), (s * 0.4, -6.6, 2.0, 0.8), (s * 3.4, 4.2, 1.6, 0.9), (-s * 2.0, -4.4, 3.8, 0.8)), 2 + s)
        for i in range(3):
            sb(sh, soul, s, 2.5 - 0.3 * (i % 2), -3.2 + i * 1.3, -2.4 + i * 0.9, 0.35, 0.3, 1.6)
    burial_mask(head, 1.35)
    for i, (x, h) in enumerate(((0, 8.0), (2.4, 6.4), (4.4, 4.6))):                  # crown of rays
        for s in ((1, -1) if x else (1,)):
            c = head.add(Part(f"crown_{'l' if s > 0 else 'r'}{i}", (s * x, -10.8, -1.6), (-0.1, 0, s * (x * 0.09))))
            c.box(gd, -1.0, -h * 0.35, -0.75, 2.0, h * 0.35, 1.5, s < 0)
            c.box(gold, -0.75, -h * 0.75, -0.55, 1.5, h * 0.5, 1.1, s < 0)
            c.box(gold, -0.5, -h, -0.45, 1.0, h * 0.4, 0.9, s < 0)
            c.box(teal, -0.3, -h * 0.7, -0.7, 0.6, h * 0.4, 0.3, s < 0)
            c.box(soul, -0.45, -h - 1.1, -0.4, 0.9, 1.2, 0.8, s < 0)
            kid(c, (0, -h * 0.42, -0.8), (0, 0, 0.78)).box(soul, -0.4, -0.4, -0.15, 0.8, 0.8, 0.4)
    for i in range(12):
        a = i * math.pi / 6
        kid(head, (math.sin(a) * 4.5, -11.0, math.cos(a) * 4.1), (0, a, 0)).box(gold if i % 2 else gd, -1.2, -0.8, -0.5, 2.4, 1.6, 1.1)
    for side, s in LR:
        a, f, w = arm_of(body, side), e[f"fore_{side}"], e[f"arm_{side}"]
        for i in range(4):
            kid(a, (0, 1.0 + i * 1.6, 0), (0.05, 0, 0.12 * (-1) ** i)).box(wr if i % 2 else wd, -2.2, -0.85, -2.2, 4.4, 1.5, 4.4)
        A.lames(a, gold, gd, 4.6, 4.8, 1.0, 0.9, 2, flare=0.2)
        A.cuff(f, s, gold, gd, 0.2, 5.2, 3.9, 4.0)
        for y in (1.6, 3.4):
            f.box(teal, -2.15, y, -2.2, 4.3, 0.7, 4.4, s < 0)
        kid(f, (s * 2.1, 2.8, 0), (0.78, 0, 0)).box(soul, -0.3, -0.7, -0.7, 0.6, 1.4, 1.4)
        if s < 0:
            A.fist(w, s, 3.2, wr, wd, y=-0.8, h=2.8)
        else:
            A.hand(w, s, 3.2, wr, gold, fingers=4, fl=2.8, palm=2.2, curl=0.35, claw=1.2, y=-0.6)
        A.cuff(e[f"shin_{side}"], s, gold, gd, 0.6, 5.0, 4.0, 4.2)
        A.boot(e[f"leg_{side}"], s, 3.8, 5.6, wr, gold, h=2.2)
    sc = arm_of(body, "r").add(Part("hand_r", (0, 13.6, -1.0), (1.3, 0, 0)))                        # sceptre
    for i in range(6):
        w = 1.6 if i % 2 else 1.3
        sc.box(gold if i % 2 else gd, -w / 2, -18 + i * 4.5, -w / 2, w, 4.6, w)
        drum(sc, gd if i % 2 else teal, 1.1, -18 + i * 4.5, 0.6)
    drum(sc, gold, 2.6, -21.0, 1.0)
    drum(sc, gd, 1.8, -20.0, 1.2)
    sc.box(soul, -1.5, -25.2, -1.5, 3.0, 3.6, 3.0)
    kid(sc, (0, -23.4, 0), (0, 0.78, 0)).box(soul, -1.4, -2.2, -1.4, 2.8, 4.4, 2.8)
    for i in range(4):
        a = i * math.pi / 2 + 0.78
        q = kid(sc, (math.sin(a) * 1.9, -21, math.cos(a) * 1.9), (0.18, a, 0))
        q.box(gold, -0.35, -3.0, -0.3, 0.7, 3.2, 0.6)
        kid(q, (0, -2.9, 0), (-0.7, 0, 0)).box(gold, -0.3, -2.6, -0.25, 0.6, 2.7, 0.5)
    for n, s in LR:
        w = sc.add(Part(f"sceptre_{n}", (s * 2.2, -21, 0), (0, 0, s * 0.35)))
        for i in range(4):                                                    # a wing of gold feathers each side
            q = kid(w, (0, -0.4 - i * 0.9, 0), (0, 0, s * (0.9 - i * 0.28)))
            l = 3.4 + i * 1.2
            q.box(gold if i % 2 else teal, -0.5, -l, -0.35, 1.0, l, 0.7, s < 0)
            q.box(gold, -0.35, -l - 0.8, -0.28, 0.7, 1.0, 0.56, s < 0)
    drum(sc, gold, 1.3, 8.6, 1.4)
    lid = arm_of(body, "l").add(Part("hand_l", (1.6, 9.0, -1.2), (0.0, 0.25, 0.0)))                  # coffin lid: shaped shoulders, a carved sleeper, glyph rows
    for y, d in ((-15.2, 5.6), (-13.4, 7.6), (-11.4, 9.4), (-8.4, 9.8), (-4.0, 9.0), (0.4, 8.0), (4.8, 6.8)):
        h = {-15.2: 1.9, -13.4: 2.1, -11.4: 3.1, -8.4: 4.5, -4.0: 4.5, 0.4: 4.5, 4.8: 4.2}[y]
        lid.box(stn if h > 4 else sd, 0.6, y, -d / 2, 1.6, h, d)
        for z in (-d / 2 + 0.1, d / 2 - 0.9):
            lid.box(gold, 1.9, y, z, 0.7, h, 0.8)
    lid.box(gold, 1.9, -15.3, -2.4, 0.7, 0.9, 4.8)
    lid.box(gold, 1.9, 8.2, -2.8, 0.7, 0.9, 5.6)
    lid.box(gold, 2.0, -12.4, -1.5, 1.2, 3.4, 3.0)                                # the face carved on it
    lid.box(gold, 3.0, -11.4, -0.3, 0.6, 1.3, 0.6)
    lid.box(gd, 2.9, -9.9, -0.7, 0.4, 0.3, 1.4)
    for z in (-1.0, 0.4):
        lid.box(soul, 3.0, -11.6, z, 0.4, 0.45, 0.7)
    for i in range(3):
        for z in (-2.5 - i * 0.1, 1.7 + i * 0.1):
            lid.box(teal if i % 2 else gold, 2.0, -12.6 + i * 1.5, z, 0.9, 1.5, 0.9)
    lid.box(teal, 2.0, -13.2, -2.0, 1.2, 0.9, 4.0)
    for i in range(2):                                                            # crossed arms, then the glyphs
        kid(lid, (2.4, -7.4, 0), (0.6 * (-1) ** i, 0, 0)).box(gold, -0.3, -0.5, -2.7, 0.9, 1.0, 5.4)
    for i in range(6):
        for z in (-1.7, 0.0, 1.7):
            if (i + int(z)) % 3 != 1:
                kid(lid, (2.25, -4.4 + i * 1.9, z), (0.78 * ((i + int(z)) % 2), 0, 0)).box(soul if z == 0 else teal, -0.1, -0.5, -0.4, 0.45, 1.0, 0.8 - 0.2 * (i % 2))
    chips(lid, stn, ((1.4, -14.6, 2.8, 0.7), (1.4, 8.4, -2.6, 0.7), (1.4, 3.4, 4.0, 0.6)), 1)
    for i in range(4):
        a = i * math.pi / 2 + 0.4
        o = body.add(Part(f"orb{i + 1}", (15 * math.cos(a), -16 + (i % 2) * 6, 15 * math.sin(a))))
        relic(o, i)
    for i in range(4):
        a = i * math.pi / 2 + 1.2
        o = body.add(Part(f"f2_orb{i + 1}", (19 * math.cos(a), -24 + (i % 2) * 9, 19 * math.sin(a))))
        relic(o, i + 1)
    return root


def relic(o, i):
    k = i % 4
    gold, gd, soul, teal = "rt_gold", "rt_gold_dk", "rt_soul", "rt_teal"
    if k == 0:                                                                       # cup
        drum(o, gold, 1.9, -2.4, 0.8)
        drum(o, gold, 1.6, -1.7, 1.3)
        drum(o, gd, 1.0, -0.5, 0.7)
        drum(o, gd, 0.5, 0.1, 1.7)
        drum(o, gold, 1.3, 1.7, 0.6)
        drum(o, soul, 1.3, -2.7, 0.5)
        for a in range(6):
            kid(o, (math.sin(a * 1.05) * 1.7, -1.2, math.cos(a * 1.05) * 1.7), (0, a * 1.05, 0.78)).box(teal, -0.3, -0.3, -0.2, 0.6, 0.6, 0.4)
        for s in (1, -1):
            sb(o, gold, s, 1.6, -1.9, -0.25, 1.0, 0.4, 0.5)
            sb(o, gold, s, 2.3, -1.9, -0.25, 0.4, 1.4, 0.5)
            sb(o, gold, s, 1.3, -0.7, -0.25, 1.3, 0.4, 0.5)
    elif k == 1:                                                                     # sun disc
        ring(o, gold, 1.9, 10, (1.3, 0.8, 0.8))
        for a in range(10):
            A.shard(o, gold if a % 2 else soul, (math.sin(a * 0.628) * 2.1, -math.cos(a * 0.628) * 2.1, 0), (0, 0, a * 0.628), 0.6, 1.4 + (a % 2) * 0.6)
        o.box(gd, -1.6, -1.6, -0.25, 3.2, 3.2, 0.5)
        o.box(soul, -0.9, -0.9, -0.6, 1.8, 1.8, 1.2)
    elif k == 2:                                                                     # dagger, point down
        o.box(gold, -0.6, -4.0, -0.6, 1.2, 1.0, 1.2)
        o.box(teal, -0.4, -3.1, -0.4, 0.8, 2.1, 0.8)
        for y in (-2.7, -2.0, -1.4):
            o.box(gold, -0.5, y, -0.5, 1.0, 0.3, 1.0)
        for s in (1, -1):
            kid(o, (0, -0.8, 0), (0, 0, s * 0.18)).box(gold, 0 if s > 0 else -2.0, -0.35, -0.45, 2.0, 0.7, 0.9)
        o.box("dh_steel", -0.7, -0.4, -0.2, 1.4, 2.6, 0.4)
        o.box("dh_steel", -0.5, 2.1, -0.18, 1.0, 1.6, 0.36)
        o.box("dh_steel", -0.25, 3.6, -0.15, 0.5, 1.2, 0.3)
        o.box(soul, -0.15, -0.2, -0.3, 0.3, 3.2, 0.6)
    else:                                                                            # small idol: a seated cat
        o.box(teal, -1.2, 0.4, -1.4, 2.4, 1.8, 2.8)
        kid(o, (0, 0.8, 0.2), (0.15, 0, 0)).box(teal, -1.0, -2.6, -0.9, 2.0, 3.0, 1.8)
        o.box(gold, -1.0, -3.4, -1.3, 2.0, 1.7, 1.9)
        o.box(gold, -0.6, -2.7, -1.8, 1.2, 0.9, 0.8)
        o.box(gd, -1.15, -1.7, -1.1, 2.3, 0.5, 2.1)
        for s in (1, -1):
            sb(o, gold, s, 0.3, -4.4, -0.6, 0.7, 1.2, 0.5)
            sb(o, soul, s, 0.25, -2.9, -1.45, 0.5, 0.35, 0.3)
            sb(o, teal, s, 0.2, -0.2, -1.5, 0.7, 2.4, 0.8)


# ---------------------------------------------------------------- the Last Playhouse

def puppet_limb(p, l, w, wood, cloth=None, dark="lp_joint"):
    """Two turned wooden lengths with ball joints: shoulder or hip, elbow or knee, wrist or ankle."""
    joint(p, dark, 0, w * 0.62)
    for y0, k in ((w * 0.4, 1.0), (l * 0.52, 0.88)):
        h = l * 0.40
        p.box(cloth or wood, -w * k * 0.42, y0, -w * k * 0.42, w * k * 0.84, h, w * k * 0.84)
        p.box(cloth or wood, -w * k * 0.52, y0 + h * 0.2, -w * k * 0.38, w * k * 1.04, h * 0.5, w * k * 0.76)
        p.box(cloth or wood, -w * k * 0.38, y0 + h * 0.2, -w * k * 0.52, w * k * 0.76, h * 0.5, w * k * 1.04)
    joint(p, dark, l * 0.5, w * 0.56)
    p.box("lp_gold", -w * 0.64, l * 0.5 - 0.2, -0.2, w * 1.28, 0.4, 0.4)
    joint(p, dark, l * 0.96, w * 0.44)


def wooden_hand(p, s, y, k=1.0, wood="lp_wood", fl=1.5, pose=0.25):
    p.box(wood, -0.7 * k, y, -1.0 * k, 1.4 * k, 1.5 * k, 2.0 * k, s < 0)
    for i in range(4):
        z = (-0.75 + i * 0.5) * k
        q = kid(p, (0, y + 1.4 * k, z), (0.1 * (i - 1.5), 0, s * -pose * 0.3))
        q.box(wood, -0.22 * k, 0, -0.2 * k, 0.44 * k, fl * k, 0.4 * k)
        q.box("lp_joint", -0.26 * k, fl * k - 0.15, -0.24 * k, 0.52 * k, 0.35 * k, 0.48 * k)
        kid(q, (0, fl * k + 0.1, 0), (0, 0, s * pose)).box(wood, -0.19 * k, 0, -0.17 * k, 0.38 * k, fl * 0.8 * k, 0.34 * k)
    kid(p, (0, y + 0.4 * k, -1.0 * k), (-0.7, 0, 0)).box(wood, -0.24 * k, 0, -0.25 * k, 0.48 * k, 1.6 * k, 0.5 * k)


def frill(p, mat, r, y, n, h=0.9, d=1.6, alt=None, squash=1.0, tilt=0.18):
    """A ruff: stiff pleats round a neck or wrist."""
    for i in range(n):
        a = i * 2 * math.pi / n
        q = kid(p, (math.sin(a) * r, y, -math.cos(a) * r * squash), (tilt * (-1) ** i, -a, 0))
        q.box(alt if alt and i % 2 else mat, -r * 0.42, -h / 2, -d / 2, r * 0.84, h, d)


def stringling():
    """A stage puppet with no hand above it any more. It still hangs a little from its strings when it walks."""
    wood, wd, blue, yel, red, gold = "lp_wood", W.dk("lp_wood"), "lp_blue", "lp_yellow", "lp_paint", "lp_gold"
    root = Part("root")
    body = root.add(Part("body", (0, 15, 0)))
    body.box(wood, -2.4, -8.6, -1.5, 4.8, 8.8, 3.0)
    for i, y in enumerate((-9.0, -6.8, -4.6, -2.4)):                             # motley diamonds, front and back
        for c in range(4):
            m = blue if (i + c) % 2 else yel
            w = 6.2 - (i in (2,)) * 0.8
            q = kid(body, (-w / 2 + (c + 0.5) * w / 4, y + 1.1, 0), (0, 0, 0))
            q.box(m, -w / 8, -1.15, -2.0 - 0.1 * (c in (1, 2)), w / 4, 2.3, 4.0 + 0.2 * (c in (1, 2)))
            kid(q, (0, 0, -2.15), (0, 0, 0.78)).box(yel if m == blue else blue, -0.45, -0.45, -0.1, 0.9, 0.9, 0.25)
    for y in (-7.8, -5.6, -3.4):
        body.box(red, -0.55, y, -2.75, 1.1, 1.1, 0.8)
    frill(body, "lp_mask", 2.6, -9.3, 12, 0.7, 2.2, W.dk("lp_mask"))
    for i in range(8):                                                        # pointed skirt with bells
        a = i * math.pi / 4 + 0.2
        q = kid(body, (math.sin(a) * 2.7, -0.4, -math.cos(a) * 1.8), (-math.cos(a) * 0.35, 0, -math.sin(a) * 0.35))
        q.box(blue if i % 2 else yel, -1.0, 0, -0.25, 2.0, 1.4, 0.5)
        q.box(blue if i % 2 else yel, -0.55, 1.3, -0.2, 1.1, 1.0, 0.4)
        q.box(gold, -0.35, 2.2, -0.35, 0.7, 0.7, 0.7)
    head = body.add(Part("head", (0, -9, 0)))
    joint(head, "lp_joint", -0.6, 0.9)
    head.box(wood, -2.5, -6.4, -2.5, 5.0, 4.6, 5.0)
    head.box(wood, -2.8, -5.6, -2.2, 5.6, 3.2, 4.4)
    head.box(wood, -2.2, -5.6, -2.8, 4.4, 3.2, 5.6)
    head.box(wood, -2.0, -2.2, -1.2, 4.0, 1.2, 3.4)
    q = kid(head, (0, -4.4, -2.7), (-0.15, 0, 0))                                # turned peg nose
    q.box(wd, -0.6, -0.5, -0.6, 1.2, 1.2, 1.0)
    q.box(wood, -0.42, -0.32, -2.4, 0.84, 0.84, 2.0)
    q.box(red, -0.55, -0.45, -3.0, 1.1, 1.1, 0.8)
    jaw = head.add(Part("jaw", (0, -1.9, -0.6)))                                 # hinged jaw with square teeth
    jaw.box(wood, -1.6, 0, -2.5, 3.2, 1.3, 2.7)
    jaw.box("rt_void", -1.4, -0.25, -2.2, 2.8, 0.3, 2.2)
    jaw.box(red, -1.65, -0.1, -2.65, 3.3, 0.4, 0.4)
    for i in range(4):
        jaw.box("lp_mask", -1.35 + i * 0.7, -0.6, -2.45, 0.55, 0.6, 0.35)
        head.box("lp_mask", -1.35 + i * 0.7, -2.4, -2.95, 0.55, 0.5, 0.35)
    for s in (1, -1):
        sb(jaw, wd, s, 1.6, -0.9, -2.0, 0.3, 2.2, 2.2)
    for n, s in LR:
        A.eye(head, s, (1.35, -4.6, -2.9), 1.5, 1.4, ("rt_void", "lp_mask"), yaw=0.15, tilt=-0.10, brow="lp_joint", deep=0.6)
        sb(head, "lp_string", s, 1.15, -4.85, -3.45, 0.45, 0.45, 0.35)
        for i in range(3):                                                    # painted lashes, round red cheeks
            kid(head, (s * (0.9 + i * 0.5), -3.75, -2.95), (0, 0, s * (0.3 - i * 0.3))).box("rt_void", -0.08, 0, -0.1, 0.16, 0.7, 0.25)
        kid(head, (s * 2.1, -3.0, -2.75), (0, 0, 0.78)).box(red, -0.5, -0.5, -0.15, 1.0, 1.0, 0.35)
        m, m2 = (blue, W.dk(blue)) if s > 0 else (yel, W.dk(yel))
        e = head.add(Part(f"ear_{n}", (s * 1.6, -6.4, 0), (0, 0, s * 0.75)))          # fool's cap, two horns with bells
        e.box(m, -1.7, -2.0, -1.7, 3.4, 2.6, 3.4, s < 0)
        e.box(m2, -1.45, -3.4, -1.45, 2.9, 1.6, 2.9, s < 0)
        e.box(m, -1.2, -4.8, -1.2, 2.4, 1.6, 2.4, s < 0)
        e2 = e.add(Part(f"ear_{n}_tip", (0, -4.4, 0), (0, 0, s * 0.9)))
        e2.box(m2, -1.0, -1.6, -1.0, 2.0, 2.0, 2.0, s < 0)
        e2.box(m, -0.7, -2.9, -0.7, 1.4, 1.5, 1.4, s < 0)
        joint(e2, gold, -3.5, 0.75)
        e2.box("rt_void", -0.1, -4.35, -0.5, 0.2, 0.2, 1.0)
    for i in range(10):
        a = i * math.pi / 5
        kid(head, (math.sin(a) * 2.7, -6.2, -math.cos(a) * 2.7), (0, -a, 0)).box(gold if i % 2 else (blue if math.sin(a) > 0 else yel), -0.9, -0.6, -0.4, 1.8, 1.2, 0.8)
    for side, s in LR:
        a = body.add(Part(f"arm_{side}", (s * 3.95, -7.5, 0)))
        puppet_limb(a, 9.0, 1.8, wood)
        c = blue if s > 0 else yel
        A.skirt(a, c, 2.2, 2.2, -0.7, 2.6, 2, lean=-0.25, alt=W.dk(c))
        frill(a, "lp_mask", 0.95, 7.4, 6, 0.5, 1.2)
        wooden_hand(a, s, 9.0, 0.85)
        lg = root.add(Part(f"leg_{side}", (s * 1.7, 15, 0)))
        puppet_limb(lg, 7.6, 2.1, wood)
        A.skirt(lg, yel if s > 0 else blue, 2.4, 2.4, -0.2, 2.8, 2, lean=-0.12, alt=W.dk(yel if s > 0 else blue))
        q = kid(lg, (0, 7.2, 0))                                               # curled slippers
        A.boot(q, s, 2.2, 3.4, "lp_black", gold, h=1.8)
        t = kid(q, (0, 1.2, -2.7), (-0.6, 0, 0))
        t.box("lp_black", -0.5, -0.4, -1.4, 1.0, 0.8, 1.6)
        kid(t, (0, 0, -1.3), (-0.9, 0, 0)).box(gold, -0.4, -0.4, -0.9, 0.8, 0.8, 0.9)
    bar = body.add(Part("bar", (0, -26, 0), (0.05, 0, 0.12)))                      # the control bar, with hooks
    for i in range(3):
        bar.box("lp_joint", -6.0 + i * 4.0, -0.5 - 0.1 * (i == 1), -0.7, 4.05, 1.0 + 0.2 * (i == 1), 1.4)
    bar.box("lp_joint", -0.7, -0.55, -4.4, 1.4, 1.0, 8.8)
    for x, z in ((-5.6, 0), (5.6, 0), (0, -4.2), (0, 4.2)):
        bar.box(gold, x - 0.35, -0.75, z - 0.75, 0.7, 1.5, 1.5)
        bar.box(gold, x - 0.15, 0.7, z - 0.15, 0.3, 0.7, 0.3)
    bar.box(gold, -0.4, -1.9, -0.4, 0.8, 1.4, 0.8)
    for x in (-4.0, 3.8):
        body.box("lp_string", x, -25.6, -0.1, 0.2, 17.4, 0.2)
    head.box("lp_string", -0.1, -16.6, -0.1, 0.2, 10.2, 0.2)
    body.box("lp_string", -0.1, -25.6, 3.0, 0.2, 18.0, 0.2)
    kid(body, (2.6, -24.0, -0.6), (0.1, 0, 0.06)).box("lp_string", -0.1, 0, -0.1, 0.2, 6.0, 0.2)    # one snapped
    return root


def understudy():
    """The actor who never got the part: thin, quick and very polite about it. White half-mask, ruff, half cape, a
    stage rapier that turned out to be real."""
    vel, vd, blk, bd, gold, mask, wood, plum = "lp_velvet", W.dk("lp_velvet"), "lp_black", W.dk("lp_black"), "lp_gold", "lp_mask", "lp_wood", "lp_plume"
    root = Part("root")
    body = root.add(Part("body", (0, 11, 0)))
    body.box(blk, -2.6, -4.6, -1.6, 5.2, 4.8, 3.2)
    body.box(vel, -3.1, -11, -1.8, 6.2, 5.0, 3.6)
    body.box(vel, -2.7, -6.4, -1.7, 5.4, 2.6, 3.4)
    for s in (1, -1):                                                         # a doublet: padded panels, slashes, buttons, tabs at the waist
        for i in range(3):
            kid(body, (s * (0.6 + i * 0.95), -10.8, -1.9), (0.05, s * -0.08, s * (0.05 + i * 0.05))).box(vel if i % 2 else vd, -0.48, 0, -0.45, 0.96, 6.8 - i * 0.3, 0.9, s < 0)
            sb(body, gold, s, 0.35, -9.9 + i * 1.9, -2.55, 1.7 - i * 0.2, 0.3, 0.35)
            sb(body, mask, s, 1.5, -10.2 + i * 1.5, -2.4, 0.3, 1.1, 0.3)
            q = kid(body, (s * (0.6 + i * 1.05), -3.8, -1.7 + i * 0.35), (-0.20, s * -0.2 * i, s * -0.08 * i))
            q.box(vd if i % 2 else vel, -0.55, 0, -0.35, 1.1, 1.8, 0.7, s < 0)
            q.box(gold, -0.6, 1.5, -0.4, 1.2, 0.35, 0.8, s < 0)
        for r in range(4):                                                    # puffed, slashed shoulders
            a = -0.9 + r * 0.6
            kid(body, (s * 3.4, -10.4, 0), (a, 0, s * -0.15)).box(vel if r % 2 else gold, -1.2, -1.6, -0.6, 2.4, 1.6, 1.2, s < 0)
    for i in range(6):
        body.box(gold, -0.3, -10.6 + i * 1.15, -2.65, 0.6, 0.6, 0.5)
    A.belt(body, blk, gold, 5.9, 4.0, -4.2, 1.0)
    frill(body, mask, 2.5, -11.6, 14, 0.6, 2.4, W.dk(mask))
    frill(body, mask, 2.1, -12.3, 12, 0.6, 1.9, W.dk(mask))
    for side, s in LR:
        t = body.add(Part(f"coat_{side}", (s * 1.8, -3.4, 1.6), (0.22, 0, s * -0.08)))
        A.drape(t, vel, 3.3, 9.2, 3, rx=0.0, alt=vd, hem=gold, t=0.45)
        t.box(gold, -0.35, 1.0, 0.35, 0.7, 0.7, 0.4)
    cape = body.add(Part("mane", (2.6, -11.6, 2.2), (0.16, 0.2, -0.06)))
    A.drape(cape, plum, 7.0, 12.2, 6, at=(0.2, 0, 0.2), rx=0.0, alt=W.dk(plum), hem=gold, t=0.4, fold=0.5)
    for i in range(3):                                                        # tasselled cord across the chest
        kid(body, (2.6 - i * 1.9, -10.8 + i * 0.7, -2.7), (0, 0, 0.35)).box(gold, -1.0, -0.15, -0.15, 2.0, 0.3, 0.3)
    head = body.add(Part("head", (0, -11, 0)))
    joint(head, "lp_joint", -1.2, 0.9)
    head.box(wood, -2.3, -7.2, -2.3, 4.6, 5.4, 4.6)
    head.box(wood, -2.6, -6.4, -2.0, 5.2, 3.4, 4.0)
    head.box(wood, -1.7, -2.2, -2.4, 3.4, 1.4, 3.2)
    head.box(wood, -0.9, -1.2, -2.7, 1.8, 0.8, 1.4)
    for s in (1, -1):                                                         # half mask: cheeks, arched brow, eye holes, long hooked nose
        kid(head, (s * 0.1, -6.8, -2.6), (0.04, s * -0.2, 0)).box(mask, 0 if s > 0 else -2.7, 0, -0.5, 2.7, 1.6, 0.9, s < 0)
        kid(head, (s * 0.1, -4.4, -2.7), (-0.10, s * -0.2, s * -0.1)).box(mask, 0 if s > 0 else -2.4, 0, -0.5, 2.4, 1.4, 0.9, s < 0)
        A.eye(head, s, (1.35, -4.9, -2.9), 1.5, 0.85, ("rt_void", "lp_eye"), yaw=0.2, tilt=0.35, brow=mask, deep=0.6)
        kid(head, (s * 1.5, -6.1, -3.35), (0, s * -0.2, s * -0.45)).box(blk, -1.0, -0.15, -0.15, 2.0, 0.3, 0.3)
        kid(head, (s * 1.6, -3.9, -3.25), (0, s * -0.2, 0.78)).box("lp_paint", -0.35, -0.35, -0.1, 0.7, 0.7, 0.3)
        lock(head, blk, (s * 2.4, -6.6, -0.4), (0.05, 0, s * -0.1), 0.9, 4.8, 2.0)
        kid(head, (s * 0.9, -2.1, -2.75), (0, 0, s * -0.35)).box("rt_void", -0.8, -0.12, -0.15, 1.6, 0.28, 0.4)           # thin smile and waxed moustache
        kid(head, (s * 0.6, -2.6, -2.95), (0, s * 0.2, s * -0.15)).box(blk, 0 if s > 0 else -1.8, -0.15, -0.2, 1.8, 0.35, 0.4)
        kid(head, (s * 2.3, -2.9, -3.0), (0, 0, s * -0.9)).box(blk, 0 if s > 0 else -0.9, -0.12, -0.15, 0.9, 0.24, 0.3)
    q = kid(head, (0, -5.0, -3.0), (0.12, 0, 0))
    q.box(mask, -0.6, -0.4, -1.4, 1.2, 1.5, 1.8)
    q.box(mask, -0.5, -0.2, -2.8, 1.0, 1.2, 1.6)
    kid(q, (0, 0.3, -2.6), (0.35, 0, 0)).box(mask, -0.38, -0.35, -1.5, 0.76, 0.85, 1.7)
    lock(head, blk, (0, -0.8, -2.6), (-0.2, 0, 0), 0.8, 1.8, 0.5)
    for i in range(4):
        lock(head, blk, ((i - 1.5) * 1.1, -6.6, 2.2), (0.1, 0, (1.5 - i) * 0.05), 1.3, 6.0, 0.7)
    hat = kid(head, (0, -7.4, 0), (-0.04, 0, 0.05))
    for i in range(12):                                                       # wide brim, pinned up on one side
        a = i * math.pi / 6
        up = 0.55 if math.sin(a) > 0.6 else 0.05
        kid(hat, (math.sin(a) * 2.4, -0.2, -math.cos(a) * 2.4), (-math.cos(a) * 0.02 - (0.0), -a, 0)).box(blk if i % 2 else bd, -1.25, -0.35 - up, -2.6, 2.5, 0.5, 2.8)
    drum(hat, blk, 2.9, -1.0, 1.2)
    drum(hat, vel, 3.0, -1.6, 0.8)
    drum(hat, blk, 2.7, -3.0, 1.6)
    drum(hat, blk, 2.3, -3.6, 0.9)
    kid(hat, (-2.2, -1.2, -2.2), (0, 0.78, 0.78)).box(gold, -0.7, -0.7, -0.2, 1.4, 1.4, 0.5)
    pl = head.add(Part("ear_r", (-2.4, -9.0, 0.6), (-0.7, 0.3, -0.5)))            # an ostrich plume that curls over
    q = pl
    for i in range(4):
        q.box("lp_joint", -0.12, -2.6, -0.12, 0.24, 2.8, 0.24)
        for s in (1, -1):
            for j in range(2):
                kid(q, (0, -0.4 - j * 1.3, 0), (s * 0.65, 0, 0)).box(plum if (i + j) % 2 else W.dk(plum), -0.3, -2.0 + i * 0.2, -0.45, 0.6, 2.1 - i * 0.2, 0.9)
        q = kid(q, (0, -2.5, 0), (-0.34, 0, 0.05))
    lock(q, plum, (0, 0.2, 0), (-0.4, 0, 0), 0.9, 1.8, 0.4, up=True)
    for side, s in LR:
        a = body.add(Part(f"arm_{side}", (s * 4.05, -9.5, 0)))
        puppet_limb(a, 10.4, 1.7, wood)
        A.skirt(a, vel, 2.2, 2.2, 0.2, 4.6, 2, lean=-0.10, alt=vd, hem=gold)
        a.box(blk, -0.95, 5.6, -0.95, 1.9, 3.2, 1.9, s < 0)
        frill(a, mask, 1.05, 9.2, 8, 0.6, 1.5, W.dk(mask))
        lg = root.add(Part(f"leg_{side}", (s * 1.75, 11, 0)))
        puppet_limb(lg, 11.0, 2.2, wood, blk)
        for r in range(5):                                                    # paned breeches, garter, buckled shoe
            an = r * 2 * math.pi / 5
            kid(lg, (math.sin(an) * 0.9, 0.2, math.cos(an) * 0.9), (math.cos(an) * -0.1, an, 0)).box(vel if r % 2 else vd, -0.7, 0, -0.35, 1.4, 4.0, 0.8)
        lg.box(gold, -1.25, 4.0, -1.25, 2.5, 0.5, 2.5, s < 0)
        lock(lg, vel, (s * 1.2, 4.2, 0), (0, 0, s * -0.2), 0.6, 1.6, 0.4)
        A.boot(kid(lg, (0, 10.4, 0)), s, 2.0, 3.8, blk, gold, h=2.6)
        kid(lg, (0, 11.6, -1.9), (0.5, 0, 0)).box(gold, -0.6, -0.5, -0.2, 1.2, 1.0, 0.4)
    la, ra = arm_of(body, "l"), arm_of(body, "r")
    wooden_hand(la, 1, 10.2, 0.9)
    A.fist(ra, -1, 1.7, wood, "lp_joint", y=10.0, h=2.0)
    h = ra.add(Part("hand_r", (0, 11.4, -0.4), (1.5, 0, 0)))                      # rapier: swept hilt, long knuckle bow, a very thin blade
    h.box("saddlebag", -0.4, -0.6, -0.4, 0.8, 2.8, 0.8)
    for y in (0.0, 0.8, 1.6):
        h.box(gold, -0.48, y, -0.48, 0.96, 0.25, 0.96)
    joint(h, gold, 2.8, 0.7)
    for i in range(8):                                                        # a cup of petals
        a = i * math.pi / 4
        kid(h, (math.sin(a) * 1.0, -1.1, math.cos(a) * 1.0), (math.cos(a) * -0.5, 0, math.sin(a) * 0.5)).box(gold, -0.55, -0.9, -0.55, 1.1, 1.0, 1.1)
    for s in (1, -1):
        h.box(gold, -0.2, -1.4, s * 1.6 - 1.2, 0.4, 0.4, 2.4)
        h.box(gold, -0.3, -1.6, s * 2.8 - 0.3, 0.6, 0.8, 0.6)
    for i in range(4):
        h.box(gold, -0.2, -1.2 + i * 1.0, -1.9 - (0.35 if i in (1, 2) else 0), 0.4, 1.05, 0.4)
    h.box("dh_steel", -0.35, -5.0, -0.45, 0.7, 4.0, 0.9)
    h.box("dh_steel", -0.25, -12.4, -0.32, 0.5, 7.6, 0.64)
    h.box("dh_steel", -0.16, -18.6, -0.2, 0.32, 6.4, 0.4)
    return root


def corvelle():
    """The maestra. A bell of velvet hung on hoops with nothing but strings under it, four long arms that each work
    their own puppets, and two faces: the smiling one she wears, and the one she turns round for the second act."""
    vel, vd, blk, bkd, gold, mask, wood, plum, red, string = "lp_velvet", W.dk("lp_velvet"), "lp_black", W.dk("lp_black"), "lp_gold", "lp_mask", "lp_wood", "lp_plume", "lp_paint", "lp_string"
    root = Part("root")
    body = root.add(Part("body", (0, 2, 0)))
    body.box(blk, -2.6, -5.8, -2.0, 5.2, 6.0, 4.0)
    body.box(vel, -3.6, -13.2, -2.4, 7.2, 4.6, 4.8)
    body.box(vel, -3.1, -9.0, -2.2, 6.2, 3.6, 4.4)
    for s in (1, -1):                                                         # boned bodice, stomacher with lacing, slashed epaulettes
        for i in range(4):
            kid(body, (s * (0.75 + i * 0.95), -12.8, -2.6 + i * 0.12), (0.10, s * -0.10, s * (0.06 + i * 0.03))).box(vel if i % 2 else vd, -0.5, 0, -0.5, 1.0, 8.6 - i * 0.4, 1.0, s < 0)
            kid(body, (s * (0.75 + i * 0.95), -12.8, 2.4 - i * 0.1), (-0.05, 0, s * 0.05)).box(vd if i % 2 else vel, -0.5, 0, -0.4, 1.0, 8.2, 0.9, s < 0)
        for i in range(5):
            kid(body, (0, -11.8 + i * 1.7, -3.55 + i * 0.12), (0, 0, s * 0.5)).box(gold, -1.5 + i * 0.12, -0.14, -0.15, 3.0 - i * 0.24, 0.28, 0.35)
    body.box(gold, -0.3, -12.8, -3.5, 0.6, 3.0, 0.5)
    kid(body, (0, -13.2, -3.2), (0, 0, 0.78)).box(gold, -1.0, -1.0, -0.4, 2.0, 2.0, 0.8)
    kid(body, (0, -13.2, -3.6), (0, 0, 0.78)).box("lp_eye", -0.5, -0.5, -0.3, 1.0, 1.0, 0.5)
    kid(body, (0, -5.4, -2.6), (0, 0, 0.78)).box(vel, -1.6, -1.6, -0.4, 3.2, 3.2, 0.8)
    A.belt(body, gold, "lp_eye", 6.0, 4.8, -4.8, 0.9)
    skirt = body.add(Part("shell", (0, 0, 0)))
    for i, r in enumerate((4.6, 6.4, 8.2, 9.6, 10.6)):                                # five tiers of pleats on hoops, gold cord swagged under each
        n = 14 + i * 2
        prev = (3.2, 4.6, 6.4, 8.2, 9.6)[i]
        lean = math.atan2(r - prev, 3.6)
        for j in range(n):
            a = j * 2 * math.pi / n + (i % 2) * math.pi / n
            q = kid(skirt, (math.sin(a) * prev, i * 3.6 - 0.2, -math.cos(a) * prev * 0.92), (0, -a, 0))
            q = kid(q, (0, 0, 0), (-lean, 0, 0))
            w = 2 * math.pi * r / n * 1.02
            m = (vel, vd) if i % 2 == 0 else (blk, bkd)
            q.box(m[j % 2], -w / 2, 0, -0.35 - 0.3 * (j % 2), w, 4.2, 0.8)
            q.box(gold, -w / 2, 3.7, -0.5 - 0.3 * (j % 2), w, 0.45, 1.0)
            if j % 2 == 0 and i:
                q.box(gold, -0.3, 1.0, -0.85, 0.6, 0.6, 0.5)
    skirt.box(blk, -4.6, 0, -4.2, 9.2, 8, 8.4)
    for i in range(8):                                                                # torn hem and strings below
        a = i * math.pi / 4
        x, z = 9.9 * math.cos(a), 9.1 * math.sin(a)
        t = skirt.add(Part(f"hem{i}", (x, 18, z), (0.0, -a, 0.12)))
        A.drape(t, vel, 5.6, 2.8 + (i % 3) * 0.6, 4, face=math.pi / 2, rx=0.0, alt=vd, t=0.4, rag=0.7, seed=i + 1)
        t.box(string, -2.0, -1.0, -0.1, 0.16, 4.6, 0.16)
    for n, s in LR:
        for r in range(5):                                                        # puffed shoulders: ribbed, gold in the slashes
            kid(body, (s * 4.8, -13.0, 0), (-1.2 + r * 0.6, 0, s * 0.12)).box(plum if r % 2 else gold, -2.0 + 0.15 * (r % 2 == 0), -2.2 + 0.25 * (r % 2 == 0), -0.75, 4.0 - 0.3 * (r % 2 == 0), 2.2, 1.5, s < 0)
        side_box(body, plum, s, 2.8, -13.6, -1.9, 4.0, 2.2, 3.8)
        side_box(body, gold, s, 2.8, -11.5, -2.1, 4.0, 0.45, 4.2)
        for i in range(3):
            lock(body, gold, (s * (3.6 + i * 1.1), -11.2, -2.0), (0, 0, 0), 0.5, 1.5, 0.4)
    col = body.add(Part("collar", (0, -13.2, 1.6), (-0.35, 0, 0)))                     # high fan collar of wired lace
    for i in range(7):
        c = col.add(Part(f"fan{i}", (0, 0, 0), (0, 0, (i - 3) * 0.36)))
        h = 9.4 - abs(i - 3) * 0.5
        c.box(mask, -1.7, -h, -0.15, 3.4, h - 3.0, 0.3)
        c.box(mask, -1.1, -h * 0.5, -0.15, 2.2, h * 0.5, 0.3)
        c.box(gold, -0.14, -h - 1.2, -0.25, 0.28, h + 1.0, 0.5)
        for k in (-1, 0, 1):
            kid(c, (k * 1.1, -h, 0), (0, 0, 0.78)).box(gold if k else mask, -0.55, -0.55, -0.2, 1.1, 1.1, 0.4)
            c.box("lp_black", k * 1.05 - 0.2, -h * 0.72, -0.2, 0.4, 0.8, 0.4)
    neck = body.add(Part("neck", (0, -13.2, -0.4)))
    for i in range(4):
        neck.box("lp_joint" if i % 2 else gold, -1.0 + 0.1 * (i % 2), -3.4 + i * 0.95, -1.0 + 0.1 * (i % 2), 2.0 - 0.2 * (i % 2), 0.98, 2.0 - 0.2 * (i % 2))
    head = neck.add(Part("head", (0, -3.2, 0)))
    head.box(blk, -2.6, -7.2, -2.0, 5.2, 6.4, 4.8)
    head.box(blk, -2.0, -1.2, -1.8, 4.0, 1.2, 3.6)
    head.box(mask, -2.5, -7.4, -3.0, 5.0, 2.2, 1.2)                                  # smiling mask: brow, cheeks, chin, lips
    head.box(mask, -2.8, -5.6, -2.9, 5.6, 2.6, 1.2)
    head.box(mask, -2.2, -3.2, -3.0, 4.4, 1.6, 1.2)
    head.box(mask, -1.4, -1.8, -3.1, 2.8, 1.2, 1.2)
    kid(head, (0, -5.8, -3.2), (-0.16, 0, 0)).box(mask, -0.4, 0, -0.5, 0.8, 2.3, 0.9)
    head.box(red, -1.0, -2.65, -3.35, 2.0, 0.4, 0.5)
    head.box(red, -0.7, -2.3, -3.4, 1.4, 0.4, 0.5)
    for s in (1, -1):
        A.eye(head, s, (1.4, -5.1, -3.1), 1.6, 0.9, ("rt_void", "lp_eye"), yaw=0.16, tilt=0.18, brow=mask, deep=0.5)
        kid(head, (s * 1.4, -2.75, -3.25), (0, s * -0.1, s * -0.55)).box(red, -0.7, -0.18, -0.2, 1.4, 0.36, 0.5)       # the smile's corners
        kid(head, (s * 1.5, -6.5, -3.35), (0, s * -0.1, s * -0.35)).box(blk, -0.9, -0.14, -0.15, 1.8, 0.28, 0.35)
        kid(head, (s * 1.95, -3.6, -3.2), (0, s * -0.2, 0.78)).box(red, -0.45, -0.45, -0.1, 0.9, 0.9, 0.3)
        for i in range(3):
            kid(head, (s * (1.0 + i * 0.45), -4.55, -3.3), (0, 0, s * (0.25 - i * 0.25))).box(blk, -0.07, 0, -0.1, 0.14, 0.8 - 0.15 * i, 0.3)
        for i in range(3):                                                        # ringlets
            q = kid(head, (s * (2.5 + 0.2 * i), -5.4, -1.4 + i * 1.5), (0, 0, s * -0.06))
            for j in range(5):
                kid(q, (0, j * 1.3, 0), (0, 0.8 * j, 0.2 * (-1) ** j)).box(blk if j % 2 else bkd, -0.6 + j * 0.05, 0, -0.6 + j * 0.05, 1.2 - j * 0.1, 1.3, 1.2 - j * 0.1)
    f2 = head.add(Part("f2_mask", (0, 0, -0.5)))                                       # act two: the other face
    f2.box(blk, -2.9, -7.8, -3.4, 5.8, 2.4, 1.3)
    f2.box(blk, -3.2, -5.8, -3.3, 6.4, 3.0, 1.2)
    f2.box(blk, -2.6, -3.0, -3.4, 5.2, 2.4, 1.2)
    f2.box(blk, -1.6, -0.8, -3.3, 3.2, 1.5, 1.2)
    f2.box("rt_void", -1.5, -2.0, -3.7, 3.0, 2.0, 0.5)
    kid(f2, (0, -6.0, -3.6), (-0.2, 0, 0)).box(blk, -0.5, 0, -0.6, 1.0, 2.4, 1.0)
    for s in (1, -1):
        A.eye(f2, s, (1.6, -5.2, -3.5), 2.1, 1.7, ("rt_void", "lp_eye"), yaw=0.14, tilt=-0.35, brow=bkd, deep=0.5)
        for i in range(2):
            kid(f2, (s * (1.2 + i * 0.7), -4.0, -3.75), (0, 0, s * -0.05)).box(string, -0.18, 0, -0.12, 0.36, 4.6 - i * 1.6, 0.3)        # tears
        kid(f2, (s * 1.3, -1.6, -3.75), (0, 0, s * 0.7)).box(red, -0.9, -0.22, -0.15, 1.8, 0.45, 0.45)                 # the mouth turned down
        kid(f2, (s * 0.5, -2.2, -3.75), (0, 0, s * 0.15)).box(red, -0.7, -0.2, -0.15, 1.4, 0.4, 0.45)
        for i in range(2):
            sb(f2, mask, s, 0.2 + i * 0.6, -2.0, -3.95, 0.4, 0.8 - 0.2 * i, 0.35)
            sb(f2, mask, s, 0.2 + i * 0.6, -0.7, -3.95, 0.4, 0.7, 0.35)
        kid(f2, (s * 2.0, -7.3, -3.9), (0, 0, s * 0.3)).box("rt_void", -0.1, 0, -0.15, 0.2, 2.0, 0.4)
    hat = head.add(Part("mane", (0, -7.2, 0), (0, 0, 0.16)))
    for i in range(14):
        a = i * 2 * math.pi / 14
        q = kid(hat, (math.sin(a) * 2.8, -0.5, -math.cos(a) * 2.8), (0.06, -a, 0))
        q.box(vel if i % 2 else vd, -1.3, -0.45, -2.9, 2.6, 0.7, 3.2)
        q.box(gold, -1.32, -0.5, -3.1, 2.64, 0.8, 0.4)
    drum(hat, vel, 3.4, -2.2, 1.8)
    drum(hat, gold, 3.5, -1.6, 0.8)
    drum(hat, vel, 3.1, -3.8, 1.8)
    drum(hat, vd, 2.6, -4.6, 1.0)
    kid(hat, (2.2, -1.6, -2.6), (0, -0.7, 0.78)).box("lp_eye", -0.7, -0.7, -0.3, 1.4, 1.4, 0.6)
    for i in range(3):
        f = hat.add(Part(f"plume{i}", (3.0, -2.4, 0.4 + i), (-0.5 - i * 0.35, 0, 0.5 + i * 0.25)))
        q = f
        for j in range(4):
            q.box("lp_joint", -0.12, -2.3, -0.12, 0.24, 2.5, 0.24)
            for s in (1, -1):
                for u in range(2):
                    kid(q, (0, -0.3 - u * 1.2, 0), (s * 0.7, 0, 0)).box(plum if (j + u + i) % 2 else W.dk(plum), -0.35, -2.1 + j * 0.2, -0.5, 0.7, 2.2 - j * 0.2, 1.0)
            q = kid(q, (0, -2.2, 0), (-0.30, 0, 0.06))
        lock(q, plum, (0, 0.2, 0), (-0.4, 0, 0), 1.0, 1.8, 0.5, up=True)
    for n, s in LR:
        for tag, y, z, pitch, out, ln in (("", -12.0, 0, -0.75, 0.55, 11), ("2", -8.6, -0.8, -1.05, 0.95, 9)):
            a = body.add(Part(f"arm{tag}_{n}", (s * (4.6 if not tag else 3.6), y, z), (pitch, 0, s * -out)))
            joint(a, "lp_joint", 0, 1.3)
            a.box(blk, -0.9, 0.8, -0.9, 1.8, ln - 2, 1.8, s < 0)
            a.box(blk, -1.1, ln * 0.4, -0.75, 2.2, ln * 0.35, 1.5, s < 0)
            A.skirt(a, vel, 2.6, 2.6, 0.4, 4.4, 2, lean=-0.10, alt=vd, hem=gold)
            joint(a, "lp_joint", ln - 0.4, 1.15)
            a.box(gold, -1.35, ln - 0.6, -0.25, 2.7, 0.5, 0.5)
            f = a.add(Part(f"arm{tag}_{n}_fore", (0, ln - 0.4, 0), (-0.9 if not tag else -0.5, 0, s * 0.35)))
            f.box(wood, -0.65, 0.8, -0.65, 1.3, ln - 2.4, 1.3, s < 0)
            f.box(wood, -0.85, 2.6, -0.55, 1.7, ln * 0.35, 1.1, s < 0)
            f.box(wood, -0.55, 2.6, -0.85, 1.1, ln * 0.35, 1.7, s < 0)
            frill(f, mask, 1.1, 1.6, 9, 0.6, 1.8, W.dk(mask))
            frill(f, mask, 0.9, 2.3, 8, 0.5, 1.3, W.dk(mask))
            joint(f, "lp_joint", ln - 1.8, 0.8)
            f.box(wood, -1.45, ln - 1.4, -0.55, 2.9, 1.5, 1.1, s < 0)
            for q in (-1.2, -0.4, 0.4, 1.2):                                          # jointed finger blades with strings
                g = kid(f, (q, ln, -0.2 + abs(q) * 0.2), (0.12 - abs(q) * 0.05, 0, -q * 0.05))
                g.box(wood, -0.26, 0, -0.26, 0.52, 1.7, 0.52)
                g.box("lp_joint", -0.32, 1.5, -0.32, 0.64, 0.4, 0.64)
                g.box(wood, -0.2, 1.9, -0.2, 0.4, 1.3, 0.4)
                g.box(gold, -0.12, 3.1, -0.14, 0.24, 1.0, 0.28)
                f.box(string, q - 0.08, ln + 2.6, -0.4 + abs(q) * 0.3, 0.16, 7.0 + 2 * abs(q), 0.16, s < 0)
            kid(f, (-s * 1.3, ln - 1.0, -0.4), (-0.5, 0, s * 0.5)).box(wood, -0.28, 0, -0.28, 0.56, 2.2, 0.56)
            if tag:
                f.box(gold, -3.4, ln + 9.0, -0.4, 6.8, 0.8, 0.8, s < 0)           # control bars
                f.box(gold, -0.4, ln + 9.0, -3.0, 0.8, 0.8, 6.0, s < 0)
                for x, zz in ((-3.4, 0), (3.4, 0), (0, -3.0), (0, 3.0)):
                    f.box("lp_joint", x - 0.55, ln + 8.8, zz - 0.55, 1.1, 1.2, 1.1)
    return root


# ---------------------------------------------------------------- the Swallowed Deep

def blob(p, mat, x, y, z, r, k=1.0):
    """A soft round lump: three crossed blocks."""
    for a, b, c in ((1, 0.66, 0.66), (0.66, 1, 0.66), (0.66, 0.66, 1)):
        p.box(mat, x - r * a, y - r * b * k, z - r * c, 2 * r * a, 2 * r * b * k, 2 * r * c)


def palecell():
    """One of the body's own guards: a soft white blob with a dark nucleus rolling about inside, soft feet all round."""
    pale, pd, nuc = "sd_pale", W.dk("sd_pale"), "sd_nucleus"
    root = Part("root")
    body = root.add(Part("body", (0, 24, 0)))
    drum(body, pd, 7.4, -1.6, 1.6)
    drum(body, pale, 7.6, -4.4, 3.0)
    drum(body, pale, 6.9, -7.2, 3.0)
    drum(body, pale, 5.8, -9.2, 2.2)
    drum(body, pale, 4.2, -10.4, 1.4)
    drum(body, pale, 2.4, -11.1, 1.0)
    for i in range(14):                                                       # lumps and folds pushing out of the skin
        a = i * 2.4
        y = -2.4 - (i * 5 % 7) * 1.05
        r = 7.0 - max(0, (-y - 5.0)) * 0.55
        if abs(math.sin(a)) < 0.45 and math.cos(a) > 0:
            continue
        blob(kid(body, (math.sin(a) * r * 0.92, y, -math.cos(a) * r * 0.92), (0.3 * (i % 3), a, 0)), pd if i % 3 == 0 else pale, 0, 0, 0, 1.1 + (i % 4) * 0.35)
    core = body.add(Part("core", (0.4, -5.2, -5.6)))                             # a lobed nucleus pressed against the wall, looking like an eye
    core.box(pd, -3.0, -2.6, -1.4, 6.4, 5.4, 1.4)
    blob(core, nuc, -0.9, -0.5, -1.4, 1.9)
    blob(core, nuc, 1.4, 0.7, -1.5, 1.5)
    blob(core, nuc, 1.0, -1.3, -1.2, 1.1)
    core.box("rt_void", -1.5, -1.0, -3.4, 1.3, 1.1, 0.4)
    core.box("glint", -1.7, -1.4, -3.6, 0.5, 0.5, 0.4)
    for i in range(6):
        a = i * math.pi / 3
        kid(core, (math.sin(a) * 2.8, -math.cos(a) * 2.4, -1.3), (0, 0, a)).box(pale, -1.4, -0.5, -0.7, 2.8, 1.0, 1.4)     # lids round it
    for i in range(7):                                                        # granules showing through
        a = i * 0.9 + 0.8
        kid(body, (math.sin(a) * 6.6, -3.6 - (i * 3 % 5) * 0.9, math.cos(a) * 6.4), (0.4, a, 0.5)).box(nuc, -0.45, -0.45, -0.7, 0.9, 0.9, 1.2)
    for i, (x, y, z, r) in enumerate(((4.8, -8.0, 2.2, 1.4), (-5.6, -6.6, -3.0, 1.2), (2.0, -9.8, 3.0, 1.1), (-3.2, -9.0, 3.6, 1.6), (6.6, -3.6, -2.6, 1.2))):
        w = body.add(Part(f"bud{i}", (x, y, z), (0.3 * i, 0.5 * i, 0)))
        blob(w, pale, 0, 0, 0, r * 1.25)
        blob(w, nuc, 0, -r * 0.6, 0, r * 0.65)
    for i in range(6):                                                                # feelers on top
        a = i * math.pi / 3 + 0.3
        t = body.add(Part(f"villus{i}", (4.6 * math.cos(a), -8.4, 4.6 * math.sin(a)), (0.5 * math.sin(a), 0, 0.5 * math.cos(a))))
        t.box(pale, -0.65, -1.0, -0.65, 1.3, 1.3, 1.3)
        t.box(pale, -0.42, -2.2, -0.42, 0.84, 1.4, 0.84)
        q = kid(t, (0, -2.1, 0), (0.35 * (-1) ** i, 0, 0.3))
        q.box(pale, -0.3, -1.4, -0.3, 0.6, 1.5, 0.6)
        blob(q, nuc, 0, -1.8, 0, 0.7)
    for name, x, z in (("fl", 5, -5), ("fr", -5, -5), ("bl", 5, 5), ("br", -5, 5)):
        lg = root.add(Part(f"leg_{name}", (x, 21.6, z)))
        sx, sz = (1 if x > 0 else -1), (1 if z > 0 else -1)
        drum(lg, pale, 2.5, -0.4, 1.6)
        drum(lg, pd, 2.8, 1.1, 1.3)
        for i in range(3):                                                    # pseudopods spreading on the floor
            q = kid(lg, (0, 1.7, 0), (0, math.atan2(sx, sz) + (i - 1) * 0.6, 0))
            q.box(pale, -0.9, -0.5, 1.4, 1.8, 1.2, 2.2)
            q.box(pale, -0.6, -0.1, 3.4, 1.2, 0.8, 1.2 + 0.4 * (i % 2))
    return root


def tentacle(parent, name, pivot, rot, lens, w0, mats, curl, side=0.0, hook="sd_tooth"):
    """A tapering chain of ringed muscle with suckers on the inside; returns the last link."""
    p, pv, rt = parent, pivot, rot
    n = len(lens)
    for i, ln in enumerate(lens):
        w = w0 * (1 - 0.7 * i / n)
        w2 = w0 * (1 - 0.7 * (i + 1) / n)
        q = p.add(Part(name if i == 0 else f"{name}_{i}", pv, rt))
        m = mats[i % len(mats)]
        joint(q, m, 0, w * 0.56)
        drum(q, m, w * 0.52, 0, ln * 0.55)
        drum(q, m, (w + w2) * 0.25, ln * 0.45, ln * 0.6)
        for k in range(3):                                                    # muscle rings
            r = w * 0.56 - (w - w2) * 0.16 * k
            drum(q, mats[-1] if k % 2 == 0 else W.dk(m), r, ln * (0.12 + 0.3 * k), ln * 0.10)
            kid(q, (0, ln * (0.24 + 0.3 * k), -r * 0.95), (0, 0, 0.78)).box(hook or "sd_pale", -w * 0.15, -w * 0.15, -w * 0.12, w * 0.3, w * 0.3, w * 0.24)
        kid(q, (w * 0.42, ln * 0.1, w * 0.2), (0.05, 0, 0.06)).box("sd_vein", -w * 0.09, 0, -w * 0.09, w * 0.2, ln * 0.8, w * 0.2)
        p, pv, rt = q, (0, ln, 0), (curl, 0, side)
    if hook:
        for i in range(3):
            a = i * 2 * math.pi / 3
            q = kid(p, (math.sin(a) * 0.35, lens[-1] * 0.8, math.cos(a) * 0.35), (math.cos(a) * -0.25, 0, math.sin(a) * 0.25))
            q.box(hook, -0.35, 0, -0.35, 0.7, lens[-1] * 0.35, 0.7)
            kid(q, (0, lens[-1] * 0.32, 0), (math.cos(a) * 0.5, 0, -math.sin(a) * 0.5)).box(hook, -0.2, 0, -0.2, 0.4, lens[-1] * 0.3, 0.4)
    return p


def lashworm():
    """A parasite that has bitten into the floor and stayed: ringed neck, a round mouth of hooks, two long lashes."""
    fl, dk, bile, tooth = "sd_flesh", "sd_dark", "sd_bile", "sd_tooth"
    root = Part("root")
    body = root.add(Part("body", (0, 24, 0)))
    drum(body, dk, 5.6, -2.0, 2.0)
    drum(body, fl, 4.8, -3.4, 1.6)
    drum(body, fl, 4.0, -4.8, 1.6)
    for i in range(10):                                                       # skin folds and blisters round the base
        a = i * math.pi / 5
        q = kid(body, (math.sin(a) * 4.6, -2.2, math.cos(a) * 4.6), (math.cos(a) * 0.5, 0, -math.sin(a) * 0.5))
        blob(q, dk if i % 2 else fl, 0, 0, 0, 1.3)
        if i % 3 == 0:
            blob(q, bile, 0, -1.0, 0, 0.6)
    for i in range(6):
        a = i * math.pi / 3
        r = body.add(Part(f"root{i}", (4.4 * math.cos(a), -1.4, 4.4 * math.sin(a)), (0, -a, 0.35)))
        r.box(dk, 0, -0.9, -1.0, 2.6, 1.8, 2.0)
        r.box(dk, 2.4, -0.7, -0.75, 2.0, 1.4, 1.5)
        q = kid(r, (4.2, 0, 0), (0, 0.4 * (-1) ** i, 0.25))
        q.box(tooth, 0, -0.4, -0.4, 1.6, 0.8, 0.8)
        q.box(tooth, 1.4, -0.2, -0.2, 1.0, 0.5, 0.4)
        r.box("sd_vein", 0.4, -1.1, -0.2, 3.4, 0.4, 0.4)
    neck = body.add(Part("neck", (0, -4.0, 0), (0.18, 0, 0)))
    p, y = neck, 0
    for i, (w, ln, bend) in enumerate(((5.6, 6.0, 0), (5.0, 5.6, -0.35), (4.4, 5.2, 0.15))):
        q = neck if i == 0 else p.add(Part(f"neck{i + 1}", (0, -y, 0), (bend, 0, 0)))
        joint(q, fl, 0, w * 0.5)
        for k in range(4):                                                    # swollen rings with deep creases
            h = ln / 4
            drum(q, fl, w * 0.54, -ln + k * h + h * 0.12, h * 0.8)
            drum(q, dk, w * 0.46, -ln + k * h - 0.1, h * 0.35)
        for k in range(3):                                                    # lit pores in front, short spines behind
            kid(q, (0, -ln * (0.2 + 0.3 * k), -w * 0.55), (0, 0, 0.78)).box(bile, -0.6, -0.6, -0.25, 1.2, 1.2, 0.6)
            for s in (1, -1):
                blob(kid(q, (s * w * 0.36, -ln * (0.3 + 0.25 * k), -w * 0.42)), bile if k == 1 else dk, 0, 0, 0, 0.5)
                A.shard(q, tooth, (s * w * 0.3, -ln * (0.15 + 0.3 * k), w * 0.45), (-1.0, 0, s * 0.5), 0.5, 1.7)
        kid(q, (w * 0.5, 0, 0.4), (0, 0, 0.05)).box("sd_vein", -0.25, -ln, -0.3, 0.6, ln, 0.6)
        kid(q, (-w * 0.5, 0, -0.6), (0, 0, -0.05)).box("sd_vein", -0.35, -ln, -0.3, 0.6, ln, 0.6)
        p, y = q, ln
    head = p.add(Part("head", (0, -y, 0), (0.75, 0, 0)))
    joint(head, fl, 0, 2.5)
    drum(head, fl, 3.0, -2.6, 2.8)
    drum(head, fl, 3.6, -4.8, 2.6)
    drum(head, "socket", 2.9, -5.1, 0.6)
    for i in range(12):                                                       # lips, and two inner rows of teeth spiralling down the throat
        a = i * math.pi / 6
        q = kid(head, (math.sin(a) * 3.3, -5.1, math.cos(a) * 3.3), (0, a, 0))
        q.box(dk if i % 2 else fl, -1.0, -0.7, -0.6, 2.0, 1.4, 1.3)
        A.shard(q, tooth, (0, -0.2, -0.7), (0.5, 0, 0), 0.5, 1.5)
        A.shard(q, tooth, (0, 0.2, -1.6), (0.7, 0, 0), 0.4, 1.0)
    drum(head, bile, 1.4, -5.3, 0.4)
    for i in range(6):                                                        # a ring of small dull eyes
        a = i * math.pi / 3
        q = kid(head, (math.sin(a) * 3.6, -3.2, math.cos(a) * 3.6), (0, a, 0))
        q.box("socket", -0.7, -0.6, -0.3, 1.4, 1.2, 0.6)
        q.box(bile, -0.4, -0.4, -0.05, 0.8, 0.8, 0.5)
    for i in range(6):                                                                 # hooks round the mouth
        a = i * math.pi / 3 + 0.5
        nm = {1: "claw_l", 4: "claw_r"}.get(i, f"hook{i}")
        h = head.add(Part(nm, (3.0 * math.cos(a), -5.0, 3.0 * math.sin(a)), (0.45 * math.sin(a) * -1, 0, 0.45 * math.cos(a))))
        h.box(dk, -0.8, -0.8, -0.8, 1.6, 1.4, 1.6)
        h.box(tooth, -0.6, -2.4, -0.6, 1.2, 1.8, 1.2)
        q = kid(h, (0, -2.2, 0), (0.45 * math.sin(a), 0, -0.45 * math.cos(a)))
        q.box(tooth, -0.45, -1.6, -0.45, 0.9, 1.8, 0.9)
        q = kid(q, (0, -1.5, 0), (0.5 * math.sin(a), 0, -0.5 * math.cos(a)))
        q.box(tooth, -0.27, -1.4, -0.27, 0.54, 1.5, 0.54)
    for n, s in LR:
        tentacle(body, f"arm_{n}", (s * 3.6, -4.0, -1.0), (-2.2, 0, s * 0.75), (6, 6, 5.5, 5, 4), 2.0, (fl, fl, dk), 0.42, s * -0.1)
    return root


def ghorrum():
    """A heart the size of a house, grown into the floor of whatever swallowed the gate. Cut vessels stand up out of
    it like chimneys, its valves open into a mouth, two arteries have learned to hit. The glow is fever."""
    fl, fd, dk, vein, art, glow, tooth = "sd_flesh", W.dk("sd_flesh"), "sd_dark", "sd_vein", "sd_artery", "sd_glow", "sd_tooth"
    root = Part("root")
    body = root.add(Part("body", (0, 24, 0)))
    core = body.add(Part("core", (0, -15, 0), (0, 0, 0.12)))
    hull(core, fl, 17.0, 9.4, 14.4, x=0.2, y=-3.4, z=-7.2)                       # stacked, off-centre lobes: a real heart is lopsided
    hull(core, fl, 19.0, 9.0, 12.4, y=-1.0, z=-6.2)
    hull(core, fl, 15.4, 7.6, 12.8, y=3.6, z=-6.4)
    hull(core, fl, 11.6, 6.0, 10.4, y=8.0, z=-5.2)
    hull(core, fl, 7.0, 5.4, 7.0, x=0.2, y=12.0, z=-3.5)
    for x, y, z, r in ((-6.4, -7.6, -0.4, 4.2), (-8.0, -5.4, 0.6, 3.2), (6.6, -7.2, -0.6, 4.0), (8.2, -5.6, 0.8, 3.0), (-3.4, -8.6, 2.4, 3.0), (3.0, -8.4, 3.0, 3.0)):
        blob(core, dk, x, y, z, r, 0.9)                                         # auricles, crinkled at the edge
    for s in (1, -1):
        for i in range(6):
            a = -0.6 + i * 0.5
            blob(kid(core, (s * (7.4 + math.cos(a) * 3.0), -6.4 - math.sin(a) * 3.0, -1.8 + (i % 2) * 2.6)), fd if i % 2 else dk, 0, 0, 0, 1.3)
    for r in range(6):                                                        # bands of muscle spiralling round to the point
        n = 9
        for i in range(n):
            a = i * 2 * math.pi / n + r * 0.35
            if math.cos(a) > 0.80 and r in (1, 2):
                continue                                                      # leave the valve open
            y = -4.4 + r * 2.9
            rx = (9.0, 9.5, 8.4, 6.6, 4.8, 3.3)[r]
            q = kid(core, (math.sin(a) * rx, y, -math.cos(a) * rx * 0.76), (0, -a, 0.42))
            q.box(fd if (i + r) % 2 else fl, -rx * 0.36, -1.0, -0.55, rx * 0.72, 1.7, 1.2)

    def vessel(x0, y0, pts, z, m, w):                                          # a branching vessel laid over the front or side
        q = kid(core, (x0, y0, z), (0, 0, 0))
        for rz, l in pts:
            q = kid(q, (0, 0, 0), (0, 0, rz))
            q.box(m, -w / 2, 0, -w * 0.45, w, l + w * 0.3, w * 0.9)
            t = kid(q, (0, l * 0.6, 0), (0, 0, 0.8 if rz < 0 else -0.8))
            t.box(m, -w * 0.32, 0, -w * 0.3, w * 0.64, l * 0.6, w * 0.7)
            q = kid(q, (0, l, 0.12 * l), (0.12, 0, 0))
            w *= 0.86
    vessel(-6.2, -7.0, ((-0.05, 4.2), (0.35, 4.0), (-0.5, 4.0), (0.1, 3.6)), -7.7, vein, 1.5)
    vessel(5.6, -7.0, ((0.1, 4.0), (-0.25, 4.2), (0.5, 3.6), (0.2, 3.0)), -7.8, art, 1.4)
    vessel(1.4, 2.6, ((0.2, 3.2), (-0.4, 3.0), (0.3, 2.6)), -6.9, vein, 1.1)
    for s in (1, -1):
        for i in range(3):
            q = kid(core, (s * (9.4 - i * 0.6), -3.0 + i * 3.4, -4.0), (0.35 * (i - 1), s * 0.1, 0))
            q.box(vein if i % 2 else art, -0.5, -0.5, 0, 1.1, 1.0, 4.4)
            kid(q, (0, 0, 4.0), (0.6 * (-1) ** i, 0, 0)).box(vein if i % 2 else art, -0.45, -0.4, 0, 0.9, 0.8, 3.6)
    for (x, y, z, rz, l) in ((-3.2, -7.2, -7.7, 0.3, 3.2), (3.9, 2.4, -6.9, -0.3, 4.4), (-6.2, 3.6, -6.8, 1.3, 3.0), (-1.2, 6.6, -5.9, 0.2, 3.2)):
        kid(core, (x, y, z), (0, 0, rz)).box(glow, -0.35, 0, -0.25, 0.7, l, 0.6)
        kid(core, (x, y + l * 0.4, z), (0, 0, rz + 0.8)).box(glow, -0.22, 0, -0.2, 0.44, l * 0.5, 0.5)
    for s in (1, -1):
        kid(core, (s * 9.4, -3.6, -1.0), (0.3, 0, 0)).box(glow, -0.3, 0, -0.35, 0.6, 4.4, 0.7)
    for i in range(8):                                                        # fat and boils
        a = i * 0.8 + 0.4
        blob(kid(core, (math.sin(a) * 8.6, -2.6 + (i * 3 % 5) * 1.6, math.cos(a) * 6.4 + 0.6)), tooth if i % 3 == 0 else "sd_pale", 0, 0, 0, 0.8 + 0.2 * (i % 3))
    fev = core.add(Part("f2_fever", (0, 0, 0)))                                         # phase two: it splits and shines
    for (x, y, z, rz, l) in ((-7.6, -4.4, -7.6, -1.4, 4.4), (-3.8, -4.0, -7.9, 0.2, 5.4), (3.2, 4.0, -7.1, -1.3, 3.8), (6.6, -7.4, -7.8, 0.15, 5.0), (-3.8, 5.4, -6.7, -0.3, 4.2), (0.6, 7.4, -5.7, 0.15, 4.8), (3.4, -8.0, -7.4, 0.6, 3.6)):
        q = kid(fev, (x, y, z), (0, 0, rz))
        q.box(glow, -0.5, 0, -0.4, 1.0, l * 0.55, 0.9)
        kid(q, (0, l * 0.5, 0), (0, 0, 0.5)).box(glow, -0.35, 0, -0.3, 0.7, l * 0.5, 0.8)
        kid(q, (0, l * 0.3, 0), (0, 0, -0.9)).box(glow, -0.25, 0, -0.25, 0.5, l * 0.4, 0.7)
    for s in (1, -1):
        for i in range(2):
            kid(fev, (s * 9.6, -2.4 + i * 3.4, -3.6), (0.3 * (-1) ** i, 0, 0)).box(glow, -0.4, -0.45, 0, 0.8, 0.9, 7.0)
    mouth = core.add(Part("head", (0, -2.6, -6.6)))                                      # the valve: a mouth that beats
    mouth.box("socket", -3.4, -3.0, -1.7, 6.8, 6.4, 1.9)
    mouth.box(glow, -2.0, -1.6, -1.95, 4.0, 3.8, 0.5)
    for i in range(12):                                                       # a thick lip in folds, needle teeth turned in
        a = i * math.pi / 6
        q = kid(mouth, (math.sin(a) * 4.0, 0.2 - math.cos(a) * 3.7, -1.2), (0, 0, a))
        q.box(dk if i % 2 else fd, -1.25, -1.0, -1.0, 2.5, 2.0, 1.9)
        if i % 2 == 0:
            A.shard(q, tooth, (0, 0.6, -0.8), (math.pi + 0.3, 0, 0), 0.6, 1.9)
    for i in range(4):                                                        # cords stretched across the throat
        kid(mouth, (-1.8 + i * 1.2, -2.6, -2.0), (0, 0, 0.12 * (-1) ** i)).box("sd_pale", -0.15, 0, -0.15, 0.3, 5.2, 0.3)
    for i, (nm, x, y, r) in enumerate((("claw_l", 3.2, 0, 1), ("claw_r", -3.2, 0, -1))):
        c = mouth.add(Part(nm, (x, y, -1.4), (0, r * 0.3, 0)))
        for j in range(3):
            side_box(c, fl if j % 2 else fd, -r, -0.4, -3.5 + j * 2.35, -1.3 - 0.2 * (j == 1), 2.4 + 0.5 * (j == 1), 2.3, 1.7 + 0.2 * (j == 1))
        for q in (-2.8, -1.2, 0.4, 2.0):
            side_box(c, tooth, -r, 2.0, q, -1.3, 1.1, 1.0, 0.9)
            side_box(c, tooth, -r, 2.9, q + 0.2, -1.2, 0.9, 0.6, 0.6)
    jaw = mouth.add(Part("jaw", (0, 3.0, -1.2), (0.1, 0, 0)))
    hull(jaw, fl, 6.4, 2.6, 2.2, y=0.7, z=-1.6)
    for x in (-2.4, -1.2, 0, 1.2, 2.4):
        A.shard(jaw, tooth, (x, -0.2, -0.9), (0.1, 0, x * 0.05), 0.8, 2.2 - abs(x) * 0.2)
    # great vessels, cut off above
    for i, (x, z, w, ln, rz, rx, m) in enumerate(((-1.0, 0.6, 5.4, 9, -0.12, 0.05, art), (4.8, 1.4, 4.2, 8, 0.4, 0.1, vein), (-6.0, 1.0, 3.8, 7, -0.5, 0.0, vein), (1.8, 3.6, 3.4, 10, 0.15, -0.3, art))):
        v = core.add(Part(f"vessel{i}", (x, -9.0, z), (rx, 0, rz)))
        joint(v, m, 0, w * 0.6)
        drum(v, m, w * 0.52, -ln, ln + 1)
        for k in range(3):
            drum(v, dk if k % 2 == 0 else W.dk(m), w * 0.58, -ln * (0.25 + 0.27 * k), 0.8)
        kid(v, (w * 0.5, 0, 0), (0, 0, 0.04)).box(vein if m == art else art, -0.35, -ln * 0.9, -0.4, 0.8, ln * 0.9, 0.8)
        v2 = v.add(Part(f"vessel{i}_top", (0, -ln + 0.4, 0), (rx * 0.8, 0, rz * 1.3)))
        joint(v2, m, 0, w * 0.5)
        drum(v2, m, w * 0.46, -ln * 0.7, ln * 0.75)
        drum(v2, "socket", w * 0.34, -ln * 0.7 - 0.75, 0.3)
        drum(v2, glow, w * 0.26, -ln * 0.7 - 0.95, 0.35)
        for k in range(8):                                                    # a ragged, cut rim
            a = k * math.pi / 4
            kid(v2, (math.sin(a) * w * 0.44, -ln * 0.7, math.cos(a) * w * 0.44), (0, a, 0)).box(dk, -w * 0.19, -0.9 - (k * 3 % 4) * 0.35, -0.4, w * 0.38, 1.6 + (k * 3 % 4) * 0.35, 0.8)
        for k in range(2):
            lock(v2, glow, (math.sin(k * 3.0 + i) * w * 0.5, -ln * 0.65, math.cos(k * 3.0 + i) * w * 0.5), (0, 0, 0), 0.7, 3.4 + k, 0.5)
    for i in range(9):                                                                   # roots into the floor
        a = i * 2 * math.pi / 9 + 0.2
        r = body.add(Part(f"root{i}", (3.6 * math.cos(a), -4.0, 3.6 * math.sin(a)), (0, -a, 0.24 + 0.05 * (i % 3))))
        w = 3.0 - (i % 3) * 0.5
        m = vein if i % 3 == 0 else dk
        r.box(m, 0, -w * 0.5, -w * 0.36, 7, w, w * 0.72)
        r.box(m, 0, -w * 0.36, -w * 0.5, 7, w * 0.72, w)
        for k in range(3):
            r.box(W.dk(m), 1.2 + k * 2.0, -w * 0.56, -w * 0.4, 0.7, w * 1.1, w * 0.8)
        r2 = r.add(Part(f"root{i}_b", (6.8, 0, 0), (0, 0.4 * (1 if i % 2 else -1), 0.1)))
        blob(r2, m, 0, 0, 0, w * 0.5)
        r2.box(m, 0, -w * 0.38, -w * 0.38, 4.0, w * 0.76, w * 0.76)
        for s in (1, -1):                                                     # forks and thin ends gripping the floor
            q = kid(r2, (3.6, 0, s * w * 0.12), (0, -s * 0.35, 0.04))
            q.box(m, 0, -w * 0.26, -w * 0.24, 2.8, w * 0.52, w * 0.48)
            q.box(m, 2.6, -w * 0.12, -w * 0.13, 2.2, w * 0.3, w * 0.26)
    drum(body, dk, 7.6, -1.8, 1.8)
    drum(body, fd, 6.2, -3.4, 1.8)
    for i in range(8):
        a = i * math.pi / 4 + 0.2
        blob(kid(body, (math.sin(a) * 6.0, -2.4, math.cos(a) * 6.0)), fl if i % 2 else dk, 0, 0, 0, 1.5 + 0.3 * (i % 3))
    for n, s in LR:                                                                      # the arteries that hit
        tentacle(body, f"arm_{n}", (s * 9.0, -16.0, -1.0), (-0.5, 0, s * -1.5), (7, 7, 7, 6.5, 6, 5), 3.8, (art, art, dk), -0.3, s * 0.42)
    return root


MOBS = [
    ("plinthguard", plinthguard, (128, 64), False, 9, 10),
    ("calliper", calliper, (64, 64), False, 11, 14),
    ("orvane", orvane, (128, 128), False, 6, 0),
    ("urnling", urnling, (64, 64), False, 13, 16),
    ("gilt_warden", gilt_warden, (128, 64), False, 7, 6),
    ("merrakhen", merrakhen, (128, 128), False, 5, 0),
    ("stringling", stringling, (64, 64), False, 8, 4),
    ("understudy", understudy, (64, 64), False, 8, 6),
    ("corvelle", corvelle, (128, 128), False, 5.5, 0),
    ("palecell", palecell, (64, 64), False, 13, 18),
    ("lashworm", lashworm, (64, 64), False, 9, 12),
    ("ghorrum", ghorrum, (128, 128), False, 6, 8),
]
