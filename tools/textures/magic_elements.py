"""Per-element casting circle bands (owner, 2026-12-06: "different magic circles for each element").

Each element gets its own outer and inner ring band, drawn as white masks the renderer tints:
Arcane keeps the rune rails; Sun has flame tongues licking outward; Frost a chain of ice crystals;
Storm a broken lightning zigzag; Hex a thorned chain with eyes; Soul drifting wisps on a wave;
Blight a vine with leaves and spores; Geomancy a ring of laid stone blocks. Our own shapes.

u runs around the circle, v across the ring (v = 0 is the inner edge, the last row the outer edge).
Run: python tools/textures/magic_elements.py
"""
import math
import os
import random

from PIL import Image, ImageDraw

import magic

FX = magic.FX
W = (255, 255, 255)


def blank(w, h):
    return Image.new("RGBA", (w, h), (0, 0, 0, 0))


def rails(d, w, h, rows, a=255):
    for r in rows:
        d.line([(0, r), (w, r)], fill=W + (a,))


def sun(w, h, inner):
    img = blank(w, h)
    d = ImageDraw.Draw(img)
    rnd = random.Random(5)
    base = h - 3 if not inner else h // 2
    rails(d, w, h, [2, base] if not inner else [base])
    step = 8 if inner else 12
    for x in range(0, w, step):
        tall = rnd.randint(int(h * 0.35), int(h * 0.7)) if not inner else rnd.randint(3, h // 2 - 1)
        top = base - tall
        lean = rnd.randint(-2, 2)
        d.polygon([(x, base), (x + step * 0.5 + lean, top), (x + step, base)], fill=W + (200,))
        d.polygon([(x + step * 0.3, base), (x + step * 0.5 + lean, top + tall * 0.45), (x + step * 0.7, base)], fill=W + (255,))
        if not inner and x % (step * 3) == 0:
            d.ellipse([x + step * 0.4, 4, x + step * 0.6 + 1, 6], fill=W + (230,))
    return img


def frost(w, h, inner):
    img = blank(w, h)
    d = ImageDraw.Draw(img)
    mid = h // 2
    rails(d, w, h, [mid], 140)
    step = 16 if not inner else 10
    for x in range(0, w, step):
        cx = x + step / 2
        r = h * (0.42 if not inner else 0.4)
        pts = [(cx, mid - r), (cx + r * 0.55, mid), (cx, mid + r), (cx - r * 0.55, mid)]
        d.polygon(pts, outline=W + (255,))
        d.line([(cx, mid - r), (cx, mid + r)], fill=W + (190,))
        if not inner:
            for s in (-1, 1):
                d.line([(cx + s * r * 0.55, mid), (cx + s * r * 0.95, mid - r * 0.4)], fill=W + (200,))
                d.line([(cx + s * r * 0.55, mid), (cx + s * r * 0.95, mid + r * 0.4)], fill=W + (200,))
    return img


def storm(w, h, inner):
    img = blank(w, h)
    d = ImageDraw.Draw(img)
    rnd = random.Random(9)
    rails(d, w, h, [1, h - 2], 120)
    x, y = 0, h // 2
    pts = [(x, y)]
    while x < w:
        x += rnd.randint(3, 7)
        y = rnd.randint(3, h - 4)
        pts.append((min(x, w), y))
    # Break the bolt in a few places so it reads as crackling.
    for i in range(len(pts) - 1):
        if rnd.random() < 0.85:
            d.line([pts[i], pts[i + 1]], fill=W + (255,), width=2 if not inner else 1)
    if not inner:
        for x in range(0, w, 24):
            d.line([(x, 1), (x + 3, 5), (x + 1, 5), (x + 4, 9)], fill=W + (230,))
    return img


def hexb(w, h, inner):
    img = blank(w, h)
    d = ImageDraw.Draw(img)
    mid = h // 2
    rails(d, w, h, [mid - 2, mid + 2] if not inner else [mid])
    step = 10 if not inner else 8
    for i, x in enumerate(range(0, w, step)):
        # Thorns alternate in and out of the chain.
        s = -1 if i % 2 else 1
        d.polygon([(x, mid + s * 2), (x + step * 0.5, mid + s * (h * 0.45)), (x + step * 0.35, mid + s * 2)], fill=W + (230,))
        if not inner and i % 4 == 0:
            ex = x + step
            d.ellipse([ex - 4, mid - 3, ex + 4, mid + 3], outline=W + (255,))
            d.point((ex, mid), fill=W + (255,))
    return img


def soul(w, h, inner):
    img = blank(w, h)
    d = ImageDraw.Draw(img)
    mid = h / 2
    amp = h * (0.3 if not inner else 0.25)
    pts = [(x, mid + amp * math.sin(x / w * math.pi * 2 * (8 if not inner else 6))) for x in range(w + 1)]
    d.line(pts, fill=W + (230,), width=2 if not inner else 1)
    pts2 = [(x, mid - amp * 0.7 * math.sin(x / w * math.pi * 2 * 5 + 1)) for x in range(w + 1)]
    d.line(pts2, fill=W + (120,))
    step = 32 if not inner else 21
    for x in range(8, w, step):
        y = mid + amp * math.sin(x / w * math.pi * 2 * (8 if not inner else 6))
        r = 3 if not inner else 2
        d.ellipse([x - r, y - r, x + r, y + r], fill=W + (255,))
        d.line([(x - r, y), (x - r - 6, y + 2)], fill=W + (150,))
    return img


def blight(w, h, inner):
    img = blank(w, h)
    d = ImageDraw.Draw(img)
    rnd = random.Random(13)
    mid = h / 2
    amp = h * 0.15
    pts = [(x, mid + amp * math.sin(x / w * math.pi * 2 * 10)) for x in range(w + 1)]
    d.line(pts, fill=W + (255,), width=2 if not inner else 1)
    step = 12 if not inner else 9
    for i, x in enumerate(range(4, w, step)):
        y = mid + amp * math.sin(x / w * math.pi * 2 * 10)
        s = -1 if i % 2 else 1
        leaf = h * (0.35 if not inner else 0.3)
        d.polygon([(x, y), (x + 3, y + s * leaf * 0.6), (x + 1, y + s * leaf), (x - 2, y + s * leaf * 0.5)], fill=W + (210,))
    for _ in range(w // 10):
        x, y = rnd.randrange(w), rnd.randrange(h)
        d.point((x, y), fill=W + (200,))
    return img


def geomancy(w, h, inner):
    img = blank(w, h)
    d = ImageDraw.Draw(img)
    rnd = random.Random(17)
    rows = 2 if not inner else 1
    rh = (h - 2) // rows
    for r in range(rows):
        y0 = 1 + r * rh
        x = -(r * 7) % 14
        while x < w:
            bw = rnd.randint(10, 18) if not inner else rnd.randint(7, 12)
            d.rectangle([x + 1, y0 + 1, x + bw - 1, y0 + rh - 1], outline=W + (255,))
            if rnd.random() < 0.5:
                cx = x + rnd.randint(3, max(3, bw - 3))
                d.line([(cx, y0 + 2), (cx + 2, y0 + rh // 2)], fill=W + (150,))
            x += bw
    return img


STYLES = {"sun": sun, "frost": frost, "storm": storm, "hex": hexb, "soul": soul, "blight": blight, "geomancy": geomancy}


def main():
    for name, f in STYLES.items():
        f(256, 32, False).save(os.path.join(FX, f"circle_outer_{name}.png"))
        f(128, 16, True).save(os.path.join(FX, f"circle_inner_{name}.png"))
    # Arcane keeps the original rune rails.
    magic.rune_band(256, 32, 2, 11).save(os.path.join(FX, "circle_outer_arcane.png"))
    magic.rune_band(128, 16, 1, 23, border_rows=(1,), dots=True).save(os.path.join(FX, "circle_inner_arcane.png"))
    print("element circle bands written")


if __name__ == "__main__":
    main()
    # Additive (eyes) textures must be premultiplied or their transparent square shows.
    import premultiply
    premultiply.run(premultiply.glob.glob(premultiply.os.path.join(premultiply.ROOT, "entity", "magic", "*.png")))
