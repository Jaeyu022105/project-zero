"""Tier 3 city blocks (DESIGN-DOCUMENT §16j, mid-century city): textures, block models, blockstates,
item models and loot tables. Original 16x16 drawings.

Run from the repo root:

    python tools/textures/city_blocks.py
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
LOOT = RES / "data/projectzero/loot_table/blocks"
NS = "projectzero"


def canvas(color):
    return Image.new("RGBA", (16, 16), (*color, 255))


def speckle(im, seed, colors, count):
    rng = random.Random(seed)
    p = im.load()
    for _ in range(count):
        x, y = rng.randrange(16), rng.randrange(16)
        p[x, y] = (*rng.choice(colors), 255)


# ------------------------------------------------------------------ textures

ASPHALT = (54, 56, 61)


def asphalt(seed=11):
    im = canvas(ASPHALT)
    p = im.load()
    rng = random.Random(seed)
    # Soft tonal patches (rolled, patched road), then aggregate grains in small clusters.
    for y in range(16):
        for x in range(16):
            if rng.random() < 0.18:
                p[x, y] = shade(ASPHALT, 0.9)[:3] + (255,)
    for _ in range(14):
        x, y = rng.randrange(16), rng.randrange(16)
        c = rng.choice([(88, 90, 94), (74, 75, 79), (40, 41, 45), (96, 92, 86)])
        p[x, y] = (*c, 255)
        if rng.random() < 0.35:
            p[(x + 1) % 16, y] = (*shade(c, 0.85)[:3], 255)
    return im


def paint_wear(p, xs, ys, seed, paint=(226, 224, 212), worn=0.08):
    rng = random.Random(seed)
    for y in ys:
        for x in xs:
            r = rng.random()
            if r < worn:
                continue  # worn through to the asphalt
            c = paint if r > 0.3 else shade(paint, 0.95)[:3]
            p[x, y] = (*c, 255)


def asphalt_line():
    im = asphalt(23)
    # One dash per block, so a row of these reads as a broken centre line.
    paint_wear(im.load(), range(7, 9), range(3, 13), 5)
    return im


def asphalt_crossing():
    im = asphalt(37)
    # One wide bar per block; alternating crossing / plain asphalt gives the zebra.
    paint_wear(im.load(), range(3, 13), range(0, 16), 9, paint=(232, 230, 220), worn=0.03)
    return im


def paving_slabs():
    base = (172, 168, 158)
    im = canvas(base)
    p = im.load()
    rng = random.Random(41)
    # Four 8x8 flags, each with its own tone, joints on the right and bottom edge of each flag.
    for fy in range(2):
        for fx in range(2):
            tone = shade(base, 0.93 + 0.12 * rng.random())[:3]
            for y in range(fy * 8, fy * 8 + 8):
                for x in range(fx * 8, fx * 8 + 8):
                    joint = (x % 8 == 7) or (y % 8 == 7)
                    edge_hi = (x % 8 == 0) or (y % 8 == 0)
                    if joint:
                        c = (118, 114, 106)
                    elif edge_hi:
                        c = shade(tone, 1.06)[:3]
                    else:
                        c = tone if rng.random() > 0.12 else shade(tone, 0.94)[:3]
                    p[x, y] = (*c, 255)
    return im


def cast_concrete():
    base = (150, 147, 140)
    im = canvas(base)
    p = im.load()
    rng = random.Random(53)
    # Board-formed: four horizontal shutter boards, grain streaks, one row of tie holes.
    for y in range(16):
        board_tone = shade(base, (0.94, 1.0, 0.97, 1.03)[y // 4])[:3]
        for x in range(16):
            c = board_tone
            if y % 4 == 3:
                c = shade(base, 0.82)[:3]
            elif rng.random() < 0.16:
                c = shade(board_tone, 0.92 if rng.random() < 0.6 else 1.07)[:3]
            p[x, y] = (*c, 255)
    for x in (3, 11):
        p[x, 9] = (88, 86, 82, 255)
        p[x + 1, 9] = (112, 110, 104, 255)
    return im


PAINT = (56, 76, 72)  # deep green-grey enamel of the city's street furniture


def lamp_pole():
    im = canvas(PAINT)
    p = im.load()
    for y in range(16):
        for x in range(16):
            c = PAINT
            if x in (6, 7):
                c = shade(PAINT, 1.35)[:3]  # long highlight down the pole
            elif x in (9, 10):
                c = shade(PAINT, 0.75)[:3]
            if y in (0, 8):
                c = shade(PAINT, 0.62)[:3]  # sleeve joints
            p[x, y] = (*c, 255)
    return im


def street_light_housing():
    im = canvas(shade(PAINT, 0.92)[:3])
    p = im.load()
    for y in range(16):
        for x in range(16):
            if y < 2:
                p[x, y] = (*shade(PAINT, 1.3)[:3], 255)  # rolled top lip
            elif (x + y) % 5 == 0 and y > 4:
                p[x, y] = (*shade(PAINT, 0.8)[:3], 255)  # pressed ribs
    for x in (2, 13):
        p[x, 3] = (190, 186, 170, 255)  # rivets
    return im


def street_light_glow():
    im = canvas((255, 238, 186))
    p = im.load()
    for y in range(16):
        for x in range(16):
            d = abs(x - 7.5) + abs(y - 7.5)
            if d > 9:
                p[x, y] = (246, 214, 150, 255)
            elif d < 3:
                p[x, y] = (255, 251, 232, 255)
            if x % 4 == 0 and y % 4 == 0:
                p[x, y] = (236, 204, 140, 255)  # prism dots in the diffuser
    return im


def subway_tile():
    im = canvas((232, 234, 230))
    p = im.load()
    # Square 4x4 glazed tiles, grout on one side, a gloss pixel in each tile.
    for y in range(16):
        for x in range(16):
            if x % 4 == 3 or y % 4 == 3:
                c = (176, 178, 174)
            elif x % 4 == 0 and y % 4 == 0:
                c = (250, 252, 250)
            else:
                c = (232, 234, 230) if (x // 4 + y // 4) % 2 else (226, 228, 225)
            p[x, y] = (*c, 255)
    return im


def subway_line_tile():
    im = canvas((232, 234, 230))
    p = im.load()
    line = (46, 120, 92)  # line colour band (the first line's green)
    # Long 8x3 strip tiles: white above, a solid line band, white pinstripe, band again below.
    for y in range(16):
        for x in range(16):
            if 5 <= y <= 9:
                c = line if y != 7 else (238, 240, 236)
                if (x + (y // 3) * 4) % 8 == 7:
                    c = shade(line, 0.7)[:3] if y != 7 else (196, 198, 194)
            else:
                c = (232, 234, 230)
                if y % 4 == 3 or (x + (y // 4) * 4) % 8 == 7:
                    c = (176, 178, 174)
            p[x, y] = (*c, 255)
    return im


# ------------------------------------------------------------------ models / states

def write_json(path, data):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(data, indent=2) + "\n")


def cube_all(name, tex=None):
    write_json(MODELS / f"block/{name}.json",
               {"parent": "minecraft:block/cube_all", "textures": {"all": f"{NS}:block/{tex or name}"}})


def simple_state(name):
    write_json(STATES / f"{name}.json", {"variants": {"": {"model": f"{NS}:block/{name}"}}})


def axis_state(name):
    write_json(STATES / f"{name}.json", {"variants": {
        "axis=z": {"model": f"{NS}:block/{name}"},
        "axis=x": {"model": f"{NS}:block/{name}", "y": 90},
    }})


def road_marking(name):
    # Painted top, plain asphalt on the sides and bottom.
    write_json(MODELS / f"block/{name}.json", {
        "parent": "minecraft:block/cube",
        "textures": {"particle": f"{NS}:block/asphalt", "up": f"{NS}:block/{name}",
                     "down": f"{NS}:block/asphalt", "north": f"{NS}:block/asphalt", "south": f"{NS}:block/asphalt",
                     "east": f"{NS}:block/asphalt", "west": f"{NS}:block/asphalt"}})


def box(frm, to, tex, faces="nsewud", uv_map=None):
    names = {"n": "north", "s": "south", "e": "east", "w": "west", "u": "up", "d": "down"}
    return {"from": frm, "to": to, "faces": {names[f]: {"texture": tex} for f in faces}}


def lamp_pole_model():
    write_json(MODELS / "block/lamp_pole.json", {
        "parent": "minecraft:block/block",
        "textures": {"particle": f"{NS}:block/lamp_pole", "pole": f"{NS}:block/lamp_pole"},
        "elements": [box([6, 0, 6], [10, 16, 10], "#pole")]})


def street_light_model():
    # Facing NORTH = the lamp hangs out toward -z; the pole stands on the +z side of this block.
    write_json(MODELS / "block/street_light.json", {
        "parent": "minecraft:block/block",
        "textures": {"particle": f"{NS}:block/street_light_housing", "pole": f"{NS}:block/lamp_pole",
                     "housing": f"{NS}:block/street_light_housing", "glow": f"{NS}:block/street_light_glow"},
        "elements": [
            box([7, 9, 9], [9, 11, 16], "#pole", "ewud"),                     # arm out of the pole
            box([7, 11, 12], [9, 12, 15], "#pole", "ewnsu"),                  # brace over the arm
            box([4, 8, 2], [12, 12, 10], "#housing", "nsewu"),                # shallow cobra-head shade
            box([5, 7, 3], [11, 8, 9], "#glow", "nsewd"),                     # lit diffuser underneath
        ]})


def facing_state(name):
    write_json(STATES / f"{name}.json", {"variants": {
        "facing=north": {"model": f"{NS}:block/{name}"},
        "facing=east": {"model": f"{NS}:block/{name}", "y": 90},
        "facing=south": {"model": f"{NS}:block/{name}", "y": 180},
        "facing=west": {"model": f"{NS}:block/{name}", "y": 270},
    }})


def slab(name, full, tex):
    t = f"{NS}:block/{tex}"
    write_json(MODELS / f"block/{name}.json",
               {"parent": "minecraft:block/slab", "textures": {"bottom": t, "top": t, "side": t}})
    write_json(MODELS / f"block/{name}_top.json",
               {"parent": "minecraft:block/slab_top", "textures": {"bottom": t, "top": t, "side": t}})
    write_json(STATES / f"{name}.json", {"variants": {
        "type=bottom": {"model": f"{NS}:block/{name}"},
        "type=top": {"model": f"{NS}:block/{name}_top"},
        "type=double": {"model": f"{NS}:block/{full}"},
    }})


def item_model(name, parent=None):
    write_json(MODELS / f"item/{name}.json", {"parent": parent or f"{NS}:block/{name}"})


def loot(name, slab_block=False):
    entry = {"type": "minecraft:item", "name": f"{NS}:{name}"}
    if slab_block:
        entry["functions"] = [{"function": "minecraft:set_count", "count": 2, "add": False,
                               "conditions": [{"condition": "minecraft:block_state_property", "block": f"{NS}:{name}",
                                               "properties": {"type": "double"}}]},
                              {"function": "minecraft:explosion_decay"}]
    write_json(LOOT / f"{name}.json", {"type": "minecraft:block", "pools": [
        {"rolls": 1, "entries": [entry], "conditions": [{"condition": "minecraft:survives_explosion"}]}]})


def main():
    textures = {
        "asphalt": asphalt(), "asphalt_line": asphalt_line(), "asphalt_crossing": asphalt_crossing(),
        "paving_slabs": paving_slabs(), "cast_concrete": cast_concrete(), "lamp_pole": lamp_pole(),
        "street_light_housing": street_light_housing(), "street_light_glow": street_light_glow(),
        "subway_tile": subway_tile(), "subway_line_tile": subway_line_tile(),
    }
    for name, im in textures.items():
        save_png(im, TEX / f"{name}.png")

    for name in ("asphalt", "paving_slabs", "cast_concrete", "subway_tile", "subway_line_tile"):
        cube_all(name)
        simple_state(name)
        item_model(name)
        loot(name)
    for name in ("asphalt_line", "asphalt_crossing"):
        road_marking(name)
        axis_state(name)
        item_model(name)
        loot(name)
    slab("asphalt_slab", "asphalt", "asphalt")
    item_model("asphalt_slab")
    loot("asphalt_slab", slab_block=True)
    slab("paving_slab", "paving_slabs", "paving_slabs")
    item_model("paving_slab")
    loot("paving_slab", slab_block=True)
    lamp_pole_model()
    simple_state("lamp_pole")
    item_model("lamp_pole")
    loot("lamp_pole")
    street_light_model()
    facing_state("street_light")
    item_model("street_light")
    loot("street_light")
    print("city blocks written")


if __name__ == "__main__":
    main()
