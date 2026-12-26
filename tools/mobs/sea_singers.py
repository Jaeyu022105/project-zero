"""The sirens of the Nordic sea stacks (DESIGN-DOCUMENT §36p).

Not run on its own: tools/mobs/wave.py imports this and appends MOBS to its own list, like myth_beasts.py.
The old story's bird-women, in our own look: a still porcelain face, a throat that glows through the skin when she
sings, gull wings worn like a cloak, and the gold of drowned crews round her neck. The face is a lid: the jaw under it
reaches from ear to ear. Form 2 is the hunt: the mask is cracked and the long teeth are out.
"""
from __future__ import annotations

import math

import wave as W
from mobmodel import Part
import anatomy as A
from anatomy import kid, sb, lock

W.MATS.update({
    "si_white": ((226, 232, 230), (250, 252, 250), (172, 184, 186), "feather", False),
    "si_grey": ((132, 152, 162), (168, 186, 194), (90, 108, 120), "feather", False),
    "si_teal": ((28, 104, 112), (64, 158, 160), (12, 60, 70), "feather", False),
    "si_ink": ((24, 34, 48), (48, 64, 82), (10, 16, 26), "feather", False),
    "si_skin": ((196, 214, 208), (222, 234, 228), (146, 170, 168), "skin", False),
    "si_mask": ((244, 240, 230), (255, 253, 248), (204, 198, 188), "smooth", False),
    "si_crack": ((40, 60, 70), (70, 96, 104), (20, 32, 40), "smooth", False),
    "si_hair": ((16, 46, 56), (38, 92, 98), (6, 22, 30), "fur", False),
    "si_weed": ((52, 104, 58), (90, 146, 78), (26, 60, 34), "leaf", False),
    "si_gold": ((222, 176, 66), (255, 226, 136), (150, 104, 30), "metal", False),
    "si_pearl": ((236, 232, 240), (255, 255, 255), (186, 180, 204), "smooth", False),
    "si_lip": ((150, 62, 78), (188, 96, 106), (102, 34, 50), "smooth", False),
    "si_maw": ((92, 16, 34), (140, 40, 54), (46, 6, 18), "slime", False),
    "si_tooth": ((238, 236, 222), (255, 255, 250), (184, 180, 160), "bone", False),
    "si_leg": ((196, 150, 74), (226, 188, 112), (136, 96, 40), "scale", False),
    "si_talon": ((34, 36, 42), (74, 78, 86), (14, 16, 20), "smooth", False),
    "si_eye": ((150, 255, 236), (240, 255, 252), (60, 200, 190), "eye", True),
    "si_song": ((120, 250, 226), (226, 255, 248), (50, 190, 180), "glass", True),
})


def wing(body, s, side):
    """A long gull's wing: white arm and coverts, a grey fan, ink-black fingertips. It lies along x; the game folds it."""
    w = body.add(Part(f"wing_{side}", (s * 2.6, -8.4, 1.5), (0, s * -0.10, 0)))
    sb(w, "si_white", s, -0.8, -0.8, -0.8, 6.8, 1.7, 1.8)
    sb(w, "si_white", s, 5.4, -0.65, -0.65, 6.6, 1.35, 1.5)
    for i in range(12):                                                       # flight feathers, longer toward the tip
        f = i / 11
        q = kid(w, (s * (0.6 + f * 10.6), 0.05 * (i % 2), 0.4), (-0.04, s * (0.02 + 1.12 * f ** 2.4), 0))
        l = 7.4 + 4.8 * math.sin(math.pi * (0.18 + f * 0.62))
        q.box("si_grey" if i % 2 else "si_white", -0.72, -0.16, 0, 1.44, 0.32, l * 0.74)
        q.box("si_ink" if f > 0.42 else "si_grey", -0.5, -0.13, l * 0.72, 1.0, 0.26, l * 0.28)
    for r, (n, l, m) in enumerate(((9, 5.0, "si_grey"), (8, 3.2, "si_teal"), (7, 2.0, "si_white"))):   # three rows of coverts
        for i in range(n):
            f = i / (n - 1)
            q = kid(w, (s * (0.2 + f * 10.8), -0.28 - r * 0.24, 0.1), (-0.10 - r * 0.05, s * (0.02 + 0.8 * f ** 2.2), 0))
            q.box(m if (i + r) % 3 else "si_white", -0.8, -0.16, 0, 1.6, 0.32, l)
    q = kid(w, (s * 11.6, 0, 0.2), (0, 0, 0))                                 # the wrist, with one hook and the longest quills
    for i in range(3):
        g = kid(q, (0, -0.06 * i, 0), (-0.03, s * (1.42 - i * 0.16), 0))
        g.box("si_ink", -0.55, -0.14, 0, 1.1, 0.28, 11.4 - i * 0.7)
    kid(q, (0, 0, -0.5), (0.5, s * -0.4, 0)).box("si_talon", -0.3, -0.3, -2.0, 0.6, 0.6, 2.2)


def siren():
    skin, sdk, hair, hdk = "si_skin", W.dk("si_skin"), "si_hair", W.dk("si_hair")
    root = Part("root")
    body = root.add(Part("body", (0, 11, 0), (0.06, 0, 0)))
    # ---- a slim trunk that goes over into down
    body.box(skin, -1.9, -4.6, -1.25, 3.8, 3.0, 2.6)
    body.box(skin, -2.6, -8.8, -1.6, 5.2, 4.4, 3.3)
    body.box("si_white", -2.4, -2.2, -1.7, 4.8, 3.2, 3.5)
    body.box("si_white", -2.9, -0.8, -2.0, 5.8, 2.6, 4.2)
    for r in range(4):                                                        # breast feathers in rows, from teal to white
        for i in range(5):
            o = i - 2 + (0.5 if r % 2 else 0) - (0.25 if r % 2 else 0)
            lock(body, ("si_teal", "si_grey", "si_white", "si_white")[r], (o * 1.05, -7.4 + r * 1.35, -1.75 - 0.05 * r), (-0.16, 0, -o * 0.07), 1.25, 2.4, 0.45)
    for s in (1, -1):
        for r in range(3):
            lock(body, ("si_teal", "si_grey", "si_white")[r], (s * 2.6, -7.0 + r * 1.6, -0.9 + r * 0.3), (0, 0, s * -0.12), 0.5, 2.8, 2.0)
    for r, (l, m) in enumerate(((9.6, "si_white"), (7.0, "si_grey"), (4.4, "si_teal"))):     # a long skirt of plumes, open in front
        n = 13 - r * 2
        for i in range(n):
            a = 0.55 + (2 * math.pi - 1.1) * i / (n - 1)
            q = kid(body, (-math.sin(a) * (2.7 + r * 0.25), -0.6 - r * 0.5, -math.cos(a) * (2.0 + r * 0.25)), (0.0, a, 0))
            k = l * (0.62 + 0.38 * math.sin((a - 0.2) / 2)) * (1.0 if i % 2 else 0.88)
            lock(q, m, (0, 0, 0), (-0.16 - r * 0.05, 0, 0), 1.5, k, 0.45, "si_ink" if r == 0 and i % 2 else None)
    for i in range(3):                                                        # tail plumes
        t = body.add(Part(f"tail{i}", ((i - 1) * 1.2, 0.8, 2.0), (-0.75, (i - 1) * 0.22, 0)))
        t.box("si_white" if i == 1 else "si_grey", -0.9, -0.2, 0, 1.8, 0.4, 7.4)
        t.box("si_ink", -0.6, -0.16, 7.2, 1.2, 0.32, 2.6)
    # ---- what she took from the drowned: a collar of coins, an anchor pin, a string of pearls
    for i in range(9):
        a = -1.25 + i * 2.5 / 8
        q = kid(body, (math.sin(a) * 2.5, -7.9 + math.cos(a) * 0.9, -1.55 - math.cos(a) * 0.45), (-0.1, -a * 0.5, 0))
        q.box("si_gold", -0.42, 0, -0.18, 0.84, 0.95, 0.3)
        if i % 2 == 0:
            q.box("si_gold", -0.3, 0.9, -0.16, 0.6, 0.8, 0.25)
    for i in range(7):
        a = -1.0 + i * 2.0 / 6
        body.box("si_pearl", math.sin(a) * 2.2 - 0.28, -6.6 + math.cos(a) * 1.7 - 0.3, -2.25, 0.56, 0.56, 0.5)
    # ---- neck with the glowing throat
    neck = body.add(Part("neck", (0, -8.6, 0), (0, 0, 0)))
    neck.box(skin, -0.95, -2.2, -0.95, 1.9, 2.6, 1.9)
    neck.add(Part("sac", (0, -0.9, -0.95))).box("si_song", -0.6, -0.8, -0.18, 1.2, 1.7, 0.4)
    for s in (1, -1):
        for i in range(3):
            sb(neck, "si_song", s, 0.92, -1.7 + i * 0.75, -0.6, 0.16, 0.4, 1.1)
    head = neck.add(Part("head", (0, -1.7, 0)))
    head.box(skin, -2.05, -4.9, -1.9, 4.1, 3.4, 4.1)
    head.box("si_maw", -1.8, -1.9, -1.8, 3.6, 0.8, 3.4)
    # the mask: brow, cheeks and nose of porcelain, a dark seam under it
    head.box("si_mask", -2.1, -4.7, -2.25, 4.2, 1.5, 0.5)
    head.box("si_mask", -1.8, -5.2, -2.05, 3.6, 0.7, 0.5)
    for s in (1, -1):
        sb(head, "si_mask", s, 0.35, -2.5, -2.25, 1.75, 0.95, 0.5)
        sb(head, "si_mask", s, 1.75, -3.4, -2.2, 0.4, 1.2, 1.6)
        A.eye(head, s, (1.05, -2.95, -2.05), 1.25, 0.62, ("si_crack", "si_eye"), yaw=0.10, tilt=0.16, brow="si_mask", deep=0.4, blink="si_mask")
        sb(kid(head, (s * 1.05, -2.35, -2.3), (0, 0, s * 0.1)), "si_teal", s, -0.12, 0, -0.06, 0.26, 0.9, 0.14)       # a painted tear
        for i in range(4):                                                                                             # upper teeth behind the lip
            sb(head, "si_tooth", s, 0.12 + i * 0.44, -1.62, -1.95 + i * 0.12, 0.3, 0.75 - 0.08 * i, 0.3)
    head.box("si_mask", -0.4, -3.5, -2.7, 0.8, 1.7, 0.7)
    head.box("si_lip", -0.75, -1.85, -2.4, 1.5, 0.32, 0.4)
    jaw = head.add(Part("jaw", (0, -1.5, 0.9)))
    jaw.box("si_mask", -1.75, 0.1, -3.1, 3.5, 0.95, 1.3)
    jaw.box("si_mask", -1.1, 0.75, -3.2, 2.2, 0.6, 1.2)
    jaw.box("si_lip", -0.65, -0.08, -3.3, 1.3, 0.34, 0.4)
    jaw.box(skin, -1.9, 0.05, -2.0, 3.8, 0.95, 2.4)
    jaw.box("si_maw", -1.5, -0.12, -2.7, 3.0, 0.3, 2.9)
    for s in (1, -1):
        for i in range(5):
            sb(jaw, "si_tooth", s, 0.3 + min(i, 3) * 0.36, -0.55 - 0.1 * (i % 2), -2.85 + i * 0.5, 0.26, 0.75, 0.26)
    # ---- the hunt: cracks across the mask and teeth that no longer fit behind it
    f2 = head.add(Part("f2_teeth", (0, 0, 0)))
    for x, y, h, r in ((-1.5, -4.6, 1.8, 0.5), (0.7, -4.9, 1.4, -0.4), (1.5, -2.4, 0.9, 0.7), (-1.3, -2.4, 0.9, -0.5)):
        kid(f2, (x, y, -2.32), (0, 0, r)).box("si_crack", -0.1, 0, -0.06, 0.2, h, 0.2)
    for s in (1, -1):
        for i in range(3):
            A.fang(f2, "si_tooth", (s * (0.45 + i * 0.6), -1.6, -2.35 + i * 0.25), 1.9 - i * 0.35, 0.34, (0.12, 0, s * -0.06))
    # ---- hair: wet, to the hips, with weed, pearls and a gold comb
    head.box(hair, -2.3, -5.6, -1.9, 4.6, 1.2, 4.4)
    head.box(hair, -2.35, -4.8, 0.2, 4.7, 3.6, 2.2)
    for s in (1, -1):
        for i in range(3):
            lock(head, hair if i % 2 else hdk, (s * (0.5 + i * 0.7), -5.4, -2.05 + i * 0.1), (-0.05, 0, s * (-0.75 + i * 0.24)), 0.9, 2.6 + i * 0.7, 0.45)
        for i in range(4):
            lock(head, hdk if i % 2 else hair, (s * 2.25, -4.9, -1.5 + i * 0.95), (0.04 * i, 0, s * (-0.10 - 0.03 * i)), 0.65, 8.2 + i * 1.3, 1.1)
        lock(head, "si_weed", (s * 2.5, -4.4, -0.4), (0.08, 0, s * -0.14), 0.4, 7.4, 0.7)
        for i in range(3):
            head.box("si_pearl", s * 2.55 - 0.25, -3.9 + i * 1.5, -1.5, 0.5, 0.5, 0.5)
    for r in range(3):
        for i in range(6 - r % 2):
            o = i - (5 - r % 2) / 2
            lock(head, hair if (i + r) % 2 else hdk, (o * 0.78, -5.0 + r * 1.2, 2.0 + r * 0.25), (0.16 + r * 0.05, 0, -o * 0.05), 0.95, 12.4 - abs(o) * 0.9 - r * 1.3, 0.6)
    lock(head, "si_weed", (0.9, -4.0, 2.7), (0.26, 0, -0.08), 0.5, 10.4, 0.35)
    comb = kid(head, (0, -5.4, 0.4), (-0.28, 0, 0))
    comb.box("si_gold", -2.0, -0.7, -0.3, 4.0, 0.7, 0.6)
    for i in range(7):
        comb.box("si_gold", -1.85 + i * 0.56, -1.5 - 0.7 * math.cos((i - 3) * 0.42), -0.16, 0.34, 1.5, 0.32)
    comb.box("si_pearl", -0.4, -1.1, -0.55, 0.8, 0.8, 0.4)
    # ---- arms that hold themselves out to you
    for side, s in (("l", 1), ("r", -1)):
        a = body.add(Part(f"arm_{side}", (s * 2.9, -8.1, -0.2), (-0.25, 0, s * -0.16)))
        A.limb(a, skin, 4.6, 1.5, 1.15, s=s)
        for i in range(4):
            lock(a, "si_white" if i % 2 else "si_teal", (s * 0.3, -0.5 + i * 0.7, 0.5 - (i % 2) * 0.9), (0.1, 0, s * -0.2), 1.0, 2.4, 0.4)
        b = kid(a, (0, 4.4, 0), (-0.55, 0, 0))
        A.limb(b, skin, 4.0, 1.15, 0.85, s=s)
        A.cuff(b, s, "si_gold", "si_gold", 2.7, 0.8, 1.35, ridge_=False)
        for i in range(4):
            lock(b, "si_grey" if i % 2 else "si_white", (0, 0.4 + i * 0.7, 0.5), (0.5, 0, 0), 0.7, 2.6, 0.35)
        A.hand(kid(b, (0, 3.9, 0), (-0.15, 0, 0)), s, 1.0, skin, "si_talon", fl=1.7, curl=0.2, palm=1.2, claw=1.1)
        wing(body, s, side)
        p = A.named_leg(root, (f"leg_{side}",), (s * 1.45, 11.6, 0.2), s, 12.4,
                        [(-0.42, 0.38, 2.5, 1.6, 2.9, 1.8, "si_white"), (0.62, 0.34, 1.1, 0.85, 1.2, 0.95, "si_leg"), (-0.25, 0.28, 0.85, 0.85, 0.95, 0.9, "si_leg")])
        for i in range(5):
            lock(p[0], "si_grey" if i % 2 else "si_white", (s * (i - 2) * 0.55, 0.8 + (i % 2) * 0.9, 1.0 if i % 2 else -1.1), (0.25 if i % 2 else -0.1, 0, 0), 1.0, 3.6, 0.45)
        A.bird_foot(p[-1], s, 3.2, "si_leg", "si_talon", w=0.9)
    return root


MOBS = [("siren", siren, (128, 128), False, 8, 8)]
