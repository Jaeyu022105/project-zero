"""16x16 item textures for Phase 3 boss parts (our own pixel art, AGENTS.md §4c).

Run from the repo root:  python tools/textures/boss_parts.py
- ruinhorn_horn: a pale, banded horn curving up to a point, a violet rift crack running down it,
  the broken base dark with gate stone.
- trimaw_collar: half of a huge broken iron collar, crusted white, with a stone for each head set in it.
- varghast_fang: a long hooked wolf fang, root dark red, a ring of rusted chain iron still round it.
"""
from pathlib import Path

from PIL import Image

ROOT = Path(__file__).resolve().parents[2]
OUT = ROOT / "src/main/resources/assets/projectzero/textures/item"


def ruinhorn_horn():
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    px = img.load()
    bone, bone_hi, bone_lo, band = (204, 196, 178), (232, 226, 210), (150, 142, 126), (176, 168, 150)
    stone, stone_hi = (70, 68, 78), (104, 102, 114)
    rift, rift_hi = (170, 96, 255), (230, 196, 255)
    # the horn: a curved wedge from the lower left base up to the upper right tip
    spine = [(3, 13), (4, 12), (5, 11), (6, 10), (7, 9), (8, 8), (9, 7), (10, 6), (11, 5), (12, 4), (12, 3), (13, 2)]
    widths = [3, 3, 3, 3, 2, 2, 2, 2, 1, 1, 1, 0]
    for i, ((x, y), w) in enumerate(zip(spine, widths)):
        for d in range(-w, w + 1):
          for xx, yy in ((x + d, y + d), (x + d + 1, y + d)):
            if 0 <= xx < 16 and 0 <= yy < 16:
                c = bone
                if d == -w:
                    c = bone_hi
                elif d == w:
                    c = bone_lo
                if i % 3 == 1 and abs(d) < w:
                    c = band
                if px[xx, yy][3] == 0 or c != bone:
                    px[xx, yy] = (*c, 255)
    # dark outline one pixel round the horn
    base = img.copy()
    bp = base.load()
    for y in range(16):
        for x in range(16):
            if bp[x, y][3] == 0 and any(0 <= x + dx < 16 and 0 <= y + dy < 16 and bp[x + dx, y + dy][3] > 0
                                        for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1))):
                px[x, y] = (46, 40, 44, 255)
    # broken stone base
    for (x, y) in ((1, 14), (2, 14), (3, 15), (2, 13), (1, 13), (4, 15), (5, 14)):
        px[x, y] = (*(stone_hi if (x + y) % 2 else stone), 255)
    # rift crack down the horn
    for (x, y) in ((5, 12), (6, 11), (6, 10), (7, 10), (8, 9), (9, 8), (9, 7), (10, 6)):
        px[x, y] = (*(rift_hi if y % 3 == 0 else rift), 255)
    img.save(OUT / "ruinhorn_horn.png")


def varghast_fang():
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    px = img.load()
    enamel, hi, lo = (226, 218, 196), (248, 244, 230), (164, 154, 132)
    root, root_lo = (128, 34, 36), (84, 20, 24)
    iron, iron_hi, rust = (84, 84, 92), (132, 132, 140), (126, 70, 42)
    # the fang: wide at the root (top left), hooking down to a point (bottom right)
    spine = [(4, 2), (5, 3), (5, 4), (6, 5), (6, 6), (7, 7), (8, 8), (8, 9), (9, 10), (10, 11), (10, 12), (11, 13)]
    widths = [3, 3, 3, 3, 2, 2, 2, 2, 1, 1, 1, 0]
    for i, ((x, y), w) in enumerate(zip(spine, widths)):
        for d in range(-w, w + 1):
            xx = x + d
            if not (0 <= xx < 16):
                continue
            c = enamel if d != -w else hi
            if d == w:
                c = lo
            if i < 3:
                c = root if d < w else root_lo
            px[xx, y] = (*c, 255)
    base = img.copy()
    bp = base.load()
    for y in range(16):
        for x in range(16):
            if bp[x, y][3] == 0 and any(0 <= x + dx < 16 and 0 <= y + dy < 16 and bp[x + dx, y + dy][3] > 0
                                        for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1))):
                px[x, y] = (40, 22, 24, 255)
    # a rusted chain ring still round the root
    for x in range(1, 10):
        px[x, 5] = (*(iron_hi if x % 3 == 0 else rust if x % 4 == 1 else iron), 255)
    img.save(OUT / "varghast_fang.png")


def trimaw_collar():
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    px = img.load()
    iron, hi, lo, crust = (82, 78, 80), (128, 122, 122), (44, 42, 46), (226, 218, 204)
    for y in range(16):
        for x in range(16):
            dx, dy = x - 7.5, (y - 6.0) * 1.05
            r = (dx * dx + dy * dy) ** 0.5
            if 4.3 <= r <= 7.6 and not (dy < -1.5 and abs(dx) < 4.6):      # a ring broken open at the top
                c = hi if r > 6.7 and dy < 2 else lo if r < 5.2 else iron
                if (x * 5 + y * 3) % 7 == 0 and dy > -1:
                    c = crust
                px[x, y] = (*c, 255)
    for cx, cy, c, h in ((2, 8, (240, 96, 26), (255, 206, 110)), (7, 12, (128, 206, 240), (236, 252, 255)),
                         (12, 8, (226, 202, 48), (255, 246, 160))):            # flame, steam, sulfur
        for x in range(cx - 1, cx + 3):
            for y in range(cy - 1, cy + 3):
                edge = x in (cx - 1, cx + 2) or y in (cy - 1, cy + 2)
                if not edge:
                    px[x, y] = (*c, 255)
                elif not (x in (cx - 1, cx + 2) and y in (cy - 1, cy + 2)):
                    px[x, y] = (*lo, 255)
        px[cx, cy] = (*h, 255)
    img.save(OUT / "trimaw_collar.png")


if __name__ == "__main__":
    ruinhorn_horn()
    varghast_fang()
    trimaw_collar()
