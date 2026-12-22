"""The town bicycle's texture sheet and item model (DESIGN-DOCUMENT §34h).

One 16x16 tile per material, four to a row, in the order of the constants in client/city/BicycleMesh.java, which holds
the shape. Run from the repo root (safe to run again):

    python tools/textures/bicycle.py
"""
import json
import random
from pathlib import Path

from PIL import Image

from pz_art import save, shade

ASSETS = Path("src/main/resources/assets/projectzero")
PAINT = (58, 128, 118)     # sea green enamel
CREAM = (232, 222, 196)
CHROME = (186, 193, 198)
RUBBER = (38, 38, 42)
LEATHER = (124, 76, 46)
WIRE = (150, 156, 158)


def tile(fn):
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    px = img.load()
    for y in range(16):
        for x in range(16):
            c = fn(x, y)
            if c is not None:
                px[x, y] = c if len(c) == 4 else (*c, 255)
    return img


def enamel(base, seed):
    """Painted steel: lit along the first texel of a tube, darker on the second, with a few chips."""
    rng = random.Random(seed)
    chips = {(rng.randrange(16), rng.randrange(16)) for _ in range(5)}

    def fn(x, y):
        if (x, y) in chips:
            return shade(base, 0.72)
        return shade(base, (1.16, 0.98, 0.9, 0.95)[x % 4] + 0.03 * ((y // 3) % 2))
    return tile(fn)


def chrome(x, y):
    return shade(CHROME, (1.24, 0.92, 0.74, 1.06)[(x + y // 5) % 4])


def tyre(x, y):
    # Tread blocks across the tyre; the side wall has one pale line.
    return shade(RUBBER, 1.45 if (y % 4 == 0) else 0.9 + 0.2 * (x % 2))


def saddle(x, y):
    edge = x in (0, 6) or y in (0,)
    stitch = (x in (1, 5) or y == 1) and (x + y) % 2 == 0
    return shade(LEATHER, 1.5 if stitch else 0.72 if edge else 1.0 + 0.06 * ((x * 3 + y * 5) % 3))


def basket(x, y):
    # Wire mesh you can see through: uprights every third texel, three hoops.
    if x % 3 == 0:
        return shade(WIRE, 1.12 if y % 4 else 0.95)
    if y in (0, 4, 8, 11):
        return shade(WIRE, 0.86)
    return None


def grip(x, y):
    return shade((92, 58, 40), 0.8 if y % 2 else 1.12)


def guard(x, y):
    # Cream mudguard with a green pinstripe down the middle.
    return shade(PAINT, 1.05) if x == 1 else shade(CREAM, 0.96 + 0.05 * (y % 2))


def cover(x, y):
    if y in (0, 4):
        return shade(CREAM, 1.0 if y == 0 else 0.86)
    return shade(PAINT, 1.12 if y == 1 else 0.96 if y < 4 else 0.8)


def chain(x, y):
    return shade((70, 72, 78), 1.25 if (x + y) % 3 == 0 else 0.85)


def reflector(x, y):
    return shade((196, 38, 34), 1.28 if (x + y) % 2 == 0 else 0.92)


def lamp(x, y):
    return (255, 246, 210) if (x, y) in ((0, 0), (1, 0), (0, 1)) else shade((240, 226, 170), 1.0 - 0.06 * (x + y) / 2)


def pedal(x, y):
    return (222, 128, 40) if y == 0 and x in (0, 2) else shade((52, 52, 56), 1.3 if x % 2 else 0.9)


def bell(x, y):
    return shade((214, 176, 84), (1.25, 1.0, 0.8, 0.9)[(x + y) % 4])


def main():
    tiles = [enamel(PAINT, 3), tile(chrome), tile(tyre), tile(saddle), tile(basket), tile(grip), tile(guard), tile(cover),
             tile(chain), tile(reflector), tile(lamp), tile(pedal),
             tile(lambda x, y: shade(WIRE, 1.18 if x == 0 else 0.92)),
             tile(lambda x, y: shade(CHROME, 1.1)),
             tile(lambda x, y: shade(CHROME, (0.98, 0.78)[x % 2])), tile(bell)]
    sheet = Image.new("RGBA", (64, 64), (0, 0, 0, 0))
    for i, img in enumerate(tiles):
        sheet.paste(img, (i % 4 * 16, i // 4 * 16))
    save(sheet, ASSETS / "textures/entity/bicycle.png")

    def view(rot, move=(0, 0, 0), scale=1.0):
        return {"rotation": list(rot), "translation": list(move), "scale": [scale] * 3}
    (ASSETS / "models/item/bicycle.json").write_text(json.dumps({
        "parent": "minecraft:builtin/entity",
        "gui_light": "front",
        "textures": {"particle": "minecraft:block/iron_block"},
        "display": {
            "gui": view((18, 62, 0), (0, 0, 0), 0.98),
            "ground": view((0, 0, 0), (0, 3, 0), 0.6),
            "fixed": view((0, 90, 0), (0, 0, 0), 1.0),
            "thirdperson_righthand": view((70, 0, 0), (0, 3, 2), 0.55),
            "firstperson_righthand": view((8, 60, 0), (1, 2, 0), 0.5),
            "firstperson_lefthand": view((8, 60, 0), (1, 2, 0), 0.5),
        },
    }, indent=2) + "\n")


if __name__ == "__main__":
    main()
