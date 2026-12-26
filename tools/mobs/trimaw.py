"""Trimaw, Warden of the Scalding Gate: the Geyser Basin world boss (DESIGN-DOCUMENT.md §22e, §17d).

Run from the repo root:  python tools/mobs/trimaw.py [--preview DIR]

Writes the createBodyLayer() body into client/mob/TrimawModel.java (between the GENERATED markers) and, in
textures/entity/: trimaw.png, trimaw_glow_body.png (back vents and cracks), trimaw_glow_<head>.png (that head's
lit parts, switched off when the head dies) and trimaw_dead_<head>.png (cold grey stone over a dead head).

Our own design (AGENTS.md §3): a mastiff the size of a house, rust-orange hide showing between plates of white
sinter, the crust hot springs leave. Vent chimneys stand along its back with light deep inside, and its tail ends
in a club of cooled stone. Three heads, one per element, each readable from across the cavern by its outline:
- flame (its left): swept-back horns, a burning crest, molten cracks along the jaw;
- steam (the middle, carried highest): a broad blunt head plated white, blowholes on the brow, pale blue light;
- sulfur (its right): narrow and lean, yellow crystals bursting from the skull, a drooling acid mouth.
Drawn at 5x in TrimawRenderer: about 9 blocks at the shoulder.
"""
from __future__ import annotations

import random
import sys
from pathlib import Path

import numpy as np
from PIL import Image

sys.path.insert(0, str(Path(__file__).parent))
import beasts  # noqa: E402  (reuses the beast painter)
import anatomy as A  # noqa: E402
from mobmodel import Part, pack, java_layer, render, face_regions, world_transforms  # noqa: E402

ROOT = Path(__file__).resolve().parents[2]
JAVA = ROOT / "src/main/java/com/projectzero/client/mob/TrimawModel.java"
TEX_DIR = ROOT / "src/main/resources/assets/projectzero/textures/entity"
HEADS = ("flame", "steam", "sulfur")

beasts.MATS.update({
    "tm_hide": ((150, 74, 36), (190, 106, 54), (96, 42, 22), "skin", False),
    "tm_hide_dark": ((104, 50, 28), (136, 72, 40), (64, 30, 18), "skin", False),
    "tm_belly": ((184, 122, 74), (210, 152, 100), (132, 82, 50), "skin", False),
    "tm_sinter": ((222, 214, 200), (246, 242, 232), (170, 158, 142), "sinter", False),
    "tm_sinter_warm": ((214, 184, 140), (236, 212, 172), (164, 126, 86), "sinter", False),
    "tm_stone": ((84, 78, 76), (116, 108, 104), (52, 48, 48), "plate", False),
    "tm_vent": ((255, 150, 50), (255, 226, 150), (214, 84, 20), "rift", True),
    "tm_claw": ((60, 50, 46), (96, 84, 76), (34, 28, 26), "smooth", False),
    "tm_fang": ((236, 226, 200), (250, 246, 232), (176, 160, 130), "smooth", False),
    "tm_teeth": ((236, 226, 200), (250, 246, 232), (176, 160, 130), "teeth", False),
    "tm_mouth": ((112, 34, 28), (150, 58, 44), (70, 18, 18), "skin", False),
    # flame head
    "tm_horn": ((70, 48, 42), (112, 82, 66), (38, 26, 24), "bands", False),
    "tm_ember": ((255, 118, 26), (255, 214, 110), (206, 52, 10), "rift", True),
    "tm_eye_flame": ((255, 170, 40), (255, 244, 190), (220, 84, 10), "eye", True),
    # steam head
    "tm_blowhole": ((190, 232, 250), (240, 252, 255), (120, 190, 226), "rift", True),
    "tm_eye_steam": ((170, 232, 255), (244, 254, 255), (90, 176, 226), "eye", True),
    # sulfur head
    "tm_crystal": ((236, 212, 52), (255, 246, 150), (176, 150, 20), "crystal", True),
    "tm_crust_yellow": ((198, 176, 84), (226, 208, 122), (140, 120, 50), "sinter", False),
    "tm_drool": ((176, 220, 40), (228, 250, 120), (112, 160, 20), "eye", True),
    "tm_eye_sulfur": ((226, 240, 60), (252, 255, 190), (150, 176, 20), "eye", True),
})


def common_head(neck: Part, prefix: str, pivot, rot, sw, sh, sl, mw, mh, ml, eye_mat) -> tuple[Part, Part]:
    """Skull (sw x sh x sl) and muzzle (mw x mh x ml) with teeth, eyes and a hinged jaw."""
    head = neck.add(Part(f"{prefix}_head", pivot, rot))
    head.box("tm_hide", -sw / 2, -sh / 2, -sl, sw, sh, sl)
    head.box("tm_hide", -mw / 2, -sh / 2 + sh - mh - 1.6, -sl - ml + 0.5, mw, mh, ml)
    top = -sh / 2 + sh - mh - 1.6
    low = top + mh
    head.box("tm_claw", -mw * 0.26, top - 0.35, -sl - ml, mw * 0.52, 1.5, 1.2)                     # nose
    for s in (-1, 1):
        head.box("tm_fang", s * (mw / 2 - 0.75) - 0.55, low - 0.2, -sl - ml + 0.9, 1.1, 2.4, 1.1, s > 0)     # canines
        head.box("tm_teeth", s * (mw / 2 - 0.35) - 0.3, low - 0.1, -sl - ml + 2.4, 0.6, 2.0, ml - 2.6, s > 0)  # side teeth
        head.box(eye_mat, s * (sw / 2) - 0.15, -sh * 0.2, -sl + 0.7, 0.3, 1.3, 2.4, s > 0)
        head.box(eye_mat, s * (sw / 2 - 1.3) - 0.8, -sh * 0.2, -sl - 0.15, 1.6, 1.2, 0.3, s > 0)   # seen from the front
        A.eyelid(head, "tm_hide", (s * (sw / 2) - 0.15, -sh * 0.2, -sl + 0.7, 0.3, 1.3, 2.4))
        A.eyelid(head, "tm_hide", (s * (sw / 2 - 1.3) - 0.8, -sh * 0.2, -sl - 0.15, 1.6, 1.2, 0.3))
        b = head.add(Part(f"{prefix}_{'left' if s > 0 else 'right'}_brow", (s * (sw / 2 - 0.4), -sh * 0.2 - 0.5, -sl + 0.2), (0.35, 0, s * -0.35)))
        b.box("tm_hide_dark", -2.6 if s > 0 else -0.9, -1.0, -1.2, 3.5, 1.4, 4.6, s < 0)                      # scowling brow
    jaw = head.add(Part(f"{prefix}_jaw", (0, low + 0.3, -sl + 1.6), (0.06, 0, 0)))
    jaw.box("tm_hide_dark", -mw / 2 + 0.3, 0, -ml - 0.6, mw - 0.6, 2.4, ml + 1.2)
    jaw.box("tm_mouth", -mw / 2 + 0.8, -0.25, -ml - 0.1, mw - 1.6, 0.4, ml)
    for s in (-1, 1):
        jaw.box("tm_fang", s * (mw / 2 - 1.3) - 0.45, -1.7, -ml - 0.4, 0.9, 1.8, 0.9, s > 0)
    return head, jaw


def ears(head: Part, prefix, x, y, z, mat="tm_hide_dark", droop=0.5):
    for s, side in ((1, "left"), (-1, "right")):
        e = head.add(Part(f"{prefix}_{side}_ear", (s * x, y, z), (0.35, 0, s * droop)))
        e.box(mat, -1.3, -3.6, -0.6, 2.6, 4.0, 1.2, s < 0)


def flame_neck(body: Part):
    neck = body.add(Part("flame_neck", (6.8, -0.5, -12.5), (0.24, -0.66, 0)))
    neck.box("tm_hide", -4.1, -4.1, -6, 8.2, 8.4, 8)
    neck.box("tm_hide", -3.5, -3.5, -12, 7.0, 7.2, 8)
    neck.box("tm_sinter_warm", -3.4, -5.0, -5.5, 6.8, 1.6, 6)
    neck.box("tm_sinter_warm", -2.6, -4.3, -10.5, 5.2, 1.4, 4)
    neck.box("tm_ember", -3.65, -0.6, -11, 0.3, 0.9, 5)
    neck.box("tm_ember", 3.35, 0.6, -10.5, 0.3, 0.9, 5, True)
    head, jaw = common_head(neck, "flame", (0, -0.4, -11.0), (-0.06, 0.36, 0), 8.0, 7.6, 7.5, 5.4, 4.4, 7.5, "tm_eye_flame")
    head.box("tm_sinter_warm", -3.4, -4.7, -7.8, 6.8, 1.4, 5)                                      # brow plate
    head.box("tm_ember", -0.45, -1.75, -14.2, 0.9, 0.35, 7)                                        # a crack down the muzzle
    for s, side in ((1, "left"), (-1, "right")):
        h = head.add(Part(f"flame_{side}_horn", (s * 3.2, -3.2, -2.5), (0.0, s * 0.42, s * 0.12)))
        h.box("tm_horn", -1.2, -1.2, 0, 2.4, 2.4, 6, s < 0)
        t = h.add(Part(f"flame_{side}_horn_tip", (0, 0, 5.6), (0.5, 0, 0)))
        t.box("tm_horn", -0.8, -0.8, 0, 1.6, 1.6, 5, s < 0)
        t.box("tm_ember", -0.45, -0.45, 4.6, 0.9, 0.9, 1.8, s < 0)
    for i, (z, h) in enumerate(((-5.5, 2.6), (-2.6, 3.6), (0.2, 3.0))):
        c = head.add(Part(f"flame_crest{i}", (0, -4.2, z), (-0.5 - i * 0.15, 0, 0)))
        c.box("tm_ember", -0.7, -h, -0.7, 1.4, h, 1.4)
    jaw.box("tm_ember", -2.85, 0.6, -6.5, 0.3, 0.8, 5)
    jaw.box("tm_ember", 2.55, 0.6, -6.5, 0.3, 0.8, 5, True)
    ears(head, "flame", 3.9, -1.8, -1.2, droop=1.25)


def steam_neck(body: Part):
    neck = body.add(Part("steam_neck", (0, -4.6, -14.0), (-0.16, 0, 0)))
    neck.box("tm_hide", -5.0, -4.8, -5, 10, 10, 8)
    neck.box("tm_hide", -4.3, -4.3, -12, 8.6, 8.8, 9)
    neck.box("tm_sinter", -4.9, -5.3, -8.5, 9.8, 3.0, 8.5)
    neck.box("tm_sinter", -5.0, -1.8, -6, 1.0, 5, 5)
    neck.box("tm_sinter", 4.0, -1.8, -6, 1.0, 5, 5, True)
    head, jaw = common_head(neck, "steam", (0, -0.4, -11.0), (0.28, 0, 0), 10.4, 9.0, 8.0, 7.6, 5.4, 6.5, "tm_eye_steam")
    head.box("tm_sinter", -5.6, -5.6, -8.6, 11.2, 2.6, 7)                                          # heavy brow mask
    head.box("tm_sinter", -3.2, -3.3, -13.5, 6.4, 1.2, 6)                                          # muzzle plate
    for s in (-1, 1):
        head.box("tm_sinter", s * 5.3 - 0.6, -1.0, -5.0, 1.2, 5.0, 4.5, s > 0)                     # cheek plates
        jaw.box("tm_sinter", s * 3.9 - 0.6, -0.4, -5.0, 1.2, 3.4, 5.5, s > 0)                      # jowls
    for i, (x, z, h) in enumerate(((0, -5.6, 2.4), (-3.0, -3.4, 1.8), (3.0, -3.4, 1.8))):
        v = head.add(Part(f"steam_vent{i}", (x, -5.4, z), (-0.2, 0, x * 0.05)))
        v.box("tm_sinter", -1.3, -h, -1.3, 2.6, h, 2.6)
        v.box("tm_blowhole", -0.75, -h - 0.15, -0.75, 1.5, 0.4, 1.5)
    ears(head, "steam", 5.0, -3.0, -0.8, droop=1.1)


def sulfur_neck(body: Part):
    neck = body.add(Part("sulfur_neck", (-6.8, -0.5, -12.5), (0.30, 0.70, 0)))
    neck.box("tm_hide", -3.8, -3.9, -6, 7.6, 7.8, 8)
    neck.box("tm_hide", -3.1, -3.3, -13, 6.2, 6.6, 9)
    neck.box("tm_crust_yellow", -3.2, -4.8, -5.5, 6.4, 1.8, 5)
    neck.box("tm_crust_yellow", -3.5, -3.8, -11, 3.6, 2.6, 4)
    neck.box("tm_crust_yellow", -2.6, 2.8, -9, 5.2, 1.2, 5)
    head, jaw = common_head(neck, "sulfur", (0, -0.2, -12.0), (-0.14, -0.38, 0), 7.0, 6.8, 7.0, 4.2, 3.6, 9.0, "tm_eye_sulfur")
    head.box("tm_crust_yellow", -3.8, -4.0, -6.5, 5.0, 2.0, 6)                                     # crust over one brow
    for i, (x, y, z, rx, rz, h, w) in enumerate((
            (-2.4, -3.2, -4.5, -0.35, -0.55, 5.5, 1.9), (-0.6, -3.4, -2.4, -0.55, -0.1, 7.0, 2.2),
            (1.6, -3.0, -1.4, -0.8, 0.4, 4.6, 1.7), (-3.2, -1.0, -2.6, -0.5, -1.2, 4.0, 1.6))):
        c = head.add(Part(f"sulfur_crystal{i}", (x, y, z), (rx, 0, rz)))
        c.box("tm_crystal", -w / 2, -h, -w / 2, w, h, w)
    for i, (x, z, h) in enumerate(((-1.7, -8.0, 3.4), (1.5, -6.2, 2.4), (0.3, -8.6, 2.0))):
        d = jaw.add(Part(f"sulfur_drool{i}", (x, 1.9, z), (0, 0, 0)))
        d.box("tm_drool", -0.3, 0, -0.3, 0.6, h, 0.6)
    ears(head, "sulfur", 3.2, -2.4, -0.6, droop=0.9)


def build() -> Part:
    root = Part("root")
    body = root.add(Part("body", (0, 3.0, 0), (0, 0, 0)))
    body.box("tm_hide", -9, -7, -15, 18, 15, 17)                        # the great chest
    body.box("tm_belly", -7.5, 6.5, -14, 15, 2.6, 15)
    body.box("tm_hide", -7, -5, 1, 14, 12, 9)                           # waist
    body.box("tm_hide", -7.5, -4.8, 8, 15, 12, 10)                      # haunches, lower than the shoulders
    # plates of sinter, stepped like the terraces it sleeps in
    body.box("tm_sinter", -9.8, -8.6, -13.5, 19.6, 5, 11)
    body.box("tm_sinter", -7.6, -10.2, -11.5, 15.2, 2.2, 8)
    body.box("tm_sinter_warm", -9.6, -3.8, -11, 1.2, 5, 8)
    body.box("tm_sinter_warm", 8.4, -3.8, -11, 1.2, 5, 8, True)
    body.box("tm_sinter", -6.4, -6.6, -1.5, 12.8, 3, 9)
    body.box("tm_sinter_warm", -8.0, -6.0, 9, 16, 3.4, 7.5)
    body.box("tm_vent", -9.15, 2.0, -12, 0.3, 1.0, 10)                  # heat showing through cracks in the hide
    body.box("tm_vent", 8.85, 3.2, -11, 0.3, 1.0, 9, True)
    body.box("tm_vent", -7.65, 0.6, 9.5, 0.3, 1.0, 6)
    body.box("tm_vent", 7.35, -0.4, 9.5, 0.3, 1.0, 6, True)
    body.box("tm_vent", -7.15, 1.4, 1.8, 0.3, 0.9, 5)
    body.box("tm_vent", 6.85, 2.4, 1.8, 0.3, 0.9, 5, True)
    # vent chimneys along the back
    for i, (x, y, z, h, w, rz) in enumerate(((-3.6, -9.8, -8.5, 6.0, 4.2, -0.22), (3.8, -9.8, -7.0, 5.0, 3.8, 0.26),
                                             (0.4, -9.6, -4.4, 7.0, 4.4, 0.04), (-2.8, -6.2, 3.0, 4.2, 3.4, -0.25),
                                             (2.6, -5.8, 11.5, 3.8, 3.2, 0.2))):
        c = body.add(Part(f"chimney{i}", (x, y, z), (-0.18, 0, rz)))
        c.box("tm_sinter", -w / 2, -h, -w / 2, w, h + 1, w)
        c.box("tm_sinter_warm", -w / 2 - 0.5, -h * 0.45, -w / 2 - 0.5, w + 1, 1.4, w + 1)
        c.box("tm_sinter", -w / 2 + 0.6, -h - 1.6, -w / 2 + 0.6, w - 1.2, 1.8, w - 1.2)
        c.box("tm_vent", -w / 2 + 1.1, -h - 1.75, -w / 2 + 1.1, w - 2.2, 0.4, w - 2.2)
    # a ruff of sinter spines fanning out over the shoulders
    for i, (x, y, z, rx, rz, h) in enumerate(((-8.6, -6.5, -11, -0.35, -0.85, 5.5), (8.6, -6.5, -11, -0.35, 0.85, 5.5),
                                              (-9.0, -5.5, -6, -0.6, -1.1, 4.5), (9.0, -5.5, -6, -0.6, 1.1, 4.5),
                                              (-6.4, -8.0, -12.5, 0.1, -0.6, 4.5), (6.4, -8.0, -12.5, 0.1, 0.6, 4.5))):
        c = body.add(Part(f"spine{i}", (x, y, z), (rx, 0, rz)))
        c.box("tm_sinter", -1.2, -h * 0.6, -1.2, 2.4, h * 0.6 + 1, 2.4)
        c.box("tm_sinter_warm", -0.7, -h, -0.7, 1.4, h * 0.5, 1.4)

    flame_neck(body)
    steam_neck(body)
    sulfur_neck(body)

    for side, s in (("left", 1), ("right", -1)):
        m = side == "right"
        arm = body.add(Part(f"{side}_arm", (s * 7.6, 1.5, -8.5), (0, 0, 0)))
        arm.box("tm_hide", -3.6, -3, -4, 7.2, 12, 8, m)
        arm.box("tm_sinter", -4.0 if m else -0.8, -4, -3.4, 4.8, 6, 6.8, m)                          # shoulder plate
        fore = arm.add(Part(f"{side}_forearm", (0, 8.6, 0.4), (0, 0, 0)))
        fore.box("tm_hide_dark", -2.8, -0.5, -2.8, 5.6, 9.0, 5.6, m)
        fore.box("tm_sinter_warm", -3.2, 1.0, -3.3, 6.4, 4.4, 2.0, m)                               # greave of crust
        paw = fore.add(Part(f"{side}_paw", (0, 8.0, 0), (0, 0, 0)))
        paw.box("tm_hide_dark", -3.7, 0, -5.0, 7.4, 2.9, 8, m)
        for x in (-3.0, -0.7, 1.6):
            paw.box("tm_claw", x, 1.1, -6.6, 1.4, 1.8, 2.0, m)
        thigh = body.add(Part(f"{side}_leg", (s * 6.0, 1.0, 13.0), (0.15, 0, 0)))
        thigh.box("tm_hide", -3.2, -3, -4, 6.4, 12, 8.4, m)
        thigh.box("tm_sinter_warm", 1.0 if s > 0 else -3.8, -3.6, -3.4, 2.8, 5, 6.4, m)
        shank = thigh.add(Part(f"{side}_shank", (0, 8.4, 1.6), (-0.4, 0, 0)))
        shank.box("tm_hide_dark", -2.4, -0.5, -2.4, 4.8, 9.4, 4.8, m)
        foot = shank.add(Part(f"{side}_foot", (0, 8.6, -0.2), (0.25, 0, 0)))
        foot.box("tm_hide_dark", -3.2, 0, -4.4, 6.4, 2.8, 7, m)
        for x in (-2.6, -0.6, 1.4):
            foot.box("tm_claw", x, 1.1, -5.8, 1.2, 1.7, 1.8, m)

    t1 = body.add(Part("tail1", (0, -2.0, 17.0), (-0.45, 0, 0)))
    t1.box("tm_hide", -3.0, -3.0, 0, 6, 6, 8)
    t1.box("tm_sinter", -2.4, -3.8, 1, 4.8, 1.4, 5)
    t2 = t1.add(Part("tail2", (0, 0, 7.4), (-0.15, 0, 0)))
    t2.box("tm_hide_dark", -2.4, -2.4, 0, 4.8, 4.8, 8)
    t3 = t2.add(Part("tail3", (0, 0, 7.4), (0.3, 0, 0)))
    t3.box("tm_stone", -3.6, -3.4, 0, 7.2, 7, 7.5)                       # a club of cooled stone
    t3.box("tm_stone", -2.4, -4.8, 1.6, 4.8, 9.6, 4)
    t3.box("tm_vent", -3.75, -0.6, 1.5, 0.3, 1, 4)
    t3.box("tm_vent", 3.45, 0.2, 1.5, 0.3, 1, 4, True)
    return root


def finish(tex: Image.Image, root: Part) -> Image.Image:
    """Second paint pass over the sinter: growth bands and rust runs, like a hot spring's rim."""
    a = np.asarray(tex).copy()
    rng = random.Random(77)
    for part in root.walk():
        for b in part.boxes:
            pat = beasts.MATS[b.mat][3]
            if pat == "teeth":                      # a ragged row: every third column is a gap, the tips taper
                for u0, v0, u1, v1 in face_regions(b).values():
                    for y in range(int(v0), int(np.ceil(v1))):
                        for x in range(int(u0), int(np.ceil(u1))):
                            if x % 3 == 2 or (y - int(v0) > 0 and x % 3 == 1):
                                a[y, x, 3] = 0
                continue
            if b.mat in ("tm_hide", "tm_hide_dark"):   # mottled hide: dark saddle above, dust-pale scuffs, fine cracks
                hi, lo = (np.array(c, float) for c in beasts.MATS[b.mat][1:3])
                for fname, (u0, v0, u1, v1) in face_regions(b).items():
                    fh = max(1.0, v1 - v0)
                    for y in range(int(v0), int(np.ceil(v1))):
                        for x in range(int(u0), int(np.ceil(u1))):
                            c = a[y, x, :3].astype(float)
                            blotch = np.sin(x * 0.9 + y * 0.35) + np.sin(y * 0.8 - x * 0.3) + rng.random() * 0.9
                            if blotch > 1.35:
                                c = c * 0.6 + hi * 0.4
                            elif blotch < -0.75:
                                c = c * 0.55 + lo * 0.45
                            if fname in ("west", "east", "north", "south"):
                                c *= 1.06 - 0.24 * (y - v0) / fh
                                if (x * 5 + y * 3) % 23 == 0:
                                    c = c * 0.45 + np.array([196, 160, 120]) * 0.55      # flecks of fresh crust
                            a[y, x, :3] = np.clip(c, 0, 255)
                continue
            if pat != "sinter":
                continue
            base, hi, lo = (np.array(c, float) for c in beasts.MATS[b.mat][:3])
            for fname, (u0, v0, u1, v1) in face_regions(b).items():
                phase = rng.randrange(4)
                for y in range(int(v0), int(np.ceil(v1))):
                    for x in range(int(u0), int(np.ceil(u1))):
                        if not (0 <= y < a.shape[0] and 0 <= x < a.shape[1]):
                            continue
                        c = a[y, x, :3].astype(float)
                        if fname in ("top", "bottom"):
                            k = (x // 2 * 5 + y // 2 * 3 + phase) % 7
                            c = c * 0.75 + (hi if k < 3 else lo if k == 5 else base) * 0.25
                        else:
                            row = (y - int(v0) + (x // 3 + phase) % 2) % 4
                            c = c * 0.65 + (hi if row == 0 else lo if row == 3 else base) * 0.35
                            if (x * 7 + phase) % 11 == 0 and y - v0 > 1:
                                c = c * 0.7 + np.array([190, 104, 48]) * 0.3                         # a rust run
                        a[y, x, :3] = np.clip(c, 0, 255)
    return Image.fromarray(a, "RGBA")


def region_mask(part: Part, tw: int, th: int) -> np.ndarray:
    m = np.zeros((th, tw), bool)
    for p in part.walk():
        for b in p.boxes:
            for u0, v0, u1, v1 in face_regions(b).values():
                m[int(v0):int(np.ceil(v1)), int(u0):int(np.ceil(u1))] = True
    return m


def main():
    preview = None
    if "--preview" in sys.argv:
        preview = Path(sys.argv[sys.argv.index("--preview") + 1])
        preview.mkdir(parents=True, exist_ok=True)
    root = build()
    tw, th = 256, 256
    used = pack(root, tw, th)
    tex, glow = beasts.paint(root, tw, th, 4177)
    tex = finish(tex, root)
    tex.save(TEX_DIR / "trimaw.png")
    parts = {p.name: p for p in root.walk()}
    ta, ga = np.asarray(tex), np.asarray(glow)
    rest = np.ones((th, tw), bool)
    for h in HEADS:
        m = region_mask(parts[f"{h}_neck"], tw, th)
        rest &= ~m
        Image.fromarray(np.where(m[..., None], ga, 0).astype(np.uint8), "RGBA").save(TEX_DIR / f"trimaw_glow_{h}.png")
        grey = ta[..., :3].astype(float) @ np.array([0.3, 0.59, 0.11])
        ash = np.stack([grey * 0.50 + 26, grey * 0.48 + 24, grey * 0.48 + 25, np.full_like(grey, 255)], -1)
        ash[..., 3] = np.where(m & (ta[..., 3] > 0), 255, 0)
        ash[~m] = 0
        Image.fromarray(np.clip(ash, 0, 255).astype(np.uint8), "RGBA").save(TEX_DIR / f"trimaw_dead_{h}.png")
    Image.fromarray(np.where(rest[..., None], ga, 0).astype(np.uint8), "RGBA").save(TEX_DIR / "trimaw_glow_body.png")
    src = JAVA.read_text(encoding="utf-8")
    a = src.index("// GENERATED-START")
    b = src.index("// GENERATED-END")
    src = src[:a] + "// GENERATED-START (tools/mobs/trimaw.py)\n" + java_layer(root, tw, th) + "\n        " + src[b:]
    JAVA.write_text(src, encoding="utf-8")
    print(f"trimaw: uv rows {used}/{th}")
    tr = world_transforms(root, {})
    lowest = max(float((R @ np.array([x, y, z]) + t)[1]) for p in root.walk() if p.boxes for R, t in [tr[p.name]] for b in p.boxes
                 for x in (b.x, b.x + b.w) for y in (b.y, b.y + b.h) for z in (b.z, b.z + b.d))
    print(f"  lowest point y={lowest:.2f} (ground is 24)")
    for h in HEADS:                       # where the hitboxes belong (blocks: forward, left, up at scale 5)
        R, t = tr[f"{h}_head"]
        c = R @ np.array([0, 0, -6.5]) + t
        print(f"  {h} head centre: forward {-c[2] * 5 / 16:.2f}, left {c[0] * 5 / 16:.2f}, up {(24 - c[1]) * 5 / 16:.2f}")
    if preview:
        for name, view in (("front", (35, 12)), ("face", (0, 4)), ("side", (90, 5)), ("back", (215, 20))):
            render(root, tex, {}, view=view, size=(900, 640), scale=8.0,
                   center=np.array([0, 6, 0], float)).save(preview / f"trimaw_{name}.png")


if __name__ == "__main__":
    main()
