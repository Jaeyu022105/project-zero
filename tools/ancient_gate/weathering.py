"""Paint the ancient gate's weathering overlays and worn rune variants (original pixel art).

Run from the repo root: python tools/ancient_gate/weathering.py
Writes into textures/block/:
  ancient_runes_worn.png         rune channels that have mostly crumbled away (tinted, glows when lit)
  ancient_weather_<kind>.png     side faces: cracks, chipped edges, grime streaks, growth
  ancient_weather_<kind>_top.png top faces: heavier growth (moss, sand dust, rime)
kinds: moss (stone, mossy, mud), dry (sandstone, red sandstone), frost (deepslate).
The overlays are untinted and never glow, so a lit gate keeps its runes but loses the clean look.
"""
import random
from pathlib import Path

from PIL import Image

OUT = Path("src/main/resources/assets/projectzero/textures/block")

# Our own growth colors, kept away from vanilla moss green: a teal-olive moss with pale lichen,
# rust-orange dust for the dry ruins, and blue-white rime for the cold ones.
GROWTH = {
    "moss": [(58, 86, 52), (74, 104, 60), (92, 122, 70), (150, 162, 118)],
    "dry": [(150, 112, 70), (176, 136, 88), (198, 160, 108), (120, 86, 56)],
    "frost": [(176, 196, 214), (204, 220, 232), (230, 240, 248), (150, 172, 196)],
}
CRACK = (24, 22, 26)
GRIME = (36, 34, 38)


def blank():
    return Image.new("RGBA", (16, 16), (0, 0, 0, 0))


def put(im, x, y, rgb, a):
    if 0 <= x < 16 and 0 <= y < 16:
        old = im.getpixel((x, y))
        if old[3] >= a:
            return
        im.putpixel((x, y), (*rgb, a))


def crack(im, rng, x, y, steps, a=200):
    """A wandering hairline crack, mostly downward and sideways, sometimes forking."""
    dx = rng.choice((-1, 1))
    for _ in range(steps):
        put(im, x, y, CRACK, a)
        r = rng.random()
        if r < 0.45:
            y += 1
        elif r < 0.85:
            x += dx
        else:
            x += dx
            y += 1
        if rng.random() < 0.08:
            crack(im, rng, x, y, steps // 2, a - 30)
        if not (0 <= x < 16 and 0 <= y < 16):
            return


def blob(im, rng, cx, cy, r, palette, a=255):
    for y in range(cy - r - 1, cy + r + 2):
        for x in range(cx - r - 1, cx + r + 2):
            d = ((x - cx) ** 2 + (y - cy) ** 2) ** 0.5 + rng.random() * 1.2
            if d <= r:
                c = palette[min(len(palette) - 1, int((r - d) / max(r, 1) * (len(palette) - 1) + rng.random() * 0.8))]
                put(im, x % 16, y % 16, c, a)


def side(kind, seed):
    rng = random.Random(seed)
    im = blank()
    grow = GROWTH[kind]
    # Grime streaks running down from the top edge, where rain ran off for centuries.
    for x in range(16):
        if rng.random() < 0.4:
            length = rng.randint(2, 7)
            for y in range(length):
                put(im, x, y, GRIME, int(90 * (1 - y / length)) + 20)
    # Chipped edges: a few dark notches along the borders.
    for _ in range(5):
        edge = rng.randrange(4)
        p = rng.randrange(16)
        x, y = [(p, 0), (p, 15), (0, p), (15, p)][edge]
        put(im, x, y, CRACK, 170)
        put(im, x + (1 if edge == 2 else -1 if edge == 3 else 0), y + (1 if edge == 0 else -1 if edge == 1 else 0), GRIME, 110)
    # Cracks.
    for _ in range(2):
        crack(im, rng, rng.randrange(2, 14), rng.randrange(0, 6), rng.randint(6, 11))
    # Growth clinging to the lower half (moss and dust gather low, rime high on the windward side).
    for _ in range(4 if kind != "frost" else 3):
        cy = rng.randrange(8, 17) if kind != "frost" else rng.randrange(-1, 5)
        blob(im, rng, rng.randrange(16), cy, rng.randint(1, 3), grow[:3])
    # Lichen flecks.
    for _ in range(4):
        put(im, rng.randrange(16), rng.randrange(16), grow[3], 255)
    return im


def top(kind, seed):
    rng = random.Random(seed)
    im = blank()
    grow = GROWTH[kind]
    for _ in range(4):
        blob(im, rng, rng.randrange(16), rng.randrange(16), rng.randint(2, 3), grow[:3])
    for _ in range(6):
        put(im, rng.randrange(16), rng.randrange(16), grow[3], 255)
    crack(im, rng, rng.randrange(16), 0, 12, 170)
    return im


def runes_worn():
    """The rune channels of ancient_runes.png with most of the line eroded to stubs."""
    src = Image.open(OUT / "ancient_runes.png").convert("RGBA")
    im = blank()
    rng = random.Random(7)
    keep = [(x, y) for y in range(16) for x in range(16) if src.getpixel((x, y))[3] > 0]
    # Keep short runs: walk the pixels and drop most of them in clumps.
    alive = False
    for i, (x, y) in enumerate(keep):
        if i % 3 == 0:
            alive = rng.random() < 0.42
        if alive:
            r, g, b, a = src.getpixel((x, y))
            im.putpixel((x, y), (r, g, b, a) if rng.random() < 0.7 else (150, 150, 150, 255))
    return im


def main():
    for i, kind in enumerate(GROWTH):
        side(kind, 100 + i).save(OUT / f"ancient_weather_{kind}.png")
        top(kind, 200 + i).save(OUT / f"ancient_weather_{kind}_top.png")
    runes_worn().save(OUT / "ancient_runes_worn.png")
    print("wrote weathering overlays")


if __name__ == "__main__":
    main()
