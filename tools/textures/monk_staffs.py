"""Blocky 3D staffs and the broom for the Hanging Mist Sect (DESIGN-DOCUMENT §22i: monks carry
staffs and brooms, not tridents). Our own designs, built from cubes like the catalyst staffs.

Writes, under assets/projectzero:
  textures/item/monk/<style>.png   a 16x16 parts sheet (4x4 swatches)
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

from PIL import Image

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

GRAIN = {"a", "a2", "b2", "c"}  # swatches that get a vertical wood/stone grain


def rgb(v):
    return ((v >> 16) & 255, (v >> 8) & 255, v & 255)


def shade(c, k):
    return tuple(max(0, min(255, int(x * k))) for x in c)


def sheet(style):
    pal = PALETTES[style]
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    px = img.load()
    rnd = random.Random(sum(map(ord, style)))
    for name, (cx, cy) in SLOTS.items():
        if not pal[name]:
            continue
        base = rgb(pal[name])
        streak = [rnd.uniform(-0.08, 0.08) for _ in range(4)]
        for y in range(4):
            for x in range(4):
                k = 1.0 + rnd.uniform(-0.05, 0.05)
                if name in GRAIN:
                    k += streak[x]
                if x == 0 or y == 0:
                    k += 0.10
                if x == 3 or y == 3:
                    k -= 0.14
                px[cx * 4 + x, cy * 4 + y] = shade(base, k) + (255,)
    return img


def box(frm, to, part, rot=None):
    cx, cy = SLOTS[part]
    uv = [cx * 4, cy * 4, cx * 4 + 4, cy * 4 + 4]
    e = {"from": [round(v, 3) for v in frm], "to": [round(v, 3) for v in to],
         "faces": {f: {"uv": uv, "texture": "#parts"} for f in ("north", "south", "east", "west", "up", "down")}}
    if rot:
        axis, angle, origin = rot
        e["rotation"] = {"angle": angle, "axis": axis, "origin": [round(v, 3) for v in origin]}
    return e


def ring(y, h, w, part):
    return box((8 - w, y, 8 - w), (8 + w, y + h, 8 + w), part)


def training_staff():
    out = [ring(-14, 44, 0.75, "a")]
    out += [ring(-14.4, 2.5, 0.95, "c"), ring(27.9, 2.5, 0.95, "c")]
    for y0 in (2.0, 10.5):                       # two cloth wraps either side of the centre
        for i in range(3):
            out.append(ring(y0 + i * 1.2, 0.9, 1.0, "b" if i % 2 == 0 else "b2"))
    out.append(ring(6.5, 3.0, 0.85, "d"))        # a faded green sash knot at the very middle
    out.append(box((8.85, 7.0, 7.6), (9.9, 9.0, 8.4), "d2"))
    return out


def iron_shod_staff():
    out = [ring(-14, 44, 0.8, "a")]
    for y, top in ((-14.6, False), (27.6, True)):  # ferrules: a cap and a narrower collar
        out.append(ring(y, 3.0, 1.1, "c"))
        out.append(ring(y + (-0.6 if top else 3.0), 0.6, 0.9, "d"))
        cy = y + (-2.6 if top else 4.6)
        out.append(ring(cy, 0.8, 1.05, "c2"))
    for y in (-6.0, 21.2):
        out.append(ring(y, 0.8, 1.0, "d2"))
    for i in range(6):                              # leather grip, spiral feel from alternating swatches
        out.append(ring(3.0 + i * 1.6, 1.3, 0.95, "b" if i % 2 == 0 else "b2"))
    return out


def broom():
    out = [ring(-4, 34, 0.7, "a")]
    for y in (2, 8, 14, 20, 26):                    # bamboo nodes
        out.append(ring(y, 0.7, 0.85, "b"))
    out.append(ring(29.6, 0.8, 0.8, "b2"))
    # Straw head below the handle: a flared bundle, a red cord binding and a ragged fringe.
    out.append(ring(-7, 3.2, 1.3, "c"))
    out.append(box((5.4, -12, 6.6), (10.6, -7, 9.4), "c"))
    out.append(box((4.6, -15.5, 6.4), (11.4, -11.5, 9.6), "e"))
    out.append(box((6.0, -16, 7.0), (7.4, -15.0, 9.0), "e2"))
    out.append(box((8.8, -16, 6.9), (10.4, -15.2, 9.1), "c2"))
    out.append(box((5.2, -9.0, 6.4), (10.8, -8.0, 9.6), "d"))
    out.append(ring(-4.6, 0.8, 1.45, "d2"))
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
