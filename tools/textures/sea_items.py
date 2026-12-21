"""Item, armor and block art for the sea depths and the Mire Hydra (DESIGN-DOCUMENT §33). Run from the repo root.

Draws, all original:
- 16x16 part icons: the eleven sea parts and the three hydra parts, the Elder Hydra Eye trophy, the Gillroot
  Draught and the Tideglass Helm;
- the Tideglass Helm worn layer (textures/models/armor/tideglass_layer_1.png);
- the hydra brazier (unlit and lit) and the capstone block textures, used by their block models.

Every icon is drawn by hand from a shape list so none shares a drawing with another (check_unique.py).
"""
from __future__ import annotations

import math
import random
from pathlib import Path

from PIL import Image

ROOT = Path("src/main/resources/assets/projectzero")
ITEM = ROOT / "textures/item"
BLOCK = ROOT / "textures/block"
ARMOR = ROOT / "textures/models/armor"


def ramp(base, n=5):
    """Dark to light ramp around a base colour (cool shadows, warm lights)."""
    out = []
    for i in range(n):
        t = i / (n - 1)
        k = 0.5 + t * 0.85
        warm = (t - 0.5) * 18
        out.append(tuple(max(0, min(255, int(c * k + (warm if j == 0 else -warm * 0.3 if j == 2 else 0))))
                         for j, c in enumerate(base)))
    return out


def canvas(n=16):
    return Image.new("RGBA", (n, n), (0, 0, 0, 0))


def put(im, x, y, c):
    if 0 <= x < im.width and 0 <= y < im.height:
        im.putpixel((x, y), (*c[:3], c[3] if len(c) > 3 else 255))


def fill(im, mask, pal, light=(-1, -1), seed=0, speck=0.0, speck_c=None):
    """Fill pixels where mask(x, y) is true, shaded by distance to a light corner, with a dark rim."""
    rng = random.Random(seed)
    pts = [(x, y) for y in range(im.height) for x in range(im.width) if mask(x, y)]
    s = set(pts)
    for x, y in pts:
        edge = any((x + dx, y + dy) not in s for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)))
        lx, ly = light
        shade = 0.5 + 0.5 * ((-(x - 8) * lx - (y - 8) * ly) / 11.0)
        idx = 1 + int(max(0, min(1, shade)) * (len(pal) - 2))
        if edge:
            idx = 0 if (x - 8) * lx + (y - 8) * ly > -2 else max(1, idx - 1)
        c = pal[idx]
        if speck and rng.random() < speck:
            c = speck_c or pal[-1]
        put(im, x, y, c)
    return s


def outline_dark(im, col=(26, 22, 30)):
    a = im.copy()
    for y in range(im.height):
        for x in range(im.width):
            if a.getpixel((x, y))[3] == 0 and any(
                    0 <= x + dx < im.width and 0 <= y + dy < im.height and a.getpixel((x + dx, y + dy))[3] > 0
                    for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1))):
                put(im, x, y, col)
    return im


def save(im, path):
    path.parent.mkdir(parents=True, exist_ok=True)
    im.save(path)


# ---------------------------------------------------------------- the icons

def puffbell_jelly():
    im = canvas()
    pal = ramp((214, 150, 186))
    fill(im, lambda x, y: (x - 8) ** 2 / 30 + (y - 9) ** 2 / 22 <= 1 and y >= 4, pal, seed=1)
    for x, y in ((6, 6), (7, 6), (6, 7)):
        put(im, x, y, (255, 240, 248))                                # wet shine
    for x in (5, 8, 11):
        put(im, x, 13, (255, 150, 190))                               # rim lights
    put(im, 9, 9, (220, 246, 255)); put(im, 10, 9, (200, 236, 250)); put(im, 9, 10, (190, 226, 246))  # air bead
    return outline_dark(im, (90, 40, 70))


def lanternray_wing():
    im = canvas()
    pal = ramp((52, 72, 106))
    fill(im, lambda x, y: y >= 4 and y <= 12 and x >= 2 + (12 - y) // 2 and x <= 14 - (y - 4) // 3, pal, light=(1, -1), seed=2)
    for x, y in ((6, 6), (8, 7), (10, 8), (7, 9), (9, 10), (11, 11)):
        put(im, x, y, (255, 196, 90))
    return outline_dark(im)


def snapper_jaw():
    im = canvas()
    pal = ramp((190, 170, 124))
    s = fill(im, lambda x, y: 3 <= x <= 13 and 6 <= y <= 11 and not (y >= 9 and 5 <= x <= 11), pal, seed=3, speck=0.12,
             speck_c=(120, 100, 66))
    for x in range(4, 13, 2):
        put(im, x, 9, (240, 236, 220))                                 # teeth along the hinge
    return outline_dark(im)


def kelpwarden_hide():
    im = canvas()
    pal = ramp((72, 78, 44))
    fill(im, lambda x, y: 3 <= x <= 12 and 3 <= y <= 13 and not ((x, y) in ((3, 3), (12, 3), (3, 13), (12, 13))), pal, seed=4)
    for y in range(5, 13, 3):
        for x in range(4, 12):
            if (x + y) % 2 == 0:
                put(im, x, y, (150, 132, 86))                         # belly bands
    put(im, 13, 6, (90, 150, 60)); put(im, 14, 7, (90, 150, 60)); put(im, 13, 8, (70, 120, 46))   # frond scrap
    return outline_dark(im)


def platehead_helm():
    im = canvas()
    pal = ramp((206, 196, 170))
    fill(im, lambda x, y: (x - 8) ** 2 / 36 + (y - 9) ** 2 / 25 <= 1 and y <= 12, pal, seed=5)
    for x in range(3, 14):
        put(im, x, 8, (150, 140, 114))                                 # plate seams
    for x in range(4, 13):
        put(im, x, 11, (150, 140, 114))
    put(im, 6, 9, (30, 30, 30)); put(im, 10, 9, (30, 30, 30))          # eye slots
    return outline_dark(im)


def snuffer_eye():
    im = canvas()
    fill(im, lambda x, y: (x - 8) ** 2 + (y - 8) ** 2 <= 25, ramp((96, 70, 110)), seed=6)
    for x in range(4, 13):
        put(im, x, 8, (200, 130, 255))
    for x in range(6, 11):
        put(im, x, 7, (240, 210, 255)); put(im, x, 9, (150, 90, 230))
    return outline_dark(im)


def snuffer_shell():
    im = canvas()
    pal = ramp((50, 44, 66))
    fill(im, lambda x, y: (x - 8) ** 2 / 42 + (y - 10) ** 2 / 30 <= 1 and y <= 12, pal, light=(0, -1), seed=7)
    for x, y in ((5, 8), (10, 7), (8, 10), (12, 10)):
        put(im, x, y, (170, 110, 250))
    return outline_dark(im)


def hollowcry_plate():
    im = canvas()
    pal = ramp((214, 206, 188))
    fill(im, lambda x, y: 2 <= x <= 13 and 4 <= y <= 12 and abs(x - 8) <= 6 - (y - 4) // 4, pal, seed=8, speck=0.08,
         speck_c=(160, 150, 130))
    for y in range(4, 12):
        put(im, 8, y, (238, 232, 218))                                 # ridge
    for x in range(4, 12):
        put(im, x, 12, (92, 26, 34))                                   # red flesh still on the edge
    return outline_dark(im)


def hollowcry_hook():
    im = canvas()
    pal = ramp((228, 220, 200))
    pts = [(4, 13), (5, 12), (5, 11), (6, 10), (6, 9), (7, 8), (7, 7), (8, 6), (9, 5), (10, 4), (11, 4), (12, 5), (12, 6), (11, 7)]
    for i, (x, y) in enumerate(pts):
        for dx in (0, 1):
            put(im, x + dx, y, pal[3 if dx == 0 else 2] if i < len(pts) - 3 else pal[4])
    put(im, 3, 13, (110, 34, 40)); put(im, 4, 14, (110, 34, 40))         # torn root
    return outline_dark(im)


def hollowcry_frill():
    im = canvas()
    for k in range(4):
        y0 = 4 + k * 2
        for x in range(3 + k, 14 - k // 2):
            c = (220, 60, 66) if (x + k) % 3 else (250, 120, 120)
            put(im, x, y0, c)
            put(im, x, y0 + 1, (150, 26, 34))
    return outline_dark(im)


def barnacle_shell():
    im = canvas()
    pal = ramp((214, 208, 190))
    for cx, cy, r in ((6, 9, 3), (10, 7, 2.6), (10, 11, 2.2), (5, 5, 1.8)):
        fill(im, lambda x, y, cx=cx, cy=cy, r=r: (x - cx) ** 2 + (y - cy) ** 2 <= r * r, pal, seed=int(cx * 7 + cy))
        put(im, int(cx), int(cy), (60, 70, 80))                       # the open crown of each barnacle
    return outline_dark(im)


def hydra_fang():
    im = canvas()
    pal = ramp((232, 226, 206))
    fill(im, lambda x, y: 3 <= y <= 13 and abs(x - (6 + (y - 3) * 0.4)) <= (13 - y) / 4.5 + 0.4, pal, light=(-1, 0), seed=9)
    for y in range(3, 7):
        put(im, int(6 + (y - 3) * 0.4) + 1, y, (100, 140, 50))        # a smear of bog poison near the root
    return outline_dark(im)


def peat_crust_plate():
    im = canvas()
    pal = ramp((70, 54, 36))
    fill(im, lambda x, y: 3 <= x <= 13 and 4 <= y <= 12 and (x - 3) + (y - 4) >= 2 and (13 - x) + (12 - y) >= 2, pal, seed=10,
         speck=0.15, speck_c=(110, 84, 56))
    for x, y in ((5, 6), (6, 6), (10, 9), (11, 10)):
        put(im, x, y, (90, 120, 56))                                   # moss
    for x in range(4, 9):
        put(im, x, 11, (130, 132, 118))                                # a chip of temple stone
    return outline_dark(im)


def regrowth_gland():
    im = canvas()
    pal = ramp((150, 60, 60))
    fill(im, lambda x, y: (x - 8) ** 2 / 20 + (y - 9) ** 2 / 14 <= 1, pal, seed=11)
    for x, y in ((6, 7), (7, 7), (9, 8)):
        put(im, x, y, (240, 150, 140))
    put(im, 8, 4, (70, 96, 50)); put(im, 8, 5, (70, 96, 50)); put(im, 7, 3, (70, 96, 50))   # a new bud sprouting
    put(im, 9, 3, (100, 130, 70))
    return outline_dark(im)


def elder_hydra_eye():
    im = canvas()
    fill(im, lambda x, y: (x - 8) ** 2 / 34 + (y - 8) ** 2 / 20 <= 1, ramp((62, 84, 52)), seed=12)
    fill(im, lambda x, y: (x - 8) ** 2 / 12 + (y - 8) ** 2 / 9 <= 1, ramp((250, 196, 60)), light=(-1, -1), seed=13)
    for y in range(6, 11):
        put(im, 8, y, (40, 20, 10))                                    # slit pupil
    put(im, 6, 6, (255, 246, 200))
    put(im, 2, 4, (88, 66, 44)); put(im, 3, 3, (88, 66, 44)); put(im, 13, 4, (88, 66, 44)); put(im, 12, 3, (88, 66, 44))
    return outline_dark(im)


def gillroot_draught():
    im = canvas()
    glass = ramp((170, 210, 220))
    fill(im, lambda x, y: (x - 8) ** 2 + (y - 10) ** 2 <= 16 or (7 <= x <= 9 and 3 <= y <= 6), glass, seed=14)
    for y in range(8, 14):
        for x in range(5, 12):
            if (x - 8) ** 2 + (y - 10) ** 2 <= 9:
                put(im, x, y, (60, 150, 130) if (x + y) % 3 else (90, 190, 160))   # sea-green brew
    put(im, 8, 2, (130, 90, 50)); put(im, 7, 2, (130, 90, 50))       # cork
    for x, y in ((10, 4), (11, 3), (12, 4)):
        put(im, x, y, (80, 140, 60))                                   # a gillroot frond tied at the neck
    put(im, 6, 9, (230, 250, 255))
    return outline_dark(im)


def tideglass_helm():
    im = canvas()
    shell = ramp((200, 196, 176))
    fill(im, lambda x, y: (x - 8) ** 2 / 36 + (y - 9) ** 2 / 36 <= 1 and y <= 12, shell, seed=15)
    fill(im, lambda x, y: (x - 8) ** 2 / 12 + (y - 8) ** 2 / 10 <= 1, ramp((150, 214, 236)), light=(-1, -1), seed=16)
    put(im, 6, 6, (240, 252, 255)); put(im, 7, 6, (240, 252, 255))
    for x in (3, 13):
        put(im, x, 10, (60, 140, 160))
    return outline_dark(im)


ICONS = [puffbell_jelly, lanternray_wing, snapper_jaw, kelpwarden_hide, platehead_helm, snuffer_eye, snuffer_shell,
         hollowcry_plate, hollowcry_hook, hollowcry_frill, barnacle_shell, hydra_fang, peat_crust_plate,
         regrowth_gland, elder_hydra_eye, gillroot_draught, tideglass_helm]


# ---------------------------------------------------------------- worn helm (64x32 armor layer)

def tideglass_layer():
    """Head box at (0,0): an 8x8x8 cube's faces. A barnacle-shell rim with a tideglass faceplate."""
    im = Image.new("RGBA", (64, 32), (0, 0, 0, 0))
    rng = random.Random(21)
    shell = ramp((200, 196, 176))
    glass = (150, 214, 236, 150)
    # faces of the outer head box (u 32.., hat layer) left empty; use the base head box (0,0)-(32,16)
    faces = {"top": (8, 0, 8, 8), "bottom": (16, 0, 8, 8), "right": (0, 8, 8, 8), "front": (8, 8, 8, 8),
             "left": (16, 8, 8, 8), "back": (24, 8, 8, 8)}
    for name, (u, v, w, h) in faces.items():
        for y in range(h):
            for x in range(w):
                c = shell[rng.randint(1, 4)]
                if name == "front" and 1 <= x <= 6 and 1 <= y <= 5:
                    c = glass if not (x == 2 and y == 2) else (235, 250, 255, 200)
                if name in ("left", "right") and 2 <= x <= 5 and 3 <= y <= 5:
                    c = glass
                if (x + y * 3) % 7 == 0 and name not in ("bottom",):
                    c = (90, 100, 110)                               # barnacle crowns
                put(im, u + x, v + y, c)
    return im


# ---------------------------------------------------------------- blocks

def brazier_tex(lit):
    """16x16 sheet for the brazier model: rows 0-7 the stone bowl side, rows 8-11 the iron legs, rows 12-15 the
    bowl's fill (cold peat ash or burning coals)."""
    rng = random.Random(31 if lit else 32)
    im = Image.new("RGBA", (16, 16), (0, 0, 0, 255))
    stone = ramp((122, 124, 110))
    for y in range(8):
        for x in range(16):
            c = stone[1 + (rng.random() < 0.3) + (y < 2)]
            if y == 2 or (y == 5 and x % 4 == 1):
                c = stone[0]                                          # carved band
            put(im, x, y, c)
    iron = ramp((60, 60, 64))
    for y in range(8, 12):
        for x in range(16):
            put(im, x, y, iron[1 + (x % 3 == 0) + (y == 8)])
    for y in range(12, 16):
        for x in range(16):
            if lit:
                r = rng.random()
                c = (255, 220, 120) if r < 0.2 else (240, 120, 40) if r < 0.6 else (120, 40, 20)
            else:
                c = (50, 44, 38) if rng.random() < 0.6 else (80, 72, 64)
            put(im, x, y, c)
    return im


def capstone_side():
    rng = random.Random(41)
    im = Image.new("RGBA", (16, 16))
    pal = ramp((84, 86, 92))
    for y in range(16):
        for x in range(16):
            c = pal[1 + (rng.random() < 0.35)]
            if y in (0, 15) or x in (0, 15):
                c = pal[0]
            if y == 7 and 2 <= x <= 13:
                c = pal[3]                                             # worn carved lip
            put(im, x, y, c)
    for x, y in ((3, 11), (4, 12), (11, 3), (12, 4)):
        put(im, x, y, (70, 96, 46))                                    # moss in the cracks
    return im


def capstone_top():
    """The seal glyph: a ring with nine short spokes (one per hydra head), cut into dark slate."""
    rng = random.Random(42)
    im = Image.new("RGBA", (16, 16))
    pal = ramp((84, 86, 92))
    for y in range(16):
        for x in range(16):
            put(im, x, y, pal[1 + (rng.random() < 0.3)])
    for k in range(48):
        a = k * 2 * math.pi / 48
        put(im, int(round(7.5 + math.cos(a) * 5)), int(round(7.5 + math.sin(a) * 5)), (190, 176, 120))
    for k in range(9):
        a = k * 2 * math.pi / 9 - math.pi / 2
        for r in (2, 3):
            put(im, int(round(7.5 + math.cos(a) * r)), int(round(7.5 + math.sin(a) * r)), (160, 146, 96))
    put(im, 7, 7, (220, 200, 130)); put(im, 8, 8, (220, 200, 130))
    return im


def main():
    for fn in ICONS:
        save(fn(), ITEM / f"{fn.__name__}.png")
    save(tideglass_layer(), ARMOR / "tideglass_layer_1.png")
    save(brazier_tex(False), BLOCK / "hydra_brazier.png")
    save(brazier_tex(True), BLOCK / "hydra_brazier_lit.png")
    save(capstone_side(), BLOCK / "hydra_capstone_side.png")
    save(capstone_top(), BLOCK / "hydra_capstone_top.png")
    print(f"{len(ICONS)} icons, 1 armor layer, 4 block textures")


if __name__ == "__main__":
    main()
