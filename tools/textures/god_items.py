"""Pictures that belong to the gods (DESIGN-DOCUMENT §36q): four trophies, the effects and the oath seat. Run from the repo root."""
from __future__ import annotations

import math
import random
import sys
from pathlib import Path

from PIL import Image

sys.path.insert(0, str(Path(__file__).parent))
from sea_items import ramp, canvas, put, fill, outline_dark, ROOT  # noqa: E402
from myth_items import line  # noqa: E402


# ---------------------------------------------------------------- trophies
def sea_kings_tine():
    """One broken prong of the trident: gilded bronze gone green, coral grown round the break."""
    im = canvas()
    gold, green, coral = ramp((214, 176, 84)), ramp((62, 142, 126)), ramp((220, 96, 88))
    fill(im, lambda x, y: abs((x - y * -1) - 15.5) < 2.2 - max(0, x - 9) * 0.28 and 3 <= x <= 14, gold, seed=71)
    fill(im, lambda x, y: x in (10, 11, 12) and 5 <= y <= 8 and x + y in (17, 18), gold, seed=72)
    fill(im, lambda x, y: 3 <= x <= 7 and abs(x + y - 15.5) < 1.6 and (x * 3 + y) % 4 < 2, green, seed=73)
    fill(im, lambda x, y: (x - 4) ** 2 + (y - 12) ** 2 <= 5, coral, seed=74)
    for x, y in ((2, 9), (2, 8), (6, 14), (7, 14), (1, 12)):
        put(im, x, y, (240, 140, 122))
    for x, y in ((13, 2), (12, 3), (11, 4)):
        put(im, x, y, (255, 240, 190))
    return outline_dark(im, (20, 34, 36))


def thunder_hammerhead():
    """The head of the hammer, cracked, the lightning still in it."""
    im = canvas()
    steel, band = ramp((126, 138, 158)), ramp((176, 128, 66))
    fill(im, lambda x, y: 1 <= x <= 14 and 4 <= y <= 10 and not (x in (1, 14) and y in (4, 10)), steel, seed=75)
    for x0 in (3, 11):
        fill(im, lambda x, y, x0=x0: x0 <= x <= x0 + 1 and 3 <= y <= 11, band, seed=76 + x0)
    fill(im, lambda x, y: 7 <= x <= 8 and 11 <= y <= 14, ramp((104, 70, 44)), seed=79)
    for x, y in ((6, 4), (7, 5), (6, 6), (7, 7), (8, 8), (7, 9), (9, 7), (10, 6)):
        put(im, x, y, (214, 238, 255) if (x + y) % 2 else (124, 190, 255))
    return outline_dark(im, (20, 22, 34))


def war_gods_spearhead():
    """A broad leaf of red bronze with a notch in it, on a stub of its shaft with a red rag."""
    im = canvas()
    red, edge, wood = ramp((176, 74, 48)), (244, 196, 120), ramp((92, 60, 40))
    for i in range(16):
        w = (0.4, 1.0, 1.7, 2.3, 2.6, 2.4, 1.9, 1.3, 0.8)[i] if i < 9 else 0
        for k in range(-3, 4):
            if w and abs(k) <= w:
                x, y = 14 - i + (k + 1) // 2, 1 + i + k // 2
                put(im, x, y, edge if abs(k) + 0.8 > w else red[2 + (k > 0)])
    line(im, [(13, 2), (6, 9)], red[0])
    line(im, [(6, 9), (2, 13)], wood[3])
    line(im, [(5, 9), (2, 12)], wood[1])
    for x, y in ((4, 12), (5, 12), (5, 13), (6, 13), (4, 13)):
        put(im, x, y, (150, 30, 30) if (x + y) % 2 else (196, 48, 40))
    put(im, 11, 7, (0, 0, 0, 0))
    return outline_dark(im, (38, 16, 14))


def hels_half_mask():
    """The dead half of her face: pale bone, one lit socket, broken down the middle."""
    im = canvas()
    bone = ramp((206, 210, 214))
    jag = (9, 10, 9, 8, 9, 10, 10, 9, 8, 9, 10, 9, 8, 9, 9, 9)
    fill(im, lambda x, y: x <= jag[y] and ((x - 8.5) / 5.6) ** 2 + ((y - 7) / 6.6) ** 2 <= 1, bone, seed=80)
    for y in range(6, 9):
        for x in range(4, 8):
            put(im, x, y, (22, 24, 40))
    put(im, 5, 7, (150, 176, 255)); put(im, 6, 7, (226, 236, 255))
    for x in range(5, 9):
        put(im, x, 11, (60, 60, 74))
        if x % 2:
            put(im, x, 12, (60, 60, 74))
    for x, y in ((8, 9), (8, 10), (5, 3), (6, 4), (6, 5)):
        put(im, x, y, (128, 130, 146))
    return outline_dark(im, (18, 20, 32))


# ---------------------------------------------------------------- effects, 18x18
def effect(draw):
    im = Image.new("RGBA", (18, 18), (0, 0, 0, 0))
    draw(im)
    return outline_dark(im, (12, 14, 26))


def dots(im, cells, c):
    for x, y in cells:
        put(im, x, y, c)


def oath_poseidon(im):
    line(im, [(9, 3), (9, 15)], (232, 206, 120))
    for s in (-1, 1):
        line(im, [(9, 9), (9 + s * 2, 9), (9 + s * 4, 7), (9 + s * 4, 3)], (232, 206, 120))
        put(im, 9 + s * 4, 2, (255, 246, 200))
    put(im, 9, 2, (255, 246, 200))
    for x in range(2, 16):
        put(im, x, 13 + round(math.sin(x * 1.1)), (70, 210, 224))
        put(im, x, 15 + round(math.sin(x * 1.1 + 2)) // 2, (34, 140, 170))


def oath_thor(im):
    for y in range(3, 8):
        for x in range(4, 14):
            put(im, x, y, (150, 164, 188) if y > 3 else (206, 218, 236))
    for y in range(3, 8):
        put(im, 5, y, (206, 154, 84)); put(im, 12, y, (206, 154, 84))
    for y in range(8, 15):
        put(im, 8, y, (128, 86, 54)); put(im, 9, y, (164, 114, 72))
    line(im, [(14, 8), (12, 11), (14, 11), (12, 15)], (180, 224, 255))
    line(im, [(4, 9), (3, 12), (5, 12), (3, 15)], (180, 224, 255))


def oath_ares(im):
    for y in range(4, 14):
        w = 5 if y < 10 else 14 - y
        for x in range(9 - w, 9 + w):
            put(im, x, y, (196, 66, 46) if x < 9 else (150, 42, 34))
    for y in range(6, 14):
        put(im, 8, y, (24, 10, 14)); put(im, 9, y, (24, 10, 14))
    for x in (5, 6, 7, 10, 11, 12):
        put(im, x, 8, (255, 210, 120))
    for x in range(4, 14):
        put(im, x, 2 + abs(x - 9) // 3, (240, 80, 56)); put(im, x, 3, (240, 80, 56))


def oath_hel(im):
    for y in range(3, 15):
        for x in range(3, 15):
            if ((x - 8.5) / 5) ** 2 + ((y - 8) / 6) ** 2 <= 1:
                put(im, x, y, (218, 222, 232) if x > 8 else (56, 58, 84))
    dots(im, [(5, 8), (6, 8), (6, 7)], (156, 184, 255))
    dots(im, [(11, 8), (12, 8), (11, 7), (12, 7)], (24, 26, 42))
    dots(im, [(9, 12), (10, 12), (11, 12), (10, 13)], (120, 124, 142))
    dots(im, [(7, 12), (6, 11)], (126, 130, 170))


def oathbreaker(im):
    for k in range(40):
        a = k * math.pi / 20
        if 7 <= k <= 11 or 27 <= k <= 30:
            continue
        put(im, round(8.5 + math.cos(a) * 5.4), round(8.5 + math.sin(a) * 5.4), (178, 60, 84) if k % 3 else (224, 110, 120))
        put(im, round(8.5 + math.cos(a) * 4.6), round(8.5 + math.sin(a) * 4.6), (110, 26, 50))
    line(im, [(10, 1), (7, 7), (10, 9), (7, 16)], (255, 214, 214))


def stolen_spark(im):
    for k in range(8):
        a = k * math.pi / 4
        line(im, [(9, 9), (round(8.5 + math.cos(a) * (7 if k % 2 == 0 else 4)), round(8.5 + math.sin(a) * (7 if k % 2 == 0 else 4)))], (255, 190, 90))
    for y in range(18):
        for x in range(18):
            d = math.hypot(x - 8.5, y - 8.5)
            if d < 3:
                put(im, x, y, (255, 250, 220) if d < 1.7 else (255, 224, 140))


def fury(im):
    for y in range(18):
        for x in range(18):
            w = (1.2 + (y - 2) * 0.62) if y < 11 else 6.2 - (y - 11) * 0.7
            if 2 <= y <= 15 and abs(x - 8.5 + math.sin(y * 0.9)) <= w:
                put(im, x, y, (255, 220, 120) if y > 9 and abs(x - 8.5) < w * 0.45 else (236, 92, 48) if abs(x - 8.5) < w * 0.8 else (168, 40, 36))


# ---------------------------------------------------------------- the oath seat
def stone(seed, dark=0):
    r, im = random.Random(seed), Image.new("RGBA", (16, 16))
    for y in range(16):
        for x in range(16):
            v = 92 - dark + r.choice((-7, -3, 0, 0, 3, 6)) + int(5 * math.sin(x * 0.7 + y * 0.4))
            im.putpixel((x, y), (v, v + 2, v + 7, 255))
    for i in range(16):
        for a, b, k in ((i, 0, 26), (0, i, 18), (i, 15, -30), (15, i, -24)):
            p = im.getpixel((a, b))
            im.putpixel((a, b), tuple(max(0, c + k) for c in p[:3]) + (255,))
    return im


def seat_side():
    im = stone(90, 10)
    for x in range(1, 15):                                     # a band of small cut strokes, like names in a row
        for y in (5, 6, 7, 8, 9):
            if (x * 5 + (y // 2) * 3) % 7 in (0, 3):
                im.putpixel((x, y), (44, 46, 56, 255))
        im.putpixel((x, 3), (60, 62, 72, 255)); im.putpixel((x, 11), (60, 62, 72, 255))
    return im


def seat_top(draw, lit):
    im, mark = stone(91), Image.new("RGBA", (18, 18), (0, 0, 0, 0))
    draw(mark)
    for y in range(16):
        for x in range(16):
            d = math.hypot(x - 7.5, y - 7.5)
            if 6.4 < d < 7.4:
                im.putpixel((x, y), (48, 50, 60, 255))
            if mark.getpixel((x + 1, y + 1))[3] and d < 6.4:
                s = sum(mark.getpixel((x + 1, y + 1))[:3]) / 765
                im.putpixel((x, y), tuple(int(c * (0.45 + 0.55 * s)) for c in lit) + (255,))
    return im


def main():
    out = {"item/" + f.__name__: f() for f in (sea_kings_tine, thunder_hammerhead, war_gods_spearhead, hels_half_mask)}
    out |= {"mob_effect/" + f.__name__: effect(f) for f in (oath_poseidon, oath_thor, oath_ares, oath_hel, oathbreaker, stolen_spark, fury)}
    out["block/oath_seat_side"] = seat_side()
    for f, lit in ((oath_poseidon, (110, 236, 240)), (oath_thor, (190, 224, 255)), (oath_ares, (255, 150, 110)), (oath_hel, (206, 214, 255))):
        out["block/oath_seat_" + f.__name__[5:]] = seat_top(f, lit)
    for name, im in out.items():
        im.save(ROOT / "textures" / f"{name}.png")
        print("wrote", name)
    if "--preview" in sys.argv:
        sheet = Image.new("RGBA", (len(out) * 116, 120), (70, 76, 90, 255))
        for i, im in enumerate(out.values()):
            big = im.resize((112, 112), Image.NEAREST)
            sheet.paste(big, (i * 116 + 2, 4), big)
        sheet.save(sys.argv[sys.argv.index("--preview") + 1])


if __name__ == "__main__":
    main()
