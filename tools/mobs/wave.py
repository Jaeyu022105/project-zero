"""The new mob wave (apart from Phase 2): summons, lifestyle, nature, dungeon and overworld mobs.

Run from the repo root:  python tools/mobs/wave.py [--preview DIR] [--only id,id]

Writes, for every mob:
- src/main/java/com/projectzero/client/wave/WaveLayers.java (whole file generated): one LayerDefinition per mob and
  the list of part paths, which the shared animator (client/wave/WaveModel.java) looks up by name.
- textures/entity/wave/<id>.png and <id>_glow.png (emissive bits), and <id>_rift.png for mobs that have a
  Rift-touched form (cracked, purple-veined).

Part names the animator understands (any may be missing):
  body; head, neck, jaw, ear_l/ear_r; leg_fl/fr/ml/mr/bl/br (quadrupeds and crabs), leg_l/leg_r (two-legged);
  arm_l/arm_r (+ hand_r); wing_l/wing_r (+ wing_l2/wing_r2 tips); tail1..N; seg1..N (bodies that undulate);
  orb1..N (things that orbit the body); lid, tongue, claw_l/claw_r, sac, mane, shell, core;
  f2_* / f3_* parts show only at summon form 2 / 3.

All designs are ours (AGENTS.md section 3): no model, name or look is copied from any game or manhwa.
"""
from __future__ import annotations

import math
import random
import sys
from pathlib import Path

import numpy as np
from PIL import Image

sys.path.insert(0, str(Path(__file__).parent))
from mobmodel import Part, pack, java_layer, render, face_regions  # noqa: E402

ROOT = Path(__file__).resolve().parents[2]
JAVA = ROOT / "src/main/java/com/projectzero/client/wave/WaveLayers.java"
TEX = ROOT / "src/main/resources/assets/projectzero/textures/entity/wave"

# material: (base, highlight, shadow, pattern, glows)
MATS = {
    # summons
    "ink": ((24, 22, 34), (70, 64, 96), (8, 8, 14), "ink", False),
    "ink_glow": ((120, 200, 255), (220, 245, 255), (60, 120, 220), "flame", True),
    "ink_gold": ((210, 170, 70), (250, 220, 130), (150, 110, 40), "metal", True),
    "paper": ((226, 216, 190), (246, 240, 222), (180, 168, 140), "paper", False),
    "spirit_fur": ((150, 200, 230), (210, 236, 252), (90, 130, 170), "fur", False),
    "spirit_glow": ((120, 230, 255), (220, 252, 255), (60, 170, 230), "flame", True),
    "ember_fur": ((180, 80, 40), (230, 130, 70), (110, 40, 20), "fur", False),
    "fire": ((255, 150, 40), (255, 230, 140), (220, 80, 20), "flame", True),
    "bark": ((92, 70, 48), (124, 98, 70), (58, 42, 28), "bark", False),
    "moss": ((70, 110, 50), (104, 146, 72), (42, 70, 30), "moss", False),
    "thorn": ((140, 120, 80), (180, 160, 112), (96, 80, 50), "smooth", False),
    "leaf": ((60, 130, 60), (100, 170, 90), (34, 84, 36), "leaf", False),
    "berry_glow": ((240, 90, 120), (255, 180, 200), (160, 40, 70), "eye", True),
    "bone": ((214, 206, 186), (238, 232, 216), (160, 150, 128), "bone", False),
    "soul_flame": ((110, 230, 200), (210, 255, 240), (50, 170, 150), "flame", True),
    "lantern_iron": ((60, 62, 68), (96, 100, 108), (34, 36, 40), "metal", False),
    "glass": ((170, 220, 240), (230, 248, 255), (110, 160, 196), "glass", False),
    "glass_glow": ((200, 240, 255), (255, 255, 255), (140, 200, 240), "glass", True),
    "moth_wing": ((222, 220, 236), (248, 246, 255), (170, 166, 196), "wing", False),
    "moth_glow": ((200, 230, 255), (250, 252, 255), (140, 180, 230), "speck", True),
    "moth_body": ((190, 180, 200), (220, 214, 230), (130, 120, 146), "fur", False),
    "echo_steel": ((70, 74, 90), (120, 126, 148), (36, 38, 50), "metal", False),
    "echo_glow": ((180, 140, 255), (240, 220, 255), (110, 70, 210), "flame", True),
    "echo_cloth": ((50, 40, 70), (80, 66, 104), (28, 22, 40), "cloth", False),
    # lifestyle
    "ox_hide": ((126, 92, 64), (158, 122, 90), (84, 60, 40), "fur", False),
    "ox_belly": ((196, 170, 136), (220, 198, 166), (150, 126, 96), "fur", False),
    "stone_plate": ((120, 118, 112), (156, 154, 146), (80, 78, 74), "rock", False),
    "horn": ((210, 196, 160), (240, 228, 196), (150, 136, 100), "smooth", False),
    "hoof": ((50, 42, 36), (80, 70, 60), (28, 24, 20), "smooth", False),
    "down": ((236, 226, 206), (252, 246, 232), (196, 182, 156), "feather", False),
    "comb_red": ((196, 60, 50), (230, 100, 86), (140, 36, 30), "smooth", False),
    "beak": ((222, 170, 60), (250, 210, 110), (170, 120, 30), "smooth", False),
    "eye_black": ((20, 18, 16), (90, 90, 90), (10, 10, 10), "eye", False),
    "wool": ((232, 228, 216), (250, 248, 240), (190, 184, 168), "wool", False),
    "burr": ((120, 100, 60), (160, 140, 90), (80, 64, 36), "speck", False),
    "goat_face": ((90, 76, 64), (120, 104, 90), (60, 50, 42), "fur", False),
    "kit_fur": ((200, 110, 50), (236, 156, 90), (140, 70, 30), "fur", False),
    "kit_white": ((240, 232, 220), (255, 250, 242), (200, 190, 176), "fur", False),
    "ember": ((255, 140, 40), (255, 220, 120), (200, 70, 20), "flame", True),
    "finch_blue": ((70, 110, 170), (110, 150, 210), (40, 70, 120), "feather", False),
    "finch_belly": ((230, 200, 150), (250, 226, 184), (190, 160, 110), "feather", False),
    "brass": ((190, 150, 70), (230, 196, 110), (130, 96, 40), "metal", False),
    "rat_fur": ((120, 104, 90), (150, 134, 118), (80, 68, 58), "fur", False),
    "pink": ((222, 150, 150), (244, 186, 186), (170, 104, 104), "smooth", False),
    "strider_hide": ((150, 120, 90), (186, 156, 122), (100, 78, 56), "fur", False),
    "saddlebag": ((110, 70, 40), (146, 100, 64), (70, 42, 22), "leather", False),
    "rope": ((190, 170, 120), (220, 204, 160), (140, 120, 80), "grain", False),
    "bell": ((210, 176, 70), (250, 220, 120), (150, 116, 30), "metal", False),
    # nature
    "doe_fur": ((150, 110, 72), (186, 146, 104), (100, 70, 44), "fur", False),
    "doe_spots": ((226, 210, 180), (246, 236, 214), (180, 160, 130), "fur", False),
    "fern": ((70, 140, 70), (110, 180, 100), (40, 90, 40), "leaf", False),
    "hare_white": ((238, 240, 246), (255, 255, 255), (196, 200, 214), "fur", False),
    "crystal": ((160, 110, 230), (220, 190, 255), (100, 60, 170), "crystal", True),
    "snail_body": ((180, 170, 150), (210, 202, 186), (130, 120, 100), "slime", False),
    "glowcap": ((120, 80, 200), (190, 150, 255), (70, 40, 140), "speck", True),
    "wader_white": ((236, 236, 232), (255, 255, 252), (196, 196, 190), "feather", False),
    "wader_leg": ((220, 120, 90), (246, 160, 130), (160, 80, 56), "smooth", False),
    "wader_black": ((40, 40, 46), (80, 80, 90), (20, 20, 24), "feather", False),
    "toad_skin": ((150, 120, 60), (190, 160, 90), (100, 76, 34), "warts", False),
    "toad_belly": ((220, 200, 150), (240, 226, 184), (180, 160, 110), "smooth", False),
    "steam": ((230, 236, 240), (255, 255, 255), (190, 200, 210), "speck", False),
    "badger_grey": ((110, 110, 110), (150, 150, 150), (70, 70, 70), "fur", False),
    "badger_white": ((236, 236, 232), (255, 255, 252), (196, 196, 190), "fur", False),
    "badger_black": ((30, 30, 32), (64, 64, 68), (14, 14, 16), "fur", False),
    "bamboo": ((140, 180, 80), (180, 214, 120), (90, 130, 50), "grain", False),
    "fin_body": ((60, 130, 150), (100, 180, 196), (30, 80, 100), "scale", False),
    "fin_glow": ((120, 255, 220), (220, 255, 246), (60, 200, 170), "flame", True),
    "wisp_petal": ((250, 180, 210), (255, 226, 240), (210, 120, 160), "petal", True),
    "wisp_core": ((255, 250, 210), (255, 255, 255), (230, 210, 140), "flame", True),
    "mote": ((200, 255, 140), (250, 255, 220), (140, 220, 80), "flame", True),
    # dungeon
    "chest_wood": ((120, 82, 46), (156, 112, 70), (76, 50, 26), "plank", False),
    "rust_iron": ((110, 80, 60), (150, 110, 84), (66, 46, 34), "metal", False),
    "chain": ((86, 88, 94), (120, 124, 130), (52, 54, 60), "chain", False),
    "maw_flesh": ((140, 40, 60), (186, 70, 90), (90, 20, 36), "slime", False),
    "tooth_crystal": ((200, 160, 255), (240, 220, 255), (140, 100, 210), "crystal", True),
    "eel_stone": ((90, 86, 80), (124, 118, 110), (56, 52, 48), "rock", False),
    "eel_fin": ((220, 120, 60), (250, 170, 100), (160, 70, 30), "fin", True),
    "hush_skin": ((40, 46, 54), (70, 78, 90), (20, 24, 30), "skin", False),
    "sculk_glow": ((40, 210, 220), (180, 255, 255), (20, 130, 150), "flame", True),
    "imp_skin": ((60, 36, 30), (100, 60, 46), (34, 18, 14), "skin", False),
    "coal": ((40, 36, 34), (70, 64, 60), (20, 18, 16), "rock", False),
    "fungus": ((170, 140, 90), (206, 180, 130), (120, 94, 56), "speck", False),
    "fungus_glow": ((210, 240, 120), (250, 255, 200), (150, 190, 70), "speck", True),
    "host_rot": ((90, 100, 84), (120, 130, 110), (56, 64, 52), "skin", False),
    "rune_stone": ((120, 124, 128), (160, 164, 168), (80, 82, 86), "rock", False),
    "rune_glow": ((90, 200, 255), (200, 240, 255), (40, 130, 220), "rune", True),
    "leech_skin": ((70, 40, 90), (110, 70, 130), (40, 20, 56), "slime", False),
    "leech_glow": ((150, 110, 255), (220, 200, 255), (90, 60, 210), "flame", True),
    # overworld
    "harpy_feather": ((96, 84, 72), (130, 116, 100), (60, 52, 44), "feather", False),
    "harpy_skin": ((200, 160, 130), (226, 190, 162), (150, 116, 90), "skin", False),
    "talon": ((40, 36, 30), (70, 64, 56), (22, 20, 16), "smooth", False),
    "prowl_fur": ((196, 160, 96), (226, 196, 130), (140, 110, 60), "spots", False),
    "prowl_dark": ((60, 46, 30), (90, 72, 50), (34, 24, 14), "fur", False),
    "eye_amber": ((240, 180, 50), (255, 230, 140), (170, 110, 20), "eye", True),
    "crab_shell": ((170, 80, 60), (210, 120, 96), (110, 46, 34), "shell", False),
    "barnacle": ((210, 206, 190), (236, 234, 222), (160, 154, 136), "speck", False),
    "crab_belly": ((226, 200, 170), (246, 226, 200), (180, 150, 120), "smooth", False),
    "skink_scale": ((80, 120, 110), (120, 160, 150), (46, 80, 72), "scale", False),
    "skink_belly": ((220, 200, 120), (246, 226, 160), (170, 150, 80), "bands", False),
    # sea depths (DESIGN §33b; Claude 2026-12-21)
    "bell_jelly": ((226, 170, 196), (250, 214, 232), (176, 116, 150), "slime", False),
    "bell_rim": ((255, 150, 190), (255, 220, 236), (220, 90, 140), "flame", True),
    "air_bubble": ((200, 236, 250), (250, 255, 255), (150, 200, 230), "glass", False),
    "ray_skin": ((44, 62, 92), (70, 92, 128), (24, 34, 54), "skin", False),
    "ray_belly": ((206, 214, 222), (236, 240, 246), (160, 170, 182), "smooth", False),
    "ray_light": ((255, 176, 70), (255, 232, 160), (220, 120, 30), "flame", True),
    "silt_mottle": ((176, 156, 112), (210, 192, 150), (120, 102, 70), "spots", False),
    "silt_belly": ((222, 210, 180), (240, 232, 210), (180, 166, 136), "smooth", False),
    "silt_tooth": ((236, 230, 210), (255, 252, 240), (190, 180, 150), "bone", False),
    "kelp_hide": ((66, 72, 40), (98, 104, 62), (38, 42, 22), "skin", False),
    "kelp_belly": ((150, 132, 86), (180, 164, 116), (106, 92, 56), "bands", False),
    "kelp_frond": ((70, 120, 46), (110, 160, 76), (40, 76, 26), "leaf", False),
    "plate_bone": ((206, 196, 170), (232, 226, 206), (150, 140, 114), "bone", False),
    "plate_fish": ((70, 84, 96), (104, 120, 134), (40, 48, 58), "scale", False),
    "plate_fin": ((96, 110, 120), (140, 156, 166), (60, 70, 80), "fin", False),
    "snuffer_shell": ((44, 40, 58), (76, 70, 96), (22, 20, 32), "shell", False),
    "snuffer_flesh": ((96, 70, 110), (130, 100, 146), (60, 40, 72), "slime", False),
    "snuffer_eye": ((190, 110, 255), (240, 210, 255), (120, 50, 210), "flame", True),
    "snuffer_spot": ((150, 90, 230), (220, 190, 255), (90, 40, 170), "speck", True),
    "rift_glow": ((170, 90, 255), (230, 200, 255), (110, 40, 210), "flame", True),
}


def paint(root: Part, tw: int, th: int, seed: int, rift: bool = False):
    rng = random.Random(seed)
    img = np.zeros((th, tw, 4), np.uint8)
    glow = np.zeros((th, tw, 4), np.uint8)

    def lerp(a, b, t):
        t = max(0.0, min(1.0, t))
        return tuple(a[i] + (b[i] - a[i]) * t for i in range(3))

    for part in root.walk():
        for b in part.boxes:
            base, hi, lo, pat, glows = MATS[b.mat]
            for fname, (u0, v0, u1, v1) in face_regions(b).items():
                iu0, iv0 = int(math.floor(u0)), int(math.floor(v0))
                iu1, iv1 = max(iu0 + 1, int(math.ceil(u1))), max(iv0 + 1, int(math.ceil(v1)))
                fw, fh = iu1 - iu0, iv1 - iv0
                side = fname in ("west", "east", "north", "south")
                for y in range(iv0, iv1):
                    for x in range(iu0, iu1):
                        if not (0 <= x < tw and 0 <= y < th):
                            continue
                        fx = (x - iu0) / max(1, fw - 1)
                        fy = (y - iv0) / max(1, fh - 1)
                        c = base
                        if fname == "top":
                            c = lerp(c, hi, 0.35)
                        elif fname == "bottom":
                            c = lerp(c, lo, 0.5)
                        elif side:
                            c = lerp(c, hi, 0.3 * (1 - fy)) if fy < 0.5 else lerp(c, lo, 0.5 * (fy - 0.5))
                        r = rng.random()
                        if pat == "fur":
                            # short strands: vertical streaks with a lighter tip row
                            if (x * 7 + y * 3) % 5 == 0:
                                c = lerp(c, lo, 0.3)
                            elif r < 0.15:
                                c = lerp(c, hi, 0.35)
                        elif pat == "spots":
                            if ((x // 2) * 5 + (y // 2) * 3) % 7 == 0:
                                c = lerp(c, (60, 44, 26), 0.75)
                            elif r < 0.12:
                                c = lerp(c, hi, 0.3)
                        elif pat == "feather":
                            row = (y - iv0) // 2
                            if ((x - iu0) + row) % 3 == 0:
                                c = lerp(c, lo, 0.25)
                            if (y - iv0) % 2 == 0:
                                c = lerp(c, hi, 0.15)
                        elif pat == "wool":
                            c = lerp(c, hi, 0.4) if (x // 2 + y // 2) % 2 == 0 else lerp(c, lo, 0.2)
                            if r < 0.06:
                                c = lerp(c, lo, 0.5)
                        elif pat == "scale":
                            row = (y - iv0) // 2
                            top = (y - iv0) % 2 == 0
                            c = lerp(c, hi, 0.3) if top else lerp(c, lo, 0.25)
                            if (((x - iu0) + (row % 2)) // 2 + row) % 5 == 0:
                                c = lerp(c, lo, 0.3)
                        elif pat == "bands":
                            c = lerp(c, lo, 0.35) if (y - iv0) % 3 == 0 else c
                        elif pat in ("rock", "bone"):
                            c = lerp(c, hi, 0.4) if r < 0.2 else lerp(c, lo, 0.4) if r > 0.82 else c
                            if pat == "rock" and (x * 3 + y * 5) % 13 == 0:
                                c = lerp(c, lo, 0.5)
                        elif pat == "bark":
                            c = lerp(c, lo, 0.45) if (x - iu0) % 3 == 0 else c
                            if r < 0.08:
                                c = lerp(c, (60, 90, 40), 0.5)     # moss flecks
                        elif pat == "moss":
                            c = lerp(c, hi, 0.4) if r < 0.3 else lerp(c, lo, 0.3) if r > 0.8 else c
                        elif pat == "leaf":
                            c = lerp(c, hi, 0.45) if (x + y) % 4 == 0 else lerp(c, lo, 0.2) if r > 0.7 else c
                        elif pat == "grain":
                            c = lerp(c, lo, 0.3) if (x + 2 * y) % 4 == 0 else c
                        elif pat == "plank":
                            c = lerp(c, lo, 0.5) if (y - iv0) % 4 == 3 else lerp(c, lo, 0.2) if (x + 3 * y) % 7 == 0 else c
                        elif pat == "metal":
                            edge = fx < 0.12 or fx > 0.88 or fy < 0.14 or fy > 0.86
                            c = lerp(c, hi, 0.45) if (edge and fy < 0.2) else lerp(c, lo, 0.3) if edge else c
                            if r < 0.04:
                                c = lerp(c, hi, 0.6)
                        elif pat == "chain":
                            c = lerp(c, hi, 0.5) if (x % 2 == 0) ^ (y % 2 == 0) else lerp(c, lo, 0.4)
                        elif pat == "flame":
                            c = hi if r < 0.35 else lerp(base, lo, 0.3) if r > 0.85 else base
                        elif pat == "ink":
                            # wet ink: dark with faint blue sheen streaks and drips at the bottom
                            c = lerp(c, hi, 0.5) if (x - y) % 6 == 0 else c
                            if fy > 0.8 and (x % 3 == 0):
                                c = lerp(c, lo, 0.6)
                        elif pat == "paper":
                            c = lerp(c, lo, 0.25) if r < 0.1 else c
                            if (y - iv0) % 3 == 1 and 0.15 < fx < 0.85 and r < 0.6:
                                c = lerp(c, (40, 36, 50), 0.55)    # brushed glyph strokes
                        elif pat == "glass":
                            c = lerp(c, hi, 0.6) if (x + y) % 5 == 0 else c
                        elif pat == "wing":
                            vein = (x - iu0) % 4 == 0 or (y - iv0) % 5 == 0
                            c = lerp(c, lo, 0.35) if vein else c
                        elif pat == "speck":
                            c = lerp(c, hi, 0.7) if r < 0.12 else lerp(c, lo, 0.3) if r > 0.9 else c
                        elif pat == "crystal":
                            c = lerp(c, hi, 0.6) if (x - iu0) == (y - iv0) % max(1, fw) or r < 0.1 else c
                        elif pat == "slime":
                            c = lerp(c, hi, 0.35 * (1 - fy)) if r < 0.6 else c
                        elif pat == "warts":
                            c = lerp(c, hi, 0.5) if r < 0.1 else lerp(c, lo, 0.4) if r > 0.92 else c
                        elif pat == "petal":
                            c = lerp(c, hi, 0.5 * (1 - fy))
                        elif pat == "fin":
                            c = lerp(c, hi, 0.5) if (x - iu0) % 2 == 0 else c
                        elif pat == "shell_plate":
                            # chitin: a lit upper rim, darker towards the lower edge, sparse pits
                            if y == iv0 and side:
                                c = lerp(c, hi, 0.55)
                            elif y == iv1 - 1 and side:
                                c = lerp(c, lo, 0.55)
                            elif (x + y) % 7 == 0 and r < 0.6:
                                c = lerp(c, hi, 0.3)
                            elif r > 0.93:
                                c = lerp(c, lo, 0.6)
                        elif pat == "shell":
                            c = lerp(c, hi, 0.4) if (x + y) % 6 < 2 else c
                            if r < 0.07:
                                c = MATS["barnacle"][0]
                        elif pat == "rune":
                            line = (x - iu0) % 4 == 1 or (y - iv0) % 4 == 2
                            c = hi if line and r < 0.7 else lerp(base, lo, 0.5)
                        elif pat == "cloth":
                            c = lerp(c, lo, 0.2) if (x + y) % 2 == 0 else c
                        elif pat == "leather":
                            c = lerp(c, lo, 0.3) if (x + 2 * y) % 6 == 0 else c
                        elif pat == "skin":
                            c = lerp(c, lo, 0.25) if (x + 2 * y) % 6 == 0 else c
                        elif pat == "eye":
                            c = hi if (fx < 0.5 and fy < 0.5) else base
                        jitter = rng.uniform(-4, 4)
                        c = tuple(int(max(0, min(255, v + jitter))) for v in c)
                        lit = glows
                        if rift and not glows and side and (x * 5 + y * 11) % 17 == 0:
                            # Rift-touched: thin glowing violet cracks through the hide
                            c = MATS["rift_glow"][1]
                            lit = True
                        img[y, x] = (*c, 255)
                        if lit:
                            glow[y, x] = (*c, 255)
    return Image.fromarray(img, "RGBA"), Image.fromarray(glow, "RGBA")


# ---------------------------------------------------------------- skeleton builders

def quad(w, h, l, leg, lw, mat, leg_mat, foot_mat, six=False, leg_inset=0.4):
    """root -> body (pivot at hip height, box above it), leg_fl/fr/bl/br (+ml/mr); feet on y=24."""
    root = Part("root")
    hip = 24 - leg
    body = root.add(Part("body", (0, hip, 0)))
    body.box(mat, -w / 2, -h, -l / 2, w, h, l)
    xs = w / 2 - lw / 2 - leg_inset
    zs = l / 2 - lw / 2 - leg_inset
    spots = [("fl", 1, -1), ("fr", -1, -1), ("bl", 1, 1), ("br", -1, 1)]
    if six:
        spots += [("ml", 1, 0), ("mr", -1, 0)]
    for name, sx, sz in spots:
        lg = root.add(Part(f"leg_{name}", (sx * xs, hip, sz * zs)))
        lg.box(leg_mat, -lw / 2, 0, -lw / 2, lw, leg - 1, lw, sx < 0)
        lg.box(foot_mat, -lw / 2 - 0.1, leg - 1, -lw / 2 - 0.2, lw + 0.2, 1, lw + 0.3, sx < 0)
    return root, body


def biped(leg, th, tw, td, arm, aw, skin, leg_mat, foot_mat, lean=0.0):
    root = Part("root")
    hip = 24 - leg
    body = root.add(Part("body", (0, hip, 0), (lean, 0, 0)))
    body.box(skin, -tw / 2, -th, -td / 2, tw, th, td)
    head = body.add(Part("head", (0, -th, 0)))
    lw = max(1.6, tw / 2 - 0.6)
    for side, s in (("l", 1), ("r", -1)):
        lg = root.add(Part(f"leg_{side}", (s * (tw / 4 + 0.2), hip, 0)))
        lg.box(leg_mat, -lw / 2, 0, -lw / 2, lw, leg - 1, lw, s < 0)
        lg.box(foot_mat, -lw / 2 - 0.2, leg - 1, -lw / 2 - 1.0, lw + 0.4, 1, lw + 1.2, s < 0)
    arms = {}
    for side, s in (("l", 1), ("r", -1)):
        a = body.add(Part(f"arm_{side}", (s * (tw / 2 + aw / 2), -th + 1.5, 0)))
        a.box(skin, -aw / 2, -1.0, -aw / 2, aw, arm, aw, s < 0)
        arms[side] = a
    return root, body, head, arms["l"], arms["r"]


def bird(w, h, l, leg, mat, belly, leg_mat):
    root = Part("root")
    hip = 24 - leg
    body = root.add(Part("body", (0, hip, 0)))
    body.box(mat, -w / 2, -h, -l / 2, w, h, l)
    body.box(belly, -w / 2 + 0.5, -h * 0.55, -l / 2 - 0.2, w - 1, h * 0.55, 0.4)
    for side, s in (("l", 1), ("r", -1)):
        lg = root.add(Part(f"leg_{side}", (s * w / 4, hip, 0.5)))
        lg.box(leg_mat, -0.5, 0, -0.5, 1, leg, 1)
        lg.box(leg_mat, -1.0, leg - 0.4, -2.0, 2, 0.4, 2.6)
        wg = body.add(Part(f"wing_{side}", (s * w / 2, -h + 0.8, -l / 2 + 1)))
        wg.box(mat, 0 if s > 0 else -0.8, 0, 0, 0.8, h * 0.75, l - 1.5, s < 0)
    return root, body


def tail_chain(parent, mat, segs, length, w, pivot, droop=0.3, prefix="tail"):
    seg, pv = parent, pivot
    for k in range(segs):
        ww = max(0.7, w - k * (w / segs) * 0.7)
        t = seg.add(Part(f"{prefix}{k + 1}", pv, (droop if k == 0 else -0.08, 0, 0)))
        t.box(mat, -ww / 2, -ww / 2, 0, ww, ww, length)
        seg, pv = t, (0, 0, length - 0.2)
    return seg


def eyes(head, x, y, z, mat="eye_black", s=0.9):
    head.box(mat, x - s / 2, y, z - 0.1, s, s, 0.2)
    head.box(mat, -x - s / 2, y, z - 0.1, s, s, 0.2, True)


# ================================================================= SUMMONS

def inkling():
    """Form 1: a palm-sized ink blot with paper-scrap ears. Form 2 (f2_) grows a shadow cloak and claws.
    Form 3 (f3_) unrolls into a brush-stroke wyrm: a long ink body with gold seal plates and a paper mane."""
    root = Part("root")
    body = root.add(Part("body", (0, 20, 0)))
    body.box("ink", -3, -6, -3, 6, 6, 6)
    body.box("ink", -2.5, -1, -2.5, 5, 1.5, 5)                    # drip skirt
    head = body.add(Part("head", (0, -6, 0)))
    head.box("ink", -2.5, -3, -2.5, 5, 3, 5)
    head.box("ink_glow", -1.8, -2.2, -2.6, 1.2, 1.2, 0.2)
    head.box("ink_glow", 0.6, -2.2, -2.6, 1.2, 1.2, 0.2, True)
    for side, s in (("l", 1), ("r", -1)):
        e = head.add(Part(f"ear_{side}", (s * 2, -3, 0), (0, 0, s * 0.4)))
        e.box("paper", -0.5, -3, -0.2, 1.2, 3, 0.4, s < 0)
    for i, (x, z) in enumerate(((2.5, -1.5), (-2.5, 1.0), (1.0, 2.5))):
        d = body.add(Part(f"orb{i + 1}", (x, -1, z)))
        d.box("ink", -0.6, 0, -0.6, 1.2, 1.4, 1.2)
    f2 = body.add(Part("f2_cloak", (0, -6, 0)))
    f2.box("ink", -4, 0, -4, 8, 5, 8)
    for side, s in (("l", 1), ("r", -1)):
        c = body.add(Part(f"f2_claw_{side}", (s * 3.5, -3, -2), (0, 0, s * 0.3)))
        c.box("ink_glow", -0.4, 0, -1.5, 0.8, 3.5, 0.8)
    f3 = body.add(Part("f3_wyrm", (0, -3, 2)))
    seg = f3
    for k in range(5):
        s = seg.add(Part(f"seg{k + 1}", (0, 0, 0 if k == 0 else 5.5), (0.1, 0, 0)))
        ww = 5 - k * 0.7
        s.box("ink", -ww / 2, -ww / 2, 0, ww, ww, 5.8)
        s.box("ink_gold", -1, -ww / 2 - 0.8, 1.5, 2, 0.8, 2.5)
        seg = s
    mane = f3.add(Part("f3_mane", (0, -3, -1)))
    for i in range(4):
        mane.box("paper", -0.2 - (i % 2) * 2 + 1, -4, i * 1.4 - 2, 0.4, 4, 1.2)
    return root


def spirit_hound():
    """A lean wolf-shaped spirit of pale blue haze with a glowing ridge and tail. Form 2 (Hearth Hound) gets ember
    patches and a smouldering collar; form 3 (Pyre Hound) a full fire mane and fire tail tip."""
    root, body = quad(6, 6, 14, 9, 2.2, "spirit_fur", "spirit_fur", "spirit_fur")
    neck = body.add(Part("neck", (0, -5, -6), (0.6, 0, 0)))
    neck.box("spirit_fur", -2.2, -4, -2, 4.4, 5, 4)
    head = neck.add(Part("head", (0, -4, -0.5), (-0.6, 0, 0)))
    head.box("spirit_fur", -3, -5, -4, 6, 5, 5)
    head.box("spirit_fur", -1.6, -3, -8, 3.2, 2.6, 4)
    head.box("spirit_glow", -2.4, -4, -4.1, 1.2, 0.8, 0.2)
    head.box("spirit_glow", 1.2, -4, -4.1, 1.2, 0.8, 0.2, True)
    jaw = head.add(Part("jaw", (0, -0.5, -4)))
    jaw.box("spirit_fur", -1.4, 0, -3.8, 2.8, 1, 3.8)
    for side, s in (("l", 1), ("r", -1)):
        e = head.add(Part(f"ear_{side}", (s * 2, -5, -1.5), (0.2, 0, s * 0.2)))
        e.box("spirit_fur", -0.8, -3, -0.5, 1.6, 3, 1.2, s < 0)
    body.box("spirit_glow", -0.6, -6.6, -6, 1.2, 0.8, 12)            # glowing ridge
    tail_chain(body, "spirit_fur", 3, 3.5, 2.2, (0, -5, 7), 0.6)
    f2 = body.add(Part("f2_collar", (0, -5, -6.5)))
    f2.box("ember", -3, -1, -1, 6, 2, 2)
    f3 = body.add(Part("f3_mane", (0, -6, -5)))
    f3.box("fire", -3.2, -3, -2, 6.4, 3.5, 6)
    f3.box("fire", -1.5, -4.5, 0, 3, 2, 3)
    return root


def bramble_golem():
    """A hunched golem of woven briar trunks, a mossy boulder in its chest, berry-light eyes. Form 2 (Thicket
    Bulwark) wears a bark shield on the left arm; form 3 (Grove Colossus) grows a young tree from its shoulders."""
    root, body, head, la, ra = biped(9, 12, 12, 7, 13, 4, "bark", "bark", "moss", 0.25)
    body.box("moss", -5, -12.5, -3.8, 10, 4, 7.6)
    core = body.add(Part("core", (0, -7, -3.6)))
    core.box("stone_plate", -2.5, -2.5, -1, 5, 5, 2)
    head.box("bark", -3, -5, -3.5, 6, 5, 6)
    head.box("moss", -3.4, -5.8, -3.6, 6.8, 1.6, 6.6)
    head.box("berry_glow", -2.2, -3.4, -3.6, 1.2, 1, 0.2)
    head.box("berry_glow", 1, -3.4, -3.6, 1.2, 1, 0.2, True)
    for arm, side in ((la, "l"), (ra, "r")):
        arm.box("thorn", -0.4, 2, -2.6, 0.8, 1.6, 0.8)
        arm.box("thorn", -0.4, 6, -2.6, 0.8, 1.6, 0.8)
        fist = arm.add(Part(f"fist_{side}", (0, 11, 0)))
        fist.box("bark", -2.6, 0, -2.6, 5.2, 3.6, 5.2, side == "r")
    sh = la.add(Part("f2_shield", (2.6, 6, 0)))
    sh.box("bark", 0, -5, -4.5, 1.4, 10, 9)
    sh.box("moss", 1.4, -3, -2, 0.4, 6, 4)
    tree = body.add(Part("f3_tree", (0, -12.5, 1)))
    tree.box("bark", -1, -9, -1, 2, 9, 2)
    tree.box("leaf", -5, -15, -5, 10, 7, 10)
    tree.box("berry_glow", 3, -12, -3, 1, 1, 1)
    return root


def lantern_choir():
    """Three (form 2: five) skull lanterns of bone and iron orbiting a hooded soul-flame; form 3 adds a halo ring."""
    root = Part("root")
    body = root.add(Part("body", (0, 12, 0)))
    body.box("echo_cloth", -3, -6, -3, 6, 10, 6)
    body.box("soul_flame", -2, -9, -2, 4, 4, 4)
    for i in range(5):
        a = i * 2 * math.pi / 5
        orb = body.add(Part(("orb" if i < 3 else "f2_orb") + str(i + 1), (math.cos(a) * 9, -4, math.sin(a) * 9)))
        orb.box("lantern_iron", -2, -0.5, -2, 4, 1, 4)
        orb.box("bone", -1.6, -3.5, -1.6, 3.2, 3, 3.2)
        orb.box("soul_flame", -0.9, -2.8, -1.7, 1.8, 1.2, 0.2)
        orb.box("lantern_iron", -0.3, -5, -0.3, 0.6, 1.5, 0.6)
    halo = body.add(Part("f3_halo", (0, -11, 0)))
    for k in range(8):
        a = k * math.pi / 4
        halo.box("soul_flame", math.cos(a) * 5 - 0.6, -0.3, math.sin(a) * 5 - 0.6, 1.2, 0.6, 1.2)
    return root


def glass_kestrel():
    """A small falcon of stained mana-glass with a bright core; form 2 (Prism Falcon) longer tail prisms,
    form 3 (Sun-glass Roc) great sweeping wings with gold edges."""
    root, body = bird(4, 4, 7, 3, "glass", "glass_glow", "talon")
    neck = body.add(Part("neck", (0, -3.5, -3)))
    neck.box("glass", -1.5, -2, -1.5, 3, 2, 3)
    head = neck.add(Part("head", (0, -2, -0.5)))
    head.box("glass", -1.8, -3, -2.5, 3.6, 3, 3.6)
    head.box("beak", -0.6, -2, -3.8, 1.2, 1.2, 1.4)
    eyes(head, 1.4, -2.4, -2.5, "glass_glow", 0.7)
    core = body.add(Part("core", (0, -2, 0)))
    core.box("glass_glow", -1, -1, -1, 2, 2, 2)
    for side, s in (("l", 1), ("r", -1)):
        w = next(c for c in body.children if c.name == f"wing_{side}")
        tip = w.add(Part(f"wing_{side}2", (0, 0, 5)))
        tip.box("glass", 0 if s > 0 else -0.6, 0, 0, 0.6, 2, 3, s < 0)
        big = w.add(Part(f"f3_wing_{side}", (0, 0, 0)))
        big.box("glass", (0 if s > 0 else -0.5), -1, -1, 0.5, 2, 1)
        big.box("ink_gold", (0.5 if s > 0 else -9.5), -0.4, -1, 9, 0.8, 6, s < 0)
    tail_chain(body, "glass", 1, 4, 2.5, (0, -3, 3.5), 0.2)
    p = body.add(Part("f2_prisms", (0, -3, 7)))
    p.box("glass_glow", -1.5, -0.3, 0, 1, 0.6, 4)
    p.box("glass_glow", 0.5, -0.3, 0, 1, 0.6, 4, True)
    return root


def mendmoth_swarm():
    """A drifting cloud of pale moths around a soft-lit cocoon; form 2 more moths and veil threads, form 3 a
    moon-moth leading the swarm."""
    root = Part("root")
    body = root.add(Part("body", (0, 14, 0)))
    body.box("moth_body", -1.5, -5, -1.5, 3, 5, 3)
    body.box("moth_glow", -1, -6, -1, 2, 1, 2)
    for i in range(8):
        a = i * 2 * math.pi / 8
        r = 5 + (i % 3) * 1.5
        name = ("orb" if i < 5 else "f2_orb") + str(i + 1)
        m = body.add(Part(name, (math.cos(a) * r, -3 - (i % 3) * 2, math.sin(a) * r)))
        m.box("moth_body", -0.4, -0.4, -1, 0.8, 0.8, 2)
        m.box("moth_wing", 0.4, -0.2, -1, 2, 0.2, 2)
        m.box("moth_wing", -2.4, -0.2, -1, 2, 0.2, 2, True)
    moon = body.add(Part("f3_moon", (0, -12, 0)))
    moon.box("moth_body", -0.8, -0.8, -2, 1.6, 1.6, 4)
    moon.box("moth_glow", 0.8, -0.3, -2.5, 5, 0.3, 5)
    moon.box("moth_glow", -5.8, -0.3, -2.5, 5, 0.3, 5, True)
    return root


def echo_knight():
    """A hollow suit of dark plate held up by violet echo-light; no face, only a light behind the visor. Form 2
    adds a torn cloak, form 3 a crown of floating blade shards."""
    root, body, head, la, ra = biped(12, 12, 9, 5, 12, 3.4, "echo_steel", "echo_steel", "echo_steel")
    body.box("echo_glow", -1, -9, -2.7, 2, 4, 0.2)
    head.box("echo_steel", -3, -7, -3, 6, 7, 6)
    head.box("echo_glow", -2.2, -4.6, -3.15, 4.4, 0.8, 0.2)
    for side, s in (("l", 1), ("r", -1)):
        pd = body.add(Part(f"pauldron_{side}", (s * 6, -12, 0), (0, 0, s * -0.2)))
        pd.box("echo_steel", -2.2, -1.2, -2.6, 4.4, 2.6, 5.2, s < 0)
    hand = ra.add(Part("hand_r", (0, 10.5, 0)))
    blade = hand.add(Part("weapon", (0, 0.5, -0.5), (1.5708, 0, 0)))
    blade.box("echo_steel", -1.6, -0.5, -0.5, 3.2, 1, 1)
    blade.box("echo_glow", -0.7, -14, -0.25, 1.4, 13.5, 0.5)
    cloak = body.add(Part("f2_cloak", (0, -12, 2.6), (0.06, 0, 0)))
    cloak.box("echo_cloth", -4.5, 0, 0, 9, 15, 0.4)
    crown = head.add(Part("f3_crown", (0, -9, 0)))
    for k in range(6):
        a = k * math.pi / 3
        crown.box("echo_glow", math.cos(a) * 4 - 0.3, -3, math.sin(a) * 4 - 0.3, 0.6, 3, 0.6)
    return root


# ================================================================= LIFESTYLE

def furrowback():
    """A low, broad six-legged ox with flat stone plates over the shoulders and a moss-green mane."""
    root, body = quad(12, 10, 20, 8, 3.2, "ox_hide", "ox_hide", "hoof", six=True)
    body.box("ox_belly", -5, -3, -9, 10, 3.2, 18)
    for i, z in enumerate((-8, -3.5)):
        plate = body.add(Part(f"shell{i + 1}" if i else "shell", (0, -10.2, z)))
        plate.box("stone_plate", -6.5, -1.6, 0, 13, 2.2, 4.4)
    mane = body.add(Part("mane", (0, -10, -9.5)))
    mane.box("moss", -2.5, -2.5, 0, 5, 3, 7)
    head = body.add(Part("head", (0, -6, -10)))
    head.box("ox_hide", -3.5, -5, -6, 7, 7, 6)
    head.box("ox_belly", -2.5, -1.6, -8, 5, 3.5, 2.5)
    eyes(head, 2.8, -3.6, -6)
    for side, s in (("l", 1), ("r", -1)):
        hn = head.add(Part(f"horn_{side}", (s * 3.5, -4, -3), (0, 0, s * -0.5)))
        hn.box("horn", 0 if s > 0 else -4, -1, -1, 4, 1.6, 1.6, s < 0)
        e = head.add(Part(f"ear_{side}", (s * 3.5, -2.5, -2), (0, 0, s * 0.6)))
        e.box("ox_hide", 0 if s > 0 else -2.4, -0.6, -0.4, 2.4, 1.2, 1.4, s < 0)
    jaw = head.add(Part("jaw", (0, 1.8, -5)))
    jaw.box("ox_belly", -2, 0, -3, 4, 1, 3)
    tail_chain(body, "ox_hide", 2, 4, 1.2, (0, -8, 10), 1.0)
    return root


def downhen():
    """A round flightless bird, mostly fluff, with a stubby fan tail and a flat red comb."""
    root, body = bird(6, 6, 7, 3, "down", "down", "beak")
    head = body.add(Part("head", (0, -5, -3)))
    head.box("down", -2, -3.5, -2.5, 4, 4, 4)
    head.box("beak", -0.8, -2, -4, 1.6, 1.2, 1.6)
    head.box("comb_red", -0.5, -5, -2, 1, 1.6, 3)
    eyes(head, 1.6, -2.8, -2.5)
    puff = body.add(Part("sac", (0, -3, 0)))
    puff.box("down", -3.6, -3.4, -3.8, 7.2, 6.8, 7.6)
    tl = body.add(Part("tail1", (0, -5, 3.5), (-0.6, 0, 0)))
    tl.box("down", -2.5, -3, 0, 5, 3.5, 1)
    return root


def burrwool():
    """A curly sheep-goat: a big crimped fleece studded with burrs, a dark goat face, short back-swept horns."""
    root, body = quad(9, 8, 13, 9, 2.4, "wool", "goat_face", "hoof")
    fleece = body.add(Part("mane", (0, 0, 0)))
    fleece.box("wool", -5.5, -9.5, -7, 11, 8, 14)
    for (x, y, z) in ((3, -9.8, -3), (-2, -9.8, 2), (5.6, -6, 1), (-5.8, -5, -4), (0, -9.8, 5)):
        fleece.box("burr", x - 0.6, y, z - 0.6, 1.2, 1.2, 1.2)
    neck = body.add(Part("neck", (0, -6, -6), (0.4, 0, 0)))
    neck.box("wool", -2.5, -4, -2, 5, 5, 4)
    head = neck.add(Part("head", (0, -4, -1), (-0.4, 0, 0)))
    head.box("goat_face", -2, -4.5, -5, 4, 5, 5)
    eyes(head, 2.05, -3.4, -4)
    head.box("goat_face", -1, -1, -6, 2, 1.6, 1.6)                   # beard
    for side, s in (("l", 1), ("r", -1)):
        hn = head.add(Part(f"horn_{side}", (s * 1.6, -4.5, -2), (0.45, s * 0.5, s * 0.2)))
        hn.box("horn", -0.6, -0.6, 0, 1.2, 1.2, 4, s < 0)
        e = head.add(Part(f"ear_{side}", (s * 2, -3, -1.5), (0, 0, s * 1.1)))
        e.box("goat_face", 0 if s > 0 else -2.4, -0.5, -0.5, 2.4, 1, 1, s < 0)
    jaw = head.add(Part("jaw", (0, 0.4, -3)))
    jaw.box("goat_face", -1.5, 0, -2, 3, 0.8, 2)
    tail_chain(body, "wool", 1, 2, 2, (0, -8, 6.5), 0.8)
    return root


def hearthkit():
    """A small fox-cat: russet fur, white chest and socks, big ears, a long tail with a glowing ember tip."""
    root, body = quad(4, 4, 9, 5, 1.6, "kit_fur", "kit_fur", "kit_white")
    body.box("kit_white", -1.6, -2, -4.6, 3.2, 2, 2)
    head = body.add(Part("head", (0, -3.5, -4.5)))
    head.box("kit_fur", -2.5, -3.5, -3.5, 5, 4, 4)
    head.box("kit_white", -1.2, -1.6, -5, 2.4, 1.6, 1.6)
    eyes(head, 1.4, -2.6, -3.5, "eye_amber", 0.8)
    for side, s in (("l", 1), ("r", -1)):
        e = head.add(Part(f"ear_{side}", (s * 1.6, -3.5, -1.5), (0, 0, s * 0.15)))
        e.box("kit_fur", -1, -3, -0.4, 2, 3, 0.8, s < 0)
    jaw = head.add(Part("jaw", (0, -0.2, -3.6)))
    jaw.box("kit_white", -0.8, 0, -1.2, 1.6, 0.6, 1.2)
    tip = tail_chain(body, "kit_fur", 3, 3, 2, (0, -3.5, 4.5), 0.2)
    tip.box("ember", -1, -1, 2, 2, 2, 1.8)
    return root


def postwing():
    """A crested courier finch with a brass slip tube on its leg and a long fork tail."""
    root, body = bird(3, 3, 5, 2, "finch_blue", "finch_belly", "talon")
    head = body.add(Part("head", (0, -2.6, -2.2)))
    head.box("finch_blue", -1.5, -2.5, -2, 3, 2.6, 3)
    head.box("beak", -0.4, -1.4, -3, 0.8, 0.8, 1.2)
    head.box("finch_blue", -0.3, -4, -0.6, 0.6, 1.6, 2.4)             # crest
    eyes(head, 1.2, -2, -2, "eye_black", 0.6)
    leg = next(c for c in root.children if c.name == "leg_l")
    leg.box("brass", -0.8, 0.5, -0.8, 1.6, 1.4, 1.6)
    tl = body.add(Part("tail1", (0, -2, 2.5), (-0.2, 0, 0)))
    tl.box("finch_blue", -1.2, -0.2, 0, 0.8, 0.4, 3.5)
    tl.box("finch_blue", 0.4, -0.2, 0, 0.8, 0.4, 3.5, True)
    return root


def granary_nibbler():
    """A fat whiskered vermin with stuffed cheek pouches and a naked pink tail."""
    root, body = quad(4, 3, 6, 2, 1.2, "rat_fur", "pink", "pink")
    head = body.add(Part("head", (0, -2, -3)))
    head.box("rat_fur", -1.6, -2.4, -3, 3.2, 2.6, 3)
    head.box("pink", -0.4, -1.4, -3.6, 0.8, 0.8, 0.6)
    sac = head.add(Part("sac", (0, -0.8, -1.6)))
    sac.box("rat_fur", -2.4, -1, -1, 4.8, 1.8, 2)
    eyes(head, 1.2, -2, -3, "eye_black", 0.6)
    for side, s in (("l", 1), ("r", -1)):
        e = head.add(Part(f"ear_{side}", (s * 1.3, -2.4, -1), (0, 0, s * 0.3)))
        e.box("pink", -0.7, -1.4, -0.2, 1.4, 1.4, 0.4, s < 0)
    tail_chain(body, "pink", 3, 2.2, 0.6, (0, -1.2, 3), -0.1)
    return root


def packstrider():
    """A tall, long-legged pack beast with a shaggy neck, a bell on a rope collar and saddlebags."""
    root, body = quad(8, 8, 14, 16, 2.4, "strider_hide", "strider_hide", "hoof")
    neck = body.add(Part("neck", (0, -6, -6), (0.9, 0, 0)))
    neck.box("strider_hide", -2, -10, -2, 4, 11, 4)
    neck.box("rope", -2.4, -2, -2.4, 4.8, 1, 4.8)
    head = neck.add(Part("head", (0, -10, 0), (-0.9, 0, 0)))
    head.box("strider_hide", -2, -3, -6, 4, 4, 7)
    eyes(head, 2.05, -2.4, -3)
    for side, s in (("l", 1), ("r", -1)):
        e = head.add(Part(f"ear_{side}", (s * 1.5, -3, 0), (0.2, 0, s * 0.3)))
        e.box("strider_hide", -0.6, -3, -0.4, 1.2, 3, 0.8, s < 0)
        bag = body.add(Part(f"bag_{side}", (s * 4, -6, 0)))
        bag.box("saddlebag", 0 if s > 0 else -2.5, 0, -4, 2.5, 5, 8, s < 0)
    bell = neck.add(Part("bell", (0, -1, -2.6)))
    bell.box("bell", -1, 0, -1, 2, 2.2, 2)
    jaw = head.add(Part("jaw", (0, 0.6, -4)))
    jaw.box("strider_hide", -1.4, 0, -2, 2.8, 0.8, 2.6)
    tail_chain(body, "strider_hide", 2, 3, 1.4, (0, -7, 7), 0.9)
    return root


# ================================================================= NATURE

def bracken_doe():
    root, body = quad(6, 6, 12, 11, 1.8, "doe_fur", "doe_fur", "hoof")
    body.box("doe_spots", -3.05, -5.5, -4, 0.1, 2, 6)
    body.box("doe_spots", 2.95, -5.5, -4, 0.1, 2, 6, True)
    neck = body.add(Part("neck", (0, -5, -5), (0.7, 0, 0)))
    neck.box("doe_fur", -1.6, -7, -1.6, 3.2, 8, 3.2)
    head = neck.add(Part("head", (0, -7, 0), (-0.7, 0, 0)))
    head.box("doe_fur", -2, -3, -5, 4, 3.5, 6)
    eyes(head, 2.05, -2.4, -2.5)
    for side, s in (("l", 1), ("r", -1)):
        e = head.add(Part(f"ear_{side}", (s * 2, -3, 0), (0, 0, s * 0.8)))
        e.box("doe_fur", 0 if s > 0 else -3, -0.8, -0.4, 3, 1.6, 0.8, s < 0)
        a = head.add(Part(f"antler_{side}", (s * 1.2, -3, -0.5), (-0.2, 0, s * 0.35)))
        a.box("fern", -0.3, -5, -0.3, 0.6, 5, 0.6)
        for k, (y, ln, dp) in enumerate(((-4.5, 2.5, 1.6), (-2.8, 2.0, 1.4))):   # fronds, tipped up past the lean
            fr = a.add(Part(f"frond_{side}{k + 1}", (0, y, 0), (0, 0, s * -0.7)))
            fr.box("fern", 0 if s > 0 else -ln, 0, -0.2, ln, 0.4, dp, s < 0)
    jaw = head.add(Part("jaw", (0, 0.4, -4)))
    jaw.box("doe_fur", -1.2, 0, -1, 2.4, 0.6, 1.6)
    tl = body.add(Part("tail1", (0, -5.5, 6), (0.5, 0, 0)))
    tl.box("doe_spots", -1, 0, 0, 2, 2.4, 1)
    return root


def shardhare():
    root, body = quad(4, 4, 6, 3, 1.4, "hare_white", "hare_white", "hare_white")
    head = body.add(Part("head", (0, -3.5, -3)))
    head.box("hare_white", -1.6, -3, -2.6, 3.2, 3, 3)
    eyes(head, 1.65, -2.2, -1.6, "eye_black", 0.6)
    for side, s in (("l", 1), ("r", -1)):
        e = head.add(Part(f"ear_{side}", (s * 0.9, -3, 0), (-0.2, 0, s * 0.15)))
        e.box("hare_white", -0.6, -4, -0.3, 1.2, 4, 0.6, s < 0)
        e.box("crystal", -0.5, -6, -0.25, 1, 2, 0.5, s < 0)
    jaw = head.add(Part("jaw", (0, -0.2, -2)))
    jaw.box("hare_white", -0.7, 0, -0.8, 1.4, 0.5, 1)
    tl = body.add(Part("tail1", (0, -3, 3)))
    tl.box("hare_white", -1, -1, 0, 2, 2, 1.4)
    return root


def glowshell_snail():
    root = Part("root")
    body = root.add(Part("body", (0, 24, 0)))
    body.box("snail_body", -2.5, -3, -6, 5, 3, 12)
    shell = body.add(Part("shell", (0, -3, 1)))
    shell.box("glowcap", -4, -8, -3.5, 8, 8, 7)
    shell.box("snail_body", -3, -5, -4, 6, 4, 0.5)
    head = body.add(Part("head", (0, -2, -6)))
    head.box("snail_body", -2, -2.6, -2, 4, 3, 2)
    for side, s in (("l", 1), ("r", -1)):
        e = head.add(Part(f"ear_{side}", (s * 1.2, -2.6, -1), (-0.3, 0, s * 0.25)))
        e.box("snail_body", -0.3, -4, -0.3, 0.6, 4, 0.6, s < 0)
        e.box("glowcap", -0.5, -5, -0.5, 1, 1, 1, s < 0)
    seg = body.add(Part("seg1", (0, -1, 6)))
    seg.box("snail_body", -2, -2, 0, 4, 2, 3)
    return root


def stiltwader():
    root, body = bird(5, 5, 9, 14, "wader_white", "wader_white", "wader_leg")
    neck = body.add(Part("neck", (0, -4.5, -4), (0.4, 0, 0)))
    neck.box("wader_white", -1, -8, -1, 2, 9, 2)
    head = neck.add(Part("head", (0, -8, 0), (-0.4, 0, 0)))
    head.box("wader_white", -1.4, -2.4, -2, 2.8, 2.6, 3)
    head.box("wader_black", -1.45, -2.6, -0.8, 2.9, 0.8, 2)
    head.box("wader_leg", -0.4, -1.4, -6.5, 0.8, 0.8, 4.5)
    eyes(head, 1.2, -1.8, -2, "eye_black", 0.5)
    for side in ("l", "r"):
        w = next(c for c in body.children if c.name == f"wing_{side}")
        w.box("wader_black", 0 if side == "l" else -0.8, 2.6, 5.5, 0.8, 1, 2, side == "r")
    tl = body.add(Part("tail1", (0, -4, 4.5), (-0.3, 0, 0)))
    tl.box("wader_black", -1.5, -0.5, 0, 3, 1, 2)
    return root


def steam_toad():
    root, body = quad(8, 5, 8, 3, 2.2, "toad_skin", "toad_skin", "toad_skin")
    body.box("toad_belly", -3.5, -1.5, -4.2, 7, 1.6, 8)
    head = body.add(Part("head", (0, -3, -4)))
    head.box("toad_skin", -4, -3, -3.5, 8, 3.5, 4)
    for side, s in (("l", 1), ("r", -1)):
        head.box("toad_skin", s * 2.4 - 1.1, -4.2, -2.5, 2.2, 1.6, 2.2, s < 0)
        head.box("eye_amber", s * 2.4 - 0.8, -4, -2.7, 1.6, 1, 0.2, s < 0)
    jaw = head.add(Part("jaw", (0, 0.4, -1)))
    jaw.box("toad_belly", -3.6, 0, -2.6, 7.2, 1, 3)
    sac = head.add(Part("sac", (0, 1, -1.5)))
    sac.box("toad_belly", -2.5, 0, -2, 5, 2.4, 3.4)
    vent = body.add(Part("mane", (0, -5, 0)))
    for x, z in ((-2, -1), (1.5, 1.5), (0, -2.5)):
        vent.box("steam", x - 0.6, -0.6, z - 0.6, 1.2, 0.6, 1.2)
    return root


def shoot_badger():
    root, body = quad(7, 5, 11, 3, 2.2, "badger_grey", "badger_black", "badger_black")
    head = body.add(Part("head", (0, -3, -5.5)))
    head.box("badger_white", -2.5, -3.5, -4, 5, 4, 4)
    head.box("badger_black", -2.55, -3.6, -3.5, 1.4, 4.1, 3)
    head.box("badger_black", 1.15, -3.6, -3.5, 1.4, 4.1, 3, True)
    head.box("badger_white", -1, -1.6, -5.6, 2, 1.6, 1.8)
    eyes(head, 1.85, -2.4, -4, "eye_black", 0.6)
    for side, s in (("l", 1), ("r", -1)):
        e = head.add(Part(f"ear_{side}", (s * 2, -3.5, -1)))
        e.box("badger_white", -0.6, -1, -0.3, 1.2, 1, 0.6, s < 0)
    jaw = head.add(Part("jaw", (0, -0.2, -4)))
    jaw.box("badger_white", -0.9, 0, -1.4, 1.8, 0.6, 1.4)
    bam = jaw.add(Part("f2_shoot", (0, 0.2, -1.4), (0, 0, 1.5708)))
    bam.box("bamboo", -0.4, -3, -0.4, 0.8, 6, 0.8)
    tl = body.add(Part("tail1", (0, -4, 5.5), (0.4, 0, 0)))
    tl.box("badger_grey", -1, -1, 0, 2, 2, 2)
    return root


def glimmerfin():
    root = Part("root")
    body = root.add(Part("body", (0, 22, 0)))
    body.box("fin_body", -1.2, -2.5, -3, 2.4, 3, 5)
    body.box("fin_glow", -0.2, -4, -1.5, 0.4, 1.5, 3)
    head = body.add(Part("head", (0, -1, -3)))
    head.box("fin_body", -1, -1.4, -2, 2, 2.4, 2)
    eyes(head, 1.05, -1, -1.5, "fin_glow", 0.5)
    seg = body.add(Part("seg1", (0, -1, 2)))
    seg.box("fin_body", -0.8, -1.2, 0, 1.6, 2, 2)
    t = seg.add(Part("seg2", (0, 0, 2)))
    t.box("fin_glow", -0.2, -2, 0, 0.4, 4, 2)
    for side, s in (("l", 1), ("r", -1)):
        f = body.add(Part(f"wing_{side}", (s * 1.2, -0.5, -1), (0, 0, s * 0.6)))
        f.box("fin_glow", 0 if s > 0 else -1.8, 0, 0, 1.8, 0.2, 1.6, s < 0)
    return root


def petal_wisp():
    root = Part("root")
    body = root.add(Part("body", (0, 16, 0)))
    body.box("wisp_core", -1.5, -3, -1.5, 3, 3, 3)
    for side, s in (("l", 1), ("r", -1)):
        w = body.add(Part(f"wing_{side}", (s * 1.5, -2, 0)))
        w.box("wisp_petal", 0 if s > 0 else -4, -0.1, -2, 4, 0.2, 3, s < 0)
        w2 = body.add(Part(f"wing_{side}2", (s * 1.5, -1, 0.5), (0, 0.6 * s, 0)))
        w2.box("wisp_petal", 0 if s > 0 else -3, -0.1, -1, 3, 0.2, 2.5, s < 0)
    for i in range(3):
        a = i * 2 * math.pi / 3
        o = body.add(Part(f"orb{i + 1}", (math.cos(a) * 3.5, -1.5, math.sin(a) * 3.5)))
        o.box("wisp_petal", -0.4, -0.4, -0.4, 0.8, 0.8, 0.8)
    return root


def driftmote():
    root = Part("root")
    body = root.add(Part("body", (0, 14, 0)))
    body.box("mote", -0.5, -0.5, -0.5, 1, 1, 1)
    rng = random.Random(4)
    for i in range(7):
        o = body.add(Part(f"orb{i + 1}", (rng.uniform(-5, 5), rng.uniform(-4, 3), rng.uniform(-5, 5))))
        o.box("mote", -0.4, -0.4, -0.4, 0.8, 0.8, 0.8)
    return root


# ================================================================= DUNGEON

def coffer_maw():
    """A gate chest that is not a chest: rusted-chain legs, a fleshy tongue, crystal teeth along the lid."""
    root = Part("root")
    body = root.add(Part("body", (0, 18, 0)))
    body.box("chest_wood", -7, -6, -7, 14, 6, 14)
    body.box("rust_iron", -7.2, -6.2, -1, 14.4, 6.4, 2)
    body.box("maw_flesh", -6, -6.2, -6, 12, 0.4, 12)
    lid = body.add(Part("lid", (0, -6, 7)))
    lid.box("chest_wood", -7, -5, -14, 14, 5, 14)
    lid.box("rust_iron", -1, -5.2, -14.4, 2, 3, 1)                    # the lock that breathes
    for k in range(6):
        lid.box("tooth_crystal", -6 + k * 2.3, 0, -13.5, 1, 1.6, 1)
        body.box("tooth_crystal", -6 + k * 2.3 + 1, -7.4, -6.6, 1, 1.4, 1)
    tongue = body.add(Part("tongue", (0, -6, -2)))
    tongue.box("maw_flesh", -1.5, -0.6, -8, 3, 1.2, 8)
    for name, sx, sz in (("fl", 1, -1), ("fr", -1, -1), ("bl", 1, 1), ("br", -1, 1), ("ml", 1, 0), ("mr", -1, 0)):
        lg = root.add(Part(f"leg_{name}", (sx * 6, 18, sz * 5)))
        lg.box("chain", -0.8, 0, -0.8, 1.6, 6, 1.6, sx < 0)
    return root


def delve_eel():
    """A stone-skinned eel that swims through rock; only the hot orange dorsal fin breaks the floor."""
    root = Part("root")
    body = root.add(Part("body", (0, 20, 0)))
    body.box("eel_stone", -3, -4, -4, 6, 5, 8)
    body.box("eel_fin", -0.3, -9, -3, 0.6, 5, 6)
    head = body.add(Part("head", (0, -2, -4)))
    head.box("eel_stone", -3, -3, -6, 6, 4, 6)
    head.box("tooth_crystal", -2.5, 0.5, -6, 5, 0.6, 0.6)
    eyes(head, 2.5, -2.5, -5, "eye_amber", 0.8)
    jaw = head.add(Part("jaw", (0, 1, -1)))
    jaw.box("eel_stone", -2.6, 0, -5, 5.2, 1.4, 5)
    tail_chain(body, "eel_stone", 4, 5, 4.5, (0, -1.5, 4), 0.0, "seg")
    return root


def hushfang():
    """An eyeless sculk hound: bare dark hide, huge flared ear-membranes, glowing seams along the ribs."""
    root, body = quad(7, 7, 15, 10, 2.4, "hush_skin", "hush_skin", "talon")
    for z in (-5, -2, 1):
        body.box("sculk_glow", -3.55, -6, z, 0.1, 4, 0.8)
        body.box("sculk_glow", 3.45, -6, z, 0.1, 4, 0.8, True)
    neck = body.add(Part("neck", (0, -5, -7), (0.4, 0, 0)))
    neck.box("hush_skin", -2.2, -4, -2, 4.4, 5, 4)
    head = neck.add(Part("head", (0, -3.5, -1), (-0.4, 0, 0)))
    head.box("hush_skin", -3, -4, -6, 6, 5, 7)
    head.box("tooth_crystal", -2.5, 0.6, -6, 5, 0.8, 0.6)
    jaw = head.add(Part("jaw", (0, 0.8, -1)))
    jaw.box("hush_skin", -2.6, 0, -5, 5.2, 1.4, 5)
    for side, s in (("l", 1), ("r", -1)):
        e = head.add(Part(f"ear_{side}", (s * 3, -3, -1), (0, s * -0.3, s * 0.5)))
        e.box("hush_skin", 0 if s > 0 else -0.4, -5, -2, 0.4, 6, 5, s < 0)
        e.box("sculk_glow", 0.4 if s > 0 else -0.5, -4, -1, 0.1, 4, 3, s < 0)
    tail_chain(body, "hush_skin", 3, 4, 2, (0, -6, 7.5), 0.3)
    return root


def cinderling():
    """A knee-high ember imp: coal-crusted skin, a burning crack for a mouth, a hot coal carried in one hand."""
    root, body, head, la, ra = biped(4, 5, 5, 3.5, 5, 1.6, "imp_skin", "imp_skin", "coal", 0.2)
    body.box("coal", -2.7, -5.2, 1, 5.4, 3, 1)
    head.box("imp_skin", -2.5, -4.5, -2.5, 5, 4.5, 5)
    head.box("fire", -1.5, -1.6, -2.6, 3, 0.6, 0.2)
    head.box("fire", -1.6, -3.4, -2.6, 1, 0.8, 0.2)
    head.box("fire", 0.6, -3.4, -2.6, 1, 0.8, 0.2, True)
    for side, s in (("l", 1), ("r", -1)):
        hn = head.add(Part(f"ear_{side}", (s * 2, -4.5, 0), (0, 0, s * 0.4)))
        hn.box("coal", -0.5, -2.2, -0.5, 1, 2.2, 1, s < 0)
    hand = ra.add(Part("hand_r", (0, 4, 0)))
    hand.box("fire", -1, 0, -1, 2, 2, 2)
    tail_chain(body, "imp_skin", 2, 2.5, 1, (0, -1, 1.7), 0.5)
    return root


def rotspinner():
    """A pale fungus that rides a fallen gate monster's body; the host is slumped and stitched with mycelium."""
    root, body, head, la, ra = biped(11, 11, 8, 4.5, 11, 2.8, "host_rot", "host_rot", "host_rot", 0.45)
    head.box("host_rot", -3, -6, -3, 6, 6, 6)
    head.box("fungus_glow", -2.2, -4, -3.1, 1, 0.8, 0.2)
    shell = body.add(Part("shell", (0, -11, 2), (0.3, 0, 0)))          # the fungus on its back: cut it off
    shell.box("fungus", -4.5, -4, 0, 9, 9, 4)
    shell.box("fungus", -6, -6, 1, 12, 2.5, 3)
    shell.box("fungus_glow", -2.5, -8, 1.5, 5, 2.5, 2)
    for i, (x, y) in enumerate(((-3, 1), (2.5, 3), (-1, 5))):
        st = shell.add(Part(f"orb{i + 1}", (x, y, 4)))
        st.box("fungus_glow", -0.4, -0.4, 0, 0.8, 0.8, 2.5)
    for arm in (la, ra):
        arm.box("fungus", -1.6, 6, -1.6, 3.2, 2, 3.2)
    return root


def glyph_warden():
    """A construct of floating carved rune slabs around a bright rune core; when struck it falls apart and
    rebuilds unless the core breaks."""
    root, body, head, la, ra = biped(12, 13, 11, 6, 13, 4.5, "rune_stone", "rune_stone", "rune_stone")
    core = body.add(Part("core", (0, -7, -4)))
    core.box("rune_glow", -2, -2, -2, 4, 4, 4)
    body.box("rune_glow", -4, -12, -3.1, 8, 0.6, 0.2)
    head.box("rune_stone", -3.5, -6, -3.5, 7, 6, 7)
    head.box("rune_glow", -2.5, -3.5, -3.6, 5, 1, 0.2)
    for side, s in (("l", 1), ("r", -1)):
        sl = body.add(Part(f"shell_{side}", (s * 7.5, -13, 0), (0, 0, s * -0.2)))
        sl.box("rune_stone", -2.4, -2, -3.5, 4.8, 4, 7, s < 0)
        sl.box("rune_glow", -1, -2.1, -1, 2, 0.2, 2, s < 0)
    for arm, side in ((la, "l"), (ra, "r")):
        fist = arm.add(Part(f"fist_{side}", (0, 11.5, 0)))
        fist.box("rune_stone", -3, 0, -3, 6, 4.5, 6, side == "r")
        fist.box("rune_glow", -1, 2, -3.1, 2, 2, 0.2, side == "r")
    return root


def riftleech():
    """A floating, segmented mana leech with a round sucker mouth of crystal hooks and glowing gill slits."""
    root = Part("root")
    body = root.add(Part("body", (0, 14, 0)))
    body.box("leech_skin", -3, -3, -3, 6, 6, 6)
    body.box("leech_glow", -3.05, -2, -1, 0.1, 3, 0.6)
    body.box("leech_glow", 2.95, -2, -1, 0.1, 3, 0.6, True)
    head = body.add(Part("head", (0, 0, -3)))
    head.box("leech_skin", -3.5, -3.5, -3, 7, 7, 3)
    head.box("leech_glow", -2, -2, -3.1, 4, 4, 0.2)
    for k in range(6):
        a = k * math.pi / 3
        head.box("tooth_crystal", math.cos(a) * 2.6 - 0.4, math.sin(a) * 2.6 - 0.4, -3.6, 0.8, 0.8, 0.8)
    jaw = head.add(Part("jaw", (0, 0, -3)))
    jaw.box("leech_skin", -2.5, -2.5, -0.6, 5, 5, 0.6)
    tail_chain(body, "leech_skin", 4, 3.5, 5.5, (0, 0, 3), 0.0, "seg")
    return root


# ================================================================= OVERWORLD

def cliffcaller_harpy():
    """A gaunt winged hunter: feathered arms that are its wings, bird legs with black talons, a crest of quills."""
    root, body, head, la, ra = biped(12, 11, 7, 4, 4, 2.2, "harpy_skin", "harpy_feather", "talon", 0.2)
    body.box("harpy_feather", -3.8, -11, -2.2, 7.6, 6, 4.4)
    head.box("harpy_skin", -3, -6.5, -3, 6, 6.5, 6)
    head.box("harpy_feather", -3.4, -7.4, -2.4, 6.8, 2.4, 6.6)
    head.box("harpy_feather", -0.6, -10, -1, 1.2, 3, 5)
    eyes(head, 1.6, -4, -3, "eye_amber", 1.0)
    for side, s in (("l", 1), ("r", -1)):
        w = body.add(Part(f"wing_{side}", (s * 3.8, -10, 0), (0, 0, s * -0.3)))
        w.box("harpy_feather", 0 if s > 0 else -11, -0.5, -1.5, 11, 1, 3, s < 0)
        w.box("harpy_feather", (1 if s > 0 else -10), 0.5, -1, 9, 8, 0.6, s < 0)
        tip = w.add(Part(f"wing_{side}2", (s * 11, 0, 0)))
        tip.box("harpy_feather", 0 if s > 0 else -7, -0.4, -1, 7, 0.8, 2, s < 0)
        tip.box("harpy_feather", 0 if s > 0 else -7, 0.4, -0.8, 7, 9, 0.5, s < 0)
        tip.box("talon", (6 if s > 0 else -7), -1, -0.5, 1, 2, 1, s < 0)
    tl = body.add(Part("tail1", (0, -2, 2.2), (0.6, 0, 0)))
    tl.box("harpy_feather", -2.5, 0, 0, 5, 0.6, 6)
    return root


def duskprowler():
    """A big spotted savanna cat, heavy-shouldered, with a short dark mane and amber eyes."""
    root, body = quad(7, 7, 16, 9, 2.6, "prowl_fur", "prowl_fur", "prowl_dark")
    mane = body.add(Part("mane", (0, -7, -7)))
    mane.box("prowl_dark", -3.8, -0.8, 0, 7.6, 2.6, 5)
    head = body.add(Part("head", (0, -5, -8)))
    head.box("prowl_fur", -3, -4.5, -5, 6, 5, 5)
    head.box("prowl_fur", -1.6, -2.2, -6.6, 3.2, 2.2, 1.8)
    head.box("eye_amber", -2.4, -3.6, -5.1, 1.4, 0.8, 0.2)
    head.box("eye_amber", 1, -3.6, -5.1, 1.4, 0.8, 0.2, True)
    for side, s in (("l", 1), ("r", -1)):
        e = head.add(Part(f"ear_{side}", (s * 2.2, -4.5, -2)))
        e.box("prowl_dark", -0.8, -1.6, -0.4, 1.6, 1.6, 0.8, s < 0)
    jaw = head.add(Part("jaw", (0, 0.2, -4)))
    jaw.box("prowl_fur", -1.6, 0, -2.4, 3.2, 1.2, 2.4)
    tail_chain(body, "prowl_fur", 4, 3.2, 1.6, (0, -6, 8), 0.7)
    return root


def brine_scuttler():
    """A cart-sized crab under a barnacle-crusted shell, with one great crusher claw and one cutter."""
    root = Part("root")
    body = root.add(Part("body", (0, 18, 0)))
    body.box("crab_belly", -7, -3, -5, 14, 3, 10)
    shell = body.add(Part("shell", (0, -3, 0)))
    shell.box("crab_shell", -9, -5, -7, 18, 5, 14)
    shell.box("barnacle", -4, -6, -2, 3, 1.2, 3)
    shell.box("barnacle", 3, -6, 1, 2.4, 1, 2.4)
    head = body.add(Part("head", (0, -3, -7)))
    for side, s in (("l", 1), ("r", -1)):
        st = head.add(Part(f"ear_{side}", (s * 2.5, 0, 0), (-0.2, 0, 0)))
        st.box("crab_shell", -0.5, -4, -0.5, 1, 4, 1, s < 0)
        st.box("eye_black", -0.8, -5.2, -0.8, 1.6, 1.4, 1.6, s < 0)
        cw = body.add(Part(f"claw_{side}", (s * 8, -2, -6), (0, s * 0.4, 0)))
        big = 1.4 if s > 0 else 1.0
        cw.box("crab_shell", -2 * big, -2 * big, -7 * big, 4 * big, 4 * big, 7 * big, s < 0)
        pin = cw.add(Part(f"pincer_{side}", (0, -2 * big, -7 * big)))
        pin.box("crab_shell", -1.5 * big, 0, -4 * big, 3 * big, 1.6 * big, 4 * big, s < 0)
    for name, sx, sz in (("fl", 1, -1), ("fr", -1, -1), ("ml", 1, 0), ("mr", -1, 0), ("bl", 1, 1), ("br", -1, 1)):
        lg = root.add(Part(f"leg_{name}", (sx * 8, 17, sz * 4), (0, 0, sx * -0.6)))
        lg.box("crab_shell", -1, 0, -1, 2, 8, 2, sx < 0)
    return root


def vent_skink():
    """A long, low lizard with sinter-white bands and a throat that swells before it spits scalding water."""
    root, body = quad(6, 4, 14, 3, 1.8, "skink_scale", "skink_scale", "talon", leg_inset=0.2)
    body.box("skink_belly", -2.8, -1, -6.5, 5.6, 1.1, 13)
    head = body.add(Part("head", (0, -2, -7)))
    head.box("skink_scale", -2.5, -2.6, -5, 5, 3, 5)
    eyes(head, 2.55, -2, -3.5, "eye_amber", 0.8)
    sac = head.add(Part("sac", (0, 0.4, -2)))
    sac.box("skink_belly", -1.8, 0, -1.8, 3.6, 1.6, 3.6)
    jaw = head.add(Part("jaw", (0, 0.4, -1)))
    jaw.box("skink_belly", -2, 0, -4, 4, 0.8, 4)
    tail_chain(body, "skink_scale", 4, 4, 3, (0, -2, 7), 0.0)
    return root


# ================================================================= SEA DEPTHS (DESIGN §33b)

def puffbell():
    """A slow glassy bell-jelly with an air bubble trapped inside and pale pink lights round its rim."""
    root = Part("root")
    body = root.add(Part("body", (0, 14, 0)))
    body.box("bell_jelly", -5, -7, -5, 10, 6, 10)
    body.box("bell_jelly", -4, -8.5, -4, 8, 1.5, 8)
    body.box("bell_jelly", -2.5, -9.4, -2.5, 5, 1, 5)
    for k in range(8):                                             # rim lights
        a = k * math.pi / 4
        body.box("bell_rim", math.cos(a) * 4.6 - 0.6, -1.4, math.sin(a) * 4.6 - 0.6, 1.2, 1, 1.2)
    core = body.add(Part("core", (0, -4.5, 0)))                    # the trapped air bubble
    core.box("air_bubble", -2, -2, -2, 4, 4, 4)
    for k in range(6):                                             # trailing tentacles
        a = k * math.pi / 3 + 0.3
        t = body.add(Part(f"tail{k + 1}", (math.cos(a) * 3.2, -1, math.sin(a) * 3.2)))
        t.box("bell_jelly", -0.35, 0, -0.35, 0.7, 7 + (k % 3) * 1.5, 0.7)
        t.box("bell_rim", -0.4, 6 + (k % 3) * 1.5, -0.4, 0.8, 0.8, 0.8)
    return root


def lanternray():
    """A manta-like ray, dusk-blue above and pale below, two rows of soft amber lights along its wing edges."""
    root = Part("root")
    body = root.add(Part("body", (0, 20, 0)))
    body.box("ray_skin", -5, -3, -7, 10, 3, 14)
    body.box("ray_belly", -4.5, -0.2, -6.5, 9, 0.4, 13)
    head = body.add(Part("head", (0, -1.5, -7)))
    head.box("ray_skin", -4, -1.4, -2, 8, 2.4, 2)
    for side, s in (("l", 1), ("r", -1)):
        lobe = head.add(Part(f"ear_{side}", (s * 3.3, 0, -2), (0.2, 0, 0)))
        lobe.box("ray_skin", -0.7, -0.6, -3, 1.4, 1.2, 3, s < 0)
    eyes(head, 3.2, -1.2, -1.9, "ray_light", 0.8)
    for side, s in (("l", 1), ("r", -1)):
        w = body.add(Part(f"wing_{side}", (s * 5, -1.5, 0)))
        x0 = 0 if s > 0 else -10
        w.box("ray_skin", x0, -0.8, -5, 10, 1.6, 10, s < 0)
        w.box("ray_belly", x0, 0.75, -4.5, 10, 0.3, 9, s < 0)
        for k in range(4):                                         # two rows of lights near the edge
            w.box("ray_light", (1.5 + k * 2.1) * s - 0.4, -0.9, -4.2 + k * 1.2, 0.8, 0.2, 0.8)
            w.box("ray_light", (2.5 + k * 2.1) * s - 0.4, -0.9, -1.4 + k * 1.2, 0.8, 0.2, 0.8)
        w2 = w.add(Part(f"wing_{side}2", (s * 10, 0, 0)))
        w2.box("ray_skin", 0 if s > 0 else -5, -0.5, -3, 5, 1, 6, s < 0)
        w2.box("ray_light", 2 * s - 0.4, -0.6, -1, 0.8, 0.2, 0.8)
    tail_chain(body, "ray_skin", 4, 4.5, 1.4, (0, -1.5, 7), 0.0)
    return root


def silt_snapper():
    """A flat, sand-mottled fish-lizard with a wide hinge jaw; buried, only its eyes show above the sand."""
    root = Part("root")
    body = root.add(Part("body", (0, 21, 0)))
    body.box("silt_mottle", -5, -3.5, -6, 10, 3.5, 12)
    body.box("silt_belly", -4.5, -0.3, -5.5, 9, 0.6, 11)
    body.box("silt_mottle", -1, -4.5, -4, 2, 1, 8)                 # low dorsal ridge
    head = body.add(Part("head", (0, -1.5, -6)))
    head.box("silt_mottle", -5.5, -2.5, -6, 11, 2.5, 6)
    head.box("silt_tooth", -5, 0, -5.8, 10, 0.6, 0.6)
    for side, s in (("l", 1), ("r", -1)):                          # eyes on top, like a buried ambusher
        head.box("silt_mottle", s * 3 - 1, -3.6, -4, 2, 1.2, 2, s < 0)
        head.box("eye_amber", s * 3 - 0.6, -3.9, -3.6, 1.2, 0.5, 1.2, s < 0)
    jaw = head.add(Part("jaw", (0, 0, 0)))
    jaw.box("silt_belly", -5.4, 0, -6, 10.8, 1.4, 6)
    jaw.box("silt_tooth", -5, -0.5, -5.8, 10, 0.6, 0.6)
    for name, sx, sz in (("fl", 1, -1), ("fr", -1, -1), ("bl", 1, 1), ("br", -1, 1)):
        lg = root.add(Part(f"leg_{name}", (sx * 5, 21, sz * 3.5), (0, 0, sx * -0.9)))
        lg.box("silt_mottle", -1, 0, -1.5, 2, 3, 3, sx < 0)
    tail_chain(body, "silt_mottle", 3, 4, 3.5, (0, -1.8, 6), 0.0, "seg")
    return root


def kelpwarden():
    """A long-necked seal-eel, dark kelp-brown with banded belly and frond-like fins down its tail."""
    root = Part("root")
    body = root.add(Part("body", (0, 18, 0)))
    body.box("kelp_hide", -5, -8, -9, 10, 9, 18)
    body.box("kelp_belly", -4, 0.5, -8, 8, 1, 16)
    body.box("kelp_frond", -0.5, -10, -6, 1, 2.5, 12)
    neck = body.add(Part("neck", (0, -5, -9), (-0.5, 0, 0)))
    neck.box("kelp_hide", -2.5, -2.5, -9, 5, 5, 9)
    neck.box("kelp_frond", -0.4, -4.5, -8, 0.8, 2, 7)
    head = neck.add(Part("head", (0, 0, -9), (0.5, 0, 0)))
    head.box("kelp_hide", -3, -3, -6, 6, 4.5, 6)
    head.box("kelp_hide", -2, -2, -9, 4, 2.5, 3)                   # long snout
    eyes(head, 2.5, -2.4, -5, "eye_black", 1.0)
    for side, s in (("l", 1), ("r", -1)):
        wh = head.add(Part(f"ear_{side}", (s * 1.8, -0.5, -8.5), (0, s * 0.7, 0)))
        wh.box("kelp_frond", -0.2, 0, -0.2, 0.4, 0.4, 4, s < 0)    # whisker-fronds
    jaw = head.add(Part("jaw", (0, 1.5, -1)))
    jaw.box("kelp_belly", -2, 0, -8, 4, 1.2, 8)
    for side, s in (("l", 1), ("r", -1)):
        f = body.add(Part(f"wing_{side}", (s * 5, -2, -5), (0, 0, s * 0.5)))
        f.box("kelp_hide", 0 if s > 0 else -6, -0.5, -2, 6, 1, 5, s < 0)
    seg = tail_chain(body, "kelp_hide", 4, 5, 7, (0, -4, 9), 0.05, "seg")
    seg.box("kelp_frond", -0.4, -5, 0, 0.8, 10, 6)                # frond tail fluke
    return root


def platehead():
    """A heavy fish under an overlapping bone helmet, slate scales and a short fan tail."""
    root = Part("root")
    body = root.add(Part("body", (0, 18, 0)))
    body.box("plate_fish", -6, -12, -8, 12, 13, 18)
    body.box("plate_fin", -0.5, -16, -3, 1, 4, 9)
    head = body.add(Part("head", (0, -5, -8)))
    head.box("plate_fish", -5.5, -6, -6, 11, 11, 6)
    for k in range(3):                                             # overlapping helm plates, front plate biggest
        head.box("plate_bone", -6.5 + k * 0.4, -7.5 + k * 1.2, -7.5 + k * 2.6, 13 - k * 0.8, 6 - k * 0.6, 3)
    head.box("plate_bone", -6.5, -2, -7.8, 13, 5, 1.5)
    eyes(head, 4.5, -0.5, -6.2, "eye_amber", 1.2)
    jaw = head.add(Part("jaw", (0, 4, -3)))
    jaw.box("plate_fish", -4.5, 0, -4, 9, 2.5, 5)
    for side, s in (("l", 1), ("r", -1)):
        f = body.add(Part(f"wing_{side}", (s * 6, -3, -3), (0, 0, s * 0.6)))
        f.box("plate_fin", 0 if s > 0 else -5, -0.4, 0, 5, 0.8, 5, s < 0)
    seg = tail_chain(body, "plate_fish", 2, 5, 9, (0, -6, 10), 0.0, "seg")
    seg.box("plate_fin", -0.5, -7, 3, 1, 14, 5)                  # fan tail
    return root


def lampsnuffer():
    """Six arms under a dark crab-shell back speckled violet, and one slit eye that glows before it pulses."""
    root = Part("root")
    body = root.add(Part("body", (0, 14, 0)))
    body.box("snuffer_flesh", -7, -5, -7, 14, 6, 14)
    shell = body.add(Part("shell", (0, -5, 0)))
    shell.box("snuffer_shell", -10, -5, -9, 20, 5, 18)
    shell.box("snuffer_shell", -7, -7, -6, 14, 2, 12)
    for (x, z) in ((-6, -4), (5, -2), (-3, 4), (6, 5), (0, -6)):
        shell.box("snuffer_spot", x - 0.6, -5.4 if abs(x) > 4 else -7.4, z - 0.6, 1.2, 0.4, 1.2)
    head = body.add(Part("head", (0, -2, -7)))
    head.box("snuffer_shell", -6, -3, -3, 12, 5, 3)
    core = head.add(Part("core", (0, -0.5, -3.1)))               # the slit eye
    core.box("snuffer_eye", -4, -0.6, -0.2, 8, 1.2, 0.4)
    for name, sx, sz in (("fl", 1, -1), ("fr", -1, -1), ("ml", 1, 0), ("mr", -1, 0), ("bl", 1, 1), ("br", -1, 1)):
        lg = root.add(Part(f"leg_{name}", (sx * 6, 15, sz * 5), (sz * 0.25, 0, sx * -0.35)))
        lg.box("snuffer_flesh", -1.2, 0, -1.2, 2.4, 6, 2.4, sx < 0)
        tip = lg.add(Part(f"tip_{name}", (0, 6, 0), (0, 0, sx * 0.5)))
        tip.box("snuffer_flesh", -0.8, 0, -0.8, 1.6, 5, 1.6, sx < 0)
        tip.box("snuffer_spot", -0.9, 4, -0.9, 1.8, 1, 1.8, sx < 0)
    return root


# ================================================================= table

# id, builder, texture size, rift variant?, preview scale, preview centre y
MOBS = [
    ("inkling", inkling, (64, 64), False, 14, 14),
    ("spirit_hound", spirit_hound, (64, 64), False, 11, 12),
    ("bramble_golem", bramble_golem, (128, 128), False, 7, 6),
    ("lantern_choir", lantern_choir, (64, 64), False, 8, 8),
    ("glass_kestrel", glass_kestrel, (64, 64), False, 12, 16),
    ("mendmoth_swarm", mendmoth_swarm, (64, 64), False, 10, 10),
    ("echo_knight", echo_knight, (128, 128), False, 8, 6),
    ("furrowback", furrowback, (128, 128), False, 7, 12),
    ("downhen", downhen, (64, 64), False, 14, 18),
    ("burrwool", burrwool, (64, 64), False, 11, 14),
    ("hearthkit", hearthkit, (64, 64), False, 16, 18),
    ("postwing", postwing, (32, 32), False, 22, 20),
    ("granary_nibbler", granary_nibbler, (32, 32), False, 22, 20),
    ("packstrider", packstrider, (64, 64), False, 7, 6),
    ("bracken_doe", bracken_doe, (64, 64), True, 9, 8),
    ("shardhare", shardhare, (32, 32), True, 18, 18),
    ("glowshell_snail", glowshell_snail, (64, 64), True, 14, 18),
    ("stiltwader", stiltwader, (64, 64), True, 9, 6),
    ("steam_toad", steam_toad, (64, 64), True, 14, 18),
    ("shoot_badger", shoot_badger, (64, 64), True, 14, 18),
    ("glimmerfin", glimmerfin, (32, 32), False, 22, 20),
    ("petal_wisp", petal_wisp, (32, 32), False, 20, 14),
    ("driftmote", driftmote, (16, 16), False, 20, 12),
    ("coffer_maw", coffer_maw, (128, 128), False, 9, 14),
    ("delve_eel", delve_eel, (64, 64), False, 8, 16),
    ("hushfang", hushfang, (64, 64), False, 9, 10),
    ("cinderling", cinderling, (32, 32), False, 18, 18),
    ("rotspinner", rotspinner, (64, 64), False, 9, 8),
    ("glyph_warden", glyph_warden, (128, 128), False, 7, 4),
    ("riftleech", riftleech, (64, 64), False, 9, 14),
    ("cliffcaller_harpy", cliffcaller_harpy, (128, 128), False, 6, 6),
    ("duskprowler", duskprowler, (64, 64), False, 9, 10),
    ("brine_scuttler", brine_scuttler, (128, 128), False, 7, 14),
    ("vent_skink", vent_skink, (64, 64), False, 10, 18),
    ("puffbell", puffbell, (64, 64), False, 14, 10),
    ("lanternray", lanternray, (64, 64), False, 9, 18),
    ("silt_snapper", silt_snapper, (64, 64), False, 11, 18),
    ("kelpwarden", kelpwarden, (64, 64), False, 7, 12),
    ("platehead", platehead, (128, 64), False, 7, 10),
    ("lampsnuffer", lampsnuffer, (128, 64), False, 7, 10),
]


def paths(root: Part):
    out = []

    def rec(p, prefix):
        for c in p.children:
            path = prefix + c.name
            out.append(path)
            rec(c, path + "/")

    rec(root, "")
    return out


def camel(mid):
    return "".join(w.capitalize() for w in mid.split("_"))


def write_java(entries):
    methods, names = [], []
    for mid, root, tw, th in entries:
        body = java_layer(root, tw, th, indent="        ")
        methods.append(f"    public static LayerDefinition {mid}() {{\n{body}\n    }}\n")
        ps = ", ".join(f'"{p}"' for p in paths(root))
        names.append(f'        PATHS.put("{mid}", new String[]{{{ps}}});')
    src = f"""package com.projectzero.client.wave;

import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;

import java.util.HashMap;
import java.util.Map;

/**
 * GENERATED by tools/mobs/wave.py: do not edit by hand; change the builders there and re-run it.
 * One body layer per mob of the new mob wave, plus every part's path so {{@link WaveModel}} can find parts by name.
 */
public final class WaveLayers {{
    private WaveLayers() {{}}

    /** Part paths ("body/head/jaw") per mob id. */
    public static final Map<String, String[]> PATHS = new HashMap<>();

    static {{
{chr(10).join(names)}
    }}

{chr(10).join(methods)}}}
"""
    JAVA.parent.mkdir(parents=True, exist_ok=True)
    JAVA.write_text(src, encoding="utf-8")


def main():
    preview = None
    if "--preview" in sys.argv:
        preview = Path(sys.argv[sys.argv.index("--preview") + 1])
        preview.mkdir(parents=True, exist_ok=True)
    only = None
    if "--only" in sys.argv:
        only = set(sys.argv[sys.argv.index("--only") + 1].split(","))
    TEX.mkdir(parents=True, exist_ok=True)
    # The §33e land and sky myth beasts live in their own file and join the list here, after every older mob,
    # so the older mobs keep their paint seeds.
    sys.modules.setdefault("wave", sys.modules[__name__])
    import myth_beasts
    if myth_beasts.MOBS[0] not in MOBS:
        MOBS.extend(myth_beasts.MOBS)
    import den_beasts   # the den gates' monsters (§9d), last for the same reason
    if den_beasts.MOBS[0] not in MOBS:
        MOBS.extend(den_beasts.MOBS)
    import den_beasts_2   # and the second four gates' (§9e)
    if den_beasts_2.MOBS[0] not in MOBS:
        MOBS.extend(den_beasts_2.MOBS)
    import den_beasts_3   # and the third four gates' (§9f)
    if den_beasts_3.MOBS[0] not in MOBS:
        MOBS.extend(den_beasts_3.MOBS)
    import den_beasts_4   # and the fourth ones' (§9g)
    if den_beasts_4.MOBS[0] not in MOBS:
        MOBS.extend(den_beasts_4.MOBS)
    import den_beasts_5   # and the Pyrehold's demons (§9h)
    if den_beasts_5.MOBS[0] not in MOBS:
        MOBS.extend(den_beasts_5.MOBS)
    import den_beasts_6   # what a skipped Daily Rite sends (§24c)
    if den_beasts_6.MOBS[0] not in MOBS:
        MOBS.extend(den_beasts_6.MOBS)
    entries = []
    for i, (mid, build, (tw, th), rift, scale, cy) in enumerate(MOBS):
        root = build()
        while True:   # grow the texture until every box's UVs fit
            try:
                used = pack(root, tw, th)
                break
            except SystemExit:
                tw, th = (tw * 2, th) if tw <= th else (tw, th * 2)
        entries.append((mid, root, tw, th))
        if only and mid not in only:
            continue
        tex, glow = paint(root, tw, th, 900 + i)
        tex.save(TEX / f"{mid}.png")
        glow.save(TEX / f"{mid}_glow.png")
        if rift:
            rt, rg = paint(root, tw, th, 900 + i, rift=True)
            rt.save(TEX / f"{mid}_rift.png")
            rg.save(TEX / f"{mid}_rift_glow.png")
        print(f"{mid}: uv rows {used}/{th}, {sum(1 for _ in root.walk()) - 1} parts")
        if preview:
            for name, view in (("front", (35, 15)), ("side", (90, 5))):
                render(root, tex, {}, view=view, size=(500, 500), scale=scale,
                       center=np.array([0, cy, 0], float)).save(preview / f"{mid}_{name}.png")
    write_java(entries)


if __name__ == "__main__":
    main()
