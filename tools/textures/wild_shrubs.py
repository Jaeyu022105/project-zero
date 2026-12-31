"""Art and data for the eight wild shrubs (DESIGN-DOCUMENT.md §48).

Usage from the repo root:  python tools/textures/wild_shrubs.py
Writes textures, models, blockstates, loot tables, recipes, names and the biome tags that say where each one grows
(tags/worldgen/biome/shrub/<name>.json, read by worldgen/WildShrubFeature.java).
"""
import json, math, random
from pathlib import Path
from PIL import Image

A = Path("src/main/resources/assets/projectzero"); D = Path("src/main/resources/data"); P = "projectzero:"
def rgba(h): return tuple(int(h[i:i + 2], 16) for i in (0, 2, 4)) + (255,)
def dump(p, o): p.parent.mkdir(parents=True, exist_ok=True); p.write_text(json.dumps(o, indent=2) + "\n")

class Spray:
    """One side of a bush, 16 x 16, y counts up from the ground."""
    def __init__(self, seed): self.im = Image.new("RGBA", (16, 16), (0, 0, 0, 0)); self.r = random.Random(seed)
    def put(self, x, y, c, over=True):
        x, y = round(x), round(y)
        if 0 <= x < 16 and 0 <= y < 16 and (over or self.im.getpixel((x, 15 - y))[3] == 0): self.im.putpixel((x, 15 - y), rgba(c))
    def stem(self, x0, y0, x1, y1, c, bend=0.0):
        n = int(max(abs(x1 - x0), abs(y1 - y0)) * 1.5) + 1; pts = []
        for i in range(n + 1):
            t = i / n; p = (x0 + (x1 - x0) * t + bend * math.sin(t * math.pi), y0 + (y1 - y0) * t); pts.append(p); self.put(*p, c)
        return pts
    def leaf(self, x, y, pal, kind):
        """Light falls from the upper left: first tone is the lightest."""
        shapes = {
            "oval": ((0, 0, 1), (-1, 0, 0), (1, 0, 2), (0, 1, 0), (0, -1, 2)),
            "point": ((0, 0, 1), (-1, 0, 0), (1, 0, 2), (0, 1, 0), (0, 2, 0), (0, -1, 2), (1, 1, 1)),
            "small": ((0, 0, 0), (1, 0, 1), (0, -1, 2)),
            "needle": ((0, 0, 1), (-1, 1, 0), (1, 1, 1), (0, 1, 0), (0, -1, 2)),
        }[kind]
        for dx, dy, t in shapes: self.put(x + dx, y + dy, pal[min(t, len(pal) - 1)])

def bracken(s):
    g = ("9ac062", "6f9a44", "4a7032", "2f4a22")
    for x1, y1, b in ((0, 7, 1.5), (3, 13, 1.2), (8, 15, 0), (13, 12, -1.2), (15, 6, -1.5)):      # fronds, far apart, each with its own leaflets
        pts = s.stem(8, 0, x1, y1, g[3], b); n = len(pts)
        for k in range(4, n, 3):
            (x, y), t = pts[k], k / n
            nx, ny = pts[min(k + 2, n - 1)][0] - pts[k - 2][0], pts[min(k + 2, n - 1)][1] - pts[k - 2][1]; l = math.hypot(nx, ny) or 1
            for d in range(1, (3 if t < .75 else 2)):
                s.put(x - ny / l * d, y + nx / l * d + .3 * d, g[0 if d == 1 else 1]); s.put(x + ny / l * d, y - nx / l * d + .3 * d, g[1 if d == 1 else 2])

def emberleaf(s):
    p = ("ffb04a", "ea6a2a", "bc3a20", "7e2418")
    ends = ((2, 9), (4, 13), (8, 14), (11, 12), (14, 8), (6, 6), (11, 5))
    for x, y in ends: s.stem(8, 0, x, y, "4c3022", s.r.uniform(-1, 1))
    for x, y in ends:
        for _ in range(3): s.leaf(x + s.r.uniform(-1.8, 1.8), y + s.r.uniform(-2.4, .6), p[s.r.choice((0, 0, 1)):], "point")

def dogrose(s):
    g = ("8cb45a", "5f8c42", "41682f", "2c4a24")
    for x, y in ((1, 7), (3, 11), (7, 14), (11, 12), (14, 8), (5, 6), (10, 6)):
        s.stem(8, 0, x, y, "5a4a2c", s.r.uniform(-1.5, 1.5))
        for _ in range(4): s.leaf(x + s.r.uniform(-2, 2), y + s.r.uniform(-3, 1), g[s.r.choice((0, 1, 1)):], "oval")
    for x, y in ((3, 10), (8, 13), (12, 9), (6, 6), (11, 4)):
        for dx, dy, c in ((0, 0, "f6d860"), (-1, 0, "f7bcd2"), (1, 0, "e07ea6"), (0, 1, "fbd4e2"), (0, -1, "d86a98"), (-1, 1, "f7bcd2"), (1, -1, "c85888")): s.put(x + dx, y + dy, c)

def moorbell(s):
    p = ("dca0dc", "b46cba", "8a4694", "5e2f6a")
    for x, h in ((1, 7), (3, 10), (5, 12), (7, 9), (8, 14), (10, 11), (12, 12), (14, 8)):
        pts = s.stem(4 + x * .5, 0, x, h, "4a5530", s.r.uniform(-.6, .6))
        for i, (px, py) in enumerate(pts):
            if py > h * .42:
                s.put(px, py, p[s.r.choice((0, 1, 1, 2))])
                if i % 2 or s.r.random() < .4: s.put(px + s.r.choice((-1, 1)), py, p[s.r.choice((0, 1, 2, 2, 3))])
            elif i % 2: s.put(px - 1, py, "6f7f46"); s.put(px + 1, py, "505e34")

def silverbrush(s):
    g = ("d6dcc0", "aab696", "7e8c70", "586450")
    for x, y in ((0, 8), (3, 12), (6, 10), (8, 14), (11, 12), (14, 10), (15, 6)):
        pts = s.stem(8, 0, x, y, "6a5a48", s.r.uniform(-1.5, 1.5))
        for px, py in pts[len(pts) // 3:]:
            if s.r.random() < .8: s.leaf(px + s.r.choice((-1, 0, 1)), py, g[s.r.choice((0, 1)):], "small")
    for x, y in ((3, 13), (8, 15), (12, 13), (5, 11)): s.put(x, y, "e8d470"); s.put(x + 1, y, "c8ac48")

def juniper(s):
    g = ("7eb0a4", "528a80", "356258", "21443e")
    for x, y in ((1, 6), (3, 10), (6, 13), (9, 15), (12, 11), (15, 7), (4, 4), (12, 4)):
        pts = s.stem(8, 0, x, y, "4a3626", s.r.uniform(-1, 1))
        for px, py in pts[1::2]: s.leaf(px, py, g[s.r.choice((0, 1, 1)):], "needle")
    for x, y in ((4, 8), (9, 11), (12, 7), (7, 5), (2, 5)): s.put(x, y, "3a3c78"); s.put(x, y + 1, "7c86c4"); s.put(x + 1, y, "282a58")

def broadfan(s):
    g = ("9cd062", "62a240", "3e7a32", "285628")
    for x, y, w in ((2, 9, 3), (6, 14, 3), (13, 11, 3), (9, 8, 2), (14, 4, 2), (2, 3, 2)):
        s.stem(8, 0, x, y - 2, "3e6a30", 0)
        for dy in range(-w, w + 1):
            half = w - abs(dy) * (.7 if dy < 0 else 1)
            for dx in range(-round(half), round(half) + 1): s.put(x + dx, y + dy, g[0] if dx == 0 else g[1] if dx < 0 else g[2])
        s.put(x + w, y, g[3]); s.put(x, y - w, g[3])

def mirewillow(s):
    g = ("b8c070", "8a9a50", "627238", "424e2a")
    for x, h in ((0, 9), (2, 13), (5, 15), (7, 12), (9, 15), (11, 13), (13, 14), (15, 8)):
        pts = s.stem(5 + x * .4, 0, x, h, ("9c3a44", "7e2c3c", "b4505a")[x % 3], s.r.uniform(-.5, .5))
        for i, (px, py) in enumerate(pts[3:]):
            if i % 3 == 0:
                d = 1 if (i // 3 + x) % 2 else -1
                s.put(px + d, py, g[1]); s.put(px + d * 2, py + 1, g[0]); s.put(px + d, py - 1, g[3 if d > 0 else 2], False)

# name: (label, draw, width, height, dye or product, (ingredient count, result, count), biomes)
SHRUBS = {
    "bracken": ("Bracken", bracken, 19, 15, (3, "minecraft:brown_dye", 1),
        "#minecraft:is_taiga minecraft:forest minecraft:dark_forest minecraft:windswept_forest minecraft:old_growth_birch_forest elderwood gloamwood old_cedar_shade mistpine_slopes palefir_wilds pinefell greenholm frostpine_heights drowned_grove"),
    "emberleaf": ("Emberleaf", emberleaf, 18, 15, (1, "minecraft:orange_dye", 1),
        "minecraft:forest minecraft:windswept_forest minecraft:plains minecraft:grove amberwood redmaple_woods birkshade bloodmoon_steppe copper_steppe crater_lake prayer_steppe"),
    "dogrose": ("Dogrose", dogrose, 19, 15, (1, "minecraft:pink_dye", 1),
        "minecraft:plains minecraft:sunflower_plains minecraft:meadow minecraft:flower_forest minecraft:birch_forest minecraft:old_growth_birch_forest minecraft:cherry_grove emerald_downs blossom_vale peachbloom_hollow jade_vale birkshade ladder_fields"),
    "moorbell": ("Moorbell", moorbell, 18, 13, (1, "minecraft:magenta_dye", 1),
        "minecraft:windswept_hills minecraft:windswept_gravelly_hills minecraft:meadow heather_moor ling_moor greyfell greywind_heights fjord whitefell shattered_plateau sky_pillars"),
    "silverbrush": ("Silverbrush", silverbrush, 18, 13, (2, "minecraft:light_gray_dye", 1),
        "#minecraft:is_savanna #minecraft:is_badlands minecraft:desert baobab_savanna painted_mesas copper_steppe prayer_steppe glasswind_desert bloodmoon_steppe tsingy basalt_shore"),
    "juniper": ("Juniper", juniper, 18, 16, (2, "minecraft:blue_dye", 1),
        "#minecraft:is_taiga minecraft:snowy_taiga minecraft:grove minecraft:windswept_forest minecraft:windswept_hills greyfell pinefell palefir_wilds frostpine_heights fjord stillsnow_plateau cloud_sea_peaks sky_pillars whitefell"),
    "broadfan": ("Broadfan", broadfan, 20, 15, (1, "minecraft:green_dye", 1),
        "#minecraft:is_jungle rainveil_jungle cloud_forest karst_bay whisper_bamboo spirit_bamboo skyfall_isles cloud_columns jade_vale capwood"),
    "mirewillow": ("Mirewillow", mirewillow, 18, 16, (2, "minecraft:stick", 3),
        "minecraft:swamp minecraft:mangrove_swamp minecraft:river sunken_marsh lotus_mere drowned_grove crater_lake elderwood"),
}

def plane(w, h, rot, u=(0, 16)):
    f = lambda a, b: {"uv": [a, 0, b, 16], "texture": "#spray"}
    return {"from": [8 - w / 2, 0, 8], "to": [8 + w / 2, h, 8], "shade": False, "rotation": rot, "faces": {"north": f(u[1], u[0]), "south": f(*u)}}
def side(w, h, rot, u=(0, 16)):
    f = lambda a, b: {"uv": [a, 0, b, 16], "texture": "#spray"}
    return {"from": [8, 0, 8 - w / 2], "to": [8, h, 8 + w / 2], "shade": False, "rotation": rot, "faces": {"east": f(u[1], u[0]), "west": f(*u)}}

def bush(name, w, h):
    """Two crossed sprays in the middle and four more that lean out over the edge, so it is round from every side."""
    o = lambda axis, a, at: {"origin": at, "axis": axis, "angle": a}
    e = [plane(w, h, o("y", 45, [8, 0, 8])), side(w, h, o("y", 45, [8, 0, 8]))]
    for z, a in ((9, 22.5), (7, -22.5)):
        q = plane(w * .92, h * .9, o("x", a, [8, 0, z]), (1, 15)); q["from"][2] = q["to"][2] = z; e.append(q)
    for x, a in ((9, -22.5), (7, 22.5)):
        q = side(w * .92, h * .9, o("z", a, [x, 0, 8]), (1, 15)); q["from"][0] = q["to"][0] = x; e.append(q)
    for q in e:
        for k in ("from", "to"): q[k] = [round(v, 3) for v in q[k]]
    return {"parent": "minecraft:block/block", "render_type": "minecraft:cutout", "ambientocclusion": False,
            "textures": {"spray": f"{P}block/{name}", "particle": f"{P}block/{name}"}, "elements": e}

if __name__ == "__main__":
    lang_f = A / "lang/en_us.json"; lang = json.loads(lang_f.read_text()); before = dict(lang)
    everywhere = []
    for i, (n, (label, draw, w, h, (need, gives, count), biomes)) in enumerate(SHRUBS.items()):
        s = Spray(4100 + i); draw(s); s.im.save(A / f"textures/block/{n}.png")
        dump(A / f"models/block/{n}.json", bush(n, w, h)); dump(A / f"models/block/{n}_small.json", bush(n, w * .72, h * .68))
        dump(A / f"blockstates/{n}.json", {"variants": {"": [{"model": f"{P}block/{n}{k}", "weight": q, **({"y": y} if y else {})} for k, q in (("", 3), ("_small", 2)) for y in (0, 90, 180, 270)]}})
        dump(A / f"models/item/{n}.json", {"parent": "minecraft:item/generated", "textures": {"layer0": f"{P}block/{n}"}})
        lang.setdefault(f"block.projectzero.{n}", label)
        dump(D / f"projectzero/loot_table/blocks/{n}.json", {"type": "minecraft:block", "pools": [{"rolls": 1, "entries": [{"type": "minecraft:item", "name": P + n}], "conditions": [{"condition": "minecraft:survives_explosion"}]}]})
        dump(D / f"projectzero/recipe/{gives.split(':')[1]}_from_{n}.json", {"type": "minecraft:crafting_shapeless", "category": "misc", "ingredients": [{"item": P + n}] * need, "result": {"id": gives, "count": count}})
        ids = [b if ":" in b else P + b for b in biomes.split()]
        for b in ids:
            if b.startswith(P) and not (D / f"projectzero/worldgen/biome/{b.split(':')[1]}.json").exists(): raise SystemExit(f"no biome {b}")
        dump(D / f"projectzero/tags/worldgen/biome/shrub/{n}.json", {"replace": False, "values": ids}); everywhere.append(f"#{P}shrub/{n}")
    dump(D / "projectzero/tags/worldgen/biome/has_wild_shrubs.json", {"replace": False, "values": everywhere})
    dump(D / "projectzero/worldgen/configured_feature/wild_shrubs.json", {"type": P + "wild_shrubs", "config": {}})
    dump(D / "projectzero/worldgen/placed_feature/wild_shrubs.json", {"feature": P + "wild_shrubs", "placement": [
        {"type": "minecraft:count", "count": 3}, {"type": "minecraft:in_square"}, {"type": "minecraft:surface_water_depth_filter", "max_water_depth": 0},
        {"type": "minecraft:heightmap", "heightmap": "MOTION_BLOCKING"}, {"type": "minecraft:biome"}]})
    dump(D / "projectzero/forge/biome_modifier/wild_shrubs.json", {"type": "forge:add_features", "biomes": "#projectzero:has_wild_shrubs", "features": P + "wild_shrubs", "step": "vegetal_decoration"})
    if lang != before: lang_f.write_text(json.dumps(lang, indent=2, ensure_ascii=False) + "\n")
