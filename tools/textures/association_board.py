"""Draw the Association bounty board, its notices, the ranking board, bounty slips and the charter.

Run from the repo root:  python tools/textures/association_board.py
Writes textures and the bounty/ranking board block models (north-facing, mounted on the south side).
"""
from __future__ import annotations

import json
from pathlib import Path

from PIL import Image

from pz_art import save

TEX = Path("src/main/resources/assets/projectzero/textures")
MODELS = Path("src/main/resources/assets/projectzero/models")


def hexc(h, a=255):
    h = h.lstrip("#")
    return (int(h[0:2], 16), int(h[2:4], 16), int(h[4:6], 16), a)


CLEAR = (0, 0, 0, 0)
FRAME = [hexc("241811"), hexc("33231a"), hexc("472f21"), hexc("5d3f2b"), hexc("74523a")]
CORK = [hexc("7a5230"), hexc("926539"), hexc("a87745"), hexc("bd8d58"), hexc("6a4529")]
PAPER = [hexc("b9a98a"), hexc("d8caa8"), hexc("ece2c6"), hexc("f7f0dc")]
INK = [hexc("2d2a33"), hexc("4a4552"), hexc("7a7280")]
RED = [hexc("6e1a1c"), hexc("a3282b"), hexc("d24a45")]
CYAN = [hexc("1d6f91"), hexc("2aa6d4"), hexc("3fd0ff"), hexc("b8f3ff")]
GOLD = [hexc("7a5420"), hexc("b8862f"), hexc("e2b85a"), hexc("f6dc8e")]
SLATE = [hexc("121a24"), hexc("1b2633"), hexc("253445"), hexc("33475c")]


def canvas():
    im = Image.new("RGBA", (16, 16), CLEAR)
    return im, im.load()


# ---------------------------------------------------------------- bounty board

def board_wood():
    """Frame rails: dark stained boards, vertical grain with two knots and a lit top-left edge."""
    im, px = canvas()
    for y in range(16):
        for x in range(16):
            band = (x // 4) % 2
            c = FRAME[2] if band == 0 else FRAME[1]
            if x % 4 == 3:
                c = FRAME[0]                                  # board seams
            if (x * 7 + y * 3) % 11 == 0 and x % 4 != 3:
                c = FRAME[3]                                  # grain streaks
            px[x, y] = c
    for x, y in ((1, 5), (9, 11)):                            # knots
        px[x, y] = FRAME[0]
        px[x + 1, y] = FRAME[1]
        px[x, y + 1] = FRAME[3]
    for i in range(16):
        px[i, 0] = FRAME[4] if i % 4 != 3 else FRAME[3]
    return im


def board_cork():
    """Pin board: warm cork in soft clusters, old pin holes, darker toward the bottom-right."""
    im, px = canvas()
    for y in range(16):
        for x in range(16):
            v = ((x * 13 + y * 7) % 9 + (x // 3 + y // 2) % 3) / 11
            c = CORK[2] if v < 0.45 else CORK[1] if v < 0.8 else CORK[3]
            if x + y > 22:
                c = CORK[1] if c == CORK[2] else CORK[0]
            px[x, y] = c
    for x, y in ((3, 4), (12, 2), (7, 9), (2, 13), (13, 12), (9, 6)):
        px[x, y] = CORK[4]                                    # pin holes from old notices
    return im


NOTICE_AT = [(1, 1), (9, 1), (1, 9), (9, 9)]                  # 6x6 notices in the atlas
PIN_COLORS = [RED, CYAN, GOLD, hexc("4f9a52")]


def notices():
    """Atlas of four different 6x6 notices plus their pin pixels (one above each notice)."""
    im, px = canvas()
    for i, (ox, oy) in enumerate(NOTICE_AT):
        for y in range(6):
            for x in range(6):
                px[ox + x, oy + y] = PAPER[2] if (x + y) < 7 else PAPER[1]
        px[ox + 5, oy + 5] = PAPER[0]                         # curled corner
        px[ox, oy] = PAPER[3]
        if i == 0:      # hunt: wanted head silhouette and a reward line
            for x, y in ((2, 1), (3, 1), (1, 2), (2, 2), (3, 2), (4, 2)):
                px[ox + x, oy + y] = INK[1]
            px[ox + 3, oy + 1] = RED[1]
            for x in range(1, 5):
                px[ox + x, oy + 4] = INK[2]
            px[ox + 4, oy + 4] = GOLD[1]
        elif i == 1:    # gate: a rank-colored ring and two lines
            for x, y in ((2, 1), (3, 1), (1, 2), (4, 2), (2, 3), (3, 3)):
                px[ox + x, oy + y] = CYAN[1]
            px[ox + 2, oy + 2] = INK[0]
            px[ox + 3, oy + 2] = INK[0]
            for x in range(1, 5):
                px[ox + x, oy + 4] = INK[2]
        elif i == 2:    # delivery: crate sketch and a line
            for x in range(1, 4):
                px[ox + x, oy + 1] = INK[1]
                px[ox + x, oy + 3] = INK[1]
            px[ox + 1, oy + 2] = INK[1]
            px[ox + 3, oy + 2] = INK[1]
            px[ox + 2, oy + 2] = GOLD[0]
            for x in range(1, 5):
                px[ox + x, oy + 4] = INK[2]
        else:           # plain text bounty with a red rank mark
            for row in (1, 2, 3):
                for x in range(1, 5 if row != 2 else 4):
                    px[ox + x, oy + row] = INK[2]
            px[ox + 4, oy + 4] = RED[1]
            px[ox + 3, oy + 4] = RED[0]
        pin = PIN_COLORS[i]
        pin = pin[2] if isinstance(pin, list) else pin
        px[ox + 2, oy - 1] = pin
    return im


def ranking_board():
    """Slate honor board in a dark frame: gold header plaque, then gold, silver and bronze rows."""
    im, px = canvas()
    for y in range(16):
        for x in range(16):
            px[x, y] = SLATE[1] if (x + y) % 7 else SLATE[2]
    for i in range(16):
        px[i, 0] = FRAME[3]; px[0, i] = FRAME[3]
        px[i, 15] = FRAME[0]; px[15, i] = FRAME[0]
        px[i, 1] = FRAME[1] if 0 < i < 15 else px[i, 1]
    for x in range(3, 13):                                    # header plaque
        px[x, 2] = GOLD[2]; px[x, 3] = GOLD[1]
    px[3, 2] = GOLD[3]
    px[7, 2] = CYAN[2]; px[8, 2] = CYAN[2]; px[7, 3] = CYAN[1]; px[8, 3] = CYAN[1]   # crest
    rows = [(5, GOLD[2], 11), (7, hexc("c8d0da"), 10), (9, hexc("b07a4a"), 10), (11, SLATE[3], 9), (13, SLATE[3], 8)]
    for y, c, length in rows:
        px[2, y] = c                                          # place marker
        for x in range(4, 4 + length - 2):
            px[x, y] = hexc("aab6c4") if x < 4 + length - 5 else c
    px[13, 5] = GOLD[3]                                       # top hunter glint
    return im


# ---------------------------------------------------------------- items

def slip(stamped):
    """A notice pulled off the board: torn bottom, pin hole, text lines and a rank box."""
    im, px = canvas()
    x0, x1, y0, y1 = 3, 12, 1, 14
    for y in range(y0, y1 + 1):
        for x in range(x0, x1 + 1):
            torn = y == y1 and x % 3 == 1
            if torn:
                continue
            c = PAPER[2]
            if x == x0 or y == y0:
                c = PAPER[3]
            elif x == x1 or (y == y1 or (y == y1 - 1 and x % 3 == 1)):
                c = PAPER[0]
            elif x + y > 20:
                c = PAPER[1]
            px[x, y] = c
    px[7, 2] = CORK[4]                                        # pin hole
    px[8, 2] = PAPER[1]
    for x in range(5, 11):                                    # title line
        px[x, 4] = INK[0]
    for y, length in ((6, 5), (8, 6)):
        for x in range(5, 5 + length):
            px[x, y] = INK[2]
    px[5, 11] = INK[1]; px[6, 11] = INK[1]                    # rank box
    px[5, 12] = INK[1]; px[6, 12] = RED[1]
    for x in range(8, 11):                                    # reward line
        px[x, 11] = GOLD[1]
    if stamped:
        ring = [(8, 9), (9, 9), (10, 9), (7, 10), (11, 10), (7, 11), (11, 11), (7, 12), (11, 12),
                (8, 13), (9, 13), (10, 13)]
        for x, y in ring:
            px[x, y] = RED[1]
        px[9, 11] = CYAN[2]                                   # Association mark in the seal
        px[8, 11] = RED[0]; px[10, 11] = RED[0]; px[9, 10] = RED[2]; px[9, 12] = RED[0]
        px[8, 10] = RED[2]
        px[12, 12] = RED[0]                                   # ink bleeding off the edge
    return im


def charter():
    """The office charter: a rolled parchment tied with a cyan ribbon and a red wax seal."""
    im, px = canvas()
    for t in range(11):                                       # diagonal roll, lower-left to upper-right
        cx, cy = 2 + t, 13 - t
        for dx, dy, c in ((0, 0, PAPER[2]), (1, 0, PAPER[1]), (0, -1, PAPER[3]), (1, 1, PAPER[0]),
                          (-1, -1, PAPER[3]), (2, 1, PAPER[0])):
            x, y = cx + dx, cy + dy
            if 0 <= x < 16 and 0 <= y < 16:
                px[x, y] = c
    for x, y in ((1, 13), (1, 14), (2, 14), (2, 15)):        # wooden end knobs
        px[x, y] = FRAME[2]
    px[1, 13] = FRAME[3]
    for x, y in ((13, 2), (14, 2), (14, 1), (13, 1)):
        px[x, y] = FRAME[2]
    px[13, 1] = FRAME[4]
    for x, y in ((6, 9), (7, 9), (6, 10), (7, 8), (8, 8), (8, 9)):  # ribbon round the middle
        px[x, y] = CYAN[1]
    px[7, 8] = CYAN[2]; px[6, 9] = CYAN[3]
    px[8, 11] = CYAN[1]; px[9, 12] = CYAN[0]                  # ribbon tails
    px[5, 11] = CYAN[1]; px[4, 12] = CYAN[0]
    for x, y in ((8, 10), (9, 10), (9, 11)):                  # wax seal
        px[x, y] = RED[1]
    px[8, 10] = RED[2]
    return im


# ---------------------------------------------------------------- models

def cube(fr, to, faces, rotation=None):
    e = {"from": fr, "to": to, "faces": faces}
    if rotation:
        e["rotation"] = rotation
    return e


def all_faces(tex, uv=None, skip=()):
    out = {}
    for f in ("north", "south", "east", "west", "up", "down"):
        if f in skip:
            continue
        out[f] = {"texture": tex} if uv is None else {"texture": tex, "uv": uv}
    return out


def board_models():
    wood, cork = "#wood", "#cork"
    frame = {
        "parent": "minecraft:block/block",
        "textures": {"wood": "projectzero:block/bounty_board_wood",
                     "cork": "projectzero:block/bounty_board_cork",
                     "particle": "projectzero:block/bounty_board_wood"},
        "elements": [
            cube([1, 1, 15], [15, 15, 16], {"north": {"texture": cork}, "south": {"texture": wood}}),
            cube([0, 0, 14], [1, 16, 16], all_faces(wood)),
            cube([15, 0, 14], [16, 16, 16], all_faces(wood)),
            cube([1, 0, 14], [15, 1, 16], all_faces(wood)),
            cube([0, 15, 13.5], [16, 16.5, 16], all_faces(wood)),   # header rail with a small lip
        ],
    }
    save_json(MODELS / "block/bounty_board_frame.json", frame)
    # (x0, y0) of each notice on the board face, seen from the front; slot 0 is top-left.
    spots = [(8.5, 8.25), (1.5, 8.75), (8.25, 1.5), (1.75, 1.25)]
    for i, ((ox, oy), (ax, ay)) in enumerate(zip(spots, NOTICE_AT)):
        uv = [ax, ay, ax + 6, ay + 6]
        edge = [ax, ay, ax + 6, ay + 1]
        pin = [ax + 2, ay - 1, ax + 3, ay]
        cx = ox + 3
        model = {
            "textures": {"paper": "projectzero:block/bounty_notice_paper",
                         "particle": "projectzero:block/bounty_notice_paper"},
            "elements": [
                cube([ox, oy, 14.75], [ox + 6, oy + 6, 15],
                     {"north": {"texture": "#paper", "uv": uv},
                      "east": {"texture": "#paper", "uv": edge}, "west": {"texture": "#paper", "uv": edge},
                      "up": {"texture": "#paper", "uv": edge}, "down": {"texture": "#paper", "uv": edge}}),
                cube([cx - 0.5, oy + 4.75, 14.25], [cx + 0.5, oy + 5.75, 14.75], all_faces("#paper", pin, skip=("south",))),
            ],
        }
        save_json(MODELS / f"block/bounty_board_notice_{i}.json", model)
    ranking = {
        "parent": "minecraft:block/block",
        "textures": {"board": "projectzero:block/ranking_board", "wood": "projectzero:block/bounty_board_wood",
                     "particle": "projectzero:block/ranking_board"},
        "elements": [
            cube([0, 0, 14.5], [16, 16, 16], {"north": {"texture": "#board", "uv": [0, 0, 16, 16]},
                                              "south": {"texture": "#wood"},
                                              "east": {"texture": "#wood"}, "west": {"texture": "#wood"},
                                              "up": {"texture": "#wood"}, "down": {"texture": "#wood"}}),
            cube([3, 12, 14], [13, 14, 14.5], {"north": {"texture": "#board", "uv": [3, 2, 13, 4]},
                                                "east": {"texture": "#board", "uv": [12, 2, 13, 4]},
                                                "west": {"texture": "#board", "uv": [3, 2, 4, 4]},
                                                "up": {"texture": "#board", "uv": [3, 2, 13, 3]},
                                                "down": {"texture": "#board", "uv": [3, 3, 13, 4]}}),
            cube([-0.5, 15.5, 13.5], [16.5, 16.5, 16], all_faces("#wood")),   # crown moulding
        ],
    }
    save_json(MODELS / "block/ranking_board.json", ranking)


def save_json(path, data):
    path.write_text(json.dumps(data, indent=2) + "\n", encoding="utf-8")


def main():
    save(board_wood(), TEX / "block/bounty_board_wood.png")
    save(board_cork(), TEX / "block/bounty_board_cork.png")
    save(notices(), TEX / "block/bounty_notice_paper.png")
    save(ranking_board(), TEX / "block/ranking_board.png")
    save(slip(False), TEX / "item/bounty_slip.png")
    save(slip(True), TEX / "item/bounty_slip_stamped.png")
    save(charter(), TEX / "item/association_charter.png")
    board_models()


if __name__ == "__main__":
    main()
