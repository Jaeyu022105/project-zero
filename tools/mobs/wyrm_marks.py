"""Markings that make one wyrm differ from the next (DESIGN-DOCUMENT §40): stripes, dapples and a dark mantle.

Run from the repo root:  python3 tools/mobs/wyrm_marks.py [--preview DIR]

Reads the finished textures/entity/wyrm/<kind>.png (run wyrms.py first if a model changed) and writes
<kind>_marks_<0..2>.png: only the marked texels, in a shade of the hide under them. WyrmMarksLayer draws one of them over
the hide; WyrmGenes picks which from the animal's own id. Marks are placed by where a texel sits on the creature, so they
run on across body parts.
"""
from __future__ import annotations

import math
import sys
from multiprocessing import Pool
from pathlib import Path

import numpy as np
from PIL import Image

sys.path.insert(0, str(Path(__file__).parent))
import wyrms as W  # noqa: E402

# (shade of the hide for the marks, shade for the wing skin)
SHADES = {
    "gloomhollow_wyvern": ((1.55, 1.40, 1.75), (1.3, 1.2, 1.5)),
    "reedmire_wyvern": ((0.50, 0.48, 0.42), (0.7, 0.65, 0.5)),
    "rimecrest_wyvern": ((0.50, 0.62, 0.80), (0.6, 0.72, 0.9)),
    "cragback_drake": ((0.48, 0.44, 0.42), (0.6, 0.55, 0.5)),
    "cinderhorn_drake": ((2.1, 1.35, 0.95), (1.7, 1.1, 0.8)),
    "hailwing_drake": ((0.45, 0.50, 0.60), (0.6, 0.66, 0.78)),
    "suncowl_drake": ((0.52, 0.42, 0.36), (0.7, 0.5, 0.45)),
    "bellmane_drake": ((1.35, 1.25, 0.85), (0.8, 0.6, 0.5)),
    "skerryfin_drake": ((1.7, 1.75, 1.7), (1.4, 1.5, 1.5)),
    "kilnheart_drake": ((0.50, 0.46, 0.46), (0.6, 0.5, 0.5)),
}


def spot(p, size, seed):
    """0 at the middle of a dapple, 1 and more outside; one dapple per cell, moved about inside it."""
    q = p / size
    c = np.floor(q)
    best = 9.0
    for dx in (-1, 0, 1):
        for dy in (-1, 0, 1):
            for dz in (-1, 0, 1):
                k = c + (dx, dy, dz)
                ix, iy, iz = (int(v) + seed * 31 for v in k)
                o = np.array([W._hash(ix, iy, iz), W._hash(iy + 7, iz, ix), W._hash(iz, ix + 13, iy)])
                r = 0.28 + 0.30 * W._hash(ix + 3, iy + 5, iz + 9)
                best = min(best, float(np.linalg.norm(q - k - o)) / r)
    return best


def marked(style, wp, down, hgt, seed):
    n = W.fbm(wp, 0.16, seed)
    if style == 0:      # stripes: bands round the body that break up toward the belly
        band = math.sin(wp[2] * 0.62 + 3.2 * n + abs(wp[0]) * 0.10)
        return band > 0.42 + 0.9 * max(0.0, hgt - 0.45)
    if style == 1:      # dapples: spots of many sizes on back and flanks
        return down > -0.5 and spot(wp * (1.0, 1.0, 0.8), 5.2, seed) < 1.0
    # mantle: one dark cape over the back with a ragged edge
    return hgt + 0.55 * (n - 0.5) < 0.40


def make(job):
    i, kid, prev = job
    c = W.KINDS[kid]
    tw, th = c.get("tex", (W.TEX_W, W.TEX_H))
    root, _ = W.build_winged(c)
    W.ground_shift(root, c)
    W.pack(root, tw, th)
    hide = np.asarray(Image.open(W.TEXDIR / f"{kid}.png").convert("RGBA")).astype(float)
    out = [np.zeros((th, tw, 4), np.uint8) for _ in range(3)]
    tr = W.world_transforms(root, {})
    ys = [W.point(tr, p.name, (b.x + b.w / 2, b.y, b.z))[1] for p in root.walk() if p.name in tr
          and p.name.startswith(("body", "hips", "neck", "tail")) for b in p.boxes]
    ytop, ybot = min(ys), max(ys) + 6
    body, wing = (np.array(s) for s in SHADES[kid])
    for part in root.walk():
        if part.name not in tr:
            continue
        R, t0 = tr[part.name]
        for b in part.boxes:
            skin = b.mat.startswith("membrane")
            if not (skin or b.mat in ("hide", "bone", "scale", "plate", "horn2")):
                continue
            geo = W.face_geometry(b)
            for fname, (u0, v0, u1, v1) in W.face_regions(b).items():
                o, du, dv, nn = (np.array(v, float) for v in geo[fname])
                down = -(R @ nn)[1]
                x0, y0 = int(math.floor(u0)), int(math.floor(v0))
                x1, y1 = max(x0 + 1, int(math.ceil(u1))), max(y0 + 1, int(math.ceil(v1)))
                for y in range(max(0, y0), min(th, y1)):
                    for x in range(max(0, x0), min(tw, x1)):
                        if hide[y, x, 3] < 20:
                            continue
                        a = (x + 0.5 - u0) / max(1e-6, u1 - u0)
                        cc = (y + 0.5 - v0) / max(1e-6, v1 - v0)
                        wp = R @ (o + (1 - a if b.mirror else a) * du + cc * dv) + t0
                        hgt = (wp[1] - ytop) / max(1.0, ybot - ytop)
                        for s in range(3):
                            if skin and s == 2:
                                continue
                            if skin:     # on the wing skin: bars or spots across the span
                                on = math.sin(abs(wp[0]) * 0.34 + 2.4 * W.fbm(wp, 0.1, i)) > 0.62 if s == 0 \
                                    else spot(wp, 9.0, i) < 0.8
                            else:
                                on = marked(s, wp, down, hgt, i)
                            if on:
                                rgb = np.clip(hide[y, x, :3] * (wing if skin else body), 0, 255)
                                out[s][y, x] = (*rgb.astype(np.uint8), 255)
    for s in range(3):
        Image.fromarray(out[s]).save(W.TEXDIR / f"{kid}_marks_{s}.png")
    print(kid, [int((o[..., 3] > 0).sum()) for o in out], flush=True)
    if prev:
        prev.mkdir(parents=True, exist_ok=True)
        sheet = Image.new("RGB", (1200, 900))
        for s in range(4):
            tex = Image.fromarray(hide.astype(np.uint8))
            if s:
                m = Image.fromarray(out[s - 1])
                tex.paste(m, (0, 0), m)
            sheet.paste(W.render(root, tex, {}, view=(50, 25), size=(600, 450), scale=4.2,
                                 center=np.array([0, 12, 0], float)), ((s % 2) * 600, (s // 2) * 450))
        sheet.save(prev / f"{kid}_marks.png")


def main():
    prev = Path(sys.argv[sys.argv.index("--preview") + 1]) if "--preview" in sys.argv else None
    with Pool() as pool:
        pool.map(make, [(i, kid, prev) for i, kid in enumerate(W.KINDS)], chunksize=1)


if __name__ == "__main__":
    main()
