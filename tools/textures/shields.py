"""Draw the four Hunter shields and build their 3D item models.

Each shield gets a front texture (`item/<name>.png`, as seen from the front) and a back texture
(`item/<name>_back.png`, as seen from behind, so its silhouette is the front's mirror). The model
is extruded from the front's alpha mask like vanilla's flat items, but 1.5px thick, with raised
front parts (boss, rib, spine) and a grip on the back. It never fills the whole block.

Display transforms reuse vanilla's shield placement (`minecraft:item/shield`), recomputed for our
geometry, so the shield sits on the forearm in third person and on the left of the screen in
first person the way players expect.

Run from the repo root:  python tools/textures/shields.py
"""
from __future__ import annotations

import json
import math
from pathlib import Path

from PIL import Image

from pz_art import ramp, save, shade

ASSETS = Path("src/main/resources/assets/projectzero")
TEX = ASSETS / "textures" / "item"
MODELS = ASSETS / "models" / "item"

FRONT_Z, BACK_Z, RAISED_Z = 8.5, 7.0, 9.5


def blank():
    return Image.new("RGBA", (16, 16), (0, 0, 0, 0))


def light(x, y, cx=7.5, cy=7.5):
    """-1 (lit, top-left) .. 1 (shadow, bottom-right) for a pixel's offset from the center."""
    dx, dy = x - cx, y - cy
    d = math.hypot(dx, dy) or 1.0
    return (dx + dy) / (d * math.sqrt(2))


# --------------------------------------------------------------------------- textures

def buckler():
    """Small hardened-leather buckler: bronze rim, tooled ring, big steel boss."""
    leather = ramp((122, 70, 40), 6, 14)
    bronze = ramp((176, 122, 52), 6, 16)
    steel = ramp((140, 150, 164), 6, 10)
    im = blank()
    for y in range(16):
        for x in range(16):
            r = math.hypot(x - 7.5, y - 7.5)
            if r > 5.3:
                continue
            l = light(x, y)
            if r > 4.3:  # bronze rim, lit on the top-left
                im.putpixel((x, y), bronze[4 if l < -0.3 else 3 if l < 0.3 else 1])
            elif 2.9 < r <= 3.6:  # tooled groove in the leather
                im.putpixel((x, y), leather[1 if l > -0.2 else 2])
            else:
                im.putpixel((x, y), leather[3 if l < -0.2 else 2 if l < 0.5 else 1])
    for x, y in ((4, 4), (11, 4), (4, 11), (11, 11)):  # rivets on the diagonals, inside the rim
        im.putpixel((x, y), bronze[5] if x + y < 15 else bronze[2])
    for y in range(6, 10):  # boss face; the raised element reuses these pixels
        for x in range(6, 10):
            im.putpixel((x, y), steel[4] if (x, y) in ((6, 6), (7, 6), (6, 7)) else
                        steel[1] if x == 9 or y == 9 else steel[3])
    im.putpixel((6, 6), steel[5])
    return im


def buckler_back():
    leather = ramp((96, 58, 36), 6, 12)
    bronze = ramp((150, 100, 44), 5, 14)
    strap = ramp((70, 46, 30), 5, 10)
    im = blank()
    for y in range(16):
        for x in range(16):
            r = math.hypot(x - 7.5, y - 7.5)
            if r > 5.3:
                continue
            if r > 4.3:
                im.putpixel((x, y), bronze[1 if (x + y) % 5 else 2])
            else:
                # stitched leather backing, darker toward the rim
                im.putpixel((x, y), leather[2 if r > 2.6 else 3])
    for x in range(4, 12):  # stitching on the back ring
        if x % 2 == 0:
            im.putpixel((x, 5), leather[4])
    for y in range(6, 10):  # strap behind the boss, where the grip sits
        for x in range(5, 11):
            im.putpixel((x, y), strap[3] if y == 6 else strap[2] if y < 9 else strap[1])
    return im


def round_shield():
    """Wooden round shield: uneven planks, iron rim, iron boss."""
    wood = ramp((156, 104, 58), 7, 18)
    iron = ramp((120, 126, 138), 6, 10)
    im = blank()
    seams = {4, 8, 11}  # uneven plank widths: 3, 4, 3, 4
    knots = {(6, 3), (13, 10)}
    for y in range(16):
        for x in range(16):
            r = math.hypot(x - 7.5, y - 7.5)
            if r > 7.4:
                continue
            l = light(x, y)
            if r > 6.3:
                im.putpixel((x, y), iron[4 if l < -0.3 else 3 if l < 0.4 else 1])
                continue
            if x in seams:
                c = wood[1]
            else:
                plank = sum(1 for s in seams if x > s)
                base = (3, 4, 3, 4)[plank]
                c = wood[base + (1 if l < -0.4 else 0) - (1 if l > 0.5 else 0)]
                if (x * 7 + y * 3 + plank) % 11 == 0:  # a few grain flecks per plank
                    c = wood[base - 1]
            im.putpixel((x, y), c)
    for kx, ky in knots:
        im.putpixel((kx, ky), wood[1])
        im.putpixel((kx, ky + 1), wood[2])
    for y in range(6, 10):
        for x in range(6, 10):
            if (x, y) in ((6, 6), (9, 6), (6, 9), (9, 9)):
                im.putpixel((x, y), wood[2])  # boss is round: corners show wood shadow
            else:
                im.putpixel((x, y), iron[5] if (x, y) in ((7, 6), (6, 7)) else
                            iron[1] if x == 9 or y == 9 else iron[3])
    for x, y in ((7, 2), (2, 8), (13, 7), (8, 13)):  # rim nails
        im.putpixel((x, y), iron[5] if x + y < 15 else iron[2])
    return im


def round_shield_back():
    wood = ramp((128, 84, 48), 6, 16)
    iron = ramp((100, 106, 118), 5, 10)
    leather = ramp((84, 52, 32), 5, 10)
    im = blank()
    for y in range(16):
        for x in range(16):
            r = math.hypot(x - 7.5, y - 7.5)
            if r > 7.4:
                continue
            if r > 6.3:
                im.putpixel((x, y), iron[1])
            else:
                mx = 15 - x  # planks run the same way as the front, mirrored
                im.putpixel((x, y), wood[1] if mx in (4, 8, 11) else wood[2 + (mx // 4) % 2])
    for x in range(2, 14):  # horizontal crossbar that holds the planks
        for y in (7, 8):
            if math.hypot(x - 7.5, y - 7.5) <= 6.3:
                im.putpixel((x, y), wood[4] if y == 7 else wood[3])
    for y in range(6, 10):
        for x in range(6, 10):
            im.putpixel((x, y), leather[3] if y < 8 else leather[2])
    return im


KITE_ROWS = {0: (4, 11), 1: (3, 12), 2: (2, 13), 3: (2, 13), 4: (2, 13), 5: (2, 13), 6: (2, 13),
             7: (3, 12), 8: (3, 12), 9: (4, 11), 10: (4, 11), 11: (5, 10), 12: (5, 10),
             13: (6, 9), 14: (6, 9), 15: (7, 8)}


def kite_shield():
    """Kite shield in deep navy enamel with a steel edge and a cyan System chevron."""
    enamel = ramp((44, 64, 104), 6, 14)
    steel = ramp((150, 160, 176), 6, 8)
    cyan = [(26, 110, 150, 255), (40, 170, 220, 255), (63, 208, 255, 255), (170, 240, 255, 255)]
    im = blank()
    for y, (a, b) in KITE_ROWS.items():
        for x in range(a, b + 1):
            edge = x in (a, b) or y == 0 or y == 15 or y not in KITE_ROWS \
                or not (KITE_ROWS.get(y - 1, (99, -1))[0] <= x <= KITE_ROWS.get(y - 1, (99, -1))[1]) \
                or not (KITE_ROWS.get(y + 1, (99, -1))[0] <= x <= KITE_ROWS.get(y + 1, (99, -1))[1])
            if edge:
                im.putpixel((x, y), steel[4] if x < 8 and y < 10 else steel[2] if x < 8 else steel[1])
            else:
                # two-tone field: lit left half, shaded right half
                im.putpixel((x, y), enamel[3] if x < 8 else enamel[2])
    # chevron pointing down, with a bright core
    for x, y in ((3, 3), (4, 4), (5, 5), (6, 6), (12, 3), (11, 4), (10, 5), (9, 6)):
        im.putpixel((x, y), cyan[2])
    for x, y in ((3, 4), (4, 5), (5, 6), (6, 7), (12, 4), (11, 5), (10, 6), (9, 7)):
        im.putpixel((x, y), cyan[1] if x < 8 else cyan[0])
    # central rib (raised element reuses these pixels)
    for y in range(1, 15):
        im.putpixel((7, y), steel[4])
        im.putpixel((8, y), steel[2])
    im.putpixel((7, 7), cyan[3])
    im.putpixel((8, 7), cyan[2])
    im.putpixel((7, 8), cyan[2])
    im.putpixel((8, 8), cyan[1])
    return im


def kite_shield_back():
    wood = ramp((96, 70, 52), 6, 12)
    steel = ramp((120, 128, 142), 5, 8)
    strap = ramp((74, 48, 32), 5, 10)
    im = blank()
    for y, (a, b) in KITE_ROWS.items():
        for x in range(15 - b, 15 - a + 1):
            edge = x in (15 - b, 15 - a) or y in (0, 15)
            im.putpixel((x, y), steel[1] if edge else wood[2 if (x + y // 3) % 3 else 1])
    for y in (4, 9):  # two arm straps
        for x in range(4, 12):
            if KITE_ROWS[y][0] < 15 - x < KITE_ROWS[y][1]:
                im.putpixel((x, y), strap[3])
                im.putpixel((x, y + 1), strap[1])
    return im


def mirrorwall():
    """Mirrorwall (legendary): a kite of polished silver glass in a gold frame, with a bright sheen
    running corner to corner and a small sun-gold boss."""
    glass = ramp((172, 196, 214), 6, 16)
    gold = ramp((214, 168, 72), 6, 14)
    im = blank()
    for y, (a, b) in KITE_ROWS.items():
        for x in range(a, b + 1):
            edge = x in (a, b) or y in (0, 15)                 or not (KITE_ROWS.get(y - 1, (99, -1))[0] <= x <= KITE_ROWS.get(y - 1, (99, -1))[1])                 or not (KITE_ROWS.get(y + 1, (99, -1))[0] <= x <= KITE_ROWS.get(y + 1, (99, -1))[1])
            if edge:
                im.putpixel((x, y), gold[4] if x + y < 14 else gold[2] if x + y < 20 else gold[1])
                continue
            band = (x + y) - 9  # diagonal sheen bands
            if band in (0, 1):
                c = (236, 248, 255, 255)
            elif band in (-1, 2, 6):
                c = glass[5]
            elif x + y < 9:
                c = glass[4]
            elif x + y < 16:
                c = glass[3]
            else:
                c = glass[2]
            im.putpixel((x, y), c)
    for x, y, c in ((7, 6, gold[5]), (8, 6, gold[4]), (7, 7, gold[4]), (8, 7, gold[2])):
        im.putpixel((x, y), c)
    return im


def mirrorwall_back():
    steel = ramp((132, 140, 156), 6, 8)
    gold = ramp((180, 136, 60), 5, 12)
    strap = ramp((70, 42, 60), 5, 10)
    im = blank()
    for y, (a, b) in KITE_ROWS.items():
        for x in range(15 - b, 15 - a + 1):
            edge = x in (15 - b, 15 - a) or y in (0, 15)
            im.putpixel((x, y), gold[1] if edge else steel[2 if (x + y) % 4 else 1])
    for y in (4, 9):
        for x in range(4, 12):
            if KITE_ROWS[y][0] < 15 - x < KITE_ROWS[y][1]:
                im.putpixel((x, y), strap[3])
                im.putpixel((x, y + 1), strap[1])
    return im


TOWER_ROWS = {0: (4, 11), 1: (2, 13)}
for _y in range(2, 16):
    TOWER_ROWS[_y] = (2, 13)


def tower_shield():
    """Riveted steel tower shield: two plates, a central spine, bands and a viewing slit."""
    steel = ramp((118, 126, 140), 7, 10)
    im = blank()
    for y, (a, b) in TOWER_ROWS.items():
        for x in range(a, b + 1):
            if x in (a, b) or y == 0 or (y == 1 and not 4 <= x <= 11):
                c = steel[5] if x < 8 else steel[3]  # rolled edge
            elif y in (6, 12):
                c = steel[4] if x < 8 else steel[3]  # cross bands
            else:
                c = steel[3] if x < 8 else steel[2]
                if x in (3, 12) and y not in (6, 12):
                    c = steel[4] if x == 3 else steel[1]
            im.putpixel((x, y), c)
    for x in range(4, 12):  # viewing slit
        if x not in (7, 8):
            im.putpixel((x, 3), steel[0])
            im.putpixel((x, 4), steel[2] if x < 8 else steel[1])
    for x, y in ((4, 6), (11, 6), (4, 12), (11, 12), (4, 14), (11, 14)):
        im.putpixel((x, y), steel[6] if x < 8 else steel[4])
    for y in range(0, 16):  # spine (raised element reuses these pixels)
        if y in TOWER_ROWS:
            im.putpixel((7, y), steel[6])
            im.putpixel((8, y), steel[3])
    return im


def tower_shield_back():
    steel = ramp((96, 102, 116), 6, 8)
    wood = ramp((110, 78, 50), 5, 14)
    strap = ramp((70, 46, 30), 5, 10)
    im = blank()
    for y, (a, b) in TOWER_ROWS.items():
        for x in range(15 - b, 15 - a + 1):
            im.putpixel((x, y), steel[1] if x in (15 - b, 15 - a) or y == 0 else steel[2])
    for y in range(2, 16):  # wooden bracing frame behind the plates
        for x in (4, 11):
            im.putpixel((x, y), wood[2])
    for x in range(4, 12):
        for y in (2, 14):
            im.putpixel((x, y), wood[3])
    for y in (6, 10):
        for x in range(5, 11):
            im.putpixel((x, y), strap[3])
            im.putpixel((x, y + 1), strap[1])
    return im


# --------------------------------------------------------------------------- model

def runs(mask_row):
    out, start = [], None
    for x, on in enumerate(list(mask_row) + [False]):
        if on and start is None:
            start = x
        elif not on and start is not None:
            out.append((start, x))
            start = None
    return out


def slab_elements(front, z0, z1, region=None, back=True):
    """Extrude opaque pixels of `front` (optionally inside region x0,y0,x1,y1) into row elements."""
    alpha = front.getchannel("A")
    rx0, ry0, rx1, ry1 = region or (0, 0, 16, 16)
    rows = {}
    for y in range(ry0, ry1):
        rows[y] = runs([alpha.getpixel((x, y)) > 0 and rx0 <= x < rx1 for x in range(16)])
    els = []
    for y, rs in rows.items():
        for a, b in rs:
            faces = {
                "south": {"uv": [a, y, b, y + 1], "texture": "#front"},
                "west": {"uv": [a, y, a + 1, y + 1], "texture": "#front"},
                "east": {"uv": [b - 1, y, b, y + 1], "texture": "#front"},
            }
            if back:
                faces["north"] = {"uv": [16 - b, y, 16 - a, y + 1], "texture": "#back"}
            if not any(c <= a and b <= d for c, d in rows.get(y - 1, [])):
                faces["up"] = {"uv": [a, y, b, y + 1], "texture": "#front"}
            if not any(c <= a and b <= d for c, d in rows.get(y + 1, [])):
                faces["down"] = {"uv": [a, y, b, y + 1], "texture": "#front"}
            els.append({"from": [a, 15 - y, z0], "to": [b, 16 - y, z1], "faces": faces})
    return els


def box(x0, y0, x1, y1, z0, z1, tex, uv_front, uv_side=None):
    """A plain box in texture coordinates (y down), all faces sampling one texture region."""
    side = uv_side or uv_front
    return {"from": [x0, 16 - y1, z0], "to": [x1, 16 - y0, z1], "faces": {
        "north": {"uv": uv_front, "texture": tex}, "south": {"uv": uv_front, "texture": tex},
        "east": {"uv": side, "texture": tex}, "west": {"uv": side, "texture": tex},
        "up": {"uv": side, "texture": tex}, "down": {"uv": side, "texture": tex}}}


# Vanilla `minecraft:item/shield` transforms (rotation, translation px, scale).
VANILLA = {
    "thirdperson_righthand": ([0, 90, 0], [10, 6, -4], 1.0),
    "thirdperson_lefthand": ([0, 90, 0], [10, 6, 12], 1.0),
    "firstperson_righthand": ([0, 180, 5], [-10, 2, -10], 1.25),
    "firstperson_lefthand": ([0, 180, 5], [10, 0, -10], 1.25),
    "gui": ([15, -25, -5], [2, 3, 0], 0.65),
    "fixed": ([0, 180, 0], [-4.5, 4.5, -5], 0.55),
    "ground": ([0, 0, 0], [2, 4, 2], 0.25),
}
VANILLA_BLOCKING = {
    "thirdperson_righthand": ([45, 135, 0], [3.51, 11, -2], 1.0),
    "thirdperson_lefthand": ([45, 135, 0], [13.51, 3, 5], 1.0),
    "firstperson_righthand": ([0, 180, -5], [-15, 5, -11], 1.25),
    "firstperson_lefthand": ([0, 180, -5], [5, 5, -11], 1.25),
}


def rot_xyz(rx, ry, rz):
    """JOML rotationXYZ: v' = Rx * Ry * Rz * v."""
    def rx_m(a):
        c, s = math.cos(a), math.sin(a)
        return [[1, 0, 0], [0, c, -s], [0, s, c]]

    def ry_m(a):
        c, s = math.cos(a), math.sin(a)
        return [[c, 0, s], [0, 1, 0], [-s, 0, c]]

    def rz_m(a):
        c, s = math.cos(a), math.sin(a)
        return [[c, -s, 0], [s, c, 0], [0, 0, 1]]

    def mul(a, b):
        return [[sum(a[i][k] * b[k][j] for k in range(3)) for j in range(3)] for i in range(3)]
    r = [math.radians(v) for v in (rx, ry, rz)]
    return mul(mul(rx_m(r[0]), ry_m(r[1])), rz_m(r[2]))


def apply(m, v):
    return [sum(m[i][k] * v[k] for k in range(3)) for i in range(3)]


def display_for(table, size):
    """Re-anchor vanilla's shield transforms onto our model.

    Vanilla's shield plate is centered on the model's corner with its front at z=2 and its grip
    behind it. Ours is centered at (8, 8) with the front at z=8.5. For each context we keep
    vanilla's rotation, scale ours by `size`, and solve the translation so the back center of our
    plate lands where vanilla's does. Left-hand contexts are mirrored by the game (x translation,
    y/z rotation), so the solve runs in that mirrored space and is mirrored back.
    """
    center = [8, 8, 8]
    ours = [8, 8, BACK_Z]
    theirs = [0, 0, 1]
    out = {}
    for ctx, (rot, tr, s) in table.items():
        left = ctx.endswith("lefthand")
        eff_rot = [rot[0], -rot[1], -rot[2]] if left else rot
        eff_tr = [-tr[0], tr[1], tr[2]] if left else tr
        m = rot_xyz(*eff_rot)
        k = s * size
        a = apply(m, [(theirs[i] - center[i]) * s for i in range(3)])
        b = apply(m, [(ours[i] - center[i]) * k for i in range(3)])
        t = [eff_tr[i] + a[i] - b[i] for i in range(3)]
        if left:
            t[0] = -t[0]
        out[ctx] = {"rotation": rot, "translation": [round(v, 2) for v in t], "scale": [round(k, 3)] * 3}
    return out


SHIELDS = {
    # name: (front, back, size, raised parts, grip)
    "buckler": (buckler, buckler_back, 1.0, [(6, 6, 10, 10)], (6, 7, 10, 9)),
    "round_shield": (round_shield, round_shield_back, 1.15, [(6, 6, 10, 10)], (6, 7, 10, 9)),
    "kite_shield": (kite_shield, kite_shield_back, 1.2, [(7, 1, 9, 15)], (5, 4, 11, 6)),
    "tower_shield": (tower_shield, tower_shield_back, 1.3, [(7, 0, 9, 16)], (5, 6, 11, 8)),
    "mirrorwall": (mirrorwall, mirrorwall_back, 1.2, [(7, 6, 9, 8)], (5, 4, 11, 6)),
}


def build(name):
    draw_front, draw_back, size, raised, grip = SHIELDS[name]
    front, back = draw_front(), draw_back()
    save(front, TEX / f"{name}.png")
    save(back, TEX / f"{name}_back.png")
    elements = slab_elements(front, BACK_Z, FRONT_Z)
    for region in raised:  # boss / rib / spine stand out from the face
        for el in slab_elements(front, FRONT_Z, RAISED_Z, region, back=False):
            el["faces"].pop("north", None)
            elements.append(el)
    gx0, gy0, gx1, gy1 = grip
    mx0, mx1 = 16 - gx1, 16 - gx0  # back texture is mirrored
    elements.append(box(gx0, gy0, gx1, gy1, 5.5, BACK_Z, "#back", [mx0, gy0, mx1, gy1],
                        [mx0, gy0, mx1, gy0 + 1]))
    base = {
        "credit": "Project Zero, generated by tools/textures/shields.py",
        "gui_light": "side",
        "textures": {"front": f"projectzero:item/{name}", "back": f"projectzero:item/{name}_back",
                     "particle": f"projectzero:item/{name}"},
        "elements": elements,
    }
    # In the inventory, center the shield in its slot instead of copying vanilla's corner offset.
    gui = {"rotation": [15, -25, -5], "translation": [0, 0, 0], "scale": [0.8] * 3}
    idle = dict(base, display={**display_for(VANILLA, size), "gui": gui},
                overrides=[{"predicate": {"blocking": 1}, "model": f"projectzero:item/{name}_blocking"}])
    blocking = dict(base, display={**display_for({**VANILLA, **VANILLA_BLOCKING}, size), "gui": gui})
    (MODELS / f"{name}.json").write_text(json.dumps(idle, indent=1) + "\n")
    (MODELS / f"{name}_blocking.json").write_text(json.dumps(blocking, indent=1) + "\n")
    return len(elements)


if __name__ == "__main__":
    for n in SHIELDS:
        print(n, build(n), "elements")
