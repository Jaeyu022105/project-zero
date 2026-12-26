"""Black sand and cinder, the ground of the fourth continent (DESIGN-DOCUMENT §36k).

    python tools/textures/isle_ground.py
"""
import os
import random

from PIL import Image

OUT = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', '..', 'src', 'main', 'resources', 'assets', 'projectzero', 'textures', 'block')


def black_sand():
    """Fine dark grains in slow wind ripples, a few of green olivine and grey shell."""
    r, im = random.Random(4), Image.new('RGB', (16, 16))
    tones = [(33, 32, 37), (39, 38, 43), (46, 45, 50), (54, 52, 57)]
    ripple = [1, 2, 2, 1, 0, 1, 2, 3, 2, 1, 1, 0, 1, 2, 2, 1]
    for y in range(16):
        for x in range(16):
            level = ripple[(y + (x // 5) % 2 + (x in (6, 7, 8))) % 16] + r.choice((-1, 0, 0, 0, 1))
            im.putpixel((x, y), tones[max(0, min(3, level))])
    for x, y, c in ((3, 2, (74, 82, 66)), (11, 6, (92, 90, 92)), (6, 12, (70, 79, 62)), (14, 13, (84, 82, 86)), (1, 9, (24, 23, 28))):
        im.putpixel((x, y), c)
    im.save(os.path.join(OUT, 'black_sand.png'))


def cinder():
    """Rough clinker: angular dark lumps with rust on their edges, ash between them."""
    r, im = random.Random(11), Image.new('RGB', (16, 16), (88, 83, 83))
    for y in range(16):
        for x in range(16):
            v = r.choice((-6, -3, 0, 0, 4))
            im.putpixel((x, y), (88 + v, 83 + v, 83 + v))
    lumps = [(1, 1, 4, 3), (7, 0, 3, 3), (12, 2, 4, 4), (0, 6, 3, 4), (5, 5, 5, 4), (11, 8, 4, 3), (2, 11, 5, 4), (9, 12, 5, 3)]
    for i, (lx, ly, w, h) in enumerate(lumps):
        base = (58, 54, 56) if i % 3 else (70, 58, 54)
        for y in range(h):
            for x in range(w):
                if (x in (0, w - 1)) and (y in (0, h - 1)) and (x + y + i) % 2:
                    continue
                k = 12 if y == 0 else -12 if y == h - 1 else r.choice((-4, 0, 4))
                im.putpixel(((lx + x) % 16, (ly + y) % 16), tuple(c + k for c in base))
        im.putpixel(((lx + w // 2) % 16, (ly + 1) % 16), (96, 64, 52))
    im.save(os.path.join(OUT, 'cinder.png'))


if __name__ == '__main__':
    black_sand()
    cinder()
