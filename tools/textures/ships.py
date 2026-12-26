"""Texture sheet and item models of the ships (DESIGN-DOCUMENT §36l).

The shapes are in client/sea/ship/ShipMesh.java, which also names the tiles. Run from the repo root (safe to run again):

    python tools/textures/ships.py
"""
import json
import math
import random
from pathlib import Path

from PIL import Image

from pz_art import save, shade

ASSETS = Path("src/main/resources/assets/projectzero")
OAK, TAR, PINE = (118, 82, 50), (70, 48, 34), (158, 122, 80)
sheet = Image.new("RGBA", (128, 128), (0, 0, 0, 0))


def tile(x0, y0, w, h, fn):
    for y in range(h):
        for x in range(w):
            c = fn(x, y)
            if c is not None:
                sheet.putpixel((x0 + x, y0 + y), c if len(c) == 4 else (*c, 255))


def plank(base, seed, seam):
    rng = random.Random(seed)
    grain = [[1 + rng.uniform(-0.05, 0.05) for _ in range(16)] for _ in range(16)]
    knots = {(rng.randrange(32), rng.randrange(1, 15)) for _ in range(4)}

    def fn(x, y):
        v = grain[y][(x // 3 + y * 5) % 16]
        if y % seam == seam - 1:
            v *= 0.68                      # shadow under the plank above
        elif y % seam == 0:
            v *= 1.14
        if (x, y) in knots:
            v *= 0.7
        if x % 16 == 7 and y % seam == seam // 2:
            return (52, 50, 50)            # iron rivet
        return shade(base, v)
    return fn


tile(0, 0, 32, 16, plank(TAR, 3, 8))
tile(32, 0, 32, 16, plank(OAK, 7, 8))
tile(64, 0, 32, 16, plank(PINE, 11, 4))


def carved(x, y):
    # an interlaced band down the middle of the post
    a = 3 * math.sin(y * math.pi / 8)
    on = min(abs(x - 7.5 - a), abs(x - 7.5 + a)) < 1.1
    edge = x in (0, 15)
    return shade((146, 98, 54), 1.28 if on else 0.62 if edge else 0.88 + 0.05 * ((x + y) % 2))


tile(96, 0, 16, 16, carved)
tile(112, 0, 16, 16, lambda x, y: shade((150, 116, 78), (0.72, 0.9, 1.06, 1.12, 1.04, 0.92)[x % 6] * (0.95 if (y + x // 6 * 5) % 9 == 0 else 1)))
tile(0, 16, 16, 16, lambda x, y: shade((176, 150, 104), 1.12 if (x + y) % 4 < 2 else 0.74))
tile(16, 16, 16, 16, lambda x, y: shade((78, 80, 86), 1.2 if (x + y) % 7 == 0 else 0.95 if (x * 3 + y) % 5 else 0.8))
tile(32, 16, 16, 16, lambda x, y: (56, 48, 44) if x in (0, 15) or y in (0, 15) else (255, 214, 120) if 4 < x < 11 and 4 < y < 12 else (246, 168, 66))


def shield(a, b, pattern):
    def fn(x, y):
        d = math.hypot(x - 7.5, y - 7.5)
        if d > 7.9:
            return None
        if d > 6.7:
            return shade((92, 66, 42), 1.0 + 0.15 * ((x + y) % 2))   # leather rim
        if d < 2.0:
            return shade((168, 172, 180), 1.25 if x + y < 14 else 0.8)  # boss
        c = a if pattern(x - 7.5, y - 7.5, d) else b
        return shade(c, 0.9 if x % 4 == 3 else 1.04)
    return fn


RED, CREAM, BLUE, OCHRE, SOOT = (156, 44, 36), (222, 208, 176), (44, 82, 118), (196, 146, 58), (48, 46, 50)
tile(48, 16, 16, 16, shield(RED, CREAM, lambda x, y, d: x * y > 0))
tile(64, 16, 16, 16, shield(BLUE, OCHRE, lambda x, y, d: d > 4.6))
tile(80, 16, 16, 16, shield(CREAM, SOOT, lambda x, y, d: abs(x) > abs(y)))
tile(112, 16, 16, 16, shield(OCHRE, RED, lambda x, y, d: math.sin(math.atan2(y, x) * 3 + d * 0.5) > 0))
tile(96, 16, 16, 16, lambda x, y: (255, 206, 84) if 4 <= x <= 11 and 5 <= y <= 10 and not 7 <= x <= 8 else (30, 24, 22))
rng = random.Random(5)
tile(0, 32, 16, 16, lambda x, y: shade((132, 112, 88), rng.uniform(0.7, 1.2)))              # sheepskin on the benches
tile(16, 32, 16, 16, lambda x, y: shade((60, 42, 31), 0.9 + 0.1 * (y % 4 == 0)))            # inside, tarred
tile(32, 32, 16, 16, lambda x, y: shade((228, 220, 196), 1.0 if (x + y) % 5 else 0.86))      # tooth, horn
tile(48, 32, 16, 16, lambda x, y: (84, 82, 84) if x in (2, 13) else shade((112, 76, 46), 1.1 if y % 5 == 0 else 0.9))  # sea chest


def cloth(x, y, c, seed):
    v = 1.0 + 0.05 * math.sin(x * 1.7 + seed) * math.sin(y * 0.9)
    if y % 16 == 15 or x % 16 == 15:
        v *= 0.88                          # seams between the cloths
    return shade(c, v)


def big_sail(x, y):
    # broad stripes, and a wave-serpent coiled on them: ours, not any people's old badge
    c = RED if (x // 8) % 2 == 0 else CREAM
    dx, dy = x - 31.5, y - 29.5
    d, a = math.hypot(dx, dy), math.atan2(dy, dx)
    coil = 6 + 2.35 * ((a / math.pi + 1) % 2)
    if d < 21 and any(abs(d - coil - k * 4.7) < 1.35 for k in range(3)):
        c = SOOT
    if 18.5 < d < 20.5 and -0.4 < a < 0.1:
        c = SOOT
    return cloth(x, y, c, 1)


def small_sail(x, y):
    c = OCHRE if (y // 12) % 2 == 0 else (204, 190, 158)
    return cloth(x, y, c, 2)


tile(0, 64, 64, 64, big_sail)
tile(64, 64, 64, 64, small_sail)
save(sheet, ASSETS / "textures/entity/ship.png")

base = json.loads((ASSETS / "models/item/bicycle.json").read_text())
base["textures"]["particle"] = "minecraft:block/spruce_planks"
base["display"]["gui"]["rotation"] = [16, 118, 0]
for name in ("faering", "longship"):
    (ASSETS / f"models/item/{name}.json").write_text(json.dumps(base, indent=2) + "\n")
