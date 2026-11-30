"""Crystal Moss, Block of Raw Mana Crystal and the Awakening Stone spike (owner redo, 2026-11-30).

Run from the repo root: python tools/textures/redo_mana.py
Each texture is drawn for its own block (DESIGN-DOCUMENT.md §17a):
- Crystal Moss: a soft carpet of rounded moss cushions with a few cyan crystal sprigs.
- Raw Mana Crystal: a packed mass of big blue crystal facets, like the shard item grown solid.
- Awakening Stone: a near-white, ice-cyan crystal spike with a glowing violet-blue core line,
  standing on a cracked dark stone plinth. The model is written here too.
"""
from __future__ import annotations

import json
import math
import random
from pathlib import Path

from PIL import Image

from pz_art import save as save_png

ROOT = Path("src/main/resources/assets/projectzero")
TEX = ROOT / "textures/block"
MODELS = ROOT / "models/block"


def lerp(a, b, t):
    return tuple(round(a[i] + (b[i] - a[i]) * t) for i in range(len(a)))


def pick(ramp, v):
    v = max(0.0, min(0.999, v))
    return ramp[int(v * len(ramp))]


# --------------------------------------------------------------------------------------------
# Crystal Moss
# --------------------------------------------------------------------------------------------

MOSS = [(24, 46, 40), (33, 63, 46), (45, 84, 50), (62, 106, 55), (86, 130, 62), (118, 156, 74), (156, 184, 96)]


def _wrap_noise(seed, cell):
    """Tileable smooth value noise on a 16x16 face (bilinear between wrapped lattice points)."""
    rng = random.Random(seed)
    n = 16 // cell
    grid = [[rng.random() for _ in range(n)] for _ in range(n)]
    out = [[0.0] * 16 for _ in range(16)]
    for y in range(16):
        for x in range(16):
            gx, gy = x / cell, y / cell
            x0, y0 = int(gx) % n, int(gy) % n
            x1, y1 = (x0 + 1) % n, (y0 + 1) % n
            fx, fy = gx - int(gx), gy - int(gy)
            fx, fy = fx * fx * (3 - 2 * fx), fy * fy * (3 - 2 * fy)
            top = grid[y0][x0] * (1 - fx) + grid[y0][x1] * fx
            bot = grid[y1][x0] * (1 - fx) + grid[y1][x1] * fx
            out[y][x] = top * (1 - fy) + bot * fy
    return out


def crystal_moss():
    """Soft, low-contrast moss: broad lumps, little light tufts on their lit sides, a few
    cyan crystal sprigs. No outlines, so it reads as one fuzzy carpet, not tiles."""
    big = _wrap_noise(31, 4)
    mid = _wrap_noise(57, 2)
    img = Image.new("RGBA", (16, 16))
    px = img.load()
    val = [[0.65 * big[y][x] + 0.35 * mid[y][x] for x in range(16)] for y in range(16)]
    for y in range(16):
        for x in range(16):
            v = val[y][x]
            # light from the top-left: a lump is brighter where the field rises toward the light
            slope = v - val[(y - 1) % 16][(x - 1) % 16]
            idx = 1.6 + v * 3.0 + slope * 6.0
            px[x, y] = MOSS[int(max(1, min(5, round(idx))))] + (255,)
    # tufts: tiny upside-down "v" strands on the lit crests, in small clusters
    rng = random.Random(8)
    crests = sorted(((val[y][x], x, y) for y in range(16) for x in range(16)), reverse=True)
    used = []
    for v, x, y in crests:
        if len(used) >= 7:
            break
        if any(min(abs(x - ux), 16 - abs(x - ux)) + min(abs(y - uy), 16 - abs(y - uy)) < 4 for ux, uy in used):
            continue
        used.append((x, y))
        px[x, y] = MOSS[6] + (255,)
        px[(x - 1) % 16, (y + 1) % 16] = MOSS[5] + (255,)
        px[(x + 1) % 16, (y + 1) % 16] = MOSS[4] + (255,)
    # dark hollows in the lowest spots
    low = sorted(((val[y][x], x, y) for y in range(16) for x in range(16)))
    picked = []
    for v, x, y in low:
        if len(picked) >= 5:
            break
        if all(abs(x - a) + abs(y - b) > 4 for a, b in picked):
            picked.append((x, y))
            px[x, y] = MOSS[0] + (255,)
    # crystal sprigs: teal stem under a bright cyan tip
    for x, y in ((4, 9), (12, 3)):
        px[x, y + 1] = (34, 118, 120, 255)
        px[x, y] = (110, 232, 220, 255)
    px[4, 9] = (220, 255, 244, 255)
    save_png(img, TEX / "crystal_moss.png")


# --------------------------------------------------------------------------------------------
# Block of Raw Mana Crystal
# --------------------------------------------------------------------------------------------

MANA = [(10, 22, 66), (16, 40, 104), (22, 70, 150), (32, 104, 196), (52, 146, 226), (92, 190, 246), (168, 232, 255), (236, 252, 255)]


def mana_crystal_block():
    """Big wrapped Voronoi facets, each a flat crystal plane with a lit top-left rim."""
    rng = random.Random(912)
    seeds = [(rng.uniform(0, 16), rng.uniform(0, 16)) for _ in range(7)]
    # each facet tilts a different way; tone comes from tilt vs the top-left light
    tilts = []
    for i in range(len(seeds)):
        a = rng.uniform(0, math.tau)
        tilts.append((math.cos(a), math.sin(a), rng.uniform(0.25, 0.9)))

    def cell(x, y):
        best, bi, second = 99, 0, 99
        for i, (sx, sy) in enumerate(seeds):
            dx = (x + 0.5 - sx + 8) % 16 - 8
            dy = (y + 0.5 - sy + 8) % 16 - 8
            d = dx * dx + dy * dy * 0.7  # slightly vertical crystal grain
            if d < best:
                second, best, bi = best, d, i
            elif d < second:
                second = d
        return bi, math.sqrt(second) - math.sqrt(best)

    img = Image.new("RGBA", (16, 16))
    px = img.load()
    cells = [[cell(x, y) for x in range(16)] for y in range(16)]
    for y in range(16):
        for x in range(16):
            ci, gap = cells[y][x]
            tx, ty, depth = tilts[ci]
            facing = -(tx + ty) * 0.5 * depth  # -1..1, positive faces the light
            v = 0.42 + facing * 0.42
            # inner light: facets glow a little toward their centre
            sx, sy = seeds[ci]
            dx = (x + 0.5 - sx + 8) % 16 - 8
            dy = (y + 0.5 - sy + 8) % 16 - 8
            v += max(0, 0.18 - math.hypot(dx, dy) * 0.04)
            c = pick(MANA[1:7], v)
            if gap < 0.9:
                left = cells[y][(x - 1) % 16][0] != ci or cells[(y - 1) % 16][x][0] != ci
                c = MANA[5] if left and facing > -0.1 else MANA[1]
            px[x, y] = c + (255,)
    for x, y in ((5, 4), (12, 11), (2, 12)):
        px[x, y] = MANA[7] + (255,)
    save_png(img, TEX / "mana_crystal_block.png")


# --------------------------------------------------------------------------------------------
# Awakening Stone: spike texture, plinth texture and the model
# --------------------------------------------------------------------------------------------

SPIKE = [(22, 30, 96), (30, 60, 156), (40, 104, 214), (60, 160, 240), (96, 210, 255), (170, 240, 255), (236, 254, 255)]
CORE = [(96, 60, 196), (140, 104, 240), (196, 170, 255)]


def awakening_stone_crystal():
    """One face of the spike drawn as two crystal facets meeting at a ridge: the left facet
    catches the light (pale ice-cyan), the right one falls into deep blue. A violet glow sits
    inside the crystal and one long fracture crosses both facets.

    Faces use the middle of this texture (the model sets explicit UVs), so it is drawn centred.
    16 frames: a slow glint climbs the ridge.
    """
    base = Image.new("RGBA", (16, 16))
    px = base.load()
    for y in range(16):
        for x in range(16):
            if x < 8:
                v = 4 if x > 3 else 5            # lit facet, brighter at its outer edge
                if 5 <= x <= 6 and 4 <= y <= 12:
                    v = 3                         # depth inside the lit facet
            else:
                v = 2 if x < 11 else 1            # shadow facet, darkest at the far edge
            px[x, y] = SPIKE[v] + (255,)
    for y in range(16):
        px[8, y] = SPIKE[6] + (255,)              # the ridge
        px[7, y] = SPIKE[5] + (255,)
    # inner violet glow, clustered: dark rim, saturated middle, bright core
    for (x, y) in ((9, 5), (10, 5), (9, 6), (10, 6), (9, 7), (10, 7), (9, 8), (10, 8), (10, 9)):
        px[x, y] = CORE[0] + (255,)
    for (x, y) in ((9, 6), (10, 6), (9, 7), (10, 7)):
        px[x, y] = CORE[1] + (255,)
    px[9, 6] = CORE[2] + (255,)
    for (x, y) in ((5, 13), (6, 13), (5, 14)):
        px[x, y] = CORE[1] + (255,)
    # one long fracture plane catching light across both facets
    for i in range(6):
        x, y = 3 + i, 2 + i // 2 + i
        if x < 8:
            px[x, y] = SPIKE[6] + (255,)
        else:
            px[x, y] = SPIKE[3] + (255,)
    frames = []
    for f in range(16):
        im = base.copy()
        p = im.load()
        gy = 15 - f
        if f < 12:
            for k in range(3):
                p[7, (gy + k) % 16] = (255, 255, 255, 255)
                p[6, (gy + k) % 16] = SPIKE[6] + (255,)
        frames.append(im)
    sheet = Image.new("RGBA", (16, 16 * len(frames)))
    for i, im in enumerate(frames):
        sheet.paste(im, (0, 16 * i))
    save_png(sheet, TEX / "awakening_stone_crystal.png")
    mc = {"animation": {"frametime": 3, "frames": [{"index": 0, "time": 60}] + list(range(1, 16))}}
    (TEX / "awakening_stone_crystal.png.mcmeta").write_text(json.dumps(mc, indent=2) + "\n", encoding="utf-8")


ROCK = [(22, 22, 34), (34, 33, 50), (48, 46, 66), (64, 62, 84), (86, 84, 104)]


def awakening_stone_base():
    """Dark slate split into broad wedges, with crystal roots of the spike pushing through."""
    img = Image.new("RGBA", (16, 16))
    px = img.load()
    for y in range(16):
        for x in range(16):
            # three broad slabs separated by two cracks that wrap
            slab = ((x + 2 * y) // 11) % 3
            v = (2, 3, 1)[slab]
            if (x + 2 * y) % 11 == 0:
                v = 0
            elif (x + 2 * y) % 11 == 1:
                v = min(4, v + 1)
            px[x, y] = ROCK[v] + (255,)
    # crystal roots in the cracks
    for x, y in ((3, 4), (4, 4), (9, 1), (12, 7), (13, 7), (6, 12)):
        px[x, y] = SPIKE[3] + (255,)
    for x, y in ((3, 4), (12, 7)):
        px[x, y] = SPIKE[5] + (255,)
    save_png(img, TEX / "awakening_stone_base.png")


def _box(a, b, tex, rot=None, faces=("north", "south", "east", "west", "up", "down")):
    """A cuboid whose faces take the centre of the texture, so long or overhanging parts keep
    square pixels and every section of a crystal shows its core line in the middle."""
    w, h, d = (b[0] - a[0]), (b[1] - a[1]), (b[2] - a[2])
    def span(n):
        n = min(n, 16)
        return 8 - n / 2, 8 + n / 2
    uvs = {}
    for f in faces:
        if f in ("north", "south"):
            u0, u1 = span(w)
        elif f in ("east", "west"):
            u0, u1 = span(d)
        if f in ("up", "down"):
            u0, u1 = span(w)
            v0, v1 = span(d)
        else:
            v0, v1 = 0, min(h, 16)
        uvs[f] = [round(u0, 3), round(v0, 3), round(u1, 3), round(v1, 3)]
    el = {"from": [round(v, 3) for v in a], "to": [round(v, 3) for v in b],
          "faces": {f: {"uv": uvs[f], "texture": f"#{tex}"} for f in faces}}
    if rot:
        el["rotation"] = rot
    return el


def _octagon_layer(cx, cz, y0, y1, w, tex, lean=None):
    """One section of a crystal: an axis box plus the same box turned 45 degrees -> 8 faces."""
    h = w / 2
    a = _box([cx - h, y0, cz - h], [cx + h, y1, cz + h], tex, lean)
    r = h * 0.86
    b = _box([cx - r, y0, cz - r], [cx + r, y1, cz + r], tex,
             {"origin": [cx, y0, cz], "axis": "y", "angle": 45})
    return [a] if lean else [a, b]


def _spike(cx, cz, y0, sections, tex, lean=None):
    """sections: list of (height, width) from the bottom up."""
    out, y = [], y0
    for height, width in sections:
        out += _octagon_layer(cx, cz, y, y + height, width, tex, lean)
        y += height
    return out


def write_awakening_stone_models():
    # Lower block draws world y 0..32, upper block draws y 32..46 (its own 16..30).
    # The spike tapers by about one pixel of width every two pixels of height near the top.
    main = [(8, 12), (10, 11), (6, 10), (3, 9), (3, 8)]                 # y 2..32
    main_top = [(3, 7), (2.5, 6), (2.5, 5), (2, 4), (2, 3), (1.5, 2), (1.5, 1)]  # y 32..47
    lower = [
        # cracked plinth: two offset slabs, wider than the spike, with a fallen chunk
        _box([0.5, 0, 0.5], [15.5, 2, 15.5], "base"),
        _box([2.5, 0, 2.5], [13.5, 2.5, 13.5], "base", {"origin": [8, 0, 8], "axis": "y", "angle": 45}),
        _box([1.5, 2, 1.5], [14.5, 3.5, 14.5], "base"),
        _box([12.5, 0, -1], [16.5, 2.5, 2], "base", {"origin": [14, 0, 0], "axis": "y", "angle": 22.5}),
    ]
    lower += _spike(8, 8, 2, main, "crystal")
    # side spikes leaning out of the plinth, each pointing a different way
    def side(cx, cz, sections, axis, angle):
        lean = {"origin": [cx, 3, cz], "axis": axis, "angle": angle}
        return _spike(cx, cz, 3, sections, "crystal", lean)
    lower += side(3.5, 9, [(6, 5), (3, 4), (3, 3), (2, 2), (2, 1)], "z", 22.5)       # leans west
    lower += side(12.5, 6, [(8, 6), (4, 5), (3, 4), (3, 3), (2, 2), (2, 1)], "z", -22.5)     # leans east
    lower += side(7, 13, [(4, 4), (2, 3), (2, 2), (1.5, 1)], "x", 22.5)     # leans south
    lower += side(9.5, 3.5, [(5, 4.5), (3, 3.5), (2, 2.5), (2, 1.5)], "x", -22.5)  # leans north
    lower_model = {"parent": "minecraft:block/block", "ambientocclusion": False,
                   "render_type": "minecraft:cutout",
                   "textures": {"base": "projectzero:block/awakening_stone_base",
                                "crystal": "projectzero:block/awakening_stone_crystal",
                                "particle": "projectzero:block/awakening_stone_crystal"},
                   "elements": lower}
    upper_elems = _spike(8, 8, 16, main_top, "crystal")  # starts at its own y=16 (world 32)
    upper_model = {"parent": "minecraft:block/block", "ambientocclusion": False,
                   "render_type": "minecraft:cutout",
                   "textures": {"crystal": "projectzero:block/awakening_stone_crystal",
                                "particle": "projectzero:block/awakening_stone_crystal"},
                   "elements": upper_elems}
    (MODELS / "awakening_stone.json").write_text(json.dumps(lower_model, indent=2) + "\n", encoding="utf-8")
    write_awakening_stone_item(lower, upper_elems)
    (MODELS / "awakening_stone_upper.json").write_text(json.dumps(upper_model, indent=2) + "\n", encoding="utf-8")


def write_awakening_stone_item(lower, upper):
    """The item shows the whole spike. Item models cannot reach above y=32, so the full
    three-block spike is scaled to two thirds around the block centre; display stays as it was."""
    k = 0.66
    def scale(p, dy=0):
        return [round(8 + (p[0] - 8) * k, 3), round((p[1] + dy) * k, 3), round(8 + (p[2] - 8) * k, 3)]
    elems = []
    for src, dy in ((lower, 0), (upper, 16)):
        for el in src:
            e = json.loads(json.dumps(el))
            e["from"], e["to"] = scale(el["from"], dy), scale(el["to"], dy)
            if "rotation" in e:
                e["rotation"]["origin"] = scale(el["rotation"]["origin"], dy)
            elems.append(e)
    path = ROOT / "models/item/awakening_stone.json"
    item = json.loads(path.read_text(encoding="utf-8"))
    item.pop("parent", None)
    out = {"parent": "minecraft:block/block", "ambientocclusion": False, "render_type": "minecraft:cutout",
           "textures": {"base": "projectzero:block/awakening_stone_base",
                        "crystal": "projectzero:block/awakening_stone_crystal",
                        "particle": "projectzero:block/awakening_stone_crystal"},
           "elements": elems, "display": item["display"]}
    path.write_text(json.dumps(out, indent=2) + "\n", encoding="utf-8")


# --------------------------------------------------------------------------------------------
# Crystal formations (/pz crystal small|large|colossal): shell, deep crystal, core vein, cluster
# --------------------------------------------------------------------------------------------
# Hundreds of these blocks stand side by side, so each face is low-contrast and tiles seamlessly:
# the formation should read as one huge crystal, not a pile of cubes.

SHELL = [(46, 92, 190), (62, 124, 222), (88, 164, 240), (128, 204, 252), (186, 236, 255), (232, 250, 255)]
DEEP = [(16, 18, 58), (24, 28, 84), (34, 40, 112), (48, 52, 140), (78, 62, 170), (118, 90, 214)]
VEIN = [(60, 40, 150), (110, 80, 230), (150, 140, 255), (120, 220, 255), (220, 250, 255)]


def _shell_base():
    """Clear ice-blue crystal: a soft upward grain and a couple of faint facet planes."""
    grain = _wrap_noise(201, 4)
    soft = _wrap_noise(202, 8)
    img = Image.new("RGBA", (16, 16))
    px = img.load()
    for y in range(16):
        for x in range(16):
            # grain runs vertically: sample noise stretched along y
            g = grain[(y // 4 * 4) % 16][x]
            v = 1.6 + soft[y][x] * 1.6 + (g - 0.5) * 0.9
            # two faint facet planes crossing the block, continuous across tile edges
            if (x + y) % 16 in (0, 1):
                v += 0.9
            if (x - 2 * y) % 16 == 5:
                v -= 0.7
            idx = int(max(0, min(4, round(v))))
            alpha = 120 + idx * 22
            px[x, y] = SHELL[idx] + (alpha,)
    for x, y in ((4, 12), (11, 5)):
        px[x, y] = SHELL[5] + (236,)
    return img


def awakening_crystal_shell():
    base = _shell_base()
    frames = []
    for f in range(16):
        im = base.copy()
        p = im.load()
        if f < 10:
            # a glint slides along the brighter facet plane
            for k in range(3):
                x = (f * 2 + k) % 16
                y = (16 - x) % 16
                p[x, y] = SHELL[5] + (240,)
        frames.append(im)
    sheet = Image.new("RGBA", (16, 256))
    for i, im in enumerate(frames):
        sheet.paste(im, (0, 16 * i))
    save_png(sheet, TEX / "awakening_crystal.png")
    mc = {"animation": {"frametime": 2, "frames": [{"index": 0, "time": 80}] + list(range(1, 16))}}
    (TEX / "awakening_crystal.png.mcmeta").write_text(json.dumps(mc, indent=2) + "\n", encoding="utf-8")


def awakening_crystal_deep():
    """Dense indigo crystal seen through the shell: big dim facets and a faint violet glow."""
    big = _wrap_noise(301, 8)
    mid = _wrap_noise(302, 4)
    img = Image.new("RGBA", (16, 16))
    px = img.load()
    for y in range(16):
        for x in range(16):
            v = 0.6 + big[y][x] * 2.6 + mid[y][x] * 1.2
            if (2 * x + y) % 16 in (3,):
                v += 0.8
            px[x, y] = DEEP[int(max(0, min(5, round(v))))] + (255,)
    save_png(img, TEX / "awakening_crystal_deep.png")


def awakening_core():
    """The glowing vein: a branching channel of light that leaves every edge at the same place it
    enters the opposite edge, so core blocks next to each other join into one long vein."""
    img = Image.new("RGBA", (16, 16))
    px = img.load()
    mid = _wrap_noise(401, 8)
    for y in range(16):
        for x in range(16):
            px[x, y] = DEEP[3 + int(mid[y][x] * 2.4)] + (255,)
    # main vein: a wandering path from the left edge (y=8) to the right edge (y=8)
    path = [8, 8, 7, 6, 6, 5, 5, 6, 7, 8, 9, 10, 10, 9, 9, 8]
    for x, y in enumerate(path):
        for dy, c in ((-2, 0), (2, 0), (-1, 1), (1, 1), (0, 3)):
            yy = (y + dy) % 16
            if c >= 1 or px[x, yy][:3] in DEEP:
                px[x, yy] = VEIN[c] + (255,)
    # branch to the top and bottom edges at x=8 so veins also join vertically
    for y in list(range(0, 6)) + list(range(10, 16)):
        x = 8 if y < 3 or y > 12 else (9 if y < 6 else 7)
        px[x, y] = VEIN[2] + (255,)
        px[(x + 1) % 16, y] = VEIN[0] + (255,)
    for x, y in ((5, 5), (11, 10)):
        px[x, y] = VEIN[4] + (255,)
    px[8, 7] = VEIN[4] + (255,)
    save_png(img, TEX / "awakening_core.png")


def awakening_cluster():
    """Small spiky growth on the formation surface: lit facet on the left, ridge, shadow facet,
    with a pale tip at the top of the texture (the model maps the tips there)."""
    img = Image.new("RGBA", (16, 16))
    px = img.load()
    for y in range(16):
        for x in range(16):
            if x < 7:
                v = 3 if x > 2 else 4
            elif x == 7:
                v = 5
            else:
                v = 1 if x < 12 else 0
            if y < 4:
                v = min(5, v + 1)
            if y > 12:
                v = max(0, v - 1)
            px[x, y] = SHELL[v] + (255,)
    for (x, y) in ((9, 8), (10, 8), (9, 9), (10, 10)):
        px[x, y] = VEIN[1] + (255,)
    px[9, 9] = VEIN[2] + (255,)
    save_png(img, TEX / "awakening_cluster.png")


def main():
    awakening_crystal_shell()
    awakening_crystal_deep()
    awakening_core()
    awakening_cluster()
    crystal_moss()
    mana_crystal_block()
    awakening_stone_crystal()
    awakening_stone_base()
    write_awakening_stone_models()


if __name__ == "__main__":
    main()
