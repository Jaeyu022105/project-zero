"""Pull's dark orb mask (textures/entity/magic/orb_dark.png): a soft black disc for a translucent
render type, so the orb darkens what is behind it (additive textures cannot darken)."""
import math
import os

from PIL import Image

OUT = os.path.join(os.path.dirname(__file__), "..", "..", "src", "main", "resources", "assets", "projectzero",
                   "textures", "entity", "magic", "orb_dark.png")


def main():
    n = 64
    im = Image.new("RGBA", (n, n), (0, 0, 0, 0))
    px = im.load()
    for y in range(n):
        for x in range(n):
            d = math.hypot(x + 0.5 - n / 2, y + 0.5 - n / 2) / (n / 2)
            a = 0 if d >= 1 else (255 if d < 0.55 else int(255 * ((1 - d) / 0.45) ** 1.6))
            px[x, y] = (0, 0, 0, a)
    im.save(OUT)


if __name__ == "__main__":
    main()
