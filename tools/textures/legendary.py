"""Draw the legendary item icons (our own designs): Lakelight, Thornwake, Volley Crown, Stormspire,
Dawnlance and Pactbreaker. Mirrorwall is drawn by shields.py (3D shield model).

Weapons lie on the usual handheld diagonal: pommel bottom-left, tip top-right.
Run from the repo root:  python tools/textures/legendary.py
"""
from __future__ import annotations

import json
from pathlib import Path

from PIL import Image

from pz_art import outline, ramp, save, shade

ASSETS = Path("src/main/resources/assets/projectzero")
TEX = ASSETS / "textures" / "item"
MODELS = ASSETS / "models" / "item"


def blank():
    return Image.new("RGBA", (16, 16), (0, 0, 0, 0))


def px(im, x, y, c):
    if 0 <= x < 16 and 0 <= y < 16:
        im.putpixel((x, y), c if len(c) == 4 else (*c, 255))


def diag_blade(im, start, end, light, mid, dark, width=1):
    """A blade along the diagonal from (start, 15-start) to (end, 15-end): lit upper edge, dark lower."""
    for i in range(start, end + 1):
        x, y = i, 15 - i
        px(im, x, y, mid)
        px(im, x, y - 1, light)  # upper-left side catches light
        px(im, x + 1, y, dark)
        if width > 1:
            px(im, x - 1, y - 1, light)


def hilt(im, guard_at, guard, grip, pommel, guard_len=2):
    g = guard_at
    for k in range(-guard_len, guard_len + 1):
        px(im, g + k, 15 - g + k, guard[2] if k < 0 else guard[1])
    for i in range(1, 4):
        px(im, g - i, 15 - g + i, grip[2] if i % 2 else grip[1])
    px(im, g - 4, 15 - g + 4, pommel[3])
    px(im, g - 5, 15 - g + 5, pommel[1])


def lakelight():
    steel = ramp((196, 214, 236), 6, 14)
    gold = ramp((222, 176, 70), 5, 12)
    grip = ramp((60, 90, 150), 4, 10)
    im = blank()
    diag_blade(im, 5, 14, steel[5], steel[3], steel[1])
    px(im, 15, 0, steel[5])
    for i in range(7, 13, 2):  # lake-water fuller
        px(im, i, 15 - i, (120, 210, 255, 255))
    hilt(im, 4, gold, grip, gold, 2)
    px(im, 2, 11, (150, 230, 255, 255))  # gem in the guard
    return outline(im, lambda x, y: (24, 28, 46, 255))


def thornwake():
    blade = ramp((86, 30, 40), 6, 16)
    bone = ramp((190, 176, 150), 5, 10)
    im = blank()
    diag_blade(im, 5, 14, blade[4], blade[2], blade[0])
    for i in (7, 9, 11, 13):  # thorns on the back edge
        px(im, i + 2, 15 - i, blade[3])
    for i in (8, 12):
        px(im, i, 15 - i, (220, 40, 60, 255))  # blood-red veins
    hilt(im, 4, bone, ramp((40, 24, 30), 4, 8), bone, 2)
    return outline(im, lambda x, y: (16, 6, 10, 255))


def stormspire():
    wood = ramp((70, 70, 96), 5, 10)
    silver = ramp((176, 190, 220), 5, 10)
    bolt = (200, 220, 255, 255)
    im = blank()
    for i in range(0, 10):  # shaft
        px(im, i, 15 - i, wood[3] if i % 3 else wood[2])
        px(im, i + 1, 15 - i, wood[1])
    # caged head: a silver fork holding a spark
    for x, y in ((9, 4), (10, 3), (11, 2), (12, 2), (13, 3), (13, 4), (12, 6), (11, 6)):
        px(im, x, y, silver[3])
    for x, y in ((10, 5), (11, 4), (12, 4), (11, 5)):
        px(im, x, y, bolt)
    px(im, 12, 3, (255, 255, 255, 255))
    for x, y in ((14, 1), (15, 0), (14, 6), (6, 5)):
        px(im, x, y, (150, 180, 255, 200))
    return outline(im, lambda x, y: (14, 16, 34, 255))


def dawnlance():
    shaft = ramp((176, 140, 90), 5, 10)
    gold = ramp((236, 196, 90), 6, 14)
    im = blank()
    for i in range(0, 10):
        px(im, i, 15 - i, shaft[3] if i % 2 else shaft[2])
        px(im, i + 1, 15 - i, shaft[1])
    # leaf-shaped head, white-gold
    for x, y in ((10, 5), (11, 4), (12, 3), (13, 2), (14, 1), (15, 0)):
        px(im, x, y, gold[5])
    for x, y in ((11, 5), (12, 4), (13, 3), (14, 2), (10, 4), (11, 3), (12, 2)):
        px(im, x, y, gold[3])
    px(im, 13, 4, gold[1])
    px(im, 9, 6, gold[2])
    px(im, 8, 6, (255, 246, 208, 255))  # sun knot
    px(im, 9, 7, (255, 246, 208, 255))
    return outline(im, lambda x, y: (40, 26, 10, 255))


def pactbreaker():
    blade = ramp((150, 120, 190), 6, 18)
    grip = ramp((50, 30, 60), 4, 8)
    gold = ramp((200, 160, 80), 4, 10)
    im = blank()
    # short crooked blade: bends once halfway
    for x, y in ((7, 8), (8, 7), (9, 6), (10, 6), (11, 5), (12, 4), (13, 3)):
        px(im, x, y, blade[3])
    for x, y in ((7, 7), (8, 6), (9, 5), (11, 4), (12, 3), (13, 2)):
        px(im, x, y, blade[5])
    for x, y in ((8, 8), (9, 7), (10, 7), (11, 6), (12, 5)):
        px(im, x, y, blade[1])
    px(im, 14, 2, blade[5])
    for x, y in ((5, 8), (6, 9), (7, 10)):  # guard
        px(im, x, y, gold[2])
    for x, y in ((5, 10), (4, 11), (3, 12)):
        px(im, x, y, grip[2])
    px(im, 2, 13, gold[3])
    px(im, 10, 5, (255, 120, 220, 255))  # broken-chain glint
    return outline(im, lambda x, y: (18, 10, 24, 255))


def volley_crown():
    gold = ramp((214, 170, 74), 6, 14)
    steel = ramp((150, 160, 180), 5, 10)
    im = blank()
    for x in range(2, 14):  # band
        px(im, x, 10, gold[4] if x < 8 else gold[3])
        px(im, x, 11, gold[2])
        px(im, x, 12, gold[1])
    # five tines shaped like little bolts pointing up
    for x in (2, 5, 8, 11, 13):
        for y in range(6, 10):
            px(im, x, y, steel[3] if x < 8 else steel[2])
        px(im, x, 5, steel[4])
        px(im, x, 4, (180, 230, 255, 255))
    for x in (3, 9):
        px(im, x, 11, (120, 220, 255, 255))  # inset gems
    return outline(im, lambda x, y: (30, 22, 10, 255))


ITEMS = {"lakelight": lakelight, "thornwake": thornwake, "stormspire": stormspire, "dawnlance": dawnlance,
         "pactbreaker": pactbreaker, "volley_crown": volley_crown}

if __name__ == "__main__":
    for name, draw in ITEMS.items():
        save(draw(), TEX / f"{name}.png")
        parent = "minecraft:item/generated" if name == "volley_crown" else "minecraft:item/handheld"
        model = {"parent": parent, "textures": {"layer0": f"projectzero:item/{name}"}}
        (MODELS / f"{name}.json").write_text(json.dumps(model, indent=2) + "\n")
        print(name)
