"""Proving Shade skin (DESIGN-DOCUMENT §5 Proving Gate): a faceless shadow of the challenger.

Run from the repo root:  python tools/textures/proving_shade.py
Writes textures/entity/proving_shade.png (64x64 player-skin layout, the Shade uses the player model so it
moves like you) and proving_shade_glow.png (pale seams and a mirror crack down the face and chest; the
renderer tints it brighter on the second health bar). Replaces the borrowed vanilla enderman/stray skins.
"""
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


def main():
    rng = random.Random(7)
    img = np.zeros((64, 64, 4), np.uint8)
    glow = np.zeros((64, 64, 4), np.uint8)
    for name, (u, v, w, h, d) in BOXES.items():
        b = Box("x", 0, 0, 0, w, h, d, u=u, v=v)
        for face, (u0, v0, u1, v1) in face_regions(b).items():
            for y in range(int(v0), int(v1)):
                for x in range(int(u0), int(u1)):
                    fy = (y - v0) / max(1, v1 - v0 - 1)
                    k = 30 - 16 * fy + (8 if face == "top" else -8 if face == "bottom" else 0)
                    k += rng.uniform(-3, 3)
                    if rng.random() < 0.05:
                        k += 10                                    # faint shimmer flecks
                    img[y, x] = (int(k * 0.8), int(k * 0.85), int(k * 1.15), 255)
                    edge = x in (int(u0), int(u1) - 1) and face not in ("top", "bottom")
                    crack = (name in ("head", "body") and face == "north"
                             and abs((x - u0) - (w / 2 - 0.5) - ((y - v0) % 3 - 1) * 0.5) < 0.6)
                    hand = name.endswith("arm") and face != "top" and y >= v1 - 2
                    if edge or crack or hand:
                        c = 235 if crack or hand else 150
                        glow[y, x] = (c, c, min(255, c + 15), 255)
                        img[y, x] = (90, 96, 110, 255)
    Image.fromarray(img, "RGBA").save(OUT / "proving_shade.png")
    Image.fromarray(glow, "RGBA").save(OUT / "proving_shade_glow.png")


if __name__ == "__main__":
    main()
