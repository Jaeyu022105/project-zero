"""Blocks, monster parts and data of the third four den gates (DESIGN-DOCUMENT §9f): the Lost Line, the Cold Foundry,
the Ledger Court and the Watching Stage.

Usage from the repo root:  python tools/textures/den_blocks_3.py
Shares its drawing and json helpers with den_blocks.py and den_blocks_2.py; re-running it changes nothing else.
"""
import json
import math
import random

from PIL import Image

import den_blocks as B
from den_blocks import A, D, P, add_tag, atk, box, canvas, cells, dump, field, icon, model, put, ramp, recipe, save
from den_blocks_2 import TURN, ashlar, facing, flat, held, spun


def clamp(k): return max(0, min(4, int(k)))


def fill(im, c):
    """c(x, y) -> colour or (colour, alpha) or None."""
    for y in range(16):
        for x in range(16):
            v = c(x, y)
            if v is None: continue
            put(im, x, y, v[0], v[1]) if isinstance(v[0], tuple) else put(im, x, y, v)


def dots(im, col, pts):
    for x, y in pts: put(im, x, y, col)


# ---------------------------------------------------------------- the Lost Line

def stained_tile():
    """Station tiles nobody has washed for years: glaze, brown runs from the joints, one tile gone."""
    im, n = canvas(), field(61, 4)
    pal = ramp((196, 194, 172), lo=0.6, hi=1.2)
    for y in range(16):
        row, yy = y // 4, y % 4
        for x in range(16):
            xx = (x + (4 if row % 2 else 0)) % 8
            k = 4 if yy == 0 and xx < 6 else 3 if xx == 0 else 2 if n(x, y) > 0.35 else 1
            c = pal[k] if yy < 3 and xx < 7 else (98, 92, 78)
            if (x, row) in ((9, 2), (10, 2), (11, 2), (12, 2), (13, 2), (14, 2)) and yy < 3 and row == 2 and xx < 7: c = (92, 84, 74) if (x * 5 + y * 3) % 4 else (72, 66, 60)
            put(im, x, y, c)
    for x, y0, h in ((3, 3, 6), (4, 3, 3), (13, 0, 5), (7, 11, 5), (8, 11, 3)):
        for y in range(y0, min(16, y0 + h)): put(im, x, y, B.mix(im.getpixel((x, y))[:3], (112, 74, 40), 0.62 - 0.06 * (y - y0)))
    save("stained_tile", im)


def platform_concrete():
    """A cast platform slab: pebbles in cement, worn smooth in the middle, a crack that has been walked on."""
    im, n, r = canvas(), field(62, 8), random.Random(62)
    pal = ramp((116, 112, 108))
    fill(im, lambda x, y: pal[0 if x == 15 or y == 15 else 4 if x == 0 or y == 0 else 3 if n(x, y) > 0.6 else 2])
    for _ in range(26):
        x, y = r.randrange(1, 15), r.randrange(1, 15)
        put(im, x, y, r.choice(((146, 138, 126), (92, 90, 92), (134, 118, 104), (156, 152, 146))))
    for x, y in ((3, 1), (4, 2), (4, 3), (5, 4), (6, 5), (6, 6), (7, 7), (9, 7), (10, 8), (8, 7), (10, 9), (11, 10)): put(im, x, y, pal[0])
    save("platform_concrete", im)


def tube_lamp():
    im = canvas()
    fr = ramp((120, 126, 130))

    def c(x, y):
        if x in (0, 15) or y in (0, 15): return fr[4 if x == 0 or y == 0 else 0]
        for cy in (4.5, 10.5):
            d = abs(y - cy)
            if d < 1: return (70, 66, 60) if x in (1, 14) else (246, 255, 248)
            if d < 2: return (188, 226, 212) if 1 < x < 14 else fr[1]
        return fr[2] if (x * 3 + y) % 7 else fr[3]
    fill(im, c)
    save("tube_lamp", im)


def ghost_rail():
    """Seen from above: two bright rails on rotten sleepers over ballast."""
    r, at = random.Random(64), cells(64, 26)
    tone = [r.choice((0, 1, 1, 2, 2, 3)) for _ in range(26)]
    stone, wood, steel = ramp((96, 88, 84)), ramp((92, 66, 46)), ramp((166, 172, 178))
    for lit in (False, True):
        im = canvas()

        def c(x, y):
            i, d1, d2 = at(x, y)
            col = stone[0] if d2 - d1 < 0.8 else stone[clamp(tone[i] + (1 if at(x, y - 1)[0] != i else 0))]
            if y % 8 in (2, 3, 4) and 0 < x < 15: col = wood[3 if y % 8 == 2 else 1 if y % 8 == 4 else 2 if (x * 7 + y) % 5 else 1]
            if x in (2, 3, 12, 13): col = ((170, 255, 226), (96, 230, 196))[x % 2] if lit else steel[4 if x % 2 == 0 else 2]
            if x in (1, 4, 11, 14) and lit: col = B.mix(col, (60, 190, 160), 0.5)
            elif x in (4, 14): col = tuple(v // 2 for v in col)
            return col
        fill(im, c)
        save("ghost_rail_lit" if lit else "ghost_rail", im)


def signal_lamp():
    im, pal = canvas(), ramp((54, 60, 66))
    n = field(65, 4)
    fill(im, lambda x, y: pal[4 if x % 8 == 0 or y == 0 else 0 if x % 8 == 7 or y == 15 else 3 if n(x, y) > 0.6 else 2])
    for y in range(0, 16, 4): put(im, 3, y, (196, 160, 60)); put(im, 4, y + 1, (196, 160, 60)); put(im, 5, y + 2, (196, 160, 60))
    save("signal_lamp", im)
    for name, a in (("signal_lamp_go", ((236, 255, 226), (110, 240, 130), (34, 140, 72))), ("signal_lamp_stop", ((255, 226, 206), (255, 70, 50), (156, 20, 26)))):
        im = canvas()
        fill(im, lambda x, y: a[0] if math.hypot(x - 6, y - 6) < 2.6 else a[1] if math.hypot(x - 7.5, y - 7.5) < 6 else a[2])
        if name.endswith("stop"):                                                     # a cracked lens
            for x, y in ((9, 2), (9, 3), (10, 4), (9, 5), (10, 6), (11, 7), (8, 6), (7, 7), (12, 8), (11, 9), (11, 10)): put(im, x, y, (110, 12, 20))
        save(name, im)


def hanging_strap():
    im = canvas()
    st, ri = ramp((150, 140, 116)), ramp((222, 220, 206))
    for y in range(8):
        for x in range(8): put(im, x, y, st[4 if x == 0 else 1 if x == 7 else 2 if (x + y) % 3 else 3])
        for x in range(8, 16): put(im, x, y, ri[4 if y in (0, 4) else 1 if y in (3, 7) else 3])
    for y in range(8, 16):
        for x in range(16): put(im, x, y, ramp((132, 138, 142))[4 if y == 8 else 0 if y == 15 else 2 + (x % 5 == 0)])
    save("hanging_strap", im)


def route_map():
    """A line map with too many stations, and one circled in red."""
    im = canvas()
    fr = ramp((84, 96, 104))
    fill(im, lambda x, y: fr[4 if y == 0 or x == 0 else 0 if x == 15 or y == 15 else 2] if x in (0, 15) or y in (0, 15) else (214, 210, 190) if (x * 3 + y * 5) % 9 else (198, 192, 170))
    for x in range(1, 15): put(im, x, 5, (52, 142, 92))
    for y in range(5, 13): put(im, 4, y, (52, 142, 92) if y < 6 else (56, 96, 178))
    for x in range(4, 13): put(im, x, 12, (56, 96, 178))
    for i in range(7): put(im, 7 + i, 5 + i, (206, 132, 44))
    for x, y in ((2, 5), (7, 5), (12, 5), (4, 9), (8, 12), (10, 8), (12, 12)): put(im, x, y, (34, 34, 40))
    for x, y in ((9, 7), (10, 7), (11, 7), (9, 8), (11, 8), (9, 9), (10, 9), (11, 9)): put(im, x, y, (206, 32, 36))
    for x, y in ((2, 13), (3, 14), (13, 2), (14, 3), (13, 3)): put(im, x, y, (142, 120, 84))
    save("route_map", im)


def hollow_carriage():
    im, n = canvas(), field(66, 4)
    pal = ramp((92, 112, 108))
    fill(im, lambda x, y: (142, 58, 44) if y in (10, 11) and n(x, y) > 0.3 else (110, 78, 54) if n(x, y) > 0.78 else pal[4 if y == 0 else 0 if y == 15 or x % 8 == 7 else 3 if x % 8 == 0 else 2])
    save("hollow_carriage", im)
    im = canvas()                                                                    # windows with somebody behind them
    fill(im, lambda x, y: (28, 34, 36) if x in (0, 15) or y in (0, 15) else (206, 255, 232) if y < 4 else (150, 238, 206))
    for cx, h in ((4, 6), (9, 8), (13, 5)):
        for y in range(15 - h, 15):
            for x in range(16):
                if math.hypot(x - cx, (y - (16 - h))) < 1.8 or (y > 17 - h and abs(x - cx) < 2.4): put(im, x, y, (44, 92, 84))
    save("hollow_carriage_window", im)


# ---------------------------------------------------------------- the Cold Foundry

def soot_brick():
    im, n = canvas(), field(71, 8)
    pal = ramp((108, 70, 60))
    ashlar(im, pal, 71, [(0, 3, [5, 13]), (4, 7, [1, 9]), (8, 11, [5, 13]), (12, 15, [1, 9])])
    for y in range(16):                                                               # soot climbs from below, embers stay in two joints
        for x in range(16):
            put(im, x, y, B.mix(im.getpixel((x, y))[:3], (26, 24, 28), 0.25 + 0.45 * n(x, y)))
    for x, y in ((7, 3), (8, 3), (2, 11)): put(im, x, y, (150, 74, 44))
    save("soot_brick", im)


def cast_plate():
    """Cast iron floor with raised studs in a lozenge pattern and a bolt in each corner."""
    im, n = canvas(), field(72, 4)
    pal = ramp((92, 94, 104))

    def c(x, y):
        if x == 0 or y == 0: return pal[4]
        if x == 15 or y == 15: return pal[0]
        a, b = (x + y) % 6, (x - y) % 6
        k = 4 if a == 0 and b in (0, 1, 2) else 3 if b == 0 and a in (3, 4) else 0 if a == 1 and b in (1, 2, 3) else 2
        return pal[k if k != 2 or n(x, y) < 0.7 else 1]
    fill(im, c)
    for x, y in ((2, 2), (13, 2), (2, 13), (13, 13)):
        put(im, x, y, (176, 176, 184)); put(im, x + 1, y, pal[1]); put(im, x, y + 1, pal[1]); put(im, x + 1, y + 1, pal[0])
    save("cast_plate", im)


def vat_lamp():
    """Molten metal behind an iron grille."""
    im, n = canvas(), field(73, 4)

    def c(x, y):
        bar = x % 5 == 0 or y in (0, 7, 8, 15)
        if bar: return (58, 52, 56) if (x % 5 == 0 and y not in (7, 8)) else (86, 76, 76) if y in (0, 7) else (40, 34, 38)
        v = n(x, y) + 0.25 * math.sin(x * 0.9 + y * 0.6)
        return (255, 246, 190) if v > 0.8 else (255, 196, 84) if v > 0.5 else (248, 132, 36) if v > 0.25 else (206, 74, 24)
    fill(im, c)
    save("vat_lamp", im)


def steam_vent():
    im = canvas()
    pal = ramp((104, 98, 92))

    def c(x, y):
        d = math.hypot(x - 7.5, y - 7.5)
        if x in (0, 15) or y in (0, 15): return pal[4 if x == 0 or y == 0 else 0]
        if d < 5.6: return (18, 16, 20) if (x % 3 != 1) else pal[3 if y < 8 else 2]
        if d < 6.8: return pal[4 if x + y < 14 else 1]
        return pal[2] if (x + y) % 5 else pal[1]
    fill(im, c)
    dots(im, (178, 84, 44), [(1, 6), (2, 7), (1, 8), (13, 13), (12, 14), (13, 2)])
    save("steam_vent", im)


def quench():
    im = canvas()                                                                     # banded staves of the trough
    pal = ramp((112, 80, 56))
    fill(im, lambda x, y: ramp((108, 110, 118))[3 if y % 8 == 2 else 1] if y % 8 in (2, 3) else pal[0 if x % 4 == 3 else 4 if x % 4 == 0 else 2 if (x * 3 + y) % 4 else 1])
    save("quench_trough", im)
    im, n = canvas(), field(75, 4)
    fill(im, lambda x, y: ((178, 226, 232), 225) if n(x, y) > 0.72 else ((74, 138, 164), 215) if n(x, y) > 0.35 else ((44, 96, 128), 215))
    save("quench_water", im)


def temper_anvil():
    for hot in (False, True):
        im, n = canvas(), field(76, 4)
        pal = [(96, 30, 22), (178, 54, 26), (238, 112, 36), (255, 172, 72), (255, 236, 168)] if hot else ramp((70, 74, 88))
        fill(im, lambda x, y: pal[4 if y == 0 or x == 0 else 0 if y == 15 or x == 15 else 3 if n(x, y) > 0.62 else 1 if n(x, y) < 0.22 else 2])
        dots(im, pal[4], [(4, 5), (5, 5), (9, 10), (10, 10), (12, 4)]); dots(im, pal[0], [(4, 6), (5, 6), (9, 11), (10, 11), (12, 5)])
        if hot:                                                                       # scale flakes off while it is hot
            for x, y in ((3, 9), (4, 9), (4, 10), (7, 3), (8, 3), (12, 8), (12, 9), (13, 9), (6, 13), (7, 13)): put(im, x, y, (74, 40, 40))
        save("temper_anvil_hot" if hot else "temper_anvil", im)


def blade_rack():
    """Left half steel, right half oak and leather."""
    im = canvas()
    st, wd = ramp((156, 162, 176)), ramp((104, 70, 44))
    fill(im, lambda x, y: st[(4, 3, 2, 1)[x % 4]] if x < 8 and (x * y) % 11 else (150, 84, 52) if x < 8 else wd[4 if x % 4 == 0 else 1 if x % 4 == 3 else 2 + (y % 5 == 0)])
    save("blade_rack", im)


def hung_blade():
    im = canvas()
    st = ramp((168, 172, 184))
    for y in range(16):
        for x in range(16):
            put(im, x, y, st[(4, 3, 3, 2, 1, 4, 2, 1)[x % 8]] if y < 11 else (74, 60, 60) if (x + y) % 3 else (118, 94, 78))
    dots(im, (190, 92, 54), [(2, 3), (3, 4), (3, 6), (9, 2), (12, 7), (11, 8)])
    save("hung_blade", im)


# ---------------------------------------------------------------- the Ledger Court

def court_lacquer():
    """Red lacquered timber under a painted green and blue beam end."""
    im, n = canvas(), field(81, 4)
    pal = ramp((142, 38, 34))

    def c(x, y):
        if y < 5:
            if y in (0, 4): return (24, 58, 54) if y == 4 else (92, 168, 138)
            u = (x % 8) - 3.5
            d = math.hypot(u, (y - 2) * 1.5)
            return (246, 226, 172) if d < 0.9 else (214, 84, 62) if d < 2.1 else (44, 92, 152) if d < 3.2 else (52, 128, 104)
        return pal[4 if x % 8 == 1 else 0 if x % 8 == 7 else 3 if n(x, y) > 0.68 else 2 if x % 8 < 5 else 1]
    fill(im, c)
    save("court_lacquer", im)


def court_lattice():
    """A papered window: dark wooden lattice, lit from the other side."""
    im, n = canvas(), field(82, 4)

    def c(x, y):
        fr = x in (0, 15) or y in (0, 15)
        bar = x in (4, 8, 12) or y in (4, 11) or (4 < y < 11 and y in (7, 8))
        if fr: return (92, 48, 34) if x == 0 or y == 0 else (52, 26, 22)
        if bar: return (108, 62, 42) if (x + y) % 6 else (132, 80, 52)
        return (246, 226, 180) if n(x, y) > 0.45 else (232, 204, 150)
    fill(im, c)
    save("court_lattice", im)


def court_flag():
    """Blue-black flagstones cut to a pattern of interlocked tortoise cells."""
    im, n = canvas(), field(83, 4)
    pal = ramp((66, 76, 92))
    for y in range(16):
        for x in range(16):
            best = sorted(((max(abs(dx), abs(dx) * 0.5 + abs(dy) * 0.87), i, dy) for i, (cx, cy) in enumerate(((4, 4), (12, 12), (12, 4), (4, 12)))
                           for dx, dy in [(((x + .5 - cx - (4 if cy == 12 else 0)) + 8) % 16 - 8, (y + .5 - cy + 8) % 16 - 8)]))
            m, i, dy = best[0]
            put(im, x, y, pal[0] if best[1][0] - m < 0.7 else pal[4] if best[1][0] - m < 1.5 and dy < 0 else pal[clamp(2 + (n(x, y) > 0.6) - (i % 2))])
    save("court_flag", im)


def hanji_lantern():
    im, n = canvas(), field(84, 8)

    def c(x, y):
        if y in (0, 15): return (40, 26, 24)
        if y in (1, 14): return (196, 48, 38)
        if x % 5 == 0: return (178, 96, 48)
        d = math.hypot(x - 7.5, (y - 7.5) * 0.9)
        return (255, 248, 214) if d < 3.4 else (255, 224, 150) if d < 6 + n(x, y) else (246, 178, 92)
    fill(im, c)
    for y in range(5, 11):                                                            # a red comma-swirl seal on the paper
        for x in range(5, 11):
            d = math.hypot(x - 7.5, y - 7.5)
            if d < 3: put(im, x, y, (190, 44, 36) if (y < 8) ^ (math.hypot(x - 6.3, y - 7.5) < 1.3) ^ (math.hypot(x - 8.7, y - 7.5) < 1.3) else (54, 72, 118))
    save("hanji_lantern", im)


def name_bell():
    im, n = canvas(), field(85, 4)
    pal = ramp((88, 118, 96))
    br = ramp((150, 116, 62))

    def c(x, y):
        if y in (3, 4, 12, 13): return br[4 if y in (3, 12) else 1] if x % 4 else br[2]
        if 5 < y < 11 and math.hypot((x % 8) - 3.5, y - 8) < 2.3: return br[4 if (x % 8) + y < 11 else 2]
        return pal[4 if y == 0 else 0 if y == 15 else 3 if n(x, y) > 0.6 else 2 if n(x, y) > 0.25 else 1]
    fill(im, c)
    save("name_bell", im)


def ledger_desk():
    """Top half: an open ledger and its rows of names. Bottom half: black lacquer with gilt corners."""
    im = canvas()
    for y in range(8):
        for x in range(16):
            c = (236, 224, 190) if x not in (7, 8) else (190, 170, 128)
            if x in (2, 4, 6, 10, 12, 14) and 0 < y < 7 and (x * 5 + y * 3) % 7: c = (52, 44, 46)
            if (x, y) in ((12, 5), (12, 6), (13, 5), (13, 6)): c = (196, 36, 34)
            put(im, x, y, c)
    n = field(86, 4)
    for y in range(8, 16):
        for x in range(16):
            c = ramp((58, 34, 36))[4 if y == 8 else 0 if y == 15 else 3 if n(x, y) > 0.62 else 2]
            if (x in (0, 1, 14, 15) and y in (9, 10, 13, 14)): c = (210, 164, 74) if (x + y) % 2 else (150, 108, 44)
            put(im, x, y, c)
    save("ledger_desk", im)


def spider_lily():
    im = canvas()
    for i in range(9): put(im, 7 + (i > 5), 15 - i, (74, 128, 70) if i % 3 else (52, 96, 56))
    cx, cy = 8, 5
    for k in range(9):
        a = math.pi * (0.02 + k * 0.12)
        for r in range(1, 8):
            x, y = cx + math.cos(a) * r, cy - math.sin(a) * r * 0.8 + (r > 5) * 1.6 * abs(math.cos(a))
            put(im, round(x), round(y), (255, 92, 78) if r > 5 else (214, 34, 44) if (k + r) % 2 else (168, 18, 36))
    for x in (3, 5, 11, 13): put(im, x, 1 + (x % 3), (255, 206, 160))
    for x, y in ((8, 5), (8, 6), (7, 5), (9, 5)): put(im, x, y, (124, 14, 30))
    save("spider_lily", im)


def name_slip():
    """Paper strips with names, hanging by threads."""
    im = canvas()
    for x0, top, h, red in ((1, 2, 10, 0), (6, 1, 13, 1), (11, 3, 9, 0)):
        for y in range(0, top): put(im, x0 + 1, y, (120, 100, 84))
        for y in range(top, top + h):
            for x in range(4):
                if y == top + h - 1 and x == 3: continue
                put(im, x0 + x, y, (240, 230, 200) if x < 3 else (204, 190, 152))
            if y > top + 1 and y < top + h - 2 and y % 3: put(im, x0 + 1, y, (186, 32, 32) if red else (56, 46, 48)); put(im, x0 + 1 + y % 2, y, (186, 32, 32) if red else (56, 46, 48))
    save("name_slip", im)


# ---------------------------------------------------------------- the Watching Stage

NIGHT = [(14, 14, 34), (22, 22, 52), (32, 32, 72), (46, 44, 96), (66, 62, 126)]


def night_stone():
    im, n, at = canvas(), field(91, 8), cells(91, 5)

    def c(x, y):
        i, d1, d2 = at(x, y)
        return NIGHT[0] if d2 - d1 < 0.7 else NIGHT[4] if d2 - d1 < 1.4 and at(x, y - 1)[0] != i else NIGHT[clamp(1 + n(x, y) * 2.4)]
    fill(im, c)
    dots(im, (236, 232, 255), [(3, 4), (12, 9), (7, 13)]); dots(im, (150, 146, 220), [(10, 3), (2, 10), (14, 14), (5, 8)])
    save("night_stone", im)


def verse_marble():
    im, n = canvas(), field(92, 4)
    pal = ramp((206, 204, 222), lo=0.66, hi=1.18)

    def c(x, y):
        if x in (0, 15) or y in (0, 15): return (206, 170, 96) if (x == 0 or y == 0) else (134, 104, 58)
        v = math.sin((x + y * 0.6) * 0.55 + 3 * n(x, y))
        return pal[1] if v > 0.93 else pal[2] if v > 0.6 else pal[3] if v > -0.5 else pal[4]
    fill(im, c)
    save("verse_marble", im)


def star_lamp():
    im = canvas()

    def c(x, y):
        dx, dy = abs(x - 7.5), abs(y - 7.5)
        if x in (0, 15) or y in (0, 15): return (212, 176, 100) if x == 0 or y == 0 else (128, 98, 52)
        s = dx * dy
        if s < 1.6 and max(dx, dy) < 7: return (255, 255, 246)
        if s < 4.5 and max(dx, dy) < 6: return (255, 236, 168)
        return (122, 116, 208) if (dx + dy) % 3 < 1.1 else (88, 82, 176)
    fill(im, c)
    save("star_lamp", im)


def sky_pane():
    im, n = canvas(), field(94, 8)
    fill(im, lambda x, y: B.mix((22, 26, 74), (74, 46, 124), n(x, y)))
    pts = [(2, 12), (5, 7), (9, 9), (12, 3), (13, 12), (9, 9)]
    for (x0, y0), (x1, y1) in zip(pts, pts[1:]):
        for k in range(13): put(im, round(x0 + (x1 - x0) * k / 12), round(y0 + (y1 - y0) * k / 12), (118, 124, 214))
    for x, y in set(pts):
        put(im, x, y, (255, 255, 255))
        for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)): put(im, x + dx, y + dy, (206, 214, 255))
    dots(im, (214, 206, 255), [(1, 3), (7, 2), (14, 7), (3, 15), (7, 14)])
    save("sky_pane", im)


def watcher_eye():
    """Twelve frames: an eye in the dark that looks about and sometimes blinks."""
    looks = [(0, 0)] * 3 + [(2, 0)] * 2 + [(2, 0)] + [(-2, 0)] * 3 + [(0, 0)] * 3
    lids = [1, 1, 1, 1, 1, 0.1, 1, 1, 1, 0.5, 0.05, 0.6]
    sheet = Image.new("RGBA", (16, 16 * len(looks)))
    n = field(95, 4)
    for f, ((lx, _), open_) in enumerate(zip(looks, lids)):
        im = canvas()

        def c(x, y):
            dx, dy = x - 7.5, y - 7.5
            lid = 4.6 * open_ * math.sqrt(max(0, 1 - (dx / 7.2) ** 2))
            if abs(dy) < lid:
                d = math.hypot(dx - lx, dy)
                return (20, 12, 34) if abs(dx - lx) < 0.9 and d < 2.8 else (255, 240, 176) if d < 2 else (244, 178, 74) if d < 3.3 else (236, 230, 246)
            if abs(dy) < lid + 1.2 and abs(dx) < 7.4: return (196, 154, 86)
            return NIGHT[clamp(1 + n(x, y) * 2.2)]
        fill(im, c)
        sheet.paste(im, (0, 16 * f))
    save("watcher_eye", sheet)
    dump(A / "textures/block/watcher_eye.png.mcmeta", {"animation": {"frametime": 9}})


def favor_plate():
    for lit in (True, False):
        im, n = canvas(), field(96, 4)

        def c(x, y):
            dx, dy = x - 7.5, y - 7.5
            d = math.hypot(dx, dy)
            if x in (0, 15) or y in (0, 15): return ((216, 180, 104) if x == 0 or y == 0 else (140, 108, 60)) if lit else ((132, 118, 108) if x == 0 or y == 0 else (78, 70, 70))
            star = d * (1 + 0.55 * abs(math.sin(2.5 * (math.atan2(dy, dx) + math.pi / 2)))) < 5.2
            if not lit and (x, y) in ((6, 3), (6, 4), (7, 5), (7, 6), (8, 7), (8, 8), (7, 9), (8, 10), (9, 11), (9, 12), (10, 8), (11, 8), (5, 9), (4, 10)): return (34, 32, 44)   # spent: cracked
            if star: return ((255, 252, 222) if d < 2.2 else (255, 222, 130)) if lit else (92, 90, 110)
            if 6.2 < d < 7.1: return (150, 152, 255) if lit else (82, 80, 104)
            return NIGHT[clamp(2 + (n(x, y) > 0.6))] if lit else (54, 52, 68)
        fill(im, c)
        save("favor_plate" if lit else "favor_plate_spent", im)


def star_cluster():
    im = canvas()
    pal = [(70, 64, 160), (122, 118, 226), (192, 196, 255), (255, 252, 226)]
    for x0, h, lean in ((4, 7, -0.25), (7, 12, 0.05), (10, 9, 0.28), (13, 5, 0.3), (2, 4, -0.3)):
        for i in range(h):
            w = 1 if i > h - 3 else 2
            x = x0 + lean * i
            for k in range(w): put(im, round(x) + k, 15 - i, pal[clamp(min(3, (i * 4) // h + (k == 0)))])
        put(im, round(x0 + lean * h), 15 - h, pal[3])
    dots(im, (255, 240, 180), [(3, 5), (12, 3), (14, 8)])
    save("star_cluster", im)


def orrery():
    im = canvas()
    br = ramp((196, 152, 78))
    for y in range(16):
        for x in range(16):
            if y < 8: c = br[4 if y % 4 == 0 else 1 if y % 4 == 3 else 2 + (x % 5 == 0)]
            elif x < 8: c = ((255, 240, 190), (255, 206, 104), (232, 140, 56))[min(2, int(math.hypot(x - 3, y - 11) / 1.8))]
            else: c = ((206, 226, 255), (112, 146, 230), (56, 72, 156))[min(2, int(math.hypot(x - 11, y - 11) / 1.8))]
            put(im, x, y, c)
    save("orrery", im)


# ---------------------------------------------------------------- monster parts (icons)

def parts():
    def dt(col, pts): return lambda im, s: [put(im, x, y, col) for x, y in pts]
    icon("torn_ticket", lambda x, y: 2 <= x <= 13 and 5 + (x - 7) * -0.2 <= y <= 11 + (x - 7) * -0.2 and not (x > 11 and (x + y) % 2) and math.hypot(x - 5, y - 8.4) > 1.2, (214, 192, 138),
         dt((172, 58, 44), [(8, 7), (9, 7), (10, 7), (8, 9), (9, 9), (7, 9), (10, 8)]))
    icon("conductor_lamp", lambda x, y: (abs(x - 7.5) < 3.8 and 6 <= y <= 12) or (abs(x - 7.5) < 2.6 and y in (4, 5)) or (abs(x - 7.5) < 4.6 and 13 <= y <= 14) or (2.9 < math.hypot(x - 7.5, y - 4.4) < 4.1 and y < 4), (84, 104, 102),
         lambda im, s: [put(im, x, y, (236, 255, 244) if math.hypot(x - 7.5, y - 9) < 1.6 else (122, 240, 204)) for x, y in s if math.hypot(x - 7.5, y - 9) < 2.9])
    icon("spoiled_blade", lambda x, y: (abs((x - 2) - (13 - y)) < 1.7 + (0.8 if y % 4 == 1 else 0) and 1 < y < 11) or (abs((x - 2) - (13 - y)) < 1 and y >= 11) or (abs((x - 4.5) + (y - 10.5) * -1) < 1 and 8 <= y <= 12 and 1 < x < 8), (134, 128, 134),
         dt((206, 104, 54), [(8, 6), (9, 6), (10, 4), (7, 8), (12, 3)]))
    icon("master_hammerhead", lambda x, y: 2 <= x <= 13 and 4 <= y <= 11 and not (x in (6, 7, 8, 9) and y in (4, 11)) or (7 <= x <= 8 and 11 < y < 14), (92, 88, 100),
         lambda im, s: ([put(im, x, y, (255, 150, 54) if (x + y) % 3 else (255, 220, 130)) for x in (2, 3) for y in range(5, 11)], [put(im, x, y, (226, 180, 88)) for x, y in ((6, 6), (9, 6), (6, 9), (9, 9), (7, 7), (8, 8), (7, 8), (8, 7))]))
    icon("reaper_tassel", lambda x, y: (math.hypot(x - 7.5, y - 4) < 2.6) or (6 <= x <= 9 and y == 7) or (5 <= x <= 10 and 8 <= y <= 14 and not (y > 12 and x % 2)), (52, 48, 60),
         lambda im, s: ([put(im, x, y, (110, 176, 214)) for x, y in ((7, 3), (8, 3), (7, 4), (8, 4), (8, 5))], [put(im, x, 7, (206, 160, 74)) for x in range(6, 10)]))
    icon("judges_brush", lambda x, y: (abs(x + y - 16) < 1.3 and 1 < y < 10) or (abs(x + y - 15.5) < 2.6 - (y - 9) * 0.3 and 9 <= y <= 14 and x < 8), (150, 44, 38),
         lambda im, s: ([put(im, x, y, (30, 28, 38)) for x, y in s if y >= 10 and x < 7], [put(im, x, y, (220, 176, 90)) for x, y in s if 14 <= x + y <= 17 and y == 9], [put(im, 2, 14, (190, 30, 34))]))
    icon("star_thread", lambda x, y: 2.6 < math.hypot(x - 7, y - 8) < 5.6 and (int(math.hypot(x - 7, y - 8) * 2) % 3 or x > 7) or (11 <= x <= 14 and 2 <= y <= 4 and x + y > 13), (128, 126, 226),
         dt((255, 252, 224), [(3, 5), (9, 3), (12, 9), (5, 12), (13, 3), (10, 12)]))
    icon("fallen_crown", lambda x, y: (2 <= x <= 13 and 9 <= y <= 12) or (y < 9 and any(abs(x - c) < (y - t) * 0.42 + 0.4 and y >= t for c, t in ((2.5, 5), (7.5, 1.6), (12.5, 5)))) and 2 <= x <= 13, (224, 184, 98),
         dt((160, 162, 255), [(7, 5), (8, 5), (7, 6), (8, 6), (4, 10), (7, 10), (8, 10), (11, 10), (3, 7), (12, 7)]))


# ---------------------------------------------------------------- models

CUBES = {"stained_tile": "Stained Tile", "platform_concrete": "Platform Concrete", "tube_lamp": "Tube Lamp", "soot_brick": "Soot Brick", "cast_plate": "Cast Plate",
         "vat_lamp": "Vat Lamp", "court_lacquer": "Court Lacquer", "court_lattice": "Court Lattice", "court_flag": "Court Flagstone", "hanji_lantern": "Hanji Lantern",
         "night_stone": "Night Stone", "verse_marble": "Verse Marble", "star_lamp": "Star Lamp", "sky_pane": "Sky Pane", "watcher_eye": "Watcher's Eye"}
SHAPED = {"ghost_rail": "Ghost Rail", "signal_lamp": "Signal Lamp", "hanging_strap": "Hanging Strap", "route_map": "Route Map", "hollow_carriage": "Hollow Carriage",
          "steam_vent": "Steam Vent", "quench_trough": "Quench Trough", "temper_anvil": "Temper Anvil", "blade_rack": "Blade Rack", "hung_blade": "Hung Blade",
          "name_bell": "Name Bell", "ledger_desk": "Ledger Desk", "spider_lily": "Red Spider Lily", "name_slip": "Name Slips",
          "favor_plate": "Favour Plate", "star_cluster": "Star Cluster", "orrery": "Orrery"}


def ref(name, y=0): return {"model": f"{P}block/{name}", **({"y": y} if y else {})}


def cross(name, spin=(0,)):
    dump(A / f"models/block/{name}.json", {"parent": "minecraft:block/cross", "render_type": "minecraft:cutout", "textures": {"cross": f"{P}block/{name}"}})
    spun(name, spin); flat(name)


def models():
    for n in CUBES:
        dump(A / f"models/block/{n}.json", {"parent": "minecraft:block/cube_all", "textures": {"all": f"{P}block/{n}"}})
        spun(n, (0, 90, 180, 270) if n in ("night_stone", "platform_concrete") else (0,))
        held(n)
    # ---- the Lost Line
    for n in ("ghost_rail", "ghost_rail_lit"):
        lit = 13 if n.endswith("lit") else None
        base = box((0, 0, 0), (16, 16, 16), "#s", uv=[0, 0, 16, 16])
        base["faces"]["up"] = {"texture": "#t", "uv": [0, 0, 16, 16]}
        rails = [box((x, 16, 0), (x + 2, 17.4, 16), "#t", "ew", [2, 0, 3, 16], light=lit) for x in (2, 12)]
        for r in rails: r["faces"]["up"] = {"texture": "#t", "uv": [2, 0, 4, 16]}
        model(n, {"t": n, "s": "platform_concrete", "particle": "ghost_rail"}, [base] + rails)
    dump(A / "blockstates/ghost_rail.json", {"variants": {f"axis={a},lit={l}": ref("ghost_rail_lit" if l == "true" else "ghost_rail", 90 if a == "x" else 0) for a in "xz" for l in ("true", "false")}})
    held("ghost_rail")
    for n in ("go", "stop"):
        hood = [box((5, y + 3.4, 3), (11, y + 4, 5.5), "#t") for y in (16.5, 22.5)]
        lens = lambda y, on: box((6, y, 4.6), (10, y + 4, 5), "#l" if on else "#t", "nsewu", [4, 4, 12, 12] if on else [1, 5, 3, 7], light=15 if on else None)
        model(f"signal_lamp_{n}", {"t": "signal_lamp", "l": f"signal_lamp_{n}", "particle": "signal_lamp"},
              [box((4, 0, 4), (12, 2, 12), "#t"), box((7, 2, 7), (9, 15, 9), "#t"), box((4.5, 15, 5), (11.5, 28, 11), "#t"), lens(16, n == "go"), lens(22, n == "stop")] + hood)
    dump(A / "blockstates/signal_lamp.json", {"variants": {f"facing={f},stop={s}": ref("signal_lamp_stop" if s == "true" else "signal_lamp_go", y) for f, y in TURN.items() for s in ("true", "false")}})
    held("signal_lamp", "signal_lamp_go")
    strap = []
    for z in (2.5, 7.5, 12.5):
        strap += [box((7.6, 6, z - 0.6), (8.4, 14, z + 0.6), "#t", uv=[0, 0, 7, 7]), box((7.5, 5, z - 1.6), (8.5, 6, z + 1.6), "#t", uv=[9, 0, 15, 2]), box((7.5, 1, z - 1.6), (8.5, 2, z + 1.6), "#t", uv=[9, 0, 15, 2]),
                  box((7.5, 2, z - 2.4), (8.5, 5, z - 1.4), "#t", uv=[9, 4, 11, 7]), box((7.5, 2, z + 1.4), (8.5, 5, z + 2.4), "#t", uv=[9, 4, 11, 7])]
    model("hanging_strap", {"t": "hanging_strap", "particle": "hanging_strap"}, [box((7.2, 13.4, 0), (8.8, 15, 16), "#t", uv=[0, 8, 16, 11]), box((7.4, 15, 7.4), (8.6, 16, 8.6), "#t", uv=[0, 8, 2, 10])] + strap)
    spun("hanging_strap", (0, 90)); held("hanging_strap")
    dump(A / "models/block/route_map.json", {"parent": "minecraft:block/orientable", "textures": {"front": f"{P}block/route_map", "side": f"{P}block/stained_tile", "top": f"{P}block/stained_tile"}})
    facing("route_map"); held("route_map")
    # The carriage: nose to the north, sixteen pixels wide; the ghost train draws it four times as large.
    win = lambda z0, z1: [box((x, 7, z0), (x + 0.3, 11.6, z1), "#w", "ew", [0, 1, 16, 15], light=14) for x in (1.3, 14.4)]
    model("hollow_carriage", {"t": "hollow_carriage", "w": "hollow_carriage_window", "l": "conductor_glow", "particle": "hollow_carriage"}, [
        box((1.5, 2, -13), (14.5, 13, 29), "#t"), box((2.5, 13, -12), (13.5, 14.2, 28), "#t"), box((5, 14.2, -4), (11, 15.2, 4), "#t"), box((5, 14.2, 14), (11, 15.2, 22), "#t"),
        box((2.5, 3, -14.4), (13.5, 11.8, -13), "#t"), box((3.4, 7, -14.7), (7.4, 11, -14.4), "#w", "n", [0, 0, 8, 16], light=14), box((8.6, 7, -14.7), (12.6, 11, -14.4), "#w", "n", [8, 0, 16, 16], light=14),
        box((3.4, 3.6, -15), (5.6, 5.8, -14.4), "#l", "nsewud", [0, 0, 16, 16], light=15), box((10.4, 3.6, -15), (12.6, 5.8, -14.4), "#l", "nsewud", [0, 0, 16, 16], light=15),
        box((3, 0, -10), (13, 2, -4), "#t"), box((3, 0, 20), (13, 2, 26), "#t"), box((4, 12, -14.8), (12, 13, -14), "#w", "n", [1, 1, 15, 3], light=14)]
        + win(-11, -5) + win(-3, 3) + win(5, 11) + win(13, 19) + win(21, 27))
    facing("hollow_carriage")
    dump(A / "models/item/hollow_carriage.json", {"parent": f"{P}block/hollow_carriage", "display": {
        "gui": {"rotation": [30, 225, 0], "translation": [0, 0, 0], "scale": [0.36, 0.36, 0.36]}, "fixed": {"scale": [0.36, 0.36, 0.36]}, "ground": {"translation": [0, 2, 0], "scale": [0.2, 0.2, 0.2]},
        "thirdperson_righthand": {"rotation": [75, 45, 0], "translation": [0, 2, 0], "scale": [0.24, 0.24, 0.24]}, "firstperson_righthand": {"rotation": [0, 45, 0], "scale": [0.24, 0.24, 0.24]}}})
    # ---- the Cold Foundry
    dump(A / "models/block/steam_vent.json", {"parent": "minecraft:block/cube_bottom_top", "textures": {"top": f"{P}block/steam_vent", "side": f"{P}block/cast_plate", "bottom": f"{P}block/cast_plate"}})
    spun("steam_vent", (0,)); held("steam_vent")
    model("quench_trough", {"t": "quench_trough", "w": "quench_water", "particle": "quench_trough"}, [
        box((1, 0, 1), (15, 2, 15), "#t"), box((0, 1, 0), (16, 11, 2), "#t"), box((0, 1, 14), (16, 11, 16), "#t"), box((0, 1, 2), (2, 11, 14), "#t"), box((14, 1, 2), (16, 11, 14), "#t"),
        box((2, 9, 2), (14, 9, 14), "#w", "u", [2, 2, 14, 14])], "minecraft:translucent")
    spun("quench_trough", (0,)); held("quench_trough")
    for n in ("temper_anvil", "temper_anvil_hot"):
        h = 12 if n.endswith("hot") else None
        model(n, {"t": n, "b": "temper_anvil", "particle": "temper_anvil"}, [
            box((2, 0, 1), (14, 3, 15), "#b"), box((4, 3, 3), (12, 5, 13), "#b"), box((5.5, 5, 5), (10.5, 9, 11), "#b"), box((3.5, 9, 0), (12.5, 15, 13), "#t", light=h),
            box((5, 10, 13), (11, 15, 16), "#t", light=h), box((6.5, 11.5, -4), (9.5, 14.5, 0), "#t", light=h), box((7.2, 12.6, -6.5), (8.8, 14.2, -4), "#t", light=h)])
    dump(A / "blockstates/temper_anvil.json", {"variants": {f"facing={f},hot={h}": ref("temper_anvil_hot" if h == "true" else "temper_anvil", y) for f, y in TURN.items() for h in ("true", "false")}})
    held("temper_anvil", "temper_anvil_hot")
    blades = []
    for i, x in enumerate((2.5, 6, 9.5, 13)):
        top = (24, 21, 26, 20)[i]
        blades += [box((x - 0.9, 6, 7.4), (x + 0.9, top, 8.2), "#t", uv=[0, 0, 4, 12]), box((x - 0.4, top, 7.5), (x + 0.4, top + 1.6, 8.1), "#t", uv=[0, 0, 2, 2]),
                   box((x - 1.6, 5, 7), (x + 1.6, 6, 8.6), "#t", uv=[9, 0, 15, 2]), box((x - 0.4, 2, 7.4), (x + 0.4, 5, 8.2), "#t", uv=[8, 4, 10, 9])]
    model("blade_rack", {"t": "blade_rack", "particle": "blade_rack"}, [box((0, 0, 4), (16, 2, 12), "#t", uv=[8, 0, 16, 8]), box((0, 2, 9), (1.4, 16, 11), "#t", uv=[8, 0, 11, 16]), box((14.6, 2, 9), (16, 16, 11), "#t", uv=[8, 0, 11, 16]),
                                                                        box((0, 13, 8.4), (16, 14.6, 9.4), "#t", uv=[8, 0, 16, 2])] + blades)
    facing("blade_rack"); held("blade_rack")
    model("hung_blade", {"t": "hung_blade", "particle": "hung_blade"}, [box((7.6, 12, 7.6), (8.4, 16, 8.4), "#t", "nsew", [4, 11, 6, 16]), box((6.9, 9, 7.4), (9.1, 12, 8.6), "#t", uv=[0, 11, 8, 16]), box((4.8, 8, 7.2), (11.2, 9, 8.8), "#t", uv=[0, 12, 12, 14]),
                                                                        box((6.4, -5, 7.6), (9.6, 8, 8.4), "#t", uv=[0, 0, 8, 11]), box((7.2, -7.5, 7.7), (8.8, -5, 8.3), "#t", uv=[0, 0, 4, 3])])
    spun("hung_blade"); held("hung_blade")
    # ---- the Ledger Court
    posts = [box((x, 0, 7), (x + 1.6, 16, 9), "#r", uv=[1, 5, 4, 16]) for x in (0, 14.4)] + [box((-1, 15, 6.4), (17, 16.6, 9.6), "#r", uv=[0, 0, 16, 5]), box((7.4, 13.6, 7.4), (8.6, 15, 8.6), "#t", uv=[0, 3, 3, 5])]
    model("name_bell", {"t": "name_bell", "r": "court_lacquer", "particle": "name_bell"}, posts + [
        box((5, 12, 5), (11, 13.6, 11), "#t"), box((4, 4, 4), (12, 12, 12), "#t"), box((3.5, 2, 3.5), (12.5, 4, 12.5), "#t", uv=[0, 10, 16, 15])])
    dump(A / "blockstates/name_bell.json", {"variants": {f"facing={f},rung={r}": ref("name_bell", y) for f, y in TURN.items() for r in ("true", "false")}})
    held("name_bell")
    lac = [0, 8, 16, 16]
    desk = [box((-3, 7, 2), (19, 9, 14), "#t", uv=lac)] + [box((x, 0, z), (x + 2, 7, z + 2), "#t", uv=[2, 9, 6, 15]) for x in (-2, 16) for z in (3, 11)] + [box((0, 5, 3.5), (16, 7, 4.5), "#t", uv=[2, 9, 14, 12])]
    book = box((3, 9, 4.5), (13, 10, 12), "#t", uv=[4, 8, 12, 9])
    book["faces"]["up"] = {"texture": "#t", "uv": [0, 0, 16, 8], "rotation": 180}
    model("ledger_desk", {"t": "ledger_desk", "particle": "ledger_desk"}, desk + [book, box((15, 9, 8), (17, 11, 10), "#t", uv=[2, 9, 6, 13]), box((15.7, 11, 8.7), (16.3, 15, 9.3), "#t", uv=[14, 5, 15, 7])])
    facing("ledger_desk"); held("ledger_desk")
    cross("spider_lily"); cross("name_slip")
    # ---- the Watching Stage
    for n in ("favor_plate", "favor_plate_spent"):
        dump(A / f"models/block/{n}.json", {"parent": "minecraft:block/cube_bottom_top", "textures": {"top": f"{P}block/{n}", "side": f"{P}block/verse_marble", "bottom": f"{P}block/verse_marble"}})
    dump(A / "blockstates/favor_plate.json", {"variants": {"lit=true": ref("favor_plate"), "lit=false": ref("favor_plate_spent")}})
    held("favor_plate"); cross("star_cluster")

    def hoop(y, r, w, tilt=None):
        out = []
        for ang in (0, 45, -45, 0):
            i = len(out)
            turn = [ [8, y, 8], "y", ang ]
            out += [box((8 - r * 0.42, y, 8 - r - w / 2), (8 + r * 0.42, y + w, 8 - r + w / 2), "#t", uv=[0, 0, 8, 2], rot=turn), box((8 - r * 0.42, y, 8 + r - w / 2), (8 + r * 0.42, y + w, 8 + r + w / 2), "#t", uv=[0, 0, 8, 2], rot=turn)]
            if i == 6: out[-2:] = [box((8 - r - w / 2, y, 8 - r * 0.42), (8 - r + w / 2, y + w, 8 + r * 0.42), "#t", uv=[0, 0, 8, 2]), box((8 + r - w / 2, y, 8 - r * 0.42), (8 + r + w / 2, y + w, 8 + r * 0.42), "#t", uv=[0, 0, 8, 2])]
        return out
    ball = lambda x, y, z, r, uv, light: box((x - r, y - r, z - r), (x + r, y + r, z + r), "#t", uv=uv, light=light)
    model("orrery", {"t": "orrery", "particle": "orrery"}, [box((4, 0, 4), (12, 1.5, 12), "#t", uv=[0, 0, 16, 8]), box((5.5, 1.5, 5.5), (10.5, 3, 10.5), "#t", uv=[0, 0, 10, 4]), box((7.3, 3, 7.3), (8.7, 11, 8.7), "#t", uv=[0, 0, 3, 8])]
          + hoop(9, 6.4, 0.7) + hoop(13, 4.4, 0.6) + [ball(8, 13, 8, 2.1, [0, 8, 8, 16], 14), ball(14.4, 9.4, 8, 1.1, [8, 8, 16, 16], 10), ball(3.6, 13.3, 8, 0.8, [8, 8, 16, 16], 10), ball(8, 9.4, 1.6, 0.9, [0, 8, 8, 16], 10)])
    spun("orrery"); held("orrery")


def conductor_glow():
    im = canvas()
    # A pressed-glass headlamp: a grid of ribs over the bulb.
    fill(im, lambda x, y: (150, 226, 200) if x % 4 == 3 or y % 5 == 4 else (255, 255, 244) if abs(x - 7.5) + abs(y - 7.5) < 7 else (206, 255, 230))
    save("conductor_glow", im)


# ---------------------------------------------------------------- data

PARTS = {
    "torn_ticket": ("Torn Ticket", "Dropped by Straplings and Cablegnaws"),
    "conductor_lamp": ("Conductor's Lamp", "Dropped by Halvorn, the Last Conductor"),
    "spoiled_blade": ("Spoiled Blade", "Dropped by Slaglings and Spoilheaps"),
    "master_hammerhead": ("Master's Hammerhead", "Dropped by Brondt, the Unpaid Smith"),
    "reaper_tassel": ("Reaper's Tassel", "Dropped by Namebearers and Cudgelkin"),
    "judges_brush": ("Judge's Brush", "Dropped by Haesol, Keeper of the Ledger"),
    "star_thread": ("Star Thread", "Dropped by Starhusks and Voidhounds"),
    "fallen_crown": ("Fallen Crown", "Dropped by Aurelith, the Fallen Star"),
}
MOBS = {   # id: (name, kind, weak, resist)
    "strapling": ("Strapling", "undead", ["sun", "slash"], ["blight", "pierce"]),
    "cablegnaw": ("Cablegnaw", "beast", ["pierce", "blunt"], ["storm", "blight"]),
    "halvorn": ("Halvorn, the Last Conductor", "undead", ["sun", "blunt"], ["storm", "blight"]),
    "slagling": ("Slagling", "construct", ["frost", "blunt"], ["sun", "blight"]),
    "spoilheap": ("Spoilheap", "construct", ["blunt", "storm"], ["slash", "pierce", "blight"]),
    "brondt": ("Brondt, the Unpaid Smith", "construct", ["frost", "storm"], ["sun", "slash", "blight"]),
    "namebearer": ("Namebearer", "undead", ["sun", "slash"], ["frost", "blight"]),
    "cudgelkin": ("Cudgelkin", "beast", ["sun", "pierce"], ["blunt"]),
    "haesol": ("Haesol, Keeper of the Ledger", "undead", ["sun", "slash"], ["frost", "blight"]),
    "starhusk": ("Starhusk", "construct", ["blunt", "blight"], ["sun", "storm"]),
    "voidhound": ("Voidhound", "beast", ["slash", "blight"], ["frost", "storm"]),
    "aurelith": ("Aurelith, the Fallen Star", "construct", ["blunt", "blight"], ["sun", "storm", "frost"]),
}
LINES = {
    "message.projectzero.halvorn.phase_two": "Halvorn pulls the last cord. Both tracks are running now.",
    "message.projectzero.brondt.phase_two": "Brondt opens his own furnace. Drag him to the water while he glows.",
    "message.projectzero.haesol.phase_two": "Haesol turns to a fresh page. Your names are already on it.",
    "message.projectzero.aurelith.phase_two": "The watchers lean closer. Aurelith gives them a finale.",
    "message.projectzero.rail.warning": "The signals turn red. Get off the rails!",
    "message.projectzero.temper.done": "The edge glows. You hit harder for a while, and the hall heard it.",
    "message.projectzero.temper.empty": "Hold a weapon to temper it.",
    "message.projectzero.temper.cold": "The anvil has gone cold.",
    "message.projectzero.name.called": "Your name was called: %s of %s. Ring a Name Bell to be forgotten.",
    "message.projectzero.name.judged": "Your name was called a third time.",
    "message.projectzero.name.forgotten": "The bell carries your name away.",
    "message.projectzero.favor.taken": "A watcher favours you.",
    "tooltip.projectzero.ghost_rail": "Step on it and a ghost train follows the rails a moment later. Sneaking is safe.",
    "tooltip.projectzero.signal_lamp": "Turns red while a train is coming.",
    "tooltip.projectzero.steam_vent": "Hisses when stepped on, then throws up whatever stands on it.",
    "tooltip.projectzero.quench_trough": "Puts out fire. Hot smiths should stay away from it.",
    "tooltip.projectzero.temper_anvil": "Use it with a weapon for a stronger edge. Works once.",
    "tooltip.projectzero.name_bell": "Ring it to clear called names and to unsettle reapers nearby.",
    "tooltip.projectzero.favor_plate": "Blesses whoever stands on it first, hunter or monster.",
}
DROPS = (("strapling", "torn_ticket", 0, 1), ("cablegnaw", "torn_ticket", 0, 2), ("halvorn", "conductor_lamp", 1, 2), ("slagling", "spoiled_blade", 0, 1), ("spoilheap", "spoiled_blade", 1, 3),
         ("brondt", "master_hammerhead", 1, 2), ("namebearer", "reaper_tassel", 1, 2), ("cudgelkin", "reaper_tassel", 0, 1), ("haesol", "judges_brush", 1, 2),
         ("starhusk", "star_thread", 1, 2), ("voidhound", "star_thread", 0, 2), ("aurelith", "fallen_crown", 1, 2))


def attacks():
    moan = ("minecraft:entity.zombie_villager.ambient", "minecraft:block.chain.step", "minecraft:entity.player.attack.sweep")
    spark = ("minecraft:entity.wolf.growl", "minecraft:block.redstone_torch.burnout", "minecraft:entity.evoker_fangs.attack")
    steel = ("minecraft:item.armor.equip_chain", "minecraft:block.iron_trapdoor.open", "minecraft:entity.player.attack.sweep")
    whistle = ("minecraft:block.bell.use", "minecraft:block.bell.resonate", "minecraft:entity.evoker.cast_spell")
    heavy = ("minecraft:entity.iron_golem.repair", "minecraft:block.anvil.land", "minecraft:entity.generic.explode")
    slag = ("minecraft:entity.magma_cube.squish", "minecraft:block.lava.pop", "minecraft:entity.player.attack.sweep")
    fire = ("minecraft:entity.blaze.ambient", "minecraft:item.firecharge.use", "minecraft:entity.blaze.shoot")
    cloth = ("minecraft:item.armor.equip_leather", "minecraft:item.book.page_turn", "minecraft:entity.player.attack.sweep")
    name = ("minecraft:item.book.page_turn", "minecraft:block.bell.resonate", "minecraft:entity.evoker.cast_spell")
    imp = ("minecraft:entity.piglin.ambient", "minecraft:entity.piglin.angry", "minecraft:entity.player.attack.sweep")
    star = ("minecraft:block.amethyst_block.chime", "minecraft:block.amethyst_block.resonate", "minecraft:entity.player.attack.sweep")
    sky = ("minecraft:block.beacon.power_select", "minecraft:block.amethyst_block.resonate", "minecraft:entity.evoker.cast_spell")
    hound = ("minecraft:entity.wolf.growl", "minecraft:entity.enderman.teleport", "minecraft:entity.evoker_fangs.attack")
    # ---- the Lost Line
    atk("strapling", "long_grab", 11, 6, 3, 4, 16, 2.9, 90, 0.95, 7, -0.35, (0, 3.2), 40, 28, lunge=0.3, sounds=moan)
    atk("strapling", "crowd_push", 13, 6, 4, 5, 20, 2.2, 120, 1.1, 10, 1.0, (0, 2.6), 26, 60, lunge=0.6, sounds=moan)
    atk("cablegnaw", "wire_bite", 8, 5, 3, 4, 13, 2.2, 90, 0.95, 7, 0.2, (0, 2.8), 40, 24, lunge=0.5, sounds=spark)
    atk("cablegnaw", "live_leap", 13, 7, 6, 5, 20, 2.0, 110, 1.15, 12, 0.5, (2.8, 9), 30, 70, sounds=spark)
    atk("halvorn", "punch_snap", 13, 6, 3, 6, 14, 4.4, 80, 1.05, 14, 0.5, (0, 4.6), 38, 32, chain="punch_drag", sounds=steel)
    atk("halvorn", "punch_drag", 9, 5, 3, 7, 22, 4.6, 140, 1.05, 15, 0.8, (0, 4.8), 0, 40, sounds=steel)
    atk("halvorn", "lamp_swing", 16, 7, 3, 7, 24, 5.0, 200, 1.15, 18, 1.0, (0, 5.2), 24, 80, sounds=steel)
    atk("halvorn", "stand_clear", 20, 8, 3, 8, 24, 1.5, 40, 0.0, 0, 0.0, (3, 26), 34, 120, parry=False, sounds=whistle)
    atk("halvorn", "closing_doors", 18, 8, 3, 8, 24, 1.5, 40, 0.0, 0, 0.0, (0, 20), 26, 140, parry=False, sounds=whistle)
    atk("halvorn", "rush_hour", 22, 8, 4, 10, 24, 1.0, 20, 0.0, 0, 0.0, (0, 30), 20, 380, parry=False, sounds=whistle)
    # ---- the Cold Foundry
    atk("slagling", "slag_swipe", 8, 5, 3, 4, 13, 1.9, 100, 0.9, 6, 0.2, (0, 2.3), 40, 24, lunge=0.45, sounds=slag)
    atk("slagling", "slag_toss", 14, 6, 2, 6, 22, 1.5, 40, 0.0, 0, 0.0, (4, 13), 26, 80, sounds=fire)
    atk("spoilheap", "blade_whirl", 16, 7, 4, 7, 24, 3.4, 360, 1.1, 14, 0.7, (0, 3.4), 36, 60, sounds=steel)
    atk("spoilheap", "blade_fall", 14, 6, 3, 7, 24, 3.6, 70, 1.35, 20, 0.6, (0, 3.8), 34, 44, sounds=heavy)
    atk("spoilheap", "blade_volley", 16, 7, 2, 7, 22, 1.5, 40, 0.0, 0, 0.0, (5, 16), 24, 110, sounds=steel)
    atk("brondt", "hammer_sweep", 15, 7, 3, 6, 16, 5.6, 150, 1.05, 18, 1.1, (0, 5.8), 36, 34, chain="hammer_fall", sounds=heavy)
    atk("brondt", "hammer_fall", 13, 7, 3, 9, 28, 5.8, 70, 1.4, 26, 0.9, (0, 6), 0, 50, sounds=heavy)
    atk("brondt", "anvil_ring", 20, 8, 3, 9, 30, 6.0, 360, 1.2, 24, 1.3, (0, 5.6), 22, 130, parry=False, ground=True, sounds=heavy)
    atk("brondt", "ladle_throw", 17, 7, 2, 8, 22, 1.5, 40, 0.0, 0, 0.0, (5, 24), 34, 80, sounds=fire)
    atk("brondt", "furnace_breath", 20, 8, 4, 10, 28, 1.5, 40, 0.0, 0, 0.0, (3, 18), 26, 170, parry=False, sounds=fire)
    atk("brondt", "open_vents", 22, 8, 4, 10, 26, 1.0, 20, 0.0, 0, 0.0, (0, 30), 26, 260, parry=False, phase=2, sounds=fire)
    # ---- the Ledger Court
    atk("namebearer", "sleeve_cut", 11, 6, 3, 5, 17, 3.0, 120, 1.0, 9, 0.3, (0, 3.2), 40, 30, lunge=0.5, sounds=cloth)
    atk("namebearer", "call_name", 20, 9, 3, 8, 26, 1.5, 40, 0.0, 0, 0.0, (3.2, 18), 34, 110, parry=False, sounds=name)
    atk("cudgelkin", "cudgel_swing", 11, 6, 3, 5, 16, 2.8, 120, 1.0, 13, 0.9, (0, 3), 40, 28, lunge=0.4, chain="cudgel_drop", sounds=imp)
    atk("cudgelkin", "cudgel_drop", 9, 5, 3, 7, 24, 2.8, 80, 1.3, 18, 0.5, (0, 3), 0, 40, sounds=imp)
    atk("cudgelkin", "wrestlers_rush", 14, 7, 7, 6, 26, 2.2, 90, 1.15, 18, 1.3, (3, 10), 24, 100, lunge=1.3, sounds=imp)
    atk("haesol", "brush_sweep", 14, 7, 3, 6, 14, 5.6, 160, 1.0, 14, 0.7, (0, 5.8), 36, 32, chain="brush_stroke", sounds=cloth)
    atk("haesol", "brush_stroke", 11, 6, 3, 8, 24, 6.0, 60, 1.25, 20, 0.6, (0, 6), 0, 44, sounds=cloth)
    atk("haesol", "read_the_page", 22, 9, 3, 9, 26, 1.5, 40, 0.0, 0, 0.0, (0, 30), 28, 220, parry=False, sounds=name)
    atk("haesol", "red_seal", 17, 8, 3, 8, 24, 1.5, 40, 0.0, 0, 0.0, (3, 26), 34, 90, parry=False, sounds=name)
    atk("haesol", "ink_line", 17, 7, 3, 8, 22, 1.5, 40, 0.0, 0, 0.0, (4, 26), 30, 90, parry=False, sounds=cloth)
    atk("haesol", "summon_bailiffs", 22, 8, 4, 10, 24, 1.0, 20, 0.0, 0, 0.0, (0, 30), 18, 420, parry=False, sounds=name)
    atk("haesol", "ten_courts", 24, 9, 4, 10, 30, 1.0, 20, 0.0, 0, 0.0, (0, 28), 30, 260, parry=False, phase=2, sounds=name)
    # ---- the Watching Stage
    atk("starhusk", "star_cleave", 13, 6, 3, 6, 17, 3.6, 130, 1.0, 15, 0.6, (0, 3.8), 40, 32, chain="star_drop", sounds=star)
    atk("starhusk", "star_drop", 10, 6, 3, 7, 24, 3.8, 60, 1.3, 20, 0.6, (0, 4), 0, 40, sounds=star)
    atk("starhusk", "lent_light", 17, 7, 2, 7, 22, 1.5, 40, 0.0, 0, 0.0, (4, 18), 26, 90, sounds=sky)
    atk("voidhound", "rift_bite", 8, 5, 3, 4, 13, 2.4, 100, 1.0, 9, 0.3, (0, 2.8), 40, 24, lunge=0.6, sounds=hound)
    atk("voidhound", "blink_bite", 12, 9, 3, 5, 20, 2.6, 110, 1.2, 12, 0.4, (2.8, 14), 32, 80, sounds=hound)
    atk("aurelith", "crown_lance", 13, 7, 3, 6, 14, 6.4, 50, 1.1, 16, 0.7, (0, 6.6), 34, 34, lunge=0.6, chain="wing_shear", sounds=star)
    atk("aurelith", "wing_shear", 10, 6, 3, 8, 24, 5.6, 190, 1.1, 18, 0.9, (0, 5.8), 14, 50, sounds=star)
    atk("aurelith", "comet_fan", 16, 7, 2, 8, 20, 1.5, 40, 0.0, 0, 0.0, (5, 30), 32, 70, sounds=sky)
    atk("aurelith", "falling_stars", 18, 8, 3, 8, 24, 1.5, 40, 0.0, 0, 0.0, (0, 30), 30, 120, parry=False, sounds=sky)
    atk("aurelith", "draw_constellation", 22, 9, 3, 9, 28, 1.5, 40, 0.0, 0, 0.0, (0, 30), 28, 180, parry=False, sounds=sky)
    atk("aurelith", "borrowed_cast", 22, 8, 4, 10, 24, 1.0, 20, 0.0, 0, 0.0, (0, 30), 16, 460, parry=False, sounds=sky)
    atk("aurelith", "curtain_nova", 28, 10, 4, 12, 34, 1.0, 20, 0.0, 0, 0.0, (0, 30), 28, 320, parry=False, phase=2, sounds=sky)


def data():
    lf = A / "lang/en_us.json"
    lang = json.loads(lf.read_text(encoding="utf-8"))
    before = dict(lang)
    ok = [{"condition": "minecraft:survives_explosion"}]
    for n, label in {**CUBES, **SHAPED}.items():
        lang.setdefault(f"block.projectzero.{n}", label)
        dump(D / f"projectzero/loot_table/blocks/{n}.json", {"type": "minecraft:block", "pools": [{"rolls": 1, "entries": [{"type": "minecraft:item", "name": P + n}], "conditions": ok}]})
    for n, (label, src) in PARTS.items():
        lang.setdefault(f"item.projectzero.{n}", label)
        lang.setdefault(f"tooltip.projectzero.source.{n}", src)
        dump(A / f"models/item/{n}.json", {"parent": "minecraft:item/generated", "textures": {"layer0": f"{P}item/{n}"}})
    for n, (label, kind, weak, resist) in MOBS.items():
        lang.setdefault(f"entity.projectzero.{n}", label)
        lang.setdefault(f"item.projectzero.{n}_spawn_egg", f"{label.split(',')[0]} Spawn Egg")
        dump(A / f"models/item/{n}_spawn_egg.json", {"parent": "minecraft:item/template_spawn_egg"})
        dump(D / f"projectzero/affinities/{n}.json", {"kind": kind, "weak": weak, "resist": resist})
    lang.setdefault("entity.projectzero.ghost_train", "Ghost Train")
    for k, v in LINES.items(): lang.setdefault(k, v)
    if lang != before: lf.write_text(json.dumps(lang, indent=2, ensure_ascii=False) + "\n", encoding="utf-8")
    for mob, item, lo, hi in DROPS:
        dump(D / f"projectzero/loot_table/entities/{mob}.json", {"type": "minecraft:entity", "pools": [{"rolls": 1, "entries": [{"type": "minecraft:item", "name": P + item, "functions": [
            {"function": "minecraft:set_count", "count": {"type": "minecraft:uniform", "min": lo, "max": hi}},
            {"function": "minecraft:enchanted_count_increase", "enchantment": "minecraft:looting", "count": {"type": "minecraft:uniform", "min": 0, "max": 1}}]}]}]})
    bosses = [P + m for m in ("halvorn", "brondt", "haesol", "aurelith")]
    add_tag(D / "projectzero/tags/entity_type/gate_monsters.json", [P + m for m in MOBS])
    add_tag(D / "projectzero/tags/entity_type/bosses.json", bosses)
    add_tag(D / "forge/tags/entity_type/bosses.json", bosses)
    add_tag(D / "minecraft/tags/entity_type/fall_damage_immune.json", [P + m for m in ("cablegnaw", "voidhound", "aurelith", "namebearer")])
    mine = D / "minecraft/tags/block/mineable"
    add_tag(mine / "pickaxe.json", [P + b for b in ("stained_tile", "platform_concrete", "tube_lamp", "ghost_rail", "signal_lamp", "hanging_strap", "route_map", "hollow_carriage", "soot_brick", "cast_plate", "vat_lamp",
                                                    "steam_vent", "temper_anvil", "hung_blade", "court_flag", "name_bell", "night_stone", "verse_marble", "star_lamp", "sky_pane", "watcher_eye", "favor_plate", "orrery")])
    add_tag(mine / "axe.json", [P + b for b in ("quench_trough", "blade_rack", "court_lacquer", "court_lattice", "hanji_lantern", "ledger_desk")])
    p, m = P, "minecraft:"
    recipe("stained_tile", ["TTT", "TKT", "TTT"], {"T": p + "subway_tile", "K": p + "torn_ticket"}, p + "stained_tile", 8)
    recipe("platform_concrete", ["CCC", "CKC", "CCC"], {"C": m + "gray_concrete", "K": p + "torn_ticket"}, p + "platform_concrete", 8)
    recipe("tube_lamp", ["IGI", "GLG", "IGI"], {"I": m + "iron_nugget", "G": m + "glowstone_dust", "L": p + "conductor_lamp"}, p + "tube_lamp", 12)
    recipe("ghost_rail", ["R R", "RKR", "RCR"], {"R": m + "rail", "K": p + "conductor_lamp", "C": p + "platform_concrete"}, p + "ghost_rail", 8)
    recipe("signal_lamp", ["R", "G", "I"], {"R": m + "red_stained_glass", "G": m + "lime_stained_glass", "I": m + "iron_bars"}, p + "signal_lamp", 2)
    recipe("hanging_strap", ["III", "KKK"], {"I": m + "iron_ingot", "K": p + "torn_ticket"}, p + "hanging_strap", 4)
    recipe("route_map", ["T", "M"], {"T": p + "torn_ticket", "M": p + "stained_tile"}, p + "route_map")
    recipe("hollow_carriage", ["III", "GLG", "III"], {"I": m + "iron_ingot", "G": m + "green_stained_glass", "L": p + "conductor_lamp"}, p + "hollow_carriage")
    recipe("clock_from_conductor_lamp", [" G ", "GLG", " G "], {"G": m + "gold_nugget", "L": p + "conductor_lamp"}, m + "clock", 2)
    recipe("soot_brick", ["BBB", "BCB", "BBB"], {"B": m + "bricks", "C": m + "coal"}, p + "soot_brick", 8)
    recipe("cast_plate", ["SI", "IS"], {"I": m + "iron_ingot", "S": p + "spoiled_blade"}, p + "cast_plate", 16)
    recipe("vat_lamp", ["BLB", "LHL", "BLB"], {"B": m + "iron_bars", "L": m + "magma_block", "H": p + "master_hammerhead"}, p + "vat_lamp", 12)
    recipe("steam_vent", ["B", "P", "W"], {"B": m + "iron_bars", "P": p + "cast_plate", "W": m + "water_bucket"}, p + "steam_vent", 2)
    recipe("quench_trough", ["P P", "PWP", "PPP"], {"P": m + "spruce_planks", "W": m + "water_bucket"}, p + "quench_trough")
    recipe("temper_anvil", ["III", " H ", "PPP"], {"I": m + "iron_block", "H": p + "master_hammerhead", "P": p + "cast_plate"}, p + "temper_anvil")
    recipe("blade_rack", ["SSS", "W W", "WWW"], {"S": p + "spoiled_blade", "W": m + "dark_oak_planks"}, p + "blade_rack", 2)
    recipe("hung_blade", ["C", "S"], {"C": m + "chain", "S": p + "spoiled_blade"}, p + "hung_blade")
    recipe("iron_from_spoiled_blades", ["SS", "SS"], {"S": p + "spoiled_blade"}, m + "iron_ingot", 3)
    recipe("sword_from_master_hammerhead", ["D", "D", "H"], {"D": m + "diamond", "H": p + "master_hammerhead"}, m + "diamond_sword", 1, {"minecraft:enchantments": {"levels": {"minecraft:sharpness": 5, "minecraft:unbreaking": 3}}})
    recipe("court_lacquer", ["PPP", "PRP", "PPP"], {"P": m + "mangrove_planks", "R": p + "reaper_tassel"}, p + "court_lacquer", 8)
    recipe("court_lattice", ["SPS", "PSP", "SPS"], {"P": m + "paper", "S": m + "mangrove_slab"}, p + "court_lattice", 6)
    recipe("court_flag", ["TTT", "TRT", "TTT"], {"T": m + "deepslate_tiles", "R": p + "reaper_tassel"}, p + "court_flag", 8)
    recipe("hanji_lantern", ["PSP", "PLP", "PSP"], {"P": m + "paper", "S": m + "stick", "L": m + "lantern"}, p + "hanji_lantern", 2)
    recipe("name_bell", ["LLL", "LBL", "LRL"], {"L": p + "court_lacquer", "B": m + "bell", "R": p + "judges_brush"}, p + "name_bell")
    recipe("ledger_desk", ["TBT", "LLL", "L L"], {"T": p + "reaper_tassel", "B": m + "writable_book", "L": p + "court_lacquer"}, p + "ledger_desk")
    recipe("name_slip", ["PTP"], {"P": m + "paper", "T": p + "reaper_tassel"}, p + "name_slip", 6)
    recipe("name_tag_from_judges_brush", ["PB", " P"], {"P": m + "paper", "B": p + "judges_brush"}, m + "name_tag", 3)
    recipe("spider_lily", ["R", "T"], {"R": m + "poppy", "T": p + "reaper_tassel"}, p + "spider_lily", 2)
    recipe("night_stone", ["OOO", "OTO", "OOO"], {"O": m + "polished_blackstone", "T": p + "star_thread"}, p + "night_stone", 8)
    recipe("verse_marble", ["QQQ", "QTQ", "QQQ"], {"Q": m + "quartz_block", "T": p + "star_thread"}, p + "verse_marble", 8)
    recipe("star_lamp", ["GSG", "SCS", "GSG"], {"G": m + "gold_nugget", "S": m + "sea_lantern", "C": p + "fallen_crown"}, p + "star_lamp", 12)
    recipe("sky_pane", ["NTN"], {"N": p + "night_stone", "T": p + "star_thread"}, p + "sky_pane", 2)
    recipe("watcher_eye", ["NEN"], {"N": p + "night_stone", "E": m + "ender_eye"}, p + "watcher_eye", 2)
    recipe("favor_plate", ["VCV", "TVT"], {"V": p + "verse_marble", "C": p + "fallen_crown", "T": p + "star_thread"}, p + "favor_plate", 2)
    recipe("star_cluster", ["T", "A"], {"T": p + "star_thread", "A": m + "amethyst_shard"}, p + "star_cluster", 2)
    recipe("orrery", [" B ", "BTB", "BBB"], {"B": m + "copper_ingot", "T": p + "star_thread"}, p + "orrery")
    recipe("beacon_from_fallen_crown", ["GGG", "GCG", "OOO"], {"G": m + "glass", "C": p + "fallen_crown", "O": m + "obsidian"}, m + "beacon")


DRAW = (stained_tile, platform_concrete, tube_lamp, ghost_rail, signal_lamp, hanging_strap, route_map, hollow_carriage, conductor_glow, soot_brick, cast_plate, vat_lamp, steam_vent, quench, temper_anvil, blade_rack, hung_blade,
        court_lacquer, court_lattice, court_flag, hanji_lantern, name_bell, ledger_desk, spider_lily, name_slip, night_stone, verse_marble, star_lamp, sky_pane, watcher_eye, favor_plate, star_cluster, orrery, parts)

if __name__ == "__main__":
    for f in DRAW + (models, attacks, data): f()
