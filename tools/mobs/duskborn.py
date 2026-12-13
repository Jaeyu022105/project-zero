"""Duskborn: Dusk Blade, Dusk Archer, Hexweaver and Dusk Warden (DESIGN-DOCUMENT §22f, §23e).

Run from the repo root:  python tools/mobs/duskborn.py [--preview DIR]

Writes one createXxxLayer() body per build into client/mob/DuskElfModel.java (between the GENERATED-START/END
markers named after the build) and textures/entity/<name>.png + <name>_glow.png.
The Duskborn Spellblade's behaviour (counter, ward, blink, Dusk Lance) is another team member's magic work;
only its body and skin are made here (owner 2026-12-12: it was still a flat placeholder skin).

Our elves of the dead World Tree, turned when it died: tall and narrow, ash-grey skin, long ears swept back
and up, ash-white hair worn long, amber eyes that glow. They wear armour of petrified bark (grey-brown, cracked
like stone) set with amethyst that glows faintly, over deep dusk-violet cloth.

  dusk_blade   light bark cuirass and one pauldron, a half mask, a cloak that trails, a long curved blade
               edged in amethyst
  dusk_archer  a hood and bark bracers, a quiver on the back, a tall recurved bow of dark wood with amethyst tips
  hexweaver    long split robes, a circlet of petrified twigs, an amethyst focus that floats over the left palm
  duskborn_spellblade  a duelist-caster: high collar and a short split mantle, a straight sword with a glowing
               rune fuller, a rune bracer on the casting arm and a small hex shard circling that palm
  dusk_warden  a head taller, heavy petrified-bark plate grown through with amethyst crystals, a crested great
               helm, a two-handed bark glaive with a crystal blade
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
JAVA = ROOT / "src/main/java/com/projectzero/client/mob/DuskElfModel.java"
TEXDIR = ROOT / "src/main/resources/assets/projectzero/textures/entity"

BUILDS = {
    # name: (hitbox height, texture size)
    "dusk_blade": (1.90, (128, 128)),
    "dusk_archer": (1.90, (128, 128)),
    "hexweaver": (1.95, (128, 128)),
    "dusk_warden": (2.35, (128, 128)),
    "duskborn_spellblade": (1.90, (128, 128)),
}

PAL = {
    "skin": ((150, 148, 150), (178, 176, 178), (104, 100, 106)),      # ash grey
    "skin_dark": ((104, 100, 106), (126, 122, 128), (70, 66, 72)),
    "hair": ((214, 210, 204), (238, 236, 230), (160, 154, 150)),       # ash-white
    "cloth": ((58, 40, 78), (82, 60, 106), (34, 22, 48)),             # dusk violet
    "cloth_dark": ((36, 26, 50), (52, 38, 70), (20, 14, 28)),
    "bark": ((104, 96, 86), (132, 124, 112), (66, 60, 54)),           # petrified bark, stone-grey brown
    "bark_dark": ((70, 64, 58), (92, 86, 78), (42, 38, 34)),
    "leather": ((70, 54, 50), (94, 74, 68), (42, 30, 28)),
    "wood": ((60, 44, 40), (84, 64, 58), (34, 24, 22)),               # dark bow wood
    "amethyst": ((150, 90, 210), (210, 160, 255), (90, 40, 140)),     # glows
    "eye": ((240, 170, 50), (255, 220, 120), (90, 40, 10)),           # amber, glows
    "metal": ((120, 116, 124), (156, 152, 160), (74, 70, 80)),
}
GLOWS = {"amethyst", "eye"}


def body(v: str) -> dict:
    P = {}
    root = Part("root")
    P["root"] = root
    hips = root.add(Part("hips", (0, 9.8, 0), (0, 0, 0)))
    hips.box("cloth", -3.4, -1.5, -2.0, 6.8, 3.5, 4.0)
    hips.box("leather", -3.6, -1.8, -2.2, 7.2, 1.2, 4.4)                       # belt
    hips.box("amethyst", -0.6, -1.9, -2.4, 1.2, 1.2, 0.4)                       # buckle stone
    P["hips"] = hips
    for side, s in (("left", 1), ("right", -1)):
        m = side == "right"
        th = hips.add(Part(f"{side}_thigh", (s * 1.8, 1.4, 0), (-0.04, 0, s * -0.03)))
        th.box("cloth", -1.5, -0.5, -1.6, 3.0, 6.8, 3.2, m)
        sh = th.add(Part(f"{side}_shin", (0, 6.2, 0), (0.08, 0, 0)))
        sh.box("cloth_dark", -1.3, 0, -1.4, 2.6, 5.4, 2.8, m)
        sh.box("bark", -1.5, 0.4, -1.7, 3.0, 4.6, 1.2, m)                       # bark greave
        ft = sh.add(Part(f"{side}_foot", (0, 5.2, 0), (-0.04, 0, 0)))
        ft.box("leather", -1.4, 0, -2.6, 2.8, 1.4, 4.0, m)
        ft.box("leather", -1.0, 0.3, -3.4, 2.0, 1.0, 1.0, m)                     # pointed toe
        P[f"{side}_thigh"], P[f"{side}_shin"], P[f"{side}_foot"] = th, sh, ft

    torso = hips.add(Part("torso", (0, -1.5, 0), (0.02, 0, 0)))
    torso.box("cloth", -3.0, -5.0, -1.8, 6.0, 5.2, 3.6)
    P["torso"] = torso
    chest = torso.add(Part("chest", (0, -5.0, 0), (0, 0, 0)))
    chest.box("cloth", -3.8, -6.5, -2.1, 7.6, 6.6, 4.2)
    chest.box("bark", -3.6, -6.2, -2.6, 7.2, 5.2, 0.8)                         # petrified bark cuirass
    chest.box("bark_dark", -0.4, -6.2, -2.8, 0.8, 5.2, 0.3)
    chest.box("amethyst", -0.9, -5.0, -3.0, 1.8, 1.8, 0.5)                      # heart stone
    P["chest"] = chest
    neck = chest.add(Part("neck", (0, -6.5, -0.2), (0, 0, 0)))
    neck.box("skin", -1.0, -1.8, -1.0, 2.0, 2.0, 2.0)
    P["neck"] = neck
    head = neck.add(Part("head", (0, -1.6, 0), (0, 0, 0)))
    head.box("skin", -2.4, -5.8, -2.8, 4.8, 5.8, 5.2)                          # narrow, long head
    head.box("skin", -1.6, -1.0, -3.2, 3.2, 1.2, 1.2)                          # pointed chin
    head.box("skin_dark", -2.5, -3.9, -2.95, 5.0, 0.5, 0.3)                    # brow shadow
    head.box("eye", -2.0, -3.4, -2.9, 1.4, 0.6, 0.2)                           # amber, slanted thin
    head.box("eye", 0.6, -3.4, -2.9, 1.4, 0.6, 0.2, True)
    head.box("skin", -0.4, -3.2, -3.3, 0.8, 1.6, 0.6)                          # fine nose
    head.box("hair", -2.6, -6.2, -2.4, 5.2, 1.6, 5.4)                          # hair over the crown
    head.box("hair", -2.7, -5.0, 0.0, 5.4, 4.6, 3.0)                           # back of the head
    P["head"] = head
    for side, s in (("left", 1), ("right", -1)):
        m = side == "right"
        ear = head.add(Part(f"{side}_ear", (s * 2.3, -3.2, 0.2), (0.45, s * 0.55, 0)))
        ear.box("skin", -0.3, -0.8, 0, 0.6, 1.6, 4.4, m)                         # long, swept back and up
        ear.box("skin", -0.25, -1.4, 3.0, 0.5, 0.8, 1.8, m)
    hair = head.add(Part("hair", (0, -3.0, 2.8), (0.12, 0, 0)))                # long hair down the back
    hair.box("hair", -2.4, 0, -0.6, 4.8, 5.0, 1.2)
    hair2 = hair.add(Part("hair_2", (0, 4.8, 0), (0.05, 0, 0)))
    hair2.box("hair", -2.0, 0, -0.6, 4.0, 4.0, 1.2)

    for side, s in (("left", 1), ("right", -1)):
        m = side == "right"
        arm = chest.add(Part(f"{side}_arm", (s * 4.6, -5.5, 0), (0, 0, s * -0.06)))
        arm.box("cloth", -1.2, -1.2, -1.3, 2.4, 6.2, 2.6, m)
        fore = arm.add(Part(f"{side}_forearm", (0, 5.6, 0), (-0.12, 0, 0)))
        fore.box("skin", -1.0, 0, -1.1, 2.0, 5.0, 2.2, m)
        fore.box("bark", -1.3, 0.6, -1.4, 2.6, 3.4, 2.8, m)                      # bark bracer
        hand = fore.add(Part(f"{side}_hand", (0, 5.0, 0), (0, 0, 0)))
        hand.box("skin", -0.9, 0, -1.0, 1.8, 2.4, 2.0, m)
        hand.box("skin", -0.8, 2.2, -0.9, 1.6, 1.0, 1.8, m)                      # long fingers
        P[f"{side}_arm"], P[f"{side}_forearm"], P[f"{side}_hand"] = arm, fore, hand
    return P


def build(v: str) -> Part:
    P = body(v)
    chest, head, hips = P["chest"], P["head"], P["hips"]
    rh, lh = P["right_hand"], P["left_hand"]

    if v == "dusk_blade":
        head.box("cloth_dark", -2.5, -2.6, -3.1, 5.0, 2.0, 0.5)                   # half mask
        pd = P["left_arm"].add(Part("left_pauldron", (0.4, -1.0, 0), (0, 0, 0.2)))
        pd.box("bark", -1.6, -1.4, -1.8, 3.4, 2.4, 3.6)
        pd.add(Part("pauldron_crystal", (1.0, -1.2, 0), (0.2, 0, 0.5))).box("amethyst", -0.5, -2.2, -0.5, 1.0, 2.2, 1.0)
        cloak = chest.add(Part("cloak", (0, -6.2, 2.2), (0.08, 0, 0)))
        cloak.box("cloth_dark", -3.8, 0, -0.3, 7.6, 8.0, 0.6)
        cloak2 = cloak.add(Part("cloak_2", (0, 7.8, 0), (0.05, 0, 0)))
        cloak2.box("cloth_dark", -3.6, 0, -0.3, 7.2, 7.0, 0.6)
        w = rh.add(Part("weapon", (0, 1.4, 0), (0.6, 0, 0)))
        w.box("leather", -0.5, -0.5, -1.0, 1.0, 1.0, 2.6)
        w.box("bark_dark", -1.0, -0.6, -1.6, 2.0, 1.2, 0.6)                       # guard
        w.box("metal", -0.25, -0.6, -11.0, 0.5, 1.2, 9.4)
        w.box("amethyst", -0.3, 0.6, -10.6, 0.6, 0.5, 8.6)                       # glowing edge
        tip = w.add(Part("weapon_tip", (0, 0, -11.0), (-0.35, 0, 0)))            # the curve
        tip.box("metal", -0.25, -0.6, -3.6, 0.5, 1.2, 3.6)
        tip.box("amethyst", -0.3, 0.6, -3.4, 0.6, 0.4, 3.0)

    elif v == "dusk_archer":
        hood = head.add(Part("hood", (0, -3.0, 0.4), (0, 0, 0)))
        hood.box("cloth", -2.9, -3.6, -3.0, 5.8, 4.6, 6.0)
        hood.box("cloth_dark", -2.9, 1.0, -1.0, 5.8, 2.0, 4.0)
        q = chest.add(Part("quiver", (1.6, -4.0, 2.4), (0.2, 0, -0.45)))
        q.box("leather", -1.1, -3.0, -0.8, 2.2, 8.0, 1.8)
        for i, x in enumerate((-0.6, 0.0, 0.6)):
            q.box("wood", x - 0.15, -5.0 + i * 0.4, -0.2, 0.3, 2.2, 0.3)          # arrow shafts
            q.box("amethyst", x - 0.3, -5.6 + i * 0.4, -0.35, 0.6, 0.8, 0.6)      # fletching crystals
        bow = lh.add(Part("bow", (0, 1.4, -0.2), (0, 0, 0)))                     # held upright in the left fist
        bow.box("leather", -0.5, -1.2, -0.5, 1.0, 2.4, 1.0)
        for k, sgn in (("upper", -1), ("lower", 1)):
            limb = bow.add(Part(f"bow_{k}", (0, sgn * 1.0, 0), (sgn * 0.18, 0, 0)))
            limb.box("wood", -0.4, -7.0 if sgn < 0 else 0, -0.4, 0.8, 7.0, 0.8)
            tip = limb.add(Part(f"bow_{k}_tip", (0, sgn * 6.8, 0), (sgn * -0.6, 0, 0)))
            tip.box("wood", -0.3, -2.4 if sgn < 0 else 0, -0.3, 0.6, 2.4, 0.6)
            tip.box("amethyst", -0.45, -3.0 if sgn < 0 else 2.0, -0.45, 0.9, 1.0, 0.9)
        bow.box("hair", -0.1, -9.5, 1.6, 0.2, 19.0, 0.2)                          # string
        P["right_hand"].box("leather", -1.0, 0.4, -1.1, 2.0, 1.4, 2.2, True)      # draw glove

    elif v == "hexweaver":
        circ = head.add(Part("circlet", (0, -5.4, 0), (0.1, 0, 0)))
        circ.box("bark", -2.7, -0.4, -3.0, 5.4, 0.8, 5.6)
        for i, (x, rz) in enumerate(((-1.6, -0.5), (0.0, 0.0), (1.6, 0.5))):
            t = circ.add(Part(f"twig_{i}", (x, -0.3, -2.6), (-0.3, 0, rz)))
            t.box("bark_dark", -0.3, -2.6 + abs(x) * 0.4, -0.3, 0.6, 2.6 - abs(x) * 0.4, 0.6)
        circ.box("amethyst", -0.5, -1.0, -3.3, 1.0, 1.0, 0.5)
        for nm, z, sgn in (("robe_front", -2.1, -1), ("robe_back", 2.1, 1)):
            r = hips.add(Part(nm, (0, 1.6, z), (sgn * 0.06, 0, 0)))
            r.box("cloth", -3.4, 0, -0.4, 6.8, 6.0, 0.8)
            r2 = r.add(Part(nm + "_2", (0, 5.8, 0), (sgn * 0.04, 0, 0)))
            r2.box("cloth_dark", -3.2, 0, -0.4, 6.4, 5.0, 0.8)
            r2.box("amethyst", -2.8, 4.0, sgn * 0.45 - 0.1, 5.6, 0.4, 0.2)        # glowing hem runes
        for side, s in (("left", 1), ("right", -1)):
            sl = P[f"{side}_forearm"].add(Part(f"{side}_sleeve", (0, 0.5, 0), (0, 0, 0)))
            sl.box("cloth", -1.6, 0, -1.6, 3.2, 4.4, 3.2, side == "right")        # wide sleeves
        f = lh.add(Part("focus", (0, 3.6, -1.6), (0, 0, 0)))                     # floats over the palm
        f.box("amethyst", -0.9, -1.4, -0.9, 1.8, 2.8, 1.8)
        f.add(Part("focus_facet", (0, 0, 0), (0, 0.785, 0))).box("amethyst", -0.7, -0.9, -0.7, 1.4, 1.8, 1.4)

    elif v == "duskborn_spellblade":
        head.box("cloth_dark", -2.6, -1.4, -3.0, 5.2, 1.6, 2.4)                   # high collar up to the jaw
        head.box("bark", -2.6, -5.9, -2.9, 5.2, 0.7, 0.4)                         # bark brow band
        head.box("amethyst", -0.4, -6.0, -3.1, 0.8, 0.8, 0.3)                     # band stone
        chest.box("cloth_dark", -1.6, -6.4, -2.9, 3.2, 6.2, 0.4)                  # front panel over the cuirass
        chest.box("amethyst", -0.25, -5.8, -3.05, 0.5, 4.6, 0.2)                  # rune line down the panel
        hips.box("cloth", -3.7, -0.6, -2.4, 7.4, 0.8, 4.8)                        # sash
        sash = hips.add(Part("sash_tail", (-2.6, 0.2, -2.3), (0.05, 0, 0.2)))
        sash.box("cloth", -0.6, 0, -0.2, 1.2, 5.0, 0.4)
        for side, s in (("left", 1), ("right", -1)):                             # split mantle, one flap per shoulder
            m = side == "right"
            pd = P[f"{side}_arm"].add(Part(f"{side}_mantle", (s * 0.2, -1.3, 0), (0, 0, s * 0.15)))
            pd.box("cloth_dark", -1.7, -0.6, -1.8, 3.4, 3.6, 3.6, m)
            pd.box("bark", -1.5, -0.9, -1.6, 3.0, 0.8, 3.2, m)
        cloak = chest.add(Part("cloak", (0, -6.2, 2.2), (0.08, 0, 0)))
        cloak.box("cloth_dark", -3.6, 0, -0.3, 7.2, 6.4, 0.6)
        cloak2 = cloak.add(Part("cloak_2", (0, 6.2, 0), (0.05, 0, 0)))
        cloak2.box("cloth", -3.2, 0, -0.3, 6.4, 4.6, 0.6)
        cloak2.box("amethyst", -3.0, 4.0, -0.4, 6.0, 0.4, 0.2)                    # glowing hem
        lf = P["left_forearm"]
        lf.box("bark", -1.4, 0.4, -1.5, 2.8, 4.0, 3.0, False)                    # rune bracer on the casting arm
        lf.box("amethyst", -1.5, 1.0, -1.0, 0.2, 2.8, 2.0, False)
        lf.box("amethyst", -0.9, 1.2, -1.6, 1.8, 0.4, 0.2, False)
        lf.box("amethyst", -0.9, 2.6, -1.6, 1.8, 0.4, 0.2, False)
        f = lh.add(Part("focus", (0, 3.0, -1.4), (0, 0, 0)))                     # small hex shard over the palm
        f.box("amethyst", -0.5, -0.9, -0.5, 1.0, 1.8, 1.0)
        f.add(Part("focus_facet", (0, 0, 0), (0, 0.785, 0))).box("amethyst", -0.4, -0.6, -0.4, 0.8, 1.2, 0.8)
        # straight duelling sword with a rune fuller, a ring guard and a crystal pommel
        w = rh.add(Part("weapon", (0, 1.4, 0), (0.6, 0, 0)))
        w.box("leather", -0.45, -0.45, -1.0, 0.9, 0.9, 2.6)
        w.box("amethyst", -0.5, -0.5, 1.6, 1.0, 1.0, 1.0)                        # pommel stone
        w.box("bark_dark", -1.4, -0.5, -1.5, 2.8, 1.0, 0.5)                      # cross guard
        w.box("bark", -0.6, -0.9, -1.6, 1.2, 1.8, 0.7)
        w.box("metal", -0.25, -0.7, -13.0, 0.5, 1.4, 11.4)                      # blade
        w.box("amethyst", -0.3, -0.25, -12.4, 0.6, 0.5, 10.4)                   # glowing fuller
        tip = w.add(Part("weapon_tip", (0, 0, -13.0), (0, 0, 0)))
        tip.box("metal", -0.2, -0.45, -1.6, 0.4, 0.9, 1.6)

    elif v == "dusk_warden":
        chest.box("bark", -4.6, -6.8, -2.9, 9.2, 6.4, 5.8)                       # heavy plate over everything
        chest.box("bark_dark", -4.8, -1.2, -3.0, 9.6, 1.2, 6.0)
        P["torso"].box("bark", -3.4, -5.0, -2.3, 6.8, 4.4, 4.6)
        hips.box("bark", -3.8, 1.0, -2.4, 7.6, 3.0, 0.8)                         # tassets
        hips.box("bark", -3.8, 1.0, 1.6, 7.6, 3.0, 0.8)
        for side, s in (("left", 1), ("right", -1)):
            m = side == "right"
            pd = P[f"{side}_arm"].add(Part(f"{side}_pauldron", (s * 0.4, -1.2, 0), (0, 0, s * 0.25)))
            pd.box("bark", -2.2, -1.6, -2.2, 4.4, 2.8, 4.4, m)
            for i, (x, z, rx, rz, h) in enumerate(((s * 0.8, -0.8, -0.2, s * 0.4, 3.0), (s * 1.4, 1.0, 0.3, s * 0.7, 2.2))):
                pd.add(Part(f"{side}_crystal_{i}", (x, -1.4, z), (rx, 0, rz))).box("amethyst", -0.6, -h, -0.6, 1.2, h, 1.2, m)
            P[f"{side}_forearm"].box("bark", -1.5, 0.2, -1.6, 3.0, 4.4, 3.2, m)
            P[f"{side}_shin"].box("bark", -1.6, 0.2, -1.8, 3.2, 5.0, 3.6, m)
        helm = head.add(Part("helm", (0, -3.0, 0), (0, 0, 0)))
        helm.box("bark", -2.8, -3.4, -3.1, 5.6, 5.0, 5.8)
        helm.box("bark_dark", -2.9, -0.4, -3.3, 5.8, 0.6, 0.4)                   # visor slit edge
        crest = helm.add(Part("crest", (0, -3.4, -0.5), (-0.25, 0, 0)))
        crest.box("amethyst", -0.4, -3.0, -1.6, 0.8, 3.0, 3.2)
        crest.box("amethyst", -0.3, -4.2, -0.6, 0.6, 1.2, 1.6)
        cl = chest.add(Part("cloak", (0, -6.6, 3.0), (0.1, 0, 0)))
        cl.box("cloth", -4.2, 0, -0.3, 8.4, 9.0, 0.6)
        cl2 = cl.add(Part("cloak_2", (0, 8.8, 0), (0.05, 0, 0)))
        cl2.box("cloth_dark", -4.0, 0, -0.3, 8.0, 6.0, 0.6)
        # two-handed glaive: long bark haft, a broad crystal blade at the front
        w = rh.add(Part("weapon", (0, 1.4, 0), (0.35, 0, 0)))
        w.box("bark_dark", -0.5, -0.5, -14.0, 1.0, 1.0, 20.0)
        w.box("leather", -0.6, -0.6, -1.5, 1.2, 1.2, 3.0)
        w.box("bark", -1.0, -1.0, -14.6, 2.0, 2.0, 1.6)                         # socket
        w.box("amethyst", -0.3, -1.6, -22.0, 0.6, 3.2, 7.6)                     # crystal blade
        w.box("amethyst", -0.25, -1.0, -23.6, 0.5, 2.0, 1.8)
        w.box("bark", -0.6, -0.6, 6.0, 1.2, 1.2, 1.2)                           # butt cap
    return P["root"]


def fit(root: Part, target_px: float):
    tr = world_transforms(root, {})
    skip = ("weapon", "bow", "quiver", "focus", "crest", "twig", "cloak", "hair", "sash")
    top = min(point(tr, p.name, (b.x, b.y, b.z))[1] for p in root.walk()
              if p.name in tr and not p.name.startswith(skip) for b in p.boxes)
    k = target_px / (24.0 - top)
    for p in root.walk():
        px, py, pz = p.pivot
        p.pivot = (round(px * k, 2), round(24.0 + (py - 24.0) * k, 2) if p in root.children else round(py * k, 2),
                   round(pz * k, 2))
        for b in p.boxes:
            b.x, b.y, b.z, b.w, b.h, b.d = (round(c * k, 2) for c in (b.x, b.y, b.z, b.w, b.h, b.d))
    return k


def paint(root: Part, tw: int, th: int, seed: int):
    rng = random.Random(seed)
    img = np.zeros((th, tw, 4), np.uint8)
    glow = np.zeros((th, tw, 4), np.uint8)
    groove = {u: rng.random() for u in range(tw)}

    def lerp(a, b, t):
        t = max(0.0, min(1.0, t))
        return tuple(a[i] + (b[i] - a[i]) * t for i in range(3))

    for part in root.walk():
        for b in part.boxes:
            base, hi, lo = PAL[b.mat]
            for fname, (u0, v0, u1, v1) in face_regions(b).items():
                iu0, iv0 = int(math.floor(u0)), int(math.floor(v0))
                iu1, iv1 = max(iu0 + 1, int(math.ceil(u1))), max(iv0 + 1, int(math.ceil(v1)))
                fw, fh = iu1 - iu0, iv1 - iv0
                side = fname in ("west", "east", "north", "south")
                for y in range(iv0, iv1):
                    for x in range(iu0, iu1):
                        fx, fy = (x - iu0) / max(1, fw - 1), (y - iv0) / max(1, fh - 1)
                        edge = x in (iu0, iu1 - 1) or y in (iv0, iv1 - 1)
                        if b.mat in ("bark", "bark_dark"):
                            g = groove[x]
                            c = lo if g < 0.2 else hi if g > 0.88 else base       # stony bark grain
                            if (x * 5 + y * 3) % 19 == 0:
                                c = PAL["amethyst"][2]                            # amethyst seams in the cracks
                                glow[y, x] = (90, 40, 140, 255)
                            if edge:
                                c = lerp(c, lo, 0.4)
                        elif b.mat in ("amethyst", "eye"):
                            c = hi if (fy < 0.35 or rng.random() < 0.25) else base
                            glow[y, x] = (*[int(q) for q in c], 255)
                        elif b.mat == "hair":
                            c = hi if (x * 3) % 4 == 0 else base if (x * 3) % 4 != 3 else lo
                            if side:
                                c = lerp(c, lo, fy * 0.4)
                        elif b.mat.startswith("cloth"):
                            c = lerp(base, lo, fy * 0.5) if side else base
                            if (y - iv0) % 4 == 3:
                                c = lerp(c, lo, 0.3)                              # folds
                            if edge and b.mat == "cloth":
                                c = lerp(c, PAL["amethyst"][2], 0.35)             # trim
                        elif b.mat.startswith("skin"):
                            c = lerp(hi, base, fy) if side else base
                            if rng.random() < 0.04:
                                c = lerp(c, lo, 0.3)
                        else:
                            c = lerp(hi, lo, fy * 0.7) if side else hi
                            if edge:
                                c = lerp(c, lo, 0.3)
                        c = tuple(q + rng.uniform(-3, 3) for q in c)
                        if 0 <= x < tw and 0 <= y < th:
                            img[y, x] = (*[int(max(0, min(255, q))) for q in c], 255)
    return Image.fromarray(img, "RGBA"), Image.fromarray(glow, "RGBA")


def write_java(v: str, root: Part, tw: int, th: int):
    layer = java_layer(root, tw, th)
    src = JAVA.read_text()
    tag_a, tag_b = f"// GENERATED-START {v}", f"// GENERATED-END {v}"
    a, b = src.index(tag_a), src.index(tag_b)
    JAVA.write_text(src[:a] + f"{tag_a} (tools/mobs/duskborn.py)\n" + layer + "\n        " + src[b:])


def main():
    out = None
    if "--preview" in sys.argv:
        out = Path(sys.argv[sys.argv.index("--preview") + 1])
        out.mkdir(parents=True, exist_ok=True)
    tiles = []
    for i, (v, (blocks, (tw, th))) in enumerate(BUILDS.items()):
        root = build(v)
        k = fit(root, blocks * 16.0)
        rows = pack(root, tw, th)
        tex, glow = paint(root, tw, th, 80 + i)
        tex.save(TEXDIR / f"{v}.png")
        glow.save(TEXDIR / f"{v}_glow.png")
        write_java(v, root, tw, th)
        tr = world_transforms(root, {})
        print(f"{v}: scale {k:.3f}, uv rows {rows}/{th}, sole y={point(tr, 'left_foot', (0, 1.4 * k, 0))[1]:.2f}")
        if out:
            for view in ((30, 8), (200, 10)):
                tiles.append(render(root, tex, {}, view=view, size=(300, 520), scale=12.0,
                                    center=np.array([0, 24 - 1.15 * 16, 0], float)))
    if out:
        sheet = Image.new("RGB", (300 * len(tiles), 520))
        for i, t in enumerate(tiles):
            sheet.paste(t, (i * 300, 0))
        sheet.save(out / "duskborn.png")


if __name__ == "__main__":
    main()
