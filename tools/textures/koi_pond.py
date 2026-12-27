"""Koi ponds (DESIGN-DOCUMENT §46): the pond lantern, river pebbles and bamboo tipper, the koi items' icons, and every
data file they need (states, models, loot, recipes, tags, names, the wild ponds' placement). Original 16x16 drawings.

The fish itself is tools/mobs/koi.py; the hand models of the items are in items_3d.py (run it after this).
Run from the repo root (safe to run again):  python tools/textures/koi_pond.py
"""
import json
import random

from streetscape_blocks import (LANG, LOOT, MODELS, NS, RECIPES, RES, STATES, TAGS, TEX, add_tag, box, canvas, draw, facing_state, item,
                                loot, model, s, save_png, shaped, t, write_json)

ITEM_TEX = TEX.parent / "item"
DATA = RES / "data" / NS


# ------------------------------------------------------------------ textures

def lantern_stone():
    """Pecked granite: grey grain in soft patches, lichen spots, one worn streak where rain runs."""
    r = random.Random(12)
    patch = [[r.choice((0.90, 0.97, 1.0, 1.06)) for _ in range(5)] for _ in range(5)]
    lichen = {(3, 4), (4, 4), (3, 5), (11, 9), (12, 9), (12, 10), (7, 13), (8, 13)}

    def f(x, y):
        if (x, y) in lichen:
            return s((150, 156, 112), 1.0 + 0.1 * ((x + y) % 2))
        k = patch[y * 5 // 16][x * 5 // 16] * (0.84 if r.random() < 0.13 else 1.13 if r.random() < 0.10 else 1.0)
        return s((146, 144, 138), k * (0.92 if x in (9, 10) else 1.0))
    return draw(f)


def lantern_moss():
    r = random.Random(5)
    tone = [[r.choice((0.78, 0.92, 1.0, 1.0, 1.16)) for _ in range(8)] for _ in range(8)]
    return draw(lambda x, y: s((98, 124, 58), tone[y // 2][x // 2] * (1.12 if (x * 5 + y * 3) % 11 == 0 else 1)))


def lantern_light():
    """The paper pane: a candle's glow behind it, a cross of thin bars."""
    def f(x, y):
        d = max(abs(x - 7.5) * 0.8, abs(y - 9))
        c = (255, 246, 206) if d < 2.4 else (255, 222, 140) if d < 4.6 else (246, 184, 88) if d < 6.5 else (220, 144, 60)
        return s(c, 0.62) if x in (7, 8) and y % 16 < 16 and x == 7 or y == 6 else c
    return draw(f)


def pebble(seed, base):
    """A water-worn stone: light on its crown, a vein or two, darker toward the edge."""
    r = random.Random(seed)
    vx, slope = r.randrange(3, 12), r.choice((-0.5, 0.4, 0.8))

    def f(x, y):
        k = 1.10 - 0.012 * ((x - 5) ** 2 + (y - 5) ** 2) ** 0.5 * 2
        if abs(x - vx - slope * (y - 8)) < 0.7:
            k *= 1.17
        if (x * 7 + y * 13 + seed) % 23 == 0:
            k *= 0.84
        return s(base, k)
    return draw(f)


def culm():
    """Old bamboo, gone from green to straw: long fibres, a dark joint ring, a bruise."""
    r = random.Random(9)
    fib = [r.choice((0.88, 0.96, 1.0, 1.05, 1.12)) for _ in range(16)]

    def f(x, y):
        c = (168, 158, 86) if (x + y // 5) % 7 > 1 else (142, 150, 80)
        if y in (5, 13):
            return s((104, 92, 50), fib[x])
        if y in (6, 14):
            return s((196, 186, 118), fib[x])
        return s(c, fib[x] * (0.86 if (x, y // 2) in ((4, 1), (5, 1), (11, 5)) else 1))
    return draw(f)


def cut():
    """A cut end: pale ring of wall, hollow dark inside."""
    def f(x, y):
        d = max(abs(x - 7.5), abs(y - 7.5))
        if abs(x - y) < 1 and 3.6 < d and x > 8 or (x, y) in ((3, 4), (4, 4), (4, 3)):       # a split, and the corners' rounding
            return s((92, 78, 44), 1.1)
        return s((212, 200, 142), 1.05 if (x + y) % 5 else 0.93) if d > 4.6 else s((92, 78, 44), 1.0) if d > 3.6 else (40, 34, 22)
    return draw(f)


def lashing():
    return draw(lambda x, y: s((74, 58, 44), 1.28 if (x + 2 * y) % 5 == 0 else 0.82 if (x + 2 * y) % 5 == 3 else 1.0))


def px(rows, pal):
    im = canvas()
    for y, row in enumerate(rows):
        for x, c in enumerate(row):
            if c != ".":
                im.putpixel((x, y), (*pal[c], 255))
    return im


def feed_icon():
    """A paper twist of pellets, two spilled in front."""
    return px(["................",
               "................",
               "......kk........",
               ".....kwpk.kk....",
               "......kpwkpk....",
               ".......rrrk.....",
               "......kwppk.....",
               ".....kwwpppk....",
               "....kwbdbbppk...",
               "....kwdbbdbpk...",
               "...kwwwbdbpppk..",
               "...kwwwpppppqk..",
               "...kwwppppppqk..",
               "...kqwppppqqqkd.",
               ".kbkkkqqqqkkkbdk",
               "..k...kkkk...kk."],
              {"k": (78, 58, 44), "w": (246, 236, 208), "p": (226, 208, 168), "q": (188, 162, 120), "r": (196, 54, 40), "b": (176, 106, 50), "d": (128, 72, 36)})


def bucket_icon():
    """A koi curling up out of a brimming pail."""
    return px(["......oo........",
               ".....owwo..oo...",
               "....owrrwoowo...",
               "...okwrrrwowwo..",
               "...owwwwrrwwo...",
               "....ooorrwwo....",
               ".gggbbwwwrbbggg.",
               "ghcbbccwwccbbchg",
               "gghccccccccccgg.",
               ".gmhhhhhhhhmmg..",
               ".gmlmmmmmmmddg..",
               "..gmlmmmmmdg....",
               "..gmlmmmmmdg....",
               "...gmlmmmdg.....",
               "...gmmmmddg.....",
               "....gggggg......"],
              {"o": (84, 52, 44), "w": (244, 240, 230), "r": (222, 74, 32), "k": (24, 22, 28), "b": (58, 112, 190), "c": (104, 168, 226), "g": (62, 62, 68),
               "h": (222, 224, 228), "m": (150, 152, 160), "l": (196, 198, 206), "d": (104, 106, 114)})


# ------------------------------------------------------------------ models

def lantern_model():
    st, ms, li = "#stone", "#moss", "#light"
    e = []
    for x in (0, 1):
        for z in (0, 1):                                                   # curved legs: a foot turned out, a knee turned in
            fx, fz = 1.5 + 10 * x, 1.5 + 10 * z
            e.append(box([fx, 0, fz], [fx + 3, 3, fz + 3], st))
            kx, kz = 3 + 7 * x, 3 + 7 * z
            e.append(box([kx, 2, kz], [kx + 3, 5.5, kz + 3], st))
            px_, pz_ = 4 + 6 * x, 4 + 6 * z
            e.append(box([px_, 7, pz_], [px_ + 2, 10.5, pz_ + 2], st, "nsew"))
            cx, cz = 0.5 + 12.5 * x, 0.5 + 12.5 * z                         # the roof's corners turn up
            e.append(box([cx, 11, cz], [cx + 2.5, 12.75, cz + 2.5], st))
    e += [box([2.5, 5.5, 2.5], [13.5, 7, 13.5], st),
          box([5, 7, 5], [11, 10.5, 11], li, "nsew"),
          box([1, 10.5, 1], [15, 11.75, 15], st),
          box([2.75, 11.75, 2.75], [13.25, 12.9, 13.25], st, "nsewu"),
          box([4.75, 12.9, 4.75], [11.25, 13.9, 11.25], st, "nsewu"),
          box([6.5, 13.9, 6.5], [9.5, 14.7, 9.5], st, "nsewu"), box([7.1, 14.7, 7.1], [8.9, 16, 8.9], st, "nsewu"),
          box([3.5, 12.9, 2.5], [7, 13.2, 6.5], ms, "nsewu"), box([2.5, 12.6, 6], [4.6, 13.15, 10], ms, "nsewu"),
          box([9, 11.75, 13], [13.5, 12.1, 15.1], ms), box([10.4, 6.9, 2.4], [13.6, 7.3, 4], ms), box([1.4, 2.9, 11.4], [3, 3.3, 14.6], ms)]
    model("pond_lantern", {"stone": "pond_lantern_stone", "moss": "pond_lantern_moss", "light": "pond_lantern_light"}, e)
    write_json(STATES / "pond_lantern.json", {"variants": {"": [{"model": t("pond_lantern"), **({"y": y} if y else {})} for y in (0, 90, 180, 270)]}})
    item("pond_lantern")


def pebble_models():
    states = []
    for k in range(3):
        r = random.Random(40 + k)
        placed, e = [], []
        for _ in range(400):
            w, d = r.choice(((5, 4), (4, 5), (4, 3), (3, 4), (3, 3), (6, 4), (2, 3), (2, 2)))
            x, z = r.uniform(0, 16 - w), r.uniform(0, 16 - d)
            x, z = round(x * 2) / 2, round(z * 2) / 2
            if any(x < a + p + 0.3 and a < x + w + 0.3 and z < b + q + 0.3 and b < z + d + 0.3 for a, b, p, q in placed):
                continue
            placed.append((x, z, w, d))
            h = round(r.uniform(0.9, 1.4) * (1 + min(w, d) * 0.28) * 4) / 4
            tex = "#" + r.choice("aabbc")
            e.append(box([x, 0, z], [x + w, h * 0.72, z + d], tex, "nsewu"))
            i = 0.5
            e.append(box([x + i, h * 0.72, z + i], [x + w - i, h, z + d - i], tex, "nsewu"))
            if len(placed) > 13:
                break
        model(f"river_pebbles_{k}", {"a": "river_pebble_slate", "b": "river_pebble_sand", "c": "river_pebble_rust"}, e)
        states += [{"model": t(f"river_pebbles_{k}"), **({"y": y} if y else {})} for y in (0, 90, 180, 270)]
    write_json(STATES / "river_pebbles.json", {"variants": {"": states}})
    item("river_pebbles", "river_pebbles_0")


PIPE = [([6.25, 7.25, 3.5], [9.75, 10.75, 15]), ([6.25, 7.25, 1], [9.75, 8.9, 3.5])]


def tipper_model():
    """Faces north: it pours to the north, the fill pipe stands at its side."""
    cu, en, st, ro = "#culm", "#cut", "#stone", "#rope"
    up = {f: {"uv": [0, 0, 2, 12]} for f in "nsew"}
    e = [box([5, 0, 11.5], [11, 2.5, 16], st), box([5.75, 2.5, 12.25], [10.25, 4, 15.5], st, "nsewu"),        # the stone it knocks on
         box([3.5, 0, 6.75], [5.5, 12, 8.75], cu, "nsewd", **up), box([10.5, 0, 6.75], [12.5, 12, 8.75], cu, "nsewd", **up),
         box([3.5, 12, 6.75], [5.5, 12.01, 8.75], en, "u", u={"uv": [0, 0, 16, 16]}), box([10.5, 12, 6.75], [12.5, 12.01, 8.75], en, "u", u={"uv": [0, 0, 16, 16]}),
         box([3, 8.5, 7.25], [13, 9.5, 8.25], cu, "nsewud"),
         box([3.25, 7.8, 6.5], [5.75, 10.2, 9], ro), box([10.25, 7.8, 6.5], [12.75, 10.2, 9], ro),
         box([12.75, 0, 2.75], [15.25, 15, 5.25], cu, "nsewd", n={"uv": [0, 0, 2.5, 15]}), box([12.75, 15, 2.75], [15.25, 15.01, 5.25], en, "u", u={"uv": [0, 0, 16, 16]}),
         box([7.25, 13, 3.25], [13, 14.5, 4.75], cu, "nsud", n={"uv": [0, 0, 6, 1.5], "rotation": 90}),
         box([7.24, 13, 3.25], [7.25, 14.5, 4.75], en, "w", w={"uv": [0, 0, 16, 16]}),
         box([12.5, 12.6, 2.5], [15.5, 14.9, 5.5], ro, "nsewud")]
    tx = {"culm": "bamboo_tipper_culm", "cut": "bamboo_tipper_cut", "stone": "pond_lantern_stone", "rope": "bamboo_tipper_lashing"}
    model("bamboo_tipper", tx, e)
    facing_state("bamboo_tipper")
    long = lambda n: {"uv": [0, 0, 3.5, n]}
    side = lambda n: {"uv": [0, 0, 3.5, n], "rotation": 90}
    pipe = []
    for (a, b) in PIPE:
        n = b[2] - a[2]
        pipe.append(box(a, b, cu, "nsewud", u=long(n), d=long(n), e=side(n), w=side(n), n={"texture": en, "uv": [0, 0, 16, 16] if a[2] > 2 else [0, 8, 16, 16]},
                        s={"texture": en, "uv": [0, 0, 16, 16]}))
    pipe += [box([6, 7, z], [10, 11, z + 0.75], cu) for z in (6.25, 11)]
    model("bamboo_tipper_pipe", tx, pipe)
    # In a hand and in the slot the pipe is there too, at rest.
    tilt = {"origin": [8, 9, 8], "axis": "x", "angle": 22.5}
    model("bamboo_tipper_item", tx, e + [dict(b, rotation=tilt) for b in pipe])
    item("bamboo_tipper", "bamboo_tipper_item")


# ------------------------------------------------------------------ data

NAMES = {"block": {"pond_lantern": "Pond Lantern", "river_pebbles": "River Pebbles", "bamboo_tipper": "Bamboo Tipper"},
         "item": {"koi_feed": "Koi Feed", "koi_feed.tip": "Throw it on the water, or feed a koi from your hand.", "koi_pellet": "Koi Pellet",
                  "koi_bucket": "Bucket of Koi", "koi_spawn_egg": "Koi Spawn Egg"}}
KOI = {"kohaku": "Kohaku Koi", "sanke": "Sanke Koi", "showa": "Showa Koi", "tancho": "Tancho Koi", "bekko": "Bekko Koi", "utsuri": "Utsuri Koi",
       "asagi": "Asagi Koi", "ogon": "Ogon Koi", "platinum": "Platinum Koi", "chagoi": "Chagoi Koi", "karasu": "Karasu Koi", "manakoi": "Mana Koi",
       "fry": "Still a fry", "trusts": "Trusts people"}
BIOMES = ["minecraft:cherry_grove", "minecraft:flower_forest", "minecraft:bamboo_jungle"] + [f"{NS}:{b}" for b in (
    "blossom_vale", "spirit_bamboo", "jade_vale", "lotus_mere", "peachbloom_hollow", "redmaple_woods", "whisper_bamboo", "old_cedar_shade")]


def data():
    for n in NAMES["block"]:
        loot(n)
    shaped("pond_lantern", ["SSS", " T ", "S S"], {"S": "minecraft:andesite", "T": "minecraft:torch"})
    shaped("bamboo_tipper", ["B B", "BBB", "BCB"], {"B": "minecraft:bamboo", "C": "minecraft:cobblestone"})
    shaped("river_pebbles", ["GCG"], {"G": "minecraft:gravel", "C": "minecraft:cobblestone"}, 6)
    write_json(RECIPES / "koi_feed.json", {"type": "minecraft:crafting_shapeless", "category": "misc", "ingredients": [
        {"item": "minecraft:wheat"}, {"item": "minecraft:dried_kelp"}, {"item": "minecraft:paper"}], "result": {"id": f"{NS}:koi_feed", "count": 8}})
    add_tag(TAGS / "block/mineable/pickaxe.json", ["pond_lantern"])
    add_tag(TAGS / "block/mineable/axe.json", ["bamboo_tipper"])
    add_tag(TAGS / "block/mineable/shovel.json", ["river_pebbles"])
    write_json(DATA / "tags/item/koi_food.json", {"replace": False, "values": [f"{NS}:koi_feed", f"{NS}:koi_pellet"] + [
        f"minecraft:{i}" for i in ("wheat_seeds", "beetroot_seeds", "melon_seeds", "pumpkin_seeds", "bread", "dried_kelp")]})
    add_tag(DATA / "tags/entity_type/sounds_like/scale.json", ["koi"])
    write_json(DATA / "affinities/koi.json", {"kind": "aqua", "weak": ["storm"], "resist": []})
    write_json(DATA / "loot_table/entities/koi.json", {"type": "minecraft:entity", "pools": [{"rolls": 1, "entries": [
        {"type": "minecraft:item", "name": "minecraft:bone_meal"}], "conditions": [{"condition": "minecraft:random_chance", "chance": 0.05}]}]})
    write_json(DATA / "tags/worldgen/biome/has_koi_ponds.json", {"replace": False, "values": BIOMES})
    write_json(DATA / "worldgen/configured_feature/koi_pond.json", {"type": f"{NS}:koi_pond", "config": {}})
    write_json(DATA / "worldgen/placed_feature/koi_pond.json", {"feature": f"{NS}:koi_pond", "placement": [
        {"type": "minecraft:rarity_filter", "chance": 14}, {"type": "minecraft:in_square"},
        {"type": "minecraft:heightmap", "heightmap": "WORLD_SURFACE_WG"}, {"type": "minecraft:biome"}]})
    write_json(DATA / "forge/biome_modifier/koi_ponds.json", {"type": "forge:add_features", "biomes": f"#{NS}:has_koi_ponds",
                                                             "features": f"{NS}:koi_pond", "step": "local_modifications"})
    text = LANG.read_text(encoding="utf-8")
    have = json.loads(text)
    want = {f"{kind}.{NS}.{k}": v for kind, m in NAMES.items() for k, v in m.items()} | {f"koi.{NS}.{k}": v for k, v in KOI.items()} | {f"entity.{NS}.koi": "Koi"}
    new = [f'  "{k}": {json.dumps(v)}' for k, v in want.items() if k not in have]
    if new:
        anchor = f'  "block.{NS}.asphalt_slab": "Asphalt Slab",\n'
        assert anchor in text
        LANG.write_text(text.replace(anchor, anchor + ",\n".join(new) + ",\n"), encoding="utf-8")


def main():
    art = {"pond_lantern_stone": lantern_stone(), "pond_lantern_moss": lantern_moss(), "pond_lantern_light": lantern_light(),
           "river_pebble_slate": pebble(3, (116, 124, 134)), "river_pebble_sand": pebble(8, (176, 166, 146)), "river_pebble_rust": pebble(14, (146, 112, 92)),
           "bamboo_tipper_culm": culm(), "bamboo_tipper_cut": cut(), "bamboo_tipper_lashing": lashing()}
    for n, im in art.items():
        save_png(im, TEX / f"{n}.png")
    for n, im in (("koi_feed", feed_icon()), ("koi_bucket", bucket_icon())):
        save_png(im, ITEM_TEX / f"{n}.png")
        p = MODELS / f"item/{n}.json"
        if not p.exists():
            write_json(p, {"parent": "minecraft:item/generated", "textures": {"layer0": f"{NS}:item/{n}"}})
    p = MODELS / "item/koi_pellet.json"
    if not p.exists():
        write_json(p, {"parent": f"{NS}:item/detail/koi_pellet"})
    write_json(MODELS / "item/koi_spawn_egg.json", {"parent": "minecraft:item/template_spawn_egg"})
    lantern_model()
    pebble_models()
    tipper_model()
    data()


if __name__ == "__main__":
    main()
