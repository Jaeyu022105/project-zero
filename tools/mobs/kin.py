"""Project Zero "kin" mobs: our own creature bodies on the six-bone humanoid skeleton (DESIGN-DOCUMENT §22g).

Run from the repo root:  python tools/mobs/kin.py [--preview DIR] [--only name,name]

Writes client/mob/KinLayers.java (every layer definition, part list and build record) and
textures/entity/kin/<name>.png (+ <name>_glow.png for builds that glow).

Why a humanoid skeleton: the enemy attack poses Gemini wrote (GoblinPoses, HobgoblinPoses, SentinelPoses,
ScavengerPoses, MistWraithPoses) drive head/body/arms/legs. Keeping those six bones keeps every attack, but
each build below has its own joints, proportions and layered parts (KinModel moves vanilla's player pivots
onto ours), so none of them is a resized player any more.

  goblin_cutter / slinger / hexer / totem_bearer   hunched, pot-bellied, long-armed, huge ears (~1.15 blocks)
  hobgoblin_shieldbearer / spearman / captain      heavy-jawed soldiers in blackened plate (~2.0 blocks)
  riftbound_sentinel                               faceless armoured construct, rift crystals, greatblade
  rift_scavenger                                   lean four-limbed crawler (forelegs are the arm bones)
  mist_wraith                                      hooded spirit, long claws, trailing mist instead of legs
  stone_statue                                     weathered veiled stone guardian, no face to smile
  hidden_warden                                    hunched knuckle-walking stone construct, three seals
  hollow_chorister / brine_lancer / last_magistrate / gull_wraith   the Aurelline of the Drowned Colonnade

Coordinates are Minecraft model pixels: y down, ground at y = 24, front is -z, +x is the mob's left.
"""
from __future__ import annotations

import copy
import math
import random
import sys
from pathlib import Path

import numpy as np
from PIL import Image

sys.path.insert(0, str(Path(__file__).parent))
from mobmodel import Part, pack, face_regions, java_layer, render, world_transforms, point  # noqa: E402

ROOT = Path(__file__).resolve().parents[2]
JAVA = ROOT / "src/main/java/com/projectzero/client/mob/KinLayers.java"
TEXDIR = ROOT / "src/main/resources/assets/projectzero/textures/entity/kin"

BONES = ("head", "body", "right_arm", "left_arm", "right_leg", "left_leg")


# ------------------------------------------------------------------ building helpers

def mirror(p: Part) -> Part:
    """Deep copy of a left-side (+x) part as its right-side twin."""
    q = copy.deepcopy(p)
    for part in q.walk():
        part.name = part.name.replace("left", "right") if "left" in part.name else part.name + "_r"
        px, py, pz = part.pivot
        part.pivot = (-px, py, pz)
        rx, ry, rz = part.rot
        part.rot = (rx, -ry, -rz)
        for b in part.boxes:
            b.x = -(b.x + b.w)
            b.mirror = not b.mirror
    return q


def pair(parent: Part, left: Part):
    """Adds a left part and its mirrored right twin to parent."""
    parent.add(left)
    parent.add(mirror(left))
    return left


def bone_set(root: Part, head, body, arm_l, leg_l):
    """Root children in the order HumanoidModel needs. arm_l / leg_l are the +x (left) bones."""
    root.add(head)
    root.add(Part("hat", head.pivot, (0, 0, 0)))
    root.add(body)
    root.add(mirror(arm_l))
    root.add(arm_l)
    root.add(mirror(leg_l))
    root.add(leg_l)
    # mirror() renamed left_* to right_*; make sure bone names are exact
    names = [c.name for c in root.children]
    assert names == ["head", "hat", "body", "right_arm", "left_arm", "right_leg", "left_leg"], names


def spikes(parent: Part, name, mat, at, n, step, size, rot, grow=-1.0):
    """A row of small tilted spikes or crystals along x/y/z (step), each a child part."""
    for i in range(n):
        x, y, z = (at[k] + step[k] * i for k in range(3))
        s = size * (1.0 - 0.18 * abs(i - (n - 1) / 2))
        sp = parent.add(Part(f"{name}_{i}", (x, y, z), (rot[0] + 0.12 * (i % 2), rot[1], rot[2] - 0.15 * (i - (n - 1) / 2))))
        sp.box(mat, -s / 2, grow * s * 2.2 if grow < 0 else 0, -s / 2, s, s * 2.2, s)


def crystal(parent: Part, name, at, rot, w, h, mat="crystal"):
    c = parent.add(Part(name, at, rot))
    c.box(mat, -w / 2, -h, -w / 2, w, h, w)
    c.box(mat, -w * 0.3, -h - w * 0.6, -w * 0.3, w * 0.6, w * 0.6, w * 0.6)   # tapered tip
    return c


# ------------------------------------------------------------------ goblins (~1.15 blocks, hitbox 1.2)

GOBLIN_PAL = {
    "skin": ("skin", (112, 122, 84), (142, 152, 104), (72, 80, 54)),          # lichen-olive hide
    "skin_light": ("skin", (140, 140, 96), (166, 164, 118), (98, 98, 66)),     # pale belly
    "skin_dark": ("skin", (62, 66, 46), (84, 88, 62), (38, 40, 28)),
    "ear_in": ("skin", (150, 104, 92), (176, 128, 112), (106, 70, 60)),       # pink-brown inner ear
    "nail": ("bone", (60, 56, 44), (84, 78, 62), (36, 32, 26)),
    "tooth": ("bone", (214, 200, 150), (236, 224, 180), (160, 144, 100)),
    "cloth": ("cloth", (88, 64, 46), (112, 86, 62), (56, 40, 28)),            # mud-brown rags
    "cloth_dark": ("cloth", (52, 44, 40), (70, 60, 54), (30, 26, 24)),
    "leather": ("leather", (98, 70, 44), (126, 92, 60), (62, 42, 26)),
    "metal": ("metal", (108, 104, 98), (150, 146, 138), (64, 60, 56)),        # chipped iron
    "rust": ("metal", (118, 70, 42), (146, 94, 60), (74, 40, 24)),
    "wood": ("wood", (100, 76, 50), (128, 100, 68), (64, 46, 30)),
    "bone": ("bone", (210, 198, 166), (234, 226, 200), (154, 140, 110)),
    "stone": ("stone", (120, 116, 108), (148, 144, 136), (80, 78, 74)),
    "paint": ("cloth", (178, 72, 40), (206, 100, 60), (120, 42, 22)),         # ochre-red war paint
    "feather": ("feather", (52, 50, 56), (78, 76, 84), (30, 28, 34)),
    "eye": ("eye", (236, 196, 60), (255, 236, 130), (60, 30, 6)),
    "hexglow": ("glow", (120, 220, 110), (190, 255, 170), (40, 110, 40)),
}


def goblin_body(v: str):
    big = 1.12 if v == "goblin_totem_bearer" else 1.0
    root = Part("root")
    # head: wide skull pushed forward of the neck, long hooked nose, brow, small mean mouth with teeth
    head = Part("head", (0, 10.2, -1.8), (0, 0, 0))
    head.box("skin", -3.0, -5.0, -3.6, 6.0, 5.0, 5.4)
    head.box("skin_dark", -3.2, -4.1, -3.95, 6.4, 1.0, 1.1)          # heavy brow
    head.box("skin", -2.4, -0.6, -3.4, 4.8, 1.2, 4.2)                # jowl / chin
    head.box("skin_dark", -2.1, -1.35, -3.75, 4.2, 0.5, 0.3)         # mouth slit
    for x in (-1.6, -0.4, 0.8):
        head.box("tooth", x, -1.0, -3.7, 0.6, 0.7, 0.3)              # crooked under-teeth
    head.box("eye", -2.45, -3.45, -3.7, 1.4, 0.9, 0.15)
    head.box("eye", 1.05, -3.45, -3.7, 1.4, 0.9, 0.15, True)
    nose = head.add(Part("nose", (0, -3.1, -3.7), (0.35, 0, 0)))
    nose.box("skin", -0.65, 0, -2.6, 1.3, 1.4, 2.8)
    nose.box("skin_dark", -0.5, 1.2, -2.9, 1.0, 0.8, 0.9)            # hooked tip
    head.box("skin_dark", -1.6, -5.4, -1.0, 3.2, 0.6, 3.2)           # bald scabby crown
    ear = Part("ear_left", (2.9, -3.3, -0.8), (0.1, -0.55, -0.22))
    ear.box("skin", 0, -1.3, -0.35, 4.6, 2.6, 0.7)
    ear.box("ear_in", 0.3, -0.85, -0.45, 3.6, 1.6, 0.15)
    ear.box("skin", 4.4, -0.8, -0.3, 1.8, 1.3, 0.6)                  # drooping point
    ear.box("skin_dark", 1.8, -1.45, -0.4, 0.8, 0.4, 0.8)            # notch
    pair(head, ear)

    # body: hunched short torso, pot belly, scrawny shoulders; pivot at the neck like vanilla
    body = Part("body", (0, 10.2, 0), (0, 0, 0))
    torso = body.add(Part("torso", (0, 0, 0), (0.28, 0, 0)))
    torso.box("skin", -2.8 * big, -0.4, -2.0, 5.6 * big, 3.8, 4.2)
    torso.box("skin_light", -2.6 * big, 3.0, -2.9, 5.2 * big, 3.6, 4.8)   # the gut
    torso.box("skin", -2.0, 2.6, 1.6, 4.0, 3.0, 1.2)                 # lower back
    torso.box("leather", -2.9 * big, 5.6, -3.1, 5.8 * big, 0.9, 5.4)     # rope belt
    for i, z in enumerate((-0.6, 0.8, 2.0)):
        torso.box("skin_dark", -0.5, -0.9 + i * 0.2, z, 1.0, 0.8, 0.9)   # knobbly spine
    loin = torso.add(Part("sway_loin", (0, 6.4, -2.6), (-0.05, 0, 0)))
    loin.box("cloth", -1.7, 0, -0.3, 3.4, 3.4, 0.6)
    back = torso.add(Part("sway_loin_back", (0, 6.4, 2.0), (0.1, 0, 0)))
    back.box("cloth_dark", -2.0, 0, -0.3, 4.0, 3.0, 0.6)

    # arms: thin and long, hands to the knees, knuckly fingers with black claws
    arm = Part("left_arm", (3.3 * big, 10.9, -0.8), (0, 0, -0.06))
    arm.box("skin", -0.9, -0.8, -0.95, 1.8, 4.6, 1.9)
    arm.box("skin_dark", -1.0, 3.3, -1.05, 2.0, 0.9, 2.1)            # bony elbow
    arm.box("skin", -1.0, 3.9, -1.0, 2.0, 4.4, 2.0)
    arm.box("skin_dark", -1.25, 8.0, -1.3, 2.5, 1.5, 2.6)            # big hand
    for i, z in enumerate((-1.1, -0.1, 0.9)):
        arm.box("nail", -0.6 + 0.1 * i, 9.4, z - 0.15, 0.7, 1.0, 0.55)

    # legs: short, bowed, with big flat feet and toe claws
    leg = Part("left_leg", (1.7 * big, 16.6, 1.6), (0, 0, 0))
    leg.box("skin", -1.2, 0, -1.3, 2.4, 3.4, 2.6)
    leg.box("skin_dark", -1.05, 3.1, -1.6, 2.1, 1.0, 2.2)            # knee
    leg.box("skin", -0.95, 3.8, -0.9, 1.9, 2.6, 1.9)
    leg.box("skin_dark", -1.5, 6.4, -3.4, 3.0, 1.0, 4.2)             # long flat foot
    for x in (-1.3, -0.25, 0.8):
        leg.box("nail", x, 6.7, -3.9, 0.55, 0.6, 0.6)
    return root, head, body, torso, arm, leg


def goblin(v: str) -> Part:
    root, head, body, torso, arm, leg = goblin_body(v)
    rh = None
    if v == "goblin_cutter":
        hood = head.add(Part("hood", (0, -5.2, -0.6), (0, 0, 0)))
        hood.box("cloth_dark", -3.4, -0.5, -3.2, 6.8, 2.2, 6.2)
        hood.box("cloth_dark", -3.45, 1.4, 0.4, 6.9, 3.4, 2.2)
        head.add(Part("sway_hood_tail", (0, -3.8, 2.0), (0.4, 0, 0))).box("cloth_dark", -1.6, 0, -0.3, 3.2, 4.5, 0.7)
        torso.box("leather", -2.95, -0.2, -2.35, 1.0, 6.2, 0.4)          # bandolier
        torso.box("metal", -2.7, 1.2, -2.6, 0.7, 1.6, 0.3)               # throwing blade on the strap
        torso.box("leather", 2.2, 5.0, -1.6, 1.2, 3.2, 1.4)              # knife sheath on the hip
        torso.box("wood", 2.4, 4.0, -1.3, 0.8, 1.2, 0.8)
        torso.box("cloth", -1.0, 1.0, 2.0, 3.2, 2.4, 1.6)                # bulging loot sack
        rh = Part("knife", (0, 9.2, 0), (0, 0, 0))
        rh.box("wood", -0.45, -0.45, -1.2, 0.9, 0.9, 2.4)
        rh.box("metal", -0.55, -0.6, -1.7, 1.1, 1.2, 0.5)                # guard
        rh.box("metal", -0.2, -0.75, -5.8, 0.4, 1.3, 4.2)                # curved knife
        rh.box("rust", -0.2, -0.95, -6.8, 0.4, 1.0, 1.1)
    elif v == "goblin_slinger":
        cap = head.add(Part("cap", (0, -5.0, -0.6), (-0.08, 0, 0)))
        cap.box("leather", -3.2, -0.8, -3.2, 6.4, 1.6, 6.0)
        cap.box("leather", -3.25, 0.6, 1.2, 6.5, 1.8, 1.6)
        torso.box("leather", 1.8, 4.4, -2.5, 2.0, 2.4, 1.8)              # stone pouch
        for i, (x, y) in enumerate(((2.1, 4.0), (2.9, 4.1), (2.5, 3.6))):
            torso.box("stone", x, y, -2.2, 0.8, 0.8, 0.8)
        torso.box("cloth", -2.95, 0.0, -2.4, 0.9, 5.8, 0.4)              # strap
        rh = Part("sling", (0, 9.4, 0), (0, 0, 0))
        rh.box("leather", -0.3, -0.3, -0.3, 0.6, 0.6, 0.6)
        rh.add(Part("sway_sling_cord", (0, 0.2, 0), (0.1, 0, 0))).box("leather", -0.2, 0, -0.2, 0.4, 3.6, 0.4)
        rh.box("leather", -0.9, 3.5, -0.9, 1.8, 0.9, 1.8)                # pouch with a stone
        rh.box("stone", -0.5, 3.0, -0.5, 1.0, 0.7, 1.0)
    elif v == "goblin_hexer":
        mask = head.add(Part("mask", (0, -3.0, -3.7), (0, 0, 0)))
        mask.box("bone", -2.8, -2.2, -0.6, 5.6, 3.6, 0.6)                # bird-skull mask
        mask.box("bone", -0.7, -0.6, -2.6, 1.4, 1.2, 2.2)                # beak
        mask.box("eye", -2.1, -1.2, -0.75, 1.2, 0.8, 0.2)
        mask.box("eye", 0.9, -1.2, -0.75, 1.2, 0.8, 0.2, True)
        for i, x in enumerate((-2.0, 0.0, 2.0)):
            fe = head.add(Part(f"sway_feather_{i}", (x * 0.8, -5.0, 1.8), (-0.5, 0, x * 0.12)))
            fe.box("feather", -0.4, -4.2, -0.15, 0.8, 4.2, 0.3)
        for i, x in enumerate((-2.0, 2.0)):
            bd = torso.add(Part(f"sway_beads_{i}", (x * 0.6, 0.2, -2.6), (0, 0, 0)))
            bd.box("bone", -0.3, 0, -0.3, 0.6, 2.8, 0.6)
            bd.box("hexglow", -0.4, 2.8, -0.4, 0.8, 0.8, 0.8)
        torso.box("cloth", -3.0, -0.6, -2.3, 6.0, 1.4, 4.8)              # ragged shawl
        torso.add(Part("sway_shawl", (0, 0.4, 2.2), (0.2, 0, 0))).box("cloth", -2.8, 0, -0.3, 5.6, 4.6, 0.6)
        rh = Part("staff", (0, 9.0, 0), (-0.45, 0, 0))
        rh.box("wood", -0.45, -0.45, -12.0, 0.9, 0.9, 16.0)              # crooked staff
        rh.box("wood", -0.45, -1.2, -12.6, 0.9, 1.6, 0.9)                # the crook
        sk = rh.add(Part("fetish", (0, -0.8, -12.4), (0, 0, 0)))
        sk.box("bone", -1.1, -2.2, -1.0, 2.2, 2.0, 2.0)                  # small skull
        sk.box("hexglow", -0.8, -1.6, -1.1, 0.6, 0.5, 0.2)
        sk.box("hexglow", 0.2, -1.6, -1.1, 0.6, 0.5, 0.2)
        sk.add(Part("sway_fetish_rag", (0, 0, 0.6), (0.2, 0, 0))).box("cloth", -0.6, 0, -0.2, 1.2, 3.0, 0.4)
    elif v == "goblin_totem_bearer":
        for i, y in enumerate((0.8, 2.6)):
            torso.box("paint", -2.95, y, -3.0, 5.9, 0.6, 0.3)             # war paint bands
        head.box("paint", -3.05, -2.9, -3.75, 6.1, 0.5, 0.2)
        torso.box("leather", -3.0, -0.3, -2.3, 1.0, 6.0, 0.5)            # carrying straps
        torso.box("leather", 2.0, -0.3, -2.3, 1.0, 6.0, 0.5)
        tot = torso.add(Part("back_totem", (0, 0.2, 2.6), (-0.12, 0, 0)))
        tot.box("wood", -1.4, -9.0, -0.6, 2.8, 14.0, 2.4)                # carved pole
        for i, y in enumerate((-8.6, -5.4, -2.2)):
            tot.box("wood", -1.8, y, -1.0, 3.6, 2.4, 0.8)                # face blocks
            tot.box("paint", -1.1, y + 0.6, -1.1, 0.7, 0.6, 0.2)
            tot.box("paint", 0.4, y + 0.6, -1.1, 0.7, 0.6, 0.2)
            tot.box("tooth", -0.9, y + 1.6, -1.15, 1.8, 0.4, 0.2)
        tot.box("bone", -2.6, -10.2, -0.4, 5.2, 1.2, 1.6)                # horn crossbar
        for i, x in enumerate((-2.4, 2.4)):
            tot.add(Part(f"sway_totem_rag_{i}", (x, -9.4, 0.3), (0, 0, 0))).box("paint", -0.4, 0, -0.2, 0.8, 4.0, 0.4)
        rh = Part("club", (0, 9.2, 0), (-0.3, 0, 0))
        rh.box("wood", -0.55, -0.55, -7.5, 1.1, 1.1, 9.0)
        rh.box("wood", -1.3, -1.3, -10.0, 2.6, 2.6, 3.2)                 # knotted head
        for i, (x, y) in enumerate(((-1.6, -0.3), (1.2, -0.3), (-0.3, -1.7), (-0.3, 1.0))):
            rh.box("stone", x, y, -9.4, 0.6, 0.6, 1.2)                   # stone teeth hammered in
    bone_set(root, head, body, arm, leg)
    if rh is not None:
        root.children[3].add(rh)                               # right arm holds the weapon
    return root


# ------------------------------------------------------------------ hobgoblins (~2.0 blocks)

HOB_PAL = {
    "skin": ("skin", (96, 104, 112), (124, 132, 140), (62, 68, 76)),          # ash-blue hide
    "skin_dark": ("skin", (58, 62, 70), (78, 84, 92), (36, 38, 44)),
    "lip": ("skin", (110, 86, 90), (136, 108, 112), (72, 54, 58)),
    "tooth": ("bone", (222, 208, 170), (242, 232, 200), (166, 150, 112)),
    "metal": ("metal", (64, 64, 70), (98, 98, 106), (34, 34, 40)),            # blackened plate
    "trim": ("metal", (150, 112, 60), (190, 150, 86), (96, 66, 32)),          # bronze rivets and edges
    "leather": ("leather", (86, 58, 40), (112, 80, 56), (52, 34, 22)),
    "cloth": ("cloth", (120, 34, 34), (150, 52, 48), (74, 18, 20)),           # deep crimson
    "cloth_dark": ("cloth", (58, 44, 42), (76, 60, 56), (34, 26, 24)),
    "wood": ("wood", (92, 66, 44), (120, 90, 62), (58, 40, 26)),
    "bone": ("bone", (214, 200, 168), (236, 226, 202), (156, 142, 112)),
    "hair": ("fur", (36, 32, 34), (60, 54, 56), (18, 16, 18)),
    "eye": ("eye", (240, 180, 50), (255, 226, 120), (70, 30, 6)),
}


def hobgoblin(v: str) -> Part:
    root = Part("root")
    head = Part("head", (0, 1.4, -1.6), (0, 0, 0))
    head.box("skin", -3.5, -7.0, -3.6, 7.0, 6.4, 6.8)
    head.box("skin", -3.9, -2.4, -4.6, 7.8, 2.8, 4.6)                # heavy undershot jaw
    head.box("lip", -3.2, -2.7, -4.75, 6.4, 0.5, 0.4)
    head.box("tooth", -3.1, -3.9, -4.5, 1.0, 1.7, 1.0)               # tusks rising from the jaw
    head.box("tooth", 2.1, -3.9, -4.5, 1.0, 1.7, 1.0, True)
    for x in (-1.6, -0.2, 1.0):
        head.box("tooth", x, -2.9, -4.6, 0.7, 0.6, 0.3)
    head.box("skin_dark", -3.8, -5.6, -4.1, 7.6, 1.3, 1.3)           # brow ridge
    head.box("skin", -1.2, -4.5, -4.7, 2.4, 1.8, 1.2)                # flat nose
    head.box("skin_dark", -0.9, -3.2, -4.8, 0.6, 0.4, 0.2)
    head.box("skin_dark", 0.3, -3.2, -4.8, 0.6, 0.4, 0.2)
    head.box("eye", -2.8, -4.45, -3.85, 1.6, 0.8, 0.2)
    head.box("eye", 1.2, -4.45, -3.85, 1.6, 0.8, 0.2, True)
    ear = Part("ear_left", (3.4, -4.4, -0.2), (0.15, 0.85, -0.12))
    ear.box("skin", 0, -1.1, -0.35, 4.2, 2.2, 0.7)
    ear.box("skin_dark", 2.2, -1.2, -0.4, 0.7, 0.5, 0.8)
    pair(head, ear)

    body = Part("body", (0, 1.4, 0), (0, 0, 0))
    torso = body.add(Part("torso", (0, 0, 0), (0.12, 0, 0)))
    torso.box("skin", -3.6, -1.8, -2.4, 7.2, 2.2, 4.8)               # bull neck / trapezius
    torso.box("skin", -5.0, 0, -3.0, 10.0, 6.6, 6.2)
    torso.box("metal", -5.4, 0.4, -3.6, 10.8, 6.0, 1.0)              # breastplate
    torso.box("trim", -5.45, 0.4, -3.7, 10.9, 0.6, 1.1)
    torso.box("metal", -1.0, 1.2, -3.9, 2.0, 4.6, 0.5)               # ridge
    torso.box("metal", -5.0, 0.6, 2.8, 10.0, 5.6, 0.8)               # backplate
    torso.box("cloth_dark", -4.4, 6.4, -2.8, 8.8, 2.4, 5.6)          # padded gambeson belly
    torso.box("leather", -4.7, 8.4, -3.1, 9.4, 1.4, 6.2)             # belt
    torso.box("trim", -1.0, 8.3, -3.35, 2.0, 1.6, 0.4)               # buckle
    for side in (1, -1):
        t = torso.add(Part(f"sway_tasset_{'l' if side > 0 else 'r'}", (side * 2.3, 9.7, -3.0), (-0.05, 0, 0)))
        t.box("metal", -2.0, 0, -0.5, 4.0, 3.4, 1.0)
        t.box("trim", -2.0, 3.0, -0.55, 4.0, 0.5, 1.05)
    torso.add(Part("sway_fauld_back", (0, 9.7, 2.8), (0.08, 0, 0))).box("cloth", -3.6, 0, -0.4, 7.2, 4.0, 0.8)

    arm = Part("left_arm", (6.2, 2.8, 0), (0, 0, -0.05))
    arm.box("skin", -1.8, -1.4, -1.9, 3.6, 6.2, 3.8)
    pd = arm.add(Part("pauldron_left", (0.4, -1.6, 0), (0, 0, -0.28)))
    pd.box("metal", -2.4, -1.4, -2.6, 5.4, 2.8, 5.2)
    pd.box("metal", -1.8, 1.2, -2.4, 4.6, 1.4, 4.8)
    pd.box("trim", -2.45, -1.5, -2.65, 5.5, 0.5, 5.3)
    arm.box("skin", -1.7, 4.8, -1.7, 3.4, 5.4, 3.4)
    arm.box("metal", -1.95, 5.6, -1.95, 3.9, 3.4, 3.9)               # vambrace
    arm.box("trim", -2.0, 8.6, -2.0, 4.0, 0.5, 4.0)
    arm.box("skin_dark", -1.8, 10.0, -1.9, 3.6, 2.6, 3.8)            # fist

    leg = Part("left_leg", (2.5, 13.4, 0.5), (0, 0, 0))
    leg.box("cloth_dark", -2.0, 0, -2.1, 4.0, 5.4, 4.2)
    leg.box("metal", -2.2, 4.8, -2.6, 4.4, 1.8, 1.2)                 # knee cop
    leg.box("skin", -1.7, 5.4, -1.7, 3.4, 4.6, 3.4)
    leg.box("metal", -1.95, 5.9, -2.1, 3.9, 3.6, 1.0)                # greave
    leg.box("leather", -2.1, 9.4, -3.0, 4.2, 1.2, 5.0)               # boot

    rh = None
    if v == "hobgoblin_spearman":
        helm = head.add(Part("helm", (0, -7.0, -0.4), (0, 0, 0)))
        helm.box("metal", -3.8, -1.2, -3.6, 7.6, 2.8, 7.4)            # open kettle helm
        helm.box("metal", -4.6, 1.2, -4.2, 9.2, 0.6, 8.6)             # brim
        helm.box("trim", -0.4, -1.6, -3.7, 0.8, 4.4, 0.6)             # nasal
        rh = Part("spear", (0, 11.4, 0), (0, 0, 0))
        rh.box("wood", -0.5, -0.5, -22.0, 1.0, 1.0, 30.0)
        rh.box("metal", -0.3, -1.3, -27.0, 0.6, 2.6, 5.2)             # leaf head
        rh.box("metal", -0.2, -0.6, -28.4, 0.4, 1.2, 1.5)
        rh.box("trim", -0.7, -0.7, -22.4, 1.4, 1.4, 0.8)              # socket ring
        rh.box("cloth", -0.15, 0.4, -21.8, 0.3, 2.4, 1.4)             # pennant tie
        torso.box("cloth", -5.5, 0.4, -3.7, 1.2, 8.0, 0.3)            # sash
    elif v == "hobgoblin_shieldbearer":
        helm = head.add(Part("helm", (0, -7.0, -0.4), (0, 0, 0)))
        helm.box("metal", -3.9, -1.4, -3.9, 7.8, 5.4, 7.8)            # closed helm
        helm.box("trim", -3.95, 2.0, -3.95, 7.9, 0.6, 0.6)
        helm.box("eye", -2.6, 2.6, -4.0, 1.6, 0.6, 0.2)
        helm.box("eye", 1.0, 2.6, -4.0, 1.6, 0.6, 0.2, True)
        helm.box("metal", -0.6, -2.6, -2.8, 1.2, 1.4, 5.6)            # low crest
        lf = Part("shield", (2.1, 7.6, 0), (0, 0, 0))
        lf.box("wood", 0, -9.0, -6.2, 1.2, 17.0, 12.4)                # tower shield
        lf.box("metal", 1.1, -9.2, -6.4, 0.6, 17.4, 0.8)
        lf.box("metal", 1.1, -9.2, 5.6, 0.6, 17.4, 0.8)
        lf.box("metal", 1.1, -9.2, -6.4, 0.6, 0.8, 12.8)
        lf.box("metal", 1.1, 7.4, -6.4, 0.6, 0.8, 12.8)
        lf.box("trim", 1.2, -2.0, -2.0, 1.2, 4.0, 4.0)                # boss
        lf.box("cloth", 1.25, -7.0, -1.0, 0.3, 4.0, 2.0)              # crimson stripe
        lf.box("cloth", 1.25, 3.0, -1.0, 0.3, 4.0, 2.0)
        rh = Part("sword", (0, 11.4, 0), (0, 0, 0))
        rh.box("leather", -0.5, -0.5, -1.4, 1.0, 1.0, 3.0)
        rh.box("trim", -2.0, -0.6, -1.9, 4.0, 1.2, 0.6)
        rh.box("metal", -0.3, -0.9, -11.0, 0.6, 1.8, 9.2)             # short heavy blade
    elif v == "hobgoblin_captain":
        helm = head.add(Part("helm", (0, -7.0, -0.4), (0, 0, 0)))
        helm.box("metal", -3.9, -1.4, -3.8, 7.8, 3.6, 7.6)
        helm.box("trim", -3.95, 1.6, -3.85, 7.9, 0.6, 7.7)
        helm.box("metal", -3.9, 1.8, -3.4, 1.4, 3.6, 3.0)             # cheek guards
        helm.box("metal", 2.5, 1.8, -3.4, 1.4, 3.6, 3.0, True)
        for side in (1, -1):
            hn = helm.add(Part(f"horn_{'l' if side > 0 else 'r'}", (side * 3.6, -0.4, 0), (0, 0, side * -0.9)))
            hn.box("bone", -0.8, -3.6, -0.8, 1.6, 3.6, 1.6)
            hn.add(Part(f"horn_tip_{'l' if side > 0 else 'r'}", (0, -3.4, 0), (0, 0, side * 0.6))).box(
                "bone", -0.5, -2.6, -0.5, 1.0, 2.6, 1.0)
        helm.box("cloth", -0.6, -2.2, -2.4, 1.2, 1.0, 5.6)            # crimson horsehair ridge
        cape = torso.add(Part("sway_cape", (0, -0.4, 3.4), (0.12, 0, 0)))
        cape.box("cloth", -5.0, 0, -0.3, 10.0, 15.0, 0.6)
        cape.add(Part("sway_cape_hem", (0, 15.0, 0), (0.05, 0, 0))).box("cloth", -4.6, 0, -0.3, 9.2, 3.0, 0.6)
        torso.box("bone", 3.0, 7.0, -3.6, 1.4, 1.4, 4.0)              # war horn on the belt
        torso.box("trim", 3.0, 6.9, -3.7, 1.5, 0.4, 0.4)
        rh = Part("axe", (0, 11.4, 0), (0, 0, 0))
        rh.box("wood", -0.6, -0.6, -15.0, 1.2, 1.2, 19.0)
        rh.box("metal", -0.4, -0.6, -17.2, 0.8, 5.2, 6.2)             # bearded axe head
        rh.box("metal", -0.45, 4.4, -17.6, 0.9, 1.0, 7.0)             # edge
        rh.box("trim", -0.8, -0.8, -15.6, 1.6, 1.6, 1.2)
        rh.box("metal", -0.4, -2.6, -15.8, 0.8, 2.2, 1.6)             # back spike
    bone_set(root, head, body, arm, leg)
    if rh is not None:
        root.children[3].add(rh)
    if v == "hobgoblin_shieldbearer":
        root.children[4].add(lf)                                         # the tower shield is on the left arm only
    return root


# ------------------------------------------------------------------ Riftbound Sentinel (built at 2.6 blocks, renderer x2.18)

SENTINEL_PAL = {
    "stone": ("stone", (78, 82, 96), (104, 110, 126), (46, 48, 60)),          # slate-blue construct stone
    "stone_dark": ("stone", (50, 52, 64), (70, 72, 86), (28, 28, 38)),
    "metal": ("metal", (92, 88, 104), (132, 128, 148), (52, 48, 62)),         # rift-tarnished iron
    "trim": ("metal", (116, 96, 140), (152, 130, 180), (70, 54, 92)),
    "leather": ("leather", (60, 46, 52), (82, 64, 70), (36, 26, 30)),
    "crystal": ("crystal", (120, 70, 210), (200, 160, 255), (60, 30, 120)),   # rift violet, glows
    "core": ("glow", (90, 220, 255), (200, 250, 255), (30, 110, 170)),         # cyan core and visor
}


def sentinel() -> Part:
    root = Part("root")
    head = Part("head", (0, -9.6, -0.8), (0, 0, 0))
    head.box("metal", -3.6, -8.0, -3.8, 7.2, 8.0, 7.4)               # faceless great helm
    head.box("stone_dark", -3.8, -2.0, -4.1, 7.6, 2.0, 7.8)          # gorget band
    head.box("trim", -0.4, -8.4, -4.0, 0.8, 8.0, 0.4)                # centre seam
    head.box("core", -0.55, -6.4, -4.05, 1.1, 4.0, 0.2)              # single vertical visor slit
    crystal(head, "crown_crystal", (0.4, -7.6, 0.6), (-0.2, 0, 0.18), 1.8, 5.0)
    crystal(head, "crown_crystal_b", (-1.6, -7.4, 1.4), (-0.35, 0, -0.45), 1.2, 3.0)

    body = Part("body", (0, -9.6, 0), (0, 0, 0))
    body.box("stone", -7.0, 0, -4.4, 14.0, 9.0, 8.8)                 # massive chest block
    body.box("metal", -6.2, 0.6, -5.0, 12.4, 7.6, 0.8)               # breast plate
    body.box("trim", -6.25, 0.6, -5.1, 12.5, 0.6, 0.9)
    body.box("stone_dark", -1.9, 2.0, -5.5, 3.8, 3.8, 0.6)           # socket round the core
    body.box("core", -1.3, 2.6, -5.8, 2.6, 2.6, 0.5)                 # rift core
    body.box("stone_dark", -4.4, 9.0, -3.2, 8.8, 4.6, 6.4)           # narrow waist
    body.box("metal", -5.0, 13.0, -3.8, 10.0, 2.4, 7.6)              # hip ring
    for i, x in enumerate((-4.2, 0.0, 4.2)):
        body.box("metal", x - 1.8, 15.2, -4.0, 3.6, 3.4, 0.8)        # front fauld plates
    body.box("stone", -5.8, 0.6, 4.3, 11.6, 8.0, 1.2)                # back slab
    for i, (x, y, rz, h) in enumerate(((-3.4, 1.0, -0.35, 7.0), (-0.6, 0.4, 0.05, 9.0), (2.6, 1.4, 0.4, 6.0), (4.6, 4.0, 0.7, 4.0))):
        crystal(body, f"back_crystal_{i}", (x, y, 5.2), (0.75, 0, rz), 2.2 if h > 5 else 1.6, h)

    arm = Part("left_arm", (8.8, -8.0, 0), (0, 0, -0.04))
    arm.box("stone", -2.6, -1.0, -2.6, 5.2, 7.6, 5.2)
    pd = arm.add(Part("pauldron_left", (0.8, -1.4, 0), (0, 0, -0.22)))
    pd.box("stone", -3.4, -2.6, -4.0, 7.4, 4.6, 8.0)
    pd.box("trim", -3.45, 1.6, -4.05, 7.5, 0.6, 8.1)
    crystal(pd, "shoulder_crystal_l", (1.6, -2.4, -1.2), (-0.15, 0, 0.55), 2.0, 6.0)
    crystal(pd, "shoulder_crystal_l2", (0.0, -2.4, 1.6), (0.35, 0, 0.25), 1.4, 4.0)
    arm.box("core", -1.1, 6.6, -2.9, 2.2, 1.0, 0.4)                  # glowing elbow joint
    arm.box("metal", -2.9, 7.4, -2.9, 5.8, 7.8, 5.8)                 # gauntlet
    arm.box("trim", -3.0, 14.4, -3.0, 6.0, 0.6, 6.0)
    arm.box("stone_dark", -2.6, 15.0, -2.7, 5.2, 3.6, 5.4)           # fist

    leg = Part("left_leg", (3.4, 5.6, 0.4), (0, 0, 0))
    leg.box("stone_dark", -2.8, 0, -3.0, 5.6, 8.0, 6.0)
    leg.box("metal", -3.0, 1.2, -3.5, 6.0, 5.6, 1.0)                 # thigh plate
    leg.box("stone", -3.0, 7.6, -3.6, 6.0, 2.6, 1.6)                 # knee block
    crystal(leg, "knee_crystal_l", (1.8, 8.0, -2.8), (-0.6, 0, 0.5), 1.2, 3.0)
    leg.box("stone", -2.4, 8.4, -2.4, 4.8, 8.0, 4.8)
    leg.box("metal", -2.7, 9.4, -3.0, 5.4, 6.4, 1.0)                 # greave
    leg.box("metal", -3.0, 16.4, -4.6, 6.0, 2.0, 7.4)                # sabaton

    blade = Part("greatblade", (0, 16.8, 0), (0, 0, 0))
    blade.box("leather", -0.8, -0.8, -2.4, 1.6, 1.6, 7.0)            # long grip
    blade.box("trim", -0.9, -0.9, 4.4, 1.8, 1.8, 1.4)                # pommel
    blade.box("metal", -4.0, -1.2, -3.6, 8.0, 2.4, 1.4)              # crossguard
    blade.box("core", -0.4, -0.4, -3.9, 0.8, 0.8, 0.2)
    blade.box("stone_dark", -0.7, -2.8, -33.0, 1.4, 5.0, 29.4)       # dark stone slab blade
    blade.box("crystal", -0.45, 2.1, -32.0, 0.9, 1.2, 27.8)          # crystal edge
    blade.box("crystal", -0.45, -3.6, -26.0, 0.9, 1.0, 14.0)         # back crystal teeth
    blade.box("stone_dark", -0.6, -1.6, -36.0, 1.2, 3.4, 3.0)        # blunted tip
    blade.box("crystal", -0.4, 1.4, -35.2, 0.8, 1.2, 2.4)

    bone_set(root, head, body, arm, leg)
    root.children[3].add(blade)
    return root


# ------------------------------------------------------------------ Rift Scavenger (crawler)

SCAV_PAL = {
    "skin": ("skin", (86, 78, 92), (112, 102, 118), (52, 46, 58)),            # bruise-grey hide
    "skin_dark": ("skin", (50, 44, 56), (68, 60, 74), (28, 24, 32)),
    "chitin": ("metal", (60, 54, 74), (96, 88, 116), (30, 26, 40)),           # glossy plates
    "bone": ("bone", (200, 190, 176), (226, 218, 204), (140, 130, 118)),
    "crystal": ("crystal", (150, 80, 220), (210, 170, 255), (80, 36, 130)),
    "eye": ("glow", (120, 230, 255), (220, 252, 255), (30, 120, 170)),
}


def scavenger() -> Part:
    root = Part("root")
    head = Part("head", (0, 12.0, -6.4), (0, 0, 0))
    head.box("skin", -2.4, -2.6, -5.8, 4.8, 4.0, 6.0)                # long skull carried low
    head.box("chitin", -2.6, -3.2, -5.2, 5.2, 1.2, 5.6)              # head plate
    head.box("skin_dark", -1.9, 1.0, -6.4, 3.8, 1.4, 5.0)            # lower jaw
    for i, x in enumerate((-1.6, -0.6, 0.4, 1.2)):
        head.box("bone", x, 0.5, -6.3, 0.5, 1.0, 0.4)                # needle teeth
    for i, (x, y) in enumerate(((-2.0, -2.0), (1.2, -2.0), (-1.4, -1.0), (0.7, -1.0))):
        head.box("eye", x, y, -5.95, 0.8, 0.6, 0.2, x > 0)           # four eyes
    spikes(head, "head_spine", "chitin", (0, -3.0, -3.4), 3, (0, 0.1, 1.4), 0.8, (0.6, 0, 0))

    body = Part("body", (0, 12.0, -4.6), (0, 0, 0))
    body.box("skin", -3.0, -2.8, 0.0, 6.0, 5.0, 6.0)                 # shoulders
    body.box("skin", -2.4, -2.2, 5.6, 4.8, 4.0, 6.2)                 # lean ribbed waist
    body.box("skin_dark", -2.0, 1.6, 5.8, 4.0, 0.8, 5.8)             # belly ribs
    for i in range(5):
        body.box("chitin", -2.6 + 0.15 * i, -3.6 + 0.1 * i, 0.4 + 2.2 * i, 5.2 - 0.3 * i, 1.4, 2.0)   # back plates
    spikes(body, "back_spine", "crystal", (0, -3.6, 1.6), 4, (0, 0, 2.6), 0.9, (-0.4, 0, 0))
    tail = body.add(Part("sway_tail", (0, -1.0, 11.6), (-0.3, 0, 0)))
    tail.box("skin", -1.2, -1.0, 0, 2.4, 2.0, 5.0)
    tail.add(Part("sway_tail_tip", (0, 0, 4.8), (0.2, 0, 0))).box("chitin", -0.7, -0.6, 0, 1.4, 1.2, 4.0)

    arm = Part("left_arm", (3.4, 11.4, -3.2), (0, 0, -0.08))          # foreleg
    arm.box("skin", -1.1, -0.8, -1.2, 2.2, 6.0, 2.4)
    arm.box("chitin", -1.3, 0.2, -1.6, 2.6, 3.0, 0.6)
    arm.box("skin_dark", -0.8, 5.0, -0.8, 1.6, 6.0, 1.6)
    arm.box("skin_dark", -1.3, 11.0, -2.0, 2.6, 1.6, 3.0)            # grasping hand
    for i, x in enumerate((-1.2, -0.2, 0.8)):
        arm.box("bone", x, 11.6, -4.6, 0.5, 0.6, 2.8)                # long talons
    leg = Part("left_leg", (2.6, 13.0, 6.2), (0, 0, 0))              # hind leg
    leg.box("skin", -1.4, -1.0, -1.6, 2.8, 5.0, 3.6)
    leg.box("skin_dark", -1.0, 3.6, -0.4, 2.0, 4.0, 2.0)
    leg.box("skin_dark", -0.8, 7.2, -1.8, 1.6, 3.0, 1.6)
    leg.box("skin_dark", -1.2, 10.0, -2.6, 2.4, 1.0, 3.2)
    for x in (-1.0, 0.4):
        leg.box("bone", x, 10.3, -3.6, 0.5, 0.6, 1.4)
    bone_set(root, head, body, arm, leg)
    return root


# ------------------------------------------------------------------ Mist Wraith (translucent)

WRAITH_PAL = {
    "shroud": ("mist", (176, 190, 196), (214, 226, 230), (120, 136, 146), 200),
    "shroud_thin": ("mist", (170, 186, 194), (206, 220, 226), (118, 134, 144), 120),
    "void": ("skin", (14, 18, 26), (26, 32, 42), (6, 8, 12)),
    "skin": ("skin", (150, 160, 170), (186, 196, 204), (100, 110, 120)),
    "claw": ("bone", (60, 66, 78), (90, 98, 110), (34, 38, 46)),
    "eye": ("glow", (170, 230, 255), (240, 252, 255), (60, 140, 190)),
}


def mist_wraith() -> Part:
    root = Part("root")
    head = Part("head", (0, 2.4, -0.8), (0, 0, 0))
    head.box("shroud", -3.6, -8.0, -3.4, 7.2, 8.4, 7.0)               # deep hood
    head.box("void", -2.6, -6.2, -3.5, 5.2, 4.8, 0.2)                # empty face
    head.box("eye", -1.9, -4.8, -3.6, 1.0, 0.6, 0.1)
    head.box("eye", 0.9, -4.8, -3.6, 1.0, 0.6, 0.1, True)
    head.box("shroud", -3.0, -9.2, -1.0, 6.0, 1.4, 4.6)              # peak
    head.add(Part("sway_hood_tip", (0, -8.6, 3.2), (0.7, 0, 0))).box("shroud_thin", -1.4, 0, -0.3, 2.8, 5.0, 0.6)

    body = Part("body", (0, 2.4, 0), (0, 0, 0))
    torso = body.add(Part("torso", (0, 0, 0), (0.1, 0, 0)))
    torso.box("shroud", -3.6, 0, -2.2, 7.2, 9.0, 4.4)
    torso.box("skin", -2.4, 0.4, -2.3, 4.8, 3.0, 0.2)                # gaunt ribs showing
    for i, y in enumerate((0.9, 1.9)):
        torso.box("void", -2.0, y, -2.35, 4.0, 0.3, 0.1)
    for i, (x, rz) in enumerate(((-2.4, 0.12), (0.0, 0.0), (2.4, -0.12))):
        r = torso.add(Part(f"wisp_robe_{i}", (x, 8.6, 0), (0, 0, rz)))
        r.box("shroud_thin", -1.4, 0, -2.0, 2.8, 6.0, 4.0)

    arm = Part("left_arm", (4.6, 3.4, 0), (0, 0, -0.1))
    arm.box("shroud", -1.5, -1.0, -1.6, 3.0, 7.0, 3.2)                # sleeve
    arm.add(Part("sway_sleeve_l", (0, 5.6, 1.2), (0.3, 0, 0))).box("shroud_thin", -1.3, 0, -0.3, 2.6, 5.0, 0.6)
    arm.box("skin", -0.8, 6.0, -0.8, 1.6, 6.0, 1.6)                  # bone-thin forearm
    arm.box("skin", -1.1, 11.8, -1.2, 2.2, 1.2, 2.4)
    for i, z in enumerate((-1.1, -0.1, 0.9)):
        arm.box("claw", -0.6 + 0.1 * i, 12.8, z - 0.1, 0.5, 3.4, 0.5)    # long claw fingers

    leg = Part("left_leg", (1.6, 12.0, 0), (0, 0, 0))                 # no legs: a trailing tail of mist
    leg.add(Part("wisp_tail_l", (0, 0, 0), (0.15, 0, 0.05))).box("shroud_thin", -1.8, 0, -1.6, 3.6, 7.0, 3.2)
    leg.add(Part("wisp_tail_l2", (0, 6.4, 0.8), (0.35, 0, 0))).box("shroud_thin", -1.2, 0, -1.0, 2.4, 4.4, 2.0)
    bone_set(root, head, body, arm, leg)
    return root


# ------------------------------------------------------------------ hidden-dungeon constructs

STONE_PAL = {
    "stone": ("stone", (128, 126, 120), (156, 154, 148), (86, 84, 80)),       # weathered grey
    "stone_dark": ("stone", (94, 92, 90), (118, 116, 112), (60, 58, 58)),
    "stone_light": ("stone", (164, 160, 150), (188, 184, 174), (120, 116, 108)),
    "moss": ("moss", (86, 112, 64), (112, 140, 84), (56, 76, 42)),
    "cloth": ("stone", (140, 136, 126), (166, 162, 152), (96, 92, 86)),       # carved stone veil
    "seal": ("glow", (90, 220, 255), (210, 250, 255), (30, 110, 170)),
    "rune": ("glow", (80, 190, 230), (170, 236, 255), (30, 90, 130)),
}


def stone_statue() -> Part:
    """Weathered robed guardian. The veil hides the eyes; the mouth is a flat line. Nothing smiles."""
    root = Part("root")
    head = Part("head", (0, -15.4, -0.4), (0, 0, 0))
    head.box("stone", -3.4, -7.4, -3.6, 6.8, 7.4, 7.0)
    head.box("cloth", -3.8, -8.0, -3.95, 7.6, 4.8, 7.6)              # veil over brow and eyes
    head.box("cloth", -3.9, -3.4, 0.4, 7.8, 4.0, 3.6)                # veil falling behind
    head.box("stone_dark", -1.4, -1.6, -3.7, 2.8, 0.4, 0.2)          # straight closed mouth
    head.box("stone", -0.6, -3.4, -4.1, 1.2, 1.8, 0.6)               # worn nose
    head.box("moss", -3.85, -8.1, -1.6, 2.6, 0.6, 3.0)
    body = Part("body", (0, -15.4, 0), (0, 0, 0))
    body.box("stone", -5.0, 0, -3.0, 10.0, 10.0, 6.0)
    body.box("cloth", -5.4, 0.4, -3.4, 10.8, 3.0, 6.8)               # mantle
    body.box("stone_dark", -4.6, 9.6, -3.2, 9.2, 1.2, 6.4)           # cord
    body.add(Part("robe_front", (0, 10.6, -3.0), (-0.05, 0, 0))).box("cloth", -4.6, 0, -0.6, 9.2, 18.0, 1.2)
    body.add(Part("robe_back", (0, 10.6, 3.0), (0.05, 0, 0))).box("cloth", -4.8, 0, -0.6, 9.6, 18.4, 1.2)
    body.box("stone_dark", -1.4, 2.2, -3.9, 2.8, 2.8, 0.6)           # worn medallion
    body.box("moss", 2.2, 9.4, -3.5, 2.6, 2.2, 0.6)
    arm = Part("left_arm", (6.2, -13.8, 0), (0, 0, 0))
    arm.box("cloth", -2.0, -1.4, -2.2, 4.4, 9.4, 4.4)                # long carved sleeve
    arm.box("stone", -1.6, 7.6, -1.6, 3.2, 6.6, 3.2)
    arm.box("stone_light", -1.8, 13.8, -2.0, 3.6, 3.0, 4.0)          # heavy stone hand
    arm.box("stone_dark", -1.0, 9.0, -1.7, 2.0, 0.6, 0.2)            # crack
    leg = Part("left_leg", (2.4, 2.4, 0), (0, 0, 0))
    leg.box("stone_dark", -2.2, 0, -2.2, 4.4, 19.0, 4.4)             # hidden under the robe
    leg.box("stone", -2.4, 19.6, -3.4, 4.8, 2.0, 5.6)                # bare stone feet
    bone_set(root, head, body, arm, leg)
    return root


def hidden_warden() -> Part:
    """Built at 1.35 blocks; the renderer scales it by HiddenDungeonRules.WARDEN_SCALE (2.25 -> ~3 blocks).
    Seals sit where WardenSealPartEntity puts its hitboxes: both shoulders (+-10.3 px, y ~9.8) and the
    lower chest (z ~ -9.6, y ~ 14.8)."""
    root = Part("root")
    head = Part("head", (0, 7.4, -8.2), (0, 0, 0))
    head.box("stone_dark", -3.0, -3.6, -4.2, 6.0, 5.0, 5.2)          # small head sunk low between the shoulders
    head.box("stone", -3.3, -4.2, -4.5, 6.6, 1.4, 5.6)               # heavy brow slab
    head.box("rune", -2.2, -2.2, -4.35, 4.4, 0.6, 0.2)               # eye slit
    head.box("stone_dark", -2.0, 0.4, -4.4, 4.0, 1.4, 0.6)

    body = Part("body", (0, 7.4, 0), (0, 0, 0))
    body.box("stone", -8.4, -1.6, -9.2, 16.8, 8.6, 9.0)              # chest block thrust forward
    body.box("stone_dark", -6.6, -4.4, -2.6, 13.2, 7.0, 9.0)         # hump of the back
    body.box("stone", -5.8, 6.4, -7.6, 11.6, 5.0, 8.4)               # belly
    body.box("stone_dark", -5.0, 10.6, -4.2, 10.0, 3.0, 8.0)         # hips
    body.box("stone_dark", -2.4, 4.8, -10.0, 4.8, 4.8, 1.0)          # chest seal socket
    body.add(Part("seal_chest", (0, 7.4, -10.4), (0, 0, 0))).box("seal", -1.6, -1.6, -0.4, 3.2, 3.2, 0.8)
    for i, (x, y, z) in enumerate(((-7.6, -1.4, -6.0), (6.6, -1.0, -4.0), (-2.0, -4.6, 1.6))):
        body.box("moss", x, y, z, 2.0, 0.6, 3.0)
    for i, (x, z) in enumerate(((-4.6, 0.0), (0.0, 1.6), (4.4, 0.4))):
        body.box("stone_light", x - 1.0, -5.4, z, 2.0, 1.2, 3.0)     # cracked crown stones on the hump
    for i, x in enumerate((-6.0, 6.0)):
        body.box("rune", x - 0.2, 0.0, -9.3, 0.4, 5.0, 0.2)          # rune channels

    arm = Part("left_arm", (10.0, 7.6, -3.6), (0, 0, -0.08))
    arm.box("stone", -3.6, -3.0, -3.8, 7.2, 7.0, 7.6)                # boulder shoulder
    arm.box("stone_dark", 2.8, 0.4, -2.2, 1.4, 4.4, 4.4)             # seal socket on the outer face
    arm.add(Part("seal_left", (4.3, 2.6, 0), (0, 0, 0))).box("seal", -0.4, -1.6, -1.6, 0.8, 3.2, 3.2)
    arm.box("stone_dark", -2.6, 3.8, -2.6, 5.2, 6.4, 5.2)
    arm.box("stone", -3.0, 9.6, -3.2, 6.0, 4.6, 6.4)                 # forearm block
    arm.box("stone_light", -3.2, 13.8, -3.6, 6.4, 2.6, 6.8)          # knuckles on the ground
    leg = Part("left_leg", (4.4, 13.6, 2.0), (0, 0, 0))
    leg.box("stone_dark", -2.8, 0, -2.8, 5.6, 6.0, 5.6)
    leg.box("stone", -3.2, 5.8, -3.6, 6.4, 4.6, 6.6)
    bone_set(root, head, body, arm, leg)
    # The right shoulder seal: mirror() named it "seal_left_r"; the Java side reads seal_left / seal_left_r.
    return root


# ------------------------------------------------------------------ the Aurelline (Drowned Colonnade)

AUR_PAL = {
    "marble": ("marble", (214, 210, 200), (236, 234, 226), (160, 156, 148)),
    "marble_dark": ("marble", (170, 166, 158), (196, 192, 184), (120, 116, 110)),
    "bronze": ("bronze", (82, 140, 120), (120, 176, 150), (46, 90, 76)),      # verdigris bronze
    "bronze_bright": ("metal", (176, 136, 78), (212, 176, 110), (120, 86, 44)),
    "cloth": ("cloth", (196, 188, 168), (220, 214, 196), (140, 132, 114)),   # bleached linen
    "coral": ("coral", (214, 110, 96), (240, 150, 128), (150, 64, 60)),
    "coral_b": ("coral", (230, 170, 90), (250, 206, 130), (170, 110, 50)),
    "barnacle": ("bone", (204, 200, 186), (228, 226, 214), (140, 136, 124)),
    "kelp": ("moss", (60, 96, 62), (86, 126, 82), (36, 60, 40)),
    "void": ("skin", (20, 34, 40), (34, 52, 60), (8, 16, 20)),
    "feather": ("feather", (220, 226, 228), (244, 248, 250), (150, 160, 168), 230),
    "feather_dark": ("feather", (120, 132, 142), (156, 166, 176), (78, 88, 98), 230),
    "beak": ("bone", (226, 208, 150), (244, 230, 180), (168, 146, 92)),
    "wood": ("wood", (110, 90, 66), (138, 116, 88), (70, 56, 40)),
    "glow": ("glow", (90, 230, 210), (200, 255, 246), (30, 130, 120)),       # sea-teal light
    "crack": ("glow", (70, 200, 190), (160, 245, 236), (20, 100, 96)),
}


def hollow_chorister() -> Part:
    root = Part("root")
    head = Part("head", (0, -8.6, -0.4), (0, 0, 0))
    head.box("marble", -3.0, -7.2, -3.2, 6.0, 7.2, 6.2)
    head.box("cloth", -3.5, -7.8, -3.0, 7.0, 4.0, 6.8)               # linen hood
    head.box("cloth", -3.55, -4.0, 1.0, 7.1, 4.6, 2.8)
    head.box("void", -1.0, -2.8, -3.3, 2.0, 2.0, 0.2)                # the open singing mouth
    head.box("glow", -0.6, -2.4, -3.35, 1.2, 1.2, 0.1)
    head.box("void", -2.2, -4.8, -3.3, 1.4, 0.6, 0.2)                # hollow eyes
    head.box("void", 0.8, -4.8, -3.3, 1.4, 0.6, 0.2)
    head.box("crack", 1.0, -6.8, -3.25, 0.3, 3.0, 0.1)
    halo = head.add(Part("halo", (0, -4.0, 3.6), (0, 0, 0)))
    halo.box("bronze", -4.6, -4.6, 0, 9.2, 1.0, 0.6)
    halo.box("bronze", -4.6, 3.6, 0, 9.2, 1.0, 0.6)
    halo.box("bronze", -4.6, -3.6, 0, 1.0, 7.2, 0.6)
    halo.box("bronze", 3.6, -3.6, 0, 1.0, 7.2, 0.6)
    halo.box("glow", -0.5, -5.2, 0.1, 1.0, 1.0, 0.4)

    body = Part("body", (0, -8.6, 0), (0, 0, 0))
    body.box("marble", -4.2, 0, -2.4, 8.4, 11.0, 4.8)
    body.box("bronze", -4.6, -0.4, -2.8, 9.2, 2.2, 5.6)              # bronze collar
    body.box("cloth", -4.4, 2.0, -2.7, 8.8, 9.4, 5.4)                # vestment
    body.box("bronze_bright", -0.6, 2.0, -2.9, 1.2, 9.4, 0.3)        # stole
    body.box("crack", -3.0, 4.0, -2.8, 0.3, 4.2, 0.1)
    body.add(Part("sway_robe_front", (0, 11.4, -2.6), (-0.04, 0, 0))).box("cloth", -4.2, 0, -0.5, 8.4, 20.0, 1.0)
    body.add(Part("sway_robe_back", (0, 11.4, 2.6), (0.05, 0, 0))).box("cloth", -4.4, 0, -0.5, 8.8, 20.6, 1.0)
    arm = Part("left_arm", (5.4, -7.4, 0), (0, 0, -0.04))
    arm.box("cloth", -1.6, -1.2, -1.8, 3.4, 9.0, 3.6)                # wide sleeve
    arm.add(Part("sway_sleeve_l", (0.2, 7.6, 1.0), (0.1, 0, 0))).box("cloth", -1.7, 0, -1.2, 3.4, 4.6, 2.4)
    arm.box("marble", -1.1, 7.8, -1.1, 2.2, 4.8, 2.2)
    arm.box("marble_dark", -1.3, 12.4, -1.4, 2.6, 2.0, 2.8)
    leg = Part("left_leg", (2.0, 3.0, 0), (0, 0, 0))
    leg.box("marble_dark", -1.8, 0, -1.8, 3.6, 19.4, 3.6)
    leg.box("marble", -2.0, 19.4, -2.8, 4.0, 1.6, 4.6)
    tab = Part("tablet", (0, 13.0, -1.0), (-0.9, 0, 0))
    tab.box("marble_dark", -2.4, -0.4, -6.0, 4.8, 0.8, 6.0)          # hymn tablet held out
    tab.box("glow", -1.8, -0.5, -5.4, 3.6, 0.1, 0.4)
    tab.box("glow", -1.8, -0.5, -4.2, 3.0, 0.1, 0.4)
    tab.box("glow", -1.8, -0.5, -3.0, 3.4, 0.1, 0.4)
    bone_set(root, head, body, arm, leg)
    root.children[4].add(tab)                                            # left hand holds the hymn
    return root


def brine_lancer() -> Part:
    root = Part("root")
    head = Part("head", (0, 1.0, -0.6), (0, 0, 0))
    head.box("marble", -3.0, -7.0, -3.0, 6.0, 7.0, 6.0)
    head.box("bronze", -3.4, -7.6, -3.4, 6.8, 4.4, 6.8)              # bronze helm
    head.box("bronze", -3.45, -3.4, -3.45, 1.6, 3.4, 4.0)            # cheek plates
    head.box("bronze", 1.85, -3.4, -3.45, 1.6, 3.4, 4.0, True)
    head.box("glow", -2.0, -4.0, -3.1, 1.2, 0.6, 0.1)
    head.box("glow", 0.8, -4.0, -3.1, 1.2, 0.6, 0.1, True)
    head.box("bronze", -0.5, -10.4, -2.6, 1.0, 3.0, 6.6)             # fin crest
    for i, (x, z) in enumerate(((-2.6, -1.0), (2.0, 1.2), (-1.0, 2.6))):
        head.box("barnacle", x, -7.9, z, 1.0, 0.6, 1.0)
    crystal(head, "helm_coral", (2.6, -7.2, 0.4), (0, 0, 0.6), 1.0, 3.0, "coral")

    body = Part("body", (0, 1.0, 0), (0, 0, 0))
    body.box("marble", -4.0, 0, -2.2, 8.0, 12.0, 4.4)
    body.box("bronze", -4.4, 0.2, -2.7, 8.8, 7.2, 5.4)               # cuirass
    body.box("bronze_bright", -4.45, 0.2, -2.75, 8.9, 0.6, 5.5)
    body.box("kelp", -4.1, 7.2, -2.5, 8.2, 3.0, 5.0)                 # kelp-tangled kilt belt
    for i, (x, y, z, w) in enumerate(((-3.8, 1.4, -3.4, 2.4), (1.6, 3.8, -3.3, 2.0), (2.0, 0.8, 2.4, 2.2), (-2.4, 5.0, 2.6, 1.6))):
        body.box("coral" if i % 2 == 0 else "coral_b", x, y, z, w, w * 0.8, 1.0)   # coral crusts
    for i, x in enumerate((-2.6, 0.0, 2.6)):
        k = body.add(Part(f"sway_kelp_{i}", (x, 10.0, -2.4), (-0.05, 0, 0)))
        k.box("kelp", -0.9, 0, -0.3, 1.8, 5.6 - abs(x) * 0.4, 0.6)
    arm = Part("left_arm", (5.0, 2.2, 0), (0, 0, -0.05))
    arm.box("marble", -1.5, -1.0, -1.5, 3.0, 10.6, 3.0)
    pd = arm.add(Part("pauldron_left", (0.4, -1.0, 0), (0, 0, -0.3)))
    pd.box("bronze", -2.0, -1.2, -2.2, 4.4, 2.6, 4.4)
    crystal(pd, "pauldron_coral_l", (1.2, -1.0, -0.6), (0, 0, 0.5), 1.0, 3.4, "coral_b")
    pd.box("barnacle", -1.0, -1.6, 0.8, 1.0, 0.5, 1.0)
    arm.box("bronze", -1.7, 5.6, -1.7, 3.4, 3.2, 3.4)                # bracer
    arm.box("marble_dark", -1.6, 9.4, -1.6, 3.2, 1.8, 3.2)
    leg = Part("left_leg", (2.0, 13.0, 0), (0, 0, 0))
    leg.box("marble", -1.9, 0, -1.9, 3.8, 11.0, 3.8)
    leg.box("bronze", -2.1, 5.0, -2.3, 4.2, 4.6, 1.0)                # greave
    leg.box("coral", 0.6, 7.6, -2.4, 1.4, 1.2, 0.8)
    leg.box("marble_dark", -2.0, 10.0, -2.6, 4.0, 1.0, 4.4)
    spear = Part("spear", (0, 10.4, 0), (0, 0, 0))
    spear.box("wood", -0.5, -0.5, -22.0, 1.0, 1.0, 30.0)
    spear.box("bronze", -0.7, -0.7, -22.6, 1.4, 1.4, 1.2)
    spear.box("bronze", -0.35, -1.4, -28.0, 0.7, 2.8, 5.6)           # leaf blade
    spear.box("coral", -0.6, -0.6, -24.0, 1.2, 1.2, 1.4)             # coral grown over the socket
    spear.box("coral_b", 0.3, -1.2, -23.6, 0.8, 0.8, 0.8)
    spear.box("kelp", -0.15, 0.4, -21.0, 0.3, 3.0, 0.8)
    bone_set(root, head, body, arm, leg)
    root.children[3].add(spear)
    return root


def last_magistrate() -> Part:
    """Built at 1.8 blocks; the renderer scales it x2 (3.6-block hitbox)."""
    root = Part("root")
    head = Part("head", (0, -4.4, -0.6), (0, 0, 0))
    head.box("marble", -2.6, -6.2, -2.8, 5.2, 6.2, 5.4)
    head.box("bronze", -3.0, -10.6, -2.6, 6.0, 5.0, 5.6)             # tall judge's mitre
    head.box("bronze_bright", -3.05, -6.4, -2.65, 6.1, 0.6, 5.7)
    head.box("bronze", -2.2, -12.0, -1.8, 4.4, 1.6, 4.0)
    head.box("glow", -1.8, -4.0, -2.9, 1.0, 0.5, 0.1)                # cold teal eyes
    head.box("glow", 0.8, -4.0, -2.9, 1.0, 0.5, 0.1, True)
    head.box("marble_dark", -1.6, -1.4, -2.9, 3.2, 0.4, 0.2)         # set mouth
    head.box("marble_dark", -2.0, -0.8, -2.6, 4.0, 1.8, 4.6)         # long beard of stone
    head.box("marble_dark", -1.4, 0.8, -2.4, 2.8, 2.2, 2.4)
    head.box("crack", 0.9, -5.8, -2.85, 0.25, 3.4, 0.1)
    body = Part("body", (0, -4.4, 0), (0, 0, 0))
    body.box("marble", -3.6, 0, -2.0, 7.2, 10.0, 4.0)
    body.box("bronze", -4.6, -0.2, -2.6, 9.2, 3.0, 5.2)              # broad verdigris shoulders
    body.box("bronze", -3.8, 2.8, -2.4, 7.6, 7.4, 4.8)               # cracked bronze robe
    body.box("bronze_bright", -0.6, 0.0, -2.75, 1.2, 10.6, 0.3)
    body.box("crack", -2.6, 3.4, -2.5, 0.3, 4.0, 0.1)
    body.box("crack", 2.0, 5.2, -2.5, 0.3, 3.0, 0.1)
    body.box("cloth", -4.2, 9.6, -2.6, 8.4, 1.0, 5.2)                # linen sash
    body.add(Part("robe_front", (0, 10.4, -2.3), (-0.03, 0, 0))).box("bronze", -4.0, 0, -0.5, 8.0, 18.0, 1.0)
    body.add(Part("robe_back", (0, 10.4, 2.3), (0.04, 0, 0))).box("bronze", -4.2, 0, -0.5, 8.4, 18.4, 1.0)
    body.add(Part("sway_stole_l", (2.2, 0.6, -2.8), (-0.04, 0, 0))).box("cloth", -0.7, 0, -0.2, 1.4, 14.0, 0.4)
    body.add(Part("sway_stole_r", (-2.2, 0.6, -2.8), (-0.04, 0, 0))).box("cloth", -0.7, 0, -0.2, 1.4, 14.0, 0.4)
    arm = Part("left_arm", (5.0, -3.2, 0), (0, 0, -0.05))
    arm.box("bronze", -1.6, -1.2, -1.8, 3.4, 8.0, 3.6)
    arm.box("marble", -1.2, 6.6, -1.2, 2.4, 6.0, 2.4)
    arm.box("marble_dark", -1.4, 12.4, -1.5, 2.8, 2.0, 3.0)
    leg = Part("left_leg", (1.8, 6.0, 0), (0, 0, 0))
    leg.box("marble_dark", -1.7, 0, -1.7, 3.4, 16.8, 3.4)
    leg.box("marble", -1.9, 16.8, -2.6, 3.8, 1.2, 4.4)
    scale = Part("scale", (0, 13.4, 0), (0, 0, 0))                   # the broken scale, carried as a staff
    scale.box("bronze", -0.5, -0.5, -18.0, 1.0, 1.0, 24.0)
    scale.box("marble_dark", -0.7, -0.7, 5.4, 1.4, 1.4, 1.4)
    scale.box("bronze", -7.0, -0.6, -18.6, 14.0, 1.2, 1.2)           # beam
    scale.box("bronze_bright", -0.9, -1.6, -19.2, 1.8, 1.8, 2.4)     # fulcrum
    panl = scale.add(Part("sway_pan_l", (6.4, 0.4, -18.0), (0, 0, 0)))
    panl.box("bronze_bright", -0.1, 0, -0.1, 0.2, 4.2, 0.2)
    panl.box("marble_dark", -1.6, 4.2, -1.6, 3.2, 0.6, 3.2)          # whole pan
    panr = scale.add(Part("sway_pan_r", (-6.4, 0.4, -18.0), (0, 0, 0)))
    panr.box("bronze_bright", -0.1, 0, -0.1, 0.2, 2.6, 0.2)
    panr.box("marble_dark", -1.6, 2.6, -1.6, 1.8, 0.6, 2.4)          # the broken pan
    scale.box("crack", -0.15, -0.65, -14.0, 0.3, 0.2, 8.0)
    bone_set(root, head, body, arm, leg)
    root.children[3].add(scale)
    return root


def gull_wraith() -> Part:
    """A spectral sea-bird: the arm bones are wings (flapped in KinPoses), the legs are tucked talons."""
    root = Part("root")
    head = Part("head", (0, 12.4, -4.6), (0, 0, 0))
    head.box("feather", -1.6, -2.6, -3.0, 3.2, 3.0, 3.6)
    head.box("beak", -0.6, -1.2, -6.4, 1.2, 1.0, 3.6)
    head.add(Part("beak_hook", (0, -0.2, -6.2), (0.6, 0, 0))).box("beak", -0.5, 0, -0.6, 1.0, 1.2, 0.8)
    head.box("beak", -0.5, -0.2, -5.6, 1.0, 0.6, 2.8)
    head.box("void", -1.7, -2.0, -2.2, 0.2, 1.0, 1.0)
    head.box("void", 1.5, -2.0, -2.2, 0.2, 1.0, 1.0)
    head.box("glow", -1.75, -1.8, -2.0, 0.1, 0.6, 0.6)
    head.box("glow", 1.65, -1.8, -2.0, 0.1, 0.6, 0.6)
    body = Part("body", (0, 12.6, -3.2), (0, 0, 0))
    body.box("feather", -2.4, -1.8, 0, 4.8, 4.0, 8.0)
    body.box("feather_dark", -2.0, -2.2, 1.0, 4.0, 0.6, 6.4)         # grey mantle
    t = body.add(Part("sway_tail", (0, -0.6, 7.6), (-0.1, 0, 0)))
    t.box("feather", -2.0, -0.3, 0, 4.0, 0.6, 4.0)
    t.box("feather_dark", -2.0, -0.35, 3.0, 4.0, 0.3, 1.2)
    for i, x in enumerate((-1.2, 1.2)):
        body.add(Part(f"wisp_trail_{i}", (x, 1.8, 6.0), (0.9, 0, 0))).box("feather", -0.6, 0, -0.3, 1.2, 4.0, 0.6)
    wing = Part("left_arm", (2.2, 11.6, -1.4), (0, 0, 0))
    wing.box("feather_dark", 0, -0.6, -1.6, 6.0, 1.2, 4.0)           # inner wing
    wing.box("feather", 0.4, -0.3, 2.2, 5.6, 0.6, 2.4)               # trailing coverts
    tip = wing.add(Part("left_wingtip", (6.0, 0, 0), (0, 0, 0)))
    tip.box("feather", 0, -0.4, -1.4, 8.0, 0.8, 3.6)
    tip.box("feather_dark", 3.0, -0.45, 1.8, 5.0, 0.4, 1.6)           # dark primaries
    tip.box("feather_dark", 7.6, -0.45, -1.2, 2.4, 0.4, 2.2)
    leg = Part("left_leg", (1.0, 14.4, 2.2), (0.9, 0, 0))
    leg.box("beak", -0.3, 0, -0.3, 0.6, 2.4, 0.6)
    leg.box("beak", -0.7, 2.2, -1.2, 1.4, 0.4, 1.6)
    bone_set(root, head, body, wing, leg)
    return root


# ------------------------------------------------------------------ fitting to the hitbox

SKIP_FIT = ("crystal", "halo", "feather", "horn", "totem", "fetish", "staff", "spear", "scale", "knife", "club",
            "sling", "axe", "sword", "greatblade", "tablet", "sway", "wisp", "pan", "shield", "helm_coral")


def fit(root: Part, target_px: float):
    """Scales the whole tree about the ground (y = 24) so the body (not weapons, crystals or cloth) is
    target_px tall. Returns the factor."""
    tr = world_transforms(root, {})
    top = 99.0

    def skipped(p):
        return any(k in p.name for k in SKIP_FIT)

    def rec(p, skip):
        nonlocal top
        skip = skip or skipped(p)
        if not skip and p.name in tr:
            for b in p.boxes:
                for cx in (b.x, b.x + b.w):
                    for cy in (b.y, b.y + b.h):
                        for cz in (b.z, b.z + b.d):
                            top = min(top, point(tr, p.name, (cx, cy, cz))[1])
        for c in p.children:
            rec(c, skip)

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
    return k


# body height in blocks each build is fitted to (None = keep as drawn)
TARGET = {
    "goblin_cutter": 1.12, "goblin_slinger": 1.12, "goblin_hexer": 1.1, "goblin_totem_bearer": 1.2,
    "hobgoblin_shieldbearer": 2.0, "hobgoblin_spearman": 1.95, "hobgoblin_captain": 2.0,
    "riftbound_sentinel": 2.6, "rift_scavenger": 1.0, "mist_wraith": 1.85, "stone_statue": 2.55,
    "hidden_warden": 1.35, "hollow_chorister": 2.2, "brine_lancer": 1.95, "last_magistrate": 1.8,
    "gull_wraith": None,
}


# ------------------------------------------------------------------ registry of builds

# name -> (builder, palette, texture size, hand reach px, glow, translucent, target height in blocks or None)
BUILDS = {
    "goblin_cutter": (lambda: goblin("goblin_cutter"), GOBLIN_PAL, (64, 64), 9.4, True, False),
    "goblin_slinger": (lambda: goblin("goblin_slinger"), GOBLIN_PAL, (64, 64), 9.4, True, False),
    "goblin_hexer": (lambda: goblin("goblin_hexer"), GOBLIN_PAL, (64, 64), 9.4, True, False),
    "goblin_totem_bearer": (lambda: goblin("goblin_totem_bearer"), GOBLIN_PAL, (64, 64), 9.4, True, False),
    "hobgoblin_shieldbearer": (lambda: hobgoblin("hobgoblin_shieldbearer"), HOB_PAL, (128, 128), 11.4, True, False),
    "hobgoblin_spearman": (lambda: hobgoblin("hobgoblin_spearman"), HOB_PAL, (128, 128), 11.4, True, False),
    "hobgoblin_captain": (lambda: hobgoblin("hobgoblin_captain"), HOB_PAL, (128, 128), 11.4, True, False),
    "riftbound_sentinel": (sentinel, SENTINEL_PAL, (256, 128), 16.8, True, False),
    "rift_scavenger": (scavenger, SCAV_PAL, (64, 64), 11.6, True, False),
    "mist_wraith": (mist_wraith, WRAITH_PAL, (64, 64), 12.8, True, True),
    "stone_statue": (stone_statue, STONE_PAL, (128, 128), 15.4, False, False),
    "hidden_warden": (hidden_warden, STONE_PAL, (128, 128), 15.0, True, False),
    "hollow_chorister": (hollow_chorister, AUR_PAL, (128, 128), 13.4, True, False),
    "brine_lancer": (brine_lancer, AUR_PAL, (128, 128), 10.4, True, False),
    "last_magistrate": (last_magistrate, AUR_PAL, (128, 128), 13.4, True, False),
    "gull_wraith": (gull_wraith, AUR_PAL, (64, 64), 6.0, True, True),
}


# ------------------------------------------------------------------ texture painter

def paint(root: Part, pal: dict, tw: int, th: int, seed: int):
    rng = random.Random(seed)
    img = np.zeros((th, tw, 4), np.uint8)
    glow = np.zeros((th, tw, 4), np.uint8)

    def lerp(a, b, t):
        t = max(0.0, min(1.0, t))
        return tuple(a[i] + (b[i] - a[i]) * t for i in range(3))

    def jit(c, a):
        k = rng.uniform(-a, a)
        return tuple(q + k for q in c)

    for part in root.walk():
        for b in part.boxes:
            entry = pal[b.mat]
            kind, base, hi, lo = entry[:4]
            alpha = entry[4] if len(entry) > 4 else 255
            for fname, (u0, v0, u1, v1) in face_regions(b).items():
                iu0, iv0 = int(math.floor(u0)), int(math.floor(v0))
                iu1, iv1 = max(iu0 + 1, int(math.ceil(u1))), max(iv0 + 1, int(math.ceil(v1)))
                fw, fh = iu1 - iu0, iv1 - iv0
                side = fname in ("west", "east", "north", "south")
                # top-left light: tops bright, bottoms dark, the west and north faces a touch lighter
                face_k = {"top": 0.28, "bottom": -0.42, "west": 0.08, "north": 0.04, "east": -0.1, "south": -0.14}[fname]
                for y in range(iv0, iv1):
                    for x in range(iu0, iu1):
                        if not (0 <= x < tw and 0 <= y < th):
                            continue
                        fx = (x - iu0) / max(1, fw - 1)
                        fy = (y - iv0) / max(1, fh - 1)
                        edge = x in (iu0, iu1 - 1) or y in (iv0, iv1 - 1)
                        # vertical light falloff on side faces
                        c = lerp(hi, base, fy * 1.7) if side and fy < 0.6 else lerp(base, lo, (fy - 0.6) * 1.3) if side else base
                        a = alpha
                        if kind == "skin":
                            if rng.random() < 0.07:
                                c = lerp(c, lo, 0.25)                    # mottling and pores
                            if side and (x * 3 + y * 5) % 23 == 0:
                                c = lerp(c, hi, 0.3)                     # warts and highlights
                            c = jit(c, 2.5)
                        elif kind == "fur":
                            col = (x * 7 + (x // 3)) % 5
                            c = lerp(c, hi, 0.3) if col == 0 else lerp(c, lo, 0.35) if col == 3 else c
                            c = jit(c, 4)
                        elif kind == "cloth":
                            if (x + y) % 2 == 0:
                                c = lerp(c, lo, 0.08)                    # weave
                            if side and fw > 3 and (x - iu0) % 4 == 3:
                                c = lerp(c, lo, 0.22)                    # folds
                            if side and y == iv1 - 1:
                                c = lerp(c, lo, 0.4)                     # frayed hem
                            if rng.random() < 0.04:
                                c = lerp(c, lo, 0.4)                     # stains
                            c = jit(c, 3)
                        elif kind == "leather":
                            if edge:
                                c = lerp(c, lo, 0.4)
                            elif (y - iv0) % 3 == 1 and (x + y) % 4 == 0:
                                c = lerp(c, hi, 0.35)                    # stitches
                            c = jit(c, 3.5)
                        elif kind == "metal":
                            if side and y == iv0:
                                c = lerp(c, hi, 0.6)                     # bright top edge
                            if edge:
                                c = lerp(c, lo, 0.35)
                            if (x * 5 + y * 3) % 17 == 0:
                                c = lerp(c, hi, 0.4)                     # rivets and glints
                            if rng.random() < 0.06:
                                c = lerp(c, lo, 0.4)                     # dents
                            c = jit(c, 3)
                        elif kind == "stone":
                            band = ((y - iv0) // 3 + (x - iu0) // 5) % 3
                            c = lerp(c, hi, 0.15) if band == 0 else lerp(c, lo, 0.12) if band == 2 else c
                            if rng.random() < 0.08:
                                c = lerp(c, lo, 0.5)                     # pits
                            if fw > 4 and (x - iu0) == ((y - iv0) * 2 + b.u) % fw and rng.random() < 0.5:
                                c = lerp(c, lo, 0.55)                    # cracks
                            if edge and rng.random() < 0.4:
                                c = lerp(c, hi, 0.3)                     # worn arrises
                            c = jit(c, 4)
                        elif kind == "marble":
                            vein = (x - iu0 + (y - iv0) * 2 + b.v) % 11
                            if vein == 0:
                                c = lerp(c, lo, 0.45)
                            elif vein == 1 and rng.random() < 0.5:
                                c = lerp(c, lo, 0.2)
                            if rng.random() < 0.03:
                                c = lerp(c, (110, 130, 110), 0.3)        # sea staining
                            c = jit(c, 2)
                        elif kind == "bronze":
                            patch = math.sin(x * 0.9 + b.u) + math.cos(y * 0.7 + b.v)
                            if patch > 1.1:
                                c = lerp(c, (176, 136, 78), 0.55)        # bare bronze showing through
                            elif patch < -1.2:
                                c = lerp(c, hi, 0.4)                     # pale verdigris bloom
                            if edge:
                                c = lerp(c, lo, 0.3)
                            c = jit(c, 3)
                        elif kind == "bone":
                            c = lerp(hi, base, fy) if side else hi
                            if rng.random() < 0.06:
                                c = lerp(c, lo, 0.5)
                            c = jit(c, 2.5)
                        elif kind == "wood":
                            g = (x - iu0) % 3 if fw >= fh else (y - iv0) % 3
                            c = lerp(c, hi, 0.25) if g == 0 else lerp(c, lo, 0.25) if g == 2 else c
                            if rng.random() < 0.04:
                                c = lerp(c, lo, 0.6)                     # knots
                            c = jit(c, 4)
                        elif kind == "moss":
                            c = hi if (x + 2 * y) % 3 == 0 else base if (x + y) % 3 == 1 else lo
                            c = jit(c, 6)
                        elif kind == "coral":
                            c = hi if (x * 3 + y * 7) % 5 == 0 else lo if (x + y) % 4 == 0 else base
                            c = jit(c, 6)
                        elif kind == "feather":
                            row = (y - iv0) % 3
                            c = lerp(c, hi, 0.3) if row == 0 else lerp(c, lo, 0.2) if row == 2 else c
                            if (x - iu0 + (y - iv0)) % 4 == 0:
                                c = lerp(c, lo, 0.15)                    # chevrons
                            c = jit(c, 3)
                        elif kind == "mist":
                            a = int(alpha * (0.55 + 0.45 * (1 - fy if side else 0.7)) * (0.85 + 0.15 * rng.random()))
                            if (x * 7 + y * 3) % 9 == 0:
                                a = int(a * 0.6)                         # torn holes
                            c = jit(c, 4)
                        elif kind == "crystal":
                            band = (x - iu0 + y - iv0) % 4
                            c = hi if band == 0 else lo if band == 3 else base
                            g = lerp(base, hi, 0.5) if band != 3 else base
                            glow[y, x] = (*[int(v) for v in g], 255)
                        elif kind == "eye":
                            mid = (iu0 + iu1 - 1) / 2
                            pupil = abs(x - mid) < 0.6 and fw >= 2
                            c = lo if pupil else hi
                            glow[y, x] = (*([lo[0], lo[1], lo[2]] if pupil else list(hi)), 255)
                        elif kind == "glow":
                            c = hi if not edge else base
                            glow[y, x] = (*[int(v) for v in (hi if not edge else base)], 255)
                        c = lerp(c, hi if face_k > 0 else lo, abs(face_k)) if kind not in ("glow", "eye", "crystal") else c
                        img[y, x] = (*[int(max(0, min(255, q))) for q in c], max(0, min(255, a)))
    return Image.fromarray(img, "RGBA"), Image.fromarray(glow, "RGBA")


# ------------------------------------------------------------------ Java output

def camel(name: str) -> str:
    return "".join(s.capitalize() for s in name.split("_"))


def extra_paths(root: Part):
    out = []

    def rec(p: Part, path: str):
        for c in p.children:
            cp = f"{path}/{c.name}" if path else c.name
            if path:
                out.append(cp)
            rec(c, cp)

    rec(root, "")
    return out


def write_java(results):
    lines = [
        "package com.projectzero.client.mob;",
        "",
        "import com.projectzero.ProjectZero;",
        "import net.minecraft.client.model.geom.ModelLayerLocation;",
        "import net.minecraft.client.model.geom.PartPose;",
        "import net.minecraft.client.model.geom.builders.CubeListBuilder;",
        "import net.minecraft.client.model.geom.builders.LayerDefinition;",
        "import net.minecraft.client.model.geom.builders.MeshDefinition;",
        "import net.minecraft.client.model.geom.builders.PartDefinition;",
        "import net.minecraftforge.client.event.EntityRenderersEvent;",
        "",
        "/**",
        " * GENERATED by {@code tools/mobs/kin.py}: do not edit by hand, change the generator and re-run it.",
        " * Every {@link KinModel} build: its layer, its extra part paths and its render flags.",
        " */",
        "public final class KinLayers {",
        "    private KinLayers() {}",
        "",
        "    /** One build: texture name, model layer, hand reach in px, extra part paths, glow skin, see-through. */",
        "    public record Build(String name, ModelLayerLocation layer, float handReach, String[] parts, boolean glow,",
        "                        boolean translucent) {}",
        "",
    ]
    for name, (root, tw, th, reach, glow, trans) in results.items():
        const = name.upper()
        paths = ", ".join(f'"{p}"' for p in extra_paths(root))
        lines.append(f"    public static final Build {const} = new Build(\"{name}\",")
        lines.append(f"            new ModelLayerLocation(ProjectZero.id(\"kin_{name}\"), \"main\"), {reach}F,")
        lines.append(f"            new String[]{{{paths}}},")
        lines.append(f"            {str(glow).lower()}, {str(trans).lower()});")
        lines.append("")
    lines.append("    public static void register(EntityRenderersEvent.RegisterLayerDefinitions event) {")
    for name in results:
        lines.append(f"        event.registerLayerDefinition({name.upper()}.layer(), KinLayers::create{camel(name)});")
    lines.append("    }")
    lines.append("")
    for name, (root, tw, th, reach, glow, trans) in results.items():
        lines.append(f"    public static LayerDefinition create{camel(name)}() {{")
        lines.append(java_layer(root, tw, th))
        lines.append("    }")
        lines.append("")
    lines.append("}")
    JAVA.write_text("\n".join(lines) + "\n")


# ------------------------------------------------------------------ main

def lowest(root: Part):
    tr = world_transforms(root, {})
    lo, hi = -99.0, 99.0
    for part in root.walk():
        if part.name not in tr:
            continue
        for b in part.boxes:
            for cx in (b.x, b.x + b.w):
                for cy in (b.y, b.y + b.h):
                    for cz in (b.z, b.z + b.d):
                        y = point(tr, part.name, (cx, cy, cz))[1]
                        lo, hi = max(lo, y), min(hi, y)
    return lo, hi


def main():
    only = None
    if "--only" in sys.argv:
        only = set(sys.argv[sys.argv.index("--only") + 1].split(","))
    out = None
    if "--preview" in sys.argv:
        out = Path(sys.argv[sys.argv.index("--preview") + 1])
        out.mkdir(parents=True, exist_ok=True)
    TEXDIR.mkdir(parents=True, exist_ok=True)
    results = {}
    for seed, (name, (builder, pal, (tw, th), reach, glow, trans)) in enumerate(BUILDS.items()):
        root = builder()
        if TARGET.get(name):
            reach = round(reach * fit(root, TARGET[name] * 16.0), 2)
        while True:
            try:
                rows = pack(root, tw, th)
                break
            except SystemExit:
                if th < tw:
                    th *= 2
                else:
                    tw *= 2
        results[name] = (root, tw, th, reach, glow, trans)
        if only and name not in only:
            continue
        tex, gl = paint(root, pal, tw, th, 101 + seed)
        tex.save(TEXDIR / f"{name}.png")
        if glow:
            gl.save(TEXDIR / f"{name}_glow.png")
        bottom, top = lowest(root)
        print(f"{name}: uv rows {rows}/{th}, feet y={bottom:.2f}, top y={top:.2f} -> {(24 - top) / 16:.2f} blocks")
        if out:
            size = (24 - top)
            sc = 520.0 / max(18.0, size + 6)
            for vname, view in (("front", (30, 8)), ("side", (90, 4)), ("back", (210, 12))):
                render(root, tex, {}, view=view, size=(560, 600), scale=sc,
                       center=np.array([0, 24 - size / 2, 0], float)).save(out / f"{name}_{vname}.png")
    write_java(results)


if __name__ == "__main__":
    main()
