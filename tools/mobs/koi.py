"""The koi: model, and one skin per variety and pattern (DESIGN-DOCUMENT §46).

Unlike the other mobs the skin is painted by position on the body, not box by box, so a red saddle runs unbroken over
back and flanks across every box and joint. The body is a chain (head, body, s1, s2, s3, tail1, tail2) that
client/koi/KoiModel bends into the swimming wave.

Coordinates as in mobmodel.py: y down, front is -z, +x is the fish's left; the body's middle line is y = 0. The model is
drawn at twice the size (32 texels to a block) and scaled down by the renderer.

Writes  src/main/java/com/projectzero/client/koi/KoiMesh.java
        src/main/resources/assets/projectzero/textures/entity/koi/<variety>_<0..2>.png, manakoi_glow_<n>.png
Run from the repo root:  python tools/mobs/koi.py [--preview out.png]
"""
from __future__ import annotations

import math
import random
import sys
from pathlib import Path

import numpy as np
from PIL import Image

ROOT = Path(__file__).resolve().parents[2]
TEX = ROOT / "src/main/resources/assets/projectzero/textures/entity/koi"
JAVA = ROOT / "src/main/java/com/projectzero/client/koi/KoiMesh.java"
W, H = 128, 64
SHEETS = 3

# ------------------------------------------------------------------------------------------------ the shape

PARTS = {}      # name -> dict(parent, pivot (root space), rot, boxes)


def part(name, parent, pivot, rot=(0, 0, 0)):
    PARTS[name] = dict(parent=parent, pivot=pivot, rot=rot, boxes=[])
    return name


def box(name, region, x, y, z, w, h, d):
    """In root space, as if the part were not turned."""
    PARTS[name]["boxes"].append(dict(region=region, at=(x, y, z), size=(w, h, d)))


def lerp(table, z):
    for (z0, *a), (z1, *b) in zip(table, table[1:]):
        if z <= z1:
            f = max(0.0, (z - z0) / (z1 - z0))
            return [p + (q - p) * f for p, q in zip(a, b)]
    return table[-1][1:]


# z, half width, back height over the middle line, belly depth under it
BODY = [(-11.5, 1.0, 0.6, 1.1), (-10, 1.7, 1.5, 1.6), (-8, 2.3, 2.5, 2.2), (-6, 2.65, 3.1, 2.7), (-3, 2.9, 3.6, 3.1),
        (0, 2.8, 3.5, 3.0), (3, 2.45, 3.0, 2.6), (6, 1.9, 2.4, 2.0), (9, 1.25, 1.8, 1.45), (11, 0.95, 1.6, 1.3), (12.6, 0.8, 1.7, 1.4)]


def slices(name, region, cuts):
    for a, b in zip(cuts, cuts[1:]):
        hw, up, dn = lerp(BODY, (a + b) / 2)
        tall = up + dn
        # three crossed boxes: broad in the middle, narrow on top and underneath, so the cross-section is rounded
        box(name, region, -hw, -up * 0.42, a, 2 * hw, up * 0.42 + dn * 0.40, b - a)
        box(name, region, -hw * 0.80, -up * 0.78, a + 0.02, 2 * hw * 0.80, up * 0.78 + dn * 0.76, b - a - 0.04)
        box(name, region, -hw * 0.46, -up, a + 0.04, 2 * hw * 0.46, tall, b - a - 0.08)


def shape():
    part("body", None, (0, 0, -1))
    slices("body", "body", [-6.2, -4, -2, 0, 1.4])
    part("head", "body", (0, 0, -6))
    slices("head", "head", [-10.6, -9.2, -7.6, -5.8])
    box("head", "lip", -0.95, -0.15, -11.7, 1.9, 0.75, 1.4)                         # the upper lip, over the jaw
    box("head", "head", -1.25, -0.75, -11.2, 2.5, 1.3, 1.0)
    for s in (1, -1):
        box("head", "ring", 1.62 if s > 0 else -2.22, -1.15, -9.35, 0.6, 1.5, 1.5)  # the eye stands out of the cheek
        box("head", "eye", 1.98 if s > 0 else -2.36, -0.85, -9.05, 0.38, 0.9, 0.9)
        box("head", "nose", 0.55 if s > 0 else -0.95, -1.25, -10.75, 0.4, 0.3, 0.5)
        g = part("gill_l" if s > 0 else "gill_r", "head", (s * 2.2, 0, -7.6))
        box(g, "gill", 2.15 if s > 0 else -2.75, -1.5, -7.7, 0.6, 3.3, 2.1)
        w = part("barbel_l" if s > 0 else "barbel_r", "head", (s * 1.0, 0.7, -10.9), (0.55, s * 0.5, 0))
        box(w, "lip", s * 1.0 - 0.2, 0.7, -11.1, 0.4, 1.9, 0.4)
        w = part("whisker_l" if s > 0 else "whisker_r", "head", (s * 0.75, 0.4, -11.4), (0.2, 0, s * -0.5))
        box(w, "lip", s * 0.75 - 0.15, 0.4, -11.5, 0.3, 1.0, 0.3)
    part("jaw", "head", (0, 0.7, -10.0))
    box("jaw", "lip", -0.8, 0.55, -11.55, 1.6, 0.7, 1.3)
    box("jaw", "belly", -1.1, 0.7, -10.9, 2.2, 0.9, 1.6)
    part("s1", "body", (0, 0, 1.2))
    slices("s1", "body", [0.9, 2.8, 4.7])
    part("s2", "s1", (0, 0, 4.5))
    slices("s2", "body", [4.2, 6.0, 7.9])
    part("s3", "s2", (0, 0, 7.7))
    slices("s3", "body", [7.4, 9.2, 11.0, 12.6])
    # fins are sheets one texel thin: their outline and rays are in the skin
    part("dorsal", "body", (0, -3.3, -2.6))
    box("dorsal", "dorsal", 0, -7.0, -3.6, 0, 4.2, 5.2)
    part("dorsal2", "s1", (0, -3.0, 1.2))
    box("dorsal2", "dorsal", 0, -7.0, 1.0, 0, 4.8, 5.0)
    part("anal", "s2", (0, 1.9, 5.0), (0.15, 0, 0))
    box("anal", "anal", 0, 1.3, 5.0, 0, 3.4, 3.6)
    part("tail1", "s3", (0, 0, 12.0))
    box("tail1", "tail", 0, -5.0, 11.6, 0, 10.0, 3.6)
    part("tail2", "tail1", (0, 0, 15.2))
    box("tail2", "tail", 0, -5.0, 15.2, 0, 10.0, 4.4)
    for s in (1, -1):
        n = "l" if s > 0 else "r"
        part(f"pec_{n}", "body", (s * 2.3, 1.7, -5.0), (0, 0, s * 0.42))
        box(f"pec_{n}", "pec", 2.0 if s > 0 else -7.6, 1.7, -5.6, 5.6, 0, 5.4)
        part(f"pel_{n}", "body", (s * 1.4, 2.9, -0.4), (0, 0, s * 0.75))
        box(f"pel_{n}", "pel", 1.2 if s > 0 else -4.8, 2.9, -0.8, 3.6, 0, 4.0)


# ------------------------------------------------------------------------------------------------ the skin

def noise(x, y, z, seed, scale):
    """Smooth value noise, 0 to 1."""
    x, y, z = x / scale, y / scale, z / scale
    i, j, k = math.floor(x), math.floor(y), math.floor(z)
    fx, fy, fz = (t * t * (3 - 2 * t) for t in (x - i, y - j, z - k))

    def h(a, b, c):
        n = (a * 374761393 + b * 668265263 + c * 2147483647 + seed * 1274126177) & 0xFFFFFFFF
        n = ((n ^ (n >> 13)) * 1274126177) & 0xFFFFFFFF
        return ((n ^ (n >> 16)) & 0xFFFF) / 65535
    v = 0
    for a, wa in ((0, 1 - fx), (1, fx)):
        for b, wb in ((0, 1 - fy), (1, fy)):
            for c, wc in ((0, 1 - fz), (1, fz)):
                v += wa * wb * wc * h(i + a, j + b, k + c)
    return v


WHITE, RED, INK, GOLD = (240, 236, 226), (214, 62, 24), (30, 30, 40), (236, 164, 34)
ORANGE, BLUE, NAVY, TEA, SILVER = (232, 104, 26), (112, 140, 164), (52, 74, 104), (150, 114, 66), (214, 220, 224)


def saddles(seed, z, y, x, n, first=-9.5, size=3.0, low=1.2):
    """Patches sitting on the back, each reaching a different way down the sides. > 0 inside."""
    r = random.Random(seed)
    best = -9.0
    step = 20.0 / n
    for i in range(n):
        cz = first + step * (i + 0.35) + r.uniform(-0.9, 0.9)
        half = size * r.uniform(0.72, 1.12)
        reach = low + r.uniform(-1.6, 1.4)
        lean = r.uniform(-0.8, 0.8)
        edge = 1 - ((z - cz - 0.25 * lean * x) / half) ** 2 - max(0.0, (y + 1.2) / max(0.6, reach + 1.2)) ** 2
        best = max(best, edge)
    return best + (noise(x, y, z, seed + 5, 1.7) - 0.5) * 0.9


def dabs(seed, z, y, x, n, size=1.25):
    r = random.Random(seed + 77)
    best = -9.0
    for _ in range(n):
        cz, cx, cy = r.uniform(-7, 10), r.choice((-1, 1)) * r.uniform(0.2, 2.6), r.uniform(-3.2, 0.4)
        s = size * r.uniform(0.6, 1.2)
        best = max(best, 1 - ((z - cz) ** 2 + (x - cx) ** 2 * 0.8 + (y - cy) ** 2 * 0.8) / (s * s))
    return best + (noise(x, y, z, seed + 9, 1.1) - 0.5) * 0.6


def scales(x, y, z):
    """The net of scales: 1 on a scale's shining middle, 0 on the dark edge behind it."""
    row = math.floor((y + 8) / 1.5)
    u = ((z + 20) / 2.0 + (0.5 if row % 2 else 0)) % 1.0
    v = ((y + 8) / 1.5) % 1.0
    return max(0.0, 1 - max(0, u - 0.45) * 1.8 - max(0, v - 0.6) * 0.9)


def mix(a, b, f):
    f = max(0.0, min(1.0, f))
    return tuple(p + (q - p) * f for p, q in zip(a, b))


VARIETIES = ("kohaku", "sanke", "showa", "tancho", "bekko", "utsuri", "asagi", "ogon", "platinum", "chagoi", "karasu", "manakoi")


def flesh(kind, seed, x, y, z, head):
    """(colour, strength of the scale net, shine) of the skin at a point."""
    back = max(0.0, min(1.0, (1.4 - y) / 3.4))
    if kind == "kohaku":
        c = RED if saddles(seed, z, y, x, 2 + seed % 3, low=1.0) > 0.16 else WHITE
        if head and z < -9.8:
            c = WHITE
        return c, 0.10, 0
    if kind == "sanke":
        c = RED if saddles(seed, z, y, x, 2 + seed % 2, low=0.6, size=3.4) > 0.16 else WHITE
        if head and z < -9.6:
            c = WHITE
        if not head and dabs(seed, z, y, x, 7) > 0.1:
            c = INK
        return c, 0.10, 0
    if kind == "showa":
        c = INK
        if saddles(seed, z, y, x, 3, low=2.4, size=2.9) > 0.05:
            c = RED
        elif saddles(seed + 31, z + 3.0, y - 0.8, x, 3, low=3.4, size=1.9) > 0.1:
            c = WHITE
        return c, 0.10, 0
    if kind == "tancho":
        d = math.hypot(x * 0.95, z + 8.1 + (seed % 3) * 0.12)
        return (RED if head and y < -0.6 and d < 1.95 + 0.12 * (seed % 3) else WHITE), 0.09, 0
    if kind == "bekko":
        base = (WHITE, GOLD, ORANGE)[seed % 3]
        return (INK if not head and dabs(seed, z, y, x, 8, 1.5) > 0.05 else base), 0.10, 0
    if kind == "utsuri":
        base = (ORANGE, WHITE, GOLD)[seed % 3]
        return (base if saddles(seed, z, y - 0.8, x, 4, low=3.4, size=2.0) > 0.0 else INK), 0.10, 0
    if kind == "asagi":
        if head:
            return (mix((206, 216, 220), BLUE, back * 0.5) if y < 0.6 else ORANGE), 0.0, 0
        line = 0.9 + (noise(x, 0, z, seed, 3.0) - 0.5) * 1.6
        return (mix(BLUE, NAVY, back * 0.45) if y < line else ORANGE), (0.62 if y < line else 0.12), 0
    if kind == "ogon":
        return mix(GOLD, (255, 212, 104), back * 0.5), 0.26, 0.5
    if kind == "platinum":
        return mix(SILVER, (246, 248, 248), back), 0.22, 0.5
    if kind == "chagoi":
        return mix((178, 146, 92), TEA, back), 0.38, 0.1
    if kind == "karasu":
        return ((96, 92, 96) if y > 2.2 else (26, 28, 38)), 0.20, 0
    c = mix((26, 34, 74), (18, 22, 52), back)                    # manakoi: lines of light on deep indigo
    return c, 0.30, 0


def lit(seed, x, y, z, head):
    """Where a manakoi shines: broken lines along its sides and a crown on its head."""
    line = abs(y + 0.9 - 0.8 * math.sin(z * 0.55 + seed * 2.1) + 0.12 * abs(x))
    if head:
        return max(0.0, 1.1 - abs(math.hypot(x, (z + 8.2) * 0.9) - 1.5) * 1.7) if y < -0.9 else 0.0
    return max(0.0, 1.0 - line * 1.15) * (1 if noise(0, 0, z, seed, 1.6) > 0.32 else 0.15)


FIN = {"kohaku": WHITE, "sanke": WHITE, "showa": WHITE, "tancho": WHITE, "bekko": WHITE, "utsuri": INK, "asagi": (238, 158, 92),
       "ogon": (246, 200, 96), "platinum": (240, 244, 246), "chagoi": (170, 132, 80), "karasu": (34, 36, 48), "manakoi": (34, 48, 104)}


def fin(kind, seed, region, x, y, z):
    """Colour of a fin at a point, or None outside its outline. t runs from the root to the rim."""
    if region == "dorsal":
        f = (z + 3.6) / 9.6                                        # front to back: rises at once, falls slowly, last ray up
        top = 3.3 + 3.6 * min(1, f * 5.5) * (1 - 0.55 * f) + 0.35 * math.sin(z * 2.1)
        if -y > top or f < 0 or f > 1:
            return None
        t, ray = (-y - 3.0) / 4.0, (z + (-y - 3) * -0.45) % 1.5
    elif region == "anal":
        f = (z - 5.0) / 3.6
        if y > 2.0 + 2.9 * (1 - abs(f - 0.45) * 1.25):
            return None
        t, ray = (y - 1.6) / 3.2, (z - (y - 1.6) * 0.5) % 1.4
    elif region == "tail":
        f = (z - 11.6) / 8.0
        half = 1.5 + 3.6 * min(1, f * 1.5) ** 0.8
        fork = 5.0 + 3.0 * min(1, abs(y) / 4.2) ** 0.8               # how far back each ray runs
        if abs(y) > half or (z - 11.6) > fork:
            return None
        t, ray = f, (math.atan2(y, z - 9.0) * 9.0) % 1.6
    else:
        wide, deep, x0, z0 = (5.6, 5.4, 2.0, -5.6) if region == "pec" else (3.6, 4.0, 1.2, -0.8)
        u, v = (abs(x) - x0) / wide, (z - z0) / deep
        ang = math.atan2(v, u + 1e-6)
        if math.hypot(u, v) > 1.0 - 0.10 * abs(math.sin(ang * 5)) or v < 0.02 - 0.0 * u:
            return None
        t, ray = math.hypot(u, v), (ang * 5.2) % 1.0 * 1.5
    c = FIN[kind]
    root = max(0.0, 1 - t * 2.2)
    if kind in ("showa", "utsuri") and region in ("pec", "pel"):   # the black blaze at the root of the fin
        c = mix(WHITE, INK, root * 3)
    elif kind == "asagi":
        c = mix((236, 226, 214), ORANGE, root * (2.4 if region in ("pec", "pel") else 0.9))
    elif kind in ("kohaku", "sanke") and region == "dorsal":
        c = mix(WHITE, flesh(kind, seed, 0, -3.0, z, False)[0], root * 1.6)
    k = 0.80 if ray < 0.5 else 1.03
    return tuple(v * k for v in mix(c, (250, 250, 250), 0.10 * t if kind not in ("karasu", "manakoi", "utsuri") else 0))


def paint(kind, seed, region, p, n):
    x, y, z = p
    if region in ("dorsal", "anal", "tail", "pec", "pel"):
        return fin(kind, seed, region, x, y, z)
    if region == "eye":
        return (250, 252, 255) if n == 0 and y < -0.6 and z < -8.75 else (14, 14, 20)
    if region == "ring":
        return (206, 168, 74) if kind != "manakoi" else (90, 226, 255)
    if region == "nose":
        return (70, 54, 50)
    head = region in ("head", "gill", "lip", "belly") or z < -5.9
    c, net, shine = flesh(kind, seed, x, y, z, head)
    if region == "lip":
        c = mix(c, (236, 190, 160), 0.45) if kind not in ("karasu", "manakoi", "chagoi") else mix(c, (120, 96, 80), 0.3)
    if region == "belly":
        c = mix(c, WHITE, 0.4) if kind not in ("manakoi", "utsuri", "showa") else c
    k = 1.0
    if not head and net:
        q = scales(x, y, z)
        k *= 1 - net * (1 - q) + shine * 0.12 * q
    if region == "gill" and (z > -6.2 or y > 1.2):
        k *= 0.80                                                       # the gill cover's rear edge
    if head:
        k *= 0.97 + 0.06 * noise(x, y, z, seed + 3, 1.4)
    if n == 2:
        k *= 1.04
    elif n == 3:
        k *= 0.86
    if y > 1.7 and kind not in ("manakoi", "showa", "utsuri", "karasu"):
        c = mix(c, (250, 244, 232), 0.28)
    # shadows lean blue, lights lean warm
    c = tuple(v * k for v in c)
    return (c[0], c[1], c[2] + (1 - k) * 26) if k < 1 else (c[0] + 5, c[1] + 3, c[2])


# ------------------------------------------------------------------------------------------------ unwrapping

def faces(b):
    """(name, u, v, width, height, axis map) of a box's net, as ModelPart.Cube lays it out."""
    u, v = b["uv"]
    x, y, z = b["at"]
    w, h, d = b["size"]
    x1, y1, z1 = x + w, y + h, z + d
    # (region of the net, texel -> point), n: 0 side, 1 front/back, 2 top, 3 underneath
    yield u + d, v, w, d, 2, lambda a, c: (x + a, y, z1 - c)                    # model y is down: this face is the back
    yield u + d + w, v, w, d, 3, lambda a, c: (x + a, y1, z1 - c)
    yield u, v + d, d, h, 0, lambda a, c: (x, y + c, z1 - a)
    yield u + d, v + d, w, h, 1, lambda a, c: (x + a, y + c, z)
    yield u + d + w, v + d, d, h, 0, lambda a, c: (x1, y + c, z + a)
    yield u + 2 * d + w, v + d, w, h, 1, lambda a, c: (x1 - a, y + c, z1)


def pack():
    todo = [b for p in PARTS.values() for b in p["boxes"]]
    todo.sort(key=lambda b: -(b["size"][1] + b["size"][2]))
    x = y = row = 0
    for b in todo:
        w, h, d = b["size"]
        nw, nh = math.ceil(2 * (w + d)) + 1, math.ceil(h + d) + 1
        if x + nw > W:
            x, y, row = 0, y + row, 0
        assert y + nh <= H, f"skin too small: {y + nh}"
        b["uv"] = (x, y)
        x += nw
        row = max(row, nh)
    return y + row


def skin(kind, seed, glow=False):
    img = np.zeros((H, W, 4), np.uint8)
    solid = np.zeros((H, W), bool)
    for part_ in PARTS.values():
        for b in part_["boxes"]:
            thin = 0 in b["size"]
            for u, v, w, h, n, at in faces(b):
                if w == 0 or h == 0:
                    continue
                for ty in range(int(v), math.ceil(v + h)):
                    for tx in range(int(u), math.ceil(u + w)):
                        a, c = tx + 0.5 - u, ty + 0.5 - v
                        if not (-0.5 < a < w + 0.5 and -0.5 < c < h + 0.5) or (solid[ty, tx] and not (0 <= a <= w and 0 <= c <= h)):
                            continue
                        p = at(min(max(a, 0), w), min(max(c, 0), h))
                        if glow:
                            s = lit(seed, *p, b["region"] in ("head", "gill")) if b["region"] in ("body", "head", "gill") else 0
                            if b["region"] == "ring":
                                s = 0.9
                            if b["region"] in ("tail", "dorsal", "pec") and fin(kind, seed, b["region"], *p):
                                s = 0.55 if fin(kind, seed, b["region"], *p)[2] < 95 else 0.0          # light runs along the rays
                            col = tuple(q * min(1, s) for q in ((90, 226, 255) if s < 0.8 else (206, 250, 255))) if s > 0.12 else None
                        else:
                            col = paint(kind, seed, b["region"], p, n)
                        solid[ty, tx] |= not thin
                        if col is not None:
                            img[ty, tx] = [max(0, min(255, int(q))) for q in col] + [255]
    return Image.fromarray(img, "RGBA")


# ------------------------------------------------------------------------------------------------ Java

def num(v):
    s = f"{v:.3f}".rstrip("0").rstrip(".")
    return ("0" if s in ("-0", "") else s) + "F"


def java():
    out = ["package com.projectzero.client.koi;", "",
           "import net.minecraft.client.model.geom.PartPose;",
           "import net.minecraft.client.model.geom.builders.CubeListBuilder;",
           "import net.minecraft.client.model.geom.builders.LayerDefinition;",
           "import net.minecraft.client.model.geom.builders.MeshDefinition;",
           "import net.minecraft.client.model.geom.builders.PartDefinition;", "",
           "/** Generated by tools/mobs/koi.py; change it there. */",
           "final class KoiMesh {", "    private KoiMesh() {}", "",
           "    static LayerDefinition create() {",
           "        MeshDefinition mesh = new MeshDefinition();",
           "        PartDefinition root = mesh.getRoot();"]
    for n, p in PARTS.items():
        up = PARTS[p["parent"]]["pivot"] if p["parent"] else (0, 0, 0)
        piv = [a - b for a, b in zip(p["pivot"], up)]
        out.append(f"        PartDefinition {n} = {p['parent'] or 'root'}.addOrReplaceChild(\"{n}\", CubeListBuilder.create()")
        for b in p["boxes"]:
            at = [a - c for a, c in zip(b["at"], p["pivot"])]
            out.append(f"                .texOffs({b['uv'][0]}, {b['uv'][1]}).addBox({', '.join(num(v) for v in (*at, *b['size']))})")
        rot = p["rot"]
        pose = f"PartPose.offsetAndRotation({', '.join(num(v) for v in (*piv, *rot))})" if any(rot) else f"PartPose.offset({', '.join(num(v) for v in piv)})"
        out.append(f"                , {pose});")
    out += [f"        return LayerDefinition.create(mesh, {W}, {H});", "    }", "}", ""]
    JAVA.parent.mkdir(parents=True, exist_ok=True)
    JAVA.write_text("\n".join(out), encoding="utf-8", newline="\n")


# ------------------------------------------------------------------------------------------------ preview

def draw(img, yaw, pitch, s=9, size=(330, 210)):
    """A quick look at the model at rest: every texel splatted into a depth buffer."""
    t = np.array(img)
    out = np.zeros((size[1], size[0], 3), np.uint8)
    out[:] = (46, 92, 104)
    deep = np.full((size[1], size[0]), 1e9)
    cy, sy, cp, sp = math.cos(yaw), math.sin(yaw), math.cos(pitch), math.sin(pitch)
    for p in PARTS.values():
        rx, ry, rz = p["rot"]
        for b in p["boxes"]:
            for u, v, w, h, n, at in faces(b):
                if w == 0 or h == 0:
                    continue
                m = max(2, int(s * 1.3))
                A, C = np.meshgrid(np.arange(0.5 / m, w, 1 / m), np.arange(0.5 / m, h, 1 / m))
                col = t[np.minimum((v + C).astype(int), H - 1), np.minimum((u + A).astype(int), W - 1)]
                q = [np.broadcast_to(np.asarray(k, float), A.shape) for k in at(A, C)]
                q = [a - o for a, o in zip(q, p["pivot"])]
                x, y, z = q
                y, z = y * math.cos(rx) - z * math.sin(rx), y * math.sin(rx) + z * math.cos(rx)
                x, z = x * math.cos(ry) + z * math.sin(ry), -x * math.sin(ry) + z * math.cos(ry)
                x, y = x * math.cos(rz) - y * math.sin(rz), x * math.sin(rz) + y * math.cos(rz)
                x, y, z = x + p["pivot"][0], y + p["pivot"][1], z + p["pivot"][2] - 3.5
                X, Z = x * cy + z * sy, -x * sy + z * cy
                Y, D = y * cp - Z * sp, y * sp + Z * cp
                i, j = (size[0] / 2 + X * s).astype(int), (size[1] / 2 + Y * s).astype(int)
                k = {0: 0.88, 1: 0.8, 2: 1.0, 3: 0.6}[n]
                ok = (col[..., 3] > 0) & (i >= 0) & (j >= 0) & (i < size[0]) & (j < size[1])
                order = np.argsort(-D[ok])
                i, j, d, c = i[ok][order], j[ok][order], D[ok][order], (col[ok][order][:, :3] * k).astype(np.uint8)
                near = d < deep[j, i]
                deep[j[near], i[near]] = d[near]
                out[j[near], i[near]] = c[near]
    return Image.fromarray(out)


def main():
    shape()
    used = pack()
    java()
    TEX.mkdir(parents=True, exist_ok=True)
    skins = {}
    for k, kind in enumerate(VARIETIES):
        for n in range(SHEETS):
            skins[kind, n] = skin(kind, 100 * k + n)
            skins[kind, n].save(TEX / f"{kind}_{n}.png")
    for n in range(SHEETS):
        skin("manakoi", 100 * VARIETIES.index("manakoi") + n, True).save(TEX / f"manakoi_glow_{n}.png")
    print(sum(len(p["boxes"]) for p in PARTS.values()), "boxes,", used, "rows used")
    if "--preview" in sys.argv:
        sheet = Image.new("RGB", (330 * 4, 170 * len(VARIETIES) // 1))
        for r, kind in enumerate(VARIETIES):
            for n in range(SHEETS):
                sheet.paste(draw(skins[kind, n], math.pi / 2, 1.05, 9, (330, 170)), (330 * n, 170 * r))
            sheet.paste(draw(skins[kind, 0], 0.75 + math.pi / 2, 0.35, 9, (330, 170)), (990, 170 * r))
        sheet.save(sys.argv[sys.argv.index("--preview") + 1])


if __name__ == "__main__":
    main()
