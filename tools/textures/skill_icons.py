"""Skill icons for every skill that still showed initials in the HUD (textures/gui/skills/<id>.png, 16x16).

Run from the repo root:  python tools/textures/skill_icons.py [--preview out.png] [--force]

Owner 2026-12-13: "some skills don't have icons, only letters to represent them". Matches the hand-drawn icons
already in the folder (dash, tempest_call, shadow_step...): a dark vignette tinted by the skill's colour, then a
two-tone glyph (light rim, mid core) with an optional accent. Each skill gets a glyph that says what it does, in
its school's colours. Existing icons are never overwritten unless --force is given.
"""
from __future__ import annotations

import json
import math
import sys
from pathlib import Path

from PIL import Image, ImageChops, ImageDraw

ROOT = Path("src/main/resources")
SKILLS = ROOT / "data/projectzero/skills"
OUT = ROOT / "assets/projectzero/textures/gui/skills"

# light rim, mid core, accent
PAL = {
    "arcane": ((196, 176, 255), (128, 96, 220), (120, 232, 255)),
    "storm": ((200, 232, 255), (104, 168, 228), (255, 236, 120)),
    "sun": ((255, 228, 150), (236, 150, 52), (255, 250, 210)),
    "frost": ((222, 248, 255), (120, 200, 236), (255, 255, 255)),
    "hex": ((236, 160, 236), (150, 60, 170), (120, 255, 170)),
    "soul": ((180, 255, 228), (60, 180, 160), (230, 255, 250)),
    "blight": ((200, 236, 120), (110, 150, 50), (226, 120, 200)),
    "geomancy": ((236, 200, 150), (160, 112, 70), (140, 220, 120)),
    "warding": ((220, 232, 255), (130, 156, 210), (255, 224, 140)),
    "spatial": ((170, 220, 255), (80, 110, 220), (230, 170, 255)),
    "conjuration": ((210, 236, 255), (110, 150, 200), (130, 240, 255)),
    "utility": ((190, 246, 236), (80, 170, 170), (255, 236, 160)),
    "steel": ((230, 232, 240), (150, 156, 176), (255, 210, 120)),
    "blood": ((255, 170, 160), (200, 60, 60), (255, 230, 200)),
    "beast": ((250, 214, 160), (190, 120, 60), (255, 250, 230)),
    "mist": ((226, 240, 246), (150, 178, 196), (180, 255, 220)),
    "shadow": ((200, 180, 240), (100, 80, 160), (240, 120, 200)),
    "ember": ((255, 200, 130), (220, 100, 40), (255, 240, 160)),
    "wind": ((210, 255, 236), (90, 190, 160), (255, 255, 255)),
    "gold": ((255, 236, 160), (210, 160, 60), (255, 255, 230)),
}


# ---------------------------------------------------------------- glyphs
# Each glyph draws onto two 1-bit masks: m (main) and a (accent). Canvas is 16x16, y down.

def _d(img):
    return ImageDraw.Draw(img)


def g_bolt(m, a, v):
    _d(m).polygon([(10, 1), (4, 8), (8, 8), (5, 15), (12, 6), (8, 6), (11, 1)], fill=1)


def g_flame(m, a, v):
    d = _d(m)
    d.polygon([(8, 1), (12, 6), (13, 10), (11, 14), (5, 14), (3, 10), (4, 6), (6, 8)], fill=1)
    _d(a).polygon([(8, 7), (10, 10), (9, 13), (7, 13), (6, 10)], fill=1)


def g_snowflake(m, a, v):
    d = _d(m)
    for ang in range(0, 180, 60):
        r = math.radians(ang)
        dx, dy = math.cos(r) * 6.5, math.sin(r) * 6.5
        d.line([(8 - dx, 8 - dy), (8 + dx, 8 + dy)], fill=1)
        for s in (-1, 1):
            px, py = 8 + s * dx * 0.6, 8 + s * dy * 0.6
            nx, ny = -dy * 0.3, dx * 0.3
            d.line([(px, py), (px + s * dx * 0.3 + nx, py + s * dy * 0.3 + ny)], fill=1)
            d.line([(px, py), (px + s * dx * 0.3 - nx, py + s * dy * 0.3 - ny)], fill=1)
    _d(a).point([(8, 8)], fill=1)


def g_shard(m, a, v):
    _d(m).polygon([(8, 1), (12, 6), (10, 15), (6, 15), (4, 6)], fill=1)
    _d(a).line([(8, 3), (8, 13)], fill=1)


def g_shards(m, a, v):
    d = _d(m)
    d.polygon([(7, 1), (10, 5), (9, 14), (6, 14), (4, 5)], fill=1)
    d.polygon([(12, 6), (14, 9), (13, 15), (11, 15), (11, 9)], fill=1)
    d.polygon([(2, 8), (4, 10), (3, 15), (1, 15), (1, 10)], fill=1)


def g_spire(m, a, v):
    d = _d(m)
    d.polygon([(8, 0), (11, 15), (5, 15)], fill=1)
    d.polygon([(3, 7), (5, 15), (1, 15)], fill=1)
    d.polygon([(13, 5), (15, 15), (11, 15)], fill=1)


def g_eye(m, a, v):
    d = _d(m)
    d.polygon([(1, 8), (4, 5), (8, 4), (12, 5), (15, 8), (12, 11), (8, 12), (4, 11)], fill=1)
    d.ellipse((5, 5, 10, 10), fill=0)
    _d(a).ellipse((6, 6, 9, 9), fill=1)


def g_eyes(m, a, v):
    d = _d(m)
    for cy in (4, 11):
        d.polygon([(2, cy), (5, cy - 3), (11, cy - 3), (14, cy), (11, cy + 3), (5, cy + 3)], fill=1)
        d.rectangle((6, cy - 1, 9, cy + 1), fill=0)
        _d(a).rectangle((7, cy - 1, 8, cy + 1), fill=1)


def g_chain(m, a, v):
    d = _d(m)
    for i, (x, y) in enumerate(((1, 9), (5, 5), (9, 1))):
        d.rectangle((x, y, x + 5, y + 5), outline=1)
        d.rectangle((x + 1, y + 1, x + 4, y + 4), outline=1)
        d.rectangle((x + 2, y + 2, x + 3, y + 3), fill=0)
    _d(a).line([(11, 10), (14, 13)], fill=1)


def g_shield(m, a, v):
    d = _d(m)
    d.polygon([(2, 2), (8, 1), (14, 2), (14, 8), (8, 15), (2, 8)], fill=1)
    _d(a).polygon([(8, 4), (11, 5), (11, 8), (8, 12), (5, 8), (5, 5)], fill=1)


def g_dome(m, a, v):
    d = _d(m)
    d.pieslice((1, 3, 15, 25), 180, 360, fill=1)
    d.pieslice((4, 6, 12, 22), 180, 360, fill=0)
    d.rectangle((0, 13, 15, 14), fill=1)
    _d(a).rectangle((7, 9, 8, 12), fill=1)


def g_fist(m, a, v):
    d = _d(m)
    d.rectangle((3, 3, 12, 11), fill=1)
    d.rectangle((2, 6, 3, 10), fill=1)
    d.rectangle((5, 11, 11, 14), fill=1)
    for x in (5, 7, 9, 11):
        d.point([(x, 4)], fill=0)
    _d(a).line([(13, 5), (15, 3)], fill=1)
    _d(a).line([(13, 9), (15, 11)], fill=1)


def g_palm(m, a, v):
    d = _d(m)
    d.rectangle((4, 7, 11, 14), fill=1)
    for x, top in ((4, 2), (6, 1), (8, 1), (10, 2)):
        d.rectangle((x, top, x + 1, 7), fill=1)
    d.line([(12, 8), (14, 6)], fill=1, width=2)
    _d(a).ellipse((6, 9, 9, 12), fill=1)


def g_blade(m, a, v):
    d = _d(m)
    d.line([(4, 12), (13, 3)], fill=1, width=3)
    d.line([(2, 10), (6, 14)], fill=1, width=1)
    d.line([(1, 15), (4, 12)], fill=1, width=2)
    _d(a).line([(6, 10), (12, 4)], fill=1)


def g_blades(m, a, v):
    d = _d(m)
    for ox in (-4, 0, 4):
        d.line([(5 + ox, 14), (9 + ox, 2)], fill=1, width=2)
        _d(a).point([(9 + ox, 2)], fill=1)


def g_blade_rain(m, a, v):
    d = _d(m)
    for x, y in ((3, 1), (8, 4), (13, 0), (5, 8), (11, 9)):
        d.line([(x, y), (x, y + 5)], fill=1)
        d.line([(x - 1, y + 1), (x + 1, y + 1)], fill=1)
    _d(a).line([(0, 15), (15, 15)], fill=1)


def g_arrow(m, a, v):
    d = _d(m)
    d.line([(2, 13), (12, 3)], fill=1, width=2)
    d.polygon([(14, 1), (14, 7), (8, 1)], fill=1)
    _d(a).line([(1, 11), (4, 14)], fill=1)
    _d(a).line([(3, 10), (6, 13)], fill=1)


def g_bow(m, a, v):
    d = _d(m)
    d.arc((1, 1, 15, 21), 200, 340, fill=1, width=2)
    d.line([(2, 7), (8, 13), (14, 7)], fill=1)
    _d(a).line([(8, 2), (8, 14)], fill=1)


def g_star(m, a, v):
    pts = []
    for i in range(10):
        r = 7 if i % 2 == 0 else 3
        t = math.radians(-90 + i * 36)
        pts.append((8 + r * math.cos(t), 8 + r * math.sin(t)))
    _d(m).polygon(pts, fill=1)
    _d(a).point([(8, 8), (7, 8), (8, 7)], fill=1)


def g_burst(m, a, v):
    d = _d(m)
    for i in range(8):
        t = math.radians(i * 45 + 22)
        d.line([(8 + 3 * math.cos(t), 8 + 3 * math.sin(t)), (8 + 7.5 * math.cos(t), 8 + 7.5 * math.sin(t))], fill=1, width=2 if i % 2 else 1)
    _d(a).ellipse((5, 5, 10, 10), fill=1)


def g_orb(m, a, v):
    _d(m).ellipse((2, 2, 13, 13), fill=1)
    _d(a).ellipse((4, 4, 7, 7), fill=1)


def g_ring(m, a, v):
    d = _d(m)
    d.ellipse((1, 1, 14, 14), fill=1)
    d.ellipse((4, 4, 11, 11), fill=0)
    _d(a).ellipse((6, 6, 9, 9), fill=1)


def g_circle(m, a, v):
    d = _d(m)
    d.ellipse((0, 0, 15, 15), outline=1)
    d.ellipse((3, 3, 12, 12), outline=1)
    pts = [(8 + 6 * math.cos(math.radians(-90 + i * 72 * 2)), 8 + 6 * math.sin(math.radians(-90 + i * 72 * 2))) for i in range(6)]
    _d(a).line(pts, fill=1)


def g_spiral(m, a, v):
    d = _d(m)
    pts = [(8 + (0.5 + t * 0.55) * math.cos(t), 8 + (0.5 + t * 0.55) * math.sin(t)) for t in [i * 0.2 for i in range(60)]]
    d.line(pts, fill=1, width=2)
    _d(a).point([(8, 8)], fill=1)


def g_drill(m, a, v):
    d = _d(m)
    d.polygon([(2, 3), (15, 8), (2, 13)], fill=1)
    for x in (4, 7, 10):
        d.line([(x, 4), (x + 1, 12)], fill=0)
    _d(a).line([(0, 6), (0, 10)], fill=1)


def g_wave(m, a, v):
    d = _d(m)
    for y in (4, 9):
        pts = [(x, y + 2 * math.sin(x * 0.8)) for x in range(0, 16)]
        d.line(pts, fill=1, width=2)
    _d(a).line([(x, 14 + math.sin(x * 0.8)) for x in range(0, 16)], fill=1)


def g_wind(m, a, v):
    d = _d(m)
    d.line([(1, 4), (10, 4)], fill=1, width=2)
    d.arc((8, 1, 14, 7), 270, 90, fill=1, width=2)
    d.line([(1, 9), (12, 9)], fill=1, width=2)
    d.line([(3, 13), (9, 13)], fill=1, width=1)
    _d(a).arc((10, 9, 15, 15), 270, 100, fill=1)


def g_leaf(m, a, v):
    d = _d(m)
    d.polygon([(2, 14), (3, 7), (7, 3), (14, 2), (13, 8), (9, 12)], fill=1)
    _d(a).line([(2, 14), (11, 5)], fill=1)


def g_feather(m, a, v):
    d = _d(m)
    d.polygon([(13, 1), (14, 5), (10, 11), (5, 13), (6, 8), (10, 3)], fill=1)
    _d(a).line([(1, 15), (12, 3)], fill=1)


def g_wing(m, a, v):
    """A dragon's wing, spread: arm, three fingers, scalloped skin between them."""
    _d(m).polygon([(1, 14), (2, 7), (6, 1), (15, 3), (12, 6), (14, 10), (10, 9), (9, 14), (6, 10)], fill=1)
    d = _d(a)
    for tip in ((14, 3), (13, 9), (9, 13)):
        d.line([(6, 2), tip], fill=1)


def g_root(m, a, v):
    d = _d(m)
    d.line([(8, 0), (8, 8)], fill=1, width=2)
    d.line([(8, 8), (3, 15)], fill=1, width=2)
    d.line([(8, 8), (13, 15)], fill=1, width=2)
    d.line([(8, 10), (8, 15)], fill=1)
    _d(a).point([(4, 5), (12, 4), (5, 2)], fill=1)


def g_thorns(m, a, v):
    d = _d(m)
    d.arc((1, 1, 15, 15), 0, 360, fill=1, width=2)
    for i in range(6):
        t = math.radians(i * 60)
        d.line([(8 + 7 * math.cos(t), 8 + 7 * math.sin(t)), (8 + 4 * math.cos(t + 0.4), 8 + 4 * math.sin(t + 0.4))], fill=1)
    _d(a).ellipse((6, 6, 9, 9), fill=1)


def g_wall(m, a, v):
    d = _d(m)
    for y, off in ((3, 0), (7, 2), (11, 0)):
        for x in range(off - 4, 16, 5):
            d.rectangle((x, y, x + 3, y + 2), fill=1)
    _d(a).line([(0, 15), (15, 15)], fill=1)


def g_skull(m, a, v):
    d = _d(m)
    d.ellipse((2, 1, 13, 11), fill=1)
    d.rectangle((5, 10, 10, 14), fill=1)
    d.rectangle((4, 5, 6, 7), fill=0)
    d.rectangle((9, 5, 11, 7), fill=0)
    d.point([(6, 13), (8, 13)], fill=0)
    _d(a).point([(5, 6), (10, 6)], fill=1)


def g_bell(m, a, v):
    d = _d(m)
    d.polygon([(8, 1), (11, 3), (12, 10), (14, 12), (2, 12), (4, 10), (5, 3)], fill=1)
    _d(a).ellipse((6, 12, 9, 15), fill=1)


def g_hourglass(m, a, v):
    d = _d(m)
    d.rectangle((3, 1, 12, 2), fill=1)
    d.rectangle((3, 13, 12, 14), fill=1)
    d.polygon([(4, 3), (11, 3), (8, 8), (11, 12), (4, 12), (7, 8)], outline=1)
    _d(a).polygon([(6, 10), (9, 10), (10, 12), (5, 12)], fill=1)


def g_gate(m, a, v):
    d = _d(m)
    d.rectangle((2, 4, 4, 15), fill=1)
    d.rectangle((11, 4, 13, 15), fill=1)
    d.rectangle((0, 2, 15, 4), fill=1)
    _d(a).ellipse((5, 6, 10, 14), fill=1)


def g_portal(m, a, v):
    d = _d(m)
    d.ellipse((3, 0, 12, 15), outline=1)
    d.ellipse((4, 1, 11, 14), outline=1)
    _d(a).ellipse((6, 4, 9, 11), fill=1)


def g_mirror(m, a, v):
    d = _d(m)
    d.ellipse((3, 0, 12, 11), outline=1)
    d.ellipse((4, 1, 11, 10), outline=1)
    d.rectangle((7, 11, 8, 15), fill=1)
    d.rectangle((5, 14, 10, 15), fill=1)
    _d(a).line([(6, 7), (9, 3)], fill=1)


def g_rock(m, a, v):
    d = _d(m)
    d.polygon([(3, 5), (7, 2), (12, 3), (14, 8), (11, 13), (5, 13), (2, 9)], fill=1)
    _d(a).line([(6, 5), (8, 8), (11, 7)], fill=1)


def g_fist_rock(m, a, v):
    g_rock(m, a, v)
    _d(a).line([(0, 15), (4, 11)], fill=1)
    _d(a).line([(15, 15), (11, 11)], fill=1)


def g_crown(m, a, v):
    d = _d(m)
    d.polygon([(1, 13), (1, 4), (5, 8), (8, 2), (11, 8), (15, 4), (15, 13)], fill=1)
    _d(a).point([(8, 10), (4, 11), (12, 11)], fill=1)


def g_anvil(m, a, v):
    d = _d(m)
    d.polygon([(1, 4), (14, 4), (14, 7), (11, 8), (11, 10), (5, 10), (5, 8), (3, 7)], fill=1)
    d.rectangle((3, 12, 13, 14), fill=1)
    d.rectangle((6, 10, 10, 12), fill=1)
    _d(a).point([(12, 1), (9, 2), (14, 2)], fill=1)


def g_lantern(m, a, v):
    d = _d(m)
    d.rectangle((6, 0, 9, 2), outline=1)
    d.rectangle((4, 3, 11, 13), outline=1)
    d.rectangle((3, 3, 12, 4), fill=1)
    d.rectangle((3, 13, 12, 14), fill=1)
    _d(a).ellipse((6, 6, 9, 11), fill=1)


def g_beam(m, a, v):
    d = _d(m)
    d.line([(1, 14), (14, 1)], fill=1, width=4)
    _d(a).line([(1, 14), (14, 1)], fill=1, width=1)
    _d(m).ellipse((0, 11, 4, 15), fill=1)


def g_cloud(m, a, v):
    d = _d(m)
    d.ellipse((1, 4, 8, 11), fill=1)
    d.ellipse((5, 1, 13, 10), fill=1)
    d.rectangle((2, 8, 14, 11), fill=1)
    d.ellipse((10, 5, 15, 11), fill=1)
    _d(a).line([(5, 13), (4, 15)], fill=1)
    _d(a).line([(9, 13), (8, 15)], fill=1)
    _d(a).line([(13, 13), (12, 15)], fill=1)


def g_boot(m, a, v):
    d = _d(m)
    d.polygon([(4, 1), (9, 1), (9, 8), (13, 10), (14, 12), (14, 13), (3, 13), (4, 8)], fill=1)
    d.rectangle((3, 14, 14, 14), fill=1)
    _d(a).line([(4, 3), (9, 3)], fill=1)
    _d(a).line([(0, 7), (2, 7)], fill=1)
    _d(a).line([(0, 11), (1, 11)], fill=1)


def g_steps(m, a, v):
    d = _d(m)
    for i, (x, y) in enumerate(((1, 12), (6, 8), (11, 4))):
        d.rectangle((x, y, x + 3, y + 2), fill=1)
    _d(a).polygon([(12, 0), (15, 0), (15, 3)], fill=1)


def g_swap(m, a, v):
    d = _d(m)
    d.line([(2, 5), (13, 5)], fill=1, width=2)
    d.polygon([(10, 1), (14, 5), (10, 9)], fill=1)
    _d(a).line([(2, 11), (13, 11)], fill=1, width=2)
    _d(a).polygon([(5, 7), (1, 11), (5, 15)], fill=1)


def g_push(m, a, v):
    d = _d(m)
    d.line([(1, 8), (9, 8)], fill=1, width=3)
    d.polygon([(8, 3), (13, 8), (8, 13)], fill=1)
    _d(a).arc((9, 0, 19, 16), 130, 230, fill=1)
    _d(a).arc((12, 2, 20, 14), 130, 230, fill=1)


def g_pull(m, a, v):
    d = _d(m)
    d.line([(6, 8), (14, 8)], fill=1, width=3)
    d.polygon([(7, 3), (2, 8), (7, 13)], fill=1)
    _d(a).arc((-4, 0, 6, 16), 310, 50, fill=1)
    _d(a).arc((-5, 2, 3, 14), 310, 50, fill=1)


def g_lattice(m, a, v):
    d = _d(m)
    for i in range(0, 16, 5):
        d.line([(i, 0), (i, 15)], fill=1)
        d.line([(0, i), (15, i)], fill=1)
    _d(a).point([(5, 5), (10, 10), (10, 5), (5, 10)], fill=1)


def g_hexseal(m, a, v):
    pts = [(8 + 7 * math.cos(math.radians(30 + 60 * i)), 8 + 7 * math.sin(math.radians(30 + 60 * i))) for i in range(6)]
    d = _d(m)
    d.polygon(pts, outline=1)
    d.line(pts[::2] + [pts[0]], fill=1)
    _d(a).line(pts[1::2] + [pts[1]], fill=1)


def g_moon(m, a, v):
    d = _d(m)
    d.ellipse((1, 1, 14, 14), fill=1)
    d.ellipse((5, 0, 16, 12), fill=0)
    _d(a).ellipse((7, 2, 14, 9), outline=1)


def g_sun(m, a, v):
    d = _d(m)
    d.ellipse((4, 4, 11, 11), fill=1)
    for i in range(8):
        t = math.radians(i * 45)
        d.line([(8 + 5.5 * math.cos(t), 8 + 5.5 * math.sin(t)), (8 + 7.5 * math.cos(t), 8 + 7.5 * math.sin(t))], fill=1)
    _d(a).ellipse((6, 6, 9, 9), fill=1)


def g_fang(m, a, v):
    d = _d(m)
    for x in (2, 7, 12):
        d.polygon([(x, 1), (x + 3, 1), (x + 1, 14)], fill=1)
    _d(a).point([(3, 13), (8, 13)], fill=1)


def g_hand_ghost(m, a, v):
    g_palm(m, a, v)
    _d(a).line([(0, 14), (3, 11)], fill=1)
    _d(a).line([(0, 10), (2, 9)], fill=1)


def g_staff(m, a, v):
    d = _d(m)
    d.line([(2, 14), (13, 3)], fill=1, width=2)
    d.ellipse((10, 0, 15, 5), outline=1)
    _d(a).point([(12, 2), (13, 2)], fill=1)


def g_spear(m, a, v):
    d = _d(m)
    d.line([(1, 15), (11, 5)], fill=1, width=1)
    d.polygon([(15, 1), (13, 7), (9, 7), (9, 3)], fill=1)
    _d(a).line([(9, 9), (7, 7)], fill=1)


def g_cross(m, a, v):
    d = _d(m)
    d.rectangle((6, 1, 9, 14), fill=1)
    d.rectangle((1, 6, 14, 9), fill=1)
    _d(a).rectangle((7, 7, 8, 8), fill=1)


def g_drop(m, a, v):
    d = _d(m)
    d.polygon([(8, 1), (12, 8), (11, 12), (8, 14), (5, 12), (4, 8)], fill=1)
    _d(a).line([(6, 8), (6, 11)], fill=1)


def g_spore(m, a, v):
    d = _d(m)
    d.ellipse((4, 4, 11, 11), fill=1)
    for x, y in ((1, 2), (13, 1), (14, 12), (1, 13), (8, 0), (0, 8), (15, 7), (8, 15)):
        d.point([(x, y)], fill=1)
    _d(a).point([(6, 6), (9, 8), (7, 9)], fill=1)


def g_tether(m, a, v):
    d = _d(m)
    d.ellipse((0, 0, 5, 5), fill=1)
    d.ellipse((10, 10, 15, 15), fill=1)
    d.line([(4, 4), (11, 11)], fill=1)
    _d(a).point([(6, 7), (8, 8), (9, 9)], fill=1)


def g_scale(m, a, v):
    d = _d(m)
    d.rectangle((7, 1, 8, 13), fill=1)
    d.line([(1, 4), (14, 4)], fill=1)
    d.pieslice((0, 3, 5, 10), 0, 180, fill=1)
    d.pieslice((10, 3, 15, 10), 0, 180, fill=1)
    d.rectangle((4, 13, 11, 14), fill=1)
    _d(a).point([(7, 1), (8, 1)], fill=1)


def g_book(m, a, v):
    d = _d(m)
    d.polygon([(1, 3), (7, 4), (7, 14), (1, 13)], fill=1)
    d.polygon([(8, 4), (14, 3), (14, 13), (8, 14)], fill=1)
    _d(a).line([(3, 7), (6, 7)], fill=1)
    _d(a).line([(9, 7), (12, 7)], fill=1)


def g_veil(m, a, v):
    d = _d(m)
    for x in range(1, 15, 3):
        d.line([(x, 1), (x + 1, 15)], fill=1, width=2)
    _d(a).line([(0, 1), (15, 1)], fill=1)


def g_target(m, a, v):
    d = _d(m)
    d.ellipse((1, 1, 14, 14), outline=1)
    d.line([(8, 0), (8, 4)], fill=1)
    d.line([(8, 11), (8, 15)], fill=1)
    d.line([(0, 8), (4, 8)], fill=1)
    d.line([(11, 8), (15, 8)], fill=1)
    _d(a).ellipse((6, 6, 9, 9), fill=1)


def g_motes(m, a, v):
    d = _d(m)
    for x, y, r in ((3, 4, 2), (11, 3, 2), (7, 10, 3), (13, 12, 1)):
        d.ellipse((x - r, y - r, x + r, y + r), fill=1)
    _d(a).point([(3, 4), (11, 3), (7, 10)], fill=1)


def g_bolt_stream(m, a, v):
    d = _d(m)
    for i, x in enumerate((2, 6, 10)):
        d.ellipse((x, 9 - i * 3, x + 3, 12 - i * 3), fill=1)
    d.polygon([(12, 0), (15, 0), (15, 3)], fill=1)
    _d(a).line([(0, 15), (14, 1)], fill=1)


def g_cleave(m, a, v):
    d = _d(m)
    d.arc((1, 1, 15, 15), 200, 340, fill=1, width=3)
    d.line([(8, 6), (8, 15)], fill=1, width=2)
    _d(a).point([(8, 4)], fill=1)


def g_gravity(m, a, v):
    d = _d(m)
    d.rectangle((3, 9, 12, 14), fill=1)
    d.polygon([(8, 0), (12, 4), (4, 4)], fill=1)
    d.rectangle((7, 4, 8, 7), fill=1)
    _d(a).line([(1, 15), (14, 15)], fill=1)


def g_feet_cloud(m, a, v):
    g_cloud(m, a, v)
    _d(a).rectangle((6, 0, 9, 2), fill=1)


def g_star_fall(m, a, v):
    d = _d(m)
    d.line([(1, 1), (9, 9)], fill=1, width=2)
    pts = []
    for i in range(10):
        r = 4.5 if i % 2 == 0 else 2
        t = math.radians(-90 + i * 36)
        pts.append((11 + r * math.cos(t), 11 + r * math.sin(t)))
    d.polygon(pts, fill=1)
    _d(a).point([(11, 11)], fill=1)


def g_nova(m, a, v):
    g_star(m, a, v)
    _d(a).ellipse((0, 0, 15, 15), outline=1)


def g_curse(m, a, v):
    d = _d(m)
    d.line([(2, 2), (13, 13)], fill=1, width=2)
    d.line([(13, 2), (2, 13)], fill=1, width=2)
    d.ellipse((1, 1, 14, 14), outline=1)
    _d(a).ellipse((6, 6, 9, 9), fill=1)


def g_brand(m, a, v):
    d = _d(m)
    d.polygon([(8, 1), (14, 8), (8, 15), (2, 8)], outline=1)
    d.polygon([(8, 4), (11, 8), (8, 12), (5, 8)], fill=1)
    _d(a).line([(8, 0), (8, 3)], fill=1)


def g_reap(m, a, v):
    d = _d(m)
    d.line([(3, 15), (9, 3)], fill=1, width=2)
    d.arc((4, 0, 18, 12), 180, 280, fill=1, width=2)
    _d(a).point([(5, 2), (4, 3)], fill=1)


def g_ward_bell(m, a, v):
    g_bell(m, a, v)
    _d(a).arc((0, 0, 15, 15), 200, 340, fill=1)


def g_pact(m, a, v):
    d = _d(m)
    d.rectangle((2, 2, 13, 13), outline=1)
    d.line([(4, 5), (11, 5)], fill=1)
    d.line([(4, 8), (11, 8)], fill=1)
    _d(a).ellipse((8, 9, 13, 14), fill=1)


def g_still_water(m, a, v):
    d = _d(m)
    d.line([(1, 10), (14, 10)], fill=1)
    d.ellipse((3, 8, 12, 12), outline=1)
    d.line([(8, 1), (8, 6)], fill=1)
    _d(a).ellipse((0, 6, 15, 14), outline=1)


def g_trident_staff(m, a, v):
    d = _d(m)
    for x in (3, 6, 9, 12):
        d.line([(x, 15), (x + 2, 1)], fill=1)
    _d(a).line([(2, 8), (15, 8)], fill=1)


def g_howl(m, a, v):
    d = _d(m)
    d.polygon([(3, 15), (3, 6), (6, 1), (8, 5), (11, 4), (12, 9), (9, 15)], fill=1)
    _d(a).arc((9, 1, 17, 11), 300, 60, fill=1)
    _d(a).arc((11, -1, 19, 13), 300, 60, fill=1)


def g_hammer(m, a, v):
    d = _d(m)
    d.rectangle((2, 2, 13, 7), fill=1)
    d.rectangle((7, 7, 8, 15), fill=1)
    _d(a).line([(3, 3), (12, 3)], fill=1)


def g_flurry(m, a, v):
    d = _d(m)
    for i in range(4):
        d.line([(1 + i * 3, 14), (6 + i * 3, 1)], fill=1)
    _d(a).point([(6, 1), (9, 1), (12, 1), (15, 1)], fill=1)


def g_feint(m, a, v):
    d = _d(m)
    d.line([(3, 13), (12, 4)], fill=1, width=2)
    _d(a).line([(5, 15), (14, 6)], fill=1)
    _d(a).line([(1, 11), (10, 2)], fill=1)


def g_bastion(m, a, v):
    g_shield(m, a, v)
    _d(m).rectangle((0, 13, 15, 15), fill=1)


def g_x(m, a, v):
    d = _d(m)
    d.line([(1, 1), (14, 14)], fill=1, width=3)
    d.line([(14, 1), (1, 14)], fill=1, width=3)


GLYPHS = {k[2:]: v for k, v in globals().items() if k.startswith("g_")}

# skill -> (glyph, palette, variant); variant 'm' mirrors, 'f' flips, 'r' rotates 90
ICONS = {
    # warding
    "adaptive_ward": ("shield", "warding", ""), "aegis_of_panels": ("hexseal", "warding", ""),
    "counterseal": ("brand", "warding", ""), "earthen_keep": ("wall", "geomancy", ""),
    "great_lattice": ("lattice", "warding", ""), "heavy_ground": ("gravity", "warding", ""),
    "hushed_gate": ("gate", "warding", ""), "mana_skin": ("palm", "warding", ""),
    "mirror_ward": ("mirror", "warding", ""), "polygon_seal": ("hexseal", "spatial", "r"),
    "repulse": ("push", "warding", ""), "siphon_ring": ("ring", "warding", ""),
    "turnabout_ring": ("swap", "warding", "r"), "unweave": ("x", "warding", ""),
    "veil_wall": ("veil", "warding", ""), "warding_bell": ("ward_bell", "warding", ""),
    # arcane
    "arcane_detonation": ("burst", "arcane", ""), "bolt_stream": ("bolt_stream", "arcane", ""),
    "condensed_mana": ("orb", "arcane", ""), "condensed_ruin": ("nova", "arcane", ""),
    "mana_bolt": ("bolt_stream", "arcane", "m"), "mana_cleave": ("cleave", "arcane", ""),
    "piercing_ray": ("beam", "arcane", ""), "prism_lance": ("shard", "arcane", "r"),
    "seeker_motes": ("motes", "arcane", ""), "starfall_lattice": ("star_fall", "arcane", ""),
    "watchers_gate": ("eye", "arcane", ""), "zero_point": ("circle", "arcane", ""),
    # conjuration
    "armory_bow": ("bow", "conjuration", ""), "blade_rain": ("blade_rain", "conjuration", ""),
    "blink_blades": ("blades", "conjuration", ""), "domain_of_blades": ("circle", "conjuration", ""),
    "drowned_blade": ("blade", "conjuration", "f"), "hanging_armory": ("blade_rain", "conjuration", "f"),
    "mana_forging": ("anvil", "conjuration", ""), "reinforce": ("shield", "conjuration", ""),
    "spectral_blade": ("blade", "conjuration", ""), "thousand_blade_gate": ("gate", "conjuration", ""),
    # spatial
    "arrow_step": ("arrow", "spatial", ""), "astral_walk": ("star", "spatial", ""),
    "blink": ("portal", "spatial", ""), "circle_gates": ("ring", "spatial", ""),
    "collapse_star": ("nova", "spatial", ""), "displace": ("swap", "spatial", ""),
    "evasive_blink": ("portal", "spatial", "m"), "exchange": ("swap", "spatial", "f"),
    "pathweaver": ("steps", "spatial", "m"), "pull": ("pull", "spatial", ""),
    "push": ("push", "spatial", ""), "recall_anchor": ("tether", "spatial", ""),
    "skywalk": ("steps", "spatial", ""), "skyward_step": ("boot", "spatial", ""),
    "swap_circle": ("swap", "spatial", "r"),
    # utility
    "borrowed_hours": ("hourglass", "utility", ""), "far_sight": ("target", "utility", ""),
    "mana_exchange": ("scale", "utility", ""), "mana_sense": ("eye", "utility", ""),
    "mana_veil": ("veil", "utility", ""),
    # storm
    "arc_lash": ("bolt", "storm", ""), "ball_lightning": ("orb", "storm", ""),
    "conjure_tempest": ("cloud", "storm", ""), "static_snare": ("chain", "storm", ""),
    "stormcall": ("cloud", "storm", "f"), "thunderstep": ("boot", "storm", ""),
    # sun
    "dawnbreak": ("sun", "sun", ""), "ember_lance": ("spear", "sun", ""),
    "flashpoint": ("burst", "sun", ""), "heatwave": ("wave", "sun", ""),
    "pyre_arrow": ("arrow", "sun", ""), "searing_beam": ("beam", "sun", ""),
    "skyfall": ("star_fall", "sun", ""), "starheart_nova": ("nova", "sun", ""),
    # frost
    "frostwalk": ("snowflake", "frost", ""), "glacial_spire": ("spire", "frost", ""),
    "hailguard": ("shield", "frost", ""), "rime_shards": ("shards", "frost", ""),
    "whiteout": ("cloud", "frost", ""), "winters_verdict": ("crown", "frost", ""),
    # hex
    "ashen_gaze": ("eye", "hex", ""), "binding_gaze": ("eyes", "hex", ""),
    "binding_pact": ("pact", "hex", ""), "curse_brand": ("brand", "hex", ""),
    "eclipse": ("moon", "hex", ""), "fate_bender": ("spiral", "hex", ""),
    "foresight": ("eye", "hex", "f"), "grave_fall": ("skull", "hex", ""),
    "hex_chains": ("chain", "hex", ""), "hex_shot": ("bolt_stream", "hex", ""),
    "pain_link": ("tether", "hex", ""), "reversal": ("swap", "hex", ""),
    "soul_ledger": ("book", "hex", ""), "transmute": ("hexseal", "hex", ""),
    "undoing_eyes": ("eyes", "hex", "m"),
    # soul
    "requiem_bell": ("bell", "soul", ""), "soul_siphon": ("drop", "soul", ""),
    "spirit_hand": ("hand_ghost", "soul", ""), "spirit_tide": ("wave", "soul", ""),
    "wisp_lanterns": ("lantern", "soul", ""),
    # blight
    "bloomfield": ("leaf", "blight", ""), "miasma": ("cloud", "blight", ""),
    "rootwall": ("root", "blight", ""), "spore_burst": ("spore", "blight", ""),
    "thornbind": ("thorns", "blight", ""),
    # geomancy
    "gravity_toss": ("gravity", "geomancy", ""), "spiral_drill": ("drill", "geomancy", ""),
    "stone_bullet": ("rock", "geomancy", ""), "stone_cannon": ("burst", "geomancy", ""),
    "stone_crown": ("crown", "geomancy", ""), "terrakinesis": ("spire", "geomancy", ""),
    "titans_fist": ("fist_rock", "geomancy", ""),
    # jobs, sect, basic, milestone
    "aegis_bastion": ("bastion", "steel", ""), "apex_rally": ("howl", "beast", "m"),
    "colossus_breaker": ("hammer", "steel", ""), "cursed_edge": ("blade", "hex", ""),
    "cyclonic_step": ("spiral", "wind", ""), "dash": ("arrow", "wind", ""),
    "earthshatter_palm": ("palm", "geomancy", ""), "flashing_feint": ("feint", "steel", ""),
    "hex_reap": ("reap", "hex", ""), "iron_knuckle": ("fist", "steel", ""),
    "ley_convergence": ("circle", "arcane", "r"), "ossuary_tether": ("skull", "soul", ""),
    "pack_howl": ("howl", "beast", ""), "phantom_flurry": ("flurry", "shadow", ""),
    "radiant_anvil": ("anvil", "gold", ""), "ricochet_bolt": ("bolt_stream", "steel", ""),
    "riposte_stance": ("blades", "steel", ""), "shadow_step": ("steps", "shadow", ""),
    "shield_reckoning": ("shield", "steel", ""), "solar_cataclysm": ("sun", "ember", ""),
    "soul_shackle": ("chain", "soul", ""), "tempest_call": ("bolt", "wind", ""),
    "vault_volley": ("arrow", "steel", "m"), "bloodlust": ("drop", "blood", ""),
    "focus": ("target", "steel", ""), "second_wind": ("cross", "wind", ""),
    "cloud_step": ("feet_cloud", "mist", ""), "falling_leaf": ("feather", "mist", ""),
    "iron_palm": ("palm", "steel", ""), "mist_mirror": ("mirror", "mist", ""),
    "ninefold_staff": ("trident_staff", "mist", ""), "rooted_stance": ("root", "mist", ""),
    "still_water_breath": ("still_water", "mist", ""),
    # gods (§36q)
    "tidecall": ("wave", "storm", ""), "stormfall": ("nova", "storm", ""), "warcry": ("howl", "ember", "m"), "gravecall": ("reap", "soul", ""),
    "rouse": ("crown", "shadow", ""), "muster": ("hand_ghost", "shadow", ""), "wings_of_the_fallen": ("wing", "shadow", ""),
    # the other Monarchs (§24c)
    "high_noon": ("sun", "gold", "r"), "sunlance": ("spear", "ember", ""), "still_edge": ("blade_rain", "steel", "r"), "ten_paces": ("cleave", "steel", ""),
    "evensong": ("bell", "gold", ""), "kindly_light": ("lantern", "gold", ""), "red_tithe": ("tether", "blood", ""), "blood_price": ("pact", "blood", ""),
}


# Drawn by hand before this tool existed: never regenerated, even with --force.
HAND_DRAWN = {"aegis_bastion", "bloodlust", "colossus_breaker", "cursed_edge", "dash", "focus", "iron_knuckle",
              "pack_howl", "ricochet_bolt", "riposte_stance", "second_wind", "shadow_step", "solar_cataclysm",
              "soul_shackle", "tempest_call"}


def vignette(rgb):
    img = Image.new("RGBA", (16, 16))
    base = (8, 14, 30)
    for y in range(16):
        for x in range(16):
            r = math.hypot(x - 7.5, y - 7.5) / 10.6
            t = max(0.0, 1 - r) ** 1.4 * 0.22
            img.putpixel((x, y), tuple(int(base[i] + (rgb[i] - base[i]) * t) for i in range(3)) + (255,))
    return img


def variant(mask, v):
    if "m" in v:
        mask = mask.transpose(Image.FLIP_LEFT_RIGHT)
    if "f" in v:
        mask = mask.transpose(Image.FLIP_TOP_BOTTOM)
    if "r" in v:
        mask = mask.transpose(Image.ROTATE_90)
    return mask


# A 3x3 school mark in the bottom-right corner, so the same glyph in two schools still reads as two skills.
MARKS = {name: [(i % 3, i // 3) for i in range(9) if (n >> i) & 1] for name, n in zip(PAL, (
    0b010111010, 0b100010001, 0b111000111, 0b101010101, 0b001010100, 0b111101111, 0b110110000, 0b000111000,
    0b010010010, 0b100100111, 0b011011000, 0b111010010, 0b101000101, 0b010101010, 0b110011001, 0b001011111,
    0b100110011, 0b011101110, 0b111001001, 0b000101111))}


def icon(glyph, pal, v="", nudge=0):
    m, a = Image.new("1", (16, 16)), Image.new("1", (16, 16))
    GLYPHS[glyph](m, a, v)
    m, a = variant(m, v), variant(a, v)
    if nudge:   # last resort for two skills that would otherwise share one drawing: shift the glyph a pixel
        dx, dy = ((1, 0), (0, 1), (-1, 0), (0, -1))[(nudge - 1) % 4]
        m, a = (ImageChops.offset(x, dx, dy) for x in (m, a))
    for x, y in MARKS[pal]:
        m.putpixel((13 + x, 13 + y), 0)
        a.putpixel((13 + x, 13 + y), 1)
    rim, core, accent = PAL[pal]
    img = vignette(core)
    px = m.load()
    ax = a.load()
    glow = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    for y in range(16):                                            # faint glow around the glyph
        for x in range(16):
            if px[x, y] or ax[x, y]:
                continue
            near = sum(1 for dx in (-1, 0, 1) for dy in (-1, 0, 1)
                       if 0 <= x + dx < 16 and 0 <= y + dy < 16 and (px[x + dx, y + dy] or ax[x + dx, y + dy]))
            if near:
                glow.putpixel((x, y), core + (min(90, near * 22),))
    img.alpha_composite(glow)
    for y in range(16):
        for x in range(16):
            if not px[x, y]:
                continue
            inner = all(0 <= x + dx < 16 and 0 <= y + dy < 16 and px[x + dx, y + dy]
                        for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)))
            img.putpixel((x, y), (core if inner else rim) + (255,))
    for y in range(16):
        for x in range(16):
            if ax[x, y]:
                img.putpixel((x, y), accent + (255,))
    return img


def shape(im):
    """The light/dark layout tools/textures/check_unique.py compares."""
    px = list(im.convert("RGBA").getdata())
    lum = [(r * 299 + g * 587 + b * 114) // 1000 for r, g, b, _ in px]
    mean = sum(lum) / len(lum)
    return tuple(l > mean for l in lum)


def main():
    force = "--force" in sys.argv
    ids = sorted(p.stem for p in SKILLS.glob("*.json"))
    ids = [s for s in ids if s in ICONS or not (OUT / f"{s}.png").exists()]   # drawn by another tool: theirs to keep
    missing = [s for s in ids if s not in ICONS]
    if missing:                              # said, not fatal: another tool or another hand may be drawing them
        print("no icon recipe for: " + ", ".join(missing))
        ids = [s for s in ids if s in ICONS]
    keys = {}
    for s, k in ICONS.items():
        if k in keys.values():
            raise SystemExit(f"duplicate recipe {k} for {s}")
        keys[s] = k
    OUT.mkdir(parents=True, exist_ok=True)
    made = []
    seen = set()
    for s in sorted(HAND_DRAWN):
        seen.add(shape(Image.open(OUT / f"{s}.png")))
    for s in ids:
        out = OUT / f"{s}.png"
        if s in HAND_DRAWN or (out.exists() and not force):
            continue
        g, p, v = ICONS[s]
        nudge = 0
        im = icon(g, p, v)
        while shape(im) in seen:   # check_unique.py: no two skills may share a light/dark layout
            nudge += 1
            im = icon(g, p, v, nudge)
        seen.add(shape(im))
        im.save(out)
        made.append(s)
    print(f"wrote {len(made)} skill icons")
    if "--preview" in sys.argv:
        dest = Path(sys.argv[sys.argv.index("--preview") + 1])
        show = made or ids
        cols = 12
        rows = (len(show) + cols - 1) // cols
        sheet = Image.new("RGBA", (cols * 72, rows * 72), (24, 28, 40, 255))
        for i, s in enumerate(show):
            im = Image.open(OUT / f"{s}.png").convert("RGBA").resize((64, 64), Image.NEAREST)
            sheet.alpha_composite(im, ((i % cols) * 72 + 4, (i // cols) * 72 + 4))
        sheet.save(dest)


if __name__ == "__main__":
    main()
