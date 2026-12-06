"""Cloud puff for conjured weather zones (MAGIC-COMBAT-PLAN §7b): a soft, lumpy white blob with alpha.

The client draws many of these, tinted per element, as a cloud layer over the zone with soft edges.
Blocky in spirit: the alpha is stepped into a few levels on a 2x2 pixel grid, so it reads as Minecraft.
Run: python tools/textures/weather_clouds.py
"""
import math
import os
import random

from PIL import Image

OUT = os.path.join(os.path.dirname(__file__), "..", "..", "src", "main", "resources", "assets", "projectzero",
                   "textures", "environment")


def puff(seed, size=64):
    rnd = random.Random(seed)
    blobs = [(size / 2, size / 2, size * 0.30)]
    for _ in range(6):
        a = rnd.random() * math.tau
        d = rnd.uniform(0.08, 0.2) * size
        blobs.append((size / 2 + math.cos(a) * d, size / 2 + math.sin(a) * d, rnd.uniform(0.14, 0.22) * size))
    im = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    px = im.load()
    for y in range(0, size, 2):
        for x in range(0, size, 2):
            v = 0.0
            for bx, by, br in blobs:
                d = math.hypot(x + 1 - bx, y + 1 - by) / br
                v = max(v, 1.0 - d)
            if v <= 0:
                continue
            v = min(1.0, v * 1.6)
            level = round(v * 5) / 5  # stepped alpha: blocky, not airbrushed
            shade = int(255 - (1 - v) * 40)  # a little darker at the rim, like a cloud's underside
            for dy in (0, 1):
                for dx in (0, 1):
                    px[x + dx, y + dy] = (shade, shade, shade, int(level * 235))
    return im


if __name__ == "__main__":
    os.makedirs(OUT, exist_ok=True)
    puff(7).save(os.path.join(OUT, "zone_cloud.png"))
    print("wrote", os.path.normpath(os.path.join(OUT, "zone_cloud.png")))
