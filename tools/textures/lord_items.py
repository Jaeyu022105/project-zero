"""Icons of what the biome lords leave behind (DESIGN-DOCUMENT §22j): seven parts, seven trophies. Run from the repo root."""
from __future__ import annotations

import math
import sys
from pathlib import Path

from PIL import Image

sys.path.insert(0, str(Path(__file__).parent))
from sea_items import ramp, canvas, put, fill, outline_dark, ROOT  # noqa: E402
from myth_items import line, feather  # noqa: E402


def dots(im, cells, c):
    for x, y in cells:
        put(im, x, y, c)


def dawn_tine():
    """A broken antler tine with moss at the break and first light in its grain."""
    im = canvas()
    bone = ramp((150, 116, 78))
    for i, (x, y) in enumerate(((3, 14), (4, 12), (5, 10), (6, 8), (8, 6), (10, 4), (12, 2))):
        w = 2 if i < 4 else 1
        for d in range(-w + 1, w + 1):
            put(im, x + d, y, bone[min(4, 2 + d)])
            put(im, x + d, y + 1, bone[max(0, min(4, 1 + d))])
    line(im, [(6, 9), (3, 6), (2, 3)], bone[3])
    line(im, [(7, 9), (4, 6)], bone[1])
    line(im, [(9, 6), (12, 7), (14, 6)], bone[3])
    dots(im, ((5, 12), (6, 9), (8, 7), (10, 5), (12, 2), (2, 4), (13, 6)), (255, 232, 150))
    dots(im, ((3, 14), (2, 14), (4, 13), (5, 14), (3, 12)), (92, 134, 62))
    return outline_dark(im, (34, 24, 22))


def golden_hide():
    """A fold of hide that shines like beaten gold, a strip of dark mane along the edge."""
    im = canvas()
    gold, mane = ramp((222, 164, 62)), ramp((112, 58, 28))
    fill(im, lambda x, y: 2 <= x <= 13 and 4 <= y <= 13 and (x + y) % 11 != 0 or 4 <= x <= 11 and y == 14, gold, seed=31)
    fill(im, lambda x, y: 2 <= y <= 5 and 1 <= x <= 14 and not (y == 2 and x % 3 == 0), mane, seed=32)
    for x in range(1, 15, 2):
        put(im, x, 6, mane[1 + x % 3])
    line(im, [(4, 9), (8, 11), (12, 9)], (255, 224, 140))
    line(im, [(4, 10), (8, 12), (12, 10)], gold[0])
    dots(im, ((6, 8), (10, 8), (5, 12)), (255, 240, 180))
    return outline_dark(im, (46, 24, 14))


def stone_needle():
    """One spine out of the tail: a slate shard, white at the point, red where it sat."""
    im = canvas()
    slate = ramp((132, 138, 150))
    for i in range(12):
        x, y = 2 + i, 13 - i
        w = 2 if i < 5 else 1 if i < 9 else 0
        for d in range(-w, w + 1):
            put(im, x + max(0, d), y + min(0, d) + (1 if d < 0 else 0), slate[max(0, min(4, 2 - d))])
    line(im, [(4, 12), (12, 4)], slate[4])
    dots(im, ((13, 2), (12, 3), (11, 4)), (250, 250, 255))
    dots(im, ((1, 14), (2, 14), (2, 13), (3, 14), (1, 13)), (176, 62, 48))
    dots(im, ((7, 10), (9, 7)), slate[0])
    return outline_dark(im, (24, 24, 34))


def foxfire_wick():
    """A lantern wick that never burnt down: blue-white fire on a twist of white fur."""
    im = canvas()
    fur = ramp((226, 220, 206))
    fill(im, lambda x, y: 6 <= x <= 9 and 9 <= y <= 14, fur, seed=33)
    line(im, [(6, 10), (9, 12)], fur[0]); line(im, [(6, 13), (9, 14)], fur[0])
    fill(im, lambda x, y: ((x - 7.5) / 3.6) ** 2 + ((y - 6.4) / 3.4) ** 2 <= 1 or abs(x - 7.5 - (4 - y) * 0.4) < 1.6 and 1 <= y <= 5, [(24, 92, 168), (40, 140, 206), (72, 190, 232), (132, 226, 246), (214, 250, 255)], seed=34)
    dots(im, ((7, 7), (8, 7), (7, 8), (8, 8), (7, 6)), (255, 255, 255))
    dots(im, ((3, 3), (12, 5), (11, 1)), (120, 214, 244))
    return outline_dark(im, (12, 26, 52))


def storm_pinion():
    """A flight feather, night blue, with a live bolt running up the shaft."""
    im = canvas()
    feather(im, ramp((58, 72, 112)), (150, 164, 200), w=3.4, seed=35)
    line(im, [(4, 12), (6, 11), (6, 9), (9, 8), (9, 6), (12, 4)], (250, 226, 110))
    dots(im, ((6, 10), (9, 7), (12, 3)), (255, 252, 214))
    return outline_dark(im, (16, 16, 34))


def jarls_ice_heart():
    """A heart of blue ice in a cage of black frozen ribs."""
    im = canvas()
    ice = [(30, 74, 132), (54, 122, 186), (98, 174, 224), (160, 216, 244), (226, 246, 255)]
    fill(im, lambda x, y: (x - 5.4) ** 2 + (y - 5.4) ** 2 <= 10 or (x - 9.6) ** 2 + (y - 5.4) ** 2 <= 10 or 6 <= y <= 13 and abs(x - 7.5) <= (13.6 - y) * 0.75, ice, seed=36)
    for y in (4, 7, 10):
        line(im, [(3 + y // 5, y), (7, y + 1), (12 - y // 5, y)], (46, 52, 70))
    line(im, [(7, 2), (7, 13)], (46, 52, 70))
    dots(im, ((5, 3), (6, 5), (10, 5), (9, 8)), (255, 255, 255))
    return outline_dark(im, (14, 20, 44))


def vyre_venom_sac():
    """A swollen sac with veins, a hooked sting still in it, dripping."""
    im = canvas()
    fill(im, lambda x, y: ((x - 6.4) / 4.8) ** 2 + ((y - 9) / 4.6) ** 2 <= 1, ramp((92, 62, 122)), seed=37)
    fill(im, lambda x, y: ((x - 6) / 2.8) ** 2 + ((y - 9.6) / 2.6) ** 2 <= 1, [(60, 120, 30), (96, 170, 40), (138, 214, 58), (184, 244, 96), (226, 255, 160)], seed=38)
    line(im, [(3, 7), (5, 8), (6, 12)], (58, 36, 82)); line(im, [(10, 7), (8, 8), (8, 11)], (58, 36, 82))
    line(im, [(9, 5), (11, 3), (13, 2), (14, 4)], (226, 216, 190)); line(im, [(10, 5), (12, 3)], (170, 154, 122))
    dots(im, ((14, 6), (14, 9), (13, 12)), (164, 238, 80))
    return outline_dark(im, (24, 14, 34))


def dawnwood_charm():
    """A disc of dawnwood on a cord, a small sun cut through it."""
    im = canvas()
    fill(im, lambda x, y: (x - 7.5) ** 2 + (y - 9.5) ** 2 <= 26, ramp((132, 92, 56)), seed=39)
    fill(im, lambda x, y: (x - 7.5) ** 2 + (y - 9.5) ** 2 <= 5, [(210, 150, 50), (240, 184, 70), (255, 214, 110), (255, 238, 170), (255, 250, 220)], seed=40)
    for i in range(8):
        a = i * math.pi / 4
        put(im, round(7.5 + 3.8 * math.cos(a)), round(9.5 + 3.8 * math.sin(a)), (255, 214, 110))
    line(im, [(4, 5), (5, 2), (7, 1), (10, 2), (11, 5)], (92, 134, 62))
    dots(im, ((3, 12), (4, 13), (12, 7)), (92, 134, 62))
    return outline_dark(im, (34, 22, 18))


def goldhide_cloak():
    """A cloak of the golden hide, the mane for a collar."""
    im = canvas()
    fill(im, lambda x, y: 5 <= y <= 14 and abs(x - 7.5) <= 2.4 + (y - 4) * 0.42 and not (y == 14 and x % 3 == 1), ramp((214, 156, 58)), seed=41)
    fill(im, lambda x, y: 1 <= y <= 5 and abs(x - 7.5) <= 5.6 - abs(y - 3) * 0.8, ramp((126, 62, 28)), seed=42)
    line(im, [(7, 6), (6, 13)], (150, 98, 34)); line(im, [(10, 6), (11, 13)], (150, 98, 34)); line(im, [(4, 9), (3, 13)], (246, 202, 104))
    dots(im, ((7, 5), (8, 5)), (250, 240, 200)); dots(im, ((3, 2), (6, 1), (9, 1), (12, 2)), (172, 92, 44))
    return outline_dark(im, (44, 22, 14))


def spine_ring():
    """A band of slate with three short spines standing off it."""
    im = canvas()
    slate = ramp((120, 126, 140))
    fill(im, lambda x, y: 3.1 <= math.hypot(x - 7.5, (y - 9.5) * 1.1) <= 5.2, slate, seed=43)
    for x0, y0, x1, y1 in ((7, 4, 7, 1), (8, 4, 8, 2), (4, 5, 2, 3), (11, 5, 13, 3)):
        line(im, [(x0, y0), (x1, y1)], slate[4])
    dots(im, ((7, 1), (2, 3), (13, 3)), (252, 252, 255)); dots(im, ((7, 5), (8, 5)), (184, 66, 50))
    return outline_dark(im, (22, 22, 32))


def tenth_lantern():
    """A paper lantern no larger than a fist, on a belt hook, burning blue."""
    im = canvas()
    fill(im, lambda x, y: 4 <= y <= 12 and abs(x - 7.5) <= 4.6 - abs(y - 8) * 0.45, [(150, 190, 206), (184, 222, 232), (214, 240, 246), (236, 250, 252), (255, 255, 255)], seed=44)
    fill(im, lambda x, y: (x - 7.5) ** 2 + (y - 8.4) ** 2 <= 4, [(40, 140, 206), (72, 190, 232), (132, 226, 246), (214, 250, 255), (255, 255, 255)], seed=45)
    for x in (4, 7, 11):
        line(im, [(x, 5), (x, 11)], (196, 66, 52))
    for y in (3, 13):
        line(im, [(5, y), (10, y)], (60, 40, 44))
    line(im, [(7, 2), (7, 0), (9, 0), (10, 1)], (206, 164, 82))
    line(im, [(7, 14), (7, 15)], (196, 66, 52)); put(im, 8, 14, (232, 110, 80))
    return outline_dark(im, (24, 18, 34))


def roc_plume():
    """A pair of small dark feathers on gold hooks, each with a drop of storm glass."""
    im = canvas()
    for s, x in ((-1, 4), (1, 11)):
        line(im, [(x, 4), (x, 1), (x + s, 1), (x + s, 2)], (224, 182, 88))
        fill(im, lambda px, py, x=x: 5 <= py <= 13 and abs(px - x) <= 2.2 - abs(py - 8.5) * 0.34, ramp((62, 78, 122)), seed=46 + s)
        line(im, [(x, 5), (x, 13)], (168, 182, 216))
        put(im, x, 4, (255, 236, 130)); put(im, x + 1, 9, (250, 226, 110)); put(im, x - 1, 11, (250, 226, 110)); put(im, x, 14, (160, 174, 210))
    return outline_dark(im, (16, 16, 32))


def jarls_torc():
    """An open collar of twisted iron, ice grown over both ends."""
    im = canvas()
    iron = ramp((92, 100, 118))
    fill(im, lambda x, y: 4.2 <= math.hypot(x - 7.5, y - 7) <= 6.6 and not (y > 11 and 5 <= x <= 10), iron, seed=48)
    for i in range(12):
        a = math.radians(130 + i * 25.4)
        put(im, round(7.5 + 5.4 * math.cos(a)), round(7 + 5.4 * math.sin(a)), iron[4] if i % 2 else iron[0])
    for x in (4, 11):
        fill(im, lambda px, py, x=x: abs(px - x) + abs(py - 12.6) <= 2.2, [(54, 122, 186), (98, 174, 224), (160, 216, 244), (210, 240, 252), (255, 255, 255)], seed=49 + x)
    return outline_dark(im, (18, 22, 38))


def broodmothers_fang():
    """A long fang capped in dark silver, green still running in its groove."""
    im = canvas()
    bone = ramp((224, 214, 190))
    for i, (x, w) in enumerate(((6, 3), (6, 3), (6, 3), (6, 3), (7, 2), (7, 2), (8, 2), (9, 1), (10, 1), (11, 0))):
        for d in range(w + 1):
            put(im, x + d, 5 + i, bone[max(1, 4 - d)])
    line(im, [(7, 6), (8, 10), (10, 13)], (120, 206, 52)); dots(im, ((8, 8), (12, 15)), (190, 250, 110))
    fill(im, lambda x, y: 2 <= y <= 5 and 5 <= x <= 10, ramp((96, 88, 116)), seed=52)
    line(im, [(5, 4), (10, 4)], (176, 166, 200)); dots(im, ((7, 1), (8, 1), (7, 0), (8, 0)), (140, 132, 166)); put(im, 8, 3, (164, 238, 80))
    return outline_dark(im, (26, 20, 32))


ALL = (dawn_tine, golden_hide, stone_needle, foxfire_wick, storm_pinion, jarls_ice_heart, vyre_venom_sac,
       dawnwood_charm, goldhide_cloak, spine_ring, tenth_lantern, roc_plume, jarls_torc, broodmothers_fang)


def main():
    out = {f.__name__: f() for f in ALL}
    for name, im in out.items():
        im.save(ROOT / "textures/item" / f"{name}.png")
    if "--preview" in sys.argv:
        sheet = Image.new("RGBA", (7 * 116, 2 * 116), (70, 76, 90, 255))
        for i, im in enumerate(out.values()):
            big = im.resize((112, 112), Image.NEAREST)
            sheet.paste(big, (i % 7 * 116 + 2, i // 7 * 116 + 2), big)
        sheet.save(sys.argv[sys.argv.index("--preview") + 1])


if __name__ == "__main__":
    main()
