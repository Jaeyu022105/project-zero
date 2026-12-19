"""Detailed 3D swords: the six vanilla swords and the two wyvern bone weapons, built from cubes.

Owner 2026-12-13: "our weapons aren't 3D or detailed like in real life or the inspiration videos". The reference
(a weapon-overhaul showcase in the learning set) is only the idea: weapons with real depth, longer than vanilla's
flat sprites, with guards, wraps and edges you can see from the side. Every design here is our own: shapes,
palettes and details were drawn for Project Zero and copy nothing from the reference.

Each blade is layered so it reads in 3D: a thin core, lighter bevelled edges standing proud of it, a raised
spine or fuller down the middle, a diamond tip (a square turned 45 degrees), then guard, wrapped grip and pommel.
Like the monk staffs, nothing fills the whole block.

Writes, under src/main/resources/assets:
  projectzero/textures/item/blades/<name>.png   16x16 parts sheet (4x4 swatches)
  minecraft/models/item/<vanilla sword>.json    3D model replacing vanilla's flat sword
  projectzero/models/item/wyvern_bone_*.json    3D model for the wyvern bone weapons

Run from the repo root: python tools/textures/blades_3d.py [--preview out.png]
"""
from __future__ import annotations

import json
import math
import os
import random
import sys

from PIL import Image

ASSETS = os.path.join("src", "main", "resources", "assets")
TEX = os.path.join(ASSETS, "projectzero", "textures", "item", "blades")

SLOTS = {"a": (0, 0), "a2": (1, 0), "b": (2, 0), "b2": (3, 0),
         "c": (0, 1), "c2": (1, 1), "d": (2, 1), "d2": (3, 1),
         "e": (0, 2), "e2": (1, 2), "f": (2, 2), "f2": (3, 2),
         "g": (0, 3), "g2": (1, 3), "h": (2, 3), "h2": (3, 3)}

# a core, a2 spine/fuller, b edge, b2 tip/edge shade, c grip, c2 grip wrap, d guard, d2 guard shade,
# e pommel, e2 pommel accent, f/g/h extras (gems, teeth, embers, cord)
PALETTES = {
    "wooden_sword": dict(a=0xB48A58, a2=0x94703F, b=0xCDA876, b2=0xA27C4A, c=0x6E4C2E, c2=0xD8CCA8,
                         d=0x7C5634, d2=0x5E4026, e=0x8A6038, e2=0xC23A2C),
    "stone_sword": dict(a=0x7E7C78, a2=0x5E5C5A, b=0xA4A29C, b2=0x6E6C68, c=0x6A4A2C, c2=0xB89A64,
                        d=0x5A5856, d2=0x434240, e=0x6C6A66, e2=0x8EA05A, f=0x928F88),
    "iron_sword": dict(a=0xB6BCC4, a2=0x8A9098, b=0xE4E8EE, b2=0x9AA0A8, c=0x5A3A26, c2=0x3E281A,
                       d=0x9298A2, d2=0x6C727C, e=0xA0A6AE, e2=0xC8A050),
    "golden_sword": dict(a=0xE8C04A, a2=0xC4962E, b=0xFFE58A, b2=0xB88624, c=0x7A1E28, c2=0xE8C04A,
                         d=0xF2CE5A, d2=0xA8781E, e=0xF2CE5A, e2=0x2E8ACE, f=0xC8243A, f2=0xFF6A7C),
    "diamond_sword": dict(a=0x8E9CA8, a2=0x5E6C78, b=0x7EF0E6, b2=0x3CC4C0, c=0x2E3A5A, c2=0xC8D2DC,
                          d=0xB8C4CE, d2=0x7C8894, e=0x5ED8D2, e2=0xE6FFFC, f=0xA8FFF6),
    "netherite_sword": dict(a=0x4A4248, a2=0x2E282E, b=0x6E646C, b2=0x3A3238, c=0x2A2024, c2=0x5E4A3E,
                            d=0x564C54, d2=0x3A3238, e=0x463E44, e2=0xE8742A, f=0xFF9A3C, f2=0xB8481E),
    "wyvern_bone_greatsword": dict(a=0xD8CCB0, a2=0xB4A688, b=0xEEE4CC, b2=0xA89878, c=0x3A2620, c2=0x6A3A2E,
                                   d=0x4A3A36, d2=0x2E2220, e=0xC8B898, e2=0xE8742A, f=0xF4EEDC, f2=0x8A2A22,
                                   g=0x5E4038, g2=0xFFB050),
    "wyvern_bone_spear": dict(a=0x6A4A34, a2=0x4E3626, b=0xEEE4CC, b2=0xB4A688, c=0x3A2620, c2=0x6A3A2E,
                              d=0x4A3A36, d2=0x2E2220, e=0xD8CCB0, e2=0xE8742A, f=0xF4EEDC, f2=0x8A2A22),
    "iron_dagger": dict(a=0xB2B8C0, a2=0x868C94, b=0xE6EAF0, b2=0x969CA4, c=0x4A3024, c2=0x2E1E16,
                        d=0x8E949E, d2=0x646A74, e=0x9CA2AA, e2=0x7A2A22),
    "iron_shortsword": dict(a=0xB0B6BE, a2=0x80868E, b=0xE2E6EC, b2=0x949AA2, c=0x6A4428, c2=0x3E2818,
                            d=0x7E7468, d2=0x5A5248, e=0x8E8478, e2=0xB08A48),
    "iron_sabre": dict(a=0xBCC2CA, a2=0x8C929A, b=0xEEF2F6, b2=0x9EA4AC, c=0x2A2A3A, c2=0xC8A050,
                       d=0xB8924A, d2=0x8A6A30, e=0xC8A050, e2=0x2E6AB4),
    # Owner reference 2026-12-19: a bright, almost white blade with a glowing edge, gold guard and
    # fittings. The wrap swatch c is pale grey because the game tints it (tintindex 0): black by default,
    # any dye colour the player gives it (owner 2026-12-19, "you can put your own wrap"). c2 is pale ray-skin.
    "iron_katana": dict(a=0xD6DCE4, a2=0xA8B0BC, b=0xFFFFFF, b2=0xC4CCD6, c=0xECECF0, c2=0xD8D2C4,
                        d=0xE2BA52, d2=0xA67E2C, e=0x2A2632, e2=0xD8AE48, f=0x6C2CA8),
    "iron_rapier": dict(a=0xC0C6CE, a2=0x8A9098, b=0xEAEEF2, b2=0x9AA0A8, c=0x3A2418, c2=0xC8A050,
                        d=0xA8AEB8, d2=0x787E88, e=0xB4BAC2, e2=0x6A2A8A),
    "iron_spear": dict(a=0x7A5636, a2=0x5E4028, b=0xE2E6EC, b2=0x9AA0A8, c=0x3E2818, c2=0xB89A64,
                       d=0x8E949E, d2=0x646A74, e=0x8E949E, e2=0xA8323A, f=0xB6BCC4),
    "iron_greatsword": dict(a=0xA8AEB6, a2=0x767C84, b=0xDCE0E6, b2=0x8C9298, c=0x4A2E1E, c2=0x2A1A12,
                            d=0x6E747E, d2=0x4E545C, e=0x7E848C, e2=0xB08A48, f=0x5A6068),
    "iron_gauntlet": dict(a=0xA8AEB8, a2=0x787E88, b=0xD8DCE2, b2=0x8C929C, c=0x5A3A26, c2=0x3E281A,
                          d=0x9298A2, d2=0x646A74, e=0xB08A48, e2=0x7A5A2A),
    "iron_great_axe": dict(a=0x6E4C30, a2=0x52382A, b=0xD8DCE2, b2=0x8C929C, c=0x3E281A, c2=0xB89A64,
                           d=0x9CA2AC, d2=0x6C727C, e=0x8E949E, e2=0xA8323A, f=0xB4BAC2),
    "iron_scythe": dict(a=0x5E4028, a2=0x46301E, b=0xDCE0E6, b2=0x8E949C, c=0x3A2418, c2=0xB89A64,
                        d=0x868C96, d2=0x5E646E, e=0x8E949E, e2=0x4A4A5A, f=0xA8AEB6),
    "leather_whip": dict(a=0x7A4A2A, a2=0x5A341C, b=0x9A6034, b2=0x46281A, c=0x3E2414, c2=0xC8A050,
                         d=0x8E949E, d2=0x646A74, e=0x9CA2AA, e2=0xA8323A),
    "iron_warhammer": dict(a=0x6A4A2E, a2=0x4E3622, b=0xB4BAC2, b2=0x7E848C, c=0x3E281A, c2=0xB89A64,
                           d=0x9CA2AC, d2=0x6C727C, e=0x8E949E, e2=0xB08A48, f=0xD0D4DA),
}

GRAIN = {"wooden_sword": {"a", "a2", "b", "c", "d"}, "stone_sword": {"a", "a2", "b", "d", "f"}}


def rgb(v):
    return ((v >> 16) & 255, (v >> 8) & 255, v & 255)


def shade(c, k):
    return tuple(max(0, min(255, int(x * k))) for x in c)


def sheet(name):
    pal = PALETTES[name]
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    px = img.load()
    rnd = random.Random(sum(map(ord, name)) * 7)
    grain = GRAIN.get(name, set())
    for slot, (cx, cy) in SLOTS.items():
        if slot not in pal:
            continue
        base = rgb(pal[slot])
        streak = [rnd.uniform(-0.09, 0.09) for _ in range(4)]
        for y in range(4):
            for x in range(4):
                k = 1.0 + (rnd.uniform(-0.04, 0.04) if slot in grain or slot.startswith("c") else 0.0)
                if slot in grain:
                    k += streak[x] + rnd.uniform(-0.05, 0.05)
                elif slot in ("a", "b", "b2"):   # metal: a soft vertical sheen
                    k += (0.06, 0.03, 0.0, -0.03)[x]
                if slot == "c2":                 # wrap: diagonal cord bands
                    k += 0.12 if (x + y) % 2 == 0 else -0.10
                if slot in grain or slot in ("c", "c2"):   # only wood and leather show bands; metal stays smooth
                    if y == 0:
                        k += 0.06
                    if y == 3:
                        k -= 0.08
                px[cx * 4 + x, cy * 4 + y] = shade(base, k) + (255,)
    return img


def box(frm, to, part, rot=None, glow=False, tint=None):
    cx, cy = SLOTS[part]
    uv = [cx * 4, cy * 4, cx * 4 + 4, cy * 4 + 4]
    e = {"from": [round(v, 3) for v in frm], "to": [round(v, 3) for v in to],
         "faces": {f: {"uv": uv, "texture": "#parts"} for f in ("north", "south", "east", "west", "up", "down")}}
    if rot:
        axis, angle, origin = rot
        e["rotation"] = {"angle": angle, "axis": axis, "origin": [round(v, 3) for v in origin]}
    if tint is not None:
        for face in e["faces"].values():
            face["tintindex"] = tint
    if glow:
        # Lit at full brightness in the dark (Forge reads light per face), like the catalyst gems.
        for face in e["faces"].values():
            face["forge_data"] = {"block_light": 15, "sky_light": 15}
        e["shade"] = False
    return e


def cbox(cx, y0, y1, hw, hd, part, cz=8.0, rot=None):
    """A box centred on (cx, cz), from y0 to y1, half-width hw (x) and half-depth hd (z)."""
    return box((cx - hw, y0, cz - hd), (cx + hw, y1, cz + hd), part, rot)


def blade(y0, length, width, core, edge, spine, tip, thick=0.5, taper=0.45, tip_len=None):
    """A thin, sharp blade: a slim core, edges that thin out to a knife line (the cross-section is a
    flattened diamond: thickest at the spine, a hair thick at the edge), a fine raised spine, and a
    straight-sided taper that closes to a needle point.

    Owner 2026-12-14: weapons looked "thicker and blunter" than they should, so blades are narrower
    (x0.8), half as thick, and the point is a true point rather than a rounded ogive."""
    out = []
    width *= 0.8
    thick *= 0.5
    tip_len = (tip_len or width * 1.1) * 1.6
    hw = width / 2
    rest = max(tip_len * 1.2, length * 0.2)   # the point: the last fifth or so
    seg = length - rest
    n = max(8, int(length / 0.7))
    h = length / n
    y = y0
    for k in range(n):
        yc = y + h / 2
        f = 0.0 if yc < y0 + seg else (yc - y0 - seg) / rest       # 0 along the body, 0..1 along the point
        w = max(0.1, hw * (1 - f) ** 0.85) if f > 0 else hw * (1 - 0.06 * (yc - y0) / max(1.0, seg))
        top = min(32.0, y + h + (0.04 if k < n - 1 else 0.0))
        th = thick * (1 - 0.6 * f)
        out.append(cbox(8, y, top, max(0.08, w * 0.55), th, core))           # thick middle
        out.append(cbox(8, y, top, w, th * 0.4, edge if f < 0.92 else tip))   # thin edge flats
        if f < 0.6:
            out.append(cbox(8, y, top, 0.14, th + 0.06, spine))              # fine spine ridge
        y += h
    return out


def grip(y0, y1, hw, base, wrap, bands=None):
    out = [cbox(8, y0, y1, hw, hw, base)]
    n = bands or max(2, int((y1 - y0) / 1.6))
    h = (y1 - y0) / n
    for i in range(n):
        if i % 2 == 0:
            out.append(cbox(8, y0 + i * h, y0 + i * h + h * 0.6, hw + 0.15, hw + 0.15, wrap))
    return out


# ---------------------------------------------------------------- designs

def wooden_sword():
    """A carved practice blade: thick, blunt-tipped, a twine grip and a red-painted pommel knot."""
    out = [cbox(8, 9.5, 23.5, 1.35, 0.7, "a"), cbox(8, 10, 23.5, 0.5, 0.82, "a2")]
    out += [box((6.4, 9.5, 7.45), (6.9, 23, 8.55), "b"), box((9.1, 9.5, 7.45), (9.6, 23, 8.55), "b")]
    out += [cbox(8, 23.5, 25.3, 1.05, 0.62, "b2"), cbox(8, 25.3, 26.3, 0.6, 0.5, "b2")]   # rounded blunt tip
    out += [cbox(8, 8.4, 9.6, 3.0, 1.0, "d"), cbox(8, 8.2, 8.6, 3.1, 1.05, "d2")]          # plain block guard
    out += grip(3.6, 8.4, 0.7, "c", "c2")
    out += [cbox(8, 2.2, 3.6, 1.05, 1.05, "e"), cbox(8, 1.8, 2.3, 0.5, 0.5, "e2")]
    return out


def stone_sword():
    """A knapped stone slab lashed into a split haft: rough chipped edges, a rope binding, a mossy butt."""
    out = [cbox(8, 9.5, 21.5, 1.55, 0.85, "a"), cbox(8, 10, 21, 0.55, 0.98, "a2")]
    rnd = random.Random(4)
    y = 9.8
    while y < 21:                                            # chips along both edges
        h = rnd.uniform(1.2, 2.2)
        for side in (-1, 1):
            out_w = rnd.uniform(0.3, 0.7)
            x0 = 8 + side * 1.55
            out.append(box((min(x0, x0 + side * out_w), y, 7.35), (max(x0, x0 + side * out_w), y + h * 0.8, 8.65),
                           "b" if side < 0 else "f"))
        y += h
    out += [cbox(8, 21.5, 23.2, 1.1, 0.75, "b2"), box((7.2, 22.6, 7.5), (8.8, 24.2, 8.5), "b2", ("z", 45, (8, 23.4, 8)))]
    out += [cbox(8, 7.8, 10.2, 1.25, 1.2, "d"), cbox(8, 8.2, 9.8, 1.45, 1.4, "c2")]          # split haft + rope
    out += grip(3.0, 7.8, 0.72, "c", "c2", bands=3)
    out += [cbox(8, 2.0, 3.0, 0.95, 0.95, "e"), cbox(8, 1.6, 2.1, 0.7, 0.7, "e2")]
    return out


def iron_sword():
    """An arming sword: a bevelled steel blade with a raised spine, a straight cross with knobbed ends,
    a leather grip with cord bands and a wheel pommel with a brass rivet."""
    out = blade(10.2, 18.5, 3.0, "a", "b", "a2", "b2")
    out += [cbox(8, 9.2, 10.2, 3.8, 0.75, "d"), cbox(8, 9.0, 10.4, 1.1, 1.0, "d2")]
    for x in (4.2, 11.8):
        out.append(cbox(x, 8.9, 10.5, 0.55, 0.85, "d2"))
    out += grip(4.0, 9.0, 0.72, "c", "c2")
    out += [cbox(8, 2.4, 4.0, 1.2, 0.75, "e"), cbox(8, 2.7, 3.7, 0.9, 1.0, "e"), cbox(8, 2.9, 3.5, 0.4, 1.1, "e2")]
    return out


def golden_sword():
    """A ceremonial blade: broad and short, quillons that sweep up towards the blade, a ruby set in the
    cross, a crimson grip with gold wire and a sapphire in the pommel."""
    out = blade(10.6, 16.5, 3.6, "a", "b", "a2", "b2", thick=0.55)
    out += [cbox(8, 9.4, 10.6, 2.2, 0.85, "d")]
    for side in (-1, 1):                                     # swept-up quillons in two angled pieces
        out.append(box((8 + side * 2.0 - 1.2, 9.6, 7.3), (8 + side * 2.0 + 1.2, 10.5, 8.7), "d",
                       ("z", 22.5 * side, (8 + side * 2.0, 10, 8))))
        out.append(box((8 + side * 3.9 - 0.9, 10.6, 7.4), (8 + side * 3.9 + 0.9, 11.4, 8.6), "d2",
                       ("z", 45 * side, (8 + side * 3.9, 11, 8))))
    out += [cbox(8, 9.6, 10.4, 0.55, 1.0, "f"), cbox(8, 9.8, 10.2, 0.3, 1.08, "f2")]
    out += grip(4.4, 9.4, 0.7, "c", "c2")
    out += [box((6.9, 2.5, 6.9), (9.1, 4.5, 9.1), "e", ("y", 45, (8, 3.5, 8))), cbox(8, 3.0, 4.0, 0.45, 1.25, "e2")]
    return out


def diamond_sword():
    """A steel spine with diamond grown along both edges: faceted cyan edges stand proud of a dark core,
    crystal shards break out of the guard, and a crystal caps the pommel."""
    out = blade(10.2, 20.0, 3.4, "a", "b", "a2", "b2", thick=0.5)
    for y, side in ((13.0, -1), (16.5, 1), (20.0, -1)):     # facets: small crystals along the edges
        out.append(box((8 + side * 1.9 - 0.45, y, 7.55), (8 + side * 1.9 + 0.45, y + 1.4, 8.45), "f",
                       ("z", 22.5 * side, (8 + side * 1.9, y, 8))))
    out += [cbox(8, 9.2, 10.2, 3.2, 0.8, "d"), cbox(8, 9.0, 10.4, 1.0, 1.0, "d2")]
    for side in (-1, 1):
        out.append(box((8 + side * 3.6 - 0.5, 9.0, 7.5), (8 + side * 3.6 + 0.5, 11.4, 8.5), "e",
                       ("z", -22.5 * side, (8 + side * 3.6, 9.4, 8))))
    out += grip(4.0, 9.0, 0.7, "c", "c2")
    out += [cbox(8, 3.0, 4.0, 0.9, 0.9, "d2"), box((7.2, 1.4, 7.2), (8.8, 3.0, 8.8), "e", ("y", 45, (8, 2.2, 8))),
            cbox(8, 1.0, 1.5, 0.4, 0.4, "e2")]
    return out


def netherite_sword():
    """A heavy dark blade with a back-hooked notch and an ember seam glowing down the fuller; the guard
    sweeps down like horns, and a ridged pommel closes it."""
    out = blade(10.0, 21.0, 3.8, "a", "b", "a2", "b2", thick=0.6)
    out.append(cbox(8, 11.0, 24.0, 0.22, 0.72, "f"))         # ember seam in the fuller
    out.append(box((9.6, 17.0, 7.5), (11.0, 18.4, 8.5), "b2", ("z", 45, (10.3, 17.7, 8))))   # back hook
    out += [cbox(8, 8.8, 10.0, 2.4, 0.9, "d"), cbox(8, 8.6, 10.2, 0.9, 1.0, "e2")]
    for side in (-1, 1):
        out.append(box((8 + side * 3.1 - 1.3, 8.4, 7.35), (8 + side * 3.1 + 1.3, 9.4, 8.65), "d2",
                       ("z", -22.5 * side, (8 + side * 3.1, 9, 8))))
    out += grip(3.8, 8.8, 0.75, "c", "c2")
    out += [cbox(8, 2.2, 3.8, 1.1, 1.1, "e"), cbox(8, 2.6, 3.4, 1.3, 0.5, "d2"), cbox(8, 1.8, 2.3, 0.5, 0.5, "f2")]
    return out


def wyvern_bone_greatsword():
    """Carved from a wyvern's wing bone: a broad pale blade with a row of shed teeth set along one edge,
    horn spurs for a guard, a long two-hand grip in dark hide and an ember-scale charm at the pommel."""
    out = blade(3.0, 29.0, 5.0, "a", "b", "a2", "b2", thick=0.7, taper=0.35, tip_len=5.0)
    for i, y in enumerate(range(5, 24, 3)):                  # teeth set into the left edge
        out.append(box((4.6, y, 7.55), (5.9, y + 1.3, 8.45), "f", ("z", 45, (5.25, y + 0.65, 8))))
    out.append(box((10.4, 6.0, 7.5), (10.9, 20.0, 8.5), "f2"))     # dried-blood groove on the right edge
    out += [cbox(8, 1.6, 3.0, 3.2, 1.0, "d")]
    for side in (-1, 1):                                     # horn spurs curling up
        out.append(box((8 + side * 4.0 - 0.6, 1.6, 7.4), (8 + side * 4.0 + 0.6, 5.2, 8.6), "e",
                       ("z", -22.5 * side, (8 + side * 4.0, 2.2, 8))))
    out += grip(-9.0, 1.6, 0.85, "c", "c2")
    out += [cbox(8, -3.6, -3.0, 1.05, 1.05, "g")]            # a hide strap between the two hands
    out += [cbox(8, -11.0, -9.0, 1.3, 1.1, "e"), box((7.3, -12.6, 7.3), (8.7, -11.0, 8.7), "e2", ("y", 45, (8, -11.8, 8)))]
    out.append(box((9.0, -13.6, 7.7), (9.6, -11.2, 8.3), "g2"))    # ember-scale charm on a thong
    return out


def wyvern_bone_spear():
    """A hide-wrapped shaft with a wyvern fang for a head, a collar of scales where they meet, and a bone
    butt-spike."""
    out = [cbox(8, -14.0, 24.0, 0.6, 0.6, "a"), cbox(8, -14.0, 24.0, 0.35, 0.68, "a2")]
    for y in (2.0, 3.6, 5.2, 10.4, 12.0):
        out.append(cbox(8, y, y + 0.9, 0.78, 0.78, "c2"))
    out += [cbox(8, 22.6, 24.6, 1.1, 1.1, "d"), cbox(8, 23.0, 24.2, 1.3, 1.3, "d2")]      # collar of scales
    out += [cbox(8, 24.6, 28.5, 1.2, 0.55, "b"), cbox(8, 24.6, 30.5, 0.45, 0.7, "b2")]
    out.append(box((7.1, 28.3, 7.6), (8.9, 30.1, 8.4), "f", ("z", 45, (8, 29.2, 8))))
    out.append(box((7.5, 30.2, 7.7), (8.5, 31.6, 8.3), "f", ("z", 45, (8, 30.9, 8))))
    out += [cbox(8, -16.0, -14.0, 0.75, 0.75, "e"), box((7.4, -16.0, 7.4), (8.6, -15.0, 8.6), "f2", ("y", 45, (8, -15.5, 8)))]
    out.append(box((8.7, 22.0, 7.8), (9.3, 22.8, 8.2), "e2"))
    return out


def iron_dagger():
    """A parrying dagger: a short leaf blade that swells before the point, a down-swept cross, a
    leather grip and a ring pommel tied with a red cord."""
    out = blade(9.6, 9.0, 2.2, "a", "b", "a2", "b2", thick=0.42, taper=0.35, tip_len=2.4)
    out += [cbox(8, 12.0, 14.6, 1.0, 0.2, "a")]                         # the leaf swell
    out += [cbox(8, 8.8, 9.6, 2.4, 0.6, "d")]
    for side in (-1, 1):
        out.append(box((8 + side * 2.4 - 0.4, 7.6, 7.5), (8 + side * 2.4 + 0.4, 9.4, 8.5), "d2",
                       ("z", 22.5 * side, (8 + side * 2.4, 9, 8))))
    out += grip(5.4, 8.8, 0.62, "c", "c2", bands=2)
    out += [cbox(8, 4.2, 5.4, 0.95, 0.4, "e"), cbox(8, 4.5, 5.1, 0.45, 0.5, "e2")]
    return out


def iron_shortsword():
    """A soldier's short blade: broad and straight with a deep fuller, a heavy bronze-capped guard and
    a short wire-bound grip for close, quick cuts."""
    out = blade(10.0, 14.0, 3.4, "a", "b", "a2", "b2", thick=0.5, taper=0.5)
    out += [cbox(8, 10.2, 19.0, 0.35, 0.6, "a2")]
    out += [cbox(8, 9.0, 10.0, 2.8, 0.9, "d"), cbox(8, 8.8, 10.2, 3.0, 0.5, "d2")]
    out += grip(4.8, 9.0, 0.7, "c", "c2")
    out += [cbox(8, 3.4, 4.8, 1.15, 0.9, "e"), cbox(8, 3.6, 4.6, 0.45, 1.0, "e2")]
    return out


def _curve(y0, n, seg, hw, bend, part, edge, spine, thick=0.45):
    """A blade that sweeps back toward the spine, built from many thin slices (model rotations only come
    in 22.5 degree steps, too coarse for a gentle curve). Each slice sits a hair further over and the
    last third narrows on an ogive to the point, so the curve reads smooth. Edge on +x, spine on -x.
    n and seg give the total length; it is re-sliced into ~0.8-block pieces."""
    thick *= 0.55                           # thin, sharp (owner 2026-12-14: no blunt-looking blades)
    length = n * seg
    m = max(n, int(length / 0.8))
    seg = length / m
    out, x, y = [], 8.0, y0
    for i in range(m):
        f = (i + 0.5) / m
        x = 8.0 - bend * f ** 2
        w = hw if f < 0.66 else max(0.2, hw * math.sqrt(max(0.0, 1 - ((f - 0.66) / 0.34) ** 2)))
        top = y + seg + (0.06 if i < m - 1 else 0.0)
        out.append(box((x + hw - 2 * w + 0.35, y, 8 - thick), (x + hw - 0.5, top, 8 + thick), part)
                   if w > 0.5 else box((x + hw - 2 * w, y, 8 - thick * 0.6), (x + hw, top, 8 + thick * 0.6), edge))
        out.append(box((x + hw - 0.6, y, 8 - thick * 0.55), (x + hw, top, 8 + thick * 0.55), edge))
        if w > 0.5:
            out.append(box((x + hw - 2 * w, y, 8 - thick - 0.08), (x + hw - 2 * w + 0.45, top, 8 + thick + 0.08), spine))
        y += seg
    return out, x, y


def iron_sabre():
    """A cavalry sabre: a single-edged blade that sweeps back, a brass knuckle-bow from guard to pommel,
    a dark wrapped grip and a blue enamel pommel cap."""
    out, x, y = _curve(10.0, 8, 2.15, 1.1, 2.2, "a", "b", "a2")
    out += [cbox(8, 9.0, 10.0, 2.4, 0.8, "d")]
    out += [box((9.9, 3.6, 7.6), (10.5, 9.6, 8.4), "d2"), box((8.0, 3.0, 7.6), (10.5, 3.6, 8.4), "d2")]  # knuckle-bow
    out += grip(3.6, 9.0, 0.66, "c", "c2")
    out += [cbox(8, 2.4, 3.6, 0.95, 0.95, "e"), cbox(8, 2.1, 2.6, 0.5, 0.5, "e2")]
    return out


def iron_katana():
    """A long, slender single-edged blade with an even curve from collar to point. Owner reference
    2026-12-19 ("how a katana should look"): a polished, almost white blade whose edge glows in the dark,
    a small gold guard with four lobes, gold collar and fittings, and a long grip of pale ray-skin under a
    diamond wrap, ending in a gold cap and a cord. The wrap and cord are tinted in game: black by default,
    or the colour the player dyes them (owner 2026-12-19). Our own design; only the colours and the feel
    come from the reference. Built from thin slices so the curve is smooth."""
    out = []
    y0, y1 = 11.2, 31.9                     # blade from the collar to the point (20.7 long)
    n = 30
    h = (y1 - y0) / n
    for k in range(n):
        f = (k + 0.5) / n
        y = y0 + k * h
        top = min(32.0, y + h + 0.04)
        # Owner 2026-12-19: the edge belongs on the outside (convex side) of the bend. The blade bends
        # back toward +x as it rises, so the spine runs along the inside (+x) and the edge along the
        # outside (-x, forward in the hand, the side that cuts).
        xs = 8.6 + 1.9 * f ** 1.7            # spine line: an even backward curve, away from the edge
        w = 1.25                             # full width spine to edge
        if f > 0.88:                         # the point: the edge sweeps up to meet the spine
            w = max(0.16, 1.25 * (1 - (f - 0.88) / 0.12) ** 0.9)
        xe = xs - w                          # the edge faces forward (-x side in hand, cuts downward)
        out.append(box((xe + 0.3, y, 7.76), (xs, top, 8.24), "a"))            # body (thicker toward spine)
        out.append(box((xs - 0.3, y, 7.66), (xs, top, 8.34), "a2"))           # spine ridge
        out.append(box((xe, y, 7.86), (xe + min(w, 0.5), top, 8.14), "b", glow=True))   # glowing edge
    out += [cbox(7.9, 10.0, 11.3, 0.8, 0.42, "e2")]                           # gold collar
    out += [cbox(8, 9.45, 10.0, 1.45, 1.05, "d"), cbox(8, 9.5, 9.95, 1.6, 0.7, "d2")]   # guard plate
    for sx, sz in ((-1, -1), (-1, 1), (1, -1), (1, 1)):                        # the four lobes
        out.append(cbox(8 + sx * 1.15, 9.45, 10.0, 0.55, 0.55, "d", cz=8 + sz * 0.8,
                        rot=("y", 45, (8 + sx * 1.15, 9.7, 8 + sz * 0.8))))
    out += [cbox(8, 9.05, 9.45, 0.95, 0.6, "e2")]                             # gold washer
    # Owner 2026-12-19: the handle was too long. A katana's grip is about a third of the blade
    # (7 of 20.7 here), so it ends at y 2.
    out += [cbox(8, 2.0, 9.05, 0.6, 0.5, "c2")]                               # pale ray-skin core
    for k in range(6):                                                        # tinted diamond wrap
        yy = 2.35 + k * 1.12
        out.append(box((7.28, yy, 7.44), (8.72, yy + 0.56, 8.56), "c", ("z", 45 if k % 2 else -45, (8, yy + 0.28, 8)),
                       tint=0))
    out += [cbox(8, 5.0, 5.7, 0.68, 0.6, "e2")]                               # gold grip ornament
    out += [cbox(8, 1.3, 2.0, 0.72, 0.62, "e2"), cbox(8, 1.0, 1.3, 0.45, 0.4, "d2")]   # gold cap
    out += [box((7.85, 0.0, 7.85), (8.15, 1.0, 8.15), "c", tint=0),           # short cord + tassel, wrap colour
            box((7.72, -0.35, 7.72), (8.28, 0.0, 8.28), "c", tint=0)]
    return out


def iron_rapier():
    """A duelling sword: a very long narrow blade with a stiff ridge, a swept hilt of looping bars, a
    shell guard and a long pear pommel with a violet stone."""
    out = blade(10.2, 21.5, 1.5, "a", "b", "a2", "b2", thick=0.36, taper=0.2, tip_len=2.0)
    out += [cbox(8, 9.4, 10.2, 2.6, 0.45, "d"), cbox(8, 9.2, 10.4, 0.8, 1.6, "d2")]   # cross + shell
    for side in (-1, 1):                                                 # swept bars, a loop each side
        out.append(box((8 + side * 1.5 - 0.25, 5.2, 7.75), (8 + side * 1.5 + 0.25, 9.4, 8.25), "d",
                       ("z", -22.5 * side, (8 + side * 1.5, 9.2, 8))))
        out.append(box((8 - 0.25, 9.6, 8 + side * 1.4 - 0.25), (8 + 0.25, 12.0, 8 + side * 1.4 + 0.25), "d2",
                       ("x", 22.5 * side, (8, 10, 8 + side * 1.4))))
    out += [box((9.6, 3.8, 7.75), (10.1, 9.2, 8.25), "d")]                 # knuckle bow
    out += grip(4.2, 9.2, 0.55, "c", "c2", bands=4)
    out += [box((7.0, 2.4, 7.0), (9.0, 4.2, 9.0), "e", ("y", 45, (8, 3.3, 8))), cbox(8, 1.8, 2.5, 0.45, 0.45, "e2")]
    return out


def iron_spear():
    """An ash-wood war spear: a leaf head with a raised midrib, a socket bound with sinew, a red tassel
    under the head and an iron butt cap."""
    out = [cbox(8, -13.4, 22.5, 0.58, 0.58, "a"), cbox(8, -13.4, 22.5, 0.3, 0.64, "a2")]
    out += [cbox(8, 21.5, 23.6, 0.85, 0.85, "d"), cbox(8, 22.0, 23.0, 1.0, 1.0, "d2")]    # socket
    for k in range(10):                                                                 # smooth leaf head
        f = (k + 0.5) / 10
        w = max(0.15, 1.8 * math.sin(math.pi * min(1.0, 0.25 + f * 0.85)) * (1 - f ** 3))
        y = 23.6 + k * 0.75
        out.append(cbox(8, y, min(32.0, y + 0.8), w, 0.3 * (1 - 0.5 * f), "b"))
        if f < 0.85:
            out.append(cbox(8, y, y + 0.8, 0.3, 0.45 * (1 - 0.5 * f), "b2"))
    for dx, dz in ((-0.7, 0), (0.7, 0), (0, -0.7), (0, 0.7)):                # tassel
        out.append(box((8 + dx - 0.3, 18.8, 8 + dz - 0.3), (8 + dx + 0.3, 21.5, 8 + dz + 0.3), "e2"))
    for y in (1.0, 2.4, 3.8):                                            # hand wrap
        out.append(cbox(8, y, y + 0.8, 0.72, 0.72, "c2"))
    out += [cbox(8, -15.4, -13.4, 0.75, 0.75, "e"), cbox(8, -16.0, -15.4, 0.4, 0.4, "f")]
    return out


def iron_greatsword():
    """A two-hand war blade: wide and long with a stepped ricasso you can grip above the guard, a broad
    bar cross with ring ends, a long leather grip and a heavy disc pommel."""
    out = blade(5.0, 25.5, 4.6, "a", "b", "a2", "b2", thick=0.65, taper=0.4, tip_len=4.4)
    out += [cbox(8, 3.4, 5.0, 1.4, 0.7, "f")]                            # ricasso
    for side in (-1, 1):                                                 # parrying lugs
        out.append(box((8 + side * 1.9 - 0.5, 5.0, 7.5), (8 + side * 1.9 + 0.5, 6.2, 8.5), "d2",
                       ("z", 45, (8 + side * 1.9, 5.6, 8))))
    out += [cbox(8, 2.2, 3.4, 5.0, 0.85, "d"), cbox(8, 2.0, 3.6, 1.2, 1.0, "d2")]
    for x in (2.8, 13.2):
        out.append(cbox(x, 1.7, 3.9, 0.7, 0.95, "d2"))
    out += grip(-8.0, 2.2, 0.8, "c", "c2")
    out += [cbox(8, -10.0, -8.0, 1.5, 0.8, "e"), cbox(8, -9.7, -8.3, 1.0, 1.1, "e"), cbox(8, -9.4, -8.6, 0.4, 1.2, "e2")]
    return out


def iron_gauntlet():
    """A plated fist: a closed iron hand with knuckle plates and a flared cuff, worn rather than held."""
    out = [cbox(8, 6.0, 11.0, 2.0, 1.6, "a"), cbox(8, 11.0, 12.4, 1.9, 1.5, "a2")]         # back of hand
    for i, x in enumerate((6.4, 7.5, 8.6, 9.7)):                                           # knuckles
        out.append(cbox(x, 12.2, 13.8, 0.5, 1.4, "b"))
        out.append(cbox(x, 13.4, 14.2, 0.42, 1.0, "b2"))
    out += [cbox(10.3, 8.0, 11.0, 0.6, 1.0, "d")]                                          # thumb
    out += [cbox(8, 3.2, 6.0, 2.3, 1.9, "d"), cbox(8, 2.4, 3.4, 2.6, 2.2, "d2"), cbox(8, 4.4, 5.0, 2.4, 2.0, "e")]
    out += [cbox(8, 7.0, 10.0, 1.4, 0.4, "c", cz=9.7)]                                     # leather palm strap
    return out


def iron_great_axe():
    """A two-hand war axe: a long haft, a broad bearded blade with a hooked back spike, iron langets."""
    out = [cbox(8, -12.0, 26.0, 0.62, 0.62, "a"), cbox(8, -12.0, 26.0, 0.32, 0.68, "a2")]
    out += [cbox(8, 20.0, 26.5, 0.95, 0.95, "d"), cbox(8, 18.0, 20.0, 0.75, 0.75, "d2")]   # socket + langets
    out += [box((3.0, 19.0, 7.6), (7.2, 27.0, 8.4), "b2"), box((2.0, 18.0, 7.7), (3.4, 28.0, 8.3), "b"),
            box((3.2, 17.0, 7.7), (5.0, 19.2, 8.3), "b2", ("z", 45, (4.1, 18.1, 8)))]       # blade + beard
    out += [box((8.9, 22.0, 7.7), (11.6, 23.6, 8.3), "f"), box((11.0, 21.6, 7.75), (12.6, 23.2, 8.25), "f", ("z", 45, (11.8, 22.4, 8)))]
    for y in (-2.0, -0.4, 6.0, 7.6):
        out.append(cbox(8, y, y + 0.9, 0.8, 0.8, "c2"))
    out += [cbox(8, -13.6, -12.0, 0.8, 0.8, "e")]
    return out


def iron_scythe():
    """A war scythe: a tall snath with two hand pegs and a long crescent blade swept back from the top."""
    out = [cbox(8, -12.0, 27.0, 0.55, 0.55, "a"), cbox(8, -12.0, 27.0, 0.28, 0.6, "a2")]
    out += [cbox(9.2, 4.0, 4.9, 1.2, 0.4, "c"), cbox(9.2, 14.0, 14.9, 1.2, 0.4, "c")]       # hand pegs
    out += [cbox(8, 25.0, 27.4, 0.9, 0.9, "d")]
    for i in range(22):                                                                  # crescent blade
        f = (i + 0.5) / 22
        x1 = 7.4 - f * 16.0
        y1 = 26.0 - 5.0 * f ** 2
        w = max(0.25, 1.7 * math.sqrt(max(0.0, 1 - f ** 2.5)))
        out.append(box((x1 - 0.8, y1 - w, 7.7), (x1, y1 + w * 0.6, 8.3), "b"))
        out.append(box((x1 - 0.8, y1 - w - 0.35, 7.8), (x1, y1 - w + 0.15, 8.2), "b2"))
    return out


def leather_whip():
    """A braided leather whip: an iron-capped handle, then the thong falling in loose coils."""
    out = grip(2.0, 9.0, 0.6, "c", "c2", bands=4)
    out += [cbox(8, 1.0, 2.0, 0.8, 0.8, "d"), cbox(8, 9.0, 9.8, 0.75, 0.75, "d2")]
    x, y = 8.0, 9.8
    for i in range(24):                                                                  # the thong, thinning
        hw = 0.48 - i * 0.012
        x = 8.0 + 1.6 * math.sin(i / 24 * math.pi * 2.2)
        out.append(box((x - hw, y, 8 - hw), (x + hw, y + 0.78, 8 + hw), "a" if (i // 2) % 2 else "b"))
        y += 0.72
    out.append(box((x - 0.3, y, 7.7), (x + 0.3, y + 1.4, 8.3), "e2"))                      # popper
    return out


def leather_whip_handle():
    """What the hand holds: the handle and the first links of the thong. The rest of the thong is a
    live rope drawn by the game (client/anim/WhipRope.java) that trails on the ground and lifts into the
    lash (owner playtest 2026-12-14: the whip looked stiff)."""
    out = grip(2.0, 9.0, 0.6, "c", "c2", bands=4)
    out += [cbox(8, 1.0, 2.0, 0.8, 0.8, "d"), cbox(8, 9.0, 9.8, 0.75, 0.75, "d2")]
    y = 9.8
    for i in range(2):
        hw = 0.48 - i * 0.012
        out.append(box((8 - hw, y, 8 - hw), (8 + hw, y + 0.78, 8 + hw), "a" if i % 2 else "b"))
        y += 0.72
    return out


def iron_warhammer():
    """A war maul: a long haft and a square iron head, one face flat and one a short spike."""
    out = [cbox(8, -12.0, 24.0, 0.62, 0.62, "a"), cbox(8, -12.0, 24.0, 0.32, 0.68, "a2")]
    out += [box((4.6, 22.0, 6.4), (11.4, 27.0, 9.6), "b"), box((4.2, 22.4, 6.8), (4.8, 26.6, 9.2), "f"),
            box((11.2, 23.0, 7.2), (13.4, 26.0, 8.8), "b2"),
            box((12.6, 23.8, 7.5), (14.2, 25.2, 8.5), "f", ("z", 45, (13.4, 24.5, 8)))]
    out += [cbox(8, 21.0, 22.0, 1.0, 1.0, "d"), cbox(8, 27.0, 27.8, 1.0, 1.0, "d2")]
    for y in (-2.0, -0.4, 1.2):
        out.append(cbox(8, y, y + 0.9, 0.8, 0.8, "c2"))
    out += [cbox(8, -13.6, -12.0, 0.8, 0.8, "e")]
    return out


# Swords are held at the grip (y 3-9): the blade points forward out of the fist like vanilla's.
SWORD_DISPLAY = {
    "thirdperson_righthand": {"rotation": [-10, 90, 0], "translation": [0, 1.5, 1.2], "scale": [0.85, 0.85, 0.85]},
    "thirdperson_lefthand": {"rotation": [-10, 90, 0], "translation": [0, 1.5, 1.2], "scale": [0.85, 0.85, 0.85]},
    "firstperson_righthand": {"rotation": [0, 90, 20], "translation": [1.4, 1.2, 0], "scale": [0.68, 0.68, 0.68]},
    "firstperson_lefthand": {"rotation": [0, 90, 20], "translation": [1.4, 1.2, 0], "scale": [0.68, 0.68, 0.68]},
    "gui": {"rotation": [18, -28, -45], "translation": [-1.9, -1.9, 0], "scale": [0.6, 0.6, 0.6]},
    "ground": {"rotation": [0, 0, 0], "translation": [0, 1, 0], "scale": [0.4, 0.4, 0.4]},
    "fixed": {"rotation": [0, 180, -45], "translation": [-2.6, -2.6, 0], "scale": [0.75, 0.75, 0.75]},
    "head": {"rotation": [0, 0, 0], "translation": [0, 0, 0], "scale": [0.5, 0.5, 0.5]},
}

# The greatsword is held lower on its long grip and drawn bigger: a heavy two-hander.
GREAT_DISPLAY = dict(SWORD_DISPLAY, **{
    "thirdperson_righthand": {"rotation": [-10, 90, 0], "translation": [0, 3.5, 1.2], "scale": [1.0, 1.0, 1.0]},
    "thirdperson_lefthand": {"rotation": [-10, 90, 0], "translation": [0, 3.5, 1.2], "scale": [1.0, 1.0, 1.0]},
    "firstperson_righthand": {"rotation": [0, 90, 20], "translation": [1.4, 3.0, 0], "scale": [0.72, 0.72, 0.72]},
    "firstperson_lefthand": {"rotation": [0, 90, 20], "translation": [1.4, 3.0, 0], "scale": [0.72, 0.72, 0.72]},
    "gui": {"rotation": [18, -28, -45], "translation": [-0.2, -0.4, 0], "scale": [0.38, 0.38, 0.38]},
    "fixed": {"rotation": [0, 180, -45], "translation": [-1.4, -1.4, 0], "scale": [0.5, 0.5, 0.5]},
})

# The spear is held near the middle of the shaft like the monk staffs, head forward.
SPEAR_DISPLAY = dict(SWORD_DISPLAY, **{
    "thirdperson_righthand": {"rotation": [-10, 90, 0], "translation": [0, -1.0, 1.2], "scale": [0.85, 0.85, 0.85]},
    "thirdperson_lefthand": {"rotation": [-10, 90, 0], "translation": [0, -1.0, 1.2], "scale": [0.85, 0.85, 0.85]},
    "firstperson_righthand": {"rotation": [0, 90, 20], "translation": [1.4, -1.0, 0], "scale": [0.6, 0.6, 0.6]},
    "firstperson_lefthand": {"rotation": [0, 90, 20], "translation": [1.4, -1.0, 0], "scale": [0.6, 0.6, 0.6]},
    "gui": {"rotation": [18, -28, -45], "translation": [0.4, 0.2, 0], "scale": [0.34, 0.34, 0.34]},
    "fixed": {"rotation": [0, 180, -45], "translation": [-0.6, -0.6, 0], "scale": [0.45, 0.45, 0.45]},
})

DESIGNS = {
    "wooden_sword": (wooden_sword, "minecraft", SWORD_DISPLAY),
    "stone_sword": (stone_sword, "minecraft", SWORD_DISPLAY),
    "iron_sword": (iron_sword, "minecraft", SWORD_DISPLAY),
    "golden_sword": (golden_sword, "minecraft", SWORD_DISPLAY),
    "diamond_sword": (diamond_sword, "minecraft", SWORD_DISPLAY),
    "netherite_sword": (netherite_sword, "minecraft", SWORD_DISPLAY),
    "wyvern_bone_greatsword": (wyvern_bone_greatsword, "projectzero", GREAT_DISPLAY),
    "wyvern_bone_spear": (wyvern_bone_spear, "projectzero", SPEAR_DISPLAY),
    # One forged weapon per weapon class (owner playtest 2026-12-14).
    "iron_dagger": (iron_dagger, "projectzero", SWORD_DISPLAY),
    "iron_shortsword": (iron_shortsword, "projectzero", SWORD_DISPLAY),
    "iron_sabre": (iron_sabre, "projectzero", SWORD_DISPLAY),
    "iron_katana": (iron_katana, "projectzero", SWORD_DISPLAY),
    "iron_rapier": (iron_rapier, "projectzero", SWORD_DISPLAY),
    "iron_spear": (iron_spear, "projectzero", SPEAR_DISPLAY),
    "iron_greatsword": (iron_greatsword, "projectzero", GREAT_DISPLAY),
    # Basic forged weapons for the remaining classes, so every moveset can be tested (owner 2026-12-14).
    "iron_great_axe": (iron_great_axe, "projectzero", SPEAR_DISPLAY),
    "iron_scythe": (iron_scythe, "projectzero", SPEAR_DISPLAY),
    "leather_whip": (leather_whip, "projectzero", SWORD_DISPLAY),
    "iron_warhammer": (iron_warhammer, "projectzero", SPEAR_DISPLAY),
}


def write(path, data):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w", encoding="utf-8", newline="\n") as f:
        json.dump(data, f, indent=2)
        f.write("\n")


def model_path(name, ns):
    return os.path.join(ASSETS, ns, "models", "item", f"{name}.json")


def main():
    os.makedirs(TEX, exist_ok=True)
    for name, (fn, ns, display) in DESIGNS.items():
        sheet(name).save(os.path.join(TEX, f"{name}.png"))
        els = fn()
        for e in els:
            for v in e["from"] + e["to"]:
                assert -16 <= v <= 32, (name, e)
        write(model_path(name, ns), {
            "credit": "Project Zero, our own design (tools/textures/blades_3d.py)",
            "texture_size": [16, 16], "gui_light": "front",
            "textures": {"parts": f"projectzero:item/blades/{name}", "particle": f"projectzero:item/blades/{name}"},
            "elements": els, "display": display})
        print(f"{name}: {len(els)} cubes")
    # The whip: the coiled look in the inventory, on the ground and in frames; only the handle in the hand
    # (the thong is the live rope). Same texture sheet.
    tex = "projectzero:item/blades/leather_whip"
    write(model_path("leather_whip_coiled", "projectzero"), {
        "credit": "Project Zero, our own design (tools/textures/blades_3d.py)",
        "texture_size": [16, 16], "gui_light": "front", "textures": {"parts": tex, "particle": tex},
        "elements": leather_whip(), "display": SWORD_DISPLAY})
    write(model_path("leather_whip_handle", "projectzero"), {
        "credit": "Project Zero, our own design (tools/textures/blades_3d.py)",
        "texture_size": [16, 16], "gui_light": "front", "textures": {"parts": tex, "particle": tex},
        "elements": leather_whip_handle(), "display": SWORD_DISPLAY})
    write(model_path("leather_whip", "projectzero"), {
        "loader": "forge:separate_transforms",
        "base": {"parent": "projectzero:item/leather_whip_handle"},
        "perspectives": {k: {"parent": "projectzero:item/leather_whip_coiled"} for k in ("gui", "fixed", "ground")}})
    if "--preview" in sys.argv:
        preview(sys.argv[sys.argv.index("--preview") + 1])


def preview(out):
    """Side, three-quarter and edge-on views of every weapon, plus the GUI angle."""
    sys.path.insert(0, os.path.dirname(__file__))
    import numpy as np
    import render_model as rm

    tiles = []
    for name, (fn, ns, display) in DESIGNS.items():
        tex = np.array(sheet(name).convert("RGBA"))
        quads = []
        for el in fn():
            a, b = el["from"], el["to"]
            for face, fd in el["faces"].items():
                corners = [rm.rotate(c, el.get("rotation")) for c in rm.face_quad(face, a, b)]
                quads.append((corners, tex, fd["uv"], 0, face, True))
        row = []
        for yaw, pitch in ((0, 0), (35, 18), (80, 10)):
            cam = rm.Camera(yaw=yaw, pitch=pitch, scale=13, size=(170, 400), center=(0.5, 0.5 + 0.5, 0.5))
            p = f"/tmp/_blade_{name}_{yaw}.png"
            rm.render_quads(quads, p, cam, bg=(40, 46, 58))
            row.append(Image.open(p))
        tiles.append(row)
    W = 170 * 3 + 10
    sheet_img = Image.new("RGB", (W * 4, 400 * ((len(tiles) + 3) // 4)), (24, 28, 36))
    for i, row in enumerate(tiles):
        for j, im in enumerate(row):
            sheet_img.paste(im, ((i % 4) * W + j * 170, (i // 4) * 400))
    sheet_img.save(out)


if __name__ == "__main__":
    main()
