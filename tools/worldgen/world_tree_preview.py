"""Offline preview of the World Tree shape (worldgen/WorldTreeShape.java).

Compiles WorldTreeShape on its own (it has no Minecraft imports), voxelizes the capsules and renders a
front view, a top view and a view from the ground looking up, with simple depth shading. Run from the repo root:
    python tools/worldgen/world_tree_preview.py [seed ...] [--dead] [--out preview.png]
"""
import os, subprocess, sys, tempfile
import numpy as np
from PIL import Image

SRC = "src/main/java/com/projectzero/worldgen/WorldTreeShape.java"
# Rough block colors: living = jungle wood, dark oak in the grooves, azalea leaves;
# dead = basalt, blackstone in the grooves, amethyst at the tips.
COLORS = {"BARK": (150, 112, 74), "HEART": (72, 54, 36), "ROOT": (140, 104, 68),
          "LIMB": (158, 118, 80), "TWIG": (166, 126, 86), "LEAF": (96, 140, 60), "CRYSTAL": (170, 120, 220)}
DEAD_COLORS = {"BARK": (98, 98, 104), "HEART": (40, 36, 42), "ROOT": (90, 90, 96),
               "LIMB": (104, 104, 110), "TWIG": (112, 112, 118)}
KIND = {k: i + 1 for i, k in enumerate(COLORS)}
PAL = np.array([(150, 190, 235)] + list(COLORS.values()), dtype=np.float32)


def segments(seed, kind, base_y=80):
    tmp = tempfile.mkdtemp()
    subprocess.run(["javac", "-d", tmp, SRC], check=True)
    out = subprocess.run(["java", "-cp", tmp, "com.projectzero.worldgen.WorldTreeShape", str(seed), str(base_y), kind],
                         check=True, capture_output=True, text=True).stdout
    rows = [l.split(",") for l in out.strip().splitlines()]
    return [(list(map(float, r[:8])), r[8]) for r in rows]


def voxelize(segs, base_y):
    R, lo, hi = 116, base_y - 32, 376
    grid = np.zeros((2 * R + 1, hi - lo + 1, 2 * R + 1), dtype=np.uint8)
    for (ax, ay, az, bx, by, bz, r0, r1), part in segs:
        rm = max(r0, r1)
        x0, x1 = int(np.floor(min(ax, bx) - rm)), int(np.ceil(max(ax, bx) + rm))
        y0, y1 = int(np.floor(min(ay, by) - rm)), int(np.ceil(max(ay, by) + rm))
        z0, z1 = int(np.floor(min(az, bz) - rm)), int(np.ceil(max(az, bz) + rm))
        x0, x1 = max(x0, -R), min(x1, R); z0, z1 = max(z0, -R), min(z1, R); y0, y1 = max(y0, lo), min(y1, hi)
        if x0 > x1 or y0 > y1 or z0 > z1:
            continue
        if part in ("LEAF", "CRYSTAL"):
            r = r0 + (1.5 if part == "CRYSTAL" else 0)
            X, Y, Z = np.meshgrid(np.arange(x0, x1 + 1) + .5, np.arange(y0, y1 + 1) + .5, np.arange(z0, z1 + 1) + .5, indexing="ij")
            m = (X - ax) ** 2 + ((Y - ay) / 0.7) ** 2 + (Z - az) ** 2 <= r * r
            sub = grid[x0 + R:x1 + R + 1, y0 - lo:y1 - lo + 1, z0 + R:z1 + R + 1]
            sub[m & (sub == 0)] = KIND[part]
            continue
        X, Y, Z = np.meshgrid(np.arange(x0, x1 + 1) + .5, np.arange(y0, y1 + 1) + .5, np.arange(z0, z1 + 1) + .5, indexing="ij")
        d = np.array([bx - ax, by - ay, bz - az]); l2 = d @ d
        qx, qy, qz = X - ax, Y - ay, Z - az
        t = np.clip((qx * d[0] + qy * d[1] + qz * d[2]) / l2, 0, 1) if l2 else np.zeros_like(X)
        ex, ey, ez = qx - d[0] * t, qy - d[1] * t, qz - d[2] * t
        rr = r0 + (r1 - r0) * t
        m = ex * ex + ey * ey + ez * ez <= rr * rr
        sub = grid[x0 + R:x1 + R + 1, y0 - lo:y1 - lo + 1, z0 + R:z1 + R + 1]
        sub[m & (sub == 0)] = KIND[part]
    return grid, lo


def render(grid, axis, pal, up=False):
    """Front view (axis=2, looking along +z), top view (axis=1, looking down) or, with up, the view
    from the ground looking straight up (how much sky the canopy hides)."""
    g = grid if axis == 2 or up else np.flip(grid, 1)
    filled = g > 0
    first = np.argmax(filled, axis=axis)
    any_ = filled.any(axis=axis)
    kind = np.take_along_axis(g, np.expand_dims(first, axis), axis).squeeze(axis)
    depth = first.astype(np.float32)
    depth[~any_] = depth[any_].max() if any_.any() else 0
    gx, gy = np.gradient(depth)
    light = np.clip(0.78 - 0.16 * gx + 0.10 * gy, 0.35, 1.05)   # light from the upper left
    fog = 1.0 - 0.35 * (depth / g.shape[axis])
    rgb = pal[kind] * (light * fog)[..., None]
    rgb[~any_] = pal[0]
    img = rgb.transpose(1, 0, 2) if axis == 2 else rgb.transpose(1, 0, 2)
    if axis == 2:
        img = img[::-1]   # y up
    return Image.fromarray(img.clip(0, 255).astype(np.uint8))


def main():
    args = [a for a in sys.argv[1:] if not a.startswith("--")]
    out = sys.argv[sys.argv.index("--out") + 1] if "--out" in sys.argv else "world_tree_preview.png"
    kind = "dead" if "--dead" in sys.argv else "living"
    seeds = [int(a) for a in args if a != out] or [42]
    pal = PAL.copy()
    if kind == "dead":
        pal = np.array([(205, 180, 215)] + [DEAD_COLORS.get(k, c) for k, c in COLORS.items()], dtype=np.float32)
    tiles = []
    for seed in seeds:
        segs = segments(seed, kind)
        grid, lo = voxelize(segs, 80)
        print(f"{kind} seed {seed}: {len(segs)} shapes, {int((grid > 0).sum())} blocks")
        # Sky hidden by the canopy, seen from the ground within 90 blocks of the trunk (above the trunk split).
        R = grid.shape[0] // 2
        xs, zs = np.meshgrid(np.arange(-R, R + 1), np.arange(-R, R + 1), indexing="ij")
        disk = xs ** 2 + zs ** 2 <= 90 ** 2
        canopy = (grid[:, 150 - lo:, :] > 0).any(axis=1)
        print(f"  sky covered from below (r<=90): {100 * canopy[disk].mean():.0f}%")
        front, top, below = render(grid, 2, pal), render(grid, 1, pal), render(grid, 1, pal, up=True)
        tile = Image.new("RGB", (front.width + top.width + below.width + 16, max(front.height, top.height)), (30, 30, 36))
        tile.paste(front, (0, 0)); tile.paste(top, (front.width + 8, 0)); tile.paste(below, (front.width + top.width + 16, 0))
        tiles.append(tile)
    sheet = Image.new("RGB", (max(t.width for t in tiles), sum(t.height + 8 for t in tiles)), (30, 30, 36))
    y = 0
    for t in tiles:
        sheet.paste(t, (0, y)); y += t.height + 8
    sheet = sheet.resize((sheet.width * 2, sheet.height * 2), Image.NEAREST)
    sheet.save(out)
    print("wrote", out)


if __name__ == "__main__":
    main()
