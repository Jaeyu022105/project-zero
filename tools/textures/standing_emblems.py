"""Faction emblems for the Standing window and icons for the sixth stats of the Grandmaster paths.

Run from the repo root:  python tools/textures/standing_emblems.py [preview.png]

textures/gui/factions/<faction>.png   26x26, a shield of the faction's own shape with its charge
textures/gui/stats/<stat>.png         9x9, next to the sixth stat in the Status window

The charges are drawn by hand below: L light, M middle, D dark, A accent, B bright accent, '.' the shield.
"""
from __future__ import annotations

import math
import sys
from pathlib import Path

from PIL import Image

OUT = Path("src/main/resources/assets/projectzero/textures/gui")

# faction: (shield shape, field, rim, light, middle, dark, accent, bright accent, charge)
FACTIONS = {
    "hanging_mist": ("disc", (44, 58, 66), (150, 170, 172), (232, 238, 236), (134, 156, 158), (78, 98, 104), (190, 62, 54), (236, 120, 96), """
................
...........AA...
......L...ABBA..
.....LLD..ABBA..
.....LMD...AA...
....LLMDD.......
....LMMMD..L....
...LLMMDDDLLD...
...LMMMMDLLMDD..
..LLMMDMLLMMMD..
LLLLLL..LMMMMDD.
...LLLLLLLLL....
................
.....LLLLLLLLLL.
..LLLLL....LLL..
................"""),
    "association": ("heater", (34, 52, 92), (214, 178, 92), (240, 244, 250), (164, 178, 204), (96, 112, 146), (214, 164, 62), (252, 220, 130), """
.......LD.......
....AAALDAAA....
...AB..LD..BA...
..AB...LD...BA..
..A....LD....A..
.AB....LD....BA.
.A.....LD.....A.
.A.....LD.....A.
.A.....LD.....A.
.A.....LD.....A.
.A...AABBAA...A.
.A...A.MD.A...A.
.AB....MD....BA.
..AAA..MD..AAA..
.......BA.......
................"""),
    "frontier_towns": ("banner", (118, 66, 40), (92, 70, 48), (246, 226, 178), (206, 164, 104), (92, 56, 34), (228, 160, 52), (255, 218, 112), """
.......BB.......
..A....BB....A..
...A..BBBB..A...
.....BBBBBB.....
.AA..ABBBBA..AA.
.......DD.......
......DLLD......
.....DLLLLD.....
....DLLLLLLD....
...DDDDDDDDDD...
...LLLLLLLLLL...
L..LMMLDDLMML..L
MLMLMMLDDLMMLMLM
MMMLLLLDDLLLLMMM
MDMMMMMDDMMMMMDM
................"""),
    "elves": ("leaf", (30, 70, 50), (206, 218, 210), (238, 242, 226), (196, 206, 190), (120, 140, 122), (126, 190, 96), (196, 232, 140), """
.......BA.......
....BABBAABA....
...BBAABBAABA...
..BAABBAABBAAA..
..ABBAAABAAABA..
.BAAABA.LABBAAA.
.AAA.LA.M.LBAAA.
..A...LLM.LM.A..
.......LMLM.....
.......LMD......
.......LMD......
......LLMD......
.....LL.MMD.....
...LLL..M.DDD...
......L..D......
................"""),
    "dwarves": ("hex", (62, 46, 42), (186, 122, 62), (232, 226, 214), (150, 146, 146), (92, 88, 92), (226, 106, 34), (255, 196, 84), """
.....LLLLLL.....
....LMMMMMMD....
....LMMMMMMD....
....DDDMMDDD....
......LMMD......
.......AA.......
....B..AA..B....
.......AA.......
..B.........B...
.LLLLLLLLLLLLLL.
..MMMMMMMMMMMD..
....MMMMMMMDD...
......LMMD......
.....LMMMMD.....
...LLMMMMMMDD...
................"""),
    "lantern_wardens": ("kite", (38, 34, 58), (196, 172, 110), (228, 218, 190), (150, 132, 96), (84, 72, 58), (246, 172, 56), (255, 240, 170), """
.......LM.......
......L..M......
......L..M......
.....LMMMMD.....
....LMMMMMMD....
.....LAAAAD.....
A...LAABBAAD...A
.A..LABBBBAD..A.
....LABBBBAD....
AA..LABBBBAD..AA
....LAABBAAD....
.A...LAAAAD...A.
A...LMMMMMMD...A
.....LMMMMD.....
.......MD.......
................"""),
    "ashen_hand": ("torn", (70, 22, 26), (96, 90, 90), (206, 200, 194), (150, 142, 138), (92, 84, 82), (222, 78, 36), (255, 170, 80), """
.....L..LD......
.....LD.LD.L....
..L..LD.LD.LD...
..LD.LD.LD.LD...
..LD.LD.LD.LD...
..LDDLDDLDDLD...
..LMMMMMMMMMD...
..LMMMMMMMMMD.LD
..LMMMAAMMMMDLMD
..LMMAABAMMMMMD.
..LMMABBAMMMMD..
...LMMAAMMMMD...
...LMMMMMMMD....
....LMMMMMD.....
....DMMMMDD.....
.....D.D.D......"""),
}

STATS = {
    "martial_sum": {"L": (244, 226, 160), "M": (206, 156, 62), "D": (112, 74, 30), "map": """
...LLL...
..LMLMM..
.LMLMLMD.
.LMLMLMD.
LMMMMMMD.
LMLLLLMD.
.MMMMMMD.
..MMMMD..
..DDDDD.."""},
    "spirit_affinity": {"L": (220, 250, 190), "M": (118, 194, 106), "D": (52, 112, 66), "map": """
.......LL
....LLLML
..LLMMLMD
.LMMMLMMD
.LMMLMMD.
LMMLMMMD.
LMLMMDD..
.LDDD....
LD......."""},
    "anvil_heart": {"L": (255, 206, 120), "M": (224, 98, 40), "D": (112, 44, 32), "map": """
.LL...LL.
LMMM.LMMD
LMLMMMMMD
LMMMMMMMD
.LMMMMMD.
..DDDDD..
...LMD...
..LMMMD..
.LLMMMDD."""},
}


def inside(shape, x, y):
    """Whether a point of the 26x26 square lies on the shield. (0, 0) is the middle."""
    ax = abs(x)
    if shape == "disc":
        return x * x + y * y <= 12.6 ** 2
    if shape == "heater":
        return -12 <= y and ax <= (12 if y < 1 else 12 * math.sqrt(max(0, 1 - ((y - 1) / 12) ** 2)))
    if shape == "banner":
        return ax <= 12 and -12.6 <= y <= 12.6 - (ax < 4) * (4 - ax) * 0.8
    if shape == "leaf":
        return ax <= 12.6 * math.sin(math.pi * min(1, max(0, (y + 14.5) / 27.5)) ** 0.85) ** 0.6
    if shape == "hex":
        return ax <= 12.6 and ax * 0.5 + abs(y) <= 12.9
    if shape == "kite":
        return ax <= (min(12.4, (y + 13) * 3.4) if y < 2 else 12.4 * (1 - (y - 2) / 11.4) ** 0.55 if y < 13.3 else 0)
    return ax <= 12 and -12 + (int(x + 13) * 7 % 3) * 0.8 <= y <= 12.5 - (int(x + 13) * 5 % 4)  # torn cloth


def emblem(shape, field, rim, light, mid, dark, accent, bright, charge):
    im = Image.new("RGBA", (26, 26), (0, 0, 0, 0))
    on = lambda x, y: 0 <= x < 26 and 0 <= y < 26 and inside(shape, x - 12.5, y - 12.5)
    tint = lambda c, f: tuple(max(0, min(255, round(v * f))) for v in c[:3]) + (255,)
    for y in range(26):
        for x in range(26):
            if not on(x, y):
                continue
            if not all(on(x + i, y + j) for i, j in ((1, 0), (-1, 0), (0, 1), (0, -1))):
                c = tint(rim, 1.22 if x + y < 22 else 0.72 if x + y > 30 else 1)
            elif not all(on(x + i, y + j) for i in (-2, 0, 2) for j in (-2, 0, 2)):
                c = tint(field, 0.55)
            else:
                c = tint(field, 1.22 - 0.02 * (x + y) + (0.06 if (x // 2 + y // 2) % 2 else 0))
            im.putpixel((x, y), c)
    key = {"L": light, "M": mid, "D": dark, "A": accent, "B": bright}
    rows = charge.strip("\n").split("\n")
    for shadow in (True, False):
        for j, row in enumerate(rows):
            assert len(row) == 16, (charge, j)
            for i, ch in enumerate(row):
                if ch == ".":
                    continue
                x, y = i + 5 + shadow, j + 5 + shadow
                if on(x, y):
                    im.putpixel((x, y), tint(field, 0.45) if shadow else (*key[ch], 255))
    return im


def stat(art):
    im = Image.new("RGBA", (9, 9), (0, 0, 0, 0))
    for y, row in enumerate(art["map"].strip("\n").split("\n")):
        assert len(row) == 9, row
        for x, ch in enumerate(row):
            if ch != ".":
                im.putpixel((x, y), (*art[ch], 255))
    return im


def main():
    made = []
    for folder, items in (("factions", {k: emblem(*v) for k, v in FACTIONS.items()}), ("stats", {k: stat(v) for k, v in STATS.items()})):
        (OUT / folder).mkdir(parents=True, exist_ok=True)
        for name, im in items.items():
            im.save(OUT / folder / f"{name}.png")
            made.append(im)
    if len(sys.argv) > 1:
        sheet = Image.new("RGBA", (28 * 5 * 8, 28 * 2 * 8), (10, 22, 38, 255))
        for i, im in enumerate(made):
            big = im.resize((im.width * 8, im.height * 8), 0)
            sheet.alpha_composite(big, (i % 5 * 224 + 8, i // 5 * 224 + 8))
        sheet.save(sys.argv[1])


if __name__ == "__main__":
    main()
