"""Blocks, monster parts and data of the four den gates (DESIGN-DOCUMENT §9d).

Usage from the repo root:  python tools/textures/den_blocks.py
Writes textures, block and item models, blockstates, loot tables, recipes, tags, lang names, enemy attacks,
affinities and spawn-egg models. Everything here is drawn by this script; re-running it changes nothing else.
"""
import json
import math
import random
from pathlib import Path

from PIL import Image

A = Path("src/main/resources/assets/projectzero")
D = Path("src/main/resources/data")
P = "projectzero:"


# ---------------------------------------------------------------- drawing helpers

def mix(a, b, t):
    t = max(0.0, min(1.0, t))
    return tuple(int(round(a[i] + (b[i] - a[i]) * t)) for i in range(3))


def ramp(c, n=5, lo=0.55, hi=1.45):
    """Dark to light, shadows leaning cool and lights leaning warm."""
    out = []
    for i in range(n):
        f = lo + (hi - lo) * i / (n - 1)
        r, g, b = (min(255, v * f) for v in c)
        if f < 1: b = min(255, b + (1 - f) * 16)
        else: r = min(255, r + (f - 1) * 14)
        out.append((int(r), int(g), int(b)))
    return out


def canvas():
    return Image.new("RGBA", (16, 16), (0, 0, 0, 0))


def put(im, x, y, c, a=255):
    if 0 <= x < 16 and 0 <= y < 16: im.putpixel((int(x), int(y)), tuple(c) + (a,))


def field(seed, cell):
    """Tileable smooth noise, 0..1."""
    r = random.Random(seed)
    n = 16 // cell
    g = [[r.random() for _ in range(n)] for _ in range(n)]

    def at(x, y):
        fx, fy = x / cell, y / cell
        x0, y0 = int(fx) % n, int(fy) % n
        tx, ty = fx % 1, fy % 1
        tx, ty = tx * tx * (3 - 2 * tx), ty * ty * (3 - 2 * ty)
        a = g[y0][x0] * (1 - tx) + g[y0][(x0 + 1) % n] * tx
        b = g[(y0 + 1) % n][x0] * (1 - tx) + g[(y0 + 1) % n][(x0 + 1) % n] * tx
        return a * (1 - ty) + b * ty
    return at


def save(name, im, item=False):
    f = A / "textures" / ("item" if item else "block") / f"{name}.png"
    f.parent.mkdir(parents=True, exist_ok=True)
    im.save(f)


def cells(seed, count):
    """Tileable Worley cells: (x, y) -> (index, distance to nearest, distance to second)."""
    r = random.Random(seed)
    pts = [(r.uniform(0, 16), r.uniform(0, 16)) for _ in range(count)]

    def at(x, y):
        d = []
        for i, (px, py) in enumerate(pts):
            dx, dy = abs(x + .5 - px), abs(y + .5 - py)
            d.append((math.hypot(min(dx, 16 - dx), min(dy, 16 - dy)), i))
        d.sort()
        return d[0][1], d[0][0], d[1][0]
    return at


# ---------------------------------------------------------------- Amber Nest

def chewed_earth():
    """Earth chewed to pellets and pressed: rounded lumps, each with a lit top and a dark seam."""
    im, pal, at = canvas(), ramp((136, 97, 68)), cells(11, 15)
    r = random.Random(3)
    tone = [r.choice((-1, 0, 0, 1)) for _ in range(15)]
    for y in range(16):
        for x in range(16):
            i, d1, d2 = at(x, y)
            edge = d2 - d1
            k = 0 if edge < 0.7 else 1 if edge < 1.4 else 2 + tone[i]
            if edge >= 1.4 and at(x, y - 1)[0] != i: k = 4
            put(im, x, y, pal[max(0, min(4, k))])
    for x, y in ((3, 5), (11, 2), (7, 12), (14, 10)): put(im, x, y, (196, 134, 62))   # flecks of dried amber
    save("chewed_earth", im)


def brood_comb():
    """Six-sided cells with thick wax rims: some empty and dark, one capped, one full of honey-coloured jelly."""
    im = canvas()
    wax, hole, jelly = ramp((198, 138, 70)), ramp((58, 34, 24)), ramp((236, 158, 46))
    cells_at = [(4, 4, 0), (12, 4, 1), (0, 12, 2), (8, 12, 0)]
    for y in range(16):
        for x in range(16):
            best = None
            for cx, cy, kind in cells_at:
                dx, dy = (x + .5 - cx + 8) % 16 - 8, (y + .5 - cy + 8) % 16 - 8
                m = max(abs(dx), abs(dx) * 0.5 + abs(dy) * 0.92)
                if best is None or m < best[0]: best = (m, dx, dy, kind)
            m, dx, dy, kind = best
            if m > 3.1: c = wax[4 if dy > 0 else 2]                                  # the rim, lit on its upper edge
            elif m > 2.4: c = wax[0 if dy < 0 else 3] if kind != 1 else wax[1]
            elif kind == 0: c = hole[0 if dy < 0.5 else 2]
            elif kind == 1: c = wax[4 if dx + dy < -1.5 else 3 if dx + dy < 1.5 else 2]
            else: c = jelly[4 if (dx < 0 and dy < -0.6) else 3 if dy < 1 else 2]
            put(im, x, y, c)
    save("brood_comb", im)


def nest_amber():
    """Lit amber: slanted planes inside a rough lump, with a few trapped bubbles."""
    im = canvas()
    pal = [(146, 72, 14), (188, 102, 20), (224, 138, 32), (246, 172, 58), (255, 212, 118)]
    at, n = cells(17, 6), field(5, 4)
    tone = (2, 3, 1, 2, 3, 2)
    for y in range(16):
        for x in range(16):
            i, d1, d2 = at(x, y)
            k = tone[i] + (1 if n(x, y) > 0.62 else 0)
            if d2 - d1 < 0.8: k = 4 if (x + y) % 3 else 3                              # the edge where two planes meet
            elif d2 - d1 < 1.7: k -= 1
            put(im, x, y, pal[max(0, min(4, k))])
    for x, y in ((4, 9), (11, 3), (13, 12)): put(im, x, y, (255, 248, 214)); put(im, x + 1, y + 1, pal[1])
    save("nest_amber", im)


def nest_resin():
    """Spilled resin: a see-through pool with thick lit lips and long drips to the edges."""
    im, n = canvas(), field(21, 4)
    pal = [(168, 92, 24), (214, 134, 40), (246, 182, 78), (255, 224, 146)]
    for y in range(16):
        for x in range(16):
            d = math.hypot(x - 7.5, y - 7.5) + (n(x, y) - 0.5) * 7
            if d > 8.4: continue
            c = pal[3] if 7.2 < d else pal[0] if 6.2 < d else pal[2] if n(x + 3, y + 5) > 0.66 else pal[1]
            put(im, x, y, c, 235 if d > 6.2 else 190)
    save("nest_resin", im)


def brood_egg():
    """Skin of an egg sac: pale membrane with veins and the curled shadow of what is inside."""
    im = canvas()
    n = field(8, 4)
    for y in range(16):
        for x in range(16):
            c = mix((240, 214, 164), (206, 158, 98), n(x, y) * 0.9 + (y / 15) * 0.35)
            d = math.hypot((x - 8) / 1.0, (y - 9) / 1.25)
            if d < 4.6: c = mix(c, (150, 78, 40), 0.55 if d < 3.4 else 0.25)
            if 1.8 < d < 3.0 and not (x > 8 and y < 9): c = (96, 48, 30)                # the larva, curled
            put(im, x, y, c)
    for pts in (((2, 0), (3, 2), (2, 5), (4, 8), (3, 12), (5, 15)), ((14, 1), (12, 3), (13, 7), (11, 11), (13, 15))):
        for (x0, y0), (x1, y1) in zip(pts, pts[1:]):
            for k in range(6): put(im, round(x0 + (x1 - x0) * k / 5), round(y0 + (y1 - y0) * k / 5), (192, 112, 74))
    for x, y in ((4, 2), (5, 2), (4, 3), (10, 4)): put(im, x, y, (255, 246, 220))
    save("brood_egg", im)


# ---------------------------------------------------------------- Pale Hollow

def webbed_stone():
    """Dark rock behind a net of silk: spokes from one corner with sagging threads between them."""
    im, n, m = canvas(), field(31, 4), field(33, 8)
    pal = ramp((74, 70, 86))
    for y in range(16):
        for x in range(16): put(im, x, y, pal[max(0, min(4, int(n(x, y) * 3.0 + m(x, y) * 1.6)))])
    silk, dim = (168, 166, 182), (112, 108, 128)
    for ang in (12, 45, 78):
        for r in range(1, 23):
            x, y = r * math.cos(math.radians(ang)), r * math.sin(math.radians(ang))
            put(im, int(x), int(y), silk if r % 5 else dim)
    for rad in (6, 12, 18):
        for k in range(120):
            a = k * 90 / 120
            seg = ((a - 12) % 33) / 33
            rr = rad - 1.3 * math.sin(seg * math.pi)
            put(im, int(rr * math.cos(math.radians(a))), int(rr * math.sin(math.radians(a))), dim if k % 3 else silk)
    save("webbed_stone", im)


def silk_bale():
    """Wound silk: thick bands crossing at a slant, the lower ones in shadow."""
    im, pal = canvas(), ramp((222, 220, 226), lo=0.72, hi=1.15)
    r = random.Random(17)
    for y in range(16):
        for x in range(16):
            u, v = (x + 2 * y) % 16, (x - 2 * y) % 16
            over = u < 7
            t = u / 6 if over else (v % 5) / 4
            k = (4 if 0.2 < t < 0.6 else 3 if t <= 0.8 else 1) if over else (2 if t < 0.6 else 1 if t < 0.9 else 0)
            c = pal[k]
            if r.random() < 0.05: c = mix(c, (255, 255, 255), 0.6)
            put(im, x, y, c)
    save("silk_bale", im)


def glow_silk():
    """A bundle of silk with a cold light in it: threads crossing over a glow that shows between them."""
    im, n = canvas(), field(39, 4)
    for y in range(16):
        for x in range(16):
            c = mix((150, 220, 240), (214, 248, 255), n(x, y) * 1.3 - 0.15)
            a, b, e = (x * 2 + y) % 11, (x - y * 2) % 13, (x + y * 3 + 4) % 16
            if a in (0, 1): c = (246, 248, 252) if a == 0 else (188, 196, 214)
            elif b == 0 or b == 1: c = (232, 236, 246) if b == 0 else (150, 176, 204)
            elif e == 0: c = (112, 170, 204)
            put(im, x, y, c)
    save("glow_silk", im)


def silk_cocoon():
    """Tight wraps around something with elbows."""
    im, pal, n = canvas(), ramp((214, 208, 204), lo=0.6, hi=1.18), field(44, 4)
    for y in range(16):
        for x in range(16):
            band = (y * 2 + int(2.2 * math.sin(x * 0.55 + y * 0.2)) + x // 5) % 7
            k = 4 if band == 1 else 3 if band < 4 else 2 if band < 6 else 0
            if n(x, y) > 0.72: k = max(0, k - 1)
            put(im, x, y, pal[k])
    for x, y in ((5, 6), (6, 6), (5, 7), (10, 11), (11, 11)): put(im, x, y, (108, 84, 78))   # a gap in the wraps
    save("silk_cocoon", im)


def silk_drape():
    """Curtain of threads hanging from the roof, thinning out towards the bottom."""
    im = canvas()
    r = random.Random(12)
    for x in range(16):
        ln = r.choice((6, 9, 11, 13, 15, 16)) if x % 3 != 1 else r.choice((3, 5, 8))
        for y in range(ln):
            sway = x + (1 if (y // 4 + x) % 4 == 0 and y > 4 else 0)
            put(im, sway, y, mix((250, 250, 255), (170, 170, 190), y / 16), 255 if y < ln - 2 else 190)
        if ln > 9: put(im, x, ln - 1, (196, 236, 255))
    for y, x0, x1 in ((2, 1, 7), (3, 7, 14), (6, 3, 8), (8, 8, 12)):
        for x in range(x0, x1): put(im, x, y + (1 if x % 4 == 2 else 0), (214, 214, 226))
    save("silk_drape", im)


# ---------------------------------------------------------------- Serpent Mire

def coil_stone():
    """Green-black masonry whose courses are carved as overlapping belly scales."""
    im, pal, n = canvas(), ramp((66, 92, 84)), field(52, 4)
    for y in range(16):
        for x in range(16):
            row = y // 4
            lx, ly = (x + (4 if row % 2 else 0)) % 8, y % 4
            curve = abs(lx - 3.5)
            inside = ly <= 3.4 - (curve / 3.5) ** 2 * 2.2
            k = (4 if ly == 0 else 3 if ly == 1 else 2) if inside else 0
            if inside and curve > 2.6: k -= 1
            c = pal[max(0, k)]
            if n(x, y) > 0.7: c = mix(c, (92, 116, 58), 0.45)       # algae
            put(im, x, y, c)
    save("coil_stone", im)


def coil_carving():
    """A snake biting its own tail around a slit eye, cut deep into the stone."""
    im, pal, n = canvas(), ramp((74, 98, 90)), field(57, 4)
    for y in range(16):
        for x in range(16):
            c = pal[2 if n(x, y) < 0.6 else 1]
            if x in (0, 15) or y in (0, 15): c = pal[3 if y == 0 or x == 0 else 0]
            d, a = math.hypot(x - 7.5, y - 7.5), math.degrees(math.atan2(y - 7.5, x - 7.5)) % 360
            if 4.3 < d < 6.6 and not 296 < a < 312:
                c = pal[4 if d > 5.9 and y < 8 else 3 if d > 5.2 else 1]
                if int(a / 15) % 2 and 4.9 < d < 6.0: c = pal[1]
            elif 3.6 < d <= 4.3 or 6.6 <= d < 7.2: c = pal[0]
            if d < 3 and abs(x - 7.5) < 3 * (1 - (abs(y - 7.5) / 3.2) ** 2): c = (70, 176, 236) if abs(x - 7.5) > 0.6 else (16, 26, 34)
            put(im, x, y, c)
    save("coil_carving", im)


def mire_lamp():
    """Green glass float in a net of rope, a light burning inside."""
    im = canvas()
    for y in range(16):
        for x in range(16):
            d = math.hypot(x - 7, y - 8)
            c = mix((222, 255, 214), (58, 150, 118), d / 9.5)
            if (x + y) % 6 == 0 or (x - y) % 6 == 0: c = (92, 78, 50) if (x + y) % 6 == 0 else (116, 98, 62)
            if (x + y) % 6 == 0 and (x - y) % 6 == 0: c = (150, 128, 84)
            put(im, x, y, c)
    for i in range(16):
        for e in ((i, 0), (i, 15), (0, i), (15, i)): put(im, *e, (74, 62, 42) if (i // 2) % 2 else (100, 84, 54))
    save("mire_lamp", im)


def shed_skin():
    """A papery cast skin: a winding strip of empty scales."""
    im = canvas()
    for y in range(16):
        cx = 8 + 3.6 * math.sin(y * 0.45)
        for x in range(16):
            d = abs(x - cx)
            if d > 4.2: continue
            c = mix((216, 206, 170), (156, 144, 108), d / 4.6)
            if (x + y) % 3 == 0 and d < 3: c = mix(c, (244, 238, 210), 0.6)
            if d < 0.8: c = (188, 176, 136)
            put(im, x, y, c, 235 if d < 3.4 else 170)
    for x, y in ((9, 3), (10, 3), (5, 11), (12, 8)):
        if im.getpixel((x, y))[3]: im.putpixel((x, y), (0, 0, 0, 0))
    save("shed_skin", im)


def serpent_idol():
    """Verdigris bronze for the idol's cast parts."""
    im, n = canvas(), field(63, 4)
    pal, green = ramp((142, 104, 58)), ramp((78, 146, 124))
    for y in range(16):
        for x in range(16):
            k = 2 + (1 if (y % 4) == 0 else 0) - (1 if (y % 4) == 3 else 0) + (1 if (x + (y // 4) * 2) % 5 == 0 else 0)
            c = pal[max(0, min(4, k))]
            if n(x, y) > 0.55: c = mix(c, green[max(0, min(4, k))], min(1, (n(x, y) - 0.5) * 4))
            put(im, x, y, c)
    save("serpent_idol", im)


# ---------------------------------------------------------------- Orc Warhold

def palisade():
    """Rough stakes side by side, bark half stripped, bound with a hide thong."""
    im, n = canvas(), field(71, 4)
    pal = ramp((116, 84, 56))
    for y in range(16):
        for x in range(16):
            lx = x % 8
            k = (0, 2, 3, 4, 3, 2, 1, 0)[lx]
            if (x * 3 + y) % 7 == 0 and lx not in (0, 7): k -= 1
            c = pal[max(0, k)]
            if n(x, y) > 0.62 and lx not in (0, 7): c = mix(c, (74, 58, 46), 0.65)         # bark left on
            put(im, x, y, c)
    for x in range(16):
        put(im, x, 10, (176, 132, 92)); put(im, x, 11, (138, 96, 64)); put(im, x, 12, (72, 48, 34))
        if x % 4 == 1: put(im, x, 10, (90, 60, 42)); put(im, x + 1, 11, (196, 154, 112))
    save("palisade", im)
    im = canvas()                                                                          # cut end
    for y in range(16):
        for x in range(16):
            d = max(abs(x % 8 - 3.5), abs(y % 8 - 3.5))
            put(im, x, y, pal[0] if d > 3 else pal[3 if int(d * 2) % 3 else 2] if d > 0.6 else pal[1])
    save("palisade_end", im)


def hide_wall():
    """Patches of different hides laced together."""
    im = canvas()
    at, n = cells(29, 5), field(77, 4)
    hides = [ramp(c, lo=0.7, hi=1.25) for c in ((150, 108, 72), (122, 88, 66), (172, 134, 94), (104, 82, 74), (140, 98, 60))]
    for y in range(16):
        for x in range(16):
            i, d1, d2 = at(x, y)
            k = 1 + int(n(x, y) * 3)
            c = hides[i][k]
            if d2 - d1 < 0.9: c = (62, 42, 34)
            elif d2 - d1 < 1.9 and (x + y) % 3 == 0: c = (214, 188, 146)                    # stitches
            put(im, x, y, c)
    save("hide_wall", im)


def war_brazier():
    """Blackened iron for the bowl and legs; coals for the fire."""
    im, n = canvas(), field(81, 4)
    pal = ramp((78, 74, 80))
    for y in range(16):
        for x in range(16):
            k = 2 + (1 if n(x, y) > 0.6 else 0) - (1 if n(x, y) < 0.3 else 0)
            if y in (0, 8): k += 1
            if y in (7, 15): k = 0
            if x % 5 == 2 and y % 8 == 3: k = 4                                             # rivets
            c = pal[max(0, min(4, k))]
            if n(x + 5, y + 9) > 0.76: c = mix(c, (134, 72, 44), 0.7)
            put(im, x, y, c)
    save("war_brazier", im)
    im, at = canvas(), cells(83, 14)
    for y in range(16):
        for x in range(16):
            i, d1, d2 = at(x, y)
            c = (255, 214, 110) if d2 - d1 < 0.5 else (244, 116, 34) if d2 - d1 < 1.2 else ((86, 34, 28), (52, 28, 28), (140, 48, 26))[i % 3]
            put(im, x, y, c)
    save("war_brazier_coals", im)


def war_drum():
    """The side: staves, a red band, bone pegs and zigzag lacing. The head: stretched hide with a painted hand."""
    im = canvas()
    wood, red = ramp((104, 72, 48)), ramp((150, 42, 34))
    for y in range(16):
        for x in range(16):
            c = wood[(3, 2, 2, 1)[x % 4]]
            if y < 3 or y > 12: c = red[3 if y in (0, 13) else 2 if y in (1, 14) else 1]
            z = abs((x % 8) - 4)
            if 3 <= y <= 12 and abs((y - 3) - z * 2.2) < 0.9: c = (218, 196, 158)
            put(im, x, y, c)
    for x in (0, 8): put(im, x, 3, (240, 232, 208)); put(im, x, 12, (240, 232, 208))
    save("war_drum_side", im)
    im, n = canvas(), field(88, 4)
    for y in range(16):
        for x in range(16):
            d = math.hypot(x - 7.5, y - 7.5)
            c = mix((222, 200, 160), (174, 142, 102), d / 9 + (n(x, y) - 0.5) * 0.4)
            if d > 7: c = red[2 if (x + y) % 3 else 3]
            put(im, x, y, c)
    hand = ((7, 8), (8, 8), (9, 8), (6, 8), (7, 9), (8, 9), (6, 9), (9, 9), (7, 10), (8, 10), (5, 5), (5, 6), (6, 7), (7, 3), (7, 4),
            (7, 5), (7, 6), (7, 7), (9, 3), (9, 4), (9, 5), (9, 6), (9, 7), (11, 5), (11, 6), (10, 7), (4, 9), (5, 9), (8, 11), (7, 11))
    for x, y in hand: put(im, x, y, (140, 36, 30))
    save("war_drum_head", im)


def war_banner():
    """A long torn war flag: red cloth, a black tusked skull, frayed at the foot."""
    im, n = canvas(), field(92, 4)
    pal = ramp((156, 40, 34))
    foot = (14, 15, 13, 12, 15, 14, 11, 13, 15, 15, 12, 14)
    for x in range(2, 14):
        for y in range(foot[x - 2] + 1):
            k = 2 + (1 if x % 4 == 0 else 0) - (1 if x % 4 == 2 else 0) + (1 if n(x, y) > 0.7 else 0)
            put(im, x, y, pal[max(0, min(4, k))])
    for x in range(1, 15): put(im, x, 0, (112, 80, 52)); put(im, x, 1, (74, 52, 36))
    blk = (30, 22, 24)
    for y, a, b in ((4, 6, 9), (5, 5, 10), (6, 5, 10), (7, 5, 10), (8, 6, 9), (9, 6, 9)):
        for x in range(a, b + 1): put(im, x, y, blk)
    for x, y in ((6, 6), (9, 6)): put(im, x, y, pal[4])
    for x, y in ((4, 9), (4, 8), (11, 9), (11, 8), (5, 10), (10, 10)): put(im, x, y, (232, 222, 196))
    save("war_banner", im)


# ---------------------------------------------------------------- monster parts (icons)

def icon(name, shape, base, detail=None, rim=(28, 20, 24)):
    """Fills a mask with light from the upper left, then a dark outline."""
    im, pal = canvas(), ramp(base)
    pts = [(x, y) for y in range(16) for x in range(16) if shape(x, y)]
    s = set(pts)
    for x, y in pts:
        k = 2
        if (x - 1, y) not in s or (x, y - 1) not in s: k = 4 if (x - 1, y - 1) not in s else 3
        if (x + 1, y) not in s or (x, y + 1) not in s: k = 1 if k == 2 else k - 1
        put(im, x, y, pal[k])
    if detail: detail(im, s)
    for x in range(16):
        for y in range(16):
            if (x, y) not in s and im.getpixel((x, y))[3] == 0 and any((x + a, y + b) in s for a, b in ((1, 0), (-1, 0), (0, 1), (0, -1))):
                put(im, x, y, rim)
    save(name, im, True)


def parts():
    def dots(col, pts): return lambda im, s: [put(im, x, y, col) for x, y in pts]
    icon("amberjaw_plate", lambda x, y: (x - 7.5) ** 2 / 36 + (y - 8) ** 2 / 26 < 1 and y > 3 + abs(x - 7.5) * 0.25 and not (y > 10 and abs(x - 7.5) < 2.2),
         (124, 66, 40), dots((255, 184, 70), [(4, 9), (5, 9), (6, 8), (9, 8), (10, 9), (11, 9), (7, 5), (8, 5)]))
    icon("acid_gland", lambda x, y: (x - 8) ** 2 / 20 + (y - 9.5) ** 2 / 22 < 1 or (abs(x - 6 - (5 - y) * 0.4) < 1.2 and 1 < y < 6),
         (150, 190, 58), dots((234, 255, 156), [(6, 8), (7, 8), (6, 9), (9, 12), (10, 11)]))
    icon("queen_amber", lambda x, y: abs(x - 7.5) + abs(y - 8) * 0.8 < 6.6 and not (x < 4 and y < 5), (236, 152, 40),
         dots((255, 244, 200), [(6, 5), (6, 6), (5, 7), (9, 10)]) if False else
         lambda im, s: ([put(im, x, y, (255, 240, 186)) for x, y in ((6, 5), (5, 6), (5, 7))], [put(im, x, y, (104, 46, 18)) for x, y in ((8, 8), (9, 8), (8, 9), (9, 7), (7, 10), (10, 9))]))
    icon("heir_blade", lambda x, y: 0 <= (x - 2) <= 11 and abs((15 - y) - 2.5 - (x - 2) - 1.8 * math.sin((x - 2) / 11 * math.pi)) < 1.9 - (x - 2) * 0.11,
         (230, 216, 188), dots((255, 178, 64), [(4, 10), (5, 9), (6, 8), (7, 6)]))
    icon("stalker_eye", lambda x, y: (x - 7.5) ** 2 + (y - 7.5) ** 2 < 32, (74, 190, 164),
         lambda im, s: ([put(im, x, y, (16, 36, 44)) for x in range(6, 10) for y in range(6, 10) if (x, y) not in ((6, 6), (9, 9))],
                        [put(im, x, y, (240, 255, 250)) for x, y in ((5, 4), (6, 4), (5, 5))], [put(im, x, y, (40, 116, 110)) for x, y in ((4, 10), (6, 12), (10, 12), (11, 9))]))
    icon("pale_silk", lambda x, y: (abs(x - 7.5) < 3.4 and 3 < y < 13) or (abs(x - 7.5) < 5.4 and (2 <= y <= 3 or 12 <= y <= 13)), (208, 212, 224),
         lambda im, s: [put(im, x, y, (150, 200, 226) if (x + y) % 6 == 0 else (168, 170, 190)) for x, y in s if (x + 2 * y) % 5 == 0 and 3 < y < 12])
    icon("adder_fang", lambda x, y: 2 <= y <= 13 and abs(x - (5 + 0.055 * (y - 2) ** 2)) < 2.6 - (y - 2) * 0.2, (226, 216, 184),
         dots((150, 84, 170), [(11, 13), (10, 12), (11, 14), (12, 14)]))
    icon("ring_scale", lambda x, y: (x - 7.5) ** 2 / 30 + (y - 6.5) ** 2 / 30 < 1 or (abs(x - 7.5) < (14 - y) * 0.9 and 7 < y < 14), (38, 74, 84),
         lambda im, s: [put(im, x, y, (92, 196, 255) if y < 8 else (44, 128, 226)) for x, y in s if 2.2 < math.hypot(x - 7.5, y - 6.5) < 3.7])
    icon("drum_hide", lambda x, y: 2 <= x <= 13 and 3 <= y <= 12 and not ((x in (2, 13)) and y in (6, 7, 8)) and not (y in (3, 12) and x in (7, 8)), (196, 166, 122),
         lambda im, s: ([put(im, x, y, (148, 38, 32)) for x, y in ((6, 7), (7, 6), (8, 6), (9, 7), (7, 9), (8, 9), (6, 8), (9, 8))], [put(im, x, y, (92, 62, 42)) for x, y in ((3, 4), (12, 4), (3, 11), (12, 11))]))
    icon("highcaller_horn", lambda x, y: abs(math.hypot(x - 12, y - 3) - 8.6) < 0.7 + (y - 1) * 0.17 and x < 13 and y > 2 and x + y > 5, (96, 72, 56),
         lambda im, s: [put(im, x, y, (226, 214, 184)) for x, y in s if y > 11 and (x, y + 1) in s or (x + y) % 5 == 0 and y < 9])


# ---------------------------------------------------------------- models

def dump(path, obj):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(obj, indent=2) + "\n", encoding="utf-8")


def box(frm, to, tex, faces="nsewud", uv=None, rot=None, shade=None, light=None):
    names = dict(n="north", s="south", e="east", w="west", u="up", d="down")
    e = {"from": list(frm), "to": list(to), "faces": {names[f]: ({"texture": tex, "uv": uv} if uv else {"texture": tex}) for f in faces}}
    if rot: e["rotation"] = {"origin": rot[0], "axis": rot[1], "angle": rot[2]}
    if light: e["forge_data"] = {"block_light": light, "sky_light": light}
    return e


def model(name, textures, elements, render=None):
    m = {"parent": "minecraft:block/block", "textures": {k: P + "block/" + v for k, v in textures.items()}, "elements": elements}
    if render: m["render_type"] = render
    dump(A / f"models/block/{name}.json", m)


CUBES = {"chewed_earth": "Chewed Earth", "brood_comb": "Brood Comb", "nest_amber": "Nest Amber", "webbed_stone": "Webbed Stone",
         "silk_bale": "Silk Bale", "glow_silk": "Glow Silk", "coil_stone": "Coil Stone", "coil_carving": "Coil Carving",
         "mire_lamp": "Mire Lamp", "hide_wall": "Hide Wall"}
SHAPED = {"nest_resin": "Nest Resin", "brood_egg": "Brood Egg", "silk_cocoon": "Silk Cocoon", "silk_drape": "Silk Drape",
          "shed_skin": "Shed Skin", "serpent_idol": "Serpent Idol", "palisade": "Palisade", "war_brazier": "War Brazier",
          "war_drum": "War Drum", "war_banner": "War Banner"}


def models():
    for n in CUBES:
        dump(A / f"models/block/{n}.json", {"parent": "minecraft:block/cube_all", "textures": {"all": f"{P}block/{n}"}})
        # rock and comb turn so walls do not repeat
        var = [{"model": f"{P}block/{n}", **({"y": y} if y else {})} for y in (0, 90, 180, 270)] if n in ("chewed_earth", "webbed_stone", "nest_amber") else {"model": f"{P}block/{n}"}
        dump(A / f"blockstates/{n}.json", {"variants": {"": var}})
        dump(A / f"models/item/{n}.json", {"parent": f"{P}block/{n}"})
    for n, r in (("nest_resin", "minecraft:translucent"), ("shed_skin", "minecraft:translucent")):
        h = 0.6 if n == "nest_resin" else 0.4
        model(n, {"t": n, "particle": n}, [box((0, h, 0), (16, h, 16), "#t", "ud", [0, 0, 16, 16])], r)
        dump(A / f"blockstates/{n}.json", {"variants": {"": [{"model": f"{P}block/{n}", **({"y": y} if y else {})} for y in (0, 90, 180, 270)]}})
        dump(A / f"models/item/{n}.json", {"parent": "minecraft:item/generated", "textures": {"layer0": f"{P}block/{n}"}})
    model("brood_egg", {"t": "brood_egg", "r": "nest_resin", "particle": "brood_egg"}, [
        box((2, 0, 3), (11, 2, 12), "#t"), box((1, 2, 2), (12, 9, 13), "#t"), box((2.5, 9, 3.5), (10.5, 12, 11.5), "#t"), box((4.5, 12, 5.5), (8.5, 13.5, 9.5), "#t"),
        box((9, 0, 9), (15, 6, 15), "#t"), box((10, 6, 10), (14, 8, 14), "#t"), box((11, 0, 2), (15, 4, 6), "#t"), box((11.8, 4, 2.8), (14.2, 5.2, 5.2), "#t"),
        box((0, 0.4, 0), (16, 0.4, 16), "#r", "u", [0, 0, 16, 16])], "minecraft:cutout")
    dump(A / "blockstates/brood_egg.json", {"variants": {"": [{"model": f"{P}block/brood_egg", **({"y": y} if y else {})} for y in (0, 90, 180, 270)]}})
    dump(A / "models/item/brood_egg.json", {"parent": f"{P}block/brood_egg"})
    body = [box((4, 1, 4), (12, 3, 12), "#t"), box((3, 3, 3), (13, 11, 13), "#t"), box((4, 11, 4), (12, 14, 12), "#t"), box((6, 14, 6), (10, 15.5, 10), "#t"),
            box((2.4, 5, 5), (3, 9, 10), "#t"), box((6, 4, 2.2), (10, 8, 3), "#t")]
    model("silk_cocoon", {"t": "silk_cocoon", "particle": "silk_cocoon"}, body + [box((7.4, 0, 7.4), (8.6, 1, 8.6), "#t")])
    model("silk_cocoon_hanging", {"t": "silk_cocoon", "particle": "silk_cocoon"}, body + [box((7.2, 15.5, 7.2), (8.8, 16, 8.8), "#t")])
    dump(A / "blockstates/silk_cocoon.json", {"variants": {f"hanging={h}": [{"model": f"{P}block/silk_cocoon{'_hanging' if h == 'true' else ''}", **({"y": y} if y else {})} for y in (0, 90, 180, 270)] for h in ("true", "false")}})
    dump(A / "models/item/silk_cocoon.json", {"parent": f"{P}block/silk_cocoon"})
    dump(A / "models/block/silk_drape.json", {"parent": "minecraft:block/cross", "render_type": "minecraft:cutout", "textures": {"cross": f"{P}block/silk_drape"}})
    dump(A / "blockstates/silk_drape.json", {"variants": {"": {"model": f"{P}block/silk_drape"}}})
    dump(A / "models/item/silk_drape.json", {"parent": "minecraft:item/generated", "textures": {"layer0": f"{P}block/silk_drape"}})
    # idol: a coil on a plinth, the neck up, hood spread, facing south at 0
    model("serpent_idol", {"t": "serpent_idol", "s": "coil_stone", "e": "coil_carving", "particle": "serpent_idol"}, [
        box((1, 0, 1), (15, 3, 15), "#s"), box((2.5, 3, 2.5), (13.5, 6, 13.5), "#t"), box((4, 6, 4), (12, 8.5, 12), "#t"),
        box((6, 8.5, 8), (10, 13, 11), "#t"), box((6, 12, 6), (10, 16, 9.5), "#t"), box((3, 12, 8.6), (13, 19, 9.8), "#t"),
        box((5.5, 16, 3), (10.5, 19.5, 9), "#t"), box((6.4, 16.4, 0.8), (9.6, 18.4, 3), "#t"),
        box((5.3, 17.4, 4), (5.5, 18.6, 5.4), "#e", "w", [6, 6, 9, 9], light=15), box((10.5, 17.4, 4), (10.7, 18.6, 5.4), "#e", "e", [6, 6, 9, 9], light=15),
        box((6.8, 15, 1.2), (7.4, 16.4, 1.8), "#t"), box((8.6, 15, 1.2), (9.2, 16.4, 1.8), "#t")])
    turn = {"north": 0, "east": 90, "south": 180, "west": 270}
    dump(A / "blockstates/serpent_idol.json", {"variants": {f"facing={f}": {"model": f"{P}block/serpent_idol", **({"y": y} if y else {})} for f, y in turn.items()}})
    dump(A / "models/item/serpent_idol.json", {"parent": f"{P}block/serpent_idol", "display": {"gui": {"rotation": [30, 225, 0], "translation": [0, -1.5, 0], "scale": [0.52, 0.52, 0.52]}}})
    stakes = [(0, 0), (8, 0), (0, 8), (8, 8)]
    logs = [box((x + .4, 0, z + .4), (x + 7.6, 16, z + 7.6), "#t") for x, z in stakes]
    for b in logs:
        for f in ("up", "down"): b["faces"][f] = {"texture": "#e", "uv": [0, 0, 8, 8]}
    model("palisade", {"t": "palisade", "e": "palisade_end", "particle": "palisade"}, logs)
    tips = []
    for i, (x, z) in enumerate(stakes):
        h = (9, 7, 6, 8)[i]
        tips += [box((x + .4, 0, z + .4), (x + 7.6, h, z + 7.6), "#t"), box((x + 1.6, h, z + 1.6), (x + 6.4, h + 3, z + 6.4), "#e"),
                 box((x + 2.8, h + 3, z + 2.8), (x + 5.2, h + 6, z + 5.2), "#e")]
    model("palisade_tip", {"t": "palisade", "e": "palisade_end", "particle": "palisade"}, tips)
    dump(A / "blockstates/palisade.json", {"variants": {"tip=true": {"model": f"{P}block/palisade_tip"}, "tip=false": {"model": f"{P}block/palisade"}}})
    dump(A / "models/item/palisade.json", {"parent": f"{P}block/palisade_tip"})
    model("war_brazier", {"t": "war_brazier", "c": "war_brazier_coals", "f": "war_brazier_fire", "particle": "war_brazier"}, [
        box((3, 0, 3), (5, 8, 5), "#t"), box((11, 0, 3), (13, 8, 5), "#t"), box((3, 0, 11), (5, 8, 13), "#t"), box((11, 0, 11), (13, 8, 13), "#t"),
        box((4, 7, 4), (12, 9, 12), "#t"), box((2, 9, 2), (14, 12, 14), "#t", "nsewd"), box((1, 12, 1), (15, 13.5, 3), "#t"), box((1, 12, 13), (15, 13.5, 15), "#t"),
        box((1, 12, 3), (3, 13.5, 13), "#t"), box((13, 12, 3), (15, 13.5, 13), "#t"), box((3, 11, 3), (13, 12.6, 13), "#c", light=15),
        box((5, 12.6, 5), (8, 14, 8), "#c", light=15), box((9, 12.6, 8), (12, 13.6, 11), "#c", light=15),
        box((1, 12.6, 8), (15, 26.6, 8), "#f", "ns", [0, 0, 16, 16], [[8, 12, 8], "y", 45], light=15),
        box((8, 12.6, 1), (8, 26.6, 15), "#f", "ew", [0, 0, 16, 16], [[8, 12, 8], "y", 45], light=15)], "minecraft:cutout")
    m = json.loads((A / "models/block/war_brazier.json").read_text())
    m["textures"]["f"] = "minecraft:block/campfire_fire"
    dump(A / "models/block/war_brazier.json", m)
    dump(A / "blockstates/war_brazier.json", {"variants": {"": {"model": f"{P}block/war_brazier"}}})
    dump(A / "models/item/war_brazier.json", {"parent": f"{P}block/war_brazier"})
    model("war_drum", {"t": "war_drum_side", "h": "war_drum_head", "b": "palisade_end", "particle": "war_drum_side"}, [
        {**box((2, 2, 2), (14, 13, 14), "#t"), "faces": {**{f: {"texture": "#t", "uv": [0, 0, 16, 16]} for f in ("north", "south", "east", "west")}, "up": {"texture": "#h", "uv": [0, 0, 16, 16]}, "down": {"texture": "#h", "uv": [0, 0, 16, 16]}}},
        box((1, 12, 1), (15, 13, 2), "#t", uv=[0, 0, 14, 1]), box((1, 12, 14), (15, 13, 15), "#t", uv=[0, 0, 14, 1]), box((1, 12, 2), (2, 13, 14), "#t", uv=[0, 0, 12, 1]), box((14, 12, 2), (15, 13, 14), "#t", uv=[0, 0, 12, 1]),
        box((1, 0, 1), (4, 5, 4), "#b"), box((12, 0, 1), (15, 5, 4), "#b"), box((1, 0, 12), (4, 5, 15), "#b"), box((12, 0, 12), (15, 5, 15), "#b")])
    dump(A / "blockstates/war_drum.json", {"variants": {"": {"model": f"{P}block/war_drum"}}})
    dump(A / "models/item/war_drum.json", {"parent": f"{P}block/war_drum"})
    model("war_banner", {"t": "war_banner", "w": "palisade", "particle": "war_banner"}, [
        box((0, 14, 13.4), (16, 15.4, 14.8), "#w"), box((0, -16, 14.2), (16, 15, 14.2), "#t", "ns", [0, 0, 16, 16]),
        box((3, 14.2, 14.6), (4, 15.2, 16), "#w"), box((12, 14.2, 14.6), (13, 15.2, 16), "#w")], "minecraft:cutout")
    dump(A / "blockstates/war_banner.json", {"variants": {f"facing={f}": {"model": f"{P}block/war_banner", **({"y": y} if y else {})} for f, y in turn.items()}})
    dump(A / "models/item/war_banner.json", {"parent": "minecraft:item/generated", "textures": {"layer0": f"{P}block/war_banner"}})


# ---------------------------------------------------------------- data

PARTS = {   # id: (name, where it comes from)
    "amberjaw_plate": ("Amberjaw Plate", "Dropped by Amberjaw workers, soldiers and drones"),
    "acid_gland": ("Acid Gland", "Dropped by Amberjaw Spitters"),
    "queen_amber": ("Queen's Amber", "Dropped by Ossara, the Brood Queen"),
    "heir_blade": ("Heir's Blade", "Dropped by Veyrax, the Heir of the Nest"),
    "stalker_eye": ("Stalker Eye", "Dropped by Webstalkers"),
    "pale_silk": ("Pale Silk", "Dropped by Velmira, the Pale Weaver"),
    "adder_fang": ("Adder Fang", "Dropped by Mire Adders"),
    "ring_scale": ("Ring Scale", "Dropped by Sythra, the Ringed Coil"),
    "drum_hide": ("Drum Hide", "Dropped by Orc War Drummers"),
    "highcaller_horn": ("Highcaller's Horn", "Dropped by Urzhak, the Orc Highcaller"),
}
MOBS = {   # id: (name, kind, weak, resist)
    "amberjaw_worker": ("Amberjaw Worker", "beast", ["fire", "blunt"], ["blight"]),
    "amberjaw_soldier": ("Amberjaw Soldier", "beast", ["fire", "blunt"], ["slash", "blight"]),
    "amberjaw_spitter": ("Amberjaw Spitter", "beast", ["fire", "pierce"], ["blight"]),
    "amberjaw_drone": ("Amberjaw Drone", "beast", ["fire", "pierce"], ["blight"]),
    "ossara": ("Ossara, the Brood Queen", "beast", ["fire", "pierce"], ["blight"]),
    "veyrax": ("Veyrax, the Heir of the Nest", "beast", ["frost", "blunt"], ["blight", "pierce"]),
    "webstalker": ("Webstalker", "beast", ["fire", "blunt"], ["pierce"]),
    "velmira": ("Velmira, the Pale Weaver", "beast", ["fire", "blunt"], ["pierce", "frost"]),
    "mire_adder": ("Mire Adder", "beast", ["frost", "slash"], ["blight"]),
    "sythra": ("Sythra, the Ringed Coil", "beast", ["frost", "slash"], ["blight"]),
    "orc_drummer": ("Orc War Drummer", "orc", ["slash", "fire"], ["blunt"]),
    "urzhak": ("Urzhak, the Orc Highcaller", "orc", ["pierce", "frost"], ["fire"]),
}
LINES = {
    "message.projectzero.ossara.phase_two": "Ossara shrieks. Something answers from every egg in the chamber.",
    "message.projectzero.veyrax.hatch": "The queen is dead. In the amber behind her, something opens its eyes.",
    "message.projectzero.veyrax.phase_two": "Veyrax has learned your rhythm. Now he hunts from above.",
    "message.projectzero.velmira.phase_two": "Velmira cuts her threads. The roof is coming down in silk.",
    "message.projectzero.sythra.phase_two": "Sythra's rings burn blue. The air turns to venom.",
    "message.projectzero.urzhak.phase_two": "Urzhak breaks the cage on his staff. The spirits are loose.",
    "itemGroup.projectzero.den": "Project Zero: Den Gates",
    "tooltip.projectzero.brood_egg": "Handle gently. Or don't, and see.",
}


def atk(mob, name, windup, signal, strike, end, recover, reach, arc, damage, poise, kb, rng, weight, cd, parry=True, lunge=0.0,
        ground=False, phase=1, chain=None, sounds=("minecraft:entity.spider.ambient", "minecraft:entity.spider.step", "minecraft:entity.player.attack.sweep"),
        projectile=None):
    o = {"type": "projectile" if projectile else "melee", "windup": windup, "signal": signal, "strike": strike, "end_pose": end, "recover": recover, "reach": reach, "arc": arc,
         "damage": damage, "poise_damage": poise, "knockback": kb, "parryable": parry, "ground_only": ground, "lunge": lunge,
         "min_range": rng[0], "max_range": rng[1], "weight": weight, "cooldown": cd, "min_phase": phase}
    if chain: o["chain"] = chain
    if projectile: o["projectile"] = projectile
    o["sounds"] = {"windup": sounds[0], "signal": sounds[1], "strike": sounds[2], "impact": "minecraft:entity.player.attack.strong"}
    dump(D / f"projectzero/enemy_attacks/{mob}/{name}.json", o)


def attacks():
    chit = ("minecraft:entity.silverfish.ambient", "minecraft:entity.spider.step", "minecraft:entity.evoker_fangs.attack")
    spit = ("minecraft:entity.llama.ambient", "minecraft:entity.slime.squish_small", "minecraft:entity.llama.spit")
    heavy = ("minecraft:entity.ravager.ambient", "minecraft:entity.ravager.step", "minecraft:entity.generic.explode")
    call = ("minecraft:entity.ravager.roar", "minecraft:entity.evoker.prepare_summon", "minecraft:entity.evoker.cast_spell")
    swish = ("minecraft:entity.phantom.flap", "minecraft:entity.phantom.swoop", "minecraft:entity.player.attack.sweep")
    hiss = ("minecraft:entity.cat.hiss", "minecraft:entity.llama.spit", "minecraft:entity.evoker_fangs.attack")
    orc = ("minecraft:entity.piglin_brute.angry", "minecraft:entity.piglin_brute.ambient", "minecraft:entity.player.attack.sweep")
    fire = ("minecraft:entity.blaze.ambient", "minecraft:item.firecharge.use", "minecraft:entity.blaze.shoot")
    # ---- ants
    atk("amberjaw_worker", "mandible_snap", 9, 5, 3, 4, 13, 2.0, 80, 1.0, 7, 0.25, (0, 2.6), 40, 26, lunge=0.45, sounds=chit)
    atk("amberjaw_soldier", "great_snap", 14, 6, 3, 6, 20, 2.8, 100, 1.35, 16, 0.6, (0, 3.2), 40, 30, lunge=0.4, sounds=chit)
    atk("amberjaw_soldier", "ram", 16, 7, 8, 6, 26, 2.2, 90, 1.2, 20, 1.2, (3.5, 9), 26, 90, parry=False, lunge=1.35, sounds=heavy)
    atk("amberjaw_spitter", "acid_spit", 16, 7, 2, 6, 24, 1.5, 40, 0.0, 0, 0.0, (4, 15), 40, 50, sounds=spit)
    atk("amberjaw_spitter", "mandible_snap", 10, 5, 3, 4, 16, 2.0, 80, 0.8, 7, 0.4, (0, 2.6), 30, 30, sounds=chit)
    atk("amberjaw_drone", "sting_dive", 10, 6, 5, 4, 18, 2.0, 90, 1.0, 6, 0.2, (0, 4.5), 40, 36, lunge=0.8, sounds=("minecraft:entity.bee.loop_aggressive", "minecraft:entity.bee.hurt", "minecraft:entity.bee.sting"))
    # ---- Ossara
    atk("ossara", "royal_snap", 14, 6, 3, 6, 18, 5.2, 80, 1.1, 16, 0.6, (0, 5.4), 30, 30, lunge=0.3, sounds=chit)
    atk("ossara", "arm_rake", 15, 6, 3, 6, 10, 5.6, 130, 1.0, 14, 0.7, (0, 5.6), 34, 44, chain="arm_crush", sounds=orc)
    atk("ossara", "arm_crush", 11, 5, 3, 9, 26, 5.8, 100, 1.35, 22, 0.9, (0, 5.8), 0, 60, sounds=heavy)
    atk("ossara", "gore_charge", 20, 8, 12, 8, 34, 4.2, 90, 1.5, 28, 1.6, (6.5, 18), 26, 160, parry=False, lunge=1.7, sounds=heavy)
    atk("ossara", "acid_fan", 18, 8, 2, 8, 24, 1.5, 40, 0.0, 0, 0.0, (6, 24), 26, 100, sounds=spit)
    atk("ossara", "belly_quake", 20, 8, 3, 8, 30, 6.6, 360, 1.2, 24, 1.2, (0, 6), 18, 140, parry=False, ground=True, sounds=heavy)
    atk("ossara", "brood_call", 24, 8, 4, 12, 26, 1.0, 20, 0.0, 0, 0.0, (0, 30), 22, 380, parry=False, sounds=call)
    # ---- Veyrax
    atk("veyrax", "rend", 9, 5, 3, 3, 8, 3.8, 110, 0.75, 9, 0.2, (0, 4), 40, 24, lunge=0.5, chain="back_rend", sounds=swish)
    atk("veyrax", "back_rend", 6, 4, 3, 3, 10, 3.8, 110, 0.75, 9, 0.2, (0, 4), 0, 20, lunge=0.5, chain="cross_cut", sounds=swish)
    atk("veyrax", "cross_cut", 10, 6, 3, 8, 24, 4.2, 120, 1.2, 18, 0.8, (0, 4.4), 0, 40, lunge=0.6, sounds=swish)
    atk("veyrax", "blade_lunge", 14, 7, 5, 6, 22, 3.6, 70, 1.25, 18, 0.7, (5, 15), 34, 70, lunge=2.1, sounds=swish)
    atk("veyrax", "tail_pierce", 12, 6, 3, 6, 20, 5.0, 40, 1.1, 12, 0.3, (2.5, 5.2), 24, 80, parry=False, sounds=chit)
    atk("veyrax", "wing_burst", 14, 6, 3, 6, 22, 5.0, 360, 0.7, 10, 2.0, (0, 3.2), 14, 160, parry=False, sounds=swish)
    atk("veyrax", "sky_fall", 14, 14, 6, 8, 26, 1.0, 20, 0.0, 0, 0.0, (4, 20), 32, 140, parry=False, phase=2, sounds=swish)
    # ---- spiders
    atk("webstalker", "fang_snap", 9, 5, 3, 4, 14, 2.1, 80, 0.9, 7, 0.25, (0, 2.6), 36, 28, sounds=chit)
    atk("webstalker", "spring", 14, 6, 8, 5, 22, 2.0, 120, 1.2, 14, 0.5, (3.5, 9), 40, 60, sounds=("minecraft:entity.spider.ambient", "minecraft:entity.spider.hurt", "minecraft:entity.phantom.swoop"))
    atk("velmira", "fang_bite", 14, 6, 3, 6, 18, 4.4, 70, 1.15, 16, 0.4, (0, 4.6), 30, 34, lunge=0.4, sounds=chit)
    atk("velmira", "leg_rake", 13, 6, 3, 5, 10, 5.6, 110, 0.9, 13, 0.5, (0, 5.8), 36, 36, chain="leg_rake_back", sounds=swish)
    atk("velmira", "leg_rake_back", 9, 5, 3, 7, 22, 5.6, 110, 1.0, 14, 0.6, (0, 5.8), 0, 40, sounds=swish)
    atk("velmira", "silk_net", 14, 6, 1, 6, 20, 16, 70, 0.5, 4, 0.0, (5, 20), 28, 110, sounds=("minecraft:block.wool.place", "minecraft:entity.spider.ambient", "minecraft:entity.arrow.shoot"),
        projectile={"entity": P + "web_snare", "speed": 1.2, "inaccuracy": 1.0, "gravity": True, "count": 3, "spread": 14.0})
    atk("velmira", "silk_drop", 16, 15, 6, 8, 26, 1.0, 20, 0.0, 0, 0.0, (5, 18), 28, 150, parry=False, sounds=swish)
    atk("velmira", "brood_call", 20, 8, 4, 10, 24, 1.0, 20, 0.0, 0, 0.0, (0, 30), 14, 420, parry=False, sounds=call)
    atk("velmira", "silk_fall", 20, 8, 4, 10, 26, 1.0, 20, 0.0, 0, 0.0, (0, 24), 26, 240, parry=False, phase=2, sounds=call)
    # ---- snakes
    atk("mire_adder", "fang_flick", 8, 5, 3, 4, 14, 2.2, 60, 0.9, 5, 0.1, (0, 2.8), 40, 28, sounds=hiss)
    atk("mire_adder", "lash", 11, 6, 5, 4, 18, 2.0, 80, 1.1, 8, 0.3, (3, 6.5), 26, 60, sounds=hiss)
    atk("sythra", "fang_strike", 13, 5, 3, 6, 18, 6.4, 45, 1.2, 16, 0.5, (0, 6.8), 40, 34, lunge=0.5, sounds=hiss)
    atk("sythra", "tail_whirl", 17, 7, 4, 7, 24, 7.0, 360, 1.0, 18, 1.1, (0, 6.5), 26, 90, parry=False, ground=True, sounds=heavy)
    atk("sythra", "closing_coils", 16, 14, 4, 9, 30, 4.4, 360, 1.5, 26, 0.3, (0, 7), 20, 200, parry=False, sounds=hiss)
    atk("sythra", "venom_fan", 16, 7, 2, 7, 22, 1.5, 40, 0.0, 0, 0.0, (6, 24), 30, 90, sounds=spit)
    atk("sythra", "venom_rain", 20, 8, 4, 10, 26, 1.0, 20, 0.0, 0, 0.0, (0, 26), 28, 240, parry=False, phase=2, sounds=call)
    # ---- orcs
    atk("orc_drummer", "club_fall", 14, 6, 3, 6, 22, 3.0, 100, 1.15, 16, 0.6, (0, 3.2), 40, 40, sounds=orc)
    atk("urzhak", "staff_sweep", 14, 6, 3, 6, 18, 4.8, 140, 1.0, 15, 0.9, (0, 5), 36, 34, sounds=orc)
    atk("urzhak", "staff_quake", 18, 7, 3, 8, 28, 5.6, 360, 1.25, 24, 1.3, (0, 5), 24, 110, parry=False, ground=True, sounds=heavy)
    atk("urzhak", "ember_fan", 14, 6, 2, 6, 20, 1.5, 40, 0.0, 0, 0.0, (4, 24), 34, 70, sounds=fire)
    atk("urzhak", "walking_fire", 18, 8, 3, 8, 24, 1.5, 40, 0.0, 0, 0.0, (4, 20), 30, 120, parry=False, sounds=fire)
    atk("urzhak", "war_call", 22, 8, 4, 10, 24, 1.0, 20, 0.0, 0, 0.0, (0, 30), 20, 420, parry=False, sounds=call)


def add_tag(path, values):
    t = json.loads(path.read_text()) if path.exists() else {"values": []}
    new = [v for v in values if v not in t["values"]]
    if new or not path.exists():
        t["values"] += new
        dump(path, t)


def recipe(name, pattern, key, out, count=1, comps=None):
    r = {"id": out, "count": count}
    if comps: r["components"] = comps
    dump(D / f"projectzero/recipe/{name}.json", {"type": "minecraft:crafting_shaped", "category": "misc", "pattern": pattern,
         "key": {k: {"item": v} for k, v in key.items()}, "result": r})


def data():
    lf = A / "lang/en_us.json"
    lang = json.loads(lf.read_text(encoding="utf-8"))
    before = dict(lang)
    for n, label in {**CUBES, **SHAPED}.items():
        lang.setdefault(f"block.projectzero.{n}", label)
        if n in ("brood_egg", "silk_cocoon"): continue
        dump(D / f"projectzero/loot_table/blocks/{n}.json", {"type": "minecraft:block", "pools": [{"rolls": 1, "entries": [{"type": "minecraft:item", "name": P + n}], "conditions": [{"condition": "minecraft:survives_explosion"}]}]})
    silk = {"condition": "minecraft:match_tool", "predicate": {"predicates": {"minecraft:enchantments": [{"enchantments": "minecraft:silk_touch", "levels": {"min": 1}}]}}}
    for n, extra in (("brood_egg", [("minecraft:honeycomb", 3, 1, 1)]),
                     ("silk_cocoon", [("minecraft:string", 6, 1, 3), ("minecraft:bone", 4, 1, 3), (P + "mana_crystal_shard", 3, 1, 2), ("minecraft:iron_ingot", 3, 1, 3), ("minecraft:emerald", 2, 1, 2),
                                      ("minecraft:golden_apple", 1, 1, 1)])):
        entries = [{"type": "minecraft:item", "name": i, "weight": w, "functions": [{"function": "minecraft:set_count", "count": {"type": "minecraft:uniform", "min": a, "max": b}}]} for i, w, a, b in extra]
        if n == "brood_egg": entries.append({"type": "minecraft:empty", "weight": 5})
        dump(D / f"projectzero/loot_table/blocks/{n}.json", {"type": "minecraft:block", "pools": [
            {"rolls": 1, "entries": [{"type": "minecraft:item", "name": P + n}], "conditions": [silk]},
            {"rolls": 1 if n == "brood_egg" else {"type": "minecraft:uniform", "min": 1, "max": 2}, "entries": entries, "conditions": [{"condition": "minecraft:inverted", "term": silk}]}]})
    for n, (label, src) in PARTS.items():
        lang.setdefault(f"item.projectzero.{n}", label)
        lang.setdefault(f"tooltip.projectzero.source.{n}", src)
        dump(A / f"models/item/{n}.json", {"parent": "minecraft:item/generated", "textures": {"layer0": f"{P}item/{n}"}})
    for n, (label, kind, weak, resist) in MOBS.items():
        lang.setdefault(f"entity.projectzero.{n}", label)
        lang.setdefault(f"item.projectzero.{n}_spawn_egg", f"{label.split(',')[0]} Spawn Egg")
        dump(A / f"models/item/{n}_spawn_egg.json", {"parent": "minecraft:item/template_spawn_egg"})
        dump(D / f"projectzero/affinities/{n}.json", {"kind": kind, "weak": weak, "resist": resist})
    lang.setdefault("entity.projectzero.den_glob", "Spittle")
    for k, v in LINES.items(): lang.setdefault(k, v)
    if lang != before: lf.write_text(json.dumps(lang, indent=2, ensure_ascii=False) + "\n", encoding="utf-8")
    for mob, item, lo, hi in (("amberjaw_worker", "amberjaw_plate", 0, 1), ("amberjaw_soldier", "amberjaw_plate", 1, 2), ("amberjaw_drone", "amberjaw_plate", 0, 1),
                              ("amberjaw_spitter", "acid_gland", 0, 1), ("ossara", "queen_amber", 2, 3), ("veyrax", "heir_blade", 2, 2), ("webstalker", "stalker_eye", 0, 2),
                              ("velmira", "pale_silk", 2, 4), ("mire_adder", "adder_fang", 0, 2), ("sythra", "ring_scale", 2, 3), ("orc_drummer", "drum_hide", 1, 1), ("urzhak", "highcaller_horn", 1, 2)):
        dump(D / f"projectzero/loot_table/entities/{mob}.json", {"type": "minecraft:entity", "pools": [{"rolls": 1, "entries": [{"type": "minecraft:item", "name": P + item, "functions": [
            {"function": "minecraft:set_count", "count": {"type": "minecraft:uniform", "min": lo, "max": hi}},
            {"function": "minecraft:enchanted_count_increase", "enchantment": "minecraft:looting", "count": {"type": "minecraft:uniform", "min": 0, "max": 1}}]}]}]})
    bosses = ("ossara", "veyrax", "velmira", "sythra", "urzhak")
    add_tag(D / "projectzero/tags/entity_type/gate_monsters.json", [P + m for m in MOBS])
    add_tag(D / "projectzero/tags/entity_type/bosses.json", [P + m for m in bosses])
    add_tag(D / "forge/tags/entity_type/bosses.json", [P + m for m in bosses])
    add_tag(D / "minecraft/tags/entity_type/fall_damage_immune.json", [P + "veyrax", P + "velmira", P + "amberjaw_drone"])
    mine = D / "minecraft/tags/block/mineable"
    add_tag(mine / "pickaxe.json", [P + b for b in ("webbed_stone", "coil_stone", "coil_carving", "nest_amber", "mire_lamp", "serpent_idol", "war_brazier")])
    add_tag(mine / "shovel.json", [P + "chewed_earth"])
    add_tag(mine / "axe.json", [P + b for b in ("palisade", "hide_wall", "war_drum", "war_banner", "brood_comb")])
    recipe("shield_from_amberjaw_plates", ["PIP", "PPP", " P "], {"P": P + "amberjaw_plate", "I": "minecraft:iron_ingot"}, "minecraft:shield")
    recipe("poison_splash_from_acid_gland", ["GAG", " B "], {"G": "minecraft:gunpowder", "A": P + "acid_gland", "B": "minecraft:glass_bottle"}, "minecraft:splash_potion", 1, {"minecraft:potion_contents": {"potion": "minecraft:poison"}})
    recipe("nest_amber", ["RHR", "HQH", "RHR"], {"R": P + "nest_resin", "H": "minecraft:honeycomb", "Q": P + "queen_amber"}, P + "nest_amber", 16)
    recipe("sword_from_heir_blades", ["B", "B", "R"], {"B": P + "heir_blade", "R": "minecraft:blaze_rod"}, "minecraft:diamond_sword", 1, {"minecraft:enchantments": {"levels": {"minecraft:sharpness": 5, "minecraft:unbreaking": 3}}})
    recipe("spyglass_from_stalker_eye", ["E", "C", "C"], {"E": P + "stalker_eye", "C": "minecraft:copper_ingot"}, "minecraft:spyglass")
    recipe("silk_bale", ["SSS", "SSS", "SSS"], {"S": "minecraft:string"}, P + "silk_bale", 2)
    recipe("glow_silk", ["SGS", "GPG", "SGS"], {"S": P + "silk_bale", "G": "minecraft:glowstone_dust", "P": P + "pale_silk"}, P + "glow_silk", 12)
    recipe("poison_arrows_from_adder_fang", ["AAA", "AFA", "AAA"], {"A": "minecraft:arrow", "F": P + "adder_fang"}, "minecraft:tipped_arrow", 8, {"minecraft:potion_contents": {"potion": "minecraft:poison"}})
    recipe("mire_lamp", ["TGT", "GRG", "TGT"], {"T": "minecraft:string", "G": "minecraft:green_stained_glass", "R": P + "ring_scale"}, P + "mire_lamp", 12)
    recipe("coil_carving", ["C", "C"], {"C": P + "coil_stone"}, P + "coil_carving", 2)
    recipe("coil_stone", ["SBS", "BSB", "SBS"], {"S": "minecraft:stone_bricks", "B": "minecraft:slime_ball"}, P + "coil_stone", 8)
    recipe("war_drum", ["HHH", "P P", "PPP"], {"H": P + "drum_hide", "P": "minecraft:spruce_planks"}, P + "war_drum")
    recipe("hide_wall", ["LSL", "SDS", "LSL"], {"L": "minecraft:leather", "S": "minecraft:stick", "D": P + "drum_hide"}, P + "hide_wall", 16)
    recipe("war_banner", ["SSS", "WHW", "W W"], {"S": "minecraft:stick", "W": "minecraft:red_wool", "H": P + "highcaller_horn"}, P + "war_banner", 6)
    recipe("war_brazier", ["I I", "ICI", "I I"], {"I": "minecraft:iron_ingot", "C": "minecraft:campfire"}, P + "war_brazier")
    recipe("palisade", ["S S", "L L"], {"S": "minecraft:stick", "L": "minecraft:stripped_spruce_log"}, P + "palisade", 4)


if __name__ == "__main__":
    for f in (chewed_earth, brood_comb, nest_amber, nest_resin, brood_egg, webbed_stone, silk_bale, glow_silk, silk_cocoon, silk_drape, coil_stone,
              coil_carving, mire_lamp, shed_skin, serpent_idol, palisade, hide_wall, war_brazier, war_drum, war_banner, parts, models, attacks, data): f()
