"""Generate the elves' and dwarves' skins (64x64) and the sheets for the extra parts of their bodies (128x64).

DESIGN-DOCUMENT.md section 48. Three people for every role in peoples/FolkRole. The skin is the usual player layout; the
second sheet paints what client/peoples/FolkParts hangs on it: ears, swinging hair, leaf mantles, cloaks, quivers, noses,
brows, beards with beads, helmets, belts. Also writes the name stone's textures and the table client/peoples/FolkSkins.java
(never hand-edit that file).

Run from the repo root:
    python tools/textures/peoples_skins.py [--preview out.png]
"""
from __future__ import annotations

import random
import sys
from pathlib import Path

from PIL import Image

sys.path.insert(0, str(Path(__file__).parent))
from association_npcs import SIDES, box, hexc, mul  # noqa: E402
from pz_art import save  # noqa: E402
from townsfolk_skins import (Npc, apron, beard, belt, chainmail, coat, dust, face, gloves, h01, hair_style, pauldrons,  # noqa: E402
                             ramp3, satchel, scarf, shirt, skirt, tabard, tone, tool_belt, trousers, vest)

ROOT = Path("src/main/resources/assets/projectzero/textures")
JAVA = Path("src/main/java/com/projectzero/client/peoples/FolkSkins.java")
EACH = 3
GOLD, COPPER, IRON, BONE = hexc("d8b45a"), hexc("b8703c"), hexc("8a8f94"), hexc("d8ccb0")

ELVES = ["spirit_elder", "bladesinger", "warden", "lorekeeper", "enchanter", "bowyer", "herbalist", "weaver",
         "grovekeeper", "singer", "teakeeper", "villager"]
DWARVES = ["forge_thane", "runesmith", "weaponsmith", "brewmaster", "miner", "stonemason", "gemcutter", "hearthkeeper",
           "shieldguard", "chronicler", "delver"]
# the same bits as in FolkParts
HAIR_LONG, HAIR_TAIL, LOCKS, CIRCLET, LEAF_CROWN, MANTLE, CLOAK, QUIVER = (1 << k for k in range(8))
BEARD_FULL, BEARD_FORK, BEARD_SHORT, SIDE_BRAIDS, HELM = (1 << k for k in range(5))
BELLY, LAMP = 256, 512


# ---------------------------------------------------------------- the second sheet

class Sheet:
    LIGHT = {"top": 1.12, "front": 1.0, "right": 0.94, "left": 0.86, "back": 0.88, "bottom": 0.72}

    def __init__(self, seed):
        self.im = Image.new("RGBA", (128, 64), (0, 0, 0, 0))
        self.px = self.im.load()
        self.seed = seed

    def paint(self, u, v, w, h, d, fn, faces=("top", "bottom", "right", "front", "left", "back")):
        """fn(face, x, y, w, h) gives a colour, or None for a hole."""
        for f, (fx, fy, fw, fh) in box(u, v, w, h, d).items():
            if f in faces:
                for y in range(fh):
                    for x in range(fw):
                        c = fn(f, x, y, fw, fh)
                        if c:
                            self.px[fx + x, fy + y] = mul(c, self.LIGHT[f])

    def strands(self, u, v, w, h, d, hair, seed=0, fade=0.22, ragged=False):
        """Hair: long streaks, darker towards the ends, uneven at the bottom."""
        def fn(f, x, y, fw, fh):
            if f in ("top", "bottom"):
                return hair[1 if f == "top" else 0]
            n = h01(x + len(f) * 7, seed, self.seed)
            if ragged and y >= fh - 1 - int(n * 2.4):
                return None if h01(x, y + seed, self.seed + 3) < 0.55 else hair[0]
            c = hair[0] if n < 0.3 else hair[2] if n > 0.78 else hair[1]
            return mul(c, 1.03 - fade * y / max(1, fh) + 0.06 * h01(x, y, self.seed + 9))
        self.paint(u, v, w, h, d, fn)

    def braid(self, u, v, w, h, d, hair):
        self.paint(u, v, w, h, d, lambda f, x, y, fw, fh: hair[1] if f in ("top", "bottom")
                   else hair[2] if (y + x) % 3 == 0 else hair[0] if (y + x) % 3 == 2 else hair[1])

    def cloth(self, u, v, w, h, d, c, trim=None, scallop=False, rough=0.12):
        def fn(f, x, y, fw, fh):
            if f in ("top", "bottom"):
                return mul(c, 0.95 + rough * h01(x, y, self.seed))
            if scallop and y == fh - 1 and x % 3 == 1:
                return None
            if trim and (y == fh - 1 or scallop and y == fh - 2 and x % 3 == 1):
                return trim
            fold = 0.9 if (x * 5 + self.seed) % 4 == 0 else 1.0
            return mul(c, fold * (1 - rough / 2 + rough * h01(x // 2, y // 2, self.seed + len(f))))
        self.paint(u, v, w, h, d, fn)


# ---------------------------------------------------------------- elves

ELF_SKIN = [("c9a288", "ecccb4", "f8e2d0"), ("b98a68", "dcb08c", "ecc8a8"), ("8a6248", "ad8060", "c49a78"), ("d4b4a0", "f2dccc", "fcefe4"), ("6a4632", "8a6046", "a67a5c")]
ELF_HAIR = ["e6dfcf", "d9c08a", "b98a4a", "8a5630", "4a3324", "2a2320", "a65a34", "c9ccd2", "6e6a3a"]
ELF_EYES = ["5d7f3a", "8a6a2a", "6d5a8a", "4f6a4a", "7a4a2a"]
LEAF = ["55703a", "6f8444", "3f5a36", "8a8a48", "4a6640"]
WARM = ["a8742e", "8a4a30", "7a3a4a", "b08a50", "5e4a78"]
CREAM = ["e6dec8", "d8cfb4", "cfd2be", "efe8d6"]
BARK = ["5a4432", "6e543c", "46362a"]


def elf(role, seed):
    rnd = random.Random(seed)
    pick = lambda pool: hexc(rnd.choice(pool))  # noqa: E731
    slim = rnd.random() < 0.6
    skin = tone(rnd.choice(ELF_SKIN))
    old = role == "spirit_elder"
    hc = pick(["e8e6e0", "d6d8dc"]) if old else pick(ELF_HAIR)
    hair = ramp3(hc)
    look = dict(age=1 if old else 0, narrow=rnd.random() < 0.4, brow="arched", nose=rnd.choice((0, 1)), nose_big=False,
                mouth=rnd.choice(("smile", "flat", "flat")), blush=rnd.random() < 0.35, freckles=rnd.random() < 0.2,
                scar=role in ("bladesinger", "warden") and rnd.random() < 0.3, beard=None)
    s = Npc(slim, seed)
    boot, leaf, warm, cream = pick(BARK), pick(LEAF), pick(WARM), pick(CREAM)
    wears = rnd.choice((HAIR_LONG | LOCKS, HAIR_LONG, HAIR_TAIL | LOCKS, HAIR_LONG | LOCKS))
    trim = GOLD if role in ("spirit_elder", "enchanter", "lorekeeper", "singer") else mul(leaf, 1.35)
    if role in ("spirit_elder", "lorekeeper", "enchanter", "singer"):
        main = {"spirit_elder": cream, "lorekeeper": mul(warm, 0.8), "enchanter": hexc("5e4a78"), "singer": leaf}[role]
        coat(s, main, trim=trim, skin=skin, inner=cream if role != "spirit_elder" else leaf)
        skirt(s, main)
        for side in ("rpant", "lpant"):
            s.rect(side, "front", 0, 10, 3, 10, trim)
        belt(s, mul(main, 0.6), row=7, buckle=trim)
        for y in range(2, 11, 2):                                   # a vine climbs the open front
            s.dot("body", "front", 3 + (y // 2) % 2, y, leaf if role == "spirit_elder" else trim)
        wears |= CIRCLET if role != "spirit_elder" else LEAF_CROWN
        wears |= MANTLE if role != "singer" else 0
        wears |= CLOAK if role in ("spirit_elder", "singer") else 0
    elif role in ("bladesinger", "warden"):
        shirt(s, mul(leaf, 0.85), "full", skin)
        # layered leaf armour: rows of points, each row lit at its edge
        for f in ("front", "back"):
            for y in range(1, 9):
                for x in range(8):
                    c = leaf if role == "warden" else mul(warm, 0.9)
                    s.dot("body", f, x, y, mul(c, 1.2 if y % 3 == 0 else 0.82 if (x + y // 3 * 2) % 4 == 0 else 1.0))
        belt(s, boot, row=8, buckle=GOLD)
        for y in (9, 10, 11):
            for x in range(8):
                if (x + y) % 4 or y < 11:
                    s.dot("jacket", "front", x, y, mul(leaf, 0.7 + 0.12 * (x % 2)))
                    s.dot("jacket", "back", x, y, mul(leaf, 0.66 + 0.12 * (x % 2)))
        trousers(s, mul(boot, 1.25), boot, 5)
        gloves(s, boot, 7)
        wears |= MANTLE | (CLOAK if role == "bladesinger" else QUIVER)
        wears |= CIRCLET if role == "bladesinger" else 0
    else:
        shirt(s, cream if rnd.random() < 0.6 else mul(leaf, 1.15), "rolled" if role in ("grovekeeper", "herbalist") else "full", skin, collar=trim)
        robe = role in ("teakeeper", "weaver", "villager") and rnd.random() < 0.6
        vest(s, warm if role in ("weaver", "teakeeper", "villager") else leaf, trim=trim, buttons=trim)
        if robe:
            skirt(s, mul(warm if role != "villager" else leaf, 0.85))
        else:
            trousers(s, mul(leaf, 0.62), boot, 7)
        belt(s, boot, row=8, buckle=trim)
        if role == "herbalist":
            apron(s, mul(cream, 0.9), bib=True)
            dust(s, mul(leaf, 1.1), 0.07, ("body",), (5, 11), seed=2)
            satchel(s, boot)
        elif role == "grovekeeper":
            gloves(s, boot, 8)
            dust(s, hexc("5a4632"), 0.12, ("rleg", "lleg"), (5, 11), seed=3)
            wears |= MANTLE
        elif role == "bowyer":
            tool_belt(s, boot)
            gloves(s, boot, 9)
            wears |= QUIVER
        elif role == "weaver":
            scarf(s, pick(WARM))
            for k, c in enumerate((GOLD, leaf, warm)):               # threads over the shoulder
                s.rect("jacket", "front", 5 + k // 2, 3 + k, 6, 4 + k, c)
        elif role == "teakeeper":
            apron(s, cream, bib=False, rows=(8, 11))
        elif rnd.random() < 0.5:
            wears |= MANTLE
    face(s, skin, hair, pick(ELF_EYES), look)
    hair_style(s, hair, "side" if wears & HAIR_TAIL else "crop", skin)
    s.cloth("head", hair[1], ("back",), rough=0.14, rows=(0, 6))
    if role in ("spirit_elder", "singer", "enchanter"):               # painted marks on the cheeks
        for x in (1, 6):
            s.dot("head", "front", x, 5, mul(trim, 0.95))
            s.dot("head", "front", x, 6, mul(trim, 0.8))

    p = Sheet(seed)
    ear = lambda f, x, y, w, h: skin[0] if f in ("front", "bottom") or x == w - 1 and f in ("right", "left") and y == 0 else skin[1]  # noqa: E731
    for u, w, h, d in ((0, 1, 3, 2), (6, 1, 2, 2), (12, 1, 1, 2)):
        p.paint(u, 0, w, h, d, ear)
    if rnd.random() < 0.5:
        p.px[8, 3] = GOLD                                              # a ring in the ear
    p.strands(0, 16, 9, 11, 2, hair, 1)
    p.strands(0, 30, 7, 3, 1, hair, 2, ragged=True)
    p.strands(24, 16, 3, 3, 3, hair, 3)
    for x in range(24, 36):
        p.px[x, 20] = mul(trim, 0.9)                                   # the band around the tail
    p.strands(24, 24, 2, 10, 2, hair, 4)
    p.strands(36, 16, 1, 8, 1, hair, 5)
    for x in range(36, 40):
        p.px[x, 22] = trim
    metal = trim if role != "bladesinger" else hexc("c9ccd0")
    p.paint(20, 0, 9, 1, 1, lambda f, x, y, w, h: metal if x % 2 else mul(metal, 0.8))
    p.paint(20, 3, 1, 2, 1, lambda f, x, y, w, h: hexc({"enchanter": "b48ae0", "bladesinger": "e07a5a"}.get(role, "9ccf6a")))
    p.paint(26, 3, 1, 3, 1, lambda f, x, y, w, h: mul(leaf, 1.45 - 0.2 * y))
    p.paint(20, 6, 1, 1, 1, lambda f, x, y, w, h: GOLD)
    over = {"warden": mul(leaf, 0.75), "bladesinger": mul(warm, 0.65), "spirit_elder": leaf}.get(role, mul(leaf, 0.9))
    # the mantle is sewn from leaves: a point every three pixels, veins down the middle
    p.cloth(0, 36, 10, 3, 6, over, trim=mul(over, 1.4), scallop=True, rough=0.2)
    p.paint(44, 16, 9, 16, 1, lambda f, x, y, w, h: None if y >= h - 1 and x % 3 == 0 else trim if y == h - 2 and w > 1
            else mul(over, (0.86 if x % 3 == 0 else 1.0) * (1.05 - 0.018 * y) + 0.08 * h01(x, y, seed)))
    p.paint(40, 36, 3, 9, 3, lambda f, x, y, w, h: hexc("2a2018") if f == "top" else mul(boot, 1.5 if y in (1, 7) else 1.1 + 0.1 * h01(x, y, seed)))
    p.paint(52, 36, 2, 3, 2, lambda f, x, y, w, h: (cream if y < 2 else hexc("8a6a48")) if (x + y // 2) % 2 == 0 or y < 2 else None)
    return s, slim, p, wears


# ---------------------------------------------------------------- dwarves

DWARF_SKIN = [("9a6248", "c8896a", "de a688".replace(" ", "")), ("a8745a", "d29a7c", "e6b698"), ("7a4c36", "9e6a4c", "b88464"), ("5a3828", "7a5038", "94684c"), ("b0705c", "d89080", "eab0a0")]
DWARF_HAIR = ["a8431c", "8a3a1c", "c4702a", "5a3520", "2e221c", "b8a488", "8f8b84", "d6d0c4", "6e4422"]
DWARF_EYES = ["4a3a22", "6a5030", "4f5a62", "3b2a1c"]
HIDE = ["5a3a24", "6e4a2c", "46301e", "7c5432"]
WOOL = ["7a2f24", "8a5a24", "4a4f3a", "5c4636", "6a3a2a", "3e3a4a", "8c7446"]
STEEL = ["7d838a", "6c6f74", "8f8a80"]


def dwarf(role, seed, woman):
    rnd = random.Random(seed)
    pick = lambda pool: hexc(rnd.choice(pool))  # noqa: E731
    skin = tone(rnd.choice(DWARF_SKIN))
    old = role in ("forge_thane", "chronicler")
    hc = pick(["b0aca4", "d6d0c4", "8f8b84"]) if role == "chronicler" else hexc("c9c2b4") if role == "forge_thane" else pick(DWARF_HAIR)
    hair = ramp3(hc)
    look = dict(age=2 if old else rnd.choice((0, 1)), narrow=rnd.random() < 0.3, brow="heavy", nose=0, nose_big=True,
                mouth=rnd.choice(("smile", "flat", "wide")), blush=rnd.random() < 0.6, freckles=woman and rnd.random() < 0.4,
                scar=rnd.random() < 0.15, beard=None)
    s = Npc(False, seed)
    hide, wool, steel, boot = pick(HIDE), pick(WOOL), pick(STEEL), pick(["2e2018", "3a2a1e", "241c18"])
    wears = SIDE_BRAIDS if woman else rnd.choice((BEARD_FULL, BEARD_FORK, BEARD_FULL, BEARD_SHORT))
    if role == "forge_thane":
        wears = BEARD_FULL
        coat(s, hexc("5a1f1c"), trim=GOLD, skin=skin, inner=mul(hide, 0.8))
        gloves(s, hide, 7)
        trousers(s, mul(hide, 0.8), boot, 6)
        for side in ("rarm", "larm"):
            s.bands(side, 6, 6, GOLD)
        wears |= MANTLE | CLOAK | HELM | BELLY
    elif role == "shieldguard":
        chainmail(s, steel)
        tabard(s, wool, emblem=lambda q: (q.rect("body", "front", 3, 3, 4, 3, GOLD), q.rect("body", "front", 3, 4, 3, 6, GOLD), q.dot("body", "front", 4, 5, GOLD)))
        pauldrons(s, steel)
        gloves(s, mul(steel, 0.75), 8)
        trousers(s, mul(hide, 0.7), mul(steel, 0.8), 5)
        wears |= HELM | MANTLE
    elif role in ("miner", "delver"):
        shirt(s, mul(wool, 0.9), "rolled", skin)
        vest(s, hide)
        tool_belt(s, mul(hide, 0.8))
        gloves(s, mul(hide, 0.7), 9)
        trousers(s, mul(hide, 0.65), boot, 7)
        dust(s, hexc("3a3836"), 0.14, seed=4)
        s.dot("head", "front", 6, 5, hexc("4a4038"))
        wears |= HELM | LAMP
    elif role in ("runesmith", "weaponsmith"):
        shirt(s, mul(wool, 0.75), "short" if role == "weaponsmith" else "rolled", skin)
        apron(s, hide, top=0)
        gloves(s, mul(hide, 0.7), 8)
        trousers(s, hexc("3a322c"), boot, 7)
        dust(s, hexc("26211e"), 0.09, ("body", "rarm", "larm"), seed=5)
        if role == "runesmith":                                       # runes burnt into the leather
            for x, y in ((2, 6), (2, 7), (3, 6), (3, 8), (5, 6), (5, 7), (5, 8), (4, 7)):
                s.dot("body", "front", x, y, hexc("f0a040"), glow=True)
        wears |= BELLY if role == "weaponsmith" and not woman else 0
    elif role in ("brewmaster", "hearthkeeper"):
        shirt(s, pick(["e0d6c0", "d2c4a8"]), "rolled", skin)
        vest(s, wool)
        apron(s, pick(["d8cdb4", "c4b494"]), bib=role == "hearthkeeper")
        trousers(s, mul(hide, 0.75), boot, 8)
        dust(s, hexc("8a5a2a") if role == "brewmaster" else hexc("f4efe4"), 0.06, ("body",), (4, 11), seed=6)
        wears |= BELLY
    elif role == "stonemason":
        shirt(s, pick(["b0a48e", "9a8f7c"]), "rolled", skin)
        apron(s, hexc("6a6660"), bib=True)
        tool_belt(s, hide)
        trousers(s, mul(wool, 0.7), boot, 8)
        dust(s, hexc("cfcac0"), 0.13, seed=7)
    elif role == "gemcutter":
        coat(s, hexc("4a3458"), trim=COPPER, open_front=False, skin=skin)
        trousers(s, hexc("33291f"), boot, 8)
        belt(s, hide, buckle=GOLD)
        for y, c in ((3, "d0503a"), (5, "e0b040"), (6, "7a5ac0")):      # samples on a chain
            s.dot("body", "front", 6, y, hexc(c))
    else:                                                              # chronicler
        coat(s, mul(wool, 0.8), trim=GOLD, skin=skin, inner=hexc("d8ccb0"))
        skirt(s, mul(wool, 0.72))
        satchel(s, hide)
        wears |= MANTLE
    face(s, skin, hair, pick(DWARF_EYES), look)
    hair_style(s, hair, "crop" if woman or rnd.random() < 0.7 or wears & HELM else "bald", skin)
    s.cloth("head", hair[1], ("back",), rough=0.14, rows=(0, 6))
    if not woman:
        beard(s, hair, "full", skin)
    for f in ("right", "left"):                                        # ears, small and round
        s.rect("head", f, 3, 4, 4, 5, skin[0])
        s.dot("head", f, 3, 4, skin[2])

    p = Sheet(seed)
    p.paint(0, 0, 2, 2, 2, lambda f, x, y, w, h: mul(skin[1], 1.05) if y == 0 else mul((min(255, skin[1][0] + 14), skin[1][1], skin[1][2], 255), 0.97))
    p.strands(8, 0, 3, 1, 1, hair if not old else ramp3(mul(hc, 1.1)))
    p.strands(16, 0, 4, 2, 1, hair, 7)
    p.strands(0, 16, 8, 5, 3, hair, 8, fade=0.1)
    p.strands(0, 24, 6, 4, 2, hair, 8, fade=0.16)
    p.strands(0, 30, 3, 2, 2, hair, 8, ragged=True)
    band = GOLD if role in ("forge_thane", "gemcutter", "chronicler") else COPPER if rnd.random() < 0.5 else mul(IRON, 1.1)
    if wears & BEARD_FULL:                                             # a ring holds the end together
        for x in range(0, 16):
            p.px[x, 28] = band if x % 2 else mul(band, 0.8)
    p.strands(26, 0, 8, 3, 2, hair, 9, ragged=True)
    p.braid(24, 16, 2, 8, 2, hair)
    p.paint(24, 27, 3, 2, 3, lambda f, x, y, w, h: mul(band, 1.15 if y == 0 else 0.85))
    p.braid(34, 16, 2, 9, 2, hair)
    p.braid(46, 0, 5, 4, 3, hair)
    iron = GOLD if role == "forge_thane" else steel if role == "shieldguard" else hexc("8a6a3a")
    dark = mul(iron, 0.7)
    p.paint(0, 36, 9, 4, 9, lambda f, x, y, w, h: mul(iron, 0.92 + 0.14 * h01(x // 2, y // 2, seed)) if x not in (0, w - 1) or f == "top" else dark)
    if role != "forge_thane":
        for x in (10, 13, 17):
            p.px[x, 46] = mul(iron, 1.35)                               # rivets
    p.paint(0, 50, 10, 1, 10, lambda f, x, y, w, h: (dark if f != "top" else mul(iron, 0.9)) if role != "forge_thane" or f != "top" else GOLD)
    p.paint(40, 36, 1, 1, 9, lambda f, x, y, w, h: mul(iron, 1.15))
    p.paint(40, 50, 3, 3, 1, lambda f, x, y, w, h: hexc("ffdf8a") if f == "front" and x == 1 and y == 1 else hexc("f2b04a") if f == "front" and (x == 1 or y == 1) else hexc("5a4a30"))
    fur = pick(["6a5644", "4a3c30", "8c7a64"])
    # a fur collar: tufts of three colours, ragged below
    p.paint(64, 0, 10, 3, 6, lambda f, x, y, w, h: None if f not in ("top", "bottom") and y == 2 and h01(x, 1, seed) < 0.4
            else mul(fur, 0.75 + 0.6 * h01(x, y // 2 + len(f), seed)))
    cape = hexc("6a1f1c") if role == "forge_thane" else mul(wool, 0.8)
    p.paint(84, 18, 9, 14, 1, lambda f, x, y, w, h: GOLD if y == h - 2 else mul(cape, (0.86 if x % 4 == 0 else 1.0) + 0.08 * h01(x, y, seed)))
    p.paint(64, 10, 9, 2, 5, lambda f, x, y, w, h: mul(hide, 0.8 if y else 1.05))
    p.paint(96, 10, 3, 3, 1, lambda f, x, y, w, h: mul(band, 0.7) if (x, y) == (1, 1) else mul(band, 1.1 - 0.1 * y))
    # the belly wears whatever the shirt wears there
    body = s.p["body"]["front"]
    fx, fy = body[0], body[1]
    p.paint(64, 18, 7, 6, 1, lambda f, x, y, w, h: s.px[fx + min(7, x if w > 1 else 3), fy + 4 + min(5, y)])
    return s, False, p, wears


# ---------------------------------------------------------------- name stones

def name_stone(people, seed):
    im = Image.new("RGBA", (16, 16))
    px = im.load()
    base = hexc("dcd8cc") if people == "elves" else hexc("5d5a5c")
    ink = hexc("7a8a4a") if people == "elves" else hexc("e0913a")
    for y in range(16):
        for x in range(16):
            edge = x in (0, 15) or y in (0, 15)
            c = mul(base, 0.9 + 0.14 * h01(x // 2, y // 2, seed) + 0.05 * h01(x, y, seed + 1))
            if edge:
                c = mul(base, 0.78)
            elif x == 1 or y == 1:
                c = mul(base, 1.1)
            px[x, y] = c
    if people == "elves":                                              # a sprig with six leaves around the name
        for y in range(3, 14):
            px[7 + (y % 4 == 0), y] = mul(ink, 0.75)
        for y, side in ((4, 1), (6, -1), (8, 1), (10, -1), (12, 1), (3, -1)):
            for k in range(1, 4):
                px[7 + side * k, y - k // 2] = mul(ink, 1.3 - 0.15 * k)
                if k == 2:
                    px[7 + side * k, y - k // 2 + 1] = ink
    else:                                                              # a carved frame with three runes, warm like embers
        for k in range(3, 13):
            for a, b in ((k, 3), (k, 12), (3, k), (12, k)):
                px[a, b] = mul(base, 0.6)
        for x0, rune in ((4, ((0, 0), (0, 1), (0, 2), (0, 3), (0, 4), (1, 1), (1, 3))), (7, ((0, 0), (0, 1), (1, 2), (0, 3), (0, 4), (1, 1), (1, 3))), (10, ((1, 0), (1, 1), (1, 2), (1, 3), (1, 4), (0, 0), (0, 2)))):
            for x, y in rune:
                px[x0 + x, 5 + y] = ink
                px[x0 + x, 6 + y] = mul(ink, 1.15) if (x, y + 1) in rune else mul(ink, 0.7)
    return im


# ---------------------------------------------------------------- output

def java(people):
    rows = []
    for role in ELVES + DWARVES:
        mine = [people[f"{role}_{n}"] for n in range(EACH)]
        rows.append(f'        put("{role}", new boolean[]{{{", ".join("true" if m[1] else "false" for m in mine)}}}, {", ".join(str(m[3]) for m in mine)});')
    return f"""package com.projectzero.client.peoples;

import com.projectzero.ProjectZero;
import com.projectzero.peoples.FolkEntity;
import net.minecraft.resources.ResourceLocation;

import java.util.HashMap;
import java.util.Map;

/** Who looks like what among elves and dwarves. GENERATED by tools/textures/peoples_skins.py; do not hand-edit, re-run the script. */
final class FolkSkins {{
    /** @param wears bits from {{@link FolkParts}} */
    record Skin(ResourceLocation skin, ResourceLocation parts, boolean slim, int wears) {{}}

    private static final Map<String, Skin[]> SKINS = new HashMap<>();

    static {{
{chr(10).join(rows)}
    }}

    private FolkSkins() {{}}

    static Skin of(FolkEntity folk) {{
        Skin[] all = SKINS.get(folk.role().id());
        return all[Math.floorMod(folk.getUUID().hashCode(), all.length)];
    }}

    private static void put(String role, boolean[] slim, int... wears) {{
        Skin[] all = new Skin[wears.length];
        for (int k = 0; k < all.length; k++) {{
            String at = "textures/entity/folk/" + role + "_" + k;
            all[k] = new Skin(ProjectZero.id(at + ".png"), ProjectZero.id(at + "_parts.png"), slim[k], wears[k]);
        }}
        SKINS.put(role, all);
    }}
}}
"""


def build():
    out = {}
    for j, role in enumerate(ELVES):
        for n in range(EACH):
            s, slim, p, wears = elf(role, 7000 + j * 41 + n * 113)
            out[f"{role}_{n}"] = (s.finish(), slim, p.im, wears)
    for j, role in enumerate(DWARVES):
        for n in range(EACH):
            s, slim, p, wears = dwarf(role, 9000 + j * 43 + n * 109, woman=n == 1 and role != "forge_thane")
            out[f"{role}_{n}"] = (s.finish(), slim, p.im, wears)
    return out


def main():
    people = build()
    folder = ROOT / "entity/folk"
    folder.mkdir(parents=True, exist_ok=True)
    for n, (skin, _, parts, _) in people.items():
        save(skin, folder / f"{n}.png")
        save(parts, folder / f"{n}_parts.png")
    for k, p in enumerate(("elves", "dwarves")):
        save(name_stone(p, 40 + k), ROOT / f"block/name_stone_{p}.png")
    JAVA.write_text(java(people))
    print(f"wrote {len(people)} people")
    if "--preview" in sys.argv:
        from townsfolk_skins import sheet
        sheet({k: v[:2] for k, v in people.items()}, {}, {}, Path(sys.argv[sys.argv.index("--preview") + 1]))


if __name__ == "__main__":
    main()
