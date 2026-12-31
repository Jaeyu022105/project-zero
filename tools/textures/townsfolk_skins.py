"""Generate the townsfolk, NPC guild and story party skins (64x64, player layout).

Jaime (2026-12-14): the NPC skin pool was too repetitive (every resident wore one of three lounge-hunter
skins). This builds a cast from parts instead: skin tones, faces, hair styles and colours, beards, age,
and job outfits with their own tools and wear (flour on the baker, soot on the smith, straw on the
stablehand). Each job gets several people; the three NPC guilds get their own colours; the Act II party
(Corwin, Tamsin, Garrick, Wren) get fixed looks.

Every look is our own; nothing is traced from a reference.

Run from the repo root:
    python tools/textures/townsfolk_skins.py [--preview out.png]
It writes the PNGs and the generated Java table client/NpcSkins.java (never hand-edit that file).
"""
from __future__ import annotations

import random
import sys
from pathlib import Path

from PIL import Image

sys.path.insert(0, str(Path(__file__).parent))
from association_npcs import SIDES, Skin, hexc, mul, preview  # noqa: E402
from pz_art import save  # noqa: E402

TEX = Path("src/main/resources/assets/projectzero/textures/entity")
JAVA = Path("src/main/java/com/projectzero/client/NpcSkins.java")
PER_JOB = 5
PER_GUILD = 5
CLEAR = (0, 0, 0, 0)

# ---------------------------------------------------------------- palettes

SKIN_TONES = [  # shadow, mid, light
    ("8a5a3c", "a8724f", "bf8a66"), ("5e3a26", "754a32", "8c5c40"), ("c58f6c", "e0ac88", "efc4a3"),
    ("d39f7f", "ecc1a0", "f7d8bf"), ("a06a45", "be8558", "d49e72"), ("43291c", "573626", "6c4632"),
    ("b88763", "d6a47c", "e8bd98"), ("c99a73", "e3b48c", "f2cba7"), ("7a4b2e", "93603f", "a97553"),
]
HAIR = [
    "1d1612", "2e2018", "4a3020", "6b4428", "8a5a2e", "a8743a", "c79b55", "e0c28a",
    "8c3a1e", "b0532a", "3a2a24", "15141a",
]
GREY_HAIR = ["8b8780", "b3afa6", "d8d4cc"]
IRIS = ["5a3a22", "3b2a1c", "4f6a3a", "3e6680", "6d7a86", "7a5a2a", "2d2a26", "5d7f5a"]


def tone(h3):
    return [hexc(h) for h in h3]


def ramp3(c):
    return [mul(c, 0.72), c, mul(c, 1.22)]


# ---------------------------------------------------------------- texture helpers

def h01(x, y, seed):
    n = (x * 374761393 + y * 668265263 + seed * 2246822519) & 0xFFFFFFFF
    n = ((n ^ (n >> 13)) * 1274126177) & 0xFFFFFFFF
    return ((n ^ (n >> 16)) & 0xFFFF) / 65535.0


class Npc(Skin):
    """Skin with cloth-noise fills and wear marks on top of the shared association helpers."""

    def __init__(self, slim, seed):
        super().__init__(slim)
        self.seed = seed

    def cloth(self, part, c, faces=("top", "bottom", "right", "front", "left", "back"), rough=0.08, rows=None):
        for f in faces:
            fx, fy, fw, fh = self.p[part][f]
            y0, y1 = (0, fh - 1) if rows is None else rows
            for y in range(max(0, y0), min(fh - 1, y1) + 1):
                for x in range(fw):
                    n = 0.6 * h01((fx + x) // 2, (fy + y) // 2, self.seed) + 0.4 * h01(fx + x, fy + y, self.seed + 7)
                    self.dot(part, f, x, y, mul(c, 1 - rough / 2 + rough * n))

    def sprinkle(self, part, faces, c, chance, rows=(0, 99), seed=0):
        for f in faces:
            fx, fy, fw, fh = self.p[part][f]
            for y in range(max(0, rows[0]), min(fh - 1, rows[1]) + 1):
                for x in range(fw):
                    px = self.px[fx + x, fy + y]
                    if px[3] and h01(fx + x, fy + y, self.seed + 31 + seed) < chance:
                        self.dot(part, f, x, y, c)

    def folds(self, part, c, faces=("front", "back"), rows=(7, 11), count=2):
        rnd = random.Random(self.seed * 13 + len(part))
        for f in faces:
            w, h = self.size(part, f)
            for _ in range(count):
                x = rnd.randrange(w)
                for y in range(rows[0] + rnd.randrange(2), rows[1] + 1):
                    px = self.px[self.p[part][f][0] + x, self.p[part][f][1] + y]
                    if px[3]:
                        self.dot(part, f, x, y, mul(px, 0.86))

    def bands(self, part, y0, y1, c, faces=SIDES):
        for f in faces:
            w, _ = self.size(part, f)
            for y in range(y0, y1 + 1):
                for x in range(w):
                    n = h01(self.p[part][f][0] + x, self.p[part][f][1] + y, self.seed + 3)
                    self.dot(part, f, x, y, mul(c, 0.96 + 0.08 * n))


# ---------------------------------------------------------------- heads

def face(s, skin, hair, iris, look):
    """Skin, brows, eyes, nose, mouth; the hair style and beard come after."""
    s.cloth("head", skin[1], rough=0.05)
    s.rect("head", "bottom", 0, 0, 7, 7, skin[0])
    for f in ("right", "left"):
        s.dot("head", f, 3, 4, skin[0])                       # ear
        s.dot("head", f, 3, 5, skin[0])
        s.dot("head", f, 4, 4, mul(skin[1], 0.92))
    s.rect("head", "front", 0, 7, 7, 7, mul(skin[1], 0.93))   # jaw shade
    s.rect("head", "front", 1, 7, 6, 7, skin[0])
    s.dot("head", "front", 0, 6, mul(skin[1], 0.95))
    s.dot("head", "front", 7, 6, mul(skin[1], 0.95))
    # eyes (2 px each: white + iris); narrow eyes for some, a glint for younger faces
    white = hexc("efeae2") if look["age"] < 2 else hexc("e2dcd2")
    ey = 4
    for x0, inner in ((1, 2), (5, 5)):
        outer = x0 if x0 == 1 else 6
        s.dot("head", "front", outer, ey, white)
        s.dot("head", "front", inner, ey, iris)
    if look["narrow"]:
        s.dot("head", "front", 1, ey, mul(skin[1], 0.9))
        s.dot("head", "front", 6, ey, mul(skin[1], 0.9))
    brow = mul(hair[0], 0.9) if look["age"] < 2 else mul(hair[1], 1.05)
    by = 3
    if look["brow"] == "heavy":
        s.rect("head", "front", 1, by, 2, by, brow)
        s.rect("head", "front", 5, by, 6, by, brow)
    elif look["brow"] == "arched":
        s.dot("head", "front", 2, by, brow)
        s.dot("head", "front", 1, by, mul(skin[1], 0.88))
        s.dot("head", "front", 5, by, brow)
        s.dot("head", "front", 6, by, mul(skin[1], 0.88))
    else:
        s.dot("head", "front", 1, by, brow)
        s.dot("head", "front", 2, by, brow)
        s.dot("head", "front", 5, by, brow)
        s.dot("head", "front", 6, by, brow)
    # nose: a shadow under and beside it
    s.dot("head", "front", 3 + look["nose"], 5, skin[0])
    if look["nose_big"]:
        s.dot("head", "front", 4 - look["nose"], 5, mul(skin[0], 1.08))
    s.dot("head", "front", 3, 4, mul(skin[1], 1.04))
    s.dot("head", "front", 4, 4, mul(skin[1], 1.04))
    # mouth
    lip = mul((skin[0][0], int(skin[0][1] * 0.8), int(skin[0][2] * 0.8), 255), 0.95)
    if look["mouth"] == "smile":
        s.rect("head", "front", 3, 6, 4, 6, lip)
        s.dot("head", "front", 2, 6, mul(skin[1], 0.9))
        s.dot("head", "front", 5, 6, mul(skin[1], 0.9))
    elif look["mouth"] == "wide":
        s.rect("head", "front", 2, 6, 5, 6, lip)
    else:
        s.rect("head", "front", 3, 6, 4, 6, mul(lip, 1.08))
    if look["blush"]:
        s.dot("head", "front", 1, 5, mul(hexc("e39a86"), skin[1][0] / 236))
        s.dot("head", "front", 6, 5, mul(hexc("e39a86"), skin[1][0] / 236))
    if look["age"] >= 1:                                    # lines under the eyes, deeper with age
        s.dot("head", "front", 1, 5, mul(skin[1], 0.9))
        s.dot("head", "front", 6, 5, mul(skin[1], 0.9))
    if look["age"] >= 2:
        s.dot("head", "front", 2, 6, mul(skin[1], 0.86))
        s.dot("head", "front", 5, 6, mul(skin[1], 0.86))
        s.dot("head", "front", 3, 2, mul(skin[1], 0.93))
        s.dot("head", "front", 4, 2, mul(skin[1], 0.93))
    if look["freckles"]:
        for x, y in ((1, 5), (2, 5), (5, 5), (6, 5)):
            s.dot("head", "front", x, y, mul(skin[1], 0.84))
    if look["scar"]:
        s.dot("head", "front", 5, 3, mul(skin[2], 1.05))
        s.dot("head", "front", 6, 4, mul(skin[2], 1.05))
        s.dot("head", "front", 6, 5, mul(skin[2], 1.05))


def hair_style(s, hair, style, skin):
    """Hair on the head and the outer (hat) layer; the outer layer gives it volume."""
    hs = lambda part, f, x0, y0, x1, y1, k=1: s.rect(part, f, x0, y0, x1, y1, mul(hair[1], k))  # noqa: E731
    if style == "bald":
        for f in ("right", "left"):
            s.rect("head", f, 4, 3, 7, 5, hair[1])
        s.rect("head", "back", 0, 3, 7, 5, hair[1])
        s.dot("head", "top", 3, 3, mul(skin[1], 1.1))      # shine
        s.dot("head", "top", 4, 2, mul(skin[1], 1.08))
        return
    s.cloth("head", hair[1], ("top",), rough=0.14)
    s.cloth("head", hair[1], ("back",), rough=0.14, rows=(0, 5))
    for f in ("right", "left"):
        s.cloth("head", hair[1], (f,), rough=0.14, rows=(0, 2))
        s.rect("head", f, 5, 3, 7, 4, hair[1])
    s.rect("head", "front", 0, 0, 7, 0, hair[1])
    s.dot("head", "front", 0, 1, hair[1])
    s.dot("head", "front", 7, 1, hair[1])
    if style == "buzz":
        s.cloth("head", mul(hair[1], 0.9), ("top",), rough=0.25)
        s.rect("head", "front", 0, 0, 7, 0, mul(hair[1], 0.85))
        return
    if style in ("side", "long", "braid", "ponytail", "bun"):
        s.rect("head", "front", 0, 1, 4, 1, hair[1])
        s.dot("head", "front", 0, 2, hair[1])
        s.rect("head", "front", 1, 0, 3, 0, hair[2])
    if style == "fringe":
        s.rect("head", "front", 0, 1, 7, 1, hair[1])
        for x in (0, 2, 3, 5, 7):
            s.dot("head", "front", x, 2, hair[1] if x % 2 else hair[0])
        s.rect("head", "front", 2, 0, 5, 0, hair[2])
    if style == "crop":
        s.rect("head", "front", 1, 0, 6, 0, hair[2])
        s.dot("head", "front", 2, 1, hair[1])
    if style == "curly":
        for x in range(8):
            s.dot("head", "front", x, 1, hair[(x % 2) * 2])
        for f in ("top", "right", "left", "back"):
            w, h = s.size("hat", f)
            for y in range(h if f == "top" else 4):
                for x in range(w):
                    if h01(x, y + 9 * len(f), s.seed) < 0.75:
                        s.dot("hat", f, x, y, hair[0] if (x + y) % 3 == 0 else hair[1] if (x + y) % 3 == 1 else hair[2])
        for x in range(8):
            if x % 2 == 0:
                s.dot("hat", "front", x, 0, hair[1])
    # crown highlight and parting
    s.dot("head", "top", 2, 3, hair[2])
    s.dot("head", "top", 3, 2, hair[2])
    s.dot("head", "top", 5, 4, hair[0])
    if style in ("long", "braid"):
        for f in ("right", "left"):
            s.rect("hat", f, 3, 2, 7, 7, hair[1])
            s.rect("hat", f, 4, 7, 7, 7, hair[0])
            s.dot("hat", f, 3, 7, CLEAR)
        s.rect("hat", "back", 0, 1, 7, 7, hair[1])
        s.rect("hat", "back", 2, 1, 2, 7, hair[0])
        s.rect("hat", "back", 5, 1, 5, 7, hair[0])
        s.rect("hat", "front", 0, 2, 0, 7, hair[1])           # locks framing the face
        s.rect("hat", "front", 7, 2, 7, 7, hair[1])
        s.rect("hat", "front", 0, 1, 7, 1, hair[1])
        s.rect("hat", "front", 1, 1, 4, 1, hair[2])
        s.rect("hat", "top", 0, 0, 7, 7, hair[1])
        s.rect("hat", "top", 2, 2, 4, 3, hair[2])
        if style == "braid":                                  # braid down the back of the body layer
            for y in range(0, 7):
                s.dot("jacket", "back", 3 + (y % 2), y, hair[1] if y % 2 else hair[2])
                s.dot("jacket", "back", 4 - (y % 2), y, hair[0])
            s.dot("jacket", "back", 3, 7, hexc("8a2a2a"))
    if style == "ponytail":
        s.rect("hat", "back", 3, 2, 4, 7, hair[1])
        s.dot("hat", "back", 3, 3, hair[2])
        s.dot("hat", "back", 3, 2, hexc("6a2b2b"))
        s.dot("hat", "back", 4, 2, hexc("6a2b2b"))
        s.rect("jacket", "back", 3, 0, 4, 2, hair[1])
        s.dot("jacket", "back", 4, 1, hair[0])
    if style == "bun":
        s.rect("hat", "back", 2, 1, 5, 3, hair[1])
        s.rect("hat", "back", 3, 1, 4, 2, hair[2])
        s.rect("hat", "top", 2, 6, 5, 7, hair[1])
    # back of the head: darker underside where it meets the neck
    s.rect("head", "back", 0, 5, 7, 5, hair[0])
    s.rect("head", "back", 1, 6, 6, 6, hair[0] if style in ("long", "braid", "curly") else skin[0])


def beard(s, hair, kind, skin):
    b0, b1 = mul(hair[1], 0.85), hair[1]
    if kind == "stubble":
        for x in range(8):
            for y in (6, 7):
                if h01(x, y, s.seed + 5) < 0.45:
                    s.dot("head", "front", x, y, mul(skin[1], 0.78))
        return
    if kind in ("moustache", "goatee", "full"):
        s.rect("head", "front", 2, 5, 5, 5, b1)
        s.dot("head", "front", 3, 5, mul(skin[0], 0.9))
        s.dot("head", "front", 4, 5, b0)
    if kind == "goatee":
        s.rect("head", "front", 3, 7, 4, 7, b1)
        s.dot("head", "front", 3, 6, mul(skin[0], 0.85))
        s.dot("head", "front", 4, 6, b0)
    if kind == "full":
        s.rect("head", "front", 0, 5, 1, 7, b1)
        s.rect("head", "front", 6, 5, 7, 7, b1)
        s.rect("head", "front", 2, 6, 5, 7, b1)
        s.rect("head", "front", 3, 6, 4, 6, mul(skin[0], 0.8))
        for f in ("right", "left"):
            s.rect("head", f, 0, 5, 3, 7, b1)
        s.rect("head", "bottom", 0, 0, 7, 3, b0)
        s.rect("hat", "front", 1, 7, 6, 7, b0)                # beard hangs a little proud of the chin
        s.dot("hat", "front", 2, 7, b1)
        s.dot("hat", "front", 5, 7, b1)


# ---------------------------------------------------------------- headwear

def headwear(s, kind, c, trim=None):
    if kind is None:
        return
    d, m, l = ramp3(c)
    t = trim or mul(c, 0.6)
    if kind == "straw":                                        # wide straw hat: crown + brim ring
        for f in ("top",):
            s.cloth("hat", m, (f,), rough=0.2)
        for f in SIDES:
            w, _ = s.size("hat", f)
            for x in range(w):
                s.dot("hat", f, x, 0, l if x % 2 else m)
                s.dot("hat", f, x, 1, t)
                s.dot("hat", f, x, 2, d if x % 3 else m)
    elif kind == "cap":                                        # flat cap, peak over the brow
        s.cloth("hat", m, ("top",), rough=0.15)
        for f in SIDES:
            w, _ = s.size("hat", f)
            s.rect("hat", f, 0, 0, w - 1, 1, m)
        s.rect("hat", "front", 0, 1, 7, 1, d)
        s.rect("hat", "front", 1, 2, 6, 2, mul(d, 0.8))
    elif kind == "kerchief":
        s.cloth("hat", m, ("top",), rough=0.12)
        for f in SIDES:
            w, _ = s.size("hat", f)
            s.rect("hat", f, 0, 0, w - 1, 1, m)
        s.rect("hat", "front", 0, 1, 7, 1, l)
        s.rect("hat", "back", 3, 2, 4, 3, d)                   # knot
        s.dot("hat", "back", 2, 3, m)
        s.dot("hat", "back", 5, 3, m)
    elif kind == "baker":
        s.rect("hat", "top", 0, 0, 7, 7, l)
        for f in SIDES:
            w, _ = s.size("hat", f)
            s.rect("hat", f, 0, 0, w - 1, 2, l)
            s.rect("hat", f, 0, 2, w - 1, 2, m)
            s.dot("hat", f, 1, 0, m)
    elif kind == "helm":                                       # open kettle helm with a rim
        s.cloth("hat", m, ("top",), rough=0.1)
        s.dot("hat", "top", 3, 3, l)
        s.dot("hat", "top", 4, 3, l)
        for f in SIDES:
            w, _ = s.size("hat", f)
            s.rect("hat", f, 0, 0, w - 1, 2, m)
            s.rect("hat", f, 0, 0, w - 1, 0, l)
            s.rect("hat", f, 0, 3, w - 1, 3, d)
        s.rect("hat", "front", 3, 3, 4, 5, d)                  # nasal bar
        for f in ("right", "left"):
            s.rect("hat", f, 1, 4, 3, 6, d)                    # cheek guards
    elif kind == "uniform_cap":
        s.rect("hat", "top", 0, 0, 7, 7, m)
        s.dot("hat", "top", 3, 2, l)
        for f in SIDES:
            w, _ = s.size("hat", f)
            s.rect("hat", f, 0, 0, w - 1, 1, m)
            s.rect("hat", f, 0, 2, w - 1, 2, t)
        s.rect("hat", "front", 0, 3, 7, 3, mul(hexc("1a1a1e"), 1.0))
        s.rect("hat", "front", 3, 1, 4, 1, hexc("d8b45a"))     # brass badge
    elif kind == "hood":
        s.cloth("hat", m, ("top", "back", "right", "left"), rough=0.12)
        s.rect("hat", "back", 0, 7, 7, 7, d)
        for f in ("right", "left"):
            s.rect("hat", f, 0, 0, 0, 7, d)
        s.rect("hat", "front", 0, 0, 7, 1, m)
        s.rect("hat", "front", 0, 0, 0, 7, m)
        s.rect("hat", "front", 7, 0, 7, 7, m)
        s.rect("hat", "front", 1, 1, 6, 1, d)
        s.rect("hat", "front", 0, 7, 7, 7, d)
        s.rect("hat", "front", 1, 7, 6, 7, CLEAR)
    elif kind == "circlet":
        for f in SIDES:
            w, _ = s.size("hat", f)
            s.rect("hat", f, 0, 2, w - 1, 2, m)
        s.dot("hat", "front", 3, 2, l)
        s.dot("hat", "front", 4, 2, t)


# ---------------------------------------------------------------- clothes

def trousers(s, c, boot, boot_from=9, tuck=True):
    for side in ("rleg", "lleg"):
        s.cloth(side, c, rough=0.1)
        s.bands(side, boot_from, 11, boot)
        s.rect(side, "front", 0, boot_from, 3, boot_from, mul(boot, 1.18))   # boot top highlight
        s.fill(side, mul(boot, 0.6), ("bottom",))
        s.rect(side, "front", 0, 11, 3, 11, mul(boot, 0.7))
        s.dot(side, "front", 1, 4, mul(c, 0.86))                            # knee crease
        s.dot(side, "front", 2, 5, mul(c, 0.9))
    if tuck:
        for side in ("rpant", "lpant"):
            for f in SIDES:
                w, _ = s.size(side, f)
                s.rect(side, f, 0, boot_from - 1, w - 1, boot_from - 1, mul(boot, 1.05))
    s.dot("rleg", "right", 1, 2, mul(c, 0.92))


def skirt(s, c, hem=10):
    """Long skirt or robe: legs share the cloth; the pants layer flares the hem."""
    for side in ("rleg", "lleg"):
        s.cloth(side, c, rough=0.1)
        s.bands(side, 11, 11, hexc("2a2220"))
        s.fill(side, hexc("2a2220"), ("bottom",))
    for side in ("rpant", "lpant"):
        for f in SIDES:
            w, _ = s.size(side, f)
            for y in range(4, hem + 1):
                for x in range(w):
                    s.dot(side, f, x, y, mul(c, 0.92 + 0.1 * h01(x, y + len(f), s.seed + 17)))
            s.rect(side, f, 0, hem, w - 1, hem, mul(c, 0.78))
    s.folds("rleg", c, ("front",), (4, 10), 1)
    s.folds("lleg", c, ("front",), (4, 10), 1)


def shirt(s, c, sleeve="full", skin=None, collar=None):
    s.cloth("body", c, rough=0.09)
    s.folds("body", c)
    for a in ("rarm", "larm"):
        s.cloth(a, c, rough=0.09)
        if sleeve == "rolled":
            s.bands(a, 4, 4, mul(c, 1.12))
            s.bands(a, 5, 11, skin[1])
            s.dot(a, "front", 0, 7, mul(skin[1], 0.94))
        elif sleeve == "short":
            s.bands(a, 3, 3, mul(c, 0.85))
            s.bands(a, 4, 11, skin[1])
        else:
            s.bands(a, 9, 9, mul(c, 0.82))
            s.bands(a, 10, 11, skin[1])
        s.rect(a, "bottom", 0, 0, s.aw - 1, 3, skin[1])
        s.rect(a, "front", 0, 11, s.aw - 1, 11, skin[0])               # knuckles
    s.rect("body", "front", 2, 0, 5, 0, collar or mul(c, 0.8))         # neckline
    s.rect("body", "front", 3, 1, 4, 1, skin[0] if skin else mul(c, 0.8))


def gloves(s, c, from_row=9):
    for a in ("rarm", "larm"):
        s.bands(a, from_row, 11, c)
        s.bands(a, from_row, from_row, mul(c, 1.2))
        s.rect(a, "bottom", 0, 0, s.aw - 1, 3, mul(c, 0.8))


def belt(s, c, row=7, buckle=hexc("b08a3c")):
    s.bands("body", row, row, c)
    s.dot("body", "front", 3, row, buckle)
    s.dot("body", "front", 4, row, mul(buckle, 0.75))


def apron(s, c, bib=True, top=1, rows=(4, 11), strap=None):
    """Apron over the front; the jacket layer carries the lower part so it stands off the legs."""
    strap = strap or mul(c, 0.8)
    if bib:
        s.cloth("body", c, ("front",), rough=0.08)
        for y in range(top, 4):
            s.rect("body", "front", 0, y, 0, y, s.px[s.p["body"]["front"][0], s.p["body"]["front"][1] + y])
        s.rect("body", "front", 2, top, 5, rows[0], c)
        s.rect("body", "front", 1, rows[0], 6, 11, c)
        s.rect("body", "front", 2, top, 2, top, strap)
        s.rect("body", "front", 5, top, 5, top, strap)
        s.rect("body", "top", 2, 3, 2, 3, strap)
        s.rect("body", "top", 5, 3, 5, 3, strap)
        s.rect("body", "back", 2, 0, 2, 5, strap)               # straps cross at the back
        s.rect("body", "back", 5, 0, 5, 5, strap)
        s.rect("body", "back", 1, 6, 6, 6, strap)
        s.dot("body", "back", 3, 7, strap)
        s.dot("body", "back", 4, 7, strap)
    else:
        s.rect("body", "front", 1, rows[0], 6, 11, c)
        s.bands("body", rows[0], rows[0], strap)
    w = s.size("jacket", "front")[0]
    for y in range(8, 12):
        for x in range(1, w - 1):
            s.dot("jacket", "front", x, y, mul(c, 0.94 + 0.08 * h01(x, y, s.seed + 23)))
    s.rect("jacket", "front", 1, 11, w - 2, 11, mul(c, 0.82))
    for f in ("right", "left"):
        s.dot("jacket", f, 0 if f == "right" else 3, 8, mul(c, 0.8))
    for a in ("rleg", "lleg"):                                 # apron skirt over the thighs
        s.rect(a, "front", 0 if a == "lleg" else 1, 0, 3 if a == "lleg" else 3, 5, c)
        s.rect(a, "front", 0, 5, 3, 5, mul(c, 0.8))
    s.rect("rleg", "front", 0, 0, 0, 5, c)


def vest(s, c, trim=None, buttons=hexc("c9a85a")):
    d, m, l = ramp3(c)
    for f in ("right", "left", "back"):
        s.cloth("body", m, (f,), rough=0.08, rows=(0, 8))
    # V opening: wide at the collar, closed to two pixels of shirt below the chest
    for y in range(0, 9):
        gap = 2 if y < 3 else 1 if y < 5 else 0
        for x in range(8):
            if x < 3 - gap or x > 4 + gap:
                s.dot("body", "front", x, y, mul(m, 0.96 + 0.08 * h01(x, y, s.seed + 61)))
        s.dot("body", "front", 2 - gap, y, l if y < 5 else m)
        s.dot("body", "front", 5 + gap, y, d)
    if True:
        s.rect("body", "front", 3, 5, 4, 8, m)
        s.rect("body", "front", 4, 5, 4, 8, d)
    for y in (5, 7):
        s.dot("body", "front", 3, y, buttons)
    s.rect("body", "front", 0, 8, 7, 8, d)
    s.dot("body", "front", 1, 4, d)                            # pocket
    s.dot("body", "front", 1, 5, mul(d, 0.9))
    if trim:
        for y in range(0, 5):
            gap = 2 if y < 3 else 1
            s.dot("body", "front", 2 - gap, y, trim)
            s.dot("body", "front", 5 + gap, y, trim)


def suspenders(s, c):
    for x in (2, 5):
        s.rect("body", "front", x, 0, x, 7, c)
        s.rect("body", "back", x, 0, x, 7, c)
    s.dot("body", "front", 2, 6, hexc("b09040"))
    s.dot("body", "front", 5, 6, hexc("b09040"))


def coat(s, c, trim=None, open_front=True, tails=True, buttons=hexc("c9a85a"), skin=None, inner=None):
    d, m, l = ramp3(c)
    s.cloth("body", m, rough=0.08)
    s.folds("body", m)
    for a in ("rarm", "larm"):
        s.cloth(a, m, rough=0.08)
        s.bands(a, 9, 9, trim or d)
        s.bands(a, 10, 11, skin[1])
        s.rect(a, "bottom", 0, 0, s.aw - 1, 3, skin[1])
        s.rect(a, "top", 0, 0, s.aw - 1, 3, l)
    if open_front:
        s.rect("body", "front", 3, 0, 4, 11, inner or mul(c, 0.6))
        s.rect("body", "front", 2, 0, 2, 3, trim or l)
        s.rect("body", "front", 5, 0, 5, 3, trim or l)
    else:
        s.rect("body", "front", 3, 0, 3, 11, d)
        for y in (2, 4, 6, 8):
            s.dot("body", "front", 4, y, buttons)
        s.rect("body", "front", 2, 0, 5, 0, trim or d)        # stand collar
    if tails:
        for f in ("back", "right", "left"):
            w, _ = s.size("jacket", f)
            for y in range(8, 12):
                for x in range(w):
                    s.dot("jacket", f, x, y, mul(m, 0.95 + 0.08 * h01(x, y + len(f), s.seed + 41)))
            s.rect("jacket", f, 0, 11, w - 1, 11, d)
        s.rect("jacket", "back", 3, 9, 4, 11, CLEAR)          # vent
        s.rect("jacket", "front", 0, 8, 2, 11, m)
        s.rect("jacket", "front", 5, 8, 7, 11, m)
        s.rect("jacket", "front", 0, 11, 2, 11, d)
        s.rect("jacket", "front", 5, 11, 7, 11, d)


def tabard(s, c, emblem=None, trim=None):
    d, m, l = ramp3(c)
    for f in ("front", "back"):
        s.cloth("body", m, (f,), rough=0.07)
        s.rect("body", f, 0, 0, 1, 11, s.px[s.p["body"][f][0] + 0, s.p["body"][f][1] + 0])
    for f in ("front", "back"):
        s.rect("body", f, 2, 0, 5, 11, m)
        s.rect("body", f, 2, 0, 2, 11, trim or l)
        s.rect("body", f, 5, 0, 5, 11, trim or d)
        s.rect("jacket", f, 2, 8, 5, 11, m)
        s.rect("jacket", f, 2, 11, 5, 11, d)
    if emblem:
        emblem(s)


def chainmail(s, base):
    d, m, l = ramp3(base)
    for part in ("body",):
        for f in ("front", "back", "right", "left", "top"):
            w, h = s.size(part, f)
            for y in range(h):
                for x in range(w):
                    s.dot(part, f, x, y, l if (x + y) % 2 == 0 else d if (x + 2 * y) % 3 == 0 else m)
    for a in ("rarm", "larm"):
        for f in ("front", "back", "right", "left", "top"):
            w, h = s.size(a, f)
            for y in range(0, 5):
                for x in range(w):
                    s.dot(a, f, x, y, l if (x + y) % 2 == 0 else m)


def pauldrons(s, c):
    d, m, l = ramp3(c)
    for sl in ("rsleeve", "lsleeve"):
        for f in SIDES:
            w, _ = s.size(sl, f)
            s.rect(sl, f, 0, 0, w - 1, 2, m)
            s.rect(sl, f, 0, 0, w - 1, 0, l)
            s.rect(sl, f, 0, 3, w - 1, 3, d)
        s.rect(sl, "top", 0, 0, s.aw - 1, 3, l)


def dust(s, c, chance, parts=("body", "rarm", "larm", "rleg", "lleg"), rows=(0, 99), seed=0):
    for p in parts:
        s.sprinkle(p, ("front", "right", "left", "back"), c, chance, rows, seed)


def tool_belt(s, leather):
    belt(s, leather, row=8)
    s.rect("jacket", "right", 0, 8, 3, 10, mul(leather, 1.1))     # pouch on the hip
    s.rect("jacket", "right", 1, 9, 2, 9, mul(leather, 0.8))
    s.dot("jacket", "right", 1, 7, hexc("8a8f96"))                # hammer handle sticks up
    s.dot("jacket", "right", 1, 6, hexc("5a4030"))


def satchel(s, leather):
    for y in range(0, 9):
        s.dot("body", "front", min(7, 1 + y * 6 // 8), y, mul(leather, 1.1))
    s.rect("body", "left", 0, 7, 3, 10, leather)
    s.rect("jacket", "left", 0, 7, 3, 10, mul(leather, 1.12))
    s.rect("jacket", "left", 0, 7, 3, 7, mul(leather, 0.8))


def towel(s, c):
    s.rect("jacket", "top", 0, 0, 2, 3, c)
    s.rect("jacket", "front", 0, 0, 1, 4, c)
    s.rect("jacket", "back", 6, 0, 7, 3, c)
    s.dot("jacket", "front", 0, 4, mul(c, 0.85))
    s.dot("jacket", "front", 1, 2, mul(c, 0.9))


def scarf(s, c):
    for f in SIDES:
        w, _ = s.size("jacket", f)
        s.rect("jacket", f, 0, 0, w - 1, 1, c)
    s.rect("jacket", "front", 5, 2, 6, 4, mul(c, 0.9))
    s.dot("jacket", "front", 5, 5, mul(c, 0.75))


def cloak(s, c, trim=None):
    d, m, l = ramp3(c)
    for f in ("back", "right", "left"):
        w, h = s.size("jacket", f)
        for y in range(h):
            for x in range(w):
                s.dot("jacket", f, x, y, mul(m, 0.93 + 0.1 * h01(x, y + len(f), s.seed + 51)))
        s.rect("jacket", f, 0, h - 1, w - 1, h - 1, trim or d)
    for x in (1, 4, 6):
        s.rect("jacket", "back", x, 3, x, 10, d)
    s.rect("jacket", "top", 0, 0, 7, 3, m)
    s.rect("jacket", "front", 0, 0, 7, 1, m)
    s.rect("jacket", "front", 0, 0, 0, 11, m)
    s.rect("jacket", "front", 7, 0, 7, 11, m)
    s.dot("jacket", "front", 3, 1, hexc("c9a85a"))
    s.dot("jacket", "front", 4, 1, hexc("c9a85a"))


# ---------------------------------------------------------------- a person

def person(seed, slim=None, age=None):
    rnd = random.Random(seed)
    slim = rnd.random() < 0.45 if slim is None else slim
    age = (rnd.choices((0, 1, 2), (5, 4, 2))[0]) if age is None else age
    skin = tone(rnd.choice(SKIN_TONES))
    hc = hexc(rnd.choice(GREY_HAIR)) if age == 2 and rnd.random() < 0.75 else hexc(rnd.choice(HAIR))
    if age == 1 and rnd.random() < 0.3:
        hc = mul(hc, 1.15)
    hair = ramp3(hc)
    styles = ["long", "braid", "ponytail", "bun", "side", "fringe", "curly", "crop"] if slim else \
        ["crop", "side", "fringe", "buzz", "curly", "bald" if age else "crop", "ponytail", "side"]
    look = dict(
        age=age, narrow=rnd.random() < 0.25, brow=rnd.choice(("heavy", "arched", "plain")),
        nose=rnd.choice((0, 1)), nose_big=rnd.random() < 0.35 and not slim,
        mouth=rnd.choice(("smile", "flat", "wide", "smile")), blush=slim and rnd.random() < 0.5,
        freckles=rnd.random() < 0.15, scar=rnd.random() < 0.08,
        style=rnd.choice(styles), beard=None if slim else rnd.choice((None, None, "stubble", "moustache", "goatee", "full")),
    )
    if age == 2 and look["style"] in ("fringe", "curly"):
        look["style"] = "side"
    return rnd, slim, skin, hair, hexc(rnd.choice(IRIS)), look


def head(s, skin, hair, iris, look, hat=None):
    face(s, skin, hair, iris, look)
    hair_style(s, hair, look["style"] if hat not in ("helm", "hood") else "crop", skin)
    if look["beard"]:
        beard(s, hair, look["beard"], skin)


# ---------------------------------------------------------------- outfits per job

EARTH = ["6b5a3e", "7a6a4a", "5c4a36", "84704f", "4e5a3a", "6a6a52"]
LINEN = ["d8ccb0", "c9b998", "e2d8c2", "b8ad92", "cfc4aa"]
DYES = ["7a3b2e", "3e5a7a", "4f6b3c", "7a6a2e", "5a3e6a", "8a5a2a", "2e5a5a", "8a3e4e"]
LEATHER = ["5a3a24", "6e4a2c", "4a2e1e", "7a5434", "3e2a1c"]
BOOTS = ["2e2018", "3a2a1e", "1f1a16", "4a3424"]


def H(rnd, pool):
    return hexc(rnd.choice(pool))


def dress(job, seed, slim=None, age=None):
    rnd, slim, skin, hair, iris, look = person(seed, slim, age)
    s = Npc(slim, seed)
    hat = None
    boot = H(rnd, BOOTS)
    if job == "farmer":
        shirt(s, H(rnd, LINEN), "rolled", skin)
        if rnd.random() < 0.5:
            suspenders(s, H(rnd, LEATHER))
        else:
            vest(s, H(rnd, EARTH), buttons=hexc("8a7a5a"))
        trousers(s, H(rnd, EARTH + ["4a5a6a"]), boot, 8)
        dust(s, hexc("6a5236"), 0.10, ("rleg", "lleg"), (6, 11))
        dust(s, hexc("d8c070"), 0.04, ("body",), seed=2)                    # straw bits
        hat = rnd.choice(("straw", "straw", "kerchief", None))
        hc = hexc("d6bd78") if hat == "straw" else H(rnd, DYES)
    elif job == "well_keeper":
        shirt(s, H(rnd, DYES), "full", skin)
        belt(s, hexc("8a7a5a"), buckle=hexc("8a7a5a"))                       # rope belt
        s.rect("body", "front", 3, 8, 3, 10, hexc("8a7a5a"))
        trousers(s, H(rnd, EARTH), boot, 9)
        apron(s, hexc("4a6a7a"), bib=False, rows=(7, 11))
        dust(s, mul(hexc("4a6a7a"), 0.7), 0.12, ("rleg", "lleg"), (3, 8), seed=4)   # damp patches
        hat, hc = rnd.choice(("kerchief", None, "cap")), H(rnd, DYES)
    elif job == "carter":
        shirt(s, H(rnd, LINEN), "full", skin)
        vest(s, H(rnd, LEATHER))
        scarf(s, H(rnd, DYES))
        trousers(s, H(rnd, EARTH), boot, 7)
        gloves(s, H(rnd, LEATHER), 9)
        dust(s, hexc("8a7a5a"), 0.06, ("rleg", "lleg"))
        hat, hc = rnd.choice(("cap", "cap", None)), H(rnd, EARTH)
    elif job == "smith_helper":
        shirt(s, H(rnd, ["5a4a3a", "6a5a4a", "4a4038", "7a6a58"]), rnd.choice(("rolled", "short")), skin)
        apron(s, H(rnd, LEATHER), top=0)
        trousers(s, H(rnd, ["3a3430", "4a4038"]), boot, 8)
        gloves(s, hexc("4a3020"), 8)
        dust(s, hexc("2a2622"), 0.09, ("body", "rarm", "larm"), seed=6)       # soot
        s.dot("head", "front", 6, 6, mul(skin[1], 0.6))
        s.dot("head", "front", 1, 3, mul(skin[1], 0.62))
        hat, hc = rnd.choice((None, None, "kerchief")), hexc("5a4a3a")
    elif job == "shopkeep":
        shirt(s, H(rnd, LINEN + ["dcd6e8"]), "full", skin, collar=hexc("f0ece2"))
        vest(s, H(rnd, DYES), trim=None)
        for a in ("rarm", "larm"):                                            # sleeve garters
            s.bands(a, 5, 5, H(rnd, DYES))
        trousers(s, H(rnd, ["3a3a44", "4a4038", "2e3440"]), boot, 10, tuck=False)
        s.dot("body", "front", 6, 3, hexc("d8b45a"))                          # watch chain
        s.dot("body", "front", 7, 4, hexc("d8b45a"))
        hat, hc = rnd.choice((None, None, "cap")), hexc("3a3a44")
    elif job == "tavernkeep":
        shirt(s, H(rnd, LINEN), "rolled", skin)
        if rnd.random() < 0.5:
            vest(s, H(rnd, DYES))
        apron(s, hexc("ece6d8"), bib=rnd.random() < 0.5, rows=(5, 11))
        towel(s, hexc("c8c0b0") if rnd.random() < 0.5 else hexc("b85a4a"))
        trousers(s, H(rnd, EARTH), boot, 9)
        dust(s, hexc("8a5a3a"), 0.03, ("body",), (5, 11), seed=8)             # ale stains
        hat, hc = None, None
    elif job == "baker":
        shirt(s, hexc("e8e2d4"), "rolled", skin)
        apron(s, hexc("f4f0e6"), top=1)
        trousers(s, H(rnd, ["8a7a62", "6a5a48", "9a8a70"]), boot, 9)
        dust(s, hexc("f8f6f0"), 0.06, ("rarm", "larm"), seed=9)
        dust(s, hexc("e2dccd"), 0.10, ("body",), seed=15)       # flour
        dust(s, hexc("f8f6f0"), 0.05, ("rleg", "lleg"), (0, 6), seed=10)
        s.dot("head", "front", 2, 6, hexc("f2eee4"))
        hat, hc = rnd.choice(("baker", "kerchief")), hexc("f4f0e6")
    elif job == "carpenter":
        shirt(s, H(rnd, ["8a5a3a", "6a7a5a", "5a6a7a", "9a7a4a", "7a5a4a"]), "rolled", skin)
        tool_belt(s, H(rnd, LEATHER))
        trousers(s, H(rnd, ["5a4a38", "4a4a40", "6a5a40"]), boot, 9)
        dust(s, hexc("d8b886"), 0.08, ("body", "rarm", "larm", "rleg", "lleg"), seed=11)   # sawdust
        s.dot("hat", "right", 4, 4, hexc("c8a040"))                           # pencil behind the ear
        s.dot("hat", "right", 5, 4, hexc("3a3030"))
        hat, hc = rnd.choice((None, "cap", "kerchief")), H(rnd, EARTH)
    elif job == "artisan":                                                    # work coat, loupe on a cord, tool roll at the hip
        shirt(s, H(rnd, ["e0d6c0", "c8d0d0", "d8c8a8"]), "rolled", skin)
        apron(s, H(rnd, ["2e4a4a", "4a3a5a", "5a3a2e", "3a4a30"]), top=1)
        for x, c in ((1, "c8c8d0"), (2, "b08a4a"), (4, "c8c8d0"), (6, "b08a4a")):  # gravers and files in the bib
            s.rect("jacket", "front", x, 3, x, 4, hexc(c))
        s.rect("jacket", "front", 1, 5, 6, 5, hexc("6a4a2c"))
        s.dot("body", "front", 5, 1, hexc("3a3030")); s.rect("jacket", "front", 5, 2, 6, 2, hexc("9fd8e0"))   # loupe
        belt(s, hexc("5a3a22"), row=8)
        s.bands("rarm", 4, 4, hexc("5a3a22")); s.bands("larm", 4, 4, hexc("5a3a22"))      # sleeve garters
        dust(s, hexc("e0b85a"), 0.05, ("body", "rleg", "lleg"), seed=31)       # brass filings
        trousers(s, H(rnd, ["3a3a44", "4a4238", "33402e"]), boot, 9)
        hat, hc = rnd.choice((None, "cap", None)), H(rnd, EARTH)
    elif job == "guard_modern":                                               # city police: dark blue, vest, badge, radio
        blue = H(rnd, ["1c2c4a", "18263f", "20324f"])
        shirt(s, blue, "full", skin, collar=mul(blue, 1.35))
        plate = hexc("14181f")
        for f in ("front", "back"):                                           # stab vest with a pale name strip
            s.rect("jacket", f, 1, 1, 6, 7, plate)
            s.rect("jacket", f, 1, 7, 6, 7, mul(plate, 0.7))
        s.rect("jacket", "back", 1, 3, 6, 4, hexc("dfe6ea"))
        s.rect("jacket", "front", 1, 2, 2, 3, hexc("d8b848")); s.dot("jacket", "front", 1, 2, hexc("f4e08a"))   # badge
        s.rect("jacket", "front", 5, 2, 5, 4, hexc("3a4048")); s.dot("jacket", "front", 5, 1, hexc("6a727c"))   # radio
        s.rect("jacket", "front", 4, 6, 5, 6, hexc("2c323c"))
        for a in ("rarm", "larm"):
            s.bands(a, 2, 2, hexc("dfe6ea"))                                   # shoulder flash
        gloves(s, hexc("15151a"), 10)
        belt(s, hexc("101014"), row=9)
        s.dot("body", "front", 1, 9, hexc("c0c0c8")); s.rect("body", "right", 1, 9, 2, 10, hexc("24242a"))      # cuffs, pouch
        trousers(s, mul(blue, 0.8), hexc("101014"), 8, tuck=True)
        hat, hc = "uniform_cap", blue
    elif job == "tanner":
        shirt(s, H(rnd, ["6a5a40", "5a5040", "7a6a4a"]), "rolled", skin)
        apron(s, H(rnd, ["3e2a1c", "4a3020"]), top=0)
        gloves(s, hexc("3a2418"), 7)
        trousers(s, H(rnd, ["4a4030", "3a3428"]), boot, 8)
        dust(s, hexc("5a3a1e"), 0.10, ("body", "rleg", "lleg"), seed=12)      # tannin stains
        hat, hc = rnd.choice((None, "kerchief")), hexc("6a5a40")
    elif job == "stablehand":
        shirt(s, H(rnd, LINEN + EARTH), rnd.choice(("rolled", "full")), skin)
        if rnd.random() < 0.6:
            suspenders(s, H(rnd, LEATHER))
        trousers(s, H(rnd, EARTH), boot, 7)
        dust(s, hexc("d8c070"), 0.07, ("body", "rleg", "lleg", "rarm"), seed=13)   # straw
        dust(s, hexc("4a3a24"), 0.08, ("rleg", "lleg"), (5, 11), seed=14)
        hat, hc = rnd.choice(("straw", None, "cap")), hexc("c8ad68")
    elif job == "guard":
        town = hexc("2e4a7a") if job == "guard" else hexc("4a4f5a")
        chainmail(s, hexc("8a9098"))
        tabard(s, rnd.choice((town, mul(town, 1.15))), emblem=(lambda q: (
            q.rect("body", "front", 3, 3, 4, 5, hexc("d8c070")),
            q.dot("body", "front", 3, 6, hexc("b09040")),
            q.dot("body", "front", 4, 6, hexc("b09040")))) if job == "guard" else None)
        for a in ("rarm", "larm"):
            s.bands(a, 5, 9, hexc("5a4a3a"))                                   # gambeson sleeves
            s.bands(a, 10, 11, hexc("3a2a20"))                                 # gauntlet
            s.rect(a, "bottom", 0, 0, s.aw - 1, 3, hexc("2e2018"))
        belt(s, hexc("3a2a20"), row=8)
        trousers(s, hexc("3a3a40") if job == "guard" else hexc("2e3036"), boot, 8)
        if job == "guard":
            pauldrons(s, hexc("8a9098"))
            hat, hc = rnd.choice(("helm", "helm", None)), hexc("8a9098")
        else:
            for a in ("rarm",):
                s.bands(a, 3, 4, hexc("b84a3a"))                               # armband
            s.dot("body", "front", 6, 2, hexc("d8b45a"))                       # whistle
            hat, hc = "uniform_cap", hexc("2e3036")
    elif job == "priest":
        robe = H(rnd, ["e8e2d2", "6a2e2e", "3e3a5a", "d8d0b8", "4a3a2a"])
        shirt(s, robe, "full", skin)
        for a in ("rsleeve", "lsleeve"):                                       # wide sleeve cuffs
            s.bands(a, 7, 9, mul(robe, 0.92))
            s.bands(a, 9, 9, mul(robe, 0.75))
        skirt(s, robe)
        stole = hexc("c9a85a") if robe[0] < 150 else H(rnd, ["5a3a7a", "7a2e2e", "2e5a4a"])
        s.rect("body", "front", 2, 0, 2, 11, stole)
        s.rect("body", "front", 5, 0, 5, 11, stole)
        s.rect("jacket", "front", 2, 8, 2, 11, stole)
        s.rect("jacket", "front", 5, 8, 5, 11, stole)
        belt(s, hexc("c8b890"), row=7, buckle=hexc("c8b890"))
        s.rect("body", "front", 3, 2, 4, 2, hexc("e8d080"))                    # sun charm
        s.dot("body", "front", 3, 3, hexc("e8d080"))
        hat, hc = rnd.choice((None, None, "hood")), robe
    elif job == "ticket_master":                                               # old film-era booking clerk
        shirt(s, H(rnd, ["e8e2d2", "dcd6c4", "e2dccb"]), "full", skin, collar=hexc("f2eee4"))
        for a in ("rarm", "larm"):
            s.bands(a, 4, 4, hexc("6a1e22"))                                   # sleeve garters
        vest(s, H(rnd, ["2e3a5a", "3a2e2a", "2e3e34", "3a3a40"]), buttons=hexc("d8b45a"))
        s.rect("body", "front", 5, 6, 6, 6, hexc("d8b45a"))                    # watch chain
        s.rect("body", "front", 4, 0, 4, 3, hexc("5a1e22"))                    # tie
        trousers(s, hexc("2a2a30"), boot, 10, tuck=False)
        s.rect("body", "front", 6, 2, 7, 3, hexc("d8d0c0"))                    # ticket stubs
        hat, hc = "uniform_cap", H(rnd, ["2e3a5a", "2a2a30"])
    elif job == "station_guard":                                              # old film-era platform inspector
        coat(s, H(rnd, ["1f2433", "262a36", "2a2420"]), trim=hexc("8a2a2a"), open_front=False, tails=True,
             buttons=hexc("e0c060"), skin=skin)
        trousers(s, hexc("22242c"), boot, 9, tuck=False)
        belt(s, hexc("1a1a1e"), row=7, buckle=hexc("e0c060"))
        s.dot("body", "front", 6, 2, hexc("e0c060"))                           # whistle
        s.dot("body", "front", 6, 3, hexc("c8c8c8"))                           # whistle chain
        s.dot("body", "front", 1, 8, hexc("9a9aa2"))                           # ticket punch
        for a in ("rarm",):
            s.bands(a, 3, 4, hexc("b84a3a"))                                   # armband
        hat, hc = "uniform_cap", hexc("1f2433")
    elif job in ("ticket_master_modern", "station_guard_modern"):             # modern station staff
        navy = H(rnd, ["1e2a44", "1a2440", "222c48"])
        shirt(s, hexc("cfe0ee"), "full", skin, collar=hexc("eef4f8"))
        coat(s, navy, trim=hexc("2e3a58"), open_front=True, tails=False, buttons=hexc("c8c8d0"), skin=skin,
             inner=hexc("cfe0ee"))
        s.rect("body", "front", 3, 1, 4, 1, hexc("cfe0ee"))
        s.rect("body", "front", 3, 2, 3, 6, hexc("1a7a88"))                    # tie in the line colour
        s.rect("body", "front", 4, 2, 4, 6, hexc("cfe0ee"))
        s.rect("body", "front", 6, 2, 7, 2, hexc("e8e8e8"))                    # name badge
        trousers(s, mul(navy, 0.9), hexc("15151a"), 10, tuck=False)
        gloves(s, hexc("f0f0f0"), 10)
        if job == "station_guard_modern":
            for a in ("larm",):
                s.bands(a, 3, 4, hexc("e8c020"))                               # duty armband
            s.dot("body", "front", 6, 4, hexc("c0c0c8"))                       # whistle
        hat, hc = "uniform_cap", navy
    elif job == "border_officer":                                             # high-collared bottle green greatcoat, brass and a sash
        coat(s, H(rnd, ["24382c", "2a3a30", "2c3428"]), trim=hexc("c0a04a"), open_front=False, tails=True,
             buttons=hexc("e0c060"), skin=skin)
        s.rect("body", "front", 0, 0, 7, 0, hexc("7a2626"))                    # collar
        for i in range(8):                                                     # sash from shoulder to hip
            s.dot("body", "front", i, min(7, i + 1), hexc("8e2f2f"))
        trousers(s, hexc("2a2a2c"), hexc("1a1512"), 6, tuck=False)
        belt(s, hexc("2a1c12"), row=8, buckle=hexc("e0c060"))
        s.dot("body", "front", 6, 2, hexc("e8d080"))                           # badge
        gloves(s, hexc("e4dcc8"), 10)
        hat, hc = "uniform_cap", hexc("24382c")
    elif job == "border_officer_modern":                                      # white shirt, dark vest, epaulettes
        shirt(s, hexc("e6eaee"), "full", skin, collar=hexc("f6f8fa"))
        vest(s, hexc("20242c"), trim=hexc("3a404c"), buttons=hexc("8a909c"))
        s.rect("body", "front", 4, 1, 4, 5, hexc("14161c"))                    # tie
        s.rect("body", "back", 1, 3, 6, 4, hexc("d8dce0"))                     # lettering across the back
        s.dot("body", "front", 1, 3, hexc("e0c050"))                           # badge
        s.dot("body", "front", 6, 3, hexc("c0c0c8"))                           # whistle
        for a in ("rarm", "larm"):
            s.bands(a, 0, 1, hexc("20242c"))                                   # epaulettes
            s.bands(a, 1, 1, hexc("e0c050"))
        trousers(s, hexc("20242c"), hexc("121216"), 10, tuck=False)
        belt(s, hexc("101014"), row=9, buckle=hexc("a0a0a8"))
        hat, hc = "uniform_cap", hexc("20242c")
    elif job == "check_in_clerk":                                             # wine-red travel office livery
        shirt(s, hexc("e4dcc8"), "full", skin, collar=hexc("f0eadc"))
        vest(s, H(rnd, ["6a2434", "5e2030", "6e2c2c"]), trim=hexc("c9a85a"))
        s.rect("body", "front", 3, 1, 4, 2, hexc("c9a85a"))                    # neckerchief
        trousers(s, hexc("2e2626"), boot, 10, tuck=False)
        hat, hc = "uniform_cap", hexc("6a2434")
    elif job == "check_in_clerk_modern":                                      # sky blue blazer and a yellow scarf
        coat(s, H(rnd, ["2a6a94", "2c7290"]), trim=hexc("d8e4ec"), open_front=True, tails=False, buttons=hexc("e8e8e8"), skin=skin,
             inner=hexc("f0f4f6"))
        s.rect("body", "front", 2, 0, 5, 1, hexc("e8c040"))                    # scarf
        s.rect("body", "front", 3, 2, 3, 3, hexc("e8c040"))
        s.rect("body", "front", 6, 3, 7, 3, hexc("f0f0f0"))                    # name badge
        trousers(s, hexc("243a4c"), hexc("16161c"), 10, tuck=False)
    elif job == "alchemist":                                                  # stained smock, bottles on the belt, goggles
        shirt(s, H(rnd, ["5a4a6a", "3e5a4e", "6a4a3a", "4a4a5e"]), "rolled", skin)
        apron(s, H(rnd, ["3a3a34", "4a4038"]), top=1)
        for x, c in ((1, "5fc0a0"), (3, "c86a8a"), (5, "d8b04a")):              # corked bottles in loops
            s.rect("jacket", "front", x, 7, x, 9, hexc(c)); s.dot("jacket", "front", x, 6, hexc("8a6a44"))
        dust(s, hexc("6fae7a"), 0.05, ("body", "rarm", "larm"), seed=21)
        dust(s, hexc("b86a9a"), 0.04, ("body",), seed=22)
        gloves(s, hexc("4a3424"), 8)
        trousers(s, H(rnd, ["3a3440", "3a3a34"]), boot, 9)
        for f in SIDES:                                                       # goggle strap above the brow
            s.rect("hat", f, 0, 2, 7, 2, hexc("3e2a1c"))
        s.rect("hat", "front", 1, 1, 2, 2, hexc("8fd8d0")); s.rect("hat", "front", 5, 1, 6, 2, hexc("8fd8d0"))
        s.dot("hat", "front", 3, 1, hexc("b08a4a")); s.dot("hat", "front", 4, 1, hexc("b08a4a"))
        hat, hc = None, None
    elif job == "healer":                                                     # white wrap apron, green cross-band, clean cuffs
        shirt(s, H(rnd, ["8fb0b8", "9ab8a0", "b8c4cc"]), "rolled", skin)
        apron(s, hexc("f2f2ec"), top=0)
        s.rect("jacket", "front", 3, 2, 4, 5, hexc("4a8a6a")); s.rect("jacket", "front", 2, 3, 5, 4, hexc("4a8a6a"))   # clinic cross
        s.bands("larm", 3, 4, hexc("4a8a6a"))
        skirt(s, hexc("e6e8e2")) if slim else trousers(s, hexc("5a6a70"), boot, 10, tuck=False)
        satchel(s, hexc("7a5434"))
        hat, hc = rnd.choice(("kerchief", None)), hexc("f2f2ec")
    elif job == "clerk":                                                      # dark coat, ink sleeves, chain of office
        shirt(s, hexc("ece6d8"), "full", skin, collar=hexc("f6f2e8"))
        coat(s, H(rnd, ["2e3440", "3a2e3a", "33402e", "402e2a"]), trim=hexc("8a7440"), open_front=True, tails=True, skin=skin, inner=hexc("ece6d8"))
        for x, y in ((1, 1), (2, 2), (3, 3), (4, 3), (5, 2), (6, 1)):
            s.dot("jacket", "front", x, y, hexc("d8b45a"))
        s.rect("jacket", "front", 3, 4, 4, 5, hexc("e8cc74"))
        for a in ("rarm", "larm"): s.bands(a, 7, 10, hexc("22222a"))           # sleeve guards against ink
        trousers(s, hexc("2a2a30"), boot, 10, tuck=False)
        hat, hc = None, None
    elif job == "scholar":                                                    # long institute robe with crystal pin
        robe = H(rnd, ["2e3e5a", "3a2e52", "2a4a4e"])
        shirt(s, robe, "full", skin, collar=hexc("d8d0bc"))
        skirt(s, robe)
        s.rect("jacket", "front", 3, 0, 4, 11, mul(robe, 0.75))
        for y in (2, 4, 6): s.dot("jacket", "front", 3, y, hexc("b8b8c4"))
        s.rect("jacket", "front", 6, 2, 6, 3, hexc("7ad8f0")); s.dot("jacket", "front", 6, 1, hexc("d8f8ff"))
        for a in ("rsleeve", "lsleeve"): s.bands(a, 8, 9, mul(robe, 1.35))
        satchel(s, hexc("5a3a24"))
        s.rect("hat", "front", 1, 4, 2, 4, hexc("c8c8d0")); s.rect("hat", "front", 5, 4, 6, 4, hexc("c8c8d0")); s.rect("hat", "front", 3, 4, 4, 4, hexc("8a8a94"))  # glasses rim
        hat, hc = None, None
    elif job == "fishmonger":                                                 # oilskin apron, scales, rubber gloves
        shirt(s, H(rnd, ["c8c8b8", "6a8090", "8a6a50"]), "rolled", skin)
        apron(s, H(rnd, ["c8a83a", "3e5a5e", "b08a30"]), top=0)
        gloves(s, hexc("3a4a4e"), 7)
        trousers(s, H(rnd, ["3a4450", "4a4a44"]), hexc("22262a"), 5)
        dust(s, hexc("d8ecf0"), 0.06, ("body", "rarm", "larm"), seed=23)
        dust(s, hexc("9ab8c4"), 0.05, ("rleg", "lleg"), seed=24)
        hat, hc = rnd.choice(("cap", "kerchief", None)), H(rnd, ["3e5a6a", "8a3e3e", "d8d0b8"])
    elif job == "conductor":                                                  # old film-era train conductor: long frock coat, gold braid
        c = H(rnd, ["1c2438", "2a1c22", "1e2c28"])
        gold = hexc("d8b04a")
        shirt(s, hexc("e8e2d2"), "full", skin, collar=hexc("f2eee4"))
        coat(s, c, trim=gold, open_front=False, tails=True, buttons=gold, skin=skin)
        for y in (2, 4, 6, 8):
            s.dot("body", "front", 2, y, gold)                                 # double-breasted
        s.rect("body", "front", 5, 6, 7, 6, gold)                              # watch chain
        s.dot("body", "front", 7, 7, hexc("e8d080"))
        for x in range(8):                                                     # strap of the ticket bag
            s.dot("jacket", "front", x, 1 + x * 6 // 7, hexc("5a3a24"))
        s.rect("jacket", "left", 0, 7, 3, 10, hexc("6e4a2c"))
        s.rect("jacket", "left", 0, 7, 3, 7, hexc("4a2e1e"))
        s.rect("jacket", "left", 1, 9, 2, 9, hexc("d8d0c0"))                   # stubs sticking out
        for a in ("rarm", "larm"):
            s.bands(a, 0, 0, gold)                                             # epaulettes
            s.bands(a, 7, 7, gold)
        trousers(s, mul(c, 0.85), boot, 10, tuck=False)
        for l in ("rleg", "lleg"):
            s.rect(l, "right" if l == "rleg" else "left", 1, 0, 1, 9, mul(gold, 0.7))   # piping
        hat, hc = "uniform_cap", c
    elif job == "conductor_modern":                                           # city line conductor: charcoal suit, line-colour sash band
        c = H(rnd, ["2c3038", "262c36", "30343a"])
        teal = hexc("1aa0a8")
        shirt(s, hexc("f0f2f4"), "full", skin, collar=hexc("ffffff"))
        coat(s, c, trim=teal, open_front=True, tails=False, buttons=hexc("c8c8d0"), skin=skin, inner=hexc("f0f2f4"))
        s.rect("body", "front", 3, 1, 3, 6, teal)
        s.rect("body", "front", 4, 1, 4, 5, mul(teal, 0.8))
        s.rect("body", "front", 6, 2, 7, 3, hexc("e8e8e8"))                    # badge
        s.dot("body", "front", 6, 3, teal)
        s.rect("jacket", "front", 0, 7, 1, 9, hexc("15181c"))                  # radio on the hip
        s.dot("jacket", "front", 0, 6, hexc("5a6068"))
        for a in ("rarm", "larm"):
            s.bands(a, 8, 8, teal)
        trousers(s, mul(c, 0.9), hexc("15151a"), 10, tuck=False)
        gloves(s, hexc("f0f0f0"), 10)
        hat, hc = "uniform_cap", c
    elif job == "train_driver":                                               # footplate crew: blue overalls, neckerchief, coal dust
        blue = H(rnd, ["33476a", "3a4a5e", "2e3e58"])
        shirt(s, H(rnd, ["8a8070", "a89a80", "6a4a40"]), "rolled", skin)
        apron(s, blue, bib=True, top=1, rows=(4, 11))
        trousers(s, blue, boot, 9)
        scarf(s, hexc(rnd.choice(["a83a2e", "c89a3a"])))
        gloves(s, hexc("4a3424"), 8)
        dust(s, hexc("1c1a1a"), 0.16, ("body", "rarm", "larm", "rleg", "lleg"), seed=61)
        dust(s, hexc("1c1a1a"), 0.07, ("head",), seed=62)
        hat, hc = "cap", hexc("2a2c34")
    elif job == "train_driver_modern":                                        # city line driver: short jacket, white gloves
        c = H(rnd, ["27405c", "233a54"])
        shirt(s, hexc("e4ecf2"), "full", skin, collar=hexc("f4f8fa"))
        vest(s, c, trim=hexc("9ab0c0"), buttons=hexc("c8c8d0"))
        s.rect("body", "front", 3, 0, 4, 4, hexc("1a2a3c"))
        for a in ("rarm", "larm"):
            s.bands(a, 0, 0, hexc("d0b050"))
        trousers(s, mul(c, 0.8), hexc("15151a"), 10, tuck=False)
        gloves(s, hexc("f4f4f4"), 9)
        hat, hc = "uniform_cap", c
    elif job == "traveller":                                                  # dressed for a day on the train: long coat, scarf, bag
        inner = H(rnd, LINEN)
        c = H(rnd, ["5a4632", "3e4a42", "5e3a34", "4a4456", "6e6248"])
        shirt(s, inner, "full", skin)
        coat(s, c, open_front=True, tails=True, buttons=hexc("8a7440"), skin=skin, inner=inner)
        if rnd.random() < 0.6:
            scarf(s, H(rnd, DYES))
        if rnd.random() < 0.6:
            satchel(s, H(rnd, LEATHER))
        if slim and rnd.random() < 0.6:
            skirt(s, H(rnd, DYES))
        else:
            trousers(s, H(rnd, EARTH + ["3a3a44"]), boot, 9)
        hat, hc = rnd.choice(("cap", None, "kerchief", None)), H(rnd, EARTH + DYES)
    elif job == "commuter":                                                   # on the way to the office: suit, tie, lanyard
        c = H(rnd, ["2a2e38", "3a3a40", "34404e", "4a4038"])
        shirt(s, hexc("eef0f2"), "full", skin, collar=hexc("ffffff"))
        coat(s, c, open_front=True, tails=False, buttons=hexc("4a4a50"), skin=skin, inner=hexc("eef0f2"))
        s.rect("body", "front", 3, 1, 3, 7, H(rnd, ["8a2a32", "2a4a7a", "3a6a4a", "6a4a7a"]))
        if rnd.random() < 0.5:
            s.rect("jacket", "front", 5, 6, 6, 7, hexc("d8e4ea"))              # pass on a lanyard
            s.dot("jacket", "front", 5, 5, hexc("1a7a88"))
        if slim and rnd.random() < 0.5:
            skirt(s, mul(c, 0.9))
        else:
            trousers(s, mul(c, 0.9), hexc("1a1a1e"), 10, tuck=False)
        hat, hc = None, None
    else:
        raise ValueError(job)
    head(s, skin, hair, iris, look, hat)
    if hat:
        headwear(s, hat, hc if hc is not None else H(rnd, DYES))
    return s


# ---------------------------------------------------------------- guilds and the Act II party

GUILDS = {
    # coat, trim, accent
    "lantern_wardens": (hexc("d8ccb0"), hexc("c98a2e"), hexc("f2c04a")),
    "ironvow_company": (hexc("6a7078"), hexc("7a1e22"), hexc("c8ccd2")),
    "ashen_hand": (hexc("2a2628"), hexc("5a2a1e"), hexc("e0622a")),
}


def guild_member(gid, seed):
    coat_c, trim, accent = GUILDS[gid]
    rnd, slim, skin, hair, iris, look = person(seed, age=random.Random(seed).choice((0, 0, 1, 1, 2)))
    s = Npc(slim, seed)
    boot = H(rnd, BOOTS)
    hat = None
    if gid == "lantern_wardens":
        shirt(s, hexc("5a4a3a"), "full", skin)
        coat(s, coat_c, trim=trim, open_front=True, tails=True, skin=skin, inner=hexc("5a4a3a"))
        belt(s, hexc("4a3020"), row=7, buckle=accent)
        s.rect("body", "front", 6, 4, 7, 5, accent)                            # lantern badge
        s.dot("body", "front", 6, 3, trim)
        trousers(s, hexc("4a4038"), boot, 8)
        if rnd.random() < 0.4:
            satchel(s, H(rnd, LEATHER))
    elif gid == "ironvow_company":
        chainmail(s, coat_c)
        tabard(s, trim, emblem=lambda q: (q.rect("body", "front", 3, 2, 4, 6, accent),
                                          q.rect("body", "front", 2, 3, 5, 3, accent)))
        pauldrons(s, coat_c)
        for a in ("rarm", "larm"):
            s.bands(a, 5, 9, mul(coat_c, 0.8))
            s.bands(a, 10, 11, mul(coat_c, 0.7))
        belt(s, hexc("2a2220"), row=8)
        trousers(s, hexc("3a3438"), boot, 7)
        hat = "helm" if rnd.random() < 0.35 else None
    else:
        shirt(s, hexc("3a3436"), "full", skin)
        coat(s, coat_c, trim=trim, open_front=True, tails=True, skin=skin, inner=hexc("1a1618"))
        cloak(s, mul(coat_c, 1.1), trim=accent)
        s.dot("body", "front", 2, 2, accent)
        s.dot("body", "front", 2, 3, mul(accent, 0.7))
        gloves(s, hexc("1a1618"), 9)
        trousers(s, hexc("2a2628"), boot, 8)
        hat = "hood" if rnd.random() < 0.6 else None
    head(s, skin, hair, iris, look, hat)
    if hat:
        headwear(s, hat, coat_c if gid != "ashen_hand" else mul(coat_c, 1.15), trim)
    return s


def story_party():
    out = {}
    # Corwin Hale: steady D-rank leader, practical blue-grey brigandine, short sword belt
    rnd, slim, skin, hair, iris, look = person(9001, slim=False, age=1)
    look.update(style="side", beard="stubble", mouth="flat", brow="heavy")
    s = Npc(False, 9001)
    shirt(s, hexc("4a5a6a"), "full", skin)
    vest(s, hexc("3a4a5a"), trim=hexc("8a9098"), buttons=hexc("b8bcc2"))
    belt(s, hexc("3a2a1e"), row=8)
    s.rect("jacket", "left", 1, 6, 1, 11, hexc("5a4030"))                       # scabbard
    trousers(s, hexc("3a3a40"), hexc("2e2018"), 8)
    gloves(s, hexc("4a3424"), 10)
    head(s, tone(SKIN_TONES[0]), ramp3(hexc("4a3020")), hexc("3e6680"), look)
    out["corwin"] = (s, False)
    # Tamsin Reed: party healer, cream robe with green sash and herb satchel
    rnd, slim, skin, hair, iris, look = person(9002, slim=True, age=0)
    look.update(style="braid", mouth="smile", blush=True, freckles=True)
    s = Npc(True, 9002)
    shirt(s, hexc("e6dcc4"), "full", tone(SKIN_TONES[3]))
    skirt(s, hexc("d8ccb0"))
    belt(s, hexc("4f7a4a"), row=6, buckle=hexc("6a9a5a"))
    s.rect("body", "front", 3, 2, 4, 3, hexc("6a9a5a"))                         # leaf clasp
    satchel(s, hexc("6e4a2c"))
    head(s, tone(SKIN_TONES[3]), ramp3(hexc("b0532a")), hexc("4f6a3a"), look)
    out["tamsin"] = (s, True)
    # Garrick Doyle: big vanguard brawler, bare forearms, wrapped fists, heavy belt
    rnd, slim, skin, hair, iris, look = person(9003, slim=False, age=1)
    look.update(style="buzz", beard="full", mouth="wide", brow="heavy", scar=True)
    s = Npc(False, 9003)
    sk = tone(SKIN_TONES[5])
    shirt(s, hexc("6a4a34"), "short", sk)
    vest(s, hexc("4a2e1e"), buttons=hexc("8a8f96"))
    for a in ("rarm", "larm"):
        s.bands(a, 8, 11, hexc("d8ccb0"))                                       # hand wraps
        s.bands(a, 9, 9, hexc("b8ad92"))
    belt(s, hexc("2e2018"), row=7, buckle=hexc("8a8f96"))
    trousers(s, hexc("4a4038"), hexc("2e2018"), 8)
    head(s, sk, ramp3(hexc("2e2018")), hexc("5a3a22"), look)
    out["garrick"] = (s, False)
    # Wren Talley: scout archer, green hood and leathers, quiver strap
    rnd, slim, skin, hair, iris, look = person(9004, slim=True, age=0)
    look.update(style="ponytail", mouth="flat", brow="arched", narrow=True)
    s = Npc(True, 9004)
    sk = tone(SKIN_TONES[4])
    shirt(s, hexc("3e5a3a"), "full", sk)
    vest(s, hexc("5a4a30"), buttons=hexc("8a7a5a"))
    for y in range(0, 10):                                                      # quiver strap
        s.dot("body", "front", min(7, 7 - y * 6 // 9), y, hexc("3a2a1e"))
    s.rect("jacket", "back", 4, 0, 6, 7, hexc("5a3a24"))                        # quiver
    s.rect("jacket", "back", 4, 0, 6, 0, hexc("d8ccb0"))
    gloves(s, hexc("4a3424"), 9)
    trousers(s, hexc("4a4a3a"), hexc("3a2a1e"), 7)
    head(s, sk, ramp3(hexc("1d1612")), hexc("5d7f5a"), look, hat="hood")
    headwear(s, "hood", hexc("3e5a3a"))
    out["wren"] = (s, True)
    return out


HIRED = ("tank", "striker", "healer", "mage")
PER_HIRED = 3


def hired_hunter(role, n):
    """Hunters for hire. The role shows at a glance: plate, bare quick leathers, a white tabard, a hooded long coat."""
    seed = 7000 + HIRED.index(role) * 131 + n * 17
    rnd, slim, skin, hair, iris, look = person(seed, slim=(n == 1) if role in ("tank", "striker") else n != 2, age=(0, 1, 1)[n])
    s = Npc(slim, seed)
    boot = H(rnd, BOOTS)
    hat = None
    hc = hexc("3a3a44")
    if role == "tank":
        cloth = hexc(("5a2a2a", "2e4a5a", "4a5230")[n])
        chainmail(s, hexc("7a828c"))
        tabard(s, cloth, emblem=lambda q: (q.rect("body", "front", 3, 2, 4, 5, hexc("d8c080")), q.dot("body", "front", 3, 6, hexc("b89a50"))))
        pauldrons(s, hexc("9aa2ac"))
        for a in ("rarm", "larm"):
            s.bands(a, 5, 9, hexc("6a727c"))
            s.bands(a, 7, 7, hexc("a8b0ba"))
            s.bands(a, 10, 11, hexc("4a525c"))
        belt(s, hexc("3a2a1e"), row=8, buckle=hexc("d8c080"))
        trousers(s, hexc("3a3c44"), hexc("565e68"), 6)
        hat, hc = (None, None, "helm")[n], hexc("8a929c")
    elif role == "striker":
        base = hexc(("3a4a3a", "4a3a4e", "3a3a3e")[n])
        shirt(s, hexc("2a2a2e"), "short", skin)
        vest(s, base, trim=hexc("c08a4a"), buttons=hexc("c8ccd2"))
        for y in range(0, 9):
            s.dot("body", "front", y * 7 // 8, y, hexc("5a3a24"))
        s.rect("body", "front", 1, 2, 1, 4, hexc("c8ccd2"))
        for a in ("rarm", "larm"):
            s.bands(a, 6, 9, hexc("5a3a24"))
            s.bands(a, 7, 7, hexc("8a5a34"))
        gloves(s, hexc("2e2018"), 10)
        belt(s, hexc("2e2018"), row=8, buckle=hexc("c08a4a"))
        s.rect("jacket", "right", 1, 7, 1, 11, hexc("c8ccd2"))
        trousers(s, hexc("2e3036"), boot, 6)
        scarf(s, hexc(("b8443a", "3a7a9a", "c08a2a")[n]))
    elif role == "healer":
        shirt(s, hexc("e6e2d8"), "full", skin)
        sash = hexc(("4a9a6a", "3a8a9a", "8a6aa8")[n])
        tabard(s, hexc("f4f0e6"), emblem=lambda q: (q.rect("body", "front", 3, 2, 4, 5, sash), q.rect("body", "front", 2, 3, 5, 4, sash)))
        for a in ("rarm", "larm"):
            s.bands(a, 9, 9, sash)
        belt(s, sash, row=7, buckle=hexc("e8d08a"))
        satchel(s, hexc("7a5434"))
        if n != 2:
            skirt(s, hexc("e6e2d8"))
        else:
            trousers(s, hexc("8a8272"), boot, 8)
    else:
        robe = hexc(("2e3a6a", "4a2e5e", "2a4a4e")[n])
        shirt(s, hexc("d8d2c4"), "full", skin)
        coat(s, robe, trim=hexc("d8b45a"), open_front=True, tails=True, skin=skin, inner=hexc("2a2838"))
        cloak(s, mul(robe, 0.85), trim=hexc("d8b45a"))
        belt(s, hexc("5a3a24"), row=7, buckle=hexc("6ad0ff"))
        s.dot("body", "front", 3, 3, hexc("6ad0ff"))
        s.dot("body", "front", 4, 3, hexc("bff0ff"))
        gloves(s, hexc("2a2838"), 10)
        trousers(s, hexc("2a2838"), boot, 8)
        hat, hc = (None, "hood", None)[n], mul(robe, 1.1)
    head(s, skin, hair, iris, look, hat)
    if hat:
        headwear(s, hat, hc, hexc("d8b45a"))
    return s


# ---------------------------------------------------------------- output

JOBS = ["farmer", "well_keeper", "carter", "smith_helper", "shopkeep", "tavernkeep", "baker", "carpenter",
        "tanner", "stablehand", "guard", "priest", "ticket_master", "station_guard",
        "ticket_master_modern", "station_guard_modern",
        "alchemist", "healer", "clerk", "scholar", "fishmonger",
        "conductor", "conductor_modern", "train_driver", "train_driver_modern", "traveller", "commuter",
        "border_officer", "border_officer_modern", "check_in_clerk", "check_in_clerk_modern",
        "artisan", "guard_modern"]


def build():
    town, guild = {}, {}
    for j, job in enumerate(JOBS):
        for n in range(PER_JOB):
            s = dress(job, 1000 + j * 37 + n * 101)
            town[f"{job}_{n}"] = (s.finish(), s.slim)
    for g, gid in enumerate(GUILDS):
        for n in range(PER_GUILD):
            s = guild_member(gid, 5000 + g * 53 + n * 211)
            guild[f"{gid}_{n}"] = (s.finish(), s.slim)
    party = {k: (s.finish(), slim) for k, (s, slim) in story_party().items()}
    hired = {}
    for role in HIRED:
        for n in range(PER_HIRED):
            s = hired_hunter(role, n)
            hired[f"{role}_{n}"] = (s.finish(), s.slim)
    return town, guild, party, hired


def java(town, guild, party, hired):
    def arr(prefix, names):
        return ",\n".join(f'            ProjectZero.id("textures/entity/{prefix}/{n}.png")' for n in names)

    def flags(d, names):
        return ", ".join("true" if d[n][1] else "false" for n in names)

    jobs = []
    for job in JOBS:
        names = [f"{job}_{n}" for n in range(PER_JOB)]
        jobs.append(f'        TOWN.put("{job}", new Pool(new ResourceLocation[]{{\n{arr("townsfolk", names)}\n'
                    f'        }}, new boolean[]{{{flags(town, names)}}}));')
    guilds = []
    for gid in GUILDS:
        names = [f"{gid}_{n}" for n in range(PER_GUILD)]
        guilds.append(f'        GUILD.put("{gid}", new Pool(new ResourceLocation[]{{\n{arr("npc_guild", names)}\n'
                      f'        }}, new boolean[]{{{flags(guild, names)}}}));')
    hires = []
    for role in HIRED:
        names = [f"{role}_{n}" for n in range(PER_HIRED)]
        hires.append(f'        HIRED.put("{role}", new Pool(new ResourceLocation[]{{\n{arr("hired", names)}\n'
                     f'        }}, new boolean[]{{{flags(hired, names)}}}));')
    pnames = list(party)
    return f"""package com.projectzero.client;

import com.projectzero.ProjectZero;
import net.minecraft.resources.ResourceLocation;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Skin pools for townsfolk (per job), NPC guild members (per guild) and the Act II party.
 * GENERATED by tools/textures/townsfolk_skins.py; do not hand-edit, re-run the script.
 */
public final class NpcSkins {{
    public record Pool(ResourceLocation[] skins, boolean[] slim) {{
        public int pick(long hash) {{
            return (int) Math.floorMod(hash, (long) skins.length);
        }}
    }}

    public static final Map<String, Pool> TOWN = new HashMap<>();
    public static final Map<String, Pool> GUILD = new HashMap<>();
    /** Hunters for hire, by role. */
    public static final Map<String, Pool> HIRED = new HashMap<>();
    /** Corwin, Tamsin, Garrick, Wren, in StoryHunterEntity.Role order. */
    public static final List<ResourceLocation> PARTY = List.of(
{arr("story_party", pnames)});
    public static final boolean[] PARTY_SLIM = {{{flags(party, pnames)}}};

    static {{
{chr(10).join(jobs)}
{chr(10).join(guilds)}
{chr(10).join(hires)}
    }}

    private NpcSkins() {{
    }}
}}
"""


def main():
    town, guild, party, hired = build()
    for folder, d in (("townsfolk", town), ("npc_guild", guild), ("story_party", party), ("hired", hired)):
        out = TEX / folder
        out.mkdir(parents=True, exist_ok=True)
        for n, (im, _) in d.items():
            save(im, out / f"{n}.png")
    JAVA.write_text(java(town, guild, party, hired))
    print(f"wrote {len(town)} townsfolk, {len(guild)} guild, {len(party)} party skins")
    if "--preview" in sys.argv:
        path = Path(sys.argv[sys.argv.index("--preview") + 1])
        sheet(town, guild, party, path)


def sheet(town, guild, party, path, scale=4):
    """Grid of front views (with a back view for the guilds and party), big enough to judge faces."""
    from association_npcs import parts

    def front(im, slim, face="front"):
        p = parts(slim)
        aw = 3 if slim else 4
        c = Image.new("RGBA", (16, 33), (0, 0, 0, 0))

        def put(part, f, x, y):
            fx, fy, fw, fh = p[part][f]
            c.alpha_composite(im.crop((fx, fy, fx + fw, fy + fh)), (x, y))
        x0 = 4 - aw
        back = face == "back"
        put("head", face, x0 + aw, 0); put("hat", face, x0 + aw, 0)
        put("body", face, x0 + aw, 8); put("jacket", face, x0 + aw, 8)
        a1, a2 = (("rarm", "rsleeve"), ("larm", "lsleeve")) if not back else (("larm", "lsleeve"), ("rarm", "rsleeve"))
        put(a1[0], face, x0, 8); put(a1[1], face, x0, 8)
        put(a2[0], face, x0 + aw + 8, 8); put(a2[1], face, x0 + aw + 8, 8)
        l1, l2 = (("rleg", "rpant"), ("lleg", "lpant")) if not back else (("lleg", "lpant"), ("rleg", "rpant"))
        put(l1[0], face, x0 + aw, 20); put(l1[1], face, x0 + aw, 20)
        put(l2[0], face, x0 + aw + 4, 20); put(l2[1], face, x0 + aw + 4, 20)
        return c

    items = list(town.items()) + list(guild.items()) + list(party.items())
    cols = 10
    rows = (len(items) + cols - 1) // cols
    W = cols * 2 * 18 + 4
    sheet_im = Image.new("RGBA", (W, rows * 36 + 4), (52, 58, 66, 255))
    for i, (n, (im, slim)) in enumerate(items):
        x, y = 4 + (i % cols) * 36, 2 + (i // cols) * 36
        sheet_im.alpha_composite(front(im, slim), (x, y))
        sheet_im.alpha_composite(front(im, slim, "back"), (x + 17, y))
    sheet_im = sheet_im.resize((sheet_im.width * scale, sheet_im.height * scale), Image.NEAREST)
    path.parent.mkdir(parents=True, exist_ok=True)
    sheet_im.save(path)
    print("preview", path)


if __name__ == "__main__":
    main()
