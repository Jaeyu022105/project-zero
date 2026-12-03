"""Draw the Hunter Association reception counter and write its block model and blockstate.

The counter is a north-facing model (front panel at low z) rotated by the blockstate's facing:
a polished top, a paneled front with the Association crest, side panels, an open staff side with a
shelf, and a ledger and a cyan registration crystal on top. It does not fill the block.

Run from the repo root:  python tools/textures/association_desk.py
"""
from __future__ import annotations

import json
from pathlib import Path

from PIL import Image

from pz_art import ramp, save

ASSETS = Path("src/main/resources/assets/projectzero")
TEX = ASSETS / "textures" / "block"

WOOD = ramp((112, 58, 42), 7, 16)        # dark mahogany, the Association's formal wood
TOP = ramp((132, 76, 50), 7, 18)         # polished top, a little warmer
BRASS = ramp((190, 146, 70), 5, 16)
CYAN = [(20, 86, 120, 255), (34, 150, 200, 255), (63, 208, 255, 255), (180, 242, 255, 255)]


def blank(color=(0, 0, 0, 0)):
    return Image.new("RGBA", (16, 16), color)


def frame_panel(crest: bool):
    """A raised-frame panel; the front adds the crest. Rows 3..15 are what the 13px panel shows."""
    im = blank(WOOD[3])
    px = im.load()
    for y in range(16):
        for x in range(16):
            if y >= 15:
                px[x, y] = WOOD[0]                               # kick shadow at the floor
            elif x in (0, 1, 14, 15) or y in (3, 4, 13, 14):
                lit = x in (0, 1) or y in (3, 4)
                px[x, y] = WOOD[5] if lit else WOOD[2]           # raised frame
            elif x == 2 or y == 5:
                px[x, y] = WOOD[1]                               # inner bevel, in shadow
            elif x == 13 or y == 12:
                px[x, y] = WOOD[4]                               # inner bevel, catching light
            else:
                # recessed field with two long grain streaks
                px[x, y] = WOOD[2] if (x + 3 * y) % 13 == 0 or (x, y) in ((5, 9), (6, 9), (10, 7)) else WOOD[3]
    for y in range(3):
        for x in range(16):
            px[x, y] = BRASS[3] if y == 0 else WOOD[4]
    if crest:
        # Association crest: a brass-rimmed diamond with a cyan core, centered in the field.
        cx, cy = 7.5, 8.5
        for y in range(5, 13):
            for x in range(3, 13):
                d = abs(x - cx) + abs(y - cy)
                if d <= 1.0:
                    px[x, y] = CYAN[3]
                elif d <= 2.0:
                    px[x, y] = CYAN[2] if x + y < 16 else CYAN[1]
                elif d <= 3.0:
                    px[x, y] = BRASS[4] if x + y < 16 else BRASS[2]
        for x in (4, 11):
            px[x, 8] = BRASS[1]
            px[x, 9] = BRASS[1]
    return im


def top():
    """Polished boards running along the counter, a brass nosing and a cyan inlay at the front."""
    im = blank()
    px = im.load()
    seams = {6, 11}
    for y in range(16):
        for x in range(16):
            if y == 0:
                px[x, y] = BRASS[3] if x % 5 else BRASS[4]
            elif y == 2:
                px[x, y] = CYAN[1] if 2 <= x <= 13 else TOP[3]
            elif y in seams:
                px[x, y] = TOP[1]
            else:
                board = 0 if y < 6 else 1 if y < 11 else 2
                c = (4, 3, 4)[board]
                if (x * 5 + y * 3 + board * 7) % 17 == 0:
                    c -= 1
                if y == 1 or y in (7, 12):
                    c += 1  # the near edge of each board catches the light
                px[x, y] = TOP[min(c, 6)]
    return im


def inner():
    """The staff side: plain vertical boards, unfinished and darker than the front."""
    im = blank()
    px = im.load()
    rough = ramp((92, 56, 40), 5, 12)
    for y in range(16):
        for x in range(16):
            if x in (4, 9, 13):
                px[x, y] = rough[0]
            else:
                px[x, y] = rough[2 if (x // 5 + y // 7) % 2 else 1]
                if (x * 3 + y) % 11 == 0:
                    px[x, y] = rough[3]
    return im


def props():
    """Ledger (top-left 8x8) and registration crystal with its brass stand (right half)."""
    im = blank()
    px = im.load()
    cover = ramp((44, 72, 96), 5, 10)
    for y in range(8):
        for x in range(8):
            if y in (0, 7) or x in (0, 7):
                px[x, y] = cover[1]
            elif x == 1 and 1 <= y <= 6:
                px[x, y] = cover[3]
            else:
                px[x, y] = (226, 214, 186, 255) if y % 2 else (204, 190, 160, 255)  # pages
    for y in range(8, 16):  # ledger spine/edge strip
        for x in range(8):
            px[x, y] = cover[2] if y < 12 else (210, 196, 166, 255)
    for y in range(16):  # crystal: bright core column, darker rim
        for x in range(8, 12):
            px[x, y] = CYAN[3] if x == 9 and y < 10 else CYAN[2] if x in (9, 10) else CYAN[1]
        for x in range(12, 16):
            px[x, y] = BRASS[3] if y < 2 else BRASS[2] if y < 8 else BRASS[1]
    return im


def face(tex, uv):
    return {"texture": tex, "uv": uv}


def model():
    els = [
        # counter top
        {"from": [0, 13, 0], "to": [16, 15, 16], "faces": {
            "up": face("#top", [0, 0, 16, 16]), "down": face("#inner", [0, 0, 16, 16]),
            "north": face("#top", [0, 0, 16, 2]), "south": face("#top", [0, 14, 16, 16]),
            "east": face("#top", [0, 0, 16, 2], ), "west": face("#top", [0, 0, 16, 2])}},
        # front panel (the side hunters stand at)
        {"from": [1, 0, 1], "to": [15, 13, 3], "faces": {
            "north": face("#front", [1, 3, 15, 16]), "south": face("#inner", [1, 3, 15, 16]),
            "east": face("#side", [0, 3, 2, 16]), "west": face("#side", [14, 3, 16, 16]),
            "down": face("#inner", [1, 1, 15, 3])}},
        # side panels
        {"from": [1, 0, 3], "to": [3, 13, 15], "faces": {
            "west": face("#side", [3, 3, 15, 16]), "east": face("#inner", [3, 3, 15, 16]),
            "south": face("#side", [0, 3, 2, 16]), "down": face("#inner", [1, 3, 3, 15])}},
        {"from": [13, 0, 3], "to": [15, 13, 15], "faces": {
            "east": face("#side", [1, 3, 13, 16]), "west": face("#inner", [1, 3, 13, 16]),
            "south": face("#side", [14, 3, 16, 16]), "down": face("#inner", [13, 3, 15, 15])}},
        # staff shelf
        {"from": [3, 6, 3], "to": [13, 7, 14], "faces": {
            "up": face("#inner", [3, 3, 13, 14]), "down": face("#inner", [3, 2, 13, 13]),
            "south": face("#inner", [3, 0, 13, 1])}},
        # ledger, open toward the hunter
        {"from": [3, 15, 4], "to": [7, 15.75, 8], "rotation": {"angle": -22.5, "axis": "y", "origin": [5, 15, 6]},
         "faces": {"up": face("#props", [0, 0, 8, 8]), "north": face("#props", [0, 8, 8, 10]),
                   "south": face("#props", [0, 12, 8, 14]), "east": face("#props", [0, 12, 8, 14]),
                   "west": face("#props", [0, 8, 8, 10])}},
        # crystal stand and the registration crystal
        {"from": [10, 15, 9], "to": [13, 16, 12], "faces": {
            "up": face("#props", [12, 0, 15, 3]), "north": face("#props", [12, 2, 15, 3]),
            "south": face("#props", [12, 2, 15, 3]), "east": face("#props", [12, 2, 15, 3]),
            "west": face("#props", [12, 2, 15, 3])}},
        {"from": [10.5, 16, 9.5], "to": [12.5, 19, 11.5], "rotation": {"angle": 45, "axis": "y", "origin": [11.5, 16, 10.5]},
         "shade": False,
         "faces": {d: face("#props", [8, 0, 12, 12]) for d in ("north", "south", "east", "west")}
         | {"up": face("#props", [8, 0, 12, 4])}},
    ]
    return {
        "credit": "Project Zero, generated by tools/textures/association_desk.py",
        "parent": "minecraft:block/block",
        "textures": {"particle": "projectzero:block/association_desk_top",
                     "front": "projectzero:block/association_desk",
                     "side": "projectzero:block/association_desk_side",
                     "top": "projectzero:block/association_desk_top",
                     "inner": "projectzero:block/association_desk_inner",
                     "props": "projectzero:block/association_desk_props"},
        "elements": els,
    }


def main():
    save(frame_panel(crest=True), TEX / "association_desk.png")
    save(frame_panel(crest=False), TEX / "association_desk_side.png")
    save(top(), TEX / "association_desk_top.png")
    save(inner(), TEX / "association_desk_inner.png")
    save(props(), TEX / "association_desk_props.png")
    (ASSETS / "models/block/association_desk.json").write_text(json.dumps(model(), indent=1) + "\n")
    rot = {"north": 0, "east": 90, "south": 180, "west": 270}
    state = {"variants": {f"facing={d}": ({"model": "projectzero:block/association_desk", "y": r} if r else
                                          {"model": "projectzero:block/association_desk"}) for d, r in rot.items()}}
    (ASSETS / "blockstates/association_desk.json").write_text(json.dumps(state, indent=2) + "\n")


if __name__ == "__main__":
    main()
