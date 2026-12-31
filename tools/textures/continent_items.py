"""The three drinks that keep a continent's hostile trait off, and the trait and ward effects (DESIGN-DOCUMENT §16k).

Icons only; the 3D models are in items_3d.py. Run from the repo root, then items_3d.py.
"""
from __future__ import annotations

import json
import math
import sys
from pathlib import Path

from PIL import Image

sys.path.insert(0, str(Path(__file__).parent))
from sea_items import ramp, canvas, put, fill, outline_dark, ROOT  # noqa: E402
from siren_items import effect  # noqa: E402


def flask(liquid, cork, band, seed):
    im = canvas()
    fill(im, lambda x, y: ((x - 7.5) / 5.2) ** 2 + ((y - 10) / 4.8) ** 2 <= 1, ramp(liquid), seed=seed)
    for y in range(3, 7):
        for x in range(6, 10):
            put(im, x, y, (196, 214, 226) if x < 8 else (150, 172, 188))
    for x in range(5, 11):
        put(im, x, 3, (226, 238, 244) if x < 8 else (170, 190, 204))
        put(im, x, 5, band if x < 9 else tuple(c * 3 // 4 for c in band))
    for x in range(6, 10):
        for y in (1, 2):
            put(im, x, y, cork if (x + y) % 3 else tuple(c * 3 // 4 for c in cork))
    for x, y in ((4, 8), (4, 9), (5, 7)):
        put(im, x, y, (246, 252, 255))
    return im


def stillmind_tonic():
    im = flask((58, 76, 200), (168, 124, 76), (200, 204, 216), 71)
    for x, y in ((6, 8), (7, 8), (8, 8), (9, 8), (5, 9), (10, 9), (5, 10), (10, 10), (6, 11), (7, 11), (8, 11), (9, 11)):
        put(im, x, y, (158, 208, 255))
    put(im, 7, 13, (120, 160, 240))
    put(im, 9, 13, (120, 160, 240))
    return outline_dark(im, (16, 18, 52))


def cloudbreath_tea():
    im = flask((122, 196, 168), (168, 124, 76), (78, 138, 90), 72)
    for x in range(4, 12):
        for y in range(7, 9 + (x % 3 == 0)):
            if im.getpixel((x, y))[3]:
                put(im, x, y, (246, 252, 255) if y == 7 else (214, 234, 240))
    for x, y in ((11, 5), (12, 4), (13, 3), (13, 2), (12, 3), (14, 1)):
        put(im, x, y, (240, 246, 250) if x != 12 else (170, 200, 214))
    return outline_dark(im, (18, 46, 42))


def emberheart_broth():
    im = flask((184, 62, 28), (168, 124, 76), (138, 42, 26), 73)
    for x in range(3, 13):
        for y in range(12, 15):
            if im.getpixel((x, y))[3]:
                put(im, x, y, (236, 224, 204) if (x + y) % 3 else (198, 178, 150))
    for x, y in ((6, 9), (9, 10), (7, 11), (10, 8), (5, 11)):
        put(im, x, y, (255, 214, 96))
        put(im, x, y - 1, (255, 150, 50))
    return outline_dark(im, (56, 14, 8))


def ring(im, cx, cy, r, c, a0=0.0, a1=math.tau):
    n = int(r * 9)
    for i in range(n + 1):
        a = a0 + (a1 - a0) * i / n
        put(im, round(cx + math.cos(a) * r), round(cy + math.sin(a) * r), c)


def drop(im, cx, cy, s, body, light):
    """A mana drop."""
    for y in range(18):
        for x in range(18):
            dy = y - cy
            w = s * (1 - (-dy / (s * 1.7)) ** 1.0) if dy < 0 else math.sqrt(max(0, s * s - dy * dy))
            if -s * 1.7 <= dy <= s and abs(x - cx) <= w:
                put(im, x, y, body if x - cx > -s * 0.4 else light)


def mana_pressure(im):
    """A drop of mana between two weights that close on it."""
    drop(im, 8.5, 10, 3.2, (74, 96, 232), (150, 184, 255))
    for i in range(4):
        for x in range(4 + i, 14 - i):
            put(im, x, 1 + i, (176, 178, 200) if i < 1 else (118, 120, 148))
            put(im, x, 16 - i, (90, 92, 118) if i < 1 else (118, 120, 148))
    for y in (7, 11):
        put(im, 3, y, (150, 184, 255)); put(im, 14, y, (150, 184, 255))


def mana_pressure_ward(im):
    """The drop at rest inside a calm ring."""
    ring(im, 8.5, 8.5, 7, (200, 228, 255))
    ring(im, 8.5, 8.5, 6, (110, 160, 240))
    drop(im, 8.5, 10, 2.6, (74, 96, 232), (190, 214, 255))


def lungs(im, c, hi):
    for y in range(1, 8):
        put(im, 8, y, (222, 226, 232)); put(im, 9, y, (170, 178, 190))
    for y in range(18):
        for x in range(18):
            for s in (-1, 1):
                dx, dy = (x - 8.5 - s * 4) / (2.9 + (y - 6) * 0.09), (y - 10.6) / 5.2
                if dx * dx + dy * dy <= 1 and abs(x - 8.5) > 1:
                    put(im, x, y, hi if s * (x - 8.5 - s * 4) < -0.6 else c)


def thin_air(im):
    """Lungs gone grey-blue, with little left to breathe."""
    lungs(im, (112, 138, 166), (156, 182, 204))
    for x, y in ((3, 3), (14, 2), (5, 5), (12, 5)):
        put(im, x, y, (226, 240, 250))


def thin_air_ward(im):
    """Lungs full of warm colour and a curl of cloud at the throat."""
    lungs(im, (222, 116, 120), (250, 168, 164))
    ring(im, 5, 3, 2, (240, 248, 255), 0, 4.8)
    ring(im, 13, 3, 2, (240, 248, 255), -1.6, 3.2)


def bitter_cold(im):
    """A six-armed flake, thick as a pixel star."""
    for k in range(6):
        a = k * math.pi / 3 + math.pi / 6
        for r in range(0, 9):
            put(im, round(8.5 + math.cos(a) * r), round(8.5 + math.sin(a) * r), (236, 250, 255) if r < 6 else (150, 214, 244))
        for s in (-1, 1):
            for r in (1, 2):
                put(im, round(8.5 + math.cos(a) * 4.6 + math.cos(a + s) * r), round(8.5 + math.sin(a) * 4.6 + math.sin(a + s) * r), (110, 190, 236))


def bitter_cold_ward(im):
    """A small flame cupped in a heart."""
    for y in range(18):
        for x in range(18):
            u, v = (x - 8.5) / 7.2, (9 - y) / 7.2
            if (u * u + v * v - 0.62) ** 3 - u * u * v ** 3 * 1.4 <= 0:
                put(im, x, y, (196, 56, 40) if u + v < 0.5 else (232, 96, 66))
    for y in range(5, 14):
        w = 2.6 - abs(y - 10.5) * 0.55
        for x in range(18):
            if abs(x - 8.5) <= w:
                put(im, x, y, (255, 238, 150) if abs(x - 8.5) < w - 1 else (255, 176, 60))


DRINKS = ("stillmind_tonic", "cloudbreath_tea", "emberheart_broth")
EFFECTS = ("mana_pressure", "mana_pressure_ward", "thin_air", "thin_air_ward", "bitter_cold", "bitter_cold_ward")


def main():
    for n in DRINKS:
        globals()[n]().save(ROOT / f"textures/item/{n}.png")
        p = ROOT / f"models/item/{n}.json"
        if not p.exists():
            p.write_text(json.dumps({"parent": "minecraft:item/generated", "textures": {"layer0": f"projectzero:item/{n}"}}, indent=2) + "\n")
    for n in EFFECTS:
        effect(globals()[n]).save(ROOT / f"textures/mob_effect/{n}.png")


if __name__ == "__main__":
    main()
