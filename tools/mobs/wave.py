"""The new mob wave (apart from Phase 2): summons, lifestyle, nature, dungeon and overworld mobs.

Run from the repo root:  python tools/mobs/wave.py [--preview DIR] [--only id,id]

Writes, for every mob:
- src/main/java/com/projectzero/client/wave/WaveLayers.java and WaveMeshes1..N.java (whole files generated): one
  LayerDefinition per mob and the list of part paths, which the shared animator (client/wave/WaveModel.java) looks up
  by name.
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
import re
import sys
from pathlib import Path

import numpy as np
from PIL import Image

sys.path.insert(0, str(Path(__file__).parent))
import joints  # noqa: E402
from mobmodel import Part, pack, java_layer, render, face_regions  # noqa: E402
import anatomy as A  # noqa: E402
from anatomy import kid, sb, lock  # noqa: E402

ROOT = Path(__file__).resolve().parents[2]
JAVA = ROOT / "src/main/java/com/projectzero/client/wave/WaveLayers.java"
TEX = ROOT / "src/main/resources/assets/projectzero/textures/entity/wave"
DETAIL = re.compile(r"(?:d|blink)\d+")

# material: (base, highlight, shadow, pattern, glows)
MATS = {
    # faces, shared by every mob
    "socket": ((18, 14, 16), (32, 26, 28), (8, 6, 8), "smooth", False),
    "lip": ((44, 32, 34), (68, 52, 54), (24, 17, 19), "smooth", False),
    "nose": ((50, 38, 40), (94, 76, 78), (26, 19, 21), "smooth", False),
    "mouth": ((138, 54, 60), (178, 86, 88), (84, 28, 36), "skin", False),
    "tongue_pink": ((186, 92, 98), (220, 130, 130), (128, 54, 62), "skin", False),
    "tooth": ((226, 218, 196), (248, 242, 226), (170, 160, 134), "smooth", False),
    "claw": ((64, 56, 54), (110, 100, 96), (32, 27, 28), "smooth", False),
    "glint": ((250, 252, 255), (255, 255, 255), (210, 220, 235), "smooth", False),
    "eye_amber2": ((214, 160, 60), (250, 216, 130), (150, 100, 24), "eye", False),
    "vine": ((66, 84, 42), (100, 122, 62), (38, 50, 26), "bark", False),
    "ink_wash": ((58, 56, 84), (110, 108, 146), (28, 26, 44), "ink", False),
    "glowcap_dk": ((88, 58, 158), (146, 110, 214), (50, 30, 104), "speck", True),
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
                        if pat == "fur" or pat == "spots":
                            # overlapping locks of hair: each lock is lit along its middle and ends in a dark point
                            lx, ly = x - iu0, y - iv0
                            row = (ly + (2 if (lx // 3) % 2 else 0)) // 5
                            down = (ly + (2 if (lx // 3) % 2 else 0)) % 5
                            mid = lx % 3 == 1
                            shade = ((lx // 3) * 7 + row * 5) % 4
                            if down == 4:
                                c = lerp(c, lo, 0.75 if mid else 0.45)
                            elif down == 3 and not mid:
                                c = lerp(c, lo, 0.6)
                            elif mid:
                                c = lerp(c, hi, 0.42 - down * 0.08)
                            c = lerp(c, hi, 0.14) if shade == 0 else lerp(c, lo, 0.18) if shade == 3 else c
                            if pat == "spots" and ((lx // 2) * 5 + (ly // 2) * 3 + iu0) % 7 == 0:
                                c = lerp(c, (60, 44, 26), 0.75)
                        elif pat == "feather":
                            # one vane: a pale shaft down the middle, slanting barbs, a dark rim at the end
                            lx, ly = x - iu0, y - iv0
                            if fw > 2 and lx == fw // 2:
                                c = lerp(c, hi, 0.45)
                            elif (ly + abs(lx - fw // 2)) % 3 == 0:
                                c = lerp(c, lo, 0.32)
                            elif r < 0.2:
                                c = lerp(c, hi, 0.2)
                            if side and fh > 2 and y == iv1 - 1:
                                c = lerp(c, lo, 0.6)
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


# ---------------------------------------------------------------- full-detail skeletons (option C level, HANDOFF 2026-12-24)

FACE = {"socket": "socket", "lip": "lip", "nose": "nose", "tooth": "tooth", "mouth": "mouth", "tongue": "tongue_pink"}


def dk(mat, k=0.45):
    """A darker version of a material, registered on first use: undercoat, tips, brows."""
    name = f"{mat}-dk"
    if name not in MATS:
        b, h, l, pat, g = MATS[mat]
        mix = lambda a, c: tuple(int(a[i] + (c[i] - a[i]) * k) for i in range(3))     # noqa: E731
        MATS[name] = (mix(b, l), mix(h, b), tuple(int(v * 0.75) for v in l), pat, g)
    return name


def face(mat, dark=None, **kw):
    return {**FACE, "fur": mat, "dark": dark or dk(mat), **kw}


def soft_eye(head, s, at, w, h, mat, rim, yaw=0.5):
    """A calm animal's eye: dark rim, no scowl."""
    e = A.eye(head, s, at, w, h, (rim, mat), yaw=yaw, tilt=0.05)
    sb(e, "glint", s, -w * 0.32, -h * 0.4, -0.75, w * 0.28, h * 0.28, 0.2)
    return e


FRONT = ((0.36, 0.46), (-0.30, 0.38), (0.12, 0.16))
HIND = ((-0.46, 0.42), (0.68, 0.34), (-0.18, 0.24))


def beast(w, h, l, leg, lw, mat, dark, belly, foot, style="paw", six=False, coat=None, inset=0.2, lower=None, deep=1.0, claw="claw",
          thigh=1.0, toes=4, ridge=None, rump=0.94):
    """root -> body (pivot at hip height) and bent legs leg_fl/fr/bl/br (+ml/mr), feet on y=24. The trunk has a deep
    chest, a waist and a haunch; coat = (rows, count, length) lays hair over the flanks."""
    root = Part("root")
    hip = 24 - leg
    body = root.add(Part("body", (0, hip, 0)))
    body.box(mat, -w / 2, -h, -l / 2, w, h + 0.6 * deep, l * 0.40)
    body.box(mat, -w * 0.45, -h * 0.97, -l * 0.14, w * 0.90, h * 0.90, l * 0.34)
    body.box(mat, -w * 0.5 * rump - 0.1, -h * 1.02, l * 0.12, w * rump + 0.2, h * 0.98, l * 0.36)
    body.box(mat, -w * 0.36, -h * 0.9, l * 0.44, w * 0.72, h * 0.72, l * 0.08)
    body.box(belly, -w * 0.36, -0.2, -l * 0.46, w * 0.72, 1.0 * deep + 0.2, l * 0.40)
    body.box(belly, -w * 0.32, -h * 0.12, -l * 0.08, w * 0.64, h * 0.12 + 0.3, l * 0.36)
    if coat:
        rows, n, ln = coat
        A.coat(body, mat, w / 2, [-h * 0.78 + i * h * 0.58 / max(1, rows - 1) for i in range(rows)] if rows > 1 else [-h * 0.4],
               (-l * 0.42, l * 0.40, n), ln, l / n * 1.05, max(0.5, w * 0.09), lean=0.65, out=0.16, tip=dark)
        for r in range(rows):                                                 # chest and rump, so no side is a bare box
            for i in range(3):
                x, y = (i - 1 + (0.25 if r % 2 else -0.05)) * w * 0.27, -h * 0.74 + r * h * 0.52 / max(1, rows - 1)
                lock(body, mat, (x, y, -l / 2 + 0.1), (-0.13, 0, (1 - i) * 0.1), w * 0.33, ln * (0.8 + 0.16 * ((i * 2 + r) % 3)), max(0.5, w * 0.08), dark)
                if r < 2:
                    lock(body, mat, (x * 0.8, y, l * 0.5), (0.2, 0, (1 - i) * 0.1), w * 0.28, ln * 0.8, max(0.5, w * 0.08), dark)
    if ridge:
        A.ridge(body, ridge, -h, (-l * 0.40, l * 0.36, max(4, round(l / 2.2))), h * 0.32, w * 0.2, w * 0.13, lean=-1.0, fan=0.3, cols=2)
    lower = lower or mat
    xs, zs, up = w / 2 - lw / 2 - inset, l / 2 - lw * 0.75, h * 0.30
    fh = {"paw": max(0.7, lw * 0.42), "hoof": lw * 0.75, "solid": lw * 0.75, "claw": max(0.6, lw * 0.36)}[style]
    spots = [("fl", 1, -1), ("fr", -1, -1), ("bl", 1, 1), ("br", -1, 1)]
    if six:
        spots += [("ml", 1, 0), ("mr", -1, 0)]
    for name, s, zz in spots:
        back = zz > 0
        t = (1.7 if back else 1.35) * thigh
        a = HIND if back else FRONT
        p = A.named_leg(root, (f"leg_{name}",), (s * xs, hip - up, zz * zs), s, leg + up - fh,
                        [(a[0][0], a[0][1], lw * t, lw * t * 0.72, lw * t * (1.3 if back else 1.15), lw * t * 0.8, mat),
                         (a[1][0], a[1][1], lw * 1.0, lw * 0.72, lw * 1.1, lw * 0.74, lower),
                         (a[2][0], a[2][1], lw * 0.7, lw * 0.74, lw * 0.74, lw * 0.78, lower)])
        if coat:
            lock(p[0], dark, (0, (leg + up) * 0.16, lw * t * 0.42), (0.7, 0, 0), lw * 0.8, (leg + up) * 0.24, lw * 0.35)
        f = p[-1]
        if style == "paw":
            A.paw(f, s, lw * 1.2, lw * 1.35, foot, foot, claw, toes=toes, h=fh, cl=lw * 0.34)
        elif style == "claw":
            A.paw(f, s, lw * 1.25, lw * 1.6, foot, foot, claw, toes=toes, h=fh, cl=lw * 0.5)
        else:
            A.hoof(f, s, lw * 1.05, foot, foot, h=fh, cloven=style == "hoof")
    return root, body


def sprawl_leg(root, name, s, at, out, yaw, lw, mat, dark, claw="claw", toes=3, prefix="leg_", floor=24.0, mitten=1.0):
    """A lizard's or toad's leg: elbow out to the side, forearm straight down, spread toes."""
    y = at[1]
    drop = floor - y - lw * 0.45
    p = A.insect_leg(root, (f"{prefix}{name}",), (s * at[0], y, at[2]), s, yaw,
                     [(out, lw * 1.25, 0.12, mat), (max(0.6, drop - out * 0.12), lw, 1.25, mat)])
    f = kid(p[-1], (s * max(0.6, drop - out * 0.12), 0, 0), (0, 0, -s * 1.37))
    f = kid(f, (0, 0, 0), (0, -s * yaw - s * 0.45, 0))
    sb(p[1], dark, s, -lw * 0.55, -lw * 0.6, -lw * 0.6, lw * 0.9, lw * 1.2, lw * 1.2)
    A.paw(f, s, lw * 1.5 * mitten, lw * 1.7 * mitten, mat, mat, claw, toes=toes, h=lw * 0.45, cl=lw * 0.45)
    return p[0]


def fowl(w, h, l, leg, mat, dark, belly, leg_mat, claw="claw", flight=None, tips=None, toe=1.0, lw=0.8, rows=3, puff=0.0):
    """root -> body (pivot at the hips) with leg_l/r and folded wing_l/r hanging down the flanks. A rounded trunk with
    a pigeon breast, shingled breast feathers, wings in coverts and long flights, backward ankles and real toes."""
    root = Part("root")
    hip = 24 - leg
    flight = flight or dark
    body = root.add(Part("body", (0, hip, 0)))
    body.box(mat, -w * 0.5, -h * 0.95, -l * 0.36, w, h * 0.9, l * 0.62)
    body.box(mat, -w * 0.38, -h * 1.05, -l * 0.30, w * 0.76, h * 1.1, l * 0.56)
    body.box(belly, -w * 0.40, -h * 0.82, -l * 0.50, w * 0.80, h * 0.72, l * 0.22)
    body.box(mat, -w * 0.34, -h * 0.92, l * 0.22, w * 0.68, h * 0.66, l * 0.22)
    for r in range(rows):                                                     # breast feathers, shingled
        n = 3 + r % 2
        for i in range(n):
            o = i - (n - 1) / 2
            lock(body, belly if (i + r) % 3 else mat, (o * w * 0.24, -h * 0.82 + r * h * 0.24, -l * 0.47 + abs(o) * w * 0.05),
                 (-0.30 + r * 0.22, 0, -o * 0.12), w * 0.27, h * (0.40 + puff), w * 0.11)
    for i in range(3):                                                        # back feathers
        for o in (-0.22, 0.22):
            lock(body, dark if i % 2 else mat, (o * w, -h * 1.02 + i * h * 0.03, -l * 0.26 + i * l * 0.2), (1.32, 0, 0), w * 0.42, l * 0.34, w * 0.1)
    for side, s in (("l", 1), ("r", -1)):
        p = A.named_leg(root, (f"leg_{side}",), (s * w * 0.24, hip - h * 0.18, l * 0.02), s, leg + h * 0.18,
                        [(-0.45, 0.34, w * 0.30, w * 0.2, w * 0.36, w * 0.22, belly), (0.55, 0.30, lw * 1.05, lw, lw * 1.05, lw, leg_mat),
                         (-0.22, 0.36, lw, lw * 0.9, lw, lw * 0.9, leg_mat)])
        A.bird_foot(p[-1], s, w * 0.42 * toe, leg_mat, claw, w=lw * 0.85)
        wg = body.add(Part(f"wing_{side}", (s * w * 0.5, -h * 0.86, -l * 0.30)))
        t = max(0.35, w * 0.09)
        sb(wg, mat, s, -t * 0.3, -t, -t, t * 1.8, h * 0.34, l * 0.34)          # shoulder
        for i in range(3):                                                    # coverts
            q = kid(wg, (s * t * 1.1, h * (0.02 + i * 0.15), l * 0.03 + i * 0.2), (-0.10 - i * 0.05, 0, 0))
            sb(q, mat if i != 1 else dark, s, -t * 0.4, 0, 0, t * 0.8, h * 0.22, l * (0.34 + i * 0.05))
        for i in range(5):                                                    # flights: the lowest is the longest
            q = kid(wg, (s * t * (0.55 - i * 0.05), h * (0.10 + i * 0.115), l * 0.10), (-0.22 - i * 0.02, 0, 0))
            k = l * (0.50 + i * 0.07)
            sb(q, flight, s, -t * 0.3, 0, 0, t * 0.6, h * 0.17, k * 0.72)
            sb(q, tips or flight, s, -t * 0.25, h * 0.03, k * 0.70, t * 0.5, h * 0.11, k * 0.30)
    return root, body


def feather_tail(body, at, rot, mats, n, l, w, spread=0.16, name="tail1"):
    t = body.add(Part(name, at, rot))
    for i in range(n):
        o = i - (n - 1) / 2
        q = kid(t, (o * w * 0.35, abs(o) * 0.12, 0), (0, o * spread, 0))
        k = l * (1.0 - 0.07 * abs(o))
        q.box(mats[0], -w * 0.45, -0.18, 0, w * 0.9, 0.36, k * 0.75)
        q.box(mats[1], -w * 0.3, -0.15, k * 0.72, w * 0.6, 0.3, k * 0.28)
    for i in range(max(2, n - 2)):
        o = i - (max(2, n - 2) - 1) / 2
        q = kid(t, (o * w * 0.4, -0.35, -0.2), (0, o * spread, 0))
        q.box(mats[0], -w * 0.45, -0.2, 0, w * 0.9, 0.4, l * 0.4)
    return t


def bird_head(head, mat, belly, beak, w, bl, eye_mat="eye_black", hook=0.0, bw=None, bh=None, rim=None, scowl=False):
    """Rounded skull at the pivot, two-part beak with nostrils, eyes set to the sides but seen from the front."""
    bw, bh = bw or w * 0.34, bh or w * 0.30
    head.box(mat, -w / 2, -w * 0.92, -w * 0.52, w, w * 0.88, w)
    head.box(mat, -w * 0.38, -w * 1.06, -w * 0.38, w * 0.76, w * 0.3, w * 0.76)
    head.box(belly, -w * 0.36, -w * 0.36, -w * 0.62, w * 0.72, w * 0.36, w * 0.5)
    y = -w * 0.56
    head.box(beak, -bw / 2, y, -w * 0.5 - bl * 0.55, bw, bh * 0.62, bl * 0.6)
    head.box(beak, -bw * 0.33, y + bh * 0.08, -w * 0.5 - bl, bw * 0.66, bh * 0.5, bl * 0.5)
    if hook:
        head.box(beak, -bw * 0.25, y + bh * 0.2, -w * 0.5 - bl - 0.15, bw * 0.5, bh * 0.4 + hook, bw * 0.5)
    for s in (1, -1):
        sb(head, "socket", s, bw * 0.18, y + bh * 0.12, -w * 0.5 - bl * 0.45, bw * 0.4, bh * 0.16, bl * 0.14)
        if scowl:
            A.eye(head, s, (w * 0.30, -w * 0.62, -w * 0.50), w * 0.24, w * 0.18, (rim or "socket", eye_mat), yaw=0.75, tilt=0.25, brow=dk(mat))
        else:
            soft_eye(head, s, (w * 0.32, -w * 0.60, -w * 0.46), w * 0.20, w * 0.20, eye_mat, rim or dk(mat), yaw=0.85)
        lock(head, mat, (s * w * 0.42, -w * 0.55, w * 0.1), (0.75, 0, s * -0.3), w * 0.3, w * 0.5, w * 0.16)
    jaw = head.add(Part("jaw", (0, y + bh * 0.62, -w * 0.42)))
    jaw.box(beak, -bw * 0.42, 0, -bl * 0.62, bw * 0.84, bh * 0.32, bl * 0.66)
    jaw.box(beak, -bw * 0.28, 0, -bl * 0.86, bw * 0.56, bh * 0.26, bl * 0.4)
    jaw.box("tongue_pink", -bw * 0.18, -0.06, -bl * 0.6, bw * 0.36, 0.12, bl * 0.5)
    return jaw


def fur_tail(parent, mat, dark, segs, length, w, pivot, rot=(0.3,), tip=None, n=5, prefix="tail"):
    """A chain of hairy tail segments; rot is the rest bend of each joint (the last value repeats)."""
    seg, pv = parent, pivot
    for k in range(segs):
        t = seg.add(Part(f"{prefix}{k + 1}", pv, (rot[min(k, len(rot) - 1)], 0, 0)))
        ww = w * (1.0 if k < segs - 1 else 0.85) * (0.8 if k == 0 else 1.0)
        A.bushy(t, mat, ww, length, tip=tip if tip and k == segs - 1 else dark, n=n)
        seg, pv = t, (0, 0, length - 0.2)
    return seg


def scale_tail(parent, mat, dark, belly, segs, length, w, pivot, rot=(0.0,), prefix="tail", spike=0.35, end=None, taper=0.75, hw=1.0):
    """A chain of scaly segments with a paler underside and a keel of scutes."""
    seg, pv = parent, pivot
    for k in range(segs):
        ww = max(0.8, w * (1 - k / segs * taper))
        t = seg.add(Part(f"{prefix}{k + 1}", pv, (rot[min(k, len(rot) - 1)], 0, 0)))
        t.box(mat, -ww * 0.42, -ww * 0.5 * hw, -0.1, ww * 0.84, ww * hw, length + 0.2)
        t.box(mat, -ww * 0.5, -ww * 0.32 * hw, 0.1, ww, ww * 0.64 * hw, length - 0.2)
        t.box(belly, -ww * 0.32, ww * 0.42 * hw, 0.1, ww * 0.64, ww * 0.14, length - 0.2)
        if dark:
            A.scutes(t, dark, -ww * 0.48 * hw, (length * 0.2, length * 0.8, max(1, round(length / 1.8))), ww * 0.4, ww * 0.12, spike=ww * spike, tipmat=dark)
        seg, pv = t, (0, 0, length - 0.2)
    if end:
        A.shard(seg, end, (0, 0, length - 0.4), (-1.5, 0, 0), max(0.6, ww * 0.6), length * 0.6)
    return seg


def person(leg, th, tw, td, arm, aw, skin, lower=None, lean=0.0, lw=None, stoop=(-0.10, 0.16)):
    """root -> body, leg_l/r; body -> head, arm_l/r, all bent a little at rest. Returns the parts and, for each limb,
    its last upright part (wrist / ankle) to hang a hand or foot on."""
    root = Part("root")
    hip = 24 - leg
    lower = lower or skin
    body = root.add(Part("body", (0, hip, 0), (lean, 0, 0)))
    body.box(skin, -tw * 0.46, -th * 0.30, -td * 0.42, tw * 0.92, th * 0.30 + 0.4, td * 0.84)
    body.box(skin, -tw * 0.40, -th * 0.60, -td * 0.40, tw * 0.80, th * 0.34, td * 0.80)
    body.box(skin, -tw * 0.5, -th, -td * 0.5, tw, th * 0.48, td)
    head = body.add(Part("head", (0, -th, 0)))
    lw = lw or max(1.6, tw / 2 - 0.8)
    ends = {}
    for side, s in (("l", 1), ("r", -1)):
        p = A.named_leg(root, (f"leg_{side}",), (s * (tw / 4 + 0.2), hip, 0), s, leg,
                        [(stoop[0], 0.5, lw * 1.12, lw * 0.86, lw * 1.2, lw * 0.95, lower), (stoop[1], 0.5, lw * 0.9, lw * 0.66, lw * 0.98, lw * 0.68, lower)])
        ends[f"leg_{side}"], ends[f"shin_{side}"] = p[-1], p[1]
        p = A.named_leg(body, (f"arm_{side}",), (s * (tw / 2 + aw / 2), -th + 1.5, 0), s, arm - 1.0,
                        [(0.14, 0.5, aw * 1.05, aw * 0.82, aw * 1.1, aw * 0.85, skin), (-0.24, 0.5, aw * 0.9, aw * 0.7, aw * 0.92, aw * 0.7, skin)])
        p[0].box(skin, -aw * 0.58, -1.1, -aw * 0.6, aw * 1.16, aw * 0.8 + 0.6, aw * 1.2, s < 0)
        ends[f"arm_{side}"], ends[f"fore_{side}"] = p[-1], p[1]
    return root, body, head, ends


# ================================================================= SUMMONS

def inkling():
    """Form 1: a palm-sized ink blot with paper-scrap ears, wet and dripping. Form 2 (f2_) grows a shadow cloak and
    claws. Form 3 (f3_) unrolls into a brush-stroke wyrm: a long ink body with gold seal plates and a paper mane."""
    root = Part("root")
    body = root.add(Part("body", (0, 20, 0)))
    body.box("ink", -2.4, -5.8, -2.4, 4.8, 6.2, 4.8)
    body.box("ink", -3.0, -4.8, -2.2, 6.0, 4.4, 4.4)
    body.box("ink", -2.2, -4.8, -3.0, 4.4, 4.4, 6.0)
    for i in range(10):                                                       # a skirt of drips, each running down its own way
        a = i * 2 * math.pi / 10
        l = 2.2 + (i * 7 % 5) * 0.5
        lock(body, "ink", (math.sin(a) * 2.5, -1.8, math.cos(a) * 2.5), (math.cos(a) * 0.22, 0, -math.sin(a) * 0.22), 1.5, l, 0.9)
    for i in range(6):                                                        # brush strokes swept round the body
        a = i * math.pi / 3 + 0.3
        q = kid(body, (math.sin(a) * 2.7, -3.2 + 0.5 * (i % 3), math.cos(a) * 2.7), (0, a, 0.5))
        q.box("ink_wash", -1.2, -0.3, -0.2, 2.4, 0.6, 0.6)
    head = body.add(Part("head", (0, -6, 0)))
    head.box("ink", -2.5, -2.8, -2.2, 5, 3.2, 4.6)
    head.box("ink", -2.0, -3.4, -1.8, 4, 0.9, 3.8)
    head.box("ink", -2.0, -2.4, -2.7, 4, 2.4, 0.8)
    for s in (1, -1):
        A.eye(head, s, (1.15, -1.5, -2.7), 1.25, 1.35, ("ink_wash", "ink_glow"), yaw=0.2, tilt=0.12, slit="ink")
        lock(head, "ink", (s * 1.2, -3.2, 0.2), (-0.7, 0, s * 0.5), 0.9, 2.0, 0.6, up=True)
    head.box("ink_glow", -0.5, -0.35, -2.85, 1.0, 0.25, 0.3)
    for side, s in (("l", 1), ("r", -1)):
        e = head.add(Part(f"ear_{side}", (s * 1.9, -2.8, 0), (0, s * -0.25, s * 0.4)))
        e.box("paper", -0.7, -2.0, -0.2, 1.4, 2.2, 0.35, s < 0)
        q = kid(e, (0, -1.9, 0), (0.35, 0, s * 0.12))                          # torn, folded tip
        q.box("paper", -0.6, -1.2, -0.18, 1.0, 1.3, 0.3, s < 0)
        q.box("paper", -0.5, -1.7, -0.16, 0.4, 0.7, 0.26, s < 0)
        e.box("ink_gold", -0.3, -1.2, -0.3, 0.6, 0.6, 0.3, s < 0)
        a = kid(body, (s * 2.7, -3.4, -0.8), (-0.5, 0, s * -0.35))             # stubby ink paws
        a.box("ink", -0.6, 0, -0.6, 1.2, 2.2, 1.2, s < 0)
        for k in range(3):
            a.box("ink_wash", -0.55 + k * 0.4, 1.9, -0.7, 0.3, 0.8, 0.5, s < 0)
    for i, (x, z) in enumerate(((2.5, -1.5), (-2.5, 1.0), (1.0, 2.5))):
        d = body.add(Part(f"orb{i + 1}", (x, -1, z)))
        d.box("ink", -0.6, 0, -0.6, 1.2, 1.2, 1.2)
        d.box("ink", -0.35, -0.7, -0.35, 0.7, 0.9, 0.7)
        d.box("ink", -0.15, -1.2, -0.15, 0.3, 0.6, 0.3)
    f2 = body.add(Part("f2_cloak", (0, -6, 0)))
    A.skirt(f2, "ink", 7.4, 7.4, 0.2, 6.2, 4, rag=0.45, lean=-0.22, alt="ink_wash")
    for i in range(7):
        a = i * 2 * math.pi / 7
        lock(f2, "ink_wash", (math.sin(a) * 2.8, 0.6, math.cos(a) * 2.8), (math.cos(a) * -0.8, 0, math.sin(a) * 0.8), 1.4, 2.6, 0.6, up=True)
    for side, s in (("l", 1), ("r", -1)):
        c = body.add(Part(f"f2_claw_{side}", (s * 3.5, -3, -2), (-0.35, 0, s * -0.3)))
        c.box("ink", -0.8, -1.0, -0.8, 1.6, 2.6, 1.6, s < 0)
        for k in range(3):
            q = kid(c, ((k - 1) * 0.6, 1.4, -0.4), (-0.25, 0, (k - 1) * -0.18))
            q.box("ink_glow", -0.22, 0, -0.25, 0.44, 1.6, 0.5)
            kid(q, (0, 1.5, 0), (0.6, 0, 0)).box("ink_glow", -0.15, 0, -0.18, 0.3, 1.2, 0.36)
    f3 = body.add(Part("f3_wyrm", (0, -3, 2)))
    seg = f3
    for k in range(5):
        p = seg.add(Part(f"seg{k + 1}", (0, 0, 0 if k == 0 else 5.5), ((-0.15, 0.0, 0.2, 0.25, 0.12)[k], 0, 0)))
        ww = 5 - k * 0.7
        p.box("ink", -ww * 0.42, -ww / 2, -0.1, ww * 0.84, ww, 5.9)
        p.box("ink", -ww / 2, -ww * 0.34, 0.2, ww, ww * 0.68, 5.4)
        for i in range(3):                                                    # gold seal plates, overlapping
            q = kid(p, (0, -ww / 2, 0.8 + i * 1.8), (-0.3, 0, 0))
            q.box("ink_gold", -ww * 0.26, -0.5, 0, ww * 0.52, 0.6, 1.7)
            q.box("ink_glow", -0.2, -0.65, 0.4, 0.4, 0.3, 0.8)
        for s in (1, -1):
            for i in range(2):
                lock(p, "ink_wash", (s * ww * 0.45, -ww * 0.1, 0.8 + i * 2.6), (0.9, 0, s * -0.4), 0.7, 2.8, 1.2)
        seg = p
    for a in (-0.5, 0, 0.5):                                                  # the last stroke of the brush
        lock(seg, "ink", (0, 0, 5.4), (1.57 + a * 0.4, 0, a), 1.4, 3.6, 0.6)
    mane = f3.add(Part("f3_mane", (0, -3, -1)))
    for i in range(5):
        for s in (1, -1):
            lock(mane, "paper", (s * 0.9, 0.4, i * 1.3 - 2), (-0.7, s * 0.2, s * 0.35), 1.2, 4.4 - abs(i - 2) * 0.4, 0.3, up=True)
    return root


def spirit_hound():
    """A lean wolf-shaped spirit of pale blue haze with a glowing ridge and tail. Form 2 (Hearth Hound) gets ember
    patches and a smouldering collar; form 3 (Pyre Hound) a full fire mane and fire tail tip."""
    fur, dark, glow = "spirit_fur", dk("spirit_fur"), "spirit_glow"
    root, body = beast(5.6, 6, 14, 9, 2.0, fur, dark, dark, fur, "paw", coat=(2, 5, 3.0), claw=glow)
    A.ridge(body, glow, -6, (-5.6, 5.4, 7), 2.4, 1.1, 0.7, lean=-0.95)
    for s in (1, -1):                                                         # wisps of haze trailing off the flanks
        for z in (-4.0, 0.5, 4.5):
            lock(body, glow, (s * 2.9, -1.6, z), (1.05, 0, s * -0.25), 0.4, 3.0, 0.8)
    neck = body.add(Part("neck", (0, -4.6, -6), (0.6, 0, 0)))
    neck.box(fur, -2.1, -4, -2, 4.2, 5, 4)
    A.ruff(neck, fur, 2.2, 0.2, 9, 3.2, -2.5, 2.5, lean=-0.8, w=1.8, t=0.8, alt=dark, y=-1.6)
    head = neck.add(Part("head", (0, -4, -0.5), (-0.6, 0, 0)))
    head.box(fur, -2.5, -4.3, -3.4, 5.0, 4.4, 4.4)
    head.box(fur, -1.8, -4.8, -2.6, 3.6, 0.8, 3.2)
    kid(head, (0, -4.5, -2.4), (0.5, 0, 0)).box(fur, -1.4, 0, -2.6, 2.8, 1.4, 2.8)
    A.muzzle(head, face(fur, dark), -3.2, 4.8, 3.4, 2.3, 2.6, 2.0, -2.7, nose=0.8, tooth_n=3, fang_h=1.3, snarl=2)
    for side, s in (("l", 1), ("r", -1)):
        A.eye(head, s, (1.5, -2.9, -3.5), 1.3, 0.85, ("socket", glow), yaw=0.3, tilt=0.3, brow=dark)
        for i in range(2):
            lock(head, fur if i else dark, (s * 2.2, -2.6 + i * 1.3, -1.4), (1.1, 0, s * -0.45), 1.2, 2.8, 0.7)
        e = head.add(Part(f"ear_{side}", (s * 1.6, -4.4, -0.8), (-0.15, s * -0.25, s * 0.26)))
        A.ear(e, s, fur, glow, 1.8, 3.4, 0.8, tip=glow, tuft=fur)
    jaw = head.add(Part("jaw", (0, -0.6, -3.0), (0.05, 0, 0)))
    A.lower_jaw(jaw, face(fur, dark, mouth="spirit_glow", tongue="spirit_glow"), 4.6, 2.8, 2.0, h=1.0, tooth_n=3, fang_h=1.0)
    fur_tail(body, fur, glow, 3, 3.6, 2.6, (0, -5, 7), (0.5, -0.2), tip=glow)
    f2 = body.add(Part("f2_collar", (0, -5, -6.5)))
    for i in range(8):
        a = i * math.pi / 4
        q = kid(f2, (math.sin(a) * 2.6, -math.cos(a) * 2.6 - 0.2, -0.2), (0, 0, a))
        q.box("coal", -1.1, -0.5, -0.8, 2.2, 1.0, 1.6)
        q.box("ember", -0.5, -0.8, -0.5, 1.0, 0.5, 1.0)
    for s in (1, -1):
        for z in (-3, 1.5, 4.5):
            lock(f2, "ember", (s * 2.8, 0.6, z + 6.5), (0.7, 0, s * -0.2), 0.5, 2.4, 1.6)
    f3 = body.add(Part("f3_mane", (0, -6, -5)))
    A.ridge(f3, "fire", 0.4, (-2.6, 9.5, 8), 4.6, 1.7, 1.0, lean=-0.6, fan=0.4, cols=3, grow=lambda f: 1.1 - 0.5 * f)
    return root


def bramble_golem():
    """A hunched golem of woven briar trunks, a mossy boulder in its chest, berry-light eyes. Form 2 (Thicket
    Bulwark) wears a bark shield on the left arm; form 3 (Grove Colossus) grows a young tree from its shoulders."""
    dark = dk("bark")
    root, body, head, e = person(9, 12, 11, 6.4, 11.5, 4, "bark", lean=0.25)
    A.bark(body, "bark", 11.2, 6.4, 6.6, 9, y=-12, seed=2, dark=dark)
    A.bark(body, "bark", 9.4, 4.4, 5.6, 7, y=-4.6, seed=5, dark=dark)
    for i in range(5):                                                        # briars wound round the trunk
        q = kid(body, (0, -10.6 + i * 2.3, 0), (0.12 * (-1) ** i, 0.3 * i, 0.32 * (-1) ** i))
        w, d = 11.6 - (1.4 if i > 2 else 0), 7.2
        q.box("vine", -w / 2, -0.45, -d / 2, w, 0.9, 0.8)
        q.box("vine", -w / 2, -0.45, d / 2 - 0.8, w, 0.9, 0.8)
        for s in (1, -1):
            sb(q, "vine", s, w / 2 - 0.8, -0.45, -d / 2, 0.8, 0.9, d)
            A.shard(q, "thorn", (s * w * 0.28, 0, -d / 2), (1.3, 0, s * 0.3), 0.8, 1.7)
            A.shard(q, "thorn", (s * w * 0.5, 0, 0.8), (0, 0, s * 1.4), 0.8, 1.7)
    A.rubble(body, ["moss", "leaf"], (-5.6, -12.4, -3.6, 11.2, 2.5, 7.4), 18, 3, (1.8, 3.4), 1.3, ("u", "n", "s", "u", "w", "e"))
    core = body.add(Part("core", (0, -7, -3.6)))
    core.box("stone_plate", -2.4, -2.4, -1.0, 4.8, 4.8, 2)
    core.box("stone_plate", -1.7, -2.9, -1.3, 3.4, 5.8, 1.8)
    core.box("stone_plate", -2.9, -1.6, -0.8, 5.8, 3.2, 1.6)
    core.box("moss", -2.0, -3.1, -1.2, 2.8, 1.2, 1.6)
    core.box("berry_glow", -0.3, -1.4, -1.55, 0.6, 2.8, 0.4)
    core.box("berry_glow", -1.1, -0.3, -1.55, 2.2, 0.5, 0.4)
    head.box("bark", -2.8, -4.8, -3.0, 5.6, 5, 5.4)
    A.bark(head, "bark", 5.8, 4.6, 5.8, 6, y=-4.8, seed=8, dark=dark, z=-0.3)
    A.rubble(head, ["moss", "leaf"], (-3, -5.0, -3.2, 6, 1.2, 6), 9, 4, (1.6, 2.8), 1.1, ("u", "u", "n"))
    head.box("socket", -1.8, -1.5, -3.5, 3.6, 0.9, 0.6)
    for i in range(4):
        A.fang(head, "thorn", (-1.35 + i * 0.9, -1.55, -3.4), 0.8, 0.45)
    for s in (1, -1):
        A.eye(head, s, (1.35, -2.8, -3.3), 1.3, 1.0, ("socket", "berry_glow"), yaw=0.15, tilt=0.3, brow=dark)
        for i, (rx, rz, l) in enumerate(((-0.3, 0.5, 4.0), (-0.6, 0.9, 2.8))):   # twigs with a leaf
            t = kid(head, (s * 1.9, -4.8, 0.4 + i), (rx, 0, s * rz))
            t.box(dark, -0.3, -l, -0.3, 0.6, l, 0.6)
            t.box("leaf", -0.8, -l - 0.6, -0.2, 1.6, 1.2, 0.4)
            kid(t, (0, -l * 0.55, 0), (0, 0, s * 0.8)).box("leaf", -0.5, -1.4, -0.15, 1.0, 1.5, 0.3)
    for side, s in (("l", 1), ("r", -1)):
        arm, fore = next(c for c in body.children if c.name == f"arm_{side}"), e[f"fore_{side}"]
        A.bark(arm, "bark", 4.4, 5.0, 4.6, 6, y=-0.6, seed=11 + s, dark=dark)
        A.bark(fore, "bark", 3.7, 4.6, 3.8, 6, y=0.2, seed=13 + s, dark=dark)
        A.rubble(arm, ["moss"], (-2.4, -1.4, -2.4, 4.8, 1.2, 4.8), 5, 6 + s, (1.6, 2.6), 1.0, ("u",))
        for i, (y, rz) in enumerate(((0.8, 1.2), (3.0, 1.4))):
            A.shard(fore, "thorn", (s * 1.6, y, 0), (0, 0, s * rz), 0.9, 2.0)
            A.shard(fore, "thorn", (0, y + 0.8, -1.6), (1.4, 0, 0), 0.8, 1.7)
        fist = arm.add(Part(f"fist_{side}", (0, 0, 0)))
        f = e[f"arm_{side}"]
        f.box("bark", -2.3, -0.4, -2.3, 4.6, 2.8, 4.6, s < 0)
        A.hand(f, s, 4.6, "bark", dark, fingers=3, fl=3.2, palm=1.6, curl=0.55, claw=1.0, y=1.0)
        lg, foot, shin = next(c for c in root.children if c.name == f"leg_{side}"), e[f"leg_{side}"], e[f"shin_{side}"]
        A.bark(lg, "bark", 5.0, 4.0, 5.2, 6, y=0.0, seed=17 + s, dark=dark)
        A.bark(shin, "bark", 4.0, 3.6, 4.4, 6, y=0.2, seed=19 + s, dark=dark)
        for i in range(5):                                                    # root toes
            a = -1.1 + i * 0.55
            t = kid(foot, (math.sin(a) * 1.4, -1.0, -math.cos(a) * 1.2), (0.35, -a, 0))
            t.box(dark if i % 2 else "bark", -0.6, -0.6, -2.4, 1.2, 1.3, 2.8)
        foot.box("moss", -2.2, -1.8, -2.0, 4.4, 1.2, 4.2, s < 0)
        del fist
    la = next(c for c in body.children if c.name == "arm_l")
    sh = la.add(Part("f2_shield", (2.6, 6, 0)))
    for i in range(4):
        sh.box("bark" if i % 2 else dark, 0, -5.4 + (i % 2) * 0.7, -4.6 + i * 2.3, 1.3, 10.4 - (i % 2) * 0.6, 2.2)
        A.shard(sh, "thorn", (1.2, -3.4 + i * 2.2, -3.4 + i * 2.2), (0, 0, 1.45), 1.0, 2.2)
    sh.box("vine", 1.1, -3.6, -4.7, 0.6, 0.9, 9.4)
    sh.box("vine", 1.1, 2.4, -4.7, 0.6, 0.9, 9.4)
    A.rubble(sh, ["moss", "leaf"], (0, -5, -4.5, 1.4, 10, 9), 9, 7, (1.4, 2.6), 0.8, ("e",))
    tree = body.add(Part("f3_tree", (0, -12.5, 1)))
    tree.box("bark", -1.2, -5, -1.2, 2.4, 5.4, 2.4)
    tree.box("bark", -0.9, -9, -0.9, 1.8, 4.4, 1.8)
    for i in range(5):
        a = i * 2 * math.pi / 5
        t = kid(tree, (0, -6.5 - i * 0.5, 0), (math.cos(a) * 0.9, 0, math.sin(a) * 0.9))
        t.box(dark, -0.45, -4.4, -0.45, 0.9, 4.6, 0.9)
        c = kid(t, (0, -4.6, 0), (-math.cos(a) * 0.9, 0, -math.sin(a) * 0.9))
        A.dome(c, "leaf", 5.6, 3.6, 5.6, 1.4, 3)
        c.box("berry_glow", math.sin(a) * 2 - 0.45, 0.6, -math.cos(a) * 2 - 0.45, 0.9, 0.9, 0.9)
    A.dome(kid(tree, (0, -10.6, 0)), "leaf", 7.0, 5.0, 7.0, 1.0, 4)
    return root


def skull_lantern(orb, k=1.0):
    """A small lantern skull: iron base and cap, bone cheeks and teeth, flame looking out of the sockets."""
    b = lambda m, x, y, z, w, h, d: orb.box(m, x * k, y * k, z * k, w * k, h * k, d * k)   # noqa: E731
    b("lantern_iron", -2.1, -0.4, -2.1, 4.2, 0.6, 4.2)
    b("lantern_iron", -1.5, 0.1, -1.5, 3.0, 0.7, 3.0)
    b("bone", -1.6, -3.9, -1.4, 3.2, 2.2, 3.2)
    b("bone", -1.2, -4.3, -1.0, 2.4, 0.6, 2.4)
    b("soul_flame", -1.2, -3.2, -1.1, 2.4, 2.6, 2.2)
    b("bone", -1.0, -1.7, -1.6, 2.0, 0.5, 0.8)
    for x in (-0.85, -0.3, 0.25, 0.7):
        b("bone", x, -1.25, -1.65, 0.3, 0.7, 0.4)
    b("bone", -0.3, -2.9, -1.75, 0.6, 0.9, 0.5)
    for s in (1, -1):
        sb(orb, "bone", s, 1.0 * k, -2.9 * k, -1.7 * k, 0.7 * k, 1.5 * k, 1.4 * k)
        sb(orb, "socket", s, 0.3 * k, -3.0 * k, -1.62 * k, 0.8 * k, 0.9 * k, 0.4 * k)
        sb(orb, "soul_flame", s, 0.45 * k, -2.85 * k, -1.8 * k, 0.5 * k, 0.6 * k, 0.3 * k)
        for z in (-1.8, 1.4):
            sb(orb, "lantern_iron", s, 1.5 * k, -4.2 * k, z * k, 0.4 * k, 4.0 * k, 0.4 * k)
    b("lantern_iron", -2.0, -4.8, -2.0, 4.0, 0.6, 4.0)
    b("lantern_iron", -1.2, -5.3, -1.2, 2.4, 0.6, 2.4)
    for i in range(3):
        b("chain", -0.25 if i % 2 else -0.4, -6.0 - i * 0.7, -0.4 if i % 2 else -0.25, 0.5 if i % 2 else 0.8, 0.8, 0.8 if i % 2 else 0.5)


def lantern_choir():
    """Three (form 2: five) skull lanterns of bone and iron orbiting a hooded soul-flame; form 3 adds a halo ring."""
    root = Part("root")
    body = root.add(Part("body", (0, 12, 0)))
    dark = dk("echo_cloth")
    body.box("echo_cloth", -2.2, -5.4, -2.0, 4.4, 7.0, 4.2)
    A.skirt(body, "echo_cloth", 5.4, 5.0, -5.2, 10.5, 4, rag=0.4, lean=-0.07, alt=dark, flare=0.1)
    A.skirt(body, dark, 6.2, 5.8, -6.0, 3.4, 4, rag=0.35, lean=-0.3)
    hood = kid(body, (0, -5.6, 0), (0.1, 0, 0))                                # hood with the flame where a face would be
    hood.box("echo_cloth", -2.5, -5.2, -1.4, 5.0, 1.0, 4.2)
    hood.box("echo_cloth", -2.5, -4.6, 1.8, 5.0, 5.0, 1.0)
    hood.box("socket", -1.9, -4.3, -0.4, 3.8, 4.2, 2.4)
    for s in (1, -1):
        sb(hood, "echo_cloth", s, 1.9, -4.6, -1.8, 0.8, 4.8, 4.2)
        lock(hood, dark, (s * 1.1, -4.9, -1.9), (0.1, 0, s * -0.5), 1.5, 3.4, 0.6)
        A.eye(hood, s, (0.8, -2.3, -0.8), 0.9, 0.7, ("socket", "soul_flame"), yaw=0.1, tilt=0.2)
        a = kid(body, (s * 2.6, -4.4, -0.6), (-0.9, 0, s * -0.25))              # sleeves with bone hands held out
        A.skirt(a, "echo_cloth", 2.4, 2.4, -0.6, 4.6, 2, rag=0.3, lean=-0.1)
        A.hand(a, s, 1.7, "bone", None, fingers=4, fl=1.9, palm=1.2, y=3.2, splay=0.16)
    lock(hood, "echo_cloth", (0, -4.6, 2.2), (0.7, 0, 0), 2.4, 4.4, 1.0)
    for i in range(5):
        a = i * 2 * math.pi / 5
        lock(body, "soul_flame", (math.sin(a) * 0.9, -9.6, math.cos(a) * 0.9 + 0.4), (math.cos(a) * -0.25, 0, math.sin(a) * 0.25), 1.2, 3.0 + (i % 2), 0.9, up=True)
    for i in range(5):
        a = i * 2 * math.pi / 5
        skull_lantern(body.add(Part(("orb" if i < 3 else "f2_orb") + str(i + 1), (math.cos(a) * 9, -4, math.sin(a) * 9))))
    halo = body.add(Part("f3_halo", (0, -11, 0)))
    for k in range(12):
        a = k * math.pi / 6
        q = kid(halo, (math.sin(a) * 5, 0, -math.cos(a) * 5), (0, -a, 0))
        q.box("soul_flame", -1.35, -0.3, -0.35, 2.7, 0.6, 0.7)
        A.shard(q, "soul_flame", (0, -0.1, 0), (0.35, 0, 0), 0.8, 2.6 if k % 3 == 0 else 1.5)
    return root


def glass_kestrel():
    """A small falcon of stained mana-glass with a bright core; form 2 (Prism Falcon) longer tail prisms,
    form 3 (Sun-glass Roc) great sweeping wings with gold edges."""
    dark = dk("glass")
    root, body = fowl(4, 4, 7, 3, "glass", dark, "glass_glow", "talon", flight="glass", tips="glass_glow", toe=1.2)
    for s in (1, -1):                                                         # leading between the panes
        sb(body, "lantern_iron", s, 1.95, -3.4, -2.2, 0.2, 0.3, 4.2)
        sb(body, "lantern_iron", s, 1.95, -2.0, -2.2, 0.2, 0.3, 4.2)
    body.box("lantern_iron", -0.15, -4.4, -2.2, 0.3, 0.3, 4.6)
    neck = body.add(Part("neck", (0, -3.5, -3)))
    neck.box("glass", -1.4, -2, -1.4, 2.8, 2.4, 2.8)
    A.ruff(neck, "glass", 1.3, 0.4, 7, 1.9, -2.2, 2.2, lean=-0.9, w=1.0, t=0.4, alt="glass_glow", y=-0.6)
    head = neck.add(Part("head", (0, -1.6, -0.5)))
    bird_head(head, "glass", dark, "beak", 3.4, 1.5, "glass_glow", hook=0.5, scowl=True, rim="lantern_iron")
    for i in range(3):
        A.shard(head, "glass_glow" if i == 1 else "glass", (0, -3.3, -0.6 + i * 0.8), (-0.6 - i * 0.3, 0, 0), 0.7, 1.9)
    core = body.add(Part("core", (0, -2, 0)))
    core.box("glass_glow", -1, -1, -1, 2, 2, 2)
    core.box("glass_glow", -0.6, -1.5, -0.6, 1.2, 3.0, 1.2)
    core.box("glass_glow", -0.6, -0.6, -1.5, 1.2, 1.2, 3.0)
    for side, s in (("l", 1), ("r", -1)):
        w = next(c for c in body.children if c.name == f"wing_{side}")
        tip = w.add(Part(f"wing_{side}2", (0, 0.4, 4.4)))
        for i in range(3):
            q = kid(tip, (s * 0.3, 0.4 + i * 0.6, 0), (-0.2, 0, 0))
            sb(q, "glass_glow" if i == 1 else "glass", s, 0, 0, 0, 0.3, 0.6, 3.0 + i * 0.5)
        big = w.add(Part(f"f3_wing_{side}", (0, 0, 0)))
        A.feathered_wing(big, s, 12, 6.5, ("ink_gold", "glass", "glass"), n=8, thick=0.5, tips="ink_gold")
    feather_tail(body, (0, -3, 3.2), (0.15, 0, 0), ("glass", "glass_glow"), 5, 4.4, 1.3)
    p = body.add(Part("f2_prisms", (0, -3, 7)))
    for i in range(5):
        A.shard(p, "glass_glow" if i % 2 else "glass", ((i - 2) * 0.7, 0, 0), (-1.5, 0, (i - 2) * 0.22), 0.7, 5.4 - abs(i - 2) * 0.8)
    return root


def small_moth(m, body_mat, wing, glow, k=1.0, open_=0.25):
    m.box(body_mat, -0.4 * k, -0.4 * k, -1.1 * k, 0.8 * k, 0.8 * k, 1.2 * k)
    m.box(body_mat, -0.3 * k, -0.3 * k, 0.0, 0.6 * k, 0.6 * k, 1.4 * k)
    m.box(body_mat, -0.3 * k, -0.3 * k, -1.6 * k, 0.6 * k, 0.6 * k, 0.6 * k)
    for s in (1, -1):
        sb(m, "eye_black", s, 0.15 * k, -0.25 * k, -1.7 * k, 0.25 * k, 0.3 * k, 0.3 * k)
        q = kid(m, (s * 0.15 * k, -0.3 * k, -1.6 * k), (-0.7, s * -0.5, 0))
        q.box(glow, -0.07 * k, -0.07 * k, -1.2 * k, 0.14 * k, 0.14 * k, 1.2 * k)
        w = kid(m, (s * 0.35 * k, -0.25 * k, -0.7 * k), (0, s * 0.25, s * -open_))
        sb(w, wing, s, 0, -0.08 * k, -0.5 * k, 1.5 * k, 0.16 * k, 1.5 * k)
        sb(w, wing, s, 1.3 * k, -0.07 * k, -0.7 * k, 1.1 * k, 0.14 * k, 1.4 * k)
        sb(w, glow, s, 1.2 * k, -0.14 * k, -0.2 * k, 0.5 * k, 0.2 * k, 0.5 * k)
        w = kid(m, (s * 0.35 * k, -0.2 * k, 0.4 * k), (0, s * -0.3, s * -open_ * 0.6))
        sb(w, wing, s, 0, -0.07 * k, -0.4 * k, 1.6 * k, 0.14 * k, 1.5 * k)
        sb(w, glow, s, 0.6 * k, -0.06 * k, 1.0 * k, 0.6 * k, 0.12 * k, 0.6 * k)


def mendmoth_swarm():
    """A drifting cloud of pale moths around a soft-lit cocoon; form 2 more moths and veil threads, form 3 a
    moon-moth leading the swarm."""
    root = Part("root")
    body = root.add(Part("body", (0, 14, 0)))
    for i, (y, w) in enumerate(((-5.8, 1.6), (-5.0, 2.6), (-3.8, 3.2), (-2.4, 3.0), (-1.2, 2.2), (-0.3, 1.2))):   # wound silk cocoon
        body.box("moth_body" if i % 2 else "moth_wing", -w / 2, y, -w / 2, w, 1.5, w)
        q = kid(body, (0, y + 0.7, 0), (0.12, 0.4 * i, 0.22 * (-1) ** i))
        q.box("moth_wing", -w / 2 - 0.2, -0.2, -w / 2 - 0.2, w + 0.4, 0.4, w + 0.4)
    body.box("moth_glow", -0.8, -4.4, -1.8, 1.6, 2.6, 0.5)                     # the light showing through a slit
    body.box("moth_glow", -0.4, -6.6, -0.4, 0.8, 1.0, 0.8)
    for i in range(5):
        a = i * 2 * math.pi / 5
        lock(body, "moth_wing", (math.sin(a) * 1.0, 0.4, math.cos(a) * 1.0), (math.cos(a) * 0.2, 0, -math.sin(a) * 0.2), 0.5, 3.0 + (i % 3), 0.2, tip="moth_glow")
    for i in range(8):
        a = i * 2 * math.pi / 8
        r = 5 + (i % 3) * 1.5
        m = body.add(Part(("orb" if i < 5 else "f2_orb") + str(i + 1), (math.cos(a) * r, -3 - (i % 3) * 2, math.sin(a) * r)))
        small_moth(m, "moth_body", "moth_wing", "moth_glow", 1.0 + 0.15 * (i % 3), 0.2 + 0.25 * (i % 3))
    small_moth(body.add(Part("f3_moon", (0, -12, 0))), "moth_body", "moth_glow", "moth_wing", 2.3, 0.3)
    return root


def echo_knight():
    """A hollow suit of dark plate held up by violet echo-light; no face, only a light behind the visor. Form 2
    adds a torn cloak, form 3 a crown of floating blade shards."""
    st, dark, glow = "echo_steel", dk("echo_steel"), "echo_glow"
    root = Part("root")
    body = root.add(Part("body", (0, 12, 0)))
    head = body.add(Part("head", (0, -12, 0)))
    body.box("echo_cloth", -3.0, -11.6, -1.6, 6.0, 11.4, 3.2)
    body.box(st, -4.2, -11.8, -2.5, 8.4, 4.8, 5.0)
    for s in (1, -1):
        q = kid(body, (s * 2.1, -9.4, -2.4), (0.1, s * -0.24, 0))
        q.box(st, -2.1, -2.4, -0.6, 4.2, 4.4, 1.0, s < 0)
        q.box(dark, -1.7, 1.4, -0.75, 3.4, 0.7, 1.0, s < 0)
        kid(body, (s * 2.1, -9.4, 2.4), (-0.08, s * 0.22, 0)).box(dark, -2.0, -2.4, -0.4, 4.0, 5.0, 0.9, s < 0)
    body.box(glow, -0.4, -11.2, -3.5, 0.8, 4.2, 0.6)                           # light leaking at every gap
    body.box(glow, -3.4, -6.7, -2.0, 6.8, 0.5, 4.0)
    A.lames(body, dark, st, 7.0, 4.4, -6.0, 1.3, 3, 0.18)
    A.belt(body, "echo_cloth", glow, 8.2, 5.4, -1.8, 1.1)
    A.lames(body, dark, st, 5.4, 4.2, -13.0, 0.8, 2, 0.45)
    A.skirt(body, "echo_cloth", 7.6, 4.8, -0.8, 4.6, 4, rag=0.4)
    for s in (1, -1):
        q = kid(body, (s * 2.4, -0.7, -2.9), (-0.12, 0, s * -0.06))
        q.box(st, -1.7, 0, -0.4, 3.4, 2.2, 0.7, s < 0)
        q.box(st, -1.5, 2.0, -0.6, 3.0, 1.9, 0.7, s < 0)
        q.box(dark, -1.1, 3.8, -0.6, 2.2, 0.9, 0.6, s < 0)
    head.box("socket", -2.4, -6.0, -2.2, 4.8, 5.8, 4.6)
    head.box(st, -2.9, -6.8, -2.4, 5.8, 1.7, 5.2)
    head.box(st, -2.3, -7.4, -1.8, 4.6, 0.8, 4.0)
    head.box(st, -2.9, -5.4, 1.4, 5.8, 5.2, 1.4)
    head.box(dark, -3.1, -0.9, 0.4, 6.2, 1.1, 2.8)
    head.box(glow, -2.2, -4.4, -2.3, 4.4, 0.7, 0.8)
    for s in (1, -1):
        sb(head, st, s, 2.3, -5.4, -2.3, 0.7, 5.2, 4.2)
        sb(head, glow, s, 0.6, -4.7, -2.7, 1.1, 1.1, 0.5)
        q = kid(head, (s * 1.45, -2.2, -2.6), (0, s * -0.32, 0))
        q.box(st, -1.5, -1.4, -0.5, 3.0, 3.6, 0.9, s < 0)
        for i in range(2):
            q.box(glow, -0.8 + i * 0.9, -0.5, -0.62, 0.35, 1.6, 0.3, s < 0)
        q = kid(head, (s * 1.45, -5.2, -2.6), (0.1, s * -0.32, s * -0.12))
        q.box(dark, -1.65, -0.8, -0.7, 3.3, 1.2, 1.1, s < 0)
        A.shard(head, st, (s * 2.6, -6.2, 0.4), (-0.5, 0, s * 0.45), 1.0, 3.2, glow)  # broken wings of the helm
    for i in range(4):
        head.box(dark, -0.35, -8.1 - math.sin(i) * 0.4, -2.2 + i * 1.1, 0.7, 1.3, 1.2)
    for side, s in (("l", 1), ("r", -1)):
        pd = body.add(Part(f"pauldron_{side}", (s * 5.6, -12.2, 0), (0, 0, s * 0.2)))
        for i in range(3):
            q = kid(pd, (s * i * 0.4, i * 1.1, 0), (0, 0, s * 0.1 * i))
            sb(q, st if i == 0 else dark, s, -2.1, -1.2, -2.5 + i * 0.12, 4.2 - i * 0.2, 1.5, 5.0 - i * 0.24)
            sb(q, st, s, -2.2, 0.15, -2.62 + i * 0.12, 4.4 - i * 0.2, 0.35, 5.24 - i * 0.24)
        A.shard(pd, st, (s * 0.8, -1.0, 0), (0, 0, s * 0.5), 1.2, 3.0, glow)
        a = body.add(Part(f"arm_{side}", (s * 6.2, -10.5, 0)))
        a.box(glow, -0.8, 0, -0.8, 1.6, 8.8, 1.6, s < 0)                       # nothing in the armour but light
        a.box(st, -1.6, 0.4, -1.6, 3.2, 3.2, 3.2, s < 0)
        f = kid(a, (0, 4.6, 0.2), (-0.24, 0, 0))
        f.box(dark, -1.7, -0.9, -1.8, 3.4, 1.7, 3.3, s < 0)
        A.shard(f, st, (0, 0, 1.4), (-1.9, 0, 0), 1.0, 2.2)
        A.cuff(f, s, st, dark, 1.2, 3.4, 2.9)
        g = kid(f, (0, 5.0, 0), (0.24, 0, 0))
        if side == "r":
            A.fist(g, s, 2.7, st, dark, h=2.2)
        else:
            A.hand(g, s, 2.6, dark, glow, fingers=4, fl=1.9, palm=1.4, claw=0.6)
        lg = root.add(Part(f"leg_{side}", (s * 2.45, 12, 0)))
        lg.box(glow, -0.9, -0.4, -0.9, 1.8, 11, 1.8, s < 0)
        lg.box(st, -1.8, 0.4, -1.9, 3.6, 4.2, 3.5, s < 0)
        lg.box(dark, -0.4, 0.8, -2.3, 0.8, 3.4, 0.6, s < 0)
        lg.box(dark, -1.75, 5.2, -2.2, 3.5, 1.7, 3.6, s < 0)
        A.shard(lg, st, (0, 6.0, -2.0), (0.9, 0, 0), 1.0, 2.0)
        A.cuff(lg, s, st, dark, 7.3, 3.2, 3.1, 3.2)
        for i in range(4):
            lg.box(st if i % 2 else dark, -1.6 + i * 0.12, 10.4 + i * 0.25, -1.9 - i * 0.7 + 0.4, 3.2 - i * 0.24, 1.6 - i * 0.25, 1.1, s < 0)
        lg.box(dark, -1.6, 10.2, -1.2, 3.2, 1.8, 3.2, s < 0)
    ra = next(c for c in body.children if c.name == "arm_r")
    hand = ra.add(Part("hand_r", (0, 10.5, 0)))
    blade = hand.add(Part("weapon", (0, 0.5, -0.5), (1.5708, 0, 0)))
    blade.box(st, -1.9, -0.6, -0.5, 3.8, 0.9, 1)
    for s in (1, -1):
        A.shard(blade, st, (s * 1.8, -0.2, 0), (0, 0, s * 0.9), 0.8, 1.8)
    blade.box("echo_cloth", -0.4, 0.2, -0.4, 0.8, 2.6, 0.8)
    blade.box(st, -0.7, 2.7, -0.7, 1.4, 1.1, 1.4)
    blade.box(glow, -0.7, -9.6, -0.25, 1.4, 9.2, 0.5)
    blade.box(glow, -0.5, -13.0, -0.2, 1.0, 3.6, 0.4)
    blade.box(glow, -0.25, -14.8, -0.15, 0.5, 2.0, 0.3)
    blade.box(st, -0.25, -8.6, -0.4, 0.5, 8.0, 0.8)
    cloak = body.add(Part("f2_cloak", (0, -12, 2.6), (0.06, 0, 0)))
    A.drape(cloak, "echo_cloth", 9.2, 15, 7, rag=0.4, seed=4, rx=0.06, flare=0.2, alt=dk("echo_cloth"))
    crown = head.add(Part("f3_crown", (0, -9, 0)))
    for k in range(7):
        a = k * 2 * math.pi / 7
        A.shard(crown, glow, (math.sin(a) * 3.6, 0.6, -math.cos(a) * 3.6), (math.cos(a) * 0.25, 0, math.sin(a) * 0.25), 0.8, 4.4 if k % 7 == 0 else 3.0)
    return root


# ================================================================= LIFESTYLE

def furrowback():
    """A low, broad six-legged ox with flat stone plates over the shoulders and a moss-green mane."""
    fur, dark = "ox_hide", dk("ox_hide")
    root, body = beast(12, 10, 20, 8, 3.2, fur, dark, "ox_belly", "hoof", "hoof", six=True, coat=(3, 7, 4.2), thigh=0.95)
    for i, z in enumerate((-8, -3.5)):
        plate = body.add(Part(f"shell{i + 1}" if i else "shell", (0, -10.2, z)))
        plate.box("stone_plate", -5.6, -1.5, 0, 11.2, 2.0, 4.6)
        plate.box("stone_plate", -3.6, -2.4, 0.5, 7.2, 1.2, 3.6)
        for s in (1, -1):
            q = kid(plate, (s * 5.2, -0.8, 2.2), (0, 0, s * 0.55))
            sb(q, "stone_plate", s, -0.6, -0.7, -2.1, 3.4, 1.5, 4.0)
            sb(q, "stone_plate", s, 2.2, -0.4, -1.5, 1.6, 1.1, 2.8)
        A.rubble(plate, ["stone_plate", "moss"], (-5.4, -1.8, 0, 10.8, 1.6, 4.6), 9, 3 + i, (1.2, 2.6), 0.8, ("u", "u", "n"))
    mane = body.add(Part("mane", (0, -10, -9.5)))
    A.ridge(mane, "moss", 0.4, (0, 7.5, 6), 3.4, 1.7, 1.2, lean=-0.7, fan=0.45, cols=3, tip="fern")
    for s in (1, -1):
        for i in range(3):
            lock(mane, "moss", (s * 3.4, 0.8, i * 2.0 - 0.4), (0.2, 0, s * -0.35), 0.9, 4.6 - i * 0.5, 1.8, tip="fern")
    head = body.add(Part("head", (0, -6, -10)))
    head.box(fur, -3.1, -4.8, -4.6, 6.2, 6.4, 5.0)
    head.box(fur, -3.7, -4.2, -2.4, 7.4, 4.6, 2.6)
    head.box(fur, -2.5, -3.2, -6.8, 5.0, 4.8, 2.6)
    head.box("ox_belly", -2.7, -1.4, -8.6, 5.4, 3.4, 2.4)
    head.box("nose", -2.0, -1.7, -8.9, 4.0, 1.6, 1.0)
    for s in (1, -1):
        sb(head, "socket", s, 0.8, -1.2, -9.05, 0.8, 0.7, 0.3)
        soft_eye(head, s, (2.75, -2.6, -4.7), 1.3, 1.1, "eye_black", dark)
        kid(head, (s * 2.4, -3.8, -4.8), (0.2, s * -0.5, s * -0.12)).box(dark, -1.4, -0.4, -0.6, 2.8, 0.9, 1.4, s < 0)
        lock(head, "ox_belly", (s * 2.9, 0.4, -3.0), (0.4, 0, s * -0.1), 1.0, 3.0, 2.0)
    for i in range(5):                                                        # shaggy forelock
        lock(head, "moss" if i % 2 else dark, ((i - 2) * 1.0, -5.0, -3.8), (-0.35 + 0.15 * (i % 2), 0, (2 - i) * 0.1), 1.3, 3.0, 0.8)
    for side, s in (("l", 1), ("r", -1)):
        hn = head.add(Part(f"horn_{side}", (s * 3.3, -4, -2.4), (0, 0, 0)))
        A.horn(hn, s, "horn", (0, 0, 0), (0.1, 0, 1.35), ((2.0, 1.9, 0, 0), (2.0, 1.6, -0.2, -0.35), (2.0, 1.2, -0.2, -0.45), (1.8, 0.7, -0.1, -0.4)), tip="tooth", bands=dk("horn"))
        e = head.add(Part(f"ear_{side}", (s * 3.5, -2.5, -0.8), (0, s * -0.3, s * 0.3)))
        sb(e, fur, s, 0, -0.9, -0.4, 2.0, 1.6, 0.8)
        sb(e, fur, s, 1.6, -0.6, -0.35, 1.4, 1.1, 0.7)
        sb(e, "pink", s, 0.4, -0.5, -0.55, 1.8, 0.9, 0.3)
    jaw = head.add(Part("jaw", (0, 1.4, -5)))
    A.lower_jaw(jaw, face(fur, dark, fur="ox_belly"), 3.6, 4.4, 4.0, h=1.2, tooth_n=0, fang_h=0)
    A.beard(jaw, dark, (0, 1.0, -2.0), 4, 3.0, 0.9, 1.1, 0.8, 0.2)
    t = fur_tail(body, fur, dark, 2, 4, 1.3, (0, -8, 9.6), (-1.0, -0.2), tip="moss", n=4)
    for i in range(4):
        a = i * math.pi / 2
        kid(t, (0, 0, 3.4), (math.cos(a) * 0.35, math.sin(a) * 0.35, 0)).box("moss", -0.5, -0.5, 0, 1.0, 1.0, 2.6)
    return root


def downhen():
    """A round flightless bird, mostly fluff, with a stubby fan tail and a flat red comb."""
    dark = dk("down")
    root, body = fowl(6, 6, 7, 3, "down", dark, "down", "beak", rows=3, puff=0.05, lw=0.9)
    head = body.add(Part("head", (0, -4.6, -2.8)))
    head.box("down", -1.4, -1.0, -1.0, 2.8, 2.4, 2.6)
    bird_head(head, "down", "down", "beak", 3.4, 1.5)
    for i, h in enumerate((1.2, 1.8, 1.5, 1.0)):                               # comb and wattles
        head.box("comb_red", -0.35, -3.3 - h, -1.9 + i * 0.85, 0.7, h, 0.75)
    head.box("comb_red", -0.4, -3.8, -1.9, 0.8, 0.6, 3.4)
    for s in (1, -1):
        lock(head, "comb_red", (s * 0.55, -1.1, -2.0), (0.1, 0, s * -0.1), 0.8, 1.7, 0.5)
    puff = body.add(Part("sac", (0, -3, 0)))
    for r in range(3):                                                        # the fluff that swells when it is startled
        for i in range(10):
            a = i * 2 * math.pi / 10 + r * 0.3
            lock(puff, "down" if (i + r) % 3 else dark, (math.sin(a) * 2.6, -2.4 + r * 1.7, math.cos(a) * 2.9), (math.cos(a) * 0.55, 0, -math.sin(a) * 0.55), 1.7, 2.5, 0.8)
    feather_tail(body, (0, -4.8, 2.8), (0.95, 0, 0), ("down", dark), 5, 3.4, 1.7, 0.3)
    return root


def burrwool():
    """A curly sheep-goat: a big crimped fleece studded with burrs, a dark goat face, short back-swept horns."""
    root, body = beast(8.4, 8, 13, 9, 2.3, "wool", dk("wool", 0.8), "wool", "hoof", "hoof", lower="goat_face", deep=0.6)
    fleece = body.add(Part("mane", (0, 0, 0)))
    rng = random.Random(7)
    fleece.box("wool", -4.8, -9.2, -6.6, 9.6, 8.4, 13.2)
    for f in range(4):                                                        # curls: small turned blocks packed over the fleece
        for r in range(3 if f < 2 else 2):
            for c in range(5):
                if f < 2:
                    at = ((4.8 if f else -4.8), -7.6 + r * 2.5, -5.4 + c * 2.6 + (r % 2) * 1.0)
                elif f == 2:
                    at = (-3.6 + c * 1.8, -9.2, -4.0 + r * 5.2 + (c % 2) * 1.6)
                else:
                    at = (-3.4 + c * 1.7, -7.0 + r * 3.0 + (c % 2), 6.6)
                w = rng.uniform(1.9, 2.8)
                q = kid(fleece, at, (rng.uniform(-0.6, 0.6), rng.uniform(-0.6, 0.6), rng.uniform(-0.6, 0.6)))
                q.box("wool", -w / 2, -w / 2, -w / 2, w, w, w)
    for (x, y, z) in ((3, -10.2, -3), (-2, -10.2, 2), (5.8, -6, 1), (-6.0, -5, -4), (0, -10.4, 5), (5.8, -3.4, -4), (-5.9, -3, 3.4)):
        b = kid(fleece, (x, y, z), (0.4, 0.5, 0))                              # burrs with hooks all round
        b.box("burr", -0.55, -0.55, -0.55, 1.1, 1.1, 1.1)
        for k in range(4):
            a = k * math.pi / 2
            kid(b, (0, 0, 0), (0, 0, a + 0.4)).box("burr", -0.12, -1.0, -0.12, 0.24, 1.0, 0.24)
            kid(b, (0, 0, 0), (a + 0.4, 0, 0)).box("burr", -0.12, -1.0, -0.12, 0.24, 1.0, 0.24)
    neck = body.add(Part("neck", (0, -6, -6), (0.4, 0, 0)))
    neck.box("wool", -2.3, -4, -2, 4.6, 5, 4)
    A.ruff(neck, "wool", 2.2, 0.2, 9, 2.4, -2.6, 2.6, lean=-0.5, w=1.9, t=1.4, y=-1.8)
    head = neck.add(Part("head", (0, -4, -1), (-0.4, 0, 0)))
    gf, gd = "goat_face", dk("goat_face")
    head.box(gf, -1.9, -4.2, -3.0, 3.8, 4.4, 3.6)
    A.muzzle(head, face(gf, gd), -2.6, 3.4, 3.0, 2.2, 3.0, 2.2, -3.0, nose=0.7, tooth_n=0, fang_h=0, snarl=0)
    for i in range(6):                                                        # woolly cap
        q = kid(head, ((i % 3 - 1) * 1.2, -4.4, -2.0 + (i // 3) * 1.6), (0.3 * (-1) ** i, 0.4 * i, 0.2))
        q.box("wool", -0.9, -0.9, -0.9, 1.8, 1.6, 1.8)
    for side, s in (("l", 1), ("r", -1)):
        soft_eye(head, s, (1.65, -2.7, -2.6), 0.95, 0.85, "eye_amber2", gd, yaw=0.8)
        hn = head.add(Part(f"horn_{side}", (s * 1.4, -4.4, -0.8), (0, 0, 0)))
        A.horn(hn, s, "horn", (0, 0, 0), (-0.5, 0, 0.35), ((1.7, 1.4, 0, 0), (1.6, 1.2, -0.5, 0.15), (1.5, 0.95, -0.6, 0.2), (1.4, 0.6, -0.6, 0.15)), tip="tooth", bands=dk("horn"))
        e = head.add(Part(f"ear_{side}", (s * 1.8, -3, -0.6), (0, s * -0.3, s * 0.45)))
        sb(e, gf, s, 0, -0.7, -0.35, 1.9, 1.3, 0.7)
        sb(e, gf, s, 1.6, -0.5, -0.3, 1.1, 0.9, 0.6)
        sb(e, "pink", s, 0.3, -0.4, -0.5, 1.6, 0.7, 0.3)
    jaw = head.add(Part("jaw", (0, 0.0, -2.6)))
    A.lower_jaw(jaw, face(gf, gd), 3.0, 2.4, 1.8, h=0.8, tooth_n=0, fang_h=0)
    A.beard(jaw, gd, (0, 0.6, -1.8), 3, 2.8, 0.6, 0.8, 0.6, 0.2)
    t = body.add(Part("tail1", (0, -7.4, 6.8), (0.3, 0, 0)))
    for i in range(3):
        kid(t, (0, i * 1.0, 0.4), (0.4 * i, 0.3 * i, 0.3)).box("wool", -1.0, -0.8, -0.8, 2.0, 1.7, 1.7)
    return root


def hearthkit():
    """A small fox-cat: russet fur, white chest and socks, big ears, a long tail with a glowing ember tip."""
    fur, dark, white = "kit_fur", dk("kit_fur"), "kit_white"
    root, body = beast(3.8, 4, 9, 5, 1.5, fur, dark, white, white, "paw", coat=(2, 4, 2.0), claw="claw", deep=0.6)
    for x, l in ((-0.9, 2.2), (0, 2.8), (0.9, 2.2)):                           # white bib
        lock(body, white, (x, -2.4, -4.5), (0.15, 0, -x * 0.1), 1.2, l, 0.8)
        lock(body, white, (x * 0.7, -3.6, -4.4), (-0.2, 0, -x * 0.1), 1.2, l * 0.8, 0.8)
    head = body.add(Part("head", (0, -3.5, -4.5)))
    head.box(fur, -2.3, -3.3, -2.6, 4.6, 3.7, 3.2)
    head.box(fur, -1.7, -3.8, -2.0, 3.4, 0.8, 2.4)
    A.muzzle(head, face(white, dark), -2.4, 2.4, 2.4, 1.3, 1.7, 1.2, -1.6, nose=0.5, tooth_n=0, fang_h=0.5, snarl=0, whisk=white)
    kid(head, (0, -3.1, -2.5), (0.6, 0, 0)).box(fur, -0.7, 0, -1.9, 1.4, 0.9, 2.2)
    for side, s in (("l", 1), ("r", -1)):
        soft_eye(head, s, (1.25, -1.9, -2.7), 1.05, 1.05, "eye_amber", dark, yaw=0.35)
        for i in range(2):                                                    # white cheeks
            lock(head, white if i else fur, (s * 1.9, -1.8 + i * 1.0, -1.4), (0.95, 0, s * -0.55), 0.9, 1.9, 0.6)
        e = head.add(Part(f"ear_{side}", (s * 1.5, -3.3, -0.9), (-0.1, s * -0.3, s * 0.22)))
        A.ear(e, s, fur, "pink", 2.0, 3.4, 0.7, tip=dark, tuft=white)
    jaw = head.add(Part("jaw", (0, -0.2, -2.2)))
    A.lower_jaw(jaw, face(white, dark), 2.2, 1.7, 1.0, h=0.6, tooth_n=0, fang_h=0.4)
    tip = fur_tail(body, fur, dark, 3, 3, 2.3, (0, -3.3, 4.4), (0.5, 0.25, 0.1), n=6)
    for i in range(5):
        a = i * 2 * math.pi / 5
        kid(tip, (0, 0, 2.2), (math.cos(a) * 0.3, math.sin(a) * 0.3, 0)).box("ember", -0.6, -0.6, 0, 1.2, 1.2, 2.2 + 0.4 * (i % 2))
    tip.box("ember", -0.4, -0.4, 3.6, 0.8, 0.8, 1.8)
    return root


def postwing():
    """A crested courier finch with a brass slip tube on its leg and a long fork tail."""
    dark = dk("finch_blue")
    root, body = fowl(3, 3, 5, 2, "finch_blue", dark, "finch_belly", "talon", rows=2, lw=0.45, toe=1.1)
    head = body.add(Part("head", (0, -2.4, -2.0)))
    bird_head(head, "finch_blue", "finch_belly", "beak", 2.7, 1.1)
    for i in range(4):                                                        # crest
        lock(head, dark if i % 2 else "finch_blue", (0, -2.4, -0.8 + i * 0.5), (-0.5 - i * 0.25, 0, 0.12 * (-1) ** i), 0.6, 2.0 - i * 0.2, 0.4, up=True)
    strap = kid(body, (0, -1.6, 0))                                            # courier's strap and satchel
    strap.box("saddlebag", -1.6, -1.6, -0.5, 3.2, 0.35, 0.8)
    strap.box("saddlebag", -1.65, -1.5, -0.5, 0.35, 2.6, 0.8)
    strap.box("saddlebag", 1.3, -1.5, -0.5, 0.35, 2.6, 0.8)
    leg = next(c for c in root.children if c.name == "leg_l")
    q = kid(leg, (0.5, 1.1, 0.2), (0.2, 0, 0))
    q.box("brass", -0.35, -0.7, -0.4, 0.7, 1.4, 0.8)
    q.box("rope", -0.45, -0.9, -0.5, 0.9, 0.3, 1.0)
    q.box("paper", -0.2, -1.1, -0.2, 0.4, 0.4, 0.4)
    tl = body.add(Part("tail1", (0, -2, 2.0), (-0.1, 0, 0)))
    for s in (1, -1):
        for i in range(2):
            f = kid(tl, (s * 0.4, 0.1 * i, 0), (0, s * (0.10 + i * 0.12), 0))
            f.box("finch_blue" if i else dark, -0.45, -0.12, 0, 0.9, 0.24, 2.6 + i, s < 0)
            f.box(dark, -0.3, -0.1, 2.4 + i, 0.6, 0.2, 1.4, s < 0)
    tl.box("finch_blue", -0.8, -0.3, -0.3, 1.6, 0.6, 1.6)
    return root


def granary_nibbler():
    """A fat whiskered vermin with stuffed cheek pouches and a naked pink tail."""
    fur, dark = "rat_fur", dk("rat_fur")
    root, body = beast(4, 3, 6, 2, 1.1, fur, dark, "ox_belly", "pink", "paw", coat=(2, 4, 1.5), claw="claw", deep=0.8)
    body.box(fur, -2.2, -2.6, -0.4, 4.4, 2.8, 3.0)
    head = body.add(Part("head", (0, -1.8, -3)))
    head.box(fur, -1.5, -2.2, -2.0, 3.0, 2.5, 2.4)
    head.box(fur, -1.1, -1.8, -3.0, 2.2, 1.7, 1.2)
    head.box("ox_belly", -0.8, -1.1, -3.5, 1.6, 1.2, 0.8)
    head.box("pink", -0.4, -1.5, -3.8, 0.8, 0.6, 0.5)
    for s in (1, -1):
        sb(head, "tooth", s, 0.03, 0.0, -3.4, 0.35, 0.8, 0.3)
        for i in range(3):
            q = kid(head, (s * 0.7, -0.9 + i * 0.25, -3.2), (0, s * (0.4 + i * 0.1), s * (-0.2 + i * 0.2)))
            sb(q, "ox_belly", s, 0, -0.05, -0.05, 2.0, 0.1, 0.1)
    sac = head.add(Part("sac", (0, -0.8, -1.6)))
    for s in (1, -1):
        sb(sac, fur, s, 0.7, -0.9, -1.0, 1.5, 1.8, 2.0)
        sb(sac, "ox_belly", s, 1.2, -0.6, -0.8, 1.3, 1.3, 1.5)
        lock(sac, dark, (s * 2.1, -0.5, 0.4), (0.9, 0, s * -0.3), 0.7, 1.0, 0.4)
    for side, s in (("l", 1), ("r", -1)):
        soft_eye(head, s, (0.95, -1.5, -2.0), 0.7, 0.7, "eye_black", dark, yaw=0.7)
        e = head.add(Part(f"ear_{side}", (s * 1.2, -2.0, -0.6), (-0.1, s * -0.3, s * 0.4)))
        e.box(dark, -0.8, -1.3, -0.15, 1.6, 1.5, 0.35, s < 0)
        e.box(dark, -0.5, -1.7, -0.12, 1.0, 0.6, 0.3, s < 0)
        e.box("pink", -0.55, -1.3, -0.28, 1.1, 1.3, 0.2, s < 0)
        a = kid(body, (s * 0.8, -0.4, -2.9), (-0.7, 0, s * -0.2))              # forepaws holding a grain
        del a
    seg, pv = body, (0, -1.0, 3)
    for k in range(3):
        w = 0.75 - k * 0.17
        t = seg.add(Part(f"tail{k + 1}", pv, ((0.1, 0.15, 0.2)[k], 0, 0)))
        t.box("pink", -w / 2, -w / 2, 0, w, w, 2.3)
        for i in range(2):
            t.box("pink", -w / 2 - 0.08, -w / 2 - 0.08, 0.3 + i * 1.1, w + 0.16, w + 0.16, 0.4)
        seg, pv = t, (0, 0, 2.2)
    return root


def packstrider():
    """A tall, long-legged pack beast with a shaggy neck, a bell on a rope collar and saddlebags."""
    fur, dark = "strider_hide", dk("strider_hide")
    root, body = beast(8, 8, 14, 16, 2.3, fur, dark, "ox_belly", "hoof", "hoof", coat=(2, 5, 4.0), thigh=0.95)
    neck = body.add(Part("neck", (0, -6, -6), (0.9, 0, 0)))
    neck.box(fur, -2.1, -4.0, -2.2, 4.2, 5.4, 4.6)
    neck.box(fur, -1.8, -10, -1.8, 3.6, 6.6, 3.6)
    for i in range(5):                                                        # a beard of hair down the throat, a mane down the back
        lock(neck, dark if i % 2 else fur, (0.5 * (-1) ** i, -8.8 + i * 2.0, -1.8), (-0.5, 0, 0.1 * (-1) ** i), 1.8, 3.6, 0.9)
        for s in (1, -1):
            lock(neck, dark, (s * 0.7, -9.2 + i * 2.0, 1.7), (0.7, 0, s * -0.3), 1.2, 3.0, 0.8)
    for i in range(8):                                                        # twisted rope collar
        a = i * math.pi / 4
        q = kid(neck, (math.sin(a) * 2.5, -1.4, -math.cos(a) * 2.6), (0, -a, 0.35))
        q.box("rope", -1.2, -0.45, -0.4, 2.4, 0.9, 0.8)
    head = neck.add(Part("head", (0, -10, 0), (-0.9, 0, 0)))
    head.box(fur, -1.9, -3.0, -3.0, 3.8, 3.8, 4.2)
    A.muzzle(head, face(fur, dark), -2.6, 4.2, 3.2, 2.5, 3.0, 2.3, -2.6, nose=0.8, tooth_n=0, fang_h=0, snarl=0)
    head.box("lip", -1.0, -0.2, -6.9, 2.0, 0.6, 0.6)
    for i in range(3):
        lock(head, dark, ((i - 1) * 0.9, -3.1, -1.8), (-0.5, 0, (1 - i) * 0.15), 1.2, 2.6, 0.6)
    for side, s in (("l", 1), ("r", -1)):
        soft_eye(head, s, (1.65, -1.9, -2.8), 1.1, 0.95, "eye_black", dark, yaw=0.75)
        kid(head, (s * 1.6, -2.7, -2.9), (0.2, s * -0.7, 0)).box(dark, -0.9, -0.3, -0.4, 1.8, 0.5, 0.9, s < 0)
        e = head.add(Part(f"ear_{side}", (s * 1.3, -2.9, 0.2), (0.1, s * -0.3, s * 0.35)))
        A.ear(e, s, fur, "pink", 1.4, 3.4, 0.7, tip=dark)
        bag = body.add(Part(f"bag_{side}", (s * 4, -6, 0)))
        sb(bag, "saddlebag", s, 0, 0, -3.6, 2.5, 5, 7.2)
        sb(bag, "saddlebag", s, 0.3, 0.6, -4.0, 1.9, 4.0, 8.0)
        q = kid(bag, (s * 0.2, -0.3, 0), (0, 0, s * -0.06))
        sb(q, dk("saddlebag"), s, 0, 0, -3.8, 2.8, 2.2, 7.6)                  # flap
        for z in (-2.2, 1.6):
            sb(bag, "rope", s, 2.5, -0.4, z, 0.5, 4.4, 0.7)
            sb(bag, "brass", s, 2.8, 2.0, z - 0.1, 0.35, 0.9, 0.9)
        sb(bag, "rope", s, -0.4, -2.6, -4.4, 1.2, 1.2, 8.8)                    # rolled blanket on top
        sb(bag, "echo_cloth" if s > 0 else "comb_red", s, -0.8, -3.2, -3.6, 2.4, 2.4, 7.2)
    body.box("saddlebag", -4.3, -8.6, -3.4, 8.6, 0.8, 6.8)                     # pack cloth and girth
    body.box("rope", -4.2, -8.0, -1.0, 8.4, 8.6, 0.8)
    body.box("rope", -4.2, -8.0, 2.0, 8.4, 8.6, 0.8)
    bell = neck.add(Part("bell", (0, -1, -2.8)))
    bell.box("bell", -0.4, -0.4, -0.4, 0.8, 0.8, 0.8)
    bell.box("bell", -0.8, 0.2, -0.8, 1.6, 1.0, 1.6)
    bell.box("bell", -1.1, 1.0, -1.1, 2.2, 1.2, 2.2)
    bell.box("lantern_iron", -0.3, 2.0, -0.3, 0.6, 0.7, 0.6)
    jaw = head.add(Part("jaw", (0, 0.4, -2.8)))
    A.lower_jaw(jaw, face(fur, dark), 3.8, 2.6, 2.0, h=0.9, tooth_n=0, fang_h=0)
    A.beard(jaw, dark, (0, 0.8, -2.4), 3, 2.2, 0.6, 0.8, 0.6, 0.2)
    fur_tail(body, fur, dark, 2, 3, 1.7, (0, -7, 6.8), (-0.9, -0.2), n=4)
    return root


# ================================================================= NATURE

def bracken_doe():
    """A slim forest deer whose antlers are living fern fronds."""
    fur, dark, pale = "doe_fur", dk("doe_fur"), "doe_spots"
    root, body = beast(5.6, 6, 12, 11, 1.7, fur, dark, pale, "hoof", "hoof", coat=(2, 5, 2.4), thigh=1.05, deep=0.8)
    for s in (1, -1):                                                         # rows of pale spots over the back
        for r in range(2):
            for i in range(5):
                sb(body, pale, s, 2.75 - r * 0.5, -5.2 - r * 0.75 + (i % 2) * 0.35, -4.4 + i * 2.0, 0.5, 0.75, 0.8)
    neck = body.add(Part("neck", (0, -5, -4.8), (0.7, 0, 0)))
    neck.box(fur, -1.7, -3.0, -1.9, 3.4, 4.2, 4.0)
    neck.box(fur, -1.35, -7, -1.4, 2.7, 4.6, 2.8)
    for i in range(3):
        lock(neck, pale, (0, -5.8 + i * 2.0, -1.4 - i * 0.2), (-0.45, 0, 0), 1.6, 2.5, 0.6)
    head = neck.add(Part("head", (0, -7, 0), (-0.7, 0, 0)))
    head.box(fur, -1.7, -2.8, -2.4, 3.4, 3.2, 3.4)
    A.muzzle(head, face(fur, dark), -2.0, 3.0, 2.5, 1.7, 2.3, 1.7, -2.2, nose=0.6, tooth_n=0, fang_h=0, snarl=0)
    head.box(pale, -0.9, -0.2, -4.6, 1.8, 0.5, 2.6)
    for side, s in (("l", 1), ("r", -1)):
        soft_eye(head, s, (1.45, -1.6, -2.0), 1.05, 1.05, "eye_black", pale, yaw=0.8)
        e = head.add(Part(f"ear_{side}", (s * 1.6, -2.4, 0.3), (0, s * -0.35, s * 1.05)))
        A.ear(e, s, fur, "pink", 1.6, 3.4, 0.6, tip=dark, tuft=pale)
        a = head.add(Part(f"antler_{side}", (s * 1.0, -2.8, -0.4), (-0.25, 0, s * 0.35)))
        a.box("bark", -0.4, -2.0, -0.4, 0.8, 2.2, 0.8)
        for k in range(2):                                                    # two fern fronds, leaflets both sides, tip curled
            fr = a.add(Part(f"frond_{side}{k + 1}", (0, -1.0 - k * 0.8, 0), (-0.25 + k * 0.7, 0, s * (0.35 - k * 0.15))))
            stem, y = fr, 0.0
            for j in range(3):
                l = 2.4 - j * 0.5
                q = kid(stem, (0, y, 0), (0.28 * j, 0, s * -0.16))
                q.box("fern", -0.2, -l, -0.2, 0.4, l + 0.1, 0.4)
                for m in range(2):
                    for t in (1, -1):
                        lf = kid(q, (0, -0.5 - m * l * 0.45, 0), (0, 0, t * 1.05))
                        ln = (1.7 - j * 0.4) * (1.0 - m * 0.15)
                        lf.box("leaf" if (j + m) % 2 else "fern", -0.35, -ln, -0.12, 0.7, ln, 0.24)
                stem, y = q, -l
            c = kid(stem, (0, y, 0), (0.9, 0, 0))
            c.box("fern", -0.3, -0.9, -0.3, 0.6, 1.0, 0.6)
    jaw = head.add(Part("jaw", (0, 0.1, -2.2)))
    A.lower_jaw(jaw, face(pale, dark), 2.6, 1.9, 1.3, h=0.6, tooth_n=0, fang_h=0)
    tl = body.add(Part("tail1", (0, -5.2, 6.2), (0.35, 0, 0)))
    lock(tl, fur, (0, -0.2, 0.2), (0.1, 0, 0), 1.6, 2.8, 0.7)
    lock(tl, pale, (0, 0, -0.2), (0.2, 0, 0), 2.0, 2.8, 0.7)
    return root


def shardhare():
    """A snow-white hare whose ear tips and back have grown violet crystal."""
    fur, dark = "hare_white", dk("hare_white")
    root, body = beast(3.8, 4, 6, 3, 1.3, fur, dark, fur, fur, "paw", coat=(2, 4, 1.6), claw="claw", deep=0.4, thigh=1.25)
    body.box(fur, -2.1, -3.6, 0.2, 4.2, 3.6, 3.0)
    for i, (z, h) in enumerate(((-1.6, 1.4), (0.0, 2.0), (1.6, 1.5))):
        A.shard(body, "crystal", (0.2 * (-1) ** i, -3.9, z), (-0.5, 0, 0.2 * (-1) ** i), 0.8, h)
        for s in (1, -1):
            A.shard(body, "crystal", (s * 0.8, -3.7, z + 0.5), (-0.6, 0, s * 0.7), 0.5, h * 0.6)
    head = body.add(Part("head", (0, -3.4, -2.8)))
    head.box(fur, -1.5, -2.8, -2.0, 3.0, 2.9, 2.6)
    head.box(fur, -1.1, -2.0, -2.8, 2.2, 1.9, 1.2)
    head.box("pink", -0.35, -1.7, -3.0, 0.7, 0.45, 0.4)
    head.box("tooth", -0.35, -0.3, -2.9, 0.7, 0.5, 0.3)
    for side, s in (("l", 1), ("r", -1)):
        soft_eye(head, s, (1.25, -1.7, -1.9), 0.85, 0.9, "eye_black", dark, yaw=0.85)
        c = kid(head, (s * 0.7, -0.8, -2.5), (0.1, s * -0.35, 0))
        c.box(fur, -0.6, -0.5, -0.5, 1.2, 1.0, 1.0, s < 0)
        for i in range(2):
            sb(kid(head, (s * 0.8, -0.8 + i * 0.3, -2.8), (0, s * 0.5, s * (0.1 - i * 0.2))), dark, s, 0, -0.05, -0.05, 1.8, 0.1, 0.1)
        lock(head, fur, (s * 1.3, -1.6, -0.6), (0.7, 0, s * -0.4), 0.8, 1.6, 0.5)
        e = head.add(Part(f"ear_{side}", (s * 0.8, -2.7, 0.2), (-0.25, s * -0.2, s * 0.2)))
        e.box(fur, -0.65, -3.4, -0.3, 1.3, 3.6, 0.6, s < 0)
        e.box("pink", -0.4, -3.2, -0.42, 0.8, 3.0, 0.2, s < 0)
        e.box(fur, -0.5, -4.2, -0.28, 1.0, 1.0, 0.56, s < 0)
        A.shard(e, "crystal", (0, -3.9, 0), (0, 0, 0), 0.9, 2.4)
        A.shard(e, "crystal", (s * 0.4, -3.6, 0), (0, 0, s * 0.5), 0.55, 1.4)
    jaw = head.add(Part("jaw", (0, -0.2, -1.8)))
    jaw.box(fur, -0.7, 0, -0.9, 1.4, 0.6, 1.2)
    jaw.box("mouth", -0.45, -0.1, -0.9, 0.9, 0.2, 0.9)
    tl = body.add(Part("tail1", (0, -2.8, 3)))
    for i in range(5):
        a = i * 2 * math.pi / 5
        kid(tl, (0, 0, 0.2), (math.cos(a) * 0.5, math.sin(a) * 0.5, 0)).box(fur, -0.6, -0.6, 0, 1.2, 1.2, 1.4)
    return root


def glowshell_snail():
    """A forest snail under a coiled shell of glowing mushroom flesh."""
    flesh, dark = "snail_body", dk("snail_body")
    root = Part("root")
    body = root.add(Part("body", (0, 24, 0)))
    body.box(flesh, -2.2, -2.8, -6, 4.4, 2.6, 11.5)
    body.box(flesh, -1.7, -3.4, -5.6, 3.4, 1.0, 9)
    for i in range(7):                                                        # rippling edge of the foot
        for s in (1, -1):
            q = kid(body, (s * 2.1, -0.6, -5.4 + i * 1.75), (0, 0, s * (0.18 + 0.12 * (i % 2))))
            sb(q, dark if i % 2 else flesh, s, -0.4, -0.5, 0, 1.3, 1.0 , 1.7)
    shell = body.add(Part("shell", (0, -3, 1)))
    n = 13                                                                    # the coil: blocks along a spiral, shrinking inwards
    for i in range(n):
        a = 2.4 - i * 0.62
        r = 3.6 * (1 - i / n * 0.82)
        w = 3.4 * (1 - i / n * 0.45)
        q = kid(shell, (0, -4.2 - math.cos(a) * r * -1.0, math.sin(a) * r), (-a, 0, 0))
        wx = 4.2 + 3.4 * i / n                                                # narrow at the rim, wide at the hub, like a real whorl
        m = "glowcap" if i % 2 else "glowcap_dk"
        q.box(m, -wx * 0.34, -w * 0.52, -w * 0.5, wx * 0.68, w * 1.04, w)
        q.box(m, -wx / 2, -w * 0.34, -w * 0.46, wx, w * 0.72, w * 0.92)
        if i % 2 == 0 and i < 9:                                              # growth ridges
            q.box("glowcap", -wx * 0.38, -w * 0.62, -w * 0.12, wx * 0.76, w * 1.1, w * 0.24)
        if i % 3 == 0 and i < 8:                                              # little mushrooms growing out of it
            for s in (1, -1):
                m = kid(q, (s * wx * 0.42, w * 0.3, 0), (0, 0, s * -1.2))
                m.box(flesh, -0.3, 0, -0.3, 0.6, 1.4, 0.6)
                m.box("glowcap", -0.9, 1.2, -0.9, 1.8, 0.7, 1.8)
    shell.box("glowcap", -4.2, -4.9, -0.7, 8.4, 1.4, 1.4)
    shell.box(flesh, -2.6, -1.0, -3.6, 5.2, 1.3, 1.0)
    head = body.add(Part("head", (0, -2, -5.8)))
    head.box(flesh, -1.9, -2.2, -1.8, 3.8, 3.0, 2.6)
    head.box(flesh, -1.4, -1.8, -2.5, 2.8, 2.2, 1.0)
    head.box("lip", -0.8, -0.1, -2.7, 1.6, 0.35, 0.5)
    for side, s in (("l", 1), ("r", -1)):
        e = head.add(Part(f"ear_{side}", (s * 1.1, -2.0, -1.2), (0.15, 0, s * 0.3)))
        e.box(flesh, -0.45, -1.6, -0.45, 0.9, 1.8, 0.9, s < 0)
        q = kid(e, (0, -1.5, 0), (0.15, 0, s * 0.1))
        q.box(flesh, -0.32, -2.2, -0.32, 0.64, 2.4, 0.64, s < 0)
        q.box("glowcap", -0.65, -3.3, -0.65, 1.3, 1.3, 1.3, s < 0)
        q.box("eye_black", -0.3, -2.95, -0.8, 0.6, 0.6, 0.3, s < 0)
        t = kid(head, (s * 0.8, -0.2, -2.3), (0.4, s * -0.3, 0))
        t.box(flesh, -0.25, -0.25, -1.1, 0.5, 0.5, 1.2, s < 0)
        t.box("glowcap", -0.3, -0.3, -1.3, 0.6, 0.6, 0.4, s < 0)
    seg = body.add(Part("seg1", (0, -1, 5.2)))
    seg.box(flesh, -1.7, -1.5, 0, 3.4, 2.4, 1.8)
    seg.box(flesh, -1.1, -0.9, 1.6, 2.2, 1.8, 1.6)
    seg.box(flesh, -0.5, -0.2, 3.0, 1.0, 1.1, 1.2)
    return root


def stiltwader():
    """A tall white marsh bird with a black cap and wing tips and a needle bill."""
    white, black = "wader_white", "wader_black"
    root, body = fowl(5, 5, 9, 14, white, dk("wader_white"), white, "wader_leg", flight=white, tips=black, lw=0.8, toe=1.5)
    neck = body.add(Part("neck", (0, -4.2, -3.8), (0.75, 0, 0)))
    neck.box(white, -1.3, -3.4, -1.3, 2.6, 4.2, 2.6)
    n2 = kid(neck, (0, -3.2, 0), (-0.75, 0, 0))
    n2.box(white, -1.0, -3.0, -1.0, 2.0, 3.2, 2.0)
    for i in range(4):
        lock(neck, white, (0.4 * (-1) ** i, -2.8 + i * 1.0, -1.2), (-0.2, 0, 0.12 * (-1) ** i), 1.2, 2.6, 0.5)
    head = n2.add(Part("head", (0, -3.0, -0.2), (0, 0, 0)))
    n2.name = "neck_top"
    bird_head(head, white, white, "wader_leg", 2.5, 5.0, bw=0.8, bh=0.75)
    head.box(black, -1.2, -2.9, -1.1, 2.4, 0.7, 2.4)
    for i in range(3):                                                        # cap plumes
        lock(head, black, ((i - 1) * 0.5, -2.5, 1.0), (1.25 - 0.1 * i, 0, (i - 1) * -0.2), 0.6, 3.4 - (i % 2) * 0.8, 0.4)
    feather_tail(body, (0, -3.6, 3.8), (-0.1, 0, 0), (white, black), 5, 4.0, 1.4)
    return root


def steam_toad():
    """A fat hot-spring toad with vents down its back that breathe steam."""
    skin, dark, belly = "toad_skin", dk("toad_skin"), "toad_belly"
    root = Part("root")
    body = root.add(Part("body", (0, 21, 0)))
    body.box(skin, -3.8, -4.4, -4, 7.6, 4.8, 5)
    body.box(skin, -4.2, -4.0, -1.6, 8.4, 4.2, 4.6)
    body.box(skin, -3.0, -3.4, 2.4, 6.0, 3.4, 2.0)
    body.box(skin, -2.8, -5.0, -3.4, 5.6, 1.0, 5.6)
    body.box(belly, -3.4, -1.2, -4.3, 6.8, 2.0, 7.6)
    A.rubble(body, [dark, skin, "toad_belly"], (-4.0, -4.9, -3.6, 8.0, 4.0, 7.4), 26, 5, (0.7, 1.5), 0.8, ("u", "w", "e", "u", "s"))
    head = body.add(Part("head", (0, -2.8, -4)))
    head.box(skin, -3.8, -2.4, -2.4, 7.6, 3.0, 3.0)
    head.box(skin, -3.2, -2.0, -3.6, 6.4, 2.5, 1.6)
    head.box(skin, -2.2, -1.6, -4.1, 4.4, 1.9, 0.8)
    head.box("lip", -3.3, 0.25, -3.8, 6.6, 0.4, 3.6)
    for s in (1, -1):
        sb(head, "socket", s, 0.6, -1.4, -4.25, 0.4, 0.35, 0.3)
        q = kid(head, (s * 2.3, -2.5, -1.7), (0, s * -0.35, s * 0.15))         # bulging eyes with a slit
        q.box(skin, -1.2, -1.3, -1.0, 2.4, 1.9, 2.3, s < 0)
        q.box("socket", -0.95, -0.95, -1.15, 1.9, 1.25, 0.4, s < 0)
        q.box("eye_amber", -0.8, -0.8, -1.3, 1.6, 0.95, 0.4, s < 0)
        q.box("socket", -0.55, -0.45, -1.4, 1.1, 0.25, 0.3, s < 0)
        A.eyelid(q, skin, (-0.8, -0.8, -1.4, 1.6, 0.95, 0.5))
        q.box(dark, -1.3, -1.6, -1.35, 2.6, 0.6, 2.4, s < 0)
        g = kid(head, (s * 3.4, -1.2, 0.4), (0, s * 0.35, s * 0.2))            # poison gland behind the eye
        sb(g, dark, s, -0.8, -0.8, -0.6, 1.5, 1.6, 2.6)
    jaw = head.add(Part("jaw", (0, 0.5, -0.6)))
    jaw.box(belly, -3.3, 0, -2.8, 6.6, 1.0, 3.2)
    jaw.box(belly, -2.4, 0, -3.4, 4.8, 0.8, 0.8)
    jaw.box("mouth", -2.8, -0.2, -2.8, 5.6, 0.3, 3.0)
    jaw.box("tongue_pink", -1.0, -0.45, -2.8, 2.0, 0.4, 2.8)
    sac = head.add(Part("sac", (0, 1, -1.5)))
    sac.box(belly, -2.4, 0, -1.6, 4.8, 1.6, 3.0)
    sac.box(belly, -1.8, 0.4, -2.0, 3.6, 1.6, 3.4)
    vent = body.add(Part("mane", (0, -5, 0)))
    for i, (x, z) in enumerate(((-2, -1), (1.7, 1.2), (0, -2.6), (-0.4, 1.6), (2.2, -1.4))):
        q = kid(vent, (x, 0.2, z), (-0.1, 0, x * 0.1))                         # stubby chimneys with a crust round the lip
        q.box("stone_plate", -0.8, -1.0, -0.8, 1.6, 1.2, 1.6)
        q.box(dark, -0.6, -1.4, -0.6, 1.2, 0.6, 1.2)
        q.box("steam", -0.35, -1.8, -0.35, 0.7, 0.8, 0.7)
        kid(q, (0, -1.8, 0), (0.3, 0.5, 0.3 * (-1) ** i)).box("steam", -0.4, -1.1, -0.4, 0.8, 0.9, 0.8)
    for name, s in (("fl", 1), ("fr", -1)):
        sprawl_leg(root, name, s, (3.0, 20.6, -2.6), 1.3, 0.5, 1.5, skin, dark, claw=dark, toes=4, mitten=1.0)
    for name, s in (("bl", 1), ("br", -1)):                                   # big folded hind legs
        p = A.named_leg(root, (f"leg_{name}",), (s * 3.6, 20.4, 3.0), s, 2.9, [(-1.0, 0.5, 2.0, 1.8, 3.4, 2.4, skin), (1.1, 0.5, 1.6, 1.3, 1.8, 1.4, skin)])
        A.rubble(p[0], [dark], (-1.0, -0.6, -1.4, 2.0, 2.6, 2.6), 5, 9 + s, (0.6, 1.1), 0.7, ("w", "e", "n"))
        A.paw(p[-1], s, 2.6, 4.2, skin, skin, dark, toes=4, h=0.7, cl=0.4)
    return root


def shoot_badger():
    """A black-and-white badger that lives on bamboo shoots; form 2 carries one in its jaws."""
    grey, white, black = "badger_grey", "badger_white", "badger_black"
    root, body = beast(7, 5, 11, 3, 2.1, grey, black, black, black, "paw", coat=(3, 6, 2.6), lower=black, claw="tooth", deep=0.8, toes=5)
    A.ridge(body, white, -4.9, (-4.6, 4.4, 6), 1.9, 1.3, 0.6, lean=-1.2, fan=0.2, cols=2, tip=grey)
    head = body.add(Part("head", (0, -3, -5.2)))
    head.box(white, -2.3, -3.2, -2.8, 4.6, 3.6, 3.4)
    head.box(white, -1.6, -3.7, -2.2, 3.2, 0.8, 2.6)
    A.muzzle(head, face(white, white), -2.6, 3.4, 2.6, 1.6, 2.2, 1.5, -2.0, nose=0.75, tooth_n=2, fang_h=0.8, snarl=0)
    for side, s in (("l", 1), ("r", -1)):
        b = kid(head, (s * 1.3, -2.4, -2.7), (0.35, s * -0.25, 0))              # the black stripe from nose to ear
        b.box(black, -0.65, -0.9, -2.0, 1.3, 1.5, 2.4, s < 0)
        sb(head, black, s, 1.0, -3.4, -2.9, 1.35, 2.5, 3.6)
        A.eye(head, s, (1.55, -1.9, -2.9), 0.75, 0.6, (black, "eye_amber2"), yaw=0.5, tilt=0.15, brow=black)
        for i in range(2):
            lock(head, white, (s * 2.2, -1.6 + i * 1.1, -0.8), (0.95, 0, s * -0.4), 1.0, 2.2, 0.6, tip=grey)
        e = head.add(Part(f"ear_{side}", (s * 1.8, -3.2, 0.0), (-0.1, s * -0.3, s * 0.4)))
        e.box(black, -0.75, -1.0, -0.3, 1.5, 1.3, 0.6, s < 0)
        e.box(white, -0.55, -1.4, -0.25, 1.1, 0.5, 0.5, s < 0)
    jaw = head.add(Part("jaw", (0, -0.1, -2.6)))
    A.lower_jaw(jaw, face(white, black), 3.0, 2.0, 1.3, h=0.7, tooth_n=2, fang_h=0.6)
    bam = jaw.add(Part("f2_shoot", (0, 0.0, -1.8), (0, 0, 1.5708)))
    for i in range(4):
        bam.box("bamboo", -0.45, -3.4 + i * 1.75, -0.45, 0.9, 1.6, 0.9)
        bam.box(dk("bamboo"), -0.55, -1.9 + i * 1.75, -0.55, 1.1, 0.25, 1.1)
    for s in (1, -1):
        for i in range(2):
            kid(bam, (0, s * 3.0, 0), (0.5 * (i * 2 - 1), 0, 0.5 if s > 0 else 2.6)).box("leaf", -0.35, -2.2, -0.1, 0.7, 2.2, 0.2)
    fur_tail(body, grey, white, 1, 2.2, 1.9, (0, -3.6, 5.4), (0.2,), n=5)
    return root


def glimmerfin():
    """A small river fish with fins of light."""
    root = Part("root")
    body = root.add(Part("body", (0, 22, 0)))
    dark = dk("fin_body")
    body.box("fin_body", -1.0, -2.6, -2.8, 2.0, 3.2, 4.8)
    body.box("fin_body", -1.25, -2.0, -2.2, 2.5, 2.0, 3.6)
    body.box("wader_white", -0.7, 0.2, -2.6, 1.4, 0.5, 4.2)
    A.scale_side(body, dark, 1.2, (-2.2, -1.3, -0.4), (-2.0, 1.8, 4), 0.95, 0.25, 0.12)
    A.fan(body, "fin_glow", "fin_glow", (0, -2.4, -0.2), 5, 2.2, 0.8, 0.35, -1.0, t=0.18)
    A.fan(body, "fin_glow", "fin_glow", (0, 0.4, 0.8), 3, 1.4, 0.6, -2.2, -2.9, t=0.16)
    head = body.add(Part("head", (0, -1, -2.6)))
    head.box("fin_body", -0.95, -1.5, -1.2, 1.9, 2.5, 1.6)
    head.box("fin_body", -0.65, -1.0, -2.0, 1.3, 1.8, 1.0)
    head.box("lip", -0.45, 0.1, -2.3, 0.9, 0.35, 0.5)
    for s in (1, -1):
        soft_eye(head, s, (0.85, -0.6, -1.0), 0.7, 0.7, "fin_glow", "socket", yaw=1.1)
        q = kid(head, (s * 0.95, -0.2, 0.2), (0, s * 0.35, 0))                 # gill cover
        sb(q, dark, s, -0.15, -1.0, -0.4, 0.35, 1.9, 1.0)
    jaw = head.add(Part("jaw", (0, 0.4, -0.8)))
    jaw.box("fin_body", -0.5, 0, -1.3, 1.0, 0.5, 1.5)
    seg = body.add(Part("seg1", (0, -1, 1.8)))
    seg.box("fin_body", -0.8, -1.2, 0, 1.6, 2.1, 1.4)
    seg.box("fin_body", -0.55, -0.8, 1.2, 1.1, 1.4, 1.0)
    t = seg.add(Part("seg2", (0, 0, 2)))
    for k in (1, -1):                                                         # forked tail of rays
        for i in range(4):
            q = kid(t, (0, 0, 0), (k * (0.18 + i * 0.22), 0, 0))
            q.box("fin_glow", -0.1, -0.25, 0, 0.2, 0.5, 2.0 + i * 0.35)
    for side, s in (("l", 1), ("r", -1)):
        f = body.add(Part(f"wing_{side}", (s * 1.2, -0.2, -1), (0, 0, s * 0.6)))
        for i in range(3):
            q = kid(f, (0, 0, 0.2), (0, s * (-0.2 - i * 0.35), 0))
            sb(q, "fin_glow", s, 0, -0.08, -0.25, 2.2 - i * 0.2, 0.16, 0.6)
    return root


def petal_wisp():
    """A drifting flower spirit: a lit heart inside layered petals, stamens for feelers."""
    root = Part("root")
    body = root.add(Part("body", (0, 16, 0)))
    pd = dk("wisp_petal", 0.6)
    body.box("wisp_core", -1.2, -2.7, -1.2, 2.4, 2.4, 2.4)
    body.box("wisp_core", -0.8, -3.1, -0.8, 1.6, 3.2, 1.6)
    for r, (n, y, tilt, l) in enumerate(((5, -0.4, 0.95, 2.4), (5, -0.1, 1.55, 2.9), (4, 0.2, 2.2, 1.8))):  # rings of petals, opening downwards
        for i in range(n):
            a = i * 2 * math.pi / n + r * 0.6
            q = kid(body, (math.sin(a) * 0.9, y, -math.cos(a) * 0.9), (0, -a, 0))
            p = kid(q, (0, 0, 0), (tilt, 0, 0))
            m = pd if r == 1 else "wisp_petal" if r == 0 else "leaf"
            p.box(m, -0.8, -l * 0.7, -0.12, 1.6, l * 0.75, 0.24)
            p.box(m, -0.5, -l, -0.1, 1.0, l * 0.35, 0.2)
    for s in (1, -1):
        sb(body, "socket", s, 0.3, -2.2, -1.3, 0.5, 0.7, 0.2)
        q = kid(body, (s * 0.5, -3.0, -0.4), (0.5, 0, s * 0.35))
        q.box("wisp_petal", -0.1, -1.9, -0.1, 0.2, 2.0, 0.2)
        q.box("wisp_core", -0.3, -2.4, -0.3, 0.6, 0.6, 0.6)
    for side, s in (("l", 1), ("r", -1)):
        w = body.add(Part(f"wing_{side}", (s * 1.2, -2, 0)))
        for i in range(3):
            q = kid(w, (0, -0.05 * i, 0), (0, s * (-0.5 + i * 0.4), 0))
            sb(q, "wisp_petal" if i % 2 else pd, s, 0, -0.1, -0.7, 2.8, 0.2, 1.5)
            sb(q, "wisp_petal", s, 2.6, -0.08, -0.45, 1.3, 0.16, 1.0)
        w2 = body.add(Part(f"wing_{side}2", (s * 1.2, -1.2, 0.5), (0, -0.6 * s, 0)))
        sb(w2, pd, s, 0, -0.1, -0.6, 2.0, 0.2, 1.3)
        sb(w2, "wisp_petal", s, 1.8, -0.08, -0.4, 1.2, 0.16, 0.9)
    for i in range(3):
        a = i * 2 * math.pi / 3
        o = body.add(Part(f"orb{i + 1}", (math.cos(a) * 3.5, -1.5, math.sin(a) * 3.5)))
        kid(o, (0, 0, 0), (0.6, 0.4, 0.3)).box("wisp_petal", -0.5, -0.1, -0.7, 1.0, 0.2, 1.4)
        o.box("wisp_core", -0.2, -0.3, -0.2, 0.4, 0.4, 0.4)
    return root


def driftmote():
    """Specks of living light: each a tiny four-pointed star."""
    root = Part("root")
    body = root.add(Part("body", (0, 14, 0)))

    def star(p, k, seed):
        q = kid(p, (0, 0, 0), (seed * 0.7, seed * 1.3, seed * 0.4))
        q.box("mote", -0.35 * k, -0.35 * k, -0.35 * k, 0.7 * k, 0.7 * k, 0.7 * k)
        for ax in ((0.16, 1.1, 0.16), (1.1, 0.16, 0.16), (0.16, 0.16, 1.1)):
            q.box("mote", -ax[0] * k / 2 * 1.0, -ax[1] * k / 2, -ax[2] * k / 2, ax[0] * k, ax[1] * k, ax[2] * k)

    star(body, 1.7, 1)
    rng = random.Random(4)
    for i in range(7):
        star(body.add(Part(f"orb{i + 1}", (rng.uniform(-5, 5), rng.uniform(-4, 3), rng.uniform(-5, 5)))), rng.uniform(0.8, 1.4), i)
    return root


# ================================================================= DUNGEON

def coffer_maw():
    """A gate chest that is not a chest: rusted-chain legs, a fleshy tongue, crystal teeth along the lid."""
    root = Part("root")
    wood, iron, flesh = "chest_wood", "rust_iron", "maw_flesh"
    wd, idk = dk(wood), dk(iron)
    body = root.add(Part("body", (0, 18, 0)))
    body.box(wd, -6.5, -5.6, -6.5, 13, 5.6, 13)
    for i in range(3):                                                        # planks on every side, slightly uneven
        y, o = -5.9 + i * 2.0, 0.1 * (i % 2)
        body.box(wood, -7 - o, y, -7 - o, 14 + 2 * o, 1.8, 0.8)
        body.box(wood, -7 - o, y, 6.2 + o, 14 + 2 * o, 1.8, 0.8)
        for s in (1, -1):
            sb(body, wood, s, 6.2 + o, y, -6.9, 0.8, 1.8, 13.8)
    for s in (1, -1):
        for z in (-7.3, 5.9):                                                 # iron corners with nails
            sb(body, iron, s, 5.9, -6.2, z, 1.4, 6.4, 1.4)
            for y in (-5.4, -3.0, -0.8):
                sb(body, idk, s, 7.1, y, z + 0.5, 0.4, 0.5, 0.5)
        sb(body, iron, s, 2.6, -6.2, -7.4, 1.5, 6.4, 0.5)
        sb(body, iron, s, 2.6, -6.2, 6.9, 1.5, 6.4, 0.5)
        ring = kid(body, (s * 7.3, -3.2, 0), (0, 0, s * 0.2))                  # side handles
        ring.box(idk, -0.3, -0.4, -1.8, 0.6, 0.6, 3.6)
        for z in (-1.8, 1.3):
            ring.box(idk, -0.3, -0.2, z, 0.6, 2.0, 0.5)
        ring.box(idk, -0.3, 1.5, -1.8, 0.6, 0.5, 3.6)
    body.box(flesh, -6, -6.3, -6, 12, 0.8, 12)                                 # gums, uneven and wet
    A.rubble(body, [flesh, "mouth"], (-6, -6.3, -6, 12, 0.6, 12), 14, 5, (1.6, 3.4), 0.9, ("u",))
    lid = body.add(Part("lid", (0, -6, 7)))
    lid.box(wd, -6.5, -3.4, -13.4, 13, 3.4, 12.8)
    for i, (y, z0, d) in enumerate(((-1.8, -14, 14), (-3.4, -13.4, 12.8), (-4.7, -11.6, 9.2))):   # barrel lid of stepped planks
        lid.box(wood, -7, y, z0, 14, 1.7, d)
        for x in (-6.2, 0, 6.2):
            lid.box(iron, x - 0.8, y - 0.25, z0 - 0.3, 1.6, 1.8, d + 0.6)
    lid.box(flesh, -6.0, -0.4, -13, 12, 0.8, 12)
    lid.box("mouth", -4.6, 0.2, -11.6, 9.2, 0.6, 9)
    lid.box(iron, -1.6, -2.6, -14.8, 3.2, 3.6, 1.0)                            # the lock that breathes: an eye behind the keyhole
    lid.box("socket", -0.7, -1.8, -15.0, 1.4, 1.4, 0.5)
    lid.box("eye_amber", -0.45, -1.5, -15.15, 0.9, 0.8, 0.4)
    lid.box("socket", -0.25, -0.5, -15.0, 0.5, 1.1, 0.5)
    lid.box("brass", -1.3, -3.0, -14.7, 2.6, 0.5, 0.9)
    for s in (1, -1):                                                         # two rows of crystal teeth, long at the corners
        for k in range(4):
            x, h = 0.8 + k * 1.6, 1.7 + (k == 3) * 1.3 + (k % 2) * 0.5
            A.fang(lid, "tooth_crystal", (s * x, 0, -13.2), h, 1.0, (0.1, 0, s * -0.06))
            A.fang(body, "tooth_crystal", (s * (x - 0.6 if k else 0.3), -6.0, -6.5), h * 0.8, 0.9, (0.1, 0, 0), up=True)
        for k in range(4):
            A.fang(lid, "tooth_crystal", (s * 6.1, 0, -11 + k * 2.7), 1.6 + (k % 2) * 0.4, 0.9)
            A.fang(body, "tooth_crystal", (s * 5.8, -6.0, -4.6 + k * 2.7), 1.3, 0.8, up=True)
        e = kid(lid, (s * 3.8, -2.6, -14.0), (0.15, s * -0.12, s * -0.3))       # eyes that open between the planks
        e.box("socket", -1.3, -0.8, -0.6, 2.6, 1.6, 0.8, s < 0)
        e.box("eye_amber", -0.9, -0.45, -0.8, 1.8, 0.9, 0.5, s < 0)
        e.box("socket", -0.15, -0.45, -0.9, 0.3, 0.9, 0.3, s < 0)
        e.box(wd, -1.6, -1.3, -1.0, 3.2, 0.8, 1.3, s < 0)
    tongue = body.add(Part("tongue", (0, -6, -2)))
    tongue.box(flesh, -1.8, -0.8, -3.2, 3.6, 1.3, 5)
    t2 = kid(tongue, (0, 0, -3.0), (0.25, 0, 0))
    t2.box("tongue_pink", -1.5, -0.7, -3.2, 3.0, 1.1, 3.4)
    t3 = kid(t2, (0, 0, -3.0), (0.4, 0, 0))
    t3.box("tongue_pink", -1.1, -0.5, -2.4, 2.2, 0.8, 2.6)
    for s in (1, -1):
        kid(t3, (s * 0.5, 0, -2.2), (0.2, s * -0.35, 0)).box("tongue_pink", -0.45, -0.4, -1.8, 0.9, 0.6, 2.0)
    for i in range(4):
        tongue.box("mouth", -0.9 + (i % 2) * 1.2, -1.1, -2.6 + i * 1.0, 0.6, 0.4, 0.6)
    for name, sx, sz in (("fl", 1, -1), ("fr", -1, -1), ("bl", 1, 1), ("br", -1, 1), ("ml", 1, 0), ("mr", -1, 0)):
        lg = root.add(Part(f"leg_{name}", (sx * 6, 18, sz * 5)))
        for i in range(4):                                                    # links of chain, turned a quarter each time, ending in a hook
            q = kid(lg, (sx * 0.25 * math.sin(i * 1.4), 0.1 + i * 1.25, 0), (0, i * math.pi / 2 + 0.3, 0))
            for x in (-0.85, 0.45):
                q.box("chain", x, 0, -0.25, 0.4, 1.6, 0.5)
            q.box("chain", -0.85, -0.05, -0.25, 1.7, 0.4, 0.5)
            q.box("chain", -0.85, 1.3, -0.25, 1.7, 0.4, 0.5)
        lg.box(idk, -0.7, 5.0, -0.7, 1.4, 1.0, 1.4, sx < 0)
        kid(lg, (0, 5.5, -0.5), (0.3, 0, 0)).box(idk, -0.35, -0.3, -1.4, 0.7, 0.7, 1.6)
    return root


def delve_eel():
    """A stone-skinned eel that swims through rock; only the hot orange dorsal fin breaks the floor."""
    root = Part("root")
    st, dark = "eel_stone", dk("eel_stone")
    body = root.add(Part("body", (0, 20, 0)))
    body.box(st, -2.6, -4, -4, 5.2, 5, 8)
    body.box(st, -3.1, -3.2, -3.6, 6.2, 3.2, 7.4)
    body.box("ox_belly", -2.0, 0.6, -3.8, 4.0, 0.6, 7.6)
    A.rubble(body, [st, dark], (-3.1, -4, -4, 6.2, 4.6, 8), 22, 3, (1.2, 2.4), 0.7, ("u", "w", "e"))

    def sail(p, n, z0, dz, h, y):
        for i in range(n):                                                    # rays of the hot fin with a ragged skin between
            q = kid(p, (0, y, z0 + i * dz), (-0.35 - i * 0.08, 0, 0))
            hh = h * (0.7 + 0.3 * math.sin(math.pi * (i + 0.6) / n))
            q.box("eel_fin", -0.2, -hh * 0.86, -0.1, 0.4, hh * 0.9, dz * 0.95)
            q.box("ember", -0.32, -hh, -0.35, 0.64, hh, 0.6)

    sail(body, 5, -3.2, 1.6, 5.6, -3.6)
    for side in (1, -1):                                                      # digging fins
        f = kid(body, (side * 2.9, -0.4, -2.4), (0.2, side * -0.5, side * 0.35))
        for i in range(3):
            q = kid(f, (0, 0, i * 0.7), (0, side * -0.3 * i, 0))
            sb(q, st, side, 0, -0.35, -0.4, 2.8 - i * 0.4, 0.7, 0.9)
            sb(q, "claw", side, 2.6 - i * 0.4, -0.2, -0.25, 0.9, 0.4, 0.5)
    head = body.add(Part("head", (0, -2, -4)))
    head.box(st, -2.7, -2.6, -3.0, 5.4, 3.6, 3.6)
    head.box(st, -2.3, -2.2, -5.0, 4.6, 3.0, 2.4)
    head.box(st, -1.7, -1.6, -6.6, 3.4, 2.3, 2.0)
    head.box(dark, -1.0, -3.0, -5.6, 2.0, 0.9, 6.0)
    A.rubble(head, [st, dark], (-2.7, -2.6, -3.4, 5.4, 3.0, 4.0), 10, 6, (1.0, 2.0), 0.6, ("u", "w", "e"))
    for s in (1, -1):
        A.eye(head, s, (1.75, -1.5, -5.0), 1.1, 0.8, ("socket", "eye_amber"), yaw=0.7, tilt=0.3, brow=dark, slit="socket", blink=False)
        sb(head, "socket", s, 0.5, -1.2, -6.75, 0.5, 0.4, 0.3)
        A.teeth(head, "tooth_crystal", s, 1.2, 0.6, (-6.4, -2.2, 6), 1.2, dx=0.8, w=0.5)
        A.fang(head, "tooth_crystal", (s * 1.2, 0.5, -6.2), 2.0, 0.6)
        for i in range(3):                                                    # gill slits glowing hot
            sb(head, "ember", s, 2.6, -1.4 + i * 0.2, -1.4 + i * 1.0, 0.35, 1.8 - i * 0.2, 0.4)
        k = kid(head, (s * 1.5, 0.2, -6.0), (0.3, s * -0.6, 0))                # barbels
        k.box(dark, -0.15, -0.15, -2.4, 0.3, 0.3, 2.5)
    jaw = head.add(Part("jaw", (0, 1, -1)))
    A.lower_jaw(jaw, face(st, dark, tooth="tooth_crystal"), 5.4, 4.6, 3.0, h=1.4, tooth_n=5, fang_h=1.6)
    seg, pv = body, (0, -1.5, 4)
    for k in range(4):
        w = 5.4 - k * 1.1
        t = seg.add(Part(f"seg{k + 1}", pv, (0, 0, 0)))
        t.box(st, -w * 0.42, -w * 0.42, -0.1, w * 0.84, w * 0.84, 5.2)
        t.box(st, -w * 0.5, -w * 0.3, 0.2, w, w * 0.55, 4.8)
        A.rubble(t, [st, dark], (-w / 2, -w * 0.42, 0, w, w * 0.7, 5), 9, 11 + k, (0.9, 1.9), 0.6, ("u", "w", "e"))
        sail(t, 3, 0.4, 1.6, 4.0 - k * 0.8, -w * 0.36)
        seg, pv = t, (0, 0, 4.8)
    for a in (-0.4, 0, 0.4):
        kid(seg, (0, 0, 4.8), (a, 0, 0)).box("eel_fin", -0.2, -0.5, 0, 0.4, 1.0, 3.6)
    return root


def hushfang():
    """An eyeless sculk hound: bare dark hide, huge flared ear-membranes, glowing seams along the ribs."""
    skin, dark, glow = "hush_skin", dk("hush_skin"), "sculk_glow"
    root, body = beast(6.4, 7, 15, 10, 2.2, skin, dark, dark, skin, "paw", claw="tooth", thigh=0.95)
    for i in range(5):                                                        # ribs standing out of the hide, light between them
        z = -5.6 + i * 1.7
        for s in (1, -1):
            q = kid(body, (s * 3.1, -5.8, z), (0.18, 0, s * -0.06))
            sb(q, skin, s, -0.3, 0, -0.4, 0.8, 5.2 - i * 0.3, 0.8)
            sb(q, glow, s, -0.35, 0.6, 0.5, 0.5, 3.8 - i * 0.3, 0.6)
    for i in range(8):                                                        # knuckled spine
        q = kid(body, (0, -7.0, -6.4 + i * 1.85), (-0.35, 0, 0))
        q.box(dark, -0.7, -0.9, -0.6, 1.4, 1.4, 1.4)
        q.box(glow if i % 2 else dark, -0.25, -2.0 + abs(i - 2) * 0.12, -0.3, 0.5, 1.4, 0.6)
    neck = body.add(Part("neck", (0, -5, -7), (0.4, 0, 0)))
    neck.box(skin, -1.9, -4, -2, 3.8, 5, 4)
    for s in (1, -1):
        for i in range(2):
            kid(neck, (s * 1.8, -2.8 + i * 1.8, -1.2), (0.5, 0, 0)).box(dark, -0.35, -0.4, -0.8, 0.7, 0.8, 3.4, s < 0)  # sinews
    head = neck.add(Part("head", (0, -3.5, -1), (-0.4, 0, 0)))
    head.box(skin, -2.6, -3.6, -2.6, 5.2, 4.4, 4.2)
    head.box(skin, -2.0, -4.2, -2.0, 4.0, 0.9, 3.2)
    A.muzzle(head, face(skin, dark, nose="socket", tooth="tooth_crystal"), -2.4, 5.2, 4.2, 2.8, 3.0, 2.2, -2.4, nose=0.9, tooth_n=5, fang_h=2.0, snarl=3)
    head.box(dark, -2.4, -3.0, -3.0, 4.8, 1.4, 0.8)                            # smooth plate where the eyes should be, split by a seam of light
    head.box(glow, -0.2, -3.9, -3.1, 0.4, 2.4, 0.4)
    for i in range(3):
        for s in (1, -1):
            kid(head, (s * (0.8 + i * 0.6), -2.6, -3.05), (0, 0, s * 0.35)).box(glow, -0.12, -0.8, -0.1, 0.24, 1.5 - i * 0.2, 0.3)
    jaw = head.add(Part("jaw", (0, 0.7, -1.6)))
    A.lower_jaw(jaw, face(skin, dark, tooth="tooth_crystal", mouth=glow), 5.6, 3.6, 2.6, h=1.2, tooth_n=5, fang_h=1.7)
    for side, s in (("l", 1), ("r", -1)):
        e = head.add(Part(f"ear_{side}", (s * 2.6, -3, -0.4), (-0.2, s * -0.7, s * 0.55)))
        for i in range(5):                                                    # membranes on long finger bones
            a = -1.0 + i * 0.5
            q = kid(e, (0, 0, 0), (0, 0, a * 0.9))
            l = 6.4 - abs(i - 2) * 0.7
            q.box(dark, -0.25, -l, -0.25, 0.5, l, 0.5)
            q.box(glow, -0.3, -l - 0.6, -0.3, 0.6, 0.8, 0.6)
            if i < 4:
                m = kid(e, (0, 0, 0.05), (0, 0, (a + 0.25) * 0.9))
                m.box(skin, -1.4, -l * 0.86, -0.1, 2.8, l * 0.5, 0.2)
                m.box(skin, -0.8, -l * 0.5, -0.1, 1.6, l * 0.5, 0.2)
                m.box(glow, -0.15, -l * 0.75, -0.2, 0.3, l * 0.5, 0.2)
    scale_tail(body, skin, dark, dark, 3, 4, 2.2, (0, -5.6, 7.4), (0.1, -0.1), spike=0.5, end=glow)
    return root


def cinderling():
    """A knee-high ember imp: coal-crusted skin, a burning crack for a mouth, a hot coal carried in one hand."""
    skin, dark = "imp_skin", dk("imp_skin")
    root, body, head, e = person(4, 5, 4.6, 3.2, 5, 1.6, skin, lean=0.2, stoop=(-0.35, 0.4))
    A.rubble(body, ["coal"], (-2.3, -5.2, -1.6, 4.6, 3.4, 3.4), 16, 3, (0.9, 1.7), 0.7, ("s", "u", "s", "w", "e"))
    for i in range(3):                                                        # ridge of coals up the back, cracks alight
        A.shard(body, "coal", (0, -4.6 + i * 1.5, 1.7), (-0.9, 0, 0.15 * (-1) ** i), 1.0, 1.7)
        body.box("fire", -0.8 + i * 0.5, -3.8 + i * 1.0, -1.75, 0.9 - i * 0.2, 0.25, 0.3)
    head.box(skin, -2.3, -4.2, -2.2, 4.6, 4.2, 4.4)
    head.box(skin, -1.8, -4.8, -1.6, 3.6, 0.8, 3.2)
    head.box(dark, -1.6, -0.6, -2.5, 3.2, 0.9, 1.4)
    head.box("socket", -1.8, -1.9, -2.45, 3.6, 1.2, 0.5)                       # grin: fire behind crooked teeth
    head.box("fire", -1.6, -1.7, -2.5, 3.2, 0.8, 0.3)
    for i in range(5):
        A.fang(head, "coal", (-1.4 + i * 0.7, -1.95, -2.55), 0.55 + 0.2 * (i % 2), 0.4)
    kid(head, (0, -2.9, -2.2), (-0.3, 0, 0)).box(skin, -0.4, 0, -1.0, 0.8, 0.9, 1.2)
    for side, s in (("l", 1), ("r", -1)):
        A.eye(head, s, (1.1, -3.0, -2.3), 1.0, 0.8, ("socket", "fire"), yaw=0.2, tilt=0.35, brow="coal")
        hn = head.add(Part(f"ear_{side}", (s * 1.7, -4.4, 0), (0, 0, 0)))
        A.horn(hn, s, "coal", (0, 0, 0), (-0.2, 0, 0.55), ((1.2, 1.1, 0, 0), (1.1, 0.8, -0.3, -0.35), (0.9, 0.45, -0.3, -0.4)), tip="ember")
        q = kid(head, (s * 2.2, -2.6, 0.2), (0, s * -0.5, s * 0.25))           # long torn ears
        sb(q, skin, s, 0, -0.6, -0.2, 1.4, 1.2, 0.4)
        sb(q, dark, s, 1.3, -0.4, -0.15, 1.1, 0.7, 0.3)
        A.rubble(next(c for c in body.children if c.name == f"arm_{side}"), ["coal"], (-0.9, -0.8, -0.9, 1.8, 2.0, 1.8), 4, 5 + s, (0.7, 1.2), 0.6, ("u", "w", "e"))
        A.hand(e[f"arm_{side}"], s, 1.6, skin, "coal", fingers=3, fl=1.2, palm=0.7, claw=0.6, splay=0.2, y=0.0)
        A.paw(e[f"leg_{side}"], s, 1.9, 2.2, skin, dark, "coal", toes=3, h=0.0001 + 0.6, cl=0.7, y=-0.6)
    ra = next(c for c in body.children if c.name == "arm_r")
    hand = ra.add(Part("hand_r", (0, 4, 0)))
    c = kid(hand, (0, 1.3, -0.4), (0.4, 0.5, 0.2))
    c.box("fire", -0.9, -0.9, -0.9, 1.8, 1.8, 1.8)
    A.rubble(c, ["coal"], (-0.9, -0.9, -0.9, 1.8, 1.8, 1.8), 6, 8, (0.8, 1.3), 0.6, ("n", "s", "w", "e", "u"))
    seg = scale_tail(body, skin, None, dark, 2, 2.5, 1.1, (0, -0.6, 1.5), (0.35, -0.3))
    A.shard(seg, "fire", (0, 0, 2.2), (-1.4, 0, 0), 1.1, 2.0)
    return root


def rotspinner():
    """A pale fungus that rides a fallen gate monster's body; the host is slumped and stitched with mycelium."""
    skin, dark, fg = "host_rot", dk("host_rot"), "fungus_glow"
    root, body, head, e = person(11, 11, 8, 4.4, 11, 2.7, skin, lean=0.45, stoop=(-0.3, 0.34))
    for i in range(4):                                                        # ribs through the torn hide
        for s in (1, -1):
            q = kid(body, (0, -9.4 + i * 1.35, -2.3), (0, s * -0.15, s * 0.2))
            sb(q, "bone", s, 0.5, -0.3, -0.35, 2.9 - i * 0.2, 0.55, 0.6)
    body.box("socket", -2.0, -8.6, -2.35, 4.0, 4.4, 0.4)
    A.skirt(body, "echo_cloth", 7.4, 4.0, -1.4, 5.0, 4, rag=0.5)
    head.box(skin, -2.7, -6, -2.6, 5.4, 4.0, 5.4)
    head.box(skin, -2.2, -2.6, -2.5, 4.4, 1.6, 4.4)
    head.rot = (0.25, 0, 0.18)                                                # the head lolls: nobody is using it
    A.human_face(head, {"skin": skin, "dark": dark, "socket": "socket", "eye": fg, "lip": dark, "tooth": "tooth"}, 5.4, 6.0, 5.2, gaunt=True, mouth=False, nose=0.6, ears=0.7)
    jaw = head.add(Part("jaw", (0, -1.6, -1.2), (0.45, 0, 0)))
    jaw.box(skin, -2.0, 0.2, -1.7, 4.0, 1.2, 3.0)
    for i in range(6):
        head.box("tooth", -1.4 + i * 0.5, -1.2, -2.6, 0.38, 0.6, 0.4)
        jaw.box("tooth", -1.4 + i * 0.5, -0.3, -1.6, 0.38, 0.6, 0.4)
    for i, (x, z, h) in enumerate(((-1.6, 0.6, 2.4), (0.8, -0.8, 1.6), (1.8, 1.0, 3.0))):   # caps growing out of the skull
        m = kid(head, (x, -5.8, z), (0.1, 0, x * 0.14))
        m.box("fungus", -0.4, -h, -0.4, 0.8, h, 0.8)
        A.dome(kid(m, (0, -h, 0)), "fungus", 2.6, 1.3, 2.6, 0.4, 2, rim=fg)
    shell = body.add(Part("shell", (0, -11, 2), (0.3, 0, 0)))
    shell.box("fungus", -4.0, -3.4, -0.2, 8, 8.6, 3.4)
    shell.box("fungus", -3.0, -4.4, 0.6, 6, 10, 3.6)
    for i, (x, y, w) in enumerate(((0, -4.0, 9.6), (-2.6, -0.8, 6.0), (2.8, 0.6, 6.4), (-0.6, 3.4, 7.0))):   # brackets, one over another
        q = kid(shell, (x, y, 2.6), (0.55, 0, x * -0.05))
        A.dome(q, "fungus", w, 2.0, w * 0.8, 0.6, 3, rim=dk("fungus"))
        for k in range(4):
            q.box(fg, -w * 0.34 + k * w * 0.22, 0.4, -w * 0.12 + (k % 2) * w * 0.2, 0.7, 0.5, 0.7)
    for i in range(3):
        m = kid(shell, ((i - 1) * 2.0, -5.0, 1.4), (-0.15, 0, (i - 1) * 0.35))
        m.box("fungus", -0.6, -3.0 - (i == 1) * 1.4, -0.6, 1.2, 3.2 + (i == 1) * 1.4, 1.2)
        A.dome(kid(m, (0, -2.8 - (i == 1) * 1.4, 0)), fg, 3.2, 1.6, 3.2, 0.5, 3, rim="fungus")
    for i, (x, y) in enumerate(((-3, 1), (2.5, 3), (-1, 5))):
        st = shell.add(Part(f"orb{i + 1}", (x, y, 4)))
        st.box(fg, -0.3, -0.3, 0, 0.6, 0.6, 2.2)
        st.box(fg, -0.55, -0.55, 1.9, 1.1, 1.1, 1.1)
    for side, s in (("l", 1), ("r", -1)):
        for i in range(3):                                                    # threads holding the limbs together
            for p in (e[f"fore_{side}"], e[f"shin_{side}"]):
                kid(p, (0, 0.6 + i * 1.5, 0), (0.25 * (-1) ** i, 0, 0.3 * (-1) ** i)).box("moth_wing", -1.35, -0.12, -1.35, 2.7, 0.24, 2.7, s < 0)
        A.rubble(e[f"fore_{side}"], ["fungus", fg], (-1.2, 0.4, -1.2, 2.4, 3.0, 2.4), 5, 4 + s, (0.9, 1.6), 0.8, ("w", "e", "s"))
        A.hand(e[f"arm_{side}"], s, 2.5, skin, dark, fingers=4, fl=2.4, palm=1.5, y=0.0, curl=0.2, splay=0.14)
        A.paw(e[f"leg_{side}"], s, 2.8, 3.4, skin, skin, dark, toes=4, h=1.1, cl=0.4, y=-1.1)
    return root


def glyph_warden():
    """A construct of floating carved rune slabs around a bright rune core; when struck it falls apart and
    rebuilds unless the core breaks."""
    st, dark, glow = "rune_stone", dk("rune_stone"), "rune_glow"
    root = Part("root")
    body = root.add(Part("body", (0, 12, 0)))
    head = body.add(Part("head", (0, -13, 0)))

    def slab(p, x, y, z, w, h, d, seed, chips=5, faces=("n", "s", "w", "e", "u")):
        p.box(st, x, y, z, w, h, d)
        p.box(dark, x + w * 0.06, y - 0.35, z + d * 0.08, w * 0.88, h + 0.7, d * 0.84)
        A.rubble(p, [st, dark], (x, y, z, w, h, d), chips, seed, (1.0, 2.4), 0.6, faces)

    for i, (y, w, h, d) in enumerate(((-13.0, 11.4, 3.4, 6.4), (-9.0, 4.0, 4.0, 5.0), (-4.6, 7.6, 2.4, 4.8), (-1.6, 8.6, 2.2, 5.2))):   # trunk of separate stones, light in the gaps
        if i == 1:
            for s in (1, -1):
                q = kid(body, (s * 3.6, y, 0), (0, s * -0.12, s * 0.05))
                slab(q, -1.7, 0, -2.7, 3.4, 4.0, 5.4, 5 + s, 4)
        else:
            q = kid(body, (0, y, 0), (0, 0.06 * (-1) ** i, 0.03 * (-1) ** i))
            slab(q, -w / 2, 0, -d / 2, w, h, d, i + 2, 7)
        body.box(glow, -1.0, y - 0.5, -1.0, 2.0, 0.7, 2.0)
    core = body.add(Part("core", (0, -7, -3.0)))
    c = kid(core, (0, 0, 0), (0.6, 0.78, 0))
    c.box(glow, -1.5, -1.5, -1.5, 3, 3, 3)
    kid(core, (0, 0, 0), (0, 0.4, 0.78)).box(glow, -1.4, -1.4, -1.4, 2.8, 2.8, 2.8)
    for k in range(4):
        a = k * math.pi / 2 + 0.78
        kid(core, (math.sin(a) * 2.6, -math.cos(a) * 2.6, 0), (0, 0, a)).box(dark, -0.9, -0.5, -0.7, 1.8, 0.9, 1.4)

    def rune(p, x, y, z, k=1.0, seed=0):
        """A carved sign: an upright stroke with two or three bars, no known script."""
        p.box(glow, x - 0.2 * k, y - 1.2 * k, z, 0.4 * k, 2.4 * k, 0.3)
        for j in range(3):
            if (seed >> j) & 1:
                q = kid(p, (x, y - 0.8 * k + j * 0.8 * k, z), (0, 0, 0.6 if (seed + j) % 2 else -0.6))
                q.box(glow, 0 if j % 2 else -1.1 * k, -0.17 * k, 0, 1.1 * k, 0.34 * k, 0.3)

    for i in range(3):
        rune(body, -3.4 + i * 3.4, -11.3, -3.45, 0.9, 5 + i)
        rune(body, -2.2 + i * 2.2, -0.5, -2.85, 0.6, 3 + i)
        rune(body, -3.4 + i * 3.4, -11.3, 3.2, 0.9, 6 + i)
    slab(head, -3.2, -6.2, -2.8, 6.4, 2.6, 6.0, 21, 6)
    slab(head, -2.9, -2.2, -2.6, 5.8, 2.2, 5.4, 22, 4)
    head.box("socket", -2.6, -3.8, -2.2, 5.2, 1.8, 4.6)
    for s in (1, -1):
        A.eye(head, s, (1.4, -3.0, -2.5), 1.6, 0.8, ("socket", glow), yaw=0.1, tilt=0.25, brow=dark)
        q = kid(head, (s * 3.6, -3.4, 0.4), (0, 0, s * 0.12))
        slab(q, -0.6, -2.2, -2.0, 1.2, 4.6, 4.0, 23 + s, 3)
    rune(head, 0, -5.0, -3.2, 0.8, 7)
    head.box(dark, -1.0, -1.4, -3.1, 2.0, 1.6, 0.8)
    for i in range(3):
        A.shard(head, st, ((i - 1) * 2.0, -6.2, 0.6), (-0.3, 0, (i - 1) * 0.4), 1.3, 2.6 + (i == 1) * 1.2)
    for side, s in (("l", 1), ("r", -1)):
        sl = body.add(Part(f"shell_{side}", (s * 7.5, -13, 0), (0, 0, s * 0.18)))
        slab(sl, -2.4, -2.2, -3.4, 4.8, 2.6, 6.8, 30 + s, 7)
        q = kid(sl, (s * 0.6, 1.2, 0), (0, 0, s * 0.16))
        slab(q, -2.0, 0, -2.8, 4.0, 1.8, 5.6, 33 + s, 4)
        rune(sl, 0, -1.0, -3.8, 0.7, 5)
        a = body.add(Part(f"arm_{side}", (s * 7.6, -11.5, 0)))
        a.box(glow, -0.7, 0, -0.7, 1.4, 11.5, 1.4, s < 0)
        slab(a, -1.9, 1.8, -1.9, 3.8, 3.6, 3.8, 36 + s, 5)
        f = kid(a, (0, 6.2, 0), (-0.2, 0, 0))
        slab(f, -2.2, 0, -2.2, 4.4, 4.6, 4.4, 40 + s, 6)
        rune(f, 0, 2.3, -2.65, 1.0, 6)
        fist = a.add(Part(f"fist_{side}", (0, 11.5, -1.0)))
        fist.box(st, -2.6, 0, -2.0, 5.2, 2.4, 4.8, s < 0)
        for i in range(4):                                                    # fingers of stone, hanging free
            q = kid(fist, (-2.0 + i * 1.33, 2.5, -1.4), (0.15 + 0.1 * (i % 2), 0, 0))
            q.box(st if i % 2 else dark, -0.55, 0, -0.7, 1.1, 1.6, 1.4)
            kid(q, (0, 1.75, 0), (0.45, 0, 0)).box(dark if i % 2 else st, -0.5, 0, -0.6, 1.0, 1.4, 1.2)
        q = kid(fist, (s * -2.7, 1.0, -1.0), (0.2, 0, s * 0.3))
        q.box(st, -0.6, 0, -0.7, 1.2, 2.0, 1.4)
        fist.box(glow, -1.0, 0.6, -2.3, 2.0, 1.2, 0.5, s < 0)
        lg = root.add(Part(f"leg_{side}", (s * 2.95, 12, 0)))
        lg.box(glow, -0.7, -0.4, -0.7, 1.4, 11, 1.4, s < 0)
        slab(lg, -2.1, 0.8, -2.2, 4.2, 3.8, 4.4, 44 + s, 5)
        slab(lg, -1.8, 5.3, -2.3, 3.6, 1.5, 4.0, 47 + s, 2)
        slab(lg, -2.0, 7.5, -2.0, 4.0, 2.2, 4.0, 50 + s, 4)
        lg.box(st, -2.3, 10.2, -3.4, 4.6, 1.8, 5.8, s < 0)
        for i in range(3):
            lg.box(dark, -2.1 + i * 1.45, 10.5, -4.4, 1.3, 1.5, 1.6, s < 0)
    return root


def riftleech():
    """A floating, segmented mana leech with a round sucker mouth of crystal hooks and glowing gill slits."""
    skin, dark, glow = "leech_skin", dk("leech_skin"), "leech_glow"
    root = Part("root")
    body = root.add(Part("body", (0, 14, 0)))

    def ring(p, z, w, l, k):
        p.box(skin if k % 2 else dark, -w * 0.5, -w * 0.38, z, w, w * 0.76, l)
        p.box(skin if k % 2 else dark, -w * 0.38, -w * 0.5, z, w * 0.76, w, l)
        p.box(skin, -w * 0.45, -w * 0.45, z + l * 0.1, w * 0.9, w * 0.9, l * 0.8)

    for i in range(4):
        ring(body, -3 + i * 1.5, 6.2 - (i % 2) * 0.6, 1.6, i)
    for s in (1, -1):                                                         # feathery gills, lit from inside
        for i in range(3):
            q = kid(body, (s * 2.9, -1.2 + i * 0.3, -1.4 + i * 1.5), (0.5, 0, s * (0.9 + i * 0.25)))
            for j in range(3):
                kid(q, (0, 0, 0), (0.35 * (j - 1), 0, 0)).box(glow if j == 1 else dark, -0.2, -2.6 + abs(j - 1) * 0.6, -0.25, 0.4, 2.6 - abs(j - 1) * 0.6, 0.5)
        for i in range(3):
            sb(body, glow, s, 2.95, 0.4, -2.4 + i * 1.6, 0.4, 1.4, 0.5)
    for i in range(3):
        A.shard(body, "tooth_crystal", (0.3 * (-1) ** i, -2.9, -2 + i * 1.9), (-0.7, 0, 0.2 * (-1) ** i), 0.9, 2.2)
    head = body.add(Part("head", (0, 0, -3)))
    ring(head, -1.6, 7.0, 1.8, 1)
    ring(head, -2.6, 6.2, 1.2, 2)
    head.box("socket", -2.2, -2.2, -2.9, 4.4, 4.4, 0.6)
    head.box(glow, -1.1, -1.1, -3.0, 2.2, 2.2, 0.4)
    for k in range(10):                                                       # two wreaths of hooks, bent inwards
        a = k * math.pi / 5
        q = kid(head, (math.sin(a) * 2.7, -math.cos(a) * 2.7, -2.5), (0, 0, a))
        t = kid(q, (0, 0, 0), (0.45, 0, 0))
        t.box("tooth_crystal", -0.35, -0.3, -1.5, 0.7, 0.7, 1.7)
        kid(t, (0, 0, -1.4), (0.8, 0, 0)).box("tooth_crystal", -0.2, -0.2, -1.1, 0.4, 0.4, 1.2)
        if k % 2:
            q = kid(head, (math.sin(a) * 1.6, -math.cos(a) * 1.6, -2.9), (0, 0, a))
            kid(q, (0, 0, 0), (0.5, 0, 0)).box("tooth_crystal", -0.2, -0.2, -0.9, 0.4, 0.4, 1.0)
    for s in (1, -1):
        for i in range(2):
            soft_eye(head, s, (2.4 - i * 0.9, -2.6 - i * 0.5, -1.9), 0.7, 0.6, glow, "socket", yaw=0.6)
        q = kid(head, (s * 2.6, 1.8, -2.2), (0.3, s * -0.35, 0))               # feelers
        q.box(dark, -0.3, -0.3, -2.0, 0.6, 0.6, 2.2)
        kid(q, (0, 0, -1.9), (0.5, 0, 0)).box(dark, -0.2, -0.2, -1.8, 0.4, 0.4, 2.0)
    jaw = head.add(Part("jaw", (0, 0, -2.6)))
    for k in range(6):
        a = k * math.pi / 3 + 0.5
        kid(jaw, (math.sin(a) * 2.9, -math.cos(a) * 2.9, 0), (0, 0, a)).box(skin, -1.4, -0.6, -0.9, 2.8, 1.2, 1.2)
    seg, pv = body, (0, 0, 3)
    for k in range(4):
        w = 5.6 - k * 1.15
        t = seg.add(Part(f"seg{k + 1}", pv, (0, 0, 0)))
        ring(t, 0, w, 1.3, 1)
        ring(t, 1.2, w * 0.9, 1.2, 2)
        ring(t, 2.3, w * 0.92, 1.3, 1)
        for s in (1, -1):
            sb(t, glow, s, w * 0.46, -0.6, 1.0, 0.3, 1.2, 0.5)
        A.shard(t, "tooth_crystal", (0, -w * 0.45, 1.6), (-0.8, 0, 0), 0.7, 1.7 - k * 0.2)
        seg, pv = t, (0, 0, 3.3)
    for a in (-0.35, 0.35):
        kid(seg, (0, 0, 3.4), (0, a, 0)).box(glow, -0.25, -0.5, 0, 0.5, 1.0, 2.2)
    return root


# ================================================================= OVERWORLD

def cliffcaller_harpy():
    """A gaunt winged hunter: feathered arms that are its wings, bird legs with black talons, a crest of quills."""
    skin, fe, dark = "harpy_skin", "harpy_feather", dk("harpy_feather")
    sdk = dk(skin)
    root = Part("root")
    body = root.add(Part("body", (0, 12, 0), (0.2, 0, 0)))
    body.box(skin, -2.6, -4.6, -1.6, 5.2, 5.0, 3.4)
    body.box(skin, -3.4, -11, -2.0, 6.8, 5.8, 4.2)
    body.box(skin, -2.8, -6.0, -1.7, 5.6, 1.8, 3.6)
    for i in range(3):                                                        # ribs under a starved hide
        for s in (1, -1):
            sb(kid(body, (0, -6.6 + i * 0.9, -1.95), (0, s * -0.1, s * 0.22)), sdk, s, 0.6, -0.2, -0.3, 2.4, 0.4, 0.5)
    for r in range(3):                                                        # feathers over chest, shoulders and hips
        for i in range(5):
            o = i - 2
            lock(body, fe if (i + r) % 2 else dark, (o * 1.5, -10.8 + r * 1.3, -2.1 + abs(o) * 0.2), (-0.15 + r * 0.05, 0, -o * 0.1), 1.8, 2.6, 0.6)
            lock(body, dark if (i + r) % 2 else fe, (o * 1.5, -10.8 + r * 2.6, 2.1 - abs(o) * 0.2), (0.22, 0, -o * 0.08), 1.9, 3.6, 0.6)
    A.skirt(body, fe, 5.8, 3.8, -1.4, 4.4, 4, rag=0.35, lean=-0.16, alt=dark)
    head = body.add(Part("head", (0, -11, 0)))
    head.box(skin, -1.4, -1.0, -1.2, 2.8, 2.0, 2.6)
    head.box(skin, -2.6, -6.2, -2.5, 5.2, 4.4, 5.0)
    head.box(skin, -2.1, -2.2, -2.4, 4.2, 1.8, 4.0)
    A.human_face(head, {"skin": skin, "dark": sdk, "socket": "socket", "eye": "eye_amber", "lip": sdk, "tooth": "tooth"}, 5.2, 6.2, 5.0, gaunt=True,
                 eye_w=1.3, eye_h=0.85, tilt=0.32, slit="socket", nose=0.5, mouth=False)
    head.box("talon", -0.65, -3.0, -3.6, 1.3, 1.0, 1.5)                         # a hooked beak where nose and lip meet
    head.box("talon", -0.45, -2.8, -4.4, 0.9, 1.1, 1.0)
    head.box("talon", -0.3, -2.2, -4.6, 0.6, 1.1, 0.5)
    jaw = head.add(Part("jaw", (0, -1.7, -2.0), (0.12, 0, 0)))
    jaw.box("talon", -0.6, -0.1, -1.8, 1.2, 0.6, 2.0)
    jaw.box("mouth", -0.4, -0.25, -1.6, 0.8, 0.25, 1.8)
    for i in range(7):                                                        # crest of quills
        o = i - 3
        for r in range(2):
            lock(head, dark if (i + r) % 2 else fe, (o * 0.72, -6.0 + abs(o) * 0.25, -1.4 + r * 1.8), (-0.55 - r * 0.45, 0, o * 0.17), 0.9, 4.6 - abs(o) * 0.4, 0.5, up=True)
    for s in (1, -1):
        for i in range(3):
            lock(head, fe if i % 2 else dark, (s * 2.4, -5.2 + i * 1.3, 0.4), (0.7, 0, s * -0.3), 1.2, 4.0, 0.6)
    for side, s in (("l", 1), ("r", -1)):
        a = body.add(Part(f"arm_{side}", (s * 4.4, -9.5, 0)))                    # vestigial: the real arms are the wings
        lock(a, fe, (0, -1.0, 0), (0.1, 0, s * -0.2), 2.4, 4.4, 1.2)
        lock(a, dark, (s * 0.5, -1.2, 0.8), (0.3, 0, s * -0.3), 2.0, 4.0, 1.0)
        w = body.add(Part(f"wing_{side}", (s * 3.6, -10, 0), (0, 0, s * -0.3)))
        sb(w, skin, s, -0.4, -0.8, -0.9, 6.0, 1.7, 1.8)
        sb(w, skin, s, 5.2, -0.6, -0.7, 6.0, 1.3, 1.4)
        sb(w, fe, s, -0.2, -1.0, -0.6, 10.8, 1.0, 1.8)
        for i in range(8):                                                    # secondaries hanging, coverts over them
            f = kid(w, (s * (0.6 + i * 1.4), 0.3, 0.3), (0.08, 0, s * (0.06 - i * 0.03)))
            f.box(dark if i % 2 else fe, -0.85, 0, -0.18, 1.7, 5.6 + i * 0.35, 0.36)
            f.box(dark, -0.55, 5.4 + i * 0.35, -0.15, 1.1, 2.0, 0.3)
            f = kid(w, (s * (0.6 + i * 1.4), -0.1, -0.3), (-0.06, 0, 0))
            f.box(fe if i % 2 else dark, -0.8, 0, -0.3, 1.6, 3.0, 0.4)
        tip = w.add(Part(f"wing_{side}2", (s * 11, 0, 0)))
        sb(tip, skin, s, -0.3, -0.5, -0.6, 4.4, 1.1, 1.2)
        for i in range(7):                                                    # primaries fan out to the tip
            f = kid(tip, (s * (0.4 + i * 0.75), 0.2, 0.2 - 0.04 * i), (0.05, 0, s * (-0.08 - i * 0.19)))
            k = 9.4 - abs(i - 3.4) * 0.45
            f.box(fe if i % 2 else dark, -0.7, 0, -0.16, 1.4, k * 0.7, 0.32)
            f.box(dark, -0.45, k * 0.68, -0.13, 0.9, k * 0.32, 0.26)
        for i in range(3):                                                    # clawed fingers at the wrist
            f = kid(tip, (s * (0.4 + i * 0.6), -0.3, -0.5), (0.5 + i * 0.15, 0, s * (0.1 * i)))
            f.box(skin, -0.25, -1.8, -0.25, 0.5, 1.9, 0.5)
            kid(f, (0, -1.7, 0), (0.7, 0, 0)).box("talon", -0.2, -1.4, -0.2, 0.4, 1.5, 0.4)
        p = A.named_leg(root, (f"leg_{side}",), (s * 1.9, 11.2, 0), s, 12.8, [(-0.55, 0.40, 3.0, 2.0, 3.6, 2.2, fe), (0.75, 0.30, 1.5, 1.1, 1.6, 1.1, skin), (-0.30, 0.30, 1.0, 1.0, 1.1, 1.0, "talon")])
        for i in range(3):
            lock(p[0], dark, (s * (i - 1) * 0.9, 1.0, 1.2 - abs(i - 1) * 0.4), (0.5, 0, 0), 1.3, 3.8, 0.6)
        A.bird_foot(p[-1], s, 3.2, skin, "talon", w=1.1)
    feather_tail(body, (0, -1.4, 1.8), (-0.35, 0, 0), (fe, dark), 7, 7.0, 1.9, 0.14)
    return root


def duskprowler():
    """A big spotted savanna cat, heavy-shouldered, with a short dark mane and amber eyes."""
    fur, dark = "prowl_fur", "prowl_dark"
    root, body = beast(6.6, 7, 16, 9, 2.5, fur, dk("prowl_fur"), "kit_white", fur, "paw", coat=None, claw="tooth", thigh=1.0)
    for s in (1, -1):                                                         # muscle over the shoulders and haunches
        q = kid(body, (s * 2.9, -6.4, -5.4), (0.25, 0, s * -0.1))
        q.box(fur, -1.0, -1.0, -2.0, 2.0, 6.0, 4.0, s < 0)
        q = kid(body, (s * 2.9, -5.8, 5.0), (-0.3, 0, s * -0.08))
        q.box(fur, -1.0, -0.8, -2.2, 2.0, 5.6, 4.4, s < 0)
        for z in (-3.0, 0.5, 3.8):
            lock(body, "kit_white", (s * 2.2, -0.6, z), (0.5, 0, s * -0.1), 0.6, 1.8, 1.8)
    mane = body.add(Part("mane", (0, -7, -7)))
    A.ridge(mane, dark, 0.6, (-0.8, 7.6, 7), 3.2, 1.4, 1.0, lean=-0.85, fan=0.4, cols=3, grow=lambda f: 1.1 - 0.5 * f)
    for s in (1, -1):
        for i in range(3):
            lock(mane, dark, (s * 2.9, 1.0 + i * 1.6, -0.6), (0.75, 0, s * -0.3), 1.0, 3.6, 1.7)
    head = body.add(Part("head", (0, -5, -8)))
    head.box(fur, -2.7, -4.2, -3.4, 5.4, 4.6, 4.2)
    head.box(fur, -2.0, -4.8, -2.8, 4.0, 0.9, 3.4)
    kid(head, (0, -4.3, -3.2), (0.6, 0, 0)).box(fur, -1.2, 0, -2.2, 2.4, 1.2, 2.6)
    A.muzzle(head, face("kit_white", fur), -3.2, 2.8, 3.4, 2.7, 2.4, 2.0, -2.0, nose=0.85, steps=2, tooth_n=2, fang_h=2.0, snarl=2, whisk="kit_white")
    for side, s in (("l", 1), ("r", -1)):
        A.eye(head, s, (1.55, -2.7, -3.5), 1.35, 0.95, ("socket", "eye_amber"), yaw=0.28, tilt=0.28, brow=dk("prowl_fur"), slit="socket")
        t = kid(head, (s * 0.95, -1.9, -3.6), (0.2, 0, s * -0.12))              # tear stripe
        t.box(dark, -0.25, 0, -0.35, 0.5, 2.2, 0.5, s < 0)
        for i in range(3):
            lock(head, dark if i == 1 else fur, (s * 2.4, -3.0 + i * 1.3, -0.8), (0.9, 0, s * -0.45), 1.3, 3.0 - (i == 0) * 0.6, 0.8)
        e = head.add(Part(f"ear_{side}", (s * 2.0, -4.3, -1.0), (-0.1, s * -0.35, s * 0.4)))
        e.box(dark, -1.0, -1.4, -0.35, 2.0, 1.8, 0.8, s < 0)
        e.box(dark, -0.7, -2.0, -0.3, 1.4, 0.8, 0.7, s < 0)
        e.box("pink", -0.65, -1.3, -0.5, 1.3, 1.5, 0.3, s < 0)
        lock(e, "kit_white", (0, 0.2, -0.5), (-0.3, 0, s * 0.2), 0.6, 1.4, 0.3, up=True)
    jaw = head.add(Part("jaw", (0, 0.0, -2.8)))
    A.lower_jaw(jaw, face("kit_white", fur), 3.2, 2.9, 2.2, h=1.2, tooth_n=2, fang_h=1.3)
    A.beard(jaw, "kit_white", (0, 0.9, -2.4), 3, 1.6, 0.7, 0.9, 0.6, 0.2)
    seg = fur_tail(body, fur, dk("prowl_fur"), 4, 3.2, 1.6, (0, -5.6, 7.8), (-0.75, 0.15, 0.3, 0.35), tip=dark, n=4)
    for i in range(5):
        a = i * 2 * math.pi / 5
        kid(seg, (0, 0, 2.2), (math.cos(a) * 0.3, math.sin(a) * 0.3, 0)).box(dark, -0.5, -0.5, 0, 1.0, 1.0, 2.6)
    return root


def brine_scuttler():
    """A cart-sized crab under a barnacle-crusted shell, with one great crusher claw and one cutter."""
    sh, dark, belly = "crab_shell", dk("crab_shell"), "crab_belly"
    root = Part("root")
    body = root.add(Part("body", (0, 18, 0)))
    for i in range(3):
        body.box(belly, -6.6 + i * 0.7, -3 + i * 1.0, -5 + i * 0.4, 13.2 - i * 1.4, 1.1, 10 - i * 0.8)
    for i in range(4):
        body.box(dk(belly), -4.6 + i * 0.5, 0.05, -3.4 + i * 1.8, 9.2 - i, 0.4, 1.4)
    shell = body.add(Part("shell", (0, -3, 0)))
    A.dome(shell, sh, 18, 5.2, 13.6, 0.4, 5, rim=dark)
    for i in range(5):                                                        # spikes along the front edge, smaller ones behind
        for s in (1, -1):
            A.shard(shell, sh, (s * (1.6 + i * 1.8), -0.6, -6.6 + i * 0.9), (1.35, 0, s * (0.1 + i * 0.22)), 1.4, 2.4 - i * 0.15, belly)
    A.rubble(shell, [sh, dark], (-7, -4.8, -5, 14, 3.4, 10), 18, 5, (1.6, 3.2), 0.8, ("u", "u", "w", "e", "s"))
    for i, (x, z, k) in enumerate(((-4, -1, 1.2), (3.4, 2, 1.0), (-1.2, 3.4, 0.9), (5.4, -2.6, 0.8), (0.8, -3.0, 0.7), (-6.4, 2.4, 0.8))):   # barnacles: little open cones
        q = kid(shell, (x, -4.6 + abs(x) * 0.25, z), (0, 0.5 * i, x * 0.05))
        q.box("barnacle", -1.2 * k, -0.9 * k, -1.2 * k, 2.4 * k, 1.2 * k, 2.4 * k)
        q.box("barnacle", -0.85 * k, -1.7 * k, -0.85 * k, 1.7 * k, 1.0 * k, 1.7 * k)
        q.box("socket", -0.4 * k, -1.8 * k, -0.4 * k, 0.8 * k, 0.3 * k, 0.8 * k)
    for i, (x, z) in enumerate(((-2.4, 0.8), (2.2, -0.4))):                    # weed
        for j in range(3):
            lock(shell, "kelp_frond", (x + j * 0.7, -4.4, z), (0.5 * (j - 1), 0, 0.3 * (j - 1)), 0.8, 2.6 + j * 0.4, 0.3, up=True)
    head = body.add(Part("head", (0, -3, -6.2)))
    head.box(belly, -3.4, 0, -0.8, 6.8, 2.4, 2.0)
    for side, s in (("l", 1), ("r", -1)):
        for i in range(2):                                                    # mouth plates and feelers
            q = kid(head, (s * (0.9 + i * 1.1), 0.6, -0.9), (0.25, 0, s * -0.12))
            q.box(belly if i else dark, -0.55, 0, -0.5, 1.1, 2.4 - i * 0.6, 0.8, s < 0)
            kid(q, (0, 2.0 - i * 0.6, 0), (0.6, 0, s * 0.3)).box("barnacle", -0.35, 0, -0.35, 0.7, 1.0, 0.7)
        q = kid(head, (s * 0.8, -0.2, -0.8), (-0.5, s * -0.45, 0))
        q.box(dark, -0.15, -0.15, -4.4, 0.3, 0.3, 4.5)
        st = head.add(Part(f"ear_{side}", (s * 2.5, 0, 0), (0.2, 0, s * 0.15)))
        st.box(sh, -0.55, -2.2, -0.55, 1.1, 2.4, 1.1, s < 0)
        st.box(dark, -0.45, -4.0, -0.45, 0.9, 2.0, 0.9, s < 0)
        st.box(sh, -0.9, -5.4, -0.9, 1.8, 1.0, 1.8, s < 0)
        st.box("eye_black", -0.75, -4.8, -1.05, 1.5, 1.2, 1.9, s < 0)
        cw = body.add(Part(f"claw_{side}", (s * 7.4, -2, -5.4), (0, s * -0.25, 0)))
        big = 1.35 if s > 0 else 0.95
        b = lambda p, m, x, y, z, w, h, d: sb(p, m, s, x * big, y * big, z * big, w * big, h * big, d * big)   # noqa: E731
        b(cw, dark, -1.0, -1.0, -2.2, 2.0, 2.0, 2.8)                          # wrist, then a swollen palm
        b(cw, sh, -1.5, -1.6, -4.0, 3.0, 3.2, 2.4)
        b(cw, sh, -1.9, -2.1, -7.4, 3.8, 4.0, 3.8)
        b(cw, sh, -1.5, -2.5, -6.8, 3.0, 4.8, 2.8)
        b(cw, belly, -1.4, 1.2, -7.2, 2.8, 0.9, 5.0)
        A.rubble(cw, [dark, "barnacle"], (-1.9 * big, -2.1 * big, -7.2 * big, 3.8 * big, 3.4 * big, 4.4 * big), 7, 3 + s, (0.8, 1.6), 0.7, ("u", "w", "e"))
        low = kid(cw, (0, 1.0 * big, -7.2 * big), (0.12, 0, 0))
        b(low, sh, -1.1, -0.7, -2.6, 2.2, 1.6, 3.0)
        b(low, belly, -0.7, -0.5, -4.6, 1.4, 1.1, 2.3)
        pin = cw.add(Part(f"pincer_{side}", (0, -1.4 * big, -7.0 * big), (-0.25, 0, 0)))
        b(pin, sh, -1.2, -0.9, -2.6, 2.4, 1.7, 3.0)
        b(pin, sh, -0.9, -0.5, -4.2, 1.8, 1.4, 2.0)
        b(pin, belly, -0.5, 0.1, -5.2, 1.0, 1.0, 1.4)
        for i in range(3):                                                    # crushing teeth
            b(pin, "barnacle", -0.5, 0.7, -1.4 - i * 1.2, 1.0, 0.7, 0.7)
            b(low, "barnacle", -0.5, -1.2, -1.0 - i * 1.2, 1.0, 0.7, 0.7)
    for name, sx, sz in (("fl", 1, -1), ("fr", -1, -1), ("ml", 1, 0), ("mr", -1, 0), ("bl", 1, 1), ("br", -1, 1)):
        lg = root.add(Part(f"leg_{name}", (sx * 6.6, 17, sz * 3.6)))
        A.insect_leg(lg, (), (0, 0, 0), sx, -sz * -0.45, [(4.2, 2.1, -0.35, sh), (3.6, 1.7, 0.75, sh), (7.0, 1.2, 0.66, dark)], spines=belly)
    return root


def vent_skink():
    """A long, low lizard with sinter-white bands and a throat that swells before it spits scalding water."""
    sc, dark, belly = "skink_scale", dk("skink_scale"), "skink_belly"
    root = Part("root")
    body = root.add(Part("body", (0, 21, 0)))
    body.box(sc, -2.6, -3.8, -6.8, 5.2, 3.8, 5)
    body.box(sc, -3.1, -3.6, -3.4, 6.2, 3.8, 7)
    body.box(sc, -2.5, -3.6, 2.6, 5.0, 3.6, 4.4)
    body.box(belly, -2.5, -0.6, -6.6, 5.0, 1.0, 13)
    A.scutes(body, dark, -3.6, (-6.2, 6.0, 8), 1.7, 0.5, rows=3, lean=-0.2, edge=sc, spike=0.7, tipmat=belly)
    A.scale_side(body, dark, 3.0, (-3.0, -1.8), (-3.2, 3.2, 5), 1.2, 0.35)
    for z in (-4.6, -0.6, 3.4):                                               # crusted mineral bands
        for s in (1, -1):
            sb(body, "wader_white", s, 2.6 + (0.5 if z == -0.6 else 0), -3.4, z, 0.45, 2.8, 0.9)
        body.box("wader_white", -2.3, -4.3, z, 4.6, 0.6, 0.8)
    head = body.add(Part("head", (0, -2, -6.6)))
    head.box(sc, -2.2, -2.2, -2.2, 4.4, 2.5, 2.8)
    A.muzzle(head, face(sc, dark, nose=dark), -1.8, 3.6, 3.8, 2.2, 2.1, 1.4, -1.8, nose=0.6, steps=3, tooth_n=4, fang_h=0.8, snarl=0)
    for s in (1, -1):
        A.eye(head, s, (1.65, -1.6, -1.9), 1.05, 0.85, ("socket", "eye_amber"), yaw=0.85, tilt=0.12, brow=dark, slit="socket")
        for i in range(3):                                                    # frill of short horns behind the jaw
            A.shard(head, belly, (s * (2.0 - i * 0.5), -1.2 - i * 0.55, 0.2), (-1.3, 0, s * (0.9 - i * 0.25)), 0.7, 1.7)
    sac = head.add(Part("sac", (0, 0.3, -1.2)))
    sac.box(belly, -1.7, 0, -1.7, 3.4, 1.2, 3.0)
    sac.box(belly, -1.2, 0.8, -1.3, 2.4, 0.8, 2.2)
    for x in (-0.9, 0, 0.9):
        sac.box("steam", x - 0.12, 0.3, -1.85, 0.24, 1.0, 0.3)
    jaw = head.add(Part("jaw", (0, 0.2, -0.8)))
    A.lower_jaw(jaw, face(belly, dark), 4.4, 3.2, 1.9, h=0.8, tooth_n=4, fang_h=0.6)
    for name, s, z, yw in (("fl", 1, -5.0, 0.35), ("fr", -1, -5.0, 0.35), ("bl", 1, 4.4, -0.4), ("br", -1, 4.4, -0.4)):
        sprawl_leg(root, name, s, (2.2, 20.4, z), 1.9, yw, 1.3, sc, dark, claw="talon", toes=4, mitten=1.1)
    scale_tail(body, sc, dark, belly, 4, 4, 3.4, (0, -1.8, 6.6), (-0.08, 0.02), spike=0.3)
    return root


# ================================================================= SEA DEPTHS (DESIGN §33b)

def puffbell():
    """A slow glassy bell-jelly with an air bubble trapped inside and pale pink lights round its rim."""
    root = Part("root")
    j, dark, rim = "bell_jelly", dk("bell_jelly"), "bell_rim"
    body = root.add(Part("body", (0, 14, 0)))
    for i in range(12):                                                       # bell of overlapping gores, open below so the bubble shows
        a = i * math.pi / 6
        q = kid(body, (0, -9.0, 0), (0, -a, 0))
        m = j if i % 2 else dark
        g = kid(q, (0, -0.5, -0.5), (-1.12, 0, 0))
        g.box(m, -1.0, 0, -0.4, 2.0, 3.6, 0.7)
        g2 = kid(q, (0, 0.9, -3.6), (-0.34, 0, 0))
        ww = 1.5 if i % 3 == 0 else 2.7                                         # every third gore is narrow: the bubble shows through
        g2.box(m, -ww / 2, -0.3, -0.35, ww, 3.6, 0.6)
        g3 = kid(g2, (0, 3.1, 0), (0.5, 0, 0))
        g3.box(m, -1.35, 0, -0.3, 2.7, 2.4, 0.55)
        g3.box(rim, -0.5, 2.2, -0.55, 1.0, 1.0, 0.9)                            # lobes with their lights
        lock(g3, dark, (0, 2.4, 0.2), (0.12, 0, 0), 1.4, 1.6, 0.3)
    body.box(j, -1.6, -10.0, -1.6, 3.2, 0.9, 3.2)
    body.box(rim, -0.6, -10.4, -0.6, 1.2, 0.6, 1.2)
    core = body.add(Part("core", (0, -4.5, 0)))
    core.box("air_bubble", -1.9, -1.3, -1.3, 3.8, 2.6, 2.6)
    core.box("air_bubble", -1.3, -1.9, -1.3, 2.6, 3.8, 2.6)
    core.box("air_bubble", -1.3, -1.3, -1.9, 2.6, 2.6, 3.8)
    for i in range(4):                                                        # frilled mouth arms in the middle
        a = i * math.pi / 2 + 0.4
        q = kid(body, (math.sin(a) * 0.8, -3.0, math.cos(a) * 0.8), (math.cos(a) * 0.15, 0, -math.sin(a) * 0.15))
        for k in range(4):
            kid(q, (0, k * 1.9, 0), (0.12 * (-1) ** k, k * 0.6, 0.15 * (-1) ** k)).box("bell_jelly", -0.9 + k * 0.12, 0, -0.2, 1.8 - k * 0.24, 2.2, 0.4)
    for k in range(6):
        a = k * math.pi / 3 + 0.3
        t = body.add(Part(f"tail{k + 1}", (math.cos(a) * 3.2, -1, math.sin(a) * 3.2)))
        p, l = t, 2.6 + (k % 3) * 0.5
        for i in range(4):                                                    # beaded threads that hang in a slow curve
            q = kid(p, (0, 0 if i == 0 else l, 0), (0.13 * math.sin(k + i), 0, 0.13 * math.cos(k * 2 + i)))
            q.box(j, -0.28 + i * 0.03, 0, -0.28 + i * 0.03, 0.56 - i * 0.06, l + 0.1, 0.56 - i * 0.06)
            q.box(rim, -0.38, l * 0.55, -0.38, 0.76, 0.6, 0.76)
            p = q
    return root


def lanternray():
    """A manta-like ray, dusk-blue above and pale below, two rows of soft amber lights along its wing edges."""
    root = Part("root")
    sk, dark, belly, lit = "ray_skin", dk("ray_skin"), "ray_belly", "ray_light"
    body = root.add(Part("body", (0, 20, 0)))
    body.box(sk, -4.4, -3, -6.6, 8.8, 2.6, 12)
    body.box(sk, -5, -2.4, -5.6, 10, 1.9, 11)
    body.box(sk, -3, -3.8, -5.0, 6, 1.2, 9)
    body.box(sk, -3.2, -2.6, 5, 6.4, 1.8, 2.4)
    body.box(belly, -4.4, -0.6, -6.4, 8.8, 0.7, 12)
    A.scutes(body, dark, -3.6, (-4.4, 5.4, 7), 1.4, 0.5, lean=-0.25, spike=0.9, tipmat=belly)
    for s in (1, -1):
        for i in range(5):                                                    # gill slits underneath
            sb(body, "mouth", s, 1.6 + i * 0.1, 0.0, -4.4 + i * 1.1, 1.9, 0.3, 0.35)
        for i in range(4):
            sb(body, lit, s, 3.3, -3.25, -4.6 + i * 2.6, 0.7, 0.4, 0.7)
    head = body.add(Part("head", (0, -1.5, -6.6)))
    head.box(sk, -3.8, -1.4, -1.6, 7.6, 2.2, 2.2)
    head.box(sk, -2.8, -1.0, -2.4, 5.6, 1.6, 1.0)
    head.box("lip", -2.4, 0.5, -2.5, 4.8, 0.35, 0.8)
    head.box("mouth", -2.0, 0.7, -2.3, 4.0, 0.3, 1.6)
    for side, s in (("l", 1), ("r", -1)):
        lobe = head.add(Part(f"ear_{side}", (s * 3.3, 0, -1.8), (0.2, s * 0.12, 0)))
        lobe.box(sk, -0.7, -0.7, -1.8, 1.4, 1.3, 2.0, s < 0)                   # head fins, rolled like horns
        q = kid(lobe, (0, 0.1, -1.7), (0.3, s * 0.3, 0))
        q.box(sk, -0.55, -0.5, -1.7, 1.1, 1.0, 1.9, s < 0)
        q.box(belly, -0.35, 0.3, -1.5, 0.7, 0.4, 1.6, s < 0)
        A.eye(head, s, (3.55, -0.7, -1.2), 1.0, 0.9, ("socket", lit), yaw=1.2, tilt=0.1, brow=dark)
        w = body.add(Part(f"wing_{side}", (s * 4.6, -1.5, 0)))
        for i in range(5):                                                    # swept panels, each thinner than the last
            x, ww = i * 2.05, 2.25
            z0, z1 = -5.2 + i * 0.9, 5.4 - i * 0.55
            th = 1.9 - i * 0.24
            sb(w, sk if i % 2 else sk, s, x, -th * 0.5, z0, ww, th, z1 - z0)
            sb(w, dark, s, x + ww * 0.7, -th * 0.5 - 0.15, z0 + 0.6, 0.45, th * 0.6, (z1 - z0) * 0.8)   # muscle ridges
            sb(w, belly, s, x, th * 0.5 - 0.15, z0 + 0.4, ww, 0.3, z1 - z0 - 0.8)
            if i:
                sb(w, lit, s, x + 0.5, -th * 0.5 - 0.3, z0 + 0.3, 0.75, 0.4, 0.75)
                sb(w, lit, s, x + 0.5, -th * 0.5 - 0.3, z1 - 1.6, 0.75, 0.4, 0.75)
            kid(w, (s * (x + ww / 2), 0, z1 - 0.2), (0, s * 0.35, 0)).box(dark, -0.9, -0.15, 0, 1.8, 0.3, 1.3)  # trailing edge, scalloped
        w2 = w.add(Part(f"wing_{side}2", (s * 10, 0, 0)))
        for i in range(4):
            q = kid(w2, (s * i * 1.3, 0, 0), (0, s * -0.12 * i, 0))
            sb(q, sk, s, 0, -0.35 + i * 0.03, -1.4 + i * 0.7, 1.6, 0.7 - i * 0.08, 4.4 - i * 0.9)
        sb(w2, lit, s, 2.0, -0.55, -0.6, 0.75, 0.4, 0.75)
        sb(w2, lit, s, 4.2, -0.5, 0.6, 0.6, 0.35, 0.6)
        q = kid(body, (s * 2.4, -1.4, 6.6), (0, s * 0.45, 0))                   # pelvic fins
        sb(q, dark, s, -0.8, -0.3, 0, 2.0, 0.5, 2.8)
    seg = scale_tail(body, sk, dark, belly, 4, 4.5, 1.6, (0, -1.6, 7), (0.0,), spike=0.5)
    A.shard(seg, "tooth", (0, -0.2, 1.6), (-1.1, 0, 0), 0.5, 2.6)               # sting
    seg.box(lit, -0.45, -0.45, 4.2, 0.9, 0.9, 0.9)
    return root


def silt_snapper():
    """A flat, sand-mottled fish-lizard with a wide hinge jaw; buried, only its eyes show above the sand."""
    sk, dark, belly = "silt_mottle", dk("silt_mottle"), "silt_belly"
    root = Part("root")
    body = root.add(Part("body", (0, 21, 0)))
    body.box(sk, -4.4, -3.4, -6, 8.8, 3.4, 12)
    body.box(sk, -5.2, -2.6, -5, 10.4, 2.4, 9.6)
    body.box(belly, -4.4, -0.4, -5.6, 8.8, 0.8, 11)
    A.scutes(body, dark, -3.3, (-4.6, 5.0, 6), 1.9, 0.5, rows=3, lean=-0.2, spike=0.9, tipmat=belly)
    for s in (1, -1):                                                         # weedy fringe that breaks up its outline
        for i in range(7):
            q = kid(body, (s * 5.0, -1.0, -4.6 + i * 1.5), (0.2 * (-1) ** i, 0, s * -0.9))
            q.box(dark if i % 2 else sk, -0.25, 0, -0.5, 0.5, 1.9 + 0.5 * (i % 3), 1.0)
    head = body.add(Part("head", (0, -1.5, -5.6)))
    head.box(sk, -5.0, -2.3, -3.0, 10, 2.4, 3.4)
    head.box(sk, -4.6, -1.9, -5.2, 9.2, 2.0, 2.6)
    head.box(sk, -3.4, -1.4, -6.4, 6.8, 1.5, 1.6)
    head.box("lip", -4.8, -0.1, -5.3, 9.6, 0.4, 5.0)
    A.rubble(head, [dark, sk], (-5, -2.3, -5, 10, 1.4, 5), 9, 5, (0.9, 1.8), 0.6, ("u",))
    for side, s in (("l", 1), ("r", -1)):
        q = kid(head, (s * 2.6, -2.2, -3.0), (-0.15, s * -0.4, s * 0.12))      # eyes on turrets
        q.box(sk, -1.1, -1.1, -1.0, 2.2, 1.7, 2.2, s < 0)
        q.box("socket", -0.85, -1.0, -1.15, 1.7, 1.0, 0.5, s < 0)
        q.box("eye_amber", -0.7, -0.9, -1.3, 1.4, 0.75, 0.4, s < 0)
        q.box("socket", -0.45, -0.65, -1.4, 0.9, 0.25, 0.3, s < 0)
        A.eyelid(q, sk, (-0.7, -0.9, -1.4, 1.4, 0.75, 0.5))
        q.box(dark, -1.2, -1.5, -1.3, 2.4, 0.6, 2.5, s < 0)
        sb(head, "socket", s, 0.7, -1.2, -6.55, 0.5, 0.4, 0.3)
        A.teeth(head, "silt_tooth", s, 4.2, 0.0, (-4.8, -0.8, 5), 1.2, w=0.55)
        for i in range(4):
            A.fang(head, "silt_tooth", (s * (0.6 + i * 1.0), 0, -6.0 + i * 0.32), 1.2 + (i == 1) * 0.6, 0.55)
        w = kid(head, (s * 3.4, -0.4, -5.6), (0.3, s * -0.7, 0))
        w.box(dark, -0.18, -0.18, -2.4, 0.36, 0.36, 2.5)
        for i in range(3):
            A.shard(head, dark, (s * 4.8, -1.4, -3.4 + i * 1.6), (-0.6, 0, s * 1.2), 0.7, 1.6)
    jaw = head.add(Part("jaw", (0, 0, 0)))
    jaw.box(belly, -5.0, 0.1, -3.4, 10, 1.4, 3.8)
    jaw.box(belly, -4.5, 0.1, -5.6, 9.0, 1.2, 2.6)
    jaw.box(belly, -3.2, 0.1, -6.6, 6.4, 1.0, 1.4)
    jaw.box("mouth", -4.4, -0.1, -5.4, 8.8, 0.4, 5.2)
    jaw.box("tongue_pink", -1.4, -0.35, -5.0, 2.8, 0.4, 4.6)
    for s in (1, -1):
        A.teeth(jaw, "silt_tooth", s, 4.0, 0.2, (-5.0, -1.2, 5), 1.0, up=True, w=0.5)
        for i in range(3):
            A.fang(jaw, "silt_tooth", (s * (0.9 + i * 1.1), 0.2, -6.3 + i * 0.35), 1.1 + (i == 2) * 0.5, 0.5, up=True)
            A.beard(jaw, dark, (s * (1.2 + i * 1.3), 1.0, -5.8 + i * 0.5), 1, 1.4, 0.5, 0.6, 0.3, 0.2)
    for name, s, z, yw in (("fl", 1, -3.5, 0.4), ("fr", -1, -3.5, 0.4), ("bl", 1, 3.5, -0.35), ("br", -1, 3.5, -0.35)):
        sprawl_leg(root, name, s, (4.4, 20.6, z), 2.4, yw, 1.7, sk, dark, claw="silt_tooth", toes=4, mitten=1.25)
    seg = scale_tail(body, sk, dark, belly, 3, 4, 4.4, (0, -1.6, 5.8), (0.0,), prefix="seg", hw=0.7, spike=0.3)
    for a in (-0.5, 0, 0.5):
        kid(seg, (0, 0, 3.6), (a, 0, 0)).box(dark, -0.25, -0.7, 0, 0.5, 1.4, 3.2)
    return root


def kelpwarden():
    """A long-necked seal-eel, dark kelp-brown with banded belly and frond-like fins down its tail."""
    root = Part("root")
    sk, dark, belly, fr = "kelp_hide", dk("kelp_hide"), "kelp_belly", "kelp_frond"
    body = root.add(Part("body", (0, 18, 0)))
    body.box(sk, -4.4, -7.6, -9, 8.8, 8.4, 7)
    body.box(sk, -5.1, -8.0, -4, 10.2, 9.0, 9)
    body.box(sk, -4.2, -7.4, 3.6, 8.4, 7.8, 5.6)
    for i in range(6):                                                        # banded belly plates
        body.box(belly, -3.8, 0.3 + (0.5 if 1 < i < 5 else 0), -8.4 + i * 2.8, 7.6, 0.8, 2.5)

    def fronds(p, n, z0, dz, h, y, w=0.0):
        for i in range(n):
            for s in ((1, -1) if w else (0,)):
                q = kid(p, (s * w, y, z0 + i * dz), (-0.75 + 0.15 * (i % 2), 0, s * 0.35))
                hh = h * (1.0 - 0.18 * (i % 2))
                q.box(fr, -0.25, -hh * 0.6, -0.8, 0.5, hh * 0.65, 1.6)
                q.box(fr, -0.2, -hh, -0.4, 0.4, hh * 0.45, 1.0)
                q.box("fern", -0.32, -hh * 0.9, -0.15, 0.64, hh * 0.9, 0.3)

    fronds(body, 6, -7.0, 2.6, 4.2, -7.4)
    A.scale_side(body, dark, 5.0, (-6.6, -4.6, -2.6), (-3.8, 4.4, 5), 1.7, 0.45)
    neck = body.add(Part("neck", (0, -5, -8.4), (-0.5, 0, 0)))
    for i in range(4):
        w = 5.4 - i * 0.45
        neck.box(sk, -w * 0.5, -w * 0.45, -2.6 - i * 2.3, w, w * 0.9, 2.8)
        neck.box(belly, -w * 0.36, w * 0.38, -2.5 - i * 2.3, w * 0.72, 0.7, 2.0)
    fronds(neck, 4, -7.4, 2.1, 3.2, -2.0)
    head = neck.add(Part("head", (0, 0, -9), (0.5, 0, 0)))
    head.box(sk, -2.7, -2.8, -3.6, 5.4, 4.4, 4.4)
    head.box(sk, -2.1, -3.4, -3.0, 4.2, 0.9, 3.4)
    A.muzzle(head, face(sk, dark), -3.2, 5.2, 4.2, 2.8, 2.9, 2.2, -1.7, nose=1.0, steps=3, tooth_n=4, fang_h=1.8, snarl=2)
    for side, s in (("l", 1), ("r", -1)):
        A.eye(head, s, (1.9, -1.8, -3.5), 1.3, 1.1, ("socket", "eye_amber"), yaw=0.55, tilt=0.2, brow=dark, slit="socket")
        for i in range(3):
            q = kid(head, (s * 2.5, -1.6 + i * 1.2, 0.2), (0.9 - i * 0.2, 0, s * -0.5))
            q.box(fr, -0.2, 0, -0.7, 0.4, 3.6 - i * 0.4, 1.4)
        wh = head.add(Part(f"ear_{side}", (s * 1.5, 0.0, -7.6), (0.25, s * 0.75, 0)))
        for i in range(3):                                                    # whisker fronds
            q = kid(wh, (0, i * 0.35, 0), (0.12 * i, s * 0.12 * i, 0))
            q.box(fr, -0.15, -0.15, 0, 0.3, 0.3, 4.4 - i * 0.7)
            q.box("fern", -0.35, -0.12, 3.4 - i * 0.7, 0.7, 0.24, 1.4)
    jaw = head.add(Part("jaw", (0, 1.3, -1.8)))
    A.lower_jaw(jaw, face(belly, dark), 6.0, 3.6, 2.4, h=1.2, tooth_n=4, fang_h=1.4)
    A.beard(jaw, fr, (0, 0.9, -4.6), 3, 3.2, 0.7, 0.9, 0.3, 0.3)
    for side, s in (("l", 1), ("r", -1)):
        f = body.add(Part(f"wing_{side}", (s * 4.6, -1.6, -5), (0, 0, s * 0.5)))
        sb(f, sk, s, -0.4, -0.9, -1.4, 3.0, 1.8, 3.4)                          # seal flipper with fingers in it
        for i in range(5):
            q = kid(f, (s * 1.8, 0, -0.8 + i * 0.6), (0, s * (0.15 - i * 0.24), 0))
            sb(q, sk if i % 2 else dark, s, 0, -0.45, -0.55, 4.8 - abs(i - 1) * 0.5, 0.9, 1.1)
            sb(q, "claw", s, 4.6 - abs(i - 1) * 0.5, -0.2, -0.2, 0.9, 0.4, 0.4)
        h = kid(body, (s * 3.8, -0.6, 6.6), (0.1, s * -0.5, s * 0.4))           # small hind flippers
        sb(h, dark, s, 0, -0.35, -0.8, 3.4, 0.7, 2.0)
    seg, pv = body, (0, -3.6, 8.6)
    for k in range(4):
        w = 7.4 - k * 1.5
        t = seg.add(Part(f"seg{k + 1}", pv, (0.05, 0, 0)))
        t.box(sk, -w * 0.42, -w * 0.5, -0.2, w * 0.84, w, 5.2)
        t.box(sk, -w * 0.5, -w * 0.35, 0.1, w, w * 0.7, 4.8)
        t.box(belly, -w * 0.32, w * 0.42, 0.2, w * 0.64, 0.7, 4.6)
        fronds(t, 3, 0.8, 1.7, 3.6 - k * 0.3, -w * 0.45)
        seg, pv = t, (0, 0, 4.8)
    for k in (1, -1):                                                         # fluke of fronds
        for i in range(4):
            q = kid(seg, (0, 0, 4.4), (k * (0.15 + i * 0.28), 0, 0))
            q.box(fr, -0.3, -0.7, 0, 0.6, 1.4, 5.0 + i * 0.7)
            q.box("fern", -0.4, -0.15, 0, 0.8, 0.3, 5.6 + i * 0.7)
    return root


def platehead():
    """A heavy fish under an overlapping bone helmet, slate scales and a short fan tail."""
    root = Part("root")
    fi, dark, bo, fn = "plate_fish", dk("plate_fish"), "plate_bone", "plate_fin"
    body = root.add(Part("body", (0, 18, 0)))
    body.box(fi, -4.6, -12, -8, 9.2, 13, 17)
    body.box(fi, -6, -10, -7.6, 12, 9.4, 13)
    body.box(fi, -5, -9.6, 4, 10, 8.6, 5.4)
    body.box("silt_belly", -3.8, 0.4, -7.4, 7.6, 1.0, 14)
    A.scale_side(body, dark, 5.9, (-9.4, -7.2, -5.0, -2.8), (-3.6, 4.6, 5), 2.1, 0.5)
    A.scutes(body, bo, -11.7, (-7.0, 6.6, 6), 3.0, 0.8, lean=-0.2, edge=dk(bo))
    A.fan(body, fn, bo, (0, -11.6, 0.6), 7, 5.8, 1.7, 0.45, -1.15, t=0.6)
    A.fan(body, fn, bo, (0, 0.6, 5.0), 4, 3.6, 1.4, -2.1, -2.9, t=0.5)
    head = body.add(Part("head", (0, -5, -7.6)))
    head.box(fi, -4.9, -5.6, -4.4, 9.8, 9.8, 5)
    for k in range(4):                                                        # helm plates sliding over each other, ridged and nicked
        w = 9.4 + k * 1.1
        q = kid(head, (0, -5.4 - 0.2 * k, -6.2 + k * 2.0), (0.42 - k * 0.12, 0, 0))
        q.box(bo, -w / 2, -0.8, -1.2, w, 1.6, 3.4)
        q.box(bo, -w * 0.3, -1.4, -0.8, w * 0.6, 0.8, 2.8)
        q.box(dk(bo), -w / 2, -0.4, -1.45, w, 0.8, 0.4)
        for s in (1, -1):
            c = kid(q, (s * w / 2, 0.4, 0.6), (0, 0, s * -0.16))
            sb(c, bo, s, -0.7, -0.4, -1.4, 1.3, 5.2 + k * 0.5, 2.9)
            A.shard(c, bo, (s * 0.4, 2.0, 1.2), (-1.1, 0, s * 0.9), 0.9, 1.6)
    head.box(bo, -4.4, -3.6, -7.2, 8.8, 3.6, 1.6)                               # face plate, brow slots, blade teeth of bone
    head.box(bo, -3.2, -0.4, -7.6, 6.4, 2.6, 1.8)
    head.box(bo, -0.6, -4.6, -7.9, 1.2, 5.0, 1.2)
    for s in (1, -1):
        A.eye(head, s, (3.1, -1.7, -7.1), 1.7, 1.2, ("socket", "eye_amber"), yaw=0.5, tilt=0.25, brow=bo, slit="socket", blink=False)
        f = kid(head, (s * 1.5, 2.0, -7.0), (0.05, s * -0.3, 0))               # shearing blades instead of teeth
        sb(f, dk(bo), s, -1.2, 0, -0.5, 2.4, 1.4, 1.0)
        sb(f, bo, s, -0.9, 1.2, -0.3, 0.9, 1.3, 0.6)
        sb(f, bo, s, 0.4, 1.2, -0.3, 0.7, 0.8, 0.6)
        A.rivets(head, dk(bo), [(s * 2.3, 0.6, -7.7), (s * 1.2, -3.0, -7.3), (s * 3.6, -3.2, -7.3)], 0.6)
    jaw = head.add(Part("jaw", (0, 3.4, -2.6)))
    jaw.box(bo, -4.2, 0.2, -3.6, 8.4, 2.4, 4.6)
    jaw.box(bo, -3.2, 0.0, -5.0, 6.4, 2.2, 1.8)
    jaw.box("mouth", -3.0, -0.2, -4.4, 6.0, 0.5, 5.0)
    for s in (1, -1):
        A.fang(jaw, bo, (s * 0.9, 0.2, -4.7), 1.6, 1.0, up=True)
        A.fang(jaw, bo, (s * 2.4, 0.2, -4.5), 1.2, 0.9, up=True)
    for side, s in (("l", 1), ("r", -1)):
        f = body.add(Part(f"wing_{side}", (s * 5.6, -3, -3), (0, 0, s * 0.6)))
        for i in range(5):
            q = kid(f, (0, 0, i * 0.6), (0, s * (0.1 - i * 0.24), 0))
            sb(q, fn, s, 0, -0.3, -0.7, 5.6 - i * 0.35, 0.6, 1.5)
            sb(q, bo, s, 0, -0.45, -0.3, 6.0 - i * 0.35, 0.9, 0.5)
    seg, pv = body, (0, -5.6, 9)
    for k in range(2):
        w = 8.6 - k * 3.4
        t = seg.add(Part(f"seg{k + 1}", pv, (0, 0, 0)))
        t.box(fi, -w * 0.4, -w * 0.5, -0.2, w * 0.8, w, 5.2)
        t.box(fi, -w * 0.48, -w * 0.36, 0, w * 0.96, w * 0.72, 4.8)
        A.scale_side(t, dark, w * 0.47, (-w * 0.3, 0), (0.2, 4.2, 3), 1.6, 0.4)
        A.scutes(t, bo, -w * 0.48, (0.6, 4.0, 2), w * 0.3, 0.6, lean=-0.2)
        seg, pv = t, (0, 0, 4.8)
    for k in (1, -1):
        for i in range(5):
            q = kid(seg, (0, 0, 4.0), (k * (0.1 + i * 0.26), 0, 0))
            q.box(fn, -0.3, -0.9, 0, 0.6, 1.8, 5.0 + i * 0.7)
            q.box(bo, -0.45, -0.25, 0, 0.9, 0.5, 5.4 + i * 0.7)
    return root


def lampsnuffer():
    """Six arms under a dark crab-shell back speckled violet, and one slit eye that glows before it pulses."""
    root = Part("root")
    fl, fdk, sh, sdk, spot = "snuffer_flesh", dk("snuffer_flesh"), "snuffer_shell", dk("snuffer_shell"), "snuffer_spot"
    body = root.add(Part("body", (0, 14, 0)))
    body.box(fl, -6.4, -4.6, -6.6, 12.8, 5.0, 13)
    body.box(fl, -5.4, -0.2, -5.4, 10.8, 1.6, 10.8)
    for i in range(8):                                                        # skirts of soft skin under the shell
        a = i * math.pi / 4
        kid(body, (math.sin(a) * 6.0, -1.6, math.cos(a) * 6.0), (math.cos(a) * 0.3, 0, -math.sin(a) * 0.3)).box(fdk, -1.8, 0, -0.5, 3.6, 2.8, 1.0)
    shell = body.add(Part("shell", (0, -5, 0)))
    A.dome(shell, sh, 19, 7.0, 17, 0.6, 5, rim=sdk)
    for i in range(12):                                                       # horned rim
        a = i * math.pi / 6 + 0.26
        r = kid(shell, (math.sin(a) * 8.6, -0.4, -math.cos(a) * 7.8), (0, -a, 0))
        A.shard(r, sh, (0, 0, 0), (1.25, 0, 0), 1.6, 2.6, spot)
    A.rubble(shell, [sh, sdk], (-7, -6.0, -6, 14, 4, 12), 16, 8, (1.6, 3.4), 0.9, ("u", "u", "n", "s", "w", "e"))
    for (x, z) in ((-6, -4), (5, -2), (-3, 4), (6, 5), (0, -6), (-1, 0), (2.6, 2.6), (-5.6, 1.4)):
        y = -6.4 + (x * x + z * z) * 0.058
        q = kid(shell, (x, y, z), (z * 0.05, 0, x * 0.05))
        q.box(sdk, -0.9, -0.5, -0.9, 1.8, 0.8, 1.8)
        q.box(spot, -0.55, -0.8, -0.55, 1.1, 0.6, 1.1)
    head = body.add(Part("head", (0, -2, -6.6)))
    head.box(sh, -5.4, -2.8, -2.4, 10.8, 4.6, 3)
    for k, (y, h, rx) in enumerate(((-2.2, 2.0, 0.35), (1.2, 1.6, -0.35))):     # heavy lids above and below the slit
        q = kid(head, (0, y, -2.4), (rx, 0, 0))
        q.box(sdk, -5.0, -h / 2, -1.2, 10, h, 1.6)
        q.box(sh, -3.6, -h / 2 - 0.4, -1.0, 7.2, h + 0.4, 1.6)
    for s in (1, -1):
        for i in range(3):                                                    # mouth feelers
            q = kid(head, (s * (1.0 + i * 1.5), 1.6, -1.8), (0.2, 0, s * (-0.1 - i * 0.1)))
            q.box(fl, -0.5, 0, -0.5, 1.0, 2.4, 1.0)
            kid(q, (0, 2.3, 0), (0.5, 0, s * 0.2)).box(fdk, -0.35, 0, -0.35, 0.7, 2.0, 0.7)
    core = head.add(Part("core", (0, -0.5, -2.7)))
    core.box("socket", -4.4, -1.0, -0.1, 8.8, 2.0, 0.6)
    core.box("snuffer_eye", -3.8, -0.5, -0.35, 7.6, 1.0, 0.5)
    core.box("snuffer_eye", -1.4, -0.8, -0.45, 2.8, 1.6, 0.5)
    core.box("socket", -0.3, -0.8, -0.6, 0.6, 1.6, 0.4)
    for name, sx, sz in (("fl", 1, -1), ("fr", -1, -1), ("ml", 1, 0), ("mr", -1, 0), ("bl", 1, 1), ("br", -1, 1)):
        lg = root.add(Part(f"leg_{name}", (sx * 6, 15, sz * 5), (sz * 0.25, 0, sx * -0.35)))
        for i in range(3):
            lg.box(fl if i % 2 else fdk, -1.45 + i * 0.12, i * 2.0 - 0.4, -1.45 + i * 0.12, 2.9 - i * 0.24, 2.4, 2.9 - i * 0.24, sx < 0)
        for i in range(3):                                                    # suckers inside the arm
            sb(lg, spot, sx, -1.7, 0.6 + i * 1.8, -0.5, 0.5, 0.9, 1.0)
        tip = lg.add(Part(f"tip_{name}", (0, 6, 0), (0, 0, sx * 0.5)))
        tip.box(fl, -1.0, -0.4, -1.0, 2.0, 3.0, 2.0, sx < 0)
        tip.box(fdk, -0.7, 2.2, -0.7, 1.4, 2.6, 1.4, sx < 0)
        for i in range(2):
            sb(tip, spot, sx, -1.25, 0.3 + i * 1.7, -0.4, 0.4, 0.7, 0.8)
        q = kid(tip, (0, 4.6, 0), (0, 0, sx * 0.6))
        q.box(fl, -0.45, 0, -0.45, 0.9, 2.0, 0.9, sx < 0)
        q.box(spot, -0.6, 1.6, -0.6, 1.2, 1.0, 1.2, sx < 0)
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
    """Paths of the named parts. The detail parts from anatomy.py (d0, d1, ...) are never looked up, so they stay out, but
    a named part under one of them (a knee) is listed."""
    out = []

    def rec(p, prefix):
        for c in p.children:
            path = prefix + c.name
            if not DETAIL.fullmatch(c.name):
                out.append(path)
            rec(c, path + "/")

    rec(root, "")
    return out


def camel(mid):
    return "".join(w.capitalize() for w in mid.split("_"))


IMPORTS = """import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
"""


def write_java(entries):
    """WaveLayers holds one short method per mob and the part paths; the bodies sit in WaveMeshes1..N, a few mobs per
    class, because one class file cannot hold them all (65535 constants, 64 KB per method)."""
    for old in JAVA.parent.glob("WaveMeshes*.java"):
        old.unlink()
    groups, load = [[]], 0
    for e in entries:
        n = sum(len(p.boxes) for p in e[1].walk())
        if groups[-1] and load + n > 2400:
            groups.append([])
            load = 0
        groups[-1].append(e)
        load += n
    methods, names = [], []
    for g, group in enumerate(groups, 1):
        bodies = []
        for mid, root, tw, th in group:
            bodies.append(f"    static LayerDefinition {mid}() {{\n{java_layer(root, tw, th, name=mid)}\n    }}\n")
            methods.append(f"    public static LayerDefinition {mid}() {{\n        return WaveMeshes{g}.{mid}();\n    }}\n")
            ps = ", ".join(f'"{p}"' for p in paths(root))
            names.append(f'        PATHS.put("{mid}", new String[]{{{ps}}});')
            if root.joints:
                js = ", ".join(f'"{j}"' for j in root.joints)
                names.append(f'        JOINTS.put("{mid}", new String[]{{{js}}});')
        (JAVA.parent / f"WaveMeshes{g}.java").write_text(f"""package com.projectzero.client.wave;

{IMPORTS}
/** GENERATED by tools/mobs/wave.py: do not edit by hand. Bodies for {{@link WaveLayers}}. */
final class WaveMeshes{g} {{
    private WaveMeshes{g}() {{}}

{chr(10).join(bodies)}}}
""", encoding="utf-8")
    src = f"""package com.projectzero.client.wave;

import net.minecraft.client.model.geom.builders.LayerDefinition;

import java.util.HashMap;
import java.util.Map;

/**
 * GENERATED by tools/mobs/wave.py: do not edit by hand; change the builders there and re-run it.
 * One body layer per mob of the new mob wave, plus every named part's path so {{@link WaveModel}} can find parts by
 * name.
 */
public final class WaveLayers {{
    private WaveLayers() {{}}

    /** Part paths ("body/head/jaw") per mob id. */
    public static final Map<String, String[]> PATHS = new HashMap<>();
    /** Limbs that bend, per mob id: "leg_l:knee,ankle"; "leg_ml~:..." for a leg that reaches out sideways. */
    public static final Map<String, String[]> JOINTS = new HashMap<>();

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
    import sea_singers   # the sirens of the sea stacks (§36p)
    if sea_singers.MOBS[0] not in MOBS:
        MOBS.extend(sea_singers.MOBS)
    import gods   # the gods of the Nordic islands and their idols (§36q)
    if gods.MOBS[0] not in MOBS:
        MOBS.extend(gods.MOBS)
    import shrine_beasts   # the shrines' guardians and the Dominion's wardens (§28, §32f)
    if shrine_beasts.MOBS[0] not in MOBS:
        MOBS.extend(shrine_beasts.MOBS)
    import red_beasts   # the later red gate worlds (§28b, §29f)
    if red_beasts.MOBS[0] not in MOBS:
        MOBS.extend(red_beasts.MOBS)
    entries = []
    for i, (mid, build, (tw, th), rift, scale, cy) in enumerate(MOBS):
        root = build()
        root.joints = joints.rig(root)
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
        if mid in gods.IDOLS:   # asleep it is a statue: the same painting in rock, and no light in it
            gods.stone(tex, seed=900 + i).save(TEX / f"{mid}_rift.png")
            Image.new("RGBA", tex.size).save(TEX / f"{mid}_rift_glow.png")
        elif rift:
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
