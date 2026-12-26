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
import re
import sys
from pathlib import Path

import numpy as np
from PIL import Image

sys.path.insert(0, str(Path(__file__).parent))
from mobmodel import Part, pack, name_details, face_regions, java_layer, render, world_transforms, point  # noqa: E402
import joints  # noqa: E402
import anatomy as A  # noqa: E402
from anatomy import kid, sb, lock  # noqa: E402

ROOT = Path(__file__).resolve().parents[2]
JAVA = ROOT / "src/main/java/com/projectzero/client/mob/KinLayers.java"
TEXDIR = ROOT / "src/main/resources/assets/projectzero/textures/entity/kin"

DETAIL = re.compile(r"(?:d|blink)\d+")
BONES = ("head", "body", "right_arm", "left_arm", "right_leg", "left_leg")


# ------------------------------------------------------------------ building helpers

def mirror(p: Part) -> Part:
    """Deep copy of a left-side (+x) part as its right-side twin."""
    q = copy.deepcopy(p)
    for part in q.walk():
        part.name = part.name if part.name.startswith("?") else part.name.replace("left", "right") if "left" in part.name else part.name + "_r"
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


# ------------------------------------------------------------------ shared by the builds

# materials every palette can use without listing them: faces, hands, wet mouths
COMMON = {
    "socket": ("bone", (22, 17, 18), (34, 27, 28), (10, 8, 9)),
    "mouth": ("skin", (122, 48, 52), (156, 74, 76), (74, 24, 30)),
    "tongue": ("skin", (170, 84, 88), (204, 118, 118), (112, 48, 54)),
    "glint": ("bone", (236, 236, 232), (255, 255, 255), (190, 190, 186)),
}


def bent_limb(bone: Part, l, mats, w, joint=None, bend=0.2, share=0.5, cuts=2):
    """An arm or leg with a bent elbow or knee whose end stays exactly l below the bone's pivot, so weapons and feet
    keep their place. bend > 0 puts the joint behind the limb (elbow), bend < 0 in front of it (knee).
    mats: (upper, lower) materials; w: (top, middle, middle, end) widths. Returns (upper, lower, end)."""
    b2 = -math.asin(max(-0.9, min(0.9, math.sin(bend) * share / (1 - share))))
    a, b, e = A.leg(bone, 1, l, [(bend, share, w[0], w[1], w[0] * 1.06, w[1] * 1.06, mats[0]), (b2, 1 - share, w[2], w[3], w[2] * 1.06, w[3] * 1.06, mats[1])])
    if joint:
        z = 0.42 if bend > 0 else -0.42
        b.box(joint, -w[2] * 0.36, -w[2] * 0.42, z * w[2] - w[2] * 0.3, w[2] * 0.72, w[2] * 0.84, w[2] * 0.6)
    return a, b, e


def twins(head):
    """(part, sign) for things placed by sign on a part that is not mirrored afterwards."""
    return ((head, 1), (head, -1))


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
    skin, dark, light = "skin", "skin_dark", "skin_light"
    root = Part("root")
    # head: wide skull pushed forward of the neck, sunken eyes under a heavy brow, long hooked nose, a jaw full of crooked teeth
    head = Part("head", (0, 10.2, -1.8), (0, 0, 0))
    head.box(skin, -3.0, -5.0, -3.0, 6.0, 4.4, 4.8)
    head.box(skin, -2.5, -5.6, -2.4, 5.0, 0.8, 3.8)
    head.box(dark, -1.5, -5.9, -1.4, 3.0, 0.5, 2.6)                  # scabby crown
    head.box(skin, -2.2, -2.2, -3.7, 4.4, 1.6, 2.4)                  # upper jaw pushed out
    head.box("socket", -2.0, -0.8, -3.65, 4.0, 0.7, 2.0)
    jaw = kid(head, (0, -0.3, -1.6), (0.10, 0, 0))                   # undershot jaw
    jaw.box(skin, -2.3, 0, -2.6, 4.6, 1.2, 3.2)
    jaw.box(dark, -1.3, 0.8, -2.8, 2.6, 0.7, 1.6)
    for i, x in enumerate((-1.9, -1.1, -0.2, 0.7, 1.5)):
        A.fang(jaw, "tooth", (x, 0.1, -2.35), (0.9, 0.55, 0.7, 0.5, 1.1)[i], 0.45, (0, 0, (i - 2) * 0.09), up=True)
        if i % 2 == 0:
            A.fang(head, "tooth", (x + 0.3, -0.9, -3.45), 0.6, 0.42)
    for s in (1, -1):
        A.eye(head, s, (1.55, -3.35, -3.1), 1.25, 0.8, ("socket", "eye"), yaw=0.22, tilt=0.30, brow=dark, slit="socket")
        sb(kid(head, (s * 1.9, -2.3, -3.1), (0.1, s * -0.4, s * 0.25)), skin, s, -0.9, -0.4, -0.5, 1.8, 0.9, 1.2)   # cheekbone
        A.shard(head, dark, (s * 1.0, -5.5, 0.6), (-0.6, 0, s * 0.3), 0.7, 0.9)   # warts
    if v != "goblin_hexer":                                           # the hexer's nose is under its mask
        nose = head.add(Part("nose", (0, -3.3, -3.2), (0.35, 0, 0)))
        nose.box(skin, -0.6, 0, -2.0, 1.2, 1.2, 2.4)
        n2 = kid(nose, (0, 0.3, -1.8), (0.5, 0, 0))
        n2.box(skin, -0.5, -0.3, -1.3, 1.0, 1.1, 1.6)
        n2.box(dark, -0.32, 0.4, -1.7, 0.64, 0.9, 0.8)                   # hooked tip
        for s in (1, -1):
            sb(nose, dark, s, 0.45, 0.6, -1.3, 0.45, 0.6, 0.9)
    ear = Part("ear_left", (2.8, -3.3, -0.6), (0.1, -0.55, -0.22))   # long ears: a ribbed shell with a torn edge
    for i in range(5):
        q = kid(ear, (0.2, 0.2, 0), (0, 0, -0.42 + i * 0.2))
        q.box(skin, 0, -0.4, -0.3, 5.6 - abs(i - 2) * 1.0, 0.95, 0.55)
        q.box("ear_in", 0.6, -0.2, -0.42, 3.6 - abs(i - 2) * 0.7, 0.5, 0.2)
    ear.box(skin, 5.2, -0.4, -0.2, 1.3, 0.8, 0.4)
    ear.box(skin, 6.3, -0.15, -0.15, 0.7, 0.4, 0.3)
    ear.box(dark, 2.0, -1.55, -0.35, 0.7, 0.5, 0.7)
    ear.box("rust", 3.0, 1.0, -0.5, 0.4, 1.1, 1.0)                   # ring
    pair(head, ear)

    # body: hunched short torso, pot belly with a navel, ribs, knobbly spine, rope belt and rags
    body = Part("body", (0, 10.2, 0), (0, 0, 0))
    torso = body.add(Part("torso", (0, 0, 0), (0.28, 0, 0)))
    torso.box(skin, -1.5, -1.0, -2.2, 3.0, 1.6, 2.8)
    torso.box(skin, -2.8 * big, -0.4, -2.0, 5.6 * big, 3.8, 4.2)
    torso.box(light, -2.6 * big, 3.0, -2.6, 5.2 * big, 3.4, 4.6)
    torso.box(light, -2.0 * big, 3.4, -3.2, 4.0 * big, 2.6, 1.2)
    torso.box(dark, -0.25, 4.6, -3.35, 0.5, 0.5, 0.3)
    torso.box(skin, -2.0, 2.6, 1.6, 4.0, 3.0, 1.2)
    for s in (1, -1):
        sb(torso, skin, s, 0.2, 0.6, -2.4, 2.3 * big, 1.6, 0.7)
        for i in range(3):
            sb(kid(torso, (s * 1.0, 2.3 + i * 0.55, -2.2 - i * 0.12), (0, 0, s * 0.25)), dark, s, 0, 0, -0.2, 1.7 * big, 0.25, 0.4)
    for i in range(6):
        q = kid(torso, (0, 0.0 + i * 0.95, 2.1 + (0.5 if i in (2, 3) else 0)), (-0.4, 0, 0))
        q.box(dark, -0.5, -0.4, -0.2, 1.0, 0.8, 0.8)
    for i in range(2):                                                # rope belt, two turns and a knot
        torso.box("leather", -2.8 * big, 5.5 + i * 0.55, -2.95 + i * 0.1, 5.6 * big, 0.5, 5.2)
    kid(torso, (1.5, 5.9, -3.0), (0, 0, 0.3)).box("leather", -0.5, -0.4, -0.5, 1.0, 1.0, 0.8)
    kid(torso, (1.7, 6.4, -3.1), (-0.1, 0, 0.15)).box("leather", -0.2, 0, -0.2, 0.4, 2.4, 0.4)
    loin = torso.add(Part("sway_loin", (0, 6.2, -2.7), (-0.25, 0, 0)))
    A.drape(loin, "cloth", 3.8, 3.6, 3, rag=0.4, seed=3, alt="cloth_dark", fold=0.25)
    back = torso.add(Part("sway_loin_back", (0, 6.2, 2.0), (0.0, 0, 0)))
    A.drape(back, "cloth_dark", 4.4, 3.2, 3, rag=0.4, seed=5, alt="cloth", fold=0.25)

    # arms: thin and long, sinewy, wrapped wrists, hands with long clawed fingers
    arm = Part("left_arm", (3.3 * big, 10.9, -0.8), (0, 0, -0.06))
    arm.box(skin, -1.0, -0.9, -1.1, 2.1, 1.8, 2.2)
    a, b, e = bent_limb(arm, 7.8, (skin, skin), (1.7, 1.3, 1.6, 1.2), dark, 0.24)
    for i in range(3):
        kid(b, (0, 1.7 + i * 0.6, 0), (0.1 * (-1) ** i, 0, 0.12 * (-1) ** i)).box("cloth", -0.85, -0.25, -0.9, 1.7, 0.5, 1.8)
    A.hand(e, 1, 1.9, skin, "nail", fingers=3, fl=1.6, palm=1.2, y=-0.1, claw=0.6, splay=0.12, curl=0.4)

    # legs: short and bowed with knobbly knees and big splayed feet
    leg = Part("left_leg", (1.7 * big, 16.6, 1.6), (0, 0, 0))
    leg.box(skin, -1.25, -0.4, -1.5, 2.5, 1.4, 3.0)
    a, b, e = bent_limb(leg, 6.5, (skin, skin), (2.4, 1.7, 1.8, 1.4), dark, -0.42)
    A.paw(e, 1, 3.0, 3.6, dark, skin, "nail", toes=3, h=0.9, cl=0.8)
    kid(e, (0, 0.5, 0.7), (0, 0, 0)).box(dark, -0.8, -0.4, 0, 1.6, 0.8, 0.9)
    return root, head, body, torso, arm, leg


def carved_pole(tot: Part):
    """Three grimacing faces up a wooden post, with horns, feathers and rags on top. The bearer's and the planted one."""
    tot.box("wood", -1.3, -9.0, -0.6, 2.6, 14.0, 2.4)
    A.bark(tot, "wood", 2.6, 14.0, 2.4, n=8, y=-9.0, seed=4, z=0.6)
    for i, y in enumerate((-8.8, -5.4, -2.0)):                       # three carved faces, each a different grimace
        tot.box("wood", -1.9, y, -1.1, 3.8, 2.6, 1.0)
        tot.box("wood", -2.2, y - 0.3, -1.4, 4.4, 0.7, 1.4)
        tot.box("wood", -0.35, y + 0.4, -1.7, 0.7, 1.1, 0.9)
        tot.box("socket", -1.3, y + 1.7, -1.25, 2.6, 0.7 - i * 0.15, 0.4)
        for s in (1, -1):
            e_ = kid(tot, (s * 0.95, y + 0.9, -1.2), (0, 0, s * (0.35 - i * 0.35)))
            e_.box("socket", -0.55, -0.35, -0.15, 1.1, 0.7, 0.4)
            e_.box("paint", -0.35, -0.2, -0.3, 0.7, 0.4, 0.3)
            for k in range(2):
                A.fang(tot, "tooth", (s * (0.4 + k * 0.6), y + 1.7, -1.3), 0.5, 0.35)
            q = kid(tot, (s * 1.9, y + 1.0, -0.4), (0, s * -0.4, s * -0.25))
            sb(q, "wood", s, 0, -0.6, -0.3, 1.4, 1.2, 0.6)
            sb(q, "paint", s, 0.3, -0.3, -0.42, 0.9, 0.5, 0.2)
    for s in (1, -1):
        A.horn(tot, s, "bone", (0.8, -9.0, 0.4), (0, 0, 1.2), ((1.8, 1.2, 0, 0), (1.7, 0.9, 0, -0.5), (1.6, 0.6, 0, -0.5)))
    for i in range(5):
        A.lock(tot, "feather", ((i - 2) * 0.6, -9.0, 0.8), (-0.35, 0, (i - 2) * 0.22), 0.8, 3.4 - abs(i - 2) * 0.4, 0.3, tip="paint", up=True)
    for i, x in enumerate((-2.4, 2.4)):
        A.drape(tot.add(Part(f"sway_totem_rag_{i}", (x, -9.0, 0.3), (0, 0, 0))), "paint", 1.4, 4.6, 2, rag=0.4, t=0.3)


def war_totem() -> Part:
    """The totem once it is planted: the bearer's pole, thicker, wedged in stones, a skin drum lashed to it and skulls hung off."""
    root = Part("root")
    pole = root.add(Part("pole", (0, 16.5, 0), (0, 0, 0)))
    carved_pole(pole)
    for y in (-7.0, -3.6, 0.6):                                            # rope lashings between the faces
        pole.box("leather", -1.5, y + 1.0, -0.85, 3.0, 0.6, 2.9)
        kid(pole, (1.0, y + 1.3, -0.9), (0, 0, 0.5)).box("leather", -0.4, -0.6, -0.3, 0.8, 1.2, 0.6)
    pole.box("wood", -1.7, 1.4, -1.0, 3.4, 6.0, 3.2)
    for i in range(7):                                                     # stones and wedges round the foot
        a = i * math.tau / 7
        q = kid(pole, (math.sin(a) * 2.7, 7.5, 0.6 + math.cos(a) * 2.7), (0, a + i * 0.4, 0))
        A.rock(q, "stone", -1.3, -1.9 - (i % 3) * 0.4, -1.0, 2.6, 1.9 + (i % 3) * 0.4, 2.0, 0.2)
    for i in range(4):
        a = i * math.pi / 2 + 0.78
        A.shard(pole, "wood", (math.sin(a) * 3.0, 6.6, 0.6 + math.cos(a) * 3.0), (0.5 * math.cos(a), 0, -0.5 * math.sin(a)), 0.7, 2.6)
    drum = kid(pole, (0, 3.6, -1.3), (0.12, 0, 0))                         # war drum
    for i in range(8):
        a = i * math.pi / 4
        q = kid(drum, (0, 0, 0), (0, 0, a))
        q.box("wood", -0.95, -2.3, -1.6, 1.9, 0.6, 2.0)
        q.box("bone", -0.85, -2.05, -1.8, 1.7, 1.2, 0.4)
        q.box("bone", -0.18, -2.5, -1.4, 0.36, 0.4, 0.36)
    drum.box("bone", -1.5, -1.5, -1.78, 3.0, 3.0, 0.4)
    kid(drum, (0, 0, -1.85), (0, 0, 0.78)).box("paint", -0.9, -0.25, 0, 1.8, 0.5, 0.2)
    kid(drum, (0, 0, -1.86), (0, 0, -0.78)).box("paint", -0.9, -0.25, 0, 1.8, 0.5, 0.2)
    bar = kid(pole, (0, -9.2, 0.5), (0, 0, 0.04))                          # crossbar with skulls hanging from it
    bar.box("wood", -5.0, -0.5, -0.5, 10.0, 1.0, 1.0)
    for s in (1, -1):
        bar.box("leather", s * 1.6 - 0.5, -0.65, -0.65, 1.0, 1.3, 1.3)
        h = bar.add(Part(f"sway_skull_{'l' if s > 0 else 'r'}", (s * 4.2, 0.4, 0), (0, 0, 0)))
        h.box("leather", -0.15, 0, -0.15, 0.3, 1.6, 0.3)
        h.box("bone", -1.0, 1.5, -1.0, 2.0, 1.6, 2.0)
        h.box("bone", -0.6, 3.0, -1.1, 1.2, 0.7, 1.2)
        h.box("socket", -0.7, 2.1, -1.12, 0.5, 0.6, 0.3)
        h.box("socket", 0.2, 2.1, -1.12, 0.5, 0.6, 0.3)
        for i in range(3):
            A.lock(h, "feather", ((i - 1) * 0.5, 3.2, 0.7), (0.15, 0, (i - 1) * -0.25), 0.6, 2.4, 0.3, tip="paint")
    return root


def goblin(v: str) -> Part:
    root, head, body, torso, arm, leg = goblin_body(v)
    rh = None
    if v == "goblin_cutter":
        hood = head.add(Part("hood", (0, -5.2, -0.6), (0, 0, 0)))
        hood.box("cloth_dark", -3.0, -0.9, -2.4, 6.0, 1.2, 5.4)
        for i in range(3):                                            # folded cloth round the skull
            q = kid(hood, (0, 0.1 + i * 0.15, -2.6), (0.2 - i * 0.12, 0, 0))
            q.box("cloth_dark" if i % 2 == 0 else "cloth", -3.35 - i * 0.08, 0.1 + i * 0.7, -0.4 + i * 0.5, 6.7 + i * 0.16, 0.9, 5.6 - i * 0.3)
        A.drape(hood, "cloth_dark", 6.6, 4.2, 4, at=(0, 0.6, 2.8), rx=0.12, rag=0.25, alt="cloth", t=0.6)
        for s in (1, -1):
            A.drape(hood, "cloth_dark", 2.6, 3.6, 2, at=(s * 3.2, 0.8, 1.4), face=math.pi / 2, rx=0.04 * s, rag=0.2, t=0.5)
        A.drape(head.add(Part("sway_hood_tail", (0, -3.6, 2.4), (0.4, 0, 0))), "cloth", 2.8, 4.6, 2, rag=0.35)
        A.straps(torso, "leather", "metal", 5.6, 4.8, 0.0, 5.4)
        for i in range(3):                                            # throwing blades on the strap
            q = kid(torso, (1.4 - i * 1.3, 1.3 + i * 1.2, -2.8), (0, 0, -0.5))
            q.box("metal", -0.3, -0.7, -0.15, 0.6, 1.4, 0.3)
            q.box("wood", -0.2, -1.3, -0.15, 0.4, 0.7, 0.3)
        q = kid(torso, (3.0, 5.4, 0.4), (0.25, 0, -0.1))
        q.box("leather", -0.5, 0, -0.8, 1.0, 3.2, 1.5)
        q.box("rust", -0.55, 2.7, -0.85, 1.1, 0.6, 1.6)
        q.box("wood", -0.3, -1.6, -0.4, 0.6, 1.7, 0.8)
        sack = kid(torso, (0.6, 1.2, 2.9), (0.1, 0, 0.15))             # bulging loot sack
        sack.box("cloth", -1.8, 0, -0.8, 3.6, 3.2, 2.2)
        sack.box("cloth", -1.4, 0.5, 0.9, 2.8, 2.2, 1.0)
        sack.box("leather", -0.9, -0.5, -0.4, 1.8, 0.6, 1.4)
        sack.box("rust", 0.9, -0.9, 0.2, 0.5, 1.3, 0.5)
        rh = Part("knife", (0, 9.2, 0), (0, 0, 0))
        rh.box("wood", -0.4, -0.45, -1.2, 0.8, 0.9, 2.4)
        for z in (-0.8, 0.0, 0.8):
            rh.box("leather", -0.5, -0.55, z, 1.0, 1.1, 0.35)
        rh.box("metal", -0.5, -0.9, -1.7, 1.0, 1.9, 0.5)
        rh.box("metal", -0.2, -0.75, -3.8, 0.4, 1.3, 2.3)
        k = kid(rh, (0, -0.1, -3.6), (0.22, 0, 0))
        k.box("metal", -0.2, -0.65, -2.0, 0.4, 1.2, 2.2)
        k2 = kid(k, (0, 0, -1.9), (0.25, 0, 0))
        k2.box("rust", -0.18, -0.6, -1.4, 0.36, 0.9, 1.6)
        k2.box("rust", -0.15, -0.5, -2.0, 0.3, 0.5, 0.7)
        for z in (-2.4, -3.2):
            rh.box("rust", -0.25, 0.45, z, 0.5, 0.35, 0.4)
    elif v == "goblin_slinger":
        cap = head.add(Part("cap", (0, -5.0, -0.6), (-0.08, 0, 0)))
        cap.box("leather", -3.2, -0.6, -2.9, 6.4, 1.6, 5.8)
        cap.box("leather", -2.6, -1.4, -2.2, 5.2, 1.0, 4.6)
        cap.box("cloth", -0.35, -1.7, -2.8, 0.7, 0.6, 5.6)              # seams and stitches
        for s in (1, -1):
            q = kid(cap, (s * 3.0, 0.8, 0.6), (0, 0, s * -0.08))
            sb(q, "leather", s, -0.3, 0, -1.6, 0.6, 2.8, 2.4)
            sb(q, "leather", s, -0.2, 2.6, -1.0, 0.4, 1.4, 1.0)
            sb(cap, "metal", s, 0.9, -0.3, -3.1, 1.6, 1.0, 0.4)          # goggles pushed up
            sb(cap, "paint", s, 1.2, -0.1, -3.25, 1.0, 0.6, 0.3)
        cap.box("leather", -3.25, -0.1, -3.0, 6.5, 0.4, 0.4)
        A.belt(torso, "leather", "metal", 5.8, 5.4, 4.7, 0.8, pouch="leather")
        for i, (x, y, z) in enumerate(((2.0, 4.6, -3.7), (2.6, 4.4, -3.3), (1.6, 4.3, -3.2), (-2.4, 4.6, -3.6))):
            kid(torso, (x, y, z), (0.3 * i, 0.5 * i, 0)).box("stone", -0.45, -0.45, -0.45, 0.9, 0.9, 0.9)
        A.straps(torso, "cloth", "metal", 5.6, 4.6, 0.0, 5.0, s=-1)
        A.skirt(torso, "cloth", 6.0, 4.6, -0.6, 1.8, 4, rag=0.35, alt="cloth_dark", lean=-0.3)
        rh = Part("sling", (0, 9.4, 0), (0, 0, 0))
        rh.box("leather", -0.4, -0.4, -0.5, 0.8, 0.8, 1.0)
        cd = rh.add(Part("sway_sling_cord", (0, 0.2, 0), (0.1, 0, 0)))
        for s in (1, -1):
            cd.box("leather", s * 0.35 - 0.12, 0, -0.12, 0.24, 3.3, 0.24)
        cd.box("leather", -0.9, 3.0, -0.9, 1.8, 0.5, 1.8)
        for s in (1, -1):
            cd.box("leather", s * 0.8 - 0.15, 2.4, -0.8, 0.3, 0.8, 1.6)
        kid(cd, (0, 2.7, 0), (0.4, 0.6, 0)).box("stone", -0.55, -0.55, -0.55, 1.1, 1.1, 1.1)
    elif v == "goblin_hexer":
        mask = head.add(Part("mask", (0, -3.0, -3.7), (0, 0, 0)))        # bird-skull mask, cracked, tied with cord
        mask.box("bone", -2.7, -2.6, -0.5, 5.4, 2.0, 0.8)
        mask.box("bone", -2.0, -3.3, -0.3, 4.0, 0.9, 0.8)
        for s in (1, -1):
            sb(mask, "bone", s, 0.4, -0.7, -0.5, 1.9, 1.5, 0.8)
            q = kid(mask, (s * 1.45, -0.95, -0.55), (0, s * -0.2, s * -0.25))
            q.box("socket", -0.85, -0.65, -0.15, 1.7, 1.2, 0.4)
            q.box("eye", -0.5, -0.4, -0.3, 1.0, 0.7, 0.3)
            sb(mask, "leather", s, 2.5, -1.8, -0.2, 0.4, 0.5, 5.0)
            sb(mask, "paint", s, 0.6, 0.0, -0.65, 1.4, 0.3, 0.3)
        bk = kid(mask, (0, -0.8, -0.6), (0.12, 0, 0))
        bk.box("bone", -0.7, 0, -1.8, 1.4, 1.3, 2.0)
        b2 = kid(bk, (0, 0.1, -1.6), (0.35, 0, 0))
        b2.box("bone", -0.5, 0, -1.6, 1.0, 1.0, 1.8)
        kid(b2, (0, 0.1, -1.4), (0.5, 0, 0)).box("bone", -0.3, 0, -1.2, 0.6, 0.7, 1.3)
        mask.box("socket", -0.12, -3.2, -0.62, 0.24, 1.6, 0.3)
        for i, x in enumerate((-2.0, 0.0, 2.0)):
            fe = head.add(Part(f"sway_feather_{i}", (x * 0.8, -5.0, 1.8), (-0.5, 0, x * 0.12)))
            for k in range(2):
                q = kid(fe, ((k - 0.5) * 0.7, 0, 0.3 * k), (-0.25 * k, 0, (k - 0.5) * 0.3))
                q.box("feather", -0.45, -3.4 + k * 0.6, -0.12, 0.9, 3.4 - k * 0.6, 0.24)
                q.box("paint" if k else "feather", -0.3, -4.6 + k * 0.7, -0.1, 0.6, 1.3, 0.2)
                q.box("bone", -0.08, -4.0, -0.2, 0.16, 4.0, 0.4)
        for i, x in enumerate((-2.0, 2.0)):
            bd = torso.add(Part(f"sway_beads_{i}", (x * 0.6, 0.6, -2.9), (-0.25, 0, 0)))
            for k in range(4):
                bd.box("bone" if k % 2 else "paint", -0.3, k * 0.75, -0.3, 0.6, 0.6, 0.6)
            bd.box("hexglow", -0.45, 3.0, -0.45, 0.9, 0.9, 0.9)
        for r in range(2):                                             # ragged shawl of strips and feathers
            A.skirt(torso, "cloth", 6.2 - r * 0.9, 4.6 - r * 0.6, -0.9 + r * -0.2, 2.8 - r * 0.9, 4, rag=0.4, alt="feather" if r else "cloth_dark", lean=-0.35)
        A.drape(torso.add(Part("sway_shawl", (0, 0.4, 2.4), (0.0, 0, 0))), "cloth", 5.6, 5.4, 4, rag=0.35, alt="cloth_dark", hem=None)
        rh = Part("staff", (0, 9.0, 0), (-0.45, 0, 0))
        for i, (z, l) in enumerate(((2.0, 4.6), (-2.4, 4.8), (-7.0, 5.0))):   # crooked staff of three warped pieces
            kid(rh, (0.12 * (-1) ** i, 0.12 * i, z), (0.05 * (-1) ** i, 0.05 * (-1) ** i, 0.3 * i)).box("wood", -0.45, -0.45, -l + 2.4, 0.9, 0.9, l)
            rh.box("leather", -0.55, -0.55, z - 1.8, 1.1, 1.1, 0.6)
        c = kid(rh, (0, 0, -9.2), (-0.5, 0, 0))
        c.box("wood", -0.4, -0.4, -2.4, 0.8, 0.8, 2.6)
        c = kid(c, (0, 0, -2.2), (1.1, 0, 0))
        c.box("wood", -0.35, -0.35, -2.0, 0.7, 0.7, 2.2)
        sk = rh.add(Part("fetish", (0, 0.6, -12.6), (0, 0, 0)))           # a small horned skull swinging from the crook
        sk.box("bone", -1.0, -2.0, -0.9, 2.0, 1.5, 1.9)
        sk.box("bone", -0.65, -0.7, -1.2, 1.3, 0.7, 1.2)
        for s in (1, -1):
            sb(sk, "socket", s, 0.15, -1.6, -1.05, 0.7, 0.7, 0.3)
            sb(sk, "hexglow", s, 0.3, -1.4, -1.15, 0.4, 0.4, 0.3)
            A.shard(sk, "bone", (s * 0.8, -1.8, 0), (0, 0, s * 0.8), 0.5, 1.4)
            sb(sk, "socket", s, 0.05, -0.25, -1.3, 0.2, 0.4, 0.2)
        A.drape(sk.add(Part("sway_fetish_rag", (0, -0.2, 0.7), (0.2, 0, 0))), "cloth", 1.6, 3.2, 2, rag=0.4, t=0.3)
    elif v == "goblin_totem_bearer":
        for i, y in enumerate((0.9, 1.9, 3.8)):
            for s in (1, -1):
                sb(kid(torso, (0, y, -2.6 - (0.7 if i == 2 else 0)), (0, 0, s * 0.3)), "paint", s, 0.2, 0, -0.15, 2.4, 0.5, 0.4)
        for s in (1, -1):
            sb(head, "paint", s, 0.6, -2.5, -3.95, 1.2, 0.4, 0.4)
            q = kid(torso, (s * 2.1, -0.6, -2.4), (0.05, 0, s * -0.06))   # carrying straps with bone toggles
            q.box("leather", -0.5, 0, -0.3, 1.0, 6.2, 0.6)
            q.box("bone", -0.7, 2.2, -0.5, 1.4, 0.5, 0.5)
            q.box("leather", -0.5, -0.3, -0.2, 1.0, 0.6, 5.0)
        A.belt(torso, "leather", "metal", 6.4, 5.6, 5.2, 1.0, pouch="leather")
        tot = torso.add(Part("back_totem", (0, 0.2, 2.9), (-0.12, 0, 0)))
        carved_pole(tot)
        rh = Part("club", (0, 9.2, 0), (-0.3, 0, 0))
        rh.box("wood", -0.5, -0.5, -7.5, 1.0, 1.0, 9.0)
        for z in (-1.4, -0.4, 0.6):
            rh.box("leather", -0.62, -0.62, z, 1.24, 1.24, 0.5)
        rh.box("wood", -0.8, -0.8, 1.2, 1.6, 1.6, 0.7)
        rh.box("wood", -1.2, -1.2, -10.0, 2.4, 2.4, 3.4)
        kid(rh, (0, 0, -8.4), (0, 0, 0.78)).box("wood", -1.15, -1.15, -1.3, 2.3, 2.3, 2.8)
        rh.box("rust", -1.35, -1.35, -7.6, 2.7, 2.7, 0.6)
        for k in range(8):                                              # stone teeth hammered in
            a = k * math.pi / 4
            q = kid(rh, (math.sin(a) * 1.2, -math.cos(a) * 1.2, -8.0 - (k % 2) * 1.2), (0, 0, a))
            A.shard(q, "stone", (0, 0, 0), (0.25, 0, 0), 0.7, 1.3)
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
    skin, dark = "skin", "skin_dark"
    root = Part("root")
    head = Part("head", (0, 1.4, -1.6), (0, 0, 0))
    head.box(skin, -3.4, -6.8, -3.4, 6.8, 4.6, 6.6)
    head.box(skin, -2.9, -7.4, -2.6, 5.8, 0.9, 5.2)
    head.box(skin, -2.9, -3.0, -3.9, 5.8, 1.6, 4.0)
    head.box("socket", -2.7, -1.9, -4.0, 5.4, 0.9, 2.4)
    jaw = kid(head, (0, -1.4, -1.6), (0.05, 0, 0))                     # heavy undershot jaw with tusks
    jaw.box(skin, -3.5, 0, -3.0, 7.0, 2.0, 4.6)
    jaw.box(skin, -2.8, 0.4, -3.8, 5.6, 1.7, 1.4)
    jaw.box("lip", -2.8, -0.3, -3.7, 5.6, 0.6, 1.0)
    jaw.box(dark, -1.5, 1.5, -4.1, 3.0, 0.9, 1.4)
    for s in (1, -1):
        A.horn(jaw, s, "tooth", (2.3, 0.2, -3.2), (0.1, 0, 0.12), ((1.3, 1.0, 0, 0), (1.1, 0.7, 0.2, 0.12), (0.8, 0.4, 0.2, 0.1)))
        for i in range(2):
            A.fang(jaw, "tooth", (s * (0.45 + i * 0.85), -0.1, -3.4), 0.8 - i * 0.15, 0.6, up=True)
            A.fang(head, "tooth", (s * (0.5 + i * 0.95), -1.7, -3.75), 0.7, 0.55)
        A.eye(head, s, (1.65, -4.5, -3.5), 1.5, 0.85, ("socket", "eye"), yaw=0.18, tilt=0.28, brow=dark, slit="socket")
        sb(kid(head, (s * 2.4, -3.2, -3.5), (0.1, s * -0.4, s * 0.2)), skin, s, -1.0, -0.5, -0.5, 2.0, 1.1, 1.4)
        sb(head, dark, s, 3.2, -2.6, -2.6, 0.5, 2.0, 3.0)
    n = kid(head, (0, -4.6, -3.5), (-0.15, 0, 0))                       # flat broken nose
    n.box(skin, -0.7, 0, -0.9, 1.4, 1.6, 1.2)
    n.box(skin, -1.25, 0.9, -1.2, 2.5, 1.0, 1.4)
    n.box(dark, -0.9, -0.1, -1.0, 1.8, 0.35, 0.6)
    for s in (1, -1):
        sb(n, "socket", s, 0.3, 1.35, -1.3, 0.55, 0.4, 0.3)
    ear = Part("ear_left", (3.3, -4.4, -0.2), (0.15, -0.45, -0.12))
    for i in range(4):
        q = kid(ear, (0.1, 0.1, 0), (0, 0, -0.36 + i * 0.22))
        q.box(skin, 0, -0.45, -0.3, 4.4 - abs(i - 1.3) * 0.9, 1.0, 0.6)
        q.box(dark, 0.5, -0.2, -0.42, 2.8 - abs(i - 1.3) * 0.6, 0.45, 0.2)
    ear.box("trim", 1.6, 0.9, -0.5, 0.4, 0.9, 1.0)
    pair(head, ear)

    body = Part("body", (0, 1.4, 0), (0, 0, 0))
    torso = body.add(Part("torso", (0, 0, 0), (0.12, 0, 0)))
    torso.box(skin, -3.4, -1.6, -2.3, 6.8, 2.2, 4.6)                    # bull neck / trapezius
    torso.box(skin, -4.8, 0, -2.8, 9.6, 6.6, 5.8)
    torso.box("metal", -4.9, 0.8, -3.5, 9.8, 3.4, 1.2)                  # breastplate in three plates with a keel
    torso.box("metal", -4.4, 3.8, -3.3, 8.8, 2.4, 1.2)
    for s in (1, -1):
        q = kid(torso, (s * 0.2, 0.8, -3.5), (0, s * -0.12, 0))
        sb(q, "metal", s, 0, 0, -0.6, 4.4, 3.2, 1.0)
        sb(q, "trim", s, 0, -0.2, -0.75, 4.5, 0.5, 1.2)
        sb(q, "trim", s, 0.4, 3.0, -0.72, 3.8, 0.35, 0.6)
        for i in range(3):
            sb(q, "trim", s, 0.8 + i * 1.4, 0.6, -0.85, 0.5, 0.5, 0.4)
        sb(torso, "leather", s, 4.6, 1.4, -2.6, 0.7, 1.2, 5.4)           # side straps
        sb(torso, "leather", s, 4.5, 3.8, -2.6, 0.7, 1.2, 5.4)
        sb(torso, "leather", s, 2.4, -1.0, -3.3, 1.4, 2.2, 6.4)
    torso.box("metal", -0.5, 0.8, -4.6, 1.0, 5.6, 0.8)
    torso.box("metal", -4.6, 0.6, 2.6, 9.2, 5.6, 0.9)
    for i in range(3):
        torso.box("metal", -1.0 - i * 0.2, 0.8 + i * 1.8, 3.2, 2.0 + i * 0.4, 1.5, 0.8)
    torso.box("cloth_dark", -4.2, 6.2, -2.7, 8.4, 2.6, 5.4)             # quilted gambeson belly
    for i in range(6):
        torso.box("cloth_dark", -4.0 + i * 1.4, 6.3, -3.0, 1.1, 2.3, 0.6)
        torso.box("cloth_dark", -4.0 + i * 1.4, 6.3, 2.4, 1.1, 2.3, 0.6)
    A.belt(torso, "leather", "trim", 9.2, 6.0, 8.4, 1.4, pouch="leather")
    for side in (1, -1):
        t = torso.add(Part(f"sway_tasset_{'l' if side > 0 else 'r'}", (side * 2.4, 9.6, -2.9), (-0.12, 0, 0)))
        for i in range(3):                                             # tassets of three lames
            w = 4.2 - i * 0.3
            t.box("metal", -w / 2, i * 1.25, -0.5 - i * 0.12, w, 1.5, 0.9)
            t.box("trim", -w / 2 - 0.05, i * 1.25 + 1.2, -0.6 - i * 0.12, w + 0.1, 0.35, 1.05)
            for s in (1, -1):
                t.box("trim", s * w * 0.36 - 0.2, i * 1.25 + 0.4, -0.75 - i * 0.12, 0.4, 0.4, 0.4)
    A.drape(torso.add(Part("sway_fauld_back", (0, 9.6, 2.7), (0.02, 0, 0))), "cloth", 7.4, 4.6, 5, rag=0.2, alt="cloth_dark", t=0.6)
    for s in (1, -1):
        A.drape(torso, "cloth", 4.4, 4.0, 3, at=(s * 4.4, 9.6, 0), face=math.pi / 2, rx=0.08 * s, rag=0.25, t=0.5)

    arm = Part("left_arm", (6.2, 2.8, 0), (0, 0, -0.05))
    arm.box(skin, -1.9, -1.4, -2.0, 3.8, 2.6, 4.0)
    a, b, e = bent_limb(arm, 9.8, (skin, skin), (3.5, 2.9, 3.4, 2.5), dark, 0.22)
    a.box(skin, -1.4, 1.2, -2.1, 2.8, 2.4, 1.0)                         # biceps
    pd = arm.add(Part("pauldron_left", (0.4, -1.4, 0), (0, 0, 0)))
    A.pauldron(pd, 1, (0.2, 0, 0), 5.2, 5.4, "metal", "trim", lames=3, tilt=-0.26 + 0.52, h=1.5)
    pd.box("trim", 0.6, -1.9, -0.5, 1.0, 0.8, 1.0)
    A.cuff(b, 1, "metal", "trim", 0.9, 3.4, 3.5, 3.6)
    b.box("leather", -1.9, 1.8, -1.95, 3.8, 0.6, 3.9)
    A.fist(e, 1, 3.4, skin, dark, y=-0.2, h=2.7)

    leg = Part("left_leg", (2.5, 13.4, 0.5), (0, 0, 0))
    leg.box("cloth_dark", -2.0, -0.4, -2.2, 4.0, 2.2, 4.4)
    a, b, e = bent_limb(leg, 8.2, ("cloth_dark", skin), (4.0, 3.3, 3.2, 2.6), None, -0.20)
    b.box("metal", -1.9, -1.2, -2.6, 3.8, 1.2, 1.2)                      # knee cop with wings
    b.box("metal", -1.5, -1.6, -2.9, 3.0, 2.0, 1.0)
    b.box("trim", -0.5, -1.3, -3.2, 1.0, 1.4, 0.5)
    b.box("metal", 1.5, -1.0, -2.0, 0.8, 1.4, 1.8)
    A.cuff(b, 1, "metal", "trim", 0.8, 3.0, 3.3, 3.4)
    A.boot(e, 1, 3.8, 5.6, "leather", "metal", h=2.6, y=2.4)

    rh = None
    if v == "hobgoblin_spearman":
        helm = head.add(Part("helm", (0, -7.0, -0.4), (0, 0, 0)))         # kettle helm: riveted bowl, sloping brim, nasal, chin strap
        A.dome(helm, "metal", 7.6, 2.4, 7.6, 1.0, 3)
        for i in range(8):
            a_ = i * math.pi / 4
            q = kid(helm, (0, 0.9, 0), (0, a_, 0))
            q2 = kid(q, (0, 0, -3.7), (0.38, 0, 0))
            q2.box("metal", -2.2, -0.2, -1.7, 4.4, 0.5, 2.0)
            q2.box("trim", -2.2, -0.25, -1.9, 4.4, 0.6, 0.35)
            q.box("trim", -0.25, -0.4, -4.2, 0.5, 0.5, 0.5)
        helm.box("trim", -0.5, -2.0, -3.9, 1.0, 1.4, 7.8)
        kid(helm, (0, 0.8, -4.2), (0.05, 0, 0)).box("metal", -0.45, 0, -0.4, 0.9, 3.2, 0.6)
        for s in (1, -1):
            sb(helm, "leather", s, 3.3, 1.0, -1.6, 0.4, 6.4, 0.8)
        rh = Part("spear", (0, 11.4, 0), (0, 0, 0))
        rh.box("wood", -0.5, -0.5, -22.0, 1.0, 1.0, 30.0)
        for z in (-2.0, -0.8, 0.4, 1.6):
            rh.box("leather", -0.6, -0.6, z, 1.2, 1.2, 0.7)
        rh.box("metal", -0.4, -0.4, 7.8, 0.8, 0.8, 2.0)
        for i, (z, h, l) in enumerate(((-24.2, 2.0, 2.2), (-26.0, 2.8, 2.0), (-27.6, 2.0, 1.8), (-29.0, 1.1, 1.6))):
            rh.box("metal", -0.25 - (i < 2) * 0.05, -h / 2, z, 0.5 + (i < 2) * 0.1, h, l)
        rh.box("trim", -0.4, -0.25, -28.6, 0.8, 0.5, 5.4)
        rh.box("trim", -0.7, -0.7, -22.4, 1.4, 1.4, 0.8)
        for s in (1, -1):                                              # side lugs
            q = kid(rh, (0, s * 0.6, -22.8), (s * 0.5, 0, 0))
            q.box("metal", -0.2, -0.3 if s > 0 else -1.6, -0.6, 0.4, 1.9, 0.7)
        A.drape(kid(rh, (0, 0.4, -20.6), (0, 0, 0)), "cloth", 1.8, 3.6, 2, face=math.pi / 2, rx=0.0, rag=0.4, t=0.25)
        A.straps(torso, "cloth", "trim", 10.2, 7.6, 0.2, 8.4)
    elif v == "hobgoblin_shieldbearer":
        helm = head.add(Part("helm", (0, -7.0, -0.4), (0, 0, 0)))         # closed helm: visor with breaths, brow bar, crest
        A.dome(helm, "metal", 7.8, 1.8, 7.8, 0.4, 3)
        helm.box("metal", -3.9, 0.2, -3.6, 7.8, 5.2, 7.6)
        vis = kid(helm, (0, 1.8, -3.6), (0.10, 0, 0))
        vis.box("metal", -3.7, 1.0, -0.8, 7.4, 2.8, 1.2)
        vis.box("metal", -2.4, 1.2, -1.5, 4.8, 2.4, 1.0)
        vis.box("metal", -1.0, 1.3, -2.1, 2.0, 2.0, 1.0)
        vis.box("trim", -4.0, -0.4, -1.0, 8.0, 0.7, 1.2)
        vis.box("socket", -3.4, 0.3, -0.6, 6.8, 0.8, 0.6)
        for s in (1, -1):
            sb(vis, "eye", s, 0.9, 0.4, -0.8, 1.6, 0.5, 0.4)
            for i in range(3):
                sb(vis, "socket", s, 1.2 + (i % 2) * 0.2, 1.6 + i * 0.65, -1.6, 0.9, 0.3, 0.3)
            sb(helm, "trim", s, 3.7, 2.0, -3.4, 0.5, 1.2, 1.2)
            sb(helm, "metal", s, 3.5, 3.0, -2.8, 0.7, 2.6, 4.6)
        for i in range(5):
            helm.box("metal", -0.5, -2.3 + abs(i - 1.5) * 0.25, -3.0 + i * 1.4, 1.0, 1.4, 1.2)
        A.lames(helm, "metal", "trim", 7.6, 7.4, 5.0, 0.9, 2, flare=0.3)
        lf = Part("shield", (2.1, 7.6, 0), (0, 0, 0))                     # tower shield: bowed planks, iron rim, boss, scars
        for i in range(5):
            o = i - 2
            q = kid(lf, (1.0 - abs(o) * 0.32, 0, o * 2.45), (0, o * -0.13, 0))
            q.box("wood", -0.5, -8.8 + abs(o) * 0.25, -1.3, 1.1, 16.8 - abs(o) * 0.5, 2.5)
            q.box("metal", 0.2, -9.2 + abs(o) * 0.25, -1.35, 0.8, 0.9, 2.7)
            q.box("metal", 0.2, 7.6 - abs(o) * 0.25, -1.35, 0.8, 0.9, 2.7)
            q.box("metal", 0.35, -4.4, -1.3, 0.6, 1.0, 2.6)
            q.box("metal", 0.35, 3.4, -1.3, 0.6, 1.0, 2.6)
            for y in (-3.9, 3.9, -8.7, 8.0):
                q.box("trim", 0.8, y - 0.3, -0.3, 0.4, 0.6, 0.6)
            if abs(o) == 2:
                q.box("metal", 0.0, -9.0, o * 0.55 - 0.4, 0.9, 17.4, 0.8)
        for i, (w_, x_) in enumerate(((4.4, 1.3), (3.2, 1.9), (1.8, 2.5))):
            lf.box("trim" if i == 0 else "metal", x_, -w_ / 2, -w_ / 2, 0.9, w_, w_)
            kid(lf, (x_, 0, 0), (0.78, 0, 0)).box("metal", 0, -w_ * 0.45, -w_ * 0.45, 0.8, w_ * 0.9, w_ * 0.9)
        A.shard(lf, "metal", (3.2, 0, 0), (0, 0, 1.57), 1.2, 1.8, "trim")
        for y in (-7.4, 2.2):
            for s in (1, -1):
                kid(lf, (1.55, y + 2.2, 0), (s * 0.5, 0, 0)).box("cloth", 0, -2.4, -0.4, 0.3, 4.2, 0.8)
        lf.box("leather", -0.7, -2.4, -1.0, 0.9, 4.8, 2.0)
        rh = Part("sword", (0, 11.4, 0), (0, 0, 0))                       # short heavy cleaver-sword, notched
        rh.box("leather", -0.5, -0.5, -1.4, 1.0, 1.0, 3.0)
        rh.box("trim", -0.7, -0.7, 1.5, 1.4, 1.4, 0.9)
        rh.box("trim", -0.7, -1.9, -2.0, 1.4, 3.8, 0.7)
        rh.box("metal", -0.3, -0.9, -8.0, 0.6, 1.9, 6.2)
        rh.box("metal", -0.28, -1.0, -10.6, 0.56, 2.3, 2.8)
        rh.box("metal", -0.22, -0.7, -11.8, 0.44, 1.5, 1.4)
        rh.box("metal", -0.4, -0.9, -10.4, 0.8, 0.5, 8.4)
        for z in (-4.0, -6.6, -9.0):
            rh.box("socket", -0.32, 0.85, z, 0.64, 0.35, 0.5)
    elif v == "hobgoblin_captain":
        helm = head.add(Part("helm", (0, -7.0, -0.4), (0, 0, 0)))         # horned war helm with cheek guards and a horsehair crest
        A.dome(helm, "metal", 7.9, 2.2, 7.8, 0.6, 3)
        helm.box("trim", -4.0, 0.4, -3.95, 8.0, 0.8, 7.9)
        helm.box("metal", -0.5, 0.6, -4.5, 1.0, 3.4, 0.8)
        for s in (1, -1):
            q = kid(helm, (s * 3.6, 1.0, -1.8), (0, 0, s * 0.05))
            sb(q, "metal", s, -0.5, 0, -1.8, 0.9, 3.2, 3.4)
            sb(q, "metal", s, -0.7, 3.0, -2.0, 0.9, 1.8, 2.4)
            sb(q, "trim", s, -0.6, -0.1, -2.0, 1.1, 0.4, 3.8)
            sb(q, "trim", s, 0.2, 1.2, -0.6, 0.4, 0.8, 0.8)
            for i in range(3):
                sb(helm, "trim", s, 0.9 + i * 1.1, 0.55, -4.2, 0.45, 0.45, 0.4)
            hn = helm.add(Part(f"horn_{'l' if s > 0 else 'r'}", (s * 3.6, -0.4, 0), (0, 0, 0)))
            hn.box("trim", -0.9, -0.9, -1.0, 1.8, 1.8, 2.0)
            A.horn(hn, s, "bone", (0, 0, 0), (0.1, 0, 1.15), ((2.0, 1.7, 0, 0), (2.0, 1.4, 0.12, -0.45), (1.9, 1.0, 0.12, -0.45), (1.6, 0.6, 0.12, -0.3)), bands="trim")
        A.ridge(kid(helm, (0, 0, 0)), "cloth", -1.5, (-2.8, 3.8, 6), 3.0, 1.1, 1.0, lean=-0.6, tip="hair")
        cape = torso.add(Part("sway_cape", (0, -0.4, 3.4), (0.06, 0, 0)))  # heavy pleated cape with a fur collar
        A.drape(cape, "cloth", 10.0, 12.6, 6, rx=0.04, t=0.6, flare=0.12, alt="cloth_dark", fold=0.5)
        hem = cape.add(Part("sway_cape_hem", (0, 12.4, 0.5), (0.05, 0, 0)))
        A.drape(hem, "cloth", 10.6, 4.4, 6, rx=0.04, t=0.6, rag=0.35, alt="cloth_dark", fold=0.5)
        A.ruff(torso, "hair", 3.6, 0.6, 11, 3.4, a0=-3.0, a1=3.0, lean=-1.15, w=2.0, y=0.4, squash=0.45)
        for s in (1, -1):
            sb(torso, "trim", s, 3.2, -0.6, -4.0, 1.4, 1.4, 0.8)
        A.horn(torso, 1, "bone", (4.6, 9.2, -2.6), (1.2, 0, 1.3), ((1.8, 1.3, 0, 0), (1.6, 1.0, 0.1, 0.45), (1.2, 0.7, 0.1, 0.45)), bands="trim")   # war horn on the belt
        rh = Part("axe", (0, 11.4, 0), (0, 0, 0))
        rh.box("wood", -0.6, -0.6, -15.0, 1.2, 1.2, 19.0)
        for z in (-1.8, -0.6, 0.6, 1.8, -8.0, -8.8):
            rh.box("leather", -0.72, -0.72, z, 1.44, 1.44, 0.6)
        rh.box("trim", -0.8, -0.8, 3.8, 1.6, 1.6, 1.2)
        rh.box("trim", -0.8, -0.9, -16.4, 1.6, 1.8, 3.6)
        for i in range(4):                                             # bearded head, flaring to the edge
            f = i / 3
            rh.box("metal", -0.55 + f * 0.2, 0.6 + i * 1.15, -17.0 - f * 1.4, 1.1 - f * 0.4, 1.3, 3.6 + f * 4.0)
        rh.box("metal", -0.2, 5.0, -18.2, 0.4, 0.9, 7.2)
        rh.box("trim", -0.6, 1.8, -15.6, 1.2, 0.5, 2.6)
        for z in (-17.0, -13.6):
            rh.box("socket", -0.24, 5.5, z, 0.48, 0.5, 0.6)
        for i in range(3):
            rh.box("metal", -0.45 + i * 0.12, -1.8 - i * 0.9, -15.6 + i * 0.35, 0.9 - i * 0.24, 1.1, 1.9 - i * 0.6)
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
    head.box("stone_dark", -2.6, -7.0, -2.8, 5.2, 7.0, 5.6)
    for i, (y, w, d) in enumerate(((-8.6, 5.0, 5.4), (-7.8, 6.6, 7.0), (-6.0, 7.2, 7.4))):   # faceless great helm in layered plates
        head.box("metal", -w / 2, y, -d / 2 - 0.1, w, 1.9 if i < 2 else 2.4, d)
    for s in (1, -1):
        q = kid(head, (s * 0.35, -6.6, -3.9), (0.04, s * -0.24, 0))
        sb(q, "metal", s, 0, 0, -0.4, 3.6, 5.6, 1.0)                     # two halves of the visor meet at the slit
        sb(q, "trim", s, 0, 5.2, -0.6, 3.5, 0.5, 1.2)
        for i in range(3):
            sb(q, "stone_dark", s, 1.0, 2.6 + i * 0.8, -0.55, 1.8 - i * 0.3, 0.35, 0.4)
        q = kid(head, (s * 3.4, -5.6, 0.2), (0, 0, s * -0.06))
        sb(q, "metal", s, -0.4, 0, -2.8, 0.9, 5.4, 5.6)
        sb(q, "trim", s, 0.4, 1.8, -0.9, 0.6, 1.8, 1.8)
        A.shard(head, "metal", (s * 3.3, -6.6, -0.6), (-0.5, 0, s * 0.35), 1.1, 4.4, "trim")
    head.box("core", -0.42, -6.4, -3.95, 0.84, 4.8, 0.6)                 # single vertical visor slit
    head.box("trim", -0.5, -9.4, -3.4, 1.0, 1.4, 6.6)
    A.lames(head, "stone_dark", "trim", 6.4, 6.6, -1.4, 0.9, 2, flare=0.5)
    crystal(head, "crown_crystal", (0.4, -7.8, 0.6), (-0.2, 0, 0.18), 1.7, 5.0)
    crystal(head, "crown_crystal_b", (-1.6, -7.6, 1.4), (-0.35, 0, -0.45), 1.2, 3.4)
    crystal(head, "crown_crystal_c", (1.8, -7.6, 1.8), (-0.5, 0, 0.6), 1.0, 2.8)

    body = Part("body", (0, -9.6, 0), (0, 0, 0))
    body.box("stone", -6.6, 0.2, -4.0, 13.2, 8.8, 8.0)
    A.rubble(body, ["stone", "stone_dark"], (-6.6, 0.2, -4.0, 13.2, 8.6, 8.0), 14, 5, (2.0, 3.8), 0.9, ("w", "e", "s"))
    for s in (1, -1):                                                    # breastplate: four plates over the stone, edges bare
        q = kid(body, (s * 0.3, 0.6, -4.3), (0.06, s * -0.14, 0))
        sb(q, "metal", s, 0, 0, -0.8, 6.2, 4.6, 1.3)
        sb(q, "trim", s, 0, -0.3, -1.0, 6.4, 0.6, 1.6)
        sb(q, "trim", s, 0.4, 4.2, -1.0, 5.6, 0.4, 0.6)
        q2 = kid(body, (s * 0.5, 5.2, -4.2), (-0.08, s * -0.12, 0))
        sb(q2, "metal", s, 0, 0, -0.6, 5.4, 3.4, 1.0)
        sb(q2, "trim", s, 0.4, 3.0, -0.8, 4.6, 0.4, 0.6)
        A.rivets(q, "trim", [(s * x, 2.4, -0.9) for x in (3.4, 4.6, 5.6)], 0.6)
        sb(body, "crystal", s, 1.9, 3.7, -5.75, 4.0, 0.35, 0.4)             # rift veins running out of the core
        kid(body, (s * 5.6, 3.8, -5.6), (0, 0, s * 0.8)).box("crystal", -0.18, 0, -0.2, 0.36, 3.0, 0.4)
    for k in range(8):                                                  # iron socket round the core
        a = k * math.pi / 4
        kid(body, (math.sin(a) * 2.1, 3.9 - math.cos(a) * 2.1, -5.5), (0, 0, a)).box("stone_dark" if k % 2 else "trim", -0.9, -0.6, -0.5, 1.8, 1.0, 1.2)
    c = kid(body, (0, 3.9, -5.7), (0, 0, 0.78))
    c.box("core", -1.1, -1.1, -0.6, 2.2, 2.2, 1.0)
    kid(body, (0, 3.9, -5.9), (0, 0, 0)).box("core", -0.8, -0.8, -0.6, 1.6, 1.6, 1.0)
    body.box("stone_dark", -4.0, 8.8, -2.9, 8.0, 4.8, 5.8)               # narrow waist with ribs of plate
    A.lames(body, "metal", "trim", 8.0, 6.0, 9.2, 1.35, 3, flare=0.15)
    A.belt(body, "stone_dark", "trim", 10.0, 7.6, 13.0, 2.2)
    body.box("core", -0.5, 13.6, -4.6, 1.0, 1.0, 0.4)
    for i, x in enumerate((-4.2, 0.0, 4.2)):                             # fauld: hinged plates, each of two lames
        for z, rx in ((-3.8, -0.14), (3.4, 0.14)):
            q = kid(body, (x, 15.0, z), (rx, 0, -x * 0.02))
            q.box("metal", -1.9, 0, -0.4, 3.8, 2.6, 0.9)
            q.box("metal", -1.6, 2.3, -0.5, 3.2, 2.2, 0.9)
            q.box("trim", -1.65, 4.2, -0.6, 3.3, 0.5, 1.1)
            q.box("trim", -0.3, 0.6, -0.65, 0.6, 1.4, 1.4)
    for s in (1, -1):
        q = kid(body, (s * 5.0, 14.8, 0), (0, 0, s * -0.22))
        sb(q, "metal", s, -0.4, 0, -2.6, 0.9, 4.6, 5.2)
        sb(q, "trim", s, -0.5, 4.2, -2.7, 1.1, 0.5, 5.4)
    body.box("stone", -5.6, 0.8, 3.8, 11.2, 7.6, 1.6)
    for i, (x, y, rz, h) in enumerate(((-3.4, 1.0, -0.35, 7.0), (-0.6, 0.4, 0.05, 9.0), (2.6, 1.4, 0.4, 6.0), (4.6, 4.0, 0.7, 4.0), (-5.0, 4.4, -0.8, 3.6))):
        crystal(body, f"back_crystal_{i}", (x, y, 5.2), (-0.75, 0, rz), 2.2 if h > 5 else 1.6, h)
        crystal(body, f"back_crystal_s{i}", (x + 1.0, y + 0.8, 5.0), (-1.0, 0, rz + 0.35), 0.9, h * 0.5)

    arm = Part("left_arm", (8.8, -8.0, 0), (0, 0, -0.04))
    arm.box("stone", -2.6, -1.2, -2.7, 5.2, 3.6, 5.4)
    a, b, e = bent_limb(arm, 14.8, ("stone", "stone"), (4.8, 4.0, 4.6, 4.0), None, 0.18)
    A.rubble(a, ["stone", "stone_dark"], (-2.3, 1.5, -2.4, 4.6, 4.5, 4.8), 8, 7, (1.6, 2.8), 0.7, ("n", "s", "e", "w"))
    a.box("core", -1.4, 6.6, -1.6, 2.8, 1.1, 3.2)                        # glowing elbow joint
    A.cuff(b, 1, "metal", "trim", 0.8, 5.8, 5.4, 5.6)
    q = kid(b, (2.6, 1.0, 0), (0, 0, 0.14))                               # winged gauntlet plate
    q.box("metal", -0.2, 0, -2.2, 0.9, 5.4, 4.4)
    A.shard(q, "crystal", (0.6, 1.4, 0), (0, 0, 0.5), 1.1, 3.4)
    b.box("crystal", -0.25, 1.6, -3.5, 0.5, 4.0, 0.5)
    A.fist(e, 1, 5.2, "stone_dark", "stone", y=0.2, h=3.8)
    for i in range(4):
        e.box("metal", -2.8, 0.4 + i * 0.88, -3.7, 3.2, 0.6, 0.7)
    pd = arm.add(Part("pauldron_left", (0.8, -1.4, 0), (0, 0, -0.22)))
    A.pauldron(pd, 1, (0.4, -0.4, 0), 7.6, 8.0, "stone", "trim", lames=3, tilt=0.40, h=2.3)
    A.rubble(pd, ["stone_dark"], (-3.0, -3.0, -3.6, 6.4, 2.0, 7.2), 5, 9, (1.4, 2.4), 0.7, ("n", "s", "u"))
    crystal(pd, "shoulder_crystal_l", (1.6, -2.4, -1.2), (-0.15, 0, 0.55), 2.0, 6.0)
    crystal(pd, "shoulder_crystal_l2", (0.0, -2.4, 1.6), (0.35, 0, 0.25), 1.4, 4.0)
    crystal(pd, "shoulder_crystal_l3", (3.0, -1.6, 0.8), (0.1, 0, 0.95), 1.1, 3.2)

    leg = Part("left_leg", (3.4, 5.6, 0.4), (0, 0, 0))
    leg.box("stone_dark", -2.8, -0.4, -3.0, 5.6, 3.0, 6.0)
    a, b, e = bent_limb(leg, 15.4, ("stone_dark", "stone"), (5.6, 4.8, 4.8, 4.0), None, -0.14)
    A.cuff(a, 1, "metal", "trim", 1.4, 5.0, 5.8, 6.0)
    A.rubble(b, ["stone", "stone_dark"], (-2.3, 1.0, -2.2, 4.6, 5.6, 4.4), 7, 3, (1.4, 2.6), 0.6, ("s", "e", "w"))
    b.box("stone", -3.0, -1.6, -3.4, 6.0, 2.8, 1.8)                       # knee block with a spur of crystal
    b.box("trim", -1.2, -1.2, -4.0, 2.4, 2.0, 1.0)
    crystal(b, "knee_crystal_l", (0.6, -0.8, -3.4), (0.7, 0, 0.3), 1.2, 3.0)
    A.cuff(b, 1, "metal", "trim", 1.8, 4.6, 5.2, 5.4)
    e.box("stone", -2.4, -0.8, -2.6, 4.8, 2.2, 5.2)
    for i in range(3):                                                   # sabaton lames
        e.box("metal", -2.9 + i * 0.12, 0.6 + i * 0.3, -3.0 - i * 1.0, 5.8 - i * 0.24, 2.4 - i * 0.3, 1.5 if i else 6.0)
    e.box("trim", -2.2, 1.7, -5.7, 4.4, 1.3, 1.0)
    e.box("stone_dark", -3.0, 2.5, -5.2, 6.0, 0.5, 8.4)

    blade = Part("greatblade", (0, 16.8, 0), (0, 0, 0))
    blade.box("leather", -0.75, -0.75, -2.4, 1.5, 1.5, 7.0)
    for i in range(5):
        blade.box("trim" if i % 2 else "leather", -0.9, -0.9, -1.8 + i * 1.3, 1.8, 1.8, 0.6)
    crystal(blade, "pommel_crystal", (0, 0, 5.4), (-1.57, 0, 0), 1.2, 1.4)
    blade.box("trim", -1.0, -1.0, 4.4, 2.0, 2.0, 1.2)
    blade.box("metal", -1.2, -4.0, -3.8, 2.4, 8.0, 1.4)                   # crossguard, hooked at both ends
    for s in (1, -1):
        q = kid(blade, (0, s * 3.6, -3.4), (s * -0.5, 0, 0))
        q.box("metal", -0.9, -0.8, -2.4, 1.8, 1.6, 2.4)
        q.box("trim", -0.7, -0.5, -3.4, 1.4, 1.0, 1.2)
    blade.box("core", -1.35, -0.8, -3.9, 2.7, 1.6, 1.6)
    blade.box("stone_dark", -0.7, -2.0, -33.0, 1.4, 3.8, 29.4)            # dark stone slab, chipped, with a crystal edge growing out of it
    for i in range(7):
        blade.box("stone_dark" if i % 2 else "stone", -0.85, -2.7 + 0.25 * (i % 3), -8.0 - i * 4.0, 1.7, 1.8, 3.6)
        blade.box("crystal", -0.4, 1.5, -7.6 - i * 4.0, 0.8, 1.5 + 0.5 * (i % 2), 3.7)
        blade.box("crystal", -0.22, 2.7, -7.2 - i * 4.0, 0.44, 0.9 + 0.5 * (i % 2), 2.9)
        if i % 2:
            A.shard(blade, "crystal", (0, -2.2, -7.0 - i * 4.0), (0.8, 0, 0), 0.9, 2.4)
    blade.box("crystal", -0.9, -0.3, -30.0, 1.8, 0.5, 25.0)
    blade.box("stone_dark", -0.6, -1.6, -36.0, 1.2, 3.0, 3.2)
    blade.box("crystal", -0.35, 0.6, -37.4, 0.7, 1.4, 4.4)
    blade.box("crystal", -0.25, -0.6, -38.4, 0.5, 1.4, 2.6)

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
    m = {"fur": "skin", "dark": "skin_dark", "nose": "skin_dark", "socket": "socket", "lip": "skin_dark", "tooth": "bone", "mouth": "mouth", "tongue": "tongue"}
    root = Part("root")
    head = Part("head", (0, 12.0, -6.4), (0, 0, 0))
    head.box("skin", -2.3, -2.6, -2.6, 4.6, 3.6, 3.0)                    # long skull carried low
    A.muzzle(head, m, -2.2, 4.4, 3.8, 2.4, 2.6, 1.8, -1.8, nose=0.6, steps=3, tooth_n=5, fang_h=1.4, snarl=2)
    for i in range(3):                                                   # head plates
        q = kid(head, (0, -2.7 + i * -0.15, -4.2 + i * 1.7), (0.3 - i * 0.16, 0, 0))
        w = 3.0 + i * 0.9
        q.box("chitin", -w / 2, -0.5, -0.9, w, 0.9, 2.2)
        A.shard(q, "chitin", (0, -0.4, 0.8), (-0.9, 0, 0), 0.6, 1.6)
        for s in (1, -1):
            A.shard(q, "chitin", (s * w * 0.45, -0.2, 0.8), (-0.9, 0, s * 0.5), 0.5, 1.2)
    for s in (1, -1):                                                    # four eyes
        A.eye(head, s, (1.45, -1.55, -2.9), 0.9, 0.65, ("socket", "eye"), yaw=0.55, tilt=0.3, brow="chitin", blink=False)
        A.eye(head, s, (1.75, -0.6, -2.5), 0.7, 0.5, ("socket", "eye"), yaw=0.9, tilt=0.2, blink=False)
        q = kid(head, (s * 2.1, 0.2, -1.4), (0.2, s * -0.3, s * 0.2))        # cheek hooks
        sb(q, "chitin", s, -0.2, -0.4, -1.8, 0.6, 0.9, 2.2)
        A.shard(q, "bone", (s * 0.2, 0, -1.6), (1.9, 0, 0), 0.5, 1.3)
    jaw = kid(head, (0, 0.6, -0.8), (0.16, 0, 0))
    A.lower_jaw(jaw, m, 5.2, 3.6, 2.2, h=1.0, tooth_n=5, fang_h=1.1)

    body = Part("body", (0, 12.0, -4.6), (0, 0, 0))
    body.box("skin", -2.6, -2.8, -1.6, 5.2, 4.2, 2.4)
    body.box("skin", -3.0, -3.0, 0.0, 6.0, 5.2, 5.0)
    body.box("skin", -2.2, -2.4, 4.6, 4.4, 3.8, 3.8)
    body.box("skin", -2.5, -2.6, 8.0, 5.0, 4.2, 3.9)
    body.box("skin_dark", -1.9, 1.3, 4.4, 3.8, 0.7, 4.4)
    for s in (1, -1):                                                    # starved ribs
        for i in range(5):
            q = kid(body, (s * 2.4, -1.8, 1.2 + i * 1.4), (0.22, 0, s * -0.14))
            sb(q, "skin_dark" if i % 2 else "skin", s, 0, 0, -0.35, 0.7, 3.4 - i * 0.2, 0.7)
    A.scutes(body, "chitin", -2.9, (-0.6, 10.6, 7), 4.2, 0.9, lean=-0.22, edge="chitin")
    for i in range(6):
        h = 3.0 - abs(i - 2) * 0.4
        A.shard(body, "crystal", (0.35 * (-1) ** i, -3.6, 0.6 + i * 1.8), (-0.6, 0, 0.18 * (-1) ** i), 0.95, h)
        for s in (1, -1):
            A.shard(body, "chitin", (s * 1.9, -3.1, 1.2 + i * 1.8), (-0.8, 0, s * 0.5), 0.6, 1.4)
    tail = body.add(Part("sway_tail", (0, -1.0, 11.6), (-0.3, 0, 0)))
    tail.box("skin", -1.2, -1.0, -0.2, 2.4, 2.0, 2.8)
    tail.box("skin", -0.95, -0.8, 2.4, 1.9, 1.7, 2.6)
    A.scutes(tail, "chitin", -0.9, (0.4, 4.0, 3), 1.7, 0.5, lean=-0.25, spike=0.7, tipmat="crystal")
    tip = tail.add(Part("sway_tail_tip", (0, 0, 4.8), (0.2, 0, 0)))
    tip.box("chitin", -0.7, -0.6, 0, 1.4, 1.2, 2.6)
    for a in (-0.5, 0.0, 0.5):                                           # three-bladed tail end
        kid(tip, (0, 0, 2.2), (0, a, 0)).box("bone" if a else "crystal", -0.3, -0.35, 0, 0.6, 0.7, 2.6)

    arm = Part("left_arm", (3.4, 11.4, -3.2), (0, 0, -0.08))              # foreleg
    arm.box("skin", -1.2, -1.2, -1.5, 2.4, 2.2, 3.0)
    a, b, e = bent_limb(arm, 11.2, ("skin", "skin_dark"), (2.4, 1.7, 1.7, 1.2), "chitin", 0.42)
    for i in range(3):
        q = kid(a, (0.9, 0.2 + i * 1.3, -0.3), (0.1, 0, 0.2))
        q.box("chitin", -0.3, 0, -1.1 + i * 0.1, 0.7, 1.6, 2.2 - i * 0.2)
    A.shard(b, "chitin", (0, 0.2, 0.7), (-2.0, 0, 0), 0.8, 2.2)            # elbow spur
    b.box("chitin", -0.8, 1.2, -1.2, 1.6, 3.2, 0.6)
    A.paw(e, 1, 2.8, 2.8, "skin_dark", "skin", "bone", toes=3, h=1.3, cl=2.2)
    leg = Part("left_leg", (2.6, 13.0, 6.2), (0, 0, 0))                   # hind leg, bent like a cat's
    leg.box("skin", -1.3, -1.6, -1.8, 2.6, 2.6, 3.8)
    p = A.leg(leg, 1, 10.0, [(-0.5, 0.4, 3.0, 2.0, 3.8, 2.4, "skin"), (0.75, 0.34, 1.9, 1.3, 2.0, 1.3, "skin_dark"), (-0.2, 0.26, 1.2, 1.1, 1.3, 1.2, "skin_dark")])
    q = kid(p[0], (1.2, 0.2, 0), (0, 0, 0.1))
    q.box("chitin", -0.3, 0, -1.5, 0.7, 3.2, 3.0)
    p[1].box("chitin", -0.9, -0.8, -1.4, 1.8, 1.4, 0.8)
    A.paw(p[-1], 1, 2.6, 2.8, "skin_dark", "skin", "bone", toes=3, h=1.0, cl=1.6)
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
    head.box("void", -2.6, -6.6, -2.4, 5.2, 6.4, 5.0)                     # darkness inside the hood, a gaunt face just showing
    head.box("skin", -1.9, -5.4, -2.9, 3.8, 2.0, 0.8)
    head.box("skin", -1.5, -3.6, -2.8, 3.0, 1.4, 0.7)
    head.box("skin", -1.1, -1.4, -2.8, 2.2, 1.0, 0.8)
    head.box("void", -0.9, -2.5, -2.9, 1.8, 1.3, 0.5)                      # open, moaning mouth
    head.box("void", -0.4, -3.8, -3.0, 0.8, 0.7, 0.4)
    for s in (1, -1):
        A.eye(head, s, (1.0, -4.5, -2.8), 1.0, 0.6, ("void", "eye"), yaw=0.1, tilt=0.35, brow="skin", blink=False)
        sb(head, "skin", s, 0.95, -2.8, -2.75, 0.4, 1.6, 0.4)
        for i in range(2):
            A.fang(head, "claw", (s * (0.2 + i * 0.4), -2.5, -3.0), 0.5, 0.25)
    for i in range(9):                                                    # hood: overlapping folds round the opening
        a = -2.2 + i * 0.55
        q = kid(head, (math.sin(a) * 2.9, -4.0 - math.cos(a) * 3.4, -3.0), (0, 0, a))
        q.box("shroud", -1.2, -0.8, -0.4, 2.4, 1.3, 3.4)
        q.box("shroud", -1.0, -1.3, 0.9, 2.0, 1.0, 4.4)
    head.box("shroud", -3.0, -7.4, 1.6, 6.0, 7.6, 2.2)
    head.box("shroud", -2.4, -8.2, -0.4, 4.8, 1.2, 4.2)
    head.box("shroud", -1.6, -8.9, 1.0, 3.2, 1.0, 3.4)
    A.drape(head.add(Part("sway_hood_tip", (0, -8.4, 3.6), (0.7, 0, 0))), "shroud_thin", 3.0, 6.0, 3, rag=0.4)

    body = Part("body", (0, 2.4, 0), (0, 0, 0))
    torso = body.add(Part("torso", (0, 0, 0), (0.1, 0, 0)))
    torso.box("void", -2.8, 0.2, -1.6, 5.6, 8.4, 3.2)
    torso.box("skin", -0.35, 0.4, -2.2, 0.7, 5.0, 0.6)                    # breastbone and ribs in the open shroud
    for i in range(5):
        for s in (1, -1):
            q = kid(torso, (s * 0.2, 0.8 + i * 1.0, -2.05), (0, s * -0.25, s * 0.22))
            sb(q, "skin", s, 0, -0.2, -0.2, 2.5 - i * 0.15, 0.45, 0.5)
    for s in (1, -1):
        q = kid(torso, (s * 1.9, -0.2, -2.0), (-0.04, s * -0.2, s * 0.05))    # the two edges of the shroud
        A.drape(q, "shroud", 2.6, 9.8, 2, rx=-0.04, rag=0.2, t=0.6)
        A.drape(torso, "shroud", 4.2, 9.4, 2, at=(s * 3.4, -0.2, 0), face=math.pi / 2, rx=0.03 * s, rag=0.2, t=0.6)
        q = kid(torso, (s * 2.6, -0.6, 0), (0, 0, s * 0.35))
        q.box("shroud", -1.8, -0.5, -2.3, 3.6, 1.3, 4.6)
    A.drape(torso, "shroud", 6.8, 10.0, 4, at=(0, -0.3, 2.0), rx=0.06, rag=0.2, t=0.6)
    torso.box("skin", -1.4, 6.8, -1.9, 2.8, 0.7, 0.8)
    for i, (x, rz) in enumerate(((-2.4, 0.12), (0.0, 0.0), (2.4, -0.12))):
        r = torso.add(Part(f"wisp_robe_{i}", (x, 8.4, 0), (0, 0, rz)))
        for z in (-1.5, 1.5):
            A.drape(r, "shroud_thin", 2.8, 7.6 - abs(i - 1) * 1.2, 2, at=(0, 0, z), rx=z * 0.05, rag=0.45, t=0.5)

    arm = Part("left_arm", (4.6, 3.4, 0), (0, 0, -0.1))
    arm.box("shroud", -1.6, -1.2, -1.8, 3.2, 2.0, 3.6)
    a, b, e = bent_limb(arm, 11.9, ("shroud", "skin"), (3.0, 3.2, 1.6, 1.0), None, 0.22)
    A.skirt(b, "shroud", 2.9, 2.9, -1.0, 3.8, 2, rag=0.45, lean=-0.18)
    A.drape(arm.add(Part("sway_sleeve_l", (0, 5.4, 1.6), (0.3, 0, 0))), "shroud_thin", 2.6, 6.4, 2, rag=0.45)
    b.box("claw", -0.6, 3.6, -0.7, 1.2, 0.5, 1.4)
    A.hand(e, 1, 1.9, "skin", "claw", fingers=4, fl=3.0, palm=1.3, y=-0.1, claw=1.6, splay=0.16, curl=0.22)

    leg = Part("left_leg", (1.6, 12.0, 0), (0, 0, 0))                      # no legs: a trailing tail of mist
    t = leg.add(Part("wisp_tail_l", (0, 0, 0), (0.15, 0, 0.05)))
    for i in range(4):
        a = i * math.pi / 2 + 0.5
        A.lock(t, "shroud_thin", (math.sin(a) * 1.0, 0, math.cos(a) * 1.0), (math.cos(a) * 0.1, 0, -math.sin(a) * 0.1), 1.9, 7.6 - i * 0.6, 0.9)
    t2 = leg.add(Part("wisp_tail_l2", (0, 6.4, 0.8), (0.35, 0, 0)))
    for i in range(3):
        a = i * 2.1
        A.lock(t2, "shroud_thin", (math.sin(a) * 0.5, -0.6, math.cos(a) * 0.5), (math.cos(a) * 0.16, 0, -math.sin(a) * 0.16), 1.2, 5.6 - i * 0.7, 0.6)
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
    head.box("stone", -1.7, -1.0, -1.7, 3.4, 1.8, 3.4)
    head.box("stone", -3.0, -7.4, -3.0, 6.0, 6.4, 6.2)
    head.box("stone", -2.4, -1.4, -2.8, 4.8, 1.2, 3.8)
    head.box("stone", -1.2, -0.7, -3.3, 2.4, 1.0, 1.2)                      # chin
    head.box("stone_dark", -1.4, -1.9, -3.3, 2.8, 0.35, 0.5)              # straight closed mouth between carved lips
    head.box("stone_light", -1.2, -2.3, -3.4, 2.4, 0.45, 0.7)
    head.box("stone_light", -1.0, -1.55, -3.35, 2.0, 0.45, 0.6)
    n = kid(head, (0, -4.2, -3.1), (-0.2, 0, 0))
    n.box("stone", -0.5, 0, -0.7, 1.0, 1.9, 1.0)
    n.box("stone_light", -0.7, 1.3, -0.9, 1.0, 0.6, 1.0)                    # worn, chipped on one side
    for s in (1, -1):
        sb(kid(head, (s * 1.9, -3.0, -3.0), (0.1, s * -0.4, s * 0.2)), "stone", s, -0.9, -0.5, -0.4, 1.8, 1.0, 1.0)
        sb(head, "stone", s, 2.2, -2.8, -2.6, 0.9, 1.9, 3.4)
    for i in range(6):                                                   # carved veil: pleats over the brow and eyes, a band above
        o = i - 2.5
        q = kid(head, (o * 1.12, -7.2, -3.3 + abs(o) * 0.12), (-0.05, o * -0.06, 0))
        q.box("cloth", -0.62, 0, -0.45, 1.24, 3.6 - 0.3 * (i % 2), 0.8)
        q.box("stone_light", -0.62, 3.2 - 0.3 * (i % 2), -0.55, 1.24, 0.4, 1.0)
    head.box("stone_light", -3.6, -7.9, -3.7, 7.2, 1.0, 7.2)
    head.box("cloth", -3.2, -8.6, -3.0, 6.4, 1.0, 6.2)
    head.box("cloth", -2.4, -9.2, -2.2, 4.8, 0.8, 4.8)
    for s in (1, -1):
        A.drape(head, "cloth", 5.4, 8.4, 3, at=(s * 3.3, -7.2, 0.9), face=math.pi / 2, rx=0.05 * s, t=0.8, fold=0.5)
    A.drape(head, "cloth", 6.8, 9.6, 5, at=(0, -7.4, 3.3), rx=0.06, t=0.8, fold=0.5)
    A.rubble(head, ["moss"], (-3.4, -9.0, -3.0, 6.8, 3.0, 6.0), 5, 4, (1.2, 2.4), 0.5, ("u", "w", "u"))

    body = Part("body", (0, -15.4, 0), (0, 0, 0))
    body.box("stone", -4.8, 0, -2.8, 9.6, 10.4, 5.6)
    for r, (y, l, w, d) in enumerate(((3.0, 4.6, 10.6, 6.6), (0.2, 4.6, 9.4, 6.0))):   # mantle in two carved layers
        A.skirt(body, "cloth", w, d, y, l, 5, lean=-0.10, t=0.8, fold=0.4, hem="stone_light")
    A.drape(body, "stone", 8.6, 4.0, 5, at=(0, 6.2, -2.9), rx=0.02, t=0.6, fold=0.4)
    for y in (9.4, 10.2):                                                # twisted cord with a knot and two ends
        for i in range(8):
            for z in (-3.1, 3.1):
                kid(body, (-3.9 + i * 1.12, y, z), (0, 0, 0.5)).box("stone_dark", -0.7, -0.35, -0.4, 1.4, 0.7, 0.8)
    kid(body, (1.2, 10.0, -3.4), (0, 0, 0.78)).box("stone_dark", -0.8, -0.8, -0.5, 1.6, 1.6, 1.0)
    for x, l in ((0.7, 6.2), (1.8, 5.0)):
        q = kid(body, (x, 10.6, -3.7), (-0.04, 0, (1.2 - x) * 0.1))
        q.box("stone_dark", -0.35, 0, -0.35, 0.7, l, 0.7)
        q.box("stone_light", -0.55, l - 0.2, -0.5, 1.1, 1.4, 1.0)
    for k in range(8):                                                   # worn medallion
        a = k * math.pi / 4
        kid(body, (math.sin(a) * 1.6, 4.4 - math.cos(a) * 1.6, -4.4), (0, 0, a)).box("stone_dark", -0.7, -0.5, -0.4, 1.4, 0.8, 0.9)
    body.box("stone_light", -0.9, 3.5, -4.6, 1.8, 1.8, 0.8)
    body.box("stone_dark", -0.25, 3.7, -4.75, 0.5, 1.4, 0.3)
    f = body.add(Part("robe_front", (0, 10.6, -3.0), (-0.05, 0, 0)))
    A.drape(f, "cloth", 9.2, 25.6, 6, rx=0.0, t=0.9, fold=0.7, flare=0.08, hem="stone_dark")
    bk = body.add(Part("robe_back", (0, 10.6, 3.0), (0.05, 0, 0)))
    A.drape(bk, "cloth", 9.6, 25.8, 6, rx=0.0, t=0.9, fold=0.7, flare=0.08, hem="stone_dark")
    for s in (1, -1):
        A.drape(body, "cloth", 5.6, 25.6, 3, at=(s * 4.6, 10.6, 0), face=math.pi / 2, rx=0.04 * s, t=0.9, fold=0.6, hem="stone_dark")
    A.rubble(body, ["moss", "moss", "stone_dark"], (-4.8, 12, -3.7, 9.6, 15, 7.4), 9, 8, (1.6, 3.2), 0.6, ("n", "s", "w", "e"))

    arm = Part("left_arm", (6.2, -13.8, 0), (0, 0, 0))
    arm.box("cloth", -2.0, -1.5, -2.3, 4.2, 2.6, 4.6)
    a, b, e = bent_limb(arm, 13.6, ("cloth", "stone"), (4.0, 4.2, 3.0, 2.4), None, 0.16)
    A.skirt(b, "cloth", 4.0, 4.0, -1.2, 5.4, 3, t=0.7, fold=0.4, lean=-0.12, hem="stone_light")      # wide carved sleeve
    for i in range(3):
        kid(a, (0, 1.2 + i * 1.7, 0), (0.12 * (-1) ** i, 0, 0.12 * (-1) ** i)).box("cloth", -2.2, -0.4, -2.3, 4.4, 0.8, 4.6)
    A.hand(e, 1, 3.4, "stone_light", None, fingers=4, fl=2.4, palm=2.0, y=-0.2, curl=0.25, splay=0.05)
    leg = Part("left_leg", (2.4, 2.4, 0), (0, 0, 0))
    leg.box("stone_dark", -2.0, 0, -2.0, 4.0, 19.6, 4.0)                    # hidden under the robe
    f = kid(leg, (0, 21.6, 0))
    A.paw(f, 1, 4.4, 5.6, "stone", "stone", "stone_light", toes=5, h=1.9, cl=0.3, y=-1.9)
    bone_set(root, head, body, arm, leg)
    return root


def hidden_warden() -> Part:
    """Built at 1.35 blocks; the renderer scales it by HiddenDungeonRules.WARDEN_SCALE (2.25 -> ~3 blocks).
    Seals sit where WardenSealPartEntity puts its hitboxes: both shoulders (+-10.3 px, y ~9.8) and the
    lower chest (z ~ -9.6, y ~ 14.8)."""
    st, dk, lt = "stone", "stone_dark", "stone_light"
    root = Part("root")
    head = Part("head", (0, 7.4, -8.2), (0, 0, 0))
    head.box(dk, -2.8, -3.4, -3.8, 5.6, 4.6, 4.8)                           # small head sunk low between the shoulders
    b = kid(head, (0, -3.0, -4.0), (0.18, 0, 0))
    b.box(st, -3.3, -1.0, -0.9, 6.6, 1.5, 5.4)                              # heavy brow slab, split down the middle
    b.box(lt, -2.6, -1.5, -0.4, 5.2, 0.7, 4.2)
    b.box(dk, -0.2, -1.3, -1.05, 0.4, 1.7, 1.0)
    head.box("socket", -2.5, -2.5, -4.1, 5.0, 1.1, 0.8)
    for s in (1, -1):
        A.eye(head, s, (1.2, -1.95, -4.1), 1.3, 0.55, ("socket", "rune"), yaw=0.1, tilt=0.18)
        sb(head, st, s, 1.6, -1.4, -4.3, 1.4, 2.4, 2.0)
        A.shard(head, st, (s * 2.8, -2.8, -1.0), (-0.3, 0, s * 0.9), 1.1, 2.2)
    head.box(st, -0.6, -1.9, -4.8, 1.2, 1.8, 1.2)
    j = kid(head, (0, 0.3, -2.0), (0.08, 0, 0))                             # block jaw with stone teeth
    j.box(dk, -2.3, 0, -2.8, 4.6, 1.5, 3.6)
    j.box(st, -1.3, 0.3, -3.2, 2.6, 1.3, 1.0)
    for i in range(5):
        head.box(lt, -1.7 + i * 0.72, -0.2, -4.35, 0.55, 0.7, 0.6)

    def slab(p, x, y, z, w, h, d, n, seed, faces=("n", "s", "w", "e", "u")):
        p.box(st if n % 2 else dk, x, y, z, w, h, d)
        A.rubble(p, [st, dk, st, lt], (x, y, z, w, h, d), n, seed, (1.6, 3.6), 1.0, faces)

    body = Part("body", (0, 7.4, 0), (0, 0, 0))
    slab(body, -8.0, -1.4, -8.8, 16.0, 7.8, 8.6, 15, 3)                     # chest block thrust forward
    slab(body, -6.4, -4.2, -2.6, 12.8, 7.0, 8.8, 14, 5, ("s", "u", "w", "e", "u"))   # hump
    slab(body, -5.6, 6.2, -7.2, 11.2, 5.0, 8.0, 9, 7, ("n", "w", "e"))
    slab(body, -4.8, 10.6, -4.2, 9.6, 3.0, 7.8, 6, 9, ("n", "s", "w", "e"))
    for k in range(8):                                                   # carved ring round the chest seal
        a = k * math.pi / 4
        kid(body, (math.sin(a) * 2.6, 7.4 - math.cos(a) * 2.6, -9.6), (0, 0, a)).box(lt if k % 2 else dk, -1.2, -0.8, -0.6, 2.4, 1.4, 1.6)
    sc = body.add(Part("seal_chest", (0, 7.4, -10.4), (0, 0, 0)))
    sc.box("seal", -1.5, -1.5, -0.3, 3.0, 3.0, 0.8)
    kid(sc, (0, 0, 0), (0, 0, 0.78)).box("seal", -1.3, -1.3, -0.5, 2.6, 2.6, 0.9)
    for s in (1, -1):
        for i, (x, y, l, rz) in enumerate(((6.0, 0.2, 3.4, 0.0), (6.0, 3.4, 3.2, 0.8), (4.0, 0.4, 2.2, -0.5))):   # rune channels
            kid(body, (s * x, y, -9.75), (0, 0, s * rz)).box("rune", -0.22, 0, -0.2, 0.44, l, 0.5)
        q = kid(body, (s * 3.0, -4.6, -0.4), (0.3, 0, s * 0.2))
        q.box(lt, -1.6, -0.9, -1.8, 3.2, 1.5, 3.6)
    for i in range(5):                                                   # broken spine stones
        q = kid(body, (0.3 * (-1) ** i, -4.0 + i * 1.5, 0.6 + i * 1.6), (-0.7, 0, 0.12 * (-1) ** i))
        q.box(dk, -1.1, -2.2 + i * 0.2, -0.8, 2.2, 2.6, 1.8)
        q.box(lt, -0.7, -2.9 + i * 0.2, -0.4, 1.4, 1.0, 1.0)
    A.rubble(body, ["moss"], (-7.6, -4.6, -6.0, 15.2, 4.0, 11.0), 9, 13, (1.8, 3.4), 0.5, ("u", "u", "w", "e", "u"))

    arm = Part("left_arm", (10.0, 7.6, -3.6), (0, 0, -0.08))
    slab(arm, -3.4, -2.8, -3.6, 6.8, 6.6, 7.2, 13, 15, ("n", "s", "u", "s", "u", "n"))   # boulder shoulder
    for k in range(8):                                                   # seal socket on the outer face
        a = k * math.pi / 4
        kid(arm, (3.6, 2.6 - math.cos(a) * 2.4, math.sin(a) * 2.4), (-a, 0, 0)).box(lt if k % 2 else dk, -0.6, -0.7, -1.1, 1.4, 1.3, 2.2)
    sl = arm.add(Part("seal_left", (4.3, 2.6, 0), (0, 0, 0)))
    sl.box("seal", -0.4, -1.5, -1.5, 0.8, 3.0, 3.0)
    kid(sl, (0.1, 0, 0), (0.78, 0, 0)).box("seal", -0.4, -1.3, -1.3, 0.8, 2.6, 2.6)
    a_ = kid(arm, (0, 3.6, 0.2), (0.12, 0, 0))
    slab(a_, -2.4, 0, -2.4, 4.8, 6.0, 4.8, 8, 17, ("n", "s", "e", "w"))
    f_ = kid(arm, (0, 9.2, 0.4), (-0.10, 0, 0))
    slab(f_, -2.9, 0, -3.1, 5.8, 4.8, 6.2, 9, 19, ("n", "s", "e", "w"))
    f_.box("rune", 2.7, 0.8, -0.3, 0.5, 3.4, 0.5)
    f_.box("rune", 2.7, 2.0, -1.6, 0.5, 0.45, 3.2)
    for i in range(4):                                                   # knuckles on the ground
        q = kid(arm, (-2.4 + i * 1.6, 13.6, -2.6), (0.12, 0, 0))
        q.box(lt if i % 2 else st, -0.75, 0, -1.3, 1.5, 2.8, 2.6)
        q.box(dk, -0.6, 1.4, -2.0, 1.2, 1.3, 1.2)
    arm.box(st, -3.1, 13.4, -1.6, 6.2, 2.9, 4.8)
    q = kid(arm, (-3.0, 13.2, -1.4), (0.3, 0, 0.2))
    q.box(dk, -0.8, 0, -1.0, 1.5, 2.4, 2.0)
    leg = Part("left_leg", (4.4, 13.6, 2.0), (0, 0, 0))
    slab(leg, -2.6, -0.2, -2.6, 5.2, 6.0, 5.2, 7, 21, ("n", "s", "e", "w"))
    slab(leg, -3.0, 5.6, -3.2, 6.0, 3.2, 6.0, 7, 23, ("n", "s", "e", "w"))
    leg.box(st, -3.2, 8.4, -3.4, 6.4, 2.0, 6.4)
    for i in range(3):
        leg.box(lt if i % 2 else dk, -3.0 + i * 2.05, 8.7, -4.6, 1.85, 1.7, 1.8)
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

AUR_FACE = {"skin": "marble", "dark": "marble_dark", "socket": "void", "eye": "glow", "lip": "marble_dark"}


def coral_growth(p, at, rot, mat, k=1.0):
    """A little branching coral: a stem that forks twice, pale at the tips."""
    q = kid(p, at, rot)
    q.box(mat, -0.35 * k, -1.6 * k, -0.35 * k, 0.7 * k, 1.8 * k, 0.7 * k)
    for s in (1, -1):
        b = kid(q, (0, -(1.0 + 0.4 * s) * k, 0), (0.2 * s, 0, s * 0.7))
        b.box(mat, -0.27 * k, -1.4 * k, -0.27 * k, 0.54 * k, 1.5 * k, 0.54 * k)
        b.box("barnacle", -0.2 * k, -1.8 * k, -0.2 * k, 0.4 * k, 0.5 * k, 0.4 * k)
    t = kid(q, (0, -1.5 * k, 0), (-0.25, 0, 0.1))
    t.box(mat, -0.25 * k, -1.3 * k, -0.25 * k, 0.5 * k, 1.4 * k, 0.5 * k)
    t.box("barnacle", -0.18 * k, -1.7 * k, -0.18 * k, 0.36 * k, 0.5 * k, 0.36 * k)


def barnacles(p, pts):
    for x, y, z, k in pts:
        q = kid(p, (x, y, z), (0.3 * k, k, 0.2))
        q.box("barnacle", -0.55 * k, -0.5 * k, -0.55 * k, 1.1 * k, 0.9 * k, 1.1 * k)
        q.box("void", -0.2 * k, -0.62 * k, -0.2 * k, 0.4 * k, 0.2 * k, 0.4 * k)


def hollow_chorister() -> Part:
    root = Part("root")
    head = Part("head", (0, -8.6, -0.4), (0, 0, 0))
    head.box("marble", -1.3, -1.0, -1.3, 2.6, 1.8, 2.8)
    head.box("marble", -2.8, -7.0, -2.8, 5.6, 5.4, 5.6)
    head.box("marble", -2.2, -2.0, -2.6, 4.4, 1.6, 3.6)
    A.human_face(head, {**AUR_FACE, "eye": "void"}, 5.4, 7.0, 5.6, eye_y=0.62, eye_w=1.3, eye_h=0.9, nose=0.8, gaunt=True, mouth=False, tilt=-0.15)
    for k in range(8):                                                   # the open singing mouth, lips all round it
        a = k * math.pi / 4
        kid(head, (math.sin(a) * 0.85, -1.9 - math.cos(a) * 1.05, -2.95), (0, 0, a)).box("marble_dark", -0.45, -0.25, -0.3, 0.9, 0.45, 0.6)
    head.box("void", -0.75, -2.8, -3.0, 1.5, 1.8, 0.5)
    head.box("glow", -0.4, -2.3, -3.1, 0.8, 1.0, 0.3)
    for s in (1, -1):                                                    # dark tears and cracks
        sb(head, "void", s, 1.1, -3.9, -2.95, 0.3, 2.4, 0.3)
        kid(head, (s * 2.0, -6.4, -2.95), (0, 0, s * 0.3)).box("crack", -0.12, 0, -0.1, 0.24, 1.8, 0.3)
    for i in range(9):                                                   # linen hood in folds
        a = -2.0 + i * 0.5
        q = kid(head, (math.sin(a) * 2.9, -4.4 - math.cos(a) * 3.0, -2.6), (0, 0, a))
        q.box("cloth", -1.05, -0.7, -0.4, 2.1, 1.1, 3.6)
        q.box("bronze_bright" if i % 2 == 0 else "cloth", -1.0, -0.85, -0.55, 2.0, 0.5, 0.5)
        q.box("cloth", -0.9, -0.9, 2.2, 1.8, 1.1, 3.4)
    head.box("cloth", -2.8, -6.8, 1.8, 5.6, 6.0, 1.6)
    A.drape(head, "cloth", 6.6, 6.4, 4, at=(0, -4.8, 3.3), rx=0.08, t=0.5, rag=0.15)
    for s in (1, -1):
        A.drape(head, "cloth", 3.6, 5.6, 2, at=(s * 3.2, -4.4, 1.2), face=math.pi / 2, rx=0.05 * s, t=0.5, rag=0.15)
    halo = head.add(Part("halo", (0, -4.0, 3.9), (0, 0, 0)))              # a broken bronze halo with rays
    for k in range(16):
        if k in (5, 6):
            continue
        a = k * math.pi / 8
        q = kid(halo, (math.sin(a) * 5.0, -math.cos(a) * 5.0, 0), (0, 0, a))
        q.box("bronze", -1.05, -0.5, 0, 2.1, 1.0, 0.7)
        if k % 2 == 0:
            q.box("bronze_bright", -0.25, -2.4 + (k % 4) * 0.35, 0.1, 0.5, 2.2, 0.4)
        else:
            q.box("glow", -0.25, -0.25, -0.1, 0.5, 0.5, 0.4)

    body = Part("body", (0, -8.6, 0), (0, 0, 0))
    body.box("marble", -4.0, 0, -2.2, 8.0, 11.2, 4.4)
    A.lames(body, "bronze", "bronze_bright", 8.6, 5.2, -0.6, 1.0, 3, flare=0.25)   # bronze collar
    A.drape(body, "cloth", 8.6, 9.2, 5, at=(0, 2.2, -2.6), rx=0.0, t=0.5)
    A.drape(body, "cloth", 8.6, 9.2, 5, at=(0, 2.2, 2.6), rx=0.0, t=0.5)
    for s in (1, -1):
        A.drape(body, "cloth", 4.8, 9.0, 2, at=(s * 4.2, 2.2, 0), face=math.pi / 2, t=0.5)
        q = kid(body, (s * 1.7, 1.8, -3.0), (-0.02, 0, s * -0.03))           # stole with sea-teal signs
        q.box("bronze_bright", -0.8, 0, -0.25, 1.6, 15.0, 0.4)
        q.box("cloth", -0.55, 0.2, -0.4, 1.1, 14.4, 0.3)
        for i in range(4):
            q.box("glow", -0.3, 1.6 + i * 3.2, -0.5, 0.6, 0.9, 0.25)
        q.box("bronze", -0.9, 14.6, -0.4, 1.8, 1.0, 0.7)
    A.belt(body, "bronze", "bronze_bright", 8.8, 5.6, 10.4, 1.1)
    kid(body, (0, 5.0, -3.0), (0, 0, 0.78)).box("bronze", -0.9, -0.9, -0.4, 1.8, 1.8, 0.7)
    body.box("glow", -0.4, 4.6, -3.6, 0.8, 0.8, 0.4)
    A.drape(body.add(Part("sway_robe_front", (0, 11.4, -2.6), (-0.04, 0, 0))), "cloth", 8.4, 20.0, 6, rx=0.0, t=0.6, fold=0.6, rag=0.12, flare=0.08)
    A.drape(body.add(Part("sway_robe_back", (0, 11.4, 2.6), (0.05, 0, 0))), "cloth", 8.8, 20.4, 6, rx=0.0, t=0.6, fold=0.6, rag=0.12, flare=0.08)
    for s in (1, -1):
        A.drape(body, "cloth", 5.0, 19.8, 3, at=(s * 4.1, 11.4, 0), face=math.pi / 2, rx=0.05 * s, t=0.6, fold=0.5, rag=0.12)
    barnacles(body, [(2.8, 8.4, -2.9, 1.0), (-3.4, 14.0, -3.0, 1.2), (-2.6, 15.0, -3.0, 0.8), (3.4, 20.0, -3.4, 1.1)])
    arm = Part("left_arm", (5.4, -7.4, 0), (0, 0, -0.04))
    arm.box("cloth", -1.7, -1.3, -1.9, 3.4, 2.2, 3.8)
    a, b, e = bent_limb(arm, 12.6, ("cloth", "marble"), (3.2, 3.4, 2.2, 1.7), None, 0.2)
    A.skirt(b, "cloth", 3.4, 3.4, -1.2, 5.0, 3, t=0.45, fold=0.3, lean=-0.18, hem="bronze_bright")
    A.drape(arm.add(Part("sway_sleeve_l", (0.2, 7.4, 1.4), (0.1, 0, 0))), "cloth", 3.2, 6.0, 2, rag=0.2)
    A.hand(e, 1, 2.4, "marble", None, fingers=4, fl=2.3, palm=1.6, y=-0.2, curl=0.2, splay=0.06)
    leg = Part("left_leg", (2.0, 3.0, 0), (0, 0, 0))
    leg.box("marble_dark", -1.7, 0, -1.7, 3.4, 19.4, 3.4)
    A.paw(kid(leg, (0, 21.0, 0)), 1, 3.4, 4.6, "marble", "marble", "marble_dark", toes=5, h=1.6, cl=0.2, y=-1.6)
    tab = Part("tablet", (0, 13.0, -1.0), (-0.9, 0, 0))                    # hymn tablet held out, corner broken off
    tab.box("marble_dark", -2.4, -0.4, -6.0, 4.8, 0.8, 4.6)
    tab.box("marble_dark", -2.4, -0.4, -1.6, 3.4, 0.8, 1.6)
    tab.box("bronze", -2.7, -0.55, -6.3, 5.4, 1.1, 0.6)
    for s in (1, -1):
        sb(tab, "bronze", s, 2.2, -0.55, -6.0, 0.5, 1.1, 4.4 if s > 0 else 6.0)
    for i in range(5):
        for x, w in ((-1.9, 1.3), (-0.3, 0.7), (0.7, 1.1)):
            tab.box("glow", x, -0.55, -5.4 + i * 0.95, w - 0.3 * ((i + int(x * 3)) % 2), 0.25, 0.3)
    bone_set(root, head, body, arm, leg)
    root.children[4].add(tab)                                            # left hand holds the hymn
    return root


def brine_lancer() -> Part:
    root = Part("root")
    head = Part("head", (0, 1.0, -0.6), (0, 0, 0))
    head.box("marble", -1.4, -1.0, -1.4, 2.8, 1.6, 2.8)
    head.box("marble", -2.7, -6.8, -2.6, 5.4, 5.2, 5.4)
    head.box("marble", -2.0, -1.8, -2.5, 4.0, 1.5, 3.4)
    A.human_face(head, AUR_FACE, 5.2, 6.8, 5.2, eye_y=0.55, eye_w=1.1, eye_h=0.6, nose=0.7, brow=False)
    A.dome(head, "bronze", 6.6, 2.4, 6.8, -5.4, 3)                         # crested bronze helm: browband, nasal, cheek plates, neck guard
    head.box("bronze_bright", -3.4, -5.6, -3.4, 6.8, 0.8, 6.8)
    kid(head, (0, -5.0, -3.4), (0.04, 0, 0)).box("bronze", -0.45, 0, -0.4, 0.9, 2.4, 0.6)
    for s in (1, -1):
        q = kid(head, (s * 2.9, -4.9, -1.4), (0, s * -0.12, 0))
        sb(q, "bronze", s, -0.3, 0, -1.9, 0.8, 3.2, 3.6)
        sb(q, "bronze", s, -0.6, 3.0, -2.0, 0.9, 1.6, 2.4)
        sb(q, "bronze_bright", s, -0.4, 0.2, -2.1, 1.0, 4.2, 0.4)
    A.lames(kid(head, (0, -3.6, 2.6), (0.2, 0, 0)), "bronze", "bronze_bright", 6.0, 1.0, 0, 1.0, 3, flare=0.25)
    A.fan(head, "bronze", "bronze_bright", (0, -5.8, 0.4), 7, 5.6, 1.6, 0.75, -1.35, t=0.5)   # fin crest
    barnacles(head, [(-2.6, -7.2, -1.0, 1.0), (2.0, -7.4, 1.2, 1.2), (-1.0, -7.2, 2.6, 0.9), (3.2, -5.0, 1.8, 0.8)])
    hc = head.add(Part("helm_coral", (2.8, -6.6, 0.4), (0, 0, 0.6)))
    coral_growth(hc, (0, 0, 0), (0, 0, 0), "coral", 1.2)
    coral_growth(hc, (0, 0.6, 1.4), (-0.4, 0, 0.2), "coral_b", 0.8)

    body = Part("body", (0, 1.0, 0), (0, 0, 0))
    body.box("marble", -3.8, 0, -2.1, 7.6, 12.0, 4.2)
    body.box("bronze", -4.1, 0.2, -2.5, 8.2, 7.0, 5.0)                      # muscled cuirass
    for s in (1, -1):
        sb(kid(body, (s * 0.15, 0.7, -2.6), (0.08, s * -0.16, 0)), "bronze", s, 0, 0, -0.7, 3.6, 2.8, 1.0)
        for i in range(3):
            sb(body, "bronze", s, 0.15, 3.8 + i * 1.1, -2.95, 1.7 - i * 0.15, 0.95, 0.6)
        sb(body, "bronze_bright", s, 2.6, -0.3, -2.8, 1.5, 1.0, 5.6)
        sb(kid(body, (s * 0.2, 0.7, 2.5), (0, s * 0.12, 0)), "bronze", s, 0, 0, -0.3, 3.4, 3.4, 0.9)
    body.box("bronze_bright", -4.2, 6.8, -2.7, 8.4, 0.6, 5.4)
    A.belt(body, "kelp", "bronze_bright", 8.0, 5.0, 7.6, 1.3)
    for i, (x, y, z, rz, m, k) in enumerate(((-3.6, 1.0, -2.8, -0.5, "coral", 1.1), (3.2, 4.4, -2.6, 0.9, "coral_b", 0.9), (2.4, 0.6, 2.8, 0.4, "coral", 1.3), (-2.6, 4.6, 2.8, -0.6, "coral_b", 1.0))):
        coral_growth(body, (x, y, z), (0.7 if z < 0 else -0.7, 0, rz), m, k)
        A.rubble(body, [m, "barnacle"], (x - 1.4, y - 1.0, z - 0.2, 2.8, 2.4, 0.4), 4, i, (0.8, 1.6), 0.6, ("n" if z < 0 else "s",))
    barnacles(body, [(1.6, 6.0, -2.9, 0.9), (-1.8, 2.4, -3.2, 0.8), (-3.0, 6.2, -2.7, 1.1)])
    for s in (1, -1):                                                    # kilt of bronze strips over linen
        A.drape(body, "cloth", 4.0, 5.2, 2, at=(s * 3.8, 8.6, 0), face=math.pi / 2, rx=0.1 * s, rag=0.3)
    for z, rx in ((-2.4, -0.1), (2.4, 0.1)):
        A.drape(body, "cloth", 7.6, 5.4, 4, at=(0, 8.6, z), rx=rx, rag=0.3)
        for i in range(4):
            q = kid(body, (-2.9 + i * 1.93, 8.6, z * 1.18), (rx, 0, 0))
            q.box("bronze", -0.7, 0, -0.25, 1.4, 3.6, 0.5)
            q.box("bronze_bright", -0.7, 3.2, -0.35, 1.4, 0.5, 0.7)
    for i, x in enumerate((-2.6, 0.0, 2.6)):                               # hanging kelp with bladders
        k = body.add(Part(f"sway_kelp_{i}", (x, 9.0, -3.2), (-0.05, 0, 0)))
        for j in range(3):
            q = kid(k, (0.1 * (-1) ** j, j * 2.1, 0), (0.1 * (-1) ** j, 0, 0.12 * (-1) ** (i + j)))
            q.box("kelp", -0.8 + j * 0.12, 0, -0.15, 1.6 - j * 0.24, 2.4, 0.3)
            q.box("kelp", 0.5, 0.9, -0.3, 0.6, 0.7, 0.6)
    arm = Part("left_arm", (5.0, 2.2, 0), (0, 0, -0.05))
    arm.box("marble", -1.6, -1.1, -1.7, 3.2, 2.0, 3.4)
    a, b, e = bent_limb(arm, 9.0, ("marble", "marble"), (2.9, 2.3, 2.5, 2.0), "marble_dark", 0.22)
    A.cuff(b, 1, "bronze", "bronze_bright", 0.8, 2.8, 2.8, 2.9)
    barnacles(b, [(1.5, 1.6, 0.4, 0.8), (1.5, 2.6, -0.6, 0.6)])
    A.fist(e, 1, 2.6, "marble", "marble_dark", y=-0.2, h=2.3)
    pd = arm.add(Part("pauldron_left", (0.4, -1.0, 0), (0, 0, 0)))
    A.pauldron(pd, 1, (0.1, 0, 0), 4.2, 4.6, "bronze", "bronze_bright", lames=3, tilt=0.3, h=1.3)
    pc = pd.add(Part("pauldron_coral_l", (1.2, -1.0, -0.6), (0, 0, 0.5)))
    coral_growth(pc, (0, 0, 0), (0, 0, 0), "coral_b", 1.2)
    coral_growth(pc, (0, 0.4, 1.4), (-0.4, 0, 0.3), "coral", 0.9)
    leg = Part("left_leg", (2.0, 13.0, 0), (0, 0, 0))
    a, b, e = bent_limb(leg, 9.4, ("marble", "marble"), (3.5, 2.8, 2.9, 2.2), None, -0.14)
    b.box("bronze", -1.5, -1.2, -2.2, 3.0, 1.8, 1.0)
    b.box("bronze_bright", -0.5, -0.9, -2.5, 1.0, 1.2, 0.5)
    A.cuff(b, 1, "bronze", "bronze_bright", 0.8, 3.2, 3.1, 3.2)
    coral_growth(b, (1.5, 2.0, -0.6), (0, 0, 1.2), "coral", 0.7)
    A.paw(e, 1, 3.6, 4.4, "marble", "marble", "marble_dark", toes=5, h=1.6, cl=0.2)
    for x in (-0.2,):                                                    # sandal straps
        e.box("bronze", -1.7, 0.4, -1.8, 3.4, 0.5, 2.0)
        e.box("bronze", -1.9, 1.35, -2.6, 3.8, 0.3, 4.4)
    spear = Part("spear", (0, 10.4, 0), (0, 0, 0))
    spear.box("wood", -0.5, -0.5, -22.0, 1.0, 1.0, 30.0)
    spear.box("bronze", -0.5, -0.5, 7.6, 1.0, 1.0, 2.2)
    for z in (-2.0, -0.6, 0.8):
        spear.box("kelp", -0.62, -0.62, z, 1.24, 1.24, 0.8)
    spear.box("bronze_bright", -0.75, -0.75, -22.8, 1.5, 1.5, 1.2)
    for z, h, l in ((-24.6, 1.8, 2.2), (-26.4, 2.8, 2.0), (-28.0, 2.0, 1.8), (-29.4, 1.0, 1.6)):
        spear.box("bronze", -0.3, -h / 2, z, 0.6, h, l)
    spear.box("bronze_bright", -0.42, -0.25, -28.8, 0.84, 0.5, 6.2)
    for s in (1, -1):                                                    # two barbs
        kid(spear, (0, s * 0.6, -23.2), (s * 0.45, 0, 0)).box("bronze", -0.25, -0.35, -3.6, 0.5, 0.7, 3.8)
    coral_growth(spear, (0.4, -0.4, -21.6), (0.4, 0, 0.7), "coral", 0.8)
    coral_growth(spear, (-0.4, 0.3, -20.6), (0.2, 0, -2.2), "coral_b", 0.6)
    A.drape(kid(spear, (0, 0.4, -20.2)), "kelp", 1.8, 3.8, 2, face=math.pi / 2, rx=0.0, rag=0.4, t=0.25)
    bone_set(root, head, body, arm, leg)
    root.children[3].add(spear)
    return root


def last_magistrate() -> Part:
    """Built at 1.8 blocks; the renderer scales it x2 (3.6-block hitbox)."""
    root = Part("root")
    head = Part("head", (0, -4.4, -0.6), (0, 0, 0))
    head.box("marble", -1.2, -0.8, -1.2, 2.4, 1.4, 2.4)
    head.box("marble", -2.5, -6.2, -2.5, 5.0, 5.0, 5.0)
    head.box("marble", -1.9, -1.6, -2.4, 3.8, 1.4, 3.2)
    A.human_face(head, AUR_FACE, 5.0, 6.4, 5.0, eye_y=0.60, eye_w=1.0, eye_h=0.55, nose=0.85, gaunt=True, tilt=0.22, ears=0.7)
    for i in range(7):                                                   # long carved beard in locks
        o = i - 3
        lock(head, "marble_dark" if i % 2 else "marble", (o * 0.58, -1.0 + abs(o) * -0.35, -2.7 + abs(o) * 0.2), (-0.03, 0, -o * 0.05), 0.75, 5.0 - abs(o) * 0.7, 0.9)
        if abs(o) < 3:
            lock(head, "marble_dark", (o * 0.6, 0.4, -2.9 + abs(o) * 0.2), (-0.02, 0, -o * 0.04), 0.7, 4.0 - abs(o) * 0.6, 0.7)
    for s in (1, -1):
        lock(head, "marble_dark", (s * 0.3, -2.1, -3.0), (0.0, 0, s * -0.7), 0.6, 1.9, 0.5)        # moustache
        for i in range(3):
            lock(head, "marble_dark", (s * 2.4, -4.8 + i * 0.7, 0.4 + i * 0.7), (0.2, 0, s * -0.12), 0.9, 4.4, 0.7)
    m = kid(head, (0, -5.6, -0.1))                                        # tall judge's mitre: banded panels, a teal stone, a cracked point
    for i, (w, d, y, h) in enumerate(((6.0, 5.8, -1.0, 1.4), (6.2, 5.6, -3.0, 2.2), (5.6, 5.0, -4.8, 2.0), (4.6, 4.0, -6.2, 1.6), (3.0, 2.8, -7.2, 1.2))):
        m.box("bronze_bright" if i == 0 else "bronze", -w / 2, y, -d / 2, w, h, d)
    for s in (1, -1):
        q = kid(m, (s * 0.2, -1.0, -2.9), (0.10, 0, s * 0.16))
        q.box("bronze_bright", -0.35, -5.8, -0.4, 0.7, 5.8, 0.7)
        A.shard(m, "bronze", (s * 2.6, -1.6, -2.0), (0.05, 0, s * 0.18), 0.9, 4.4, "bronze_bright")
        A.shard(m, "bronze", (s * 2.6, -1.6, 2.0), (-0.05, 0, s * 0.18), 0.9, 4.4, "bronze_bright")
        A.drape(m, "cloth", 1.3, 7.4, 1, at=(s * 1.6, -0.4, 3.0), rx=0.05, rag=0.2)
    kid(m, (0, -2.6, -3.1), (0, 0, 0.78)).box("glow", -0.65, -0.65, -0.3, 1.3, 1.3, 0.6)
    kid(head, (1.3, -5.4, -2.7), (0, 0, -0.25)).box("crack", -0.12, 0, -0.15, 0.24, 3.0, 0.3)
    barnacles(m, [(-2.2, -4.6, -2.4, 0.9), (2.4, -3.0, 1.6, 1.0)])

    body = Part("body", (0, -4.4, 0), (0, 0, 0))
    body.box("marble", -3.4, 0, -1.9, 6.8, 10.4, 3.8)
    A.skirt(body, "bronze", 8.6, 5.0, -0.5, 3.4, 5, lean=-0.18, t=0.6, hem="bronze_bright", fold=0.35)     # broad verdigris mantle
    A.lames(body, "bronze", "bronze_bright", 5.4, 4.2, -1.2, 0.7, 2, flare=0.4)
    for z in (-2.3, 2.3):
        A.drape(body, "bronze", 7.4, 7.8, 5, at=(0, 2.4, z), rx=0.0, t=0.6, fold=0.4)
    for s in (1, -1):
        A.drape(body, "bronze", 4.2, 7.8, 2, at=(s * 3.6, 2.4, 0), face=math.pi / 2, t=0.6)
        kid(body, (s * 2.2, 3.4 + s, -2.8), (0, 0, s * 0.2)).box("crack", -0.15, 0, -0.1, 0.3, 4.0, 0.3)
        kid(body, (s * 2.8, 6.0 + s, -2.8), (0, 0, s * -0.7)).box("crack", -0.12, 0, -0.1, 0.24, 1.8, 0.3)
    q = kid(body, (0, 3.2, -3.1))                                          # chain of office and its seal
    for i in range(9):
        a = -1.5 + i * 0.375
        kid(body, (math.sin(a) * 3.0, 0.6 + math.cos(a) * 3.0, -3.3), (0, 0, -a)).box("bronze_bright", -0.45, -0.3, -0.2, 0.9, 0.6, 0.5)
    for k in range(6):
        a = k * math.pi / 3
        kid(q, (math.sin(a) * 0.9, 0.9 - math.cos(a) * 0.9, -0.3), (0, 0, a)).box("bronze_bright", -0.55, -0.35, -0.25, 1.1, 0.6, 0.6)
    q.box("glow", -0.5, 0.4, -0.5, 1.0, 1.0, 0.4)
    A.belt(body, "cloth", "bronze_bright", 7.6, 5.0, 9.6, 1.2)
    A.drape(body.add(Part("robe_front", (0, 10.4, -2.3), (-0.03, 0, 0))), "bronze", 8.0, 17.6, 6, rx=0.0, t=0.8, fold=0.6, flare=0.1, hem="bronze_bright")
    A.drape(body.add(Part("robe_back", (0, 10.4, 2.3), (0.04, 0, 0))), "bronze", 8.4, 17.8, 6, rx=0.0, t=0.8, fold=0.6, flare=0.1, hem="bronze_bright")
    for s in (1, -1):
        A.drape(body, "bronze", 4.6, 17.4, 2, at=(s * 3.9, 10.4, 0), face=math.pi / 2, rx=0.05 * s, t=0.8, hem="bronze_bright")
        st = body.add(Part(f"sway_stole_{'l' if s > 0 else 'r'}", (s * 2.2, 0.6, -3.3), (-0.05, 0, 0)))
        st.box("cloth", -0.75, 0, -0.2, 1.5, 14.0, 0.4)
        st.box("bronze_bright", -0.8, 13.2, -0.3, 1.6, 0.6, 0.6)
        for i in range(3):
            st.box("cloth", -0.7 + i * 0.5, 13.8, -0.15, 0.35, 1.3, 0.3)
            st.box("glow", -0.3, 3.0 + i * 3.2, -0.35, 0.6, 0.8, 0.3)
            st.box("bronze", -0.5, 4.2 + i * 3.2, -0.32, 1.0, 0.3, 0.3)
    coral_growth(body, (-3.4, 14.0, -3.2), (0.8, 0, -0.5), "coral", 1.0)
    barnacles(body, [(-2.4, 16.0, -3.2, 1.0), (3.0, 20.0, -3.4, 1.2), (3.8, 1.0, -2.4, 0.8)])
    arm = Part("left_arm", (5.0, -3.2, 0), (0, 0, -0.05))
    arm.box("bronze", -1.7, -1.3, -1.9, 3.4, 2.2, 3.8)
    a, b, e = bent_limb(arm, 12.6, ("bronze", "marble"), (3.2, 3.2, 2.2, 1.7), None, 0.18)
    A.skirt(b, "bronze", 3.4, 3.4, -1.4, 4.4, 3, t=0.5, fold=0.3, lean=-0.16, hem="bronze_bright")
    A.cuff(b, 1, "bronze", "bronze_bright", 4.2, 1.6, 2.3, 2.4, ridge_=False)
    A.fist(e, 1, 2.4, "marble", "marble_dark", y=-0.2, h=2.2)
    leg = Part("left_leg", (1.8, 6.0, 0), (0, 0, 0))
    leg.box("marble_dark", -1.6, 0, -1.6, 3.2, 16.8, 3.2)
    A.paw(kid(leg, (0, 18.0, 0)), 1, 3.2, 4.4, "marble", "marble", "marble_dark", toes=5, h=1.4, cl=0.2, y=-1.4)
    scale = Part("scale", (0, 13.4, 0), (0, 0, 0))                       # the broken scale, carried as a staff
    scale.box("bronze", -0.5, -0.5, -18.0, 1.0, 1.0, 24.0)
    for z in (-12.0, -6.0, -2.0, 0.0, 2.0):
        scale.box("bronze_bright", -0.7, -0.7, z, 1.4, 1.4, 0.6)
    scale.box("marble_dark", -0.8, -0.8, 5.4, 1.6, 1.6, 1.6)
    scale.box("bronze_bright", -0.4, -0.4, 6.8, 0.8, 0.8, 1.0)
    scale.box("bronze", -7.0, -0.5, -18.5, 14.0, 1.0, 1.0)                  # beam with curled ends
    for s in (1, -1):
        sb(scale, "bronze_bright", s, 2.4, -0.7, -18.7, 0.8, 1.4, 1.4)
        q = kid(scale, (s * 6.8, 0, -18.0), (0, s * 0.6, 0))
        sb(q, "bronze_bright", s, 0, -0.4, -0.4, 1.6, 0.8, 0.8)
        kid(scale, (s * 0.6, 0, -19.0), (0, s * 0.35, 0)).box("bronze_bright", -0.3, -0.3, -2.6, 0.6, 0.6, 2.6)
    scale.box("bronze_bright", -0.9, -1.0, -19.4, 1.8, 2.0, 2.4)
    scale.box("glow", -0.4, -0.4, -20.6, 0.8, 0.8, 1.0)

    def pan(p, l, broken):
        for x, z in ((-1.1, -0.9), (1.1, -0.9), (0, 1.2)):                  # three chains
            p_ = kid(p, (0, 0, 0), (math.atan2(z, l), 0, -math.atan2(x, l)))
            for i in range(int(l / 0.8)):
                p_.box("bronze_bright", -0.12 - 0.08 * (i % 2), i * 0.8, -0.2 + 0.08 * (i % 2), 0.24 + 0.16 * (i % 2), 0.65, 0.4 - 0.16 * (i % 2))
        p.box("marble_dark", -1.6, l, -1.6, 1.9 if broken else 3.2, 0.5, 3.2)
        if not broken:
            p.box("bronze", -1.2, l + 0.4, -1.2, 2.4, 0.4, 2.4)
            for x in (-1.8, 1.4):
                p.box("bronze_bright", x, l - 0.4, -1.7, 0.4, 0.8, 3.4)
            p.box("bronze_bright", -1.7, l - 0.4, -1.8, 3.4, 0.8, 0.4)
        else:
            p.box("bronze_bright", -1.8, l - 0.4, -1.7, 0.4, 0.8, 2.6)
            kid(p, (0.3, l + 0.1, 0.6), (0, 0, 0.5)).box("marble_dark", 0, 0, -0.8, 0.9, 0.4, 1.4)

    # the staff is held so that "down" for the pans is -z -> they hang along +y of the scale part as before
    pan(scale.add(Part("sway_pan_l", (6.4, 0.4, -18.0), (0, 0, 0))), 4.2, False)
    pan(scale.add(Part("sway_pan_r", (-6.4, 0.4, -18.0), (0, 0, 0))), 2.6, True)
    scale.box("crack", -0.15, -0.65, -14.0, 0.3, 0.2, 8.0)
    bone_set(root, head, body, arm, leg)
    root.children[3].add(scale)
    return root


def gull_wraith() -> Part:
    """A spectral sea-bird: the arm bones are wings (flapped in KinPoses), the legs are tucked talons."""
    root = Part("root")
    head = Part("head", (0, 12.4, -4.6), (0, 0, 0))
    head.box("feather", -1.6, -2.6, -2.4, 3.2, 2.9, 3.4)
    head.box("feather", -1.2, -3.1, -1.8, 2.4, 0.8, 2.4)
    head.box("beak", -0.6, -1.5, -4.4, 1.2, 1.0, 2.2)                       # hooked beak in three pieces, slightly open
    head.box("beak", -0.5, -1.4, -5.8, 1.0, 0.9, 1.6)
    h = head.add(Part("beak_hook", (0, -0.9, -5.8), (0.6, 0, 0)))
    h.box("beak", -0.4, -0.4, -0.8, 0.8, 1.2, 0.9)
    h.box("beak", -0.25, 0.6, -0.8, 0.5, 0.7, 0.5)
    jaw = kid(head, (0, -0.4, -2.2), (0.18, 0, 0))
    jaw.box("beak", -0.5, 0, -3.0, 1.0, 0.5, 3.2)
    jaw.box("tongue", -0.25, -0.12, -2.6, 0.5, 0.2, 2.4)
    for s in (1, -1):
        A.eye(head, s, (1.25, -1.7, -2.0), 0.9, 0.8, ("void", "glow"), yaw=0.9, tilt=0.35, brow="feather_dark")
        sb(head, "void", s, 0.3, -1.3, -4.2, 0.4, 0.3, 0.8)
        lock(head, "feather", (s * 1.4, -1.4, -0.2), (0.9, 0, s * -0.3), 1.0, 2.6, 0.5)
        lock(head, "feather_dark", (s * 0.6, -2.9, -0.4), (-1.2, 0, s * 0.2), 0.8, 2.6, 0.4, up=True)
    body = Part("body", (0, 12.6, -3.2), (0, 0, 0))
    body.box("feather", -1.5, -1.8, -1.6, 3.0, 3.2, 2.6)
    body.box("feather", -2.4, -1.9, 0, 4.8, 3.9, 5.6)
    body.box("feather", -1.8, -1.6, 5.0, 3.6, 2.8, 3.0)
    for r in range(3):                                                   # breast and back feathers in rows
        for i in range(3 + r % 2):
            o = i - (2 + r % 2) / 2
            lock(body, "feather", (o * 1.3, 0.6 + r * 0.3, -1.2 + r * 1.9), (0.9, 0, -o * 0.1), 1.4, 3.0, 0.5)
            lock(body, "feather_dark", (o * 1.3, -1.9, 0.2 + r * 1.9), (1.35, 0, -o * 0.08), 1.4, 3.0, 0.5)
    t = body.add(Part("sway_tail", (0, -0.6, 7.6), (-0.1, 0, 0)))
    for i in range(7):
        o = i - 3
        q = kid(t, (o * 0.4, abs(o) * 0.1, 0), (0, o * 0.14, 0))
        q.box("feather", -0.6, -0.15, 0, 1.2, 0.3, 3.8 - abs(o) * 0.2)
        q.box("feather_dark", -0.45, -0.13, 3.6 - abs(o) * 0.2, 0.9, 0.26, 1.5)
    for i, x in enumerate((-1.2, 1.2)):                                    # torn trails of spirit where the belly ends
        w = body.add(Part(f"wisp_trail_{i}", (x, 1.4, 5.4), (0.9, 0, 0)))
        for k in range(3):
            lock(w, "feather", ((k - 1) * 0.6, 0, 0), (0.15 * (k - 1), 0, (k - 1) * -0.15), 0.8, 5.4 - abs(k - 1), 0.3, tip="glow" if k == 1 else None)
    wing = Part("left_arm", (2.2, 11.6, -1.4), (0, 0, 0))
    wing.box("feather_dark", -0.4, -0.6, -1.6, 3.8, 1.2, 1.7)
    wing.box("feather_dark", 3.0, -0.5, -1.5, 3.4, 1.0, 1.5)
    for i in range(6):                                                   # secondaries under two rows of coverts
        q = kid(wing, (0.5 + i * 1.05, 0.05 * (i % 2), 0), (0, 0.04 * i, 0))
        q.box("feather", -0.65, -0.12, 0, 1.3, 0.24, 4.6)
        q.box("feather_dark", -0.45, -0.1, 4.4, 0.9, 0.2, 1.1)
        q = kid(wing, (0.5 + i * 1.05, -0.35, -0.2), (-0.06, 0.03 * i, 0))
        q.box("feather_dark" if i % 2 else "feather", -0.6, -0.12, 0, 1.2, 0.24, 2.4)
    tip = wing.add(Part("left_wingtip", (6.0, 0, 0), (0, 0, 0)))
    tip.box("feather", -0.2, -0.45, -1.4, 4.4, 0.9, 1.4)
    for i in range(8):                                                   # primaries fan out
        q = kid(tip, (0.3 + i * 0.52, 0.04 * (i % 2), -0.4), (0, 0.10 + i * 0.18, 0))
        l = 5.4 + min(i, 5) * 0.65
        q.box("feather", -0.55, -0.1, 0, 1.1, 0.2, l * 0.66)
        q.box("feather_dark", -0.4, -0.08, l * 0.64, 0.8, 0.16, l * 0.36)
        if i < 6:
            q = kid(tip, (0.3 + i * 0.65, -0.3, -0.5), (-0.05, 0.08 + i * 0.16, 0))
            q.box("feather", -0.5, -0.1, 0, 1.0, 0.2, 2.6)
    kid(tip, (2.6, 0, -1.2), (0, -0.5, 0)).box("feather_dark", -0.3, -0.2, -1.6, 0.6, 0.4, 1.8)                    # thumb feather
    leg = Part("left_leg", (1.0, 14.4, 2.2), (0.9, 0, 0))
    leg.box("feather", -0.5, -0.3, -0.5, 1.0, 1.2, 1.0)
    leg.box("beak", -0.28, 0.6, -0.28, 0.56, 1.8, 0.56)
    A.bird_foot(kid(leg, (0, 2.5, 0), (-0.5, 0, 0)), 1, 1.7, "beak", "void", w=0.45)
    bone_set(root, head, body, wing, leg)
    return root


# ------------------------------------------------------------------ fitting to the hitbox

SKIP_FIT = ("crystal", "halo", "feather", "horn", "totem", "fetish", "staff", "spear", "scale", "knife", "club",
            "sling", "axe", "cape", "robe", "greatblade", "sword", "greatblade", "tablet", "sway", "wisp", "pan", "shield", "helm_coral")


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
    "goblin_war_totem": (war_totem, GOBLIN_PAL, (128, 64), 0.0, False, False),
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
            entry = pal.get(b.mat) or COMMON[b.mat]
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
            if path and not DETAIL.fullmatch(c.name):                 # detail pieces from anatomy.py are never looked up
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
        "                        boolean translucent, String... joints) {}",
        "",
    ]
    for name, (root, tw, th, reach, glow, trans) in results.items():
        const = name.upper()
        paths = ", ".join(f'"{p}"' for p in extra_paths(root))
        lines.append(f"    public static final Build {const} = new Build(\"{name}\",")
        lines.append(f"            new ModelLayerLocation(ProjectZero.id(\"kin_{name}\"), \"main\"), {reach}F,")
        lines.append(f"            new String[]{{{paths}}},")
        lines.append(f"            {str(glow).lower()}, {str(trans).lower()}{''.join(f', "{j}"' for j in root.joints)});")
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
        name_details(root)
        if TARGET.get(name):
            reach = round(reach * fit(root, TARGET[name] * 16.0), 2)
        root.joints = joints.rig(root)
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
