"""Tongues of the held dragon breath (BreathStreamRenderer): fire, frost, venom, storm, and the soft glow behind them.

Each sheet is 8 ages across and 4 shapes down, 32x32 each: hard-edged pixels in a few flat colours. Young tongues are
small, whole and pale-hot; old ones are wide, torn full of holes and dark. Needs numpy and Pillow.
Run from the repo root:  python tools/textures/breath_stream.py
"""
from pathlib import Path

import numpy as np
from PIL import Image

OUT = Path("src/main/resources/assets/projectzero/textures/entity/breath")
S, AGES, SHAPES = 32, 8, 4

# hottest to coldest; an old tongue has lost the first ones
PALETTE = {
    "fire": [(255, 250, 214), (255, 226, 112), (255, 186, 48), (247, 131, 24), (214, 74, 14), (140, 36, 14), (66, 30, 26)],
    "frost": [(255, 255, 255), (226, 248, 255), (178, 230, 252), (122, 200, 240), (82, 158, 218), (62, 112, 180), (70, 92, 140)],
    "venom": [(246, 255, 196), (214, 246, 110), (164, 222, 62), (110, 182, 40), (70, 138, 38), (44, 94, 38), (38, 62, 34)],
    "storm": [(255, 255, 255), (238, 226, 255), (206, 178, 255), (158, 124, 250), (112, 84, 224), (72, 56, 160), (48, 42, 96)],
}


def noise(rng, cells):
    """Smooth value noise over the tile."""
    g = rng.random((cells + 1, cells + 1))
    t = np.linspace(0, cells, S, endpoint=False)
    i = t.astype(int)
    f = t - i
    f = f * f * (3 - 2 * f)
    a = g[i][:, i] * (1 - f) + g[i][:, i + 1] * f
    b = g[i + 1][:, i] * (1 - f) + g[i + 1][:, i + 1] * f
    return a * (1 - f[:, None]) + b * f[:, None]


def tongue(rng_seed, age, colours, element):
    rng = np.random.default_rng(rng_seed)
    big, mid, small = noise(rng, 4), noise(rng, 7), noise(rng, 13)
    if element == "frost":  # splinters: the fine noise is stretched into slanting shards
        yy, xx = np.mgrid[0:S, 0:S]
        small = np.abs(((xx * 2 + yy * rng.integers(1, 4)) % 11) / 5.5 - 1) * 0.6 + small * 0.4
    if element == "storm":  # forked: thin bright ridges where the noise crosses its middle
        small = small * 0.4 + (1 - np.clip(np.abs(mid - 0.5) * 9, 0, 1)) * 0.6
    k = age / (AGES - 1)
    y, x = (np.mgrid[0:S, 0:S] + 0.5) / S * 2 - 1
    # pointed at the front (top) and full at the back while young, a round billow later
    lean = (1 - k) * 0.35
    r = np.hypot(x * (1 + lean * (1 - y)), y * (1 - 0.1 * lean))
    ragged = (big * 0.5 + mid * 0.32 + small * 0.18 - 0.5) * (0.9 + 1.0 * k)
    heat = 1.0 - r + ragged * (0.75 + 0.35 * k) - 0.05
    solid = heat > 0.12 + 0.20 * k
    if k > 0.35:  # it tears open from the middle as it burns out
        solid &= (mid * 0.6 + small * 0.4) > (k - 0.35) * 0.62
    shade = np.clip((heat - 0.1) / 0.85, 0, 1)
    step = (1 - shade) * 3.4 + k * 3.3 - 0.35 + (small - 0.5) * 0.8
    step = np.clip(np.round(step), 0, len(colours) - 1).astype(int)
    out = np.zeros((S, S, 4), np.uint8)
    out[..., :3] = np.array(colours, np.uint8)[step]
    out[..., 3] = np.where(solid, 235 if k < 0.6 else 205, 0)
    out[~solid] = 0
    return out


def main():
    OUT.mkdir(parents=True, exist_ok=True)
    for n, (name, colours) in enumerate(PALETTE.items()):
        sheet = np.zeros((S * SHAPES, S * AGES, 4), np.uint8)
        for shape in range(SHAPES):
            for age in range(AGES):
                sheet[shape * S:(shape + 1) * S, age * S:(age + 1) * S] = tongue(900 + n * 100 + shape * 7, age, colours, name)
        Image.fromarray(sheet).save(OUT / f"{name}.png")
    y, x = (np.mgrid[0:16, 0:16] + 0.5) / 8 - 1
    g = np.round(np.clip(1 - np.hypot(x, y), 0, 1) ** 1.6 * 8) / 8 * 255
    glow = np.dstack([g, g, g, np.full_like(g, 255)]).astype(np.uint8)
    Image.fromarray(glow).save(OUT / "glow.png")
    print("wrote", OUT)


if __name__ == "__main__":
    main()
