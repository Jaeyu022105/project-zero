"""Icons that belong to the sirens (DESIGN-DOCUMENT §36p): the plume, the beeswax plugs, and the two effects. Run from the repo root."""
from __future__ import annotations

import math
import sys
from pathlib import Path

from PIL import Image

sys.path.insert(0, str(Path(__file__).parent))
from sea_items import ramp, canvas, put, fill, outline_dark, ROOT  # noqa: E402
from myth_items import feather, line  # noqa: E402


def siren_plume():
    """White at the root, sea-teal in the middle, ink at the tip, with a pearl tied to the quill."""
    im = canvas()
    feather(im, ramp((214, 224, 222)), (120, 150, 156), 3, 13, 13, 2, 3.4, seed=61)
    for y in range(16):
        for x in range(16):
            if im.getpixel((x, y))[3] == 0:
                continue
            t = (x + 15 - y) / 24
            r = im.getpixel((x, y))[0] / 255
            if t > 0.80:
                put(im, x, y, tuple(int(c * (0.7 + 0.5 * r)) for c in (32, 46, 64)))
            elif t > 0.58:
                put(im, x, y, tuple(min(255, int(c * (0.65 + 0.5 * r))) for c in (40, 142, 146)))
    line(im, [(2, 14), (12, 3)], (236, 240, 236))
    out = outline_dark(im, (14, 30, 38))
    for x, y, c in ((3, 11, (226, 220, 238)), (4, 11, (255, 255, 255)), (3, 12, (170, 162, 190)), (4, 12, (226, 220, 238)), (5, 13, (222, 176, 66)), (2, 10, (222, 176, 66))):
        put(out, x, y, c)
    return out


def ear_wax():
    """Two pinched plugs of beeswax, one showing the cell of the comb."""
    im = canvas()
    wax = ramp((226, 164, 58))
    fill(im, lambda x, y: ((x - 5.2) / 3.4) ** 2 + ((y - 9.5) / 4.4) ** 2 <= 1 or (4 <= x <= 6 and 3 <= y <= 6), wax, seed=62)
    fill(im, lambda x, y: ((x - 11.2) / 3.2) ** 2 + ((y - 11) / 3.4) ** 2 <= 1 or (11 <= x <= 13 and 5 <= y <= 8), wax, seed=63)
    for x, y in ((4, 8), (5, 7), (6, 8), (6, 10), (5, 11), (4, 10)):
        put(im, x, y, (160, 98, 24))
    for x, y in ((4, 4), (3, 8), (11, 6), (10, 10), (9, 11)):
        put(im, x, y, (255, 226, 140))
    return outline_dark(im, (74, 42, 12))


def effect(draw):
    im = Image.new("RGBA", (18, 18), (0, 0, 0, 0))
    draw(im)
    return outline_dark(im, (10, 26, 32))


def siren_call(im):
    """A parted mouth and the waves of a song coming out of it."""
    for x in range(3, 9):
        put(im, x, 7 + (abs(x - 5.5) > 2), (188, 96, 106))
        put(im, x, 12 - (abs(x - 5.5) > 2), (150, 62, 78))
        for y in range(9, 11 + (abs(x - 5.5) < 2)):
            put(im, x, y, (46, 6, 18) if y > 9 else (238, 236, 222))
    for i, r in enumerate((3.4, 6.0, 8.6)):
        for k in range(-10, 11):
            a = k * 0.085
            put(im, round(7 + math.cos(a) * r), round(9.5 + math.sin(a) * r), ((226, 255, 248), (120, 250, 226), (50, 190, 180))[i])


def waxed_ears(im):
    """An ear with a plug of wax in it."""
    skin, dark = (222, 190, 160), (160, 116, 90)
    for y in range(18):
        for x in range(18):
            if ((x - 9) / 5) ** 2 + ((y - 7) / 5.6) ** 2 <= 1 or ((x - 8) / 3) ** 2 + ((y - 13) / 3) ** 2 <= 1:
                put(im, x, y, skin)
    for k in range(-14, 9):
        a = k * 0.2
        put(im, round(9 + math.cos(a) * 3.2), round(6.8 + math.sin(a) * 3.6), dark)
    for y in range(18):
        for x in range(18):
            if (x - 9) ** 2 + (y - 9) ** 2 <= 5:
                put(im, x, y, (255, 214, 110) if x + y < 18 else (214, 150, 48))


def main():
    for name, im in (("item/siren_plume", siren_plume()), ("item/ear_wax", ear_wax()), ("mob_effect/siren_call", effect(siren_call)), ("mob_effect/waxed_ears", effect(waxed_ears))):
        p = ROOT / "textures" / f"{name}.png"
        p.parent.mkdir(parents=True, exist_ok=True)
        im.save(p)
        print("wrote", p)


if __name__ == "__main__":
    main()
