"""Render previews of the red gate forest edge from the real generator code.

Compiles src/main/java/com/projectzero/gates/red/world/RedForestEdge.java (plain Java) with
tools/red_gate/ForestDump.java, dumps the blocks around the south edge of a radius-500 world
(water line y=64, origin 0,0) and ray-casts them with flat per-block colours and the same
edge-mist numbers the client uses (RedGateSkyEffects). Grass and ferns are left out.

Run from the repo root:  python tools/red_gate/preview.py OUT_DIR [SEED]
Needs javac/java on PATH, numpy and Pillow.
"""
import subprocess
import sys
import tempfile
from pathlib import Path

import numpy as np
from PIL import Image

HERE = Path(__file__).resolve().parent
SRC = Path("src/main/java/com/projectzero/gates/red/world/RedForestEdge.java")
R = 500
BOX = (-90, 395, 90, 590)  # minX, minZ, maxX, maxZ
Y0, Y1 = 57, 125

COLORS = {
    'g': (88, 140, 70), 'p': (92, 66, 38), 'm': (76, 112, 44), 'c': (110, 82, 60), 'r': (120, 90, 64),
    'd': (120, 86, 58), 'a': (214, 206, 160), 'w': (40, 150, 170),
    'T': (62, 46, 30), 'U': (110, 48, 40), 'K': (70, 54, 36), 'x': (66, 50, 32), 'z': (66, 50, 32),
    'A': (46, 104, 52), 'B': (82, 118, 44), 'F': (150, 110, 150),
    'o': (80, 118, 46), 'y': (86, 124, 48), 'Y': (120, 120, 90),
    'h': (70, 110, 40), 'H': (70, 110, 40), 'G': (240, 170, 70),
}
SKIP = set('ft')
FOG = np.array([0.46, 0.78, 0.86]) * 255
BARRIER_R = R


def dump(seed):
    tmp = Path(tempfile.mkdtemp())
    subprocess.run(["javac", "-d", str(tmp), str(SRC), str(HERE / "ForestDump.java")], check=True,
                   stderr=subprocess.DEVNULL)
    out = subprocess.run(["java", "-cp", str(tmp), "ForestDump", str(R), *map(str, BOX), str(seed)],
                         check=True, capture_output=True, text=True).stdout
    nx, nz, ny = BOX[2] - BOX[0] + 1, BOX[3] - BOX[1] + 1, Y1 - Y0 + 1
    grid = np.zeros((nx, ny, nz), dtype=np.uint8)
    keys = sorted(COLORS)
    idx = {k: i + 1 for i, k in enumerate(keys)}
    for line in out.splitlines():
        x, y, z, c = line.split()
        if c in SKIP:
            continue
        x, y, z = int(x) - BOX[0], int(y) - Y0, int(z) - BOX[1]
        if 0 <= y < ny:
            grid[x, y, z] = idx[c]
    # below-ground stone / dirt fill so the cut sides look solid
    pal = np.zeros((len(keys) + 1, 3))
    for k, i in idx.items():
        pal[i] = COLORS[k]
    return grid, pal, idx


def render(grid, pal, idx, cam, yaw, pitch, w, h, fov, mist, path):
    nx, ny, nz = grid.shape
    origin = np.array([cam[0] - BOX[0], cam[1] - Y0, cam[2] - BOX[1]], dtype=np.float64)
    aspect = w / h
    t = np.tan(np.radians(fov) / 2)
    px, py = np.meshgrid((np.arange(w) + 0.5) / w * 2 - 1, 1 - (np.arange(h) + 0.5) / h * 2)
    d = np.stack([px * t * aspect, py * t, np.ones_like(px)], -1).reshape(-1, 3)
    cy, sy, cp, sp = np.cos(yaw), np.sin(yaw), np.cos(pitch), np.sin(pitch)
    d = d @ np.array([[1, 0, 0], [0, cp, sp], [0, -sp, cp]])
    d = d @ np.array([[cy, 0, -sy], [0, 1, 0], [sy, 0, cy]])
    d /= np.linalg.norm(d, axis=1, keepdims=True)
    n = d.shape[0]
    pos = np.floor(origin).astype(np.int64) * np.ones((n, 3), dtype=np.int64)
    step = np.where(d > 0, 1, -1)
    inv = 1.0 / np.where(np.abs(d) < 1e-9, 1e-9, d)
    nxt = np.where(d > 0, pos + 1 - origin, origin - pos) * np.abs(inv)
    delta = np.abs(inv)
    hit = np.zeros(n, dtype=np.int64)
    face = np.zeros(n, dtype=np.int64)
    dist = np.zeros(n)
    alive = np.ones(n, dtype=bool)
    dims = np.array(grid.shape)
    for _ in range(700):
        a = np.nonzero(alive)[0]
        if a.size == 0:
            break
        ax = np.argmin(nxt[a], axis=1)
        dist[a] = nxt[a, ax]
        pos[a, ax] += step[a, ax]
        nxt[a, ax] += delta[a, ax]
        p = pos[a]
        inside = np.all((p >= 0) & (p < dims), axis=1)
        out = a[~inside & ((p[:, 1] >= dims[1]) | (p[:, 1] < 0) | (dist[a] > 400))]
        alive[out] = False
        ai, pi = a[inside], p[inside]
        v = grid[pi[:, 0], pi[:, 1], pi[:, 2]]
        got = v > 0
        hit[ai[got]] = v[got]
        face[ai[got]] = ax[inside][got]
        alive[ai[got]] = False
    col = pal[hit]
    shade = np.where(face == 1, np.where(d[:, 1] < 0, 1.0, 0.55), np.where(face == 0, 0.8, 0.68))
    rnd = (np.sin(pos[:, 0] * 12.9898 + pos[:, 1] * 78.233 + pos[:, 2] * 37.719) * 43758.5453) % 1
    col = col * shade[:, None] * (0.9 + 0.2 * rnd[:, None])
    # depth darkening under the canopy: blocks lower than y=75 and deep in the forest are dimmer
    world_z = pos[:, 2] + BOX[1]
    world_x = pos[:, 0] + BOX[0]
    rr = np.hypot(world_x, world_z)
    gloom = np.clip((rr - (R - 20)) / 70, 0, 1) * np.clip((80 - (pos[:, 1] + Y0)) / 16, 0, 1)
    col *= (1 - 0.45 * gloom)[:, None]
    near, far = mist
    f = np.clip((dist - near) / (far - near), 0, 1)
    sky = FOG * (0.92 + 0.08 * (d[:, 1:2] > 0))
    col = np.where(hit[:, None] > 0, col * (1 - f[:, None]) + FOG * f[:, None], sky)
    img = col.reshape(h, w, 3).clip(0, 255).astype(np.uint8)
    Image.fromarray(img).resize((w * 2, h * 2), Image.NEAREST).save(path)


def mist_at(dist_from_center, render=192.0):
    start = R - 110.0
    k = min(max((dist_from_center - start) / 110.0, 0), 1)
    k = k * k * (3 - 2 * k)
    return (min(render * 0.9, 6 + (render * 0.9 - 6) * (1 - k)), render + (52 - render) * k)


def main():
    out = Path(sys.argv[1])
    out.mkdir(parents=True, exist_ok=True)
    seed = int(sys.argv[2]) if len(sys.argv) > 2 else 42
    grid, pal, idx = dump(seed)
    # 1. From the beach/harbour, looking out at the forest edge
    render(grid, pal, idx, (0.5, 66.6, 452.5), 0.0, np.radians(6), 480, 270, 75, mist_at(452), out / "forest_edge_beach.png")
    # 2. Standing at the barrier under the trees
    render(grid, pal, idx, (6.5, 69.8, 494.0), np.radians(20), np.radians(4), 480, 270, 75, mist_at(494), out / "forest_edge_at_barrier.png")
    # 3. Same beach view without mist, to show how deep the forest really is
    render(grid, pal, idx, (0.5, 66.6, 452.5), 0.0, np.radians(6), 480, 270, 75, (300, 400), out / "forest_edge_beach_no_mist.png")
    # 4. Aerial, looking down the shoreline
    render(grid, pal, idx, (-60.5, 100.5, 430.5), np.radians(35), np.radians(28), 480, 270, 70, (160, 330), out / "forest_edge_aerial.png")
    print("wrote", out)


if __name__ == "__main__":
    main()
