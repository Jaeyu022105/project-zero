"""Young Wyvern model, texture and previews (DESIGN-DOCUMENT §22f, §23e, §23f).

Run from the repo root:  python tools/mobs/wyvern.py [--preview DIR]

Writes:
  - the createBodyLayer() body into client/mob/YoungWyvernModel.java (between the GENERATED markers)
  - textures/entity/young_wyvern.png and young_wyvern_eyes.png (glow layer)
  - preview PNGs (ground stance and flight) when --preview is given

Our own creature (owner, 2026-12-07: more detail, darker skin). The wings are its arms: it walks on its
hind feet and on the thumb claws at the wrists of its folded wings. Charcoal scales with a faint
blue-green sheen, a bronze belly, oxblood wing membranes with ragged trailing edges, ivory claws and
swept-back horns, ember eyes, and a forked venom barb. Nothing is taken from another creature's design.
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

TEX_W, TEX_H = 256, 256
ROOT = Path(__file__).resolve().parents[2]
JAVA = ROOT / "src/main/java/com/projectzero/client/mob/YoungWyvernModel.java"
TEX = ROOT / "src/main/resources/assets/projectzero/textures/entity/young_wyvern.png"
EYES = ROOT / "src/main/resources/assets/projectzero/textures/entity/young_wyvern_eyes.png"


# ------------------------------------------------------------------ model

def build() -> Part:
    root = Part("root")
    body = root.add(Part("body", (0, 4.4, 2.0), (0.0, 0, 0)))
    body.box("hide", -6, -6, -12, 12, 11, 18)          # ribcage and back
    body.box("belly", -4.5, 4.0, -10.5, 9, 3, 14)     # keel plates
    body.box("hide", -7.5, -6.5, -12, 3, 7, 8)         # left wing root muscle
    body.box("hide", 4.5, -6.5, -12, 3, 7, 8, True)    # right wing root muscle
    for i, z in enumerate((-10.5, -6.5, -2.5, 1.5)):
        sp = body.add(Part(f"back_plate_{i}", (0, -6.0, z), (-0.55, 0, 0)))
        sp.box("plate", -0.5, -4.5 + i * 0.3, -1.5, 1, 4.5 - i * 0.3, 3)

    # hips sit low behind the ribcage
    hips = body.add(Part("hips", (0, 0.0, 6.0), (0.10, 0, 0)))
    hips.box("hide", -5, -5, 0, 10, 9, 8)
    hips.box("belly", -3.5, 3.5, 0.5, 7, 1.5, 7)
    hp = hips.add(Part("hip_plate", (0, -5.0, 3.5), (-0.6, 0, 0)))
    hp.box("plate", -0.5, -3.5, -1.2, 1, 3.5, 2.4)

    # neck (3 segments) and head
    n1 = body.add(Part("neck1", (0, -2.5, -11.0), (-0.55, 0, 0)))
    n1.box("hide", -4, -4, -7, 8, 8, 8)
    n1.box("belly", -2.8, 3.2, -6.5, 5.6, 1.4, 7)
    n1.add(Part("neck1_plate", (0, -4.0, -3.5), (-0.6, 0, 0))).box("plate", -0.45, -3.2, -1.1, 0.9, 3.2, 2.2)
    n2 = n1.add(Part("neck2", (0, 0, -6.5), (0.18, 0, 0)))
    n2.box("hide", -3.3, -3.3, -7, 6.6, 6.6, 7.5)
    n2.box("belly", -2.2, 2.6, -6.5, 4.4, 1.2, 6.5)
    n2.add(Part("neck2_plate", (0, -3.3, -3.5), (-0.6, 0, 0))).box("plate", -0.4, -2.8, -1.0, 0.8, 2.8, 2.0)
    n3 = n2.add(Part("neck3", (0, 0, -6.5), (0.30, 0, 0)))
    n3.box("hide", -2.8, -2.8, -6.5, 5.6, 5.6, 7)
    n3.box("belly", -1.8, 2.2, -6, 3.6, 1.0, 6)
    n3.add(Part("neck3_plate", (0, -2.8, -3.2), (-0.6, 0, 0))).box("plate", -0.35, -2.4, -0.9, 0.7, 2.4, 1.8)

    head = n3.add(Part("head", (0, 0.2, -5.8), (0.30, 0, 0)))
    head.box("hide", -3.5, -3.0, -6.5, 7, 5.5, 7.5)           # cranium
    head.box("hide", -3.9, -3.9, -6.6, 2.5, 1.6, 4.8)         # brow ridges
    head.box("hide", 1.4, -3.9, -6.6, 2.5, 1.6, 4.8, True)
    head.box("hide", -2.4, -2.3, -12.8, 4.8, 3.8, 7)          # snout
    head.box("hide", -1.9, -1.9, -15.6, 3.8, 3.0, 3.2)        # snout tip
    head.box("hide", -1.7, -2.6, -15.0, 1.1, 0.9, 1.8)        # nostril ridges
    head.box("hide", 0.6, -2.6, -15.0, 1.1, 0.9, 1.8, True)
    head.box("eye", -3.75, -2.4, -6.0, 0.4, 1.3, 2.2)         # eyes, set under the brow
    head.box("eye", 3.35, -2.4, -6.0, 0.4, 1.3, 2.2, True)
    A.eyelid(head, head.boxes[0].mat, (-3.75, -2.4, -6.0, 0.4, 1.3, 2.2))
    A.eyelid(head, head.boxes[0].mat, (3.35, -2.4, -6.0, 0.4, 1.3, 2.2))
    for k, z in enumerate((-15.0, -13.2, -11.4, -9.6, -7.8)):
        hgt = 1.5 if k in (0, 2) else 1.0
        head.box("tooth", -2.1, 1.1, z, 0.6, hgt, 0.6)
        head.box("tooth", 1.5, 1.1, z, 0.6, hgt, 0.6, True)
    # Lower jaw (owner 2026-12-19: "why do the dragons look like they have an underbite"). It used to reach
    # as far as the snout tip with a chin block hanging under it. Now it tapers and sits tucked behind and
    # inside the upper jaw, so the snout overhangs it like a reptile's and the bite closes flush.
    jaw = head.add(Part("jaw", (0, 1.6, -5.2), (0.0, 0, 0)))
    jaw.box("hide", -2.0, 0, -8.6, 4.0, 1.6, 9.1)
    jaw.box("hide", -1.5, 0.1, -9.7, 3.0, 1.2, 1.2)            # tapered tip, behind the snout tip
    jaw.box("belly", -1.5, 1.4, -8.4, 3.0, 0.5, 8.4)
    for z, x in ((-8.6, 1.1), (-6.4, 1.4), (-4.2, 1.4)):
        jaw.box("tooth", -x - 0.5, -0.8, z, 0.5, 0.8, 0.5)
        jaw.box("tooth", x, -0.8, z, 0.5, 0.8, 0.5, True)

    for side, s in (("left", 1), ("right", -1)):
        m = side == "right"
        h1 = head.add(Part(f"{side}_horn", (s * 2.6, -2.8, -1.2), (0.55, s * 0.30, s * -0.10)))
        h1.box("horn", -1.0, -1.0, 0, 2, 2, 6.5, m)
        h2 = h1.add(Part(f"{side}_horn2", (0, 0, 6.0), (0.30, s * 0.10, 0)))
        h2.box("horn", -0.7, -0.7, 0, 1.4, 1.4, 5.5, m)
        h3 = h2.add(Part(f"{side}_horn3", (0, 0, 5.0), (0.25, 0, 0)))
        h3.box("horntip", -0.4, -0.4, 0, 0.8, 0.8, 4.0, m)
        sh = head.add(Part(f"{side}_horn_small", (s * 1.6, -3.4, -3.6), (0.85, s * 0.15, 0)))
        sh.box("horn", -0.45, -0.45, 0, 0.9, 0.9, 3.2, m)
        for k in range(3):
            fr = head.add(Part(f"{side}_frill_{k}", (s * 3.3, -0.3 + k * 1.2, -0.4), (0.25 * k - 0.15, s * 0.65, 0)))
            fr.box("plate", -0.3, -0.5, 0, 0.6, 1.0, 3.8 - k * 0.8, m)

    def membrane(parent, side, s, tag, x0, span, y, z0, chord, nseg, chord_end=None):
        """Membrane in hinged panels so it can billow and flutter: `nseg` spanwise pieces, each with an
        inner panel (hinged on the bone, rotates about the span axis) and a trailing-edge panel hinged
        on the inner one. Names: {side}_{tag}_{i} and {side}_{tag}_{i}_edge."""
        m = side == "right"
        seg = span / nseg
        # Neighbouring panels overlap by 12% of a panel so no slit opens between them when they bend
        # by different amounts; every other panel sits a hair lower so the overlap never z-fights.
        lap = seg * 0.12
        for i in range(nseg):
            # Finger membranes deepen toward the tip so they reach the next finger: the fingers fan
            # apart, and a constant chord left open wedges (the "slits") between the tips.
            ch = chord if chord_end is None else chord + (chord_end - chord) * (i + 1) / nseg
            inner = ch * 0.6
            dy = 0.06 * (i % 2)
            piece = parent.add(Part(f"{side}_{tag}_{i}", (s * (x0 + i * seg), y + dy, z0), (0, 0, 0)))
            piece.box("membrane_in", -lap / 2 if s > 0 else -seg - lap / 2, 0, 0, seg + lap, 0.05, inner, m)
            edge = piece.add(Part(f"{side}_{tag}_{i}_edge", (0, 0.03, inner - 0.3), (0, 0, 0)))
            edge.box("membrane", -lap / 2 if s > 0 else -seg - lap / 2, 0, 0, seg + lap, 0.05, ch - inner + 0.3, m)

    # wings are arms: shoulder -> elbow -> wrist (thumb claw it walks on) -> four fingers with membranes
    for side, s in (("left", 1), ("right", -1)):
        m = side == "right"
        def X(x0, w):  # box x range for this side (left grows +x, right grows -x)
            return x0 if s > 0 else -x0 - w
        arm = body.add(Part(f"{side}_wing_arm", (s * 6.5, -4.5, -8.5), (0.0, s * -0.10, s * -0.30)))
        arm.box("hide", X(0, 13), -1.9, -1.9, 13, 3.8, 3.8, m)
        membrane(arm, side, s, "arm_mem", 0, 13, 0.4, 1.9, 15, 2)
        fore = arm.add(Part(f"{side}_wing_forearm", (s * 12.5, 0, 0), (0, s * 0.40, s * 0.05)))
        fore.box("hide", X(0, 17), -1.4, -1.4, 17, 2.8, 2.8, m)
        membrane(fore, side, s, "fore_mem", 0, 17, 0.3, 1.4, 15, 2)
        hand = fore.add(Part(f"{side}_wing_hand", (s * 16.8, 0, 0), (0, s * -0.25, 0)))
        hand.box("hide", X(-1.6, 3.2), -1.8, -1.8, 3.2, 3.6, 3.6, m)       # wrist knuckle
        thumb = hand.add(Part(f"{side}_thumb", (0, 0.6, -1.6), (0.35, 0, 0)))
        thumb.box("hide", -0.9, -0.9, -3.6, 1.8, 1.8, 3.8, m)
        thumb.box("claw", -0.6, -0.4, -6.0, 1.2, 1.4, 2.6, m)
        for k, (yr, ln, ch) in enumerate(((-0.10, 25, 9), (-0.55, 23, 10), (-1.00, 19, 10), (-1.45, 14, 9))):
            f = hand.add(Part(f"{side}_finger_{k}", (s * 1.2, 0, 0.3 * k), (0, s * yr, s * 0.03 * k)))
            th = 1.8 - k * 0.25
            f.box("bone_dark", X(0, ln), -th / 2, -th / 2, ln, th, th, m)
            # reach the next finger (fanned about 0.45 rad further back) at this finger's tip
            reach_next = ln * math.sin(0.45) + 2.0 if k < 3 else ch
            membrane(f, side, s, f"mem_{k}", 0, ln - 1, 0.2, th / 2, ch, 3, max(ch, reach_next))
            f.box("claw", X(ln - 0.2, 1.6), -0.4, -0.4, 1.6, 0.8, 0.8, m)

    # digitigrade hind legs
    for side, s in (("left", 1), ("right", -1)):
        m = side == "right"
        thigh = hips.add(Part(f"{side}_thigh", (s * 4.6, 0.5, 3.5), (-0.55, 0, 0)))
        thigh.box("hide", -2.6, -2.5, -3.6, 5.2, 9.5, 7.2, m)
        shin = thigh.add(Part(f"{side}_shin", (0, 7.6, 0.6), (1.15, 0, 0)))
        shin.box("hide", -1.7, -0.5, -1.9, 3.4, 8.0, 3.8, m)
        shin.add(Part(f"{side}_shin_spur", (0, 2.0, 1.6), (0.9, 0, 0))).box("plate", -0.3, -0.3, 0, 0.6, 0.8, 2.5, m)
        meta = shin.add(Part(f"{side}_ankle", (0, 7.4, 0), (-1.05, 0, 0)))
        meta.box("hide", -1.4, -0.4, -1.5, 2.8, 5.4, 3.0, m)
        foot = meta.add(Part(f"{side}_foot", (0, 5.0, 0), (0.45, 0, 0)))
        foot.box("hide", -1.9, -0.6, -2.2, 3.8, 1.8, 3.2, m)
        for k, (dx, yr, ln) in enumerate(((0, 0, 4.6), (-1.3, 0.38, 3.8), (1.3, -0.38, 3.8))):
            t = foot.add(Part(f"{side}_toe_{k}", (dx, 0.4, -2.0), (0, yr, 0)))
            t.box("hide", -0.65, -0.6, -ln, 1.3, 1.3, ln, m)
            t.box("claw", -0.45, -0.3, -ln - 2.2, 0.9, 1.2, 2.4, m)
        dc = foot.add(Part(f"{side}_dewclaw", (0, 0.2, 0.8), (-0.3, 0, 0)))
        dc.box("claw", -0.4, -0.4, 0, 0.8, 1.0, 2.2, m)

    # tail: six segments and a forked venom barb
    seg = hips
    dims = [(7.6, 6.8, 9), (6.4, 5.8, 9), (5.2, 4.8, 9), (4.0, 3.8, 9), (3.0, 2.8, 8.5), (2.0, 1.9, 8)]
    z = 7.5
    for k, (w, h, d) in enumerate(dims):
        t = seg.add(Part(f"tail{k + 1}", (0, -1.0 if k == 0 else 0, z), (-0.22 if k == 0 else -0.02 + 0.03 * k, 0, 0)))
        t.box("hide", -w / 2, -h / 2, 0, w, h, d)
        t.box("belly", -w / 2 + 0.6, h / 2 - 0.4, 0.5, w - 1.2, 0.6, d - 1)
        if k < 5:
            pl = t.add(Part(f"tail{k + 1}_plate", (0, -h / 2, d / 2), (-0.7, 0, 0)))
            pl.box("plate", -0.35, -max(1.2, 3.0 - k * 0.45), -1.0, 0.7, max(1.2, 3.0 - k * 0.45), 2.0)
        seg, z = t, d - 0.3
    barb = seg.add(Part("tail_barb", (0, 0, 7.6), (0, 0, 0)))
    barb.box("barb", -0.8, -0.8, 0, 1.6, 1.6, 4.5)
    barb.box("barb", -0.4, -0.4, 4.5, 0.8, 0.8, 3.0)
    for side, s in (("left", 1), ("right", -1)):
        bl = barb.add(Part(f"{side}_barb_blade", (s * 0.6, 0, 1.0), (0, s * -0.55, 0)))
        bl.box("barb", -0.2 if s > 0 else -4.6, -0.3, 0, 4.8, 0.6, 5.5, side == "right")

    # ---- riding saddle (shown only when saddled; back plates 1 and 2 hide under it). The rider's seat
    # height in YoungWyvernEntity.SEAT_* follows the top of this seat.
    saddle = body.add(Part("saddle", (0, -6.0, -5.0), (0, 0, 0)))
    saddle.box("leather", -4.2, -1.6, -4.2, 8.4, 1.6, 8.6)        # seat
    saddle.box("leather_dark", -3.6, -3.2, 3.0, 7.2, 1.8, 1.6)    # cantle (back rest)
    saddle.box("leather_dark", -1.4, -3.4, -4.4, 2.8, 2.0, 1.4)   # pommel
    saddle.box("metal", -0.6, -4.2, -4.2, 1.2, 0.9, 1.0)          # pommel cap
    saddle.box("leather_dark", -5.0, -0.6, -3.6, 10.0, 0.6, 7.4)  # saddle cloth under the seat
    for side, s in (("left", 1), ("right", -1)):
        m = side == "right"
        flap = saddle.add(Part(f"{side}_saddle_flap", (s * 6.1, 0.0, 0.0), (0, 0, s * -0.06)))
        flap.box("leather", -0.3, 0, -0.6, 0.6, 6.0, 6.2, m)
        flap.box("leather_dark", -0.4, 6.0, 1.4, 0.8, 7.0, 2.0, m)  # girth strap down the flank
        stir = flap.add(Part(f"{side}_stirrup", (s * 0.5, 5.6, 4.4), (0, 0, s * 0.10)))
        stir.box("leather_dark", -0.25, 0, -0.3, 0.5, 3.0, 0.6, m)
        stir.box("metal", -0.4, 3.0, -1.0, 0.8, 0.6, 2.0, m)
    saddle.box("leather_dark", -5.0, 13.0, 1.4, 10.0, 0.6, 2.0)  # girth under the keel
    saddle.box("metal", -0.8, 12.8, 1.2, 1.6, 1.0, 2.4)          # girth buckle

    # ---- adult-only detail (YoungWyvernModel shows parts named adult_* only on adults)
    head = body.children[[c.name for c in body.children].index("neck1")]
    for nm in ("neck2", "neck3", "head"):
        head = head.children[[c.name for c in head.children].index(nm)]
    nose = head.add(Part("adult_nose_horn", (0, -2.3, -13.6), (-0.45, 0, 0)))
    nose.box("horn", -0.6, -2.6, -0.6, 1.2, 2.6, 1.2)
    nose.box("horntip", -0.35, -3.8, -0.35, 0.7, 1.2, 0.7)
    for side, s in (("left", 1), ("right", -1)):
        m = side == "right"
        ck = head.add(Part(f"adult_{side}_cheek_spikes", (s * 3.3, 0.6, -3.2), (0.25, s * 0.95, 0)))
        ck.box("horn", -0.4, -0.4, 0, 0.8, 0.8, 3.6, m)
        ck.box("horn", -0.3, 0.6, 0.4, 0.6, 0.6, 2.6, m)
        crown = head.add(Part(f"adult_{side}_crown_horn", (s * 1.2, -3.6, -0.6), (0.95, s * 0.12, 0)))
        crown.box("horn", -0.5, -0.5, 0, 1.0, 1.0, 4.2, m)
        crown.box("horntip", -0.3, -0.3, 4.2, 0.6, 0.6, 2.0, m)
        sh = body.add(Part(f"adult_{side}_shoulder_spikes", (s * 4.6, -6.4, -10.0), (-0.45, 0, s * 0.45)))
        sh.box("plate", -0.4, -3.4, -1.0, 0.8, 3.4, 2.0, m)
        sh.box("plate", -0.3, -2.4, 1.6, 0.6, 2.4, 1.6, m)
        hp = hips.add(Part(f"adult_{side}_hip_spike", (s * 4.2, -4.6, 3.0), (-0.6, 0, s * 0.55)))
        hp.box("plate", -0.35, -2.8, -0.9, 0.7, 2.8, 1.8, m)
    seg = hips
    for k in range(4):
        seg = seg.children[[c.name for c in seg.children].index(f"tail{k + 1}")]
        w = dims[k][0]
        for side, s in (("left", 1), ("right", -1)):
            m = side == "right"
            bl = seg.add(Part(f"adult_{side}_tail_blade_{k}", (s * (w / 2 - 0.2), -0.6, dims[k][2] * 0.55),
                              (-0.2, s * 0.85, 0)))
            bl.box("plate", -0.25, -0.5, 0, 0.5, 1.0, max(1.4, 3.2 - k * 0.5), m)
    return root


# ------------------------------------------------------------------ texture

PAL = {
    "hide": ((34, 38, 42), (52, 60, 63), (19, 21, 24)),
    "belly": ((92, 70, 50), (116, 90, 62), (66, 49, 35)),
    "plate": ((74, 28, 30), (104, 44, 42), (36, 13, 15)),
    "membrane": ((62, 22, 26), (90, 36, 38), (38, 12, 15)),
    "membrane_in": ((70, 25, 29), (96, 40, 42), (52, 18, 22)),
    "horn": ((128, 116, 96), (160, 148, 124), (74, 66, 54)),
    "horntip": ((70, 62, 52), (98, 88, 72), (34, 30, 26)),
    "claw": ((150, 140, 118), (186, 176, 150), (60, 54, 46)),
    "bone_dark": ((40, 34, 36), (64, 52, 52), (22, 18, 20)),
    "tooth": ((204, 194, 168), (228, 220, 196), (150, 140, 118)),
    "barb": ((58, 20, 24), (120, 40, 36), (26, 8, 10)),
    "eye": ((255, 168, 40), (255, 214, 120), (20, 6, 4)),
    "leather": ((92, 54, 32), (122, 76, 44), (58, 32, 18)),
    "leather_dark": ((56, 32, 20), (80, 48, 30), (32, 18, 10)),
    "metal": ((150, 128, 84), (196, 176, 120), (84, 70, 44)),
}


def paint(root: Part):
    rng = random.Random(7)
    img = np.zeros((TEX_H, TEX_W, 4), np.uint8)
    eyes = np.zeros((TEX_H, TEX_W, 4), np.uint8)

    def put(x, y, c, a=255):
        if 0 <= x < TEX_W and 0 <= y < TEX_H:
            img[y, x] = (*[int(max(0, min(255, v))) for v in c], a)

    def jitter(c, amt=6):
        k = rng.uniform(-amt, amt)
        return tuple(v + k for v in c)

    def lerp(a, b, t):
        return tuple(a[i] + (b[i] - a[i]) * t for i in range(3))

    for part in root.walk():
        for b in part.boxes:
            base, hi, lo = PAL[b.mat]
            for fname, (u0, v0, u1, v1) in face_regions(b).items():
                iu0, iv0 = int(math.floor(u0)), int(math.floor(v0))
                iu1, iv1 = max(iu0 + 1, int(math.ceil(u1))), max(iv0 + 1, int(math.ceil(v1)))
                fw, fh = iu1 - iu0, iv1 - iv0
                for y in range(iv0, iv1):
                    for x in range(iu0, iu1):
                        fx, fy = (x - iu0) / max(1, fw - 1), (y - iv0) / max(1, fh - 1)
                        c = base
                        if b.mat == "hide":
                            # staggered rounded scales: light top-left rim, dark bottom edge
                            row = y // 2
                            sx = (x + (row % 2) * 2) % 4
                            sy = y % 2
                            c = hi if (sy == 0 and sx in (1, 2)) else lo if (sx == 0 or sy == 1 and sx == 3) else base
                            c = jitter(c, 4)
                            if fname == "bottom":
                                c = jitter(PAL["belly"][0] if (y % 2) else PAL["belly"][2], 4)
                            elif fname in ("west", "east", "north", "south") and fh >= 4 and fy > 0.72:
                                c = lerp(c, PAL["belly"][0], (fy - 0.72) / 0.28 * 0.8)
                            elif fname == "top":
                                c = lerp(c, lo, 0.25)
                        elif b.mat == "belly":
                            c = hi if y % 3 == 0 else lo if y % 3 == 2 else base
                            c = jitter(c, 5)
                        elif b.mat == "membrane_in":
                            if fname not in ("top", "bottom"):
                                continue
                            # inner panel: veins along the bone, a little lighter near the bone (v1 = minZ)
                            c = lerp(hi, base, 0.5) if (y - iv0) % 4 == 0 else lerp(lo, base, fy)
                            if (x - iu0) % 7 == 3:
                                c = lerp(c, hi, 0.5)      # cross veins
                            c = jitter(c, 3)
                        elif b.mat == "membrane":
                            if fname not in ("top", "bottom"):
                                continue          # the membrane's thin edges stay invisible
                            # veins run along the bone (u), membrane darkens toward the trailing edge
                            c = lerp(hi, lo, fy) if (y - iv0) % 4 == 0 else lerp(base, lo, fy * 0.8)
                            c = jitter(c, 3)
                            if fname in ("top", "bottom"):
                                # trailing edge sits at v0 (maxZ): scallop it between the bones
                                edge = 1.0 + 1.6 * abs(math.sin(math.pi * (x - iu0) / max(4, fw / 2.5)))
                                edge += rng.uniform(0, 0.9)
                                if (y - iv0) < edge:
                                    continue
                                if (y - iv0) < edge + 1:
                                    c = lerp(c, lo, 0.6)
                                if rng.random() < 0.012:
                                    continue          # a few small tears
                        elif b.mat in ("horn", "horntip", "claw"):
                            c = lerp(hi, lo, fy if fname in ("west", "east", "north", "south") else 0.4)
                            if b.mat == "horn" and (x - iu0) % 3 == 0:
                                c = lerp(c, lo, 0.35)  # growth rings
                            c = jitter(c, 4)
                        elif b.mat in ("leather", "leather_dark"):
                            # stitched leather: a stitch line one pixel in from each edge
                            edge = x in (iu0 + 1, iu1 - 2) or y in (iv0 + 1, iv1 - 2)
                            c = lerp(hi, lo, fy * 0.8)
                            if edge and fw > 3 and fh > 3 and (x + y) % 2 == 0:
                                c = lerp(c, (196, 170, 120), 0.6)
                            c = jitter(c, 4)
                        elif b.mat == "metal":
                            c = hi if (fy < 0.3) else lerp(base, lo, fy)
                            c = jitter(c, 3)
                        elif b.mat == "plate":
                            c = lerp(hi, lo, fy)
                            c = jitter(c, 5)
                        elif b.mat == "barb":
                            c = hi if (x + y) % 5 == 0 else lerp(base, lo, fy)
                        elif b.mat == "eye":
                            mid = (iu0 + iu1 - 1) / 2
                            pupil = abs(x - mid) < 0.6
                            c = lo if pupil else (hi if y == iv0 else base)
                            eyes[y, x] = (*([60, 20, 6] if pupil else [255, 170, 60]), 255)
                        else:
                            c = jitter(lerp(hi, lo, fy * 0.7), 4)
                        put(x, y, c)
    # Membranes are 0.05 px thick, so their side faces sample the one texture row where the top and
    # bottom faces end (the box depth is fractional). Clear that row, or the sides show up in game as
    # dotted lines around the ragged trailing edge and along the panel seams.
    for part in root.walk():
        for b in part.boxes:
            if b.mat in ("membrane", "membrane_in") and abs(b.d - round(b.d)) > 1e-6:
                row = int(math.floor(b.v + b.d))
                u1 = int(math.ceil(b.u + 2 * b.d + 2 * b.w)) + 1
                if 0 <= row < TEX_H:
                    img[row, max(0, int(b.u)):min(TEX_W, u1)] = 0
    return Image.fromarray(img, "RGBA"), Image.fromarray(eyes, "RGBA")


# ------------------------------------------------------------------ poses (mirrored in YoungWyvernModel.setupAnim)

# Folded stance for the left wing (x, y, z added to the open pose); the right side flips y and z.
# Fitted so the thumb claws touch the ground in front of the shoulders, the elbows sit up behind them,
# and the folded fingers lie back along the flanks (see the git history of this file for the fit).
FOLD = {
    "wing_arm": (0.188, -2.253, -1.829),
    "wing_forearm": (0.301, -2.357, 0.659),
    "wing_hand": (1.136, 0.354, -2.78),
    "thumb": (-0.457, 0.716, 0.0),
}
FOLD_FINGERS = (-0.491, 0.0, 0.0, 0.437)


def folded(s=1.0):
    """Ground stance: wings folded into front legs that walk on the thumb claws (YoungWyvernModel.FOLD_*)."""
    p = {}
    for side, k in (("left", 1), ("right", -1)):
        for name, (x, y, z) in FOLD.items():
            p[f"{side}_{name}"] = (x * s, k * y * s, k * z * s)
        for f in range(4):
            p[f"{side}_finger_{f}"] = (0.0, k * FOLD_FINGERS[f] * s, 0.0)
    return p


def main():
    root = build()
    used = pack(root, TEX_W, TEX_H)
    print("uv rows used", used)
    tex, eyes = paint(root)
    TEX.parent.mkdir(parents=True, exist_ok=True)
    tex.save(TEX)
    eyes.save(EYES)
    layer = java_layer(root, TEX_W, TEX_H)
    src = JAVA.read_text()
    a = src.index("// GENERATED-START")
    b = src.index("// GENERATED-END")
    line_start = src.rfind("\n", 0, a) + 1
    src = src[:a] + "// GENERATED-START (tools/mobs/wyvern.py)\n" + layer + "\n        " + src[b:]
    def arr(v):
        return "{" + ", ".join(f"{x}F" for x in v) + "}"
    import re
    for key, name in (("wing_arm", "FOLD_ARM"), ("wing_forearm", "FOLD_FOREARM"), ("wing_hand", "FOLD_HAND"),
                      ("thumb", "FOLD_THUMB")):
        src = re.sub(rf"static final float\[\] {name} = \{{[^}}]*\}};", f"static final float[] {name} = {arr(FOLD[key])};", src)
    src = re.sub(r"static final float\[\] FOLD_FINGERS = \{[^}]*\};", f"static final float[] FOLD_FINGERS = {arr(FOLD_FINGERS)};", src)
    paths = []
    def rec(part, trail):
        for c in part.children:
            t = trail + [c.name]
            if c.name.startswith("adult_"):
                paths.append(t)
            else:
                rec(c, t)
    rec(root, [])
    jp = ", ".join("{" + ", ".join(f'"{n}"' for n in t) + "}" for t in paths)
    src = re.sub(r"static final String\[\]\[\] ADULT_PARTS = \{.*?\};", f"static final String[][] ADULT_PARTS = {{{jp}}};", src, flags=re.S)
    JAVA.write_text(src)
    if "--preview" in sys.argv:
        out = Path(sys.argv[sys.argv.index("--preview") + 1])
        out.mkdir(parents=True, exist_ok=True)
        tr = world_transforms(root, folded())
        for nm in ("left_thumb", "left_toe_0"):
            local = (0, 1.0, -6.0) if "thumb" in nm else (0, 0.7, -6.8)
            print(nm, "ground contact y =", round(point(tr, nm, local)[1], 2))
        views = [("ground_front", folded(), (35, 18)), ("ground_side", folded(), (90, 6)),
                 ("ground_top", folded(), (20, 60)), ("flight", {"body": (0, 0, 0)}, (30, 35)),
                 ("flight_front", {"body": (0, 0, 0)}, (0, 10))]
        for name, pose, view in views:
            render(root, tex, pose, view=view, size=(1000, 760), scale=6.0,
                   ground=not name.startswith("flight")).save(out / f"wyvern_{name}.png")
        print("previews in", out)


if __name__ == "__main__":
    main()
