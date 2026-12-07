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
import sys
from pathlib import Path

import numpy as np
from PIL import Image

sys.path.insert(0, str(Path(__file__).parent))
from mobmodel import Part, pack, face_regions, java_layer, render, world_transforms, point  # noqa: E402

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

def body(v: str) -> dict:
    """Builds the skeleton and the skin; returns named parts for the variant gear."""
    lean = TORSO_LEAN + (0.16 if v == "orc_bonecaller" else 0.0)
    wide = {"orc_brute": 1.0, "orc_warboss": 1.08, "orc_ravager": 0.84, "orc_bonecaller": 0.82, "warg_rider": 0.9}[v]
    P = {}
    root = Part("root")
    P["root"] = root

    hips = root.add(Part("hips", (0, 10.4, 1.0), (0, 0, 0)))
    hips.box("skin", -5.0 * wide, -2.0, -3.4, 10 * wide, 4.6, 6.8)
    hips.box("leather_dark", -5.4 * wide, -2.4, -3.8, 10.8 * wide, 1.6, 7.6)       # belt
    hips.box("iron", -1.4, -2.7, -4.2, 2.8, 2.2, 0.6)                              # buckle
    P["hips"] = hips
    ff = hips.add(Part("front_flap", (0, 0.8, -3.6), (-0.05, 0, 0)))
    ff.box("leather", -2.8, 0, -0.4, 5.6, 6.5, 0.8)
    bf = hips.add(Part("back_flap", (0, 0.8, 3.6), (0.08, 0, 0)))
    bf.box("hide" if v != "orc_warboss" else "cloth", -3.4, 0, -0.4, 6.8, 7.0, 0.8)

    for side, s in (("left", 1), ("right", -1)):
        m = side == "right"
        th = hips.add(Part(f"{side}_thigh", (s * 3.1 * wide, 1.6, 0), (-0.32, 0, s * -0.07)))
        th.box("skin", -2.5, -1.0, -2.6, 5.0, 7.2, 5.2, m)
        th.box("leather", -2.7, -0.6, -2.8, 5.4, 3.2, 5.6, m)                       # hide breeches
        sh = th.add(Part(f"{side}_shin", (0, 5.9, -0.2), (0.62, 0, 0)))
        sh.box("skin", -2.1, 0, -2.1, 4.2, 5.6, 4.2, m)
        sh.box("leather_dark", -2.4, 2.4, -2.4, 4.8, 2.8, 4.8, m)                   # shin wraps
        ft = sh.add(Part(f"{side}_foot", (0, 5.0, 0.1), (-0.30, 0, 0)))
        ft.box("skin_dark", -2.3, 0, -4.4, 4.6, 1.8, 6.0, m)
        for i, x in enumerate((-1.9, -0.5, 0.9)):
            ft.box("tooth", x, 0.9, -5.0, 1.0, 0.8, 0.7)                             # thick toenails
        P[f"{side}_thigh"], P[f"{side}_shin"], P[f"{side}_foot"] = th, sh, ft

    torso = hips.add(Part("torso", (0, -1.6, 0.2), (lean, 0, 0)))
    torso.box("skin", -5.6 * wide, -7.2, -4.0, 11.2 * wide, 7.6, 8.0)
    torso.box("skin_light", -4.4 * wide, -6.8, -4.8, 8.8 * wide, 6.4, 1.2)          # the gut
    P["torso"] = torso
    chest = torso.add(Part("chest", (0, -6.6, 0), (0.10, 0, 0)))
    chest.box("skin", -8.0 * wide, -9.4, -4.6, 16 * wide, 9.8, 9.2)
    chest.box("skin_light", -5.6 * wide, -8.6, -5.2, 11.2 * wide, 4.6, 1.0)         # pectorals
    chest.box("skin", -6.0 * wide, -11.6, -2.2, 12 * wide, 2.6, 6.2)                # trapezius hump
    P["chest"] = chest

    neck = chest.add(Part("neck", (0, -9.8, -3.0), (-lean * 0.5, 0, 0)))
    neck.box("skin", -3.4, -2.6, -3.4, 6.8, 3.4, 5.6)
    P["neck"] = neck
    head = neck.add(Part("head", (0, -2.2, -1.6), (-lean * 0.5 - 0.10, 0, 0)))
    head.box("skin", -4.0, -7.2, -4.4, 8.0, 7.4, 7.8)                              # skull
    head.box("skin_dark", -4.4, -6.2, -5.2, 8.8, 1.6, 1.6)                         # heavy brow ridge
    head.box("skin", -1.4, -4.8, -5.7, 2.8, 2.4, 1.4)                              # broad flat nose
    head.box("skin_dark", -1.1, -2.9, -5.75, 2.2, 0.5, 0.2)                        # nostrils
    head.box("skin", -4.3, -3.6, -4.6, 8.6, 3.0, 2.4)                              # cheekbones
    head.box("eye", -3.2, -4.5, -4.65, 1.8, 0.9, 0.2)
    head.box("eye", 1.4, -4.5, -4.65, 1.8, 0.9, 0.2, True)
    P["head"] = head
    for side, s in (("left", 1), ("right", -1)):
        m = side == "right"
        ear = head.add(Part(f"{side}_ear", (s * 4.0, -4.6, -0.4), (0.15, s * -0.55, 0)))
        ear.box("skin", -0.4 if s > 0 else -0.6, -1.1, 0, 1.0, 2.2, 3.4, m)            # swept back
        ear.box("bone", -0.6 if s > 0 else -0.4, 0.4, 1.2, 1.0, 1.0, 0.8)              # bone ring
    jaw = head.add(Part("jaw", (0, -1.2, -1.2), (0.0, 0, 0)))
    jaw.box("skin", -3.8, 0, -4.4, 7.6, 2.8, 5.0)                                  # underbite jaw
    jaw.box("skin_light", -3.0, -0.2, -4.7, 6.0, 0.8, 0.6)                         # lower lip
    for side, s in (("left", 1), ("right", -1)):
        tl = 3.4 if v in ("orc_warboss", "orc_brute") else 2.8
        jaw.box("tooth", s * 2.4 - 0.6, -tl + 0.4, -4.4, 1.2, tl, 1.2, s < 0)         # tusks rising past the lip
    jaw.box("tooth", -1.2, -0.5, -4.6, 0.6, 0.6, 0.4)
    jaw.box("tooth", 0.6, -0.5, -4.6, 0.6, 0.6, 0.4, True)
    P["jaw"] = jaw

    for side, s in (("left", 1), ("right", -1)):
        m = side == "right"
        arm = chest.add(Part(f"{side}_arm", (s * (8.2 * wide + 0.6), -8.0, 0), (-lean - 0.06, 0, s * -0.16)))
        arm.box("skin", -3.0, -2.2, -3.1, 6.0, 9.6, 6.2, m)                           # shoulder and biceps
        fore = arm.add(Part(f"{side}_forearm", (0, 8.6, 0.2), (-0.32, 0, 0)))
        fore.box("skin", -2.7, 0, -2.7, 5.4, 8.0, 5.4, m)
        fore.box("leather_dark", -3.0, 3.6, -3.0, 6.0, 3.6, 6.0, m)                   # wrist wraps
        hand = fore.add(Part(f"{side}_hand", (0, 7.8, 0), (0, 0, 0)))
        hand.box("skin", -2.3, 0, -2.4, 4.6, 3.6, 4.8, m)                             # big fist
        hand.box("skin_dark", -2.5, 0.6, -2.7, 5.0, 1.2, 1.0, m)                      # knuckles
        P[f"{side}_arm"], P[f"{side}_forearm"], P[f"{side}_hand"] = arm, fore, hand
    return P


def topknot(head: Part, mat="hair", n=3, at=(0, -7.0, 1.6), base=0.55, size=2.2):
    """A bound hank of hair that hangs down the back (secondary motion in OrcModel)."""
    seg, piv = head, at
    for i in range(n):
        t = seg.add(Part("topknot" if i == 0 else f"topknot_{i + 1}", piv, ((base if i == 0 else 0.25), 0, 0)))
        w = size - i * 0.35
        t.box(mat, -w / 2, 0, -w / 2, w, 3.6, w)
        if i == 0:
            t.box("bone", -w / 2 - 0.3, 0.4, -w / 2 - 0.3, w + 0.6, 0.8, w + 0.6)    # bone binding ring
        seg, piv = t, (0, 3.4, 0)


# ------------------------------------------------------------------ the five variants

def build(v: str) -> Part:
    P = body(v)
    chest, head, hips = P["chest"], P["head"], P["hips"]
    rh, lh = P["right_hand"], P["left_hand"]

    if v == "orc_brute":
        topknot(head)
        chest.box("paint", -7.0, -6.0, -4.9, 3.0, 3.0, 0.4)                       # red handprint
        chest.box("iron", -4.2, -11.0, -3.6, 8.4, 1.6, 7.2)                       # iron collar ring
        # the charging shoulder (left): a heavy rust pauldron with three spikes
        pd = P["left_arm"].add(Part("left_pauldron", (0.6, -2.6, 0), (0, 0, -0.18)))
        pd.box("rust", -2.8, -1.6, -3.8, 7.0, 3.2, 7.6)
        pd.box("iron", -2.4, 1.4, -3.4, 6.4, 1.6, 6.8)
        for i, z in enumerate((-2.4, 0.0, 2.4)):
            sp = pd.add(Part(f"pauldron_spike_{i}", (2.6, -1.2, z), (0, 0, -0.5)))
            sp.box("iron", -0.6, -3.2, -0.6, 1.2, 3.2, 1.2)
        P["left_forearm"].box("rust", -3.1, 0.2, -3.1, 6.2, 3.2, 6.2)               # vambrace
        # bearded great-axe: bone-wrapped haft through the fist, rust head on a long beard
        w = rh.add(Part("weapon", (0, 2.0, 0), (0.2, 0, 0)))
        w.box("wood", -0.8, -0.8, -16.0, 1.6, 1.6, 22.0)
        w.box("leather_dark", -1.0, -1.0, -2.0, 2.0, 2.0, 4.0)                    # grip wrap
        w.box("rust", -0.5, -1.4, -16.4, 1.0, 9.0, 6.0)                           # blade, hanging below the haft
        w.box("iron", -0.6, 6.8, -16.6, 1.2, 1.2, 6.4)                            # honed edge
        w.box("iron", -0.6, -4.2, -14.6, 1.2, 3.0, 2.0)                           # back spike
        w.box("bone", -1.0, -1.0, -17.4, 2.0, 2.0, 1.2)                           # bone pommel cap

    elif v == "orc_ravager":
        # crest: a stiff ridge of hair front to back, ending in a long tail
        for i, z in enumerate((-3.2, -1.2, 0.8)):
            head.box("hair", -0.9, -9.6 + i * 0.3, z, 1.8, 2.6, 2.0)
        topknot(head, at=(0, -7.2, 3.0), base=0.9, size=1.8, n=3)
        for i, y in enumerate((-8.6, -5.6, -2.6)):
            chest.box("paint", -7.0, y, -4.75, 14.0 * 0.84, 1.0, 0.3)               # red stripes
        head.box("paint", -4.05, -5.6, -4.5, 8.1, 0.8, 0.2)                          # band across the eyes
        chest.box("leather_dark", -6.4, -9.6, -4.9, 2.0, 9.8, 0.5)                   # crossed strap
        chest.box("bone", -5.8, -6.0, -5.3, 1.0, 1.4, 0.5)                           # bone fetish
        for side, hand in (("right", rh), ("left", lh)):
            nm = "weapon" if side == "right" else "offhand"
            w = hand.add(Part(nm, (0, 2.0, 0), (0.45, 0, 0)))
            w.box("leather_dark", -0.7, -0.7, -1.6, 1.4, 1.4, 3.6)                  # grip
            w.box("iron", -0.3, -0.8, -12.0, 0.6, 2.4, 10.4)                        # long blade
            hk = w.add(Part(f"{nm}_hook", (0, 0.4, -12.0), (0.9, 0, 0)))
            hk.box("iron", -0.3, -0.8, -3.6, 0.6, 2.0, 3.8)                         # hooked tip
            w.box("bone", -0.9, -0.9, -2.2, 1.8, 1.8, 0.6)                          # guard

    elif v == "orc_bonecaller":
        # a horned beast skull worn over the head, with a jawless snout over the brow
        sk = head.add(Part("skull_mask", (0, -7.0, -1.0), (-0.12, 0, 0)))
        sk.box("bone", -4.4, -1.6, -4.2, 8.8, 2.4, 8.6)
        sk.box("bone", -2.0, -1.2, -7.6, 4.0, 2.2, 3.6)                              # snout
        sk.box("hair", -1.2, -0.4, -6.0, 0.8, 0.8, 0.2)                              # eye sockets
        sk.box("hair", 0.4, -0.4, -6.0, 0.8, 0.8, 0.2, True)
        for side, s in (("left", 1), ("right", -1)):
            m = side == "right"
            hn = sk.add(Part(f"{side}_horn", (s * 4.0, -0.8, 0.5), (0.5, 0, s * -0.9)))
            hn.box("bone", -0.8, -4.0, -0.8, 1.6, 4.0, 1.6, m)
            hn2 = hn.add(Part(f"{side}_horn_tip", (0, -3.8, 0), (0.6, 0, 0)))
            hn2.box("bone", -0.6, -3.4, -0.6, 1.2, 3.4, 1.2, m)
        for i, x in enumerate((-4.5, -2.5, -0.5, 1.5, 3.5)):
            chest.box("bone", x, -7.8 + abs(x) * 0.3, -5.3, 1.0, 1.6, 0.6)         # bone-bead necklace
        chest.box("paint", -3.4, -5.6, -5.2, 6.8, 0.8, 0.4)                          # white rib paint
        chest.box("paint", -3.0, -4.0, -5.2, 6.0, 0.8, 0.4)
        # hide cape in two panels that trail behind
        cape = chest.add(Part("cape", (0, -10.0, 4.4), (0.12, 0, 0)))
        cape.box("hide", -6.4, 0, -0.5, 12.8, 9.0, 1.0)
        cape2 = cape.add(Part("cape_2", (0, 8.8, 0), (0.08, 0, 0)))
        cape2.box("hide", -6.0, 0, -0.5, 12.0, 7.0, 1.0)
        # bone staff, upright in the right fist, a ram skull and dangling vertebrae at the top
        w = rh.add(Part("weapon", (0, 2.0, 0), (0.45, 0, 0)))
        w.box("wood", -0.7, -22.0, -0.7, 1.4, 30.0, 1.4)
        w.box("bone", -1.0, -6.0, -1.0, 2.0, 1.0, 2.0)
        w.box("bone", -1.0, 3.0, -1.0, 2.0, 1.0, 2.0)
        w.box("bone", -1.8, -26.0, -2.4, 3.6, 4.0, 4.4)                             # skull
        w.box("bone", -1.2, -24.8, -4.4, 2.4, 2.2, 2.0)                             # skull snout
        w.box("hair", -1.4, -25.2, -2.6, 0.8, 0.8, 0.2)
        w.box("hair", 0.6, -25.2, -2.6, 0.8, 0.8, 0.2, True)
        for side, s in (("left", 1), ("right", -1)):
            rh_ = w.add(Part(f"staff_{side}_horn", (s * 1.6, -25.0, 0.4), (0.3, 0, s * -1.3)))
            rh_.box("bone", -0.5, -3.0, -0.5, 1.0, 3.0, 1.0, side == "right")
        fet = w.add(Part("staff_fetish", (0, -21.6, 0), (0, 0, 0)))                  # swings on its cord
        fet.box("leather_dark", -0.2, 0, -0.2, 0.4, 3.0, 0.4)
        fet.box("bone", -0.6, 3.0, -0.6, 1.2, 1.0, 1.2)
        fet.box("bone", -0.5, 4.2, -0.5, 1.0, 1.0, 1.0)

    elif v == "warg_rider":
        topknot(head, n=2)
        # fur mantle over the shoulders, leather jerkin
        mn = chest.add(Part("mantle", (0, -10.6, 0.4), (0, 0, 0)))
        mn.box("hide", -7.8, -1.0, -4.6, 15.6, 3.6, 9.6)
        chest.box("leather", -7.4, -8.8, -5.0, 14.8, 8.4, 1.0)
        chest.box("leather_dark", -0.6, -8.8, -5.3, 1.2, 8.4, 0.4)                    # lacing
        chest.box("paint", 3.0, -7.4, -5.4, 2.6, 2.6, 0.3)
        # broad hacking blade
        w = rh.add(Part("weapon", (0, 2.0, 0), (0.4, 0, 0)))
        w.box("leather_dark", -0.7, -0.7, -1.6, 1.4, 1.4, 3.8)
        w.box("bone", -1.2, -1.2, -2.4, 2.4, 2.4, 0.8)
        w.box("iron", -0.4, -1.0, -13.0, 0.8, 3.6, 10.6)                            # wide chopper
        w.box("rust", -0.45, 1.8, -13.4, 0.9, 1.4, 4.0)                             # widened tip
        # small round hide buckler strapped to the left forearm
        bk = P["left_forearm"].add(Part("buckler", (2.8, 3.6, 0), (0, 0, 0)))
        bk.box("hide", 0, -3.6, -3.6, 1.0, 7.2, 7.2)
        bk.box("wood", 0.2, -4.0, -0.6, 0.9, 8.0, 1.2)
        bk.box("iron", 0.8, -1.0, -1.0, 0.9, 2.0, 2.0)                               # boss

    elif v == "orc_warboss":
        # horned iron helm with cheek guards; the tusks still show
        hm = head.add(Part("helm", (0, -7.2, -0.4), (0, 0, 0)))
        hm.box("iron", -4.6, -1.2, -4.6, 9.2, 3.4, 8.8)
        hm.box("rust", -4.8, 1.6, -4.8, 9.6, 1.0, 9.2)                               # brim band
        hm.box("iron", -0.6, -2.0, -5.0, 1.2, 4.2, 1.2)                              # nasal ridge
        for side, s in (("left", 1), ("right", -1)):
            m = side == "right"
            hn = hm.add(Part(f"{side}_horn", (s * 4.4, -0.4, 0.4), (0.3, 0, s * -1.2)))
            hn.box("bone", -1.0, -4.4, -1.0, 2.0, 4.4, 2.0, m)
            hn2 = hn.add(Part(f"{side}_horn_tip", (0, -4.2, 0), (0, 0, s * 0.9)))
            hn2.box("bone", -0.7, -4.0, -0.7, 1.4, 4.0, 1.4, m)
            hm.box("iron", s * 4.0 - 0.5, 2.4, -3.6, 1.0, 4.0, 4.6, m)                  # cheek guards
        # rust breastplate with a red handprint, chain over the shoulder
        chest.box("rust", -8.6, -9.0, -5.2, 17.2, 7.6, 1.2)
        chest.box("iron", -8.8, -9.8, -5.4, 17.6, 1.2, 1.4)
        chest.box("paint", -2.0, -7.2, -5.6, 3.4, 3.4, 0.4)
        hips.box("rust", -5.0, 2.0, -4.2, 10.0, 3.0, 0.8)                            # tasset
        for side, s in (("left", 1), ("right", -1)):
            m = side == "right"
            pd = P[f"{side}_arm"].add(Part(f"{side}_pauldron", (s * 0.6, -2.6, 0), (0, 0, s * -0.22)))
            pd.box("rust", -3.8, -1.8, -4.2, 7.6, 3.4, 8.4, m)
            pd.box("iron", -3.4, 1.4, -3.8, 6.8, 1.6, 7.6, m)
            pd.box("tooth", s * 2.6 - 0.6, -4.4, -2.0, 1.2, 3.0, 1.2, m)                 # trophy tusks
            pd.box("tooth", s * 2.6 - 0.6, -3.6, 1.2, 1.2, 2.2, 1.2, m)
            P[f"{side}_forearm"].box("rust", -3.1, 0.2, -3.1, 6.2, 3.4, 6.2, m)
        # trophy pole across the back: a crossbar, a warg skull and blood-red rags that blow about
        pole = chest.add(Part("trophy_pole", (2.6, -6.0, 5.0), (-0.15, 0, -0.12)))
        pole.box("wood", -0.8, -20.0, -0.8, 1.6, 22.0, 1.6)
        pole.box("wood", -5.0, -18.0, -0.7, 10.0, 1.4, 1.4)
        pole.box("bone", -2.0, -24.0, -2.6, 4.0, 4.0, 4.6)                          # warg skull
        pole.box("bone", -1.2, -22.8, -5.4, 2.4, 2.0, 3.0)
        pole.box("hair", -1.4, -23.0, -2.8, 0.8, 0.8, 0.2)
        pole.box("hair", 0.6, -23.0, -2.8, 0.8, 0.8, 0.2, True)
        for i, x in enumerate((-4.4, 3.2)):
            rag = pole.add(Part(f"rag_{i}", (x, -17.3, 0), (0, 0, 0)))
            rag.box("cloth", 0, 0, -0.2, 1.4, 7.0 + i, 0.4)
        # the cleaver: a huge flat slab of iron with a hole punched near the spine and a chain round the haft
        w = rh.add(Part("weapon", (0, 2.0, 0), (0.2, 0, 0)))
        w.box("wood", -0.9, -0.9, -6.0, 1.8, 1.8, 9.0)
        w.box("iron", -0.9, -1.1, -2.6, 1.8, 2.2, 1.0)                               # chain links
        w.box("iron", -0.9, -1.1, -4.6, 1.8, 2.2, 1.0)
        w.box("rust", -0.5, -2.0, -22.0, 1.0, 10.0, 16.4)                           # slab
        w.box("iron", -0.6, 7.6, -22.4, 1.2, 1.2, 16.8)                             # edge
        w.box("hair", -0.6, -0.6, -20.6, 1.2, 1.6, 1.6)                             # punched hole
    return P["root"]


# ------------------------------------------------------------------ fit each variant to its hitbox

def fit(root: Part, target_px: float):
    """Scales the whole tree about the ground (y = 24) so the top of the head is target_px high."""
    tr = world_transforms(root, {})
    top = 99.0
    for part in root.walk():
        if part.name not in tr or "horn" in part.name or part.name.startswith(
                ("topknot", "weapon", "offhand", "trophy", "rag", "staff")):
            continue
        for b in part.boxes:
            for cx in (b.x, b.x + b.w):
                for cy in (b.y, b.y + b.h):
                    for cz in (b.z, b.z + b.d):
                        top = min(top, point(tr, part.name, (cx, cy, cz))[1])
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
        k, h0 = fit(root, blocks * 16.0)
        rows = pack(root, tw, th)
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
