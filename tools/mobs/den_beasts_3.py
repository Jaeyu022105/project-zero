"""The monsters of the third four den gates (DESIGN-DOCUMENT §9f): the Lost Line's Strapling, Cablegnaw and Halvorn;
the Cold Foundry's Slagling, Spoilheap and Brondt; the Ledger Court's Namebearer, Cudgelkin and Haesol; the Watching
Stage's Starhusk, Voidhound and Aurelith.

Not run on its own: tools/mobs/wave.py imports this after den_beasts_2 and appends MOBS. Part names are the ones
WaveModel animates (see wave.py).
"""
from __future__ import annotations

import math

import wave as W
import anatomy as A
from anatomy import kid, lock, sb
from den_beasts import hull, side_box
from den_beasts_2 import LR, arm_of, blob, drum, leg_of
from mobmodel import Part
from myth_beasts import ring

W.MATS.update({
    # Lost Line
    "ll_skin": ((168, 178, 172), (208, 216, 208), (112, 124, 122), "smooth", False),
    "ll_suit": ((58, 64, 74), (92, 100, 112), (34, 38, 46), "cloth", False),
    "ll_shirt": ((198, 200, 188), (228, 230, 220), (146, 148, 138), "cloth", False),
    "ll_tie": ((138, 46, 44), (178, 78, 70), (88, 26, 28), "cloth", False),
    "ll_strap": ((156, 146, 120), (196, 188, 162), (104, 96, 76), "bands", False),
    "ll_ring": ((224, 222, 208), (250, 250, 240), (166, 164, 150), "smooth", False),
    "ll_green": ((44, 82, 78), (80, 122, 114), (24, 50, 50), "cloth", False),
    "ll_brass": ((192, 154, 82), (240, 210, 136), (124, 92, 42), "metal", False),
    "ll_steel": ((138, 146, 154), (198, 206, 214), (82, 88, 98), "metal", False),
    "ll_black": ((30, 32, 38), (62, 66, 74), (16, 18, 22), "smooth", False),
    "ll_wire": ((44, 42, 48), (80, 76, 84), (24, 22, 28), "bands", False),
    "ll_hide": ((104, 90, 84), (142, 126, 116), (66, 56, 54), "fur", False),
    "ll_copper": ((202, 116, 70), (244, 170, 122), (136, 70, 40), "metal", False),
    "ll_ghost": ((132, 246, 210), (232, 255, 246), (62, 176, 146), "flame", True),
    "ll_spark": ((255, 232, 130), (255, 255, 230), (230, 160, 40), "flame", True),
    "ll_red": ((255, 82, 58), (255, 206, 176), (170, 26, 28), "eye", True),
    # Cold Foundry
    "cf_iron": ((78, 80, 92), (124, 126, 140), (46, 48, 58), "metal", False),
    "cf_soot": ((52, 46, 50), (84, 76, 80), (30, 26, 30), "rock", False),
    "cf_crust": ((88, 62, 56), (128, 94, 82), (54, 36, 34), "rock", False),
    "cf_melt": ((255, 148, 48), (255, 238, 164), (214, 76, 22), "flame", True),
    "cf_white": ((255, 222, 140), (255, 252, 226), (250, 156, 60), "flame", True),
    "cf_blade": ((158, 162, 176), (218, 222, 234), (98, 102, 116), "metal", False),
    "cf_rust": ((146, 88, 60), (188, 126, 88), (96, 54, 38), "metal", False),
    "cf_grip": ((84, 58, 44), (122, 88, 66), (52, 34, 28), "bands", False),
    "cf_apron": ((112, 76, 52), (150, 108, 78), (72, 46, 32), "cloth", False),
    "cf_skin": ((142, 112, 96), (180, 148, 128), (96, 72, 62), "smooth", False),
    "cf_beard": ((92, 88, 90), (142, 138, 138), (54, 50, 54), "fur", False),
    "cf_gold": ((212, 162, 72), (250, 216, 136), (140, 98, 38), "metal", False),
    # Ledger Court
    "lc_black": ((32, 30, 40), (62, 60, 76), (16, 14, 22), "cloth", False),
    "lc_ink": ((52, 58, 86), (86, 94, 128), (30, 34, 54), "cloth", False),
    "lc_white": ((226, 224, 232), (250, 250, 254), (170, 170, 186), "cloth", False),
    "lc_face": ((214, 216, 226), (242, 244, 250), (156, 160, 180), "smooth", False),
    "lc_red": ((160, 38, 40), (206, 78, 70), (100, 20, 26), "cloth", False),
    "lc_gold": ((210, 166, 78), (250, 222, 146), (138, 102, 42), "metal", False),
    "lc_paper": ((236, 224, 190), (252, 246, 226), (190, 174, 136), "paper", False),
    "lc_wood": ((98, 62, 44), (138, 94, 68), (62, 38, 28), "grain", False),
    "lc_iron": ((84, 88, 98), (136, 142, 154), (48, 52, 60), "metal", False),
    "lc_blue": ((74, 116, 158), (122, 166, 204), (42, 72, 110), "smooth", False),
    "lc_hair": ((58, 40, 38), (96, 70, 62), (32, 22, 22), "fur", False),
    "lc_tiger": ((196, 142, 72), (228, 184, 116), (72, 46, 34), "bands", False),
    "lc_wisp": ((112, 196, 255), (232, 248, 255), (52, 112, 220), "flame", True),
    "lc_eye": ((255, 74, 62), (255, 214, 190), (170, 22, 34), "eye", True),
    "lc_horn": ((214, 196, 160), (242, 230, 204), (150, 130, 98), "horn", False),
    # Watching Stage
    "ws_night": ((36, 36, 78), (66, 64, 122), (18, 18, 44), "smooth", False),
    "ws_deep": ((20, 20, 48), (42, 40, 86), (10, 10, 26), "smooth", False),
    "ws_plate": ((186, 188, 212), (234, 236, 250), (124, 126, 156), "metal", False),
    "ws_gold": ((220, 180, 98), (255, 230, 160), (148, 112, 54), "metal", False),
    "ws_cloth": ((74, 62, 144), (116, 102, 192), (44, 36, 94), "cloth", False),
    "ws_star": ((255, 244, 190), (255, 255, 248), (244, 196, 100), "flame", True),
    "ws_line": ((160, 170, 255), (226, 232, 255), (104, 112, 230), "rune", True),
    "ws_mane": ((92, 78, 190), (170, 156, 250), (52, 44, 122), "flame", True),
    "ws_marble": ((214, 212, 228), (246, 246, 252), (160, 156, 182), "smooth", False),
    "ws_crack": ((196, 132, 255), (244, 220, 255), (124, 62, 206), "rune", True),
    "ws_claw": ((206, 206, 236), (248, 248, 255), (142, 142, 184), "bone", False),
})


def star(p, mat, x, y, z, r, d=0.5):
    """A four-pointed star, flat to the front."""
    p.box(mat, x - r, y - r * 0.2, z - d / 2, 2 * r, r * 0.4, d)
    p.box(mat, x - r * 0.2, y - r, z - d / 2, r * 0.4, 2 * r, d)
    p.box(mat, x - r * 0.46, y - r * 0.46, z - d / 2 - 0.05, r * 0.92, r * 0.92, d + 0.1)
    if r > 1.2:
        kid(p, (x, y, z), (0, 0, math.pi / 4)).box(mat, -r * 0.62, -r * 0.14, -d * 0.4, r * 1.24, r * 0.28, d * 0.8)
        kid(p, (x, y, z), (0, 0, -math.pi / 4)).box(mat, -r * 0.62, -r * 0.14, -d * 0.4, r * 1.24, r * 0.28, d * 0.8)


def cable(p, mat, at, rot, l, w=0.7, sag=0.25, tip=None, spark=None, n=3):
    """A torn cable that droops: sections hinged on each other, bare wire at the end."""
    q = kid(p, at, rot)
    for i in range(n):
        q.box(mat, -w / 2, -l / n - 0.1, -w / 2, w, l / n + 0.2, w)
        if i == 1:
            q.box("ll_copper", -w * 0.62, -l / n * 0.6, -w * 0.62, w * 1.24, 0.35, w * 1.24)
        q = kid(q, (0, -l / n, 0), (-sag, 0, 0))
    if tip:
        for a in (-0.4, 0.1, 0.5):
            kid(q, (0, 0.2, 0), (a * 0.6, 0, a)).box(tip, -w * 0.16, -1.5, -w * 0.16, w * 0.32, 1.6, w * 0.32)
    if spark:
        kid(q, (0, -1.3, 0), (0.5, 0.5, 0.78)).box(spark, -0.4, -0.4, -0.4, 0.8, 0.8, 0.8)
    return q


# ---------------------------------------------------------------- the Lost Line

def strapling():
    """A passenger of the last train who never let go. Loose suit, no face to speak of, arms pulled long by years of
    hanging on; the strap and a stretch of the bar are still in its left hand."""
    suit, sd, shirt, tie, skin, sk2, blk = "ll_suit", W.dk("ll_suit"), "ll_shirt", "ll_tie", "ll_skin", W.dk("ll_skin"), "ll_black"
    root, body, head, e = W.person(12, 12, 7.4, 4.0, 16, 2.2, suit, suit, lean=0.26)
    body.box(shirt, -1.7, -11.9, -2.35, 3.4, 8.0, 0.6)
    for i in range(4):
        body.box(sd, -0.25, -11.0 + i * 1.8, -2.55, 0.4, 0.4, 0.3)
    for s in (1, -1):                                                         # collar, jacket fronts, lapels, creases, pockets
        kid(body, (s * 0.9, -12.0, -2.2), (0.1, 0, s * 0.5)).box(shirt, -1.0, -0.5, -0.7, 2.0, 1.2, 0.9)
        q = kid(body, (s * 1.4, -12.2, -2.4), (0.03, s * -0.08, s * -0.05))
        side_box(q, suit, s, 0, 0, -0.5, 2.8, 6.4, 1.0)
        side_box(q, suit, s, 0.2, 6.0, -0.7, 2.9, 5.6, 1.1)
        kid(q, (s * 0.2, 0.4, -0.7), (0, 0, s * 0.18)).box(sd, -0.7, 0, -0.2, 1.4, 4.4, 0.5)
        kid(q, (s * 0.3, 1.2, -0.75), (0, 0, s * 0.9)).box(sd, -0.8, -0.35, -0.2, 1.6, 0.8, 0.5)
        side_box(q, sd, s, 0.8, 7.6, -0.95, 1.9, 0.6, 0.4)
        kid(q, (s * 1.8, 5.2, -0.7), (0, 0, s * 0.5)).box(sd, -1.3, -0.15, -0.15, 2.6, 0.3, 0.4)
        kid(body, (s * 3.0, -11.9, 0), (0, 0, s * 0.25)).box(suit, -1.7, -0.7, -2.4, 3.4, 1.6, 4.8, s < 0)
        for i in range(3):
            kid(body, (s * 1.8, -10.0 + i * 3.0, 2.0), (0.05, 0, s * (0.3 - 0.2 * i))).box(suit if i % 2 else sd, -1.7, -1.2, -0.3, 3.4, 2.6, 0.9)
    q = kid(body, (0, -11.6, -2.7), (0.02, 0, 0.05))                              # crooked tie
    q.box(tie, -0.7, 0, -0.35, 1.4, 1.1, 0.7)
    q.box(tie, -0.45, 1.0, -0.2, 0.9, 3.0, 0.45)
    q = kid(q, (0, 3.8, 0), (-0.12, 0, -0.14))
    q.box(tie, -0.65, 0, -0.2, 1.3, 3.2, 0.45)
    q.box(tie, -0.35, 3.0, -0.2, 0.7, 0.8, 0.45)
    for n, s in LR:
        c = body.add(Part(f"coat_{n}", (s * 2.2, -0.8, 0.4), (0.12, 0, s * -0.1)))
        A.drape(c, suit, 3.8, 5.0 + (s > 0) * 1.4, 3, at=(0, 0, -2.4), rx=-0.06, alt=sd, rag=0.35, seed=3 + s, t=0.45)
        A.drape(c, suit, 3.8, 5.6 + (s > 0) * 1.4, 3, at=(0, 0, 2.0), rx=0.10, alt=sd, rag=0.35, seed=5 + s, t=0.45)
        A.drape(c, sd, 4.4, 5.2, 3, at=(s * 1.9, 0, -0.2), face=math.pi / 2, rx=0.05 * s, alt=suit, rag=0.3, seed=7 + s, t=0.45)
    head.rot = (0.35, 0, 0.22)
    head.box(skin, -0.95, -1.8, -0.9, 1.9, 2.4, 1.8)
    for s in (1, -1):
        kid(head, (s * 0.7, -1.6, -0.8), (0.1, 0, s * -0.2)).box(sk2, -0.2, 0, -0.2, 0.4, 2.4, 0.5)
    head.box(skin, -2.5, -7.4, -2.6, 5.0, 4.2, 5.0)
    head.box(skin, -2.1, -4.0, -2.7, 4.2, 1.8, 4.2)
    head.box(skin, -1.7, -2.8, -2.6, 3.4, 0.9, 1.6)
    q = kid(head, (0, -5.4, -2.7), (-0.14, 0, 0))
    q.box(skin, -0.4, 0, -0.5, 0.8, 1.7, 0.9)
    for s in (1, -1):                                                         # hollows where the eyes ought to be, a small light far in
        A.eye(head, s, (1.2, -5.0, -2.7), 1.5, 1.2, ("socket", blk), yaw=0.12, tilt=-0.25, brow=skin, deep=0.4)
        side_box(head, "ll_ghost", s, 0.95, -5.0, -3.4, 0.5, 0.5, 0.35)
        kid(head, (s * 1.85, -3.8, -2.7), (0.1, 0, s * -0.3)).box(sk2, -0.3, -0.6, -0.2, 0.6, 1.8, 0.5)              # sunken cheeks
        side_box(head, skin, s, 2.4, -5.4, -0.6, 0.6, 1.8, 1.1)
        side_box(head, sk2, s, 2.75, -5.0, -0.4, 0.35, 1.0, 0.6)
    for i in range(9):                                                        # flat wet hair, parted and combed over
        x = (i - 4) * 0.62
        lock(head, blk, (x, -7.7 + abs(x) * 0.12, -2.2), (-0.35, 0, -0.45 - x * 0.05), 0.9, 2.6 + (i * 3 % 4) * 0.5, 0.5)
        lock(head, blk, (x, -7.8 + abs(x) * 0.12, 2.0), (0.10, 0, -x * 0.04), 0.9, 5.2 + (i % 3) * 0.7, 0.7)
    head.box(blk, -2.5, -8.0, -2.4, 5.0, 0.9, 4.9)
    for s in (1, -1):
        for z in (-1.6, -0.4, 0.8, 1.9):
            lock(head, blk, (s * 2.4, -7.6, z), (0.05, 0, s * -0.12), 0.7, 3.0 + (z > 0) * 1.8, 1.1)
    jaw = head.add(Part("jaw", (0, -2.4, -0.6), (0.3, 0, 0)))
    jaw.box(skin, -1.7, 0, -2.1, 3.4, 1.2, 2.9)
    jaw.box(skin, -1.1, 0.8, -2.3, 2.2, 0.8, 1.6)
    jaw.box(blk, -1.4, -0.45, -1.9, 2.8, 0.6, 1.8)
    for i in range(5):
        jaw.box("ll_ring", -1.3 + i * 0.55, -0.7, -2.1, 0.4, 0.8, 0.4)
        head.box("ll_ring", -1.3 + i * 0.55, -2.1, -2.6, 0.4, 0.7, 0.4)
    for side, s in LR:
        a, f, w = arm_of(body, side), e[f"fore_{side}"], e[f"arm_{side}"]
        A.limb(a, suit, 7.4, 3.2, 2.7, s=s, y=-0.8)
        for i in range(4):                                                    # creased sleeve, frayed at the end, cuff, bony wrist
            kid(a, (0, 0.8 + i * 1.7, 0), (0.12 * (-1) ** i, 0, 0.14 * (-1) ** i)).box(sd if i % 2 else suit, -1.65, -0.45, -1.65, 3.3, 0.9, 3.3)
        A.skirt(f, suit, 2.8, 2.8, -0.6, 2.0, 2, lean=-0.05, alt=sd, rag=0.4)
        f.box(shirt, -1.2, 1.2, -1.2, 2.4, 0.9, 2.4, s < 0)
        f.box(sk2, -0.5, 1.8, -1.05, 1.0, 5.0, 0.5)
        if s < 0:
            A.hand(w, s, 2.2, skin, blk, fingers=4, fl=3.4, palm=2.0, curl=0.35, claw=0.9, y=-0.6)
        else:
            A.fist(w, s, 2.2, skin, sk2, y=-0.8, h=2.2)
        lg = leg_of(root, side)
        for p, l in ((lg, 5.6), (e[f"shin_{side}"], 4.4)):                       # loose trousers, a crease down the front
            A.limb(p, suit, l, 3.7, 3.3, s=s)
            p.box(sd, -0.25, 0, -2.05, 0.5, l, 0.5)
            for i in range(2):
                kid(p, (0, l * (0.35 + 0.4 * i), 0), (0.1, 0, 0.16 * (-1) ** i)).box(sd, -1.85, -0.3, -1.85, 3.7, 0.6, 3.7)
        A.boot(e[f"leg_{side}"], s, 2.6, 4.4, blk, sd, h=1.6)
    la, ra = arm_of(body, "l"), arm_of(body, "r")
    la.rot, ra.rot = (-2.7, 0, 0.18), (-0.5, 0, 0.1)                             # one arm up, one groping ahead
    h = e["arm_l"].add(Part("hand_l", (0, 0.4, 0), (2.7, 0, 0)))
    r = kid(h, (0, -1.6, 0))
    for i in range(12):                                                       # the hand ring, round
        a = i * math.pi / 6
        kid(r, (math.sin(a) * 2.1, -math.cos(a) * 2.1, 0), (0, 0, a)).box("ll_ring", -0.65, -0.4, -0.45, 1.3, 0.8, 0.9)
    h.box("ll_ring", -0.9, -4.4, -0.6, 1.8, 0.9, 1.2)
    for i in range(3):
        kid(h, (0, -4.6 - i * 2.0, 0), (0, 0.12 * (-1) ** i, 0)).box("ll_strap", -0.8, -2.0, -0.25, 1.6, 2.2, 0.5)
    for i in range(3):
        h.box("ll_steel", -5.6 + i * 3.2, -10.7 - 0.1 * (i == 1), -0.7 - 0.1 * (i == 1), 3.3, 1.4 + 0.2 * (i == 1), 1.4 + 0.2 * (i == 1))
    h.box("ll_strap", -1.0, -11.0, -1.0, 2.0, 2.0, 2.0)
    for x, sg in ((-5.6, -1), (4.0, 1)):                                       # torn ends of the bar
        for i in range(3):
            A.shard(h, "ll_steel", (x, -10.0 + (i - 1) * 0.4, (i - 1) * 0.4), (0, 0, sg * (1.4 + 0.25 * i)), 0.4, 1.3 + 0.4 * i)
    return root


def cablegnaw():
    """Something between a rat and a hound that lives on the third rail: bald flanks, a mane of torn cable, copper teeth
    and a tail that still carries the current."""
    hide, hd, skin, sk2, cop, wire, sp, blk = "ll_hide", W.dk("ll_hide"), "ll_skin", W.dk("ll_skin"), "ll_copper", "ll_wire", "ll_spark", "ll_black"
    root = Part("root")
    body = root.add(Part("body", (0, 14, 0)))
    hull(body, hide, 7.4, 7.6, 7.6, y=-0.8, z=-6.4)                               # deep chest, tucked waist, high rump
    hull(body, skin, 6.0, 5.6, 6.0, y=-1.0, z=-0.4)
    hull(body, hide, 6.6, 6.4, 5.4, y=-1.4, z=3.0)
    body.box(skin, -2.2, 1.8, -5.6, 4.4, 1.4, 6.6)
    for i in range(7):                                                        # vertebrae with copper contacts on them
        z = -5.6 + i * 2.0
        q = kid(body, (0, -4.6 + 0.35 * abs(i - 2) * (i < 5) * 0.5, z), (0.15, 0, 0))
        q.box(hd, -0.9, -0.6, -0.8, 1.8, 1.0, 1.6)
        q.box(cop, -0.45, -1.5, -0.45, 0.9, 1.2, 0.9)
        q.box(cop, -0.7, -1.0, -0.2, 1.4, 0.35, 0.4)
        if i % 3 == 1:
            kid(q, (0, -1.9, 0), (0.5, 0.5, 0.7)).box(sp, -0.4, -0.4, -0.4, 0.8, 0.8, 0.8)
    for s in (1, -1):
        for i in range(6):                                                    # ribs under bald skin
            z = -3.4 + i * 1.25
            w = 3.55 - max(0, i - 2) * 0.16
            kid(body, (s * w, -3.4, z), (0.24, 0, s * 0.05)).box(sk2 if i % 2 else skin, -0.35, 0, -0.35, 0.7, 4.6 - 0.3 * i, 0.7, s < 0)
        for i in range(3):                                                    # cables grown through the flank
            q = kid(body, (s * (3.4 - i * 0.2), -2.6 + i * 1.6, -4.6 + i * 1.4), (0.1 * (i - 1), s * 0.05, 0))
            q.box(wire, -0.4, -0.4, 0, 0.8, 0.8, 4.6)
            kid(q, (0, 0, 4.4), (0.35 * (-1) ** i, 0, 0)).box(wire, -0.4, -0.4, 0, 0.8, 0.8, 4.0)
            q.box(cop, -0.55, -0.55, 1.8, 1.1, 1.1, 0.5)
            q.box(sk2, -0.6, -0.6, -0.5, 1.2, 1.2, 0.8)
        for i in range(6):                                                    # patchy fur: shoulders and rump
            lock(body, hide if i % 2 else hd, (s * (3.0 + 0.2 * (i % 2)), -4.0 + (i % 3) * 1.6, -5.8 + (i // 3) * 1.4), (0.7, 0, s * -0.12), 1.5, 3.0, 0.7)
            lock(body, hide if i % 2 else hd, (s * 2.7, -3.8 + (i % 3) * 1.4, 3.6 + (i // 3) * 1.8), (0.7, 0, s * -0.12), 1.4, 2.8, 0.7)
        for i in range(4):
            lock(body, hd, (s * (0.6 + 0.6 * (i % 2)), 2.0, -5.4 + i * 1.5), (0.3, 0, s * -0.1), 0.9, 1.8, 0.6)
    neck = body.add(Part("neck", (0, -2.4, -5.8), (0.35, 0, 0)))
    hull(neck, hide, 5.0, 5.4, 6.4, y=-0.1, z=-5.0)
    for i in range(5):
        lock(neck, hd, ((i - 2) * 0.9, 2.0, -3.4 + (i % 2)), (0.4, 0, (2 - i) * 0.12), 1.2, 3.0, 0.7)
    mane = neck.add(Part("mane", (0, -2.0, -1.4)))
    for i in range(11):
        a = (i - 5) * 0.32
        c = mane.add(Part(f"cable{i}", (math.sin(a) * 2.4, -0.4 + abs(a) * 1.1, (i % 3) * 1.0 - 1), (-0.75 - 0.2 * (i % 3), 0, a * 0.95)))
        cable(c, wire, (0, 0, 0), (0, 0, 0), 6.0 - abs(i - 5) * 0.35 + (i % 2), 0.95, 0.22, cop, sp if i % 3 == 0 else None)
        cable(c, blk if i % 2 else wire, (0.5, 0, 0.7), (-0.35, 0, 0.12), 4.0, 0.6, 0.35, cop)
    head = neck.add(Part("head", (0, -0.6, -4.0), (-0.15, 0, 0)))
    hull(head, hide, 5.0, 4.8, 5.0, y=-0.5, z=-4.2)
    m = {"fur": hide, "dark": hd, "nose": blk, "socket": "socket", "lip": blk, "tooth": cop, "mouth": "ll_tie", "tongue": "ll_tie"}
    A.muzzle(head, m, -3.8, 4.6, 3.5, 2.3, 3.0, 2.2, -1.6, nose=0.85, tooth_n=4, fang_h=0, whisk=wire)
    for s in (1, -1):                                                         # long gnawing teeth of copper
        q = kid(head, (s * 0.5, 0.6, -8.1), (0.12, 0, 0))
        q.box(cop, -0.42, 0, -0.35, 0.84, 1.5, 0.7)
        q.box(cop, -0.34, 1.4, -0.25, 0.68, 0.9, 0.5)
        A.eye(head, s, (1.55, -1.7, -4.1), 1.3, 1.0, ("socket", sp), yaw=0.4, tilt=0.3, brow=hd, slit=blk)
        lock(head, hd, (s * 2.3, -0.6, -2.8), (0.8, 0, s * -0.3), 1.3, 3.0, 0.7)
        lock(head, hide, (s * 2.3, 0.6, -2.0), (0.7, 0, s * -0.2), 1.2, 2.6, 0.7)
        kid(head, (s * 1.4, -3.0, -2.8), (0.2, 0, s * 0.3)).box(sk2, -0.6, -0.2, -0.2, 1.2, 0.4, 2.0)              # scars
    jaw = head.add(Part("jaw", (0, 1.4, -3.4), (0.25, 0, 0)))
    A.lower_jaw(jaw, m, 4.4, 2.8, 1.9, h=1.1, tooth_n=3, fang_h=1.7)
    for n, s in LR:
        q = head.add(Part(f"ear_{n}", (s * 1.8, -2.2, -0.8), (-0.3, 0, s * 0.45)))
        A.ear(q, s, skin, "ll_tie", 3.0, 4.2, 0.6, notch=s > 0)
        for i in range(3):
            q.box(sk2, -0.8 + i * 0.7, -3.0 + abs(i - 1) * 0.8, 0.2, 0.2, 2.6, 0.25)
        q.box(cop, s * 1.0 - 0.3, -2.0, -0.5, 0.6, 0.8, 1.0)
    for name, s, z in (("fl", 1, -4.4), ("fr", -1, -4.4), ("bl", 1, 5.0), ("br", -1, 5.0)):
        lg = root.add(Part(f"leg_{name}", (s * 2.7, 14.6, z)))
        fr = z < 0
        w = 2.9 if fr else 3.4
        lg.box(hide, -w * 0.45, -2.4, -w * 0.6, w * 0.9, 3.8, w * (1.15 if fr else 1.35), s < 0)
        q = kid(lg, (0, 0.8, 0.0), (0.12 if fr else -0.28, 0, 0))
        A.limb(q, hide, 3.0, w * 0.85, w * 0.6, w * 1.0, w * 0.7, s)
        for i in range(3):
            lock(lg, hd if i % 2 else hide, (s * w * 0.42, -1.6 + i * 1.0, -0.8 + i * 0.5), (0.35, 0, s * -0.1), 1.3, 2.4, 0.6)
        lo = lg.add(Part(f"leg_{name}_low", (0, 3.2, 0.2 if fr else -0.6), (-0.18 if fr else 0.35, 0, 0)))
        blob(lo, skin, 0, 0, 0.1, 1.05)
        A.limb(lo, skin, 5.4, 1.7, 1.1, 1.8, 1.2, s)
        lo.box(sk2, -0.3, 0.4, 0.4, 0.6, 4.2, 0.6)
        for i in range(3):                                                    # wire wound round the shank
            kid(lo, (0, 1.2 + i * 1.1, 0), (0.2, 0, 0.25 * (-1) ** i)).box(wire if i != 1 else cop, -1.05, -0.25, -1.1, 2.1, 0.5, 2.2)
        ft = lo.add(Part(f"leg_{name}_foot", (0, 5.2, 0), (0.18 if fr else -0.35, 0, 0)))
        A.paw(ft, s, 2.5, 2.9, skin, sk2, cop, toes=4, h=1.0, cl=1.1)
    p, pv, rt = body, (0, -2.0, 7.4), (0.5, 0, 0)
    for i in range(5):
        t = p.add(Part(f"tail{i + 1}", pv, rt))
        w = 1.9 - i * 0.22
        t.box(wire, -w / 2, -w / 2, 0, w, w, 4.4)
        for k in range(4):                                                    # ribbed insulation, copper showing where it split
            t.box(cop if (i + k) % 4 == 1 else blk, -w / 2 - 0.18, -w / 2 - 0.18, 0.3 + k * 1.05, w + 0.36, w + 0.36, 0.5)
        if i in (1, 3):
            kid(t, (0, -w * 0.5, 2.2), (0.5, 0.4, 0.7)).box(sp, -0.35, -0.35, -0.35, 0.7, 0.7, 0.7)
            lock(t, wire, (0, -w * 0.4, 1.4), (-0.9, 0, 0.4), 0.4, 2.2, 0.4, up=True)
        p, pv, rt = t, (0, 0, 4.2), (-0.32, 0, 0)
    for a in (0, 0.8, -0.8):
        f = p.add(Part(f"fray{0 if a == 0 else 1 if a > 0 else 2}", (0, 0, 4.2), (0, a, 0)))
        for k in range(3):
            q = kid(f, (0, 0, 0), ((k - 1) * 0.45, 0.2 * (k - 1), 0))
            q.box(cop, -0.16, -0.16, 0, 0.32, 0.32, 2.0)
            kid(q, (0, 0, 1.9), (0.4, 0, 0)).box(cop, -0.12, -0.12, 0, 0.24, 0.24, 1.0)
        kid(f, (0, 0, 2.8), (0.6, 0.6, 0.78)).box(sp, -0.5, -0.5, -0.5, 1.0, 1.0, 1.0)
    return root


def halvorn():
    """The last conductor. The uniform still fits; the man inside is mostly tunnel. His head is the lamp of the engine he
    would not leave, a ticket punch as long as he is tall hangs from his right hand, a lantern from the left."""
    gr, gd, brs, bd, stl, blk, gh, ring_, strap = "ll_green", W.dk("ll_green"), "ll_brass", W.dk("ll_brass"), "ll_steel", "ll_black", "ll_ghost", "ll_ring", "ll_strap"
    root, body, head, e = W.person(15, 17, 10, 5.6, 15, 3.2, gr, gr, lean=0.1)
    hull(body, gr, 12.0, 6.8, 8.6, y=-14.0, z=-3.2 - 1.0)
    for s in (1, -1):                                                         # double-breasted greatcoat over a glow
        q = kid(body, (s * 0.5, -17.4, -3.7), (0.05, s * -0.10, 0))
        side_box(q, gr, s, 0, 0, -0.6, 5.4, 7.0, 1.3)
        side_box(q, gr, s, 0, 6.8, -0.4, 4.9, 6.6, 1.2)
        side_box(q, brs, s, 0.0, 0.4, -0.8, 0.35, 12.6, 0.4)
        kid(q, (s * 0.7, 0.2, -0.7), (0, 0, s * 0.28)).box(gd, -1.0, 0, -0.35, 2.0, 5.2, 0.7)
        kid(q, (s * 1.0, 1.4, -0.8), (0, 0, s * 1.0)).box(gd, -1.1, -0.4, -0.3, 2.2, 1.0, 0.6)
        for i in range(4):
            y = 2.2 + i * 2.9
            drum(kid(q, (s * 1.7, y, -0.8), (math.pi / 2, 0, 0)), brs, 0.7, -0.05, 0.6)
            q.box(bd, s * 1.7 - 0.2, y - 0.2, -1.55, 0.4, 0.4, 0.3)
            kid(q, (s * 2.9, y, -0.75), (0, 0, 0)).box(brs, -0.8, -0.1, -0.1, 1.6, 0.25, 0.3)
        side_box(q, gd, s, 1.6, 9.6, -0.8, 2.6, 0.8, 0.5)
        kid(body, (s * 5.2, -16.9, 0), (0, 0, s * 0.18)).box(gr, -2.4, -1.0, -3.4, 4.8, 2.2, 6.8, s < 0)
    body.box(gh, -0.4, -16.6, -4.0, 0.8, 12.6, 0.5)                              # the coat does not quite close
    for i in range(5):
        kid(body, (0, -15.8 + i * 2.5, -4.3), (0, 0, 0.5 * (-1) ** i)).box(gh, -0.9, -0.12, -0.1, 1.8, 0.25, 0.3)
    A.belt(body, blk, brs, 11.2, 7.4, -4.0, 1.7)
    for x, w in ((-3.6, 2.4), (3.4, 2.8)):                                      # ticket pouch and whistle
        body.box(strap, x - w / 2, -3.2, -4.4, w, 2.8, 1.4)
        body.box(brs, x - 0.3, -2.4, -4.65, 0.6, 0.6, 0.4)
        body.box(ring_, x - w * 0.3, -3.7, -4.1, w * 0.6, 0.9, 0.3)
    for i in range(6):
        body.box(brs, -3.0 + i * 0.35, -13.6 + i * 1.3 - (i > 3) * (i - 3) * 1.6, -4.95, 0.4, 0.9, 0.3)        # watch chain
    q = kid(body, (0, -17.4, -0.4), (0.1, 0, 0))                                  # high collar
    for i in range(10):
        a = i * math.pi / 5
        kid(q, (math.sin(a) * 2.9, 0, -math.cos(a) * 2.7), (0, -a, 0)).box(gd if i % 2 else gr, -1.05, -2.2, -0.4, 2.1, 2.6, 0.8)
    for n, s in LR:
        q = kid(body, (s * 6.0, -18.1, 0), (0, 0, s * 0.10))                      # epaulettes with fringe
        side_box(q, brs, s, -2.2, -0.5, -2.7, 5.0, 0.8, 5.4)
        side_box(q, bd, s, -1.8, -0.9, -2.0, 4.2, 0.6, 4.0)
        side_box(q, gd, s, -1.4, -1.1, -1.3, 3.4, 0.4, 2.6)
        for i in range(9):
            a = -1.4 + i * 0.35
            q2 = kid(q, (s * (1.4 + math.cos(a) * 1.5), 0, math.sin(a) * 2.8), (math.sin(a) * -0.2, 0, s * -0.15))
            q2.box(brs if i % 2 else bd, -0.38, 0, -0.38, 0.76, 1.8, 0.76)
            q2.box(brs, -0.28, 1.7, -0.28, 0.56, 1.0, 0.56)
        c = body.add(Part(f"coat_{n}", (s * 2.9, -2.4, 0), (0, 0, s * -0.07)))
        A.drape(c, gr, 5.4, 13.6, 4, at=(0, 0, -3.2), rx=-0.05, alt=gd, hem=brs, t=0.5)
        A.drape(c, gr, 5.8, 14.6, 4, at=(0, 0, 3.0), rx=0.07, alt=gd, hem=brs, t=0.5, rag=0.12)
        A.drape(c, gd, 6.4, 13.8, 4, at=(s * 2.7, 0, 0), face=math.pi / 2, rx=0.05 * s, alt=gr, hem=brs, t=0.5)
        for i in range(3):
            c.box(brs, s * 1.4 - 0.4, 1.6 + i * 3.0, -4.35 - i * 0.12, 0.8, 0.8, 0.5)
    for i, x in enumerate((-3.4, 0, 3.4)):                                      # torn hand straps hang down his back
        l = 12.0 + (i % 2) * 3
        t = body.add(Part(f"strap{i}", (x, -15.0, 4.8), (0.22, 0, x * 0.03)))
        for k in range(4):
            kid(t, (0, k * l / 4, 0), (0.05 * (-1) ** k, 0.1 * (-1) ** k, 0)).box(strap, -0.8, 0, -0.25, 1.6, l / 4 + 0.2, 0.5)
        t.box(brs, -1.0, 0.4, -0.45, 2.0, 0.9, 0.9)
        ring(kid(t, (0, l + 1.6, 0)), ring_, 1.6, 10, (1.0, 0.65, 0.8))
    head.pivot = (0, -17.2, -0.4)
    for i in range(3):
        head.box(blk if i % 2 else stl, -1.6, -2.9 + i * 1.0, -1.6, 3.2, 1.0, 3.2)
    drm = kid(head, (0, -6.5, 0), (math.pi / 2, 0, 0))                            # the lamp housing: a riveted drum lying on its side
    drum(drm, blk, 4.0, -3.2, 6.6)
    drum(drm, stl, 3.2, -4.1, 1.0)
    drum(drm, stl, 2.0, -4.8, 0.9)
    drum(drm, brs, 4.3, -1.2, 0.8)
    for i in range(14):                                                       # brass rim with bolts
        a = i * 2 * math.pi / 14
        q = kid(head, (math.sin(a) * 4.0, -6.5 - math.cos(a) * 4.0, -4.0), (0, 0, a))
        q.box(brs, -1.0, -0.65, -0.9, 2.0, 1.3, 1.7)
        if i % 2:
            q.box(bd, -0.35, -0.35, -1.15, 0.7, 0.7, 0.4)
    head.box(gh, -3.4, -8.2, -4.0, 6.8, 3.4, 1.0)
    head.box(gh, -1.7, -9.9, -4.0, 3.4, 6.8, 1.0)
    head.box(gh, -2.7, -9.2, -4.0, 5.4, 5.4, 1.0)
    head.box("glint", -1.9, -8.4, -4.2, 1.6, 1.0, 0.4)
    for i in range(3):                                                        # a grille that ends up reading as eyes and teeth
        head.box(stl, -3.3 + abs(i - 1) * 0.6, -8.0 + i * 1.7, -4.8, 6.6 - abs(i - 1) * 1.2, 0.45, 0.5)
    for i in range(5):
        head.box(stl, -2.5 + i * 1.15, -6.3 if i != 2 else -9.8, -4.75, 0.4, 2.9 if i != 2 else 6.6, 0.45)
    for s in (1, -1):
        A.eye(head, s, (1.55, -7.3, -4.4), 1.5, 0.7, ("socket", "ll_ghost"), yaw=0.1, tilt=0.25, brow=blk, deep=0.4)
        q = kid(head, (s * 4.0, -6.5, 0.4))                                       # side brackets and vents
        side_box(q, brs, s, -0.2, -1.2, -1.2, 0.8, 2.4, 2.4)
        side_box(q, bd, s, 0.5, -0.6, -0.6, 0.5, 1.2, 1.2)
        for i in range(3):
            side_box(head, stl, s, 3.6, -9.2 + i * 0.7, 0.6 - i * 0.2, 0.6, 0.35, 2.4)
    cap = head.add(Part("mane", (0, -10.4, 0), (0.04, 0, 0.08)))
    drum(cap, brs, 4.5, -1.5, 0.8)
    drum(cap, gr, 4.3, -2.2, 2.5)
    for i in range(12):                                                       # soft crown in panels, peak in front
        a = i * math.pi / 6
        kid(cap, (0, -3.2, 0), (0, -a, 0)).box(gr if i % 2 else gd, -1.45, -1.2, -5.5, 2.9, 2.0, 5.0)
    drum(cap, gr, 4.6, -4.9, 0.8)
    drum(cap, brs, 0.8, -5.4, 0.7)
    q = kid(cap, (0, -0.3, -3.4), (0.22, 0, 0))
    q.box(blk, -3.4, -0.35, -2.6, 6.8, 0.6, 3.0)
    q.box(blk, -2.6, -0.3, -3.5, 5.2, 0.55, 1.2)
    q.box(brs, -3.5, -0.55, -0.2, 7.0, 0.5, 0.6)
    w = kid(cap, (0, -2.6, -5.6))                                             # badge: a winged wheel
    ring(w, brs, 1.1, 8, (0.8, 0.45, 0.6))
    for s in (1, -1):
        for i in range(3):
            kid(w, (s * 1.0, 0.2 - i * 0.4, 0), (0, 0, s * (0.1 + i * 0.2))).box(brs, 0 if s > 0 else -2.2 + i * 0.4, -0.2, -0.2, 2.2 - i * 0.4, 0.4, 0.4)
        kid(w, (0, 0, 0), (0, 0, s * 0.78)).box(bd, -1.0, -0.15, -0.15, 2.0, 0.3, 0.3)
    r = head.add(Part("f2_glare", (0, -6.4, -4.7)))                             # second half: the lamp turns red
    r.box("ll_red", -3.1, -1.7, -0.3, 6.2, 3.4, 0.6)
    r.box("ll_red", -1.7, -3.1, -0.3, 3.4, 6.2, 0.6)
    r.box("ll_red", -2.5, -2.5, -0.3, 5.0, 5.0, 0.6)
    for i in range(8):
        a = i * math.pi / 4 + 0.2
        kid(r, (math.sin(a) * 3.6, -math.cos(a) * 3.6, -0.6), (0, 0, a)).box("ll_red", -0.22, -1.6, -0.15, 0.44, 1.8, 0.3)
    for side, s in LR:
        a, f, w = arm_of(body, side), e[f"fore_{side}"], e[f"arm_{side}"]
        A.limb(a, gr, 7.2, 4.4, 3.8, s=s, y=-1.2)
        for i in range(3):
            kid(a, (0, 1.4 + i * 1.8, 0), (0.1, 0, 0.12 * (-1) ** i)).box(gd if i % 2 else gr, -2.25, -0.6, -2.25, 4.5, 1.2, 4.5)
        A.cuff(f, s, gr, brs, 0.8, 3.6, 4.2, 4.2)
        for i in range(3):
            side_box(f, brs, s, 1.9, 1.6 + i * 0.9, -0.3, 0.6, 0.5, 0.6)
        f.box("ll_shirt", -1.7, 4.2, -1.7, 3.4, 0.9, 3.4, s < 0)
        A.fist(w, s, 3.6, ring_, W.dk(ring_), y=-1.4, h=3.0)
        sh = e[f"shin_{side}"]
        A.limb(sh, gr, 6.0, 4.2, 3.8, s=s)
        A.boot(e[f"leg_{side}"], s, 4.0, 6.0, blk, bd, h=4.0)
        for i in range(3):
            side_box(e[f"leg_{side}"], brs, s, 1.7, -3.4 + i * 1.0, -0.8, 0.5, 0.5, 0.5)
    ra, la = arm_of(body, "r"), arm_of(body, "l")
    ra.rot, la.rot = (-0.5, 0, 0.12), (-0.35, 0, -0.18)
    h = e["arm_r"].add(Part("hand_r", (0, 0.6, 0), (1.0, 0, 0)))                  # the ticket punch: a pair of steel jaws
    for n, s in LR:
        g = h.add(Part(f"punch_{n}", (0, -1.0, 0), (0, 0, s * 0.10)))
        x = s * 0.7
        g.box(stl, x - 0.7, 0, -0.8, 1.4, 5.0, 1.6, s < 0)
        g.box(stl, x - 0.6, 4.8, -0.7, 1.2, 4.8, 1.4, s < 0)
        for i in range(5):
            g.box(strap if i % 2 else blk, x - 0.85, 3.4 + i * 1.2, -0.95, 1.7, 1.0, 1.9, s < 0)
        ring(kid(g, (x + s * 1.0, 10.9, 0)), brs, 1.4, 8, (1.1, 0.7, 0.8))
        j = h.add(Part(f"punch_jaw_{n}", (0, -1.0, 0), (0, 0, s * -0.16)))
        for i in range(4):                                                    # stepped beam with a web, bolts, saw teeth inside
            w = 2.6 - i * 0.2
            j.box(stl, s * 1.2 - w / 2, -4.3 - i * 4.2, -1.2 + i * 0.05, w, 4.4, 2.4 - i * 0.1, s < 0)
            j.box(blk, s * 1.2 - w * 0.28, -3.8 - i * 4.2, -1.4, w * 0.56, 3.2, 2.8, s < 0)
            j.box(brs, s * 1.2 - 0.4, -4.5 - i * 4.2, -1.55, 0.8, 0.8, 3.1, s < 0)
        for q in range(6):
            A.shard(j, "ll_red" if q % 2 else stl, (s * 0.2, -4.6 - q * 2.1, 0), (0, 0, s * -1.4), 1.0, 1.5)
        j.box(stl, s * 0.6 - 1.4, -19.6, -1.5, 2.8, 3.2, 3.0, s < 0)
        j.box(brs, s * 0.6 - 1.5, -17.0, -1.6, 3.0, 0.6, 3.2, s < 0)
        j.box(stl, s * 0.2 - 0.7, -20.4, -0.8, 1.4, 1.2, 1.6, s < 0)
    drum(kid(h, (0, -1.2, 0), (math.pi / 2, 0, 0)), brs, 2.0, -1.7, 3.4)
    drum(kid(h, (0, -1.2, 0), (math.pi / 2, 0, 0)), stl, 1.0, -2.1, 4.2)
    lan = e["arm_l"].add(Part("hand_l", (0, 1.0, 0), (0.35, 0, 0.18)))
    for i in range(7):                                                        # wire handle, tin roof with a chimney, caged light
        a = -1.5 + i * 0.5
        kid(lan, (math.sin(a) * 2.3, 2.6 - math.cos(a) * 2.6, 0), (0, 0, a)).box(stl, -0.7, -0.25, -0.25, 1.4, 0.5, 0.5)
    drum(lan, gr, 1.1, 2.0, 1.0)
    drum(lan, gd, 1.8, 2.9, 0.8)
    drum(lan, gr, 2.7, 3.6, 1.3)
    drum(lan, gh, 1.9, 4.9, 4.6)
    lan.box("ll_spark", -0.6, 6.0, -0.6, 1.2, 2.4, 1.2)
    for i in range(8):
        a = i * math.pi / 4
        kid(lan, (math.sin(a) * 2.2, 4.8, math.cos(a) * 2.2), (0, a, 0)).box(brs, -0.25, 0, -0.25, 0.5, 4.8, 0.5)
    drum(lan, brs, 2.35, 7.0, 0.5)
    drum(lan, gr, 2.9, 9.4, 1.0)
    drum(lan, gd, 2.4, 10.3, 0.8)
    return root


# ---------------------------------------------------------------- the Cold Foundry

def slagling():
    """What drips off a forge that is never put out: a knee-high lump of slag with a belly of melt, a crooked grin and a
    ladle it stole for a hat."""
    cr, cd, soot, melt, wht, iron, rust = "cf_crust", W.dk("cf_crust"), "cf_soot", "cf_melt", "cf_white", "cf_iron", "cf_rust"
    root, body, head, e = W.person(5, 7.6, 7.6, 6.0, 8, 2.2, cr, cr, lean=0.12, lw=3.0)
    hull(body, cr, 8.6, 7.0, 7.2, y=-3.6, z=-3.6)
    blob(body, melt, 0, -3.0, -1.6, 2.7)                                       # belly of melt, crust plates floating on it
    body.box(wht, -1.3, -4.2, -4.5, 2.6, 2.0, 0.5)
    for i, (x, y, r) in enumerate(((-2.4, -5.0, 0.9), (2.3, -4.6, 1.0), (-1.9, -1.2, 0.8), (1.7, -0.8, 0.9), (0.2, -5.7, 0.8), (-0.4, -1.5, 0.6), (0.9, -2.5, 0.5))):
        kid(body, (x, y, -4.2 + abs(x) * 0.25), (0.1, x * -0.15, 0.5 * i)).box(soot, -r, -r * 0.7, -0.4, 2 * r, 1.4 * r, 0.9)
    A.rubble(body, (soot, cd), (-4.2, -7.0, -3.4, 8.4, 6.8, 7.0), 16, seed=4, size=(1.4, 2.8), faces=("s", "w", "e", "u"))
    for s in (1, -1):
        for i in range(2):
            kid(body, (s * 4.3, -5.4 + i * 2.6, -1.6), (0.4 * (-1) ** i, 0, 0)).box(melt, -0.25, -0.3, 0, 0.5, 0.6, 3.4)
        lock(body, melt, (s * 1.7, -0.6, -4.1), (0, 0, 0), 0.8, 2.0, 0.6)               # drips
    back = body.add(Part("shell", (0, -5.0, 3.0), (-0.2, 0, 0)))
    for i, (x, y, z, w) in enumerate(((-2.8, -2.6, -0.4, 2.6), (0.2, -3.4, -0.6, 3.0), (-1.2, -0.4, 0, 2.8), (2.0, -0.6, 0.0, 2.2), (-3.2, 0.6, 0, 2.0))):
        q = kid(back, (x + w / 2, y + w / 2, z + w * 0.4), (0.3 * (i % 3), 0.4 * i, 0.3 * (i % 2)))
        q.box(soot if i % 2 else cd, -w / 2, -w / 2, -w * 0.4, w, w, w * 0.8)
        A.shard(q, soot, (0, -w * 0.4, 0), (-0.5, 0, 0.2 * (-1) ** i), w * 0.5, w * 0.9)
    for i in range(3):
        kid(back, (-2.0 + i * 1.9, -0.4 + (i % 2), 0.9), (0, 0, 0.6 * (-1) ** i)).box(melt, -1.0, -0.3, -0.4, 2.0, 0.6, 1.2)
    head.pivot = (0, -6.8, -1.2)
    hull(head, cr, 7.0, 5.6, 6.2, y=-2.8, z=-3.6)
    A.rubble(head, (soot, cd), (-3.4, -5.4, -3.2, 6.8, 5.0, 5.8), 9, seed=8, size=(1.2, 2.2), t=0.6, faces=("s", "w", "e"))
    q = kid(head, (0.1, -2.7, -3.7), (-0.2, 0, 0.1))                             # a lump of a nose
    q.box(soot, -0.8, -0.3, -1.1, 1.6, 1.5, 1.4)
    q.box(cd, -0.55, -0.8, -0.6, 1.1, 0.9, 0.9)
    for s in (1, -1):
        k = 1.0 if s > 0 else 0.8                                              # one eye bigger than the other
        A.eye(head, s, (1.75, -3.1, -3.6), 1.7 * k, 1.35 * k, ("socket", wht), yaw=0.15, tilt=0.35 * k, brow=soot, slit=melt, deep=0.6)
        n = "l" if s > 0 else "r"
        q = head.add(Part(f"ear_{n}", (s * 3.0, -3.4, 0), (0, s * 0.4, s * -0.35)))
        for i, (l, h) in enumerate(((1.4, 2.4), (1.3, 1.8), (1.2, 1.1))):
            side_box(q, cr if i % 2 == 0 else cd, s, i * 1.2, -h * 0.55, -0.45 + i * 0.05, l, h, 0.9 - i * 0.1)
        side_box(q, melt, s, 0.4, -0.35, -0.65, 1.9, 0.6, 0.4)
        side_box(head, soot, s, 1.6, -1.8, -4.1, 1.8, 0.9, 1.0)
    jaw = head.add(Part("jaw", (0, -1.4, -0.8), (0.22, 0, 0.06)))
    hull(jaw, soot, 6.0, 2.2, 3.8, y=0.9, z=-3.4)
    jaw.box(melt, -2.4, -0.5, -3.0, 4.8, 0.7, 3.0)
    jaw.box(wht, -1.2, -0.6, -2.4, 2.4, 0.4, 2.0)
    for i, (x, h) in enumerate(((-2.3, 1.6), (-1.2, 0.9), (0.0, 1.4), (1.1, 0.8), (2.2, 1.7))):
        A.shard(jaw, iron if i % 2 == 0 else rust, (x, 0, -3.0), (0.1, 0, 0.1 * (-1) ** i), 0.8, h + 0.5)
        if i % 2:
            fangp = kid(head, (x, -1.5, -3.8), (0, 0, 0))
            fangp.box(iron, -0.35, 0, -0.3, 0.7, 0.9, 0.6)
    lock(jaw, melt, (1.8, 0.6, -3.3), (0, 0, 0), 0.7, 2.2, 0.5)
    lad = head.add(Part("mane", (0, -5.4, -0.4), (-0.12, 0, 0.2)))
    drum(lad, iron, 4.4, -0.9, 1.0)
    drum(lad, iron, 3.8, -2.2, 1.6)
    drum(lad, iron, 3.0, -3.4, 1.4)
    drum(lad, W.dk(iron), 1.8, -4.0, 0.8)
    drum(lad, rust, 4.55, -0.7, 0.4)
    kid(lad, (0, -0.6, -4.2), (0.35, 0, 0)).box(iron, -1.2, -0.5, -1.2, 2.4, 0.9, 1.6)          # pouring lip
    lock(lad, melt, (0.4, -0.4, -5.2), (0, 0, 0), 0.6, 1.8, 0.5)
    for i in range(4):
        q = kid(lad, (0, -1.6 - 0.12 * i * i, 3.4 + i * 1.9), (0.12 * i, 0, 0))
        q.box(rust if i % 2 else iron, -0.6, -0.45, 0, 1.2, 0.9, 2.1)
    ring(kid(lad, (0, -3.0, 11.4), (0, math.pi / 2, 0)), rust, 0.9, 6, (0.9, 0.5, 0.6))
    for i in range(5):
        a = i * 1.25
        lad.box(rust, math.sin(a) * 3.7 - 0.35, -1.7, math.cos(a) * 3.7 - 0.35, 0.7, 0.7, 0.7)
    for side, s in LR:
        a, f, w = arm_of(body, side), e[f"fore_{side}"], e[f"arm_{side}"]
        A.rubble(a, (soot, cd), (-1.3, -0.8, -1.3, 2.6, 3.0, 2.6), 5, seed=5 + s, size=(1.2, 2.0), t=0.5, faces=("n", "s", "w", "e"))
        a.box(melt, -1.05, 2.6, -1.1, 2.1, 1.0, 2.2, s < 0)
        f.box(soot, -1.5, 0.6, -1.5, 3.0, 2.8, 3.0, s < 0)
        A.rubble(f, (cr, cd), (-1.5, 0.6, -1.5, 3.0, 2.6, 3.0), 5, seed=9 + s, size=(1.0, 1.8), t=0.4, faces=("n", "s", "w", "e"))
        A.hand(w, s, 2.8, soot, iron, fingers=3, fl=1.7, palm=1.4, curl=0.4, claw=1.1, y=-0.6)
        lg = leg_of(root, side)
        lg.box(melt, -1.4, 1.5, -1.6, 2.8, 0.7, 3.2, s < 0)
        A.paw(e[f"leg_{side}"], s, 3.6, 3.8, soot, cd, iron, toes=3, h=1.4, cl=0.7, y=-1.4)
    return root


def sword(p, x, y, z, rx, rz, ln, name, w=1.4, mat="cf_blade", guard="cf_rust"):
    """A blade standing up out of whatever it is stuck in: ridge, edges, a nick or two, crossguard."""
    q = p.add(Part(name, (x, y, z), (rx, 0, rz)))
    q.box(mat, -w / 2, -ln * 0.5, -0.22, w, ln * 0.5, 0.44)
    q.box(mat, -w * 0.43, -ln * 0.88, -0.2, w * 0.86, ln * 0.4, 0.4)
    q.box(mat, -w * 0.26, -ln - 0.8, -0.17, w * 0.52, ln * 0.12 + 1.0, 0.34)
    q.box(W.dk(mat), -w * 0.12, -ln * 0.8, -0.34, w * 0.24, ln * 0.78, 0.68)
    kid(q, (w * 0.42, -ln * 0.62, 0), (0, 0, 0.7)).box(W.dk(mat), -0.3, -0.3, -0.3, 0.6, 0.6, 0.6)
    q.box(guard, -w * 1.15, -0.4, -0.45, w * 2.3, 0.7, 0.9)
    for s in (1, -1):
        sb(q, guard, s, w * 0.95, -0.9, -0.4, 0.6, 1.0, 0.8)
    return q


def hilt(p, x, y, z, rx, rz, name, k=1.0):
    """The same sword the other way round: only the grip sticks out."""
    q = p.add(Part(name, (x, y, z), (rx, 0, rz)))
    q.box("cf_blade", -0.7 * k, -0.6, -0.25, 1.4 * k, 1.8, 0.5)
    q.box("cf_rust", -1.7 * k, -1.2, -0.45 * k, 3.4 * k, 0.7, 0.9 * k)
    for s in (1, -1):
        sb(q, "cf_rust", s, 1.3 * k, -0.9, -0.5 * k, 0.6 * k, 0.9, 1.0 * k)
    for i in range(4):
        r = 0.45 if i % 2 else 0.55
        q.box("cf_grip", -r * k, -2.1 * k - 0.3 - i * 0.9 * k, -r * k, 2 * r * k, 0.95 * k, 2 * r * k)
    q.box("cf_gold", -0.75 * k, -5.9 * k - 0.3, -0.75 * k, 1.5 * k, 1.1 * k, 1.5 * k)
    q.box("cf_gold", -0.45 * k, -6.3 * k - 0.3, -0.45 * k, 0.9 * k, 0.5 * k, 0.9 * k)
    return q


def scrap(p, i, at, rot, ln, w=1.3):
    """One loose blade lying in the pile."""
    m = ("cf_blade", "cf_rust", "cf_iron")[i % 3]
    q = kid(p, at, rot)
    q.box(m, -w / 2, -ln / 2, -0.2, w, ln * 0.8, 0.45)
    q.box(m, -w * 0.28, ln * 0.28, -0.17, w * 0.56, ln * 0.24, 0.36)
    q.box(W.dk(m), -w * 0.1, -ln / 2, -0.32, w * 0.2, ln * 0.76, 0.66)
    return q


def spoilheap():
    """Every sword the smith threw away, and there were thousands. They got up together. Blades for shoulders, blades for
    fingers, one furnace-eye low in the pile, and it never stands quite still."""
    iron, rust, soot, melt, wht, bl = "cf_iron", "cf_rust", "cf_soot", "cf_melt", "cf_white", "cf_blade"
    root = Part("root")
    body = root.add(Part("body", (0, 14, 0), (0.12, 0, 0)))
    hull(body, soot, 9.6, 9.6, 7.6, y=-4.8, z=-3.8)
    body.box(soot, -4.0, -1.0, -3.2, 8.0, 3.0, 6.4)
    for i in range(34):                                                       # the pile: blades laid every way over each other
        a = i * 2.4
        y = -9.0 + (i * 7 % 11) * 0.95
        rx = 4.9 + 0.5 * (i % 2)
        if math.cos(a) > 0.72 and -7.6 < y < -2.6:
            continue
        q = kid(body, (math.sin(a) * rx, y, -math.cos(a) * rx * 0.8), (0, -a, 0))
        scrap(q, i, (0, 0, -0.1 * (i % 3)), (0.12 * ((i % 3) - 1), 0, 0.5 + (i * 5 % 7) * 0.36), 5.6 + (i * 3 % 4), 1.2 + 0.2 * (i % 3))
    eye = kid(body, (0, -5.4, -4.3))                                          # the furnace-eye, in a ring of broken points
    eye.box("socket", -2.8, -1.9, -0.4, 5.6, 3.8, 0.8)
    eye.box(melt, -2.2, -1.2, -0.8, 4.4, 2.4, 0.7)
    eye.box(melt, -1.4, -1.6, -0.8, 2.8, 3.2, 0.7)
    eye.box(wht, -0.9, -0.9, -1.1, 1.8, 1.8, 0.5)
    eye.box("socket", -0.3, -1.1, -1.25, 0.6, 2.2, 0.4)
    for i in range(10):
        a = i * math.pi / 5
        A.shard(eye, bl if i % 2 else rust, (math.sin(a) * 3.3, -math.cos(a) * 2.5, -0.6), (0.35 * math.cos(a), 0, a + math.pi), 1.0, 1.8)
    for i, (x, y, z, rx, rz, ln) in enumerate(((-3.6, -9.4, 1.6, -0.35, -0.5, 11), (-1.4, -10.0, 2.2, -0.5, -0.15, 14), (1.0, -10.0, 1.6, -0.3, 0.12, 12), (3.2, -9.6, 2.4, -0.55, 0.42, 15),
                                               (-5.2, -7.0, 0.4, -0.1, -1.05, 10), (5.2, -7.4, 0.2, 0.1, 1.0, 11), (0.4, -5.0, 3.6, -1.1, 0.2, 10), (-2.6, -4.0, 3.4, -1.3, -0.4, 9))):
        sword(body, x, y, z, rx, rz, ln, f"blade{i}", 1.5 + (i % 3) * 0.35, rust if i in (2, 6) else bl)
    for i, (x, y, z, rx, rz) in enumerate(((-4.4, -8.4, -2.6, 0.7, -0.6), (4.0, -8.8, -2.8, 0.8, 0.5), (-3.4, -2.6, -3.4, 1.3, -0.4), (3.4, -3.4, -3.4, 1.35, 0.3), (0.2, -9.8, -2.6, 0.9, 0.05), (-5.0, -4.0, 1.2, -0.2, -1.4), (5.0, -3.6, 1.4, -0.2, 1.4))):
        hilt(body, x, y, z, rx, rz, f"hilt{i}", 0.9)
    for i in range(7):                                                        # heat between the blades
        a = i * 0.9 + 0.5
        kid(body, (math.sin(a) * 4.9, -2.0 - (i % 3) * 2.4, -math.cos(a) * 3.9), (0, -a, 0.5 * (-1) ** i)).box(melt, -1.0, -0.3, -0.4, 2.0, 0.6, 0.8)
    head = body.add(Part("head", (0, -9.6, -2.8), (0.1, 0, 0)))                    # a helm that was not good enough either
    head.box(soot, -2.4, -5.0, -2.8, 4.8, 5.0, 4.8)
    A.dome(head, iron, 6.0, 2.6, 6.0, -4.0, 3)
    for s in (1, -1):
        q = kid(head, (s * 1.7, -3.9, -3.0), (0.06, s * -0.3, 0))
        side_box(q, iron, s, -1.5, 1.9, -0.5, 2.9, 2.6, 1.0)
        side_box(q, rust, s, -1.4, 4.2, -0.6, 2.6, 0.6, 1.2)
        for i in range(3):
            side_box(q, "socket", s, -0.8 + i * 0.7, 2.6, -0.65, 0.35, 1.4, 0.3)
        side_box(head, iron, s, 2.3, -4.2, -1.6, 0.9, 4.4, 4.0)
        side_box(head, rust, s, 3.0, -3.0, 0.0, 0.4, 0.8, 0.8)
        A.eye(head, s, (1.3, -2.7, -3.0), 1.5, 0.8, ("socket", melt), yaw=0.2, tilt=0.3, brow=rust, deep=0.6)
        sword(head, s * 2.4, -4.4, -0.4, -0.2, s * 0.75, 6, f"horn_{'l' if s > 0 else 'r'}", 1.1)
        kid(head, (s * 1.0, -5.6, -2.9), (0.3, 0, s * 0.8)).box("socket", -0.12, -0.8, -0.3, 0.24, 1.6, 0.6)                   # dents
    q = kid(head, (0, -5.4, -3.2), (-0.08, 0, 0))
    q.box(rust, -0.5, 0, -0.7, 1.0, 4.6, 1.0)
    head.box(rust, -0.45, -7.0, -2.8, 0.9, 1.4, 5.6)
    for i in range(4):
        A.shard(head, bl, (-1.4 + i * 0.95, 0.2, -3.0), (math.pi - 0.1, 0, 0), 0.6, 1.3)
    for n, s in LR:
        a = body.add(Part(f"arm_{n}", (s * 6.4, -8.0, -0.4), (-0.35, 0, s * -0.28)))
        blob(a, iron, 0, 0, 0, 2.2)
        for i in range(5):                                                    # a shoulder of blades fanned like feathers
            q = kid(a, (s * 0.5, -1.2, -1.8 + i * 0.9), (-0.5 + i * 0.25, 0, s * (0.9 + 0.12 * (i % 2))))
            q.box(bl if i % 2 else rust, -0.75, -5.4 + abs(i - 2) * 0.6, -0.2, 1.5, 5.6 - abs(i - 2) * 0.6, 0.4)
            q.box(bl if i % 2 else rust, -0.4, -6.4 + abs(i - 2) * 0.6, -0.17, 0.8, 1.2, 0.34)
        for q, (x, z, r) in enumerate(((-0.8, -0.6, 0.06), (0.8, 0.5, -0.05), (0, -0.9, 0))):
            b = a.add(Part(f"arm_{n}_b{q}", (x, 1.2, z), (0, 0, r)))
            scrap(b, q + 1, (0, 4.4, 0), (0, 0.3 * q, 0), 9.4, 1.5)
        for i in range(3):
            scrap(a, i, (0.7 * math.sin(i * 2.1), 5.0, 0.8 * math.cos(i * 2.1)), (0.05, i * 2.1, 0.12 * (-1) ** i), 8.4, 1.4)
        for y in (3.4, 7.4):                                                  # bound with chain
            for i in range(8):
                an = i * math.pi / 4
                kid(a, (math.sin(an) * 1.6, y + 0.2 * (-1) ** i, math.cos(an) * 1.6), (0, an, 0.5 * (-1) ** i)).box(soot, -0.65, -0.3, -0.25, 1.3, 0.6, 0.5)
        f = a.add(Part(f"hand_{n}", (0, 9.4, -0.2), (-0.3, 0, 0)))
        blob(f, iron, 0, 0.3, 0, 2.0)
        f.box(melt, -1.3, 0.2, -1.95, 2.6, 0.6, 0.4)
        for q in range(4):
            b = f.add(Part(f"hand_{n}_f{q}", ((q - 1.5) * 1.0, 1.4, -0.6 + abs(q - 1.5) * 0.5), (-0.15, 0, (q - 1.5) * -0.16)))
            l = 8.0 - abs(q - 1.5)
            b.box(rust, -0.8, 0.2, -0.4, 1.6, 0.6, 0.8)
            b.box(bl, -0.5, 0.6, -0.2, 1.0, l * 0.5, 0.4)
            c = kid(b, (0, l * 0.52, 0), (-0.3, 0, 0))
            c.box(rust, -0.55, -0.3, -0.35, 1.1, 0.6, 0.7)
            c.box(bl, -0.4, 0, -0.18, 0.8, l * 0.4, 0.36)
            c.box(bl, -0.2, l * 0.38, -0.14, 0.4, 1.5, 0.28)
        hilt(f, -s * 1.7, 0.6, -0.6, -0.4, s * -2.2, f"thumb_{n}", 0.55)
        lg = root.add(Part(f"leg_{n}", (s * 3.0, 14.6, 0)))
        blob(lg, soot, 0, 0.6, 0, 2.3)
        for q, (x, z, r) in enumerate(((-1.0, 0.8, 0.12), (1.0, 0.8, -0.12), (0, -1.0, 0.0))):
            b = lg.add(Part(f"leg_{n}_b{q}", (x, 2.0, z), (0.05 if z < 0 else -0.05, 0, r)))
            scrap(b, q, (0, 3.4, 0), (0, 0.3 * q, 0), 7.6, 1.6)
        for i in range(4):
            scrap(lg, i + 1, (1.1 * math.sin(i * 1.57 + 0.6), 3.2, 1.1 * math.cos(i * 1.57 + 0.6)), (0.1, i * 1.57 + 0.6, 0.2 * (-1) ** i), 7.0, 1.5)
        for i in range(4):                                                    # points splayed on the floor for toes
            q = kid(lg, (-1.5 + i * 1.0, 8.9, -1.4), (0, (1.5 - i) * 0.22, 0))
            q.box(bl if i % 2 else rust, -0.5, -0.35, -2.4, 1.0, 0.7, 3.4)
            q.box(bl if i % 2 else rust, -0.25, -0.2, -3.6, 0.5, 0.5, 1.4)
        lg.box(iron, -2.2, 8.0, -1.8, 4.4, 1.4, 4.2)
        lg.box(rust, -1.4, 7.6, 1.6, 2.8, 1.8, 1.4)
    return root


def brondt():
    """The unpaid smith. An order was placed, the customer was a god, the bill is still open. A giant in a leather apron
    with a furnace where his stomach was; the right arm ends in the hammer because letting go of it took too long."""
    skin, sk2, apr, ad, iron, ird, rust, soot, melt, wht, brd, gold, grip = "cf_skin", W.dk("cf_skin"), "cf_apron", W.dk("cf_apron"), "cf_iron", W.dk("cf_iron"), "cf_rust", "cf_soot", "cf_melt", "cf_white", "cf_beard", "cf_gold", "cf_grip"
    root, body, head, e = W.person(13, 18, 17, 11, 15, 5.4, skin, apr, lean=0.16)
    la, ra = arm_of(body, "l"), arm_of(body, "r")
    la.pivot, ra.pivot = (11.0, -15.0, -0.6), (-11.0, -15.0, -0.6)
    hull(body, skin, 19.0, 9.0, 11.6, y=-14.6, z=-5.8)
    hull(body, skin, 16.6, 11.0, 11.4, y=-6.4, z=-5.7)
    for s in (1, -1):                                                         # chest, traps, shoulder blades, veins
        q = kid(body, (s * 4.4, -14.4, -5.6), (0.08, s * -0.14, s * 0.06))
        q.box(skin, -4.0, -2.8, -0.9, 8.0, 5.2, 1.8, s < 0)
        q.box(sk2, -3.6, 2.2, -0.8, 7.2, 0.6, 1.4, s < 0)
        kid(body, (s * 6.0, -18.6, 0.2), (0, 0, s * 0.35)).box(skin, -4.0, -1.4, -4.0, 8.0, 3.4, 8.4, s < 0)
        kid(body, (s * 4.6, -12.6, 5.6), (-0.1, 0, s * 0.3)).box(skin, -2.8, -3.4, -0.6, 5.6, 6.8, 1.4)
        side_box(body, sk2, s, 0.4, -17.4, 5.6, 0.8, 14.0, 0.5)
        for i in range(3):                                                    # burns and scars
            kid(body, (s * (5.4 + i * 1.1), -16.6 + i * 1.2, -6.8), (0, 0, s * (0.6 - i * 0.3))).box(sk2, -0.2, -1.2, -0.2, 0.4, 2.4, 0.5)
        A.straps(body, ad, iron, 17.4, 13.2, -17.6, -3.0, s)
    q = kid(body, (0, -12.8, -6.5), (0.0, 0, 0))                                    # leather apron: stitched panels, scorched edge
    for i in range(5):
        x = (i - 2) * 2.9
        kid(q, (x, 0.3 * abs(i - 2), 0.18 * abs(i - 2)), (0.02 * (i % 2), 0, 0)).box(apr if i % 2 else ad, -1.5, 0, -0.5 - 0.15 * (i % 2), 3.0, 13.0, 1.1)
    for i in range(9):
        q.box(grip, -6.6 + i * 1.55, 0.6, -0.85, 0.8, 0.3, 0.3)
    A.belt(body, ird, gold, 18.0, 13.0, -2.9, 2.4)
    for i in range(8):
        body.box(rust, -7.6 + i * 1.95 - 0.4, -2.2, -7.0, 0.8, 0.8, 0.6)
    for y in (-12.2, -4.6):                                                   # furnace door: riveted frame, hinge, bars, fire
        body.box(iron, -5.2, y, -7.8, 10.4, 1.4, 1.8)
    for x in (-5.2, 3.8):
        body.box(iron, x, -12.0, -7.8, 1.4, 8.0, 1.8)
    for x in (-4.5, -1.5, 1.5, 4.5):
        for y in (-11.5, -3.9):
            body.box(gold, x - 0.35, y - 0.35, -8.1, 0.7, 0.7, 0.5)
    for y in (-10.4, -6.0):
        body.box(rust, 5.0, y, -7.9, 1.6, 1.2, 1.6)
        body.box(ird, -6.4, y, -7.6, 1.4, 1.0, 1.2)
    body.box(melt, -3.9, -10.9, -7.0, 7.8, 6.4, 0.7)
    for i in range(6):                                                        # tongues of fire, coals below
        lock(body, wht if i % 2 else melt, (-3.0 + i * 1.2, -5.2, -7.3), (0, 0, 0.1 * (-1) ** i), 1.2, 3.4 + (i * 3 % 4) * 0.6, 0.4, up=True)
        kid(body, (-3.1 + i * 1.25, -4.9, -7.4), (0.4 * i, 0.3, 0.5 * i)).box(soot if i % 2 else melt, -0.6, -0.6, -0.5, 1.2, 1.2, 1.0)
    for x in (-2.5, -0.4, 1.7):
        body.box(iron, x, -10.9, -8.0, 0.8, 6.4, 0.6)
    body.box(iron, -3.9, -8.4, -8.1, 7.8, 0.7, 0.5)
    heat = body.add(Part("f2_heat", (0, 0, 0)))                                   # second half: he opens it and glows through
    for (x, y, z, w, h, d) in ((-8.8, -16.4, -7.0, 0.8, 7, 0.6), (7.6, -15.6, -7.0, 0.8, 8, 0.6), (-8.2, -9.8, -6.4, 3.0, 0.8, 0.6), (5.2, -8.0, -6.4, 3.4, 0.8, 0.6), (-6.0, -17.6, 6.0, 0.8, 10, 0.6), (4.0, -16.0, 6.0, 0.8, 9, 0.6),
                               (-4.0, -10.8, 6.0, 8, 0.8, 0.6), (-10.0, -15.0, -3.0, 0.7, 0.8, 7), (9.3, -16.2, -4.0, 0.7, 0.8, 8)):
        heat.box(melt, x, y, z, w, h, d)
    for i, (x, y, z, r) in enumerate(((-7.6, -13.4, -7.0, 0.8), (6.8, -12.6, -7.0, -0.7), (-5.2, -13.4, 6.1, 0.9), (4.8, -11.0, 6.1, -0.8), (-7.0, -9.4, -6.6, -0.6), (6.6, -7.8, -6.6, 0.7))):
        kid(heat, (x, y, z), (0, 0, r)).box(melt, -0.3, -2.4, -0.3, 0.6, 4.8, 0.7)
    heat.box(wht, -4.0, -11.0, -8.3, 8.0, 6.6, 0.5)
    for i, x in enumerate((-4.4, 0, 4.4)):
        l = 9.0 + (i % 2) * 1.6
        k = body.add(Part(f"kilt{i}", (x, -0.6, -6.4), (-0.1, 0, 0)))
        A.drape(k, apr, 4.6, l, 3, rx=0.0, alt=ad, hem=iron, t=0.8, rag=0.0)
        for j in range(3):
            k.box(rust, -1.6 + j * 1.4, l - 1.6, -0.9, 0.6, 0.6, 0.5)
    for s in (1, -1):
        A.drape(body, apr, 9.0, 8.0, 4, at=(s * 8.4, -0.6, 0), face=math.pi / 2, rx=0.05 * s, alt=ad, hem=ird, t=0.7)
    A.drape(body, apr, 13.0, 8.4, 6, at=(0, -0.6, 5.6), rx=0.06, alt=ad, hem=ird, t=0.7)
    for i, x in enumerate((-6.6, 6.8)):                                         # tools on the belt
        t = body.add(Part(f"tool{i}", (x, -1.0, 6.6), (0.12, 0, 0)))
        t.box(grip, -0.6, -1.0, -0.5, 1.2, 4.0, 1.1)
        t.box(gold, -0.9, 0.2, -0.8, 1.8, 0.7, 1.7)
        if i:                                                                 # a hammer, a pair of tongs
            t.box(grip, -0.5, 2.8, -0.45, 1.0, 3.8, 0.95)
            t.box(iron, -1.0, 6.2, -1.1, 2.0, 2.4, 2.4)
            t.box(iron, -2.4, 6.4, -0.8, 1.5, 2.0, 1.8)
            t.box(iron, 0.9, 6.0, -0.9, 1.3, 2.8, 2.0)
        else:
            for s in (1, -1):
                q = kid(t, (s * 0.35, 2.6, 0), (0, 0, s * -0.12))
                q.box(iron, -0.4, 0, -0.4, 0.8, 3.6, 0.8)
                kid(q, (0, 3.4, 0), (0, 0, s * 0.35)).box(iron, -0.4, 0, -0.5, 0.8, 2.8, 1.0)
    chim = body.add(Part("shell", (4.6, -17.6, 4.2), (-0.25, 0, 0.16)))           # a flue out of his back
    drum(chim, iron, 2.3, -9.4, 10.4)
    for y in (-10.0, -6.6, -3.0, 0.2):
        drum(chim, rust, 2.75, y, 0.9)
    for i in range(8):
        a = i * math.pi / 4
        chim.box(gold if i % 2 else rust, math.sin(a) * 2.6 - 0.3, -6.5, math.cos(a) * 2.6 - 0.3, 0.6, 0.6, 0.6)
    drum(chim, soot, 2.0, -11.2, 1.3)
    drum(chim, melt, 1.5, -11.5, 0.5)
    for i in range(3):
        lock(chim, melt, (-0.8 + i * 0.8, -11.2, 0), (-0.2, 0, 0.2 * (i - 1)), 0.7, 2.4 + (i % 2), 0.6, up=True)
    q = kid(chim, (-1.6, -1.2, 0), (0, 0, -1.2))
    drum(q, iron, 1.2, 0, 4.6)
    head.pivot = (0, -18.4, -3.6)
    drum(head, skin, 3.0, -1.4, 2.4)
    head.box(skin, -3.7, -8.2, -3.8, 7.4, 4.6, 7.0)
    head.box(skin, -4.0, -4.6, -3.6, 8.0, 3.4, 6.4)
    q = kid(head, (0, -5.6, -3.8), (-0.18, 0, 0))                                 # broken nose
    q.box(skin, -0.7, 0, -1.0, 1.4, 1.6, 1.4)
    kid(q, (0.1, 1.4, 0), (0, 0, 0.12)).box(skin, -1.0, 0, -1.5, 2.0, 1.4, 1.9)
    for s in (1, -1):
        sb(q, sk2, s, 0.2, 2.6, -1.3, 0.6, 0.35, 0.7)
        A.eye(head, s, (2.0, -5.7, -3.9), 1.9, 1.1, ("socket", melt), yaw=0.16, tilt=0.3, brow=brd, slit=None, deep=0.8, lid=0.15)
        side_box(head, wht, s, 1.7, -5.8, -4.75, 0.6, 0.5, 0.3)
        kid(head, (s * 2.8, -3.6, -3.7), (0.15, s * -0.3, s * 0.2)).box(skin, -1.3, -0.8, -0.8, 2.6, 1.6, 1.4)                 # cheeks
        kid(head, (s * 2.9, -3.0, -4.1), (0, 0, s * 0.7)).box(sk2, -0.15, -1.2, -0.2, 0.3, 2.2, 0.4)
        side_box(head, skin, s, 3.8, -5.8, -0.8, 0.9, 2.4, 1.6)
        side_box(head, gold, s, 4.2, -3.8, -0.4, 0.6, 1.0, 0.8)
        for i in range(4):
            lock(head, brd, (s * 3.9, -5.6 + i * 0.9, -2.0 + (i % 2) * 1.4), (0.05, 0, s * -0.12), 1.5, 4.4, 1.5)
    A.dome(head, iron, 8.8, 3.2, 8.6, -7.8, 4)                                    # a skull cap riveted on
    for i in range(12):
        a = i * math.pi / 6
        q = kid(head, (math.sin(a) * 4.1, -8.0, -math.cos(a) * 4.1 - 0.1), (0, -a, 0))
        q.box(rust, -1.2, -0.7, -0.6, 2.4, 1.4, 1.1)
        if i % 2 == 0:
            q.box(gold, -0.45, -0.45, -0.9, 0.9, 0.9, 0.5)
    head.box(rust, -0.6, -11.3, -4.2, 1.2, 3.4, 8.4)
    kid(head, (1.9, -9.8, -3.5), (0.5, 0, 0.6)).box("socket", -0.15, -1.3, -0.4, 0.3, 2.6, 0.5)
    beard = head.add(Part("jaw", (0, -2.0, -3.4), (0.12, 0, 0)))
    beard.box(brd, -3.7, 0, -1.2, 7.4, 3.4, 3.0)
    beard.box("socket", -1.6, 0.2, -1.5, 3.2, 0.7, 0.5)
    for i in range(3):
        beard.box("cf_white" if i == 1 else gold, -1.3 + i * 0.95, 0.0, -1.7, 0.7, 0.6, 0.4)
    for s in (1, -1):
        for i in range(3):                                                    # moustache sweeping out
            lock(beard, brd, (s * (0.4 + i * 0.5), -0.6 + i * 0.1, -1.8), (-0.1, 0, s * -(1.1 - i * 0.28)), 1.0, 4.4 - i * 0.4, 0.8)
    for i in range(9):
        x = (i - 4) * 0.85
        lock(beard, brd if i % 2 else W.dk(brd), (x, 1.2, -1.5 + abs(x) * 0.12), (-0.04, 0, -x * 0.04), 1.3, 5.4 - abs(x) * 0.5, 0.9)
    for x, l in ((-2.6, 5.2), (0, 7.6), (2.6, 5.2)):                             # three braids, ends glowing
        for k in range(5):
            kid(beard, (x, 4.0 + k * l / 5, -0.2), (0.06, 0, 0.3 * (-1) ** k)).box(brd if k % 2 else W.dk(brd), -1.05 + k * 0.08, 0, -1.0 + k * 0.08, 2.1 - k * 0.16, l / 5 + 0.4, 2.0 - k * 0.16)
        beard.box(gold, x - 1.2, 3.8 + l * 0.62, -1.4, 2.4, 1.1, 2.4)
        lock(beard, melt, (x, 4.2 + l, -0.2), (0, 0, 0), 1.1, 1.8, 0.9)
    for side, s in LR:
        a, f, w = arm_of(body, side), e[f"fore_{side}"], e[f"arm_{side}"]
        blob(a, skin, 0, -0.6, 0, 3.7)                                          # smith's arms
        kid(a, (0, 2.8, -1.4), (0.08, 0, 0)).box(skin, -2.5, -2.2, -2.1, 5.0, 5.0, 3.4, s < 0)
        kid(a, (0, 3.2, 1.6), (-0.06, 0, 0)).box(skin, -2.2, -2.0, -1.0, 4.4, 4.4, 2.2, s < 0)
        kid(a, (s * 2.6, 0.6, -0.4), (0.3, 0, 0)).box(sk2, -0.25, -1.4, -0.3, 0.5, 4.6, 0.6)
        A.cuff(a, s, iron, rust, 4.9, 1.6, 5.8, 5.8, ridge_=False)
        A.boot(e[f"leg_{side}"], s, 6.4, 8.8, iron, rust, h=4.4)
        ft = e[f"leg_{side}"]
        for i in range(3):
            side_box(ft, gold, s, 2.8, -3.6 + i * 1.3, -1.4, 0.7, 0.7, 0.8)
        A.cuff(e[f"shin_{side}"], s, iron, rust, -0.8, 3.4, 6.6, 7.0)
    lf = e["fore_l"]
    A.cuff(lf, 1, iron, rust, -0.2, 5.8, 5.8, 6.0)
    for i in range(3):
        side_box(lf, gold, 1, 2.8, 0.8 + i * 1.6, -0.5, 0.7, 0.8, 1.0)
    A.fist(e["arm_l"], 1, 5.4, skin, sk2, y=-1.4, h=4.0)
    tong = e["arm_l"].add(Part("hand_l", (0, 0.9, 0), (1.35, 0, 0)))              # ladle of melt
    for i in range(4):
        w = 1.2 if i % 2 else 1.4
        tong.box(iron if i % 2 else rust, -w / 2, -9.0 + i * 3.6, -w / 2, w, 3.7, w)
    drum(tong, ird, 2.2, -9.6, 0.9)
    drum(tong, iron, 2.8, -11.6, 2.1)
    drum(tong, iron, 3.1, -12.8, 1.4)
    drum(tong, melt, 2.5, -13.3, 0.7)
    kid(tong, (0, -12.9, -3.0), (0.4, 0, 0)).box(iron, -1.0, -0.5, -1.2, 2.0, 1.2, 1.6)
    for i in range(3):
        lock(tong, melt, (-1.4 + i * 1.4, -12.6, -3.1 + 0.3 * (i % 2)), (-1.2, 0, 0), 0.8, 1.8 + i * 0.6, 0.6)
    ring(kid(tong, (0, 6.4, 0)), rust, 1.1, 8, (0.9, 0.5, 0.6))
    rf = e["fore_r"]                                                          # the hammer arm: iron grown over it, melt in the seams
    A.lames(rf, iron, rust, 6.4, 6.6, -0.8, 1.7, 4, flare=0.12)
    for y in (1.0, 4.6):
        rf.box(melt, -3.5, y, -3.6, 7.0, 0.5, 7.2, True)
    for i in range(4):
        side_box(rf, gold, -1, 3.2, -0.2 + i * 1.7, -0.4, 0.8, 0.8, 0.8)
        A.shard(rf, iron, (-3.0, 0.2 + i * 1.6, 1.8), (-0.4, 0, -1.0), 1.0, 2.2)
    A.fist(e["arm_r"], -1, 5.8, soot, iron, y=-1.6, h=4.4)
    h = e["arm_r"].add(Part("hand_r", (0, -0.2, -0.2), (-1.15, 0, 0)))              # the hammer
    for i in range(6):
        w = 2.2 if i % 2 else 2.6
        h.box(grip if i % 2 else ad, -w / 2, -2.6 + i * 1.6, -w / 2, w, 1.65, w)
    h.box(gold, -1.5, -3.6, -1.5, 3.0, 1.2, 3.0)
    hull(kid(h, (0, 10.9, 0)), iron, 10.6, 8.8, 17.2, z=-8.6, cut=0.14, ends=False)
    for z, w in ((-9.6, 2.2), (7.4, 2.2), (-2.0, 4.0)):
        hull(kid(h, (0, 10.9, 0)), gold if w < 3 else rust, 11.6, 9.8, w, z=z, cut=0.14, ends=False)
    for z in (-10.8, 9.4):                                                    # striking faces, chipped at the edges
        hull(kid(h, (0, 10.9, 0)), ird, 9.8, 8.0, 1.4, z=z, cut=0.18, ends=False)
        for i in range(4):
            a = i * math.pi / 2 + 0.78
            h.box(iron, math.sin(a) * 4.0 - 0.8, 10.9 + math.cos(a) * 3.2 - 0.8, z - 0.15, 1.6, 1.6, 1.7)
    for s in (1, -1):
        for z in (-6.4, 3.4):                                                 # runes of melt on both cheeks
            sb(h, melt, s, 5.2, 8.6, z, 0.3, 4.4, 0.8)
            q = kid(h, (s * 5.4, 10.2, z + 1.6), (0.7, 0, 0))
            q.box(melt, -0.15, -1.6, -0.35, 0.35, 3.2, 0.7)
            q = kid(h, (s * 5.4, 11.8, z + 1.6), (-0.7, 0, 0))
            q.box(melt, -0.15, -1.6, -0.35, 0.35, 3.2, 0.7)
        for z in (-8.5, 8.5):
            sb(h, rust, s, 5.6, 10.4, z - 0.5, 0.6, 1.0, 1.0)
    h.box(melt, -1.4, 15.1, -6.0, 2.8, 0.5, 3.2)
    h.box(melt, -1.4, 15.1, 2.6, 2.8, 0.5, 3.2)
    h.box(gold, -1.8, 5.4, -1.8, 3.6, 1.6, 3.6)
    return root


# ---------------------------------------------------------------- the Ledger Court

def gat(head, y, brim, crown, mat="lc_black", bead="lc_wisp"):
    """The wide horsehair hat of the dead's messengers: a round, slightly drooping brim woven in spokes, a tall crown."""
    hat = head.add(Part("mane", (0, y, 0), (0.05, 0, 0)))
    n = 18
    for i in range(n):
        a = i * 2 * math.pi / n
        q = kid(hat, (0, -0.5, 0), (0.07, 0, 0))
        q = kid(hat, (0, -0.6, 0), (0, -a, 0))
        q = kid(q, (0, 0, 0), (0.07, 0, 0))
        q.box(mat if i % 2 else W.dk(mat), -brim * 0.178, -0.25 - 0.12 * (i % 2), -brim, brim * 0.356, 0.5, brim * 0.56)
        q.box(mat, -brim * 0.10, -0.25, -brim * 0.5, brim * 0.2, 0.5, brim * 0.36)
        q.box("lc_ink", -brim * 0.185, -0.35, -brim - 0.15, brim * 0.37, 0.7, 0.4)
    drum(hat, mat, crown * 1.12, -crown * 0.7, crown * 0.7)
    drum(hat, mat, crown, -crown * 1.5, crown * 0.9)
    drum(hat, mat, crown * 0.86, -crown * 1.95, crown * 0.5)
    drum(hat, "lc_red", crown * 1.2, -1.3, 0.7)
    for i in range(8):
        a = i * math.pi / 4
        kid(hat, (math.sin(a) * crown * 1.0, -crown * 1.4, math.cos(a) * crown * 1.0), (0, a, 0)).box("lc_ink", -0.12, 0, -0.1, 0.24, crown, 0.25)
    kid(hat, (0, -1.4, -crown * 1.25), (0, 0, 0.78)).box("lc_gold", -0.7, -0.7, -0.2, 1.4, 1.4, 0.5)
    kid(hat, (0, -1.4, -crown * 1.25 - 0.2), (0, 0, 0.78)).box(bead, -0.35, -0.35, -0.2, 0.7, 0.7, 0.5)
    return hat


def tassel_on(p, at, l, mat="lc_red", rx=-0.05):
    """A cord with a knot, a bead and a brush of threads."""
    q = kid(p, at, (rx, 0, 0))
    q.box(mat, -0.2, 0, -0.2, 0.4, l * 0.4, 0.4)
    for r in (0.78, -0.78):
        kid(q, (0, l * 0.2, 0), (0, 0, r)).box(mat, -0.75, -0.2, -0.25, 1.5, 0.4, 0.5)
    q.box("lc_gold", -0.5, l * 0.4, -0.5, 1.0, 0.8, 1.0)
    for i in range(5):
        a = i * 1.26
        kid(q, (math.sin(a) * 0.35, l * 0.4 + 0.7, math.cos(a) * 0.35), (math.cos(a) * -0.05, 0, math.sin(a) * 0.05)).box(mat if i % 2 else W.dk(mat), -0.2, 0, -0.2, 0.4, l * 0.5, 0.4)
    return q


def glyphs(p, mat, x, y0, z, n, k=1.0, d=0.3, seed=0):
    """A column of brush-written characters: a few strokes each."""
    for i in range(n):
        y = y0 + i * 1.7 * k
        p.box(mat, x - 0.6 * k, y, z, 1.2 * k, 0.25 * k, d)
        p.box(mat, x - 0.12 * k + 0.3 * k * ((i + seed) % 3 - 1), y - 0.2 * k, z, 0.25 * k, 1.3 * k, d)
        if (i + seed) % 2:
            p.box(mat, x - 0.5 * k, y + 0.8 * k, z, 1.0 * k, 0.25 * k, d)
        else:
            kid(p, (x + 0.25 * k, y + 0.8 * k, z), (0, 0, 0.7)).box(mat, -0.5 * k, -0.12 * k, 0, 1.0 * k, 0.25 * k, d)


def namebearer():
    """The one who comes to fetch you. White face, black coat, a hat brim wide enough to hide the eyes until it is too
    late, and a book it reads from without hurry. It does not walk; the coat hangs a hand above the floor."""
    blk, bkd, wht, ink, red, gold, face, fd, wisp = "lc_black", W.dk("lc_black"), "lc_white", "lc_ink", "lc_red", "lc_gold", "lc_face", W.dk("lc_face"), "lc_wisp"
    root = Part("root")
    body = root.add(Part("body", (0, 11, 0)))
    hull(body, blk, 7.6, 7.0, 4.6, y=-9.2, z=-2.3)
    body.box(blk, -3.2, -6.4, -2.1, 6.4, 6.8, 4.2)
    for s in (1, -1):                                                         # crossed collar in three layers, folds of the coat
        for i, m in enumerate((wht, ink, blk)):
            kid(body, (s * (1.0 + i * 0.75), -12.7, -2.5 - 0.12 * i), (0.08, 0, s * (0.24 + i * 0.03))).box(m, -0.5, 0, -0.35, 1.0, 7.6 - i * 0.4, 0.8)
            kid(body, (s * (0.8 + i * 0.7), -13.0, -0.4), (0, 0, s * 0.3)).box(m, -0.6, -0.5 - 0.1 * (2 - i), -2.4 + i * 0.1, 1.2, 1.1, 4.8 - i * 0.2)
        for i in range(3):
            kid(body, (s * (2.6 + 0.4 * (i % 2)), -11.4 + i * 1.9, -2.4), (0.05, s * -0.15, s * (0.35 - 0.1 * i))).box(bkd if i % 2 else blk, -0.6, -0.3, -0.35, 1.2, 4.0, 0.8)
            kid(body, (s * (0.8 + i * 1.0), -12.4, 2.3), (-0.02, 0, s * 0.05)).box(bkd if i % 2 else blk, -0.55, 0, -0.4, 1.1, 7.0, 0.8)
        kid(body, (s * 3.0, -12.5, 0), (0, 0, s * 0.3)).box(blk, -1.8, -0.7, -2.4, 3.6, 1.7, 4.8, s < 0)
    for i in range(2):
        body.box(red, -3.7, -6.6 + i * 0.75, -2.6 - 0.1 * i, 7.4, 0.7, 5.2 + 0.2 * i)
    for r in (0.6, -0.6):
        kid(body, (1.6, -5.8, -3.0), (0, 0, r)).box(red, -1.4, -0.35, -0.35, 2.8, 0.7, 0.7)
    t = body.add(Part("tassel", (1.6, -5.4, -2.9), (-0.06, 0, 0)))
    tassel_on(t, (0, 0, 0), 7.4)
    tassel_on(t, (-1.0, 0, 0.2), 5.6)
    for i in range(3):                                                        # iron tags with names, on the belt
        q = kid(body, (-2.6 + i * 0.95, -5.0, -2.9), (-0.06, 0, 0.08 * (i - 1)))
        q.box("lc_iron", -0.4, 0, -0.2, 0.8, 2.6 + (i % 2) * 0.7, 0.4)
        q.box(wisp if i == 1 else gold, -0.12, 0.6, -0.3, 0.24, 1.6, 0.3)
    sk = body.add(Part("shell", (0, -0.6, 0)))                                    # the coat below the belt, thinning into smoke
    for i, (w, d, y) in enumerate(((7.4, 4.6, 0), (8.8, 5.8, 3.3), (10.0, 6.8, 6.6))):
        A.skirt(sk, blk, w, d, y - 0.6, 4.2, 5 + i, lean=-0.10, alt=bkd if i != 1 else ink, t=0.5, fold=0.5)
        sk.box(blk, -w / 2 + 0.6, y, -d / 2 + 0.6, w - 1.2, 3.6, d - 1.2)
    for i in range(8):
        a = i * math.pi / 4
        h = sk.add(Part(f"hem{i}", (4.4 * math.cos(a), 9.6, 3.0 * math.sin(a)), (0.22 * math.sin(a), 0, -0.22 * math.cos(a))))
        l = 1.9 + (i % 3) * 0.7
        q = kid(h, (0, 0, 0), (0, -a + math.pi / 2, 0))
        for k in (-1, 0, 1):
            lock(q, blk if k else bkd, (k * 1.1, 0, 0.1 * k), (0.1 * k, 0, -0.12 * k), 1.3, l * (1.0 if k else 1.25), 0.7)
        lock(q, wisp, (0.3 * (-1) ** i, l * 0.7, 0), (0, 0, 0.15 * (-1) ** i), 0.6, 1.5 + (i % 2) * 0.9, 0.5)
    head = body.add(Part("head", (0, -12.6, 0), (0.1, 0, 0)))
    head.box(face, -0.95, -1.8, -0.9, 1.9, 2.2, 1.8)
    head.box(face, -2.3, -7.2, -2.4, 4.6, 3.2, 4.6)
    head.box(face, -2.1, -4.4, -2.5, 4.2, 1.8, 4.0)
    head.box(face, -1.6, -2.9, -2.5, 3.2, 1.0, 2.6)
    head.box(face, -0.9, -2.2, -2.6, 1.8, 0.7, 1.4)
    kid(head, (0, -5.2, -2.5), (-0.15, 0, 0)).box(face, -0.32, 0, -0.45, 0.64, 1.7, 0.8)
    head.box(blk, -2.5, -7.4, -1.4, 5.0, 4.4, 4.0)
    head.box(red, -0.55, -2.85, -2.75, 1.1, 0.25, 0.4)
    head.box(blk, -0.8, -2.95, -2.7, 1.6, 0.18, 0.4)
    for s in (1, -1):
        A.eye(head, s, (1.15, -4.7, -2.55), 1.35, 0.7, ("socket", wisp), yaw=0.14, tilt=0.2, brow=None, slit=blk, deep=0.5)
        kid(head, (s * 1.2, -5.6, -2.6), (0, 0, s * -0.3)).box(blk, -0.8, -0.14, -0.15, 1.6, 0.28, 0.35)
        kid(head, (s * 1.6, -3.7, -2.55), (0, 0, s * 0.25)).box(fd, -0.18, -0.6, -0.1, 0.36, 1.5, 0.25)
        kid(head, (s * 1.3, -3.9, -2.7), (0, 0, s * 0.05)).box(blk, -0.08, 0, -0.05, 0.16, 1.3, 0.2)                    # ink run from the eye
        for i in range(3):
            lock(head, blk, (s * 2.2, -6.6, -1.4 + i * 1.3), (0.02, 0, s * -0.04), 0.8, 5.0 + i * 0.8, 0.9)
        for i in range(6):                                                    # chin beads
            head.box((gold, wisp, red)[i % 3], s * (2.45 - i * 0.12) - 0.22, -5.4 + i * 1.35, -1.6 + i * 0.05, 0.44, 0.7 if i % 3 else 1.0, 0.44)
        side_box(head, gold, s, 2.3, -5.6, -1.5, 0.12, 7.4, 0.12)
    for i in range(5):
        lock(head, blk if i % 2 else bkd, ((i - 2) * 0.95, -6.6, 2.4), (0.06, 0, (2 - i) * 0.03), 1.1, 8.4 - abs(i - 2) * 0.7, 0.7)
    for i in range(3):
        lock(head, blk, ((i - 1) * 0.5, -1.7, -2.6), (-0.12, 0, (1 - i) * 0.06), 0.45, 2.4 - abs(i - 1) * 0.7, 0.35)
    gat(head, -6.9, 7.0, 2.7)
    for n, s in LR:
        a = body.add(Part(f"arm_{n}", (s * 4.6, -11.2, 0), (-0.85 if s > 0 else -0.5, 0, s * -0.1)))
        A.limb(a, blk, 6.4, 3.2, 3.0, s=s, y=-1.0)
        for i in range(3):
            kid(a, (0, 0.6 + i * 1.5, 0), (0.1, 0, 0.14 * (-1) ** i)).box(bkd if i % 2 else blk, -1.7, -0.4, -1.7, 3.4, 0.9, 3.4)
        a.box(blk, -1.5, 4.6, -1.8, 3.0, 4.0, 3.8, s < 0)                           # wide sleeve in folds, lined, with an ink hem
        for x in (-1.75, 1.75):
            for i in range(4):
                l = 4.4 + i * 0.7
                kid(a, (x, 4.4, -1.9 + i * 1.5), (0.06 * i, 0, (0.08 if x < 0 else -0.08))).box(blk if i % 2 else bkd, -0.3 - 0.1 * (i % 2), 0, -0.85, 0.6 + 0.2 * (i % 2), l, 1.7)
                kid(a, (x, 4.4 + l, -1.9 + i * 1.5), (0.06 * i, 0, 0)).box(ink, -0.45, -0.7, -0.88, 0.9, 0.7, 1.76)
        a.box(bkd, -1.9, 4.4, -2.6, 3.8, 5.0, 0.7, s < 0)
        a.box(wht, -1.5, 8.2, -1.7, 3.0, 0.8, 3.2, s < 0)
        A.hand(kid(a, (0, 8.8, 0)), s, 1.8, face, blk, fingers=4, fl=2.2, palm=1.7, curl=0.3, claw=1.0)
    b = arm_of(body, "l").add(Part("hand_l", (0, 11.6, -0.8), (0.95, 0, 0)))              # the open book
    b.box(red, -0.35, -0.3, -3.5, 0.7, 0.7, 5.6)
    for s in (1, -1):
        g = b.add(Part(f"page_{'l' if s > 0 else 'r'}", (0, 0, 0), (0, 0, s * -0.16)))
        side_box(g, ink, s, 0, -0.1, -3.5, 4.0, 0.4, 5.6)
        for i in range(4):                                                    # leaves, each one a little shorter
            side_box(g, "lc_paper" if i % 2 == 0 else W.dk("lc_paper"), s, 0.1, -0.35 - i * 0.22, -3.2 + i * 0.05, 3.7 - i * 0.12, 0.24, 5.0 - i * 0.1)
        for q in range(4):
            for z in range(4):
                side_box(g, "lc_eye" if (q, z, s) == (1, 1, 1) else blk, s, 0.6 + q * 0.75, -1.1, -2.8 + z * 1.15, 0.35, 0.12, 0.8 - 0.2 * ((q + z) % 3 == 0))
        for z in (-3.5, 1.5):
            side_box(g, gold, s, 3.3, -0.2, z, 0.8, 0.6, 0.7)
    kid(b, (0.9, -1.1, 1.4), (-0.5, 0, -0.3)).box("lc_paper", -0.1, -1.6, -2.6, 0.2, 1.8, 3.0)     # one page turning
    tassel_on(b, (0, 0.2, -3.5), 3.4)
    for i in range(3):                                                        # name slips drifting round it
        a = i * 2 * math.pi / 3
        o = body.add(Part(f"orb{i + 1}", (8.6 * math.cos(a), -5 - i * 3, 8.6 * math.sin(a)), (0, 0, 0.15 * i)))
        o.box("lc_paper", -1.1, -2.6, -0.12, 2.2, 3.6, 0.24)
        kid(o, (0, 0.9, 0), (0.2, 0, 0)).box("lc_paper", -1.1, 0, -0.12, 2.2, 1.9, 0.24)
        for z in (-0.25, 0.1):
            glyphs(o, "lc_eye" if i == 0 else blk, 0, -2.0, z, 2, 1.0, 0.15, i)
        o.box(red, -1.2, -3.0, -0.25, 2.4, 0.5, 0.5)
        tassel_on(o, (0, -5.0, 0), 2.2)
        A.shard(o, wisp, (0, 2.8, 0.1), (math.pi - 0.2, 0, 0.1), 0.6, 1.6)
    return root


def cudgelkin():
    """A dokkaebi of the lower courts: barrel body, one horn, tiger-hide kilt and an iron-studded club it is far too
    fond of. It likes wrestling, buckwheat, and people who fall over."""
    blu, bd, hr_, tig, red, gold, eyem, hornm, wood, iron, wisp = "lc_blue", W.dk("lc_blue"), "lc_hair", "lc_tiger", "lc_red", "lc_gold", "lc_eye", "lc_horn", "lc_wood", "lc_iron", "lc_wisp"
    td = W.dk(tig)
    root, body, head, e = W.person(8, 11, 12, 8.4, 11, 4.2, blu, blu, lean=0.14, lw=4.6)
    la, ra = arm_of(body, "l"), arm_of(body, "r")
    la.pivot, ra.pivot = (7.8, -9.0, -0.4), (-7.8, -9.0, -0.4)
    hull(body, blu, 14.0, 6.6, 9.4, y=-8.6, z=-4.7)
    hull(body, blu, 13.0, 7.4, 10.4, y=-3.4, z=-5.6)                                # the belly he is proud of
    body.box(bd, -0.5, -3.4, -5.85, 1.0, 0.9, 0.5)
    for s in (1, -1):
        q = kid(body, (s * 3.2, -8.8, -4.6), (0.1, s * -0.15, s * 0.08))
        q.box(blu, -2.8, -1.7, -0.7, 5.6, 3.2, 1.4, s < 0)
        q.box(bd, -2.4, 1.4, -0.6, 4.8, 0.45, 1.0, s < 0)
        q.box(bd, -0.35, 0.3, -0.95, 0.7, 0.6, 0.4)
        kid(body, (s * 4.4, -11.4, 0.2), (0, 0, s * 0.35)).box(blu, -2.9, -1.0, -3.4, 5.8, 2.4, 7.0, s < 0)
        kid(body, (s * 5.4, -3.0, -4.2), (0, s * -0.6, 0)).box(bd, -1.4, -0.2, -0.2, 2.8, 0.4, 0.5)
        for i in range(4):
            lock(body, hr_, (s * (0.5 + 0.7 * (i % 2)), -9.8 + i * 0.7, -4.9), (-0.12, 0, s * -0.15), 0.8, 1.7, 0.5)
        side_box(body, bd, s, 0.3, -10.6, 4.5, 0.6, 8.6, 0.5)
    for i in range(7):                                                        # tiger skin: striped, ragged, with the paws still on
        x = (i - 3) * 1.9
        body.box(tig if i % 2 else td, x - 0.96, -2.2, -5.7 + 0.12 * abs(i - 3), 1.92, 2.4, 0.9)
        body.box(tig if i % 2 else td, x - 0.96, -2.2, 4.5, 1.92, 2.4, 0.8)
    for s in (1, -1):
        for i in range(5):
            side_box(body, tig if i % 2 else td, s, 6.2, -2.2, -4.7 + i * 1.9, 0.9, 2.4, 1.9)
        q = kid(body, (s * 5.8, 0.0, -4.2), (-0.1, s * -0.4, s * -0.15))
        q.box(tig, -1.0, 0, -0.4, 2.0, 2.6, 0.9)
        for k in range(3):
            q.box("lc_white", -0.95 + k * 0.7, 2.4, -0.7, 0.5, 0.9, 0.9)
        A.drape(body, tig, 8.4, 4.0, 5, at=(s * 6.2, -0.2, 0.2), face=math.pi / 2, rx=0.12 * s, alt=td, rag=0.45, seed=4 + s, t=0.6)
    for i, x in enumerate((-3.8, 0, 3.8)):
        k = body.add(Part(f"kilt{i}", (x, 0, -5.0), (-0.12, 0, 0)))
        A.drape(k, tig, 4.0, 4.4 + (i % 2), 3, rx=0.0, alt=td, rag=0.4, seed=i + 2, t=0.6)
    A.drape(body.add(Part("kilt3", (0, 0, 4.6), (0.12, 0, 0))), tig, 11.2, 5.0, 7, rx=0.0, alt=td, rag=0.4, seed=9, t=0.6)
    lock(body, tig, (0.4, -0.8, 5.4), (0.4, 0, 0.1), 1.4, 6.6, 1.2, "lc_white")          # and the tail
    st = body.add(Part("strap", (0, -6.2, -5.4), (0, 0, 0.7)))
    for i in range(6):
        st.box(red if i % 2 else W.dk(red), -8.0 + i * 2.7, -0.7, -0.2 + 0.1 * abs(i - 2.5), 2.75, 1.4, 0.8)
    for x in (-4.6, -2.0, 0.6, 3.2):                                           # coins on a cord
        ring(kid(st, (x, 0, -0.5), (0, 0, 0.4 * x)), gold, 0.85, 8, (0.75, 0.6, 0.4))
    q = kid(body, (4.6, -0.6, -5.2), (-0.1, 0, 0.1))                             # gourd of rice wine
    blob(q, wood, 0, 2.4, 0, 1.6)
    blob(q, wood, 0, 0.6, 0, 1.0)
    q.box(red, -0.75, 1.1, -0.75, 1.5, 0.5, 1.5)
    q.box(gold, -0.35, -1.0, -0.35, 0.7, 0.9, 0.7)
    head.pivot = (0, -11.0, -1.6)
    hull(head, blu, 8.6, 7.2, 7.4, y=-3.4, z=-4.4)
    q = kid(head, (0, -4.2, -4.3), (-0.12, 0, 0))                                # a wide flat nose
    q.box(blu, -0.9, -0.3, -0.9, 1.8, 1.6, 1.4)
    q.box(blu, -1.7, 1.0, -1.5, 3.4, 1.6, 2.1)
    for s in (1, -1):
        sb(q, "socket", s, 0.4, 1.9, -1.65, 0.8, 0.5, 0.3)
        A.eye(head, s, (2.1, -4.0, -4.4), 2.0, 1.4, ("socket", eyem), yaw=0.16, tilt=0.25, brow=hr_, slit="lc_black", deep=0.7)
        for i in range(3):                                                    # bushy brows curling up at the ends
            lock(head, hr_, (s * (1.6 + i * 0.8), -5.3 - i * 0.2, -5.0), (-0.3, 0, s * (0.7 + 0.2 * i)), 0.8, 1.8, 0.6, up=True)
        kid(head, (s * 3.0, -2.0, -4.2), (0.2, s * -0.3, 0)).box(blu, -1.3, -0.8, -0.7, 2.6, 1.6, 1.4)
        kid(head, (s * 3.0, -1.4, -4.8), (0, s * -0.3, s * -0.5)).box(bd, -0.9, -0.15, -0.2, 1.8, 0.3, 0.4)
    head.box("lc_black", -3.0, -1.7, -4.8, 6.0, 0.5, 0.6)
    for i in range(6):
        head.box("lc_white", -2.6 + i * 0.9, -1.4, -4.8, 0.6, 0.8, 0.5)
    hair_n = 9
    for i in range(hair_n):                                                   # shock of rust-dark hair, sideburns, topknot
        x = (i - 4) * 1.05
        lock(head, hr_ if i % 2 else W.dk(hr_), (x, -6.7 + abs(x) * 0.12, -3.2), (-1.0, 0, x * 0.18), 1.5, 2.6 + (i % 3) * 0.5, 0.9, up=True)
        lock(head, hr_ if i % 2 else W.dk(hr_), (x, -6.4, 3.0), (0.25, 0, -x * 0.05), 1.5, 6.0 + (i % 3), 1.2)
    head.box(hr_, -4.2, -7.6, -3.0, 8.4, 2.4, 6.4)
    for s in (1, -1):
        for i in range(4):
            lock(head, hr_ if i % 2 else W.dk(hr_), (s * 4.2, -6.2, -1.6 + i * 1.4), (0.06, 0, s * -0.12), 1.3, 5.4 + (i % 2), 1.0)
    hair = head.add(Part("mane", (0, -7.6, 1.6), (-0.4, 0, 0)))
    drum(hair, red, 1.5, -1.6, 1.1)
    for i, x in enumerate((-3.4, -1.2, 1.2, 3.4)):
        for k in range(3):
            lock(hair, hr_ if k % 2 else W.dk(hr_), (x * 0.45, -1.0, (k - 1) * 0.9), (-0.25 * (k - 1), 0, x * 0.17), 1.4, 4.4 + (i % 2) * 1.2, 1.0, up=True)
    hr = head.add(Part("horn", (0.6, -7.8, -2.6), (0.15, 0, 0.1)))
    drum(hr, bd, 1.6, -0.2, 1.0)
    p = hr
    for i, (w, l) in enumerate(((2.5, 1.7), (2.1, 1.7), (1.6, 1.6), (1.1, 1.5), (0.6, 1.2))):
        p.box(hornm, -w / 2, -l, -w / 2, w, l + 0.2, w)
        p.box(W.dk(hornm), -w / 2 - 0.12, -0.35, -w / 2 - 0.12, w + 0.24, 0.45, w + 0.24)
        p = kid(p, (0, -l, 0), (-0.14, 0, -0.05))
    for n, s in LR:
        q = head.add(Part(f"ear_{n}", (s * 4.0, -3.8, -0.6), (0, s * 0.5, s * -0.3)))
        for i, (x, h) in enumerate(((0, 2.6), (1.3, 2.2), (2.5, 1.5), (3.5, 0.8))):
            side_box(q, blu, s, x, -h * 0.55, -0.4 + 0.04 * i, 1.4, h, 0.9 - 0.08 * i)
        side_box(q, bd, s, 0.4, -0.5, -0.6, 2.4, 1.0, 0.4)
        ring(kid(q, (s * 2.4, 1.6, 0)), gold, 0.7, 6, (0.7, 0.35, 0.4))
        lock(q, hr_, (s * 3.8, -0.3, 0), (0, 0, s * 1.2), 0.5, 1.4, 0.4, up=True)
    jaw = head.add(Part("jaw", (0, -1.0, -1.6), (0.16, 0, 0)))
    hull(jaw, blu, 7.8, 2.8, 5.0, y=1.1, z=-3.6)
    jaw.box(red, -2.9, -0.5, -3.2, 5.8, 0.6, 2.8)
    for i in range(5):
        jaw.box("lc_white", -2.1 + i * 0.9, -0.8, -3.4, 0.6, 0.9, 0.5)
    for s in (1, -1):                                                         # tusks
        q = kid(jaw, (s * 2.4, 0.4, -3.6), (0.2, 0, s * 0.12))
        q.box(hornm, -0.6, -1.6, -0.6, 1.2, 2.0, 1.2)
        q = kid(q, (0, -1.5, 0), (-0.25, 0, s * 0.1))
        q.box(hornm, -0.42, -1.2, -0.42, 0.84, 1.4, 0.84)
        q.box(hornm, -0.22, -1.9, -0.22, 0.44, 0.9, 0.44)
        for i in range(3):
            lock(jaw, hr_, (s * (0.4 + i * 1.0), 1.8, -3.5 + 0.3 * i), (-0.1, 0, s * -0.06 * i), 1.1, 3.8 - i * 0.8, 0.9)
    for side, s in LR:
        a, f, w = arm_of(body, side), e[f"fore_{side}"], e[f"arm_{side}"]
        blob(a, blu, 0, -0.4, 0, 2.9)
        kid(a, (0, 1.8, -0.9), (0.08, 0, 0)).box(blu, -2.0, -1.4, -1.6, 4.0, 3.4, 2.6, s < 0)
        for i in range(4):                                                    # hairy forearms, brass bangle
            for k in range(2):
                lock(f, hr_ if (i + k) % 2 else W.dk(hr_), (s * (1.5 if k else 0.3), -0.2 + i * 0.7, 1.4 - k * 1.8 + 0.4 * i), (0.35, 0, s * -0.3 * k), 1.0, 2.0, 0.6)
        f.box(gold, -2.15, 2.8, -2.2, 4.3, 0.8, 4.4, s < 0)
        f.box(gold, -2.0, 3.7, -2.05, 4.0, 0.4, 4.1, s < 0)
        if s < 0:
            A.fist(w, s, 4.4, blu, bd, y=-1.4, h=3.2)
        else:
            A.hand(w, s, 4.2, blu, hornm, fingers=4, fl=2.6, palm=2.6, curl=0.4, claw=0.9, y=-1.0)
        A.paw(e[f"leg_{side}"], s, 5.0, 5.8, blu, bd, hornm, toes=4, h=1.8, cl=0.8, y=-1.8)
        for i in range(3):
            lock(e[f"shin_{side}"], hr_, (s * 1.6, 0.4 + i * 0.6, -0.8 + i), (0.2, 0, s * -0.25), 0.9, 1.7, 0.6)
    ra.rot = (-0.4, 0, 0.1)
    h = e["arm_r"].add(Part("hand_r", (0, 0.4, 0), (1.25, 0, 0)))                  # the club
    for i in range(5):
        w = 1.7 if i % 2 else 2.0
        h.box(red if i % 2 else wood, -w / 2, -3.0 + i * 1.45, -w / 2, w, 1.5, w)
    drum(h, iron, 1.4, 4.0, 1.0)
    ring(kid(h, (0, 5.9, 0)), iron, 0.9, 6, (0.8, 0.4, 0.5))
    for i, (r, y0, l) in enumerate(((1.4, -5.6, 2.8), (1.8, -8.4, 3.0), (2.3, -11.6, 3.4), (2.7, -15.2, 3.8), (2.9, -18.8, 3.8))):
        drum(h, wood if i % 2 else W.dk(wood), r, y0, l)
    for r, y, t in ((2.0, -8.7, 0.7), (2.6, -12.1, 0.8), (3.1, -15.6, 0.8), (3.2, -19.4, 1.1)):
        drum(h, iron, r, y, t)
    drum(h, iron, 2.2, -20.2, 0.9)
    for r, y, n, o in ((3.0, -17.4, 8, 0), (2.8, -13.8, 8, 0.4), (2.3, -10.2, 6, 0)):    # studs, two tiers each, and a few that glow
        for i in range(n):
            a = i * 2 * math.pi / n + o
            q = kid(h, (math.sin(a) * r, y, math.cos(a) * r), (0, a, 0))
            q.box(iron, -0.65, -0.65, -0.5, 1.3, 1.3, 0.8)
            q.box(iron if i % 3 else wisp, -0.35, -0.35, 0.2, 0.7, 0.7, 0.7)
    tassel_on(h, (0.9, 4.6, 0), 3.6)
    return root


def haesol():
    """The keeper of the ledger. Four and a half blocks of court robe, a beaded crown that never lets you see all of the
    face, a brush the size of a spear. Behind the shoulders stands a wheel of ten small doors; from the second half on
    they are open."""
    red, rd, blk, bkd, gold, gd, wht, ink, face, fd, wisp, eyem, pap = "lc_red", W.dk("lc_red"), "lc_black", W.dk("lc_black"), "lc_gold", W.dk("lc_gold"), "lc_white", "lc_ink", "lc_face", W.dk("lc_face"), "lc_wisp", "lc_eye", "lc_paper"
    root, body, head, e = W.person(14, 18, 11, 6.4, 15, 3.6, red, blk, lean=0.06)
    hull(body, red, 13.2, 8.6, 7.8, y=-14.2, z=-3.9)
    hull(body, red, 11.8, 9.0, 7.2, y=-7.4, z=-3.6)
    for s in (1, -1):                                                         # crossed collars, a yoke, embroidered clouds, folds
        for i, m in enumerate((wht, gold, blk)):
            kid(body, (s * (1.5 + i * 0.95), -18.6, -4.0 - 0.15 * i), (0.05, 0, s * (0.26 + 0.02 * i))).box(m, -0.65, 0, -0.45, 1.3, 8.6 - i * 0.6, 1.0)
            kid(body, (s * (1.4 + i * 0.9), -18.9, 0), (0, 0, s * 0.25)).box(m, -0.8, -0.8 + 0.1 * i, -3.6, 1.6, 1.5, 7.4)
        kid(body, (s * 6.0, -18.2, 0), (0, 0, s * 0.2)).box(red, -2.8, -0.9, -3.7, 5.6, 2.2, 7.4, s < 0)
        q = kid(body, (s * 6.6, -19.2, 0), (0, 0, s * 0.16))                       # stiff gold shoulder boards
        side_box(q, gold, s, -2.2, -0.4, -3.2, 5.0, 0.8, 6.4)
        side_box(q, gd, s, -1.8, -0.9, -2.5, 4.2, 0.6, 5.0)
        for i in range(4):
            tassel_on(q, (s * 2.7, 0.3, -2.4 + i * 1.6), 3.4, gold)
        for i in range(4):
            q = kid(body, (s * 4.8, -15.6 + i * 1.7, -4.3), (0.02, s * -0.1, 0.4 * (-1) ** i))
            q.box(gold, -0.9, -0.2, -0.15, 1.8, 0.35, 0.35)
            q.box(gold, -0.2 - s * 0.6, -0.6, -0.15, 0.4, 0.8, 0.35)
        for i in range(4):
            kid(body, (s * (1.0 + i * 1.4), -17.4, 3.8), (-0.02, 0, s * 0.03)).box(rd if i % 2 else red, -0.75, 0, -0.5, 1.5, 11.0, 1.1)
    q = kid(body, (0, -11.0, -4.6), (0.04, 0, 0))                                 # rank badge: framed, a tiger-eye of light, waves under it
    q.box(gold, -2.8, -2.8, -0.35, 5.6, 5.6, 0.7)
    q.box(ink, -2.2, -2.2, -0.6, 4.4, 4.4, 0.5)
    ring(kid(q, (0, -0.4, -0.7)), wisp, 1.2, 8, (0.95, 0.4, 0.3))
    q.box(eyem, -0.45, -0.85, -0.95, 0.9, 0.9, 0.4)
    for i in range(4):
        kid(q, (-1.6 + i * 1.05, 1.6, -0.75), (0, 0, 0.78)).box(gold, -0.4, -0.4, -0.15, 0.8, 0.8, 0.3)
    hull(body, blk, 12.2, 2.4, 8.0, y=-5.4, z=-4.0, cut=0.1, ends=False)            # jade belt standing off the waist
    for i in range(5):
        x = (i - 2) * 2.4
        body.box(gold, x - 1.0, -6.4, -4.5, 2.0, 2.0, 0.6)
        body.box("lc_blue", x - 0.6, -6.0, -4.75, 1.2, 1.2, 0.4)
    for i in range(4):
        x, z = ((0, -3.4), (5.6, 0), (0, 3.4), (-5.6, 0))[i]
        k = body.add(Part(f"robe{i}", (x, -4.4, z), ((-0.14, 0, 0.14, 0)[i], 0, (0, -0.14, 0, 0.14)[i])))
        w = (10.4, 7.6, 10.4, 7.6)[i]
        fa = (0, 0, math.pi, 0)[i]
        A.drape(k, red, w, 15.4, 7 if i % 2 == 0 else 5, face=(0, math.pi / 2, 0, math.pi / 2)[i], rx=0.0, alt=rd, hem=gold, t=0.7, fold=0.5)
        A.drape(k, blk, w + 0.3, 1.9, 7 if i % 2 == 0 else 5, at=(0, 15.2, 0), face=(0, math.pi / 2, 0, math.pi / 2)[i], rx=0.0, alt=bkd, t=0.8, fold=0.5)
        if i % 2 == 0:                                                        # waves and peaks along the hem
            zz = -0.8 if i == 0 else 0.6
            for j in range(7):
                kid(k, (-4.2 + j * 1.4, 13.4 + 0.5 * (j % 2), zz), (0, 0, 0.78)).box(gold if j % 2 else ink, -0.6, -0.6, -0.2, 1.2, 1.2, 0.5)
    ap = body.add(Part("tassel", (0, -4.6, -5.2), (-0.1, 0, 0)))
    A.drape(ap, ink, 3.4, 13.0, 3, rx=0.0, alt=W.dk(ink), hem=gold, t=0.5)
    glyphs(ap, gold, 0, 1.4, -0.95, 6, 1.1, 0.4)
    for s in (1, -1):
        tassel_on(ap, (s * 2.6, 0.2, 0.2), 9.0)
        ring(kid(ap, (s * 2.6, 1.2, -0.1)), "lc_blue", 0.9, 8, (0.75, 0.5, 0.5))
    head.pivot = (0, -18.0, -0.2)
    head.box(face, -1.4, -2.4, -1.4, 2.8, 3.0, 2.8)
    head.box(face, -3.2, -9.4, -3.2, 6.4, 4.2, 6.2)
    head.box(face, -3.0, -5.8, -3.3, 6.0, 2.4, 5.6)
    head.box(face, -2.3, -3.6, -3.3, 4.6, 1.4, 3.6)
    head.box(face, -1.4, -2.6, -3.4, 2.8, 1.0, 2.0)
    head.box(blk, -3.5, -9.8, -1.6, 7.0, 6.0, 5.4)
    q = kid(head, (0, -6.6, -3.3), (-0.15, 0, 0))
    q.box(face, -0.45, 0, -0.6, 0.9, 2.2, 1.0)
    q.box(face, -0.75, 1.5, -0.75, 1.5, 0.8, 1.1)
    head.box(red, -0.9, -3.55, -3.6, 1.8, 0.3, 0.5)
    head.box(blk, -1.2, -3.7, -3.55, 2.4, 0.2, 0.4)
    for s in (1, -1):
        A.eye(head, s, (1.65, -5.9, -3.4), 1.8, 0.85, ("socket", eyem), yaw=0.14, tilt=0.22, brow=face, slit=blk, deep=0.6)
        for i in range(3):                                                    # brows that sweep up like brush strokes
            kid(head, (s * (0.9 + i * 0.8), -7.1 - i * 0.35, -3.7 + 0.1 * i), (0, s * -0.12, s * (-0.35 - 0.1 * i))).box(blk, -0.6, -0.25 + 0.05 * i, -0.2, 1.2, 0.5 - 0.1 * i, 0.5)
        kid(head, (s * 2.3, -4.4, -3.4), (0, 0, s * 0.3)).box(fd, -0.25, -0.9, -0.1, 0.5, 2.0, 0.3)
        side_box(head, face, s, 3.1, -6.6, -1.4, 0.6, 2.4, 1.3)
        for i in range(4):
            lock(head, blk if i % 2 else bkd, (s * 3.3, -8.4, -1.2 + i * 1.3), (0.02, 0, s * -0.04), 0.9, 9.6 + (i % 2) * 1.2, 0.9)
        for i in range(7):                                                    # ear cords
            head.box((red, gold, wisp)[i % 3], s * (3.7 + 0.02 * i) - 0.35, -9.2 + i * 1.7, -1.6, 0.7, 1.1, 0.7)
        side_box(head, red, s, 3.6, -9.4, -1.4, 0.24, 12.4, 0.24)
        for i in range(2):                                                    # long thin moustache
            q = kid(head, (s * 0.5, -4.0, -3.8), (-0.05, 0, s * -(0.55 - 0.25 * i)))
            lock(q, blk, (0, 0, 0), (0, 0, 0), 0.4, 3.6 + i, 0.35)
    for i in range(6):
        lock(head, blk if i % 2 else bkd, ((i - 2.5) * 1.15, -8.6, 3.4), (0.05, 0, (2.5 - i) * 0.02), 1.3, 13.0 - abs(i - 2.5) * 0.8, 0.9)
    beard = head.add(Part("jaw", (0, -2.4, -2.8), (0.08, 0, 0)))
    for i in range(7):
        x = (i - 3) * 0.55
        lock(beard, blk if i % 2 else bkd, (x, -0.2 + abs(x) * 0.1, -0.5 + abs(x) * 0.25), (-0.02, 0, -x * 0.05), 0.85, 9.2 - abs(i - 3) * 1.5, 0.8)
    beard.box(gold, -0.8, 5.0, -1.1, 1.6, 0.9, 1.4)
    cr = head.add(Part("mane", (0, -9.8, 0)))                                       # board crown with bead curtains
    drum(cr, blk, 4.1, -3.2, 3.4)
    drum(cr, gold, 4.3, -1.0, 1.0)
    for i in range(8):
        a = i * math.pi / 4
        q = kid(cr, (math.sin(a) * 4.0, -1.2, math.cos(a) * 4.0), (0, a, 0))
        q.box(gold, -0.7, -1.6, -0.3, 1.4, 1.8, 0.7)
        A.shard(q, gold, (0, -1.4, 0.1), (0, 0, 0), 0.8, 1.3)
        q.box(eyem if i % 2 else wisp, -0.35, -0.9, 0.3, 0.7, 0.7, 0.4)
    for i in range(6):                                                        # the board, planked and edged, dragons at the corners
        cr.box(blk if i % 2 else bkd, -4.6 + i * 1.54, -4.4, -7.4, 1.55, 1.0 + 0.1 * (i % 2), 14.8)
    for z in (-7.8, 7.2):
        cr.box(gold, -4.9, -4.7, z, 9.8, 1.4, 0.7)
    for s in (1, -1):
        sb(cr, gold, s, 4.5, -4.7, -7.6, 0.6, 1.4, 15.2)
        for z in (-7.6, 7.6):
            A.shard(cr, gold, (s * 4.7, -4.4, z), (0.6 if z > 0 else -0.6, 0, 0), 0.9, 1.8)
        q = kid(cr, (s * 4.4, -1.6, 0), (0, 0, s * 1.5))                              # hairpin through it
        q.box(gold, -0.35, -2.6, -0.35, 0.7, 2.8, 0.7)
        blob(q, wisp, 0, -3.0, 0, 0.8)
    for z in (-7.0, 6.6):
        for i in range(5):
            b = cr.add(Part(f"bead{'f' if z < 0 else 'b'}{i}", (-3.6 + i * 1.8, -3.2, z), (0, 0, 0)))
            b.box(gold, -0.1, 0, -0.1, 0.2, 6.8, 0.2)
            for q in range(6):
                m = (red, wisp, gold)[q % 3]
                b.box(m, -0.38, 0.1 + q * 1.1, -0.26, 0.76, 0.7, 0.52)
                b.box(m, -0.26, 0.1 + q * 1.1, -0.38, 0.52, 0.7, 0.76)
            A.shard(b, red, (0, 6.7, 0), (math.pi, 0, 0), 0.5, 1.2)
    wheel = body.add(Part("shell", (0, -13.0, 5.6)))
    drum(kid(wheel, (0, 0, 0), (math.pi / 2, 0, 0)), gold, 2.6, -0.6, 1.2)
    drum(kid(wheel, (0, 0, 0), (math.pi / 2, 0, 0)), blk, 1.8, -0.9, 1.9)
    for i in range(20):                                                       # an inner rim joins the spokes
        a = i * math.pi / 10
        kid(wheel, (math.sin(a) * 6.6, -math.cos(a) * 6.6, 0), (0, 0, a)).box(gold if i % 2 else gd, -1.1, -0.35, -0.4, 2.2, 0.7, 0.8)
    for i in range(10):
        r = wheel.add(Part(f"court{i}", (0, 0, 0), (0, 0, i * math.pi / 5)))
        r.box(gold, -0.35, -8.8, -0.35, 0.7, 6.6, 0.7)
        r.box(gd, -0.6, -4.6, -0.5, 1.2, 0.6, 1.0)
        r.box(blk, -2.0, -13.4, -0.6, 4.0, 4.8, 1.4)
        for s in (1, -1):                                                     # a gate each: posts, sill, tiled roof curling up at the ends, studs
            sb(r, red, s, 1.5, -13.4, -1.0, 0.6, 4.8, 2.0)
            q = kid(r, (0, -13.8, 0), (0, 0, s * 0.10))
            q.box(blk, 0 if s > 0 else -2.6, -0.4, -1.3, 2.6, 0.8, 2.6, s < 0)
            kid(q, (s * 2.4, 0, 0), (0, 0, s * -0.5)).box(gold, 0 if s > 0 else -0.9, -0.3, -1.1, 0.9, 0.5, 2.2, s < 0)
            for k in range(2):
                sb(r, gold, s, 0.35, -12.2 + k * 1.6, -1.25, 0.4, 0.4, 0.3)
            sb(r, rd, s, 0.08, -12.9, -1.05, 1.35, 3.8, 0.5)
        r.box(gold, -1.4, -14.6, -0.5, 2.8, 0.5, 1.0)
        r.box(gold, -2.2, -8.9, -1.0, 4.4, 0.6, 2.0)
        o = r.add(Part(f"f2_door{i}", (0, 0, 0)))
        m = eyem if i % 2 else wisp
        o.box(m, -1.4, -12.9, -1.35, 2.8, 3.8, 0.5)
        o.box(wht, -0.3, -12.0, -1.5, 0.6, 2.2, 0.4)
        for s in (1, -1):
            kid(o, (s * 1.4, -11.0, -1.2), (0, s * 0.9, 0)).box(rd, -0.1 if s > 0 else -1.3, -1.9, -0.2, 1.4, 3.8, 0.4)
        for k in (-1, 0, 1):
            lock(o, m, (k * 0.8, -12.8, -1.2), (0.2, 0, k * 0.3), 0.6, 1.8 - abs(k) * 0.4, 0.4, up=True)
    for side, s in LR:
        a, f, w = arm_of(body, side), e[f"fore_{side}"], e[f"arm_{side}"]
        A.limb(a, red, 7.0, 4.9, 4.4, s=s, y=-1.4)
        for i in range(4):
            kid(a, (0, 0.6 + i * 1.6, 0), (0.1, 0, 0.12 * (-1) ** i)).box(rd if i % 2 else red, -2.5, -0.5, -2.5, 5.0, 1.1, 5.0)
        a.box(gold, -2.55, 2.0, -2.55, 5.1, 0.6, 5.1, s < 0)
        f.box(red, -2.1, -0.8, -2.2, 4.2, 5.4, 4.8, s < 0)                               # sleeves like sails, in folds
        for x in (-2.3, 2.3):
            for i in range(5):
                l = 6.4 + i * 0.95
                q = kid(f, (x, -1.2, -2.6 + i * 1.6), (0.07 * i, 0, -0.07 if x > 0 else 0.07))
                q.box(red if i % 2 else rd, -0.4 - 0.12 * (i % 2), 0, -0.9, 0.8 + 0.24 * (i % 2), l, 1.8)
                q.box(gold, -0.55, l - 2.0, -0.92, 1.1, 0.6, 1.84)
                q.box(wht, -0.6, l - 1.4, -0.94, 1.2, 1.7, 1.88)
        f.box(rd, -2.4, -1.0, -3.5, 4.8, 6.6, 0.8, s < 0)
        q = kid(f, (0, -1.0, 4.4), (0.35, 0, 0))
        q.box(rd, -2.2, 0, -0.4, 4.4, 9.6, 0.8, s < 0)
        f.box(blk, -1.6, 4.6, -1.6, 3.2, 1.0, 3.2, s < 0)
        if s < 0:
            A.fist(w, s, 3.0, face, fd, y=-1.0, h=2.6)
        else:
            A.hand(w, s, 3.0, face, blk, fingers=4, fl=3.2, palm=2.2, curl=0.3, claw=1.6, y=-0.8)
        A.boot(e[f"leg_{side}"], s, 4.0, 6.2, blk, gold, h=2.2)
        kid(e[f"leg_{side}"], (0, -1.2, -3.8), (-0.6, 0, 0)).box(blk, -1.2, -0.9, -1.4, 2.4, 1.4, 1.8)
    ra, la = arm_of(body, "r"), arm_of(body, "l")
    ra.rot, la.rot = (-0.7, 0, 0.22), (-0.95, 0, -0.12)
    h = e["arm_r"].add(Part("hand_r", (0, 0.4, 0), (-0.1, 0, -0.2)))                   # the brush, held like a spear, bristles first
    for i in range(6):
        w = 1.5 if i % 2 else 1.7
        h.box(blk if i % 2 else bkd, -w / 2, -10.0 + i * 4.1, -w / 2, w, 4.2, w)
        drum(h, gold if i in (0, 5) else red, 1.1, -10.0 + i * 4.1, 0.5)
    glyphs(h, gold, 0, -4.4, -0.95, 5, 0.7, 0.3)
    drum(h, gold, 1.4, -11.2, 1.3)
    ring(kid(h, (0, -12.4, 0)), gold, 0.9, 6, (0.8, 0.4, 0.4))
    tassel_on(h, (0, -11.8, -0.9), 6.0)
    drum(h, gold, 1.5, 14.0, 1.2)
    drum(h, gd, 1.9, 15.1, 1.3)
    for r, y, l, m in ((1.8, 16.3, 1.6, wht), (2.3, 17.8, 2.2, wht), (2.4, 19.9, 1.8, W.dk(wht)), (2.0, 21.6, 1.8, ink), (1.4, 23.3, 1.6, ink), (0.8, 24.8, 1.5, blk)):
        drum(h, m, r, y, l)
    for i in range(8):
        a = i * math.pi / 4
        lock(h, wht if i % 2 else ink, (math.sin(a) * 2.0, 18.4 + (i % 2) * 1.4, math.cos(a) * 2.0), (math.cos(a) * -0.12 + 0.0, 0, math.sin(a) * 0.12), 0.9, 5.4, 0.7)
    A.shard(h, eyem, (0, 26.0, 0), (math.pi, 0, 0), 0.9, 1.6)
    lock(h, eyem, (0.6, 24.6, -0.6), (0, 0, 0), 0.4, 3.0, 0.4)
    bk = e["arm_l"].add(Part("hand_l", (0, 1.6, -0.6), (1.0, 0, 0)))
    bk.box(red, -0.5, -0.5, -5.6, 1.0, 1.1, 9.2)
    for s in (1, -1):
        g = bk.add(Part(f"page_{'l' if s > 0 else 'r'}", (0, 0, 0), (0, 0, s * -0.14)))
        side_box(g, blk, s, 0, -0.2, -5.5, 6.4, 0.6, 9.0)
        for i in range(5):
            side_box(g, pap if i % 2 == 0 else W.dk(pap), s, 0.2, -0.5 - i * 0.28, -5.1 + 0.06 * i, 5.9 - i * 0.16, 0.3, 8.2 - 0.12 * i)
        for q in range(5):
            for z in range(5):
                if (q + z) % 4 != 3:
                    side_box(g, eyem if (q, s) == (2, 1) else blk, s, 0.8 + q * 1.0, -1.75, -4.6 + z * 1.5, 0.5, 0.14, 1.1 - 0.35 * ((q * z) % 3 == 1))
        for z in (-5.7, 2.6):
            side_box(g, gold, s, 5.4, -0.4, z, 1.2, 1.0, 1.1)
    kid(bk, (1.2, -1.7, 2.2), (0, 0.1, -0.5)).box(pap, -0.12, -2.8, -4.4, 0.24, 3.0, 5.2)
    tassel_on(bk, (0, 0.2, -5.6), 5.0)
    for i in range(5):
        a = i * 2 * math.pi / 5
        o = body.add(Part(f"orb{i + 1}", (15 * math.cos(a), -8 - (i % 3) * 4, 15 * math.sin(a)), (0, 0, 0.12 * i)))
        o.box(pap, -1.7, -4.0, -0.15, 3.4, 4.6, 0.3)
        q = kid(o, (0, 0.5, 0), (0.12 * (-1) ** i, 0, 0))
        q.box(pap, -1.7, 0, -0.15, 3.4, 3.5, 0.3)
        for z in (-0.32, 0.12):
            glyphs(o, blk if i % 2 else eyem, 0, -3.2, z, 2, 1.4, 0.2, i)
            glyphs(q, blk if i % 2 else eyem, 0, 0.6, z, 1, 1.4, 0.2, i + 1)
        o.box(red, -1.9, -4.5, -0.35, 3.8, 0.7, 0.7)
        for s in (1, -1):
            sb(o, gold, s, 1.7, -4.7, -0.45, 0.5, 1.1, 0.9)
        q.box(red, -1.8, 3.3, -0.3, 3.6, 0.5, 0.6)
        tassel_on(q, (0, 3.6, 0), 3.0)
    return root


# ---------------------------------------------------------------- the Watching Stage

def starhusk():
    """A hero whose patron lost interest. The armour goes on performing: a hollow suit with night inside it, moved by the
    lines of the constellation that once chose it."""
    nt, dp, pl, pd, gold, cloth, cd, st, line = "ws_night", "ws_deep", "ws_plate", W.dk("ws_plate"), "ws_gold", "ws_cloth", W.dk("ws_cloth"), "ws_star", "ws_line"
    root, body, head, e = W.person(12, 13, 9.4, 5.6, 12, 3.0, nt, nt, lean=0.05)
    for s in (1, -1):                                                         # cuirass split down the middle, broken around the hole
        q = kid(body, (s * 0.3, -13.4, -3.0), (0.07, s * -0.14, 0))
        side_box(q, pl, s, 0.5, 0, -1.0, 4.4, 3.2, 1.8)
        side_box(q, pl, s, 1.5, 3.0, -1.1, 3.4, 2.4, 1.8)
        side_box(q, pl, s, 0.6, 5.2, -0.9, 4.0, 2.0, 1.6)
        side_box(q, gold, s, 0.5, 6.9, -1.05, 4.2, 0.6, 1.6)
        side_box(q, gold, s, 0.4, -0.2, -1.15, 4.6, 0.6, 1.6)
        kid(q, (s * 3.0, 1.0, -1.2), (0, 0, s * 0.6)).box(gold, -0.2, 0, -0.15, 0.4, 3.0, 0.4)
        q = kid(body, (s * 0.2, -13.4, 2.8), (-0.05, s * 0.12, 0))
        side_box(q, pl, s, 0, 0, -0.6, 4.8, 4.0, 1.4)
        side_box(q, pd, s, 0.2, 3.9, -0.6, 4.4, 3.2, 1.2)
        side_box(q, gold, s, 0, 6.9, -0.6, 4.6, 0.5, 1.4)
        side_box(body, pd, s, 4.4, -12.0, -2.4, 0.9, 5.2, 4.8)
        kid(body, (s * 3.0, -13.3, 0), (0, 0, s * 0.2)).box(pl, -2.2, -0.7, -3.0, 4.4, 1.4, 6.0, s < 0)
        for i in range(3):                                                    # cracks running out of it
            kid(body, (s * 1.6, -10.6 + i * 1.3, -4.4), (0, s * -0.12, s * (0.9 + 0.35 * i))).box(line, -0.12, -2.4 + 0.4 * i, -0.1, 0.24, 2.4 - 0.4 * i, 0.3)
    body.box(dp, -1.9, -12.0, -3.4, 3.8, 4.2, 0.6)                               # the hole where a heart was
    for i in range(9):
        a = i * 2 * math.pi / 9
        A.shard(body, pd if i % 2 else pl, (math.sin(a) * 2.2, -9.9 - math.cos(a) * 2.3, -3.8), (0.2, 0, a + math.pi), 0.9, 1.0 + 0.3 * (i % 3))
    star(body, st, 0, -9.9, -3.9, 1.6)
    A.lames(body, pl, gold, 9.0, 5.8, -5.8, 1.2, 3, flare=0.12)
    A.belt(body, dp, gold, 9.8, 6.4, -2.2, 1.5)
    star(body, st, 0, -1.45, -3.9, 0.8, 0.4)
    for i, x in enumerate((-3.2, 0, 3.2)):
        k = body.add(Part(f"kilt{i}", (x, -0.2, -2.9), (-0.12, 0, 0)))
        if i == 1:
            A.drape(k, cloth, 3.2, 8.2, 3, rx=0.0, alt=cd, hem=gold, t=0.4, rag=0.15)
            star(k, st, 0, 3.0, -0.8, 0.9, 0.3)
            star(k, st, 0.6, 5.6, -0.8, 0.5, 0.3)
        else:
            for r in range(3):
                k.box(pl if r % 2 == 0 else pd, -1.6 + r * 0.05, r * 1.8, -0.5 - r * 0.12, 3.2 - r * 0.1, 2.0, 0.8)
                k.box(gold, -1.65, r * 1.8 + 1.7, -0.62 - r * 0.12, 3.3, 0.35, 0.9)
    for s in (1, -1):
        q = kid(body, (s * 4.7, -0.2, 0), (0, 0, s * -0.16))
        for r in range(3):
            side_box(q, pl if r % 2 == 0 else pd, s, -0.4 + r * 0.12, r * 1.7, -2.6, 0.9, 1.9, 5.2)
            side_box(q, gold, s, -0.45 + r * 0.12, r * 1.7 + 1.6, -2.7, 1.0, 0.35, 5.4)
    cape = body.add(Part("cape", (0, -13.0, 3.8), (0.16, 0, 0)))
    A.drape(cape, cloth, 9.8, 16.8, 8, rx=0.0, alt=cd, hem=gold, t=0.45, rag=0.12, fold=0.5)
    pts = [(-3.4, 3.0), (-0.6, 5.2), (2.6, 3.8), (1.2, 9.0), (3.2, 13.0), (-2.4, 12.0)]
    for i, (x, y) in enumerate(pts):                                          # his constellation, joined up
        star(cape, st, x, y, 0.95, 0.8, 0.3)
        if i:
            x0, y0 = pts[i - 1]
            l = math.hypot(x - x0, y - y0)
            kid(cape, (x0, y0, 0.85), (0, 0, -math.atan2(x - x0, y - y0))).box(line, -0.1, 0.5, -0.1, 0.2, l - 1.0, 0.2)
    for s in (1, -1):
        drum(kid(cape, (s * 3.9, -0.2, -0.4), (math.pi / 2, 0, 0)), gold, 1.0, -0.4, 0.8)
    head.box(dp, -2.4, -6.6, -2.6, 4.8, 6.6, 5.0)
    A.dome(head, pl, 6.0, 2.6, 6.2, -5.0, 3)
    for s in (1, -1):                                                         # helm: cheek plates, open front, a cracked side
        q = kid(head, (s * 2.4, -5.0, -1.8), (0.05, s * -0.2, s * 0.04))
        side_box(q, pl, s, -0.3, 0, -1.2, 0.9, 4.4, 3.0)
        side_box(q, gold, s, -0.35, 0, -1.4, 1.0, 4.6, 0.5)
        side_box(q, pl, s, -1.0, 3.0, -1.4, 1.4, 2.0, 1.4)
        side_box(head, pl, s, 2.3, -5.2, -0.4, 0.8, 5.0, 3.4)
        side_box(head, gold, s, 2.9, -4.4, 0.4, 0.5, 1.5, 1.5)
        A.eye(head, s, (1.15, -4.2, -2.7), 1.3, 0.8, (dp, st), yaw=0.12, tilt=-0.1, brow=None, deep=0.5)
        kid(head, (s * 1.3, -5.3, -3.2), (0.1, s * -0.15, s * -0.2)).box(gold, -1.5, -0.4, -0.5, 3.0, 0.7, 1.0)
        star(head, st, s * 1.7, -2.0, -2.8, 0.35, 0.3)
        A.shard(head, pl, (s * 0.8, 0.2, -2.7), (math.pi, 0, 0), 0.9, 1.0)
    star(head, st, -0.4, -1.4, -2.8, 0.3, 0.3)
    head.box(pl, -2.4, -4.8, 2.2, 4.8, 4.8, 0.9)
    head.box(gold, -0.4, -7.6, -3.6, 0.8, 3.0, 0.8)
    head.box(gold, -0.35, -7.9, -3.0, 0.7, 0.9, 6.0)
    kid(head, (0, -5.0, -3.4), (-0.1, 0, 0)).box(gold, -0.35, 0, -0.4, 0.7, 2.6, 0.7)
    cr = head.add(Part("mane", (0, -7.0, 0)))
    for i in range(5):
        a = (i - 2) * 0.5
        c = cr.add(Part(f"ray{i}", (math.sin(a) * 2.2, 0, 1.2), (-0.25, 0, a)))
        l = 4.8 - abs(i - 2) * 0.8
        c.box(gold, -0.55, -l * 0.5, -0.45, 1.1, l * 0.55, 0.9)
        c.box(gold, -0.35, -l, -0.35, 0.7, l * 0.55, 0.7)
        star(c, st, 0, -l - 0.7, 0, 0.8, 0.4)
    for side, s in LR:
        a, f, w = arm_of(body, side), e[f"fore_{side}"], e[f"arm_{side}"]
        A.pauldron(a, s, (0.2, -1.6, 0), 5.0, 5.8, pl, gold, lames=3, tilt=0.22, h=1.6)
        star(a, st, s * 1.4, -2.5, -2.6, 0.7, 0.3)
        a.box(line, -1.6, 3.8, -1.6, 3.2, 0.4, 3.2, s < 0)
        a.box(line, -1.55, 4.6, -1.55, 3.1, 0.25, 3.1, s < 0)
        blob(f, pl, 0, -0.2, 0.2, 1.9)
        A.shard(f, gold, (0, -0.4, 1.4), (-1.4, 0, 0), 0.9, 1.6)
        A.cuff(f, s, pl, gold, 0.9, 4.0, 3.9, 4.0)
        if s < 0:
            A.fist(w, s, 3.0, dp, pl, y=-1.0, h=2.6)
        else:
            A.hand(w, s, 3.0, dp, st, fingers=4, fl=2.4, palm=2.0, curl=0.35, claw=0.7, y=-0.8)
            w.box(pl, -1.0 + 1.0, -0.8, -1.5, 1.0, 1.9, 3.0)
        l = a.add(Part(f"line_{side}", (0, 9.0, 0.4), (-0.06, 0, s * 0.1)))            # the line that lifts the arm
        l.box(line, -0.12, -22.0, -0.12, 0.24, 22.0, 0.24)
        for y in (-6.0, -12.0, -17.0):
            star(l, st, 0, y, 0, 0.45, 0.4)
        star(l, st, 0, -22.4, 0, 1.3, 0.4)
        lg, sh, ft = leg_of(root, side), e[f"shin_{side}"], e[f"leg_{side}"]
        A.cuff(lg, s, pl, gold, 1.2, 3.4, 4.4, 4.6, ridge_=False)
        kid(sh, (0, -0.2, -1.9), (0.15, 0, 0)).box(gold, -1.6, -1.5, -0.9, 3.2, 2.8, 1.6, s < 0)
        star(sh, st, 0, -0.3, -2.9, 0.7, 0.3)
        A.cuff(sh, s, pl, gold, 1.2, 4.2, 4.2, 4.4)
        A.boot(ft, s, 3.6, 5.2, pl, gold, h=1.8)
        A.shard(ft, pl, (0, -0.7, -3.6), (1.5, 0, 0), 1.6, 1.6)
    h = e["arm_r"].add(Part("hand_r", (0, 0.4, 0), (1.3, 0, 0)))                     # greatsword
    for i in range(4):
        w = 1.1 if i % 2 else 1.35
        h.box(cloth if i % 2 else gold, -w / 2, -1.4 + i * 1.4, -w / 2, w, 1.45, w)
    blob(h, gold, 0, 4.8, 0, 1.0)
    star(kid(h, (0, 4.8, 0), (0, math.pi / 2, 0)), st, 0, 0, 0, 1.1, 2.3)
    for s in (1, -1):
        q = kid(h, (0, -2.0, 0), (s * -0.18, 0, 0))
        q.box(gold, -0.8, -0.7, 0 if s > 0 else -3.8, 1.6, 1.4, 3.8)
        q.box(gold, -0.6, -1.6, (3.2 if s > 0 else -4.2), 1.2, 2.0, 1.0)
    star(kid(h, (0, -2.4, 0), (0, math.pi / 2, 0)), st, 0, 0, 0, 1.3, 2.0)
    for y, l, d in ((-8.0, 5.6, 3.8), (-14.0, 6.2, 3.3), (-19.4, 5.6, 2.8), (-22.0, 2.8, 2.0), (-24.0, 2.2, 1.1)):
        h.box(pl, -0.45, y, -d / 2, 0.9, l, d)
        h.box(pd, -0.3, y, -d / 2 - 0.25, 0.6, l, d + 0.5)
    h.box(line, -0.62, -19.6, -0.3, 1.24, 16.0, 0.6)
    for y in (-6.0, -11.0, -16.0):
        star(kid(h, (0, y, 0), (0, math.pi / 2, 0)), st, 0, 0, 0, 0.8, 1.4)
    kid(h, (0, -13.2, -1.7), (0.7, 0, 0)).box(dp, -0.5, -0.5, -0.5, 1.0, 1.0, 1.0)       # a notch
    return root


def voidhound():
    """A piece of night sky that learned to hunt. You see the stars in its flank before you see the hound; the mane burns
    upwards like a comet's tail and the bite arrives a step ahead of the body."""
    nt, nd, dp, st, line, mn, claw = "ws_night", W.dk("ws_night"), "ws_deep", "ws_star", "ws_line", "ws_mane", "ws_claw"
    root = Part("root")
    body = root.add(Part("body", (0, 11.6, 0)))
    hull(body, nt, 8.0, 8.6, 7.8, y=-0.8, z=-7.6)
    hull(body, dp, 6.2, 6.4, 7.6, y=-1.0, z=-1.0)
    hull(body, nt, 7.0, 7.2, 5.4, y=-1.4, z=4.6)
    body.box(dp, -2.4, 2.0, -6.8, 4.8, 1.6, 6.4)
    for s in (1, -1):
        for r in range(3):                                                    # coat: night-dark hair lying back, lit at a few tips
            for i in range(7):
                z = -6.8 + i * 2.2 + (r % 2) * 0.8
                hw = (4.0, 4.0, 3.7, 3.2, 3.1, 3.4, 3.5)[i]
                lock(body, (nt, nd, dp)[(i + r) % 3], (s * hw * (0.82 + 0.1 * r), -4.4 + r * 2.1, z), (0.75, 0, s * -0.14), 2.0, 3.8, 0.8, line if (i * 3 + r) % 5 == 0 else None)
        q = body.add(Part(f"flank_{'l' if s > 0 else 'r'}", (s * 4.4, 0, 0), (0, s * -math.pi / 2, 0)))
        ps = ((-5.4, -2.6, 0.9), (-2.8, 0.6, 0.6), (0.6, -1.6, 0.8), (3.4, -0.4, 0.55), (7.0, -2.4, 1.0))
        for i, (x, y, r) in enumerate(ps):
            star(q, st, x * s, y, 0.0 if abs(x) > 4 else 0.1, r, 0.5)
            if i:
                x0, y0, _ = ps[i - 1]
                l = math.hypot(x - x0, y - y0)
                kid(q, (x0 * s, y0, 0.05), (0, 0, -math.atan2((x - x0) * s, y - y0))).box(line, -0.12, 0.7, -0.2, 0.24, l - 1.4, 0.4)
        for i in range(4):
            lock(body, nd, (s * (0.7 + 0.7 * (i % 2)), 2.6, -6.4 + i * 1.5), (0.35, 0, s * -0.1), 1.3, 2.8, 0.8)
    for i in range(5):
        lock(body, nt if i % 2 else nd, ((i - 2) * 1.3, -2.0 + abs(i - 2) * 0.4, -7.5), (0.0, 0, (2 - i) * 0.12), 1.8, 5.2 - abs(i - 2) * 0.6, 0.9)
    for i in range(8):                                                        # comet mane along the spine
        m = body.add(Part(f"flare{i}", (0, -4.6, -6.6 + i * 1.9), (-0.7 - 0.05 * i, 0, 0.18 * (1 if i % 2 else -1))))
        ln = 5.6 - i * 0.45
        lock(m, mn, (0, 0.4, 0), (0, 0, 0), 1.7 - i * 0.1, ln + 1.4, 1.5, line, up=True)
        for s in (1, -1):
            lock(m, W.dk(mn), (s * 0.7, 0.6, 0.2), (0.12, 0, s * 0.35), 1.2, ln * 0.75, 0.9, mn, up=True)
    neck = body.add(Part("neck", (0, -2.8, -6.6), (0.5, 0, 0)))
    neck.box(nt, -2.4, -3.2, -2.6, 4.8, 4.2, 5.4)
    neck.box(nt, -2.1, -6.6, -2.2, 4.2, 4.0, 4.6)
    for s in (1, -1):
        for i in range(5):
            lock(neck, nt if i % 2 else nd, (s * (2.2 - 0.05 * i), -5.8 + i * 1.3, -1.2 + (i % 2) * 1.4), (0.25, 0, s * -0.2), 1.6, 3.4, 0.8)
    for i in range(4):
        lock(neck, nd, ((i - 1.5) * 0.9, -4.0 + (i % 2) * 1.6, -2.4), (-0.15, 0, (1.5 - i) * 0.1), 1.3, 3.6, 0.7)
    mane = neck.add(Part("mane", (0, -3.4, 1.8)))
    for i in range(7):
        a = (i - 3) * 0.42
        m = mane.add(Part(f"wisp{i}", (math.sin(a) * 2.2, -1.0, -math.cos(a) * 0.4), (-0.9, 0, a)))
        l = 7.4 - abs(i - 3) * 0.6
        lock(m, mn, (0, 0.6, 0), (0, 0, 0), 1.8, l + 1.2, 1.2, line, up=True)
        lock(m, W.dk(mn), (0.5, 0.8, 0.6), (-0.3, 0, 0.18), 1.4, l * 0.8, 1.0, mn, up=True)
        lock(m, W.dk(mn), (-0.5, 1.0, -0.8), (0.28, 0, -0.15), 1.4, l * 0.62, 0.9, mn, up=True)
    head = neck.add(Part("head", (0, -6.0, -0.8), (-0.5, 0, 0)))
    hull(head, nt, 5.8, 5.2, 5.2, y=-0.6, z=-4.0)
    m = {"fur": nt, "dark": nd, "nose": dp, "socket": "socket", "lip": dp, "tooth": claw, "mouth": "ws_crack", "tongue": "ws_crack"}
    A.muzzle(head, m, -3.6, 5.6, 3.9, 2.6, 3.3, 2.4, -1.6, nose=1.0, tooth_n=5, fang_h=2.2)
    star(head, st, 0, -2.4, -4.4, 1.2)
    for s in (1, -1):
        A.eye(head, s, (1.75, -1.5, -4.0), 1.6, 0.95, ("socket", st), yaw=0.35, tilt=0.35, brow=nd, deep=0.7)
        lock(head, line, (s * 2.5, -1.7, -3.9), (-1.2, 0, s * 0.5), 0.5, 2.8, 0.4, up=True)                   # light trailing from the eye
        for i in range(3):
            lock(head, nt if i % 2 else nd, (s * 2.7, -1.2 + i * 1.0, -2.8 + 0.4 * i), (0.9, 0, s * -0.35), 1.4, 3.4 - i * 0.3, 0.8)
        star(head, st, s * 2.2, 0.6, -4.3, 0.35, 0.4)
    jaw = head.add(Part("jaw", (0, 1.5, -3.4), (0.22, 0, 0)))
    A.lower_jaw(jaw, m, 5.2, 3.2, 2.1, h=1.2, tooth_n=4, fang_h=1.8)
    for i in range(3):
        lock(jaw, nd, ((i - 1) * 0.7, 0.8, -3.2 + 0.4 * abs(i - 1)), (0.35, 0, 0), 0.8, 1.9, 0.5)
    for n, s in LR:
        q = head.add(Part(f"ear_{n}", (s * 1.9, -2.6, -0.4), (-0.25, 0, s * 0.25)))
        A.ear(q, s, nt, "ws_crack", 2.2, 4.6, 1.0, tip=nd)
        lock(q, mn, (0, -3.4, 0.2), (-0.3, 0, s * 0.1), 0.8, 2.6, 0.5, line, up=True)
    for name, s, z in (("fl", 1, -5.0), ("fr", -1, -5.0), ("bl", 1, 7.0), ("br", -1, 7.0)):
        fr = z < 0
        lg = root.add(Part(f"leg_{name}", (s * 3.1, 11.8, z)))
        w = 3.4 if fr else 3.9
        lg.box(nt, -w * 0.45, -3.6, -w * 0.62, w * 0.9, 5.0, w * (1.2 if fr else 1.4), s < 0)
        q = kid(lg, (0, 0.4, 0), (0.06 if fr else -0.12, 0, 0))
        A.limb(q, nt, 4.7, w * 0.85, w * 0.6, w * 1.05, w * 0.7, s)
        for i in range(3):
            lock(lg, nd if i % 2 else nt, (s * w * 0.42, -2.4 + i * 1.4, -1.0 + i * 0.7), (0.4, 0, s * -0.1), 1.6, 3.2, 0.7)
        star(lg, st, s * w * 0.2, -0.4, -w * 0.64, 0.5, 0.3)
        lo = lg.add(Part(f"leg_{name}_low", (0, 4.6, 0.4 if fr else 0.2), (-0.2 if fr else 0.45, 0, 0)))
        blob(lo, dp, 0, 0, 0.1, 1.25)
        A.limb(lo, dp, 6.4, 2.1, 1.5, 2.2, 1.6, s)
        lock(lo, mn, (0, 1.2, 0.9), (0.45, 0, 0), 1.0, 3.6, 0.6, line)                                         # burning feathering
        lock(lo, W.dk(mn), (0, 0.0, 0.9), (0.7, 0, 0), 0.9, 2.8, 0.6, mn)
        star(lo, st, 0, 1.6, -1.2, 0.7, 0.3)
        lo.box(line, -0.1, 2.2, -1.15, 0.2, 2.6, 0.3)
        ft = lo.add(Part(f"leg_{name}_foot", (0, 6.2 if fr else 6.8, 0), (0.2 if fr else -0.45, 0, 0)))
        A.paw(ft, s, 3.0, 3.6, nt, nd, claw, toes=4, h=1.5, cl=1.3)
        lock(ft, mn, (0, 0.2, 1.2), (1.3, 0, 0), 1.2, 2.2, 0.8, line)
    p, pv, rt = body, (0, -3.0, 9.2), (0.35, 0, 0)
    for i in range(5):
        t = p.add(Part(f"tail{i + 1}", pv, rt))
        w = 2.4 + (0.9 if i in (2, 3) else 0) - (i == 4) * 0.8
        A.bushy(t, nt if i < 2 else mn, w, 4.0, nd if i < 1 else mn if i < 3 else line, 6)
        star(t, st, 0, -w * 0.6, 2.0, 0.5, 0.5)
        p, pv, rt = t, (0, 0, 3.8), (-0.16, 0, 0)
    star(p, st, 0, 0, 5.0, 1.7, 0.6)
    return root


def aurelith():
    """A constellation that fell and refused to go out. Marble skin cracked along the star lines, a crown of points, six
    wings that are only the drawing of wings: gold bones with light strung between them. In the second half the cracks
    open and a ring of twelve signs lights up behind."""
    mb, md, gold, gd, dp, st, line, crk, cloth, cd, nt, pl, mn = "ws_marble", W.dk("ws_marble"), "ws_gold", W.dk("ws_gold"), "ws_deep", "ws_star", "ws_line", "ws_crack", "ws_cloth", W.dk("ws_cloth"), "ws_night", "ws_plate", "ws_mane"
    root = Part("root")
    body = root.add(Part("body", (0, 5, 0)))
    hull(body, mb, 9.2, 7.6, 5.4, y=-11.6, z=-2.7)
    body.box(mb, -3.0, -8.2, -2.1, 6.0, 5.4, 4.2)
    body.box(mb, -3.6, -3.4, -2.4, 7.2, 3.6, 4.8)
    for s in (1, -1):                                                         # carved body under a gold gorget, stars set in it
        q = kid(body, (s * 2.1, -12.2, -2.6), (0.12, s * -0.12, 0))
        q.box(gold, -2.0, -0.2, -0.9, 4.0, 2.8, 1.6, s < 0)
        q.box(gd, -1.6, 2.5, -0.8, 3.2, 0.5, 1.3, s < 0)
        q.box(gold, -1.2, 0.6, -1.2, 2.4, 1.4, 0.5, s < 0)
        for i in range(3):
            kid(body, (s * (0.4 + 0.1 * i), -8.8 + i * 1.7, -2.3), (0, 0, s * 0.35)).box(md, 0 if s > 0 else -2.2, -0.12, -0.1, 2.2, 0.25, 0.3)
            side_box(body, gold, s, 2.9 - 0.05 * i, -8.0 + i * 1.7, -1.2, 0.5, 0.4, 2.4)
        kid(body, (s * 3.0, -15.0, 0), (0, 0, s * 0.3)).box(mb, -2.2, -0.8, -2.2, 4.4, 1.8, 4.4, s < 0)
        q = kid(body, (s * 5.0, -15.6, 0), (0, 0, s * 0.25))                      # pauldrons like folded rays
        for i in range(5):
            r = kid(q, (0, 0, -2.0 + i * 1.0), (0.35 - i * 0.17, 0, s * (1.0 + 0.06 * (i % 2))))
            r.box(gold if i % 2 else gd, -0.6, -4.0 - (i == 2) * 1.0, -0.5, 1.2, 4.4 + (i == 2) * 1.0, 1.0)
            star(r, st, 0, -4.3 - (i == 2) * 1.0, 0, 0.6, 0.5)
        for i in range(2):
            side_box(body, gold, s, 0.6 + i * 1.5, -14.8, 2.4, 0.7, 11.0, 0.6)
    for i in range(12):
        a = i * math.pi / 6
        q = kid(body, (math.sin(a) * 2.6, -15.4, -math.cos(a) * 2.2), (0, -a, 0))
        q = kid(q, (0, 0, 0), (-0.45, 0, 0))
        q.box(gold if i % 2 else gd, -0.8, -0.4, -0.5, 1.6, 2.8 + (i % 2) * 0.6, 0.8)
        if i % 2:
            q.box(st, -0.3, 1.8, -0.75, 0.6, 0.6, 0.4)
    A.belt(body, gold, st, 7.8, 5.6, -2.0, 1.5)
    body.box(dp, -1.7, -11.9, -3.5, 3.4, 3.4, 0.6)
    ring(kid(body, (0, -10.2, -3.8)), gold, 1.9, 10, (1.2, 0.5, 0.5))
    star(body, st, 0, -10.2, -4.0, 2.4)
    for (x, y, l, r) in ((-3.4, -14.0, 3.6, 0.3), (-2.4, -8.0, 3.0, -0.5), (3.0, -12.8, 3.4, -0.25), (1.2, -7.6, 3.4, 0.4), (-0.8, -5.6, 3.0, -0.3), (2.4, -4.8, 2.4, 0.6)):
        q = kid(body, (x, y, -2.95), (0, 0, r))
        q.box(line, -0.18, 0, -0.15, 0.36, l, 0.4)
        kid(q, (0, l * 0.55, 0), (0, 0, 0.9 if r < 0 else -0.9)).box(line, -0.12, 0, -0.1, 0.24, l * 0.5, 0.35)
    ck = body.add(Part("f2_cracks", (0, 0, 0)))
    for i, (x, y, l, r) in enumerate(((-4.0, -14.2, 6.0, 0.15), (-3.0, -9.4, 4.4, -0.9), (3.4, -13.6, 6.4, 0.1), (-1.2, -8.0, 6.0, -0.15), (0.8, -5.6, 3.8, -1.1), (2.6, -8.4, 4.4, 0.4), (-2.4, -4.2, 3.4, -1.2))):
        q = kid(ck, (x, y, -3.3), (0, 0, r))
        q.box(crk, -0.35, 0, -0.35, 0.7, l * 0.55, 0.8)
        kid(q, (0, l * 0.5, 0), (0, 0, 0.35 * (-1) ** i)).box(crk, -0.25, 0, -0.3, 0.5, l * 0.5, 0.7)
        kid(q, (0, l * 0.3, 0), (0, 0, 0.9 * (-1) ** i)).box(crk, -0.2, 0, -0.25, 0.4, l * 0.4, 0.6)
    sk = body.add(Part("shell", (0, -0.6, 0)))                                       # gown of night in pleats, gold hems, stars sewn on
    prev = 3.0
    for i, r in enumerate((4.0, 5.0, 6.0, 6.9)):
        n = 12 + i * 2
        lean = math.atan2(r - prev, 4.0)
        for j in range(n):
            a = j * 2 * math.pi / n + (i % 2) * math.pi / n
            q = kid(sk, (math.sin(a) * prev, i * 4.0 - 0.3, -math.cos(a) * prev * 0.82), (0, -a, 0))
            q = kid(q, (0, 0, 0), (-lean, 0, 0))
            w = 2 * math.pi * r / n * 1.02
            m = (nt, dp) if i % 2 == 0 else (cloth, cd)
            q.box(m[j % 2], -w / 2, 0, -0.3 - 0.35 * (j % 2), w, 4.5, 0.8)
            q.box(gold, -w / 2, 4.0, -0.45 - 0.35 * (j % 2), w, 0.45, 1.0)
            if (j * 3 + i) % 5 == 0:
                star(q, st, 0, 2.2, -0.8, 0.5, 0.3)
        prev = r - 0.3
    sk.box(dp, -3.2, 0, -2.6, 6.4, 14.0, 5.2)
    for i in range(10):
        a = i * math.pi / 5
        h = sk.add(Part(f"hem{i}", (6.4 * math.cos(a), 15.6, 5.2 * math.sin(a)), (0.2 * math.sin(a), 0, -0.2 * math.cos(a))))
        q = kid(h, (0, 0, 0), (0, -a + math.pi / 2, 0))
        l = 3.0 + (i % 3) * 1.2
        for k in (-1, 0, 1):
            lock(q, cloth if k else nt, (k * 1.2, 0, 0.1 * k), (0, 0, -0.1 * k), 1.5, l * (0.85 if k else 1.1), 0.6, mn)
        if i % 2 == 0:
            q.box(line, -0.08, l * 0.9, -0.08, 0.16, 1.6, 0.16)
            star(q, st, 0, l * 0.9 + 1.8, 0, 0.9, 0.6)
    neck = body.add(Part("neck", (0, -15.8, 0)))
    drum(neck, mb, 1.3, -2.8, 3.2)
    for y in (-1.9, -1.1, -0.3):
        drum(neck, gold, 1.6 + (y + 1.9) * 0.12, y, 0.45)
    head = neck.add(Part("head", (0, -2.6, 0)))
    head.box(mb, -2.7, -7.0, -2.7, 5.4, 3.4, 5.4)
    head.box(mb, -2.5, -4.0, -2.8, 5.0, 1.8, 4.8)
    head.box(mb, -1.9, -2.4, -2.8, 3.8, 1.2, 3.2)
    head.box(mb, -1.1, -1.4, -2.9, 2.2, 0.9, 1.8)
    for i in range(3):                                                        # a blindfold of gold with one star on it, knotted behind
        kid(head, (0, -6.0 + i * 0.8, 0), (0.0, 0, 0.03 * (i - 1))).box(gold if i % 2 else gd, -2.85 - 0.06 * i, -0.42, -3.2, 5.7 + 0.12 * i, 0.86, 6.0)
    for s in (1, -1):
        kid(head, (s * 1.4, -5.2, -3.3), (0, s * -0.1, 0)).box(gold, -1.0, -0.6, -0.25, 2.0, 1.2, 0.5)
        kid(head, (s * 1.3, -4.9, -3.6), (0, 0, s * 0.15)).box(line, -0.8, -0.14, -0.1, 1.6, 0.28, 0.3)            # shut eyes shining through
        lock(head, gold, (s * 0.6, -5.4, 2.8), (0.25, 0, s * -0.2), 0.9, 6.4, 0.3)
        for i in range(2):                                                    # tears of light
            kid(head, (s * (1.2 + 0.7 * i), -4.2, -2.95), (0.02, 0, s * 0.04)).box(line, -0.15, 0, -0.1, 0.3, 2.8 - i * 0.9, 0.3)
        kid(head, (s * 1.8, -3.2, -2.7), (0.1, s * -0.2, 0)).box(mb, -0.7, -0.5, -0.4, 1.4, 1.0, 0.7)
        side_box(head, mb, s, 2.6, -4.8, -0.6, 0.6, 1.8, 1.1)
        ring(kid(head, (s * 3.0, -2.4, -0.1), (0, math.pi / 2, 0)), gold, 0.8, 8, (0.6, 0.3, 0.3))
        A.shard(head, st, (s * 3.0, -1.4, -0.1), (math.pi, 0, 0), 0.5, 1.4)
        for i in range(3):
            lock(head, mn if i % 2 else W.dk(mn), (s * 2.6, -6.4, -1.0 + i * 1.3), (0.08, 0, s * -0.12), 1.1, 9.0 + i, 0.9, line)
    star(head, st, 0, -5.1, -3.8, 1.5)
    kid(head, (0, -4.4, -2.8), (-0.15, 0, 0)).box(mb, -0.36, 0, -0.55, 0.72, 1.7, 0.9)
    head.box(crk, -0.75, -2.05, -3.05, 1.5, 0.26, 0.4)
    head.box(md, -0.5, -1.75, -3.05, 1.0, 0.3, 0.4)
    hair = head.add(Part("hair", (0, -6.0, 2.6), (0.18, 0, 0)))
    for i in range(9):
        x = (i - 4) * 0.72
        q = kid(hair, (x, 0, 0.25 * (i % 2)), (0.02 * (i % 3), 0, -x * 0.03))
        l = 15.0 - abs(i - 4) * 1.3
        q.box(mn if i % 2 else W.dk(mn), -0.6, 0, -0.45, 1.2, l * 0.5, 0.9)
        q = kid(q, (0, l * 0.48, 0), (0.14 * (-1) ** i, 0, 0))
        lock(q, mn if i % 2 else W.dk(mn), (0, 0, 0), (0, 0, 0), 1.1, l * 0.55, 0.8, line)
        if i % 3 == 1:
            star(q, st, 0, 1.0, 0.7, 0.5, 0.3)
    cr = head.add(Part("mane", (0, -7.0, 0)))
    drum(cr, gold, 3.2, -1.2, 1.3)
    drum(cr, gd, 3.35, -0.5, 0.4)
    for i in range(7):
        a = (i - 3) * 0.42
        c = cr.add(Part(f"ray{i}", (math.sin(a) * 3.0, -0.8, -math.cos(a) * 1.6 + 0.6), (0.0, 0, a)))
        ln = 7.4 - abs(i - 3) * 1.2
        c.box(gold, -0.65, -ln * 0.45, -0.5, 1.3, ln * 0.5, 1.0)
        c.box(gold, -0.4, -ln, -0.35, 0.8, ln * 0.6, 0.7)
        c.box(line, -0.14, -ln * 0.8, -0.62, 0.28, ln * 0.6, 0.3)
        star(c, st, 0, -ln - 1.0, 0, 1.4 if i == 3 else 1.0, 0.6)
        if i < 6:
            kid(c, (0.4, -1.2, 0), (0, 0, 0.75)).box(gd, -0.2, -2.0, -0.2, 0.4, 2.2, 0.4)
    ringp = body.add(Part("f2_ring", (0, -12.0, 5.4)))                                # twelve signs
    for i in range(12):
        r = ringp.add(Part(f"f2_sign{i}", (0, 0, 0), (0, 0, i * math.pi / 6)))
        for k in (-1, 0, 1):
            kid(r, (0, 0, 0), (0, 0, k * 0.175)).box(line, -1.55, -17.3, -0.2, 3.1, 0.45, 0.4)
        ring(kid(r, (0, -17.0, -0.1)), line, 2.3, 10, (1.3, 0.3, 0.3))
        star(r, st, 0, -17.0, -0.2, 1.8 if i % 3 == 0 else 1.2, 0.5)
        for k in range(3):                                                    # each sign a different small figure of stars
            a = (i * 1.7 + k * 2.1)
            star(r, st, math.sin(a) * 1.4, -17.0 + math.cos(a) * 1.4, -0.4, 0.35, 0.3)
        r.box(line, -0.12, -14.6, -0.15, 0.24, 3.2, 0.3)
        star(r, st, 0, -11.4, 0, 0.5, 0.3)
    halo = body.add(Part("halo", (0, -18.6, 4.0)))
    for i in range(12):
        r = halo.add(Part(f"halo{i}", (0, 0, 0), (0, 0, i * math.pi / 6)))
        r.box(gold, -2.25, -8.5, -0.4, 4.5, 0.8, 0.8)
        r.box(gd, -1.9, -7.3, -0.3, 3.8, 0.4, 0.6)
        r.box(gold, -0.2, -8.0, -0.25, 0.4, 1.0, 0.5)
        if i % 2 == 0:
            A.shard(r, gold, (0, -8.2, 0), (0, 0, 0), 0.9, 2.2)
            star(r, st, 0, -11.0, 0, 0.8, 0.4)
        else:
            star(r, st, 0, -8.1, -0.5, 0.5, 0.3)
    for n, s in LR:                                                            # wings: bones and strung light
        for tag, y, up, out, ln in (("", -13.6, 0.6, 0.35, 24), ("2", -9.6, -0.1, 0.4, 19)):
            w = body.add(Part(f"wing_{n}{tag}", (s * 2.6, y, 3.0), (0, s * -out, s * -up)))
            for k, (x0, l, t) in enumerate(((0, 0.36, 1.9), (0.34, 0.34, 1.5), (0.66, 0.34, 1.1))):
                side_box(w, gold, s, ln * x0, -t / 2, -t * 0.42, ln * l + 0.2, t, t * 0.84)
                side_box(w, gd, s, ln * (x0 + 0.06), -t * 0.62, -t * 0.3, ln * l * 0.7, t * 0.3, t * 0.6)
                blob(kid(w, (s * ln * x0, 0, 0)), gold, 0, 0, 0, t * 0.75)
            star(w, st, s * ln, 0, 0, 1.9, 0.6)
            last = None
            for k in range(5):
                x = ln * (0.25 + 0.19 * k)
                fl = (9 + k * 3.4) if tag == "" else (7 + k * 2.3)
                f = w.add(Part(f"wing_{n}{tag}_f{k}", (s * x, 0.4, 0.2), (0, 0, s * (0.30 - 0.13 * k))))
                f.box(gold, -0.5, -0.4, -0.4, 1.0, 1.4, 0.8)
                f.box(pl, -0.32, 0.6, -0.25, 0.64, fl * 0.5, 0.5)
                f.box(pl, -0.22, fl * 0.5, -0.2, 0.44, fl * 0.5, 0.4)
                f.box(line, -0.1, 0.6, -0.4, 0.2, fl - 0.8, 0.8)
                for v in range(5):                                            # barbs: a feather drawn in light
                    b = kid(f, (0, fl * (0.14 + 0.16 * v), 0), (0, 0, 0))
                    for sg in (1, -1):
                        kid(b, (0, 0, 0), (0, 0, sg * -0.5)).box(pl if v % 2 else line, -0.45, 0, -0.12, 0.9, fl * (0.21 - 0.018 * v), 0.24)
                star(f, st, 0, fl + 0.3, 0, 0.9, 0.5)
                if k:
                    f.box(line, -2.6 if s > 0 else 0.0, fl * 0.42, -0.06, 2.6, 0.12, 0.12)
        a = body.add(Part(f"arm_{n}", (s * 5.6, -14.4, -0.2), (-0.45 if s < 0 else -0.7, 0, s * -0.22)))
        blob(a, gold, 0, -0.2, 0, 2.0)
        A.limb(a, mb, 6.4, 2.7, 2.2, s=s, y=0.8)
        for y in (2.2, 4.0):
            a.box(gold if y < 3 else line, -1.5, y, -1.5, 3.0, 0.5, 3.0, s < 0)
        kid(a, (s * 0.6, 4.6, -1.3), (0, 0, 0.4)).box(line, -0.12, 0, -0.1, 0.24, 2.2, 0.3)
        A.cuff(a, s, gold, gd, 6.8, 4.6, 3.0, 3.1)
        star(a, st, 0, 8.8, -1.8, 0.9, 0.3)
        A.shard(a, gold, (s * 1.3, 8.0, 0.4), (0.1, 0, s * 0.35), 1.0, 3.0)
        if s > 0:
            A.hand(kid(a, (0, 11.4, 0)), s, 2.4, mb, gold, fingers=4, fl=2.6, palm=1.7, curl=0.25, claw=0.8)
            pm = a.add(Part("palm", (0, 16.8, -1.4), (0.7, 0, 0)))
            star(pm, st, 0, 0, 0, 2.2, 1.0)
            star(kid(pm, (0, 0, 0), (0, math.pi / 2, 0)), st, 0, 0, 0, 1.6, 0.8)
            ring(pm, line, 2.6, 12, (1.0, 0.25, 0.25))
        else:
            A.fist(kid(a, (0, 11.4, 0)), s, 2.6, mb, md, h=2.4)
            h = a.add(Part("hand_r", (0, 12.8, -0.6), (1.2, 0, 0)))                    # the lance
            for i in range(8):
                w = 1.0 if i % 2 else 1.25
                h.box(gold if i % 2 else gd, -w / 2, -20.0 + i * 4.0, -w / 2, w, 4.1, w)
                if i % 2:
                    drum(h, gold, 0.95, -20.0 + i * 4.0, 0.5)
            for i in range(10):                                               # a ribbon of light wound round it
                an = i * 0.9
                kid(h, (math.sin(an) * 0.8, -17.0 + i * 1.3, math.cos(an) * 0.8), (0, an, 0.8)).box(line, -0.8, -0.15, -0.12, 1.6, 0.3, 0.3)
            for y, l, w in ((-24.4, 4.4, 3.4), (-27.4, 3.2, 2.7), (-29.8, 2.6, 1.9), (-31.8, 2.2, 1.1)):
                h.box(pl, -w / 2, y, -0.4, w, l, 0.8)
                h.box(gold, -0.35, y, -0.6, 0.7, l, 1.2)
            for sg in (1, -1):
                q = kid(h, (sg * 1.2, -21.0, 0), (0, 0, sg * 0.6))
                q.box(gold, -0.5, -3.4, -0.4, 1.0, 3.6, 0.8)
                A.shard(q, pl, (0, -3.2, 0), (0, 0, sg * -0.5), 0.8, 2.2)
            h.box(st, -0.4, -34.0, -0.3, 0.8, 2.4, 0.6)
            star(h, st, 0, -20.4, 0, 3.4, 1.4)
            blob(h, gold, 0, 12.6, 0, 1.2)
            A.shard(h, st, (0, 13.4, 0), (math.pi, 0, 0), 0.9, 2.0)
    for i in range(4):
        a = i * math.pi / 2
        o = body.add(Part(f"orb{i + 1}", (14 * math.cos(a), -4 - (i % 2) * 7, 14 * math.sin(a))))
        star(o, st, 0, 0, 0, 1.8, 1.0)
        star(kid(o, (0, 0, 0), (0, math.pi / 2, 0)), st, 0, 0, 0, 1.4, 0.8)
        ring(kid(o, (0, 0, 0), (0.5, 0.4, 0)), line, 2.4, 10, (1.2, 0.25, 0.25))
    return root


MOBS = [
    ("strapling", strapling, (64, 64), False, 8, 6),
    ("cablegnaw", cablegnaw, (128, 64), False, 9, 8),
    ("halvorn", halvorn, (128, 128), False, 5.5, 0),
    ("slagling", slagling, (64, 64), False, 13, 18),
    ("spoilheap", spoilheap, (128, 128), False, 7, 6),
    ("brondt", brondt, (128, 128), False, 5, 0),
    ("namebearer", namebearer, (128, 64), False, 8, 6),
    ("cudgelkin", cudgelkin, (128, 64), False, 8, 8),
    ("haesol", haesol, (128, 128), False, 5, 0),
    ("starhusk", starhusk, (128, 64), False, 6.5, 0),
    ("voidhound", voidhound, (128, 64), False, 8, 10),
    ("aurelith", aurelith, (128, 128), False, 4.5, -4),
]
