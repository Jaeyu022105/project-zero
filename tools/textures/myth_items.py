"""Item art for the Continent 1 land and sky myth beasts (DESIGN-DOCUMENT §33e). Run from the repo root.

Draws, all original:
- 16x16 icons: the eighteen beast parts, the Binding Talisman, the Bronze Quill Arrow and the three trophies
  (Widow's Mask, Mismane Mantle, Thricemaw Collar);
- the Bronze Quill Arrow's flying texture (textures/entity/projectiles/bronze_quill_arrow.png, vanilla arrow layout).

Shares the shading helpers of tools/textures/sea_items.py. Every icon is its own drawing (check_unique.py).
"""
from __future__ import annotations

import math
import sys
from pathlib import Path

from PIL import Image

sys.path.insert(0, str(Path(__file__).parent))
from sea_items import ramp, canvas, put, fill, outline_dark, save, ITEM, ROOT  # noqa: E402

PROJ = ROOT / "textures/entity/projectiles"


def line(im, pts, c):
    for (x0, y0), (x1, y1) in zip(pts, pts[1:]):
        n = max(abs(x1 - x0), abs(y1 - y0), 1)
        for i in range(n + 1):
            put(im, round(x0 + (x1 - x0) * i / n), round(y0 + (y1 - y0) * i / n), c)


def feather(im, pal, rib, x0=3, y0=13, x1=12, y1=3, w=3.0, seed=0):
    """A diagonal feather from (x0, y0) quill end to (x1, y1) tip."""
    dx, dy = x1 - x0, y1 - y0
    L = math.hypot(dx, dy)

    def m(x, y):
        t = ((x - x0) * dx + (y - y0) * dy) / (L * L)
        if t < 0.18 or t > 1.0:
            return False
        d = abs((x - x0) * dy - (y - y0) * dx) / L
        return d <= w * math.sin(math.pi * min(1.0, t * 1.05)) ** 0.6
    fill(im, m, pal, seed=seed)
    line(im, [(x0, y0), (x1, y1)], rib)


# ---------------------------------------------------------------- parts

def tarnmare_mane():
    im = canvas()
    pal = ramp((52, 92, 56))
    for k, x in enumerate((4, 7, 10)):
        fill(im, lambda xx, y, x=x, k=k: abs(xx - x - math.sin(y * 0.7 + k) * 1.2) <= 1.2 and 2 + k <= y <= 14 - k % 2,
             pal, seed=10 + k)
    for x, y in ((5, 5), (8, 9), (11, 6)):
        put(im, x, y, (150, 200, 150))                                  # wet shine
    return outline_dark(im, (16, 30, 20))


def river_stone_hoof():
    im = canvas()
    fill(im, lambda x, y: (x - 8) ** 2 / 30 + (y - 9) ** 2 / 20 <= 1 and y >= 5, ramp((128, 132, 124)), seed=11,
         speck=0.15, speck_c=(96, 100, 94))
    line(im, [(4, 12), (12, 12)], (70, 74, 70))                         # the sole
    put(im, 6, 7, (200, 206, 196)); put(im, 7, 7, (190, 196, 186))
    return outline_dark(im)


def grave_wrap():
    im = canvas()
    pal = ramp((104, 116, 132))
    fill(im, lambda x, y: 2 <= x <= 13 and 4 <= y <= 12 and not (x + y < 7 or x - y > 8), pal, seed=12)
    for y in (6, 9):
        line(im, [(3, y), (12, y + 1)], (70, 78, 92))                   # wrap bands
    line(im, [(12, 12), (14, 15)], (104, 116, 132))                     # a loose end
    return outline_dark(im)


def talisman_scrap():
    im = canvas()
    fill(im, lambda x, y: 5 <= x <= 10 and 2 <= y <= 13 and not (y >= 11 and (x + y) % 3 == 0), ramp((232, 210, 128)), seed=13)
    for y in range(4, 11, 2):
        put(im, 7, y, (60, 170, 230)); put(im, 8, y + 1, (40, 140, 210))  # sigil strokes
    put(im, 6, 6, (40, 140, 210)); put(im, 9, 8, (60, 170, 230))
    return outline_dark(im, (90, 70, 30))


def bronze_quill():
    im = canvas()
    feather(im, ramp((92, 110, 110)), (200, 190, 170), seed=14)
    for x, y in ((11, 3), (12, 3), (11, 4), (12, 2), (10, 4)):
        put(im, x, y, (214, 150, 76))                                   # bronze point
    return outline_dark(im)


def snatchwing_feather():
    im = canvas()
    feather(im, ramp((92, 98, 108)), (150, 150, 156), x0=2, y0=14, x1=13, y1=2, w=3.6, seed=15)
    for x, y in ((9, 8), (10, 7), (7, 10)):
        put(im, x, y, (0, 0, 0, 0))                                     # ragged gaps
    return outline_dark(im)


def onestilt_plume():
    im = canvas()
    feather(im, ramp((40, 46, 76)), (120, 120, 150), x0=4, y0=14, x1=11, y1=2, w=3.2, seed=16)
    for x, y in ((8, 6), (9, 9), (7, 9), (10, 5)):
        put(im, x, y, (210, 60, 50))                                    # red spots
    return outline_dark(im)


def bone_beak():
    im = canvas()
    fill(im, lambda x, y: 2 <= x <= 14 and abs(y - 8) <= max(0, (14 - x) * 0.32), ramp((232, 226, 210)), seed=17)
    line(im, [(3, 8), (13, 8)], (170, 160, 140))
    return outline_dark(im)


def hookwing_feather():
    im = canvas()
    feather(im, ramp((120, 102, 82)), (190, 176, 150), seed=18)
    line(im, [(6, 10), (9, 7)], (80, 116, 170))                         # storm-blue band
    line(im, [(7, 11), (10, 8)], (70, 104, 156))
    return outline_dark(im)


def hooked_beak():
    im = canvas()
    fill(im, lambda x, y: (x - 6) ** 2 + (y - 8) ** 2 <= 22 or (x >= 9 and x <= 12 and 8 <= y <= 12 - (x - 9) // 2),
         ramp((218, 182, 74)), light=(1, -1), seed=19)
    put(im, 12, 12, (130, 100, 30)); put(im, 11, 13, (130, 100, 30))   # the hook's point
    return outline_dark(im)


def hoardmaw_coin_scale():
    im = canvas()
    fill(im, lambda x, y: (x - 8) ** 2 + (y - 8) ** 2 <= 30, ramp((70, 160, 116)), seed=20)
    fill(im, lambda x, y: (x - 8) ** 2 + (y - 8) ** 2 <= 9, ramp((236, 192, 76)), seed=21)
    put(im, 8, 8, (120, 90, 20)); put(im, 7, 8, (120, 90, 20))          # the coin's square hole
    return outline_dark(im)


def marble_scale():
    im = canvas()
    fill(im, lambda x, y: abs(x - 8) + abs(y - 8) * 1.3 <= 7, ramp((220, 216, 206)), seed=22)
    line(im, [(4, 9), (7, 7), (9, 8), (12, 6)], (130, 126, 140))       # grey vein
    return outline_dark(im)


def stone_snake_lock():
    im = canvas()
    pts = [(3 + i, round(8 + math.sin(i * 0.9) * 3)) for i in range(10)]
    for x, y in pts:
        for dy in (-1, 0, 1):
            put(im, x, y + dy, (160, 156, 140) if dy else (190, 186, 170))
    fill(im, lambda x, y: (x - 13) ** 2 + (y - pts[-1][1]) ** 2 <= 4, ramp((160, 156, 140)), seed=23)
    put(im, 14, pts[-1][1] - 1, (100, 230, 150))                        # a living eye
    return outline_dark(im)


def mismane_pelt():
    im = canvas()
    fill(im, lambda x, y: 2 <= x <= 13 and 4 <= y <= 13 and not (y > 11 and x % 4 == 0), ramp((180, 128, 74)), seed=24)
    fill(im, lambda x, y: 2 <= x <= 13 and 2 <= y <= 5, ramp((140, 50, 40)), seed=25)   # the dusk-red mane edge
    return outline_dark(im)


def ram_horn():
    im = canvas()
    for i in range(24):
        a = i * 0.32
        r = 6 - i * 0.2
        x, y = 8 + math.cos(a) * r, 8 + math.sin(a) * r
        for dx in (0, 1):
            put(im, round(x) + dx, round(y), (170, 150, 112) if i % 3 else (120, 104, 76))
    return outline_dark(im)


def serpent_tail_fang():
    im = canvas()
    fill(im, lambda x, y: 6 <= x <= 10 and 2 <= y <= 14 - abs(x - 8) * 0, ramp((76, 98, 56)), seed=26)
    fill(im, lambda x, y: 7 <= x <= 9 and 9 <= y <= 15 - abs(x - 8) * 2, ramp((236, 230, 214)), seed=27)
    put(im, 8, 4, (255, 210, 70))
    return outline_dark(im)


def chain_mane_link():
    im = canvas()
    for cx, cy in ((5, 6), (10, 10)):
        for a in range(0, 360, 20):
            r = math.radians(a)
            put(im, round(cx + math.cos(r) * 3.5), round(cy + math.sin(r) * 2.4), (150, 148, 154))
            put(im, round(cx + math.cos(r) * 2.6), round(cy + math.sin(r) * 1.6), (96, 94, 100))
    return outline_dark(im)


def three_fang():
    im = canvas()
    for k, (x, c) in enumerate(((4, (255, 140, 60)), (8, (190, 236, 255)), (12, (160, 220, 80)))):
        fill(im, lambda xx, y, x=x: abs(xx - x) <= max(0, (13 - y) * 0.25) and 3 <= y <= 13, ramp((232, 226, 210)), seed=28 + k)
        put(im, x, 4, c); put(im, x, 5, c)                              # each fang's element at the root
    return outline_dark(im)


# ---------------------------------------------------------------- tools and trophies

def binding_talisman():
    im = canvas()
    fill(im, lambda x, y: 4 <= x <= 11 and 1 <= y <= 14, ramp((236, 214, 132)), seed=30)
    for y in range(3, 13):
        put(im, 7 + (y % 3 == 0), y, (40, 140, 220))                   # the System's sigil, top to bottom
    for x in (5, 10):
        put(im, x, 5, (40, 140, 220)); put(im, x, 10, (40, 140, 220))
    line(im, [(4, 1), (11, 1)], (170, 40, 40))                          # a red binding cord
    return outline_dark(im, (100, 78, 30))


def bronze_quill_arrow():
    im = canvas()
    line(im, [(3, 12), (12, 3)], (120, 96, 66))                         # shaft
    for x, y in ((12, 3), (13, 2), (13, 3), (12, 2), (14, 1), (11, 3), (12, 4)):
        put(im, x, y, (214, 150, 76))                                   # bronze head
    for x, y in ((2, 12), (3, 13), (2, 13), (1, 13), (2, 14), (4, 13), (3, 14)):
        put(im, x, y, (100, 118, 118))                                  # ash-teal fletching
    return outline_dark(im)


def widows_mask():
    im = canvas()
    fill(im, lambda x, y: (x - 8) ** 2 / 36 + (y - 8) ** 2 / 30 <= 1, ramp((246, 242, 232)), seed=31)
    for x in (5, 6, 10, 11):
        put(im, x, 7, (40, 36, 40))                                     # eye slits
    line(im, [(8, 2), (7, 5), (9, 8), (8, 11)], (80, 76, 80))           # the crack
    return outline_dark(im, (120, 110, 100))


def mismane_mantle():
    im = canvas()
    fill(im, lambda x, y: 3 <= y <= 14 and abs(x - 8) <= 2 + (y - 3) * 0.45, ramp((170, 120, 70)), seed=32)
    fill(im, lambda x, y: 2 <= y <= 5 and abs(x - 8) <= 5, ramp((140, 50, 40)), seed=33)   # mane collar
    put(im, 8, 5, (255, 200, 60))                                       # clasp
    return outline_dark(im)


def thricemaw_collar():
    im = canvas()
    for a in range(0, 360, 12):
        r = math.radians(a)
        x, y = 8 + math.cos(r) * 5.5, 8 + math.sin(r) * 5.0
        put(im, round(x), round(y), (150, 148, 154) if (a // 12) % 2 else (100, 98, 104))
    for x, y, c in ((5, 13, (255, 140, 60)), (8, 14, (190, 236, 255)), (11, 13, (160, 220, 80))):
        fill(im, lambda xx, yy, x=x, y=y: (xx - x) ** 2 + (yy - y) ** 2 <= 1.5, ramp(c), seed=x)   # three gems
    return outline_dark(im)


ICONS = [tarnmare_mane, river_stone_hoof, grave_wrap, talisman_scrap, bronze_quill, snatchwing_feather,
         onestilt_plume, bone_beak, hookwing_feather, hooked_beak, hoardmaw_coin_scale, marble_scale,
         stone_snake_lock, mismane_pelt, ram_horn, serpent_tail_fang, chain_mane_link, three_fang,
         binding_talisman, bronze_quill_arrow, widows_mask, mismane_mantle, thricemaw_collar]


def arrow_entity():
    """Vanilla arrow texture layout (32x32): the side view in the 16x5 strip at the top, the tail cross in the
    5x5 square below it."""
    im = Image.new("RGBA", (32, 32), (0, 0, 0, 0))
    for x in range(1, 13):
        put(im, x, 2, (120, 96, 66))                                    # shaft
    for x in range(0, 4):
        put(im, x, 1, (100, 118, 118)); put(im, x, 3, (100, 118, 118))  # fletching
        put(im, x, 0 if x < 2 else 1, (86, 104, 104)); put(im, x, 4 if x < 2 else 3, (86, 104, 104))
    for x, y in ((13, 1), (13, 2), (13, 3), (14, 2), (15, 2), (14, 1), (14, 3)):
        put(im, x, y, (214, 150, 76))                                   # bronze head
    for i in range(5):
        put(im, i, 7, (100, 118, 118)); put(im, 2, 5 + i, (100, 118, 118))
    put(im, 2, 7, (120, 96, 66))
    return im


def main():
    for fn in ICONS:
        save(fn(), ITEM / f"{fn.__name__}.png")
    save(arrow_entity(), PROJ / "bronze_quill_arrow.png")
    print(f"{len(ICONS)} icons, 1 arrow texture")


if __name__ == "__main__":
    main()
