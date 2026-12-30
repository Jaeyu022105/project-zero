"""Places from DESIGN-DOCUMENT §28 and §32e-f, as data for LandmarkTemplate.java.

  hollowpine_manor    a lone house in the snowy pines: pale planks, slate roofs, two towers, a hidden cellar (§32e)
  unfinished_spire    the Wardwright Dominion's tower, stopped half way to the sky (§32f)
  dominion_front      a temple front carved into a cliff, two wardens beside its door (§32f, site "cliff")
  cragperch_*         a tall house chained to its own crag, a hermit's home (§28d, three looks)
  upturned_palms      an overgrown stair to two stone hands round a sun orb (§28d)
  moon_gate           a round gate over a lily pond, the way to the fox shrine (§28d)
  sleepers_spring     the pool the Moss-Shell Sleeper lies in (§28c)
  whale_grove         ivy pillars in the Drowned Grove and the hunters' camp with the calf (§28c)
  white_causeway      a marble bridge out over the cloud sea to a small shrine (§28c, site "causeway")
  chained_edge        a cave where five stone figures hold a blade down with chains (§28d)
  spirewreck          a ruined cathedral town, a stair and the blade in its top step (§28b)

Coordinates as in landmarks.py: y = 0 is the first block above the ground, local north (z = 0) is the front, and cells
never set keep the world's block.

Run:  python tools/worldgen/shrines.py [name ...]
"""
import math
import random
import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))
import dominion  # noqa: E402
import grand_builds as gb  # noqa: E402
import stationkit  # noqa: E402
from grand_builds import (HANG, OPP, P, SHAFT, V, arch, banner, candles, cap, chest, cone, const, creepers, crenels, disc, dome, drum,  # noqa: E402
                          fill, finial, floor, gable, mottle, put, ring_marks, round_cells, slot, spiral)
from landmarks import (WATER, hash3, lantern, leaf_blob, leaves, limb, log, noise2, noise3, overgrow, rooted_tree, shrub, slab,  # noqa: E402
                       small_tree, stairs, vine, wall)
from sculpt import ball, box, rod, sculpt, tapered  # noqa: E402
from stationkit import AIR, DIRS, Template, st  # noqa: E402

OUT = Path("src/main/resources/data/projectzero/landmarks")
stationkit.PZ_PARTIAL |= {P + n for n in ("guardian_heart", "blight_bloom", "sun_orb", "sealed_blade", "unclaimed_blade", "gate_seed",
                                          "dominion_record", "moon_reflection", "burial_stone", "pond_lantern", "brand_lamp", "votive_lamp",
                                          "vigil_lamp", "lotus_pad", "flowering_lotus", "war_banner", "torn_standard")}
GRASS_ = st("grass_block", snowy="false")
FRINGE = st(P + "icicle_fringe")
HOLD, MANOR_LOOT, HERMIT_LOOT, OFFERING = P + "chests/dominion_hold", P + "chests/hollowpine", P + "chests/hermit_shelf", P + "chests/offerings"


def door(t, x, y, z, facing, kind="spruce", open_=False, hinge="left"):
    for q, half in enumerate(("lower", "upper")):
        t.set(x, y + q, z, st(kind + "_door", facing=facing, half=half, hinge=hinge, open=str(open_).lower(), powered="false"))


def snowy(t, tmp, seed, share=0.12, tone=P + "slate_roof_tile"):
    """Lays a roof drawn in `tmp` into t with old snow on it in patches, thick along the eaves."""
    for (x, y, z), s in tmp.c.items():
        open_top = tmp.get(x, y + 1, z) is None
        low = all(tmp.get(x + dx, y - 1, z + dz) is None for dx, dz in ((0, 0),)) and open_top
        cold = open_top and noise2(x, z, seed, 5) > (share - 0.5 if low else share)
        if s[0].endswith("stairs"):
            s = stairs("quartz" if cold else tone, dict(s[1])["facing"], dict(s[1])["half"])
        elif s[0].endswith("slab"):
            s = slab("quartz" if cold else tone, dict(s[1])["type"])
        elif cold:
            s = st("snow_block")
        t.set(x, y, z, s)


# ======================================================================== Hollowpine Manor (§32e)
def hollowpine_manor(seed=301):
    w, d = 54, 70
    t = Template("hollowpine_manor", w, d, -11, 46)
    t.keep_all = True
    rnd = random.Random(seed)
    pale = mottle(seed, (6, st("birch_planks")), (2, st("stripped_birch_wood", axis="y")), scale=4, stray=0.1)
    foot = mottle(seed + 1, (4, st("cobbled_deepslate")), (2, st("stone_bricks")), (1, st("mossy_cobblestone")), scale=3, stray=0.15)
    tiles = mottle(seed + 2, (4, st(P + "slate_roof_tiles")), (1, st("deepslate_tiles")), scale=3)
    T = P + "slate_roof_tile"
    post, bx, bz = log("spruce"), st("spruce_log", axis="x"), st("spruce_log", axis="z")
    boards = mottle(seed + 3, (5, st("spruce_planks")), (1, st("dark_oak_planks")), scale=3, stray=0.12)
    lit, dark = st("yellow_stained_glass_pane"), st("gray_stained_glass_pane")
    SNOW = st("snow", layers=1)

    def ground(x, z):
        v = noise2(x, z, seed + 5, 6)
        return st("snow_block") if v > -0.1 else st("podzol", snowy="true") if v > -0.45 else st("coarse_dirt")

    # the plot: snow over needles, a trodden way from the gate to the door
    for x in range(w):
        for z in range(d):
            if x in (0, w - 1) and hash3(x, z, seed) % 3 == 0:
                continue
            t.set(x, -1, z, ground(x, z))
            t.set(x, -2, z, st("dirt"))
            if noise2(x, z, seed + 6, 4) > 0.1:
                t.set(x, 0, z, st("snow", layers=1 + hash3(x, z) % 2))
    for z in range(0, 17):
        mx = 21 + int(round(1.6 * math.sin(z / 4)))
        for dx in range(-1, 2):
            if hash3(dx, z, seed) % 5:
                t.set(mx + dx, -1, z, st("gravel") if hash3(dx, z) % 2 else st("coarse_dirt"))
                t.set(mx + dx, 0, z, AIR)

    def storey(x0, z0, x1, z1, y, h, windows=True, glow=()):
        """One timber-framed storey: posts every four blocks, pale boards between, tall windows, a beam on top."""
        for x in range(x0, x1 + 1):
            for z in range(z0, z1 + 1):
                edge = x in (x0, x1) or z in (z0, z1)
                if not edge:
                    for q in range(h):
                        t.set(x, y + q, z, AIR)
                    continue
                along = x - x0 if z in (z0, z1) else z - z0
                n = (x1 - x0) if z in (z0, z1) else (z1 - z0)
                p = along % 4 == 0 or along == n
                for q in range(h):
                    s = post if p else bx if q == h - 1 and z in (z0, z1) else bz if q == h - 1 else None
                    if s is None and windows and along % 4 == 2 and 1 <= q <= 3 and h > 4:
                        roll = hash3(x, y, z, seed) % 10
                        s = lit if (x, z) in glow else dark if roll < 6 else AIR if roll < 8 else st("spruce_planks")
                    put(t, x, y + q, z, s if s else foot if q == 0 and y == 0 else pale)

    # ---- the cellar nobody shows you: a round of dark stone under the hall with the gate seed at its far end
    cx0, cx1, cz0, cz1 = 13, 27, 20, 32
    for x in range(cx0 - 1, cx1 + 2):
        for z in range(cz0 - 1, cz1 + 2):
            for y in range(-11, -1):
                out = x in (cx0 - 1, cx1 + 1) or z in (cz0 - 1, cz1 + 1) or y in (-11, -2)
                put(t, x, y, z, foot if out else AIR)
            for y in (-3,):
                if (x - cx0) % 5 == 2 and cz0 <= z <= cz1:
                    t.set(x, y, z, bz)
    for x in (cx0 + 2, cx1 - 2):
        for z in (cz0 + 2, cz1 - 2):
            t.box(x, -10, z, x, -4, z, st("polished_deepslate"))
    gx, gz = 20, 26
    for dx, dz, dd in disc(3.3):
        put(t, gx + dx, -11, gz + dz, st("polished_blackstone") if dd > 2.4 else st("sculk") if dd < 1.2 else st("cracked_deepslate_tiles"))
    t.set(gx, -10, gz, st(P + "gate_seed"))
    for a, b in ((-4, 0), (4, 0), (0, -4), (0, 4)):
        t.set(gx + a, -10, gz + b, candles(1 + (a + b) % 3))
    for x in range(cx0, cx0 + 4):
        t.set(x, -10, cz1, st("bookshelf") if x % 2 else st("barrel", facing="up", open="false"))
    chest(t, cx1, -10, cz1, "north", MANOR_LOOT)
    t.set(cx1 - 1, -10, cz1, st("lectern", facing="north", has_book="false", powered="false"))
    for x, y, z in ((cx0, -3, cz0), (cx1, -3, cz1), (cx1, -3, cz0), (cx1 - 1, -3, cz0)):
        t.set(x, y, z, st("cobweb"))

    # ---- the house: two storeys and a loft
    X0, X1, Z0, Z1 = 11, 33, 18, 34
    H1, H2 = 5, 5
    glow = {(X0 + 2, Z0), (X1, Z0 + 14), (X0, Z0 + 6)}
    storey(X0, Z0, X1, Z1, 0, H1, glow=glow)
    fill(t, X0, -1, Z0, X1, -1, Z1, boards)
    for x in range(X0, X1 + 1):
        for z in (Z0, Z1):
            put(t, x, -1, z, foot)
    fill(t, X0 + 1, H1, Z0 + 1, X1 - 1, H1, Z1 - 1, boards)
    storey(X0, Z0, X1, Z1, H1 + 1, H2, glow={(X0 + 10, Z1), (X1 - 6, Z0)})
    for x in range(X0, X1 + 1):
        for z in range(Z0, Z1 + 1):
            if x in (X0, X1) or z in (Z0, Z1):
                put(t, x, H1, z, bx if z in (Z0, Z1) else bz)
    TOP = H1 + 1 + H2
    fill(t, X0 + 1, TOP, Z0 + 1, X1 - 1, TOP, Z1 - 1, boards)
    tmp = Template("tmp", w, d, t.ymin, t.ymax)
    gable(tmp, X0, Z0, X1, Z1, TOP + 1, T, tiles, "x", 2, 1, None)
    for (x, y, z) in [c for c in tmp.c]:                       # the loft under it
        pass
    for x in (X0, X1):                                          # gable ends of pale boards with a round eye
        for k in range(0, 9):
            for z in range(Z0 + 1 + k, Z1 - k):
                for q in (0, 1):
                    put(t, x, TOP + 1 + k * 2 + q, z, pale)
        for dy, dz in ((5, 0), (6, 0), (6, 1), (6, -1), (7, 0)):
            t.set(x, TOP + dy, 26 + dz, dark if dz or dy != 6 else lit)
    for k in range(0, 9):
        for z in range(Z0 + 1 + k, Z1 - k):
            for x in range(X0 + 1, X1):
                for q in (0, 1):
                    t.set(x, TOP + 1 + k * 2 + q, z, AIR)
    snowy(t, tmp, seed + 8)

    # a front gable over the door, its own small balcony
    fx0, fx1 = 17, 25
    t.box(fx0, 0, 15, fx1, TOP + 1, Z0 - 1, AIR)
    for x in range(fx0, fx1 + 1):
        for z in range(15, Z0):
            t.set(x, -1, z, st("spruce_planks"))
            t.set(x, H1, z, st("spruce_planks"))
            if z == 15 or x in (fx0, fx1):
                t.set(x, H1 + 1, z, st("spruce_fence"))
    for x in (fx0, fx0 + 3, fx1 - 3, fx1):
        t.box(x, 0, 15, x, TOP, 15, post)
    for x in range(fx0, fx1 + 1):
        t.set(x, TOP, 15, bx)
        t.set(x, H1, 15, bx)
    tmp = Template("tmp", w, d, t.ymin, t.ymax)
    gable(tmp, fx0, 15, fx1, Z0 + 6, TOP + 1, T, tiles, "z", 2, 1, pale)
    main = {c for c in t.c}
    for c, s in list(tmp.c.items()):                            # only what stands proud of the big roof
        if c[2] > Z0 and t.get(*c) == AIR and t.get(c[0], c[1] + 2, c[2]) not in (AIR, None):
            del tmp.c[c]
    ends = {c: s for c, s in tmp.c.items() if s[0].startswith(("birch", "stripped"))}
    for c in ends:
        del tmp.c[c]
        if c[2] == 15:
            put(t, *c, pale)
    snowy(t, tmp, seed + 9)
    t.set(21, TOP + 4, 15, lit)
    t.set(21, TOP + 3, 15, lit)
    for x in range(20, 23):                                     # the front door, its steps and lamps
        for y in range(0, 3):
            t.set(x, y, Z0, AIR)
        t.set(x, -1, 14, stairs("spruce", "south"))
        t.set(x, 0, 14, AIR)
        t.set(x, H1 + 1, Z0, AIR if x == 21 else post)
        t.set(x, H1 + 2, Z0, AIR if x == 21 else post)
    door(t, 20, 0, Z0, "south", "dark_oak", True, "left")
    door(t, 22, 0, Z0, "south", "dark_oak", False, "right")
    door(t, 21, H1 + 1, Z0, "south", "spruce", False)
    t.set(19, H1 - 1, 16, lantern(True))
    t.set(23, H1 - 1, 16, st("chain", axis="y", waterlogged="false"))

    # ---- rooms downstairs: a library, the hall with its stair, a dining room
    for z in range(Z0 + 1, Z1):
        for y in range(0, H1):
            if z not in (24, 25) or y > 2:
                put(t, 17, y, z, pale if z % 4 else post)
                put(t, 27, y, z, pale if z % 4 else post)
    for y in range(6):                                          # the stair up along the back wall
        for z in (Z1 - 2, Z1 - 1):
            t.set(19 + y, y, z, stairs("spruce", "east"))
            for q in range(0, y):
                t.set(19 + y, q, z, st("spruce_planks"))
        for q in range(1, 5):
            for z in (Z1 - 2, Z1 - 1):
                t.set(19 + y, y + q, z, AIR) if y + q <= H1 + 3 else None
        t.set(19 + y, y + 1, Z1 - 3, st("spruce_fence"))
        t.set(19 + y, y, Z1 - 3, st("spruce_planks"))
    for x in range(20, 25):
        t.set(x, H1 + 1, Z1 - 3, st("spruce_fence"))
    for z in range(19, 32):                                     # a runner worn through to the boards
        for x in (21, 22):
            if hash3(x, z, seed + 3) % 4:
                t.set(x, 0, z, st("red_carpet") if z < Z1 - 3 else AIR)
    t.set(22, H1 - 1, 24, HANG)                                 # a chandelier hanging askew
    for a, b in ((0, 0), (1, 0), (-1, 0), (0, 1), (0, -1)):
        t.set(22 + a, H1 - 2, 24 + b, st("spruce_fence") if (a, b) == (0, 0) else candles(2))
        if (a, b) != (0, 0):
            t.set(22 + a, H1 - 2, 24 + b, st("lantern", hanging="false", waterlogged="false") if a == 1 else st("spruce_trapdoor", facing="north", half="bottom", open="false", powered="false", waterlogged="false"))
    for z in range(19, 34):                                     # the library: shelves on both long sides
        for y in range(0, 4):
            if z not in (20, 24, 28, 32) and hash3(z, y, seed) % 6:
                t.set(12, y, z, st("bookshelf") if hash3(z, y) % 5 else st("chiseled_bookshelf", facing="east", **{f"slot_{k}_occupied": k % 2 == 0 for k in range(6)}))
    for x in range(13, 16):                                     # one shelf stands out from the wall: behind it, the way down
        for y in range(0, 4):
            t.set(x, y, 30, st("bookshelf"))
    t.set(13, -1, 32, st("spruce_trapdoor", facing="south", half="top", open="false", powered="false", waterlogged="false"))
    for y in range(-10, -1):
        t.set(13, y, 32, st("ladder", facing="east", waterlogged="false"))
        put(t, 12, y, 32, foot)
    t.set(14, 0, 32, st("brown_carpet"))
    t.set(14, 0, 22, st("cartography_table"))
    t.set(15, 0, 22, stairs("spruce", "east"))
    t.box(30, 0, 22, 30, 0, 29, slab("spruce", "top"))          # the table still laid
    for z in (22, 24, 27, 29):
        t.set(30, 1, z, candles(1 + z % 3) if z % 3 else st("decorated_pot", facing="north", cracked="false", waterlogged="false"))
        t.set(29, 0, z, stairs("spruce", "west"))
        if z != 27:
            t.set(31, 0, z, stairs("spruce", "east"))
    fill(t, X1 - 1, 0, 24, X1, 0, 27, const(st("bricks")))      # the hearth and its chimney outside
    fill(t, X1, 0, 24, X1 + 1, TOP + 13, 27, mottle(seed + 11, (3, st("cobbled_deepslate")), (2, st("stone_bricks")), scale=3))
    fill(t, X1, 1, 25, X1, 2, 26, const(AIR))
    for z in (25, 26):
        t.set(X1, 0, z, st("campfire", facing="west", lit="false", signal_fire="false", waterlogged="false"))
        t.set(X1 + 1, TOP + 14, z, st("campfire", facing="west", lit="false", signal_fire="false", waterlogged="false"))
    # upstairs: a passage and three rooms
    y = H1 + 1
    for x in range(X0 + 1, X1):
        for q in range(0, H2 - 1):
            if x not in (14, 21, 29) or q > 1:
                put(t, x, y + q, 26, pale)
    for x in (18, 25):
        for z in range(Z0 + 1, 26):
            for q in range(0, H2 - 1):
                put(t, x, y + q, z, pale)
    for x in (14, 21, 29):
        door(t, x, y, 26, "north", "spruce", x != 21)
    for x, z, f in ((13, 20, "north"), (30, 20, "north")):

        t.set(x, y, z + 1, st("gray_bed", facing="north", part="foot", occupied="false"))
        t.set(x, y, z, st("gray_bed", facing="north", part="head", occupied="false"))
        t.set(x + 1, y, z, st("barrel", facing="up", open="false"))
        t.set(x + 1, y + 1, z, candles(1))
    t.set(20, y, 24, st("loom", facing="north"))
    t.set(23, y, 24, st("bookshelf"))
    chest(t, 31, y, 24, "north", MANOR_LOOT)
    for x in range(X0 + 1, X1):
        if hash3(x, seed) % 6 == 0 and t.get(x, y + H2 - 2, 32) == AIR:
            t.set(x, y + H2 - 1, 33 if t.get(x, y, 33) == AIR else 27, st("cobweb"))
    t.set(31, TOP, 32, st("spruce_trapdoor", facing="south", half="top", open="true", powered="false", waterlogged="false"))
    for q in range(y, TOP + 1):                                 # a ladder to the loft
        t.set(31, q, 33, st("ladder", facing="north", waterlogged="false"))
    t.set(31, TOP, 32, boards(31, TOP, 32))
    chest(t, 14, TOP + 1, 26, "east", MANOR_LOOT)
    for x, z in ((18, 23), (24, 28), (27, 24)):
        t.set(x, TOP + 1, z, st("barrel", facing="up", open="false") if x % 2 else st("hay_block", axis="x"))
    t.set(22, TOP + 14, 26, st("chain", axis="y", waterlogged="false"))
    t.set(22, TOP + 13, 26, lantern(True))

    # ---- the great tower at the corner, eight sided, with a spire drawn up to a needle
    def tower(cx, cz, r, top, spire, lamps, sq=0.74):
        for y in range(0, top + 1):
            ring = [(dx, dz, dd) for dx, dz, dd in disc(r, sq)]
            for dx, dz, dd in ring:
                x, z = cx + dx, cz + dz
                if dd <= r - 0.65:
                    if y == 0 or t.get(x, y, z) not in (None, AIR):
                        t.set(x, y, z, AIR)
                    t.set(x, y, z, AIR)
                    continue
                corner = abs(abs(dx) - abs(dz)) in (1, 2) and abs(dx) > 1 and abs(dz) > 1 and dd > r - 0.4 and hash3(abs(dx), abs(dz)) % 2
                m = foot if y < 2 else post if corner else bx if y % 6 == 5 and abs(dz) > abs(dx) else bz if y % 6 == 5 else pale
                put(t, x, y, z, m)
                if min(abs(dx), abs(dz)) == 0 and y % 6 in (2, 3) and y > 2:
                    t.set(x, y, z, lamps if hash3(y, dx, dz) % 3 == 0 else dark)
        for y in range(-1, top + 1, 6):
            for dx, dz, dd in disc(r - 1, sq):
                put(t, cx + dx, y, cz + dz, boards)
        tmp = Template("tmp", w, d, t.ymin, t.ymax)
        cap(tmp, cx, cz, r + 1.4, top + 1, cone(r + 1.4, spire, 1.25), tiles, slab(T), None, sq)
        snowy(t, tmp, seed + 13, 0.2)
        finial(t, cx, top + 1 + spire, cz, 2)
        for x, z in round_cells(cx, cz, r + 1.4, sq):
            if t.get(x, top, z) in (None, AIR) and hash3(x, z, seed) % 3:
                t.set(x, top, z, FRINGE)
    tower(36, 19, 4.2, 23, 17, lit)
    for y in range(0, 19):                                      # its ladder, floor to floor
        t.set(36, y, 22, st("ladder", facing="north", waterlogged="false"))
        if t.get(36, y, 23) in (None, AIR) or y % 6 in (2, 3):
            put(t, 36, y, 23, pale)
    for y in (0, 1, 2):                                         # through from the dining room and the east bedroom
        for z in (20, 21):
            for x in (32, 33, 34):
                if x > 32 or t.get(x, y, z) not in (None, AIR):
                    t.set(x, y, z, AIR)
    for y in (H1 + 1, H1 + 2):
        for x in (32, 33):
            t.set(x, y, 20, AIR)
    put(t, 33, H1, 20, boards)
    chest(t, 38, 18, 18, "west", MANOR_LOOT)
    t.set(35, 18, 17, st("lectern", facing="south", has_book="false", powered="false"))
    t.set(36, 18, 16, st("amethyst_cluster", facing="up", waterlogged="false"))

    # ---- the second, smaller tower behind, half its roof gone
    tower(12, 36, 3.2, 14, 12, dark)
    for (x, y, z), s in list(t.c.items()):
        if x < 12 and z > 35 and y > 13 and noise3(x, y, z, seed + 20, 3) > 0.42:
            t.set(x, y, z, AIR)
    for z in (33, 34):
        for y in (0, 1):
            t.set(12, y, z, AIR)
    for y in range(0, 12):
        t.set(14, y, 36, st("ladder", facing="west", waterlogged="false"))
        put(t, 15, y, 36, pale)
    t.set(10, 6, 36, st("skeleton_skull", powered="false", rotation=6))

    # ---- the greenhouse on the west side, glass fallen in and thorns grown out
    gx0, gx1, gz0, gz1 = 2, 9, 19, 30
    for x in range(gx0, gx1 + 1):
        for z in range(gz0, gz1 + 1):
            edge = x in (gx0, gx1) or z in (gz0, gz1)
            t.set(x, -1, z, st("cobbled_deepslate") if edge else st("podzol", snowy="false") if x not in (5, 6) else st("gravel"))
            rise = min(x - gx0, gx1 - x)
            for y in range(0, 5 + rise):
                rib = (z - gz0) % 4 == 0 or z == gz1
                shell = edge or y == 4 + rise
                gone = noise3(x, y, z, seed + 21, 3.2) > 0.55
                if not shell or (y > 4 + rise):
                    t.set(x, y, z, AIR)
                elif y == 0:
                    t.set(x, y, z, st("mossy_cobblestone_wall") if gone else st("cobbled_deepslate"))
                elif rib and not (gone and y > 5):
                    t.set(x, y, z, st("waxed_weathered_copper") if y < 7 else st("waxed_weathered_cut_copper"))
                else:
                    t.set(x, y, z, AIR if gone else st("light_blue_stained_glass" if y == 4 + rise else "light_blue_stained_glass_pane"))
    for x in (5, 6):
        for y in range(0, 3):
            t.set(x, y, gz0, AIR)
    for z in range(gz0 + 1, gz1):
        for x in (3, 4, 7, 8):
            v = hash3(x, z, seed + 22) % 9
            t.set(x, 0, z, st("sweet_berry_bush", age=3) if v < 3 else st("fern") if v < 5 else st("dead_bush") if v < 6 else AIR)
    leaf_blob(t, 8, 2, 28, 2.4, 1.2, ("spruce", "azalea"), rnd)
    t.set(3, 0, 29, st("composter", level=4))

    # ---- the graveyard behind, its fence leaning and gapped
    y0, y1, a0, a1 = 46, 64, 12, 40
    for x in range(a0, a1 + 1):
        for z in range(y0, y1 + 1):
            if x in (a0, a1) or z in (y0, y1):
                v = hash3(x, z, seed + 30) % 10
                if (x in (25, 26, 27) and z == y0) or v < 2:
                    continue
                along = x - a0 if z in (y0, y1) else z - y0
                t.set(x, 0, z, wall("cobbled_deepslate") if along % 5 == 0 else st("dark_oak_fence"))
                if along % 5 == 0:
                    t.set(x, 1, z, st("cobbled_deepslate_slab", type="bottom", waterlogged="false") if v % 2 else wall("cobbled_deepslate"))
    n = 0
    for z in (50, 55, 60):
        for x in range(a0 + 3, a1 - 1, 4):
            if x in (24, 25, 26, 27, 28) and z < 60:
                continue
            n += 1
            v = hash3(x, z, seed + 31) % 5
            t.set(x, 0, z, st(P + "burial_stone") if v < 3 else wall("mossy_stone_brick") if v == 3 else stairs("cobblestone", "south"))
            for q in (1, 2):
                t.set(x, -1, z - q, st("coarse_dirt"))
                t.set(x, 0, z - q, AIR if v else st("lily_of_the_valley"))
    t.box(25, 0, 59, 28, 3, 62, st("deepslate_bricks"))         # one family vault
    t.box(26, 0, 60, 27, 2, 61, AIR)
    t.box(26, 0, 59, 27, 1, 59, AIR)
    tmp = Template("tmp", w, d, t.ymin, t.ymax)
    gable(tmp, 25, 59, 28, 62, 4, T, tiles, "z", 1, 1, st("deepslate_bricks"))
    snowy(t, tmp, seed + 32)
    chest(t, 26, 0, 61, "north", MANOR_LOOT)
    t.set(27, 0, 61, candles(3))

    # broken yard fence and two dead pines
    for x in range(1, w - 1):
        if abs(x - 21) > 2 and noise2(x, 3, seed + 33, 4) > -0.25:
            t.set(x, 0, 2, st("spruce_fence") if x % 5 else log("spruce"))
    for x in (18, 24):
        t.box(x, 0, 2, x, 3, 2, log("spruce"))
        t.set(x, 4, 2, slab("spruce"))
    t.set(18, 5, 2, st("lantern", hanging="false", waterlogged="false"))
    for x, z, h in ((44, 8, 13), (6, 9, 9), (47, 46, 15), (4, 52, 12)):
        limb(t, (x, -1, z), (x + rnd.randint(-1, 1), h, z), log("spruce"))
        for k in range(4, h, 2):
            a = hash3(x, k) % 4
            dx, dz = list(DIRS.values())[a]
            for q in range(1, 3 + (h - k) // 4):
                t.set(x + dx * q, k, z + dz * q, st("spruce_log", axis="x" if dx else "z"))
    t.box(44, 0, 30, 46, 0, 33, st("spruce_log", axis="z"))     # firewood never burnt
    t.box(44, 1, 30, 45, 1, 33, st("spruce_log", axis="z"))
    # icicles under every eave
    for (x, y, z), s in list(t.c.items()):
        if y > 4 and s[0] in (T + "_stairs", "quartz_stairs") and t.get(x, y - 1, z) in (None, AIR) and hash3(x, y, z, seed) % 5 < 3:
            t.set(x, y - 1, z, FRINGE)
    return t


# ======================================================================== Cragperch towers (§28d)
CRAGS = {   # rock tones, footing, walls, frame, roof block and its stair set, shutters
    "cragperch_pine": (("stone", "andesite", "cobblestone"), "cobblestone", ("spruce_planks", "stripped_spruce_wood"), "dark_oak", (P + "shingle_roof_tiles", P + "shingle_roof_tile"), "spruce"),
    "cragperch_white": (("diorite", "calcite", "stone"), "stone_bricks", (P + "stucco", "white_terracotta"), "spruce", (P + "slate_roof_tiles", P + "slate_roof_tile"), "dark_oak"),
    "cragperch_red": (("tuff", "deepslate", "cobbled_deepslate"), "deepslate_bricks", ("mangrove_planks", "stripped_mangrove_wood"), "dark_oak", (P + "jade_roof_tiles", P + "jade_roof_tile"), "mangrove"),
}


def cragperch(tid, seed):
    """A tall house on its own crag: rock steps winding up, a stone footing, jettied floors, a garden on a ledge, chains."""
    rock_, foot_, (wa, wb), frame, (tile, T), shutter = CRAGS[tid]
    w = d = 38
    c = w // 2
    t = Template(tid, w, d, -8, 58)
    t.keep_all = True
    rnd = random.Random(seed)
    rock = mottle(seed, *((4 - i, st(r, axis="y") if r == "deepslate" else st(r)) for i, r in enumerate(rock_)), scale=5, stray=0.12)
    foot = mottle(seed + 1, (4, st(foot_)), (1, st("mossy_cobblestone")), scale=3)
    walls = mottle(seed + 2, (3, st(wa)), (1, st(wb, axis="y") if "stripped" in wb else st(wb)), scale=4)
    post, bx, bz = log(frame), log(frame, "x"), log(frame, "z")
    plank = st(frame + "_planks")
    BASE = 17                                                   # the top of the crag

    def crag(x, y, z):
        """How far inside the rock: a stack leaning a little, waisted under its head."""
        f = y / BASE
        lx, lz = c + 1.6 * math.sin(f * 2 + seed), c + 1.2 * math.sin(f * 1.7 + seed * 2)
        r = 12.6 - 5.2 * math.sin(max(0, min(1, f)) * math.pi * 0.86) + 1.6 * f
        a = math.atan2(z - lz, x - lx)
        r += 1.3 * math.sin(a * 3 + seed + f * 2) + 1.7 * (noise3(x, y * 0.6, z, seed + 3, 4) - 0.5) * 2
        return r - math.hypot(x - lx, z - lz)
    for x in range(w):
        for z in range(d):
            for y in range(-8, BASE):
                if crag(x, y, z) > 0:
                    put(t, x, y, z, rock)
    for dx, dz, dd in disc(9.4):
        put(t, c + dx, BASE - 1, c + dz, rock if dd > 8 else GRASS_)
        put(t, c + dx, BASE - 2, c + dz, rock)
    # steps cut round it, from the front: a ledge of slabs a block and a half wide
    turns, n = 1.2, 62
    for k in range(n * 6):
        f = k / (n * 6)
        a = -math.pi / 2 + f * math.tau * turns
        y = f * (BASE - 0.5)
        q = int(y * 2)
        for rr in (0.4, 1.0, 1.6, 2.2):
            yy = q // 2
            lx, lz = c + 1.6 * math.sin(yy / BASE * 2 + seed), c + 1.2 * math.sin(yy / BASE * 1.7 + seed * 2)
            r = 11.4 - 2.2 * f + rr
            x, z = int(round(lx + math.cos(a) * r)), int(round(lz + math.sin(a) * r))
            if not (0 <= x < w and 0 <= z < d):
                continue
            t.set(x, yy, z, slab("cobblestone" if foot_ == "cobblestone" else "stone_brick" if foot_ == "stone_bricks" else "deepslate_brick",
                                 "bottom" if q % 2 == 0 else "double"))
            for up in range(1, 4):
                t.set(x, yy + up, z, AIR)
            for q2 in range(1, 3):
                if t.get(x, yy - q2, z) in (None,) and yy - q2 >= 0:
                    put(t, x, yy - q2, z, rock)
    # the last steps break through onto the top
    a = -math.pi / 2 + math.tau * turns
    for r in range(3, 13):
        for off in (-1, 0, 1):
            x, z = int(round(c + math.cos(a) * r - math.sin(a) * off)), int(round(c + math.sin(a) * r + math.cos(a) * off))
            put(t, x, BASE - 1, z, st("gravel") if r < 9 else foot)
            for up in range(0, 4):
                t.set(x, BASE + up, z, AIR)

    # the house: a stone storey, then two timber ones, each jettied out over the one under it
    def floor_(h, y0, high, mat, frames, door_side=None):
        for x in range(c - h, c + h + 1):
            for z in range(c - h, c + h + 1):
                put(t, x, y0 - 1, z, plank)
                e = abs(x - c) == h or abs(z - c) == h
                along = x - c if abs(z - c) == h else z - c
                corner = abs(x - c) == h and abs(z - c) == h
                for y in range(y0, y0 + high):
                    if not e:
                        t.set(x, y, z, AIR)
                    elif frames and (corner or abs(along) == 2 and h > 4 and False):
                        t.set(x, y, z, post)
                    elif frames and y == y0 + high - 1:
                        t.set(x, y, z, bx if abs(z - c) == h else bz)
                    else:
                        put(t, x, y, z, mat)
        for s, f in ((-1, "north"), (1, "south")):
            for u in (-2, 2):                                   # windows with shutters
                for ax in (0, 1):
                    x, z = (c + u, c + s * h) if ax else (c + s * h, c + u)
                    face = ("north" if s < 0 else "south") if ax else ("west" if s < 0 else "east")
                    for y in (y0 + 1, y0 + 2):
                        t.set(x, y, z, st("yellow_stained_glass_pane") if hash3(x, y0, z, seed) % 3 else st("glass_pane"))
                    for v in (-1, 1):
                        a, b = (x + v, z + s) if ax else (x + s, z + v)
                        if t.get(a, y0 + 1, b) in (None, AIR) and frames and abs(u + v) > 1:
                            for y in (y0 + 1, y0 + 2):
                                t.set(a, y, b, st(shutter + "_trapdoor", facing=face, half="bottom", open="true", powered="false", waterlogged="false"))
        return y0 + high
    y1 = floor_(4, BASE, 5, foot, False)
    y2 = floor_(5, y1 + 1, 5, walls, True)
    y3 = floor_(6, y2 + 1, 5, walls, True)
    for y0, h in ((y1, 5), (y2, 6)):                            # brackets under each jetty
        for u in (-h + 1, 0, h - 1):
            for s in (-1, 1):
                t.set(c + u, y0 - 1, c + s * h, stairs(frame, "south" if s < 0 else "north", "top"))
                t.set(c + s * h, y0 - 1, c + u, stairs(frame, "east" if s < 0 else "west", "top"))
    tmp = Template("tmp", w, d, t.ymin, t.ymax)
    top = gable(tmp, c - 6, c - 6, c + 6, c + 6, y3, T, const(st(tile)), "x", 2, 1, walls)
    for k in range(0, 6):                                       # the loft stays open
        for x in range(c - 5, c + 6):
            for z in range(c - 5 + k, c + 6 - k):
                for q in (0, 1):
                    t.set(x, y3 + 1 + k * 2 + q, z, AIR) if k else t.set(x, y3 + q, z, AIR)
    for k, s in tmp.c.items():
        t.set(*k, s)
    for x in range(c - 5, c + 6):
        for z in range(c - 5, c + 6):
            t.set(x, y3 - 1, z, plank)
    for x, o in ((c - 6, -1), (c + 6, 1)):
        for q in (4, 5):
            t.set(x, y3 + q, c, st("yellow_stained_glass_pane"))
    # chimney up one side, smoking
    for y in range(BASE, top + 3):
        for z in (c + 1, c + 2):
            put(t, c + 7 if y > y1 else c + 6 if y > y1 - 2 else c + 5, y, z, foot)
            if y1 - 2 < y <= y2 + 1:
                put(t, c + 6, y, z, foot)
            if y <= y1:
                put(t, c + 6, y, z, foot)
                put(t, c + 7, y, z, foot)
    t.set(c + 7, top + 3, c + 1, st("campfire", facing="west", lit="true", signal_fire="false", waterlogged="false"))
    # the way in, on the side the path comes up
    dx, dz = math.cos(a), math.sin(a)
    side = ("east" if dx > 0 else "west") if abs(dx) > abs(dz) else ("south" if dz > 0 else "north")
    ox, oz = DIRS[side]
    X, Z = c + ox * 4, c + oz * 4
    door(t, X, BASE, Z, OPP[side], shutter)
    for up in range(0, 3):
        t.set(X + ox, BASE + up, Z + oz, AIR)
    t.set(X + ox, BASE - 1, Z + oz, st("gravel"))
    t.set(X + ox * 1 + (1 if oz else 0), BASE + 3, Z + oz + (1 if ox else 0), lantern(True))
    # inside: ladders in one corner, a hearth, the hermit's things
    for y in range(BASE, y3):
        t.set(c - 3, y, c - 3, st("ladder", facing="south", waterlogged="false"))
        put(t, c - 3, y, c - 4, foot if y < y1 else plank)
    t.set(c + 3, BASE, c + 2, st("campfire", facing="west", lit="true", signal_fire="false", waterlogged="false"))
    t.set(c + 3, BASE, c + 1, st("cauldron"))
    t.set(c - 3, BASE, c + 3, st("barrel", facing="up", open="false"))
    t.set(c - 2, BASE, c + 3, st("crafting_table"))
    t.set(c + 3, BASE, c - 3, st("bookshelf"))
    t.set(c + 3, BASE + 1, c - 3, st("bookshelf"))
    t.set(c, y1 - 1, c, lantern(True))
    t.set(c, BASE, c + 2, st("brown_carpet"))
    y = y1 + 1
    t.set(c + 3, y, c + 4, st("red_bed", facing="east", part="foot", occupied="false"))
    t.set(c + 4, y, c + 4, st("red_bed", facing="east", part="head", occupied="false"))
    t.set(c - 4, y, c + 4, st("bookshelf"))
    t.set(c - 4, y + 1, c + 4, st("bookshelf"))
    t.set(c - 4, y, c + 3, st("bookshelf"))
    t.set(c + 4, y, c - 4, st("brewing_stand", has_bottle_0="true", has_bottle_1="false", has_bottle_2="true"))
    y = y2 + 1
    t.set(c + 4, y, c, st("cartography_table"))
    t.set(c + 5, y, c, st("lectern", facing="west", has_book="false", powered="false"))
    chest(t, c + 5, y, c + 4, "west", HERMIT_LOOT)
    for u in (-3, 0, 3):
        t.set(c + u, y + 3, c + 4, lantern(True))
    t.add_mark("mobs", [c, BASE, c, P + "crag_hermit"])
    # the garden ledge: a shelf of earth held by a wall, on the far side from the door
    gx, gz = -ox, -oz
    for u in range(-4, 5):
        for v in range(5, 11):
            x, z = (c + gx * v + (u if gx == 0 else 0)), (c + gz * v + (u if gz == 0 else 0))
            if math.hypot(u, max(0, v - 6)) > 5.4:
                continue
            rim = v == 10 or math.hypot(u, max(0, v - 6)) > 4.4
            put(t, x, BASE - 3, z, rock)
            t.set(x, BASE - 2, z, st("dirt") if not rim else foot(x, BASE - 2, z))
            t.set(x, BASE - 1, z, foot(x, 0, z) if rim else GRASS_ if u % 2 else st("farmland", moisture=7))
            for up in range(0, 4):
                if v > 4:
                    t.set(x, BASE + up, z, AIR)
            if rim:
                t.set(x, BASE, z, st(frame + "_fence"))
            elif u % 2 == 0 and v > 5:
                t.set(x, BASE, z, st("carrots", age=7) if u % 4 else st("wheat", age=7))
            for q in range(4, 9):                               # corbels of rock under it
                if v < 11 - (q - 3) * 1.1:
                    put(t, x, BASE - q, z, rock)
    # chains from the house to the rock below
    for sx, sz in ((-1, -1), (1, -1), (1, 1), (-1, 1)):
        for y in range(BASE + 2, y2):
            q = c + sx * (6 + (y2 - y) // 4), c + sz * (6 + (y2 - y) // 4)
            if t.get(q[0], y, q[1]) in (None, AIR):
                t.set(q[0], y, q[1], HANG)
        for y in range(BASE - 6, BASE + 2):
            q = c + sx * 9, c + sz * 9
            if t.get(q[0], y, q[1]) is None:
                t.set(q[0], y, q[1], st("polished_blackstone") if y < BASE else HANG)
    for (x, y, z), s in list(t.c.items()):                      # moss and grass on the ledges of the crag
        if 0 <= y < BASE - 1 and s != AIR and "slab" not in s[0] and t.get(x, y + 1, z) is None and hash3(x, y, z) % 5 < 2:
            t.set(x, y, z, st("moss_block"))
            if hash3(x, z) % 3 == 0:
                t.set(x, y + 1, z, st("fern") if hash3(z, x) % 2 else st("moss_carpet"))
    return t


def cragperch_pine():
    return cragperch("cragperch_pine", 311)


def cragperch_white():
    return cragperch("cragperch_white", 312)


def cragperch_red():
    return cragperch("cragperch_red", 313)


# ======================================================================== the Upturned Palms (§28d)
def hand(t, at, facing, left, scale, mat, wobble=None, keep=None, curl=0.0):
    """An open stone hand rising from a cut wrist, its palm up and toward `facing`, fingers a little closed."""
    k = -1 if left else 1
    shapes = [(rod((0, 0, 1.2), (0, 3.2, 0.7), 1.35, 1.5), mat),                    # wrist
              (box((0, 4.9, 0.35), (2.05, 1.9, 0.85), 0.7), mat),                   # palm
              (ball((k * 1.3, 4.2, -0.35), (1.0, 1.3, 0.8)), mat)]                  # ball of the thumb
    for i, (x, n) in enumerate(((-1.55, 2.5), (-0.55, 3.1), (0.5, 3.2), (1.5, 2.8))):
        x *= -k
        base = (x, 6.5, 0.3)
        j1 = (x * 1.12, 6.5 + n * 0.5, 0.25 - 0.35 * curl)
        j2 = (x * 1.16, 6.5 + n * 0.82, -0.3 - 0.9 * curl)
        tip = (x * 1.12, 6.5 + n * (1.02 - 0.1 * curl), -1.0 - 1.4 * curl)
        shapes += [(rod(base, j1, 0.56, 0.5), mat), (rod(j1, j2, 0.5, 0.45), mat), (rod(j2, tip, 0.45, 0.34), mat)]
    shapes += [(rod((k * 1.7, 4.3, -0.1), (k * 2.75, 5.7, -0.6), 0.62, 0.52), mat), (rod((k * 2.75, 5.7, -0.6), (k * 2.7, 7.0, -1.15), 0.5, 0.36), mat)]
    return sculpt(t, at, shapes, (-4, 0, -3.5), (4, 11, 3), facing, scale, wobble, keep)


def upturned_palms(seed=321):
    w, d = 44, 84
    c = w // 2
    t = Template("upturned_palms", w, d, -8, 48)
    t.keep_all = True
    rnd = random.Random(seed)
    m = mottle(seed, (5, st("stone_bricks")), (3, st("mossy_stone_bricks")), (2, st("cracked_stone_bricks")), (1, st("andesite")), scale=4, stray=0.12)
    pale = mottle(seed + 1, (5, st("calcite")), (3, st("diorite")), (1, st("mossy_cobblestone")), scale=5, stray=0.05)
    pave = mottle(seed + 2, (4, st("stone_bricks")), (3, st("mossy_cobblestone")), (3, st("moss_block")), scale=3, stray=0.1)
    TOP = 11
    # the stair: three flights with landings, broken along its edges
    y, z = 0, 3
    prof = {}
    for flight in range(3):
        for _ in range(6):
            prof[z] = y                                         # tread height in half blocks
            prof[z + 1] = y + 1
            z += 2
            y += 2 if flight < 2 else 2
        for _ in range(4):
            prof[z] = y
            z += 1
    ends = z
    hz = ends + 13
    for z, q in prof.items():
        half = 5 + (z // 10 % 2)
        for x in range(c - half - 1, c + half + 2):
            u = abs(x - c)
            yy = q // 2
            gone = u >= half - 1 and noise2(x, z, seed + 3, 4) > 0.35
            for y in range(-3, yy):
                put(t, x, y, z, m)
            if gone:
                continue
            if u <= half - 1:
                if q % 2:
                    t.set(x, yy, z, slab("stone_brick" if hash3(x, z) % 3 else "mossy_stone_brick"))
                if yy > 0:
                    put(t, x, yy - 1, z, pave)
            else:
                for y in range(yy, yy + 2):
                    put(t, x, y, z, m)
                if (z + 2) % 8 == 0 and u == half + 1:
                    for y in range(yy + 2, yy + 5):
                        put(t, x, y, z, st("chiseled_stone_bricks") if y == yy + 4 else pale)
                    if hash3(x, z, seed) % 4:
                        t.set(x, yy + 5, z, st("lantern", hanging="false", waterlogged="false"))
    TOP = max(prof.values()) // 2
    for dx, dz, dd in disc(17):                                 # the terrace the hands stand on
        x, z = c + dx, hz + dz
        if not (0 <= x < w and 0 <= z < d):
            continue
        edge = noise2(x, z, seed + 5, 4) * 1.4 + 15.6
        if dd > edge:
            continue
        for y in range(-3, TOP):
            put(t, x, y, z, m if y > TOP - 3 or dd > edge - 1.4 else st("dirt"))
        put(t, x, TOP - 1, z, pave if dd > 3.4 else pale)
        if dd > edge - 1.1 and not (abs(dx) < 6 and dz < 0):
            put(t, x, TOP, z, m) if hash3(x, z, seed) % 4 else None
    for x, z, f in ring_marks(c, hz, 13, 12, 0.5):              # a broken ring of columns
        if abs(x - c) < 5 and z < hz:
            continue
        h = 3 + hash3(x, z, seed) % 10
        for y in range(TOP, TOP + h):
            put(t, x, y, z, pale)
        t.set(x, TOP + h, z, st("chiseled_stone_bricks") if h > 9 else slab("stone_brick"))
    S = 2.3
    moss = lambda x, y, z: pale(x, y, z) if noise3(x, y, z, seed + 8, 3) < 0.68 else st("mossy_cobblestone") if hash3(x, y, z) % 2 else st("moss_block")
    hand(t, (c - 6, TOP - 4, hz + 5), "north", True, S, moss, curl=0.8)
    hand(t, (c + 6, TOP - 4, hz + 5), "north", False, S, moss, curl=0.8, keep=lambda x, y, z: not (y > TOP + 14 and x > c + 7))
    # the orb on a small stem between them, a step up to it
    for dx, dz, dd in disc(2.3):
        t.set(c + dx, TOP, hz - 2 + dz, st("chiseled_stone_bricks") if dd < 1.2 else slab("stone_brick"))
    t.set(c, TOP + 1, hz - 2, wall("stone_brick"))
    t.set(c, TOP + 2, hz - 2, st(P + "sun_orb"))
    for x, z in ((c - 4, hz - 5), (c + 4, hz - 4), (c, hz - 8)):
        for y in range(TOP, TOP + 16):
            if t.get(x, y, z) in (None, AIR):
                t.set(x, y, z, st(SHAFT, facing="east"))
    chest(t, c, TOP, hz + 12, "north", OFFERING)
    # what has grown over it: trees with roots on the terrace, vines, ferns
    G = dict(trunk="oak", crown=("oak", "azalea"))
    solid = lambda x, y, z: t.get(x, y, z) not in (None, AIR) and "leaves" not in t.get(x, y, z)[0]
    clear = lambda x, z: abs(x - c) < 7 and z < hz + 9
    rooted_tree(t, c - 14, TOP, hz + 9, 13, G, rnd, solid, clear)
    rooted_tree(t, c + 14, TOP, hz - 7, 11, G, rnd, solid, clear)
    for x, z in ((3, 12), (w - 5, 22), (4, 30)):
        small_tree(t, x, 0, z, rnd, "oak", ("oak", "azalea"), h=5, r=3)
    creepers(t, seed + 9, ("stone_bricks", "mossy_stone_bricks", "cracked_stone_bricks", "calcite", "diorite"), 45, None, 7)
    for (x, y, z), s in list(t.c.items()):
        if s[0] in ("moss_block", "mossy_cobblestone") and t.get(x, y + 1, z) is None and hash3(x, y, z, seed) % 3 == 0:
            t.set(x, y + 1, z, st(("fern", "short_grass", "moss_carpet", "azure_bluet")[hash3(x, z) % 4]))
    return t


# ======================================================================== the Moon Gate pond (§28d)
def moon_gate(seed=331):
    w, d = 46, 48
    c = w // 2
    t = Template("moon_gate", w, d, -7, 26)
    t.keep_all = True
    rnd = random.Random(seed)
    tile = mottle(seed, (4, st(P + "jade_roof_tiles")), (2, st("mossy_stone_bricks")), scale=3)
    pale = mottle(seed + 1, (4, st("stone")), (3, st("andesite")), (1, st("mossy_cobblestone")), scale=3)
    gz = 27
    def pond(x, z):
        return 15 + 1.8 * noise2(x, z, seed + 2, 7) - math.hypot((x - c) * 0.86, (z - 25) * 0.98)
    for x in range(w):
        for z in range(d):
            p = pond(x, z)
            if p < -5.5 + noise2(x, z, seed + 3, 4):
                continue
            if p > 0:
                deep = -2 - int(min(3, p * 0.5))
                for y in range(-7, deep):
                    t.set(x, y, z, st("gravel"))
                for y in range(deep, 0):
                    t.set(x, y, z, WATER)
                if 2 < p and abs(x - c) > 5 and noise2(x, z, seed + 4, 3) > 0.25 and hash3(x, z) % 2:
                    t.set(x, 0, z, st("lily_pad"))
            else:
                for y in range(-7, -1):
                    t.set(x, y, z, st("dirt"))
                t.set(x, -1, z, st("moss_block") if noise2(x, z, seed + 5, 4) > 0 else st("grass_block", snowy="false"))
                if p > -1.2 and hash3(x, z, seed) % 3:
                    t.set(x, -1, z, pale(x, -1, z))
                    if hash3(z, x) % 4 == 0:
                        t.set(x, 0, z, slab("andesite"))
    # the way out to it: pale flat stones, a step apart
    for k, z in enumerate(range(9, gz - 4, 2)):
        x = c + int(round(1.4 * math.sin(k * 0.9)))
        for a in (0, 1):
            for b in (0, 1):
                put(t, x + a, -1, z + b, pale)
                for y in range(-6, -1):
                    if t.get(x + a, y, z + b) == WATER:
                        put(t, x + a, y, z + b, pale)
    # the gate: a full round of pale wood under a cap of green tile, standing in the water
    R, cy = 8.6, 7
    for dx in range(-11, 12):
        for dy in range(-9, 12):
            r = math.hypot(dx, dy)
            for k, z in enumerate((gz, gz + 1)):
                if R - 0.1 < r <= R + 1.6:
                    t.set(c + dx, cy + dy, z, st("stripped_birch_wood", axis="y") if r < R + 0.75 else st(P + "spirit_bamboo_planks"))
                elif r <= R - 0.1 and dy + cy >= 0:
                    t.set(c + dx, cy + dy, z, AIR)
    for s in (-1, 1):                                           # its feet, and walls stepping away on either side
        for k in range(0, 9):
            x = c + s * (10 + k)
            h = 6 - k // 2
            for y in range(-6, h):
                for z in (gz, gz + 1):
                    if t.get(x, y, z) in (None, AIR, WATER):
                        put(t, x, y, z, pale if y < 1 else st(P + "stucco"))
            for z, f in ((gz - 1, "south"), (gz + 2, "north")):
                t.set(x, h, z, stairs(P + "jade_roof_tile", f))
            for z in (gz, gz + 1):
                t.set(x, h, z, st(P + "jade_roof_tiles"))
                t.set(x, h + 1, z, slab(P + "jade_roof_tile"))
            if k in (3, 4) and h > 3:
                for z in (gz, gz + 1):
                    t.set(x, 2, z, st(P + "spirit_bamboo_fence"))
    for dx in range(-8, 9):                                     # a small roof riding the top of the round
        y = cy + 11 + (abs(dx) > 6)
        base = cy + 10
        for z, f in ((gz - 2, "south"), (gz + 3, "north")):
            t.set(c + dx, y - 1, z, stairs(P + "jade_roof_tile", f))
        for z, f in ((gz - 1, "south"), (gz + 2, "north")):
            t.set(c + dx, y, z, stairs(P + "jade_roof_tile", f))
            t.set(c + dx, y - 1, z, st(P + "jade_roof_tiles"))
        for z in (gz, gz + 1):
            t.set(c + dx, y, z, st(P + "jade_roof_tiles"))
            t.set(c + dx, y + 1, z, slab(P + "jade_roof_tile"))
            for q in range(base - 1, y):
                if math.hypot(dx, q - cy) > R + 1.6:
                    t.set(c + dx, q, z, st("stripped_birch_wood", axis="y"))
    for s in (-1, 1):
        t.set(c + s * 7, cy + 9, gz - 2, lantern(True))
        t.set(c + s * 9, cy + 11, gz, stairs(P + "jade_roof_tile", "west" if s > 0 else "east"))
        t.set(c + s * 9, cy + 11, gz + 1, stairs(P + "jade_roof_tile", "west" if s > 0 else "east"))
    # the water inside the round, where the moon comes to lie
    for x in range(c - 4, c + 5):
        for z in range(gz - 3, gz + 5):
            if t.get(x, 0, z) == st("lily_pad"):
                t.set(x, 0, z, AIR)
    t.set(c, 0, gz, st(P + "moon_reflection"))
    for x in range(c - 1, c + 2):                               # a sill a foot can find under the water
        for z in (gz - 1, gz, gz + 1):
            put(t, x, -2, z, pale)
    # stone lanterns, wisteria on frames, bamboo behind
    def stone_lantern(x, z):
        t.set(x, 0, z, wall("andesite"))
        t.set(x, 1, z, wall("andesite"))
        t.set(x, 2, z, st(P + "pond_lantern"))
    for x, z in ((c - 4, 8), (c + 5, 8), (c - 16, 20), (c + 16, 22), (c - 11, 38), (c + 12, 38)):
        for y in range(-6, 0):
            put(t, x, y, z, pale)
        for y in (0, 1):
            t.set(x, y, z, st("chiseled_stone_bricks") if y == 0 else wall("stone_brick"))
        t.set(x, 2, z, st(P + "pond_lantern"))
    for x, z in ((5, 14), (w - 6, 12), (6, 34), (w - 7, 34)):
        for k in range(8):
            t.set(x + (k > 4), k, z, log("cherry"))
        leaf_blob(t, x, 9, z, 3.6, 1.7, ("cherry",), rnd)
        for a in range(-4, 5):
            for b in range(-4, 5):                              # hanging clusters
                for y in range(11, 4, -1):
                    if t.get(x + a, y, z + b) == leaves("cherry") and t.get(x + a, y - 1, z + b) in (None, AIR):
                        for q in range(1, 1 + hash3(x + a, z + b) % 5):
                            if y - q > 1 and t.get(x + a, y - q, z + b) in (None, AIR):
                                t.set(x + a, y - q, z + b, leaves("cherry"))
                        break
    for k in range(70):
        x, z = rnd.randint(1, w - 2), rnd.randint(34, d - 2)
        if pond(x, z) < -1.5 and t.get(x, -1, z) and t.get(x, 0, z) in (None, AIR):
            for y in range(rnd.randint(8, 15)):
                t.set(x, y, z, st("bamboo", age=1, leaves="none" if y < 6 else "small" if y < 9 else "large", stage=0))
    return t


# ======================================================================== the Sleeper's Spring (§28c)
def sleepers_spring(seed=341):
    w, d = 56, 50
    c, cz = w // 2, d // 2 + 1
    t = Template("sleepers_spring", w, d, -9, 34)
    t.keep_all = True
    rnd = random.Random(seed)
    stone_ = mottle(seed, (4, st("mossy_cobblestone")), (3, st("stone")), (2, st("andesite")), (2, st("moss_block")), scale=3, stray=0.1)
    pale = mottle(seed + 1, (4, st("calcite")), (3, st("diorite")), (2, st("mossy_cobblestone")), scale=4, stray=0.06)
    def pool(x, z):
        return 1 - math.hypot((x - c) / 16.5, (z - cz) / 12.5) + 0.09 * noise2(x, z, seed + 2, 6)
    for x in range(w):
        for z in range(d):
            p = pool(x, z)
            if p < -0.62 + 0.1 * noise2(x, z, seed + 3, 3):
                continue
            if p > 0:
                deep = -1 - int(min(5, 1 + p * 11))
                for y in range(-9, deep):
                    t.set(x, y, z, st("stone") if y < deep - 1 else st("gravel") if hash3(x, z) % 3 else st("moss_block"))
                for y in range(deep, 0):
                    t.set(x, y, z, WATER)
                if p < 0.25 and hash3(x, z, seed) % 7 == 0:
                    t.set(x, 0, z, st("lily_pad"))
                elif deep < -2 and hash3(x, z, seed) % 5 == 0:
                    t.set(x, deep, z, st("seagrass"))
            else:
                for y in range(-9, -1):
                    t.set(x, y, z, st("dirt"))
                t.set(x, -1, z, st("moss_block") if noise2(x, z, seed + 4, 4) > -0.1 else st("grass_block", snowy="false"))
                if p > -0.08:
                    put(t, x, -1, z, stone_)
                    if hash3(x, z, seed + 5) % 6 == 0:
                        t.set(x, 0, z, slab("mossy_cobblestone"))
                elif hash3(x, z, seed + 6) % 4 == 0:
                    t.set(x, 0, z, st(("fern", "short_grass", "moss_carpet", "lily_of_the_valley", "azalea")[hash3(z, x) % 5]))
    for k, (x, z) in enumerate(((c - 1, cz - 14), (c + 1, cz - 11), (c - 1, cz - 9))):       # stepping stones in from the front
        for dx, dz, dd in disc(1.3):
            for y in range(-7, 0):
                put(t, x + dx, y, z + dz, stone_)
    t.set(c, -6, cz + 1, st(P + "guardian_heart", guardian="moss_shell_sleeper"))
    # the broken stone hand on the bank, half sunk, reaching for the water
    hand(t, (c + 19, -3, cz - 8), "west", False, 1.6, pale, curl=1.2, keep=lambda x, y, z: y > -1 and not (z < cz - 9 and y > 10))
    for x, z in ((c - 19, cz - 4), (c + 12, cz + 14), (c - 10, cz + 15)):                    # blight that crept in
        for dx, dz, dd in disc(2.6):
            if t.get(x + dx, -1, z + dz) not in (None, WATER) and hash3(x + dx, z + dz) % 5:
                t.set(x + dx, -1, z + dz, st("mycelium", snowy="false") if hash3(dx, dz) % 3 else st("podzol", snowy="false"))
                t.set(x + dx, 0, z + dz, AIR if dd < 1.5 or hash3(dx, dz, 3) % 3 else st("brown_mushroom"))
        t.set(x, -1, z, st("mycelium", snowy="false"))
        t.set(x, 0, z, st(P + "blight_bloom"))
    # old offerings where people used to kneel
    for dx in range(-3, 4):
        put(t, c + dx + 8, -1, cz - 15, stone_)
        t.set(c + dx + 8, 0, cz - 15, (candles(2), st("decorated_pot", facing="north", cracked="false", waterlogged="false"), AIR, st("flower_pot"),
                                      candles(4), AIR, st("potted_fern"))[dx + 3])
    chest(t, c + 8, 0, cz - 17, "south", OFFERING)
    G = dict(trunk="oak", crown=("oak", "azalea", "oak"))
    solid = lambda x, y, z: t.get(x, y, z) not in (None, AIR, WATER) and "leaves" not in t.get(x, y, z)[0]
    clear = lambda x, z: pool(x, z) > 0.12
    for x, z, h in ((7, 9, 17), (w - 9, d - 9, 19), (8, d - 10, 16), (w - 12, 6, 15)):
        rooted_tree(t, x, 0, z, h, G, rnd, solid, clear)
    for x, z in ((c - 4, cz + 3), (c + 6, cz - 2)):
        for y in range(1, 16):
            t.set(x, y, z, st(SHAFT, facing="east"))
    return t


# ======================================================================== the whale's grove (§28c)
def whale_grove(seed=351):
    w, d = 104, 104
    c = w // 2
    t = Template("whale_grove", w, d, -8, 52)
    t.keep_all = True
    rnd = random.Random(seed)
    m = mottle(seed, (4, st("stone_bricks")), (3, st("mossy_stone_bricks")), (3, st("mossy_cobblestone")), (1, st("tuff_bricks")), scale=4, stray=0.12)
    band = mottle(seed + 1, (3, st("chiseled_stone_bricks")), (2, st("mossy_stone_bricks")), scale=2)
    spots = []
    for k in range(400):                                        # sixteen or so pillars, never nearer than sixteen blocks
        x, z = rnd.randint(6, w - 7), rnd.randint(6, d - 7)
        if math.hypot(x - c, z - c - 26) < 17 or abs(x - c) < 7 and z < c or any(math.hypot(x - a, z - b) < 17 for a, b, _, _ in spots):
            continue
        spots.append((x, z, rnd.uniform(2.6, 4.3), rnd.randint(16, 44)))
    for x0, z0, r, h in spots:
        lean = rnd.uniform(-0.05, 0.05), rnd.uniform(-0.05, 0.05)
        for y in range(-8, h):
            rr = r + (1.3 if y < 2 else 0.7 if y < 3 else 0) + (0.8 if y % 14 == 13 else 0)
            for dx, dz, dd in disc(rr):
                x, z = int(round(x0 + lean[0] * y + dx)), int(round(z0 + lean[1] * y + dz))
                if y > h - 5 and noise3(x, y, z, seed + 3, 3) > 0.62 - (y - h + 5) * 0.09:
                    continue
                flute = dd > r - 0.65 and (int(math.atan2(dz, dx) * 5 / math.pi * 2) % 2 == 0) and 3 < y and y % 14 not in (12, 13, 0)
                put(t, x, y, z, st("cobblestone") if flute and hash3(x, y, z) % 4 == 0 else band if y % 14 in (13,) else m)
        for k in range(rnd.randint(1, 3)):                      # fallen pieces of it
            a = rnd.random() * math.tau
            x, z = x0 + math.cos(a) * (r + 5), z0 + math.sin(a) * (r + 5)
            if 4 < x < w - 5 and 4 < z < d - 5:
                sculpt(t, (int(x), 0, int(z)), [(rod((-2, 0.7, 0), (2, 0.9, 1), r * 0.55), m)], (-4, 0, -4), (4, 4, 4))
    creepers(t, seed + 5, ("stone_bricks", "mossy_stone_bricks", "mossy_cobblestone", "cobblestone", "tuff_bricks"), 60, None, 16)
    creepers(t, seed + 6, ("stone_bricks", "mossy_stone_bricks", "mossy_cobblestone"), 14, leaves("azalea"), 9)
    for x0, z0, r, h in spots:                                  # ivy heads on their tops
        for y in range(h, h - 8, -1):
            if t.get(x0, y, z0) not in (None, AIR):
                leaf_blob(t, x0, y + 1, z0, r * 0.8, 1.8, ("azalea", "flowering_azalea", "oak"), rnd)
                break
    # the hunters' camp in the largest clearing: a stockade of stakes, tents, a fire, and the calf in chains
    cz = c + 26
    for dx, dz, dd in disc(15):
        x, z = c + dx, cz + dz
        for y in range(-8, -1):
            t.set(x, y, z, st("dirt"))
        t.set(x, -1, z, st("coarse_dirt") if noise2(x, z, seed + 7, 4) > -0.1 or dd < 5 else st("grass_block", snowy="false"))
        for y in range(0, 14):
            t.set(x, y, z, AIR)
        if 13.6 < dd <= 14.6 and not (abs(dx) < 3 and dz < 0) and hash3(x, z, seed) % 9:
            for y in range(0, 3 + hash3(x, z) % 2):
                t.set(x, y, z, log("dark_oak") if hash3(z, x) % 3 else log("stripped_dark_oak"))
    for s in (-1, 1):
        for y in range(0, 6):
            t.set(c + s * 3, y, cz - 14, log("dark_oak"))
        t.set(c + s * 3, 6, cz - 14, st("lantern", hanging="false", waterlogged="false"))
    t.set(c, -1, cz + 3, st(P + "guardian_heart", guardian="lanternwhale"))
    for a, b in ((-7, -4), (7, -4), (-7, 10), (7, 10)):         # four iron stakes; the chains are drawn to the calf
        t.set(c + a, 0, cz + b, st("iron_block"))
        t.set(c + a, 1, cz + b, st(P + "calf_stake"))
    for x0, z0, col, f in ((c - 11, cz - 1, "gray", 1), (c + 11, cz + 1, "brown", -1)):       # tents
        for z in range(z0 - 3, z0 + 4):
            for k in range(3):
                t.set(x0 - 2 + k, k, z, st(col + "_wool"))
                t.set(x0 + 2 - k, k, z, st(col + "_wool"))
            if z == z0 + 3:
                t.set(x0, 0, z, st(col + "_wool"))
                t.set(x0, 1, z, st(col + "_wool"))
        t.set(x0, 0, z0 + 1, st(col + "_bed", facing="south", part="foot", occupied="false"))
        t.set(x0, 0, z0 + 2, st(col + "_bed", facing="south", part="head", occupied="false"))
    t.set(c - 6, 0, cz - 8, st("campfire", facing="north", lit="true", signal_fire="false", waterlogged="false"))
    for a, b in ((-2, 0), (2, 0), (0, -2)):
        t.set(c - 6 + a, 0, cz - 8 + b, st("spruce_log", axis="x" if b else "z"))
    chest(t, c + 9, 0, cz + 6, "west", OFFERING)
    t.set(c + 9, 0, cz + 7, st("barrel", facing="up", open="false"))
    for x, z in ((c - 4, cz - 10), (c + 5, cz - 9), (c + 8, cz + 3), (c - 9, cz + 5)):
        t.add_mark("mobs", [x, 0, z, P + "ashen_rogue"])
    # light coming down as if through water
    for k in range(26):
        x, z = rnd.randint(5, w - 6), rnd.randint(5, d - 6)
        if t.get(x, 0, z) is None:
            for y in range(1, rnd.randint(14, 26)):
                if t.get(x, y, z) is None:
                    t.set(x, y, z, st(SHAFT, facing="east"))
    return t


# ======================================================================== the White Causeway (§28c)
def white_causeway(seed=361):
    w, d = 34, 224
    c = w // 2
    t = Template("white_causeway", w, d, -46, 26)
    t.keep_all = True
    m = mottle(seed, (5, st("quartz_bricks")), (3, st("smooth_quartz")), (2, st("calcite")), scale=5, stray=0.06)
    vein = mottle(seed + 1, (5, st("smooth_quartz")), (2, st("calcite")), (1, st("diorite")), scale=3, stray=0.04)
    cloud = st("white_stained_glass")
    PZ = d - 17                                                 # the middle of the shrine platform
    piers = list(range(14, PZ - 14, 24))

    def deck(x, z):
        """0 off it, 1 rail, 2 floor."""
        u = abs(x - c)
        if z < PZ - 13:
            return 0 if u > 6 else 1 if u == 6 else 2
        r = math.hypot(x - c, z - PZ)
        return 0 if r > 15.4 else 1 if r > 14.3 and not (z < PZ and u < 6) else 2
    for z in range(d):
        for x in range(w):
            k = deck(x, z)
            if not k:
                continue
            for y in range(0, 12):
                t.set(x, y, z, AIR)
            put(t, x, -1, z, vein if k == 2 and (abs(x - c) in (0, 4) or (z % 8 == 0 and z < PZ - 13)) else m)
            put(t, x, -2, z, m)
            if k == 1:
                if z % 6 == 0 or z >= PZ - 13 and hash3(x, z) % 5 == 0:
                    t.set(x, 0, z, st("chiseled_quartz_block"))
                    t.set(x, 1, z, st("quartz_pillar", axis="y"))
                    t.set(x, 2, z, slab("quartz"))
                else:
                    t.set(x, 0, z, st("quartz_bricks"))
                    t.set(x, 1, z, slab("smooth_quartz"))
    for i, pz in enumerate(piers + [PZ]):                       # slim piers diving into the cloud, arches sprung between them
        for y in range(-46, -2):
            wide = 4.4 - 1.6 * min(1, (-2 - y) / 14) + (1.0 if -9 < y < -6 else 0)
            for dx, dz, dd in disc(wide if pz != PZ else wide * 1.9, 0.72):
                put(t, c + dx, y, pz + dz, m if y % 9 else st("chiseled_quartz_block"))
    for a, b in zip(piers, piers[1:] + [PZ]):
        half = (b - a) / 2
        for z in range(a, b + 1):
            drop = int(13 * (1 - math.sqrt(max(0, 1 - ((z - a - half) / half) ** 2))))
            for y in range(-3 - drop, -2):
                for x in range(c - 5, c + 6):
                    if y > -3 - drop + (0 if abs(x - c) > 3 else 0) or True:
                        if t.get(x, y, z) is None and (abs(x - c) > 3 or y > -5 - drop // 2):
                            put(t, x, y, z, m)
    # lamps on tall posts, two by two, and a gate at the start and before the shrine
    for z in range(10, PZ - 14, 24):
        for s in (-1, 1):
            for y in range(0, 6):
                t.set(c + s * 6, y, z, st("quartz_pillar", axis="y") if y else st("chiseled_quartz_block"))
            t.set(c + s * 6, 6, z, slab("quartz", "top"))
            t.set(c + s * 5, 6, z, slab("quartz", "top"))
            t.set(c + s * 5, 5, z, st(P + "hanji_lantern"))
    for z in (2, PZ - 14):
        for s in (-1, 1):
            t.box(c + s * 6, 0, z, c + s * 7 if z < 9 else c + s * 6, 11, z + 1, st("quartz_pillar", axis="y"))
        for x in range(c - 8, c + 9):
            up = 1 if abs(x - c) > 6 else 0
            for q in (0, 1):
                t.set(x, 11 + up, z + q, st("smooth_quartz"))
                t.set(x, 12 + up, z + q, slab(P + "slate_roof_tile") if abs(x - c) < 8 else slab("quartz"))
        for x in range(c - 6, c + 7):
            for q in (0, 1):
                t.set(x, 8, z + q, st("quartz_bricks"))
        t.set(c, 9, z, st("chiseled_quartz_block"))
        t.set(c, 10, z, st("chiseled_quartz_block"))
    # the shrine: an open round of eight columns under a low roof, a bowl in the middle for whatever comes
    for dx, dz, dd in disc(9.5):
        t.set(c + dx, 0, PZ + dz, slab("smooth_quartz") if dd > 8.4 else st("smooth_quartz"))
        put(t, c + dx, 0, PZ + dz, slab("smooth_quartz") if dd > 8.4 else vein)
    for x, z, f in ring_marks(c, PZ, 11.4, 8, 0.5):
        for y in range(0, 7 + hash3(x, z) % 3):
            t.set(x, y, z, st("quartz_pillar", axis="y"))
        t.set(x, 7 + hash3(x, z) % 3, z, st("lantern", hanging="false", waterlogged="false"))
    t.set(c, 1, PZ, st(P + "guardian_heart", guardian="hoarfang"))
    for x, z in ((c - 1, PZ + 7), (c + 1, PZ + 7)):
        t.set(x, 1, z, candles(4))
    chest(t, c, 1, PZ + 7, "north", OFFERING)
    for z in range(d):                                          # snow blown along the rails
        for x in range(c - 5, c + 6):
            if t.get(x, 0, z) == AIR and deck(x, z) == 2 and noise2(x, z, seed + 9, 5) + (abs(x - c) - 3) * 0.15 > 0.4:
                t.set(x, 0, z, st("snow", layers=1 + hash3(x, z) % 2))
    return t


# ======================================================================== the Chained Edge (§28d)
def chained_edge(seed=371):
    w, d, YMIN = 58, 98, -36
    c, cz = w // 2, 68
    t = Template("chained_edge", w, d, YMIN, 16)
    t.keep_all = True
    rnd = random.Random(seed)
    rock = mottle(seed, (5, st("deepslate", axis="y")), (3, st("tuff")), (2, st("cobbled_deepslate")), scale=5, stray=0.06)
    dress = mottle(seed + 1, (4, st("deepslate_bricks")), (2, st("cracked_deepslate_bricks")), (1, st("polished_deepslate")), scale=3, stray=0.08)
    robe = mottle(seed + 2, (4, st("polished_andesite")), (3, st("andesite")), (2, st("stone")), scale=4, stray=0.06)
    FLOOR = -30

    def cave(x, y, z):
        """> 0 inside the hollow."""
        k = 1 - math.hypot((x - c) / 23, (z - cz) / 23) + 0.16 * (noise3(x, y, z, seed + 3, 6) - 0.5)
        top = FLOOR + 21 * math.sqrt(max(0, min(1, k * 1.8))) + 2.5 * (noise3(x, 0, z, seed + 4, 3) - 0.5)
        return k > 0.04 and y < top
    for x in range(w):
        for z in range(d):
            if math.hypot(x - c, z - cz) > 28.5:
                continue
            for y in range(YMIN, -3):
                k = cave(x, y, z) and y >= FLOOR
                put(t, x, y, z, AIR if k else rock)
    # the pool in the middle and the ring of paving round it
    for dx, dz, dd in disc(19):
        x, z = c + dx, cz + dz
        if not cave(x, FLOOR, z):
            continue
        if dd < 9.2 + noise2(x, z, seed + 5, 4) * 0.8:
            for y in range(FLOOR - 4, FLOOR):
                t.set(x, y, z, WATER if y > FLOOR - 5 + (dd > 6) + (dd > 8) else rock(x, y, z))
        else:
            put(t, x, FLOOR - 1, z, dress if hash3(x, z, seed) % 6 else st("gravel"))
    for dx, dz, dd in disc(2.4):                                # the stone it is driven into
        for y in range(FLOOR - 5, FLOOR + (1 if dd < 1.3 else 0)):
            put(t, c + dx, y, cz + dz, st("polished_blackstone") if dd > 1.3 else st("gilded_blackstone"))
    t.set(c, FLOOR + 1, cz, st(P + "sealed_blade"))
    for k in range(5):                                          # five robed haulers, leaning back on their chains
        a = math.tau * (k + 0.5) / 5 - math.pi / 2
        dx, dz = math.cos(a), math.sin(a)
        x, z = c + int(round(dx * 13)), cz + int(round(dz * 13))
        f = max(DIRS, key=lambda n: -(DIRS[n][0] * dx + DIRS[n][1] * dz))
        lost = lambda X, Y, Z, k=k: k in (1, 3) and Y > FLOOR + 6 + k and noise3(X, Y, Z, seed + 11, 2.5) > 0.5
        shapes = [
            (ball((0, 7.4, -0.05), (0.62, 0.7, 0.42)), st("black_concrete")),               # nothing under the hood
            (ball((0, 7.35, 0.35), (0.98, 1.15, 1.0)), robe),
            (rod((0, 4.4, 0.7), (0, 6.7, 0.35), 1.45, 1.15), robe),
            (rod((-1.25, 6.0, 0.3), (-1.0, 4.8, -1.3), 0.62, 0.5), robe), (rod((1.25, 6.0, 0.3), (1.0, 4.6, -1.3), 0.62, 0.5), robe),
            (box((0, 4.7, -1.75), (1.1, 0.4, 0.4), 0.15), st("polished_blackstone")),       # fists round the chain's end
            (tapered((0, 0.7), (1.9, 1.7), (1.25, 1.2), 0, 4.8, 0.8), robe),
            (box((0, 0.3, 0.6), (2.3, 0.35, 2.1), 0.2), dress)]
        sculpt(t, (x, FLOOR, z), shapes, (-3, 0, -3), (3, 9, 3.5), f, 1.0, lost)
        t.add_mark("anchors", [x + DIRS[f][0] * 2, FLOOR + 5, z + DIRS[f][1] * 2])
    for y in range(FLOOR + 3, FLOOR + 22):                      # one beam from a crack above
        if t.get(c, y, cz) == AIR:
            t.set(c, y, cz, st(SHAFT, facing="east"))
    for x in range(w):                                          # stone teeth from the roof, lichen on the walls
        for z in range(d):
            for y in range(-6, FLOOR, -1):
                if t.get(x, y, z) == AIR and t.get(x, y + 1, z) not in (None, AIR):
                    if hash3(x, z, seed + 8) % 13 == 0:
                        n = 1 + hash3(z, x) % 4
                        for q in range(n):
                            t.set(x, y - q, z, st("pointed_dripstone", thickness="tip" if q == n - 1 else "frustum" if q == n - 2 else "middle" if q else "base",
                                                  vertical_direction="down", waterlogged="false"))
                    elif hash3(x, z, seed + 9) % 11 == 0:
                        t.set(x, y, z, st("glow_lichen", up="true", waterlogged="false"))
                    break
    # the graves above, and the stair behind the largest of them
    for x in range(w):
        for z in range(0, 30):
            p = 1 - math.hypot((x - c) / 26, (z - 15) / 15)
            if p > 0.02 + 0.08 * noise2(x, z, seed + 12, 4):
                t.set(x, -1, z, st("podzol", snowy="false") if noise2(x, z, seed + 13, 4) > 0 else st("coarse_dirt") if hash3(x, z) % 3 else st("grass_block", snowy="false"))
                t.set(x, -2, z, st("dirt"))
                for y in range(0, 10):
                    t.set(x, y, z, AIR)
    for x in range(c - 20, c + 21, 5):
        for z in (5, 10, 15, 20):
            if abs(x - c) < 5 or math.hypot((x - c) / 26, (z - 15) / 15) > 0.85:
                continue
            v = hash3(x, z, seed + 14) % 5
            t.set(x, 0, z, (st(P + "burial_stone"), wall("mossy_stone_brick"), wall("cobbled_deepslate"), st(P + "burial_stone"), slab("cobbled_deepslate"))[v])
            if v == 1:
                t.set(x, 1, z, wall("mossy_stone_brick"))
            t.set(x, -1, z - 1, st("coarse_dirt"))
            t.set(x, -1, z - 2, st("coarse_dirt") if v else st("soul_soil"))
    z0 = 14
    for x in range(c - 4, c + 5):                               # the old king's tomb: a stepped house with its door broken in
        for z in range(z0, z0 + 9):
            put(t, x, -1, z, dress)
            for y in range(0, 7):
                e = abs(x - c) == 4 or z in (z0, z0 + 8)
                put(t, x, y, z, dress if e or y > 4 else AIR)
            if abs(x - c) <= 3 and z0 < z < z0 + 8:
                put(t, x, 7, z, dress)
            if abs(x - c) <= 1 and z0 + 2 < z < z0 + 6:
                put(t, x, 8, z, st("chiseled_deepslate"))
    for x in range(c - 1, c + 2):
        for y in range(0, 3):
            t.set(x, y, z0, AIR)
    t.set(c + 1, 0, z0 - 1, slab("deepslate_brick"))
    t.set(c - 2, 0, z0 - 2, st("cobbled_deepslate"))
    for s in (-1, 1):
        t.set(c + s * 3, 0, z0 - 1, st("polished_deepslate"))
        t.set(c + s * 3, 1, z0 - 1, st("soul_lantern", hanging="false", waterlogged="false"))
    # its stair: down south out of the tomb, then along a passage into the cave
    y, z = -1, z0 + 2
    while y > FLOOR - 1:
        for dx in range(-3, 4):
            for q in range(-2, 8):
                yy = y + q
                if yy > -1 and z < z0 + 9 and q > 0:
                    continue
                if yy > -2 and z >= z0 + 8:
                    continue
                edge = abs(dx) == 3 or q <= 0 or q == 7
                if yy < -1 or (yy <= -1 and abs(dx) < 3 and q > 0) or q <= 0:
                    if YMIN <= yy:
                        if abs(dx) == 2 and 0 < q < 7:
                            put(t, c + dx, yy, z, dress)
                        elif edge:
                            if not (cave(c + dx, yy, z) and yy >= FLOOR and q > 0):
                                put(t, c + dx, yy, z, dress if abs(dx) < 3 else rock)
                        else:
                            t.set(c + dx, yy, z, AIR)
        for dx in (-1, 0, 1):
            t.set(c + dx, y, z, stairs("deepslate_brick", "north"))
        if (z - z0) % 7 == 3 and y < -5:
            t.set(c - 2, y + 4, z, st("soul_lantern", hanging="false", waterlogged="false"))
            t.set(c - 2, y + 5, z, AIR)
        y -= 1
        z += 1
    for zz in range(z - 2, cz - 16):
        for dx in (-1, 0, 1):
            put(t, c + dx, FLOOR - 1, zz, dress)
            for q in range(0, 5):
                t.set(c + dx, FLOOR + q, zz, AIR)
    chest(t, c - 9, FLOOR, cz + 13, "north", OFFERING)
    put(t, c - 9, FLOOR - 1, cz + 13, dress)
    for x, z, h in ((6, 8, 9), (w - 8, 18, 11), (10, 24, 7)):   # dead trees over the graves
        limb(t, (x, -1, z), (x + rnd.randint(-2, 2), h, z + rnd.randint(-1, 1)), st("dark_oak_wood", axis="y"))
        for q in range(4):
            a = rnd.random() * math.tau
            limb(t, (x, h - 2 - q, z), (int(x + math.cos(a) * 4), h + 1 - q, int(z + math.sin(a) * 4)), st("dark_oak_wood", axis="y"))
    return t


# ======================================================================== the Spirewreck (§28b)
def spirewreck(seed=381):
    w, d = 116, 130
    c = w // 2
    t = Template("spirewreck", w, d, -8, 82)
    t.keep_all = True
    rnd = random.Random(seed)
    m = mottle(seed, (5, st("tuff_bricks")), (3, st("polished_tuff")), (2, st("stone_bricks")), (1, st("cracked_stone_bricks")), scale=5, stray=0.1)
    trim = mottle(seed + 1, (3, st("polished_andesite")), (1, st("chiseled_tuff_bricks")), scale=2)
    pale = mottle(seed + 2, (5, st("smooth_stone")), (3, st("polished_diorite")), (2, st("andesite")), scale=4, stray=0.08)
    slate = mottle(seed + 3, (4, st(P + "slate_roof_tiles")), (1, st("deepslate_tiles")), scale=3)
    dark, GOLD = st("deepslate_tiles"), st("gold_block")
    UP, Z0, Z1 = 12, 62, 86                                     # the stair's height and where it starts and ends

    # ---- the plaza: a great worn round of paving, weeds in the joints, a gold line half robbed out
    pz = 34
    for x in range(w):
        for z in range(0, Z1 + 44):
            r = math.hypot(x - c, (z - pz) * (1.0 if z > pz else 1.35))
            if z >= Z0:
                r = min(r, abs(x - c) * 1.15 + 8)
            lim = 47 + 2.2 * noise2(x, z, seed + 4, 6)
            if r > lim + 6 or z >= d:
                continue
            for y in range(-8, -1):
                t.set(x, y, z, st("stone") if y < -2 else st("dirt"))
            v = noise2(x, z, seed + 5, 5)
            if r > lim:
                t.set(x, -1, z, st("grass_block", snowy="false") if v > -0.2 else st("coarse_dirt"))
                continue
            ring = int(r) in (16, 30)
            t.set(x, -1, z, (GOLD if hash3(x, z, seed) % 7 == 0 else trim(x, -1, z)) if ring else st("grass_block", snowy="false") if v > 0.62
                  else st("cobblestone") if v < -0.6 else pale(x, -1, z))
            if v > 0.62 and hash3(x, z) % 2:
                t.set(x, 0, z, st("short_grass") if hash3(z, x) % 4 else st("poppy"))

    # ---- a spire: eight sided, tiers of slots and gables, snapped or leaning
    def spire(x0, z0, r, h, lean=(0, 0), snap=None, foot=0):
        body = int(h * 0.5)
        for y in range(foot - 6 if foot == 0 else foot, foot + h):
            rel = y - foot
            if snap and rel > snap + 3 * noise2(x0 + rel, z0, seed + 6, 2):
                break
            cx, cz2 = x0 + lean[0] * rel, z0 + lean[1] * rel
            rr = r if rel < body else max(0.4, r * (1 - (rel - body) / (h - body)) ** 0.85)
            rr += 1 if rel < 2 else 0.8 if rel % 11 == 10 and rel < body else 0
            for dx, dz, dd in disc(rr, 0.72):
                x, z = int(round(cx + dx)), int(round(cz2 + dz))
                shell = dd > rr - 1.4
                if snap and rel > snap - 5 and noise3(x, y, z, seed + 7, 2.6) > 0.72 - (rel - snap + 5) * 0.06:
                    continue
                if not shell and rel < body:
                    if rel >= 0:
                        t.set(x, y, z, AIR if rel % 11 != 10 else m(x, y, z))
                    continue
                axis = min(abs(dx), abs(dz))
                s = slate(x, y, z) if rel >= body else trim(x, y, z) if rel % 11 in (9, 10) else m(x, y, z)
                if rel < body and rel % 11 in (3, 4, 5, 6) and axis == 0 and dd > rr - 0.7:
                    s = AIR if rel < 11 or hash3(x0, y, z0) % 3 else dark
                put(t, x, y, z, s)
            if rel == body:                                     # little pinnacles round the foot of the cone
                for x, z, f in ring_marks(round(cx), round(cz2), r + 0.3, 8, 0.5):
                    for q in range(0, 4):
                        put(t, x, y + q, z, trim if q < 3 else wall("andesite"))
        else:
            tx, tz = int(round(x0 + lean[0] * h)), int(round(z0 + lean[1] * h))
            t.set(tx, foot + h - 1, tz, GOLD)
            finial(t, tx, foot + h, tz, 3)
        for dz in (0, 1):                                       # a way in at the foot, toward the plaza
            for dx in (-1, 0, 1):
                for y in range(foot, foot + 3):
                    x, z = x0 + (dx if abs(x0 - c) < 14 else 0), z0
                    ex = 1 if x0 < c else -1
                    for k in range(int(r) - 1, int(r) + 2):
                        t.set(x0 + ex * k, y, z0 + dx, AIR)
    spots = ((17, 20, 5, 46, (0.05, 0.02), None), (w - 17, 14, 5, 50, (-0.03, 0.07), None), (10, 50, 5.4, 58, (0, 0), 27),
             (w - 11, 48, 5.4, 60, (-0.09, -0.02), None), (c - 34, 80, 4.6, 52, (0.02, -0.04), None), (c + 35, 84, 4.6, 52, (0, 0), 22))
    for x, z, r, h, lean, snap in spots:
        spire(x, z, r, h, lean, snap)
        t.add_mark("perches", [int(x + lean[0] * (snap or h)), int((snap or h)), int(z + lean[1] * (snap or h))])
    # the snapped tops, where they came down
    sculpt(t, (22, 0, 62), [(rod((0, 1.5, 0), (13, 1.2, -9), 4.2, 0.6), slate), (rod((-1.5, 1.6, 1), (0, 1.5, 0), 4.8, 4.6), m)], (-7, -1, -12), (15, 8, 7), "north", 1.0,
           lambda x, y, z: y < 0 or noise3(x, y, z, seed + 8, 3) > 0.66)
    sculpt(t, (w - 28, 0, 70), [(rod((0, 1.2, 0), (-4, 1.0, -15), 3.8, 0.5), slate)], (-10, -1, -18), (6, 7, 5), "north", 1.0,
           lambda x, y, z: y < 0 or noise3(x, y, z, seed + 9, 3) > 0.66)
    # broken houses between the spires: two walls and a gable each
    for x0, z0, a, b, h in ((26, 6, 9, 7, 9), (w - 40, 4, 10, 7, 11), (4, 32, 7, 9, 8), (w - 12, 29, 7, 10, 10), (3, 66, 9, 8, 9), (w - 13, 66, 8, 9, 8)):
        for x in range(x0, min(w - 1, x0 + a) + 1):
            for z in range(z0, z0 + b + 1):
                e = x in (x0, x0 + a) or z in (z0, z0 + b)
                for y in range(-4, 0):
                    put(t, x, y, z, m if e else st("dirt"))
                put(t, x, -1, z, m if e else st("cobblestone") if hash3(x, z) % 2 else st("coarse_dirt"))
                top = h * (0.35 + 0.9 * noise3(x, 3, z, seed + 10, 5)) if e else -1
                for y in range(0, int(top)):
                    hole = 2 <= y <= 4 and ((x - x0) % 4 == 2 if z in (z0, z0 + b) else (z - z0) % 4 == 2)
                    t.set(x, y, z, AIR if hole else m(x, y, z))

    # ---- the stair, thirty wide, plates of it already slipping
    for z in range(Z0, d):
        q = min(UP * 2, z - Z0 + 1)
        yy = q // 2
        for x in range(c - 17, c + 18):
            u = abs(x - c)
            if z > Z1 + 1 and u > 16:
                continue
            for y in range(-4, yy):
                put(t, x, y, z, pale if y == yy - 1 and u < 15 else m)
            if u >= 16 and z <= Z1:                             # flanking walls with lamp posts
                for y in range(yy, yy + 2):
                    put(t, x, y, z, trim if y == yy + 1 else m)
                if (z - Z0) % 8 == 3 and u == 16:
                    for y in range(yy + 2, yy + 5):
                        t.set(x, y, z, wall("andesite"))
                    t.set(x, yy + 5, z, st("lantern", hanging="false", waterlogged="false") if hash3(x, z, seed) % 3 else AIR)
            elif q % 2 and q < UP * 2:
                t.set(x, yy, z, slab("smooth_stone") if hash3(x, z, seed) % 4 else slab("andesite"))
    # the blade in its top step
    for dx, dz, dd in disc(2.4):
        t.set(c + dx, UP - 1, Z1 + 1 + dz, st("chiseled_tuff_bricks") if dd > 1.6 else GOLD if dd < 0.5 else st("polished_diorite"))
    t.set(c, UP, Z1 + 1, st(P + "unclaimed_blade"))
    t.set(c, UP - 3, Z1 + 1, st(P + "lair_heart"))
    t.markers["lair"] = {"pos": [c, UP - 3, Z1 + 1], "lord": P + "aurieth", "rank": "S", "radius": 58}

    # ---- the cathedral: a front of three doors between two towers, the nave open to the sky behind
    F = Z1 + 8
    for x in range(c - 20, c + 21):
        for z in range(Z1 + 2, d):
            u = abs(x - c)
            for y in range(-6, UP):
                if t.get(x, y, z) is None:
                    put(t, x, y, z, m)
            put(t, x, UP - 1, z, pale if u < 14 else m)
            if u < 3 and z > F:
                t.set(x, UP - 1, z, trim(x, 0, z))
    for x in range(c - 13, c + 14):
        u = abs(x - c)
        top = UP + 30 + int((13 - u) * 1.3)
        for z in range(F, F + 3):
            for y in range(UP, top):
                if y > UP + 24 and noise3(x, y, z, seed + 12, 4) > 0.7 and x > c + 3:
                    continue
                put(t, x, y, z, trim if (y - UP) in (13, 14, 28) and z == F else m)
    for q in range(3):
        arch(t, F + q, "x", c, UP, 4 - q if q < 2 else 3, 7, 1, None, True)
        for s in (-1, 1):
            arch(t, F + q, "x", c + s * 9, UP, 2, 5, 1, None, True)
    for dx, dz, dd in disc(6.4):                                # the great rose, a third of its glass left
        x, y = c + dx, UP + 21 + dz
        for z in range(F, F + 3):
            t.set(x, y, z, AIR)
        spoke = min(abs(dx), abs(dz)) == 0 or abs(abs(dx) - abs(dz)) == 0 or abs(dd - 3.4) < 0.5 or dd > 5.8
        if spoke and hash3(dx, dz, seed) % 7:
            t.set(x, y, F + 1, trim(x, y, F) if dd > 5.8 or dd < 4 else wall("andesite"))
        elif noise2(x, y, seed + 13, 4) > 0.1:
            t.set(x, y, F + 1, st(("yellow", "orange", "light_blue", "white")[(int(math.atan2(dz, dx) * 4 / math.pi) + 8) % 4] + "_stained_glass"))
    spire(c - 17, F + 3, 5, 68, (0, 0), None, UP)
    spire(c + 17, F + 3, 5, 66, (0, 0), 40, UP)
    for s in (-1, 1):                                           # the nave: two walls falling away to nothing, piers, one row of arches
        for z in range(F + 3, d - 2):
            fall = 24 - (z - F) * (0.35 if s < 0 else 0.75) + 5 * noise2(z, s, seed + 14, 5)
            bay = (z - F) % 7
            for y in range(UP, UP + max(2, int(fall))):
                win = bay in (2, 3, 4) and UP + 4 <= y <= UP + 15 - abs(bay - 3) * 2
                t.set(c + s * 14, y, z, AIR if win else m(c, y, z))
                if bay == 0:
                    put(t, c + s * 15, y, z, m) if y < UP + fall - 4 else None
            if bay == 0 and z > F + 5:
                n = 15 if hash3(z, s, seed) % 3 else 5
                for y in range(UP, UP + n):
                    for a, b in ((0, 0), (1, 0), (0, 1), (1, 1)):
                        put(t, c + s * 8 + a - (s > 0), y, z + b, trim if y in (UP, UP + n - 1) else pale)
                if n == 15:
                    for k in range(0, 8):
                        yy = UP + 15 + int(math.sqrt(max(0, 64 - (8 - k) ** 2)) * 0.7)
                        if hash3(k, z, s) % 9:
                            put(t, c + s * (8 - k), yy, z, trim)
                            put(t, c + s * (8 - k), yy + 1, z, m)
    for z in range(F + 6, d - 8, 3):                            # benches, turned about
        for s in (-1, 1):
            for k in range(3, 7):
                if hash3(z, k, s) % 3 and t.get(c + s * k, UP, z) in (None, AIR):
                    t.set(c + s * k, UP, z, stairs("dark_oak", "south"))
    for x in range(c - 5, c + 6):                               # the altar end, a chest behind it
        t.set(x, UP, d - 5, trim(x, 0, 0))
        if abs(x - c) < 3:
            t.set(x, UP + 1, d - 5, slab("smooth_stone") if x != c else candles(4))
    chest(t, c, UP, d - 3, "south", OFFERING)
    chest(t, c - 11, UP, F + 6, "east", OFFERING)
    for x, z in ((c - 3, Z1 - 4), (c + 5, Z1 + 1), (c, F + 14), (c - 6, F + 20)):       # gold dust falls through these
        for y in range(UP - 2, UP + 26):
            if t.get(x, y, z) in (None, AIR):
                t.set(x, y, z, st(SHAFT, facing="east"))
    overgrow(t, seed + 15, ("tuff_bricks", "polished_tuff", "stone_bricks", "cracked_stone_bricks"))
    return t


BUILDERS = {f.__name__: f for f in (hollowpine_manor, cragperch_pine, cragperch_white, cragperch_red, upturned_palms, moon_gate, sleepers_spring,
                                    whale_grove, white_causeway, chained_edge, spirewreck)} | dominion.BUILDERS
SNOW = [V + "snowy_taiga", V + "grove"] + [P + b for b in ("palefir_wilds", "frostpine_heights", "pinefell", "stillsnow_plateau", "white_reach")]
CRAG_LAND = ([V + b for b in ("windswept_hills", "windswept_gravelly_hills", "windswept_forest", "stony_peaks", "meadow")]
             + [P + b for b in ("greywind_heights", "heather_moor", "basalt_shore", "mistpine_slopes", "prayer_steppe", "cloud_columns", "greyfell", "ling_moor", "greenholm")])
PLACES = dominion.PLACES | {
    "hollowpine_manor": (SNOW, dict(base="median", max_relief=16, blend=12), 40, 16),
    "cragperch": (CRAG_LAND, dict(templates=list(CRAGS), base="median", max_relief=20, blend=6), 34, 14),
    "upturned_palms": ([P + "elderwood"], dict(base="median", max_relief=18, blend=8), 24, 8),
    "moon_gate": ([P + "spirit_bamboo"], dict(base="low", max_relief=14, blend=8), 20, 7),
    "sleepers_spring": ([P + "cloud_forest"], dict(base="low", max_relief=18, blend=10), 20, 7),
    "whale_grove": ([P + "drowned_grove"], dict(site="water", max_relief=24, water_share=80), 12, 4),
    "white_causeway": ([P + "cloud_sea_peaks", P + "mistpine_slopes", P + "cloud_columns", P + "stillsnow_plateau"], dict(site="causeway", min_y=218), 6, 2),
    "chained_edge": ([V + b for b in ("dark_forest", "taiga", "old_growth_pine_taiga", "old_growth_spruce_taiga", "forest")] + [P + b for b in ("mana_wastes", "bloodmoon_steppe")],
                     dict(base="median", max_relief=12, blend=8), 44, 18),
    "spirewreck": ([P + b for b in ("basalt_shore", "emerald_downs", "heather_moor", "greywind_heights", "blossom_vale")], dict(base="median", max_relief=26, blend=12), 40, 16),
}


def write_loot():
    """What is left in these places: a house's drawers, a hermit's shelf, offerings, the Dominion's stores."""
    import json

    def e(item, weight, lo=1, hi=1):
        return {"type": "minecraft:item", "name": item if ":" in item else V + item, "weight": weight,
                "functions": [{"function": "minecraft:set_count", "count": {"type": "minecraft:uniform", "min": lo, "max": hi}}]}
    tables = {
        "hollowpine": ([e("book", 9, 1, 4), e("candle", 9, 1, 5), e("string", 6, 1, 5), e("bread", 5, 1, 3), e("gold_nugget", 8, 3, 12), e("iron_ingot", 7, 1, 5),
                        e("clock", 2), e("name_tag", 3), e("music_disc_ward", 1), e("glass_bottle", 5, 1, 4)],
                       [e("golden_apple", 5), e("experience_bottle", 8, 2, 7), e(P + "mana_crystal", 9, 1, 4), e("diamond", 4, 1, 3), e("ender_pearl", 5, 1, 3)]),
        "hermit_shelf": ([e("map", 6, 1, 2), e("honey_bottle", 6, 1, 3), e("glow_berries", 6, 2, 6), e("leather", 6, 1, 4), e("arrow", 8, 4, 16), e("carrot", 7, 2, 6),
                          e("paper", 7, 2, 7)],
                         [e("spyglass", 5), e("experience_bottle", 7, 1, 4), e(P + "mana_crystal", 8, 1, 2), e("saddle", 3)]),
        "offerings": ([e("candle", 9, 1, 5), e("emerald", 8, 1, 5), e("gold_ingot", 8, 1, 4), e("lapis_lazuli", 7, 3, 9), e("amethyst_shard", 7, 1, 6), e("honeycomb", 5, 1, 4)],
                      [e("golden_apple", 7), e("diamond", 7, 1, 3), e("experience_bottle", 8, 3, 8), e(P + "mana_crystal", 9, 2, 4), e("totem_of_undying", 1)]),
        "dominion_hold": ([e("copper_ingot", 10, 4, 16), e("iron_ingot", 9, 3, 9), e("gold_ingot", 8, 2, 6), e("redstone", 8, 4, 14), e("paper", 5, 2, 6),
                           e("chiseled_tuff", 4, 2, 8)],
                          [e("diamond", 8, 2, 5), e("golden_apple", 6, 1, 2), e(P + "mana_crystal", 9, 2, 5), e("experience_bottle", 8, 4, 10), e(P + "legion_core", 6),
                           e("ancient_debris", 2)]),
    }
    for name, (common, rare) in tables.items():
        table = {"type": "minecraft:chest", "pools": [{"rolls": {"type": "minecraft:uniform", "min": 4, "max": 7}, "entries": common}, {"rolls": 1, "entries": rare}]}
        (OUT.parent / f"loot_table/chests/{name}.json").write_text(json.dumps(table, indent=2) + "\n")


def main():
    only = [a for a in sys.argv[1:] if a in BUILDERS]
    for tid, fn in BUILDERS.items():
        if only and tid not in only:
            continue
        t = fn()
        for one in (t if isinstance(t, list) else [t]):
            size = one.write(OUT)
            print(f"{one.id}: {one.w}x{one.ymax - one.ymin + 1}x{one.d}, {len(one.c)} cells, {size // 1024} KB")
    gb.PLACES = PLACES
    gb.write_places()
    write_loot()


if __name__ == "__main__":
    main()
