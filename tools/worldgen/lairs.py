"""The lairs of the biome lords (DESIGN-DOCUMENT §22d, §22j), as data for LandmarkTemplate.java.

  dawnantler_glade   Elderwood: a ring of tall broken elven arches round a flowering lawn
  goldhide_den       Baobab Savanna: a kopje of piled boulders with a den under it and a trampled yard before it
  needle_canyon      Tsingy: a slot canyon that opens on a pit between sheer blades of limestone, made to be run on
  fox_shrine         Spirit Bamboo Sea: nine stone lanterns round a shrine court, up a path of red gates
  roc_eyrie          Skyfall Isles: a nest on an island of its own high over the others, reached over stepping isles
  jarls_hall         Ice Cathedral: a round hall under twelve ribs of ice that meet in a ring
  matriarchs_slab    Shattered Sky Plateau: a great floating slab with bone and basalt round its rim
  mossback_hollow    Cloud Forest: a green hollow under old oaks with a waterfall at its back
  spore_cavern       Capwood: the inside of a mushroom cap as large as a hall, fallen on its side
  warbosss_camp      Bloodmoon Steppe: the largest war camp, a palisade round a fire pit and a throne of bone

Every lair has an open floor of at least 5 times its lord's height, a way in from local north (z = 0) that shows the lord
as a picture in stone before the fight, and its heart in the floor, over which the lord wakes. Helpers as in grand_builds.py.

Run:  python tools/worldgen/lairs.py [--preview OUT_DIR] [name ...]
"""
import math
import random
import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))
import grand_builds as gb  # noqa: E402
import stationkit  # noqa: E402
import temples  # noqa: E402
from grand_builds import OUT, P, V, chest, disc, fill, mottle, put, ring_marks  # noqa: E402
from landmarks import WATER, Spread, hash3, lantern, leaf_blob, limb, noise2, noise3, rooted_tree, slab, stairs  # noqa: E402
from stationkit import AIR, DIRS, Template, preview, st  # noqa: E402

LOOT = P + "chests/lord_lair"
GRASS, DIRT, MOSS = st("grass_block", snowy="false"), st("dirt"), st("moss_block")
FIRE = st("campfire", facing="north", lit="true", signal_fire="false", waterlogged="false")
SOUL_FIRE = st("soul_campfire", facing="north", lit="true", signal_fire="false", waterlogged="false")
HANG = st("chain", axis="y", waterlogged="false")
BONE = {a: st("bone_block", axis=a) for a in "xyz"}
stationkit.PZ_PARTIAL |= {P + n for n in ("palisade", "glowcap_shelf", "windplume", "burial_urn", "war_drum", "torn_standard", "horn_candelabra", "votive_lamp",
                                          "debtor_cage", "elfbell", "blade_aloe", "rimebloom", "icicle_fringe", "war_brazier", "brood_egg", "dewcup", "camp_post")}
stationkit.COLORS.update({P + "lair_heart": (90, 220, 230), P + "limestone": (184, 176, 160), P + "skywood_leaves": (170, 200, 225), P + "skywood_log": (190, 196, 200),
                          P + "baobab_log": (150, 110, 92), P + "baobab_leaves": (110, 140, 60), P + "spirit_bamboo_block": (92, 158, 92), P + "spirit_bamboo_leaves": (110, 176, 110),
                          P + "palisade": (96, 70, 48), P + "hide_wall": (146, 104, 70), P + "thornwood_log": (60, 40, 44), P + "glowcap_gills": (150, 190, 200),
                          P + "rib_bone": (222, 212, 186), P + "rime_stone": (150, 176, 196), P + "rime_tile": (170, 196, 214), P + "hoar_bark": (190, 200, 210),
                          P + "vermilion_roof_tiles": (180, 60, 44), "packed_ice": (142, 180, 250), "blue_ice": (116, 168, 250), "snow_block": (246, 250, 250),
                          "calcite": (223, 224, 220), "red_mushroom_block": (200, 46, 44), "mushroom_stem": (203, 196, 185), "brown_mushroom_block": (149, 111, 81),
                          "mycelium": (111, 98, 101), "bone_block": (228, 224, 200), "campfire": (240, 150, 60), "soul_campfire": (90, 220, 230), "diorite": (188, 188, 188),
                          "polished_diorite": (192, 193, 194), "smooth_basalt": (72, 72, 78), "basalt": (80, 81, 86), "tuff": (108, 109, 102), "red_sand": (190, 102, 33),
                          "red_wool": (160, 39, 34), "crimson_planks": (101, 48, 70), "mangrove_log": (84, 66, 40), "shroomlight": (240, 146, 70), "oak_wood": (109, 85, 50),
                          "stripped_oak_wood": (177, 144, 86), "ice": (145, 183, 253), "water": (60, 100, 200), "mossy_cobblestone": (110, 118, 94)})


def leaves(name):
    return st(name, persistent="true", distance="1", waterlogged="false")


def heart(t, x, y, z, lord, rank, radius):
    """The heart lies in the floor; the lord wakes on top of it."""
    t.set(x, y, z, st(P + "lair_heart"))
    t.mark("lair", {"pos": [x, y, z], "lord": P + lord, "rank": rank, "radius": radius})


# What stands on the stone by the way in: rows from the top down, one letter a block ("." the bare slab).
PICTURES = {
    "dawnantler": ("A.A...A.A", "AA.....AA", ".AA...AA.", "..ABBBA..", "...BEB...", "...BBB...", "..BBBBB..", "..B.B.B..", "..B.B.B.."),
    "goldhide": ("..AAAAA..", ".AABBBAA.", "AABEBEBAA", "AABBBBBAA", "AAABWBAAA", ".AAWWWAA.", "..AAAAA..", "...AAA..."),
    "needlequeen": (".W.W.W.W.", "..WWWWW.W", ".BBBBBB.W", "EBBBBBBBW", "BBBBBBB..", ".B.B.B.B.", ".B.B.B.B."),
    "ninelamp": ("L.L.L.L.L", ".B.B.B.B.", "..BBBBB..", "...BBB...", "..BBBBB..", ".BEBBBEB.", "..BBBBB..", "...BWB..."),
    "stormroc": ("....L....", "B..BBB..B", "BB.BEB.BB", "BBBBWBBBB", ".BBBBBBB.", "..BBBBB..", "...B.B...", "..LB.BL.."),
    "rime_jarl": ("L.LLLLL.L", ".LBBBBBL.", "..BEBEB..", "..WWWWW..", ".BBWWWBB.", "BB.BWB.BB", "B..BBB..B", "...B.B...", "..BB.BB.."),
    "vyre": ("...L.L...", "...BBB...", "BB.EBE.BB", "BBB.B.BBB", "BBBBBBBBB", "B..BBB..B", "...BBBL..", ".......L.", "......WL."),
    "old_mossback": ("...AAA...", "..AAAAA..", ".AAAAAAA.", ".AAABAAA.", "BEBBBBBAA", "BBBBBBBBB", ".BB...BB.", ".BB...BB."),
    "spore_mother": ("..WWWWW..", ".WWLWLWW.", "WLWWWWWLW", "WWWWWWWWW", "...BBB...", "...EBE...", "..BBBBB..", ".BB.B.BB."),
    "orc_warboss": ("..L...L..", "..LBBBL..", "..BEBEB..", "..WBBBW..", ".BBBBBBB.", "BBBAAABBB", "B.BAAAB.B", "..BB.BB..", "..BB.BB.."),
}


def picture(t, cx, y, z, lord, slabs, **ink):
    """The lord cut into a standing slab that faces whoever comes from the north."""
    rows = PICTURES[lord]
    w, h = len(rows[0]) // 2 + 1, len(rows) + 2
    for dx in range(-w - 1, w + 2):
        top = h - 1 - (1 if abs(dx) == w + 1 else 0) + (1 if abs(dx) < w - 1 else 0)
        for dy in range(-3, top + 1):
            for q in (0, 1):
                put(t, cx + dx, y + dy, z + q, slabs)
    for r, row in enumerate(rows):
        for i, ch in enumerate(row):
            if ch in ink:
                put(t, cx + i - len(row) // 2, y + len(rows) - r, z, ink[ch])


def rock(t, cx, cy, cz, rx, ry, rz, m, seed, rough=0.22, only=None):
    """A weathered boulder: an egg with its skin pushed in and out."""
    for x in range(int(cx - rx * 1.4), int(cx + rx * 1.4) + 2):
        for y in range(int(cy - ry * 1.4), int(cy + ry * 1.4) + 2):
            for z in range(int(cz - rz * 1.4), int(cz + rz * 1.4) + 2):
                d = math.sqrt(((x - cx) / rx) ** 2 + ((y - cy) / ry) ** 2 + ((z - cz) / rz) ** 2)
                if d <= 1 + (noise3(x, y, z, seed, 4.0) - 0.5) * 2 * rough and (only is None or only(x, y, z)):
                    put(t, x, y, z, m)


def ground(t, c, r, m, deep=-4, under=DIRT, high=None, shape=None):
    """A floor with a ragged edge, and the air over it."""
    for x in range(t.w):
        for z in range(t.d):
            d = math.hypot(x - c[0], z - c[1])
            if d > r + noise2(x, z, 77, 7) * 2.2 and not (shape and shape(x, z)):
                continue
            for y in range(deep, -1):
                put(t, x, y, z, under)
            put(t, x, -1, z, m)
            for y in range(0, high or t.ymax + 1):
                t.set(x, y, z, AIR)


def strew(t, rnd, cells, share, kinds):
    """Small things on whatever floor is free."""
    for x, y, z in cells:
        if rnd.random() < share and t.get(x, y, z) == AIR and t.get(x, y - 1, z) not in (None, AIR, WATER):
            t.set(x, y, z, rnd.choice(kinds))


def rib(t, points, m, thick):
    """A bent run of bone, ice or wood through the points; thick(f) is its radius along the way."""
    n = len(points) - 1
    for k in range(n * 14 + 1):
        u = k / 14
        i = min(n - 1, int(u))
        f = u - i
        p0, p1, p2, p3 = points[max(0, i - 1)], points[i], points[i + 1], points[min(n, i + 2)]
        p = [0.5 * (2 * b + (c - a) * f + (2 * a - 5 * b + 4 * c - d) * f * f + (3 * b - a - 3 * c + d) * f ** 3) for a, b, c, d in zip(p0, p1, p2, p3)]
        r = thick(u / n)
        q = int(math.ceil(r))
        for dx in range(-q, q + 1):
            for dy in range(-q, q + 1):
                for dz in range(-q, q + 1):
                    if dx * dx + dy * dy + dz * dz <= r * r + 0.3:
                        put(t, round(p[0]) + dx, round(p[1]) + dy, round(p[2]) + dz, m)


def floor_cells(t, c, r0, r1, y=0):
    return [(c[0] + dx, y, c[1] + dz) for dx, dz, d in disc(r1) if d >= r0]


# ======================================================================== D: the stag of the first light
def dawnantler_glade(seed=301):
    w = d = 91
    t = Template("dawnantler_glade", w, d, -5, 40)
    t.keep_all = True
    t.mark("piers", True)
    rnd, c = random.Random(seed), (45, 46)
    pale = mottle(seed, (5, st("calcite")), (4, st("polished_diorite")), (2, st("diorite")), (1, st("mossy_stone_bricks")), scale=3)
    lawn = mottle(seed + 1, (5, GRASS), (3, MOSS), (1, st("podzol", snowy="false")), scale=7)
    path = lambda x, z: abs(x - c[0] - 2.5 * math.sin(z / 7)) < 3.4 and z < 24
    ground(t, c, 42, lawn, shape=path)
    for dx, dz, r in disc(31):                                # a worn ring of paving, and a sun of it in the middle
        ray = abs(math.sin(math.atan2(dz, dx) * 6)) * r
        if (26 <= r <= 29 or r < 4.2 or 5.5 < r < 11 and ray < 1.1) and noise2(dx, dz, seed + 4, 4) > -0.35:
            put(t, c[0] + dx, -1, c[1] + dz, pale)
    for x in range(w):
        for z in range(0, 20):
            if path(x, z) and noise2(x, z, seed + 5, 3) > -0.3:
                put(t, x, -1, z, pale)
    # twelve tall slender arches in a ring; time has taken some of them
    spots = [(c[0] + math.sin(math.tau * k / 24) * 34, c[1] - math.cos(math.tau * k / 24) * 34) for k in range(24)]
    fate = {3: 11, 8: 8, 9: 14, 14: 10, 15: 6, 20: 12}        # columns broken off at this height
    for k, (x, z) in enumerate(spots):
        h = fate.get(k, 17)
        x, z = round(x), round(z)
        for y in range(-4, h):
            s = 1 if y < 2 else 0
            for ax in range(-s, s + 2):
                for az in range(-s, s + 2):
                    if y < 2 and (ax in (-s, s + 1)) and (az in (-s, s + 1)):
                        continue
                    if h < 17 and y > h - 3 and rnd.random() < 0.45:
                        continue
                    put(t, x + ax, y, z + az, pale)
        a, b = spots[k], spots[(k + 1) % 24]
        if k % 2 == 1 or k in fate or (k + 1) % 24 in fate:
            if k in fate:                                     # what fell lies where it fell
                rock(t, x + rnd.randint(-5, 5), 0, z + rnd.randint(-5, 5), 2.2, 1.3, 1.6, pale, seed + k)
            continue
        out = ((a[0] + b[0]) / 2, (a[1] + b[1]) / 2)
        rib(t, [(a[0], 15, a[1]), ((a[0] * 3 + b[0]) / 4, 22, (a[1] * 3 + b[1]) / 4), (out[0], 28, out[1]),
                ((a[0] + b[0] * 3) / 4, 22, (a[1] + b[1] * 3) / 4), (b[0], 15, b[1])], pale, lambda f: 0.9)
        t.set(round(out[0]), 26, round(out[1]), HANG)
        t.set(round(out[0]), 25, round(out[1]), lantern(True))
        put(t, round(out[0]), 30, round(out[1]), st("gold_block"))
    # a half shell at the back, where the light came in
    for dx, dz, r in disc(13):
        for y in range(-3, 27):
            z = c[1] + 36 + dz
            q = math.sqrt(dx * dx + dz * dz + max(0, y - 13) ** 2)
            if dz < 0 or not 11.4 <= q <= 13.2 or z >= d:
                continue
            a = math.atan2(dx, dz + 0.01)
            if y in range(3, 14) and abs(math.sin(a * 5)) < 0.3:
                continue
            if y > 19 and noise3(dx, y, dz, seed + 8, 4) > 0.55:
                continue
            put(t, c[0] + dx, y, z, pale if abs(math.sin(a * 5)) < 0.45 or y in (13, 14) else st("diorite") if (dx + y) % 5 else st("gold_block") if y == 17 else pale)
    chest(t, c[0], 0, c[1] + 41, "north", LOOT)
    for s in (-1, 1):
        t.set(c[0] + 3 * s, 0, c[1] + 42, st(P + "votive_lamp"))
    # old trees behind the ring, and flowers in drifts
    keep = lambda x, z: math.hypot(x - c[0], z - c[1]) < 31 or path(x, z)
    solid = lambda x, y, z: (t.get(x, y, z) or AIR)[0] in ("grass_block", "dirt", "moss_block", "podzol")
    gold = dict(trunk="birch", crown=("azalea_leaves", "flowering_azalea_leaves"))
    gold["crown"] = ("oak", "azalea", "flowering_azalea")
    gold["trunk"] = "oak"
    for a in (0.62, 1.55, 2.3, 4.05, 4.75, 5.65):
        rooted_tree(t, round(c[0] + math.sin(a) * 39.5), 0, round(c[1] - math.cos(a) * 39.5), rnd.randint(11, 15), gold, rnd, solid, keep)
    for x, y, z in floor_cells(t, c, 5, 40):
        if t.get(x, y, z) == AIR and t.get(x, -1, z) in (GRASS, MOSS) and noise2(x, z, seed + 9, 6) > 0.1 and rnd.random() < 0.4:
            t.set(x, y, z, rnd.choice((st("lily_of_the_valley"), st("oxeye_daisy"), st("azure_bluet"), st("short_grass"), st("short_grass"), st("dandelion"))))
    picture(t, c[0] - 10, 0, 9, "dawnantler", pale, A=st("gold_block"), B=st("smooth_sandstone"), E=st("ochre_froglight", axis="y"))
    ground_fix(t, c[0] - 10, 9, lawn)
    heart(t, c[0], -1, c[1], "dawnantler", "D", 46)
    return t


def ground_fix(t, x, z, m, r=6):
    """Ground round a standing stone that stands off the floor."""
    for dx, dz, q in disc(r):
        a, b = x + dx, z + dz
        if t.get(a, -1, b) is None and q < r - 1 + noise2(a, b, 5, 3):
            for y in range(-3, -1):
                put(t, a, y, b, DIRT)
            put(t, a, -1, b, m)
            for y in range(0, 14):
                if t.get(a, y, b) is None:
                    t.set(a, y, b, AIR)


# ======================================================================== C: the lion of the rocks
def goldhide_den(seed=311):
    w, d = 93, 99
    t = Template("goldhide_den", w, d, -5, 40)
    t.keep_all = True
    rnd, c = random.Random(seed), (46, 42)
    stone = mottle(seed, (5, st("granite")), (3, st("polished_granite")), (2, st("terracotta")), (1, st("dripstone_block")), scale=5)
    dust = mottle(seed + 1, (5, st("coarse_dirt")), (3, st("packed_mud")), (2, GRASS), (1, st("red_sand")), scale=6)
    ground(t, c, 38, dust, shape=lambda x, z: abs(x - c[0]) < 6 and z < 14 or abs(x - c[0]) < 16 and 60 < z < 90)
    # boulders round the yard, open to the north; the big ones pile up behind the den
    for k in range(26):
        a = math.tau * k / 26
        if abs(math.sin(a / 2)) < 0.24:
            continue
        back = max(0.0, -math.cos(a))
        r = rnd.uniform(3.2, 5.0) + back * 3.5
        x, z = c[0] + math.sin(a) * (36 + r * 0.6), c[1] - math.cos(a) * (36 + r * 0.6)
        rock(t, x, r * 0.35, z, r * 1.15, r * (0.9 + 0.5 * back), r, stone, seed + k)
    for x, y, z, r in ((46, 12, 82, 17), (26, 8, 80, 12), (66, 9, 80, 13), (36, 20, 84, 10), (56, 22, 83, 9.5), (46, 29, 86, 7), (18, 4, 70, 8), (75, 5, 70, 8.5), (44, 36, 84, 3.5)):
        rock(t, x, y, z, r, r * 0.82, r * 0.86, stone, seed + x, rough=0.14)
    # the den: a low wide cave with a slab over its mouth
    for x in range(w):
        for z in range(62, 90):
            for y in range(0, 14):
                u = ((x - 46) / 13.5) ** 2 + ((y + 1) / 13.0) ** 2 + (max(0, z - 74) / 11.0) ** 2
                if u < 1 + (noise3(x, y, z, seed + 6, 4) - 0.5) * 0.25:
                    t.set(x, y, z, AIR)
    for x in range(28, 65):
        for z in range(59, 72):
            for y in range(13, 17):
                if ((x - 46) / 18.5) ** 2 + ((z - 65) / 6.5) ** 2 < 1 + (noise2(x, z, seed + 7, 4)) * 0.15 and abs(y - 14.6 - (x - 46) * 0.06) < 1.8:
                    put(t, x, y, z, stone)
    for x in range(34, 59):                                   # the den's floor: dry grass and what it dragged in
        for z in range(68, 88):
            if t.get(x, 0, z) == AIR and rnd.random() < 0.35:
                t.set(x, -1, z, st("hay_block", axis="y"))
    chest(t, 46, 0, 83, "north", LOOT)
    # bones, and a baobab that grew out of a crack
    for x, z, a in ((30, 24, 0.4), (63, 36, 2.0), (33, 58, 1.1), (58, 70, 2.7), (38, 74, 0.2)):
        for k in range(5):
            bx, bz = x + math.cos(a) * k * 1.7, z + math.sin(a) * k * 1.7
            h = 3 - abs(k - 2) // 1
            for s in (-1, 1):
                for y in range(0, h + 1):
                    q = 1.6 * s * math.sqrt(max(0.05, 1 - (y / (h + 1)) ** 2))
                    t.set(round(bx - math.sin(a) * q), y, round(bz + math.cos(a) * q), BONE["y"] if y < h else BONE["x"])
    bark = st(P + "baobab_log", axis="y")
    for y in range(8, 40):
        r = 3.1 * (1 - ((y - 14) / 36.0) ** 2) if y > 14 else 3.1
        for dx, dz, q in disc(max(1.0, r)):
            if t.get(20 + dx, y, 82 + dz) in (None, AIR):
                t.set(20 + dx, y, 82 + dz, bark)
        if y > 34:
            for k in range(6):
                a = k * math.tau / 6 + y
                e = (round(20 + math.cos(a) * 6.5), y + 1, round(82 + math.sin(a) * 6.5))
                limb(t, (20, y - 2, 82), e, bark)
                for dx, dz, q in disc(2.4):
                    if t.get(e[0] + dx, min(40, e[1] + 1), e[2] + dz) in (None, AIR):
                        t.set(e[0] + dx, min(40, e[1] + 1), e[2] + dz, leaves(P + "baobab_leaves"))
            break
    strew(t, rnd, floor_cells(t, c, 4, 36), 0.12, (st("short_grass"), st("dead_bush"), st("fern"), st("short_grass")))
    picture(t, c[0] + 11, 0, 6, "goldhide", stone, A=st("gold_block"), B=st("smooth_sandstone"), E=st("ochre_froglight", axis="y"), W=st("bone_block", axis="y"))
    ground_fix(t, c[0] + 11, 6, dust, 7)
    heart(t, c[0], -1, c[1], "goldhide", "C", 50)
    return t


# ======================================================================== C: the queen of needles
def needle_canyon(seed=321):
    w = d = 95
    t = Template("needle_canyon", w, d, -4, 44)
    t.keep_all = True
    rnd, c = random.Random(seed), (47, 53)
    lime = mottle(seed, (5, st(P + "limestone")), (4, st("stone")), (2, st("andesite")), (1, st("tuff")), scale=6)
    sand = mottle(seed + 1, (4, st("gravel")), (4, st("coarse_dirt")), (2, st("stone")), scale=5)
    middle = lambda z: c[0] + 7 * math.sin(z / 6.5) * min(1, z / 8) * min(1, (30 - z) / 6) if z < 30 else c[0]
    for x in range(w):
        for z in range(d):
            a = math.atan2(z - c[1], x - c[0])
            edge = 31 + 1.6 * math.sin(a * 5 + 1) + 1.0 * math.sin(a * 11)
            r = math.hypot(x - c[0], z - c[1])
            slot = z < 30 and abs(x - middle(z)) < 3.6 + 0.8 * math.sin(z * 0.9)
            if r <= edge or slot:
                for y in range(-4, -1):
                    put(t, x, y, z, lime)
                put(t, x, -1, z, sand)
                for y in range(0, 45):
                    t.set(x, y, z, AIR)
                continue
            out = min(r - edge, abs(x - middle(z)) - 3.6 if z < 30 else 99)
            rim = 41 + 3 * noise2(x, z, seed + 3, 9)
            if r > rim and not (z < 26 and abs(x - middle(z)) < 11 + 3 * noise2(x, z, seed + 3, 6)):
                continue
            # sheer to y 20 so that she can run along it, and blades over that: long thin fins that follow the ring
            fin = abs(noise2(a * 60 if r < rim else x, r * 0.5 if r < rim else z, seed + 4, 3.1))
            top = 19 + fin * 26 + 3 * noise2(x, z, seed + 5, 4) - max(0, r - 38) * 2.2
            if out > 6:
                top -= (out - 6) * 1.6
            for y in range(-4, int(max(3, top)) + 1):
                band = st("polished_andesite") if y in (7, 8, 15) and out < 1.6 else None
                put(t, x, y, z, band or lime)
    # the nest: a ledge at the back with a bowl of thorn and bone, and the queens before her pinned to the rock
    for dx, dz, r in disc(10):
        x, z = c[0] + dx, c[1] + 25 + dz
        if t.get(x, 0, z) == AIR:
            for y in range(0, 3):
                put(t, x, y, z, lime if r < 9.2 or y < 2 else slab("stone"))
            if 5 < r < 7.4:
                t.set(x, 3, z, st("mangrove_roots", waterlogged="false") if (dx + dz) % 2 else BONE["x"])
                if r > 6.2 and dz > -3:
                    t.set(x, 4, z, st("mangrove_roots", waterlogged="false"))
            elif r <= 5:
                t.set(x, 2, z, st("hay_block", axis="y"))
    for dx, dz in ((-2, 1), (1, 2), (2, -1), (0, 0)):
        t.set(c[0] + dx, 3, c[1] + 25 + dz, st(P + "brood_egg"))
    for x, z, f in ring_marks(c[0], c[1] + 14, 10, 7, 0.5):
        if z > c[1] + 15:
            continue
        for y in range(0, 2):
            put(t, x, y, z, stairs("stone_brick", "south") if y == 0 else AIR)
    chest(t, c[0] - 5, 3, c[1] + 27, "north", LOOT)
    for k in range(30):                                       # her own needles, stuck where she threw them
        a, r = rnd.uniform(0, math.tau), rnd.uniform(6, 29)
        x, z = round(c[0] + math.sin(a) * r), round(c[1] + math.cos(a) * r)
        if t.get(x, 0, z) == AIR:
            for y in range(rnd.randint(1, 3)):
                t.set(x, y, z, st("pointed_dripstone", thickness="tip", vertical_direction="up", waterlogged="false") if y == 0 and rnd.random() < 0.5 else BONE["y"])
    strew(t, rnd, floor_cells(t, c, 3, 30), 0.05, (st(P + "blade_aloe"), st("dead_bush")))
    for z in range(4, 28, 7):
        x = round(middle(z))
        for s in (-1, 1):
            for q in range(2, 9):
                if t.get(x + s * q, 5, z) not in (None, AIR):
                    t.set(x + s * (q - 1), 5, z, st(P + "horn_candelabra", facing="west" if s > 0 else "east"))
                    break
    fill(t, c[0] - 7, 0, 32, c[0] + 7, 0, 33, AIR)
    # the picture is cut into the wall itself, where the slot opens
    picture(t, c[0] + 14, 2, c[1] + 25, "needlequeen", lime, B=st("terracotta"), W=st("bone_block", axis="y"), E=st("redstone_block"))
    heart(t, c[0], -1, c[1], "needlequeen", "C", 42)
    return t


# ======================================================================== B: the fox with ten tails
def fox_shrine(seed=331):
    w, d = 91, 113
    t = Template("fox_shrine", w, d, -5, 38)
    t.keep_all = True
    rnd, c = random.Random(seed), (45, 62)
    moss = mottle(seed, (4, MOSS), (4, GRASS), (2, st("podzol", snowy="false")), scale=6)
    flag = mottle(seed + 1, (5, st("polished_andesite")), (3, st("andesite")), (2, st("mossy_stone_bricks")), (1, st("stone_bricks")), scale=4)
    way = lambda x, z: z < 34 and abs(x - c[0]) < 8
    ground(t, c, 42, moss, shape=way)
    for dx, dz, r in disc(31):
        if r < 30 and noise2(dx, dz, seed + 3, 5) > -0.5 + max(0, r - 24) * 0.1:
            put(t, c[0] + dx, -1, c[1] + dz, st("polished_diorite") if int(r) in (9, 10, 20) else flag)
    for z in range(0, 36):
        for x in range(c[0] - 3, c[0] + 4):
            put(t, x, -1, z, flag if abs(x - c[0]) < 3 else st("polished_diorite"))
    # seven gates up the path, each a little higher than the one before
    red, cap = st("stripped_mangrove_log", axis="y"), st("stripped_mangrove_log", axis="x")
    for k in range(7):
        z, h = 2 + k * 5, 7 + k // 2
        for s in (-1, 1):
            t.set(c[0] + 5 * s, 0, z, st("polished_blackstone"))
            for y in range(1, h):
                t.set(c[0] + 5 * s, y, z, red)
        for dx in range(-6, 7):
            t.set(c[0] + dx, h - 2, z, cap)
        for dx in range(-7, 8):
            up = 1 if abs(dx) > 5 else 0
            t.set(c[0] + dx, h + up, z, st("polished_blackstone") if not up else slab("polished_blackstone"))
            if up == 0:
                t.set(c[0] + dx, h + 1, z, slab(P + "vermilion_roof_tile"))
        t.set(c[0], h - 1, z, st("gold_block"))
        for s in (-1, 1):
            t.set(c[0] + 3 * s, h - 3, z, st(P + "spirit_lantern", hanging="true"))
    # nine stone lanterns, one for each lamp she carries
    for k in range(9):
        a = math.tau * (k + 0.5) / 9
        x, z = round(c[0] + math.sin(a) * 27), round(c[1] - math.cos(a) * 27)
        for dx, dz, r in disc(1.6):
            t.set(x + dx, 0, z + dz, st("polished_andesite"))
        for y in range(1, 5):
            t.set(x, y, z, st("stone_brick_wall") if y > 1 else st("chiseled_stone_bricks"))
        for dx in (-1, 0, 1):
            for dz in (-1, 0, 1):
                t.set(x + dx, 5, z + dz, st("smooth_stone") if dx or dz else st("polished_andesite"))
                if dx and dz:
                    t.set(x + dx, 6, z + dz, st("stone_brick_wall"))
        t.set(x, 6, z, SOUL_FIRE)
        for dx in range(-2, 3):
            for dz in range(-2, 3):
                m = max(abs(dx), abs(dz))
                if m == 2:
                    t.set(x + dx, 7, z + dz, slab("stone_brick"))
                elif m == 1:
                    t.set(x + dx, 7, z + dz, st("stone_bricks"))
                    t.set(x + dx, 8, z + dz, slab("stone_brick"))
        t.set(x, 7, z, st("stone_bricks"))
        t.set(x, 8, z, st("stone_bricks"))
        t.set(x, 9, z, st("stone_brick_wall"))
    # the shrine at the back, on a plinth with steps
    x0, x1, z0, z1 = c[0] - 9, c[0] + 9, c[1] + 31, c[1] + 43
    for x in range(x0 - 3, x1 + 4):
        for z in range(z0 - 3, z1 + 4):
            for y in range(-3, 2):
                put(t, x, y, z, flag)
            for y in range(2, 26):
                t.set(x, y, z, AIR)
    for dx in range(-4, 5):
        for k in range(2):
            t.set(c[0] + dx, 1 - k, z0 - 4 - k, stairs("stone_brick", "south"))
            if k == 0:
                t.set(c[0] + dx, 0, z0 - 4, st("stone_bricks"))
    temples.hall(t, x0, z0, x1, z1, 2, 6, "projectzero:vermilion_roof_tile", over=3, doors=("north",))
    temples.altar(t, c[0], 2, z1 - 4)
    chest(t, c[0] - 6, 2, z1 - 2, "north", LOOT)
    # two stone foxes sit before the steps
    for s in (-1, 1):
        x, z = c[0] + s * 8, z0 - 7
        fill(t, x - 1, 0, z - 1, x + 1, 1, z + 2, st("polished_andesite"))
        q = st("smooth_quartz")
        fill(t, x, 2, z + 1, x, 3, z + 2, q)
        fill(t, x, 2, z, x, 5, z, q)
        fill(t, x - 1, 2, z + 1, x + 1, 2, z + 2, stairs("quartz", "south"))
        t.set(x, 5, z - 1, st("quartz_slab", type="bottom", waterlogged="false"))
        for e in (-1, 1):
            t.set(x + e, 5, z, stairs("quartz", "west" if e > 0 else "east", "top"))
            t.set(x + e, 6, z, st("quartz_slab", type="bottom", waterlogged="false"))
        fill(t, x, 3, z + 3, x, 6, z + 3, q)
        t.set(x, 6, z + 2, st("smooth_quartz_stairs", facing="south", half="top", shape="straight", waterlogged="false"))
        t.set(x, 2, z - 1, st(P + "votive_lamp"))
    # bamboo as thick as posts all round
    pole, sway = st(P + "spirit_bamboo_block", axis="y"), leaves(P + "spirit_bamboo_leaves")
    near = Spread()
    for _ in range(900):
        a, r = rnd.uniform(0, math.tau), rnd.uniform(32, 42)
        x, z = round(c[0] + math.sin(a) * r), round(c[1] - math.cos(a) * r)
        if t.get(x, 0, z) != AIR or abs(x - c[0]) < 9 and z < 34 or t.get(x, -1, z) in (None, AIR) or z > z0 - 9 and abs(x - c[0]) < 15:
            continue
        if not near.ok(x, 0, z, 3.0):
            continue
        h = rnd.randint(15, 30)
        for y in range(0, h):
            t.set(x, y, z, pole)
            if y > h * 0.45 and y % 3 == 0:
                f = rnd.choice(list(DIRS.values()))
                for q in (1, 2):
                    if t.get(x + f[0] * q, y, z + f[1] * q) in (None, AIR):
                        t.set(x + f[0] * q, y, z + f[1] * q, sway)
        for dx, dz in ((0, 0), (1, 0), (-1, 0), (0, 1), (0, -1)):
            t.set(x + dx, h - (1 if dx or dz else 0), z + dz, sway)
    strew(t, rnd, floor_cells(t, c, 30, 42), 0.16, (st("fern"), st("short_grass"), st(P + "spider_lily")))
    picture(t, c[0] - 14, 0, 26, "ninelamp", st("polished_andesite"), B=st("smooth_quartz"), W=st("bone_block", axis="y"), L=st("verdant_froglight", axis="y"), E=st("gold_block"))
    ground_fix(t, c[0] - 14, 26, moss, 7)
    heart(t, c[0], -1, c[1], "ninelamp", "B", 46)
    return t


# ======================================================================== islands of the sky
def island(t, cx, y, cz, r, deep, top, body, seed, clear=0):
    """A piece of land in the air: flat on top, a ragged root of rock under it."""
    for dx, dz, q in disc(r * 1.25):
        a = math.atan2(dz, dx)
        edge = r * (1 + 0.09 * math.sin(a * 3 + seed) + 0.06 * math.sin(a * 7 - seed) + 0.05 * noise2(dx, dz, seed, 5))
        f = q / edge
        if f > 1:
            continue
        down = deep * (1 - f) ** 0.72 * (0.8 + 0.55 * noise3(dx, 0, dz, seed + 1, 5)) + 1.5
        for k in range(0, int(down) + 1):
            put(t, cx + dx, y - 1 - k, cz + dz, top if k == 0 else body)
        for k in range(clear):
            if t.get(cx + dx, y + k, cz + dz) is None:
                t.set(cx + dx, y + k, cz + dz, AIR)


def stepping_isles(t, c, r, turns, y0, seed, top, body, from_a):
    """Small isles in a rising bend from under the great one up to its north edge; a hop from one to the next."""
    n = -y0 // 1
    steps = max(6, int(n * 1.0))
    for k in range(steps + 1):
        f = k / steps
        a = from_a + (1 - f) * turns * math.tau
        rr = r + 5.5 + 2 * math.sin(k)
        yield round(c[0] + math.sin(a) * rr), round(y0 + (0 - y0) * f), round(c[1] - math.cos(a) * rr)


def climb(t, c, r, y0, seed, top, body, board, turns=0.5):
    """
    The way up to a floating lair: an unbroken stair of stone and boards that winds round under the rim, one step up for
    every two blocks along, resting on small isles, and a ladder from its foot to the ground.
    """
    along = max(1.0, r + 5)
    length = -y0 * 2
    turns = length / (math.tau * along)
    cells = {}
    for k in range(int(length * 2) + 1):
        s = k / 2                                             # blocks travelled down from the rim
        a = -s / along
        y2 = -int(s)                                          # half blocks under the top
        for q in (-1.6, -0.8, 0, 0.8, 1.6):
            x, z = round(c[0] + math.sin(a) * (along + q)), round(c[1] - math.cos(a) * (along + q))
            if (x, z) not in cells:
                cells[(x, z)] = y2
    for (x, z), y2 in cells.items():
        y = -1 + (y2 // 2)
        t.set(x, y, z, slab(board, "top" if y2 % 2 == 0 else "bottom"))
        for k in range(1, 5):
            if (t.get(x, y + k, z) or AIR)[0] != "air":
                t.set(x, y + k, z, AIR)
        if hash3(x, z, seed) % 9 == 0:
            put(t, x, y - 1, z, body)
    for s in range(14, int(length) - 6, 17):                  # isles under it
        a = -s / along
        x, z = round(c[0] + math.sin(a) * along), round(c[1] - math.cos(a) * along)
        y = -1 - (s + 1) // 2 - 1
        island(t, x, y, z, 3.4, 7, body, body, seed + s)
    a = -length / along
    return a, y0


# ======================================================================== B: the bird of the storm
def roc_eyrie(seed=341):
    w = d = 95
    t = Template("roc_eyrie", w, d, -34, 34)
    t.keep_all = True
    rnd, c, R = random.Random(seed), (47, 47), 35
    turf = mottle(seed, (6, GRASS), (2, MOSS), (2, st("stone")), scale=6)
    rocky = mottle(seed + 1, (5, st("stone")), (3, st("andesite")), (1, st("mossy_cobblestone")), scale=4)
    island(t, *(c[0], 0, c[1]), R, 30, turf, rocky, 3, clear=20)
    for dx, dz, q in disc(R * 1.2):                           # soil under the turf
        for y in (-2, -3):
            if t.get(c[0] + dx, y, c[1] + dz) not in (None, AIR) and t.get(c[0] + dx, -1, c[1] + dz) in (GRASS, MOSS):
                t.set(c[0] + dx, y, c[1] + dz, DIRT)
    # the nest: whole trunks laid round in a ring, low enough to step over in places
    skylog = lambda ax: st(P + "skywood_log", axis=ax)
    for k in range(46):
        a = math.tau * k / 46 + rnd.uniform(-0.05, 0.05)
        r = rnd.uniform(14.5, 18.0)
        x, z = c[0] + math.sin(a) * r, c[1] - math.cos(a) * r
        if abs(math.sin(a / 2)) < 0.17 or abs(math.cos(a / 2)) < 0.12:
            continue
        b = a + math.pi / 2 + rnd.uniform(-0.45, 0.45)
        n, y, up = rnd.randint(5, 9), rnd.choice((0, 0, 1, 1, 2)), rnd.uniform(-0.12, 0.28)
        ax = "x" if abs(math.sin(b)) > abs(math.cos(b)) else "z"
        for q in range(n):
            px, py, pz = round(x + math.sin(b) * (q - n / 2)), round(y + up * q), round(z - math.cos(b) * (q - n / 2))
            t.set(px, max(0, py), pz, rnd.choice((skylog(ax), st("stripped_oak_wood", axis=ax), skylog(ax))))
    for dx, dz, r in disc(13):
        if r < 12.5 and noise2(dx, dz, seed + 3, 4) > -0.5:
            put(t, c[0] + dx, -1, c[1] + dz, st("hay_block", axis="y") if (dx * 3 + dz) % 4 else st("white_wool"))
    # rods and dead trees the lightning goes to, and pale skywoods on the lee side
    for k, (x, z, f) in enumerate(ring_marks(c[0], c[1], 27, 9, 0.5)):
        h = 9 + hash3(k, seed) % 7
        limb(t, (x, 0, z), (x + rnd.randint(-2, 2), h, z + rnd.randint(-2, 2)), st("stripped_oak_wood", axis="y"))
        top = max((y for y in range(0, 30) for a in range(-3, 4) for b in range(-3, 4) if (t.get(x + a, y, z + b) or AIR)[0] == "stripped_oak_wood"), default=0)
        for a in range(-3, 4):
            for b in range(-3, 4):
                if (t.get(x + a, top, z + b) or AIR)[0] == "stripped_oak_wood":
                    t.set(x + a, top + 1, z + b, st("lightning_rod", facing="up", powered="false", waterlogged="false"))
        for q in range(3):
            a = rnd.uniform(0, math.tau)
            limb(t, (x, h - 2 - q * 2, z), (round(x + math.cos(a) * 3.5), h - q * 2, round(z + math.sin(a) * 3.5)), st("stripped_oak_wood", axis="x"))
    for a in (0.7, 1.9, 2.6, 3.9, 5.5):
        x, z = round(c[0] + math.sin(a) * 31), round(c[1] - math.cos(a) * 31)
        if t.get(x, -1, z) in (None, AIR):
            continue
        h = rnd.randint(6, 9)
        for y in range(0, h):
            t.set(x, y, z, skylog("y"))
        for dx in range(-3, 4):
            for dy in range(-1, 4):
                for dz in range(-3, 4):
                    if math.sqrt(dx * dx + (dy * 1.3) ** 2 + dz * dz) < 3.2 and t.get(x + dx, h + dy, z + dz) in (None, AIR):
                        t.set(x + dx, h + dy, z + dz, leaves(P + "skywood_leaves"))
                        if dy == -1 and rnd.random() < 0.4:
                            for q in range(1, rnd.randint(2, 4)):
                                if t.get(x + dx, h - 1 - q, z + dz) in (None, AIR):
                                    t.set(x + dx, h - 1 - q, z + dz, leaves(P + "skywood_leaves"))
    chest(t, c[0] + 8, 0, c[1] + 8, "north", LOOT)
    strew(t, rnd, floor_cells(t, c, 19, 36), 0.22, (st("short_grass"), st("azure_bluet"), st("cornflower"), st("short_grass")))
    a, y = climb(t, c, R, -30, seed, turf, rocky, P + "skywood", 0.5)
    foot(t, c, R + 5, a, y, rocky)
    picture(t, c[0] + 14, 0, c[1] - 26, "stormroc", rocky, B=st("cyan_terracotta"), W=st("gold_block"), L=st("sea_lantern"), E=st("ochre_froglight", axis="y"))
    heart(t, c[0], -1, c[1], "stormroc", "B", 58)
    return t


def foot(t, c, r, a, y, body):
    """The last landing of a stair in the air: a column of rock that runs down to the ground, with rungs on it."""
    x, z = round(c[0] + math.sin(a) * r), round(c[1] - math.cos(a) * r)
    for dx, dz, q in disc(3.4):
        for yy in range(t.ymin, y):
            if q < 1.6 + max(0, yy - (y - 5)) * 0.4 or dz == -1 and abs(dx) < 1:
                put(t, x + dx, yy, z + dz, body)
        put(t, x + dx, y - 1, z + dz, body)
        for k in range(0, 4):
            if t.get(x + dx, y + k, z + dz) in (None, AIR):
                t.set(x + dx, y + k, z + dz, AIR)
    rz = z - 2
    for yy in range(t.ymin, y):
        put(t, x, yy, rz + 1, body)
        t.set(x, yy, rz, st("ladder", facing="north", waterlogged="false"))
    t.add_mark("ladders", [x, rz, "north"])


# ======================================================================== A: the giant on the ice throne
def jarls_hall(seed=351):
    w = d = 111
    t = Template("jarls_hall", w, d, -5, 58)
    t.keep_all = True
    rnd, c, R = random.Random(seed), (55, 55), 52
    ice = mottle(seed, (5, st("packed_ice")), (3, st("blue_ice")), (1, st("snow_block")), scale=5)
    old = mottle(seed + 1, (4, st(P + "rime_stone")), (3, st(P + "rime_tile")), (2, st("deepslate_tiles")), scale=5)
    snow = mottle(seed + 2, (5, st("snow_block")), (3, st("packed_ice")), (2, st(P + "rime_tile")), scale=6)
    ground(t, c, R, snow, under=st("packed_ice"), high=30)
    for dx, dz, r in disc(47):                                # a floor of tiles with a great ring and eight rays in it
        ray = abs(math.sin(math.atan2(dz, dx) * 4)) * r
        if int(r) in (12, 13, 30, 31) or 13 < r < 30 and ray < 1.4:
            t.set(c[0] + dx, -1, c[1] + dz, st("blue_ice"))
        elif noise2(dx, dz, seed + 4, 7) > -0.1:
            put(t, c[0] + dx, -1, c[1] + dz, old)
    # twelve ribs that lean in and meet in a ring; two have come down
    n, ringy = 12, 50
    for k in range(n):
        a = math.tau * (k + 0.5) / n
        s, q = math.sin(a), -math.cos(a)
        at = lambda r, y: (c[0] + s * r, y, c[1] + q * r)
        whole = [at(50, -3), at(51, 12), at(46, 27), at(34, 40), at(20, 48), at(9, ringy)]
        if k in (3, 7):
            whole = whole[:3]
        rib(t, whole, ice, lambda f: 2.9 - 1.7 * f)
        rib(t, [at(47, -2), at(46, 6), at(49, 14)], old, lambda f: 1.6 - 0.9 * f)       # a foot of old stone
        if k in (3, 7):
            for j in range(4):
                rock(t, c[0] + s * (38 - j * 3) + rnd.uniform(-3, 3), 1, c[1] + q * (38 - j * 3) + rnd.uniform(-3, 3), 3.4 - j * 0.5, 2.2, 2.8 - j * 0.4, ice, seed + j)
        elif k not in (0, 11):                                # a curtain of ice between two ribs, thin, with holes
            b = math.tau * (k + 1) / n
            for u in range(-12, 13):
                g = b + u / 12 * math.tau / n * 0.5
                for y in range(-2, 24):
                    r = 50.5 - max(0, y - 12) * 0.32
                    edge = 23 - 13 * (1 - (u / 12) ** 2) + 4 * noise2(u + k * 40, y, seed + 6, 4)
                    if y > edge and y > 9 or noise3(u + k * 40, y, 0, seed + 7, 4) > 0.72 and y > 2:
                        continue
                    put(t, round(c[0] + math.sin(g) * r), y, round(c[1] - math.cos(g) * r), st("ice") if (u + y) % 7 == 0 else ice)
    for dx, dz, r in disc(10):
        if r > 7.6:
            for y in range(ringy - 1, ringy + 2):
                put(t, c[0] + dx, y, c[1] + dz, ice)
            if (dx + dz) % 2 == 0:
                for q in range(1, 2 + hash3(dx, dz, seed) % 7):
                    t.set(c[0] + dx, ringy - 1 - q, c[1] + dz, st("ice") if q < 2 else st("pointed_dripstone", thickness="frustum", vertical_direction="down", waterlogged="false") if False else st("packed_ice"))
    # the throne: a seat for someone ten blocks tall
    tz = c[1] + 40
    for i, r in enumerate((10, 8.5, 7)):
        for dx, dz, q in disc(r):
            t.set(c[0] + dx, i, tz + dz, old(dx, i, dz) if q < r - 0.7 else slab("deepslate_tile"))
    fill(t, c[0] - 4, 3, tz - 1, c[0] + 4, 7, tz + 4, old)
    fill(t, c[0] - 5, 3, tz + 4, c[0] + 5, 19, tz + 6, old)
    for s in (-1, 1):
        fill(t, c[0] + 5 * s, 3, tz - 2, c[0] + 6 * s, 10, tz + 5, old)
        fill(t, c[0] + 5 * s, 11, tz - 2, c[0] + 6 * s, 11, tz + 3, st("blue_ice"))
        rib(t, [(c[0] + 5 * s, 16, tz + 5), (c[0] + 9 * s, 22, tz + 4), (c[0] + 8 * s, 30, tz + 2)], BONE["y"], lambda f: 1.6 - 1.2 * f)
    for k in range(-4, 5):
        fill(t, c[0] + k, 20, tz + 5, c[0] + k, 21 + 5 - abs(k) + hash3(k, seed) % 3, tz + 5, ice)
    chest(t, c[0], 8, tz + 3, "north", LOOT)
    chest(t, c[0] + 8, 0, tz + 11, "north", LOOT)
    # his table guard, still standing in blocks of ice, and cold fires down the way
    for k, (x, z, f) in enumerate(ring_marks(c[0], c[1], 38, 16, 0.5)):
        if z < 20 and abs(x - c[0]) < 12 or z > tz - 14 and abs(x - c[0]) < 14:
            continue
        fill(t, x - 1, 0, z - 1, x + 1, 3, z + 1, st("ice"))
        fill(t, x, 0, z, x, 1, z, st("polished_deepslate"))
        t.set(x, 2, z, st("carved_pumpkin", facing="north") if False else st("bone_block", axis="y"))
        if k % 2:
            t.set(x + rnd.choice((-1, 1)), 4, z, st("snow", layers=rnd.randint(1, 4)))
    for z in range(4, 26, 7):
        for s in (-1, 1):
            x = c[0] + 9 * s
            for y in range(0, 4):
                t.set(x, y, z, st("deepslate_tile_wall") if y else st("deepslate_tiles"))
            t.set(x, 4, z, st("deepslate_tiles"))
            t.set(x, 5, z, SOUL_FIRE)
    strew(t, rnd, floor_cells(t, c, 40, 50), 0.12, (st("snow", layers=2), st("snow", layers=1), st(P + "rimebloom")))
    picture(t, c[0] - 17, 0, 14, "rime_jarl", old, B=st("light_blue_concrete"), W=st("snow_block"), L=st("blue_ice"), E=st("sea_lantern"))
    heart(t, c[0], -1, c[1], "rime_jarl", "A", 66)
    return t


# ======================================================================== A: the mother of wyverns
def matriarchs_slab(seed=361):
    w = d = 111
    t = Template("matriarchs_slab", w, d, -34, 36)
    t.keep_all = True
    rnd, c, R = random.Random(seed), (55, 55), 43
    top = mottle(seed, (4, GRASS), (3, st("stone")), (3, st("coarse_dirt")), scale=7)
    body = mottle(seed + 1, (5, st("tuff")), (3, st("andesite")), (2, st("smooth_basalt")), scale=5)
    island(t, c[0], 0, c[1], R, 27, top, body, 5, clear=24)
    # spires of basalt lean in round the rim like the bars of a cage; some are ribs of what she ate
    for k in range(17):
        a = math.tau * (k + 0.5) / 17 + rnd.uniform(-0.06, 0.06)
        if abs(math.sin(a / 2)) < 0.2:
            continue
        s, q, h = math.sin(a), -math.cos(a), rnd.uniform(13, 25)
        at = lambda r, y: (c[0] + s * r, y, c[1] + q * r)
        if k % 3 == 1:
            rib(t, [at(37, -1), at(40, h * 0.45), at(36, h * 0.8), at(29, h)], st(P + "rib_bone", axis="y"), lambda f: 1.5 - 1.1 * f)
        else:
            rib(t, [at(38, -4), at(39, h * 0.4), at(36, h)], mottle(seed + 5, (3, st("smooth_basalt")), (2, st("basalt", axis="y")), (1, st("tuff"))), lambda f: 2.7 - 2.3 * f)
    # the nest, against the south side, off the fighting ground
    nz = c[1] + 27
    for dx, dz, r in disc(11):
        if 7.2 < r < 10.6 and not (dz < -5 and abs(dx) < 4):
            for y in range(0, 2 + (hash3(dx, dz, seed) % 2)):
                t.set(c[0] + dx, y, nz + dz, rnd.choice((st("dark_oak_wood", axis="x"), st("spruce_wood", axis="z"), BONE["x"], st("mangrove_roots", waterlogged="false"))))
        elif r <= 7.2:
            t.set(c[0] + dx, -1, nz + dz, st("purple_terracotta") if (dx * dz) % 3 else st("hay_block", axis="y"))
    for dx, dz in ((-3, 1), (0, 3), (3, 0), (1, -2), (-2, -2)):
        t.set(c[0] + dx, 0, nz + dz, st(P + "gloomhollow_wyvern_egg"))
    # a whole ribcage lies across the west side
    for k in range(7):
        z, h = c[1] - 12 + k * 4, 8 - abs(k - 3)
        for s in (-1, 1):
            rib(t, [(c[0] - 27, 0, z), (c[0] - 27 + 5 * s, 3, z), (c[0] - 27 + 5 * s, h - 1, z + 1), (c[0] - 27 + 1 * s, h + 1, z + 1)], st(P + "rib_bone", axis="y"), lambda f: 0.7)
    for z in range(c[1] - 16, c[1] + 17):
        t.set(c[0] - 27, 0, z, BONE["z"])
    chest(t, c[0] + 9, 0, nz + 8, "north", LOOT)
    for _ in range(60):                                       # venom has eaten into the stone
        a, r = rnd.uniform(0, math.tau), rnd.uniform(4, 36)
        x, z = round(c[0] + math.sin(a) * r), round(c[1] + math.cos(a) * r)
        for dx, dz, q in disc(rnd.uniform(0.8, 1.9)):
            if t.get(x + dx, -1, z + dz) not in (None, AIR) and (x + dx, z + dz) != c:
                t.set(x + dx, -1, z + dz, rnd.choice((st("purple_terracotta"), st("obsidian"), st("tuff"))))
    strew(t, rnd, floor_cells(t, c, 8, 42), 0.08, (st("short_grass"), st("short_grass"), st("dead_bush")))
    a, y = climb(t, c, R, -26, seed, top, body, "cobbled_deepslate")
    foot(t, c, R + 5, a, y, body)
    picture(t, c[0] + 15, 0, c[1] - 32, "vyre", body, B=st("purple_concrete"), W=st("bone_block", axis="y"), L=st("bone_block", axis="y"), E=st("verdant_froglight", axis="y"))
    heart(t, c[0], -1, c[1], "vyre", "A", 66)
    return t


# ======================================================================== the lords that had no home
def mossback_hollow(seed=371):
    w = d = 97
    t = Template("mossback_hollow", w, d, -18, 34)
    t.keep_all = True
    t.mark("piers", False)
    rnd, c, F = random.Random(seed), (48, 48), -12            # F: the first free block over the hollow's floor
    wet = mottle(seed, (4, st("stone")), (3, st("mossy_cobblestone")), (2, MOSS), (1, st("tuff")), scale=5)
    green = mottle(seed + 1, (6, MOSS), (3, GRASS), (1, st("podzol", snowy="false")), scale=6)
    pool = lambda x, z: math.hypot((x - 48) / 1.5, z - 75) < 7.5 + noise2(x, z, seed + 2, 4)
    for x in range(w):
        for z in range(d):
            a = math.atan2(z - c[1], x - c[0])
            r = math.hypot(x - c[0], z - c[1])
            edge = 31 + 1.8 * math.sin(a * 4 + 2) + 1.4 * noise2(x, z, seed + 3, 6)
            ramp = abs(x - c[0] - 3 * math.sin(z / 8)) < 5.2 and z < 30
            if r > edge + 13 + 2 * noise2(x, z, seed + 9, 6) and not ramp:
                continue
            if r <= edge:
                h = F
            else:                                             # ledges up to the rim; higher at the back, where the water falls
                back = max(0.0, 1 - abs(x - 48) / 22) if z > 60 else 0
                h = F + int(min(12 + 14 * back, (r - edge) * (1.9 + 4 * back) + 2 * noise2(x, z, seed + 4, 5) + 2 * back))
                h = min(h, int(14 * back))
            if ramp and r > edge - 9:
                h = max(F, min(h, -int(z * 0.44)))
            fill(t, x, -18, z, x, h - 2, z, wet)
            put(t, x, h - 1, z, green if noise2(x, z, seed + 5, 6) > -0.55 and h - F < 25 else wet)
            for y in range(h, 34):
                t.set(x, y, z, AIR)
            if pool(x, z) and h == F:
                t.set(x, F - 1, z, WATER)
                t.set(x, F - 2, z, WATER)
                t.set(x, F - 3, z, wet(x, 0, z))
    for x in range(44, 53):                                   # the fall: from a lip under the oaks down into the pool
        for z in range(d - 1, 60, -1):
            tops = [y for y in range(-18, 34) if t.get(x, y, z) not in (None, AIR)]
            if not tops:
                continue
            if max(tops) <= F or t.get(x, F, z) == AIR:
                for y in range(F, 12 - abs(x - 48) // 2):
                    if t.get(x, y, z) == AIR:
                        t.set(x, y, z, st("water", level=8) if y > F - 1 else WATER)
                t.set(x, 12 - abs(x - 48) // 2, z, WATER)
                for q in range(1, 6):
                    if z + q < d and t.get(x, 11 - abs(x - 48) // 2, z + q) not in (None,):
                        t.set(x, 12 - abs(x - 48) // 2, z + q, WATER)
                        t.set(x, 11 - abs(x - 48) // 2, z + q, wet(x, 1, z))
                break
    # giant oaks on the rim lean over it
    oak = dict(trunk="oak", crown=("oak", "oak", "azalea"))
    solid = lambda x, y, z: (t.get(x, y, z) or AIR)[0] in ("grass_block", "dirt", "moss_block", "podzol", "stone", "mossy_cobblestone", "tuff")
    keep = lambda x, z: math.hypot(x - c[0], z - c[1]) < 24 or abs(x - 48) < 8 and (z < 30 or z > 66)
    for a in (0.55, 1.15, 1.8, 2.45, 3.85, 4.5, 5.1, 5.75):
        x, z = round(c[0] + math.sin(a) * 40), round(c[1] - math.cos(a) * 40)
        ys = [y for y in range(-18, 20) if solid(x, y, z)]
        if ys:
            rooted_tree(t, x, max(ys) + 1, z, rnd.randint(13, 17), oak, rnd, solid, keep)
    for k in range(9):                                        # shells of the old ones before him, green mounds now
        a, r = rnd.uniform(0, math.tau), rnd.uniform(24, 29)
        x, z = c[0] + math.sin(a) * r, c[1] - math.cos(a) * r
        if z < 32 or z > 62:
            continue
        rock(t, x, F, z, 3.4, 2.4, 2.9, wet, seed + k, rough=0.1)
    cells = [(x, y + 1, z) for (x, y, z), s in list(t.c.items()) if s in (MOSS, GRASS)]
    strew(t, rnd, cells, 0.16, (st("fern"), st("short_grass"), st("moss_carpet"), st("azalea"), st(P + "dewcup"), st("fern")))
    chest(t, 60, F, 74, "north", LOOT)
    for q in range(0, 5):
        if t.get(60, F + q, 74) not in (None, AIR) and t.get(60, F + q, 74)[0] != "chest":
            t.set(60, F + q, 74, AIR)
    picture(t, c[0] + 15, F, 27, "old_mossback", wet, A=MOSS, B=st("mud_bricks"), E=st("ochre_froglight", axis="y"))
    heart(t, c[0], F - 1, c[1], "old_mossback", "D", 44)
    return t


def spore_cavern(seed=381):
    w, d = 97, 103
    t = Template("spore_cavern", w, d, -5, 40)
    t.keep_all = True
    rnd, c, R = random.Random(seed), (48, 54), 36
    skin = mottle(seed, (6, st("red_mushroom_block")), (2, st("brown_mushroom_block")), (1, st("mushroom_stem")), scale=6)
    flesh = mottle(seed + 1, (5, st("mushroom_stem")), (2, st(P + "glowcap_gills")), scale=3)
    rot = mottle(seed + 2, (5, st("mycelium", snowy="false")), (3, st("podzol", snowy="false")), (2, MOSS), scale=6)
    ground(t, c, R + 7, rot, shape=lambda x, z: abs(x - c[0]) < 7 and z < 18)
    # the cap: a low dome, torn open at the front, along one side and at its crown
    for dx, dz, r in disc(R + 3):
        a = math.atan2(dx, -dz)
        for y in range(-2, 34):
            q = math.sqrt(r * r + (max(0, y) * 1.22) ** 2)
            if not R - 2.4 <= q <= R + 1.6:
                continue
            tear = noise3(dx, y, dz, seed + 3, 7)
            if abs(a) < 0.3 + 0.02 * y and y < 17 or tear > 0.70 or y > 24 and tear > 0.5 or abs(a - 1.9) < 0.22 and 2 < y < 14 and tear > 0.36:
                continue
            spot = noise3(dx, y * 1.2, dz, seed + 4, 5) > 0.66
            put(t, c[0] + dx, y, c[1] + dz, (st("mushroom_stem") if spot else skin) if q > R - 0.4 else flesh)
        ray = abs(math.sin(a * 22))                           # gills hang from the roof
        if r < R - 5 and ray < 0.25:
            roof_y = int(math.sqrt(max(0, (R - 2.4) ** 2 - r * r)) / 1.22)
            for y in range(max(12, roof_y - 4), roof_y + 1):
                if t.get(c[0] + dx, roof_y + 1, c[1] + dz) not in (None, AIR):
                    t.set(c[0] + dx, y, c[1] + dz, st(P + "glowcap_gills"))
    # its stem broke off and lies at the back, with rot in it
    rib(t, [(c[0] - 14, 3, c[1] + 30), (c[0] + 6, 6, c[1] + 36), (c[0] + 26, 5, c[1] + 40), (c[0] + 40, 3, c[1] + 34)], st("mushroom_stem"), lambda f: 5.6 - 1.8 * f)
    # stalks and shelves inside, small caps outside
    for k, (x, z, f) in enumerate(ring_marks(c[0], c[1], 29, 13, 0.5)):
        if z < 34 and abs(x - c[0]) < 12:
            continue
        h = 5 + hash3(k, seed) % 9
        limb(t, (x, 0, z), (x + rnd.randint(-1, 1), h, z + rnd.randint(-1, 1)), st("mushroom_stem"))
        for dx, dz, r in disc(rnd.uniform(2, 3.6)):
            t.set(x + dx, h + (0 if r > 2 else 1), z + dz, st("shroomlight") if r < 0.7 else rnd.choice((st("red_mushroom_block"), st("brown_mushroom_block"))))
    for (x, y, z), s in list(t.c.items()):
        if s[0] in ("mushroom_stem", P + "glowcap_gills") and 2 < y < 20 and hash3(x, y, z, seed) % 60 == 0:
            for f, (dx, dz) in DIRS.items():
                if t.get(x + dx, y, z + dz) == AIR:
                    t.set(x + dx, y, z + dz, st(P + "glowcap_shelf", facing=f))
                    break
    for a, r in ((2.6, 27), (3.5, 28), (4.3, 27)):            # cocoons of white thread
        rock(t, c[0] + math.sin(a) * r, 2, c[1] - math.cos(a) * r, 1.8, 2.8, 1.8, st("white_wool"), seed, rough=0.1)
    strew(t, rnd, floor_cells(t, c, 3, 41), 0.09, (st("red_mushroom"), st("brown_mushroom"), st("brown_mushroom"), st("fern")))
    chest(t, c[0] - 8, 0, c[1] + 27, "north", LOOT)
    picture(t, c[0] - 13, 0, 8, "spore_mother", st("mud_bricks"), W=st("red_mushroom_block"), B=st("mushroom_stem"), L=st("shroomlight"), E=st("verdant_froglight", axis="y"))
    ground_fix(t, c[0] - 13, 8, rot, 7)
    heart(t, c[0], -1, c[1], "spore_mother", "C", 48)
    return t


def warbosss_camp(seed=391):
    w = d = 109
    t = Template("warbosss_camp", w, d, -4, 30)
    t.keep_all = True
    rnd, c, R = random.Random(seed), (54, 54), 49
    mud = mottle(seed, (5, st("coarse_dirt")), (3, st("packed_mud")), (2, st("dirt_path")), (1, st("gravel")), scale=6)
    ground(t, c, R, mud, high=22, shape=lambda x, z: abs(x - c[0]) < 6 and z < 10)
    pole, hide = st(P + "thornwood_log", axis="y"), st(P + "hide_wall")
    # two rows of sharpened trunks, and four towers on legs
    for x, z in sorted({(c[0] + round(math.sin(k / 420 * math.tau) * 46), c[1] - round(math.cos(k / 420 * math.tau) * 46)) for k in range(420)}):
        if abs(x - c[0]) < 6 and z < c[1]:
            continue
        h = 6 + hash3(x, z, seed) % 4
        for y in range(-2, h):
            t.set(x, y, z, pole)
        t.set(x, h, z, st(P + "palisade", tip="true"))
    for a in (0.18, -0.18, 1.6, 3.0, 4.55):
        x, z = round(c[0] + math.sin(a) * 42), round(c[1] - math.cos(a) * 42)
        for sx in (-2, 2):
            for sz in (-2, 2):
                for y in range(-2, 15):
                    t.set(x + sx, y, z + sz, pole)
        for dx in range(-3, 4):
            for dz in range(-3, 4):
                t.set(x + dx, 10, z + dz, st("dark_oak_planks"))
                if max(abs(dx), abs(dz)) == 3:
                    t.set(x + dx, 11, z + dz, hide if (dx + dz) % 3 else st(P + "palisade", tip="true"))
        for k in range(4):
            for dx in range(-3 + k, 4 - k):
                for dz in range(-3 + k, 4 - k):
                    if max(abs(dx), abs(dz)) == 3 - k:
                        t.set(x + dx, 15 + k, z + dz, hide)
        for y in range(0, 11):
            t.set(x, y, z + 1, st("ladder", facing="north", waterlogged="false"))
            t.set(x, y, z + 2, pole)
        t.set(x + 1, 11, z, FIRE)
    # hide tents round the yard: cones on bent poles, their mouths to the fire
    for a, r, q in ((0.85, 37, 6), (1.95, 37, 5), (2.45, 38, 6.5), (3.85, 38, 6.5), (4.95, 37, 5), (5.45, 37, 6), (1.3, 38, 4.5)):
        x, z = c[0] + math.sin(a) * r, c[1] - math.cos(a) * r
        h = int(q * 1.7)
        for y in range(0, h + 3):
            rr = q * (1 - y / (h + 1)) ** 0.8 if y <= h else 0
            for dx, dz, e in disc(q + 1):
                if y <= h and rr - 1.1 < e <= rr + 0.2:
                    toward = (dx * -math.sin(a) + dz * math.cos(a)) / max(0.1, e)
                    if toward > 0.82 and y < 4:
                        continue
                    t.set(round(x) + dx, y, round(z) + dz, hide if (int(math.atan2(dz, dx) * 3) + y // 4) % 5 else st("red_terracotta"))
        t.set(round(x), h + 1, round(z), pole)
        t.set(round(x), h + 2, round(z), st(P + "palisade", tip="true"))
        t.set(round(x), 0, round(z), st("red_bed", part="head", facing="north", occupied="false") if False else st("brown_carpet"))
    # the throne: a dais of skulls and tusks under a rack of standards
    tz = c[1] + 35
    for i, r in enumerate((8, 6.6)):
        for dx, dz, e in disc(r):
            t.set(c[0] + dx, i, tz + dz, st("red_nether_bricks") if e < r - 0.7 else slab("red_nether_brick"))
    fill(t, c[0] - 2, 2, tz, c[0] + 2, 4, tz + 2, BONE["y"])
    fill(t, c[0] - 3, 2, tz + 3, c[0] + 3, 10, tz + 3, st("dark_oak_wood", axis="y"))
    for s in (-1, 1):
        fill(t, c[0] + 3 * s, 2, tz, c[0] + 3 * s, 6, tz + 2, BONE["y"])
        rib(t, [(c[0] + 4 * s, 2, tz + 3), (c[0] + 8 * s, 8, tz + 2), (c[0] + 7 * s, 14, tz), (c[0] + 4 * s, 17, tz - 2)], BONE["y"], lambda f: 1.4 - 1.0 * f)
        t.set(c[0] + 6 * s, 2, tz - 2, st(P + "war_brazier"))
        t.set(c[0] + 10 * s, 0, tz - 3, st(P + "war_drum"))
        t.set(c[0] + 12 * s, 0, tz - 1, st(P + "war_drum"))
    for dx in (-2, 0, 2):
        t.set(c[0] + dx, 11, tz + 3, st("skeleton_skull", rotation="8", powered="false"))
        t.set(c[0] + dx, 8, tz + 2, st("red_wall_banner", facing="north"))
    # the fire pit is off the middle; racks, cages, and stakes with the heads of rivals
    for x, z in ((c[0] - 22, c[1] - 6), (c[0] + 22, c[1] - 6)):
        for dx, dz, e in disc(3.3):
            t.set(x + dx, 0, z + dz, st("blackstone") if e > 2.4 else FIRE)
            if e <= 2.4:
                t.set(x + dx, -1, z + dz, st("magma_block") if e < 1.5 else st("blackstone"))
    for k, (x, z, f) in enumerate(ring_marks(c[0], c[1], 31, 14, 0.5)):
        if abs(x - c[0]) < 9 and z < c[1] or abs(x - c[0]) < 14 and z > c[1] or t.get(x, 0, z) != AIR:
            continue
        if k % 3 == 0:
            t.set(x, 0, z, st(P + "debtor_cage"))
        elif k % 3 == 1:
            t.set(x, 0, z, pole)
            t.set(x, 1, z, pole)
            t.set(x, 2, z, st("skeleton_skull", rotation=str(hash3(k) % 16), powered="false"))
        else:
            t.set(x, 0, z, st(P + "torn_standard", facing="north"))
    # the gate: two tusks as tall as a house
    for s in (-1, 1):
        rib(t, [(c[0] + 7 * s, -2, 8), (c[0] + 9 * s, 7, 7), (c[0] + 7 * s, 14, 7), (c[0] + 2 * s, 18, 8)], BONE["y"], lambda f: 1.9 - 1.5 * f)
        t.set(c[0] + 5 * s, 0, 3, st(P + "war_brazier"))
    chest(t, c[0] - 5, 0, tz + 9, "north", LOOT)
    chest(t, c[0] + 5, 0, tz + 9, "north", LOOT)
    strew(t, rnd, floor_cells(t, c, 5, 44), 0.03, (st("dead_bush"), st("skeleton_skull", rotation="3", powered="false"), st("dead_bush")))
    picture(t, c[0] + 15, 0, 14, "orc_warboss", st("polished_blackstone"), B=st("green_terracotta"), A=st("red_terracotta"), W=st("bone_block", axis="y"), L=st("bone_block", axis="y"), E=st("ochre_froglight", axis="y"))
    heart(t, c[0], -1, c[1], "orc_warboss", "B", 54)
    return t


BUILDERS = {f.__name__: f for f in (dawnantler_glade, goldhide_den, needle_canyon, fox_shrine, roc_eyrie, jarls_hall, matriarchs_slab, mossback_hollow, spore_cavern, warbosss_camp)}
PLACES = {
    "dawnantler_glade": ([P + "elderwood"], dict(base="median", max_relief=22, blend=12, water_share=4), 40, 16),
    "goldhide_den": ([P + "baobab_savanna"], dict(base="median", max_relief=18, blend=12, water_share=4), 40, 16),
    "needle_canyon": ([P + "tsingy"], dict(base="median", max_relief=30, blend=12, water_share=4), 34, 14),
    "fox_shrine": ([P + "spirit_bamboo"], dict(base="median", max_relief=24, blend=12, water_share=4), 34, 14),
    "roc_eyrie": ([P + "skyfall_isles"], dict(site="sky", hang=44, max_relief=30), 34, 14),
    "jarls_hall": ([P + "ice_cathedral"], dict(base="median", max_relief=30, blend=12, water_share=6), 34, 14),
    "matriarchs_slab": ([P + "shattered_plateau"], dict(site="sky", base="plateau", hang=30, max_relief=400), 34, 14),
    "mossback_hollow": ([P + "cloud_forest"], dict(base="low", max_relief=26, blend=12), 40, 16),
    "spore_cavern": ([P + "capwood"], dict(base="median", max_relief=18, blend=12, water_share=6), 40, 16),
    "warbosss_camp": ([P + "bloodmoon_steppe"], dict(base="median", max_relief=22, blend=12, water_share=4), 40, 16),
}


def write_loot():
    """What the lords' victims carried."""
    import json

    def e(item, weight, lo=1, hi=1):
        return {"type": "minecraft:item", "name": item if ":" in item else V + item, "weight": weight,
                "functions": [{"function": "minecraft:set_count", "count": {"type": "minecraft:uniform", "min": lo, "max": hi}}]}
    table = {"type": "minecraft:chest", "pools": [
        {"rolls": {"type": "minecraft:uniform", "min": 5, "max": 8},
         "entries": [e("gold_ingot", 10, 2, 6), e("iron_ingot", 9, 3, 8), e("emerald", 9, 1, 5), e("arrow", 8, 6, 18), e("bone", 8, 2, 6), e("cooked_beef", 7, 2, 6),
                     e("leather", 6, 2, 5), e("torch", 6, 4, 12), e("name_tag", 2)]},
        {"rolls": 2, "entries": [e("diamond", 7, 1, 3), e("golden_apple", 7, 1, 2), e("experience_bottle", 8, 3, 8), e(P + "mana_crystal", 8, 1, 4)]}]}
    (OUT.parent / "loot_table/chests/lord_lair.json").write_text(json.dumps(table, indent=2) + "\n")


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
            preview(t, f"{where}/{tid}.png", views=("nw", "se"), scale=4, crop_below=t.ymin)
    gb.PLACES = PLACES
    gb.write_places()
    write_loot()


if __name__ == "__main__":
    main()
