"""Blocky 3D staffs and the broom for the Hanging Mist Sect (DESIGN-DOCUMENT §22i: monks carry
staffs and brooms, not tridents). Our own designs, built from cubes like the catalyst staffs.

Writes, under assets/projectzero:
  textures/item/monk/<style>.png   a 32x32 parts sheet (8x8 swatches)
  models/item/<item>.json          the 3D item model

Designs (all held at the middle of the shaft, like a monk's quarterstaff):
  training_staff     pale ash pole, two off-white cloth grip wraps, scuffed darker ends
  iron_shod_staff    dark lacquered wood, iron ferrules and rings at both ends, a leather grip
  broom              a bamboo handle with node rings, a straw head tied with a red cord
  pillarstone_staff  Houzhan's staff: chunky banded pillar-stone segments (grey tuff, calcite,
                     dark basalt) twisted against each other, bound with green vines, moss at the ends

Run from the repo root: python tools/textures/monk_staffs.py
"""
import json
import os
import random
import sys

from PIL import Image

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from blades_3d import box  # noqa: E402  (same slots and texel density)
from item_kit import _swatch  # noqa: E402

ROOT = os.path.join(os.path.dirname(__file__), "..", "..", "src", "main", "resources", "assets", "projectzero")
TEX = os.path.join(ROOT, "textures", "item", "monk")
MOD = os.path.join(ROOT, "models", "item")
os.makedirs(TEX, exist_ok=True)

SLOTS = {"a": (0, 0), "a2": (1, 0), "b": (2, 0), "b2": (3, 0),
         "c": (0, 1), "c2": (1, 1), "d": (2, 1), "d2": (3, 1),
         "e": (0, 2), "e2": (1, 2), "f": (2, 2), "f2": (3, 2),
         "g": (0, 3), "g2": (1, 3), "h": (2, 3), "h2": (3, 3)}

# a = main shaft, b = grip/wrap, c = end caps, d = accent, e/f/g = extra materials.
PALETTES = {
    "training_staff": dict(a=0xC9A878, a2=0xB08E5E, b=0xE4DCC8, b2=0xBFB49A, c=0x8C6A44, c2=0x6E5234,
                           d=0x7E8C6A, d2=0x5E6A4E, e=0, e2=0, f=0, f2=0, g=0, g2=0, h=0, h2=0),
    "iron_shod_staff": dict(a=0x5A2E22, a2=0x45231A, b=0x6E4A30, b2=0x523622, c=0x8E939A, c2=0x60656C,
                            d=0xB8BEC4, d2=0x7C8188, e=0, e2=0, f=0, f2=0, g=0, g2=0, h=0, h2=0),
    "broom": dict(a=0xC8C27A, a2=0xA6A05C, b=0x8E8A48, b2=0x6E6A36, c=0xD9B85C, c2=0xB8963E,
                  d=0xB0322A, d2=0x7E2018, e=0xE6CC78, e2=0xA88A40, f=0, f2=0, g=0, g2=0, h=0, h2=0),
    "pillarstone_staff": dict(a=0x8E8C84, a2=0x6E6C66, b=0xE2DCCC, b2=0xBDB6A4, c=0x4A4A50, c2=0x34343A,
                              d=0x5E8A3A, d2=0x3E6226, e=0x7FA858, e2=0x5A7E3C, f=0xA89A84, f2=0x847662,
                              g=0, g2=0, h=0, h2=0),
}

# What each swatch is made of; the materials are drawn by item_kit.py.
MATERIALS = {
    "training_staff": dict(a="wood", a2="wood", b="cloth", b2="cloth", c="wood", c2="wood", d="cloth", d2="cloth"),
    "iron_shod_staff": dict(a="wood", a2="wood", b="skin", b2="wrap", c="metal", c2="worn", d="metal", d2="metal"),
    "broom": dict(a="wood", a2="wood", b="wood", b2="wood", c="fur", c2="fur", d="wrap", d2="wrap", e="fur", e2="fur"),
    "pillarstone_staff": dict(a="stone", a2="stone", b="stone", b2="stone", c="stone", c2="stone", d="leaf", d2="leaf", e="leaf", e2="leaf", f="stone", f2="stone"),
}


def sheet(style):
    img = Image.new("RGBA", (32, 32), (0, 0, 0, 0))
    px = img.load()
    rnd = random.Random(sum(map(ord, style)))
    for slot, mat in MATERIALS[style].items():
        cx, cy = SLOTS[slot]
        _swatch(px, cx * 8, cy * 8, PALETTES[style][slot], mat, rnd)
    return img


def ring(y, h, w, part):
    return box((8 - w, y, 8 - w), (8 + w, y + h, 8 + w), part)


def _studs(y, w, part, size=0.35):
    """A stud on each of the four sides."""
    return [box((8 + dx * w - size, y - size, 8 + dz * w - size), (8 + dx * w + size, y + size, 8 + dz * w + size), part, ("y", 45, (8 + dx * w, y, 8 + dz * w)))
            for dx, dz in ((1, 0), (-1, 0), (0, 1), (0, -1))]


def training_staff():
    """A pale ash pole worn smooth by hands: proud grain, dents, two cloth grips wound edge over edge, a green sash
    tied in the middle with two loose tails, and darker ends bound in cord."""
    out = [ring(-14, 44, 0.72, "a"), box((7.6, -14, 7.18), (8.4, 30, 8.82), "a2"), box((7.18, -14, 7.6), (8.82, 30, 8.4), "a2")]
    for y in (-14.4, 27.9):
        out += [ring(y, 2.5, 0.95, "c"), ring(y + 0.4, 0.4, 1.08, "c2"), ring(y + 1.1, 0.4, 1.08, "c2"), ring(y + 1.8, 0.4, 1.08, "c2")]
    out += [ring(30.2, 0.5, 0.6, "c2"), ring(-14.9, 0.5, 0.6, "c2")]
    for y0 in (1.6, 10.2):
        out.append(ring(y0, 4.6, 0.86, "b2"))
        for i in range(6):
            out.append(box((6.98, y0 + 0.1 + i * 0.74, 6.98), (9.02, y0 + 0.6 + i * 0.74, 9.02), "b", ("z", 22.5 if i % 2 else -22.5, (8, y0 + 0.35 + i * 0.74, 8)) if i in (0, 5) else None))
    out += [ring(6.7, 2.8, 0.9, "d"), ring(7.6, 1.0, 1.08, "d2"), box((8.7, 7.3, 7.3), (9.9, 8.9, 8.7), "d")]
    for z, l, a in ((7.5, 3.4, 22.5), (8.2, 2.6, 45)):
        out.append(box((9.4, 7.8 - l, z), (9.62, 7.9, z + 0.7), "d2", ("z", a, (9.5, 7.8, z))))
    for y, x in ((-8, 8.6), (-3.4, 7.2), (18.6, 8.5), (23, 7.3)):   # dents and a knot
        out.append(box((x - 0.3, y, 8.5), (x + 0.5, y + 0.8, 8.88), "c2"))
    return out


def iron_shod_staff():
    """Dark lacquered wood shod in iron: stepped, studded ferrules with a blunt point at each end, two iron rings, a
    leather grip laced up one side."""
    out = [ring(-14, 42, 0.76, "a"), box((7.55, -13, 7.12), (8.45, 28, 8.88), "a2"), box((7.12, -13, 7.55), (8.88, 28, 8.45), "a2")]
    for s, y in ((-1, -11.0), (1, 27.0)):                    # ferrules, built outwards from y
        def seg(a, b, w, part):
            lo, hi = sorted((y + s * a, y + s * b))
            return ring(lo, hi - lo, w, part)
        out += [seg(0, 3.4, 1.05, "c"), seg(-0.3, 0.4, 1.25, "d"), seg(1.5, 2.0, 1.2, "d2"), seg(3.0, 3.6, 1.25, "d"), seg(3.6, 4.2, 0.75, "c2"), seg(4.2, 4.7, 0.45, "d")]
        out += _studs(y + s * 0.95, 1.05, "d") + _studs(y + s * 2.5, 1.05, "d")
    for y in (-5.4, 20.6):
        out += [ring(y, 1.2, 0.98, "c2"), ring(y + 0.35, 0.5, 1.15, "d2")] + _studs(y + 0.6, 1.1, "d", 0.28)
    out.append(ring(2.6, 10.6, 0.88, "b"))
    for i in range(12):
        out.append(ring(2.8 + i * 0.86, 0.36, 1.0, "b2"))
    for i in range(6):                                          # lacing
        out.append(box((7.4, 3.2 + i * 1.7, 8.9), (8.6, 3.5 + i * 1.7, 9.15), "d2", ("z", 45 if i % 2 else -45, (8, 3.35 + i * 1.7, 9))))
    out += [ring(2.2, 0.5, 1.1, "c2"), ring(13.1, 0.5, 1.1, "c2")]
    return out


def broom():
    """A sect broom: a bamboo handle with proud nodes, a flared head of separate straw bundles bound in three rows
    of red cord, uneven tips and a loop to hang it by."""
    out = [ring(-4, 34, 0.68, "a"), box((7.6, -4, 7.18), (8.4, 30, 8.82), "a2")]
    for y in (2, 8, 14, 20, 26):
        out += [ring(y, 0.4, 0.86, "b"), ring(y + 0.4, 0.4, 0.78, "b2")]
    out += [box((8.6, 10.6, 7.8), (10.0, 11.0, 8.2), "b", ("z", 22.5, (8.6, 10.8, 8))), box((9.6, 11.2, 7.5), (11.4, 11.4, 8.5), "a2", ("z", 22.5, (9.6, 11.3, 8)))]
    out += [ring(29.6, 0.8, 0.8, "b2"), box((7.7, 30.4, 7.9), (8.3, 31.8, 8.1), "d"), ring(-6.6, 3.0, 1.25, "c")]
    rnd = random.Random(11)
    for row, (z, n) in enumerate(((7.1, 7), (8.0, 8), (8.9, 7))):  # bundles of straw fanning out
        for i in range(n):
            u = (i + 0.5) / n * 2 - 1
            a = 22.5 if u > 0.55 else -22.5 if u < -0.55 else 0
            top, mid = 8 + u * 1.5, 8 + u * 2.7
            tip = -15.4 + rnd.random() * 1.5
            p = ("c", "c2", "e", "e2")[(i * 3 + row) % 4]
            out.append(box((top - 0.35, -9.2, z - 0.42), (top + 0.35, -5.8, z + 0.42), p))
            out.append(box((mid - 0.42, -12.4, z - 0.5), (mid + 0.42, -8.8, z + 0.5), p))
            x = mid + u * 0.5
            out.append(box((x - 0.4, tip, z - 0.45), (x + 0.4, -12.0, z + 0.45), p, ("z", a, (x, -12.0, z)) if a else None))
    for y, w, d in ((-5.4, 1.45, 1.45), (-7.4, 2.0, 1.6), (-9.6, 3.0, 1.65)):
        out.append(box((8 - w, y, 8 - d), (8 + w, y + 0.5, 8 + d), "d"))
        out.append(box((8 - w - 0.05, y + 0.5, 8 - d + 0.1), (8 + w + 0.05, y + 0.85, 8 + d - 0.1), "d2"))
    out.append(box((7.5, -7.6, 9.4), (8.5, -6.4, 9.9), "d", ("z", 45, (8, -7, 9.6))))
    return out


def pillarstone_staff():
    out = []
    y = -14.0
    seg = [("a", 5.0, 1.15), ("b", 2.0, 1.25), ("c", 4.0, 1.05), ("a2", 5.5, 1.2), ("b2", 1.6, 1.3),
           ("f", 4.5, 1.1), ("c", 3.0, 1.2), ("a", 5.0, 1.15), ("b", 2.0, 1.25), ("f2", 4.2, 1.1),
           ("a2", 5.0, 1.2), ("c2", 3.2, 1.25)]
    angles = [0, 22.5, -22.5, 0, 22.5, 0, -22.5, 22.5, 0, -22.5, 0, 22.5]
    for (part, h, w), ang in zip(seg, angles):
        rot = ("y", ang, (8, y + h / 2, 8)) if ang else None
        out.append(box((8 - w, y, 8 - w), (8 + w, y + h, 8 + w), part, rot))
        y += h
    # Vines winding up the stone: thin strands stepping round the shaft in a slow helix.
    w = 1.32
    for i, vy in enumerate(range(-11, 29, 2)):
        side = (i // 2) % 4
        t = 0.6 if i % 2 == 0 else -0.6          # slide along the face as it climbs
        if side == 0:
            frm, to = (8 + w, vy, 8 + t - 0.45), (8 + w + 0.35, vy + 2.2, 8 + t + 0.45)
        elif side == 1:
            frm, to = (8 - t - 0.45, vy, 8 + w), (8 - t + 0.45, vy + 2.2, 8 + w + 0.35)
        elif side == 2:
            frm, to = (8 - w - 0.35, vy, 8 - t - 0.45), (8 - w, vy + 2.2, 8 - t + 0.45)
        else:
            frm, to = (8 + t - 0.45, vy, 8 - w - 0.35), (8 + t + 0.45, vy + 2.2, 8 - w)
        out.append(box(frm, to, "d" if i % 3 else "d2"))
    for vy, x in ((-2, 9.3), (13, 6.2)):            # two leaves
        out.append(box((x, vy, 7.6), (x + 1.4, vy + 0.9, 8.6), "e", ("z", 22.5, (x, vy, 8))))
    out.append(ring(-14.8, 1.0, 1.0, "e2"))         # moss on both ends
    out.append(ring(29.6, 1.0, 1.0, "e"))
    return out


# The game negates y and z for the left hand, so the left entries carry opposite signs: both hands then hold the
# same side of the staff forward.
DISPLAY = {
    "thirdperson_righthand": {"rotation": [0, 90, 0], "translation": [0, 0, 0], "scale": [0.85, 0.85, 0.85]},
    "thirdperson_lefthand": {"rotation": [0, -90, 0], "translation": [0, 0, 0], "scale": [0.85, 0.85, 0.85]},
    "firstperson_righthand": {"rotation": [0, 90, 18], "translation": [1.5, 1.0, 0], "scale": [0.55, 0.55, 0.55]},
    "firstperson_lefthand": {"rotation": [0, -90, -18], "translation": [1.5, 1.0, 0], "scale": [0.55, 0.55, 0.55]},
    "gui": {"rotation": [0, 0, -45], "translation": [0, 0, 0], "scale": [0.36, 0.36, 0.36]},
    "ground": {"rotation": [0, 0, 0], "translation": [0, 2, 0], "scale": [0.35, 0.35, 0.35]},
    "fixed": {"rotation": [0, 0, -45], "translation": [0, 0, 0], "scale": [0.45, 0.45, 0.45]},
}

DESIGNS = {"training_staff": training_staff, "iron_shod_staff": iron_shod_staff,
           "broom": broom, "pillarstone_staff": pillarstone_staff}


def write(path, data):
    with open(path, "w", encoding="utf-8", newline="\n") as f:
        json.dump(data, f, indent=2)
        f.write("\n")


def main():
    for style, fn in DESIGNS.items():
        sheet(style).save(os.path.join(TEX, f"{style}.png"))
        write(os.path.join(MOD, f"{style}.json"), {
            "credit": "Project Zero, our own design", "texture_size": [16, 16],
            "textures": {"parts": f"projectzero:item/monk/{style}", "particle": f"projectzero:item/monk/{style}"},
            "elements": fn(), "display": DISPLAY})
    print("monk staffs written")


if __name__ == "__main__":
    main()
