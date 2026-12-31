"""Where the Cyclops and the titan live (DESIGN-DOCUMENT §36t, §36u), as data for LandmarkTemplate.java.

  cyclops_island  a lone rock in the open sea with a landing beach, a cave under its hill, a sheep pen, a hoard and the
                  timbers of ships that came too near (site "island")
  titans_pit      a sunken round court, the chains' great anchors round its rim, and Kronos in the middle, in it to the hips

Run:  python tools/worldgen/titan_places.py [--preview OUT_DIR] [name ...]
"""
import json
import math
import random
import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))
import grand_builds as gb  # noqa: E402
import god_halls as gh  # noqa: E402,F401  (its colours for the preview)
from grand_builds import HANG, OUT, P, V, chest, mottle, put, ring_marks  # noqa: E402
from landmarks import WATER, noise2, noise3, slab, stairs  # noqa: E402
from stationkit import AIR, Template, preview, st  # noqa: E402

FIRE = st("campfire", facing="north", lit="true", signal_fire="false", waterlogged="false")


def cyclops_island(seed=241):
    w = d = 87
    t = Template("cyclops_island", w, d, -34, 34)
    t.keep_all = True
    rnd = random.Random(seed)
    c = 43
    rock = mottle(seed, (5, st("stone")), (3, st("andesite")), (2, st("tuff")), (1, st("cobblestone")), scale=5)
    cliff = mottle(seed + 1, (4, st("stone")), (3, st("andesite")), (2, st("mossy_cobblestone")), scale=4)
    beach = mottle(seed + 2, (4, st("gravel")), (3, st("sand")), (1, st("stone")), scale=5)
    grass, dirt = st("grass_block", snowy="false"), st("dirt")
    hx, hz, HR = c, c + 15, 18                                                # the hill with the cave in it

    def ground(x, z):
        """Height of the land (its top block), or None in the water."""
        dx, dz = x - c, z - c
        a, r = math.atan2(dz, dx), math.hypot(dx, dz)
        edge = 34 + 3.5 * noise2(int(math.cos(a) * 18), int(math.sin(a) * 18), seed, 9) + 2 * math.sin(a * 3 + 1)
        north = max(0.0, -dz / max(1, r))                                    # the beach runs down on the north side
        inland = edge - r
        if inland < 0:
            return None
        shore = min(inland * (0.35 if north > 0.75 else 1.6), 5.0)
        g = shore + 0.7 * noise2(x, z, seed + 3, 11)
        h = math.hypot(x - hx, (z - hz) * 1.05)
        if h < HR:                                                          # the hill
            g = max(g, 5 + 15.5 * math.sqrt(max(0, 1 - (h / HR) ** 2)) + 2.2 * noise2(x, z, seed + 4, 6))
        return max(0, int(round(g)))

    land = {}
    for x in range(w):
        for z in range(d):
            g = ground(x, z)
            dx, dz = x - c, z - c
            r = math.hypot(dx, dz)
            if g is None:                                                     # under water it widens like any stump of rock
                a = math.atan2(dz, dx)
                edge = 34 + 3.5 * noise2(int(math.cos(a) * 18), int(math.sin(a) * 18), seed, 9) + 2 * math.sin(a * 3 + 1)
                top = -int((r - edge) * 3.2 + 2 + 2 * noise2(x, z, seed + 6, 5))
                if r > c or top < -33:
                    continue
                for y in range(-34, top + 1):
                    put(t, x, y, z, cliff)
                for y in range(top + 1, 0):
                    t.set(x, y, z, WATER)
                continue
            land[x, z] = g
            for y in range(-34, g + 1):
                put(t, x, y, z, rock if y < g - 2 else dirt)
            steep = max(abs((ground(x + ox, z + oz) or 0) - g) for ox, oz in ((1, 0), (-1, 0), (0, 1), (0, -1)))
            if g <= 2 and dz < 0:
                for y in range(g - 2, g + 1):
                    put(t, x, y, z, beach)
            elif steep > 1:
                for y in range(g - 3, g + 1):
                    put(t, x, y, z, cliff)
            else:
                t.set(x, g, z, grass)
            for y in range(g + 1, 34):
                t.set(x, y, z, AIR)

    # the cave: wide enough for him to turn round in, floor level with the meadow before it
    F = 5
    for x in range(hx - 13, hx + 14):
        for z in range(c - 4, hz + 14):
            into = (z - (c - 3)) / 27
            half = 6.0 + 5.0 * math.sin(min(1, max(0, into)) * math.pi) + 0.8 * noise2(z, 5, seed + 7, 4)
            off = abs(x - hx)
            if off > half or z > hz + 11:
                continue
            roof = F + 12.4 * math.sqrt(max(0, 1 - (off / (half + 0.4)) ** 2)) + 0.8 * noise3(x, 3, z, seed + 8, 4)
            for y in range(F + 1, int(roof) + 1):
                t.set(x, y, z, AIR)
            put(t, x, F, z, mottle(seed + 9, (3, st("coarse_dirt")), (2, st("gravel")), (2, st("packed_mud")), scale=4))
            for y in range(F - 3, F):
                put(t, x, y, z, rock)
    # the meadow before the cave is trodden flat
    for (x, z), g in land.items():
        dx, dz = x - c, z - (c - 12)
        if math.hypot(dx, dz * 1.15) < 15.5 and z < c:
            for y in range(g - 2, F):
                put(t, x, y, z, dirt)
            put(t, x, F, z, mottle(seed + 10, (4, grass), (2, st("coarse_dirt")), (1, st("dirt_path")), scale=4))
            for y in range(F + 1, 34):
                t.set(x, y, z, AIR)
            land[x, z] = F
    # a sheep pen of rough stone to the west of the cave mouth
    wall = st("mossy_cobblestone_wall", up="true", north="none", south="none", east="none", west="none", waterlogged="false")
    px, pz = c - 17, c - 5
    for dx in range(-7, 8):
        for dz in range(-6, 7):
            x, z = px + dx, pz + dz
            for y in range(F - 5, F):
                put(t, x, y, z, dirt)
            t.set(x, F, z, grass)
            for y in range(F + 1, 30):
                t.set(x, y, z, AIR)
            if abs(dx) == 7 or abs(dz) == 6:
                if dz == 0 and dx == 7:
                    t.set(x, F + 1, z, st("spruce_fence_gate", facing="east", open="false", in_wall="true", powered="false"))
                    continue
                put(t, x, F + 1, z, mottle(seed + 11, (2, st("cobblestone")), (2, st("mossy_cobblestone")), scale=3))
                if (dx + dz) % 3:
                    t.set(x, F + 2, z, wall)
    for ox, oz in ((-4, -3), (2, 2), (-2, 3), (4, -2), (0, 0), (-5, 1)):
        t.add_mark("mobs", [px + ox, F + 1, pz + oz, "minecraft:sheep"])
    for ox, oz in ((-6, -5), (-5, -5), (-6, -4)):
        t.set(px + ox, F + 1, pz + oz, st("hay_block", axis="y"))
    # in the cave: his hearth, his bed of fleeces, cheeses, the hoard and the olive trunk he left to dry
    t.set(hx, F + 1, hz - 4, FIRE)
    for ox, oz in ((-1, 0), (1, 0), (0, 1), (0, -1), (1, 1), (-1, 1), (1, -1), (-1, -1)):
        t.set(hx + ox, F, hz - 4 + oz, st("cobblestone"))
    for ox in range(-4, 5):
        for oz in range(6, 10):
            if abs(ox) + oz < 12:
                t.set(hx + ox, F + 1, hz + oz, st(("white", "brown", "light_gray")[(ox * 3 + oz) % 3] + "_wool"))
    for ox, oz, y in ((7, 3, 1), (7, 4, 1), (7, 3, 2), (8, 2, 1)):
        t.set(hx + ox, F + y, hz + oz, st("honeycomb_block"))
    chest(t, hx - 7, F + 1, hz + 3, "east", P + "chests/cyclops_hoard")
    chest(t, hx - 7, F + 1, hz + 5, "east", P + "chests/cyclops_hoard")
    for ox, oz, s in ((-8, 2, "gold_block"), (-8, 4, "raw_gold_block"), (-7, 1, "decorated_pot"), (-6, 6, "skeleton_skull"), (6, -1, "bone_block"), (5, 0, "skeleton_skull")):
        kw = {"decorated_pot": dict(facing="east", cracked="false", waterlogged="false"), "skeleton_skull": dict(rotation="3", powered="false"), "bone_block": dict(axis="x")}.get(s, {})
        t.set(hx + ox, F + 1, hz + oz, st(s, **kw))
    for i in range(7):                                                      # the olive trunk (the stake is cut from it)
        t.set(hx + 5, F + 1, hz - 8 + i, st("jungle_log" if i < 6 else "stripped_jungle_log", axis="z"))
    # what is left of ships: ribs on the beach, a mast, planks between the stones
    wood, rib = mottle(seed + 12, (3, st("spruce_planks")), (2, st("dark_oak_planks")), scale=3), st("spruce_log", axis="y")
    for sx, sz, turn in ((c + 12, 14, 0.4), (c - 13, 17, -0.7)):
        for i in range(-6, 7):
            for s in (-1, 1):
                x, z = sx + i * math.cos(turn) - s * 2.6 * math.sin(turn), sz + i * math.sin(turn) + s * 2.6 * math.cos(turn)
                x, z = int(round(x)), int(round(z))
                g = land.get((x, z), 0)
                if i % 2 == 0:
                    for y in range(g + 1, g + 2 + rnd.randint(1, 4 - abs(i) // 3)):
                        t.set(x, y, z, rib)
                elif rnd.random() < 0.6:
                    put(t, x, g + 1, z, wood)
            x, z = int(round(sx + i * math.cos(turn))), int(round(sz + i * math.sin(turn)))
            if rnd.random() < 0.8:
                put(t, x, land.get((x, z), 0), z, wood)
    for i in range(9):
        x, z = c + 3 + i, 20 - i // 3
        t.set(x, land.get((x, z), 0) + 1, z, st("spruce_log", axis="x"))
    # wind-bent olive trees and boulders, his ammunition
    for x, z in ((c + 20, c - 4), (c + 25, c + 6), (c - 26, c + 9), (c + 18, c + 24), (c - 17, c + 23)):
        g = land.get((x, z))
        if g is None or g > 9:
            continue
        for y in range(g + 1, g + 5):
            t.set(x + (y - g) // 3, y, z, st("jungle_log", axis="y"))
        for ox in range(-3, 4):
            for oz in range(-3, 4):
                for oy in range(0, 3):
                    if ox * ox + oz * oz + oy * oy * 3 < 11 + rnd.random() * 3 and (x + 1 + ox, z + oz) in land:
                        t.set(x + 1 + ox, g + 4 + oy, z + oz, st("azalea_leaves", persistent="true", distance="1", waterlogged="false"))
    for x, z in ((c + 13, c - 16), (c + 15, c - 13), (c - 9, c - 22), (c + 17, c - 9)):
        g = land.get((x, z), 1)
        for ox in range(-1, 2):
            for oz in range(-1, 2):
                for oy in range(0, 3):
                    if abs(ox) + abs(oz) + max(0, oy - 1) < 3:
                        put(t, x + ox, g + oy, z + oz, rock)
    for (x, z), g in land.items():
        if t.get(x, g, z) == grass and t.get(x, g + 1, z) == AIR and rnd.random() < 0.22:
            t.set(x, g + 1, z, st(rnd.choice(["short_grass"] * 6 + ["fern", "dandelion", "oxeye_daisy"])))
    t.add_mark("mobs", [c, F + 1, c - 9, P + "polyphemus"])
    return t


def titans_pit(seed=251):
    w = d = 91
    t = Template("titans_pit", w, d, -11, 30)
    t.keep_all = True
    rnd = random.Random(seed)
    c, R, F = 45, 36, -7                                                      # F: the floor's top block
    stone = mottle(seed, (5, st("deepslate_tiles")), (3, st("polished_deepslate")), (2, st("cracked_deepslate_tiles")), (1, st("tuff_bricks")), scale=5)
    old = mottle(seed + 1, (4, st("tuff_bricks")), (3, st("polished_tuff")), (2, st("mossy_stone_bricks")), (1, st("tuff")), scale=4)
    raw = mottle(seed + 2, (3, st("tuff")), (3, st("deepslate", axis="y")), (2, st("stone")), scale=5)
    gold = mottle(seed + 3, (2, st("gold_block")), (3, st("cut_copper")), (2, st("exposed_cut_copper")), scale=3)
    sand = mottle(seed + 4, (4, st("sand")), (1, st("sandstone")), scale=4)
    for x in range(w):
        for z in range(d):
            dx, dz = x - c, z - c
            r, a = math.hypot(dx, dz), math.atan2(dx, -dz) / math.tau % 1.0
            if r > R + 7.4:
                continue
            for y in range(-11, F):
                put(t, x, y, z, raw)
            for y in range(F + 1, 30):
                if r <= R + 5 or y > 1:
                    t.set(x, y, z, AIR)
            if r <= R:
                put(t, x, F, z, stone)
                hour = (a * 12) % 1.0
                if 11.5 < r < 13 or 27 < r < 28.4:                             # a dial: two rings and twelve strokes
                    put(t, x, F, z, old)
                elif 14 < r < 26.5 and min(hour, 1 - hour) * math.tau * r / 12 < (1.1 if int(round(a * 12)) % 3 == 0 else 0.6):
                    put(t, x, F, z, gold)
                elif noise2(x, z, seed + 5, 7) > 0.52:
                    put(t, x, F, z, sand)
                if r < 9.6:                                                 # broken ground where he goes in
                    put(t, x, F, z, raw)
                    if r > 6.5 and noise2(x, z, seed + 6, 3) > -0.1:
                        for y in range(F + 1, F + 2 + int(r > 7.5 and rnd.random() < 0.5)):
                            put(t, x, y, z, raw)
            else:                                                           # the wall leans out in steps up to the rim
                step = min(3, int((r - R) / 1.9))
                top = (F + 3, F + 5, 0, 0)[step]
                for y in range(F, top + 1):
                    put(t, x, y, z, old if y < top else stone)
                if step == 3 and (a * 48) % 1.0 > 0.35 and noise2(int(a * 60), 7, seed + 7, 3) > -0.35:
                    put(t, x, 1, z, old)
    # four stairs down
    for gx, gz, f in ((0, -1, "north"), (1, 0, "east"), (0, 1, "south"), (-1, 0, "west")):
        for q in range(R - 7, R + 8):
            for s in range(-4, 5):
                x, z = c + gx * q + (s if gx == 0 else 0), c + gz * q + (s if gz == 0 else 0)
                if not (0 <= x < w and 0 <= z < d):
                    continue
                h = min(0, F + max(0, q - (R - 6)))
                for y in range(F, h):
                    put(t, x, y, z, old)
                for y in range(h, 12):
                    t.set(x, y, z, AIR)
                if abs(s) == 4:
                    for y in range(F, h + 2):
                        put(t, x, y, z, stone)
                elif R - 6 < q <= R + 1:
                    t.set(x, h, z, stairs("tuff_brick_stairs", f))
                    put(t, x, h - 1, z, old)
                else:
                    put(t, x, h, z, stone)
    # eight great anchors, their chains run to the middle and lie broken
    link = st("iron_block")
    for x, z, f in ring_marks(c, c, R - 2, 8, 0.5):
        dx, dz = c - x, c - z
        n = math.hypot(dx, dz)
        dx, dz = dx / n, dz / n
        for ox in range(-2, 3):
            for oz in range(-2, 3):
                for y in range(F + 1, 6 - (abs(ox) + abs(oz) > 3) * 3 - (abs(ox) == 2 and abs(oz) == 2) * 2):
                    put(t, x + ox, y, z + oz, stone if y % 4 else old)
        for y in (7, 8):
            put(t, x, y - 1, z, gold)
        for i in range(3, 5 + rnd.randint(5, 13)):
            px, pz = x + dx * i, z + dz * i
            y = F + 1 + max(0, 7 - i)
            for q in ((0, 0),) if i % 3 == 1 else ((-1, 1), (1, -1)) if abs(dx) > abs(dz) else ((1, 0), (-1, 0)):
                t.set(int(round(px + q[0] * abs(dz))), y, int(round(pz + (q[1] or q[0]) * abs(dx))), link if (i + q[0]) % 4 else st("raw_iron_block"))
    # fallen columns to hide behind when the arm comes round
    for x, z, f in ring_marks(c, c, 24, 7, 0.2):
        h = rnd.randint(1, 3)
        for ox in range(-1, 2):
            for oz in range(-1, 2):
                if abs(ox) + abs(oz) < 2:
                    for y in range(F + 1, F + 1 + h):
                        put(t, x + ox, y, z + oz, st("polished_tuff"))
    for x, z, f in ring_marks(c, c, R + 5, 12, 0.5):
        put(t, x, 1, z, old)
        t.set(x, 2, z, FIRE)
    chest(t, c + R - 3, F + 1, c - 12, "west", P + "chests/titans_pit")
    chest(t, c - R + 3, F + 1, c + 12, "east", P + "chests/titans_pit")
    t.add_mark("mobs", [c, F + 1, c, P + "kronos"])
    return t


BUILDERS = {f.__name__: f for f in (cyclops_island, titans_pit)}
PLACES = {
    "cyclops_island": ([V + b for b in ("ocean", "cold_ocean", "deep_ocean", "deep_cold_ocean", "frozen_ocean", "deep_frozen_ocean")] + [P + "black_strand", P + "fjord"], dict(site="island", max_relief=52), 40, 16),
    "titans_pit": ([P + b for b in ("greyfell", "ling_moor", "whitefell", "pinefell", "cinderlands", "greenholm")], dict(base="median", max_relief=22, blend=12, water_share=4), 44, 18),
}


def write_loot():
    def e(item, weight, lo=1, hi=1):
        return {"type": "minecraft:item", "name": item if ":" in item else V + item, "weight": weight,
                "functions": [{"function": "minecraft:set_count", "count": {"type": "minecraft:uniform", "min": lo, "max": hi}}]}
    hoard = {"type": "minecraft:chest", "pools": [
        {"rolls": 1, "entries": [e(P + "olive_stake", 1)]},
        {"rolls": {"type": "minecraft:uniform", "min": 5, "max": 8},
         "entries": [e("gold_ingot", 12, 2, 7), e("emerald", 9, 1, 5), e("white_wool", 8, 2, 8), e("cooked_mutton", 8, 2, 6), e("lapis_lazuli", 6, 2, 9), e("compass", 3), e("spyglass", 2)]},
        {"rolls": 2, "entries": [e("diamond", 7, 1, 3), e("golden_apple", 5), e("experience_bottle", 8, 3, 9), e(P + "mana_crystal", 8, 1, 3), e("nautilus_shell", 5, 1, 2)]}]}
    pit = {"type": "minecraft:chest", "pools": [
        {"rolls": {"type": "minecraft:uniform", "min": 5, "max": 8},
         "entries": [e("gold_ingot", 12, 3, 9), e("clock", 6), e("emerald", 9, 2, 7), e("iron_ingot", 8, 4, 12), e("golden_carrot", 7, 2, 6)]},
        {"rolls": 3, "entries": [e("diamond", 8, 1, 4), e("golden_apple", 6, 1, 2), e("experience_bottle", 8, 5, 12), e(P + "mana_crystal", 8, 2, 5), e("ancient_debris", 2)]}]}
    for n, table in (("cyclops_hoard", hoard), ("titans_pit", pit)):
        (OUT.parent / f"loot_table/chests/{n}.json").write_text(json.dumps(table, indent=2) + "\n")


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
            preview(t, f"{where}/{tid}.png", views=("nw", "se"), scale=5, crop_below=-6 if tid == "cyclops_island" else t.ymin)
    gb.PLACES = PLACES
    gb.write_places()
    write_loot()


if __name__ == "__main__":
    main()
