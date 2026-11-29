"""Shared original pixel-art helpers for Project Zero texture scripts."""
from __future__ import annotations

import colorsys
import math
import random
from pathlib import Path

from PIL import Image, ImageDraw


def _rgba(color):
    return tuple(color) if len(color) == 4 else (*color, 255)


def shade(color, amount, hue_shift=0.0):
    """Scale lightness and shift hue; amount is a multiplier around 1.0."""
    r, g, b, a = _rgba(color)
    h, s, v = colorsys.rgb_to_hsv(r / 255, g / 255, b / 255)
    h = (h + hue_shift / 360.0) % 1.0
    rr, gg, bb = colorsys.hsv_to_rgb(h, s, max(0, min(1, v * amount)))
    return round(rr * 255), round(gg * 255), round(bb * 255), a


def ramp(base, steps=6, hue_shift=18):
    """Return a shadow-to-highlight ramp, cooling shadows and warming highlights."""
    if steps < 2:
        raise ValueError("a material ramp needs at least two steps")
    return [shade(base, 0.52 + 0.96 * i / (steps - 1), -hue_shift + 2 * hue_shift * i / (steps - 1))
            for i in range(steps)]


def value_noise(width, height, seed=0, cell=4):
    """Small deterministic nearest-cell noise field, suitable for clustered art."""
    rng = random.Random(seed)
    cols, rows = math.ceil(width / cell), math.ceil(height / cell)
    grid = [[rng.random() for _ in range(cols)] for _ in range(rows)]
    return [[grid[y // cell][x // cell] for x in range(width)] for y in range(height)]


def clustered_noise(width, height, seed=0, cell=3, threshold=0.58):
    """Return clustered coordinates rather than independent noisy pixels."""
    field = value_noise(width, height, seed, cell)
    return [(x, y) for y, row in enumerate(field) for x, v in enumerate(row) if v >= threshold]


def tileable(image, painter=None):
    """Run a painter on a 3x3 wraparound canvas and return its center tile.

    The painter receives a drawing context and tile width/height. Shapes placed
    partly outside an edge are repeated across the opposite edge.
    """
    image = image.convert("RGBA")
    w, h = image.size
    if painter is None:
        return image
    tiled = Image.new("RGBA", (w * 3, h * 3), (0, 0, 0, 0))
    for oy in range(3):
        for ox in range(3):
            painter(ImageDraw.Draw(tiled), w, h, ox * w, oy * h)
    return Image.alpha_composite(tiled, Image.new("RGBA", tiled.size, (0, 0, 0, 0))).crop((w, h, 2 * w, 2 * h))


def outline(image, color_fn):
    """Draw a one-pixel outline outside opaque pixels using color_fn(x, y)."""
    image = image.convert("RGBA")
    alpha = image.getchannel("A")
    stroke = Image.new("RGBA", image.size, (0, 0, 0, 0))
    pixels = stroke.load()
    w, h = image.size
    for y in range(h):
        for x in range(w):
            if alpha.getpixel((x, y)) == 0 and any(
                0 <= nx < w and 0 <= ny < h and alpha.getpixel((nx, ny)) > 0
                for nx, ny in ((x-1,y),(x+1,y),(x,y-1),(x,y+1))
            ):
                pixels[x, y] = _rgba(color_fn(x, y))
    return Image.alpha_composite(stroke, image)


def glow(image, center, radius, color):
    """Add a compact radial glow; callers choose a small radius for 16px art."""
    image = image.convert("RGBA")
    layer = Image.new("RGBA", image.size, (0, 0, 0, 0))
    pix = layer.load()
    cr, cg, cb, ca = _rgba(color)
    cx, cy = center
    for y in range(image.height):
        for x in range(image.width):
            dist = math.hypot(x - cx, y - cy)
            strength = max(0.0, 1.0 - dist / radius)
            if strength > 0:
                pix[x, y] = (cr, cg, cb, round(ca * strength * strength))
    return Image.alpha_composite(image, layer)


def dither2(a, b):
    """Create a clean 2x2 checker patch from two RGBA colors."""
    out = Image.new("RGBA", (2, 2))
    for y in range(2):
        for x in range(2):
            out.putpixel((x, y), _rgba(a if (x + y) % 2 == 0 else b))
    return out


def save(image, path):
    """Save clean RGBA PNGs without carrying editor metadata."""
    path = Path(path)
    path.parent.mkdir(parents=True, exist_ok=True)
    image.convert("RGBA").save(path, format="PNG", optimize=True)
