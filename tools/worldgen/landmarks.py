"""Landmark templates (DESIGN-DOCUMENT §15b), written as data for LandmarkTemplate.java.

Our own builds, inspired by (never copied from) the owner's 2026-12-18 reference set:

  tiered_hollow   a round sunken garden: a pilastered shaft wall, six planted ring terraces, two stairways and a
                  still pool with a sealed gate stone at the bottom (idea: the terraced pit clip; ours is darker
                  tuff and deepslate, has two opposed stairways, lamp posts and the gate stone)
  rimewatch       a frozen crag in a tarn, ringed by a broken deepslate curtain wall, a spiral stair up the rock
                  and a timber lookout with a green copper roof on top (idea: the snowy tower-on-a-rock clip;
                  ours is dark stone, not pale, the hut sits on brackets, the causeway has a timber gap)
  broken_span     a curved two-tier arcade wall with a gatehouse, half fallen, its piers carried down into
                  whatever dip it crosses (idea: the alpine pass wall clip; ours is grey andesite and stone
                  brick with spruce hoardings and a ruined end)

Coordinates: x/z across the footprint, y = 0 is the first block above the ground (the ground is y = -1).
Every cell that is never set keeps the world's block (Template.keep_all), so the build sits in real terrain.

Run:  python tools/worldgen/landmarks.py [--preview OUT_DIR]
"""
import math
import random
import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))
import stationkit  # noqa: E402
from stationkit import Template, st, AIR, preview  # noqa: E402

OUT = Path("src/main/resources/data/projectzero/landmarks")
B = st

stationkit.COLORS.update({
    "tuff": (108, 109, 102), "tuff_bricks": (98, 102, 95), "polished_tuff": (96, 100, 94),
    "chiseled_tuff": (90, 94, 86), "chiseled_tuff_bricks": (88, 92, 86), "deepslate": (80, 80, 82),
    "cobbled_deepslate": (77, 77, 80), "cracked_deepslate_bricks": (64, 64, 65), "chiseled_deepslate": (54, 54, 55),
    "water": (52, 88, 170), "short_grass": (96, 150, 60), "fern": (80, 130, 55), "moss_carpet": (89, 109, 45),
    "oak_log": (109, 85, 50), "birch_log": (216, 215, 210), "spruce_leaves": (55, 85, 55), "birch_leaves": (110, 150, 70),
    "dark_oak_leaves": (60, 100, 40), "snow_block": (246, 250, 250), "snow": (246, 250, 250), "powder_snow": (246, 250, 250),
    "packed_ice": (140, 180, 230), "ice": (150, 190, 240), "calcite": (223, 224, 220), "cracked_stone_bricks": (118, 117, 118),
    "waxed_oxidized_cut_copper": (80, 150, 120), "waxed_weathered_cut_copper": (108, 150, 104),
    "campfire": (120, 80, 40), "ladder": (150, 115, 70), "soul_campfire": (90, 190, 200), "lightning_rod": (200, 110, 80), "soul_lantern": (90, 190, 200), "vine": (60, 110, 30), "glow_lichen": (110, 140, 110),
    "cornflower": (70, 100, 220), "lily_of_the_valley": (240, 240, 240), "oxeye_daisy": (230, 230, 200),
    "blue_orchid": (40, 160, 220), "allium": (180, 110, 220), "pearlescent_froglight": (245, 230, 235),
    "polished_blackstone_bricks": (48, 42, 50), "crying_obsidian": (40, 10, 70), "rooted_dirt": (144, 103, 76),
    "mud": (60, 57, 60), "sweet_berry_bush": (60, 100, 50), "large_fern": (80, 130, 55), "dead_bush": (120, 90, 50),
    "stone_brick_wall": (125, 125, 125), "andesite_wall": (136, 136, 136), "tuff_brick_wall": (98, 102, 95),
    "cobbled_deepslate_wall": (77, 77, 80), "deepslate_brick_wall": (70, 70, 70), "spruce_fence": (114, 84, 48),
    "dark_oak_fence": (66, 43, 20), "iron_bars": (110, 112, 115),
})


# ======================================================================== helpers
def stairs(mat, facing, half="bottom", shape="straight"):
    return st(mat + "_stairs", facing=facing, half=half, shape=shape, waterlogged="false")


def slab(mat, typ="bottom"):
    return st(mat + "_slab", type=typ, waterlogged="false")


def wall(mat):
    return st(mat + "_wall")


def leaves(kind):
    return st(kind + "_leaves", persistent="true", distance=1, waterlogged="false")


def log(kind, axis="y"):
    return st(kind + "_log", axis=axis)


def lantern(hanging=False, soul=False):
    return st("soul_lantern" if soul else "lantern", hanging=hanging, waterlogged="false")


def vine(face):
    """A vine hanging on the wall to its `face` side (north/south/east/west)."""
    return st("vine", **{face: "true"})


WATER = st("water", level=0)


def hash3(*a):
    h = 2166136261
    for v in a:
        h = ((h ^ (v & 0xffffffff)) * 16777619) & 0xffffffff
    return h


def noise2(x, z, seed, scale):
    """Smooth value noise in [-1, 1]."""
    gx, gz = x / scale, z / scale
    x0, z0 = math.floor(gx), math.floor(gz)
    fx, fz = gx - x0, gz - z0
    fx, fz = fx * fx * (3 - 2 * fx), fz * fz * (3 - 2 * fz)

    def v(i, j):
        return (hash3(i, j, seed) / 0xffffffff) * 2 - 1

    a = v(x0, z0) + (v(x0 + 1, z0) - v(x0, z0)) * fx
    b = v(x0, z0 + 1) + (v(x0 + 1, z0 + 1) - v(x0, z0 + 1)) * fx
    return a + (b - a) * fz


def pick(rnd, table):
    """table: [(weight, state), ...]"""
    tot = sum(w for w, _ in table)
    r = rnd.random() * tot
    for w, s in table:
        r -= w
        if r <= 0:
            return s
    return table[-1][1]


def face_toward(dx, dz):
    """Compass name of the dominant direction of (dx, dz)."""
    if abs(dx) >= abs(dz):
        return "east" if dx > 0 else "west"
    return "south" if dz > 0 else "north"


def small_tree(t, x, y, z, rnd, trunk="dark_oak", crown=("azalea", "flowering_azalea"), h=None, r=2.3):
    """A small planted-looking tree: a short trunk and a round crown of leaves (persistent)."""
    h = h or rnd.randint(3, 5)
    for k in range(h):
        t.set(x, y + k, z, log(trunk))
    cy = y + h
    ri = int(math.ceil(r))
    for dx in range(-ri, ri + 1):
        for dy in range(-1, ri + 1):
            for dz in range(-ri, ri + 1):
                d = math.sqrt(dx * dx + (dy * 1.25) ** 2 + dz * dz)
                if d > r or (d > r - 0.8 and rnd.random() < 0.35):
                    continue
                cur = t.get(x + dx, cy + dy, z + dz)
                if cur is not None and cur != AIR:
                    continue
                kind = crown[0] if (len(crown) == 1 or rnd.random() < 0.75) else crown[1]
                t.set(x + dx, cy + dy, z + dz, leaves(kind))
    t.set(x, cy - 1, z, log(trunk))


def shrub(t, x, y, z, rnd, kinds=("azalea", "flowering_azalea")):
    t.set(x, y, z, leaves(rnd.choice(kinds)))
    for dx, dz in ((1, 0), (-1, 0), (0, 1), (0, -1)):
        if rnd.random() < 0.45 and t.get(x + dx, y, z + dz) in (None, AIR):
            t.set(x + dx, y, z + dz, leaves(rnd.choice(kinds)))
    if rnd.random() < 0.4 and t.get(x, y + 1, z) in (None, AIR):
        t.set(x, y + 1, z, leaves(rnd.choice(kinds)))


# ======================================================================== 1. the tiered hollow
def tiered_hollow(seed=11):
    rnd = random.Random(seed)
    RIM = 53.5            # outer edge of the paved rim (about 107 across, owner 2026-12-19: up to the clip's scale)
    WALL_IN = 47.5        # inner face of the shaft wall
    TERR_W = 4.0
    TERRACES = 9
    TOP0 = -22            # top of the highest terrace (grass block y): a 21-high wall above it
    STEP = 2
    FLOOR = -40           # bottom floor top
    POOL = 7.5
    YMIN = -46
    n = int(RIM * 2) + 3
    c = n // 2
    t = Template("tiered_hollow", n, n, YMIN, 6)
    t.keep_all = True

    stone_mass = [(6, B("tuff")), (3, B("stone")), (1, B("deepslate"))]
    wall_face = [(10, B("tuff_bricks")), (2, B("mossy_stone_bricks")), (1, B("cracked_stone_bricks"))]
    ret_face = [(8, B("tuff_bricks")), (3, B("mossy_cobblestone")), (2, B("mossy_stone_bricks"))]

    AZ = 1.2              # the hollow is an oval, longer along x (the stair axis)

    def ell(dx, dz):
        return math.hypot(dx, dz * AZ)

    def terrace_of(r):
        if r > WALL_IN:
            return None
        k = int((WALL_IN - r) // TERR_W)
        return k if k < TERRACES else TERRACES      # TERRACES = the floor

    def top_at(r):
        k = terrace_of(r)
        if k is None:
            return -1
        return FLOOR if k >= TERRACES else TOP0 - STEP * k

    for x in range(n):
        for z in range(n):
            dx, dz = x - c, z - c
            r = ell(dx, dz)
            if r > RIM:
                continue
            ang = math.atan2(dz, dx)
            if r > WALL_IN + 3.0:                                    # rim ring: solid ground + paving
                for y in range(YMIN, -1):
                    t.set(x, y, z, pick(rnd, stone_mass) if y < -4 else B("dirt"))
                if r > RIM - 1.2:
                    t.set(x, -1, z, B("grass_block"))
                else:
                    t.set(x, -1, z, pick(rnd, [(5, B("polished_tuff")), (4, B("tuff_bricks")), (1, B("mossy_cobblestone"))]))
                continue
            if r > WALL_IN:                                          # the shaft wall
                for y in range(YMIN, 0):
                    t.set(x, y, z, pick(rnd, wall_face) if r < WALL_IN + 1.6 else pick(rnd, stone_mass))
                if r <= WALL_IN + 1.0:
                    # pilasters every 6 blocks of arc; between them a 1-deep slot with a dark back
                    # round-headed niches between pilasters, one per 7-high storey
                    arc = (ang * 30.0) % 6.0
                    slot = arc > 2.2
                    for y in range(TOP0 + 1, -1):
                        local = (y - TOP0) % 7
                        band = local == 0
                        head = local == 5 and 3.0 < arc < 5.3
                        if band:
                            t.set(x, y, z, B("chiseled_tuff_bricks") if not slot else B("polished_tuff"))
                        elif slot and (local <= 4 or head):
                            t.set(x, y, z, AIR)
                        else:
                            t.set(x, y, z, B("polished_tuff") if y % 2 else B("tuff_bricks"))
                t.set(x, -1, z, B("polished_tuff"))
                continue
            k = terrace_of(r)
            top = top_at(r)
            for y in range(YMIN, top + 1):
                t.set(x, y, z, pick(rnd, stone_mass) if y < top - 2 else B("dirt"))
            for y in range(top + 1, 0):
                t.set(x, y, z, AIR)
            if k >= TERRACES:                                        # the floor and its pool
                if r <= POOL:
                    for y in range(FLOOR - 2, FLOOR + 1):
                        t.set(x, y, z, WATER)
                    t.set(x, FLOOR - 3, z, B("gravel") if rnd.random() < 0.6 else B("mud"))
                elif r <= POOL + 1.0:
                    t.set(x, FLOOR, z, B("polished_tuff"))
                    t.set(x, FLOOR + 1, z, slab("tuff_brick") if rnd.random() < 0.85 else AIR)
                else:
                    t.set(x, FLOOR, z, B("moss_block") if noise2(x, z, seed, 3) > 0.1 else B("grass_block"))
                continue
            inner = WALL_IN - TERR_W * (k + 1)                       # inner edge radius of this terrace
            if r < inner + 1.0:                                      # retaining wall face + low wall cap
                for y in range(top - 3, top + 1):
                    t.set(x, y, z, pick(rnd, ret_face))
                t.set(x, top + 1, z, lantern() if int((ang + math.pi) * inner) % 24 == 0 else wall("tuff_brick"))
            elif r < inner + 2.0:
                t.set(x, top, z, B("dirt_path") if rnd.random() < 0.75 else B("gravel"))
            else:
                t.set(x, top, z, B("grass_block"))

    # sealed gate stone on an islet in the pool
    for dx in range(-1, 2):
        for dz in range(-1, 2):
            for y in range(FLOOR - 3, FLOOR + 1):
                t.set(c + dx, y, c + dz, B("polished_blackstone_bricks"))
    for y in range(FLOOR + 1, FLOOR + 7):
        t.set(c, y, c, B("chiseled_deepslate") if y != FLOOR + 4 else B("pearlescent_froglight"))
    t.set(c, FLOOR + 7, c, slab("polished_blackstone"))
    for fx, fz, f in ((1, 0, "east"), (-1, 0, "west"), (0, 1, "south"), (0, -1, "north")):
        t.set(c + fx, FLOOR + 1, c + fz, stairs("polished_blackstone_brick", OPP_FACE[f]))
    t.set(c + 1, FLOOR + 1, c + 1, B("crying_obsidian"))
    t.set(c - 1, FLOOR + 1, c - 1, B("crying_obsidian"))
    t.add_mark("chests", [c - 1, FLOOR + 1, c + 1, "minecraft:chests/jungle_temple"])
    t.set(c - 1, FLOOR + 1, c + 1, st("chest", facing="south", type="single", waterlogged="false"))
    # stepping stones over the pool on the stair axis
    for s in range(2, int(POOL) + 1):
        for sign in (1, -1):
            if s % 2 == 0:          # stepping stones stand on the pool bed
                for y in range(FLOOR - 2, FLOOR + 1):
                    t.set(c + sign * s, y, c, B("polished_tuff"))

    # two opposed stairways (east and west), 3 wide, cut through the terraces, one step per block
    for sign, facing in ((1, "east"), (-1, "west")):
        for i in range(0, -FLOOR - 1):
            rr = int(RIM) - i
            y = -1 - i
            x = c + sign * rr
            for dz in range(-2, 3):
                z = c + dz
                for yy in range(YMIN, y):
                    t.set(x, yy, z, B("tuff_bricks") if abs(dz) == 2 else pick(rnd, stone_mass))
                if abs(dz) <= 1:
                    t.set(x, y, z, stairs("tuff_brick", facing))
                else:
                    t.set(x, y, z, B("tuff_bricks"))
                for yy in range(y + 1, 4):
                    t.set(x, yy, z, AIR)
                if abs(dz) == 2:
                    ground = top_at(ell(sign * rr, dz + (1 if dz > 0 else -1)))
                    if ground < y + 1:                   # raised above the terrace: a rail
                        t.set(x, y + 1, z, lantern() if i % 6 == 3 else wall("tuff_brick"))
            # landing on the floor
        # a level walk on from the last step to the pool rim, cut through the lowest terraces
        floor_r = WALL_IN - TERRACES * TERR_W
        i = -FLOOR - 1
        while int(RIM) - i > POOL + 1:
            rr = int(RIM) - i
            x = c + sign * rr
            for dz in range(-2, 3):
                if abs(dz) <= 1:
                    t.set(x, FLOOR, c + dz, B("polished_tuff"))
                    for yy in range(FLOOR + 1, FLOOR + 5):
                        if yy <= top_at(ell(sign * rr, dz)) + 1:
                            t.set(x, yy, c + dz, AIR)
                elif rr > floor_r:
                    for yy in range(FLOOR, top_at(ell(sign * rr, dz)) + 1):
                        t.set(x, yy, c + dz, B("tuff_bricks"))
            i += 1

    # rim parapet with lamp posts, open at the stair heads
    for x in range(n):
        for z in range(n):
            dx, dz = x - c, z - c
            r = ell(dx, dz)
            if WALL_IN + 1.6 < r <= WALL_IN + 2.6 and abs(dz) > 2:
                ang = math.atan2(dz, dx)
                post = int((ang + math.pi) * r) % 12 == 0
                if post:
                    t.set(x, 0, z, B("chiseled_tuff"))
                    t.set(x, 1, z, wall("tuff_brick"))
                    t.set(x, 2, z, lantern())
                else:
                    t.set(x, 0, z, wall("tuff_brick"))

    # our own touch: a spring falls from the north rim into a stepped stone flume down to the pool
    fall_z = None
    for z in range(0, c):
        r = ell(0, z - c)
        if WALL_IN < r <= WALL_IN + 1.0:
            fall_z = z
    if fall_z is not None:
        for y in range(TOP0 + 1, -1):
            t.set(c, y, fall_z, WATER)
            t.set(c, y, fall_z - 1, WATER if y >= -3 else B("tuff_bricks"))
            for sx in (-1, 1):
                t.set(c + sx, y, fall_z, B("chiseled_tuff_bricks") if (y - TOP0) % 3 == 0 else B("polished_tuff"))
        for zz in (fall_z, fall_z - 1, fall_z - 2):
            t.set(c, -1, zz, WATER)
            t.set(c, 0, zz, AIR)
        for sx in (-1, 1):
            for zz in (fall_z - 1, fall_z - 2):
                t.set(c + sx, -1, zz, B("polished_tuff"))
                t.set(c + sx, 0, zz, wall("tuff_brick"))
        t.set(c, 0, fall_z - 3, wall("tuff_brick"))
        t.set(c, -1, fall_z - 3, B("polished_tuff"))
        prev_top = TOP0
        for z in range(fall_z + 1, c + 1):
            r = ell(0, z - c)
            if r <= POOL:
                break
            top = top_at(r)
            hi = max(top, prev_top)
            t.set(c, top - 1, z, B("polished_tuff"))
            for y in range(top, hi + 1):
                t.set(c, y, z, WATER)
                for sx in (-1, 1):
                    t.set(c + sx, y, z, B("polished_tuff"))
            for sx in (-1, 0, 1):
                for y in range(hi + 1, hi + 4):
                    t.set(c + sx, y, z, AIR)
            prev_top = top

    # vegetation on the terraces and floor
    for x in range(n):
        for z in range(n):
            dx, dz = x - c, z - c
            r = ell(dx, dz)
            k = terrace_of(r)
            if k is None or abs(dz) <= 2 or (abs(dx) <= 2 and dz < 0):
                continue
            top = top_at(r)
            if t.get(x, top, z) not in (B("grass_block"), B("moss_block")):
                continue
            if t.get(x, top + 1, z) not in (None, AIR):
                continue
            roll = rnd.random()
            if roll < 0.045 and r > POOL + 3:
                small_tree(t, x, top + 1, z, rnd, trunk=rnd.choice(["dark_oak", "dark_oak", "birch"]),
                           crown=("azalea", "flowering_azalea") if rnd.random() < 0.6 else ("oak", "azalea"))
            elif roll < 0.13:
                shrub(t, x, top + 1, z, rnd)
            elif roll < 0.42:
                t.set(x, top + 1, z, rnd.choice([B("short_grass"), B("short_grass"), B("fern"), B("moss_carpet")]))
            elif roll < 0.50:
                t.set(x, top + 1, z, rnd.choice([B("cornflower"), B("lily_of_the_valley"), B("oxeye_daisy"),
                                                 B("blue_orchid")]))

    # vines and glow lichen hanging in the wall slots
    for x in range(n):
        for z in range(n):
            dx, dz = x - c, z - c
            r = ell(dx, dz)
            if not (WALL_IN < r <= WALL_IN + 1.0) or rnd.random() > 0.18:
                continue
            face = face_toward(dx, dz)
            length = rnd.randint(3, 12)
            y = -2
            for k in range(length):
                if t.get(x, y - k, z) != AIR:
                    break
                t.set(x, y - k, z, vine(face) if rnd.random() < 0.8 else st("glow_lichen", **{face: "true"},
                                                                                  waterlogged="false"))
    t.mark("piers", False)
    return t


OPP_FACE = {"north": "south", "south": "north", "east": "west", "west": "east"}


# ======================================================================== 2. rimewatch
def rimewatch(seed=23):
    rnd = random.Random(seed)
    n = 47
    c = n // 2
    YMIN, YMAX = -6, 46
    t = Template("rimewatch", n, n, YMIN, YMAX)
    t.keep_all = True
    CRAG_TOP = 26           # y of the cabin floor
    WALL_R0, WALL_R1 = 9.0, 10.6
    TARN_R = 18.0
    SHORE_R = 21.0
    rock = [(6, B("stone")), (3, B("andesite")), (2, B("cobbled_deepslate")), (1, B("tuff"))]
    dark = [(7, B("deepslate_bricks")), (3, B("cracked_deepslate_bricks")), (2, B("cobbled_deepslate"))]

    def crag_r(y, ang):
        tt = max(0.0, y) / CRAG_TOP
        base = 7.2 - 2.8 * tt
        wob = 0.9 * math.sin(ang * 3 + y * 0.31) + 0.6 * math.sin(ang * 7 + 1.7 + y * 0.12) + \
            0.7 * noise2(ang * 8, y, seed, 2.5)
        return max(2.5, base + wob)

    # ground, tarn and shore
    for x in range(n):
        for z in range(n):
            dx, dz = x - c, z - c
            r = math.hypot(dx, dz)
            if r > SHORE_R:
                continue
            ang = math.atan2(dz, dx)
            shore = SHORE_R - 1.5 + 1.2 * noise2(x, z, seed, 4)
            tarn_out = TARN_R + 1.5 * noise2(x, z, seed + 1, 5)
            for y in range(YMIN, -3):
                t.set(x, y, z, pick(rnd, rock))
            if r > tarn_out:                                       # shore
                for y in range(-3, -1):
                    t.set(x, y, z, B("dirt") if rnd.random() < 0.5 else B("gravel"))
                t.set(x, -1, z, pick(rnd, [(5, B("snow_block")), (2, B("gravel")), (2, B("stone")), (1, B("andesite"))]))
                if r > shore and rnd.random() < 0.5:
                    t.c.pop((x, -1, z), None)                        # ragged edge into the wild ground
            elif r > WALL_R1:                                      # the tarn
                t.set(x, -4, z, B("gravel") if rnd.random() < 0.7 else B("mud"))
                for y in range(-3, 0):
                    t.set(x, y, z, WATER)
            else:                                                  # inside the wall: courtyard and rock
                for y in range(-3, 0):
                    t.set(x, y, z, pick(rnd, rock))

    # the crag
    for y in range(-1, CRAG_TOP):
        for x in range(n):
            for z in range(n):
                dx, dz = x - c, z - c
                r = math.hypot(dx, dz)
                ang = math.atan2(dz, dx)
                if r <= crag_r(y, ang):
                    s = pick(rnd, rock)
                    if y > 3 and (y // 4) % 3 == 0 and rnd.random() < 0.5:
                        s = B("tuff")
                    t.set(x, y, z, s)
    # flatten the crag top for the lookout and snow on the ledges
    for x in range(n):
        for z in range(n):
            dx, dz = x - c, z - c
            if abs(dx) <= 4 and abs(dz) <= 4:
                for y in range(CRAG_TOP - 3, CRAG_TOP):
                    t.set(x, y, z, pick(rnd, rock))
            for y in range(CRAG_TOP, 0, -1):
                s = t.get(x, y - 1, z)
                if s is not None and s != AIR and s[0] not in ("water",) and t.get(x, y, z) in (None, AIR):
                    if y > 2 and rnd.random() < 0.55:
                        t.set(x, y - 1, z, B("snow_block"))
                    break

    # curtain wall ring with crenels, ruined on the north-east, gate on the south
    for x in range(n):
        for z in range(n):
            dx, dz = x - c, z - c
            r = math.hypot(dx, dz)
            if not (WALL_R0 <= r <= WALL_R1):
                continue
            ang = math.degrees(math.atan2(dz, dx)) % 360
            gate = abs(dx) <= 1 and dz > 0
            ruin = 290 < ang < 345
            height = 8
            if ruin:
                height = int(2 + 3 * (1 + noise2(x, z, seed + 5, 2.5)))
            for y in range(-3, height + 1):
                t.set(x, y, z, pick(rnd, dark))
            if gate:
                for y in range(0, 5):
                    t.set(x, y, z, AIR)
                t.set(x, 5, z, B("polished_deepslate"))
                continue
            if not ruin:
                t.set(x, height, z, slab("deepslate_tile", "double") if r < WALL_R1 - 0.6 else B("polished_deepslate"))
                if r > WALL_R1 - 0.8 and int(ang * 0.6) % 2 == 0:
                    t.set(x, height + 1, z, B("deepslate_bricks"))
            elif rnd.random() < 0.4:
                t.set(x, height + 1, z, B("cobbled_deepslate"))
    # rubble from the ruined stretch, in the water
    for _ in range(40):
        ang = math.radians(rnd.uniform(290, 345))
        r = rnd.uniform(WALL_R1 + 0.5, WALL_R1 + 4)
        x, z = int(round(c + r * math.cos(ang))), int(round(c + r * math.sin(ang)))
        top = rnd.choice([-3, -2, -2, -1])
        for y in range(-4, top + 1):          # rubble heaps rest on the tarn bed
            t.set(x, y, z, pick(rnd, dark))
    # two round bastions
    for bang in (200, 20):
        bx = c + int(round(WALL_R1 * math.cos(math.radians(bang))))
        bz = c + int(round(WALL_R1 * math.sin(math.radians(bang))))
        for x in range(bx - 4, bx + 5):
            for z in range(bz - 4, bz + 5):
                rr = math.hypot(x - bx, z - bz)
                if rr > 3.6:
                    continue
                for y in range(-3, 12):
                    t.set(x, y, z, pick(rnd, dark) if rr > 2.4 or y < 0 else AIR)
                t.set(x, 0 if rr <= 2.4 else -1, z, B("cobbled_deepslate"))
                if rr > 2.4 and (x + z) % 2 == 0:
                    t.set(x, 12, z, B("deepslate_bricks"))
                if rr <= 2.4:
                    t.set(x, 11, z, slab("deepslate_tile", "top"))
        t.set(bx, 10, bz, st("chain", axis="y", waterlogged="false"))
        t.set(bx, 9, bz, lantern(hanging=True, soul=True))

    # causeway from the gate across the tarn, with a timber gap mended with planks
    for z in range(c + int(WALL_R1), c + int(SHORE_R) + 1):
        gap = c + 13 <= z <= c + 15
        for dx in range(-2, 3):
            x = c + dx
            if gap:
                if abs(dx) <= 1:
                    t.set(x, -1, z, slab("spruce", "top"))
                else:
                    t.set(x, -1, z, log("spruce", "z"))
                    t.set(x, 0, z, st("spruce_fence"))
                continue
            for y in range(-4, -1):
                t.set(x, y, z, pick(rnd, dark))
            t.set(x, -1, z, B("deepslate_tiles") if abs(dx) <= 1 else B("deepslate_bricks"))
            if abs(dx) == 2 and rnd.random() < 0.8:
                t.set(x, 0, z, wall("deepslate_brick"))
            elif abs(dx) <= 1:
                t.set(x, 0, z, AIR)

    # spiral stair up the crag: carved shelf, stairs facing the way up, a rail on the open side
    ang0 = math.radians(90)            # starts above the gate side
    a = ang0
    for y in range(0, CRAG_TOP):
        rc = crag_r(y, a) + 0.2
        step = 1.35 / max(3.0, rc - 1)
        nxt = a + step
        mid = a + step / 2
        tdx, tdz = -math.sin(mid), math.cos(mid)
        facing = face_toward(tdx, tdz)
        aa = a
        while aa < nxt:
            for rr in (rc - 2.2, rc - 1.4, rc - 0.6, rc + 0.2):
                x = int(round(c + rr * math.cos(aa)))
                z = int(round(c + rr * math.sin(aa)))
                outer = rr > rc - 0.1
                if outer:
                    if t.get(x, y, z) in (None, AIR):
                        for yy in range(max(-1, y - 3), y):
                            t.set(x, yy, z, pick(rnd, rock))
                        t.set(x, y, z, wall("cobbled_deepslate"))
                    continue
                for yy in range(max(-1, y - 2), y):
                    if t.get(x, yy, z) in (None, AIR):
                        t.set(x, yy, z, pick(rnd, rock))
                t.set(x, y, z, stairs("deepslate_brick", facing))
                for yy in range(y + 1, y + 4):
                    t.set(x, yy, z, AIR)
            aa += 0.04
        a = nxt
    stair_end = a

    # beacon tower: a round deepslate watchtower with a timber gallery and a copper cone, a soul fire on top
    F = CRAG_TOP
    TR = 3.6
    for x in range(c - 6, c + 7):
        for z in range(c - 6, c + 7):
            rr = math.hypot(x - c, z - c)
            if rr <= 4.8:                                   # a paved apron on the crag top
                t.set(x, F - 1, z, B("polished_deepslate") if rr > TR else B("deepslate_tiles"))
                for y in range(F, F + 20):
                    t.set(x, y, z, AIR)
            if rr > TR + 0.01:
                continue
            ring = rr > TR - 1.0
            for y in range(F, F + 12):
                if ring:
                    band = y in (F + 4, F + 8)
                    slit = y in (F + 2, F + 6) and int((math.atan2(z - c, x - c) + math.pi) * 4 / math.pi) % 2 == 0 \
                        and (abs(x - c) < 1 or abs(z - c) < 1)
                    t.set(x, y, z, B("iron_bars") if slit else (B("polished_deepslate") if band else pick(rnd, dark)))
                elif y in (F, F + 5, F + 11):
                    t.set(x, y, z, B("spruce_planks"))
    # ladder up the inside, holes in the floors above it
    lx, lz = c, c - 2
    for y in range(F + 1, F + 12):
        t.set(lx, y, lz, st("ladder", facing="south", waterlogged="false"))
    # timber gallery around the top on brackets, with a rail
    G = F + 11
    for x in range(c - 6, c + 7):
        for z in range(c - 6, c + 7):
            rr = math.hypot(x - c, z - c)
            if TR < rr <= TR + 1.7:
                t.set(x, G, z, slab("spruce", "top"))
                t.set(x, G - 1, z, stairs("dark_oak", face_toward(c - x, c - z), half="top") if rr <= TR + 0.9 else AIR)
                if rr > TR + 0.9:
                    t.set(x, G + 1, z, st("spruce_fence"))
    for (x, z) in ((c + 5, c), (c - 5, c), (c, c + 5), (c, c - 5)):  # corner posts holding the roof
        for y in range(G + 1, G + 4):
            t.set(x, y, z, log("dark_oak"))
    # copper cone roof (rings shrinking upward) with a lightning rod
    for k, rad in enumerate((5.6, 4.6, 3.6, 2.6, 1.6, 0.6)):
        y = G + 4 + k
        for x in range(c - 6, c + 7):
            for z in range(c - 6, c + 7):
                rr = math.hypot(x - c, z - c)
                if rr <= rad:
                    t.set(x, y, z, B("waxed_oxidized_cut_copper"))
    t.set(c, G + 10, c, st("lightning_rod", facing="up", powered="false", waterlogged="false"))
    # the signal fire on the gallery floor, open to all sides between the posts
    t.set(c, G + 1, c, st("soul_campfire", lit="true", facing="north", signal_fire="false", waterlogged="false"))
    for x in range(c - 1, c + 2):
        for z in range(c - 1, c + 2):
            if (x, z) != (c, c):
                t.set(x, G + 1, z, slab("polished_deepslate"))
    # door toward where the stair arrives
    ex = int(round(c + 5 * math.cos(stair_end)))
    ez = int(round(c + 5 * math.sin(stair_end)))
    dface = face_toward(ex - c, ez - c)
    ddx, ddz = stationkit.DIRS[dface]
    dxp, dzp = c + ddx * 3, c + ddz * 3
    t.set(dxp, F + 1, dzp, st("dark_oak_door", facing=dface, half="lower", hinge="left", open="false", powered="false"))
    t.set(dxp, F + 2, dzp, st("dark_oak_door", facing=dface, half="upper", hinge="left", open="false", powered="false"))
    t.set(dxp, F + 3, dzp, B("polished_deepslate"))
    # inside the ground floor: lantern, chest, barrel
    t.set(c, F + 4, c, lantern(hanging=True, soul=True))
    t.set(c + 1, F + 1, c + 1, st("chest", facing="west", type="single", waterlogged="false"))
    t.add_mark("chests", [c + 1, F + 1, c + 1, "minecraft:chests/simple_dungeon"])
    t.set(c - 1, F + 1, c + 1, st("barrel", facing="up", open="false"))
    return t


# ======================================================================== 3. the broken span
def broken_span(seed=37):
    rnd = random.Random(seed)
    RC = 70.0                 # radius of the arc the wall follows
    HALF = math.radians(37)   # half the swept angle
    THICK = 2.6               # half thickness of the wall
    W = int(2 * RC * math.sin(HALF)) + 14
    sag = RC * (1 - math.cos(HALF))
    D = int(sag + 2 * THICK + 14)
    cx = W // 2
    cz0 = 6                   # z where the middle of the wall's centre line sits
    t = Template("broken_span", W, D, 0, 30)
    t.keep_all = True
    ctr = (cx, cz0 + RC)      # circle centre (the wall bows toward -z)
    body = [(8, B("stone_bricks")), (3, B("andesite")), (2, B("cracked_stone_bricks")), (2, B("mossy_stone_bricks"))]
    trim = B("polished_andesite")

    def wall_coords(x, z):
        """Arc length s along the wall (0 at the middle) and radial offset q (0 on the centre line)."""
        dx, dz = x + 0.5 - ctr[0], z + 0.5 - ctr[1]
        r = math.hypot(dx, dz)
        ang = math.atan2(dx, -dz)          # 0 straight toward -z
        return ang * RC, r - RC, ang

    SEG = 10.0                # lower arcade bay length
    GATE = 6.0                # gatehouse half-length
    collapse_from = 22.0      # +s side falls from here on
    end_s = RC * HALF

    def lower_arch_top(u):
        """Soffit height of a lower arch at bay-local u (0..SEG), or None in a pier."""
        if u < 2.0 or u > SEG - 1.0:
            return None
        m = (u - 1.5) / (SEG - 3.0) * 2 - 1      # -1..1 across the opening
        return 7 + int(round(3.2 * math.sqrt(max(0.0, 1 - m * m))))

    def upper_arch_top(u):
        uu = u % (SEG / 2)
        if uu < 1.4 or uu > SEG / 2 - 0.6:
            return None
        m = (uu - 1.0) / (SEG / 2 - 1.6) * 2 - 1
        return 15 + int(round(1.6 * math.sqrt(max(0.0, 1 - m * m))))

    for x in range(W):
        for z in range(D):
            s, q, ang = wall_coords(x, z)
            if abs(ang) > HALF or abs(q) > THICK + 0.01:
                continue
            gate = abs(s) <= GATE
            if gate:
                continue
            u = (abs(s) - GATE) % SEG
            limit = 21
            if s > collapse_from:
                limit = int(max(-1, 21 - (s - collapse_from) * 1.6 + 4 * noise2(x, z, seed, 3)))
            if s < -end_s + 4:
                limit = min(limit, int(8 + 6 * noise2(x, z, seed + 2, 2)))
            lo = lower_arch_top(u)
            hi = upper_arch_top(u)
            for y in range(0, limit + 1):
                in_lower = lo is not None and y <= lo and abs(q) < THICK - 0.0
                in_upper = hi is not None and 13 <= y <= hi
                if y <= 12 and in_lower:
                    t.set(x, y, z, AIR)
                elif in_upper:
                    t.set(x, y, z, AIR)
                elif y in (12, 18) and abs(q) > THICK - 0.8:
                    t.set(x, y, z, trim)                         # string courses
                else:
                    t.set(x, y, z, pick(rnd, body))
            if limit >= 21:
                # walkway with a crenellated outer parapet (outer = toward -z)
                t.set(x, 21, z, slab("stone_brick", "double") if q > -THICK + 0.8 else trim)
                if q < -THICK + 0.9:
                    if int(abs(s)) % 2 == 0:
                        t.set(x, 22, z, B("stone_bricks"))
                        t.set(x, 23, z, slab("stone_brick"))
                    else:
                        t.set(x, 22, z, wall("stone_brick"))
                if q > THICK - 0.9:
                    t.set(x, 22, z, wall("andesite"))
            # moss and vines on the faces
            if limit > 4 and rnd.random() < 0.05 and abs(q) > THICK - 0.8:
                face = "north" if q < 0 else "south"
                for k in range(rnd.randint(2, 8)):
                    yy = limit - 1 - k
                    zz = z - 1 if q < 0 else z + 1
                    if t.get(x, yy, zz) is None:
                        t.set(x, yy, zz, vine(OPP_FACE[face]))

    # rubble mounds where the span fell (they sit on the base line: fine on the downhill side too)
    for _ in range(70):
        s = rnd.uniform(collapse_from + 2, end_s)
        a = s / RC
        q = rnd.uniform(-THICK - 4, THICK + 4)
        r = RC + q
        x = int(round(ctr[0] + r * math.sin(a)))
        z = int(round(ctr[1] - r * math.cos(a)))
        if 0 <= x < W and 0 <= z < D and t.get(x, 0, z) is None:
            t.set(x, 0, z, pick(rnd, body + [(3, B("cobblestone")), (2, B("gravel"))]))
            if rnd.random() < 0.3:
                t.set(x, 1, z, slab("stone_brick") if rnd.random() < 0.5 else B("mossy_cobblestone"))

    # gatehouse: a square tower around s in [-GATE, GATE], passage through it, spruce hoarding on top
    gx0, gx1 = cx - int(GATE), cx + int(GATE)
    gz0, gz1 = cz0 - 4, cz0 + 4
    for x in range(gx0, gx1 + 1):
        for z in range(gz0, gz1 + 1):
            edge = x in (gx0, gx1) or z in (gz0, gz1)
            corner = x in (gx0, gx1) and z in (gz0, gz1)
            for y in range(0, 27):
                passage = abs(x - cx) <= 1 and y <= 4
                if passage:
                    t.set(x, y, z, AIR)
                    continue
                if edge or y in (0, 9, 18, 26):
                    s = trim if (corner or y in (9, 18)) else pick(rnd, body)
                    if edge and not corner and y in (6, 7, 14, 15, 22) and (x - cx) % 4 == 0 and z in (gz0, gz1):
                        s = B("iron_bars")
                    t.set(x, y, z, s)
                else:
                    t.set(x, y, z, AIR)
            # floors' ladders along the inner west wall
            if x == gx0 + 1 and z == cz0 and True:
                for y in range(1, 26):
                    if y not in (9, 18):
                        t.set(x, y, z, st("ladder", facing="east", waterlogged="false"))
                    else:
                        t.set(x, y, z, AIR)
    for x in range(gx0, gx1 + 1):                                   # portcullis half raised + arch ring
        for z in (gz0, gz1):
            if abs(x - cx) <= 1:
                t.set(x, 5, z, trim)
                t.set(x, 4, z, B("iron_bars"))
    for x in range(gx0 - 1, gx1 + 2):                               # spruce hoarding on brackets
        for z in range(gz0 - 1, gz1 + 2):
            edge = x in (gx0 - 1, gx1 + 1) or z in (gz0 - 1, gz1 + 1)
            if not edge:
                continue
            t.set(x, 26, z, slab("spruce", "top"))
            t.set(x, 25, z, stairs("spruce", face_toward(cx - x, cz0 - z), half="top"))
            t.set(x, 27, z, st("spruce_fence"))
            if x in (gx0 - 1, gx1 + 1) and z in (gz0 - 1, gz1 + 1):
                for y in range(27, 30):
                    t.set(x, y, z, log("spruce"))
    for x in range(gx0 - 1, gx1 + 2):                               # a low pyramid roof of spruce
        for z in range(gz0 - 1, gz1 + 2):
            k = min(x - (gx0 - 1), (gx1 + 1) - x, z - (gz0 - 1), (gz1 + 1) - z)
            if k >= 1:
                y = 28 + (k - 1) // 2
                if y <= 30:
                    t.set(x, y, z, B("spruce_planks") if k % 2 == 0 else slab("spruce"))
    t.set(cx, 10, cz0, st("chest", facing="south", type="single", waterlogged="false"))
    t.add_mark("chests", [cx, 10, cz0, "minecraft:chests/simple_dungeon"])
    t.set(cx + 2, 10, cz0, lantern(hanging=False))
    # drop loose blocks the collapse left hanging in the air
    for (x, y, z), s in list(t.c.items()):
        if y <= 0 or s == AIR:
            continue
        nb = [t.get(x + a, y + b, z + c) for a, b, c in ((1, 0, 0), (-1, 0, 0), (0, 0, 1), (0, 0, -1), (0, 1, 0), (0, -1, 0))]
        if all(v is None or v == AIR for v in nb):
            del t.c[(x, y, z)]
    return t


# ======================================================================== main
BUILDERS = {"tiered_hollow": tiered_hollow, "rimewatch": rimewatch, "broken_span": broken_span}
TITLES = {
    "tiered_hollow": "The Tiered Hollow: a sunken garden with a sealed gate stone",
    "rimewatch": "Rimewatch: a lookout on a frozen crag",
    "broken_span": "The Broken Span: a fallen arcade wall and gatehouse",
}


def with_ground(t, grass="grass_block"):
    """A copy for previews only: fills the unset world around the build with a flat ground plate."""
    g = Template(t.id, t.w, t.d, min(t.ymin, -3), t.ymax)
    g.c = dict(t.c)
    for x in range(t.w):
        for z in range(t.d):
            for y in range(g.ymin, 0):
                if (x, y, z) not in g.c:
                    g.c[(x, y, z)] = B(grass) if y == -1 else B("dirt")
    return g


def main():
    OUT.mkdir(parents=True, exist_ok=True)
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
            g = with_ground(t, "snow_block" if tid == "rimewatch" else "grass_block")
            preview(g, prev / f"{tid}.png", title=TITLES[tid], scale=5, crop_below=g.ymin)


if __name__ == "__main__":
    main()
