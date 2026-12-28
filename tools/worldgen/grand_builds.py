"""Nine big builds from the owner's 2026-12-26 pictures and clips (DESIGN-DOCUMENT §41), as data for LandmarkTemplate.java.

  verdigris_court    a white palace of domes and stacked bell towers under green copper, on a terrace
  emberbrick_keep    a dark red keep: two gate towers, a deep portal over broad steps, a court and a twin-spired hall
  candle_causeway    a mossy walled road over marsh water, from a gatehouse with red spires to a lone watchtower (site "water")
  echo_ring          a round theatre of three open arcades, half fallen, its stands round a sand floor
  hoarglass_palace   a white snow palace: stepped gable, glass bay, two bulb-topped lattice towers, a long forecourt
  lantern_eyrie      a timber house hung on a cliff, a cage on a chain, stairs winding up to an open pavilion (site "cliff")
  shattered_rose     a dark hall with giant broken round windows and a railed walk across the largest one
  gullwatch_isle     a crag in the water with three ruined towers and a broken viaduct to it (site "water")
  tethered_stacks    three sea stacks off a headland, roped together, with a turf hut and a signal frame (site "water", §47)
  redleaf_locks      pale terraces, gatehouses under rounded tile roofs and bridges over green canals, in autumn trees

Coordinates as in landmarks.py: y = 0 is the first block above the ground (above the water for site "water"), local north
(z = 0) is the front, and cells never set keep the world's block.

Run:  python tools/worldgen/grand_builds.py [name ...]
"""
import json
import math
import random
import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))
import stationkit  # noqa: E402
from landmarks import WATER, hash3, lantern, leaves, log, noise2, noise3, overgrow, slab, small_tree, stairs, vine, wall  # noqa: E402
from stationkit import AIR, DIRS, Template, st  # noqa: E402

OUT = Path("src/main/resources/data/projectzero/landmarks")
P = "projectzero:"
OPP = stationkit.OPP
SHAFT = P + "light_shaft"
stationkit.PZ_PARTIAL |= {SHAFT, P + "spirit_lantern", P + "hanji_lantern", P + "icicle_fringe", P + "war_banner", P + "spider_lily",
                          P + "promenade_lamp_post", P + "promenade_lantern"}


# ======================================================================== helpers
def mottle(seed, *tones, scale=5.0, stray=0.06):
    """A material of near tones in patches: mottle(seed, (share, state), ...) -> f(x, y, z)."""
    total = sum(w for w, _ in tones)

    def f(x, y, z):
        v = min(0.999, max(0.0, (noise3(x, y, z, seed, scale) - 0.22) / 0.56))   # it bunches round its middle: spread it
        if hash3(x, y, z, seed) % 1000 < stray * 1000:
            v = (hash3(z, x, y, seed) % 1000) / 1000
        v *= total
        for w, s in tones:
            v -= w
            if v < 0:
                return s
        return tones[-1][1]
    return f


def const(s):
    return lambda x, y, z: s


def put(t, x, y, z, m):
    t.set(x, y, z, m(x, y, z) if callable(m) else m)


def fill(t, x0, y0, z0, x1, y1, z1, m):
    for x in range(min(x0, x1), max(x0, x1) + 1):
        for z in range(min(z0, z1), max(z0, z1) + 1):
            for y in range(y0, y1 + 1):
                put(t, x, y, z, m)


def disc(r, square=0.0):
    """(dx, dz, d) of every column within r. square > 0 bevels a square instead (an eight-sided plan)."""
    n = int(math.ceil(r))
    for dx in range(-n, n + 1):
        for dz in range(-n, n + 1):
            d = math.hypot(dx, dz)
            if square:
                d = max(abs(dx), abs(dz), (abs(dx) + abs(dz)) * square)
            if d <= r + 0.35:
                yield dx, dz, d


def drum(t, cx, cz, r, y0, y1, m, thick=1.0, hollow=True, square=0.0):
    """A round (or eight-sided) wall; the inside is cleared."""
    for dx, dz, d in disc(r, square):
        for y in range(y0, y1 + 1):
            if d > r + 0.35 - thick:
                put(t, cx + dx, y, cz + dz, m)
            elif hollow:
                t.set(cx + dx, y, cz + dz, AIR)


def floor(t, cx, cz, r, y, m, square=0.0):
    for dx, dz, d in disc(r, square):
        put(t, cx + dx, y, cz + dz, m)


def cap(t, cx, cz, r, y, height, m, half, rib=None, square=0.0):
    """A hollow roof of revolution: height(d) blocks over y at distance d. Tops end in slabs, so the curve reads smooth."""
    def halves(d):
        return int(round(max(0.0, height(min(d, r))) * 2))
    for dx, dz, d in disc(r, square):
        top = halves(d)
        low = halves(d + 1.45) if d + 1.45 <= r + 0.35 else 0
        full = top // 2
        on_rib = rib is not None and d > 1.6 and (min(abs(dx), abs(dz)) < 0.5 or (abs(abs(dx) - abs(dz)) < 1 and r > 5))
        for q in range(max(0, low // 2 - 1), full):
            put(t, cx + dx, y + q, cz + dz, rib if on_rib else m)
        if top % 2:
            t.set(cx + dx, y + full, cz + dz, half)


def dome(r, tall=1.0):
    return lambda d: tall * math.sqrt(max(0.0, (r + 0.5) ** 2 - d * d))


def cone(r, h, flare=1.35):
    """A steep cone whose foot flares out a little."""
    return lambda d: h * max(0.0, 1 - d / (r + 0.8)) ** flare + (0.5 if d > r - 0.6 else 0)


def bulb(t, cx, cz, r, y, h, m):
    """An onion dome: swells out over a narrow neck, then draws up to a point. Returns the y over its tip."""
    low = max(2, h // 4)
    for k in range(low):
        rr = r * (0.72 + 0.28 * math.sin((k + 1) / low * math.pi / 2))
        drum(t, cx, cz, rr, y + k, y + k, m, 1.5)
    up = h - low
    for k in range(up):
        f = k / up
        rr = r * (1 - f) ** 0.62 * (1 - 0.35 * f)
        drum(t, cx, cz, max(0.3, rr), y + low + k, y + low + k, m, 1.6)
    return y + h


def finial(t, x, y, z, n, m=st("lightning_rod", facing="up", powered="false", waterlogged="false"), foot=None):
    if foot:
        t.set(x, y, z, foot)
        y += 1
    for k in range(n):
        t.set(x, y + k, z, m)


def ring_marks(cx, cz, r, n, off=0.0):
    """n even places round a circle: (x, z, compass name pointing outward)."""
    for k in range(n):
        a = math.tau * (k + off) / n
        dx, dz = math.sin(a), -math.cos(a)
        yield cx + int(round(dx * r)), cz + int(round(dz * r)), ("east" if dx > 0 else "west") if abs(dx) > abs(dz) else ("south" if dz > 0 else "north")


def slot(t, x, z, y0, y1, s=AIR, head=None):
    """A narrow window in one wall column, with something over it."""
    for y in range(y0, y1 + 1):
        t.set(x, y, z, s)
    if head:
        t.set(x, y1 + 1, z, head)


def arch(t, at, axis, u0, y0, half, spring, depth, trim, pointed=False, inside=AIR):
    """
    An opening through a wall. axis "x": the wall runs along x at z in depth, the opening is centred on x = u0; axis "z"
    the other way round. half: half its width; spring: rows of straight jamb. Its shoulders are rounded with stairs.
    """
    def cell(u, y, w, s):
        t.set(*((u, y, w) if axis == "x" else (w, y, u)), s)
    lo, hi = ("west", "east") if axis == "x" else ("north", "south")
    for w in range(at, at + depth):
        for du in range(-half, half + 1):
            rise = ((half + 0.6) * 1.35 * (1 - abs(du) / (half + 0.9)) ** 0.7) if pointed else math.sqrt(max(0, (half + 0.45) ** 2 - du * du))
            top = y0 + spring + int(rise) - 1
            for y in range(y0, top + 1):
                cell(u0 + du, y, w, inside)
            if du and trim:
                cell(u0 + du, top + (1 if rise - int(rise) > 0.55 else 0), w, stairs(trim, lo if du < 0 else hi, "top"))


def crenels(t, cells, y, m, half=None):
    """Merlons on every other pair of the given (x, z) cells."""
    for i, (x, z) in enumerate(cells):
        put(t, x, y, z, m)
        if i % 4 < 2:
            put(t, x, y + 1, z, m)
        elif half:
            t.set(x, y + 1, z, half)


def round_cells(cx, cz, r, square=0.0):
    cells = [(cx + dx, cz + dz) for dx, dz, d in disc(r, square) if d > r - 0.65]
    return sorted(cells, key=lambda c: math.atan2(c[1] - cz, c[0] - cx))


def gable(t, x0, z0, x1, z1, y, mat, full, axis, pitch=1, eave=1, ends=None):
    """
    A pitched roof over a rectangle, its ridge along `axis`. pitch 1: a stair a course; 2: a full block under each stair.
    ends: a material for the gable triangles. Returns the y over the ridge.
    """
    a0, a1, b0, b1 = (x0, x1, z0, z1) if axis == "x" else (z0, z1, x0, x1)
    lo, hi = ("south", "north") if axis == "x" else ("east", "west")

    def cell(a, y, b, s):
        x, z = (a, b) if axis == "x" else (b, a)
        put(t, x, y, z, s)
    half = (b1 - b0) // 2 + eave
    top = y
    for k in range(half + 1):
        l, r = b0 - eave + k, b1 + eave - k
        if l > r:
            break
        yy = y - eave * pitch + k * pitch
        for a in range(a0 - eave, a1 + eave + 1):
            for q in range(pitch - 1):
                cell(a, yy + q, l, full)
                cell(a, yy + q, r, full)
            if l == r:
                cell(a, yy + pitch - 1, l, full)
                cell(a, yy + pitch, l, slab(mat))
            else:
                cell(a, yy + pitch - 1, l, stairs(mat, lo))
                cell(a, yy + pitch - 1, r, stairs(mat, hi))
        if ends:
            for a in (a0, a1):
                for b in range(l + 1, r):
                    for q in range(pitch):
                        if yy + q >= y:
                            cell(a, yy + q, b, ends)
        top = yy + pitch
    return top + 1


def spiral(t, cx, cz, r, y0, y1, mat, body):
    """A walkable winding stair of half steps round a post, in a clear shaft of radius r."""
    t_cells = [(cx + dx, cz + dz) for dx, dz, d in disc(r) if d > 0.9]
    t_cells.sort(key=lambda c: math.atan2(c[1] - cz, c[0] - cx))
    around = max(12, int(math.tau * (r - 0.5)))
    for y in range(y0, y1 + 1):
        for x, z in t_cells:
            t.set(x, y, z, AIR)
        put(t, cx, y, cz, body)
    for x, z in t_cells:
        a = (math.atan2(z - cz, x - cx) / math.tau) % 1.0
        turn = around / 2                                    # blocks climbed in a full turn, at half a block a step
        turn = max(5.0, turn)
        k = 0
        while True:
            h = (a + k) * turn
            if y0 - 1 + h > y1:
                break
            q = int(h * 2)
            t.set(x, y0 + q // 2, z, slab(mat, "top" if q % 2 else "bottom"))
            k += 1


def rail(t, cells, y, s):
    for x, z in cells:
        t.set(x, y, z, s)


def chest(t, x, y, z, facing, table):
    t.set(x, y, z, st("chest", facing=facing, type="single", waterlogged="false"))
    t.add_mark("chests", [x, y, z, table])


def creepers(t, seed, stones, share=10, kind=None, longest=8, floor_y=0):
    """Strands of leaves or vines down the walls, thick in some places and none in others."""
    for (x, y, z), s in list(t.c.items()):
        if s[0] not in stones or y < floor_y + 2:
            continue
        for f, (dx, dz) in DIRS.items():
            a, c = x + dx, z + dz
            if hash3(a, y, c, seed) % 1000 >= share or noise3(a, 0, c, seed + 7, 9) < 0.55 or t.get(a, y, c) not in (None, AIR):
                continue
            for k in range(2 + hash3(a, y, c) % longest):
                below = t.get(x, y - k, z)
                if t.get(a, y - k, c) not in (None, AIR) or below is None or below[0] not in stones or y - k < floor_y:
                    break
                t.set(a, y - k, c, kind if kind else vine(OPP[f]))


def candles(n=3):
    return st("candle", candles=n, lit="true", waterlogged="false")


def banner(color, facing):
    return st(color + "_wall_banner", facing=facing)


RUIN_LOOT, KEEP_LOOT, COURT_LOOT = P + "chests/grand_ruin", P + "chests/grand_keep", P + "chests/grand_court"
HANG = st("chain", axis="y", waterlogged="false")
GRASS, DIRT = st("grass_block", snowy="false"), st("dirt")


# ======================================================================== 1. the Verdigris Court
def verdigris_court(seed=101):
    w, d = 104, 84
    t = Template("verdigris_court", w, d, -8, 92)
    t.keep_all = True
    white = mottle(seed, (6, st("calcite")), (3, st("smooth_quartz")), (3, st(P + "stucco")))
    base = mottle(seed + 1, (4, st("stone_bricks")), (3, st("andesite")), (2, st("mossy_stone_bricks")), (2, st("tuff_bricks")))
    trim, trims = st("smooth_quartz"), "smooth_quartz"
    pave = mottle(seed + 2, (4, st("polished_diorite")), (3, st("polished_andesite")), (2, st("smooth_stone")))
    CU, CUS = "waxed_oxidized_cut_copper", st("waxed_oxidized_cut_copper")
    copper = mottle(seed + 3, (7, CUS), (2, st("waxed_weathered_cut_copper")), (3, CUS))
    half, rib = slab(CU), st("dark_prismarine")
    glass = st("light_blue_stained_glass_pane")

    # the terrace: a bevelled table of masonry, its retaining wall carried down the slope as piers
    def on(x, z):
        return 0 <= x < w and 0 <= z < d and min(x, w - 1 - x) + min(z, d - 1 - z) >= 11
    for x in range(w):
        for z in range(d):
            if not on(x, z):
                continue
            edge = not all(on(x + a, z + b) for a in (-1, 0, 1) for b in (-1, 0, 1))
            for y in range(-8, -1):
                put(t, x, y, z, base if edge or y > -4 else st("stone"))
            put(t, x, -1, z, base if edge else pave)
            for y in range(0, 34):
                t.set(x, y, z, AIR)
            if edge:
                t.set(x, 0, z, wall("diorite") if (x + z) % 8 else st("chiseled_quartz_block"))
                if (x + z) % 8 == 0:
                    t.set(x, 1, z, lantern())
    for x in range(46, 59):                                  # the way in
        t.set(x, 0, 0, AIR)
        t.set(x, 1, 0, AIR)
    t.add_mark("stairs", [47, 57, -2, -1, "stone_brick"])

    def facade(x0, x1, z0, z1, top, side_doors=()):
        """A gallery two storeys high: arcade below, paired windows above, a cornice, a low copper roof."""
        fill(t, x0, 0, z0, x1, top, z1, white)
        fill(t, x0 + 1, 0, z0 + 1, x1 - 1, top - 1, z1 - 1, AIR)
        for x in range(x0, x1 + 1):
            for z in (z0, z1):
                t.set(x, 9, z, trim)
                t.set(x, top, z, trim)
                o = -1 if z == z0 else 1
                t.set(x, top, z + o, stairs(trims, "south" if o < 0 else "north", "top"))
        for i, x in enumerate(range(x0 + 4, x1 - 2, 6)):
            for z in (z0, z1):
                arch(t, z, "x", x, 0, 1, 4, 1, trims)
                for k in (-1, 1):
                    slot(t, x + k, z, 11, top - 4, glass, stairs(trims, "west" if k < 0 else "east", "top"))
                o = -1 if z == z0 else 1
                for y in range(0, top):                      # pilasters between the bays
                    if x - 3 > x0:
                        t.set(x - 3, y, z + o, trim if y in (0, 9, top - 1) else st("quartz_pillar", axis="y"))
        fill(t, x0 + 1, 9, z0 + 1, x1 - 1, 9, z1 - 1, pave)
        gable(t, x0, z0, x1, z1, top + 1, CU, copper, "x", 1, 1, white)
        for x in range(x0 + 4, x1 - 2, 6):
            t.set(x, 8, (z0 + z1) // 2, lantern(True))

    facade(16, 88, 40, 52, 20)

    # the rotunda: a drum of tall niches under a great ribbed dome
    cx, cz, r = 24, 44, 17
    drum(t, cx, cz, r, 0, 20, white, 1.6)
    floor(t, cx, cz, r - 2, -1, mottle(seed + 4, (3, st("polished_diorite")), (3, st(P + "verse_marble")), (3, st("calcite"))))
    drum(t, cx, cz, r + 1, 0, 0, base, 1, False)
    for y in (9, 20):
        drum(t, cx, cz, r + 1, y, y, trim, 1, False)
    for x, z, f in ring_marks(cx, cz, r, 20, 0.5):
        slot(t, x, z, 11, 17, glass, trim)
        slot(t, x, z, 2, 7, glass, trim)
    for x, z, f in ring_marks(cx, cz, r + 1, 20):
        for y in range(1, 20):
            t.set(x, y, z, st("quartz_pillar", axis="y"))
        t.set(x, 21, z, st("chiseled_quartz_block"))
        t.set(x, 22, z, wall("diorite"))
    cap(t, cx, cz, r, 21, dome(r, 0.92), copper, half, rib)
    drum(t, cx, cz, 4, 35, 41, white, 1)
    for x, z, f in ring_marks(cx, cz, 4, 8):
        slot(t, x, z, 37, 39, AIR, trim)
    drum(t, cx, cz, 5, 41, 41, trim, 1.6)
    cap(t, cx, cz, 5, 42, dome(5, 1.15), copper, half)
    finial(t, cx, 48, cz, 3, foot=st("gold_block"))
    t.set(cx, 36, cz, st("pearlescent_froglight", axis="y"))
    for k in range(1, 12):
        t.set(cx, 36 - k, cz, HANG)
    for dx, dz, dd in disc(2):                                # a great lamp over the middle of the hall
        t.set(cx + dx, 24, cz + dz, trim if dd > 1.5 else st("ochre_froglight", axis="y"))
    for x, z, f in ring_marks(cx, cz, 11, 12):                # columns round the hall
        for y in range(0, 19):
            t.set(x, y, z, trim if y in (0, 18) else st("quartz_pillar", axis="y"))
        t.set(x, 19, z, white(x, 19, z))
        t.set(x, 20, z, trim)
    arch(t, 26, "x", cx, 0, 2, 5, 3, trims)
    for x, z in ((40, 46), (41, 46), (39, 46)):
        fill(t, x, 0, 44, x, 5, 48, AIR)
    for dx, dz, dd in disc(3):
        t.set(cx + dx, 0, cz + dz, trim if dd > 2.4 else WATER)
    t.set(cx, 0, cz, st("chiseled_quartz_block"))
    t.set(cx, 1, cz, WATER)

    # the great tower: a fluted shaft, an open belfry, then drum on dome on drum
    cx, cz = 50, 47
    drum(t, cx, cz, 8, 0, 48, white, 1.6, True, 0.74)
    for y in range(0, 49):
        for k in range(-6, 7):                               # flutes: every other column of each face stands proud
            if k % 2 == 0:
                for a, b in ((k, -9), (k, 9), (-9, k), (9, k)):
                    if abs(k) <= 5 and y < 38:
                        put(t, cx + a, y, cz + b, white)
    for y in (0, 1, 21, 38):
        drum(t, cx, cz, 9, y, y, trim, 1.6, False, 0.74)
    for y0, y1 in ((40, 45), (28, 33)):
        for k in (-4, -2, 0, 2, 4):
            for a, b in ((k, -8), (k, 8), (-8, k), (8, k)):
                slot(t, cx + a, cz + b, y0, y1, AIR if y0 == 40 else glass, trim)
    drum(t, cx, cz, 10, 48, 48, trim, 3.0, False, 0.74)
    for i, (x, z) in enumerate(round_cells(cx, cz, 10, 0.74)):
        t.set(x, 49, z, wall("diorite") if i % 5 else st("chiseled_quartz_block"))
    floor(t, cx, cz, 8, 38, pave, 0.74)
    floor(t, cx, cz, 8, 48, pave, 0.74)
    drum(t, cx, cz, 7, 49, 56, white, 1.2)
    for x, z, f in ring_marks(cx, cz, 7, 12, 0.5):
        slot(t, x, z, 50, 54, AIR, trim)
    drum(t, cx, cz, 8, 57, 57, trim, 1.6)
    cap(t, cx, cz, 8, 58, dome(8, 1.05), copper, half, rib)
    drum(t, cx, cz, 4, 65, 71, white, 1)
    for x, z, f in ring_marks(cx, cz, 4, 8, 0.5):
        slot(t, x, z, 67, 69, AIR, trim)
    drum(t, cx, cz, 5, 71, 71, trim, 1.6)
    cap(t, cx, cz, 5, 72, dome(5, 0.8), copper, half)
    cap(t, cx, cz, 2, 76, cone(2, 7, 1.0), copper, half)
    finial(t, cx, 82, cz, 5)
    spiral(t, cx, cz, 3.2, 0, 48, trims, st("quartz_pillar", axis="y"))
    for y in (10, 38, 48):                                    # landings: the ring round the stair stays floor
        for dx, dz, dd in disc(6):
            if dd > 3.6:
                t.set(cx + dx, y - (1 if y == 10 else 0), cz + dz, trim)
    arch(t, cz - 9, "x", cx, 0, 1, 4, 3, trims)
    for sx in (-1, 1):
        fill(t, cx + sx * 7, 0, cz - 2, cx + sx * 9, 5, cz + 1, AIR)
        fill(t, cx + sx * 7, 10, cz - 1, cx + sx * 9, 13, cz + 1, AIR)
    chest(t, cx + 5, 39, cz, "west", COURT_LOOT)
    t.set(cx - 5, 44, cz, st("bell", attachment="ceiling", facing="north", powered="false"))
    t.set(cx - 5, 45, cz, trim)

    # the chapel: an eight-sided hall, a dome, and a smaller drum and dome on that
    cx, cz, r = 74, 44, 11
    drum(t, cx, cz, r, 0, 28, white, 1.5, True, 0.71)
    floor(t, cx, cz, r - 1, -1, st("polished_diorite"), 0.71)
    for y in (0, 20, 28):
        drum(t, cx, cz, r + 1, y, y, trim, 1.4, False, 0.71)
    for k in (-3, 0, 3):
        for a, b in ((k, -r), (k, r), (-r, k), (r, k)):
            slot(t, cx + a, cz + b, 22, 26, glass, trim)
    for k in (-3, 3):
        for a, b in ((k, -r), (k, r), (r, k)):
            slot(t, cx + a, cz + b, 4, 16, glass, trim)
    arch(t, cz - r - 1, "x", cx, 0, 1, 5, 3, trims)
    cap(t, cx, cz, r, 29, dome(r, 0.9), copper, half, rib, 0.71)
    drum(t, cx, cz, 5, 37, 46, white, 1)
    for x, z, f in ring_marks(cx, cz, 5, 8):
        slot(t, x, z, 39, 43, AIR, trim)
    drum(t, cx, cz, 6, 46, 46, trim, 1.6)
    cap(t, cx, cz, 6, 47, dome(6, 1.0), copper, half, rib)
    cap(t, cx, cz, 2, 53, cone(2, 6, 1.0), copper, half)
    finial(t, cx, 58, cz, 4)
    for dx in range(-2, 3):                                  # an altar under a hanging light
        t.set(cx + dx, 0, cz + 5, st("chiseled_quartz_block") if abs(dx) == 2 else trim)
        t.set(cx + dx, 1, cz + 5, candles(4 - abs(dx)))
    for k in range(9):
        t.set(cx, 36 - k, cz, HANG)
    t.set(cx, 27, cz, lantern(True))
    for z in range(cz - 5, cz + 3, 2):
        for dx in (-5, -4, -3, 3, 4, 5):
            t.set(cx + dx, 0, z, stairs("birch", "north"))
    chest(t, cx + 4, 0, cz + 6, "north", COURT_LOOT)

    # the slim tower at the end, its cap a copper lantern
    cx, cz = 92, 56
    drum(t, cx, cz, 5, 0, 42, white, 1.3, True, 0.72)
    for y in (0, 14, 28, 42):
        drum(t, cx, cz, 6, y, y, trim, 1.4, False, 0.72)
    for y in (17, 31, 36):
        for a, b in ((0, -5), (0, 5), (5, 0), (-5, 0), (-2, -5), (2, -5), (-2, 5), (2, 5), (5, -2), (5, 2), (-5, 2), (-5, -2)):
            slot(t, cx + a, cz + b, y, y + 3, AIR if y == 36 else glass, trim)
    floor(t, cx, cz, 4, 34, st("birch_planks"), 0.72)
    spiral(t, cx, cz, 2.2, 0, 34, trims, st("quartz_pillar", axis="y"))
    arch(t, cz - 6, "x", cx, 0, 1, 2, 3, trims)
    for i, (x, z) in enumerate(round_cells(cx, cz, 6, 0.72)):
        if i % 2:
            t.set(x, 43, z, wall("diorite"))
    drum(t, cx, cz, 4, 43, 49, copper, 1, True, 0.75)
    for k in (-1, 1):
        for a, b in ((k, -4), (k, 4), (-4, k), (4, k)):
            slot(t, cx + a, cz + b, 44, 47, glass)
    t.set(cx, 43, cz, trim)
    t.set(cx, 44, cz, st("pearlescent_froglight", axis="y"))
    cap(t, cx, cz, 5, 50, cone(5, 10, 1.2), copper, half, None, 0.75)
    finial(t, cx, 59, cz, 4)

    # low copper-roofed lodges either side of the court, and the garden
    for x0 in (10, 82):
        fill(t, x0, 0, 16, x0 + 11, 8, 30, white)
        fill(t, x0 + 1, 0, 17, x0 + 10, 8, 29, AIR)
        for z in range(18, 30, 3):
            for x in (x0, x0 + 11):
                slot(t, x, z, 2, 5, glass, trim)
        for z in (16, 30):
            arch(t, z, "x", x0 + 5, 0, 1, 3, 1, trims)
        fill(t, x0, 8, 16, x0 + 11, 8, 16, trim)
        fill(t, x0, 8, 30, x0 + 11, 8, 30, trim)
        gable(t, x0, 16, x0 + 11, 30, 9, CU, copper, "z", 1, 1, white)
        t.set(x0 + 5, 7, 23, lantern(True))
    rnd = random.Random(seed)
    for cx0 in (38, 66):                                     # clipped beds round two pools
        for x in range(cx0 - 6, cx0 + 7):
            for z in range(10, 33):
                e = x in (cx0 - 6, cx0 + 6) or z in (10, 32)
                pool = abs(x - cx0) <= 2 and 14 <= z <= 28
                kerb = abs(x - cx0) <= 3 and 13 <= z <= 29 and not pool
                t.set(x, -1, z, WATER if pool else trim if kerb else GRASS)
                if pool:
                    t.set(x, -2, z, st("prismarine_bricks"))
                elif e and z != 21:
                    t.set(x, 0, z, leaves("azalea"))
                elif not kerb and rnd.random() < 0.3:
                    t.set(x, 0, z, st(rnd.choice(("lily_of_the_valley", "oxeye_daisy", "azure_bluet", "short_grass"))))
        for z in (12, 30):
            for x in (cx0 - 5, cx0 + 5):
                t.set(x, 0, z, AIR)
                small_tree(t, x, 0, z, rnd, "birch", ("birch",), 4, 2.2)
    for z in range(6, 36, 7):
        for x in (47, 57):
            t.set(x, 0, z, st("chiseled_quartz_block"))
            t.set(x, 1, z, wall("diorite"))
            t.set(x, 2, z, lantern())
    creepers(t, seed, ("stone_bricks", "andesite", "tuff_bricks", "mossy_stone_bricks"), 60, None, 5, -8)
    creepers(t, seed + 5, ("calcite", "polished_diorite"), 5, None, 9)
    return t


# ======================================================================== 2. the Emberbrick Keep
def emberbrick_keep(seed=111):
    w, d = 84, 80
    t = Template("emberbrick_keep", w, d, -10, 66)
    t.keep_all = True
    rnd = random.Random(seed)
    red = mottle(seed, (7, st("red_nether_bricks")), (1, st("mangrove_planks")), (4, st("red_nether_bricks")), (1, st(P + "pyre_brick")))
    dark = mottle(seed + 1, (4, st("polished_blackstone_bricks")), (3, st("deepslate_bricks")), (2, st("cracked_deepslate_bricks")))

    def body(x, y, z):                                       # dark stone climbs the foot of every wall in uneven tongues
        return dark(x, y, z) if y < 4 + 3.5 * noise2(x + z, x - z, seed, 4) else red(x, y, z)
    floorm = mottle(seed + 2, (4, st("polished_deepslate")), (3, st("deepslate_tiles")), (3, st("cobbled_deepslate")), (1, st("coarse_dirt")))
    tile = mottle(seed + 3, (4, st("stripped_dark_oak_wood", axis="y")), (3, st("spruce_planks")), (2, st("brown_terracotta")))
    T, D = "spruce", "polished_blackstone_brick"
    trim = st("polished_blackstone")
    KY = 5                                                    # the court lies this high over the front steps
    cx = w // 2

    def on(x, z):
        return 4 <= x <= w - 5 and 18 <= z <= d - 4
    for x in range(w):
        for z in range(d):
            if on(x, z):
                for y in range(-10, KY - 1):
                    put(t, x, y, z, dark if x in (4, w - 5) or z in (18, d - 4) or y > KY - 3 else st("deepslate"))
                put(t, x, KY - 1, z, floorm)
                for y in range(KY, KY + 30):
                    t.set(x, y, z, AIR)

    # the approach: broad steps with a landing half way, between low dark walls with fire bowls
    steps = mottle(seed + 4, (3, st("packed_mud")), (3, st("mud_bricks")), (2, st("coarse_dirt")))
    for z in range(0, 18):
        h = {0: -1, 1: -1}.get(z, min(KY - 1, (z - 2) // 2 if z < 8 else 2 if z < 11 else 2 + (z - 10) // 2))
        rise = z >= 2 and h > min(KY - 1, -1 if z - 1 < 2 else ((z - 3) // 2 if z - 1 < 8 else 2 if z - 1 < 11 else 2 + (z - 11) // 2))
        for x in range(cx - 8, cx + 9):
            for y in range(-10, h):
                put(t, x, y, z, steps)
            t.set(x, h, z, stairs("mud_brick", "south") if rise else steps(x, h, z))
            for y in range(h + 1, 20):
                t.set(x, y, z, AIR)
        for sx in (-10, -9, 9, 10):
            for y in range(-10, h + 2):
                put(t, cx + sx, y, z, dark)
            for y in range(h + 2, 14):
                t.set(cx + sx, y, z, AIR)
            t.set(cx + sx, h + 2, z, stairs(D, "south") if rise else slab(D))
        if z in (1, 9):
            for sx in (-10, 10):
                t.set(cx + sx, h + 2, z, trim)
                t.set(cx + sx, h + 3, z, st("campfire", facing="north", lit="true", signal_fire="false", waterlogged="false"))

    def tower(tx, tz, r, top, roof_h, sq=0.72, y0=-10):
        drum(t, tx, tz, r, y0, KY - 1, dark, r, False, sq)
        drum(t, tx, tz, r, KY, top, body, 1.5, True, sq)
        drum(t, tx, tz, r + 1, KY, KY + 1, dark, 1.4, False, sq)       # a battered foot
        for y in (KY + 11, top - 6):
            drum(t, tx, tz, r + 0.6, y, y, trim, 1.2, False, sq)
        for x, z, f in ring_marks(tx, tz, r + 1, 16):                  # corbels under the fighting deck
            t.set(x, top - 1, z, stairs(D, OPP[f], "top"))
            t.set(x, top - 2, z, wall(D))
        drum(t, tx, tz, r + 1, top, top, trim, r + 1, False, sq)
        ring = round_cells(tx, tz, r + 1, sq)
        crenels(t, ring, top + 1, red, slab("red_nether_brick"))
        for y in (KY + 5, KY + 14):
            if y + 3 < top - 2:
                for a, b in ((0, -r), (0, r), (-r, 0), (r, 0)):
                    slot(t, tx + a, tz + b, y, y + 2, AIR, trim)
        for y in range(KY + 6, top - 3, 7):
            floor(t, tx, tz, r - 1.2, y, st("dark_oak_planks"), sq)
        for y in range(KY, top + 1):
            t.set(tx + r - 2, y, tz + 1, st("ladder", facing="west", waterlogged="false"))
            put(t, tx + r - 1, y, tz + 1, body)
        if roof_h:
            drum(t, tx, tz, r - 1, top + 1, top + 4, red, 1, True, sq)
            for a, b in ((0, -r + 1), (0, r - 1), (-r + 1, 0), (r - 1, 0)):
                slot(t, tx + a, tz + b, top + 1, top + 3)
            cap(t, tx, tz, r, top + 5, cone(r, roof_h), tile, slab(T), None, sq)
            finial(t, tx, top + 4 + roof_h, tz, 3, wall("polished_blackstone"))

    # curtain walls with a walk on top
    WT = KY + 13
    for x in range(4, w - 4):
        for z in range(18, d - 3):
            ex, ez = min(x - 4, w - 5 - x), min(z - 18, d - 4 - z)
            if min(ex, ez) < 3:
                shell = ex == 0 or ez == 0 or (min(ex, ez) == 2)
                for y in range(KY, WT):
                    put(t, x, y, z, body if shell else dark)
                put(t, x, WT, z, floorm)
                for y in range(WT + 1, WT + 5):
                    t.set(x, y, z, AIR)
    front = [(x, 18) for x in range(4, w - 4)]
    crenels(t, front, WT + 1, red, slab("red_nether_brick"))
    crenels(t, [(x, d - 4) for x in range(4, w - 4)], WT + 1, red, slab("red_nether_brick"))
    for x in (4, w - 5):
        crenels(t, [(x, z) for z in range(18, d - 3)], WT + 1, red, slab("red_nether_brick"))
    for x in list(range(10, 26, 5)) + list(range(w - 25, w - 9, 5)):   # buttresses along the front
        for y in range(-10, WT - 2):
            put(t, x, y, 17, dark if y < KY + 3 else red)
        t.set(x, WT - 2, 17, stairs("red_nether_brick", "south"))
        for y in (KY + 6,):
            slot(t, x + 2, 18, y, y + 2, st("iron_bars"), trim)

    # corner towers, then the two great gate towers
    for tx, tz in ((7, 21), (w - 8, 21), (7, d - 7), (w - 8, d - 7)):
        tower(tx, tz, 6, KY + 20, 13)
    for tx in (cx - 14, cx + 14):
        tower(tx, 19, 7, KY + 27, 0)
        tower(tx, 19, 5, KY + 33, 14, y0=KY + 27)
        t.set(tx, KY + 18, 11, banner("orange", "north"))
        for sx in (-2, 2):
            t.set(tx + sx, KY + 16, 11, banner("orange", "north"))

    # the gatehouse: a deep pointed portal, three small windows, a machicolated gallery
    fill(t, cx - 8, KY, 14, cx + 8, KY + 24, 26, body)
    for x in range(cx - 8, cx + 9):
        for y in range(-10, KY):
            for z in range(14, 18):
                put(t, x, y, z, dark if y < KY - 1 else floorm)
    for k, (hw, z0, z1) in enumerate(((5, 14, 14), (4, 15, 16), (3, 17, 27))):
        arch(t, z0, "x", cx, KY, hw, 5 - k // 2, z1 - z0 + 1, D, True)
    for x in (cx - 2, cx - 1, cx, cx + 1, cx + 2):
        for y in range(KY + 5, KY + 9):
            if t.get(x, y, 19) == AIR:
                t.set(x, y, 19, st("iron_bars"))
    for dx in (-5, 0, 5):
        slot(t, cx + dx, 14, KY + 13, KY + 15, st("orange_stained_glass_pane"), trim)
    for dx in range(-1, 2):                                  # a carved shield over the door
        for y in (KY + 11, KY + 12):
            t.set(cx + dx, y, 13, st(P + "pyre_tile") if dx == 0 and y == KY + 11 else trim)
    for x in range(cx - 8, cx + 9):
        t.set(x, KY + 18, 13, stairs(D, "south", "top") if x % 2 else trim)
        for y in range(KY + 19, KY + 23):
            put(t, x, y, 13, red)
        if x % 3 == 0:
            slot(t, x, 13, KY + 20, KY + 21)
    crenels(t, [(x, 13) for x in range(cx - 8, cx + 9)], KY + 23, red, slab("red_nether_brick"))
    fill(t, cx - 7, KY + 10, 16, cx + 7, KY + 23, 25, AIR)
    fill(t, cx - 7, KY + 11, 16, cx + 7, KY + 11, 25, st("dark_oak_planks"))
    gable(t, cx - 8, 14, cx + 8, 26, KY + 25, T, tile, "x", 1, 0, red)
    for sx in (-6, 6):
        t.set(cx + sx, KY + 9, 13, banner("orange", "north"))
        t.set(cx + sx, KY + 4, 12, AIR)
    chest(t, cx + 5, KY + 12, 24, "north", KEEP_LOOT)
    t.set(cx - 6, KY + 12, 20, AIR)
    for y in range(KY, KY + 12):                             # up to the gate room from the court
        t.set(cx + 7, y, 27, st("ladder", facing="south", waterlogged="false"))
    fill(t, cx + 7, KY + 12, 26, cx + 7, KY + 13, 26, AIR)

    # the hall at the back: tall, steep roofed, two needle spires over its door
    x0, x1, z0, z1, top = cx - 15, cx + 15, 50, 72, KY + 17
    fill(t, x0, KY, z0, x1, top, z1, body)
    fill(t, x0 + 1, KY, z0 + 1, x1 - 1, top + 14, z1 - 1, AIR)
    end = gable(t, x0, z0, x1, z1, top + 1, T, tile, "x", 1, 1, red)
    for x in range(x0 + 4, x1 - 2, 5):
        for z in (z0, z1):
            for k in (0, 1):
                slot(t, x + k, z, KY + 5, KY + 12, st("orange_stained_glass_pane"), stairs(D, "west" if k == 0 else "east", "top"))
            o = -1 if z == z0 else 1
            for y in range(KY, top - 1):
                put(t, x - 2, y, z + o, dark if y < KY + 4 else red)
            t.set(x - 2, top - 1, z + o, stairs("red_nether_brick", "south" if o < 0 else "north"))
    fill(t, cx - 4, KY, z0 - 3, cx + 4, KY + 13, z0, body)
    arch(t, z0 - 3, "x", cx, KY, 2, 4, 5, D, True)
    gable(t, cx - 4, z0 - 3, cx + 4, z0, KY + 14, T, tile, "z", 1, 0, red)
    for sx in (-8, 8):
        tower(cx + sx, z0 - 1, 3, top + 9, 15, 0.75, KY)
    for z in range(z0 + 3, z1 - 1, 4):                        # the feast hall
        for x in range(x0 + 5, x1 - 4):
            if abs(x - cx) > 2:
                if z % 8 < 4:
                    t.set(x, KY, z, slab("dark_oak", "top"))
                    if hash3(x, z) % 5 == 0:
                        t.set(x, KY + 1, z, candles(1 + hash3(x) % 4))
        for x in (cx - 9, cx + 9):
            t.set(x, top + 2, z, HANG)
            t.set(x, top + 1, z, HANG)
            t.set(x, top, z, lantern(True))
            for y in range(top + 3, end + 1):
                if t.get(x, y, z) not in (None, AIR):
                    break
                t.set(x, y, z, HANG)
    for x in range(cx - 2, cx + 3):
        for z in range(z0 - 2, z1 - 4):
            if t.get(x, KY, z) in (None, AIR):
                t.set(x, KY, z, st("orange_carpet") if abs(x - cx) == 2 else st("red_carpet"))
    fill(t, cx - 5, KY, z1 - 4, cx + 5, KY, z1 - 1, trim)
    t.set(cx, KY + 1, z1 - 2, stairs(D, "south"))
    t.set(cx, KY + 2, z1 - 1, trim)
    t.set(cx, KY + 3, z1 - 1, st(P + "pyre_tile"))
    chest(t, cx + 3, KY + 1, z1 - 2, "north", KEEP_LOOT)

    # the court: a well, a forge lean-to, trees and grass coming up through the stones
    for dx, dz, dd in disc(2):
        t.set(20 + dx, KY, 38 + dz, st("polished_blackstone_bricks") if dd > 1.5 else WATER)
        if dd <= 1.5:
            t.set(20 + dx, KY - 1, 38 + dz, WATER)
    for a, b in ((-2, 0), (2, 0)):
        for y in (1, 2):
            t.set(20 + a, KY + y, 38 + b, st("dark_oak_fence"))
    for a in range(-2, 3):
        t.set(20 + a, KY + 3, 38, slab(T))
    for x in range(8, w - 8):
        for z in range(28, z0 - 4):
            if abs(x - cx) > 4 and noise2(x, z, seed + 9, 6) > 0.15 and t.get(x, KY, z) in (None, AIR):
                t.set(x, KY - 1, z, GRASS)
                if rnd.random() < 0.35:
                    t.set(x, KY, z, st("short_grass") if rnd.random() < 0.8 else st("orange_tulip"))
    for x, z in ((14, 45), (w - 16, 34), (w - 20, 45)):
        t.set(x, KY - 1, z, GRASS)
        small_tree(t, x, KY, z, rnd, "dark_oak", ("dark_oak",), 5, 2.9)
    for x in range(w - 24, w - 12):                          # the smith's lean-to
        for z in range(26, 31):
            t.set(x, KY + 5 - (z - 26) // 2, z, slab(T, "top" if (z - 26) % 2 == 0 else "bottom"))
    for x in (w - 24, w - 18, w - 13):
        for y in range(3):
            t.set(x, KY + y, 30, st("dark_oak_fence"))
    for i, s in enumerate((st("blast_furnace", facing="south", lit="false"), st("anvil", facing="east"), st("barrel", facing="up", open="false"),
                           st("smithing_table"), st("grindstone", face="floor", facing="south"))):
        t.set(w - 23 + 2 * i, KY, 27, s)
    for z in (30, 40):
        for sx in (-5, 5):
            t.set(cx + sx, KY, z, trim)
            t.set(cx + sx, KY + 1, z, wall("polished_blackstone"))
            t.set(cx + sx, KY + 2, z, lantern())
    creepers(t, seed, ("red_nether_bricks", "polished_blackstone_bricks", "deepslate_bricks"), 5, None, 9, -10)
    return t


# ======================================================================== 3. the Candle Causeway
def candle_causeway(seed=121):
    w, d = 37, 144
    t = Template("candle_causeway", w, d, -9, 62)
    t.keep_all = True
    rnd = random.Random(seed)
    cx = w // 2
    old = mottle(seed, (4, st("stone_bricks")), (4, st("mossy_stone_bricks")), (2, st("cobblestone")), (3, st("mossy_cobblestone")), (1, st("tuff_bricks")))
    pale = mottle(seed + 1, (5, st("stone_bricks")), (3, st("andesite")), (2, st("cracked_stone_bricks")), (2, st("mossy_stone_bricks")))
    pave = mottle(seed + 2, (4, st("cobbled_deepslate")), (4, st("cobblestone")), (3, st("mossy_cobblestone")), (3, st("stone_bricks")), (2, st("gravel")), scale=3)
    crimson = mottle(seed + 3, (5, st("red_nether_bricks")), (2, st("mangrove_planks")))
    Y, END = 3, 116                                           # walking level; where the island begins
    trim = st("polished_andesite")

    # the road: a wall of masonry with a culvert every twelve blocks, parapets shoulder high, bays to rest in
    for z in range(0, END + 4):
        bay = z in range(44, 55) or z in range(82, 93)
        half = 7 if bay else 5
        for x in range(cx - half, cx + half + 1):
            side = abs(x - cx)
            culvert = abs((z % 12) - 6)
            for y in range(-9, Y):
                if culvert <= 2 and y <= 0 + (culvert < 2) and not bay:
                    if y >= 0:
                        t.set(x, y, z, AIR)
                    elif y > -6:
                        t.set(x, y, z, WATER)
                    else:
                        put(t, x, y, z, old)
                    continue
                put(t, x, y, z, old)
            t.set(x, Y - 1, z, pave(x, 0, z) if side < half else old(x, Y, z))
            for y in range(Y, Y + 22):
                t.set(x, y, z, AIR)
            if side == half or (half == 7 and z in (44, 54, 82, 92) and side > 4):
                gone = noise2(z, x * 9, seed + 5, 5) > 0.62
                put(t, x, Y, z, old)
                if not gone:
                    t.set(x, Y + 1, z, slab("mossy_stone_brick" if noise2(x, z, seed + 6, 4) > 0 else "stone_brick"))
                if z % 12 == 0:                              # posts, some with a cluster of candles left burning
                    put(t, x, Y + 1, z, old)
                    t.set(x, Y + 2, z, candles(1 + hash3(x, z) % 4) if hash3(z, x, 3) % 3 else slab("stone_brick"))
                elif not gone and hash3(x, z, seed) % 9 == 0:
                    t.set(x, Y + 1, z, old(x, Y + 1, z))
                    t.set(x, Y + 2, z, st("moss_carpet") if hash3(z, x) % 2 else candles(1 + hash3(x, z) % 3))
        if bay and z % 11 == 5:
            for sx in (-6, 6):                               # a bench looking out over the water
                t.set(cx + sx, Y, z, stairs("stone_brick", "west" if sx < 0 else "east"))
    t.add_mark("stairs", [cx - 3, cx + 3, Y - 2, -1, "stone_brick"])

    # the gatehouse at the land end, a red spire either side of it
    x0, x1, z0, z1, top = cx - 8, cx + 8, 6, 17, 27
    fill(t, x0, -9, z0, x1, -1, z1, old)
    fill(t, x0, 0, z0, x1, top, z1, pale)
    arch(t, z0, "x", cx, Y, 4, 6, 1, "stone_brick")
    arch(t, z0 + 1, "x", cx, Y, 3, 6, z1 - z0 - 1, "stone_brick")
    arch(t, z1, "x", cx, Y, 4, 6, 1, "stone_brick")
    fill(t, cx - 4, Y - 1, z0, cx + 4, Y - 1, z1, pave)
    for x in (cx - 3, cx - 2, cx - 1, cx, cx + 1, cx + 2, cx + 3):
        for y in range(Y + 7, Y + 10):
            if t.get(x, y, z0 + 2) == AIR:
                t.set(x, y, z0 + 2, st("iron_bars"))
    for z in (z0 + 4, z0 + 8):                               # ribs in the passage, a lamp under each
        for sx in (-3, 3):
            t.set(cx + sx, Y, z, trim)
            for y in range(Y + 1, Y + 6):
                t.set(cx + sx, y, z, wall("andesite"))
            t.set(cx + sx, Y + 6, z, stairs("andesite", "west" if sx < 0 else "east", "top"))
        t.set(cx, Y + 8, z, lantern(True))
        t.set(cx, Y + 9, z, HANG)
    fill(t, x0 + 1, 15, z0 + 1, x1 - 1, top - 1, z1 - 1, AIR)
    fill(t, x0 + 1, 15, z0 + 1, x1 - 1, 15, z1 - 1, st("spruce_planks"))
    for z, o in ((z0, -1), (z1, 1)):
        for x in range(x0, x1 + 1):
            t.set(x, 15, z + o, stairs("stone_brick", "south" if o < 0 else "north", "top"))
            t.set(x, 24, z + o, stairs("stone_brick", "south" if o < 0 else "north", "top"))
            for y in (25, 26, 27):
                put(t, x, y, z + o, pale)
        for dx in (-6, -3, 0, 3, 6):                         # a row of tall lit lancets
            slot(t, cx + dx, z, 18, 22, st("orange_stained_glass_pane"), stairs("stone_brick", "south" if o < 0 else "north", "top"))
            slot(t, cx + dx, z + o, 25, 26)
        for x in (x0, x1):
            for y in range(0, 24):
                put(t, x, y, z + o, trim if y % 6 == 0 else pale)
    fill(t, x0, top, z0 - 1, x1, top, z1 + 1, pave)
    for z in (z0 - 1, z1 + 1):
        crenels(t, [(x, z) for x in range(x0, x1 + 1)], top + 1, pale, slab("stone_brick"))
    for x in (x0, x1):
        crenels(t, [(x, z) for z in range(z0, z1 + 1)], top + 1, pale, slab("stone_brick"))
    for y in range(Y, top + 1):                              # the way up, inside the east pier
        t.set(x1 - 2, y, z0 + 5, st("ladder", facing="south", waterlogged="false"))
        if y < 15:
            t.set(x1 - 2, y, z0 + 6, AIR)
        put(t, x1 - 2, y, z0 + 4, pale)
    for x in range(cx + 4, x1 - 1):
        for y in (Y, Y + 1):
            t.set(x, y, z0 + 6, AIR)
    chest(t, x0 + 2, 16, z0 + 3, "south", KEEP_LOOT)
    t.set(cx, 25, z0 + 5, lantern(True))
    for sx in (-13, 13):
        sxx, sz = cx + sx, 9
        drum(t, sxx, sz, 5, -9, 1, old, 5, False, 0.74)
        for y, r in ((2, 4.4), (8, 3.6), (15, 2.7), (23, 1.8), (31, 1.0)):
            nxt = {2: 8, 8: 15, 15: 23, 23: 31, 31: 37}[y]
            drum(t, sxx, sz, r, y, nxt - 1, crimson, 9, False, 0.74)
            drum(t, sxx, sz, r + 0.8, y, y, st("polished_blackstone"), 9, False, 0.74)
            for a, b in ((r, 0), (-r, 0), (0, r), (0, -r)):
                q = int(round(r))
                a, b = (q if a > 0 else -q if a < 0 else 0), (q if b > 0 else -q if b < 0 else 0)
                if r > 2:
                    t.set(sxx + a, y + 3, sz + b, st("polished_blackstone"))
        drum(t, sxx, sz, 1, 37, 38, crimson, 9, False, 0.74)      # drawn in to a point
        drum(t, sxx, sz, 0, 39, 40, crimson, 9, False, 0.74)
        finial(t, sxx, 41, sz, 4, wall("polished_blackstone"))
        t.set(sxx, 45, sz, lantern())

    # the island at the far end: a low mossy hump with the watchtower and a keeper's hut
    ix, iz, r = cx, END + 13, 15
    for x in range(w):
        for z in range(END - 4, d):
            e = math.hypot(x - ix, z - iz) / (r + 2.2 * noise2(x, z, seed + 8, 6))
            if e > 1.05:
                continue
            h = int(round(min(Y - 1, -2 + (1.05 - e) * 14)))
            if z < END + 4 and abs(x - cx) <= 5:
                h = Y - 1
            for y in range(-9, h):
                put(t, x, y, z, st("stone") if y < -3 else DIRT)
            t.set(x, h, z, st("mud") if h < 0 else st("moss_block") if noise2(x, z, seed + 9, 5) > 0.2 else GRASS)
            for y in range(h + 1, 40):
                if z >= END:
                    t.set(x, y, z, AIR if y >= 0 else WATER)
            if h >= Y - 2 and rnd.random() < 0.3 and z > END + 3:
                t.set(x, h + 1, z, st(rnd.choice(("short_grass", "fern", "short_grass", "blue_orchid", "brown_mushroom"))))
    for z in range(END, iz + 1):
        for x in range(cx - 2, cx + 3):
            t.set(x, Y - 1, z, pave(x, 0, z))
            t.set(x, Y, z, AIR)
    tx, tz = cx + 3, iz + 3
    drum(t, tx, tz, 5, -2, 34, pale, 1.4)
    drum(t, tx, tz, 6, -2, Y + 1, old, 1.2, False)
    for x, z, f in ring_marks(tx, tz, 6, 14):                # the head of the tower swells out over corbels
        t.set(x, 33, z, stairs("stone_brick", OPP[f], "top"))
    drum(t, tx, tz, 6, 34, 35, trim, 7, False)
    drum(t, tx, tz, 6, 36, 41, pale, 1.2)
    for x, z, f in ring_marks(tx, tz, 6, 8):
        slot(t, x, z, 37, 39, AIR, trim)
    drum(t, tx, tz, 7, 42, 42, trim, 1.6)
    cap(t, tx, tz, 7, 43, cone(7, 13), mottle(seed + 4, (4, st(P + "slate_roof_tiles")), (1, st("dark_prismarine"))), slab(P + "slate_roof_tile"))
    finial(t, tx, 56, tz, 3)
    for y in (10, 19, 28):
        for a, b in ((0, -5), (5, 0), (0, 5), (-5, 0)):
            slot(t, tx + a, tz + b, y, y + 2, AIR, trim)
    for dx, dz, _ in disc(5):                                # its floor
        put(t, tx + dx, Y - 1, tz + dz, old)
    spiral(t, tx, tz, 3.3, Y, 35, "stone_brick", st("stone_bricks"))
    arch(t, tz - 6, "x", tx, Y, 1, 2, 3, "stone_brick")
    fill(t, tx - 1, Y - 1, tz - 6, tx + 1, Y - 1, tz - 4, pave)
    t.set(tx - 4, 36, tz, lantern())
    t.set(tx, 36, tz, st("campfire", facing="north", lit="true", signal_fire="true", waterlogged="false"))
    chest(t, tx + 4, 36, tz + 1, "west", RUIN_LOOT)
    hx, hz = cx - 8, iz + 1                                   # the hut
    fill(t, hx - 4, Y - 3, hz - 3, hx + 4, Y - 1, hz + 3, old)
    fill(t, hx - 3, Y, hz - 2, hx + 3, Y + 4, hz + 2, mottle(seed + 5, (1, st("stone_bricks")), (3, st("calcite"))))
    for a in (-3, 3):
        for b in (-2, 2):
            for y in range(Y, Y + 5):
                t.set(hx + a, y, hz + b, log("spruce"))
    fill(t, hx - 2, Y, hz - 1, hx + 2, Y + 4, hz + 1, AIR)
    fill(t, hx + 3, Y, hz, hx + 3, Y + 1, hz, AIR)
    slot(t, hx, hz - 2, Y + 1, Y + 2, st("orange_stained_glass_pane"))
    slot(t, hx, hz + 2, Y + 1, Y + 2, st("orange_stained_glass_pane"))
    gable(t, hx - 3, hz - 2, hx + 3, hz + 2, Y + 5, "spruce", st("spruce_planks"), "x", 1, 1, st("spruce_planks"))
    t.set(hx, Y + 4, hz, lantern(True))
    t.set(hx - 2, Y, hz + 1, st("barrel", facing="up", open="false"))
    t.set(hx - 2, Y, hz - 1, st("crafting_table"))
    for x, z in ((cx - 10, iz + 9), (cx + 11, iz - 5)):
        for y in range(-3, Y + 1):
            if t.get(x, y, z) in (None, AIR, WATER):
                t.set(x, y, z, st("moss_block"))
        small_tree(t, x, Y + 1, z, rnd, "spruce", ("spruce",), 6, 2.6)
    creepers(t, seed, ("stone_bricks", "mossy_stone_bricks", "mossy_cobblestone", "cobblestone", "andesite"), 25, None, 7, 0)
    return t


# ======================================================================== 4. the Echo Ring
def echo_ring(seed=131):
    w = d = 95
    t = Template("echo_ring", w, d, -6, 34)
    t.keep_all = True
    rnd = random.Random(seed)
    c, R, BAYS, TIER = 47, 44, 36, 9
    clay = mottle(seed, (5, st("mud_bricks")), (3, st("packed_mud")), (2, st("bricks")), (2, st("granite")))
    pier = mottle(seed + 1, (4, st("mud_bricks")), (3, st("polished_granite")), (1, st("terracotta")))
    trim, step = st("polished_granite"), "mud_brick"
    sand = mottle(seed + 2, (4, st("sand")), (3, st("coarse_dirt")), (2, st("packed_mud")), (1, st("sandstone")))
    for x in range(w):
        for z in range(d):
            dx, dz = x - c, z - c
            r = math.hypot(dx, dz)
            if r > R + 2.4:
                continue
            a = math.atan2(dx, -dz) / math.tau % 1.0
            bay = (a * BAYS) % 1.0
            off = abs(bay - 0.5) * math.tau * r / BAYS        # blocks from the middle of this bay
            # one side has come down: the standing height along the ring
            fall = max(0.0, 1 - abs(((a - 0.36 + 0.5) % 1.0) - 0.5) / 0.17)
            stand = 27 - fall * 24 + 3.5 * noise2(x, z, seed + 3, 5) * (fall > 0)
            for y in range(-6, -1):
                put(t, x, y, z, clay if r > 20 else DIRT)
            put(t, x, -1, z, sand if r < 21 else pier)
            for y in range(0, 34):
                t.set(x, y, z, AIR)
            if r > R + 0.8:                                   # buttress piers between the bays, and a kerb
                if off > math.tau * r / BAYS / 2 - 1.1:
                    for y in range(0, int(min(stand, 24)) + 1):
                        put(t, x, y, z, trim if y % TIER == TIER - 1 or y == 0 else pier)
                    if stand >= 27:
                        t.set(x, 25, z, slab("polished_granite"))
                elif r <= R + 1.6 and stand > TIER:
                    for y in (TIER - 1, 2 * TIER - 1, 3 * TIER - 1):
                        if y < stand:
                            t.set(x, y, z, slab("polished_granite", "top"))
                continue
            if r > R - 1.6:                                   # the arcades
                for y in range(0, int(min(stand, 27)) + 1):
                    k, h = y // TIER, y % TIER
                    open_ = off <= 2.45 and h <= 4 + math.sqrt(max(0, 2.6 ** 2 - off * off))
                    if k == 3:
                        open_ = False
                    if open_:
                        if k == 1 and h == 0 or k == 2 and h == 0:
                            t.set(x, y, z, wall("mud_brick") if r > R - 0.6 else AIR)
                        continue
                    put(t, x, y, z, trim if h == TIER - 1 else clay)
                continue
            if r > 36:                                        # the galleries behind them
                for k in (1, 2):
                    if k * TIER - 1 <= stand - 2:
                        t.set(x, k * TIER - 1, z, pier(x, 0, z))
                if off > math.tau * r / BAYS / 2 - 0.8 and r > 37 and int(a * BAYS + 0.5) % 2 == 0 and stand > TIER and r < 38.6:
                    for y in range(0, int(min(stand, 17))):
                        put(t, x, y, z, pier)
                continue
            if r > 21:                                        # the stands: a row for every block out, a kerb to the sand
                h = int(3 + (r - 22) * 0.92)
                h = min(h, int(stand + 6))
                if r < 22.2:
                    h = 4
                broken = noise2(x, z, seed + 4, 7) > 0.55
                aisle = off > math.tau * r / BAYS / 2 - 0.9 and int(a * BAYS + 0.5) % 4 == 2
                for y in range(0, h):
                    solid = r < 23.5 or y >= h - 3 or off > math.tau * r / BAYS / 2 - 1
                    if solid:
                        put(t, x, y, z, clay)
                if r >= 22.2 and not broken:
                    f = ("east" if dx > 0 else "west") if abs(dx) > abs(dz) else ("south" if dz > 0 else "north")
                    t.set(x, h, z, stairs(step, f) if not aisle else slab(step))
                elif broken and r >= 22.2 and rnd.random() < 0.3:
                    t.set(x, h - 1, z, st("moss_block"))
                    t.set(x, h, z, st("short_grass"))
    for x in range(w):                                        # cut the four ways in
        for z in range(d):
            dx, dz = x - c, z - c
            r = math.hypot(dx, dz)
            if 18 < r < R + 2.4 and min(abs(dx), abs(dz)) <= 3:
                m = min(abs(dx), abs(dz))
                top = 6 if m == 0 else 6 if m == 1 else 5 if m == 2 else -1
                for y in range(0, top + 1):
                    t.set(x, y, z, AIR)
                if m == 3 and r < 40:
                    for y in range(0, 6):
                        if t.get(x, y, z) in (None, AIR):
                            put(t, x, y, z, pier)
                elif r < 36 and t.get(x, top + 1, z) in (None, AIR) and int(3 + (r - 22) * 0.92) > top + 1:
                    put(t, x, top + 1, z, pier)
                if m <= 2 and r > 21:
                    t.set(x, -1, z, sand(x, 0, z))
                if m == 2 and int(r) % 9 == 0 and r < 36:
                    t.set(x, 5, z, lantern(True))
    # what fell lies in front of the gap
    for _ in range(170):
        a = math.tau * (0.36 + rnd.gauss(0, 0.07))
        r = rnd.uniform(24, R + 2)
        x, z = c + int(math.sin(a) * r), c - int(math.cos(a) * r)
        y = 0
        while t.get(x, y, z) not in (None, AIR) and y < 20:
            y += 1
        if y < 14 and t.get(x, y - 1, z) not in (None, AIR):
            t.set(x, y, z, rnd.choice((st("mud_bricks"), st("packed_mud"), slab("mud_brick"), stairs("mud_brick", "east"), wall("mud_brick"))))
    # the floor: a sunk ring for the beasts' cage in the middle, posts scarred with use
    for dx, dz, dd in disc(4):
        t.set(c + dx, -1, c + dz, st("iron_bars") if dd < 3 else trim)
        if dd < 3:
            t.set(c + dx, -2, c + dz, AIR)
            t.set(c + dx, -3, c + dz, AIR)
            t.set(c + dx, -4, c + dz, st("polished_granite"))
    for y in (-3, -2, -1):                                   # a gap in the bars and the keeper's ladder
        t.set(c + 2, y, c, st("ladder", facing="west", waterlogged="false"))
    chest(t, c, -3, c, "north", RUIN_LOOT)
    for sx in (-1, 1):                                       # steps from the sand up to the seats, by each end's way in
        for sz in (-1, 1):
            for k in range(4):
                for a in (5, 6, 7):
                    x, z = c + sx * a, c + sz * (17 + k)
                    for y in range(0, k):
                        put(t, x, y, z, clay)
                    t.set(x, k, z, stairs(step, "south" if sz > 0 else "north"))
                    for y in range(k + 1, k + 4):
                        t.set(x, y, z, AIR)
    for k in range(TIER):                                    # and a flight from the ground arcade to the gallery, on the side that stands
        for x in (c - 39, c - 38):
            z = c - 5 - k
            for y in range(0, k):
                put(t, x, y, z, clay)
            t.set(x, k, z, stairs(step, "north"))
            for y in range(k + 1, k + 4):
                t.set(x, y, z, AIR)
    for x, z, f in ring_marks(c, c, 14, 6, 0.5):
        for y in range(0, 4):
            t.set(x, y, z, log("stripped_dark_oak"))
        t.set(x, 4, z, st("dark_oak_fence"))
        t.set(x, 5, z, lantern())
    for k in (-3, 0, 3):                                     # the lord's box, on the standing side
        x, z = c - 27, c + k
        if k:
            for y in range(8, 13):
                t.set(x, y, z, log("stripped_dark_oak"))
                t.set(x - 5, y + 4, z, log("stripped_dark_oak"))
    for x in range(c - 33, c - 25):
        for z in range(c - 4, c + 5):
            t.set(x, 13 + (c - 26 - x) // 2, z, st("red_wool") if (z - c) % 2 else st("orange_wool"))
    chest(t, c - 39, 9, c + 2, "east", RUIN_LOOT)
    creepers(t, seed, ("mud_bricks", "packed_mud", "bricks", "granite"), 12, None, 8, 0)
    return t


# ======================================================================== 5. the Hoarglass Palace
def hoarglass_palace(seed=141):
    w, d = 92, 104
    t = Template("hoarglass_palace", w, d, -8, 70)
    t.keep_all = True
    white = mottle(seed, (5, st("calcite")), (4, st("smooth_quartz")), (3, st("quartz_bricks")))
    grey = mottle(seed + 1, (4, st("smooth_stone")), (3, st("andesite")), (3, st("polished_andesite")))
    trim, T = st("polished_andesite"), "polished_andesite"
    snow, dark = st("snow_block"), st("polished_deepslate")
    glass = st("light_blue_stained_glass_pane")
    red, bone = st("red_concrete"), st("white_concrete")
    slate = mottle(seed + 2, (4, st(P + "slate_roof_tiles")), (3, snow))
    roofm = P + "slate_roof_tile"
    cx = w // 2

    for x in range(w):                                        # one snow-swept court for all of it
        for z in range(d):
            if min(x, w - 1 - x) + min(z, d - 1 - z) < 8:
                continue
            for y in range(-8, -1):
                put(t, x, y, z, grey)
            track = abs(abs(x - cx) - 9) <= 2 or (abs(x - cx) < 16 and z % 23 == 11)
            worn = noise2(x, z, seed + 3, 4) > -0.1
            t.set(x, -1, z, (st("gravel") if hash3(x, z) % 3 else st("cobblestone")) if track and worn else snow)
            for y in range(0, 24):
                t.set(x, y, z, AIR)
    t.add_mark("stairs", [cx - 5, cx + 5, -2, -1, "stone_brick"])

    # the front: a tall stepped gable with a bowed glass bay in it
    x0, x1, z0, z1, top = cx - 13, cx + 13, 62, 92, 24
    fill(t, x0, 0, z0, x1, top, z1, white)
    fill(t, x0 + 2, 0, z0 + 2, x1 - 2, top + 14, z1 - 2, AIR)
    ridge = gable(t, x0, z0, x1, z1, top + 1, roofm, slate, "z", 1, 0, white)
    for k in range(0, 14, 2):                                 # its steps, each with a cap of snow
        for sx in (-1, 1):
            for q in range(2):
                x = cx + sx * (13 - k - q)
                for y in range(top + 1 + k, top + 4 + k):
                    for z in (z0 - 1, z0):
                        put(t, x, y, z, white)
                t.set(x, top + 4 + k, z0 - 1, slab(T))
                t.set(x, top + 4 + k, z0, slab(T))
    for y in range(top + 10, ridge + 6):
        for x in range(cx - 1, cx + 2):
            put(t, x, y, z0 - 1, white)
    finial(t, cx, ridge + 6, z0 - 1, 5, foot=dark)
    for x in range(x0, x1 + 1):                               # string courses and tall ribs up the front
        for y in (11, top):
            t.set(x, y, z0 - 1, trim)
        if (x - cx) % 4 == 2 or x in (x0, x1):
            for y in range(0, top):
                put(t, x, y, z0 - 1, trim if y % 11 == 0 else white)
    for dx in range(-7, 8):                                   # the bay
        bow = int(round(math.sqrt(max(0, 58 - dx * dx)) * 0.55))
        for b in range(0, bow + 1):
            t.set(cx + dx, 12, z0 - 1 - b, trim)
            t.set(cx + dx, 13, z0 - 1 - b, st("smooth_quartz"))
            t.set(cx + dx, 21, z0 - 1 - b, trim)
            t.set(cx + dx, 22, z0 - 1 - b, slab(T))
            edge = b == bow or abs(dx) == 7
            nxt = int(round(math.sqrt(max(0, 58 - (abs(dx) + 1) ** 2)) * 0.55)) if abs(dx) < 7 else -1
            for y in range(14, 21):
                t.set(cx + dx, y, z0 - 1 - b, (trim if dx % 4 == 3 or y == 17 else st("light_blue_stained_glass")) if edge or b > nxt else AIR)
        for y in range(14, 21):
            t.set(cx + dx, y, z0, AIR)
            t.set(cx + dx, y, z0 + 1, AIR)
    for dx in (-3, 0, 3):                                     # windows in the gable
        slot(t, cx + dx, z0, top + 3, top + 7, glass, trim)
        slot(t, cx + dx, z0 + 1, top + 3, top + 7, AIR)
        slot(t, cx + dx, z0 - 1, top + 3, top + 7, AIR)
    for dx in (-10, 10):
        for k in (-1, 1):
            for z in (z0, z0 + 1):
                slot(t, cx + dx + k - (1 if dx > 0 else -1), z, 14, 20, glass if z == z0 else AIR, trim)
    for dx in range(-3, 4):                                   # our own crest: a six-armed frost star on a dark field
        for y in range(5, 11):
            t.set(cx + dx, y, z0 - 1, dark)
    for dx, y in ((0, 5), (0, 6), (0, 7), (0, 8), (0, 9), (0, 10), (-1, 7), (1, 7), (-2, 6), (2, 6), (-1, 8), (1, 8), (-2, 9), (2, 9), (-3, 5), (3, 5), (-3, 10), (3, 10)):
        t.set(cx + dx, y, z0 - 1, st("light_blue_concrete") if dx or y in (5, 10) else bone)
    arch(t, z0 - 1, "x", cx, 0, 2, 3, 3, T)
    for sx in (-6, 6):
        arch(t, z0 - 1, "x", cx + sx, 0, 1, 3, 3, T)
    fill(t, x0 + 2, 12, z0 + 2, x1 - 2, 12, z1 - 2, st("spruce_planks"))   # the throne floor, one storey up
    for k in range(12):
        for x in range(cx - 10, cx - 6):
            t.set(x, k, z0 + 8 + k, stairs(T, "south"))
            for y in range(k):
                t.set(x, y, z0 + 8 + k, trim)
            for y in range(k + 1, 13):
                t.set(x, y, z0 + 8 + k, AIR)
    for z in range(z0 + 5, z1 - 3, 7):
        for sx in (-5, 5):
            for y in range(0, top + 1):
                if y != 12:
                    t.set(cx + sx, y, z, st("quartz_pillar", axis="y"))
            t.set(cx + sx, top + 1, z, trim)
        t.set(cx, top + 4, z, st("sea_lantern"))
        for y in range(top + 5, ridge):
            if t.get(cx, y, z) not in (None, AIR):
                break
            t.set(cx, y, z, HANG)
        t.set(cx, 11, z, lantern(True, True))
    for dx in range(-3, 4):
        for z in range(z1 - 7, z1 - 1):
            t.set(cx + dx, 13, z, st("packed_ice") if z > z1 - 5 else slab(T))
    t.set(cx, 14, z1 - 3, stairs("quartz", "south"))
    for y in range(14, 19):
        t.set(cx, y, z1 - 2, st("blue_ice"))
        if y < 18:
            for sx in (-1, 1):
                t.set(cx + sx, y, z1 - 2, st("packed_ice"))
    chest(t, cx + 3, 14, z1 - 3, "north", COURT_LOOT)

    # two lattice towers, each with a frosted bulb on top
    for sx in (-1, 1):
        tx, tz = cx + sx * 21, 70
        drum(t, tx, tz, 6, 0, 22, white, 1.4, True, 0.74)
        for y in (0, 11, 22):
            drum(t, tx, tz, 7, y, y, trim, 1.6, False, 0.74)
        for y in (3, 14):
            for a, b in ((0, -6), (6, 0), (-6, 0), (0, 6), (-3, -6), (3, -6)):
                slot(t, tx + a, tz + b, y, y + 5, glass, trim)
        floor(t, tx, tz, 6, 22, trim, 0.74)
        for y in range(23, 43):                               # open steelwork, narrowing as it climbs
            rr = 5 - (y - 23) * 0.09
            q = int(round(rr))
            for a in (-q, q):
                for b in (-q, q):
                    put(t, tx + a, y, tz + b, dark)
            k = (y - 23) % (2 * q)
            for u in (-q + k, q - k):
                for a, b in ((u, -q), (u, q), (-q, u), (q, u)):
                    if t.get(tx + a, y, tz + b) in (None, AIR):
                        t.set(tx + a, y, tz + b, wall("polished_deepslate") if (y - 23) % (2 * q) else dark)
            if (y - 23) % (2 * q) == 0:
                for u in range(-q, q + 1):
                    for a, b in ((u, -q), (u, q), (-q, u), (q, u)):
                        t.set(tx + a, y, tz + b, dark)
            for a in (-1, 0, 1):                              # the red mast inside
                t.set(tx + a, y, tz, red if y % 4 < 2 else bone)
        for y in range(1, 43):
            if y < 23:
                put(t, tx, y - 1, tz, trim)
            t.set(tx, y, tz - 1, st("ladder", facing="north", waterlogged="false"))
        floor(t, tx, tz, 5, 43, dark)
        t.set(tx, 43, tz - 1, st("ladder", facing="north", waterlogged="false"))
        tip = bulb(t, tx, tz, 6, 44, 15, mottle(seed + 4, (4, st("smooth_stone")), (3, st(P + "slate_roof_tiles")), (4, snow)))
        for a, b in ((0, -1), (1, 0), (-1, 0), (0, 1)):
            for y in (46, 47):
                for q in (4, 5, 6):
                    if t.get(tx + a * q, y, tz + b * q) not in (None, AIR):
                        t.set(tx + a * q, y, tz + b * q, st("light_blue_stained_glass"))
        t.set(tx + 1, 44, tz + 1, st("sea_lantern"))
        finial(t, tx, tip - 1, tz, 5, foot=dark)
        # glass-roofed wings out to the towers, and back beyond them
        a0, a1 = (x1 + 1, tx + 12) if sx > 0 else (tx - 12, x0 - 1)
        fill(t, a0, 0, 76, a1, 14, 92, white)
        fill(t, a0 + 1, 0, 77, a1 - 1, 13, 91, AIR)
        for x in range(a0 + 2, a1 - 1, 3):
            for z in (76, 92):
                slot(t, x, z, 3, 10, glass, trim)
        for z in range(79, 91, 3):
            slot(t, a1 if sx > 0 else a0, z, 3, 10, glass, trim)
        for x in range(a0, a1 + 1):
            for z in (76, 92):
                t.set(x, 14, z, trim)
        n = (92 - 76) // 2
        for k in range(n + 1):                                # a barrel of glass on slate ribs
            y = 15 + int(round(math.sqrt(max(0, n * n - (n - k) ** 2)) * 0.6))
            for x in range(a0, a1 + 1):
                rib = (x - a0) % 5 == 0
                for z in (76 + k, 92 - k):
                    prev = 15 + int(round(math.sqrt(max(0, n * n - (n - k + 1) ** 2)) * 0.6)) if k else 15
                    for yy in range(prev, y + 1):
                        t.set(x, yy, z, st(P + "slate_roof_tiles") if rib else st("light_blue_stained_glass"))
                if x in (a0, a1):
                    for z in range(76 + k, 92 - k + 1):
                        for yy in range(15, y):
                            if t.get(x, yy, z) in (None, AIR):
                                put(t, x, yy, z, white)
        door = x1 if sx > 0 else x0
        fill(t, min(door, door + sx) - 1, 0, 83, max(door, door + sx) + 1, 4, 85, AIR)
        for z in (80, 88):
            t.set((a0 + a1) // 2, 12, z, lantern(True, True))
            t.set((a0 + a1) // 2, 13, z, HANG)
            t.set((a0 + a1) // 2, 14, z, HANG)
        for z in range(79, 91, 2):                            # a frost garden under the glass
            for x in range(a0 + 3, a1 - 2):
                if z % 4 == 3:
                    t.set(x, -1, z, st("podzol", snowy="false"))
                    t.set(x, 0, z, leaves("spruce") if x % 3 else st("blue_orchid"))

    # low timber ranges down both sides of the forecourt, snow on their eaves; striped pylons and tall lamps
    for sx in (-1, 1):
        a0, a1 = (cx + 26, cx + 36) if sx > 0 else (cx - 36, cx - 26)
        fill(t, a0, 0, 12, a1, 6, 56, grey)
        fill(t, a0 + 1, 0, 13, a1 - 1, 6, 55, AIR)
        inner = a0 if sx > 0 else a1
        for z in range(12, 57):
            bay = (z - 12) % 6
            if bay in (2, 3, 4) and z < 55:
                for y in range(0, 5):
                    t.set(inner, y, z, AIR)
            else:
                for y in range(0, 6):
                    t.set(inner, y, z, log("stripped_spruce"))
        gable(t, a0, 12, a1, 56, 7, "spruce", st("spruce_planks"), "z", 1, 2, st("spruce_planks"))
        for (x, y, z), s in list(t.c.items()):
            if a0 - 3 <= x <= a1 + 3 and 10 <= z <= 58 and s[0] == "spruce_stairs" and noise2(x, z, seed + 5, 4) > -0.25 and t.get(x, y + 1, z) in (None, AIR):
                t.set(x, y, z, stairs("quartz", dict(s[1])["facing"]))
        for z in range(15, 56, 12):
            t.set((a0 + a1) // 2, 6, z, lantern(True))
            t.set((a0 + a1) // 2, 0, z + 3, st("barrel", facing="up", open="false"))
            t.set((a0 + a1) // 2 + 1, 0, z + 3, st("hay_block", axis="y"))
        for z in (8, 59):                                     # pylons with a slanting red stripe
            px = cx + sx * 20
            for a in range(-2, 3):
                for b in range(-1, 2):
                    for y in range(-1, 19):
                        s = st("smooth_stone") if abs(a) == 2 or y < 2 or y > 16 else (red if (y + a * sx) % 6 < 3 else bone)
                        t.set(px + a, y, z + b, s)
            for a in range(-3, 4):
                t.set(px + a, 19, z, slab(T))
        for z in range(18, 58, 13):                           # lamps with four arms
            px = cx + sx * 14
            t.set(px, 0, z, trim)
            for y in range(1, 10):
                t.set(px, y, z, wall("andesite"))
            t.set(px, 10, z, trim)
            for a, b in ((2, 0), (-2, 0), (0, 2), (0, -2)):
                t.set(px + a // 2, 10, z + b // 2, slab(T, "top"))
                t.set(px + a, 10, z + b, slab(T, "top"))
                t.set(px + a, 9, z + b, lantern(True, True))
            t.set(px, 11, z, st("snow", layers=2))
    rnd = random.Random(seed)
    for x, z in ((12, 98), (30, 98), (62, 98), (80, 98), (6, 66), (85, 66)):
        for k in range(5):                                    # clipped firs
            for dx, dz, dd in disc(2.4 - k * 0.5):
                t.set(x + dx, 1 + k * 2, z + dz, leaves("spruce"))
                t.set(x + dx, 2 + k * 2, z + dz, leaves("spruce"))
            t.set(x, k * 2, z, log("spruce"))
        t.set(x, 11, z, st("snow", layers=2))
    return t


# ======================================================================== 6. the Lantern Eyrie
def lantern_eyrie(seed=151):
    import temples
    w, d = 66, 28
    t = Template("lantern_eyrie", w, d, -20, 42)
    t.keep_all = True
    plank, beamx, beamz = st("dark_oak_planks"), st("stripped_dark_oak_log", axis="x"), st("stripped_dark_oak_log", axis="z")
    post = log("dark_oak")
    rail_ = st("dark_oak_fence")
    pane = st("yellow_stained_glass_pane")

    def timber(x0, z0, x1, z1, y):
        """The temples' swept roof, laid in dark boards with snow lying on it, a carved head at each end of the ridge."""
        tmp = Template("tmp", w, d, t.ymin, t.ymax)
        top = temples.roof(tmp, x0, z0, x1, z1, y, "nether_brick")
        for (x, yy, z), s in tmp.c.items():
            wood = "spruce" if noise2(x, z, seed, 3.5) > 0.25 else "dark_oak"
            cold = noise2(x, z, seed + 1, 4.5) > 0.18 and tmp.get(x, yy + 1, z) is None
            if s[0].endswith("stairs"):
                s = stairs("quartz" if cold else wood, dict(s[1])["facing"], shape=dict(s[1])["shape"])
            elif s[0].endswith("slab"):
                s = slab("quartz" if cold and dict(s[1])["type"] == "bottom" else wood, dict(s[1])["type"])
            else:
                s = st("snow_block") if cold else st(wood + "_planks")
            t.set(x, yy, z, s)
        ry = top - 1
        mz = (z0 + z1) // 2
        e = (z1 - z0) // 2
        for x, o in ((x0 + e, -1), (x1 - e, 1)):              # the ridge runs out past the roof and turns up
            if x1 - x0 - 2 * e < 6:                           # a square roof has no ridge to speak of: one tall finial
                t.set((x0 + x1) // 2, ry + 1, mz, post)
                t.set((x0 + x1) // 2, ry + 2, mz, rail_)
                t.set((x0 + x1) // 2, ry + 3, mz, st("lightning_rod", facing="up", powered="false", waterlogged="false"))
                continue
            t.set(x, ry, mz, beamx)
            t.set(x + o, ry, mz, beamx)
            t.set(x + 2 * o, ry, mz, beamx)
            t.set(x + 2 * o, ry + 1, mz, plank)
            t.set(x + 3 * o, ry + 1, mz, stairs("dark_oak", "west" if o < 0 else "east", "top"))
            t.set(x + 3 * o, ry + 2, mz, slab("dark_oak"))
            t.set(x + 2 * o, ry + 2, mz, rail_)
        for x in (x0, x1):                                    # copper-green ends on the corner beams, a lamp under each
            o = -1 if x == x0 else 1
            for z, q in ((z0, -1), (z1, 1)):
                t.set(x + o, y + 1, z, beamx)
                t.set(x + 2 * o, y + 1, z, st("waxed_oxidized_cut_copper"))
                if t.get(x, y - 1, z) in (None, AIR):
                    t.set(x, y, z, plank)
                    t.set(x, y - 1, z, lantern(True))
        return top

    # the house on its deck, cut a little way into the cliff behind
    X0, X1 = 5, 39
    t.box(X0, 0, 1, X1, 24, 24, AIR)
    t.box(X0, -1, 2, X1, -1, 24, plank)
    t.box(X0, -2, 2, X1, -2, 2, beamx)
    t.box(X0, -2, 10, X1, -2, 10, beamx)
    for x in range(X0, X1 + 1):
        t.set(x, 0, 2, rail_)
        if (x - X0) % 6 == 0:
            t.set(x, 0, 2, post)
            t.set(x, 1, 2, lantern())
    for z in range(2, 14):
        t.set(X0, 0, z, rail_)
    for x in range(X0 + 1, X1, 6):                            # brackets: beams through the deck, struts back to the rock
        t.box(x, -3, 0, x, -3, 24, beamz)
        t.set(x, -3, 0, st("chiseled_stone_bricks"))
        for k in range(1, 10):
            t.set(x, -3 - k, 4 + k, post)
            t.set(x, -3 - k, 5 + k, post)
        t.box(x, -13, 14, x, -3, 14, post)
        t.box(x, -12, 14, x, -12, 24, beamz)
    hx0, hx1, hz0, hz1, H = 11, 33, 7, 20, 6
    for x in range(hx0, hx1 + 1):
        for z in range(hz0, hz1 + 1):
            if x not in (hx0, hx1) and z not in (hz0, hz1):
                continue
            along = x - hx0 if z in (hz0, hz1) else z - hz0
            p = along % 4 == 0 or (x in (hx0, hx1) and z in (hz0, hz1))
            for y in range(H):
                t.set(x, y, z, post if p else beamx if y == H - 1 and z in (hz0, hz1) else beamz if y == H - 1 else
                      st("spruce_planks") if y == 0 or z == hz1 else pane if y < 4 else plank)
    for x in (hx0 + 10, hx0 + 11, hx0 + 9):
        for y in range(3):
            t.set(x, y, hz0, AIR)
    for z in (13, 14):
        for y in range(3):
            t.set(hx1, y, z, AIR)
    t.box(hx0 + 1, H, hz0 + 1, hx1 - 1, H, hz1 - 1, plank)
    timber(hx0 - 4, hz0 - 4, hx1 + 4, hz1 + 4, H)
    for x in range(hx0 + 3, hx1, 5):                          # inside: lamps, a hearth, mats, a long table, the keeper's things
        t.set(x, H - 1, 13, st("ochre_froglight", axis="y"))
        t.set(x, H - 2, 13, HANG)
        t.set(x, H - 3, 13, lantern(True))
    for x in range(hx0 + 1, hx1):
        for z in range(hz0 + 1, hz1):
            if (x + z) % 7 == 0 and z > 15:
                t.set(x, 0, z, st("brown_carpet"))
    t.box(20, 0, 15, 24, 0, 16, slab("spruce", "top"))
    t.set(21, 1, 15, candles(3))
    t.set(24, 1, 16, candles(2))
    t.set(14, 0, 18, st("campfire", facing="north", lit="true", signal_fire="false", waterlogged="false"))
    for a, b in ((-1, 0), (1, 0), (0, 1)):
        t.set(14 + a, 0, 18 + b, st("cobbled_deepslate"))
    for z in (16, 18):
        t.set(31, 0, z, st("red_bed", facing="east", part="foot", occupied="false"))
        t.set(32, 0, z, st("red_bed", facing="east", part="head", occupied="false"))
    chest(t, 29, 0, 19, "north", KEEP_LOOT)
    t.set(27, 0, 19, st("barrel", facing="up", open="false"))
    t.set(26, 0, 19, st("bookshelf"))
    t.set(26, 1, 19, st("bookshelf"))

    # the chain hoist: a jib out over the drop and an iron-bound cage
    jx, jz = 3, 2
    t.box(1, 0, 2, 7, 0, 2, beamx)
    t.box(jx, 1, 1, jx, 1, 5, beamz)
    t.set(jx, 0, 5, post)
    for y in range(-13, 0):
        t.set(jx - 1, y, jz, HANG)
    for a in range(-2, 3):
        for b in range(-2, 3):
            t.set(jx - 1 + a, -18, jz + b, st("dark_oak_planks") if max(abs(a), abs(b)) < 2 else slab("dark_oak", "top"))
            if max(abs(a), abs(b)) == 2:
                t.set(jx - 1 + a, -17, jz + b, rail_)
                if abs(a) == abs(b):
                    t.set(jx - 1 + a, -16, jz + b, rail_)
                    t.set(jx - 1 + a, -15, jz + b, rail_)
                t.set(jx - 1 + a, -14, jz + b, slab("dark_oak"))
    t.set(jx - 1, -14, jz, st("iron_block"))
    t.set(jx, -17, jz, st("barrel", facing="up", open="false"))
    t.set(jx - 1, -15, jz, lantern(True))
    # and a ladder for people
    for y in range(-20, 0):
        t.set(23, y, 3, st("ladder", facing="north", waterlogged="false"))
        t.set(23, y, 4, post)
    t.set(23, -1, 3, st("ladder", facing="north", waterlogged="false"))
    t.set(23, 0, 3, AIR)
    t.add_mark("ladders", [23, 3, "north"])

    # stairs along the rock to the open pavilion, higher up round the corner
    PY = 13
    t.box(X1 - 2, 0, 3, 65, PY + 12, 20, AIR)
    for i, x in enumerate(range(X1, X1 + PY)):
        for z in range(4, 8):
            t.set(x, i, z, stairs("spruce", "east"))
            t.set(x, i - 1, z, plank)
        for z in (3, 8):
            t.set(x, i, z, plank)
            t.set(x, i + 1, z, rail_)
        if i % 5 == 2:
            for z in (3, 8):
                t.set(x, i + 1, z, post)
                t.set(x, i + 2, z, lantern() if z == 3 else slab("dark_oak"))
                for q in range(1, 14):
                    if i - q > -21:
                        t.set(x, i - q, z, post)
    px0, px1 = X1 + PY, 64
    t.box(px0, PY - 1, 3, px1, PY - 1, 17, plank)
    t.box(px0, PY - 2, 3, px1, PY - 2, 3, beamx)
    for x in range(px0, px1 + 1):
        t.set(x, PY, 3, rail_)
    for z in range(3, 18):
        t.set(px1, PY, z, rail_)
    for z in range(9, 18):
        t.set(px0, PY, z, rail_)
    for x in (px0 + 1, px1 - 1):
        for z in (4, 10, 16):
            t.box(x, PY, z, x, PY + 5, z, post)
            for k in range(1, 9):
                t.set(x, PY - 1 - k, z + k // 2, post)
    t.box(px0 + 1, PY + 5, 4, px1 - 1, PY + 5, 4, beamx)
    t.box(px0 + 1, PY + 5, 16, px1 - 1, PY + 5, 16, beamx)
    t.box(px0 + 1, PY + 6, 5, px1 - 1, PY + 6, 15, plank)
    timber(px0 - 1, 2, px1 + 1, 18, PY + 6)
    mx = (px0 + px1) // 2
    t.set(mx, PY + 5, 10, st("bell", attachment="ceiling", facing="north", powered="false"))
    t.set(mx, PY, 14, st("lectern", facing="north", has_book="false", powered="false"))
    chest(t, mx + 3, PY, 15, "north", KEEP_LOOT)
    for x in (mx - 3, mx + 3):
        t.set(x, PY, 8, stairs("spruce", "west" if x < mx else "east"))
    return t


# ======================================================================== 7. the Shattered Rose
def shattered_rose(seed=161):
    w, d = 61, 116
    t = Template("shattered_rose", w, d, -8, 68)
    t.keep_all = True
    rnd = random.Random(seed)
    cx, XL, XR, Z0, Z1, TOP = 30, 6, 54, 5, 110, 54
    black = mottle(seed, (5, st("polished_blackstone_bricks")), (3, st("blackstone")), (3, st("deepslate_bricks")), (1, st("cracked_polished_blackstone_bricks")))
    lead = mottle(seed + 1, (5, st("dark_oak_wood", axis="y")), (3, st("deepslate_tiles")), (2, st("brown_terracotta")), scale=7, stray=0.02)
    pave = mottle(seed + 2, (4, st("deepslate_tiles")), (3, st("polished_blackstone_bricks")), (3, st("cobbled_deepslate")), (2, st("gravel")))
    trim, T = st("polished_blackstone"), "polished_blackstone"

    ROSES = [(57, 27, 21), (22, 40, 10), (92, 40, 10), (20, 15, 8), (94, 15, 8), (39, 50, 3), (75, 50, 3), (57, 51, 2),
             (34, 8, 2), (80, 8, 2), (7.5, 28, 2), (106.5, 28, 2), (36, 45, 1), (78, 45, 1)]

    def rose(z, y, salt):
        """What a wall cell is because of the windows: None for plain wall, 0 open, 1 glass, 2 leading, 3 the frame."""
        for i, (rz, ry, R) in enumerate(ROSES):
            dz, dy = z - rz, y - ry
            r = math.hypot(dz, dy)
            if r > R + 1.6:
                continue
            if r > R + 0.3:
                return 3 if R > 4 else None
            n = noise2(z, y, seed + salt + i, 4.5)
            if R > 4:
                a = math.atan2(dy, dz)
                spokes = 14 if R > 15 else 10
                warp = 0.09 * noise2(z, y, seed + salt + 50 + i, 6)            # the leading has buckled
                s = abs(((a / math.tau * spokes + warp * spokes / 3) + 0.5) % 1.0 - 0.5) * math.tau * r / spokes
                hub = r < (3 if R > 15 else 1.7)
                rings = (abs(r - R * 0.5) < 0.6, abs(r - R * 0.78) < 0.5 and R > 15)
                missing = n < -0.56 and r > R * 0.2
                if hub:
                    return 2
                if (s < 0.55 or any(rings)) and not missing:
                    return 2
                crack = abs(noise2(z, y, seed + salt + 80 + i, 5)) < 0.06
                if crack and not missing:
                    return 2
                hole = noise2(z, y, seed + salt + 20 + i, 3.2)
                rim = r > R * 0.72 and noise2(z, y, seed + salt + 33 + i, 6) > 0.35
                return 3 if rim and R > 15 else 0 if missing or hole > 0.6 else 1
            return 0 if n < 0 else 1
        return None

    # floor and foot
    for x in range(1, w - 1):
        for z in range(0, d):
            inner = XL <= x <= XR and Z0 <= z <= Z1
            skirt = XL - 4 <= x <= XR + 4 and Z0 - 5 <= z <= Z1 + 4
            if not skirt:
                continue
            for y in range(-8, -1):
                put(t, x, y, z, black if inner else st("cobbled_deepslate"))
            t.set(x, -1, z, pave(x, 0, z) if inner else (st("coarse_dirt") if noise2(x, z, seed, 5) > 0 else st("gravel")))
            for y in range(0, 67 if inner else 40):
                t.set(x, y, z, AIR)

    # the long walls, three thick: glass in the middle, leading proud of it inside, a stepped frame round every window
    for z in range(Z0, Z1 + 1):
        for y in range(0, TOP + 1):
            for side, wx, o in ((0, XL, 1), (1, XR, -1)):
                k = rose(z, y, side * 400)
                cells = (wx, wx + o, wx + 2 * o)              # outside, middle, inside
                if k is None:
                    for x in cells:
                        put(t, x, y, z, black)
                elif k == 3:
                    put(t, cells[0], y, z, black)
                    put(t, cells[1], y, z, black)
                    put(t, cells[2], y, z, lead)
                elif k == 2:
                    put(t, cells[1], y, z, lead)
                    put(t, cells[2], y, z, lead)
                elif k == 1:
                    v = noise2(z, y, seed + 9, 7)
                    t.set(cells[1], y, z, st("white_stained_glass" if v > -0.45 else "light_gray_stained_glass"))
    BAYS = [z for z in range(Z0 + 2, Z1, 17)]
    for z in BAYS:                                           # buttresses outside, ribs inside, the ribs meeting overhead
        for q in range(-1, 2):
            for sx, wx in ((-1, XL), (1, XR)):
                for y in range(-8, 46):
                    n = 4 if y < 14 else 3 if y < 28 else 2 if y < 38 else 1
                    for k in range(1, n + 1):
                        put(t, wx + sx * k, y, z + q, black)
                    if y in (13, 27, 37):
                        t.set(wx + sx * n, y, z + q, stairs("polished_blackstone_brick", "east" if sx < 0 else "west"))
        near_rose = abs(z - 57) < 23
        for x in range(XL + 1, XR):
            h = TOP - 8 + math.sqrt(max(0, 1 - ((x - cx) / 24.5) ** 2)) * 19
            for y in range(int(h) - 1, int(h) + 2):
                put(t, x, y, z, black)
        if not near_rose:
            for sx, wx in ((1, XL + 3), (-1, XR - 3)):
                for y in range(0, TOP - 6):
                    t.set(wx, y, z, trim if y % 12 == 0 else st("polished_basalt", axis="y"))
    for z in range(Z0, Z1 + 1):                               # what is left of the vault
        for x in range(XL, XR + 1):
            h = int(TOP - 7 + math.sqrt(max(0, 1 - ((x - cx) / 24.8) ** 2)) * 19)
            if x in (XL, XR):
                h = TOP
            gone = noise2(x, z, seed + 12, 11) > 0.12 + 0.5 * (abs(x - cx) / 24) ** 3 and Z0 + 3 < z < Z1 - 3
            if not gone:
                put(t, x, h + 1, z, mottle(seed + 3, (3, st("deepslate_tiles")), (2, st("blackstone")))(x, h, z))
                if abs(x - cx) > 14:
                    put(t, x, h, z, black)
    # the end walls: a door in the north, a blind arcade in the south, two stair turrets
    for z, o in ((Z0, 1), (Z1, -1)):
        for x in range(XL, XR + 1):
            h = int(TOP - 6 + math.sqrt(max(0, 1 - ((x - cx) / 24.8) ** 2)) * 19)
            for y in range(0, h + 1):
                for q in range(3):
                    put(t, x, y, z + o * q, black)
        for dx in (-14, -7, 0, 7, 14):
            hh = 14 - abs(dx) // 3
            for q in range(3):
                for k in (-1, 0, 1):
                    slot(t, cx + dx + k, z + o * q, 34, 34 + hh - abs(k) * 2, (st("light_gray_stained_glass_pane") if hash3(dx, k) % 3 and q == 1 else AIR))
    arch(t, Z0 - 1, "x", cx, 0, 5, 9, 2, "polished_blackstone_brick", True)
    arch(t, Z0 + 1, "x", cx, 0, 4, 9, 2, "polished_blackstone_brick", True)
    fill(t, cx - 9, 0, Z0 - 3, cx - 6, 17, Z0 - 1, black)
    fill(t, cx + 6, 0, Z0 - 3, cx + 9, 17, Z0 - 1, black)
    for sx in (-1, 1):
        cap(t, cx + sx * 7 + (sx > 0), Z0 - 2, 2, 18, cone(2, 7, 1.0), black, slab("polished_blackstone_brick"))
        t.set(cx + sx * 6, 4, Z0 - 4, lantern(True, True))
        t.set(cx + sx * 6, 5, Z0 - 4, slab(T, "top"))

    # the walk: from a stair tower at each end, across the great window, hung on chains and trussed below
    WY, WX = 20, XL + 8
    dark = st("dark_oak_planks")
    for z in range(Z0 + 9, Z1 - 8):
        for x in range(WX - 2, WX + 3):
            gone = noise2(x, z, seed + 15, 3) > 0.72 and abs(x - WX) == 2
            t.set(x, WY - 1, z, st("dark_oak_slab", type="top", waterlogged="false") if gone else st("dark_oak_log", axis="z") if abs(x - WX) == 2 else dark)
        for x in (WX - 2, WX + 2):
            t.set(x, WY, z, st("dark_oak_fence"))
            if z % 6 == 0:
                t.set(x, WY, z, log("stripped_dark_oak"))
                t.set(x, WY + 1, z, slab("dark_oak"))
                for y in range(WY - 5, WY - 1):
                    t.set(x, y, z, st("dark_oak_fence"))
            t.set(x, WY - 5, z, st("dark_oak_log", axis="z"))
            q = z % 6
            t.set(x, WY - 2 - (q if q < 3 else 6 - q), z, st("dark_oak_fence"))
        if z % 18 == 3:
            for x in (WX - 2, WX + 2):
                h = int(TOP - 7 + math.sqrt(max(0, 1 - ((x - cx) / 24.8) ** 2)) * 19)
                for y in range(WY + 1, h + 1):
                    if t.get(x, y, z) in (None, AIR):
                        t.set(x, y, z, HANG)
        if z % 18 == 12:
            t.set(WX - 2, WY + 1, z, lantern(False, True))
    for z0, o in ((Z0 + 3, 1), (Z1 - 9, -1)):                 # the towers: flights round a square well
        fill(t, WX - 4, 0, z0, WX + 4, WY + 3, z0 + 6, AIR)
        for x in (WX - 4, WX + 4):
            for z in (z0, z0 + 6):
                for y in range(0, WY + 5):
                    t.set(x, y, z, log("dark_oak"))
                t.set(x, WY + 5, z, lantern(False, True))
        ring = [(WX - 3 + k, z0 + 1) for k in range(7)] + [(WX + 3, z0 + 2 + k) for k in range(4)] + \
               [(WX + 3 - k, z0 + 5) for k in range(7)] + [(WX - 3, z0 + 4 - k) for k in range(3)]
        n = len(ring)
        for k in range(2 * WY):                               # half a block a step, so nobody has to jump
            x, z = ring[k % n]
            t.set(x, k // 2, z, slab("dark_oak", "top" if k % 2 else "bottom"))
        for x in range(WX - 3, WX + 4):
            for z in range(z0 + 1, z0 + 6):
                k = 2 * WY - 1
                if t.get(x, WY - 1, z) in (None, AIR) and (x, z) not in [ring[(k - j) % n] for j in range(0, 9)]:
                    t.set(x, WY - 1, z, dark)
        for x in range(WX - 1, WX + 2):                       # the sill out to the walk
            t.set(x, WY - 1, z0 + 6 if o > 0 else z0, dark)
    # two shorter galleries on the far side, and what else lies about
    for z in range(Z0 + 3, Z1 - 2):
        if noise2(z, 0, seed + 17, 9) > -0.35:
            for k in (3, 4):
                t.set(XR - k, 11, z, slab("polished_blackstone_brick", "top"))
            if z % 2 == 0:
                t.set(XR - 3, 10, z, stairs("polished_blackstone_brick", "east", "top"))
    for _ in range(260):
        x, z = rnd.randint(XL + 4, XR - 4), rnd.randint(Z0 + 5, Z1 - 5)
        y = 0
        while t.get(x, y, z) not in (None, AIR) and y < 4:
            y += 1
        if y < 3:
            t.set(x, y, z, rnd.choice((st("cobbled_deepslate"), slab("polished_blackstone_brick"), st("blackstone"), slab("cobbled_deepslate"),
                                       st("gravel"), st("white_stained_glass_pane"), st("light_gray_stained_glass_pane"))))
    for dx, dz, dd in disc(5):                                # a dais under the great window, the hub of the fallen rose on it
        t.set(cx + 4 + dx, 0, 57 + dz, slab("polished_blackstone") if dd > 4 else trim)
    for dx, dz, dd in disc(2):
        t.set(cx + 4 + dx, 1, 57 + dz, AIR)
    t.set(cx + 4, 1, 57, st("chiseled_polished_blackstone"))
    t.set(cx + 4, 2, 57, st("soul_campfire", facing="north", lit="true", signal_fire="false", waterlogged="false"))
    chest(t, cx + 6, 1, 57, "west", RUIN_LOOT)
    chest(t, WX, WY, Z1 - 12, "north", RUIN_LOOT)

    # sunlight through the holes: slanting sheets from the west windows down to the floor (light_shaft)
    def beam(z0, z1, ytop, sheets):
        for s in range(sheets):
            for z in range(z0 + s % 2, z1 + 1 - s % 2):
                for k in range(0, 48):
                    x, y = XL + 3 + k, ytop - s * 3 - k
                    if x > XR - 3 or y < 0:
                        break
                    if t.get(x, y, z) in (None, AIR):
                        t.set(x, y, z, st(SHAFT, facing="east"))
    beam(44, 51, 44, 3)
    beam(60, 69, 38, 4)
    beam(17, 22, 46, 2)
    beam(90, 95, 45, 2)
    creepers(t, seed, ("polished_blackstone_bricks", "blackstone", "deepslate_bricks"), 7, None, 12, 0)
    return t


# ======================================================================== 8. Gullwatch Isle
def gullwatch_isle(seed=171):
    w, d = 76, 154
    t = Template("gullwatch_isle", w, d, -14, 62)
    t.keep_all = True
    rnd = random.Random(seed)
    cx, cz, rx, rz, H = 38, 112, 34, 38, 15
    rock = mottle(seed, (4, st("stone")), (4, st("andesite")), (3, st("tuff")), (2, st("cobblestone")))
    mason = mottle(seed + 1, (5, st("stone_bricks")), (3, st("andesite")), (2, st("mossy_stone_bricks")), (3, st("tuff_bricks")), (1, st("cracked_stone_bricks")))
    ground = {}
    for x in range(w):
        for z in range(d):
            dx, dz = (x - cx) / rx, (z - cz) / rz
            e = math.hypot(dx, dz) + 0.13 * noise2(x, z, seed + 2, 14) + 0.05 * noise2(x, z, seed + 3, 5)
            if e > 1.12:
                continue
            crag = 3.0 * abs(noise2(x * 1.6 + z, z * 0.7, seed + 4, 3.5))   # upright clefts down the cliff
            top = -13 + (1.12 - e) * 95 - crag * (e > 0.7) * 2
            top = min(top, H + 3.5 * noise2(x, z, seed + 5, 16) + 2.0 * noise2(x, z, seed + 6, 6))
            top = int(round(top))
            if top < -14:
                continue
            ground[(x, z)] = top
            for y in range(-14, top + 1):
                put(t, x, y, z, rock)
            for y in range(top + 1, 40):
                t.set(x, y, z, AIR if y >= 0 else WATER)
    for (x, z), h in ground.items():
        flat = all(abs(ground.get((x + a, z + b), -99) - h) <= 2 for a in (-1, 0, 1) for b in (-1, 0, 1))
        if h > 5 and (flat or (h > H - 5 and noise2(x, z, seed + 7, 5) > 0.0)):
            t.set(x, h, z, st("moss_block") if noise2(x, z, seed + 8, 6) > 0.35 else GRASS)
            low = min(ground.get((x + a, z + b), -99) for a, b in DIRS.values())
            for y in range(h - 2, h):
                if y <= low:
                    t.set(x, y, z, DIRT)
            if flat and rnd.random() < 0.34:
                t.set(x, h + 1, z, st(rnd.choice(("short_grass", "short_grass", "fern", "oxeye_daisy", "short_grass", "cornflower"))))
        elif h > 0 and noise2(x, z, seed + 9, 5) > 0.25:
            t.set(x, h, z, st("mossy_cobblestone"))

    def level(x0, z0, x1, z1, y):
        for x in range(x0, x1 + 1):
            for z in range(z0, z1 + 1):
                for q in range(-14, y):
                    if q > y - 7 or t.get(x, q, z) in (None, AIR, WATER):
                        put(t, x, q, z, rock)
                for q in range(y, 40):
                    t.set(x, q, z, AIR)

    # the viaduct: tall round arches from the shore, two of them down
    DY, VX = 15, 34
    for z in range(0, 86):
        bay = (z + 3) % 13
        off = abs(bay - 6)
        down = 34 <= z <= 53
        for x in range(VX - 4, VX + 5):
            side = abs(x - VX)
            pier = off >= 5 or bay == 12
            for y in range(-14, DY):
                open_ = not pier and y < DY - 5 + math.sqrt(max(0, 5.2 ** 2 - off * off)) - 1.5
                if open_:
                    continue
                if down:
                    stub = 4 + 5 * noise2(x, z, seed + 11, 3) + (3 if z < 38 or z > 49 else 0)
                    if not pier or y > stub:
                        continue
                if side == 4 and not (pier and off >= 5):
                    continue
                put(t, x, y, z, mason)
            if not down:
                t.set(x, DY - 1, z, mason(x, DY, z) if side < 4 or pier else t.get(x, DY - 1, z) or AIR)
                if side == 3:
                    broken = noise2(x, z, seed + 12, 4) > 0.3
                    if not broken:
                        put(t, x, DY, z, mason)
                        if bay % 4 < 2:
                            put(t, x, DY + 1, z, mason)
                elif side < 3:
                    for y in range(DY, DY + 5):
                        t.set(x, y, z, AIR)
                    if noise2(x, z, seed + 13, 4) > 0.45:
                        t.set(x, DY - 1, z, GRASS)
                        t.set(x, DY, z, st("short_grass"))
                if side == 4 and pier and off >= 5:
                    t.set(x, DY, z, slab("stone_brick"))
    for z in range(33, 55):                                   # a crossing of planks where the arches fell, someone's work since
        sag = int(round(2.4 * (1 - ((z - 43.5) / 10.5) ** 2)))
        nxt = int(round(2.4 * (1 - ((z + 1 - 43.5) / 10.5) ** 2)))
        for x in (VX - 1, VX, VX + 1):
            t.set(x, DY - 1 - sag, z, slab("spruce", "top"))
        for x in (VX - 2, VX + 2):
            t.set(x, DY - 1 - sag, z, log("spruce", "z"))
            t.set(x, DY - sag, z, st("spruce_fence"))
        if nxt < sag or (z > 34 and int(round(2.4 * (1 - ((z - 1 - 43.5) / 10.5) ** 2))) < sag):
            for x in (VX - 1, VX, VX + 1):
                t.set(x, DY - sag, z, slab("spruce"))
    t.add_mark("stairs", [VX - 2, VX + 2, DY - 2, -1, "stone_brick"])
    level(VX - 5, 80, VX + 5, 87, DY)
    for x in range(VX - 5, VX + 6):
        for z in range(80, 88):
            t.set(x, DY - 1, z, mason(x, 0, z) if noise2(x, z, seed, 3) < 0.2 else GRASS)

    def ruin(tx, tz, r, top, sq, gash, foot=DY):
        """A tower that has lost its head: the rim is ragged and one side is split."""
        for dx, dz, dd in disc(r + 1, sq):
            for y in range(-14, foot):
                if y > foot - 8 or t.get(tx + dx, y, tz + dz) in (None, AIR, WATER):
                    put(t, tx + dx, y, tz + dz, mason if dd > r - 1 else rock)
            for y in range(foot, 60):
                if t.get(tx + dx, y, tz + dz) is not None or y < foot + top:
                    t.set(tx + dx, y, tz + dz, AIR)
            a = math.atan2(dz, dx)
            ragged = top + 4 * noise2(tx + dx * 2, tz + dz * 2, seed + 14, 4)
            split = abs(math.sin((a - gash) / 2)) * 2 * r
            for y in range(foot, foot + int(ragged) + 1):
                h = y - foot
                if dd > r + 0.35 and h > 1:
                    if h % 11 != 9 or dd < r:
                        continue
                if r - 1.6 < dd <= r + 1.2:
                    if h > top * 0.45 and split < 0.6 + (h - top * 0.45) * 0.28 + noise2(y, tx, seed, 3):
                        continue
                    put(t, tx + dx, y, tz + dz, mason)
        for h in range(9, int(top) - 3, 11):                  # floors, half rotted through
            for dx, dz, dd in disc(r - 1, sq):
                if dd < r - 1.2 and noise2(tx + dx, tz + dz, seed + h, 3) < 0.35:
                    t.set(tx + dx, foot + h, tz + dz, st("spruce_planks"))
            for a, b in ((0, -r), (r, 0), (0, r), (-r, 0)):
                slot(t, tx + a, tz + b, foot + h + 2, foot + h + 5, AIR)
        q = int(r) - 1
        for y in range(foot, foot + int(top * 0.8)):
            if t.get(tx, y, tz + q + 1) not in (None, AIR):
                t.set(tx, y, tz + q, st("ladder", facing="north", waterlogged="false"))
        for y in range(3):
            for k in (-1, 0, 1):
                for q2 in range(int(r) - 1, int(r) + 2):
                    t.set(tx + k, foot + y, tz - q2, AIR)

    ruin(23, 94, 5, 13, 0.0, 2.2)
    ruin(52, 112, 6, 37, 0.74, 0.6)
    ruin(25, 124, 8, 24, 0.68, -2.2)
    chest(t, 50, DY, 114, "north", RUIN_LOOT)
    chest(t, 22, DY, 126, "east", RUIN_LOOT)
    for a, b in ((37, 100), (42, 126), (36, 132), (33, 108), (48, 98), (58, 124), (44, 137), (40, 90), (17, 108), (47, 130), (60, 104)):
        h = ground.get((a, b))
        if h is None or h < H - 6 or t.get(a, h + 1, b) not in (None, AIR, st("short_grass"), st("fern"), st("oxeye_daisy"), st("cornflower")):
            continue
        t.set(a, h, b, DIRT)
        small_tree(t, a, h + 1, b, rnd, "birch" if rnd.random() < 0.4 else "oak", ("oak",) if rnd.random() < 0.6 else ("birch",), rnd.randint(4, 6), 2.8)
    for _ in range(90):                                       # fallen stones round the towers
        x, z = rnd.randint(8, 66), rnd.randint(82, 145)
        h = ground.get((x, z), -1)
        if h > 8 and t.get(x, h + 1, z) in (None, AIR, st("short_grass")):
            t.set(x, h + 1, z, rnd.choice((st("cobblestone"), slab("stone_brick"), st("mossy_cobblestone"), slab("cobblestone"), stairs("stone_brick", "west"))))
    # a stair cut in the lee side, down to a landing for boats
    z = 118
    x = max(a for a, b in ground if b == z and ground[(a, b)] >= 13)
    k, y = 0, ground[(x - 3, z)]
    while y - k >= 0 and x + k - 3 < w - 2:
        for q in (-1, 0, 1):
            xx = x + k - 3
            for yy in range(y - k + 1, y - k + 5):
                t.set(xx, yy, z + q, AIR)
            t.set(xx, y - k, z + q, stairs("cobblestone", "west"))
            for yy in range(-14, y - k):
                if t.get(xx, yy, z + q) in (None, AIR, WATER):
                    put(t, xx, yy, z + q, rock)
        k += 1
    for a in range(3):
        for q in (-2, -1, 0, 1, 2):
            t.set(min(w - 1, x + k - 3 + a), -1, z + q, st("spruce_planks"))
    creepers(t, seed, ("stone_bricks", "tuff_bricks", "mossy_stone_bricks", "andesite"), 10, None, 9, 0)
    return t


# ======================================================================== 9. the Redleaf Locks
def redleaf_locks(seed=181):
    w, d = 92, 92
    t = Template("redleaf_locks", w, d, -11, 40)
    t.keep_all = True
    rnd = random.Random(seed)
    pale = mottle(seed, (6, st("calcite")), (4, st(P + "stucco")), (3, st("diorite")), (1, st("andesite")), (0.6, st("mossy_stone_bricks")))
    top_ = mottle(seed + 1, (5, st("calcite")), (3, st("smooth_quartz")), (2, st("polished_diorite")))
    trim, T = st("polished_diorite"), "polished_diorite"
    tile = mottle(seed + 2, (6, st("mud_bricks")), (1, st("brown_terracotta")), (2, st("granite")))
    leaf = leaves("oak")
    WL = -3                                                   # the water's surface

    # everything starts as a canal basin inside a retaining wall
    for x in range(w):
        for z in range(d):
            edge = min(x, z, w - 1 - x, d - 1 - z)
            if edge < 2:
                for y in range(-11, 1):
                    put(t, x, y, z, pale)
                t.set(x, 0, z, slab(T) if edge else trim)
                for y in range(1, 28):
                    t.set(x, y, z, AIR)
                continue
            deep = -8 + int(round(1.4 * noise2(x, z, seed + 3, 9)))
            for y in range(-11, deep + 1):
                t.set(x, y, z, st("clay") if noise2(x, z, seed + 4, 5) > 0 else st("gravel"))
            for y in range(deep + 1, WL + 1):
                t.set(x, y, z, WATER)
            for y in range(WL + 1, 28):
                t.set(x, y, z, AIR)

    def deck(x0, z0, x1, z1, y, arches=None, parapet="nsew", over=1):
        """A terrace on arches: a paved top, a moulded edge, a low parapet; arches along "x" or "z" let the canal through."""
        ax = arches or ""
        for x in range(x0, x1 + 1):
            for z in range(z0, z1 + 1):
                u = (x - x0 if ax == "x" else z - z0)
                span = (x1 - x0 if ax == "x" else z1 - z0)
                n = max(1, round(span / 9))
                c = (u / (span + 1) * n) % 1.0
                o = abs(c - 0.5) * (span + 1) / n
                hw = (span + 1) / n / 2 - 1.6
                for yy in range(-11, y):
                    if ax and o < hw and yy < y - 2 - hw + math.sqrt(max(0, hw * hw - o * o)):
                        continue
                    put(t, x, yy, z, pale)
                put(t, x, y, z, top_)
                for yy in range(y + 1, y + 9):
                    t.set(x, yy, z, AIR)
        for x in range(x0 - over, x1 + over + 1):
            for z in range(z0 - over, z1 + over + 1):
                out = [f for f, c in (("n", z < z0), ("s", z > z1), ("w", x < x0), ("e", x > x1)) if c]
                if len(out) == 1 and out[0] in parapet and t.get(x, y, z) in (None, AIR):
                    f = {"n": "south", "s": "north", "w": "east", "e": "west"}[out[0]]
                    t.set(x, y, z, stairs(T, f, "top"))
                    t.set(x, y + 1, z, slab(T))

    def tiled(x0, z0, x1, z1, y, axis):
        """A rounded roof of ribbed tiles."""
        a0, a1, b0, b1 = (x0, x1, z0, z1) if axis == "x" else (z0, z1, x0, x1)
        n = (b1 - b0) / 2 + 1
        lo, hi = ("south", "north") if axis == "x" else ("east", "west")
        prev = None
        for i, b in enumerate(range(b0 - 1, b1 + 2)):
            o = abs(b - (b0 + b1) / 2)
            h = int(round(math.sqrt(max(0, 1 - (o / (n + 0.6)) ** 2)) * n * 0.85 * 2))
            left = b < (b0 + b1) / 2
            nb = abs((b - 1 if left else b + 1) - (b0 + b1) / 2)
            low = int(round(math.sqrt(max(0, 1 - (nb / (n + 0.6)) ** 2)) * n * 0.85 * 2)) if nb <= n else 0
            for a in range(a0 - 1, a1 + 2):
                x, z = (a, b) if axis == "x" else (b, a)
                ribbed = (a - a0) % 2 == 0
                for q in range(max(0, low // 2 - 1), h // 2):
                    s = tile(x, y + q, z)
                    if q == h // 2 - 1 and not ribbed:
                        s = stairs("mud_brick", lo if left else hi)
                    t.set(x, y + q, z, s)
                if h % 2:
                    t.set(x, y + h // 2, z, slab("mud_brick") if ribbed else slab("mud_brick"))
                if a in (a0, a1):                            # fill the ends
                    for q in range(0, h // 2):
                        if t.get(x, y + q, z) in (None, AIR):
                            put(t, x, y + q, z, pale)

    def house(x0, z0, x1, z1, y0, y1, axis, windows=True):
        fill(t, x0, -11, z0, x1, y1, z1, pale)
        fill(t, x0 + 2, y0, z0 + 2, x1 - 2, y1 - 1, z1 - 2, AIR)
        fill(t, x0 + 2, y0 - 1, z0 + 2, x1 - 2, y0 - 1, z1 - 2, top_)
        for x in range(x0 - 1, x1 + 2):
            for z in (z0 - 1, z1 + 1):
                t.set(x, y1, z, stairs(T, "south" if z < z0 else "north", "top"))
        for z in range(z0, z1 + 1):
            for x in (x0 - 1, x1 + 1):
                t.set(x, y1, z, stairs(T, "east" if x < x0 else "west", "top"))
        for x in (x0, x1):                                   # corner pylons rising a little past the eaves
            for z in (z0, z1):
                for a in (0, 1 if x == x0 else -1):
                    for y in range(-11, y1 + 1):
                        t.set(x + a, y, z + (-1 if z == z0 else 1), trim if y % 7 == 0 else pale(x, y, z))
        if windows:
            for x in range(x0 + 4, x1 - 2, 4):
                for z in (z0, z1):
                    for q in (0, 1):
                        slot(t, x, z + (q if z == z0 else -q), y1 - 6, y1 - 3, AIR, trim)
            for z in range(z0 + 4, z1 - 2, 4):
                for x in (x0, x1):
                    for q in (0, 1):
                        slot(t, x + (q if x == x0 else -q), z, y1 - 6, y1 - 3, AIR, trim)
        tiled(x0, z0, x1, z1, y1 + 1, axis)

    # ground: the long terrace from the north gate, stepping down to a cross terrace
    deck(34, 2, 44, 36, 5, "z")
    deck(30, 37, 46, 47, 5)
    for k in range(4):                                       # broad steps down east
        for z in range(39, 46):
            t.set(47 + k, 5 - k, z, stairs(T, "west"))
            for y in range(-11, 5 - k):
                put(t, 47 + k, y, z, pale)
        for z in (38, 46):
            for y in range(-11, 7 - k):
                put(t, 47 + k, y, z, pale)
            t.set(47 + k, 7 - k, z, slab(T))
    deck(51, 38, 68, 46, 1, "x")
    # the crossing gatehouse
    house(56, 34, 66, 50, 2, 18, "z", False)
    arch(t, 56, "z", 42, 2, 3, 5, 11, T)
    for z in (36, 48):
        for x in (56, 66):
            slot(t, x, z, 12, 15, AIR, trim)
    for y in range(2, 12):
        t.set(58, y, 46, st("ladder", facing="north", waterlogged="false"))
        t.set(58, y, 45, AIR) if y > 9 else None
    fill(t, 57, 11, 35, 65, 17, 49, AIR)
    fill(t, 57, 11, 35, 65, 11, 49, st("spruce_planks"))
    t.set(58, 11, 46, st("ladder", facing="north", waterlogged="false"))
    chest(t, 63, 12, 47, "north", COURT_LOOT)
    t.set(61, 9, 42, lantern(True))
    # east: a terrace, then a humped bridge to the east quay
    deck(67, 37, 79, 47, 1, "x")
    for k, h in enumerate((2, 3, 4, 5, 5, 5, 5, 4, 3, 2)):   # the hump, half steps on both sides
        z = 48 + k
        for x in range(72, 79):
            full = h
            for y in range(max(-11, full - 2), full):
                put(t, x, y, z, pale)
            rising = k < 4
            s = stairs(T, "south" if rising else "north") if k < 4 or k > 6 else top_(x, h, z)
            t.set(x, full - (0 if k < 4 or k > 6 else 1), z, s)
            for y in range(full + 1, full + 7):
                t.set(x, y, z, AIR)
        for x in (71, 79):
            for y in range(max(-11, h - 2), h + 1):
                put(t, x, y, z, pale)
            t.set(x, h + 1, z, slab(T))
    deck(68, 58, 86, 88, 1)
    # south-west: the long hall over the water, a round arch under it and ivy off its roof
    house(6, 54, 24, 86, 2, 19, "z")
    for z in (62, 78):
        arch(t, 6, "z", z, -7, 4, 6, 19, T, False, AIR)
        for x in range(6, 25):
            for zz in range(z - 4, z + 5):
                for y in range(-7, WL + 1):
                    if t.get(x, y, zz) == AIR:
                        t.set(x, y, zz, WATER)
    fill(t, 8, 1, 56, 22, 1, 84, top_)
    fill(t, 8, 2, 56, 22, 18, 84, AIR)
    for z in range(58, 84, 6):
        t.set(15, 18, z, HANG)
        t.set(15, 17, z, lantern(True))
        for x in (9, 21):
            t.set(x, 2, z, st("barrel", facing="up", open="false"))
    chest(t, 9, 2, 83, "east", COURT_LOOT)
    # its lower roofed gallery to the crossing
    house(25, 58, 50, 68, 2, 11, "x")
    for x in (33, 43):
        arch(t, 58, "x", x, -6, 3, 5, 11, T)
        for z in range(58, 69):
            for xx in range(x - 3, x + 4):
                for y in range(-6, WL + 1):
                    if t.get(xx, y, z) == AIR:
                        t.set(xx, y, z, WATER)
    fill(t, 27, 1, 60, 48, 1, 66, top_)
    fill(t, 27, 2, 60, 48, 10, 66, AIR)
    fill(t, 22, 2, 61, 28, 5, 64, AIR)                        # a doorway into the hall
    fill(t, 22, 1, 61, 28, 1, 64, top_)
    deck(36, 48, 44, 57, 5)                                   # from the cross terrace to the gallery's door
    for k in range(4):
        for x in range(38, 43):
            t.set(x, 5 - k, 57 + k, stairs(T, "north"))
            for y in range(2, 5 - k):
                put(t, x, y, 57 + k, pale)
            for y in range(6 - k, 10):
                t.set(x, y, 57 + k, AIR)
    # north-west: the great gate, a vaulted passage between buttressed pylons
    house(8, 8, 30, 22, 6, 21, "x", False)
    arch(t, 8, "z", 15, 6, 4, 5, 23, T)
    fill(t, 8, 5, 11, 33, 5, 19, top_)
    for x in (12, 17, 22, 27):
        for z, o in ((7, -1), (23, 1)):
            for y in range(-11, 24):
                put(t, x, y, z, trim if y % 9 == 8 else pale)
                if y < 16:
                    put(t, x, y, z + o, pale)
            t.set(x, 16, z + o, stairs(T, "south" if o < 0 else "north"))
            t.set(x, 24, z, slab(T))
    for x in (14, 24):
        t.set(x, 13, 15, lantern(True))
    for z in range(23, 37):                                   # garden wall down to the cross terrace
        for x in (30, 31, 32, 33):
            for y in range(-11, 5):
                put(t, x, y, z, pale)
            t.set(x, 5, z, GRASS)
    # north-east: a pavilion standing in the water, arches on all sides
    house(62, 8, 82, 24, 2, 15, "x", False)
    fill(t, 64, 1, 10, 80, 1, 22, top_)
    for x in (67, 77):
        arch(t, 8, "x", x, 2, 2, 5, 2, T)
        arch(t, 23, "x", x, 2, 2, 5, 2, T)
    for x0 in (62, 81):
        arch(t, x0, "z", 16, 2, 2, 5, 2, T)
    for x in (66, 72, 78):
        slot(t, x, 8, 11, 12), slot(t, x, 24, 11, 12)
        slot(t, x, 9, 11, 12), slot(t, x, 23, 11, 12)
    deck(45, 12, 61, 20, 1, "x")
    for k in range(4):
        for z in range(13, 20):
            t.set(45 + k, 5 - k, z, stairs(T, "west"))
            for y in range(1, 5 - k):
                put(t, 45 + k, y, z, pale)
        for y in range(6 - k, 10):
            for z in range(13, 20):
                t.set(45 + k, y, z, AIR)
    for z in range(13, 20):
        t.set(45, 6, z, AIR)
    deck(70, 25, 78, 36, 1, "z")
    for x in range(71, 78):
        for z in (24, 25, 36, 37):
            for y in (2, 3, 4):
                if t.get(x, y, z) is not None and z in (25, 36, 37):
                    t.set(x, y, z, AIR)
    # the ways in: north over the wall, and east from the quay
    for x in range(35, 44):
        for z in (0, 1):
            put(t, x, 0, z, pale)
            for y in range(1, 6):
                put(t, x, y, z, pale)
            put(t, x, 5, z, top_)
            for y in range(6, 12):
                t.set(x, y, z, AIR)
    t.add_mark("stairs", [35, 43, 4, -1, "stone_brick"])
    for z in range(68, 77):
        for x in (87, 88, 89, 90, 91):
            for y in range(-11, 1):
                put(t, x, y, z, pale)
            t.set(x, 1 if x < 90 else 0, z, top_(x, 0, z) if x < 89 else stairs(T, "west") if x in (89, 91) else top_(x, 0, z))
            for y in range(2, 8):
                t.set(x, y, z, AIR)

    # planting: beds against the walls, trees that lean over the water, red drifts, lily pads
    def bed(x0, z0, x1, z1, y, wild=0.5):
        for x in range(x0, x1 + 1):
            for z in range(z0, z1 + 1):
                e = min(x - x0, x1 - x, z - z0, z1 - z) + 1.5 * noise2(x, z, seed + 20, 4)
                if e < 0 or t.get(x, y, z) not in (AIR, WATER, None):
                    continue
                for yy in range(-11, y):
                    if t.get(x, yy, z) in (AIR, WATER, None):
                        t.set(x, yy, z, DIRT if yy > y - 4 else st("stone"))
                t.set(x, y, z, GRASS)
                v = noise2(x, z, seed + 21, 3.5)
                if v > 0.15:
                    t.set(x, y + 1, z, leaf)
                    if v > 0.45:
                        t.set(x, y + 2, z, leaf)
                elif rnd.random() < wild:
                    t.set(x, y + 1, z, st(rnd.choice(("red_tulip", "poppy", "short_grass", P + "spider_lily", "fern", "poppy"))))

    def maple(x, z, y, h, r):
        """A broad old tree: a leaning trunk and three or four flat clouds of leaves."""
        a = rnd.random() * math.tau
        px, pz = x, z
        for k in range(h):
            f = (k / h) ** 2 * 2.5
            nx, nz = x + int(round(math.cos(a) * f)), z + int(round(math.sin(a) * f))
            t.set(nx, y + k, nz, log("dark_oak"))
            if (nx, nz) != (px, pz):
                t.set(px, y + k, pz, log("dark_oak"))
            px, pz = nx, nz
        blobs = [(px, y + h, pz, r)] + [(px + int(math.cos(b) * r * 0.8), y + h - 1 - i % 2, pz + int(math.sin(b) * r * 0.8), r * 0.72)
                                        for i, b in enumerate((a + 1.2, a + 3.1, a + 4.9))]
        for bx, by, bz, br in blobs:
            n = int(math.ceil(br))
            for dx in range(-n, n + 1):
                for dy in range(-2, 3):
                    for dz in range(-n, n + 1):
                        q = math.sqrt(dx * dx + dz * dz + (dy * 1.9) ** 2)
                        if q <= br - 0.7 * (hash3(bx + dx, by + dy, bz + dz) % 100 / 100) and t.get(bx + dx, by + dy, bz + dz) in (None, AIR):
                            t.set(bx + dx, by + dy, bz + dz, leaf)

    bed(2, 24, 29, 40, -1)
    bed(2, 2, 32, 6, 0)
    bed(46, 2, 60, 9, -2)
    bed(84, 2, 89, 34, -1)
    bed(82, 48, 89, 57, -1)
    bed(52, 70, 66, 89, -1)
    bed(26, 80, 40, 89, -2)
    bed(2, 42, 5, 89, -1)
    bed(48, 26, 55, 33, -2)
    bed(68, 80, 86, 89, 1)
    for x, z, y, h, r in ((10, 32, 0, 9, 5.5), (21, 28, 0, 7, 4.6), (4, 5, 1, 12, 5), (87, 14, 0, 9, 4.6), (86, 52, 0, 7, 4), (59, 81, 0, 10, 6),
                          (32, 85, -1, 8, 4.8), (52, 29, -1, 6, 3.6), (4, 47, 0, 11, 4.6), (80, 85, 2, 8, 4.8), (53, 5, -1, 8, 4.5)):
        maple(x, z, y, h, r)
    for x in range(2, w - 2):
        for z in range(2, d - 2):
            if t.get(x, WL, z) == WATER and t.get(x, WL + 1, z) == AIR:
                v = noise2(x, z, seed + 22, 6)
                if v > 0.3 and hash3(x, z, 5) % 3:
                    t.set(x, WL + 1, z, st("lily_pad"))
    # leaves over the edges: drifts on the hall roof, strands down the walls
    for (x, y, z), s in list(t.c.items()):
        if s[0] in ("mud_bricks", "mud_brick_slab", "mud_brick_stairs", "granite", "granite_slab", "brown_terracotta") and x < 26 and z > 52:
            if noise2(x, z, seed + 23, 8) > 0.05 and t.get(x, y + 1, z) in (None, AIR) and x > 12:
                t.set(x, y + 1, z, leaf)
    creepers(t, seed, ("calcite", "diorite", "andesite", P + "stucco", "mossy_stone_bricks"), 26, leaf, 9, WL)
    creepers(t, seed + 60, ("calcite", "diorite", "andesite"), 14, None, 7, WL)
    for x, y, z in ((36, 6, 4), (42, 6, 4), (36, 6, 20), (42, 6, 20), (32, 6, 38), (44, 6, 46), (53, 2, 39), (78, 2, 46), (70, 2, 60), (84, 2, 60), (84, 2, 78), (52, 2, 13), (52, 2, 19)):
        t.set(x, y, z, wall("diorite"))
        t.set(x, y + 1, z, lantern())
    for x, z in ((50, 35), (28, 48), (60, 56), (70, 52), (56, 28), (30, 74), (46, 74)):
        if t.get(x, WL - 1, z) == WATER:
            for _ in range(2):
                t.add_mark("mobs", [x, WL - 1, z, "minecraft:tropical_fish"])
    return t


# ------------------------------------------------------------------------ the tethered stacks
def tethered_stacks(seed=191):
    """Three stacks the sea has cut off a headland, roped together by whoever kept a signal burning on the last one.

    From the owner's 2026-12-28 flying clip only the reason was taken: waves cut a cliff into a row of stacks that stands
    in line with the land and wears away at the foot, and people span what the sea has cut. Worn feet, flat beds of dark
    rock and heather tops, a stair in a cleft, a turf hut and an open bell frame are ours.
    """
    w, d, cx = 46, 112, 23
    t = Template("tethered_stacks", w, d, -16, 44)
    t.keep_all = True
    rnd = random.Random(seed)
    TOP = 18                                                  # feet on every top and at both ends of every bridge
    beds = (st("cobbled_deepslate"), st("cobblestone"), st("cobblestone"), st("smooth_basalt"), st("cobblestone"), st("mossy_cobblestone"), st("cobbled_deepslate"))
    turf = {}

    def rock(x, y, z):
        if hash3(x, y, z, seed) % 14 == 0:
            return beds[hash3(z, x, y) % 5]
        if (y * 2 + int(3 * noise2(x, z, seed + 1, 18)) + 40) % 35 == 12:
            return st("calcite")                               # one thin pale seam
        return beds[(y * 2 + int(3 * noise2(x, z, seed + 1, 18)) + 40) // 5 % len(beds)]

    def stack(sx, sz, r, crag, side):
        """crag: how high the shoulder on one side (-1 west, 1 east) stands over the flat top."""
        for dx, dz, dd in disc(int(r * 1.35) + 2):
            a = math.atan2(dz, dx)
            x, z = sx + dx, sz + dz
            if not (0 <= x < w and 0 <= z < d):
                continue
            rough = 1.5 * noise2(x * 1.3, z * 1.3, seed + 2, 6) - 0.75 + 0.7 * math.sin(a * 3 + sz)
            for y in range(-16, TOP + crag):
                foot = 1.28 - 0.028 * (y + 16) if y < -4 else 0.94 - 0.10 * max(0, 1 - abs(y - 0.5) / 4.5)
                bed = 0.5 if (y + 16) // 4 % 2 else -0.4
                if y >= TOP:
                    over = (dx * side - r * 0.30) / (r * 0.7)   # the shoulder: steep inside, sheer outside
                    if over <= 0 or y - TOP > crag * min(1, over * 2.4) * (0.75 + 0.5 * noise2(x, z, seed + 3, 4)) or abs(dz) > r * 0.8:
                        continue
                if dd <= r * foot + rough + bed:
                    t.set(x, y, z, rock(x, y, z))
                    if y >= TOP - 1:
                        turf[(x, z)] = y
        for (x, z), y in list(turf.items()):
            if math.hypot(x - sx, z - sz) > r * 1.4:
                continue
            n = noise2(x, z, seed + 4, 6)
            t.set(x, y, z, GRASS if n > 0.3 else st("moss_block") if n > 0.2 else rock(x, y, z))
            if y > TOP - 1 or n <= 0.3:
                continue
            if rnd.random() < 0.3:
                t.set(x, y + 1, z, st(rnd.choice(("short_grass", "short_grass", "fern", "allium", "oxeye_daisy"))))

    stack(cx, 18, 13, 7, -1)
    stack(cx, 56, 13, 9, 1)
    stack(cx, 95, 12, 4, -1)

    # ---- a landing of planks and a stair up a cleft in the first stack
    for z in range(0, 8):
        for x in range(cx - 2, cx + 3):
            t.set(x, 0, z, st("spruce_planks") if hash3(x, z, seed) % 9 else st("oak_planks"))
            for y in range(1, 6):
                t.set(x, y, z, AIR)
        if z % 3 == 0:
            for x in (cx - 2, cx + 2):
                for y in range(-16, 2):
                    if t.get(x, y, z) in (None, AIR, WATER):
                        t.set(x, y, z, log("spruce"))
                t.set(x, 2, z, lantern() if z == 0 else st("spruce_fence"))
    for k in range(TOP - 1):                                   # step k stands at height 1 + k
        z = 7 + k
        for x in range(cx - 1, cx + 2):
            for y in range(1 + k, TOP + 8):
                t.set(x, y, z, AIR)
            t.set(x, 1 + k, z, stairs("cobblestone" if hash3(x, z) % 4 else "mossy_cobblestone", "south"))
            for y in range(1 + k - 3, 1 + k):
                t.set(x, y, z, rock(x, y, z))
        turf.pop((cx, z), None)
    for z in range(7 + TOP - 1, 18 + 13):
        for x in range(cx - 1, cx + 2):
            t.set(x, TOP - 1, z, st("dirt_path") if hash3(x, z, 3) % 5 else st("coarse_dirt"))
            for y in range(TOP, TOP + 6):
                t.set(x, y, z, AIR)

    # ---- the rope bridges (they swing and sag in the game, see §35e)
    def bridge(z0, z1):
        def sag(z):
            u = (2 * z - z0 - z1) / (z1 - z0)
            return 2 * TOP - round(5 * (1 - u * u))

        def rail_y(z):
            return (sag(z) + 1) // 2 if sag(z) % 2 == 0 else (sag(z) - 1) // 2
        for z in range(z0 - 1, z1 + 2):
            for x in range(cx - 2, cx + 3):
                for y in range(rail_y(min(max(z, z0), z1)), TOP + 6):
                    t.set(x, y, z, AIR)
        for z in range(z0, z1 + 1):
            s = sag(z)
            full = s % 2 == 0
            y = s // 2 - 1 if full else (s - 1) // 2
            for x in range(cx - 2, cx + 3):
                if abs(x - cx) == 2 and not full:
                    continue
                t.set(x, y, z, st("projectzero:bridge_board", axis="z", tone=str(hash3(z, seed) % 3), top=full))
            for x in (cx - 2, cx + 2):
                t.set(x, rail_y(z), z, st("projectzero:rope_rail", axis="z", post=(z - z0) % 2 == 0 or z == z1))
        for z in (z0 - 1, z1 + 1):
            for x in range(cx - 2, cx + 3):
                for y in range(TOP - 5, TOP):
                    if t.get(x, y, z) in (None, AIR, WATER):
                        t.set(x, y, z, rock(x, y, z))
                t.set(x, TOP - 1, z, st("dirt_path") if abs(x - cx) < 2 else rock(x, TOP - 1, z))
            for x in (cx - 2, cx + 2):
                for y in range(TOP, TOP + 2):
                    t.set(x, y, z, st("stripped_spruce_log", axis="y"))
                t.set(x, TOP + 2, z, lantern() if x < cx else slab("spruce"))

    def edge(z, step):
        """The last row of a top along the middle where rock still carries the whole deck."""
        while all(t.get(x, TOP - 1, z + step) not in (None, AIR, WATER) for x in (cx - 2, cx, cx + 2)):
            z += step
        return z
    a0, a1 = edge(26, 1), edge(56, -1)
    b0, b1 = edge(56, 1), edge(95, -1)
    bridge(a0, a1)
    bridge(b0, b1)
    for z in list(range(a1 + 2, b0 - 1)) + list(range(b1 + 2, 95)):
        for x in range(cx - 1, cx + 2):
            t.set(x, TOP - 1, z, st("dirt_path") if hash3(x, z, 5) % 5 else st("coarse_dirt"))
            for y in range(TOP, TOP + 5):
                t.set(x, y, z, AIR)

    # ---- the keeper's hut on the middle stack, its back to the weather
    hx0, hz0, hx1, hz1 = cx - 10, 52, cx - 4, 60
    for x in range(hx0 - 1, hx1 + 2):
        for z in range(hz0 - 1, hz1 + 2):
            for y in range(TOP, TOP + 11):
                t.set(x, y, z, AIR)
            for y in range(TOP - 6, TOP):
                if t.get(x, y, z) in (None, AIR, WATER) and hx0 <= x <= hx1 and hz0 <= z <= hz1:
                    t.set(x, y, z, rock(x, y, z))
    for x in range(hx0, hx1 + 1):
        for z in range(hz0, hz1 + 1):
            t.set(x, TOP - 1, z, st("spruce_planks"))
            corner = x in (hx0, hx1) and z in (hz0, hz1)
            if x in (hx0, hx1) or z in (hz0, hz1):
                for y in range(TOP, TOP + 4):
                    t.set(x, y, z, log("spruce") if corner else st("cobblestone") if y == TOP else log("stripped_spruce", "z" if x in (hx0, hx1) else "x"))
    mid = (hx0 + hx1) // 2
    for k in range(5):                                         # a turf roof, a block a course, ridge along the hut
        for z in range(hz0 - 1, hz1 + 2):
            for x in (hx0 - 1 + k, hx1 + 1 - k):
                y = TOP + 3 + k
                if hx0 - 1 + k > hx1 + 1 - k:
                    continue
                t.set(x, y, z, GRASS if hash3(x, z, 9) % 4 else st("moss_block"))
                if k and z in (hz0, hz1):
                    for q in range(min(x, 2 * mid - x) + 1, max(x, 2 * mid - x)):
                        t.set(q, y, z, st("spruce_planks"))
    dz = (hz0 + hz1) // 2
    for y in range(TOP, TOP + 2):
        t.set(hx1, y, dz, st("spruce_door", facing="west", half="lower" if y == TOP else "upper", hinge="left", open="false", powered="false"))
    for x in range(hx1 + 1, cx - 1):
        t.set(x, TOP - 1, dz, st("dirt_path"))
        for y in range(TOP, TOP + 3):
            t.set(x, y, dz, AIR)
    for z in (hz0 + 2, hz1 - 2):
        t.set(hx0, TOP + 2, z, st("glass_pane", north="true", south="true", east="false", west="false", waterlogged="false"))
    t.set(hx0 + 1, TOP, hz0 + 1, st("barrel", facing="up", open="false"))
    t.set(hx0 + 1, TOP, hz1 - 1, st("smoker", facing="east", lit="false"))
    t.set(mid, TOP + 5, dz, lantern(True))
    t.set(mid, TOP + 6, dz, log("spruce", "x"))
    for q in range(hx0 + 1, hx1):
        if q != mid and t.get(q, TOP + 6, dz) in (None, AIR):
            t.set(q, TOP + 6, dz, log("spruce", "x"))
    chest(t, hx0 + 1, TOP, dz, "east", KEEP_LOOT)

    # ---- the signal on the last stack: an open frame with a bell, a fire basket on top
    fz = 97
    for x in range(cx - 4, cx + 5):
        for z in range(fz - 4, fz + 5):
            for y in range(TOP, TOP + 24):
                t.set(x, y, z, AIR)
            for y in range(TOP - 5, TOP):
                if t.get(x, y, z) in (None, AIR, WATER):
                    t.set(x, y, z, rock(x, y, z))
            t.set(x, TOP - 1, z, st("coarse_dirt") if hash3(x, z, 7) % 3 else GRASS)
    for sx in (-1, 1):
        for sz in (-1, 1):
            for y in range(TOP - 1, TOP + 15):
                lean = 3 if y < TOP + 6 else 2                 # the legs lean together, in one step
                t.set(cx + sx * lean, y, fz + sz * lean, log("spruce"))
    for y, r in ((TOP + 5, 3), (TOP + 14, 2)):
        for q in range(-r, r + 1):
            for s in (-r, r):
                if abs(q) < r:
                    t.set(cx + q, y, fz + s, log("spruce", "x"))
                    t.set(cx + s, y, fz + q, log("spruce", "z"))
    for q in range(-1, 2):                                     # the bell's beam
        t.set(cx + q, TOP + 5, fz, log("stripped_spruce", "x"))
    for q in (-2, 2):
        t.set(cx + q, TOP + 5, fz, log("stripped_spruce", "x"))
    t.set(cx, TOP + 4, fz, st("bell", attachment="ceiling", facing="north", powered="false"))
    for x in range(cx - 2, cx + 3):                            # the platform and its fire
        for z in range(fz - 2, fz + 3):
            if abs(x - cx) < 2 and abs(z - fz) < 2:
                t.set(x, TOP + 14, z, st("spruce_planks"))
            if abs(x - cx) == 2 or abs(z - fz) == 2:
                t.set(x, TOP + 15, z, st("spruce_fence"))
    t.set(cx, TOP + 15, fz, st("cobblestone"))
    t.set(cx, TOP + 16, fz, st("campfire", facing="north", lit="true", signal_fire="false", waterlogged="false"))
    for y in range(TOP, TOP + 15):                             # a post of its own for the ladder
        t.set(cx + 1, y, fz + 2, log("spruce"))
        t.set(cx + 1, y, fz + 1, st("ladder", facing="north", waterlogged="false"))

    # ---- two bent spruces and what hangs from the edges
    for a, b in ((cx + 7, 22), (cx - 8, 70)):
        if (a, b) in turf:
            y = turf[(a, b)]
            t.set(a, y, b, DIRT)
            small_tree(t, a, y + 1, b, rnd, "spruce", ("spruce",), 6, 2.3)
    # what lies over a foot under water is sea: left open, it would be cleared to air and only fill up again bit by bit
    for x in range(w):
        for z in range(d):
            solid = [y for y in range(-16, 44) if t.get(x, y, z) is not None]
            for y in range(solid[-1] + 1 if solid else 0, 0):
                t.set(x, y, z, WATER)
    return t


BUILDERS = {f.__name__: f for f in (verdigris_court, emberbrick_keep, candle_causeway, echo_ring, hoarglass_palace, lantern_eyrie, shattered_rose,
                                    gullwatch_isle, redleaf_locks, tethered_stacks)}


# ======================================================================== where they stand
V = "minecraft:"
PLACES = {   # biomes, structure settings, spacing and separation in chunks
    "verdigris_court": ([V + b for b in ("plains", "sunflower_plains", "meadow", "birch_forest", "old_growth_birch_forest", "flower_forest", "cherry_grove")],
                        dict(base="max", max_relief=14, blend=0), 52, 24),
    "emberbrick_keep": ([V + b for b in ("dark_forest", "taiga", "old_growth_pine_taiga", "old_growth_spruce_taiga", "forest")] + [P + "capwood"],
                        dict(base="median", max_relief=18, blend=10), 50, 22),
    "candle_causeway": ([V + "swamp", V + "mangrove_swamp", P + "sunken_marsh", P + "drowned_grove"], dict(site="water", max_relief=20, water_share=75), 14, 5),
    "echo_ring": ([V + b for b in ("savanna", "plains", "desert", "sparse_jungle")] + [P + "baobab_savanna", P + "bloodmoon_steppe", P + "copper_steppe"],
                  dict(base="median", max_relief=14, blend=12), 52, 24),
    "hoarglass_palace": ([V + "snowy_plains", V + "snowy_taiga", P + "crystal_tundra", P + "white_reach", P + "stillsnow_plateau"],
                         dict(base="median", max_relief=22, blend=12, water_share=10), 40, 16),
    "lantern_eyrie": ([V + b for b in ("frozen_peaks", "jagged_peaks", "snowy_slopes", "grove", "stony_peaks")]
                      + [P + b for b in ("frostpine_heights", "greywind_heights", "mistpine_slopes", "cloud_sea_peaks", "cloud_columns", "stillsnow_plateau")],
                      dict(site="cliff", hang=16, min_y=90), 22, 8),
    "shattered_rose": ([V + b for b in ("dark_forest", "old_growth_spruce_taiga", "windswept_forest", "forest")] + [P + "gloamwood", P + "mana_wastes"],
                       dict(base="low", max_relief=16, blend=10), 54, 24),
    "gullwatch_isle": ([V + b for b in ("ocean", "cold_ocean", "lukewarm_ocean", "river", "beach", "stony_shore")],
                       dict(site="water", max_relief=34, water_share=12), 30, 12),
    "tethered_stacks": ([V + b for b in ("ocean", "cold_ocean", "river", "beach", "stony_shore")] + [P + b for b in ("fjord", "black_strand", "basalt_shore")],
                        dict(site="water", max_relief=30, water_share=10), 34, 14),
    "redleaf_locks": ([P + "amberwood", P + "redmaple_woods"], dict(base="median", max_relief=16, blend=12), 30, 12),
}


def write_places():
    """The structure, its placement grid and its biome tag. What keeps it off other builds and towns is WildSpacing."""
    data = OUT.parent
    for tid, (biomes, settings, spacing, separation) in PLACES.items():
        struct = {"type": P + "landmark", "templates": [tid], **settings, "biomes": f"#{P}has_structure/{tid}",
                  "step": "surface_structures", "spawn_overrides": {}, "terrain_adaptation": "none"}
        grid = {"structures": [{"structure": P + tid, "weight": 1}],
                "placement": {"type": "minecraft:random_spread", "spacing": spacing, "separation": separation,
                              "salt": hash3(*map(ord, tid)) & 0x3fffffff}}
        tag = {"replace": False, "values": [b if b.startswith(V) else {"id": b, "required": False} for b in biomes]}
        for path, content in ((f"worldgen/structure/{tid}", struct), (f"worldgen/structure_set/{tid}", grid),
                              (f"tags/worldgen/biome/has_structure/{tid}", tag)):
            (data / f"{path}.json").write_text(json.dumps(content, indent=2) + "\n")


def write_loot():
    """Three chests: a plundered ruin, a garrison's stores, a court's valuables."""
    def entry(item, weight, lo=1, hi=1):
        return {"type": "minecraft:item", "name": item if ":" in item else V + item, "weight": weight,
                "functions": [{"function": "minecraft:set_count", "count": {"type": "minecraft:uniform", "min": lo, "max": hi}}]}
    rare = [entry("golden_apple", 6), entry("experience_bottle", 8, 2, 6), entry("diamond", 4, 1, 3), entry(P + "mana_crystal", 8, 1, 3)]
    tables = {
        "grand_ruin": [entry("bone", 10, 2, 6), entry("string", 8, 1, 5), entry("iron_ingot", 9, 1, 5), entry("gold_nugget", 9, 3, 12),
                       entry("candle", 8, 1, 4), entry("book", 6, 1, 3), entry("amethyst_shard", 5, 1, 5), entry("name_tag", 2)],
        "grand_keep": [entry("bread", 10, 2, 6), entry("arrow", 10, 6, 20), entry("iron_ingot", 10, 2, 7), entry("leather", 7, 2, 5),
                       entry("coal", 8, 3, 9), entry("shield", 3), entry("lantern", 6, 1, 3), entry("gold_ingot", 5, 1, 4)],
        "grand_court": [entry("gold_ingot", 10, 2, 6), entry("emerald", 9, 1, 5), entry("lapis_lazuli", 8, 3, 9), entry("book", 8, 1, 4),
                        entry("candle", 7, 2, 6), entry("clock", 3), entry("spyglass", 3), entry("honey_bottle", 5, 1, 2)],
    }
    for name, common in tables.items():
        table = {"type": "minecraft:chest", "pools": [{"rolls": {"type": "minecraft:uniform", "min": 4, "max": 7}, "entries": common},
                                                      {"rolls": 1, "entries": rare}]}
        (OUT.parent / f"loot_table/chests/{name}.json").write_text(json.dumps(table, indent=2) + "\n")


def main():
    only = [a for a in sys.argv[1:] if a in BUILDERS]
    for tid, fn in BUILDERS.items():
        if only and tid not in only:
            continue
        t = fn()
        size = t.write(OUT)
        print(f"{tid}: {t.w}x{t.ymax - t.ymin + 1}x{t.d}, {len(t.c)} cells, {size // 1024} KB")
    write_places()
    write_loot()


if __name__ == "__main__":
    main()
