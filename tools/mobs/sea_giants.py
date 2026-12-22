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

def hollowcry_head():
    """Head of the Hollowcry: a bone-plated skull with four hooked jaw-arms that close into a cage."""
    root = Part("root")
    head = root.add(Part("head", (0, 12, 0)))
    head.box("hc_flesh", -10, -9, -9, 20, 18, 18)
    head.box("hc_plate", -10.6, -10.4, -10, 21.2, 6, 16)              # crown plate
    head.box("hc_plate", -8, -11.6, -5, 16, 1.4, 10)
    head.box("hc_belly", -9, 8.5, -8, 18, 1.2, 16)
    head.box("hc_throat", -6, -5, -9.4, 12, 10, 1)                    # the throat between the jaws
    for row in range(2):                                              # two rows of small eyes
        for k in range(3):
            for s in (1, -1):
                head.box("hc_eye", s * (10.1) - (0.2 if s > 0 else 0.8), -6 + row * 2.4, -7 + k * 2.6,
                         1.0, 1.0, 1.0)
    for name, sx, sy in (("jaw_ul", 1, -1), ("jaw_ur", -1, -1), ("jaw_ll", 1, 1), ("jaw_lr", -1, 1)):
        j = head.add(Part(name, (sx * 7, sy * 6, -9), (0, 0, 0)))
        j.box("hc_plate", -1.6, -1.6, -9, 3.2, 3.2, 9)
        hk = j.add(Part(name + "_hook", (0, 0, -9), (0, 0, 0)))
        hk.box("hc_hook", -1.2, -1.2, -5, 2.4, 2.4, 5)
        hk.box("hc_hook", -0.8 - sx * 1.2, -0.8 - sy * 1.2, -6.2, 1.6, 1.6, 1.6)   # hooked tip curls in
    for side, s in (("l", 1), ("r", -1)):
        fr = head.add(Part("frill_" + side, (s * 10, -2, 3), (0, 0, s * -0.3)))
        for k in range(4):
            fr.box("hc_frill", 0 if s > 0 else -6 + k, -4 + k * 2.2, 0, 6 - k, 1.4, 6, s < 0)
    return root


def hollowcry_link():
    """One body link: a dark red segment under a ridged bone saddle plate, short side fins."""
    root = Part("root")
    seg = root.add(Part("seg", (0, 12, 0)))
    seg.box("hc_flesh", -9, -8, -17, 18, 16, 34)                      # 34 px = 4.25 blocks: links meet
    seg.box("hc_plate", -9.6, -9.4, -15, 19.2, 6, 30)
    seg.box("hc_plate", -1.5, -11.6, -12, 3, 2.2, 24)                 # ridge
    seg.box("hc_belly", -8, 7.5, -16, 16, 1.2, 32)
    for side, s in (("l", 1), ("r", -1)):
        f = seg.add(Part("fin_" + side, (s * 9, 2, 0), (0, 0, s * 0.4)))
        f.box("hc_frill", 0 if s > 0 else -6, -0.4, -5, 6, 0.8, 9, s < 0)
    return root


def hollowcry_tail():
    """Tail: tapering links ending in a split bone fluke."""
    root = Part("root")
    seg = root.add(Part("seg", (0, 12, 0)))
    seg.box("hc_flesh", -6, -6, -14, 12, 11, 26)
    seg.box("hc_plate", -6.5, -7.2, -12, 13, 3, 22)
    t2 = seg.add(Part("tip", (0, 0, 12)))
    t2.box("hc_flesh", -3.5, -3.5, 0, 7, 7, 14)
    t2.box("hc_plate", -13, -0.6, 9, 26, 1.2, 8)
    t2.box("hc_hook", -14, -0.8, 13, 3, 1.6, 6)
    t2.box("hc_hook", 11, -0.8, 13, 3, 1.6, 6, True)
    return root


# ================================================================= MOORBACK (drawn at x5)

def moorback():
    """A broad, flat whale (40 long) with a back of coral, stone and a little sand isle: two or three small
    trees and a wrecked rowboat on it. Its flanks are crusted with barnacles. Drawn x5: 1 px = 5/16 block,
    so 128 px long = 40 blocks; the sand top sits at 28.8 px = 9 blocks, level with the 14-block square
    collider the player stands on, and the isle (48 px = 15 blocks) covers that square at any heading."""
    root = Part("root")
    body = root.add(Part("body", (0, 24, 0)))
    body.box("mb_hide", -22, -22, -56, 44, 22, 112)                   # the long low body
    body.box("mb_belly", -20, -1, -54, 40, 1.2, 108)
    body.box("mb_hide", -18, -26, -44, 36, 4, 88)                     # back rise
    for z in (-46, -30, -12, 6, 22, 38):                              # barnacle crust on the flanks
        for s in (1, -1):
            body.box("mb_barnacle", s * 22 - (0 if s > 0 else 1.6), -16 + (z % 7), z, 1.6, 5, 7)
    for z in range(-50, 52, 10):                                      # flank lights (dark zones)
        for s in (1, -1):
            body.box("mb_light", s * 22 - (0 if s > 0 else 0.4), -8, z, 0.4, 1.6, 1.6)
    isle = body.add(Part("isle", (0, -26, 0)))
    isle.box("mb_stone", -24, -2, -24, 48, 2.4, 48)
    isle.box("mb_sand", -22, -2.8, -22, 44, 1, 44)
    isle.box("mb_sand", -10, -3.6, -9, 18, 1, 16)
    rng = random.Random(33)
    for k in range(14):                                               # coral clumps round the rim
        a = k * 2 * math.pi / 14 + 0.2
        mat = ("mb_coral_r", "mb_coral_y", "mb_coral_b")[k % 3]
        h = 2 + rng.random() * 3
        isle.box(mat, math.cos(a) * 19 - 1.5, -2.8 - h, math.sin(a) * 19 - 1.5, 3, h, 3)
    for i, (x, z, h) in enumerate(((-6, -4, 14), (8, 6, 11), (-10, 10, 9))):
        tr = isle.add(Part(f"tree{i + 1}", (x, -3.6, z), (0, 0, (i - 1) * 0.1)))
        tr.box("mb_trunk", -0.8, -h, -0.8, 1.6, h, 1.6)
        tr.box("mb_leaf", -4, -h - 3.5, -4, 8, 3.6, 8)
        tr.box("mb_leaf", -2.6, -h - 5.5, -2.6, 5.2, 2, 5.2)
    wreck = isle.add(Part("wreck", (7, -3.6, -9), (0.15, 0.5, 0.25)))
    wreck.box("mb_plank", -2.4, -1.2, -5, 4.8, 1.2, 10)
    wreck.box("mb_plank", -2.4, -2.6, -5, 0.6, 1.4, 10)
    wreck.box("mb_plank", 1.8, -2.6, -2, 0.6, 1.4, 6)
    head = body.add(Part("head", (0, -11, -56)))
    head.box("mb_hide", -20, -11, -16, 40, 21, 16)
    head.box("mb_belly", -19, 9, -15, 38, 1.2, 14)
    for s in (1, -1):
        head.box("mb_eye", s * 20 - (0 if s > 0 else 0.4), -2, -11, 0.4, 2.4, 2.4)
    jaw = head.add(Part("jaw", (0, 8, -2)))
    jaw.box("mb_belly", -18, 0, -13, 36, 3, 13)
    for side, s in (("l", 1), ("r", -1)):
        fl = body.add(Part("wing_" + side, (s * 22, -5, -30), (0, 0, s * 0.35)))
        fl.box("mb_hide", 0 if s > 0 else -22, -1.5, -7, 22, 3, 14, s < 0)
        fl.box("mb_barnacle", (6 if s > 0 else -10), -2.2, -3, 4, 1, 4)
    tl = body.add(Part("tail1", (0, -11, 56)))
    tl.box("mb_hide", -13, -8, 0, 26, 15, 20)
    t2 = tl.add(Part("tail2", (0, 0, 19)))
    t2.box("mb_hide", -8, -5, 0, 16, 10, 16)
    fluke = t2.add(Part("tail3", (0, 0, 15)))
    fluke.box("mb_hide", -26, -1.5, 0, 52, 3, 13)
    return root


# ================================================================= VASHRA, THE MIRE HYDRA (body x3, heads and necks x2)

def hydra_body():
    """A hunched, crocodile-heavy swamp reptile (Claude 2026-12-22, after Jaime found the first one a flat dirt box):
    black-green scaled hide over a deep chest, a shoulder hump the necks burst from, a row of bone spines down
    the back, splayed clawed legs and a long spiked tail. Drowned roots and one temple stone still cling to it."""
    root = Part("root")
    body = root.add(Part("body", (0, 22, 0)))
    body.box("hy_hide", -24, -16, -20, 48, 15, 40)                    # deep chest and belly (9 blocks at x3)
    body.box("hy_hide", -20, -24, -17, 40, 8, 34)                     # back
    body.box("hy_hide", -13, -29, -12, 26, 5, 24)                     # spine ridge
    body.box("hy_belly", -21, -1.4, -17, 42, 1.4, 34)                 # belly plates
    for k in range(5):
        body.box("hy_belly", -22.4, -12 + k * 2.2, -18, 0.6, 1.2, 36)  # flank bands
        body.box("hy_belly", 21.8, -12 + k * 2.2, -18, 0.6, 1.2, 36)
    hump = body.add(Part("hump", (0, -18, -18)))                      # where the necks burst out
    hump.box("hy_hide", -19, -14, -10, 38, 18, 12)
    hump.box("hy_hide", -15, -19, -12, 30, 7, 10)
    for k in range(5):                                                # chest plates down the front of the hump
        hump.box("hy_belly", -15 + k, -12 + k * 3.2, -10.6, 30 - 2 * k, 1.4, 0.6)
    for k in range(9):                                                # neck roots, a ring of torn-scale collars
        x = -14 + k * 3.5
        hump.box("hy_spine", x - 1.2, -21, -12.5, 2.4, 3, 2.4)
    rng = random.Random(7)
    for k, z in enumerate(range(-10, 16, 4)):                         # bone spines down the back, tilted back
        sp = body.add(Part(f"spine{k}", (0, -29, z), (0.45, 0, 0)))
        h = 9 - abs(k - 2) * 1.1
        sp.box("hy_spine", -1.2, -h, -1.5, 2.4, h, 3)
        sp.box("hy_tooth", -0.7, -h - 2, -0.8, 1.4, 2, 1.6)
    for s in (1, -1):                                                 # side spine rows
        for k, z in enumerate(range(-12, 14, 5)):
            sp = body.add(Part(f"spine_{'l' if s > 0 else 'r'}{k}", (s * 19, -24, z), (0.3, 0, s * -0.6)))
            sp.box("hy_spine", -1, -5, -1, 2, 5, 2)
    for k in range(5):                                                # moss and drowned roots trailing off the flanks
        x, z = rng.uniform(-18, 14), rng.uniform(-14, 12)
        body.box("hy_moss", x, -24.6, z, rng.uniform(4, 8), 0.8, rng.uniform(3, 6))
    for k in range(6):
        s = 1 if k % 2 else -1
        body.box("hy_root", s * 24 - (0 if s > 0 else 1.6), -10 + rng.uniform(-3, 3), -14 + k * 5.5, 1.6, 9, 1.6)
    body.box("hy_stone", -26, -14, 4, 6, 7, 8)                       # a temple stone it grew round
    for name, sx, sz in (("fl", 1, -1), ("fr", -1, -1), ("bl", 1, 1), ("br", -1, 1)):
        lg = root.add(Part("leg_" + name, (sx * 22, 12, sz * 14), (0, 0, sx * -0.35)))
        lg.box("hy_hide", -6, -2, -6, 12, 10, 12)                     # thick upper leg, splayed out
        lg.box("hy_hide", -5, 7, -5, 10, 5, 10)
        for c in range(3):                                            # three hooked claws
            lg.box("hy_tooth", -4 + c * 3.2, 10, -7.5, 1.6, 2, 3)
    tl = body.add(Part("tail1", (0, -8, 20)))
    tl.box("hy_hide", -9, -7, 0, 18, 14, 16)
    tl.box("hy_spine", -1, -11, 3, 2, 4, 3)
    tl.box("hy_spine", -1, -10, 10, 2, 3, 3)
    t2 = tl.add(Part("tail2", (0, 1, 15)))
    t2.box("hy_hide", -6, -5, 0, 12, 10, 16)
    t2.box("hy_spine", -1, -8, 4, 2, 3, 3)
    t2.box("hy_spine", -1, -7, 11, 2, 2.5, 3)
    t3 = t2.add(Part("tail3", (0, 1, 15)))
    t3.box("hy_hide", -3.5, -3, 0, 7, 6, 16)
    t3.box("hy_spine", -0.8, -5, 5, 1.6, 2, 2.4)
    t3.box("hy_spine", -4.5, -1, 12, 9, 1.2, 4)                       # flattened tail blade
    return root


def hydra_neck():
    """One neck link: black-green scales, a dorsal spine, the yellow belly band. The renderer strings 14 along an
    S-curve and tapers them from the shoulder to the head."""
    root = Part("root")
    n = root.add(Part("seg", (0, 0, 0)))
    n.box("hy_neck", -4, -4, 0, 8, 8, 9)
    n.box("hy_belly", -3, 3.6, 0.5, 6, 0.8, 8)
    n.box("hy_spine", -0.8, -6, 2, 1.6, 2.2, 3)
    return root


def hydra_head(elder=False):
    """A long, low snapping head: a heavy brow, a crocodile snout lined with hooked teeth, sickly glowing eyes,
    a fan of bone spikes and skin frills behind the skull. The Elder Head is bigger, crowned with old root
    horns, and has one gold eye."""
    root = Part("root")
    k = 1.3 if elder else 1.0
    head = root.add(Part("head", (0, 0, 0)))
    head.box("hy_neck", -6 * k, -6.5 * k, -9 * k, 12 * k, 7 * k, 11 * k)          # skull
    head.box("hy_neck", -4.5 * k, -5 * k, -21 * k, 9 * k, 5 * k, 12.5 * k)        # snout
    head.box("hy_spine", -6.6 * k, -7.6 * k, -11 * k, 4 * k, 2, 6 * k)            # brow ridges
    head.box("hy_spine", 2.6 * k, -7.6 * k, -11 * k, 4 * k, 2, 6 * k)
    head.box("hy_spine", -1 * k, -6.2 * k, -20 * k, 2 * k, 1.4, 9 * k)            # snout ridge
    head.box("hy_mouth", -4 * k, -0.2, -20.4 * k, 8 * k, 0.8, 11 * k)
    for i in range(7):                                                            # upper teeth, both sides
        z = -20 * k + i * 1.7 * k
        head.box("hy_tooth", -4.6 * k, -0.2, z, 0.9, 2.2, 0.9)
        head.box("hy_tooth", 3.7 * k, -0.2, z, 0.9, 2.2, 0.9)
    head.box("hy_tooth", -1.8 * k, -0.2, -21.2 * k, 0.9, 2.6, 0.9)               # front fangs
    head.box("hy_tooth", 0.9 * k, -0.2, -21.2 * k, 0.9, 2.6, 0.9)
    if elder:
        head.box("hy_gold", 5.4 * k, -5.6 * k, -11.6 * k, 1.4, 1.8, 2.4)
        head.box("hy_eyeglow", -5.4 * k - 1.4, -5.6 * k, -11.6 * k, 1.4, 1.8, 2.4)
        for s in (1, -1):
            hn = head.add(Part("horn_" + ("l" if s > 0 else "r"), (s * 4.5 * k, -6.5 * k, -3 * k), (0.9, 0, s * 0.4)))
            hn.box("hy_root", -1.4, -10, -1.4, 2.8, 10, 2.8)
            h2 = hn.add(Part("tip", (0, -10, 0), (0.7, 0, 0)))
            h2.box("hy_root", -1, -7, -1, 2, 7, 2)
            h2.box("hy_moss", -1.2, -3, -1.2, 2.4, 1, 2.4)
    else:
        for s in (1, -1):
            head.box("hy_eyeglow", s * 5.4 * k - (0 if s > 0 else 1.2), -5.4, -11.4, 1.2, 1.6, 2.2)
    for j in range(5):                                                            # spike fan behind the skull
        ang = (j - 2) * 0.42
        sp = head.add(Part(f"crest{j}", (math.sin(ang) * 5 * k, -6 * k, 1.2 * k), (1.15, 0, -ang)))
        sp.box("hy_spine", -0.8, -7 * k + abs(j - 2) * 1.3, -0.8, 1.6, 7 * k - abs(j - 2) * 1.3, 1.6)
    for s in (1, -1):                                                             # skin frills
        fr = head.add(Part("frill_" + ("l" if s > 0 else "r"), (s * 6 * k, -3 * k, -1 * k), (0, s * 0.5, 0)))
        fr.box("hy_frill", -0.5, -4 * k, 0, 1, 7 * k, 6 * k)
    jaw = head.add(Part("jaw", (0, 1, -6 * k)))
    jaw.box("hy_neck", -4.2 * k, 0, -14.5 * k, 8.4 * k, 2.8 * k, 14.5 * k)
    jaw.box("hy_belly", -3.6 * k, 2.6 * k, -13 * k, 7.2 * k, 0.6, 12 * k)
    for i in range(7):
        z = -14 * k + i * 1.7 * k
        jaw.box("hy_tooth", -4 * k, -1.8, z, 0.8, 1.8, 0.8)
        jaw.box("hy_tooth", 3.2 * k, -1.8, z, 0.8, 1.8, 0.8)
    return root


def hydra_stump():
    """A severed neck end. 'raw' shows while it can regrow; 'burnt' (charred, a last ember) once cauterised;
    'bud' swells out of the raw end while it regrows."""
    root = Part("root")
    s = root.add(Part("seg", (0, 0, 0)))
    s.box("hy_neck", -4, -4, 0, 8, 8, 4)
    s.box("hy_spine", -0.8, -6, 0.5, 1.6, 2.2, 3)
    raw = s.add(Part("raw", (0, 0, 4)))
    raw.box("hy_stump", -3.6, -3.6, 0, 7.2, 7.2, 1.2)
    raw.box("hy_stump", -2, -2, 1, 4, 4, 1)
    raw.box("hy_tooth", -1, -1, 1.6, 2, 2, 0.6)                    # bone showing in the cut
    burnt = s.add(Part("burnt", (0, 0, 4)))
    burnt.box("hy_char", -4.2, -4.2, 0, 8.4, 8.4, 1.6)
    burnt.box("hy_ember", -1, -1.2, 1.5, 2, 1.4, 0.4)
    bud = s.add(Part("bud", (0, 0, 5)))
    bud.box("hy_neck", -3, -3, 0, 6, 6, 6)
    bud.box("hy_eyeglow", 2.6, -2, 3.5, 0.8, 1, 1)
    bud.box("hy_eyeglow", -3.4, -2, 3.5, 0.8, 1, 1)
    bud.box("hy_tooth", -1.5, 1.6, 5.6, 3, 0.8, 0.6)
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
        body = java_layer(root, tw, th, indent="        ")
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
