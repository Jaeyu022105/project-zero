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
  Cragback Drake      four legs and short thick wings; slate hide banded with ochre like layered rock,
                      overlapping back slabs, heavy digging claws.
  Cinderhorn Drake    big four-legged drake; soot-black with ember seams that glow, a crown of swept-back
                      horns, a long neck and broad wings.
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
from mobmodel import Part, pack, face_regions, java_layer, render, world_transforms, point  # noqa: E402

ROOT = Path(__file__).resolve().parents[2]
JAVA = ROOT / "src/main/java/com/projectzero/client/mob/WyrmRigs.java"
TEXDIR = ROOT / "src/main/resources/assets/projectzero/textures/entity/wyrm"
TEX_W, TEX_H = 256, 512
GROUND = 24.0
FOLDED_SHRINK = 0.85
HITBOX_H = {"gloomhollow_wyvern": 1.6, "reedmire_wyvern": 1.4, "rimecrest_wyvern": 1.8,
            "cragback_drake": 2.0, "cinderhorn_drake": 2.4, "hailwing_drake": 2.0}   # WyrmKind heights   # WyrmModel shrinks folded membranes by this much (like the Ember Wyvern)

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
    "cragback_drake": dict(
        plan="drake", scale=1.0, body=(15, 12, 22), neck=3, neck_w=7.4, head=(7.5, 6, 7), snout=6.5,
        tail=6, tail_w=8.0, arm=(9, 11), fingers=((15, 7), (13, 8), (10, 7)), reach=0.0,
        legs=1.0, spines="slabs", horns="ram", extras=("diggers",),
        pal=dict(hide=((96, 98, 100), (126, 128, 128), (58, 60, 64)), belly=((176, 140, 84), (200, 166, 106), (128, 98, 56)),
                 plate=((150, 116, 64), (182, 146, 88), (100, 74, 38)), membrane=((112, 92, 66), (140, 118, 88), (70, 56, 40)),
                 horn=((84, 80, 76), (118, 112, 104), (48, 46, 44)), claw=((56, 52, 50), (88, 84, 80), (30, 28, 28)),
                 eye=((250, 200, 60), (255, 236, 150), (60, 30, 0))),
        pattern="strata", membrane_tears=0.0),
    "cinderhorn_drake": dict(
        plan="drake", scale=1.0, body=(16, 13, 24), neck=4, neck_w=7.6, head=(7.6, 6, 8), snout=8.0,
        tail=7, tail_w=8.4, arm=(14, 18), fingers=((26, 9), (24, 10), (20, 10)), reach=0.0,
        legs=1.1, spines="blades", horns="crown", extras=("seams",),
        pal=dict(hide=((40, 32, 32), (64, 50, 48), (20, 16, 16)), belly=((110, 40, 26), (150, 62, 36), (70, 22, 14)),
                 plate=((30, 24, 24), (56, 42, 40), (14, 10, 10)), membrane=((92, 26, 20), (130, 44, 30), (52, 12, 10)),
                 horn=((54, 44, 40), (96, 80, 70), (24, 18, 16)), claw=((30, 26, 26), (70, 60, 56), (12, 10, 10)),
                 eye=((255, 150, 30), (255, 230, 140), (80, 10, 0)), seam=((255, 110, 30), (255, 190, 80), (200, 50, 10))),
        pattern="cinder", membrane_tears=0.02),
    # DESIGN §32d (owner reference set 2026-12-21, a four-winged dragon's flight loop): walks on its long front
    # wing-arms like the wyverns, with a second, shorter pair of wings folded along the back behind them that
    # beats a quarter cycle after the front pair. Ours: frost-grey hide with a pale belly, swept-back crown
    # horns and a blade ridge, gold eyes, deep blue membranes.
    "hailwing_drake": dict(
        plan="wyvern", scale=1.0, body=(10, 9, 18), neck=4, neck_w=5.8, head=(6.2, 4.8, 7), snout=7.0,
        tail=7, tail_w=6.0, arm=(15, 20), fingers=((31, 7), (28, 8), (24, 8), (18, 7)), reach=0.9,
        legs=1.0, spines="blades", horns="crown", extras=("tailfan",),
        rear_wings=dict(scale=0.66, z=0.0),
        pal=dict(hide=((168, 180, 198), (204, 214, 228), (112, 124, 146)), belly=((220, 222, 214), (240, 240, 232), (170, 172, 166)),
                 plate=((116, 132, 162), (148, 164, 192), (76, 90, 120)), membrane=((70, 96, 150), (108, 136, 190), (40, 58, 100)),
                 horn=((226, 226, 216), (248, 248, 240), (160, 160, 150)), claw=((56, 66, 86), (92, 104, 126), (28, 34, 48)),
                 eye=((240, 196, 70), (255, 236, 150), (90, 50, 0))),
        pattern="frost", membrane_tears=0.0),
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
        if "webs" in c["extras"]:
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
        if "webs" in c["extras"] and k > 0:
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
        if mat == "tooth":
            return ((214, 206, 182), (236, 230, 210), (160, 150, 126))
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
                                if v < 0.016 and down > -0.6:
                                    c = P("seam")[0]
                                    gl = P("seam")[0]
                                elif v < 0.04 and down > -0.6:
                                    k_ = (0.04 - v) / 0.024
                                    c = lerp(c, P("seam")[2], k_ * 0.55)
                                    gl = tuple(int(q * k_ * 0.25) for q in P("seam")[2])
                            else:
                                c = lerp(c, hide_lo, max(0.0, nz - 0.62) * 1.5)
                            # small overlapping scales: a lit rim and a shadowed lower lip, soft
                            row = y // 2 if pattern != "strata" else -1
                            sx = (x + (row % 2) * 2) % 4
                            if row < 0:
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
    """Moves the body so the feet stand on y = 24 in the rest pose."""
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
    out.append("    public static final Map<String, Rig> BY_ID = Map.of(" + ", ".join(
        f'"{k}", {k.upper()}' for k in rigs) + ");\n\n")
    out.append('    public static final ModelLayerLocation SERPENT_HEAD = new ModelLayerLocation(ProjectZero.id("stormthread_serpent"), "head");\n')
    out.append('    public static final ModelLayerLocation SERPENT_SEGMENT = new ModelLayerLocation(ProjectZero.id("stormthread_serpent"), "segment");\n\n')
    for name, body in layers.items():
        out.append(f"    public static LayerDefinition {name}() {{\n{body}\n    }}\n\n")
    out.append("}\n")
    return "".join(out)


def method_name(kid):
    return "create" + "".join(w.capitalize() for w in kid.split("_"))


def main():
    only = sys.argv[sys.argv.index("--only") + 1] if "--only" in sys.argv else None
    prev = Path(sys.argv[sys.argv.index("--preview") + 1]) if "--preview" in sys.argv else None
    TEXDIR.mkdir(parents=True, exist_ok=True)
    rigs, layers = {}, {}
    for i, (kid, c) in enumerate(KINDS.items()):
        root, panels = build_winged(c)
        ground_shift(root, c)
        if only and kid != only and JAVA.exists():
            pass
        print(kid, "uv rows", pack(root, TEX_W, TEX_H))
        # Scale so the back stands at about 85% of the hitbox height (WyrmKind sizes).
        top = point(world_transforms(root, {}), "body", (0, -c["body"][1] / 2 - 1, 0))[1]
        c["scale"] = round(HITBOX_H[kid] * 16 * 0.85 / (GROUND - top), 3)
        fold, ffold, err = fit_fold(root, c)
        print("  fold", fold, "fingers", ffold, "err", round(err, 2))
        tex, glow = paint(root, c["pal"], c["pattern"], 100 + i, c["membrane_tears"])
        tex.save(TEXDIR / f"{kid}.png")
        glow.save(TEXDIR / f"{kid}_glow.png")
        rigs[kid] = dict(scale=c["scale"], drake=c["plan"] == "drake", necks=c["neck"], tails=c["tail"],
                         fingers=len(c["fingers"]), fold=fold, ffold=ffold, panels=panels)
        rear = None
        if "rear_wings" in c:
            k = c["rear_wings"]["scale"]
            rc = dict(c, plan="drake", arm=(c["arm"][0] * k, c["arm"][1] * k),
                      fingers=tuple((ln * k, ch * 0.75) for ln, ch in c["fingers"]))
            rfold, rffold, rerr = fit_fold(root, rc, pre="left_rear")
            print("  rear fold", rfold, "fingers", rffold, "err", round(rerr, 2))
            rigs[kid].update(rfold=rfold, rffold=rffold)
            rear = (rfold, rffold)
        layers[method_name(kid)] = java_layer(root, TEX_W, TEX_H)
        if prev and (not only or only == kid):
            prev.mkdir(parents=True, exist_ok=True)
            fp = fold_pose(fold, len(c["fingers"]), ffold)
            sides = ("left", "right")
            if rear:
                fp.update(fold_pose(rear[0], len(c["fingers"]), rear[1], "_rear"))
                sides += ("left_rear", "right_rear")
            for side in sides:
                for pn, _, _ in panels:
                    fp[f"{side}_{pn}"] = {"scale": (1, 1, 1 - FOLDED_SHRINK)}
            sheet = Image.new("RGB", (1200, 1000))
            for k, (pose, view, gnd) in enumerate(((fp, (35, 18), True), (fp, (90, 5), True), (fp, (0, 10), True),
                                                   ({}, (30, 40), False))):
                im = render(root, tex, pose, view=view, size=(600, 500), scale=7.0 if k < 3 else 4.0, ground=gnd,
                            center=np.array([0, 12, 0], float))
                sheet.paste(im, ((k % 2) * 600, (k // 2) * 500))
            sheet.save(prev / f"{kid}.png")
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
