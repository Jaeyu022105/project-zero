"""Foam patches for the water under a low dragon (client/mob/WaterFoam): 8 ages across, 4 shapes down, 16x16 each.

Fresh foam is nearly whole; it opens into a lace of thin threads and then into crumbs. Needs numpy and Pillow.
Run from the repo root:  python tools/textures/water_foam.py
"""
from pathlib import Path

import numpy as np
from PIL import Image

OUT = Path("src/main/resources/assets/projectzero/textures/entity/water_foam.png")
S, AGES, SHAPES = 16, 8, 4


def cells(rng, count):
    """Distance to the nearest and second nearest of some points: their difference is thin along the walls."""
    p = rng.random((count, 2)) * S
    y, x = np.mgrid[0:S, 0:S] + 0.5
    d = np.sort(np.hypot(x[..., None] - p[:, 0], y[..., None] - p[:, 1]), axis=-1)
    return d[..., 1] - d[..., 0]


def main():
    sheet = np.zeros((S * SHAPES, S * AGES, 4), np.uint8)
    y, x = (np.mgrid[0:S, 0:S] + 0.5) / S * 2 - 1
    for shape in range(SHAPES):
        rng = np.random.default_rng(60 + shape)
        wall, grain = cells(rng, 9), rng.random((S, S))
        edge = np.hypot(x, y) + (grain - 0.5) * 0.35
        for age in range(AGES):
            k = age / (AGES - 1)
            lace = wall < 3.6 * (1 - k) ** 1.4 + 0.75
            on = lace & (edge < 0.98) & (grain > k * 0.55)
            tile = np.zeros((S, S, 4), np.uint8)
            tile[on] = (255, 255, 255, 235)
            tile[on & (wall > 1.2)] = (222, 238, 246, 200)
            sheet[shape * S:(shape + 1) * S, age * S:(age + 1) * S] = tile
    Image.fromarray(sheet).save(OUT)
    print("wrote", OUT)


if __name__ == "__main__":
    main()
