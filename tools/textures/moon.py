"""The moon (DESIGN-DOCUMENT §15c), to match our round soft sun: a real globe lit from the side the phase calls for.

One surface is made once (dark seas, bright highlands, craters with rims and rays) and lit eight times, so the same
seas and craters stay in place through the month and throw long shadows along the edge of the light. The dark side
keeps a faint blue earthshine. The game adds this picture to the sky, so black means "nothing here".

Writes assets/minecraft/textures/environment/moon_phases.png in the vanilla layout (4 x 2 cells: full, waning to new,
then waxing back). Run: python3 tools/textures/moon.py [preview.png]
"""
import math
import os
import sys

import numpy as np
from PIL import Image

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "..")
OUT = os.path.join(ROOT, "src", "main", "resources", "assets", "minecraft", "textures", "environment", "moon_phases.png")
CELL = 384          # pixels per phase
SS = 2              # drawn this much larger, then shrunk
RADIUS = 0.25       # of the cell: about as wide in the sky as the sun's disc, with room for the halo
N = CELL * SS

HIGHLAND = np.array([246, 243, 232], np.float32) / 255   # the sun's cream, cooled
SEA = np.array([128, 139, 160], np.float32) / 255
RAY = np.array([255, 253, 246], np.float32) / 255
EARTHSHINE = np.array([11, 14, 23], np.float32) / 255
HALO = np.array([96, 116, 158], np.float32) / 255


def smooth(a, b, x):
    t = np.clip((x - a) / (b - a), 0, 1)
    return t * t * (3 - 2 * t)


def lattice(ix, iy, iz, seed):
    h = (ix * 374761393 + iy * 668265263 + iz * 2147483647 + seed * 1274126177) & 0xFFFFFFFF
    h = ((h ^ (h >> 13)) * 1274126177) & 0xFFFFFFFF
    return ((h ^ (h >> 16)) & 0xFFFFFF) / 0xFFFFFF


def noise(p, freq, seed):
    q = p * freq + 64
    i = np.floor(q).astype(np.int64)
    f = q - i
    f = f * f * (3 - 2 * f)
    out = 0
    for c in range(8):
        d = [(c >> k) & 1 for k in range(3)]
        w = 1
        for k in range(3):
            w = w * (f[..., k] if d[k] else 1 - f[..., k])
        out = out + w * lattice(i[..., 0] + d[0], i[..., 1] + d[1], i[..., 2] + d[2], seed)
    return out


def fbm(p, freq, octaves, seed):
    total, amp, norm = 0, 1.0, 0
    for o in range(octaves):
        total = total + noise(p, freq * 2.03 ** o, seed + o) * amp
        norm += amp
        amp *= 0.5
    return total / norm


def on_globe(x, y):
    """A point on the near side from its place on the disc (-1..1, y down)."""
    return np.array([x, y, math.sqrt(max(0.0, 1 - x * x - y * y))])


# Dark seas: x, y on the disc and angular radius. Our own map, not the real moon's.
SEAS = [(-0.42, -0.36, 0.40), (-0.05, -0.52, 0.26), (-0.60, 0.05, 0.30), (0.34, -0.22, 0.25), (0.56, 0.06, 0.20),
        (-0.24, 0.22, 0.24), (0.20, 0.10, 0.13), (0.66, -0.42, 0.12)]
# Young craters with bright rays: x, y, angular radius, ray length.
YOUNG = [(0.16, 0.62, 0.075, 0.85), (-0.30, -0.06, 0.045, 0.34), (0.50, -0.58, 0.040, 0.30), (-0.66, 0.42, 0.034, 0.24)]


def surface():
    """Colour, height and the globe's normals for one cell."""
    axis = (np.arange(N) + 0.5) / N * 2 - 1
    x, y = np.meshgrid(axis / (2 * RADIUS), axis / (2 * RADIUS))
    r = np.hypot(x, y)
    inside = np.minimum(r, 0.9999)
    k = np.where(r > 0, inside / np.maximum(r, 1e-6), 1)
    normal = np.stack([x * k, y * k, np.sqrt(1 - inside ** 2)], -1)

    warp = np.stack([fbm(normal, 3.2, 4, s) - 0.5 for s in (3, 13, 23)], -1)
    bent = normal + warp * 0.42
    bent /= np.linalg.norm(bent, axis=-1, keepdims=True)
    sea = np.zeros_like(r)
    for sx, sy, size in SEAS:
        ang = np.arccos(np.clip(bent @ on_globe(sx, sy), -1, 1))
        sea = np.maximum(sea, smooth(size * 1.22, size * 0.70, ang))
    mottled = fbm(normal, 9, 4, 41)
    sea_depth = sea * (0.72 + 0.5 * (mottled - 0.3))

    height = fbm(normal, 11, 5, 71) * 0.015 * (1 - sea * 0.8) - sea * 0.012
    bright = np.zeros_like(r)
    rng = np.random.default_rng(1221)
    craters = [(cx, cy, size, 1.0) for cx, cy, size, _ in YOUNG]
    while len(craters) < 420:
        cx, cy = rng.uniform(-0.97, 0.97, 2)
        if math.hypot(cx, cy) > 0.97:
            continue
        size = min(0.10, 0.011 * rng.random() ** -0.58)
        if any(math.hypot(cx - sx, cy - sy) < s * 0.85 for sx, sy, s in SEAS) and rng.random() < 0.8:
            continue    # lava filled most of the old craters in the seas
        craters.append((cx, cy, size, rng.uniform(0.35, 0.8)))
    for cx, cy, size, fresh in craters:
        d = np.arccos(np.clip(normal @ on_globe(cx, cy), -1, 1)) / size
        near = d < 2.2
        q = d[near]
        bowl = -np.clip(1 - (q / 0.92) ** 4, 0, 1) * 0.8
        rim = np.exp(-((q - 1) / 0.20) ** 2) + 0.25 * np.exp(-np.clip(q - 1, 0, None) * 2.4) * (q > 1)
        peak = 0.45 * np.exp(-(q / 0.17) ** 2) if size > 0.05 else 0
        height[near] += (bowl + rim + peak) * size * 0.115 * fresh
        bright[near] += np.exp(-((q - 1) / 0.24) ** 2) * 0.16 * fresh - (q < 0.85) * 0.05 * fresh

    rays = np.zeros_like(r)
    for i, (cx, cy, size, reach) in enumerate(YOUNG):
        c = on_globe(cx, cy)
        east = np.cross([0, 1, 0], c)
        east /= np.linalg.norm(east)
        north = np.cross(c, east)
        ang = np.arccos(np.clip(normal @ c, -1, 1))
        turn = np.arctan2(normal @ north, normal @ east)
        spokes = np.zeros_like(r)
        for _ in range(15):
            a, width, length = rng.uniform(-math.pi, math.pi), rng.uniform(0.03, 0.10), reach * rng.uniform(0.45, 1)
            off = np.abs((turn - a + math.pi) % (2 * math.pi) - math.pi)
            spokes = np.maximum(spokes, np.exp(-(off / width) ** 2) * np.clip(1 - ang / length, 0, 1) ** 0.8)
        apron = np.exp(-(ang / (size * 2.1)) ** 2) * 0.8
        rays = np.maximum(rays, np.maximum(spokes * (0.75 + 0.8 * (mottled - 0.4)), apron))

    tone = 0.90 + 0.26 * (fbm(normal, 5, 5, 91) - 0.35) + bright
    colour = HIGHLAND * tone[..., None]
    colour += (SEA * (0.82 + 0.4 * (mottled - 0.4))[..., None] - colour) * np.clip(sea_depth, 0, 0.92)[..., None]
    colour += (RAY - colour) * np.clip(rays * 0.85, 0, 1)[..., None]
    return colour, height, normal, r


def lit(phase, colour, height, normal, r):
    """One phase as light to add to the sky, 0..1."""
    turn = phase * math.pi / 4
    sun = np.array([-math.sin(turn), 0.10 * math.sin(turn), math.cos(turn)])    # waning is lit on the left, like vanilla
    sun /= np.linalg.norm(sun)
    px = 2 / N / (2 * RADIUS)
    gy, gx = np.gradient(height, px)
    bumped = normal - np.stack([gx, gy, np.zeros_like(gx)], -1) * 0.9
    bumped /= np.linalg.norm(bumped, axis=-1, keepdims=True)
    flat = normal @ sun
    slope = bumped @ sun
    # Moon dust throws light straight back, so the full moon hardly darkens to its edge; relief shows near the shadow line.
    light = np.clip(slope, 0, 1) ** 0.55 * smooth(-0.04, 0.10, flat)
    light *= 1 + np.clip(slope - flat, -0.5, 0.5) * 0.9
    disc = np.clip((1 - r) / (1.5 * px) + 0.5, 0, 1)
    limb = 0.86 + 0.14 * normal[..., 2] ** 0.6
    out = colour * (np.clip(light, 0, 1.15) * limb)[..., None]
    shine = (0.55 + 0.9 * colour.mean(-1)) * (0.7 + 0.5 * (1 - normal[..., 2]) ** 2)
    out = np.maximum(out, 0) + EARTHSHINE * (shine * (1 - np.clip(light * 2, 0, 1)))[..., None]
    out *= disc[..., None]

    # A soft halo that hugs the lit side and is gone before the edge of the cell.
    full = (1 + math.cos(turn)) / 2
    away = np.clip((r - 1) / (0.5 / RADIUS - 1), 0, 1)
    side = 1 if phase == 0 else smooth(-1.0, 1.0, (normal[..., 0] * sun[0]) / max(abs(sun[0]), 1e-6) + (2 * full - 1))
    halo = (1 - away) ** 4 * (0.12 + 0.42 * full) * side * (1 - disc)
    return np.clip(out + HALO * halo[..., None] * (phase != 4), 0, 1)


def main():
    parts = surface()
    sheet = Image.new("RGBA", (CELL * 4, CELL * 2))
    for phase in range(8):
        rgb = Image.fromarray((lit(phase, *parts) * 255 + 0.5).astype(np.uint8)).resize((CELL, CELL), Image.BOX)
        alpha = rgb.convert("L").point(lambda v: 255 if v else 0)
        rgb.putalpha(alpha)
        sheet.paste(rgb, (phase % 4 * CELL, phase // 4 * CELL))
    sheet.save(OUT, optimize=True)
    with open(OUT + ".mcmeta", "w", newline="\n") as f:    # smooth filtering: this is a globe, not pixel art
        f.write('{ "texture": { "blur": true, "clamp": true } }\n')
    if len(sys.argv) > 1:
        sky = np.full((CELL * 2, CELL * 4, 3), (8, 11, 22), np.uint16) + np.asarray(sheet.convert("RGB"), np.uint16)
        Image.fromarray(np.minimum(sky, 255).astype(np.uint8)).save(sys.argv[1])


if __name__ == "__main__":
    main()
