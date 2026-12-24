"""The moon (DESIGN-DOCUMENT §15c), a pixel disc to match the sun: same size, same pixel grain, hard stepped edge.

One face is drawn once from a few flat tones (dark seas, bright highlands, craters) and lit eight times, so the same
marks stay in place through the month. The dark side keeps a faint blue earthshine. The game adds this picture to the
sky, so black means "nothing here".

Writes assets/minecraft/textures/environment/moon_phases.png in the vanilla layout (4 x 2 cells: full, waning to new,
then waxing back). Run: python3 tools/textures/moon.py [preview.png]
"""
import math
import os
import sys

import numpy as np
from PIL import Image

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "..")
OUT = os.path.join(ROOT, "src", "main", "resources", "assets", "minecraft", "textures", "environment", "moon_phases.png")
# The game draws the sun's 64 pixels 60 units wide and a moon cell 40 wide: 42 pixels give the moon the sun's grain.
CELL = 42
RADIUS = 9.6        # disc, in pixels

LIGHT = (250, 246, 230)     # highlands, close to the sun's cream
MID = (226, 223, 212)
SHADE = (198, 197, 194)
SEA = (150, 157, 174)
DEEP = (126, 134, 156)
EARTHSHINE = np.array([15, 19, 31], np.float32)
HALO = np.array([58, 72, 104], np.float32)

# The face, one letter per pixel: L light, M mid, S shade, s sea, d deep sea. Our own map, not the real moon's.
FACE = """
.......MMMMMM.......
.....MMMLLMMMMM.....
....MMssssLLMMMM....
...MssddssssLMSMM...
..MssddddsssLLMMLM..
.MsddddsssLLLMssLMM.
.MsdddsssLLLLsddsMM.
MssddssLLSLLLsddsLMM
MssdssLLSMLLLLssLLMM
MMsssLLLLLLLLLLLMMMM
MMssLLLLLssLLLLLLSMM
MMMLLLLLsddsLLLLSMMM
MMLLSLLLsddsLLLLLMMM
.MLSMMLLLssLLLSLLMM.
.MMLMLLLLLLLLSMMLMM.
..MMLLLLSLLLLLMLMM..
...MMLLSMMLLLLLMM...
....MMMLMLLLLMMM....
.....MMMMMMMMMM.....
.......MMMMMM.......
""".split()
TONES = {"L": LIGHT, "M": MID, "S": SHADE, "s": SEA, "d": DEEP}


def lit(phase):
    """One phase as light to add to the sky."""
    axis = np.arange(CELL) + 0.5 - CELL / 2
    x, y = np.meshgrid(axis, axis)
    r = np.hypot(x, y)
    disc = np.zeros((CELL, CELL), bool)
    colour = np.zeros((CELL, CELL, 3), np.float32)
    start = (CELL - len(FACE)) // 2
    for j, row in enumerate(FACE):
        for i, letter in enumerate(row):
            if letter != ".":
                disc[start + j, start + i] = True
                colour[start + j, start + i] = TONES[letter]

    turn = phase * math.pi / 4
    sun = (-math.sin(turn), math.cos(turn))     # waning is lit on the left, like vanilla
    z = np.sqrt(np.clip(1 - (r / (RADIUS + 0.5)) ** 2, 0, 1))
    facing = x / (RADIUS + 0.5) * sun[0] + z * sun[1]
    light = np.select([facing > 0.18, facing > 0.02], [1.0, 0.55], 0.0)    # two steps, no gradient
    if phase == 0:
        light[:] = 1
    elif phase == 4:
        light[:] = 0
    lit_side = colour * light[..., None]
    out = np.where(disc[..., None], np.maximum(lit_side, EARTHSHINE * (0.6 + colour / 400)), 0)

    # The sun's corona, cooler: hugs the lit side, one step per pixel, gone before the edge of the cell.
    full = (1 + math.cos(turn)) / 2
    side = 1 if phase == 0 else np.clip((x * sun[0] / abs(sun[0] or 1) / np.maximum(r, 1) + 2 * full) / 2, 0, 1)
    if phase != 4:
        away = np.clip((r - RADIUS) / (CELL / 2 - RADIUS), 0, 1)
        halo = (1 - away) ** 3 * (0.25 + 0.75 * full) * side * ~disc
        out = out + HALO * halo[..., None]
    return np.clip(out, 0, 255)


def main():
    sheet = np.zeros((CELL * 2, CELL * 4, 4), np.uint8)
    for phase in range(8):
        rgb = (lit(phase) + 0.5).astype(np.uint8)
        cell = sheet[phase // 4 * CELL:, phase % 4 * CELL:][:CELL, :CELL]
        cell[..., :3] = rgb
        cell[..., 3] = np.where(rgb.any(-1), 255, 0)
    Image.fromarray(sheet, "RGBA").save(OUT, optimize=True)
    if len(sys.argv) > 1:
        sky = np.minimum(sheet[..., :3].astype(np.uint16) + np.array([8, 11, 22], np.uint16), 255).astype(np.uint8)
        Image.fromarray(sky).resize((CELL * 4 * 9, CELL * 2 * 9), Image.NEAREST).save(sys.argv[1])


if __name__ == "__main__":
    main()
