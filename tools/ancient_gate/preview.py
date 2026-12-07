"""Render preview sheets of ancient gate ruins from the real layout code.

Compiles and runs src/main/java/com/projectzero/gates/AncientGatePlan.java (plain Java, no
Minecraft) through tools/ancient_gate/PlanDump.java, then draws the result as quarter-block voxels.
Ring pieces, rune channels and weathering come from the generated models and our textures; vanilla
blocks (stone bricks, grass...) are flat approximations because their textures aren't in the repo.
Biome dressing (moss carpets, vines, snow layers) is not drawn.

Run from the repo root:
    python tools/ancient_gate/preview.py out.png [SIZE:LAYOUT:MATERIAL:RANK:SEED ...]
e.g. python tools/ancient_gate/preview.py out.png MEDIUM:STEPPED_DAIS:stone:E:3
Needs javac/java on PATH, numpy and Pillow.
"""
import json
import math
import os
import random
import subprocess
import sys
import tempfile
from pathlib import Path

import numpy as np
from PIL import Image, ImageDraw, ImageFont

HERE = Path(__file__).resolve().parent
sys.path.insert(0, str(HERE))
from ring import ring, SIZES  # noqa: E402

ASSETS = Path("src/main/resources/assets/projectzero")
SIZE_INDEX = {"SMALL": 0, "MEDIUM": 1, "LARGE": 2}
RANK = {"E": (76, 168, 255), "D": (85, 224, 117), "C": (255, 224, 77), "B": (255, 154, 60),
        "A": (192, 96, 255), "S": (255, 69, 69)}
S = 4  # sub-voxels per block

# Flat stand-ins for the vanilla blocks each palette uses (AncientGate.palette).
PALETTES = {
    "stone": dict(main=(122, 121, 122), alt=(104, 103, 104), accent=(140, 139, 140), foundation=(110, 109, 110),
                  soil=(96, 140, 62), subsoil=(122, 88, 60), land=(96, 140, 62), weather="moss"),
    "mossy": dict(main=(104, 116, 96), alt=(104, 103, 104), accent=(140, 139, 140), foundation=(96, 108, 88),
                  soil=(78, 124, 52), subsoil=(122, 88, 60), land=(78, 124, 52), weather="moss"),
    "sandstone": dict(main=(204, 186, 132), alt=(214, 198, 146), accent=(190, 170, 116), foundation=(198, 180, 128),
                      soil=(232, 222, 176), subsoil=(206, 192, 140), land=(232, 222, 176), weather="dry"),
    "deepslate": dict(main=(72, 72, 78), alt=(62, 62, 68), accent=(56, 56, 62), foundation=(80, 80, 84),
                      soil=(236, 242, 248), subsoil=(122, 88, 60), land=(236, 242, 248), weather="frost"),
}
MAT_KEY = {"stone": "stone", "mossy": "mossy", "sandstone": "sandstone", "deepslate": "deepslate"}


def compile_plan(out):
    src = ["src/main/java/com/projectzero/gates/AncientGatePlan.java", str(HERE / "PlanDump.java")]
    subprocess.run(["javac", "-d", out, *src], check=True, stderr=subprocess.DEVNULL)


def terrain(seed, cu):
    rng = random.Random(seed)
    knots = {(i, j): rng.random() for i in range(-6, 8) for j in range(-6, 8)}

    def g(u, n):
        x, z = (u - cu) / 6.0, n / 6.0
        i, j = math.floor(x), math.floor(z)
        tx, tz = x - i, z - j
        a, b = knots[(i, j)], knots[(i + 1, j)]
        c, d = knots[(i, j + 1)], knots[(i + 1, j + 1)]
        v = (a + (b - a) * tx) * (1 - tz) + (c + (d - c) * tx) * tz
        return int(round((v - 0.5) * 3))
    return g


def run_plan(classes, size, layout, seed, g, cu):
    pw, ph = SIZES[size]
    cells = ring(pw, ph)
    lines = [f"{pw} {ph} {SIZE_INDEX[size]} {layout} {seed}",
             " ".join(f"{u},{h},{1 if k else 0}" for u, h, m, k in cells)]
    g0 = g(cu, 0)
    for u in range(cu - 18, cu + 19):
        for n in range(-18, 19):
            lines.append(f"{u} {n} {g(u, n) - g0}")
    out = subprocess.run(["java", "-cp", classes, "PlanDump"], input="\n".join(lines) + "\n",
                         capture_output=True, text=True, check=True).stdout.splitlines()
    lift = int(out[0].split()[1])
    chosen = out[1].split()[1]
    broken = {int(l.split()[1]) for l in out if l.startswith("broken")}
    blocks = []
    for l in out:
        if l.startswith("b "):
            _, u, h, n, role, d, dark = l.split()
            blocks.append((int(u), int(h), int(n), role, int(d), dark == "1"))
    return lift, chosen, broken, blocks, cells, g0


def tex(name):
    p = ASSETS / "textures/block" / f"{name}.png"
    return np.array(Image.open(p).convert("RGBA").crop((0, 0, 16, 16)), dtype=np.float32)


def patch(t, i, j):
    """Average color/alpha of the 4x4 texture patch at sub-cell (i, j) (j counted from the bottom)."""
    y0 = 16 - (j + 1) * 4
    p = t[y0:y0 + 4, i * 4:i * 4 + 4]
    a = p[..., 3:4] / 255.0
    cov = float(a.mean())
    rgb = (p[..., :3] * a).sum(axis=(0, 1)) / max(a.sum(), 1e-6)
    return rgb, cov


class Scene:
    def __init__(self, w, h, d):
        self.occ = np.zeros((w, h, d), bool)
        self.col = np.zeros((w, h, d, 3), np.float32)
        self.glow = {}       # (x, y, z, face) -> rgb, drawn unshaded
        self.tint = {}       # (x, y, z, face) -> rgb override

    def box(self, x0, y0, z0, x1, y1, z1, rgb, jitter=6, rng=None):
        x0, y0, z0 = max(0, x0), max(0, y0), max(0, z0)
        if x1 <= x0 or y1 <= y0 or z1 <= z0:
            return
        self.occ[x0:x1, y0:y1, z0:z1] = True
        c = np.array(rgb, np.float32)
        noise = (np.random.default_rng(hash((x0, y0, z0)) & 0xFFFF).random((x1 - x0, y1 - y0, z1 - z0, 1)) - 0.5) * jitter * 2
        self.col[x0:x1, y0:y1, z0:z1] = np.clip(c + noise, 0, 255)


def build_scene(spec, classes):
    size, layout, mat, rank, seed = spec
    pw, ph = SIZES[size]
    cu = pw // 2
    g = terrain(seed * 7 + 1, cu)
    lift, chosen, broken, blocks, cells, g0 = run_plan(classes, size, layout, seed, g, cu)
    pal = PALETTES[mat]
    rgb_rank = RANK[rank]
    rng = random.Random(seed)

    U0, U1 = cu - 17, cu + 18
    N0, N1 = -17, 18
    Ymin = -6
    top = max(c[1] for c in cells) + lift + 10
    W, H, D = (U1 - U0) * S, (top - Ymin) * S, (N1 - N0) * S
    sc = Scene(W, H, D)

    def land(u, n):
        return g(u, n) - g0          # top solid block, land coordinates (0 under the gate)

    def world_y(h):
        return h + 1 + lift          # plan h -> land coordinates

    def full(u, y, n, rgb):
        x, yy, z = (u - U0) * S, (y - Ymin) * S, (n - N0) * S
        if 0 <= x < W and 0 <= yy < H and 0 <= z < D:
            sc.box(x, yy, z, x + S, yy + S, z + S, rgb)

    def part(u, y, n, a, b, rgb):
        x, yy, z = (u - U0) * S, (y - Ymin) * S, (n - N0) * S
        sc.box(x + a[0], yy + a[1], z + a[2], x + b[0], yy + b[1], z + b[2], rgb)

    # Land.
    for u in range(U0, U1):
        for n in range(N0, N1):
            t = land(u, n)
            for y in range(Ymin, t + 1):
                full(u, y, n, pal["land"] if y == t else pal["subsoil"] if y > t - 3 else (118, 118, 118))

    role_rgb = {"MAIN": pal["main"], "ALT": pal["alt"], "ACCENT": pal["accent"], "FOUNDATION": pal["foundation"],
                "WALL": pal["main"], "SLAB": pal["main"], "STAIRS": pal["main"], "SOIL": pal["soil"],
                "SUBSOIL": pal["subsoil"]}
    stone_rgb = pal["main"]
    dirs = {0: (1, 0), 1: (-1, 0), 2: (0, 1), 3: (0, -1)}
    for u, h, n, role, d, dark in sorted(blocks, key=lambda b: b[1]):
        y = world_y(h)
        if role in ("FILL", "FILL_SOIL"):
            for yy in range(y, Ymin, -1):
                if yy <= land(u, n):
                    break
                full(u, yy, n, pal["foundation"] if role == "FILL" else pal["subsoil"])
            continue
        rgb = role_rgb.get(role, stone_rgb)
        if role in ("MAIN", "ALT", "ACCENT", "FOUNDATION", "SOIL", "SUBSOIL"):
            full(u, y, n, rgb)
        elif role == "SLAB":
            part(u, y, n, (0, 0, 0), (4, 2, 4), rgb)
        elif role == "WALL":
            part(u, y, n, (1, 0, 1), (3, 4, 3), rgb)
        elif role == "STAIRS":
            part(u, y, n, (0, 0, 0), (4, 2, 4), rgb)
            du, dn = dirs[d]
            a = (2 if du > 0 else 0, 2, 2 if dn > 0 else 0)
            b = (2 if du < 0 else 4, 4, 2 if dn < 0 else 4)
            part(u, y, n, a, b, rgb)
        elif role == "RUBBLE":
            part(u, y, n, (0, 0, 1), (3, 2, 3), stone_rgb)
            part(u, y, n, (1, 2, 1), (3, 3, 3), stone_rgb)
        elif role in ("PLATE_HIGH", "PLATE_LOW", "SEAL"):
            part(u, y, n, (0, 0, 0), (4, 1, 4), pal["alt"] if dark else stone_rgb)
            if role == "SEAL":
                x, yy, z = (u - U0) * S, (y - Ymin) * S, (n - N0) * S
                t = tex("ancient_seal")
                for i in range(4):
                    for j in range(4):
                        c, cov = patch(t, i, 3 - j)
                        if cov > 0.15:
                            sc.glow[(x + i, yy, z + j, "up")] = tuple(np.array(rgb_rank) * (0.6 + 0.4 * cov))

    # The ring, from the generated models: stone, rune channels, weathering.
    base_y = world_y(0)
    wtex = tex(f"ancient_weather_{pal['weather']}")
    for idx, (u, h, m, key) in enumerate(cells):
        if idx in broken:
            continue
        name = ("k_" if key else "m_") + format(m, "04x")
        model = json.loads((ASSETS / f"models/block/ancient_gate_stone/{name}_{MAT_KEY[mat]}_lit.json").read_text())
        runes = model["textures"].get("runes")
        rt = tex(runes.split("/")[-1]) if runes else None
        st = model["textures"]["stone"]
        srgb = pal["alt"] if "cracked" in st or st.endswith("/sandstone") else \
            (104, 116, 96) if "mossy" in st else pal["accent"] if "chiseled" in st else pal["main"]
        x0, y0 = (u - U0) * S, (base_y + h - Ymin) * S
        z0 = (0 - N0) * S
        for j in range(4):
            for i in range(4):
                if not (m >> (j * 4 + i)) & 1:
                    continue
                x, yy = x0 + i, y0 + j
                sc.box(x, yy, z0 + 1, x + 1, yy + 1, z0 + 3, srgb, jitter=4)
                wc, wcov = patch(wtex, i, j)
                if wcov > 0.05:
                    for z in (z0 + 1, z0 + 2):
                        sc.col[x, yy, z] = sc.col[x, yy, z] * (1 - wcov * 0.8) + wc * wcov * 0.8
                if rt is not None:
                    c, cov = patch(rt, i, j)
                    if cov > 0.12:
                        glow = tuple(np.array(rgb_rank) * min(1.0, 0.55 + cov))
                        sc.glow[(x, yy, z0 + 1, "north")] = glow
                        sc.glow[(x, yy, z0 + 2, "south")] = glow

    # The rift: a thin dark disc with a rank-colored rim, standing on the plinth (GateRiftRenderer).
    R = max(pw, ph) * 0.62 + 0.35
    cxs, cys = (0 - U0) * S + pw / 2 * S, (base_y - Ymin) * S + ph / 2 * S
    z = (0 - N0) * S + 2
    for x in range(int(cxs - R * S) - 1, int(cxs + R * S) + 2):
        for y in range(int(cys - R * S) - 1, int(cys + R * S) + 2):
            d = math.hypot(x + 0.5 - cxs, y + 0.5 - cys) / S
            # Ancient gates: the dark face reaches under the stones (GateRiftRenderer), and the
            # glowing lip only shows where ring sections have fallen.
            if d < R * 1.08 and 0 <= y < H and not sc.occ[x, y, z]:
                sc.box(x, y, z, x + 1, y + 1, z + 1, (12, 12, 24), jitter=2)
                for f in FACES:
                    sc.glow[(x, y, z, f)] = (12, 12, 24) if d < R * 0.97 else rgb_rank
    return sc, dict(U0=U0, N0=N0, Ymin=Ymin, cu=cu, base_y=base_y, pw=pw, ph=ph, rank=rgb_rank,
                    lift=lift, layout=chosen, size=size)


FACES = {  # name: (normal, corner offsets)
    "up": ((0, 1, 0), [(0, 1, 0), (1, 1, 0), (1, 1, 1), (0, 1, 1)]),
    "north": ((0, 0, -1), [(0, 0, 0), (1, 0, 0), (1, 1, 0), (0, 1, 0)]),
    "south": ((0, 0, 1), [(0, 0, 1), (1, 0, 1), (1, 1, 1), (0, 1, 1)]),
    "east": ((1, 0, 0), [(1, 0, 0), (1, 0, 1), (1, 1, 1), (1, 1, 0)]),
    "west": ((-1, 0, 0), [(0, 0, 0), (0, 0, 1), (0, 1, 1), (0, 1, 0)]),
}
SHADE = {"up": 1.0, "north": 0.62, "south": 0.82, "east": 0.72, "west": 0.55}


def render(sc, meta, yaw=35, pitch=30, size=(1000, 760), bg=(150, 182, 214)):
    occ = sc.occ
    W, H, D = occ.shape
    ya, pa = math.radians(yaw), math.radians(pitch)
    v = np.array([math.cos(pa) * math.sin(ya), math.sin(pa), math.cos(pa) * math.cos(ya)])   # toward camera
    right = np.array([math.cos(ya), 0.0, -math.sin(ya)])
    up = np.cross(v, right)

    img = Image.new("RGB", size, bg)
    dr = ImageDraw.Draw(img)
    polys = []
    pad = np.pad(occ, 1)
    for name, (nrm, corners) in FACES.items():
        if np.dot(nrm, v) <= 1e-6:
            continue   # facing away
        nx, ny, nz = nrm
        neigh = pad[1 + nx:1 + nx + W, 1 + ny:1 + ny + H, 1 + nz:1 + nz + D]
        idx = np.argwhere(occ & ~neigh)
        if len(idx) == 0:
            continue
        cols = sc.col[idx[:, 0], idx[:, 1], idx[:, 2]] * SHADE[name]
        pts = idx[:, None, :].astype(np.float64) + np.array(corners, np.float64)[None]
        sx = pts @ right
        sy = -(pts @ up)
        dep = (pts @ v).mean(axis=1)
        for k in range(len(idx)):
            key = (int(idx[k, 0]), int(idx[k, 1]), int(idx[k, 2]), name)
            c = sc.glow.get(key)
            colr = tuple(int(x) for x in (c if c is not None else cols[k]))
            polys.append((dep[k], sx[k], sy[k], colr))
    xs = np.concatenate([p[1] for p in polys])
    ys = np.concatenate([p[2] for p in polys])
    scale = min((size[0] - 40) / (xs.max() - xs.min()), (size[1] - 70) / (ys.max() - ys.min()))
    ox = (size[0] - (xs.max() - xs.min()) * scale) / 2 - xs.min() * scale
    oy = 34 + (size[1] - 34 - (ys.max() - ys.min()) * scale) / 2 - ys.min() * scale
    polys.sort(key=lambda p: p[0])
    for dep, sx, sy, colr in polys:
        dr.polygon([(sx[i] * scale + ox, sy[i] * scale + oy) for i in range(4)], fill=colr)
    return img


def label(img, text):
    d = ImageDraw.Draw(img)
    try:
        f = ImageFont.truetype("DejaVuSans-Bold.ttf", 22)
    except OSError:
        f = ImageFont.load_default()
    d.rectangle([0, 0, img.size[0], 34], fill=(26, 28, 36))
    d.text((12, 6), text, fill=(230, 232, 240), font=f)
    return img


def main():
    out = sys.argv[1]
    specs = sys.argv[2:] or ["MEDIUM:STEPPED_DAIS:stone:E:3", "LARGE:PILLAR_COURT:mossy:A:5",
                             "MEDIUM:EARTH_MOUND:stone:D:11", "MEDIUM:COLLAPSED_TERRACE:deepslate:B:8",
                             "SMALL:STEPPED_DAIS:sandstone:C:4", "LARGE:COLLAPSED_TERRACE:stone:S:9"]
    with tempfile.TemporaryDirectory() as classes:
        compile_plan(classes)
        panels = []
        for s in specs:
            size, layout, mat, rank, seed = s.split(":")
            sc, meta = build_scene((size, layout, mat, rank, int(seed)), classes)
            img = render(sc, meta)
            pretty = meta["layout"].replace("_", " ").title()
            panels.append(label(img, f"{pretty} - {size.title()} {meta['pw']}x{meta['ph']}, {mat}, rank {rank}, "
                                     f"raised {meta['lift']}"))
    cols = 2 if len(panels) > 1 else 1
    rows = math.ceil(len(panels) / cols)
    w, h = panels[0].size
    sheet = Image.new("RGB", (w * cols + 10 * (cols - 1), h * rows + 10 * (rows - 1)), (20, 20, 26))
    for i, p in enumerate(panels):
        sheet.paste(p, ((i % cols) * (w + 10), (i // cols) * (h + 10)))
    sheet.save(out)
    print("wrote", out)


if __name__ == "__main__":
    main()
