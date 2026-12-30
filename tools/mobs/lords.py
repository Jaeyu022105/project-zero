"""The lords of the wild (DESIGN-DOCUMENT §22d, §22j): one ruler for each great biome, each in a lair of its own.

Not run on its own: tools/mobs/wave.py imports this and appends MOBS to its own list. The models land in WaveLayers.java
and are animated by WaveModel. Parts with a meaning of their own here:
  wing_l, wing_l_b, wing_l_c   a wing of three bones, modelled spread; client/lords/LordPose folds it on the ground
  fan1..fan9 (_b, _c), lamp1..lamp9   the Ninelamp's tails and the light at the end of each
"""
from __future__ import annotations

import math

import wave as W
from mobmodel import Part
import anatomy as A
from anatomy import kid, sb, lock

W.MATS.update({
    # Dawnantler: bark-brown stag going pale to the throat, antlers of living wood with the first light in them
    "da_fur": ((132, 92, 62), (172, 126, 88), (84, 56, 38), "fur", False),
    "da_pale": ((226, 206, 172), (246, 232, 206), (180, 154, 120), "fur", False),
    "da_wood": ((116, 92, 66), (158, 130, 96), (74, 56, 38), "bark", False),
    "da_moss": ((92, 128, 62), (130, 166, 88), (56, 84, 40), "moss", False),
    "da_dawn": ((255, 190, 110), (255, 236, 190), (232, 128, 74), "flame", True),
    "da_leaf": ((226, 138, 66), (250, 186, 104), (170, 86, 40), "leaf", False),
    "da_hoof": ((60, 48, 40), (96, 80, 66), (34, 26, 22), "smooth", False),
    "da_eye": ((250, 190, 80), (255, 240, 180), (190, 110, 30), "eye", True),
    "da_ruin": ((206, 204, 190), (232, 232, 222), (152, 150, 138), "rock", False),
    # Goldhide: hide like beaten gold, a mane from bronze to black
    "gh_hide": ((206, 158, 66), (244, 206, 112), (146, 102, 36), "metal", False),
    "gh_fur": ((190, 144, 74), (222, 180, 108), (134, 96, 44), "fur", False),
    "gh_pale": ((230, 208, 160), (246, 230, 194), (184, 156, 108), "fur", False),
    "gh_mane": ((104, 60, 30), (152, 96, 48), (58, 32, 18), "fur", False),
    "gh_black": ((44, 32, 28), (76, 58, 48), (24, 16, 14), "fur", False),
    "gh_claw": ((40, 34, 30), (78, 68, 58), (20, 16, 14), "smooth", False),
    "gh_eye": ((255, 206, 70), (255, 246, 190), (200, 130, 20), "eye", True),
    # Needlequeen: the grey of the stone needles with old rust in the fur
    "nq_fur": ((126, 112, 108), (164, 150, 144), (82, 70, 68), "fur", False),
    "nq_rust": ((150, 66, 44), (192, 100, 70), (96, 36, 26), "fur", False),
    "nq_pale": ((206, 196, 184), (230, 222, 212), (158, 146, 134), "fur", False),
    "nq_shell": ((64, 44, 50), (102, 74, 80), (36, 22, 28), "shell", False),
    "nq_needle": ((222, 216, 206), (248, 246, 240), (164, 156, 146), "bone", False),
    "nq_venom": ((186, 236, 92), (236, 255, 176), (120, 176, 40), "flame", True),
    "nq_eye": ((196, 244, 96), (240, 255, 190), (126, 180, 40), "eye", True),
    # Ninelamp: cream fur, lacquer-red points, paper lamps
    "nl_fur": ((238, 222, 192), (254, 246, 228), (196, 172, 138), "fur", False),
    "nl_red": ((186, 54, 40), (224, 96, 72), (124, 28, 26), "fur", False),
    "nl_mark": ((216, 60, 44), (246, 120, 90), (160, 34, 30), "ink", False),
    "nl_wood": ((96, 40, 34), (140, 66, 52), (58, 22, 20), "plank", False),
    "nl_paper": ((255, 206, 124), (255, 242, 200), (240, 150, 70), "paper", True),
    "nl_ash": ((112, 104, 98), (146, 138, 130), (74, 68, 64), "paper", False),
    "nl_gold": ((222, 176, 84), (250, 222, 140), (160, 116, 40), "metal", False),
    "nl_fire": ((110, 190, 255), (214, 244, 255), (50, 120, 230), "flame", True),
    "nl_eye": ((120, 200, 255), (226, 248, 255), (50, 130, 220), "eye", True),
    # Stormroc: thunderhead feathers, lightning between them
    "sr_feather": ((58, 66, 88), (92, 104, 132), (32, 38, 54), "feather", False),
    "sr_dark": ((36, 40, 56), (62, 68, 90), (20, 22, 34), "feather", False),
    "sr_pale": ((190, 198, 212), (226, 232, 242), (138, 146, 164), "feather", False),
    "sr_bolt": ((255, 226, 110), (255, 252, 214), (240, 170, 40), "flame", True),
    "sr_beak": ((196, 156, 66), (236, 202, 112), (136, 100, 34), "smooth", False),
    "sr_leg": ((92, 92, 100), (130, 130, 140), (58, 58, 66), "scale", False),
    "sr_claw": ((26, 26, 32), (66, 66, 78), (12, 12, 16), "smooth", False),
    "sr_eye": ((255, 236, 130), (255, 255, 226), (240, 180, 50), "eye", True),
    # The Rime Jarl: skin of a drowned man, ice for hair, wolfskins, iron that has not been warm for an age
    "rj_skin": ((116, 142, 164), (156, 182, 202), (76, 98, 122), "skin", False),
    "rj_ice": ((156, 208, 236), (226, 246, 255), (96, 156, 200), "crystal", False),
    "rj_core": ((90, 206, 255), (214, 248, 255), (40, 140, 220), "flame", True),
    "rj_iron": ((70, 78, 90), (116, 126, 142), (38, 44, 54), "metal", False),
    "rj_gold": ((176, 148, 84), (216, 192, 126), (118, 94, 46), "metal", False),
    "rj_fur": ((188, 192, 196), (224, 228, 232), (134, 138, 146), "fur", False),
    "rj_hide": ((84, 74, 70), (118, 106, 98), (52, 44, 42), "leather", False),
    "rj_cloth": ((50, 66, 96), (78, 98, 132), (28, 38, 60), "cloth", False),
    "rj_eye": ((150, 236, 255), (240, 255, 255), (60, 170, 230), "eye", True),
    # Vyre: a broken sky's violet over slate, venom green in the throat
    "vy_scale": ((78, 58, 104), (118, 92, 150), (44, 30, 64), "scale", False),
    "vy_dark": ((44, 34, 62), (74, 58, 98), (24, 18, 38), "scale", False),
    "vy_belly": ((186, 168, 190), (220, 206, 224), (134, 114, 142), "bands", False),
    "vy_skin": ((132, 76, 134), (178, 118, 176), (84, 42, 90), "wing", False),
    "vy_horn": ((210, 200, 182), (240, 234, 220), (150, 138, 120), "smooth", False),
    "vy_claw": ((30, 26, 34), (72, 64, 80), (14, 12, 18), "smooth", False),
    "vy_venom": ((150, 230, 90), (224, 255, 170), (84, 164, 44), "flame", True),
    "vy_eye": ((180, 250, 110), (240, 255, 200), (100, 180, 50), "eye", True),
})


def dk(m):
    return W.dk(m)


def branch(parent, s, mat, at, rot, segs, name=None, tip=None, knots=None):
    """A crooked branch, horn or feeler standing up from ``at``: segs are (length, width, bend x, bend z) of each piece.
    Returns every piece, so that smaller ones can grow out of it."""
    out, p, pv, r = [], parent, (s * at[0], at[1], at[2]), (rot[0], s * rot[1], s * rot[2])
    for i, (l, w, bx, bz) in enumerate(segs):
        q = Part(name, tuple(pv), tuple(r)) if i == 0 and name else Part("?", tuple(pv), tuple(r) if i == 0 else (bx, 0, s * bz))
        p.add(q)
        last = i == len(segs) - 1
        q.box(tip if last and tip else mat, -w / 2, -l, -w / 2, w, l + 0.3, w, s < 0)
        if knots and not last:
            q.box(knots, -w * 0.62, -l * 0.55, -w * 0.62, w * 1.24, w * 0.5, w * 1.24, s < 0)
        out.append(q)
        p, pv = q, (0, -l + 0.15, 0)
    return out


# ================================================================= DAWNANTLER

def dawnantler():
    """An elder stag as old as the wood it walks in. Its antlers are living branches; at their ends hang leaves the colour
    of morning, and pieces of the fallen elven glade have grown into them. Form 2: the dawn breaks out along the beams."""
    fur, dark, pale, wood = "da_fur", dk("da_fur"), "da_pale", "da_wood"
    root, body = W.beast(9.6, 11, 25, 13.4, 3.1, fur, dark, pale, "da_hoof", "hoof", coat=(3, 7, 3.6), thigh=1.25, deep=1.2)
    for s in (1, -1):                                                         # shoulder and haunch
        q = kid(body, (s * 4.0, -10.2, -8.4), (0.22, 0, s * -0.08))
        q.box(fur, -1.2, 0, -3.0, 2.6, 8.8, 6.0, s < 0)
        q = kid(body, (s * 3.9, -10.4, 7.8), (-0.28, 0, s * -0.06))
        q.box(fur, -1.2, 0, -3.2, 2.6, 9.0, 6.6, s < 0)
        for i in range(8):                                                    # moss and dawn-light mushrooms along the flanks
            lock(body, "da_moss", (s * (3.6 + (i % 2) * 0.7), -11.2 + (i % 3) * 0.3, -8 + i * 2.3), (0.15, 0, s * -0.12), 1.8, 3.2 + (i * 5 % 4), 0.5)
        for i in range(3):
            c = kid(body, (s * 2.6, -11.3, -5 + i * 4.6), (0, 0, s * 0.3))
            c.box(pale, -0.3, -1.2, -0.3, 0.6, 1.4, 0.6)
            c.box("da_dawn", -0.8, -1.7, -0.8, 1.6, 0.7, 1.6)
    A.ridge(body, "da_moss", -11, (-9, 8, 9), 1.9, 2.6, 1.5, lean=-1.1, fan=0.35, cols=2)
    neck = body.add(Part("neck", (0, -8.4, -10.6), (0.42, 0, 0)))
    neck.box(fur, -2.9, -5.4, -3.2, 5.8, 8.0, 6.6)
    neck.box(fur, -2.4, -11.4, -2.6, 4.8, 6.6, 5.2)
    for r in range(4):                                                        # the long pale ruff of an old stag
        for i in range(9):
            a = math.pi + (i - 4) * 0.42
            lock(neck, pale if (i + r) % 3 else dark, (math.sin(a) * (2.3 + r * 0.25), -9.4 + r * 2.7, math.cos(a) * (2.5 + r * 0.25)),
                 (math.cos(a) * 0.45 - 0.1, 0, -math.sin(a) * 0.3), 2.1, 4.6 + r * 0.9 + (4 - abs(i - 4)) * 0.35, 0.9)
    A.ridge(neck, "da_moss", 0, (3.2, 3.2, 1), 0.1)
    for i in range(6):
        lock(neck, dark if i % 2 else fur, (0, -10.6 + i * 1.9, 2.6), (0.8, 0, 0.15 * (-1) ** i), 2.0, 3.4, 0.9)
    head = neck.add(Part("head", (0, -11.4, 0), (-0.36, 0, 0)))
    head.box(fur, -2.5, -4.4, -3.4, 5.0, 5.2, 5.6)
    head.box(fur, -2.0, -5.0, -2.8, 4.0, 1.0, 4.4)
    head.box(pale, -2.1, -0.4, -3.2, 4.2, 1.5, 4.0)
    A.muzzle(head, W.face(fur, dark, nose="da_hoof", tooth="tooth"), -3.0, 6.0, 4.0, 2.8, 3.7, 2.7, -3.0, nose=1.0, steps=3, tooth_n=0, fang_h=0, snarl=1)
    head.box(pale, -1.3, -0.9, -9.2, 2.6, 0.8, 2.6)
    jaw = head.add(Part("jaw", (0, 0.4, -3.0)))
    A.lower_jaw(jaw, W.face(pale, dark), 5.4, 3.2, 2.2, h=1.3, tooth_n=0, fang_h=0)
    A.beard(jaw, pale, (0, 1.2, -3.4), 5, 6.5, 0.9, 1.1, 0.8, 0.12, tip="da_moss")
    for side, s in (("l", 1), ("r", -1)):
        A.eye(head, s, (1.9, -2.7, -3.4), 1.3, 1.0, ("socket", "da_eye"), yaw=0.62, tilt=0.08, brow=dark)
        e = head.add(Part(f"ear_{side}", (s * 2.3, -3.8, 0.6), (0.1, 0, s * 1.05)))
        A.ear(e, s, fur, "pink", 1.9, 4.2, 0.9, tip=dark, tuft=pale)
        lock(head, "da_moss", (s * 1.4, -4.8, -1.2), (0.4, 0, s * -0.5), 1.4, 2.6, 0.6)
        ant = branch(head, s, wood, (1.3, -4.6, -0.6), (-0.45, 0, 0.62),       # main beam: out, back, then up and in
                     [(4.2, 2.0, 0, 0), (4.6, 1.8, 0.05, 0.30), (4.8, 1.6, 0.22, -0.10), (4.8, 1.4, 0.24, -0.42), (4.6, 1.2, 0.14, -0.40), (3.6, 0.8, 0.05, -0.2)],
                     name=f"antler_{side}", knots="da_moss")
        tines = [(0, (0, -1.6, -0.6), (1.15, 0, -0.2), [(3.0, 1.1, 0, 0), (3.4, 0.9, -0.5, 0), (2.4, 0.5, -0.5, 0)]),
                 (1, (0, -2.4, -0.5), (0.95, 0, 0.1), [(3.2, 1.1, 0, 0), (3.2, 0.8, -0.45, 0.1), (2.6, 0.5, -0.4, 0)]),
                 (2, (0.4, -2.0, 0), (0.25, 0, 0.75), [(3.0, 1.1, 0, 0), (3.0, 0.8, -0.1, -0.4), (2.6, 0.5, 0, -0.35)]),
                 (3, (0.3, -2.2, -0.2), (0.5, 0, 0.7), [(3.0, 1.0, 0, 0), (2.8, 0.7, -0.2, -0.4), (2.2, 0.45, 0, -0.3)]),
                 (3, (-0.2, -3.6, 0.3), (-0.6, 0, 0.35), [(2.8, 0.9, 0, 0), (2.4, 0.6, 0.3, -0.2)]),
                 (4, (0.3, -2.4, 0), (0.1, 0, 0.75), [(2.8, 0.8, 0, 0), (2.4, 0.5, 0, -0.4)])]
        for k, (on, at, rot, segs) in enumerate(tines):
            t = branch(ant[on], s, wood, at, rot, segs, tip="da_wood")[-1]
            l = segs[-1][0]
            for j in range(3):                                                # leaves at each tip
                a = j * 2.1 + k
                lock(t, "da_leaf" if (j + k) % 3 else "da_dawn", (0, -l * 0.7, 0), (math.cos(a) * 0.9, a, math.sin(a) * 0.9), 1.3, 2.0, 0.3)
        end = ant[-1]
        for j in range(5):
            a = j * 1.26
            lock(end, "da_leaf" if j % 2 else "da_dawn", (0, -3.0 + (j % 2) * 0.8, 0), (math.cos(a) * 1.1, 0, math.sin(a) * 1.1), 1.4, 2.4, 0.3)
        ring = kid(ant[2], (0, -2.6, 0), (0.2, 0, s * 0.3))                      # a broken window ring from the glade, grown in
        for j in range(7):
            a = j * math.pi / 4
            q = kid(ring, (0, 0, 0), (a, 0, 0))
            q.box("da_ruin", -0.5, -2.7, -1.1, 1.0, 0.9, 2.2)
        c = ant[3].add(Part(f"chain{1 if s > 0 else 2}", (s * 0.6, -1.0, 0), (0, 0, s * 0.3)))    # a bell of carved stone on a vine
        c.box("da_moss", -0.18, 0, -0.18, 0.36, 3.6, 0.36)
        c.box("da_ruin", -0.8, 3.4, -0.8, 1.6, 1.8, 1.6)
        c.box("da_dawn", -0.4, 5.0, -0.4, 0.8, 0.7, 0.8)
        for i, p in enumerate(ant[:5]):                                       # form 2: light in the cracks of the wood
            f = p.add(Part(f"f2_dawn_{side}{i}", (0, 0, 0)))
            l = -min(b.y for b in p.boxes)
            f.box("da_dawn", -0.2, -l * 0.95, -1.12, 0.4, l * 0.8, 0.3)
            f.box("da_dawn", (0.86 if s > 0 else -1.16), -l * 0.8, -0.2, 0.3, l * 0.6, 0.4)
            for j in range(2):
                lock(f, "da_dawn", (0, -l * (0.3 + 0.4 * j), 0), (0.9 * (-1) ** j, 0, s * 0.8), 1.0, 2.6, 0.3, up=True)
    W.fur_tail(body, fur, pale, 2, 2.6, 2.4, (0, -9.4, 12), (1.0, 0.2), tip=pale, n=6)
    for name, s in (("leg_fl", 1), ("leg_fr", -1), ("leg_bl", 1), ("leg_br", -1)):   # pale stockings and vines round the shins
        leg = next(c for c in root.children if c.name == name)
        low = leg.children[-1]
        while low.children and low.children[-1].boxes and low.children[-1].children:
            low = low.children[-1]
        for i in range(5):
            a = i * 1.26
            lock(low, pale if i % 2 else "da_moss", (math.sin(a) * 1.0, 0.2, math.cos(a) * 1.0), (math.cos(a) * 0.18, 0, -math.sin(a) * 0.18), 1.4, 3.2, 0.5)
    return root


# ================================================================= GOLDHIDE

def goldhide():
    """A lion whose hide has gone hard and bright as beaten gold: blades skid on it. Broken spear heads still stand in the
    plates on its back. Form 2: the mane stands up and glows at the roots."""
    fur, dark, mn, bk, au = "gh_fur", dk("gh_fur"), "gh_mane", "gh_black", "gh_hide"
    root, body = W.beast(12.4, 12.6, 27, 11.4, 4.6, fur, dark, "gh_pale", fur, "paw", claw="gh_claw", thigh=1.15, deep=1.4, toes=4)
    adk = dk(au)
    for s in (1, -1):
        q = kid(body, (s * 5.4, -11.4, -8.6), (0.25, 0, s * -0.08))
        q.box(fur, -1.5, 0, -3.6, 3.0, 10.4, 7.2, s < 0)
        q = kid(body, (s * 5.2, -11.6, 8.8), (-0.3, 0, s * -0.06))
        q.box(fur, -1.5, 0, -3.8, 3.0, 10.2, 7.8, s < 0)
        for r in range(4):                                                    # overlapping gold plates over shoulder, flank and haunch
            for i in range(8):
                z = -10.5 + i * 2.8 + (r % 2) * 1.3
                far = 6.9 if (z < -5.2 or z > 5.6) else 6.15
                p = kid(body, (s * (far - r * 0.05), -11.4 + r * 2.35, z), (0.12, 0, s * (-0.42 + r * 0.14)))
                p.box(au if (i + r) % 3 else adk, -0.4, 0, -1.7, 0.8, 3.0, 3.4, s < 0)
                p.box(au, -0.28, 2.6, -1.1, 0.7, 0.9, 2.2, s < 0)
        for i in range(6):
            lock(body, dark, (s * 3.6, -0.4, -8 + i * 2.8), (0.35, 0, s * -0.06), 1.8, 2.6 + (i % 3) * 0.8, 0.9)
    A.scutes(body, au, -12.5, (-4, 12, 8), 4.4, 0.9, rows=2, lean=-0.2, edge=adk)
    for x, z, rx, rz in ((2.4, -1.0, 0.3, 0.5), (-2.8, 4.4, -0.35, -0.4), (1.2, 8.8, -0.5, 0.2)):      # spear heads and an arrow nobody pulled out
        q = kid(body, (x, -12.6, z), (rx, 0.4, rz))
        q.box("grain" if "grain" in W.MATS else "horn", -0.25, -4.2, -0.25, 0.5, 4.4, 0.5)
        q.box("rust_iron", -0.6, -1.1, -0.22, 1.2, 1.4, 0.44)
        q.box("rope", -0.4, -1.8, -0.4, 0.8, 0.7, 0.8)
    mane = body.add(Part("mane", (0, -11, -12)))
    mane.box(mn, -6.2, -3.6, -1.6, 12.4, 13.2, 7.0)
    for r in range(4):
        n = 15
        for i in range(n):
            a = i * 2 * math.pi / n + (r % 2) * 0.21
            c, sn = math.cos(a), math.sin(a)
            up = c > 0.2
            lock(mane, (mn, bk, bk)[(i + r) % 3] if r > 1 else (mn if (i + r) % 2 else "gh_fur"), (sn * 6.2, 2.6 - c * 6.4, -2.6 + r * 2.5),
                 (0.9 if up else 0.35, 0, -sn * (0.95 if up else 0.3)), 3.0, 6.6 + (c < -0.3) * 3.2 - r * 0.3, 1.5, tip=bk)
    glow = mane.add(Part("f2_mane", (0, 2.6, -2.0)))                          # form 2: a wreath of standing locks, hot at the root
    for i in range(14):
        a = -2.5 + i * 5.0 / 13
        q = lock(glow, "gh_eye", (math.sin(a) * 5.6, -math.cos(a) * 5.8, 0.4), (-0.35, 0, a), 1.2, 6.0, 0.8, up=True)
        lock(glow, "gh_fur" if i % 2 else mn, (math.sin(a) * 5.6, -math.cos(a) * 5.8, 1.4), (-0.45, 0, a), 3.0, 9.4 + (i % 2) * 1.4, 1.3, tip=bk, up=True)
        del q
    neck = body.add(Part("neck", (0, -8.6, -14), (0.2, 0, 0)))
    neck.box(mn, -4.2, -5.8, -3.8, 8.4, 9.0, 6.4)
    for r in range(2):
        for i in range(13):
            a = i * 2 * math.pi / 13
            c, sn = math.cos(a), math.sin(a)
            lock(neck, "gh_fur" if (i + r) % 2 else mn, (sn * 4.2, -2.2 - c * 4.4, -3.4 + r * 2.2), (0.9 if c > 0.3 else 0.35, 0, -sn * (1.1 if c > 0.3 else 0.45)),
                 2.5, 5.0 + r * 1.0 + (c < 0) * 1.4, 1.1, tip=mn)
    head = neck.add(Part("head", (0, -4.2, -3.2), (-0.2, 0, 0)))
    head.box(fur, -4.0, -5.4, -5.8, 8.0, 7.0, 6.8)
    head.box(fur, -3.2, -6.2, -5.0, 6.4, 1.2, 5.6)
    head.box(fur, -4.6, -2.0, -5.0, 9.2, 3.6, 4.4)
    for i in range(3):                                                        # a crown of plates over the brow
        kid(head, ((i - 1) * 2.3, -5.9, -5.6), (0.35, 0, (i - 1) * 0.18)).box(au, -1.2, -0.5, -0.5, 2.4, 1.0, 3.2)
    kid(head, (0, -4.9, -5.4), (0.42, 0, 0)).box(au, -1.9, 0, -3.8, 3.8, 1.4, 4.4)
    A.muzzle(head, W.face(fur, dark, nose="gh_claw", tooth="tooth"), -5.4, 5.4, 6.0, 5.2, 4.0, 3.5, -2.5, nose=1.5, steps=3, tooth_n=4, fang_h=3.4, snarl=3, whisk="gh_pale")
    head.box("gh_pale", -2.7, 0.0, -10.4, 5.4, 0.9, 2.6)
    for side, s in (("l", 1), ("r", -1)):
        A.eye(head, s, (2.4, -3.2, -5.9), 1.9, 1.15, ("socket", "gh_eye"), yaw=0.3, tilt=0.36, brow=au, slit="socket")
        for i in range(3):
            lock(head, mn if i % 2 else "gh_fur", (s * 4.1, -3.6 + i * 1.8, -2.8), (0.85, 0, s * -0.5), 2.1, 4.6, 1.0, tip=bk)
        e = head.add(Part(f"ear_{side}", (s * 3.2, -5.4, -2.0), (0, 0, s * 0.45)))
        A.ear(e, s, fur, "pink", 2.8, 2.8, 1.1, tip=bk, tuft=mn, notch=s > 0)
    kid(head, (-2.4, -4.4, -6.3), (0, 0, 0.35)).box("pink", -0.2, 0, -0.1, 0.4, 4.6, 0.3)     # the scar of whoever came closest
    jaw = head.add(Part("jaw", (0, 1.1, -4.8)))
    A.lower_jaw(jaw, W.face(fur, dark, tooth="tooth"), 5.4, 5.2, 4.2, h=2.0, tooth_n=3, fang_h=2.4)
    A.beard(jaw, mn, (0, 1.8, -3.8), 7, 5.6, 1.3, 1.5, 1.0, 0.22, tip=bk)
    end = W.fur_tail(body, fur, dark, 5, 4.4, 2.3, (0, -10.4, 13.4), (0.75, -0.25, -0.25, -0.2), n=4)
    for i in range(9):
        a = i * 0.7
        lock(end, bk if i % 2 else mn, (math.sin(a) * 0.7, math.cos(a) * 0.7, 3.4), (1.57 + math.cos(a) * 0.3, 0, math.sin(a) * 0.3), 1.6, 4.6, 1.2)
    return root


# ================================================================= NEEDLEQUEEN

def needlequeen():
    """A lean cat the grey of the stone needles, armoured along the spine, with a scorpion's tail carried over her back and
    a quiver of barbed spines at its end. She has no wings: she runs along the walls. Form 2: venom shows in the spines."""
    fur, dark, sh, nd = "nq_fur", dk("nq_fur"), "nq_shell", "nq_needle"
    root, body = W.beast(9.6, 10.4, 27, 13.0, 3.6, fur, dark, "nq_pale", sh, "claw", coat=(2, 7, 2.8), claw="nq_needle", thigh=1.2, deep=1.3, toes=4)
    for s in (1, -1):
        q = kid(body, (s * 4.0, -9.8, -8.8), (0.25, 0, s * -0.08))
        q.box(fur, -1.3, 0, -3.0, 2.7, 8.6, 6.2, s < 0)
        q = kid(body, (s * 3.9, -10.0, 8.6), (-0.35, 0, s * -0.06))
        q.box(fur, -1.3, 0, -3.4, 2.7, 9.0, 7.0, s < 0)
        for i in range(5):                                                    # rust stripes that follow the ribs
            kid(body, (s * 4.9, -9.4, -5.6 + i * 3.0), (0.3 - i * 0.05, 0, s * -0.05)).box("nq_rust", -0.35, 0, -0.55, 0.7, 6.4 - i * 0.6, 1.1, s < 0)
        for i in range(3):                                                    # needles standing out of the shoulders
            A.shard(body, nd, (s * (3.8 + i * 0.5), -9.8 + i * 1.3, -9.4 + i * 1.8), (-0.7, 0, s * (0.6 + i * 0.25)), 0.9, 5.4 - i * 0.9, tip=sh)
    A.scutes(body, sh, -10.3, (-11, 12, 10), 5.0, 1.1, lean=-0.3, edge=dk(sh), spike=2.6, tipmat=nd)
    neck = body.add(Part("neck", (0, -7.6, -12), (0.5, 0, 0)))
    neck.box(fur, -3.0, -6.4, -3.2, 6.0, 8.6, 6.4)
    neck.box(fur, -2.6, -8.6, -2.7, 5.2, 3.0, 5.2)
    for r in range(3):                                                        # not a mane: a collar of stone needles
        for i in range(9 - r):
            a = -2.0 + i * 4.0 / (8 - r)
            A.shard(neck, nd if (i + r) % 2 else sh, (math.sin(a) * 2.8, -4.6 + r * 2.4 - math.cos(a) * 0.6, 1.2 - math.cos(a) * 0.2 + r * 0.4),
                    (-0.95 + r * 0.12, 0, a * 0.75), 0.95, 6.6 - r * 0.9 - abs(a) * 0.5, tip=sh if (i + r) % 2 else nd)
    for i in range(7):
        a = math.pi + (i - 3) * 0.4
        lock(neck, "nq_rust" if i % 2 else "nq_pale", (math.sin(a) * 2.6, -5.0, math.cos(a) * 2.8), (math.cos(a) * 0.35, 0, -math.sin(a) * 0.3), 1.8, 5.2, 0.8)
    head = neck.add(Part("head", (0, -7.8, -0.6), (-0.42, 0, 0)))
    head.box(fur, -3.0, -4.6, -4.4, 6.0, 5.6, 5.8)
    head.box(fur, -2.4, -5.3, -3.8, 4.8, 1.0, 4.6)
    head.box("nq_pale", -3.3, -1.6, -3.8, 6.6, 2.6, 3.4)
    mz = W.face(fur, "nq_rust", nose=sh, tooth=nd)
    A.muzzle(head, mz, -4.0, 4.8, 4.4, 3.4, 3.2, 2.6, -2.2, nose=1.1, steps=3, tooth_n=4, fang_h=4.2, snarl=3, whisk=nd)
    kid(head, (0, -5.0, -4.2), (0.35, 0, 0)).box(sh, -1.3, -0.3, -2.6, 2.6, 0.9, 4.0)
    for i in range(3):                                                        # a small crown over the brow
        A.shard(head, nd, ((i - 1) * 1.7, -5.2, -3.4), (-0.35, 0, (i - 1) * 0.3), 0.9, 5.0 - abs(i - 1) * 1.2, tip="nq_venom" if i == 1 else sh)
    for side, s in (("l", 1), ("r", -1)):
        A.eye(head, s, (1.8, -2.9, -4.5), 1.7, 1.05, ("socket", "nq_eye"), yaw=0.35, tilt=0.42, brow=sh, slit="socket")
        A.eye(head, s, (2.7, -4.1, -3.2), 0.7, 0.5, ("socket", "nq_eye"), yaw=0.8, tilt=0.5)
        e = head.add(Part(f"ear_{side}", (s * 2.5, -4.6, -0.8), (-0.35, 0, s * 0.55)))
        A.ear(e, s, fur, "nq_rust", 2.2, 4.4, 0.9, tip=sh, notch=s < 0)
        for i in range(3):
            lock(head, "nq_rust" if i % 2 else fur, (s * 3.0, -2.6 + i * 1.3, -1.8), (0.9, 0, s * -0.4), 1.6, 3.6, 0.8)
    jaw = head.add(Part("jaw", (0, 0.7, -3.4)))
    A.lower_jaw(jaw, W.face(fur, "nq_rust", tooth=nd), 4.6, 3.8, 2.8, h=1.5, tooth_n=4, fang_h=2.6)
    seg, pv = body, (0, -8.6, 13)                                              # eight links that climb over the back
    bends = (0.55, 0.42, 0.44, 0.40, 0.34, 0.30, 0.26, 0.2)
    for k in range(8):
        w = 4.4 - k * 0.26
        t = seg.add(Part(f"tail{k + 1}", pv, (bends[k], 0, 0)))
        t.box(sh, -w * 0.5, -w * 0.4, 0.1, w, w * 0.8, 4.6)
        t.box(sh, -w * 0.38, -w * 0.52, 0.4, w * 0.76, w * 1.04, 3.9)
        t.box(dk(sh), -w * 0.56, -w * 0.3, 3.2, w * 1.12, w * 0.6, 1.0)
        t.box("nq_rust", -w * 0.3, w * 0.44, 0.6, w * 0.6, w * 0.16, 3.4)
        for s in (1, -1):
            A.shard(t, nd, (s * w * 0.45, -w * 0.2, 2.6), (-1.0, 0, s * 1.0), 0.6, 2.6)
        seg, pv = t, (0, 0, 4.5)
    bulb = seg.add(Part("sac", (0, 0, 4.6), (0.3, 0, 0)))
    bulb.box(sh, -3.0, -2.6, 0, 6.0, 5.2, 5.4)
    bulb.box(sh, -2.4, -3.2, 0.6, 4.8, 6.4, 4.2)
    bulb.box("nq_venom", -3.2, -0.7, 1.4, 6.4, 1.4, 2.4)
    for i in range(16):                                                       # the quiver: spines all round, the longest in the middle
        a, r = i * 2.4, 0.5 + math.sqrt(i) * 0.55
        A.shard(bulb, nd if i % 3 else sh, (math.sin(a) * r, math.cos(a) * r, 4.6), (-1.57 + math.cos(a) * r * 0.22, 0, math.sin(a) * r * 0.22), 0.8, 7.8 - r * 1.3, tip=nd)
    f = bulb.add(Part("f2_venom", (0, 0, 4.8)))
    for i in range(7):
        a = i * 0.9
        f.box("nq_venom", math.sin(a) * 1.7 - 0.25, math.cos(a) * 1.7 - 0.25, 0.4, 0.5, 0.5, 5.2)
    for i in range(3):
        f.box("nq_venom", -0.3 + (i - 1) * 1.3, 2.6, -3.6 + i * 0.6, 0.6, 1.6 + i * 0.5, 0.6)
    return root


# ================================================================= NINELAMP

def lamp(p, n, s):
    """A paper lamp hanging at the end of a tail: frame, cap and tassel stay; the light in it is a part of its own."""
    h = p.add(Part(f"lampframe{n}", (0, 0, 0)))
    h.box("nl_gold", -0.15, 0, -0.15, 0.3, 1.0, 0.3)
    h.box("nl_wood", -1.3, 1.0, -1.3, 2.6, 0.5, 2.6)
    h.box("nl_wood", -1.3, 4.6, -1.3, 2.6, 0.5, 2.6)
    for x in (-1.2, 0.9):
        for z in (-1.2, 0.9):
            h.box("nl_wood", x, 1.4, z, 0.3, 3.3, 0.3)
    h.box("nl_ash", -1.35, 1.5, -1.35, 2.7, 3.1, 2.7)
    h.box("nl_gold", -0.15, 5.0, -0.15, 0.3, 0.9, 0.3)
    h.box("nl_red", -0.35, 5.8, -0.35, 0.7, 1.9, 0.7)
    lit = h.add(Part(f"lamp{n}", (0, 3.05, 0)))
    lit.box("nl_paper", -1.55, -1.6, -1.55, 3.1, 3.2, 3.1)
    lit.box("nl_paper", -1.25, -1.75, -1.25, 2.5, 3.5, 2.5)
    lit.box("nl_mark", -0.45, -0.7, -1.65, 0.9, 1.4, 0.2)
    lit.box("nl_mark", -0.45, -0.7, 1.45, 0.9, 1.4, 0.2)


def ninelamp():
    """A fox as tall as a house, cream and lacquer red. Nine tails stand behind it like a fan, and at the end of each hangs a
    paper lamp. Each lamp it loses makes its tricks shorter. Form 2: fox-fire at paws, brow and shoulders."""
    fur, dark, red = "nl_fur", dk("nl_fur"), "nl_red"
    root, body = W.beast(6.6, 7.6, 19, 12.4, 2.1, fur, dark, "nl_fur", red, "paw", coat=(3, 7, 3.0), claw="nl_wood", thigh=1.25, lower=red, deep=1.1)
    for s in (1, -1):
        for i in range(6):
            lock(body, fur if i % 2 else dark, (s * 2.4, -0.6, -6 + i * 2.2), (0.4, 0, s * -0.1), 1.6, 2.8 + (i % 3) * 0.5, 0.7)
        for i in range(3):                                                    # painted flame marks on shoulder and haunch
            kid(body, (s * 3.55, -6.0 + i * 0.9, -6.6 + i * 1.3), (0.5, 0, s * -0.1)).box("nl_mark", -0.2, 0, -0.4, 0.4, 3.4 - i * 0.7, 0.8, s < 0)
            kid(body, (s * 3.45, -6.2 + i * 0.9, 5.0 + i * 1.3), (0.6, 0, s * -0.1)).box("nl_mark", -0.2, 0, -0.4, 0.4, 3.4 - i * 0.7, 0.8, s < 0)
    A.ridge(body, fur, -7.6, (-7, 7, 9), 1.8, 1.6, 0.9, lean=-1.1, fan=0.3, cols=2, tip=red)
    rope = body.add(Part("collar", (0, -5.8, -8.6), (0.5, 0, 0)))                # a rope collar with paper strips, as shrines wear
    for i in range(12):
        a = i * math.pi / 6
        kid(rope, (math.sin(a) * 3.2, -math.cos(a) * 3.6, 0), (0.35, 0, a)).box("rope", -1.05, -0.55, -0.55, 2.1, 1.1, 1.1)
    for i in range(5):
        a = math.pi + (i - 2) * 0.5
        c = rope.add(Part(f"tassel{i}" if i == 0 else f"scrap{i}", (math.sin(a) * 3.2, -math.cos(a) * 3.6, -0.5), (-0.4, 0, (i - 2) * -0.12)))
        c.box("paper", -0.5, 0, -0.08, 1.0, 1.4, 0.16)
        c.box("paper", -0.1, 1.3, -0.08, 1.0, 1.4, 0.16)
        c.box("paper", -0.5, 2.6, -0.08, 1.0, 1.5, 0.16)
    bell = rope.add(Part("bell", (0, 4.0, -0.6), (-0.5, 0, 0)))
    bell.box("nl_gold", -1.1, 0, -1.1, 2.2, 2.0, 2.2)
    bell.box("nl_gold", -1.4, 1.5, -1.4, 2.8, 0.6, 2.8)
    bell.box("socket", -1.0, 2.0, -0.2, 2.0, 0.3, 0.4)
    neck = body.add(Part("neck", (0, -5.8, -8.2), (0.42, 0, 0)))
    neck.box(fur, -2.0, -4.4, -2.1, 4.0, 6.0, 4.2)
    neck.box(fur, -1.7, -7.4, -1.8, 3.4, 3.6, 3.6)
    for r in range(3):
        for i in range(9):
            a = i * 2 * math.pi / 9 + r * 0.3
            lock(neck, fur if (i + r) % 3 else dark, (math.sin(a) * (1.7 + r * 0.25), -6.4 + r * 2.1, math.cos(a) * (1.8 + r * 0.25)),
                 (math.cos(a) * 0.35, 0, -math.sin(a) * 0.35), 1.6, 3.2 + r * 0.5 + (math.cos(a) < -0.4) * 1.2, 0.7)
    head = neck.add(Part("head", (0, -7.0, -0.2), (-0.38, 0, 0)))
    head.box(fur, -2.5, -3.8, -3.2, 5.0, 4.4, 4.4)
    head.box(fur, -2.0, -4.3, -2.7, 4.0, 0.8, 3.4)
    head.box(fur, -3.0, -1.5, -2.6, 6.0, 1.9, 2.8)
    A.muzzle(head, W.face(fur, red, nose="nose"), -2.8, 4.6, 3.0, 1.7, 2.2, 1.6, -1.7, nose=0.7, steps=4, tooth_n=3, fang_h=1.3, snarl=0, whisk="nl_gold")
    kid(head, (0, -3.9, -3.1), (0.25, 0, 0.785)).box("nl_mark", -0.6, -0.6, -0.25, 1.2, 1.2, 0.5)     # the lamp mark on its brow
    for side, s in (("l", 1), ("r", -1)):
        A.eye(head, s, (1.5, -2.2, -3.25), 1.5, 0.75, ("nl_red", "nl_eye"), yaw=0.42, tilt=0.42, brow=None, slit="socket")
        kid(head, (s * 2.3, -2.7, -2.9), (0, s * -0.6, s * -0.55)).box("nl_mark", -0.3, -0.2, -0.2, 1.8, 0.4, 0.4, s < 0)
        kid(head, (s * 2.2, -0.8, -2.8), (0, s * -0.55, s * 0.15)).box("nl_mark", -0.9, -0.2, -0.2, 1.8, 0.35, 0.4, s < 0)
        for i in range(3):
            lock(head, fur if i % 2 else dark, (s * 2.7, -1.6 + i * 0.8, -1.4), (0.85, 0, s * -0.55), 1.3, 3.2 - i * 0.3, 0.6)
        e = head.add(Part(f"ear_{side}", (s * 1.7, -3.9, -0.8), (-0.05, 0, s * 0.28)))
        A.ear(e, s, fur, "nl_red", 2.3, 5.2, 0.8, tip=red, tuft=fur)
        r = head.add(Part(f"haul{1 if s > 0 else 2}", (s * 2.5, -3.6, -0.4), (0, 0, s * -0.1)))       # cords with gold beads behind the ears
        r.box("nl_red", -0.15, 0, -0.15, 0.3, 4.4, 0.3)
        r.box("nl_gold", -0.4, 1.6, -0.4, 0.8, 0.8, 0.8)
        r.box("nl_red", -0.35, 4.2, -0.35, 0.7, 1.8, 0.7)
    jaw = head.add(Part("jaw", (0, 0.1, -2.4)))
    A.lower_jaw(jaw, W.face(fur, dark), 4.0, 2.4, 1.4, h=0.9, tooth_n=3, fang_h=1.0)
    for n in range(9):                                                        # the fan of tails, the middle one tallest
        o = n - 4
        side = 1 if o >= 0 else -1
        lean, tall = o * 0.30, 1.0 - abs(o) * 0.035
        t = body.add(Part(f"fan{n + 1}", (o * 0.42, -6.4 + abs(o) * 0.22, 8.8 + (n % 2) * 0.5), (-0.62 + abs(o) * 0.05, 0, lean)))
        l1, l2, l3 = 8.4 * tall, 8.6 * tall, 6.6 * tall
        t.box(fur, -0.8, -l1, -0.8, 1.6, l1 + 0.4, 1.6)
        for i in range(8):
            a = i * 2.4
            lock(t, fur if i % 3 else dark, (math.sin(a) * 0.6, -1.0 - i * l1 * 0.11, math.cos(a) * 0.6), (-math.cos(a) * 0.3, 0, math.sin(a) * 0.3), 1.5, 3.8, 0.8, up=True)
        b = t.add(Part(f"fan{n + 1}_b", (0, -l1 + 0.2, 0), (0.28, 0, lean * 0.35)))
        b.box(fur, -1.2, -l2, -1.1, 2.4, l2 + 0.4, 2.2)
        for i in range(12):
            a = i * 2.4
            lock(b, fur if i % 3 else dark, (math.sin(a) * 1.0, -0.6 - i * l2 * 0.075, math.cos(a) * 0.9), (-math.cos(a) * 0.36, 0, math.sin(a) * 0.36), 2.0, 4.6, 1.0, up=True)
        c = b.add(Part(f"fan{n + 1}_c", (0, -l2 + 0.2, 0), (0.42, 0, lean * 0.2 + side * 0.06)))
        c.box(red, -0.95, -l3 * 0.7, -0.9, 1.9, l3 * 0.7 + 0.3, 1.8)
        for i in range(9):
            a = i * 2.4
            lock(c, red if i % 3 else dk(red), (math.sin(a) * 0.8, -0.2 - i * l3 * 0.085, math.cos(a) * 0.7), (-math.cos(a) * 0.32, 0, math.sin(a) * 0.32), 1.6, 3.8 - i * 0.1, 0.9, up=True)
        hang = c.add(Part(f"hang{n + 1}", (0, -l3 * 0.92, 0), (0.62 - 0.28 - 0.42 - abs(o) * 0.05, 0, -(lean * 1.55 + side * 0.06))))
        hang.box("nl_red", -0.15, 0, -1.9, 0.3, 0.3, 2.0)
        lamp(kid(hang, (0, 0.2, -1.8)), n + 1, side)
    fire = body.add(Part("f2_fire", (0, 0, 0)))                                # form 2: fox-fire along the back and shoulders
    for i in range(8):
        lock(fire, "nl_fire", ((-1) ** i * 1.6, -7.4, -7 + i * 1.9), (-0.6, 0, (-1) ** i * 0.4), 1.0, 3.6 + (i % 3), 0.7, up=True)
    for s in (1, -1):
        for i in range(3):
            lock(fire, "nl_fire", (s * 3.2, -4.6 + i, -7.0 + i), (-0.5, 0, s * 0.9), 1.0, 3.4, 0.6, up=True)
    ff = head.add(Part("f2_brow", (0, -4.2, -2.4)))
    for i in range(3):
        lock(ff, "nl_fire", ((i - 1) * 0.9, 0, 0), (-0.35, 0, (i - 1) * 0.35), 0.8, 3.4 - abs(i - 1), 0.6, up=True)
    return root


# ================================================================= WINGS OF THREE BONES

def great_wing(body, side, s, at, lens, chords, bone, covert, flight, tips, spark=None, thick=0.8):
    """A feathered wing of three bones reaching out along x, each bone with its own coverts and flight feathers."""
    p, pv, names = body, at, (f"wing_{side}", f"wing_{side}_b", f"wing_{side}_c")
    for k in range(3):
        l, ch = lens[k], chords[k]
        q = p.add(Part(names[k], (s * pv[0], pv[1], pv[2])))
        t = thick * (1.0, 0.85, 0.65)[k]
        sb(q, bone, s, -0.4, -t * 1.6, -t * 1.6, l + 0.6, t * 2.8, t * 3.0)
        sb(q, covert, s, 0, -t * 1.9, -t * 0.9, l * 0.96, t * 1.0, ch * 0.24)
        n = max(3, round(l / 2.4))
        for r, (reach, y, mat) in enumerate(((0.42, -t * 1.1, covert), (0.68, -t * 0.5, bone))):
            for i in range(n):
                f = (i + 0.5) / n
                x = kid(q, (s * l * f, y, t * 0.6 + r * 0.3), (-0.07 + r * 0.03, s * (0.10 if k < 2 else 0.1 + 0.4 * f), 0))
                w = l / n * 1.12
                x.box(mat if (i + r) % 2 else dk(mat), -w / 2, -0.25, 0, w, 0.5, ch * reach, s < 0)
        for i in range(n + 1):                                                # flights: straight along the arm, fanned at the hand
            f = (i + 0.35) / (n + 0.7)
            yaw = 0.06 if k < 2 else 0.12 + 1.05 * f ** 1.6
            x = kid(q, (s * l * f, 0.08 * (i % 2), t * 0.4), (-0.03, s * yaw, 0))
            w, ll = l / n * 1.02, ch * (1.0 + 0.06 * (i % 2) + (0.28 * math.sin(math.pi * min(1, 0.3 + f * 0.7)) if k == 2 else 0))
            x.box(flight if i % 2 else dk(flight), -w / 2, -0.2, 0, w, 0.4, ll * 0.74, s < 0)
            x.box(tips, -w * 0.34, -0.16, ll * 0.7, w * 0.68, 0.32, ll * 0.3, s < 0)
            if spark and i % 2:
                x.box(spark, -0.16, -0.28, ch * 0.2, 0.32, 0.5, ll * 0.42, s < 0)
        p, pv = q, (l, 0, 0)
    return q


def skin_wing(body, side, s, at, lens, bone, skin, claw, chord=17.0):
    """A wyvern's wing of three bones: upper arm, forearm down to a clawed wrist, and a hand of long fingers with skin
    between them. The skin hangs behind each bone in strips, so that it folds with it."""
    p, pv, names = body, at, (f"wing_{side}", f"wing_{side}_b", f"wing_{side}_c")
    ws = (3.0, 2.3, 1.4)
    skd = dk(skin)
    for k in range(3):
        l, w = lens[k], ws[k]
        q = p.add(Part(names[k], (s * pv[0], pv[1], pv[2])))
        sb(q, bone, s, -0.6, -w / 2, -w / 2, l * 0.62, w, w)
        sb(q, bone, s, l * 0.5, -w * 0.4, -w * 0.4, l * 0.5 + 0.4, w * 0.8, w * 0.8)
        for i in range(3):
            kid(q, (s * l * (0.2 + 0.28 * i), -w * 0.5, 0), (0, 0, s * 0.15)).box(dk(bone), -w * 0.5, -0.4, -w * 0.45, w, 0.8, w * 0.9, s < 0)
        if k < 2:
            n = 3
            for i in range(n):                                                # strips of skin with a rib between them
                f = (i + 0.5) / n
                ch = chord * ((0.62, 0.84)[k] + 0.10 * f)
                sw = l / n
                x = kid(q, (s * l * f, 0.1, w * 0.2), (-0.02, 0, 0))
                x.box(skin if (i + k) % 2 else skd, -sw * 0.53, -0.14, 0, sw * 1.06, 0.28, ch * (0.93 + 0.07 * (i % 2)), s < 0)
                x.box(bone, sw * 0.42 if s > 0 else -sw * 0.42 - 0.3, -0.26, 0, 0.3, 0.52, ch * 0.9)
                x.box(skin, -sw * 0.3, -0.12, ch * 0.9, sw * 0.6, 0.24, ch * 0.12, s < 0)
        else:
            fingers = 4
            prev = None
            for i in range(fingers):
                yaw = 0.10 + i * 0.36
                ll = l * (1.30 - i * 0.10)
                f = kid(q, (s * l * (0.12 + 0.02 * i), 0, 0), (0, s * -yaw, 0))
                sb(f, bone, s, 0, -0.45, -0.45, ll * 0.6, 0.9, 0.9)
                sb(f, bone, s, ll * 0.55, -0.32, -0.32, ll * 0.45, 0.64, 0.64)
                sb(f, claw, s, ll - 0.2, -0.22, -0.22, 1.4, 0.44, 0.44)
                for j in range(4):                                            # skin behind the finger, longer towards the tip
                    x0 = ll * (0.10 + 0.21 * j)
                    sb(f, skin if (i + j) % 2 else skd, s, x0, -0.14, 0.2, ll * 0.225, 0.26, 1.0 + (j + 1) * ll * 0.085)
                prev = f
            del prev
        if k == 1:                                                            # the wrist it walks on
            c = kid(q, (s * l, 0.2, 0), (0, 0, 0))
            for i in range(3):
                t = kid(c, (0, 0, (i - 1) * 0.8), (0.0, s * (i - 1) * 0.45, s * 0.35))
                sb(t, bone, s, -0.2, -0.6, -0.55, 2.4, 1.2, 1.1)
                sb(t, claw, s, 2.0, -0.4, -0.35, 2.0, 0.8, 0.7)
        p, pv = q, (l, 0, 0)


# ================================================================= STORMROC

def stormroc():
    """A thunderbird as high as a house: thunderhead feathers, a pale storm-front breast, and lightning that runs along the
    quills. Form 2: a crown of sparks and bolts in the wings."""
    fe, dark, pale, bolt = "sr_feather", "sr_dark", "sr_pale", "sr_bolt"
    root = Part("root")
    body = root.add(Part("body", (0, 11, 0), (-0.12, 0, 0)))
    body.box(fe, -4.8, -11.2, -8.0, 9.6, 11.0, 13.0)
    body.box(fe, -4.0, -12.2, -7.0, 8.0, 12.8, 11.4)
    body.box(fe, -3.6, -10.4, 4.4, 7.2, 8.4, 5.2)
    body.box(pale, -4.0, -9.4, -9.6, 8.0, 8.6, 3.0)
    for r in range(5):                                                        # breast, shingled, pale into dark
        n = 5 + r % 2
        for i in range(n):
            o = i - (n - 1) / 2
            lock(body, pale if (i * 3 + r) % 4 else fe, (o * 1.7, -9.8 + r * 2.0, -9.4 + abs(o) * 0.45 + r * 0.25), (-0.28 + r * 0.13, 0, -o * 0.1), 1.9, 3.6, 0.9, tip=fe if r > 2 else pale)
    for s in (1, -1):
        for r in range(3):
            for i in range(5):
                lock(body, fe if (i + r) % 2 else dark, (s * (4.7 - r * 0.15), -9.0 + r * 2.8, -5.8 + i * 2.6), (0.7, 0, s * -0.12), 2.3, 4.2, 0.9)
    for r in range(4):
        for i in range(3):
            lock(body, dark if (i + r) % 2 else fe, ((i - 1) * 2.4, -12.0 + r * 0.4, -5.0 + r * 2.8), (1.2, 0, (i - 1) * -0.1), 2.6, 4.4, 0.8)
    neck = body.add(Part("neck", (0, -9.6, -6.6), (0.36, 0, 0)))
    neck.box(fe, -3.1, -4.6, -3.2, 6.2, 6.6, 6.2)
    neck.box(fe, -2.6, -8.4, -2.7, 5.2, 4.6, 5.2)
    for r in range(4):
        for i in range(10):
            a = i * 2 * math.pi / 10 + r * 0.3
            front = math.cos(a) < -0.3
            lock(neck, pale if front else (dark if (i + r) % 2 else fe), (math.sin(a) * (2.4 + r * 0.3), -7.6 + r * 1.9, math.cos(a) * (2.4 + r * 0.3)),
                 (math.cos(a) * 0.35, 0, -math.sin(a) * 0.35), 2.0, 3.6 + r * 0.4, 0.8)
    head = neck.add(Part("head", (0, -8.0, -0.4), (-0.26, 0, 0)))
    head.box(fe, -2.9, -5.2, -3.4, 5.8, 5.6, 6.0)
    head.box(fe, -2.3, -5.9, -2.8, 4.6, 1.0, 4.8)
    head.box(pale, -2.3, -2.4, -4.0, 4.6, 2.6, 2.0)
    bk, bd = "sr_beak", dk("sr_beak")
    head.box(bd, -1.7, -4.2, -5.2, 3.4, 2.7, 2.2)
    head.box(bk, -1.45, -4.1, -7.4, 2.9, 2.5, 2.8)
    head.box(bk, -1.15, -3.7, -9.0, 2.3, 2.4, 2.0)
    head.box(bk, -0.85, -3.0, -10.0, 1.7, 2.5, 1.4)
    head.box(bk, -0.5, -1.0, -10.2, 1.0, 1.8, 1.0)
    jaw = head.add(Part("jaw", (0, -1.6, -4.0)))
    jaw.box(bk, -1.3, 0, -3.0, 2.6, 1.1, 3.4)
    jaw.box(bk, -0.9, 0.05, -4.8, 1.8, 0.9, 2.2)
    jaw.box("tongue_pink", -0.5, -0.15, -3.6, 1.0, 0.25, 3.2)
    for side, s in (("l", 1), ("r", -1)):
        sb(head, "socket", s, 0.9, -3.7, -5.3, 0.8, 0.7, 0.6)
        A.eye(head, s, (1.95, -3.3, -3.7), 1.7, 1.15, ("socket", "sr_eye"), yaw=0.55, tilt=0.38, brow=dark, slit="socket")
        for i in range(3):
            lock(head, dark if i % 2 else fe, (s * 2.7, -3.8 + i * 1.3, -0.8), (0.95, 0, s * -0.35), 1.6, 3.6, 0.7)
        kid(head, (s * 2.6, -2.6, -3.0), (0, 0, s * 0.5)).box(bolt, -0.15, 0, -0.4, 0.3, 2.4, 0.4)
    for k in range(5):                                                        # a swept crest like a struck tree
        o = k - 2
        c = head.add(Part(f"crest{k}", (o * 0.95, -5.4, 0.2 + abs(o) * 0.4), (-0.85 - abs(o) * 0.1, 0, o * 0.2)))
        lock(c, dark, (0, 0.3, 0), (0, 0, 0), 1.3, 7.0 - abs(o), 0.6, up=True)
        lock(c, fe, (0, 0.3, 0.7), (-0.25, 0, 0), 1.1, 5.4 - abs(o), 0.5, up=True)
        if k % 2 == 0:
            c.box(bolt, -0.14, -5.4 + abs(o), -0.42, 0.28, 4.4 - abs(o) * 0.5, 0.2)
    cr = head.add(Part("f2_crown", (0, -5.4, -1.4)))
    for i in range(7):
        a = (i - 3) * 0.4
        q = kid(cr, (math.sin(a) * 2.4, 0, abs(i - 3) * 0.5), (-0.3, 0, a))
        q.box(bolt, -0.25, -2.6, -0.2, 0.5, 2.8, 0.4)
        q = kid(q, (0, -2.5, 0), (0.5, 0, 0.8 * (-1) ** i))
        q.box(bolt, -0.18, -2.4, -0.15, 0.36, 2.5, 0.3)
    for side, s in (("l", 1), ("r", -1)):
        end = great_wing(body, side, s, (4.4, -10.0, -5.6), (12.0, 12.6, 13.0), (12.0, 13.5, 14.5), fe, dark, dark, pale, spark=bolt, thick=0.95)
        q = body.children[-1].add(Part(f"f2_bolt_{side}", (0, -1.6, 0)))
        x = 0
        for i in range(5):                                                    # a bolt along the arm
            b = kid(q, (s * x, 0, 0), (0, s * 0.5 * (-1) ** i, s * -0.35 * (-1) ** i))
            sb(b, bolt, s, 0, -0.2, -0.2, 2.8, 0.4, 0.4)
            x += 2.4
        del end
        p = A.named_leg(root, (f"leg_{side}",), (s * 2.7, 9.6, 0.6), s, 14.4,
                        [(-0.42, 0.36, 4.0, 2.6, 4.8, 2.8, fe), (0.52, 0.30, 1.9, 1.7, 2.0, 1.8, "sr_leg"), (-0.20, 0.34, 1.6, 1.6, 1.7, 1.8, "sr_leg")])
        for i in range(7):
            a = i * 0.9
            lock(p[0], fe if i % 2 else dark, (math.sin(a) * 1.5, 2.4, math.cos(a) * 1.6), (math.cos(a) * 0.15, 0, -math.sin(a) * 0.15), 1.9, 4.6, 0.7)
        for i in range(4):
            p[2].box(dk("sr_leg"), -0.9, 0.5 + i * 1.1, -1.15, 1.8, 0.8, 0.6)
        A.bird_foot(p[-1], s, 4.6, "sr_leg", "sr_claw", w=1.5)
    t = W.feather_tail(body, (0, -9.0, 8.6), (-0.32, 0, 0), (dark, pale), 9, 15.0, 2.6, spread=0.13)
    for i in (2, 4, 6):
        kid(t, ((i - 4) * 0.9, -0.3, 0), (0, (i - 4) * 0.13, 0)).box(bolt, -0.16, -0.15, 3, 0.32, 0.3, 8.0)
    return root


# ================================================================= THE RIME JARL

def rime_jarl():
    """A frost giant who has sat so long in his hall that the ice grew into his crown, his beard and his club. Wolfskins, a
    mail skirt, rings of frozen gold. Form 2: the ice over his heart cracks and shows a cold light."""
    sk, ice, iron, gold, fur = "rj_skin", "rj_ice", "rj_iron", "rj_gold", "rj_fur"
    root, body, head, e = W.person(12.6, 15.4, 12.6, 7.4, 14.6, 4.0, sk, lower="rj_hide", lean=0.08, lw=5.0)
    body.box(sk, -5.6, -12.6, -4.3, 11.2, 5.2, 2.2)                             # chest, belly
    body.box(sk, -4.6, -6.8, -4.4, 9.2, 5.6, 2.0)
    for s in (1, -1):
        kid(body, (s * 2.7, -11.0, -4.2), (0.12, s * -0.12, s * 0.06)).box(sk, -2.6, -1.9, -0.9, 5.2, 3.8, 1.6, s < 0)
        kid(body, (s * 6.4, -14.6, 0), (0, 0, s * 0.35)).box(sk, -2.0, -1.0, -3.0, 4.2, 3.4, 6.0, s < 0)
    for r in range(3):                                                        # frost scales along the ribs
        for s in (1, -1):
            for i in range(3):
                kid(body, (s * (5.4 - r * 0.25), -9.2 + r * 2.3, -3.2 + i * 2.6), (0.1, 0, s * -0.2)).box(ice, -0.3, 0, -1.1, 0.6, 2.4, 2.2, s < 0)
    heart = kid(body, (-1.8, -10.4, -5.0), (0, 0, 0.3))
    heart.box(ice, -1.8, -1.6, -0.5, 3.6, 3.4, 1.0)
    heart.box(ice, -1.2, -2.2, -0.35, 2.6, 4.6, 0.8)
    f2 = body.add(Part("f2_heart", (-1.8, -10.4, -5.2), (0, 0, 0.3)))
    f2.box("rj_core", -1.0, -1.0, -0.6, 2.0, 2.2, 0.9)
    for i in range(6):
        a = i * 1.05
        kid(f2, (0, 0, 0), (0, 0, a)).box("rj_core", -0.18, -4.6 + (i % 2), -0.35, 0.36, 3.8, 0.5)
    A.belt(body, "rj_hide", gold, 11.8, 7.4, -1.8, 2.0, pouch="rj_hide")
    for i in range(3):                                                        # belt buckle: a wolf's head of frozen gold
        body.box(gold, -1.5 + i * 0.3, -2.4 + i * 1.0, -4.7 - i * 0.35, 3.0 - i * 0.6, 1.1, 0.8)
    A.skirt(body, iron, 11.4, 7.0, 0.2, 6.6, 6, lean=-0.12, alt=dk(iron), hem=gold, flare=0.06)
    tab = body.add(Part("tabard", (0, 0.2, -4.2), (-0.1, 0, 0)))
    tab.box("rj_cloth", -2.4, 0, -0.3, 4.8, 8.4, 0.6)
    tab.box(gold, -2.5, 7.6, -0.38, 5.0, 0.7, 0.76)
    tab.box(gold, -0.4, 2.0, -0.4, 0.8, 4.0, 0.3)
    tab.box(gold, -1.4, 3.2, -0.4, 2.8, 0.8, 0.3)
    for i in range(7):                                                        # wolfskins over the shoulders, heads in front
        for r in range(2):
            a = (i - 3) * 0.55
            lock(body, fur if (i + r) % 3 else dk(fur), ((i - 3) * 2.3, -15.6 + r * 1.2, 1.8 + r * 1.2), (0.35, 0, -a * 0.2), 2.8, 6.0 + r * 1.2, 1.2)
    for s in (1, -1):
        for i in range(8):
            a = i * 0.8
            lock(body, fur if i % 2 else dk(fur), (s * (6.6 + math.sin(a) * 1.7), -15.8, math.cos(a) * 2.7), (math.cos(a) * 0.5, 0, -s * 0.5 - math.sin(a) * 0.3), 2.6, 5.4, 1.2)
        w = kid(body, (s * 6.8, -16.2, -2.8), (0.5, s * -0.2, s * 0.15))
        w.box(fur, -1.7, -1.3, -2.8, 3.4, 2.6, 3.6)
        w.box(fur, -1.1, -0.7, -4.8, 2.2, 1.7, 2.4)
        w.box("nose", -0.5, -0.8, -5.1, 1.0, 0.7, 0.5)
        for x in (-0.95, 0.5):
            w.box("tooth", x, 0.9, -4.6, 0.45, 1.1, 0.45)
        for x in (1, -1):
            sb(w, "socket", x, 0.7, -0.9, -3.0, 0.7, 0.5, 0.4)
            lock(w, fur, (x * 1.2, -1.2, -0.4), (-0.2, 0, x * 0.3), 1.2, 2.2, 0.5, up=True)
    cape = body.add(Part("cape", (0, -14.4, 4.0), (0.12, 0, 0)))
    A.drape(cape, "rj_cloth", 12.4, 20.0, 7, rag=0.25, seed=11, flare=0.3, fold=0.6, alt=dk("rj_cloth"))
    for i in range(6):
        A.shard(cape, ice, ((i - 2.5) * 2.0, 17.0 + (i % 2), 0.2), (math.pi, 0, 0), 1.0, 4.0 + (i * 3 % 3))
    # head
    head.box(sk, -2.4, -1.6, -2.4, 4.8, 2.4, 4.8)
    head.box(sk, -3.3, -7.6, -3.4, 6.6, 6.6, 6.8)
    head.box(sk, -2.8, -8.2, -2.8, 5.6, 1.0, 5.6)
    A.human_face(head, {"skin": sk, "dark": dk(sk), "socket": "socket", "eye": "rj_eye", "lip": dk(sk), "tooth": "tooth", "brow": ice, "blink": sk}, 6.6, 7.6, 6.8, eye_w=1.5, eye_h=0.8, nose=1.35, gaunt=True, tilt=0.28, ears=0.9)
    jaw = head.add(Part("jaw", (0, -1.4, -2.6)))
    jaw.box(sk, -2.3, 0, -1.4, 4.6, 1.7, 3.2)
    for r in range(3):                                                        # the beard: hair above, icicles below
        n = 7 - r
        for i in range(n):
            o = i - (n - 1) / 2
            lock(jaw, fur if r < 1 else ice, (o * 0.95, 0.4 + r * 1.3, -1.7 + r * 0.25 + abs(o) * 0.25), (-0.04 + r * 0.05, 0, -o * 0.07), 1.3, 5.4 + r * 1.6 - abs(o) * 0.7, 0.9, tip=ice)
    for s in (1, -1):
        b = head.add(Part(f"beard{1 if s > 0 else 2}", (s * 1.6, -2.4, -3.8), (-0.05, 0, s * -0.22)))           # braided moustache with rings
        b.box(fur, -0.6, 0, -0.5, 1.2, 5.6, 1.0)
        b.box(gold, -0.8, 3.6, -0.7, 1.6, 0.9, 1.4)
        b.box(ice, -0.45, 5.4, -0.4, 0.9, 2.2, 0.8)
        for i in range(5):
            lock(head, fur if i % 2 else dk(fur), (s * 3.3, -6.8 + i * 0.5, -1.6 + i * 1.1), (0.15, 0, s * -0.12), 1.4, 7.4, 0.9, tip=ice)
    for i in range(6):
        lock(head, fur if i % 2 else dk(fur), ((i - 2.5) * 1.1, -7.4, 3.2), (0.25, 0, 0), 1.5, 8.0, 0.9, tip=ice)
    crown = kid(head, (0, -7.0, 0))
    crown.box(iron, -3.7, -0.9, -3.8, 7.4, 1.7, 0.6)
    crown.box(iron, -3.7, -0.9, 3.2, 7.4, 1.7, 0.6)
    for s in (1, -1):
        sb(crown, iron, s, 3.1, -0.9, -3.6, 0.6, 1.7, 7.2)
    for i in range(12):                                                       # a crown of ice grown out of the iron
        a = i * math.pi / 6
        A.shard(crown, ice, (math.sin(a) * 3.4, -0.6, -math.cos(a) * 3.5), (math.cos(a) * 0.22, 0, math.sin(a) * 0.22), 1.35, 3.6 + (i % 3) * 1.7 + (i == 0) * 2.6, tip="rj_core" if i == 0 else ice)
    # arms and legs
    for side, s in (("l", 1), ("r", -1)):
        arm, fore = next(c for c in body.children if c.name == f"arm_{side}"), e[f"fore_{side}"]
        for y in (1.4, 4.4):
            arm.box(gold, -2.3, y, -2.35, 4.6, 0.9, 4.7, s < 0)
        A.cuff(fore, s, iron, gold, 1.6, 4.6, 4.2, 4.2)
        for i in range(4):
            A.shard(fore, ice, (s * 1.8, 2.2 + i * 1.1, 0.6 * (-1) ** i), (0, 0, s * 1.0), 0.9, 3.4 - i * 0.4)
        shin = e[f"shin_{side}"]
        A.cuff(shin, s, iron, gold, 0.4, 3.8, 5.2, 5.4)
        for i in range(6):
            a = i * 1.05
            lock(shin, fur if i % 2 else dk(fur), (math.sin(a) * 2.3, 3.6, math.cos(a) * 2.4), (math.cos(a) * 0.12, 0, -math.sin(a) * 0.12), 2.2, 2.8, 0.9)
        A.boot(e[f"leg_{side}"], s, 5.4, 7.4, "rj_hide", iron, h=2.4)
    A.hand(e["arm_l"], 1, 3.6, sk, ice, fingers=4, fl=3.6, palm=2.6, curl=0.4, claw=0.9)
    A.fist(e["arm_r"], -1, 3.6, sk, dk(sk), h=3.2)
    club = e["arm_r"].add(Part("hand_r", (0, 1.6, -0.4), (0, 0, 0)))              # the club: a frozen trunk with a boulder of ice at its end
    for a, b, w in ((4.6, 6.0, 1.7), (-3.6, 9.0, 1.9), (-9.6, 6.6, 2.4)):
        club.box("rj_hide" if w < 1.9 else "bark", -w / 2, -w / 2, -b + a if False else a - b, w, w, b)
    for i in range(3):
        club.box(iron, -1.35, -1.35, -5.0 - i * 3.0, 2.7, 2.7, 0.9)
    A.rock(club, ice, -3.6, -3.6, -19.6, 7.2, 7.2, 9.4, c=0.18, lay=dk(ice), seed=5)
    club.box("rj_core", -1.4, -3.75, -17.4, 2.8, 0.4, 4.6)
    club.box("rj_core", -3.75, -1.2, -16.8, 0.4, 2.4, 4.0)
    for i in range(12):
        a, z = i * 2.4, -11.8 - (i % 4) * 2.0
        A.shard(club, ice, (math.sin(a) * 3.0, math.cos(a) * 3.0, z), (-math.cos(a) * 0.2, 0, math.pi - a), 1.5, 3.6 + i % 3, tip=ice)
    for i in range(4):
        A.shard(club, ice, ((i % 2 - 0.5) * 3.0, (i // 2 - 0.5) * 3.0, -18.8), (1.57, 0, 0), 1.7, 4.4)
    return root


# ================================================================= VYRE

def vyre():
    """The mother of the plateau's wyverns: a long neck, a crown of six horns, a torn left wing and a tail that ends in a
    venom hook. She walks on her wing-wrists, reaching forward. Form 2: venom lights her throat and wing veins."""
    sc, dark, bel, horn, cl = "vy_scale", "vy_dark", "vy_belly", "vy_horn", "vy_claw"
    root = Part("root")
    body = root.add(Part("body", (0, 10.4, 0), (-0.10, 0, 0)))
    for x, y, z, w, h, d in ((-5.2, -11.4, -10, 10.4, 11.6, 11.0), (-4.5, -11.0, -1.5, 9.0, 10.2, 8.4), (-3.7, -10.0, 5.6, 7.4, 8.4, 6.4), (-4.2, -12.2, -9, 8.4, 1.4, 14)):
        body.box(sc, x, y, z, w, h, d)
    for i in range(8):                                                        # belly plates
        w = 8.0 - abs(i - 2) * 0.55
        body.box(bel, -w / 2, -0.3 - max(0, i - 3) * 0.55, -9.6 + i * 2.4, w, 1.3, 2.7)
    for s in (1, -1):
        A.scale_side(body, dark, 5.1, (-9.6, -7.4, -5.2, -3.0), (-8.8, 1.6, 6), 2.6, 0.6, 0.18)
        A.scale_side(body, dark, 4.2, (-8.8, -6.6, -4.6), (3.0, 10.4, 4), 2.2, 0.5, 0.16)
        break
    A.scutes(body, dark, -12.0, (-9, 11, 9), 4.2, 1.2, lean=-0.3, edge=sc, spike=3.4, tipmat=horn)
    neck = body.add(Part("neck", (0, -8.4, -9.4), (0.86, 0, 0)))
    neck.box(sc, -3.4, -6.4, -3.6, 6.8, 8.0, 7.2)
    n2 = kid(neck, (0, -6.0, 0), (-0.26, 0, 0))
    n2.box(sc, -2.9, -6.2, -3.1, 5.8, 6.8, 6.2)
    n3 = kid(n2, (0, -5.8, 0), (-0.22, 0, 0))
    n3.box(sc, -2.5, -5.4, -2.7, 5.0, 6.0, 5.4)
    for q, w, l in ((neck, 6.9, 6.4), (n2, 5.9, 6.0), (n3, 5.1, 5.4)):
        for i in range(3):
            q.box(bel, -w * 0.34, -l + i * l / 3 + 0.2, -w * 0.56, w * 0.68, l / 3 * 0.9, 1.0)
            A.shard(q, horn, (0, -l + 1.0 + i * l / 3, w * 0.5), (-2.0, 0, 0), 1.2, 3.8 - i * 0.2, tip=horn)
            for s in (1, -1):
                kid(q, (s * w * 0.5, -l + i * l / 3 + 0.4, 0.4), (0.25, 0, s * -0.16)).box(dark, -0.35, 0, -1.4, 0.7, 2.2, 2.6, s < 0)
        v = q.add(Part(f"f2_throat{int(w)}", (0, 0, -w * 0.56 - 0.15)))
        for i in range(3):
            v.box("vy_venom", -w * 0.16, -l + i * l / 3 + 0.15, -0.1, w * 0.32, 0.45, 0.4)
    head = n3.add(Part("head", (0, -5.0, -0.2), (-0.36, 0, 0)))
    head.box(sc, -3.1, -4.4, -3.8, 6.2, 5.0, 6.2)
    head.box(sc, -2.4, -5.0, -3.0, 4.8, 0.9, 5.0)
    head.box(sc, -3.7, -2.2, -2.6, 7.4, 2.6, 4.2)
    A.muzzle(head, {**W.face(sc, dark, nose=dark, tooth="tooth"), "nose": dark}, -3.4, 7.6, 5.2, 3.0, 3.4, 2.4, -2.9, nose=0.9, steps=4, tooth_n=6, fang_h=2.8, snarl=3)
    A.scutes(head, dark, -3.2, (-10.0, -4.4, 4), 1.8, 0.6, lean=0.1, spike=0.7, tipmat=horn)
    jaw = head.add(Part("jaw", (0, 0.4, -2.8)))
    A.lower_jaw(jaw, W.face(sc, dark, tooth="tooth", mouth="vy_venom"), 7.6, 4.6, 2.6, h=1.5, tooth_n=5, fang_h=2.2)
    for i in range(4):
        A.shard(jaw, horn, (0, 1.4, -6.2 + i * 1.7), (2.6, 0, 0), 0.8, 2.6 - i * 0.3)
    for side, s in (("l", 1), ("r", -1)):
        A.eye(head, s, (2.2, -2.7, -3.9), 1.7, 1.1, ("socket", "vy_eye"), yaw=0.55, tilt=0.42, brow=dark, slit="socket")
        for k, (at, rot, segs) in enumerate((((1.7, -4.4, 0.8), (-1.1, 0, 0.28), [(4.0, 1.9, 0, 0), (3.8, 1.5, 0.25, -0.1), (3.6, 1.1, 0.3, -0.1), (3.0, 0.7, 0.3, 0)]),
                                             ((2.8, -3.0, 1.4), (-1.35, 0, 0.75), [(3.2, 1.5, 0, 0), (3.0, 1.1, 0.3, -0.2), (2.6, 0.7, 0.3, -0.1)]),
                                             ((3.2, -0.6, 1.0), (-1.5, 0, 1.2), [(2.4, 1.1, 0, 0), (2.2, 0.8, 0.3, -0.2), (1.8, 0.5, 0.2, 0)]))):
            branch(head, s, horn, at, rot, segs, tip=cl, knots=dk(horn) if k == 0 else None)
        for i in range(3):
            A.shard(head, horn, (s * 3.5, -1.4 + i * 0.9, -1.2 + i * 0.9), (-1.3, 0, s * 1.1), 0.7, 2.2)
    for side, s in (("l", 1), ("r", -1)):
        skin_wing(body, side, s, (4.4, -9.4, -7.0), (10.6, 12.6, 13.0), sc, "vy_skin", cl, chord=16.0)
        w = body.children[-1]
        A.pauldron(body, s, (5.0, -10.2, -6.8), 5.6, 6.6, sc, dark, lames=3, tilt=0.4, h=1.8)
        v = w.add(Part(f"f2_vein_{side}", (0, -0.35, 1.6)))
        for i in range(4):
            sb(kid(v, (s * (1.4 + i * 2.5), 0, 0), (0, s * 0.18 * (-1) ** i, 0)), "vy_venom", s, -0.15, 0, 0, 0.3, 0.3, 7.4 - i % 2)
        p = A.named_leg(root, (f"leg_{side}",), (s * 4.2, 6.6, 6.4), s, 17.4 - 1.5,
                        [(-0.62, 0.42, 5.4, 3.4, 7.4, 3.8, sc), (0.72, 0.34, 3.2, 2.2, 3.6, 2.4, sc), (-0.16, 0.24, 2.2, 2.4, 2.4, 2.6, sc)])
        for i in range(4):
            kid(p[0], (s * 2.5, 0.6 + i * 1.5, -0.6), (0.1, 0, s * -0.15)).box(dark, -0.4, 0, -1.9 + i * 0.2, 0.8, 2.0, 3.8 - i * 0.4, s < 0)
        A.shard(p[1], horn, (0, 0.6, 1.2), (-2.2, 0, 0), 1.1, 3.4)
        A.paw(p[-1], s, 4.6, 5.6, sc, dark, cl, toes=3, h=1.5, cl=2.2)
        t = kid(p[-1], (0, 1.0, 1.4), (0, 0, 0))
        t.box(cl, -0.5, -0.4, 0, 1.0, 0.9, 2.4)
    end = W.scale_tail(body, sc, dark, bel, 8, 5.6, 6.2, (0, -5.8, 11.2), (-0.12, -0.10, -0.05, 0.02, 0.05, 0.06), spike=0.45, taper=0.72)
    hook = end.add(Part("sac", (0, 0, 5.2), (0.2, 0, 0)))
    hook.box(sc, -1.8, -1.7, 0, 3.6, 3.4, 3.6)
    hook.box("vy_venom", -1.95, -0.6, 0.9, 3.9, 1.2, 1.6)
    q = hook
    pv, r = (0, 0, 3.2), (0.35, 0, 0)
    for l, w in ((3.0, 1.8), (2.8, 1.3), (2.4, 0.8), (1.8, 0.4)):
        q = kid(q, pv, r)
        q.box(cl if w < 1.5 else horn, -w / 2, -w / 2, 0, w, w, l)
        pv, r = (0, 0, l - 0.2), (0.42, 0, 0)
    for s in (1, -1):
        for i in range(2):
            A.shard(hook, horn, (s * 1.7, -0.6 + i * 1.2, 1.6), (-1.3, 0, s * 1.0), 0.8, 3.0)
    return root


MOBS = [
    ("dawnantler", dawnantler, (128, 128), False, 6, 0),
    ("goldhide", goldhide, (128, 128), False, 6, 6),
    ("needlequeen", needlequeen, (128, 128), False, 6, 2),
    ("ninelamp", ninelamp, (128, 128), False, 6, -4),
    ("stormroc", stormroc, (128, 128), False, 4.5, 4),
    ("rime_jarl", rime_jarl, (128, 128), False, 5.5, 0),
    ("vyre", vyre, (128, 128), False, 4, 4),
]
