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

  fernfall_gorge  a sunken ravine with a rope-railed plank bridge, a cave mouth and a waterfall beside it, in three
                  growths (jungle, broadleaf, conifer) so it suits the biome (idea: the owner's 2026-12-22 jungle clip;
                  ours has a bend, a boulder scramble you can walk down, a lit cave with a cache, and big rooted trees)

  sunken_chapel, leaning_needle, cold_barrow
                  the hidden ruins (DESIGN-DOCUMENT §9): small ruins of our own with a stair down to a sealed door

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
    "water": (52, 88, 170), "smooth_basalt": (72, 72, 78), "short_grass": (96, 150, 60), "fern": (80, 130, 55), "moss_carpet": (89, 109, 45),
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
    # Owner 2026-12-22: "still pretty small compared to the inspiration". The clip's pit dwarfs its trees: walls about
    # as tall as eight or nine trees, a dozen-plus terrace rings. So: about 200 across, 74 deep, a 31-high wall.
    # (Vanilla only places a structure's pieces within 8 chunks of its start chunk, so RIM + blend must stay <= ~118.)
    RIM = 100.5           # outer edge of the paved rim
    WALL_IN = 92.5        # inner face of the shaft wall
    TERR_W = 5.0
    TERRACES = 14
    TOP0 = -32            # top of the highest terrace (grass block y): a 31-high wall above it
    STEP = 3
    FLOOR = -74           # bottom floor top
    POOL = 12.5
    YMIN = -80
    n = int(RIM * 2) + 3
    c = n // 2
    t = Template("tiered_hollow", n, n, YMIN, 6)
    t.keep_all = True

    stone_mass = [(6, B("tuff")), (3, B("stone")), (1, B("deepslate"))]
    hidden = B("tuff")    # mass nobody sees: one block, so the template stays small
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
                    t.set(x, y, z, hidden if y < -4 else B("dirt"))
                if r > RIM - 1.2:
                    t.set(x, -1, z, B("grass_block"))
                else:
                    t.set(x, -1, z, pick(rnd, [(5, B("polished_tuff")), (4, B("tuff_bricks")), (1, B("mossy_cobblestone"))]))
                continue
            if r > WALL_IN:                                          # the shaft wall
                for y in range(YMIN, 0):
                    t.set(x, y, z, pick(rnd, wall_face) if r < WALL_IN + 1.6 else hidden)
                if r <= WALL_IN + 1.0:
                    # pilasters every 6 blocks of arc; between them a 1-deep slot with a dark back
                    # round-headed niches between pilasters, one per 7-high storey
                    arc = (ang * WALL_IN) % 7.0
                    slot = arc > 2.4
                    for y in range(TOP0 + 1, -1):
                        local = (y - TOP0) % 7
                        band = local == 0
                        head = local == 5 and 3.4 < arc < 6.0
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
                t.set(x, y, z, (pick(rnd, stone_mass) if y >= top - STEP - 3 else hidden) if y < top - 2 else B("dirt"))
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
    overgrow(t, seed)
    return t


# ======================================================================== 4. the fernfall gorge
# What grows on it, per biome family. The rock and the bridge stay the same.
GROWTHS = {
    "jungle": dict(trunk="jungle", crown=("jungle", "jungle", "azalea"), shrub=("azalea", "jungle"), top="grass_block",
                   deck=(0, 0, 3, 2), stake="jungle"),
    "broadleaf": dict(trunk="dark_oak", crown=("oak", "oak", "azalea"), shrub=("azalea", "oak"), top="grass_block",
                      deck=(0, 1, 0, 2), stake="oak"),
    "conifer": dict(trunk="spruce", crown=("spruce", "spruce", "spruce"), shrub=("spruce", "spruce"), top="podzol",
                    deck=(0, 0, 2, 1), stake="spruce"),
}


def noise3(x, y, z, seed, scale):
    """Smooth value noise in [0, 1]."""
    g = (x / scale, y / scale, z / scale)
    b = [math.floor(v) for v in g]
    f = [(v - w) ** 2 * (3 - 2 * (v - w)) for v, w in zip(g, b)]
    out = 0.0
    for i in range(8):
        o = (i & 1, i >> 1 & 1, i >> 2 & 1)
        w = 1.0
        for k in range(3):
            w *= f[k] if o[k] else 1 - f[k]
        out += w * hash3(b[0] + o[0], b[1] + o[1], b[2] + o[2], seed) / 0xffffffff
    return out


class Spread:
    """Accepts a spot only if nothing accepted before is within its gap: plants stand apart and never in lumps."""

    def __init__(self):
        self.taken = []

    def ok(self, x, y, z, gap):
        if any((x - a) ** 2 + (z - c) ** 2 + (y - b) ** 2 < gap * gap for a, b, c in self.taken):
            return False
        self.taken.append((x, y, z))
        return True


def leaf_blob(t, x, y, z, r, flat, kinds, rnd):
    """A ragged clump of leaves; only fills open air."""
    n = int(math.ceil(r)) + 1
    for dx in range(-n, n + 1):
        for dy in range(-n, n + 1):
            for dz in range(-n, n + 1):
                d = math.sqrt(dx * dx + (dy * flat) ** 2 + dz * dz)
                if d > r + (noise3(x + dx, y + dy, z + dz, 5, 1.7) - 0.5) * 1.8:
                    continue
                if t.get(x + dx, y + dy, z + dz) in (None, AIR):
                    t.set(x + dx, y + dy, z + dz, leaves(rnd.choice(kinds)))


def limb(t, a, b, block, thick=0):
    """A straight run of wood between two points."""
    n = int(max(abs(a[i] - b[i]) for i in range(3))) or 1
    for k in range(n + 1):
        p = [round(a[i] + (b[i] - a[i]) * k / n) for i in range(3)]
        for dx in range(thick + 1):
            for dz in range(thick + 1):
                t.set(p[0] + dx, p[1], p[2] + dz, block)


def rooted_tree(t, x, y, z, h, g, rnd, solid, keep_clear):
    """An old tree on a rim: a two-wide trunk, roots that run out and over the edge, and crowns on separate limbs."""
    wood = st(g["trunk"] + "_wood", axis="y")
    limb(t, (x, y - 2, z), (x + rnd.randint(-1, 1), y + h, z + rnd.randint(-1, 1)), wood, 1)
    for k in range(7):                                             # roots
        a = k * math.tau / 7 + rnd.random() * 0.5
        px, py, pz = x + 0.5, y + rnd.randint(1, 2), z + 0.5
        for _ in range(rnd.randint(8, 13)):
            px, pz = px + math.cos(a) * 0.7, pz + math.sin(a) * 0.7
            cx, cz = round(px), round(pz)
            if keep_clear(cx, cz):
                break
            while py > y - 14 and not solid(cx, py - 1, cz):
                t.set(cx, py, cz, wood)                            # over the edge: follow the rock down
                py -= 1
            while solid(cx, py, cz) and py < y + 2:
                py += 1
            t.set(cx, py, cz, wood)
            a += (rnd.random() - 0.5) * 0.5
    if g["trunk"] == "spruce":                                     # a tiered conifer instead of round crowns
        for k in range(h // 3 + 1):
            yy = y + h + 2 - k * 2
            leaf_blob(t, x, yy, z, 1.2 + k * 0.75, 2.2, g["crown"], rnd)
        return
    for k in range(6):
        a = k * math.tau / 6 + rnd.random() * 0.7
        d, up = rnd.uniform(3, 6.5), rnd.randint(-3, 3)
        end = (round(x + math.cos(a) * d), y + h + up, round(z + math.sin(a) * d))
        limb(t, (x, y + h - 5 + k % 3, z), end, wood)
        leaf_blob(t, end[0], end[1] + 1, end[2], rnd.uniform(3.0, 4.2), 1.7, g["crown"], rnd)
    leaf_blob(t, x, y + h + 3, z, 4.0, 1.5, g["crown"], rnd)


def fernfall_gorge(growth, seed=34):
    g = GROWTHS[growth]
    rnd = random.Random(seed)
    W, D, YMIN, YMAX = 65, 71, -23, 36
    WATER_Y, HEAD = -15, 17           # the river's surface; the z of the headwall with the cave in it
    t = Template("fernfall_gorge_" + growth, W, D, YMIN, YMAX)
    t.keep_all = True

    def mid(z):
        return 32 + 4.5 * math.sin((z - 8) / 11.0)

    def half(z):
        return 9.5 if z < 40 else max(0.0, 9.5 - (z - 40) * 0.24)

    def floor(x, z):                  # the river bed, then the boulder scramble up to the rim at the far end
        if z < 47:
            return WATER_Y - 4 + round(abs(x - mid(z)) * 0.25)
        return round(WATER_Y - 3 + (z - 47) * 0.84 + (noise2(x, z, seed, 3.5) * 1.4))

    fall_x = round(mid(HEAD) + 7)

    def rise(x, z):                   # the knoll over the cave, easing to flat at the rim
        k = math.hypot((x - mid(HEAD)) / 19.0, (z - 9) / 11.5)
        return 0 if k >= 1 else round((1 - k * k) * 11 + noise2(x, z, seed + 3, 7) * 0.8 * (1 - k))

    def is_open(x, y, z):
        if y > rise(x, z) - 1:
            return True
        d = abs(x - mid(z))
        rough = noise3(x, y, z, seed, 4.2) * 3.4 + noise3(x, y // 4 * 4, z, seed + 1, 3.0) * 3.4 - 3.4
        if z >= HEAD + (rough - 0.6) * 0.8 and y > floor(x, z):
            if half(z) > 0 and d < half(z) + (y - WATER_Y) * 0.10 + rough:
                return True
        # the cave: an arch that narrows, then a round chamber
        if 3 <= z < HEAD + 3 and y > WATER_Y - 3:
            wide = 5.2 if z > 11 else 6.6
            high = 10.5 if z > 11 else 8.0
            c = mid(HEAD) - 3
            e = ((x - c) / wide) ** 2 + ((y - WATER_Y) / high) ** 2 + (((z - 10) / 6.4) ** 2 if z < 10 else 0)
            return e < 1 + (noise3(x, y, z, seed + 7, 2.6) - 0.5) * 0.5
        return False

    opened = {(x, y, z) for x in range(W) for z in range(D) for y in range(YMIN + 1, 14) if is_open(x, y, z)}

    def solid(x, y, z):
        return (x, y, z) not in opened and y < 14

    # ---- rock: a shell three deep around every opening, plus the knoll and a strip of ground along the rim
    def near_gorge(x, z):
        return any((x + a, -3, z + b) in opened for a in range(-4, 5) for b in range(-4, 5))

    def rock(x, y, z):
        n, m = noise3(x, y * 2, z, seed + 11, 4.0), noise3(x, y, z, seed + 12, 3.0)
        if y <= WATER_Y + 1:
            return B("cobbled_deepslate") if n < 0.5 else B("tuff")          # the dark wet band
        if m > 0.56:
            return B("mossy_cobblestone")
        return B("tuff") if n < 0.56 else B("andesite") if n > 0.74 else B("stone")

    near = [(a, b, c) for a in (-2, 0, 2) for b in (-2, 0, 2) for c in (-2, 0, 2)] + [(1, 0, 0), (-1, 0, 0), (0, 0, 1), (0, 0, -1), (0, 1, 0)]
    for x in range(W):
        for z in range(D):
            top = rise(x, z) - 1
            strip = top > 0 or near_gorge(x, z)
            for y in range(YMIN, max(top, -1) + 1):
                if (x, y, z) in opened:
                    if y < 0 or strip:
                        t.set(x, y, z, AIR)
                elif strip and y > min(top, -1) - 4 or y < 0 and any((x + a, y + b, z + c) in opened and y + b < rise(x + a, z + c) for a, b, c in near):
                    t.set(x, y, z, rock(x, y, z) if y < top or top > 3 and noise2(x, z, seed + 5, 4) > 0.25 else B(g["top"]))
    for (x, y, z) in opened:                                               # the river
        if y <= WATER_Y and floor(x, z) < WATER_Y:
            t.set(x, y, z, WATER)
            if solid(x, y - 1, z):
                t.set(x, y - 1, z, pick(rnd, [(3, B("clay")), (2, B("gravel")), (2, B("sand")), (1, B("mossy_cobblestone"))]))
                if y < WATER_Y - 1 and rnd.random() < 0.2:
                    t.set(x, y, z, B("seagrass"))

    # ---- boulders: big ones low in the water and at the turn of the banks, chips up the scramble
    for bx, by, bz, r in [(mid(24) - 8, WATER_Y - 1, 24, 2.6), (fall_x + 3, WATER_Y - 1, HEAD + 6, 2.3), (mid(43) + 7, WATER_Y - 1, 43, 2.8),
                          (mid(31) + 9, WATER_Y, 30, 1.8), (mid(50) - 3, WATER_Y + 1, 50, 2.1), (mid(55) + 3, WATER_Y + 5, 55, 1.7),
                          (mid(60) - 2, WATER_Y + 9, 60, 1.4)]:
        for dx in range(-4, 5):
            for dy in range(-3, 4):
                for dz in range(-4, 5):
                    if math.sqrt(dx * dx + (dy * 1.35) ** 2 + dz * dz) < r + (noise3(bx + dx, by + dy, bz + dz, 3, 2) - 0.5):
                        q = (round(bx) + dx, by + dy, bz + dz)
                        opened.discard(q)
                        t.set(*q, rock(*q))

    # ---- the fall: a spring pool on the knoll, a lip, and one narrow sheet to the river
    lip = rise(fall_x, HEAD) - 1
    face = next(z for z in range(HEAD - 4, HEAD + 6) if all((fall_x + i, y, z) in opened for i in (0, 1) for y in range(WATER_Y + 1, lip - 1)))
    for dx in range(-1, 3):
        for z in range(face - 5, face):
            for y in range(lip - 2, lip + 1):
                if dx in (0, 1) and z > face - 5 and y == lip:
                    t.set(fall_x + dx, y, z, WATER)
                elif t.get(fall_x + dx, y, z) in (None, AIR) or y < lip or dx in (-1, 2):
                    t.set(fall_x + dx, y, z, rock(fall_x + dx, y, z))
                opened.discard((fall_x + dx, y, z))
            for y in range(lip + 1, lip + 4):
                t.set(fall_x + dx, y, z, AIR)
                opened.add((fall_x + dx, y, z))
    for i in (0, 1):
        for y in range(WATER_Y + 1, lip + 1):
            t.set(fall_x + i, y, face, st("water", level=8 if y < lip else 1))
            if (fall_x + i, y, face - 1) in opened:
                t.set(fall_x + i, y, face - 1, rock(fall_x + i, y, face - 1))
                opened.discard((fall_x + i, y, face - 1))
    wet = {(fall_x + i, z) for i in range(-1, 3) for z in range(face, face + 3)}

    # ---- the bridge: boards of mixed tones that sag in half steps, rope rails on lashed stakes (moving, §35e)
    bz = 36
    x0 = next(x for x in range(round(mid(bz)), 0, -1) if (x, -2, bz) not in opened and (x, -2, bz + 1) not in opened) - 1
    x1 = next(x for x in range(round(mid(bz)), W) if (x, -2, bz) not in opened and (x, -2, bz + 1) not in opened) + 1

    def sag(x):                       # deck surface, in half blocks above y = 0
        u = (2 * x - x0 - x1) / (x1 - x0)
        return -round(4 * (1 - u * u))

    def rail_y(x):
        return (sag(x) + 1) // 2 if sag(x) % 2 == 0 else (sag(x) - 1) // 2

    for x in range(x0 - 1, x1 + 2):
        for z in range(bz - 2, bz + 3):
            for y in range(rail_y(min(max(x, x0), x1)), 6):
                t.set(x, y, z, AIR)
    for x in range(x0, x1 + 1):
        s, tone = sag(x), g["deck"][hash3(x, seed) % len(g["deck"])]
        full = s % 2 == 0
        y = s // 2 - 1 if full else (s - 1) // 2
        for z in range(bz - 2, bz + 3):
            if abs(z - bz) == 2 and not full:
                continue
            if x0 + 2 < x < x1 - 2 and hash3(x, z, seed) % 29 == 0 and abs(z - bz) == 1:
                continue                                                  # a board that rotted through
            t.set(x, y, z, st("projectzero:bridge_board", axis="x", tone=str(tone), top=full))
        for z in (bz - 2, bz + 2):
            t.set(x, rail_y(x), z, st("projectzero:rope_rail", axis="x", post=(x - x0) % 2 == 0 or x == x1))
    for x in (x0 - 1, x1 + 1):
        for z in (bz - 2, bz + 2):
            for y in range(-2, 2):
                t.set(x, y, z, st("stripped_" + g["stake"] + "_log", axis="y"))
            t.set(x, 2, z, lantern() if z == bz - 2 else slab(g["stake"]))
        for z in range(bz - 1, bz + 2):
            t.set(x, -1, z, B("dirt_path"))
    bridge = {(x, z) for x in range(x0 - 1, x1 + 2) for z in range(bz - 2, bz + 3)}

    # ---- trees on the rim, clear of the bridge ends
    for tx, tz, h in ((round(mid(27) - 16), 27, 15), (round(mid(46) + 15), 46, 17), (round(mid(8) - 13), 9, 12), (round(mid(58) - 11), 57, 13)):
        rooted_tree(t, tx, rise(tx, tz), tz, h, g, rnd, solid, lambda x, z: abs(z - bz) < 6 and x0 - 5 < x < x1 + 5 or (x, z) in wet)

    # ---- greenery, a layer at a time: moss on what faces up, then spaced plants, then what hangs
    big, small = Spread(), Spread()
    ground = [(x, y, z) for (x, y, z) in list(t.c) if t.get(x, y, z) not in (None, AIR, WATER) and is_rockish(t.get(x, y, z))
              and t.get(x, y + 1, z) in (None, AIR) and (y >= WATER_Y or z > 46)]
    rnd.shuffle(ground)
    for x, y, z in ground:
        if (x, z) in wet or (x, z) in bridge and y > -6:
            continue
        dark = z < HEAD and y < 0
        if dark:
            if rnd.random() < 0.25:
                t.set(x, y + 1, z, B("moss_carpet"))
            continue
        damp = noise3(x, y, z, seed + 21, 4.5)
        if name(t.get(x, y, z)) != g["top"] and damp > 0.34:
            t.set(x, y, z, B("moss_block"))
        if name(t.get(x, y, z)) not in ("moss_block", "grass_block", "podzol"):
            continue
        edge = y < 0 or any((x + a, y - 1, z + b) in opened for a in (-2, 0, 2) for b in (-2, 0, 2))
        roll = rnd.random()
        if roll < (0.20 if edge else 0.05) and big.ok(x, y, z, 3.4):
            leaf_blob(t, x, y + 1, z, rnd.uniform(1.1, 2.1), 1.7, g["shrub"], rnd)
        elif roll < 0.34 and small.ok(x, y, z, 2.3) and t.get(x, y + 2, z) in (None, AIR):
            t.set(x, y + 1, z, st("large_fern", half="lower"))
            t.set(x, y + 2, z, st("large_fern", half="upper"))
        elif roll < 0.72:
            t.set(x, y + 1, z, B("fern") if rnd.random() < 0.75 else B("short_grass"))
    for x, y, z in ground:                                                 # a few glowing bushes low by the water
        if WATER_Y <= y <= WATER_Y + 4 and z > HEAD and t.get(x, y + 1, z) in (None, AIR, B("fern")) and big.ok(x, y, z, 8):
            if name(t.get(x, y, z)) == "moss_block":
                t.set(x, y + 1, z, st("projectzero:firefly_bush"))
    for (x, y, z), s in list(t.c.items()):                                 # bushes rooted in the wall itself
        if WATER_Y + 2 < y < 8 and z > HEAD - 2 and name(s) == "mossy_cobblestone" and noise3(x, y, z, seed + 12, 3.0) > 0.66:
            for dx, dz in stationkit.DIRS.values():
                q = (x + dx, y, z + dz)
                if t.get(*q) == AIR and (q[0], q[2]) not in wet and (q[0], q[2]) not in bridge and big.ok(*q, 3.0):
                    leaf_blob(t, *q, rnd.uniform(1.0, 1.7), 1.5, g["shrub"], rnd)
    for (x, y, z), s in list(t.c.items()):                                 # vines in strands, longest from the rim
        if s in (AIR, WATER) or not is_rockish(s) or y < WATER_Y + 2 or z < HEAD and y < 0:
            continue
        for f, (dx, dz) in stationkit.DIRS.items():
            a, c = x + dx, z + dz
            if (a, c) in wet or (a, c) in bridge or hash3(a, c, seed) % 100 >= 26:
                continue
            if t.get(a, y, c) != AIR or t.get(a, y + 1, c) == vine(OPP_FACE[f]):
                continue
            for k in range(2 + hash3(a, y, c) % (11 if y > -5 else 5)):
                if t.get(a, y - k, c) != AIR or not is_rockish(t.get(x, y - k, z)) or y - k <= WATER_Y:
                    break
                t.set(a, y - k, c, vine(OPP_FACE[f]))
    # ---- the cave: glow berries at the mouth, lichen inside, a dry shelf at the back with a cache
    c = round(mid(HEAD) - 3)
    for x in range(c - 4, c + 5):
        for z in range(4, HEAD + 2):
            for y in range(WATER_Y - 1, WATER_Y + 1):
                if z < 9 and (x, y, z) in opened:
                    t.set(x, y, z, B("mossy_cobblestone") if noise3(x, y, z, 9, 2) > 0.5 else B("gravel") if y == WATER_Y else B("tuff"))
            roof = next((y for y in range(WATER_Y + 3, 0) if (x, y, z) in opened and (x, y + 1, z) not in opened), None)
            if roof is None:
                continue
            if hash3(x, z, 4) % 6 == 0:
                n = 1 + hash3(x, z, 5) % 3
                for k in range(n):
                    lit = {"berries": "true" if (k + x) % 2 == 0 else "false"}
                    t.set(x, roof - k, z, st("cave_vines", age=25, **lit) if k == n - 1 else st("cave_vines_plant", **lit))
            elif hash3(x, z, 6) % 5 == 0:
                t.set(x, roof, z, st("glow_lichen", up="true", waterlogged="false"))
    t.set(c, WATER_Y + 1, 5, st("chest", facing="south", type="single", waterlogged="false"))
    t.add_mark("chests", [c, WATER_Y + 1, 5, "minecraft:chests/jungle_temple"])
    t.set(c + 2, WATER_Y + 1, 5, lantern())
    t.mark("piers", False)
    # nothing leans in over the deck
    for x, z in bridge:
        for y in range(rail_y(min(max(x, x0), x1)), 5):
            c = t.get(x, y, z)
            if c is not None and any(k in str(c) for k in ("leaves", "azalea", "vine", "fern", "grass")):
                t.set(x, y, z, AIR)
    return t


def name(s):
    return s[0]


def is_rockish(s):
    """Full natural blocks that moss, plants and vines take to."""
    return s is not None and s[0] in ("stone", "andesite", "tuff", "mossy_cobblestone", "cobbled_deepslate", "moss_block", "grass_block",
                                      "podzol", "dirt")


def overgrow(t, seed, stones=("stone_bricks", "mossy_stone_bricks", "cracked_stone_bricks", "andesite", "mossy_cobblestone", "cobblestone")):
    """Age for a ruin: moss in patches along its tops and vines in strands down some of its faces."""
    for (x, y, z), s in list(t.c.items()):
        if s is None or s[0] not in stones:
            continue
        if t.get(x, y + 1, z) in (None, AIR) and y > 1 and noise3(x, y, z, seed + 31, 3.5) > 0.58:
            t.set(x, y + 1, z, B("moss_carpet"))
        for f, (dx, dz) in stationkit.DIRS.items():
            a, c = x + dx, z + dz
            if hash3(a, c, seed) % 100 >= 16 or noise3(a, 0, c, seed + 32, 7) < 0.45:
                continue
            if t.get(a, y, c) not in (None, AIR) or t.get(a, y + 1, c) == vine(OPP_FACE[f]) or y < 2:
                continue
            for k in range(2 + hash3(a, y, c) % 7):
                below = t.get(x, y - k, z)
                if t.get(a, y - k, c) not in (None, AIR) or below is None or below[0] not in stones or y - k < 0:
                    break
                t.set(a, y - k, c, vine(OPP_FACE[f]))


# ======================================================================== 5. hidden ruins
def crypt_shell(t, x0, y0, z0, x1, y1, z1, body, rnd, thick=2):
    """Solid mass round a room, so no cave, water or gravel ever shows inside it."""
    for x in range(x0 - thick, x1 + thick + 1):
        for y in range(y0 - thick, y1 + thick + 1):
            for z in range(z0 - thick, z1 + thick + 1):
                if y > -2 or t.get(x, y, z) is not None:
                    continue
                t.set(x, y, z, pick(rnd, body))
    t.box(x0, y0, z0, x1, y1, z1, AIR)


def seal_door(t, cx, fy, z, look, frame, dark, glow, trim_stairs):
    """The sealed door: a carved seal in a tall stepped frame on the wall at `z`, facing `look` (north or south)."""
    s = -1 if look == "north" else 1          # toward the room
    for dx in range(-4, 5):
        for y in range(0, 7):
            t.set(cx + dx, fy + y, z, dark)
    for dx in (-4, 4):                         # posts, proud of the wall
        for y in range(0, 6):
            t.set(cx + dx, fy + y, z + s, frame)
    for dx in range(-4, 5):                    # lintel, stepped in toward the middle
        t.set(cx + dx, fy + 6, z + s, frame)
    for dx, f in ((-3, "west"), (3, "east")):
        t.set(cx + dx, fy + 5, z + s, stairs(trim_stairs, f, half="top"))
    for dx in (-2, 2):                         # the two glowing seams of the shut leaves
        for y in (1, 3):
            t.set(cx + dx, fy + y, z, glow)
    for dx, y in ((-1, 0), (0, 0), (1, 0), (-1, 1), (1, 1), (-1, 2), (0, 2), (1, 2), (0, 4)):
        t.set(cx + dx, fy + y, z, frame)
    t.set(cx, fy + 1, z, st("projectzero:hidden_seal", awakened="false", facing=look))
    t.add_mark("seals", [cx, fy + 1, z])


def sunken_chapel(seed=61):
    """A roofless chapel; the stair behind its altar goes down to a crypt whose end wall is a sealed door."""
    rnd = random.Random(seed)
    W, D, YMIN = 25, 46, -17
    c = W // 2
    t = Template("sunken_chapel", W, D, YMIN, 17)
    t.keep_all = True
    body = [(8, B("stone_bricks")), (4, B("mossy_stone_bricks")), (3, B("cracked_stone_bricks")), (1, B("andesite"))]
    deep = [(6, B("deepslate_bricks")), (3, B("cracked_deepslate_bricks")), (2, B("cobbled_deepslate")), (1, B("tuff_bricks"))]
    paving = [(5, B("stone_bricks")), (4, B("mossy_stone_bricks")), (3, B("mossy_cobblestone")), (2, B("grass_block")), (1, B("moss_block"))]
    HALF, ZN, ZS = 8, 12, 41          # nave half width, its north (apse) and south (front) ends

    def inside(x, z):
        """0 outside, 1 wall, 2 floor."""
        dx = abs(x - c)
        if ZN <= z <= ZS:
            return 0 if dx > HALF else (1 if dx == HALF or z == ZS else 2)
        r = math.hypot(dx, (z - ZN) * 0.95)
        return 0 if z > ZN or r > HALF + 0.3 else (1 if r > HALF - 1.0 else 2)

    # floor, and a skirt of broken paving round the walls
    for x in range(W):
        for z in range(D):
            k = inside(x, z)
            if k:
                for y in range(-4, -1):
                    t.set(x, y, z, B("cobblestone") if k == 1 else B("dirt"))
                t.set(x, -1, z, pick(rnd, paving) if k == 2 else B("stone_bricks"))
                for y in range(0, 17):
                    t.set(x, y, z, AIR)

    # walls: tall by the front gable and the apse, broken down along the east side
    for x in range(W):
        for z in range(D):
            if inside(x, z) != 1:
                continue
            side = x - c
            top = 9 + 2.4 * noise2(x, z, seed, 5)
            if z == ZS:
                top = 15 - abs(side) * 0.9 + (0 if side < 3 else -3.5 * (side - 2) * 0.6)
            elif side > 0 and z >= ZN:
                top = 3.5 + 4 * noise2(x, z, seed + 1, 6) + (4 if (z - ZN) % 7 < 2 else 0)
            top = int(max(1, min(16, top)))
            bay = (z - ZN) % 7
            for y in range(0, top + 1):
                window = ZN <= z < ZS and abs(side) == HALF and bay in (3, 4) and 2 <= y <= 7
                if window and y == 7:
                    t.set(x, y, z, stairs("stone_brick", "south" if bay == 4 else "north", half="top"))
                    continue
                if window:
                    if y == 2:
                        t.set(x, y, z, slab("stone_brick"))
                    continue
                t.set(x, y, z, pick(rnd, body))
            if ZN <= z < ZS and abs(side) == HALF and bay == 0:      # buttresses
                bx = x + (1 if side > 0 else -1)
                for y in range(-2, min(top, 7)):
                    t.set(bx, y, z, pick(rnd, body))
                if top > 5:
                    t.set(bx, min(top, 7), z, stairs("stone_brick", "west" if side > 0 else "east"))

    # front: a doorway with a pointed head, and a round window with half its tracery left
    for dx in range(-1, 2):
        for y in range(0, 4 + (dx == 0)):
            t.set(c + dx, y, ZS, AIR)
    for dx, f in ((-1, "west"), (1, "east")):
        t.set(c + dx, 4, ZS, stairs("stone_brick", f, half="top"))
    for dx in (-2, 2):
        for y in range(0, 5):
            t.set(c + dx, y, ZS, B("chiseled_stone_bricks") if y in (0, 4) else B("polished_andesite"))
    for dx in range(-2, 3):
        for dy in range(-2, 3):
            if math.hypot(dx, dy) < 2.3:
                t.set(c + dx, 9 + dy, ZS, AIR)
    t.set(c, 9, ZS, B("chiseled_stone_bricks"))
    for dx, dy in ((-1, 0), (-2, 0), (0, 1), (0, 2), (0, -1), (0, -2)):
        t.set(c + dx, 9 + dy, ZS, wall("stone_brick"))

    # nave: two rows of columns, most of them snapped, one lying across the floor
    for i, z in enumerate((17, 23, 29, 35)):
        for sx in (-4, 4):
            h = {(-4, 0): 8, (4, 0): 5, (-4, 1): 8, (4, 1): 1, (-4, 2): 3, (4, 2): 6, (-4, 3): 7, (4, 3): 2}[(sx, i)]
            t.set(c + sx, 0, z, B("chiseled_stone_bricks"))
            for y in range(1, h):
                t.set(c + sx, y, z, B("polished_andesite"))
            t.set(c + sx, h, z, B("chiseled_stone_bricks") if h > 7 else wall("andesite"))
    for k in range(4):                           # the drum of the snapped column
        t.set(c + 3 - k, 0, 24 + (k > 1), B("polished_andesite"))
    # one roof truss still up on the tall pair, the others down in the nave
    for dx in range(-3, 4):
        t.set(c + dx, 8, 23, log("dark_oak", "x"))
    for k in range(5):
        t.set(c - 6 + k, k // 2, 31 + k // 3, log("dark_oak", "x"))
    for k in range(4):
        t.set(c + 1 + k, 0, 32, log("stripped_dark_oak", "x"))
    # pews turned to sticks
    for z in (26, 28, 34, 37):
        for dx in (-3, -2, 2, 3):
            if rnd.random() < 0.6:
                t.set(c + dx, 0, z, stairs("dark_oak", "south"))

    # altar on a two-step dais across the apse mouth; it hides the stair behind it
    for dx in range(-5, 6):
        for z in (13, 14, 15):
            t.set(c + dx, 0, z, slab("stone_brick") if z == 15 else B("stone_bricks"))
    for dx in (-1, 0, 1):
        t.set(c + dx, 1, 13, B("chiseled_stone_bricks") if dx else B("polished_andesite"))
    for dx in range(-3, 4):                      # what is left of the screen
        for y in range(1, 5 - abs(dx) // 2 + (dx < 0)):
            if abs(dx) > 1 or y > 2:
                t.set(c + dx, y, 12, B("stone_bricks") if rnd.random() < 0.7 else B("cracked_stone_bricks"))
    t.set(c, 3, 13, lantern())
    t.set(c, 2, 13, wall("stone_brick"))

    # the stair: opens in the apse floor at z = 6, runs south under the nave
    FEET = -13
    crypt_shell(t, c - 7, FEET, 20, c + 7, FEET + 7, 37, deep, rnd)
    for k in range(13):
        z, y = 6 + k, -1 - k
        for dx in range(-3, 4):
            for yy in range(max(YMIN, y - 2), min(-1, y + 7) + 1):
                if abs(dx) == 3 or yy <= y or (yy >= y + 5 and z > 10):
                    if yy < -1:
                        t.set(c + dx, yy, z, pick(rnd, deep))
        for dx in (-1, 0, 1):
            for yy in range(y + 1, min(y + 5, 0) if z > 10 else 1):
                t.set(c + dx, yy, z, AIR)
            t.set(c + dx, y, z, stairs("deepslate_brick", "north"))
        for dx in (-2, 2):
            for yy in range(y + 1, min(y + 5, 0) if z > 10 else 0):
                t.set(c + dx, yy, z, pick(rnd, deep))
    for z in (19, 20):
        for dx in (-1, 0, 1):
            t.set(c + dx, FEET - 1, z, B("polished_deepslate"))
            for y in range(4):
                t.set(c + dx, FEET + y, z, AIR)
    # a rubble kerb round the opening, so it reads as a cave-in rather than a door
    for x, z, s in ((c - 2, 6, slab("cobblestone")), (c + 2, 7, B("mossy_cobblestone")), (c - 2, 8, B("cobblestone")),
                    (c + 2, 9, slab("mossy_cobblestone")), (c, 5, slab("stone_brick")), (c + 1, 5, B("mossy_cobblestone"))):
        t.set(x, 0, z, s)

    # crypt: ribs on eight piers, tombs in the aisles, a run of worn floor to the door
    fy = FEET
    for x in range(c - 7, c + 8):
        for z in range(20, 38):
            mid = abs(x - c) <= 1
            t.set(x, fy - 1, z, B("polished_deepslate") if mid else pick(rnd, [(5, B("deepslate_tiles")), (2, B("cracked_deepslate_tiles")), (1, B("cobbled_deepslate"))]))
    for z in (22, 27, 32, 36):
        for sx in (-4, 4):
            for y in range(0, 8):
                t.set(c + sx, fy + y, z, B("chiseled_deepslate") if y in (0, 5) else B("deepslate_bricks"))
            for d, f in ((-1, "east"), (1, "west")):
                t.set(c + sx + d, fy + 6, z, stairs("deepslate_brick", f, half="top"))
                t.set(c + sx + d, fy + 7, z, B("deepslate_bricks"))
        for dx in range(-3, 4):
            t.set(c + dx, fy + 7, z, B("deepslate_bricks"))
    for z in (24, 29, 34):
        for sx in (-6, 6):
            for d in (-1, 0, 1):
                t.set(c + sx, fy, z + d, B("polished_deepslate"))
                t.set(c + sx, fy + 1, z + d, slab("polished_deepslate"))
            if rnd.random() < 0.5:                # a tomb someone opened
                t.set(c + sx, fy + 1, z, AIR)
                t.set(c + sx, fy, z, B("bone_block"))
    for z in (22, 32):
        for sx in (-3, 3):
            t.set(c + sx, fy + 5, z, lantern(True, True))
    for x, y, z in ((c - 7, fy + 5, 30), (c + 7, fy + 6, 26), (c + 6, fy + 7, 21), (c - 6, fy + 7, 35)):
        t.set(x, y, z, B("cobweb"))
    seal_door(t, c, fy, 38, "north", B("polished_deepslate"), B("deepslate_tiles"), B("crying_obsidian"), "polished_deepslate")
    for sx in (-3, 3):
        t.set(c + sx, fy, 36, st("soul_campfire", facing="north", lit="true", signal_fire="false", waterlogged="false"))
    t.set(c - 6, fy, 21, st("chest", facing="south", type="single", waterlogged="false"))
    t.add_mark("chests", [c - 6, fy, 21, "minecraft:chests/simple_dungeon"])

    # nature takes the nave
    for x in range(W):
        for z in range(D):
            if inside(x, z) == 2 and t.get(x, 0, z) == AIR and t.get(x, -1, z) in (B("grass_block"), B("moss_block")):
                t.set(x, 0, z, B(rnd.choice(("short_grass", "fern", "short_grass", "moss_carpet", "oxeye_daisy"))))
    small_tree(t, c + 6, 0, 28, rnd, trunk="oak", crown=("azalea", "flowering_azalea"), h=5, r=2.6)
    t.set(c + 6, -1, 28, B("rooted_dirt"))
    shrub(t, c - 6, 0, 20, rnd)
    shrub(t, c + 5, 0, 38, rnd)
    overgrow(t, seed)
    return t


def leaning_needle(seed=67):
    """A dry court round a toppled obelisk; the plinth it stood on has split open over a spiral stair."""
    rnd = random.Random(seed)
    N, YMIN = 41, -18
    c = N // 2
    t = Template("leaning_needle", N, N, YMIN, 14)
    t.keep_all = True
    sand = [(6, B("cut_sandstone")), (4, B("sandstone")), (2, B("smooth_sandstone"))]
    deep = [(6, B("cut_red_sandstone")), (4, B("red_sandstone")), (2, B("smooth_red_sandstone")), (1, B("terracotta"))]
    R = 18.5
    for x in range(N):
        for z in range(N):
            r = math.hypot(x - c, z - c)
            if r > R:
                continue
            worn = noise2(x, z, seed, 5) + (r - 11) * 0.05
            for y in range(-4, -1):
                t.set(x, y, z, B("sandstone"))
            t.set(x, -1, z, B("sand") if worn > 0.45 else pick(rnd, sand))
            for y in range(0, 14):
                t.set(x, y, z, AIR)
            if worn > 0.6 and r < R - 1:
                t.set(x, 0, z, B("sand") if worn > 0.95 else slab("sandstone"))
    # ring of pillars, half of them stumps, some still carrying their lintel
    n = 12
    tops = {}
    for i in range(n):
        a = math.pi * 2 * i / n + 0.26
        px, pz = c + round(math.cos(a) * 15.5), c + round(math.sin(a) * 15.5)
        h = 7 if i in (0, 1, 5, 6, 7, 10) else rnd.choice((1, 2, 3, 4))
        tops[i] = (px, pz, h)
        for dx in (0, 1):
            for dz in (0, 1):
                for y in range(0, h):
                    t.set(px + dx, y, pz + dz, B("chiseled_sandstone") if y in (0, 6) else B("cut_sandstone"))
                if h < 7 and rnd.random() < 0.6:
                    t.set(px + dx, h, pz + dz, slab("cut_sandstone"))
    for i, j in ((0, 1), (5, 6), (6, 7)):
        (x0, z0, _), (x1, z1, _) = tops[i], tops[j]
        steps = max(abs(x1 - x0), abs(z1 - z0))
        for k in range(steps + 1):
            x, z = x0 + round((x1 - x0) * k / steps), z0 + round((z1 - z0) * k / steps)
            for dx in (0, 1):
                for dz in (0, 1):
                    t.set(x + dx, 7, z + dz, pick(rnd, sand))
                    t.set(x + dx, 8, z + dz, slab("sandstone"))
    # the plinth: stepped, its south-east corner torn away
    for y, half in ((0, 6), (1, 5), (2, 4)):
        for x in range(c - half, c + half + 1):
            for z in range(c - half, c + half + 1):
                if (x - c) + (z - c) > 6 - y and rnd.random() < 0.85:
                    continue
                edge = max(abs(x - c), abs(z - c)) == half
                t.set(x, y, z, B("chiseled_red_sandstone") if edge and (x + z) % 4 == 0 else B("cut_red_sandstone"))
    # the obelisk's foot still stands; the shaft lies across the court in three lengths toward the west
    for y in range(3, 8):
        for dx in (-3, -2):
            for dz in (-1, 0, 1):
                if y < 6 or dz < 1 - (y - 6):
                    t.set(c + dx, y, c + dz, B("cut_red_sandstone") if y != 5 else B("gold_block") if dz == 0 and dx == -3 else B("chiseled_red_sandstone"))
    for x0, x1, half, dz in ((c - 12, c - 8, 1, 3), (c - 17, c - 13, 1, 5)):
        for x in range(x0, x1):
            for z in range(-half, half + 1):
                for y in range(0, 3):
                    if y < 2 or z == 0 or rnd.random() < 0.7:
                        t.set(x, y, c + dz + z, B("chiseled_red_sandstone") if (x + y) % 5 == 0 else B("cut_red_sandstone"))
    for k, x in enumerate((c - 18, c - 19)):     # the tip
        t.set(x, 0, c + 6, B("cut_red_sandstone") if k == 0 else stairs("smooth_red_sandstone", "east"))
    # spiral stair down through the split
    FEET = -14
    for y in range(YMIN, 3):
        for x in range(c - 5, c + 6):
            for z in range(c - 5, c + 6):
                r = math.hypot(x - c, z - c)
                if r <= 5.2 and y < -1:
                    t.set(x, y, z, pick(rnd, deep))
                if r <= 3.4 and y >= FEET:
                    t.set(x, y, z, AIR)
    seq = [(3, 0), (3, 1), (2, 2), (1, 3), (0, 3), (-1, 3), (-2, 2), (-3, 1), (-3, 0), (-3, -1), (-2, -2), (-1, -3), (0, -3), (1, -3), (2, -2), (3, -1)]
    for y in range(FEET, 3):
        t.set(c, y, c, B("chiseled_red_sandstone") if y % 4 == 0 else B("cut_red_sandstone"))
    for x in range(c + 1, c + 7):                # the torn corner lies open at court level: the way in
        for z in range(c + 1, c + 7):
            for y in range(0, 3):
                t.set(x, y, z, AIR)
    for x, z, k in ((c + 6, c + 2, B("cut_red_sandstone")), (c + 2, c + 6, stairs("smooth_red_sandstone", "west")),
                    (c + 6, c + 1, B("chiseled_red_sandstone")), (c + 7, c + 5, slab("cut_red_sandstone")), (c + 5, c + 8, slab("smooth_red_sandstone"))):
        t.set(x, 0, z, k)
    for k in range(-2 * FEET - 1):               # half a block a step: walkable without jumping
        sx, sz = seq[(k + 2) % 16]               # the first tread is at the torn corner
        h2 = -1 - k                              # height of the tread's top in half blocks
        y = (h2 - 1) // 2
        kind = slab("smooth_red_sandstone", "bottom" if h2 % 2 else "top")
        for f in (1.0, 0.67, 0.34):
            x, z = c + round(sx * f), c + round(sz * f)
            if (x, z) != (c, c):
                t.set(x, y, z, kind)
    for x in range(c - 3, c + 4):
        for z in range(c - 3, c + 4):
            if math.hypot(x - c, z - c) <= 3.4:
                t.set(x, FEET - 1, z, B("smooth_red_sandstone"))
    # the chamber lies north of the shaft
    z0, z1 = c - 19, c - 6
    crypt_shell(t, c - 6, FEET, z0 + 3, c + 6, FEET + 6, z1, deep, rnd)
    for x in range(c - 6, c + 7):
        for z in range(z0 + 3, z1 + 1):
            t.set(x, FEET - 1, z, B("chiseled_red_sandstone") if (abs(x - c) + z) % 6 == 0 else B("smooth_red_sandstone"))
            if noise2(x, z, seed + 9, 3) > 0.45 and abs(x - c) > 2:
                t.set(x, FEET, z, B("red_sand") if noise2(x, z, seed + 9, 3) > 0.75 else slab("red_sandstone"))
    for z in range(z1 + 1, c - 2):               # doorway
        for dx in (-1, 0, 1):
            t.set(c + dx, FEET - 1, z, B("smooth_red_sandstone"))
            for y in range(4):
                t.set(c + dx, FEET + y, z, AIR)
    for sx in (-4, 4):
        for z in (z0 + 5, z0 + 9, z0 + 13):
            for y in range(0, 7):
                t.set(c + sx, FEET + y, z, B("chiseled_red_sandstone") if y in (0, 6) else B("cut_red_sandstone"))
            t.set(c + sx - (1 if sx > 0 else -1), FEET + 4, z, stairs("smooth_red_sandstone", "east" if sx > 0 else "west", half="top"))
            t.set(c + sx - (1 if sx > 0 else -1), FEET + 5, z, lantern(False, True))
    seal_door(t, c, FEET, z0 + 2, "south", B("chiseled_red_sandstone"), B("cut_red_sandstone"), B("crying_obsidian"), "smooth_red_sandstone")
    t.set(c + 5, FEET, z1 - 1, st("chest", facing="west", type="single", waterlogged="false"))
    t.add_mark("chests", [c + 5, FEET, z1 - 1, "minecraft:chests/desert_pyramid"])
    for _ in range(9):
        x, z = c + rnd.randint(-14, 14), c + rnd.randint(-14, 14)
        if t.get(x, 0, z) == AIR and t.get(x, -1, z) == B("sand"):
            t.set(x, 0, z, B("dead_bush"))
    return t


def cold_barrow(seed=71):
    """A turf barrow in a ring of standing stones; its passage slopes down to a corbelled chamber."""
    rnd = random.Random(seed)
    N, YMIN = 45, -11
    c = N // 2
    t = Template("cold_barrow", N, N, YMIN, 11)
    t.keep_all = True
    rock = [(6, B("cobbled_deepslate")), (4, B("tuff")), (2, B("andesite")), (1, B("mossy_cobblestone"))]
    deep = [(5, B("tuff_bricks")), (4, B("cobbled_deepslate")), (3, B("deepslate_bricks")), (1, B("packed_ice"))]
    MR, MH = 12.5, 6.4
    FEET = -7

    def mound(x, z):
        r = math.hypot((x - c) * 1.05, (z - c) * 0.95) + 0.8 * noise2(x, z, seed, 5)
        return MH * (1 - (r / MR) ** 2) if r < MR else 0.0

    for x in range(N):
        for z in range(N):
            h = mound(x, z)
            if h <= 0.3:
                continue
            top = int(round(h)) - 1
            for y in range(-3, top + 1):
                t.set(x, y, z, B("dirt"))
            t.set(x, top, z, B("snow_block") if noise2(x, z, seed + 3, 4) > -0.2 else B("podzol"))
            if noise2(x, z, seed + 3, 4) > 0.2:
                t.set(x, top + 1, z, st("snow", layers=1 + hash3(x, z) % 3))
    # kerb of boulders round the foot
    for i in range(44):
        a = math.pi * 2 * i / 44
        x, z = c + round(math.cos(a) * 12.4), c + round(math.sin(a) * 13.2)
        for y in range(-1, rnd.choice((0, 1, 1, 2))):
            t.set(x, y, z, pick(rnd, rock))
    # standing stones: tall, leaning, two down
    for i in range(11):
        a = math.pi * 2 * (i + 0.5) / 11 + 0.18
        x, z = c + round(math.cos(a) * 19), c + round(math.sin(a) * 19)
        if abs(x - c) < 4 and z > c:
            continue
        if i in (3, 8):                          # fallen
            ox, oz = (1, 0) if i == 3 else (0, 1)
            for k in range(5):
                t.set(x + ox * k - ox * 2, 0, z + oz * k - oz * 2, pick(rnd, rock))
            continue
        h = rnd.randint(4, 7)
        wide = (1, 0) if abs(math.sin(a)) > 0.7 else (0, 1)
        for y in range(-2, h):
            for k in (0, 1):
                if y == h - 1 and k == 1:
                    continue
                lean = 1 if y > 4 and i % 3 == 0 else 0
                t.set(x + wide[0] * k + lean * wide[1], y, z + wide[1] * k + lean * wide[0], pick(rnd, rock))
        t.set(x + (0 if h <= 5 or i % 3 else wide[1]), h, z + (0 if h <= 5 or i % 3 else wide[0]), st("snow", layers=2))
    # chamber: corbelled, each course stepping in
    for y in range(YMIN + 1, FEET + 12):
        for x in range(c - 10, c + 11):
            for z in range(c - 10, c + 11):
                r = math.hypot(x - c, z - c)
                k = y - FEET
                inner = 7.4 if k < 3 else 7.4 - (k - 2) * 0.95
                if r <= inner + 2.2 and y < int(round(mound(x, z))) - 1 or (r <= 9.6 and y < FEET):
                    t.set(x, y, z, pick(rnd, deep))
                if k >= 0 and r <= inner and k < 9:
                    t.set(x, y, z, AIR)
                elif k == -1 and r <= 7.4:
                    t.set(x, y, z, B("polished_tuff") if abs(x - c) <= 1 or 3.2 < r < 4.3 else B("cobbled_deepslate"))
    # passage from the south: seven steps down under the foot of the mound
    z_in = c + 14
    for k in range(8):
        z, y = z_in - k, max(-1 - k, FEET)
        for dx in range(-2, 3):
            for yy in range(y - 1, y + 6):
                roof = yy >= y + 4 + (k % 3 != 0)
                if yy > max(-1, int(round(mound(c + dx, z))) - 1) and k > 0:
                    continue
                if abs(dx) == 2 or yy <= y or (roof and k > 1):
                    t.set(c + dx, yy, z, pick(rnd, deep if k > 3 else rock))
                else:
                    t.set(c + dx, yy, z, AIR)
        for dx in (-1, 0, 1):
            t.set(c + dx, y if k < 7 else FEET - 1, z, stairs("tuff_brick", "south") if k < 7 else B("polished_tuff"))
            for q in range(1, 4):
                t.set(c + dx, y + q if k < 7 else FEET + q - 1, z, AIR)
    # trilithon mouth
    for sx in (-2, 2):
        for y in range(-1, 4):
            t.set(c + sx, y, z_in, B("polished_tuff") if y == 3 else B("tuff"))
            t.set(c + sx, y, z_in + 1, B("tuff") if y < 3 else AIR)
    for dx in range(-3, 4):
        t.set(c + dx, 4, z_in, B("cobbled_deepslate"))
        t.set(c + dx, 5, z_in, st("snow", layers=2))
    # inside: a ring of low slabs, bones, soul light, and the door in the north wall
    for i in range(8):
        a = math.pi * 2 * (i + 0.5) / 8
        x, z = c + round(math.cos(a) * 5.6), c + round(math.sin(a) * 5.6)
        for y in range(0, 3):
            t.set(x, FEET + y, z, B("chiseled_tuff") if y == 2 else B("tuff_bricks"))
        if i % 2 == 0:
            t.set(x, FEET + 3, z, lantern(False, True))
    seal_door(t, c, FEET, c - 7, "south", B("chiseled_tuff_bricks"), B("tuff_bricks"), B("crying_obsidian"), "tuff_brick")
    t.box(c - 2, FEET, c - 5, c + 2, FEET + 3, c - 6, AIR)
    t.set(c, FEET, c, B("bone_block"))
    t.set(c, FEET + 1, c, st("candle", candles=4, lit="true", waterlogged="false"))
    t.set(c - 6, FEET, c + 1, st("chest", facing="east", type="single", waterlogged="false"))
    t.add_mark("chests", [c - 6, FEET, c + 1, "minecraft:chests/igloo_chest"])
    return t


# ======================================================================== main
BUILDERS = {"tiered_hollow": tiered_hollow, "rimewatch": rimewatch, "broken_span": broken_span,
            "sunken_chapel": sunken_chapel, "leaning_needle": leaning_needle, "cold_barrow": cold_barrow,
            **{"fernfall_gorge_" + g: (lambda g=g: fernfall_gorge(g)) for g in GROWTHS}}
TITLES = {
    "tiered_hollow": "The Tiered Hollow: a sunken garden with a sealed gate stone",
    "rimewatch": "Rimewatch: a lookout on a frozen crag",
    "broken_span": "The Broken Span: a fallen arcade wall and gatehouse",
    "sunken_chapel": "The Sunken Chapel: a hidden seal in the crypt under its altar",
    "leaning_needle": "The Leaning Needle: a hidden seal under a fallen obelisk",
    "cold_barrow": "The Cold Barrow: a hidden seal in a corbelled tomb",
    **{"fernfall_gorge_" + g: "Fernfall Gorge (" + g + "): a rope bridge, a cave and a waterfall" for g in GROWTHS},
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
