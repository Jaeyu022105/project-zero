"""The leather whip: its own model and textures, built from plain square blocks.

Owner 2026-12-23: the whip looked like Minecraft's lead, so it got its own model; the first one was round and finely
plaited and looked "too 3d for minecraft". So: square bars only, few parts, and pixels as big as the other items'.

  models/item/leather_whip_handle.json   what the hand holds; the thong is drawn by client/anim/WhipRope.java
  models/item/leather_whip_coiled.json   inventory, ground and item frames: the thong wound up
  textures/item/blades/leather_whip.png        16x16 parts sheet (4x4 tiles)
  textures/item/blades/leather_whip_thong.png  16x16: columns 0-1 leather, 2 fall, 3 cracker; repeats along the thong

If the top of the handle moves (TOP below), change WhipRope.TOP and TOP_RADIUS with it.
Run from the repo root: python tools/textures/whip_3d.py [--preview out.png]
"""
from __future__ import annotations

import math
import os
import sys

from PIL import Image

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from blades_3d import SWORD_DISPLAY, TEX, model_path, rgb, write

# Leather runs from cool dark brown to warm tan.
DARK, BROWN, MID, TAN = 0x3A2216, 0x553019, 0x7A4A28, 0x9C6634
BRASS, BRASS_LIGHT, BRASS_DARK = 0xC2923A, 0xE6C060, 0x8E6420
RED, RED_DARK = 0xB0342C, 0x7E241E

TILES = {"grip": (0, 0), "wrap": (1, 0), "brass": (2, 0), "thong": (0, 1), "tie": (1, 1), "cracker": (2, 1)}
TOP = 11.0
TOP_RADIUS = 0.5

# Each row is one row of pixels, top first.
PIXELS = {
    "grip": ((BROWN, DARK, BROWN, DARK), (BROWN, BROWN, BROWN, BROWN), (DARK, BROWN, DARK, BROWN), (BROWN, BROWN, BROWN, BROWN)),
    "wrap": ((TAN, TAN, TAN, MID), (MID, MID, MID, MID), (TAN, TAN, TAN, MID), (MID, MID, MID, MID)),
    "brass": ((BRASS_LIGHT, BRASS, BRASS_LIGHT, BRASS), (BRASS, BRASS_DARK, BRASS, BRASS_DARK)) * 2,
    "thong": ((TAN, MID, TAN, MID), (MID, TAN, MID, TAN), (MID, BROWN, MID, BROWN), (BROWN, MID, BROWN, MID)),
    "tie": ((DARK, DARK, DARK, DARK), (BROWN, BROWN, BROWN, BROWN)) * 2,
    "cracker": ((RED, RED_DARK, RED, RED_DARK), (RED, RED, RED, RED)) * 2,
}


def sheet():
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    for name, (cx, cy) in TILES.items():
        for y in range(4):
            for x in range(4):
                img.putpixel((cx * 4 + x, cy * 4 + y), rgb(PIXELS[name][y][x]) + (255,))
    return img


def thong_sheet():
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    for y in range(16):
        row = PIXELS["thong"][y % 4]
        for x, c in enumerate((row[0], row[1], MID if y % 2 else BROWN, RED if y % 2 else RED_DARK)):
            img.putpixel((x, y), rgb(c) + (255,))
    return img


# ---------------------------------------------------------------- shapes

def bar(centre, half, tile, angle=0.0, turn=False):
    """A plain box, one pixel to a model unit, turned about z. {@code turn}: its length runs along x."""
    cx, cy = TILES[tile]

    def uv(w, h):
        return [cx * 4, cy * 4, cx * 4 + max(1, min(4, round(w * 2))), cy * 4 + max(1, min(4, round(h * 2)))]
    hx, hy, hz = half
    wide, tall = (hy, hx) if turn else (hx, hy)
    f = {n: {"uv": uv(wide, tall), "texture": "#parts"} for n in ("north", "south")}
    f.update({n: {"uv": uv(hz, tall if not turn else hy), "texture": "#parts"} for n in ("east", "west")})
    f.update({n: {"uv": uv(hz, tall) if turn else uv(hx, hz), "texture": "#parts"} for n in ("up", "down")})
    if turn:
        for n in ("north", "south", "up", "down"):
            f[n]["rotation"] = 90
    e = {"from": [round(c - h, 3) for c, h in zip(centre, half)],
         "to": [round(c + h, 3) for c, h in zip(centre, half)], "faces": f}
    if angle:
        e["rotation"] = {"angle": angle, "axis": "z", "origin": [round(c, 3) for c in centre]}
    return e


def handle(x=8.0, z=8.0):
    out = []
    for y0, y1, r, tile in ((0.5, 2.0, 1.0, "brass"), (2.0, 8.5, 0.75, "grip"), (3.0, 4.0, 0.9, "wrap"),
                            (5.0, 6.0, 0.9, "wrap"), (7.0, 8.0, 0.9, "wrap"), (8.5, 9.5, 1.0, "brass"),
                            (9.5, TOP, TOP_RADIUS, "thong")):
        out.append(bar((x, (y0 + y1) / 2, z), (r, (y1 - y0) / 2, r), tile))
    return out


def loop(cx, cy, r, z, half):
    """The thong once round, in eight straight pieces."""
    out = []
    length = r * math.tan(math.pi / 8) + half * 0.4
    for k in range(8):
        a = math.radians(k * 45)
        flat = k % 4 == 2
        diagonal = 0 if k % 2 == 0 else (45 if k % 4 == 1 else -45)
        out.append(bar((cx + r * math.cos(a), cy + r * math.sin(a), z + (0.02 if k % 2 else 0)),
                       (length, half, half) if flat else (half, length, half), "thong", diagonal, flat))
    return out


def coiled():
    out = handle(12.6)
    out += loop(7.9, 11.0, 4.7, 8.0, 0.9)
    out += loop(7.9, 10.4, 3.9, 9.3, 0.75)
    out += [bar((3.4, 10.7, 8.6), (1.4, 0.6, 1.9), "tie", 0, True)]
    out += [bar((2.6, 8.0, 10.0), (0.4, 2.2, 0.4), "tie"), bar((2.6, 5.0, 10.0), (0.6, 1.0, 0.6), "cracker")]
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
    for name, els, display in (("leather_whip_handle", handle(), HANDLE_DISPLAY),
                               ("leather_whip_coiled", coiled(), COILED_DISPLAY)):
        for e in els:
            assert all(-16 <= v <= 32 for v in e["from"] + e["to"]), (name, e)
        write(model_path(name, "projectzero"), {
            "credit": "Project Zero, our own design (tools/textures/whip_3d.py)",
            "texture_size": [16, 16], "gui_light": "front", "textures": {"parts": tex, "particle": tex},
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
            (handle(), 25, 15, 34, 0.3), (coiled(), 0, 0, 26, 0.5), (coiled(), 35, 18, 26, 0.5))):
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
