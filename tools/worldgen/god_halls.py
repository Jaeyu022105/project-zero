"""The halls of the four gods in the Nordic islands (DESIGN-DOCUMENT §36q), as data for LandmarkTemplate.java.

  hall_of_poseidon  a pillared sea temple on its own mole, reached by a causeway, half its roof gone (site "water")
  hall_of_thor      a bow-sided long hall of dark timber under a steep shingled roof, on the high fells
  hall_of_ares      a round war court of black stone in the ash, its walls hung with shields, fire under a grating
  hall_of_hel       a sunken hall of ice and dark slate under a cairn, down a stair between a dead whale's ribs

Every hall has a floor of at least thirty blocks to fight on, a door a seven-block god fits through, and an oath seat
(gods/OathSeatBlock) on a stepped plinth, on which the idol stands. Coordinates and helpers as in grand_builds.py.

Run:  python tools/worldgen/god_halls.py [--preview OUT_DIR] [name ...]
"""
import math
import random
import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))
import grand_builds as gb  # noqa: E402
import stationkit  # noqa: E402
from grand_builds import HANG, OUT, P, V, chest, disc, drum, fill, mottle, put, ring_marks  # noqa: E402
from landmarks import WATER, hash3, lantern, noise2, noise3, slab, stairs, wall  # noqa: E402
from stationkit import AIR, Template, preview, st  # noqa: E402

LOOT = P + "chests/gods_hall"
SEA_LAMP, SOUL_FIRE = st("sea_lantern"), st("soul_campfire", facing="north", lit="true", signal_fire="false", waterlogged="false")
FIRE = st("campfire", facing="north", lit="true", signal_fire="false", waterlogged="false")
stationkit.COLORS.update({P + "oath_seat": (90, 220, 230), P + "limestone": (184, 176, 160), "prismarine": (99, 156, 151), "prismarine_bricks": (99, 172, 158),
                          "dark_prismarine": (51, 91, 75), "sea_lantern": (190, 220, 214), "calcite": (223, 224, 220), "blue_ice": (116, 168, 250),
                          "packed_ice": (142, 180, 250), "snow_block": (246, 250, 250), "bone_block": (228, 224, 200), "lava": (240, 110, 20),
                          "campfire": (240, 150, 60), "soul_campfire": (90, 220, 230), "cut_copper": (192, 108, 80), "exposed_cut_copper": (160, 124, 104),
                          "oxidized_cut_copper": (80, 154, 126), "weathered_cut_copper": (109, 146, 108), "polished_blackstone": (54, 48, 56),
                          "red_nether_bricks": (70, 7, 9), "smooth_basalt": (72, 72, 78), P + "black_sand": (40, 39, 44), P + "cinder": (88, 83, 83)})


def bottom_ring(t, cx, cz, radii, y0, m, step):
    """A stepped round plinth: one full course for every radius, each ringed with stairs so that anything can walk up."""
    for i, r in enumerate(radii):
        for dx, dz, d in disc(r):
            if d > r - 0.65 and i < len(radii):
                f = ("west" if dx > 0 else "east") if abs(dx) > abs(dz) else ("north" if dz > 0 else "south")
                t.set(cx + dx, y0 + i, cz + dz, stairs(step, f))
            else:
                put(t, cx + dx, y0 + i, cz + dz, m)


def seat(t, x, y, z, god):
    t.set(x, y, z, st(P + "oath_seat", facing="north", god=god))


def glow(t, x, y, z, level):
    """An unseen light, where the hall's own lamps leave the idol's face or the fighting floor in the dark."""
    if t.get(x, y, z) in (None, AIR):
        t.set(x, y, z, st("light", level=str(level), waterlogged="false"))


def beam(t, a, b, m):
    n = int(max(abs(b[i] - a[i]) for i in range(3)) * 1.5) + 1
    for k in range(n + 1):
        put(t, *(int(round(a[i] + (b[i] - a[i]) * k / n)) for i in range(3)), m)


# ======================================================================== the sea king
def hall_of_poseidon(seed=201):
    w, d = 61, 93
    t = Template("hall_of_poseidon", w, d, -4, 36)
    t.keep_all = True
    rnd = random.Random(seed)
    c, F = 30, 5                                              # F: the first free block over the deck
    pale = mottle(seed, (5, st(P + "limestone")), (3, st("calcite")), (2, st("diorite")), scale=6)
    green = mottle(seed + 1, (5, st("prismarine_bricks")), (3, st("prismarine")), (2, st("dark_prismarine")), scale=6)
    foot = mottle(seed + 2, (4, st("dark_prismarine")), (3, st("prismarine")), (2, st("mossy_stone_bricks")), scale=5)

    def on(x, z, grow=0.0):                                   # the mole: a long deck with a round end to the open sea
        if 27 - grow <= z <= 66:
            return abs(x - c) <= 26 + grow
        return z > 66 and math.hypot(x - c, (z - 66) * 1.15) <= 26 + grow
    for x in range(w):
        for z in range(d):
            if on(x, z, 3):
                edge = not on(x, z, -1)
                for y in range(-4, F):
                    if edge or y >= F - 3 or (abs(x - c) % 9 < 2 and z % 9 < 2):
                        if not on(x, z, 1) and y > 1:
                            continue                           # two broad steps round the foot of it
                        put(t, x, y, z, foot if y < 3 else green)
                if not on(x, z, 1):
                    f = "north" if z < 28 else "south" if z > 74 else ("east" if x < c else "west")
                    t.set(x, 2, z, stairs("prismarine_brick", {"north": "south", "south": "north"}.get(f, f)))
                    continue
                r = math.hypot(x - c, z - 52)
                wave = abs(((r + 2.2 * math.sin(math.atan2(x - c, z - 52) * 9)) % 9) - 4.5)
                put(t, x, F - 1, z, st("dark_prismarine") if wave < 0.75 else pale if (x // 2 + z // 2) % 5 else st("smooth_quartz"))
    # the causeway: arches over the water, worn in the middle
    for z in range(0, 28):
        lift = max(0, z - 21)
        y = min(F - 1, 1 + (lift + 1) // 2)
        for x in range(c - 6, c + 7):
            a = abs(x - c)
            pier = z % 9 in (0, 1) or z == 0
            for q in range(-4, y + 1):
                arch_y = 1 - 4 * (1 - math.sqrt(max(0, 1 - ((z % 9 - 5) / 4.2) ** 2)))
                if pier or q > arch_y or q > y - 1:
                    put(t, x, q, z, foot if q < y else (green if a == 6 else pale))
            if lift % 2 and 21 < z < 28 and a < 6:
                t.set(x, y, z, stairs("prismarine_brick", "south"))
            if a == 6:
                broken = noise2(x, z, seed + 5, 4) > 0.6
                if z % 9 == 0:
                    for q in range(1, 4):
                        put(t, x, y + q, z, green)
                    t.set(x, y + 4, z, SEA_LAMP)
                    t.set(x, y + 5, z, slab("prismarine_brick"))
                elif not broken:
                    t.set(x, y + 1, z, wall("prismarine"))
    # two pools down the length of the hall, lit from below
    for side in (-1, 1):
        for z in range(36, 66):
            for k in (13, 14, 15):
                x = c + side * k
                t.set(x, F - 1, z, WATER)
                t.set(x, F - 2, z, SEA_LAMP if z % 6 == 3 and k == 14 else st("dark_prismarine"))
                if k == 14 and z % 6 in (0, 1) and rnd.random() < .8:
                    t.set(x, F - 1, z, st(rnd.choice(("fire", "horn", "bubble", "tube", "brain")) + "_coral", waterlogged="true"))
    # the columns
    TOP = 23

    def column(x, z, top, snapped=False):
        for dx, dz, dd in disc(2):
            put(t, x + dx, F, z + dz, green)
            if not snapped:
                put(t, x + dx, top, z + dz, green)
        for y in range(F + 1, top):
            for dx in range(-1, 2):
                for dz in range(-1, 2):
                    if snapped and y > top - 3 and hash3(dx, dz, x) % 3 > top - y - 1:
                        continue
                    corner = abs(dx) + abs(dz) == 2
                    if corner:
                        t.set(x + dx, y, z + dz, wall("diorite") if y % 7 else stone_ring)
                    else:
                        put(t, x + dx, y, z + dz, pale if y % 7 else green)
        if not snapped:
            for dx in range(-2, 3):
                for dz in range(-2, 3):
                    if max(abs(dx), abs(dz)) == 2 and abs(dx) + abs(dz) < 4:
                        f = ("west" if dx > 0 else "east") if abs(dx) == 2 else ("north" if dz > 0 else "south")
                        t.set(x + dx, top - 1, z + dz, stairs("prismarine_brick", f, "top"))
    stone_ring = st("prismarine_bricks")
    whole = {}
    for z in range(31, 72, 8):
        for side in (-1, 1):
            snapped = (z, side) in ((39, 1), (47, 1), (55, -1))
            top = 11 + hash3(z, side) % 5 if snapped else TOP
            column(c + side * 21, z, top, snapped)
            whole[z, side] = not snapped
    for x in (c - 9, c + 9):
        column(x, 31, TOP)
    # what the columns still carry
    for z in range(29, 75):
        for side in (-1, 1):
            near = min(range(31, 72, 8), key=lambda q: abs(q - z))
            other = near + (8 if z > near else -8)
            if not whole.get((near, side), True) or (not whole.get((other, side), True) and abs(z - near) > 1):
                continue
            for k in range(-2, 3):
                x = c + side * 21 + k
                put(t, x, TOP + 1, z, pale)
                put(t, x, TOP + 2, z, green if (z // 2) % 3 else st("dark_prismarine"))
                t.set(x, TOP + 3, z, slab("prismarine_brick"))
    # the front: three bays under a pediment with a trident in it
    for x in range(c - 23, c + 24):
        for z in range(29, 34):
            put(t, x, TOP + 1, z, pale)
            put(t, x, TOP + 2, z, green if (x // 2) % 3 else st("dark_prismarine"))
        rise = int((23 - abs(x - c)) * 0.46)
        for y in range(TOP + 3, TOP + 3 + rise):
            for z in range(30, 33):
                put(t, x, y, z, pale)
        for z in range(29, 34):
            t.set(x, TOP + 3 + rise, z, stairs("prismarine_brick", "east" if x < c else "west") if x != c else st("prismarine_bricks"))
    for y in range(TOP + 4, TOP + 12):
        t.set(c, y, 29, st("gold_block") if y < TOP + 11 else slab("sandstone"))
    for k in range(-3, 4):
        t.set(c + k, TOP + 7, 29, st("gold_block"))
    for s in (-3, 3):
        for y in (TOP + 8, TOP + 9, TOP + 10):
            t.set(c + s, y, 29, st("gold_block"))
    # the shell: a half dome fluted like a scallop, over the idol
    CZ, R = 72, 16
    for x in range(w):
        for z in range(62, d):
            for y in range(F, 32):
                dx, dy, dz = x - c, y - (F + 8), z - CZ
                if z < 63 or dz < -9:
                    continue
                r = math.hypot(dx, dz) if dy < 0 else math.sqrt(dx * dx + dz * dz + dy * dy)
                ang = math.atan2(dx, max(0.3, dz + 9))
                ridge = 0.9 * abs(math.sin(ang * 7))
                lip = dz < -8.2 + 0.16 * max(0, dy)
                if R - 0.4 < r + ridge < R + 1.9 and not lip:
                    if noise3(x, y, z, seed + 8, 7) > 0.68 and dy > 6:
                        continue                               # it has holes; the sky comes in
                    put(t, x, y, z, pale if ridge > 0.42 else green)
                elif r + ridge <= R - 0.4 and t.get(x, y, z) is None:
                    t.set(x, y, z, AIR)
    bottom_ring(t, c, CZ, (7, 6, 5), F, green, "dark_prismarine")
    seat(t, c, F + 3, CZ, "poseidon")
    fill(t, c - 1, F + 2, CZ - 1, c + 1, F + 2, CZ + 1, st("dark_prismarine"))
    for dx in (-4, 4):
        t.set(c + dx, F + 2, CZ - 2, SEA_LAMP)
        t.set(c + dx, F + 3, CZ - 2, st("conduit", waterlogged="false"))
    # fallen drums, sand blown in, weed
    for x, z, ln, ax in ((c + 12, 42, 8, "x"), (c + 6, 50, 5, "z"), (c - 17, 58, 6, "x")):
        for k in range(ln):
            for a in range(3):
                for b in range(3):
                    if (a, b) == (1, 1) or hash3(k, a, b, x) % 9:
                        put(t, x + (k if ax == "x" else a), F + b, z + (a if ax == "x" else k), pale if k % 5 else green)
    for x in range(w):
        for z in range(27, d):
            if t.get(x, F - 1, z) not in (None, AIR, WATER) and t.get(x, F, z) in (None, AIR) and on(x, z) and noise2(x, z, seed + 9, 6) > 0.66:
                t.set(x, F, z, rnd.choice((st("moss_carpet"), st("moss_carpet"), slab("prismarine"), AIR)))
    chest(t, c - 11, F, 78, "north", LOOT)
    chest(t, c + 11, F, 78, "north", LOOT)
    return t


# ======================================================================== the thunderer
def hall_of_thor(seed=211):
    w, d = 53, 91
    t = Template("hall_of_thor", w, d, -6, 46)
    t.keep_all = True
    rnd = random.Random(seed)
    c, Z0, Z1 = 26, 14, 80
    mid, half_l = (Z0 + Z1) / 2, (Z1 - Z0) / 2
    base = mottle(seed, (4, st("cobbled_deepslate")), (3, st("stone_bricks")), (2, st("mossy_cobblestone")), (2, st("andesite")))
    stave = mottle(seed + 1, (5, st("spruce_planks")), (4, st("dark_oak_planks")), (1, st("stripped_spruce_wood", axis="y")), scale=3)
    shingle = mottle(seed + 2, (5, st("dark_oak_planks")), (4, st("spruce_planks")), (2, st("mossy_cobblestone")), (1, st("moss_block")), scale=5)
    post, gold = st("stripped_dark_oak_log", axis="y"), st("cut_copper")

    def half(z):                                              # bow-sided, like a ship set upside down
        return 14.5 + 4.0 * math.cos((z - mid) / half_l * math.pi / 2)

    def ridge(z):                                             # and its ridge sags in the middle, with the ends drawn up
        return 32 + 7.0 * abs((z - mid) / half_l) ** 2.2
    EAVE = 8
    for x in range(w):                                        # a stone terrace under it
        for z in range(d):
            k = abs(x - c) - (half(min(max(z, Z0), Z1)) + 4)
            q = max(k, Z0 - 6 - z, z - Z1 - 4)
            if q > 0:
                continue
            for y in range(-6, 0):
                if y > -5 or q > -3 or (x + z) % 7 == 0:
                    put(t, x, y, z, base)
            t.set(x, 0, z, AIR)
    for z in range(Z0, Z1 + 1):
        hw, top = half(z), ridge(z)
        for x in range(w):
            a = abs(x - c)
            if a > hw + 3:
                continue
            for y in range(0, 46):
                line = top - (top - EAVE) * (a / (hw + 0.5)) ** 0.86   # the roof's under side: steep, a little hollow
                wall_here = a > hw - 1 and a <= hw + .4 and y < line
                gable_here = z in (Z0, Z0 + 1, Z1 - 1, Z1) and y < line and a <= hw
                roof = line <= y < line + 2.2 + a * 0.02
                if a > hw + .4:
                    roof = EAVE - 2.4 + (hw - a) * 0.6 <= y < EAVE - 0.4 + (hw - a) * 0.6
                    if not roof:
                        if y < 7 and z % 6 == 1 and abs(a - (hw + 1 + (6 - y) * 0.3)) < 0.8:
                            t.set(x, y, z, st("stripped_spruce_log", axis="y"))  # props leaning on the wall
                        continue
                if roof:
                    if a <= 2 and abs(z - mid) < 20 and (z // 4) % 3 != 2:       # the long smoke hole: sky right over the floor
                        t.set(x, y, z, AIR)
                        continue
                    put(t, x, y, z, gold if a < 1 else shingle)
                elif gable_here or wall_here:
                    if y < 2:
                        put(t, x, y, z, base)
                    elif gable_here and y > 14 and a < 9 and (int(a) + y) % 5 == 0 and z in (Z0, Z1):
                        t.set(x, y, z, st("spruce_trapdoor", facing="north", half="bottom", open="true", powered="false", waterlogged="false"))
                    else:
                        t.set(x, y, z, post) if (z % 6 == 1 and wall_here) or (gable_here and int(a) % 7 == 6) else put(t, x, y, z, stave)
                elif y < line:
                    t.set(x, y, z, AIR)
        if z % 3 == 0:                                        # a rib under the shingles
            for x in range(int(c - hw), int(c + hw) + 2):
                a = abs(x - c)
                if 3 <= a <= hw - 1:
                    t.set(x, int(top - (top - EAVE) * (a / (hw + .5)) ** 0.86) - 1, z, st("stripped_spruce_log", axis="x"))
    # floor: broad boards with a stone way down the middle
    for z in range(Z0 - 6, Z1 - 1):
        for x in range(c - 18, c + 19):
            if t.get(x, -1, z) is None or abs(x - c) > half(min(max(z, Z0), Z1)) - 1:
                continue
            a = abs(x - c)
            put(t, x, -1, z, st("polished_deepslate") if a <= 3 and (x + z) % 4 else st("deepslate_tiles") if a <= 4 else stave if z >= Z0 else base)
    # the two rows of great posts, carved, with a shield on every one
    for z in range(Z0 + 7, Z1 - 12, 9):
        for s in (-1, 1):
            x = c + s * 11
            top = int(ridge(z) - (ridge(z) - EAVE) * (11 / (half(z) + .5)) ** 0.86)
            for dx in (0, 1):
                for dz in (0, 1):
                    for y in range(0, top):
                        t.set(x + (dx if s > 0 else -dx), y, z + dz, gold if y in (0, 6, 12) else st("dark_oak_log", axis="y") if y in (5, 7) else post)
            beam(t, (x, top - 5, z), (x - s * 5, top, z), post)
            t.set(x - s, 4, z, st(rnd.choice(("blue", "light_blue", "white", "cyan")) + "_wall_banner", facing="west" if s > 0 else "east"))
            t.set(x - s, 9, z + 1, HANG)
            for y in range(7, 9):
                t.set(x - s, y, z + 1, HANG if y == 8 else lantern(True))
            t.set(x - s, 10, z + 1, st("dark_oak_fence"))
        beam(t, (c - 11, 16, z), (c + 11, 16, z), st("stripped_dark_oak_log", axis="x"))
    # hearths by the door end; the far end stays clear to fight in
    for z in (25, 34):
        for dx, dz, dd in disc(2):
            t.set(c + dx, -1, z + dz, FIRE if dd < 1.2 else st("deepslate_bricks"))
            if dd < 1.2:
                t.set(c + dx, -2, z + dz, st("hay_block", axis="y"))
    for s in (-1, 1):                                         # benches and tables along the walls
        for z in range(Z0 + 5, 46):
            x = c + s * int(half(z) - 3)
            if z % 9 < 7:
                t.set(x, 0, z, stairs("spruce", "east" if s > 0 else "west"))
                if z % 9 in (1, 2, 3, 4, 5):
                    t.set(x - s * 2, 0, z, st("spruce_fence"))
                    t.set(x - s * 2, 1, z, st("spruce_pressure_plate", powered="false") if z % 9 != 3 else gb.candles(2))
    # the door: tall enough for the one who lives here, two carved posts and a crossed gable over it
    for x in range(c - 4, c + 5):
        a = abs(x - c)
        top = 11 - max(0, a - 2) * 2
        for z in range(Z0 - 1, Z0 + 3):
            for y in range(0, top + 1):
                t.set(x, y, z, AIR)
        for z in (Z0, Z0 + 1):
            t.set(x, top + 1, z, gold)
    for s in (-1, 1):
        for y in range(0, 15):
            for dx in (0, 1):
                t.set(c + s * (5 + dx), y, Z0 - 1, gold if y % 5 == 4 else st("dark_oak_log", axis="y"))
        t.set(c + s * 5, 7, Z0 - 2, lantern(True))
        t.set(c + s * 5, 8, Z0 - 2, st("dark_oak_fence"))
    for e, z, dz in ((0, Z0, -1), (1, Z1, 1)):                # beasts' heads on the ends of the ridge
        y = int(ridge(z)) + 1
        for k in range(9):
            yy, zz = y + int(k * 0.75), z + dz * int(k * 0.9)
            for q in range(0, 3 if k < 7 else 2):
                t.set(c, yy + q, zz, st("stripped_dark_oak_wood", axis="y"))
            if k in (6, 7):
                for s in (-1, 1):
                    t.set(c + s, yy + 1, zz, stairs("dark_oak", "west" if s > 0 else "east", "top") if k == 6 else gold)
        t.set(c, y + 8, z + dz * 9, stairs("dark_oak", "south" if dz < 0 else "north", "top"))
        t.set(c, y + 7, z + dz * 6, gold)
    for z in range(Z0 + 6, Z1, 12):                           # iron for the lightning
        if abs(z - mid) >= 20 or (z // 4) % 3 == 2:
            y = next(q for q in range(45, 0, -1) if t.get(c, q, z) not in (None, AIR))
            for k in range(1, 4):
                t.set(c, y + k, z, st("lightning_rod", facing="up", powered="false", waterlogged="false"))
    # the high end: the plinth, and the hammer as tall as the wall behind it
    pz = Z1 - 12
    bottom_ring(t, c, pz, (7, 6, 5), 0, mottle(seed + 6, (3, st("polished_deepslate")), (2, st("deepslate_tiles"))), "polished_deepslate")
    seat(t, c, 3, pz, "thor")
    fill(t, c - 1, 2, pz - 1, c + 1, 2, pz + 1, st("chiseled_deepslate"))
    for dx, dz in ((-8, -5), (8, -5), (-8, 4), (8, 4)):
        t.set(c + dx, 0, pz + dz, st("polished_deepslate"))
        t.set(c + dx, 1, pz + dz, st("polished_deepslate_wall", up="true", north="none", south="none", east="none", west="none", waterlogged="false"))
        t.set(c + dx, 2, pz + dz, gold)
        t.set(c + dx, 3, pz + dz, FIRE)
    zb = Z1 - 2
    for x in range(c - 1, c + 2):
        for y in range(1, 13):
            t.set(x, y, zb, gold if y % 4 == 0 else st("dark_oak_log", axis="y"))
    for x in range(c - 7, c + 8):
        for y in range(13, 21):
            if abs(x - c) == 7 and y in (13, 20):
                continue
            t.set(x, y, zb, gold if abs(x - c) in (4,) else st("polished_deepslate") if y in (13, 20) else st("polished_andesite"))
    for x, y in ((-2, 19), (-1, 18), (0, 17), (-1, 16), (0, 15), (1, 14), (1, 18), (2, 17), (2, 16)):
        t.set(c + x, y, zb, SEA_LAMP)
    for x in (c - 4, c + 4):
        glow(t, x, 8, pz - 5, 14)
    chest(t, c - 9, 0, Z1 - 5, "north", LOOT)
    chest(t, c + 9, 0, Z1 - 5, "north", LOOT)
    for x in range(c - 8, c + 9):                             # steps up to the terrace from the front
        for k in range(1, 7):
            for y in range(-6, -k):
                put(t, x, y, Z0 - 6 - k, base)
            t.set(x, -k, Z0 - 6 - k, stairs("cobbled_deepslate", "south"))
            for y in range(-k + 1, 5):
                t.set(x, y, Z0 - 6 - k, AIR)
    return t


# ======================================================================== the war god
def hall_of_ares(seed=221):
    w = d = 77
    t = Template("hall_of_ares", w, d, -6, 34)
    t.keep_all = True
    rnd = random.Random(seed)
    c, R = 38, 34
    black = mottle(seed, (5, st("polished_blackstone_bricks")), (3, st("blackstone")), (2, st("cracked_polished_blackstone_bricks")), (1, st("smooth_basalt")))
    red = mottle(seed + 1, (3, st("red_nether_bricks")), (2, st("nether_bricks")), scale=4)
    bronze = mottle(seed + 2, (3, st("cut_copper")), (3, st("exposed_cut_copper")), (1, st("weathered_cut_copper")), scale=4)
    sand = mottle(seed + 3, (5, st(P + "black_sand")), (3, st(P + "cinder")), (1, st("gravel")), scale=5)
    for x in range(w):
        for z in range(d):
            dx, dz = x - c, z - c
            r = math.hypot(dx, dz)
            if r > R + 3.4:
                continue
            a = math.atan2(dx, -dz) / math.tau % 1.0
            for y in range(-6, -1):
                put(t, x, y, z, black if r > 24 or y > -4 else st("blackstone"))
            put(t, x, -1, z, black if r > 26 else sand)
            for y in range(0, 34):
                t.set(x, y, z, AIR)
            if 24.5 <= r < 26.5:                              # fire under a grating, all the way round
                t.set(x, -3, z, st("polished_blackstone"))
                t.set(x, -2, z, st("lava", level="0"))
                t.set(x, -1, z, st("iron_bars") if (dx + dz) % 5 else st("chiseled_polished_blackstone"))
            if 26.5 <= r <= R - 3:                            # three broad rows for whoever watches
                h = 1 + int((r - 26.5) / 1.8)
                for y in range(0, h):
                    put(t, x, y, z, black if y < h - 1 else red)
            if r > R - 3:                                     # the wall leans in, higher behind the seat, with teeth
                south = max(0.0, 1 - abs(a - 0.5) / 0.2)
                bay = (a * 24) % 1.0
                off = abs(bay - 0.5) * math.tau * r / 24
                top = 13 + 7 * south + (3 if off > 3.1 else 0) - (5 if noise2(int(a * 40), 3, seed + 5, 3) > 0.7 and south == 0 else 0)
                for y in range(0, int(top) + 1):
                    lean = (r - (R + 3.4 if off > 3.1 else R + 1.6)) + y * 0.12
                    if lean > 0:
                        continue
                    put(t, x, y, z, bronze if y in (9, 10) and off <= 3.1 else red if off > 3.1 and y % 6 == 5 else black)
    # four gates; the north one is the great one
    for k, (gx, gz) in enumerate(((0, -1), (1, 0), (-1, 0))):
        hw, h = (4, 11) if k == 0 else (2, 6)
        for q in range(24, R + 4):
            for s in range(-hw - 1, hw + 2):
                x, z = c + gx * q + (s if gx == 0 else 0), c + gz * q + (s if gz == 0 else 0)
                if abs(s) == hw + 1:
                    if q > 26:
                        for y in range(0, h + 2 if q > R - 4 else 3):
                            put(t, x, y, z, bronze if y in (0, h) else black)
                    continue
                arch_h = h - max(0, abs(s) - 1)
                for y in range(0, arch_h):
                    t.set(x, y, z, AIR)
                if q > 26.4:
                    put(t, x, -1, z, black)
    for s in (-1, 1):                                         # two bronze giants' spears crossed over the great gate
        beam(t, (c + s * 9, 0, 1), (c - s * 5, 26, 1), st("dark_oak_wood", axis="y"))
        x, y = c - s * 5, 26
        for k in range(6):
            for q in range(-(2 - abs(k - 2) // 1 if k < 5 else 0), (2 - abs(k - 2) // 1 if k < 5 else 0) + 1):
                put(t, x - s * int(k * 0.55) + q, y + k, 1, bronze)
    for x, z, f in ring_marks(c, c, 22, 12, 0.5):             # banners and fire between the arena and the rows
        for y in range(0, 8):
            t.set(x, y, z, st("polished_blackstone_wall", up="true", north="none", south="none", east="none", west="none", waterlogged="false") if y else st("chiseled_polished_blackstone"))
        put(t, x, 8, z, bronze)
        t.set(x, 9, z, FIRE)
        inward = {"north": "south", "south": "north", "east": "west", "west": "east"}[f]
        bx, bz = x + stationkit.DIRS[inward][0], z + stationkit.DIRS[inward][1]
        t.set(bx, 6, bz, st("red_wall_banner", facing=inward))
    for i, (x, z, f) in enumerate(ring_marks(c, c, R - 4, 24, 0.5)):   # shields taken from the beaten, hung on the wall
        if z < c - 24 or abs(z - c) < 5 or z > c + 25:
            continue
        inward = {"north": "south", "south": "north", "east": "west", "west": "east"}[f]
        ox, oz = stationkit.DIRS[f]
        for q in range(0, 6):
            if t.get(x + ox * q, 8, z + oz * q) not in (None, AIR):
                bx, bz = x + ox * (q - 1), z + oz * (q - 1)
                t.set(bx, 8, bz, st(("red", "black", "orange", "gray")[i % 4] + "_wall_banner", facing=inward))
                break
    # blades left standing in the sand
    for _ in range(46):
        a, r = rnd.uniform(0, math.tau), rnd.uniform(9, 21)
        x, z = c + int(math.sin(a) * r), c + int(math.cos(a) * r)
        if abs(x - c) < 5 and z > c + 4 or t.get(x, 0, z) != AIR:
            continue
        t.set(x, 0, z, rnd.choice((st("iron_bars"), st("lightning_rod", facing="up", powered="false", waterlogged="false"), st("chain", axis="y", waterlogged="false"),
                                   st("skeleton_skull", rotation=rnd.randrange(16), powered="false"))))
    # the seat, and the shield behind it as large as a house
    pz = c + 17
    bottom_ring(t, c, pz, (7, 6, 5), 0, black, "polished_blackstone_brick")
    seat(t, c, 3, pz, "ares")
    fill(t, c - 1, 2, pz - 1, c + 1, 2, pz + 1, st("chiseled_polished_blackstone"))
    sz = c + 28
    for dx in range(-11, 12):
        for dy in range(-11, 12):
            r = math.hypot(dx, dy)
            if r > 11.3:
                continue
            bulge = int(round(2.6 * math.sqrt(max(0, 1 - (r / 11.5) ** 2))))
            y = 13 + dy
            m = bronze if r > 9.4 or 4.2 < r < 5.2 or (r < 9.4 and abs(math.sin(math.atan2(dy, dx) * 6)) < 0.22) else red
            for q in range(0, bulge + 1):
                put(t, c + dx, y, sz - q, m)
            for q in range(1, 5):
                if t.get(c + dx, y, sz + q) in (None, AIR) and y < 15:
                    put(t, c + dx, y, sz + q, black)
            if r < 2.4:
                t.set(c + dx, y, sz - bulge - 1, st("shroomlight") if r < 1.2 else st("gold_block"))
    chest(t, c - 9, 0, pz + 5, "north", LOOT)
    chest(t, c + 9, 0, pz + 5, "north", LOOT)
    return t


# ======================================================================== the keeper of the dead
def hall_of_hel(seed=231):
    w, d = 59, 97
    t = Template("hall_of_hel", w, d, -22, 22)
    t.keep_all = True
    rnd = random.Random(seed)
    c, FL = 29, -18                                           # FL: the first free block over the hall's floor
    slate = mottle(seed, (5, st("deepslate_tiles")), (3, st("deepslate_bricks")), (2, st("cracked_deepslate_tiles")), (1, st("polished_deepslate")))
    ice = mottle(seed + 1, (4, st("packed_ice")), (3, st("blue_ice")), (2, st("snow_block")), scale=6)
    bone, snow = st("bone_block", axis="y"), st("snow_block")
    HZ0, HZ1, HW = 36, 90, 21

    def vault(a, z):                                          # ceiling height over the hall's floor: a pointed vault
        pinch = 1 - 0.10 * abs(math.sin(z * math.pi / 9))
        return FL + 5 + 11.0 * (1 - (a / (HW + 0.5)) ** 1.7) * pinch
    for x in range(w):
        for z in range(HZ0 - 2, d):
            a = abs(x - c)
            back = max(0, z - (HZ1 - 8)) / 8
            hw = HW * math.sqrt(max(0, 1 - back * back)) if back else HW
            edge = max(a - hw, HZ0 - z, z - HZ1)
            if edge > 3.2:
                continue
            for y in range(-22, 0):
                inside = edge <= 0 and FL <= y < vault(a if not back else a * HW / max(1, hw), z)
                if inside:
                    t.set(x, y, z, AIR)
                elif y < FL and y < FL - 2:
                    continue
                else:
                    near = y - vault(min(a, HW), z)
                    put(t, x, y, z, slate if y < FL + 3 or edge > 1.5 or near > 1.6 else ice if (z // 3) % 3 else bone if near < 1 and a < HW else slate)
            # the floor: slate, with a frozen river through it
            river = abs(x - (c + 9 * math.sin(z * 0.13 + 1.0))) < 2.3
            if edge <= 0:
                put(t, x, FL - 1, z, (SEA_LAMP if hash3(x, z, 5) % 7 == 0 else st("blue_ice")) if river and z < 74 else slate if (x + z) % 6 else st("chiseled_deepslate"))
            # and a cairn over it all
            m = 11 * (1 - (math.hypot(a / 27, (z - 62) / 36)) ** 2)
            if m > 0:
                for y in range(0, int(m + 1.6 * noise2(x, z, seed + 3, 6)) + 1):
                    put(t, x, y, z, ice if y > m - 1.2 and noise2(x, z, seed + 4, 7) > 0.45 else snow if y > m - 1.2 else st("cobbled_deepslate"))
    # the stair down, thirty-odd blocks long, open to the sky
    for z in range(1, HZ0 + 1):
        step = max(FL, -int(max(0, z - 5) * 18 / (HZ0 - 8) + 0.001))
        prev = max(FL, -int(max(0, z - 6) * 18 / (HZ0 - 8) + 0.001))
        for x in range(c - 9, c + 10):
            a = abs(x - c)
            if a <= 6:
                for y in range(max(-22, step - 4), step):
                    put(t, x, y, z, slate)
                for y in range(step, 22 if z < HZ0 - 3 else FL + 13):
                    t.set(x, y, z, AIR)
                if step < prev:
                    t.set(x, step, z, stairs("deepslate_tile", "north"))
            else:
                for y in range(max(-22, step - 3), 2 if z % 6 < 4 else 1):
                    put(t, x, y, z, slate if y < -1 or a < 9 else ice)
        if z % 6 == 3 and 4 < z < HZ0 - 3:
            for s in (-1, 1):
                t.set(c + s * 6, step + 4, z, st("soul_lantern", hanging="false", waterlogged="false"))
                t.set(c + s * 6, step + 3, z, st("polished_deepslate"))
    # a whale's ribs over the stair, larger toward the gate, and its spine along the top
    for i, z in enumerate(range(4, 34, 5)):
        rh, rw = 9 + i * 1.7, 9.4 + i * 0.35
        for k in range(0, 41):
            f = k / 40
            for s in (-1, 1):
                x = c + s * rw * math.cos(f * math.pi / 2) ** 0.75
                y = 1 + rh * math.sin(f * math.pi / 2) ** 0.9
                zz = z + 2.4 * (1 - f)
                if f > 0.9 and i in (1, 3) and s > 0:
                    continue                                   # two of them are broken
                for q in (0, 1):
                    t.set(int(round(x)), int(round(y)) - q * (f > .5), int(round(zz)) + q * (f < .5), bone)
        for dz in range(0, 4):
            t.set(c, int(round(1 + rh)) + 1, z + dz, st("bone_block", axis="z"))
        t.set(c, int(round(1 + rh)) + 2, z + 1, st("bone_block", axis="y"))
    # the gate: a door between two pillars of ice, taller than its mistress
    for x in range(c - 11, c + 12):
        for y in range(FL, 9):
            a = abs(x - c)
            top = FL + 12 - (max(0, a - 1) ** 1.4) * 0.8
            if a > 6 or y >= top:
                if y < 9 - a * 0.7 + 1.5 * noise2(x, y, seed + 6, 4):
                    for z in range(HZ0 - 3, HZ0 + 1):
                        put(t, x, y, z, ice if 7 <= a <= 9 else slate)
            else:
                for z in range(HZ0 - 3, HZ0 + 1):
                    t.set(x, y, z, AIR)
    for a, y in ((-4, 1), (-3, 1), (3, 1), (4, 1), (-4, 2), (4, 2)):           # two cold eyes over the door
        t.set(c + a, y, HZ0 - 3, SEA_LAMP)
    # pillars of ice, each on a ring of candles, with the dead standing in some of them
    for z in range(44, 78, 9):
        for s in (-1, 1):
            x = c + s * 14
            top = int(vault(14, z)) + 1
            for y in range(FL, top + 1):
                f = abs((y - FL) / (top - FL) - 0.5) * 2
                for dx, dz, dd in disc(1.1 + 1.5 * f ** 3):
                    put(t, x + dx, y, z + dz, SEA_LAMP if dd < 0.5 or (dd < 1.2 and (y - FL) % 5 == 2 and dx * -s > 0) else ice)
            for q in (0, 1, 2):
                t.set(x - s, FL + 1 + q, z, st("ice"))
            for dx, dz in ((-s * 3, -2), (-s * 3, 2), (-s * 4, 0)):
                if t.get(x + dx, FL, z + dz) == AIR:
                    t.set(x + dx, FL, z + dz, st("candle", candles=1 + hash3(x, z, dx) % 4, lit="true", waterlogged="false"))
        for s in (-1, 1):                                     # and the beds of the dead along the walls
            for q in (3, 4, 5):
                x, zz = c + s * 19, z + q
                t.set(x, FL, zz, st("polished_deepslate"))
                t.set(x - s, FL, zz, stairs("polished_deepslate", "east" if s > 0 else "west"))
                t.set(x, FL + 1, zz, st("skeleton_skull", rotation=4 if s > 0 else 12, powered="false") if q == 3 else slab("deepslate_tile"))
    for z in (48, 66):                                        # cold fires hung from the vault
        for x in (c - 7, c + 7):
            for dx, dz in ((1, 0), (-1, 0), (0, 1), (0, -1)):
                t.set(x + dx, FL + 8, z + dz, st("polished_deepslate"))
                t.set(x + dx, FL + 7, z + dz, st("soul_lantern", hanging="true", waterlogged="false"))
            top = int(vault(7, z))
            for y in range(FL + 8, top + 1):
                t.set(x, y, z, HANG)
            t.set(x, FL + 7, z, st("soul_lantern", hanging="true", waterlogged="false"))
    # the seat, and her face in the wall behind: one half alive, the other not
    pz, zb = 77, 88
    bottom_ring(t, c, pz, (7, 6, 5), FL, slate, "deepslate_tile")
    seat(t, c, FL + 3, pz, "hel")
    fill(t, c - 1, FL + 2, pz - 1, c + 1, FL + 2, pz + 1, st("chiseled_deepslate"))
    for dx in range(-7, 8):
        for dy in range(0, 15):
            nx, ny = dx / 6.6, (dy - 8) / 7.6
            if nx * nx + (ny * (1.0 if ny > 0 else 1.0 + 0.4 * abs(nx))) ** 2 > 1:
                continue
            x, y = c + dx, FL + 1 + dy
            z = zb - 2
            while z > pz + 5 and t.get(x, y, z) != AIR:
                z -= 1
            alive = dx < 0
            m = st("calcite") if alive else st("smooth_basalt")
            if dx == 0:
                m = st("deepslate_tiles")
            if 8 <= dy <= 9 and 2 <= abs(dx) <= 4:
                m = st("black_concrete") if alive else SEA_LAMP if abs(dx) == 3 and dy == 9 else st("black_concrete")
            if dy == 4 and abs(dx) <= 3:
                m = st("pink_terracotta") if alive else bone
            for q in range(0, 3):
                t.set(x, y, z + q, m)
            if 5 <= dy <= 8 and abs(dx) <= 1 and dx != 1:
                t.set(x, y, z - 1, m)
    for s in (-1, 1):
        for dx, dz in ((s * 5, -5), (s * 8, 0), (s * 7, 5)):
            t.set(c + dx, FL, pz + dz, st("polished_deepslate"))
            t.set(c + dx, FL + 1, pz + dz, SOUL_FIRE)
    for x in range(c - HW, c + HW + 1):                       # icicles and drifts
        for z in range(HZ0 + 2, HZ1):
            y = int(vault(min(abs(x - c), HW), z))
            while y > FL + 6 and t.get(x, y, z) not in (None, AIR):
                y -= 1
            if hash3(x, z, seed) % 23 == 0 and t.get(x, y + 1, z) not in (None, AIR) and y > FL + 6:
                for k in range(1 + hash3(z, x) % 3):
                    t.set(x, y - k, z, st("packed_ice") if k < 2 else st("ice"))
            if t.get(x, FL, z) == AIR and t.get(x, FL - 1, z) not in (None, AIR) and noise2(x, z, seed + 9, 5) > 0.68:
                t.set(x, FL, z, st("snow", layers=1 + hash3(x, z) % 3))
    for z in (46, 58, 68):
        glow(t, c, FL + 6, z, 11)
    for x in (c - 4, c + 4):
        glow(t, x, FL + 9, pz - 5, 14)
    chest(t, c - 10, FL, 82, "north", LOOT)
    chest(t, c + 10, FL, 82, "north", LOOT)
    return t


BUILDERS = {f.__name__: f for f in (hall_of_poseidon, hall_of_thor, hall_of_ares, hall_of_hel)}
PLACES = {   # biomes, structure settings, spacing and separation in chunks
    "hall_of_poseidon": ([V + "cold_ocean", P + "fjord", P + "black_strand"], dict(site="water", max_relief=36, water_share=12), 44, 18),
    "hall_of_thor": ([P + b for b in ("greyfell", "ling_moor", "whitefell", "pinefell")], dict(base="median", max_relief=18, blend=12), 46, 20),
    "hall_of_ares": ([P + b for b in ("cinderlands", "mosslava", "emberflow", "black_strand")], dict(base="median", max_relief=20, blend=12, water_share=8), 34, 12),
    "hall_of_hel": ([P + b for b in ("hoarcap", "whitefell", "greyfell")], dict(base="low", max_relief=22, blend=10, water_share=8), 40, 16),
}


def write_loot():
    """What people have laid down before the gods."""
    def e(item, weight, lo=1, hi=1):
        return {"type": "minecraft:item", "name": item if ":" in item else V + item, "weight": weight,
                "functions": [{"function": "minecraft:set_count", "count": {"type": "minecraft:uniform", "min": lo, "max": hi}}]}
    table = {"type": "minecraft:chest", "pools": [
        {"rolls": {"type": "minecraft:uniform", "min": 5, "max": 8},
         "entries": [e("gold_ingot", 12, 2, 7), e("emerald", 10, 1, 6), e("amethyst_shard", 7, 2, 8), e("iron_ingot", 8, 3, 9), e("candle", 6, 1, 5),
                     e("honey_bottle", 5, 1, 3), e("golden_carrot", 7, 2, 6)]},
        {"rolls": 2, "entries": [e("diamond", 8, 1, 4), e("golden_apple", 6, 1, 2), e("experience_bottle", 8, 4, 10), e(P + "mana_crystal", 8, 2, 4), e("ancient_debris", 2)]}]}
    import json
    (OUT.parent / "loot_table/chests/gods_hall.json").write_text(json.dumps(table, indent=2) + "\n")


def main():
    args = sys.argv[1:]
    where = args[args.index("--preview") + 1] if "--preview" in args else None
    only = [a for a in args if a in BUILDERS]
    for tid, fn in BUILDERS.items():
        if only and tid not in only:
            continue
        t = fn()
        size = t.write(OUT)
        print(f"{tid}: {t.w}x{t.ymax - t.ymin + 1}x{t.d}, {len(t.c)} cells, {size // 1024} KB")
        if where:
            preview(t, f"{where}/{tid}.png", views=("nw", "se"), scale=5, crop_below=t.ymin)
    gb.PLACES = PLACES
    gb.write_places()
    write_loot()


if __name__ == "__main__":
    main()
