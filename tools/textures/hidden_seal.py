"""The hidden ruin seal (DESIGN-DOCUMENT §9): a carved stone disc two blocks across, hung on a door, dark until three shards wake it.

Writes the four textures and the two block models. The front of the model faces north.
Run:  python tools/textures/hidden_seal.py
"""
import json
import math
from pathlib import Path

from PIL import Image

from pz_art import ramp, save, value_noise

ASSETS = Path("src/main/resources/assets/projectzero")
TEX = ASSETS / "textures/block"
STONE = ramp((74, 70, 88), 6, 10)
RUNE = [(43, 24, 72, 255), (92, 44, 146, 255), (158, 84, 222, 255), (222, 168, 255, 255), (250, 238, 255, 255)]


def slab():
    """The door slab: rough dressed stone, two long chisel cuts and a chipped corner."""
    im = Image.new("RGBA", (16, 16))
    a, b = value_noise(16, 16, 4, 4), value_noise(16, 16, 9, 2)
    for y in range(16):
        for x in range(16):
            im.putpixel((x, y), STONE[1 + int(a[y][x] * 1.9 + b[y][x] * 0.9)])
    for x in range(16):
        y = 5 + (x > 6) + (x > 12)
        im.putpixel((x, y), STONE[0])
        im.putpixel((x, y + 1), STONE[4])
    for x in range(3, 16):
        im.putpixel((x, 12 - (x > 9)), STONE[0])
    for x, y in ((0, 15), (1, 15), (0, 14), (2, 15), (15, 0), (14, 0)):
        im.putpixel((x, y), STONE[0])
    return im


def disc(awake):
    """Face of the disc, 32 px across two blocks: a chipped rim, a rune band, a groove and an eight-spoked star."""
    im = Image.new("RGBA", (32, 32))
    n, m = value_noise(32, 32, 21, 5), value_noise(32, 32, 8, 2)
    cracks = {(6 + k, 9 + k // 2 + (k % 3 == 0)) for k in range(9)} | {(21 + k // 2, 19 + k) for k in range(9)}
    for y in range(32):
        for x in range(32):
            dx, dy = x - 15.5, y - 15.5
            r, a = math.hypot(dx, dy), math.atan2(dy, dx) + math.pi
            c = STONE[max(1, min(5, int(2.3 + (-dx - dy) / 26 + n[y][x] * 1.1 + m[y][x] * 0.6)))]
            if 13.4 < r <= 14.6 or 8.7 < r <= 9.9:                    # the two grooves
                c = RUNE[2] if awake else STONE[0]
            elif 10.4 < r < 13.0:                                     # twelve glyphs, each its own strokes
                cell = a / (math.pi / 6)
                g, u, v = int(cell) % 12, int((cell % 1) * 6), int((r - 10.4) / 0.9)
                if 1 <= u <= 4 and (0b101101110010111011010110 >> ((g * 5 + u * 2 + v * 3) % 24)) & 1:
                    c = RUNE[3] if awake else RUNE[0]
            elif 4.2 < r <= 8.7 and abs(math.sin(a * 4)) < 0.10 * (10.5 - r):
                c = RUNE[3 if r < 6.5 else 2] if awake else STONE[0]
            elif r <= 4.2:
                c = (RUNE[4] if r < 2 else RUNE[3 if r < 3.4 else 1]) if awake else (RUNE[1] if r < 2 else STONE[0])
            if (x, y) in cracks and r > 4.2:
                c = STONE[0]
            im.putpixel((x, y), c)
    return im


def shard(awake):
    im = Image.new("RGBA", (16, 16))
    for y in range(16):
        for x in range(16):
            k = (x + y // 2) % 8 if awake else (x * 2 - y) % 7
            c = RUNE[2 + (k < 3) + (k == 1)] if awake else RUNE[(k < 3) + (k == 1)]
            im.putpixel((x, y), c)
    return im


def model(awake):
    s = "_awakened" if awake else ""

    def box(a, b, front, side, uv=None, light=False):
        x0, y0, z0 = a
        x1, y1, z1 = b
        uv = uv or [16 - x1, 16 - y1, 16 - x0, 16 - y0]
        faces = {"north": {"uv": uv, "texture": front}}
        for f, u in (("up", [0, 0, 16, 16]), ("down", [0, 0, 16, 16]), ("east", [0, 0, 16, 16]), ("west", [0, 0, 16, 16])):
            faces[f] = {"uv": u, "texture": side}
        e = {"from": a, "to": b, "faces": faces}
        if light and awake:
            e["forge_data"] = {"block_light": 15, "sky_light": 15}
        return e

    slab_box = box([0, 0, 0], [16, 16, 16], "#slab", "#slab")
    for f in ("north", "up", "down", "east", "west"):
        slab_box["faces"][f]["cullface"] = f
    slab_box["faces"]["south"] = {"uv": [0, 0, 16, 16], "texture": "#slab", "cullface": "south"}

    def ring(x0, y0, x1, y1, z):
        """One box of the disc: it hangs over the neighbouring blocks, so the face is mapped from the whole disc."""
        e = box([x0, y0, z], [x1, y1, 0], "#disc", "#slab", [(24 - x1) / 2, (24 - y1) / 2, (24 - x0) / 2, (24 - y0) / 2])
        for f in ("up", "down", "east", "west"):
            e["faces"][f]["uv"] = [0, 0, 16, 2] if f in ("up", "down") else [0, 0, 2, 16]
        return e

    # an octagon two blocks across, in three boxes, standing proud of the door it is set in
    els = [slab_box, ring(-2.5, -7.5, 18.5, 23.5, -2.0), ring(-5.5, -5.5, 21.5, 21.5, -1.98), ring(-7.5, -2.5, 23.5, 18.5, -1.96),
           box([5.5, 4, -3.4], [10.5, 12, -1.9], "#shard", "#shard", [5, 4, 10, 12], True)]
    return {"parent": "minecraft:block/block", "ambientocclusion": False,
            "textures": {"particle": "projectzero:block/hidden_seal_slab", "slab": "projectzero:block/hidden_seal_slab",
                         "disc": "projectzero:block/hidden_seal" + s, "shard": "projectzero:block/hidden_seal_shard" + s},
            "elements": els}


def main():
    save(slab(), TEX / "hidden_seal_slab.png")
    states = {}
    for awake in (False, True):
        s = "_awakened" if awake else ""
        save(disc(awake), TEX / f"hidden_seal{s}.png")
        save(shard(awake), TEX / f"hidden_seal_shard{s}.png")
        (ASSETS / f"models/block/hidden_seal{s}.json").write_text(json.dumps(model(awake), indent=1) + "\n")
        for f, y in (("north", 0), ("east", 90), ("south", 180), ("west", 270)):
            v = {"model": f"projectzero:block/hidden_seal{s}"}
            if y:
                v["y"] = y
            states[f"awakened={str(awake).lower()},facing={f}"] = v
    (ASSETS / "blockstates/hidden_seal.json").write_text(json.dumps({"variants": states}, indent=2) + "\n")


if __name__ == "__main__":
    main()
