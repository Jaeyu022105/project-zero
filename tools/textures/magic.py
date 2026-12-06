"""Magic textures (MAGIC-COMBAT-PLAN §9b, §9d, §9e, §3a): casting circles, ward panels, beams,
and the catalyst item icons. Our own rune alphabet and shapes.

Circle, ward and beam textures are white-on-transparent masks: the renderer tints them with the
element palette and draws them additively, so one mask serves every element. The geometry layer
is drawn per element (each element has its own shape, §9b).

Run: python tools/textures/magic.py
"""
import math
import os
import random

from PIL import Image, ImageDraw

ROOT = os.path.join(os.path.dirname(__file__), "..", "..", "src", "main", "resources", "assets", "projectzero", "textures")
FX = os.path.join(ROOT, "entity", "magic")
ITEM = os.path.join(ROOT, "item")
os.makedirs(FX, exist_ok=True)

# Our own rune alphabet: 12 glyphs on a 5x7 grid, built from strokes (never copied from any script).
GLYPHS = [
    ["..#..", ".#.#.", "#...#", "#####", "#...#", ".#.#.", "..#.."],
    ["#####", "..#..", ".###.", "..#..", ".#.#.", "#...#", "#...#"],
    ["#...#", ".#.#.", "..#..", "..#..", "..#..", ".#.#.", "#...#"],
    ["..#..", "..#..", "#####", "..#..", "#.#.#", ".#.#.", "..#.."],
    ["#.#.#", ".###.", "..#..", "#####", "..#..", ".#.#.", "#...#"],
    [".###.", "#...#", "...#.", "..#..", ".#...", "#....", "#####"],
    ["#.#.#", "#.#.#", ".###.", "..#..", ".###.", "#.#.#", "#.#.#"],
    ["..#..", ".###.", "#.#.#", "..#..", "..#..", "..#..", ".###."],
    ["#...#", "##.##", "#.#.#", "#...#", "#.#.#", "##.##", "#...#"],
    [".#.#.", "#####", ".#.#.", ".#.#.", ".#.#.", "#####", ".#.#."],
    ["#....", "##...", "#.#..", "#..#.", "#...#", "#....", "#####"],
    ["..#..", ".#.#.", "#.#.#", ".#.#.", "#.#.#", ".#.#.", "..#.."],
]


def glyph(img, x0, y0, g, value, scale=1):
    for y, row in enumerate(g):
        for x, ch in enumerate(row):
            if ch == "#":
                for dy in range(scale):
                    for dx in range(scale):
                        img.putpixel((x0 + x * scale + dx, y0 + y * scale + dy), value)


def rune_band(w, h, glyph_scale, seed, border_rows=(1, 2), dots=False):
    """A horizontal band (u = angle around the circle, v = across the ring): two rails with runes between."""
    rnd = random.Random(seed)
    img = Image.new("RGBA", (w, h), (0, 0, 0, 0))
    px = img.load()
    for x in range(w):
        for r in border_rows:
            px[x, r] = (255, 255, 255, 255)
            px[x, h - 1 - r] = (255, 255, 255, 255)
        px[x, 0] = (255, 255, 255, 110)
        px[x, h - 1] = (255, 255, 255, 110)
    gw, gh = 5 * glyph_scale, 7 * glyph_scale
    step = gw + 3 * glyph_scale
    y0 = (h - gh) // 2
    x = 2
    while x + gw < w - 1:
        g = GLYPHS[rnd.randrange(len(GLYPHS))]
        glyph(img, x, y0, g, (255, 255, 255, 235), glyph_scale)
        x += step
        if dots and x + 2 < w:
            cy = h // 2
            px[x - 2 * glyph_scale, cy] = (255, 255, 255, 200)
    return img


def halo(w, h):
    img = Image.new("RGBA", (w, h), (0, 0, 0, 0))
    for x in range(w):
        for y in range(h):
            d = abs(y - (h - 1) / 2) / (h / 2)
            a = int(255 * max(0.0, 1 - d) ** 1.5)
            img.putpixel((x, y), (255, 255, 255, a))
    return img


def charge_ring(w, h):
    """Dashed ring: segments with bright heads, so a new tier reads as 'snapping in'."""
    img = Image.new("RGBA", (w, h), (0, 0, 0, 0))
    seg = w // 16
    for x in range(w):
        k = x % seg
        if k < seg - 3:
            head = 1.0 if k >= seg - 6 else 0.7
            for y in range(1, h - 1):
                d = abs(y - (h - 1) / 2) / (h / 2)
                img.putpixel((x, y), (255, 255, 255, int(255 * head * (1 - d * 0.6))))
    return img


def _polygon(draw, cx, cy, r, n, rot, width, alpha):
    pts = [(cx + r * math.cos(rot + i * 2 * math.pi / n), cy + r * math.sin(rot + i * 2 * math.pi / n)) for i in range(n)]
    draw.line(pts + [pts[0]], fill=(255, 255, 255, alpha), width=width)
    return pts


def geometry(element, size=64):
    """The element shape inside the circle (§9b)."""
    img = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    c = size / 2 - 0.5
    if element == "arcane":
        # Nested squares, one turned 45 degrees, joined at the corners; core sigil a small diamond.
        p1 = _polygon(d, c, c, size * 0.44, 4, math.pi / 4, 2, 255)
        p2 = _polygon(d, c, c, size * 0.44, 4, 0, 2, 200)
        _polygon(d, c, c, size * 0.26, 4, math.pi / 4, 1, 230)
        for a, b in zip(p1, p2):
            d.line([a, (c, c)], fill=(255, 255, 255, 70), width=1)
        _polygon(d, c, c, size * 0.1, 4, 0, 2, 255)
    elif element == "sun":
        for i in range(12):
            a = i * math.pi / 6
            r0, r1 = size * (0.16 if i % 2 else 0.2), size * (0.46 if i % 2 == 0 else 0.34)
            d.line([(c + r0 * math.cos(a), c + r0 * math.sin(a)), (c + r1 * math.cos(a), c + r1 * math.sin(a))],
                   fill=(255, 255, 255, 240), width=2)
        d.ellipse([c - size * 0.14, c - size * 0.14, c + size * 0.14, c + size * 0.14], outline=(255, 255, 255, 255), width=2)
    elif element == "frost":
        for i in range(6):
            a = i * math.pi / 3
            ex, ey = c + size * 0.45 * math.cos(a), c + size * 0.45 * math.sin(a)
            d.line([(c, c), (ex, ey)], fill=(255, 255, 255, 240), width=2)
            for t in (0.5, 0.75):
                bx, by = c + size * 0.45 * t * math.cos(a), c + size * 0.45 * t * math.sin(a)
                for s in (-1, 1):
                    b = a + s * math.pi / 4
                    d.line([(bx, by), (bx + size * 0.09 * math.cos(b), by + size * 0.09 * math.sin(b))],
                           fill=(255, 255, 255, 220), width=1)
    elif element == "storm":
        _polygon(d, c, c, size * 0.44, 3, -math.pi / 2, 2, 240)
        bolt = [(c - 4, c - 18), (c + 5, c - 3), (c - 2, c - 1), (c + 4, c + 18), (c - 6, c + 2), (c + 1, c)]
        d.line(bolt, fill=(255, 255, 255, 255), width=2)
    elif element == "hex":
        _polygon(d, c, c, size * 0.44, 5, -math.pi / 2, 2, 240)
        d.ellipse([c - 11, c - 6, c + 11, c + 6], outline=(255, 255, 255, 255), width=2)
        d.ellipse([c - 3, c - 3, c + 3, c + 3], fill=(255, 255, 255, 255))
    elif element == "soul":
        d.arc([c - 22, c - 22, c + 22, c + 22], 100, 260, fill=(255, 255, 255, 240), width=3)
        d.arc([c - 22, c - 22, c + 22, c + 22], 280, 80, fill=(255, 255, 255, 240), width=3)
        d.ellipse([c - 4, c - 4, c + 4, c + 4], outline=(255, 255, 255, 255), width=2)
    elif element == "blight":
        for i in range(3):
            a = i * 2 * math.pi / 3
            pts = [(c + size * (0.1 + 0.34 * t) * math.cos(a + t * 2.2), c + size * (0.1 + 0.34 * t) * math.sin(a + t * 2.2))
                   for t in [k / 10 for k in range(11)]]
            d.line(pts, fill=(255, 255, 255, 235), width=2)
        d.ellipse([c - 5, c - 5, c + 5, c + 5], outline=(255, 255, 255, 255), width=2)
    elif element == "geomancy":
        pts = _polygon(d, c, c, size * 0.42, 6, 0, 3, 240)
        d.line([pts[0], (c + 3, c - 2), (c - 4, c + 6), pts[3]], fill=(255, 255, 255, 200), width=1)
    return img


def ward_hex(size=32):
    """A flat hex panel: bright rim, faint body, a diagonal highlight band to scroll (§9e)."""
    img = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    c = size / 2 - 0.5
    pts = [(c + 15 * math.cos(math.pi / 6 + i * math.pi / 3), c + 15 * math.sin(math.pi / 6 + i * math.pi / 3)) for i in range(6)]
    d.polygon(pts, fill=(255, 255, 255, 38))
    inner = [(c + 11 * math.cos(math.pi / 6 + i * math.pi / 3), c + 11 * math.sin(math.pi / 6 + i * math.pi / 3)) for i in range(6)]
    d.line(inner + [inner[0]], fill=(255, 255, 255, 90), width=1)
    d.line(pts + [pts[0]], fill=(255, 255, 255, 255), width=2)
    px = img.load()
    for y in range(size):
        for x in range(size):
            r, g, b, a = px[x, y]
            if a and 6 <= (x + y) <= 10:
                px[x, y] = (255, 255, 255, min(255, a + 60))
    return img


def ward_crack(size=32, seed=7):
    """Crack lines from the hit point that branch (drawn over panels under half HP)."""
    rnd = random.Random(seed)
    img = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    c = size / 2
    for i in range(5):
        a = i * 2 * math.pi / 5 + rnd.uniform(-0.3, 0.3)
        x, y = c, c
        for seg in range(3):
            a += rnd.uniform(-0.5, 0.5)
            nx, ny = x + 4.5 * math.cos(a), y + 4.5 * math.sin(a)
            d.line([(x, y), (nx, ny)], fill=(255, 255, 255, 255 - seg * 50), width=1)
            if seg == 1:
                b = a + rnd.choice([-1, 1]) * 0.9
                d.line([(nx, ny), (nx + 3 * math.cos(b), ny + 3 * math.sin(b))], fill=(255, 255, 255, 160), width=1)
            x, y = nx, ny
    return img


def beam(w=64, h=16, seed=3):
    """Beam ribbon: hot centre line, softer edges, streaks that scroll along u."""
    rnd = random.Random(seed)
    img = Image.new("RGBA", (w, h), (0, 0, 0, 0))
    streaks = [(rnd.randrange(w), rnd.randrange(2, 6), rnd.choice([-1, 1]) * rnd.randrange(2, 6)) for _ in range(10)]
    for x in range(w):
        for y in range(h):
            d = abs(y - (h - 1) / 2) / (h / 2)
            a = 255 * max(0.0, 1 - d) ** 1.4
            for sx, ln, off in streaks:
                if 0 <= (x - sx) % w < ln * 3 and abs(y - (h / 2 + off)) < 1:
                    a = min(255, a + 90)
            img.putpixel((x, y), (255, 255, 255, int(a)))
    return img


def glow(size=32):
    img = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    c = (size - 1) / 2
    for y in range(size):
        for x in range(size):
            d = math.hypot(x - c, y - c) / (size / 2)
            a = 255 * max(0.0, 1 - d) ** 2
            if d < 0.22:
                a = 255
            img.putpixel((x, y), (255, 255, 255, int(a)))
    return img


# ---- item icons (16x16, top-left light, 5-7 colour ramps) ----

def wand_icon():
    """Apprentice wand: a dark ash shaft bound in pale leather, a small cyan crystal tip."""
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    wood = [(58, 38, 30), (84, 56, 40), (112, 78, 52), (140, 102, 66)]
    wrap = [(150, 128, 100), (196, 172, 136)]
    crystal = [(32, 92, 132), (60, 150, 196), (127, 216, 255), (222, 248, 255)]
    # Shaft runs from lower-left (3,13) to upper-right (11,5).
    for i in range(9):
        x, y = 3 + i, 13 - i
        img.putpixel((x, y), wood[2] if i % 3 else wood[3])
        img.putpixel((x + 1, y), wood[1])
        if i < 2:
            img.putpixel((x, y + 1), wood[0])
    for i in (2, 3):  # leather grip wraps
        x, y = 3 + i, 13 - i
        img.putpixel((x, y), wrap[1])
        img.putpixel((x + 1, y), wrap[0])
    # Crystal tip.
    tip = {(12, 4): crystal[1], (13, 3): crystal[2], (12, 3): crystal[2], (13, 4): crystal[0],
           (14, 2): crystal[3], (13, 2): crystal[2], (12, 5): crystal[0], (11, 4): crystal[1]}
    for (x, y), c in tip.items():
        img.putpixel((x, y), c + (255,))
    for x in range(16):
        for y in range(16):
            p = img.getpixel((x, y))
            if len(p) == 3 or (p[3] == 0 and p[:3] != (0, 0, 0)):
                img.putpixel((x, y), p[:3] + (255,))
    return _alpha_fix(img)


def staff_icon():
    """Apprentice staff: a long pale-oak shaft, an iron collar and a cradled crystal in a split head."""
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    oak = [(70, 50, 34), (104, 76, 50), (138, 104, 68), (170, 134, 90)]
    iron = [(70, 74, 86), (120, 126, 140), (176, 184, 198)]
    crystal = [(40, 70, 150), (70, 130, 220), (127, 216, 255), (232, 250, 255)]
    for i in range(12):
        x, y = 1 + i, 14 - i
        img.putpixel((x, y), oak[2] if i % 4 else oak[3])
        img.putpixel((x + 1, y), oak[1])
        img.putpixel((x, y + 1), oak[0]) if i % 2 == 0 else None
    for (x, y), c in {(10, 5): iron[2], (11, 5): iron[1], (10, 6): iron[1], (11, 4): iron[0]}.items():
        img.putpixel((x, y), c)
    # Split head prongs cradling the crystal.
    for (x, y), c in {(11, 1): oak[3], (12, 2): oak[2], (14, 3): oak[1], (14, 4): oak[2], (13, 5): oak[0]}.items():
        img.putpixel((x, y), c)
    for (x, y), c in {(12, 3): crystal[2], (13, 3): crystal[1], (12, 4): crystal[1], (13, 4): crystal[0],
                      (13, 2): crystal[3]}.items():
        img.putpixel((x, y), c)
    return _alpha_fix(img)


def test_wand_icon(edge=(127, 216, 255)):
    """Test wand: the wand's shape with a striped yellow-black 'test' grip and an element crystal."""
    img = wand_icon()
    stripes = [(232, 196, 40), (36, 32, 30)]
    for i in range(0, 5):
        x, y = 3 + i, 13 - i
        img.putpixel((x, y), stripes[i % 2] + (255,))
        img.putpixel((x + 1, y), stripes[(i + 1) % 2] + (255,))
    light = tuple(min(255, c + 70) for c in edge)
    dark = tuple(c // 2 for c in edge)
    for (x, y), c in {(12, 4): edge, (13, 3): light, (12, 3): light, (13, 4): dark, (14, 2): (255, 255, 255),
                      (13, 2): light, (12, 5): dark, (11, 4): edge}.items():
        img.putpixel((x, y), c + (255,))
    return img


def _alpha_fix(img):
    px = img.load()
    for y in range(img.height):
        for x in range(img.width):
            p = px[x, y]
            if len(p) == 4 and p[3] == 0:
                continue
            px[x, y] = p[:3] + (255,)
    return img


def main():
    rune_band(256, 32, 2, 11).save(os.path.join(FX, "circle_outer.png"))
    rune_band(128, 16, 1, 23, border_rows=(1,), dots=True).save(os.path.join(FX, "circle_inner.png"))
    halo(64, 4).save(os.path.join(FX, "circle_halo.png"))
    charge_ring(128, 8).save(os.path.join(FX, "circle_charge.png"))
    for e in ["arcane", "sun", "frost", "storm", "hex", "soul", "blight", "geomancy"]:
        geometry(e).save(os.path.join(FX, f"geo_{e}.png"))
    ward_hex().save(os.path.join(FX, "ward_hex.png"))
    ward_crack().save(os.path.join(FX, "ward_crack.png"))
    beam().save(os.path.join(FX, "beam.png"))
    glow().save(os.path.join(FX, "glow.png"))
    wand_icon().save(os.path.join(ITEM, "apprentice_wand.png"))
    staff_icon().save(os.path.join(ITEM, "apprentice_staff.png"))
    test_wand_icon().save(os.path.join(ITEM, "test_wand_arcane.png"))
    test_wand_icon((255, 154, 46)).save(os.path.join(ITEM, "test_wand_sun.png"))
    test_wand_icon((205, 238, 255)).save(os.path.join(ITEM, "test_wand_frost.png"))
    test_wand_icon((154, 182, 255)).save(os.path.join(ITEM, "test_wand_storm.png"))
    test_wand_icon((110, 43, 184)).save(os.path.join(ITEM, "test_wand_hex.png"))
    test_wand_icon((63, 224, 197)).save(os.path.join(ITEM, "test_wand_soul.png"))
    test_wand_icon((107, 191, 58)).save(os.path.join(ITEM, "test_wand_blight.png"))
    test_wand_icon((156, 132, 96)).save(os.path.join(ITEM, "test_wand_geomancy.png"))
    print("magic textures written")


if __name__ == "__main__":
    main()
