"""Proving Shade skin (DESIGN-DOCUMENT §5 Proving Gate): a faceless shadow of the challenger.

Run from the repo root:  python tools/textures/proving_shade.py
Writes textures/entity/proving_shade.png (64x64 player-skin layout, the Shade uses the player model so it
moves like you) and proving_shade_glow.png (the renderer adds it on top, brighter on the second health bar).

v2 (owner 2026-12-12 asked if the first one was final; it wasn't: every box edge glowed, so it read as a
black-and-white striped placeholder). Now: an ink-dark body with a cold sheen on the upper faces and a
faint mirror-like ripple, no face at all, the outer skin layer used for smoke that frays off the shoulders,
hands and shins, and only one light: a jagged mirror crack from the brow down to the heart with thin pale
veins running off it, plus a dim glow where the smoke frays.
"""
import math
import random
import sys
from pathlib import Path

import numpy as np
from PIL import Image

sys.path.insert(0, str(Path(__file__).resolve().parents[1] / "mobs"))
from mobmodel import Box, face_regions  # noqa: E402

OUT = Path(__file__).resolve().parents[2] / "src/main/resources/assets/projectzero/textures/entity"
# (u, v, w, h, d) of the base-layer boxes in the 64x64 player layout
BOXES = {"head": (0, 0, 8, 8, 8), "body": (16, 16, 8, 12, 4), "right_arm": (40, 16, 4, 12, 4),
         "left_arm": (32, 48, 4, 12, 4), "right_leg": (0, 16, 4, 12, 4), "left_leg": (16, 48, 4, 12, 4)}
# the outer (hat / jacket / sleeve / trouser) layer boxes, drawn slightly larger round the same parts
OUTER = {"head": (32, 0, 8, 8, 8), "body": (16, 32, 8, 12, 4), "right_arm": (40, 32, 4, 12, 4),
         "left_arm": (48, 48, 4, 12, 4), "right_leg": (0, 32, 4, 12, 4), "left_leg": (0, 48, 4, 12, 4)}


def ink(k, rng):
    """Ink-black with a cold blue-violet cast; k ~ 0..60 brightness."""
    k = max(4.0, k + rng.uniform(-2.5, 2.5))
    return int(k * 0.78), int(k * 0.84), int(k * 1.22)


def crack_cols(w, rng):
    """A jagged vertical line: x offset per row, wandering one pixel at a time."""
    x, cols = w // 2 - 1, []
    for _ in range(64):
        cols.append(x)
        x += rng.choice((-1, 0, 0, 1))
        x = max(1, min(w - 2, x))
    return cols


def main():
    rng = random.Random(7)
    img = np.zeros((64, 64, 4), np.uint8)
    glow = np.zeros((64, 64, 4), np.uint8)
    head_cols = crack_cols(8, random.Random(3))
    for name, (u, v, w, h, d) in BOXES.items():
        b = Box("x", 0, 0, 0, w, h, d, u=u, v=v)
        for face, (u0, v0, u1, v1) in face_regions(b).items():
            fw, fh = int(u1 - u0), int(v1 - v0)
            for y in range(int(v0), int(v1)):
                for x in range(int(u0), int(u1)):
                    fx = (x - u0 + 0.5) / fw
                    fy = (y - v0 + 0.5) / fh
                    # cold sheen high up fading into deep ink low down, a soft vertical ripple like a dark mirror
                    k = 34 - 22 * fy if face not in ("top", "bottom") else (40 if face == "top" else 8)
                    k += 5 * math.sin((x * 1.7 + y * 0.6)) * (1 - fy)
                    if face in ("west", "east"):
                        k -= 6
                    if rng.random() < 0.035:
                        k += 14                                                   # glints
                    img[y, x] = (*ink(k, rng), 255)
            if face == "north" and name in ("head", "body"):
                # the mirror crack: brow to chin on the head, collar to heart on the body
                rows = range(int(v0) + 1, int(v1)) if name == "head" else range(int(v0), int(v0) + 7)
                for i, y in enumerate(rows):
                    cx = int(u0) + head_cols[i + (0 if name == "head" else 7)] % fw
                    glow[y, cx] = (150, 170, 200, 255)
                    img[y, cx] = (120, 130, 150, 255)
                    if rng.random() < 0.35 and 0 < cx - int(u0) < fw - 1:         # thin veins off the crack
                        vx = cx + rng.choice((-1, 1))
                        glow[y, vx] = (60, 70, 92, 255)
                if name == "body":                                                 # the heart, where it ends
                    hx, hy = int(u0) + head_cols[13] % fw, int(v0) + 7
                    for dx, dy, c in ((0, 0, 210), (-1, 0, 90), (1, 0, 90), (0, -1, 90), (0, 1, 90)):
                        glow[hy + dy, hx + dx] = (c - 20, c - 6, min(255, c + 20), 255)
            if name.endswith("arm") and face not in ("top",):
                for y in range(int(v1) - 2, int(v1)):                              # fingertips fading to smoke
                    for x in range(int(u0), int(u1)):
                        if face == "bottom" or rng.random() < 0.6:
                            glow[y, x] = (40, 48, 66, 255)
    # smoke on the outer layer: vertical wisps, half see-through, densest where the body frays away
    for name, (u, v, w, h, d) in OUTER.items():
        b = Box("x", 0, 0, 0, w, h, d, u=u, v=v)
        for face, (u0, v0, u1, v1) in face_regions(b).items():
            if face in ("top", "bottom"):
                continue
            fh = int(v1 - v0)
            if name == "head":
                continue                                                           # the head stays clean
            for x in range(int(u0), int(u1)):
                if name == "body":                                                 # off the shoulders, downward
                    length, start, step = rng.randint(1, 4), int(v0), 1
                elif name.endswith("arm"):                                         # up from the hands
                    length, start, step = rng.randint(2, 6), int(v1) - 1, -1
                else:                                                              # up from the feet
                    length, start, step = rng.randint(3, 8), int(v1) - 1, -1
                if rng.random() < 0.2:
                    continue                                                       # gaps between wisps
                for i in range(length):
                    y = start + i * step
                    if not int(v0) <= y < int(v1):
                        break
                    t = i / max(1, length)
                    a_ = int(200 * (1 - t) ** 1.3)
                    if a_ < 30:
                        break
                    img[y, x] = (*ink(16 + 10 * (1 - t), rng), a_)
                    if i == 0 and rng.random() < 0.5:
                        glow[y, x] = (26, 32, 48, 255)                            # dim light where it frays
    Image.fromarray(img, "RGBA").save(OUT / "proving_shade.png")
    Image.fromarray(glow, "RGBA").save(OUT / "proving_shade_glow.png")


if __name__ == "__main__":
    main()
