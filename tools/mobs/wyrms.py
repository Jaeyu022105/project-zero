"""Wild wyvern, drake and sky-serpent kinds (DESIGN-DOCUMENT §26d): models, textures, fold fits, previews.

Run from the repo root:  python3 tools/mobs/wyrms.py [--preview DIR] [--only KIND]
(Rerunning also rewrites the serpent's two textures with tiny pixel drift; restore them with git if the serpent
did not change.)

Writes client/mob/WyrmRigs.java (every kind's createBodyLayer, folded-wing angles and membrane panel
lists), textures/entity/wyrm/<kind>.png and <kind>_glow.png. WyrmModel animates every winged kind from
the shared part names; StormthreadSerpentRenderer draws the serpent from its head and segment layers.

The learning set (2026-12-13) set the bar, never the design: dragon mods there read well because every
kind has its own silhouette (long neck vs short, spines vs plates, wing size), patterned scales with a
light rim and banded belly scutes, and bony wing fingers. Everything below is our own: own palettes,
own proportions and own signature details per kind.

  Gloomhollow Wyvern  lean cave wyvern, ash-violet hide, tiny pale eyes, big ear fans and a nose leaf,
                      long thin fingers, wing-arms arched high and far forward when it walks.
  Reedmire Wyvern     low, wide and long; moss-olive with dark mottling, cream throat, a frill fan on
                      each jaw hinge, webbed wing claws, a flat paddle tail.
  Rimecrest Wyvern    sleek; snow-white and steel-blue, a crest of ice crystals on the head, crystal
                      shards down the back and a crystal tail fan; long narrow wings.
  Cragback, Cinderhorn, Suncowl, Bellmane, Skerryfin and Kilnheart Drake: four legs, see drakes.py.
  Hailwing Drake      frost-grey, pale belly, crown horns, blade ridge, gold eyes; walks on long wing-arms
                      with a second, shorter wing pair folded on the back (DESIGN §32d).
  Stormthread Serpent pearl and teal sky serpent: whiskered horned head, a ribbon mane, a ribbon fin on
                      every segment and a cyan arc line down the back that glows.
"""
from __future__ import annotations

import math
import random
import sys
from pathlib import Path

import numpy as np
from PIL import Image

sys.path.insert(0, str(Path(__file__).parent))
import anatomy as A  # noqa: E402
import drakes as D  # noqa: E402
from mobmodel import Part, pack, face_regions, java_layer, render, world_transforms, point  # noqa: E402

ROOT = Path(__file__).resolve().parents[2]
JAVA = ROOT / "src/main/java/com/projectzero/client/mob/WyrmRigs.java"
TEXDIR = ROOT / "src/main/resources/assets/projectzero/textures/entity/wyrm"
TEX_W, TEX_H = 256, 512
GROUND = 24.0
FOLDED_SHRINK = 0.85
HITBOX_H = {"gloomhollow_wyvern": 1.6, "reedmire_wyvern": 1.4, "rimecrest_wyvern": 1.8,
            "cragback_drake": 2.0, "cinderhorn_drake": 2.4, "hailwing_drake": 2.0, "suncowl_drake": 2.1,
            "bellmane_drake": 2.3, "skerryfin_drake": 2.3, "kilnheart_drake": 2.4}   # WyrmKind heights   # WyrmModel shrinks folded membranes by this much (like the Ember Wyvern)

# ------------------------------------------------------------------------------------------- kinds
# Sizes are in model pixels before the renderer's per-kind scale (WyrmRigs.SCALE), which fits the hitbox.
KINDS = {
    "gloomhollow_wyvern": dict(
        plan="wyvern", scale=0.95, body=(10, 9, 16), neck=3, neck_w=6.2, head=(6, 5, 6.5), snout=6.5,
        tail=6, tail_w=6.0, arm=(13, 18), fingers=((27, 8), (25, 9), (21, 9), (16, 8)), reach=1.0,
        legs=1.0, spines="nubs", horns="none", extras=("ears", "noseleaf"),
        pal=dict(hide=((92, 84, 104), (124, 116, 138), (56, 50, 66)), belly=((146, 136, 150), (172, 164, 176), (108, 98, 112)),
                 plate=((70, 62, 82), (98, 90, 110), (40, 34, 48)), membrane=((64, 52, 74), (92, 80, 104), (36, 28, 44)),
                 horn=((176, 168, 160), (206, 200, 190), (110, 104, 98)), claw=((196, 190, 178), (226, 222, 212), (120, 114, 104)),
                 eye=((214, 226, 232), (250, 252, 255), (70, 80, 90)), ear=((150, 118, 132), (186, 150, 162), (96, 70, 84))),
        pattern="scale", membrane_tears=0.03),
    "reedmire_wyvern": dict(
        plan="wyvern", scale=1.0, body=(14, 9, 20), neck=3, neck_w=7.0, head=(7.5, 4.6, 7), snout=7.5,
        tail=6, tail_w=8.0, arm=(11, 14), fingers=((20, 8), (18, 9), (15, 8), (11, 7)), reach=0.8,
        legs=0.8, spines="ridge", horns="stubs", extras=("frills", "paddle", "webs"),
        pal=dict(hide=((78, 92, 52), (104, 120, 70), (44, 54, 30)), belly=((188, 176, 132), (210, 200, 160), (140, 128, 92)),
                 plate=((58, 66, 38), (82, 92, 54), (34, 40, 22)), membrane=((84, 92, 58), (112, 122, 78), (50, 56, 34)),
                 horn=((120, 104, 76), (150, 134, 100), (78, 66, 46)), claw=((150, 140, 110), (182, 172, 140), (90, 82, 60)),
                 eye=((236, 168, 40), (255, 210, 100), (40, 20, 4)), frill=((150, 84, 52), (196, 120, 70), (96, 50, 30))),
        pattern="mottle", membrane_tears=0.0),
    "rimecrest_wyvern": dict(
        plan="wyvern", scale=1.0, body=(11, 10, 18), neck=3, neck_w=6.2, head=(6.6, 5, 7), snout=7.5,
        tail=6, tail_w=6.6, arm=(14, 19), fingers=((29, 8), (27, 9), (23, 9), (17, 8)), reach=0.8,
        legs=1.05, spines="crystal", horns="crystal", extras=("tailfan",),
        pal=dict(hide=((206, 214, 222), (236, 240, 246), (150, 162, 178)), belly=((120, 146, 172), (150, 176, 198), (84, 106, 132)),
                 plate=((96, 120, 150), (128, 152, 180), (60, 78, 104)), membrane=((128, 152, 178), (168, 190, 210), (84, 104, 130)),
                 horn=((150, 214, 236), (212, 246, 255), (86, 150, 186)), claw=((60, 74, 92), (96, 112, 132), (30, 38, 50)),
                 eye=((120, 220, 255), (220, 250, 255), (10, 40, 70))),
        pattern="frost", membrane_tears=0.0),
    # The drakes have their own bodies, see drakes.py. back: the ridge and the kind's details; crown: horns; skull: sizes.
    "cragback_drake": dict(
        plan="drake", tex=(512, 352), body=(16, 13, 23), neck=4, neck_w=7.4, neck_l=5.6, tail=7, tail_w=8.6, tail_l=7.4,
        arm=(9, 11), fingers=((15, 7), (13, 8), (10, 7)), reach=0.0, legs=0.92, leg_w=1.12, hip_pitch=0.10, foot="dig",
        back="ledges", crown="ram", ridge=1.0,
        skull=dict(w=8.4, h=7.4, d=7.0, l=6.4, w0=6.6, w1=5.0, h0=4.8, h1=3.8, nose=1.2, fang=2.0),
        pal=dict(hide=((96, 98, 100), (128, 130, 130), (56, 58, 62)), belly=((176, 140, 84), (202, 168, 108), (126, 96, 54)),
                 plate=((150, 116, 64), (186, 150, 92), (96, 70, 36)), membrane=((112, 92, 66), (142, 120, 90), (68, 54, 38)),
                 rock=((110, 108, 104), (146, 144, 138), (66, 64, 62)), scale=((112, 112, 110), (146, 146, 142), (68, 68, 70)),
                 horn=((92, 86, 80), (130, 122, 112), (50, 47, 44)), claw=((56, 52, 50), (92, 88, 84), (30, 28, 28)),
                 eye=((250, 200, 60), (255, 236, 150), (60, 30, 0))),
        pattern="strata", membrane_tears=0.0),
    "cinderhorn_drake": dict(
        plan="drake", tex=(512, 352), body=(16, 14, 26), neck=5, neck_w=7.8, neck_l=5.8, tail=8, tail_w=8.8, tail_l=7.8,
        arm=(15, 19), fingers=((28, 9), (26, 10), (21, 10)), reach=0.0, legs=1.08, leg_w=1.05, hip_pitch=0.10, foot="claw",
        back="blades", crown="swept", ridge=1.0,
        skull=dict(w=7.8, h=6.8, d=7.4, l=8.6, w0=5.8, w1=4.0, h0=4.4, h1=3.0, nose=0.9, fang=2.8),
        pal=dict(hide=((44, 36, 36), (72, 58, 54), (22, 18, 18)), belly=((112, 42, 28), (154, 66, 38), (68, 22, 14)),
                 plate=((34, 28, 28), (66, 52, 48), (14, 11, 11)), membrane=((96, 28, 20), (140, 50, 32), (50, 12, 10)),
                 scale=((56, 42, 40), (92, 68, 58), (26, 20, 20)),
                 horn=((62, 50, 44), (112, 94, 80), (26, 20, 18)), claw=((34, 30, 30), (78, 68, 62), (14, 12, 12)),
                 eye=((255, 150, 30), (255, 230, 140), (80, 10, 0)), seam=((255, 110, 30), (255, 190, 80), (200, 50, 10))),
        pattern="cinder", membrane_tears=0.02),
    # DESIGN §32d (owner reference set 2026-12-21, a four-winged dragon's flight loop): walks on its long front
    # wing-arms like the wyverns, with a second, shorter pair of wings folded along the back behind them that
    # beats a quarter cycle after the front pair. Ours: frost-grey hide with a pale belly, swept-back crown
    # horns and a blade ridge, gold eyes, deep blue membranes.
    # Its torso, neck, skull and tail come from drakes.py since 2026-12-30; the wings and the stance are as they were.
    "hailwing_drake": dict(
        plan="wyvern", tex=(512, 352), body=(12, 11, 21), neck=5, neck_w=5.8, neck_l=5.6, tail=8, tail_w=6.4, tail_l=7.6,
        neck_rest=(-0.74, -0.10, 0.20, 0.30, 0.28), head_rest=0.26,
        arm=(15, 20), fingers=((31, 7), (28, 8), (24, 8), (18, 7)), reach=0.9, extras=("tailfan",),
        legs=0.98, leg_w=0.86, hip_pitch=0.10, foot="claw", back="ice", crown="ice", ridge=0.95, tail_drop=-0.22,
        rear_wings=dict(scale=0.66, z=1.0),
        skull=dict(w=6.4, h=5.6, d=6.6, l=7.4, w0=4.8, w1=3.3, h0=3.8, h1=2.6, nose=0.75, fang=2.2),
        pal=dict(hide=((168, 180, 198), (208, 218, 232), (112, 124, 146)), belly=((224, 226, 218), (244, 244, 236), (174, 176, 170)),
                 plate=((116, 132, 162), (152, 168, 196), (76, 90, 120)), membrane=((70, 96, 150), (112, 140, 194), (40, 58, 100)),
                 scale=((148, 162, 188), (188, 202, 224), (100, 114, 142)), crystal=((150, 214, 238), (218, 246, 255), (88, 150, 190)),
                 horn=((226, 226, 216), (248, 248, 240), (160, 160, 150)), claw=((56, 66, 86), (96, 108, 130), (28, 34, 48)),
                 eye=((240, 196, 70), (255, 236, 150), (90, 50, 0))),
        pattern="frost", membrane_tears=0.0),
    # ---- DESIGN §26h (owner 2026-12-30: "dont forget about drakes"): one for each land that had none
    "suncowl_drake": dict(
        plan="drake", tex=(512, 352), body=(12, 11, 23), neck=5, neck_w=5.6, neck_l=5.8, tail=9, tail_w=6.4, tail_l=7.6,
        neck_rest=(-0.86, -0.12, 0.20, 0.34, 0.30), head_rest=0.32,
        arm=(13, 17), fingers=((25, 8), (23, 9), (19, 9), (14, 8)), reach=0.0, legs=1.18, leg_w=0.78, hip_pitch=0.06, foot="claw",
        back="quills", crown="lyre", ridge=0.72, cowl=True, tail_drop=-0.16,
        skull=dict(w=6.0, h=5.4, d=6.2, l=6.6, w0=4.4, w1=3.0, h0=3.6, h1=2.4, nose=0.7, fang=1.7, eye=(2.1, 1.6)),
        pal=dict(hide=((198, 146, 92), (226, 180, 124), (140, 94, 56)), belly=((232, 214, 176), (246, 232, 202), (186, 162, 122)),
                 plate=((150, 72, 48), (184, 100, 66), (100, 42, 28)), membrane=((206, 112, 60), (236, 156, 92), (146, 66, 36)),
                 scale=((176, 112, 70), (208, 146, 96), (122, 70, 42)), band=((158, 74, 50), (190, 100, 68), (110, 46, 30)),
                 horn=((62, 48, 42), (104, 84, 70), (34, 26, 24)), claw=((60, 48, 42), (100, 82, 70), (32, 26, 24)),
                 cowl=((46, 156, 150), (96, 204, 190), (22, 96, 98)), cowl2=((244, 190, 70), (255, 224, 130), (196, 130, 34)),
                 eye=((255, 206, 60), (255, 240, 160), (70, 36, 0))),
        pattern="mesa", membrane_tears=0.0),
    "bellmane_drake": dict(
        plan="drake", tex=(512, 352), body=(18, 14, 23), neck=3, neck_w=8.6, neck_l=5.4, tail=6, tail_w=7.4, tail_l=7.0,
        neck_rest=(-0.72, -0.02, 0.36), head_rest=0.36,
        arm=(12, 15), fingers=((21, 9), (19, 10), (16, 10), (12, 8)), reach=0.0, legs=0.98, leg_w=1.22, hip_pitch=0.08, foot="claw",
        back="curls", crown="guardian", ridge=0.95, tail_drop=0.22,
        skull=dict(w=9.6, h=8.4, d=7.4, l=4.4, w0=7.8, w1=6.6, h0=5.4, h1=4.4, nose=1.7, fang=2.6, eye=(2.7, 2.1), yaw=0.42, drop=0.30),
        pal=dict(hide=((176, 52, 40), (212, 84, 58), (116, 28, 26)), belly=((226, 186, 110), (246, 214, 150), (172, 126, 62)),
                 plate=((206, 150, 58), (240, 196, 98), (146, 96, 30)), membrane=((236, 222, 196), (252, 244, 226), (188, 168, 138)),
                 scale=((196, 72, 48), (228, 116, 70), (138, 40, 30)), mane=((36, 118, 104), (72, 164, 142), (18, 70, 66)),
                 mane2=((226, 196, 118), (248, 226, 160), (170, 134, 66)), bronze=((168, 122, 54), (222, 178, 94), (100, 68, 28)),
                 horn=((232, 206, 150), (250, 234, 190), (176, 142, 90)), claw=((232, 206, 150), (250, 234, 190), (176, 142, 90)),
                 ear=((232, 150, 120), (246, 180, 150), (180, 100, 80)), eye=((255, 214, 80), (255, 244, 180), (60, 20, 0))),
        pattern="temple", membrane_tears=0.0),
    "skerryfin_drake": dict(
        plan="drake", tex=(512, 352), body=(17, 13, 29), neck=5, neck_w=7.4, neck_l=6.2, tail=8, tail_w=9.0, tail_l=8.0,
        neck_rest=(-0.80, -0.22, 0.22, 0.38, 0.32), head_rest=0.30,
        arm=(13, 15), fingers=((22, 10), (21, 11), (18, 11)), reach=0.0, legs=0.86, leg_w=1.02, hip_pitch=0.08, foot="web",
        back="sail", crown="prow", ridge=1.0, tail_drop=-0.18,
        skull=dict(w=7.2, h=6.2, d=7.2, l=9.4, w0=5.4, w1=3.8, h0=4.0, h1=2.8, nose=0.8, fang=2.4),
        pal=dict(hide=((34, 50, 66), (62, 84, 104), (16, 24, 36)), belly=((220, 226, 226), (242, 246, 244), (166, 178, 184)),
                 plate=((26, 38, 52), (54, 74, 92), (12, 18, 28)), membrane=((40, 92, 112), (84, 146, 160), (18, 50, 66)),
                 scale=((44, 64, 82), (78, 104, 124), (22, 34, 48)), sail=((66, 146, 152), (130, 204, 196), (28, 84, 98)),
                 horn=((204, 194, 168), (234, 226, 204), (140, 130, 108)), claw=((60, 66, 72), (104, 110, 114), (28, 32, 38)),
                 eye=((150, 236, 210), (224, 255, 240), (0, 40, 40))),
        pattern="orca", membrane_tears=0.0),
    "kilnheart_drake": dict(
        plan="drake", tex=(512, 352), body=(21, 14, 27), neck=3, neck_w=10.0, neck_l=5.6, tail=6, tail_w=10.4, tail_l=7.6,
        neck_rest=(-0.18, 0.06, 0.12), head_rest=0.06,
        arm=(13, 17), fingers=((24, 9), (22, 10), (18, 10)), reach=0.0, legs=0.86, leg_w=1.32, hip_pitch=0.06, foot="dig",
        back="furnace", crown="anvil", ridge=1.0, tail_drop=-0.22,
        skull=dict(w=11.4, h=6.6, d=8.0, l=8.4, w0=9.6, w1=7.6, h0=4.6, h1=3.2, nose=1.3, fang=2.6, eye=(1.5, 0.9), yaw=0.75),
        pal=dict(hide=((112, 104, 100), (146, 138, 132), (66, 60, 60)), belly=((74, 62, 60), (104, 88, 82), (40, 32, 32)),
                 plate=((64, 58, 60), (98, 90, 90), (32, 28, 32)), membrane=((58, 44, 46), (92, 66, 60), (28, 20, 24)),
                 rock=((138, 130, 124), (176, 168, 160), (84, 78, 76)), scale=((126, 118, 112), (162, 152, 144), (76, 70, 68)),
                 horn=((50, 46, 50), (90, 84, 86), (24, 22, 26)), claw=((36, 32, 36), (76, 70, 72), (16, 14, 18)),
                 eye=((255, 196, 90), (255, 240, 190), (120, 30, 0)), seam=((255, 132, 34), (255, 214, 112), (206, 58, 14))),
        pattern="crust", membrane_tears=0.09),
}

SERPENT = dict(
    pal=dict(hide=((222, 226, 220), (246, 248, 244), (170, 178, 176)), belly=((62, 150, 150), (96, 186, 182), (36, 104, 108)),
             plate=((48, 128, 132), (80, 168, 170), (26, 86, 92)), membrane=((70, 170, 172), (130, 214, 210), (40, 120, 126)),
             horn=((210, 196, 150), (240, 228, 186), (150, 136, 96)), claw=((200, 190, 150), (230, 222, 186), (140, 130, 96)),
             eye=((120, 240, 255), (230, 255, 255), (0, 60, 90)), whisker=((236, 230, 200), (255, 252, 230), (180, 170, 140)),
             ribbon=((62, 158, 162), (128, 212, 208), (34, 108, 116)), tongue=((176, 84, 104), (214, 126, 140), (116, 44, 66)),
             arc=((90, 230, 255), (200, 250, 255), (40, 160, 220)),
             scale=((150, 196, 192), (196, 226, 222), (104, 150, 150))),
    pattern="scale")


# ------------------------------------------------------------------------------------------- builders
# Owner feedback 2026-12-14: the folded wing-arm should be a real curve (more segments), and the drakes and
# Rimecrest looked flat. So every joint now has an overlapping cuff (no hard seams), muscles and scale rows
# sit proud of the core boxes for depth, and the texture is painted in world space (see paint) so colour
# and pattern flow across parts instead of restarting on every box.

def X(s, x0, w):
    """Box x range for a side (left grows +x, right grows -x)."""
    return x0 if s > 0 else -x0 - w


def membrane(parent, side, s, tag, x0, span, y, z0, chord, nseg, chord_end=None, panels=None, out0=0.0, owner=""):
    """Hinged membrane panels (inner + trailing edge) like the Ember Wyvern's, so they can billow."""
    m = side.startswith("right")
    seg = span / nseg
    lap = seg * 0.12
    for i in range(nseg):
        ch = chord if chord_end is None else chord + (chord_end - chord) * (i + 1) / nseg
        inner = ch * 0.6
        dy = 0.06 * (i % 2)
        piece = parent.add(Part(f"{side}_{tag}_{i}", (s * (x0 + i * seg), y + dy, z0), (0, 0, 0)))
        piece.box("membrane_in", -lap / 2 if s > 0 else -seg - lap / 2, 0, 0, seg + lap, 0.05, inner, m)
        edge = piece.add(Part(f"{side}_{tag}_{i}_edge", (0, 0.03, inner - 0.3), (0, 0, 0)))
        edge.box("membrane", -lap / 2 if s > 0 else -seg - lap / 2, 0, 0, seg + lap, 0.05, ch - inner + 0.3, m)
        if panels is not None and side == "left":
            panels.append((f"{tag}_{i}", round(min(1.0, out0 + (i + 0.5) / nseg * 0.5), 2), owner))


def cuff(part, mat, w, h, z, d, y=0.0, grow=0.7):
    """A short sleeve a little wider than the bone, over a joint, so neighbouring parts blend."""
    part.box(mat, -w / 2 - grow / 2, y - h / 2 - grow / 2, z, w + grow, h + grow, d)


def scale_rows(part, c, w, top_y, z0, z1, rows=2, size=1.0):
    """Overlapping dorsal scales either side of the spine (depth on the back)."""
    n = max(2, int((z1 - z0) / 2.6))
    for r in range(rows):
        x = 1.2 + r * (w / 2 - 1.6) / max(1, rows - 1) if rows > 1 else 1.4
        for k in range(n):
            z = z0 + k * (z1 - z0) / n + (r % 2) * 0.9
            for s in (1, -1):
                part.box("plate", s * x - 0.9 * size if s > 0 else s * x - 0.9 * size, top_y - 0.45 * size,
                         z, 1.8 * size, 0.9 * size, 2.4)


def neck_and_head(body, c, front_z, top_y):
    n = c["neck"]
    w0 = c["neck_w"]
    parent, pivot = body, (0, top_y + 3.5, front_z + 1.0)
    rest = {3: (-0.55, 0.18, 0.30), 4: (-0.62, 0.12, 0.16, 0.22)}[n]
    for i in range(n):
        w = w0 - i * 0.6
        nk = parent.add(Part(f"neck{i + 1}", pivot, (rest[i], 0, 0)))
        nk.box("hide", -w / 2, -w / 2, -7, w, w, 8)
        cuff(nk, "hide", w, w, 0.0, 1.6, grow=0.8)                                # joint sleeve to the previous part
        nk.box("belly", -w / 2 + 1.0, w / 2 - 0.6, -6.6, w - 2.0, 1.2, 7.2)
        nk.box("hide", -w / 2 - 0.35, -w / 2 + 1.0, -5.6, 0.7, w - 2.6, 5.0)       # neck muscle cords
        nk.box("hide", w / 2 - 0.35, -w / 2 + 1.0, -5.6, 0.7, w - 2.6, 5.0, True)
        for k in range(2):
            nk.box("plate", -0.9, -w / 2 - 0.5, -6.2 + k * 3.2, 1.8, 0.8, 2.6)     # dorsal scales
        spine(nk, c, f"neck{i + 1}", -w / 2, -3.5, 0.9 - i * 0.12)
        parent, pivot = nk, (0, 0, -6.5)
    hw, hh, hd = c["head"]
    head = parent.add(Part("head", (0, 0.2, -5.8), (0.30, 0, 0)))
    head.box("hide", -hw / 2, -hh * 0.6, -hd, hw, hh, hd + 0.5)                        # cranium
    cuff(head, "hide", hw * 0.8, hh * 0.85, 0.0, 1.4, y=-hh * 0.1, grow=0.6)           # skull base over the neck joint
    head.box("hide", -hw / 2 - 0.3, -hh * 0.6 - 0.8, -hd, hw * 0.36, 1.4, hd * 0.7)     # brow ridges
    head.box("hide", hw / 2 + 0.3 - hw * 0.36, -hh * 0.6 - 0.8, -hd, hw * 0.36, 1.4, hd * 0.7, True)
    head.box("plate", -hw / 2 - 0.5, -hh * 0.15, -hd + 0.6, 1.0, hh * 0.55, hd * 0.75)  # cheek plates
    head.box("plate", hw / 2 - 0.5, -hh * 0.15, -hd + 0.6, 1.0, hh * 0.55, hd * 0.75, True)
    sl = c["snout"]
    sw = hw * 0.66
    head.box("hide", -sw / 2, -hh * 0.45, -hd - sl, sw, hh * 0.72, sl)                 # snout
    head.box("hide", -sw / 2 - 0.3, -hh * 0.45 + hh * 0.42, -hd - sl + 0.4, sw + 0.6, hh * 0.32, sl - 0.6)  # upper lip
    head.box("hide", -sw / 2 + 0.5, -hh * 0.38, -hd - sl - 2.4, sw - 1.0, hh * 0.55, 2.6)  # snout tip
    head.box("plate", -sw / 2 + 0.8, -hh * 0.45 - 0.5, -hd - sl + 0.5, sw - 1.6, 0.6, sl - 1.0)  # nasal scales
    head.box("skin_dark", -sw / 2 + 0.6, -hh * 0.38 - 0.2, -hd - sl - 2.5, 0.9, 0.8, 0.8)  # nostrils
    head.box("skin_dark", sw / 2 - 1.5, -hh * 0.38 - 0.2, -hd - sl - 2.5, 0.9, 0.8, 0.8, True)
    eye_h = 1.1 if "ears" in c["extras"] else 1.3
    head.box("eye", -hw / 2 - 0.25, -hh * 0.45, -hd + 0.6, 0.4, eye_h, 1.8)
    head.box("eye", hw / 2 - 0.15, -hh * 0.45, -hd + 0.6, 0.4, eye_h, 1.8, True)
    A.eyelid(head, "hide", (-hw / 2 - 0.25, -hh * 0.45, -hd + 0.6, 0.4, eye_h, 1.8))
    A.eyelid(head, "hide", (hw / 2 - 0.15, -hh * 0.45, -hd + 0.6, 0.4, eye_h, 1.8))
    tip = -hd - sl - 2.0
    for k in range(4):
        z = tip + 0.4 + k * (sl / 4)
        head.box("tooth", -sw / 2 + 0.2, hh * 0.27, z, 0.6, 1.3 if k % 2 == 0 else 0.9, 0.6)
        head.box("tooth", sw / 2 - 0.8, hh * 0.27, z, 0.6, 1.3 if k % 2 == 0 else 0.9, 0.6, True)
    # Lower jaw (owner 2026-12-19: "why do the dragons look like they have an underbite"). It used to run
    # past the snout tip with a chin block under it. Now it ends tucked under the snout tip and tapers, so
    # the upper jaw overhangs it like a reptile's and the bite closes flush.
    jaw = head.add(Part("jaw", (0, hh * 0.3, -hd + 0.8), (0.0, 0, 0)))
    jl = sl + 1.6
    jaw.box("hide", -sw / 2 + 0.3, 0, -jl + 1.4, sw - 0.6, 1.6, jl - 1.4)
    jaw.box("hide", -sw / 2 + 0.8, 0.1, -jl, sw - 1.6, 1.3, 1.5)                      # tapered tip
    jaw.box("hide", -hw / 2 + 0.4, -0.4, -3.6, hw - 0.8, 2.4, 3.8)                      # jaw muscle at the hinge
    jaw.box("belly", -sw / 2 + 0.8, 1.4, -jl + 1, sw - 1.6, 0.5, jl - 1)
    for k in range(3):
        z = -jl + 0.6 + k * 2.2
        inset = 0.5 if k == 0 else 0.0
        jaw.box("tooth", -sw / 2 + 0.5 + inset, -0.8, z, 0.5, 0.8, 0.5)
        jaw.box("tooth", sw / 2 - 1.0 - inset, -0.8, z, 0.5, 0.8, 0.5, True)
    head_features(head, jaw, c, hw, hh, hd, sl)
    return head


def head_features(head, jaw, c, hw, hh, hd, sl):
    horns, ex = c["horns"], c["extras"]
    for side, s in (("left", 1), ("right", -1)):
        m = side == "right"
        if horns == "stubs":
            h = head.add(Part(f"{side}_horn", (s * hw * 0.32, -hh * 0.6, -1.5), (0.7, s * 0.3, 0)))
            h.box("horn", -0.7, -0.7, 0, 1.4, 1.4, 2.2, m)
            h.box("horntip", -0.45, -0.45, 2.0, 0.9, 0.9, 1.6, m)
        elif horns == "ram":
            h1 = head.add(Part(f"{side}_horn", (s * hw * 0.42, -hh * 0.5, -1.0), (0.2, s * 0.9, 0)))
            h1.box("horn", -1.3, -1.3, 0, 2.6, 2.6, 4.5, m)
            h1.box("horn", -1.5, -1.5, 0.2, 3.0, 3.0, 1.0, m)                          # growth ridge
            h2 = h1.add(Part(f"{side}_horn2", (0, 0, 4.2), (1.3, 0, 0)))
            h2.box("horn", -1.0, -1.0, 0, 2.0, 2.0, 4.0, m)
            h2.box("horn", -1.2, -1.2, 0.2, 2.4, 2.4, 0.8, m)
            h3 = h2.add(Part(f"{side}_horn3", (0, 0, 3.8), (0.5, s * 1.0, 0)))
            h3.box("horntip", -0.65, -0.65, 0, 1.3, 1.3, 3.0, m)
        elif horns == "crown":
            for k, (dx, ln, yr) in enumerate(((0.42, 9.0, 0.28), (0.22, 7.5, 0.12), (0.5, 5.5, 0.55))):
                h = head.add(Part(f"{side}_horn_{k}", (s * hw * dx, -hh * 0.6 + k * 0.6, -1.4 - k * 1.2),
                                  (0.42 - k * 0.08, s * yr, 0)))
                h.box("horn", -0.9, -0.9, 0, 1.8, 1.8, ln * 0.6, m)
                h.box("horn", -1.1, -1.1, 0, 2.2, 2.2, 0.9, m)
                h2 = h.add(Part(f"{side}_horn_{k}_tip", (0, 0, ln * 0.58), (-0.18, 0, 0)))
                h2.box("horn", -0.6, -0.6, 0, 1.2, 1.2, ln * 0.3, m)
                h2.box("horntip", -0.4, -0.4, ln * 0.28, 0.8, 0.8, ln * 0.24, m)
        elif horns == "crystal":
            for k in range(3):
                h = head.add(Part(f"{side}_crystal_{k}", (s * (0.8 + k * 0.6), -hh * 0.6, -3.8 + k * 1.6),
                                  (0.55 + k * 0.1, s * (0.1 + k * 0.12), s * -0.25)))
                h.box("crystal", -0.6, -0.6 - k * 0.1, 0, 1.2, 1.2, 4.0 + k * 1.2, m)
                h.box("crystal", -0.35, -0.35, 4.0 + k * 1.2, 0.7, 0.7, 1.6, m)
        if "ears" in ex:
            ear = head.add(Part(f"{side}_ear", (s * hw * 0.42, -hh * 0.6, -1.6), (0.35, s * 0.25, s * 0.55)))
            ear.box("ear", -0.15, -6.5, -1.6, 0.3, 6.5, 4.4, m)
            ear.box("hide", -0.4, -6.8, -1.8, 0.8, 6.8, 0.8, m)
            ear.box("hide", -0.35, -4.0, 2.4, 0.7, 4.0, 0.6, m)
        if "frills" in ex:
            fr = head.add(Part(f"{side}_frill", (s * hw * 0.5, hh * 0.1, -1.2), (0.2, s * 0.55, s * -0.3)))
            fr.box("frill", -0.15, -2.6, -0.5, 0.3, 5.2, 5.0, m)
            for k in range(3):
                fr.box("horn", -0.25, -2.8 + k * 2.4, -0.3, 0.5, 0.5, 5.4, m)
    if "noseleaf" in ex:
        nl = head.add(Part("noseleaf", (0, -hh * 0.45, -hd - c["snout"] - 1.6), (-0.3, 0, 0)))
        nl.box("ear", -1.4, -3.0, -0.2, 2.8, 3.0, 0.3)
    if horns == "crystal":
        cr = head.add(Part("crest", (0, -hh * 0.6, -4.0), (0.45, 0, 0)))
        for k in range(4):
            cr.box("crystal", -0.4, -1.6 - k * 0.6, k * 1.6, 0.8, 1.6 + k * 0.6, 1.2)
    if horns in ("crown", "ram"):
        fr = head.add(Part("nape_frill", (0, -hh * 0.4, 0.2), (-0.35, 0, 0)))
        for k, x in enumerate((-2.0, 0.0, 2.0)):
            fr.box("plate", x - 0.6, -2.6 + abs(x) * 0.4, 0, 1.2, 2.6 - abs(x) * 0.4, 2.2)


def spine(part, c, tag, top_y, z, size):
    kind = c["spines"]
    if size <= 0.2:
        return
    p = part.add(Part(f"{tag}_spine", (0, top_y, z), (-0.55, 0, 0)))
    if kind == "nubs":
        p.box("plate", -0.4, -1.6 * size, -0.8, 0.8, 1.6 * size, 1.6)
    elif kind == "ridge":
        p.box("plate", -0.3, -2.0 * size, -1.6, 0.6, 2.0 * size, 3.2)
    elif kind == "crystal":
        p.box("crystal", -0.5, -4.0 * size, -0.6, 1.0, 4.0 * size, 1.2)
        p.box("crystal", -0.3, -2.4 * size, 0.8, 0.6, 2.4 * size, 0.8)
        p.box("crystal", -0.25, -5.0 * size, -0.35, 0.5, 1.2, 0.7)
    elif kind == "slabs":
        p.rot = (-0.25, 0, 0)
        p.box("plate", -2.6 * size, -1.6, -2.0, 5.2 * size, 1.6, 4.4)
        p.box("plate", -1.8 * size, -2.6, -1.2, 3.6 * size, 1.1, 3.0)                 # stacked strata
    elif kind == "blades":
        p.box("plate", -0.45, -4.6 * size, -1.4, 0.9, 4.6 * size, 2.6)
        p.box("plate", -0.7, -1.4, -1.8, 1.4, 1.4, 3.4)                               # blade root


ARM_SEG = 2      # sub-bones per wing bone: the folded arm bends through these into a smooth arch


def wings(body, c, shoulder, panels, pre=""):
    """Wing-arms: shoulder, two-part arm, two-part forearm, hand (thumb claw) and fingers carrying the
    membranes. The extra sub-bones (wing_arm2, wing_fore2) let the folded arm bend as a curve.
    pre names a second pair ("_rear": left_rear_wing_arm ...), which reuses the first pair's panel list."""
    a_len, f_len = c["arm"]
    drake = c["plan"] == "drake"
    for base, s in (("left", 1), ("right", -1)):
        m = base == "right"
        side = base + pre
        sx, sy, sz = shoulder
        th = 3.6 if not drake else 3.0
        ch_arm = 14 if not drake else 10
        # upper arm in two halves
        arm = body.add(Part(f"{side}_wing_arm", (s * sx, sy, sz), (0.0, s * -0.10, s * -0.30)))
        half = a_len / 2
        arm.box("hide", X(s, -0.6, half + 1.2), -th / 2, -th / 2, half + 1.2, th, th, m)
        arm.box("hide", X(s, -1.4, 3.4), -th / 2 - 0.6, -th / 2 - 0.4, 3.4, th + 1.2, th + 0.8, m)   # shoulder muscle
        membrane(arm, side, s, "arm_mem", 0, half, 0.4, th / 2, ch_arm, 1, panels=panels, owner="wing_arm")
        arm2 = arm.add(Part(f"{side}_wing_arm2", (s * half, 0, 0), (0, 0, 0)))
        arm2.box("hide", X(s, -0.8, half + 0.8), -th / 2 + 0.15, -th / 2 + 0.15, half + 0.8, th - 0.3, th - 0.3, m)
        arm2.box("hide", X(s, -0.9, 1.8), -th / 2 - 0.2, -th / 2 - 0.2, 1.8, th + 0.4, th + 0.4, m)  # joint sleeve
        membrane(arm2, side, s, "arm2_mem", 0, half, 0.4, th / 2, ch_arm, 1, panels=panels, out0=0.1, owner="wing_arm2")
        fore = arm2.add(Part(f"{side}_wing_forearm", (s * (half - 0.5), 0, 0), (0, s * 0.40, s * 0.05)))
        ft = th - 0.8
        fh = f_len / 2
        fore.box("hide", X(s, -1.0, 2.4), -ft / 2 - 0.6, -ft / 2 - 0.6, 2.4, ft + 1.2, ft + 1.2, m)  # elbow knuckle
        fore.box("hide", X(s, 0, fh + 0.8), -ft / 2, -ft / 2, fh + 0.8, ft, ft, m)
        membrane(fore, side, s, "fore_mem", 0, fh, 0.3, ft / 2, ch_arm, 1, panels=panels, out0=0.2, owner="wing_forearm")
        fore2 = fore.add(Part(f"{side}_wing_fore2", (s * fh, 0, 0), (0, 0, 0)))
        fore2.box("hide", X(s, -0.6, fh + 0.4), -ft / 2 + 0.15, -ft / 2 + 0.15, fh + 0.4, ft - 0.3, ft - 0.3, m)
        fore2.box("hide", X(s, -0.8, 1.6), -ft / 2 - 0.2, -ft / 2 - 0.2, 1.6, ft + 0.4, ft + 0.4, m)
        membrane(fore2, side, s, "fore2_mem", 0, fh, 0.3, ft / 2, ch_arm, 1, panels=panels, out0=0.3, owner="wing_fore2")
        hand = fore2.add(Part(f"{side}_wing_hand", (s * (fh - 0.2), 0, 0), (0, s * -0.25, 0)))
        hand.box("hide", X(s, -1.6, 3.2), -1.8, -1.8, 3.2, 3.6, 3.6, m)
        hand.box("hide", X(s, -1.2, 2.4), -2.2, -1.2, 2.4, 0.6, 2.4, m)                # wrist knuckle cap
        thumb = hand.add(Part(f"{side}_thumb", (0, 0.6, -1.6), (0.35, 0, 0)))
        thumb.box("hide", -0.9, -0.9, -3.6, 1.8, 1.8, 3.8, m)
        thumb.box("hide", -1.1, -1.1, -1.2, 2.2, 2.2, 1.4, m)
        thumb.box("claw", -0.6, -0.4, -6.0, 1.2, 1.4, 2.6, m)
        thumb.box("claw", -0.4, 0.4, -6.8, 0.8, 0.9, 1.0, m)                          # hooked tip
        if "webs" in c.get("extras", ()):
            thumb.box("membrane_in", -2.0, 0.2, -5.0, 4.0, 0.05, 3.0, m)
        fan = (-0.10, -0.55, -1.00, -1.45) if len(c["fingers"]) == 4 else (-0.15, -0.75, -1.35)
        for k, (ln, ch) in enumerate(c["fingers"]):
            f = hand.add(Part(f"{side}_finger_{k}", (s * 1.2, 0, 0.3 * k), (0, s * fan[k], s * 0.03 * k)))
            t = 1.7 - k * 0.25
            f.box("bone", X(s, 0, ln), -t / 2, -t / 2, ln, t, t, m)
            for j in (ln * 0.35, ln * 0.68):                                              # finger knuckles
                f.box("bone", X(s, j - 0.5, 1.0), -t / 2 - 0.25, -t / 2 - 0.25, 1.0, t + 0.5, t + 0.5, m)
            last = k == len(c["fingers"]) - 1
            gap = (fan[k] - fan[k + 1]) if not last else 0.45
            reach_next = ln * math.sin(abs(gap)) + 2.0 if not last else ch
            membrane(f, side, s, f"mem_{k}", 0, ln - 1, 0.2, t / 2, ch, 3, max(ch, reach_next), panels=panels,
                     out0=0.5, owner=f"finger_{k}")
            f.box("claw", X(s, ln - 0.2, 1.6), -0.4, -0.4, 1.6, 0.8, 0.8, m)


def hind_legs(hips, c, hip_y, hip_z, hip_x):
    L = c["legs"]
    drake = c["plan"] == "drake"
    for side, s in (("left", 1), ("right", -1)):
        m = side == "right"
        thigh = hips.add(Part(f"{side}_thigh", (s * hip_x, hip_y, hip_z), (-0.55, 0, 0)))
        tw = 5.2 if not drake else 6.0
        thigh.box("hide", -tw / 2, -2.5, -3.6, tw, 9.5 * L, 7.2, m)
        thigh.box("hide", -tw / 2 - 0.5, -3.0, -2.6, tw + 1.0, 5.0 * L, 5.6, m)          # haunch muscle
        thigh.box("plate", -1.2, -2.4, 3.4, 2.4, 6.0 * L, 0.8, m)                         # rear thigh scutes
        shin = thigh.add(Part(f"{side}_shin", (0, 7.6 * L, 0.6), (1.15, 0, 0)))
        shin.box("hide", -1.7, -0.5, -1.9, 3.4, 8.0 * L, 3.8, m)
        shin.box("hide", -2.2, -1.2, -2.4, 4.4, 2.6, 4.8, m)                             # knee
        shin.box("plate", -1.2, 1.0, -2.3, 2.4, 6.0 * L, 0.6, m)                         # shin scutes
        ank = shin.add(Part(f"{side}_ankle", (0, 7.4 * L, 0), (-1.05, 0, 0)))
        ank.box("hide", -1.4, -0.4, -1.5, 2.8, 5.4 * L, 3.0, m)
        ank.box("hide", -1.8, -1.0, -1.9, 3.6, 2.0, 3.8, m)                              # hock
        foot = ank.add(Part(f"{side}_foot", (0, 5.0 * L, 0), (0.45, 0, 0)))
        foot.box("hide", -1.9, -0.6, -2.2, 3.8, 1.8, 3.2, m)
        foot.box("hide", -2.2, -0.9, -1.0, 4.4, 1.4, 2.4, m)
        toes(foot, m, c)


def toes(foot, m, c, big=False):
    dig = "diggers" in c["extras"] or big
    for k, (dx, yr, ln) in enumerate(((0, 0, 4.4), (-1.3, 0.38, 3.6), (1.3, -0.38, 3.6))):
        t = foot.add(Part(f"{foot.name}_toe_{k}", (dx, 0.4, -2.0), (0, yr, 0)))
        t.box("hide", -0.65, -0.6, -ln, 1.3, 1.3, ln, m)
        t.box("hide", -0.85, -0.8, -ln * 0.55, 1.7, 1.5, 1.0, m)                         # toe knuckle
        cl = 3.4 if dig else 2.4
        t.box("claw", -0.5, -0.3, -ln - cl + 0.2, 1.0, 1.3, cl, m)
        t.box("claw", -0.35, 0.6, -ln - cl - 0.4, 0.7, 0.8, 0.9, m)                      # hooked tip
        if "webs" in c.get("extras", ()) and k > 0:
            t.box("membrane_in", -0.1 if dx < 0 else -1.2, 0.0, -ln, 1.3, 0.05, ln, m)


def front_legs(body, c, y, z, x):
    """Drakes: a real pair of front legs under the shoulders (the wings sit on the back)."""
    L = c["legs"]
    for side, s in (("left", 1), ("right", -1)):
        m = side == "right"
        up = body.add(Part(f"{side}_front_leg", (s * x, y, z), (0.25, 0, s * -0.08)))
        up.box("hide", -2.6, -2.0, -2.6, 5.2, 9.0 * L, 5.4, m)
        up.box("hide", -3.1, -3.0, -2.2, 6.2, 5.0, 5.0, m)                               # shoulder muscle
        up.box("plate", -1.4, -1.6, -3.0, 2.8, 6.0 * L, 0.7, m)
        sh = up.add(Part(f"{side}_front_shin", (0, 8.2 * L, 0.2), (-0.5, 0, 0)))
        sh.box("hide", -1.9, -0.5, -2.0, 3.8, 7.5 * L, 4.0, m)
        sh.box("hide", -2.3, -1.2, -2.4, 4.6, 2.6, 4.8, m)                               # elbow
        sh.box("plate", -1.4, 1.2, -2.4, 2.8, 5.5 * L, 0.6, m)
        ft = sh.add(Part(f"{side}_front_foot", (0, 7.0 * L, -0.2), (0.25, 0, 0)))
        ft.box("hide", -2.2, -0.6, -2.4, 4.4, 1.9, 3.6, m)
        ft.box("hide", -2.5, -1.0, -1.2, 5.0, 1.5, 2.6, m)
        toes(ft, m, c, big=True)


def tail(hips, c, z0):
    n, w0 = c["tail"], c["tail_w"]
    seg, z = hips, z0
    for k in range(n):
        f = 1 - k / n
        w, h, d = max(1.6, w0 * f), max(1.5, w0 * 0.9 * f), 9 - (k > 3) * 0.6
        t = seg.add(Part(f"tail{k + 1}", (0, -1.0 if k == 0 else 0, z), (-0.22 if k == 0 else 0.03 * k - 0.02, 0, 0)))
        t.box("hide", -w / 2, -h / 2, 0, w, h, d)
        cuff(t, "hide", w, h, -0.6, 1.8, grow=0.6)                                       # blends into the previous segment
        t.box("belly", -w / 2 + 0.5, h / 2 - 0.4, 0.5, w - 1.0, 0.6, d - 1)
        if w > 3:
            t.box("plate", -w / 2 - 0.4, -0.5, 1.0, 0.8, 1.0, d - 2.0)                    # lateral scale ridge
            t.box("plate", w / 2 - 0.4, -0.5, 1.0, 0.8, 1.0, d - 2.0, True)
        if k < n - 1:
            spine(t, c, f"tail{k + 1}", -h / 2, d / 2, 0.8 - k * 0.12)
        seg, z = t, d - 0.3
    end = seg.add(Part("tail_tip", (0, 0, z), (0, 0, 0)))
    ex = c["extras"]
    if "paddle" in ex:
        end.box("hide", -4.0, -0.6, 0, 8.0, 1.2, 7.0)
        end.box("plate", -4.4, -0.3, 1.0, 8.8, 0.6, 5.0)
        end.box("hide", -0.8, -0.8, -0.4, 1.6, 1.6, 7.6)
    elif "tailfan" in ex:
        for k, yr in enumerate((-0.5, 0.0, 0.5)):
            p = end.add(Part(f"tail_crystal_{k}", (0, 0, 0.5), (0.0, yr, 0)))
            p.box("crystal", -0.7, -0.7, 0, 1.4, 1.4, 6.0 - abs(k - 1) * 1.5)
            p.box("crystal", -0.4, -0.4, 6.0 - abs(k - 1) * 1.5, 0.8, 0.8, 1.6)
    elif c["spines"] == "slabs":
        end.box("plate", -2.2, -1.6, 0, 4.4, 3.2, 5.0)          # a rock club
        end.box("plate", -1.6, -2.2, 1.0, 3.2, 4.4, 3.0)
        end.box("plate", -2.6, -1.0, 1.4, 5.2, 2.0, 2.2)
    elif c["spines"] == "blades":
        end.box("horn", -0.6, -0.6, 0, 1.2, 1.2, 5.0)
        for side, s in (("left", 1), ("right", -1)):
            b = end.add(Part(f"{side}_tail_blade", (s * 0.4, 0, 1.0), (0, s * -0.5, 0)))
            b.box("horn", -0.2 if s > 0 else -3.8, -0.3, 0, 4.0, 0.6, 4.5, side == "right")
    else:
        end.box("hide", -0.8, -0.8, 0, 1.6, 1.6, 4.0)


def build_winged(c):
    if "skull" in c:
        return D.build(c, wings)
    panels = []
    root = Part("root")
    bw, bh, bd = c["body"]
    body = root.add(Part("body", (0, 4.4, 2.0), (0.0, 0, 0)))
    top = -bh / 2 - 1
    body.box("hide", -bw / 2, top, -bd + 6, bw, bh, bd)
    body.box("hide", -bw / 2 + 1.2, top - 0.6, -bd + 7, bw - 2.4, 1.0, bd - 2)            # rounded back
    body.box("hide", -bw / 2 - 0.6, top + 1.5, -bd + 7.5, bw + 1.2, bh - 4.0, bd * 0.45)  # ribcage swell
    body.box("belly", -bw / 2 + 1.5, bh / 2 - 1.2, -bd + 7.5, bw - 3, 2.6, bd - 3)
    body.box("belly", -bw / 2 + 2.2, bh / 2 + 0.6, -bd + 7.0, bw - 4.4, 1.6, bd * 0.4)    # chest keel
    scale_rows(body, c, bw, top - 0.4, -bd + 7.5, 5.0, rows=2 if bw > 11 else 1)
    for k in range(4):
        z = -bd + 8 + k * (bd - 6) / 4
        spine(body, c, f"back{k}", top - 0.6, z, 1.0 - k * 0.05)
    hips = body.add(Part("hips", (0, 0.0, 6.0), (0.10, 0, 0)))
    hw = bw - 2
    hips.box("hide", -hw / 2, -bh / 2 + 0.5, 0, hw, bh - 1.5, 8)
    cuff(hips, "hide", hw, bh - 1.5, -1.2, 2.2, y=0.25 - 0.0, grow=0.6)
    hips.box("belly", -hw / 2 + 1.5, bh / 2 - 1.5, 0.5, hw - 3, 1.5, 7)
    scale_rows(hips, c, hw, -bh / 2 + 0.1, 0.5, 7.5, rows=1)
    spine(hips, c, "hip", -bh / 2 + 0.5, 3.5, 0.9)
    front_z = -bd + 6
    neck_and_head(body, c, front_z, top)
    if c["plan"] == "wyvern":
        wings(body, c, (bw / 2 + 0.5, top + 1.5, front_z + 3.5), panels)
        if "rear_wings" in c:
            rw = c["rear_wings"]
            k = rw["scale"]
            rc = dict(c, plan="drake", arm=(c["arm"][0] * k, c["arm"][1] * k),
                      fingers=tuple((ln * k, ch * 0.75) for ln, ch in c["fingers"]))
            wings(body, rc, (bw / 2 - 1.0, top + 1.0, rw["z"]), None, pre="_rear")
    else:
        wings(body, c, (bw / 2 - 1.5, top + 0.8, front_z + 6.5), panels)
        front_legs(body, c, bh / 2 - 3.0, front_z + 4.0, bw / 2 - 1.8)
    hind_legs(hips, c, bh / 2 - 4.0, 3.5, hw / 2 - 0.2)
    tail(hips, c, 7.5)
    D.saddle(body, bw, top - 0.6, bh / 2 + 1.4, 6 - bd / 2 + 1.0)
    return root, panels


# ------------------------------------------------------------------------------------------- serpent
# Owner feedback 2026-12-20: "make the serpent longer and closer to an actual serpent". The body is now 32
# short links that overlap like real vertebrae instead of 12 long boxes, with a real serpent's profile: a
# narrow neck behind a wider wedge head, the thickest girth about a fifth of the way down, then a long even
# taper to a whip-thin tail that ends in a ribbon fan. WyrmRules.serpentTaper is the same curve in Java
# (keep the two in step); the entity spaces its hitboxes and the renderer scales each link with it.
SERPENT_PREVIEW_COUNT = 32           # WyrmRules.SERPENT_SEGMENT_COUNT
SERPENT_PREVIEW_SPACING = 1.0        # WyrmRules.SERPENT_SEGMENT_SPACING (blocks at size 1, times the taper)
SERPENT_RENDER_SCALE = 1.25          # StormthreadSerpentRenderer.SCALE
SERPENT_TAIL_SCALE = 0.45            # StormthreadSerpentRenderer.TAIL_SCALE (tail tip girth, times size)
SERPENT_HEAD_SCALE = 1.3             # StormthreadSerpentRenderer.HEAD_SCALE (head drawn larger than the neck)


def serpent_taper(i, n):
    """Girth of link i of n (1.0 = thickest). Mirrors WyrmRules.serpentTaper."""
    t = i / max(1, n - 1)
    if t < 0.2:
        u = t / 0.2
        return 0.6 + 0.4 * u * u * (3 - 2 * u)
    u = (t - 0.2) / 0.8
    return 1.0 - 0.8 * u ** 1.25


def serpent_spacing(i, n):
    """Distance from link i to the one ahead (head for i = 0), in blocks at size 1."""
    a = serpent_taper(i - 1, n) if i > 0 else 0.9
    return SERPENT_PREVIEW_SPACING * (a + serpent_taper(i, n)) / 2


def ribbon(p, s, at, rot, w, l, n=3, curl=0.3, ray=True):
    """A mane ribbon of overlapping, thinning lengths, each bending from the one before. Runs back along +z."""
    q, pv, r = p, at, rot
    for i in range(n):
        q = A.kid(q, pv, r)
        ww, ll = w * (1 - 0.24 * i), l / n
        q.box("ribbon", -0.12, -ww / 2, 0, 0.24, ww, ll + 0.4)
        if ray:
            q.box("horn" if i == 0 else "whisker", -0.22, -0.22, 0, 0.44, 0.44, ll)
        pv, r = (0, 0, ll), (0.12 * (-1) ** i, s * curl * (-1) ** i, 0)
    q.box("ribbon", -0.1, -w * 0.12, l / n, 0.2, w * 0.24, l / n * 0.6)


def build_serpent_head():
    """A long wedge head, clearly wider than the neck behind it: broad jaw hinge and cheeks, a flat crown
    with brow ridges over the eyes, a tapering snout with nostrils, antler horns, whiskers and a ribbon mane."""
    root = Part("root")
    head = root.add(Part("head", (0, 16, 0), (0, 0, 0)))
    for w, y, h, z, d in ((11.2, -3.2, 5.6, -7.4, 7.8), (9.6, -4.4, 7.4, -7.8, 8.4), (7.6, -4.9, 1.2, -7.4, 7.2),   # skull and cheek swell
                          (8.6, -3.7, 5.8, -12.4, 5.4), (6.6, -4.1, 5.4, -12.2, 5.0),                                # narrowing
                          (6.8, -3.0, 4.6, -16.4, 4.6), (5.0, -3.4, 5.0, -16.6, 4.8), (5.8, -2.4, 3.9, -19.2, 3.4), (4.2, -2.9, 4.2, -19.6, 3.6),   # snout
                          (9.2, -4.0, 7.4, -0.4, 3.4), (7.0, -4.8, 9.0, -0.2, 3.2)):                                 # nape that tucks under the neck link
        head.box("hide", -w / 2, y, z, w, h, d)
    for k in range(6):                                                    # plates down the snout, rising to the crown
        q = A.kid(head, (0, -3.2 - 0.26 * k, -18.8 + k * 2.3), (-0.14, 0, 0))
        q.box("plate", -1.5 - 0.06 * k, -0.5, 0, 3.0 + 0.12 * k, 0.9, 2.7)
        q.box("plate", -0.5, -0.95, 0.6, 1.0, 0.7, 1.9)
    for r in range(3):                                                    # crown scales in rows
        for c in range(3):
            A.kid(head, ((c - 1) * 2.5, -5.0 + 0.3 * abs(c - 1), -6.2 + r * 2.2), (-0.16, 0, (c - 1) * 0.16)).box("scale" if (r + c) % 2 else "plate", -1.2, -0.4, 0, 2.4, 0.8, 2.6)
    head.box("tongue", -2.7, 0.9, -18.4, 5.4, 0.8, 12)                      # palate
    for side, s in (("left", 1), ("right", -1)):
        A.eye(head, s, (3.9, -3.0, -11.6), 2.5, 1.5, ("skin_dark", "eye"), yaw=0.55, tilt=0.26, brow="plate", deep=1.0)
        A.horn(head, s, "horn", (4.2, -4.8, -9.8), (-1.0, 0.1, 0.35), ((1.8, 0.9, 0, 0), (1.5, 0.6, -0.3, 0.1)))         # brow spur
        nb = A.kid(head, (s * 1.7, -2.6, -19.2), (0.16, s * -0.26, 0))         # flared nostrils
        nb.box("plate", -0.95, -0.8, -0.7, 1.9, 1.4, 2.2)
        nb.box("skin_dark", -0.5, -0.5, -0.85, 1.0, 0.7, 0.5)
        lip = A.kid(head, (s * 3.2, 0.9, -12.4), (0, s * 0.11, 0))              # curling lip and the teeth under it
        lip.box("plate", -0.45, -0.5, -6.8, 0.9, 1.0, 11.6)
        for k in range(8):
            z = -18.8 + k * 1.7
            A.fang(head, "tooth", (s * (2.4 + 0.12 * k), 1.2, z), (2.2, 1.2, 2.6, 1.3, 1.9, 1.1, 1.5, 1.0)[k], 0.72, (0.1, 0, s * -0.12))
        for r in range(3):                                                # cheek scales, then fin-like cheek barbs
            for c in range(2):
                q = A.kid(head, (s * (5.4 - 0.3 * r), -2.6 + r * 1.9, -6.0 + c * 2.6 + r * 0.5), (0.1, s * 0.08, 0))
                A.sb(q, "scale" if (r + c) % 2 else "hide", s, -0.3, 0, 0, 0.8, 2.0, 2.9)
            b = A.kid(head, (s * 5.0, -1.4 + r * 2.0, -1.2), (0.25 - 0.3 * r, s * 0.75, 0))
            b.box("horn", -0.35, -0.35, 0, 0.7, 0.7, 4.6 - 0.5 * r)
            b.box("whisker", -0.2, -0.2, 4.2 - 0.5 * r, 0.4, 0.4, 1.8)
            b.box("ribbon", -0.12, 0, 0.4, 0.24, 1.8, 4.0 - 0.5 * r)
        A.sb(head, "arc", s, 4.2, -0.6, -7.6, 1.5, 0.7, 6.6)                    # the light line starts on the cheek
        h1 = head.add(Part(f"{side}_horn", (s * 2.6, -4.6, -4.0), (0.55, s * 0.28, 0)))     # branching antlers
        A.blob(h1, "plate", 0, 0, 0.2, 1.4)
        for a, c in ((1, 0.7), (0.7, 1)):
            h1.box("horn", -0.95 * a, -0.95 * c, 0, 1.9 * a, 1.9 * c, 6.5)
        for z in (1.6, 3.0, 4.4):
            h1.box("whisker", -1.05, -1.05, z, 2.1, 2.1, 0.4)
        q = A.kid(h1, (0, -0.4, 3.4), (0.75, s * 0.35, 0))
        q.box("horn", -0.5, -0.5, 0, 1.0, 1.0, 3.0)
        A.kid(q, (0, 0, 2.8), (0.3, 0, 0)).box("whisker", -0.3, -0.3, 0, 0.6, 0.6, 2.0)
        h2 = h1.add(Part(f"{side}_horn2", (0, 0, 6.1), (-0.35, s * 0.1, 0)))
        h2.box("horn", -0.7, -0.7, 0, 1.4, 1.4, 4.5)
        e = A.kid(h2, (0, 0, 4.2), (0.25, s * 0.15, 0))
        e.box("horn", -0.5, -0.5, 0, 1.0, 1.0, 2.6)
        e.box("whisker", -0.28, -0.28, 2.4, 0.56, 0.56, 1.8)
        tn = h2.add(Part(f"{side}_horn_tine", (0, 0, 1.5), (0.9, 0, 0)))
        tn.box("horn", -0.45, -0.45, 0, 0.9, 0.9, 2.8)
        tn.box("whisker", -0.26, -0.26, 2.6, 0.52, 0.52, 1.6)
        A.kid(h2, (s * 0.4, 0, 2.6), (0.1, s * 0.85, 0)).box("horn", -0.38, -0.38, 0, 0.76, 0.76, 2.6)
        w = head.add(Part(f"{side}_whisker", (s * 2.8, -0.4, -18.0), (0.2, s * 0.9, 0)))     # long feelers, thicker at the root
        w.box("plate", -0.6, -0.6, -0.4, 1.2, 1.2, 1.2)
        w.box("whisker", -0.42, -0.42, 0, 0.84, 0.84, 3.6)
        w.box("whisker", -0.34, -0.34, 3.2, 0.68, 0.68, 3.8)
        w2 = w.add(Part(f"{side}_whisker2", (0, 0, 6.8), (0.35, s * 0.2, 0)))
        w2.box("whisker", -0.29, -0.29, 0, 0.58, 0.58, 7.0)
        w3 = w2.add(Part(f"{side}_whisker3", (0, 0, 6.8), (0.35, s * 0.2, 0)))
        w3.box("whisker", -0.22, -0.22, 0, 0.44, 0.44, 4.4)
        w3.box("arc", -0.3, -0.3, 4.2, 0.6, 0.6, 1.8)                            # each ends in a spark
        mane = head.add(Part(f"{side}_mane", (s * 4.0, -1.5, -2.0), (0.2, s * 0.35, s * -0.2)))
        for k in range(6):                                                    # a mane of ribbons fanning from crown to jaw
            ribbon(mane, s, (s * (0.4 - 0.5 * abs(k - 3) * 0.3), -3.6 + k * 1.6, 0.2 * k), (0.42 - 0.17 * k, s * (0.28 - 0.05 * (k % 2)), 0), 1.9 - 0.1 * abs(k - 2), 10.5 - 0.9 * abs(k - 2), 3, 0.22)
    for k in range(3):                                                    # and a crest of them down the nape
        ribbon(head, (-1) ** k, ((k - 1) * 1.8, -4.8, -1.0), (0.5 - 0.12 * abs(k - 1), (k - 1) * 0.2, (k - 1) * 0.3), 2.2, 9.0, 3, 0.18)
    jaw = head.add(Part("jaw", (0, 2.6, -5.5), (0.08, 0, 0)))
    for w, z, d, h in ((8.8, -6.3, 6.8, 2.2), (6.8, -10.0, 4.4, 2.1), (5.4, -13.6, 4.2, 1.9), (4.2, -14.4, 1.4, 1.5)):
        jaw.box("hide", -w / 2, 0, z, w, h, d)
    jaw.box("tongue", -2.2, -0.25, -13.0, 4.4, 0.5, 12)
    tg = A.kid(jaw, (0, -0.4, -4.0), (-0.05, 0, 0))
    tg.box("tongue", -1.1, -0.35, -5.4, 2.2, 0.7, 5.6)
    for s in (1, -1):
        A.kid(tg, (s * 0.45, 0, -5.2), (0.1, s * -0.12, 0)).box("tongue", -0.35, -0.25, -3.4, 0.7, 0.5, 3.6)
        for k in range(7):
            A.fang(jaw, "tooth", (s * (1.9 + 0.18 * k), 0.2, -13.6 + k * 1.6), (2.0, 1.1, 1.7, 1.0, 1.4, 0.9, 1.1)[k], 0.65, (0.1, 0, s * 0.1), up=True)
        for k in range(3):                                                # barbs along the jaw line
            q = A.kid(jaw, (s * (3.0 + 0.6 * k), 1.6, -9.0 + k * 3.0), (0.5, s * 0.5, 0))
            q.box("horn", -0.3, -0.3, 0, 0.6, 0.6, 2.8)
    for k in range(6):                                                    # throat scutes
        A.kid(jaw, (0, 1.9, -13.0 + k * 2.2), (0.12, 0, 0)).box("belly", -1.9 - 0.3 * k, -0.2, 0, 3.8 + 0.6 * k, 0.9, 2.4)
    beard = jaw.add(Part("beard", (0, 2.0, -11.5), (0.3, 0, 0)))
    for k in range(7):
        A.lock(beard, "whisker", ((k - 3) * 0.55, 0, 0.35 * abs(k - 3)), (0.12 * (k % 3), 0, (3 - k) * -0.05), 0.75, 6.4 - 0.8 * abs(k - 3), 0.6)
    return root


def build_serpent_segment():
    """One short body link (a vertebra's worth), round in section from three crossed boxes, shingled back
    scales, belly scutes, flank scale rows, the glowing arc lines and a short dorsal fin. A collar at the front
    tucks under the link ahead, so 32 overlapping links read as one smooth body. Holds a second root part,
    "tail", the ribbon-fanned tail tip the renderer draws once after the last link (and hides on the others)."""
    root = Part("root")
    seg = root.add(Part("segment", (0, 16, 0), (0, 0, 0)))
    seg.box("hide", -5.3, -2.6, -7.0, 10.6, 5.2, 14)         # wide core
    seg.box("hide", -2.6, -5.3, -6.9, 5.2, 10.6, 13.8)       # tall core
    seg.box("hide", -4.1, -4.1, -6.8, 8.2, 8.2, 13.6)        # diagonal fill: octagon-ish section
    seg.box("bone", -4.2, -4.2, -9.0, 8.4, 8.4, 2.5)       # collar tucked under the link ahead
    for k in range(4):                                     # belly scutes: overlapping bands turning up at the sides
        q = A.kid(seg, (0, 5.2, -6.9 + k * 3.4), (0.10, 0, 0))
        q.box("belly", -3.3, -0.3, 0, 6.6, 1.0, 3.9)
        for s in (1, -1):
            A.kid(q, (s * 3.2, 0, 0), (0, 0, s * -0.7)).box("belly", -0.9, -0.4, 0.2, 2.2, 0.9, 3.5)
    for k in range(4):                                     # ringed rows of shingled scales, each lifting at its rear edge
        for c in range(7):
            a = (c - 3) * 0.46 + (0.23 if k % 2 else 0)
            if abs(a) > 1.45:
                continue
            q = A.kid(seg, (math.sin(a) * 5.3, -math.cos(a) * 5.3, -6.8 + k * 3.4), (0, 0, a))
            q = A.kid(q, rot=(-0.13, 0, 0))
            big = abs(a) < 0.35
            q.box("plate" if big else ("scale" if (c + k) % 2 else "hide"), -1.25, -0.6, 0, 2.5, 1.0, 4.0)
            q.box("plate" if big else "scale", -0.35, -0.95, 0.8, 0.7, 0.6, 2.9)
    for side, s in (("left", 1), ("right", -1)):
        A.sb(seg, "arc", s, 5.1, -0.5, -6.6, 0.8, 0.9, 13.2)   # lateral glow line in a channel of raised scales
        for k in range(4):
            for y, rz in ((-1.7, 0.25), (0.9, -0.25)):
                q = A.kid(seg, (s * 5.4, y, -6.6 + k * 3.4), (0, s * 0.10, s * rz))
                A.sb(q, "scale" if k % 2 else "hide", s, -0.4, 0, 0, 0.9, 1.1, 3.8)
            A.kid(seg, (s * 4.8, 2.4, -6.4 + k * 3.4), (0, s * 0.10, s * -0.5)).box("scale", -0.4, 0, 0, 0.8, 1.7, 3.6)
        A.kid(seg, (s * 5.6, 0.0, 0.4), (0, s * 0.5, 0)).box("arc", -0.25, -0.25, 0, 0.5, 0.5, 2.6)            # a spark thorn
    fin = seg.add(Part("fin", (0, -6.0, -5.5), (-0.2, 0, 0)))    # dorsal fin: rays with skin between, highest in the middle
    for k in range(5):
        z, h = 0.2 + k * 2.4, (3.0, 4.4, 5.0, 4.0, 2.6)[k]
        q = A.kid(fin, (0, 0.6, z), (-0.35, 0, 0))
        q.box("horn", -0.32, -h * 0.55, -0.32, 0.64, h * 0.6, 0.64)
        q.box("whisker", -0.2, -h - 0.4, -0.2, 0.4, h * 0.5, 0.4)
        if k < 4:
            q.box("ribbon", -0.12, -h * 0.85, 0.2, 0.24, h * 0.85, 2.5)
    fin.box("arc", -0.35, -0.5, 0.2, 0.7, 0.7, 10.6)
    for side, s in (("left", 1), ("right", -1)):         # flowing ribbon tufts (every third link)
        rib = seg.add(Part(f"{side}_ribbon", (s * 5.4, -0.5, -3), (0, s * 0.5, s * -0.25)))
        rib.box("plate", -0.7, -0.9, -0.8, 1.4, 1.8, 1.6)
        for k in range(3):
            ribbon(rib, s, (0, (k - 1) * 0.8, 0), (0.24 * (1 - k), s * 0.12 * (k % 2), 0), 1.7, 12.5 - 2.4 * abs(k - 1), 3, 0.2)

    # tail tip: drawn at TAIL_SCALE (StormthreadSerpentRenderer), so its front matches the last, thinnest link;
    # a whip that narrows to a point inside a tall ribbon fan
    tail = root.add(Part("tail", (0, 16, 0), (0, 0, 0)))
    for w, z, d in ((4.6, -8.0, 4.4), (4.1, -4.0, 4.4), (3.6, 0.0, 4.0), (3.1, 3.6, 3.8), (2.6, 7.0, 3.6), (2.1, 10.2, 3.4), (1.6, 13.2, 3.4), (1.2, 16.2, 3.4), (0.8, 19.2, 4.4)):
        for a, c in ((1, 0.64), (0.64, 1), (0.84, 0.84)):
            tail.box("hide", -w * a / 2, -w * c / 2, z, w * a, w * c, d)
        q = A.kid(tail, (0, -w * 0.48, z + 0.2), (-0.12, 0, 0))
        q.box("plate", -w * 0.28, -0.35, 0, w * 0.56, 0.7, d * 0.95)
        q.box("arc", -0.2, -0.6, 0.3, 0.4, 0.4, d * 0.8)
        A.kid(tail, (0, w * 0.46, z), (0.1, 0, 0)).box("belly", -w * 0.34, -0.2, 0, w * 0.68, 0.6, d * 0.95)
        for s in (1, -1):
            A.kid(tail, (s * w * 0.46, -0.3 * w, z + 0.2), (0, s * 0.1, 0)).box("scale", -0.25, 0, 0, 0.5, w * 0.5, d * 0.9)
    for v, sy in (("upper", -1), ("lower", 1)):
        fan = tail.add(Part(f"tail_fan_{v}", (0, sy * 0.5, 9.0), (sy * -0.5, 0, 0)))
        for k in range(6):                                 # fan rays sweeping back, skin between, light in the tips
            ln = (9.0, 11.5, 12.5, 11.5, 9.0, 6.0)[k]
            q = A.kid(fan, (0, 0, 0.6 + k * 2.5), (sy * (0.95 - 0.12 * k), 0, 0))
            q.box("horn", -0.3, -0.3, 0, 0.6, 0.6, ln * 0.6)
            q.box("whisker", -0.2, -0.2, ln * 0.55, 0.4, 0.4, ln * 0.42)
            q.box("arc", -0.25, -0.25, ln * 0.94, 0.5, 0.5, 1.2)
            q.box("ribbon", -0.12, -2.6 if sy > 0 else 0, 0.6, 0.24, 2.6, ln * 0.84)
    side = tail.add(Part("tail_fan_side", (0, 0, 14.0), (0, 0, 0)))
    for nm, s in (("left", 1), ("right", -1)):
        rib = side.add(Part(f"tail_{nm}_ribbon", (s * 0.6, 0, 0), (0, s * 0.5, 0)))
        for k in range(3):
            ribbon(rib, s, (0, (k - 1) * 0.6, 0), (0.22 * (1 - k), s * 0.15 * (k % 2), 0), 1.8, 15.0 - 2.5 * abs(k - 1), 4, 0.2)
    return root


# ------------------------------------------------------------------------------------------- texture
def _hash(ix, iy, iz):
    h = (ix * 374761393 + iy * 668265263 + iz * 2147483647) & 0xFFFFFFFF
    h = ((h ^ (h >> 13)) * 1274126177) & 0xFFFFFFFF
    return ((h ^ (h >> 16)) & 0xFFFF) / 65535.0


def vnoise(x, y, z):
    """Smooth 3D value noise in [0, 1]."""
    ix, iy, iz = math.floor(x), math.floor(y), math.floor(z)
    fx, fy, fz = x - ix, y - iy, z - iz
    fx, fy, fz = fx * fx * (3 - 2 * fx), fy * fy * (3 - 2 * fy), fz * fz * (3 - 2 * fz)
    def L(a, b, t):
        return a + (b - a) * t
    c = [[[_hash(ix + i, iy + j, iz + k) for k in (0, 1)] for j in (0, 1)] for i in (0, 1)]
    return L(L(L(c[0][0][0], c[0][0][1], fz), L(c[0][1][0], c[0][1][1], fz), fy),
             L(L(c[1][0][0], c[1][0][1], fz), L(c[1][1][0], c[1][1][1], fz), fy), fx)


def fbm(p, f=0.18, seed=0):
    x, y, z = p[0] * f + seed * 17.3, p[1] * f + seed * 3.1, p[2] * f
    return 0.65 * vnoise(x, y, z) + 0.35 * vnoise(x * 2.3 + 5, y * 2.3, z * 2.3 + 9)


FACE_GEOM = None   # filled lazily: face name -> (origin, du, dv, normal) builder


def face_geometry(b):
    x0, y0, z0 = b.x, b.y, b.z
    x1, y1, z1 = x0 + b.w, y0 + b.h, z0 + b.d
    return {
        "top": ((x0, y0, z1), (x1 - x0, 0, 0), (0, 0, z0 - z1), (0, -1, 0)),
        "bottom": ((x0, y1, z1), (x1 - x0, 0, 0), (0, 0, z0 - z1), (0, 1, 0)),
        "west": ((x0, y0, z1), (0, 0, z0 - z1), (0, y1 - y0, 0), (-1, 0, 0)),
        "north": ((x0, y0, z0), (x1 - x0, 0, 0), (0, y1 - y0, 0), (0, 0, -1)),
        "east": ((x1, y0, z0), (0, 0, z1 - z0), (0, y1 - y0, 0), (1, 0, 0)),
        "south": ((x1, y0, z1), (x0 - x1, 0, 0), (0, y1 - y0, 0), (0, 0, 1)),
    }


# Materials that are the same on every kind.
FIXED = {"tooth": ((214, 206, 182), (236, 230, 210), (160, 150, 126)), "lip": ((52, 32, 32), (78, 50, 48), (30, 18, 20)),
         "tongue": ((168, 74, 82), (200, 108, 110), (110, 42, 52)), "slit": ((14, 10, 12), (20, 14, 16), (8, 6, 8)),
         "leather": ((92, 54, 32), (122, 76, 44), (58, 32, 18)), "leather_dark": ((56, 32, 20), (80, 48, 30), (32, 18, 10)),
         "metal": ((150, 146, 138), (196, 192, 182), (92, 88, 84))}


ORCA_DARK = ("left_front_shin", "right_front_shin", "left_front_foot", "right_front_foot", "left_shin", "right_shin",
             "left_ankle", "right_ankle", "left_foot", "right_foot")


def wing_skin(pattern, pal, wp, fy, nz, c, lerp):
    """What each new drake's wing is made of, over the veined skin every wing has. Returns (colour, glow)."""
    span = abs(wp[0])
    if pattern == "mesa":                        # rings of the desert sunset
        k = math.sin(span * 0.30 + 2.0 * nz)
        return (lerp(c, pal["cowl2"][0], 0.6) if k > 0.72 else lerp(c, pal["band"][0], 0.6) if k < -0.45 else c), None
    if pattern == "temple":                      # pale silk with cloud scrolls in gold
        k = math.sin(span * 0.36 + 2.4 * math.sin(wp[2] * 0.34))
        return (lerp(c, pal["plate"][0], 0.75) if abs(k) < 0.13 else c), None
    if pattern == "orca":                        # deep water, pale at the trailing edge, with caught light
        c = lerp(c, pal["belly"][0], max(0.0, fy - 0.62) * 1.3)
        return (lerp(c, pal["sail"][1], 0.5) if abs(fbm(wp, 0.22, 3) - 0.5) < 0.03 else c), None
    if pattern == "crust":                       # charred skin, the holes still smouldering at their rims
        if abs(fbm(wp, 0.12, 8) - 0.5) < 0.014:
            return pal["seam"][0], pal["seam"][2]
    return c, None


def paint(root, pal, pattern, seed, tears=0.0):
    """World-space painter: every texel is coloured from where it sits on the creature in its rest pose, so
    patches, strata and veins run on across parts, the back is darker than the belly (countershading),
    faces get a soft bevel (light top edge, darker lower edge) and joints darken a little (contact shade)."""
    rng = random.Random(seed)
    img = np.zeros((TEX_H, TEX_W, 4), np.uint8)
    glow = np.zeros((TEX_H, TEX_W, 4), np.uint8)
    tr = world_transforms(root, {})
    ys = [point(tr, p.name, (b.x + b.w / 2, b.y, b.z))[1] for p in root.walk() if p.name in tr for b in p.boxes]
    ytop, ybot = min(ys), max(ys)

    def P(mat):
        if mat in pal:
            return pal[mat]
        if mat == "bone":
            return tuple(tuple(int(v * 0.82) for v in col) for col in pal["hide"])
        if mat == "horntip":
            return tuple(tuple(int(v * 0.7) for v in col) for col in pal["horn"])
        if mat == "crystal":
            return pal.get("crystal", pal["horn"])
        if mat == "membrane_in":
            return tuple(tuple(min(255, int(v * 1.08)) for v in col) for col in pal["membrane"])
        if mat == "skin_dark":
            return tuple(tuple(int(v * 0.35) for v in col) for col in pal["hide"])
        if mat in FIXED:
            return FIXED[mat]
        if mat == "hornband":
            return tuple(tuple(int(v * 0.8) for v in col) for col in pal["horn"])
        return pal.get(mat, pal["horn"])

    def lerp(a, b, t):
        t = max(0.0, min(1.0, t))
        return tuple(a[i] + (b[i] - a[i]) * t for i in range(3))

    hide_b, hide_hi, hide_lo = pal["hide"]
    bel_b, bel_hi, bel_lo = pal["belly"]

    for part in root.walk():
        if part.name not in tr:
            continue
        R, t0 = tr[part.name]
        for b in part.boxes:
            base, hi, lo = P(b.mat)
            geo = face_geometry(b)
            regs = face_regions(b)
            for fname, (u0, v0, u1, v1) in regs.items():
                o, du, dv, n = geo[fname]
                o, du, dv = np.array(o, float), np.array(du, float), np.array(dv, float)
                nw = R @ np.array(n, float)
                iu0, iv0 = int(math.floor(u0)), int(math.floor(v0))
                iu1, iv1 = max(iu0 + 1, int(math.ceil(u1))), max(iv0 + 1, int(math.ceil(v1)))
                fw, fh = iu1 - iu0, iv1 - iv0
                for y in range(iv0, iv1):
                    for x in range(iu0, iu1):
                        if not (0 <= x < TEX_W and 0 <= y < TEX_H):
                            continue
                        a = (x + 0.5 - u0) / max(1e-6, (u1 - u0))
                        cc = (y + 0.5 - v0) / max(1e-6, (v1 - v0))
                        if b.mirror:
                            a = 1 - a
                        wp = R @ (o + a * du + cc * dv) + t0
                        fy = (y - iv0) / max(1, fh - 1)
                        edge_top = (y == iv0 and fh > 2)
                        edge_low = (y == iv1 - 1 and fh > 2)
                        edge_side = (x in (iu0, iu1 - 1) and fw > 2)
                        down = -nw[1]          # +1 faces up (y is down), -1 faces down
                        hgt = (wp[1] - ytop) / max(1.0, ybot - ytop)
                        nz = fbm(wp, 0.16, seed)
                        c = base
                        gl = None
                        smooth = False
                        if b.mat in ("hide", "bone"):
                            # countershading: dorsal colour on top, belly tone on undersides and low flanks
                            dors = lerp(hide_lo, hide_b, 0.55)
                            c = lerp(dors, hide_b, 0.5 + 0.5 * (1 - max(0.0, down)))
                            if down < -0.5:
                                c = lerp(bel_b, bel_lo, 0.3)
                            elif abs(down) < 0.5:
                                c = lerp(c, bel_b, max(0.0, (fy - 0.55) / 0.45) * 0.75)
                            # pattern families, all in world space so they continue across parts
                            if pattern == "strata":
                                band = (wp[1] + (nz - 0.5) * 3.0) / 3.6
                                frac = band - math.floor(band)
                                k = int(math.floor(band)) % 4
                                c = lerp(c, (hide_hi, hide_b, pal["plate"][0], hide_lo)[k], 0.55)
                                if frac < 0.14:
                                    c = lerp(c, hide_lo, 0.55)               # the crack between layers
                                elif frac < 0.3:
                                    c = lerp(c, hide_hi, 0.25)               # lit lip of the layer above
                            elif pattern == "mottle":
                                if nz > 0.6:
                                    c = lerp(c, hide_lo, (nz - 0.6) * 2.6)
                                elif nz < 0.32:
                                    c = lerp(c, pal["plate"][1], (0.32 - nz) * 2.2)
                            elif pattern == "frost":
                                c = lerp(c, hide_hi, max(0.0, nz - 0.45) * 1.4)
                                if fbm(wp, 0.6, seed + 3) > 0.74:
                                    c = lerp(c, (240, 250, 255), 0.6)        # frost sparkle
                            elif pattern == "cinder":
                                c = lerp(c, hide_lo, 0.35 + max(0.0, nz - 0.5))      # soot-black base
                                v = abs(fbm(wp, 0.085, seed) - 0.5)
                                if v < 0.011 and down > -0.6:
                                    c = P("seam")[0]
                                    gl = P("seam")[0]
                                elif v < 0.034 and down > -0.6:
                                    k_ = (0.034 - v) / 0.024
                                    c = lerp(c, P("seam")[2], k_ * 0.55)
                                    gl = tuple(int(q * k_ * 0.25) for q in P("seam")[2])
                            elif pattern == "mesa":
                                # bands of the painted mesas along the body, breaking up toward the belly
                                band = math.sin(wp[2] * 0.42 + 2.6 * nz + abs(wp[0]) * 0.12)
                                if band > 0.35 + 1.1 * max(0.0, hgt - 0.5) and down > -0.5:
                                    c = lerp(c, pal["band"][0], 0.85 if band > 0.5 + 1.1 * max(0.0, hgt - 0.5) else 0.45)
                                elif band < -0.86:
                                    c = lerp(c, bel_hi, 0.45)
                            elif pattern == "temple":
                                # lacquer: every scale row has a gilded lip that thins out down the flank
                                c = lerp(c, hide_lo, max(0.0, nz - 0.55) * 1.4)
                                if (y - iv0) % 4 == 3 and hgt < 0.62 and (x - iu0) % 4 != 0:
                                    c = lerp(c, pal["plate"][0], 0.60)
                            elif pattern == "orca":
                                # dark above and white below with a clean wandering line, a pale patch on the flank
                                line = 0.60 + 0.10 * math.sin(wp[2] * 0.16) + (nz - 0.5) * 0.16
                                if part.name not in ORCA_DARK and hgt > line and abs(down) < 0.8 or down < -0.8:
                                    c = lerp(bel_b, bel_hi, nz)
                                    smooth = True
                                elif fbm(wp * (1, 1, 0.5), 0.13, seed + 5) > 0.66:
                                    c = lerp(c, pal["sail"][2], 0.55)
                            elif pattern == "crust":
                                # cooled ash, cracked in cells; low on the body the cracks still burn
                                v = abs(fbm(wp, 0.13, seed) - 0.5)
                                c = lerp(c, (196, 190, 184), max(0.0, nz - 0.56) * 1.1 * max(0.0, down + 0.4))
                                if v < 0.008 and hgt > 0.30:
                                    c = P("seam")[0]
                                    gl = P("seam")[0]
                                elif v < 0.035:
                                    c = lerp(c, hide_lo, 0.75)
                                    if hgt > 0.30:
                                        gl = tuple(int(q * 0.18) for q in P("seam")[2])
                            else:
                                c = lerp(c, hide_lo, max(0.0, nz - 0.62) * 1.5)
                            # small overlapping scales: a lit rim and a shadowed lower lip, soft
                            row = y // 2 if pattern != "strata" else -1
                            sx = (x + (row % 2) * 2) % 4
                            if row < 0 or smooth:
                                pass
                            elif y % 2 == 0 and sx in (1, 2):
                                c = lerp(c, hide_hi, 0.22)
                            elif y % 2 == 1 and sx in (0, 3):
                                c = lerp(c, hide_lo, 0.28)
                            if "arc" in pal and down > 0.5 and abs(wp[0]) < 1.0:
                                c = P("arc")[1]
                                gl = P("arc")[1]
                        elif b.mat == "belly":
                            band = (y - iv0) % 3
                            c = (bel_hi, bel_b, lerp(bel_b, bel_lo, 0.8))[band]
                            c = lerp(c, bel_lo, max(0.0, nz - 0.6))
                        elif b.mat == "plate":
                            c = lerp(hi, lo, fy * 0.9)
                            c = lerp(c, lo, max(0.0, nz - 0.55) * 1.2)
                            if (x - iu0) % 3 == 0 and fname in ("top", "south", "north"):
                                c = lerp(c, lo, 0.25)                       # growth lines
                        elif b.mat in ("membrane", "membrane_in"):
                            thin_x = b.w < 0.2
                            if thin_x and fname not in ("west", "east"):
                                continue
                            if not thin_x and fname not in ("top", "bottom"):
                                continue
                            c = lerp(base, lo, fy * 0.7)
                            if (y - iv0) % 4 == 0:
                                c = lerp(c, hi, 0.35)                       # veins along the bone
                            c = lerp(c, lo, max(0.0, nz - 0.55) * 1.4)
                            c = lerp(c, hi, max(0.0, 0.35 - nz))
                            c, gl = wing_skin(pattern, pal, wp, fy, nz, c, lerp)
                            if b.mat == "membrane" and not thin_x:
                                edge = 1.0 + 1.4 * abs(math.sin(math.pi * (x - iu0) / max(4, fw / 2.5))) + rng.uniform(0, 0.8)
                                if (y - iv0) < edge:
                                    continue
                                if (y - iv0) < edge + 1:
                                    c = lerp(c, lo, 0.6)
                                if rng.random() < tears:
                                    continue
                            if "arc" in pal and b.mat == "membrane" and (x + 2 * y) % 11 == 0:
                                gl = P("arc")[1]
                            edge_top = edge_low = edge_side = False
                        elif b.mat in ("horn", "horntip", "claw", "tooth", "whisker"):
                            c = lerp(hi, lo, fy if fname in ("west", "east", "north", "south") else 0.4)
                            if b.mat == "horn" and (x - iu0) % 3 == 0:
                                c = lerp(c, lo, 0.3)
                            c = lerp(c, lo, max(0.0, nz - 0.6))
                        elif b.mat == "crystal":
                            c = lerp(hi, base, ((x + y) % 4) / 4)
                            if (x - y) % 5 == 0:
                                c = (240, 252, 255)
                            gl = tuple(int(v * 0.55) for v in c)
                        elif b.mat == "arc":
                            c = hi
                            gl = hi
                        elif b.mat == "seam":
                            c = lerp(base, hi, max(0.0, min(1.0, (nz - 0.30) * 2.2)))
                            gl = c
                            edge_top = edge_low = edge_side = False
                        elif b.mat == "rock":
                            c = lerp(hi, lo, fy * 0.7 + max(0.0, nz - 0.5))
                            if (x * 7 + y * 13 + iu0) % 11 == 0:
                                c = lerp(c, lo, 0.35)
                        elif b.mat in ("leather", "leather_dark"):
                            c = lerp(base, lo, max(0.0, nz - 0.5))
                            if fw > 4 and fh > 4 and (y in (iv0 + 1, iv1 - 2) or x in (iu0 + 1, iu1 - 2)) and (x + y) % 2 == 0:
                                c = lerp(c, (206, 170, 116), 0.6)            # stitches
                        elif b.mat in ("sail", "cowl", "cowl2"):
                            c = lerp(hi, lo, fy * 0.9)
                            if (x - iu0) % 3 == 0:
                                c = lerp(c, lo, 0.25)
                        elif b.mat == "eye":
                            mid = (iu0 + iu1 - 1) / 2
                            pupil = abs(x - mid) < 0.6 and pattern != "strata" and "ear" not in pal
                            c = lo if pupil else (hi if y == iv0 else base)
                            gl = lo if pupil else hi
                            edge_top = edge_low = edge_side = False
                        else:
                            c = lerp(hi, lo, fy * 0.7)
                        # bevel: a soft light top edge and darker lower/side edges give each box depth
                        if edge_top and down < 0.5:
                            c = lerp(c, hi, 0.25)
                        if edge_low:
                            c = lerp(c, lo, 0.3)
                        if edge_side:
                            c = lerp(c, lo, 0.15)
                        c = tuple(v + rng.uniform(-2, 2) for v in c)
                        img[y, x] = (*[int(max(0, min(255, v))) for v in c], 255)
                        if gl is not None:
                            glow[y, x] = (*[int(max(0, min(255, v))) for v in gl], 255)
    # Thin membranes sample one texture row past their faces; clear it (see wyvern.py).
    for part in root.walk():
        for b in part.boxes:
            if b.mat in ("membrane", "membrane_in") and abs(b.d - round(b.d)) > 1e-6 and b.h < 0.2:
                row = int(math.floor(b.v + b.d))
                u1 = int(math.ceil(b.u + 2 * b.d + 2 * b.w)) + 1
                if 0 <= row < TEX_H:
                    img[row, max(0, int(b.u)):min(TEX_W, u1)] = 0
    return Image.fromarray(img, "RGBA"), Image.fromarray(glow, "RGBA")


# ------------------------------------------------------------------------------------------- fold fit
# fold vector: arm xyz, arm2 xyz, forearm xyz, fore2 xyz, hand xyz, thumb x (left side; right mirrors y, z)
FOLD_PARTS = ("wing_arm", "wing_arm2", "wing_forearm", "wing_fore2", "wing_hand")
NV = 16


def fold_pose(v, nf, fingers, pre=""):
    p = {}
    for base, k in (("left", 1), ("right", -1)):
        side = base + pre
        for i, name in enumerate(FOLD_PARTS):
            x, y, z = v[i * 3:i * 3 + 3]
            p[f"{side}_{name}"] = (x, k * y, k * z)
        p[f"{side}_thumb"] = (v[15], 0.0, 0.0)
        for f in range(nf):
            p[f"{side}_finger_{f}"] = (0.0, k * fingers[f], 0.0)
    return p


def fit_fold(root, c, pre="left"):
    """Fits the folded stance. Wyverns: the thumb claw plants on the ground ahead of the shoulder, and the
    wing-arm rises from the shoulder in one smooth arch (four sub-bones turning by about the same angle each)
    out and over to the wrist. Drakes: the wing folds onto the back with the hand above the hips."""
    rest = world_transforms(root, {})
    sh = point(rest, f"{pre}_wing_arm", (0, 0, 0))
    hip = point(rest, "hips", (0, 0, 0))
    nf = len(c["fingers"])
    wyv = c["plan"] == "wyvern"
    if wyv:
        fingers = [-0.5 + 0.95 * f / max(1, nf - 1) * 0.5 for f in range(nf)]
    else:
        fingers = [0.05 + 0.12 * f for f in range(nf)]   # folded fingers lie nearly together
    joints = tuple(f"{pre}_{j}" for j in FOLD_PARTS)
    fpre = pre[len("left"):]
    rest_pts = [point(rest, j, (0, 0, 0)) for j in joints]

    def cost(v):
        tr = world_transforms(root, fold_pose(v, nf, fingers, fpre))
        pts = [point(tr, j, (0, 0, 0)) for j in joints]
        e = 0.0
        elbow, wrist = pts[2], pts[4]
        tip = point(tr, f"{pre}_finger_0", (c["fingers"][0][0], 0, 0))
        # smooth arch: equal turning between consecutive sub-bones, all bending the same way
        d = [pts[i + 1] - pts[i] for i in range(4)]
        d = [q / max(1e-6, np.linalg.norm(q)) for q in d]
        turns = [math.acos(max(-1.0, min(1.0, float(d[i] @ d[i + 1])))) for i in range(3)]
        mean = sum(turns) / 3
        if wyv:
            # Owner 2026-12-14: the tall horseshoe arch looked unnatural. Walking wing-arms now follow a
            # pterosaur/bat stance: the upper arm goes out and a little up and back to a high elbow just
            # above the shoulder, the forearm comes down and forward to the wrist on the ground ahead, and
            # the folded fingers lie back along the forearm toward the hips. One gentle bend, not a loop.
            e += 25.0 * sum((t_ - mean) ** 2 for t_ in turns)
            e += 6.0 * max(0.0, sum(turns) - math.radians(150)) ** 2
        else:
            e += 40.0 * (sum(x * x for x in v[3:6]) + sum(x * x for x in v[9:12]))   # drakes fold flat: sub-bones straight
            if c.get("tex"):       # the wing opens by easing these angles to zero: a full turn would whirl it round
                e += 25.0 * sum(max(0.0, abs(x) - 2.5) ** 2 for x in v[:15])
        if wyv:
            claw = point(tr, f"{pre}_thumb", (0, 0.6, -6.0))
            reach = c["reach"]
            target = np.array([sh[0] + 6.0, GROUND, sh[2] - 4.0 - 7.0 * reach])
            e += 3.0 * float(np.sum((claw - target) ** 2))
            top = min(p_[1] for p_ in pts)                                  # highest point of the arm
            e += 4.0 * max(0.0, (sh[1] - 4.0) - top) ** 2                   # never towers over the back
            target_el = np.array([sh[0] + 6.0, sh[1] - 2.0, sh[2] + 1.5])   # high elbow, out and a bit back
            e += 2.5 * float(np.sum((elbow - target_el) ** 2))
            e += 2.0 * max(0.0, (sh[0] + 6.0) - wrist[0]) ** 2
            e += 0.6 * max(0.0, (hip[2] + 2.0) - tip[2]) ** 2
            e += 0.6 * max(0.0, tip[1] - (sh[1] + 6.0)) ** 2
            e += 0.6 * max(0.0, (sh[1] - 8.0) - tip[1]) ** 2
            e += 0.4 * max(0.0, sh[0] + 1.0 - tip[0]) ** 2
        else:
            # bat-style fold lying along the flank: upper arm back, forearm forward to a wrist just above
            # the shoulder, fingers swept back over the flank to the hips; nothing standing off the body
            arm_len = float(np.linalg.norm(rest_pts[2] - rest_pts[0]))
            target_e = np.array([sh[0] + 1.5, sh[1] - 2.0, sh[2] + 0.8 * arm_len])
            target_w = np.array([sh[0] + 2.0, sh[1] - 4.0, sh[2] - 1.0])
            e += 2.0 * float(np.sum((elbow - target_e) ** 2))
            e += 2.0 * float(np.sum((wrist - target_w) ** 2))
            e += 0.8 * max(0.0, (hip[2] + 4.0) - tip[2]) ** 2
            e += 0.8 * (tip[1] - (sh[1] - 2.0)) ** 2
            e += 1.0 * max(0.0, abs(tip[0]) - (sh[0] + 2.5)) ** 2
            for k in range(nf):
                ft = point(tr, f"{pre}_finger_{k}", (c["fingers"][k][0], 0, 0))
                e += 0.6 * max(0.0, ft[1] - (sh[1] + 1.0)) ** 2 + 0.6 * max(0.0, (sh[1] - 6.0) - ft[1]) ** 2
        e += 0.05 * sum(x * x for x in v[3:6]) + 0.05 * sum(x * x for x in v[9:12])   # sub-bones bend, not twist wildly
        return e

    rnd = random.Random(11)
    cands = []
    for _ in range(80):
        v = [rnd.uniform(-1.5, 1.5) for _ in range(3)] + [rnd.uniform(-0.8, 0.8) for _ in range(3)] + \
            [rnd.uniform(-1.5, 1.5) for _ in range(3)] + [rnd.uniform(-0.8, 0.8) for _ in range(3)] + \
            [rnd.uniform(-1.5, 1.5) for _ in range(3)] + [rnd.uniform(-0.6, 0.6)]
        cands.append((cost(v), v))
    if wyv:
        for sd in ([1.17, 0.95, -0.27, 0, 0, 0, 0.38, 1.51, 0.23, 0, 0, 0, -1.85, 1.09, 1.55, -0.15],
                   [0.6, 0.5, -0.15, 0.4, 0.3, -0.1, 0.2, 0.75, 0.12, 0.2, 0.7, 0.1, -1.85, 1.09, 1.55, -0.15]):
            cands.append((cost(sd), list(sd)))
    cands.sort(key=lambda q: q[0])

    def descend(v, cc):
        step = 0.3
        while step > 0.004:
            improved = False
            for i in range(NV):
                for dd in (step, -step):
                    w = list(v)
                    w[i] += dd
                    c2 = cost(w)
                    if c2 < cc:
                        v, cc, improved = w, c2, True
            if not improved:
                step *= 0.5
        return cc, v

    best = min((descend(v, c0) for c0, v in cands[:5]), key=lambda q: q[0])
    cc, v = best
    tr = world_transforms(root, fold_pose(v, nf, fingers, fpre))
    pts = [point(tr, j, (0, 0, 0)) for j in joints]
    d = [pts[i + 1] - pts[i] for i in range(4)]
    d = [q / max(1e-6, np.linalg.norm(q)) for q in d]
    turns = [round(math.degrees(math.acos(max(-1.0, min(1.0, float(d[i] @ d[i + 1]))))), 1) for i in range(3)]
    claw = point(tr, f"{pre}_thumb", (0, 0.6, -6.0))
    print("   arch turns (deg)", turns, "claw", np.round(claw, 1), "shoulder", np.round(sh, 1))
    return [round(x, 3) for x in v], [round(f, 3) for f in fingers], cc


def ground_shift(root, c):
    """Moves the body so the feet stand on y = 24 in the rest pose (drakes.py builds the drakes standing)."""
    if "skull" in c:
        return
    tr = world_transforms(root, {})
    feet = [point(tr, "left_foot", (0, 1.2, 0))[1]]
    if c["plan"] == "drake":
        feet.append(point(tr, "left_front_foot", (0, 1.3, 0))[1])
    body = root.children[0]
    if c["plan"] == "drake" and abs(feet[0] - feet[1]) > 0.3:
        diff = feet[0] - feet[1]
        for side in ("left", "right"):
            leg = next(ch for ch in body.children if ch.name == f"{side}_front_leg")
            leg.pivot = (leg.pivot[0], leg.pivot[1] + diff, leg.pivot[2])
    dy = GROUND - feet[0]
    body.pivot = (body.pivot[0], body.pivot[1] + dy, body.pivot[2])


# ------------------------------------------------------------------------------------------- java
HEADER = '''package com.projectzero.client.mob;

import com.projectzero.ProjectZero;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;

import java.util.Map;

/**
 * GENERATED by tools/mobs/wyrms.py: do not edit by hand. Model layers, folded-wing fits and membrane panel
 * lists for the wild wyvern, drake and sky-serpent kinds (DESIGN-DOCUMENT §26d). Animated by {@link WyrmModel}
 * and {@link StormthreadSerpentRenderer}.
 */
public final class WyrmRigs {
    private WyrmRigs() {}

    /** Per-kind rig facts the shared model needs. fold = arm, arm2, forearm, fore2, hand (xyz each), thumb x; left side. */
    public record Rig(String id, ModelLayerLocation layer, float scale, boolean drake, int necks, int tails,
                      int fingers, float[] fold, float[] foldFingers, String[] panels, float[] panelOut,
                      String[] panelOwner, float[] rearFold, float[] rearFoldFingers) {
        /** A second, shorter wing pair folded on the back (left_rear_ / right_rear_ parts), DESIGN §32d. */
        public boolean rearWings() { return rearFold.length > 0; }
    }

'''


def java_file(rigs, layers):
    out = [HEADER]
    for kid, r in rigs.items():
        cname = kid.upper()
        out.append(f'    public static final Rig {cname} = new Rig("{kid}", new ModelLayerLocation(ProjectZero.id("{kid}"), "main"), '
                   f'{r["scale"]}F, {str(r["drake"]).lower()}, {r["necks"]}, {r["tails"]}, {r["fingers"]},\n'
                   f'            new float[]{{{", ".join(f"{x}F" for x in r["fold"])}}},\n'
                   f'            new float[]{{{", ".join(f"{x}F" for x in r["ffold"])}}},\n'
                   f'            new String[]{{{", ".join(chr(34) + p + chr(34) for p, _, _ in r["panels"])}}},\n'
                   f'            new float[]{{{", ".join(f"{o}F" for _, o, _ in r["panels"])}}},\n'
                   f'            new String[]{{{", ".join(chr(34) + w + chr(34) for _, _, w in r["panels"])}}},\n'
                   f'            new float[]{{{", ".join(f"{x}F" for x in r.get("rfold", []))}}},\n'
                   f'            new float[]{{{", ".join(f"{x}F" for x in r.get("rffold", []))}}});\n')
    out.append("    public static final Map<String, Rig> BY_ID = Map.ofEntries(" + ", ".join(
        f'Map.entry("{k}", {k.upper()})' for k in rigs) + ");\n\n")
    out.append('    public static final ModelLayerLocation SERPENT_HEAD = new ModelLayerLocation(ProjectZero.id("stormthread_serpent"), "head");\n')
    out.append('    public static final ModelLayerLocation SERPENT_SEGMENT = new ModelLayerLocation(ProjectZero.id("stormthread_serpent"), "segment");\n\n')
    for name, body in layers.items():
        out.append(f"    public static LayerDefinition {name}() {{\n{body}\n    }}\n\n")
    out.append("}\n")
    return "".join(out)


def method_name(kid):
    return "create" + "".join(w.capitalize() for w in kid.split("_"))


def cached_fold(root, c):
    """The fit takes a minute; for trying out looks (--only) it is kept in the temp folder until the joints change."""
    if "--only" not in sys.argv:
        return fit_fold(root, c)
    import hashlib
    import json
    import tempfile
    joints = [(p.name, p.pivot, p.rot) for p in root.walk() if "wing" in p.name or p.name in ("body", "hips") or "finger" in p.name or "thumb" in p.name]
    f = Path(tempfile.gettempdir()) / ("wyrm_fold_" + hashlib.sha1(repr((joints, c["arm"], c["fingers"], 4)).encode()).hexdigest() + ".json")
    if not f.exists():
        f.write_text(json.dumps(fit_fold(root, c)))
    return tuple(json.loads(f.read_text()))


def make(job):
    """Builds, fits and paints one kind (a process of its own: the fold fit is slow). Returns (id, rig, layer, log)."""
    global TEX_W, TEX_H
    i, kid, prev = job
    c = KINDS[kid]
    TEX_W, TEX_H = c.get("tex", (256, 512))
    log = []
    root, panels = build_winged(c)
    ground_shift(root, c)
    log.append(f"{kid} uv rows {pack(root, TEX_W, TEX_H)} boxes {sum(len(p.boxes) for p in root.walk())}")
    # Scale so the back stands at about 85% of the hitbox height (WyrmKind sizes).
    top = point(world_transforms(root, {}), "body", (0, -c["body"][1] / 2 - 1, 0))[1]
    scale = round(HITBOX_H[kid] * 16 * 0.85 / (GROUND - top), 3)
    fold, ffold, err = cached_fold(root, c)
    log.append(f"  scale {scale} fold {fold} fingers {ffold} err {err:.2f}")
    tex, glow = paint(root, c["pal"], c["pattern"], 100 + i, c["membrane_tears"])
    tex.save(TEXDIR / f"{kid}.png")
    glow.save(TEXDIR / f"{kid}_glow.png")
    rig = dict(scale=scale, drake=c["plan"] == "drake", necks=c["neck"], tails=c["tail"],
               fingers=len(c["fingers"]), fold=fold, ffold=ffold, panels=panels)
    rear = None
    if "rear_wings" in c:
        k = c["rear_wings"]["scale"]
        rc = dict(c, plan="drake", arm=(c["arm"][0] * k, c["arm"][1] * k),
                  fingers=tuple((ln * k, ch * 0.75) for ln, ch in c["fingers"]))
        rfold, rffold, rerr = fit_fold(root, rc, pre="left_rear")
        log.append(f"  rear fold {rfold} fingers {rffold} err {rerr:.2f}")
        rig.update(rfold=rfold, rffold=rffold)
        rear = (rfold, rffold)
    if prev:
        fp = fold_pose(fold, len(c["fingers"]), ffold)
        sides = ("left", "right")
        if rear:
            fp.update(fold_pose(rear[0], len(c["fingers"]), rear[1], "_rear"))
            sides += ("left_rear", "right_rear")
        for side in sides:
            for pn, _, _ in panels:
                fp[f"{side}_{pn}"] = {"scale": (1, 1, 1 - FOLDED_SHRINK)}
        import sheet
        bare = [p for p in root.walk() if p.name == "body"][0]
        worn = [p for p in bare.children if p.name == "saddle"]
        bare.children = [p for p in bare.children if p.name != "saddle"]
        t, wh = np.asarray(tex), (TEX_W, TEX_H)
        page = Image.new("RGB", (1500, 1000))
        for k, (pose, view) in enumerate(((fp, (38, 16)), (fp, (90, 5)), (fp, (0, 6)), ({}, (30, 32)), (fp, (150, 22)))):
            page.paste(sheet.draw(root, t, wh, view, (750 if k < 2 else 500, 500), pose=pose), ((k * 750, 0) if k < 2 else ((k - 2) * 500, 500)))
        page.save(prev / f"{kid}.png")
        sheet.draw(root, t, wh, (38, 10), (900, 700), pose=fp, focus="head", scale=22).save(prev / f"{kid}_head.png")
        bare.children += worn
    return kid, rig, java_layer(root, TEX_W, TEX_H, name=method_name(kid)), log


def main():
    """--only KIND builds one kind with a preview and leaves the Java alone (for trying things out)."""
    from multiprocessing import Pool
    only = sys.argv[sys.argv.index("--only") + 1].split(",") if "--only" in sys.argv else None
    prev = Path(sys.argv[sys.argv.index("--preview") + 1]) if "--preview" in sys.argv else None
    if prev:
        prev.mkdir(parents=True, exist_ok=True)
    TEXDIR.mkdir(parents=True, exist_ok=True)
    rigs, layers = {}, {}
    with Pool() as pool:
        for kid, rig, layer, log in pool.imap(make, [(i, k, prev) for i, k in enumerate(KINDS) if not only or k in only]):
            print("\n".join(log), flush=True)
            rigs[kid], layers[method_name(kid)] = rig, layer
    if only:
        return
    # serpent
    head, seg = build_serpent_head(), build_serpent_segment()
    hroot = Part("root")
    hroot.children = head.children + seg.children   # one texture for both layers
    print("stormthread uv rows", pack(hroot, 256, 256))
    TW, TH = TEX_W, TEX_H
    globals()["TEX_W"], globals()["TEX_H"] = 256, 256
    tex, glow = paint(hroot, SERPENT["pal"], "frost", 7)
    globals()["TEX_W"], globals()["TEX_H"] = TW, TH
    tex.save(TEXDIR / "stormthread_serpent.png")
    glow.save(TEXDIR / "stormthread_serpent_glow.png")
    layers["createSerpentHead"] = java_layer(head, 256, 256)
    layers["createSerpentSegment"] = java_layer(seg, 256, 256)
    if prev:
        render(head, tex, {}, view=(35, 15), size=(700, 600), scale=12.0, ground=False,
               center=np.array([0, 16, -6], float)).save(prev / "stormthread_head.png")
        render(seg, tex, {}, view=(35, 15), size=(700, 600), scale=12.0, ground=False,
               center=np.array([0, 16, 0], float)).save(prev / "stormthread_segment.png")
    JAVA.write_text(java_file(rigs, layers), encoding="utf-8")
    print("wrote", JAVA)


if __name__ == "__main__":
    main()
