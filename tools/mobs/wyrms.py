"""Wild wyvern, drake and sky-serpent kinds (DESIGN-DOCUMENT §26d): models, textures, fold fits, previews.

Run from the repo root:  python3 tools/mobs/wyrms.py [--preview DIR] [--only KIND]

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
from mobmodel import Part, pack, face_regions, java_layer, render, world_transforms, point  # noqa: E402

ROOT = Path(__file__).resolve().parents[2]
JAVA = ROOT / "src/main/java/com/projectzero/client/mob/WyrmRigs.java"
TEXDIR = ROOT / "src/main/resources/assets/projectzero/textures/entity/wyrm"
TEX_W, TEX_H = 256, 256
GROUND = 24.0
FOLDED_SHRINK = 0.85
HITBOX_H = {"gloomhollow_wyvern": 1.6, "reedmire_wyvern": 1.4, "rimecrest_wyvern": 1.8,
            "cragback_drake": 2.0, "cinderhorn_drake": 2.4}   # WyrmKind heights   # WyrmModel shrinks folded membranes by this much (like the Ember Wyvern)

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
        pattern="scale", membrane_tears=0.0),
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
        pattern="scale", membrane_tears=0.02),
}

SERPENT = dict(
    pal=dict(hide=((222, 226, 220), (246, 248, 244), (170, 178, 176)), belly=((62, 150, 150), (96, 186, 182), (36, 104, 108)),
             plate=((48, 128, 132), (80, 168, 170), (26, 86, 92)), membrane=((70, 170, 172), (130, 214, 210), (40, 120, 126)),
             horn=((210, 196, 150), (240, 228, 186), (150, 136, 96)), claw=((200, 190, 150), (230, 222, 186), (140, 130, 96)),
             eye=((120, 240, 255), (230, 255, 255), (0, 60, 90)), whisker=((236, 230, 200), (255, 252, 230), (180, 170, 140)),
             arc=((90, 230, 255), (200, 250, 255), (40, 160, 220))),
    pattern="scale")


# ------------------------------------------------------------------------------------------- builders
def X(s, x0, w):
    """Box x range for a side (left grows +x, right grows -x)."""
    return x0 if s > 0 else -x0 - w


def membrane(parent, side, s, tag, x0, span, y, z0, chord, nseg, chord_end=None, panels=None, out0=0.0):
    """Hinged membrane panels (inner + trailing edge) like the Ember Wyvern's, so they can billow."""
    m = side == "right"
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
            panels.append((f"{tag}_{i}", round(min(1.0, out0 + (i + 0.5) / nseg * 0.5), 2)))


def neck_and_head(body, c, front_z, top_y):
    n = c["neck"]
    w0 = c["neck_w"]
    parent, pivot = body, (0, top_y + 3.5, front_z + 1.0)
    rest = {3: (-0.55, 0.18, 0.30), 4: (-0.62, 0.12, 0.16, 0.22)}[n]
    for i in range(n):
        w = w0 - i * 0.6
        nk = parent.add(Part(f"neck{i + 1}", pivot, (rest[i], 0, 0)))
        nk.box("hide", -w / 2, -w / 2, -7, w, w, 8)
        nk.box("belly", -w / 2 + 1.1, w / 2 - 0.8, -6.5, w - 2.2, 1.2, 7)
        spine(nk, c, f"neck{i + 1}", -w / 2, -3.5, 0.9 - i * 0.12)
        parent, pivot = nk, (0, 0, -6.5)
    hw, hh, hd = c["head"]
    head = parent.add(Part("head", (0, 0.2, -5.8), (0.30, 0, 0)))
    head.box("hide", -hw / 2, -hh * 0.6, -hd, hw, hh, hd + 0.5)                        # cranium
    head.box("hide", -hw / 2 - 0.3, -hh * 0.6 - 0.8, -hd, hw * 0.36, 1.4, hd * 0.7)     # brow ridges
    head.box("hide", hw / 2 + 0.3 - hw * 0.36, -hh * 0.6 - 0.8, -hd, hw * 0.36, 1.4, hd * 0.7, True)
    sl = c["snout"]
    sw = hw * 0.66
    head.box("hide", -sw / 2, -hh * 0.45, -hd - sl, sw, hh * 0.72, sl)                 # snout
    head.box("hide", -sw / 2 + 0.5, -hh * 0.38, -hd - sl - 2.4, sw - 1.0, hh * 0.55, 2.6)  # snout tip
    head.box("eye", -hw / 2 - 0.25, -hh * 0.45, -hd + 0.6, 0.4, 1.1 if "ears" in c["extras"] else 1.3, 1.8)
    head.box("eye", hw / 2 - 0.15, -hh * 0.45, -hd + 0.6, 0.4, 1.1 if "ears" in c["extras"] else 1.3, 1.8, True)
    tip = -hd - sl - 2.0
    for k in range(4):
        z = tip + 0.4 + k * (sl / 4)
        head.box("tooth", -sw / 2 + 0.2, hh * 0.27, z, 0.6, 1.3 if k % 2 == 0 else 0.9, 0.6)
        head.box("tooth", sw / 2 - 0.8, hh * 0.27, z, 0.6, 1.3 if k % 2 == 0 else 0.9, 0.6, True)
    jaw = head.add(Part("jaw", (0, hh * 0.3, -hd + 0.8), (0.06, 0, 0)))
    jl = sl + hd - 0.6
    jaw.box("hide", -sw / 2 + 0.2, 0, -jl, sw - 0.4, 1.8, jl)
    jaw.box("belly", -sw / 2 + 0.7, 1.6, -jl + 1, sw - 1.4, 0.6, jl - 1)
    for k in range(3):
        z = -jl + 1.0 + k * 2.2
        jaw.box("tooth", -sw / 2 + 0.4, -0.9, z, 0.5, 0.9, 0.5)
        jaw.box("tooth", sw / 2 - 0.9, -0.9, z, 0.5, 0.9, 0.5, True)
    head_features(head, jaw, c, hw, hh, hd, sl)
    return head


def head_features(head, jaw, c, hw, hh, hd, sl):
    horns, ex = c["horns"], c["extras"]
    for side, s in (("left", 1), ("right", -1)):
        m = side == "right"
        if horns == "stubs":
            h = head.add(Part(f"{side}_horn", (s * hw * 0.32, -hh * 0.6, -1.5), (0.7, s * 0.3, 0)))
            h.box("horn", -0.6, -0.6, 0, 1.2, 1.2, 3.0, m)
        elif horns == "ram":
            h1 = head.add(Part(f"{side}_horn", (s * hw * 0.42, -hh * 0.5, -1.0), (0.2, s * 0.9, 0)))
            h1.box("horn", -1.2, -1.2, 0, 2.4, 2.4, 4.5, m)
            h2 = h1.add(Part(f"{side}_horn2", (0, 0, 4.2), (1.3, 0, 0)))
            h2.box("horn", -0.9, -0.9, 0, 1.8, 1.8, 4.0, m)
            h3 = h2.add(Part(f"{side}_horn3", (0, 0, 3.8), (1.2, 0, 0)))
            h3.box("horntip", -0.6, -0.6, 0, 1.2, 1.2, 3.0, m)
        elif horns == "crown":
            for k, (dx, ln, yr) in enumerate(((0.42, 9.0, 0.28), (0.22, 7.5, 0.12), (0.5, 5.5, 0.55))):
                h = head.add(Part(f"{side}_horn_{k}", (s * hw * dx, -hh * 0.6 + k * 0.6, -1.4 - k * 1.2),
                                  (0.42 - k * 0.08, s * yr, 0)))
                h.box("horn", -0.8, -0.8, 0, 1.6, 1.6, ln * 0.6, m)
                h2 = h.add(Part(f"{side}_horn_{k}_tip", (0, 0, ln * 0.58), (-0.18, 0, 0)))
                h2.box("horntip", -0.5, -0.5, 0, 1.0, 1.0, ln * 0.5, m)
        elif horns == "crystal":
            for k in range(3):
                h = head.add(Part(f"{side}_crystal_{k}", (s * (0.8 + k * 0.6), -hh * 0.6, -3.8 + k * 1.6),
                                  (0.55 + k * 0.1, s * (0.1 + k * 0.12), s * -0.25)))
                h.box("crystal", -0.6, -0.6 - k * 0.1, 0, 1.2, 1.2, 4.0 + k * 1.2, m)
        if "ears" in ex:
            ear = head.add(Part(f"{side}_ear", (s * hw * 0.42, -hh * 0.6, -1.6), (0.35, s * 0.25, s * -0.55)))
            ear.box("ear", -0.15, -6.5, -1.6, 0.3, 6.5, 4.4, m)
            ear.box("hide", -0.4, -6.8, -1.8, 0.8, 6.8, 0.8, m)
        if "frills" in ex:
            fr = head.add(Part(f"{side}_frill", (s * hw * 0.5, hh * 0.1, -1.2), (0.2, s * 0.55, s * -0.3)))
            fr.box("frill", X(s, 0, 0.3) if False else -0.15, -2.6, -0.5, 0.3, 5.2, 5.0, m)
            for k in range(3):
                fr.box("horn", -0.25, -2.8 + k * 2.4, -0.3, 0.5, 0.5, 5.4, m)
    if "noseleaf" in ex:
        nl = head.add(Part("noseleaf", (0, -hh * 0.45, -hd - c["snout"] - 1.6), (-0.3, 0, 0)))
        nl.box("ear", -1.4, -3.0, -0.2, 2.8, 3.0, 0.3)
    if horns == "crystal":
        cr = head.add(Part("crest", (0, -hh * 0.6, -4.0), (0.45, 0, 0)))
        for k in range(4):
            cr.box("crystal", -0.4, -1.6 - k * 0.6, k * 1.6, 0.8, 1.6 + k * 0.6, 1.2)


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
    elif kind == "slabs":
        p.rot = (-0.25, 0, 0)
        p.box("plate", -2.6 * size, -1.6, -2.0, 5.2 * size, 1.6, 4.4)
    elif kind == "blades":
        p.box("plate", -0.45, -4.6 * size, -1.4, 0.9, 4.6 * size, 2.6)


def wings(body, c, shoulder, panels):
    """Wing-arms: shoulder, forearm, hand (thumb claw) and fingers carrying the membranes."""
    a_len, f_len = c["arm"]
    drake = c["plan"] == "drake"
    for side, s in (("left", 1), ("right", -1)):
        m = side == "right"
        sx, sy, sz = shoulder
        th = 3.6 if not drake else 3.0
        arm = body.add(Part(f"{side}_wing_arm", (s * sx, sy, sz), (0.0, s * -0.10, s * -0.30)))
        arm.box("hide", X(s, 0, a_len), -th / 2, -th / 2, a_len, th, th, m)
        membrane(arm, side, s, "arm_mem", 0, a_len, 0.4, th / 2, 14 if not drake else 10, 2, panels=panels)
        fore = arm.add(Part(f"{side}_wing_forearm", (s * (a_len - 0.5), 0, 0), (0, s * 0.40, s * 0.05)))
        fore.box("hide", X(s, 0, f_len), -th / 2 + 0.4, -th / 2 + 0.4, f_len, th - 0.8, th - 0.8, m)
        membrane(fore, side, s, "fore_mem", 0, f_len, 0.3, th / 2 - 0.4, 14 if not drake else 10, 2, panels=panels, out0=0.2)
        hand = fore.add(Part(f"{side}_wing_hand", (s * (f_len - 0.2), 0, 0), (0, s * -0.25, 0)))
        hand.box("hide", X(s, -1.6, 3.2), -1.8, -1.8, 3.2, 3.6, 3.6, m)
        thumb = hand.add(Part(f"{side}_thumb", (0, 0.6, -1.6), (0.35, 0, 0)))
        thumb.box("hide", -0.9, -0.9, -3.6, 1.8, 1.8, 3.8, m)
        thumb.box("claw", -0.6, -0.4, -6.0, 1.2, 1.4, 2.6, m)
        if "webs" in c["extras"]:
            thumb.box("membrane_in", -2.0, 0.2, -5.0, 4.0, 0.05, 3.0, m)
        fan = (-0.10, -0.55, -1.00, -1.45) if len(c["fingers"]) == 4 else (-0.15, -0.75, -1.35)
        for k, (ln, ch) in enumerate(c["fingers"]):
            f = hand.add(Part(f"{side}_finger_{k}", (s * 1.2, 0, 0.3 * k), (0, s * fan[k], s * 0.03 * k)))
            t = 1.7 - k * 0.25
            f.box("bone", X(s, 0, ln), -t / 2, -t / 2, ln, t, t, m)
            last = k == len(c["fingers"]) - 1
            gap = (fan[k] - fan[k + 1]) if not last else 0.45
            reach_next = ln * math.sin(abs(gap)) + 2.0 if not last else ch
            membrane(f, side, s, f"mem_{k}", 0, ln - 1, 0.2, t / 2, ch, 3, max(ch, reach_next), panels=panels, out0=0.5)
            f.box("claw", X(s, ln - 0.2, 1.6), -0.4, -0.4, 1.6, 0.8, 0.8, m)


def hind_legs(hips, c, hip_y, hip_z, hip_x):
    L = c["legs"]
    drake = c["plan"] == "drake"
    for side, s in (("left", 1), ("right", -1)):
        m = side == "right"
        thigh = hips.add(Part(f"{side}_thigh", (s * hip_x, hip_y, hip_z), (-0.55, 0, 0)))
        tw = 5.2 if not drake else 6.0
        thigh.box("hide", -tw / 2, -2.5, -3.6, tw, 9.5 * L, 7.2)
        shin = thigh.add(Part(f"{side}_shin", (0, 7.6 * L, 0.6), (1.15, 0, 0)))
        shin.box("hide", -1.7, -0.5, -1.9, 3.4, 8.0 * L, 3.8, m)
        ank = shin.add(Part(f"{side}_ankle", (0, 7.4 * L, 0), (-1.05, 0, 0)))
        ank.box("hide", -1.4, -0.4, -1.5, 2.8, 5.4 * L, 3.0, m)
        foot = ank.add(Part(f"{side}_foot", (0, 5.0 * L, 0), (0.45, 0, 0)))
        foot.box("hide", -1.9, -0.6, -2.2, 3.8, 1.8, 3.2, m)
        toes(foot, m, c)


def toes(foot, m, c, big=False):
    dig = "diggers" in c["extras"] or big
    for k, (dx, yr, ln) in enumerate(((0, 0, 4.4), (-1.3, 0.38, 3.6), (1.3, -0.38, 3.6))):
        t = foot.add(Part(f"{foot.name}_toe_{k}", (dx, 0.4, -2.0), (0, yr, 0)))
        t.box("hide", -0.65, -0.6, -ln, 1.3, 1.3, ln, m)
        cl = 3.4 if dig else 2.4
        t.box("claw", -0.5, -0.3, -ln - cl + 0.2, 1.0, 1.3, cl, m)
        if "webs" in c["extras"] and k > 0:
            t.box("membrane_in", -0.1 if dx < 0 else -1.2, 0.0, -ln, 1.3, 0.05, ln, m)


def front_legs(body, c, y, z, x):
    """Drakes: a real pair of front legs under the shoulders (the wings sit on the back)."""
    L = c["legs"]
    for side, s in (("left", 1), ("right", -1)):
        m = side == "right"
        up = body.add(Part(f"{side}_front_leg", (s * x, y, z), (0.25, 0, s * -0.08)))
        up.box("hide", -2.6, -2.0, -2.6, 5.2, 9.0 * L, 5.4, m)
        sh = up.add(Part(f"{side}_front_shin", (0, 8.2 * L, 0.2), (-0.5, 0, 0)))
        sh.box("hide", -1.9, -0.5, -2.0, 3.8, 7.5 * L, 4.0, m)
        ft = sh.add(Part(f"{side}_front_foot", (0, 7.0 * L, -0.2), (0.25, 0, 0)))
        ft.box("hide", -2.2, -0.6, -2.4, 4.4, 1.9, 3.6, m)
        toes(ft, m, c, big=True)


def tail(hips, c, z0):
    n, w0 = c["tail"], c["tail_w"]
    seg, z = hips, z0
    for k in range(n):
        f = 1 - k / n
        w, h, d = max(1.6, w0 * f), max(1.5, w0 * 0.9 * f), 9 - (k > 3) * 0.6
        t = seg.add(Part(f"tail{k + 1}", (0, -1.0 if k == 0 else 0, z), (-0.22 if k == 0 else 0.03 * k - 0.02, 0, 0)))
        t.box("hide", -w / 2, -h / 2, 0, w, h, d)
        t.box("belly", -w / 2 + 0.5, h / 2 - 0.4, 0.5, w - 1.0, 0.6, d - 1)
        if k < n - 1:
            spine(t, c, f"tail{k + 1}", -h / 2, d / 2, 0.8 - k * 0.12)
        seg, z = t, d - 0.3
    end = seg.add(Part("tail_tip", (0, 0, z), (0, 0, 0)))
    ex = c["extras"]
    if "paddle" in ex:
        end.box("hide", -4.0, -0.6, 0, 8.0, 1.2, 7.0)
        end.box("plate", -4.4, -0.3, 1.0, 8.8, 0.6, 5.0)
    elif "tailfan" in ex:
        for k, yr in enumerate((-0.5, 0.0, 0.5)):
            p = end.add(Part(f"tail_crystal_{k}", (0, 0, 0.5), (0.0, yr, 0)))
            p.box("crystal", -0.7, -0.7, 0, 1.4, 1.4, 6.0 - abs(k - 1) * 1.5)
    elif c["spines"] == "slabs":
        end.box("plate", -2.2, -1.6, 0, 4.4, 3.2, 5.0)          # a rock club
        end.box("plate", -1.6, -2.2, 1.0, 3.2, 4.4, 3.0)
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
    body.box("hide", -bw / 2, -bh / 2 - 1, -bd + 6, bw, bh, bd)
    body.box("belly", -bw / 2 + 1.5, bh / 2 - 1.2, -bd + 7.5, bw - 3, 2.6, bd - 3)
    for k in range(4):
        z = -bd + 8 + k * (bd - 6) / 4
        spine(body, c, f"back{k}", -bh / 2 - 1, z, 1.0 - k * 0.05)
    hips = body.add(Part("hips", (0, 0.0, 6.0), (0.10, 0, 0)))
    hw = bw - 2
    hips.box("hide", -hw / 2, -bh / 2 + 0.5, 0, hw, bh - 1.5, 8)
    hips.box("belly", -hw / 2 + 1.5, bh / 2 - 1.5, 0.5, hw - 3, 1.5, 7)
    spine(hips, c, "hip", -bh / 2 + 0.5, 3.5, 0.9)
    front_z = -bd + 6
    top_y = -bh / 2 - 1
    neck_and_head(body, c, front_z, top_y)
    if c["plan"] == "wyvern":
        wings(body, c, (bw / 2 + 0.5, top_y + 1.5, front_z + 3.5), panels)
    else:
        wings(body, c, (bw / 2 - 1.5, top_y + 0.8, front_z + 6.5), panels)
        front_legs(body, c, bh / 2 - 3.0, front_z + 4.0, bw / 2 - 1.8)
    hind_legs(hips, c, bh / 2 - 4.0, 3.5, hw / 2 - 0.2)
    tail(hips, c, 7.5)
    return root, panels


# ------------------------------------------------------------------------------------------- serpent
def build_serpent_head():
    root = Part("root")
    head = root.add(Part("head", (0, 16, 0), (0, 0, 0)))
    head.box("hide", -4, -4, -7, 8, 7, 8)                 # skull
    head.box("hide", -2.8, -2.6, -14, 5.6, 4.6, 7.5)      # long snout
    head.box("hide", -2.3, -2.2, -16.4, 4.6, 3.6, 2.6)
    head.box("plate", -1.0, -4.6, -12, 2.0, 1.0, 9)       # ridge
    head.box("eye", -4.25, -2.6, -6.4, 0.4, 1.4, 2.4)
    head.box("eye", 3.85, -2.6, -6.4, 0.4, 1.4, 2.4, True)
    for k in range(4):
        z = -16 + k * 2.2
        head.box("tooth", -2.2, 1.6, z, 0.6, 1.2, 0.6)
        head.box("tooth", 1.6, 1.6, z, 0.6, 1.2, 0.6, True)
    jaw = head.add(Part("jaw", (0, 2.4, -6.0), (0.08, 0, 0)))
    jaw.box("hide", -2.6, 0, -10.2, 5.2, 1.8, 10.5)
    jaw.box("belly", -2.0, 1.6, -9.2, 4.0, 0.6, 9)
    jaw.add(Part("beard", (0, 1.8, -8.5), (0.3, 0, 0))).box("whisker", -1.6, 0, -0.5, 3.2, 4.5, 1.0)
    for side, s in (("left", 1), ("right", -1)):
        m = side == "right"
        h1 = head.add(Part(f"{side}_horn", (s * 2.2, -4.0, -2.5), (0.55, s * 0.25, 0)))
        h1.box("horn", -0.8, -0.8, 0, 1.6, 1.6, 6.0, m)
        h2 = h1.add(Part(f"{side}_horn2", (0, 0, 5.6), (-0.35, s * 0.1, 0)))
        h2.box("horn", -0.6, -0.6, 0, 1.2, 1.2, 4.0, m)
        h2.add(Part(f"{side}_horn_tine", (0, 0, 1.5), (-0.9, 0, 0))).box("horn", -0.4, -0.4, 0, 0.8, 0.8, 2.6, m)
        w = head.add(Part(f"{side}_whisker", (s * 2.6, -0.4, -15.0), (0.2, s * 0.9, 0)))
        w.box("whisker", -0.35, -0.35, 0, 0.7, 0.7, 7.0, m)
        w2 = w.add(Part(f"{side}_whisker2", (0, 0, 6.8), (0.35, s * 0.2, 0)))
        w2.box("whisker", -0.3, -0.3, 0, 0.6, 0.6, 7.0, m)
        w3 = w2.add(Part(f"{side}_whisker3", (0, 0, 6.8), (0.35, s * 0.2, 0)))
        w3.box("whisker", -0.25, -0.25, 0, 0.5, 0.5, 6.0, m)
        mane = head.add(Part(f"{side}_mane", (s * 3.2, -1.0, -1.0), (0.2, s * 0.35, s * -0.2)))
        mane.box("membrane", -0.03, -2.5, 0, 0.06, 6.0, 8.0, m)
    return root


def build_serpent_segment():
    root = Part("root")
    seg = root.add(Part("segment", (0, 16, 0), (0, 0, 0)))
    seg.box("hide", -5, -5, -7, 10, 10, 14)            # round the chain: a full core and a narrower sleeve
    seg.box("hide", -4, -4, -10.5, 8, 8, 21)
    seg.box("belly", -3.5, 4.4, -9.5, 7, 1.4, 19)
    seg.box("arc", -0.6, -5.4, -9.5, 1.2, 0.6, 19)
    fin = seg.add(Part("fin", (0, -5.2, -6), (-0.2, 0, 0)))
    fin.box("membrane", -0.03, -5.0, 0, 0.06, 5.0, 14.0)
    for side, s in (("left", 1), ("right", -1)):
        rib = seg.add(Part(f"{side}_ribbon", (s * 5.0, -1.0, -4), (0, s * 0.5, s * -0.25)))
        rib.box("membrane", -0.03, -1.2, 0, 0.06, 2.4, 9.0, side == "right")
    return root


# ------------------------------------------------------------------------------------------- texture
def paint(root, pal, pattern, seed, tears=0.0):
    rng = random.Random(seed)
    img = np.zeros((TEX_H, TEX_W, 4), np.uint8)
    glow = np.zeros((TEX_H, TEX_W, 4), np.uint8)
    base_pal = {"tooth": ((214, 206, 182), (236, 230, 210), (160, 150, 126)), "bone": None,
                "horntip": None, "crystal": None, "membrane_in": None}

    def P(mat):
        if mat in pal:
            return pal[mat]
        if mat == "bone":
            return tuple(tuple(int(v * 0.8) for v in col) for col in pal["hide"])
        if mat == "horntip":
            return tuple(tuple(int(v * 0.7) for v in col) for col in pal["horn"])
        if mat == "crystal":
            return pal.get("crystal", pal["horn"])
        if mat == "membrane_in":
            return tuple(tuple(min(255, int(v * 1.08)) for v in col) for col in pal["membrane"])
        if mat in ("ear", "frill", "whisker", "arc", "seam"):
            return pal.get(mat, pal["horn"])
        return base_pal[mat]

    def lerp(a, b, t):
        return tuple(a[i] + (b[i] - a[i]) * t for i in range(3))

    def jit(c, amt):
        k = rng.uniform(-amt, amt)
        return tuple(v + k for v in c)

    noise = np.array([[rng.random() for _ in range(TEX_W // 4 + 2)] for _ in range(TEX_H // 4 + 2)])

    def blob(x, y):
        """Smooth value noise for mottling (0..1)."""
        fx, fy = x / 4.0, y / 4.0
        ix, iy = int(fx) % (noise.shape[1] - 1), int(fy) % (noise.shape[0] - 1)
        tx, ty = fx - ix, fy - iy
        a = noise[iy, ix] * (1 - tx) + noise[iy, ix + 1] * tx
        b = noise[iy + 1, ix] * (1 - tx) + noise[iy + 1, ix + 1] * tx
        return a * (1 - ty) + b * ty

    for part in root.walk():
        for b in part.boxes:
            base, hi, lo = P(b.mat)
            for fname, (u0, v0, u1, v1) in face_regions(b).items():
                iu0, iv0 = int(math.floor(u0)), int(math.floor(v0))
                iu1, iv1 = max(iu0 + 1, int(math.ceil(u1))), max(iv0 + 1, int(math.ceil(v1)))
                fw, fh = iu1 - iu0, iv1 - iv0
                for y in range(iv0, iv1):
                    for x in range(iu0, iu1):
                        if not (0 <= x < TEX_W and 0 <= y < TEX_H):
                            continue
                        fy = (y - iv0) / max(1, fh - 1)
                        c = base
                        gl = None
                        if b.mat == "hide":
                            if pattern == "strata":
                                band = (y // 3) % 3
                                c = (hi, base, lo)[band]
                                if (y // 3) % 5 == 2:
                                    c = lerp(c, pal["plate"][0], 0.65)      # ochre strata
                                if (x + (y // 3) * 3) % 7 == 0:
                                    c = lerp(c, lo, 0.5)                    # cracks
                            else:
                                row = y // 2
                                sx = (x + (row % 2) * 2) % 4
                                sy = y % 2
                                c = hi if (sy == 0 and sx in (1, 2)) else lo if (sx == 0 or sy == 1 and sx == 3) else base
                                c = lerp(base, c, 0.6)
                                if pattern == "mottle":
                                    n = blob(x, y)
                                    if n > 0.62:
                                        c = lerp(c, lo, 0.75)
                                    elif n < 0.25:
                                        c = lerp(c, pal["plate"][1], 0.4)
                            c = jit(c, 4)
                            if fname == "bottom":
                                c = jit(P("belly")[0] if y % 2 else P("belly")[2], 4)
                            elif fname in ("west", "east", "north", "south") and fh >= 4 and fy > 0.74:
                                c = lerp(c, P("belly")[0], (fy - 0.74) / 0.26 * 0.7)
                            elif fname == "top":
                                c = lerp(c, lo, 0.2)
                            if "seam" in pal and abs(blob(x * 1.5, y * 1.5) - 0.5) < 0.035 and fname != "bottom":
                                c = P("seam")[0]
                                gl = P("seam")[1]
                            if "arc" in pal and fname == "top" and (x + y) % 9 == 0:
                                c = lerp(c, P("arc")[0], 0.5)
                        elif b.mat == "belly":
                            c = hi if y % 3 == 0 else lo if y % 3 == 2 else base
                            c = jit(c, 5)
                        elif b.mat in ("membrane", "membrane_in"):
                            if fname not in ("top", "bottom") and b.d < 0.2 and b.h < 0.2:
                                continue
                            thin_x = b.w < 0.2
                            if thin_x and fname not in ("west", "east"):
                                continue
                            if not thin_x and fname not in ("top", "bottom"):
                                continue
                            c = lerp(hi, base, 0.5) if (y - iv0) % 4 == 0 else lerp(base, lo, fy * 0.7)
                            if (x - iu0) % 7 == 3:
                                c = lerp(c, hi, 0.35)
                            c = jit(c, 3)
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
                        elif b.mat in ("horn", "horntip", "claw", "tooth", "whisker"):
                            c = lerp(hi, lo, fy if fname in ("west", "east", "north", "south") else 0.4)
                            if b.mat == "horn" and (x - iu0) % 3 == 0:
                                c = lerp(c, lo, 0.3)
                            c = jit(c, 4)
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
                        else:
                            c = jit(lerp(hi, lo, fy * 0.7), 4)
                        img[y, x] = (*[int(max(0, min(255, v))) for v in c], 255)
                        if gl is not None:
                            glow[y, x] = (*[int(max(0, min(255, v))) for v in gl], 255)
    # Thin membranes sample one texture row/column past their faces; clear it (see wyvern.py).
    for part in root.walk():
        for b in part.boxes:
            if b.mat in ("membrane", "membrane_in") and abs(b.d - round(b.d)) > 1e-6 and b.h < 0.2:
                row = int(math.floor(b.v + b.d))
                u1 = int(math.ceil(b.u + 2 * b.d + 2 * b.w)) + 1
                if 0 <= row < TEX_H:
                    img[row, max(0, int(b.u)):min(TEX_W, u1)] = 0
    return Image.fromarray(img, "RGBA"), Image.fromarray(glow, "RGBA")


# ------------------------------------------------------------------------------------------- fold fit
FOLD_PARTS = ("wing_arm", "wing_forearm", "wing_hand")


def fold_pose(v, nf, fingers):
    p = {}
    for side, k in (("left", 1), ("right", -1)):
        for i, name in enumerate(FOLD_PARTS):
            x, y, z = v[i * 3:i * 3 + 3]
            p[f"{side}_{name}"] = (x, k * y, k * z)
        p[f"{side}_thumb"] = (v[9], 0.0, 0.0)
        for f in range(nf):
            p[f"{side}_finger_{f}"] = (0.0, k * fingers[f], 0.0)
    return p


def fit_fold(root, c):
    """Fits the folded stance. Wyverns: the thumb claw plants on the ground ahead of the shoulder
    (reach), the elbow rides high and out (the arched wing-arm), the fingers lie back along the flank.
    Drakes: the wing folds onto the back with the hand above the hips."""
    rest = world_transforms(root, {})
    sh = point(rest, "left_wing_arm", (0, 0, 0))
    hip = point(rest, "hips", (0, 0, 0))
    nf = len(c["fingers"])
    wyv = c["plan"] == "wyvern"
    fingers = [0.0] * nf
    if wyv:
        fingers = [-0.5 + 0.95 * f / max(1, nf - 1) * 0.5 for f in range(nf)]
    else:
        fingers = [0.2 + 0.35 * f for f in range(nf)]

    def cost(v):
        tr = world_transforms(root, fold_pose(v, nf, fingers))
        e = 0.0
        elbow = point(tr, "left_wing_forearm", (0, 0, 0))
        wrist = point(tr, "left_wing_hand", (0, 0, 0))
        tip = point(tr, "left_finger_0", (c["fingers"][0][0], 0, 0))
        if wyv:
            claw = point(tr, "left_thumb", (0, 0.6, -6.0))
            reach = c["reach"]
            target = np.array([sh[0] + 6.0, GROUND, sh[2] - 4.0 - 7.0 * reach])
            e += 3.0 * float(np.sum((claw - target) ** 2))
            e += 4.0 * max(0.0, elbow[1] - (sh[1] - 3.0 - 3.0 * reach)) ** 2      # elbow above the shoulder
            e += 4.0 * max(0.0, (sh[0] + 7.0) - elbow[0]) ** 2                   # and out to the side
            e += 2.0 * max(0.0, (sh[0] + 6.0) - wrist[0]) ** 2                   # the forearm comes down outside
            e += 0.6 * max(0.0, (hip[2] + 2.0) - tip[2]) ** 2                    # fingers back along the flank
            e += 0.6 * max(0.0, tip[1] - (sh[1] + 6.0)) ** 2
            e += 0.6 * max(0.0, (sh[1] - 8.0) - tip[1]) ** 2
            e += 0.4 * max(0.0, sh[0] + 1.0 - tip[0]) ** 2
        else:
            target_w = np.array([sh[0] + 1.5, sh[1] - 5.0, hip[2] - 2.0])
            e += 2.0 * float(np.sum((wrist - target_w) ** 2))
            e += 1.0 * max(0.0, elbow[1] - (sh[1] - 4.0)) ** 2
            e += 0.8 * max(0.0, (hip[2] + 12.0) - tip[2]) ** 2
            e += 0.8 * (tip[1] - (sh[1] - 3.0)) ** 2
            e += 0.5 * max(0.0, abs(tip[0]) - (sh[0] + 3.0)) ** 2
        return e

    best_v, best_c = None, 1e18
    rnd = random.Random(11)
    for _ in range(40):
        v = [rnd.uniform(-1.5, 1.5) for _ in range(9)] + [rnd.uniform(-0.6, 0.6)]
        cc = cost(v)
        if cc < best_c:
            best_v, best_c = v, cc
    v, cc = best_v, best_c
    step = 0.3
    while step > 0.004:
        improved = False
        for i in range(10):
            for d in (step, -step):
                w = list(v)
                w[i] += d
                c2 = cost(w)
                if c2 < cc:
                    v, cc, improved = w, c2, True
        if not improved:
            step *= 0.5
    return [round(x, 3) for x in v], [round(f, 3) for f in fingers], cc


def ground_shift(root, c):
    """Moves the body so the feet stand on y = 24 in the rest pose."""
    tr = world_transforms(root, {})
    feet = [point(tr, "left_foot", (0, 1.2, 0))[1]]
    if c["plan"] == "drake":
        feet.append(point(tr, "left_front_foot", (0, 1.3, 0))[1])
    body = root.children[0]
    if c["plan"] == "drake" and abs(feet[0] - feet[1]) > 0.3:
        # tune the front legs to reach the same ground as the hind feet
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

    /** Per-kind rig facts the shared model needs. fold = arm xyz, forearm xyz, hand xyz, thumb x (left side). */
    public record Rig(String id, ModelLayerLocation layer, float scale, boolean drake, int necks, int tails,
                      int fingers, float[] fold, float[] foldFingers, String[] panels, float[] panelOut) {}

'''


def java_file(rigs, layers):
    out = [HEADER]
    for kid, r in rigs.items():
        cname = kid.upper()
        out.append(f'    public static final Rig {cname} = new Rig("{kid}", new ModelLayerLocation(ProjectZero.id("{kid}"), "main"), '
                   f'{r["scale"]}F, {str(r["drake"]).lower()}, {r["necks"]}, {r["tails"]}, {r["fingers"]},\n'
                   f'            new float[]{{{", ".join(f"{x}F" for x in r["fold"])}}},\n'
                   f'            new float[]{{{", ".join(f"{x}F" for x in r["ffold"])}}},\n'
                   f'            new String[]{{{", ".join(chr(34) + p + chr(34) for p, _ in r["panels"])}}},\n'
                   f'            new float[]{{{", ".join(f"{o}F" for _, o in r["panels"])}}});\n')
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
        layers[method_name(kid)] = java_layer(root, TEX_W, TEX_H)
        if prev and (not only or only == kid):
            prev.mkdir(parents=True, exist_ok=True)
            fp = fold_pose(fold, len(c["fingers"]), ffold)
            for side in ("left", "right"):
                for pn, _ in panels:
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
    print("stormthread uv rows", pack(hroot, 128, 128))
    TW, TH = TEX_W, TEX_H
    globals()["TEX_W"], globals()["TEX_H"] = 128, 128
    tex, glow = paint(hroot, SERPENT["pal"], "scale", 7)
    globals()["TEX_W"], globals()["TEX_H"] = TW, TH
    tex.save(TEXDIR / "stormthread_serpent.png")
    glow.save(TEXDIR / "stormthread_serpent_glow.png")
    layers["createSerpentHead"] = java_layer(head, 128, 128)
    layers["createSerpentSegment"] = java_layer(seg, 128, 128)
    if prev:
        render(head, tex, {}, view=(35, 15), size=(700, 600), scale=12.0, ground=False,
               center=np.array([0, 16, -6], float)).save(prev / "stormthread_head.png")
        render(seg, tex, {}, view=(35, 15), size=(700, 600), scale=12.0, ground=False,
               center=np.array([0, 16, 0], float)).save(prev / "stormthread_segment.png")
    JAVA.write_text(java_file(rigs, layers))
    print("wrote", JAVA)


if __name__ == "__main__":
    main()
