"""Waterfront city blocks for Tier 3-4 (DESIGN-DOCUMENT §34): textures, models, blockstates, item models, loot
tables and recipes, plus their entries in the tag and language files. Original 16x16 drawings.

Run from the repo root (safe to run again):

    python tools/textures/streetscape_blocks.py
"""
import json
import random
from pathlib import Path

from PIL import Image

from pz_art import save as save_png, shade

RES = Path("src/main/resources")
TEX = RES / "assets/projectzero/textures/block"
MODELS = RES / "assets/projectzero/models"
STATES = RES / "assets/projectzero/blockstates"
LANG = RES / "assets/projectzero/lang/en_us.json"
LOOT = RES / "data/projectzero/loot_table/blocks"
RECIPES = RES / "data/projectzero/recipe"
TAGS = RES / "data/minecraft/tags"
NS = "projectzero"
SIDES = {"n": "north", "s": "south", "e": "east", "w": "west", "u": "up", "d": "down"}


def canvas(color=None):
    return Image.new("RGBA", (16, 16), (*color[:3], 255) if color else (0, 0, 0, 0))


def draw(fn, base=None):
    """fn(x, y) -> rgb, rgba or None (transparent)."""
    im = canvas(base)
    p = im.load()
    for y in range(16):
        for x in range(16):
            c = fn(x, y)
            if c is not None:
                p[x, y] = tuple(c) if len(c) == 4 else (*c, 255)
    return im


def s(c, k, hue=0):
    return shade(c, k, hue)[:3]


# ------------------------------------------------------------------ roof tiles: image down = down the slope

def vermilion_roof():
    """Clay barrel tiles: round 4-pixel ridges with a dark channel between, a lipped joint every 4 rows."""
    base = (206, 84, 48)
    ridge = (0.58, 1.0, 1.22, 0.86)
    rng = random.Random(3)
    tone = {(c, r): rng.choice((0.93, 1.0, 1.0, 1.06)) for c in range(4) for r in range(4)}

    def f(x, y):
        k = ridge[x % 4] * tone[(x // 4, y // 4)]
        if y % 4 == 3:
            k *= 0.70 if x % 4 else 0.85
        elif y % 4 == 0 and x % 4 == 2:
            k *= 1.08
        return s(base, k, 6 if k > 1 else -6)
    return draw(f)


def jade_roof():
    """Glazed fish-scale tiles: staggered rounded scales, each with a wet highlight."""
    base = (58, 142, 112)
    rng = random.Random(8)
    tone = {(c, r): rng.choice((0.9, 1.0, 1.08)) for c in range(9) for r in range(4)}
    cut = {0: (), 1: (), 2: (0, 3), 3: (0, 1, 2, 3)}

    def f(x, y):
        row = y // 4
        sx = (x + (2 if row % 2 else 0)) % 16
        col, u, v = sx // 4, sx % 4, y % 4
        if v == 3:
            return s(base, 0.55 if u in (1, 2) else 0.42, -10)
        k = tone[(col, row)]
        if u in cut[v]:
            return s(base, 0.55, -10)
        if v == 0:
            k *= 0.84
        if v == 1 and u == 1:
            return s(base, 1.34, 10)
        if u == 3:
            k *= 0.82
        return s(base, k)
    return draw(f)


def slate_roof():
    """Split slates of uneven width in a broken bond, thin shadow under each course."""
    base = (74, 82, 94)
    rng = random.Random(21)
    joints = [(0, 5, 11), (3, 8, 14), (1, 6, 12), (4, 9, 15)]
    tones = [[rng.choice((0.86, 0.96, 1.04, 1.14)) for _ in range(3)] for _ in range(4)]
    chips = {(6, 2), (13, 9), (2, 14)}

    def f(x, y):
        r = y // 4
        js = joints[r]
        idx = sum(1 for j in js if x > j) % 3
        if x in js and y % 4 != 3:
            return s(base, 0.62, -8)
        if y % 4 == 3:
            return s(base, 0.55, -8)
        k = tones[r][idx] * (1.10 if y % 4 == 0 else 1.0)
        if (x, y) in chips:
            k *= 1.2
        return s(base, k)
    return draw(f)


# ------------------------------------------------------------------ walls

def stucco():
    """Hand-floated lime render: broad trowel sweeps, very little contrast so whole walls stay calm."""
    base = (233, 226, 210)
    sweeps = [(2, 2, 7), (9, 4, 6), (4, 8, 8), (12, 10, 5), (1, 12, 6), (8, 14, 6)]

    def f(x, y):
        k = 1.0
        for sx, sy, n in sweeps:
            d = (x - sx) % 16
            if d < n:
                yy = (sy + (1 if 2 <= d < n - 2 else 0)) % 16
                if y == yy:
                    k = 0.98
                elif y == (yy + 1) % 16:
                    k = 1.015
        return s(base, min(k, 1.08))
    return draw(f)


def quay_concrete():
    """Weathered harbour concrete: vertical rain streaks and one pour line."""
    base = (142, 141, 134)
    rng = random.Random(31)
    streak = [rng.choice((0.9, 0.96, 1.0, 1.0, 1.05)) for _ in range(16)]
    length = [rng.randrange(6, 16) for _ in range(16)]

    def f(x, y):
        if y == 7:
            return s(base, 0.90)
        k = streak[x] if (y - 8) % 16 < length[x] else 1.0
        return s(base, k, 4 if k < 0.95 else 0)
    return draw(f)


def quay_rib():
    """Buttress face: a bright arris on the left, a shaded one on the right."""
    base = (152, 151, 143)

    def f(x, y):
        k = 1.14 if x % 8 == 0 else 0.80 if x % 8 == 7 else 1.0
        if (x * 5 + y * 3) % 17 == 0:
            k *= 0.92
        return s(base, k)
    return draw(f)


def balustrade_stone():
    """Dark dressed stone with a chiselled margin."""
    base = (88, 88, 92)
    rng = random.Random(14)
    fleck = {(rng.randrange(1, 15), rng.randrange(1, 15)) for _ in range(20)}

    def f(x, y):
        if y in (0, 1):
            return s(base, 1.22 if y == 0 else 1.1)
        if y == 15:
            return s(base, 0.68)
        return s(base, 1.14 if (x, y) in fleck else 0.9 if (x + 2, y + 1) in fleck else 1.0)
    return draw(f)


def balustrade_lattice():
    """Pierced panel: a diamond in a frame, cut right through."""
    base = (112, 112, 116)

    def f(x, y):
        u = x % 8
        d = abs(u - 3.5) + abs((y % 10) - 4.5) * 0.8
        frame = y % 10 in (0, 9) or u in (0, 7)
        if frame or 2.4 <= d <= 3.9 or d < 1.0:
            return s(base, 1.18 if (u + y) % 7 == 0 else 1.0 if u < 4 else 0.84)
        return None
    return draw(f)


# ------------------------------------------------------------------ ironwork

def railing_iron():
    """Chalky cream enamel over cast iron, brushed top to bottom."""
    base = (214, 211, 200)

    def f(x, y):
        k = (1.06, 1.0, 0.92, 0.84)[x % 4]
        if y in (3, 12):
            k *= 0.88
        return s(base, k)
    return draw(f)


def lamp_iron():
    """Black-green cast iron with fluting and bead rings."""
    base = (46, 54, 54)

    def f(x, y):
        k = (0.8, 1.5, 1.05, 0.72)[x % 4]
        if y in (1, 9):
            k = 1.7 if x % 2 else 1.1
        if y in (2, 10):
            k = 0.6
        return s(base, k)
    return draw(f)


def lantern_glass():
    """Lit pane: a hot core behind warm glass, crossed by a thin iron glazing bar."""
    def f(x, y):
        if x in (0, 15) or y in (0, 15):
            return (52, 58, 56)
        if x in (7, 8) and y < 5:
            return (78, 78, 66)
        d = abs(x - 7.5) * 0.9 + abs(y - 9) * 0.7
        if d < 2.6:
            return (255, 250, 226)
        if d < 5:
            return (255, 226, 158)
        return (246, 192, 104) if d < 8 else (222, 156, 78)
    return draw(f)


# ------------------------------------------------------------------ canvas

AWNING = {"red": (194, 48, 44), "green": (44, 120, 78), "blue": (48, 92, 164)}
CREAM = (240, 232, 212)


def awning_cloth(color):
    """Broad painted stripes with a stitched seam beside each and a soft sag shadow across the middle."""
    def f(x, y):
        c = color if x % 8 < 4 else CREAM
        k = 1.0 - 0.10 * (1 - abs(y - 9) / 9)
        if x % 4 == 0:
            k *= 1.06
        if x % 4 == 3:
            k *= 0.90
        return s(c, k)
    return draw(f)


def awning_valance(color):
    """Hanging edge: the same stripes cut in scallops (top 5 rows used)."""
    def f(x, y):
        c = color if x % 8 < 4 else CREAM
        u = x % 4
        if y > 4 or (y == 4 and u in (0, 3)):
            return None
        return s(c, 0.78 if y == 0 else 0.92 if u == 3 else 1.04)
    return draw(f)


def parasol_cloth(color, trim):
    """Eight-panel parasol cloth seen from above: ribs from the middle out, a trim band at the hem."""
    def f(x, y):
        dx, dy = x - 7.5, y - 7.5
        rim = max(abs(dx), abs(dy))
        if abs(abs(dx) - abs(dy)) < 0.6 or min(abs(dx), abs(dy)) < 0.6:
            return s(color, 0.72)
        if rim > 7:
            return s(trim, 1.0)
        quad = (abs(dx) > abs(dy)) ^ (dx * dy > 0)
        return s(color, (1.10 if quad else 0.96) * (1.06 if dy < 0 else 0.94))
    return draw(f)


# ------------------------------------------------------------------ café, wall and street props

def cafe_iron():
    """Dark green enamel in a basket weave, for the table top and the chair seat."""
    base = (52, 92, 74)

    def f(x, y):
        over = ((x // 2) + (y // 2)) % 2
        k = 1.18 if over else 0.88
        if (x % 2 and over) or (y % 2 and not over):
            k *= 0.86
        return s(base, k)
    return draw(f)


def ac_front():
    """Fan grille: a round guard with a hub, louvres to the right."""
    base = (222, 222, 214)

    def f(x, y):
        d = ((x - 5.5) ** 2 + (y - 7) ** 2) ** 0.5
        if d < 1.3:
            return (120, 124, 124)
        if d < 5.2:
            ring = int(d * 1.6) % 2
            blade = (x - 5.5) * (y - 7) > 0
            return s((70, 76, 78), 1.35 if ring else 1.0 if blade else 0.75)
        if x >= 12 and 2 <= y <= 12:
            return s(base, 0.72 if y % 2 else 0.96)
        if y == 0:
            return s(base, 1.06)
        return s(base, 0.92 if y > 13 else 1.0)
    return draw(f)


def ac_case():
    base = (212, 212, 204)
    return draw(lambda x, y: s(base, 0.78 if y in (4, 6, 8) and 4 < x < 13 else 1.05 if y == 0 else 0.86 if x == 15 else 1.0))


def flower_box_side():
    """Two weathered boards held by iron straps."""
    base = (124, 82, 52)

    def f(x, y):
        if x in (3, 12):
            return (58, 56, 54)
        k = 0.66 if y % 3 == 2 else 1.1 if y % 3 == 0 else 1.0
        if (x * 3 + (y // 3) * 7) % 11 == 0:
            k *= 0.86
        return s(base, k)
    return draw(f)


def flower_box_blooms():
    """Geraniums: a loose leaf bank with clustered red, pink and white heads."""
    rng = random.Random(77)
    im = canvas()
    p = im.load()
    for x in range(16):
        top = 9 + rng.randrange(0, 3)
        for y in range(top, 16):
            if y > 11 or rng.random() < 0.8:
                p[x, y] = (*s((62, 118, 52), rng.choice((0.74, 0.92, 1.1))), 255)
    for cx, cy, c in ((2, 7, (214, 46, 56)), (6, 9, (240, 150, 178)), (9, 6, (214, 46, 56)), (13, 8, (244, 236, 230)), (11, 10, (226, 76, 96))):
        for dx, dy, k in ((0, 0, 1.12), (1, 0, 1.0), (0, 1, 0.9), (1, 1, 0.8), (-1, 1, 0.86), (0, -1, 1.18)):
            x, y = cx + dx, cy + dy
            if 0 <= x < 16:
                p[x, y] = (*s(c, k), 255)
        for y in range(cy + 2, 13):
            if p[cx, y][3] == 0:
                p[cx, y] = (58, 104, 48, 255)
    return im


def vending(half):
    """Red drinks machine: lit shelves of cans above, buttons, coin slot and delivery flap below."""
    red = (188, 40, 44)
    cans = ((226, 60, 56), (62, 132, 206), (244, 190, 60), (74, 164, 96), (236, 236, 230), (138, 84, 176))

    def f(x, y):
        edge = x in (0, 1, 14, 15)
        if half == "upper":
            if edge or y < 2:
                return s(red, 1.2 if x <= 1 or y == 0 else 0.86)
            shelf = (y - 2) % 5
            if shelf == 4:
                return (196, 200, 196)
            if (x - 2) % 2 == 0 and shelf >= 1:
                c = cans[((x - 2) // 2 + (y // 5) * 2) % 6]
                return s(c, 1.12 if shelf == 1 else 0.96)
            return (236, 244, 246) if shelf < 2 else (206, 222, 228)
        if edge or y > 13:
            return s(red, 1.2 if x == 0 else 0.62 if y > 13 else 0.86)
        if y in (1,) and x % 2 == 0:
            return (120, 236, 160)
        if x in (11, 12) and 3 <= y <= 6:
            return (40, 42, 46) if x == 11 and y != 6 else (188, 190, 188)
        if 8 <= y <= 12 and 3 <= x <= 10:
            return (34, 36, 40) if y > 8 else (150, 152, 152)
        return s(red, 1.02 if y < 8 else 0.94)
    return draw(f)


def vending_side():
    red = (176, 38, 42)
    return draw(lambda x, y: s(red, 1.16 if x == 0 else 0.7 if x == 15 or y == 15 else 0.9 if x in (5, 10) else 1.0))


def boardwalk_planks():
    """Honey-coloured decking: narrow boards in a running bond, nail heads at every butt joint."""
    base = (206, 156, 78)
    rng = random.Random(55)
    butt = (3, 11, 7, 15)
    tone = [[rng.choice((0.90, 0.97, 1.03, 1.10)) for _ in range(2)] for _ in range(4)]
    grain = [rng.randrange(16) for _ in range(4)]

    def f(x, y):
        b = y // 4
        if y % 4 == 3:
            return s(base, 0.58, -6)
        if x == butt[b]:
            return s(base, 0.66, -6)
        if (x - butt[b]) % 16 in (1, 15) and y % 4 == 1:
            return s(base, 0.80)
        k = tone[b][1 if x > butt[b] else 0]
        if y % 4 == 0:
            k *= 1.07
        if y % 4 == 2 and (x - grain[b]) % 16 < 6:
            k *= 0.90
        return s(base, k)
    return draw(f)


def boardwalk_timber():
    """Squared rail timber: long grain up the post, a dark check, pale end chamfer."""
    base = (194, 142, 68)

    def f(x, y):
        k = (1.12, 1.0, 0.94, 1.02, 0.86, 0.98)[x % 6]
        if y in (0, 15):
            k *= 1.12 if y == 0 else 0.74
        if x == 9 and 4 <= y <= 11:
            k = 0.68
        return s(base, k)
    return draw(f)


# ------------------------------------------------------------------ json helpers

def write_json(path, data):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(data, indent=2) + "\n")


def t(name):
    return f"{NS}:block/{name}"


def box(frm, to, tex, faces="nsewud", **over):
    """A box; over[face] = {"uv":..., "texture":..., "rotation":...} overrides one face."""
    out = {}
    for f in faces:
        out[SIDES[f]] = {"texture": tex, **over.get(f, {})}
    # UVs must stay inside 0..16 when a part sticks out of its block.
    if min(frm) < 0 or max(to) > 16:
        for f in faces:
            if "uv" not in out[SIDES[f]]:
                w = {"n": 0, "s": 0, "u": 0, "d": 0, "e": 2, "w": 2}[f]
                h = 2 if f in "ud" else 1
                out[SIDES[f]]["uv"] = [0, 0, min(16, to[w] - frm[w]), min(16, to[h] - frm[h])]
    return {"from": frm, "to": to, "faces": out}


def model(name, textures, elements, cutout=False, ao=True, display=None):
    data = {"parent": "minecraft:block/block"}
    if cutout:
        data["render_type"] = "minecraft:cutout"
    if not ao:
        data["ambientocclusion"] = False
    tx = {k: t(v) for k, v in textures.items()}
    tx.setdefault("particle", next(iter(tx.values())))
    data["textures"] = tx
    if display:
        data["display"] = display
    data["elements"] = elements
    write_json(MODELS / f"block/{name}.json", data)


def cube_all(name):
    write_json(MODELS / f"block/{name}.json", {"parent": "minecraft:block/cube_all", "textures": {"all": t(name)}})
    write_json(STATES / f"{name}.json", {"variants": {"": {"model": t(name)}}})


def slab(name, full):
    for suffix, parent in (("", "slab"), ("_top", "slab_top")):
        write_json(MODELS / f"block/{name}{suffix}.json", {"parent": f"minecraft:block/{parent}",
                   "textures": {"bottom": t(full), "top": t(full), "side": t(full)}})
    write_json(STATES / f"{name}.json", {"variants": {"type=bottom": {"model": t(name)},
               "type=top": {"model": t(name + "_top")}, "type=double": {"model": t(full)}}})


def facing_state(name, extra=None):
    """extra: {"half=lower": model, ...} to cross with facing."""
    v = {}
    for prop, m in (extra or {"": name}).items():
        for f, y in (("north", 0), ("east", 90), ("south", 180), ("west", 270)):
            key = f"facing={f}" + (f",{prop}" if prop else "")
            v[key] = {"model": t(m), **({"y": y} if y else {})}
    write_json(STATES / f"{name}.json", {"variants": v})


def item(name, parent=None):
    write_json(MODELS / f"item/{name}.json", {"parent": t(parent or name)})


def loot(name, double=False, lower=False):
    entry = {"type": "minecraft:item", "name": f"{NS}:{name}"}
    prop = lambda p: {"condition": "minecraft:block_state_property", "block": f"{NS}:{name}", "properties": p}
    if double:
        entry["functions"] = [{"function": "minecraft:set_count", "count": 2, "add": False,
                               "conditions": [prop({"type": "double"})]}, {"function": "minecraft:explosion_decay"}]
    if lower:
        entry["conditions"] = [prop({"half": "lower"})]
    write_json(LOOT / f"{name}.json", {"type": "minecraft:block", "pools": [
        {"rolls": 1, "entries": [entry], "conditions": [{"condition": "minecraft:survives_explosion"}]}]})


# ------------------------------------------------------------------ models

def course_stairs(name, tex):
    """Roof stairs drawn as four overlapping tile courses instead of two big steps. Climbs toward +x (east)."""
    top = lambda dx: {"uv": [0, 0, 16, dx], "rotation": 90}
    bottom = box([0, 0, 0], [16, 4, 16], "#tile", "nsewd", d={"cullface": "down"}, e={"cullface": "east"},
                 n={"cullface": "north"}, s={"cullface": "south"}, w={"cullface": "west"})
    up0 = box([0, 0, 0], [16, 4, 16], "#tile", "u", u=top(16))
    straight, outer, inner = [bottom, up0], [bottom, up0], [bottom, up0]
    for k in range(1, 4):
        a, y = 4 * k - 1, 4 * k  # each course laps one pixel over the one below
        straight.append(box([a, y, 0], [16, y + 4, 16], "#tile", "nsewu", u=top(16 - a)))
        outer.append(box([a, y, a], [16, y + 4, 16], "#tile", "nsewu", u=top(16 - a)))
        inner.append(box([a, y, 0], [16, y + 4, 16], "#tile", "nsewu", u=top(16 - a)))
        inner.append(box([0, y, a], [a, y + 4, 16], "#tile", "nswu"))
    model(name, {"tile": tex}, straight)
    model(f"{name}_outer", {"tile": tex}, outer)
    model(f"{name}_inner", {"tile": tex}, inner)
    src = json.loads((STATES / "salt_brick_stairs.json").read_text().replace("salt_brick_stairs", name))
    for v in src["variants"].values():
        v.pop("uvlock", None)  # let the tiles turn with the slope
    write_json(STATES / f"{name}.json", src)


def rail_state(name, always=None, joined_post=None):
    """Multipart rail: a side per connection, a centre piece, and optionally a heavier post at ends and corners."""
    parts = [{"when": {d: "true"}, "apply": {"model": t(f"{name}_side"), **({"y": y} if y else {})}}
             for d, y in (("north", 0), ("east", 90), ("south", 180), ("west", 270))]
    if always:
        parts.append({"apply": {"model": t(always)}})
    if joined_post:
        no, yes = "false", "true"
        ends = [{a: yes, b: no} for a, b in (("north", "south"), ("south", "north"), ("east", "west"), ("west", "east"))]
        corners = [{a: yes, b: yes} for a in ("north", "south") for b in ("east", "west")]
        lone = [{"north": no, "south": no, "east": no, "west": no}]
        parts.append({"when": {"OR": ends + corners + lone}, "apply": {"model": t(joined_post)}})
    write_json(STATES / f"{name}.json", {"multipart": parts})


def railings():
    iron = {"iron": "railing_iron"}
    side = [box([7, 13, 0], [9, 15, 8], "#iron", "ewudn"), box([7, 2, 0], [9, 3, 8], "#iron", "ewudn"),
            box([7.5, 3, 1.5], [8.5, 13, 2.5], "#iron", "nsew"), box([7.5, 3, 5], [8.5, 13, 6], "#iron", "nsew")]
    post = [box([6.5, 0, 6.5], [9.5, 15, 9.5], "#iron", "nsewd"), box([6, 15, 6], [10, 16, 10], "#iron")]
    model("promenade_railing_side", iron, side)
    model("promenade_railing_bar", iron, [box([7.5, 0, 7.5], [8.5, 13, 8.5], "#iron", "nsew")])
    model("promenade_railing_post", iron, post)
    rail_state("promenade_railing", "promenade_railing_bar", "promenade_railing_post")
    far = lambda e: [{**x, "from": [x["from"][0], x["from"][1], 16 - x["to"][2]],
                      "to": [x["to"][0], x["to"][1], 16 - x["from"][2]]} for x in e]
    ends = lambda e: [{**x, "from": [x["from"][0], x["from"][1], z + x["from"][2]],
                       "to": [x["to"][0], x["to"][1], z + x["to"][2]]} for z in (-6, 6) for x in e]
    model("promenade_railing_inventory", iron, side + far(side) + ends(post))

    stone = {"stone": "balustrade_stone", "lattice": "balustrade_lattice"}
    bside = [box([5, 0, 0], [11, 3, 8], "#stone", "ewudn"), box([4, 13, 0], [12, 16, 8], "#stone", "ewudn"),
             box([7, 3, 0], [9, 13, 8], "#lattice", "ew", e={"uv": [0, 0, 8, 10]}, w={"uv": [0, 0, 8, 10]})]
    bpost = [box([5, 0, 5], [11, 13, 11], "#stone", "nsewd"), box([4, 13, 4], [12, 16, 12], "#stone")]
    model("stone_balustrade_side", stone, bside, cutout=True)
    model("stone_balustrade_post", stone, bpost)
    rail_state("stone_balustrade", None, "stone_balustrade_post")
    model("stone_balustrade_inventory", stone, bside + far(bside) + ends(bpost), cutout=True)

    wood = {"wood": "boardwalk_timber"}
    lie = lambda n: {"uv": [0, 0, n, 8], "rotation": 90}
    wside = [box([6.5, y, 0], [9.5, y + 4, 8], "#wood", "ewudn", e=lie(4), w=lie(4)) for y in (4, 10)]
    wpost = [box([5, 0, 5], [11, 15, 11], "#wood", "nsewd"), box([4.5, 15, 4.5], [11.5, 16, 11.5], "#wood")]
    model("boardwalk_railing_side", wood, wside)
    model("boardwalk_railing_post", wood, wpost)
    rail_state("boardwalk_railing", "boardwalk_railing_post")
    model("boardwalk_railing_inventory", wood, wside + far(wside) + ends(wpost))
    for n in ("promenade_railing", "stone_balustrade", "boardwalk_railing"):
        item(n, f"{n}_inventory")


def lamps():
    iron = {"iron": "lamp_iron"}
    shaft = [box([6.5, 0, 6.5], [9.5, 16, 9.5], "#iron", "nsew"), box([6, 7, 6], [10, 8.5, 10], "#iron")]
    base = [box([3, 0, 3], [13, 2, 13], "#iron"), box([4, 2, 4], [12, 3.5, 12], "#iron"),
            box([5, 3.5, 5], [11, 9, 11], "#iron", "nsewu"), box([5.5, 9, 5.5], [10.5, 10, 10.5], "#iron", "nsewu"),
            box([6.5, 10, 6.5], [9.5, 16, 9.5], "#iron", "nsew")]
    model("promenade_lamp_post", iron, shaft)
    model("promenade_lamp_post_base", iron, base)
    write_json(STATES / "promenade_lamp_post.json", {"variants": {
        "base=true": {"model": t("promenade_lamp_post_base")}, "base=false": {"model": t("promenade_lamp_post")}}})
    item("promenade_lamp_post", "promenade_lamp_post_base")
    glow = {"uv": [0, 0, 16, 16]}
    head = [box([6.5, 0, 6.5], [9.5, 1.5, 9.5], "#iron", "nsew"), box([5.5, 1.5, 5.5], [10.5, 3, 10.5], "#iron"),
            box([4.5, 3, 4.5], [11.5, 11, 11.5], "#glass", "nsew", n=glow, s=glow, e=glow, w=glow),
            box([3.5, 11, 3.5], [12.5, 12.5, 12.5], "#iron"), box([5, 12.5, 5], [11, 14, 11], "#iron", "nsewu"),
            box([6.5, 14, 6.5], [9.5, 15, 9.5], "#iron", "nsewu"), box([7.5, 15, 7.5], [8.5, 17, 8.5], "#iron", "nsewu")]
    head += [box([x, 3, z], [x + 1, 11, z + 1], "#iron", "nsew") for x in (4, 11) for z in (4, 11)]
    model("promenade_lantern", {"iron": "lamp_iron", "glass": "promenade_lantern_glass"}, head, ao=False)
    write_json(STATES / "promenade_lantern.json", {"variants": {"": {"model": t("promenade_lantern")}}})
    item("promenade_lantern")


def awnings():
    for c in AWNING:
        full = {"uv": [0, 0, 16, 16]}
        cloth = box([0, 12.5, 0], [16, 13.5, 16], "#cloth", "nsewud", u=full, d=full,
                    n={"uv": [0, 14, 16, 15]}, e={"uv": [0, 0, 1, 16], "rotation": 90}, w={"uv": [0, 0, 1, 16], "rotation": 90})
        cloth["rotation"] = {"origin": [8, 13, 16], "axis": "x", "angle": -22.5}
        # The cloth's low edge ends near z 1.2, y 6.9; the scalloped valance hangs from there.
        val = box([0, 2.5, 1.2], [16, 7.5, 1.4], "#valance", "ns", n={"uv": [0, 0, 16, 5]}, s={"uv": [0, 0, 16, 5]})
        model(f"{c}_awning", {"cloth": f"{c}_awning", "valance": f"{c}_awning_valance"}, [cloth, val], cutout=True, ao=False)
        facing_state(f"{c}_awning")
        item(f"{c}_awning")


def cafe():
    green = {"weave": "cafe_iron", "iron": "lamp_iron"}
    model("cafe_table", green, [
        box([1, 11.5, 3], [15, 13, 13], "#weave"), box([3, 11.5, 1], [13, 13, 3], "#weave", "newud"),
        box([3, 11.5, 13], [13, 13, 15], "#weave", "sewud"), box([7.25, 0, 7.25], [8.75, 11.5, 8.75], "#iron", "nsew"),
        box([7.4, 13, 7.4], [8.6, 16, 8.6], "#iron", "nsewu"),
        box([3, 0, 7], [13, 1, 9], "#iron"), box([7, 0, 3], [9, 1, 7], "#iron", "newu"), box([7, 0, 9], [9, 1, 13], "#iron", "sewu")])
    write_json(STATES / "cafe_table.json", {"variants": {"": {"model": t("cafe_table")}}})
    item("cafe_table")
    # North = the seat's open front, like the other chairs.
    legs = [box([x, 0, z], [x + 1, 8, z + 1], "#iron", "nsewd") for x in (2.5, 12.5) for z in (2.5, 12.5)]
    model("cafe_chair", green, legs + [
        box([2, 8, 2], [14, 9, 14], "#weave"), box([2.5, 9, 13], [3.5, 18, 14], "#iron", "nsewu"),
        box([12.5, 9, 13], [13.5, 18, 14], "#iron", "nsewu"), box([3.5, 12, 13.2], [12.5, 17, 13.8], "#weave", "nsud"),
        box([3.5, 17, 13], [12.5, 18, 14], "#iron", "nsud")])
    facing_state("cafe_chair")
    item("cafe_chair")
    for c in ("green", "ochre"):
        tiers, parts = [(-13, 29, 9), (-9, 25, 10.5), (-4, 20, 12), (1, 15, 13.5), (5, 11, 15)], []
        for i, (a, b, y) in enumerate(tiers):
            # Each tier shows its own part of one cloth, so ribs and hem line up from the tip to the rim.
            u0, u1 = (a + 13) / 42 * 16, (b + 13) / 42 * 16
            part = {"uv": [u0, u0, u1, u1]}
            edge = {"uv": [u0, u0, u1, min(16, u0 + 0.8)]}
            parts.append(box([a, y, a], [b, y + 1.5, b], "#cloth", "nsewud", u=part, d=part, n=edge, s=edge, e=edge, w=edge))
        for f, frm, to in (("ns", [-13, 6.5, -13], [29, 9, -12.8]), ("ns", [-13, 6.5, 28.8], [29, 9, 29]),
                           ("ew", [-13, 6.5, -13], [-12.8, 9, 29]), ("ew", [28.8, 6.5, -13], [29, 9, 29])):
            uv = {"uv": [0, 0, 16, 5]}
            parts.append(box(frm, to, "#valance", f, **{k: uv for k in f}))
        parts += [box([7.4, 0, 7.4], [8.6, 9, 8.6], "#iron", "nsew"), box([7, 16.5, 7], [9, 18, 9], "#iron", "nsewu")]
        small = {k: {"rotation": [30, 225, 0], "translation": [0, -2, 0], "scale": [0.36] * 3} for k in ("gui",)}
        small["ground"] = {"translation": [0, 2, 0], "scale": [0.2] * 3}
        small["fixed"] = {"scale": [0.36] * 3}
        for k in ("thirdperson_righthand", "firstperson_righthand"):
            small[k] = {"rotation": [0, 45, 0], "translation": [0, 2, 0], "scale": [0.28] * 3}
        model(f"{c}_parasol", {"cloth": f"{c}_parasol", "valance": f"{c}_parasol_fringe", "iron": "lamp_iron"},
              parts, cutout=True, ao=False, display=small)
        write_json(STATES / f"{c}_parasol.json", {"variants": {"": {"model": t(f"{c}_parasol")}}})
        item(f"{c}_parasol")


def wall_props():
    model("air_conditioner", {"front": "air_conditioner_front", "case": "air_conditioner_case", "iron": "lamp_iron"}, [
        box([1, 3, 8], [15, 13, 15], "#case", "nsewud", n={"texture": "#front", "uv": [0, 0, 16, 14]}),
        box([2, 1.5, 9], [3, 3, 16], "#iron"), box([13, 1.5, 9], [14, 3, 16], "#iron"),
        box([12, 5, 15], [13, 6, 16], "#iron", "ewud")])
    facing_state("air_conditioner")
    item("air_conditioner")
    model("flower_box", {"side": "flower_box_side", "blooms": "flower_box_blooms", "soil": "flower_box_soil"}, [
        box([0, 5, 9.5], [16, 10.5, 15.5], "#side", "nsewd"), box([0, 9.5, 10], [16, 9.8, 15], "#soil", "u"),
        box([0, 6, 11.5], [16, 22, 11.5], "#blooms", "ns", n={"uv": [0, 0, 16, 16]}, s={"uv": [0, 0, 16, 16]}),
        box([0, 5, 13.5], [16, 21, 13.5], "#blooms", "ns", n={"uv": [16, 0, 0, 16]}, s={"uv": [16, 0, 0, 16]})], cutout=True)
    facing_state("flower_box")
    item("flower_box")
    for h in ("lower", "upper"):
        els = [box([1, 0, 3], [15, 16, 16], "#side", "nsew" + ("u" if h == "upper" else "d"), n={"texture": "#front", "uv": [0, 0, 16, 16]})]
        model(f"vending_machine_{h}", {"side": "vending_machine_side", "front": f"vending_machine_{h}"}, els)
    facing_state("vending_machine", {"half=lower": "vending_machine_lower", "half=upper": "vending_machine_upper"})
    lower = box([1, 0, 3], [15, 16, 16], "#side", "nsewd", n={"texture": "#lower", "uv": [0, 0, 16, 16]})
    upper = box([1, 16, 3], [15, 32, 16], "#side", "nsewu", n={"texture": "#upper", "uv": [0, 0, 16, 16]})
    model("vending_machine_item", {"side": "vending_machine_side", "lower": "vending_machine_lower", "upper": "vending_machine_upper"},
          [lower, upper], display={"gui": {"rotation": [30, 225, 0], "translation": [0, -3.5, 0], "scale": [0.42] * 3},
                                   "ground": {"translation": [0, 1, 0], "scale": [0.2] * 3}, "fixed": {"translation": [0, -4, 0], "scale": [0.45] * 3},
                                   "thirdperson_righthand": {"rotation": [75, 45, 0], "translation": [0, 0, 0], "scale": [0.3] * 3},
                                   "firstperson_righthand": {"rotation": [0, 225, 0], "translation": [0, -1, 0], "scale": [0.3] * 3}})
    item("vending_machine", "vending_machine_item")


def quay():
    cube_all("quay_concrete")
    model("quay_rib", {"wall": "quay_concrete", "rib": "quay_rib"}, [
        box([0, 0, 5], [16, 16, 16], "#wall", "nsewud", s={"cullface": "south"}, u={"cullface": "up"}, d={"cullface": "down"}),
        box([5, 0, 0], [11, 16, 5], "#rib", "newud", n={"uv": [0, 0, 8, 16]}, u={"cullface": "up"}, d={"cullface": "down"})])
    facing_state("quay_rib")
    item("quay_rib")


# ------------------------------------------------------------------ recipes, tags, names

def shaped(name, pattern, key, count=1, group=None):
    write_json(RECIPES / f"{name}.json", {"type": "minecraft:crafting_shaped", "category": "building",
               **({"group": group} if group else {}), "pattern": pattern,
               "key": {k: ({"tag": v[1:]} if v[0] == "#" else {"item": v}) for k, v in key.items()},
               "result": {"id": f"{NS}:{name}", "count": count}})


def recipes():
    mc, pz = "minecraft:", f"{NS}:"
    for roof, dye in (("vermilion", "orange"), ("jade", "green"), ("slate", "gray")):
        full = f"{roof}_roof_tiles"
        shaped(full, ["TTT", "TDT", "TTT"], {"T": mc + "terracotta", "D": f"{mc}{dye}_dye"}, 8)
        shaped(f"{roof}_roof_tile_stairs", ["T  ", "TT ", "TTT"], {"T": pz + full}, 4)
        shaped(f"{roof}_roof_tile_slab", ["TTT"], {"T": pz + full}, 6)
    shaped("stucco", ["SCS", "CWC", "SCS"], {"S": mc + "sand", "C": mc + "clay_ball", "W": mc + "white_dye"}, 8)
    shaped("quay_concrete", ["CC", "CC"], {"C": pz + "cast_concrete"}, 4)
    shaped("quay_rib", ["Q", "Q"], {"Q": pz + "quay_concrete"}, 2)
    shaped("promenade_railing", ["IWI", "III"], {"I": mc + "iron_ingot", "W": mc + "white_dye"}, 16)
    shaped("stone_balustrade", ["SSS", "S S", "SSS"], {"S": mc + "deepslate_bricks"}, 8)
    shaped("promenade_lamp_post", [" N ", " I ", "NIN"], {"I": mc + "iron_ingot", "N": mc + "iron_nugget"}, 4)
    shaped("promenade_lantern", ["NIN", "GTG", "NIN"], {"I": mc + "iron_ingot", "N": mc + "iron_nugget", "G": mc + "glass_pane", "T": mc + "glowstone"}, 2)
    for c in AWNING:
        shaped(f"{c}_awning", ["CWC", "S S"], {"C": f"{mc}{c}_wool", "W": mc + "white_wool", "S": mc + "stick"}, 6, "awning")
    for c, dye in (("green", "green"), ("ochre", "yellow")):
        shaped(f"{c}_parasol", ["CCC", " S ", " S "], {"C": f"{mc}{dye}_wool", "S": mc + "stick"}, 1, "parasol")
    shaped("cafe_table", ["III", " I ", " N "], {"I": mc + "iron_nugget", "N": mc + "iron_ingot"}, 2)
    shaped("cafe_chair", ["N  ", "NNN", "N N"], {"N": mc + "iron_nugget"}, 2)
    shaped("air_conditioner", ["III", "IRI", "INI"], {"I": mc + "iron_nugget", "R": mc + "redstone", "N": mc + "iron_ingot"}, 1)
    shaped("flower_box", ["FFF", "PDP"], {"F": "#minecraft:small_flowers", "P": "#minecraft:planks", "D": mc + "dirt"}, 2)
    shaped("vending_machine", ["IRI", "IGI", "IRI"], {"I": mc + "iron_ingot", "R": mc + "redstone", "G": mc + "glass"}, 1)
    shaped("boardwalk_planks", ["PPP", "PNP", "PPP"], {"P": "#minecraft:planks", "N": mc + "iron_nugget"}, 8)
    shaped("boardwalk_slab", ["PPP"], {"P": pz + "boardwalk_planks"}, 6)
    shaped("boardwalk_railing", ["PSP", "PSP"], {"P": pz + "boardwalk_planks", "S": mc + "stick"}, 6)


ROOFS = ("vermilion_roof", "jade_roof", "slate_roof")
WOOD = ("boardwalk_planks", "boardwalk_slab", "boardwalk_railing", "flower_box")
CLOTH = ("red_awning", "green_awning", "blue_awning", "green_parasol", "ochre_parasol")
STAIRS = tuple(f"{r}_tile_stairs" for r in ROOFS)
SLABS = tuple(f"{r}_tile_slab" for r in ROOFS) + ("boardwalk_slab",)
METAL_STONE = tuple(f"{r}_tiles" for r in ROOFS) + STAIRS + SLABS[:3] + (
    "stucco", "quay_concrete", "quay_rib", "promenade_railing", "stone_balustrade", "promenade_lamp_post",
    "promenade_lantern", "cafe_table", "cafe_chair", "air_conditioner", "vending_machine")
NAMES = {"quay_rib": "Ribbed Quay Wall", "cafe_table": "Café Table", "cafe_chair": "Café Chair",
         "red_awning": "Red Striped Awning", "green_awning": "Green Striped Awning", "blue_awning": "Blue Striped Awning",
         "flower_box": "Window Flower Box"}


def add_tag(path, names):
    data = json.loads(path.read_text()) if path.exists() else {"replace": False, "values": []}
    data["values"] += [f"{NS}:{n}" for n in names if f"{NS}:{n}" not in data["values"]]
    write_json(path, data)


def tags_and_names(everything):
    add_tag(TAGS / "block/mineable/pickaxe.json", METAL_STONE)
    add_tag(TAGS / "block/mineable/axe.json", WOOD)
    for kind in ("block", "item"):
        add_tag(TAGS / kind / "stairs.json", STAIRS)
        add_tag(TAGS / kind / "slabs.json", SLABS)
    # Insert the names as text so the rest of the language file keeps its layout.
    text = LANG.read_text(encoding="utf-8")
    have = json.loads(text)
    new = [f'  "block.{NS}.{n}": "{NAMES.get(n, n.replace("_", " ").title())}"' for n in everything
           if f"block.{NS}.{n}" not in have]
    if new:
        anchor = f'  "block.{NS}.asphalt_slab": "Asphalt Slab",\n'
        assert anchor in text
        LANG.write_text(text.replace(anchor, anchor + ",\n".join(new) + ",\n"), encoding="utf-8")


def main():
    art = {"vermilion_roof_tiles": vermilion_roof(), "jade_roof_tiles": jade_roof(), "slate_roof_tiles": slate_roof(),
           "stucco": stucco(), "quay_concrete": quay_concrete(), "quay_rib": quay_rib(),
           "balustrade_stone": balustrade_stone(), "balustrade_lattice": balustrade_lattice(),
           "railing_iron": railing_iron(), "lamp_iron": lamp_iron(), "promenade_lantern_glass": lantern_glass(),
           "green_parasol": parasol_cloth((56, 124, 78), CREAM), "ochre_parasol": parasol_cloth((206, 128, 52), CREAM),
           "green_parasol_fringe": awning_valance((56, 124, 78)), "ochre_parasol_fringe": awning_valance((206, 128, 52)),
           "cafe_iron": cafe_iron(), "air_conditioner_front": ac_front(), "air_conditioner_case": ac_case(),
           "flower_box_side": flower_box_side(), "flower_box_blooms": flower_box_blooms(),
           "flower_box_soil": draw(lambda x, y: s((74, 54, 38), (0.8, 1.0, 1.16)[(x * 7 + y * 5 + x * y) % 3])),
           "vending_machine_lower": vending("lower"), "vending_machine_upper": vending("upper"),
           "vending_machine_side": vending_side(), "boardwalk_planks": boardwalk_planks(), "boardwalk_timber": boardwalk_timber()}
    for c, rgb in AWNING.items():
        art[f"{c}_awning"] = awning_cloth(rgb)
        art[f"{c}_awning_valance"] = awning_valance(rgb)
    for name, im in art.items():
        save_png(im, TEX / f"{name}.png")

    for r in ROOFS:
        cube_all(f"{r}_tiles")
        course_stairs(f"{r}_tile_stairs", f"{r}_tiles")
        slab(f"{r}_tile_slab", f"{r}_tiles")
        for n in (f"{r}_tiles", f"{r}_tile_stairs", f"{r}_tile_slab"):
            item(n)
    for n in ("stucco", "boardwalk_planks"):
        cube_all(n)
        item(n)
    item("quay_concrete")
    slab("boardwalk_slab", "boardwalk_planks")
    item("boardwalk_slab")
    quay()
    railings()
    lamps()
    awnings()
    cafe()
    wall_props()
    recipes()
    everything = METAL_STONE + WOOD + CLOTH
    for n in everything:
        loot(n, double=n in SLABS, lower=n == "vending_machine")
    tags_and_names(everything)
    print(f"{len(everything)} streetscape blocks, {len(art)} textures written")


if __name__ == "__main__":
    main()
