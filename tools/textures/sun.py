"""The sun (DESIGN-DOCUMENT §15c): a round soft disc with a warm corona, smooth to match the moon (moon.py).

The game adds this picture to the sky, so black means "nothing here"; the wide glow comes from the sky shader.
Writes assets/minecraft/textures/environment/sun.png. Run: python3 tools/textures/sun.py
"""
import os

import numpy as np
from PIL import Image

OUT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "..", "src", "main", "resources", "assets",
                   "minecraft", "textures", "environment", "sun.png")
N = 384
EDGE = 9.4 / 32     # disc radius, as a share of half the picture
# Colour from the middle to the rim, then the corona from the rim outward (share of half the picture, r, g, b).
DISC = [(0, 254, 247, 224), (3 / 32, 250, 242, 220), (5 / 32, 240, 233, 211), (7 / 32, 225, 218, 198), (EDGE, 200, 194, 176)]
CORONA = [(EDGE, 88, 77, 54), (13 / 32, 55, 48, 34), (15 / 32, 34, 30, 21), (17 / 32, 20, 17, 12), (19 / 32, 11, 10, 7),
          (21 / 32, 6, 5, 3), (24 / 32, 2, 1, 1), (27 / 32, 0, 0, 0)]


def ramp(r, stops):
    at = [s[0] for s in stops]
    return np.stack([np.interp(r, at, [s[c] for s in stops]) for c in (1, 2, 3)], -1)


def main():
    axis = (np.arange(N) + 0.5) / N * 2 - 1
    r = np.hypot(*np.meshgrid(axis, axis))
    inside = np.clip((EDGE - r) / (3 / N) + 0.5, 0, 1)[..., None]    # a rim about a pixel and a half wide
    corona = ramp(r, CORONA)
    disc = np.concatenate([ramp(r, DISC), np.full((N, N, 1), 255.0)], -1)
    glow = np.concatenate([corona, corona.max(-1, keepdims=True)], -1)
    Image.fromarray((glow + (disc - glow) * inside + 0.5).astype(np.uint8), "RGBA").save(OUT, optimize=True)
    with open(OUT + ".mcmeta", "w", newline="\n") as f:    # smooth filtering, like the moon
        f.write('{ "texture": { "blur": true, "clamp": true } }\n')


if __name__ == "__main__":
    main()
