"""The monsters of the second four den gates (DESIGN-DOCUMENT §9e): the Drafted Halls' Plinthguard, Calliper and
Orvane; the Relic Tomb's Urnling, Gilt Warden and Merrakhen; the Last Playhouse's Stringling, Understudy and
Corvelle; the Swallowed Deep's Palecell, Lashworm and Ghorrum.

Not run on its own: tools/mobs/wave.py imports this after den_beasts and appends MOBS. Part names are the ones
WaveModel animates (see wave.py).
"""
from __future__ import annotations

import math

import wave as W
from den_beasts import side_box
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
    """A ball joint, drawn as a cube a little wider than the limb."""
    p.box(mat, -r, y - r, -r, 2 * r, 2 * r, 2 * r)


# ---------------------------------------------------------------- the Drafted Halls

def plinthguard():
    """A mason's guard put together out of what was left of the building: a capital for shoulders, a keystone for a
    face, column drums for arms and two foundation blocks for fists. Chalk marks still show which piece goes where."""
    root, body, head, la, ra = W.biped(9, 13, 13, 8, 11, 4.4, "dh_stone", "dh_stone", "dh_dark", 0.12)
    la.pivot, ra.pivot = (10.6, -11.0, -0.4), (-10.6, -11.0, -0.4)
    la.rot, ra.rot = (0, 0, -0.08), (0, 0, 0.08)
    body.box("dh_dark", -5.4, -4.4, -4.4, 10.8, 5.0, 8.8)
    body.box("dh_stone", -9.2, -14.6, -5.2, 18.4, 3.2, 10.4)                    # capital
    body.box("dh_dark", -8.0, -11.6, -4.7, 16.0, 1.6, 9.4)
    for s in (1, -1):
        side_box(body, "dh_stone", s, 7.0, -11.8, -5.4, 2.8, 3.2, 10.8)          # its rolled ends
        side_box(body, "dh_line", s, 1.6, -8.8, -4.1, 3.0, 0.5, 0.3)             # chalk ticks
        side_box(body, "dh_line", s, 4.2, -8.8, -4.1, 0.5, 2.4, 0.3)
    body.box("dh_brass", -2.0, -7.2, -4.7, 4.0, 4.0, 1.0)                        # brass boss over the works
    body.box("dh_lens", -1.0, -6.2, -5.0, 2.0, 2.0, 0.5)
    head.pivot = (0, -11.2, 0)
    head.box("dh_stone", -4.2, -8.6, -7.0, 8.4, 7.6, 6.6)
    head.box("dh_stone", -5.0, -10.4, -7.4, 10.0, 2.2, 7.4)                      # wider at the top, like a keystone
    head.box("dh_dark", -4.5, -6.6, -7.6, 9.0, 1.5, 3.0)                         # brow
    head.box("dh_lens", -2.9, -5.1, -7.3, 5.8, 1.1, 0.5)
    head.box("dh_dark", -2.8, -2.6, -7.8, 5.6, 2.0, 2.6)
    for a, s in ((la, 1), (ra, -1)):
        a.box("dh_dark", -2.7, 1.0, -2.7, 5.4, 1.2, 5.4, s < 0)
        a.box("dh_dark", -2.7, 5.0, -2.7, 5.4, 1.2, 5.4, s < 0)
        fist = a.add(Part(f"hand_{'l' if s > 0 else 'r'}", (0, 9.6, 0), (-0.25, 0, 0)))
        fist.box("dh_stone", -3.6, 0, -4.0, 7.2, 6.4, 8.0, s < 0)
        fist.box("dh_dark", -3.9, 1.0, -4.3, 7.8, 1.2, 8.6, s < 0)
        fist.box("dh_line", -1.8, 3.4, -4.15, 3.6, 0.5, 0.3, s < 0)
        fist.box("dh_line", -0.3, 2.6, -4.15, 0.5, 2.6, 0.3, s < 0)
    for lg in root.children:
        if lg.name.startswith("leg_"):
            lg.box("dh_stone", -3.6, 0.6, -3.6, 7.2, 2.4, 7.2)
            lg.box("dh_dark", -3.8, 5.6, -4.0, 7.6, 2.4, 8.0)
    return root


def calliper():
    """A drafting tool that walks: four needle legs under a brass hinge, one lens, and a pair of measuring jaws that
    open to exactly the width of your neck."""
    root = Part("root")
    body = root.add(Part("body", (0, 11, 0)))
    body.box("dh_brass", -2.6, -3.0, -2.6, 5.2, 5.2, 5.2)
    body.box("dh_steel", -3.1, -1.6, -1.4, 6.2, 2.4, 2.8)
    body.box("dh_brass", -0.8, -7.6, -0.8, 1.6, 4.8, 1.6)                        # the thumb grip
    body.box("dh_steel", -1.3, -8.6, -1.3, 2.6, 1.4, 2.6)
    for k in range(3): body.box("dh_brass", -1.1, -6.8 + k * 1.3, -1.1, 2.2, 0.5, 2.2)
    scale = body.add(Part("tail1", (0, -1.2, 2.4), (0.5, 0, 0)))                 # a trailing measuring tape
    scale.box("dh_paper", -0.9, -0.15, 0, 1.8, 0.3, 4.4)
    s2 = scale.add(Part("tail2", (0, 0, 4.2), (-0.5, 0, 0)))
    s2.box("dh_paper", -0.9, -0.15, 0, 1.8, 0.3, 4.4)
    s3 = s2.add(Part("tail3", (0, 0, 4.2), (-0.35, 0, 0)))
    s3.box("dh_paper", -0.9, -0.15, 0, 1.8, 0.3, 3.4)
    s3.box("dh_brass", -1.1, -0.3, 3.2, 2.2, 0.6, 0.7)
    head = body.add(Part("head", (0, -1.4, -2.6)))
    head.box("dh_steel", -2.1, -2.1, -2.4, 4.2, 4.2, 2.6)
    head.box("dh_brass", -2.5, -2.5, -1.8, 5.0, 5.0, 1.0)
    head.box("dh_lens", -1.4, -1.4, -2.8, 2.8, 2.8, 0.6)
    for n, s in LR:
        c = head.add(Part(f"claw_{n}", (s * 1.8, 1.8, -1.4), (0.35, s * -0.35, 0)))
        c.box("dh_brass", -0.8, -0.8, -1.2, 1.6, 1.6, 2.0, s < 0)
        c.box("dh_steel", -0.45, -0.6, -6.4, 0.9, 1.2, 5.6, s < 0)
        t = c.add(Part(f"claw_{n}_tip", (0, 0, -6.2), (0, s * 0.8, 0)))
        t.box("dh_steel", -0.4, -0.5, -3.4, 0.8, 1.0, 3.6, s < 0)
        t.box("dh_line", -0.25, -0.25, -4.2, 0.5, 0.5, 0.9, s < 0)
    for name, s, zz in (("fl", 1, -1), ("fr", -1, -1), ("bl", 1, 1), ("br", -1, 1)):
        lg = root.add(Part(f"leg_{name}", (s * 2.4, 10.4, zz * 2.0), (0, s * -zz * 0.6, 0)))
        up = lg.add(Part(f"leg_{name}_up", (0, 0, 0), (0, 0, -s * 0.75)))
        side_box(up, "dh_brass", s, -0.4, -0.9, -0.9, 1.8, 1.8, 1.8)
        side_box(up, "dh_steel", s, 0.8, -0.55, -0.55, 6.6, 1.1, 1.1)
        side_box(up, "dh_brass", s, 6.6, -0.85, -0.85, 1.7, 1.7, 1.7)
        lo = up.add(Part(f"leg_{name}_low", (s * 7.4, 0, 0), (0, 0, s * 0.55)))
        lo.box("dh_steel", -0.6, 0.4, -0.6, 1.2, 9.0, 1.2, s < 0)
        lo.box("dh_brass", -0.8, 8.8, -0.8, 1.6, 1.6, 1.6, s < 0)
        lo.box("dh_steel", -0.3, 10.2, -0.3, 0.6, 8.6, 0.6, s < 0)
    return root


def orvane():
    """The last draftsman: thin, stooped and four blocks tall, blueprint robes trailing on the floor, a mask that is
    all lens, rolled plans on the back, and a compass as tall as itself for a staff. Set squares circle it."""
    root, body, head, la, ra = W.biped(13, 15, 8.4, 5.0, 14, 2.6, "dh_plan_dk", "dh_dark", "dh_brass", 0.16)
    body.box("dh_plan", -5.0, -15.6, -3.2, 10.0, 7.0, 6.4)                       # mantle
    body.box("dh_brass", -5.3, -9.0, -3.4, 10.6, 0.9, 6.8)
    body.box("dh_brass", -4.5, -1.8, -2.9, 9.0, 1.8, 5.8)                        # belt of tools
    for x, h in ((-3.4, 3.4), (-1.6, 2.4), (2.2, 4.0)): body.box("dh_steel", x, -0.6, -3.5, 0.9, h, 0.7)
    body.box("dh_line", -0.3, -15.0, -3.35, 0.6, 5.6, 0.3)
    body.box("dh_line", -3.6, -12.6, -3.35, 7.2, 0.5, 0.3)
    for i, (x, z, a) in enumerate(((0, -2.4, -0.10), (3.6, 0, 0), (-3.6, 0, 0), (0, 2.4, 0.16))):   # robe panels
        p = body.add(Part(f"robe{i}", (x, -0.4, z), (a - 0.16 if z else -0.16, 0, (-0.12 if x > 0 else 0.12) if x else 0)))
        if z:
            p.box("dh_plan", -3.8, 0, -0.4, 7.6, 12.6, 0.8)
            p.box("dh_line", -3.0, 10.6, -0.55 if z < 0 else 0.3, 6.0, 0.5, 0.3)
            p.box("dh_line", -2.0, 2.0, -0.55 if z < 0 else 0.3, 0.5, 7.0, 0.3)
        else:
            p.box("dh_plan_dk", -0.4, 0, -2.8, 0.8, 12.0, 5.6)
    for i, (x, r) in enumerate(((-3.2, -0.35), (0.2, 0.05), (3.4, 0.4))):          # rolled plans on the back
        q = body.add(Part(f"scroll{i}", (x, -7, 3.8), (0.12, 0, r)))
        q.box("dh_paper", -1.2, -12, -1.2, 2.4, 14, 2.4)
        q.box("dh_brass", -1.4, -8.4, -1.4, 2.8, 0.9, 2.8)
    head.box("dh_plan_dk", -1.4, -2.6, -1.4, 2.8, 3.2, 2.8)
    head.box("dh_plan", -3.6, -9.4, -3.6, 7.2, 7.4, 7.2)                          # hood
    head.box("dh_plan", -2.4, -10.6, -1.6, 4.8, 1.4, 6.0)
    head.box("dh_brass", -2.7, -8.2, -4.4, 5.4, 5.4, 1.2)
    head.box("dh_lens", -1.8, -7.3, -4.9, 3.6, 3.6, 0.7)
    head.box("dh_steel", -1.0, -6.5, -5.8, 2.0, 2.0, 1.2)
    head.box("dh_lens", -0.6, -6.1, -6.1, 1.2, 1.2, 0.5)
    beard = head.add(Part("jaw", (0, -2.6, -3.6), (0.1, 0, 0)))                    # a beard of measuring tapes
    for x, l in ((-2.2, 6), (-0.9, 9), (0.5, 7.4), (1.8, 5)): beard.box("dh_paper", x, 0, -0.3, 0.9, l, 0.4)
    halo = head.add(Part("mane", (0, -6, 3.4)))                                    # a protractor behind the head
    for i in range(7):
        a = math.pi * i / 6
        r = halo.add(Part(f"halo{i}", (0, 0, 0), (0, 0, a - math.pi / 2)))
        r.box("dh_brass", -1.9, -9.6, -0.3, 3.8, 1.2, 0.7)
        r.box("dh_line", -0.25, -11.4, -0.1, 0.5, 1.8, 0.3)
    for a, s in ((la, 1), (ra, -1)):
        a.box("dh_plan", -2.0, -1.6, -2.0, 4.0, 6.0, 4.0, s < 0)
        a.box("dh_plan", -2.3, 4.2, -2.3, 4.6, 5.4, 4.8, s < 0)                    # bell sleeve
        a.box("dh_brass", -1.5, 9.8, -1.5, 3.0, 1.2, 3.0, s < 0)
        for q in (-1.0, 0.0, 1.0): a.box("dh_steel", q - 0.3, 12.6, -0.6 - (1 - abs(q)) * 0.4, 0.6, 3.6, 0.6, s < 0)
    ra.rot, la.rot = (-0.75, 0, 0.3), (-0.35, 0, -0.12)
    st = ra.add(Part("hand_r", (0, 13.6, -0.8), (0.6, 0, -0.3)))                      # the great compass
    st.box("dh_brass", -1.4, -22, -1.4, 2.8, 2.8, 2.8)
    st.box("dh_lens", -0.8, -23.6, -0.8, 1.6, 1.8, 1.6)
    st.box("dh_brass", -0.6, -27, -0.6, 1.2, 3.6, 1.2)
    for n, s in LR:
        l = st.add(Part(f"staff_{n}", (0, -20, 0), (0, 0, s * -0.11)))
        l.box("dh_steel", -0.6, 0, -0.6, 1.2, 24, 1.2)
        l.box("dh_brass", -0.9, 12.2, -0.9, 1.8, 1.6, 1.8)
        l.box("dh_line" if s > 0 else "dh_steel", -0.3, 24, -0.3, 0.6, 3.4, 0.6)
    st.box("dh_brass", -3.0, -8, -0.3, 6.0, 0.8, 0.6)
    for i in range(3):                                                             # set squares in the air
        a = i * 2 * math.pi / 3
        o = body.add(Part(f"orb{i + 1}", (13 * math.cos(a), -14 + i * 3, 13 * math.sin(a)), (0, 0, 0.4 * i)))
        o.box("dh_line", -2.6, 2.2, -0.2, 5.2, 0.7, 0.5)
        o.box("dh_line", -2.6, -2.8, -0.2, 0.7, 5.2, 0.5)
        dg = o.add(Part(f"square{i + 1}", (0, 0, 0), (0, 0, math.pi / 4)))
        dg.box("dh_line", -3.4, -0.2, -0.2, 6.8, 0.7, 0.5)
    for i in range(3):                                                             # phase two: more lines
        a = i * 2 * math.pi / 3 + 1
        o = body.add(Part(f"f2_orb{i + 1}", (16 * math.cos(a), -4 - i * 4, 16 * math.sin(a))))
        o.box("dh_line", -0.3, -6, -0.3, 0.6, 12, 0.6)
        o.box("dh_line", -2.4, -0.3, -0.3, 4.8, 0.6, 0.6)
    return root


# ---------------------------------------------------------------- the Relic Tomb

def urnling():
    """A burial urn that waited long enough to get hungry. Legs folded and lid shut, it is one more urn on the shelf."""
    root = Part("root")
    body = root.add(Part("body", (0, 21, 0)))
    body.box("rt_clay", -3.4, -1.0, -3.4, 6.8, 1.6, 6.8)
    body.box("rt_clay", -4.6, -4.0, -4.6, 9.2, 3.0, 9.2)
    body.box("rt_clay", -5.6, -10.0, -5.6, 11.2, 6.0, 11.2)
    body.box("rt_band", -5.75, -8.0, -5.75, 11.5, 1.8, 11.5)
    body.box("rt_gold", -5.7, -5.8, -5.7, 11.4, 0.6, 11.4)
    body.box("rt_clay", -4.6, -12.0, -4.6, 9.2, 2.0, 9.2)
    body.box("rt_void", -2.4, -12.6, -2.4, 4.8, 0.8, 4.8)
    for s in (1, -1):
        side_box(body, "rt_clay", s, 5.4, -9.4, -1.0, 1.8, 0.9, 2.0)
        side_box(body, "rt_clay", s, 6.6, -9.4, -1.0, 0.9, 4.4, 2.0)
        side_box(body, "rt_clay", s, 5.4, -5.8, -1.0, 1.8, 0.9, 2.0)
        side_box(body, "rt_soul", s, 1.2, -8.0, -5.95, 1.8, 1.2, 0.4)               # the painted eyes are not paint
    for i, (x, z) in enumerate(((-3, -3), (-1, -3.2), (1, -3.2), (3, -3))):
        body.box("sd_tooth", x - 0.5, -13.6 - (i % 2) * 0.4, z - 0.4, 1.0, 1.8 + (i % 2) * 0.4, 0.8)
    lid = body.add(Part("lid", (0, -12.2, 3.0)))
    lid.box("rt_clay", -3.4, -1.4, -6.4, 6.8, 1.4, 6.8)
    lid.box("rt_band", -2.6, -2.2, -5.6, 5.2, 0.9, 5.2)
    lid.box("rt_clay", -1.2, -4.0, -4.2, 2.4, 1.9, 2.4)
    for x in (-2.4, -0.4, 1.6): lid.box("sd_tooth", x, -0.1, -6.2, 0.8, 1.6, 0.8)
    ton = body.add(Part("tongue", (0, -12.0, -2.0), (-0.3, 0, 0)))
    ton.box("rt_soul", -0.8, -0.3, -5.4, 1.6, 0.6, 5.6)
    ton.box("rt_soul", -1.2, -0.4, -7.0, 2.4, 0.8, 1.8)
    for name, s, zz in (("fl", 1, -1), ("fr", -1, -1), ("bl", 1, 1), ("br", -1, 1)):
        lg = root.add(Part(f"leg_{name}", (s * 2.8, 20.6, zz * 2.8), (0, s * -zz * 0.7, 0)))
        up = lg.add(Part(f"leg_{name}_up", (0, 0, 0), (0, 0, -s * 0.55)))
        side_box(up, "rt_wrap", s, 0, -0.8, -0.8, 5.0, 1.6, 1.6)
        lo = up.add(Part(f"leg_{name}_low", (s * 4.6, 0, 0), (0, 0, s * 0.45)))
        lo.box("rt_wrap", -0.7, 0, -0.7, 1.4, 4.0, 1.4, s < 0)
        lo.box("rt_gold", -0.5, 3.8, -1.0, 1.0, 1.9, 1.5, s < 0)
    return root


def burial_mask(head, k=1.0, glow="rt_soul"):
    """A gold face with a striped cloth behind it."""
    b = lambda p, m, x, y, z, w, h, d, mir=False: p.box(m, x * k, y * k, z * k, w * k, h * k, d * k, mir)
    b(head, "rt_wrap", -2.8, -7.0, -2.8, 5.6, 7.0, 5.6)
    b(head, "rt_gold", -3.0, -7.4, -3.6, 6.0, 7.2, 1.4)
    b(head, "rt_gold", -0.6, -4.8, -4.2, 1.2, 2.4, 0.8)
    b(head, "rt_gold_dk", -1.4, -1.9, -3.9, 2.8, 0.7, 0.5)
    b(head, "rt_gold", -0.7, -0.4, -3.8, 1.4, 3.0, 1.2)                             # false beard
    b(head, "rt_teal", -3.6, -8.2, -3.0, 7.2, 2.0, 6.4)
    for n, s in LR:
        side_box(head, glow, s, 0.8 * k, -5.0 * k, -3.95 * k, 1.6 * k, 0.8 * k, 0.5 * k)
        side_box(head, "rt_band", s, 0.6 * k, -5.7 * k, -3.85 * k, 2.2 * k, 0.5 * k, 0.4 * k)
        e = head.add(Part(f"ear_{n}", (s * 3.0 * k, -7.2 * k, -1.2 * k), (0, 0, s * -0.14)))   # cloth lappets
        side_box(e, "rt_teal", s, 0, 0, -1.4 * k, 1.4 * k, 9.0 * k, 3.2 * k)
        for q in range(4): side_box(e, "rt_gold", s, 0.1 * k, (1.2 + q * 2.0) * k, -1.55 * k, 1.45 * k, 0.6 * k, 3.5 * k)


def gilt_warden():
    """A tomb guard in beaten gold over grave wrappings: a kneeling statue until something is taken."""
    root, body, head, la, ra = W.biped(12, 13, 8.6, 4.8, 12, 3.2, "rt_wrap", "rt_wrap", "rt_gold", 0.04)
    body.box("rt_gold", -5.0, -13.6, -3.1, 10.0, 6.4, 6.2)
    body.box("rt_gold_dk", -4.0, -7.4, -2.8, 8.0, 1.0, 5.6)
    body.box("rt_teal", -1.0, -12.4, -3.4, 2.0, 2.0, 0.5)
    body.box("rt_soul", -0.5, -11.9, -3.6, 1.0, 1.0, 0.4)
    for s in (1, -1):
        side_box(body, "rt_teal", s, 1.4, -12.6, -3.35, 3.0, 0.7, 0.4)
        side_box(body, "rt_teal", s, 1.2, -11.2, -3.35, 2.6, 0.7, 0.4)
    body.box("rt_gold", -4.8, -1.6, -2.8, 9.6, 1.6, 5.6)
    kilt = body.add(Part("kilt", (0, 0, -2.6), (-0.1, 0, 0)))
    kilt.box("rt_teal", -1.8, 0, -0.4, 3.6, 7.6, 0.8)
    kilt.box("rt_gold", -2.0, 6.8, -0.55, 4.0, 1.0, 1.1)
    for s in (1, -1): side_box(body, "rt_gold_dk", s, 1.9, 0, -2.6, 2.6, 4.6, 5.2)
    burial_mask(head)
    crest = head.add(Part("mane", (0, -8.2, 0)))
    crest.box("rt_gold", -0.5, -3.6, -3.4, 1.0, 3.8, 6.0)
    crest.box("rt_soul", -0.6, -2.4, -3.7, 1.2, 1.2, 0.5)
    for a, s in ((la, 1), (ra, -1)):
        a.box("rt_gold", -2.3, -2.2, -2.4, 4.6, 3.8, 4.8, s < 0)
        a.box("rt_gold_dk", -2.6, -2.8, -1.6, 4.0, 1.2, 3.2, s < 0)
        a.box("rt_gold", -1.9, 5.6, -1.9, 3.8, 3.6, 3.8, s < 0)
        a.box("rt_teal", -2.0, 7.0, -2.0, 4.0, 0.7, 4.0, s < 0)
    h = ra.add(Part("hand_r", (0, 10.2, -0.6), (1.45, 0, 0)))                       # halberd, held out in front
    h.box("rt_gold_dk", -0.6, -16, -0.6, 1.2, 26, 1.2)
    h.box("rt_gold", -0.9, -17.2, -0.9, 1.8, 2.0, 1.8)
    h.box("rt_gold", -0.35, -22.4, -0.8, 0.7, 5.6, 1.6)
    h.box("rt_gold", -0.4, -17.4, -6.4, 0.8, 6.4, 5.6)
    h.box("rt_gold", -0.4, -18.6, -7.6, 0.8, 8.8, 1.8)
    h.box("rt_soul", -0.5, -15.2, -5.0, 1.0, 1.6, 2.6)
    h.box("rt_gold", -0.4, -16.2, 0.8, 0.8, 2.2, 3.4)
    for lg in root.children:
        if lg.name.startswith("leg_"):
            lg.box("rt_gold", -2.2, 5.4, -2.4, 4.4, 5.4, 4.4)
            lg.box("rt_gold_dk", -1.6, 4.0, -2.8, 3.2, 2.2, 2.0)
    return root


def merrakhen():
    """A king bricked up alive with everything he owned. The wall came with him: slabs of it hang from his shoulders
    and his own coffin lid is his shield. Four relics circle him; in phase two the rest of the hoard joins in."""
    root, body, head, la, ra = W.biped(14, 16, 11, 6.4, 15, 4.0, "rt_wrap", "rt_wrap", "rt_gold", 0.08)
    body.box("rt_gold", -6.4, -17.0, -4.2, 12.8, 7.6, 8.4)
    body.box("rt_gold_dk", -5.8, -9.6, -3.8, 11.6, 1.2, 7.6)
    for i in range(3): body.box("rt_teal", -5.6 + i, -15.8 + i * 1.9, -4.5, 11.2 - 2 * i, 0.9, 0.5)   # broad collar
    body.box("rt_soul", -1.0, -11.0, -4.7, 2.0, 2.0, 0.7)
    body.box("rt_gold", -6.0, -2.2, -3.8, 12.0, 2.2, 7.6)
    for i, x in enumerate((-4.2, 0, 4.2)):
        k = body.add(Part(f"kilt{i}", (x, -0.4, -3.4), (-0.14, 0, 0)))
        k.box("rt_teal" if i % 2 else "rt_wrap", -2.0, 0, -0.4, 4.0, 10.5 + (i % 2) * 1.5, 0.8)
        k.box("rt_gold", -2.1, 9.4 + (i % 2) * 1.5, -0.55, 4.2, 1.2, 1.1)
    back = body.add(Part("kilt3", (0, -0.4, 3.2), (0.14, 0, 0)))
    back.box("rt_teal", -5.0, 0, -0.4, 10.0, 12.0, 0.8)
    for s in (1, -1):                                                               # pieces of his wall
        side_box(body, "rt_stone", s, 5.4, -20.0, -4.6, 5.6, 4.4, 9.2)
        side_box(body, "rt_stone", s, 7.2, -22.6, -3.0, 4.2, 3.0, 5.4)
        side_box(body, "rt_gold", s, 5.3, -17.4, -4.75, 5.8, 0.5, 9.5)
        side_box(body, "rt_stone", s, 9.6, -16.0, -3.4, 2.6, 4.0, 6.0)
    burial_mask(head, 1.35)
    for i, (x, h) in enumerate(((0, 8.0), (2.4, 6.4), (4.4, 4.6))):                  # crown of rays
        for s in ((1, -1) if x else (1,)):
            c = head.add(Part(f"crown_{'l' if s > 0 else 'r'}{i}", (s * x, -10.8, -1.6), (-0.1, 0, s * (x * 0.09))))
            c.box("rt_gold", -0.8, -h, -0.6, 1.6, h, 1.2, s < 0)
            c.box("rt_soul", -0.5, -h - 1.0, -0.4, 1.0, 1.1, 0.8, s < 0)
    head.box("rt_gold", -5.2, -11.8, -4.6, 10.4, 1.6, 9.2)
    for a, s in ((la, 1), (ra, -1)):
        a.box("rt_gold", -2.6, 1.2, -2.6, 5.2, 1.6, 5.2, s < 0)
        a.box("rt_gold", -2.5, 7.4, -2.5, 5.0, 4.4, 5.0, s < 0)
        a.box("rt_teal", -2.65, 9.0, -2.65, 5.3, 0.9, 5.3, s < 0)
        for q in (-1.4, 0, 1.4): a.box("rt_wrap", q - 0.5, 13.6, -1.8, 1.0, 3.0, 1.2, s < 0)
    sc = ra.add(Part("hand_r", (0, 13.6, -1.0), (1.3, 0, 0)))                        # sceptre
    sc.box("rt_gold", -0.8, -18, -0.8, 1.6, 27, 1.6)
    sc.box("rt_gold", -2.6, -21.4, -2.6, 5.2, 1.2, 5.2)
    sc.box("rt_soul", -1.7, -25.4, -1.7, 3.4, 3.6, 3.4)
    for n, s in LR:
        w = sc.add(Part(f"sceptre_{n}", (s * 2.2, -21, 0), (0, 0, s * 0.35)))
        w.box("rt_gold", -0.5, -7.4, -0.9, 1.0, 7.4, 1.8, s < 0)
    lid = la.add(Part("hand_l", (1.6, 9.0, -1.2), (0.0, 0.25, 0.0)))                  # coffin lid
    lid.box("rt_stone", 0.6, -13, -4.6, 1.6, 22, 9.2)
    lid.box("rt_stone", 0.6, -15.4, -3.2, 1.6, 2.6, 6.4)
    lid.box("rt_gold", 2.0, -12, -3.8, 0.5, 20, 0.8)
    lid.box("rt_gold", 2.0, -12, 3.0, 0.5, 20, 0.8)
    lid.box("rt_gold", 2.0, -11.6, -1.8, 1.0, 4.2, 3.6)                              # the face carved on it
    lid.box("rt_teal", 2.0, -6.8, -2.6, 0.7, 1.4, 5.2)
    lid.box("rt_soul", 2.0, -4.0, -0.4, 0.6, 9.0, 0.8)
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
    if k == 0:                                                                       # cup
        o.box("rt_gold", -1.6, -2.4, -1.6, 3.2, 2.6, 3.2); o.box("rt_gold_dk", -0.5, 0.2, -0.5, 1, 1.6, 1); o.box("rt_gold", -1.2, 1.7, -1.2, 2.4, 0.6, 2.4)
        o.box("rt_soul", -1.1, -2.7, -1.1, 2.2, 0.5, 2.2)
    elif k == 1:                                                                     # sun disc
        o.box("rt_gold", -2.4, -1.2, -0.4, 4.8, 2.4, 0.8); o.box("rt_gold", -1.2, -2.4, -0.4, 2.4, 4.8, 0.8); o.box("rt_gold", -1.9, -1.9, -0.35, 3.8, 3.8, 0.7)
        o.box("rt_soul", -0.9, -0.9, -0.7, 1.8, 1.8, 1.4)
    elif k == 2:                                                                     # dagger, point down
        o.box("rt_gold", -0.5, -3.2, -0.5, 1, 2.2, 1); o.box("rt_gold", -1.7, -1.1, -0.5, 3.4, 0.7, 1); o.box("dh_steel", -0.6, -0.4, -0.25, 1.2, 4.6, 0.5)
    else:                                                                            # small idol
        o.box("rt_teal", -1.2, -0.6, -1.0, 2.4, 2.8, 2.0); o.box("rt_gold", -1.0, -2.6, -0.9, 2.0, 2.0, 1.8); o.box("rt_soul", -0.7, -1.9, -1.05, 1.4, 0.5, 0.3)


# ---------------------------------------------------------------- the Last Playhouse

def puppet_limbs(root, la, ra, wood="lp_wood", r=1.0, arm=10, leg=10):
    for a, s in ((la, 1), (ra, -1)):
        joint(a, "lp_joint", 0, r * 1.25); joint(a, "lp_joint", arm * 0.5, r * 1.15); joint(a, "lp_joint", arm - 1.6, r * 1.0)
        for q in (-0.9, 0, 0.9): a.box(wood, q * r - 0.35, arm - 1.0, -0.5, 0.7, 2.6, 0.9, s < 0)
    for lg in root.children:
        if lg.name.startswith("leg_"): joint(lg, "lp_joint", 0.6, r * 1.3); joint(lg, "lp_joint", leg * 0.5, r * 1.25)


def strings(parent, pts, top, cross_y):
    """Glowing strings from the limbs up to a control bar that hangs in the air."""
    for x, y, z in pts: parent.box("lp_string", x - 0.1, cross_y, z - 0.1, 0.2, y - cross_y, 0.2)


def stringling():
    """A stage puppet with no hand above it any more. It still hangs a little from its strings when it walks."""
    root, body, head, la, ra = W.biped(9, 9, 6.0, 3.8, 9, 1.9, "lp_blue", "lp_wood", "lp_black", 0.0)
    body.box("lp_yellow", -3.1, -9.1, -2.0, 3.1, 4.6, 4.0)                           # motley quarters
    body.box("lp_yellow", 0.0, -4.5, -2.05, 3.1, 4.6, 4.1)
    body.box("lp_mask", -3.4, -10.0, -2.6, 6.8, 1.2, 5.2)                            # ruff
    for y in (-7.6, -5.4, -3.2): body.box("lp_paint", -0.5, y, -2.4, 1.0, 1.0, 0.5)
    head.box("lp_wood", -2.8, -6.6, -2.8, 5.6, 5.6, 5.6)
    head.box("lp_joint", -0.8, -1.2, -0.8, 1.6, 1.4, 1.6)
    head.box("lp_wood", -0.5, -4.4, -3.8, 1.0, 1.4, 1.2)
    jaw = head.add(Part("jaw", (0, -1.9, -0.6)))
    jaw.box("lp_wood", -1.9, 0, -2.4, 3.8, 1.4, 2.6)
    jaw.box("lp_paint", -1.7, -0.2, -2.35, 3.4, 0.5, 0.4)
    for n, s in LR:
        side_box(head, "eye_black", s, 0.9, -4.9, -2.95, 1.2, 1.4, 0.3)
        side_box(head, "lp_string", s, 1.2, -4.6, -3.1, 0.5, 0.5, 0.3)
        side_box(head, "lp_paint", s, 1.7, -3.3, -2.95, 1.0, 0.9, 0.3)
        e = head.add(Part(f"ear_{n}", (s * 1.6, -6.4, 0), (0, 0, s * 0.75)))          # fool's cap
        e.box("lp_blue" if s > 0 else "lp_yellow", -1.4, -4.6, -1.4, 2.8, 5.0, 2.8, s < 0)
        e2 = e.add(Part(f"ear_{n}_tip", (0, -4.4, 0), (0, 0, s * 0.9)))
        e2.box("lp_blue" if s > 0 else "lp_yellow", -0.9, -2.8, -0.9, 1.8, 3.0, 1.8, s < 0)
        e2.box("lp_gold", -0.8, -4.0, -0.8, 1.6, 1.6, 1.6, s < 0)
    puppet_limbs(root, la, ra, r=1.0, arm=9, leg=9)
    bar = body.add(Part("bar", (0, -26, 0), (0.05, 0, 0.12)))
    bar.box("lp_joint", -6.0, -0.5, -0.7, 12.0, 1.0, 1.4)
    bar.box("lp_joint", -0.7, -0.55, -4.4, 1.4, 1.0, 8.8)
    body.box("lp_string", -4.0, -25.6, -0.1, 0.2, 17.4, 0.2)
    body.box("lp_string", 3.8, -25.6, -0.1, 0.2, 17.4, 0.2)
    head.box("lp_string", -0.1, -16.6, -0.1, 0.2, 10.2, 0.2)
    body.box("lp_string", -0.1, -25.6, 3.0, 0.2, 18.0, 0.2)
    return root


def understudy():
    """The actor who never got the part: thin, quick and very polite about it. White half-mask, ruff, half cape, a
    stage rapier that turned out to be real."""
    root, body, head, la, ra = W.biped(13, 11, 6.2, 3.6, 12, 1.9, "lp_black", "lp_black", "lp_black", 0.0)
    body.box("lp_velvet", -3.4, -11.4, -2.1, 6.8, 7.6, 4.2)
    body.box("lp_gold", -0.3, -11.0, -2.35, 0.6, 7.0, 0.4)
    for y in (-9.8, -8.0, -6.2): body.box("lp_gold", -2.2, y, -2.3, 4.4, 0.5, 0.3)
    body.box("lp_gold", -3.3, -4.0, -2.2, 6.6, 0.8, 4.4)
    for i, r in enumerate((3.9, 3.3)): body.box("lp_mask", -r, -12.4 - i * 0.8, -r * 0.9, 2 * r, 0.8, r * 1.8)
    for s in (1, -1):
        t = body.add(Part(f"coat_{'l' if s > 0 else 'r'}", (s * 1.8, -3.4, 1.6), (0.22, 0, s * -0.08)))
        t.box("lp_velvet", -1.6, 0, -0.4, 3.2, 9.4, 0.8, s < 0)
        t.box("lp_gold", -1.7, 8.6, -0.5, 3.4, 0.8, 1.0, s < 0)
        side_box(body, "lp_velvet", s, 2.6, -11.8, -2.2, 2.6, 2.0, 4.4)
    cape = body.add(Part("mane", (2.6, -11.6, 2.2), (0.16, 0.2, -0.06)))
    cape.box("lp_plume", -3.0, 0, 0, 6.6, 12.0, 0.6)
    cape.box("lp_gold", -3.1, 11.4, -0.1, 6.8, 0.7, 0.8)
    head.box("lp_joint", -0.8, -1.8, -0.8, 1.6, 2.2, 1.6)
    head.box("lp_wood", -2.6, -7.2, -2.6, 5.2, 5.6, 5.2)
    head.box("lp_mask", -2.8, -7.0, -3.1, 5.6, 3.4, 0.9)
    head.box("lp_mask", -0.6, -5.0, -5.0, 1.2, 1.4, 2.2)                              # long nose
    head.box("lp_mask", -0.45, -4.2, -6.2, 0.9, 0.9, 1.6)
    head.box("lp_paint", -1.6, -2.7, -2.75, 3.2, 0.5, 0.3)
    head.box("lp_black", -4.4, -8.2, -4.4, 8.8, 1.1, 8.8)                             # wide hat
    head.box("lp_black", -2.8, -10.6, -2.6, 5.6, 2.6, 5.4)
    head.box("lp_velvet", -2.95, -9.0, -2.75, 5.9, 0.9, 5.7)
    pl = head.add(Part("ear_r", (-2.4, -9.0, 0.6), (-0.7, 0.3, -0.5)))
    pl.box("lp_plume", -0.4, -8.6, -1.2, 0.8, 9.0, 2.6)
    for s in (1, -1): side_box(head, "lp_eye", s, 0.9, -5.9, -3.3, 1.2, 0.7, 0.4)
    puppet_limbs(root, la, ra, r=1.0, arm=12, leg=13)
    for a, s in ((la, 1), (ra, -1)):
        a.box("lp_velvet", -1.6, 0.8, -1.6, 3.2, 4.2, 3.2, s < 0)
        a.box("lp_mask", -1.7, 8.6, -1.7, 3.4, 1.0, 3.4, s < 0)
    h = ra.add(Part("hand_r", (0, 11.4, -0.4), (1.5, 0, 0)))
    h.box("lp_gold", -0.5, -0.6, -0.5, 1.0, 3.4, 1.0)
    h.box("lp_gold", -1.6, -1.2, -1.6, 3.2, 0.7, 3.2)
    h.box("dh_steel", -0.3, -17.4, -0.3, 0.6, 16.4, 0.6)
    return root


def corvelle():
    """The maestra. A bell of velvet hung on hoops with nothing but strings under it, four long arms that each work
    their own puppets, and two faces: the smiling one she wears, and the one she turns round for the second act."""
    root = Part("root")
    body = root.add(Part("body", (0, 2, 0)))
    body.box("lp_velvet", -4.0, -13.4, -2.8, 8.0, 8.4, 5.6)                           # bodice
    body.box("lp_black", -3.0, -5.4, -2.3, 6.0, 5.6, 4.6)
    body.box("lp_gold", -0.4, -12.8, -3.1, 0.8, 11.6, 0.5)
    for i in range(4): body.box("lp_gold", -2.2 + i * 0.3, -11.6 + i * 2.6, -3.05, 4.4 - 0.6 * i, 0.5, 0.4)
    skirt = body.add(Part("shell", (0, 0, 0)))
    prev = 3.4
    for i, r in enumerate((4.6, 6.4, 8.2, 9.6, 10.6)):                                # stepped bell
        skirt.box("lp_velvet" if i % 2 == 0 else "lp_black", -r, i * 3.6, -r * 0.92, 2 * r, 3.7, 1.84 * r)
        skirt.box("lp_gold", -r - 0.25, i * 3.6 + 3.0, -r * 0.92 - 0.25, 2 * r + 0.5, 0.6, 1.84 * r + 0.5)
        prev = r
    for i in range(8):                                                                # torn hem and strings below
        a = i * math.pi / 4
        x, z = 9.4 * math.cos(a), 8.6 * math.sin(a)
        t = skirt.add(Part(f"hem{i}", (x, 18, z), (0.0, -a, 0.12)))
        t.box("lp_velvet", -0.4, 0, -2.4, 0.8, 2.6 + (i % 3) * 0.7, 4.8)
    for n, s in LR:
        side_box(body, "lp_plume", s, 2.8, -14.8, -2.4, 4.0, 3.4, 4.8)                # puffed shoulders
        side_box(body, "lp_gold", s, 2.8, -11.6, -2.5, 4.0, 0.5, 5.0)
    col = body.add(Part("collar", (0, -13.2, 1.6), (-0.35, 0, 0)))                     # high fan collar
    for i in range(7):
        c = col.add(Part(f"fan{i}", (0, 0, 0), (0, 0, (i - 3) * 0.36)))
        c.box("lp_mask", -1.6, -9.4 + abs(i - 3) * 0.5, -0.2, 3.2, 9.4 - abs(i - 3) * 0.5, 0.4)
        c.box("lp_gold", -1.6, -9.9 + abs(i - 3) * 0.5, -0.3, 3.2, 0.6, 0.6)
    neck = body.add(Part("neck", (0, -13.2, -0.4)))
    neck.box("lp_joint", -1.0, -3.4, -1.0, 2.0, 3.8, 2.0)
    head = neck.add(Part("head", (0, -3.2, 0)))
    head.box("lp_black", -2.8, -7.2, -2.2, 5.6, 7.2, 5.0)
    head.box("lp_mask", -3.0, -7.4, -3.2, 6.0, 5.2, 1.2)
    head.box("lp_mask", -2.4, -2.4, -3.1, 4.8, 1.4, 1.1)
    head.box("lp_mask", -1.6, -1.2, -3.0, 3.2, 0.9, 1.0)
    head.box("lp_mask", -0.5, -4.9, -4.0, 1.0, 1.9, 1.0)
    head.box("lp_paint", -1.6, -2.3, -3.35, 3.2, 0.8, 0.4)                             # the smile
    for s in (1, -1):
        side_box(head, "lp_eye", s, 0.8, -5.7, -3.45, 1.4, 0.9, 0.4)
        side_box(head, "lp_paint", s, 1.5, -3.1, -3.35, 0.8, 0.9, 0.4)
        side_box(head, "lp_black", s, 0.7, -6.7, -3.35, 1.7, 0.4, 0.4)
    f2 = head.add(Part("f2_mask", (0, 0, -0.5)))                                       # act two: the other face
    f2.box("lp_black", -3.3, -7.8, -3.5, 6.6, 6.0, 1.3)
    f2.box("lp_black", -2.6, -1.9, -3.4, 5.2, 2.6, 1.2)
    f2.box("lp_paint", -1.8, -1.2, -3.75, 3.6, 1.6, 0.5)
    for s in (1, -1):
        side_box(f2, "lp_eye", s, 0.6, -6.0, -3.8, 2.0, 1.7, 0.5)
        side_box(f2, "lp_string", s, 1.3, -4.3, -3.75, 0.6, 4.4, 0.4)                  # tears
        side_box(f2, "lp_mask", s, 0.9, -2.0, -3.9, 0.6, 1.4, 0.4)
    hat = head.add(Part("mane", (0, -7.2, 0), (0, 0, 0.16)))
    hat.box("lp_velvet", -5.6, -1.0, -5.0, 11.2, 1.2, 10.4)
    hat.box("lp_velvet", -3.2, -4.6, -2.8, 6.4, 3.8, 6.0)
    hat.box("lp_gold", -3.4, -2.0, -3.0, 6.8, 1.0, 6.4)
    for i in range(3):
        f = hat.add(Part(f"plume{i}", (3.0, -2.4, 0.4 + i), (-0.5 - i * 0.35, 0, 0.5 + i * 0.25)))
        f.box("lp_plume", -0.5, -9 + i, -1.4, 1.0, 9.4 - i, 3.0)
    for n, s in LR:
        for tag, y, z, pitch, out, ln in (("", -12.0, 0, -0.75, 0.55, 11), ("2", -8.6, -0.8, -1.05, 0.95, 9)):
            a = body.add(Part(f"arm{tag}_{n}", (s * (4.6 if not tag else 3.6), y, z), (pitch, 0, s * -out)))
            joint(a, "lp_joint", 0, 1.3)
            a.box("lp_black", -1.0, 0, -1.0, 2.0, ln - 1, 2.0, s < 0)
            a.box("lp_velvet", -1.5, 0.8, -1.5, 3.0, 4.0, 3.0, s < 0)
            joint(a, "lp_joint", ln - 0.4, 1.2)
            f = a.add(Part(f"arm{tag}_{n}_fore", (0, ln - 0.4, 0), (-0.9 if not tag else -0.5, 0, s * 0.35)))
            f.box("lp_wood", -0.8, 0, -0.8, 1.6, ln - 1, 1.6, s < 0)
            f.box("lp_mask", -1.4, 1.4, -1.4, 2.8, 1.4, 2.8, s < 0)
            for q in (-1.2, -0.4, 0.4, 1.2):                                          # finger blades with strings
                f.box("lp_wood", q - 0.3, ln - 1.4, -0.7 + abs(q) * 0.3, 0.6, 4.4, 0.6, s < 0)
                f.box("lp_string", q - 0.08, ln + 2.6, -0.4 + abs(q) * 0.3, 0.16, 7.0 + 2 * abs(q), 0.16, s < 0)
            if tag:
                f.box("lp_gold", -3.4, ln + 9.0, -0.4, 6.8, 0.8, 0.8, s < 0)           # control bars
                f.box("lp_gold", -0.4, ln + 9.0, -3.0, 0.8, 0.8, 6.0, s < 0)
    return root


# ---------------------------------------------------------------- the Swallowed Deep

def palecell():
    """One of the body's own guards: a soft white blob with a dark nucleus rolling about inside, soft feet all round."""
    root = Part("root")
    body = root.add(Part("body", (0, 24, 0)))
    body.box("sd_pale", -6.0, -7.0, -6.0, 12, 6.0, 12)
    body.box("sd_pale", -4.8, -9.4, -4.8, 9.6, 2.6, 9.6)
    body.box("sd_pale", -7.2, -5.0, -5.0, 14.4, 4.6, 10.0)
    body.box("sd_pale", -5.0, -5.0, -7.2, 10.0, 4.6, 14.4)
    body.box("sd_pale", -2.8, -10.6, -1.6, 4.4, 1.4, 4.4)
    core = body.add(Part("core", (0.4, -5.2, -5.6)))
    core.box("sd_nucleus", -2.6, -2.2, -2.2, 4.0, 4.0, 1.4)
    core.box("sd_nucleus", 0.6, -0.4, -2.4, 2.6, 2.8, 1.4)
    for i, (x, y, z, r) in enumerate(((4.8, -8.0, 2.2, 1.4), (-5.6, -6.6, -3.0, 1.2), (2.0, -9.8, 3.0, 1.1), (-3.2, -9.0, 3.6, 1.6), (6.6, -3.6, -2.6, 1.2))):
        w = body.add(Part(f"bud{i}", (x, y, z), (0.3 * i, 0.5 * i, 0)))
        w.box("sd_pale", -r, -r, -r, 2 * r, 2 * r, 2 * r)
    for i in range(6):                                                                # feelers on top
        a = i * math.pi / 3 + 0.3
        t = body.add(Part(f"villus{i}", (4.6 * math.cos(a), -8.4, 4.6 * math.sin(a)), (0.5 * math.sin(a), 0, 0.5 * math.cos(a))))
        t.box("sd_pale", -0.4, -2.8, -0.4, 0.8, 3.0, 0.8)
        t.box("sd_nucleus", -0.5, -3.4, -0.5, 1.0, 0.9, 1.0)
    for name, x, z in (("fl", 5, -5), ("fr", -5, -5), ("bl", 5, 5), ("br", -5, 5)):
        lg = root.add(Part(f"leg_{name}", (x, 21.6, z)))
        lg.box("sd_pale", -2.2, 0, -2.2, 4.4, 2.4, 4.4)
        lg.box("sd_pale", -1.2 + (0.9 if x > 0 else -0.9), 1.2, -1.2 + (1.6 if z > 0 else -1.6), 2.4, 1.2, 2.4)
    return root


def tentacle(parent, name, pivot, rot, lens, w0, mats, curl, side=0.0, hook="sd_tooth"):
    """A tapering chain; returns the last link."""
    p, pv, rt = parent, pivot, rot
    n = len(lens)
    for i, ln in enumerate(lens):
        w = w0 * (1 - 0.7 * i / n)
        q = p.add(Part(name if i == 0 else f"{name}_{i}", pv, rt))
        q.box(mats[i % len(mats)], -w / 2, -0.3, -w / 2, w, ln + 0.6, w)
        if i % 2 == 0: q.box(mats[-1], -w / 2 - 0.25, ln * 0.4, -w / 2 - 0.25, w + 0.5, ln * 0.22, w + 0.5)
        p, pv, rt = q, (0, ln, 0), (curl, 0, side)
    if hook:
        p.box(hook, -0.6, lens[-1] * 0.6, -1.0, 1.2, lens[-1] * 0.8, 1.2)
    return p


def lashworm():
    """A parasite that has bitten into the floor and stayed: ringed neck, a round mouth of hooks, two long lashes."""
    root = Part("root")
    body = root.add(Part("body", (0, 24, 0)))
    body.box("sd_dark", -5.0, -2.4, -5.0, 10, 2.6, 10)
    body.box("sd_flesh", -3.8, -4.6, -3.8, 7.6, 2.6, 7.6)
    for i in range(6):
        a = i * math.pi / 3
        r = body.add(Part(f"root{i}", (4.4 * math.cos(a), -1.4, 4.4 * math.sin(a)), (0, -a, 0.35)))
        r.box("sd_dark", 0, -0.8, -0.9, 4.6, 1.6, 1.8)
    neck = body.add(Part("neck", (0, -4.0, 0), (0.18, 0, 0)))
    p, y = neck, 0
    for i, (w, ln, bend) in enumerate(((5.6, 6.0, 0), (5.0, 5.6, -0.35), (4.4, 5.2, 0.15))):
        q = neck if i == 0 else p.add(Part(f"neck{i + 1}", (0, -y, 0), (bend, 0, 0)))
        q.box("sd_flesh", -w / 2, -ln, -w / 2, w, ln + 0.6, w)
        for k in range(2): q.box("sd_dark", -w / 2 - 0.3, -ln * (0.35 + 0.45 * k), -w / 2 - 0.3, w + 0.6, 0.9, w + 0.6)
        q.box("sd_bile", -0.7, -ln * 0.75, -w / 2 - 0.35, 1.4, 1.4, 0.4)
        p, y = q, ln
    head = p.add(Part("head", (0, -y, 0), (0.75, 0, 0)))
    head.box("sd_flesh", -3.2, -4.6, -3.2, 6.4, 5.0, 6.4)
    head.box("sd_dark", -3.6, -5.4, -3.6, 7.2, 1.2, 7.2)
    head.box("sd_bile", -1.8, -5.6, -1.8, 3.6, 0.6, 3.6)
    for i in range(6):                                                                 # hooks round the mouth
        a = i * math.pi / 3 + 0.5
        nm = {1: "claw_l", 4: "claw_r"}.get(i, f"hook{i}")
        h = head.add(Part(nm, (3.0 * math.cos(a), -5.0, 3.0 * math.sin(a)), (0.45 * math.sin(a) * -1, 0, 0.45 * math.cos(a))))
        h.box("sd_tooth", -0.6, -3.4, -0.6, 1.2, 3.6, 1.2)
        h.box("sd_tooth", -0.35, -4.8, -0.35, 0.7, 1.5, 0.7)
    for n, s in LR:
        tentacle(body, f"arm_{n}", (s * 3.6, -4.0, -1.0), (-2.2, 0, s * 0.75), (6, 6, 5.5, 5, 4), 2.0, ("sd_flesh", "sd_flesh", "sd_dark"), 0.42, s * -0.1)
    return root


def ghorrum():
    """A heart the size of a house, grown into the floor of whatever swallowed the gate. Cut vessels stand up out of
    it like chimneys, its valves open into a mouth, two arteries have learned to hit. The glow is fever."""
    root = Part("root")
    body = root.add(Part("body", (0, 24, 0)))
    core = body.add(Part("core", (0, -15, 0), (0, 0, 0.12)))
    # stacked, off-centre lobes: a real heart is lopsided
    core.box("sd_flesh", -8.0, -8.0, -7.0, 16.5, 9.0, 14.0)
    core.box("sd_flesh", -9.4, -5.6, -5.6, 18.8, 8.4, 11.6)
    core.box("sd_flesh", -7.4, 0.6, -6.2, 14.6, 6.4, 12.4)
    core.box("sd_flesh", -5.4, 6.6, -4.8, 10.6, 4.4, 9.8)
    core.box("sd_flesh", -3.0, 10.6, -3.0, 6.4, 4.0, 6.4)
    core.box("sd_dark", -9.8, -10.8, -4.0, 7.6, 7.0, 8.6)                               # auricles
    core.box("sd_dark", 3.0, -10.2, -5.0, 7.4, 6.0, 9.0)
    for (x, y, z, w, h, d) in ((-6.4, -7.2, -7.5, 1.4, 13, 1.0), (-5.0, 1.0, -6.8, 7.0, 1.2, 1.0), (1.8, 0.4, -6.9, 1.2, 8.0, 1.0), (5.6, -6.4, -7.4, 1.2, 9.0, 1.0),
                               (8.2, -1.0, -3.0, 1.6, 1.2, 8.0), (-9.7, 1.0, -4.0, 1.0, 1.2, 7.4)):
        core.box("sd_vein", x, y, z, w, h, d)
    for (x, y, z, w, h, d) in ((-3.4, -7.0, -7.3, 0.8, 4.0, 0.5), (4.0, 2.0, -6.5, 0.7, 5.0, 0.5), (-7.0, 3.4, -6.4, 3.0, 0.7, 0.5), (9.1, -4.4, -2.0, 0.5, 5.0, 0.8)):
        core.box("sd_glow", x, y, z, w, h, d)
    fev = core.add(Part("f2_fever", (0, 0, 0)))                                         # phase two: it splits and shines
    for (x, y, z, w, h, d) in ((-8.0, -4.0, -7.4, 5.0, 0.9, 0.7), (-4.4, -4.0, -7.4, 0.9, 6.0, 0.7), (3.0, 4.2, -6.7, 4.0, 0.9, 0.8), (6.6, -7.6, -7.3, 0.9, 5.4, 0.7),
                               (-9.8, -3.0, -3.0, 0.7, 0.9, 7.0), (9.0, 1.0, -4.0, 0.8, 0.9, 7.0), (-4.0, 6.0, -6.6, 0.9, 4.0, 1.0), (0.0, 8.0, -5.2, 0.9, 5.0, 0.8)):
        fev.box("sd_glow", x, y, z, w, h, d)
    mouth = core.add(Part("head", (0, -2.6, -6.6)))                                      # the valve: a mouth that beats
    mouth.box("sd_dark", -4.0, -3.4, -1.6, 8.0, 7.2, 1.8)
    mouth.box("sd_glow", -2.6, -2.0, -1.9, 5.2, 4.4, 0.5)
    for i, (nm, x, y, r) in enumerate((("claw_l", 3.2, 0, 1), ("claw_r", -3.2, 0, -1))):
        c = mouth.add(Part(nm, (x, y, -1.4), (0, r * 0.3, 0)))
        side_box(c, "sd_flesh", -r, -0.4, -3.6, -1.2, 3.0, 7.2, 1.6)
        for q in (-2.6, -0.6, 1.4): side_box(c, "sd_tooth", -r, 2.4, q, -1.4, 1.7, 1.2, 0.9)
    jaw = mouth.add(Part("jaw", (0, 3.0, -1.2), (0.1, 0, 0)))
    jaw.box("sd_flesh", -3.0, -0.4, -1.4, 6.0, 2.2, 1.8)
    for x in (-2.2, -0.5, 1.2): jaw.box("sd_tooth", x, -1.8, -1.3, 1.0, 1.8, 0.9)
    # great vessels, cut off above
    for i, (x, z, w, ln, rz, rx, m) in enumerate(((-1.0, 0.6, 5.4, 9, -0.12, 0.05, "sd_artery"), (4.8, 1.4, 4.2, 8, 0.4, 0.1, "sd_vein"), (-6.0, 1.0, 3.8, 7, -0.5, 0.0, "sd_vein"), (1.8, 3.6, 3.4, 10, 0.15, -0.3, "sd_artery"))):
        v = core.add(Part(f"vessel{i}", (x, -9.0, z), (rx, 0, rz)))
        v.box(m, -w / 2, -ln, -w / 2, w, ln + 2, w)
        v.box("sd_dark", -w / 2 - 0.5, -ln * 0.5, -w / 2 - 0.5, w + 1, 1.0, w + 1)
        v2 = v.add(Part(f"vessel{i}_top", (0, -ln + 0.4, 0), (rx * 0.8, 0, rz * 1.3)))
        v2.box(m, -w * 0.44, -ln * 0.7, -w * 0.44, w * 0.88, ln * 0.75, w * 0.88)
        v2.box("sd_dark", -w * 0.52, -ln * 0.7 - 0.8, -w * 0.52, w * 1.04, 1.1, w * 1.04)
        v2.box("sd_glow", -w * 0.28, -ln * 0.7 - 1.0, -w * 0.28, w * 0.56, 0.4, w * 0.56)
    for i in range(9):                                                                   # roots into the floor
        a = i * 2 * math.pi / 9 + 0.2
        r = body.add(Part(f"root{i}", (3.6 * math.cos(a), -4.0, 3.6 * math.sin(a)), (0, -a, 0.24 + 0.05 * (i % 3))))
        w = 3.0 - (i % 3) * 0.5
        r.box("sd_vein" if i % 3 == 0 else "sd_dark", 0, -w / 2, -w / 2, 7, w, w)
        r2 = r.add(Part(f"root{i}_b", (6.8, 0, 0), (0, 0.4 * (1 if i % 2 else -1), 0.1)))
        r2.box("sd_vein" if i % 3 == 0 else "sd_dark", 0, -w * 0.36, -w * 0.36, 7.0, w * 0.72, w * 0.72)
    body.box("sd_dark", -6, -3.4, -6, 12, 3.6, 12)
    for n, s in LR:                                                                      # the arteries that hit
        tentacle(body, f"arm_{n}", (s * 9.0, -16.0, -1.0), (-0.5, 0, s * -1.5), (7, 7, 7, 6.5, 6, 5), 3.8, ("sd_artery", "sd_artery", "sd_dark"), -0.3, s * 0.42)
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
