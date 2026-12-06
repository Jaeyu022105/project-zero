"""Mage robe textures (MAGIC-COMBAT-PLAN §10h): our own designs.

- models/armor/mage_cloth.png    128x64 greyscale cloth for every robe part; tinted by the dye.
- models/armor/mage_trim_<set>   trim, hems, embroidery and school details, already coloured.
- models/armor/mage_glow_<set>   the emissive embroidery (drawn additively, brighter with charge).
- models/armor/mage_ring.png     the glowing Circle rings stitched on the mantle.
- item/mage_*.png + *_trim.png   item icons: layer0 cloth (tinted by dye), layer1 trim (tinted by school).
- school rune, stitches, needle, Runeloom block, mantle and cape slot icons.

The UV layout matches MageRobeModel and MageGarbLayer. Run: python tools/textures/mage_robes.py
"""
import os
import random

from PIL import Image

ROOT = os.path.join(os.path.dirname(__file__), "..", "..", "src", "main", "resources", "assets", "projectzero", "textures")
ARMOR = os.path.join(ROOT, "models", "armor")
ITEM = os.path.join(ROOT, "item")
BLOCK = os.path.join(ROOT, "block")
SLOTS = os.path.join(ROOT, "gui", "slots")
for d in (ARMOR, ITEM, BLOCK, SLOTS):
    os.makedirs(d, exist_ok=True)

W, H = 128, 64

# set id -> (trim colour, accent, emissive tint) ; cloth colour comes from the dye in game.
SETS = {
    "hedge": ((0xB9, 0xA2, 0x7A), (0x6B, 0x55, 0x3A), None),
    "apprentice": ((0xC9, 0xC2, 0xE0), (0x8A, 0x6A, 0x45), (0xC9, 0xC2, 0xE0)),
    "arcane": ((0x7F, 0xD8, 0xFF), (0xE8, 0xF8, 0xFF), (0x7F, 0xD8, 0xFF)),
    "sun": ((0xF2, 0xB3, 0x3D), (0xFF, 0x7A, 0x1F), (0xFF, 0xB0, 0x40)),
    "frost": ((0x6F, 0xB8, 0xF0), (0xF4, 0xFB, 0xFF), (0x9F, 0xD8, 0xFF)),
    "storm": ((0xF4, 0xF0, 0xA8), (0xC0, 0x7A, 0x3A), (0xF8, 0xF4, 0xB0)),
    "hex": ((0xB0, 0x6C, 0xFF), (0x3A, 0x1A, 0x50), (0xC0, 0x80, 0xFF)),
    "soul": ((0x3F, 0xE0, 0xC5), (0xE9, 0xFF, 0xFB), (0x60, 0xF0, 0xD8)),
    "blight": ((0xA7, 0xD6, 0x5A), (0x8A, 0x5A, 0x30), (0xB8, 0xE8, 0x60)),
    "geomancy": ((0xD0, 0xB0, 0x7A), (0x8C, 0x80, 0x74), (0xE0, 0xC0, 0x80)),
}


def faces(u, v, w, h, d):
    """Box UV faces as (name, x, y, width, height), Minecraft's layout."""
    return [
        ("top", u + d, v, w, d), ("bottom", u + d + w, v, w, d),
        ("right", u, v + d, d, h), ("front", u + d, v + d, w, h),
        ("left", u + d + w, v + d, d, h), ("back", u + d + w + d, v + d, w, h),
    ]


# Every cloth box on the sheet (u, v, w, h, d, kind)
BOXES = [
    (64, 0, 12, 1, 12, "brim"), (64, 14, 7, 3, 7, "cone"), (92, 14, 5, 3, 5, "cone"),
    (112, 14, 3, 3, 3, "cone"), (112, 0, 2, 2, 2, "cone"),
    (0, 32, 8, 8, 8, "hood"), (32, 32, 8, 6, 1, "drape"),
    (16, 16, 8, 12, 4, "body"), (50, 32, 9, 2, 5, "collar"),
    (40, 16, 4, 6, 4, "arm_up"), (40, 21, 4, 7, 4, "arm_low"), (78, 32, 5, 4, 5, "cuff"),
    (0, 16, 4, 6, 4, "leg_up"), (0, 21, 4, 7, 4, "boot"),
    (0, 48, 9, 11, 1, "skirt"), (20, 48, 9, 11, 1, "skirt"), (40, 48, 1, 11, 5, "skirt"), (52, 48, 1, 11, 5, "skirt"),
    (64, 52, 12, 3, 6, "mantle"), (100, 48, 10, 14, 1, "cape"),
]

SHADE = {"top": 1.12, "front": 1.0, "left": 0.86, "right": 0.86, "back": 0.92, "bottom": 0.7}


def cloth_sheet():
    img = Image.new("RGBA", (W, H), (0, 0, 0, 0))
    px = img.load()
    rnd = random.Random(7)
    for (u, v, w, h, d, kind) in BOXES:
        for name, x0, y0, fw, fh in faces(u, v, w, h, d):
            for y in range(fh):
                for x in range(fw):
                    if kind == "leg_up":
                        continue  # boots only below the knee
                    if kind == "boot" and name in ("front", "left", "right", "back") and y < 2:
                        continue
                    base = 0.78 * SHADE[name]
                    # woven texture: soft vertical folds + a little grain
                    fold = 0.05 if (x + (y // 3)) % 4 == 0 else 0.0
                    grain = rnd.uniform(-0.035, 0.035)
                    if kind in ("skirt", "cape", "drape") and name in ("front", "back"):
                        fold += 0.08 if x % 3 == 1 else (-0.06 if x % 3 == 2 else 0)
                        base -= 0.12 * (y / max(1, fh))  # deeper folds toward the hem
                    if kind == "boot":
                        base *= 0.72
                    g = max(0, min(255, int(255 * (base + fold + grain))))
                    px[x0 + x, y0 + y] = (g, g, g, 255)
    # The hood's face opening.
    for y in range(2, 8):
        for x in range(1, 7):
            px[8 + x, 40 + y] = (0, 0, 0, 0)
    return img


def trim_sheet(set_id):
    trim, accent, _ = SETS[set_id]
    img = Image.new("RGBA", (W, H), (0, 0, 0, 0))
    px = img.load()
    dark = tuple(int(c * 0.6) for c in trim) + (255,)
    lit = tuple(min(255, int(c * 1.15)) for c in trim) + (255,)
    t = trim + (255,)
    hedge = set_id == "hedge"

    def put(x, y, c):
        if 0 <= x < W and 0 <= y < H:
            px[x, y] = c

    for (u, v, w, h, d, kind) in BOXES:
        for name, x0, y0, fw, fh in faces(u, v, w, h, d):
            if name in ("top", "bottom"):
                if kind == "brim" and name == "top":
                    # a band around the crown on the brim
                    for x in range(fw):
                        for y in range(fh):
                            if (x in (3, fw - 4) and 3 <= y <= fh - 4) or (y in (3, fh - 4) and 3 <= x <= fw - 4):
                                put(x0 + x, y0 + y, dark if hedge else t)
                continue
            if kind in ("skirt", "cape", "drape", "body", "cuff", "mantle", "collar", "brim", "boot", "hood"):
                # hem along the bottom edge (two rows: trim + shadow)
                if fh >= 3 and kind not in ("hood", "collar"):
                    for x in range(fw):
                        put(x0 + x, y0 + fh - 1, dark)
                        put(x0 + x, y0 + fh - 2, t if not hedge else dark)
                if kind == "collar":
                    for x in range(fw):
                        put(x0 + x, y0, lit)
                if kind == "hood" and name == "front":
                    for y in range(fh):
                        put(x0, y0 + y, t)
                        put(x0 + fw - 1, y0 + y, t)
                    for x in range(fw):
                        put(x0 + x, y0, t)
            if hedge:
                # patches on rags instead of embroidery
                if kind in ("body", "skirt") and name == "front":
                    for y in range(3, 6):
                        for x in range(1, 4):
                            put(x0 + x, y0 + y, (0x7A, 0x66, 0x48, 255) if (x + y) % 3 else (0x5E, 0x4C, 0x34, 255))
                continue
            # rune embroidery: a dotted band up the front of the robe and skirt, and on cuffs and cape
            if name == "front" and kind in ("body", "skirt", "cape"):
                cx = x0 + fw // 2
                for y in range(1, fh - 2):
                    if y % 2 == 0:
                        put(cx, y0 + y, t)
                    if y % 4 == 1:
                        put(cx - 1, y0 + y, lit)
                        put(cx + 1, y0 + y, lit)
                if kind == "body":
                    for x in range(fw):
                        put(x0 + x, y0 + 7, dark)  # belt
                    put(cx, y0 + 7, lit)
            if kind == "cuff":
                for x in range(fw):
                    if x % 2 == 0:
                        put(x0 + x, y0 + 1, t)

    # Hood: hollow the face opening on the hood shell's front so the face shows.
    u, v, w, h, d = 0, 32, 8, 8, 8
    for y in range(2, 8):
        for x in range(1, 7):
            px[u + d + x, v + d + y] = (0, 0, 0, 0)
    # School details (the parts only shown for that set read these regions)
    detail_regions = {
        "pin": (98, 32, 1, 2, 1), "lantern": (102, 32, 2, 3, 2), "rod": (110, 32, 1, 5, 1),
        "mushroom": (114, 32, 2, 2, 2), "pauldron": (64, 44, 5, 3, 5), "veil": (84, 44, 8, 4, 0),
        "clasp": (100, 44, 3, 3, 0), "icicles": (106, 44, 8, 2, 0),
    }
    colours = {
        "pin": (0xBF, 0xF4, 0xFF), "lantern": (0x3F, 0xE0, 0xC5), "rod": (0xC0, 0x7A, 0x3A),
        "mushroom": (0xC0, 0x40, 0x30), "pauldron": (0x8C, 0x80, 0x74), "veil": (0x3A, 0x1A, 0x50),
        "clasp": (0xF2, 0xB3, 0x3D), "icicles": (0xE8, 0xF8, 0xFF),
    }
    rnd = random.Random(set_id)
    for key, (u, v, w, h, d) in detail_regions.items():
        c = colours[key]
        for name, x0, y0, fw, fh in faces(u, v, w, h, d):
            for y in range(fh):
                for x in range(fw):
                    k = 1.0 + rnd.uniform(-0.12, 0.12)
                    if key == "veil" and (x + y) % 2 == 1:
                        continue  # a sheer veil
                    if key == "icicles" and x % 2 == 1 and y == fh - 1:
                        continue  # jagged fringe
                    if key == "mushroom" and name == "top":
                        k = 1.2 if (x + y) % 2 else 0.9
                    put(x0 + x, y0 + y, tuple(max(0, min(255, int(ch * k))) for ch in c) + (255,))
    # Ring slot (unused by the trim pass but harmless)
    return img


def glow_sheet(set_id):
    """Emissive copy: only the brightest embroidery of the trim (and the lantern, pin and rods)."""
    trim_img = trim_sheet(set_id)
    tint = SETS[set_id][2]
    img = Image.new("RGBA", (W, H), (0, 0, 0, 0))
    if tint is None:
        return img
    src = trim_img.load()
    px = img.load()
    t = SETS[set_id][0]
    lit = tuple(min(255, int(c * 1.15)) for c in t)
    for y in range(H):
        for x in range(W):
            r, g, b, a = src[x, y]
            if a and ((r, g, b) == lit or (r, g, b) == t):
                px[x, y] = tint + (255,)
    for (u, v, w, h) in ((98, 32, 4, 3), (102, 32, 8, 5), (110, 32, 4, 6)):
        for y in range(v, v + h):
            for x in range(u, u + w):
                if src[x, y][3]:
                    px[x, y] = tint + (255,)
    return img


def ring_sheet():
    img = Image.new("RGBA", (W, H), (0, 0, 0, 0))
    for x in range(2):
        for y in range(2):
            img.putpixel((x, y), (255, 255, 255, 255))
    return img


# ---------------------------------------------------------------- items (16x16)

def icon(shape, trim_rows, seed=1):
    """shape: list of 16 strings; '#' cloth, '.' empty, 'o' outline. trim pixels from trim_rows set."""
    base = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    over = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    rnd = random.Random(seed)
    for y, row in enumerate(shape):
        for x, ch in enumerate(row):
            if ch == "o":
                base.putpixel((x, y), (60, 60, 60, 255))
            elif ch in "#t*":
                g = 150 + (25 if x < 8 else 0) - y * 3 + rnd.randint(-8, 8)
                if ch == "#":
                    base.putpixel((x, y), (g, g, g, 255))
                if ch == "t":
                    over.putpixel((x, y), (230, 230, 230, 255))
                if ch == "*":
                    over.putpixel((x, y), (255, 255, 255, 255))
                    base.putpixel((x, y), (g, g, g, 255))
    return base, over


HAT = [
    "................",
    "........oo......",
    ".......o#oo.....",
    "......o##o......",
    "......o##o......",
    ".....o####o.....",
    ".....o####o.....",
    "....o######o....",
    "....otttttto....",
    "....o######o....",
    "..oo########oo..",
    ".o############o.",
    "o##############o",
    ".otttttttttttto.",
    "..oooooooooooo..",
    "................",
]
ROBE = [
    "................",
    "...ooo....ooo...",
    "..o##otttto##o..",
    ".o###o####o###o.",
    "o####o#*##o####o",
    "o###o##t##o####o",
    "o##oo##*###oo##o",
    "ottoo##t###ootto",
    ".oo.o##*###o.oo.",
    "....o##t###o....",
    "....ottttttto...",
    "....o##*####o...",
    "...o###t#####o..",
    "...o###*#####o..",
    "...otttttttttto.",
    "...ooooooooooo..",
]
SKIRT = [
    "................",
    "....oooooooo....",
    "....otttttto....",
    "...o###*####o...",
    "...o###t####o...",
    "..o####*#####o..",
    "..o####t#####o..",
    "..o###o*o####o..",
    ".o####o#o#####o.",
    ".o####o#o#####o.",
    ".o###o###o####o.",
    "o####o###o#####o",
    "o####o###o#####o",
    "otttto###ottttto",
    "ooooo.....ooooo.",
    "................",
]
BOOTS = [
    "................",
    "................",
    "...oooo..oooo...",
    "...o##o..o##o...",
    "...otto..otto...",
    "...o##o..o##o...",
    "...o##o..o##o...",
    "...o##o..o##o...",
    "...o##o..o##o...",
    "..o###o.o###o...",
    ".o####oo####o...",
    "o#####oo#####o..",
    "otttttooottttto.",
    "oooooooooooooo..",
    "................",
    "................",
]
MANTLE = [
    "................",
    "................",
    "................",
    ".....oooooo.....",
    "...oo##tt##oo...",
    "..o####**####o..",
    ".o###########o..",
    "o##o########o##o",
    "o#o..........o#o",
    "oto..........oto",
    "oo............oo",
    "................",
    "................",
    "................",
    "................",
    "................",
]
CLOAK = [
    "................",
    "...oooooooooo...",
    "...otttttttto...",
    "...o###*####o...",
    "..o####t#####o..",
    "..o####*#####o..",
    "..o###########o.",
    ".o####t#t######o",
    ".o#############o",
    ".o###*###*#####o",
    "o###############o"[:16],
    "o###############"[:16],
    "o##############o",
    "otttttttttttttto",
    "oooooooooooooooo",
    "................",
]


def save(img, *path):
    img.save(os.path.join(*path))


def main():
    save(cloth_sheet(), ARMOR, "mage_cloth.png")
    for s in SETS:
        save(trim_sheet(s), ARMOR, "mage_trim_%s.png" % s)
        save(glow_sheet(s), ARMOR, "mage_glow_%s.png" % s)
    save(ring_sheet(), ARMOR, "mage_ring.png")
    for name, shape in (("mage_hat", HAT), ("mage_robe", ROBE), ("mage_skirt", SKIRT), ("mage_boots", BOOTS),
                        ("mage_mantle", MANTLE), ("mage_cloak", CLOAK)):
        base, over = icon(shape, None, seed=sum(map(ord, name)))
        save(base, ITEM, name + ".png")
        save(over, ITEM, name + "_trim.png")
    # School rune: a slate tablet (layer0) with a glyph (layer1, tinted by school)
    rune = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    glyph = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    rnd = random.Random(3)
    for y in range(3, 14):
        for x in range(3, 13):
            edge = x in (3, 12) or y in (3, 13)
            g = 70 if edge else 95 + rnd.randint(-10, 10)
            rune.putpixel((x, y), (g, g, g + 8, 255))
    for (x, y) in [(7, 5), (8, 5), (6, 6), (9, 6), (7, 7), (8, 7), (7, 8), (8, 8), (6, 9), (9, 9), (7, 10), (8, 10), (5, 8), (10, 8)]:
        glyph.putpixel((x, y), (255, 255, 255, 255))
    save(rune, ITEM, "school_rune.png")
    save(glyph, ITEM, "school_rune_glyph.png")
    # Stitches: a spool with thread
    def spool(thread):
        img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
        for y in range(3, 13):
            for x in range(5, 11):
                if y in (3, 4, 11, 12):
                    img.putpixel((x - 1 if x == 5 else x, y), (150, 110, 70, 255))
                    img.putpixel((x + 1 if x == 10 else x, y), (150, 110, 70, 255))
                elif thread:
                    k = 1.15 if (x + y) % 2 else 0.9
                    img.putpixel((x, y), tuple(min(255, int(c * k)) for c in thread) + (255,))
        return img
    save(spool((0x50, 0x8C, 0xFF)), ITEM, "mana_stitch.png")
    save(spool((0xE0, 0xE8, 0xF0)), ITEM, "swiftweave_stitch.png")
    save(spool((0x7F, 0xD8, 0xFF)), ITEM, "wardthread_stitch.png")
    save(spool(None), ITEM, "school_stitch.png")
    over = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    for y in range(5, 11):
        for x in range(5, 11):
            over.putpixel((x, y), (255, 255, 255, 255) if (x + y) % 2 else (200, 200, 200, 255))
    save(over, ITEM, "school_stitch_thread.png")
    needle = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    for i in range(3, 13):
        needle.putpixel((i, 15 - i), (200, 205, 215, 255))
        if i < 12:
            needle.putpixel((i + 1, 15 - i), (120, 125, 135, 255))
    needle.putpixel((11, 3), (0, 0, 0, 0))
    needle.putpixel((12, 2), (90, 60, 40, 255))
    save(needle, ITEM, "unpicking_needle.png")
    # Runeloom block faces (16x16): dark wood frame, warp threads, a glowing rune bar
    def loom(face):
        img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
        rnd = random.Random(face)
        for y in range(16):
            for x in range(16):
                frame = x in (0, 1, 14, 15) or y in (0, 1, 14, 15)
                if frame:
                    g = 80 + rnd.randint(-8, 8)
                    img.putpixel((x, y), (g, int(g * 0.7), int(g * 0.45), 255))
                elif face == "front":
                    if x % 2 == 0:
                        img.putpixel((x, y), (200, 196, 214, 255))
                    elif y in (6, 7):
                        img.putpixel((x, y), (127, 216, 255, 255))
                    else:
                        img.putpixel((x, y), (40, 36, 52, 255))
                else:
                    g = 110 + rnd.randint(-10, 10)
                    img.putpixel((x, y), (g, int(g * 0.72), int(g * 0.48), 255))
        return img
    save(loom("front"), BLOCK, "runeloom_front.png")
    save(loom("side"), BLOCK, "runeloom_side.png")
    # Slot icons (faint outlines)
    for name, shape in (("mantle", MANTLE), ("cloak", CLOAK)):
        img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
        for y, row in enumerate(shape):
            for x, ch in enumerate(row):
                if ch == "o":
                    img.putpixel((x, y), (90, 110, 140, 160))
        save(img, SLOTS, name + ".png")


if __name__ == "__main__":
    main()
