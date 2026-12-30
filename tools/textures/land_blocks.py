"""Land and builders (DESIGN-DOCUMENT §16e): the plot stake with its ribbon and sale board, the builder's crate and
the schematic's icon. Run from the repo root (then items_3d.py for the schematic in the hand):

    python tools/textures/land_blocks.py
"""
from __future__ import annotations

import json
import random
from pathlib import Path

from PIL import Image

from pz_art import ramp, save

ASSETS = Path("src/main/resources/assets/projectzero")
TEX = ASSETS / "textures"

STAKE = ramp((186, 146, 92), 7, 12)        # fresh-split pine
RED = ramp((196, 52, 44), 6, 10)
BLUE = ramp((58, 112, 190), 6, 10)
PAINT = ramp((232, 224, 200), 6, 8)        # whitewashed board
CRATE = ramp((158, 116, 70), 7, 14)
IRON = ramp((92, 98, 108), 6, 8)
PLAN = ramp((44, 92, 152), 6, 10)          # the drawing's blue paper


def rgba(c):
    return tuple(c[:3]) + (255,)


def img():
    return Image.new("RGBA", (16, 16), (0, 0, 0, 0))


def stake():
    """Split pine: long bright splinter lines, a hammered pale top and earth on the point."""
    rng = random.Random(5)
    im = img()
    p = im.load()
    tones = [rng.choice((2, 3, 4, 4, 5)) for _ in range(16)]
    for x in range(16):
        for y in range(16):
            t = tones[x] + (1 if (y + x * 5) % 11 == 0 else 0) - (1 if rng.random() < 0.08 else 0)
            if y < 2:
                t = 6 - (x + y) % 2
            if y > 12:
                t = max(0, t - (y - 11))
            p[x, y] = rgba(STAKE[max(0, min(6, t))])
    return im


def ribbon(r, seed):
    """Cloth ribbon: a woven twill with a light selvedge and folds."""
    rng = random.Random(seed)
    im = img()
    p = im.load()
    for x in range(16):
        fold = (x // 3 + seed) % 3
        for y in range(16):
            t = 2 + fold - (1 if (x + y) % 4 == 0 else 0) + (1 if rng.random() < 0.06 else 0)
            if y % 8 == 0:
                t = 5
            if y % 8 == 7:
                t = 1
            p[x, y] = rgba(r[max(0, min(5, t))])
    return im


def board():
    """Whitewashed sale board: worn edges, a little painted house, a price line and a red seal."""
    rng = random.Random(9)
    im = img()
    p = im.load()
    for x in range(16):
        for y in range(16):
            t = 4 if rng.random() > 0.2 else 3
            if y in (5, 10):
                t = 2                                        # the gaps between three planks
            if x in (0, 15) or y in (0, 15):
                t = 1
            p[x, y] = rgba(PAINT[t])
    for x, y in ((1, 1), (14, 14), (13, 1), (2, 13)):
        p[x, y] = rgba(STAKE[4])                             # paint worn off
    ink, roof = (62, 48, 40, 255), rgba(RED[3])
    for i in range(4):                                       # roof
        for x in range(4 - i, 5 + i):
            p[x + 1, 2 + i] = roof if i else ink
    for x in range(3, 9):
        for y in range(6, 10):
            p[x, y] = ink if x in (3, 8) or y == 9 else rgba(PAINT[5])
    p[5, 8] = p[5, 7] = p[6, 7] = p[6, 8] = rgba(STAKE[2])   # door
    for x in range(10, 14):                                  # what it says
        p[x, 3] = p[x, 7] = ink
    for x in range(3, 11):
        if x % 4 != 2:
            p[x, 12] = ink
    for x, y in ((12, 11), (13, 11), (12, 12), (13, 12)):
        p[x, y] = rgba(RED[4 if x == 12 else 2])
    return im


def crate(top):
    """Builder's crate: rough boards in an iron-cornered frame; from above an open lid with timber, bricks and rope."""
    rng = random.Random(21 + top)
    im = img()
    p = im.load()
    for y in range(16):
        plank = y // 4
        for x in range(16):
            t = 3 + (plank % 2) + (1 if (x * 3 + plank * 7) % 13 == 0 else 0) - (1 if rng.random() < 0.12 else 0)
            if y % 4 == 3:
                t = 1
            p[x, y] = rgba(CRATE[t])
    for i in range(16):                                      # frame
        for j in (0, 1, 14, 15):
            for a, b in ((i, j), (j, i)):
                p[a, b] = rgba(CRATE[5 if j in (1, 14) else 2])
    for a in (0, 1, 2, 13, 14, 15):                          # iron corners with a rivet
        for b in (0, 1, 2, 13, 14, 15):
            if (a in (0, 15) or b in (0, 15)) or (a in (1, 14) and b in (1, 14)):
                p[a, b] = rgba(IRON[2 if (a + b) % 3 else 4])
    if top:
        for y in range(3, 13):
            for x in range(3, 13):
                if x < 7:
                    c = STAKE[3 + (x % 2)] if y % 5 else STAKE[1]          # planks on end
                elif y < 8:
                    c = RED[2 + ((x + (y // 2) * 2) % 4 == 0)] if y % 2 else PAINT[2]   # bricks
                else:
                    c = PAINT[4 - (x + y) % 3]                             # coil of rope
                p[x, y] = rgba(c)
        for i in range(3, 13):
            p[i, 3] = rgba(CRATE[0])
            p[3, i] = rgba(CRATE[0])
    else:
        for x, y in ((6, 5), (7, 5), (8, 5), (9, 5), (5, 6), (10, 6), (5, 7), (10, 7), (6, 9), (7, 9), (8, 9), (9, 9), (7, 7), (8, 7)):
            p[x, y] = rgba(PLAN[1])                          # the builder's stencil: a gable over a wall
    return im


def schematic_icon():
    """A half-unrolled blue drawing of a house with a wooden rule across it."""
    im = img()
    p = im.load()
    for y in range(2, 14):
        for x in range(2, 14):
            p[x, y] = rgba(PLAN[3 if (x + y) % 5 else 2])
    for y in range(1, 15):                                   # rolled ends
        for x, t in ((1, 1), (2, 4), (13, 5), (14, 1)):
            p[x, y] = rgba(PAINT[t])
    line = rgba(PAINT[5])
    for x, y in ((7, 3), (8, 3), (6, 4), (9, 4), (5, 5), (10, 5), (4, 6), (11, 6)):
        p[x, y] = line
    for y in range(7, 11):
        p[4, y] = p[11, y] = line
    for x in range(4, 12):
        p[x, 10] = line
    for y in (8, 9):
        p[7, y] = p[8, y] = line
    p[5, 7] = p[10, 7] = rgba(PLAN[5])
    for x in range(3, 13):
        p[x, 12] = rgba(STAKE[5 if x % 3 else 1])            # the rule
    return im


def write(path, data):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(data, indent=2) + "\n", encoding="utf-8", newline="\n")


def box(a, b, tex, faces="north south east west up down", uv=None, rot=None):
    e = {"from": a, "to": b, "faces": {f: {"texture": f"#{tex}", **({"uv": uv} if uv else {})} for f in faces.split()}}
    if rot:
        e["rotation"] = rot
    return e


def models():
    post = [box([7, 0, 7], [9, 14, 9], "stake"), box([7.5, 14, 7.5], [8.5, 15, 8.5], "stake")]
    tie = [box([6.6, 11, 6.6], [9.4, 13, 9.4], "ribbon"), box([9.4, 10, 7.8], [12.4, 12.6, 8.2], "ribbon"),
           box([6.8, 7.4, 6.2], [7.8, 11, 6.6], "ribbon"), box([12.4, 9.2, 7.6], [13.4, 11.8, 8], "ribbon")]
    base = "projectzero:block/"
    for sold in ("sale", "sold"):
        tex = {"stake": base + "plot_stake", "ribbon": base + f"plot_ribbon_{sold}", "particle": base + "plot_stake"}
        write(ASSETS / f"models/block/plot_stake_{sold}.json", {"credit": "Project Zero, our own design", "textures": tex, "elements": post + tie})
    sign = [box([2, 6, 7.4], [14, 15, 8.6], "stake"), box([2, 6, 7.2], [14, 15, 7.4], "board", "north", [0, 0, 16, 16]),
            box([2, 6, 8.6], [14, 15, 8.8], "board", "south", [0, 0, 16, 16]), box([3.4, 0, 7], [5, 15.6, 9], "stake"), box([11, 0, 7], [12.6, 15.6, 9], "stake"),
            box([3, 13, 6.6], [5.4, 14.4, 9.4], "ribbon"), box([10.6, 13, 6.6], [13, 14.4, 9.4], "ribbon")]
    write(ASSETS / "models/block/plot_board.json", {"credit": "Project Zero, our own design", "textures": {
        "stake": base + "plot_stake", "board": base + "plot_board", "ribbon": base + "plot_ribbon_sale", "particle": base + "plot_stake"}, "elements": sign})
    write(ASSETS / "blockstates/plot_stake.json", {"variants": {
        "board=false,sold=false": {"model": base + "plot_stake_sale"}, "board=false,sold=true": {"model": base + "plot_stake_sold"},
        "board=true,sold=false": {"model": base + "plot_board"}, "board=true,sold=true": {"model": base + "plot_stake_sold"}}})
    write(ASSETS / "models/item/plot_stake.json", {"parent": base + "plot_board", "display": {
        "gui": {"rotation": [20, -30, 0], "scale": [0.95, 0.95, 0.95]}, "ground": {"translation": [0, 3, 0], "scale": [0.4, 0.4, 0.4]},
        "fixed": {"scale": [0.8, 0.8, 0.8]},
        "thirdperson_righthand": {"rotation": [60, 0, 0], "translation": [0, 2.5, 1], "scale": [0.45, 0.45, 0.45]},
        "firstperson_righthand": {"rotation": [0, 30, 0], "translation": [0, 2, 0], "scale": [0.5, 0.5, 0.5]}}})

    s, t = "side", "top"
    crate_parts = [box([1, 0, 1], [15, 11, 15], s), {"from": [1, 11, 1], "to": [15, 11.02, 15], "faces": {"up": {"texture": "#top", "uv": [0, 0, 16, 16]}}},
                   # what sticks out of it: boards, a stack of bricks, the rolled plan
                   box([2.5, 10, 3], [4, 14, 12], "timber"), box([4.4, 10, 2.6], [6, 13, 12.6], "timber"),
                   box([8, 11, 3], [13, 12.6, 6.4], "brick"), box([8.6, 12.6, 3.4], [12, 14, 6], "brick"),
                   box([8, 11, 9], [14, 12.6, 10.6], "plan"), box([7.6, 11.2, 9.2], [14.4, 12.4, 10.4], "paper")]
    write(ASSETS / "models/block/builders_crate.json", {"credit": "Project Zero, our own design", "parent": "minecraft:block/block", "textures": {
        s: base + "builders_crate_side", t: base + "builders_crate_top", "timber": base + "plot_stake", "brick": "minecraft:block/bricks",
        "plan": "projectzero:block/plot_ribbon_sold", "paper": "minecraft:block/calcite", "particle": base + "builders_crate_side"}, "elements": crate_parts})
    write(ASSETS / "blockstates/builders_crate.json", {"variants": {f"facing={d}": {"model": base + "builders_crate", **({"y": y} if y else {})}
                                                                       for d, y in (("north", 0), ("east", 90), ("south", 180), ("west", 270))}})
    write(ASSETS / "models/item/builders_crate.json", {"parent": base + "builders_crate"})
    p = ASSETS / "models/item/building_schematic.json"
    if not p.exists():                                       # items_3d.py turns this into the detailed model
        write(p, {"parent": "minecraft:item/generated", "textures": {"layer0": "projectzero:item/building_schematic"}})


def main():
    for n, im in (("plot_stake", stake()), ("plot_ribbon_sale", ribbon(RED, 1)), ("plot_ribbon_sold", ribbon(BLUE, 2)), ("plot_board", board()),
                  ("builders_crate_side", crate(False)), ("builders_crate_top", crate(True))):
        save(im, TEX / f"block/{n}.png")
    save(schematic_icon(), TEX / "item/building_schematic.png")
    models()


if __name__ == "__main__":
    main()
