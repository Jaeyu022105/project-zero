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
BLOCKSTATES = Path("src/main/resources/assets/projectzero/blockstates")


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


FONT = {  # 3x5 capitals, rows top to bottom
    "A": ["010", "101", "111", "101", "101"], "B": ["110", "101", "110", "101", "110"],
    "C": ["011", "100", "100", "100", "011"], "D": ["110", "101", "101", "101", "110"],
    "E": ["111", "100", "110", "100", "111"], "G": ["011", "100", "101", "101", "011"],
    "H": ["101", "101", "111", "101", "101"], "I": ["111", "010", "010", "010", "111"],
    "K": ["101", "101", "110", "101", "101"], "L": ["100", "100", "100", "100", "111"],
    "N": ["111", "101", "101", "101", "101"], "O": ["010", "101", "101", "101", "010"],
    "P": ["110", "101", "110", "100", "100"], "Q": ["010", "101", "101", "111", "011"],
    "R": ["110", "101", "110", "101", "101"], "S": ["011", "100", "010", "001", "110"],
    "T": ["111", "010", "010", "010", "010"], "U": ["101", "101", "101", "101", "011"],
    "W": ["101", "101", "111", "111", "101"], "X": ["101", "101", "010", "101", "101"],
    "Y": ["101", "101", "010", "010", "010"], "M": ["101", "111", "111", "101", "101"],
    "F": ["111", "100", "110", "100", "100"], " ": ["000"] * 5,
}
RANK_COLORS = {"S": GOLD[2], "A": hexc("d9483f"), "B": hexc("a35ee0"), "C": hexc("3f8fe0"),
               "D": hexc("4fb862"), "E": hexc("9aa4ae")}


def text(px, word, x, y, color, shadow=None):
    for ch in word:
        for r, row in enumerate(FONT[ch]):
            for c, bit in enumerate(row):
                if bit == "1":
                    if shadow:
                        px[x + c, y + r + 1] = shadow if px[x + c, y + r + 1] != color else color
                    px[x + c, y + r] = color
        x += 4


def text_width(word):
    return len(word) * 4 - 1


def ranking_board():
    """48x32 honor board: carved frame, crest and title, a gold/silver/bronze podium, then ranked rows."""
    w, h = 48, 32
    im = Image.new("RGBA", (w, h), CLEAR)
    px = im.load()
    for y in range(h):
        for x in range(w):
            c = SLATE[1] if (x * 3 + y * 5) % 17 else SLATE[2]
            if y > 26:
                c = SLATE[0] if c == SLATE[1] else SLATE[1]
            px[x, y] = c
    for x in range(w):                                         # frame, lit top-left
        px[x, 0] = FRAME[4]; px[x, 1] = FRAME[2]
        px[x, h - 1] = FRAME[0]; px[x, h - 2] = FRAME[1]
    for y in range(h):
        px[0, y] = FRAME[3]; px[1, y] = FRAME[2]
        px[w - 1, y] = FRAME[0]; px[w - 2, y] = FRAME[1]
    for x, y in ((2, 2), (w - 3, 2), (2, h - 3), (w - 3, h - 3)):   # brass corner studs
        px[x, y] = GOLD[2]
    # title band with the crest in the middle
    for x in range(4, w - 4):
        px[x, 3] = GOLD[1]; px[x, 9] = GOLD[0]
    text(px, "HUNTERS", (w - text_width("HUNTERS")) // 2, 4, GOLD[3], SLATE[0])
    for cx in (4, w - 8):                                     # Association crest at both ends
        for x, y, c in ((cx + 1, 4, SILVER_L), (cx + 2, 4, SILVER_L), (cx, 5, SILVER_L), (cx + 3, 5, SILVER_D),
                        (cx + 1, 5, CYAN[2]), (cx + 2, 5, CYAN[3]), (cx, 6, SILVER_D), (cx + 3, 6, SILVER_D),
                        (cx + 1, 6, CYAN[1]), (cx + 2, 6, CYAN[2]), (cx + 1, 7, SILVER_D), (cx + 2, 7, SILVER_D)):
            px[x, y] = c
    # podium: three portrait plaques, the winner raised in the middle
    for (x0, top, metal, place) in ((18, 11, GOLD, 1), (6, 13, [hexc("6f7882"), hexc("aab4be"), hexc("dfe6ec")], 2),
                                    (30, 14, [hexc("5e3a20"), hexc("9a6234"), hexc("c88a52")], 3)):
        for y in range(top, 21):
            for x in range(x0, x0 + 12):
                edge = x in (x0, x0 + 11) or y in (top, 20)
                px[x, y] = metal[1] if edge else SLATE[3]
        px[x0, top] = metal[2]
        hx = x0 + 5                                               # bust silhouette
        for x, y in ((hx, top + 2), (hx + 1, top + 2), (hx, top + 3), (hx + 1, top + 3)):
            px[x, y] = metal[2]
        for x in range(hx - 2, hx + 4):
            px[x, top + 5] = metal[1]
        for x in range(x0 + 2, x0 + 10):
            px[x, 19] = metal[0] if x % 2 else metal[1]          # name line
        px[x0 + 10, top + 1] = metal[2]
        for dy in range(place):                                   # place pips
            px[x0 + 1, top + 2 + dy * 2] = metal[2]
    # ranked rows 4..9: number tick, name line, rank badge
    ranks = ["A", "B", "B", "C", "D", "E"]
    for i, r in enumerate(ranks):
        col, row = divmod(i, 3)
        x0, y = 4 + col * 22, 23 + row * 2 + (1 if row else 0)
        if y >= h - 2:
            continue
        px[x0, y] = hexc("aab6c4")
        for x in range(x0 + 2, x0 + 14 - (i % 3) * 2):
            px[x, y] = hexc("7d8a99") if x % 3 else hexc("aab6c4")
        px[x0 + 16, y] = RANK_COLORS[r]
        px[x0 + 17, y] = RANK_COLORS[r]
    return im


SILVER_L = hexc("dfe6ec")
SILVER_D = hexc("8a97a6")
PLAQUE = [hexc("2a1a12"), hexc("3a2619"), hexc("4e3322"), hexc("6a4630")]
SIGN_ICONS = {
    "BOUNTIES": [(0, 1), (1, 0), (1, 1), (1, 2), (2, 1), (1, 3), (1, 4)],          # pinned note
    "RANKINGS": [(0, 1), (1, 0), (2, 1), (0, 2), (1, 2), (2, 2), (1, 3), (0, 4), (1, 4), (2, 4)],  # cup
    "RECEPTION": [(1, 0), (0, 1), (1, 1), (2, 1), (0, 2), (2, 2), (0, 3), (1, 3), (2, 3)],  # bell
    "QUESTS": [(1, 0), (1, 1), (0, 2), (1, 2), (2, 2), (1, 3), (1, 4)],            # stamp
    "APPRAISAL": [(1, 0), (0, 1), (2, 1), (0, 2), (2, 2), (1, 3)],                 # gem
    "LOUNGE": [(0, 1), (1, 1), (2, 1), (0, 2), (2, 2), (3, 2), (0, 3), (1, 3), (2, 3)],  # mug
    "STORE": [(1, 0), (0, 1), (2, 1), (0, 2), (1, 2), (2, 2), (0, 3), (1, 3), (2, 3)],   # bag
    "EXCHANGE": [(2, 0), (0, 1), (1, 1), (2, 1), (3, 1), (0, 3), (1, 3), (2, 3), (3, 3), (1, 4)],  # two arrows
    "TRAINING": [(0, 0), (2, 0), (1, 1), (0, 2), (2, 2), (0, 3), (2, 3)],          # crossed blades
    "BUTCHERY": [(0, 0), (1, 0), (2, 0), (0, 1), (1, 1), (2, 1), (2, 2), (2, 3)],  # cleaver
    "BRIEFING": [(0, 0), (1, 1), (2, 0), (0, 2), (2, 2), (1, 3)],                  # map cross
    "RECORDS": [(0, 0), (1, 0), (2, 0), (0, 1), (2, 1), (0, 2), (1, 2), (2, 2), (0, 3), (1, 3), (2, 3)],  # ledger
    "MASTER": [(0, 0), (2, 0), (1, 1), (0, 2), (1, 2), (2, 2)],                    # crown
}


def sign(word):
    """48x16 plaque: dark carved wood, gold trim, the area name in gold capitals and an icon at each end."""
    w, h = 48, 16
    im = Image.new("RGBA", (w, h), CLEAR)
    px = im.load()
    for y in range(h):
        for x in range(w):
            c = PLAQUE[1] if (x // 6 + y // 5) % 2 else PLAQUE[2]
            if (x * 5 + y * 3) % 13 == 0:
                c = PLAQUE[3]
            px[x, y] = c
    for x in range(w):
        px[x, 0] = PLAQUE[3]; px[x, h - 1] = PLAQUE[0]
        px[x, 2] = GOLD[1]; px[x, h - 3] = GOLD[0]
    for y in range(h):
        px[0, y] = PLAQUE[3]; px[w - 1, y] = PLAQUE[0]
        if 2 <= y <= h - 3:
            px[2, y] = GOLD[1]; px[w - 3, y] = GOLD[0]
    for x in range(3, w - 3):
        px[x, 3] = PLAQUE[0]                                    # inner shadow under the top trim
    for x, y in ((1, 1), (w - 2, 1), (1, h - 2), (w - 2, h - 2)):
        px[x, y] = SILVER_L                                     # nail heads
    tw = text_width(word)
    tx = (w - tw) // 2
    text(px, word, tx, 6, GOLD[3], PLAQUE[0])
    icon = SIGN_ICONS[word]
    if tw + 2 * 7 <= w - 8:
        for ix in (tx - 6, tx + tw + 3):
            for dx, dy in icon:
                px[ix + dx, 6 + dy] = CYAN[2]
    else:
        for ix in (4, w - 6):                                    # long words: a small cyan stud instead
            px[ix, 7] = CYAN[2]; px[ix + 1, 7] = CYAN[1]; px[ix, 8] = CYAN[1]; px[ix + 1, 8] = CYAN[0]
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


FACING_Y = {"north": 0, "east": 90, "south": 180, "west": 270}


def board_models():
    """Bounty board panels: cork back, a frame rail per outer edge, four pinned notices.

    Panels on one wall join into a single board, so the rails are separate multipart pieces switched
    by the block's edge_* properties. Model space faces north, mounted on the south side of the block;
    the reader's left is +x.
    """
    wood, cork = "#wood", "#cork"
    tex = {"wood": "projectzero:block/bounty_board_wood", "cork": "projectzero:block/bounty_board_cork",
           "particle": "projectzero:block/bounty_board_wood"}
    parts = {
        "bounty_board_cork": [cube([0, 0, 15], [16, 16, 16], {"north": {"texture": cork}, "south": {"texture": wood},
                                                              "up": {"texture": wood}, "down": {"texture": wood},
                                                              "east": {"texture": wood}, "west": {"texture": wood}})],
        "bounty_board_edge_left": [cube([15, 0, 14], [16, 16, 15], all_faces(wood, skip=("south",)))],
        "bounty_board_edge_right": [cube([0, 0, 14], [1, 16, 15], all_faces(wood, skip=("south",)))],
        "bounty_board_edge_down": [cube([0, 0, 14], [16, 1, 15], all_faces(wood, skip=("south",)))],
        # top rail carries a little lip that catches the light
        "bounty_board_edge_up": [cube([0, 15, 13.5], [16, 16.5, 15], all_faces(wood, skip=("south",)))],
    }
    for name, elements in parts.items():
        save_json(MODELS / f"block/{name}.json", {"parent": "minecraft:block/block", "textures": tex, "elements": elements})
    old = MODELS / "block/bounty_board_frame.json"
    if old.exists():
        old.unlink()
    # (x0, y0) of each notice on the face; slot 0 is the reader's top-left (high x).
    spots = [(8.5, 8.25), (1.5, 8.75), (8.25, 1.5), (1.75, 1.25)]
    notice_elements = []
    for i, ((ox, oy), (ax, ay)) in enumerate(zip(spots, NOTICE_AT)):
        uv = [ax, ay, ax + 6, ay + 6]
        edge = [ax, ay, ax + 6, ay + 1]
        pin = [ax + 2, ay - 1, ax + 3, ay]
        cx = ox + 3
        els = [
            cube([ox, oy, 14.75], [ox + 6, oy + 6, 15],
                 {"north": {"texture": "#paper", "uv": uv},
                  "east": {"texture": "#paper", "uv": edge}, "west": {"texture": "#paper", "uv": edge},
                  "up": {"texture": "#paper", "uv": edge}, "down": {"texture": "#paper", "uv": edge}}),
            cube([cx - 0.5, oy + 4.75, 14.25], [cx + 0.5, oy + 5.75, 14.75], all_faces("#paper", pin, skip=("south",))),
        ]
        notice_elements += els
        save_json(MODELS / f"block/bounty_board_notice_{i}.json", {
            "textures": {"paper": "projectzero:block/bounty_notice_paper",
                         "particle": "projectzero:block/bounty_notice_paper"},
            "elements": els})
    multipart = []
    for facing, y in FACING_Y.items():
        multipart.append({"when": {"facing": facing}, "apply": {"model": "projectzero:block/bounty_board_cork", "y": y}})
        for edge in ("up", "down", "left", "right"):
            multipart.append({"when": {"facing": facing, f"edge_{edge}": "true"},
                              "apply": {"model": f"projectzero:block/bounty_board_edge_{edge}", "y": y}})
    save_json(BLOCKSTATES / "bounty_board.json", {"multipart": multipart})
    item = {"parent": "minecraft:block/block", "textures": {**tex, "paper": "projectzero:block/bounty_notice_paper"},
            "elements": [e for name in parts for e in parts[name]] + notice_elements}
    save_json(MODELS / "item/bounty_board.json", item)

    # Ranking board: one block drawn three wide and two tall (x -16..32, y 0..32) on a 48x32 face.
    ranking = {
        "parent": "minecraft:block/block",
        "textures": {"board": "projectzero:block/ranking_board", "wood": "projectzero:block/bounty_board_wood",
                     "particle": "projectzero:block/ranking_board"},
        "elements": [
            cube([-16, 0, 14.5], [32, 32, 16], {"north": {"texture": "#board", "uv": [0, 0, 16, 16]},
                                                "south": {"texture": "#wood"},
                                                "east": {"texture": "#wood"}, "west": {"texture": "#wood"},
                                                "up": {"texture": "#wood"}, "down": {"texture": "#wood"}}),
            # crown moulding along the top and a ledge along the bottom
            cube([-16, 31, 13.5], [32, 32, 16], all_faces("#wood")),
            cube([-16, -0.5, 13.75], [32, 0.75, 14.5], all_faces("#wood")),
        ],
    }
    save_json(MODELS / "block/ranking_board.json", ranking)
    save_json(MODELS / "item/ranking_board.json", {
        "parent": "projectzero:block/ranking_board",
        "display": {
            "gui": {"rotation": [0, 180, 0], "translation": [0, -2, 0], "scale": [0.32, 0.32, 0.32]},
            "fixed": {"rotation": [0, 180, 0], "scale": [0.3, 0.3, 0.3]},
            "ground": {"translation": [0, 3, 0], "scale": [0.12, 0.12, 0.12]},
            "thirdperson_righthand": {"rotation": [75, 225, 0], "translation": [0, 2.5, 0], "scale": [0.15, 0.15, 0.15]},
            "firstperson_righthand": {"rotation": [0, 225, 0], "translation": [0, 2, 0], "scale": [0.18, 0.18, 0.18]},
            "firstperson_lefthand": {"rotation": [0, 225, 0], "translation": [0, 2, 0], "scale": [0.18, 0.18, 0.18]},
        }})


SIGN_KINDS = ["bounties", "rankings", "reception", "quests", "appraisal", "lounge",
              "store", "exchange", "training", "butchery", "briefing", "records", "master"]


def sign_models():
    """Three-block plaques. Wall: on the south side, y 0..16. Hanging: centered, on two chains."""
    variants = {}
    for kind in SIGN_KINDS:
        tex = {"plaque": f"projectzero:block/association_sign_{kind}", "wood": "projectzero:block/bounty_board_wood",
               "chain": "minecraft:block/chain", "particle": "projectzero:block/bounty_board_wood"}
        edge_h = {"texture": "#wood"}
        wall = {"parent": "minecraft:block/block", "textures": tex, "elements": [
            cube([-16, 0, 14.5], [32, 16, 16], {"north": {"texture": "#plaque", "uv": [0, 0, 16, 16]},
                                               "south": edge_h, "east": edge_h, "west": edge_h,
                                               "up": edge_h, "down": edge_h}),
        ]}
        hanging = {"parent": "minecraft:block/block", "render_type": "minecraft:cutout", "textures": tex, "elements": [
            cube([-16, -3, 7.25], [32, 13, 8.75], {"north": {"texture": "#plaque", "uv": [0, 0, 16, 16]},
                                                  "south": {"texture": "#plaque", "uv": [0, 0, 16, 16]},
                                                  "east": edge_h, "west": edge_h, "up": edge_h, "down": edge_h}),
        ]}
        for cx in (-9.5, 23.5):
            hanging["elements"].append(cube([cx, 13, 8], [cx + 3, 16, 8], {
                "north": {"texture": "#chain", "uv": [0, 0, 3, 3]}, "south": {"texture": "#chain", "uv": [0, 0, 3, 3]}}))
            hanging["elements"].append(cube([cx + 1.5, 13, 6.5], [cx + 1.5, 16, 9.5], {
                "east": {"texture": "#chain", "uv": [3, 0, 6, 3]}, "west": {"texture": "#chain", "uv": [3, 0, 6, 3]}}))
        save_json(MODELS / f"block/association_sign_{kind}.json", wall)
        save_json(MODELS / f"block/association_sign_{kind}_hanging.json", hanging)
        for facing, y in FACING_Y.items():
            variants[f"facing={facing},hanging=false,kind={kind}"] = {"model": f"projectzero:block/association_sign_{kind}", "y": y}
            variants[f"facing={facing},hanging=true,kind={kind}"] = {"model": f"projectzero:block/association_sign_{kind}_hanging", "y": y}
    save_json(BLOCKSTATES / "association_sign.json", {"variants": variants})
    save_json(MODELS / "item/association_sign.json", {
        "parent": "projectzero:block/association_sign_bounties",
        "display": {
            "gui": {"rotation": [0, 180, 0], "translation": [0, 0, 0], "scale": [0.3, 0.3, 0.3]},
            "fixed": {"rotation": [0, 180, 0], "scale": [0.3, 0.3, 0.3]},
            "ground": {"translation": [0, 3, 0], "scale": [0.12, 0.12, 0.12]},
            "thirdperson_righthand": {"rotation": [75, 225, 0], "translation": [0, 2.5, 0], "scale": [0.15, 0.15, 0.15]},
            "firstperson_righthand": {"rotation": [0, 225, 0], "translation": [0, 2, 0], "scale": [0.18, 0.18, 0.18]},
            "firstperson_lefthand": {"rotation": [0, 225, 0], "translation": [0, 2, 0], "scale": [0.18, 0.18, 0.18]},
        }})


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
    for kind in SIGN_KINDS:
        save(sign(kind.upper()), TEX / f"block/association_sign_{kind}.png")
    board_models()
    sign_models()


if __name__ == "__main__":
    main()
