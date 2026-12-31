"""Monsters, floor keepers and the Bound Veilkeeper of the two hidden realms (DESIGN-DOCUMENT §16h, §28b).

Run on its own: it paints textures/entity/wave/<id>.png like tools/mobs/wave.py, and writes the bodies to
client/reach/ReachLayers.java, which adds its part names to WaveLayers so that WaveModel animates them.
    python tools/mobs/reach_beasts.py [--preview DIR] [--only a,b]
"""
from __future__ import annotations

import math
import sys
from pathlib import Path

import numpy as np

import wave as W

sys.modules.setdefault("wave", W)
import anatomy as A
from anatomy import kid, lock, sb
from den_beasts_2 import LR, arm_of, blob, drum, leg_of
from gods import bare_arm, grip, torso
from mobmodel import Part, java_layer, pack, render
from myth_beasts import chain, ring
import joints

W.MATS.update({
    "rb_marble": ((226, 222, 212), (252, 250, 244), (176, 170, 164), "rock", False),
    "rb_vein": ((206, 170, 92), (246, 220, 150), (146, 110, 48), "metal", False),
    "rb_white": ((236, 234, 230), (255, 255, 255), (190, 188, 198), "fur", False),
    "rb_plume": ((224, 222, 226), (252, 252, 255), (166, 166, 188), "fur", False),
    "rb_tip": ((214, 178, 104), (248, 222, 154), (156, 116, 52), "fur", False),
    "rb_cloth": ((198, 200, 214), (232, 234, 244), (142, 144, 170), "cloth", False),
    "rb_blue": ((92, 118, 168), (140, 166, 212), (54, 72, 116), "cloth", False),
    "rb_brass": ((178, 134, 66), (232, 194, 116), (110, 76, 32), "metal", False),
    "rb_steel": ((176, 182, 194), (236, 240, 248), (116, 122, 140), "metal", False),
    "rb_bark": ((150, 128, 104), (190, 168, 140), (100, 82, 66), "grain", False),
    "rb_bloom": ((244, 214, 206), (255, 244, 236), (214, 160, 160), "fur", False),
    "rb_leaf": ((214, 196, 116), (244, 232, 168), (160, 138, 66), "fur", False),
    "rb_leg": ((120, 128, 146), (164, 172, 190), (78, 84, 104), "skin", False),
    "rb_dark": ((40, 38, 48), (70, 66, 80), (20, 18, 26), "rock", False),
    "rb_cinder": ((62, 56, 58), (96, 86, 86), (34, 30, 34), "rock", False),
    "rb_hide": ((78, 64, 62), (116, 96, 90), (46, 36, 38), "skin", False),
    "rb_hide_dk": ((50, 40, 44), (80, 66, 68), (28, 22, 28), "skin", False),
    "rb_ash": ((146, 138, 134), (184, 176, 170), (98, 92, 92), "skin", False),
    "rb_bone": ((196, 184, 160), (232, 222, 200), (132, 120, 100), "bone", False),
    "rb_iron": ((86, 80, 84), (134, 126, 130), (48, 44, 50), "metal", False),
    "rb_rust": ((126, 72, 46), (174, 108, 70), (76, 42, 30), "metal", False),
    "rb_wing": ((92, 48, 42), (136, 74, 60), (54, 28, 28), "wing", False),
    "rb_pale": ((172, 166, 170), (206, 200, 204), (118, 112, 122), "skin", False),
    "rb_halo": ((255, 226, 150), (255, 252, 226), (240, 176, 70), "flame", True),
    "rb_sky": ((150, 206, 255), (246, 252, 255), (80, 140, 240), "flame", True),
    "rb_fire": ((255, 126, 44), (255, 226, 140), (206, 44, 20), "flame", True),
    "rb_lamp": ((160, 238, 214), (236, 255, 246), (60, 176, 160), "flame", True),
})
DK = W.dk


def halo(p, r, y, n=16, z=0.0, axis="y", mat="rb_halo", spikes=0):
    ring(p, mat, r, n, (2 * math.pi * r / n * 1.06, 0.7, 0.7), y=y, z=z, axis=axis)
    for i in range(spikes):
        a = i * 2 * math.pi / spikes
        if axis == "z":
            q = kid(p, (math.sin(a) * r, y - math.cos(a) * r, z), (0, 0, a))
        else:
            q = kid(p, (math.sin(a) * r, y, z - math.cos(a) * r), (0, -a, 0))
            q = kid(q, (0, 0, 0), (math.pi / 2, 0, 0))
        q.box("rb_vein", -0.35, -2.4 - (i % 2), -0.3, 0.7, 2.6 + (i % 2), 0.6)


def mask(head, w, h, d, crack=0, mat="rb_marble", light="rb_halo"):
    """A smooth face that was carved, not born: brow, long nose, shut mouth, light behind the eyes."""
    head.box(DK(mat), -w * 0.44, -h * 0.98, -d * 0.30, w * 0.88, h * 0.96, d * 0.80)
    head.box(mat, -w * 0.5, -h, -d * 0.55, w, h * 0.62, d * 0.32)
    head.box(mat, -w * 0.40, -h * 0.42, -d * 0.56, w * 0.80, h * 0.30, d * 0.30)
    head.box(mat, -w * 0.24, -h * 0.16, -d * 0.55, w * 0.48, h * 0.18, d * 0.26)
    head.box(mat, -w * 0.09, -h * 0.66, -d * 0.66, w * 0.18, h * 0.36, d * 0.2)
    for s in (1, -1):
        q = kid(head, (s * w * 0.25, -h * 0.62, -d * 0.57), (0, 0, s * -0.12))
        q.box("socket", -w * 0.16, -h * 0.045, -0.12, w * 0.32, h * 0.10, 0.3)
        q.box(light, -w * 0.12, -h * 0.02, -0.2, w * 0.24, h * 0.05, 0.3)
        q.box(mat, -w * 0.20, -h * 0.11, -0.35, w * 0.40, h * 0.06, 0.7)
        sb(head, "rb_vein", s, w * 0.10, -h * 0.98, -d * 0.60, w * 0.05, h * 0.34, 0.4)
        sb(head, mat, s, w * 0.36, -h * 0.80, -d * 0.30, w * 0.15, h * 0.6, d * 0.4)
    head.box("lip", -w * 0.13, -h * 0.22, -d * 0.575, w * 0.26, h * 0.035, 0.3)
    for i in range(crack):
        q = kid(head, (w * (0.06 + 0.10 * i), -h * (0.98 - i * 0.17), -d * 0.565), (0, 0, 0.9 * (-1) ** i))
        q.box("socket", -w * 0.13, -0.2, -0.1, w * 0.26, 0.42, 0.3)
        if i % 2:
            q.box(light, -w * 0.07, -0.08, -0.16, w * 0.14, 0.18, 0.3)


def wings(body, at, span, chord, mats, n=8, rot=(0.0, 0.5, 0.35), tips=None, thick=0.55, name="wing"):
    for side, s in LR:
        w = body.add(Part(f"{name}_{side}", (s * at[0], at[1], at[2]), (rot[0], s * rot[1], s * -rot[2])))
        A.feathered_wing(w, s, span, chord, mats, n=n, thick=thick, droop=1.25, tips=tips)


# ------------------------------------------------------------------------------------------------ the Upper Reach
def plumb_warden():
    """A suit of white stone that nobody wears, with a mason's plumb line for a weapon: what it measures has to be straight."""
    m, v, c = "rb_marble", "rb_vein", "rb_cloth"
    root, body, head, e = W.person(14.5, 13.5, 8.4, 4.8, 13.5, 2.9, DK(m), "rb_blue")
    body.box(m, -4.6, -13.8, -2.9, 9.2, 5.8, 5.8)
    body.box(v, -0.35, -13.9, -3.05, 0.7, 9.6, 0.5)
    for s in (1, -1):
        sb(body, v, s, 1.6, -12.6, -3.05, 2.2, 0.5, 0.4)
        for i in range(3):
            kid(body, (s * 2.1, -7.6 + i * 1.6, -2.4), (0, 0, s * -0.12)).box(m if i % 2 else DK(m, 0.2), -1.9, 0, -0.5, 3.8, 1.3, 1.0)
        A.pauldron(body, s, (5.0, -13.6, 0), 3.6, 5.0, m, v, lames=3)
    A.belt(body, v, v, 8.6, 5.4, -1.8, 1.2)
    A.skirt(body, c, 8.8, 5.6, -1.0, 9.8, 6, alt="rb_blue", rag=0.14, hem=v)
    drum(head, DK(m), 1.4, -1.4, 2.0)
    mask(head, 5.2, 7.4, 5.4, crack=1)
    A.dome(head, m, 5.6, 1.8, 5.8, -7.0, 3, rim=v)
    halo(head, 4.2, -7.2, 14, z=3.4, axis="z", spikes=8)
    for side, s in LR:
        A.cuff(e[f"fore_{side}"], s, m, v, 1.2, 4.0, 3.2)
        A.fist(e[f"arm_{side}"], s, 2.7, m, DK(m), h=2.4)
        A.lames(e[f"shin_{side}"], m, v, 3.6, 3.8, 0.4, 1.7, 3)
        A.boot(e[f"leg_{side}"], s, 3.4, 5.4, m, v)
    h = e["arm_r"].add(Part("hand_r", (0, 1.2, 0), (0.8, 0, 0)))
    grip(h, "rb_brass", c, -9, 11, 0.42)
    blob(h, v, 0, -9.4, 0, 1.0)
    q = chain(h, "rb_steel", (0, -9.6, -0.2), (-2.2, 0, 0), 5, 0.7, curl=0.12)
    A.shard(q, "rb_brass", (0, 0.4, 0), (math.pi, 0, 0), 2.0, 5.0, tip="rb_halo")
    q.box("rb_brass", -1.3, -0.2, -1.3, 2.6, 1.4, 2.6)
    return root


def vigil_lion():
    """A temple lion that got up: marble hide with gold in the cracks, a mane of white feathers, small wings it no longer trusts."""
    f, m, v = "rb_white", "rb_marble", "rb_vein"
    root, body = W.beast(9.4, 9.6, 21, 11.5, 3.3, f, "rb_tip", DK(f, 0.25), m, "paw", coat=(2, 5, 3.4), claw="rb_brass", thigh=1.1)
    for i in range(4):
        kid(body, (4.75 * (-1) ** i, -6 + i * 0.8, -5 + i * 4), (0.5, 0, 0.2)).box(v, -0.2, -2.6, -0.25, 0.4, 5.0, 0.5)
    neck = body.add(Part("neck", (0, -7.4, -9.2), (-0.25, 0, 0)))
    neck.box(f, -3.4, -4.4, -4.6, 6.8, 7.6, 6.2)
    mane = neck.add(Part("mane", (0, -0.6, -1.6)))
    for r in range(3):
        for i in range(12):
            a = (i + 0.5 * (r % 2)) * 2 * math.pi / 12
            q = kid(mane, (math.sin(a) * 3.2, -math.cos(a) * 3.4, r * 1.9 - 1.8), (0, 0, a))
            lock(q, "rb_plume" if (i + r) % 3 else "rb_tip", (0, 0, 0), (-0.42 - 0.22 * r, 0, 0), 2.3, 6.8 - r * 0.5, 0.6, "rb_tip", up=True)
    head = neck.add(Part("head", (0, -2.8, -4.2), (0.25, 0, 0)))
    head.box(f, -3.5, -3.6, -4.2, 7.0, 6.4, 5.0)
    head.box(f, -2.8, -4.3, -3.4, 5.6, 1.2, 4.0)
    M = {**W.FACE, "fur": f, "skin": f, "dark": DK(f), "nose": "rb_brass"}
    A.muzzle(head, M, -4.0, 4.0, 4.6, 3.6, 3.2, 2.4, -0.6, fang_h=2.4, snarl=2)
    jaw = head.add(Part("jaw", (0, 1.6, -3.4), (0.08, 0, 0)))
    A.lower_jaw(jaw, M, 3.8, 3.8, 3.0)
    for s in (1, -1):
        A.eye(head, s, (2.2, -1.9, -4.2), 1.3, 0.9, ("socket", "rb_halo"), brow=f, tilt=0.3)
        e = head.add(Part(f"ear_{'l' if s > 0 else 'r'}", (s * 2.7, -3.6, -1.2), (0, 0, s * 0.35)))
        A.ear(e, s, f, "rb_tip", 2.0, 2.4)
    halo(head, 3.4, -6.6, 12, z=-1.6)
    wings(body, (4.0, -8.6, -4.6), 11, 9, ("rb_plume", f, "rb_plume"), 7, rot=(0.0, -0.95, 0.35), tips="rb_tip", thick=0.42)
    W.fur_tail(body, f, "rb_tip", 4, 4.0, 1.7, (0, -7.6, 10.0), rot=(0.9, 0.25, -0.35, -0.4), tip="rb_tip")
    return root


def watchwheel():
    """Two wheels turning in each other round one eye. It does not hunt. It watches until it has seen enough."""
    root = Part("root")
    body = root.add(Part("body", (0, 9, 0)))
    core = body.add(Part("core", (0, 0, 0)))
    for w, h, d in ((6.4, 4.6, 4.6), (4.6, 6.4, 4.6), (4.6, 4.6, 6.2), (5.6, 5.6, 5.6)):
        core.box("rb_marble", -w / 2, -h / 2, -d / 2, w, h, d)
    core.box("rb_sky", -1.9, -1.9, -3.3, 3.8, 3.8, 0.6)
    core.box("socket", -0.55, -1.6, -3.5, 1.1, 3.2, 0.4)
    for i in range(10):
        a = i * 2 * math.pi / 10
        kid(core, (math.sin(a) * 2.5, -math.cos(a) * 2.5, -3.1), (0.25, 0, a)).box("rb_vein", -0.8, -0.7, -0.4, 1.6, 0.8, 1.0)
    for k, (r, n, name) in enumerate(((7.2, 16, "wheel1"), (10.2, 22, "wheel2"))):
        w = body.add(Part(name, (0, 0, 0), (0.0, 0.35 + k * 1.2, 0.2 * k)))
        ring(w, "rb_marble", r, n, (2 * math.pi * r / n * 1.05, 1.7, 2.4), axis="z", alt=DK("rb_marble", 0.2))
        ring(w, "rb_vein", r + 0.9, n, (2 * math.pi * (r + 0.9) / n * 1.04, 0.5, 1.3), axis="z")
        for i in range(8):
            a = (i + 0.5 * k) * math.pi / 4
            q = kid(w, (math.sin(a) * r, -math.cos(a) * r, 0), (0, 0, a))
            for z in (1, -1):
                q.box("rb_vein", -1.0, -0.9, z * 1.25 - 0.3, 2.0, 1.8, 0.6)
                q.box("rb_sky" if (i + k) % 2 == 0 else "rb_halo", -0.6, -0.5, z * 1.45 - 0.3, 1.2, 1.0, 0.6)
    wings(body, (2.2, -1.5, 1.5), 12, 8, ("rb_plume", "rb_white", "rb_plume"), 7, rot=(0.1, -0.35, 0.5), tips="rb_tip", thick=0.42)
    wings(body, (2.0, 1.6, 1.5), 9, 7, ("rb_plume", "rb_white", "rb_plume"), 6, rot=(0.1, -0.35, -0.45), tips="rb_tip", thick=0.4, name="wing2")
    for p in list(body.children):
        if p.name in ("wing2_l", "wing2_r"):
            p.name = "wing_" + p.name[-1] + "2"
    return root


def dawnhart():
    """Keeper of the first floor: an old stag as big as a house whose antlers never stopped flowering."""
    f, v = "rb_white", "rb_vein"
    root, body = W.beast(11.5, 12.5, 25, 18, 3.4, f, "rb_tip", DK(f, 0.2), v, "hoof", coat=(3, 6, 4.2), thigh=1.15, ridge="rb_leaf")
    neck = body.add(Part("neck", (0, -10.4, -10.8), (0.62, 0, 0)))
    for i in range(3):
        neck.box(f, -3.6 + i * 0.5, -5.2 * (i + 1), -3.6 + i * 0.35, 7.2 - i, 5.8, 7.0 - i * 0.7)
    mane = neck.add(Part("mane", (0, -2, -2.4)))
    for r in range(4):
        for i in range(5):
            o = i - 2
            lock(mane, "rb_plume" if (i + r) % 2 else f, (o * 1.5, -10.5 + r * 3.2, -0.6 - abs(o) * -0.3), (-0.45, 0, -o * 0.12), 2.2, 6.4, 0.9, "rb_tip")
    head = neck.add(Part("head", (0, -14.6, -0.8), (-0.25, 0, 0)))
    head.box(f, -2.9, -3.4, -3.4, 5.8, 6.2, 6.4)
    M = {**W.FACE, "fur": f, "skin": f, "dark": DK(f), "nose": "rb_dark"}
    A.muzzle(head, M, -3.2, 6.6, 4.4, 3.2, 3.8, 2.6, -1.4, tooth_n=0, fang_h=0.01, snarl=0)
    jaw = head.add(Part("jaw", (0, 1.6, -2.8)))
    A.lower_jaw(jaw, M, 5.8, 3.2, 2.4, h=1.3, tooth_n=2, fang_h=0.5)
    for i in range(5):
        lock(jaw, "rb_plume", (0, 1.0, -0.6 - i * 0.9), (0.15, 0, 0.1 * (-1) ** i), 1.3, 5.0 - i * 0.6, 0.8)
    for s in (1, -1):
        A.eye(head, s, (2.6, -1.4, -2.2), 1.3, 1.3, ("socket", "rb_halo"), yaw=1.0, brow=f)
        e = head.add(Part(f"ear_{'l' if s > 0 else 'r'}", (s * 2.8, -2.4, 1.6), (0.3, 0, s * 1.15)))
        A.ear(e, s, f, "rb_bloom", 2.0, 4.4)
        p, segs = None, [(6.5, 1.9, 0, 0), (6.5, 1.6, 0.22, -0.22), (6.0, 1.3, 0.25, -0.35), (5.0, 1.0, 0.2, -0.3)]
        base = kid(head, (s * 1.6, -3.2, 1.0), (-0.75, 0, s * 0.75))
        q = base
        for i, (l, w, bx, bz) in enumerate(segs):                               # antler: a bough with tines and blossom
            if i:
                q = kid(q, (0, -segs[i - 1][0] + 0.2, 0), (bx, 0, s * bz))
            q.box("rb_bark", -w / 2, -l, -w / 2, w, l + 0.3, w)
            for k in (0, 1):
                t = kid(q, (0, -l * (0.35 + 0.45 * k), 0), (-0.75 - 0.2 * k, 0, s * (0.5 - 0.9 * k)))
                tl = 4.6 - i * 0.4
                t.box("rb_bark", -w * 0.36, -tl, -w * 0.36, w * 0.72, tl, w * 0.72)
                c = kid(t, (0, -tl, 0), (0.4, 0.5, 0.3))
                for r in (2.6, 1.9):
                    c.box("rb_bloom" if (i + k) % 2 else "rb_leaf", -r / 2, -r * 0.3 - (2.6 - r), -r / 2, r, r * 0.55, r)
                c.box("rb_halo", -0.35, -1.6, -0.35, 0.7, 0.5, 0.7)
    halo(head, 6.4, -9, 18, z=2.0, axis="z")
    for i in range(6):
        o = body.add(Part(f"f2_orb{i + 1}", (math.cos(i * 1.047) * 15, -10 - (i % 3) * 4, math.sin(i * 1.047) * 15), (0.4 * i, 0.3, 0.2)))
        o.box("rb_bloom", -1.3, -0.2, -1.3, 2.6, 0.4, 2.6)
        o.box("rb_halo", -0.4, -0.4, -0.4, 0.8, 0.8, 0.8)
    t = body.add(Part("tail1", (0, -11, 12.4), (-0.6, 0, 0)))
    for i in range(5):
        lock(t, "rb_plume", ((i - 2) * 0.7, 0, 0.2), (0.6, 0, -(i - 2) * 0.15), 1.4, 6.0, 0.7, "rb_tip")
    return root


def stillwader():
    """Keeper of the drowned city: a white wader whose legs are longer than the towers are high. Where it steps the water does not move."""
    w, v, l = "rb_white", "rb_vein", "rb_leg"
    root, body = W.fowl(12, 11, 19, 21, w, "rb_plume", DK(w, 0.15), l, claw="rb_dark", flight="rb_plume", tips="rb_blue", toe=1.5, lw=1.7, rows=4)
    neck = body.add(Part("neck", (0, -8.6, -7.6), (0.9, 0, 0)))
    p, pv, rx = neck, (0, 0, 0), 0
    for i, (ln, ww, bend) in enumerate(((5.4, 4.6, 0), (5.2, 3.6, -0.85), (5.0, 3.0, -0.65), (4.6, 2.8, 0.3))):
        q = kid(p, pv, (bend, 0, 0))
        q.box(w, -ww / 2, -ln, -ww / 2, ww, ln + 0.6, ww)
        for k in range(3):
            lock(q, "rb_plume" if k % 2 else w, ((k - 1) * ww * 0.3, -ln * 0.8, -ww * 0.5), (-0.12, 0, 0), ww * 0.4, ln * 0.8, 0.5)
        p, pv = q, (0, -ln, 0)
    head = p.add(Part("head", (0, -4.4, 0), (0.35, 0, 0)))
    W.bird_head(head, w, "rb_plume", "rb_dark", 4.6, 15, eye_mat="rb_sky", bw=2.0, bh=1.9, rim="rb_blue", scowl=True)
    for i in range(6):
        lock(head, "rb_blue" if i % 2 else "rb_plume", ((i - 2.5) * 0.5, -3.8, 1.6), (1.15 + i * 0.05, 0, (i - 2.5) * 0.08), 0.8, 9.0 - i % 3, 0.4)
    ring(head, v, 2.7, 10, (1.8, 0.6, 0.8), y=-1.6, z=0.6, axis="y")
    halo(head, 4.6, -7.4, 14, z=0.4)
    for r in range(2):                                                         # a long cloak of loose feathers over the rump
        for i in range(7):
            o = i - 3
            lock(body, "rb_blue" if i % 3 == 0 else "rb_plume", (o * 1.4, -9.2 + r, 5.2 + r * 1.5), (0.95 - r * 0.15, 0, -o * 0.1), 2.0, 13.0 - abs(o), 0.4, "rb_tip")
    A.straps(body, "rb_blue", v, 12.2, 13, -9.5, -1.5)
    q = kid(body, (0, -3.0, -9.0))                                               # the bell of the drowned city hangs at its breast
    for i, (r, h) in enumerate(((1.4, 1.2), (2.0, 1.4), (2.4, 1.6), (3.0, 0.9))):
        q.box("rb_brass", -r, sum((1.2, 1.4, 1.6)[:i]), -r, 2 * r, h, 2 * r)
    blob(q, "rb_halo", 0, 5.6, 0, 0.9)
    for i, a in enumerate((0.3, 2.4, 4.5)):
        o = body.add(Part(f"f2_orb{i + 1}", (math.cos(a) * 14, -4 - i * 3, math.sin(a) * 14)))
        ring(kid(o, (0, 0, 0), (math.pi / 2, 0, 0.2)), "rb_sky", 2.4, 10, (1.7, 0.6, 0.8))
    W.feather_tail(body, (0, -8.4, 8.4), (-0.2, 0, 0), ("rb_plume", "rb_blue"), 5, 9, 3.4)
    return root


def stormwright():
    """Keeper of the stair: it holds the storm still with a hammer in one hand and a bundle of lightning in the other."""
    m, v, c = "rb_marble", "rb_vein", "rb_blue"
    root, body, head, e = W.person(16, 16.6, 11.6, 6.6, 15.6, 3.7, "rb_cloth", c, lean=0.03)
    body.box(m, -6.0, -16.8, -3.9, 12.0, 7.0, 7.8)
    torso(body, 11.8, 16.6, 7.6, m)
    for i in range(4):
        body.box(v, -4.8 + i * 0.7, -15.8 + i * 1.6, -4.75, 9.6 - i * 1.4, 0.45, 0.5)
    for s in (1, -1):
        A.pauldron(body, s, (6.6, -16.6, 0), 5.0, 7.0, m, v, lames=4)
    A.belt(body, "rb_brass", v, 12, 7.6, -2.6, 1.8)
    A.skirt(body, c, 12.0, 7.6, -1.4, 13.0, 7, alt="rb_cloth", rag=0.2, hem=v)
    A.skirt(body, m, 12.2, 7.9, -1.6, 5.0, 6, lean=-0.12, alt=DK(m), t=0.7, hem=v)
    drum(head, "rb_cloth", 1.9, -1.8, 2.6)
    mask(head, 6.2, 8.6, 6.4)
    A.dome(head, m, 6.8, 2.6, 7.0, -8.0, 4, rim=v)
    for i in range(9):                                                         # a crest of still lightning
        lock(head, "rb_sky", ((-1) ** i * 0.4, -9.6 + abs(i - 3) * 0.2, -3.0 + i * 1.0), (0.5 + i * 0.12, 0, 0), 1.0, 5.2 - abs(i - 3) * 0.4, 0.7, up=True)
    halo(head, 5.6, -7.4, 18, z=4.2, axis="z", spikes=10)
    for i in range(5):
        lock(head, "rb_plume", ((i - 2) * 1.0, -1.6, -3.0), (0.1, 0, -(i - 2) * 0.08), 1.2, 5.6 - abs(i - 2), 0.8, "rb_tip")
    wings(body, (3.4, -14.4, 4.0), 22, 17, ("rb_plume", "rb_white", "rb_plume"), 10, rot=(0.0, -0.45, 0.42), tips="rb_tip", thick=0.7)
    wings(body, (3.0, -8.4, 4.0), 15, 13, ("rb_plume", "rb_white", "rb_plume"), 8, rot=(0.0, -0.5, -0.35), tips="rb_blue", thick=0.6, name="low")
    for p in list(body.children):
        if p.name in ("low_l", "low_r"):
            p.name = "wing_" + p.name[-1] + "2"
    for side, s in LR:
        A.cuff(e[f"fore_{side}"], s, m, v, 1.4, 5.0, 4.2)
        A.fist(e[f"arm_{side}"], s, 3.8, "rb_cloth", v, h=3.0)
        A.lames(e[f"shin_{side}"], m, v, 4.8, 5.0, 0.4, 2.0, 3)
        A.boot(e[f"leg_{side}"], s, 4.6, 7.0, m, v)
    h = e["arm_r"].add(Part("hand_r", (0, 1.5, 0), (0.86, 0, 0)))
    grip(h, "rb_brass", c, -16, 9, 0.6)
    for w, hh, d, y in ((9.0, 5.0, 5.0, -21), (10.4, 3.6, 3.8, -20.3), (11.4, 2.0, 2.4, -19.5)):
        h.box(m, -w / 2, y, -d / 2, w, hh, d)
    for x in (-3.2, 3.2):
        h.box(v, x - 0.5, -21.3, -2.7, 1.0, 5.6, 5.4)
    h.box("rb_sky", -1.4, -19.8, -2.75, 2.8, 2.6, 5.5)
    b = kid(e["arm_l"], (0, 1.6, 0), (1.2, 0, 0))
    for i in range(6):
        a, y, q = i * math.pi / 3, 0, kid(b, (0, 0, 0), (0.12 * math.cos(i * 1.047), 0, 0.12 * math.sin(i * 1.047)))
        for k in range(5):
            q = kid(q, (0, -3.0 if k else 0, 0), (0.45 * (-1) ** k * math.cos(a), 0, 0.45 * (-1) ** k * math.sin(a)))
            q.box("rb_sky", -0.32, -3.2, -0.32, 0.64, 3.4, 0.64)
    ed = h.add(Part("f2_edge", (0, 0, 0)))
    for i in range(8):
        a = i * math.pi / 4
        lock(ed, "rb_sky", (math.sin(a) * 4.0, -18.6, math.cos(a) * 2.4), (0.8 * math.cos(a), 0, -0.8 * math.sin(a)), 0.7, 6.0, 0.5, up=True)
    arm_of(body, "r").rot, arm_of(body, "l").rot = (-0.7, 0, 0.16), (-0.5, 0, -0.22)
    return root


# ------------------------------------------------------------------------------------------------ the Under Reach
def ashlistener():
    """A lean grey hound with no eyes at all and ears like sails. It hears a boot being laced two dunes away."""
    m, d = "rb_ash", "rb_hide_dk"
    root, body = W.beast(6.6, 7.4, 18, 12, 2.3, m, d, DK(m, 0.2), d, "claw", coat=None, claw="rb_dark", ridge="rb_cinder", rump=0.8, toes=4)
    for i in range(5):                                                         # ribs that show
        for s in (1, -1):
            kid(body, (s * 3.15, -6.0, -6.6 + i * 1.9), (0.12, 0, s * -0.1)).box(DK(m), -0.3, 0, -0.35, 0.6, 5.2, 0.7)
    neck = body.add(Part("neck", (0, -5.6, -8.0), (0.5, 0, 0)))
    neck.box(m, -2.0, -6.0, -2.4, 4.0, 7.4, 4.4)
    neck.box(d, -0.7, -6.2, 1.6, 1.4, 6.6, 1.0)
    head = neck.add(Part("head", (0, -5.4, -0.6), (-0.1, 0, 0)))
    head.box(m, -2.4, -2.8, -3.6, 4.8, 4.6, 5.0)
    head.box("rb_cinder", -2.1, -3.2, -3.9, 4.2, 2.4, 2.6)                          # a plate of scab where eyes would be
    for i in range(3):
        kid(head, (0, -2.6 + i * 0.8, -3.95), (0, 0, 0.1 * (-1) ** i)).box("rb_dark", -1.8, 0, -0.1, 3.6, 0.25, 0.3)
    M = {**W.FACE, "fur": m, "skin": m, "dark": d}
    A.muzzle(head, M, -3.4, 5.0, 3.2, 2.2, 2.4, 1.7, -0.9, tooth_n=5, fang_h=2.2, snarl=3)
    jaw = head.add(Part("jaw", (0, 1.0, -2.8), (0.14, 0, 0)))
    A.lower_jaw(jaw, M, 4.8, 2.6, 1.9, tooth_n=5)
    for s in (1, -1):
        e = head.add(Part(f"ear_{'l' if s > 0 else 'r'}", (s * 1.9, -2.2, 0.2), (0.25, s * -0.4, s * 0.55)))
        for i in range(5):                                                     # sails on bone rays
            q = kid(e, (0, 0, 0.2), (0.0 + i * 0.30, 0, 0))
            L = 10.0 - abs(i - 1.4) * 1.2
            q.box("rb_wing", -0.18, -L * 0.94, -1.5, 0.36, L * 0.94, 3.0)
            q.box(d, -0.35, -L, -0.3, 0.7, L, 0.6)
        e.box("rb_fire", -0.32, -3.4, 0.2, 0.64, 2.8, 1.0)
    W.scale_tail(body, m, "rb_cinder", d, 5, 3.6, 1.7, (0, -6.4, 8.4), rot=(-0.4, 0.2, 0.25))
    return root


def chainhaul():
    """A hunched hauler that kept the chain when the work ended. The hook reaches you, then you reach him."""
    s0, d, ir = "rb_hide", "rb_hide_dk", "rb_iron"
    root, body, head, e = W.person(11.5, 14.6, 13.2, 8.0, 17.0, 4.6, s0, d, lean=0.38, lw=4.6)
    blob(body, s0, 0, -13.4, 2.6, 5.4, 0.8)
    for s in (1, -1):
        kid(body, (s * 3.0, -13.4, -3.9), (0.1, 0, s * -0.1)).box(s0, -3.0, 0, -0.9, 6.0, 4.4, 1.8)
        for i in range(3):
            kid(body, (s * 1.6, -8.4 + i * 1.9, -3.4), (0, 0, s * 0.08)).box(DK(s0, 0.2), -1.5, 0, -0.5, 3.0, 1.6, 1.0)
        q = kid(body, (s * 5.2, -14.6, 0.6), (0, 0, s * 0.3))
        q.box("rb_rust", -3.2, -1.2, -3.8, 6.4, 1.8, 7.6)
        A.rivets(q, "rb_bone", [(s * 1.6, -1.3, -2.6), (s * 1.6, -1.3, 0), (s * 1.6, -1.3, 2.6)], 0.8)
        for i in range(3):
            A.shard(q, "rb_cinder", (s * (0.4 + i * 1.2), -1.0, -1.6 + i * 1.4), (0, 0, s * 0.3), 1.3, 3.2 + i % 2)
    q = kid(body, (0, -8.4, 0), (0, 0, 0.62))
    ring(q, ir, 7.4, 16, (3.1, 1.7, 1.1), axis="y", alt="rb_rust", squash=0.72)
    A.belt(body, d, ir, 13.4, 8.6, -2.6, 2.2)
    A.skirt(body, d, 13.2, 8.4, -1.0, 8.0, 5, alt="rb_wing", rag=0.4)
    head.pivot = (0, -14.4, -4.2)
    head.rot = (-0.34, 0, 0)
    head.box(s0, -3.2, -5.6, -4.0, 6.4, 6.0, 6.4)
    head.box(ir, -3.5, -5.9, -4.4, 7.0, 3.0, 7.2)                                # a pot of iron pulled down to the nose
    head.box("rb_rust", -3.7, -3.2, -4.6, 7.4, 0.8, 7.6)
    for i in range(4):
        head.box("rb_fire", -2.4 + i * 1.3, -4.5, -4.55, 0.8, 0.5, 0.3)
    jaw = head.add(Part("jaw", (0, -1.0, -1.6), (0.1, 0, 0)))
    jaw.box(s0, -3.0, 0, -3.4, 6.0, 2.2, 4.6)
    A.teeth(jaw, "tooth", 1, 0.3, 0.1, (-3.3, -3.0, 2), 1.3, up=True)
    for s in (1, -1):
        A.fang(jaw, "tooth", (s * 2.2, 0.3, -3.0), 3.0, 0.9, rot=(0.1, 0, s * 0.15), up=True)
        A.horn(head, s, "rb_bone", (3.0, -4.0, -1.0), (0.2, 0, 1.2), [(2.6, 1.8, 0, 0), (2.4, 1.4, -0.2, -0.6), (2.4, 0.9, -0.2, -0.5)])
    for side, s in LR:
        A.cuff(e[f"fore_{side}"], s, ir, "rb_rust", 1.6, 4.6, 5.2)
        A.hand(e[f"arm_{side}"], s, 4.4, s0, "rb_dark", curl=0.7)
        f = e[f"leg_{side}"]
        A.paw(f, s, 5.2, 6.4, d, d, "rb_dark", toes=3, h=1.8)
    h = e["arm_r"].add(Part("hand_r", (0, 1.8, 0), (0.5, 0, 0)))
    q = chain(h, ir, (0, -0.6, -0.6), (-1.7, 0, 0), 5, 1.0, curl=0.16)
    p, pv, r = q, (0, 0, 0), (0, 0, 0)
    for i, (l, w) in enumerate(((3.4, 1.6), (3.0, 1.5), (3.0, 1.3), (2.6, 1.0), (2.2, 0.6))):
        t = kid(p, pv, r)
        t.box("rb_rust" if i % 2 else ir, -w / 2, 0, -w / 2, w, l, w)
        p, pv, r = t, (0, l - 0.2, 0), (-0.95, 0, 0)
    return root


def cinderwing():
    """Wings first, then a beak, and very little between: a scavenger that carries its fire in its throat."""
    s0, d, wg = "rb_hide", "rb_hide_dk", "rb_wing"
    root = Part("root")
    body = root.add(Part("body", (0, 15, 0), (0.35, 0, 0)))
    body.box(s0, -2.9, -3.4, -6.0, 5.8, 6.0, 7.0)
    body.box(s0, -2.2, -2.8, 0.6, 4.4, 4.6, 5.4)
    body.box("rb_fire", -1.6, 2.4, -5.0, 3.2, 0.5, 4.6)
    for i in range(4):
        body.box(d, -2.3, 2.3, -5.2 + i * 1.5, 4.6, 0.8, 0.6)
    A.scutes(body, "rb_cinder", -3.4, (-5.4, 5.0, 6), 2.4, 0.7, spike=1.4, tipmat="rb_bone")
    neck = body.add(Part("neck", (0, -1.4, -5.6), (-0.4, 0, 0)))
    neck.box(s0, -1.6, -1.8, -5.0, 3.2, 3.4, 5.6)
    neck.box("rb_fire", -0.9, 1.4, -4.4, 1.8, 0.5, 4.0)
    head = neck.add(Part("head", (0, -0.4, -4.8), (0.1, 0, 0)))
    W.bird_head(head, s0, d, "rb_bone", 4.0, 7.0, eye_mat="rb_fire", hook=1.4, scowl=True)
    head.box("rb_bone", -0.5, -5.6, -2.0, 1.0, 2.4, 4.6)
    for s in (1, -1):
        A.horn(head, s, "rb_bone", (1.5, -3.0, 1.0), (-0.9, 0, 0.3), [(2.6, 1.0, 0, 0), (2.4, 0.7, -0.3, 0)])
    for side, s in LR:
        w = body.add(Part(f"wing_{side}", (s * 2.6, -2.2, -3.4), (0, 0, s * -0.12)))
        sb(w, s0, s, 0, -0.8, -0.8, 9.0, 1.6, 1.6)
        el = kid(w, (s * 8.6, 0, 0), (0, s * 0.35, s * -0.1))
        sb(el, s0, s, 0, -0.6, -0.6, 8.0, 1.2, 1.2)
        A.fang(el, "rb_bone", (0, 0, -0.6), 2.0, 0.7, rot=(-1.4, 0, 0))
        for p, xs, ln in ((w, (0.6, 3.4, 6.2), (9.0, 9.6, 10.4)), (el, (0.4, 3.0, 5.6, 7.6), (11.0, 10.4, 9.0, 7.0))):
            for i, x in enumerate(xs):
                q = kid(p, (s * x, 0.1, 0.3), (0.05, s * (0.02 + i * 0.14), 0))
                sb(q, wg, s, -0.2, -0.15, 0, 3.1, 0.3, ln[i] * 0.86)
                sb(q, d, s, -0.25, -0.3, 0, 0.5, 0.6, ln[i])
                sb(q, "rb_cinder", s, 0.4, -0.12, ln[i] * 0.80, 1.8, 0.24, ln[i] * 0.16)
        g = A.named_leg(root, (f"leg_{side}",), (s * 1.6, 16.2, 1.6), s, 7.0, [(-0.4, 0.5, 1.6, 1.1, 1.7, 1.2, s0), (0.6, 0.5, 1.0, 0.8, 1.0, 0.8, d)])
        A.bird_foot(g[-1], s, 3.0, d, "rb_bone")
    W.scale_tail(body, s0, "rb_cinder", d, 5, 3.4, 2.6, (0, -0.8, 5.6), rot=(-0.25, 0.05, 0.1), end="rb_bone")
    return root


def cairnback():
    """Keeper of the ash dunes: it wears the ribs and skulls of what it ate, and under them it is still hungry."""
    s0, d, b = "rb_hide", "rb_hide_dk", "rb_bone"
    root, body = W.beast(16, 11, 30, 10.5, 4.6, s0, d, DK(s0, 0.2), d, "claw", claw=b, thigh=1.2, inset=-1.6)
    for i in range(7):                                                         # a shell of borrowed ribs
        z, k = -12.5 + i * 4.0, 1.0 - abs(i - 2.6) * 0.09
        body.box(b, -1.6, -13.2 - 2 * k, z - 1.0, 3.2, 3.2, 2.6)
        A.shard(body, b, (0, -13 - 2 * k, z), (-0.5, 0, 0), 1.7, 6.0 * k)
        for s in (1, -1):
            p, pv, r = body, (s * 1.4, -12.6 - 2 * k, z), (0.05, 0, s * 1.25)
            for j, l in enumerate((5.4, 5.0, 4.4, 3.4)):
                q = kid(p, pv, r)
                w = 1.7 - j * 0.28
                q.box(b if (i + j) % 3 else DK(b, 0.25), -w / 2, -l * k, -w / 2, w, l * k + 0.3, w)
                p, pv, r = q, (0, -l * k + 0.2, 0), (0, 0, s * 0.58)
    for x, z, y, a in ((5.6, -7, -11.6, 0.5), (-5.4, 1.5, -11.8, -0.4), (4.6, 8.5, -11.2, 0.9)):     # skulls
        q = kid(body, (x, y, z), (0.2, a, a * 0.5))
        q.box(b, -2.2, -3.0, -2.6, 4.4, 3.6, 4.6)
        q.box(b, -1.5, -0.6, -4.4, 3.0, 2.0, 3.0)
        for s in (1, -1):
            sb(q, "socket", s, 0.5, -1.7, -2.75, 1.2, 1.2, 0.4)
    neck = body.add(Part("neck", (0, -5.4, -14.0), (0.12, 0, 0)))
    neck.box(s0, -4.6, -4.2, -6.4, 9.2, 8.4, 7.4)
    A.scutes(neck, "rb_cinder", -4.0, (-5.6, 0.4, 3), 3.4, 1.0, rows=3, spike=1.4, tipmat=b)
    head = neck.add(Part("head", (0, -0.4, -5.8), (0.05, 0, 0)))
    head.box(s0, -4.8, -4.6, -6.4, 9.6, 7.2, 7.6)
    M = {**W.FACE, "fur": s0, "skin": s0, "dark": d}
    A.muzzle(head, M, -6.0, 9.0, 8.4, 6.0, 5.0, 3.6, -2.0, tooth_n=6, fang_h=3.6, snarl=2)
    jaw = head.add(Part("jaw", (0, 2.2, -4.4), (0.12, 0, 0)))
    A.lower_jaw(jaw, M, 9.4, 7.4, 5.2, h=2.4, tooth_n=6, fang_h=2.6)
    q = kid(head, (0, -4.6, -4.4), (0.12, 0, 0))                                  # the biggest skull is a hat
    q.box(b, -4.4, -2.4, -4.6, 8.8, 3.4, 8.4)
    q.box(b, -3.0, -1.4, -8.6, 6.0, 2.0, 4.6)
    for s in (1, -1):
        sb(q, "socket", s, 1.2, -1.2, -4.8, 2.2, 1.6, 0.5)
        A.eye(head, s, (4.0, -1.6, -6.2), 1.5, 1.1, ("socket", "rb_fire"), yaw=0.6, tilt=0.35, brow="rb_cinder")
        A.horn(q, s, DK(b, 0.2), (4.0, -1.6, -0.6), (-0.4, 0, 1.0), [(5.0, 2.6, 0, 0), (4.6, 2.0, -0.35, -0.5), (4.2, 1.4, -0.35, -0.4), (3.4, 0.8, -0.3, -0.3)], bands="rb_cinder")
    W.scale_tail(body, s0, "rb_cinder", d, 6, 5.4, 6.4, (0, -6.4, 14.6), rot=(-0.12, 0.1, 0.06), end=b)
    for i in range(5):
        A.shard(body, "rb_fire", ((-1) ** i * 3.4, -11.0, -10 + i * 5), (0.2, 0, 0.3 * (-1) ** i), 1.2, 3.0)
    return root


def slagwarden():
    """Keeper of the foundry: a furnace that was given arms so that nobody else had to go near it. The chains were for safety."""
    ir, ru, d = "rb_iron", "rb_rust", "rb_cinder"
    root, body, head, e = W.person(13.0, 17.0, 16.4, 10.4, 17.6, 5.4, ir, d, lean=0.10, lw=5.8)
    drum(body, ir, 7.4, -16.0, 12.0, dark=DK(ir))
    for y in (-15.6, -10.2, -5.0):
        ring(body, ru, 8.0, 16, (3.3, 1.3, 1.0), y=y, axis="y")
    body.box("socket", -3.6, -13.2, -8.4, 7.2, 6.8, 0.8)                           # the furnace door
    body.box("rb_fire", -3.0, -12.6, -8.6, 6.0, 5.6, 0.6)
    for i in range(4):
        body.box(ru, -3.2 + i * 1.8, -13.4, -9.0, 0.8, 7.2, 0.7)
    body.box(ru, -4.2, -14.2, -8.9, 8.4, 1.1, 1.0)
    body.box(ru, -4.2, -6.6, -8.9, 8.4, 1.1, 1.0)
    for s, h in ((1, 9.0), (-1, 6.4)):                                          # two flues on his back
        q = kid(body, (s * 3.8, -15.4, 4.6), (0.2, 0, s * 0.12))
        for i in range(3):
            q.box(ir if i % 2 else ru, -1.8 + i * 0.1, -h * (i + 1) / 3, -1.8 + i * 0.1, 3.6 - i * 0.2, h / 3 + 0.2, 3.6 - i * 0.2)
        ring(q, ru, 2.0, 8, (1.7, 0.9, 0.7), y=-h, axis="y")
        q.box("rb_fire", -1.2, -h - 0.3, -1.2, 2.4, 0.6, 2.4)
    A.belt(body, ru, ir, 16, 11.4, -2.8, 2.4)
    A.skirt(body, d, 15.6, 10.6, -0.8, 8.4, 5, alt=ir, t=0.9, rag=0.1)
    drum(head, d, 2.6, -1.6, 2.4)
    head.box(ir, -3.6, -6.8, -4.0, 7.2, 6.4, 7.4)
    A.dome(head, ir, 7.8, 2.4, 8.0, -6.4, 3, rim=ru)
    head.box("socket", -2.9, -4.7, -4.3, 5.8, 1.2, 0.6)
    head.box("rb_fire", -2.6, -4.4, -4.45, 5.2, 0.6, 0.5)
    for i in range(4):
        head.box(ru, -2.4 + i * 1.4, -2.9, -4.4, 0.6, 2.4, 0.7)
    jaw = head.add(Part("jaw", (0, -0.9, -1.0)))
    jaw.box(ru, -3.8, 0, -3.5, 7.6, 1.7, 5.4)
    for side, s in LR:
        q = kid(body, (s * 9.2, -16.2, 0), (0, 0, s * 0.22))
        A.dome(q, ir, 9.4, 4.6, 10.4, 0.4, 4, rim=ru)
        A.rivets(q, ru, [(s * 2.4, -2.0, -4.6), (s * 2.4, -2.0, 4.6), (s * 4.0, -1.0, 0)], 1.1)
        A.cuff(e[f"fore_{side}"], s, ir, ru, 0.8, 6.0, 6.6)
        A.fist(e[f"arm_{side}"], s, 6.2, d, ru, h=4.6)
        chain(e[f"fore_{side}"], ir, (s * 3.0, 3.0, 2.2), (0.15, 0, s * 0.1), 6, 1.2, curl=0.05)
        A.lames(e[f"shin_{side}"], ir, ru, 7.0, 7.2, 0.3, 1.8, 3)
        A.boot(e[f"leg_{side}"], s, 6.6, 8.6, ir, ru, h=3.0)
    h = e["arm_r"].add(Part("hand_r", (0, 2.4, 0), (0.9, 0, 0)))
    grip(h, ru, d, -18, 9, 0.9)
    q = kid(h, (0, -19.6, 0))                                                     # a ladle as big as a bath, on a pole
    for w, y in ((9.6, -1.8), (9.0, 0.2), (7.4, 2.0)):
        q.box(ir, -w / 2, y, -w / 2, w, 2.1, w)
    q.box("rb_fire", -3.9, -2.1, -3.9, 7.8, 0.5, 7.8)
    ring(q, ru, 5.0, 12, (2.8, 1.0, 1.0), y=-1.9, axis="y")
    ed = body.add(Part("f2_edge", (0, 0, 0)))
    for i in range(10):
        a = i * math.pi / 5
        lock(ed, "rb_fire", (math.sin(a) * 7.0, -16.4, math.cos(a) * 7.0), (-0.3 * math.cos(a), 0, 0.3 * math.sin(a)), 1.6, 6.5 - (i % 3), 0.8, up=True)
    return root


def gloamgullet():
    """Keeper of the black water: a wide blind mouth behind a small kind light. The light is the only thing it ever learned to make."""
    s0, d, p0 = "rb_pale", "rb_hide_dk", "rb_dark"
    root = Part("root")
    body = root.add(Part("body", (0, 11, 0)))
    for w, h, l, z in ((24, 11, 12, -9), (20, 15, 12, -6), (22, 13, 13, -3), (16, 17, 12, -3), (18, 12, 9, 7), (13, 14, 8, 7), (11, 8, 6, 15), (6, 5, 5, 20)):
        body.box(d if z > 10 else "rb_hide_dk", -w / 2, -h * 0.72, z, w, h, l)
    body.box(s0, -9.6, 3.0, -8.4, 19.2, 1.8, 18)
    A.rubble(body, ["rb_cinder", "rb_hide_dk", "rb_dark"], (-11, -10.8, -3, 22, 12, 13), 46, seed=5, size=(1.4, 3.4))
    for i in range(6):
        A.shard(body, "rb_cinder", ((i % 2 - 0.5) * 5, -10.4, -1 + i * 2.8), (-0.6, 0, 0.3 * (-1) ** i), 1.6, 4.6 - i * 0.3)
    head = body.add(Part("head", (0, -3.0, -8.6)))
    head.box(d, -12.6, -4.6, -9.6, 25.2, 5.6, 10.2)
    head.box(d, -11.0, -7.2, -10.2, 22.0, 8.2, 10.8)
    head.box(d, -8.6, -5.6, -12.2, 17.2, 6.4, 4)
    head.box(d, -10.4, -8.6, -8.4, 20.8, 2.0, 9.0)
    head.box("mouth", -11.2, 0.6, -10.0, 22.4, 0.8, 10.6)
    A.rubble(head, ["rb_cinder", "rb_dark"], (-11.2, -7.4, -10.4, 22.4, 7, 11), 40, seed=8, size=(1.2, 3.0))
    for i in range(13):
        x = (i - 6) * 1.85
        A.fang(head, "rb_lamp" if i % 6 == 0 else "tooth", (x, 0.8, -10.3 + abs(i - 6) * 0.35), 5.6 - (i % 3) * 1.3, 0.9, rot=(0.1, 0, 0))
    for s in (1, -1):
        for i in range(4):
            A.fang(head, "tooth", (s * 11.6, 0.8, -8.0 + i * 2.2), 3.6 - i * 0.4, 0.8)
        sb(head, s0, s, 5.6, -5.6, -11.3, 3.0, 1.0, 0.6)                          # sealed lids
        sb(head, p0, s, 5.8, -5.1, -11.45, 2.6, 0.22, 0.5)
    jaw = head.add(Part("jaw", (0, 1.4, 0.4), (0.42, 0, 0)))
    jaw.box(d, -12.2, 0, -9.6, 24.4, 3.4, 10.2)
    jaw.box(d, -9.6, 0.2, -12.0, 19.2, 3.4, 4)
    jaw.box(s0, -10.4, 2.9, -10.8, 20.8, 1.6, 10.8)
    jaw.box("tongue_pink", -5.0, -1.1, -9.0, 10, 1.4, 9.0)
    for i in range(12):
        A.fang(jaw, "tooth", ((i - 5.5) * 1.9, 0.3, -11.2 + abs(i - 5.5) * 0.3), 6.2 - (i % 4) * 1.3, 0.9, rot=(-0.1, 0, 0), up=True)
    for i in range(9):
        lock(jaw, "rb_wing", ((i - 4) * 2.4, 3.6, -9.6), (0.2, 0, (i - 4) * -0.05), 0.8, 4.4 + (i % 3), 0.5)
    q = head.add(Part("tail1", (0, -8.2, -5.0), (-0.65, 0, 0)))                    # the rod
    for i, (l, w, bend) in enumerate(((7, 1.8, 0), (7, 1.4, 0.5), (6.5, 1.1, 0.75), (6.0, 0.8, 0.8))):
        if i:
            q = q.add(Part(f"tail{i + 1}", (0, -((7, 7, 6.5)[i - 1]) + 0.2, 0), (bend, 0, 0)))
        q.box(s0, -w / 2, -l, -w / 2, w, l + 0.3, w)
    lamp = kid(q, (0, -6.0, 0), (1.4, 0, 0))
    lamp.box("rb_iron", -1.9, 0.0, -1.9, 3.8, 0.7, 3.8)
    lamp.box("rb_lamp", -1.5, 0.6, -1.5, 3.0, 3.8, 3.0)
    lamp.box("rb_iron", -1.9, 4.3, -1.9, 3.8, 0.7, 3.8)
    for x in (-1.7, 1.2):
        for z in (-1.7, 1.2):
            lamp.box("rb_iron", x, 0.5, z, 0.5, 4.0, 0.5)
    for name, z, out, yaw in (("fl", -3.0, 7.5, 0.35), ("fr", -3.0, 7.5, 0.35), ("bl", 10.0, 6.5, -0.5), ("br", 10.0, 6.5, -0.5)):
        W.sprawl_leg(root, name, 1 if name[1] == "l" else -1, (10.6 if z < 0 else 7.0, 13.0, z), out, yaw, 4.2, d, "rb_cinder", claw=p0, toes=4, mitten=1.3)
    for i in range(4):
        o = body.add(Part(f"f2_orb{i + 1}", (math.cos(i * 1.57) * 19, -9 - (i % 2) * 4, math.sin(i * 1.57) * 19)))
        o.box("rb_iron", -1.0, -1.6, -1.0, 2.0, 0.4, 2.0)
        o.box("rb_lamp", -0.8, -1.2, -0.8, 1.6, 2.0, 1.6)
    return root


# ------------------------------------------------------------------------------------------------ the Seventh Hour
def veilkeeper():
    """The Bound Veilkeeper: a judge in armour, a mask that has cracked twice, and behind him the clock whose hands are swords.
    'dial' turns; hour_1 to hour_12 are the swords; f2_loose are the chains he has pulled out of the wall."""
    m, v, c, st = "rb_marble", "rb_vein", "rb_blue", "rb_steel"
    root, body, head, e = W.person(21, 22, 13.6, 7.6, 21.5, 4.3, DK(m), c, lean=0.04, lw=5.0)
    body.box(m, -7.0, -22.4, -4.5, 14.0, 9.4, 9.0)
    torso(body, 13.8, 22, 8.6, m)
    for i in range(6):
        kid(body, (0, -12.8 + i * 1.75, -4.1), (0.05, 0, 0)).box(m if i % 2 else DK(m, 0.25), -4.6 + i * 0.12, 0, -0.6, 9.2 - i * 0.24, 1.5, 1.2)
    q = kid(body, (0, -18.0, -5.0))                                               # the seventh hour on his breast: a dial with one mark
    ring(q, v, 2.7, 12, (1.5, 0.7, 0.8), axis="z")
    q.box("rb_dark", -2.1, -2.1, -0.1, 4.2, 4.2, 0.4)
    kid(q, (0, 0, -0.2), (0, 0, math.pi + 0.52)).box("rb_halo", -0.25, -2.0, -0.2, 0.5, 2.2, 0.4)
    A.belt(body, "rb_brass", v, 14.0, 9.0, -3.2, 2.2)
    A.skirt(body, c, 14.0, 9.0, -1.8, 19.0, 8, alt="rb_cloth", rag=0.22, hem=v, fold=0.6)
    A.skirt(body, m, 14.4, 9.4, -2.0, 7.4, 6, lean=-0.12, alt=DK(m, 0.25), t=0.8, hem=v)
    for n, s in LR:
        A.pauldron(body, s, (8.0, -22.0, 0), 6.6, 9.0, m, v, lames=5)
        cp = body.add(Part(f"coat_{n}", (s * 3.6, -21.0, 5.0), (0.08, 0, s * -0.04)))
        A.drape(cp, c, 8.0, 39.0, 8, alt="rb_cloth", t=0.55, rag=0.2, seed=7 + s, fold=0.8, hem=v)
    drum(head, DK(m), 2.2, -2.2, 3.0)
    mask(head, 7.0, 11.0, 7.4, crack=5)
    A.dome(head, m, 7.6, 2.8, 8.0, -10.4, 4, rim=v)
    for i in range(9):                                                         # a judge's tall collar and crown of hands
        a = (i - 4) * 0.30
        t = kid(head, (math.sin(a) * 4.0, -10.6, 2.6 - math.cos(a) * 5.0), (0.10, -a, 0))
        l = 5.0 if i % 2 else 3.2
        t.box(v, -0.5, -l, -0.35, 1.0, l, 0.7)
        A.shard(t, "rb_steel", (0, -l, 0), (0, 0, 0), 0.8, 2.0)
        lock(body, m, (math.sin(a) * 6.4, -21.0, 4.8 - math.cos(a) * 1.2), (0.32, -a, 0), 1.8, 7.0, 0.7, v, up=True)
    for i in range(7):
        o = i - 3
        lock(head, "rb_plume", (o * 0.95, -1.6, -3.4 + abs(o) * 0.35), (0.05, 0, -o * 0.05), 1.2, 9.4 - abs(o) * 1.4, 0.8)
    for side, s in LR:
        A.cuff(e[f"fore_{side}"], s, m, v, 1.8, 7.2, 4.9)
        ring(e[f"fore_{side}"], "rb_brass", 3.4, 10, (2.3, 1.7, 1.1), y=9.0, axis="y")
        A.hand(e[f"arm_{side}"], s, 4.2, m, v, curl=0.55, fl=2.8)
        A.lames(e[f"shin_{side}"], m, v, 5.6, 5.8, 0.4, 2.4, 4)
        A.boot(e[f"leg_{side}"], s, 5.4, 8.6, m, v, h=3.0)
        chain(e[f"arm_{side}"], st, (s * 2.4, -0.6, 0.6), (0.12, 0, s * 0.10), 9, 1.5, curl=0.03)
        lo = body.add(Part(f"f2_loose_{side}", (s * 6.4, -15, 4.6), (0.5, 0, s * -0.5)))
        chain(lo, st, (0, 0, 0), (0, 0, 0), 16, 1.6, curl=0.045)
    # the clock
    dial = root.add(Part("dial", (0, -38.0, 15.0)))
    R = 58.0
    ring(dial, m, R, 48, (2 * math.pi * R / 48 * 1.05, 6.0, 4.0), axis="z", alt=DK(m, 0.18))
    ring(dial, v, R + 3.4, 48, (2 * math.pi * (R + 3.4) / 48 * 1.04, 1.4, 2.6), axis="z")
    ring(dial, "rb_brass", R - 3.4, 48, (2 * math.pi * (R - 3.4) / 48 * 1.05, 1.2, 4.8), axis="z")
    ring(dial, "rb_brass", 17.0, 24, (4.7, 1.6, 2.2), axis="z")
    ring(dial, v, 12.6, 20, (4.1, 1.0, 1.6), axis="z")
    for i in range(6):
        t = kid(dial, (0, 0, 1.4), (0, 0, i * math.pi / 3 + math.pi / 12))
        t.box("rb_brass", -0.8, -R + 3.4, -0.7, 1.6, R - 20, 1.4)
        for y in (-24, -33, -42):
            t.box(v, -1.5, y, -1.0, 3.0, 2.2, 2.0)
    for i in range(12):
        a = i * math.pi / 6
        t = kid(dial, (math.sin(a) * R, -math.cos(a) * R, 0), (0, 0, a))
        t.box("rb_brass", -3.6, -4.2, -3.0, 7.2, 8.4, 1.1)                         # the hour's plate, with its strokes
        t.box(m, -2.9, -3.5, -3.3, 5.8, 7.0, 0.5)
        for k in range(1 + i % 4):
            t.box("rb_halo", -2.3 + k * 1.35, -2.6, -3.5, 0.7, 5.2, 0.4)
        h = dial.add(Part(f"hour_{12 if i == 0 else i}", (math.sin(a) * (R - 5), -math.cos(a) * (R - 5), -4.0), (0, 0, a)))
        h.box("rb_brass", -0.9, -10.0, -0.9, 1.8, 7.4, 1.8)                        # grip outward, point to the middle
        for k in range(3):
            h.box("rb_blue", -1.1, -9.0 + k * 2.2, -1.1, 2.2, 1.0, 2.2)
        blob(h, v, 0, -10.8, 0, 1.6)
        h.box(v, -5.6, -3.0, -1.2, 11.2, 2.0, 2.4)
        for s in (1, -1):
            kid(h, (s * 5.6, -2.0, 0), (0, 0, s * -0.5)).box(v, -0.9, -1.6, -0.9, 1.8, 3.6, 1.8)
        h.box(st, -2.0, -1.4, -0.6, 4.0, 18.0, 1.2)
        h.box("rb_vein" if i % 3 else "rb_halo", -0.45, -1.0, -0.8, 0.9, 15.4, 1.6)
        h.box(st, -1.5, 16.4, -0.5, 3.0, 5.0, 1.0)
        h.box(st, -0.9, 21.2, -0.4, 1.8, 2.6, 0.8)
        h.box(st, -0.4, 23.6, -0.3, 0.8, 1.6, 0.6)
    arm_of(body, "r").rot, arm_of(body, "l").rot = (-0.12, 0, 0.42), (-0.12, 0, -0.42)
    return root


# ------------------------------------------------------------------------------------------------ worn by the two peoples
def angel_dress():
    """What an angel has that a person has not, hung on the ordinary body: 'back' sits at the neck, 'crown' at the head's foot."""
    root = Part("root")
    back = root.add(Part("back", (0, 0, 0)))
    wings(back, (1.4, 2.6, 2.3), 11.5, 13.0, ("rb_plume", "rb_white", "rb_plume"), 8, rot=(0.12, -0.72, -0.42), tips="rb_tip", thick=0.45)
    crown = root.add(Part("crown", (0, 0, 0)))
    halo(crown, 4.6, -10.6, 14, z=0.6, spikes=0)
    for s in (1, -1):
        kid(crown, (s * 4.2, -6.0, 0.6), (0.3, 0, s * 0.25)).box("rb_vein", -0.35, -2.8, -0.5, 0.7, 3.4, 1.4)
    return root


def devil_dress():
    """Horns grown back over the skull and a tail with a hook of bone."""
    root = Part("root")
    back = root.add(Part("back", (0, 0, 0)))
    W.scale_tail(back, "rb_hide", "rb_cinder", "rb_hide_dk", 5, 2.6, 2.8, (0, 11.0, 1.8), rot=(-0.75, 0.05, 0.1), end="rb_bone")
    crown = root.add(Part("crown", (0, 0, 0)))
    for s in (1, -1):
        A.horn(crown, s, "rb_bone", (2.8, -7.2, -1.6), (-0.35, 0, 0.55), [(2.6, 1.8, 0, 0), (2.6, 1.5, -0.35, -0.15), (2.4, 1.1, -0.45, -0.25), (2.0, 0.7, -0.4, -0.3)], bands="rb_fire")
        kid(crown, (s * 4.0, -3.6, 0.2), (0, s * -0.5, s * 0.45)).box("rb_hide", -0.3, -0.6, -0.4, 0.6, 1.4, 3.0)
    return root


#  id, builder, texture, preview scale, preview centre y
MOBS = [
    ("plumb_warden", plumb_warden, (128, 128), 8, 2), ("vigil_lion", vigil_lion, (128, 128), 9, 8), ("watchwheel", watchwheel, (128, 128), 10, 9),
    ("ashlistener", ashlistener, (128, 64), 10, 12), ("chainhaul", chainhaul, (128, 128), 8, 6), ("cinderwing", cinderwing, (128, 64), 9, 14),
    ("dawnhart", dawnhart, (128, 128), 5, -6), ("stillwader", stillwader, (128, 128), 5, -4), ("stormwright", stormwright, (128, 128), 5.5, -4),
    ("cairnback", cairnback, (128, 128), 5.5, 8), ("slagwarden", slagwarden, (128, 128), 6, 0), ("gloamgullet", gloamgullet, (128, 128), 6, 6),
    ("veilkeeper", veilkeeper, (256, 256), 2.6, -26),
    ("angel_dress", angel_dress, (64, 64), 14, 4), ("devil_dress", devil_dress, (64, 64), 14, 4),
]
JAVA = W.ROOT / "src/main/java/com/projectzero/client/reach"


def write_java(entries):
    names, methods = [], []
    for old in JAVA.glob("ReachMeshes*.java"):
        old.unlink()
    groups, load = [[]], 0
    for e in entries:
        n = sum(len(p.boxes) for p in e[1].walk())
        if groups[-1] and load + n > 2200:
            groups.append([])
            load = 0
        groups[-1].append(e)
        load += n
    for g, group in enumerate(groups, 1):
        bodies = []
        for mid, root, tw, th in group:
            bodies.append(f"    static LayerDefinition {mid}() {{\n{java_layer(root, tw, th, name=mid)}\n    }}\n")
            methods.append(f"    public static LayerDefinition {mid}() {{ return ReachMeshes{g}.{mid}(); }}")
            names.append(f'        WaveLayers.PATHS.put("{mid}", new String[]{{{", ".join(chr(34) + p + chr(34) for p in W.paths(root))}}});')
            if root.joints:
                names.append(f'        WaveLayers.JOINTS.put("{mid}", new String[]{{{", ".join(chr(34) + j + chr(34) for j in root.joints)}}});')
        (JAVA / f"ReachMeshes{g}.java").write_text(f"""package com.projectzero.client.reach;

{W.IMPORTS}
/** GENERATED by tools/mobs/reach_beasts.py: do not edit by hand. Bodies for {{@link ReachLayers}}. */
final class ReachMeshes{g} {{
    private ReachMeshes{g}() {{}}

{chr(10).join(bodies)}}}
""", encoding="utf-8")
    (JAVA / "ReachLayers.java").write_text(f"""package com.projectzero.client.reach;

import com.projectzero.client.wave.WaveLayers;
import net.minecraft.client.model.geom.builders.LayerDefinition;

/** GENERATED by tools/mobs/reach_beasts.py: do not edit by hand. The bodies of the hidden realms; their part names go to {{@link WaveLayers}}. */
public final class ReachLayers {{
    private ReachLayers() {{}}

    /** Call before a model of one of these is made. */
    public static void init() {{}}

    static {{
{chr(10).join(names)}
    }}

{chr(10).join(methods)}
}}
""", encoding="utf-8")


def main():
    arg = lambda k: sys.argv[sys.argv.index(k) + 1] if k in sys.argv else None
    preview = Path(arg("--preview")) if arg("--preview") else None
    only = set(arg("--only").split(",")) if arg("--only") else None
    JAVA.mkdir(parents=True, exist_ok=True)
    if preview:
        preview.mkdir(parents=True, exist_ok=True)
    entries = []
    for i, (mid, build, (tw, th), scale, cy) in enumerate(MOBS):
        if only and mid not in only and "--no-java" in sys.argv:
            continue
        root = build()
        root.joints = joints.rig(root)
        while True:
            try:
                pack(root, tw, th)
                break
            except SystemExit:
                tw, th = (tw * 2, th) if tw <= th else (tw, th * 2)
        entries.append((mid, root, tw, th))
        if only and mid not in only:
            continue
        tex, glow = W.paint(root, tw, th, 7300 + i)
        tex.save(W.TEX / f"{mid}.png")
        glow.save(W.TEX / f"{mid}_glow.png")
        print(f"{mid}: {tw}x{th}, {sum(1 for _ in root.walk()) - 1} parts")
        if preview:
            for name, view in (("front", (35, 15)), ("side", (90, 5))):
                render(root, tex, {}, view=view, size=(560, 560), scale=scale, center=np.array([0, cy, 0], float)).save(preview / f"{mid}_{name}.png")
    if "--no-java" not in sys.argv:
        write_java(entries)


if __name__ == "__main__":
    main()
