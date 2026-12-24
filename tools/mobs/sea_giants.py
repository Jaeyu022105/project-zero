"""The big sea creatures and the hydra (DESIGN-DOCUMENT §33b, §33d): Hollowcry, Moorback and Vashra, the Mire Hydra.

Run from the repo root:  python tools/mobs/sea_giants.py [--preview DIR]

These are drawn by their own renderers (client/sea/HollowcryRenderer, MoorbackRenderer, client/mob/MireHydraRenderer)
because their bodies are split: the Hollowcry's links and the hydra's heads follow part entities, so each piece
is its own small layer and the renderer places it. Each layer here is modelled at 1/SCALE size and drawn scaled
up by the renderer (SCALE in the table below), which keeps the textures a sane size.

Writes:
- src/main/java/com/projectzero/client/sea/SeaGiantLayers.java (whole file generated)
- textures/entity/sea/<id>.png and <id>_glow.png

All designs are ours (AGENTS.md section 3). What changed from each seed is written in §33.
"""
from __future__ import annotations

import math
import random
import sys
from pathlib import Path

import numpy as np

sys.path.insert(0, str(Path(__file__).parent))
import anatomy as A  # noqa: E402
from anatomy import around, barrel, blob, drum, kid, lock, rock, sb  # noqa: E402
from mobmodel import Part, pack, java_layer, render  # noqa: E402
import wave  # noqa: E402  (shared painter and material table)

ROOT = Path(__file__).resolve().parents[2]
JAVA = ROOT / "src/main/java/com/projectzero/client/sea/SeaGiantLayers.java"
TEX = ROOT / "src/main/resources/assets/projectzero/textures/entity/sea"

wave.MATS.update({
    # Hollowcry: pale bone plates over a dark red body, red gill frills
    "hc_plate": ((214, 206, 188), (238, 232, 218), (150, 140, 120), "bone", False),
    "hc_flesh": ((92, 26, 34), (130, 44, 52), (54, 12, 18), "skin", False),
    "hc_belly": ((150, 70, 70), (180, 100, 96), (100, 40, 44), "bands", False),
    "hc_hook": ((228, 220, 200), (250, 246, 234), (170, 160, 136), "smooth", False),
    "hc_frill": ((200, 40, 48), (240, 96, 96), (130, 20, 28), "fin", True),
    "hc_eye": ((255, 214, 120), (255, 246, 210), (220, 150, 60), "flame", True),
    "hc_throat": ((60, 10, 18), (100, 26, 34), (30, 4, 8), "slime", False),
    "hc_plate_dark": ((166, 154, 132), (196, 186, 164), (112, 100, 82), "bone", False),
    "hc_flesh_dark": ((60, 16, 24), (92, 30, 38), (34, 8, 12), "skin", False),
    "hc_socket": ((22, 6, 10), (40, 12, 18), (10, 2, 4), "slime", False),
    # Moorback: a broad slate-grey whale with a coral-and-sand isle on its back
    "mb_hide": ((74, 86, 98), (104, 118, 130), (44, 52, 62), "skin", False),
    "mb_belly": ((196, 200, 194), (222, 226, 220), (150, 156, 150), "bands", False),
    "mb_barnacle": ((214, 208, 190), (240, 236, 222), (160, 152, 130), "speck", False),
    "mb_stone": ((124, 120, 108), (160, 156, 142), (84, 80, 70), "rock", False),
    "mb_sand": ((222, 206, 156), (242, 230, 190), (180, 162, 110), "speck", False),
    "mb_coral_r": ((214, 84, 96), (244, 136, 140), (150, 50, 64), "speck", False),
    "mb_coral_y": ((230, 190, 70), (252, 226, 130), (170, 130, 30), "speck", False),
    "mb_coral_b": ((70, 120, 210), (120, 170, 240), (40, 70, 150), "speck", True),
    "mb_trunk": ((106, 80, 54), (140, 108, 76), (70, 50, 30), "bark", False),
    "mb_leaf": ((76, 140, 70), (120, 180, 104), (44, 90, 40), "leaf", False),
    "mb_plank": ((118, 92, 62), (150, 122, 88), (78, 58, 36), "plank", False),
    "mb_hide_dark": ((56, 66, 76), (82, 94, 106), (34, 40, 48), "skin", False),
    "mb_scar": ((128, 140, 148), (158, 170, 176), (92, 102, 110), "skin", False),
    "mb_weed": ((62, 104, 78), (92, 140, 104), (36, 66, 48), "leaf", False),
    "mb_leaf_dark": ((54, 112, 58), (86, 148, 82), (32, 72, 36), "leaf", False),
    "mb_eye": ((30, 30, 34), (120, 140, 160), (10, 10, 12), "eye", False),
    "mb_light": ((140, 230, 255), (230, 252, 255), (80, 170, 220), "flame", True),
    # Vashra, the Mire Hydra: peat and drowned roots and temple stone, moss-and-black necks
    "hy_peat": ((58, 44, 30), (86, 68, 48), (34, 24, 16), "rock", False),
    "hy_root": ((88, 66, 44), (118, 92, 64), (56, 40, 24), "bark", False),
    "hy_stone": ((126, 128, 114), (160, 162, 148), (84, 86, 74), "rock", False),
    "hy_moss": ((70, 96, 46), (102, 130, 70), (42, 60, 26), "moss", False),
    "hy_neck": ((44, 60, 40), (74, 96, 62), (18, 24, 16), "scale", False),
    "hy_hide": ((36, 48, 34), (64, 82, 54), (14, 20, 12), "scale", False),
    "hy_spine": ((150, 138, 108), (190, 178, 146), (90, 80, 60), "bone", False),
    "hy_frill": ((70, 88, 44), (112, 128, 66), (36, 46, 22), "fin", False),
    "hy_scale": ((62, 82, 52), (96, 120, 78), (32, 44, 28), "scale", False),
    "hy_socket": ((16, 20, 12), (30, 36, 22), (8, 10, 6), "slime", False),
    "hy_eyeglow": ((210, 236, 80), (248, 255, 170), (150, 180, 30), "flame", True),
    "hy_belly": ((196, 178, 80), (226, 210, 120), (150, 130, 50), "bands", False),
    "hy_tooth": ((232, 226, 206), (252, 250, 238), (180, 172, 150), "bone", False),
    "hy_eye": ((214, 222, 206), (244, 248, 238), (160, 170, 150), "eye", False),
    "hy_gold": ((250, 196, 60), (255, 236, 150), (200, 140, 20), "flame", True),
    "hy_mouth": ((120, 40, 44), (160, 70, 70), (70, 20, 24), "slime", False),
    "hy_stump": ((150, 50, 50), (190, 90, 80), (90, 24, 26), "slime", False),
    "hy_char": ((40, 32, 28), (80, 60, 44), (16, 12, 10), "rock", False),
    "hy_ember": ((255, 120, 40), (255, 200, 110), (200, 60, 20), "flame", True),
})


# ================================================================= HOLLOWCRY (drawn at x2)

def gill_frill(p, s, n, l, seed=1, y0=-4.0, y1=5.0, z=0.0, back=0.55):
    """A feathery gill: rays sweeping back off the side, each with a fringe of filaments."""
    for i in range(n):
        f = i / max(1, n - 1)
        ll = l * (0.7 + 0.3 * math.sin(f * math.pi)) * (0.92 + 0.08 * ((i * 3 + seed) % 3))
        q = kid(p, (0, y0 + (y1 - y0) * f, z), (0, s * -back, s * (0.5 - f)))
        sb(q, "hc_flesh", s, 0, -0.45, -0.45, ll * 0.5, 0.9, 0.9)
        e = kid(q, (s * ll * 0.48, 0, 0), (0, s * -0.35, s * 0.2))
        sb(e, "hc_frill", s, 0, -0.35, -0.35, ll * 0.52, 0.7, 0.7)
        for k in range(4):
            sb(q if k < 2 else e, "hc_frill", s, ll * (0.14 + 0.22 * (k % 2)), -0.2, 0, 0.7, 0.4, 2.6 - 0.35 * k)


def hollowcry_head():
    """Head of the Hollowcry: a bone-plated skull with four hooked jaw-arms that close into a cage."""
    PL, PD, FL, FD, HK = "hc_plate", "hc_plate_dark", "hc_flesh", "hc_flesh_dark", "hc_hook"
    root = Part("root")
    head = root.add(Part("head", (0, 12, 0)))
    barrel(head, FL, 20, 18, 18, 0, 0, -9)
    barrel(head, FD, 17, 15.5, 3.0, 0, 0, 7.6)
    for i, (z, w, y) in enumerate(((-9.0, 13.0, -9.2), (-5.2, 15.5, -10.2), (-1.0, 16.5, -10.6), (3.2, 15.0, -10.0))):   # crown plates lapping back
        q = kid(head, (0, y, z), (-0.16, 0, 0))
        q.box(PL, -w / 2, -0.8, -0.6, w, 2.0, 5.4)
        q.box(PD, -w * 0.38, -1.5, 0.2, w * 0.76, 1.0, 4.4)
        q.box(PL, -1.2, -2.8, 1.0, 2.4, 2.0, 3.4)
        A.fang(q, HK, (0, -2.4, 3.6), 3.2, 1.3, (-0.7, 0, 0), up=True)
        for s in (1, -1):
            r = kid(q, (s * w * 0.48, 0.2, 0), (0, 0, s * 0.62))
            sb(r, PL if i % 2 else PD, s, -0.4, -0.5, -0.4, 5.6 - 0.3 * i, 1.4, 5.0)
            A.fang(r, HK, (s * 4.6, -0.2, 3.8), 2.4, 1.0, (-0.9, 0, s * 0.3), up=True)
    for s in (1, -1):                                                   # cheek plates, muscle cords and a chin of bone
        for i in range(3):
            q = kid(head, (s * 9.8, 0.4 + i * 3.0, -5.4 + i * 1.6), (0, s * -0.10, s * -0.12 * i))
            sb(q, PD if i % 2 else PL, s, -0.4, -0.2, 0, 1.4, 2.8, 9.5 - i * 1.4)
        for i in range(4):
            q = kid(head, (s * (2.2 + i * 2.2), 8.4 - i * 0.5, -7.6), (0, s * 0.04 * i, 0))
            q.box("hc_belly", -0.9, -0.2, 0, 1.8, 1.4, 15.0 - i)
        for row in range(2):                                            # two rows of small eyes, each in its socket, the first ones facing forward
            for k in range(4):
                yaw = (0.55, 0.95, 1.25, 1.45)[k]
                x, z = (8.4, 9.9, 10.5, 10.6)[k], (-9.0, -7.0, -4.2, -1.4)[k]
                A.eye(head, s, (x, -5.6 + row * 3.0 + 0.2 * k, z), 1.7 - 0.12 * k, 1.5 - 0.12 * k, ("hc_socket", "hc_eye"), yaw=yaw, tilt=0.12,
                      brow=PD if row == 0 else None, slit="hc_socket", deep=0.8)
    for w, z in ((7.4, -9.3), (5.8, -9.7)):                                 # the throat between the jaws, ring inside ring of teeth
        drumlike = "hc_flesh_dark" if w > 7 else "hc_throat"
        for a_, c in ((1, 0.5), (0.5, 1), (0.8, 0.8)):
            head.box(drumlike, -w * a_, -w * c * 0.86, z, 2 * w * a_, 2 * w * c * 0.86, 1.0)
    head.box("hc_socket", -2.6, -2.4, -9.95, 5.2, 4.8, 0.5)
    for n, r, l in ((14, 6.6, 3.2), (10, 4.4, 2.4)):
        for i in range(n):
            a_ = i * 2 * math.pi / n
            q = kid(head, (math.sin(a_) * r, -math.cos(a_) * r * 0.86, -9.4 if r > 5 else -9.8), (0, 0, a_))
            q = kid(q, (0, 0, 0), (-0.75 if r > 5 else -0.95, 0, 0))
            q.box(HK, -0.5, -0.4, -l * 0.6, 1.0, 1.0, l * 0.6)
            q.box(HK, -0.28, -0.2, -l, 0.56, 0.6, l * 0.5)
    for name, sx, sy in (("jaw_ul", 1, -1), ("jaw_ur", -1, -1), ("jaw_ll", 1, 1), ("jaw_lr", -1, 1)):
        j = head.add(Part(name, (sx * 7, sy * 6, -9), (0, 0, 0)))
        blob(j, FL, 0, 0, 0.4, 2.8)
        barrel(j, FD, 3.0, 3.0, 9.4, 0, 0, -9)
        for i in range(4):                                                # overlapping bone sleeves down the arm
            w = 4.2 - i * 0.3
            q = kid(j, (sx * 0.3, sy * 0.3, -0.6 - i * 2.2), (sy * -0.10, sx * 0.10, 0))
            for a_, c in ((1, 0.62), (0.62, 1)):
                q.box(PL if i % 2 == 0 else PD, -w * a_ / 2, -w * c / 2, -2.4, w * a_, w * c, 2.6)
        for i in range(3):                                                # barbs on the inside
            q = kid(j, (-sx * 1.5, -sy * 1.5, -2.6 - i * 2.2), (0, 0, math.atan2(-sx, sy)))
            A.fang(q, HK, (0, 0, 0), 2.6 - 0.3 * i, 0.9, (0.45, 0, 0), up=True)
        for i in range(2):                                                # skin webbing trailing off the elbow
            lock(j, "hc_frill", (sx * 1.6, sy * 1.6, -3.0 - i * 3.0), (0.3, 0, -sx * 0.5 if sy > 0 else sx * 2.6), 1.6, 4.2, 0.4)
        hk = j.add(Part(name + "_hook", (0, 0, -9), (0, 0, 0)))
        blob(hk, PD, 0, 0, 0, 1.9)
        barrel(hk, HK, 2.8, 2.8, 3.6, 0, 0, -3.4)
        q = kid(hk, (0, 0, -3.0), (sy * -0.38, sx * 0.38, 0))                 # hooked tip curls in, in three joints
        q.box(HK, -1.05, -1.05, -2.8, 2.1, 2.1, 3.0)
        q = kid(q, (0, 0, -2.5), (sy * -0.45, sx * 0.45, 0))
        q.box(HK, -0.75, -0.75, -2.0, 1.5, 1.5, 2.2)
        kid(q, (0, 0, -1.8), (sy * -0.45, sx * 0.45, 0)).box("hc_plate", -0.42, -0.42, -1.6, 0.84, 0.84, 1.8)
    for side, s in (("l", 1), ("r", -1)):
        fr = head.add(Part("frill_" + side, (s * 9.4, -2, 3), (0, 0, s * -0.3)))
        gill_frill(fr, s, 7, 11.0, 1, -6.0, 8.0, 0.0)
        gill_frill(fr, s, 5, 7.5, 2, -3.0, 6.0, 3.0, 0.8)
    return root


def hollowcry_link():
    """One body link: a dark red segment under a ridged bone saddle plate, short side fins."""
    PL, PD, FL, FD, HK = "hc_plate", "hc_plate_dark", "hc_flesh", "hc_flesh_dark", "hc_hook"
    root = Part("root")
    seg = root.add(Part("seg", (0, 12, 0)))
    barrel(seg, FL, 18, 16, 34, 0, 0, -17)                              # 34 px = 4.25 blocks: links meet
    for i in range(5):                                                  # muscle rings bulging between the plates
        barrel(seg, FD if i % 2 else FL, 18.8, 16.8, 2.6, 0, 0, -15.5 + i * 6.9)
    for i in range(6):                                                  # saddle plates lapping back, a hooked crest on each
        z = -16.0 + i * 5.4
        q = kid(seg, (0, -8.0, z), (-0.14, 0, 0))
        q.box(PL, -5.6, -1.4, -0.4, 11.2, 2.4, 6.6)
        q.box(PD, -4.0, -2.2, 0.4, 8.0, 1.2, 5.2)
        q.box(PL, -1.2, -3.6, 1.0, 2.4, 1.8, 4.2)
        A.fang(q, HK, (0, -3.2, 4.0), 3.6 - 0.2 * abs(i - 2), 1.3, (-0.75, 0, 0), up=True)
        for s in (1, -1):
            r = kid(q, (s * 5.2, -0.4, 0), (0, 0, s * 0.72))
            sb(r, PD if i % 2 else PL, s, -0.4, -0.7, -0.2, 5.0, 1.8, 6.0)
            r = kid(r, (s * 4.4, 0, 0), (0, 0, s * 0.55))
            sb(r, PL if i % 2 else PD, s, -0.3, -0.5, 0, 3.8, 1.4, 5.4)
            if i % 2:
                A.fang(r, HK, (s * 2.4, -0.3, 4.2), 2.4, 1.0, (-0.8, 0, s * 0.4), up=True)
    for i in range(8):                                                  # ribbed belly
        q = kid(seg, (0, 7.5, -16 + i * 4.1), (0.10, 0, 0))
        q.box("hc_belly", -6.0, -0.4, 0, 12.0, 1.4, 3.8)
        q.box("hc_belly", -4.0, 0.4, 0.4, 8.0, 1.0, 3.0)
    for s in (1, -1):                                                   # a row of dim lights down each flank
        for i in range(5):
            q = kid(seg, (s * 9.2, 1.6 + 0.4 * (i % 2), -13 + i * 6.4))
            sb(q, "hc_socket", s, -0.4, -1.0, -1.0, 0.8, 2.0, 2.0)
            sb(q, "hc_eye", s, -0.1, -0.5, -0.5, 0.8, 1.0, 1.0)
    for side, s in (("l", 1), ("r", -1)):
        f = seg.add(Part("fin_" + side, (s * 8.6, 3.4, -4), (0, 0, s * 0.4)))
        gill_frill(f, s, 6, 8.5, 3, -1.6, 2.4, 0.0, 0.7)
        gill_frill(f, s, 4, 6.0, 4, -1.0, 2.0, 8.0, 0.8)
    return root


def hollowcry_tail():
    """Tail: tapering links ending in a split bone fluke."""
    PL, PD, FL, FD, HK = "hc_plate", "hc_plate_dark", "hc_flesh", "hc_flesh_dark", "hc_hook"
    root = Part("root")
    seg = root.add(Part("seg", (0, 12, 0)))
    for z, d, w, h in ((-14, 8, 12.6, 11.6), (-7, 8, 11.0, 10.2), (0, 8, 9.4, 8.8), (6, 7, 8.0, 7.4)):
        barrel(seg, FL, w, h, d, 0, 0, z)
        barrel(seg, FD, w * 1.05, h * 1.05, 1.6, 0, 0, z + d * 0.4)
    for i in range(6):
        k = 1 - 0.09 * i
        q = kid(seg, (0, -5.4 * k, -13.5 + i * 4.2), (-0.16, 0, 0))
        q.box(PL if i % 2 else PD, -4.6 * k, -1.2, -0.3, 9.2 * k, 2.0, 5.2)
        q.box(PL, -1.0, -2.6, 0.8, 2.0, 1.6, 3.4)
        A.fang(q, HK, (0, -2.2, 3.2), 3.0 * k, 1.1, (-0.8, 0, 0), up=True)
        for s in (1, -1):
            r = kid(q, (s * 4.4 * k, 0, 0), (0, 0, s * 0.8))
            sb(r, PD if i % 2 else PL, s, -0.3, -0.5, 0, 4.0 * k, 1.4, 4.6)
        seg.box("hc_belly", -3.6 * k, 5.0 * k - 0.2, -13.5 + i * 4.2, 7.2 * k, 1.0, 3.7)
    for s in (1, -1):
        f = kid(seg, (s * 5.0, 2.0, -2), (0, 0, s * 0.4))
        gill_frill(f, s, 4, 6.5, 5, -1.0, 1.6, 0.0, 0.8)
    t2 = seg.add(Part("tip", (0, 0, 12)))
    barrel(t2, FL, 6.8, 6.4, 8.0, 0, 0, 0)
    barrel(t2, FL, 5.0, 4.8, 8.0, 0, 0, 6)
    for i in range(3):
        q = kid(t2, (0, -3.0 + 0.4 * i, 1.0 + i * 3.6), (-0.16, 0, 0))
        q.box(PL if i % 2 else PD, -2.8 + 0.4 * i, -0.8, 0, 5.6 - 0.8 * i, 1.4, 4.2)
        A.fang(q, HK, (0, -0.6, 2.8), 2.4, 0.9, (-0.8, 0, 0), up=True)
    for s in (1, -1):                                                   # the split fluke: bone spars with frill between, hooked ends
        for i, (yaw, l) in enumerate(((1.25, 15.0), (0.85, 14.0), (0.45, 12.0), (0.12, 9.0))):
            q = kid(t2, (s * 1.2, 0, 10.5), (0, s * yaw, 0))
            q.box(PL if i % 2 == 0 else PD, -0.9 + 0.1 * i, -0.8, 0, 1.8 - 0.2 * i, 1.6 - 0.2 * i, l * 0.6)
            q.box(HK, -0.55, -0.5, l * 0.55, 1.1, 1.0, l * 0.45)
            A.fang(q, HK, (0, 0, l * 0.95), 3.0, 0.9, (1.57, 0, s * 0.5))
            if i < 3:
                w = kid(q, (0, 0, 1.5), (0, s * -0.2, 0))
                sb(w, "hc_frill", -s, 0.4, -0.2, 0, 3.4, 0.4, l * 0.62)
    return root


# ================================================================= MOORBACK (drawn at x5)

def coral(p, kind, x, y, z, h, mat, seed):
    """One coral head: a branching stag, a stack of shelves, a brain dome or a bunch of tubes. Stands on y."""
    rng = random.Random(seed)
    q = kid(p, (x, y, z), (0, rng.uniform(0, 6.28), 0))
    if kind == 0:
        q.box(mat, -0.45, -h * 0.5, -0.45, 0.9, h * 0.5, 0.9)
        for i in range(4):
            b = kid(q, (0, -h * (0.2 + 0.12 * i), 0), (0.5 * math.cos(i * 1.6), 0, 0.65 * math.sin(i * 1.6)))
            b.box(mat, -0.3, -h * 0.5, -0.3, 0.6, h * 0.5, 0.6)
            kid(b, (0, -h * 0.3, 0), (0, 0, 0.7 * (-1) ** i)).box(mat, -0.22, -h * 0.28, -0.22, 0.44, h * 0.28, 0.44)
    elif kind == 1:
        for i in range(3):
            w = h * (0.9 - 0.2 * i)
            q.box(mat, -w * 0.5, -h * 0.28 * (i + 1), -w * 0.36, w, 0.45, w * 0.72)
            q.box(mat, -w * 0.36, -h * 0.28 * (i + 1) - 0.02, -w * 0.5, w * 0.72, 0.45, w)
        q.box(mat, -0.5, -h * 0.84, -0.5, 1.0, h * 0.84, 1.0)
    elif kind == 2:
        blob(q, mat, 0, -h * 0.26, 0, h * 0.42, 0.8)
        for i in range(3):
            q.box("mb_barnacle", -h * 0.36, -h * 0.62, -h * 0.24 + i * h * 0.2, h * 0.72, 0.25, 0.3)
    else:
        for i in range(6):
            a = i * 1.05
            hh = h * rng.uniform(0.5, 1.0)
            t = kid(q, (math.sin(a) * 0.8, 0, math.cos(a) * 0.8), (math.cos(a) * -0.15, 0, math.sin(a) * 0.15))
            t.box(mat, -0.38, -hh, -0.38, 0.76, hh, 0.76)
            t.box("mb_eye", -0.2, -hh - 0.05, -0.2, 0.4, 0.2, 0.4)


def barnacles(p, s, x, spots, seed=1):
    """Cones of barnacles on a flank, open at the tip, in clusters."""
    rng = random.Random(seed)
    for y, z, n in spots:
        for i in range(n):
            r = rng.uniform(0.6, 1.3)
            q = kid(p, (s * x, y + rng.uniform(-2.2, 2.2), z + rng.uniform(-3, 3)), (0, 0, s * 1.57))
            q.box("mb_barnacle", -r, -r * 0.7, -r, 2 * r, r * 0.8, 2 * r)
            q.box("mb_barnacle", -r * 0.62, -r * 1.2, -r * 0.62, 1.24 * r, r * 0.6, 1.24 * r)
            q.box("mb_eye", -r * 0.25, -r * 1.25, -r * 0.25, 0.5 * r, 0.2, 0.5 * r)


def moorback():
    """A broad, flat whale (40 long) with a back of coral, stone and a little sand isle: two or three small
    trees and a wrecked rowboat on it. Its flanks are crusted with barnacles. Drawn x5: 1 px = 5/16 block,
    so 128 px long = 40 blocks; the sand top sits at 28.8 px = 9 blocks, level with the 14-block square
    collider the player stands on, and the isle (48 px = 15 blocks) covers that square at any heading."""
    H, HD, BE, SC = "mb_hide", "mb_hide_dark", "mb_belly", "mb_scar"
    root = Part("root")
    body = root.add(Part("body", (0, 24, 0)))
    for z, d, w, y0, y1 in ((-56, 16, 41, -22.0, -1.0), (-42, 24, 44, -23.5, 0.0), (-20, 26, 44, -24.0, 0.0), (4, 24, 42, -23.0, -0.6), (26, 16, 37, -21.0, -2.0), (40, 16, 31, -19.0, -4.0)):
        h, cy = y1 - y0, (y0 + y1) / 2                                    # the long low body, swelling and tapering
        for a, c in ((1, 0.56), (0.9, 0.82), (0.72, 1.0)):
            body.box(H, -w * a / 2, cy - h * c / 2, z, w * a, h * c, d + 1)
    for z, d, w, y in ((-44, 20, 30, -25.4), (-26, 52, 38, -26.0), (24, 20, 28, -24.4)):   # back rise under the isle
        body.box(H, -w / 2, y, z, w, 4, d)
        body.box(HD, -w / 2 - 2, y + 1.8, z + 1, w + 4, 3, d - 2)
    for i in range(15):                                                  # throat grooves
        x = -14 + i * 2
        body.box(BE if i % 2 else "mb_scar", x - 0.8, -0.7 - abs(x) * 0.02, -54 + abs(x) * 0.4, 1.6, 1.2, 62 - abs(x) * 1.2)
    for s in (1, -1):
        for i in range(8):                                               # folds of skin and rib shadows along the flank
            q = kid(body, (s * (21.6 - 0.10 * max(0, i - 3) ** 2), -17.5, -40 + i * 10.5), (0.25, 0, s * -0.06))
            sb(q, HD, s, -0.6, 0, -0.9, 1.1, 13.0 - 0.7 * abs(i - 3), 1.8)
        for i in range(5):                                               # old scars, raked across
            kid(body, (s * 21.8, -13 + i * 1.3, -26 + i * 2.2), (0.9, 0, 0)).box(SC, -0.35, -4.0, -0.3, 0.7, 8.0 - i, 0.6)
        barnacles(body, s, 21.9, ((-10, -46, 6), (-15, -30, 7), (-6, -12, 6), (-14, 6, 6), (-8, 22, 5)), 5 + s)
        barnacles(body, s, 17.6, ((-11, 34, 5), (-13, 44, 5)), 8 + s)
        for i, z in enumerate(range(-50, 40, 9)):                          # flank lights in sockets (dark zones)
            q = kid(body, (s * (22.0 if abs(z) < 26 else 20.6), -8 + (i % 2), z))
            sb(q, "mb_eye", s, -0.5, -1.3, -1.3, 0.8, 2.6, 2.6)
            sb(q, "mb_light", s, -0.2, -0.8, -0.8, 0.8, 1.6, 1.6)
        for i in range(12):                                              # weed trailing from the edge of the back
            z = -40 + i * 7.2
            lock(body, "mb_weed", (s * 19.4, -23.6, z), (0.25, 1.57, 0), 1.8, 6.0 + (i * 5 % 4) * 1.4, 0.6)
    for i in range(7):                                                   # knuckled ridge toward the tail
        rock(body, HD, -2.2 + 0.2 * i, -25.8 + i * 0.75, 30 + i * 3.8, 4.4 - 0.4 * i, 3.0, 3.2)
    isle = body.add(Part("isle", (0, -26, 0)))
    isle.box("mb_stone", -22, -2, -22, 44, 2.4, 44)
    isle.box("mb_sand", -21, -2.8, -21, 42, 1, 42)
    isle.box("mb_sand", -10, -3.6, -9, 18, 1, 16)
    isle.box("mb_sand", -7, -3.55, -11, 12, 1, 20)
    rng = random.Random(33)
    for i in range(44):                                                  # a rim of broken reef rock
        a = i * 2 * math.pi / 44
        k = 21.8 / max(abs(math.cos(a)), abs(math.sin(a)))
        k = min(k, 26.0)
        w, h = rng.uniform(2.6, 4.6), rng.uniform(2.4, 4.2)
        q = kid(isle, (math.cos(a) * k, 0.6, math.sin(a) * k), (rng.uniform(-0.15, 0.15), rng.uniform(0, 1.5), rng.uniform(-0.15, 0.15)))
        rock(q, "mb_stone", -w / 2, -h, -w / 2, w, h + 1.4, w, 0.16)
        if i % 3 == 0:
            q.box("mb_weed", -w * 0.4, -h - 0.25, -w * 0.4, w * 0.8, 0.4, w * 0.8)
            lock(q, "mb_weed", (0, -h * 0.6, -w * 0.5), (0.1, 0, 0), 1.2, 4.6, 0.5)
    for k in range(26):                                                  # coral of four kinds round the rim
        a = k * 2 * math.pi / 26 + 0.2
        r = 18.6 + (k % 3) * 1.2
        coral(isle, k % 4, math.cos(a) * r, -2.6, math.sin(a) * r, 2.4 + rng.random() * 2.8, ("mb_coral_r", "mb_coral_y", "mb_coral_b")[k % 3], k)
    for i in range(16):                                                  # beach grass, shells and driftwood
        a, r = i * 2.4, 6 + (i * 5 % 9)
        x, z = math.cos(a) * r, math.sin(a) * r
        q = kid(isle, (x, -2.8, z), (0, a, 0))
        if i % 4 == 3:
            q.box("mb_barnacle", -0.7, -0.5, -0.5, 1.4, 0.6, 1.0)
            q.box("mb_coral_r", -0.3, -0.75, -0.3, 0.6, 0.4, 0.6)
        else:
            for j in range(4):
                lock(q, "mb_leaf" if j % 2 else "mb_leaf_dark", (0.3 * j - 0.5, 0, 0), (0.3 * (-1) ** j, j, 0.2 * (j - 1.5)), 0.5, 1.8 + 0.4 * j, 0.25, up=True)
    q = kid(isle, (-6, -2.7, 14), (0, 0.5, 0.06))
    drum(kid(q, rot=(1.57, 0, 0)), "mb_trunk", 0.6, -4, 8)
    kid(q, (0, 0, 1), (0, 0.8, -0.5)).box("mb_trunk", -0.3, -0.3, -3, 0.6, 0.6, 3)
    for i, (x, z, h) in enumerate(((-6, -4, 14), (8, 6, 11), (-10, 10, 9))):
        tr = isle.add(Part(f"tree{i + 1}", (x, -3.4, z), (0, 0, (i - 1) * 0.1)))
        q, y = tr, 0.0
        n = 5
        for k in range(n):                                               # leaning palm trunk in ringed joints
            q = kid(q, (0, y, 0), (0.05 * (-1) ** i, 0, 0.06 * (1 if i % 2 else -1)))
            w = 0.95 - 0.09 * k
            drum(q, "mb_trunk", w, -h / n - 0.1, h / n + 0.2)
            q.box("mb_plank", -w * 0.95, -h / n, -w * 0.95, 1.9 * w, 0.35, 1.9 * w)
            y = -h / n
        top = kid(q, (0, y, 0))
        blob(top, "mb_leaf_dark", 0, -0.2, 0, 1.2)
        for k in range(3):
            blob(top, "mb_trunk", math.sin(k * 2.1) * 1.0, 0.7, math.cos(k * 2.1) * 1.0, 0.6)      # coconuts
        for k, f in around(top, 9, 0.5, -0.4, 0):                                                 # fronds arching over, leaflets both sides
            c = kid(f, rot=(0.55 - 0.35 * (k % 2), 0, 0))
            m = "mb_leaf" if k % 2 else "mb_leaf_dark"
            for j in range(3):
                l = 2.6 - 0.3 * j
                c.box(m, -0.22, -0.15, 0, 0.44, 0.35, l)
                for sg in (1, -1):
                    for e in range(2):
                        kid(c, (sg * 0.15, 0, l * (0.25 + 0.45 * e)), (0, sg * 0.6, sg * 0.35)).box(m, -0.3, -0.1, 0, 0.6, 0.22, 2.3 - 0.4 * j)
                c = kid(c, (0, 0, l - 0.1), (-0.5, 0, 0))
    wreck = isle.add(Part("wreck", (7, -3.6, -9), (0.15, 0.5, 0.25)))      # a clinker-built rowboat with a hole in it
    wreck.box("mb_plank", -0.4, -0.5, -5.6, 0.8, 0.8, 11)
    for s in (1, -1):
        for k in range(3):
            b = kid(wreck, (s * (0.4 + 0.75 * k), -0.4 - 0.65 * k, 0), (0, 0, s * (-0.35 - 0.3 * k)))
            if k == 1 and s > 0:
                sb(b, "mb_plank", s, 0, -0.2, -5.0, 1.3, 0.35, 3.6)
                sb(b, "mb_plank", s, 0, -0.2, 1.4, 1.3, 0.35, 3.8)
            else:
                sb(b, "mb_plank", s, 0, -0.2, -5.0 + 0.3 * k, 1.3, 0.35, 10.0 - 0.6 * k)
        for z in (-3.4, -0.6, 2.4):
            kid(wreck, (s * 0.3, -0.4, z), (0, 0, s * 0.85)).box("mb_trunk", -0.25, -3.0, -0.25, 0.5, 3.0, 0.5)     # ribs
    for z in (-2.4, 2.0):
        wreck.box("mb_plank", -2.0, -1.9, z, 4.0, 0.35, 1.2)
    kid(wreck, (3.4, -0.6, 1), (0.2, 0.7, 0.9)).box("mb_trunk", -0.2, -5.0, -0.2, 0.4, 7.0, 0.4)                    # an oar
    kid(wreck, (0, -0.6, -5.4), (-0.5, 0, 0)).box("mb_plank", -0.3, -2.6, -0.5, 0.6, 2.8, 0.9)

    head = body.add(Part("head", (0, -11, -56)))
    for z, d, w, y0, y1 in ((-5, 5.5, 40.5, -10.8, 9.6), (-10, 6, 38.5, -10.0, 9.0), (-14, 5, 34.0, -8.2, 8.2), (-17, 4, 27.0, -5.6, 7.2)):   # a blunt, rounded prow of a head
        h, cy = y1 - y0, (y0 + y1) / 2
        for a, c in ((1, 0.58), (0.88, 0.84), (0.7, 1.0)):
            head.box(H, -w * a / 2, cy - h * c / 2, z, w * a, h * c, d)
    for s in (1, -1):
        A.eye(head, s, (18.6, 0.6, -10.8), 3.0, 2.6, ("mb_hide_dark", "mb_light"), yaw=0.95, tilt=0.18, brow=HD, slit="mb_eye", deep=1.0)
        for k in range(3):                                                # folds round the eye
            kid(head, (s * 19.4, 3.0 + k * 1.0, -9.6), (0, s * -0.55, s * 0.1)).box(SC if k == 1 else HD, -0.5, -0.3, -2.6 + 0.4 * k, 0.9, 0.6, 5.4 - k)
        lip = kid(head, (s * 9.6, 7.6, -14.8), (0, s * -0.42, 0))              # the long lips
        lip.box(HD, -10.0, -0.9, -1.4, 20.0, 1.8, 2.6)
        for k in range(9):                                                # tubercles over the snout, a stiff hair on some
            x, z = 2.4 + (k % 3) * 4.6, -16.5 + (k // 3) * 4.0
            y = -9.4 + 0.10 * (x - 6) + (3 - k // 3) * 1.3 - 1.6
            blob(head, HD if k % 2 else SC, s * x, y, z, 0.9)
        barnacles(head, s, 19.8, ((-4, -4, 5),), 21 + s)
        blow = kid(head, (s * 1.8, -10.9, -2.4), (0, s * 0.3, 0))               # paired blowholes
        blow.box("mb_eye", -0.6, -0.3, -1.6, 1.2, 0.6, 3.2)
        blow.box(HD, -1.5, -0.7, -2.0, 0.9, 1.0, 4.0)
        blow.box(HD, 0.6, -0.7, -2.0, 0.9, 1.0, 4.0)
    for k, (x, y, l, rz) in enumerate(((-7, -2, 9, 0.5), (-4.6, -1, 11, 0.55), (-2.2, -1.4, 8, 0.6), (8, 2.4, 7, -0.9), (9.6, 1.0, 5, -0.8))):   # rake marks of something bigger
        kid(head, (x, y, -17.0), (0, 0, rz)).box(SC, -0.4, -l / 2, -0.3, 0.8, l, 0.6)
    for k in range(4):                                                    # creases over the melon
        w = 24 - k * 3.4
        head.box(HD, -w / 2, 5.4 - k * 1.5, -17.35 + 0.1 * k, w, 0.6, 0.8)
    for k, (x, y, n) in enumerate(((-9, -3.6, 5), (10, -2.6, 6), (3, 3.0, 4))):
        rng2 = random.Random(60 + k)
        for i in range(n):
            r = rng2.uniform(0.6, 1.2)
            q = kid(head, (x + rng2.uniform(-2.4, 2.4), y + rng2.uniform(-1.8, 1.8), -16.9), (1.57, 0, 0))
            q.box("mb_barnacle", -r, -r * 0.7, -r, 2 * r, r * 0.8, 2 * r)
            q.box("mb_barnacle", -r * 0.6, -r * 1.2, -r * 0.6, 1.2 * r, r * 0.6, 1.2 * r)
            q.box("mb_eye", -r * 0.25, -r * 1.25, -r * 0.25, 0.5 * r, 0.2, 0.5 * r)
    for i in range(23):                                                   # a curtain of baleen behind the lip
        x = -15.4 + i * 1.4
        kid(head, (x, 7.6, -13.6 + 0.018 * x * x), (0.1, 0, 0)).box("mb_barnacle" if i % 2 else BE, -0.35, 0, -0.3, 0.7, 2.6, 2.4)
    jaw = head.add(Part("jaw", (0, 8, -2)))
    for z, d, w in ((-5, 6, 38), (-10, 6, 34), (-14, 5, 26)):
        jaw.box(H, -w / 2, 0.6, z, w, 2.2, d)
        jaw.box(BE, -w * 0.44, 1.6, z + 0.3, w * 0.88, 2.0, d)
    for i in range(9):                                                    # pleats that swell when it feeds
        x = -12 + i * 3
        jaw.box(BE if i % 2 else SC, x - 1.1, 3.2, -13.0 + abs(x) * 0.25, 2.2, 1.0, 13.5 - abs(x) * 0.25)
    for side, s in (("l", 1), ("r", -1)):
        fl = body.add(Part("wing_" + side, (s * 21, -5, -30), (0, 0, s * 0.35)))
        for x0, l, z0, d, t in ((-1, 7, -7.5, 14.0, 4.0), (5, 7, -6.6, 13.0, 3.2), (11, 7, -5.0, 11.4, 2.6), (17, 6, -3.0, 9.0, 2.0)):   # a long knuckled flipper
            sb(fl, H, s, x0, -t / 2, z0, l + 0.6, t, d)
            sb(fl, HD, s, x0 + 0.4, -t / 2 - 0.35, z0 + 2.0, l, 0.6, d - 4.0)
            sb(fl, BE, s, x0 + 0.2, t / 2 - 0.3, z0 + 1.2, l, 0.7, d - 2.4)
            blob(fl, HD, s * (x0 + l * 0.6), 0, z0, 1.3 * t / 3)                              # knobs on the leading edge
        for k in range(4):
            kid(fl, (s * (20 - k * 1.2), 0, 4.6 + k * 1.1), (0, s * 0.5, 0)).box(H, -1.0, -0.6, -1.0, 2.0, 1.2, 2.6)      # notched trailing edge
        barnacles(kid(fl, (s * 8, -1.8, -4), (0, 0, s * -1.57)), s, 0, ((0, 0, 5), (3, 3, 4)), 31 + s)
        for k in range(3):
            lock(fl, "mb_weed", (s * (5 + 4 * k), 1.0, 5.8 - k), (0.5, 0, 0), 1.4, 5.0, 0.5)
    tl = body.add(Part("tail1", (0, -11, 56)))
    for z, d, w, h in ((-1, 8, 28, 15.4), (6, 8, 23, 13.0), (13, 8, 18.5, 11.0)):
        barrel(tl, H, w, h, d, 0, -0.6, z)
    t2 = tl.add(Part("tail2", (0, 0, 19)))
    for z, d, w, h in ((0, 9, 15, 9.6), (8, 9, 11, 7.6)):
        barrel(t2, H, w, h, d, 0, -0.2, z)
    for t, n, w in ((tl, 5, 2.6), (t2, 4, 2.0)):
        for i in range(n):
            y = -8.0 + 0.55 * i if t is tl else -4.8 + 0.35 * i
            rock(t, HD, -w / 2, y - 1.0, 1.5 + i * 3.8, w, 2.4, 2.6)
        for s in (1, -1):
            for i in range(3):
                kid(t, (s * (10.5 if t is tl else 6.0), -2 + i * 2.4, 6), (0, s * -0.28, 0)).box(SC if i == 1 else HD, -0.4, -0.35, -5, 0.8, 0.7, 10)
    fluke = t2.add(Part("tail3", (0, 0, 15)))
    barrel(fluke, H, 8, 5, 7, 0, 0, 0)
    for s in (1, -1):                                                      # swept flukes with a ragged trailing edge
        for x0, l, z0, d, t in ((0, 8, 1.0, 11, 3.2), (7, 8, 4.0, 10, 2.6), (14, 7, 7.5, 8.4, 2.0), (20, 6, 11.0, 6.4, 1.5)):
            sb(fluke, H, s, x0, -t / 2, z0, l + 0.5, t, d)
            sb(fluke, HD, s, x0 + 0.5, -t / 2 - 0.3, z0 + 1.6, l - 0.6, 0.5, d - 3.4)
            sb(fluke, BE, s, x0 + 0.5, t / 2 - 0.25, z0 + 1.2, l - 0.6, 0.5, d - 2.6)
            for k in range(2):
                kid(fluke, (s * (x0 + 1.8 + 3.6 * k), 0, z0 + d - 0.4), (0, s * 0.25, 0)).box(HD, -1.4, -t * 0.35, -0.6, 2.4, t * 0.7, 2.0 + 0.8 * k)
        barnacles(kid(fluke, (s * 10, -1.4, 7), (0, 0, s * -1.57)), s, 0, ((0, 0, 4),), 41 + s)
    return root


# ================================================================= VASHRA, THE MIRE HYDRA (body x3, heads and necks x2)

def hydra_body():
    """A hunched, crocodile-heavy swamp reptile (Claude 2026-12-22, after Jaime found the first one a flat dirt box):
    black-green scaled hide over a deep chest, a shoulder hump the necks burst from, a row of bone spines down
    the back, splayed clawed legs and a long spiked tail. Drowned roots and one temple stone still cling to it."""
    HI, SCA, SP, TO, BE, MO, RO, ST = "hy_hide", "hy_scale", "hy_spine", "hy_tooth", "hy_belly", "hy_moss", "hy_root", "hy_stone"
    root = Part("root")
    body = root.add(Part("body", (0, 22, 0)))
    for z, d, w, y0, y1 in ((-20, 12, 44, -24, -1.6), (-10, 14, 48, -26, -1.0), (2, 12, 46, -25, -1.2), (12, 9, 38, -21, -2.0)):   # deep chest and belly (9 blocks at x3)
        h, cy = y1 - y0, (y0 + y1) / 2
        for a, c in ((1, 0.56), (0.88, 0.82), (0.66, 1.0)):
            body.box(HI, -w * a / 2, cy - h * c / 2, z + a, w * a, h * c, d - a * 0.5)
    for z, d, w, y in ((-12, 9, 24, -29.0), (-4, 10, 22, -29.4), (5, 9, 18, -27.6)):                 # spine ridge
        body.box(HI, -w / 2, y, z, w, 6, d)
    for i in range(9):                                                                               # belly plates
        z = -18 + i * 4.0
        q = kid(body, (0, -1.6, z), (0.08, 0, 0))
        q.box(BE, -15 + abs(i - 4) * 0.6, -0.4, 0, 30 - abs(i - 4) * 1.2, 1.2, 3.8)
        for s in (1, -1):
            kid(q, (s * (14.4 - abs(i - 4) * 0.6), 0, 0), (0, 0, s * -0.55)).box(BE, -3.0, -0.6, 0.2, 6.0, 1.2, 3.4)
    for s in (1, -1):                                                                                # rows of heavy scutes over the flanks, smaller lower down
        for r in range(5):
            y, n = -22.0 + r * 3.7, 9 - (r > 3)
            x = (18.6, 21.6, 23.4, 24.0, 23.0)[r]
            for i in range(n):
                z = -17.0 + i * 4.1 + (2.0 if r % 2 else 0)
                xx = x - max(0, z - 6) * 0.34 - max(0, -12 - z) * 0.3
                k = 1.0 - 0.09 * r
                q = kid(body, (s * xx, y, z), (0.10, s * (0.12 if z > 6 else 0), s * (0.95 - 0.28 * r)))
                sb(q, SCA if (i + r) % 3 else HI, s, -1.8 * k, -0.9, -2.0 * k, 4.2 * k, 1.4, 4.2 * k)
                if r < 3:
                    sb(q, SP, s, -0.5 * k, -1.7, -0.9 * k, 1.2 * k, 1.0, 2.6 * k)
        for i in range(6):                                                                           # skin folds behind the forelegs
            kid(body, (s * 23.0, -9.0, -6 + i * 1.6), (0.15, 0, s * 0.05)).box(HI, -0.8, -4, -0.5, 1.4, 10.5 - i, 0.9)
    A.scutes(body, SCA, -28.6, (-11, 13, 8), 6.4, 1.6, l=5.0, rows=3, lean=-0.18, edge=HI)
    hump = body.add(Part("hump", (0, -18, -18)))                                                      # where the necks burst out
    for w, h, z, d in ((38, 18, -9, 11), (34, 21, -10.5, 11), (28, 24, -11.5, 10)):
        hump.box(HI, -w / 2, 4 - h, z, w, h, d)
    for k in range(6):                                                                               # chest plates down the front of the hump
        q = kid(hump, (0, -13.5 + k * 3.0, -11.6), (-0.16, 0, 0))
        w = 27 - 2.4 * k
        q.box(BE, -w / 2, -0.4, -0.8, w, 3.0, 1.4)
        q.box(BE, -w * 0.3, 0.6, -1.3, w * 0.6, 1.4, 0.8)
        for s in (1, -1):
            kid(q, (s * w / 2, 0, 0.4), (0, s * 0.5, 0)).box(SCA, -2.0, -0.4, -0.8, 4.0, 3.0, 1.6)
    for k in range(9):                                                                               # neck roots: torn collars of hide with bone showing through
        x = -14 + k * 3.5
        q = kid(hump, (x, -19.4 + abs(k - 4) * 0.35, -9.6), (0.35, 0, x * 0.035))
        A.fang(q, SP, (0, 0, 0), 5.0 - abs(k - 4) * 0.4, 1.8, (0, 0, 0), up=True)
        kid(q, (0.4, 0.6, -1.6), (-0.3, 0, 0.1 * (-1) ** k)).box(SCA, -1.8, -2.0, -0.5, 3.6, 3.4, 1.1)
        kid(hump, (x, -18.6 + abs(k - 4) * 0.35, -2.6), (-0.45, 0, x * 0.03)).box(SCA if k % 2 else HI, -2.0, -2.6, -0.6, 4.0, 4.0, 1.3)
    rng = random.Random(7)
    for k, z in enumerate(range(-10, 16, 4)):                                                         # bone spines down the back, tilted back, webbed together
        h = 10.5 - abs(k - 2) * 1.1
        sp = body.add(Part(f"spine{k}", (0, -29, z), (0.45, 0, 0)))
        rock(sp, HI, -2.4, -1.6, -2.2, 4.8, 3.0, 4.8)
        A.fang(sp, SP, (0, -0.6, 0), h, 2.6, (-0.75, 0, 0), up=True)
        A.fang(sp, TO, (0, -h * 0.58 - 0.4, h * 0.42), h * 0.5, 1.2, (-1.0, 0, 0), up=True)
        kid(sp, (0, -1.0, 1.6), (-0.7, 0, 0)).box("hy_frill", -0.25, -h * 0.5, 0, 0.5, h * 0.5, 3.4)
    for s in (1, -1):                                                                                # side spine rows
        for k, z in enumerate(range(-12, 14, 5)):
            sp = body.add(Part(f"spine_{'l' if s > 0 else 'r'}{k}", (s * 18.4, -24, z), (0.3, 0, s * 0.6)))
            rock(sp, SCA, -1.8, -1.0, -1.8, 3.6, 2.0, 3.6)
            A.fang(sp, SP, (0, -0.4, 0), 6.4 - 0.5 * abs(k - 2), 1.8, (-0.7, 0, s * 0.2), up=True)
    for k in range(9):                                                                               # moss lying over the back, trailing off its edge
        x, z = rng.uniform(-17, 15), rng.uniform(-14, 12)
        q = kid(body, (x, -26.0 if abs(x) < 12 else -23.4, z), (0, rng.uniform(0, 3), x * 0.012))
        q.box(MO, -2.6, -0.7, -1.8, 5.2, 1.2, 3.6)
        q.box(MO, -1.6, -1.1, -2.4, 3.2, 0.9, 4.8)
    for k in range(14):
        s = 1 if k % 2 else -1
        z = -15 + k * 2.1
        lock(body, MO if k % 3 else RO, (s * (20.4 - max(0, z - 6) * 0.3), -22.4, z), (0.1, 0, s * -0.32), 1.8, 7.5 + rng.uniform(-2, 4), 0.8)
    for k in range(6):                                                                               # drowned roots grown round its flanks
        s = 1 if k % 2 else -1
        q, pv, rt = body, (s * 19.5, -23 + (k % 3), -12 + k * 4.4), (0.25 * (-1) ** k, 0, s * -0.35)
        for j in range(4):
            q = kid(q, pv, rt)
            w = 1.9 - 0.3 * j
            q.box(RO, -w / 2, 0, -w / 2, w, 5.4, w)
            pv, rt = (0, 5.1, 0), (0.22 * (-1) ** (j + k), 0, s * (0.24 if j else 0.05))
        lock(q, MO, (0, 2, 0), (0.1, 0, 0), 1.2, 4, 0.5)
    q = kid(body, (-22.6, -11.5, 8.0), (0.15, 0.25, -0.2))                                             # a temple stone it grew round, carving still legible
    rock(q, ST, -3.2, -4.4, -4.6, 6.4, 8.8, 9.2, 0.08)
    q.box(ST, -4.0, -5.2, -5.2, 7.6, 1.6, 10.4)
    q.box(ST, -4.0, 3.6, -5.2, 7.6, 1.4, 10.4)
    q.box("hy_char", -3.4, -2.6, -2.6, 0.6, 5.2, 5.2)
    q.box(ST, -3.7, -1.6, -1.6, 0.8, 3.2, 3.2)
    q.box(MO, -3.6, -5.8, -3.0, 6.0, 0.9, 6.0)
    for k in range(3):
        kid(q, (-1.4, 4.0, -3 + k * 3), (0.2 * k, 0, -0.4)).box(RO, -4.0, -0.7, -0.7, 8.0, 1.4, 1.4)
    for name, sx, sz in (("fl", 1, -1), ("fr", -1, -1), ("bl", 1, 1), ("br", -1, 1)):
        lg = root.add(Part("leg_" + name, (sx * 22, 12, sz * 14), (0, 0, sx * -0.35)))                   # a splayed crocodile leg: thigh out, elbow, shin, hand
        for w, d, y, h in ((13.0, 13.5, -4.0, 6.0), (12.0, 12.5, 0.6, 4.6)):
            for a, c in ((1, 0.64), (0.64, 1), (0.84, 0.84)):
                lg.box(HI, -w * a / 2, y, -d * c / 2, w * a, h, d * c)
        for i in range(6):                                                                           # scales over the thigh
            sb(kid(lg, (sx * (3.6 + (i % 2) * 1.6), -3.4 + (i // 2) * 2.8, -3.8 + (i // 2) * 0.8 + (i % 2) * 4.0), (0.1, 0, sx * 0.75)), SCA, sx, -1.6, -0.9, -2.0, 4.0, 1.4, 4.0)
        blob(lg, HI, sx * 1.0, 5.2, sz * 0.8, 4.8)
        A.fang(lg, SP, (sx * 4.6, 4.4, sz * 3.0), 4.2, 1.8, (sz * -0.9, 0, sx * 0.8), up=True)
        shin = kid(lg, (sx * 0.8, 5.4, 0), (0, 0, sx * 0.22))
        for w, y, h in ((9.4, 0, 3.6), (8.2, 2.6, 3.4)):
            for a, c in ((1, 0.66), (0.66, 1), (0.84, 0.84)):
                shin.box(HI, -w * a / 2, y, -w * c / 2, w * a, h, w * c)
        for i in range(2):
            kid(shin, (0, 0.8 + i * 2.2, -4.2), (-0.2, 0, 0)).box(SCA, -2.8, -0.6, -0.8, 5.6, 2.4, 1.4)
        ft = kid(shin, (0, 5.0, -0.6), (0, sx * -0.30, sx * 0.12))
        ft.box(HI, -4.6, -0.2, -3.4, 9.2, 2.1, 7.6)
        ft.box(SCA, -3.4, -0.9, -2.8, 6.8, 1.2, 5.6)
        for c in range(4):                                                                           # four long toes, knuckled, webbed, hooked claws
            t = kid(ft, (-3.6 + c * 2.4, 0.2, -3.0), (0.02, (c - 1.5) * -0.26, 0))
            t.box(HI, -1.1, -0.6, -3.2, 2.2, 2.2, 3.8)
            t.box(SCA, -0.8, -1.1, -2.6, 1.6, 0.8, 2.6)
            t.box(HI, -0.9, -0.2, -5.4, 1.8, 1.8, 2.6)
            A.fang(t, TO, (0, 0.0, -5.0), 3.6, 1.3, (-1.25, 0, 0))
            if c < 3:
                kid(t, (1.1, 0.7, 0), (0, -0.13, 0)).box("hy_frill", 0, -0.2, -3.8, 1.5, 0.5, 4.2)
        A.fang(ft, TO, (sx * -3.0, 0.4, 4.0), 2.6, 1.2, (1.2, 0, 0))
    tl = body.add(Part("tail1", (0, -8, 20)))
    t2 = tl.add(Part("tail2", (0, 1, 15)))
    t3 = t2.add(Part("tail3", (0, 1, 15)))
    for t, w0, w1, h0, h1, l in ((tl, 26, 15, 18, 13, 16.5), (t2, 14, 9, 12, 8.6, 16.5), (t3, 8.4, 4.4, 7.6, 4.0, 16.0)):
        for i in range(3):
            f = i / 2
            w, h = w0 + (w1 - w0) * f, h0 + (h1 - h0) * f
            barrel(t, HI, w, h, l / 3 + 1.6, 0, 0.6 * f, i * l / 3 - (0.6 if i == 0 else 0))
            for s in (1, -1):
                for r in range(2):                                                                    # flank scutes
                    q = kid(t, (s * w * (0.47 - 0.05 * r), -h * 0.24 + r * h * 0.34, i * l / 3 + l / 6), (0.05, s * -0.12, s * (0.7 - 0.5 * r)))
                    sb(q, SCA if (i + r) % 2 else HI, s, -w * 0.08, -0.7, -l * 0.15, w * 0.18, 1.2, l * 0.3)
                sp = kid(t, (s * w * 0.30, -h * 0.42, i * l / 3 + 2), (0, 0, s * 0.45))
                A.fang(sp, SP, (0, 0, 0), h * 0.34, w * 0.09 + 0.3, (-0.8, 0, 0), up=True)
            q = kid(t, (0, -h * 0.47, i * l / 3 + 1.6), (-0.1, 0, 0))
            rock(q, SCA, -w * 0.13, -0.9, -1.2, w * 0.26, 2.0, l * 0.26)
            A.fang(q, SP, (0, -0.4, 0.6), h * 0.52, w * 0.09 + 0.7, (-0.65, 0, 0), up=True)
            t.box(BE, -w * 0.3, h * 0.44 + 0.6 * f, i * l / 3 + 0.4, w * 0.6, 1.0, l / 3 - 0.6)
    for s in (1, -1):                                                                                 # flattened tail blade of bone and skin
        for i in range(4):
            q = kid(t3, (s * 1.4, 0.4, 8.0 + i * 2.2), (0, s * (0.95 - 0.16 * i), 0))
            q.box(SP, -0.5, -0.5, 0, 1.0, 1.0, 5.6 + 0.6 * i)
            q.box(TO, -0.3, -0.3, 5.2 + 0.6 * i, 0.6, 0.6, 1.8)
            sb(q, "hy_frill", -s, 0.2, -0.2, 0.6, 2.4, 0.4, 5.0)
    return root


def hydra_neck():
    """One neck link: black-green scales, a dorsal spine, the yellow belly band. The renderer strings 14 along an
    S-curve and tapers them from the shoulder to the head."""
    root = Part("root")
    n = root.add(Part("seg", (0, 0, 0)))
    for a, c in ((1, 0.62), (0.62, 1), (0.84, 0.84)):
        n.box("hy_neck", -4 * a, -4 * c, 0.2 * a, 8 * a, 8 * c, 9)
    for i in range(2):                                                    # two rings of keeled scales lapping back (toward +z)
        z = 0.2 + i * 4.4
        for k in range(5):
            a = (k - 2) * 0.72 + (0.36 if i else 0)
            if abs(a) > 1.7:
                continue
            q = kid(n, (math.sin(a) * 3.7, -math.cos(a) * 3.7, z), (0, 0, a))
            q = kid(q, rot=(-0.14, 0, 0))
            q.box("hy_scale" if (k + i) % 2 else "hy_hide", -1.5, -0.7, 0, 3.0, 1.3, 4.6)
            q.box("hy_scale", -0.3, -1.1, 0.8, 0.6, 0.7, 3.4)
        q = kid(n, (0, 3.5, z), (0.10, 0, 0))                                # belly plates, two to a link
        q.box("hy_belly", -2.7, -0.2, 0, 5.4, 1.1, 4.2)
        for s in (1, -1):
            kid(q, (s * 2.6, 0, 0), (0, 0, s * -0.7)).box("hy_belly", -0.9, -0.5, 0.2, 1.8, 0.9, 3.8)
    A.fang(n, "hy_spine", (0, -4.0, 2.4), 3.6, 1.5, (-0.7, 0, 0), up=True)
    for s in (1, -1):
        A.fang(n, "hy_spine", (s * 2.6, -3.0, 5.4), 2.0, 0.9, (-0.8, 0, s * 0.6), up=True)
    return root


def hydra_head(elder=False):
    """A long, low snapping head: a heavy brow, a crocodile snout lined with hooked teeth, sickly glowing eyes,
    a fan of bone spikes and skin frills behind the skull. The Elder Head is bigger, crowned with old root
    horns, and has one gold eye."""
    NE, SCA, SP, TO, MU = "hy_neck", "hy_scale", "hy_spine", "hy_tooth", "hy_mouth"
    root = Part("root")
    k = 1.3 if elder else 1.0
    head = root.add(Part("head", (0, 0, 0)))

    def bx(p, m, x, y, z, w, h, d):
        p.box(m, x * k, y * k, z * k, w * k, h * k, d * k)

    for a, c in ((1, 0.66), (0.72, 1), (0.88, 0.86)):                                 # skull, deep at the jaw muscles
        bx(head, NE, -6 * a, -3.1 - 3.6 * c, -9, 12 * a, 7.2 * c, 11)
    for w, h, z, d in ((9.6, 5.6, -12.4, 4.4), (8.4, 4.8, -16, 4.6), (7.8, 4.2, -19.4, 4.4), (8.6, 4.4, -21.6, 3.0)):   # the snout narrows, then flares at the nostrils
        bx(head, NE, -w / 2, -h * 0.94, z, w, h * 0.94, d)
        bx(head, NE, -w * 0.36, -h - 0.5, z + 0.2, w * 0.72, 1.0, d - 0.2)
    for i in range(6):                                                               # scutes down the snout
        q = kid(head, (0, (-5.1 + 0.05 * i) * k, (-20.0 + i * 2.0) * k), (-0.18, 0, 0))
        q.box(SCA if i % 2 else SP, -1.3 * k, -0.9 * k, 0, 2.6 * k, 1.2 * k, 2.4 * k)
        if i % 2 == 0:
            A.fang(q, SP, (0, -0.6 * k, 0.6 * k), 1.7 * k, 0.8 * k, (-0.6, 0, 0), up=True)
        for s in (1, -1):
            q = kid(head, (s * (3.4 - 0.06 * (5 - i)) * k, -3.9 * k, (-19.6 + i * 2.0) * k), (-0.1, 0, s * 0.6))
            q.box(SCA if (i + 1) % 2 else NE, -1.0 * k, -0.5 * k, 0, 2.0 * k, 0.9 * k, 2.2 * k)
    bx(head, "hy_hide", -0.3, -3.4, -21.9, 0.6, 3.0, 0.6)                                # a cleft lip and scaled nose
    for x, y in ((-2.6, -1.6), (2.0, -1.6), (-1.6, -2.7), (1.0, -2.7), (-3.4, -2.8), (2.8, -2.8)):
        bx(head, SCA, x, y, -21.85, 1.1, 0.9, 0.5)
    bx(head, MU, -3.9, -0.7, -20.6, 7.8, 0.9, 16)                                       # palate with ridges
    for i in range(6):
        bx(head, "hy_stump", -2.6, 0.0, -18.6 + i * 2.2, 5.2, 0.5, 0.7)
    for s in (1, -1):
        bl = kid(head, (s * 2.4 * k, -4.6 * k, -20.6 * k), (0.2, s * -0.2, 0))              # raised nostrils
        bl.box(SCA, -1.2 * k, -0.9 * k, -0.9 * k, 2.4 * k, 1.6 * k, 2.4 * k)
        bl.box("hy_socket", -0.6 * k, -0.6 * k, -1.1 * k, 1.2 * k, 0.8 * k, 0.5 * k)
        for i in range(9):                                                             # upper teeth, long and short, out over the lip
            z = -20.4 + i * 1.75
            l = (2.4, 1.6, 3.2, 1.8, 2.6, 1.5, 2.2, 1.4, 1.6)[i]
            x = 4.3 if i < 2 else 3.95 + 0.07 * i
            A.fang(head, TO, (s * x * k, -0.6 * k, z * k), l * k, 0.95 * k, (0.12, 0, s * -0.14))
        lip = kid(head, (s * 4.35 * k, -0.9 * k, -13.4 * k), (0, s * 0.03, s * 0.1))
        lip.box("hy_hide", -0.5 * k, -0.6 * k, -7.8 * k, 1.0 * k, 1.1 * k, 15.0 * k)
        A.fang(head, TO, (s * 1.3 * k, -0.4 * k, -21.3 * k), 3.0 * k, 0.9 * k, (0.1, 0, 0))    # front fangs
        A.eye(head, s, (4.3 * k, -4.9 * k, -10.4 * k), 2.6 * k, 1.7 * k, ("hy_socket", "hy_gold" if elder and s > 0 else "hy_eyeglow"),
              yaw=0.62, tilt=0.30, brow=SP, slit="hy_socket", deep=1.2 * k)
        for i in range(3):                                                             # knobbed ridge from brow to the back of the skull
            A.fang(head, SP, (s * (4.6 + 0.3 * i) * k, (-6.2 + 0.2 * i) * k, (-8.4 + i * 3.0) * k), (2.6 + 0.4 * i) * k, 1.4 * k, (-0.9, 0, s * 0.35), up=True)
        q = kid(head, (s * 5.7 * k, -2.0 * k, -5.6 * k), (0, s * -0.1, 0))                  # bulging jaw muscle under scales
        blob(q, NE, 0, 0.4 * k, 0.6 * k, 2.6 * k)
        for i in range(4):
            sb(kid(q, (s * 1.6 * k, (-1.8 + (i % 2) * 2.0) * k, (-1.4 + (i // 2) * 2.4) * k), (0.1, 0, s * 0.2)), SCA, s, -0.3 * k, 0, -1.0 * k, 0.9 * k, 2.2 * k, 2.4 * k)
        for i in range(4):                                                             # scales over the crown
            kid(head, (s * (1.6 + 2.2 * (i % 2)) * k, -6.6 * k, (-7.6 + 3.4 * (i // 2)) * k), (-0.12, 0, s * 0.12 * (i % 2))).box(SCA if i % 2 else "hy_hide", -1.3 * k, -0.7 * k, 0, 2.6 * k, 1.2 * k, 3.8 * k)
    if elder:
        for s in (1, -1):
            hn = head.add(Part("horn_" + ("l" if s > 0 else "r"), (s * 4.5 * k, -6.5 * k, -3 * k), (-0.9, 0, s * 0.4)))   # crowned with old root horns, forked
            blob(hn, "hy_root", 0, 0, 0, 2.3)
            for w, y, l in ((2.9, -5.2, 5.6), (2.4, -10.0, 5.2)):
                drum(hn, "hy_root", w / 2, y, l)
            for i, (y, r1, r2) in enumerate(((-3.6, 0.7, 0.9), (-6.8, -0.4, 0.8), (-8.8, 0.5, -0.7))):
                b = kid(hn, (0, y, 0), (r1, 0, s * r2))
                b.box("hy_root", -0.55, -4.0, -0.55, 1.1, 4.2, 1.1)
                kid(b, (0, -3.8, 0), (-0.4, 0, s * 0.4)).box("hy_root", -0.35, -2.8, -0.35, 0.7, 3.0, 0.7)
            lock(hn, "hy_moss", (0, -5.0, 1.0), (0.9, 0, 0), 1.8, 5.2, 0.7)
            lock(hn, "hy_moss", (s * 0.8, -8.0, 0.4), (0.9, 0, s * -0.2), 1.4, 6.0, 0.6)
            h2 = hn.add(Part("tip" + ("" if s > 0 else "_r"), (0, -10, 0), (0.7, 0, 0)))
            drum(h2, "hy_root", 0.95, -4.4, 4.8)
            h2.box("hy_root", -0.6, -7.4, -0.6, 1.2, 3.4, 1.2)
            h2.box("hy_moss", -1.1, -3, -1.1, 2.2, 1, 2.2)
            kid(h2, (0, -3.6, 0), (-0.8, 0, s * 0.5)).box("hy_root", -0.4, -3.2, -0.4, 0.8, 3.4, 0.8)
        for i in range(1, 4):                                                          # a scar across the blind brow
            kid(head, ((-2.6 - 0.9 * i) * k, (-6.8 + 0.9 * i) * k, (-11.4 + 0.3 * i) * k), (0, 0, 0.7)).box("hy_stump", -0.3 * k, -0.9 * k, -0.3 * k, 0.6 * k, 1.8 * k, 0.6 * k)
    for j in range(5):                                                                # spike fan behind the skull
        ang = (j - 2) * 0.42
        ln = (8.6 - abs(j - 2) * 1.2) * k
        sp = head.add(Part(f"crest{j}", (math.sin(ang) * 5 * k, (-3 - 3 * math.cos(ang)) * k, 0.4 * k), (-0.95, 0, ang)))
        A.fang(sp, SP, (0, 0, 0), ln, 1.7 * k, (0, 0, 0), up=True)
        A.fang(sp, TO, (0, -ln * 0.85, 0), ln * 0.35, 0.7 * k, (0.15, 0, 0), up=True)
        if j < 4:
            kid(sp, (0.6 * k, -0.4 * k, 0.2 * k), (0, 0, 0.2)).box("hy_frill", 0, -ln * 0.62, -0.2 * k, 2.4 * k, ln * 0.6, 0.4 * k)
    for s in (1, -1):                                                                # skin frills on bone rays
        fr = head.add(Part("frill_" + ("l" if s > 0 else "r"), (s * 5.6 * k, -2.4 * k, -1 * k), (0, s * 0.5, 0)))
        for i in range(4):
            q = kid(fr, (0, (-2.6 + i * 1.7) * k, 0), (0.45 - 0.32 * i, 0, 0))
            l = (7.4 - 0.7 * abs(i - 1)) * k
            q.box(SP, -0.35 * k, -0.35 * k, 0, 0.7 * k, 0.7 * k, l)
            q.box("hy_frill", -0.18 * k, 0, 0.4 * k, 0.36 * k, 1.9 * k, l * 0.82)
    jaw = head.add(Part("jaw", (0, 1, -6 * k)))
    for w, z, d in ((8.6, -5.4, 7.4), (7.6, -9.6, 4.8), (6.8, -13.0, 4.0), (7.4, -14.8, 2.4)):
        bx(jaw, NE, -w / 2, 0.2, z, w, 2.6, d)
        bx(jaw, "hy_hide", -w * 0.4, 2.2, z + 0.3, w * 0.8, 1.2, d - 0.3)
    bx(jaw, MU, -3.2, -0.2, -13.6, 6.4, 0.7, 13)
    tg = kid(jaw, (0, -0.3 * k, -3.0 * k), (-0.06, 0, 0))                                 # a forked tongue
    bx(tg, "hy_stump", -1.4, -0.4, -5.4, 2.8, 0.9, 6.0)
    for s in (1, -1):
        t = kid(tg, (s * 0.5 * k, 0, -5.0 * k), (0.12, s * -0.14, 0))
        bx(t, "hy_stump", -0.45, -0.3, -4.4, 0.9, 0.6, 4.6)
        for i in range(8):
            z = -14.0 + i * 1.7
            l = (3.0, 1.4, 2.2, 1.6, 2.4, 1.3, 1.8, 1.2)[i]
            A.fang(jaw, TO, (s * (3.3 + 0.07 * i) * k, 0.5 * k, z * k), l * k, 0.9 * k, (0.1, 0, s * 0.12), up=True)
        for i in range(3):                                                             # barbels and weed under the chin
            lock(jaw, "hy_moss" if i % 2 else "hy_frill", (s * (1.0 + 0.7 * i) * k, 3.0 * k, (-11.6 + 3.2 * i) * k), (0.35, 0, s * -0.1), 0.9 * k, (4.6 - 0.6 * i) * k, 0.4 * k)
    for i in range(6):                                                                # throat plates
        q = kid(jaw, (0, 3.0 * k, (-12.6 + i * 2.2) * k), (0.10, 0, 0))
        bx(q, "hy_belly", -2.7 + 0.1 * i, -0.2, 0, 5.4 - 0.2 * i, 0.9, 2.1)
    return root


def hydra_stump():
    """A severed neck end. 'raw' shows while it can regrow; 'burnt' (charred, a last ember) once cauterised;
    'bud' swells out of the raw end while it regrows."""
    root = Part("root")
    s = root.add(Part("seg", (0, 0, 0)))
    for a, c in ((1, 0.62), (0.62, 1), (0.84, 0.84)):
        s.box("hy_neck", -4 * a, -4 * c, 0, 8 * a, 8 * c, 4.2)
    for i in range(9):                                                                # torn scales standing round the cut
        a = i * 2 * math.pi / 9
        q = kid(s, (math.sin(a) * 3.8, -math.cos(a) * 3.8, 1.0), (0, 0, a))
        kid(q, rot=(0.12 + 0.12 * (i % 3), 0, 0)).box("hy_scale" if i % 2 else "hy_hide", -1.4, -0.6, 0, 2.8, 1.2, 3.6 + 0.7 * (i % 3))
    A.fang(s, "hy_spine", (0, -4.2, 1.2), 3.4, 1.5, (-0.7, 0, 0), up=True)
    raw = s.add(Part("raw", (0, 0, 4)))
    for r, z, d in ((3.5, -0.4, 1.2), (2.7, 0.4, 1.0)):
        for a, c in ((1, 0.6), (0.6, 1), (0.8, 0.8)):
            raw.box("hy_stump", -r * a, -r * c, z, 2 * r * a, 2 * r * c, d)
    for i in range(5):                                                                # vertebra and sinews showing in the cut
        a = i * 1.257
        kid(raw, (math.sin(a) * 2.2, -math.cos(a) * 2.2, 1.0), (0.3 * math.cos(a), 0.3 * math.sin(a), 0)).box("hy_mouth", -0.4, -0.4, 0, 0.8, 0.8, 1.6 + 0.5 * (i % 2))
    raw.box("hy_tooth", -1.0, -1.0, 1.2, 2, 2, 1.0)
    raw.box("hy_tooth", -0.4, -2.0, 1.2, 0.8, 4, 0.7)
    raw.box("hy_mouth", -0.4, -0.4, 2.0, 0.8, 0.8, 0.4)
    burnt = s.add(Part("burnt", (0, 0, 4)))
    for r, z, d in ((4.1, -0.6, 1.6), (3.2, 0.6, 1.2)):
        for a, c in ((1, 0.6), (0.6, 1), (0.8, 0.8)):
            burnt.box("hy_char", -r * a, -r * c, z, 2 * r * a, 2 * r * c, d)
    A.rubble(burnt, ("hy_char",), (-3.2, -3.2, 0.4, 6.4, 6.4, 1.4), 8, 3, (1.0, 2.0), 0.8, ("n", "s"))
    for i, (x, y, l, rz) in enumerate(((0.4, -0.6, 3.4, 0.5), (-1.2, 1.0, 2.4, -0.7), (1.6, 1.2, 1.8, 1.2))):
        kid(burnt, (x, y, 1.7), (0, 0, rz)).box("hy_ember", -0.3, -l / 2, -0.2, 0.6, l, 0.5)
    bud = s.add(Part("bud", (0, 0, 5)))                                                    # a small blind head pushing out, still slick
    blob(bud, "hy_neck", 0, 0, 2.4, 3.3)
    for r, z, d in ((2.6, 3.6, 2.4), (2.0, 5.4, 1.8)):
        bud.box("hy_neck", -r, -r * 0.7, z, 2 * r, r * 1.4, d)
    bud.box("hy_mouth", -1.7, 0.2, 5.6, 3.4, 0.5, 1.8)
    for sg in (1, -1):
        q = kid(bud, (sg * 2.4, -1.4, 4.6), (0, sg * 0.6, 0))
        q.box("hy_socket", -0.9, -0.7, -0.2, 1.8, 1.4, 0.6)
        q.box("hy_eyeglow", -0.55, -0.4, 0.2, 1.1, 0.8, 0.5)
        for i in range(3):
            A.fang(bud, "hy_tooth", (sg * (0.4 + 0.55 * i), 0.4, 7.0 - 0.2 * i), 1.0, 0.4)
        A.fang(bud, "hy_spine", (sg * 1.4, -2.4, 2.4), 1.8, 0.8, (-0.6, 0, sg * 0.4), up=True)
    return root


# id, builder, texture size, preview scale, preview centre y
GIANTS = [
    ("hollowcry_head", hollowcry_head, (128, 128), 7, 12),
    ("hollowcry_link", hollowcry_link, (128, 64), 7, 12),
    ("hollowcry_tail", hollowcry_tail, (128, 64), 7, 12),
    ("moorback", moorback, (1024, 512), 1.3, 0),
    ("hydra_body", hydra_body, (256, 256), 2.8, 6),
    ("hydra_neck", hydra_neck, (64, 32), 12, 0),
    ("hydra_head", lambda: hydra_head(False), (128, 64), 6, -4),
    ("hydra_elder_head", lambda: hydra_head(True), (128, 128), 5, -6),
    ("hydra_stump", hydra_stump, (64, 32), 12, 0),
]


def paths(root):
    return wave.paths(root)


def write_java(entries):
    methods, names = [], []
    for mid, root, tw, th in entries:
        body = java_layer(root, tw, th, indent="        ", name=mid)
        methods.append(f"    public static LayerDefinition {mid}() {{\n{body}\n    }}\n")
    src = f"""package com.projectzero.client.sea;

import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;

/**
 * GENERATED by tools/mobs/sea_giants.py: do not edit by hand; change the builders there and re-run it.
 * Body pieces for the Hollowcry, the Moorback and Vashra, the Mire Hydra (DESIGN-DOCUMENT §33b, §33d).
 */
public final class SeaGiantLayers {{
    private SeaGiantLayers() {{}}

{chr(10).join(methods)}}}
"""
    JAVA.parent.mkdir(parents=True, exist_ok=True)
    JAVA.write_text(src, encoding="utf-8")


def main():
    preview = None
    if "--preview" in sys.argv:
        preview = Path(sys.argv[sys.argv.index("--preview") + 1])
        preview.mkdir(parents=True, exist_ok=True)
    TEX.mkdir(parents=True, exist_ok=True)
    entries = []
    for i, (mid, build, (tw, th), scale, cy) in enumerate(GIANTS):
        root = build()
        while True:
            try:
                used = pack(root, tw, th)
                break
            except SystemExit:
                tw, th = (tw * 2, th) if tw <= th else (tw, th * 2)
        entries.append((mid, root, tw, th))
        tex, glow = wave.paint(root, tw, th, 4400 + i)
        tex.save(TEX / f"{mid}.png")
        glow.save(TEX / f"{mid}_glow.png")
        print(f"{mid}: {tw}x{th}, uv rows {used}/{th}")
        if preview:
            for name, view in (("front", (35, 15)), ("side", (90, 5))):
                render(root, tex, {}, view=view, size=(500, 500), scale=scale,
                       center=np.array([0, cy, 0], float)).save(preview / f"{mid}_{name}.png")
    write_java(entries)


if __name__ == "__main__":
    main()
