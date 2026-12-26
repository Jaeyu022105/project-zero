"""Bloodmoon orcs: one skeleton, five variants (DESIGN-DOCUMENT §22f, §22d, §23e).

Run from the repo root:  python tools/mobs/orc.py [--preview DIR]

Writes one createXxxLayer() body per variant into client/mob/OrcModel.java (between the
GENERATED-START/END markers named after the variant) and textures/entity/<variant>.png + <variant>_eyes.png.

Our orcs of the Bloodmoon Steppe. Not green: weathered umber-ochre hide that goes almost charcoal on the
Warboss and ash-grey on the shaman, with red-ochre handprints and stripes, bone-pale tusks rising from a
heavy underbite, a flat broad nose, small swept-back ears and a bound topknot. They stand hunched forward,
with short heavy legs, a wide gut and long thick arms. Rust iron, raw hide and bone are all they wear.

  orc_brute       big and square, a spiked iron pauldron on the charging shoulder, a crude bearded great-axe
  orc_ravager     lean and long-armed, painted in red stripes, a crest of hair, a hooked blade in each hand
  orc_bonecaller  stooped ash-grey shaman under a horned beast skull and a hide cape, bone staff, bone beads
  warg_rider      light leathers, fur mantle, a broad hacking blade and a small hide buckler; rides a warg
  orc_warboss     a head taller than the rest, rust plate, horned helm, trophy pole on his back, a huge cleaver

Each variant is built at its own size so its height matches the hitbox (OrcRules), never scaled in the renderer.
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
from mobmodel import Part, pack, name_details, face_regions, java_layer, render, world_transforms, point  # noqa: E402
import anatomy as A  # noqa: E402
from anatomy import kid, sb, lock  # noqa: E402

ROOT = Path(__file__).resolve().parents[2]
JAVA = ROOT / "src/main/java/com/projectzero/client/mob/OrcModel.java"
TEXDIR = ROOT / "src/main/resources/assets/projectzero/textures/entity"

# variant -> (hitbox height in blocks, texture size)
VARIANTS = {
    "orc_brute": (2.20, (128, 128)),
    "orc_ravager": (2.05, (128, 128)),
    "orc_bonecaller": (2.00, (128, 128)),
    "warg_rider": (2.00, (128, 128)),
    "orc_warboss": (2.80, (256, 128)),
}
LAYER_METHOD = {
    "orc_brute": "createBruteLayer",
    "orc_ravager": "createRavagerLayer",
    "orc_bonecaller": "createBonecallerLayer",
    "warg_rider": "createRiderLayer",
    "orc_warboss": "createWarbossLayer",
}

DETAIL = re.compile(r"(?:d|blink)\d+")
TORSO_LEAN = 0.32     # forward hunch; arms and head counter-rotate


# ------------------------------------------------------------------ palettes (base, highlight, shadow)

BASE_PAL = {
    "skin": ((132, 96, 64), (162, 124, 88), (88, 60, 40)),          # umber-ochre hide
    "skin_light": ((158, 124, 90), (186, 152, 116), (112, 84, 58)),  # belly, palms, lips
    "skin_dark": ((70, 48, 34), (96, 68, 48), (40, 26, 18)),         # brow, knuckles, nostrils
    "paint": ((150, 38, 28), (184, 62, 44), (96, 20, 16)),           # red ochre war paint
    "hair": ((34, 28, 26), (58, 48, 42), (18, 14, 12)),              # black topknot
    "leather": ((98, 66, 42), (126, 90, 60), (62, 40, 24)),
    "leather_dark": ((60, 40, 28), (84, 58, 40), (34, 22, 14)),
    "hide": ((122, 104, 80), (150, 132, 104), (84, 70, 52)),         # shaggy pelt
    "iron": ((92, 88, 86), (132, 128, 124), (52, 50, 50)),
    "rust": ((120, 66, 38), (152, 92, 56), (74, 38, 22)),
    "bone": ((214, 202, 172), (236, 228, 204), (160, 146, 116)),
    "wood": ((96, 70, 46), (124, 94, 64), (60, 42, 26)),
    "cloth": ((128, 32, 28), (160, 52, 42), (78, 18, 16)),           # blood-red rag
    "tooth": ((226, 214, 186), (244, 236, 214), (170, 156, 126)),
    "socket": ((24, 18, 16), (36, 28, 25), (12, 8, 8)),
    "mouth": ((112, 44, 42), (142, 66, 62), (66, 22, 24)),
    "eye": ((232, 150, 40), (255, 210, 110), (40, 14, 4)),
}
VARIANT_PAL = {
    "orc_ravager": {"skin": ((124, 84, 56), (154, 112, 80), (80, 52, 32))},
    "orc_bonecaller": {
        "skin": ((126, 118, 104), (154, 146, 130), (84, 78, 68)),        # ash-grey from bone dust
        "skin_light": ((150, 142, 126), (176, 168, 150), (106, 98, 86)),
        "paint": ((222, 214, 196), (240, 234, 220), (170, 160, 140)),    # white bone paint instead of red
        "eye": ((120, 200, 230), (200, 240, 255), (10, 30, 40)),         # pale spirit-blue eyes
    },
    "warg_rider": {"skin": ((138, 102, 70), (166, 130, 96), (92, 64, 44))},
    "orc_warboss": {
        "skin": ((86, 64, 50), (114, 88, 68), (52, 36, 28)),             # near-charcoal umber, scarred
        "skin_light": ((112, 86, 66), (138, 110, 86), (74, 54, 40)),
        "eye": ((240, 70, 30), (255, 150, 90), (50, 8, 4)),              # ember-red
    },
}


# ------------------------------------------------------------------ the shared body

def named(p: Part, name, at, rot=(0, 0, 0)) -> Part:
    return p.add(Part(name, at, rot))


def body(v: str) -> dict:
    """Builds the skeleton and the skin; returns named parts for the variant gear."""
    lean = TORSO_LEAN + (0.16 if v == "orc_bonecaller" else 0.0)
    wide = {"orc_brute": 1.0, "orc_warboss": 1.08, "orc_ravager": 0.84, "orc_bonecaller": 0.82, "warg_rider": 0.9}[v]
    gaunt = v in ("orc_bonecaller", "orc_ravager")
    P = {}
    root = Part("root")
    P["root"] = root

    hips = named(root, "hips", (0, 10.4, 1.0))
    hips.box("skin", -4.8 * wide, -2.0, -3.3, 9.6 * wide, 4.6, 6.6)
    A.belt(hips, "leather_dark", "iron", 10.8 * wide, 7.6, -2.5, 1.9, pouch="leather")
    for i in range(5):                                                         # beast teeth hung on the belt
        A.fang(hips, "tooth", ((i - 2) * 1.0 + 0.2, -0.6, -4.1), 1.5 - 0.2 * (i % 2), 0.6)
    P["hips"] = hips
    fur = "hide" if v != "orc_warboss" else "cloth"
    ff = named(hips, "front_flap", (0, -0.4, -3.6), (-0.05, 0, 0))
    A.drape(ff, "leather", 5.6, 7.0, 4, rx=0.0, t=0.7, fold=0.4, rag=0.25, alt="leather_dark")
    for i in range(3):
        ff.box("iron", -1.8 + i * 1.6, 1.8 + (i % 2) * 1.4, -0.75, 0.6, 0.6, 0.5)
    bf = named(hips, "back_flap", (0, -0.4, 3.6), (0.08, 0, 0))
    if fur == "hide":
        for r in range(3):
            for i in range(4):
                lock(bf, "hide" if (i + r) % 2 else "leather", ((i - 1.5) * 1.8, r * 1.8, 0.3 * r - 0.4), (0.12, 0, (1.5 - i) * 0.07), 2.1, 4.2, 0.9)
    else:
        A.drape(bf, "cloth", 7.2, 8.0, 5, rx=0.0, t=0.6, rag=0.35)
    for s in (1, -1):                                                          # hide kilt over the hips
        for i in range(3):
            lock(hips, "hide" if i % 2 else "leather", (s * 4.9 * wide, -0.8, -2.2 + i * 2.2), (0, 0, s * -0.16), 0.9, 5.0, 2.6)

    for side, s in (("left", 1), ("right", -1)):
        th = named(hips, f"{side}_thigh", (s * 3.1 * wide, 1.6, 0), (-0.32, 0, s * -0.07))
        A.limb(th, "skin", 6.6, 5.2, 4.0, 5.4, 4.4, s, y=-0.8)
        th.box("leather", -2.7, -0.7, -2.8, 5.4, 2.8, 5.6, s < 0)                  # hide breeches, torn at the hem
        for i in range(3):
            lock(th, "leather", ((i - 1) * 1.7, 1.6, -2.6), (-0.08, 0, 0), 1.7, 1.8 + (i % 2) * 0.8, 0.6)
            lock(th, "leather", (s * 2.6, 1.6, (i - 1) * 1.7), (0, 0, s * -0.08), 0.6, 1.8 + (i % 2) * 0.8, 1.7)
        sb(th, "skin", s, -1.7, 2.2, -3.0, 3.2, 3.0, 1.0)                           # thigh muscle
        sh = named(th, f"{side}_shin", (0, 5.9, -0.2), (0.62, 0, 0))
        A.limb(sh, "skin", 5.6, 4.0, 3.2, 4.2, 3.2, s)
        sh.box("skin", -1.5, 0.4, 1.2, 3.0, 2.6, 1.3, s < 0)                       # calf
        sh.box("iron", -1.8, -1.3, -2.7, 3.6, 2.2, 1.0, s < 0)                     # knee plate
        sh.box("bone", -0.6, -1.0, -3.2, 1.2, 1.5, 0.7, s < 0)
        for i in range(4):                                                      # shin wraps
            kid(sh, (0, 1.9 + i * 0.85, 0), (0.09 * (-1) ** i, 0, 0.12 * (-1) ** i)).box("leather_dark", -2.1 + i * 0.08, -0.4, -2.2 + i * 0.08, 4.2 - i * 0.16, 0.75, 4.4 - i * 0.16, s < 0)
        ft = named(sh, f"{side}_foot", (0, 5.0, 0.1), (-0.30, 0, 0))
        A.paw(ft, s, 4.8, 5.8, "skin", "skin_dark", "tooth", toes=4, h=1.8, cl=0.8)
        ft.box("leather_dark", -2.2, 0.2, -1.2, 4.4, 0.7, 2.6, s < 0)
        P[f"{side}_thigh"], P[f"{side}_shin"], P[f"{side}_foot"] = th, sh, ft

    torso = named(hips, "torso", (0, -1.6, 0.2), (lean, 0, 0))
    torso.box("skin", -5.4 * wide, -7.2, -3.8, 10.8 * wide, 7.8, 7.6)
    if gaunt:
        for i in range(3):
            for s in (1, -1):
                kid(torso, (s * 1.3 * wide, -5.4 + i * 1.7, -4.0), (0, 0, s * 0.08)).box("skin_light", -1.2 * wide, -0.7, -0.4, 2.4 * wide, 1.4, 0.8, s < 0)
    else:                                                                       # the gut, hanging over the belt
        torso.box("skin_light", -4.2 * wide, -6.4, -4.7, 8.4 * wide, 6.4, 1.4)
        torso.box("skin_light", -3.4 * wide, -4.6, -5.4, 6.8 * wide, 4.4, 1.4)
        torso.box("skin_dark", -0.35, -2.4, -5.6, 0.7, 0.7, 0.4)
    for s in (1, -1):
        sb(torso, "skin", s, 4.6 * wide, -5.6, -2.6, 1.4 * wide, 4.4, 5.2)
    P["torso"] = torso
    chest = named(torso, "chest", (0, -6.6, 0), (0.10, 0, 0))
    chest.box("skin", -7.6 * wide, -9.2, -4.2, 15.2 * wide, 6.0, 8.6)
    chest.box("skin", -6.4 * wide, -3.6, -4.0, 12.8 * wide, 4.2, 8.0)
    for s in (1, -1):
        q = kid(chest, (s * 0.2, -8.6, -4.2), (0.05, s * -0.10, 0))
        sb(q, "skin_light", s, 0, 0, -1.0, 6.2 * wide, 4.0, 1.4)                    # pectorals
        sb(q, "skin_dark", s, 3.6 * wide, 2.8, -1.15, 0.8, 0.7, 0.4)
        sb(q, "skin_dark", s, 0.3, 3.9, -0.8, 5.6 * wide, 0.4, 0.8)
        for i in range(3):
            sb(chest, "skin", s, 5.6 * wide, -3.8 + i * 1.3, -3.6 + i * 0.4, 1.6 * wide, 0.9, 3.2)   # ribs over the flank
        q = kid(chest, (s * 0.4, -8.8, 4.2), (0, s * 0.12, 0))
        sb(q, "skin", s, 0, 0, -0.4, 6.2 * wide, 5.4, 1.2)                         # shoulder blades
        q = kid(chest, (s * 1.6, -9.4, 0.4), (0, 0, s * 0.32))
        sb(q, "skin", s, 0, -1.4, -3.0, 5.6 * wide, 2.4, 6.0)                       # trapezius
    chest.box("skin", -3.4 * wide, -11.6, -2.2, 6.8 * wide, 2.8, 6.0)
    for i in range(5):
        kid(chest, (0, -10.2 + i * 2.2, 4.7 + (0.4 if i in (1, 2) else 0)), (-0.3, 0, 0)).box("skin_dark", -0.7, -0.7, -0.4, 1.4, 1.4, 1.0)
    P["chest"] = chest

    neck = named(chest, "neck", (0, -9.8, -3.0), (-lean * 0.5, 0, 0))
    neck.box("skin", -3.2, -2.6, -3.2, 6.4, 3.4, 5.4)
    for s in (1, -1):
        kid(neck, (s * 2.2, -2.4, -3.0), (0, 0, s * -0.25)).box("skin", -0.6, 0, -0.5, 1.2, 3.4, 1.2, s < 0)
    P["neck"] = neck
    head = named(neck, "head", (0, -2.2, -1.6), (-lean * 0.5 - 0.10, 0, 0))
    head.box("skin", -3.8, -7.0, -4.0, 7.6, 5.4, 7.4)                              # skull
    head.box("skin", -3.1, -7.7, -3.2, 6.2, 1.0, 5.8)
    head.box("skin", -3.2, -2.6, -4.6, 6.4, 1.9, 4.4)                              # upper jaw
    head.box("mouth", -2.8, -1.1, -4.4, 5.6, 0.6, 3.4)
    for s in (1, -1):
        A.eye(head, s, (1.9, -4.3, -4.1), 1.6, 0.9, ("socket", "eye"), yaw=0.16, tilt=0.26, brow="skin_dark", slit="socket", lift=0.8)
        q = kid(head, (s * 2.7, -2.9, -4.2), (0.1, s * -0.4, s * 0.2))
        sb(q, "skin", s, -1.3, -0.6, -0.5, 2.4, 1.3, 1.6)                          # cheekbone
        sb(head, "skin", s, 3.4, -3.2, -3.0, 0.9, 3.4, 3.4)                         # jaw muscle
        kid(head, (s * 1.1, -2.4, -4.7), (0, 0, s * -0.25)).box("skin_dark", -0.2, 0, -0.2, 0.4, 1.4, 0.4)   # sneer lines
        for i in range(3):
            A.fang(head, "tooth", (s * (0.5 + i * 0.8), -0.9, -4.4), 0.8 - 0.15 * i, 0.55)
    n = kid(head, (0, -4.4, -4.1), (-0.14, 0, 0))                                  # broad flat nose, broken once
    n.box("skin", -0.8, 0, -0.9, 1.6, 1.8, 1.2)
    n.box("skin", -1.5, 1.0, -1.2, 3.0, 1.2, 1.6)
    n.box("skin_dark", -1.0, 0.2, -1.05, 2.0, 0.4, 0.6)
    for s in (1, -1):
        sb(n, "socket", s, 0.35, 1.5, -1.35, 0.7, 0.5, 0.4)
    P["head"] = head
    for side, s in (("left", 1), ("right", -1)):
        ear = named(head, f"{side}_ear", (s * 3.8, -4.6, -0.4), (0.15, s * 0.55, 0))
        for i in range(3):                                                      # ragged ear, swept back
            q = kid(ear, (0, 0.1, 0), (-0.25 + i * 0.25, 0, 0))
            q.box("skin", -0.35, -0.6, 0, 0.7, 1.2, 3.8 - abs(i - 0.6) * 0.9, s < 0)
            sb(q, "skin_dark", s, 0.3, -0.3, 0.4, 0.2, 0.6, 2.2 - abs(i - 0.6) * 0.5)
        ear.box("bone", -0.6, 0.5, 1.2, 1.2, 1.1, 0.5, s < 0)
        ear.box("bone", -0.6, 0.6, 2.1, 1.2, 0.8, 0.4, s < 0)
    jaw = named(head, "jaw", (0, -1.2, -1.2))
    jaw.box("skin", -3.7, 0.3, -2.6, 7.4, 2.4, 3.8)                                # underbite jaw
    jaw.box("skin", -3.1, 0.4, -4.4, 6.2, 2.2, 2.2)
    jaw.box("skin", -1.7, 1.4, -5.0, 3.4, 1.4, 1.2)                                # chin
    jaw.box("skin_light", -2.9, 0.0, -4.6, 5.8, 0.6, 0.9)                          # lower lip
    jaw.box("mouth", -2.4, -0.1, -3.8, 4.8, 0.5, 3.4)
    for s in (1, -1):
        tl = 1.0 if v in ("orc_warboss", "orc_brute") else 0.8
        A.horn(jaw, s, "tooth", (2.3, 0.3, -4.0), (0.12, 0, 0.14), ((1.5 * tl, 1.3, 0, 0), (1.4 * tl, 1.0, 0.18, 0.12), (1.1 * tl, 0.55, 0.18, 0.1)))   # tusks rising past the lip
        jaw.box("bone", s * 2.45 - 0.75, -0.6, -4.8, 1.5, 0.45, 1.5)
        for i in range(2):
            A.fang(jaw, "tooth", (s * (0.45 + i * 0.8), 0.1, -4.3), 0.8 - i * 0.2, 0.6, up=True)
    P["jaw"] = jaw

    for side, s in (("left", 1), ("right", -1)):
        arm = named(chest, f"{side}_arm", (s * (8.2 * wide + 0.6), -8.0, 0), (-lean - 0.06, 0, s * -0.16))
        k = 0.86 if gaunt else 1.0
        arm.box("skin", -3.0 * k, -2.4, -3.1 * k, 6.0 * k, 5.0, 6.2 * k, s < 0)          # shoulder
        A.limb(arm, "skin", 6.6, 5.6 * k, 4.6 * k, 5.8 * k, 4.8 * k, s, y=2.0)
        arm.box("skin", -2.0 * k, 2.0, -3.4 * k, 4.0 * k, 3.6, 1.2, s < 0)               # biceps
        for i in range(2):
            kid(arm, (0, 3.0 + i * 1.0, 0), (0.05, 0, s * 0.08)).box("paint", -2.95 * k, -0.3, -3.2 * k, 5.9 * k, 0.5, 6.2 * k, s < 0)
        fore = named(arm, f"{side}_forearm", (0, 8.6, 0.2), (-0.32, 0, 0))
        fore.box("skin_dark", -1.6, -0.8, 1.2, 3.2, 1.8, 1.8, s < 0)                     # elbow
        A.limb(fore, "skin", 8.0, 5.2 * k, 3.8 * k, 5.4 * k, 4.0 * k, s)
        for i in range(4):                                                      # wrist wraps
            kid(fore, (0, 3.8 + i * 1.0, 0), (0.1 * (-1) ** i, 0, 0.1 * (-1) ** i)).box("leather_dark", -2.6 * k, -0.5, -2.7 * k, 5.2 * k, 0.9, 5.4 * k, s < 0)
        hand = named(fore, f"{side}_hand", (0, 7.8, 0))
        free = (side == "left" and v in ("orc_brute", "orc_bonecaller", "warg_rider", "orc_warboss"))
        if free:
            A.hand(hand, s, 4.6, "skin", "tooth", fingers=4, fl=3.4, palm=2.6, y=-0.2, claw=0.8, curl=0.45, splay=0.07)
        else:
            A.fist(hand, s, 4.6, "skin", "skin_dark", y=-0.2, h=3.8)
        P[f"{side}_arm"], P[f"{side}_forearm"], P[f"{side}_hand"] = arm, fore, hand
    return P


def topknot(head: Part, mat="hair", n=3, at=(0, -7.0, 1.6), base=0.55, size=2.2):
    """A bound hank of hair that hangs down the back (secondary motion in OrcModel)."""
    seg, piv = head, at
    for i in range(n):
        t = seg.add(Part("topknot" if i == 0 else f"topknot_{i + 1}", piv, ((base if i == 0 else 0.25), 0, 0)))
        w = size - i * 0.35
        t.box(mat, -w * 0.36, 0, -w * 0.36, w * 0.72, 3.7, w * 0.72)
        for j in range(4):
            a = j * math.pi / 2 + i * 0.7
            lock(t, mat, (math.sin(a) * w * 0.3, 0.3, math.cos(a) * w * 0.3), (math.cos(a) * 0.12, 0, -math.sin(a) * 0.12), w * 0.6, 4.6, w * 0.4)
        if i == 0:
            t.box("bone", -w / 2 - 0.3, 0.2, -w / 2 - 0.3, w + 0.6, 0.6, w + 0.6)
            t.box("bone", -w / 2 - 0.2, 1.2, -w / 2 - 0.2, w + 0.4, 0.5, w + 0.4)
        seg, piv = t, (0, 3.4, 0)


def skull(p: Part, at, rot, k=1.0, horns=None):
    """A bare beast skull looking to -z: braincase, brow, sockets, snout with teeth."""
    q = kid(p, at, rot)
    q.box("bone", -1.8 * k, -3.4 * k, -1.6 * k, 3.6 * k, 2.8 * k, 3.8 * k)
    q.box("bone", -2.0 * k, -3.0 * k, -2.1 * k, 4.0 * k, 0.9 * k, 1.4 * k)
    q.box("bone", -1.2 * k, -2.3 * k, -4.6 * k, 2.4 * k, 1.3 * k, 3.4 * k)
    q.box("bone", -0.9 * k, -2.0 * k, -5.4 * k, 1.8 * k, 1.0 * k, 1.2 * k)
    q.box("bone", -1.3 * k, -0.7 * k, -3.6 * k, 2.6 * k, 0.6 * k, 3.6 * k)
    for s in (1, -1):
        sb(q, "socket", s, 0.55 * k, -2.3 * k, -2.0 * k, 1.1 * k, 1.0 * k, 0.6 * k)
        sb(q, "socket", s, 0.15 * k, -1.9 * k, -5.5 * k, 0.45 * k, 0.5 * k, 0.3 * k)
        A.teeth(q, "tooth", s, 0.8 * k, -1.1 * k, (-5.0 * k, -2.4 * k, 4), 0.8 * k, w=0.4 * k, d=0.5 * k)
        if horns:
            A.horn(q, s, "bone", (1.6 * k, -2.8 * k, 0.4 * k), horns[0], [(l * k, w * k, a, b) for l, w, a, b in horns[1]])
    return q


# ------------------------------------------------------------------ the five variants

def build(v: str) -> Part:
    P = body(v)
    chest, head, hips = P["chest"], P["head"], P["hips"]
    rh, lh = P["right_hand"], P["left_hand"]

    if v == "orc_brute":
        topknot(head)
        for i in range(4):                                                      # red handprint
            kid(chest, (-5.6 + i * 0.75, -6.8, -5.5), (0.05, 0.1, (i - 1.5) * 0.2)).box("paint", -0.3, -1.8 + abs(i - 1.5) * 0.3, -0.1, 0.6, 1.9, 0.3)
        chest.box("paint", -6.0, -6.8, -5.45, 3.0, 1.8, 0.4)
        for k in range(10):                                                     # iron collar, a chain of hammered links
            a = k * math.pi / 5
            kid(chest, (math.sin(a) * 4.4, -11.0 + math.cos(a) * -0.4, 0.2 + math.cos(a) * -4.0), (0, -a, 0.3 * (-1) ** k)).box("iron", -1.5, -0.7, -0.5, 3.0, 1.4, 1.0)
        A.straps(chest, "leather_dark", "iron", 13.6, 11.2, -9.0, 0.4)
        # the charging shoulder (left): a heavy rust pauldron with three spikes
        pd = named(P["left_arm"], "left_pauldron", (0.6, -2.6, 0), (0, 0, -0.18))
        A.pauldron(pd, 1, (0.2, 0.6, 0), 7.6, 8.2, "rust", "iron", lames=3, tilt=0.42, h=2.0)
        for i, z in enumerate((-2.6, 0.0, 2.6)):
            sp = named(pd, f"pauldron_spike_{i}", (2.0, -0.8, z), (0, 0, 0.5))
            sp.box("rust", -0.9, -0.6, -0.9, 1.8, 0.8, 1.8)
            A.shard(sp, "iron", (0, 0, 0), (0, 0, 0), 1.3, 4.0)
        A.cuff(P["left_forearm"], 1, "rust", "iron", 0.2, 3.4, 5.9, 6.1)
        for z in (-1.6, 1.6):
            A.shard(P["left_forearm"], "iron", (2.9, 1.9, z), (0, 0, 1.57), 0.9, 1.8)
        # bearded great-axe: bone-wrapped haft through the fist, rust head on a long beard
        w = named(rh, "weapon", (0, 2.0, 0), (0.2, 0, 0))
        w.box("wood", -0.8, -0.8, -16.0, 1.6, 1.6, 22.0)
        for z in (-2.6, -1.4, -0.2, 1.0, 2.2, -9.0, -10.0):
            w.box("leather_dark", -1.0, -1.0, z, 2.0, 2.0, 0.9)
        w.box("iron", -1.0, -1.2, -16.2, 2.0, 2.6, 4.4)
        for i in range(5):                                                      # blade flares down from the haft
            f = i / 4
            w.box("rust", -0.65 + f * 0.25, 1.0 + i * 1.25, -16.6 - f * 1.6, 1.3 - f * 0.5, 1.4, 4.0 + f * 4.6)
        w.box("iron", -0.25, 7.2, -18.4, 0.5, 1.1, 8.8)
        for z in (-16.8, -13.4, -11.0):
            w.box("socket", -0.3, 7.9, z, 0.6, 0.6, 0.6)
        for i in range(3):
            w.box("iron", -0.6 + i * 0.12, -2.0 - i * 1.1, -15.4 + i * 0.3, 1.2 - i * 0.24, 1.3, 2.4 - i * 0.7)
        skull(w, (0, 0.6, -16.6), (0, 0, 0), 0.6)
        A.drape(kid(w, (0, 1.0, 5.4)), "cloth", 1.6, 4.0, 2, face=math.pi / 2, rx=0.0, rag=0.4, t=0.3)

    elif v == "orc_ravager":
        for i in range(7):                                                      # crest: a stiff ridge of hair front to back
            f = i / 6
            for o in (-0.5, 0.5):
                lock(head, "hair", (o * 1.1, -7.3 + f * 0.3, -3.2 + i * 1.05), (-0.35 - f * 0.6, 0, o * 0.25), 1.2, 4.2 - abs(f - 0.4) * 2.0, 0.9, tip="paint" if i % 3 == 0 else None, up=True)
        topknot(head, at=(0, -7.2, 3.0), base=0.9, size=1.8, n=3)
        for i, y in enumerate((-8.0, -5.6, -2.6)):                              # red stripes, torn like claw marks
            for s in (1, -1):
                q = kid(chest, (s * 0.8, y, -5.2 if i < 2 else -4.1), (0.05, s * -0.1, s * 0.22))
                sb(q, "paint", s, 0, 0, -0.35, 4.6, 0.7, 0.5)
                sb(q, "paint", s, 1.2, 1.0, -0.3, 2.6, 0.4, 0.4)
        for s in (1, -1):
            sb(head, "paint", s, 1.0, -3.4, -4.95, 1.8, 0.5, 0.5)
            kid(head, (s * 2.4, -3.4, -4.8), (0, 0, s * 0.1)).box("paint", -0.35, 0, -0.2, 0.7, 2.4, 0.5)
        A.straps(chest, "leather_dark", "bone", 12.4, 11.0, -9.4, 0.2)
        for i in range(4):
            A.fang(chest, "tooth", (-3.2 + i * 2.0, -8.0 + i * 2.0, -5.9), 1.5, 0.6, (0, 0, 0.3))
        for side, hand, s in (("right", rh, -1), ("left", lh, 1)):
            nm = "weapon" if side == "right" else "offhand"
            w = named(hand, nm, (0, 2.0, 0), (0.45, 0, 0))
            w.box("leather_dark", -0.6, -0.6, -1.8, 1.2, 1.2, 4.0)
            for z in (-1.2, 0.0, 1.2):
                w.box("leather", -0.75, -0.75, z, 1.5, 1.5, 0.6)
            w.box("bone", -0.9, -0.9, 2.0, 1.8, 1.8, 0.9)
            w.box("iron", -0.7, -1.6, -2.4, 1.4, 3.2, 0.7)
            w.box("iron", -0.35, -0.9, -7.0, 0.7, 2.2, 4.8)
            w.box("iron", -0.3, -0.9, -12.0, 0.6, 2.6, 5.4)
            w.box("rust", -0.42, -1.1, -11.6, 0.84, 0.6, 9.0)
            for z in (-5.0, -7.6, -9.8):                                          # saw teeth
                A.shard(w, "iron", (0, 1.4, z), (3.0, 0, 0), 0.5, 1.2)
            hk = named(w, f"{nm}_hook", (0, 0.4, -12.0), (0.9, 0, 0))
            hk.box("iron", -0.3, -1.1, -2.4, 0.6, 2.4, 2.8)
            h2 = kid(hk, (0, 0, -2.2), (0.5, 0, 0))
            h2.box("iron", -0.25, -0.9, -2.0, 0.5, 1.7, 2.2)
            h2.box("iron", -0.2, -0.6, -3.2, 0.4, 0.9, 1.4)
            A.drape(kid(w, (0, 0.6, 2.4)), "cloth", 1.0, 3.2, 1, rag=0.4, t=0.3)

    elif v == "orc_bonecaller":
        # a horned beast skull worn over the head, with a jawless snout over the brow
        sk = named(head, "skull_mask", (0, -7.0, -1.0), (-0.12, 0, 0))
        sk.box("bone", -4.3, -1.4, -3.4, 8.6, 2.0, 7.8)
        sk.box("bone", -3.6, -2.3, -2.8, 7.2, 1.2, 6.6)
        sn = kid(sk, (0, -1.0, -3.4), (0.16, 0, 0))
        sn.box("bone", -2.4, -0.4, -1.8, 4.8, 2.0, 2.2)
        sn.box("bone", -1.7, -0.2, -4.2, 3.4, 1.7, 2.8)
        sn.box("bone", -1.2, 0.1, -5.6, 2.4, 1.3, 1.8)
        for s in (1, -1):
            q = kid(sk, (s * 2.3, -0.4, -3.7), (0.1, s * -0.35, s * -0.25))
            q.box("socket", -1.1, -0.7, -0.3, 2.2, 1.4, 0.7, s < 0)
            q.box("eye", -0.4, -0.25, -0.45, 0.8, 0.5, 0.4, s < 0)
            q.box("bone", -1.4, -1.3, -0.7, 2.8, 0.8, 1.3, s < 0)
            sb(sn, "socket", s, 0.3, 0.3, -5.75, 0.6, 0.6, 0.4)
            A.teeth(sn, "tooth", s, 1.2, 1.3, (-5.2, -1.0, 6), 1.1, dx=0.7)
            A.fang(sn, "tooth", (s * 0.9, 1.3, -5.2), 1.9, 0.7)
            sb(sk, "bone", s, 3.9, 0.2, -1.4, 0.8, 2.6, 3.0)                          # cheek plate
        for side, s in (("left", 1), ("right", -1)):
            hn = named(sk, f"{side}_horn", (s * 3.8, -1.0, 0.5), (0.5, 0, s * 0.9))
            hn.box("bone", -1.0, -2.0, -1.0, 2.0, 2.4, 2.0, s < 0)
            hn.box("leather_dark", -1.15, -1.4, -1.15, 2.3, 0.6, 2.3, s < 0)
            h1 = kid(hn, (0, -1.8, 0), (0.15, 0, s * -0.1))
            h1.box("bone", -0.8, -2.2, -0.8, 1.6, 2.4, 1.6, s < 0)
            hn2 = named(hn, f"{side}_horn_tip", (0, -3.8, 0), (0.6, 0, 0))
            hn2.box("bone", -0.65, -2.0, -0.65, 1.3, 2.3, 1.3, s < 0)
            h3 = kid(hn2, (0, -1.9, 0), (0.35, 0, s * -0.3))
            h3.box("bone", -0.4, -2.2, -0.4, 0.8, 2.4, 0.8, s < 0)
        for i in range(11):                                                     # bone-bead necklace with teeth
            a = -1.35 + i * 0.27
            q = kid(chest, (math.sin(a) * 4.6, -9.4 + math.cos(a) * 3.0, -5.7), (0, 0, -a * 0.6))
            if i % 2:
                A.fang(q, "tooth", (0, 0, 0), 1.7, 0.7)
            else:
                q.box("bone", -0.45, -0.45, -0.45, 0.9, 0.9, 0.9)
        for i in range(4):                                                      # white rib paint
            for s in (1, -1):
                kid(chest, (s * 0.5, -5.4 + i * 1.3, -5.35 if i < 1 else -4.15), (0, 0, s * 0.2)).box("paint", 0 if s > 0 else -3.8, -0.25, -0.2, 3.8, 0.5, 0.5)
        for s in (1, -1):
            sb(head, "paint", s, 1.2, -2.0, -4.85, 1.6, 0.4, 0.4)
        # hide cape in two panels that trail behind
        cape = named(chest, "cape", (0, -10.0, 4.4), (0.12, 0, 0))
        cape.box("leather", -6.0, 0, -0.4, 12.0, 9.0, 0.6)
        cape2 = named(cape, "cape_2", (0, 8.8, 0), (0.08, 0, 0))
        cape2.box("leather", -5.6, 0, -0.4, 11.2, 4.4, 0.6)
        for r in range(4):
            for i in range(6):
                q = cape if r < 3 else cape2
                lock(q, "hide" if (i + r) % 3 else "leather_dark", ((i - 2.5) * 2.0 + (0.5 if r % 2 else 0), r * 2.6 if r < 3 else 0.2, 0.5), (0.18, 0, (2.5 - i) * 0.05), 2.3, 4.6 + (i * 5 + r) % 3 * 0.5, 0.9)
        for i in range(6):
            lock(cape2, "hide", ((i - 2.5) * 1.9, 3.0, 0.2), (0.08, 0, (2.5 - i) * 0.06), 2.0, 4.6 + (i % 3) * 0.7, 0.7)
        A.ruff(chest, "hide", 5.0, 0.6, 13, 4.6, a0=-2.6, a1=2.6, lean=-1.05, w=2.4, y=-9.4, squash=0.35)
        # bone staff, upright in the right fist, a ram skull and dangling vertebrae at the top
        w = named(rh, "weapon", (0, 2.0, 0), (0.45, 0, 0))
        for i, (y, l) in enumerate(((-22.0, 9.0), (-13.4, 9.6), (-4.2, 12.2))):   # three crooked lengths bound together
            kid(w, (0.15 * (-1) ** i, y, 0.1 * i), (0.03 * (-1) ** i, 0.4 * i, 0.03 * (-1) ** i)).box("wood", -0.7, 0, -0.7, 1.4, l, 1.4)
        for y in (-13.6, -12.8, -4.6, -3.8, -1.2, 0.0, 1.2):
            w.box("leather_dark", -0.95, y, -0.95, 1.9, 0.6, 1.9)
        for i in range(4):
            w.box("bone", -1.1, -20.4 + i * 1.5, -1.1, 2.2, 0.9, 2.2)
            A.shard(w, "bone", (0, -19.9 + i * 1.5, 1.0), (-1.4, 0, 0), 0.6, 1.5)
        skull(w, (0, -21.6, 0), (0.1, 0, 0), 1.25)
        for side, s in (("left", 1), ("right", -1)):
            rh_ = named(w, f"staff_{side}_horn", (s * 1.9, -25.0, 0.6), (0.3, 0, s * 1.3))
            A.horn(rh_, s, "bone", (0, 0, 0), (0, 0, 0), ((1.8, 1.4, 0, 0), (1.8, 1.2, 0.3, 0.6), (1.7, 0.9, 0.4, 0.6), (1.4, 0.55, 0.4, 0.5)))
        fet = named(w, "staff_fetish", (0, -21.0, -1.0))
        for x, l in ((-0.9, 3.4), (0.9, 4.4)):
            fet.box("leather_dark", x - 0.15, 0, -0.15, 0.3, l, 0.3)
            for j in range(3):
                fet.box("bone", x - 0.55, l - 1.6 + j * 1.0, -0.55, 1.1, 0.75, 1.1)
            lock(fet, "hair", (x, l + 1.2, 0), (0, 0, 0), 0.9, 2.4, 0.3)

    elif v == "warg_rider":
        topknot(head, n=2)
        # fur mantle over the shoulders, laced leather jerkin
        mn = named(chest, "mantle", (0, -10.6, 0.4))
        mn.box("hide", -6.0, -0.8, -3.6, 12.0, 2.0, 7.4)
        for s in (1, -1):
            for i in range(4):
                for r in range(2):
                    lock(mn, "hide" if (i + r) % 2 else "leather", (s * (6.0 + r * 1.4), -0.4 + r * 1.0, -3.4 + i * 2.4), (0, 0, s * (-0.85 + r * 0.35)), 1.1, 4.4, 2.8)
        for i in range(6):
            for r in range(2):
                lock(mn, "hide" if (i + r) % 2 else "leather", ((i - 2.5) * 2.3, r * 1.1, 3.6), (0.4 - r * 0.2, 0, (2.5 - i) * 0.06), 2.6, 4.8, 1.0)
                if r == 0 and i not in (2, 3):
                    lock(mn, "hide" if i % 2 else "leather", ((i - 2.5) * 2.3, 0.2, -4.0), (-0.35, 0, (2.5 - i) * 0.06), 2.6, 4.0, 1.0)
        for s in (1, -1):
            q = kid(chest, (s * 0.35, -8.6, -4.4), (0.03, s * -0.09, 0))
            sb(q, "leather", s, 0, 0, -1.2, 6.4, 8.8, 1.2)
            sb(q, "leather_dark", s, 0, 0, -1.4, 0.8, 8.8, 0.5)
            sb(q, "leather_dark", s, 5.6, 0, -1.3, 0.8, 8.8, 1.0)
            for i in range(3):
                sb(q, "iron", s, 2.0 + (i % 2) * 1.6, 1.4 + i * 2.4, -1.45, 0.7, 0.7, 0.4)
        for i in range(5):                                                      # lacing
            kid(chest, (0, -7.6 + i * 1.7, -5.8), (0, 0, 0.5 * (-1) ** i)).box("bone", -0.9, -0.2, -0.15, 1.8, 0.4, 0.4)
        chest.box("leather", -6.6, -6.0, 3.8, 13.2, 6.0, 0.9)
        # broad hacking blade
        w = named(rh, "weapon", (0, 2.0, 0), (0.4, 0, 0))
        w.box("leather_dark", -0.65, -0.65, -1.8, 1.3, 1.3, 4.2)
        for z in (-1.2, 0.0, 1.2):
            w.box("leather", -0.8, -0.8, z, 1.6, 1.6, 0.6)
        w.box("bone", -0.95, -0.95, 2.2, 1.9, 1.9, 1.1)
        w.box("bone", -0.9, -1.8, -2.6, 1.8, 3.8, 0.8)
        w.box("iron", -0.5, -1.0, -6.4, 1.0, 2.6, 4.0)
        w.box("iron", -0.42, -1.0, -10.4, 0.84, 3.4, 4.2)
        w.box("iron", -0.38, -0.8, -13.8, 0.76, 4.4, 3.6)
        w.box("iron", -0.25, 2.2, -13.6, 0.5, 2.0, 7.0)
        w.box("rust", -0.55, -1.2, -13.4, 1.1, 0.7, 10.6)
        w.box("iron", -0.3, 0.6, -15.0, 0.6, 3.2, 1.6)
        for z in (-12.6, -10.8, -8.6):
            w.box("socket", -0.28, 3.8, z, 0.56, 0.5, 0.6)
        A.drape(kid(w, (0, 0.8, 2.8)), "cloth", 1.2, 3.4, 1, rag=0.4, t=0.3)
        # small round hide buckler strapped to the left forearm
        bk = named(P["left_forearm"], "buckler", (2.8, 3.6, 0))
        for i in range(4):                                                      # round, made of turned planks
            kid(bk, (0, 0, 0), (i * math.pi / 4, 0, 0)).box("hide" if i % 2 else "wood", 0, -3.9, -1.7, 1.0 + i * 0.06, 7.8, 3.4)
        for k in range(8):
            a = k * math.pi / 4 + 0.39
            q = kid(bk, (0.4, -math.cos(a) * 3.8, math.sin(a) * 3.8), (-a, 0, 0))
            q.box("iron", -0.3, -0.5, -1.7, 1.1, 0.9, 3.4)
            q.box("rust", 0.7, -0.2, -0.3, 0.4, 0.5, 0.6)
        bk.box("iron", 0.9, -1.5, -1.5, 0.8, 3.0, 3.0)
        A.shard(bk, "iron", (1.5, 0, 0), (0, 0, 1.57), 1.4, 2.0)

    elif v == "orc_warboss":
        # horned iron helm with cheek guards; the tusks still show
        hm = named(head, "helm", (0, -7.2, -0.4))
        A.dome(hm, "iron", 9.0, 2.6, 8.6, 1.4, 3)
        hm.box("rust", -4.7, 0.6, -4.5, 9.4, 1.1, 8.8)
        nz = kid(hm, (0, 0.6, -4.5), (0.05, 0, 0))
        nz.box("iron", -0.7, -2.6, -0.5, 1.4, 6.2, 0.9)
        for i in range(5):
            A.shard(hm, "iron", (0, -1.0 - 0.5 * (1 - abs(i - 2) / 2), -3.4 + i * 1.7), (-0.5, 0, 0), 1.0, 2.6 - abs(i - 1) * 0.3)
        for side, s in (("left", 1), ("right", -1)):
            for i in range(3):
                sb(hm, "bone", s, 1.2 + i * 1.3, 0.85, -4.75, 0.6, 0.6, 0.5)
            q = kid(hm, (s * 4.1, 1.4, -1.4), (0, 0, s * 0.03))                     # cheek guards
            sb(q, "iron", s, -0.4, 0, -2.4, 0.9, 3.4, 4.6)
            sb(q, "iron", s, -0.6, 3.2, -2.8, 0.9, 2.0, 3.0)
            sb(q, "rust", s, -0.5, -0.2, -2.6, 1.1, 0.5, 5.0)
            sb(q, "rust", s, 0.3, 1.2, -0.6, 0.5, 1.0, 1.0)
            hn = named(hm, f"{side}_horn", (s * 4.4, -0.4, 0.4), (0.3, 0, s * 1.2))
            hn.box("iron", -1.3, -0.8, -1.3, 2.6, 1.4, 2.6, s < 0)
            hn.box("bone", -1.0, -2.6, -1.0, 2.0, 2.6, 2.0, s < 0)
            h1 = kid(hn, (0, -2.4, 0), (0, 0, s * -0.25))
            h1.box("bone", -0.9, -2.2, -0.9, 1.8, 2.5, 1.8, s < 0)
            hn2 = named(hn, f"{side}_horn_tip", (s * -0.5, -4.4, 0), (0, 0, s * -0.7))
            hn2.box("bone", -0.7, -2.2, -0.7, 1.4, 2.5, 1.4, s < 0)
            h2 = kid(hn2, (0, -2.0, 0), (0, 0, s * -0.25))
            h2.box("bone", -0.42, -2.2, -0.42, 0.84, 2.4, 0.84, s < 0)
            hn.box("rust", -1.1, -2.2, -1.1, 2.2, 0.5, 2.2, s < 0)
        # rust breastplate with a red handprint, skull trophies
        for s in (1, -1):
            q = kid(chest, (s * 0.1, -9.2, -4.9), (0.06, s * -0.11, 0))
            sb(q, "rust", s, 0, 0, -1.1, 8.0, 4.6, 1.8)
            sb(q, "iron", s, 0, -0.4, -1.4, 8.2, 0.9, 2.2)
            sb(q, "rust", s, 0, 4.4, -0.9, 7.0, 3.4, 1.4)
            sb(q, "iron", s, 0, 4.2, -1.3, 7.4, 0.5, 0.8)
            for i in range(3):
                sb(q, "bone", s, 1.6 + i * 2.0, 0.9, -1.4, 0.7, 0.7, 0.5)
        for i in range(4):
            kid(chest, (-1.6 + i * 0.85, -6.6, -6.4), (0.05, 0, (i - 1.5) * 0.2)).box("paint", -0.34, -2.0 + abs(i - 1.5) * 0.3, -0.1, 0.68, 2.1, 0.4)
        chest.box("paint", -2.0, -6.6, -6.4, 3.4, 2.0, 0.5)
        chest.box("rust", -7.4, -8.6, 4.2, 14.8, 7.6, 1.2)
        for i in range(3):                                                      # skulls on the belt
            skull(hips, ((i - 1) * 3.4, 0.8, -4.2), (0.15, (1 - i) * 0.2, 0), 0.55)
        for s in (1, -1):
            q = kid(hips, (s * 4.0, -0.6, -3.4), (-0.12, s * -0.3, 0))              # tassets
            for i in range(3):
                q.box("rust", -2.1 + i * 0.1, i * 1.7, -0.7 - i * 0.12, 4.2 - i * 0.2, 2.0, 1.1, s < 0)
                q.box("iron", -2.15 + i * 0.1, i * 1.7 + 1.6, -0.85 - i * 0.12, 4.3 - i * 0.2, 0.5, 1.4, s < 0)
        for side, s in (("left", 1), ("right", -1)):
            pd = named(P[f"{side}_arm"], f"{side}_pauldron", (s * 0.6, -2.6, 0), (0, 0, s * -0.22))
            A.pauldron(pd, s, (0.2, 0.4, 0), 8.6, 9.2, "rust", "iron", lames=3, tilt=0.46, h=2.2)
            for i, (x, z) in enumerate(((2.4, -2.4), (3.0, 0.2), (2.2, 2.6))):      # trophy tusks
                A.horn(pd, s, "tooth", (x, -0.8, z), (0, 0, 0.55), ((1.8, 1.3, 0, 0), (1.6, 1.0, 0, -0.3), (1.3, 0.6, 0, -0.3)))
                pd.box("iron", s * x - 0.9, -1.4, z - 0.9, 1.8, 0.8, 1.8)
            A.cuff(P[f"{side}_forearm"], s, "rust", "iron", 0.2, 3.6, 6.0, 6.2)
            for z in (-1.7, 1.7):
                A.shard(P[f"{side}_forearm"], "iron", (s * 3.0, 2.0, z), (0, 0, s * 1.57), 0.9, 2.0)
        # trophy pole across the back: a crossbar, a warg skull and blood-red rags that blow about
        pole = named(chest, "trophy_pole", (2.6, -6.0, 5.0), (-0.15, 0, -0.12))
        pole.box("wood", -0.8, -20.0, -0.8, 1.6, 22.0, 1.6)
        for y in (-17.6, -16.4, -9.0, -2.0, -1.0):
            pole.box("leather_dark", -1.0, y, -1.0, 2.0, 0.7, 2.0)
        kid(pole, (0, -17.2, 0), (0, 0, 0.04)).box("wood", -5.4, -0.7, -0.7, 10.8, 1.4, 1.4)
        skull(pole, (0, -19.6, 0), (0.15, 0, 0), 1.35, ((0, 0, 0.9), ((1.6, 1.0, 0, 0), (1.5, 0.8, 0.2, -0.3), (1.2, 0.5, 0.2, -0.3))))
        for s in (1, -1):
            skull(pole, (s * 4.6, -14.4, -0.2), (0.1, s * -0.2, s * 0.1), 0.65)
            pole.box("leather_dark", s * 4.6 - 0.15, -16.8, -0.15, 0.3, 1.4, 0.3)
        for i, x in enumerate((-4.4, 3.2)):
            rag = named(pole, f"rag_{i}", (x + (1.2 if i == 0 else -1.0), -16.6, 0))
            A.drape(rag, "cloth", 2.6, 8.4 + i, 2, rag=0.4, t=0.35, rx=0.0)
        # the cleaver: a huge flat slab of iron with a hole punched near the spine and a chain round the haft
        w = named(rh, "weapon", (0, 2.0, 0), (0.2, 0, 0))
        w.box("wood", -0.9, -0.9, -6.0, 1.8, 1.8, 9.0)
        for i in range(6):                                                      # chain links, turned one against the next
            kid(w, (0, 0, -4.8 + i * 1.3), (0, 0, 0.78 * (i % 2))).box("iron", -1.15, -1.15, -0.4, 2.3, 2.3, 0.7)
        w.box("iron", -1.2, -1.2, 3.0, 2.4, 2.4, 1.2)
        A.shard(w, "iron", (0, 0, 4.0), (-1.57, 0, 0), 1.2, 1.8)
        for i in range(4):
            z = -9.8 - i * 4.0
            w.box("rust", -0.65 + i * 0.05, -2.2 + 0.2 * (i % 2), z, 1.3 - i * 0.1, 8.2 + i * 0.9, 4.2)
            w.box("iron", -0.3, 5.8 + i * 0.9, z - 0.2, 0.6, 1.8, 4.0)
            w.box("socket", -0.34, 7.2 + i * 0.9, z + 0.8 + (i % 2) * 1.4, 0.68, 0.6, 0.7)
            w.box("iron", -0.85, -2.6 + 0.2 * (i % 2), z + 0.3, 1.7, 1.0, 3.4)
        w.box("iron", -0.4, -1.0, -23.4, 0.8, 8.6, 1.6)
        w.box("socket", -0.75, -0.6, -20.6, 1.5, 1.8, 1.8)
        for z in (-8.4, -12.6, -16.6):
            w.box("iron", -0.85, 1.6, z, 1.7, 0.8, 0.8)
    return P["root"]


# ------------------------------------------------------------------ fit each variant to its hitbox

def fit(root: Part, target_px: float):
    """Scales the whole tree about the ground (y = 24) so the top of the head is target_px high."""
    tr = world_transforms(root, {})
    top = 99.0

    def rec(part, skip):
        nonlocal top
        skip = skip or "horn" in part.name or part.name.startswith(
            ("topknot", "weapon", "offhand", "trophy", "rag", "staff", "helm", "skull_mask", "cape", "mantle"))
        if not skip and part.name in tr and part is not root:
            for b in part.boxes:
                for cx in (b.x, b.x + b.w):
                    for cy in (b.y, b.y + b.h):
                        for cz in (b.z, b.z + b.d):
                            top = min(top, point(tr, part.name, (cx, cy, cz))[1])
        for c in part.children:
            rec(c, skip or part.name == "head" and v_crest(c))

    def v_crest(c):
        return DETAIL.fullmatch(c.name) and c.pivot[1] < -7.0                      # hair standing on the crown

    rec(root, False)
    k = target_px / (24.0 - top)
    for part in root.walk():
        px, py, pz = part.pivot
        if part in root.children:
            part.pivot = (px * k, 24.0 + (py - 24.0) * k, pz * k)
        else:
            part.pivot = (px * k, py * k, pz * k)
        for b in part.boxes:
            b.x, b.y, b.z, b.w, b.h, b.d = (round(c * k, 2) for c in (b.x, b.y, b.z, b.w, b.h, b.d))
    for p in root.walk():
        p.pivot = tuple(round(c, 2) for c in p.pivot)
    return k, 24.0 - top


# ------------------------------------------------------------------ texture

def paint(root: Part, pal: dict, tw: int, th: int, seed: int):
    rng = random.Random(seed)
    img = np.zeros((th, tw, 4), np.uint8)
    eyes = np.zeros((th, tw, 4), np.uint8)

    def put(x, y, c):
        if 0 <= x < tw and 0 <= y < th:
            img[y, x] = (*[int(max(0, min(255, q))) for q in c], 255)

    def jit(c, a):
        k = rng.uniform(-a, a)
        return tuple(q + k for q in c)

    def lerp(a, b, t):
        t = max(0.0, min(1.0, t))
        return tuple(a[i] + (b[i] - a[i]) * t for i in range(3))

    for part in root.walk():
        for b in part.boxes:
            base, hi, lo = pal[b.mat]
            for fname, (u0, v0, u1, v1) in face_regions(b).items():
                iu0, iv0 = int(math.floor(u0)), int(math.floor(v0))
                iu1, iv1 = max(iu0 + 1, int(math.ceil(u1))), max(iv0 + 1, int(math.ceil(v1)))
                fw, fh = iu1 - iu0, iv1 - iv0
                side = fname in ("west", "east", "north", "south")
                for y in range(iv0, iv1):
                    for x in range(iu0, iu1):
                        fx, fy = (x - iu0) / max(1, fw - 1), (y - iv0) / max(1, fh - 1)
                        edge = x in (iu0, iu1 - 1) or y in (iv0, iv1 - 1)
                        mat = b.mat
                        if mat.startswith("skin"):
                            # light falls from above; mottled hide with darker pores and a few pale scars
                            c = lerp(hi, base, fy * 1.6) if side and fy < 0.6 else lerp(base, lo, (fy - 0.6) * 1.4) if side else (
                                lerp(base, hi, 0.25) if fname == "top" else lerp(base, lo, 0.35))
                            if rng.random() < 0.05:
                                c = lerp(c, lo, 0.2)                             # pores, faint
                            if mat == "skin" and side and fw > 5 and (x - iu0) == (y - iv0) + 1 and fy < 0.5 \
                                    and (b.u + b.v) % 3 == 0:
                                c = lerp(c, pal["skin_light"][1], 0.55)          # an old diagonal scar
                            c = jit(c, 2.5)
                        elif mat in ("hair", "hide"):
                            col = (x * 7) % 5
                            c = hi if col == 0 else lo if col == 3 else base
                            if side:
                                c = lerp(c, lo, fy * 0.5)
                            c = jit(c, 5)
                        elif mat in ("leather", "leather_dark"):
                            c = lerp(base, lo, fy * 0.5) if side else base
                            if edge:
                                c = lerp(c, lo, 0.5)                             # stitched seams
                            elif (y - iv0) % 3 == 1 and (x + y) % 4 == 0:
                                c = lerp(c, hi, 0.4)
                            c = jit(c, 4)
                        elif mat in ("iron", "rust"):
                            c = hi if (side and y == iv0) else base
                            if mat == "iron" and rng.random() < 0.18:
                                c = lerp(c, pal["rust"][0], 0.5)                 # rust creeping in
                            if mat == "rust" and rng.random() < 0.15:
                                c = lerp(c, pal["iron"][0], 0.4)
                            if edge:
                                c = lerp(c, lo, 0.45)
                            if (x + y * 2) % 9 == 0:
                                c = lerp(c, lo, 0.3)                             # dents and rivets
                            c = jit(c, 4)
                        elif mat in ("bone", "tooth"):
                            c = lerp(hi, base, fy) if side else hi
                            if rng.random() < 0.08:
                                c = lerp(c, lo, 0.6)                             # cracks
                            c = jit(c, 3)
                        elif mat == "wood":
                            c = hi if (x - iu0) % 3 == 0 else base if (x - iu0) % 3 == 1 else lo
                            c = jit(c, 5)
                        elif mat in ("paint", "cloth"):
                            c = lerp(base, lo, 0.3) if rng.random() < 0.25 else base
                            if mat == "cloth" and y == iv1 - 1:
                                c = lo                                           # ragged hem
                            c = jit(c, 5)
                        elif mat == "eye":
                            mid = (iu0 + iu1 - 1) / 2
                            pupil = abs(x - mid) < 0.6
                            c = lo if pupil else hi
                            ec = pal["eye"][1]
                            eyes[y, x] = (*([40, 12, 4] if pupil else list(ec)), 255)
                        else:
                            c = jit(lerp(hi, lo, fy * 0.7), 3)
                        put(x, y, c)
    return Image.fromarray(img, "RGBA"), Image.fromarray(eyes, "RGBA")


# ------------------------------------------------------------------ output

def write_java(v: str, root: Part, tw: int, th: int):
    layer = java_layer(root, tw, th)
    src = JAVA.read_text()
    tag_a, tag_b = f"// GENERATED-START {v}", f"// GENERATED-END {v}"
    a = src.index(tag_a)
    b = src.index(tag_b)
    src = src[:a] + f"{tag_a} (tools/mobs/orc.py)\n" + layer + "\n        " + src[b:]
    JAVA.write_text(src)


def main():
    out = None
    if "--preview" in sys.argv:
        out = Path(sys.argv[sys.argv.index("--preview") + 1])
        out.mkdir(parents=True, exist_ok=True)
    for seed, (v, (blocks, (tw, th))) in enumerate(VARIANTS.items()):
        root = build(v)
        name_details(root)
        k, h0 = fit(root, blocks * 16.0)
        while True:                                               # the texture grows until every box fits
            try:
                rows = pack(root, tw, th)
                break
            except SystemExit:
                tw, th = (tw, th * 2) if th < tw else (tw * 2, th)
        pal = {**BASE_PAL, **VARIANT_PAL.get(v, {})}
        tex, eyes = paint(root, pal, tw, th, 31 + seed)
        tex.save(TEXDIR / f"{v}.png")
        eyes.save(TEXDIR / f"{v}_eyes.png")
        write_java(v, root, tw, th)
        tr = world_transforms(root, {})
        feet = point(tr, "left_foot", (0, 1.8 * k, 0))[1]
        print(f"{v}: scale {k:.3f} (raw {h0:.1f}px), uv rows {rows}/{th}, foot sole y={feet:.2f}")
        if out:
            sc = 11.0 if v != "orc_warboss" else 9.0
            render(root, tex, {}, view=(20, 6), size=(500, 500), scale=34.0 / max(1.0, k),
                   center=np.array(point(tr, "head", (0, -3.5, -2)), float), ground=False).save(out / f"{v}_face.png")
            for name, view in (("front", (30, 10)), ("side", (90, 4)), ("back", (210, 14))):
                render(root, tex, {}, view=view, size=(700, 760), scale=sc,
                       center=np.array([0, 24 - blocks * 8.0, 0], float)).save(out / f"{v}_{name}.png")


if __name__ == "__main__":
    main()
