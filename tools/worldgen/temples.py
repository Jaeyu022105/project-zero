"""Temples of the third continent (DESIGN-DOCUMENT §36e), written as data for LandmarkTemplate.java.

  hanging_cloister   three halls at three heights on stilts, their backs cut into a cliff (site "cliff")
  cloudcrown_temple  a walled court on a summit: gate, two terraces, a double-roofed hall, a bell and old pines (site "summit")
  lantern_pagoda     a seven-storey pagoda with a lantern at every corner, for valleys and highlands
  sky_river_court    the long dragon Rainmane's home: a round lake court ringed by twelve pillars with stone dragons on them

Coordinates as in landmarks.py: y = 0 is the first block above the ground, and cells never set keep the world's block.
In hanging_cloister z = 0 is the open side and the cliff is behind; cells set to air are cut out of the rock.

Run:  python tools/worldgen/temples.py [--preview OUT_DIR] [name ...]
"""
import math
import random
import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))
import stationkit  # noqa: E402
from stationkit import AIR, Template, preview, st  # noqa: E402

OUT = Path("src/main/resources/data/projectzero/landmarks")
P = "projectzero:"
JADE, SLATE, VERMILION = P + "jade_roof_tile", P + "slate_roof_tile", P + "vermilion_roof_tile"
POST = st("stripped_mangrove_log", axis="y")
BEAM, LATTICE = st(P + "court_lacquer"), st(P + "court_lattice")
PLASTER, PLANK, DARK = st("calcite"), st("spruce_planks"), st("dark_oak_planks")
LIME, BRICK = st(P + "limestone"), st("stone_bricks")
GLOW = st(P + "spirit_lantern", hanging="false")
GLOW_DOWN = st(P + "spirit_lantern", hanging="true")
RAIL = st("mangrove_fence")
CHEST_LOOT = "projectzero:chests/sky_temple"

stationkit.COLORS.update({
    P + "jade_roof_tiles": (38, 120, 92), P + "slate_roof_tiles": (66, 72, 86), P + "vermilion_roof_tiles": (196, 62, 34),
    P + "court_lacquer": (140, 28, 28), P + "court_lattice": (226, 206, 164), P + "limestone": (184, 176, 160),
    P + "spirit_lantern": (250, 220, 130), P + "name_bell": (150, 120, 60), P + "hanji_lantern": (250, 200, 90),
    "stripped_mangrove_log": (126, 48, 44), "calcite": (223, 224, 220), "spruce_leaves": (60, 95, 60), "water": (52, 88, 170),
    "snow": (246, 250, 250), "dark_prismarine": (51, 91, 75), "prismarine_bricks": (99, 172, 158), "ladder": (150, 115, 70),
    "polished_diorite": (192, 193, 195), "candle": (230, 210, 170), P + "lair_heart": (90, 220, 240), "campfire": (120, 80, 40),
    "ochre_froglight": (250, 236, 190), "mangrove_fence": (117, 54, 48), "stripped_dark_oak_wood": (96, 76, 49),
})
stationkit.PZ_PARTIAL |= {P + "spirit_lantern", P + "name_bell"}


def stairs(mat, facing, half="bottom", shape="straight"):
    return st(mat + "_stairs", facing=facing, half=half, shape=shape, waterlogged="false")


def slab(mat, typ="bottom"):
    return st(mat + "_slab", type=typ, waterlogged="false")


def uphill(dw, de, dn, ds):
    """Stair facing (and corner shape) on a hipped roof from the insets to its four edges."""
    d = min(dw, de, dn, ds)
    w, e, n, s = dw == d, de == d, dn == d, ds == d
    if n and w and not (s or e):
        return "south", "outer_left"
    if n and e and not (s or w):
        return "south", "outer_right"
    if s and w and not (n or e):
        return "north", "outer_right"
    if s and e and not (n or w):
        return "north", "outer_left"
    return ("east" if w and not e else "west" if e and not w else "south" if n and not s else "north"), "straight"


def roof(t, x0, z0, x1, z1, y, mat, stop=None, crest=True):
    """
    A hipped roof over the eave rectangle: nearly flat at the eaves, steeper toward the ridge, corners swept up.
    stop: how many courses to lay before a storey above takes over. Returns the y above its highest block.
    """
    tiles = st(mat + "s")
    deepest = min(x1 - x0, z1 - z0) // 2
    last = deepest if stop is None else min(stop, deepest)
    top = y
    rise = [0, 1, 2] + [2 * k for k in range(2, 60)]            # in half blocks
    for x in range(x0, x1 + 1):
        for z in range(z0, z1 + 1):
            dw, de, dn, ds = x - x0, x1 - x, z - z0, z1 - z
            d = min(dw, de, dn, ds)
            if d > last:
                continue
            v = rise[d]
            corner = max(min(dw, de), min(dn, ds))              # 0 at the corner tip
            if d == 0:
                v += 2 if corner == 0 else 1 if corner <= 2 else 0
            elif d == 1 and corner <= 2:
                v += 1
            cy = y + v // 2
            if stop is None and d == deepest and crest:         # the ridge
                t.set(x, cy, z, tiles)
                t.set(x, cy + 1, z, slab(mat))
                top = max(top, cy + 2)
            elif v % 2:
                t.set(x, cy, z, slab(mat, "top"))
            elif d < 2:
                t.set(x, cy, z, slab(mat))
            else:
                facing, shape = uphill(dw, de, dn, ds)
                t.set(x, cy, z, stairs(mat, facing, shape=shape))
            top = max(top, cy + 1)
    if stop is None and crest:                                  # ridge ends turn up
        ry = y + rise[deepest] // 2 + 1
        if x1 - x0 >= z1 - z0:
            zs = range(z0 + deepest, z1 - deepest + 1)
            for z in zs:
                t.set(x0 + deepest, ry, z, stairs(mat, "west"))
                t.set(x1 - deepest, ry, z, stairs(mat, "east"))
        else:
            for x in range(x0 + deepest, x1 - deepest + 1):
                t.set(x, ry, z0 + deepest, stairs(mat, "north"))
                t.set(x, ry, z1 - deepest, stairs(mat, "south"))
    return top


def lanterns(t, x0, z0, x1, z1, y):
    """A lantern under each corner of an eave rectangle."""
    for x in (x0 + 1, x1 - 1):
        for z in (z0 + 1, z1 - 1):
            if t.get(x, y - 1, z) in (None, AIR):
                t.set(x, y - 1, z, GLOW_DOWN)


def storey(t, x0, z0, x1, z1, y, h, doors=(), step=4, inside=True):
    """Walls of one storey: red posts, plaster below, paper lattice, a painted beam on top. y is the first block over the floor."""
    if inside:
        t.box(x0 + 1, y, z0 + 1, x1 - 1, y + h - 1, z1 - 1, AIR)
    cx, cz = (x0 + x1) // 2, (z0 + z1) // 2
    for x in range(x0, x1 + 1):
        for z in range(z0, z1 + 1):
            if x not in (x0, x1) and z not in (z0, z1):
                continue
            along = x - cx if z in (z0, z1) else z - cz
            corner = x in (x0, x1) and z in (z0, z1)
            post = corner or (along % step == step // 2)
            side = "north" if z == z0 else "south" if z == z1 else "west" if x == x0 else "east"
            for k in range(h):
                if k == h - 1:
                    s = BEAM
                elif post:
                    s = POST
                elif side in doors and abs(along) <= 1 and k < min(3, h - 1):
                    s = AIR
                elif k == 0:
                    s = PLASTER
                else:
                    s = LATTICE
                t.set(x, y + k, z, s)


def brackets(t, x0, z0, x1, z1, y):
    """Upside-down stairs under the eaves, all round the outside of a wall."""
    for x in range(x0, x1 + 1):
        t.set(x, y, z0 - 1, stairs("mangrove", "south", "top"))
        t.set(x, y, z1 + 1, stairs("mangrove", "north", "top"))
    for z in range(z0, z1 + 1):
        t.set(x0 - 1, y, z, stairs("mangrove", "east", "top"))
        t.set(x1 + 1, y, z, stairs("mangrove", "west", "top"))


def hall(t, x0, z0, x1, z1, y, h, mat, over=3, upper=True, doors=("north",), step=4):
    """A temple hall. With upper, a short second storey stands on the first roof and carries the main one."""
    t.box(x0, y - 1, z0, x1, y - 1, z1, PLANK)
    storey(t, x0, z0, x1, z1, y, h, doors, step)
    brackets(t, x0, z0, x1, z1, y + h - 1)
    e = (x0 - over, z0 - over, x1 + over, z1 + over)
    if not upper:
        top = roof(t, *e, y + h, mat)
        t.box(x0 + 1, y + h, z0 + 1, x1 - 1, y + h, z1 - 1, DARK)
        lanterns(t, *e, y + h)
        return top
    roof(t, *e, y + h, mat, stop=over + 1)
    lanterns(t, *e, y + h)
    ux0, uz0, ux1, uz1 = x0 + 2, z0 + 2, x1 - 2, z1 - 2
    uy = y + h
    t.box(x0 + 1, uy, z0 + 1, x1 - 1, uy + 6, z1 - 1, AIR)
    roof(t, *e, y + h, mat, stop=over + 1)
    for x in range(ux0, ux1 + 1):
        for z in range(uz0, uz1 + 1):
            if x in (ux0, ux1) or z in (uz0, uz1):
                t.box(x, uy, z, x, uy + 3, z, DARK)
                t.box(x, uy + 4, z, x, uy + 5, z, LATTICE if (x + z) % 3 else POST)
                t.set(x, uy + 6, z, BEAM)
    brackets(t, ux0, uz0, ux1, uz1, uy + 6)
    u = (ux0 - over, uz0 - over, ux1 + over, uz1 + over)
    top = roof(t, *u, uy + 7, mat)
    t.box(ux0 + 1, uy + 7, uz0 + 1, ux1 - 1, uy + 7, uz1 - 1, DARK)
    lanterns(t, *u, uy + 7)
    return top


def altar(t, x, y, z, facing="north"):
    """A low altar with candles before a seated figure; the open side is `facing`."""
    for dx in (-2, -1, 0, 1, 2):
        t.set(x + dx, y, z, stairs("dark_oak", facing, "top"))
    for dx in (-2, 2):
        t.set(x + dx, y + 1, z, st("candle", candles=3, lit="true", waterlogged="false"))
    t.set(x, y + 1, z, st("candle", candles=4, lit="true", waterlogged="false"))
    back = z + 2 if facing == "north" else z - 2
    t.box(x - 1, y, back, x + 1, y, back, st("polished_diorite"))
    t.set(x, y + 1, back, st("chiseled_quartz_block"))
    t.set(x, y + 2, back, st("ochre_froglight", axis="y"))
    t.set(x - 1, y + 1, back, stairs("quartz", "east"))
    t.set(x + 1, y + 1, back, stairs("quartz", "west"))


def pine(t, x, y, z, seed, h=9):
    """A temple pine: a bent trunk with flat pads, like MountainPineFeature's."""
    r = random.Random(seed)
    a = r.random() * math.tau
    lx, lz = math.cos(a) * h * 0.3, math.sin(a) * h * 0.3
    log = st("spruce_log", axis="y")
    leaf = st("spruce_leaves", persistent="true", distance=1, waterlogged="false")

    def pad(cx, cy, cz, rad):
        for dx in range(-4, 5):
            for dz in range(-4, 5):
                for k, q in enumerate((rad, rad * 0.6)):
                    if dx * dx + dz * dz <= q * q and t.get(cx + dx, cy + k, cz + dz) in (None, AIR):
                        t.set(cx + dx, cy + k, cz + dz, leaf)

    for k in range(h):
        b = (k / h) ** 2 * (3 - 2 * k / h)
        px, pz = x + round(lx * b), z + round(lz * b)
        t.set(px, y + k, pz, log)
        if k and (px, pz) != last:
            t.set(px, y + k - 1, pz, log)
            t.set(last[0], y + k, last[1], log)
        last = (px, pz)
    pad(last[0], y + h - 1, last[1], 3.3)
    for f, s in ((0.45, 1), (0.7, -1)):
        k = int(h * f)
        ox, oz = round(-math.sin(a) * 2.4 * s), round(math.cos(a) * 2.4 * s)
        for q in (1, 2):
            t.set(x + ox * q // 2, y + k, z + oz * q // 2, st("spruce_log", axis="x" if abs(ox) > abs(oz) else "z"))
        pad(x + ox, y + k + 1, z + oz, 2.5)


def lamp_post(t, x, y, z):
    t.set(x, y, z, st("stone_brick_wall"))
    t.set(x, y + 1, z, st("stone_brick_wall"))
    t.set(x, y + 2, z, GLOW)


# ======================================================================== 1. the hanging cloister
def hanging_cloister():
    w, d = 62, 24
    t = Template("hanging_cloister", w, d, -8, 40)
    t.keep_all = True
    # deck x0, x1, y of its walking level, hall (x0, z0, x1, z1), storeys
    parts = [(2, 21, 7), (22, 41, 0), (42, 59, 4)]
    for x0, x1, y in parts:                                      # the space each deck stands in, cut out of the rock
        t.box(x0, y, 1, x1, y + 5, 21, AIR)
        t.box(x0, y - 1, 3, x1, y - 1, 21, PLANK)
        t.box(x0, y - 2, 3, x1, y - 2, 3, DARK)
        for x in range(x0, x1 + 1):
            t.set(x, y - 1, 3, DARK)
            t.set(x, y, 3, RAIL)
            if (x - x0) % 5 == 2:
                t.set(x, y, 3, POST)
                t.set(x, y + 1, 3, GLOW)
        for x in range(x0 + 2, x1, 5):                           # stilts, carried down to whatever is below
            for z in (4, 9):
                t.box(x, t.ymin, z, x, y - 2, z, POST)
            for z in range(5, 9):
                t.set(x, y - 2, z, st("stripped_mangrove_log", axis="z"))
            t.set(x, y - 3, 5, stairs("mangrove", "north", "top"))
            t.set(x, y - 3, 8, stairs("mangrove", "south", "top"))
    # west hall, high up
    t.box(3, 7, 4, 21, 24, 20, AIR)
    hall(t, 6, 8, 18, 17, 7, 5, SLATE)
    altar(t, 12, 7, 14)
    # the tall middle hall: two full storeys and the double roof
    t.box(22, 0, 4, 41, 32, 21, AIR)
    t.box(25, -1, 7, 38, -1, 19, PLANK)
    storey(t, 25, 8, 39, 19, 0, 6, ("north",))
    brackets(t, 25, 8, 39, 19, 5)
    t.box(23, 6, 5, 40, 6, 20, DARK)                             # balcony round the second storey
    for x in range(23, 41):
        t.set(x, 7, 5, RAIL)
    for z in range(5, 21):
        t.set(23, 7, z, RAIL)
        t.set(40, 7, z, RAIL)
    t.box(26, 6, 9, 38, 6, 18, PLANK)
    hall(t, 26, 9, 38, 18, 7, 5, JADE)
    for k in range(6):                                           # stair to the second storey, inside the east wall
        t.set(37, k, 10 + k, stairs("spruce", "south"))
        for y in range(k):
            t.set(37, y, 10 + k, PLANK)
        t.box(37, k + 1, 10 + k, 37, 6, 10 + k, AIR)
    altar(t, 31, 0, 15)
    t.set(27, 0, 17, st("chest", facing="north", type="single", waterlogged="false"))
    t.add_mark("chests", [27, 0, 17, CHEST_LOOT])
    t.set(28, 7, 17, st("chest", facing="north", type="single", waterlogged="false"))
    t.add_mark("chests", [28, 7, 17, CHEST_LOOT])
    for x in (30, 32, 34):                                       # sleeping mats and a reading desk upstairs
        t.set(x, 7, 16, st("white_carpet"))
        t.set(x, 7, 15, st("red_carpet"))
    t.set(29, 7, 11, st("lectern", facing="south", has_book="false", powered="false"))
    t.set(31, 11, 13, GLOW_DOWN)
    t.set(31, 5, 12, GLOW_DOWN)
    # east tower: three storeys, each smaller
    t.box(43, 4, 4, 59, 32, 20, AIR)
    y = 4
    for k, inset in enumerate((0, 1, 2)):
        x0, z0, x1, z1 = 46 + inset, 8 + inset, 56 - inset, 18 - inset
        t.box(x0, y - 1, z0, x1, y - 1, z1, PLANK)
        storey(t, x0, z0, x1, z1, y, 5, ("north",) if k == 0 else ())
        brackets(t, x0, z0, x1, z1, y + 4)
        e = (x0 - 3, z0 - 3, x1 + 3, z1 + 3)
        roof(t, *e, y + 5, JADE if k == 2 else SLATE, stop=None if k == 2 else 3)
        lanterns(t, *e, y + 5)
        t.set(x1 - 1, y, z1 - 1, st("ladder", facing="west", waterlogged="false"))
        for q in range(5):
            t.set(x1 - 1, y + q, z1 - 1, st("ladder", facing="north", waterlogged="false"))
        y += 6
        if k < 2:
            t.box(x0 + 1, y - 1, z0 + 1, x1 - 1, y - 1, z1 - 1, PLANK)
            t.set(x1 - 1, y - 1, z1 - 1, st("ladder", facing="north", waterlogged="false"))
    t.set(51, 4, 13, st(P + "name_bell", facing="north", rung="false"))
    # steps between the decks, along the rail side
    for k in range(7):                                           # 0 up to 7, west
        for z in (5, 6):
            t.set(28 - k, k, z, stairs("spruce", "west"))
            for y in range(k):
                t.set(28 - k, y, z, PLANK)
            t.box(28 - k, k + 1, z, 28 - k, k + 4, z, AIR)
    for z in (5, 6):
        t.box(21, 7, z, 22, 10, z, AIR)
        t.set(22, 6, z, PLANK)
        t.set(21, 6, z, PLANK)
    for x in range(23, 29):                                      # the balcony gives way to the steps
        for z in (5, 6):
            if t.get(x, 6, z) == DARK:
                t.set(x, 6, z, AIR if 28 - x < 6 else t.get(x, 6, z))
            t.set(x, 7, z, AIR)
        t.set(x, 7, 7, RAIL)
    for k in range(4):                                           # 0 up to 4, east
        for z in (5, 6):
            t.set(38 + k, k, z, stairs("spruce", "east"))
            for y in range(k):
                t.set(38 + k, y, z, PLANK)
            t.box(38 + k, k + 1, z, 38 + k, k + 4, z, AIR)
    # the way down: a ladder on the outer stilt of the middle deck
    lx = 24
    t.set(lx, -1, 4, POST)
    t.set(lx, 0, 3, AIR)
    t.set(lx, 1, 3, AIR)
    t.set(lx, -1, 3, st("ladder", facing="north", waterlogged="false"))
    for y in range(t.ymin, -1):
        t.set(lx, y, 3, st("ladder", facing="north", waterlogged="false"))
    t.add_mark("ladders", [lx, 3, "north"])
    return t


# ======================================================================== 2. the cloudcrown temple
def cloudcrown_temple():
    w = d = 57
    c = w // 2
    t = Template("cloudcrown_temple", w, d, -5, 36)
    t.keep_all = True
    r = random.Random(5)

    def court(x, z):                                             # a square with its corners cut
        dx, dz = abs(x - c), abs(z - c)
        return max(dx, dz, (dx + dz) * 0.72)

    for x in range(w):
        for z in range(d):
            q = court(x, z)
            if q > c:
                continue
            edge = q > c - 1.2
            t.box(x, t.ymin, z, x, -2, z, r.choice([BRICK, BRICK, LIME, st("andesite")]) if edge else st("stone"))
            t.set(x, -1, z, LIME if edge or (x + z) % 7 == 0 or abs(x - c) <= 2 else st("polished_andesite") if r.random() < 0.3 else BRICK)
            if edge:
                t.set(x, 0, z, st("stone_brick_wall"))
            elif q > c - 2.2 and (x * 7 + z * 3) % 23 == 0:
                lamp_post(t, x, 0, z)
    # upper terrace
    u0, u1, v0, v1 = c - 16, c + 16, c - 7, c + 18
    t.box(u0, 0, v0, u1, 1, v1, BRICK)
    t.box(u0, 2, v0, u1, 2, v1, LIME)
    for x in range(u0, u1 + 1):
        for z in (v0, v1):
            t.set(x, 3, z, st("stone_brick_wall"))
    for z in range(v0, v1 + 1):
        for x in (u0, u1):
            t.set(x, 3, z, st("stone_brick_wall"))
    for k in range(3):                                           # steps up to it
        for x in range(c - 3, c + 4):
            t.set(x, k, v0 - 3 + k, stairs("stone_brick", "south"))
            for y in range(k):
                t.set(x, y, v0 - 3 + k, BRICK)
    t.box(c - 3, 3, v0, c + 3, 3, v0, AIR)
    for x in (c - 4, c + 4):
        t.box(x, 0, v0 - 3, x, 1, v0 - 1, BRICK)
        lamp_post(t, x, 2, v0 - 3)
    # the great hall
    hall(t, c - 11, c - 1, c + 11, c + 13, 4, 6, JADE, over=4)
    t.box(c - 11, 3, c - 1, c + 11, 3, c + 13, PLANK)
    for x in range(c - 1, c + 2):
        t.set(x, 3, c - 2, stairs("stone_brick", "south"))
    for x in (c - 6, c + 6):                                     # pillars inside
        for z in (c + 3, c + 9):
            t.box(x, 4, z, x, 12, z, POST)
    altar(t, c, 4, c + 9)
    t.set(c, 12, c + 6, GLOW_DOWN)
    for x in (c - 9, c + 9):
        t.set(x, 4, c + 11, st("chest", facing="north", type="single", waterlogged="false"))
        t.add_mark("chests", [x, 4, c + 11, CHEST_LOOT])
        t.set(x, 4, c + 4, GLOW)
    for x in range(c - 4, c + 5, 2):
        t.set(x, 4, c + 5, st("red_carpet"))
        t.set(x, 4, c + 3, st("red_carpet"))
    # gate
    gz = 4
    for x in (c - 5, c - 2, c + 2, c + 5):
        t.box(x, 0, gz, x, 7 if abs(x - c) == 2 else 5, gz, POST)
    t.box(c - 2, 7, gz, c + 2, 7, gz, BEAM)
    t.box(c - 5, 5, gz, c - 2, 5, gz, BEAM)
    t.box(c + 2, 5, gz, c + 5, 5, gz, BEAM)
    t.box(c - 1, 6, gz, c + 1, 6, gz, LATTICE)
    roof(t, c - 4, gz - 2, c + 4, gz + 2, 8, VERMILION)
    for s in (-1, 1):
        a, b = sorted((c + 3 * s, c + 7 * s))
        roof(t, a, gz - 1, b, gz + 1, 6, VERMILION)
        t.set(c + 6 * s, 5, gz, GLOW_DOWN)
    # bell pavilion and drum pavilion, open on all sides
    for bx in (c - 19, c + 19):
        bz = c - 13
        t.box(bx - 3, 0, bz - 3, bx + 3, 0, bz + 3, LIME)
        for x in (bx - 3, bx + 3):
            for z in (bz - 3, bz + 3):
                t.box(x, 1, z, x, 4, z, POST)
        for k in range(-3, 4):
            for x, z in ((bx + k, bz - 3), (bx + k, bz + 3), (bx - 3, bz + k), (bx + 3, bz + k)):
                t.set(x, 5, z, BEAM)
        roof(t, bx - 5, bz - 5, bx + 5, bz + 5, 6, JADE)
        if bx < c:
            t.set(bx, 1, bz, st("stone_brick_wall"))
            t.set(bx, 2, bz, st(P + "name_bell", facing="south", rung="false"))
        else:
            t.box(bx, 1, bz, bx, 1, bz, st("campfire", facing="south", lit="true", signal_fire="false", waterlogged="false"))
        t.set(bx, 5, bz, DARK)
        t.set(bx, 4, bz, GLOW_DOWN)
    for i, (x, z) in enumerate(((c - 21, c + 6), (c + 21, c + 4), (c - 12, c - 14), (c + 11, c - 15), (c + 20, c + 14))):
        t.box(x - 1, -1, z - 1, x + 1, -1, z + 1, st("grass_block", snowy="false"))
        pine(t, x, 0, z, 40 + i, 8 + i % 3)
    # incense burner on the axis
    t.set(c, 0, c - 13, st("chiseled_stone_bricks"))
    t.set(c, 1, c - 13, st("campfire", facing="south", lit="true", signal_fire="false", waterlogged="false"))
    # the way down: broad steps from the gate until they meet the mountain
    for x in range(c - 2, c + 3):
        t.set(x, 0, 0, AIR)
    t.add_mark("stairs", [c - 2, c + 2, -1, -1, "stone_brick"])
    return t


# ======================================================================== 3. the lantern pagoda
def lantern_pagoda():
    w = d = 31
    c = w // 2
    t = Template("lantern_pagoda", w, d, -4, 66)
    t.keep_all = True
    for x in range(w):
        for z in range(d):
            q = max(abs(x - c), abs(z - c))
            q = max(q, (abs(x - c) + abs(z - c)) * 0.72)
            if q > c:
                continue
            t.box(x, t.ymin, z, x, -2, z, BRICK if q > c - 1.2 else st("stone"))
            t.set(x, -1, z, LIME if q > c - 1.2 or (x + z) % 5 == 0 else BRICK)
            t.box(x, 0, z, x, 1, z, AIR)
            if q <= 12:
                t.set(x, 0, z, BRICK if q > 11 else st("stone"))
                t.set(x, 1, z, LIME)
                if q > 11 and abs(x - c) > 2 and abs(z - c) > 2:
                    t.set(x, 2, z, st("stone_brick_wall"))
    for k in range(2):
        for i in range(-2, 3):
            for (x, z, f) in ((c + i, c - 14 + k, "south"), (c + i, c + 14 - k, "north"), (c - 14 + k, c + i, "east"), (c + 14 - k, c + i, "west")):
                t.set(x, k, z, stairs("stone_brick", f))
                if k:
                    t.set(x, 0, z, BRICK)
    y = 2
    for k in range(7):
        r = 8 - k if k < 5 else 9 - k - (k == 6)                  # 8 7 6 5 4 4 2 -> narrowing
        r = max(3, 8 - k)
        h = 6 if k == 0 else 5
        x0 = z0 = c - r
        x1 = z1 = c + r
        t.box(x0, y - 1, z0, x1, y - 1, z1, PLANK)
        storey(t, x0, z0, x1, z1, y, h, ("north", "south", "east", "west") if k == 0 else (), 4 if r > 4 else 3)
        brackets(t, x0, z0, x1, z1, y + h - 1)
        e = (x0 - 3, z0 - 3, x1 + 3, z1 + 3)
        last = k == 6
        if last:
            top = roof(t, *e, y + h, VERMILION)
        else:
            roof(t, *e, y + h, VERMILION if k % 2 == 0 else JADE, stop=4)
        lanterns(t, *e, y + h)
        t.set(c, y + h - 1, c, GLOW_DOWN)
        t.set(c, y + h, c, DARK)
        # ladder on the south wall, one side of the middle
        lx, lz = c + 2, z1 - 1
        if not last:
            nz = c + max(3, 7 - k) - 1
            t.box(x0 + 1, y + h, z0 + 1, x1 - 1, y + h, z1 - 1, PLANK)
            for q in range(h + 1):
                t.set(lx, y + q, nz, st("ladder", facing="north", waterlogged="false"))
                if t.get(lx, y + q, nz + 1) in (None, AIR, PLANK):
                    t.set(lx, y + q, nz + 1, POST)
        if k in (0, 3, 6):
            t.set(c - 1, y, z0 + 1 if k else z1 - 1, st("chest", facing="south" if k else "north", type="single", waterlogged="false"))
            t.add_mark("chests", [c - 1, y, z0 + 1 if k else z1 - 1, CHEST_LOOT])
        y += h + 1
    for k in range(5):                                            # the mast with its rings
        t.set(c, top + k, c, st("waxed_cut_copper") if k % 2 == 0 else st("lightning_rod", facing="up", powered="false", waterlogged="false"))
    t.set(c, top + 5, c, st("ochre_froglight", axis="y"))
    altar(t, c, 2, c + 3)
    return t


# ======================================================================== 4. the court of the sky river
def sky_river_court():
    w = d = 85
    c = w // 2
    t = Template("sky_river_court", w, d, -6, 40)
    t.keep_all = True
    r = random.Random(9)
    water = st("water", level=0)
    for x in range(w):
        for z in range(d):
            q = math.hypot(x - c, z - c)
            if q > c + 0.4:
                continue
            a = math.atan2(z - c, x - c)
            t.box(x, t.ymin, z, x, -4, z, BRICK if q > c - 1.5 else st("stone"))
            spokes = abs(math.sin(a * 6)) * q < 1.6
            floor = LIME if spokes or int(q) % 7 == 0 else BRICK if r.random() < 0.7 else st("polished_andesite")
            if 15 <= q < 27:                                      # the ring lake, crossed by four causeways
                causeway = min(abs(x - c), abs(z - c)) <= 2
                t.box(x, -3, z, x, -3, z, st("dark_prismarine") if q % 4 < 2 else st("prismarine_bricks"))
                if causeway:
                    t.box(x, -2, z, x, -1, z, LIME)
                else:
                    t.box(x, -2, z, x, -1, z, water)
                    if r.random() < 0.02 and 17 < q < 25:
                        t.set(x, 0, z, st(P + "lotus_pad"))
                t.box(x, 1, z, x, 3, z, AIR)
            else:
                t.box(x, -3, z, x, -2, z, BRICK)
                t.set(x, -1, z, floor)
                t.box(x, 0, z, x, 3, z, AIR)
            if q > c - 1.2 and min(abs(x - c), abs(z - c)) > 4:
                t.set(x, 0, z, st("stone_brick_wall"))
    # the dais: three round steps, a pearl over the heart
    for x in range(c - 9, c + 10):
        for z in range(c - 9, c + 10):
            q = math.hypot(x - c, z - c)
            for k, rad in enumerate((8.5, 6.5, 4.5)):
                if q <= rad:
                    t.set(x, k, z, LIME if q > rad - 1.2 else st("polished_diorite"))
    t.set(c, 2, c, st(P + "lair_heart"))
    for dx, dz in ((3, 0), (-3, 0), (0, 3), (0, -3)):
        t.box(c + dx, 3, c + dz, c + dx, 5, c + dz, st("dark_prismarine"))
        t.set(c + dx, 6, c + dz, st("sea_lantern"))
    # twelve pillars, each with a stone dragon wound up it
    for i in range(12):
        a = (i + 0.5) * math.tau / 12
        px, pz = c + math.cos(a) * 34, c + math.sin(a) * 34
        hgt = 24 if i % 3 else 31
        for x in range(int(px) - 5, int(px) + 7):
            for z in range(int(pz) - 5, int(pz) + 7):
                q = math.hypot(x - px, z - pz)
                if q <= 2.3:
                    t.box(x, 0, z, x, hgt, z, LIME)
                if q <= 3.6:
                    t.set(x, 0, z, BRICK)
                    t.set(x, 1, z, slab("stone_brick"))
                    t.set(x, hgt + 1, z, BEAM)
                if q <= 2.3:
                    t.set(x, 1, z, LIME)
        turns, n = 2.6, 220
        for k in range(n):                                        # the body, thick in the middle, thin at the tail
            f = k / (n - 1)
            b = a + f * turns * math.tau
            y = 2 + f * (hgt - 5)
            fat = 0.45 + 0.75 * math.sin(min(1, f * 1.25 + 0.05) * math.pi * 0.75)
            bx, bz = px + math.cos(b) * 3.2, pz + math.sin(b) * 3.2
            for x in range(int(bx) - 1, int(bx) + 3):
                for z in range(int(bz) - 1, int(bz) + 3):
                    for yy in (int(y), int(y) + 1):
                        if math.hypot(x - bx, z - bz) <= fat + 0.35 and math.hypot(x - px, z - pz) > 2.3:
                            t.set(x, yy, z, st("dark_prismarine") if (k // 6) % 3 else st("prismarine_bricks"))
        hx, hz = round(px + math.cos(b) * 3.6), round(pz + math.sin(b) * 3.6)      # its head looks at the dais
        ix, iz = round((c - px) / 34), round((c - pz) / 34)
        t.box(hx - 1, hgt - 3, hz - 1, hx + 1, hgt - 2, hz + 1, st("dark_prismarine"))
        t.box(hx + ix * 2, hgt - 3, hz + iz * 2, hx + ix * 3, hgt - 3, hz + iz * 3, st("prismarine_bricks"))
        t.set(hx, hgt - 1, hz, st("waxed_cut_copper"))
        t.set(hx + ix, hgt - 1, hz + iz, st("ochre_froglight", axis="y"))
        roof(t, round(px) - 5, round(pz) - 5, round(px) + 5, round(pz) + 5, hgt + 2, JADE)
    # a gate on each causeway
    for gx, gz, ns in ((c, 3, True), (c, w - 4, True), (3, c, False), (w - 4, c, False)):
        for s in (-4, 4):
            x, z = (gx + s, gz) if ns else (gx, gz + s)
            t.box(x, 0, z, x, 9, z, POST)
        for s in range(-5, 6):
            x, z = (gx + s, gz) if ns else (gx, gz + s)
            t.set(x, 8, z, BEAM)
            if abs(s) < 4:
                t.set(x, 10, z, BEAM)
        box = (gx - 7, gz - 2, gx + 7, gz + 2) if ns else (gx - 2, gz - 7, gx + 2, gz + 7)
        roof(t, *box, 11, VERMILION)
        for s in (-2, 2):
            x, z = (gx + s, gz) if ns else (gx, gz + s)
            t.set(x, 7, z, GLOW_DOWN)
    t.mark("lair", {"pos": [c, 2, c], "lord": "projectzero:rainmane", "rank": "S", "radius": 90})
    return t


BUILDERS = {"hanging_cloister": hanging_cloister, "cloudcrown_temple": cloudcrown_temple, "lantern_pagoda": lantern_pagoda,
            "sky_river_court": sky_river_court}


def main():
    prev = None
    if "--preview" in sys.argv:
        prev = Path(sys.argv[sys.argv.index("--preview") + 1])
        prev.mkdir(parents=True, exist_ok=True)
    only = [a for a in sys.argv[1:] if a in BUILDERS]
    for tid, fn in BUILDERS.items():
        if only and tid not in only:
            continue
        t = fn()
        size = t.write(OUT)
        print(f"{tid}: {t.w}x{t.ymax - t.ymin + 1}x{t.d}, {len(t.c)} cells, {size // 1024} KB")
        if prev:
            preview(t, prev / f"{tid}.png", title=tid, scale=3 if tid == "sky_river_court" else 5, crop_below=t.ymin)


if __name__ == "__main__":
    main()
