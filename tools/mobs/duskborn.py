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
    "socket": ((26, 20, 30), (40, 32, 46), (12, 9, 15)),
    "metal": ((120, 116, 124), (156, 152, 160), (74, 70, 80)),
}
GLOWS = {"amethyst", "eye"}


def named(p: Part, name, at, rot=(0, 0, 0)) -> Part:
    return p.add(Part(name, at, rot))


def bark_plate(p, s, x, y, z, w, h, d, n=3, front=True, vein=True):
    """A plate of petrified bark: overlapping ridges of uneven length, one amethyst seam between them."""
    sb(p, "bark_dark", s, x, y, z, w, h, d)
    for i in range(n):
        f = kid(p, (0, 0, 0))
        ww = w / n
        o = 0.12 * ((i * 5) % 3)
        zz = z - 0.35 if front else z + d - 0.25
        sb(f, "bark", s, x + i * ww + 0.05, y - 0.2 + o * 1.5, zz, ww - 0.12, h + 0.3 - o * 2, 0.6)
    if vein:
        kid(p, (s * (x + w * 0.62), y + h * 0.2, z - 0.42 if front else z + d + 0.1), (0, 0, s * 0.3)).box("amethyst", -0.09, 0, -0.08, 0.18, h * 0.6, 0.25)


def body(v: str) -> dict:
    heavy = v == "dusk_warden"
    P = {}
    root = Part("root")
    P["root"] = root
    hips = named(root, "hips", (0, 9.8, 0))
    hips.box("cloth", -3.2, -1.5, -1.9, 6.4, 3.3, 3.8)
    A.belt(hips, "leather", "metal", 7.0, 4.3, -1.8, 1.1)
    hips.box("amethyst", -0.5, -1.75, -2.85, 1.0, 1.0, 0.4)
    kid(hips, (0, -1.0, 0), (0, 0, 0.12)).box("leather", -3.6, -0.3, -2.3, 7.2, 0.6, 4.6)      # second belt, slung low
    hips.box("leather", 2.2, -0.4, -2.9, 1.5, 1.9, 1.0)
    hips.box("metal", 2.7, 0.2, -3.05, 0.5, 0.5, 0.3)
    P["hips"] = hips
    if v != "hexweaver":                                                       # tunic skirts, split at the sides
        for z, rx in ((-2.0, -0.08), (2.0, 0.08)):
            A.drape(hips, "cloth", 6.2, 4.4, 4, at=(0, 0.6, z), rx=rx, alt="cloth_dark", t=0.4, rag=0.1, fold=0.3)
        for s in (1, -1):
            A.drape(hips, "cloth_dark", 3.4, 3.6, 2, at=(s * 3.2, 0.6, 0), face=math.pi / 2, rx=0.1 * s, t=0.4, rag=0.15)
    for side, s in (("left", 1), ("right", -1)):
        th = named(hips, f"{side}_thigh", (s * 1.8, 1.4, 0), (-0.04, 0, s * -0.03))
        A.limb(th, "cloth", 6.6, 3.1, 2.4, 3.3, 2.7, s, y=-0.5)
        for i in range(2):
            kid(th, (0, 2.6 + i * 1.3, 0), (0.06, 0, s * 0.1)).box("leather", -1.6, -0.25, -1.7, 3.2, 0.5, 3.4, s < 0)
        sh = named(th, f"{side}_shin", (0, 6.2, 0), (0.08, 0, 0))
        A.limb(sh, "cloth_dark", 5.4, 2.6, 2.0, 2.8, 2.2, s)
        bark_plate(sh, s, -1.45, 0.6, -1.75, 2.9, 4.2, 0.8, 3)                      # bark greave and knee
        kid(sh, (0, 0.1, -1.6), (0.3, 0, 0)).box("bark", -1.2, -1.2, -0.6, 2.4, 1.9, 1.0, s < 0)
        A.shard(sh, "bark", (0, -0.6, -2.0), (0.5, 0, 0), 0.8, 1.8)
        for y in (1.4, 3.4):
            sh.box("leather", -1.5, y, -1.5, 3.0, 0.5, 3.1, s < 0)
        ft = named(sh, f"{side}_foot", (0, 5.2, 0), (-0.04, 0, 0))
        A.boot(ft, s, 2.7, 3.8, "leather", "bark_dark", h=1.9, y=1.4)
        ft.box("leather", -0.8, 0.5, -3.5, 1.6, 0.9, 1.0, s < 0)
        kid(ft, (0, 0.6, -3.4), (-0.5, 0, 0)).box("bark_dark", -0.4, -0.2, -1.0, 0.8, 0.6, 1.2, s < 0)    # curled toe
        P[f"{side}_thigh"], P[f"{side}_shin"], P[f"{side}_foot"] = th, sh, ft

    torso = named(hips, "torso", (0, -1.5, 0), (0.02, 0, 0))
    torso.box("cloth", -2.9, -5.0, -1.7, 5.8, 5.2, 3.4)
    for i in range(3):                                                         # laced waist
        torso.box("leather", -3.05, -4.2 + i * 1.4, -1.9, 6.1, 0.8, 3.8)
        kid(torso, (0, -3.8 + i * 1.4, -2.0), (0, 0, 0.6)).box("hair", -0.5, -0.1, -0.1, 1.0, 0.2, 0.3)
    P["torso"] = torso
    chest = named(torso, "chest", (0, -5.0, 0))
    chest.box("cloth", -3.6, -6.4, -2.0, 7.2, 6.5, 4.0)
    for s in (1, -1):                                                          # petrified bark cuirass, grown in plates
        q = kid(chest, (0, -6.1, -2.1), (0.04, s * -0.12, 0))
        bark_plate(q, s, 0.2, 0, -0.6, 3.5, 3.4, 1.0, 3)
        q = kid(chest, (0, -3.0, -2.0), (-0.05, s * -0.10, 0))
        bark_plate(q, s, 0.2, 0, -0.5, 3.0, 2.8, 0.8, 3, vein=False)
        bark_plate(kid(chest, (0, -6.0, 1.6), (0, s * 0.08, 0)), s, 0.2, 0, 0, 3.3, 4.8, 0.7, 3, front=False, vein=False)
        sb(chest, "leather", s, 3.3, -4.6, -1.8, 0.5, 0.7, 3.8)
        sb(chest, "leather", s, 3.2, -2.4, -1.8, 0.5, 0.7, 3.8)
        kid(chest, (s * 1.4, -6.5, 0), (0, 0, s * 0.3)).box("cloth_dark", -1.4, -0.9, -1.7, 2.8, 1.3, 3.5, s < 0)
    kid(chest, (0, -4.2, -3.0), (0, 0, 0.78)).box("bark_dark", -1.1, -1.1, -0.3, 2.2, 2.2, 0.7)
    kid(chest, (0, -4.2, -3.2), (0, 0, 0.78)).box("amethyst", -0.7, -0.7, -0.4, 1.4, 1.4, 0.8)      # heart stone
    P["chest"] = chest
    neck = named(chest, "neck", (0, -6.5, -0.2))
    neck.box("skin", -0.95, -1.8, -0.95, 1.9, 2.2, 1.9)
    P["neck"] = neck
    head = named(neck, "head", (0, -1.6, 0))
    head.box("skin", -2.3, -5.6, -2.4, 4.6, 4.4, 4.8)                             # narrow, long head
    head.box("skin", -1.8, -1.6, -2.4, 3.6, 1.2, 3.4)
    head.box("skin", -1.0, -0.6, -2.7, 2.0, 0.9, 1.6)                             # pointed chin
    A.human_face(head, {"skin": "skin", "dark": "skin_dark", "socket": "socket", "eye": "eye", "lip": "skin_dark"}, 4.6, 5.6, 4.8,
                 eye_y=0.57, eye_w=1.15, eye_h=0.55, nose=0.62, gaunt=True, tilt=0.30, mouth=v != "dusk_blade")
    for s in (1, -1):                                                          # dark tear lines of the turning
        kid(head, (s * 1.1, -2.6, -2.55), (0, 0, s * 0.06)).box("amethyst", -0.08, 0, -0.1, 0.16, 1.5, 0.3)
    P["head"] = head
    if not heavy:
        for i in range(5):                                                      # hair combed back from a parting
            o = i - 2
            q = kid(head, (o * 0.95, -5.6 + abs(o) * 0.12, -2.4), (0, 0, o * 0.10))
            q.box("hair", -0.55, -0.5, -0.1, 1.1, 0.8, 5.2)
            lock(head, "hair", (o * 0.95, -5.7, 2.2), (0.25, 0, -o * 0.05), 1.15, 5.6, 0.8)
        for s in (1, -1):
            for i in range(3):
                lock(head, "hair", (s * 2.35, -5.2 + i * 0.3, -0.9 + i * 1.3), (0.10 + i * 0.1, 0, s * -0.08), 0.6, 5.6 + i * 0.3, 1.4)
            lock(head, "hair", (s * 1.9, -5.5, -2.4), (-0.05, 0, s * -0.16), 0.7, 4.6, 0.5)       # strands framing the face
        head.box("hair", -2.3, -5.2, 1.6, 4.6, 4.6, 1.2)
    for side, s in (("left", 1), ("right", -1)):
        ear = named(head, f"{side}_ear", (s * 2.2, -3.2, 0.2), (0.45, s * 0.55, 0))
        for i in range(3):                                                      # long ear, ribbed, with rings
            q = kid(ear, (0, 0.2 - i * 0.1, 0), (-0.16 + i * 0.16, 0, 0))
            q.box("skin", -0.28, -0.55, 0, 0.56, 1.0, 4.2 - abs(i - 1) * 0.8, s < 0)
        ear.box("skin", -0.22, -0.55, 3.8, 0.44, 0.7, 1.3, s < 0)
        ear.box("skin", -0.16, -0.5, 4.8, 0.32, 0.4, 0.8, s < 0)
        sb(ear, "skin_dark", s, 0.2, -0.3, 0.4, 0.2, 0.7, 2.6)
        ear.box("metal", -0.4, 0.3, 1.4, 0.8, 0.7, 0.3, s < 0)
        ear.box("amethyst", -0.4, 0.4, 2.2, 0.8, 0.6, 0.3, s < 0)
    hair = named(head, "hair", (0, -3.0, 2.8), (0.12, 0, 0))                     # long hair down the back
    hair2 = named(hair, "hair_2", (0, 4.8, 0), (0.05, 0, 0))
    for i in range(4):
        o = i - 1.5
        lock(hair, "hair", (o * 1.15, 0, 0.1 * (i % 2)), (0.02 * (i % 2), 0, -o * 0.03), 1.3, 6.2, 0.9)
        lock(hair2, "hair", (o * 0.95, -0.6, 0.1 * (i % 2)), (0.03, 0, -o * 0.03), 1.1, 5.2 - abs(o) * 0.6, 0.7)
    hair2.box("bark_dark", -1.9, 0.6, -0.5, 3.8, 0.5, 1.1)                       # hair clasp

    for side, s in (("left", 1), ("right", -1)):
        arm = named(chest, f"{side}_arm", (s * 4.6, -5.5, 0), (0, 0, s * -0.06))
        arm.box("cloth", -1.25, -1.2, -1.4, 2.5, 2.0, 2.8, s < 0)
        A.limb(arm, "cloth", 5.4, 2.3, 1.9, 2.5, 2.1, s, y=0.4)
        for i in range(2):
            kid(arm, (0, 1.6 + i * 1.6, 0), (0.08, 0, s * 0.14)).box("cloth_dark", -1.3, -0.3, -1.4, 2.6, 0.6, 2.8, s < 0)
        fore = named(arm, f"{side}_forearm", (0, 5.6, 0), (-0.12, 0, 0))
        A.limb(fore, "skin", 5.0, 2.0, 1.5, 2.2, 1.6, s)
        fore.box("bark_dark", -1.05, 0.5, -1.15, 2.1, 3.6, 2.3, s < 0)               # bark bracer
        sb(kid(fore, (0, 0, 0)), "bark", s, 0.8, 0.2, -1.0, 0.7, 4.2, 2.0)
        fore.box("bark", -0.9, 0.4, -1.5, 1.8, 3.8, 0.6, s < 0)
        fore.box("amethyst", -0.12, 1.0, -1.65, 0.24, 2.4, 0.3, s < 0)
        for y in (0.9, 3.0):
            fore.box("leather", -1.2, y, -1.3, 2.5, 0.4, 2.6, s < 0)
        hand = named(fore, f"{side}_hand", (0, 5.0, 0))
        if side == "right" and v in ("dusk_blade", "dusk_warden", "duskborn_spellblade") or side == "left" and v == "dusk_archer":
            A.fist(hand, s, 1.9, "skin", "skin_dark", y=0, h=2.4)
        else:
            A.hand(hand, s, 1.8, "skin", "skin_dark", fingers=4, fl=2.2, palm=1.3, y=0, claw=0.5, curl=0.25, splay=0.10)
        P[f"{side}_arm"], P[f"{side}_forearm"], P[f"{side}_hand"] = arm, fore, hand
    return P


def cloak_pair(chest, at, w, l1, l2, mats, hem=None, collar=None):
    """A pleated cloak in two moving panels with a torn or runed hem and a collar of stiff folds."""
    cl = named(chest, "cloak", at, (0.08, 0, 0))
    A.drape(cl, mats[0], w, l1 + 0.6, 6, rx=0.0, alt=mats[1], t=0.5, fold=0.45)
    cl2 = named(cl, "cloak_2", (0, l1, 0), (0.05, 0, 0))
    A.drape(cl2, mats[0], w * 1.04, l2, 6, rx=0.0, alt=mats[1], t=0.5, fold=0.45, rag=0.0 if hem else 0.4, hem=hem, flare=0.1)
    if collar:
        for i in range(7):
            a = 1.1 + i * (2 * math.pi - 2.2) / 6
            kid(chest, (math.sin(a) * 2.3, -6.3, 0.2 - math.cos(a) * 2.0), (math.cos(a) * -0.3, -a, 0)).box(collar, -0.9, -2.2, -0.25, 1.8, 2.8, 0.5)
    return cl, cl2


def crystals(p, at, n, h, w=0.9, spread=0.35, lean=0.0, seed=1):
    """A cluster of amethyst: one tall shard and smaller ones leaning away from it."""
    q = kid(p, at, (lean, 0, 0))
    for i in range(n):
        a = i * 2.4 + seed
        k = 1.0 if i == 0 else 0.45 + 0.12 * (i % 3)
        r = 0 if i == 0 else w * 0.8
        A.shard(q, "amethyst", (math.sin(a) * r, 0.2, math.cos(a) * r), (math.cos(a) * -spread * (i > 0), 0, math.sin(a) * spread * (i > 0)), w * (1.0 if i == 0 else 0.7), h * k)
    return q


def build(v: str) -> Part:
    P = body(v)
    chest, head, hips = P["chest"], P["head"], P["hips"]
    rh, lh = P["right_hand"], P["left_hand"]

    if v == "dusk_blade":
        for i in range(3):                                                      # half mask of bark strips over a dark cloth
            head.box("cloth_dark" if i == 2 else "bark", -2.0 + i * 0.25, -2.0 + i * 0.75, -2.95 - 0.12 * i, 4.0 - i * 0.5, 0.9, 1.0)
        for s in (1, -1):
            sb(head, "cloth_dark", s, 1.9, -2.2, -2.6, 0.6, 2.2, 4.4)
            kid(head, (s * 0.5, -1.6, -3.2), (0, 0, s * 0.5)).box("amethyst", -0.1, 0, -0.1, 0.2, 1.1, 0.3)
        kid(head, (0, -2.4, -2.9), (0.3, 0, 0)).box("bark", -0.6, 0, -0.5, 1.2, 1.6, 0.9)
        pd = named(P["left_arm"], "left_pauldron", (0.4, -1.0, 0), (0, 0, 0.2))
        A.pauldron(pd, 1, (0, 0, 0), 3.6, 4.0, "bark", "bark_dark", lames=3, tilt=0.15, h=1.1)
        crystals(named(pd, "pauldron_crystal", (1.0, -0.9, 0), (0.2, 0, 0.5)), (0, 0, 0), 4, 2.8, 0.9)
        cloak_pair(chest, (0, -6.2, 2.4), 7.6, 7.8, 7.0, ("cloth_dark", "cloth"), collar="cloth_dark")
        A.straps(chest, "leather", "metal", 7.4, 6.4, -6.2, -0.2)
        for i in range(3):                                                      # throwing spikes on the belt
            kid(hips, (-3.4, -1.0, -1.2 + i * 1.1), (0, 0, 0.12)).box("metal", -0.3, -0.6, -0.2, 0.4, 2.6, 0.4)
        w = named(rh, "weapon", (0, 1.4, 0), (0.6, 0, 0))
        w.box("leather", -0.45, -0.45, -1.2, 0.9, 0.9, 3.2)
        for z in (-0.7, 0.2, 1.1):
            w.box("bark_dark", -0.55, -0.55, z, 1.1, 1.1, 0.4)
        A.shard(w, "amethyst", (0, 0, 1.9), (-1.57, 0, 0), 0.8, 1.2)
        for s in (1, -1):
            kid(w, (0, s * 0.4, -1.5), (s * 0.5, 0, 0)).box("bark", -0.35, -0.5, -1.6, 0.7, 1.0, 1.9)
        for i in range(4):                                                      # blade in four lengths, already curving
            q = kid(w, (0, -0.05 * i * i, -1.8 - i * 2.35), (-0.03 * i, 0, 0))
            q.box("metal", -0.22, -0.7, -2.5, 0.44, 1.3 - i * 0.05, 2.7)
            q.box("amethyst", -0.14, 0.45 - i * 0.05, -2.5, 0.28, 0.5, 2.7)
            q.box("bark_dark", -0.3, -0.8, -2.2, 0.6, 0.35, 1.9)
        tip = named(w, "weapon_tip", (0, -0.4, -11.0), (-0.35, 0, 0))
        tip.box("metal", -0.2, -0.55, -1.9, 0.4, 1.1, 2.1)
        tip.box("amethyst", -0.14, 0.4, -1.8, 0.28, 0.4, 1.9)
        t2 = kid(tip, (0, -0.1, -1.7), (-0.3, 0, 0))
        t2.box("metal", -0.16, -0.4, -2.0, 0.32, 0.8, 2.2)
        t2.box("amethyst", -0.12, 0.2, -1.8, 0.24, 0.35, 1.6)

    elif v == "dusk_archer":
        hood = named(head, "hood", (0, -3.0, 0.4))
        for i in range(9):                                                      # hood of overlapping folds with a drooping peak
            a = -2.1 + i * 0.525
            q = kid(hood, (math.sin(a) * 2.5, 0.2 - math.cos(a) * 3.0, -2.6), (0, 0, a))
            q.box("cloth", -0.95, -0.6, -0.4, 1.9, 0.9, 3.0)
            q.box("cloth_dark" if i % 2 else "cloth", -0.85, -0.85, 1.6, 1.7, 0.9, 3.4)
            q.box("bark_dark", -0.95, -0.7, -0.6, 1.9, 0.35, 0.4)
        pk = kid(hood, (0, -2.6, 2.6), (0.5, 0, 0))
        pk.box("cloth", -1.6, -0.6, -0.4, 3.2, 1.6, 2.4)
        kid(pk, (0, 0.2, 1.8), (-0.5, 0, 0)).box("cloth_dark", -0.9, -0.5, 0, 1.8, 1.2, 2.2)
        A.drape(hood, "cloth", 5.4, 5.2, 4, at=(0, 0.2, 2.8), rx=0.1, alt="cloth_dark", rag=0.25)
        A.skirt(chest, "cloth", 7.6, 4.8, -6.6, 2.6, 4, lean=-0.25, alt="cloth_dark", rag=0.25)      # short shoulder cape
        q = named(chest, "quiver", (1.6, -4.0, 2.8), (0.2, 0, -0.45))
        q.box("leather", -1.0, -3.0, -0.8, 2.0, 8.0, 1.8)
        for y in (-3.2, 0.2, 4.4):
            q.box("bark_dark", -1.15, y, -0.95, 2.3, 0.7, 2.1)
        bark_plate(q, 1, -0.9, -2.2, 0.6, 1.8, 6.2, 0.5, 2, front=False)
        for i in range(6):
            x, z = -0.65 + (i % 3) * 0.65, -0.35 + (i // 3) * 0.7
            sh = kid(q, (x, -3.0, z), (0.05 * (i // 3), 0, 0.06 * (i % 3 - 1)))
            sh.box("wood", -0.12, -2.4 - (i % 2) * 0.5, -0.12, 0.24, 2.6, 0.24)
            for a in (0, 1.57):
                kid(sh, (0, -1.6 - (i % 2) * 0.5, 0), (0, a, 0)).box("amethyst" if i % 2 else "hair", -0.45, -0.9, -0.06, 0.9, 1.3, 0.12)
        A.straps(chest, "leather", "metal", 7.2, 6.2, -6.0, 0.0, s=-1)
        bow = named(lh, "bow", (0, 1.4, -0.2))                                   # held upright in the left fist
        bow.box("leather", -0.5, -1.3, -0.5, 1.0, 2.6, 1.0)
        for y in (-0.9, 0.0, 0.8):
            bow.box("bark_dark", -0.6, y, -0.6, 1.2, 0.35, 1.2)
        for k, sgn in (("upper", -1), ("lower", 1)):
            limb = named(bow, f"bow_{k}", (0, sgn * 1.0, 0), (sgn * 0.18, 0, 0))
            limb.box("wood", -0.5, -3.6 if sgn < 0 else 0, -0.5, 1.0, 3.6, 1.0)
            limb.box("wood", -0.38, -7.0 if sgn < 0 else 3.2, -0.38, 0.76, 3.8, 0.76)
            for y in (1.2, 3.4, 5.4):
                limb.box("bark", -0.6, sgn * y - 0.35, -0.7, 1.2, 0.7, 0.8)
            A.shard(limb, "amethyst", (0, sgn * 3.4, -0.5), (1.57 + sgn * 0.5, 0, 0), 0.5, 1.4)
            kid(limb, (0, sgn * 4.6, -0.5), (sgn * 0.5, 0, 0.0)).box("bark_dark", -0.2, -0.9, -0.4, 0.4, 1.8, 0.5)
            tip = named(limb, f"bow_{k}_tip", (0, sgn * 6.8, 0), (sgn * -0.6, 0, 0))
            tip.box("wood", -0.3, -2.4 if sgn < 0 else 0, -0.3, 0.6, 2.4, 0.6)
            A.shard(tip, "amethyst", (0, sgn * 2.0, 0), (0 if sgn < 0 else math.pi, 0, 0), 0.8, 2.0)
        bow.box("hair", -0.08, -9.5, 1.6, 0.16, 19.0, 0.16)                       # string
        rh.box("leather", -1.0, 0.1, -1.1, 2.0, 1.4, 2.2, True)                   # draw glove
        rh.box("bark_dark", -1.05, 0.0, -1.15, 2.1, 0.4, 2.3, True)

    elif v == "hexweaver":
        circ = named(head, "circlet", (0, -5.4, 0), (0.1, 0, 0))                 # circlet of petrified twigs
        for k in range(10):
            a = k * math.pi / 5
            q = kid(circ, (math.sin(a) * 2.6, 0, -math.cos(a) * 2.8), (0, -a, 0.12 * (-1) ** k))
            q.box("bark", -1.0, -0.4, -0.3, 2.0, 0.7, 0.6)
        for i, (x, rz) in enumerate(((-1.6, -0.5), (0.0, 0.0), (1.6, 0.5))):
            t = named(circ, f"twig_{i}", (x, -0.3, -2.6), (-0.3, 0, rz))
            l = 3.6 - abs(x) * 0.4
            t.box("bark_dark", -0.28, -l, -0.28, 0.56, l, 0.56)
            for s in (1, -1):
                b_ = kid(t, (0, -l * (0.45 + 0.15 * s), 0), (-0.2, 0, s * 0.7))
                b_.box("bark_dark", -0.18, -1.5, -0.18, 0.36, 1.6, 0.36)
                b_.box("amethyst", -0.2, -1.8, -0.2, 0.4, 0.4, 0.4)
            A.shard(t, "amethyst", (0, -l + 0.2, 0), (0, 0, 0), 0.45, 1.0)
        for s in (1, -1):
            A.shard(circ, "bark_dark", (s * 2.6, 0, 0.6), (-0.6, 0, s * 0.6), 0.6, 3.4)
        kid(circ, (0, 0, -3.1), (0, 0, 0.78)).box("amethyst", -0.55, -0.55, -0.3, 1.1, 1.1, 0.6)
        for nm, z, sgn in (("robe_front", -2.1, -1), ("robe_back", 2.1, 1)):
            r = named(hips, nm, (0, 0.6, z), (sgn * 0.06, 0, 0))
            r2 = named(r, nm + "_2", (0, 6.8, 0), (sgn * 0.04, 0, 0))
            if sgn < 0:                                                         # split in front, a runed panel between
                for s in (1, -1):
                    A.drape(r, "cloth", 2.6, 7.2, 2, at=(s * 2.4, 0, 0), rx=0.0, alt="cloth_dark", t=0.5)
                    A.drape(r2, "cloth", 2.8, 5.4, 2, at=(s * 2.5, 0, 0), rx=0.0, alt="cloth_dark", t=0.5, hem="amethyst")
                r.box("cloth_dark", -1.0, 0, -0.1, 2.0, 7.0, 0.4)
                r2.box("cloth_dark", -1.0, 0, -0.1, 2.0, 3.4, 0.4)
                for i in range(3):
                    kid(r, (0, 1.4 + i * 2.2, -0.2), (0, 0, 0.78 if i % 2 else 0.4)).box("amethyst", -0.4, -0.12, -0.1, 0.8, 0.24, 0.3)
                    r.box("amethyst", -0.1, 0.9 + i * 2.2, -0.25, 0.2, 1.2, 0.2)
            else:
                A.drape(r, "cloth", 7.0, 7.2, 5, rx=0.0, alt="cloth_dark", t=0.5)
                A.drape(r2, "cloth", 7.4, 5.4, 5, rx=0.0, alt="cloth_dark", t=0.5, hem="amethyst")
        for s in (1, -1):
            A.drape(hips, "cloth", 4.0, 12.0, 2, at=(s * 3.3, 0.6, 0), face=math.pi / 2, rx=0.05 * s, alt="cloth_dark", t=0.5, hem="amethyst")
        for side, s in (("left", 1), ("right", -1)):
            sl = named(P[f"{side}_forearm"], f"{side}_sleeve", (0, 0.5, 0))        # wide sleeves, longer behind
            sl.box("cloth", -1.5, -0.6, -1.5, 3.0, 1.8, 3.0, s < 0)
            A.skirt(sl, "cloth", 2.8, 2.8, 0.6, 3.6, 2, lean=-0.2, alt="cloth_dark", hem="amethyst")
            A.drape(sl, "cloth", 2.6, 6.0, 2, at=(0, 0.6, 1.5), rx=0.25, alt="cloth_dark", hem="amethyst")
        for i in range(5):                                                      # collar of long bark spines
            o = i - 2
            A.shard(chest, "bark", (o * 1.5, -6.0, 1.8 - abs(o) * 0.4), (-0.5, 0, o * 0.28), 0.8, 4.6 - abs(o) * 0.7, "amethyst")
        f = named(lh, "focus", (0, 4.2, -1.6))                                   # floats over the palm
        f.box("amethyst", -0.8, -1.0, -0.8, 1.6, 2.0, 1.6)
        for d in (0, math.pi):
            A.shard(f, "amethyst", (0, 0, 0), (d, 0, 0), 1.2, 2.2)
        fc = named(f, "focus_facet", (0, 0, 0), (0, 0.785, 0))
        fc.box("amethyst", -0.75, -0.9, -0.75, 1.5, 1.8, 1.5)
        for k in range(4):
            a = k * math.pi / 2
            kid(fc, (math.sin(a) * 1.7, 0.3 * (-1) ** k, math.cos(a) * 1.7), (0.4, a, 0.3)).box("amethyst", -0.25, -0.6, -0.25, 0.5, 1.2, 0.5)
            kid(fc, (math.sin(a + 0.78) * 1.5, 0, math.cos(a + 0.78) * 1.5), (0, a + 0.78, 0)).box("bark_dark", -0.9, -0.12, -0.12, 1.8, 0.24, 0.24)

    elif v == "duskborn_spellblade":
        for i in range(7):                                                      # high collar up to the jaw
            a = 0.75 + i * (2 * math.pi - 1.5) / 6
            q = kid(chest, (math.sin(a) * 2.5, -6.0, -math.cos(a) * 2.3), (math.cos(a) * 0.16, -a, 0))
            q.box("cloth_dark", -1.2, -2.8, -0.25, 2.4, 3.2, 0.5)
            q.box("amethyst", -1.2, -2.9, -0.32, 2.4, 0.25, 0.64)
        for s in (1, -1):                                                       # bark brow band with a stone
            kid(head, (0, -5.0, -2.6), (0, s * -0.06, s * -0.14)).box("bark", 0 if s > 0 else -2.4, -0.4, -0.3, 2.4, 0.7, 0.6)
            sb(head, "bark", s, 2.2, -5.2, -2.5, 0.4, 0.7, 4.8)
        kid(head, (0, -5.0, -2.95), (0, 0, 0.78)).box("amethyst", -0.45, -0.45, -0.25, 0.9, 0.9, 0.5)
        chest.box("cloth_dark", -1.3, -6.0, -3.15, 2.6, 6.2, 0.4)                 # front panel over the cuirass
        for i in range(5):
            kid(chest, (0, -5.2 + i * 1.2, -3.3), (0, 0, 0.6 * (-1) ** i)).box("amethyst", -0.55, -0.1, -0.1, 1.1, 0.2, 0.3)
        chest.box("amethyst", -0.1, -5.6, -3.4, 0.2, 5.4, 0.3)
        hips.box("cloth", -3.6, -0.9, -2.35, 7.2, 1.2, 4.7)                       # sash
        kid(hips, (-2.6, -0.3, -2.5), (0, 0, 0.5)).box("cloth", -0.8, -0.8, -0.4, 1.6, 1.4, 0.8)
        sash = named(hips, "sash_tail", (-2.6, 0.2, -2.6), (0.0, 0, 0.12))
        A.drape(sash, "cloth", 1.8, 7.0, 2, rx=0.0, alt="cloth_dark", hem="amethyst", t=0.35)
        for side, s in (("left", 1), ("right", -1)):                             # split mantle, one flap per shoulder
            pd = named(P[f"{side}_arm"], f"{side}_mantle", (s * 0.2, -1.3, 0), (0, 0, s * 0.15))
            A.skirt(pd, "cloth_dark", 3.4, 3.6, -0.4, 3.8, 2, lean=-0.12, alt="cloth", hem="amethyst")
            A.pauldron(pd, s, (0, -0.1, 0), 3.6, 3.8, "bark", "bark_dark", lames=2, tilt=0.12, h=1.0)
        cloak_pair(chest, (0, -6.2, 2.4), 7.2, 6.2, 5.0, ("cloth_dark", "cloth"), hem="amethyst")
        lf = P["left_forearm"]                                                  # rune bracer on the casting arm
        lf.box("bark", -1.35, 0.3, -1.6, 2.8, 4.2, 3.2)
        for i in range(4):
            lf.box("amethyst", -1.45, 0.8 + i * 0.95, -1.7, 3.0, 0.22, 3.4)
        for z in (-0.9, 0.9):
            A.shard(lf, "amethyst", (1.4, 1.2, z), (0, 0, 0.9), 0.6, 1.7)
        f = named(lh, "focus", (0, 3.8, -1.4))                                   # small hex shard over the palm
        f.box("amethyst", -0.45, -0.6, -0.45, 0.9, 1.2, 0.9)
        for d in (0, math.pi):
            A.shard(f, "amethyst", (0, 0, 0), (d, 0, 0), 0.7, 1.4)
        fc = named(f, "focus_facet", (0, 0, 0), (0, 0.785, 0))
        fc.box("amethyst", -0.42, -0.5, -0.42, 0.84, 1.0, 0.84)
        for k in range(6):
            a = k * math.pi / 3
            kid(fc, (math.sin(a) * 1.3, 0, math.cos(a) * 1.3), (0, a, 0)).box("amethyst", -0.5, -0.1, -0.1, 1.0, 0.2, 0.2)
        # straight duelling sword with a rune fuller, a ring guard and a crystal pommel
        w = named(rh, "weapon", (0, 1.4, 0), (0.6, 0, 0))
        w.box("leather", -0.42, -0.42, -1.2, 0.84, 0.84, 2.9)
        for z in (-0.7, 0.1, 0.9):
            w.box("metal", -0.52, -0.52, z, 1.04, 1.04, 0.3)
        A.shard(w, "amethyst", (0, 0, 1.6), (-1.57, 0, 0), 0.9, 1.4)
        for k in range(6):                                                      # ring guard
            a = k * math.pi / 3
            kid(w, (math.sin(a) * 1.2, -math.cos(a) * 1.2, -1.4), (0, 0, a)).box("bark", -0.7, -0.3, -0.35, 1.4, 0.6, 0.7)
        for s in (1, -1):
            kid(w, (0, s * 1.3, -1.4), (s * 0.35, 0, 0)).box("bark_dark", -0.3, -0.3, -1.9, 0.6, 0.6, 2.0)
        w.box("metal", -0.4, -0.8, -3.2, 0.8, 1.6, 1.8)
        w.box("metal", -0.24, -0.7, -10.0, 0.48, 1.4, 7.0)
        w.box("metal", -0.2, -0.55, -13.0, 0.4, 1.1, 3.2)
        w.box("amethyst", -0.3, -0.18, -12.4, 0.6, 0.36, 10.4)                  # glowing fuller
        for i in range(4):
            kid(w, (0, 0, -3.6 - i * 2.2), (0.7, 0, 0)).box("amethyst", -0.29, -0.4, -0.1, 0.58, 0.8, 0.2)
        tip = named(w, "weapon_tip", (0, 0, -13.0))
        tip.box("metal", -0.17, -0.42, -1.2, 0.34, 0.84, 1.4)
        tip.box("metal", -0.13, -0.22, -2.0, 0.26, 0.44, 1.0)

    elif v == "dusk_warden":
        for s in (1, -1):                                                       # heavy plate over everything
            q = kid(chest, (0, -6.8, -2.6), (0.05, s * -0.12, 0))
            bark_plate(q, s, 0.2, 0, -0.8, 4.6, 4.2, 1.4, 4)
            q = kid(chest, (0, -2.8, -2.5), (-0.06, s * -0.10, 0))
            bark_plate(q, s, 0.2, 0, -0.6, 4.2, 2.6, 1.2, 4, vein=False)
            q = kid(chest, (0, -6.8, 2.2), (-0.03, s * 0.10, 0))
            bark_plate(q, s, 0.2, 0, 0, 4.4, 6.4, 1.2, 4, front=False, vein=False)
            sb(chest, "bark_dark", s, 3.6, -6.4, -2.4, 1.0, 6.0, 5.0)
            crystals(chest, (s * 2.6, -6.6, 2.6), 4, 4.0, 1.0, lean=-0.5, seed=s + 2)
        kid(chest, (0, -4.2, -4.0), (0, 0, 0.78)).box("bark_dark", -1.4, -1.4, -0.3, 2.8, 2.8, 0.8)
        kid(chest, (0, -4.2, -4.3), (0, 0, 0.78)).box("amethyst", -0.95, -0.95, -0.5, 1.9, 1.9, 0.9)
        A.lames(P["torso"], "bark", "bark_dark", 6.6, 4.6, -5.0, 1.15, 4, flare=0.12)
        for z, rx, ry in ((-2.6, -0.16, 0), (2.6, 0.16, 0)):                        # tassets
            for i in range(3):
                q = kid(hips, ((i - 1) * 2.4, -0.4, z), (rx, 0, (1 - i) * 0.06))
                bark_plate(q, 1, -1.15, 0, -0.35 if z < 0 else -0.3, 2.3, 4.6 - abs(i - 1) * 0.8, 0.7, 2, front=z < 0, vein=i == 1)
        for side, s in (("left", 1), ("right", -1)):
            q = kid(hips, (s * 3.7, -0.4, 0), (0, 0, s * -0.2))
            sb(q, "bark", s, -0.3, 0, -1.9, 0.8, 4.0, 3.8)
            sb(q, "bark_dark", s, 0.3, 0.4, -0.5, 0.5, 3.2, 1.0)
            pd = named(P[f"{side}_arm"], f"{side}_pauldron", (s * 0.4, -1.2, 0), (0, 0, s * 0.25))
            A.pauldron(pd, s, (0.1, 0, 0), 4.8, 5.0, "bark", "bark_dark", lames=4, tilt=0.12, h=1.4)
            for i, (x, z, rx, rz, h) in enumerate(((0.8, -0.8, -0.2, 0.4, 3.4), (1.4, 1.0, 0.3, 0.7, 2.6))):
                crystals(named(pd, f"{side}_crystal_{i}", (s * x, -1.2, z), (rx, 0, s * rz)), (0, 0, 0), 4, h, 1.1, seed=i + 1)
            fo = P[f"{side}_forearm"]
            A.cuff(fo, s, "bark", "bark_dark", 0.2, 4.4, 2.9, 3.1)
            A.shard(fo, "bark", (s * 1.3, 0.6, 0.6), (-0.4, 0, s * 0.7), 0.9, 2.4, "amethyst")
            A.cuff(P[f"{side}_shin"], s, "bark", "bark_dark", 0.6, 4.4, 3.1, 3.4)
            A.shard(P[f"{side}_shin"], "bark", (0, -0.2, -2.1), (0.45, 0, 0), 1.1, 2.6, "amethyst")
        helm = named(head, "helm", (0, -3.0, 0))                                  # crested great helm with a dark slit
        helm.box("bark_dark", -2.6, -3.0, -2.8, 5.2, 4.8, 5.4)
        for s in (1, -1):
            q = kid(helm, (0, -0.6, -2.9), (0.03, s * -0.18, 0))
            bark_plate(q, s, 0.15, 0.3, -0.5, 2.6, 2.4, 0.8, 3, vein=False)
            q = kid(helm, (0, -3.2, -2.9), (-0.10, s * -0.14, 0))
            bark_plate(q, s, 0.0, 0, -0.5, 2.8, 2.0, 0.8, 3, vein=False)
            sb(helm, "socket", s, 0.3, -1.25, -3.15, 2.1, 0.9, 0.4)
            kid(helm, (s * 1.3, -0.8, -3.3), (0, 0, s * -0.2)).box("eye", -0.6, -0.2, -0.15, 1.2, 0.4, 0.3)
            bark_plate(kid(helm, (s * 2.6, -3.0, 0), (0, s * -math.pi / 2, 0)), 1, -2.4, 0, -0.3, 4.8, 4.6, 0.6, 4, vein=False)
            A.horn(helm, s, "bark", (2.5, -2.4, -0.6), (-0.3, 0, 0.7), ((1.7, 1.3, 0, 0), (1.7, 1.0, -0.2, -0.3), (1.6, 0.6, -0.2, -0.3)), tip="amethyst")
        A.dome(helm, "bark", 5.0, 1.6, 5.2, -2.8, 3)
        crest = named(helm, "crest", (0, -3.8, -0.5), (-0.25, 0, 0))
        for i in range(5):
            A.shard(crest, "amethyst", (0, 0.2, -1.6 + i * 0.95), (-0.15 * i, 0, 0.1 * (-1) ** i), 0.95, 4.6 - abs(i - 1) * 0.8)
        cloak_pair(chest, (0, -6.6, 3.6), 8.4, 8.8, 6.6, ("cloth", "cloth_dark"))
        # two-handed glaive: long bark haft, a broad crystal blade at the front
        w = named(rh, "weapon", (0, 1.4, 0), (0.35, 0, 0))
        w.box("bark_dark", -0.5, -0.5, -14.0, 1.0, 1.0, 20.0)
        for i in range(6):
            kid(w, (0, 0, -12.4 + i * 3.2), (0, 0, 0.6 * i)).box("bark", -0.62, -0.3, -1.4, 1.24, 0.6, 2.8)
        for z in (-1.8, -0.6, 0.6, 1.8):
            w.box("leather", -0.65, -0.65, z, 1.3, 1.3, 0.8)
        w.box("bark", -1.0, -1.0, -14.8, 2.0, 2.0, 1.8)
        for s in (1, -1):                                                       # roots gripping the blade
            for t in (1, -1):
                kid(w, (s * 0.5, t * 0.8, -14.6), (t * 0.12, s * 0.10, 0)).box("bark", -0.25, -0.35, -3.6, 0.5, 0.7, 3.8)
        for z, y, h, l in ((-17.4, -1.4, 3.0, 2.8), (-19.8, -1.6, 3.6, 2.6), (-22.0, -1.3, 3.0, 2.4), (-23.8, -0.7, 1.9, 2.0), (-25.2, -0.2, 0.9, 1.6)):
            w.box("amethyst", -0.34, y, z, 0.68, h, l)
        w.box("amethyst", -0.5, -0.3, -23.0, 1.0, 0.6, 8.0)
        A.shard(w, "amethyst", (0, -1.4, -16.6), (0.6, 0, 0), 0.7, 2.4)
        A.shard(w, "amethyst", (0, 0, 6.0), (-1.57, 0, 0), 0.9, 2.0)
        w.box("bark", -0.7, -0.7, 5.4, 1.4, 1.4, 1.0)
    return P["root"]


def fit(root: Part, target_px: float):
    tr = world_transforms(root, {})
    skip = ("weapon", "bow", "quiver", "focus", "crest", "twig", "cloak", "hair", "sash", "circlet", "hood", "pauldron", "left_pauldron", "right_pauldron")
    tops = []

    def rec(p, off):
        off = off or p.name.startswith(skip)
        if not off and p.name in tr and p is not root:
            tops.extend(point(tr, p.name, (b.x, b.y, b.z))[1] for b in p.boxes)
        for c in p.children:
            rec(c, off or p.name in ("chest", "helm") and re.fullmatch(r"d\d+", c.name) is not None)    # collar spines and helm horns

    rec(root, False)
    top = min(tops)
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
        name_details(root)
        k = fit(root, blocks * 16.0)
        while True:                                               # the texture grows until every box fits
            try:
                rows = pack(root, tw, th)
                break
            except SystemExit:
                tw, th = (tw, th * 2) if th < tw else (tw * 2, th)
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
