"""Core slimes: jelly, decoration and core for the five kinds (DESIGN-DOCUMENT §22f, §23e).

Run from the repo root:  python tools/mobs/slimes.py [--preview DIR]

Writes one createXxxLayer() body per kind into client/mob/CoreSlimeModel.java (between the
GENERATED-START/END markers named after the kind) and textures/entity/<kind>.png.

Every slime is built one block wide; the renderer scales it to its split tier (1.40 / 0.95 / 0.55 blocks),
which is right for a blob. Each layer has three parts the renderer draws differently:
  jelly  the rounded see-through body (a stepped dome with a bulging skirt), drawn translucent
  deco   what is caught in or grows on the jelly, drawn solid
  core   the moving heart that Blunt hits must strike, drawn full-bright at the entity's core offset

  mana_slime    deep-blue jelly, violet crystal shards growing out of it, a faceted cyan crystal core
  brine_slime   cloudy white brine with salt crusts on the top and round the base, a salt-cube core
  sulfur_slime  amber jelly with a sulfur crust, a little smoking vent and rising bubbles, a molten core
  bog_slime     murky olive jelly with a lily pad, reeds and duckweed on top and an old bone inside
  rime_slime    pale ice-blue jelly with icicle spikes on its crown and a frost rim, a white ice-star core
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
from anatomy import kid, sb  # noqa: E402
from mobmodel import Part, pack, face_regions, java_layer, render  # noqa: E402

ROOT = Path(__file__).resolve().parents[2]
JAVA = ROOT / "src/main/java/com/projectzero/client/mob/CoreSlimeModel.java"
TEXDIR = ROOT / "src/main/resources/assets/projectzero/textures/entity"
TEX_W, TEX_H = 256, 128

# kind -> jelly (base, highlight, shadow), jelly alpha, core colours
KINDS = {
    "mana_slime": dict(jelly=((52, 110, 210), (120, 180, 250), (24, 54, 130)), alpha=150,
                       core=((120, 230, 255), (220, 250, 255), (40, 130, 200))),
    "brine_slime": dict(jelly=((200, 214, 220), (240, 248, 250), (140, 160, 170)), alpha=140,
                        core=((250, 250, 244), (255, 255, 255), (200, 200, 190))),
    "sulfur_slime": dict(jelly=((214, 170, 50), (250, 214, 110), (140, 100, 20)), alpha=165,
                         core=((255, 110, 30), (255, 210, 90), (190, 40, 10))),
    "bog_slime": dict(jelly=((78, 104, 52), (122, 150, 80), (40, 58, 28)), alpha=205,
                      core=((160, 200, 90), (220, 250, 150), (80, 120, 40))),
    "rime_slime": dict(jelly=((126, 196, 226), (210, 240, 252), (70, 130, 170)), alpha=150,
                       core=((236, 250, 255), (255, 255, 255), (170, 220, 240))),
}
DECO_PAL = {
    "crystal": ((150, 110, 230), (210, 180, 255), (90, 60, 160)),
    "salt": ((236, 234, 226), (252, 252, 248), (190, 186, 174)),
    "sulfur": ((236, 206, 60), (255, 240, 130), (170, 130, 20)),
    "vent": ((96, 80, 50), (130, 110, 70), (60, 48, 28)),
    "bubble": ((255, 200, 90), (255, 240, 180), (220, 140, 40)),
    "pad": ((70, 130, 60), (110, 170, 80), (40, 86, 36)),
    "reed": ((140, 150, 70), (180, 190, 100), (90, 100, 40)),
    "cattail": ((110, 70, 40), (140, 96, 60), (70, 44, 24)),
    "bone": ((214, 204, 176), (236, 230, 206), (160, 150, 120)),
    "ice": ((178, 222, 244), (226, 246, 255), (118, 178, 216)),
    "ice_tip": ((232, 248, 255), (255, 255, 255), (186, 224, 244)),
    "crystal_tip": ((206, 176, 255), (240, 226, 255), (150, 110, 230)),
    "salt_dark": ((206, 200, 184), (232, 228, 214), (156, 150, 134)),
    "sulfur_dark": ((206, 160, 36), (238, 200, 80), (136, 96, 14)),
    "pad_dark": ((50, 100, 46), (80, 136, 62), (28, 64, 28)),
    "petal": ((238, 214, 226), (255, 246, 250), (206, 150, 180)),
}


# Stacked rings from the ground up: (bottom, top, half width). Together they make a round, sagging drop.
RINGS = ((0.0, 1.6, 8.6), (1.6, 4.0, 8.4), (4.0, 7.0, 8.0), (7.0, 9.6, 7.3), (9.6, 11.8, 6.4), (11.8, 13.6, 5.2), (13.6, 15.0, 3.9),
         (15.0, 16.0, 2.4))


def surface(x: float, z: float) -> float:
    """Height (model y, negative is up) of the jelly's outside above the point x, z."""
    r = max(math.hypot(x, z), 0.01)
    top = 0.0
    for _, t, w in RINGS:
        if r <= w:
            top = t
    return -top


def jelly(root: Part):
    # Slabs that touch but never overlap. The jelly is drawn see-through with no face culling, so overlapping
    # boxes showed every inner wall and read as a stack of glass panes (owner 2026-12-12: "slimes have no
    # texture"); paint() also clears every face that lies against another slab. Each ring is eight-cornered twice
    # over (five strips from back to front), and everything is mirrored front to back and side to side, which
    # paint() relies on.
    j = root.add(Part("jelly", (0, 24, 0), (0, 0, 0)))
    for y0, y1, r in RINGS:
        w1, w2, w3 = r, r * 0.86, r * 0.56                                # half widths of the strips
        z1, z2, z3 = r * 0.5, r * 0.8, r                                  # where each strip ends
        h = y1 - y0
        j.box("jelly", -w1, -y1, -z1, 2 * w1, h, 2 * z1)
        for z, d, w in ((-z2, z2 - z1, w2), (z1, z2 - z1, w2), (-z3, z3 - z2, w3), (z2, z3 - z2, w3)):
            j.box("jelly", -w, -y1, z, 2 * w, h, d)
    r = RINGS[0][2]
    for a, w, d in ((r, 1.4, 2.6), (r + 1.4, 0.9, 1.4)):                   # tongues of jelly creeping out over the floor
        for sg in (1, -1):
            j.box("jelly", a if sg > 0 else -a - w, -0.9, -d, w, 0.9, 2 * d)
            j.box("jelly", -d, -0.9, a if sg > 0 else -a - w, 2 * d, 0.9, w)
    return j


def core(root: Part, kind: str):
    c = root.add(Part("core", (0, 0, 0), (0, 0, 0)))
    if kind == "mana_slime":                                               # a cut crystal with splinters round its waist
        c.box("core", -1.3, -3.2, -1.3, 2.6, 6.4, 2.6)
        c.box("core", -0.7, -4.0, -0.7, 1.4, 8.0, 1.4)
        kid(c, rot=(0, 0.785, 0)).box("core", -1.7, -2.2, -1.7, 3.4, 4.4, 3.4)
        for i in range(6):
            a = i * math.pi / 3
            kid(c, (math.sin(a) * 1.9, 0.4 * (-1) ** i, math.cos(a) * 1.9), (0.5 * (-1) ** i, a, 0)).box("core", -0.4, -1.5, -0.3, 0.8, 3.0, 0.8)
    elif kind == "brine_slime":                                            # salt cubes grown through each other
        c.box("core", -1.9, -1.9, -1.9, 3.8, 3.8, 3.8)
        for i, (x, y, z, r) in enumerate(((1.5, -1.6, 1.0, 1.1), (-1.6, 1.2, -1.2, 1.2), (-1.3, -1.7, 1.4, 0.8), (1.4, 1.3, -1.6, 0.9),
                                          (1.9, 0.4, -0.3, 0.8), (0.2, -2.0, -1.2, 0.9))):
            kid(c, (x, y, z), (0.35 * i, 0.5 * i, 0.2 * i)).box("core", -r, -r, -r, 2 * r, 2 * r, 2 * r)
    elif kind == "sulfur_slime":                                           # a bead of melt with blisters
        for w, h, d in ((2.2, 1.5, 1.5), (1.5, 2.2, 1.5), (1.5, 1.5, 2.2), (1.9, 1.9, 1.1), (1.1, 1.9, 1.9), (1.9, 1.1, 1.9)):
            c.box("core", -w, -h, -d, 2 * w, 2 * h, 2 * d)
        for i in range(7):
            a = i * 0.9
            y = 1.9 * math.cos(i * 1.7)
            r = math.sqrt(max(0.4, 4.4 - y * y))
            kid(c, (math.sin(a) * r, y, math.cos(a) * r), (0, a, 0)).box("core", -0.6, -0.6, -0.6, 1.2, 1.2, 1.2)
    elif kind == "bog_slime":                                              # a rooted seed: husk plates over a bright kernel
        c.box("core", -1.7, -2.0, -1.7, 3.4, 4.0, 3.4)
        c.box("core", -1.1, -2.8, -1.1, 2.2, 5.6, 2.2)
        for i in range(6):
            a = i * math.pi / 3
            kid(c, (math.sin(a) * 1.7, -0.4, math.cos(a) * 1.7), (0.22, a, 0)).box("core", -0.7, -1.7, -0.3, 1.4, 3.2, 0.8)
            kid(c, (math.sin(a) * 0.9, 2.2, math.cos(a) * 0.9), (0.45, a, 0)).box("core", -0.25, 0, -0.25, 0.5, 1.9, 0.5)
    else:                                                                  # rime: a six-armed snow crystal with barbs
        c.box("core", -1.1, -1.1, -1.1, 2.2, 2.2, 2.2)
        c.box("core", -0.6, -0.6, -2.6, 1.2, 1.2, 5.2)
        for k in range(6):
            arm = kid(c, rot=(0, 0, 1.047 * k))
            arm.box("core", -0.5, -3.5, -0.5, 1.0, 3.5, 1.0)
            for s in (1, -1):
                kid(arm, (0, -1.9, 0), (0, 0, s * 0.95)).box("core", -0.3, -1.5, -0.35, 0.6, 1.5, 0.7)
    return c


def cluster(d: Part, mat, x, z, n, h, seed, spread=0.55, w=1.9, sink=1.2):
    """Crystals fanning out of one root in the jelly's surface, the tallest in the middle."""
    rng = random.Random(seed)
    y = surface(x, z) + sink
    out = math.atan2(x, -z) if x or z else 0.0
    lean = min(1.0, math.hypot(x, z) / 9.0)
    base = kid(d, (x, y, z), (0, -out, 0))
    base = kid(base, rot=(lean * 0.9, 0, 0))
    A.shard(base, mat, (0, 0, 0), (0, 0.4, 0), w, h + sink, mat + "_tip")
    for i in range(n - 1):
        a = i * 2 * math.pi / max(1, n - 1) + rng.uniform(-0.3, 0.3)
        k = rng.uniform(0.45, 0.75)
        A.shard(base, mat, (math.sin(a) * w * 0.55, 0, math.cos(a) * w * 0.55), (-math.cos(a) * spread, a * 0.3, math.sin(a) * spread),
                w * rng.uniform(0.55, 0.8), h * k + sink, mat + "_tip")


def crust(d: Part, mats, pts, seed, size=(1.6, 3.4), t=0.9):
    """Flakes lying on the jelly like scabs, each a little tilted, in two layers."""
    rng = random.Random(seed)
    for x, z in pts:
        a, b = rng.uniform(*size), rng.uniform(*size)
        y = surface(x, z)
        q = kid(d, (x, y - 0.1, z), (z * 0.025 + rng.uniform(-0.08, 0.08), rng.uniform(-0.6, 0.6), -x * 0.025))
        q.box(mats[rng.randrange(len(mats))], -a / 2, -t * 0.6, -b / 2, a, t, b)
        q.box(mats[rng.randrange(len(mats))], -a * 0.3, -t * 1.05, -b * 0.28, a * 0.6, t * 0.6, b * 0.6)


def ringed(n, r, seed, jitter=0.6):
    rng = random.Random(seed)
    return [(math.sin(a) * (r + rng.uniform(-jitter, jitter)), math.cos(a) * (r + rng.uniform(-jitter, jitter)))
            for a in (i * 2 * math.pi / n + rng.uniform(-0.2, 0.2) for i in range(n))]


def deco(root: Part, kind: str):
    d = root.add(Part("deco", (0, 24, 0), (0, 0, 0)))
    if kind == "mana_slime":
        cluster(d, "crystal", 1.0, 0.6, 6, 6.0, 1, w=2.1)
        cluster(d, "crystal", -4.8, 1.8, 5, 4.4, 2)
        cluster(d, "crystal", 5.2, 3.6, 4, 3.4, 3, w=1.6)
        cluster(d, "crystal", -2.6, -5.4, 4, 3.2, 4, w=1.5)
        cluster(d, "crystal", 6.4, -3.4, 3, 2.6, 5, w=1.4)
        cluster(d, "crystal", -1.2, 6.6, 4, 3.0, 6, w=1.5)
        rng = random.Random(11)
        for i in range(12):                                                # splinters adrift inside
            a, r, y = i * 2.4, rng.uniform(3.0, 6.2), -rng.uniform(2.0, 9.0)
            A.shard(d, "crystal", (math.sin(a) * r, y, math.cos(a) * r), (rng.uniform(-1.5, 1.5), a, rng.uniform(-1.5, 1.5)), 0.9, 2.2, "crystal_tip")
    elif kind == "brine_slime":
        crust(d, ("salt", "salt_dark"), ringed(9, 3.0, 1) + ringed(11, 5.2, 2) + ringed(5, 1.2, 3), 4)
        crust(d, ("salt", "salt_dark"), ringed(9, 6.8, 5), 6, (1.4, 2.6))
        rng = random.Random(7)
        for i in range(22):                                                # a scurf of cubes round the waterline
            a = i * 2 * math.pi / 22
            r, h = 8.5, rng.uniform(1.0, 2.8)
            q = kid(d, (math.sin(a) * r, 0, math.cos(a) * r), (0.1, a + rng.uniform(-0.3, 0.3), 0))
            w = rng.uniform(1.4, 2.6)
            q.box("salt" if i % 3 else "salt_dark", -w / 2, -h, -0.7, w, h, 1.5)
            if i % 2:
                q.box("salt", -w * 0.3, -h - 0.7, -0.5, w * 0.55, 0.9, 1.0)
        for x, z, k in ((1.8, 0.8, 1.0), (-2.4, 1.6, 0.8), (3.6, -3.0, 0.7), (-3.6, -3.2, 0.8)):   # stepped salt cubes on the crown
            q = kid(d, (x, surface(x, z) + 0.6, z), (0.12, k * 2, 0.1))
            q.box("salt", -1.5 * k, -2.6 * k, -1.5 * k, 3 * k, 2.6 * k, 3 * k)
            q.box("salt_dark", -1.0 * k, -3.4 * k, -1.0 * k, 2 * k, 0.9 * k, 2 * k)
            q.box("salt", 0.5 * k, -1.5 * k, -2.2 * k, 1.8 * k, 1.5 * k, 1.8 * k)
        for i in range(9):                                                 # grains sunk in the brine
            a, r = i * 2.2, 3.6 + (i % 3) * 1.1
            q = kid(d, (math.sin(a) * r, -2.0 - (i * 3 % 8), math.cos(a) * r), (i, i * 0.7, 0))
            q.box("salt", -0.6, -0.6, -0.6, 1.2, 1.2, 1.2)
    elif kind == "sulfur_slime":
        crust(d, ("sulfur", "sulfur_dark"), ringed(8, 3.6, 21) + ringed(10, 5.8, 22), 23)
        v = d.add(Part("vent", (0.8, -14.6, -0.4), (0.1, 0, -0.12)))
        for i in range(8):                                                 # a cone of clinker with a burning throat
            a = i * math.pi / 4
            w = 1.9 if i % 2 else 1.6
            q = kid(v, (math.sin(a) * 2.2, 0.6, math.cos(a) * 2.2), (0.38, a, 0))
            q.box("vent", -w / 2, -3.4 - (i % 3) * 0.5, -1.4, w, 4.0 + (i % 3) * 0.5, 1.2)
            q.box("sulfur" if i % 2 else "sulfur_dark", -w * 0.35, -1.6, -0.5, w * 0.7, 1.4, 0.6)
        v.box("bubble", -1.1, -2.0, -1.1, 2.2, 1.6, 2.2)
        for x, z, k in ((-4.4, 2.8, 0.7), (4.4, 3.8, 0.6), (-3.0, -5.0, 0.55)):                      # side vents
            q = kid(d, (x, surface(x, z) + 0.5, z), (-z * 0.09, 0, x * 0.09))
            for i in range(5):
                a = i * 1.257
                kid(q, (math.sin(a) * 1.7 * k, 0, math.cos(a) * 1.7 * k), (0.35, a, 0)).box("vent", -0.95 * k, -2.8 * k, -0.6 * k, 1.9 * k, 3 * k, 1.1 * k)
            q.box("bubble", -0.8 * k, -1.9 * k, -0.8 * k, 1.6 * k, 1.4 * k, 1.6 * k)
        rng = random.Random(24)
        for i in range(14):                                                # needles of sulfur round the foot
            a = i * 2 * math.pi / 14 + rng.uniform(-0.15, 0.15)
            A.shard(d, "sulfur", (math.sin(a) * 8.3, 0.2, math.cos(a) * 8.3), (math.cos(a) * 0.6, 0, -math.sin(a) * 0.6),
                    rng.uniform(0.9, 1.4), rng.uniform(1.8, 3.2), "sulfur_dark")
        for i, (x, y, z, s) in enumerate(((-3.0, -5.0, 2.0, 1.6), (2.5, -8.0, -2.5, 1.2), (-1.0, -11.0, -3.0, 1.0), (4.0, -3.0, 3.0, 1.4))):
            q = d.add(Part(f"bubble_{i}", (x, y, z), (0, 0, 0)))
            for a, b, c in ((1, 0.66, 0.66), (0.66, 1, 0.66), (0.66, 0.66, 1)):
                q.box("bubble", -s * a / 2, -s * b / 2, -s * c / 2, s * a, s * b, s * c)
    elif kind == "bog_slime":
        for i, (x, z, r, ry) in enumerate(((-1.4, 1.2, 4.4, 0.4), (4.6, 3.4, 2.7, 1.9), (-4.4, -4.4, 2.4, 3.6))):   # lily pads, notched and veined
            pad = d.add(Part(f"lily_pad{i}" if i else "lily_pad", (x, surface(x, z) - 0.5 - i * 0.1, z), (0.05 - z * 0.03, ry, x * 0.03)))
            pad.box("pad", -r, -0.35, -r * 0.6, 2 * r, 0.4, r * 1.2)
            pad.box("pad", -r * 0.7, -0.34, r * 0.55, 1.4 * r, 0.4, r * 0.42)
            for s in (1, -1):
                sb(pad, "pad", s, r * 0.12, -0.34, -r, r * 0.6, 0.4, r * 0.45)          # the notch between the lobes
            for k in range(5):
                q = kid(pad, (0, -0.45, -r * 0.2), (0, -2.2 + k * 1.1 + 3.14, 0))
                q.box("reed", -0.18, -0.12, -r * 0.92, 0.36, 0.25, r * 0.9)
            for k in range(6):                                                         # the turned-up rim
                a = k * 1.047 + 0.5
                kid(pad, (math.sin(a) * r * 0.93, -0.2, math.cos(a) * r * 0.93), (-0.5, a, 0)).box("pad_dark", -r * 0.28, -0.8, -0.2, r * 0.56, 0.9, 0.35)
        fl = kid(d, (-2.4, surface(-2.4, 1.8) - 0.9, 1.8), (0.1, 0.3, 0.1))              # a waterlily
        for ring_, (n, l, lean) in enumerate(((7, 2.6, 0.95), (6, 2.2, 0.5))):
            for i in range(n):
                a = i * 2 * math.pi / n + ring_ * 0.4
                q = kid(fl, (math.sin(a) * 0.5, 0, math.cos(a) * 0.5), (-lean, a, 0))
                q.box("petal", -0.6, -l * 0.7, -0.2, 1.2, l * 0.7, 0.4)
                q.box("petal", -0.32, -l, -0.15, 0.64, l * 0.4, 0.35)
        fl.box("bubble", -0.6, -1.5, -0.6, 1.2, 1.5, 1.2)
        for i, (x, z, h, rx, rz) in enumerate(((3.6, -2.4, 9, 0.1, 0.18), (4.8, 0.4, 7.5, -0.1, 0.35), (-4.6, -2.0, 8, 0.12, -0.25),
                                               (2.8, -4.4, 6, 0.3, 0.1))):              # bulrushes with leaves
            r = d.add(Part(f"reed_{i}", (x, surface(x, z) + 1.0, z), (rx, 0, rz)))
            r.box("reed", -0.35, -h * 0.55, -0.35, 0.7, h * 0.55, 0.7)
            up = kid(r, (0, -h * 0.54, 0), (0.06, 0, 0.08))
            up.box("reed", -0.28, -h * 0.5, -0.28, 0.56, h * 0.5, 0.56)
            if i != 1:
                up.box("cattail", -0.75, -h * 0.5, -0.5, 1.5, 2.8, 1.0)
                up.box("cattail", -0.5, -h * 0.5, -0.75, 1.0, 2.8, 1.5)
                up.box("reed", -0.2, -h * 0.5 - 1.2, -0.2, 0.4, 1.3, 0.4)
            for k in range(3):
                A.lock(r, "reed", (0, 0, 0), (0.28, k * 2.1 + i, 0.12), 0.9, h * (0.75 - 0.12 * k), 0.3, up=True)
        for i, (x, z) in enumerate(ringed(16, 6.0, 31, 1.2)):                          # duckweed
            q = kid(d, (x, surface(x, z) - 0.15, z), (0, i, 0))
            q.box("pad" if i % 2 else "pad_dark", -0.7, -0.15, -0.5, 1.4, 0.35, 1.0)
            q.box("pad", -0.1, -0.2, 0.2, 0.9, 0.35, 0.9)
        rng = random.Random(33)
        for i in range(18):                                                            # weed hanging off the shoulders
            a = i * 2 * math.pi / 18 + rng.uniform(-0.1, 0.1)
            r = rng.choice((7.5, 8.1))
            A.lock(d, "pad_dark" if i % 3 else "reed", (math.sin(a) * r, -9.4 if r < 8 else -6.8, math.cos(a) * r), (0.06, a, 0), rng.uniform(0.8, 1.5), rng.uniform(2.6, 5.6), 0.5)
        bone = d.add(Part("bone", (1.0, -5.0, -1.0), (0.3, 0.6, 0.9)))                  # an old thighbone and a rib or two
        bone.box("bone", -0.6, -3.0, -0.6, 1.2, 6.0, 1.2)
        for y in (-3.6, 2.4):
            for s in (1, -1):
                sb(bone, "bone", s, 0.0, y, -0.8, 1.2, 1.4, 1.6)
        for i in range(3):
            q = kid(d, (-3.0 + i * 1.6, -3.0 - i, 3.4), (0.3, 0.3 * i, 0.5))
            q.box("bone", -0.35, -2.4, -0.35, 0.7, 2.4, 0.7)
            kid(q, (0, -2.3, 0), (-0.7, 0, 0)).box("bone", -0.3, -2.0, -0.3, 0.6, 2.0, 0.6)
    else:   # rime
        cluster(d, "ice", 0.4, 0.2, 7, 6.4, 41, w=2.0, spread=0.5)
        cluster(d, "ice", -4.0, 2.0, 5, 4.4, 42, w=1.7)
        cluster(d, "ice", 4.0, -2.6, 5, 4.6, 43, w=1.7)
        cluster(d, "ice", 3.0, 4.6, 4, 3.6, 44, w=1.5)
        cluster(d, "ice", -3.4, -4.2, 4, 3.8, 45, w=1.5)
        rng = random.Random(46)
        for r, y, n, l0, l1 in ((8.2, -7.0, 20, 1.6, 3.6), (7.4, -9.6, 16, 1.2, 2.6)):               # icicles hanging from each fold
            for i in range(n):
                a = i * 2 * math.pi / n + rng.uniform(-0.08, 0.08)
                A.lock(d, "ice", (math.sin(a) * r, y, math.cos(a) * r), (0, a, 0), rng.uniform(0.7, 1.2), rng.uniform(l0, l1), 0.8, "ice_tip")
        for i in range(20):                                                                          # a rime rim standing out from the foot
            a = i * 2 * math.pi / 20 + rng.uniform(-0.1, 0.1)
            A.shard(d, "ice", (math.sin(a) * 8.4, 0.2, math.cos(a) * 8.4), (math.cos(a) * 0.95, 0, -math.sin(a) * 0.95), rng.uniform(1.0, 1.7), rng.uniform(1.8, 3.4), "ice_tip")
        crust(d, ("ice_tip", "ice"), ringed(9, 5.4, 47), 48, (1.4, 2.8), 0.7)
    return d


def build(kind: str) -> Part:
    root = Part("root")
    jelly(root)
    deco(root, kind)
    core(root, kind)
    return root


def paint(root: Part, kind: str, seed: int):
    rng = random.Random(seed)
    img = np.zeros((TEX_H, TEX_W, 4), np.uint8)
    k = KINDS[kind]
    pal = {**DECO_PAL, "jelly": k["jelly"], "core": k["core"]}

    def lerp(a, b, t):
        t = max(0.0, min(1.0, t))
        return tuple(a[i] + (b[i] - a[i]) * t for i in range(3))

    jelly_boxes = [b for p in root.walk() if p.name == "jelly" for b in p.boxes]

    def spot(b, fname, fx, fy):
        """Model position of a texel on a box face (mirrored on some faces, which a mirrored body does not mind)."""
        if fname in ("top", "bottom"):
            return b.x + fx * b.w, b.y if fname == "top" else b.y + b.h, b.z + fy * b.d
        if fname in ("north", "south"):
            return b.x + fx * b.w, b.y + fy * b.h, b.z if fname == "north" else b.z + b.d
        return b.x if fname == "west" else b.x + b.w, b.y + fy * b.h, b.z + fx * b.d

    out = {"top": (0, -1, 0), "bottom": (0, 1, 0), "north": (0, 0, -1), "south": (0, 0, 1), "west": (-1, 0, 0), "east": (1, 0, 0)}

    def covered(b, fname, p):
        """True where a jelly face lies against another slab (or on the floor), so it would show inside the body."""
        if fname == "bottom":
            return True
        q = [p[i] + out[fname][i] * 0.05 for i in range(3)]
        return any(o is not b and o.x <= q[0] <= o.x + o.w and o.y <= q[1] <= o.y + o.h and o.z <= q[2] <= o.z + o.d for o in jelly_boxes)

    hl = (255, 255, 255)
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
                        a = 255
                        if b.mat == "jelly":
                            p = spot(b, fname, (x - iu0 + 0.5) / fw, (y - iv0 + 0.5) / fh)
                            ends = [(min(1.0, max(0.0, (x + i - u0) / (u1 - u0))), min(1.0, max(0.0, (y + j - v0) / (v1 - v0))))
                                    for i in (0.02, 0.98) for j in (0.02, 0.98)]
                            ends += [(1.0 - e, f) for e, f in ends]                          # some faces run the other way round
                            if all(covered(b, fname, spot(b, fname, *e)) for e in ends):     # only texels hidden right to their corners
                                continue                                                    # left clear; a neighbouring face may share it
                            up = min(1.0, -p[1] / 16.0)                                     # 0 at the floor, 1 at the crown
                            if side:
                                # light from above, deeper colour low down and thicker glass at the foot, over the
                                # whole drop rather than box by box
                                c = lerp(lo, base, up * 2.2) if up < 0.45 else lerp(base, hi, (up - 0.45) * 1.7)
                                a = k["alpha"] + int((1 - up) * 30)
                                if fy < 0.5 / fh + 0.01 and b.h > 1.2:
                                    c, a = lerp(c, hi, 0.4), a + 14                         # a lit fold where the ring turns
                                turn = math.atan2(p[0], -p[2])
                                if -0.95 < turn < -0.6 and 0.3 < up < 0.8:
                                    c, a = lerp(c, hl, 0.5), a + 45                          # one long wet streak
                                if 0.5 < turn < 0.62 and 0.45 < up < 0.7:
                                    c, a = lerp(c, hl, 0.3), a + 30
                                if up < 0.09:
                                    c = lerp(c, hi, 0.35)                                    # light caught in the thin edge
                            else:
                                c = lerp(lerp(base, hi, 0.25 + up * 0.55), hl, 0.12)
                                a = k["alpha"] + 15
                                if math.hypot(p[0] + 1.6, p[2] + 1.8) < 1.5 and up > 0.8:
                                    c, a = lerp(c, hl, 0.7), a + 60                          # the wet highlight on the crown
                            if rng.random() < 0.035:
                                c, a = lerp(c, hl, 0.55), a + 35                            # bubbles
                            elif rng.random() < 0.05:
                                c = lerp(c, lo, 0.25)                                       # murk
                            if kind == "bog_slime" and rng.random() < 0.12:
                                c = lerp(c, (50, 40, 24), 0.5)                              # silt
                            a = max(60, min(235, a))
                        elif b.mat == "core":
                            r = abs(fx - 0.5) + abs(fy - 0.5)
                            c = lerp(hi, base, r * 1.6)
                            if r > 0.85:
                                c = lo
                        else:
                            c = lerp(hi, base, fy * 1.2) if side else hi if fname == "top" else lo
                            if rng.random() < 0.1:
                                c = lerp(c, lo, 0.4)
                        c = tuple(q + rng.uniform(-3, 3) for q in c)
                        if 0 <= x < TEX_W and 0 <= y < TEX_H:
                            img[y, x] = (*[int(max(0, min(255, q))) for q in c], a)
    return Image.fromarray(img, "RGBA")


def write_java(kind: str, root: Part):
    layer = java_layer(root, TEX_W, TEX_H)
    src = JAVA.read_text()
    tag_a, tag_b = f"// GENERATED-START {kind}", f"// GENERATED-END {kind}"
    a, b = src.index(tag_a), src.index(tag_b)
    JAVA.write_text(src[:a] + f"{tag_a} (tools/mobs/slimes.py)\n" + layer + "\n        " + src[b:])


def main():
    out = None
    if "--preview" in sys.argv:
        out = Path(sys.argv[sys.argv.index("--preview") + 1])
        out.mkdir(parents=True, exist_ok=True)
    tiles = []
    for i, kind in enumerate(KINDS):
        root = build(kind)
        rows = pack(root, TEX_W, TEX_H)
        tex = paint(root, kind, 40 + i)
        tex.save(TEXDIR / f"{kind}.png")
        write_java(kind, root)
        print(f"{kind}: uv rows {rows}/{TEX_H}")
        if out:
            # preview: the core sits at the middle of the body
            core_part = next(p for p in root.children if p.name == "core")
            core_part.pivot = (2.0, 16.0, -1.0)
            tiles.append(render(root, tex, {}, view=(35, 22), size=(360, 320), scale=11.0,
                                center=np.array([0, 15, 0], float)))
            core_part.pivot = (0, 0, 0)
    if out:
        sheet = Image.new("RGB", (360 * len(tiles), 320))
        for i, t in enumerate(tiles):
            sheet.paste(t, (i * 360, 0))
        sheet.save(out / "slimes.png")


if __name__ == "__main__":
    main()
