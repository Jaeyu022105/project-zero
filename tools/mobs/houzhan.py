"""Houzhan, the Cloudstep Ape: model, texture and previews (DESIGN-DOCUMENT §22c, §22i, §23e).

Run from the repo root:  python tools/mobs/houzhan.py [--preview DIR]

Writes:
  - the createBodyLayer() body into client/mob/HouzhanModel.java (between the GENERATED markers)
  - textures/entity/houzhan.png, houzhan_eyes.png (glow layer) and houzhan_mist.png (Mist Doubles)
  - preview PNGs when --preview is given

Our own ape (§22c): tall and lean, about 2.75 blocks standing hunched. Long grey-white fur streaked moss
green, a dark slate face and hands, amber eyes under a heavy brow, a plain calcite circlet (no gold),
banded pillar-rock plates (grey tuff, white calcite, dark basalt) grown into the shoulders, forearms and
shins, long arms that reach his knees, short bowed legs with grasping feet, and a long tail that trails
behind him. His staff is segmented pillar stone bound with vines; the two outer segments slide out for
the Reaching Thrust. Nothing is taken from any other monkey king's design (no gold, no cape, no plumes).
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

TEX_W, TEX_H = 256, 128
ROOT = Path(__file__).resolve().parents[2]
JAVA = ROOT / "src/main/java/com/projectzero/client/mob/HouzhanModel.java"
TEX = ROOT / "src/main/resources/assets/projectzero/textures/entity/houzhan.png"
EYES = ROOT / "src/main/resources/assets/projectzero/textures/entity/houzhan_eyes.png"
MIST = ROOT / "src/main/resources/assets/projectzero/textures/entity/houzhan_mist.png"

TORSO_LEAN = 0.62     # radians forward; the arms and head counter-rotate (HouzhanModel uses these too)
TAIL_SEGMENTS = 6


def build() -> Part:
    root = Part("root")

    # ---- hips and legs. Ground is y = 24.
    hips = root.add(Part("hips", (0, 7.0, 2.0), (0, 0, 0)))
    hips.box("fur", -5.0, -4.0, -3.5, 10, 7, 7)
    hips.box("fur_dark", -4.0, 2.0, -3.0, 8, 2, 6)                    # under the seat
    hips.add(Part("hip_tuft", (0, -2.5, 3.5), (0.5, 0, 0))).box("fur_light", -4, -1, 0, 8, 3, 2)

    for side, s in (("left", 1), ("right", -1)):
        m = side == "right"
        thigh = hips.add(Part(f"{side}_thigh", (s * 3.6, 1.5, 0.0), (-0.55, 0, s * -0.12)))
        thigh.box("fur", -2.6, -1.0, -2.6, 5.2, 9, 5.2, m)
        thigh.box("fur_light", -2.9, 1.0, -2.9, 5.8, 3, 2.0, m)        # shaggy front of the thigh
        shin = thigh.add(Part(f"{side}_shin", (0, 7.6, 0.2), (1.05, 0, 0)))
        shin.box("fur", -2.2, 0, -2.2, 4.4, 8.5, 4.4, m)
        shin.box("rock", -2.6, 1.0, -2.8, 5.2, 4.0, 1.6, m)            # a rock plate on the shin
        shin.box("fur_light", -2.5, 5.5, -2.5, 5.0, 2.5, 5.0, m)       # ankle fringe
        foot = shin.add(Part(f"{side}_foot", (0, 8.0, 0.0), (-0.5, 0, 0)))
        foot.box("skin", -2.4, 0, -6.4, 4.8, 2.2, 8.0, m)              # long grasping foot
        foot.box("skin", -2.4, -0.6, 0.0, 4.8, 1.2, 1.8, m)            # heel pad
        for t, x in enumerate((-2.2, -0.75, 0.7)):
            toe = foot.add(Part(f"{side}_toe_{t}", (s * x if s > 0 else -x - 1.3, 1.0, -6.4), (0.15, 0, 0)))
            toe.box("skin", 0, -0.9, -2.2, 1.3, 1.8, 2.2, m)
            toe.box("nail", 0.15, -1.0, -2.6, 1.0, 1.0, 0.6, m)
        thumb = foot.add(Part(f"{side}_big_toe", (s * 2.4, 0.9, -3.0), (0, s * -0.8, 0)))
        thumb.box("skin", -0.7, -0.8, -2.6, 1.4, 1.6, 2.6, m)

    # ---- torso: belly then the big chest, leaning forward
    torso = hips.add(Part("torso", (0, -3.0, 0.0), (TORSO_LEAN, 0, 0)))
    torso.box("fur", -5.2, -8.0, -3.8, 10.4, 8.5, 7.6)                # waist
    torso.box("fur_light", -4.0, -7.5, -4.3, 8, 7, 1.0)               # pale belly
    chest = torso.add(Part("chest", (0, -7.5, 0.0), (0.0, 0, 0)))
    chest.box("fur", -7.5, -11.0, -5.0, 15, 11, 10)                    # barrel chest
    chest.box("fur_light", -5.5, -10.0, -5.6, 11, 8.5, 1.0)           # chest blaze
    chest.box("fur", -6.0, -13.5, -2.5, 12, 3, 7)                     # trapezius hump
    # mane: shaggy layers down the back and over the shoulders, standing off the body
    for i, (y, w, d) in enumerate(((-13.5, 13, 3.0), (-10.5, 14, 2.6), (-7.0, 12.5, 2.4), (-3.5, 11, 2.0))):
        mn = chest.add(Part(f"mane_{i}", (0, y, 4.4), (0.18 + i * 0.06, 0, 0)))
        mn.box("fur_streak" if i % 2 else "fur", -w / 2, 0, -0.5, w, 3.6, d)
    for side, s in (("left", 1), ("right", -1)):
        m = side == "right"
        # pillar rock grown into the shoulder: three chunky bands tilted against each other
        rk = chest.add(Part(f"{side}_shoulder_rock", (s * 6.6, -12.2, -0.5), (0.2, 0, s * 0.35)))
        rk.box("rock", -3.0, -2.4, -3.2, 6, 3.2, 6.4, m)
        rk.add(Part(f"{side}_shoulder_rock_b", (s * 0.8, -2.0, 0.6), (-0.3, s * 0.4, s * 0.25))).box(
            "rock_light", -2.0, -2.2, -2.2, 4.0, 2.4, 4.4, m)
        rk.add(Part(f"{side}_shoulder_rock_c", (s * -1.0, -1.6, -2.4), (0.45, 0, s * -0.2))).box(
            "rock_dark", -1.4, -1.8, -1.4, 2.8, 2.0, 2.8, m)
        ruff = chest.add(Part(f"{side}_ruff", (s * 7.4, -6.0, 0), (0, 0, s * -0.25)))
        ruff.box("fur_streak", -1.2 if s > 0 else -0.8, -3, -4.0, 2.0, 6, 8.0, m)

    # ---- head, pushed forward of the shoulders
    neck = chest.add(Part("neck", (0, -11.0, -4.0), (-TORSO_LEAN * 0.55, 0, 0)))
    neck.box("fur", -3.5, -3.0, -3.5, 7, 4, 5)
    head = neck.add(Part("head", (0, -2.6, -2.6), (-TORSO_LEAN * 0.45, 0, 0)))
    head.box("fur", -4.2, -8.2, -4.6, 8.4, 8.0, 8.2)                  # cranium
    head.box("skin", -3.4, -6.4, -5.2, 6.8, 5.6, 1.0)                 # face plate
    head.box("skin", -4.4, -7.4, -5.9, 8.8, 1.8, 2.4)                 # heavy brow
    head.box("skin", -2.6, -3.6, -8.0, 5.2, 3.4, 3.2)                 # muzzle
    head.box("skin_dark", -1.5, -3.6, -8.25, 3.0, 1.0, 0.4)          # nostrils
    head.box("eye", -2.9, -5.6, -5.3, 1.9, 1.1, 0.2)
    head.box("eye", 1.0, -5.6, -5.3, 1.9, 1.1, 0.2, True)
    A.eyelid(head, "skin", (-2.9, -5.6, -5.3, 1.9, 1.1, 0.2))
    A.eyelid(head, "skin", (1.0, -5.6, -5.3, 1.9, 1.1, 0.2))
    head.box("fur_light", -4.8, -9.0, -2.0, 9.6, 2.0, 6.5)            # crest
    for side, s in (("left", 1), ("right", -1)):
        m = side == "right"
        ck = head.add(Part(f"{side}_cheek_fur", (s * 4.0, -3.0, -3.0), (0, s * -0.35, s * -0.3)))
        ck.box("fur_light", -1.0 if s > 0 else -2.0, -2.5, -1.0, 3.0, 5.0, 4.0, m)
        ear = head.add(Part(f"{side}_ear", (s * 4.3, -5.4, -0.6), (0, s * 0.3, 0)))
        ear.box("skin", -0.5, -1.4, -1.2, 1.0, 2.6, 2.4, m)
    jaw = head.add(Part("jaw", (0, -0.6, -4.0), (0.05, 0, 0)))
    jaw.box("skin", -2.4, 0, -4.0, 4.8, 1.8, 4.2)
    jaw.box("fur_light", -3.2, 0.8, -2.6, 6.4, 2.2, 3.8)              # beard
    jaw.box("tooth", -2.0, -0.5, -3.8, 0.8, 0.6, 0.6)
    jaw.box("tooth", 1.2, -0.5, -3.8, 0.8, 0.6, 0.6, True)
    # the calcite circlet: a plain banded ring of stone round the brow
    circ = head.add(Part("circlet", (0, -8.0, -0.4), (0.08, 0, 0)))
    circ.box("calcite", -4.7, -0.7, -5.2, 9.4, 1.4, 1.2)
    circ.box("calcite", -4.7, -0.7, 3.9, 9.4, 1.4, 0.7)
    circ.box("calcite", -4.7, -0.7, -4.0, 0.7, 1.4, 7.9)
    circ.box("calcite", 4.0, -0.7, -4.0, 0.7, 1.4, 7.9, True)
    circ.box("rock_dark", -0.9, -1.5, -5.6, 1.8, 2.2, 0.8)             # a small dark stone set in front

    # ---- arms: long, hanging to the knees
    for side, s in (("left", 1), ("right", -1)):
        m = side == "right"
        arm = chest.add(Part(f"{side}_arm", (s * 8.0, -9.5, -0.5), (-TORSO_LEAN + 0.15, 0, s * -0.12)))
        arm.box("fur", -2.8 if s > 0 else -2.6, -1.5, -2.7, 5.4, 13, 5.4, m)
        arm.box("fur_streak", -3.1 if s > 0 else -2.9, 2.0, 1.2, 6.0, 8, 2.0, m)   # long hair at the back
        fore = arm.add(Part(f"{side}_forearm", (0 if s > 0 else 0.2, 11.0, 0), (-0.35, 0, 0)))
        fore.box("fur", -2.6 if s > 0 else -2.4, 0, -2.6, 5.2, 12, 5.2, m)
        fore.box("rock", -3.0 if s > 0 else -2.8, 2.0, -3.0, 6.0, 5.0, 6.0, m)       # stone bracer
        fore.box("rock_light", -3.2 if s > 0 else -3.0, 4.0, -3.2, 6.4, 1.2, 6.4, m)
        fore.add(Part(f"{side}_bracer_spur", (s * 2.6, 3.2, 1.2), (0.3, 0, s * 0.5))).box(
            "rock_dark", -0.8, -2.6, -0.8, 1.6, 2.6, 1.6, m)
        fore.box("fur_streak", -3.0 if s > 0 else -2.8, 7.5, 1.0, 6.0, 4.5, 2.4, m)
        hand = fore.add(Part(f"{side}_hand", (0 if s > 0 else 0.2, 12.0, 0), (0.2, 0, 0)))
        hand.box("skin", -2.4, 0, -2.6, 4.8, 3.6, 5.0, m)                # palm and knuckles
        for f, x in enumerate((-1.8, -0.6, 0.6, 1.8)):
            fg = hand.add(Part(f"{side}_finger_{f}", (x, 3.4, -1.4), (0.7, 0, 0)))
            fg.box("skin", -0.55, 0, -1.2, 1.1, 2.6, 2.4, m)
            fg.box("nail", -0.5, 2.5, -1.25, 1.0, 0.6, 1.0, m)
        th = hand.add(Part(f"{side}_thumb", (s * -2.0, 1.6, -2.0), (0.5, 0, s * 0.6)))
        th.box("skin", -0.6, 0, -0.6, 1.2, 2.8, 1.2, m)

    # ---- the staff, gripped in the right hand: three stone segments that telescope along the shaft
    hand = None
    for p in root.walk():
        if p.name == "right_hand":
            hand = p
    staff = hand.add(Part("staff", (0, 2.2, 0.0), (math.pi / 2 - 0.25, 0, 0)))
    def stone_segment(part, y0, length, r):
        bands = ("rock", "rock_light", "rock_dark", "rock", "rock_light")
        y = y0
        i = 0
        while y < y0 + length - 0.01:
            h = min(length - (y - y0), (2.6, 1.2, 1.8, 3.0, 1.0)[i % 5])
            part.box(bands[i % 5], -r, y, -r, 2 * r, h, 2 * r)
            y += h
            i += 1
    stone_segment(staff, -10.0, 20.0, 1.0)                              # the grip segment
    staff.box("vine", -1.15, -6.0, 0.6, 0.5, 2.4, 0.6)
    staff.box("vine", 0.65, -2.0, -1.2, 0.5, 2.4, 0.6)
    staff.box("vine", -1.15, 3.0, -0.9, 0.5, 2.4, 0.6)
    staff.box("vine", 0.65, 6.8, 0.4, 0.5, 2.0, 0.6)
    for end, sgn in (("staff_head", -1), ("staff_tail", 1)):
        seg = staff.add(Part(end, (0, sgn * 9.0, 0), (0, 0.4 if sgn < 0 else -0.4, 0)))
        # inner rod: hidden inside the grip at rest, it bridges the gap when the segment slides out
        seg.box("rock_dark", -0.6, 0.0 if sgn < 0 else -22.0, -0.6, 1.2, 22.0, 1.2)
        if sgn < 0:
            stone_segment(seg, -12.0, 12.0, 0.85)
            seg.box("rock_dark", -1.1, -13.0, -1.1, 2.2, 1.4, 2.2)
            seg.box("moss", -1.15, -9.0, -1.15, 2.3, 0.8, 2.3)
            seg.box("vine", 0.7, -7.0, -0.4, 0.45, 2.6, 0.8)
        else:
            stone_segment(seg, 0.0, 12.0, 0.85)
            seg.box("rock_dark", -1.1, 11.6, -1.1, 2.2, 1.4, 2.2)
            seg.box("moss", -1.15, 8.0, -1.15, 2.3, 0.8, 2.3)
            seg.box("vine", -1.15, 4.0, -0.4, 0.45, 2.6, 0.8)

    # ---- tail: long, held up and back in a lazy S; it lags behind turns (HouzhanModel)
    seg, d0 = hips, None
    widths = (2.8, 2.5, 2.2, 1.9, 1.6, 1.3)
    rest = (0.75, 0.15, 0.05, -0.15, -0.30, -0.35)
    pivot = (0, -1.5, 3.4)
    for k in range(TAIL_SEGMENTS):
        w = widths[k]
        t = seg.add(Part(f"tail{k + 1}", pivot, (rest[k], 0, 0)))
        t.box("fur" if k % 2 == 0 else "fur_streak", -w / 2, -w / 2, 0, w, w, 5.2)
        seg, pivot = t, (0, 0, 5.0)
    tuft = seg.add(Part("tail_tuft", (0, 0, 4.6), (0.15, 0, 0)))
    tuft.box("fur_light", -1.6, -1.6, 0, 3.2, 3.2, 4.0)
    tuft.box("fur_light", -1.0, -1.0, 4.0, 2.0, 2.0, 2.0)
    return root


# ------------------------------------------------------------------ texture

PAL = {
    "fur": ((172, 172, 164), (206, 206, 196), (118, 120, 114)),
    "fur_light": ((214, 212, 200), (236, 234, 222), (160, 158, 146)),
    "fur_dark": ((112, 114, 108), (140, 142, 134), (78, 80, 76)),
    "fur_streak": ((150, 162, 132), (184, 196, 160), (100, 116, 84)),
    "skin": ((70, 76, 86), (96, 102, 112), (44, 48, 56)),
    "skin_dark": ((30, 32, 38), (44, 46, 52), (18, 18, 22)),
    "rock": ((128, 126, 118), (156, 154, 144), (92, 90, 84)),
    "rock_light": ((214, 208, 192), (236, 230, 214), (170, 164, 148)),
    "rock_dark": ((70, 70, 76), (96, 96, 102), (44, 44, 50)),
    "calcite": ((226, 222, 208), (244, 242, 232), (184, 178, 160)),
    "moss": ((92, 132, 60), (126, 166, 82), (60, 92, 40)),
    "vine": ((70, 110, 50), (104, 148, 70), (44, 74, 30)),
    "nail": ((58, 54, 50), (86, 80, 72), (34, 32, 30)),
    "tooth": ((214, 206, 186), (236, 230, 212), (160, 152, 134)),
    "eye": ((236, 156, 40), (255, 208, 110), (30, 14, 4)),
}
MOSS = (112, 140, 84)


def paint(root: Part):
    rng = random.Random(11)
    img = np.zeros((TEX_H, TEX_W, 4), np.uint8)
    eyes = np.zeros((TEX_H, TEX_W, 4), np.uint8)
    streak_cols = {u: rng.random() for u in range(TEX_W)}

    def put(x, y, c):
        if 0 <= x < TEX_W and 0 <= y < TEX_H:
            img[y, x] = (*[int(max(0, min(255, v))) for v in c], 255)

    def jitter(c, amt=6):
        k = rng.uniform(-amt, amt)
        return tuple(v + k for v in c)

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
                        if b.mat.startswith("fur"):
                            # hair strands run down the side faces: columns of light and dark, darker
                            # at the roots (top) and tips catching light; moss-green streaks here and there
                            s = streak_cols[x]
                            c = lerp(base, hi, 0.45) if s > 0.72 else lerp(base, lo, 0.45) if s < 0.25 else base
                            if side:
                                # light catches the top of a face, the underside sits in shadow
                                c = lerp(c, hi, 0.25 * (1 - fy)) if fy < 0.5 else lerp(c, lo, 0.45 * (fy - 0.5))
                                if (y * 7 + x * 3) % 11 == 0:
                                    c = lerp(c, lo, 0.35)             # a parted lock
                            elif fname == "top":
                                c = lerp(c, hi, 0.2)
                            else:
                                c = lerp(c, lo, 0.3)
                            if b.mat == "fur_streak" or (b.mat == "fur" and s > 0.9 and side):
                                c = lerp(c, MOSS, 0.5 if b.mat == "fur_streak" else 0.3)
                            c = jitter(c, 4)
                        elif b.mat in ("rock", "rock_light", "rock_dark"):
                            # banded pillar stone: horizontal strata with a light top lip and pitting
                            band = (y - iv0) % 4
                            c = hi if band == 0 else lo if band == 3 else base
                            if rng.random() < 0.08:
                                c = lerp(c, lo, 0.6)
                            if b.mat == "rock" and (y - iv0) % 7 == 5:
                                c = lerp(c, PAL["rock_light"][0], 0.55)   # a calcite vein
                            c = jitter(c, 5)
                        elif b.mat in ("skin", "skin_dark"):
                            c = lerp(hi, lo, fy * 0.8) if side else base
                            if (x + 2 * y) % 7 == 0:
                                c = lerp(c, lo, 0.3)                    # leathery creases
                            c = jitter(c, 3)
                        elif b.mat == "calcite":
                            c = hi if fy < 0.34 else lerp(base, lo, fy)
                            if rng.random() < 0.06:
                                c = lerp(c, lo, 0.5)                   # fine cracks
                            c = jitter(c, 3)
                        elif b.mat in ("moss", "vine"):
                            c = hi if (x + y) % 3 == 0 else base if (x + y) % 3 == 1 else lo
                            c = jitter(c, 6)
                        elif b.mat == "eye":
                            mid = (iu0 + iu1 - 1) / 2
                            pupil = abs(x - mid) < 0.6
                            c = lo if pupil else hi if y == iv0 else base
                            eyes[y, x] = (*([60, 24, 6] if pupil else [255, 176, 64]), 255)
                        else:
                            c = jitter(lerp(hi, lo, fy * 0.7), 3)
                        put(x, y, c)
    return Image.fromarray(img, "RGBA"), Image.fromarray(eyes, "RGBA")


# ------------------------------------------------------------------ previews

def write_java(root):
    layer = java_layer(root, TEX_W, TEX_H)
    src = JAVA.read_text()
    a = src.index("// GENERATED-START")
    b = src.index("// GENERATED-END")
    src = src[:a] + "// GENERATED-START (tools/mobs/houzhan.py)\n" + layer + "\n        " + src[b:]
    JAVA.write_text(src)


def main():
    root = build()
    used = pack(root, TEX_W, TEX_H)
    print("uv rows used", used)
    tex, eyes = paint(root)
    tex.save(TEX)
    eyes.save(EYES)
    # Mist Doubles: his own skin washed out to pale valley mist and made see-through.
    a = np.asarray(tex).astype(np.float32)
    lum = a[..., :3].mean(axis=2, keepdims=True)
    mist = np.concatenate([lum * 0.35 + np.array([206, 220, 230]) * 0.65,
                           np.where(a[..., 3:] > 0, 120 + lum * 0.25, 0)], axis=2)
    Image.fromarray(np.clip(mist, 0, 255).astype(np.uint8), "RGBA").save(MIST)
    write_java(root)
    if "--preview" in sys.argv:
        out = Path(sys.argv[sys.argv.index("--preview") + 1])
        out.mkdir(parents=True, exist_ok=True)
        tr = world_transforms(root, {})
        for nm, loc in (("left_foot", (0, 2.2, -2)), ("left_hand", (0, 5.8, 0)), ("head", (0, -9, 0))):
            print(nm, "y =", round(point(tr, nm, loc)[1], 2))
        thrust = {"staff_head": {"pivot": (0, -21.0, 0)}, "staff_tail": {"pivot": (0, 15.0, 0)}}
        views = [("front", {}, (30, 10)), ("side", {}, (90, 4)), ("back", {}, (200, 14)),
                 ("thrust", thrust, (60, 12))]
        for name, pose, view in views:
            render(root, tex, pose, view=view, size=(900, 900), scale=11.0,
                   center=np.array([0, 2, 0], float)).save(out / f"houzhan_{name}.png")
        print("previews in", out)


if __name__ == "__main__":
    main()
