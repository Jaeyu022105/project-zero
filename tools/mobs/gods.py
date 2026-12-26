"""The four gods of the Nordic islands and the idols they wake in (DESIGN-DOCUMENT §36q): Poseidon, Thor, Ares and Hel.

Not run on its own: tools/mobs/wave.py imports this and appends MOBS to its own list, like sea_singers.py.
Free old myths in our own look. Each is painted twice: as itself, and as the weathered idol it stands in while it
sleeps (the "_rift" texture, made by stone() below). Parts named f2_* show in the second half of the fight.
"""
from __future__ import annotations

import math

import numpy as np
from PIL import Image

import wave as W
import anatomy as A
from anatomy import kid, lock, sb
from den_beasts import e_arm, fur_collar, side_box
from den_beasts_2 import LR, arm_of, blob, drum, leg_of
from mobmodel import Part
from myth_beasts import ring

W.MATS.update({
    "go_skin": ((206, 160, 126), (234, 194, 160), (156, 108, 82), "skin", False),
    "go_pale": ((200, 208, 214), (232, 238, 240), (150, 162, 176), "skin", False),
    "go_sea": ((126, 168, 170), (170, 208, 204), (78, 118, 126), "skin", False),
    "go_foam": ((222, 236, 236), (252, 255, 255), (164, 196, 204), "fur", False),
    "go_kelp": ((24, 98, 100), (54, 146, 138), (12, 58, 66), "cloth", False),
    "go_deep": ((22, 58, 92), (44, 96, 138), (10, 32, 58), "cloth", False),
    "go_coral": ((222, 92, 78), (250, 148, 120), (162, 52, 54), "horn", False),
    "go_pearl": ((234, 230, 238), (255, 255, 255), (184, 180, 204), "smooth", False),
    "go_gold": ((214, 168, 62), (255, 224, 132), (142, 98, 30), "metal", False),
    "go_bronze": ((168, 112, 58), (226, 172, 104), (104, 64, 32), "metal", False),
    "go_iron": ((92, 98, 110), (150, 158, 172), (54, 58, 70), "metal", False),
    "go_steel": ((160, 168, 180), (228, 234, 242), (102, 110, 126), "metal", False),
    "go_mail": ((84, 88, 98), (126, 132, 144), (48, 50, 60), "chain", False),
    "go_red": ((168, 34, 38), (214, 74, 66), (104, 14, 24), "cloth", False),
    "go_crest": ((186, 36, 38), (232, 88, 74), (116, 14, 24), "fur", False),
    "go_beard": ((188, 84, 34), (232, 134, 64), (124, 46, 18), "fur", False),
    "go_pelt": ((150, 132, 112), (196, 180, 158), (94, 78, 64), "fur", False),
    "go_blue": ((46, 66, 104), (80, 106, 150), (26, 38, 66), "cloth", False),
    "go_hide": ((98, 66, 42), (136, 98, 66), (58, 38, 24), "leather", False),
    "go_wood": ((86, 62, 44), (124, 94, 68), (50, 34, 24), "grain", False),
    "go_bone": ((208, 202, 180), (240, 236, 220), (146, 138, 116), "bone", False),
    "go_shroud": ((34, 36, 48), (62, 66, 84), (16, 18, 26), "cloth", False),
    "go_veil": ((70, 84, 96), (112, 128, 140), (40, 50, 60), "cloth", False),
    "go_hair": ((26, 24, 32), (56, 54, 68), (10, 10, 16), "fur", False),
    "go_rot": ((52, 74, 92), (84, 110, 126), (28, 42, 58), "skin", False),
    "go_tide": ((72, 232, 226), (222, 255, 250), (20, 160, 190), "flame", True),
    "go_bolt": ((130, 196, 255), (246, 252, 255), (60, 120, 240), "flame", True),
    "go_ember": ((255, 96, 40), (255, 220, 150), (200, 30, 24), "flame", True),
    "go_soul": ((116, 255, 196), (232, 255, 244), (36, 176, 150), "flame", True),
})

FACE = {"skin": "go_skin", "dark": "go_skin-dk", "socket": "socket", "lip": "lip"}


def stone(img, mossy=0.5, seed=1):
    """The idol: the god's own painting drained to grey rock, streaked by rain, lichen in the hollows and moss on top."""
    a = np.asarray(img).astype(float)
    grey = a[..., :3] @ np.array([0.3, 0.55, 0.15])
    grey = 104 + (grey - 60) * 0.45
    rng = np.random.default_rng(seed)
    h, w = grey.shape
    patch = np.asarray(Image.fromarray((rng.random((h // 5 + 1, w // 5 + 1)) * 255).astype(np.uint8)).resize((w, h), Image.BICUBIC)) / 255.0
    grey = grey + (rng.random((h, w)) - 0.5) * 16 + (patch - 0.5) * 22
    out = np.stack([grey * 0.98, grey * 1.0, grey * 0.99], -1)
    for lo, hi, tone in ((0.74, 1.01, (0.70, 0.86, 0.52)), (0.0, 0.16, (1.18, 1.15, 0.98))):
        m = (patch > lo) & (patch < hi) & (rng.random((h, w)) < 0.35 + mossy * 0.6)
        out[m] = out[m] * tone
    return Image.fromarray(np.dstack([np.clip(out, 18, 232), a[..., 3:]]).astype(np.uint8), "RGBA")


def torso(body, tw, th, td, skin):
    """A god's build: collar bones, breast, ribs in steps, shoulder blades."""
    sd = W.dk(skin)
    for s in (1, -1):
        kid(body, (s * tw * 0.24, -th * 0.95, -td * 0.5), (0.12, s * -0.14, 0)).box(skin, -tw * 0.23, 0, -0.8, tw * 0.46, th * 0.27, 1.6, s < 0)
        kid(body, (s * tw * 0.24, -th * 0.99, -td * 0.5), (0, 0, s * 0.10)).box(sd, -tw * 0.2, 0, -0.6, tw * 0.4, 0.5, 0.8, s < 0)
        for i in range(3):
            kid(body, (s * tw * 0.12, -th * 0.64 + i * th * 0.14, -td * 0.44), (0.04, s * -0.08, 0)).box(skin if i % 2 else sd, -tw * 0.11, 0, -0.5, tw * 0.22, th * 0.125, 0.9, s < 0)
            kid(body, (s * tw * 0.36, -th * 0.64 + i * th * 0.12, -td * 0.30), (0, s * -0.5, s * 0.25)).box(sd, -0.9, 0, -0.5, 1.8, 0.6, 1.4, s < 0)
        kid(body, (s * tw * 0.25, -th * 0.92, td * 0.46), (-0.08, s * 0.12, 0)).box(skin, -tw * 0.2, 0, -0.5, tw * 0.4, th * 0.36, 1.2, s < 0)
        kid(body, (s * tw * 0.24, -th - 0.1, 0.2), (0, 0, s * 0.36)).box(skin, -tw * 0.18, -1.0, -td * 0.32, tw * 0.36, 1.9, td * 0.64, s < 0)


def bare_arm(e, side, s, aw, skin, metal):
    """Biceps, elbow, a bracer and a fist."""
    f, w = e[f"fore_{side}"], e[f"arm_{side}"]
    blob(f, skin, 0, -0.2, 0.2, aw * 0.54)
    A.cuff(f, s, metal, W.dk(metal), 1.8, 4.4, aw + 0.3, aw + 0.4)
    A.fist(w, s, aw * 1.02, skin, W.dk(skin), y=0.1, h=aw * 0.84)


def grip(p, mat, wrap, y0, y1, r=0.62, step=2.6):
    """A shaft that runs through the hand along y, in slightly uneven lengths, bound where it is held."""
    y, i = y0, 0
    while y < y1:
        l = min(step, y1 - y)
        d = r + (0.08 if i % 2 else 0)
        p.box(mat if i % 3 else W.dk(mat), -d, y, -d, 2 * d, l + 0.05, 2 * d)
        y += l
        i += 1
    for k in range(4):
        kid(p, (0, -1.4 + k * 0.95, 0), (0, 0, 0.12)).box(wrap, -r - 0.22, -0.35, -r - 0.22, 2 * r + 0.44, 0.7, 2 * r + 0.44)


def sandal(e, side, s, lw, skin, strap):
    ft = e[f"leg_{side}"]
    ft.box(skin, -lw * 0.4, -1.5, -lw * 0.4, lw * 0.8, 1.5, lw * 0.95, s < 0)
    ft.box(skin, -lw * 0.42, -1.2, -lw * 1.0, lw * 0.84, 1.0, lw * 0.7, s < 0)
    for i in range(4):
        ft.box(skin, s * (-lw * 0.32 + i * lw * 0.21) - 0.35, -0.95, -lw * 1.2 + abs(i - 1) * 0.15, 0.7, 0.75, 0.9)
    ft.box(strap, -lw * 0.5, -0.25, -lw * 1.2, lw, 0.45, lw * 1.8, s < 0)
    for z in (-0.75, -0.3):
        ft.box(strap, -lw * 0.48, -1.35, lw * z, lw * 0.96, 1.3, 0.5, s < 0)
    sh = e[f"shin_{side}"]
    for i in range(3):
        kid(sh, (0, 1.6 + i * 2.0, 0), (0, 0, s * 0.18 * (-1) ** i)).box(strap, -lw * 0.52, 0, -lw * 0.54, lw * 1.04, 0.5, lw * 1.1, s < 0)


# ----------------------------------------------------------------------------------------------- Poseidon
def poseidon():
    """The sea's own king: drowned-pale skin, a beard that breaks like surf, coral for a crown and half a reef on his
    shoulder. The trident is taller than he is. In the second half the tide gets into it."""
    sk, sd, foam, kelp, deep, gold, coral = "go_sea", W.dk("go_sea"), "go_foam", "go_kelp", "go_deep", "go_gold", "go_coral"
    root, body, head, e = W.person(17, 17, 11.4, 6.2, 15.6, 3.7, sk, sk, lean=0.02)
    torso(body, 11.4, 17, 6.2, sk)
    A.belt(body, deep, gold, 11.4, 6.9, -3.0, 1.9)
    q = kid(body, (0, -2.0, -4.0))                                             # a scallop for a buckle
    for i in range(7):
        kid(q, (0, 0.9, 0), (0, 0, (i - 3) * 0.33)).box("go_pearl" if i % 2 else gold, -0.42, -2.6 + abs(i - 3) * 0.14, -0.35, 0.84, 2.6, 0.7)
    A.skirt(body, kelp, 11.6, 7.0, -1.6, 12.8, 6, lean=-0.06, alt=deep, flare=0.05, rag=0.12, hem=gold)
    A.skirt(body, deep, 12.0, 7.5, -1.9, 6.2, 5, lean=-0.10, alt=kelp, rag=0.25, hem=foam)
    for n, s in LR:                                                           # the wrap falls behind him like a wave
        c = body.add(Part(f"coat_{n}", (s * 2.9, -16.0, 3.6), (0.10, 0, s * -0.05)))
        A.drape(c, kelp if s > 0 else deep, 6.6, 27.5, 6, alt=deep if s > 0 else kelp, t=0.5, rag=0.16, seed=5 + s, fold=0.7, hem=foam)
        for i in range(7):
            lock(c, foam, (s * (-2.8 + i * 0.95), 26.0 + (i % 3) * 0.6, 0.2), (0.3, 0, (i - 3) * 0.1), 1.0, 2.8, 0.7)
    sash = kid(body, (0, -16.6, -3.6))                                          # the fold across his breast
    for i in range(8):
        kid(sash, (4.6 - i * 1.25, 0.3 + i * 1.75, -0.6 - 0.3 * math.sin(i * 0.4)), (0.05, 0, 0.92)).box(kelp if i % 2 else deep, -1.2, -1.5, -0.5, 2.4, 3.4, 1.0)
    reef = body.add(Part("mantle_l", (6.2, -16.8, 0), (0, 0, 0.12)))             # the reef on his left shoulder
    for i in range(3):
        q = kid(reef, (0.4 + i * 1.0, -1.4 + i * 1.6, 0), (0, 0, 0.14 + 0.16 * i))
        q.box("go_pearl" if i == 0 else gold, -2.6 + 0.2 * i, -0.8, -3.6 + 0.2 * i, 5.0 - 0.3 * i, 1.7, 7.2 - 0.4 * i)
        q.box(W.dk(gold), -2.6 + 0.2 * i, 0.7, -3.7 + 0.2 * i, 5.2 - 0.3 * i, 0.4, 7.4 - 0.4 * i)
    for i, (x, z, l, a) in enumerate(((-1.0, -2.0, 5.4, 0.1), (0.8, -0.4, 6.8, 0.35), (-0.6, 1.4, 4.8, 0.0), (1.8, 1.8, 4.2, 0.6), (1.6, -2.4, 3.8, 0.7))):
        b = kid(reef, (x, -1.8, z), (z * -0.1, 0, a))                               # coral that forks
        b.box(coral, -0.5, -l * 0.6, -0.5, 1.0, l * 0.62, 1.0)
        for k in (-1, 1):
            t = kid(b, (0, -l * 0.55, 0), (0.25 * k, 0, 0.5 * k))
            t.box(coral, -0.38, -l * 0.42, -0.38, 0.76, l * 0.44, 0.76)
            t.box(W.dk(coral, 0.3), -0.5, -l * 0.5, -0.5, 1.0, 0.8, 1.0)
    for i in range(6):                                                        # barnacles
        q = kid(reef, (2.4 + (i % 2) * 0.8, 0.2 + i * 0.4, -3.4 + i * 1.3), (0, 0, 1.2))
        q.box("go_bone", -0.6, -0.8, -0.6, 1.2, 0.9, 1.2)
        q.box("socket", -0.28, -0.95, -0.28, 0.56, 0.3, 0.56)
    p = body.add(Part("mantle_r", (-6.2, -16.6, 0), (0, 0, -0.14)))
    for i in range(5):
        lock(p, "go_kelp", (-0.8 - i * 0.3, -0.8, -2.4 + i * 1.2), (0.1 * (i - 2), 0, 0.35), 1.4, 6.6 - abs(i - 2) * 0.8, 0.5)
    p.box(gold, -2.0, -1.4, -2.9, 4.2, 1.0, 5.8)
    # head
    head.pivot = (0, -17.2, -0.4)
    drum(head, sk, 2.0, -1.8, 2.6)
    head.box(sk, -3.0, -7.4, -2.9, 6.0, 6.4, 6.0)
    A.human_face(head, {**FACE, "skin": sk, "dark": sd, "eye": "go_tide", "brow": foam}, 6.0, 7.4, 6.0, z=-2.9, nose=1.15, ears=1.0, tilt=0.18, eye_w=1.4)
    b = head.add(Part("jaw", (0, -1.6, -2.4), (0.0, 0, 0)))                     # the beard: three rolls of surf
    for r, (n, l, zz, w) in enumerate(((9, 8.6, 0.4, 1.3), (7, 7.4, -0.5, 1.3), (5, 5.6, -1.2, 1.2))):
        for i in range(n):
            o = i - (n - 1) / 2
            k = kid(b, (o * 0.86, 0.1 + abs(o) * -0.35, zz + abs(o) * 0.42), (-0.16 + 0.06 * r, 0, -o * 0.055))
            ll = l * (1 - 0.09 * abs(o))
            k.box(foam if (i + r) % 3 else W.dk(foam), -w / 2, 0, -0.5, w, ll * 0.62, 1.0)
            t = kid(k, (0, ll * 0.58, 0), (0.55 * (-1) ** (i + r), 0, 0.18 * (-1) ** i))
            t.box(foam, -w * 0.42, 0, -0.42, w * 0.84, ll * 0.3, 0.84)
            kid(t, (0, ll * 0.27, 0), (0.9 * (-1) ** (i + r), 0, 0)).box(foam, -w * 0.3, 0, -0.32, w * 0.6, ll * 0.16, 0.64)
    for s in (1, -1):                                                         # moustache
        q = kid(head, (s * 0.3, -2.9, -3.5), (0, s * 0.1, s * -0.5))
        q.box(foam, 0 if s > 0 else -2.4, -0.5, -0.5, 2.4, 1.0, 1.0, s < 0)
        kid(q, (s * 2.2, 0, 0), (0, 0, s * 0.9)).box(foam, 0 if s > 0 else -2.0, -0.4, -0.4, 2.0, 0.8, 0.8, s < 0)
    hair = head.add(Part("mane", (0, -6.2, 1.0), (0.05, 0, 0)))
    for r in range(3):
        for i in range(9):
            a = (i - 4) * 0.36
            lock(hair, foam if (i + r) % 3 else W.dk(foam), (math.sin(a) * 3.1, -0.8 + r * 1.5, math.cos(a) * 2.5 - 0.6), (0.24 + 0.1 * r, 0, -a * 0.24), 1.7, 10.2 - r * 1.2, 1.0)
    A.dome(head, foam, 6.4, 1.6, 6.4, -7.0, 3)
    crown = kid(head, (0, -7.6, 0))                                            # gold band, coral and three spikes
    for i in range(14):
        a = i * 2 * math.pi / 14
        q = kid(crown, (math.sin(a) * 3.5, 0, -math.cos(a) * 3.4), (0, -a, 0))
        q.box(gold, -0.86, -0.7, -0.4, 1.72, 1.6, 0.8)
        front = i in (0, 1, 13)
        h = 5.6 if i == 0 else 4.6 if front else 3.0 + (i % 3) * 0.7
        t = kid(q, (0, -0.5, 0), (0.12, 0, 0))
        m = gold if front else coral
        t.box(m, -0.42, -h * 0.66, -0.36, 0.84, h * 0.68, 0.72)
        t.box(m, -0.26, -h, -0.24, 0.52, h * 0.4, 0.48)
        if not front:
            kid(t, (0, -h * 0.4, 0), (0, 0, 0.7 * (-1) ** i)).box(m, -0.26, -1.8, -0.26, 0.52, 1.9, 0.52)
    A.shard(crown, "go_tide", (0, -0.2, -3.9), (0, 0, 0), 1.0, 1.6)
    # limbs
    for side, s in LR:
        bare_arm(e, side, s, 3.7, sk, gold)
        sandal(e, side, s, 3.6, sk, gold)
    h = e["arm_r"].add(Part("hand_r", (0, 1.6, 0), (0.86, 0, 0)))
    grip(h, gold, deep, -23, 15, 0.62)
    A.shard(h, gold, (0, 14.6, 0), (math.pi, 0, 0), 1.4, 3.6)
    blob(h, gold, 0, -23.4, 0, 1.3)
    h.box("go_pearl", -0.7, -24.2, -1.5, 1.4, 1.4, 3.0)
    h.box(gold, -5.2, -26.2, -0.7, 10.4, 1.7, 1.4)
    for s, l in ((0, 13.0), (1, 10.6), (-1, 10.6)):                             # three tines, barbed
        t = kid(h, (s * 4.6, -25.6, 0), (0, 0, s * -0.05))
        t.box(gold, -0.7, -l * 0.5, -0.55, 1.4, l * 0.52, 1.1)
        t.box("go_steel", -0.52, -l * 0.84, -0.42, 1.04, l * 0.36, 0.84)
        t.box("go_steel", -0.28, -l, -0.26, 0.56, l * 0.18, 0.52)
        for k in ((1, -1) if s == 0 else (s,)):
            kid(t, (k * 0.5, -l * 0.78, 0), (0, 0, k * 2.5)).box("go_steel", -0.32, -2.4, -0.28, 0.64, 2.6, 0.56)
    lock(h, kelp, (0.5, -22.4, 0.3), (0.12, 0, 0.2), 1.0, 7.0, 0.35)
    lock(h, deep, (-0.4, -22.4, 0.4), (0.2, 0, -0.1), 0.9, 5.4, 0.35)
    ed = h.add(Part("f2_edge", (0, 0, 0)))
    for s, l in ((0, 13.6), (1, 11.2), (-1, 11.2)):
        ed.box("go_tide", s * 4.6 - 0.95, -25.6 - l, -0.2, 1.9, l, 0.4)
    for i in range(6):
        a = i * math.pi / 3
        lock(ed, "go_tide", (math.sin(a) * 1.0, -22.0 + i * 0.6, math.cos(a) * 1.0), (0.4 * math.cos(a), 0, -0.4 * math.sin(a)), 0.8, 5.0, 0.4, up=True)
    for i, a in enumerate((0.3, 2.4, 4.5)):                                     # rings of water that turn round him
        o = body.add(Part(f"f2_orb{i + 1}", (math.cos(a) * 13, -9 - i * 2.5, math.sin(a) * 13)))
        ring(kid(o, (0, 0, 0), (math.pi / 2, 0, 0.3)), "go_tide", 2.6, 10, (1.0, 0.7, 0.8))
        blob(o, "go_tide", 0, 0, 0, 1.2)
    arm_of(body, "r").rot, arm_of(body, "l").rot = (-0.85, 0, 0.16), (-0.10, 0, -0.16)
    return root


# ----------------------------------------------------------------------------------------------- Thor
def thor():
    """Red beard in two braids, an iron helm with a mask of rings round the eyes, a mail shirt over a farmer's arms, two
    goat skulls on his belt and a hammer whose haft came out too short."""
    sk, sd, br, iron, steel, gold, mail, pelt, blue, hide = "go_skin", W.dk("go_skin"), "go_beard", "go_iron", "go_steel", "go_gold", "go_mail", "go_pelt", "go_blue", "go_hide"
    root, body, head, e = W.person(15.5, 16.6, 13.0, 7.4, 15.2, 4.3, mail, blue, lean=0.05)
    torso(body, 13.0, 16.6, 7.4, mail)
    A.belt(body, hide, gold, 13.2, 8.2, -4.6, 3.0)                                # the belt that doubles his strength
    q = kid(body, (0, -3.1, -4.6))
    q.box(gold, -2.4, -2.0, -0.5, 4.8, 4.0, 1.0)
    q.box(iron, -1.7, -1.4, -0.8, 3.4, 2.8, 0.6)
    for i in range(3):                                                        # a knot of three on the buckle
        kid(q, (0, 0, -0.9), (0, 0, i * 2.094)).box(gold, -0.35, -1.7, -0.2, 0.7, 1.9, 0.5)
    for n, s in LR:                                                           # his goats, watching
        g = kid(body, (s * 4.7, -2.8, -4.3), (0.08, s * -0.3, 0))
        g.box("go_bone", -1.0, -1.1, -0.9, 2.0, 1.6, 1.6)
        g.box("go_bone", -0.6, 0.3, -1.1, 1.2, 1.9, 1.2)
        for k in (1, -1):
            sb(g, "socket", k, 0.25, -0.6, -1.15, 0.6, 0.6, 0.3)
            t = kid(g, (k * 0.8, -1.0, 0), (0.5, 0, k * 0.7))
            t.box("go_wood", -0.3, -1.8, -0.3, 0.6, 1.9, 0.6)
            kid(t, (0, -1.7, 0), (0.9, 0, 0)).box("go_wood", -0.24, -1.5, -0.24, 0.48, 1.6, 0.48)
    A.skirt(body, mail, 13.2, 8.0, -1.8, 7.2, 6, lean=-0.10, alt=W.dk(mail), t=0.5, flare=0.06)
    A.skirt(body, blue, 12.8, 7.6, -1.6, 9.6, 5, lean=-0.07, alt=W.dk(blue), rag=0.12, hem=gold)
    for r in range(3):                                                        # riveted plates over the breast
        for i in range(4):
            o = i - 1.5
            kid(body, (o * 2.7, -14.6 + r * 2.7, -4.6 - (1.5 - abs(o)) * 0.25), (0.06, -o * 0.12, 0)).box(iron if (i + r) % 2 else W.dk(iron), -1.25, 0, -0.35, 2.5, 2.4, 0.7)
            body.box(gold, o * 2.7 - 0.25, -14.2 + r * 2.7, -5.3 - (1.5 - abs(o)) * 0.25, 0.5, 0.5, 0.4)
    fur_collar(body, -17.0, 18.6, 11.6, 16, 6.0, (pelt, W.dk(pelt)))
    for n, s in LR:
        c = body.add(Part(f"coat_{n}", (s * 3.2, -16.0, 4.4), (0.12, 0, s * -0.05)))
        A.drape(c, blue, 7.2, 23.0, 6, alt=W.dk(blue), t=0.6, rag=0.2, seed=8 + s, fold=0.7, hem=gold)
        for i in range(6):
            lock(c, pelt if i % 2 else W.dk(pelt), (s * (-2.8 + i * 1.1), 0.4, 0.6), (0.18, 0, 0), 1.9, 9.0 + (i * 5 % 3), 1.0)
        kid(body, (s * 5.6, -15.0, -4.6), (0, 0, 0)).box(gold, -1.1, -1.1, -0.5, 2.2, 2.2, 1.0)
        A.shard(kid(body, (s * 5.6, -15.0, -5.1), (0, 0, 0)), "go_bolt", (0, 0.5, 0), (0, 0, 0), 0.7, 1.2)
    # head
    head.pivot = (0, -17.0, -1.0)
    drum(head, sk, 2.2, -1.8, 2.6)
    head.box(sk, -3.1, -7.0, -3.1, 6.2, 6.2, 6.0)
    A.human_face(head, {**FACE, "eye": "go_bolt", "brow": br}, 6.2, 7.0, 6.0, z=-3.1, nose=1.3, ears=0, tilt=0.26, eye_w=1.4)
    A.dome(head, iron, 7.2, 3.6, 7.0, -5.0, 4, rim=gold)
    for i in range(8):                                                        # ribs of the helm
        a = i * math.pi / 4
        kid(head, (math.sin(a) * 3.4, -5.4, -math.cos(a) * 3.3), (0.42, -a, 0)).box(gold, -0.3, -3.8, -0.3, 0.6, 3.8, 0.6)
    A.shard(head, steel, (0, -8.4, 0), (0, 0, 0), 1.5, 3.4, gold)
    for s in (1, -1):                                                         # rings round the eyes, a bar down the nose, cheek plates
        ring(kid(head, (s * 1.55, -3.95, -3.7), (0, s * -0.12, 0)), iron, 1.45, 10, (0.8, 0.55, 0.7))
        q = kid(head, (s * 2.9, -4.4, -2.0), (0.05, s * -0.3, 0))
        side_box(q, iron, s, -0.2, 0, -1.4, 0.8, 4.2, 3.2)
        side_box(q, gold, s, 0.45, 0.4, -1.2, 0.3, 3.4, 0.5)
        w = head.add(Part(f"horn_{'l' if s > 0 else 'r'}", (s * 3.3, -6.2, 0.4), (-0.15, 0, s * 0.5)))    # raven wings in iron
        for i in range(4):
            kid(w, (0, 0.2 - i * 0.3, i * 0.7), (0.35 + i * 0.22, 0, s * (0.05 - 0.1 * i))).box(steel if i % 2 else iron, -0.28, -6.2 + i * 0.9, -0.6, 0.56, 6.2 - i * 0.9, 1.2, s < 0)
        blob(w, gold, 0, 0, 0.4, 0.9)
    head.box(iron, -0.5, -4.8, -4.3, 1.0, 3.0, 1.0)
    head.box(gold, -3.4, -5.4, -3.8, 6.8, 0.8, 0.8)
    b = head.add(Part("jaw", (0, -1.7, -2.6), (0, 0, 0)))
    for r, (n, l, zz) in enumerate(((9, 6.4, 0.5), (7, 5.6, -0.4), (5, 4.4, -1.1))):
        for i in range(n):
            o = i - (n - 1) / 2
            lock(b, br if (i + r) % 3 else W.dk(br), (o * 0.92, -0.3 - abs(o) * 0.35, zz + abs(o) * 0.45), (-0.12, 0, -o * 0.07), 1.4, l * (1 - 0.08 * abs(o)), 1.0)
    for s in (1, -1):                                                         # two braids bound in gold
        q = kid(b, (s * 1.7, 2.8, -1.4), (-0.10, 0, s * -0.10))
        for i in range(6):
            kid(q, (0, i * 1.7, 0), (0, 0, 0.3 * (-1) ** i)).box(br if i % 2 else W.dk(br), -0.85 + i * 0.05, 0, -0.7, 1.7 - i * 0.1, 2.0, 1.4)
        q.box(gold, -1.0, 4.2, -0.9, 2.0, 0.9, 1.8)
        q.box(gold, -0.85, 9.0, -0.8, 1.7, 1.0, 1.6)
        lock(q, br, (0, 9.8, 0), (0.1, 0, 0), 1.3, 2.6, 0.9)
        k = kid(head, (s * 0.2, -2.7, -3.8), (0, s * 0.1, s * 0.45))
        k.box(br, 0 if s > 0 else -2.8, -0.55, -0.55, 2.8, 1.1, 1.1, s < 0)
        kid(k, (s * 2.6, 0, 0), (0, 0, s * 0.8)).box(br, 0 if s > 0 else -2.0, -0.4, -0.4, 2.0, 0.8, 0.8, s < 0)
    hair = head.add(Part("mane", (0, -4.2, 2.0), (0.1, 0, 0)))
    for i in range(9):
        a = (i - 4) * 0.34
        lock(hair, br if i % 3 else W.dk(br), (math.sin(a) * 3.0, 0, math.cos(a) * 1.8 - 0.8), (0.2, 0, -a * 0.2), 1.6, 7.6, 1.0)
    for side, s in LR:
        a, f, w = arm_of(body, side), e[f"fore_{side}"], e[f"arm_{side}"]
        A.pauldron(a, s, (0.2, -1.2, 0), 6.0, 6.4, iron, gold, lames=3, tilt=0.2, h=2.0)
        blob(f, sk, 0, -0.2, 0.2, 2.4)
        f.box(sk, -2.0, -0.2, -2.0, 4.0, 3.2, 4.0)
        ring(kid(a, (0, 4.6, 0), (math.pi / 2, 0, 0)), gold, 2.5, 10, (0.8, 0.8, 0.9))
        A.cuff(f, s, iron, gold, 2.4, 4.6, 4.8, 5.0)                                 # the iron gloves
        for i in range(3):
            w.box(iron if i % 2 else W.dk(iron), -2.5 + 0.1 * i, -0.8 + i * 0.7, -2.5, 5.0 - 0.2 * i, 0.72, 5.0, s < 0)
        A.fist(w, s, 4.6, iron, W.dk(iron), y=0.8, h=3.6)
        A.boot(e[f"leg_{side}"], s, 4.6, 6.6, hide, pelt, h=4.4)
        sh = e[f"shin_{side}"]
        for i in range(4):
            kid(sh, (0, 0.8 + i * 1.4, 0), (0, 0, s * 0.2 * (-1) ** i)).box(hide, -2.2, 0, -2.3, 4.4, 0.6, 4.6, s < 0)
    # the hammer: short in the haft, a head like an anvil, knotwork on its cheeks
    h = e["arm_r"].add(Part("hand_r", (0, 2.6, 0), (1.0, 0, 0)))
    grip(h, "go_wood", hide, -9.0, 5.6, 0.8)
    ring(kid(h, (0, 6.6, 0)), iron, 1.3, 8, (0.8, 0.6, 0.7))
    hm = kid(h, (0, -11.6, 0))
    hm.box(steel, -3.3, -3.3, -7.2, 6.6, 6.6, 14.4)
    hm.box(steel, -3.8, -2.6, -6.4, 7.6, 5.2, 12.8)
    hm.box(steel, -2.6, -3.9, -6.4, 5.2, 7.8, 12.8)
    for z in (-7.8, 6.2):
        hm.box(iron, -3.9, -3.9, z, 7.8, 7.8, 1.6)
    for z in (-8.3, 7.5):
        hm.box(W.dk(iron), -3.1, -3.1, z, 6.2, 6.2, 0.8)
    hm.box(gold, -4.0, -1.2, -4.2, 8.0, 0.5, 8.4)
    hm.box(gold, -4.0, 0.8, -4.2, 8.0, 0.5, 8.4)
    for s in (1, -1):
        for i in range(4):
            kid(hm, (s * 3.95, 0, -3.3 + i * 2.2), (0.78, 0, 0)).box(gold, -0.2, -0.95, -0.95, 0.4, 1.9, 1.9)
            kid(hm, (s * 4.05, 0, -3.3 + i * 2.2), (0.78, 0, 0)).box("go_bolt", -0.2, -0.42, -0.42, 0.4, 0.84, 0.84)
    A.shard(hm, gold, (0, -3.6, 0), (0, 0, 0), 1.6, 2.2)
    ed = h.add(Part("f2_edge", (0, -11.6, 0)))                                   # lightning crawling on it
    for i in range(7):
        a = i * 2 * math.pi / 7
        q = kid(ed, (math.sin(a) * 4.2, math.cos(a) * 4.2, -5.0 + i * 1.6), (0.2 * (-1) ** i, 0, -a))
        for k in range(3):
            kid(q, (0, -k * 1.9, 0), (0, 0, 0.6 * (-1) ** k)).box("go_bolt", -0.28, -2.2, -0.28, 0.56, 2.3, 0.56)
    for i, a in enumerate((0.8, 2.9, 5.0)):
        o = body.add(Part(f"f2_orb{i + 1}", (math.cos(a) * 12, -14, math.sin(a) * 12)))
        for k in range(4):
            q = kid(o, (0, -4.0 + k * 2.4, 0), (0, a, 0.55 * (-1) ** k))
            q.box("go_bolt", -0.4, 0, -0.4, 0.8, 2.9, 0.8)
    arm_of(body, "r").rot, arm_of(body, "l").rot = (-0.32, 0, 0.14), (-0.10, 0, -0.18)
    return root


# ----------------------------------------------------------------------------------------------- Ares
def ares():
    """War in bronze: a helm with nothing kind behind it, a red comb as wide as his shoulders, a round shield with a
    vulture on it and a spear that has been in everybody. In the second half the bronze starts to glow."""
    sk, bz, bd, red, rd, iron, gold, hide = "go_skin", "go_bronze", W.dk("go_bronze"), "go_red", W.dk("go_red"), "go_iron", "go_gold", "go_hide"
    root, body, head, e = W.person(17.4, 16.6, 11.6, 6.2, 15.6, 3.6, sk, sk, lean=0.05)
    torso(body, 12.4, 16.8, 7.2, bz)                                             # a breastplate shaped like the man
    for s in (1, -1):
        body.box(gold, s * 2.7 - 0.45, -12.6, -5.0, 0.9, 0.9, 0.6)
        kid(body, (s * 2.4, -10.6, -4.5), (0, 0, s * -0.35)).box(gold, -2.2, 0, -0.3, 4.4, 0.4, 0.5)
        kid(body, (s * 5.6, -16.8, 0), (0, 0, s * 0.2)).box(bz, -1.8, -0.7, -4.2, 3.6, 1.4, 8.4, s < 0)
        body.box(hide, s * 6.1 - 0.4, -12.0, -3.0, 0.8, 9.0, 6.0)
        for i in range(3):
            body.box(gold, s * 6.35 - 0.35, -11.0 + i * 3.0, -0.8, 0.7, 0.8, 1.6)
    q = kid(body, (0, -14.4, -4.9))                                             # a screaming face on the breast
    q.box(gold, -1.5, -1.5, -0.4, 3.0, 3.0, 0.9)
    q.box("socket", -0.7, 0.2, -0.6, 1.4, 1.1, 0.4)
    for s in (1, -1):
        sb(q, "go_ember", s, 0.3, -0.8, -0.6, 0.7, 0.5, 0.4)
        for i in range(3):
            kid(q, (s * 1.2, -1.0 + i * 0.9, 0), (0, 0, s * (0.9 + i * 0.4))).box(gold, -0.25, -1.6, -0.2, 0.5, 1.7, 0.4)
    A.belt(body, hide, gold, 12.0, 7.4, -3.2, 1.6)
    for ly, l, m in ((-2.2, 10.6, hide), (-2.4, 6.4, red)):                        # strips of leather with bronze ends
        for i in range(18):
            a = i * 2 * math.pi / 18
            p = kid(body, (math.sin(a) * 5.9, ly, -math.cos(a) * 3.6), (0.16, -a, 0))
            p.box(m if i % 2 else W.dk(m), -0.95, 0, -0.3, 1.9, l, 0.6)
            p.box(gold if l > 5 else bz, -0.75, l - 1.0, -0.45, 1.5, 1.2, 0.8)
    for n, s in LR:
        c = body.add(Part(f"coat_{n}", (s * 2.9, -16.4, 4.0), (0.12, 0, s * -0.05)))
        A.drape(c, red, 6.8, 28.0, 6, alt=rd, t=0.5, rag=0.26, seed=11 + s, fold=0.75, hem=gold)
        kid(body, (s * 5.0, -16.6, -3.4), (0, 0, s * 0.3)).box(red, -1.6, -0.8, -1.2, 3.2, 1.6, 8.2, s < 0)
        blob(body, gold, s * 5.0, -16.0, -4.4, 1.2)
        for i in range(2):                                                    # broken chains he will not take off
            q = body.add(Part(f"strap{i}{n}", (s * (3.2 + i * 1.6), -1.6, 3.8 - i), (0.1, 0, s * 0.1)))
            for k in range(6):
                kid(q, (0, k * 1.7, 0), (0, math.pi / 2 * (k % 2), 0)).box(iron, -0.7, 0, -0.25, 1.4, 1.9, 0.5)
    # head: the helm covers all of it
    head.pivot = (0, -17.0, -0.5)
    drum(head, sk, 2.0, -1.8, 2.6)
    head.box("socket", -2.8, -7.0, -2.7, 5.6, 6.0, 5.6)
    A.dome(head, bz, 7.0, 3.4, 7.2, -5.4, 4)
    head.box(bz, -3.4, -5.6, -1.4, 6.8, 4.4, 5.0)
    head.box(bd, -3.1, -1.4, 0.6, 6.2, 1.4, 3.4)
    head.box(gold, -3.6, -5.9, -3.7, 7.2, 0.7, 7.4)
    for s in (1, -1):
        q = kid(head, (s * 0.5, -5.4, -3.5), (0.04, s * -0.2, 0))                   # the long cheek pieces of a hoplite's helm
        side_box(q, bz, s, 0, -0.2, -0.3, 3.2, 1.2, 1.0)
        side_box(q, bz, s, 0.1, 2.2, -0.35, 3.0, 2.4, 1.2)
        side_box(q, bz, s, 0.5, 4.2, -0.3, 2.3, 2.6, 1.1)
        side_box(q, gold, s, 0.0, 2.1, -0.5, 0.4, 4.6, 0.8)
        side_box(q, gold, s, 0.4, 6.5, -0.4, 2.2, 0.4, 1.2)
        side_box(q, bz, s, 2.6, -0.2, -0.2, 0.9, 4.8, 3.0)
        side_box(q, "go_ember", s, 0.75, 1.15, 0.0, 1.6, 0.75, 0.5)
        side_box(q, "glint", s, 1.2, 1.25, -0.1, 0.5, 0.4, 0.3)
        ring(kid(head, (s * 3.6, -4.6, 0.4), (0, math.pi / 2, 0)), gold, 1.0, 8, (0.7, 0.5, 0.5))
    head.box(bz, -0.55, -5.6, -4.4, 1.1, 4.0, 1.1)
    head.box(gold, -0.25, -5.8, -4.6, 0.5, 4.2, 0.4)
    comb = head.add(Part("mane", (0, -8.2, 0.2), (0, 0, 0)))                      # the comb runs from ear to ear
    for i in range(15):
        a = (i - 7) * 0.2
        q = kid(comb, (math.sin(a) * 3.2, 1.0 - math.cos(a) * 1.6, 0), (0, 0, a))
        q.box(gold, -0.5, -1.2, -0.7, 1.0, 1.4, 1.4)
        l = 7.2 - abs(i - 7) * 0.16
        q.box("go_crest" if i % 2 else W.dk("go_crest"), -0.6, -l, -0.9, 1.2, l - 1.0, 1.8)
        q.box("go_crest", -0.45, -l - 1.0 - (i % 3) * 0.3, -0.6, 0.9, 1.4, 1.2)
    for i in range(5):
        lock(comb, "go_crest" if i % 2 else W.dk("go_crest"), ((i - 2) * 0.8, 0.4, 2.8), (0.25, 0, (i - 2) * -0.06), 1.2, 9.0 - abs(i - 2), 1.0)
    for side, s in LR:
        a, f, w = arm_of(body, side), e[f"fore_{side}"], e[f"arm_{side}"]
        A.pauldron(a, s, (0.2, -1.2, 0), 5.4, 5.6, bz, gold, lames=2, tilt=0.2, h=1.8)
        bare_arm(e, side, s, 3.6, sk, bz)
        A.shard(f, bz, (s * 2.2, 3.8, 0), (0, 0, s * 0.9), 1.0, 2.8)
        sh = e[f"shin_{side}"]                                                   # greaves with a lion's knee
        A.cuff(sh, s, bz, gold, 0.2, 7.0, 4.2, 4.4)
        blob(sh, bz, 0, -0.4, -1.0, 2.0)
        sb(sh, "go_ember", s, 0.4, -0.8, -3.1, 0.6, 0.5, 0.4)
        sb(sh, "go_ember", -s, 0.4, -0.8, -3.1, 0.6, 0.5, 0.4)
        sandal(e, side, s, 3.6, sk, hide)
    sh = e["fore_l"].add(Part("shield", (3.0, 3.4, 0), (0, 0, 0)))               # the shield hangs on the forearm, its face outward
    face = kid(sh, (0, 0, 0), (0, 0, math.pi / 2))
    for r, y, m, t in ((9.2, -0.4, gold, 1.0), (8.4, -1.3, bz, 1.4), (6.6, -2.0, bd, 1.2), (4.6, -2.6, bz, 1.2)):
        for k in range(4):
            kid(face, (0, y, 0), (0, k * math.pi / 4, 0)).box(m, -r, 0, -r * 0.42, 2 * r, t, r * 0.84)
    for i in range(12):
        a = i * math.pi / 6
        face.box(gold, math.sin(a) * 8.6 - 0.5, -1.2, math.cos(a) * 8.6 - 0.5, 1.0, 1.0, 1.0)
    v = kid(face, (0, -3.0, 0))                                                 # the vulture: wings up, neck bent
    v.box(gold, -2.2, -0.4, -1.0, 4.4, 0.7, 2.0)
    kid(v, (-2.2, 0, 0), (0, 0.6, 0)).box(gold, -2.6, -0.5, -0.5, 2.8, 0.8, 1.0)
    for s in (1, -1):
        for i in range(4):
            kid(v, (0.6 - i * 0.2, 0, s * 0.8), (0, s * (0.2 + i * 0.26), 0)).box(gold if i % 2 else "go_ember", -0.4, -0.3 - 0.05 * i, 0 if s > 0 else -5.6 + i * 0.7, 0.9, 0.6, 5.6 - i * 0.7)
    h = e["arm_r"].add(Part("hand_r", (0, 1.6, 0), (0.92, 0, 0)))
    grip(h, "go_wood", hide, -21, 15, 0.6)
    A.shard(h, bz, (0, 14.6, 0), (math.pi, 0, 0), 1.3, 4.0)
    h.box(gold, -1.0, -22.4, -1.0, 2.0, 1.8, 2.0)
    for l, wd, y in ((3.2, 3.6, -22.2), (3.6, 4.4, -25.0), (3.6, 3.2, -28.4), (3.0, 1.8, -31.6)):
        h.box("go_steel", -wd / 2, y - l, -0.4, wd, l + 0.1, 0.8)
        h.box(W.dk("go_steel"), -0.45, y - l, -0.65, 0.9, l + 0.1, 1.3)
    h.box("go_steel", -0.45, -36.0, -0.3, 0.9, 1.8, 0.6)
    for s in (1, -1):
        kid(h, (s * 1.2, -23.0, 0), (0, 0, s * 2.2)).box("go_steel", -0.6, -3.0, -0.35, 1.2, 3.2, 0.7)
        lock(h, red, (s * 0.6, -20.8, 0.2), (0.15, 0, s * -0.12), 1.0, 7.0 - s, 0.4)
    ed = h.add(Part("f2_edge", (0, 0, 0)))
    ed.box("go_ember", -2.5, -28.8, -0.22, 5.0, 6.6, 0.44)
    ed.box("go_ember", -1.6, -34.8, -0.2, 3.2, 6.2, 0.4)
    for i in range(6):
        for sg in (1, -1):
            lock(ed, "go_ember", (sg * 1.8, -23.5 - i * 1.7, 0), (0, 0, sg * 0.7), 0.7, 2.2 + (i % 2), 0.4, up=True)
    cr = body.add(Part("f2_split", (0, 0, 0)))                                   # cracks of heat through the bronze
    for x, y, r, l in ((-3.6, -14.0, 0.5, 5.0), (1.2, -11.6, -0.4, 5.6), (4.0, -8.6, 0.3, 4.0), (-1.8, -7.0, 0.7, 3.6)):
        q = kid(cr, (x, y, -5.3), (0, 0, r))
        q.box("go_ember", -0.28, 0, -0.2, 0.56, l * 0.55, 0.5)
        kid(q, (0, l * 0.5, 0), (0, 0, -r * 2.2)).box("go_ember", -0.24, 0, -0.2, 0.48, l * 0.55, 0.5)
    fl = head.add(Part("f2_flare", (0, -14.0, 0.2)))
    for i in range(9):
        lock(fl, "go_ember", ((i - 4) * 1.5, 1.4 + abs(i - 4) * 0.7, 0), (0.1 * (-1) ** i, 0, (i - 4) * 0.2), 1.1, 4.6 - abs(i - 4) * 0.3, 0.7, up=True)
    arm_of(body, "r").rot, arm_of(body, "l").rot = (-0.80, 0, 0.16), (-0.5, 0, -0.10)
    return root


# ----------------------------------------------------------------------------------------------- Hel
def hel():
    """Half of her is a pale woman and half has been dead a long time. A crown of antler and rib, a shroud that never
    ends, the keys of the dead at her belt and the rake she draws over a village when she wants only some of it."""
    pale, pd, bone, bnd, rot, shr, sdk, veil, hair, soul, iron = "go_pale", W.dk("go_pale"), "go_bone", W.dk("go_bone"), "go_rot", "go_shroud", W.dk("go_shroud"), "go_veil", "go_hair", "go_soul", "go_iron"
    root, body, head, e = W.person(18.4, 16.4, 8.8, 4.9, 16.4, 2.7, pale, rot, lean=0.04, lw=2.8)
    # living side (+x): bodice; dead side (-x): the ribs are open and something burns behind them
    q = kid(body, (0.2, -16.2, -2.6), (0.05, -0.08, 0))
    side_box(q, shr, 1, 0, 0.6, -0.5, 4.4, 7.4, 1.2)
    side_box(q, veil, 1, 0, 0.2, -0.7, 4.4, 0.6, 1.0)
    for i in range(5):
        kid(q, (1.0, 1.6 + i * 1.3, -0.7), (0, 0, 0.5 * (-1) ** i)).box(iron, -1.0, -0.12, -0.1, 2.0, 0.28, 0.3)
    body.box("socket", -4.2, -15.0, -2.7, 4.0, 9.0, 1.2)
    body.box(soul, -3.4, -13.4, -2.9, 2.4, 5.0, 0.5)
    body.box(bone, -0.7, -15.4, -3.4, 1.2, 9.8, 0.8)
    for i in range(5):                                                        # ribs
        q = kid(body, (-0.4, -14.6 + i * 1.8, -3.2), (0, 0.18, 0.12 + 0.04 * i))
        q.box(bone, -3.6, -0.4, -0.4, 3.8, 0.85, 0.8)
        kid(q, (-3.5, 0, 0), (0, 0.95, 0)).box(bnd, -2.6, -0.38, -0.35, 2.8, 0.8, 0.75)
    for i in range(7):                                                        # spine showing down her back
        kid(body, (0, -15.4 + i * 2.1, 2.6), (0.3, 0, 0)).box(bone, -0.8, -0.7, -0.3, 1.6, 1.3, 1.3)
    A.belt(body, sdk, iron, 8.6, 5.6, -4.2, 1.2)
    for i in range(4):                                                        # keys
        k = kid(body, (2.0 + i * 0.7, -3.0, -3.3), (0, 0, (i - 1.5) * 0.16))
        k.box(iron, -0.18, 0, -0.18, 0.36, 3.4 + i % 2, 0.36)
        k.box(iron, -0.18, 2.6 + i % 2, -0.18, 1.0, 0.4, 0.36)
        k.box(iron, -0.55, -0.9, -0.2, 1.1, 1.0, 0.4)
    A.skirt(body, shr, 9.0, 6.0, -3.4, 20.6, 6, lean=-0.10, alt=sdk, flare=0.07, rag=0.22, t=0.5)
    A.skirt(body, veil, 9.6, 6.6, -3.6, 11.0, 5, lean=-0.14, alt=shr, rag=0.6, t=0.35)
    for n, s in LR:
        c = body.add(Part(f"coat_{n}", (s * 2.5, -16.0, 2.8), (0.12, 0, s * -0.06)))    # the train
        A.drape(c, shr, 6.2, 32.0, 6, alt=sdk, t=0.5, rag=0.3, seed=21 + s, fold=0.7)
        A.drape(c, veil, 5.0, 22.0, 5, at=(s * 0.4, 0.2, 0.9), alt=W.dk(veil), t=0.35, rag=0.55, seed=25 + s)
        m = body.add(Part(f"mantle_{n}", (s * 4.8, -16.0, 0), (0, 0, s * 0.2)))
        if s > 0:                                                             # raven feathers on the living shoulder
            for r in range(3):
                for i in range(6):
                    lock(m, hair if (i + r) % 2 else sdk, (0.6 + r * 0.9, -1.0 + r * 1.0, -2.8 + i * 1.1), (0.1 * (i - 2.5), 0, -0.7 + r * 0.12), 1.5, 5.2 - r * 0.6, 0.5)
        else:                                                                 # a wolf's skull on the dead one
            m.box(bone, -3.0, -2.0, -2.2, 4.0, 2.6, 4.6)
            m.box(bone, -2.6, -1.4, -5.8, 3.0, 1.8, 4.0)
            m.box("socket", -3.2, -1.2, -1.8, 0.5, 1.2, 1.4)
            m.box(soul, -3.3, -0.9, -1.5, 0.4, 0.7, 0.8)
            for i in range(4):
                m.box("tooth", -2.5, 0.3, -5.5 + i * 0.95, 0.5, 1.1, 0.5)
                m.box("tooth", -0.2, 0.3, -5.5 + i * 0.95, 0.5, 1.1, 0.5)
    # head
    head.pivot = (0, -17.0, -0.3)
    drum(head, pale, 1.5, -1.8, 2.6)
    head.box(pale, -0.1, -6.6, -2.5, 2.7, 6.0, 5.2)
    head.box(bone, -2.6, -6.6, -2.4, 2.6, 4.6, 5.0)
    A.eye(head, 1, (1.35, -3.8, -2.5), 1.3, 0.75, ("socket", "go_soul"), yaw=0.12, tilt=0.12, brow=hair, deep=0.5, blink=pale)
    head.box("socket", -2.15, -4.6, -2.65, 1.6, 1.6, 0.6)
    head.box(soul, -1.75, -4.1, -2.8, 0.8, 0.8, 0.4)
    kid(head, (0.05, -4.1, -2.5), (-0.2, 0, 0)).box(pale, 0, 0, -0.8, 0.6, 2.2, 1.0)
    head.box("socket", -0.55, -2.9, -2.65, 0.6, 1.0, 0.4)
    head.box("lip", 0.1, -1.45, -2.8, 1.2, 0.4, 0.5)
    head.box("lip", 0.1, -0.95, -2.75, 1.0, 0.35, 0.5)
    head.box(pale, 0, -1.0, -2.7, 1.7, 1.0, 1.6)
    head.box(bone, -2.2, -2.2, -2.6, 2.2, 0.6, 1.4)
    for i in range(4):
        head.box("tooth", -2.1 + i * 0.52, -1.65, -2.75, 0.4, 0.75, 0.45)
    j = head.add(Part("jaw", (0, -1.4, 0.4), (0.08, 0, 0)))
    j.box(bone, -2.2, 0.7, -3.0, 2.2, 0.8, 3.0)
    for i in range(4):
        j.box("tooth", -2.1 + i * 0.52, 0.1, -3.05, 0.4, 0.7, 0.45)
    hm = head.add(Part("mane", (0, -5.8, 0.6), (0.04, 0, 0)))
    for r in range(3):                                                        # black hair on one side, a few threads on the other
        for i in range(9):
            a = (i - 3) * 0.36
            if a < -0.4 and (i + r) % 3:
                continue
            lock(hm, hair if (i + r) % 3 else W.dk(hair), (math.sin(a) * 2.7, -0.8 + r * 1.3, math.cos(a) * 2.3 - 0.5), (0.12 + 0.06 * r, 0, -a * 0.12), 1.5, 15.0 - r * 1.6 - (i % 2), 0.8)
    for i in range(4):
        lock(hm, hair, (2.6, -0.4, -2.2 + i * 1.0), (0.05, 0, -0.06), 1.2, 12.0 - i, 0.8)
    A.dome(head, hair, 5.6, 1.5, 5.6, -6.2, 3)
    cr = kid(head, (0, -6.9, 0))
    for i in range(12):                                                       # a crown of ribs with an antler at each side
        a = i * math.pi / 6
        q = kid(cr, (math.sin(a) * 3.0, 0, -math.cos(a) * 2.9), (0, -a, 0))
        q.box(iron, -0.85, -0.5, -0.35, 1.7, 1.2, 0.7)
        l = 4.6 if i in (0, 1, 11) else 3.0
        t = kid(q, (0, -0.3, 0), (0.3, 0, 0))
        t.box(bone, -0.34, -l * 0.6, -0.34, 0.68, l * 0.62, 0.68)
        kid(t, (0, -l * 0.56, 0), (-0.55, 0, 0)).box(bone, -0.24, -l * 0.5, -0.24, 0.48, l * 0.52, 0.48)
    for n, s in LR:
        a = head.add(Part(f"horn_{n}", (s * 2.7, -6.9, 0.2), (-0.1, 0, s * 0.62)))
        m = bone if s > 0 else bnd
        a.box(m, -0.62, -5.0, -0.62, 1.24, 5.2, 1.24, s < 0)
        t = a.add(Part(f"horn_{n}_tip", (0, -4.8, 0), (-0.25, 0, s * -0.55)))
        t.box(m, -0.5, -5.2, -0.5, 1.0, 5.4, 1.0, s < 0)
        kid(t, (0, -5.0, 0), (0.3, 0, s * -0.35)).box(m, -0.32, -3.6, -0.32, 0.64, 3.8, 0.64)
        for k, (y, l, r) in enumerate(((-1.8, 3.6, 0.9), (-3.6, 3.0, 0.8))):
            kid(a, (0, y, 0), (-0.9, 0, s * 0.2)).box(m, -0.32, -l, -0.32, 0.64, l, 0.64)
            kid(t, (0, y, 0), (-0.8 + k * 0.3, 0, s * r)).box(m, -0.3, -l, -0.3, 0.6, l, 0.6)
    # arms: one of flesh, one of bone
    A.cuff(e["fore_l"], 1, shr, iron, 0.4, 6.0, 3.4, 3.4)
    A.drape(e["fore_l"], veil, 3.6, 8.0, 3, at=(0, 1.0, 1.4), rx=0.2, rag=0.6, alt=shr, t=0.35)
    A.hand(e["arm_l"], 1, 2.4, pale, sdk, fingers=4, fl=2.8, palm=1.9, curl=0.25, claw=0.8, y=-0.4)
    fr, ar = e["fore_r"], arm_of(body, "r")
    for p, l in ((ar, 7.4), (fr, 7.4)):
        for i in range(3):
            kid(p, (0, 0.6 + i * 2.3, 0), (0, 0.4 * i, 0.12)).box(bone, -1.5, 0, -1.5, 3.0, 0.9, 3.0)
        blob(p, bone, 0, 0, 0, 1.5)
    A.drape(ar, shr, 4.2, 8.6, 3, at=(0, 0.4, 1.4), rx=0.15, rag=0.65, alt=sdk, t=0.4, seed=6)
    A.fist(e["arm_r"], -1, 2.7, bone, bnd, y=0.0, h=2.4)
    # the rake
    h = e["arm_r"].add(Part("hand_r", (0, 1.4, 0), (0.80, 0, 0)))
    grip(h, bone, shr, -26, 15, 0.52, step=3.4)
    A.shard(h, iron, (0, 14.6, 0), (math.pi, 0, 0), 1.0, 2.6)
    for s in (1, -1):
        q = kid(h, (0, -25.6, 0), (0, 0, s * 0.10))
        q.box(iron, 0 if s > 0 else -8.0, -0.8, -0.7, 8.0, 1.6, 1.4, s < 0)
        kid(h, (0, -21.4, 0), (0, 0, s * 0.72)).box(bnd, -0.4, -5.4, -0.4, 0.8, 5.6, 0.8)
        for i in range(5):                                                    # teeth as long as a man's arm, bent forward
            t = kid(q, (s * (0.8 + i * 1.75), 0.2, -0.4), (0.12, 0, s * -0.04 * i))
            t.box(iron, -0.45, -0.4, -4.4, 0.9, 0.9, 4.6)
            k = kid(t, (0, 0, -4.2), (0.8, 0, 0))
            k.box("go_steel", -0.36, -0.36, -3.4, 0.72, 0.72, 3.6)
            kid(k, (0, 0, -3.2), (0.4, 0, 0)).box("go_steel", -0.2, -0.2, -1.6, 0.4, 0.4, 1.8)
    h.box(bone, -1.3, -28.6, -1.1, 2.6, 2.6, 2.4)
    for s in (1, -1):
        sb(h, soul, s, 0.25, -27.8, -1.35, 0.7, 0.8, 0.4)
    lan = h.add(Part("strap0", (0, -20.0, 0.9), (-0.8, 0, 0)))                    # a lantern with somebody in it
    lan.box(iron, -0.15, 0, -0.15, 0.3, 2.4, 0.3)
    lan.box(iron, -1.3, 2.2, -1.3, 2.6, 0.6, 2.6)
    lan.box(soul, -0.8, 2.9, -0.8, 1.6, 2.2, 1.6)
    for x in (-1.2, 0.8):
        for z in (-1.2, 0.8):
            lan.box(iron, x, 2.6, z, 0.4, 2.8, 0.4)
    lan.box(iron, -1.4, 5.2, -1.4, 2.8, 0.6, 2.8)
    ed = h.add(Part("f2_edge", (0, 0, 0)))
    for i in range(9):
        lock(ed, soul, ((i - 4) * 1.9, -26.2, 0), (-0.2, 0, (i - 4) * 0.07), 0.9, 4.4 + (i % 3) * 0.8, 0.5, up=True)
    for i, a in enumerate((0.4, 2.5, 4.6)):                                     # three of the dead go with her
        o = body.add(Part(f"f2_orb{i + 1}", (math.cos(a) * 12, -12, math.sin(a) * 12)))
        o.box(bone, -1.2, -1.8, -1.2, 2.4, 2.0, 2.4)
        o.box(bone, -0.8, 0.1, -1.1, 1.6, 0.9, 1.6)
        for s in (1, -1):
            sb(o, soul, s, 0.25, -1.1, -1.4, 0.7, 0.7, 0.4)
        for k in range(5):
            lock(o, soul, (math.sin(k * 1.26) * 0.8, -0.6, 0.3 + math.cos(k * 1.26) * 0.8), (0.7, 0, 0), 0.9, 4.4 + (k % 2), 0.5)
    arm_of(body, "r").rot, arm_of(body, "l").rot = (-0.82, 0, 0.18), (-0.26, 0, -0.10)
    return root


# id, builder, texture size, rift variant (the idol of stone), preview scale, preview centre y
MOBS = [
    ("poseidon", poseidon, (256, 128), True, 5, -4),
    ("thor", thor, (256, 128), True, 5.5, 0),
    ("ares", ares, (256, 128), True, 5, -4),
    ("hel", hel, (256, 128), True, 5, -4),
]
IDOLS = {m[0] for m in MOBS}
