"""What the Wardwright Dominion left (DESIGN-DOCUMENT §24c, §32f): the Unfinished Spire and its cliff temples.

Pale limestone laid in courses, bands of green copper, and wardens everywhere: broad stone soldiers with a small sunk
head and one upright slit for an eye. The same figure stands here at every size; the live ones are entities.
"""
import math
import random

from grand_builds import AIR, HANG, OPP, P, V, arch, candles, chest, crenels, disc, drum, fill, floor, mottle, put, ring_marks, round_cells, slot, st
from landmarks import hash3, lantern, limb, noise2, noise3, slab, stairs, wall
from sculpt import ball, box, rod, sculpt, tapered
from stationkit import Template

HOLD = P + "chests/dominion_hold"
COPPER, GREEN = st("waxed_weathered_cut_copper"), st("waxed_oxidized_cut_copper")
EYE = st("ochre_froglight", axis="y")


def stone(seed):
    return mottle(seed, (6, st("smooth_sandstone")), (4, st("cut_sandstone")), (1, st(P + "limestone")), scale=6, stray=0.05)


def carved(seed):
    """The darker stone the wardens are cut from, so they stand out from the walls behind them."""
    return mottle(seed, (4, st("polished_tuff")), (3, st("tuff_bricks")), (1, st("tuff")), scale=4, stray=0.08)


def colossus(t, at, h, facing, seed, tool="shield", mat=None, broken=None):
    """A warden h blocks tall at `at` (middle of its feet), hands on what it holds before it."""
    s = h / 10.0                                                # figure units: ten tall
    m = mat or carved(seed)
    dark = mottle(seed + 1, (3, st("waxed_weathered_cut_copper")), (2, st("waxed_oxidized_cut_copper")), scale=3)
    trim = st("chiseled_sandstone")
    shapes = [
        (box((0, 9.05, -1.05), (0.14, 0.42, 0.5)), EYE),                                    # the slit
        (box((0, 9.0, -0.15), (0.78, 0.95, 0.85), 0.25), m),                                # the head, sunk between the shoulders
        (box((0, 9.75, -0.1), (0.35, 0.45, 0.9), 0.1), dark),                               # its low crest
        (box((0, 7.0, 0), (1.75, 1.35, 1.15), 0.4), m),                                     # the chest: stacked slabs
        (box((0, 5.45, 0), (1.45, 0.45, 0.95), 0.2), dark),
        (box((0, 7.9, -0.2), (1.35, 0.22, 1.15), 0.1), dark),
    ]
    for k in (-1, 1):
        shapes += [
            (box((k * 2.45, 7.75, 0), (0.95, 0.75, 1.2), 0.35), m),                         # shoulder blocks
            (box((k * 2.45, 7.0, 0), (1.0, 0.16, 1.25), 0.1), dark),
            (rod((k * 2.5, 7.0, 0), (k * 2.3, 5.4, -0.55), 0.62, 0.55), m),                 # arms down and in
            (rod((k * 2.3, 5.4, -0.55), (k * 0.65, 4.75, -1.75), 0.55, 0.5), m),
            (box((k * 0.5, 4.7, -1.85), (0.55, 0.42, 0.55), 0.15), trim),                   # hands
            (tapered((k * 0.95, 0), (0.95, 1.05), (0.75, 0.85), 0, 4.2, 0.2), m),           # legs
            (box((k * 0.95, 0.35, -0.35), (1.0, 0.4, 1.35), 0.15), dark),
        ]
    shapes += [(tapered((0, 0), (1.75, 1.2), (1.3, 0.9), 3.0, 5.2, 0.2), m)]                # a stone kilt
    if tool == "shield":
        shapes = [(tapered((0, -2.2), (0.55, 0.3), (1.25, 0.3), 0, 4.3, 0.1), dark)] + shapes      # a kite shield, point down
        shapes = [(box((0, 3.1, -2.5), (0.2, 0.9, 0.3)), EYE)] + shapes
    else:                                                       # a maul, head on the ground
        shapes = [(rod((0, 1.2, -1.9), (0, 5.4, -1.9), 0.28), dark), (box((0, 0.75, -1.9), (1.25, 0.75, 0.7), 0.1), m)] + shapes
    sculpt(t, at, shapes, (-4, 0, -3.2), (4, 10.4, 2), facing, s, broken)


# ======================================================================== the Unfinished Spire
def unfinished_spire(seed=401):
    w = d = 86
    c = w // 2
    t = Template("unfinished_spire", w, d, -6, 128)
    t.keep_all = True
    rnd = random.Random(seed)
    m = stone(seed)
    course = mottle(seed + 1, (3, st("cut_sandstone")), (2, st("chiseled_sandstone")), scale=2)
    paving = mottle(seed + 2, (4, st("smooth_sandstone")), (2, st(P + "limestone")), (1, st("cut_red_sandstone")), scale=3)
    raw = mottle(seed + 3, (3, st("sandstone")), (2, st("cobblestone")), (1, st("red_sandstone")), scale=3, stray=0.2)
    SQ = 0.72
    # radius and foot of each tier; the sixth was never finished
    tiers = [(34, 0, 21), (28, 21, 18), (23, 39, 17), (18, 56, 17), (14, 73, 16), (11, 89, 21)]

    def broken_top(x, z):
        a = math.atan2(z - c, x - c)
        return 95 + 9 * math.sin(a * 1 + 0.6) + 4 * noise2(x, z, seed + 9, 4) + (4 if hash3(x, z) % 9 == 0 else 0)

    # a paved apron with its corner pits, half of them never filled
    for dx, dz, dd in disc(40, SQ):
        x, z = c + dx, c + dz
        if 0 <= x < w and 0 <= z < d:
            put(t, x, -1, z, paving if noise2(x, z, seed + 4, 5) > -0.35 or dd < 35 else st("red_sand"))
            for y in range(-6, -1):
                put(t, x, y, z, raw)

    for n, (r, y0, h) in enumerate(tiers):
        last = n == len(tiers) - 1
        for dx, dz, dd in disc(r, SQ):
            x, z = c + dx, c + dz
            shell = dd > r - 2.35
            rib = dd > r - 0.65 and (min(abs(dx), abs(dz)) in (r // 3, r // 3 + 1) or (abs(abs(dx) - abs(dz)) < 1.5))
            if not shell:
                for y in range(y0, y0 + h - 2):
                    t.set(x, y, z, AIR)
                for y in (y0 + h - 2, y0 + h - 1):
                    if not last:
                        put(t, x, y, z, paving if y == y0 + h - 1 else m)
                continue
            top = y0 + h - 1 if not last else int(broken_top(x, z))
            for y in range(y0, top + 1):
                rel = y - y0
                s = m
                if dd > r - 0.65:
                    s = COPPER if rel in (0, h - 2) and not rib else course if rel in (1, h - 3) else m
                    if rel in (h - 1,) and not last:
                        s = GREEN
                put(t, x, y, z, s)
        if not last:                                            # a parapet round every terrace
            crenels(t, round_cells(c, c, r, SQ), y0 + h, m, slab("sandstone"))
        # ribs stand a block proud and end in a cap; blind arches between them with a lit slit in some
        for dx, dz, dd in disc(r + 1, SQ):
            if dd > r + 0.35 and (min(abs(dx), abs(dz)) in (r // 3, r // 3 + 1)):
                for y in range(y0, y0 + h - (0 if not last else 9)):
                    put(t, c + dx, y, c + dz, course if (y - y0) % 6 == 5 else m)
        for f, (ax, az) in (("north", (0, -1)), ("south", (0, 1)), ("west", (-1, 0)), ("east", (1, 0))):
            for u in range(-(r // 3) - 6, r // 3 + 7, 4):
                if abs(u) < 4 or abs(u) in (r // 3, r // 3 + 1) or abs(u) > r * 0.62:
                    continue
                x, z = (c + u, c + az * r) if az else (c + ax * r, c + u)
                for y in range(y0 + 5, y0 + h - 6):
                    t.set(x, y, z, st("deepslate_tiles") if hash3(u, n, r) % 3 or y % 5 else EYE)
                t.set(x, y0 + h - 6, z, st("chiseled_sandstone"))

    # ---- doors: the great portal, and a way out onto every terrace on all four sides
    for n, (r, y0, h) in enumerate(tiers):
        if n == 0:
            for q, (half, rise) in enumerate(((5, 9), (4, 8), (3, 7), (3, 7))):
                arch(t, c - r - 1 + q, "x", c, 0, half, rise, 1, None, True)
            for s in (-1, 1):                                   # pillars and a copper hood
                for y in range(0, 14):
                    fill(t, c + s * 7, y, c - r - 2, c + s * 8, y, c - r - 1, st("chiseled_sandstone") if y in (0, 13) else st("cut_sandstone"))
            for k in range(8):
                for x in range(c - 8 + k, c + 9 - k):
                    for z in range(c - r - 2, c - r):
                        if k < 2 or x in (c - 8 + k, c + 8 - k):
                            t.set(x, 15 + k, z, COPPER)
                        else:
                            put(t, x, 15 + k, z, m)
            fill(t, c, 17, c - r - 3, c, 20, c - r - 3, EYE)
            continue
        for ax, az in ((0, -1), (0, 1), (-1, 0), (1, 0)):
            for k in range(0, 3):
                for u in (-1, 0, 1):
                    for y in range(0, 4 if u else 5):
                        x, z = (c + u, c + az * (r - k + 0)) if az else (c + ax * (r - k), c + u)
                        t.set(x, y0 + y, z, AIR)
            x, z = (c, c + az * (r + 1)) if az else (c + ax * (r + 1), c)
            for u in (-2, 2):
                x2, z2 = (c + u, z) if az else (x, c + u)
                t.set(x2, y0, z2, wall("sandstone"))
                t.set(x2, y0 + 1, z2, st(P + "brand_lamp") if n > 9 else st("lantern", hanging="false", waterlogged="false"))

    # ---- inside: a ramp of half steps winding up from hall to hall, and its landings
    turn = 0.62                                                 # where the first ramp starts (radians, clockwise from east)
    for n in range(len(tiers) - 1):
        r, y0, h = tiers[n]
        rn = tiers[n + 1][0]
        a, b = rn - 6.6, rn - 2.7
        mid = (a + b) / 2
        slope = 0.45 if n < 4 else 0.5
        arc = h / slope / mid                                   # how far round it goes
        for dx, dz, dd in disc(b + 0.6, SQ):
            e = math.hypot(dx, dz)
            if not a <= e <= b:
                continue
            ang = (math.atan2(dz, dx) - turn) % math.tau
            k = 0
            while ang + k * math.tau <= arc + 0.12:
                y = (ang + k * math.tau) * mid * slope
                q = min(int(y * 2), h * 2 - 1)
                yy = y0 - 1 + (q + 1) // 2                      # the cell the foot rests in or on
                x, z = c + dx, c + dz
                for up in range(1, 5):
                    if yy + up <= y0 + h + 3 and yy + up >= y0:
                        t.set(x, yy + up, z, AIR)
                if q >= 1:
                    t.set(x, yy, z, slab("smooth_sandstone", "bottom" if q % 2 else "double"))
                    put(t, x, yy - 1, z, m) if yy - 1 >= y0 else None
                    if yy - 2 >= y0 and (e < a + 0.9 or e > b - 0.9):
                        put(t, x, yy - 2, z, course)
                    if (e < a + 0.9 or e > b - 0.9) and int(ang * mid) % 9 == 0:       # legs under it
                        for v in range(y0, yy - 1):
                            put(t, x, v, z, m)
                k += 1
        for dx, dz, dd in disc(b + 1.6, SQ):                    # a kerb where the hole in the floor above has no ramp under it
            e = math.hypot(dx, dz)
            ang = (math.atan2(dz, dx) - turn) % math.tau
            x, z = c + dx, c + dz
            if arc * 0.72 < ang < arc - 0.02 and (b < e <= b + 1.0 or a - 1.0 <= e < a) and t.get(x, y0 + h - 1, z) not in (None, AIR):
                t.set(x, y0 + h, z, wall("sandstone"))
        turn = (turn + arc + 0.5) % math.tau

    # ---- what stands in the halls
    def warden(x, y, z, kind="legion_warden"):
        fill(t, x - 1, y - 1, z - 1, x + 1, y - 1, z + 1, COPPER)
        t.add_mark("mobs", [x, y, z, P + kind])
    # ground hall: two rows of colossi down the middle, the live ones between them
    for s in (-1, 1):
        for i, z in enumerate((c - 21, c - 9, c + 9)):
            colossus(t, (c + s * 11, 0, z), 14, "east" if s < 0 else "west", seed + i, "shield" if i % 2 else "maul") if abs(z - c) > 14 else None
    for x, z in ((c - 6, c - 14), (c + 6, c - 14), (c - 6, c + 12), (c + 6, c + 12)):
        warden(x, 0, z)
    fl = st("cut_red_sandstone")
    for z in range(c - 32, c + 14):
        for x in (c - 2, c - 1, c, c + 1, c + 2):
            put(t, x, -1, z, fl if abs(x - c) < 2 else course)
    # hall 2: a drawing floor, plans on lecterns, model blocks; hall 3: the carvers' yard; hall 4: barracks of stone; hall 5: the winch
    y = 21
    for k, (x, z, f) in enumerate(((c - 6, c - 5, "south"), (c + 6, c - 5, "south"), (c - 6, c + 6, "north"), (c + 6, c + 6, "north"))):
        t.set(x, y, z, st("lectern", facing=f, has_book="false", powered="false"))
        fill(t, x - 1, y, z + (2 if f == "south" else -2), x + 1, y, z + (2 if f == "south" else -2), slab("sandstone", "top"))
        t.set(x, y + 1, z + (2 if f == "south" else -2), candles(1 + k % 3))
    chest(t, c, y, c + 7, "north", HOLD)
    drum(t, c, c, 3, y, y, course, 1.0, False)
    for q, rr in enumerate((3, 3, 2, 2, 1, 1, 1)):              # a model of the tower as it was meant to be
        floor(t, c, c, rr, y + q, m)
    t.set(c, y + 7, c, st("lightning_rod", facing="up", powered="false", waterlogged="false"))
    y = 39
    for x, z, q in ((c - 7, c - 3, 3), (c + 5, c - 5, 2), (c + 2, c + 6, 3), (c - 5, c + 5, 1)):
        fill(t, x, y, z, x + q, y + q, z + q, raw)
    colossus(t, (c, y, c), 11, "north", seed + 40, "maul", None, lambda X, Y, Z: Y > y + 6 and noise3(X, Y, Z, seed + 41, 3) > 0.35)
    t.set(c + 8, y, c, st("stonecutter", facing="north"))
    t.set(c - 8, y, c + 1, st("grindstone", face="floor", facing="north"))
    y = 56
    for x, z in ((c - 4, c - 4), (c + 4, c - 4), (c - 4, c + 4), (c + 4, c + 4)):
        warden(x, y, z)
    chest(t, c, y, c, "north", HOLD)
    y = 73
    fill(t, c - 1, y, c, c + 1, y + 1, c, st("stripped_dark_oak_log", axis="x"))
    t.set(c, y + 2, c, st("grindstone", face="floor", facing="east"))
    for q in range(y + 3, 87):
        t.set(c, q, c, HANG)
    warden(c - 3, y, c - 3, "legion_captain")

    # ---- the top: ragged walls, timber scaffold, a jib with the last stone still hanging, and the record
    y = 89
    wood, plank = st("stripped_spruce_log", axis="y"), st("spruce_planks")
    for ax, az in ((1, 1), (-1, 1), (-1, -1), (1, -1)):         # four masts, floors of planks between them
        x, z = c + ax * 8, c + az * 8
        for q in range(y, 116 + 3 * (ax == az)):
            t.set(x, q, z, wood)
    for q in (97, 104, 111):
        for u in range(-7, 8):
            for x, z, ax in ((c + u, c - 8, "x"), (c + u, c + 8, "x"), (c - 8, c + u, "z"), (c + 8, c + u, "z")):
                if hash3(x, q, z, seed) % 9:
                    t.set(x, q, z, st("spruce_log", axis=ax))
                ix, iz = (x, z + (1 if z < c else -1)) if ax == "x" else (x + (1 if x < c else -1), z)
                for k in range(2):
                    jx, jz = (ix, iz + k * (1 if iz < c else -1)) if ax == "x" else (ix + k * (1 if ix < c else -1), iz)
                    if noise2(jx + q, jz, seed + 50, 3) > -0.55:
                        t.set(jx, q, jz, slab("spruce", "top"))
    for q in range(y, 112):                                     # ladders up one mast
        t.set(c + 7, q, c + 8, AIR)
        t.set(c + 8, q, c + 7, st("ladder", facing="north", waterlogged="false"))
    # the jib and the block it was lifting: a copper eye for a warden forty blocks tall
    mast = 118
    fill(t, c - 8, 112, c - 8, c - 8, mast, c - 8, wood)
    for k in range(-4, 20):
        t.set(c - 8 - k, mast + 1, c - 8, st("stripped_spruce_log", axis="x")) if 0 <= c - 8 - k < w else None
    for q in range(mast - 24, mast + 1):
        t.set(c - 25, q, c - 8, HANG)
    sculpt(t, (c - 25, mast - 32, c - 8), [(box((0, 3, 0), (1.2, 2.2, 3.4), 0.3), EYE), (box((0, 3.5, 0), (3.2, 3.9, 2.6), 0.6), st("waxed_oxidized_copper"))],
           (-4, -1, -4), (4, 8, 4))
    # cable stays from the masts down to the third terrace
    for ax, az in ((1, 1), (-1, 1), (-1, -1), (1, -1)):
        for side in (0, 1):
            y1, y2 = 114, 58
            for q in range(y2, y1):
                f = (y1 - q) / (y1 - y2)
                rr = 8 + f * 10.5
                x, z = c + ax * round(rr if side else 8 + f * 6), c + az * round(8 + f * 6 if side else rr)
                if t.get(x, q, z) in (None, AIR):
                    t.set(x, q, z, HANG)
    # the record table on the last floor, the captain's stone beside it
    fill(t, c - 2, y, c - 1, c + 2, y, c + 1, course)
    t.set(c, y + 1, c, st(P + "dominion_record"))
    for s in (-1, 1):
        t.set(c + s * 2, y + 1, c, candles(3))
    chest(t, c, y, c + 4, "north", HOLD)
    warden(c - 5, y, c, "legion_captain")
    warden(c + 5, y, c, "legion_captain")

    # colossi on the terraces, looking out; one lies where it fell
    for n, size, ax, az, f in ((0, 13, 1, 1, "east"), (0, 13, -1, 1, "west"), (1, 12, 1, -1, "north"), (1, 12, -1, -1, "north"), (2, 11, 1, 1, "south"),
                               (2, 11, -1, 1, "south")):
        r, y0, h = tiers[n]
        k = r - 3
        u = int(r * 0.72) - 1
        colossus(t, (c + ax * u, y0 + h, c + az * u), size, f, seed + 60 + n, "shield" if ax > 0 else "maul")
    for s in (-1, 1):                                           # two great ones at the portal
        colossus(t, (c + s * 15, 0, 5), 19, "north", seed + 70 + s, "shield")
    # stone never lifted, lying about the apron
    for k in range(16):
        x, z = rnd.randint(3, w - 6), rnd.randint(3, d - 6)
        if math.hypot(x - c, z - c) < 40 or abs(x - c) < 9:
            continue
        q = rnd.randint(1, 2)
        fill(t, x, 0, z, x + q + 1, q, z + q, raw)
    return t


# ======================================================================== a temple front in a cliff
def dominion_front(seed=431):
    w, d = 62, 50
    c = w // 2
    t = Template("dominion_front", w, d, -10, 48)
    t.keep_all = True
    m = stone(seed)
    course = mottle(seed + 1, (3, st("cut_sandstone")), (1, st("chiseled_sandstone")), scale=2)
    paving = mottle(seed + 2, (4, st("smooth_sandstone")), (2, st(P + "limestone")), (1, st("cut_red_sandstone")), scale=3)
    FACE = 14
    fill(t, 1, 0, 0, w - 2, 44, FACE - 1, AIR)                    # the bay cut for it
    for x in range(0, w):
        for z in range(0, FACE + 6):
            put(t, x, -1, z, paving)
            for y in range(-10, -1):
                if z > 0 or y > -4:
                    put(t, x, y, z, m if y > -4 else mottle(seed + 3, (2, st("sandstone")), (1, st("red_sandstone"))))
    # the front itself: three storeys drawn on the rock, each set back a step
    for y in range(0, 44):
        back = 0 if y < 24 else 2 if y < 34 else 4
        half = 28 if y < 24 else 22 if y < 34 else int(17 - (y - 34) * 1.5)
        if half < 1:
            break
        for x in range(c - half, c + half + 1):
            for z in range(FACE + back, FACE + 6):
                put(t, x, y, z, m)
            z = FACE + back
            u = abs(x - c)
            if y in (22, 23, 32, 33):
                t.set(x, y, z, COPPER if y % 2 else st("chiseled_sandstone"))
                if y % 2:
                    t.set(x, y, z - 1, slab("sandstone", "top"))
            if y < 22 and u in (11, 12, 26, 27):                # half columns
                t.set(x, y, z - 1, st("cut_sandstone") if y not in (0, 1, 21) else st("chiseled_sandstone"))
            if 24 <= y < 32 and u % 6 in (3, 4) and 25 <= y <= 30:
                t.set(x, y, z, st("deepslate_tiles") if y != 28 else EYE)
                t.set(x, y, z + 1, st("deepslate_tiles"))
    t.set(c, 36, FACE + 3, EYE)
    fill(t, c, 35, FACE + 3, c, 39, FACE + 3, EYE)
    # the door, three frames deep
    for q, (half, rise) in enumerate(((5, 11), (4, 10), (3, 9), (3, 9), (3, 9), (3, 9))):
        arch(t, FACE + q, "x", c, 0, half, rise, 1, None, True)
    for s in (-1, 1):                                           # the two wardens cut from the same rock
        colossus(t, (c + s * 19, 0, FACE - 4), 21, "north", seed + 7 + s, "shield" if s < 0 else "maul")
        fill(t, c + s * 19 - 6, 0, FACE - 3, c + s * 19 + 6, 0, FACE - 1, course)
        for z in (3, 9):
            t.set(c + s * 7, 0, z, st("cut_sandstone"))
            t.set(c + s * 7, 1, z, st("campfire", facing="north", lit="true", signal_fire="false", waterlogged="false"))
    # the hall behind: a nave of square piers, dormant wardens between them, a sealed stone door at its end
    z0, z1, hw, hh = FACE + 6, d - 4, 9, 13
    for x in range(c - hw - 1, c + hw + 2):
        for z in range(z0, z1 + 2):
            for y in range(-2, hh + 2):
                edge = x in (c - hw - 1, c + hw + 1) or z == z1 + 1 or y in (hh, hh + 1) or y < 0
                if y == -1:
                    put(t, x, y, z, paving)
                else:
                    put(t, x, y, z, (course if y in (0, hh - 2) else m) if edge else AIR)
    for x in range(c - 3, c + 4):
        for y in range(0, 9):
            for z in (z0 - 1, z0):
                if t.get(x, y, z) != AIR and y < 9:
                    t.set(x, y, z, AIR)
    for i, z in enumerate(range(z0 + 3, z1 - 3, 6)):
        for s in (-1, 1):
            fill(t, c + s * 6, 0, z, c + s * 7, hh - 1, z + 1, st("cut_sandstone"))
            fill(t, c + s * 6, 8, z, c + s * 7, 8, z + 1, COPPER)
            t.set(c + s * 5, 7, z, st("lantern", hanging="false", waterlogged="false"))
            t.set(c + s * 5, 6, z, wall("sandstone"))
            if i < 3:
                fill(t, c + s * 8 - 1, -1, z + 3, c + s * 8 + 1, -1, z + 5, COPPER)
                t.add_mark("mobs", [c + s * 8, 0, z + 4, P + "legion_warden"])
    for z in range(0, z1):
        put(t, c, -1, z, st("cut_red_sandstone"))
    from landmarks import seal_door
    seal_door(t, c, 0, z1 + 1, "north", st("chiseled_sandstone"), st("cut_sandstone"), EYE, "sandstone")
    chest(t, c - 8, 0, z1, "north", HOLD)
    chest(t, c + 8, 0, z1, "north", HOLD)
    t.add_mark("stairs", [c - 5, c + 5, 0, -1, "sandstone"])
    return t


BUILDERS = {f.__name__: f for f in (unfinished_spire, dominion_front)}
MESA = [V + b for b in ("badlands", "eroded_badlands", "wooded_badlands")] + [P + b for b in ("painted_mesas", "shattered_plateau", "copper_steppe")]
PLACES = {
    "unfinished_spire": (MESA + [V + "desert", V + "savanna_plateau"], dict(base="median", max_relief=26, blend=12), 60, 28),
    "dominion_front": (MESA + [V + "savanna_plateau", V + "windswept_savanna"], dict(site="cliff", hang=2, min_y=64), 26, 10),
}
