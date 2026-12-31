"""Icons of the giants' trophies and the olive stake (DESIGN-DOCUMENT §36s to §36u). Run from the repo root."""
from __future__ import annotations

import math
import sys
from pathlib import Path

from PIL import Image

sys.path.insert(0, str(Path(__file__).parent))
from sea_items import ramp, canvas, put, fill, outline_dark, ROOT  # noqa: E402
from myth_items import line  # noqa: E402


def glacier_heart():
    """A heart of blue ice with frost grown over its top and one vein still lit."""
    im = canvas()
    fill(im, lambda x, y: (abs(x - 7.5) - 3) ** 2 + (y - 6) ** 2 < 12 or 6 <= y <= 14 and abs(x - 7.5) < 6.6 - (y - 6) * 0.78, ramp((92, 158, 216)), seed=91)
    for x, y in ((3, 4), (4, 3), (5, 3), (4, 4), (10, 3), (11, 3), (12, 4), (6, 4)):
        put(im, x, y, (236, 250, 255))
    line(im, [(8, 6), (6, 8), (9, 10), (7, 13)], (176, 244, 255))
    line(im, [(6, 8), (4, 7)], (150, 226, 250))
    return outline_dark(im, (18, 32, 62))


def slag_crown():
    """The rim of the fire giant's helm: black slag points, still molten between them."""
    im = canvas()
    fill(im, lambda x, y: 9 <= y <= 13 and 2 <= x <= 13, ramp((74, 62, 64)), seed=92)
    for k, h in enumerate((5, 3, 2, 3, 5)):
        fill(im, lambda x, y, k=k, h=h: h <= y <= 9 and abs(x - (2.5 + k * 2.6)) < 0.5 + (y - h) * 0.22, ramp((58, 48, 52)), seed=93 + k)
    for x in range(3, 13):
        put(im, x, 10 + (x % 3 == 0), (255, 150, 44) if x % 2 else (255, 222, 120))
    for x, y in ((4, 8), (7, 8), (9, 7), (12, 8)):
        put(im, x, y, (240, 96, 28))
    return outline_dark(im, (24, 16, 20))


def cyclops_eye():
    """As big as a cartwheel: a yellow iris, red veins, the stump of the nerve."""
    im = canvas()
    fill(im, lambda x, y: (x - 8) ** 2 + (y - 7.5) ** 2 < 36, ramp((230, 222, 204)), seed=98)
    fill(im, lambda x, y: (x - 9) ** 2 + (y - 7) ** 2 < 11, ramp((212, 156, 48)), seed=99)
    fill(im, lambda x, y: x in (9, 10) and 5 <= y <= 9, [(24, 18, 18)] * 5, seed=1)
    put(im, 11, 5, (255, 255, 250))
    for p in ((3, 6), (4, 7), (4, 10), (5, 11), (6, 3), (7, 12), (12, 11)):
        put(im, *p, (190, 62, 54))
    line(im, [(2, 11), (1, 13), (2, 14)], (164, 58, 58))
    return outline_dark(im, (52, 26, 26))


def hour_of_kronos():
    """One hour, taken out of the titan: a cracked glass in bronze, the sand in it falling upward."""
    im = canvas()
    b, s = ramp((150, 122, 66)), ramp((246, 198, 84))
    for y in (1, 2, 13, 14):
        fill(im, lambda x, yy, y=y: yy == y and 3 <= x <= 12, b, seed=100 + y)
    for x in (3, 12):
        fill(im, lambda xx, y, x=x: xx == x and 2 < y < 13, b, seed=120 + x)
    fill(im, lambda x, y: 3 <= y <= 12 and abs(x - 7.5) < 0.6 + abs(y - 7.5) * 0.72 and 4 <= x <= 11, ramp((150, 176, 184)), seed=125)
    fill(im, lambda x, y: 3 <= y <= 5 and abs(x - 7.5) < abs(y - 7.5) * 0.66, s, seed=126)
    for x, y in ((7, 6), (8, 7), (7, 8), (8, 9), (7, 11), (8, 12)):
        put(im, x, y, (255, 240, 170))
    line(im, [(10, 9), (9, 11), (10, 12)], (232, 246, 250))
    return outline_dark(im, (34, 28, 20))


def stake(tip, shine):
    im = canvas()
    w = ramp((128, 104, 72))
    for i in range(12):
        for k in (0, 1):
            put(im, 2 + i + k, 14 - i, w[1 + (i * 3 + k) % 3])
    put(im, 14, 2, w[2])
    for i in range(3):
        put(im, 4 + i * 2, 11 - i * 2, w[0])
    for i, c in enumerate(tip):
        put(im, 14 - i, 1 + i, c)
        put(im, 13 - i, 1 + i + (i > 0), c)
    if shine:
        for x, y in ((11, 1), (15, 4), (12, 6)):
            put(im, x, y, (255, 180, 70, 255))
    return outline_dark(im, (38, 28, 20))


def olive_stake():
    return stake([(70, 58, 46), (92, 74, 54)], False)


def glowing_stake():
    return stake([(255, 246, 190), (255, 196, 80), (250, 128, 36), (190, 70, 26)], True)


def main():
    out = {f.__name__: f() for f in (glacier_heart, slag_crown, cyclops_eye, hour_of_kronos, olive_stake, glowing_stake)}
    for name, im in out.items():
        im.save(ROOT / "textures/item" / f"{name}.png")
        m = ROOT / "models/item" / f"{name}.json"
        if not m.exists():
            m.write_text('{\n  "parent": "minecraft:item/generated",\n  "textures": {\n    "layer0": "projectzero:item/%s"\n  }\n}\n' % name)
    if "--preview" in sys.argv:
        sheet = Image.new("RGBA", (len(out) * 116, 120), (70, 76, 90, 255))
        for i, im in enumerate(out.values()):
            big = im.resize((112, 112), Image.NEAREST)
            sheet.paste(big, (i * 116 + 2, 4), big)
        sheet.save(sys.argv[sys.argv.index("--preview") + 1])


if __name__ == "__main__":
    main()
