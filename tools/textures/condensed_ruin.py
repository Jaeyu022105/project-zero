"""Draw the Staff of Condensed Ruin icon (our own design): a black-iron staff whose forked head grips a
small sun of packed mana, red at its rim and white at its heart, with crimson bands down the shaft.

Handheld diagonal: butt bottom-left, head top-right.
Run from the repo root:  python tools/textures/condensed_ruin.py
"""
from __future__ import annotations

from pathlib import Path

from PIL import Image

from pz_art import outline, save

TEX = Path("src/main/resources/assets/projectzero/textures/item")


def px(im, x, y, c):
    if 0 <= x < 16 and 0 <= y < 16:
        im.putpixel((x, y), (*c, 255))


def main():
    im = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    iron_l, iron_m, iron_d = (92, 84, 96), (52, 46, 58), (26, 22, 30)
    band = (168, 30, 36)
    # Shaft from (1,14) up to (9,6).
    for i in range(1, 10):
        x, y = i, 15 - i
        px(im, x, y, iron_m)
        px(im, x, y - 1, iron_l)
        px(im, x + 1, y, iron_d)
    for i in (3, 6):
        px(im, i, 15 - i, band)
        px(im, i, 14 - i, (210, 60, 52))
    # Butt cap.
    px(im, 0, 15, iron_d)
    px(im, 1, 15, iron_m)
    # Forked head: two claws curling round the orb.
    for x, y in ((9, 5), (8, 4), (8, 3), (9, 2), (10, 6), (11, 7), (12, 7), (13, 6)):
        px(im, x, y, iron_m)
    for x, y in ((8, 2), (14, 6)):
        px(im, x, y, iron_l)
    # The condensed orb: white heart, gold, then red rim.
    cx, cy = 11.5, 3.5
    for y in range(0, 8):
        for x in range(8, 16):
            d = ((x + 0.5 - cx) ** 2 + (y + 0.5 - cy) ** 2) ** 0.5
            if d < 1.0:
                px(im, x, y, (255, 250, 236))
            elif d < 1.8:
                px(im, x, y, (255, 196, 120))
            elif d < 2.6:
                px(im, x, y, (236, 84, 52))
            elif d < 3.1 and im.getpixel((x, y))[3] == 0:
                px(im, x, y, (120, 22, 30))
    im = outline(im, lambda x, y: (14, 6, 10, 255))
    save(im, TEX / "condensed_ruin_staff.png")


if __name__ == "__main__":
    main()
