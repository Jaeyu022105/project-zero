"""Ruinhorn, the Gatebreaker: the A/S gate boss. Model, texture, glow layer and previews.

Run from the repo root:  python tools/mobs/ruinhorn.py [--preview DIR]

Writes the createBodyLayer() body into client/mob/RuinhornModel.java (between the GENERATED markers),
textures/entity/ruinhorn.png and textures/entity/ruinhorn_glow.png (lit parts only, RenderType.eyes).

Our own design (AGENTS.md §3): a four-legged rift beast that shoulders gates open from the inside.
Front-heavy like a bull gorilla: thick forelegs that knuckle-walk, short hind legs. Its back and brow are
plated with slabs of broken gate stone (basalt grey, pale edges) cracked by glowing violet rift seams.
The head is a battering ram: a stone brow plate with two forward-swept horns and a crystal crown horn.
A three-segment tail ends in a stone club bound by a rift ring. Eyes burn violet.
Drawn at 3.4x in RuinhornRenderer: about 6.6 blocks at the shoulder hump, the horn crown to ~8.
"""
from __future__ import annotations

import math
import sys
from pathlib import Path

import numpy as np

sys.path.insert(0, str(Path(__file__).parent))
import beasts  # noqa: E402  (reuses the beast painter)
import anatomy as A  # noqa: E402
from anatomy import kid, lock, rock, sb  # noqa: E402
from mobmodel import Part, pack, java_layer, render  # noqa: E402

ROOT = Path(__file__).resolve().parents[2]
JAVA = ROOT / "src/main/java/com/projectzero/client/mob/RuinhornModel.java"
TEX_DIR = ROOT / "src/main/resources/assets/projectzero/textures/entity"

beasts.MATS.update({
    "rh_hide": ((68, 60, 70), (100, 90, 104), (40, 35, 44), "skin", False),
    "rh_stone": ((92, 90, 100), (128, 126, 138), (54, 52, 62), "plate", False),
    "rh_stone_dark": ((66, 63, 74), (92, 88, 100), (40, 38, 46), "plate", False),
    "rh_seam": ((170, 96, 255), (232, 200, 255), (104, 46, 190), "rift", True),
    "rh_crystal": ((182, 92, 236), (236, 186, 255), (110, 50, 170), "crystal", True),
    "rh_horn": ((196, 188, 172), (226, 220, 204), (138, 130, 116), "bands", False),
    "rh_hide_dark": ((42, 37, 44), (64, 58, 68), (24, 21, 27), "skin", False),
    "rh_mane": ((46, 40, 52), (78, 70, 88), (24, 20, 28), "pelt", False),
    "rh_mane_tip": ((74, 64, 84), (108, 96, 122), (44, 38, 52), "pelt", False),
    "rh_iron": ((88, 70, 58), (124, 102, 86), (50, 38, 32), "plate", False),
    "rh_crystal_tip": ((228, 176, 255), (255, 236, 255), (168, 100, 220), "crystal", True),
    "rh_horn_dark": ((138, 128, 112), (168, 158, 140), (92, 84, 72), "bands", False),
    "rh_knuckle": ((42, 38, 44), (68, 62, 70), (24, 22, 26), "smooth", False),
    "rh_eye": ((240, 176, 255), (255, 236, 255), (150, 80, 210), "eye", True),
    "rh_mouth": ((96, 40, 52), (126, 60, 70), (60, 22, 30), "skin", False),
})


def hull(p, mat, w, h, d, x=0.0, y=0.0, z=0.0):
    """A rounded barrel section centred on x, y and running from z to z + d."""
    for a, c, e in ((1, 0.62, 0.08), (0.62, 1, 0.08), (0.84, 0.84, 0.0)):
        p.box(mat, x - w * a / 2, y - h * c / 2, z + d * e, w * a, h * c, d * (1 - 2 * e))


def gate_slab(p, at, rot, w, h, d, seam=True, iron=False, mat="rh_stone", rune=0):
    """A piece of the gate it broke: a chipped slab with a raised border, a glowing crack or a carved rune, sometimes
    a torn hinge strap. Lies in x and z, d thick (up is -y)."""
    q = kid(p, at, rot)
    rock(q, mat, -w / 2, -d, -h / 2, w, d, h, 0.08)
    for sg in (1, -1):                                                         # moulded border
        q.box("rh_stone_dark", sg * w * 0.42 - 0.35, -d - 0.4, -h * 0.44, 0.7, 0.6, h * 0.88)
        q.box("rh_stone_dark", -w * 0.42, -d - 0.4, sg * h * 0.42 - 0.35, w * 0.84, 0.6, 0.7)
    if rune:
        q.box("rh_seam", -0.35, -d - 0.25, -h * 0.28, 0.7, 0.5, h * 0.56)
        for k in range(rune):
            kid(q, (0, -d - 0.1, -h * 0.16 + k * h * 0.2), (0, 0.6 * (-1) ** k, 0)).box("rh_seam", -w * 0.24, -0.15, -0.3, w * 0.48, 0.5, 0.6)
    elif seam:
        r = kid(q, (-w * 0.12, -d - 0.05, -h * 0.4), (0, 0.35, 0))
        r.box("rh_seam", -0.3, -0.2, 0, 0.6, 0.5, h * 0.42)
        r = kid(r, (0, 0, h * 0.4), (0, -0.8, 0))
        r.box("rh_seam", -0.27, -0.2, 0, 0.54, 0.5, h * 0.36)
        kid(r, (0, 0, h * 0.12), (0, 1.3, 0)).box("rh_seam", -0.22, -0.2, 0, 0.44, 0.5, h * 0.22)
    if iron:
        q.box("rh_iron", -w * 0.52, -d - 0.6, -0.9, w * 1.04, 0.7, 1.8)
        for k in range(4):
            q.box("rh_iron", -w * 0.42 + k * w * 0.26, -d - 1.0, -0.5, 1.0, 0.6, 1.0)
    return q


def build() -> Part:
    HI, HD, ST, SD, SE, CR, HN, KN = "rh_hide", "rh_hide_dark", "rh_stone", "rh_stone_dark", "rh_seam", "rh_crystal", "rh_horn", "rh_knuckle"
    root = Part("root")
    body = root.add(Part("body", (0, 3.0, 0), (-0.05, 0, 0)))
    for z, d, w, h, y in ((-13.5, 6.0, 18.0, 15.0, -1.5), (-9.0, 7.0, 18.5, 14.5, -1.2), (-3.5, 7.0, 16.5, 12.8, -0.4), (2.0, 6.0, 15.0, 11.5, -0.6), (6.5, 5.0, 14.5, 10.5, -1.2)):
        hull(body, HI, w, h, d, 0, y, z)                                          # a deep chest tapering to lean haunches
    hull(body, HD, 13.5, 10.0, 2.6, 0, -1.2, 10.2)
    for s in (1, -1):
        for i in range(5):                                                      # ribs under the hide, and folds at the belly
            q = kid(body, (s * 7.6, -2.8, -5.0 + i * 2.5), (0.18, 0, s * 0.12))
            sb(q, HD if i % 2 else HI, s, -0.6, -1.6, -0.6, 1.5, 6.8 - i * 0.4, 1.2)
        for i in range(3):
            kid(body, (s * 4.2, 5.0, -8 + i * 4), (0, 0.2 * s, s * -0.3)).box(HD, -2.4, -0.5, -1.4, 4.8, 1.0, 2.4)
    A.coat(body, "rh_mane", 8.0, (-5.0, -2.2, 0.6), (-13.0, 8.0, 9), 3.6, w=1.8, t=0.8, lean=0.7, out=0.18, tip="rh_mane_tip",
           half_at=lambda y, z: 8.7 - 0.10 * max(0, z + 4) - 0.25 * max(0, y))
    for i in range(9):                                                          # belly fringe
        lock(body, "rh_mane" if i % 2 else "rh_mane_tip", ((i % 3 - 1) * 2.4, 5.0, -11.0 + i * 2.0), (0.4, 0, (i % 3 - 1) * -0.1), 1.8, 3.4, 0.9, "rh_mane_tip")

    # the broken gate on its back: lintel blocks over the hump, voussoirs down the spine, a slab on each shoulder and haunch
    hull(body, SD, 17.0, 7.0, 11.0, 0, -8.6, -14.0)
    gate_slab(body, (0, -11.2, -8.6), (0.06, 0, 0), 9.0, 10.5, 1.8, rune=3)
    for s in (1, -1):
        gate_slab(body, (s * 7.0, -9.8, -9.4), (0.05, s * 0.06, s * 0.42), 7.4, 10.0, 1.8, iron=s > 0)
        gate_slab(body, (s * 9.8, -6.0, -8.8), (0.02, 0, s * 1.05), 6.2, 9.0, 1.6, mat=SD if s > 0 else ST)
        gate_slab(body, (s * 5.2, -7.0, 1.2), (-0.10, s * -0.12, s * 0.36), 6.4, 6.2, 1.5, mat=SD, seam=s < 0)
        gate_slab(body, (s * 5.0, -6.4, 7.6), (-0.14, s * 0.10, s * 0.42), 7.0, 5.6, 1.6, iron=s < 0)
        gate_slab(body, (s * 7.9, -3.6, 7.4), (0, 0, s * 1.15), 4.6, 5.4, 1.2, seam=s > 0, mat=SD)
    for i, z in enumerate((-3.2, -0.6, 2.0, 4.6, 7.4, 9.8)):                      # arch stones along the spine with light between
        q = kid(body, (0, -7.4 + 0.12 * i, z), (-0.16, 0, 0.05 * (-1) ** i))
        rock(q, ST if i % 2 else SD, -2.4 + 0.1 * i, -2.2, -1.0, 4.8 - 0.2 * i, 2.6, 2.2, 0.12)
        q.box(SE, -1.8, -1.5, 1.1, 3.6, 1.0, 0.5)
    A.rubble(body, (ST, SD), (-8.5, -11.0, -14.0, 17.0, 5.0, 11.0), 18, 5, (1.2, 2.6), 1.0)
    for i in range(7):                                                          # broken teeth of masonry along the hump's front edge
        x = -7.5 + i * 2.5
        q = kid(body, (x, -9.8 + abs(x) * 0.22, -14.4), (0.3, 0, x * 0.03))
        rock(q, ST if i % 2 else SD, -1.1, -2.2 - (i * 3 % 4) * 0.4, -0.9, 2.2, 3.4, 2.0, 0.1)
    for i, (z, h) in enumerate(((-12.5, 6.5), (-8.5, 8.0), (-4.5, 5.5))):
        sp = body.add(Part(f"spine{i}", (0, -12.4 if i < 2 else -9.4, z), (-0.45 - i * 0.05, 0, 0)))
        A.shard(sp, CR, (0, 0.6, 0), (0, 0.4 * i, 0), 2.8, h + 1.4, "rh_crystal_tip")     # crystal bursting through, a clump each
        for k, (x, rz, f) in enumerate(((1.5, 0.5, 0.66), (-1.5, -0.55, 0.58), (0.9, 0.2, 0.42), (-0.8, -0.2, 0.46))):
            A.shard(sp, CR, (x, 0.8, 0.8 - 0.8 * (k % 2) * 2), (0.35 * (-1) ** k, 0.5 * k, rz), 1.8 - 0.2 * k, h * f + 1, "rh_crystal_tip")

    head = body.add(Part("head", (0, -2.0, -14.0), (0.15, 0, 0)))
    hull(head, HI, 12.0, 11.0, 9.5, 0, 0.0, -8.5)                                # skull
    hull(head, HD, 13.0, 12.5, 4.0, 0, 0.0, -1.0)                                # neck roll
    m = dict(fur=HI, dark=HD, nose=KN, socket="socket", lip="lip", tooth="ivory", tongue="tongue", mouth="rh_mouth")
    A.muzzle(head, m, -7.8, 7.4, 9.6, 7.4, 6.4, 5.0, -1.4, nose=1.5, steps=3, tooth_n=5, fang_h=2.2)
    # battering-ram brow: three gate blocks bolted across the forehead, cracked with light
    for i, (x, w, h) in enumerate(((-4.7, 4.8, 6.4), (0.0, 5.2, 7.6), (4.7, 4.8, 6.4))):
        q = kid(head, (x, -4.0, -8.4), (-0.32, x * 0.035, x * 0.035))
        rock(q, ST if i != 1 else SD, -w / 2, -h * 0.72, -3.2, w, h, 4.8, 0.09)
        q.box(SD if i != 1 else ST, -w * 0.36, -h * 0.55, -3.6, w * 0.72, h * 0.62, 0.8)
        if i == 1:
            for k in range(3):
                kid(q, (0, -h * 0.4 + k * 1.7, -3.6), (0, 0, 0.7 * (-1) ** k)).box(SE, -1.3, -0.3, -0.3, 2.6, 0.6, 0.6)
            q.box(SE, -0.35, -h * 0.55, -3.8, 0.7, h * 0.6, 0.5)
        else:
            r = kid(q, (0.4, -h * 0.5, -3.6), (0, 0, 0.35))
            r.box(SE, -0.3, 0, -0.3, 0.6, 2.6, 0.6)
            kid(r, (0, 2.4, 0), (0, 0, -0.8)).box(SE, -0.27, 0, -0.3, 0.54, 2.2, 0.6)
    for x in (-2.45, 2.45):                                                     # iron cramps holding them together
        kid(head, (x, -6.6, -11.4), (-0.32, 0, 0)).box("rh_iron", -1.3, -0.5, -0.6, 2.6, 1.0, 0.8)
    for side, s in (("left", 1), ("right", -1)):
        A.eye(head, s, (5.0, -2.1, -10.0), 3.0, 1.8, ("socket", "rh_eye"), yaw=0.32, tilt=0.30, brow=SD, slit="socket", deep=1.2)
        q = kid(head, (s * 5.6, 1.4, -5.6), (0.05, s * -0.25, s * -0.06))              # cheek plate and jaw muscle
        rock(q, SD, -1.0, -1.8, -2.6, 2.0, 4.0, 5.2)
        hull(head, HI, 3.6, 6.0, 5.0, s * 4.6, 2.0, -5.6)
        for i in range(5):                                                      # a ruff of coarse mane behind the jaw
            lock(head, "rh_mane" if i % 2 else "rh_mane_tip", (s * (5.8 - 0.2 * i), -3.0 + i * 1.9, -0.6), (0.55, 0, s * (-0.75 + 0.12 * i)), 2.0, 4.6, 1.0, "rh_mane_tip")
        ear = kid(head, (s * 6.2, -3.6, -3.4), (0.35, s * 0.2, s * 1.15))
        A.ear(ear, s, HI, "rh_mouth", 2.2, 4.2, 0.9)
        hn = head.add(Part(f"{side}_horn", (s * 5.2, -6.5, -7.6), (0.95, s * -0.35, s * 0.3)))
        q = kid(hn, (0, 0.6, 0))                                                 # a stone boss the horn grows from
        rock(q, SD, -3.0, -2.2, -3.0, 6.0, 3.0, 6.0)
        for i, (w, y, l) in enumerate(((4.6, -4.2, 3.0), (4.2, -7.0, 3.2), (3.8, -10.0, 3.4))):
            for a, c in ((1, 0.7), (0.7, 1)):
                hn.box(HN, -w * a / 2, y, -w * c / 2, w * a, l, w * c)
            hn.box("rh_horn_dark", -w * 0.45, y + l - 0.5, -w * 0.45, w * 0.9, 0.7, w * 0.9)      # growth rings
        kid(hn, (s * 1.2, -4.0, -2.2), (0, 0, 0.3)).box(SE, -0.3, -2.4, -0.2, 0.6, 3.0, 0.5)       # a crack that glows
        tip = hn.add(Part(f"{side}_horn_tip", (0, -9.6, 0), (0.55, 0, s * 0.1)))
        for i, (w, y, l) in enumerate(((3.2, -3.2, 3.6), (2.6, -5.8, 3.0))):
            for a, c in ((1, 0.7), (0.7, 1)):
                tip.box(HN, -w * a / 2, y, -w * c / 2, w * a, l, w * c)
            tip.box("rh_horn_dark", -w * 0.45, y + l - 0.6, -w * 0.45, w * 0.9, 0.6, w * 0.9)
        q = kid(tip, (0, -5.6, 0), (0.30, 0, 0))
        q.box("ivory", -0.95, -1.8, -0.95, 1.9, 2.0, 1.9)
        q.box("ivory", -0.5, -3.2, -0.5, 1.0, 1.6, 1.0)
        A.horn(head, s, HN, (6.4, 0.6, -5.0), (0.9, -0.2, 0.9), ((2.6, 2.0, 0, 0), (2.2, 1.5, 0.4, -0.2), (1.8, 0.9, 0.4, -0.2)), tip="ivory")   # a smaller second pair
    crown = head.add(Part("crown_horn", (0, -7.2, -7.0), (0.45, 0, 0)))
    rock(crown, SD, -2.0, -2.6, -2.0, 4.0, 3.6, 4.0)
    rock(crown, ST, -1.5, -5.0, -1.5, 3.0, 3.0, 3.0)
    for i in range(4):
        a = i * math.pi / 2 + 0.78
        A.shard(crown, CR, (math.sin(a) * 1.6, -1.6, math.cos(a) * 1.6), (-math.cos(a) * 0.5, 0, math.sin(a) * 0.5), 1.1, 3.2, "rh_crystal_tip")
    ct = crown.add(Part("crown_tip", (0, -4.8, 0), (0.25, 0, 0)))
    A.shard(ct, CR, (0, 0.4, 0), (0, 0.4, 0), 2.4, 6.0, "rh_crystal_tip")
    jaw = head.add(Part("jaw", (0, 4.0, -4.0), (0, 0, 0)))
    A.lower_jaw(jaw, m, 9.4, 8.4, 6.0, h=2.2, tooth_n=5, fang_h=1.8)
    for s in (1, -1):
        A.horn(jaw, s, "ivory", (3.6, 0.8, -8.0), (0.25, 0, 0.30), ((2.0, 1.4, 0, 0), (1.8, 0.9, -0.3, -0.2)))        # lower tusks curling out
    for i in range(7):                                                              # beard
        lock(jaw, "rh_mane" if i % 2 else "rh_mane_tip", ((i - 3) * 1.05, 2.4, -6.6 + 0.4 * abs(i - 3)), (0.35, 0, (3 - i) * -0.06), 1.4, 4.6 - 0.5 * abs(i - 3), 0.9, "rh_mane_tip")

    for side, s in (("left", 1), ("right", -1)):
        arm = body.add(Part(f"{side}_arm", (s * 9.0, 1.0, -9.0), (0.20, 0, 0)))
        for w, y, h in ((8.2, -3.0, 6.0), (7.8, 1.4, 5.0), (6.4, 5.4, 5.6)):            # shoulder, biceps, the narrowing above the elbow
            for a, c in ((1, 0.66), (0.66, 1), (0.85, 0.85)):
                arm.box(HI, -w * a / 2, y, -w * c / 2, w * a, h, w * c)
        for i in range(3):                                                          # lapped shoulder stones
            q = kid(arm, (s * (2.6 + 0.5 * i), -3.2 + i * 2.5, 0), (0, 0, s * (0.75 - 0.05 * i) if i == 0 else s * (1.15 + 0.1 * i)))
            rock(q, ST if i % 2 == 0 else SD, -2.6 + 0.2 * i, -1.6, -4.6 + 0.5 * i, 5.2 - 0.4 * i, 1.8, 9.2 - i, 0.09)
            q.box(SE, -1.8, -1.8, -2.4 + i, 0.6, 0.5, 4.0 - i * 0.6)
            q.box(SE, -1.8, -1.8, -0.4, 2.4 - 0.4 * i, 0.5, 0.6)
        for i in range(6):                                                          # shaggy back of the arm
            lock(arm, "rh_mane" if i % 2 else "rh_mane_tip", (s * (-1.6 + (i % 3) * 1.6), 2.2 + (i // 3) * 3.4, 3.4), (0.45, 0, 0), 1.9, 4.4, 1.0, "rh_mane_tip")
        fore = arm.add(Part(f"{side}_forearm", (0, 10.0, 0), (-0.30, 0, 0)))
        A.blob(fore, HD, 0, 0.0, 0.8, 3.4)                                              # elbow
        for w, y, h in ((7.2, 0.4, 4.6), (6.4, 4.4, 3.8)):
            for a, c in ((1, 0.66), (0.66, 1), (0.85, 0.85)):
                fore.box(HI, -w * a / 2, y, -w * c / 2, w * a, h, w * c)
        for i in range(3):                                                          # shin guard of stacked masonry
            q = kid(fore, (0, 1.2 + i * 2.3, -3.6), (-0.12, 0, 0.04 * (-1) ** i))
            rock(q, SD if i % 2 else ST, -3.2 + 0.2 * i, -1.0, -1.1, 6.4 - 0.4 * i, 2.6, 2.0, 0.1)
            if i == 1:
                q.box(SE, -1.8, 0.0, -1.35, 3.6, 0.6, 0.5)
        for i in range(5):
            lock(fore, "rh_mane" if i % 2 else "rh_mane_tip", (s * (-2.0 + i), 2.6 + (i % 2) * 1.4, 3.0), (0.35, 0, 0), 1.6, 4.2, 0.9, "rh_mane_tip")
        fist = kid(fore, (0, 7.9, 0), (0.10, 0, 0))                                     # curled fingers it walks on
        for a, c in ((1, 0.72), (0.76, 1)):
            fist.box(KN, -4.0 * a, 0, -3.8 * c, 8.0 * a, 2.3, 7.2 * c)
        for i in range(4):
            q = kid(fist, (-2.95 + i * 1.97, 0.2, -3.4), (0.05, (i - 1.5) * -0.08, 0))
            q.box(KN, -0.9, -0.5, -1.7, 1.8, 2.6, 2.2)
            q.box(SD, -0.75, -0.95, -1.2, 1.5, 0.9, 1.5)                                  # a stone callus on each knuckle
            q.box("ivory", -0.45, 1.0, -2.4, 0.9, 1.0, 1.0)
        kid(fist, (s * -3.6, 0.6, -1.2), (0, s * 0.5, 0)).box(KN, -0.9, -0.6, -2.2, 1.8, 2.0, 3.0)      # thumb

        thigh = body.add(Part(f"{side}_leg", (s * 7.0, 3.0, 7.0), (-0.32, 0, 0)))
        for w, d, y, h in ((6.4, 8.4, -3.4, 5.4), (6.0, 7.2, 1.4, 4.0), (5.0, 5.6, 4.8, 3.8)):
            for a, c in ((1, 0.66), (0.66, 1), (0.85, 0.85)):
                thigh.box(HI, -w * a / 2, y, -d * c / 2 + 0.4, w * a, h, d * c)
        q = kid(thigh, (s * 2.6, -1.0, 0.2), (0, 0, s * 1.35))
        rock(q, SD, -2.6, -1.4, -3.4, 5.2, 1.6, 6.8, 0.1)
        q.box(SE, -1.6, -1.6, -1.6, 0.6, 0.5, 3.4)
        for i in range(5):
            lock(thigh, "rh_mane" if i % 2 else "rh_mane_tip", (s * (0.4 + (i % 2) * 1.4), 0.6 + i * 1.2, 3.4 - 0.2 * i), (0.5, 0, s * -0.1), 1.7, 4.0, 0.9, "rh_mane_tip")
        shin = thigh.add(Part(f"{side}_shin", (0, 8.0, 0), (0.62, 0, 0)))
        A.blob(shin, HD, 0, -0.2, -0.4, 2.8)                                            # knee
        for w, y, h in ((5.0, 0.4, 4.6), (4.2, 4.4, 5.0)):
            for a, c in ((1, 0.66), (0.66, 1), (0.85, 0.85)):
                shin.box(HI, -w * a / 2, y, -w * c / 2, w * a, h, w * c)
        A.fang(shin, SD, (0, 2.0, 2.4), 2.4, 1.6, (1.9, 0, 0))                            # hock spur
        for i in range(4):
            lock(shin, "rh_mane_tip" if i % 2 else "rh_mane", (s * (-1.5 + i), 4.4, 1.8), (0.3, 0, 0), 1.4, 3.8, 0.8, "rh_mane_tip")
        ft = kid(shin, (0, 9.4, 0), (-0.25, 0, 0))                                        # the foot stays flat on the ground
        for a, c in ((1, 0.8), (0.78, 1)):
            ft.box(KN, -3.0 * a, -0.6, -3.0 * c, 6.0 * a, 2.0, 5.8 * c)
        for i in range(3):
            q = kid(ft, (-1.9 + i * 1.9, -0.5, -2.6), (0.05, (i - 1) * -0.12, 0))
            q.box(KN, -0.9, -0.1, -1.8, 1.8, 2.0, 2.4)
            q.box("claw", -0.6, 0.5, -3.0, 1.2, 1.4, 1.6)

    t1 = body.add(Part("tail1", (0, -3.0, 10.0), (-0.45, 0, 0)))
    hull(t1, HI, 5.8, 5.6, 6.4, 0, 0, 0)
    t2 = t1.add(Part("tail2", (0, 0, 5.6), (-0.25, 0, 0)))
    hull(t2, HI, 4.6, 4.4, 6.2, 0, 0, 0)
    t3 = t2.add(Part("tail3", (0, 0, 5.6), (-0.15, 0, 0)))
    hull(t3, HI, 3.6, 3.6, 5.4, 0, 0, 0)
    for t, w, n in ((t1, 4.6, 3), (t2, 3.8, 3), (t3, 3.0, 2)):                             # stone scutes, light under each
        for i in range(n):
            q = kid(t, (0, -w * 0.5, 0.8 + i * 1.9), (-0.30, 0, 0.05 * (-1) ** i))
            rock(q, SD if i % 2 else ST, -w * 0.42, -1.2, -0.4, w * 0.84, 1.4, 2.0, 0.12)
            q.box(SE, -w * 0.26, -0.5, 1.5, w * 0.52, 0.6, 0.5)
        for s in (1, -1):
            lock(t, "rh_mane", (s * w * 0.48, 0.2, 2.2), (1.0, 0, s * -0.3), 1.4, 3.6, 0.8, "rh_mane_tip")
    club = t3.add(Part("tail_club", (0, 0, 4.6), (0, 0, 0)))
    rock(club, ST, -3.2, -3.2, 0, 6.4, 6.4, 6.0, 0.16)                                       # the keystone of the gate, swung as a mace
    A.rubble(club, (SD, ST), (-3.2, -3.2, 0, 6.4, 6.4, 6.0), 10, 9, (1.2, 2.4), 0.9)
    for r in range(2):
        kid(club, (0, 0, 2.6), (0, 0, r * 0.785)).box(SE, -3.0, -3.0, -0.4, 6.0, 6.0, 0.8)       # rift ring binding it
    for i in range(6):
        a = i * math.pi / 3
        q = kid(club, (math.sin(a) * 2.8, -math.cos(a) * 2.8, 3.2), (0, 0, a))
        A.shard(q, SD if i % 2 else CR, (0, 0.4, 0), (-0.35, 0, 0), 1.8, 3.4, "rh_crystal_tip" if i % 2 == 0 else ST)
    return root


def main():
    preview = None
    if "--preview" in sys.argv:
        preview = Path(sys.argv[sys.argv.index("--preview") + 1])
        preview.mkdir(parents=True, exist_ok=True)
    root = build()
    tw, th = 512, 256
    used = pack(root, tw, th)
    tex, glow = beasts.paint(root, tw, th, 7301)
    tex.save(TEX_DIR / "ruinhorn.png")
    glow.save(TEX_DIR / "ruinhorn_glow.png")
    src = JAVA.read_text(encoding="utf-8")
    a = src.index("// GENERATED-START")
    b = src.index("// GENERATED-END")
    src = src[:a] + "// GENERATED-START (tools/mobs/ruinhorn.py)\n" + java_layer(root, tw, th) + "\n        " + src[b:]
    JAVA.write_text(src, encoding="utf-8")
    print(f"ruinhorn: uv rows {used}/{th}")
    if preview:
        for name, view in (("front", (35, 15)), ("side", (90, 5)), ("back", (215, 20)), ("top", (60, 50))):
            render(root, tex, {}, view=view, size=(800, 640), scale=9.0,
                   center=np.array([0, 6, 0], float)).save(preview / f"ruinhorn_{name}.png")


if __name__ == "__main__":
    main()
