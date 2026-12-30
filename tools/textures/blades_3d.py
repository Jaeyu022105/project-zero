"""Detailed 3D swords: the six vanilla swords and the two wyvern bone weapons, built from cubes.

Owner 2026-12-13: "our weapons aren't 3D or detailed like in real life or the inspiration videos". The reference
(a weapon-overhaul showcase in the learning set) is only the idea: weapons with real depth, longer than vanilla's
flat sprites, with guards, wraps and edges you can see from the side. Every design here is our own: shapes,
palettes and details were drawn for Project Zero and copy nothing from the reference.

Each blade is layered so it reads in 3D: a thin core, lighter bevelled edges standing proud of it, a raised
spine or fuller down the middle, a diamond tip (a square turned 45 degrees), then guard, wrapped grip and pommel.
Like the monk staffs, nothing fills the whole block.

Writes, under src/main/resources/assets:
  projectzero/textures/item/blades/<name>.png   32x32 parts sheet (8x8 material swatches, item_kit.py)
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

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from item_kit import _swatch  # noqa: E402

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
    "iron_warhammer": dict(a=0x6A4A2E, a2=0x4E3622, b=0xB4BAC2, b2=0x7E848C, c=0x3E281A, c2=0xB89A64,
                           d=0x9CA2AC, d2=0x6C727C, e=0x8E949E, e2=0xB08A48, f=0xD0D4DA),
    # Forged from monster parts (DESIGN-DOCUMENT §18a): each shows the monster it came from.
    # The two swords left standing in the world (§28b, §28d).
    "graveborn_edge": dict(a=0x2A2A32, a2=0xC8A24A, b=0x82829A, b2=0x8A8A9A, c=0x1E1418, c2=0x5A1E22, d=0xB08838, d2=0x3A3A44,
                           e=0xB08838, e2=0xE84A3A, f=0xD8B45A, f2=0x17171D, g=0x6A1A1E),
    "unclaimed_blade": dict(a=0xC6CEDA, a2=0x8AC8E8, b=0xF2F6FC, b2=0xFFFFFF, c=0x3A3E58, c2=0xB8BCD0, d=0xE0BE6A, d2=0xA8843C,
                            e=0xE0BE6A, e2=0xAEEBFF, f=0xF6E2A4, f2=0xCFF4FF, g=0xDCE2F0, g2=0x9AA4B8),
    "gnawtooth": dict(a=0x8E6AC8, a2=0x5E3E96, b=0xD8B4FF, b2=0xF2E4FF, c=0x5A4636, c2=0x8A705A,
                      d=0xD8CCAC, d2=0xA8987A, e=0x7A58B0, e2=0xE8D0FF, f=0xEDE4CC),
    "tuskbreaker": dict(a=0x5C4430, a2=0x3E2E20, b=0x6A6258, b2=0x4A443E, c=0x3A2A1E, c2=0x8A6A48,
                        d=0xE4D6B0, d2=0xB8A67C, e=0x5E7A3A, e2=0x7E9A4C, f=0xF4ECD2, f2=0xFF7A3A),
    "lineholder": dict(a=0x4A3A2E, a2=0x32261E, b=0xA4A8AE, b2=0x6E7278, c=0x8A2A24, c2=0x5E1A18,
                       d=0x5A5652, d2=0x3E3A38, e=0x8A6A3A, e2=0xB08A4A, f=0xC8CCD2),
    "oathkeeper": dict(a=0x8A929E, a2=0x3A4250, b=0xC8D2DE, b2=0x7A8492, c=0x2A3040, c2=0x56607A,
                       d=0x5E6674, d2=0x3E4552, e=0x6E7684, e2=0x4AC8FF, f=0x6AE0FF, f2=0xD0F8FF),
    "rimefang": dict(a=0x9CCFEA, a2=0x5E9CC8, b=0xE4F8FF, b2=0xFFFFFF, c=0x3A4658, c2=0x7A8CA4,
                     d=0x7CB4D8, d2=0x4A7CA4, e=0xBEE8FA, e2=0x4AA0E0, f=0xD2F2FF),
    "ravagers_cleaver": dict(a=0x4E3626, a2=0x36241A, b=0x9A948C, b2=0xC8C2B8, c=0x6A2420, c2=0x431614,
                             d=0x4A4644, d2=0x322F2E, e=0xE0D0A4, e2=0xB8A478, f=0x5A5450, f2=0xA83228),
    "mirereap": dict(a=0x4A4630, a2=0x343222, b=0xE2DCB8, b2=0xB4C878, c=0x3A4A2A, c2=0x6A7A3E,
                     d=0x3E5A34, d2=0x2A3E26, e=0x5A7A3A, e2=0xA4F060, f=0x7EC84A, f2=0xC8FF8A),
    "duskveil": dict(a=0x2A2436, a2=0x1A1624, b=0x9A5CFF, b2=0x4A3A6A, c=0x3A2E4E, c2=0x6A5A86,
                     d=0x6A4A8E, d2=0x3E2C58, e=0x4A3E42, e2=0xE8A83A, f=0xB884FF, f2=0x54444A),
}

# What each swatch is made of (item_kit.py draws the materials). Metal is the default for a, b, d, e, f and g; c is
# leather and c2 a cord wrap. Metal stays smooth (owner 2026-12-14), with only a soft sheen.
_SHAFT = dict(a="wood", a2="wood")
MATERIALS = {
    "wooden_sword": dict(a="wood", a2="wood", b="wood", b2="wood", d="wood", d2="wood", e="wood", e2="cloth"),
    "stone_sword": dict(a="stone", a2="stone", b="stone", b2="stone", d="wood", d2="wood", e="stone", e2="leaf", f="stone"),
    "graveborn_edge": dict(a="worn", a2="glow", b="metal", b2="metal", d="metal", d2="worn", e="metal", e2="glow", f="metal", f2="worn", g="cloth"),
    "unclaimed_blade": dict(a2="gem", b="metal", d="metal", d2="metal", e="metal", e2="glow", f="metal", f2="glow", g="cloth", g2="metal"),
    "wyvern_bone_greatsword": dict(a="bone", a2="bone", b="bone", b2="bone", d="bone", d2="bone", e="bone", e2="glow", f="bone", f2="flesh", g="skin", g2="glow"),
    "wyvern_bone_spear": dict(_SHAFT, b="bone", b2="bone", d="scale", d2="scale", e="bone", e2="glow", f="bone", f2="wrap"),
    "diamond_sword": dict(b="gem", b2="gem", e="gem", f="gem"),
    "golden_sword": dict(f="gem", f2="gem", e2="gem"),
    "netherite_sword": dict(f="glow", f2="glow", e2="glow"),
    "iron_spear": dict(_SHAFT, e2="fur"), "iron_great_axe": dict(_SHAFT, e2="cloth"), "iron_scythe": dict(_SHAFT, c="wood"), "iron_warhammer": _SHAFT,
    "gnawtooth": dict(a="gem", a2="gem", b="glow", b2="gem", d="bone", d2="bone", e="gem", e2="gem", f="bone"),
    "tuskbreaker": dict(_SHAFT, b="stone", b2="stone", d="bone", d2="bone", e="leaf", e2="leaf", f="bone", f2="glow"),
    "lineholder": dict(_SHAFT, b="worn", b2="metal", c="cloth", d="worn", d2="worn"),
    "oathkeeper": dict(e2="glow", f="glow", f2="glow"),
    "rimefang": dict(a="gem", a2="gem", b="gem", b2="gem", d="gem", d2="gem", e="gem", e2="gem", f="gem"),
    "ravagers_cleaver": dict(_SHAFT, b="worn", b2="worn", d="worn", d2="worn", e="bone", e2="bone", f="worn", f2="skin"),
    "mirereap": dict(_SHAFT, b="bone", b2="bone", d="leaf", d2="leaf", e="leaf", e2="glow", f="leaf", f2="glow"),
    "duskveil": dict(b="glow", d="cloth", d2="cloth", e="wood", e2="glow", f="gem", f2="wood"),
}


def rgb(v):
    return ((v >> 16) & 255, (v >> 8) & 255, v & 255)


def shade(c, k):
    return tuple(max(0, min(255, int(x * k))) for x in c)


def sheet(name):
    """The weapon's 32x32 sheet: sixteen 8x8 material swatches."""
    img = Image.new("RGBA", (32, 32), (0, 0, 0, 0))
    px = img.load()
    rnd = random.Random(sum(map(ord, name)) * 7)
    mats = MATERIALS.get(name, {})
    for slot, (cx, cy) in SLOTS.items():
        if slot in PALETTES[name]:
            mat = mats.get(slot, {"c": "skin", "c2": "wrap"}.get(slot, "metal"))
            if name == "iron_katana" and slot in "c2":
                mat = "cloth"               # the dyeable wrap and the ray-skin under it
            _swatch(px, cx * 8, cy * 8, PALETTES[name][slot], "steel" if mat == "metal" else mat, rnd)
    return img


def _span(a, b):
    """Part of a swatch for a face from a to b: two texels per model pixel, carried on from cube to cube."""
    n = max(1.0, min(8.0, abs(b - a) * 2))
    s = min((min(a, b) * 2) % 8, 8 - n)
    return s / 2, (s + n) / 2


def box(frm, to, part, rot=None, glow=False, tint=None):
    cx, cy = SLOTS[part]
    x, y, z = [(min(frm[i], to[i]), max(frm[i], to[i])) for i in range(3)]
    neg = lambda r: (-r[1], -r[0])
    faces = {"north": (neg(x), neg(y)), "south": (x, neg(y)), "east": (neg(z), neg(y)), "west": (z, neg(y)), "up": (x, z), "down": (x, neg(z))}
    e = {"from": [round(v, 3) for v in frm], "to": [round(v, 3) for v in to], "faces": {}}
    for f, (u, v) in faces.items():
        (u0, u1), (v0, v1) = _span(*u), _span(*v)
        e["faces"][f] = {"uv": [round(q, 3) for q in (cx * 4 + u0, cy * 4 + v0, cx * 4 + u1, cy * 4 + v1)], "texture": "#parts"}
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
    n = max(bands or 2, int((y1 - y0) / 0.62))   # a close wrap, so the grip reads as wound cord
    h = (y1 - y0) / n
    for i in range(n):
        if i % 2 == 0:
            out.append(cbox(8, y0 + i * h, y0 + i * h + h * 0.6, hw + 0.13, hw + 0.13, wrap))
    return out


# ---------------------------------------------------------------- designs

def wooden_sword():
    """A carved practice blade: two split boards pegged to a core, nicks along the edges, twine lashings, a plain
    guard bound on with cord and a red-painted pommel knot."""
    out = [cbox(8, 9.5, 24.4, 0.95, 0.72, "a"), cbox(8, 10, 23.6, 0.35, 0.86, "a2")]
    for i in range(7):                                                     # edge boards, each a little different
        y = 9.6 + i * 2.05
        for side in (-1, 1):
            w = 0.75 - (0.28 if (i * 3 + side) % 4 == 0 else 0.0) - (0.2 if i == 6 else 0)
            x0 = 8 + side * 0.9
            out.append(box((min(x0, x0 + side * w), y, 7.52), (max(x0, x0 + side * w), y + 1.98, 8.48), "b" if (i + side) % 3 else "a"))
    for y in (12.6, 20.4):                                                 # twine lashing
        for k in range(3):
            out.append(cbox(8, y + k * 0.5, y + 0.36 + k * 0.5, 1.72, 0.85, "c2"))
    for y in (15.4, 18.2):                                                 # pegs
        out.append(box((7.65, y, 7.0), (8.35, y + 0.7, 9.0), "d2", ("z", 45, (8, y + 0.35, 8))))
    out += [cbox(8, 24.0, 25.2, 1.05, 0.6, "b2"), cbox(8, 25.2, 26.0, 0.7, 0.5, "b2"), cbox(8, 26.0, 26.5, 0.35, 0.4, "b2")]
    out += [cbox(8, 8.3, 9.6, 3.0, 0.9, "d"), cbox(8, 8.55, 9.35, 3.35, 0.7, "d2")]
    for a in (22.5, -22.5):
        out.append(box((7.55, 7.7, 6.95), (8.45, 10.3, 9.05), "c2", ("z", a, (8, 9, 8))))
    out += grip(3.6, 8.3, 0.62, "c", "c2", bands=10)
    out += [cbox(8, 2.2, 3.6, 1.0, 1.0, "e"), cbox(8, 2.5, 3.3, 1.2, 0.7, "e"), cbox(8, 2.5, 3.3, 0.7, 1.2, "e"), cbox(8, 1.7, 2.3, 0.5, 0.5, "e2")]
    for x, l in ((7.7, 1.4), (8.3, 2.0)):
        out.append(cbox(x, 1.9 - l, 1.9, 0.16, 0.16, "e2"))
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
        out.append(box((8 + side * 1.4 - 0.45, y, 7.55), (8 + side * 1.4 + 0.45, y + 1.4, 8.45), "f",
                       ("z", -22.5 * side, (8 + side * 1.4, y, 8))))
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
    out.append(box((8.8, 17.0, 7.6), (10.2, 18.4, 8.4), "b2", ("z", 45, (9.5, 17.7, 8))))   # back hook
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
        out.append(box((5.4, y, 7.6), (6.7, y + 1.3, 8.4), "f", ("z", 45, (6.05, y + 0.65, 8))))
    out.append(box((9.0, 6.0, 7.6), (9.4, 20.0, 8.4), "f2"))     # dried-blood groove on the right edge
    out += [cbox(8, 1.6, 3.0, 3.2, 1.0, "d")]
    for side in (-1, 1):                                     # horn spurs curling up
        out.append(box((8 + side * 4.0 - 0.6, 1.6, 7.4), (8 + side * 4.0 + 0.6, 5.2, 8.6), "e",
                       ("z", -22.5 * side, (8 + side * 4.0, 2.2, 8))))
    out += grip(-9.0, 1.6, 0.85, "c", "c2")
    out += [cbox(8, -3.6, -3.0, 1.05, 1.05, "g")]            # a hide strap between the two hands
    out += [cbox(8, -11.0, -9.0, 1.3, 1.1, "e"), box((7.3, -12.6, 7.3), (8.7, -11.0, 8.7), "e2", ("y", 45, (8, -11.8, 8)))]
    out.append(box((9.0, -13.6, 7.7), (9.6, -11.2, 8.3), "g2"))    # ember-scale charm on a thong
    return out


def graveborn_edge():
    """The Chained Edge: a black slab of a blade with a gold inscription down the middle, notched low on both sides
    where the chains bit, a broken link still hanging from the guard, and gold jaws holding the blade's root."""
    out = blade(5.2, 26.4, 5.6, "a", "b", "f2", "b2", thick=0.7, taper=0.3, tip_len=4.0)
    for i, y in enumerate((7.4, 9.4, 11.2, 13.4, 15.2, 17.2, 19.6)):              # the inscription: short strokes
        w = (0.42, 0.24, 0.5, 0.3, 0.44, 0.24, 0.36)[i]
        out.append(cbox(8, y, y + (1.2 if i % 2 else 0.8), w, 0.47, "a2"))
        out.append(cbox(8 + (0.36 if i % 2 else -0.36), y + 0.3, y + 0.7, 0.3, 0.46, "a2"))
    for side in (-1, 1):
        out.append(box((8 + side * 1.7 - 0.5, 8.4, 7.72), (8 + side * 1.7 + 0.5, 9.4, 8.28), "f2", ("z", 45, (8 + side * 1.7, 8.9, 8))))   # chain bites
        out.append(box((8 + side * 1.1 - 0.4, 4.2, 7.3), (8 + side * 1.1 + 0.4, 7.4, 8.7), "d", ("z", -22.5 * side, (8 + side * 1.1, 4.4, 8))))   # jaws
        out.append(cbox(8 + side * 3.0, 3.0, 4.5, 2.2, 0.7, "d2"))                       # iron arms
        out.append(cbox(8 + side * 3.0, 3.3, 4.2, 2.3, 0.82, "d"))
        out.append(box((8 + side * 5.4 - 0.9, 2.6, 7.1), (8 + side * 5.4 + 0.9, 4.4, 8.9), "f", ("z", 45, (8 + side * 5.4, 3.6, 8))))
        out.append(box((8 + side * 6.2 - 0.35, 3.4, 7.6), (8 + side * 6.2 + 0.35, 6.0, 8.4), "d", ("z", -22.5 * side, (8 + side * 6.2, 3.6, 8))))
    out += [cbox(8, 2.6, 5.0, 1.5, 1.05, "d2"), cbox(8, 3.1, 4.5, 0.6, 1.25, "e2")]
    for y, along in ((1.0, True), (-0.3, False), (-1.6, True)):                          # what is left of one chain
        x, z = 13.4, 8.0
        a, b = (0.55, 0.12) if along else (0.12, 0.55)
        for k in (-1, 1):
            out.append(cbox(x + k * (a if along else 0), y, y + 1.7, 0.14, 0.14, "b", cz=z + k * (0 if along else b)))
        for yy in (y, y + 1.45):
            out.append(cbox(x, yy, yy + 0.25, max(a, 0.14), max(b, 0.14), "b", cz=z))
    out += grip(-9.0, 2.6, 0.85, "c", "c2")
    out += [cbox(8, -9.8, -9.0, 1.2, 1.2, "d"), cbox(8, -12.0, -9.8, 1.5, 0.9, "d2"), cbox(8, -11.6, -10.2, 0.8, 1.15, "e2"),
            cbox(8, -12.8, -12.0, 0.8, 0.8, "e")]
    out += [box((9.5, -14.6, 7.7), (10.1, -10.6, 8.0), "g"), box((9.9, -13.4, 8.1), (10.4, -10.8, 8.35), "g")]   # torn red cloth
    return out


def unclaimed_blade():
    """The sword on Aurieth's altar: pale steel with a line of sky light in the fuller, a guard of six small wings,
    a white-corded grip and a pommel that holds a drop of the same light."""
    out = blade(5.4, 26.4, 4.4, "a", "b", "a2", "b2", thick=0.6, taper=0.45, tip_len=6.4)
    out += [cbox(8, 5.4, 24.0, 0.2, 0.42, "a2")]
    for y in (7.0, 8.2, 9.4):                                                             # gold flames up the root
        out.append(box((7.4, y, 7.55), (8.6, y + 1.2, 8.45), "f", ("z", 45, (8, y + 0.6, 8))))
    for side in (-1, 1):
        for i, (x, y, l) in enumerate(((2.4, 4.4, 4.6), (3.2, 3.2, 5.2), (2.6, 1.9, 3.6))):  # three feathers a side
            ang = (22.5, 0, -22.5)[i] * side
            piv = (8 + side * 1.0, y, 8)
            lo, hi = sorted((8 + side * 1.0, 8 + side * (1.0 + l)))
            out.append(box((lo, y - 0.35, 7.55), (hi, y + 0.35, 8.45), "d" if i != 1 else "f", ("z", ang, piv)))
            lo, hi = sorted((8 + side * (1.0 + l), 8 + side * (1.8 + l)))
            out.append(box((lo, y - 0.18, 7.75), (hi, y + 0.18, 8.25), "f", ("z", ang, piv)))
            lo, hi = sorted((8 + side * 1.4, 8 + side * (0.6 + l)))
            out.append(box((lo, y - 0.62, 7.8), (hi, y - 0.3, 8.2), "d2", ("z", ang, piv)))
    out += [cbox(8, 1.6, 5.4, 1.1, 0.95, "d"), cbox(8, 2.8, 4.2, 0.6, 1.12, "f2")]
    out += grip(-8.6, 1.6, 0.72, "c", "c2")
    out += [cbox(8, -3.6, -3.1, 0.95, 0.95, "d")]
    out += [cbox(8, -9.4, -8.6, 1.05, 1.05, "d"), box((7.0, -11.6, 7.2), (9.0, -9.6, 8.8), "d2", ("z", 45, (8, -10.6, 8))),
            box((7.45, -11.15, 7.0), (8.55, -10.05, 9.0), "e2", ("z", 45, (8, -10.6, 8)), glow=True), cbox(8, -12.8, -11.8, 0.4, 0.4, "f")]
    out += [box((8.9, -15.0, 7.8), (9.4, -9.4, 8.0), "g"), box((9.3, -13.6, 8.0), (9.7, -9.6, 8.2), "g2")]              # a white ribbon
    return out


def wyvern_bone_spear():
    """A hide-wrapped shaft with a wyvern fang for a head: grooved, serrated on both sides, held by three rows of
    overlapping scales, two smaller fangs beside it, ember charms on thongs and a bone butt-spike."""
    out = _haft(-13.4, 23.0, 0.58)
    n = 15
    for k in range(n):                                            # the fang, leaning a little as it narrows
        f = (k + 0.5) / n
        y = 24.0 + k * 0.533
        x = 8 + 0.7 * f ** 2
        w = 1.35 * (1 - f) ** 0.65 + 0.12
        top = min(32.0, y + 0.57)
        out.append(cbox(x, y, top, w, w * 0.42, "b"))
        out.append(cbox(x, y, top, w * 0.55, w * 0.62, "f" if k % 4 else "b2"))
        if k in (2, 5, 8, 10):                                    # serrations
            for side in (-1, 1):
                out.append(cbox(x + side * (w + 0.12), y, y + 0.4, 0.24, 0.16, "f"))
    for r, (y, w) in enumerate(((21.6, 1.05), (22.8, 1.2), (24.0, 1.3))):   # collar of overlapping scales
        out.append(cbox(8, y, y + 1.4, w, w, "d" if r % 2 else "d2"))
        for dx, dz in ((-1, 0), (1, 0), (0, -1), (0, 1)):
            out.append(cbox(8 + dx * (w + 0.12), y - 0.35, y + 1.0, 0.18 if dx else 0.5, 0.18 if dz else 0.5, "d2" if r % 2 else "d", cz=8 + dz * (w + 0.12)))
    for side in (-1, 1):                                          # side fangs
        for k in range(6):
            f = k / 6
            out.append(cbox(8 + side * (1.5 + 0.9 * f ** 0.7), 23.4 + k * 0.62, 24.1 + k * 0.62, 0.42 * (1 - f) + 0.1, 0.36 * (1 - f) + 0.1, "b" if k < 4 else "f"))
    for x, z, l in ((9.2, 7.2, 3.2), (6.9, 8.9, 2.4), (9.0, 9.0, 4.0)):       # charms
        out.append(cbox(x, 21.6 - l, 21.8, 0.09, 0.09, "c2", cz=z))
        out.append(box((x - 0.35, 21.6 - l - 0.7, z - 0.2), (x + 0.35, 21.6 - l, z + 0.2), "e2", ("z", 45, (x, 21.6 - l - 0.35, z)), glow=True))
    for y in (11.0, 12.4, 13.8, 15.2):
        out.append(cbox(8, y, y + 0.8, 0.8, 0.8, "f2"))
    out += [cbox(8, -15.6, -14.6, 0.35, 0.35, "f")]
    return out


def iron_dagger():
    """A parrying dagger: a leaf blade that swells before the point with a fuller either side of the rib, a down-swept
    cross with knobbed tips, a ring guard for the thumb, a twisted grip and a disc pommel with a red cord."""
    out = []
    n = 16
    for k in range(n):
        f = (k + 0.5) / n
        y = 9.6 + k * 0.62
        w = 0.72 + 0.34 * math.sin(math.pi * max(0.0, min(1.0, (f - 0.1) / 0.75))) if f < 0.6 else max(0.08, 1.0 * (1 - (f - 0.6) / 0.4) ** 0.8)
        out.append(cbox(8, y, y + 0.66, w, 0.1, "b"))
        out.append(cbox(8, y, y + 0.66, w * 0.62, 0.22 * (1 - 0.4 * f), "a"))
        if f < 0.8:
            out.append(cbox(8, y, y + 0.66, 0.13, 0.34 * (1 - 0.4 * f), "a2"))
    out += [cbox(8, 8.8, 9.7, 1.9, 0.6, "d"), cbox(8, 8.6, 10.2, 0.85, 0.72, "d2"), box((7.6, 9.0, 7.15), (8.4, 9.8, 8.85), "e2", ("z", 45, (8, 9.4, 8)))]
    for side in (-1, 1):
        out.append(box((8 + side * 2.3 - 0.7, 8.4, 7.55), (8 + side * 2.3 + 0.7, 9.2, 8.45), "d", ("z", 22.5 * side, (8 + side * 1.9, 9, 8))))
        out.append(box((8 + side * 3.1 - 0.42, 7.6, 7.45), (8 + side * 3.1 + 0.42, 8.5, 8.55), "d2", ("z", 45, (8 + side * 3.1, 8.05, 8))))
    out += [cbox(8, 7.2, 7.6, 0.9, 0.2, "d", cz=9.5), cbox(7.1, 7.4, 9.0, 0.2, 0.2, "d", cz=9.5), cbox(8.9, 7.4, 9.0, 0.2, 0.2, "d", cz=9.5)]
    out += grip(5.4, 8.8, 0.55, "c", "c2", bands=8)
    out += [cbox(8, 4.0, 5.5, 0.95, 0.42, "e"), cbox(8, 4.35, 5.15, 1.15, 0.36, "e"), cbox(8, 4.45, 5.05, 0.4, 0.55, "e2")]
    for x, l in ((7.9, 2.2), (8.3, 1.6)):
        out.append(cbox(x, 4.1 - l, 4.2, 0.1, 0.1, "e2", cz=8.4))
        out.append(cbox(x, 3.7 - l, 4.2 - l, 0.2, 0.2, "e2", cz=8.4))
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
    """An ash-wood war spear: a broad leaf head with a raised midrib, side wings that stop a charge, a sinew-bound
    socket, a full red tassel and an iron butt spike."""
    out = _haft(-13.0, 22.5, 0.56)
    out += [cbox(8, 21.0, 24.2, 0.85, 0.85, "d"), cbox(8, 21.4, 22.0, 1.05, 1.05, "d2"), cbox(8, 23.2, 23.8, 1.0, 1.0, "d2")]
    n = 14                                                        # ends at 32, the most a model may reach
    for k in range(n):
        f = (k + 0.5) / n
        w = max(0.14, 1.85 * math.sin(math.pi * min(1.0, 0.22 + f * 0.86)) * (1 - f ** 3))
        y = 23.9 + k * 0.575
        top = min(32.0, y + 0.61)
        out.append(cbox(8, y, top, w, 0.12, "b"))
        out.append(cbox(8, y, top, w * 0.6, 0.27 * (1 - 0.4 * f), "f"))
        if f < 0.9:
            out.append(cbox(8, y, top, 0.2, 0.5 * (1 - 0.5 * f), "b2"))
    for side in (-1, 1):                                          # wings
        for k in range(4):
            out.append(cbox(8 + side * (1.1 + k * 0.5), 22.2 + k * 0.32, 23.3 + k * 0.28, 0.3, 0.32 - k * 0.05, "f" if k < 3 else "b"))
    for i in range(12):                                           # the tassel, two rows of uneven locks
        t = i * math.pi / 6
        r, l = (0.95, 3.0) if i % 2 else (1.15, 2.2)
        x, z = 8 + r * math.cos(t), 8 + r * math.sin(t)
        out.append(cbox(x, 20.9 - l - (i % 3) * 0.3, 21.0, 0.27, 0.27, "e2", cz=z))
    out += [cbox(8, 20.6, 21.2, 1.3, 1.3, "c2")]
    out += [cbox(8, -15.7, -15.0, 0.3, 0.3, "f")]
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


def _haft(y0, y1, w=0.62):
    """A wooden haft with proud grain ridges, a leather-bound grip at each hand and a studded iron butt."""
    out = [cbox(8, y0, y1, w, w, "a"), cbox(8, y0, y1, w * 0.5, w + 0.1, "a2"), cbox(8, y0, y1, w + 0.1, w * 0.5, "a2")]
    for lo in (-4.0, 4.0):
        out.append(cbox(8, lo, lo + 5.0, w + 0.14, w + 0.14, "c"))
        for k in range(5):
            out.append(cbox(8, lo + 0.2 + k, lo + 0.7 + k, w + 0.28, w + 0.28, "c2"))
        for y in (lo - 0.35, lo + 5.0):
            out.append(cbox(8, y, y + 0.4, w + 0.34, w + 0.34, "d2"))
    out += [cbox(8, y0 - 1.4, y0 + 0.4, w + 0.32, w + 0.32, "d"), cbox(8, y0 - 1.0, y0 - 0.4, w + 0.5, w + 0.5, "d2"),
            box((7.3, y0 - 2.3, 7.3), (8.7, y0 - 1.2, 8.7), "e", ("y", 45, (8, y0 - 1.8, 8)))]
    return out


def iron_great_axe():
    """A two-hand war axe: a bearded crescent blade ground to a bright edge, a brass-inlaid cheek with a hole cut
    through it, a hooked back spike, langets riveted down the haft and a red cloth under the head."""
    out = _haft(-12.0, 26.0)
    out += [cbox(8, 19.6, 27.0, 1.05, 1.05, "d"), cbox(8, 26.8, 27.6, 1.3, 1.3, "d2"), cbox(8, 19.2, 20.0, 1.3, 1.3, "d2"),
            box((7.4, 27.4, 7.4), (8.6, 29.0, 8.6), "f", ("y", 45, (8, 28, 8))), cbox(8, 29.0, 30.0, 0.3, 0.3, "b")]
    for z in (6.86, 9.14):                                        # langets with rivets
        out.append(cbox(8, 13.4, 19.6, 0.4, 0.14, "d", cz=z))
        for y in (14.0, 16.2, 18.4):
            out.append(cbox(8, y, y + 0.5, 0.25, 0.26, "f", cz=z))
    for k in range(16):                                           # the blade: a crescent with a long lower beard
        f = (k + 0.5) / 16
        y = 15.6 + k * 0.92
        edge = 1.1 + 3.4 * abs(2 * f - 1.1) ** 2.2                # edge line, bulging in the middle
        back = 6.95 if 0.34 < f < 0.86 else 6.95 - 3.4 * (abs(f - 0.6) - 0.26) / 0.3
        if back - edge < 0.7:
            back = edge + 0.7
        hole = 0.5 < f < 0.66
        if hole:
            out += [box((edge + 1.2, y, 7.55), (3.9, y + 0.95, 8.45), "b2"), box((5.3, y, 7.45), (back, y + 0.95, 8.55), "b2")]
        else:
            out.append(box((min(edge + 1.2, back - 0.1), y, 7.5), (back, y + 0.95, 8.5), "b2"))
        out.append(box((edge + 0.5, y, 7.72), (edge + 1.5, y + 0.95, 8.28), "f"))
        out.append(box((edge, y, 7.88), (edge + 0.7, y + 0.95, 8.12), "b"))
    for y, a in ((20.6, 22.5), (25.6, -22.5)):                    # inlay lines on the cheek
        out.append(box((4.0, y, 7.38), (6.9, y + 0.4, 8.62), "e2", ("z", a, (6.9, y, 8))))
    for k in range(6):                                            # back spike, hooked down
        f = k / 6
        out.append(box((8.9 + k * 0.72, 22.4 - 1.5 * f * f, 7.5 + 0.3 * f), (9.7 + k * 0.72, 24.4 - 3.0 * f * f, 8.5 - 0.3 * f), "f" if k < 4 else "b"))
    out += [cbox(8.9, 22.0, 24.8, 0.4, 0.8, "d2")]
    for x, z, l in ((7.0, 7.1, 3.4), (8.6, 7.0, 4.6), (7.2, 9.0, 4.0), (8.8, 8.9, 3.0)):   # cloth
        out.append(box((x - 0.35, 19.4 - l, z - 0.1), (x + 0.35, 19.4, z + 0.1), "e2"))
    return out


def iron_scythe():
    """A war scythe: a grained snath with two turned pegs, a riveted collar and a long crescent whose back is a thick
    rib and whose inside edge is ground bright."""
    out = _haft(-12.0, 25.4, 0.56)
    for y in (1.6, 13.4):                                         # turned hand pegs with an iron ring
        out += [cbox(9.4, y, y + 1.0, 1.3, 0.42, "c"), cbox(10.9, y - 0.15, y + 1.15, 0.4, 0.55, "c"), cbox(8.9, y - 0.12, y + 1.12, 0.25, 0.6, "d2"),
                cbox(8, y - 0.2, y + 1.2, 0.8, 0.8, "d")]
    out += [cbox(8, 24.2, 28.2, 1.0, 1.0, "d"), cbox(8, 23.8, 24.5, 1.25, 1.25, "d2"), cbox(8, 27.8, 28.5, 1.25, 1.25, "d2"),
            box((7.4, 28.4, 7.4), (8.6, 29.6, 8.6), "e", ("y", 45, (8, 29, 8)))]
    for z in (6.9, 9.1):
        for y in (25.0, 26.8):
            out.append(cbox(8, y, y + 0.6, 0.3, 0.2, "f", cz=z))
    n = 24
    for i in range(n):                                            # the crescent
        f = (i + 0.5) / n
        x1 = 7.2 - i * 0.66
        y1 = 26.6 - 6.0 * f ** 2
        w = max(0.3, 1.75 * math.sqrt(max(0.0, 1 - f ** 2.6)))
        out.append(box((x1 - 0.7, y1 - w * 0.5, 7.62), (x1, y1 + w * 0.6, 8.38), "f"))
        out.append(box((x1 - 0.7, y1 + w * 0.42, 7.4), (x1, y1 + w * 0.8, 8.6), "e2" if i < 20 else "f"))
        out.append(box((x1 - 0.7, y1 - w, 7.78), (x1, y1 - w * 0.4, 8.22), "b2"))
        out.append(box((x1 - 0.7, y1 - w - 0.4, 7.9), (x1, y1 - w + 0.15, 8.1), "b"))
    out += [box((4.6, 24.9, 7.3), (7.2, 25.7, 8.7), "d2", ("z", 22.5, (7.2, 25.4, 8))), box((9.0, 25.4, 7.5), (10.8, 26.6, 8.5), "f"),
            box((10.2, 25.4, 7.6), (11.4, 26.6, 8.4), "b2", ("z", 45, (10.8, 26, 8)))]
    return out


def iron_warhammer():
    """A war maul: a waisted block of iron between two studded faces, brass bands, a pyramid-toothed striking face, a
    four-sided pick behind and a top spike."""
    out = _haft(-12.0, 22.6)
    out += [box((5.8, 22.0, 6.2), (10.2, 27.2, 9.8), "b2"), box((6.2, 21.6, 6.7), (9.8, 27.6, 9.3), "d")]
    out += [box((2.9, 21.5, 5.7), (6.0, 27.7, 10.3), "b"), box((2.4, 21.9, 6.1), (3.0, 27.3, 9.9), "f"), box((9.8, 22.0, 6.2), (11.2, 27.2, 9.8), "b")]
    for x in (5.5, 9.4):                                          # brass bands
        out.append(box((x, 21.3, 5.5), (x + 0.6, 27.9, 10.5) if x < 6 else (x + 0.6, 27.5, 10.1), "e2"))
    for y in (22.5, 24.1, 25.7):                                  # teeth on the striking face
        for z in (6.7, 8.0, 9.3):
            out.append(box((1.8, y, z - 0.45), (2.6, y + 1.0, z + 0.45), "f"))
            out.append(box((1.4, y + 0.28, z - 0.2), (1.9, y + 0.72, z + 0.2), "b"))
    for k in range(6):                                            # the pick
        w = 1.35 * (1 - k / 6.5)
        out.append(box((11.1 + k * 0.72, 24.6 - w - k * 0.12, 8 - w), (11.95 + k * 0.72, 24.6 + w - k * 0.12, 8 + w), "b2" if k % 2 else "f"))
    out += [cbox(8, 20.6, 22.0, 1.15, 1.15, "d"), cbox(8, 20.2, 20.8, 1.4, 1.4, "d2"), cbox(8, 27.4, 28.4, 1.0, 1.0, "d2"),
            box((7.4, 28.2, 7.4), (8.6, 29.8, 8.6), "f", ("y", 45, (8, 29, 8))), cbox(8, 29.8, 30.8, 0.3, 0.3, "b")]
    for z in (6.05, 9.95):                                        # a brass boss and bolts on each cheek
        out.append(box((7.2, 23.8, z - 0.2), (8.8, 25.4, z + 0.2), "e2", ("z", 45, (8, 24.6, z))))
        for x in (6.8, 9.0):
            for y in (22.6, 26.2):
                out.append(box((x - 0.25, y, z - 0.15), (x + 0.25, y + 0.5, z + 0.15), "f"))
    for z in (6.86, 9.14):
        out.append(cbox(8, 15.0, 20.4, 0.4, 0.14, "d", cz=z))
        for y in (15.6, 18.6):
            out.append(cbox(8, y, y + 0.5, 0.25, 0.26, "f", cz=z))
    return out


def gnawtooth():
    """A Crystal Gnawer's two amethyst incisors, bound side by side into one chisel-ended dagger: a gap runs
    down the middle, the cut end is bevelled like a rodent's bite, and a jawbone makes the guard."""
    out = []
    for side in (-1, 1):
        for k in range(10):                                              # each tooth bows out, then in
            f = (k + 0.5) / 10
            x = 8 + side * (0.62 + 0.42 * math.sin(math.pi * f))
            y = 9.4 + k * 0.92
            w = 0.62 - 0.12 * f
            out.append(cbox(x, y, y + 0.96, w, 0.42 - 0.14 * f, "a"))
            out.append(box((x + side * w - 0.12, y, 7.75), (x + side * w + 0.16, y + 0.96, 8.25), "b", glow=True))
        out.append(box((8 + side * 0.72 - 0.5, 18.5, 7.8), (8 + side * 0.72 + 0.5, 19.7, 8.2), "b2",
                       ("z", -22.5 * side, (8 + side * 0.72, 18.6, 8))))
    out += [cbox(8, 8.6, 9.8, 1.7, 0.9, "d"), cbox(8, 8.9, 9.5, 1.0, 1.1, "d2")]
    for side in (-1, 1):                                                 # the jaw's two hinges
        out.append(box((8 + side * 2.2 - 0.9, 8.4, 7.45), (8 + side * 2.2 + 0.9, 9.4, 8.55), "f",
                       ("z", 22.5 * side, (8 + side * 2.2, 8.9, 8))))
    out += grip(5.0, 8.6, 0.62, "c", "c2", bands=3)
    out += [box((7.2, 3.5, 7.2), (8.8, 5.0, 8.8), "e", ("y", 45, (8, 4.2, 8))), cbox(8, 3.0, 3.6, 0.4, 0.4, "e2")]
    return out


def _tusk(x, y, side, lift, part, tip, n=7, reach=0.95, hw=0.95):
    """A boar tusk growing sideways out of (x, y) and curling up, in slices that overlap to the point."""
    out = []
    m = n * 2
    step = reach * (n - 1) / m
    for k in range(m):
        f, g = k / m, (k + 1) / m
        w = hw * (1 - 0.85 * f)
        out.append(cbox(x + side * step * (k + 0.5), y + lift * f ** 2 - w, y + lift * g ** 2 + w * 0.8, step * 0.55, w,
                        part if f < 0.75 else tip))
    return out


def tuskbreaker():
    """A maul with a Tusked Rampager's skull-stone for a head: a cracked, mossy block with a rift glow in the
    crack, and the beast's own tusks curling up from both faces."""
    out = [cbox(8, -12.0, 23.0, 0.68, 0.68, "a"), cbox(8, -12.0, 23.0, 0.36, 0.74, "a2")]
    out += [box((4.8, 21.4, 5.9), (11.2, 27.0, 10.1), "b"), box((5.3, 26.6, 6.3), (10.7, 27.8, 9.7), "b2"),
            box((4.4, 22.2, 6.6), (11.6, 26.2, 9.4), "b2")]
    out += _tusk(4.6, 23.0, -1, 5.0, "d", "f") + _tusk(11.4, 23.0, 1, 5.0, "d", "f")
    for y, x, a in ((22.0, 7.4, 22.5), (23.8, 8.3, -22.5), (25.4, 7.6, 22.5)):   # the rift crack, both faces
        out.append(box((x - 0.22, y, 5.8), (x + 0.22, y + 1.9, 10.2), "f2", ("z", a, (x, y + 0.9, 8)), glow=True))
    out += [box((5.0, 27.4, 6.2), (8.4, 28.2, 8.9), "e"), box((8.0, 27.5, 7.4), (10.4, 28.0, 9.6), "e2"),
            box((9.6, 25.4, 9.9), (11.0, 27.2, 10.4), "e")]                      # moss
    out += [cbox(8, 20.2, 21.6, 1.15, 1.15, "d2"), cbox(8, 19.6, 20.3, 0.95, 0.95, "c2")]
    for y in (-3.0, -1.6, -0.2, 1.2, 8.0, 9.4):
        out.append(cbox(8, y, y + 0.9, 0.88, 0.88, "c2"))
    out += [cbox(8, -13.8, -12.0, 0.95, 0.95, "d2")]
    return out


def lineholder():
    """A hobgoblin line soldier's spear made whole: a long four-sided iron head with a cross-lug under it so
    nothing runs up the shaft, a shield boss riveted on as a collar and a strip of the band's red cloth."""
    out = [cbox(8, -14.0, 21.0, 0.6, 0.6, "a"), cbox(8, -14.0, 21.0, 0.34, 0.66, "a2")]
    for k in range(12):                                                 # the head: broad shoulders, long point
        f = (k + 0.5) / 12
        w = 1.75 * (f / 0.16) if f < 0.16 else 1.75 * (1 - (f - 0.16) / 0.84) ** 0.8
        w = max(0.14, w)
        y = 22.6 + k * 0.77
        out.append(cbox(8, y, min(32.0, y + 0.82), w, 0.24, "b"))
        out.append(cbox(8, y, min(32.0, y + 0.82), max(0.12, w * 0.4), 0.55 * (1 - 0.7 * f), "f"))
    out += [cbox(8, 20.4, 22.8, 0.95, 0.95, "d")]
    for side in (-1, 1):                                                # stop lugs
        out.append(box((8 + side * 2.0 - 1.2, 21.0, 7.5), (8 + side * 2.0 + 1.2, 21.9, 8.5), "d2",
                       ("z", 22.5 * side, (8 + side * 1.0, 21.4, 8))))
    out += [cbox(8, 18.6, 20.4, 1.35, 1.35, "e"), cbox(8, 19.1, 19.9, 1.6, 0.9, "e2"), cbox(8, 19.1, 19.9, 0.9, 1.6, "e2")]
    for i, (dx, l) in enumerate(((0.75, 5.2), (1.15, 4.0), (0.95, 6.0))):   # cloth, three torn tails
        out.append(box((8 + dx, 18.6 - l, 7.3 + i * 0.5), (8 + dx + 0.18, 18.8, 7.75 + i * 0.5), "c" if i != 1 else "c2"))
    for y in (0.0, 1.4, 2.8, 9.0, 10.4):
        out.append(cbox(8, y, y + 0.9, 0.76, 0.76, "c2"))
    out += [cbox(8, -15.2, -14.0, 0.8, 0.8, "d"), cbox(8, -16.0, -15.2, 0.4, 0.4, "b2")]
    return out


def oathkeeper():
    """A Vowless knight's longsword, remade from its shards: the breaks were never hidden, the same cold blue
    flame that held the empty armour together burns in them, and the vow's ember sits in the guard."""
    out = blade(10.4, 20.6, 3.3, "a", "b", "a2", "b2", thick=0.55)
    for y, a in ((13.6, 22.5), (17.4, -22.5), (20.8, 22.5), (24.0, -22.5)):     # mended breaks
        out.append(box((6.75, y, 7.66), (9.25, y + 0.26, 8.34), "f", ("z", a, (8, y + 0.13, 8)), glow=True))
    out += [cbox(8, 9.3, 10.4, 3.4, 0.7, "d")]
    for side in (-1, 1):                                                # straight arms that drop at the ends
        out.append(cbox(8 + side * 3.6, 7.9, 10.6, 0.5, 0.8, "d2"))
        out.append(cbox(8 + side * 3.6, 10.6, 11.4, 0.25, 0.45, "d"))
    out += [box((7.1, 8.9, 7.0), (8.9, 10.7, 9.0), "d2", ("z", 45, (8, 9.8, 8))),
            box((7.45, 9.25, 6.8), (8.55, 10.35, 9.2), "f2", ("z", 45, (8, 9.8, 8)), glow=True)]
    out += grip(3.6, 9.0, 0.68, "c", "c2")
    out += [cbox(8, 2.2, 3.6, 1.0, 1.0, "e"), cbox(8, 1.5, 2.3, 0.6, 0.6, "d2"), box((7.6, 2.6, 6.85), (8.4, 3.3, 9.15), "e2", glow=True)]
    return out


def rimefang():
    """A needle of ice from a Rime Husk's claw: a long six-sided icicle that never melts, thinner spurs frozen
    around its root and a guard of frost plates."""
    out = []
    for k in range(20):
        f = (k + 0.5) / 20
        w = 0.78 * (1 - f) ** 0.7 + 0.08
        y = 10.0 + k * 1.09
        out.append(cbox(8, y, min(32.0, y + 1.13), w, w * 0.55, "a"))
        out.append(cbox(8, y, min(32.0, y + 1.13), w * 0.5, w * 0.85, "b" if k % 5 else "b2"))
    for side, y, l in ((-1, 10.4, 4.6), (1, 10.8, 6.0), (-1, 13.2, 3.0)):         # spurs along the root
        x = 8 + side * 0.95
        out.append(box((x - 0.26, y, 7.74), (x + 0.26, y + l, 8.26), "f"))
        out.append(box((x - 0.14, y + l, 7.86), (x + 0.14, y + l + 0.9, 8.14), "b2"))
    for a, part in ((0, "d"), (45, "e")):                                      # frost plates: an eight-point star
        out.append(box((5.9, 9.3, 7.55), (10.1, 9.95, 8.45), part, ("y", a, (8, 9.6, 8))))
        out.append(box((7.55, 9.3, 5.9), (8.45, 9.95, 10.1), part, ("y", a, (8, 9.6, 8))))
    for side in (-1, 1):                                                       # icicles hanging over the hand
        for x, l in ((1.7, 2.8), (1.15, 1.7)):
            out.append(cbox(8 + side * x, 9.4 - l, 9.4, 0.2, 0.2, "f"))
    out += grip(4.0, 9.3, 0.55, "c", "c2", bands=4)
    out += [box((7.2, 2.5, 7.2), (8.8, 4.1, 8.8), "e", ("y", 45, (8, 3.3, 8))), cbox(8, 1.7, 2.6, 0.3, 0.3, "e2")]
    return out


def ravagers_cleaver():
    """An orc's idea of an axe: one huge slab of dark iron with a chipped edge and a hole knocked through it,
    a piece of the Warboss's own cleaver riveted in, orc tusks for a back spike and red cord on the haft."""
    out = [cbox(8, -12.0, 27.6, 0.72, 0.72, "a"), cbox(8, -12.0, 27.6, 0.38, 0.78, "a2")]
    # The slab, built around the hole (x 4.4-5.6, y 23.2-24.6).
    out += [box((2.2, 17.6, 7.55), (7.6, 23.2, 8.45), "d"), box((2.2, 24.6, 7.55), (7.6, 28.4, 8.45), "d"),
            box((2.2, 23.2, 7.55), (4.4, 24.6, 8.45), "d"), box((5.6, 23.2, 7.55), (7.6, 24.6, 8.45), "d")]
    edge = ((16.4, 1.9, "b"), (18.3, 1.8, "b2"), (20.1, 1.4, "b"), (21.7, 2.2, "b2"), (23.9, 1.9, "b"), (25.8, 1.7, "b2"), (27.5, 1.9, "b"))
    for i, (y, h, part) in enumerate(edge):                                    # chipped edge: uneven teeth
        out.append(box((0.9 + (i % 3) * 0.28, y, 7.76), (2.4, y + h, 8.24), part))
    out += [box((2.0, 15.6, 7.66), (4.6, 17.8, 8.34), "d2", ("z", 22.5, (3.3, 17.0, 8)))]    # beard
    out += [box((3.0, 19.0, 7.35), (6.6, 22.0, 8.65), "f"), box((3.3, 19.3, 7.25), (4.0, 20.0, 8.75), "b2"),
            box((5.6, 21.0, 7.25), (6.3, 21.7, 8.75), "b2")]                               # riveted plate
    out += [box((3.2, 25.6, 7.45), (6.9, 26.1, 8.55), "f2"), box((3.2, 26.8, 7.45), (6.9, 27.3, 8.55), "f2")]  # war paint
    out += [cbox(8, 17.4, 19.0, 1.1, 1.1, "d2"), cbox(8, 27.0, 28.6, 1.1, 1.1, "d2")]
    out += _tusk(8.9, 21.2, 1, 3.6, "e", "e2", n=6, reach=0.85, hw=0.8) + _tusk(8.9, 25.0, 1, 3.0, "e", "e2", n=5, reach=0.8, hw=0.65)
    for y in (-4.0, -2.8, -1.6, 4.0, 5.2, 6.4, 7.6):
        out.append(cbox(8, y, y + 0.9, 0.95, 0.95, "c" if int(y * 10) % 3 else "c2"))
    out += [cbox(8, -14.0, -12.0, 1.05, 1.05, "d"), box((7.3, -15.2, 7.3), (8.7, -14.0, 8.7), "e", ("y", 45, (8, -14.6, 8)))]
    return out


def mirereap():
    """A Mire Hydra's fangs grown together into a scythe: a crooked bog-wood snath wound with living vine, a
    crescent of overlapping fangs and a regrowth gland still glowing where blade meets haft."""
    out = []
    for k in range(20):                                                   # a crooked snath
        y = -12.0 + k * 1.92
        x = 8 + 0.35 * math.sin(k * 0.9)
        out.append(cbox(x, y, y + 2.0, 0.6, 0.6, "a" if k % 3 else "a2"))
    for k in range(26):                                                   # vine spiral
        y = -6.0 + k * 1.2
        x = 8 + 0.35 * math.sin((y + 12) / 1.92 * 0.9)
        a = k * 1.05
        out.append(cbox(x + 0.62 * math.cos(a), y, y + 1.1, 0.24, 0.24, "f" if k % 4 == 0 else "e", cz=8 + 0.62 * math.sin(a)))
    out += [cbox(9.2, 4.0, 4.9, 1.2, 0.4, "c"), cbox(9.2, 14.0, 14.9, 1.2, 0.4, "c")]
    out += [cbox(8, 24.6, 27.8, 1.15, 1.15, "d"), cbox(8, 25.2, 27.2, 1.4, 0.9, "d2")]
    out.append(box((7.2, 25.4, 6.6), (8.8, 27.0, 9.4), "e2", ("z", 45, (8, 26.2, 8)), glow=True))
    for i in range(22):                                                   # crescent
        f = (i + 0.5) / 22
        x1, y1 = 7.2 - f * 16.2, 26.6 - 6.2 * f ** 2
        w = max(0.22, 1.75 * math.sqrt(max(0.0, 1 - f ** 2.4)))
        out.append(box((x1 - 0.8, y1 - w, 7.66), (x1, y1 + w * 0.55, 8.34), "b"))
        out.append(box((x1 - 0.8, y1 + w * 0.4, 7.56), (x1, y1 + w * 0.7, 8.44), "d"))
    for i in range(6):                                                    # fang tips under the edge
        f = 0.10 + i * 0.145
        x1, y1 = 7.2 - f * 16.2, 26.6 - 6.2 * f ** 2
        w = 1.75 * math.sqrt(1 - f ** 2.4)
        out.append(box((x1 - 0.5, y1 - w - 1.1, 7.78), (x1 + 0.35, y1 - w + 0.3, 8.22), "b2", ("z", 22.5, (x1, y1 - w, 8))))
    out += [cbox(8, -13.6, -12.0, 0.8, 0.8, "d")]
    return out


def duskveil():
    """A Dusk Blade's sword: black glass that drinks the light with one violet line for an edge, petrified
    bark for a guard, strips of dusk cloth on the grip and one amber eye in the pommel."""
    out = []
    y0, y1, n = 11.0, 31.9, 30
    h = (y1 - y0) / n
    for k in range(n):
        f = (k + 0.5) / n
        y = y0 + k * h
        top = min(32.0, y + h + 0.04)
        xs = 8.7 + 2.3 * f ** 1.8
        w = 1.35 + 0.35 * math.sin(math.pi * min(1.0, f * 1.15))           # a little belly, unlike the straight katana
        if f > 0.84:
            w = max(0.16, w * (1 - (f - 0.84) / 0.16) ** 0.8)
        xe = xs - w
        out.append(box((xe + 0.3, y, 7.74), (xs, top, 8.26), "a"))
        out.append(box((xs - 0.34, y, 7.62), (xs, top, 8.38), "a2"))
        out.append(box((xe, y, 7.88), (xe + min(w, 0.36), top, 8.12), "b", glow=True))
    for y, x in ((13.5, 8.55), (17.0, 8.75), (20.6, 9.1)):                    # notches of bark along the spine
        out.append(box((x - 0.1, y, 7.7), (x + 0.75, y + 1.0, 8.3), "f2", ("z", 45, (x + 0.3, y + 0.5, 8))))
    out += [cbox(8, 9.6, 10.3, 1.7, 0.9, "e"), cbox(8, 10.0, 11.2, 0.95, 0.55, "f2")]
    for side in (-1, 1):                                                   # bark thorns: one up, one down
        out.append(box((8 + side * 2.2 - 0.8, 9.5, 7.6), (8 + side * 2.2 + 0.8, 10.2, 8.4), "f2",
                       ("z", 22.5, (8 + side * 2.2, 9.9, 8))))
        out.append(box((8 + side * 3.2 - 0.45, 9.9 + side * 0.7 - 0.3, 7.7), (8 + side * 3.2 + 0.45, 9.9 + side * 0.7 + 0.3, 8.3), "e",
                       ("z", 45, (8 + side * 3.2, 9.9 + side * 0.7, 8))))
    out += grip(2.6, 9.6, 0.6, "c", "c2", bands=6)
    out += [cbox(8, 1.4, 2.6, 0.85, 0.75, "e"), box((7.65, 1.65, 7.1), (8.35, 2.35, 8.9), "e2", ("z", 45, (8, 2.0, 8)), glow=True)]
    for i, (dx, l) in enumerate(((-0.35, 3.0), (0.2, 4.2))):               # cloth tails
        out.append(box((8 + dx, 1.5 - l, 7.8 + i * 0.25), (8 + dx + 0.4, 1.5, 7.92 + i * 0.25), "d" if i else "d2"))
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

# Which side of each model faces forward in the hand (away from the player, the side that cuts). In a model +x
# is the front unless the weapon is named here: these were drawn with the edge, axe head, hammer face or teeth on
# -x, so the hand turns them half way round. Without it the katana's edge pointed back at the player (owner
# playtest 2026-12-24, "the sword/katana is facing the wrong way").
FRONT_IS_MINUS_X = {"iron_katana", "duskveil", "iron_great_axe", "iron_scythe", "mirereap", "ravagers_cleaver",
                    "iron_warhammer", "wyvern_bone_greatsword", "netherite_sword"}


def in_hand(display, minus_x):
    """The display with the weapon's front turned forward in both hands. A half turn needs the lean (z) negated
    too, so the blade still leans the way every pose expects. The game itself negates y and z for the left hand,
    so the left entry carries the opposite signs of the right one to end up facing the same way."""
    out = {k: dict(v) for k, v in display.items()}
    for view in ("thirdperson", "firstperson"):
        x, y, z = display[f"{view}_righthand"]["rotation"]
        right = [x, -y, -z] if minus_x else [x, y, z]
        out[f"{view}_righthand"]["rotation"] = right
        out[f"{view}_lefthand"]["rotation"] = [right[0], -right[1], -right[2]]
    return out


DESIGNS = {
    "wooden_sword": (wooden_sword, "minecraft", SWORD_DISPLAY),
    "stone_sword": (stone_sword, "minecraft", SWORD_DISPLAY),
    "iron_sword": (iron_sword, "minecraft", SWORD_DISPLAY),
    "golden_sword": (golden_sword, "minecraft", SWORD_DISPLAY),
    "diamond_sword": (diamond_sword, "minecraft", SWORD_DISPLAY),
    "netherite_sword": (netherite_sword, "minecraft", SWORD_DISPLAY),
    "wyvern_bone_greatsword": (wyvern_bone_greatsword, "projectzero", GREAT_DISPLAY),
    "graveborn_edge": (graveborn_edge, "projectzero", GREAT_DISPLAY),
    "unclaimed_blade": (unclaimed_blade, "projectzero", GREAT_DISPLAY),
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
    "iron_warhammer": (iron_warhammer, "projectzero", SPEAR_DISPLAY),
    # Forged from monster parts (§18a).
    "gnawtooth": (gnawtooth, "projectzero", SWORD_DISPLAY),
    "tuskbreaker": (tuskbreaker, "projectzero", SPEAR_DISPLAY),
    "lineholder": (lineholder, "projectzero", SPEAR_DISPLAY),
    "oathkeeper": (oathkeeper, "projectzero", SWORD_DISPLAY),
    "rimefang": (rimefang, "projectzero", SWORD_DISPLAY),
    "ravagers_cleaver": (ravagers_cleaver, "projectzero", SPEAR_DISPLAY),
    "mirereap": (mirereap, "projectzero", SPEAR_DISPLAY),
    "duskveil": (duskveil, "projectzero", SWORD_DISPLAY),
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
            "elements": els, "display": in_hand(display, name in FRONT_IS_MINUS_X)})
        print(f"{name}: {len(els)} cubes")
    if "--preview" in sys.argv:
        at = sys.argv.index("--preview") + 1
        preview(sys.argv[at], sys.argv[at + 1:])


def preview(out, only=None):
    """Side, three-quarter and edge-on views of every weapon, or of those named after the output path."""
    sys.path.insert(0, os.path.dirname(__file__))
    import numpy as np
    import render_model as rm

    tiles = []
    for name, (fn, ns, display) in DESIGNS.items():
        if only and name not in only:
            continue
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
