"""Escalators, elevators, vending machines and station fittings of the modern cities (DESIGN-DOCUMENT §37): textures,
models, blockstates, item models, loot tables and recipes, plus their tag and language entries. Original drawings in
the style of a Japanese station: brushed steel, white light boxes, yellow raised paving.

Run from the repo root (safe to run again):

    python tools/textures/transit_blocks.py
"""
import json
import random

from PIL import Image

from pz_art import save as save_png
import streetscape_blocks as sb
from streetscape_blocks import LANG, MODELS, NS, STATES, TAGS, TEX, add_tag, box, loot, s, shaped, t, write_json

ITEM_TEX = TEX.parent / "item"
FACINGS = (("north", 0), ("east", 90), ("south", 180), ("west", 270))
GLOW = {"block_light": 15, "sky_light": 15}

STEEL = (178, 184, 188)
DARK = (40, 44, 48)
YELLOW = (242, 196, 44)
WHITE = (240, 243, 242)
GREEN = (44, 138, 84)
BLUE = (38, 96, 178)
RED = (196, 44, 42)


def paint(fn, w=16, h=16):
    im = Image.new("RGBA", (w, h), (0, 0, 0, 0))
    p = im.load()
    for y in range(h):
        for x in range(w):
            c = fn(x, y)
            if c is not None:
                p[x, y] = tuple(c) if len(c) == 4 else (*c, 255)
    return im


def brushed(base, seed, w=16, h=16, across=True, amount=0.05):
    """Brushed metal: every line its own faint tone."""
    rng = random.Random(seed)
    line = [1 + rng.uniform(-amount, amount) for _ in range(max(w, h))]
    return lambda x, y: s(base, line[y if across else x])


# ------------------------------------------------------------------ escalator art

def step_art():
    """Four steps in one 32x32 sheet: yellow line on the left edge or not (across), on the right edge or not (down).
    Upper half of each is the grooved tread, its front at the bottom; lower half is the riser."""
    def f(x, y):
        left, right = x < 16, y < 16
        x, y = x % 16, y % 16
        edge = (left and x == 1) or (right and x == 14)
        groove = x % 2
        if y < 8:
            if y == 7:
                return s(YELLOW, 1.05 if groove else 0.92)
            if edge:
                return s(YELLOW, 0.98 if y % 3 else 0.88)
            return s(STEEL, (0.98 if groove else 0.52) * (0.92 if y == 0 else 1.0))
        k = (0.70 if groove else 0.40) * (1.12 - (y - 8) * 0.05)
        return s(STEEL, k)
    return paint(f, 32, 32)


def plate_art():
    """Comb plate, drawn with the comb at the top edge: a yellow bar, teeth, then a fine raised pattern."""
    def f(x, y):
        if y == 0:
            return s(YELLOW, 1.0) if x % 2 else s(DARK, 1.1)
        if y in (1, 2):
            return s(YELLOW, 1.04 if y == 1 else 0.88)
        if y == 3:
            return s(STEEL, 0.62)
        if x in (0, 15) or y == 15:
            return s(STEEL, 0.74)
        bump = (x + (y // 2 % 2) * 2) % 4 in (0, 1) and y % 2 == 0
        return s(STEEL, 1.06 if bump else 0.82)
    return paint(f)


def plate_side():
    b = brushed(STEEL, 4)
    return paint(lambda x, y: s(b(x, y), 1.1 if y == 0 else 0.72 if y > 12 else 0.9))


def skirt_art():
    b = brushed(STEEL, 9)
    return paint(lambda x, y: s(b(x, y), 1.12 if y == 0 else 0.7 if y in (7, 15) else 1.0))


def soffit_art():
    return paint(lambda x, y: s((206, 210, 210), 0.72 if y % 8 == 7 or x in (0, 15) else 1.0 if (x + y) % 5 else 0.96))


def rubber_art():
    return paint(lambda x, y: s((34, 36, 40), 1.5 if x % 16 in (5, 6) else 1.0 if (y + x) % 3 else 0.86))


def glass_art():
    def f(x, y):
        if (x + y) % 16 in (3, 4) or (x + y) % 16 == 7:
            return (232, 246, 248, 96)
        return (190, 222, 226, 58)
    return paint(f)


# ------------------------------------------------------------------ elevator art

def car_back():
    """Back wall of the car, 32 x 43 shown: mirror above the handrail, warm panel below, steel frame."""
    wood = (168, 126, 84)
    rng = random.Random(12)
    grain = [1 + rng.uniform(-0.07, 0.07) for _ in range(32)]

    def f(x, y):
        if x in (0, 31) or y in (0, 42):
            return s(STEEL, 0.74)
        if 3 <= y <= 25 and 5 <= x <= 26:
            if x in (5, 26) or y in (3, 25):
                return s(STEEL, 0.9)
            d = x - (y - 3) * 0.8
            return s((186, 206, 212), 1.12 if 2 <= d % 17 < 5 else 1.0 - (y - 3) * 0.006)
        if y > 27:
            return s(wood, grain[x] * (0.8 if x % 10 == 5 else 1.0))
        return s((214, 216, 212), 0.86 if x % 10 == 5 else 1.0)
    return paint(f, 32, 48)


def car_side():
    wood = (168, 126, 84)
    rng = random.Random(21)
    grain = [1 + rng.uniform(-0.07, 0.07) for _ in range(32)]

    def f(x, y):
        if y in (0, 42) or x in (0, 31):
            return s(STEEL, 0.74)
        if y in (26, 27):
            return s(STEEL, 1.06 if y == 26 else 0.8)
        if y > 27:
            return s(wood, grain[x] * (0.8 if x % 8 == 7 else 1.0))
        return s((214, 216, 212), 0.86 if x % 8 == 7 else 1.0 + (0.03 if x % 8 == 0 else 0))
    return paint(f, 32, 48)


def car_floor():
    rng = random.Random(5)
    noise = [[rng.choice((0.9, 1.0, 1.0, 1.08)) for _ in range(32)] for _ in range(32)]

    def f(x, y):
        if x in (0, 31) or y in (0, 31):
            return s(STEEL, 0.8)
        border = x in (3, 28) and 3 <= y <= 28 or y in (3, 28) and 3 <= x <= 28
        return s((150, 134, 112) if border else (92, 94, 96), noise[y][x])
    return paint(f, 32, 32)


def car_ceiling():
    def f(x, y):
        if 5 <= x <= 26 and (6 <= y <= 12 or 19 <= y <= 25):
            return (255, 252, 240) if 6 <= x <= 25 and y not in (6, 12, 19, 25) else (214, 214, 204)
        return s((216, 219, 219), 0.84 if x % 16 == 0 or y % 16 == 0 else 1.0)
    return paint(f, 32, 32)


def car_door():
    b = brushed(STEEL, 31, 16, 32, across=False)
    return paint(lambda x, y: s(b(x, y), 0.66 if x in (0, 15) else 0.74 if y > 29 else 1.08), 16, 32)


def leaf_art():
    """Landing door: brushed steel, a tall dark window with a highlight, a coloured band low down."""
    b = brushed(STEEL, 37, 16, 32, across=False)

    def f(x, y):
        if x in (0, 15) or y in (0, 31):
            return s(STEEL, 0.62)
        if 6 <= x <= 9 and 5 <= y <= 17:
            if x in (6, 9) or y in (5, 17):
                return s(STEEL, 0.8)
            return (62, 78, 88) if (x + y) % 9 else (120, 146, 158)
        if y in (22, 23):
            return s((40, 132, 148), 1.05 if y == 22 else 0.88)
        return s(b(x, y), 1.06)
    return paint(f, 16, 32)


def buttons_art():
    """Button panel in the car: display, two columns of round lit buttons, open and close at the bottom."""
    def f(x, y):
        if x in (0, 15) or y in (0, 31):
            return s(STEEL, 0.72)
        if 3 <= x <= 12 and 2 <= y <= 6:
            return (255, 160, 52) if (x, y) in ((6, 4), (7, 3), (7, 4), (7, 5), (9, 3), (10, 4), (9, 5)) else (22, 24, 28)
        for cx in (4, 9):
            for cy in range(9, 25, 4):
                if cx <= x <= cx + 2 and cy <= y <= cy + 2:
                    lit = (cx, cy) == (9, 13)
                    corner = x != cx + 1 and y != cy + 1
                    return s((255, 176, 70) if lit else (246, 247, 246), 0.72 if corner else 1.0)
        if 26 <= y <= 28 and (3 <= x <= 6 or 9 <= x <= 12):
            return s(GREEN if x < 8 else (120, 126, 130), 1.1 if y == 26 else 0.92)
        return s(STEEL, 1.02)
    return paint(f, 16, 32)


def panel_art():
    def f(x, y):
        if x in (0, 15) or y in (0, 15):
            return s(STEEL, 0.72)
        return s(STEEL, 1.06 if y < 3 else 1.0 if y % 2 else 0.96)
    return paint(f)


def call_button(up):
    def f(x, y):
        d = ((x - 7.5) ** 2 + (y - 7.5) ** 2) ** 0.5
        if d > 8:
            return s(STEEL, 0.6)
        yy = y if up else 15 - y
        if 4 <= yy <= 11 and abs(x - 7.5) <= (yy - 3) * 0.6:
            return (255, 168, 64)
        return (246, 247, 246) if d < 6.6 else s(STEEL, 0.8)
    return paint(f)


def pit_art():
    def f(x, y):
        if x % 8 == 0 or y % 8 == 0:
            return s((70, 74, 78), 0.8)
        return s((96, 100, 104), 1.1 if (x * 3 + y * 5) % 11 == 0 else 1.0)
    return paint(f)


def black_art():
    return paint(lambda x, y: (20, 22, 26) if (x + y) % 7 else (30, 33, 38))


# ------------------------------------------------------------------ vending machine art

MACHINES = {
    # body colour, trim, how the front below the window looks, goods on the two shelves
    "vending_machine": dict(body=RED, trim=WHITE, goods=("melon_soda_can", "coffee_can", "corn_soup_can", "melon_soda_can", "coffee_can",
                                                        "coffee_can", "corn_soup_can", "melon_soda_can", "corn_soup_can", "coffee_can")),
    "tea_vending_machine": dict(body=(226, 231, 226), trim=GREEN, goods=("green_tea_bottle", "barley_tea_bottle", "green_tea_bottle", "coffee_can", "barley_tea_bottle",
                                                                      "coffee_can", "green_tea_bottle", "corn_soup_can", "barley_tea_bottle", "green_tea_bottle")),
    "snack_vending_machine": dict(body=BLUE, trim=YELLOW, goods=("rice_crackers", "melon_bread", "rice_ball", "rice_crackers", "melon_bread",
                                                              "rice_ball", "rice_crackers", "melon_bread", "rice_ball", "rice_crackers")),
}


def machine_side(name):
    body = MACHINES[name]["body"]
    line = {"vending_machine": lambda x, y: y in (3, 4), "tea_vending_machine": lambda x, y: (x + y) % 16 in (0, 1, 2),
            "snack_vending_machine": lambda x, y: x in (3, 4) or x == 6}[name]
    trim = MACHINES[name]["trim"]
    return paint(lambda x, y: s(trim, 0.94) if line(x, y) else s(body, 1.14 if x == 0 else 0.72 if x == 15 else 1.0 if y % 5 else 0.96))


def machine_front(name):
    """Panel under the window; the coin plate and the flap are separate raised parts."""
    body, trim = MACHINES[name]["body"], MACHINES[name]["trim"]

    def art(x, y):
        if x in (0, 15) or y == 15:
            return s(body, 0.74)
        if name == "vending_machine":  # a white wave with bubbles over it
            wave = 8 + (0, 0, 1, 2, 2, 1, 0, 0, -1, -2, -2, -1, 0, 0, 1, 1)[x]
            if y in (wave, wave + 1):
                return s(trim, 1.0)
            return s((236, 120, 112), 1.0) if (x, y) in ((3, 4), (6, 2), (8, 5), (4, 6)) else s(body, 1.02 if y < wave else 0.88)
        if name == "tea_vending_machine":  # two tea leaves on a stem
            for cx, lean in ((5, -1), (8, 1)):
                if ((x - cx - lean * (y - 7) * 0.4) / 2.0) ** 2 + ((y - 7) / 3.6) ** 2 <= 1:
                    return s(GREEN, 1.2 if x == cx else 0.95)
            return s(GREEN, 0.8) if x in (6, 7) and 9 <= y <= 12 else s(body, 1.0)
        star = abs(x - 6) + abs(y - 6)  # snacks: a yellow burst
        return s(trim, 1.0 if star % 2 else 0.9) if star <= 4 else s(body, 1.0 if (x + y) % 4 else 0.92)
    return paint(art)


def machine_header(name):
    body, trim = MACHINES[name]["body"], MACHINES[name]["trim"]
    pat = {"vending_machine": lambda x, y: y in (2, 5) or (y in (3, 4) and x % 4 < 2),
           "tea_vending_machine": lambda x, y: 2 <= y <= 5 and (x // 2 + y) % 3 == 0,
           "snack_vending_machine": lambda x, y: 2 <= y <= 5 and (x - y) % 5 < 2}[name]
    return paint(lambda x, y: s(trim, 1.05) if pat(x, y % 8) else s(body, 1.1))


def interior_art():
    return paint(lambda x, y: (252, 254, 255) if y % 8 < 6 else (222, 232, 236))


def strip_art():
    """Price strip under a shelf: blue tags for cold, red for hot, with a lit button under each."""
    def f(x, y):
        i = x // 3
        if y < 8:
            if x % 3 == 2:
                return (226, 232, 234)
            return s(RED if i in (1, 4) else (52, 118, 208), 1.0 if y < 5 else 0.86)
        return (108, 232, 150) if x % 3 == 0 and 10 <= y <= 13 else (92, 98, 102)
    return paint(f)


def coin_art():
    def f(x, y):
        if x in (0, 15) or y in (0, 15):
            return s(STEEL, 0.7)
        if 2 <= y <= 5 and 2 <= x <= 13:
            return (255, 150, 60) if y in (3, 4) and x in (4, 5, 7, 8, 10, 11) else (24, 26, 30)
        if 7 <= y <= 9 and 3 <= x <= 7:
            return (22, 24, 26) if y == 8 else s(STEEL, 0.82)
        if 7 <= y <= 11 and 10 <= x <= 12:
            return (70, 170, 230) if y < 10 else (40, 110, 180)
        if 12 <= y <= 13 and 3 <= x <= 7:
            return (34, 36, 40)
        return s(STEEL, 1.02)
    return paint(f)


def flap_art():
    def f(x, y):
        if x in (0, 15) or y in (0, 15):
            return s(STEEL, 0.78)
        if y < 5:
            return (18, 20, 22)
        return s((66, 70, 76), 1.25 if y == 5 else 1.0 if (x + y) % 6 else 1.12)
    return paint(f)


# ------------------------------------------------------------------ station art

def tactile_base(kind):
    """The tile under the raised bars or dots, with the shadow each of them throws."""
    def f(x, y):
        if x in (0, 15) or y in (0, 15):
            return s(YELLOW, 0.76)
        if kind == "guide":
            k = 0.86 if x % 4 == 0 and 1 < y < 14 else 1.0
        else:
            k = 0.84 if x % 4 == 0 and y % 4 in (1, 2) else 1.0
        return s(YELLOW, k * (1.0 if (x * 5 + y * 3) % 13 else 0.95))
    return paint(f)


def tactile_top():
    return paint(lambda x, y: s(YELLOW, 1.14 if y % 4 == 0 else 1.06))


def gate_side():
    def f(x, y):
        if y < 2:
            return s(DARK, 1.2)
        if y in (5, 6):
            return s((40, 160, 176), 1.0 if y == 5 else 0.86)
        return s((226, 230, 232), 0.8 if y > 13 or x in (0, 15) else 1.0)
    return paint(f)


def gate_top():
    return paint(lambda x, y: s(DARK, 1.6 if x in (0, 15) else 1.15 if (x + y) % 5 else 1.3))


def reader_art():
    """Card pad: a pale blue ring on a lit pad."""
    def f(x, y):
        d = ((x - 7.5) ** 2 + (y - 7.5) ** 2) ** 0.5
        return (236, 250, 255) if 3.6 < d < 5.4 else (54, 150, 224) if d < 7.6 else (24, 74, 128)
    return paint(f)


def gate_lamp():
    def f(x, y):
        arrow = (abs(x - 7.5) < 1.6 and y > 5) or (3 <= y <= 8 and abs(x - 7.5) < (y - 2) * 0.95)
        return (150, 255, 176) if arrow else (18, 46, 30)
    return paint(f)


def bin_front():
    """Two round holes, one ringed blue for cans, one green for bottles."""
    def f(x, y):
        if x in (0, 15) or y in (0, 15):
            return s((198, 204, 206), 0.76)
        for cx, c in ((4, BLUE), (11, GREEN)):
            d = ((x - cx) ** 2 + (y - 5) ** 2) ** 0.5
            if d < 1.7:
                return (16, 18, 20)
            if d < 2.9:
                return s(c, 1.1)
            if 9 <= y <= 12 and abs(x - cx) <= 1:
                return s(c, 0.9 if y == 9 else 1.05) if cx == 4 or x == cx or y > 10 else (198, 204, 206)
        return s((206, 212, 214), 0.86 if x in (7, 8) else 1.0)
    return paint(f)


def bin_side():
    return paint(lambda x, y: s((206, 212, 214), 0.78 if x in (0, 15) or y == 15 else 0.92 if y % 4 == 3 else 1.0))


EXIT = ("....#....  .........", "#...#...#  #########", "#...#...#  #.......#", "#...#...#  #.......#", "#########  #.......#",
        "....#....  #.......#", "#...#...#  #.......#", "#...#...#  #.......#", "#...#...#  #########", "#########  #.......#")


def line_sign_art():
    """White light box: the line's ring and number, a train front, an arrow, the line colour along the bottom."""
    cyan, ink = (28, 150, 172), (34, 38, 44)
    one = {(8, 5), (7, 6), (8, 6), (8, 7), (8, 8), (8, 9), (8, 10), (7, 10), (9, 10)}

    def f(x, y):
        if y > 17:
            return None
        if x in (0, 31) or y in (0, 17):
            return (150, 156, 160)
        if y in (14, 15, 16):
            return s(cyan, 1.0 if y < 16 else 0.86)
        d = ((x - 8) ** 2 + (y - 7.5) ** 2) ** 0.5
        if (x, y) in one:
            return ink
        if 4.4 < d < 6.3:
            return cyan
        if 16 <= x <= 22 and 3 <= y <= 11:
            if (x in (16, 22) and y in (3, 11)) or (y == 11 and x in (18, 19, 20)):
                return WHITE
            return WHITE if 17 <= x <= 21 and 5 <= y <= 6 or (y == 9 and x in (17, 21)) else ink
        if 25 <= x <= 29 and 4 <= y <= 11:
            yy = y - 4
            if yy <= 2 and abs(x - 27) <= yy or yy > 2 and x == 27:
                return ink
        return (250, 252, 252)
    return paint(f, 32, 32)


def exit_sign_art():
    """Yellow light box: 出口 and an arrow."""
    ink = (30, 30, 30)

    def f(x, y):
        if y > 17:
            return None
        if x in (0, 31) or y in (0, 17):
            return (150, 130, 60)
        gx, gy = x - 9, y - 4
        if 0 <= gy < len(EXIT) and 0 <= gx < 20 and EXIT[gy][gx] == "#":
            return ink
        if 2 <= x <= 7 and 4 <= y <= 13:
            yy = y - 4
            if yy <= 2 and abs(x - 4.5) <= yy + 0.5 or yy > 2 and x in (4, 5):
                return ink
        return (252, 208, 48)
    return paint(f, 32, 32)


# ------------------------------------------------------------------ goods: columns 0-9 are the side, 10-15 the top

def can(side, lid=(204, 208, 210)):
    def f(x, y):
        if x >= 10:
            d = max(abs(x - 12.5), abs((y % 6) - 2.5))
            return s(lid, 0.78 if d > 2 else 1.1 if (y % 6, x) in ((2, 12), (2, 13)) else 0.95)
        k = (0.78, 0.9, 1.0, 1.1, 1.16, 1.1, 1.02, 0.96, 0.86, 0.74)[x]
        if y in (0, 15):
            return s(lid, k * 0.94)
        return s(side(x, y), k)
    return paint(f)


def goods():
    def soda(x, y):
        bubble = (x, y) in ((2, 5), (6, 4), (4, 7), (7, 9), (3, 11), (5, 13))
        if 6 <= y <= 9 and (x + y) % 9 < 5:
            return (250, 250, 240)
        return (206, 244, 180) if bubble else (66, 178, 88)

    def coffee(x, y):
        if y in (3, 12):
            return (212, 168, 84)
        if 5 <= y <= 10 and ((x - 4.5) / 2.6) ** 2 + ((y - 7.5) / 3.0) ** 2 <= 1:
            return (232, 208, 160) if x == 4 + (y > 7) else (120, 70, 38)
        return (58, 36, 26)

    def corn(x, y):
        if y < 4:
            return (250, 240, 214)
        if 5 <= y <= 11 and 3 <= x <= 6:
            return (250, 214, 70) if (x + y) % 2 else (226, 176, 40)
        if 7 <= y <= 13 and (x in (2, 7) or (y > 11 and 3 <= x <= 6)):
            return (88, 156, 66)
        return (236, 140, 44)

    def green_tea(x, y):
        if 4 <= y <= 11:
            return (62, 142, 78) if x in (4, 5) and 5 <= y <= 10 or (y in (6, 8) and 3 <= x <= 6) else (238, 244, 226)
        return (150, 186, 74)

    def barley(x, y):
        if 4 <= y <= 11:
            return (232, 190, 92) if (x + y) % 4 == 0 or x == 5 else (128, 40, 34)
        return (150, 92, 40)

    def bag(x, y):  # rice crackers: red bag, round window with crackers in it
        if y in (0, 1, 14, 15):
            return s((214, 178, 96), 1.1 if x % 2 else 0.86)
        d = ((x - 7.5) ** 2 + (y - 8.5) ** 2) ** 0.5
        if d < 4:
            return (196, 130, 62) if (x // 2 + y // 2) % 3 else (232, 182, 104)
        return (248, 232, 200) if d < 5 else s((176, 38, 40), 1.1 if x == 3 else 1.0)

    rng = random.Random(77)
    grain = [[rng.choice((0.95, 1.0, 1.0, 1.05)) for _ in range(16)] for _ in range(16)]

    def rice(x, y):
        if y > 12:  # strip of seaweed
            return s((30, 44, 36), 1.2 if (x + y) % 4 == 0 else 1.0)
        return s((246, 246, 240), grain[y][x])

    def bread(x, y):
        cut = (x + y) % 5 == 0 or (x - y) % 5 == 0
        return s((236, 200, 112), 0.8 if cut else 1.04 * grain[y][x])

    return {"melon_soda_can": can(soda), "coffee_can": can(coffee), "corn_soup_can": can(corn),
            "green_tea_bottle": can(green_tea, (62, 142, 78)), "barley_tea_bottle": can(barley, (240, 238, 230)),
            "rice_crackers": paint(bag), "rice_ball": paint(rice), "melon_bread": paint(bread)}


# ------------------------------------------------------------------ model helpers

def model(name, textures, elements, render="cutout", display=None, folder="block", ao=True):
    tx = {k: (v if ":" in v else t(v)) for k, v in textures.items()}
    tx.setdefault("particle", next(iter(tx.values())))
    data = {"parent": "minecraft:block/block", "render_type": f"minecraft:{render}"}
    if not ao:
        data["ambientocclusion"] = False
    data["textures"] = tx
    if display:
        data["display"] = display
    data["elements"] = elements
    write_json(MODELS / f"{folder}/{name}.json", data)


def flat(frm, to, tex, faces, uv=(0, 0, 16, 16), **over):
    """A box whose every face shows the same part of its drawing."""
    return box(frm, to, tex, faces, **{f: {"uv": list(uv), **over.get(f, {})} for f in faces})


def slope(el):
    """Tilts a part to the 45 degrees of the flight, stretched so that it still spans the whole block."""
    el["rotation"] = {"origin": [8, 8, 8], "axis": "x", "angle": 45, "rescale": True}
    return el


def glow(el):
    el["forge_data"] = GLOW
    return el


def multipart(name, cases):
    """cases: [(model, {property: value})], each turned to all four facings."""
    parts = []
    for m, when in cases:
        for f, y in FACINGS:
            parts.append({"when": {"facing": f, **when}, "apply": {"model": t(m), **({"y": y} if y else {})}})
    write_json(STATES / f"{name}.json", {"multipart": parts})


def facing_state(name, extra=None):
    sb.facing_state(name, extra)


def item(name, parent=None, display=None):
    write_json(MODELS / f"item/{name}.json", {"parent": t(parent or name), **({"display": display} if display else {})})


def tall_display(k=0.42, turn=225):
    return {"gui": {"rotation": [30, turn, 0], "translation": [0, -3.5, 0], "scale": [k] * 3},
            "ground": {"translation": [0, 1, 0], "scale": [0.2] * 3}, "fixed": {"translation": [0, -4, 0], "scale": [0.45] * 3},
            "thirdperson_righthand": {"rotation": [75, 45, 0], "scale": [0.3] * 3},
            "firstperson_righthand": {"rotation": [0, 225, 0], "translation": [0, -1, 0], "scale": [0.3] * 3}}


# ------------------------------------------------------------------ models. All face north; escalators climb north.

def escalators():
    tx = {"skirt": "escalator_skirt", "soffit": "escalator_soffit", "rubber": "escalator_rubber", "glass": "escalator_glass",
          "plate": "escalator_plate", "side": "escalator_plate_side"}
    # Heights are measured at right angles to the slope from the block's middle; one pixel there is two straight up.
    model("escalator_body", tx, [slope(flat([0, 2.4, 0], [16, 3.6, 16], "#soffit", "ud"))], "translucent", ao=False)
    for side, a, b in (("left", 0, 1), ("right", 15, 16)):
        inner = a + 0.35
        model(f"escalator_{side}", tx, [
            slope(flat([a, 2.8, 0], [b, 9.6, 16], "#skirt", "nsewud")),
            slope(flat([inner, 9.6, 0], [inner + 0.3, 14.4, 16], "#glass", "ew")),
            slope(flat([a - (0.3 if a == 0 else 0), 14.4, 0], [b + (0.3 if a else 0), 15.4, 16], "#rubber", "nsewud"))],
            "translucent", ao=False)
        out = (0.3 if a == 0 else 0), (0.3 if a else 0)
        for end, z0, z1, post in (("foot", 0, 12, (11.2, 12.6)), ("head", 4, 16, (3.4, 4.8))):
            model(f"escalator_{end}_{side}", tx, [
                flat([a, 16, z0], [b, 19.2, z1], "#skirt", "nsewu"),
                flat([inner, 19.2, z0], [inner + 0.3, 29, z1], "#glass", "ew"),
                flat([a - out[0], 29, z0], [b + out[1], 31, z1], "#rubber", "nsewud"),
                flat([a - out[0], 19, post[0]], [b + out[1], 30.2, post[1]], "#rubber", "nsewud")], "translucent", ao=False)
    plate = lambda rot: [box([0, 0, 0], [16, 16, 16], "#side", "nsewud", u={"texture": "#plate", "uv": [0, 0, 16, 16], "rotation": rot})]
    model("escalator_foot", tx, plate(0), "solid")
    model("escalator_head", tx, plate(180), "solid")
    multipart("escalator", [("escalator_body", {}), ("escalator_left", {"left": "true"}), ("escalator_right", {"right": "true"})])
    cases = []
    for end, top in (("foot", "false"), ("head", "true")):
        cases += [(f"escalator_{end}", {"top": top}), (f"escalator_{end}_left", {"top": top, "left": "true"}),
                  (f"escalator_{end}_right", {"top": top, "right": "true"})]
    multipart("escalator_landing", cases)
    # In the hand: two real steps with their panels.
    step = lambda y, z: [flat([1, y, z], [15, y + 8, z + 8], "#step", "nsewd", (0, 4, 8, 8), n={"uv": [0, 4, 8, 8]}),
                         flat([1, y + 7.9, z], [15, y + 8, z + 8], "#step", "u", (0, 0, 8, 4))]
    rails = [slope(flat([x, 2.8, 0], [x + 1, 9.6, 16], "#skirt", "nsewud")) for x in (0, 15)]
    rails += [slope(flat([x, 9.6, 0], [x + 0.3, 14.4, 16], "#glass", "ew")) for x in (0.35, 15.35)]
    rails += [slope(flat([x, 14.4, 0], [x + 1.3, 15.4, 16], "#rubber", "nsewud")) for x in (-0.3, 15)]
    model("escalator_item", {**tx, "step": "escalator_step"}, step(0, 8) + step(8, 0) + rails, "translucent",
          {"gui": {"rotation": [30, 45, 0], "translation": [0, -1, 0], "scale": [0.5] * 3}})
    item("escalator", "escalator_item")
    model("escalator_landing_item", tx, plate(0) + [flat([x, 16, 0], [x + 1, 19, 12], "#skirt", "nsewu") for x in (0, 15)]
          + [flat([x, 28, 0], [x + 1, 30, 12], "#rubber", "nsewud") for x in (0, 15)]
          + [flat([x, 19, 11], [x + 1, 29, 12.4], "#rubber", "nsewud") for x in (0, 15)], "solid",
          {"gui": {"rotation": [30, 45, 0], "translation": [0, -3, 0], "scale": [0.45] * 3}})
    item("escalator_landing", "escalator_landing_item")


def elevators():
    low = 12  # the cabin is drawn this much lower than it stands (model files stop at 32)
    tx = {"steel": "elevator_steel", "back": "elevator_car_back", "wall": "elevator_car_side", "floor": "elevator_car_floor",
          "ceiling": "elevator_car_ceiling", "buttons": "elevator_car_buttons", "black": "elevator_display"}

    def y(*parts):
        for p in parts:
            p["from"][1] -= low
            p["to"][1] -= low
        return list(parts)
    tall = (0, 0, 16, 43 / 3)
    model("elevator_car", tx, y(
        flat([0, -1.6, 0], [32, 0, 32], "#steel", "nsewd", u={"uv": [0, 0, 16, 16]}),
        flat([0, -0.02, 0], [32, 0, 32], "#floor", "u"),
        flat([0, 43, 0], [32, 44, 32], "#steel", "nsewu"),
        glow(flat([0, 42.9, 0], [32, 43, 32], "#ceiling", "d")),
        flat([0, 0, 31.2], [32, 43, 31.8], "#back", "n", tall), flat([0, 0, 31.2], [32, 43, 31.8], "#steel", "s"),
        flat([0.2, 0, 0], [0.8, 43, 32], "#wall", "e", tall), flat([0.2, 0, 0], [0.8, 43, 32], "#steel", "w"),
        flat([31.2, 0, 0], [31.8, 43, 32], "#wall", "w", tall), flat([31.2, 0, 0], [31.8, 43, 32], "#steel", "e"),
        flat([0, 32, 0.3], [32, 43, 1.4], "#steel", "nsd"),
        flat([10, 36, 1.4], [22, 41.5, 1.7], "#black", "nsewud"),
        flat([3, 14, 29.2], [29, 15.4, 30.4], "#steel", "nsewud"), flat([1.6, 14, 6], [2.8, 15.4, 29], "#steel", "nsewud"),
        flat([29.2, 14, 11], [30.4, 15.4, 29], "#steel", "nsewud"),
        *[flat([x, 14.3, 30.4], [x + 1, 15.1, 31.2], "#steel", "ewud") for x in (7, 24)],
        *[flat([a, 14.3, z], [b, 15.1, z + 1], "#steel", "nsud") for a, b in ((0.8, 1.6), (30.4, 31.2)) for z in (13, 25)],
        flat([30.6, 10, 3], [31.2, 27, 9], "#steel", "nsud"), flat([30.6, 10, 3], [31.2, 27, 9], "#buttons", "w")), ao=False)
    model("elevator_car_door", {"face": "elevator_car_door"}, [flat([0, 0, 0.4], [16, 32, 1.3], "#face", "nsewud")], ao=False)
    model("elevator_door_leaf", {"face": "elevator_door_leaf"}, [flat([0, 0, 3], [16, 32, 5], "#face", "nsewud")], ao=False)
    model("elevator_sill", {"steel": "elevator_steel", "dark": "elevator_display"}, [
        flat([0, 0, 0], [16, 0.3, 16], "#steel", "nsewud"), flat([0, 0.3, 3.6], [16, 0.35, 4.4], "#dark", "u")])
    model("elevator_header", {"steel": "elevator_steel"}, [flat([0, 15, 2], [16, 16, 6], "#steel", "nsewud")])
    facing_state("elevator_door", {"half=lower": "elevator_sill", "half=upper": "elevator_header"})
    model("elevator_door_item", {"face": "elevator_door_leaf"}, [flat([0, 0, 7], [16, 32, 9], "#face", "nsewud")], display=tall_display())
    item("elevator_door", "elevator_door_item")
    model("elevator_base", {"top": "elevator_pit", "side": "elevator_steel"}, [
        box([0, 0, 0], [16, 13, 16], "#side", "nsewd"), box([0, 0, 0], [16, 13, 16], "#top", "u")])
    facing_state("elevator_base")
    k = 0.5  # the whole car, small, for the machine's item
    small = [box([0, 0, 0], [16, 2, 16], "#pit", "nsewud"), flat([1, 3, 1], [15, 4, 15], "#steel", "nsewd"), flat([1, 3.9, 1], [15, 4, 15], "#floor", "u"),
             flat([1, 4, 14], [15, 22, 15], "#back", "ns", tall), flat([1, 4, 1], [2, 22, 14], "#wall", "ew", tall),
             flat([14, 4, 1], [15, 22, 14], "#wall", "ew", tall), flat([1, 22, 1], [15, 23, 15], "#steel", "nsewud"),
             glow(flat([2, 21.9, 2], [14, 22, 14], "#ceiling", "d")), flat([7, 23, 7], [9, 28, 9], "#black", "nsewu")]
    model("elevator_base_item", {**tx, "pit": "elevator_pit"}, small, display=tall_display(0.46, 205))
    item("elevator_base", "elevator_base_item")
    model("elevator_shaft", {"rail": "elevator_steel"}, [flat([6, 0, 0], [10, 16, 0.15], "#rail", "s", (0, 0, 4, 16))], ao=False)
    facing_state("elevator_shaft")
    model("elevator_shaft_item", {"rail": "elevator_steel"}, [
        *[flat([x, 0, z], [x + 1, 16, z + 1], "#rail", "nsewud", (0, 0, 1, 16)) for x in (1, 14) for z in (1, 14)],
        *[flat([1, yy, z], [15, yy + 1, z + 1], "#rail", "nsewud", (0, 0, 14, 1)) for yy in (0, 15) for z in (1, 14)],
        *[flat([x, yy, 1], [x + 1, yy + 1, 15], "#rail", "nsewud", (0, 0, 14, 1)) for yy in (0, 15) for x in (1, 14)]])
    item("elevator_shaft", "elevator_shaft_item")
    model("elevator_panel", {"plate": "elevator_panel_plate", "black": "elevator_display", "up": "elevator_button_up", "down": "elevator_button_down"}, [
        flat([4.5, 2, 15], [11.5, 16, 16], "#plate", "nsewud"), flat([5.2, 12.9, 14.9], [10.8, 15.3, 15], "#black", "nsewud"),
        glow(flat([6.6, 8, 14.6], [9.4, 10.8, 15], "#up", "nsewud")), glow(flat([6.6, 4, 14.6], [9.4, 6.8, 15], "#down", "nsewud"))])
    facing_state("elevator_panel")
    item("elevator_panel", display={"gui": {"rotation": [20, 200, 0], "translation": [0, 0, 0], "scale": [1.0] * 3}})


GOODS_SHAPE = {"can": (2.0, 3.6, 2.0), "bottle": (1.8, 4.6, 1.8), "rice_ball": (2.4, 2.2, 1.6), "melon_bread": (2.4, 1.6, 2.4), "rice_crackers": (2.2, 3.4, 1.0)}


def machine(name):
    m = MACHINES[name]
    tx = {"side": f"{name}_side", "front": f"{name}_front", "header": f"{name}_header", "lit": "vending_interior", "strip": "vending_price_strip",
          "coin": "vending_coin_plate", "flap": "vending_flap", "glass": "escalator_glass", "steel": "elevator_steel"}
    kinds = sorted(set(m["goods"]))
    tx.update({g: f"{NS}:item/{g}" for g in kinds})
    # Upper half: a hollow window with lit walls and two shelves of real goods.
    upper = [box([0, 0, 9], [16, 16, 16], "#side", "sewu"), box([0, 0, 3], [1, 14, 9], "#side", "nw"), box([15, 0, 3], [16, 14, 9], "#side", "ne"),
             box([0, 14, 3], [16, 16, 9], "#side", "ewu"), glow(flat([0, 14, 2.6], [16, 16, 3], "#header", "nsewud", (0, 0, 16, 7))),
             glow(flat([1, 0, 8.9], [15, 14, 9], "#lit", "n")), glow(flat([1, 0, 3], [1.05, 14, 9], "#lit", "e")),
             glow(flat([14.95, 0, 3], [15, 14, 9], "#lit", "w")), glow(flat([1, 13.9, 3], [15, 14, 9], "#lit", "d"))]
    for row, y in enumerate((1.9, 8.6)):
        upper += [flat([1, y - 0.4, 3.8], [15, y, 9], "#steel", "nud"), glow(flat([1, y - 1.9, 3.5], [15, y - 0.1, 3.8], "#strip", "nud"))]
        for i in range(5):
            g = m["goods"][row * 5 + i]
            w, h, dp = GOODS_SHAPE["can" if g.endswith("_can") else "bottle" if g.endswith("_bottle") else g]
            x = 2.5 + i * 2.75 - w / 2
            wrap = g.endswith(("_can", "_bottle"))
            uv = (0, 0, 10, 16) if wrap else (0, 0, 16, 16)
            for z in (4.4, 4.6 + dp):
                part = flat([x, y, z], [x + w, y + h, z + dp], f"#{g}", "nsewu" if z < 4.5 else "new", uv)
                if wrap and "up" in part["faces"]:
                    part["faces"]["up"]["uv"] = [10, 0, 16, 6]
                upper.append(glow(part))
                if g.endswith("_bottle"):
                    upper.append(glow(flat([x + 0.55, y + h, z + 0.55], [x + w - 0.55, y + h + 0.7, z + dp - 0.55], f"#{g}", "nsewu", (10, 0, 16, 6))))
    upper.append(flat([1, 0, 3.1], [15, 14, 3.2], "#glass", "n"))
    lower = [box([0, 1, 3], [16, 16, 16], "#side", "sew"), flat([0, 1, 3], [16, 16, 16], "#front", "n"), flat([1, 0, 4], [15, 1, 15.5], "#steel", "nsewd"),
             box([0, 1, 3], [16, 1.01, 16], "#side", "d"), flat([10.6, 6.4, 2.5], [14.8, 15.2, 3], "#coin", "nsewud"),
             flat([1.4, 1.8, 2.3], [10, 5.6, 3], "#flap", "nsewud")]
    model(f"{name}_upper", tx, upper, "translucent", ao=False)
    model(f"{name}_lower", tx, lower, "cutout", ao=False)
    facing_state(name, {"half=lower": f"{name}_lower", "half=upper": f"{name}_upper"})
    lifted = json.loads(json.dumps(upper))
    for e in lifted:
        e["from"][1] += 16
        e["to"][1] += 16
    model(f"{name}_item", tx, lower + lifted, "translucent", tall_display(0.46, 205), ao=False)
    item(name, f"{name}_item")


def fittings():
    for kind in ("guide", "stop"):
        bumps = [flat([x, 16, 1.5], [x + 1.8, 16.5, 14.5], "#top", "nsewu", (0, 0, 2, 13)) for x in (1.1, 5.1, 9.1, 13.1)] if kind == "guide" else \
                [flat([x, 16, z], [x + 1.8, 16.5, z + 1.8], "#top", "nsewu", (0, 0, 2, 2)) for x in (1.1, 5.1, 9.1, 13.1) for z in (1.1, 5.1, 9.1, 13.1)]
        model(f"tactile_{kind}", {"tile": f"tactile_{kind}", "top": "tactile_bump", "side": "cast_concrete"}, [box([0, 0, 0], [16, 16, 16], "#side", "nsewd"), flat([0, 0, 0], [16, 16, 16], "#tile", "u")] + bumps)
        facing_state(f"tactile_{kind}")
        item(f"tactile_{kind}")
    model("fare_gate", {"side": "fare_gate_side", "top": "fare_gate_top", "pad": "fare_gate_reader", "lamp": "fare_gate_lamp", "flap": "escalator_rubber"}, [
        box([5, 0, 0.5], [11, 13.5, 15.5], "#side", "nsewd"), box([5.6, 0, 0], [10.4, 13.5, 16], "#side", "nsewd"),
        flat([4.6, 13.5, 0], [11.4, 14.6, 16], "#top", "nsewud"), glow(flat([5.6, 14.6, 2.4], [10.4, 15.3, 7.2], "#pad", "nsewu")),
        glow(flat([6.4, 8.6, -0.2], [9.6, 11.8, 0], "#lamp", "n")), glow(flat([6.4, 8.6, 16], [9.6, 11.8, 16.2], "#lamp", "s")),
        flat([3, 5, 9.4], [5, 11.5, 10.4], "#flap", "nsewud"), flat([11, 5, 9.4], [13, 11.5, 10.4], "#flap", "nsewud")])
    facing_state("fare_gate")
    item("fare_gate")
    for n in ("line_sign", "exit_sign"):
        model(n, {"face": n, "case": "elevator_steel"}, [
            flat([0, 4, 6.6], [16, 13, 9.4], "#case", "ewud", (0, 0, 9, 3)), glow(flat([0, 4, 6.5], [16, 13, 9.5], "#face", "ns", (0, 0, 16, 9))),
            *[flat([x, 13, 7.7], [x + 0.6, 16, 8.3], "#case", "nsew", (0, 0, 1, 3)) for x in (2.4, 13)]])
        facing_state(n)
        item(n, display={"gui": {"rotation": [15, 200, 0], "scale": [0.8] * 3}})
    model("recycling_bin", {"front": "recycling_bin_front", "side": "recycling_bin_side"}, [
        box([1, 0, 5], [15, 13, 16], "#side", "sewd"), flat([1, 0, 5], [15, 13, 16], "#front", "n"),
        box([0.7, 13, 4.7], [15.3, 14.2, 16], "#side", "nsewud"), box([2, 14.2, 7], [14, 15, 16], "#side", "nsewu")])
    facing_state("recycling_bin")
    item("recycling_bin")


HAND = {"gui": {"rotation": [20, 35, 0], "translation": [0, -0.5, 0], "scale": [1.35] * 3}, "ground": {"translation": [0, 2, 0], "scale": [0.5] * 3},
        "fixed": {"translation": [0, 2, 0], "scale": [1.0] * 3},
        "thirdperson_righthand": {"rotation": [10, 0, 0], "translation": [0, 4, 1], "scale": [0.55] * 3},
        "firstperson_righthand": {"rotation": [0, 20, 0], "translation": [1, 3, 0], "scale": [0.36] * 3}}
# Cans and bottles stand as tall as the forearm at that size (owner: "looks too big"), so they get their own.
DRINK = {**HAND, "thirdperson_righthand": {"rotation": [10, 0, 0], "translation": [0, 3, 1], "scale": [0.34] * 3},
         "firstperson_righthand": {"rotation": [0, 20, 0], "translation": [1, 3, 0], "scale": [0.24] * 3}}


def goods_models():
    side, lid = (0, 0, 10, 16), (10, 0, 16, 6)
    wrap = lambda a, b, uv=side: flat(a, b, "#art", "nsewud", uv, u={"uv": list(lid)}, d={"uv": list(lid)})
    can_parts = [wrap([5.3, 2.6, 5.3], [10.7, 12.4, 10.7]), wrap([5.8, 2, 5.8], [10.2, 2.6, 10.2], lid), wrap([5.8, 12.4, 5.8], [10.2, 13, 10.2], lid)]
    bottle = [wrap([5.4, 1, 5.4], [10.6, 10.5, 10.6]), wrap([6.2, 10.5, 6.2], [9.8, 12, 9.8], (0, 1, 10, 3)), wrap([6.7, 12, 6.7], [9.3, 14, 9.3], lid)]
    ball = [flat([a, y0, z0], [16 - a, y1, 16 - z0], "#art", "nsewud", (0, v, 16, v + 3))
            for a, y0, y1, z0, v in ((2.2, 2, 5.6, 5.4, 9), (3.6, 5.6, 8.6, 5.4, 6), (5, 8.6, 11, 5.6, 3), (6.4, 11, 12.8, 5.9, 0))]
    ball.append(flat([5.2, 1.9, 5.1], [10.8, 7.4, 10.9], "#art", "nsewd", (0, 13, 16, 16), u={"uv": [0, 13, 16, 16]}))
    bread = [flat([a, y0, a], [16 - a, y1, 16 - a], "#art", "nsewud", (0, 0, 16, max(3, (y1 - y0) * 1.4)), u={"uv": [0, 0, 16, 16]})
             for a, y0, y1 in ((3, 4, 5), (2, 5, 7.4), (2.8, 7.4, 9), (4.4, 9, 10))]
    crackers = [flat([4, 3.4, 6.8], [12, 12.6, 9.2], "#art", "nsewud", (0, 2, 16, 14)), flat([4, 2, 7.8], [12, 3.4, 8.2], "#art", "nsewd", (0, 14, 16, 16)),
                flat([4, 12.6, 7.8], [12, 14, 8.2], "#art", "nsewu", (0, 0, 16, 2))]
    for name in goods():
        parts = can_parts if name.endswith("_can") else bottle if name.endswith("_bottle") else {"rice_ball": ball, "melon_bread": bread, "rice_crackers": crackers}[name]
        model(name, {"art": f"{NS}:item/{name}"}, parts, display=DRINK if name.endswith(("_can", "_bottle")) else HAND, folder="item")


# ------------------------------------------------------------------ data

BLOCKS = ("escalator", "escalator_landing", "elevator_base", "elevator_shaft", "elevator_door", "elevator_panel", "vending_machine",
          "tea_vending_machine", "snack_vending_machine", "recycling_bin", "tactile_guide", "tactile_stop", "fare_gate", "line_sign", "exit_sign")
NAMES = {
    "block": {"escalator_landing": "Escalator Comb Plate", "elevator_base": "Elevator", "elevator_panel": "Elevator Call Panel",
              "vending_machine": "Drinks Vending Machine", "tactile_guide": "Tactile Paving (Bars)", "tactile_stop": "Tactile Paving (Dots)",
              "line_sign": "Hanging Line Sign", "exit_sign": "Hanging Exit Sign"},
    "item": {"green_tea_bottle": "Bottled Green Tea", "barley_tea_bottle": "Bottled Barley Tea", "coffee_can": "Canned Coffee",
             "melon_soda_can": "Melon Soda", "corn_soup_can": "Canned Corn Soup"},
}
TEXT = {
    "screen.projectzero.elevator.title": "Elevator", "screen.projectzero.vending.drinks": "DRINKS", "screen.projectzero.vending.tea": "TEA & COFFEE",
    "screen.projectzero.vending.snacks": "SNACKS", "screen.projectzero.vending.hot": "Hot", "screen.projectzero.vending.cold": "Cold",
    "message.projectzero.elevator.hint": "Press %s to choose a floor", "message.projectzero.elevator.basements": "Floors below ground: %s",
    "message.projectzero.escalator.up": "This escalator now runs up", "message.projectzero.escalator.down": "This escalator now runs down",
}


def data():
    mc, pz = "minecraft:", f"{NS}:"
    iron = {"I": mc + "iron_ingot"}
    shaped("escalator", ["I  ", "RI ", "NRI"], {**iron, "R": mc + "redstone", "N": pz + "brushed_steel"}, 4)
    shaped("escalator_landing", ["YYY", "III"], {**iron, "Y": mc + "yellow_dye"}, 3)
    shaped("elevator_base", ["ICI", "IPI", "RDR"], {**iron, "C": mc + "chain", "P": mc + "piston", "R": mc + "redstone_block", "D": mc + "daylight_detector"}, 1)
    shaped("elevator_shaft", ["I I", "   ", "I I"], iron, 16)
    shaped("elevator_door", ["II", "GI", "II"], {**iron, "G": mc + "glass_pane"}, 2)
    shaped("elevator_panel", ["N", "R", "B"], {"N": mc + "iron_nugget", "R": mc + "redstone", "B": mc + "stone_button"}, 2)
    for name, dye in (("vending_machine", "red_dye"), ("tea_vending_machine", "green_dye"), ("snack_vending_machine", "blue_dye")):
        shaped(name, ["IDI", "IGI", "IRI"], {**iron, "D": mc + dye, "R": mc + "redstone", "G": mc + "glass"}, 1, "vending_machine")
    shaped("recycling_bin", ["N N", "I I", "III"], {**iron, "N": mc + "iron_nugget"}, 1)
    shaped("tactile_guide", ["SSS", "SYS", "SSS"], {"S": pz + "paving_slabs", "Y": mc + "yellow_dye"}, 8)
    shaped("tactile_stop", ["SYS", "YSY", "SYS"], {"S": pz + "paving_slabs", "Y": mc + "yellow_dye"}, 5)
    shaped("fare_gate", ["NBN", "IRI", "I I"], {**iron, "N": mc + "iron_nugget", "B": mc + "light_blue_dye", "R": mc + "redstone"}, 2)
    shaped("line_sign", ["C C", "WGW"], {"C": mc + "chain", "W": mc + "white_dye", "G": mc + "glowstone"}, 4)
    shaped("exit_sign", ["C C", "YGY"], {"C": mc + "chain", "Y": mc + "yellow_dye", "G": mc + "glowstone"}, 4)
    for n in BLOCKS:
        loot(n, lower=n.endswith("vending_machine") or n == "elevator_door")
    table = sb.LOOT / "elevator_base.json"
    d = json.loads(table.read_text())
    d["pools"][0]["entries"][0]["conditions"] = [{"condition": "minecraft:block_state_property", "block": pz + "elevator_base", "properties": {"part": "0"}}]
    write_json(table, d)
    add_tag(TAGS / "block/mineable/pickaxe.json", BLOCKS)
    offers = lambda *rows: {"offers": [{"item": pz + i, "price": p, **({"hot": True} if hot else {})} for i, p, hot in rows]}
    menu = sb.RES / "data/projectzero/vending"
    write_json(menu / "drinks.json", offers(("melon_soda_can", 12, False), ("coffee_can", 12, False), ("green_tea_bottle", 14, False),
                                            ("coffee_can", 12, True), ("corn_soup_can", 15, True), ("barley_tea_bottle", 14, False)))
    write_json(menu / "tea.json", offers(("green_tea_bottle", 14, False), ("barley_tea_bottle", 14, False), ("coffee_can", 12, False),
                                         ("green_tea_bottle", 14, True), ("coffee_can", 12, True), ("corn_soup_can", 15, True)))
    write_json(menu / "snacks.json", offers(("rice_ball", 16, False), ("melon_bread", 18, False), ("rice_crackers", 10, False)))


def names():
    text = LANG.read_text(encoding="utf-8")
    want = {f"block.{NS}.{n}": NAMES["block"].get(n, n.replace("_", " ").title()) for n in BLOCKS}
    want.update({f"item.{NS}.{n}": NAMES["item"].get(n, n.replace("_", " ").title()) for n in goods()})
    want.update(TEXT)
    have = json.loads(text)
    old = f'"block.{NS}.vending_machine": "Vending Machine"'
    text = text.replace(old, old.replace('"Vending Machine"', '"Drinks Vending Machine"'))
    new = [f'  "{k}": {json.dumps(v)}' for k, v in want.items() if k not in have]
    if new:
        anchor = f'  "block.{NS}.asphalt_slab": "Asphalt Slab",\n'
        assert anchor in text
        text = text.replace(anchor, anchor + ",\n".join(new) + ",\n")
    LANG.write_text(text, encoding="utf-8")
    json.loads(text)


def main():
    steel = brushed(STEEL, 2)
    art = {"escalator_step": step_art(), "escalator_plate": plate_art(), "escalator_plate_side": plate_side(), "escalator_skirt": skirt_art(),
           "escalator_soffit": soffit_art(), "escalator_rubber": rubber_art(), "escalator_glass": glass_art(),
           "elevator_steel": paint(lambda x, y: steel(x, y)), "elevator_car_back": car_back(), "elevator_car_side": car_side(), "elevator_car_floor": car_floor(),
           "elevator_car_ceiling": car_ceiling(), "elevator_car_door": car_door(), "elevator_door_leaf": leaf_art(), "elevator_car_buttons": buttons_art(),
           "elevator_panel_plate": panel_art(), "elevator_button_up": call_button(True), "elevator_button_down": call_button(False),
           "elevator_pit": pit_art(), "elevator_display": black_art(), "vending_interior": interior_art(), "vending_price_strip": strip_art(),
           "vending_coin_plate": coin_art(), "vending_flap": flap_art(), "tactile_guide": tactile_base("guide"), "tactile_stop": tactile_base("stop"),
           "tactile_bump": tactile_top(), "fare_gate_side": gate_side(), "fare_gate_top": gate_top(), "fare_gate_reader": reader_art(),
           "fare_gate_lamp": gate_lamp(), "recycling_bin_front": bin_front(), "recycling_bin_side": bin_side(),
           "line_sign": line_sign_art(), "exit_sign": exit_sign_art()}
    for n in MACHINES:
        art.update({f"{n}_side": machine_side(n), f"{n}_front": machine_front(n), f"{n}_header": machine_header(n)})
    for name, im in art.items():
        save_png(im, TEX / f"{name}.png")
    for name, im in goods().items():
        save_png(im, ITEM_TEX / f"{name}.png")
    escalators()
    elevators()
    for n in MACHINES:
        machine(n)
    fittings()
    goods_models()
    data()
    names()
    print(f"{len(BLOCKS)} blocks, {len(goods())} items, {len(art) + len(goods())} textures written")


if __name__ == "__main__":
    main()
