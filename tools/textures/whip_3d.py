"""The leather whip: its own model and textures (owner 2026-12-23: the whip looked like Minecraft's lead).

A real bullwhip in parts, all our own design: a brass-capped butt with a wrist loop, a plaited grip between two
woven knots, and a brass ring where the thong starts. The parts are eight-sided, so the handle reads as round.

  models/item/leather_whip_handle.json   what the hand holds; the thong is drawn by client/anim/WhipRope.java
  models/item/leather_whip_coiled.json   inventory, ground and item frames: the thong wound in loops
  textures/item/blades/leather_whip.png        32x32 parts sheet (8x8 tiles)
  textures/item/blades/leather_whip_thong.png  32x32, repeats along the thong: plait, fall strap, cracker threads

If the top of the handle moves (TOP below), change WhipRope.TOP and TOP_RADIUS with it.
Run from the repo root: python tools/textures/whip_3d.py [--preview out.png]
"""
from __future__ import annotations

import math
import os
import sys

from PIL import Image

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from blades_3d import SWORD_DISPLAY, TEX, model_path, rgb, shade, write

# Leather runs from cool dark brown to warm tan.
DARK, BROWN, MID, TAN, PALE = 0x2A1812, 0x4A2A1A, 0x6E4226, 0x96602F, 0xBC8444
BRASS = (0x5E3F16, 0x8E6420, 0xC2923A, 0xEBC868)
RED, RED_DARK = 0xB0342C, 0x74201E

TILES = {"grip": (0, 0), "knot": (1, 0), "brass": (2, 0), "brass_dark": (3, 0),
         "thong": (0, 1), "strap": (1, 1), "leather": (2, 1), "cracker": (3, 1), "coil": (0, 2)}
TOP = 11.3
TOP_RADIUS = 0.5


def plait(x, y):
    """Herringbone: strands climb from both edges to a centre ridge, a dark strand after each tan one."""
    k = (y + (x if x < 4 else 7 - x)) % 8
    return (DARK, TAN, PALE, TAN, DARK, MID, MID, BROWN)[k]


def coil(x, y):
    """The wound thong, broader and lighter than the plait so the icon still reads at slot size."""
    return (BROWN, TAN, TAN, PALE, PALE, TAN, MID, MID)[(x + y) % 8]


def diamonds(x, y):
    """The grip's two-colour diamond plait."""
    d = abs(x % 4 - 1.5) + abs(y % 8 - 3.5)          # one tall diamond per facet, four texels wide
    return PALE if d < 1.5 else TAN if d < 2.5 else MID if d < 3.5 else BROWN


def knot(x, y):
    """A woven knot: bands passing over and under each other."""
    over = (x // 4 + y // 4) % 2 == 0
    k = (x if over else y) % 4
    return (DARK, MID, PALE, TAN)[k] if over else (DARK, BROWN, TAN, MID)[k]


def brass(x, y):
    return BRASS[(2, 3, 3, 2, 2, 1, 1, 0)[y]] if x not in (6, 7) else BRASS[(1, 2, 2, 1, 1, 1, 0, 0)[y]]


def brass_dark(x, y):
    return BRASS[(1, 2, 1, 1, 0, 1, 0, 0)[y]]


def strap(x, y):
    if x in (0, 7):
        return DARK
    return PALE if x == 2 and y % 4 < 2 else (TAN if x < 4 else MID)       # a stitched strap


def leather(x, y):
    return MID if (x * 3 + y) % 8 < 3 else BROWN


def cracker(x, y):
    return (RED, RED_DARK, RED, 0xD25A48)[x % 4]


def sheet():
    img = Image.new("RGBA", (32, 32), (0, 0, 0, 0))
    for name, (cx, cy) in TILES.items():
        fn = plait if name == "thong" else globals()["diamonds" if name == "grip" else name]
        for y in range(8):
            for x in range(8):
                img.putpixel((cx * 8 + x, cy * 8 + y), rgb(fn(x, y)) + (255,))
    return img


def thong_sheet():
    """Columns 0-15 plait (two ridges, once round the thong), 16-23 fall strap, 24-31 cracker threads."""
    img = Image.new("RGBA", (32, 32), (0, 0, 0, 0))
    for y in range(32):
        for x in range(16):
            img.putpixel((x, y), rgb(plait(x % 8, y + (4 if x > 7 else 0))) + (255,))
        for x in range(8):
            c = DARK if x == 0 else BROWN if x == 7 else PALE if x in (2, 5) and y % 4 < 2 else TAN if x < 4 else MID
            img.putpixel((16 + x, y), rgb(c) + (255,))
            # Threads of different lengths: the tuft thins out to loose ends.
            loose = y >= 32 - (2, 9, 0, 6, 1, 11, 4, 8)[x]
            img.putpixel((24 + x, y), (0, 0, 0, 0) if loose else rgb(cracker(x, y)) + (255,))
    return img


# ---------------------------------------------------------------- shapes

def uv(tile, u=4.0, v=4.0):
    cx, cy = TILES[tile]
    return [cx * 4, cy * 4, round(cx * 4 + u, 3), round(cy * 4 + v, 3)]


def ring(y0, y1, r, tile, cap=None, at=(8.0, 8.0)):
    """An eight-sided drum round the y axis: four flat bars turned 45 degrees apart, only the ends drawn."""
    cx, cz = at
    n = r * math.tan(math.pi / 8)
    wide = 2.0 if tile in ("grip", "thong") else 4.0       # a facet is narrow: half a tile keeps the pattern readable
    side = uv(tile, wide, min(4.0, max(1.0, (y1 - y0) * 2.4)))
    out = []
    for i in range(4):
        lift = i * 0.004                                   # the bars' tops overlap: keep them from flickering
        along_x = i < 3
        hx, hz = (r, n) if along_x else (n, r)
        faces = {f: {"uv": side, "texture": "#parts"} for f in (("east", "west") if along_x else ("north", "south"))}
        for f in ("up", "down"):
            faces[f] = {"uv": uv(cap or tile), "texture": "#parts"}
        e = {"from": [cx - hx, y0 - lift, cz - hz], "to": [cx + hx, y1 + lift, cz + hz], "faces": faces}
        if i in (1, 2):
            e["rotation"] = {"angle": 45 if i == 1 else -45, "axis": "y", "origin": [cx, 8, cz]}
        e["from"], e["to"] = [round(v, 3) for v in e["from"]], [round(v, 3) for v in e["to"]]
        out.append(e)
    return out


def bar(centre, half, tile, angle=0.0, turn=False):
    """A plain box, turned about z. {@code turn}: its length runs along x, so the pattern is turned too."""
    f = {n: {"uv": uv(tile), "texture": "#parts"} for n in ("north", "south", "east", "west", "up", "down")}
    if turn:
        for n in ("north", "south", "up", "down"):
            f[n]["rotation"] = 90
    e = {"from": [round(c - h, 3) for c, h in zip(centre, half)],
         "to": [round(c + h, 3) for c, h in zip(centre, half)], "faces": f}
    if angle:
        e["rotation"] = {"angle": angle, "axis": "z", "origin": [round(c, 3) for c in centre]}
    return e


def handle(at=(8.0, 8.0)):
    out = []
    for y0, y1, r, tile in (
            (0.3, 0.7, 0.6, "brass_dark"), (0.7, 1.5, 0.98, "brass"), (1.5, 1.9, 0.74, "brass_dark"),   # butt cap
            (1.9, 2.25, 0.86, "knot"), (2.25, 2.95, 1.02, "knot"), (2.95, 3.3, 0.86, "knot"),           # lower knot
            (3.3, 5.1, 0.74, "grip"), (5.1, 6.9, 0.7, "grip"), (6.9, 8.7, 0.66, "grip"),                # grip
            (8.7, 9.0, 0.78, "knot"), (9.0, 9.55, 0.92, "knot"), (9.55, 9.85, 0.78, "knot"),            # upper knot
            (9.85, 10.2, 0.68, "brass"), (10.2, TOP, TOP_RADIUS, "thong")):
        out += ring(y0, y1, r, tile, at=at)
    return out


def wrist_loop(at=(8.0, 8.0)):
    x, z = at
    return [bar((x - 0.62, -0.75, z), (0.14, 1.15, 0.32), "strap", -22.5), bar((x + 0.62, -0.75, z), (0.14, 1.15, 0.32), "strap", 22.5),
            bar((x, -1.86, z), (0.98, 0.14, 0.32), "strap", turn=True)]


def loop(cx, cy, rx, z, half, start=0, count=16):
    """Pieces of thong round a circle, 22.5 degrees each (the only turns a block model allows)."""
    out = []
    length = rx * math.tan(math.pi / 16) + half * 0.2
    for k in range(start, start + count):
        a = k * 22.5
        x, y = cx + rx * math.cos(math.radians(a)), cy + rx * math.sin(math.radians(a))
        quarter = round(a / 90.0 - 1e-6)
        rest = a - quarter * 90.0
        flat = quarter % 2 == 1
        out.append(bar((x, y, z + 0.012 * (k % 2)), (length, half, half) if flat else (half, length, half), "coil", rest, flat))
    return out


def coiled():
    at = (12.7, 8.0)
    out = handle(at)                                       # no wrist loop: it is too fine for an icon
    # Out of the handle's top, over and round: three loops, each thinner and lying on the one before.
    out += loop(8.0, 11.2, 4.7, 8.0, 0.8, 0, 16)
    out += loop(7.7, 10.7, 4.3, 9.0, 0.68, 0, 16)
    out += loop(8.1, 10.9, 4.9, 7.0, 0.6, 0, 16)
    # The fall is wound twice round the loops to hold them, and the cracker hangs from it.
    out += [bar((3.35, 10.3, 8.05), (1.35, 0.4, 1.9), "strap", 0, True), bar((3.4, 11.2, 8.05), (1.35, 0.4, 1.9), "strap", 0, True)]
    out += [bar((2.4, 8.3, 9.8), (0.28, 2.0, 0.2), "strap"), bar((2.2, 5.4, 9.8), (0.45, 1.3, 0.15), "cracker", -22.5),
            bar((2.6, 5.4, 9.8), (0.45, 1.3, 0.15), "cracker", 22.5)]
    return out


# In first person the handle leans forward and inward, so the thong falls across the view instead of behind the hand.
_FIRST = {"rotation": [0, -40, 32], "translation": [1.0, 2.0, 0], "scale": [0.68, 0.68, 0.68]}
HANDLE_DISPLAY = dict(SWORD_DISPLAY, firstperson_righthand=_FIRST, firstperson_lefthand=_FIRST)
COILED_DISPLAY = dict(SWORD_DISPLAY, **{
    "gui": {"rotation": [12, -22, -18], "translation": [0.2, -0.4, 0], "scale": [0.98, 0.98, 0.98]},
    "ground": {"rotation": [0, 0, 0], "translation": [0, 1.5, 0], "scale": [0.5, 0.5, 0.5]},
    "fixed": {"rotation": [0, 180, 0], "translation": [0, -0.3, 0], "scale": [0.9, 0.9, 0.9]},
})


def main():
    os.makedirs(TEX, exist_ok=True)
    sheet().save(os.path.join(TEX, "leather_whip.png"))
    thong_sheet().save(os.path.join(TEX, "leather_whip_thong.png"))
    tex = "projectzero:item/blades/leather_whip"
    for name, els, display in (("leather_whip_handle", handle() + wrist_loop(), HANDLE_DISPLAY),
                               ("leather_whip_coiled", coiled(), COILED_DISPLAY)):
        for e in els:
            assert all(-16 <= v <= 32 for v in e["from"] + e["to"]), (name, e)
        write(model_path(name, "projectzero"), {
            "credit": "Project Zero, our own design (tools/textures/whip_3d.py)",
            "texture_size": [32, 32], "gui_light": "front", "textures": {"parts": tex, "particle": tex},
            "elements": els, "display": display})
        print(f"{name}: {len(els)} cubes")
    write(model_path("leather_whip", "projectzero"), {
        "loader": "forge:separate_transforms",
        "base": {"parent": "projectzero:item/leather_whip_handle"},
        "perspectives": {k: {"parent": "projectzero:item/leather_whip_coiled"} for k in ("gui", "fixed", "ground")}})
    if "--preview" in sys.argv:
        preview(sys.argv[sys.argv.index("--preview") + 1])


def preview(out):
    import numpy as np
    import render_model as rm

    tex = np.array(sheet())
    board = Image.new("RGB", (1500, 520), (40, 46, 58))
    for i, (els, yaw, pitch, scale, mid) in enumerate((
            (handle() + wrist_loop(), 25, 15, 34, 0.3), (coiled(), 0, 0, 26, 0.5), (coiled(), 35, 18, 26, 0.5))):
        quads = []
        for el in els:
            for face, fd in el["faces"].items():
                corners = [rm.rotate(c, el.get("rotation")) for c in rm.face_quad(face, el["from"], el["to"])]
                quads.append((corners, tex, fd["uv"], fd.get("rotation", 0), face, True))
        p = f"/tmp/_whip_{i}.png"
        rm.render_quads(quads, p, rm.Camera(yaw=yaw, pitch=pitch, scale=scale, size=(500, 520), center=(0.5, mid, 0.5)), bg=(40, 46, 58))
        board.paste(Image.open(p), (i * 500, 0))
    board.save(out)


if __name__ == "__main__":
    main()
