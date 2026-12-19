"""Furniture (DESIGN-DOCUMENT §17a): textures, block models, blockstates, item models, loot tables,
recipes and tool tags for the wooden chair, cushioned armchair, dining table and writing desk.

Every piece has its own drawings, made for its material:
  * wooden_chair       honey oak with straight vertical grain; a woven rush seat (four triangles of
                       straw meeting in the middle, the way rush seats are wrapped)
  * cushioned_armchair burgundy velvet with piping, a button-tufted back, dark walnut bun feet
  * dining_table       wide chestnut boards with long grain, turned legs with grooved rings,
                       and an apron with a bead moulding
  * writing_desk       mahogany with flame figure, a green leather writing inset with a gilt line,
                       and a pedestal of three drawers with brass pulls

Models are drawn facing north (the sitter, or the person at the desk, faces north); the blockstates
turn them. Run from the repo root:

    python tools/textures/furniture.py
"""
from __future__ import annotations

import json
import random
from pathlib import Path

from PIL import Image

from pz_art import ramp, save

RES = Path("src/main/resources")
ASSETS = RES / "assets/projectzero"
TEX = ASSETS / "textures/block"
MODELS = ASSETS / "models"
STATES = ASSETS / "blockstates"
DATA = RES / "data/projectzero"
NS = "projectzero"


def rgba(c):
    return tuple(c[:3]) + (255,)


def canvas(c):
    return Image.new("RGBA", (16, 16), rgba(c))


# ------------------------------------------------------------------ textures

OAK = ramp((176, 124, 72), 7, 14)          # honey oak, chair frame
RUSH = ramp((196, 168, 96), 6, 12)         # dried rush
VELVET = ramp((128, 30, 44), 7, 10)        # burgundy velvet
WALNUT = ramp((86, 56, 38), 6, 12)         # dark walnut feet
CHESTNUT = ramp((150, 92, 54), 7, 16)      # dining table
MAHOGANY = ramp((120, 54, 38), 7, 14)      # writing desk
LEATHER = ramp((46, 92, 62), 6, 12)        # green desk leather
GILT = ramp((206, 164, 74), 5, 14)
BRASS = ramp((184, 140, 64), 5, 16)


def chair_frame():
    """Honey oak, straight vertical grain: long thin late-wood lines and one small pin knot."""
    rng = random.Random(101)
    im = canvas(OAK[4])
    p = im.load()
    col_tone = [rng.choice((3, 4, 4, 5)) for _ in range(16)]
    for x in range(16):
        for y in range(16):
            p[x, y] = rgba(OAK[col_tone[x]])
    for x in (2, 6, 7, 11, 14):
        y0 = rng.randrange(16)
        for i in range(rng.randrange(8, 15)):
            p[x, (y0 + i) % 16] = rgba(OAK[2])
    for x in (4, 9, 12):
        for y in range(0, 16, 3):
            p[x, (y + x) % 16] = rgba(OAK[6])     # glossy ray flecks
    # pin knot with grain bending round it
    p[9, 9] = rgba(OAK[0]); p[9, 10] = rgba(OAK[1])
    p[8, 8] = rgba(OAK[2]); p[10, 11] = rgba(OAK[2])
    return im


def chair_seat():
    """Rush seat: twisted rush wrapped round the four rails, so the strands run in square rings
    parallel to each edge and meet on the diagonals in four triangles."""
    im = canvas(RUSH[2])
    p = im.load()
    for y in range(16):
        for x in range(16):
            dx, dy = x - 7.5, y - 7.5
            ring = int(max(abs(dx), abs(dy)))
            along = y if abs(dx) > abs(dy) else x
            c = RUSH[2] if ring % 2 else RUSH[4]
            if (along + ring) % 4 == 0:
                c = RUSH[5] if ring % 2 == 0 else RUSH[3]   # the twist of each strand catching light
            if abs(abs(dx) - abs(dy)) < 0.6:
                c = RUSH[0]                                  # seams where the triangles meet
            p[x, y] = rgba(c)
    for i in range(16):                                      # shadow where the rush wraps the rail
        p[i, 0] = p[i, 15] = p[0, i] = p[15, i] = rgba(RUSH[1])
    return im


def armchair_fabric():
    """Burgundy velvet: soft nap shading in diagonal sweeps, a light piping cord along the edges."""
    rng = random.Random(202)
    im = canvas(VELVET[3])
    p = im.load()
    for y in range(16):
        for x in range(16):
            sweep = ((x + y * 2) // 5) % 3
            c = VELVET[2 + sweep] if rng.random() > 0.12 else VELVET[3]
            p[x, y] = rgba(c)
    for i in range(16):
        p[i, 0] = rgba(VELVET[6]); p[i, 1] = rgba(VELVET[1])
        p[0, i] = rgba(VELVET[5]); p[15, i] = rgba(VELVET[1])
    for x in range(2, 14, 4):
        p[x, 1] = rgba(VELVET[0])                # stitch dimples under the piping
    return im


def armchair_tufted():
    """Button-tufted back: deep buttons on a diamond lattice, folds pulled tight between them and
    the velvet puffing up in each diamond."""
    im = canvas(VELVET[4])
    p = im.load()
    for y in range(16):
        for x in range(16):
            u, v = (x + y + 4) % 8, (x - y) % 8
            d = min(u, 8 - u, v, 8 - v)
            p[x, y] = rgba(VELVET[[1, 3, 5, 6, 6][min(d, 4)]])
    for bx in range(0, 16, 4):
        for by in range(0, 16, 4):
            if (bx + by + 4) % 8 == 0:
                p[bx, by] = rgba(VELVET[0])
                if by + 1 < 16:
                    p[bx, by + 1] = rgba(VELVET[0])
                if bx + 1 < 16:
                    p[bx + 1, by] = rgba(VELVET[2])
    return im


def armchair_wood():
    """Dark walnut, lacquered: tight wavy grain and a bright lacquer streak."""
    rng = random.Random(303)
    im = canvas(WALNUT[2])
    p = im.load()
    for y in range(16):
        wave = [round(1.5 * ((x * 0.7 + y) % 4 > 2)) for x in range(16)]
        for x in range(16):
            p[x, y] = rgba(WALNUT[(y + wave[x]) % 3 + 1])
    for y in range(2, 14):
        p[5, y] = rgba(WALNUT[5]) if rng.random() > 0.2 else rgba(WALNUT[4])
    p[11, 4] = p[12, 9] = rgba(WALNUT[0])
    return im


def table_top():
    """Four wide chestnut boards running east-west, dark seams, long cathedral-free grain."""
    rng = random.Random(404)
    im = canvas(CHESTNUT[4])
    p = im.load()
    for board in range(4):
        tone = (3, 4, 4, 5)[board]
        for y in range(board * 4, board * 4 + 4):
            for x in range(16):
                p[x, y] = rgba(CHESTNUT[tone])
        gy = board * 4 + 1 + rng.randrange(2)
        x0 = rng.randrange(16)
        for i in range(rng.randrange(7, 13)):
            p[(x0 + i) % 16, gy] = rgba(CHESTNUT[tone - 1])
        p[rng.randrange(16), board * 4 + 2] = rgba(CHESTNUT[6])
        for x in range(16):
            p[x, board * 4 + 3] = rgba(CHESTNUT[1])  # seam between boards
    return im


def table_leg():
    """Turned leg: vertical grain broken by turned rings (a groove and a bright bead) every few pixels."""
    im = canvas(CHESTNUT[3])
    p = im.load()
    for y in range(16):
        for x in range(16):
            p[x, y] = rgba(CHESTNUT[3 if x % 5 else 2])
    for y, (groove, bead) in {2: (1, 6), 7: (0, 5), 13: (1, 6)}.items():
        for x in range(16):
            p[x, y] = rgba(CHESTNUT[groove])
            p[x, y + 1] = rgba(CHESTNUT[bead])
    return im


def table_apron():
    """Apron rail: horizontal grain with a bead moulding along its lower edge."""
    im = canvas(CHESTNUT[3])
    p = im.load()
    for y in range(16):
        for x in range(16):
            p[x, y] = rgba(CHESTNUT[2 if (y * 5 + x // 4) % 7 == 0 else 3])
    for x in range(16):
        p[x, 13] = rgba(CHESTNUT[5])
        p[x, 14] = rgba(CHESTNUT[1])
        p[x, 15] = rgba(CHESTNUT[0])
    return im


def desk_wood():
    """Mahogany with flame figure: chevrons of light and dark rising up the board."""
    im = canvas(MAHOGANY[3])
    p = im.load()
    for y in range(16):
        for x in range(16):
            chevron = (y + abs(x - 7) // 2) % 6
            p[x, y] = rgba(MAHOGANY[[2, 3, 4, 5, 4, 3][chevron]])
    return im


def desk_top():
    """Mahogany frame round a green leather writing inset edged with a tooled gilt line."""
    im = desk_wood()
    p = im.load()
    for y in range(2, 14):
        for x in range(2, 14):
            p[x, y] = rgba(LEATHER[3 if (x * 3 + y * 7) % 11 else 2])
    for i in range(2, 14):
        p[i, 2] = p[i, 13] = p[2, i] = p[13, i] = rgba(GILT[2])
    p[2, 2] = p[13, 13] = rgba(GILT[4])
    for i in range(16):
        p[i, 0] = rgba(MAHOGANY[6])
        p[i, 15] = rgba(MAHOGANY[1])
    p[9, 6] = p[5, 10] = rgba(LEATHER[1])         # wear in the leather
    return im


def desk_drawers():
    """A pedestal front (columns 0-5, rows 2-15) of three drawers with brass pulls and keyholes.
    Pixels 14-15 x 0-1 are the brass the 3D knobs are cut from; the rest is plain mahogany."""
    im = desk_wood()
    p = im.load()
    drawers = ((3, 6), (7, 10), (11, 14))
    for x in range(6):
        for y in range(2, 16):
            p[x, y] = rgba(MAHOGANY[1])            # gaps between drawer fronts
    for top, bottom in drawers:
        for y in range(top, bottom + 1):
            for x in range(6):
                c = MAHOGANY[4] if y == top else MAHOGANY[2] if y == bottom else MAHOGANY[3]
                p[x, y] = rgba(c)
        mid = (top + bottom) // 2
        p[2, mid] = rgba(BRASS[0])                 # keyhole
        p[0, top] = rgba(MAHOGANY[5])
    p[14, 0] = rgba(BRASS[4]); p[15, 0] = rgba(BRASS[3])
    p[14, 1] = rgba(BRASS[2]); p[15, 1] = rgba(BRASS[1])
    return im


TEXTURES = {
    "wooden_chair": chair_frame,
    "wooden_chair_seat": chair_seat,
    "cushioned_armchair": armchair_fabric,
    "cushioned_armchair_tufted": armchair_tufted,
    "cushioned_armchair_feet": armchair_wood,
    "dining_table_top": table_top,
    "dining_table_leg": table_leg,
    "dining_table_apron": table_apron,
    "writing_desk": desk_wood,
    "writing_desk_top": desk_top,
    "writing_desk_drawers": desk_drawers,
}


# ------------------------------------------------------------------ models

def tex(name):
    return f"{NS}:block/{name}"


def box(frm, to, texture, faces="all", overrides=None, rotation=None):
    """A model element using one texture on the named faces, auto-UV unless overridden."""
    names = ["north", "south", "east", "west", "up", "down"] if faces == "all" else faces
    out = {}
    for f in names:
        out[f] = {"texture": "#" + texture}
    for f, extra in (overrides or {}).items():
        out.setdefault(f, {}).update(extra)
    el = {"from": list(frm), "to": list(to), "faces": out}
    if rotation:
        el["rotation"] = rotation
    return el


# Item models for tall pieces: shrink so the backrest stays inside the slot.
TALL_DISPLAY = {
    "gui": {"rotation": [30, 225, 0], "translation": [0, -1.5, 0], "scale": [0.5, 0.5, 0.5]},
    "ground": {"rotation": [0, 0, 0], "translation": [0, 3, 0], "scale": [0.25, 0.25, 0.25]},
    "fixed": {"rotation": [0, 0, 0], "translation": [0, -1, 0], "scale": [0.45, 0.45, 0.45]},
    "thirdperson_righthand": {"rotation": [75, 45, 0], "translation": [0, 2.5, 0], "scale": [0.3, 0.3, 0.3]},
    "firstperson_righthand": {"rotation": [0, 45, 0], "translation": [0, 0, 0], "scale": [0.35, 0.35, 0.35]},
    "firstperson_lefthand": {"rotation": [0, 225, 0], "translation": [0, 0, 0], "scale": [0.35, 0.35, 0.35]},
}


def model(textures, elements, display=None):
    m = {"parent": "minecraft:block/block", "ambientocclusion": False, "textures": textures, "elements": elements}
    if display:
        m["display"] = display
    return m


def chair_model():
    side_slat = {"north": {"rotation": 90}, "south": {"rotation": 90}}
    els = [
        box((1, 0, 1), (3, 7, 3), "frame"),
        box((13, 0, 1), (15, 7, 3), "frame"),
        box((1, 0, 13), (3, 22, 15), "frame"),
        box((13, 0, 13), (15, 22, 15), "frame"),
        box((1, 22, 13), (3, 23, 15), "frame"),        # finials, a step narrower would vanish at 16px
        box((13, 22, 13), (15, 23, 15), "frame"),
        # seat: oak rails round a rush top
        box((1, 7, 1), (15, 9, 15), "frame", faces=["north", "south", "east", "west", "down"]),
        box((1, 7, 1), (15, 9, 15), "seat", faces=["up"]),
        # stretchers low between the legs
        box((3, 2, 1.5), (13, 3, 2.5), "frame", overrides=side_slat),
        box((1.5, 3, 3), (2.5, 4, 13), "frame"),
        box((13.5, 3, 3), (14.5, 4, 13), "frame"),
        # ladder back
        box((3, 12, 13.5), (13, 14, 14.5), "frame", overrides=side_slat),
        box((3, 16, 13.5), (13, 18, 14.5), "frame", overrides=side_slat),
        box((3, 20, 13.5), (13, 22, 14.5), "frame", overrides=side_slat),
    ]
    return model({"frame": tex("wooden_chair"), "seat": tex("wooden_chair_seat"),
                  "particle": tex("wooden_chair")}, els, TALL_DISPLAY)


def armchair_model():
    els = [
        box((1.5, 0, 1.5), (3.5, 2, 3.5), "feet"),
        box((12.5, 0, 1.5), (14.5, 2, 3.5), "feet"),
        box((1.5, 0, 12.5), (3.5, 2, 14.5), "feet"),
        box((12.5, 0, 12.5), (14.5, 2, 14.5), "feet"),
        box((1, 2, 1), (15, 5, 15), "fabric"),                 # skirted base
        box((3, 5, 1), (13, 8, 12.5), "fabric"),               # seat cushion
        box((0, 2, 1), (3, 13, 13), "fabric"),                 # arms
        box((13, 2, 1), (16, 13, 13), "fabric"),
        box((0, 2, 12), (16, 21, 16), "fabric", faces=["south", "east", "west", "up", "down"]),
        box((0, 2, 12), (16, 21, 16), "tufted", faces=["north"]),
        box((1, 21, 12.5), (15, 22, 15.5), "fabric"),          # rolled top of the back
    ]
    return model({"fabric": tex("cushioned_armchair"), "tufted": tex("cushioned_armchair_tufted"),
                  "feet": tex("cushioned_armchair_feet"), "particle": tex("cushioned_armchair")}, els, TALL_DISPLAY)


TABLE_TEXTURES = {"top": tex("dining_table_top"), "leg": tex("dining_table_leg"),
                  "apron": tex("dining_table_apron"), "particle": tex("dining_table_top")}


def table_parts():
    top = [box((0, 13, 0), (16, 16, 16), "top", faces=["up", "north", "south", "east", "west"]),
           box((0, 13, 0), (16, 16, 16), "apron", faces=["down"])]
    leg = [box((1, 0, 1), (3.5, 13, 3.5), "leg")]
    # Apron along the north edge, in three pieces so joined tables run one rail under the shared top.
    apron_mid = [box((3.5, 10, 1), (12.5, 13, 2), "apron")]
    apron_west = [box((0, 10, 1), (3.5, 13, 2), "apron")]
    apron_east = [box((12.5, 10, 1), (16, 13, 2), "apron")]
    return {"top": top, "leg": leg, "apron_mid": apron_mid, "apron_west": apron_west, "apron_east": apron_east}


def table_item_model():
    parts = table_parts()
    els = list(parts["top"])
    for turns in range(4):
        for el in parts["leg"] + parts["apron_mid"]:
            els.append(rotate_el(el, turns))
    return model(TABLE_TEXTURES, els)


def rotate_el(el, turns):
    """Rotate an element clockwise (seen from above) by 90 degrees per turn, for the item model."""
    (x0, y0, z0), (x1, y1, z1) = el["from"], el["to"]
    for _ in range(turns):
        x0, z0, x1, z1 = 16 - z1, x0, 16 - z0, x1
    return {**el, "from": [x0, y0, z0], "to": [x1, y1, z1]}


def desk_model():
    knob = {f: {"uv": [14, 0, 15, 1]} for f in ("north", "south", "east", "west", "up", "down")}
    els = [
        box((0, 14, 0), (16, 16, 16), "wood", faces=["north", "south", "east", "west", "down"]),
        box((0, 14, 0), (16, 16, 16), "top", faces=["up"]),
        box((1, 0, 1), (7, 14, 15), "wood", faces=["south", "east", "west", "down"]),
        box((1, 0, 1), (7, 14, 15), "drawers", faces=["north"], overrides={"north": {"uv": [0, 2, 6, 16]}}),
        box((13, 0, 1), (15, 14, 3), "wood"),
        box((13, 0, 13), (15, 14, 15), "wood"),
        box((7, 6, 13.5), (13, 14, 14.5), "wood"),
    ]
    # brass pulls, one per drawer (drawer rows 3-6, 7-10, 11-14 of the texture -> heights below)
    for y in (10.5, 6.5, 2.5):
        els.append(box((3.5, y, 0.5), (4.5, y + 1, 1), "drawers", overrides=knob))
    return model({"wood": tex("writing_desk"), "top": tex("writing_desk_top"),
                  "drawers": tex("writing_desk_drawers"), "particle": tex("writing_desk")}, els)


# ------------------------------------------------------------------ blockstates

FACING_Y = {"north": 0, "east": 90, "south": 180, "west": 270}


def facing_state(name):
    return {"variants": {f"facing={f}": ({"model": f"{NS}:block/{name}", "y": y} if y else {"model": f"{NS}:block/{name}"})
                         for f, y in FACING_Y.items()}}


def table_state():
    sides = ["north", "east", "south", "west"]
    parts = [{"apply": {"model": f"{NS}:block/dining_table_top"}}]

    def apply(piece, y):
        a = {"model": f"{NS}:block/dining_table_{piece}"}
        if y:
            a["y"] = y
        return a

    for i, side in enumerate(sides):
        y = FACING_Y[side]
        ccw, cw = sides[(i - 1) % 4], sides[(i + 1) % 4]
        # the corner leg on this side's counter-clockwise end (north side -> north-west corner)
        parts.append({"when": {side: "false", ccw: "false"}, "apply": apply("leg", y)})
        parts.append({"when": {side: "false"}, "apply": apply("apron_mid", y)})
        parts.append({"when": {side: "false", ccw: "true"}, "apply": apply("apron_west", y)})
        parts.append({"when": {side: "false", cw: "true"}, "apply": apply("apron_east", y)})
    return {"multipart": parts}


# ------------------------------------------------------------------ data

def loot(name):
    return {"type": "minecraft:block", "pools": [{"rolls": 1, "bonus_rolls": 0,
            "entries": [{"type": "minecraft:item", "name": f"{NS}:{name}"}],
            "conditions": [{"condition": "minecraft:survives_explosion"}]}]}


RECIPES = {
    "wooden_chair": {"pattern": ["P  ", "PPP", "S S"],
                     "key": {"P": {"tag": "minecraft:planks"}, "S": {"item": "minecraft:stick"}}, "count": 2},
    "cushioned_armchair": {"pattern": ["W  ", "WWW", "P P"],
                           "key": {"W": {"tag": "minecraft:wool"}, "P": {"tag": "minecraft:planks"}}, "count": 1},
    "dining_table": {"pattern": ["PPP", "S S", "S S"],
                     "key": {"P": {"tag": "minecraft:planks"}, "S": {"item": "minecraft:stick"}}, "count": 2},
    "writing_desk": {"pattern": ["PPP", "C S", "P S"],
                     "key": {"P": {"tag": "minecraft:planks"}, "S": {"item": "minecraft:stick"},
                             "C": {"item": "minecraft:chest"}}, "count": 1},
}

BLOCKS = ["wooden_chair", "cushioned_armchair", "dining_table", "writing_desk"]


def write_json(path, obj):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(obj, indent=2) + "\n", encoding="utf-8")


def add_to_tag(path, values):
    tag = json.loads(path.read_text(encoding="utf-8")) if path.exists() else {"replace": False, "values": []}
    for v in values:
        if v not in tag["values"]:
            tag["values"].append(v)
    write_json(path, tag)


def main():
    for name, draw in TEXTURES.items():
        save(draw(), TEX / f"{name}.png")

    write_json(MODELS / "block/wooden_chair.json", chair_model())
    write_json(MODELS / "block/cushioned_armchair.json", armchair_model())
    write_json(MODELS / "block/writing_desk.json", desk_model())
    for piece, els in table_parts().items():
        write_json(MODELS / f"block/dining_table_{piece}.json", {"textures": TABLE_TEXTURES, "elements": els,
                                                                  "ambientocclusion": False})
    write_json(MODELS / "block/dining_table.json", table_item_model())

    for name in ("wooden_chair", "cushioned_armchair", "writing_desk"):
        write_json(STATES / f"{name}.json", facing_state(name))
    write_json(STATES / "dining_table.json", table_state())

    for name in BLOCKS:
        write_json(MODELS / f"item/{name}.json", {"parent": f"{NS}:block/{name}"})
        write_json(DATA / f"loot_table/blocks/{name}.json", loot(name))
        r = RECIPES[name]
        write_json(DATA / f"recipe/{name}.json", {
            "type": "minecraft:crafting_shaped", "category": "building", "group": "furniture",
            "pattern": r["pattern"], "key": r["key"], "result": {"id": f"{NS}:{name}", "count": r["count"]}})

    add_to_tag(RES / "data/minecraft/tags/block/mineable/axe.json", [f"{NS}:{n}" for n in BLOCKS])


if __name__ == "__main__":
    main()
