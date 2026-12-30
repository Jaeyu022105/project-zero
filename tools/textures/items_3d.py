"""Detailed 3D models for the items that were flat pictures (owner 2026-12-24: "full detail for items and weapons").

Each item is built from cubes by its own function (tools/textures/item_kit.py has the rules of the look). The drawn
16x16 icon stays what the inventory shows, so slots stay readable; the 3D model is what you see in a hand, on the
ground and in an item frame. Items without an icon of their own (ICONLESS) show the model in the inventory too.

Writes, under src/main/resources/assets/projectzero:
  textures/item/detail/<name>.png   the item's 32x32 material sheet
  models/item/detail/<name>.json    the 3D model
  models/item/<name>.json           forge:separate_transforms: icon in the inventory, model everywhere else

Not here on purpose: plants, doors and panes (flat things), and the magic team member's items (core gems, robes,
wands, stitches, oils, legendaries, the Staff of Condensed Ruin).

Run from the repo root:  python tools/textures/items_3d.py [--preview out.png [name ...]]
"""
from __future__ import annotations

import json
import math
import random
import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))
from item_kit import Kit  # noqa: E402

ASSETS = Path(__file__).resolve().parents[2] / "src/main/resources/assets/projectzero"
ITEMS = {}


def item(fn):
    ITEMS[fn.__name__] = fn
    return fn


# ================================================================ beasts

@item
def beast_fang(n):
    """A hooked fang with a grooved face, dried gum at the root and a torn strip of it hanging."""
    k = Kit(n, a=(0xEDE2C6, "bone"), t=(0xFFF9E8, "bone"), s=(0xC4AE86, "bone"), g=(0x9A3E34, "flesh"), r=(0x6B2420, "flesh"))
    k.arc((7, 12.5, 8), (6.2, 6, 8), (10.6, 2, 8), 1.9, 0.35, lambda f: "s" if f < 0.12 else "a" if f < 0.72 else "t", n=5)
    k.box(6.6, 7, 9.2, 7.4, 11.5, 9.9, "s").box(6.9, 5, 8.9, 7.6, 7.2, 9.4, "s")
    k.box(4.7, 11.5, 6, 9.2, 13, 10, "g").box(5.2, 13, 6.5, 8.6, 14.2, 9.5, "r")
    k.box(4.6, 10.2, 7, 5.4, 11.6, 9, "g").box(8.4, 10.4, 8.6, 9.4, 11.8, 10, "r").box(6.4, 10.6, 9.6, 7.6, 11.6, 10.3, "g")
    k.box(6, 14.2, 7.4, 7, 15, 8.4, "g").box(7.4, 14.2, 7.8, 8.2, 14.7, 8.8, "r")
    return k


@item
def beast_pelt(n):
    """A rolled-out hide: ragged legs, tufts standing off the back, the pale skin side showing at the edges."""
    k = Kit(n, a=(0x7A5636, "fur"), d=(0x4E3520, "fur"), l=(0xA67E52, "fur"), s=(0xD8B48C, "skin"))
    rows = [(-2, 2), (-6, -3.0), (-6, 6), (-4.5, 4.5), (-4, 4), (-4, 4), (-4, 4), (-4.5, 4.5), (-6, 6), (-6.5, 6.5), (-2, 2), (-1, 1)]
    rows[1] = (-3, 3)
    k.plate(rows, "s", th=0.6, bulge=1.5)
    k.plate([(a + 0.5, b - 0.5) for a, b in rows], lambda x, j: "d" if abs(x) < 1.2 else "a" if (int(x * 2) + j) % 5 else "l", z=8.6, th=0.8, bulge=1.5)
    rnd = random.Random(3)
    for j in range(9):
        for s in (-2.8, -0.9, 0.9, 2.8):
            x, y = 8 + s + rnd.uniform(-.4, .4), 12.6 - j
            k.c(x, y, 10.3 - abs(s) * 0.35, 1.1, 1.5, 0.8, "d" if abs(s) < 1 else rnd.choice("aal"), ("x", 22.5))
    for x, y in ((2.2, 11.6), (13.8, 11.6), (1.8, 4.6), (14.2, 4.6)):
        k.box(x - .7, y - 1.6, 7.7, x + .7, y + .4, 8.6, "d")
        k.box(x - .5, y - 2.1, 7.8, x - .1, y - 1.5, 8.3, "s").box(x + .1, y - 2.1, 7.8, x + .5, y - 1.5, 8.3, "s")
    return k


@item
def venom_gland(n):
    """A swollen green sac, veined in red, with the cut duct still dripping."""
    k = Kit(n, a=(0x5E9E34, "flesh"), d=(0x3C6E24, "flesh"), l=(0x9AD848, "skin"), v=(0xA8342E, "flesh"), g=(0xC8FF5A, "glow"), t=(0x6A4A3A, "flesh"))
    k.ball(8, 7, 8, 4, 4, 3.6, lambda f: "d" if f < 0.3 else "a" if f < 0.75 else "l")
    for x, y, z, w, h in ((5, 6, 11.2, .6, 3), (5.6, 8.6, 11, 2.4, .6), (7.8, 4.6, 11.4, .6, 4), (9.6, 7, 11.2, .6, 3), (8.8, 5, 11.4, 1.6, .6)):
        k.c(x + .5, y, z, w, h, .8, "v")
    for x, y, z, s in ((11.4, 8, 9, 1.8), (4.6, 5, 6.2, 1.6), (9.8, 9.6, 10, 1.6), (6.4, 9.8, 5.6, 1.4), (10.4, 4.8, 5.6, 1.6)):
        k.c(x, y, z, s, s, s, "l")
    k.arc((8, 10.6, 8), (8, 13, 8), (11, 14, 8), 1.1, .7, "t", n=3)
    k.c(11.6, 14, 8, .6, 1.8, 1.8, "v").c(12, 13.9, 8, .5, .9, .9, "g", glow=True).c(12, 12.4, 8, .5, 1, .5, "g", glow=True)
    return k


def _monster_crystal(n, hi, mid, lo, h, side):
    """A gate monster's core: one crystal grown out of a crust of dark flesh-stone. The rank sets the size of the
    main crystal and how many smaller ones crowd it."""
    k = Kit(n, a=(mid, "gem"), t=(hi, "gem"), d=(lo, "gem"), c=(0x3A3440, "stone"), r=(0x5A4A58, "stone"), g=(hi, "glow"))
    k.ball(8, 3, 8, 3.4, 1.6, 3, lambda f: "c" if f < .6 else "r")
    k.crystal(8, 3, 8, h, 2.1, "a", "t", core="d")
    k.c(8, 3 + h * .4, 8, 1.2, h * .5, 3.2, "g", glow=True)
    spots = (("z", 22.5, 6.2, 8.6), ("z", -22.5, 9.8, 7.6), ("x", 22.5, 8.6, 9.8), ("x", -22.5, 7.4, 6.2), ("z", 45, 6, 7), ("z", -45, 10, 9))
    for i in range(side):
        ax, an, x, z = spots[i]
        k.crystal(x, 3, z, h * (0.62 - i * .05), 1.0, "a" if i % 2 else "d", "t", lean=(ax, an))
    for x, z in ((5, 9.6), (11, 6.6), (9.8, 10)):
        k.c(x, 3.8, z, 1.4, 1.2, 1.4, "r", ("y", 22.5))
    return k


for _r, _c in dict(e=(0xBFE4FF, 0x5AA0E0, 0x2E5EA0, 7, 1), d=(0xB8FFC8, 0x3CC860, 0x1E7A3A, 8, 2), c=(0xFFF6B8, 0xF2C832, 0xA8801E, 9, 3),
                   b=(0xFFD8A8, 0xF2843A, 0xA84A1E, 9.6, 4), a=(0xE8C8FF, 0xA04AF0, 0x5A22A0, 10.4, 5), s=(0xFFC0C8, 0xF0304A, 0x8E1428, 11.4, 6)).items():
    ITEMS[f"monster_crystal_{_r}"] = lambda n, c=_c: _monster_crystal(n, *c)


def _claw(n, root, base, tip, hairs):
    k = Kit(n, a=(base, "bone"), t=(tip, "chitin"), f=(hairs, "fur"), g=(root, "flesh"))
    k.arc((4.5, 5, 8), (6.5, 12.5, 8), (13, 12, 8), 1.9, .3, lambda f: "a" if f < .5 else "t", n=6)
    k.ball(4.6, 4.4, 8, 2.6, 2, 2.4, "f")
    return k


@item
def beast_claw(n):
    """A paw's claw on its knuckle: fur round the root and a dark, glossy hook."""
    k = _claw(n, 0x8A4A3A, 0xC8A878, 0x5A3E2C, 0x7A5636)
    for x, z in ((3, 9.6), (5.4, 10.2), (6.8, 9), (3.2, 6)):
        k.c(x, 6, z, 1, 2.2, .8, "f", ("z", 22.5))
    k.box(2.6, 2.2, 7, 5.6, 3, 9, "g").box(8, 9.4, 9, 10.2, 10, 9.4, "t")
    return k


@item
def scavenger_talon(n):
    """Three-jointed black talon of a Rift Scavenger, a violet rift glow leaking from each joint."""
    k = Kit(n, a=(0x2E2838, "chitin"), d=(0x1C1826, "chitin"), g=(0xB070FF, "glow"), t=(0x8A7AA8, "bone"))
    k.arc((4, 3, 8), (3.6, 8, 8), (7, 9.4, 8), 1.5, 1.3, "a", n=4).arc((7, 9.4, 8), (10, 11, 8), (13.4, 13.6, 8), 1.2, .3, lambda f: "a" if f < .45 else "t", n=5)
    k.c(4, 3, 8, 3.4, 1.2, 3.4, "d").c(4, 2.2, 8, 2, .8, 2, "g", glow=True)
    k.c(4.6, 7.2, 8, 3.2, .6, 3.2, "g", glow=True).c(8.2, 10, 8, .6, 2.8, 2.8, "g", ("z", 45), glow=True)
    for x, y in ((3, 5), (3.6, 8.6), (6, 10.6), (9.4, 12.2)):
        k.c(x - .6, y + .6, 8, 1.6, .7, .7, "d", ("z", -45))
    return k


@item
def adder_fang(n):
    """A long hollow snake fang: the venom groove down its front, a violet bead at the tip."""
    k = Kit(n, a=(0xEFE8D4, "bone"), t=(0xFFFDF2, "bone"), v=(0x9A4AD0, "glow"), g=(0xB86A7A, "flesh"), d=(0xB8AC90, "bone"))
    k.arc((4, 13, 8), (4, 7, 8), (11.4, 2.6, 8), 1.4, .3, lambda f: "a" if f < .7 else "t", n=6)
    k.box(3.7, 7.4, 9.2, 4.6, 12, 9.7, "v").c(5.6, 6.6, 8.9, .7, 1.6, .7, "v").c(11.7, 2, 8, .8, 1, .8, "v", glow=True)
    k.ball(4, 13.4, 8, 2.4, 1.3, 2.2, "g").c(2.4, 12.2, 8.8, 1.2, 1.4, 1.2, "g").c(5.6, 12, 7.4, 1, 1.6, 1, "g").c(4, 14.8, 8, 1.4, .7, 1.4, "d")
    return k


@item
def hydra_fang(n):
    """A grown-over hydra tooth, swamp green at the root with a smaller fang budding from it."""
    k = Kit(n, a=(0xB8BC98, "bone"), t=(0xE8E8CC, "bone"), g=(0x4A6A3A, "flesh"), m=(0x7E9A4C, "skin"), d=(0x2E4428, "flesh"))
    k.arc((5, 12.4, 8), (6, 7, 8), (11.4, 1.6, 8), 1.7, .3, lambda f: "a" if f < .6 else "t", n=6)
    k.arc((8.2, 11.6, 8.6), (9.4, 9.4, 9), (11.8, 7.8, 9), .9, .25, "t", n=4)
    k.ball(6, 12.6, 8, 3.4, 1.7, 2.6, lambda f: "d" if f < .4 else "g")
    for x, y, z in ((4, 11, 10), (7, 10.8, 10), (3.4, 13.6, 7), (8, 14, 8.6)):
        k.c(x, y, z, 1, 1.6, 1, "m")
    k.c(6.4, 7.6, 9.5, .5, 3.4, .4, "g", ("z", 22.5))
    return k


@item
def varghast_fang(n):
    """The world boss's fang: as long as a sword blade's half, with a ring of its rusted chain still round it."""
    k = Kit(n, a=(0xE4D8BC, "bone"), t=(0xFFF8E6, "bone"), d=(0xB09A78, "bone"), r=(0x7A1E1E, "flesh"), i=(0x7A4A34, "worn"), m=(0x4A2E26, "worn"))
    k.arc((4, 14, 8), (4.4, 6, 8), (13, 1.6, 8), 2.3, .35, lambda f: "d" if f < .2 else "a" if f < .7 else "t", n=7)
    k.ball(4, 14, 8, 3, 1.4, 2.8, "r")
    for x, y, z in ((2.2, 12.2, 9.4), (5, 12, 10.2), (6, 12.6, 7), (3.4, 12, 6)):
        k.c(x, y, z, 1, 2, 1, "r")
    k.ring(5.2, 8.8, 8, 2.9, .9, 1.2, lambda i: "i" if i % 2 else "m", axis="y", n=8)
    for i, (y, w) in enumerate(((7.4, 1.4), (6, .6), (4.8, 1.4), (3.4, .6))):
        k.c(3.2, y, 10.6, w, 1.5, 2 - w, "i" if i % 2 else "m")
    k.c(6.6, 6, 9.8, .5, 3, .5, "d", ("z", 22.5))
    return k


@item
def three_fang(n):
    """Three teeth from the Thricemaw's three heads, bound to one bar: one plain, one frosted, one scorched."""
    k = Kit(n, b=(0x5A4636, "wood"), w=(0xB8A47A, "wrap"), a=(0xE4DCC4, "bone"), f=(0x9ADCF4, "gem"), e=(0xE87A34, "glow"), s=(0x4A3A34, "worn"), c=(0x8AD84A, "glow"))
    k.box(2, 12, 7, 14, 13.6, 9, "b").c(2.2, 12.8, 8, .8, 2.2, 2.6, "s").c(13.8, 12.8, 8, .8, 2.2, 2.6, "s")
    for x, p, l in ((4, "a", 8), (8, "f", 10), (12, "s", 8)):
        k.tube([(x, 12, 8), (x, 12 - l * .55, 8.6), (x + .5, 12 - l, 7.6)], [1.3, .95, .25], p)
        k.c(x, 12.6, 8, 1.6, 2.4, 3, "w").c(x, 11, 8, 3, .8, 3, "w")
    k.c(12.1, 8, 9.4, .5, 3.4, .5, "e", glow=True).c(4, 8.6, 9.3, .5, 3, .5, "c", glow=True)
    k.c(8, 7, 9.7, .6, 4, .5, "f", glow=True)
    return k


@item
def serpent_tail_fang(n):
    """The barbed tail of the wood serpent: green plated segments ending in one straight stinger."""
    k = Kit(n, g=(0x3E6A34, "scale"), d=(0x2A4A26, "scale"), y=(0xE8C84A, "glow"), a=(0xEEE8D0, "bone"), t=(0xFFFFFF, "bone"))
    for i, (y, r) in enumerate(((13.4, 1.8), (11.6, 2.1), (9.8, 1.9), (8.2, 1.5))):
        k.c(8, y, 8, r * 2, 1.6, r * 1.6, "g" if i % 2 else "d").c(8, y - .6, 8, r * 1.5, .9, r * 2.1, "d" if i % 2 else "g")
        for s in (-1, 1):
            k.c(8 + s * (r + .4), y - .4, 8, 1, .7, .8, "a", ("z", 45 * s))
    k.tube([(8, 7.6, 8), (8, 4, 8), (8, 1, 8)], [1.1, .8, .25], lambda f: "a" if f < .5 else "t")
    k.c(8, 12.4, 9.9, 1, 1, .5, "y", glow=True)
    return k


@item
def orc_tusk(n):
    """A blunt, chipped orc tusk with a filed ring cut round it and a brass cap on the broken end."""
    k = Kit(n, a=(0xD8C49C, "bone"), d=(0xA88C62, "bone"), t=(0xF0E4C8, "bone"), b=(0xB08A44, "metal"), r=(0x7A2A22, "wrap"))
    k.arc((9.6, 3, 8), (4, 6.4, 8), (6.6, 13.6, 8), 2, .7, lambda f: "d" if f < .25 else "a" if f < .7 else "t", n=6)
    k.c(10, 2.8, 8, 2.2, 4.4, 4.4, "b", ("z", -45)).c(10.8, 2, 8, 1, 3, 3, "d", ("z", -45))
    k.c(6.6, 6, 8, 3.8, .8, 4, "r", ("z", -22.5)).c(6.2, 7.4, 8, 3.6, .5, 3.8, "d", ("z", -22.5))
    k.c(7.4, 12, 8.6, .8, 1, .8, "d").c(8.2, 5, 10, .8, 2.6, .5, "r")
    return k


@item
def rampager_tusk(n):
    """A Rampager's tusk torn out with a clump of mossy hide, a rift crack glowing along it."""
    k = Kit(n, a=(0xE4D6B0, "bone"), d=(0xB8A67C, "bone"), m=(0x5E7A3A, "leaf"), h=(0x4A3A2E, "fur"), g=(0xFF7A3A, "glow"), s=(0x6A6258, "stone"))
    k.arc((4.6, 4.4, 8), (12, 4, 8), (12.4, 14, 8), 2.2, .5, lambda f: "d" if f < .3 else "a", n=7)
    k.ball(4.4, 4.4, 8, 2.8, 2.4, 2.8, "h").c(3.6, 6.8, 8, 3.2, .8, 3.4, "m").c(5, 6.4, 10, 1.6, 1.4, 1.2, "m").c(2.4, 3.4, 9.6, 1.6, 1.6, 1.6, "s")
    for x, y, a in ((7.4, 5.2, 45), (9, 6.2, 22.5), (10.4, 8, 22.5), (11, 10, 0)):
        k.c(x, y, 9.9 - (y - 5) * .16, .5, 2, .6, "g", ("z", a if a != 45 else -45), glow=True)
    for x in (3, 4.6, 6):
        k.c(x, 2, 8.4, .7, 1.6, .7, "m")
    return k


@item
def ruinhorn_horn(n):
    """Ruinhorn's broken horn: a thick pale spire with worn bands, gate stone at its root, a violet crack running up."""
    k = Kit(n, a=(0xCFC6B8, "bone"), d=(0x9A9084, "bone"), t=(0xF0EADC, "bone"), s=(0x4A4652, "stone"), g=(0xA85AFF, "glow"))
    k.arc((4.4, 3, 8), (5, 10, 8), (13, 14, 8), 2.7, .4, lambda f: "d" if int(f * 12) % 3 == 0 else "a" if f < .75 else "t", n=7)
    k.c(4.2, 2.4, 8, 6.4, 2, 6, "s", ("y", 22.5)).c(3.2, 3.8, 9.6, 2, 2, 2, "s", ("y", 45)).c(6.4, 3.6, 6.4, 2, 1.6, 2, "s")
    for x, y, a in ((4, 4.6, 0), (4.6, 6.4, -22.5), (5, 8, 0), (6.4, 9.6, -45), (7.8, 10.4, -45)):
        k.c(x, y, 10.6 - (y - 4) * .1, .6, 2.1, .7, "g", ("z", a), glow=True)
    return k


@item
def cinder_horn(n):
    """A Pyrehold demon's horn: charred black bone, a spur on its bend, embers in the cracks, pale where it broke off."""
    k = Kit(n, a=(0x54433F, "bone"), d=(0x33262A, "bone"), l=(0x86605C, "bone"), b=(0xD8C498, "bone"), g=(0xFF8A28, "glow"))
    k.arc((12.6, 3.4, 8), (6.2, 3.6, 8), (5, 14.6, 8), 2.3, .7, lambda f: "d" if int(f * 11) % 3 == 0 else "a" if f < .8 else "l", n=7)
    k.c(14, 3.3, 8, 1.4, 3.6, 3.6, "b").c(14.8, 3.3, 8, .8, 2, 2, "b").c(12.6, 3.4, 8, 1.2, 5, 5, "d")
    k.c(4.4, 10.8, 8, 2.6, 1, 1.2, "l", ("z", -22.5)).c(3.2, 11.4, 8, 1.4, .7, .8, "l", ("z", -22.5))
    for x, y, a in ((10.2, 5, 45), (8, 6.4, 45), (6.4, 9, 0), (5.6, 11.6, 0)):
        for z, sgn in ((8, 1), (8, -1)):
            k.c(x, y - .8, z + sgn * (1.95 - (y - 5) * .13), .7, 1.7, .7, "g", ("z", a), glow=True)
    return k


@item
def ram_horn(n):
    """A full spiral ram's horn, ridged all the way round, the core showing at the cut end."""
    k = Kit(n, a=(0x9A7E58, "bone"), d=(0x6E5638, "bone"), t=(0xC8B088, "bone"), c=(0xE4D2B0, "bone"))
    pts, rad = [], []
    for i in range(19):
        t = i / 18
        a = math.radians(-110 + 560 * t)
        R = 5.0 * (1 - .74 * t)
        pts.append((8 + R * math.cos(a), 8 + R * math.sin(a), 8 + 3.2 * t))
        rad.append(1.75 * (1 - .74 * t))
    k.tube(pts, rad, lambda f: ("d" if int(f * 26) % 2 else "a") if f < .8 else "t", step=1.1)
    k.c(pts[0][0] - .8, pts[0][1], 8, .8, 2.4, 2.4, "c")
    return k


@item
def gnawer_tooth(n):
    """A Crystal Gnawer's chisel tooth: amethyst with a bevelled biting edge, set in a stub of jaw."""
    k = Kit(n, a=(0x8E6AC8, "gem"), l=(0xD8B4FF, "gem"), d=(0x5E3E96, "gem"), j=(0xC8A890, "bone"), g=(0x9A5A50, "flesh"))
    for i in range(8):
        y = 5 + i * 1.1
        k.c(8, y + .5, 8 + .12 * (i - 4) ** 2 * .5, 4.4, 1.15, 2.6, "a" if i % 3 else "d")
    k.box(5.6, 13.4, 8.6, 10.4, 15, 9.8, "l", glow=True).box(5.9, 13.4, 7.8, 10.1, 14.2, 8.8, "l")
    k.box(7.6, 5.4, 9.8, 8.4, 13, 10.6, "l", glow=True)
    k.box(4.4, 2, 5.6, 11.6, 5, 10.6, "j").box(4.8, 4.6, 6, 11.2, 5.8, 11, "g").box(5.6, 1.2, 6.4, 7.4, 2, 9, "j").box(9, 1, 6.6, 10.6, 2, 9.4, "j")
    return k


@item
def bone_shard(n):
    """A split length of long bone: a jagged break, the marrow showing down the middle."""
    k = Kit(n, a=(0xD8D0BA, "bone"), d=(0xA89C82, "bone"), m=(0x9A4A3E, "flesh"), t=(0xF2ECDA, "bone"))
    for i in range(7):
        x, y = 4.6 + i * .95, 4 + i * 1.2
        k.c(x, y, 7.2, 3, 1.7, 1.6, "a").c(x - 1.1, y + .2, 8.5, .9, 1.7, 1.6, "t").c(x + 1.1, y - .2, 8.5, .9, 1.7, 1.6, "d").c(x, y, 8.3, 1.4, 1.5, 1, "m")
    for x, y, h in ((10, 12.6, 2.4), (11.4, 12, 1.4), (9.2, 11.8, 1.6), (3.4, 3.2, 1.6), (4.8, 2.6, 1.8)):
        k.c(x, y, 7.6, .9, h, 1, "t", ("z", -22.5))
    return k


@item
def wyvern_bone(n):
    """A wyvern's wing bone: light, slender, with two knuckled ends and air holes along the shaft."""
    k = Kit(n, a=(0xE2D8BC, "bone"), d=(0xB4A688, "bone"), h=(0x5A4636, "ink"), t=(0xF6F0DC, "bone"), s=(0x7A3A2E, "flesh"))
    k.tube([(4.4, 4.4, 8), (7.4, 8.2, 8), (11.6, 11.6, 8)], [1.2, .95, 1.2], "a", step=.9)
    for x, y in ((3, 5), (5.2, 2.8), (10.8, 13.2), (13, 11)):
        k.c(x, y, 8, 3, 3, 3, "t", ("z", 45)).c(x, y, 8, 2, 2, 3.6, "d", ("z", 45))
    for x, y in ((6.2, 7), (8, 8.8), (9.8, 10.2)):
        k.c(x, y, 8.95, .7, .7, .4, "h", ("z", 45))
    k.c(5, 5.6, 9, 1.4, .8, .7, "s", ("z", 45))
    return k


@item
def bone_beak(n):
    """A bird monster's bare beak bone: upper and lower half, nostril, hooked end."""
    k = Kit(n, a=(0xB8B4A8, "bone"), d=(0x7E7A72, "bone"), t=(0xE8E4D8, "bone"), i=(0x2E2A2C, "ink"))
    for i in range(10):
        f = i / 9
        x = 2.6 + i * 1.15
        h = 2.6 * (1 - f) ** .8 + .5
        k.c(x, 8.6 + h / 2 - .4 * f * i * .16, 8, 1.2, h, 3.4 * (1 - f) + .8, "a" if i < 7 else "t")
        if i < 8:
            k.c(x, 7.4 - .3 * (1 - f), 8, 1.2, 1.6 * (1 - f) + .4, 2.8 * (1 - f) + .6, "d")
    k.c(13.4, 7.6, 8, .9, 1.8, .7, "t").c(5.4, 10, 9.5, 1.4, .6, .6, "i").c(5.4, 10, 6.5, 1.4, .6, .6, "i")
    k.c(2, 8.6, 8, .8, 3.4, 2.6, "d").c(1.6, 8.6, 8, .6, 2, 1.4, "i")
    return k


@item
def hooked_beak(n):
    """A golden raptor's beak, heavy and strongly hooked, with the waxy skin still at its base."""
    k = Kit(n, a=(0xD8A832, "chitin"), d=(0x9A6E1E, "bone"), t=(0x4A3A2A, "chitin"), w=(0xF2DC8A, "skin"), i=(0x2A1E16, "ink"))
    k.arc((4.4, 9, 8), (11, 13.4, 8), (12.6, 4.4, 8), 2.7, .5, lambda f: "a" if f < .68 else "t", n=7)
    k.arc((4.4, 6, 8), (7.6, 6, 8), (10, 5, 8), 1.4, .6, "d", n=3)
    k.ball(3.8, 8.6, 8, 1.6, 3.6, 3.2, "w").c(5.6, 11, 10.1, 1.2, .8, .8, "i").c(5.6, 11, 5.9, 1.2, .8, .8, "i")
    return k


@item
def rotten_sinew(n):
    """Three strands of dried sinew twisted together, frayed at both ends."""
    k = Kit(n, a=(0x7A7A4E, "flesh"), d=(0x4E5032, "flesh"), l=(0xA8A472, "flesh"), r=(0x6A3A32, "flesh"))
    for q, p in enumerate("adl"):
        pts = []
        for i in range(12):
            a = i * .95 + q * 2.09
            pts.append((4 + i * .75 + 1.3 * math.cos(a), 2.8 + i * .98, 8 + 1.3 * math.sin(a)))
        k.tube(pts, [.6] * 12, p)
    for x, y, a in ((3.2, 2, 22.5), (5.6, 1.8, -22.5), (4.4, 1.6, 0), (11.4, 14.6, -22.5), (13.4, 14, -45), (12.4, 15, 0)):
        k.c(x, y, 8, .4, 2, .4, "l" if x > 8 else "r", ("z", a))
    k.c(8, 8, 8, 3.4, 1.2, 3.4, "r", ("z", -22.5))
    return k


def _hide(k, rows, a, d, edge, z=8, bulge=1.5):
    k.plate(rows, edge, z=z, th=.6, bulge=bulge)
    k.plate([(l + .5, r - .5) for l, r in rows], lambda x, j: d if (int(x + 20) * 3 + j * 2) % 7 < 2 else a, z=z + .6, th=.8, bulge=bulge)
    return k


@item
def warg_pelt(n):
    """A warg's rust-brown hide, tied into a roll at the top, its dark spine ridge standing up in spikes."""
    k = Kit(n, a=(0x8A5230, "fur"), d=(0x3A2620, "fur"), s=(0xC89A78, "skin"), w=(0x3E2A1E, "wrap"), l=(0xB87A48, "fur"))
    _hide(k, [(-5, 5), (-5.5, 5.5), (-5, 5), (-4.5, 4.5), (-5, 5), (-6, 6), (-6, 6), (-5, 5), (-4, 3), (-3, 1)], "a", "l", "s")
    k.box(2.4, 12, 6.4, 13.6, 14.6, 10, "a").box(2.2, 12.6, 5.9, 13.8, 14, 10.5, "l").box(1.8, 12.4, 7, 2.4, 14.2, 9.4, "s").box(13.6, 12.4, 7, 14.2, 14.2, 9.4, "s")
    for x in (4.6, 11.4):
        k.box(x - .5, 11.8, 5.6, x + .5, 14.8, 10.8, "w")
    for j in range(8):
        k.c(8, 11.6 - j, 10.6, 1.2, 1.8, 1.8 - .1 * j, "d", ("x", 22.5))
    return k


@item
def mismane_pelt(n):
    """The Mismane's hide: smooth ochre short coat under a heavy, dark red mane."""
    k = Kit(n, a=(0xB8803E, "skin"), l=(0xD49C54, "skin"), m=(0x7A241E, "fur"), d=(0x4A1614, "fur"), s=(0xE4C09A, "skin"))
    _hide(k, [(-5.5, 5.5)] * 5 + [(-5, 5.5), (-5, 5), (-4.5, 5), (-5, 3), (-2, 4), (-1.5, .5)], "a", "l", "s", bulge=1)
    rnd = random.Random(5)
    for r in range(3):
        for i in range(8):
            k.c(3.2 + i * 1.35, 13.4 - r * 1.3 - rnd.random() * .6, 9.6 + (2 - r) * .55, 1.3, 3 + rnd.random(), .9, "d" if (i + r) % 3 == 0 else "m", ("x", 22.5))
    return k


@item
def cloudstep_fur(n):
    """A macaque's cloud-pale fur gathered in a bundle, so light the ends drift upwards."""
    k = Kit(n, a=(0xD8DCDC, "fur"), l=(0xF6F8F8, "fur"), d=(0x9AA4A8, "fur"), w=(0x6E8A5A, "wrap"))
    k.ball(8, 5, 8, 4.8, 3, 4, lambda f: "d" if f < .3 else "a").ball(8, 8.6, 8, 3.6, 2.4, 3, "a")
    rnd = random.Random(8)
    for i in range(22):
        a = i * 2.4
        r = 1.2 + 3.2 * (i / 22)
        y = 12.4 - 6 * (i / 22) + rnd.random()
        k.c(8 + r * math.cos(a), y, 8 + r * math.sin(a), 1.2, 3, 1.2, "l" if i % 3 else "a", (("z", -22.5 if math.cos(a) > 0 else 22.5) if i % 2 else ("x", 22.5 if math.sin(a) > 0 else -22.5)))
    k.c(8, 7, 8, 8, .9, 6.6, "w").c(8, 7, 11.6, 1.8, 1.8, .8, "w", ("z", 45))
    return k


@item
def tarnmare_mane(n):
    """A hank of the water horse's mane, still dripping, water weed knotted through it."""
    k = Kit(n, a=(0x1E4A3A, "fur"), d=(0x12302A, "fur"), l=(0x3A7A5A, "fur"), w=(0x7AB84A, "leaf"), b=(0x7AD8E8, "glow"))
    for i in range(9):
        x = 3.6 + i * 1.1
        s = math.sin(i * 1.7)
        k.tube([(x * .5 + 4, 13.6, 8 + s), (x, 9.6, 8.6 + s), (x + s, 5.4, 8 + s * 1.5), (x + s * 1.6, 2.4 + (i % 3), 8.4)], [.8, .8, .65, .3], "adl"[i % 3], step=1.2)
    k.box(5.6, 12.4, 6, 10.6, 14.4, 10.4, "w").c(8, 13.4, 10.8, 2, 2, .8, "w", ("z", 45))
    for x, y in ((4.4, 7.4), (9.4, 5.6), (11.6, 8)):
        k.c(x, y, 10, 1.6, .7, .7, "w", ("z", 22.5))
    for x, y in ((4, 1.6), (8.6, 2.6), (12.4, 2)):
        k.c(x, y, 8.6, .7, .9, .7, "b", glow=True)
    return k


@item
def kelpwarden_hide(n):
    """A slab of Kelpwarden hide: olive leather in raised bosses, weed growing from the edge."""
    k = Kit(n, a=(0x3E4E2A, "skin"), d=(0x28361E, "skin"), b=(0xA89A4A, "bone"), w=(0x5E9A3E, "leaf"), s=(0x8A8A5E, "skin"))
    _hide(k, [(-4.5, 4.5)] + [(-5.5, 5.5)] * 8 + [(-4.5, 5)], "a", "d", "s", bulge=1)
    for j in range(4):
        for i in range(4):
            x, y = 4 + i * 2.6 + (j % 2) * .6, 11.8 - j * 2.4
            k.c(x, y, 9.8 - abs(x - 8) * .13, 1.4, 1.2, 1, "b" if (i + j) % 2 else "d", ("z", 45))
    for x, h, a in ((13.6, 4, -22.5), (14, 3, -45), (13.4, 3.4, 0)):
        k.box(x - .3, 9.4 if a else 6, 8, x + .4, (9.4 if a else 6) + h, 8.5, "w", ("z", a, (x, 9, 8)))
    k.c(3, 3, 8.4, .7, 2.6, .5, "w").c(5.4, 2.8, 8.6, .7, 2, .5, "w")
    return k


@item
def wyvern_hide(n):
    """Wyvern leather: a dark scaled square, belly plates down the middle, laced along both edges."""
    k = Kit(n, a=(0x4A352A, "scale"), d=(0x33251E, "scale"), p=(0x8A6A48, "bone"), l=(0xC8A878, "wrap"), s=(0x6E4A3A, "skin"))
    _hide(k, [(-5, 5), (-5.5, 5.5), (-6, 6), (-5.5, 5.5), (-5.5, 5.5), (-5.5, 5.5), (-6, 6), (-5.5, 5.5), (-5.5, 5.5), (-6, 6), (-5, 5)], "a", "d", "s", bulge=1)
    for j in range(5):
        k.c(8, 12.4 - j * 2.1, 10, 3.6 - .3 * j, 1.7, .8, "p", ("x", 22.5))
    for j in range(5):
        for s in (-1, 1):
            k.c(8 + s * 5, 12 - j * 2, 9.2, 1.6, .5, .9, "l", ("z", 45 * s if j % 2 else -45 * s))
    return k


@item
def raw_beast_meat(n):
    """A raw joint: marbled meat, a rind of fat, the bone through it."""
    return _meat(n, 0xB83A3A, 0x7E2226, 0xE8B4A8, 0xF0E8D4, None)


@item
def cooked_beast_meat(n):
    """The same joint off the fire: browned crust, grill marks, glistening fat."""
    return _meat(n, 0x8A4A26, 0x5A2C16, 0xC88448, 0xE4D8BC, "char")


@item
def salted_meat(n):
    """A cured joint: dull pink meat under a crust of salt crystals, a string to hang it by."""
    return _meat(n, 0xB06A60, 0x84463E, 0xE4C4B4, 0xEAE0CC, "salt")


def _meat(n, a, d, f, b, extra):
    k = Kit(n, a=(a, "flesh"), d=(d, "flesh"), f=(f, "skin"), b=(b, "bone"), x=(0x3A1E12 if extra == "char" else 0xF8F4F0, "worn"), w=(0xC8B48A, "wrap"))
    k.ball(6.8, 9, 8, 4.8, 4, 4, lambda t: "d" if t < .3 else "a")
    k.ball(7.4, 8.8, 9.6, 3.2, 2.6, 3, "a")
    for x, y, w in ((5, 12.4, 4), (7.4, 12.2, 4.4), (4, 11.4, 3)):
        k.c(x, y, 8, w, 1.2, 5, "f")
    k.tube([(9.6, 6.2, 8), (13, 3.4, 8)], [1, .8], "b", step=.8)
    k.c(13.6, 4, 8, 1.8, 1.8, 1.8, "b", ("z", 45)).c(12.8, 2.4, 8, 1.8, 1.8, 1.8, "b", ("z", 45))
    if extra == "char":
        for i in range(3):
            k.c(5.6 + i * 1.8, 8.8, 12.4, .6, 4, .5, "x", ("z", -22.5))
    elif extra == "salt":
        rnd = random.Random(2)
        for i in range(16):
            u = rnd.uniform(0, 6.28)
            k.c(6.8 + 3.8 * math.cos(u), 9 + 3 * math.sin(u), 8 + rnd.choice((-3.4, 3.6)) * rnd.uniform(.7, 1), .8, .8, .8, "x", ("z", 45))
        k.ring(6, 13.6, 8, 1.6, .5, .5, "w", n=8)
    else:
        for x, y in ((5, 8), (7, 10), (8.4, 7.4)):
            k.c(x, y, 12.5 if x > 5 else 11.9, 1.8, .5, .5, "f", ("z", 22.5))
    return k


@item
def river_stone_hoof(n):
    """A hoof of smooth river stone, a pale wear line round it and wet weed at the pastern."""
    k = Kit(n, a=(0x6E7A74, "stone"), d=(0x4A5450, "stone"), l=(0xA8B4AC, "stone"), h=(0x3A4A44, "fur"), w=(0x5E8A4A, "leaf"))
    for i in range(5):
        k.c(8, 3 + i * 1.1, 8.6 - i * .3, 9 - i * .9, 1.1, 8 - i * .8, "l" if i == 1 else "d" if i == 0 else "a").c(8, 3 + i * 1.1, 8.6 - i * .3, 7 - i * .7, 1.1, 9.4 - i * .8, "l" if i == 1 else "d" if i == 0 else "a")
    k.box(7.6, 2.4, 12.4, 8.4, 6.4, 13.4, "d")
    k.tube([(8, 8, 7.2), (8, 13.4, 6.6)], [2.4, 1.9], "h")
    for i in range(8):
        a = i * .785
        k.c(8 + 2.9 * math.cos(a), 8, 7.4 + 2.9 * math.sin(a), 1.1, 2.2, 1.1, "w" if i % 3 == 0 else "h")
    k.c(8, 13.8, 6.6, 2.2, .6, 2.2, "l")
    return k


@item
def chain_mane_link(n):
    """Two links from Varghast's chain mane, rusted together, wolf hair caught in them."""
    k = Kit(n, a=(0x4E4A50, "worn"), d=(0x343238, "metal"), r=(0x8A4A2E, "worn"), f=(0x5A5464, "fur"))
    k.ring(5.4, 9.4, 8, 2.7, 1.3, 1.5, lambda i: "r" if i in (2, 7, 8) else "a", n=16)
    k.ring(10.4, 6.8, 8, 2.7, 1.3, 1.5, lambda i: "r" if i in (4, 5, 12) else "d", axis="y", n=16)
    for x, y, a in ((3, 6.4, 22.5), (4.4, 6, 0), (12, 5.6, -22.5), (11, 5, 0)):
        k.c(x, y, 8.6, .5, 3, .5, "f", ("z", a))
    k.c(8, 8.2, 8, 1.8, 1.8, 1.8, "r", ("z", 45))
    return k


@item
def stone_snake_lock(n):
    """A lock of the gorgon's hair turned to stone in mid-strike: a coiled snake with one live green eye."""
    k = Kit(n, a=(0x9A9A8E, "stone"), d=(0x6A6A62, "scale"), t=(0xC8C8B8, "stone"), g=(0x6AE87A, "glow"), m=(0x6E8A4A, "leaf"))
    k.tube([(3, 3, 8), (6, 2.6, 8), (6.8, 5, 8), (4, 6.4, 8), (4, 9, 8), (8, 9.4, 8), (9.2, 7, 8), (11.6, 7.6, 8), (11.6, 11, 8)], [.4, .8, 1, 1.1, 1.2, 1.2, 1.1, 1, .9], lambda f: "d" if int(f * 18) % 2 else "a")
    k.box(9.6, 11, 6.4, 13.4, 13, 9.6, "a").box(8.4, 11.2, 6.9, 9.8, 12.4, 9.1, "t").box(8.8, 10.4, 7, 11.6, 11, 9, "d")
    k.c(10.6, 12.5, 9.7, .8, .8, .4, "g", glow=True).c(10.6, 12.5, 6.3, .8, .8, .4, "g", glow=True)
    k.c(8.7, 10.6, 8.5, .3, 1.4, .3, "t").c(8.7, 10.6, 7.5, .3, 1.4, .3, "t").c(4, 7.4, 9.3, 1.6, .8, .6, "m").c(7, 10.7, 8, 1.8, .5, 1.6, "m")
    return k


# ================================================================ scales, shells and plates

def _scale(n, a, d, l, rim, rows=None, keel=True):
    """One big scale, pointed at the bottom: raised growth ridges, a rim and a keel down the middle."""
    k = Kit(n, a=(a, "chitin"), d=(d, "skin"), l=(l, "chitin"), r=(rim, "bone"))
    rows = rows or [(-2.5, 2.5), (-4, 4), (-5, 5), (-5.5, 5.5), (-5.5, 5.5), (-5.5, 5.5), (-5, 5), (-4.5, 4.5), (-3.5, 3.5), (-2.5, 2.5), (-1.5, 1.5), (-.5, .5)]
    k.plate(rows, "d", z=7.6, th=1, bulge=2)
    k.plate([(x + 1, y - 1) if y - x > 2.5 else (x, y) for x, y in rows], lambda x, j: "l" if (j + int(abs(x) * .7)) % 4 == 0 else "a", z=8.5, th=.8, bulge=2)
    if keel:
        k.box(7.6, 3.4, 10.2, 8.4, 12.6, 11.4, "l")
    return k


@item
def wyvern_scale(n):
    """An ember wyvern's scale: dark bronze with a glowing seam where it broke away."""
    k = _scale(n, 0x6A4A38, 0x3A2A22, 0x9A6E4A, 0xC8A878)
    k.pal["g"] = (0xF2A03A, "glow"); k.slot["g"] = (0, 8)
    k.box(5, 13.4, 7.4, 11, 14, 9, "r").c(8, 13, 9.6, 3, .8, .8, "g", glow=True)
    for x, y, a in ((5.4, 9, 22.5), (10.6, 9, -22.5), (6, 6, 22.5), (10, 6, -22.5)):
        k.c(x, y, 10, .5, 2.4, .8, "r", ("z", a))
    return k


@item
def drake_scale(n):
    """A drake's scale: broad and square as a paving stone, three blunt ridges, lichen in the grooves."""
    k = Kit(n, a=(0x7A5A3E, "stone"), d=(0x4A382A, "stone"), l=(0xA8845A, "bone"), m=(0x8A9A5A, "leaf"))
    rows = [(-4, 4), (-5.5, 5.5), (-6, 6), (-6, 6), (-6, 6), (-6, 6), (-5.5, 5.5), (-5, 5), (-3.5, 3.5)]
    k.plate(rows, "d", th=1.2, bulge=1.5).plate([(a + 1, b - 1) for a, b in rows], "a", z=9, th=1, bulge=1.5)
    for x, h in ((4.8, 5), (8, 7.4), (11.2, 5)):
        k.box(x - .7, 8 - h / 2, 9.4, x + .7, 8 + h / 2, 11.2 if x == 8 else 10.6, "l").box(x - .4, 8 - h / 2 + .6, 10, x + .4, 8 + h / 2 - 1.4, 11.8 if x == 8 else 11.2, "l")
    for x, y in ((6.4, 6), (9.6, 9.4), (6.4, 10.4), (9.7, 5.4)):
        k.c(x, y, 10.6, .9, 1.8, .6, "m")
    return k


@item
def serpent_scale(n):
    """A sky serpent's scale: long, thin and storm-blue, a live thread of lightning caught inside."""
    k = Kit(n, a=(0x3E6A9A, "chitin"), d=(0x24406A, "chitin"), l=(0x8AC0E8, "gem"), g=(0xE8F6FF, "glow"), s=(0xC8D8E8, "bone"))
    rows = [(-1, 1), (-2.5, 2.5), (-3.5, 3.5), (-4, 4), (-4, 4), (-4, 4), (-3.5, 3.5), (-3.5, 3.5), (-3, 3), (-2.5, 2.5), (-2, 2), (-1.5, 1.5), (-1, 1), (-.5, .5)]
    k.plate(rows, "d", th=.8, bulge=2).plate([(a + .5, b - .5) if b > .5 else (a, b) for a, b in rows], lambda x, j: "l" if abs(x) > 2.2 else "a", z=8.7, th=.7, bulge=2)
    for x, y, a in ((7.6, 11.4, 22.5), (8.4, 9.6, -45), (7.7, 7.8, 22.5), (8.3, 6, -45), (8, 4.2, 0)):
        k.c(x, y, 10.9 - abs(y - 8) * .16, .5, 2.4, .5, "g", ("z", a), glow=True)
    k.box(6.4, 14, 7.6, 9.6, 14.8, 8.6, "s")
    return k


@item
def hoardmaw_coin_scale(n):
    """A scale from the coin beast: a green shield with an old gold coin grown into it."""
    k = Kit(n, a=(0x2E7A5A, "scale"), d=(0x1C4E3A, "scale"), g=(0xE8B83A, "metal"), h=(0xA8761E, "metal"), l=(0xFFE89A, "metal"))
    rows = [(-3, 3), (-4.5, 4.5), (-5.5, 5.5), (-6, 6), (-6, 6), (-6, 6), (-6, 6), (-5.5, 5.5), (-4.5, 4.5), (-3, 3), (-1.5, 1.5)]
    k.plate(rows, "d", th=1, bulge=1.5).plate([(a + 1, b - 1) for a, b in rows if b > 1.5], "a", z=8.8, th=.8, bulge=1.5, top=13.5)
    k.ring(8, 8.4, 10.4, 2.8, .9, 1.2, "g", n=8).c(8, 8.4, 10.3, 4.6, 4.6, .8, "h").c(8, 8.4, 10.3, 4.6, 4.6, .8, "h", ("z", 45))
    k.c(8, 8.4, 10.9, 1.8, 1.8, .7, "l", ("z", 45)).c(8, 8.4, 11.1, .7, .7, .7, "d", ("z", 45))
    for x, y in ((3.6, 11.4), (12.6, 11), (4.4, 4.6), (11.6, 4.4)):
        k.c(x, y, 9.6, 1.4, 1.4, .5, "g", ("z", 22.5))
    return k


@item
def ring_scale(n):
    """A scale with a bright blue eye-ring on it, the warning mark of the beast that wore it."""
    k = _scale(n, 0x24506E, 0x16304A, 0x3A7A9A, 0x8AD8F0, keel=False)
    k.pal["g"] = (0x4AD0FF, "glow"); k.slot["g"] = (0, 8)
    k.ring(8, 8.6, 10.9, 2.7, .8, .9, "g", n=8, glow=True).c(8, 8.6, 10.8, 1.5, 1.5, .8, "g", ("z", 45), glow=True)
    k.box(5.6, 13.4, 7.4, 10.4, 14.2, 9, "r")
    return k


@item
def marble_scale(n):
    """A Marblewidow's scale: polished white stone, grey veins, cut like a floor tile that grew."""
    k = Kit(n, a=(0xE8E6E2, "stone"), d=(0xB4B2B0, "stone"), v=(0x6E6C74, "ink"), g=(0xD8B45A, "metal"))
    rows = [(-1, 1), (-2.5, 2.5), (-4, 4), (-5.5, 5.5), (-6.5, 6.5), (-5.5, 5.5), (-4, 4), (-2.5, 2.5), (-1, 1)]
    k.plate(rows, "d", th=1.4, bulge=1).plate([(a + 1, b - 1) if b > 1 else (a / 2, b / 2) for a, b in rows], "a", z=9.1, th=1, bulge=1.5)
    for x, y, h, a in ((5.6, 8.4, 3, 45), (7.2, 7, 2.6, -22.5), (9, 9, 3.4, 45), (10.6, 8.4, 2, -22.5), (8.2, 10.4, 1.8, 22.5)):
        k.c(x, y, 10.7, .4, h, 1, "v", ("z", a))
    for x, y in ((2.2, 8), (13.8, 8), (8, 12), (8, 4)):
        k.c(x, y, 9.4, 1, 1, .8, "g", ("z", 45))
    return k


@item
def nithrak_scale(n):
    """Nithrak's scale: near-black, big as a shield, violet rot shining through the cracks and a root still in it."""
    k = Kit(n, a=(0x2E2A3A, "chitin"), d=(0x1C1A26, "stone"), l=(0x5A5470, "chitin"), g=(0xA85AFF, "glow"), w=(0x6A4E36, "wood"))
    rows = [(-3, 3), (-5, 5), (-6, 6), (-6.5, 6.5), (-6.5, 6.5), (-6.5, 6.5), (-6, 6), (-6, 6), (-5, 5), (-4, 4), (-3, 3), (-1.5, 1.5)]
    k.plate(rows, "d", th=1.4, bulge=2.5).plate([(a + 1, b - 1) for a, b in rows if b > 1.5], lambda x, j: "l" if j in (2, 6) else "a", z=9.1, th=1, bulge=2.5, top=13.6)
    for x, y, h, a in ((8, 11, 3, 22.5), (7.4, 8.4, 3, -22.5), (8.6, 5.8, 3, 22.5), (5.6, 7.4, 2.6, 45), (10.4, 9.4, 2.6, 45), (10.6, 6, 2, -45)):
        k.c(x, y, 11.6 - abs(x - 8) * .3 - abs(y - 8) * .16, .5, h, 1.2, "g", ("z", a), glow=True)
    k.arc((2, 13.4, 9.4), (5, 9.6, 12), (4, 3, 10.4), .8, .4, "w", n=5).c(3.6, 8.6, 11, 1.8, .6, .6, "w", ("z", 45))
    return k


@item
def lanternray_wing(n):
    """A corner of a Lanternray's wing: midnight blue skin over thin struts, its amber lights still lit."""
    k = Kit(n, a=(0x24345E, "skin"), d=(0x16203E, "skin"), s=(0x4A5E8E, "bone"), g=(0xFFC84A, "glow"), w=(0xC8D0E0, "skin"))
    rows = [(-1, 6), (-2.5, 6.5), (-3.5, 6), (-4.5, 5.5), (-5, 5), (-5.5, 4), (-6, 3), (-6.5, 1), (-6.5, -2)]
    k.plate(rows, "w", z=7.5, th=.5, bulge=1.5).plate(rows, lambda x, j: "a" if (int(x + 9) + j) % 4 else "d", z=8, th=.6, bulge=1.5)
    for x0, x1, y1 in ((2.6, 7.6, 12.4), (3.4, 11, 12), (3.4, 13.4, 11)):
        k.tube([(x0, 4.4, 8.6), ((x0 + x1) / 2, (4 + y1) / 2 - .4, 9.8), (x1, y1, 8.8)], [.6, .5, .4], "s", step=.8)
    for x, y in ((5.6, 9), (8.2, 10.6), (10.6, 9.4), (7.2, 7), (9.4, 7.8), (12, 11.8)):
        k.c(x, y, 9.7, 1, 1, .9, "g", ("z", 45), glow=True)
    return k


@item
def chitin_plate(n):
    """An overlapping run of three spider plates, spines on the edge."""
    k = Kit(n, a=(0x4A3E5E, "chitin"), d=(0x2E263E, "chitin"), l=(0x7A6A9A, "chitin"), s=(0xB8A8C8, "bone"))
    for i, (y, w) in enumerate(((11.6, 5.6), (8.4, 4.8), (5.2, 3.6))):
        for x, z in ((0, 0), (-.62, -.7), (.62, -.7)):
            k.c(8 + x * w, y, 9.6 + z - i * .3, w * .8, 3.6, 1.6, "a" if x == 0 else "d", ("x", 22.5))
        k.c(8, y + 1.2, 10.2 - i * .3, w * .5, .8, 1, "l", ("x", 22.5))
        for s in (-1, 1):
            k.c(8 + s * w, y - 1, 8.6, 1.8, .7, .7, "s", ("z", -22.5 * s))
    k.c(8, 2.8, 8.8, 1.4, 2.4, 1, "s")
    return k


@item
def amberjaw_plate(n):
    """An amber ant's head plate: warm translucent browns, two jaw hooks and the sockets of its eyes."""
    k = Kit(n, a=(0xC8702A, "chitin"), d=(0x7A3A1A, "chitin"), g=(0xFFC04A, "glow"), i=(0x2E1A12, "ink"), t=(0x3E2014, "chitin"))
    k.ball(8, 9.4, 8, 5.4, 3.6, 3, lambda f: "d" if f < .3 else "a")
    k.box(3.4, 11, 9, 12.6, 12, 11, "a")
    for s in (-1, 1):
        k.c(8 + s * 3.2, 9.4, 10.6, 1.8, 1.8, 1, "i", ("z", 45)).c(8 + s * 1.2, 11.2, 11, 1.2, .6, .6, "g", glow=True)
        k.arc((8 + s * 3.4, 6.8, 9.4), (8 + s * 5.6, 3.6, 10), (8 + s * 1, 2.6, 10.4), 1, .4, "t", n=5, step=.8)
        k.c(8 + s * 5.4, 7, 8, 1.6, 2, 3, "d")
    k.box(7.7, 7, 10.8, 8.3, 12.4, 11.6, "d")
    return k


@item
def lantern_chitin(n):
    """A Lantern Crawler's shell: five dark ribs folded round a light that never went out."""
    k = Kit(n, a=(0x7A3E22, "chitin"), d=(0x4A2616, "chitin"), g=(0xFFE08A, "glow"), h=(0xFFA83A, "glow"))
    k.ball(8, 7.8, 8, 2.8, 3.4, 2.8, "h", glow=True).c(8, 8, 8, 2.6, 5, 6.2, "g", glow=True)
    for i, a in enumerate((0, 45, -45, 90, 22.5)):
        for s in (-1, 1):
            r = ("y", a if a != 90 else 0, (8, 8, 8))
            if a == 90:
                k.box(8 + s * 3.4 - .6, 5, 7, 8 + s * 3.4 + .6, 11, 9, "a").box(8 + s * 2 - .9, 10.6, 7.2, 8 + s * 2 + .9, 12.4, 8.8, "a")
            elif i < 3:
                k.box(7.2, 5, 8 + s * 3.4 - .6, 8.8, 11, 8 + s * 3.4 + .6, "a", r).box(7.3, 10.6, 8 + s * 2 - .9, 8.7, 12.4, 8 + s * 2 + .9, "d", r)
    k.c(8, 13, 8, 2.6, 1.4, 2.6, "d").c(8, 14, 8, 1.2, 1, 1.2, "a").c(8, 3.8, 8, 5.4, 1.4, 5.4, "d").c(8, 3, 8, 3, .8, 3, "a")
    return k


@item
def scalekin_shell(n):
    """A Scalekin's breast shell, cream plates in four quarters with a seam between."""
    k = Kit(n, a=(0xE4DCC0, "bone"), d=(0xA89C7A, "bone"), g=(0x6E8A5E, "scale"), s=(0x4A4636, "ink"))
    rows = [(-4, 4), (-5.5, 5.5), (-6, 6), (-6, 6), (-6, 6), (-5.5, 5.5), (-5, 5), (-4, 4), (-3, 3), (-1.5, 1.5)]
    k.plate(rows, "g", z=7.8, th=1, bulge=2).plate([(a + 1, b - 1) for a, b in rows if b > 1.5], lambda x, j: "a" if (x > 0) == (j < 4) else "d", z=8.8, th=1, bulge=2, top=12.6)
    k.box(7.8, 3.6, 10.4, 8.2, 12.6, 11.4, "s").box(3, 8.4, 9.2, 13, 8.8, 10.6, "s")
    for x, y in ((5.4, 10.6), (10.6, 10.6), (6, 6.6), (10, 6.6)):
        k.c(x, y, 10.6, 1.8, 1.4, .8, "a", ("z", 45))
    return k


@item
def pillarstone_plate(n):
    """A layered plate of Houzhan's pillar stone: grey, white and basalt bands, a vine holding it together."""
    k = Kit(n, a=(0x8E8C84, "stone"), b=(0xE2DCCC, "stone"), c=(0x4A4A50, "stone"), v=(0x5E8A3A, "leaf"))
    for i, (p, h, w) in enumerate((("c", 1.6, 10), ("a", 2.4, 11), ("b", 1.2, 10.4), ("a", 2.2, 11.4), ("c", 1.4, 10.6), ("b", 1, 10), ("a", 2, 9))):
        y = 2.2 + sum((1.6, 2.4, 1.2, 2.2, 1.4, 1, 2)[:i])
        k.box(8 - w / 2 + (i % 3) * .4, y, 6.4 + (i % 2) * .4, 8 + w / 2 - (i % 2) * .5, y + h, 9.8 - (i % 3) * .3, p)
    k.arc((3.4, 2.4, 10.2), (12, 6, 10.6), (6, 14, 10), .45, .35, "v", n=8, step=.8)
    for x, y, a in ((6.6, 4.4, 45), (9, 7, -22.5), (8, 10, 45), (6.4, 13, 0)):
        k.c(x, y, 10.6, 1.6, .9, .4, "v", ("z", a))
    return k


@item
def peat_crust_plate(n):
    """A crust of peat off a bog walker, cracked like dry mud, sprouting."""
    k = Kit(n, a=(0x4A3A26, "stone"), d=(0x2E2418, "stone"), w=(0x6A9A3E, "leaf"), o=(0xC8743A, "glow"), r=(0x7A6242, "wood"))
    for x, y, w, h, z in ((4.6, 10.6, 5, 4.4, 8.4), (10.6, 10.8, 5.6, 4, 8.8), (4.4, 6.2, 4.6, 3.4, 8.8), (8.6, 6.4, 3, 3.6, 9), (12, 6.6, 3, 3.6, 8.4), (7, 3.6, 6, 1.6, 8.4), (11.6, 3.8, 2.6, 1.4, 8.4)):
        k.c(x, y, z, w, h, 2.4, "a")
    k.box(2.4, 3, 6.8, 13.4, 13, 8.2, "d")
    for x, y in ((7.3, 9.8), (6.8, 5), (10.4, 7.4)):
        k.c(x, y, 8.6, .5, 2.2, .4, "o", glow=True)
    for x, a in ((4, 22.5), (5.4, 0), (10, -22.5), (11.4, 0)):
        k.box(x, 12.6, 8.6, x + .5, 15, 9.1, "w", ("z", a, (x, 12.6, 8.8)))
    k.c(9.6, 13.4, 9, 2.6, 1, 2, "w").tube([(3, 3.4, 9.6), (1.8, 2, 9.4)], [.5, .3], "r").tube([(9, 3, 9.4), (9.6, 1.4, 9)], [.5, .3], "r")
    return k


@item
def platehead_helm(n):
    """The Platehead's own skull shield: a low dome of bone with a bony crest and two small eye slots."""
    k = Kit(n, a=(0xA89E84, "bone"), d=(0x746A54, "bone"), l=(0xD0C8AC, "bone"), i=(0x1E1A18, "ink"), m=(0x5A6A4A, "skin"))
    k.ball(8, 7, 8, 5.8, 4.6, 5, lambda f: "d" if f < .4 else "a")
    k.box(2, 5, 3, 14, 6.6, 13.4, "l").box(3, 3.2, 4, 13, 5, 11.6, "d")
    for i in range(6):
        k.c(8, 11.4 - abs(i - 2) * .35, 11.6 - i * 1.7, 1.5, 1.6, 1.3, "l")
    for s in (-1, 1):
        k.c(8 + s * 2.6, 7.6, 12.8, 1.8, .9, .8, "i").c(8 + s * 2.6, 8.6, 12.6, 2.4, .8, 1.2, "l").c(8 + s * 5.8, 6, 7, 1.4, 2.4, 4, "m")
    return k


@item
def sentinel_crystal_plate(n):
    """Armour off a Riftbound Sentinel: a riveted dark plate split open by the crystal growing through."""
    k = Kit(n, a=(0x4A4858, "worn"), d=(0x2E2C3A, "metal"), r=(0x8A8898, "metal"), c=(0xA45AF4, "gem"), t=(0xE4C8FF, "gem"))
    k.box(2.4, 3.4, 6.6, 6.4, 12.6, 8.4, "a").box(9.8, 3.4, 6.6, 13.6, 12.6, 8.4, "a").box(6, 3.4, 6.2, 10, 5.4, 8.2, "a").box(5.6, 11, 6.2, 10.4, 13.2, 8.2, "a").box(5, 4, 5.8, 11, 12, 6.8, "d")
    for x0, y0, x1, y1 in ((2, 12, 14, 13), (2, 3, 14, 4), (2, 3.6, 3, 12.4), (13, 3.6, 14, 12.4)):
        k.box(x0, y0, 6.2, x1, y1, 9, "d")
    for x in (2.5, 13.5):
        for y in (3.5, 8, 12.5):
            k.c(x, y, 9.2, .8, .8, .6, "r")
    k.crystal(8, 4.6, 8.6, 9.6, 1.4, "c", "t").crystal(6.6, 5, 9, 5, .9, "c", "t", lean=("z", 22.5)).crystal(9.6, 5, 9, 6, .9, "c", "t", lean=("z", -22.5)).crystal(8, 6, 9, 5, .8, "c", "t", lean=("x", 45))
    return k


@item
def hollowcry_plate(n):
    """A Hollowcry's face plate: pale and blank, split down one side."""
    k = Kit(n, a=(0xD0CCC0, "bone"), d=(0x8E8A80, "bone"), i=(0x1C181C, "ink"), r=(0x8A2A2E, "flesh"))
    rows = [(-3.5, 3.5), (-5, 5), (-5.5, 5.5), (-5.5, 5.5), (-5.5, 5.5), (-5, 5), (-4.5, 4.5), (-4, 4), (-3, 3), (-1.5, 1.5)]
    k.plate(rows, "d", z=7.6, th=.8, bulge=2.5).plate(rows, "a", z=8.5, th=1, bulge=2.5)
    for x, y, h, a in ((9.6, 12, 2.4, 22.5), (9.2, 10, 2.4, -22.5), (9.9, 8, 2.4, 22.5), (9.4, 6, 2.2, -22.5)):
        k.c(x, y, 11 - abs(y - 8) * .2, .5, h, .8, "i", ("z", a))
    for i in range(5):
        k.box(5.4 + i * .9, 5.4, 10.4, 5.9 + i * .9, 6.8, 11.2, "i")
    k.c(5, 9.4, 10.5, 2, .7, .8, "i", ("z", -22.5)).c(3, 11.6, 9, 1.2, 2, 1, "r").c(11.4, 4.6, 9, 1.2, 1.6, 1, "r")
    return k


@item
def hollowcry_frill(n):
    """The frill round a Hollowcry's throat: red rows of quivering folds on a thin bone hoop."""
    k = Kit(n, a=(0xB82A36, "flesh"), d=(0x7A1822, "flesh"), l=(0xE8606A, "skin"), b=(0xD8D0BC, "bone"))
    for r in range(4):
        w = 6 - r * 1.2
        n_ = int(w * 1.6)
        for i in range(n_):
            x = 8 - w + (i + .5) * 2 * w / n_
            z = 8 + (i % 2) * 1 + 1.6 * (1 - ((x - 8) / 6.5) ** 2)
            k.c(x, 11.6 - r * 2.3, z, 2 * w / n_ + .1, 2.6, 1.2, ("a" if i % 2 else "d") if r % 2 else ("l" if i % 2 else "a"), ("x", 22.5))
    k.arc((2, 13.2, 8), (8, 12.6, 13), (14, 13.2, 8), .6, .6, "b", n=6, step=.8)
    return k


@item
def hollowcry_hook(n):
    """The bone hook a Hollowcry drags its prey by."""
    k = Kit(n, a=(0xE4DEC8, "bone"), d=(0xA49C84, "bone"), w=(0x8A2A2E, "wrap"), t=(0xFFFFF0, "bone"))
    k.tube([(4, 2, 8), (6, 7.6, 8), (7.4, 12, 8)], [1, .95, .9], lambda f: "d" if f < .1 else "a").arc((7.4, 12, 8), (9.4, 16, 8), (12.6, 10, 8), .9, .3, lambda f: "a" if f < .6 else "t", n=6, step=.8)
    for i in range(4):
        k.c(4.4 + i * .5, 3 + i * 1.3, 8, 2.5, .8, 2.5, "w", ("z", -22.5))
    k.c(11.4, 11.4, 8, 1.6, .5, .5, "t", ("z", -45)).c(3.8, 1.8, 8, 2, 1.2, 2, "d", ("z", -22.5))
    return k


@item
def snapper_jaw(n):
    """A Silt Snapper's lower jaw, teeth all round, seen from the front."""
    k = Kit(n, a=(0x8A8460, "bone"), d=(0x5A5640, "skin"), t=(0xF4EEDA, "bone"), g=(0xA85A54, "flesh"))
    for s in (-1, 1):
        k.tube([(8 + s * 5.4, 7, 3), (8 + s * 5, 6.6, 8), (8 + s * 2.4, 6.4, 12), (8, 6.4, 12.8)], [1.3, 1.3, 1.2, 1.2], "a").box(8 + s * 5.4 - 1, 7, 2, 8 + s * 5.4 + 1, 10.6, 4.4, "d")
        for i, (x, z, h) in enumerate(((5.2, 5, 2), (5.1, 7, 2.8), (4.6, 9, 2), (3.3, 10.8, 3.2), (1.6, 12.4, 2.2))):
            k.c(8 + s * x, 7.6 + h / 2, z, .9, h, .9, "t").c(8 + s * x, 7.8 + h, z, .5, .8, .5, "t")
        k.box(8 + s * 1, 6, 5, 8 + s * 4.2, 6.8, 11, "g")
    k.box(7, 5.8, 4, 9, 7, 11.6, "g")
    return k


@item
def snuffer_shell(n):
    """A Lampsnuffer's shell: a black dome that swallows light, with violet pores."""
    k = Kit(n, a=(0x2A2438, "chitin"), d=(0x18141F, "stone"), g=(0xA070F0, "glow"), l=(0x544A6E, "chitin"))
    k.ball(8, 6.4, 8, 6, 5.4, 5.6, lambda f: "d" if f < .35 else "a")
    k.box(1.8, 3.2, 3, 14.2, 4.6, 13, "l").box(3, 3, 1.8, 13, 4.4, 14.2, "l")
    for x, y, z in ((5, 7, 12.6), (8.4, 9, 12.2), (11, 6.4, 12.4), (12.9, 8, 9), (4.4, 10, 8.4), (3, 7, 6), (8, 11.8, 8), (10.6, 10.4, 6)):
        k.c(x, y, z, 1.2, 1.2, 1.2, "g", ("z", 45), glow=True)
    return k


@item
def barnacle_shell(n):
    """A cluster of four barnacles on a flake of hull wood, feathery feet still out of one."""
    k = Kit(n, a=(0x9A9C94, "bone"), d=(0x64685E, "stone"), i=(0x22262A, "ink"), w=(0x5A4634, "wood"), f=(0xC87A6A, "flesh"))
    k.box(2.4, 2.4, 4, 13.6, 4.4, 12, "w").box(1.6, 2.6, 5.4, 14.6, 4, 10, "w")
    for x, z, r, h in ((5.4, 8.8, 2.7, 5.6), (10.6, 7, 3, 7), (9.4, 10.8, 1.8, 3.6), (5.6, 5.4, 1.6, 3)):
        for i in range(4):
            q = r * (1 - i * .16)
            y = 4.2 + h * i / 4
            k.c(x, y + h / 8, z, 2 * q, h / 4 + .1, 1.3 * q, "a" if i % 2 else "d").c(x, y + h / 8, z, 1.3 * q, h / 4 + .1, 2 * q, "a")
        k.c(x, 4.2 + h, z, r * .7, .3, r * .7, "i")
    for a, x in ((22.5, 10), (0, 10.6), (-22.5, 11.2)):
        k.box(x - .2, 11, 6.8, x + .2, 14, 7.2, "f", ("z", a, (x, 11, 7)))
    return k


@item
def thornwalker_bark(n):
    """Living bark off a Thornwalker, split and mossy, armed with long thorns."""
    k = Kit(n, a=(0x5E4630, "wood"), d=(0x3A2A1E, "wood"), m=(0x4E7A3A, "leaf"), t=(0xC8B48A, "bone"), s=(0x9A7A4E, "wood"))
    for i in range(6):
        x = 3 + i * 2
        k.box(x - 1, 2.6 + (i * 7 % 3) * .6, 7.4 + 1.6 * math.sin(math.pi * (i + .5) / 6), x + 1, 13.6 - (i * 5 % 4) * .6, 9.4 + 1.6 * math.sin(math.pi * (i + .5) / 6), "a" if i % 2 else "d")
    k.box(3, 3.6, 6.8, 13, 12.6, 8, "s")
    for x, y, s in ((3, 10, -1), (12.8, 7, 1), (6, 6, -1), (10.6, 11, 1), (8, 8.4, 1)):
        k.c(x, y, 11.2, .9, .9, 2, "t").c(x + s * .3, y + .3, 12.6, .5, .5, 1.6, "t")
    for x, y, w, h in ((5, 11.6, 2.6, 2), (9, 4.4, 3, 1.8), (11.6, 9.4, 1.6, 2.4)):
        k.c(x, y, 10.7, w, h, 1, "m")
    return k


@item
def warboss_cleaver_shard(n):
    """A chunk of the Warboss's cleaver: thick dark iron, a chipped edge, red war paint, one rivet."""
    k = Kit(n, a=(0x5A5450, "worn"), d=(0x3A3634, "metal"), e=(0xB0AAA2, "metal"), p=(0xA83228, "skin"), b=(0xB08A44, "metal"))
    rows = [(1, 5), (-1, 5.5), (-3, 5.5), (-4, 5), (-4.5, 5), (-5, 4), (-5, 4), (-5.5, 3), (-5, 1), (-4, -1)]
    k.plate(rows, "a", th=2.2).plate([(a + 1, b - 1) for a, b in rows], "d", th=2.8)
    for j, (a, b) in enumerate(rows):
        k.box(8 + a - 1 - (j * 7 % 3) * .4, 12 - j, 7.5, 8 + a + .4, 13 - j, 8.5, "e")
    k.c(9.4, 9, 9.4, .9, 6, .5, "p", ("z", 22.5)).c(7.4, 7.6, 9.4, .9, 5, .5, "p", ("z", 22.5)).c(11.4, 10.8, 8, 1.6, 1.6, 3.6, "b", ("z", 45))
    return k


@item
def totem_shard(n):
    """A broken goblin totem: a scowling carved face, painted, snapped off above the brow."""
    k = Kit(n, a=(0x8A6238, "wood"), d=(0x54391F, "wood"), i=(0x1E140E, "ink"), g=(0x8AE85A, "glow"), r=(0xB0342A, "skin"), t=(0xE8DCC0, "bone"))
    k.box(3.6, 2.4, 5, 12.4, 11.6, 10.6, "a").box(3, 2, 4.6, 13, 3.6, 11, "d")
    for x, h in ((3.6, 2.2), (5.4, 3.2), (7.2, 1.4), (9, 2.6), (10.8, 1)):
        k.box(x, 11.6, 5.4, x + 1.7, 11.6 + h, 10.2, "d" if h > 2 else "a")
    for s in (-1, 1):
        k.c(8 + s * 2.3, 10.4, 11, 3.4, 1, 1, "d", ("z", 22.5 * s)).c(8 + s * 2.2, 9, 10.7, 1.8, 1.4, .4, "i").c(8 + s * 2.2, 9, 11, .8, .8, .4, "g", glow=True)
        k.c(8 + s * 5, 8, 8, 1.4, 3, 2.4, "a").c(8 + s * 3.4, 6.6, 10.8, 1.2, .8, .5, "r")
    k.box(7.2, 6.6, 10.4, 8.8, 9.6, 12.2, "d").box(4.8, 4, 10.4, 11.2, 6, 10.9, "i")
    for i in range(5):
        k.box(5.1 + i * 1.25, 5 if i % 2 else 4, 10.7, 5.9 + i * 1.25, 6 if i % 2 else 5.1, 11.3, "t")
    return k


@item
def hobgoblin_shield_boss(n):
    """The iron boss off a hobgoblin shield: ringed bronze, a dented dome and the torn wood behind."""
    k = Kit(n, a=(0x9A7238, "worn"), d=(0x6A4C24, "metal"), i=(0x7A7E86, "worn"), l=(0xB4B8C0, "metal"), w=(0x5A402A, "wood"))
    for x, w, h in ((3.6, 2.6, 9), (6.4, 2.6, 12), (9.2, 2.6, 11), (12, 2.4, 8)):
        k.box(x - w / 2, 8 - h / 2, 6.4, x + w / 2 - .2, 8 + h / 2, 7.6, "w")
    k.ring(8, 8, 8.2, 4.7, 1.4, 1.4, lambda i: "a" if i % 2 else "d", n=16)
    k.c(8, 8, 8.2, 8, 8, 1, "d").c(8, 8, 8.2, 8, 8, 1, "d", ("z", 45))
    for r, z in ((5.4, 9), (4.4, 10), (2.8, 10.8)):
        k.c(8, 8, z, r, r * .62, 1.2, "i").c(8, 8, z, r * .62, r, 1.2, "i")
    k.c(7.6, 8.4, 11.6, 1.4, 1.4, .8, "l")
    for i in range(8):
        a = i * .785 + .39
        k.c(8 + 4.7 * math.cos(a), 8 + 4.7 * math.sin(a), 9.1, .9, .9, .7, "l")
    return k


@item
def tideglass_helm(n):
    """A diver's helm of brass and tide glass: a round window, bolts and a breathing valve."""
    k = Kit(n, b=(0xA8926A, "metal"), d=(0x6E5E44, "worn"), g=(0x7ADCE8, "gem"), l=(0xD8FAFF, "glow"), c=(0x4A8A7A, "worn"))
    k.ball(8, 8.4, 8, 5.4, 5.2, 5, lambda f: "b" if f < .85 else "d")
    k.box(2.6, 2.2, 3, 13.4, 3.8, 13, "d").box(3.6, 3.6, 4, 12.4, 4.4, 12, "c")
    k.ring(8, 8.4, 12.8, 3.2, .9, 1.2, "d", n=8).c(8, 8.4, 12.5, 5, 5, .8, "g").c(8, 8.4, 12.5, 5, 5, .8, "g", ("z", 45)).c(7, 9.6, 13, 1.6, .7, .5, "l", ("z", 45), glow=True)
    for i in range(8):
        a = i * .785
        k.c(8 + 3.2 * math.cos(a), 8.4 + 3.2 * math.sin(a), 13.5, .7, .7, .6, "b")
    for s in (-1, 1):
        k.c(8 + s * 5.4, 8.4, 8, 1.2, 3.4, 3.4, "d").c(8 + s * 6, 8.4, 8, .8, 2.2, 2.2, "g")
    k.tube([(8, 13.4, 8), (8, 14.8, 7), (8, 14.6, 4.4)], [.9, .8, .8], "c", step=.8)
    return k


@item
def goblin_ear(n):
    """A long goblin ear: thick folded rim, pink inner folds, a bite out of the edge and a bone stud."""
    k = Kit(n, a=(0x6E8A4A, "skin"), d=(0x4C6432, "skin"), p=(0xB87A6A, "flesh"), q=(0x8E5248, "flesh"), b=(0xE4DAC0, "bone"), r=(0x7A2420, "flesh"))
    rows = [(5, 6.5), (3.5, 6.5), (1.5, 6), (-1, 5.5), (-3, 5), (-4, 4), (-5, 3.5), (-5.5, 2.5), (-5.5, 1), (-5, -.5), (-4.5, -1.5)]
    k.plate(rows, "d", th=1, z=7.4, bulge=0)
    k.plate([(a + 1, b - 1) for a, b in rows[2:-1]], lambda x, j: "q" if (j + int(x + 9)) % 4 == 0 else "p", z=8.2, th=.8, top=11.5)
    for j, (a, b) in enumerate(rows):
        y = 13 - j
        k.c(8 + a + .5, y, 8.6, 1.4, 1.1, 2.2, "a")
        if j not in (4, 5):
            k.c(8 + b - .5, y, 8.4, 1.2, 1.1, 1.6, "a")
    k.c(6.4, 7.4, 9.1, 4.6, .8, 1, "a", ("z", 45)).c(5, 6, 9.4, 1.6, 2, 1.2, "d").c(4.4, 2.2, 8, 3.8, 1.2, 2.4, "r").c(12.6, 9.8, 9.3, 1.2, 1.2, 1.2, "b", ("z", 45))
    return k


@item
def glasswing_fin(n):
    """A fin torn from Glasswing: ribbed ice-blue glass between spines, bright along the leading edge."""
    k = Kit(n, a=(0x6AC4E8, "gem"), r=(0xD8F6FF, "gem"), b=(0x2E7AA8, "gem"), g=(0xF4FFFF, "glow"), f=(0x5A7A8A, "flesh"))
    rows = [(5, 6.5), (3.5, 6.5), (2, 6), (.5, 6), (-1, 5.5), (-2.5, 5.5), (-3.5, 5), (-4.5, 4.5), (-5, 3.5), (-5.5, 2), (-5.5, 0), (-5, -2)]
    k.plate(rows, lambda x, j: "b" if int(x - j * .5 + 20) % 3 == 0 else "a", th=.7)
    for j, (a, b) in enumerate(rows):
        k.box(8 + a - .5, 13 - j, 7.2, 8 + a + .8, 14 - j, 8.8, "g" if j < 6 else "r", glow=j < 6)
    for x1, y1 in ((14, 9), (13, 6), (11, 4)):
        k.tube([(4, 3.6, 8), ((4 + x1) / 2 - .6, (4 + y1) / 2 + .8, 8), (x1, y1, 8)], [.6, .5, .35], "r", step=.8)
    k.ball(3.8, 2.8, 8, 2.2, 1.6, 1.8, "f")
    return k


@item
def world_serpent_fang(n):
    """A fang as long as an arm: old ivory in rings, venom still wet in the groove, a rag of gum at the root."""
    k = Kit(n, a=(0xDED6B8, "gem"), d=(0x96846A, "worn"), t=(0xFAF6E2, "gem"), v=(0xB4E63C, "glow"), g=(0x68223A, "flesh"), l=(0xA64658, "flesh"))
    k.tube([(3.4, 13.2, 8), (6.4, 12.0, 8), (9.2, 9.6, 8), (11.4, 6.2, 8), (12.8, 2.4, 8)], [2.5, 2.3, 1.8, 1.2, .5], "a", step=.8)
    k.tube([(12.6, 3.2, 8), (13.0, .8, 8)], [.6, .3], "t", step=.6)
    k.tube([(5.2, 11.0, 9.9), (8.0, 9.0, 9.7), (10.2, 5.9, 9.2), (12.0, 2.6, 8.6)], [.5, .5, .4, .3], "v", step=.7)
    k.ball(3.0, 13.4, 8, 2.9, 2.2, 2.9, "g").ball(1.8, 14.2, 9.2, 1.4, 1.2, 1.3, "l").ball(2.6, 11.6, 6.6, 1.2, 1.6, 1.1, "l")
    k.c(13.2, .2, 8, .8, .9, .8, "v", glow=True)
    return k


# ================================================================ glands, jellies, hearts and eyes

@item
def heart_of_the_maelstrom(n):
    """Charybdis' heart: a fist of dark muscle split open round a whirl of water that has not stopped turning."""
    k = Kit(n, a=(0x6C324E, "flesh"), d=(0x3A1830, "flesh"), l=(0xAC6274, "flesh"), w=(0x3E9CB4, "glow"), f=(0xDDF6F2, "glow"), g=(0xFF764A, "glow"), p=(0xB0928E, "flesh"))
    k.ball(8, 7, 7.4, 5.4, 5.6, 4.2, lambda f: "d" if f < .4 else "a").ball(4.4, 9.4, 7.8, 2.6, 2.8, 2.8, "l").ball(11.8, 9.2, 7.6, 2.4, 2.6, 2.6, "a")
    for j, (r, y) in enumerate(((3.7, 0), (2.7, .35), (1.7, .7))):
        for i in range(10):
            a = i * math.pi / 5 + j * .5
            if (i + j) % 5 == 4:
                continue
            k.c(8 + math.cos(a) * r, 7.2 + math.sin(a) * r, 11.4 + y, 1.5 - j * .2, 1.5 - j * .2, .9, "f" if (i + j) % 3 == 0 else "w", ("z", 45 if i % 2 else 0), glow=True)
    k.c(8, 7.2, 12.4, 1.2, 1.2, .8, "g", ("z", 45), glow=True)
    k.tube([(6.4, 11.6, 7.4), (6.0, 14, 7.2), (4.8, 15.4, 7.2)], [1.3, 1.1, .9], "p").tube([(9.6, 11.4, 7.4), (10.4, 13.6, 7.2), (12, 14.6, 7)], [1.2, 1, .8], "l")
    k.tube([(11.6, 3.6, 8.4), (13.2, 1.8, 8.6)], [.8, .4], "p", step=.6)
    return k


@item
def siren_plume(n):
    """A siren's flight feather: white, then sea teal, then ink; a pearl and a gold ring are tied to the quill."""
    k = _feather(n, 0xD6E0DE, 0x8AA4AC, 0xF6FAF8, 0xE8E4D8)
    k.pal["t"] = (0x28888C, "fur"); k.slot["t"] = (0, 8)
    k.pal["i"] = (0x20303E, "fur"); k.slot["i"] = (8, 8)
    k.pal["g"] = (0xDEB042, "metal"); k.slot["g"] = (16, 8)
    k.pal["p"] = (0xECE8F0, "bone"); k.slot["p"] = (24, 8)
    for i in range(6):
        f = .5 + i * .09
        x, y, w = 4.6 + 7.6 * f, 4 + 9 * f, 3 - i * .32
        for s in (-1, 1):
            k.c(x + s * w * .5, y - s * w * .35, 8 + .2 * s, w, 1.1, .8, "t" if i < 3 else "i", ("z", -22.5 if s > 0 else -45))
    k.c(4.2, 3.4, 8, 1.3, .7, 1.3, "g", ("z", -45)).ball(3.4, 5.4, 8.6, 1.0, 1.0, 1.0, "p")
    return k


@item
def ear_wax(n):
    """Two plugs of beeswax pressed into shape between finger and thumb; one still shows a cell of the comb."""
    k = Kit(n, a=(0xE2A43A, "flesh"), d=(0xA86A1C, "flesh"), l=(0xFFE08A, "flesh"))
    k.ball(5.2, 3.4, 8.4, 2.6, 3.0, 2.6, lambda f: "d" if f < .3 else "a").c(5.2, 7.0, 8.4, 2.0, 2.2, 2.0, "a").c(5.2, 8.3, 8.4, 1.4, .8, 1.4, "l")
    k.ball(11.2, 2.8, 7.4, 2.5, 2.5, 2.4, lambda f: "d" if f < .3 else "a").c(11.4, 5.8, 7.4, 1.8, 2.0, 1.8, "a", ("z", 22.5)).c(11.8, 7.0, 7.4, 1.2, .7, 1.2, "l", ("z", 22.5))
    for i in range(6):
        a = i * math.pi / 3
        k.c(5.2 + math.cos(a) * 1.2, 3.6 + math.sin(a) * 1.2, 10.9, .7, .7, .5, "d", ("z", 45 if i % 2 else 0))
    return k


@item
def sea_kings_tine(n):
    """One broken prong of the sea king's trident: gilt bronze going green, coral grown over the break."""
    k = Kit(n, a=(0xD8B050, "metal"), t=(0xFFF0B8, "metal"), d=(0x9A7432, "metal"), v=(0x3E9884, "worn"), c=(0xDC6258, "flesh"), l=(0xF89C88, "flesh"), w=(0x6AF0F4, "glow"))
    k.tube([(5, 2.4, 8), (6.4, 6.4, 8), (8.6, 10, 8), (11, 14.6, 8)], [1.5, 1.35, 1.1, .3], lambda f: "d" if f < .25 else "a" if f < .8 else "t")
    k.c(10.4, 10.4, 8, 3.2, .9, .9, "a", ("z", -22.5)).c(11.8, 9.6, 8, .8, 1.6, .8, "t")
    k.c(5.6, 5.4, 9.5, 1.1, 3.2, .4, "v", ("z", -22.5)).c(7.6, 8.6, 9.2, .8, 2.4, .5, "v", ("z", -22.5)).c(8.4, 9.6, 6.8, .6, 3, .4, "w", ("z", -22.5), glow=True)
    k.ball(4.8, 2.6, 8, 2.6, 1.7, 2.4, "c")
    for x, y, z, h in ((3, 3.6, 9.4, 2.6), (6.4, 3.4, 10, 2), (3.4, 3.4, 6.2, 2.2), (6.8, 2.8, 6.4, 1.6)):
        k.c(x, y + h / 2, z, .9, h, .9, "c", ("z", 22.5 if x < 5 else -22.5)).c(x - (.5 if x < 5 else -.5), y + h, z, 1.3, .8, 1.3, "l")
    return k


@item
def thunder_hammerhead(n):
    """The head of the thunderer's hammer, bound in bronze and cracked, with lightning still in the crack."""
    k = Kit(n, a=(0x7E8AA0, "metal"), d=(0x586274, "worn"), l=(0xB4C0D4, "metal"), b=(0xB48646, "metal"), w=(0x6A4A30, "wood"), g=(0xAEDCFF, "glow"))
    k.box(1.4, 6, 4.4, 14.6, 13, 11.6, "a").box(1, 6.8, 5.2, 1.4, 12.2, 10.8, "l").box(14.6, 6.8, 5.2, 15, 12.2, 10.8, "l")
    for x in (3, 11.4):
        k.box(x, 5.6, 4, x + 1.6, 13.4, 12, "b").box(x + .4, 5.2, 6.6, x + 1.2, 13.8, 9.4, "b")
    k.box(5.4, 13, 5.4, 10.6, 13.6, 10.6, "d").box(6.6, 1.6, 6.8, 9.4, 6, 9.2, "w").box(6.3, 4.6, 6.4, 9.7, 5.6, 9.6, "b").box(6.9, .8, 7, 8.4, 1.6, 8.6, "w")
    for x, y, w_, h, r in ((6, 11.6, .7, 2.6, 22.5), (7.2, 9.8, .7, 2.2, -45), (8.2, 8.2, .7, 2.6, 22.5), (9.4, 9.4, .5, 1.8, -45)):
        k.c(x, y, 11.7, w_, h, .5, "g", ("z", r), glow=True)
    k.c(8, 13.7, 8, .7, .5, 4, "g", ("y", 22.5), glow=True)
    return k


@item
def war_gods_spearhead(n):
    """A broad leaf of red bronze, notched on one edge, on a stub of its own shaft with a red rag round it."""
    k = Kit(n, a=(0xA8482E, "metal"), e=(0xF0C078, "metal"), d=(0x74281E, "worn"), w=(0x5E4030, "wood"), r=(0xB02A28, "wrap"), g=(0xFF7A3A, "glow"))
    for y, hw in ((6.2, 1.3), (7.4, 2.3), (8.6, 2.8), (9.8, 2.6), (11, 2.1), (12.2, 1.5), (13.4, .9), (14.5, .4)):
        k.c(8, y, 8, hw * 2, 1.25, .8, "a").c(8, y, 8, .9, 1.25, 1.6, "d")
        for s in (-1, 1):
            if (y, s) != (9.8, 1):
                k.c(8 + s * hw, y, 8, .7, 1.3, .5, "e")
    k.c(8, 10, 9, .4, 5, .3, "g", glow=True).c(8, 10, 7, .4, 5, .3, "g", glow=True)
    k.c(8, 5.2, 8, 2, 1.4, 2, "e").c(8, 2.8, 8, 1.4, 4, 1.4, "w").c(8, 4, 8, 2, 1, 2, "r")
    k.c(9.2, 2.6, 8.8, .9, 3, .4, "r", ("z", 22.5)).c(6.9, 2.9, 7.4, .8, 2.4, .4, "r", ("z", -22.5))
    return k


@item
def hels_half_mask(n):
    """The dead half of Hel's face: pale bone, a cold light in the socket, broken off down the middle."""
    k = Kit(n, a=(0xD2D6DC, "bone"), d=(0x8E929E, "bone"), t=(0xF2F4F8, "bone"), k=(0x1C1E2E, "chitin"), g=(0x9CB8FF, "glow"))
    rows = [(4.2, 8.4), (3.2, 9.4), (2.6, 8.8), (2.4, 9.6), (2.4, 9), (2.8, 9.6), (3.4, 8.8), (4, 9.4), (5, 8.6)]
    for i, (x0, x1) in enumerate(rows):
        y = 14 - i * 1.3
        z = 9 + min(i, 8 - i) * .28
        k.box(x0, y - 1.3, z - 1, x1, y, z, "a" if i % 3 else "t").box(x0 - .2, y - 1.3, z - 2.4, x0 + .8, y, z - .6, "d")
    k.box(4, 8.4, 9.7, 7.4, 10.8, 10.3, "k").box(5.2, 9.1, 10.2, 6.4, 10.1, 10.6, "g", glow=True)
    k.box(3.6, 10.8, 9.8, 7.8, 11.6, 10.8, "t").box(3.4, 7.2, 9.6, 6.8, 8.2, 10.6, "t").box(8, 7, 9.8, 9.2, 8.6, 10.4, "k")
    k.box(4.6, 4.6, 9.4, 8.8, 5.4, 10, "k")
    for i in range(4):
        k.box(4.8 + i, 5, 9.6, 5.4 + i, 6 if i % 2 else 5.8, 10.3, "t").box(4.8 + i, 4, 9.5, 5.4 + i, 4.9, 10.2, "d")
    k.c(8.2, 12.4, 10, .3, 2.4, .5, "d", ("z", 22.5)).c(3.6, 13.6, 8.2, 1.2, 1.4, 1.2, "d", ("z", 45))
    return k


@item
def acid_gland(n):
    """A tight, bright gland with a second lobe and a corroded valve on top."""
    k = Kit(n, a=(0x8EC83A, "flesh"), d=(0x5E8E22, "flesh"), l=(0xD4FF6A, "glow"), t=(0x7A5A3A, "flesh"), r=(0x4A6A1E, "worn"))
    k.ball(7.4, 6.4, 8, 4.4, 4.2, 4, lambda f: "d" if f < .35 else "a").ball(11, 8.4, 9, 2.4, 2.6, 2.4, "a")
    k.tube([(7.4, 10, 8), (7.4, 12.4, 8), (8.6, 14, 8)], [1.4, 1, .9], "t").c(8.8, 14.4, 8, 2.6, .8, 2.6, "r")
    for x, y, z, s in ((5.4, 8.4, 11.6, 1.4), (7.8, 6, 12, 1.8), (4.4, 5, 10.6, 1), (11.4, 9.6, 11.2, 1.1), (9.6, 3.8, 11, 1)):
        k.c(x, y, z, s, s, .8, "l", ("z", 45), glow=True)
    k.c(8.8, 13.2, 9.4, .5, 1.4, .5, "l", glow=True)
    return k


@item
def regrowth_gland(n):
    """The hydra's gland: split open, and already closing with new green shoots."""
    k = Kit(n, a=(0x8E2E34, "flesh"), d=(0x5E1A20, "flesh"), g=(0x7EC84A, "leaf"), l=(0xC8FF8A, "glow"), p=(0xD88A84, "skin"))
    k.ball(8, 6.6, 8, 5, 4, 4.4, lambda f: "d" if f < .35 else "a")
    k.c(8, 9.8, 10.2, 1.2, 3, 3.6, "p", ("x", 45)).c(8, 9.6, 10.6, .5, 2.6, 3.4, "l", ("x", 45), glow=True)
    for x, z, a, ax, h in ((6, 8, 22.5, "z", 4), (10, 8, -22.5, "z", 4.6), (8, 6.6, -22.5, "x", 5), (4.6, 7, 45, "z", 3)):
        k.box(x - .4, 9.4, z - .4, x + .4, 9.4 + h, z + .4, "g", (ax, a, (x, 9.4, z)))
        k.box(x - .7, 9.4 + h, z - .7, x + .7, 10.4 + h, z + .7, "l", (ax, a, (x, 9.4, z)), glow=True)
    for x, y in ((5, 6), (10.6, 5.4), (7.4, 4)):
        k.c(x, y, 12.1, 1.6, .5, .7, "p", ("z", 22.5))
    return k


@item
def spitbloom_sac(n):
    """A Spitbloom's acid sac: pink petals still wrapped round a glowing bladder."""
    k = Kit(n, a=(0xB06A92, "flesh"), d=(0x7A4064, "flesh"), g=(0x8AF0D8, "glow"), s=(0x4E7A3A, "leaf"), l=(0xE8A8C8, "skin"))
    k.ball(8, 7.6, 8, 3.6, 4, 3.6, "g", glow=True)
    for q, (dx, dz) in enumerate(((1, 0), (-1, 0), (0, 1), (0, -1))):
        for y, o, w, h, p in ((4.4, 3.2, 4.4, 3, "d"), (7.2, 4.2, 3.6, 3, "a"), (9.8, 3.8, 2.4, 2.6, "a"), (11.6, 3, 1.4, 1.4, "l")):
            k.c(8 + dx * o, y, 8 + dz * o, 1.2 if dx else w, h, 1.2 if dz else w, p)
    k.c(8, 3, 8, 6, 1.4, 6, "d").tube([(8, 2.4, 8), (8, .8, 8)], [1, .8], "s").c(8, 12.4, 8, 1.4, 2.6, 1.4, "s").c(8, 13.8, 8, .8, 1.4, .8, "s", ("z", 22.5))
    return k


@item
def heart_valve(n):
    """A living valve: three red leaflets on a gristle ring, still trying to close."""
    k = Kit(n, a=(0xC8283A, "flesh"), d=(0x861A28, "flesh"), l=(0xF0808A, "skin"), w=(0xE8D8C4, "bone"), g=(0xFF6A7A, "glow"))
    k.ring(8, 8.4, 8, 4.6, 1.6, 2.4, lambda i: "d" if i % 3 else "w", n=16)
    k.c(8, 6, 8.4, 5, 3.6, 1.2, "a", ("z", 45)).c(5.8, 9.6, 8.7, 4, 3.2, 1.2, "a", ("z", -22.5)).c(10.2, 9.6, 8.5, 4, 3.2, 1.2, "a", ("z", 22.5))
    for x, y, a in ((8, 10, 0), (6.6, 7.8, -45), (9.4, 7.8, 45)):
        k.c(x, y, 9.5, .5, 3.6, .5, "l", ("z", a))
    k.c(8, 8.6, 9.6, 1.2, 1.2, .8, "g", ("z", 45), glow=True)
    k.tube([(5, 12.4, 8), (4, 14.6, 7)], [1.3, 1.1], "a", step=.8).tube([(10.6, 12.6, 8), (12, 14.4, 8)], [1.1, .9], "d", step=.8).tube([(8, 4, 8), (8.6, 1.6, 8)], [1.2, .8], "d", step=.8)
    return k


@item
def bog_ooze(n):
    """A lump of bog slime with twigs, a bubble and half a leaf stuck in it."""
    k = _jelly(n, 0x5A6E3A, 0x3A4A24, 0x8AA05A)
    k.tube([(4, 9, 10), (10, 12.6, 9)], [.4, .3], "x", step=.8).c(10.6, 12.8, 9, 1.4, .4, 1, "y").c(4.4, 5, 12.6, 2, 1, .4, "y", ("z", 22.5))
    return k


def _jelly(n, a, d, l, x=(0x5A4030, "wood"), y=(0x8A7A3A, "leaf"), core=True, tall=1.0):
    k = Kit(n, d=(d, "skin"), x=x, y=y, l=(l, "gem"), a=(a, "jelly"))
    if core:
        k.ball(8, 6, 8, 2.6, 2.4 * tall, 2.4, "d").c(6, 8.4 * tall, 10, 1, 1, 1, "l").c(10.4, 5, 10, .7, .7, .7, "l")
    k.box(3, 2, 3.6, 13, 6.4 * tall, 12.6, "a").box(4, 6.4 * tall, 4.6, 12, 9.4 * tall, 11.8, "a").box(5.4, 9.4 * tall, 5.8, 10.4, 10.8 * tall, 10.4, "a")
    k.box(2, 1.6, 6, 14, 3, 11, "a")
    return k


@item
def brine_jelly(n):
    """Clear sea jelly packed with salt cubes."""
    k = _jelly(n, 0xBCE8E4, 0x7AB8B8, 0xFFFFFF, x=(0xF8F8F4, "stone"), y=(0xE8B8C0, "stone"))
    for x, y, z, s, a in ((5, 4.4, 10.4, 1.8, 22.5), (10.6, 8, 9, 1.6, 45), (8.4, 4, 11, 1.3, 0), (6.6, 11.4, 8, 2, 22.5), (12.2, 3.6, 9, 1.4, 45)):
        k.c(x, y, z, s, s, s, "x" if s > 1.5 else "y", ("y", a))
    return k


@item
def mana_gel(n):
    """Violet gel round a knot of raw mana."""
    k = _jelly(n, 0x8A5AE0, 0x4A2A9A, 0xE8D8FF, x=(0x7AE8FF, "glow"), y=(0xC89AFF, "gem"), core=False)
    k.crystal(8, 2.6, 8, 6.6, 1.5, "x").crystal(6.4, 3, 9, 4, .8, "y", lean=("z", 22.5)).crystal(9.8, 3, 7.6, 4.4, .8, "y", lean=("z", -22.5))
    for x, y, z in ((5, 11.6, 8), (10.8, 10.6, 7), (13, 7, 9)):
        k.c(x, y, z, .8, .8, .8, "x", ("z", 45), glow=True)
    return k


@item
def pale_jelly(n):
    """Pale flesh-jelly with a dark nucleus that seems to watch."""
    k = _jelly(n, 0xD8D0E8, 0x9A8AC0, 0xFFFFFF, x=(0x4A3A7A, "chitin"), y=(0xA898D0, "flesh"), core=False)
    k.ball(8, 5.8, 9, 2.4, 2.2, 2, "y").c(8, 6, 11, 1.8, 1.8, .8, "x", ("z", 45))
    for x, h in ((4, 2.4), (7, 1.4), (11, 2.8)):
        k.box(x, 1.6 - h * .4, 10, x + 1, 3, 13.4, "a")
    return k


@item
def puffbell_jelly(n):
    """The bell of a Puffbell: a pink dome with trailing threads."""
    k = Kit(n, d=(0xA84A7A, "skin"), g=(0xFFC8E4, "glow"), t=(0xE890B8, "flesh"), a=(0xE890C0, "jelly"))
    k.ball(8, 9.4, 8, 2, 1.8, 2, "g", glow=True)
    for q, (x, z) in enumerate(((4.4, 7), (6.4, 10.4), (8.4, 6), (10, 10), (11.8, 7.6), (8, 8.6))):
        k.tube([(x, 7, z), (x + .6, 4.4, z), (x - .4, 1.4 + (q % 3) * .8, z)], [.45, .4, .3], "t" if q % 2 else "d", step=1)
    for y, r, h in ((7, 5.4, 1.8), (8.8, 5, 1.8), (10.6, 4, 1.4), (12, 2.6, 1)):
        k.box(8 - r, y, 8 - r * .66, 8 + r, y + h, 8 + r * .66, "a").box(8 - r * .66, y, 8 - r, 8 + r * .66, y + h, 8 + r, "a")
    for i in range(8):
        a = i * .785
        k.c(8 + 5.2 * math.cos(a), 6.8, 8 + 5.2 * math.sin(a), 1.2, .9, 1.2, "d")
    return k


@item
def rime_slimeball(n):
    """A slime that froze in the middle of a splash: ice spikes all round a soft blue heart."""
    k = Kit(n, a=(0xA8E0F0, "gem"), d=(0x5AA8D0, "gem"), w=(0xF4FFFF, "stone"), g=(0xD0FFFF, "glow"))
    k.ball(8, 7.4, 8, 4, 3.8, 4, lambda f: "d" if f < .3 else "a").c(8, 11.2, 8, 5, .8, 5, "w")
    for ax, a in (("z", 22.5), ("z", -22.5), ("x", 22.5), ("x", -22.5), ("z", 45), ("z", -45)):
        k.box(7.3, 9, 7.3, 8.7, 13.4, 8.7, "a", (ax, a, (8, 6, 8))).box(7.7, 13.4, 7.7, 8.3, 14.6, 8.3, "w", (ax, a, (8, 6, 8)))
    for x, y in ((6, 7), (10, 6)):
        k.c(x, y, 12, 1.2, 1.2, .6, "g", ("z", 45), glow=True)
    k.box(5, 1.6, 7.4, 6, 4.4, 8.4, "w").box(9.6, 2, 8.6, 10.4, 4.4, 9.4, "w").box(7.4, 1, 6.4, 8.2, 4, 7.2, "w")
    return k


@item
def sulfur_core(n):
    """A Sulfur Slime's core: a hot ember locked in yellow crystal crust."""
    k = Kit(n, a=(0xE0A82A, "gem"), d=(0xA06A1A, "stone"), l=(0xFFE87A, "gem"), g=(0xFF7A2A, "glow"))
    k.ball(8, 7.8, 8, 3.6, 3.6, 3.6, "g", glow=True)
    for y in (4.6, 8, 11.2):
        for i in range(4):
            a = i * 1.571 + (.785 if y == 8 else 0)
            r = 3.6 if y == 8 else 2.6
            k.c(8 + r * math.cos(a), y, 8 + r * math.sin(a), 3.2, 2.7, 3.2, "a" if i % 2 else "d", ("y", 45 if y == 8 else 22.5))
    k.c(8, 12.8, 8, 2.8, 1.6, 2.8, "a", ("y", 45)).c(8, 3, 8, 3, 1.4, 3, "d", ("y", 45))
    for x, y, z, ax, a in ((4.6, 10, 10, "z", 45), (11.4, 9.4, 9.6, "z", -45), (8.4, 11, 11, "x", 45), (10, 6, 12, "x", 45)):
        k.c(x, y, z, 1, 3, 1, "l", (ax, a))
    return k


def _eye(n, white, iris, pupil, skin, slit=True, rim=None):
    k = Kit(n, w=(white, "flesh"), i=(iris, "gem"), p=(pupil, "ink"), s=(skin, "flesh"), l=(0xFFFFFF, "glow"), r=(rim or iris, "glow"))
    k.ball(8, 8, 7.6, 4.8, 4.8, 4.6, "w")
    k.c(8, 8, 12.2, 5.2, 3.4, 1.2, "i").c(8, 8, 12.2, 3.4, 5.2, 1.2, "i").c(8, 8, 12.5, 3.6, 3.6, 1, "r", ("z", 45), glow=True)
    k.c(8, 8, 12.9, 1 if slit else 2, 4 if slit else 2, .9, "p", None if slit else ("z", 45)).c(9.6, 9.6, 13.1, .9, .9, .5, "l", glow=True)
    k.tube([(8, 7.6, 3.4), (7.4, 6.4, 1.2), (6, 4.6, .4)], [1.2, .9, .6], "s", step=.8)
    return k


@item
def elder_hydra_eye(n):
    """The elder hydra's eye in its horned socket: yellow, slit, and never quite dead."""
    k = _eye(n, 0xC8B86A, 0xE8A81E, 0x14100A, 0x5A7A3A, rim=0xFFD84A)
    k.pal["h"] = (0x3A5230, "scale"); k.slot["h"] = (16, 8)
    k.pal["b"] = (0xC8C4A0, "bone"); k.slot["b"] = (24, 8)
    k.ring(8, 8, 9.6, 5.2, 1.6, 2.4, "h", n=16)
    for i, a in enumerate((60, 90, 120)):
        t = math.radians(a)
        k.c(8 + 6.6 * math.cos(t), 8 + 6.6 * math.sin(t), 9.6, .9, 2.2, .9, "b", ("z", (a - 90) / 30 * 22.5))
    return k


@item
def stalker_eye(n):
    """A tunnel stalker's eye: huge, teal, all pupil."""
    k = _eye(n, 0x2E9A8A, 0x5AE8C8, 0x06201C, 0x1E5A50, slit=False)
    k.ring(8, 8, 11.6, 3.7, .8, 1, "s", n=8)
    return k


@item
def snuffer_eye(n):
    """The Lampsnuffer's eye: a black ball with one violet line where light goes in and does not come out."""
    k = Kit(n, a=(0x241C34, "chitin"), d=(0x140F1E, "stone"), g=(0xC89AFF, "glow"), v=(0x7A4AC8, "gem"))
    k.ball(8, 8, 8, 5, 5, 5, lambda f: "d" if f < .4 else "a")
    k.c(8, 8, 8, 10.6, .8, 7, "g", glow=True).c(8, 8, 8, 7, .8, 10.6, "g", glow=True).c(8, 9, 8, 10.2, .8, 6.6, "v").c(8, 9, 8, 6.6, .8, 10.2, "v").c(8, 7, 8, 10.2, .8, 6.6, "v").c(8, 7, 8, 6.6, .8, 10.2, "v")
    k.c(8, 8, 13.2, 2, 2, .8, "g", ("z", 45), glow=True)
    for s in (-1, 1):
        k.c(8 + s * 3.4, 12, 9, 1, 3, 1, "a", ("z", -22.5 * s))
    return k


@item
def rootwalker_heart(n):
    """A Rootwalker's heart: green sap-light held in a cage of living roots."""
    return _heartwood(n, 0x7A5636, 0x4A3422, 0xA8FF9A, 0x6A9A3E, 0)


@item
def briar_heartwood(n):
    """Briarhold's heartwood: a slice of the trunk with a bright grain star, thorns still in the bark."""
    k = Kit(n, b=(0x3E2C20, "wood"), a=(0xC8A060, "wood"), l=(0xF0DC9A, "glow"), d=(0x8A6236, "wood"), t=(0xD8C8A0, "bone"))
    k.ring(8, 8, 8, 5, 2, 4, "b", n=16).c(8, 8, 8, 8.6, 6, 3.4, "a").c(8, 8, 8, 6, 8.6, 3.4, "a").c(8, 8, 8, 7.4, 7.4, 3.3, "a", ("z", 45))
    k.ring(8, 8, 9.9, 3, .6, .5, "d", n=8).c(8, 8, 9.9, 3.6, .8, .8, "l", glow=True).c(8, 8, 9.9, .8, 3.6, .8, "l", glow=True).c(8, 8, 10, 1.6, 1.6, 1, "l", ("z", 45), glow=True)
    for a in range(0, 360, 45):
        t = math.radians(a + 20)
        k.c(8 + 6.6 * math.cos(t), 8 + 6.6 * math.sin(t), 8.4, .8, .8, 2.4, "t", ("z", 45))
    return k


@item
def mossback_heartwood(n):
    """Old Mossback's heartwood: a great burl, moss on top, rings of pale wood in the cut face."""
    k = Kit(n, b=(0x6A5238, "wood"), a=(0xD8C49A, "wood"), d=(0xA88A5A, "wood"), m=(0x5E8A3A, "leaf"), l=(0x8AB84E, "leaf"), g=(0xFFE08A, "glow"))
    k.ball(8, 7, 7.4, 6, 4.8, 4.6, "b")
    k.c(8, 6.8, 11.8, 7.4, 4.8, 1, "a").c(8, 6.8, 11.8, 5, 7, 1, "a").c(8, 6.8, 12.1, 4.4, 2.8, 1, "d").c(8, 6.8, 12.1, 2.8, 4.4, 1, "d").c(8, 6.8, 12.5, 1.4, 1.4, .8, "g", ("z", 45), glow=True)
    k.box(3.6, 10.6, 4.4, 12.4, 12.2, 10.6, "m").box(5, 12, 5.4, 10.8, 13, 9.6, "l").box(2.2, 8, 5, 4, 11, 9, "m").c(12.6, 9.6, 9, 1.6, 2.6, 2, "l").c(6, 9.8, 11.4, 2, 1.8, 1.2, "m")
    return k


def _heartwood(n, a, d, g, m, _):
    k = Kit(n, a=(a, "wood"), d=(d, "wood"), g=(g, "glow"), m=(m, "leaf"))
    k.ball(8, 7.4, 8, 3, 3.6, 3, "g", glow=True)
    for q in range(6):
        t = q * 1.047
        c, s = math.cos(t), math.sin(t)
        k.tube([(8 + c, 12.4, 8 + s), (8 + 4.2 * c, 10, 8 + 4.2 * s), (8 + 4.4 * c, 6.4, 8 + 4.4 * s), (8 + 1.2 * c, 3, 8 + 1.2 * s)], [.8, .8, .8, .6], "a" if q % 2 else "d", step=1)
    k.ball(8, 13, 8, 2.4, 1.2, 2.4, "a").tube([(8, 3.4, 8), (8.6, 1, 8.4)], [1.1, .5], "d")
    for x, y, z in ((5, 14.4, 8), (10, 14.6, 8.6), (8, 14.8, 6.4)):
        k.c(x, y, z, 2.4, .5, 1.4, "m", ("z", 22.5 if x > 8 else -22.5))
    return k


@item
def mossback_amber(n):
    """Amber from Old Mossback: honey-gold, a fern frond and a gnat caught in it, bark still on the side."""
    return _amber(n, 0xE8A02E, 0xB06A1A, "moss")


@item
def queen_amber(n):
    """The ant queen's amber: cut square and clean, one larva curled inside."""
    return _amber(n, 0xF2A81E, 0xB8681A, "queen")


def _amber(n, a, d, kind):
    k = Kit(n, i=(0x3E2616, "ink"), f=(0x5A7A2E, "leaf"), w=(0xF4E4C0, "skin"), b=(0x5A402A, "wood"), l=(0xFFE89A, "gem"), d=(d, "gem"), a=(a, "jelly"))
    if kind == "moss":
        for q in range(5):
            k.c(6 + q * .9, 5.4 + q * .9, 8, 2.6 - q * .3, .5, .5, "f", ("z", -45)).c(6 + q * .9, 5.4 + q * .9, 8, .5, 2.6 - q * .3, .5, "f", ("z", -45))
        k.c(10, 5.6, 9, 1.6, .8, .8, "i", ("z", 22.5)).c(10, 6.6, 9, 2.2, .3, .8, "i")
        k.box(3, 4, 4.8, 13, 9.4, 11.6, "a").box(4.4, 9.4, 5.4, 11.8, 11.8, 11, "a").box(4.6, 2.4, 5.6, 11.4, 4, 10.6, "d").box(6, 11.8, 6.4, 10, 13, 10, "d")
        k.box(12.4, 4.4, 5.4, 13.8, 9.6, 10.8, "b").box(11.6, 9.4, 5.8, 12.8, 11.6, 10.4, "b").c(12.9, 10.4, 8, 2, .8, 4, "f")
    else:
        for t in range(6):
            q = t * .75
            k.c(8 + 1.6 * math.cos(q + 1), 8 + 1.6 * math.sin(q + 1), 8, 1.5 - t * .12, 1.5 - t * .12, 1.5 - t * .12, "w")
        for r, h in ((5.6, 2), (4.6, 5), (3.2, 8), (1.6, 11)):
            k.box(8 - r * .72, 8 - h / 2, 8 - r * .6, 8 + r * .72, 8 + h / 2, 8 + r * .6, "a", ("y", 45, (8, 8, 8)))
        k.c(8, 14, 8, 1.4, 1.2, 1.4, "l", ("y", 45)).c(8, 2, 8, 1.4, 1.2, 1.4, "d", ("y", 45))
    k.c(5.2, 10, 11.4, 1.8, .6, .5, "l", ("z", 45)).c(6, 8.6, 11.9, .8, .6, .4, "l", ("z", 45))
    return k


@item
def vow_ember(n):
    """What keeps a Vowless knight walking: a cold blue flame standing on a scrap of its armour."""
    k = Kit(n, a=(0x4AC8FF, "glow"), l=(0xE0FAFF, "glow"), d=(0x1E7AC8, "gem"), m=(0x5E6674, "worn"), b=(0x3E4552, "metal"))
    k.c(8, 3, 8, 8, 1.6, 6.4, "m", ("y", 22.5)).c(6, 4.2, 9, 4, 1.2, 3, "b", ("z", 22.5)).c(10.6, 4.2, 7.4, 3.4, 1.4, 3, "m", ("z", -22.5))
    for y, r, h, p in ((4.4, 2.8, 3, "d"), (6.4, 2.3, 3.4, "a"), (9, 1.6, 3, "a"), (11.6, .9, 2.2, "l")):
        k.c(8 + (y - 7) * .08, y + h / 2, 8, r * 1.6, h, r * 1.6, p, ("y", 45), glow=True)
    k.c(8, 7.4, 8, 2, 4, 5, "l", glow=True).c(5.4, 8.6, 8.6, 1, 2.6, 1, "a", ("z", 22.5), glow=True).c(10.8, 9.6, 7.6, .9, 2.4, .9, "a", ("z", -22.5), glow=True).c(5, 12, 8, .7, .7, .7, "l", ("z", 45), glow=True).c(10.6, 13, 8.4, .6, .6, .6, "l", ("z", 45), glow=True)
    return k


@item
def sky_river_pearl(n):
    """Rainmane's pearl: a storm-blue globe on golden cloud claws, flames of mane red round the top."""
    k = Kit(n, a=(0x7AA8E8, "gem"), d=(0x3A62B0, "gem"), l=(0xE8F6FF, "glow"), g=(0xE8B83A, "metal"), r=(0xE05A2A, "glow"), w=(0xF0F4FA, "cloth"))
    k.ball(8, 8.4, 8, 4.6, 4.6, 4.6, lambda f: "d" if f < .35 else "a")
    k.c(6.4, 10.4, 12.2, 1.8, .7, .8, "l", ("z", 45), glow=True).c(7.4, 9, 12.7, .8, .8, .5, "l", ("z", 45), glow=True)
    k.arc((3.4, 7, 10), (8, 5.4, 14), (12.8, 9, 10), .5, .4, "w", n=6, step=.8)
    k.c(8, 2.6, 8, 5.6, 1.4, 5.6, "g", ("y", 45)).c(8, 3.8, 8, 4, 1, 4, "g")
    for q in range(4):
        t = q * 1.571 + .785
        k.tube([(8 + 2.4 * math.cos(t), 3.4, 8 + 2.4 * math.sin(t)), (8 + 4.4 * math.cos(t), 5.4, 8 + 4.4 * math.sin(t)), (8 + 4.6 * math.cos(t), 7.8, 8 + 4.6 * math.sin(t))], [.8, .7, .4], "g", step=.8)
    for x, y, h, a in ((4, 11.4, 2.6, 22.5), (6, 12.8, 3, 22.5), (8.4, 13.4, 3, 0), (10.6, 12.6, 2.8, -22.5), (12.2, 11, 2.4, -22.5)):
        k.c(x, y, 7, 1, h, 1, "r", ("z", a), glow=True)
    return k


# ================================================================ plants and fungus

@item
def snapjaw_petal(n):
    """One jaw of a Snapjaw: a fleshy red petal with teeth down its edge."""
    k = Kit(n, a=(0xB8242E, "flesh"), d=(0x7A141E, "leaf"), t=(0xF4E8C8, "bone"), g=(0x5A8A3A, "leaf"), y=(0xF2D04A, "skin"))
    rows = [(-1, 1.5), (-2.5, 3), (-3.5, 4), (-4.5, 5), (-5, 5), (-5, 5), (-5, 4.5), (-4.5, 4), (-3.5, 3), (-2, 2)]
    k.plate(rows, "d", z=7, th=.8, bulge=-2).plate(rows, lambda x, j: "a" if (int(x + 9) * 2 + j * 3) % 7 else "y", z=7.9, th=.8, bulge=-2)
    for j, (a, b) in enumerate(rows[:-1]):
        y = 12.5 - j
        if j % 2 == 0:
            k.c(8 + a - .3, y, 8.6, .8, .8, 2.6, "t").c(8 + b + .3, y, 8.6, .8, .8, 2.6, "t")
    k.c(8, 13.6, 8.6, .8, .8, 2.6, "t").tube([(8, 3.4, 7), (7.4, 1, 6)], [1.1, .8], "g").c(5.4, 3, 7, 2.8, .6, 1.6, "g", ("z", 22.5))
    return k


@item
def rift_vine_tendril(n):
    """A coil of Rift Vine, violet-black, suckers inside the curl and light leaking from its buds."""
    k = Kit(n, a=(0x4A2A5E, "flesh"), d=(0x2A1838, "flesh"), l=(0x8A5AA8, "leaf"), g=(0xE07AFF, "glow"))
    k.tube([(4, 1.6, 8), (4.4, 6, 8), (4, 10, 8), (6.6, 13.2, 8), (10.6, 12.8, 8), (12.2, 10, 8), (10.4, 7.8, 8), (8.4, 9, 8)], [1.4, 1.3, 1.2, 1.1, .95, .8, .6, .35], lambda f: "d" if int(f * 22) % 3 == 0 else "a")
    for x, y in ((5.8, 5), (5.6, 7.4), (5.6, 9.6), (7.4, 11.6), (9.6, 11.4), (10.8, 10)):
        k.c(x, y, 8, .7, .7, .9, "l")
    for x, y, a in ((2.6, 7.6, 45), (3.6, 12, 45), (9, 14.6, -22.5), (13.4, 11.4, -45)):
        k.c(x, y, 8, 1, 1.8, 1, "l", ("z", a)).c(x, y + .3, 8, .7, .7, 1.4, "g", ("z", 45), glow=True)
    k.c(6, 3, 8.6, 2.4, .5, 1.4, "l", ("z", 22.5))
    return k


@item
def spore_mother_cap(n):
    """A piece of the Spore Mother's cap: a broad speckled dome over pale gills, spores hanging under it."""
    k = Kit(n, a=(0x7A3E4E, "skin"), d=(0x54283A, "skin"), w=(0xE8D8D0, "skin"), g=(0xB8F0A0, "glow"), l=(0xC8B0A4, "leaf"))
    for y, r, h, p in ((7, 6, 1.8, "d"), (8.8, 5.6, 1.8, "a"), (10.6, 4.4, 1.6, "a"), (12.2, 2.8, 1.2, "a")):
        k.box(8 - r, y, 8 - r * .62, 8 + r, y + h, 8 + r * .62, p).box(8 - r * .62, y, 8 - r, 8 + r * .62, y + h, 8 + r, p)
    for i in range(7):
        k.box(3.4 + i * 1.4, 5.8, 4.4 + abs(i - 3) * .6, 4 + i * 1.4, 7.2, 11.6 - abs(i - 3) * .6, "l")
    k.tube([(8, 6.6, 8), (8.4, 2, 8)], [1.8, 1.4], "w")
    for x, y, z, s in ((5, 10.4, 11.6, 1.6), (9, 11.6, 11.2, 1.4), (11.6, 9.6, 11, 1.4), (3, 9.4, 9, 1.2), (7, 13.4, 8.6, 1.4), (12.8, 10.6, 7, 1.2)):
        k.c(x, y, z, s, s * .8, s, "w")
    for x, y, z in ((3.6, 4.4, 9), (11.6, 4, 10), (6, 3, 11), (12.4, 5.4, 6)):
        k.c(x, y, z, .6, .6, .6, "g", ("z", 45), glow=True)
    return k


@item
def spore_crown(n):
    """The Spore Mother's trophy: a ring of root with seven little caps growing on it."""
    k = Kit(n, a=(0x8A5468, "skin"), d=(0x5E3848, "skin"), w=(0xE8D8D0, "skin"), r=(0x6A4A36, "wood"), g=(0xB8F0A0, "glow"))
    k.ring(8, 4.4, 8, 5, 1.4, 2, lambda i: "r", axis="y", n=16)
    for i in range(7):
        t = i * .8976 + 1.57
        x, z, h = 8 + 5 * math.cos(t), 8 + 5 * math.sin(t), (6, 3.4, 4.6, 3, 3, 4.6, 3.4)[i]
        k.c(x, 5 + h / 2, z, 1, h, 1, "w").c(x, 5 + h, z, 3, 1.2, 3, "a" if i % 2 == 0 else "d", ("y", 45)).c(x, 6 + h, z, 1.8, 1, 1.8, "a" if i % 2 == 0 else "d").c(x + .7, 5.6 + h, z + 1, .7, .6, .7, "w").c(x, 4.4 + h, z, 1.8, .4, 1.8, "g", glow=True)
    return k


@item
def blood_fibre(n):
    """A tied hank of dried blood grass."""
    k = Kit(n, a=(0xA82A2A, "fur"), d=(0x641618, "fur"), l=(0xD85A44, "fur"), w=(0xC8A87A, "wrap"))
    for i in range(16):
        t = i * 2.4
        r = .4 + 2.6 * i / 16
        x, z = 8 + r * math.cos(t), 8 + r * math.sin(t)
        a = 22.5 if math.cos(t) < 0 else -22.5
        k.box(x - .45, 7.4, z - .45, x + .45, 13 + (i % 3), z + .45, "adl"[i % 3], ("z", a if i > 6 else 0, (x, 7.4, z)))
        k.box(x - .45, 2 + (i % 4) * .5, z - .45, x + .45, 7.6, z + .45, "ada"[i % 3], ("z", -a if i > 6 else 0, (x, 7.4, z)))
    k.c(8, 7.4, 8, 6, 2, 6, "w").c(8, 7.4, 8, 5, 2, 5, "w", ("y", 45)).c(9.6, 7.4, 11.2, 1.6, 1.6, 1, "w", ("z", 45)).c(10.8, 5.4, 11.2, .6, 3.4, .6, "w", ("z", 22.5))
    return k


# ================================================================ pieces of weapons

@item
def dusk_edge(n):
    """A snapped length of Dusk Blade steel: black glass, one violet cutting line, bark at the break."""
    k = Kit(n, a=(0x2A2436, "metal"), d=(0x1A1624, "metal"), g=(0x9A5CFF, "glow"), b=(0x5A4838, "wood"), l=(0x5A5078, "gem"))
    for i in range(12):
        x, y = 3.4 + i * .8 + .02 * i * i * .8, 2.6 + i
        w = 1.9 if i < 9 else 1.9 - (i - 8) * .5
        k.box(x - w, y, 7.5, x + w, y + 1.1, 8.5, "a").box(x - w - .5, y, 7.1, x - w + .7, y + 1.1, 8.9, "d").box(x + w - .4, y, 7.75, x + w + .4, y + 1.1, 8.25, "g", glow=True)
        if i % 3 == 1:
            k.box(x - .4, y, 7.3, x + .3, y + 1.1, 8.7, "l")
    k.c(3.4, 2.4, 8, 4, 1.6, 2, "b", ("z", 22.5)).c(2.4, 1.6, 8, 1.2, 2, 1.4, "b", ("z", 22.5)).c(4.8, 1.8, 8, 1, 1.8, 1.2, "g", ("z", -22.5), glow=True)
    return k


@item
def heir_blade(n):
    """The heir's court sword, never drawn in anger: a slim bright curve, gold collar, white grip, red cord."""
    k = Kit(n, a=(0xE4E8EE, "metal"), e=(0xFFFFFF, "glow"), d=(0xA8B0BC, "metal"), g=(0xE2B84A, "metal"), w=(0xF0E8DC, "wrap"), r=(0xB8282E, "cloth"), b=(0x3A2620, "wood"))
    for i in range(12):
        x, y = 6.6 + i * .5 + .035 * i * i, 5.6 + i * .8
        w = .75 if i < 10 else .75 - (i - 9) * .25
        k.box(x - w, y, 7.6, x + w * .5, y + .9, 8.4, "a").box(x - w - .15, y, 7.45, x - w + .3, y + .9, 8.55, "d").box(x + w * .4, y, 7.8, x + w, y + .9, 8.2, "e", glow=True)
    k.c(6.2, 5.2, 8, 3.2, .8, 2.6, "g", ("z", -22.5)).c(6.4, 5.9, 8, 1.8, .7, 1.2, "g", ("z", -22.5))
    k.tube([(6, 4.8, 8), (4.2, 1.4, 8)], [.65, .6], "w", step=.7)
    for i in range(3):
        k.c(5.6 - i * .55, 3.9 - i, 8, 1.6, .4, 1.6, "b", ("z", -22.5))
    k.c(4, 1.2, 8, 1.6, .7, 1.6, "g", ("z", -22.5)).tube([(4, 1, 8.8), (2.8, 3, 9), (2.4, .4, 9)], [.25, .25, .25], "r", step=.7).c(2.4, .2, 9, .8, 1.4, .8, "r")
    return k


@item
def spoiled_blade(n):
    """A smith's ruined blade: warped in the quench, cracked, hot scale and rust still on it, no grip."""
    k = Kit(n, a=(0x5E5A5C, "worn"), d=(0x3A3638, "metal"), r=(0x8A4A2A, "worn"), g=(0xFF7A2A, "glow"), l=(0x9A989C, "metal"))
    for i in range(12):
        x = 4 + i * .72 + math.sin(i * .8) * .55
        y = 3 + i * .92
        w = 1.4 + .3 * math.sin(i * 2.1) if i < 10 else 1.4 - (i - 9) * .45
        k.box(x - w, y, 7.45, x + w, y + 1, 8.55, "r" if i % 4 == 2 else "a").box(x + w - .3, y, 7.7, x + w + .3 - (i % 3) * .15, y + 1, 8.3, "l")
        k.box(x - .3, y, 7.25, x + .3, y + 1, 8.75, "d" if i not in (4, 5, 8) else "g", glow=i in (4, 5, 8))
    k.c(7.8, 7.4, 8, 3.4, .4, 1.3, "g", ("z", 22.5), glow=True).tube([(4, 3, 8), (2.4, 1, 8)], [.6, .45], "d", step=.7).c(3.2, 2, 8, .5, .5, 1.4, "l")
    return k


@item
def sworn_blade_shard(n):
    """A shard of a Vowless sword: snapped at both ends, the vow engraved down the fuller in cold light."""
    k = Kit(n, a=(0x9AA4B2, "metal"), e=(0xDCE4EE, "metal"), d=(0x4E586A, "metal"), g=(0x6AE0FF, "glow"))
    rows = [(1, 2.6), (-.5, 3), (-2, 3), (-3, 3), (-3, 3), (-3, 3), (-3, 3), (-3, 3), (-3, 2.6), (-3, 1.4), (-2.6, 0), (-2.2, -1)]
    k.plate(rows, "a", th=1.2)
    for j, (a, b) in enumerate(rows):
        k.box(8 + a - .5, 13 - j, 7.7, 8 + a + .7, 14 - j, 8.3, "e")
        if b > 1.5:
            k.box(8 + b - .7, 13 - j, 7.7, 8 + b + .5, 14 - j, 8.3, "e")
        if 1 < j < 10:
            k.box(7.3, 13 - j, 7.2, 8.6, 14 - j, 8.8, "d")
    for y, w in ((11.4, .9), (10, .5), (8.6, .9), (7.2, .5), (5.8, .9)):
        k.c(7.95, y, 8.8, w, .9 if w < .6 else .4, .4, "g", glow=True).c(7.95, y, 7.2, w, .9 if w < .6 else .4, .4, "g", glow=True)
    k.c(11.4, 12.8, 8, 1, 1, .5, "e", ("z", 22.5)).c(4, 2.4, 8, .8, .8, .5, "g", ("z", 45), glow=True)
    return k


@item
def hobgoblin_spearhead(n):
    """A hobgoblin spearhead broken off with a hand's length of shaft and its red rag."""
    k = Kit(n, a=(0x8E9298, "worn"), e=(0xD0D4DA, "metal"), d=(0x54585E, "metal"), w=(0x5E4028, "wood"), r=(0x9A2A24, "cloth"), s=(0xB8A47A, "wrap"))
    for i in range(9):
        f = i / 8
        w = (1.2 + f * 6) if f < .25 else 2.7 * (1 - (f - .25) / .75) + .3
        y = 6.6 + i * .95
        k.box(8 - w, y, 7.6, 8 + w, y + 1, 8.4, "e").box(8 - w * .6, y, 7.2, 8 + w * .6, y + 1, 8.8, "a")
        if i < 7:
            k.box(7.6, y, 6.9, 8.4, y + 1, 9.1, "d")
    k.tube([(8, 6.8, 8), (8, 1.4, 8)], [.8, .8], "w").c(8, 6, 8, 2.6, 1.6, 2.6, "d").c(8, 4.4, 8, 2.1, .7, 2.1, "s").c(8, 3.4, 8, 2.1, .7, 2.1, "s")
    k.box(7.4, .6, 7.4, 8, 1.6, 8.6, "w").box(9, 1.6, 8.4, 9.4, 5, 9.6, "r").box(9.4, 2.6, 7.6, 9.8, 5.2, 8.6, "r")
    return k


@item
def rime_arrowhead(n):
    """A frost archer's arrowhead: clear blue ice knapped like flint, bound to a stub of white wood."""
    k = Kit(n, a=(0x9AD4F0, "gem"), d=(0x5A9CC8, "gem"), w=(0xF4FFFF, "gem"), s=(0xD8D0C4, "wood"), b=(0x6A7A8A, "wrap"))
    for i in range(10):
        f = i / 9
        w = 4.6 * (1 - f) ** .9 + .35
        y = 4.6 + i * 1.05
        k.box(8 - w, y, 7.6, 8 + w, y + 1.1, 8.4, "w" if i % 3 == 2 else "a").box(8 - w * .55, y, 6.9, 8 + w * .55, y + 1.1, 9.1, "d" if i % 2 else "a")
    for s in (-1, 1):
        k.c(8 + s * 4, 4, 8, 1.4, 2.4, .8, "w", ("z", 22.5 * s))
    k.tube([(8, 5, 8), (8, 1, 8)], [.8, .7], "s").c(8, 4, 8, 2.4, .7, 2.4, "b").c(8, 2.9, 8, 2.4, .7, 2.4, "b")
    return k


@item
def master_hammerhead(n):
    """The master smith's hammer head: a waisted block of black steel, bronze bands, one face still hot."""
    k = Kit(n, a=(0x4E4A54, "metal"), d=(0x322E38, "worn"), b=(0xC8843A, "metal"), g=(0xFF9A3A, "glow"), l=(0x8A8694, "metal"), h=(0x5A3E28, "wood"))
    k.box(5, 5.4, 5.6, 11, 11, 10.4, "a").box(2, 4.4, 4.8, 5.4, 12, 11.2, "a").box(10.6, 4.4, 4.8, 13.4, 12, 11.2, "a")
    k.box(1.4, 5, 5.4, 2.2, 11.4, 10.6, "l").box(13.2, 5, 5.4, 14, 11.4, 10.6, "g", glow=True)
    for x in (5.2, 10):
        k.box(x, 4.9, 5.2, x + .8, 11.5, 10.8, "b")
    k.box(6.6, 3, 6.6, 9.4, 13, 9.4, "d").box(7, 1.6, 7, 9, 5, 9, "h").box(7.2, 12.6, 7.2, 8.8, 13.8, 8.8, "h").c(8, 8.2, 10.6, 2.2, 2.2, .7, "b", ("z", 45)).c(8, 8.2, 10.9, 1, 1, .6, "g", ("z", 45), glow=True)
    for x in (3.4, 12.2):
        for y in (5.6, 10.8):
            k.c(x, y, 11.3, .8, .8, .5, "l")
    return k


@item
def judges_brush(n):
    """The dead judge's brush, tall as a spear in his hand: black lacquer, gold bands, wet red ink."""
    k = Kit(n, a=(0x1E1A22, "metal"), g=(0xD8AA42, "metal"), h=(0xE8E0D0, "fur"), r=(0xC0202A, "flesh"), l=(0xFF4A4A, "glow"), c=(0x8A2028, "cloth"))
    k.tube([(12.6, 14, 8), (6.8, 6.8, 8)], [.65, .8], "a", step=.7)
    for x, y in ((12.8, 14.2), (10.4, 11.3), (7.4, 7.6)):
        k.c(x, y, 8, 2, .9, 2, "g", ("z", -45))
    k.tube([(6.6, 6.6, 8), (5, 4.8, 8)], [1.2, 1.5], "h", step=.7).tube([(5, 4.8, 8), (3, 2.2, 8)], [1.5, .3], "r", step=.7)
    k.c(4.6, 4, 9.4, .5, 1.6, .5, "l", ("z", -45), glow=True).c(2.6, 1.4, 8, .6, 1, .6, "r")
    k.tube([(13, 14.6, 8), (14.2, 13, 8.4), (14, 9.8, 8.4)], [.25, .25, .25], "c", step=.8).c(14, 8.8, 8.4, .9, 2.2, .9, "c")
    return k


@item
def bronze_quill(n):
    """A bronze bird's quill: metal vanes cut like a file, sharp enough to nail a shield."""
    return _feather(n, 0x9A7040, 0x5E6A5A, 0xE0A050, 0xE8C890, metal=True)


@item
def hookwing_feather(n):
    """A Hookwing's flight feather, brown with blue bars, the hooked barb at its tip."""
    k = _feather(n, 0x6A5444, 0x3E6A9A, 0xC8A888, 0xE0D4BC)
    k.c(13.4, 14, 8, 1.6, .7, .7, "l", ("z", -45)).c(13.2, 13, 8, .6, 1.4, .6, "l")
    return k


@item
def snatchwing_feather(n):
    """A Snatchwing's feather: slate grey and silent, soft fringes on both sides."""
    return _feather(n, 0x5A5E68, 0x363A44, 0x9AA0AC, 0xC8CCD4, soft=True)


@item
def onestilt_plume(n):
    """The Onestilt's storm plume: ink blue, a red eye near the tip, a spark running up the shaft."""
    k = _feather(n, 0x1E2A48, 0x101A30, 0x3E5A8A, 0x9AD8FF, soft=True)
    k.pal["r"] = (0xE8483A, "glow"); k.slot["r"] = (0, 8)
    k.c(10.8, 11, 8.7, 1.8, 1.8, .6, "r", ("z", 45), glow=True).c(10.8, 11, 7.3, 1.8, 1.8, .6, "r", ("z", 45), glow=True)
    for t in (.2, .45, .62):
        k.c(3.4 + 8 * t, 2.6 + 10 * t, 8.7, .6, 1.4, .5, "r", ("z", -45), glow=True)
    return k


def _feather(n, a, d, l, q, metal=False, soft=False):
    m = "metal" if metal else "fur"
    k = Kit(n, a=(a, m), d=(d, m), l=(l, m), q=(q, "bone"))
    for i in range(12):
        f = i / 11
        x, y = 4.6 + 7.6 * f, 4 + 9 * f
        w = 2.8 * math.sin(math.pi * min(1, .18 + f * .8)) + .4
        for s in (-1, 1):
            ln = w * (1.15 if s < 0 else .85)
            k.c(x + s * ln * .5, y - s * ln * .35, 8 + .12 * s, ln, .95, .6, ("l" if i % 4 == 3 else "a") if s < 0 else ("d" if i % 3 else "a"), ("z", -22.5 if s > 0 else -45))
            if soft and i % 2:
                k.c(x + s * (ln + .2), y - s * ln * .7, 8, 1, .4, .4, "l", ("z", -45))
            if metal:
                k.c(x + s * ln, y - s * ln * .7, 8, .7, .7, .9, "l", ("z", 0))
    k.tube([(2.6, 1.6, 8), (8.4, 8.6, 8), (12.6, 13.6, 8)], [.5, .4, .25], "q", step=.7, flat=1.4)
    return k


@item
def bronze_quill_arrow(n):
    """An arrow fletched and tipped with bronze quill."""
    k = Kit(n, w=(0x7A5A3A, "wood"), b=(0xE0A050, "metal"), d=(0x8A6230, "metal"), g=(0x5E6A5A, "metal"), s=(0xD8C8A0, "wrap"))
    k.tube([(3.4, 3.4, 8), (11.4, 11.4, 8)], [.5, .5], "w", step=.7)
    k.c(12.6, 12.6, 8, 2.4, 2.4, .7, "b").c(12.6, 12.6, 8, 1.6, 1.6, 1.4, "d").c(13.8, 13.8, 8, 1, 1, .6, "b").c(11.2, 11.2, 8, 1.6, 1.6, 1.6, "s", ("z", 45))
    for i in range(3):
        c = 3.4 + i * 1.1
        k.c(c - .9, c + .9, 8, 2.2, .9, .4, "g" if i % 2 else "b", ("z", 0)).c(c + .9, c - .9, 8, .9, 2.2, .4, "b" if i % 2 else "g").c(c, c, 8, .8, .8, 3, "g", ("z", 45))
    k.c(2.4, 2.4, 8, 1.4, 1.4, 1.2, "d", ("z", 45))
    return k


# ================================================================ horns, bells and tools

@item
def captains_horn(n):
    """A hobgoblin captain's signal horn: cow horn, a brass mouth and rim."""
    k = Kit(n, a=(0xC89A6A, "bone"), d=(0x8A6240, "bone"), b=(0xC8964A, "metal"), i=(0x1E1410, "ink"))
    k.arc((13, 11, 8), (8, 3, 8), (2.6, 8.6, 8), .5, 2, lambda f: "d" if int(f * 9) % 3 == 0 else "a", n=8)
    k.c(2.4, 9.2, 8, 5, 1.4, 5, "b").c(2.4, 9.9, 8, 3.4, .3, 3.4, "i").c(13.2, 11.6, 8, 1.5, 1.6, 1.5, "b").c(9.4, 7, 8, 2, 1, 2.2, "b", ("z", 45))
    return k


@item
def captains_war_horn(n):
    """The war horn: the same horn bound in three brass bands, a red tassel and a strap to carry it."""
    k = Kit(n, a=(0xB8885A, "bone"), d=(0x7A5236, "bone"), b=(0xE0AC4A, "metal"), i=(0x1E1410, "ink"), r=(0xB8282A, "cloth"), s=(0x4E3222, "wrap"))
    k.arc((13.6, 11.4, 8), (8, 1.6, 8), (2.8, 8.2, 8), .6, 2.3, lambda f: "d" if int(f * 9) % 3 == 0 else "a", n=8)
    k.c(2.6, 9, 8, 5.8, 1.6, 5.8, "b").c(2.6, 9.9, 8, 4.2, .3, 4.2, "i").c(13.8, 12, 8, 1.8, 2, 1.8, "b")
    for x, y, s, a in ((4.6, 5.8, 4.4, -45), (7.6, 5, 3.6, 0), (10.6, 6.6, 2.8, 45)):
        k.c(x, y, 8, 1 if a == 0 else s, s if a == 0 else 1, s, "b", ("z", -a if a else 0))
    k.arc((4.6, 7.6, 8), (8.4, 15, 8), (12, 9, 8), .35, .35, "s", n=8, step=.7)
    for x, h in ((7, 3.4), (7.7, 4), (8.4, 3)):
        k.box(x, 3.2 - h, 7.7, x + .6, 3.4, 8.3, "r")
    k.c(7.7, 3.2, 8, 2.2, .8, 1.2, "b")
    return k


@item
def highcaller_horn(n):
    """The Highcaller's horn: a tall dark goat horn that stands on its own silver foot."""
    k = Kit(n, a=(0x6A4A38, "bone"), d=(0x402A20, "bone"), s=(0xC0C8D0, "metal"), i=(0x140E0C, "ink"), g=(0x9AD8FF, "glow"))
    k.arc((12.4, 4, 8), (3.4, 2, 8), (5, 13, 8), .7, 2, lambda f: "d" if int(f * 14) % 3 == 0 else "a", n=8)
    k.c(5, 13.4, 8, 5, 1, 5, "s").c(5, 13.9, 8, 3.4, .3, 3.4, "i").c(12.8, 4, 8, 1.4, 1.8, 1.8, "s").c(6, 5, 8, 4.6, .9, 4.4, "s", ("z", 45))
    k.c(5, 10, 10, 1, 1, .6, "g", ("z", 45), glow=True).c(5.4, 7.8, 10, .7, .7, .6, "g", ("z", 45), glow=True).c(4.6, 2.6, 8, 1, 2, 4, "s").c(8, 1.8, 8, 5, .8, 3, "s")
    return k


@item
def conductor_lamp(n):
    """A dead line's conductor lamp: green glass, wire guard, folding handle."""
    k = Kit(n, a=(0x3E4E4A, "metal"), d=(0x26322F, "worn"), g=(0xA8FFE0, "glow"), h=(0x5AE8B8, "gem"), b=(0x9A8A5A, "metal"))
    k.box(4, 1.6, 4, 12, 3.4, 12, "d").box(4.8, 3.4, 4.8, 11.2, 4.2, 11.2, "a").box(5.4, 4.2, 5.4, 10.6, 9.6, 10.6, "h", glow=True).box(6.6, 5, 5.2, 9.4, 8.6, 10.8, "g", glow=True).box(5.2, 5, 6.6, 10.8, 8.6, 9.4, "g", glow=True)
    for x in (4.8, 10.6):
        for z in (4.8, 10.6):
            k.box(x, 4, z, x + .6, 9.8, z + .6, "a")
    for y in (6, 7.8):
        k.box(4.7, y, 4.7, 11.3, y + .4, 5.2, "a").box(4.7, y, 10.8, 11.3, y + .4, 11.3, "a").box(4.7, y, 4.7, 5.2, y + .4, 11.3, "a").box(10.8, y, 4.7, 11.3, y + .4, 11.3, "a")
    k.box(4.4, 9.6, 4.4, 11.6, 10.6, 11.6, "d").box(5.6, 10.6, 5.6, 10.4, 11.8, 10.4, "a").box(7, 11.8, 7, 9, 12.6, 9, "b")
    k.tube([(4.4, 10, 8), (4.8, 14, 8), (11.2, 14, 8), (11.6, 10, 8)], [.35] * 4, "b", step=.7).c(8, 2.6, 12.1, 2.4, .9, .4, "b")
    return k


@item
def draft_brass(n):
    """A brass gear from the drafter's plans: ten teeth, spokes, its working numbers scratched on."""
    k = Kit(n, a=(0xD0A040, "metal"), d=(0x8A6422, "worn"), l=(0xF4D884, "metal"))
    k.ring(8, 8, 8, 4.2, 1.8, 2, "a", n=16)
    for i in range(8):
        t = i * .785
        k.c(8 + 5.9 * math.cos(t), 8 + 5.9 * math.sin(t), 8, 1.7, 1.7, 1.8, "l" if i % 2 else "a", ("z", 0 if i % 2 == 0 else 45))
    k.c(8, 8, 8, 8, 1, 1.4, "d").c(8, 8, 8, 1, 8, 1.4, "d").c(8, 8, 8, 3, 3, 2.6, "a", ("z", 45)).c(8, 8, 8, 1.4, 1.4, 3, "d")
    for x, y in ((5, 11), (11, 11.2), (11, 5)):
        k.c(x, y, 9.1, .9, .3, .3, "d", ("z", 45))
    return k


@item
def drafters_compass(n):
    """The drafter's compass: two steel legs on a brass hinge, one point, one stub of blue lead."""
    k = Kit(n, a=(0xC0C6D0, "metal"), d=(0x7A828E, "metal"), b=(0xD8A840, "metal"), p=(0x3A6AD0, "gem"), w=(0x8A5A34, "wood"))
    for s in (-1, 1):
        k.tube([(8 + s * .6, 12, 8), (8 + s * 2.6, 7, 8), (8 + s * 4, 3, 8)], [.8, .7, .5], "a" if s < 0 else "d", step=.8, flat=1.2)
    k.c(8, 12.4, 8, 3, 3, 2.6, "b", ("z", 45)).c(8, 12.4, 8, 1.2, 1.2, 3.2, "d").box(7.5, 14, 7.5, 8.5, 15.6, 8.5, "b").box(7.3, 15, 7.3, 8.7, 15.4, 8.7, "a")
    k.arc((5.6, 7.6, 8), (8, 6, 8), (10.4, 7.6, 8), .35, .35, "b", n=5, step=.7).c(8, 6.8, 8, .9, .9, 1.4, "b")
    k.box(3.6, 1, 7.8, 4, 3, 8.2, "a").c(12.1, 2.8, 8, 1.2, 2, 1.2, "w").box(11.9, 1, 7.7, 12.4, 2, 8.3, "p")
    return k



# ================================================================ crowns, masks and court things

@item
def fallen_crown(n):
    """The fallen king's crown: gold bent on one side, a spike missing, violet stones still set."""
    k = Kit(n, a=(0xE8B83A, "metal"), d=(0xA87A1E, "worn"), l=(0xFFE89A, "metal"), g=(0x8A5AF0, "gem"), r=(0x7A2434, "cloth"))
    k.ring(8, 5.4, 8, 5, 1, 3, lambda i: "a", axis="y", n=16).ring(8, 3.8, 8, 5.1, 1.3, .8, "d", axis="y", n=16).ring(8, 6.8, 8, 5.1, 1.3, .6, "l", axis="y", n=16)
    for i, h in enumerate((5.4, 3, 4.2, 3, 4.4, 3, 1, 3)):
        t = math.radians(90 + i * 45)
        x, z = 8 + 5 * math.cos(t), 8 + 5 * math.sin(t)
        k.c(x, 7 + h / 2, z, 1.3, h, 1.3, "a" if h > 1 else "d")
        if h > 2:
            k.c(x, 7.2 + h, z, 1.4, 1.4, 1.4, "l", ("z", 45) if i % 4 in (0,) else ("x", 45))
        if i % 2 == 0:
            k.c(x * 1.04 - .32, 5.4, z * 1.04 - .32, 1.4, 1.4, 1.4, "g", ("y", 45))
    k.box(4.6, 4, 4.6, 11.4, 6, 11.4, "r")
    return k


@item
def hoar_crown(n):
    """The Hoar Queen's crown: a frozen band with icicles standing up instead of points."""
    k = Kit(n, a=(0xD0E0EC, "metal"), d=(0x8AA4BC, "worn"), i=(0xA8E4FF, "gem"), w=(0xFFFFFF, "stone"), g=(0x7AD0FF, "glow"))
    k.ring(8, 4.6, 8, 5, 1, 2.4, "a", axis="y", n=16).ring(8, 3.4, 8, 5.1, 1.2, .7, "d", axis="y", n=16)
    for i, h in enumerate((8, 4, 5.6, 3.4, 4.6, 3.4, 5.6, 4)):
        t = math.radians(90 + i * 45)
        x, z = 8 + 5 * math.cos(t), 8 + 5 * math.sin(t)
        k.crystal(x, 5, z, h, .95, "i", "w")
        k.c(x, 5.9, z, 1.7, .8, 1.7, "w")
    k.c(8, 4.8, 13.7, 1.8, 1.8, .7, "g", ("z", 45), glow=True)
    for i in range(6):
        t = i * 1.047 + .5
        k.c(8 + 5.4 * math.cos(t), 2.6, 8 + 5.4 * math.sin(t), .5, 1.6, .5, "i")
    return k


@item
def pyre_crown(n):
    """The demon king's crown: a heavy gold band on dark iron, five flames for points and three red stones."""
    k = Kit(n, a=(0xE0A030, "metal"), d=(0x8A5A18, "worn"), l=(0xFFD878, "metal"), i=(0x3A2A2C, "metal"), g=(0xD8302A, "gem"),
            f=(0xFF8A28, "glow"), h=(0xFFE07A, "glow"))
    k.ring(8, 4.8, 8, 5, 1, 2.8, "a", axis="y", n=16).ring(8, 3.2, 8, 5.2, 1.4, .9, "i", axis="y", n=16).ring(8, 6.4, 8, 5.2, 1.3, .7, "l", axis="y", n=16)
    for i, h in enumerate((5.6, 2.2, 4.2, 2.2, 3.4, 2.2, 4.2, 2.2)):
        t = math.radians(90 + i * 45)
        x, z = 8 + 5 * math.cos(t), 8 + 5 * math.sin(t)
        k.c(x, 6.6 + h / 2, z, 1.5, h, 1.5, "a")
        if i % 2:
            k.c(x, 7 + h, z, 1.1, 1.1, 1.1, "d", ("y", 45))
        else:
            k.c(x, 7.2 + h, z, 1.8, 1.4, 1.8, "i")
            k.c(x, 8.9 + h, z, 1.4, 2.2, 1.4, "f", ("y", 45), glow=True).c(x, 10.4 + h, z, .7, 1.4, .7, "h", glow=True)
    for x, z in ((8, 13.4), (3.4, 10.4), (12.6, 10.4)):
        k.c(x, 4.9, z, 1.8, 1.8, 1.2, "g", ("z", 45))
    return k


@item
def toll_key(n):
    """The Tollkeeper's key: a barred round bow with an ember in it, a collared shank and two stepped teeth."""
    k = Kit(n, a=(0xC08A3C, "metal"), d=(0x7A5220, "worn"), l=(0xF0C878, "metal"), f=(0xFF8A28, "glow"))
    k.ring(8, 12, 8, 2.6, 1.1, 1.5, lambda i: "l" if i % 4 == 0 else "a", axis="z", n=8)
    k.c(8, 12, 8, 1.7, 1.7, 1.2, "f", ("z", 45), glow=True).c(8, 13.6, 8, .6, 1.8, .9, "d").c(8, 10.4, 8, .6, 1.6, .9, "d")
    k.c(8, 15.2, 8, 1.4, 1, 1.9, "l").c(8, 8.6, 8, 2.6, .9, 2.4, "l").c(8, 7.7, 8, 1.9, .9, 1.9, "d")
    k.box(7.3, .8, 7.3, 8.7, 7.4, 8.7, "a").c(8, 5.4, 8, 1.9, .6, 1.9, "d").c(8, .8, 8, 1.8, .8, 1.8, "l")
    k.box(8.6, 1.4, 7.5, 11.4, 2.5, 8.5, "a").box(10.5, 2.5, 7.5, 11.4, 3.3, 8.5, "a")
    k.box(8.6, 3.5, 7.5, 10.6, 4.5, 8.5, "a").box(9.8, 2.8, 7.6, 10.4, 3.5, 8.4, "d")
    return k


@item
def stone_circlet(n):
    """A plain stone circlet, one notch, one worn rune."""
    k = Kit(n, a=(0xD8D0C4, "stone"), d=(0x9A9084, "stone"), g=(0x8AD8F0, "glow"), m=(0x7A9A5A, "leaf"))
    k.ring(8, 7.4, 8, 5, 1.6, 2, lambda i: "a" if i % 3 else "d", axis="y", n=16)
    k.c(8, 8, 13, 2.8, 3.2, 1.8, "a", ("z", 45)).c(8, 8, 14, 1.4, 1.4, .6, "g", ("z", 45), glow=True)
    for x, z in ((3.2, 9.6), (12.6, 6)):
        k.c(x, 8.6, z, 1.8, .7, 1.8, "m")
    for s in (-1, 1):
        k.c(8 + s * 3, 7.6, 12.4, .5, 1.2, 1.6, "d")
    return k


@item
def maestra_mask(n):
    """The Maestra's stage mask: white lacquer, painted red smile, a blue tear, gold brow."""
    k = _mask(n, 0xF4EEE4, 0xC8BEB0)
    k.pal.update(r=(0xC8283A, "skin"), b=(0x4A9AE8, "glow"), g=(0xE2B84A, "metal"))
    for i, q in enumerate("rbg"):
        k.slot[q] = ((i + 3) % 4 * 8, (i + 3) // 4 * 8)
    for s in (-1, 1):
        k.c(8 + s * 2.4, 9.4, 11.2, 2.2, 1.2, .8, "i", ("z", -22.5 * s)).c(8 + s * 2.6, 11, 11, 2.8, .5, .8, "r", ("z", -22.5 * s)).c(8 + s * 2.4, 5, 11, 2, .8, .8, "r", ("z", 22.5 * s)).c(8 + s * 4, 7, 10.2, 1.4, 1.4, .6, "r", ("z", 45))
    k.c(8, 4.6, 11.4, 2.6, .8, .8, "r").box(7.5, 6.4, 10.8, 8.5, 9.6, 12, "a").c(10.4, 7.6, 11.1, .7, 1.8, .7, "b", glow=True)
    k.arc((3, 12.4, 8.6), (8, 15, 12), (13, 12.4, 8.6), .6, .6, "g", n=6, step=.7).c(8, 13.6, 10.6, 1.6, 1.6, .8, "g", ("z", 45))
    return k


def _mask(n, a, d):
    k = Kit(n, a=(a, "skin"), d=(d, "skin"), i=(0x1A141A, "ink"))
    rows = [(-3, 3), (-4.5, 4.5), (-5, 5), (-5, 5), (-5, 5), (-5, 5), (-4.5, 4.5), (-4.5, 4.5), (-4, 4), (-3, 3), (-1.5, 1.5)]
    k.plate(rows, "d", z=7.6, th=.8, bulge=2.5).plate(rows, "a", z=8.4, th=1, bulge=2.5)
    return k


@item
def widows_mask(n):
    """The Marblewidow's mask: cracked marble, eight small dark eyes, silver thread at the temples."""
    k = _mask(n, 0xDCDAD6, 0x9A98A0)
    k.pal["s"] = (0xE8F0F8, "wrap"); k.slot["s"] = (24, 0)
    k.pal["g"] = (0xC83A5A, "glow"); k.slot["g"] = (0, 8)
    for s in (-1, 1):
        for x, y, w in ((2.4, 9, 1.8), (1.2, 11, 1.1), (3.6, 10.8, 1), (3.8, 7.6, .9)):
            k.c(8 + s * x, y, 11.3 - x * .25, w, w, .8, "i", ("z", 45))
        k.c(8 + s * 2.4, 9, 11.4, .6, .6, .6, "g", glow=True).tube([(8 + s * 4.8, 10, 8.6), (8 + s * 6, 6, 8.4), (8 + s * 5.6, 2, 8.6)], [.3, .3, .3], "s", step=.8)
    for x, y, h, a in ((7.4, 6, 2.4, 22.5), (8.2, 4.4, 2, -22.5), (9.4, 12.2, 2, -45)):
        k.c(x, y, 11, .4, h, .8, "i", ("z", a))
    return k


@item
def kings_seal(n):
    """The Walled King's seal: a heavy gold stamp with a gatehouse for a handle and a blue stone."""
    k = Kit(n, a=(0xE0AC34, "metal"), d=(0x9A701C, "worn"), l=(0xFFE490, "metal"), g=(0x4AB0F0, "gem"), r=(0xA8242E, "skin"))
    k.box(3, 1.6, 4, 13, 3.6, 12, "a").box(3.6, 1, 4.6, 12.4, 1.8, 11.4, "r").box(4, 3.6, 5, 12, 4.6, 11, "d").box(5, 4.6, 5.8, 11, 11, 10.2, "a")
    k.box(4.4, 10.6, 5.4, 11.6, 11.8, 10.6, "l")
    for x in (4.4, 7.2, 10):
        k.box(x, 11.8, 5.4, x + 1.6, 13.4, 10.6, "a")
    k.c(8, 7.8, 10.2, 3, 3, .8, "d", ("z", 45)).c(8, 7.8, 10.6, 2, 2, .8, "g", ("z", 45))
    for x in (5.2, 10.2):
        k.box(x, 5, 9.8, x + .6, 10.4, 10.7, "l")
    k.c(8, 14, 8, 1.4, 1.6, 1.4, "l", ("y", 45))
    return k


@item
def hollow_signet(n):
    """A bailiff's signet: a heavy ring whose seal face is an empty hole."""
    k = Kit(n, a=(0x9A7A4E, "metal"), d=(0x5E4628, "worn"), l=(0xD8B47A, "metal"), i=(0x100C0E, "ink"), g=(0xA8FFE8, "glow"))
    k.ring(8, 5.8, 8, 3.8, 1.5, 3, lambda i: "a" if i % 4 else "d", n=16)
    k.box(4.4, 9.4, 4.8, 11.6, 11.4, 11.2, "a").box(4, 11, 4.4, 12, 12.2, 11.6, "l").box(5.4, 12.1, 5.8, 10.6, 12.5, 10.2, "i").box(4.8, 12, 5.2, 11.2, 12.7, 5.9, "d").box(4.8, 12, 10.1, 11.2, 12.7, 10.8, "d").box(4.8, 12, 5.2, 5.6, 12.7, 10.8, "d").box(10.4, 12, 5.2, 11.2, 12.7, 10.8, "d")
    k.c(8, 12.7, 8, 1.2, .4, 1.2, "g", ("y", 45), glow=True)
    for s in (-1, 1):
        k.c(8 + s * 3.4, 9, 8, 1.4, 1.6, 4, "d", ("z", 22.5 * s))
    return k


@item
def gilt_shard(n):
    """A piece broken off a gilded wall: gold leaf over green-veined plaster."""
    k = Kit(n, a=(0xE8B434, "metal"), d=(0x9A7020, "worn"), p=(0xC8C4B0, "stone"), g=(0x3A7A5A, "gem"))
    rows = [(-1, .5), (-2, 1.5), (-3, 2.5), (-4, 3), (-4.5, 4), (-5, 5), (-5.5, 5.5), (-5, 6), (-4, 5)]
    k.plate(rows, "p", z=7.2, th=1.6).plate(rows, lambda x, j: "a" if (int(x * 2 + 20) * j) % 9 else "d", z=8.5, th=1)
    k.arc((4.6, 6, 9.4), (8, 7.6, 9.6), (7.4, 11, 9.4), .5, .4, "g", n=5, step=.7).ring(9.6, 6.2, 9.2, 1.8, .6, .7, "g", n=8).c(9.6, 6.2, 9.2, 1, 1, .8, "a", ("z", 45))
    return k


@item
def crimson_crest(n):
    """The fan crest off a crimson helm: stiff red plumes in a gold foot."""
    k = Kit(n, a=(0xC8242E, "fur"), d=(0x84141E, "fur"), g=(0xE2B040, "metal"), l=(0xF0606A, "fur"))
    for i in range(9):
        a = i * 22.5
        t = math.radians(a)
        near = round(a / 90) * 90
        r = max(-45, min(45, a - near)) if a not in (45, 135) else 45 if a == 45 else -45
        for rr, w, p in ((3.4, 1.7, "d"), (5.4, 2.2, "a"), (7, 1.8, "l" if i % 2 else "a")):
            x, y = 8 + rr * math.cos(t), 4.6 + rr * math.sin(t)
            horizontal = near in (0, 180)
            k.c(x, y, 8 + (i % 2) * .5 - .25, 2.6 if horizontal else w, w if horizontal else 2.6, 1.2, p, ("z", r))
    k.c(8, 4, 8, 5.6, 2, 2.6, "g").c(8, 2.6, 8, 3.4, 1.4, 2, "g").c(8, 4.4, 9.5, 1.6, 1.6, .7, "l", ("z", 45))
    return k


@item
def reaper_tassel(n):
    """A reaper's hat tassel: black silk in a gold cap, a blue mourning bead."""
    k = Kit(n, a=(0x1E1A24, "fur"), d=(0x342E3E, "fur"), g=(0xC8A04A, "metal"), b=(0x5AA8E8, "glow"), c=(0x2E2838, "wrap"))
    k.tube([(8, 15.6, 8), (8, 13, 8)], [.35, .35], "c", step=.7).c(8, 12.4, 8, 2.4, 2.4, 2.4, "b", ("y", 45), glow=True).c(8, 10.4, 8, 3.4, 1.4, 3.4, "g").c(8, 9.4, 8, 4.4, .8, 4.4, "g")
    for i in range(4):
        for j in range(4):
            k.box(5.9 + i * 1.1, 1.4 + (i * 3 + j * 5) % 4 * .7, 5.9 + j * 1.1, 6.9 + i * 1.1, 9.2, 6.9 + j * 1.1, "a" if (i + j) % 3 else "d")
    k.c(8, 7.6, 8, 4.9, .6, 4.9, "g")
    return k


@item
def puppet_string(n):
    """A puppeteer's cross with four cut strings, one still holding a wooden hand."""
    k = Kit(n, w=(0xA8703C, "wood"), d=(0x6E4622, "wood"), s=(0xF0ECE4, "wrap"), h=(0xD8B48A, "wood"), b=(0xC8A050, "metal"))
    k.box(2, 12.6, 7.2, 14, 14, 8.8, "w").box(7.2, 12.4, 3, 8.8, 13.8, 13, "d").c(8, 13.4, 8, 2.4, 2.2, 2.4, "b")
    for x, z, e in ((2.8, 8, 6), (13.2, 8, 3), (8, 3.6, 8), (8, 12.4, 6.6)):
        k.box(x - .5, 12.2, z - .5, x + .5, 14.3, z + .5, "b").tube([(x, 12.4, z), (x + .5, (12 + e) / 2, z), (x - .1, e, z)], [.2, .2, .2], "s", step=1)
    k.c(13.1, 2.4, 8, 1.8, 1.8, 1.2, "h")
    for i in range(3):
        k.box(12.3 + i * .6, .6, 7.7, 12.7 + i * .6, 1.6, 8.3, "h")
    k.c(12, 2.6, 8, .7, 1.2, .7, "h", ("z", 45))
    return k


# ================================================================ cloth, silk, wraps and powders

def _cloth(n, a, d, l, trim):
    """A folded square of cloth: three layers slipping over each other, one corner turned back."""
    k = Kit(n, a=(a, "cloth"), d=(d, "cloth"), l=(l, "cloth"), t=(trim, "metal"))
    k.box(2.4, 3, 4, 13.4, 4.6, 12.4, "d").box(2, 4.4, 3.6, 13, 6, 12, "a").box(3, 5.8, 4.4, 13.6, 7.4, 12.6, "a").box(2.6, 4.8, 12, 12.6, 5.4, 12.5, "t").box(3.4, 6.2, 12.5, 13.2, 6.8, 13, "t")
    k.box(3.4, 7.4, 5, 9, 8.2, 12, "l").c(9.6, 8, 8.6, 3, .8, 6.8, "l", ("z", -22.5))
    return k


@item
def dusk_cloth(n):
    """Duskborn cloth: violet-black, folded, a silver thread in the hem."""
    k = _cloth(n, 0x4A2E6E, 0x2E1C48, 0x6E4A9A, 0xC8B8E8)
    for x, z, h in ((4, 12.4, 2.4), (6, 12.6, 1.6), (9.4, 12.4, 2.8), (12, 12.5, 1.8)):
        k.box(x, 3.4 - h * .5, z, x + 1.2, 4.4, z + .4, "d")
    for x, z in ((5, 7), (7, 10)):
        k.c(x, 8.3, z, .8, .3, .8, "t", ("y", 45))
    return k


@item
def grave_wrap(n):
    """A grave wrap, half unrolled: grey linen with old writing along it."""
    k = Kit(n, a=(0x7A7E84, "cloth"), d=(0x54585E, "cloth"), l=(0xA4A8AC, "cloth"), i=(0x2A2A32, "ink"))
    for r, p in ((3.6, "a"), (2.4, "d"), (1.2, "l")):
        w = 5.6 + (3.6 - r) * .2
        k.box(8 - w, 9 - r, 7 - r * .62, 8 + w, 9 + r, 7 + r * .62, p).box(8 - w, 9 - r * .62, 7 - r, 8 + w, 9 + r * .62, 7 + r, p)
    k.box(2.4, 5.2, 9, 13.6, 6, 13.4, "a").box(2.4, 1.6, 12.8, 13.6, 6, 13.5, "a").box(3, .8, 12.9, 5, 1.8, 13.4, "d").box(7, .4, 12.9, 10, 1.8, 13.4, "a")
    for x, y in ((4, 4.4), (6, 4), (8.4, 4.6), (10.6, 4), (5, 2.6), (9.6, 2.6)):
        k.c(x, y, 13.5, .9, .5, .3, "i", ("z", 22.5))
    return k


@item
def pale_silk(n):
    """A bobbin wound full of pale silk."""
    k = Kit(n, a=(0xE4E6F0, "wrap"), d=(0xB0B4C8, "wrap"), w=(0x8A6E54, "wood"), e=(0x5E4836, "wood"))
    for y in (2, 12.4):
        k.box(4, y, 5.4, 12, y + 1.6, 10.6, "w").box(5.4, y, 4, 10.6, y + 1.6, 12, "w")
    k.box(7, 1, 7, 9, 15, 9, "e")
    for i in range(8):
        r = (3, 3.4, 3.7, 3.8, 3.8, 3.7, 3.4, 3)[i]
        y = 3.6 + i * 1.1
        k.box(8 - r, y, 8 - r * .62, 8 + r, y + 1.1, 8 + r * .62, "a" if i % 2 else "d").box(8 - r * .62, y, 8 - r, 8 + r * .62, y + 1.1, 8 + r, "a" if i % 2 else "d")
    k.tube([(11.4, 5, 9), (13, 3.4, 10), (13, 1.2, 10)], [.25, .25, .25], "a", step=.7)
    return k


@item
def silkfang_silk(n):
    """A ball of raw spider silk with a needle of chitin stuck through it."""
    k = Kit(n, a=(0xF0F2F4, "wrap"), d=(0xC4CAD2, "wrap"), n=(0x4A3E5E, "chitin"), g=(0xD8F4FF, "glow"))
    k.ball(7.6, 7.4, 8, 4.6, 4.4, 4.4, lambda f: "a" if int(f * 9) % 2 else "d")
    k.ring(7.6, 7.4, 8, 4.7, .6, 1.2, "a", axis="x", n=16).ring(7.6, 7.4, 8, 4.7, .6, 1.2, "d", n=16)
    k.tube([(9.6, 9.6, 9), (14, 14.4, 9.4)], [.5, .3], "n", step=.7).c(14.2, 14.6, 9.4, 1.2, 1.2, .6, "n", ("z", 45))
    k.tube([(4, 4.4, 10.4), (2.4, 2.6, 11), (4, 1.4, 11.4), (7, 1.2, 11.6)], [.25] * 4, "a", step=.7).c(10.6, 5, 11.2, .7, .7, .5, "g", ("z", 45), glow=True)
    return k


@item
def loom_heartsilk(n):
    """The Loom Matron's heartsilk: a small frame with one square of light woven on it."""
    k = Kit(n, f=(0x7A6240, "wood"), d=(0x4E3C26, "wood"), s=(0xE8F4FF, "glow"), t=(0xB8D4F0, "wrap"), g=(0xFFF0C0, "glow"))
    for x in (2.6, 11.8):
        k.box(x, 2, 7, x + 1.6, 14, 9, "f")
    for y in (2.6, 11.8):
        k.box(2, y, 6.7, 14, y + 1.6, 9.3, "f")
    for x in (2.6, 11.8):
        for y in (2.6, 11.8):
            k.c(x + .8, y + .8, 8, 2.2, 2.2, 3.2, "d", ("z", 45))
    k.box(4.2, 4.2, 7.8, 11.8, 11.8, 8.2, "s", glow=True)
    for i in range(6):
        k.box(4.7 + i * 1.25, 4, 7.6 if i % 2 else 7.9, 5.1 + i * 1.25, 12, 8.1 if i % 2 else 8.4, "t")
    k.c(8, 8, 8, 3, 3, 1.2, "g", ("z", 45), glow=True).c(8, 8, 8, 1.4, 1.4, 1.8, "s", glow=True)
    return k


@item
def star_thread(n):
    """A skein of thread spun from starlight, a small star caught in the knot."""
    k = Kit(n, a=(0x8A8AF0, "wrap"), d=(0x5A54B8, "wrap"), l=(0xD8D8FF, "glow"), g=(0xFFFFFF, "glow"))
    k.ring(7.4, 7.2, 8, 3.8, 1.8, 2.6, lambda i: "a" if i % 2 else "d", n=16).ring(7.4, 7.2, 8, 4, .7, 3.2, "l", n=8, glow=True)
    k.c(11.4, 11.2, 8, 2.6, 2.6, 3, "d", ("z", 45)).c(12.6, 12.4, 8, 4, 1, 1, "g", glow=True).c(12.6, 12.4, 8, 1, 4, 1, "g", glow=True).c(12.6, 12.4, 8, 1.6, 1.6, 1.6, "l", ("z", 45), glow=True)
    k.tube([(5, 3.6, 9.4), (4, 1.6, 9.6), (6.4, .8, 9.8)], [.25] * 3, "l", step=.7, glow=True)
    return k


@item
def drum_hide(n):
    """A drum skin cut loose from its drum: laced edge, painted red ring, stained by use."""
    k = Kit(n, a=(0xE0C08A, "skin"), d=(0xB08A58, "skin"), r=(0xA8302A, "skin"), l=(0x5A3E28, "wrap"))
    rows = [(-4.5, 4), (-5.5, 5.5), (-5.5, 5), (-6, 5.5), (-5.5, 6), (-6, 6), (-6, 5.5), (-5.5, 5.5), (-5.5, 5.5), (-4.5, 4.5), (-3, 4)]
    k.plate(rows, "d", z=7.6, th=.6, bulge=1).plate([(a + .5, b - .5) for a, b in rows], "a", z=8.2, th=.7, bulge=1)
    k.ring(8, 8.2, 9.7, 2.6, .8, .5, "r", n=8).c(8, 8.2, 9.7, 1, 1, .5, "r", ("z", 45))
    for i in range(12):
        t = i * .5236
        k.c(8 + 5 * math.cos(t), 8 + 4.8 * math.sin(t), 8.6, 1, 1, 1.4, "l", ("z", 45))
    return k


@item
def salt(n):
    """A small heap of coarse pink-white salt."""
    k = Kit(n, a=(0xF4ECEC, "stone"), d=(0xDCB8BC, "stone"), l=(0xFFFFFF, "gem"))
    for y, r, p in ((2, 5.6, "d"), (3.2, 4.8, "a"), (4.6, 3.8, "a"), (6, 2.7, "a"), (7.4, 1.6, "l")):
        k.box(8 - r, y, 8 - r * .7, 8 + r, y + 1.5, 8 + r * .7, p).box(8 - r * .7, y, 8 - r, 8 + r * .7, y + 1.5, 8 + r, p)
    rnd = random.Random(4)
    for i in range(22):
        t, r = i * 2.4, 1.6 + 4.4 * i / 22
        s = rnd.choice((.9, 1.2, 1.6))
        k.c(8 + r * math.cos(t), 8.6 - r * 1.05, 8 + r * math.sin(t), s, s, s, "l" if i % 3 else "d", (rnd.choice("xyz"), rnd.choice((22.5, 45, -22.5))))
    return k


@item
def grave_salt(n):
    """Grave salt: clean white crystals heaped on a clod of grave earth."""
    k = Kit(n, a=(0x5E4632, "stone"), d=(0x3E2E22, "stone"), s=(0xF0F0F4, "gem"), p=(0xD8C4C8, "stone"), b=(0xD8CCB0, "bone"))
    k.ball(8, 4.6, 8, 5.8, 2.8, 5, lambda f: "d" if f < .4 else "a")
    for y, r in ((6.8, 3.6), (8.2, 2.7), (9.6, 1.7), (10.8, .9)):
        k.c(8, y, 8, r * 2, 1.6, r * 1.6, "s" if y > 7 else "p", ("y", 22.5 if int(y) % 2 else 0))
    for x, y, z, s, a in ((4.6, 7.4, 10, 1.4, 45), (11, 7.4, 9.6, 1.6, 22.5), (6.6, 8.6, 10.6, 1.4, 45), (12.6, 6, 7, 1.2, 45), (9.6, 6.6, 11.6, 1.2, 22.5)):
        k.c(x, y, z, s, s, s, "s", ("z", a))
    k.c(4, 5, 11.2, 3, .8, .8, "b", ("z", 22.5)).c(2.6, 4.4, 11.2, 1, 1.4, 1, "b")
    return k


# ================================================================ charms and jewellery

def _cord(k, part, top=15.4, w=3.4, y=10.6):
    k.arc((8 - w * .3, y, 8), (8 - w * 1.6, top + 1, 8), (8, top, 8), .3, .3, part, n=6, step=.7)
    k.arc((8 + w * .3, y, 8), (8 + w * 1.6, top + 1, 8), (8, top, 8), .3, .3, part, n=6, step=.7)
    return k


@item
def bone_amulet(n):
    """A drilled tooth on a cord between two finger bones."""
    k = Kit(n, a=(0xEDE4CC, "bone"), d=(0xB8A888, "bone"), c=(0x5A3E28, "wrap"), r=(0xA8342A, "skin"))
    _cord(k, "c")
    k.tube([(8, 10, 8), (8, 6, 8.6), (8.2, 1.6, 8)], [1.6, 1.3, .3], "a", step=.9).c(8, 10.2, 8, 2, 1, 4, "d")
    for s in (-1, 1):
        k.c(8 + s * 3, 9.6, 8, 1.1, 3.4, 1.1, "d", ("z", 22.5 * s)).c(8 + s * 3.6, 7.8, 8, 1.7, 1.1, 1.6, "a", ("z", 22.5 * s)).c(8 + s * 2.2, 10.8, 8, .9, .9, .9, "r", ("z", 45))
    k.c(8, 7.6, 9.9, .6, 2, .4, "r")
    return k


@item
def hexers_charm(n):
    """A goblin hexer's charm: a small horned skull with green light behind the eyes, herbs tied under it."""
    k = Kit(n, a=(0xD8CCAC, "bone"), d=(0x9A8C6A, "bone"), h=(0x6E4E32, "bone"), g=(0x9AFF7A, "glow"), i=(0x1E1A14, "ink"), l=(0x5E8A3A, "leaf"), w=(0x7A3A2A, "wrap"))
    k.box(5, 6.4, 5.4, 11, 11.4, 10.4, "a").box(5.8, 4.4, 6.4, 10.2, 6.6, 11, "a").box(4.6, 9.4, 5.8, 11.4, 10.6, 10.9, "d")
    for s in (-1, 1):
        k.arc((8 + s * 2.2, 11, 7.6), (8 + s * 5.6, 11.4, 7.6), (8 + s * 4.4, 15.4, 7), .9, .3, "h", n=5, step=.8)
        k.c(8 + s * 1.7, 8.3, 10.5, 1.8, 1.6, .5, "i").c(8 + s * 1.7, 8.3, 10.8, .9, .9, .4, "g", ("z", 45), glow=True)
    k.box(7.7, 6, 10.9, 8.3, 7, 11.3, "i")
    for i in range(4):
        k.box(6 + i * 1.1, 3.6, 10.2, 6.7 + i * 1.1, 4.6, 10.9, "a")
    k.c(8, 3.8, 8, 3.6, .8, 3, "w")
    for x, a, h in ((6.6, -22.5, 3), (8, 0, 3.4), (9.4, 22.5, 2.6)):
        k.box(x - .4, 3.6 - h, 7.6, x + .4, 3.6, 8.4, "l", ("z", a, (x, 3.6, 8)))
    return k


@item
def bonecaller_fetish(n):
    """An orc bonecaller's fetish: a skull on a femur, ribs crossed under it, red rags."""
    k = Kit(n, a=(0xE4DAC0, "bone"), d=(0xA89C7E, "bone"), r=(0xA02A24, "cloth"), i=(0x1A1210, "ink"), g=(0xFF5A3A, "glow"), w=(0x5A3E2A, "wrap"))
    k.tube([(8, 9, 7.6), (8, 1.6, 7.6)], [.8, .7], "d").c(7.2, 1.4, 7.6, 1.4, 1.4, 1.4, "a").c(8.8, 1.4, 7.6, 1.4, 1.4, 1.4, "a")
    k.box(5.4, 9.6, 5.4, 10.6, 14, 10.4, "a").box(6, 13.6, 6, 10, 14.6, 9.8, "a").box(6.2, 8, 6.4, 9.8, 9.8, 10.6, "d")
    for s in (-1, 1):
        k.c(8 + s * 1.5, 11.4, 10.4, 1.6, 1.6, .5, "i").c(8 + s * 1.5, 11.4, 10.7, .7, .7, .4, "g", glow=True)
        k.arc((8 + s, 6.6, 8), (8 + s * 5.4, 6.6, 8), (8 + s * 4.6, 2.4, 9), .6, .3, "a", n=5, step=.8)
        k.box(8 + s * 2.4 - .5, 3.4, 8.8, 8 + s * 2.4 + .5, 7, 9.2, "r")
    for i in range(4):
        k.box(6.5 + i * .85, 8.4, 10.4, 7 + i * .85, 9.4, 11, "a")
    k.c(8, 7, 8, 3.4, 1.4, 2.8, "w").c(8, 5, 8, 2.2, .7, 2.2, "w")
    return k


@item
def hunter_charm(n):
    """A hunter's charm: a wolf tooth, a green bead and a red feather tip on one ring."""
    k = Kit(n, a=(0xEFE6D0, "bone"), g=(0x5AC878, "gem"), r=(0xC83A2A, "fur"), c=(0x7A4E2E, "wrap"), b=(0xD0A040, "metal"))
    k.ring(8, 12.4, 8, 2.2, .7, .8, "c", n=8).c(8, 9.8, 8, 2.4, 2.2, 2.4, "g", ("y", 45)).c(8, 8.4, 8, 2.2, .7, 2.2, "b").c(8, 11, 8, 1.6, .6, 1.6, "b")
    k.arc((7.6, 8.2, 8), (7.4, 4.6, 8), (10.4, 1.8, 8), 1.4, .3, "a", n=5, step=.9)
    k.tube([(9, 8.8, 8), (12.4, 5.4, 8)], [.3, .3], "c", step=.7)
    for i in range(3):
        k.c(12.2 + i * .5, 5 - i * 1.1, 8, 2.2 - i * .5, 1.4, .7, "r", ("z", 45))
    return k


@item
def warboss_tusk_charm(n):
    """The Warboss's tusk on a bar of iron, two smaller ones beside it, all wrapped in red."""
    k = Kit(n, a=(0xE8DAB4, "bone"), d=(0xB0996C, "bone"), m=(0x4A4644, "worn"), r=(0xA02A24, "wrap"), b=(0xC8964A, "metal"))
    k.box(3, 11, 7, 13, 12.6, 9, "m").c(3, 11.8, 8, 1.4, 2.6, 2.8, "b").c(13, 11.8, 8, 1.4, 2.6, 2.8, "b").ring(8, 13.8, 8, 1.4, .7, .8, "b", n=8)
    k.arc((8, 11, 8), (7.6, 5, 8), (9, 1.2, 8), 1.9, .35, lambda f: "d" if f < .25 else "a", n=5)
    for s in (-1, 1):
        k.arc((8 + s * 3.6, 11, 8), (8 + s * 3.8, 8, 8), (8 + s * 5, 5.6, 8), 1.1, .3, "a", n=4).c(8 + s * 3.6, 10.4, 8, 2.8, .8, 2.8, "r")
    k.c(8, 10, 8, 4.4, 1.4, 4.4, "r").c(8, 8.4, 8, 4.2, .6, 4.2, "r")
    return k


@item
def mana_charm(n):
    """A mana charm: a deep blue stone gripped by four silver claws on a chain."""
    k = Kit(n, a=(0x2E6AF0, "gem"), l=(0x9AD0FF, "glow"), s=(0xD0D8E4, "metal"), d=(0x8A94A8, "metal"))
    for y, r, h in ((2.4, 1, 1.4), (3.6, 2, 1.6), (5, 2.7, 3), (7.8, 2, 1.4), (9, 1, 1)):
        k.c(8, y + h / 2, 8, r * 2, h, r * 2, "a", ("y", 45), glow=True)
    k.c(8, 6.4, 8, 1.4, 4, 5.6, "l", glow=True)
    for x, z in ((1, 0), (-1, 0), (0, 1), (0, -1)):
        k.tube([(8 + x, 10, 8 + z), (8 + x * 3.6, 8, 8 + z * 3.6), (8 + x * 3.8, 5, 8 + z * 3.8), (8 + x * 2.6, 3, 8 + z * 2.6)], [.45, .45, .4, .3], "s", step=.8)
    k.c(8, 10.4, 8, 2.4, 1.2, 2.4, "d")
    for i in range(8):
        t = math.radians(i * 45 + 22)
        k.c(8 + 2 * math.cos(t), 13 + 2 * math.sin(t), 8, 1.2, .6 if i % 2 else 1, .5 if i % 2 else .8, "s" if i % 2 else "d", ("z", 45 if i % 2 else 0))
    return k


def _ring(n, a, d, l, gem, glow, style):
    """One finger ring; the metal tiers differ in their setting: claw, twin band, and crown."""
    k = Kit(n, a=(a, "metal"), d=(d, "metal"), l=(l, "metal"), g=(gem, "gem"), e=(glow, "glow"))
    k.ring(8, 6.4, 8, 4.2, 1.2, 2.4 if style != 1 else 1, lambda i: "a" if i % 4 else "d", n=16)
    if style == 1:
        k.ring(8, 6.4, 6.4, 4.2, 1, .9, "l", n=16).ring(8, 6.4, 9.6, 4.2, 1, .9, "l", n=16)
    k.c(8, 11, 8, 4, 1.4, 3.6, "d")
    if style == 0:
        k.c(8, 12.8, 8, 2.6, 2.4, 2.6, "g", ("y", 45), glow=True)
        for x in (-1, 1):
            for z in (-1, 1):
                k.c(8 + x * 1.5, 12.6, 8 + z * 1.5, .7, 2.8, .7, "l")
    elif style == 1:
        k.c(8, 12.6, 8, 3, 1.6, 3, "g", ("y", 45), glow=True).c(8, 13.7, 8, 1.8, .9, 1.8, "e", ("y", 45), glow=True)
        for s in (-1, 1):
            k.c(8 + s * 2.6, 11.4, 8, 1.2, 1.4, 1.2, "g", ("y", 45), glow=True)
    else:
        k.c(8, 12.9, 8, 3.2, 2, 3.2, "g", ("y", 45), glow=True).c(8, 14.2, 8, 2, 1, 2, "e", ("y", 45), glow=True).c(8, 11.8, 8, 4.6, .7, 4.6, "l")
        for i in range(8):
            t = i * .785
            k.c(8 + 2.6 * math.cos(t), 12.6, 8 + 2.6 * math.sin(t), .7, 1.8, .7, "l")
        for s in (-1, 1):
            k.c(8 + s * 3.6, 10, 8, 1.4, 1.4, 3, "l", ("z", 45))
    return k


@item
def copper_ring(n):
    """A copper ring with a green stone in four claws."""
    return _ring(n, 0xC87A4A, 0x8A4A2A, 0xE8A878, 0x3AC88A, 0xB0FFD8, 0)


@item
def silver_ring(n):
    """A silver ring of three bands, a blue stone and two small ones beside it."""
    return _ring(n, 0xC8D0DA, 0x7E8896, 0xEEF2F8, 0x3A8AF0, 0xC0E4FF, 1)


@item
def gold_ring(n):
    """A gold ring with a crowned red stone."""
    return _ring(n, 0xE8B434, 0xA0741C, 0xFFE490, 0xE02A3A, 0xFFB0B0, 2)


@item
def obsidian_earrings(n):
    """A pair of obsidian drops on gold hooks."""
    k = Kit(n, a=(0x2A1C44, "gem"), l=(0x7A5AC0, "gem"), g=(0xE8B83A, "metal"), d=(0x140E22, "chitin"))
    for s in (-1, 1):
        x = 8 + s * 3.4
        k.arc((x, 9.4, 8), (x + .2, 15.4, 8), (x - 2, 12.6, 8), .35, .3, "g", n=6, step=.7).c(x, 9.2, 8, 1.8, .9, 1.8, "g")
        for y, r, h, p in ((7.4, 1, 1.6, "d"), (4.6, 1.7, 3, "a"), (3.2, 1.2, 1.6, "a"), (2, .6, 1.4, "l")):
            k.c(x, y + h / 2, 8, r * 2, h, r * 2, p, ("y", 45))
        k.c(x, 6, 9.4, .8, 2, .8, "l", ("y", 45))
    return k


@item
def trimaw_collar(n):
    """Half of Trimaw's collar: crusted iron, a stone for each of its three heads."""
    return _collar(n, ((0xFF8A3A, -4.2, 5.2), (0x5AD0FF, 0, 3), (0xF2D83A, 4.2, 5.2)), half=True)


@item
def thricemaw_collar(n):
    """The Thricemaw's whole collar made wearable: black spiked links, three small lamps, one per head."""
    return _collar(n, ((0xE87A34, -3.4, 0), (0x9ADCF4, 0, 0), (0x8AD84A, 3.4, 0)), half=False)


def _collar(n, gems, half):
    k = Kit(n, a=(0x5A5460 if half else 0x2E2A36, "worn"), d=(0x8A8078 if half else 0x4A4656, "stone" if half else "metal"), l=(0xD8D0C8 if half else 0xA0A0B0, "stone" if half else "metal"),
            x=(gems[0][0], "glow"), y=(gems[1][0], "glow"), z=(gems[2][0], "glow"))
    if half:
        k.ring(8, 10.4, 8, 6, 2.2, 3.2, lambda i: "a" if i % 2 else "d", n=16, a0=180, a1=360)
        for i, (_, dx, y) in enumerate(gems):
            k.c(8 + dx, y + 1.2, 9.2, 3.2, 3.2, 1.6, "l", ("z", 45)).c(8 + dx, y + 1.2, 10.1, 2, 2, .8, "xyz"[i], ("z", 45), glow=True)
        for s in (-1, 1):
            k.c(8 + s * 6, 11.6, 8, 1.6, 2.4, 2.2, "l", ("z", 22.5 * s)).c(8 + s * 5.4, 13.2, 7.6, .9, 2, .9, "d", ("z", -22.5 * s)).c(8 + s * 2.2, 3.6, 9.4, 1.2, 1, .8, "l")
    else:
        k.ring(8, 7, 8, 5.4, 1.3, 2.4, lambda i: "a" if i % 2 else "d", axis="y", n=16)
        for i in range(8):
            t = i * .785 + .39
            k.c(8 + 6.4 * math.cos(t), 7, 8 + 6.4 * math.sin(t), 1.1, 1.1, 1.1, "l", ("y", 45)).c(8 + 5.6 * math.cos(t), 8.9, 8 + 5.6 * math.sin(t), .7, 1.8, .7, "l")
        for i, (_, dx, _y) in enumerate(gems):
            z = 8 + math.sqrt(max(0, 5.8 ** 2 - dx * dx))
            k.c(8 + dx, 5, z, 2.2, .7, 2.2, "d").c(8 + dx, 3.8, z, 1.6, 2, 1.6, "xyz"[i], glow=True).c(8 + dx, 2.6, z, 2, .7, 2, "d")
    return k


@item
def hexweaver_sigil(n):
    """A Hexweaver's sigil: a dark plate with a violet weave that keeps rewriting itself."""
    k = Kit(n, a=(0x5E5048, "metal"), d=(0x332A2E, "worn"), g=(0xE08AFF, "glow"), v=(0x7A3AB8, "gem"), l=(0xA8927A, "metal"))
    k.ring(8, 8, 8, 4.8, 1.8, 2.2, lambda i: "a" if i % 2 else "l", n=16).c(8, 8, 7.8, 8.4, 8.4, 1, "d").c(8, 8, 7.8, 8.4, 8.4, 1, "d", ("z", 45))
    for a in (0, 45, -45):
        k.c(8, 8, 8.5, .8, 7.6, .7, "v", ("z", a), glow=True)
    k.c(8, 8, 8.5, 7.6, .8, .7, "v", glow=True).c(8, 8, 8.9, 3.4, 3.4, .8, "g", ("z", 45), glow=True).c(8, 8, 9.4, 1.4, 1.4, .8, "d", ("z", 45))
    for x, y in ((8, 14), (14, 8), (8, 2), (2, 8)):
        k.c(x, y, 8, 1.8, 1.8, 1.8, "l", ("z", 45)).c(x, y, 9, .8, .8, .6, "g", ("z", 45), glow=True)
    return k


@item
def summoner_sigil(n):
    """A summoner's sigil: a blue disc with a door-shaped cross of light."""
    k = Kit(n, a=(0x2A62B8, "metal"), d=(0x173A74, "metal"), g=(0xA0ECFF, "glow"), l=(0x6AA8E8, "gem"))
    k.ring(8, 8, 8, 5, 1.6, 2, lambda i: "a" if i % 4 else "l", n=16).c(8, 8, 7.8, 8.8, 8.8, 1, "d").c(8, 8, 7.8, 8.8, 8.8, 1, "d", ("z", 45))
    k.c(8, 8, 8.6, 1.8, 7.6, .8, "g", glow=True).c(8, 8, 8.6, 7.6, 1.8, .8, "g", glow=True).c(8, 8, 9.1, 2.8, 2.8, .7, "l", ("z", 45), glow=True)
    for a in (45, 135, 225, 315):
        t = math.radians(a)
        k.c(8 + 3.3 * math.cos(t), 8 + 3.3 * math.sin(t), 8.6, 1.2, 1.2, .7, "g", ("z", 45), glow=True)
    return k


@item
def stolen_sect_relic(n):
    """The sect's stolen relic: a little jade bell-shrine, moss and a crack on one side."""
    k = Kit(n, a=(0x5AA884, "gem"), d=(0x357058, "stone"), g=(0xD8B04A, "metal"), l=(0xC8FFE4, "glow"), c=(0x1E3A2E, "ink"))
    for y, r, h in ((2, 5, 1.4), (3.4, 4.2, 3), (6.4, 3.6, 2.6), (9, 2.6, 2), (11, 1.6, 1.4)):
        k.box(8 - r, y, 8 - r * .7, 8 + r, y + h, 8 + r * .7, "a" if y != 2 else "d").box(8 - r * .7, y, 8 - r, 8 + r * .7, y + h, 8 + r, "a" if y != 2 else "d")
    k.box(3.4, 6, 5, 12.6, 6.7, 11, "g").box(5, 6, 3.4, 11, 6.7, 12.6, "g").c(8, 13, 8, 1.8, 1.8, 1.8, "g", ("y", 45)).c(8, 14.4, 8, .8, 1.2, .8, "l", glow=True)
    k.box(6.6, 3.4, 11.8, 9.4, 5.8, 12.5, "c").box(7.4, 3.6, 12, 8.6, 5.2, 12.7, "l", glow=True)
    for y, a in ((10, 22.5), (8.4, -22.5), (5, 22.5)):
        k.c(10.4 - (10 - y) * -.2, y, 10.6, .4, 2, .6, "c", ("z", a))
    k.c(4.4, 3.8, 11, 2, 1, 2, "d").c(12, 2.6, 6, 2, 1.8, 2, "d")
    return k


# ================================================================ bottles, pills and dust

def _flask(n, liquid, glow, glass, stop, shape, bits=None):
    """A bottle you can see into: the liquid is solid, the glass round it is clear."""
    k = Kit(n, q=(liquid, "gem"), g=(glow, "glow"), s=stop, b=(0xC8A060, "wrap"), a=(glass, "glass"))
    fill = {"round": ((2, 3, 1.4), (3.4, 4, 3)), "tall": ((2, 2.4, 6.4),), "gourd": ((2, 3.6, 3.6), (6.4, 1.8, 1.8))}[shape]
    for y, r, h in fill:
        k.box(8 - r, y, 8 - r * .7, 8 + r, y + h, 8 + r * .7, "q").box(8 - r * .7, y, 8 - r, 8 + r * .7, y + h, 8 + r, "q")
    if bits:
        bits(k)
    body = {"round": ((1.6, 3.6, 1.8), (3.4, 4.7, 4.6), (8, 3.4, 1.2), (9.2, 1.6, 2.4)), "tall": ((1.6, 3, 9.4), (11, 1.6, 1.6)),
            "gourd": ((1.6, 4.3, 4.8), (6.4, 2.4, 3.2), (9.6, 1.4, 1.8))}[shape]
    for y, r, h in body:
        k.box(8 - r, y, 8 - r * .7, 8 + r, y + h, 8 + r * .7, "a").box(8 - r * .7, y, 8 - r, 8 + r * .7, y + h, 8 + r, "a")
    top = body[-1][0] + body[-1][2]
    k.c(8, top - .2, 8, 4, .9, 4, "b").box(6.8, top, 6.8, 9.2, top + 2, 9.2, "s").c(8, top + 2, 8, 3, .7, 3, "s")
    return k


@item
def gillroot_draught(n):
    """Gillroot steeped in sea water: a round flask with a fern of gill still floating in it."""
    def bits(k):
        k.pal["l"] = (0x4A9A4A, "leaf"); k.slot["l"] = (8, 8)
        k.tube([(8, 5, 8), (9.6, 8.6, 8.4), (11.4, 13, 8.4)], [.4, .35, .3], "l", step=.8)
        for x, y, s in ((10.2, 11, 1), (12, 12.8, 1), (10.4, 13.2, -1)):
            k.c(x, y, 8.4, 2, .6, .8, "l", ("z", 22.5 * s))
    return _flask(n, 0x3AA898, 0xA8FFE8, 0xB8F0E8, (0x7A5A3A, "wood"), "round", bits)


@item
def stillwater_draught(n):
    """Water from the still pool: a gourd flask, milk-white, not a ripple in it."""
    def bits(k):
        k.c(8, 5.7, 8, 5, .3, 5, "g", glow=True).c(6.4, 3.6, 11.4, 1, 1, .5, "g", ("z", 45), glow=True)
    return _flask(n, 0xB8DCE8, 0xF4FFFF, 0xD8F4FF, (0xB83A34, "cloth"), "gourd", bits)


@item
def gravemoth_dust(n):
    """A vial of grey wing dust, a moth's wing pressed against the glass."""
    def bits(k):
        k.pal["w"] = (0x8A7E74, "skin"); k.slot["w"] = (8, 8)
        k.c(6.8, 7.6, 10, 2.6, 3.4, .4, "w", ("z", 22.5)).c(9.2, 7, 10, 2, 2.4, .4, "w", ("z", -22.5)).c(6.8, 8, 10.3, .9, .9, .4, "g", ("z", 45), glow=True)
        k.box(6.6, 8.4, 6.8, 9.4, 9, 9, "q")
    return _flask(n, 0x8E8A88, 0xE8E0C8, 0xD0E0E0, (0x8A6238, "wood"), "tall", bits)


def _pill(n, a, l, g, tray, mark):
    k = Kit(n, a=(a, "skin"), l=(l, "skin"), g=(g, "glow"), t=(tray, "wood"), p=(0xF0E8D4, "paper"), r=(0xB83A2E, "ink"))
    k.box(3.4, 1.6, 3.4, 12.6, 3, 12.6, "t").box(2.8, 1.6, 4.4, 13.2, 4, 11.6, "t").box(4.4, 1.6, 2.8, 11.6, 4, 13.2, "t").box(4, 3.4, 4, 12, 4.4, 12, "p")
    k.ball(8, 7.6, 8, 3.6, 3.6, 3.6, lambda f: "l" if f > .7 else "a")
    if mark == 0:
        k.ring(8, 7.6, 8, 3.9, .5, .8, "g", axis="y", n=16, glow=True)
        for x, y, z in ((4.4, 12, 8), (11, 13, 7), (8, 14, 9.6)):
            k.c(x, y, z, .7, .7, .7, "g", ("z", 45), glow=True)
    elif mark == 1:
        for s in (-1, 1):
            for i in range(3):
                k.c(8 + s * (3.6 + i * .8), 9 + i * 1.2, 7, 2.2, .7, 1, "g", ("z", 45 * s), glow=True)
    else:
        for x, z, a_ in ((5.6, 11, 22.5), (8.4, 11.6, -22.5), (10.6, 10.6, 45)):
            k.c(x, 7, z, .7, 4, .7, "g", ("z", a_))
        k.tube([(8, 11, 8), (9, 13.6, 8)], [.5, .3], "g", step=.7).c(9.8, 13.6, 8, 1.8, .5, 1, "g")
    k.c(12.6, 3.4, 12.4, 1.4, 1.4, .5, "r", ("z", 45))
    return k


@item
def clear_breath_pill(n):
    """Clear Breath Pill: pale blue, a ring of cold air turning round it."""
    return _pill(n, 0x8AD4E8, 0xE8FCFF, 0xC8FAFF, 0x4A6A7A, 0)


@item
def light_body_pill(n):
    """Light Body Pill: cream and weightless, two little wings of breath."""
    return _pill(n, 0xF0D8A8, 0xFFF8E0, 0xFFF4C0, 0x8A5A34, 1)


@item
def steady_root_pill(n):
    """Steady Root Pill: earth-brown, held in root threads, already sprouting."""
    return _pill(n, 0x7A5E36, 0x9A7E4A, 0x7EB84A, 0x3E2E20, 2)


@item
def mana_glass_mix(n):
    """Sand and crushed mana crystal, mixed in a shallow stone bowl, ready for the furnace."""
    k = Kit(n, s=(0x6A6670, "stone"), d=(0x4A4650, "stone"), a=(0xD8C8A0, "stone"), v=(0x9A6AE8, "gem"), g=(0xD8B0FF, "glow"))
    k.c(8, 2.4, 8, 6, 1.4, 6, "d")
    for y, r in ((3, 4.6), (4.4, 5.6)):
        k.box(8 - r, y, 8 - r * .7, 8 + r, y + 1.5, 8 + r * .7, "s").box(8 - r * .7, y, 8 - r, 8 + r * .7, y + 1.5, 8 + r, "s")
    k.ring(8, 6.4, 8, 5.4, 1.2, 1.4, "d", axis="y", n=16).box(4, 5.8, 5, 12, 6.8, 11, "a").box(5, 5.8, 4, 11, 6.8, 12, "a").box(5.6, 6.8, 6, 10.4, 7.8, 10.4, "a")
    for x, y, z, s, a in ((6, 7.8, 9.4, 1.6, 45), (9.6, 8, 7.4, 2, 22.5), (7.6, 8.6, 7.6, 1.4, 45), (10.4, 7.2, 10, 1.4, 22.5), (5, 7, 6.6, 1.3, 45), (8.6, 8.2, 9.8, 1.1, 0)):
        k.c(x, y, z, s, s * 1.3, s, "v" if s > 1.35 else "g", ("z", a), glow=True)
    return k


# ================================================================ crystals of the System

@item
def mana_crystal_shard(n):
    """One clean splinter of mana crystal, a smaller one still joined at its foot."""
    k = Kit(n, a=(0x3A9AF0, "gem"), t=(0xD8F4FF, "gem"), d=(0x1E5EB8, "gem"), g=(0x9AE0FF, "glow"))
    k.crystal(8, 6, 8, 8.4, 2, "a", "t", core="d").box(7.2, 2, 7.2, 8.8, 6.4, 8.8, "a", ("y", 45, (8, 6, 8)), glow=True).box(6.6, 4, 6.6, 9.4, 6.4, 9.4, "d", ("y", 45, (8, 6, 8)), glow=True)
    k.crystal(6.4, 5, 8.6, 5, .9, "a", "t", lean=("z", 45)).c(8, 8.6, 9.7, .7, 4, .7, "g", glow=True)
    return k


@item
def rime_shard(n):
    """A rime shard: milky ice, hollow in the middle, frost needles off its sides."""
    k = Kit(n, a=(0xA8E8F4, "gem"), t=(0xFFFFFF, "stone"), d=(0x5AB4D4, "gem"), g=(0xE0FFFF, "glow"))
    k.crystal(8, 1.8, 8, 12.6, 1.8, "a", "t", core="d")
    for x, y, a, h in ((6.6, 5, 45, 3.4), (9.4, 6.6, -45, 3.8), (6.8, 8.4, 22.5, 2.6), (9.2, 3.6, -45, 2.4)):
        k.box(x - .5, y, 7.5, x + .5, y + h, 8.5, "a", ("z", a, (x, y, 8)), glow=True).box(x - .25, y + h, 7.75, x + .25, y + h + .8, 8.25, "t", ("z", a, (x, y, 8)))
    k.c(8, 7, 9.5, .6, 5, .6, "g", glow=True).c(8, 1.6, 8, 3.6, 1, 3.6, "t", ("y", 22.5))
    return k


@item
def bond_crystal(n):
    """Two crystals, one blue and one violet, bound together by a gold band: a companion's bond."""
    k = Kit(n, a=(0x4AD0D8, "gem"), t=(0xE0FFFF, "gem"), v=(0x9A5AE8, "gem"), w=(0xF0D8FF, "gem"), g=(0xE8B83A, "metal"), l=(0xFFF0B0, "glow"))
    k.crystal(6.4, 2, 8, 11, 2, "a", "t").crystal(9.8, 2, 8, 9.4, 1.9, "v", "w")
    k.c(8, 6, 8, 8.4, 1.2, 4.4, "g").c(8, 6, 8, 6, 1.2, 5.6, "g").c(8, 6, 10.9, 1.8, 1.8, .7, "l", ("z", 45), glow=True)
    k.crystal(5, 2, 9.6, 4, .8, "a", "t", lean=("z", 22.5)).crystal(11.2, 2, 9.4, 4, .8, "v", "w", lean=("z", -22.5)).c(8, 2.2, 8, 7, 1, 4.6, "g")
    return k


def _awakening(n, a, t, d, tier):
    """An Awakening Shard. Each tier adds something: rings, then orbiting splinters, then a crown of light."""
    k = Kit(n, a=(a, "gem"), t=(t, "gem"), d=(d, "gem"), g=(t, "glow"), m=(0xC8D0DC, "metal"))
    k.crystal(8, 7, 8, 7, 1.8, "a", "t", core="d")
    for y, r, h in ((4.4, 1.6, 2.8), (2.8, 1, 1.8), (1.6, .5, 1.4)):
        k.c(8, y + h / 2, 8, r * 2, h, r * 2, "a", ("y", 45), glow=True)
    k.c(8, 8, 9.4, .6, 6, .7, "g", glow=True)
    if tier >= 1:
        k.ring(8, 6.8, 8, 2.8, .6, .7, "m", axis="y", n=8)
    if tier >= 2:
        for s in (-1, 1):
            k.c(8 + s * 4.2, 8 + s, 8, 1, 2.6, 1, "a", ("z", 22.5 * s), glow=True).c(8 + s * 4.6, 9.6 + s, 8, .5, .8, .5, "t", ("z", 22.5 * s), glow=True)
    if tier >= 3:
        for s in (-1, 1):
            k.c(8, 6 - s, 8 + s * 4.2, 1, 2.4, 1, "d", ("x", 22.5 * s), glow=True)
        k.ring(8, 4.6, 8, 2.3, .5, .6, "m", axis="y", n=8)
    if tier >= 4:
        k.ring(8, 9.4, 8, 5, .5, .7, "g", axis="y", n=16, glow=True)
    if tier >= 5:
        for i in range(8):
            q = i * .785
            k.c(8 + 5 * math.cos(q), 10.6, 8 + 5 * math.sin(q), .7, 2 if i % 2 else 3, .7, "t", glow=True)
        k.c(8, 14.6, 8, 1.2, 1.2, 1.2, "g", ("z", 45), glow=True)
    return k


AWAKENING = ((0x2E6AE0, 0x9AC8FF, 0x173A90), (0x3A8AF0, 0xB0DCFF, 0x1E50A8), (0x4AA8F8, 0xC8ECFF, 0x2468C0), (0x6AD0FF, 0xF0FCFF, 0x2E8AD0),
             (0xF29A2E, 0xFFE0A0, 0xB0601A), (0xFFC82E, 0xFFFAD0, 0xC8861A))
ITEMS["awakening_shard"] = lambda n: _awakening(n, *AWAKENING[0], 0)
for _t in range(1, 6):
    ITEMS[f"awakening_shard_t{_t}"] = lambda n, t=_t: _awakening(n, *AWAKENING[t], t)


def _vessel(n, tier):
    """The Shard Vessel: an iron-framed glass case. When a shard is inside you can see which tier it is."""
    k = Kit(n, m=(0x9AA0B4, "metal"), d=(0x5A5E72, "worn"), e=(0x3FD0FF, "glow"), c=(0x2A2E40, "metal"), q=(AWAKENING[tier or 0][0], "gem"), t=(AWAKENING[tier or 0][1], "glow"), a=(0xC8E0F0, "glass"))
    for y in (1.6, 11.6):
        k.box(3.4, y, 4.4, 12.6, y + 1.8, 11.6, "m").box(4.4, y, 3.4, 11.6, y + 1.8, 12.6, "m").box(4.4, y + .5, 3.2, 11.6, y + 1.2, 12.8, "d")
    for x in (4.2, 11):
        for z in (4.2, 11):
            k.box(x, 3.2, z, x + .8, 11.8, z + .8, "d")
    k.box(5.6, 13.2, 5.6, 10.4, 14.2, 10.4, "c").ring(8, 14.6, 8, 1.4, .5, .6, "m", n=8).c(8, 3.6, 8, 4, .5, 4, "c")
    for s in (-1, 1):
        k.c(8, 2.5, 8 + s * 4.7, 2, 1, .4, "e", glow=True)
    if tier is not None:
        k.crystal(8, 7, 8, 4, 1.1, "q", "t")
        k.c(8, 6.2, 8, 1.8, 1.8, 1.8, "q", ("y", 45), glow=True).c(8, 5, 8, 1, 1, 1, "q", ("y", 45), glow=True)
        if tier >= 2:
            k.ring(8, 7, 8, 1.9, .4, .5, "t", axis="y", n=8, glow=True)
    k.box(4.7, 3.4, 4.7, 11.3, 11.6, 11.3, "a")
    return k


ITEMS["shard_vessel"] = lambda n: _vessel(n, None)
for _t in range(6):
    ITEMS[f"shard_vessel_t{_t}"] = lambda n, t=_t: _vessel(n, t)


# ================================================================ papers, scrolls and books

def _scroll(n, paper, rod, seal, mark=None, ribbon=None):
    """An open scroll on two rods, written on, sealed. mark draws the picture that tells one from another."""
    k = Kit(n, a=(paper, "paper"), d=(rod, "wood"), s=(seal, "gem"), i=(0x5A4634, "ink"), k=(0xC8A050, "metal"), r=(ribbon or seal, "cloth"))
    k.box(3.4, 3, 7.6, 12.6, 13, 8.2, "a")
    for y in (13, 2.4):
        k.box(2.4, y - .8, 7.2, 13.6, y + .8, 8.8, "d").box(2.4, y - .5, 6.9, 13.6, y + .5, 9.1, "d").box(1.6, y - .6, 7.4, 2.4, y + .6, 8.6, "k").box(13.6, y - .6, 7.4, 14.4, y + .6, 8.6, "k")
        k.box(3.4, y - 1, 6.9, 12.6, y + 1, 9, "a")
    for y, w in ((11, 6.4), (9.8, 5), (8.6, 6)):
        k.box(4.6, y - .25, 8.1, 4.6 + w, y + .25, 8.4, "i")
    if mark:
        mark(k)
    return k


def _contract_mark(kind):
    def m(k):
        x, y = 10.4, 5.6
        k.c(x, y, 8.6, 3, 3, .8, "s").c(x, y, 8.6, 3, 3, .8, "s", ("z", 45)).c(x, y, 9.1, 1.4, 1.4, .5, "k", ("z", 45))
        k.box(x - 1, 3.2, 8.3, x - .2, 5, 8.6, "r").box(x + .2, 2.6, 8.3, x + 1, 5, 8.6, "r")
        s = {"hound": ((5, 6, 2.6, .9), (6.4, 6.8, 1, 1), (4.2, 5, .5, 1.4), (5.8, 5, .5, 1.4)), "knight": ((5.8, 5.6, .5, 3.4), (5.8, 6.4, 2, .5), (5.8, 4, .9, .5)),
             "golem": ((5.6, 6, 2, 1.8), (4.2, 5.6, .7, 2.4), (7, 5.6, .7, 2.4), (5.6, 7.4, 1, .9)), "kestrel": ((5.8, 5.8, 1, 2), (4.4, 6.6, 2, .5), (7.2, 6.6, 2, .5)),
             "ink": ((5.6, 5.4, 2.4, 2), (4.6, 4, .5, 1.2), (5.6, 3.9, .5, 1.4), (6.6, 4, .5, 1.2)), "choir": ((4.6, 5.4, .8, 1.8), (6, 6, .8, 1.8), (7.3, 5.4, .8, 1.8), (6, 7.3, 3.4, .3)),
             "moth": ((5.8, 5.6, .5, 2.4), (4.7, 6, 1.4, 1.2), (6.9, 6, 1.4, 1.2), (5, 4.8, 1, .8), (6.6, 4.8, 1, .8))}[kind]
        for a, b, w, h in s:
            k.c(a, b, 8.3, w, h, .4, "i")
    return m


for _n, _seal, _kind in (("bramble_golem", 0x3E8A4A, "golem"), ("echo_knight", 0x8A3AC8, "knight"), ("glass_kestrel", 0x5AD0F0, "kestrel"), ("inkling", 0x2A2440, "ink"),
                         ("lantern_choir", 0xF2B43A, "choir"), ("mendmoth_swarm", 0x7AE0B8, "moth"), ("spirit_hound", 0x4A8AF0, "hound")):
    ITEMS[f"{_n}_contract"] = lambda n, s=_seal, q=_kind: _scroll(n, 0xE0CCA0, 0x7A5232, s, _contract_mark(q))


@item
def founding_scripture(n):
    """The founding scripture of a sect: dark rods, gold ends, a blue star drawn over the text."""
    def m(k):
        k.c(8, 6, 8.5, 4, .9, .6, "s", glow=True).c(8, 6, 8.5, .9, 4, .6, "s", glow=True).c(8, 6, 8.7, 1.8, 1.8, .7, "s", ("z", 45), glow=True)
        k.box(3.2, 3, 7.4, 3.9, 13, 8.5, "k").box(12.1, 3, 7.4, 12.8, 13, 8.5, "k").box(6.8, 14.2, 7.6, 9.2, 14.8, 8.4, "r")
    return _scroll(n, 0xE8D8B0, 0x3E2A1E, 0x4AC0F0, m, 0xA82A2A)


@item
def guild_hall_charter(n):
    """A guild hall charter: heavy parchment, a red wax seal, the plan of a hall drawn on it."""
    def m(k):
        for a, b, w, h in ((6, 6.6, 3.6, .3), (6, 4.6, 3.6, .3), (4.3, 5.6, .3, 2.2), (7.7, 5.6, .3, 2.2), (6, 5.8, .3, 1.4)):
            k.c(a, b, 8.3, w, h, .4, "i")
        k.c(10.6, 5.6, 8.7, 2.8, 2.8, .9, "s").c(10.6, 5.6, 8.7, 2.8, 2.8, .9, "s", ("z", 45)).c(10.6, 5.6, 9.3, 1.2, 1.6, .4, "r")
        k.box(9.6, 2.2, 8.4, 10.4, 5, 8.9, "r").box(10.8, 1.6, 8.4, 11.6, 5, 8.9, "r")
    return _scroll(n, 0xF0DCAC, 0xB07A3A, 0xC82A2E, m, 0x8A1E24)


@item
def association_charter(n):
    """The Association's charter, rolled and tied: white parchment, blue ribbon, silver seal."""
    k = Kit(n, a=(0xEEE4CC, "paper"), d=(0xC8B894, "paper"), b=(0x3A8AD8, "cloth"), s=(0xD0D8E4, "metal"), g=(0x3FD0FF, "glow"), i=(0x6A5A44, "ink"))
    for w, r, p in ((12, 2.2, "a"), (12.4, 1.5, "d")):
        k.box(8 - w / 2, 8 - r, 8 - r * .62, 8 + w / 2, 8 + r, 8 + r * .62, p).box(8 - w / 2, 8 - r * .62, 8 - r, 8 + w / 2, 8 + r * .62, 8 + r, p)
    k.box(1.5, 7.4, 7.4, 14.5, 8.6, 8.6, "i").box(2.4, 5.4, 9.2, 13.6, 6, 10.6, "a").box(2.4, 4.6, 10.2, 13.6, 5.8, 10.7, "a")
    k.box(6.8, 5.5, 5.5, 9.2, 10.5, 10.5, "b").c(8, 8, 10.8, 3, 3, .8, "s").c(8, 8, 10.8, 3, 3, .8, "s", ("z", 45)).c(8, 8, 11.3, 1.4, 1.4, .5, "g", ("z", 45), glow=True)
    k.box(7, 2.6, 10.4, 7.8, 6.6, 10.9, "b", ("z", -22.5, (7.4, 6.6, 10.6))).box(8.2, 2.2, 10.4, 9, 6.6, 10.9, "b", ("z", 22.5, (8.6, 6.6, 10.6)))
    return k


def _slip(n, stamped):
    k = Kit(n, a=(0xF0E6CC, "paper"), d=(0xC8B894, "paper"), i=(0x4A3E34, "ink"), b=(0xB8863A, "metal"), r=(0xC82A2A, "skin"), g=(0xFF7A6A, "skin"))
    k.box(3.4, 2.4, 7.4, 12.6, 14, 8, "d").box(3.6, 2, 7.9, 12.8, 13.6, 8.4, "a").box(3.6, 1.4, 8.2, 12.8, 2.4, 8.9, "a").c(12, 12.8, 8.5, 2, .4, 1.4, "d", ("z", -45))
    for y, w in ((11.4, 5), (9.8, 7), (8.6, 6.2), (7.4, 7), (6.2, 4)):
        k.box(4.6, y - .25, 8.3, 4.6 + w, y + .25, 8.6, "i")
    k.box(9.4, 10.6, 8.3, 11.8, 12.8, 8.6, "i").box(9.9, 11.1, 8.5, 11.3, 12.3, 8.7, "a").c(8, 13.4, 8.8, 1.2, 1.2, 1.2, "b", ("z", 45))
    if stamped:
        k.ring(9.6, 5, 8.7, 2, .7, .5, "r", n=8).c(9.6, 5, 8.7, 2.6, .7, .5, "r", ("z", 45)).c(9.6, 5, 8.7, .7, 2.6, .5, "g", ("z", 45))
    return k


@item
def bounty_slip(n):
    """A bounty slip: two sheets under a brass pin, a sketch of the target, terms below."""
    return _slip(n, False)


@item
def bounty_slip_stamped(n):
    """The same slip with the red completion stamp."""
    return _slip(n, True)


@item
def torn_ticket(n):
    """Half a train ticket: cream card, a red line, punched twice, torn at one end."""
    k = Kit(n, a=(0xE8D8A8, "paper"), d=(0xC0A870, "paper"), r=(0xB83028, "ink"), i=(0x3E342A, "ink"))
    rows = [(-6, 3.4), (-6, 4.6), (-6, 3.8), (-6, 5.4), (-6, 4.4), (-6, 5.2)]
    k.plate(rows, "d", z=7.6, th=.7).plate([(a + .4, b - .4) for a, b in rows], "a", z=8.1, th=.7)
    k.box(2.6, 9.6, 8.3, 11, 10.2, 8.6, "r").box(2.6, 5.8, 8.3, 11.4, 6.3, 8.6, "r").box(3, 7.2, 8.3, 4, 8.8, 8.6, "i").box(4.6, 7.2, 8.3, 5, 8.8, 8.6, "i").box(5.6, 7.8, 8.3, 8.6, 8.2, 8.6, "i").box(5.6, 7.1, 8.3, 7.6, 7.4, 8.6, "i")
    k.c(10, 8, 8.4, 1.1, 1.1, .5, "i", ("z", 45)).c(2.8, 10.4, 8.4, .8, .8, .5, "i", ("z", 45))
    for x, y in ((12.4, 9.8), (13.2, 7.2), (12.8, 5.6)):
        k.c(x, y, 7.8, 1, .4, .4, "d", ("z", 22.5))
    return k


@item
def binding_talisman(n):
    """A binding talisman: yellow paper in a wooden frame, blue script that crawls, a red head band."""
    return _talisman(n, False)


@item
def talisman_scrap(n):
    """A burnt scrap of the same paper, the script still trying to finish its word."""
    return _talisman(n, True)


def _talisman(n, torn):
    k = Kit(n, a=(0xE4C868, "paper"), d=(0xA88A3A, "paper"), g=(0x5AB8FF, "glow"), r=(0xB0302A, "cloth"), w=(0x5E4028, "wood"), b=(0x2A1E18, "worn"))
    if torn:
        k.plate([(-2, 1), (-3, 2.5), (-3.4, 3), (-3.4, 3.4), (-3.4, 3.4), (-3.4, 3), (-3.4, 2.4), (-3, 1), (-2.4, -.6)], lambda x, j: "b" if j == 0 or j > 6 or x > 2.4 else "a", th=.7, bulge=.8)
        for x, y, w, h in ((7, 10.4, 2.4, .5), (7.6, 9, .5, 2.6), (6.4, 8, 2, .5), (8.6, 7, .5, 2), (7, 6, 1.8, .5)):
            k.c(x, y, 9.1, w, h, .5, "g", glow=True)
        for x, y in ((11.6, 11.4), (12.6, 9), (6, 2.6)):
            k.c(x, y, 8.4, .7, .7, .4, "b", ("z", 45))
        k.c(11, 12.6, 8.4, .5, .5, .5, "g", ("z", 45), glow=True)
        return k
    k.box(4, 1.6, 7.6, 12, 14.4, 8.2, "a").box(3.4, 1.2, 7.3, 4.2, 14.8, 8.7, "w").box(11.8, 1.2, 7.3, 12.6, 14.8, 8.7, "w").box(3, 13.4, 7.1, 13, 15, 8.9, "r").box(3, 1, 7.1, 13, 1.9, 8.9, "w")
    for x, y, w, h in ((8, 12, 5, .5), (8, 10.4, .6, 3), (6.4, 9.6, 2, .5), (9.8, 9, 2.2, .5), (6.2, 7.6, .5, 2.6), (8.4, 7.2, 3, .5), (9.8, 6, .5, 2), (8, 4.8, 4.4, .5), (8, 3.6, .6, 1.8), (6.2, 3.2, 1.4, .5), (9.8, 3.2, 1.4, .5)):
        k.c(x, y, 8.4, w, h, .5, "g", glow=True)
    k.c(8, 14.2, 9.1, 1.6, 1.6, .6, "d", ("z", 45)).box(5.2, .2, 7.8, 5.8, 1.2, 8.3, "r").box(10.2, 0, 7.8, 10.8, 1.2, 8.3, "r")
    return k


@item
def hunter_license(n):
    """A Hunter License: a slim System-blue card with a portrait window, chip and glowing edge."""
    k = Kit(n, a=(0x1E3A5A, "metal"), d=(0x122438, "metal"), g=(0x3FD0FF, "glow"), w=(0xD8ECF8, "ink"), y=(0xE8B83A, "metal"), s=(0xC89A78, "skin"))
    k.box(2, 4, 7.5, 14, 12, 8.3, "a").box(1.6, 4.4, 7.6, 14.4, 11.6, 8.2, "g", glow=True).box(2.4, 3.6, 7.6, 13.6, 12.4, 8.2, "g", glow=True).box(2.6, 10.4, 8.2, 13.4, 11.6, 8.6, "d")
    k.box(3, 5.2, 8.2, 6.6, 9.8, 8.6, "w").box(3.8, 7.2, 8.5, 5.8, 9.2, 8.8, "s").box(3.4, 5.4, 8.5, 6.2, 7, 8.8, "d").box(3.7, 8.8, 8.6, 5.9, 9.5, 8.9, "d")
    for y, w in ((9.2, 5), (8, 4), (6.8, 5.4)):
        k.box(7.6, y - .2, 8.2, 7.6 + w, y + .2, 8.5, "w")
    k.box(11.4, 4.8, 8.2, 13, 6, 8.7, "y").box(3, 10.8, 8.5, 7, 11.2, 8.7, "g", glow=True).c(12.4, 11, 8.7, .9, .9, .4, "g", ("z", 45), glow=True)
    k.box(3, 7, 7.2, 13, 9, 7.6, "d")
    return k


@item
def regional_map(n):
    """A regional map, half unfolded: creases, a blue river, red pins and a small brass compass on it."""
    k = Kit(n, a=(0xE0BE84, "paper"), d=(0xB88E54, "paper"), b=(0x3AA8C8, "ink"), g=(0x7A9A4A, "leaf"), r=(0xC83A2A, "gem"), y=(0xD8A83A, "metal"), i=(0x5A4028, "ink"))
    for i in range(4):
        x = 1.8 + i * 3.1
        k.box(x, 3 + (i % 2) * .4, 7.4 + (i % 2) * .7, x + 3.2, 13 + (i % 2) * .4, 8 + (i % 2) * .7, "a" if i % 2 else "d")
    for x, y, h in ((2.6, 10.4, 2.4), (4.8, 9, 1.6), (6.4, 8, 1.4), (8.6, 7, 2.6), (10.6, 5.4, 1.2), (12.4, 4.8, 1.2)):
        k.c(x, y, 8.4, 2.4, h * .5, 1.2, "b")
    for x, y, w in ((4, 6, 2.6), (10.4, 10.6, 3), (6.4, 11.4, 1.6)):
        k.c(x, y, 8.4, w, w * .6, 1.1, "g")
    for x, y in ((4.6, 11.6), (11.6, 8)):
        k.c(x, y, 9.6, .4, .4, 1.6, "i").c(x, y, 10.4, 1.1, 1.1, 1.1, "r", ("z", 45))
    k.ring(8.4, 4.8, 9.2, 1.4, .6, .8, "y", n=8).c(8.4, 4.8, 9.2, .4, 2, .5, "r", ("z", 22.5))
    return k


@item
def skillbook(n):
    """A skill book: blue leather, gold corners, a System gem set in the cover, a ribbon between the pages."""
    k = Kit(n, a=(0x23479A, "skin"), d=(0x152C66, "skin"), g=(0xE2B040, "metal"), p=(0xF0E8D4, "paper"), e=(0x3FD0FF, "glow"), r=(0xC83A3A, "cloth"))
    k.box(3.4, 2, 6, 12.6, 14, 6.9, "a").box(3.4, 2, 9.1, 12.6, 14, 10, "a").box(3, 2, 6, 4.2, 14, 10, "d").box(2.6, 2.4, 6.6, 3.4, 13.6, 9.4, "d").box(4, 2.6, 6.8, 12, 13.4, 9.2, "p")
    for x in (3.3, 11.1):
        for y in (1.9, 12.5):
            k.box(x, y, 9.4, x + 1.6, y + 1.6, 10.3, "g").box(x, y, 5.7, x + 1.6, y + 1.6, 6.6, "g")
    k.ring(8, 8, 10.1, 2.7, .6, .6, "g", n=8).c(8, 8, 10.2, 2.6, 2.6, .7, "e", ("z", 45), glow=True).c(8, 8, 10.6, 1.2, 1.2, .5, "p", ("z", 45), glow=True)
    for y in (5, 8, 11):
        k.box(2.3, y - .4, 6.4, 3.5, y + .4, 9.6, "g")
    for x, y in ((8, 11.6), (8, 4.4), (11.4, 8), (4.8, 8)):
        k.c(x, y, 10, .8, .8, .4, "g", ("z", 45))
    k.box(9.4, .8, 7.8, 10.2, 3, 8.2, "r").box(11.8, 7.4, 6.2, 12.9, 8.6, 9.8, "g")
    return k


# ================================================================ packs, belts and worn things

def _pack(n, a, d, t, metal, roll, gem=None, tall=False):
    k = Kit(n, a=(a, "skin"), d=(d, "skin"), t=(t, "wrap"), m=(metal, "metal"), r=(roll, "cloth"), g=(gem or 0xE8D8B0, "glow" if gem else "paper"))
    top = 12 if not tall else 13
    k.box(3.6, 2, 5, 12.4, top, 10, "a").box(4.2, 1.6, 5.4, 11.8, 2.4, 9.8, "d").box(4.6, 2.6, 9.8, 11.4, 7, 11.8, "a").box(4.4, 6.4, 9.8, 11.6, 7.6, 12.1, "d")
    k.box(3.4, top - 3, 4.8, 12.6, top + .6, 10.4, "d").box(3.8, top - 4.2, 9.8, 12.2, top - .4, 10.8, "d")
    for x in (5, 10):
        k.box(x, 3, 10.4, x + 1, top + .8, 11.2 if x else 0, "t").c(x + .5, 7.8, 11.6, 1.5, 1.2, 1.4, "m")
    for s in (-1, 1):
        k.box(8 + s * 4.4 - .6, 3, 6, 8 + s * 4.4 + 1.2 * (s > 0) + .2, 7, 9, "a").arc((8 + s * 2.6, top - .6, 5), (8 + s * 3.6, 8, 1.6), (8 + s * 3, 2.6, 5), .5, .5, "t", n=6, step=.8)
    return k


@item
def leather_satchel(n):
    """A leather satchel: one deep flap, a brass buckle and a shoulder strap."""
    k = Kit(n, a=(0x9A5E34, "skin"), d=(0x6A3C20, "skin"), t=(0x4A2A18, "wrap"), m=(0xD8AA48, "metal"), l=(0xBE7E4A, "skin"))
    k.box(3, 2, 6, 13, 10, 10, "a").box(3.6, 1.6, 6.4, 12.4, 2.4, 9.6, "d").box(2.8, 7, 5.8, 13.2, 10.6, 10.4, "d").box(3.4, 4.4, 10, 12.6, 10, 10.8, "l").box(4.4, 3.6, 10, 11.6, 4.8, 10.7, "l")
    k.box(7.2, 2.8, 10.6, 8.8, 7.4, 11.2, "t").ring(8, 5.2, 11.2, 1.2, .5, .5, "m", n=8).box(7.7, 4, 11, 8.3, 6.4, 11.5, "m")
    k.arc((3.4, 9.6, 8), (8, 19, 8), (12.6, 9.6, 8), .55, .55, "t", n=8, step=.8)
    for x in (3.4, 12.6):
        k.ring(x, 9.4, 8, .9, .4, .6, "m", n=8)
    for x in range(4):
        k.box(4.2 + x * 2.2, 9.2, 10.7, 5 + x * 2.2, 9.5, 11, "t")
    k.box(2.4, 2.6, 6.8, 3.2, 6.4, 9.2, "d").box(12.8, 2.6, 6.8, 13.6, 6.4, 9.2, "d")
    return k


@item
def hunters_pack(n):
    """A hunter's pack: green canvas, side pouches, a bedroll strapped on top and a coil of rope."""
    k = _pack(n, 0x4E7A52, 0x34543A, 0x7A5232, 0xD0A448, 0xB89A6A)
    k.box(3, 12.6, 5.6, 13, 14.6, 9.4, "r").box(3, 13, 5.2, 13, 14.2, 9.8, "r").box(2.6, 13.2, 6.6, 3.2, 14, 8.4, "g").box(12.8, 13.2, 6.6, 13.4, 14, 8.4, "g")
    for x in (5, 10):
        k.box(x, 12.2, 4.9, x + 1, 15, 10.2, "t")
    k.ring(13.8, 5.4, 7.6, 1.6, .7, 1, "g", axis="x", n=8)
    return k


@item
def rank_pack(n):
    """A ranked hunter's pack: navy, silver fittings, the System's light in the flap."""
    k = _pack(n, 0x2A4478, 0x1A2C54, 0x8A98B0, 0xD8E0EC, 0x3A5A9A, gem=0x3FD0FF, tall=True)
    k.c(8, 10.4, 11, 3, 3, .8, "m", ("z", 45)).c(8, 10.4, 11.5, 1.8, 1.8, .6, "g", ("z", 45), glow=True).box(5.4, 4.4, 11.7, 10.6, 4.9, 12.1, "g", glow=True)
    k.box(3.2, 13.4, 5.4, 12.8, 14.2, 9.8, "m").box(6.6, 13.8, 6.8, 7.2, 15.4, 8.2, "t").box(8.8, 13.8, 6.8, 9.4, 15.4, 8.2, "t").box(6.6, 15, 6.8, 9.4, 15.6, 8.2, "t")
    return k


@item
def leather_belt(n):
    """A coiled leather belt: tooled, stitched, a big square brass buckle in front."""
    k = Kit(n, a=(0x8A5430, "skin"), d=(0x5E361C, "skin"), t=(0xC89A6A, "wrap"), m=(0xE0B04A, "metal"), l=(0xFFE49A, "metal"))
    k.ring(8, 8, 8, 5.2, 1, 3.4, lambda i: "a" if i % 2 else "d", axis="y", n=16).ring(8, 9.4, 8, 5.3, 1, .4, "t", axis="y", n=16).ring(8, 6.6, 8, 5.3, 1, .4, "t", axis="y", n=16)
    k.box(5.4, 5.6, 13, 10.6, 6.6, 14.4, "m").box(5.4, 9.4, 13, 10.6, 10.4, 14.4, "m").box(5.4, 5.6, 13, 6.4, 10.4, 14.4, "m").box(9.6, 5.6, 13, 10.6, 10.4, 14.4, "m").box(7.7, 6.4, 13.4, 8.4, 9.6, 14.7, "l")
    for x in (6, 10):
        for y in (6.1, 9.9):
            k.c(x, y, 14.5, .6, .6, .4, "l")
    k.box(10.6, 6.6, 12.4, 13.4, 9.4, 13.2, "a").c(4, 8, 12.2, 1, 3.9, 1.4, "d")
    for s in (-1, 1):
        k.c(8 + s * 5.6, 8, 8, .7, 1.4, 1.4, "m", ("x", 45))
    return k


@item
def iron_gauntlets(n):
    """The iron gauntlets, one standing on its cuff: four plated fingers, thumb, knuckle studs, leather palm."""
    k = Kit(n, a=(0xA8AEB8, "metal"), d=(0x6A707C, "worn"), l=(0xDCE2EA, "metal"), b=(0xC8964A, "metal"), w=(0x5A3A26, "skin"), r=(0xC83A2A, "gem"))
    for y, r, p in ((1.4, 4, "d"), (2.6, 3.7, "a"), (4, 3.3, "a")):
        k.box(8 - r, y, 8 - r * .75, 8 + r, y + 1.5, 8 + r * .75, p).box(8 - r * .75, y, 8 - r * .95, 8 + r * .75, y + 1.5, 8 + r * .95, p)
    k.box(3.8, 2.4, 4.8, 12.2, 3, 11.4, "b").box(5, 5.2, 5.8, 11, 9.6, 10, "a").box(5.4, 5.4, 5.2, 10.6, 9.4, 6, "w").box(5.6, 5.8, 9.8, 10.4, 7, 10.8, "l").box(5.4, 7.2, 9.8, 10.6, 8.6, 10.9, "l")
    for i in range(4):
        x = 5 + i * 1.55
        h = (3, 3.8, 3.6, 2.8)[i]
        k.box(x, 9.4, 8.4, x + 1.35, 10.8, 11, "l").c(x + .68, 10.2, 11.2, .7, .7, .6, "b", ("z", 45))
        k.box(x + .05, 10.6, 7.6, x + 1.3, 9.8 + h * .55, 10.2, "a").box(x + .1, 9.9 + h * .55, 7.2, x + 1.25, 10 + h, 9.6, "d").box(x + .1, 10 + h, 7.2, x + 1.25, 10.7 + h, 9.2, "l")
    k.tube([(11, 6.4, 8), (13, 8, 8.4), (13.2, 10.4, 8.8)], [1, .85, .7], lambda f: "a" if f < .5 else "l", step=.9)
    k.c(8, 7.6, 11, 1.6, 1.6, .6, "r", ("z", 45))
    return k


@item
def mismane_mantle(n):
    """The Mismane mantle on its stand: a collar of dark red mane over an ochre cape, gold clasp."""
    k = Kit(n, a=(0xB8803E, "skin"), d=(0x8E5E2A, "skin"), m=(0x7A241E, "fur"), n=(0x4A1614, "fur"), g=(0xE2B040, "metal"), e=(0xFFC84A, "glow"))
    for y, r in ((1.6, 5.6), (3.6, 5.2), (5.6, 4.7), (7.6, 4.1)):
        k.box(8 - r, y, 8 - r * .55, 8 + r, y + 2.1, 8 + r * .55, "a").box(8 - r * .7, y, 8 - r * .8, 8 + r * .7, y + 2.1, 8 + r * .8, "d" if int(y) % 4 == 1 else "a")
    for i in range(12):
        t = i * .5236
        c, s = math.cos(t), math.sin(t)
        k.c(8 + 4.2 * c, 9.8, 8 + 3.4 * s, 2, 3.4, 2, "m" if i % 3 else "n", ("z", 22.5 * (1 if c < 0 else -1) * -1)).c(8 + 2.8 * c, 11.6, 8 + 2.4 * s, 1.7, 3, 1.7, "n" if i % 2 else "m")
    k.c(8, 8.8, 12, 2.4, 2.4, 1, "g", ("z", 45)).c(8, 8.8, 12.6, 1.2, 1.2, .6, "e", ("z", 45), glow=True)
    for x in (4, 6.6, 9.4, 12):
        k.c(x, 1.6, 10.4 if 5 < x < 11 else 8.8, 1.2, 1.4, .8, "d", ("z", 22.5))
    return k


@item
def wyvern_saddle(n):
    """A wyvern saddle: high pommel and back, scale leather, stirrups and a bedroll ring."""
    k = Kit(n, a=(0x5E3E2A, "skin"), d=(0x3A261C, "scale"), l=(0x9A6E48, "skin"), m=(0xC0C6CE, "metal"), g=(0xE2A83A, "metal"), t=(0x2E1E16, "wrap"))
    k.box(4.4, 7, 3, 11.6, 8.6, 13, "a").box(5, 8.4, 4, 11, 9.4, 11.6, "l").box(4.6, 8.4, 11.2, 11.4, 12.4, 13, "a").box(5.4, 12.2, 11.6, 10.6, 13.2, 13, "l").box(5.8, 8.4, 2.6, 10.2, 11.4, 4.2, "a").box(7, 11, 2.4, 9, 13, 3.8, "g")
    for s in (-1, 1):
        k.box(8 + s * 3.4, 3.6, 4, 8 + s * 4.6, 8, 11.6, "d").box(8 + s * 3.8, 5.4, 5.4, 8 + s * 5, 7.6, 10, "a").box(8 + s * 4.6, 2, 7.2, 8 + s * 5, 7, 8.2, "t").ring(8 + s * 4.8, 1.8, 7.7, 1.3, .5, .8, "m", axis="x", n=8)
        for z in (4.8, 10.8):
            k.c(8 + s * 4.8, 7, z, .6, .9, .9, "g", ("x", 45))
        k.c(8 + s * 3.4, 12.8, 12.3, 1.2, 2, 1.2, "g", ("z", -22.5 * s))
    k.box(3.4, 6.4, 8.8, 12.6, 7.2, 9.8, "t").ring(8, 10.4, 13.4, 1.4, .5, .6, "m", n=8)
    return k


# ================================================================ dragon eggs

def _egg(n, a, d, l, glow, deco):
    """A wyrm egg on its scrap of nest; the shell says which kind is inside."""
    k = Kit(n, a=(a, "scale"), d=(d, "scale"), l=(l, "bone"), g=(glow, "glow"), t=(0x6A4E32, "wood"), u=(0x8A6C46, "wood"))
    k.ring(8, 2.4, 8, 4, 1.5, 1.4, lambda i: "t" if i % 2 else "u", axis="y", n=16)
    for i in range(8):
        q = i * .785 + .2
        k.c(8 + 4.8 * math.cos(q), 3, 8 + 4.8 * math.sin(q), 3, .6, .6, "u" if i % 2 else "t", ("y", (22.5, 45, -45, -22.5)[i % 4]))
    for y, r, p in ((2, 3.2, "d"), (3.4, 4, "d"), (4.8, 4.4, "a"), (6.2, 4.4, "a"), (7.6, 4.1, "a"), (9, 3.6, "a"), (10.4, 2.9, "a"), (11.8, 2.1, "l"), (13, 1.2, "l")):
        k.box(8 - r, y, 8 - r * .62, 8 + r, y + 1.45, 8 + r * .62, p).box(8 - r * .62, y, 8 - r, 8 + r * .62, y + 1.45, 8 + r, p)
    deco(k)
    return k


def _spots(part, pts, s=1.3, glow=False, rot=45):
    def f(k):
        for x, y, z in pts:
            k.c(x, y, z, s, s, s, part, ("z", rot), glow=glow)
    return f


def _egg_ember(k):
    for x, y, h, a in ((6.4, 5, 3, 22.5), (7.4, 7.6, 3, -22.5), (6.6, 10, 2.4, 22.5), (10, 5.6, 2.6, -22.5), (9.4, 8, 2.6, 22.5)):
        k.c(x, y, 12.2 - max(0, y - 6) * .32, .6, h, .7, "g", ("z", a), glow=True)
    for s in (-1, 1):
        k.arc((8 + s * 2.6, 11, 8), (8 + s * 5, 11.4, 8), (8 + s * 4, 14.4, 7.6), .8, .3, "l", n=4, step=.8)


def _egg_stone(k):
    for x, y, z, s in ((5, 5, 11.4, 2.2), (10, 6.6, 11.6, 2), (7, 9.6, 10.8, 1.8), (12, 5, 8.6, 2), (4.2, 8, 9, 1.8), (10, 10.8, 9.6, 1.5)):
        k.c(x, y, z, s, s, s, "l", ("y", 45)).c(x, y + s * .5, z, s * .7, .5, s * .7, "g")


def _egg_ice(k):
    for x, z, ax, a in ((5.4, 9, "z", 22.5), (10.6, 9, "z", -22.5), (8, 10.8, "x", 22.5), (8, 5.4, "x", -22.5)):
        k.box(x - .6, 8, z - .6, x + .6, 13.4, z + .6, "l", (ax, a, (x, 8, z)), glow=True)
    _spots("g", ((6, 5, 12), (9.8, 6.4, 12.2), (7.8, 8.2, 12)), 1, True)(k)


def _egg_reed(k):
    for x, a in ((5, 22.5), (7, -22.5), (9, 22.5), (11, -22.5)):
        k.box(x - .3, 2.6, 11.6, x + .3, 9.4, 12.2, "g", ("z", a, (x, 3, 12)))
    _spots("l", ((5.6, 8, 11.2), (10.4, 6, 11.8), (8, 10, 11)), 1.4)(k)


def _egg_gloom(k):
    _spots("g", ((6, 5.4, 12), (8.4, 7.4, 12.2), (10.4, 5, 11.6), (6.8, 9.4, 11.2), (9.4, 10, 10.8), (12, 7, 9), (4, 7, 9)), 1, True)(k)
    for x, z, h in ((6, 9.4, 2), (9.6, 9, 2.6), (8, 6.6, 1.6)):
        k.c(x, 12 + h / 2, z, .7, h, .7, "l").c(x, 12.4 + h, z, 2, .8, 2, "g", ("y", 45), glow=True)


def _egg_storm(k):
    for x, y, a in ((6.6, 10.4, -22.5), (7.6, 8.6, 45), (6.8, 6.8, -22.5), (8, 5, 45), (9.8, 9, 22.5), (10.4, 7, -45)):
        k.c(x, y, 12.2 - max(0, y - 6) * .32, .6, 2.6, .6, "g", ("z", a), glow=True)
    k.ring(8, 7.4, 8, 4.5, .7, .8, "l", axis="y", n=16)


def _egg_hail(k):
    _spots("l", ((5.4, 4.8, 11.6), (8, 6, 12.4), (10.6, 4.6, 11.6), (6.6, 8, 12), (9.6, 8.4, 11.8), (8, 10.4, 10.8), (12.2, 7, 8.4), (3.8, 6.4, 8.6), (5, 10, 9.4)), 1.5)(k)
    _spots("g", ((6.8, 6.4, 12.4), (9.4, 6.6, 12.4), (8, 8.8, 12)), .7, True)(k)


for _n, *_c in (("cinderhorn_drake", 0x4A2A26, 0x2E1A1A, 0xC8B090, 0xFF7A2A, _egg_ember), ("cragback_drake", 0x7A7266, 0x56504A, 0x9A9488, 0x7A9A4A, _egg_stone),
                ("rimecrest_wyvern", 0x8AC0E0, 0x5A90B8, 0xE8FAFF, 0xC8FFFF, _egg_ice), ("reedmire_wyvern", 0x6A7A3E, 0x46542A, 0xC8B87A, 0x9AB84A, _egg_reed),
                ("gloomhollow_wyvern", 0x3A2A52, 0x241A36, 0x8A6AB0, 0x7AF0E0, _egg_gloom), ("stormthread_serpent", 0x2E5080, 0x1E3458, 0x9AC0E0, 0xE0F8FF, _egg_storm),
                ("hailwing_drake", 0xB0B8C4, 0x7E8896, 0xF4F8FC, 0x9AD8FF, _egg_hail)):
    ITEMS[f"{_n}_egg"] = lambda n, c=_c: _egg(n, *c)


# ================================================================ output

GEN = {"thirdperson_righthand": {"rotation": [70, 180, 0], "translation": [0, 3, 2.5], "scale": [0.5] * 3},
       "firstperson_righthand": {"rotation": [0, -65, 15], "translation": [0, 3.6, 0], "scale": [0.42] * 3},
       "firstperson_lefthand": {"rotation": [0, 115, -15], "translation": [0, 3.6, 0], "scale": [0.42] * 3},
       "ground": {"rotation": [0, 0, 0], "translation": [0, 2, 0], "scale": [0.55] * 3},
       "gui": {"rotation": [18, -28, 0], "translation": [0, 0, 0], "scale": [0.95] * 3},
       "fixed": {"rotation": [0, 180, 0], "translation": [0, 0, 0], "scale": [0.95] * 3},
       "head": {"rotation": [0, 180, 0], "translation": [0, 13, 7], "scale": [1] * 3}}
# Owner 2026-12-24: the ring and the crown looked "too 3d to be minecraft", the other items are fine as they are.
BLOCKY = {"copper_ring", "silver_ring", "gold_ring", "pyre_crown", "spine_ring", "jarls_torc"}
# ================================================================ biome lords (§22j)

@item
def dawn_tine(n):
    """A broken antler tine: grooved, forked, moss at the break and first light in the grain."""
    k = Kit(n, a=(0x967450, "bone"), d=(0x644A30, "bone"), t=(0xD8BE8C, "bone"), m=(0x5C863E, "leaf"), g=(0xFFE896, "glow"))
    k.arc((4.4, 2, 8), (5, 8, 8), (11.4, 14.4, 7), 1.7, .5, lambda f: "d" if f < .2 else "a" if f < .8 else "t", n=6)
    k.arc((5.6, 6.6, 8), (3.4, 9, 9), (3, 13, 9.6), 1.1, .35, lambda f: "a" if f < .7 else "t", n=4).arc((8, 10.4, 7.6), (11, 10, 8), (13.6, 11.4, 8.6), .9, .3, "a", n=3)
    k.c(4.4, 1.6, 8, 3.8, 1.4, 3.6, "m").c(5.8, 2.8, 9, 1.6, 1.2, 1.4, "m", ("z", 22.5)).c(3.2, 3, 7.4, 1.2, 1.6, 1.2, "m")
    for x, y, z in ((5, 5, 9.4), (6, 7.8, 9.2), (8, 10.4, 8.6), (9.8, 12.6, 8), (3.4, 10.6, 9.9)):
        k.c(x, y, z, .5, 1.3, .4, "g", ("z", -22.5), glow=True)
    return k


@item
def golden_hide(n):
    """A folded hide as bright as beaten gold; the dark mane still runs along one edge."""
    k = Kit(n, a=(0xDEA43E, "fur"), l=(0xFAD07A, "fur"), d=(0x9A6420, "fur"), m=(0x70391C, "fur"), n=(0x46210F, "fur"), s=(0xE6C49C, "skin"))
    k.box(2.6, 4, 5, 13.4, 5.6, 12, "a").box(3, 5.6, 5.4, 13, 7, 11.6, "s").box(2.8, 7, 5.2, 13.2, 8.8, 11.8, "a").box(3.4, 8.8, 5.8, 12.6, 9.6, 11.2, "l")
    for i in range(7):
        x = 3.2 + i * 1.6
        k.c(x, 8.6 + (i % 2) * .5, 4.8, 1.7, 3.4, 1.8, "m" if i % 2 else "n", ("x", 22.5)).c(x + .3, 5.6, 4.4, 1.5, 3, 1.3, "n" if i % 2 else "m")
    for i, (x, z) in enumerate(((4, 12.2), (6.4, 12.4), (9, 12.2), (11.6, 12.4))):
        k.c(x, 5.2 + (i % 2) * 2.6, z, 1.6, 1.4, .8, "l" if i % 2 else "d")
    k.c(5, 9.9, 9, 2.4, .5, 1, "d", ("y", 22.5)).c(9.6, 9.9, 7.8, 2.8, .5, 1, "d", ("y", -22.5))
    return k


@item
def stone_needle(n):
    """A slate spine, four-sided and stepped to its point, red at the root where it was pulled out."""
    k = Kit(n, a=(0x868C98, "stone"), d=(0x565B68, "stone"), t=(0xD8DCE6, "stone"), r=(0xB03E30, "flesh"), s=(0x6E241E, "flesh"))
    y = 3.2
    for i, (h, w) in enumerate(((2.4, 2.6), (2.4, 2.2), (2.4, 1.8), (2.2, 1.35), (2, .9), (1.6, .5))):
        k.c(8, y + h / 2, 8, w, h + .1, w, "t" if i > 3 else "a" if i % 2 else "d", ("y", 45)).c(8, y + h / 2, 8, w * 1.25, h * .7, w * .5, "a" if i < 4 else "t")
        y += h
    k.c(8, 2.6, 8, 3.4, 1.8, 3.4, "r").c(8, 1.6, 8, 2.2, 1, 2.2, "s").c(6.4, 3.6, 8.8, 1, 1.4, 1, "r", ("z", 22.5)).c(9.8, 2, 7.2, 1, 1, 1, "s")
    k.c(8.9, 6.4, 9, .4, 3.6, .4, "t").c(7, 9, 9, .4, 2.6, .4, "d")
    return k


@item
def foxfire_wick(n):
    """A twist of white fur with a blue flame that stands still on it."""
    k = Kit(n, a=(0xE6E0D2, "fur"), d=(0xB4AA98, "fur"), b=(0x2878C8, "glow"), c=(0x58BEE8, "glow"), w=(0xE6FAFF, "glow"), r=(0xB44634, "wrap"))
    for i in range(6):
        k.c(8, 1.6 + i * .95, 8, 2.8 - i * .12, 1, 2.8 - i * .12, "a" if i % 2 else "d", ("y", 22.5 * (i % 3 - 1)))
    k.c(8, 4.4, 8, 3.2, .7, 3.2, "r")
    k.c(8, 8.4, 8, 3.8, 2.8, 3.8, "b", glow=True).c(8, 10.4, 8, 2.8, 2.6, 2.8, "c", ("y", 45), glow=True).c(8.3, 12.4, 8, 1.7, 2.2, 1.7, "c", glow=True).c(8.8, 14, 8, .8, 1.6, .8, "w", glow=True)
    k.c(8, 8.8, 10, 1.8, 2.6, .6, "w", glow=True).c(8, 8.8, 6, 1.8, 2.6, .6, "w", glow=True).c(5.4, 11, 8.6, .8, 1, .8, "c", glow=True).c(11, 12.4, 7.4, .6, .8, .6, "c", glow=True)
    return k


@item
def storm_pinion(n):
    """A great night-blue flight feather, barbs in steps, and lightning that never left the shaft."""
    k = Kit(n, a=(0x3A4870, "fur"), d=(0x232C4A, "fur"), l=(0x6E80B4, "fur"), q=(0xD6DAE6, "bone"), g=(0xFFE66E, "glow"))
    for i in range(12):
        y, w = 3.4 + i, (1.2, 2, 2.7, 3.2, 3.4, 3.4, 3.2, 2.9, 2.5, 2, 1.3, .7)[i]
        k.box(8 - w, y, 7.7, 7.8, y + 1.02, 8.2, "d" if i % 3 == 0 else "a", ).box(8.2, y - .4, 7.7, 8 + w * .8, y + .62, 8.2, "l" if i % 4 == 1 else "a")
    k.box(7.7, .6, 7.6, 8.3, 14.6, 8.5, "q").c(8, 3.4, 8, 2.4, 1.2, 1.4, "l", ("z", 22.5))
    for i, (x, y) in enumerate(((7.2, 4.6), (8.8, 6.4), (7.3, 8.2), (8.8, 10), (7.6, 11.8), (8.4, 13.4))):
        k.c(x, y, 8.6, .5, 2.2, .4, "g", ("z", 45 if i % 2 else -45), glow=True)
    return k


@item
def jarls_ice_heart(n):
    """A heart of blue ice held in black frozen ribs, a slow light inside."""
    k = Kit(n, a=(0x62AEE0, "gem"), l=(0xCDECFC, "gem"), d=(0x2C68A8, "gem"), g=(0xDCF6FF, "glow"), i=(0x30364A, "metal"))
    k.c(6, 10, 8, 4.4, 4, 4.4, "a").c(10, 10, 8, 4.4, 4, 4.4, "a").c(8, 7.6, 8, 7.2, 3.4, 4.8, "a").c(8, 5.2, 8, 5, 2.4, 4, "d").c(8, 3.4, 8, 2.8, 2, 2.6, "d").c(8, 2, 8, 1.2, 1.4, 1.2, "l")
    k.c(5.2, 11.2, 9.9, 2, 1.6, .8, "l").c(10.8, 11.4, 9.7, 1.6, 1.2, .8, "l").c(8, 8, 10.3, 2.4, 2.6, .5, "g", ("z", 45), glow=True)
    for y, r in ((11, 5), (8, 4.6), (5.2, 3.2)):
        k.box(8 - r, y, 5, 8 + r, y + .7, 5.7, "i").box(8 - r, y, 10.3, 8 - r + 2.4, y + .7, 11, "i").box(8 + r - 2.4, y, 10.3, 8 + r, y + .7, 11, "i").box(8 - r - .2, y, 5, 8 - r + .5, y + .7, 11, "i").box(8 + r - .5, y, 5, 8 + r + .2, y + .7, 11, "i")
    k.box(7.6, 3, 4.6, 8.4, 13.4, 5.4, "i").crystal(6.6, 11.6, 7.6, 3.6, .9, "a", "l").crystal(9.8, 11.4, 8.4, 2.8, .8, "a", "l")
    return k


@item
def vyre_venom_sac(n):
    """The swollen end of Vyre's tail: violet hide stretched over green light, the sting still in it."""
    k = Kit(n, a=(0x5E3E7C, "scale"), d=(0x38244E, "scale"), g=(0xA0EE46, "glow"), b=(0xE2D8BE, "bone"), s=(0x9A8A6A, "bone"))
    k.ball(8, 6.2, 8, 4.4, 4, 4.2, lambda f: "d" if f < .4 else "a")
    for x, y, z, w, h in ((8, 6.2, 11.9, 2.4, 3.2), (4, 6.4, 9.6, 1.2, 2.2), (12, 5.8, 9.4, 1.2, 2.6), (8, 6, 4, 2.6, 2.6)):
        k.c(x, y, z, w, h, .9, "g", ("z", 22.5), glow=True)
    for x in (6, 10):
        k.c(x, 7, 11.7, .7, 5, .8, "d", ("z", 22.5 if x < 8 else -22.5))
    k.c(8, 10.4, 8, 3.4, 1.4, 3.4, "d").c(8, 11.4, 8, 2.4, 1, 2.4, "a").arc((8, 11.6, 8), (8.4, 15, 8), (12.6, 14, 8), 1.1, .3, lambda f: "s" if f < .3 else "b", n=5).c(12.8, 12.6, 8, .5, .9, .5, "g", glow=True)
    return k


@item
def dawnwood_charm(n):
    """A disc cut from a dawnwood branch, a small sun let into it, on a cord of living vine."""
    k = Kit(n, a=(0x845C38, "wood"), d=(0x573A22, "wood"), g=(0xFFD66E, "glow"), m=(0x5C863E, "leaf"), l=(0x86B45A, "leaf"))
    k.plate([(-2, 2), (-3.4, 3.4), (-4.2, 4.2), (-4.6, 4.6), (-4.6, 4.6), (-4.6, 4.6), (-4.2, 4.2), (-3.4, 3.4), (-2, 2)], lambda x, j: "d" if abs(x) > 3.4 or j in (0, 8) else "a", th=1.8, top=10.6)
    k.c(8, 6.1, 9, 2.4, 2.4, .8, "g", ("z", 45), glow=True).c(8, 6.1, 9.1, 1.8, 1.8, .8, "g", glow=True)
    for i in range(8):
        t = i * math.pi / 4
        k.c(8 + 3 * math.cos(t), 6.1 + 3 * math.sin(t), 9, .7, .7, .5, "g", ("z", 45), glow=True)
    k.arc((5.2, 9.6, 8), (4.6, 15.6, 8), (8, 15.2, 8), .5, .45, "m", n=5).arc((10.8, 9.6, 8), (11.4, 15.6, 8), (8, 15.2, 8), .5, .45, "m", n=5)
    k.c(4.8, 12.6, 8.4, 1.8, .9, .5, "l", ("z", 45)).c(11.4, 13, 8.4, 1.8, .9, .5, "l", ("z", -45)).c(4.4, 3.2, 9, 1.6, 1.2, .8, "m")
    return k


@item
def goldhide_cloak(n):
    """The golden cloak on its stand, a lion's mane for a collar and two claws for a clasp."""
    k = Kit(n, a=(0xD69C3A, "fur"), d=(0x96622A, "fur"), l=(0xF6CA68, "fur"), m=(0x7E3E1C, "fur"), n=(0x4C2412, "fur"), t=(0xF2E8CC, "bone"))
    for y, r in ((1.2, 5.8), (3.2, 5.3), (5.2, 4.8), (7.2, 4.2), (9, 3.5)):
        k.box(8 - r, y, 5.4, 8 + r, y + 2.1, 7.4, "a" if int(y) % 2 else "l")
        for s in (-1, 1):
            k.box(8 + s * r - .9, y, 6.6, 8 + s * r + .9, y + 2.1, 10, "d" if int(y) % 2 else "a")
    for i in range(12):
        t = i * .5236
        c, s = math.cos(t), math.sin(t)
        k.c(8 + 4 * c, 11.4, 8 + 2.8 * s, 2.1, 3.2, 2.1, "m" if i % 3 else "n", ("z", 22.5 if c > 0 else -22.5)).c(8 + 2.6 * c, 13, 8 + 1.9 * s, 1.7, 2.6, 1.7, "n" if i % 2 else "m")
    for s in (-1, 1):
        k.arc((8 + s * .4, 11, 11), (8 + s * 1.8, 10.4, 11.4), (8 + s * 2, 8.8, 11.2), .55, .25, "t", n=3)
    return k


@item
def spine_ring(n):
    """A square band of slate with three of the queen's own spines on it."""
    k = Kit(n, a=(0x787E8C, "stone"), d=(0x50545F, "stone"), t=(0xE4E8F0, "stone"), r=(0xB8422E, "gem"))
    k.ring(8, 6.4, 8, 3.6, 1.6, 2.4, lambda i: "d" if i % 4 == 0 else "a", n=16)
    k.c(8, 11, 8, 2.4, 1.6, 2.6, "d").c(8, 11.2, 9.4, 1, 1, .5, "r")
    k.box(7, 11, 7, 9, 13, 9, "a").box(7, 13, 7, 8, 15, 8, "t").box(4, 10, 7, 5, 12, 9, "a").box(3, 12, 7, 4, 13, 8, "t").box(11, 10, 7, 12, 12, 9, "a").box(12, 12, 7, 13, 13, 8, "t")
    return k


@item
def tenth_lantern(n):
    """A fist-sized paper lantern on a belt hook: red ribs, blue light, a small bell under it."""
    k = Kit(n, p=(0xD6EEF4, "paper"), g=(0x86DCF6, "glow"), r=(0xBE402E, "wood"), d=(0x3A262C, "wood"), b=(0xCEA452, "metal"))
    k.box(4.6, 4.4, 4.6, 11.4, 11.4, 11.4, "p").box(4, 5.8, 4, 12, 10, 12, "p").c(8, 7.9, 8, 5, 3.4, 8.3, "g", glow=True).c(8, 7.9, 8, 8.3, 3.4, 5, "g", glow=True)
    for x in (4.4, 8, 11.6):
        for z in (3.8, 12.2):
            k.c(x, 7.9, z, .6, 4.6, .6, "r").c(z, 7.9, x, .6, 4.6, .6, "r")
    k.box(5, 11.4, 5, 11, 12.2, 11, "d").box(5.8, 12.2, 5.8, 10.2, 12.9, 10.2, "r").box(5, 3.6, 5, 11, 4.4, 11, "d")
    k.box(7.6, 12.9, 7.6, 8.4, 15.4, 8.4, "b").box(7.6, 15, 7.6, 10.4, 15.8, 8.4, "b").box(9.7, 13.6, 7.6, 10.5, 15.4, 8.4, "b")
    k.c(8, 2.6, 8, 1.4, 1.4, 1.4, "b").c(8, 1.4, 8, .5, 1.4, .5, "r")
    return k


@item
def roc_plume(n):
    """Two dark plumes on gold hooks, a chip of storm glass on each."""
    k = Kit(n, a=(0x3E4E7A, "fur"), d=(0x28304E, "fur"), l=(0x8494C4, "fur"), b=(0xE0B658, "metal"), g=(0xFFEA82, "glow"))
    for s in (-1, 1):
        x = 8 + s * 3.4
        for i, w in enumerate((.8, 1.3, 1.6, 1.7, 1.5, 1.2, .8, .4)):
            y = 10.4 - i * 1.15
            k.box(x - w, y - 1.2, 7.7, x + w, y, 8.2, "d" if i % 3 == 0 else "a").box(x - .2, y - 1.2, 8.1, x + .2, y, 8.6, "l")
        k.c(x, 11, 8, 1.4, 1.1, 1.2, "b").c(x, 12.4, 8, .5, 2, .5, "b").c(x + s * .7, 13.4, 8, 1.8, .5, .5, "b").c(x + s * 1.4, 12.8, 8, .5, 1.4, .5, "b")
        k.c(x, 9.6, 8.8, .9, .9, .5, "g", ("z", 45), glow=True).c(x + .7, 5.6, 8.5, .4, 1.6, .4, "g", ("z", 22.5), glow=True)
    return k


@item
def jarls_torc(n):
    """A heavy open collar of twisted black iron; ice has grown over both of its ends."""
    k = Kit(n, a=(0x5C6476, "metal"), d=(0x343A48, "metal"), l=(0x98A2B8, "metal"), i=(0x7CC4EE, "gem"), t=(0xE4F8FF, "gem"))
    k.ring(8, 8.6, 8, 5, 1.8, 2.2, lambda i: "d" if i % 2 else "a", n=13, a0=-62, a1=242)
    for i in range(6):
        t = math.radians(-40 + i * 52)
        k.c(8 + 5 * math.cos(t), 8.6 + 5 * math.sin(t), 9.3, 1.1, 1.1, .5, "l")
    for s in (-1, 1):
        k.crystal(8 + s * 2.8, 1.6, 8, 4.4, 1.3, "i", "t", glow=False).c(8 + s * 3, 4.6, 8, 2.8, 1.2, 2.8, "i").c(8 + s * 4.4, 3.4, 9, 1, 2, 1, "t", ("z", 22.5 * s))
    return k


@item
def broodmothers_fang(n):
    """A long curved fang in a cap of dark silver, venom still running in its groove."""
    k = Kit(n, b=(0xE4DAC0, "bone"), t=(0xFFF8E6, "bone"), s=(0xB49E78, "bone"), m=(0x605874, "metal"), l=(0xAAA0C4, "metal"), g=(0xA0EE46, "glow"))
    k.arc((7.4, 11, 8), (6.6, 5.6, 8), (10.8, 1, 8), 1.7, .35, lambda f: "s" if f < .15 else "b" if f < .75 else "t", n=6)
    k.c(7.4, 8.4, 9.6, .6, 3.4, .5, "g", glow=True).c(7.8, 5.2, 9.2, .5, 3, .5, "g", ("z", 22.5), glow=True).c(11, .8, 8, .6, .9, .6, "g", glow=True)
    k.box(5, 10.4, 5.8, 9.8, 12, 10.2, "m").box(5.4, 12, 6.2, 9.4, 13.4, 9.8, "m").box(4.8, 11.8, 5.6, 10, 12.4, 10.4, "l")
    for x in (5.4, 7.4, 9.4):
        k.c(x, 10, 10, .9, 1.4, .6, "l")
    k.ring(7.4, 14.4, 8, 1, .5, .7, "l", n=8)
    return k


# ================================================================ koi ponds (§46)

@item
def koi_feed(n):
    """A twist of paper tied with red thread, torn open at the front on a heap of pellets, two of them spilled."""
    k = Kit(n, p=(0xE6D6AE, "paper"), l=(0xF6ECD0, "paper"), s=(0xBCA278, "paper"), r=(0xC43628, "wrap"), b=(0xB06A32, "stone"), d=(0x7C4622, "stone"))
    k.box(4, 1, 4.5, 12, 2, 11.5, "s").box(3.5, 2, 4, 12.5, 6, 12, "p").box(4.5, 6, 5, 11.5, 8, 11, "p").box(5.75, 8, 6.25, 10.25, 9.5, 9.75, "l")
    k.box(6.5, 9.5, 7, 9.5, 10.5, 9, "r").box(6, 10.5, 6.5, 10, 11.5, 9.5, "l")
    k.box(4.8, 11.5, 7, 7.4, 13.5, 9, "l", ("z", 22.5, (6.1, 11.5, 8))).box(8.6, 11.5, 7, 11.2, 14, 9, "p", ("z", -22.5, (9.9, 11.5, 8)))
    k.box(5, 3, 3.4, 11, 6.5, 4.4, "d")
    for x, y, m in ((5.2, 3, "b"), (6.8, 3.2, "d"), (8.4, 3, "b"), (9.6, 3.4, "b"), (6, 4.6, "b"), (7.6, 4.8, "b"), (9, 4.7, "d"), (6.9, 5.9, "d"), (8.3, 6, "b")):
        k.box(x, y, 2.9, x + 1.3, y + 1.2, 4, m)
    k.box(4.2, 1, 1.4, 5.4, 2.1, 2.6, "b").box(10, 1, 0.8, 11.2, 2.1, 2, "d")
    mid = (8, 1, 8)                                     # drawn large, held small
    for e in k.els:
        for spot in (e["from"], e["to"], e.get("rotation", {}).get("origin", [])):
            spot[:] = [round(m + (v - m) * 0.72, 3) for v, m in zip(spot, mid)]
    return k


@item
def koi_pellet(n):
    """A pinch of pellets afloat."""
    k = Kit(n, b=(0xB06A32, "stone"), d=(0x7C4622, "stone"), l=(0xCC8A48, "stone"))
    for x, z, m, q in ((3, 5, "b", 2), (7, 3, "d", 2), (11, 6, "b", 2), (6, 8, "l", 2.25), (9.5, 10.5, "b", 2), (4, 11.5, "d", 2), (12.5, 12, "l", 1.75)):
        k.box(x - q / 2, 7, z - q / 2, x + q / 2, 7 + q * 0.8, z + q / 2, m)
    return k


@item
def koi_bucket(n):
    """An iron pail, water to the brim, a red and white koi arching out of it with its tail still under."""
    k = Kit(n, m=(0xB4B8C0, "steel"), d=(0x7E828C, "worn"), i=(0x54575F, "steel"), w=(0x3E7CC8, "gem"), f=(0xF0ECE2, "scale"), r=(0xD64A1E, "scale"),
            e=(0x16141C, "ink"), n=(0xFFF6E8, "paper"))
    for y, q in ((0.5, 3.2), (3, 3.8), (5.5, 4.4)):
        for a, b, c, g in ((8 - q, 8 - q, 8 + q, 9 - q), (8 - q, 7 + q, 8 + q, 8 + q), (8 - q, 9 - q, 9 - q, 7 + q), (7 + q, 9 - q, 8 + q, 7 + q)):
            k.box(a, y, b, c, y + 2.5, g, "m" if y != 3 else "d")
    k.box(5, 0.4, 5, 11, 1, 11, "d").box(4.6, 6.6, 4.6, 11.4, 7.2, 11.4, "w")
    for a, b, c, g in ((3.1, 3.1, 12.9, 4), (3.1, 12, 12.9, 12.9), (3.1, 4, 4, 12), (12, 4, 12.9, 12)):
        k.box(a, 7.6, b, c, 8.6, g, "i")
    k.box(10, 7, 7, 11.2, 9, 9, "f").box(9.6, 8.6, 6.8, 11.2, 10.6, 9.2, "f").box(8.2, 9.8, 6.6, 10.8, 12, 9.4, "r").box(6.2, 10.2, 6.6, 8.6, 12.4, 9.4, "f")
    k.box(4.6, 9.4, 6.8, 6.6, 11.8, 9.2, "r").box(3.6, 9.2, 7.2, 4.8, 10.8, 8.8, "f")
    k.box(5, 10.6, 6.5, 5.8, 11.4, 6.9, "e").box(5, 10.6, 9.1, 5.8, 11.4, 9.5, "e")
    k.box(7, 12.2, 7.8, 10, 13.8, 8.2, "n").box(6.4, 9.4, 4.6, 8, 9.8, 6.8, "n").box(6.4, 9.4, 9.2, 8, 9.8, 11.4, "n")
    return k


ICONLESS = {n for n in ITEMS if n.endswith("_egg")} | {"drake_scale", "serpent_scale", "koi_pellet"}


def write(path, data):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(data, separators=(",", ":")) + "\n", encoding="utf-8", newline="\n")


def build(n):
    k = ITEMS[n](n)
    return k.blocky() if n in BLOCKY else k


def main():
    only = None
    if "--preview" in sys.argv:
        at = sys.argv.index("--preview") + 1
        only = sys.argv[at + 1:]
        preview(sys.argv[at], only or list(ITEMS))
        return
    (ASSETS / "textures/item/detail").mkdir(parents=True, exist_ok=True)
    for n in ITEMS:
        k = build(n)
        k.sheet().save(ASSETS / f"textures/item/detail/{n}.png")
        t = f"projectzero:item/detail/{n}"
        model = {"credit": "Project Zero, our own design (tools/textures/items_3d.py)", "gui_light": "side"}
        if k.alpha:
            model["render_type"] = "minecraft:translucent"
        model.update(textures={"parts": t, "particle": t}, elements=k.finish(), display=GEN)
        write(ASSETS / f"models/item/detail/{n}.json", model)
        entry(n)
    print(len(ITEMS), "items")


def entry(n):
    """Points the item at its model and keeps the icon (and any overrides) it already had."""
    p = ASSETS / f"models/item/{n}.json"
    old = json.loads(p.read_text())
    if n in ICONLESS:
        return write(p, {"parent": f"projectzero:item/detail/{n}"})
    icon = old["perspectives"]["gui"] if "perspectives" in old else {"parent": "minecraft:item/generated", "textures": old["textures"]}
    new = {"loader": "forge:separate_transforms", "gui_light": "front", "base": {"parent": f"projectzero:item/detail/{n}"},
           "perspectives": {"gui": icon}}
    if "overrides" in old:
        new["overrides"] = old["overrides"]
    p.write_text(json.dumps(new, indent=2) + "\n", encoding="utf-8", newline="\n")


def preview(out, names, cols=8, s=11, yaw=-32, pitch=22):
    import numpy as np
    from PIL import Image, ImageDraw
    import render_model as rm
    W = 200
    img = Image.new("RGB", (W * cols, (W + 16) * math.ceil(len(names) / cols)), (52, 58, 70))
    d = ImageDraw.Draw(img)
    for i, n in enumerate(names):
        k = build(n)
        tex = np.array(k.sheet())
        els = k.finish()
        quads = [([rm.rotate(c, e.get("rotation")) for c in rm.face_quad(f, e["from"], e["to"])], tex, fd["uv"], 0, f, e.get("shade", True))
                 for e in els for f, fd in e["faces"].items()]
        cam = rm.Camera(yaw=yaw, pitch=pitch, scale=s, size=(W, W), center=(.5, .5, .5))
        rm.render_quads(quads, "/tmp/_i.png", cam, bg=(52, 58, 70))
        x, y = i % cols * W, i // cols * (W + 16)
        img.paste(Image.open("/tmp/_i.png"), (x, y))
        d.text((x + 4, y + W), f"{n} {len(els)}", fill="white")
    img.save(out)


if __name__ == "__main__":
    main()
