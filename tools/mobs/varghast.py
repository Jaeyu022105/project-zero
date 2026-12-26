"""Varghast, the Unchained Wolf: the Bloodmoon Steppe world boss (DESIGN-DOCUMENT.md §22c, §17d).

Run from the repo root:  python tools/mobs/varghast.py [--preview DIR]

Writes the createBodyLayer() body into client/mob/VarghastModel.java (between the GENERATED markers),
textures/entity/varghast.png and textures/entity/varghast_glow.png (lit parts only, RenderType.eyes),
and textures/entity/varghast_chain.png (the giant chain links drawn by VarghastRenderer).

Our own design (AGENTS.md §3): a colossal wolf corrupted by an old dungeon break. Black-red fur with a
blood-red ruff, thornwood spikes growing out through its back and flanks with glowing red tips, red rift
veins under the fur, iron cuffs still locked on its forelegs and an iron collar. The left eye burns
moon-white; the right is a healed scar. Long legs and a deep chest, a heavy tail.
Drawn at 5.5x in VarghastRenderer: about 10 blocks at the shoulder, ~20 blocks nose to tail.
"""
from __future__ import annotations

import math
import sys
from pathlib import Path

import numpy as np
from PIL import Image

sys.path.insert(0, str(Path(__file__).parent))
import beasts  # noqa: E402  (reuses the beast painter)
import anatomy as A  # noqa: E402
from mobmodel import Part, pack, java_layer, render  # noqa: E402

ROOT = Path(__file__).resolve().parents[2]
JAVA = ROOT / "src/main/java/com/projectzero/client/mob/VarghastModel.java"
TEX_DIR = ROOT / "src/main/resources/assets/projectzero/textures/entity"

beasts.MATS.update({
    "vg_fur": ((50, 34, 36), (98, 66, 62), (22, 13, 16), "pelt", False),
    "vg_fur_dark": ((32, 21, 24), (62, 42, 42), (14, 9, 12), "pelt", False),
    "vg_fur_red": ((108, 26, 28), (166, 56, 46), (56, 12, 17), "pelt", False),
    "vg_belly": ((66, 44, 43), (102, 70, 65), (36, 23, 25), "pelt", False),
    "vg_thorn": ((46, 32, 26), (72, 52, 38), (24, 16, 12), "grain", False),
    "vg_thorn_tip": ((206, 42, 40), (255, 128, 104), (128, 18, 22), "rift", True),
    "vg_vein": ((196, 34, 38), (255, 110, 96), (120, 14, 20), "rift", True),
    "vg_iron": ((76, 76, 82), (112, 112, 120), (42, 42, 48), "plate", False),
    "vg_rust": ((112, 62, 40), (146, 88, 56), (70, 36, 22), "plate", False),
    "vg_bone": ((218, 208, 184), (240, 234, 216), (150, 140, 118), "smooth", False),
    "vg_claw": ((58, 50, 48), (104, 94, 88), (30, 25, 25), "smooth", False),
    "vg_eye": ((226, 234, 255), (255, 255, 255), (168, 178, 210), "eye", True),
    "vg_ember": ((255, 74, 44), (255, 156, 96), (150, 24, 20), "eye", True),
    "vg_socket": ((14, 8, 10), (24, 14, 16), (8, 5, 6), "smooth", False),
    "vg_scar": ((132, 66, 64), (164, 92, 86), (84, 38, 40), "skin", False),
    "vg_nose": ((20, 15, 17), (54, 44, 46), (9, 7, 8), "smooth", False),
    "vg_lip": ((30, 17, 20), (52, 32, 34), (14, 8, 10), "smooth", False),
    "vg_mouth": ((112, 32, 38), (150, 58, 60), (64, 16, 22), "skin", False),
    "vg_tongue": ((168, 62, 66), (206, 98, 96), (112, 34, 42), "skin", False),
})


def thorn(parent: Part, name: str, pivot, rot, h: float, w: float = 1.6):
    t = parent.add(Part(name, pivot, rot))
    t.box("vg_thorn", -w / 2, -h, -w / 2, w, h, w)
    t.box("vg_thorn_tip", -w * 0.3, -h - 1.6, -w * 0.3, w * 0.6, 1.8, w * 0.6)
    return t


def build() -> Part:
    root = Part("root")
    body = root.add(Part("body", (0, 1.0, 0), (0, 0, 0)))
    # trunk: a deep keeled chest, a tucked waist and a rounded rump instead of three plain blocks
    body.box("vg_fur", -6.6, -6, -15, 13.2, 12, 14)
    body.box("vg_fur_dark", -5.2, 5.6, -14.5, 10.4, 2.4, 11)            # keel of the chest
    body.box("vg_belly", -3.4, 7.6, -13.5, 6.8, 1.0, 8)
    body.box("vg_fur", -5.6, -5, -1.5, 11.2, 9.4, 9)                    # waist
    body.box("vg_belly", -4.4, 4.0, -3, 8.8, 1.4, 10)
    body.box("vg_fur", -6.2, -5.2, 7, 12.4, 10.2, 9.5)                  # haunch
    body.box("vg_fur", -5.0, -5.8, 8, 10, 1.4, 7)
    body.box("vg_fur_dark", -4.8, -4.2, 16, 9.6, 7.6, 2.2)              # rump
    body.box("vg_fur_red", -5.4, -8.2, -14, 10.8, 3, 11)                # withers
    body.box("vg_fur_red", -3.6, -6.8, -4, 7.2, 2.2, 8)                 # mane running down the back
    body.box("vg_vein", -6.75, -2.6, -11.5, 0.3, 1.0, 8)                # rift veins under the fur
    body.box("vg_vein", 6.45, -1, -10, 0.3, 1.0, 7, True)
    body.box("vg_vein", -6.35, -2, 9, 0.3, 1.0, 6)
    body.box("vg_vein", 6.05, 0, 9.5, 0.3, 1.0, 5, True)
    body.box("vg_scar", 6.5, -4, -6, 0.3, 5.5, 0.8, True)               # old claw scars
    body.box("vg_scar", 6.5, -3.2, -4.4, 0.3, 5.5, 0.8, True)
    body.box("vg_scar", 6.5, -2.4, -2.8, 0.3, 4.5, 0.8, True)
    for s, side in ((1, "left"), (-1, "right")):
        m = side == "right"
        blade = body.add(Part(f"{side}_blade", (s * 5.6, -4.5, -11), (0.25, 0, s * -0.12)))
        blade.box("vg_fur", -1.6, -2.6, -3.4, 3.2, 9, 7, m)             # shoulder blade standing out of the back
        hip = body.add(Part(f"{side}_hip", (s * 5.2, -2.5, 12), (-0.35, 0, s * -0.08)))
        hip.box("vg_fur", -1.7, -2.4, -3.6, 3.4, 7.5, 7.2, m)
        for i, (y, z, h, ry) in enumerate(((3.2, -5, 5.0, 0.30), (3.8, 0.5, 4.2, 0.22), (2.4, 7.5, 4.6, 0.26))):
            lock = body.add(Part(f"{side}_flank_fur{i}", (s * 5.4, y, z), (0.55, 0, s * -ry)))
            lock.box("vg_fur_dark", -0.7, -0.6, -1.6, 1.4, h, 3.2, m)   # hair hanging off the flanks
    # chest hair pointing down between the forelegs
    for i, (x, y, z, h, rx, rz) in enumerate(((0, 3.5, -15.0, 7.5, 0.35, 0), (-3.2, 2.6, -14.6, 6.2, 0.28, 0.16), (3.2, 2.6, -14.6, 6.2, 0.28, -0.16),
                                             (0, 0.5, -15.8, 6.4, 0.2, 0))):
        t = body.add(Part(f"chest_fur{i}", (x, y, z), (rx, 0, rz)))
        t.box("vg_fur_red" if i == 3 else "vg_fur", -1.7, -1, -1.0, 3.4, h - 2, 2.0)
        t.box("vg_fur_dark", -0.9, h - 3.2, -0.7, 1.8, 2.6, 1.4)
    # mane: rows of locks lying back over the shoulders
    for row, (z, h, lean) in enumerate(((-14.5, 7.0, -0.95), (-9.5, 6.2, -1.05), (-4.5, 5.0, -1.15))):
        for i, (x, rz) in enumerate(((-4.4, -0.62), (-1.7, -0.22), (1.7, 0.22), (4.4, 0.62))):
            k = body.add(Part(f"mane{row}_{i}", (x, -7.4 + abs(x) * 0.28, z), (lean, 0, rz)))
            k.box("vg_fur_red", -1.6, -h + 2, -0.8, 3.2, h - 2, 1.6)
            k.box("vg_fur_red", -0.9, -h, -0.5, 1.8, 2.4, 1.0)
    # thornwood growing out through the back and flanks
    for i, (z, h, rx) in enumerate(((-14, 7.5, -0.35), (-10, 9.0, -0.5), (-6, 6.5, -0.6), (0, 5.0, -0.7), (6, 4.0, -0.8))):
        thorn(body, f"spine{i}", (0, -8.0 if z < -4 else -5.6, z), (rx, 0, 0), h, 2.0 if i < 3 else 1.6)
    for s, side in ((1, "left"), (-1, "right")):
        thorn(body, f"{side}_flank_thorn0", (s * 6.6, -3, -7), (0, 0, s * 1.15), 4.5)
        thorn(body, f"{side}_flank_thorn1", (s * 6.2, -2, 11), (-0.3, 0, s * 1.25), 3.5, 1.4)

    neck = body.add(Part("neck", (0, -2.5, -15.0), (-0.35, 0, 0)))
    neck.box("vg_fur", -4.4, -4.6, -8, 8.8, 9.2, 9)
    neck.box("vg_fur_red", -3.4, -5.8, -7, 6.8, 2, 8)
    neck.box("vg_iron", -5.6, -5.4, -3.6, 11.2, 11.2, 2.4)              # iron collar
    neck.box("vg_rust", -5.9, -1.2, -3.9, 0.8, 2.0, 3.0)                # rivet plates
    neck.box("vg_rust", 5.1, -1.2, -3.9, 0.8, 2.0, 3.0, True)
    neck.box("vg_rust", -1.5, 5.6, -3.8, 3, 2.4, 2.8)                   # collar ring
    # ruff: a wreath of locks behind the jaws, each swept back
    for i in range(11):
        a = -2.35 + i * 0.47
        x, y = 4.7 * math.sin(a), -4.7 * math.cos(a)
        w = neck.add(Part(f"ruff{i}", (x, y, -6.2), (-0.75, 0, a), ))
        long = 4.6 if i % 2 else 5.6
        # turned about z first the lock points out from the neck, then it leans back
        w.box("vg_fur_red" if i % 2 or 3 <= i <= 7 else "vg_fur", -1.7, -long + 2, -0.7, 3.4, long - 1.2, 1.5)
        w.box("vg_fur_red" if 3 <= i <= 7 else "vg_fur_dark", -0.9, -long, -0.45, 1.8, 2.4, 1.0)

    head = neck.add(Part("head", (0, -0.5, -7.0), (0.35, 0, 0)))
    head.box("vg_fur", -4.4, -5.2, -7.0, 8.8, 8.6, 7.4)                  # skull
    head.box("vg_fur", -3.2, -6.0, -5.6, 6.4, 1.2, 5.2)                 # crown
    head.box("vg_fur_dark", -4.0, 2.8, -6.6, 8.0, 1.4, 6.4)             # back of the jaw
    forehead = head.add(Part("forehead", (0, -5.6, -4.6), (0.50, 0, 0)))
    forehead.box("vg_fur", -2.6, 0, -5.4, 5.2, 2.4, 5.6)                # slope from the crown down to the nose
    forehead.box("vg_vein", -0.4, -0.25, -5.0, 0.8, 0.4, 5.0)           # rift vein over the skull
    # muzzle: three steps that taper, a dark bridge, wrinkles from the snarl
    head.box("vg_fur", -3.2, -1.7, -10.0, 6.4, 4.8, 3.6)
    head.box("vg_fur", -2.7, -1.2, -13.4, 5.4, 4.2, 3.8)
    head.box("vg_fur", -2.2, -0.9, -16.2, 4.4, 3.6, 3.2)
    bridge = head.add(Part("bridge", (0, -2.3, -8.4), (0.13, 0, 0)))
    bridge.box("vg_fur_dark", -1.4, -0.3, -8.0, 2.8, 1.6, 8.4)
    for i, (z, w) in enumerate(((-9.3, 5.0), (-10.7, 4.4), (-12.0, 3.8))):
        fold = head.add(Part(f"snarl{i}", (0, -1.7 + i * 0.28, z), (0.5, 0, 0)))
        fold.box("vg_fur_dark", -w / 2, -0.7, -0.4, w, 1.2, 0.9)
    head.box("vg_nose", -1.5, -1.7, -17.3, 3.0, 2.0, 1.8)               # nose, nostrils, the groove below
    head.box("vg_socket", -1.2, -0.9, -17.45, 0.8, 0.7, 0.4)
    head.box("vg_socket", 0.4, -0.9, -17.45, 0.8, 0.7, 0.4, True)
    head.box("vg_lip", -0.3, 0.3, -16.5, 0.6, 2.2, 0.5)
    for s, side in ((1, "left"), (-1, "right")):
        m = side == "left"
        x0 = lambda x, w: x if s > 0 else -x - w                          # noqa: E731  mirrored box start
        head.box("vg_lip", x0(1.9, 0.6), 1.9, -16.0, 0.6, 1.3, 9.2, m)   # black lips drawn up off the teeth
        head.box("vg_bone", x0(1.35, 0.95), 2.4, -15.8, 0.95, 2.5, 0.95, m)  # long fang
        head.box("vg_bone", x0(0.35, 0.6), 2.5, -16.1, 0.6, 0.9, 0.6, m)     # front teeth
        for i in range(4):
            head.box("vg_bone", x0(1.75 + i * 0.12, 0.55), 2.6, -13.8 + i * 1.5, 0.55, 1.2 - 0.12 * (i % 2), 0.9, m)
        # eye: a black socket turned a little outward, the eye standing in it, a heavy brow slanting to the nose
        eye = head.add(Part(f"{side}_eye", (s * 3.0, -2.55, -7.3), (0, s * -0.28, s * -0.28)))
        eye.box("vg_socket", -2.05, -1.3, -0.55, 4.1, 3.2, 1.0, m)
        if side == "right":                                                # this one burns moon-white
            eye.box("vg_eye", -1.65, -0.8, -0.95, 3.3, 2.2, 0.6, m)
            eye.box("vg_socket", -0.05, -0.8, -1.05, 0.45, 2.2, 0.3, m)
            A.eyelid(eye, "vg_fur_dark", (-1.65, -0.8, -1.05, 3.3, 2.2, 0.7))
        else:                                                              # scarred: only an ember is left in it
            eye.box("vg_ember", -1.55, -0.45, -0.9, 3.1, 1.45, 0.5, m)
            A.eyelid(eye, "vg_fur_dark", (-1.55, -0.45, -0.9, 3.1, 1.45, 0.5))
            eye.box("vg_scar", 1.0, -2.9, -0.95, 0.6, 5.6, 0.5, m)
        brow = head.add(Part(f"{side}_brow", (s * 2.8, -4.6, -7.5), (0.12, s * -0.32, s * -0.36)))
        brow.box("vg_fur_dark", -2.2, -0.9, -1.0, 4.4, 1.5, 2.6, m)
        brow.box("vg_fur", -1.6, -1.6, -0.2, 3.4, 1.0, 2.4, m)
        # cheeks: fur sweeping back in three points
        for i, (y, l, rz) in enumerate(((-2.4, 5.0, -0.25), (0.2, 5.8, 0.05), (2.6, 4.8, 0.4))):
            ch = head.add(Part(f"{side}_cheek{i}", (s * 4.0, y, -5.0), (s * 0 - rz * 0.9, s * 0.42, 0)))
            ch.box("vg_fur" if i != 1 else "vg_fur_red", -0.8, -1.4, -0.6, 1.6, 2.8, l - 1.6, m)
            ch.box("vg_fur_dark", -0.5, -0.8, l - 2.4, 1.0, 1.6, 2.4, m)
        ear = head.add(Part(f"{side}_ear", (s * 3.3, -5.2, -2.6), (-0.15, s * -0.25, s * 0.24)))
        ear.box("vg_fur", -1.9, -3.0, -1.0, 3.8, 3.4, 2.0, m)
        ear.box("vg_fur", -1.4, -5.4, -0.8, 2.8, 2.6, 1.6, m)
        if side == "right":
            ear.box("vg_fur_dark", -0.7, -7.2, -0.5, 1.4, 2.0, 1.0, m)
        else:
            ear.box("vg_fur_dark", 0.0, -6.6, -0.5, 1.1, 1.4, 1.0, m)     # this tip was torn off
        ear.box("vg_fur_red", -1.1, -4.6, -1.25, 2.2, 4.4, 0.4, m)
        thorn(head, f"{side}_brow_thorn", (s * 3.9, -4.6, -5.4), (-0.75, 0, s * 0.75), 2.2, 1.0)
    jaw = head.add(Part("jaw", (0, 3.4, -7.5), (0, 0, 0)))
    jaw.box("vg_fur", -2.8, 0, -4.6, 5.6, 2.4, 5.4)
    jaw.box("vg_fur", -2.1, 0.1, -8.3, 4.2, 1.9, 4.0)
    jaw.box("vg_lip", -2.3, -0.35, -8.0, 0.5, 0.8, 7.4)
    jaw.box("vg_lip", 1.8, -0.35, -8.0, 0.5, 0.8, 7.4, True)
    jaw.box("vg_mouth", -1.8, -0.3, -8.0, 3.6, 0.5, 8)
    jaw.box("vg_tongue", -1.1, -0.75, -7.2, 2.2, 0.6, 6.4)
    for s in (1, -1):
        m = s > 0
        x0 = lambda x, w: x if s > 0 else -x - w                          # noqa: E731
        jaw.box("vg_bone", x0(1.1, 0.8), -2.0, -8.2, 0.8, 2.1, 0.8, m)    # lower fangs
        for i in range(3):
            jaw.box("vg_bone", x0(1.5, 0.5), -1.1, -6.6 + i * 1.6, 0.5, 1.0, 0.8, m)
    beard = jaw.add(Part("beard", (0, 1.8, -5.0), (0.45, 0, 0)))
    beard.box("vg_fur_dark", -1.2, -0.4, -0.8, 2.4, 1.6, 1.8)

    for side, s in (("left", 1), ("right", -1)):
        m = side == "right"
        # foreleg: the elbow sits back against the chest, the forearm comes forward, the wrist bends to the paw
        arm = body.add(Part(f"{side}_arm", (s * 5.0, 1.0, -10.0), (0.38, 0, 0)))
        arm.box("vg_fur", -2.7, -2.4, -3.3, 5.4, 8.2, 6.6, m)
        arm.box("vg_fur", -2.2, 5.0, -2.4, 4.4, 5.2, 4.8, m)
        elbow = arm.add(Part(f"{side}_elbow_fur", (0, 8.6, 1.8), (0.75, 0, 0)))
        elbow.box("vg_fur_dark", -1.3, -1.6, -0.6, 2.6, 4.4, 1.6, m)
        fore = arm.add(Part(f"{side}_forearm", (0, 9.4, 0.4), (-0.62, 0, 0)))
        fore.box("vg_fur", -2.1, -0.8, -2.2, 4.2, 4.6, 4.4, m)
        fore.box("vg_fur", -1.7, 3.4, -1.7, 3.4, 6.0, 3.4, m)
        fore.box("vg_iron", -2.6, 2.8, -2.6, 5.2, 3.0, 5.2, m)            # iron cuff
        fore.box("vg_rust", -0.7, 3.6, -3.1, 1.4, 1.4, 0.6, m)
        paw = fore.add(Part(f"{side}_paw", (0, 8.9, 0), (0.24, 0, 0)))
        paw.box("vg_fur", -1.7, -0.8, -1.7, 3.4, 3.0, 3.4, m)             # wrist
        paw.box("vg_fur", -2.5, 1.7, -3.2, 5.0, 2.7, 5.2, m)
        for i, x in enumerate((-2.55, -1.2, 0.15, 1.5)):                    # toes and claws
            ahead = 0.7 if i in (1, 2) else 0.0
            paw.box("vg_fur_dark", x, 2.3, -4.6 - ahead, 1.1, 2.1, 2.4, m)
            paw.box("vg_bone", x + 0.25, 3.1, -5.8 - ahead, 0.6, 1.2, 1.4, m)
        stub = fore.add(Part(f"{side}_chain_stub", (0, 5.4, -2.6), (0.2, 0, 0)))
        stub.box("vg_iron", -0.8, 0, -0.8, 1.6, 2.6, 1.6, m)             # broken links hanging off the cuff
        stub.box("vg_rust", -0.6, 2.4, -0.6, 1.2, 2.2, 1.2, m)
        # hind leg: knee forward, hock back, then down to the paw
        thigh = body.add(Part(f"{side}_leg", (s * 4.8, 1.0, 13.0), (-0.48, 0, 0)))
        thigh.box("vg_fur", -2.9, -3.4, -3.8, 5.8, 8.6, 7.6, m)
        thigh.box("vg_fur", -2.3, 4.4, -2.8, 4.6, 5.4, 5.4, m)
        breech = thigh.add(Part(f"{side}_breech_fur", (0, 4.0, 3.2), (0.7, 0, 0)))
        breech.box("vg_fur_dark", -1.7, -2, -0.8, 3.4, 5.6, 1.8, m)
        shank = thigh.add(Part(f"{side}_shank", (0, 9.0, -0.6), (1.08, 0, 0)))
        shank.box("vg_fur", -1.9, -1.0, -1.9, 3.8, 5.4, 3.9, m)
        shank.box("vg_fur", -1.5, 4.0, -1.3, 3.0, 5.6, 2.8, m)
        foot = shank.add(Part(f"{side}_foot", (0, 8.8, 0.2), (-0.70, 0, 0)))
        foot.box("vg_fur", -1.5, -1.0, -1.4, 3.0, 5.8, 2.8, m)            # from the hock down
        hoof = foot.add(Part(f"{side}_hindpaw", (0, 4.4, 0), (0.10, 0, 0)))
        hoof.box("vg_fur", -2.3, -0.4, -2.8, 4.6, 2.5, 4.6, m)
        for i, x in enumerate((-2.35, -1.1, 0.15, 1.4)):
            ahead = 0.6 if i in (1, 2) else 0.0
            hoof.box("vg_fur_dark", x, 0.1, -4.0 - ahead, 1.0, 2.0, 2.2, m)
            hoof.box("vg_claw", x + 0.2, 0.9, -5.0 - ahead, 0.6, 1.1, 1.2, m)

    t1 = body.add(Part("tail1", (0, -3.0, 17.0), (-0.75, 0, 0)))
    t1.box("vg_fur", -2.0, -2.0, -0.5, 4.0, 4.0, 8.5)
    thorn(t1, "tail_thorn", (0, -2.0, 4), (1.0, 0, 0), 2.8, 1.2)
    t2 = t1.add(Part("tail2", (0, 0, 7.5), (-0.3, 0, 0)))
    t2.box("vg_fur", -2.5, -2.5, 0, 5.0, 5.0, 8)
    t3 = t2.add(Part("tail3", (0, 0, 7.5), (0.15, 0, 0)))
    t3.box("vg_fur_red", -2.0, -2.0, 0, 4.0, 4.0, 5)
    t3.box("vg_fur_red", -1.2, -1.2, 4.5, 2.4, 2.4, 3.6)
    for n, (part, z) in enumerate(((t1, 5.5), (t2, 3.0), (t2, 6.5))):
        for q in (1, -1):
            f = part.add(Part(f"tail_fur{n}_{'l' if q > 0 else 'r'}", (q * 1.8, 1.0, z), (0.25, q * 0.35, 0)))
            f.box("vg_fur_dark", -0.7, -1.4, 0, 1.4, 2.8, 5.0, q < 0)
    return root


def chain_texture() -> Image.Image:
    """16x32 tile: two giant forged links (one face-on, one edge-on), tiled along each chain."""
    w, h = 16, 32
    img = np.zeros((h, w, 4), np.uint8)
    iron, hi, lo, rust = (78, 78, 86), (132, 132, 140), (36, 36, 42), (118, 66, 40)
    for y in range(h):
        for x in range(w):
            c = None
            if y < 18:      # face-on link: an oval ring
                dx, dy = (x - 7.5) / 6.5, (y - 8.5) / 8.0
                r = dx * dx + dy * dy
                if 0.45 <= r <= 1.0:
                    c = hi if (dy < -0.3 and r < 0.75) else iron if r < 0.85 else lo
            else:           # edge-on link: a thick bar
                if 5 <= x <= 10 and 16 <= y <= 31:
                    c = hi if x == 6 else lo if x == 10 else iron
            if c is not None:
                if (x * 7 + y * 3) % 11 == 0:
                    c = rust
                img[y, x] = (*c, 255)
    return Image.fromarray(img, "RGBA")


def main():
    preview = None
    if "--preview" in sys.argv:
        preview = Path(sys.argv[sys.argv.index("--preview") + 1])
        preview.mkdir(parents=True, exist_ok=True)
    root = build()
    tw, th = 256, 256
    used = pack(root, tw, th)
    tex, glow = beasts.paint(root, tw, th, 9113)
    tex.save(TEX_DIR / "varghast.png")
    glow.save(TEX_DIR / "varghast_glow.png")
    chain_texture().save(TEX_DIR / "varghast_chain.png")
    src = JAVA.read_text(encoding="utf-8")
    a = src.index("// GENERATED-START")
    b = src.index("// GENERATED-END")
    src = src[:a] + "// GENERATED-START (tools/mobs/varghast.py)\n" + java_layer(root, tw, th) + "\n        " + src[b:]
    JAVA.write_text(src, encoding="utf-8")
    print(f"varghast: uv rows {used}/{th}")
    if preview:
        for name, view in (("front", (35, 15)), ("side", (90, 5)), ("back", (215, 20)), ("top", (60, 50))):
            render(root, tex, {}, view=view, size=(900, 640), scale=7.0,
                   center=np.array([0, 4, 0], float)).save(preview / f"varghast_{name}.png")
        for name, view in (("face", (0, 4)), ("face34", (38, 8))):
            render(root, tex, {}, view=view, size=(900, 640), scale=17.0,
                   center=np.array([0, -3, -26], float), ground=False).save(preview / f"varghast_{name}.png")


if __name__ == "__main__":
    main()
