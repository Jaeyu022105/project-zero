"""Tier 4 modern capital blocks (DESIGN-DOCUMENT §16j): textures, block and item models, blockstates and loot.
Original 16x16 drawings.

Run from the repo root:

    python tools/textures/skyline_blocks.py
"""
import json
import random
from pathlib import Path

from PIL import Image

from pz_art import save as save_png, shade

RES = Path("src/main/resources")
TEX = RES / "assets/projectzero/textures/block"
ITEM_TEX = RES / "assets/projectzero/textures/item"
MODELS = RES / "assets/projectzero/models"
STATES = RES / "assets/projectzero/blockstates"
LOOT = RES / "data/projectzero/loot_table/blocks"
NS = "projectzero"

NEON = {  # tube core, glow halo
    "red": ((255, 214, 208), (236, 54, 62)),
    "pink": ((255, 222, 244), (244, 86, 190)),
    "cyan": ((214, 255, 255), (40, 214, 236)),
    "amber": ((255, 242, 200), (250, 168, 40)),
    "violet": ((236, 220, 255), (150, 86, 246)),
}


def canvas(color, a=255):
    return Image.new("RGBA", (16, 16), (*color[:3], a))


def px(c, a=255):
    return (*c[:3], a)


# ------------------------------------------------------------------ textures

def curtain_glass():
    """Blue-grey reflective glazing with a steel mullion grid and a diagonal sky sheen."""
    glass = (92, 128, 150)
    im = canvas(glass, 200)
    p = im.load()
    for y in range(16):
        for x in range(16):
            sheen = (x + y) % 16
            c, a = glass, 196
            if 3 <= sheen <= 5:
                c, a = shade(glass, 1.32), 210
            elif sheen == 6:
                c, a = shade(glass, 1.15), 204
            if y >= 8:
                c = shade(c, 0.93)  # lower pane a touch darker: a spandrel line between floors
            p[x, y] = px(c, a)
    steel = (168, 174, 178)
    for i in range(16):
        p[0, i] = px(steel)
        p[i, 0] = px(steel)
        p[i, 8] = px(shade(steel, 0.8))
    return im


def deep_glass():
    """Thick clear glazing for tubes under water: two small studs and one speck of light, so the sea shows and not the glass."""
    im = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    p = im.load()
    p[0, 0] = p[15, 15] = px((112, 146, 150))
    p[5, 5] = px((120, 154, 164))
    return im


def curtain_pane_edge():
    im = canvas((168, 174, 178))
    p = im.load()
    for y in range(16):
        for x in range(16):
            if x in (7, 8):
                p[x, y] = px((196, 200, 204))
    return im


def brushed_steel():
    base = (176, 180, 184)
    im = canvas(base)
    p = im.load()
    rng = random.Random(7)
    for y in range(16):
        row = 0.95 + 0.1 * rng.random()  # horizontal brush strokes
        for x in range(16):
            c = shade(base, row + (0.04 if rng.random() < 0.15 else 0))
            p[x, y] = px(c)
    for x in range(16):
        p[x, 15] = px(shade(base, 0.78))
    for y in range(16):
        p[15, y] = px(shade(base, 0.82))
    return im


def steel_beam_side():
    """I-beam seen from the side: the web with two flanges along the edges and bolt rows."""
    base = (96, 104, 110)
    im = canvas(base)
    p = im.load()
    for y in range(16):
        for x in range(16):
            c = base
            if x <= 2 or x >= 13:
                c = shade(base, 1.22 if x in (0, 13) else 1.08)  # flanges
            elif x in (3, 12):
                c = shade(base, 0.7)  # fillet shadow
            p[x, y] = px(c)
    for y in (3, 11):
        for x in (1, 14):
            p[x, y] = px((60, 64, 68))
    return im


def steel_beam_end():
    base = (70, 76, 82)
    im = canvas(base)
    p = im.load()
    for y in range(16):
        for x in range(16):
            flange = y <= 2 or y >= 13
            web = 6 <= x <= 9
            if flange or web:
                p[x, y] = px(shade((112, 120, 126), 1.0 if (x + y) % 5 else 1.1))
            else:
                p[x, y] = px(shade(base, 0.6))
    return im


def screen_casing():
    base = (34, 36, 40)
    im = canvas(base)
    p = im.load()
    for i in range(16):
        p[i, 0] = p[0, i] = px((58, 62, 68))
        p[i, 15] = p[15, i] = px((22, 24, 26))
    for x in (3, 7, 11):
        p[x, 12] = px((70, 74, 80))  # vent slots
        p[x + 1, 12] = px((70, 74, 80))
    return im


def screen_face():
    """A lit LED panel: a pixel mosaic of a sunset advert with a bright band and a scan line."""
    im = canvas((10, 12, 18))
    p = im.load()
    for y in range(1, 15):
        for x in range(1, 15):
            if y < 6:
                c = (40, 120 + y * 14, 236)          # sky
            elif y < 10:
                c = (250, 140 + (y - 6) * 20, 60)    # sunset band
            else:
                c = (236, 60 + (x * 7) % 60, 140)    # product colour field
            if (x + y) % 2 == 0:
                c = shade(c, 0.86)                  # LED dot grid
            if y == 7 and 3 <= x <= 12:
                c = (255, 250, 236)                 # headline text bar
            p[x, y] = px(c)
    for x in range(16):
        p[x, 0] = p[x, 15] = px((24, 26, 30))
    for y in range(16):
        p[0, y] = p[15, y] = px((24, 26, 30))
    return im


def asphalt_base(seed):
    base = (54, 56, 61)
    im = canvas(base)
    p = im.load()
    rng = random.Random(seed)
    for _ in range(16):
        x, y = rng.randrange(16), rng.randrange(16)
        p[x, y] = px(rng.choice([(88, 90, 94), (40, 41, 45), (74, 75, 79)]))
    return im


def runway_marking():
    im = asphalt_base(61)
    p = im.load()
    rng = random.Random(3)
    # One piano-key stripe per block: two keys side by side across the block.
    for y in range(16):
        for x in list(range(1, 7)) + list(range(9, 15)):
            if rng.random() > 0.05:
                p[x, y] = px((236, 236, 228) if rng.random() > 0.25 else (222, 222, 214))
    return im


def terrazzo():
    base = (226, 222, 214)
    im = canvas(base)
    p = im.load()
    rng = random.Random(19)
    chips = [(132, 130, 124), (196, 120, 96), (88, 98, 110), (236, 236, 232), (172, 150, 110)]
    for _ in range(26):
        x, y = rng.randrange(16), rng.randrange(16)
        c = rng.choice(chips)
        p[x, y] = px(c)
        if rng.random() < 0.4:
            p[(x + 1) % 16, y] = px(shade(c, 0.9))
    return im


def neon(core, glow):
    im = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    p = im.load()
    for y in range(16):
        for x in range(6, 10):
            p[x, y] = px(core if x in (7, 8) else glow)
    return im


def pane_item():
    im = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    src = curtain_glass().load()
    p = im.load()
    for y in range(16):
        for x in range(16):
            p[x, y] = src[x, y]
    return im


# ------------------------------------------------------------------ models / states

def write_json(path, data):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(data, indent=2) + "\n")


def b(name):
    return f"{NS}:block/{name}"


def simple(name, model):
    write_json(MODELS / f"block/{name}.json", model)
    write_json(STATES / f"{name}.json", {"variants": {"": {"model": b(name)}}})


def axis_state(name):
    write_json(STATES / f"{name}.json", {"variants": {
        "axis=y": {"model": b(name)},
        "axis=z": {"model": b(name), "x": 90},
        "axis=x": {"model": b(name), "x": 90, "y": 90},
    }})


def facing_state(name):
    write_json(STATES / f"{name}.json", {"variants": {
        "facing=north": {"model": b(name)},
        "facing=east": {"model": b(name), "y": 90},
        "facing=south": {"model": b(name), "y": 180},
        "facing=west": {"model": b(name), "y": 270},
    }})


def item_model(name, parent=None):
    write_json(MODELS / f"item/{name}.json", {"parent": parent or b(name)})


def loot(name, slab_block=False, silk=False):
    entry = {"type": "minecraft:item", "name": f"{NS}:{name}"}
    pool = {"rolls": 1, "entries": [entry], "conditions": [{"condition": "minecraft:survives_explosion"}]}
    if slab_block:
        entry["functions"] = [{"function": "minecraft:set_count", "count": 2, "add": False,
                               "conditions": [{"condition": "minecraft:block_state_property", "block": f"{NS}:{name}",
                                               "properties": {"type": "double"}}]},
                              {"function": "minecraft:explosion_decay"}]
    if silk:  # like vanilla glass: only Silk Touch keeps it
        pool = {"rolls": 1, "entries": [entry], "conditions": [{"condition": "minecraft:match_tool", "predicate": {
            "predicates": {"minecraft:enchantments": [{"enchantments": "minecraft:silk_touch",
                                                       "levels": {"min": 1}}]}}}]}
    write_json(LOOT / f"{name}.json", {"type": "minecraft:block", "pools": [pool]})


def pane_models(name, tex, edge):
    for part in ("post", "side", "side_alt", "noside", "noside_alt"):
        write_json(MODELS / f"block/{name}_{part}.json", {
            "parent": f"minecraft:block/template_glass_pane_{part}", "render_type": "minecraft:translucent",
            "textures": {"pane": b(tex), "edge": b(edge)}})
    mp = [{"apply": {"model": b(f"{name}_post")}},
          {"when": {"north": "true"}, "apply": {"model": b(f"{name}_side")}},
          {"when": {"east": "true"}, "apply": {"model": b(f"{name}_side"), "y": 90}},
          {"when": {"south": "true"}, "apply": {"model": b(f"{name}_side_alt")}},
          {"when": {"west": "true"}, "apply": {"model": b(f"{name}_side_alt"), "y": 90}},
          {"when": {"north": "false"}, "apply": {"model": b(f"{name}_noside")}},
          {"when": {"east": "false"}, "apply": {"model": b(f"{name}_noside_alt")}},
          {"when": {"south": "false"}, "apply": {"model": b(f"{name}_noside_alt"), "y": 90}},
          {"when": {"west": "false"}, "apply": {"model": b(f"{name}_noside"), "y": 270}}]
    write_json(STATES / f"{name}.json", {"multipart": mp})
    write_json(MODELS / f"item/{name}.json", {"parent": "minecraft:item/generated",
                                              "textures": {"layer0": f"{NS}:item/{name}"}})


def main():
    tex = {
        "deep_glass": deep_glass(), "curtain_glass": curtain_glass(), "curtain_glass_pane_top": curtain_pane_edge(),
        "brushed_steel": brushed_steel(), "steel_beam": steel_beam_side(), "steel_beam_end": steel_beam_end(),
        "led_screen": screen_casing(), "led_screen_front": screen_face(), "runway_marking": runway_marking(),
        "terrazzo": terrazzo(),
    }
    for c, (core, glow) in NEON.items():
        tex[f"neon_tube_{c}"] = neon(core, glow)
    for name, im in tex.items():
        save_png(im, TEX / f"{name}.png")
    save_png(pane_item(), ITEM_TEX / "curtain_glass_pane.png")

    simple("curtain_glass", {"parent": "minecraft:block/cube_all", "render_type": "minecraft:translucent",
                             "textures": {"all": b("curtain_glass")}})
    item_model("curtain_glass")
    loot("curtain_glass", silk=True)
    simple("deep_glass", {"parent": "minecraft:block/cube_all", "render_type": "minecraft:cutout",
                          "textures": {"all": b("deep_glass")}})
    item_model("deep_glass")
    loot("deep_glass", silk=True)
    pane_models("curtain_glass_pane", "curtain_glass", "curtain_glass_pane_top")
    loot("curtain_glass_pane", silk=True)

    for name in ("brushed_steel", "terrazzo"):
        simple(name, {"parent": "minecraft:block/cube_all", "textures": {"all": b(name)}})
        item_model(name)
        loot(name)

    t = b("terrazzo")
    write_json(MODELS / "block/terrazzo_slab.json",
               {"parent": "minecraft:block/slab", "textures": {"bottom": t, "top": t, "side": t}})
    write_json(MODELS / "block/terrazzo_slab_top.json",
               {"parent": "minecraft:block/slab_top", "textures": {"bottom": t, "top": t, "side": t}})
    write_json(STATES / "terrazzo_slab.json", {"variants": {
        "type=bottom": {"model": b("terrazzo_slab")}, "type=top": {"model": b("terrazzo_slab_top")},
        "type=double": {"model": b("terrazzo")}}})
    item_model("terrazzo_slab")
    loot("terrazzo_slab", slab_block=True)

    write_json(MODELS / "block/steel_beam.json", {"parent": "minecraft:block/cube_column",
                                                  "textures": {"end": b("steel_beam_end"), "side": b("steel_beam")}})
    axis_state("steel_beam")
    item_model("steel_beam")
    loot("steel_beam")

    write_json(MODELS / "block/led_screen.json", {"parent": "minecraft:block/orientable", "textures": {
        "front": b("led_screen_front"), "side": b("led_screen"), "top": b("led_screen")}})
    facing_state("led_screen")
    item_model("led_screen")
    loot("led_screen")

    # Runway paint on top, plain asphalt round it (same as the road markings).
    a = b("asphalt")
    write_json(MODELS / "block/runway_marking.json", {"parent": "minecraft:block/cube", "textures": {
        "particle": a, "up": b("runway_marking"), "down": a, "north": a, "south": a, "east": a, "west": a}})
    write_json(STATES / "runway_marking.json", {"variants": {
        "axis=z": {"model": b("runway_marking")}, "axis=x": {"model": b("runway_marking"), "y": 90}}})
    item_model("runway_marking")
    loot("runway_marking")

    for c in NEON:
        name = f"neon_tube_{c}"
        tx = b(name)
        write_json(MODELS / f"block/{name}.json", {
            "parent": "minecraft:block/block", "render_type": "minecraft:cutout",
            "textures": {"particle": tx, "tube": tx},
            "elements": [{"from": [6, 0, 6], "to": [10, 16, 10], "shade": False, "faces": {
                "north": {"uv": [6, 0, 10, 16], "texture": "#tube"},
                "south": {"uv": [6, 0, 10, 16], "texture": "#tube"},
                "east": {"uv": [6, 0, 10, 16], "texture": "#tube"},
                "west": {"uv": [6, 0, 10, 16], "texture": "#tube"},
                "up": {"uv": [6, 6, 10, 10], "texture": "#tube"},
                "down": {"uv": [6, 6, 10, 10], "texture": "#tube"}}}]})
        axis_state(name)
        item_model(name)
        loot(name, silk=True)
    print("skyline blocks written")


if __name__ == "__main__":
    main()
