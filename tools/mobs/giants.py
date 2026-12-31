"""The giants of the Nordic islands (DESIGN-DOCUMENT §36r): frost giant, fire giant and Polyphemus the Cyclops.

Not run on its own: tools/mobs/wave.py imports this and appends MOBS to its own list, like gods.py.
Built low and wide where the gods stand tall: long arms, small heads sunk between the shoulders, bodies grown over with
what they live in. Parts named f2_* show in the second half of a fight.
"""
from __future__ import annotations

import math

import wave as W
import anatomy as A
from anatomy import kid, lock, sb
from den_beasts import fur_collar
from den_beasts_2 import LR, arm_of, blob, drum
from gods import grip, torso
from mobmodel import Part
from myth_beasts import ring

W.MATS.update({
    "gi_frost": ((122, 150, 176), (164, 192, 214), (78, 102, 132), "skin", False),
    "gi_rime": ((206, 224, 238), (246, 252, 255), (156, 184, 210), "fur", False),
    "gi_ice": ((150, 204, 238), (226, 246, 255), (92, 150, 204), "crystal", False),
    "gi_icelit": ((140, 224, 255), (238, 252, 255), (70, 170, 236), "crystal", True),
    "gi_pelt": ((112, 98, 88), (154, 138, 124), (68, 58, 52), "fur", False),
    "gi_hide": ((84, 70, 60), (118, 100, 86), (50, 40, 36), "leather", False),
    "gi_tusk": ((214, 206, 184), (242, 238, 224), (152, 142, 118), "bone", False),
    "gi_char": ((58, 48, 50), (92, 78, 78), (32, 26, 30), "skin", False),
    "gi_crust": ((44, 38, 42), (78, 70, 74), (22, 18, 22), "rock", False),
    "gi_magma": ((255, 122, 32), (255, 222, 120), (206, 56, 16), "flame", True),
    "gi_iron": ((74, 66, 68), (118, 106, 106), (42, 36, 40), "metal", False),
    "gi_brass": ((178, 118, 54), (232, 176, 96), (112, 68, 30), "metal", False),
    "gi_red": ((116, 32, 26), (158, 54, 40), (70, 16, 16), "cloth", False),
    "gi_clay": ((176, 132, 100), (208, 166, 132), (128, 90, 68), "skin", False),
    "gi_wool": ((214, 204, 182), (242, 236, 220), (168, 154, 130), "wool", False),
    "gi_hair": ((66, 50, 40), (98, 78, 62), (38, 28, 24), "fur", False),
    "gi_white": ((236, 230, 214), (255, 252, 242), (200, 186, 170), "smooth", False),
    "gi_iris": ((206, 150, 44), (248, 206, 104), (142, 90, 24), "eye", False),
    "gi_wood": ((104, 78, 54), (144, 112, 80), (62, 44, 30), "grain", False),
    "gi_moss": ((86, 108, 58), (124, 146, 80), (54, 72, 38), "moss", False),
})


def big_arm(e, side, s, aw, skin):
    """Knots of muscle, an elbow and a hand big enough for a cart."""
    f = e[f"fore_{side}"]
    blob(f, skin, 0, -0.2, 0.3, aw * 0.56)
    f.box(skin, -aw * 0.5, 1.2, -aw * 0.54, aw, aw * 0.9, aw * 1.05, s < 0)
    f.box(W.dk(skin), -aw * 0.40, aw * 1.0, -aw * 0.58, aw * 0.8, aw * 0.5, aw * 0.3, s < 0)


def big_foot(e, side, s, lw, skin, nail):
    ft = e[f"leg_{side}"]
    ft.box(skin, -lw * 0.5, -1.9, -lw * 0.45, lw, 1.9, lw * 1.0, s < 0)
    ft.box(skin, -lw * 0.55, -1.5, -lw * 1.05, lw * 1.1, 1.5, lw * 0.75, s < 0)
    for i in range(4):
        x = s * (-lw * 0.41 + i * lw * 0.27)
        w = lw * (0.28 if i else 0.34)
        ft.box(skin, x - w / 2, -1.25, -lw * 1.36 + i * 0.14, w, 1.25, lw * 0.4)
        ft.box(nail, x - w * 0.3, -1.3, -lw * 1.42 + i * 0.14, w * 0.6, 0.5, 0.5)


def heavy(leg, th, tw, td, arm, aw, skin, lower, lean, lw):
    """A body with a belly, a hump and thick thighs. The head hangs in front of the shoulders."""
    root, body, head, e = W.person(leg, th, tw, td, arm, aw, skin, lower, lean=lean, lw=lw)
    torso(body, tw, th, td, skin)
    sd = W.dk(skin)
    A.barrel(body, skin, tw * 0.84, th * 0.46, td * 1.12, 0, -th * 0.27, -td * 0.62)
    body.box(sd, -tw * 0.30, -th * 0.10, -td * 0.70, tw * 0.6, 1.0, 0.8)
    q = kid(body, (0, -th * 0.86, td * 0.34), (0.28, 0, 0))
    A.barrel(q, skin, tw * 0.74, th * 0.40, td * 0.5, 0, 0, -td * 0.1)
    for i in range(5):
        kid(q, (0, -th * 0.16 + i * th * 0.085, td * 0.42), (0.1, 0, 0)).box(sd, -0.8, 0, -0.4, 1.6, 0.9, 0.9)
    head.pivot = (0, -th * 0.90, -td * 0.46)
    drum(head, skin, 2.7, -1.6, 3.0)
    return root, body, head, e


# ----------------------------------------------------------------------------------------------- the frost giant
def frost_giant():
    """Blue-grey hide, a beard and hair of hanging ice, a mammoth's pelt over one shoulder with the tusks still on it, and
    a club that is a piece of glacier frozen round a tree trunk. In the second half the ice grows out of its back."""
    sk, sd, rime, ice, lit, pelt, hide, tusk = "gi_frost", W.dk("gi_frost"), "gi_rime", "gi_ice", "gi_icelit", "gi_pelt", "gi_hide", "gi_tusk"
    root, body, head, e = heavy(12.6, 19, 17.6, 10.4, 20.0, 6.0, sk, sk, 0.13, 6.4)
    A.belt(body, hide, tusk, 16.4, 11.0, -3.2, 2.2)
    A.skirt(body, pelt, 16.4, 10.6, -1.6, 9.2, 7, lean=-0.10, alt=W.dk(pelt), rag=0.3, flare=0.06)
    for i in range(12):
        a = i * math.pi / 6
        lock(body, rime, (math.sin(a) * 8.4, -1.0, math.cos(a) * 5.6), (math.cos(a) * 0.2, 0, -math.sin(a) * 0.2), 1.5, 4.0 + (i * 5 % 3), 0.8)
    # the pelt: over the left shoulder, down the back, tusks curling round the chest
    fur_collar(body, -18.0, 23, 14.6, 18, 7.0, (pelt, W.dk(pelt)))
    for n, s in LR:
        c = body.add(Part(f"coat_{n}", (s * 4.2, -17.5, 6.2), (0.16, 0, s * -0.05)))
        A.drape(c, pelt, 9.0, 20.0, 6, alt=W.dk(pelt), t=0.9, rag=0.3, seed=21 + s, fold=0.9)
        for r in range(3):
            for i in range(5):
                lock(c, pelt if (i + r) % 2 else W.dk(pelt), (s * (-3.4 + i * 1.7), 1.0 + r * 4.6, 0.7), (0.22, 0, 0), 2.0, 5.6 + (i * 3 % 4) * 0.5, 1.0)
    A.horn(body, 1, tusk, (8.0, -15.0, -5.4), (1.25, 0.35, 0.1), [(4.4, 2.1, 0, 0), (4.0, 1.8, 0.35, -0.5), (3.6, 1.4, 0.3, -0.6), (3.0, 0.9, 0.2, -0.5)], W.dk(tusk))
    A.horn(body, -1, tusk, (8.0, -15.0, -5.4), (1.25, 0.35, 0.1), [(4.0, 2.1, 0, 0), (3.2, 1.8, 0.35, -0.5), (1.4, 1.5, 0.2, -0.3)], W.dk(tusk))      # one broken off
    # head
    head.box(sk, -3.7, -7.4, -4.2, 7.4, 7.0, 7.4)
    head.box(sd, -3.9, -5.9, -4.7, 7.8, 1.3, 1.4)
    A.human_face(head, {"skin": sk, "dark": sd, "socket": "socket", "eye": lit, "lip": sd, "brow": rime, "tooth": tusk}, 7.4, 7.4, 7.4, z=-4.2, nose=1.7, tilt=0.3, eye_w=1.4, eye_h=0.8, ears=1.2)
    for s in (1, -1):                                                        # low tusks out of the under jaw
        A.fang(head, tusk, (s * 1.9, -1.2, -4.6), 1.8, 0.8, (0.1, 0, s * 0.2), up=True)
        kid(head, (s * 1.7, -5.7, -4.7), (0, 0, s * -0.22)).box(rime, -1.4, -0.6, -0.5, 2.8, 1.0, 0.9)
    jaw = head.add(Part("jaw", (0, -1.2, -3.6), (0, 0, 0)))
    for r, (n, l, zz) in enumerate(((9, 7.6, 1.0), (7, 9.4, 0.1), (5, 8.0, -0.7))):
        for i in range(n):
            o = i - (n - 1) / 2
            m = rime if (i + r) % 3 else ice
            lock(jaw, m, (o * 0.98, -abs(o) * 0.55, zz + abs(o) * 0.55), (-0.10, 0, -o * 0.05), 1.4, l * (1 - 0.10 * abs(o)), 1.1, tip=ice)
    hair = head.add(Part("mane", (0, -6.6, 1.4), (0.12, 0, 0)))
    for r in range(2):
        for i in range(9):
            a = (i - 4) * 0.36
            lock(hair, rime if (i + r) % 3 else ice, (math.sin(a) * 3.7, r * 0.8 - 0.4, math.cos(a) * 2.4 - 1.2), (0.25 + r * 0.1, 0, -a * 0.25), 1.8, 9.4 - r * 2.0 + (i % 3), 1.1, tip=ice)
    for i in range(7):                                                       # a crown nobody made: it froze there
        a = (i - 3) * 0.42
        A.shard(head, ice, (math.sin(a) * 3.4, -7.0, -math.cos(a) * 2.4 - 0.6), (0.18, 0, a * 0.35), 1.1, 2.4 + (3 - abs(i - 3)) * 0.8, lit if i == 3 else rime)
    for side, s in LR:
        a, f, w = arm_of(body, side), e[f"fore_{side}"], e[f"arm_{side}"]
        big_arm(e, side, s, 6.0, sk)
        for i in range(5):                                                   # ice on the shoulders and hanging from the elbows
            A.shard(a, ice if i % 2 else rime, (s * (0.6 + i * 0.4), -1.0 + abs(i - 2) * 0.5, -2.6 + i * 1.3), (-0.3 + i * 0.15, 0, s * (0.5 + i * 0.07)), 1.3, 3.2 + (i * 7 % 3), rime)
            lock(f, ice, (s * 0.4 * (i - 2), 1.0, 2.6 - abs(i - 2) * 0.3), (0.25, 0, 0), 0.9, 3.4 + (i % 3), 0.8)
        A.cuff(f, s, hide, tusk, 4.0, 3.2, 6.2, 6.2)
        big_foot(e, side, s, 6.4, sk, "gi_ice")
        for i in range(8):
            t = i * math.pi / 4
            lock(e[f"shin_{side}"], pelt if i % 2 else W.dk(pelt), (math.sin(t) * 2.7, 0.2, math.cos(t) * 2.7), (math.cos(t) * 0.18, 0, -math.sin(t) * 0.18), 2.2, 4.4, 0.9)
    A.hand(e["arm_l"], 1, 6.0, sk, "gi_ice", fl=4.4, curl=0.45, palm=3.6)
    A.fist(e["arm_r"], -1, 6.2, sk, sd, y=0.4, h=4.6)
    h = e["arm_r"].add(Part("hand_r", (0, 2.8, 0), (1.05, 0, 0)))
    grip(h, "gi_wood", hide, -10.0, 6.4, 1.3, 3.0)
    for i, (y, r) in enumerate(((-11.0, 2.6), (-14.4, 3.5), (-18.2, 4.2), (-22.0, 3.6), (-24.8, 2.4))):
        q = kid(h, (0, y, 0), (0.06 * (-1) ** i, i * 0.55, 0.05))
        A.rock(q, ice, -r, -2.3, -r, 2 * r, 4.6, 2 * r, 0.2)
        q.box(rime, -r * 0.8, -2.5, -r * 0.8, 1.6 * r, 0.8, 1.6 * r)
    for i in range(11):
        a, y = i * 2.4, -12.0 - i * 1.15
        A.shard(h, ice if i % 3 else lit, (math.sin(a) * 3.2, y, math.cos(a) * 3.2), (math.cos(a) * -1.25, 0, math.sin(a) * 1.25), 1.4, 4.0 + i % 3, rime)
    kid(h, (0, -18, 0)).box("gi_wood", -1.1, -9.0, -1.1, 2.2, 10.0, 2.2)
    ed = body.add(Part("f2_edge", (0, -15.0, 5.4)))
    for i in range(9):
        o = i - 4
        A.shard(ed, lit if i % 2 else ice, (o * 1.7, abs(o) * 0.9, 0), (0.75 + 0.05 * abs(o), 0, o * 0.17), 2.0, 9.5 - abs(o) * 1.1, rime)
    arm_of(body, "r").rot, arm_of(body, "l").rot = (-0.30, 0, 0.16), (-0.12, 0, -0.20)
    return root


# ----------------------------------------------------------------------------------------------- the fire giant
def fire_giant():
    """Skin like cooling lava with the glow in its cracks, a burning beard, an apron and pauldrons of smith's iron, horns of
    black glass, and a cleaver as long as a boat, fresh from the fire. In the second half the whole blade burns."""
    sk, sd, crust, mag, iron, brass, red = "gi_char", W.dk("gi_char"), "gi_crust", "gi_magma", "gi_iron", "gi_brass", "gi_red"
    root, body, head, e = heavy(13.4, 18.4, 17.0, 9.8, 19.4, 5.7, sk, sk, 0.10, 6.0)
    for i, (x, y, r, l) in enumerate(((-4.6, -15.6, 0.5, 4.0), (-2.2, -12.4, -0.6, 3.6), (3.4, -14.8, -0.4, 4.4), (5.2, -11.4, 0.5, 3.0), (0.6, -16.6, 0.2, 2.6),
                                      (-5.6, -10.0, -0.2, 2.8), (1.8, -9.2, 0.8, 2.6))):   # cracks over breast and belly
        for z, rx in ((-5.55 - (1.1 if y > -13 else 0), 0), (5.0, 0)):
            q = kid(body, (x, y, z), (rx, 0, r))
            q.box(mag, -0.35, 0, -0.35, 0.7, l, 0.7)
            kid(q, (0, l, 0), (0, 0, -r * 2.1)).box(mag, -0.28, -0.1, -0.32, 0.56, l * 0.6, 0.64)
    for i in range(16):                                                      # plates of crust over the back and flanks
        a = 0.9 + i * 0.29
        y = -16.4 + (i * 5 % 7) * 1.9
        kid(body, (math.sin(a) * 7.8, y, -math.cos(a) * 5.0), (0, -a, 0.1 * (-1) ** i)).box(crust, -1.7, -1.4, -0.9, 3.4, 3.0, 1.4)
    A.belt(body, iron, brass, 16.0, 11.0, -3.4, 2.4)
    A.skirt(body, red, 15.6, 10.2, -1.6, 9.6, 6, lean=-0.08, alt=W.dk(red), rag=0.3, hem=None)
    ap = kid(body, (0, -2.0, -6.4), (-0.10, 0, 0))                                # the smith's apron: rows of iron scales
    for r in range(5):
        for i in range(5 - r // 2):
            o = i - (4 - r // 2) / 2
            kid(ap, (o * 2.3, r * 1.9, -0.1 * r), (0.10, 0, 0)).box(iron if (i + r) % 2 else W.dk(iron), -1.15, 0, -0.4, 2.3, 2.6, 0.7)
        ap.box(brass, -5.2 + r * 0.55, r * 1.9 - 0.2, -0.6 - 0.1 * r, 10.4 - r * 1.1, 0.4, 0.5)
    # head
    head.box(sk, -3.6, -7.2, -4.0, 7.2, 6.8, 7.2)
    A.human_face(head, {"skin": sk, "dark": sd, "socket": "socket", "eye": mag, "lip": sd, "brow": crust, "tooth": "gi_tusk"}, 7.2, 7.2, 7.2, z=-4.0, nose=1.5, tilt=0.42, eye_w=1.4, ears=1.1)
    head.box(crust, -3.9, -6.1, -4.6, 7.8, 1.4, 1.5)
    head.box(mag, -2.0, -0.95, -4.25, 4.0, 0.5, 0.5)
    for n, s in LR:
        w = head.add(Part(f"horn_{n}", (s * 3.0, -6.2, -0.6)))
        A.horn(w, s, crust, (0, 0, 0), (0.35, 0, 0.95), [(3.6, 2.6, 0, 0), (3.4, 2.1, -0.25, -0.45), (3.2, 1.6, -0.35, -0.5), (2.8, 1.0, -0.3, -0.4)], mag, bands=mag)
    jaw = head.add(Part("jaw", (0, -1.0, -3.4), (0, 0, 0)))
    for r, (n, l, zz) in enumerate(((9, 5.4, 1.0), (7, 7.4, 0.1), (5, 6.0, -0.7))):
        for i in range(n):
            o = i - (n - 1) / 2
            lock(jaw, crust if (i + r) % 3 == 0 else mag, (o * 0.95, -abs(o) * 0.55, zz + abs(o) * 0.55), (-0.18, 0, -o * 0.10), 1.3, l * (1 - 0.10 * abs(o)), 1.0, tip=mag)
    hair = head.add(Part("mane", (0, -6.4, 1.0), (0.1, 0, 0)))
    for i in range(11):
        a = (i - 5) * 0.34
        lock(hair, mag if i % 3 else crust, (math.sin(a) * 3.2, -0.4, math.cos(a) * 2.2 - 1.0), (-0.85 - (i % 2) * 0.25, 0, a * 0.35), 1.6, 5.4 + (i * 4 % 3), 1.0, tip=mag, up=True)
    for side, s in LR:
        a, f = arm_of(body, side), e[f"fore_{side}"]
        big_arm(e, side, s, 5.7, sk)
        A.pauldron(a, s, (0.4, -1.4, 0), 8.0, 8.4, iron, brass, lames=3, tilt=0.24, h=2.5)
        for i in range(3):
            A.shard(a, crust, (s * (0.4 + i * 1.6), -2.8 + i * 0.5, 0), (0, 0, s * (0.2 + i * 0.35)), 1.6, 3.6 - i * 0.6, mag)
        A.cuff(f, s, iron, brass, 3.4, 4.6, 6.4, 6.6)
        for i in range(3):
            kid(f, (s * -1.0 + i * s, 0.4, -3.1), (0, 0, 0.5 * (-1) ** i)).box(mag, -0.3, 0, -0.3, 0.6, 2.8, 0.6)
        A.boot(e[f"leg_{side}"], s, 6.4, 9.0, iron, brass, h=5.0)
        for i in range(2):
            kid(e[f"shin_{side}"], (s * (i - 0.5) * 2, 0.2, -2.9), (0, 0, 0.3)).box(mag, -0.3, 0, -0.3, 0.6, 2.4, 0.6)
    A.hand(e["arm_l"], 1, 5.8, sk, crust, fl=4.2, curl=0.45, palm=3.4)
    A.fist(e["arm_r"], -1, 6.0, iron, W.dk(iron), y=0.4, h=4.4)
    h = e["arm_r"].add(Part("hand_r", (0, 2.6, 0), (1.05, 0, 0)))
    grip(h, "gi_wood", red, -4.0, 6.6, 1.05, 2.6)
    blob(h, brass, 0, 7.4, 0, 1.7)
    h.box(iron, -1.5, -5.6, -4.8, 3.0, 1.8, 9.6)
    h.box(brass, -1.7, -5.0, -5.4, 3.4, 0.7, 10.8)
    for i in range(7):                                                       # a blade of thick plates, broad at the end
        y, w = -8.8 - i * 3.3, 4.4 + i * 0.55
        h.box(iron if i % 2 else W.dk(iron), -0.75, y, -w * 0.45, 1.5, 3.4, w)
        h.box(mag, -0.42, y, -w * 0.45 - 1.0, 0.84, 3.4, 1.1)                     # the edge, still hot
        h.box(crust, -0.95, y + 0.6, w * 0.55 - 1.5, 1.9, 1.7, 1.5)
        if i % 2 == 0:
            kid(h, (0, y + 1.6, 0), (0.6, 0, 0)).box(mag, -0.85, -0.3, -1.5, 1.7, 0.6, 3.0)
    kid(h, (0, -29.6, 0.8), (0.55, 0, 0)).box(iron, -0.7, -2.2, -3.6, 1.4, 4.4, 5.4)
    ed = h.add(Part("f2_edge", (0, -8, 0)))
    for i in range(12):
        lock(ed, mag, (0, -i * 1.8, -3.2 + (i % 2) * 5.6), (0.5 if i % 2 == 0 else -0.5, 0, 0.12 * (-1) ** i), 1.4, 5.0 + (i * 3 % 4), 0.8, up=True)
    arm_of(body, "r").rot, arm_of(body, "l").rot = (-0.30, 0, 0.14), (-0.12, 0, -0.20)
    return root


# ----------------------------------------------------------------------------------------------- Polyphemus
def polyphemus():
    """The shepherd with one eye: sun-browned, bow-legged, wrapped in fleeces, a horn of the herd at his hip and an uprooted
    pine for a crook. The eye is as wide as a cartwheel. f2_bandage: his hand-wide rag once it has been put out."""
    sk, sd, wool, hair, wood, hide, tusk = "gi_clay", W.dk("gi_clay"), "gi_wool", "gi_hair", "gi_wood", "gi_hide", "gi_tusk"
    root, body, head, e = heavy(11.6, 19.6, 19.0, 11.6, 21.0, 6.6, sk, sk, 0.15, 6.8)
    for i in range(14):                                                      # hair on his chest
        lock(body, hair, (((i * 7) % 9 - 4) * 1.3, -16.4 + (i % 5) * 1.5, -6.0 - (0.9 if i % 5 > 2 else 0)), (-0.12, 0, 0.1 * (-1) ** i), 1.2, 2.6, 0.6)
    A.belt(body, hide, tusk, 18.0, 12.4, -3.4, 2.0)
    for r in range(3):                                                       # a kilt of fleeces, layer over layer
        for i in range(16):
            a = (i + r * 0.5) * math.pi / 8
            lock(body, wool if (i + r) % 3 else W.dk(wool), (math.sin(a) * 8.8, -2.2 + r * 2.6, math.cos(a) * 6.0), (math.cos(a) * 0.16, a, -math.sin(a) * 0.16), 3.6, 5.0 + (i % 3) * 0.7, 1.5)
    for r in range(3):                                                       # one more over the left shoulder
        for i in range(8):
            f = i / 7
            lock(body, wool if (i + r) % 2 else W.dk(wool), (9.0 - f * 13.0, -20.2 + f * 9.0 + r * 1.9, -6.4 - 0.4 * math.sin(f * 3)), (-0.15, 0, 0.5), 2.8, 4.2, 1.2)
            lock(body, wool if (i + r) % 2 else W.dk(wool), (9.0 - f * 13.0, -20.2 + f * 9.0 + r * 1.9, 7.2), (0.15, 0, 0.5), 2.8, 4.2, 1.2)
    A.horn(body, -1, tusk, (8.6, -1.0, -4.0), (2.4, 0.3, 0.5), [(3.2, 2.2, 0, 0), (3.0, 1.8, 0.4, 0.2), (2.6, 1.2, 0.4, 0.2)], hide, bands=hide)
    # head: one eye, a flat nose, a great underlip
    head.box(sk, -4.4, -8.6, -4.8, 8.8, 8.0, 8.4)
    head.box(sk, -3.6, -9.6, -4.0, 7.2, 1.4, 6.8)
    A.eye(head, 1, (0, -5.6, -4.8), 4.6, 3.4, ("socket", "gi_white"), yaw=0, tilt=0, deep=0.7, brow=None)
    ir = head.add(Part("core", (0, -5.6, -5.6)))
    ir.box("gi_iris", -1.2, -1.2, -0.2, 2.4, 2.4, 0.6)
    ir.box("eye_black", -0.55, -0.75, -0.4, 1.1, 1.5, 0.5)
    ir.box("gi_white", 0.25, -0.95, -0.5, 0.45, 0.45, 0.4)
    for s in (1, -1):                                                        # heavy brow in two halves, lids, cheeks, ears
        q = kid(head, (s * 0.2, -8.0, -5.4), (0.12, s * -0.10, s * 0.16))
        q.box(sd, 0 if s > 0 else -4.2, -0.9, -0.5, 4.2, 1.9, 1.8, s < 0)
        for i in range(5):
            lock(q, hair, (s * (0.5 + i * 0.85), -0.2, -0.5), (-0.5, 0, s * -0.5), 1.0, 2.2, 0.7)
        q = kid(head, (s * 2.9, -3.2, -4.8), (0.1, s * -0.35, s * 0.25))
        q.box(sk, -1.7, -0.7, -0.7, 3.4, 1.7, 1.6, s < 0)
        er = kid(head, (s * 4.4, -5.0, -0.6), (0, s * -0.5, s * 0.1))
        sb(er, sk, s, -0.2, -1.6, -0.6, 1.0, 3.6, 2.2)
        sb(er, sd, s, 0.7, -0.9, -0.2, 0.3, 2.0, 1.2)
        ring(kid(er, (s * 0.9, 2.4, 0.4), (0, math.pi / 2, 0)), "gi_brass", 0.8, 6, (0.4, 0.4, 0.4))
    n = kid(head, (0, -3.9, -4.9), (-0.2, 0, 0))
    n.box(sk, -1.1, 0, -1.2, 2.2, 1.6, 1.5)
    n.box(sd, -1.8, 0.8, -1.5, 3.6, 1.1, 1.8)
    head.box("lip", -2.6, -1.9, -5.2, 5.2, 0.6, 0.8)
    jaw = head.add(Part("jaw", (0, -1.6, -3.2), (0, 0, 0)))
    jaw.box(sk, -3.2, 0.2, -2.4, 6.4, 2.2, 3.6)
    jaw.box("lip", -2.7, -0.1, -2.7, 5.4, 0.7, 1.0)
    for x, l in ((-2.0, 1.1), (-0.7, 0.8), (0.9, 1.3), (2.1, 0.9)):
        jaw.box(tusk, x - 0.4, -l, -2.4, 0.8, l + 0.2, 0.7)
    for r, (k, l, zz) in enumerate(((9, 4.4, 0.4), (7, 5.2, -0.8), (5, 4.2, -1.8))):
        for i in range(k):
            o = i - (k - 1) / 2
            lock(jaw, hair if (i + r) % 3 else W.dk(hair), (o * 0.95, 1.7 - abs(o) * 0.3, zz + abs(o) * 0.4), (-0.12, 0, -o * 0.08), 1.4, l * (1 - 0.08 * abs(o)), 1.0)
    mane = head.add(Part("mane", (0, -8.0, 2.4), (0.15, 0, 0)))
    for i in range(9):
        a = (i - 4) * 0.4
        lock(mane, hair if i % 3 else W.dk(hair), (math.sin(a) * 4.0, 0, math.cos(a) * 1.8 - 1.0), (0.3, 0, -a * 0.25), 2.0, 6.4 + (i % 3), 1.2)
    bd = head.add(Part("f2_bandage", (0, -5.6, -4.6)))
    bd.box(wool, -4.7, -1.7, -1.6, 9.4, 1.8, 9.4)
    bd.box(W.dk(wool), -4.6, -0.2, -1.5, 9.2, 1.7, 9.2)
    bd.box("gi_red", -1.6, -1.3, -1.8, 3.2, 2.4, 0.4)
    lock(bd, wool, (2.2, 0.8, 7.8), (0.3, 0, 0.2), 1.6, 6.0, 0.5)
    for side, s in LR:
        a, f = arm_of(body, side), e[f"fore_{side}"]
        big_arm(e, side, s, 6.6, sk)
        for i in range(6):
            lock(f, hair, (s * 2.6, 1.0 + i * 0.9, -2.0 + (i * 3 % 5)), (0, 0, s * -0.3), 0.8, 2.2, 0.8)
        A.cuff(f, s, hide, tusk, 5.6, 2.6, 6.4, 6.4)
        big_foot(e, side, s, 6.8, sk, tusk)
        for i in range(3):
            kid(e[f"shin_{side}"], (0, 0.6 + i * 1.6, 0), (0, 0, s * 0.2 * (-1) ** i)).box(hide, -3.2, 0, -3.2, 6.4, 0.7, 6.4, s < 0)
    A.hand(e["arm_l"], 1, 6.6, sk, tusk, fl=4.8, curl=0.45, palm=3.8)
    A.fist(e["arm_r"], -1, 6.8, sk, sd, y=0.4, h=5.0)
    h = e["arm_r"].add(Part("hand_r", (0, 3.0, 0), (1.05, 0, 0)))
    y = 9.0
    for i in range(12):                                                      # the pine: bark, stubs of branches, roots at the striking end
        r = 1.25 + i * 0.14
        kid(h, (0.12 * math.sin(i * 1.7), y - 3.2, 0.12 * math.cos(i * 2.1)), (0, i * 0.7, 0)).box(wood if i % 3 else W.dk(wood), -r, 0, -r, 2 * r, 3.4, 2 * r)
        if i % 2 and not 3 < i < 6:
            b = kid(h, (0, y - 1.6, 0), (0, i * 1.9, 1.1))
            b.box(wood, -0.5, -3.8, -0.5, 1.0, 3.0, 1.0)
            lock(b, "gi_moss", (0, -3.0, 0), (0.6, 0, 0), 1.4, 2.6, 1.0)
        y -= 3.1
    for i in range(9):
        a = i * 2 * math.pi / 9
        q = kid(h, (math.sin(a) * 1.6, y + 1.8, math.cos(a) * 1.6), (-math.cos(a) * (0.7 + 0.25 * (i % 2)), 0, math.sin(a) * (0.7 + 0.25 * (i % 2))))
        q.box(W.dk(wood), -0.8, -4.0, -0.8, 1.6, 4.4, 1.6)
        kid(q, (0, -3.8, 0), (0.4, 0, 0.3)).box(wood, -0.5, -3.0, -0.5, 1.0, 3.2, 1.0)
    arm_of(body, "r").rot, arm_of(body, "l").rot = (-0.30, 0, 0.16), (-0.10, 0, -0.20)
    return root


# id, builder, texture size, rift variant, preview scale, preview centre y
MOBS = [
    ("frost_giant", frost_giant, (256, 128), False, 5, -4),
    ("fire_giant", fire_giant, (256, 128), False, 5, -4),
    ("polyphemus", polyphemus, (256, 128), False, 5, -4),
]
