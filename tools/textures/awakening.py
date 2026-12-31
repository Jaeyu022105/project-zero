"""The pictures of the awakening screen (DESIGN-DOCUMENT 20 and 16k).

globe.png      the four continents on one sheet, unrolled: 256 x 128, longitude left to right. Each continent sits in
               the middle of its quarter, so the screen turns the globe by a quarter per continent. Sea is dark.
continent_N    a view of each continent, cut from our own game: awakening.py <view1> <view2> <view3> <view4>
"""
import os
import sys

import numpy as np
from PIL import Image

OUT = os.path.join(os.path.dirname(__file__), "../../src/main/resources/assets/projectzero/textures/gui/awakening")
W, H = 256, 128

# coast, lowland, upland, high ground, peaks
LAND = [
    [(214, 196, 138), (92, 150, 74), (62, 118, 62), (112, 104, 88), (168, 164, 152)],
    [(198, 188, 160), (120, 158, 92), (150, 152, 148), (104, 112, 122), (196, 206, 214)],
    [(150, 150, 142), (70, 112, 84), (84, 92, 96), (132, 136, 142), (232, 240, 246)],
    [(70, 74, 80), (98, 128, 88), (92, 104, 104), (150, 164, 176), (238, 246, 252)],
]


def noise(seed, scale, octaves=4):
    """Value noise that runs round the globe without a seam."""
    rng = np.random.default_rng(seed)
    out, amp, total = np.zeros((H, W)), 1.0, 0.0
    for o in range(octaves):
        n = scale * 2 ** o
        grid = rng.random((n // 2 + 2, n))
        y, x = np.mgrid[0:H, 0:W]
        gx, gy = x * n / W, y * (n / 2) / H
        x0, y0 = gx.astype(int), gy.astype(int)
        fx, fy = gx - x0, gy - y0
        fx, fy = fx * fx * (3 - 2 * fx), fy * fy * (3 - 2 * fy)
        a, b = grid[y0, x0 % n], grid[y0, (x0 + 1) % n]
        c, d = grid[y0 + 1, x0 % n], grid[y0 + 1, (x0 + 1) % n]
        out += amp * ((a * (1 - fx) + b * fx) * (1 - fy) + (c * (1 - fx) + d * fx) * fy)
        total += amp
        amp *= 0.55
    return out / total


def globe():
    y, x = np.mgrid[0:H, 0:W]
    swell = noise(5, 24, 3)
    sea = np.stack([14 + 10 * swell, 44 + 26 * swell, 78 + 34 * swell], -1)
    img, height = sea.copy(), np.zeros((H, W))
    edge, hills, isles = noise(11, 14, 5), noise(23, 20, 4), noise(41, 40, 3)
    shape = [(27, 30, .30), (24, 33, .34), (25, 34, .30), (33, 36, .74)]  # half width, half height, how torn the coast is
    for i, (rx, ry, torn) in enumerate(shape):
        cx, cy = i * 64 + 32, (62, 70, 58, 60)[i]
        d = np.hypot((x - cx) / rx, (y - cy) / ry)
        land = 1 - d + (edge - .5) * 2 * torn
        if i == 3:  # islands: the middle of the ring is mostly water
            land = .34 - .75 * np.clip(d, 0, 2) ** 3 + (isles - .5) * 3.4
        land[np.abs(x - cx) > 30] = -1
        up = np.clip(land, 0, 1) * (.65, .34, 1.25, .42)[i] + (hills - .5) * .9
        band = np.digitize(up, [-.04, .20, .36, .50] if i != 2 else [-.10, .12, .28, .46])
        for b, c in enumerate(LAND[i]):
            img[(land > 0) & (band == b)] = c
        img[(land > 0) & (land < .06)] = LAND[i][0]
        shelf = (land <= 0) & (land > -.13) & (np.abs(x - cx) <= 31)
        img[shelf] = img[shelf] * .55 + np.array([54, 128, 156]) * .45
        height = np.where(land > 0, np.maximum(height, up + .2), height)
        if i == 1:  # city lights
            rng = np.random.default_rng(3)
            for _ in range(46):
                px, py = int(rng.normal(cx, 11)), int(rng.normal(cy, 13))
                if 0 <= py < H and land[py, px] > .1:
                    img[py, px] = (255, 226, 150)
        if i == 3:  # volcanoes
            for px, py in ((cx - 8, cy - 6), (cx + 11, cy + 9)):
                if land[py, px] > 0:
                    img[py, px] = (255, 120, 40)
    # light from the upper left, one pixel deep
    img *= np.clip(1 + (height - np.roll(np.roll(height, 1, 0), 1, 1)) * 1.6, .72, 1.3)[..., None]
    img = np.round(img / 6) * 6
    img[:5] = img[-5:] = (206, 222, 234)
    Image.fromarray(np.clip(img, 0, 255).astype("uint8")).convert("RGBA").save(os.path.join(OUT, "globe.png"))


def views(paths):
    for i, p in enumerate(paths, 1):
        im = Image.open(p).convert("RGB")
        w, h = im.size
        cw = min(w, h * 16 // 9)
        im = im.crop(((w - cw) // 2, 0, (w - cw) // 2 + cw, h)).resize((256, 144), Image.LANCZOS)
        im.quantize(160, dither=Image.Dither.NONE).convert("RGB").save(os.path.join(OUT, f"continent_{i}.png"), optimize=True)


os.makedirs(OUT, exist_ok=True)
globe()
if len(sys.argv) == 5:
    views(sys.argv[1:])
