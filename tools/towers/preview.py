"""Render Thornkeep from the real build code (src/main/java/com/projectzero/towers/ThornkeepShell.java).

Compiles ThornkeepShell (plain Java) with tools/towers/ThornkeepDump.java, dumps every block and ray-casts
them with vanilla textures and sun shadows. Stairs and slabs draw as full cubes; vines, thorns and lanterns
draw as cut-out cubes. A flat grass field stands in for the terrain.

Run from the repo root:  python tools/towers/preview.py TEXTURES_DIR OUT_DIR [SEED]
TEXTURES_DIR holds assets/minecraft/textures/block from a 1.21.1 client jar (not kept in the repo).
Needs javac/java on PATH, numpy and Pillow.
"""
import subprocess
import sys
import tempfile
from pathlib import Path

import numpy as np
from PIL import Image

HERE = Path(__file__).resolve().parent
SHELL = Path("src/main/java/com/projectzero/towers/ThornkeepShell.java")
PZ_TEX = Path("src/main/resources/assets/projectzero/textures/block")

# block name -> (side texture, top texture, tint or None, cutout)
TEX = {
    "deepslate_bricks": ("deepslate_bricks", None), "deepslate_brick_stairs": ("deepslate_bricks", None),
    "deepslate_brick_slab": ("deepslate_bricks", None), "deepslate_brick_wall": ("deepslate_bricks", None),
    "projectzero:bound_deepslate": ("deepslate", "deepslate_top"), "deepslate_tiles": ("deepslate_tiles", None),
    "deepslate_tile_stairs": ("deepslate_tiles", None), "deepslate_tile_wall": ("deepslate_tiles", None),
    "cobbled_deepslate": ("cobbled_deepslate", None), "polished_deepslate": ("polished_deepslate", None),
    "cracked_deepslate_bricks": ("cracked_deepslate_bricks", None),
    "cracked_deepslate_tiles": ("cracked_deepslate_tiles", None), "chiseled_deepslate": ("chiseled_deepslate", None),
    "tuff_bricks": ("tuff_bricks", None), "moss_block": ("moss_block", None),
    "polished_blackstone": ("polished_blackstone", None), "rooted_dirt": ("rooted_dirt", None),
    "dark_oak_wood": ("dark_oak_log", None), "mangrove_roots": ("mangrove_roots_side", "mangrove_roots_top"),
    "shroomlight": ("shroomlight", None), "lantern": ("lantern", None), "lightning_rod": ("lightning_rod", None),
    "vine": ("vine", None), "grass_block": ("grass_block_side", "grass_block_top"), "dirt": ("dirt", None),
    "projectzero:thornwood_wood": ("pz:thornwood_log", None), "projectzero:thornwood_log": ("pz:thornwood_log", "pz:thornwood_log_top"),
    "projectzero:thornwood_thorns": ("pz:thornwood_thorns", None), "projectzero:rift_seal": ("pz:rift_seal", None),
}
TINT = {"vine": (0.42, 0.62, 0.25), "grass_block_top": (0.50, 0.72, 0.33)}
CUTOUT = {"vine", "projectzero:thornwood_thorns", "lantern", "lightning_rod", "mangrove_roots"}
GLASS = {"projectzero:rift_seal"}
X0, X1, Y0, Y1, Z0, Z1 = -70, 70, -6, 100, -70, 70


def dump(seed):
    tmp = Path(tempfile.mkdtemp())
    subprocess.run(["javac", "-d", str(tmp), str(SHELL), str(HERE / "ThornkeepDump.java")], check=True,
                   capture_output=True)
    out = subprocess.run(["java", "-cp", str(tmp), "ThornkeepDump", str(seed)], check=True, capture_output=True,
                         text=True).stdout
    return [ln.split(" ", 3) for ln in out.splitlines()]


def load_tex(texdir, name):
    p = PZ_TEX / (name[3:] + ".png") if name.startswith("pz:") else Path(texdir) / (name + ".png")
    im = Image.open(p).convert("RGBA")
    im = im.crop((0, 0, im.width, im.width)).resize((16, 16), Image.NEAREST)
    a = np.asarray(im).astype(np.float32) / 255.0
    if name in TINT:
        a[..., :3] *= np.array(TINT[name])
    return a


def build_world(blocks, texdir):
    names = ["air"]
    index = {}
    shape = (X1 - X0 + 1, Y1 - Y0 + 1, Z1 - Z0 + 1)
    g = np.zeros(shape, dtype=np.int16)

    def idx(n):
        if n not in index:
            index[n] = len(names)
            names.append(n)
        return index[n]

    # Terrain: a grass field with dirt under it, at y -1 and below.
    g[:, : -1 - Y0 + 1, :] = idx("dirt")
    g[:, -1 - Y0, :] = idx("grass_block")
    for x, y, z, st in blocks:
        n = st.split("[")[0]
        if n.startswith("minecraft:"):
            n = n[10:]
        x, y, z = int(x), int(y), int(z)
        if X0 <= x <= X1 and Y0 <= y <= Y1 and Z0 <= z <= Z1:
            g[x - X0, y - Y0, z - Z0] = idx(n)
    side = np.zeros((len(names), 16, 16, 4), np.float32)
    top = np.zeros_like(side)
    flags = np.zeros((len(names), 3), bool)  # cutout, glass, emissive
    for i, n in enumerate(names[1:], 1):
        s, t = TEX.get(n, ("stone", None))
        side[i] = load_tex(texdir, s)
        top[i] = load_tex(texdir, t or s)
        flags[i] = (n in CUTOUT, n in GLASS, n in ("shroomlight", "lantern"))
    return g, side, top, flags


def cast(g, flags, o, d, max_steps=700, solid_only=False):
    """Vectorised voxel DDA. Returns hit cell index, face axis, t, for every ray (-1 if none)."""
    n = d.shape[0]
    shape = np.array(g.shape)
    pos = o - np.array([X0, Y0, Z0], np.float64)
    # Start rays at the box entry.
    inv = 1.0 / np.where(np.abs(d) < 1e-9, 1e-9, d)
    t0 = (0 - pos) * inv
    t1 = (shape - pos) * inv
    tmin = np.max(np.minimum(t0, t1), axis=1)
    tmax = np.min(np.maximum(t0, t1), axis=1)
    tstart = np.maximum(tmin, 0) + 1e-4
    alive = tmax > tstart
    p = pos + d * tstart[:, None]
    cell = np.floor(p).astype(np.int64)
    cell = np.clip(cell, 0, shape - 1)
    step = np.where(d > 0, 1, -1)
    nextb = cell + (step > 0)
    tmaxv = (nextb - pos) * inv
    tdelta = np.abs(inv)
    hit = np.full(n, -1, np.int64)
    face = np.zeros(n, np.int64)
    thit = np.zeros(n)
    tcur = tstart.copy()
    lastaxis = np.argmin(np.abs(tstart[:, None] - ((cell + (step < 0)) - pos) * inv), axis=1)
    act = np.nonzero(alive)[0]
    for _ in range(max_steps):
        if act.size == 0:
            break
        c = cell[act]
        v = g[c[:, 0], c[:, 1], c[:, 2]]
        solid = v > 0
        if solid.any():
            ids = act[solid]
            cut = flags[v[solid], 0] | flags[v[solid], 1]
            if solid_only:
                cut[:] = False
            if not cut.all():
                done = ids[~cut]
                hit[done] = np.ravel_multi_index(cell[done].T, g.shape)
                face[done] = lastaxis[done]
                thit[done] = tcur[done]
            # Cut-out cells: test the texel where the ray enters; transparent texels let it pass.
            if cut.any():
                cid = ids[cut]
                pe = pos[cid] + d[cid] * tcur[cid, None] - cell[cid]
                ax = lastaxis[cid]
                u = np.where(ax == 0, pe[:, 2], pe[:, 0])
                w = np.where(ax == 1, pe[:, 2], 1 - pe[:, 1])
                ti = np.clip((u * 16).astype(int), 0, 15)
                tj = np.clip((w * 16).astype(int), 0, 15)
                vv = g[cell[cid, 0], cell[cid, 1], cell[cid, 2]]
                opaque = _alpha[vv, tj, ti] > 0.5
                isglass = flags[vv, 1]
                take = opaque & ~isglass
                done = cid[take]
                hit[done] = np.ravel_multi_index(cell[done].T, g.shape)
                face[done] = lastaxis[done]
                thit[done] = tcur[done]
                gl = cid[isglass]
                _glass_tint[gl] += 1
            act = act[hit[act] < 0]
            if act.size == 0:
                break
        ax = np.argmin(tmaxv[act], axis=1)
        tcur[act] = tmaxv[act, ax]
        cell[act, ax] += step[act, ax]
        tmaxv[act, ax] += tdelta[act, ax]
        lastaxis[act] = ax
        inside = np.all((cell[act] >= 0) & (cell[act] < shape), axis=1)
        act = act[inside]
    return hit, face, thit


_alpha = None
_glass_tint = None


def render(g, side, top, flags, eye, target, w, h, fov, sun, out):
    global _alpha, _glass_tint
    eye = np.array(eye, float)
    fwd = np.array(target, float) - eye
    fwd /= np.linalg.norm(fwd)
    right = np.cross(fwd, [0, 1, 0])
    right /= np.linalg.norm(right)
    up = np.cross(right, fwd)
    f = 1 / np.tan(np.radians(fov) / 2)
    ys, xs = np.mgrid[0:h, 0:w]
    u = (xs + 0.5) / w * 2 - 1
    v = 1 - (ys + 0.5) / h * 2
    u *= w / h
    d = fwd[None] * f + right[None] * u.reshape(-1, 1) + up[None] * v.reshape(-1, 1)
    d /= np.linalg.norm(d, axis=1, keepdims=True)
    o = np.repeat(eye[None], d.shape[0], axis=0)
    _alpha = np.maximum(side[..., 3], 0)
    _glass_tint = np.zeros(d.shape[0])
    hit, face, t = cast(g, flags, o, d)
    glass = _glass_tint.copy()
    sky = np.array([0.62, 0.78, 0.92])
    col = np.tile(sky, (d.shape[0], 1))
    m = hit >= 0
    ci = np.array(np.unravel_index(hit[m], g.shape)).T
    p = o[m] + d[m] * t[m, None] - (ci + np.array([X0, Y0, Z0]))
    ax = face[m]
    vid = g[ci[:, 0], ci[:, 1], ci[:, 2]]
    uu = np.where(ax == 0, p[:, 2], p[:, 0])
    ww = np.where(ax == 1, p[:, 2], 1 - p[:, 1])
    ti = np.clip((uu * 16).astype(int), 0, 15)
    tj = np.clip((ww * 16).astype(int), 0, 15)
    texc = np.where((ax == 1)[:, None], top[vid, tj, ti, :3], side[vid, tj, ti, :3])
    # Face normal points back toward the eye.
    nrm = np.zeros((m.sum(), 3))
    nrm[np.arange(nrm.shape[0]), ax] = -np.sign(d[m][np.arange(nrm.shape[0]), ax])
    sun = np.array(sun, float)
    sun /= np.linalg.norm(sun)
    lam = np.clip(nrm @ sun, 0, 1)
    # Shadow rays.
    po = o[m] + d[m] * (t[m, None] - 1e-3) + nrm * 1e-3
    _glass_tint = np.zeros(po.shape[0])
    sh, _, _ = cast(g, flags, po, np.repeat(sun[None], po.shape[0], 0), max_steps=260)
    lit = (sh < 0).astype(float) * lam
    shade = 0.42 + 0.58 * lit
    shade *= np.where(ax == 1, 1.0, np.where(ax == 0, 0.86, 0.78))
    emis = flags[vid, 2]
    shade = np.where(emis, 1.15, shade)
    c = texc * shade[:, None]
    # Distance haze.
    fog = np.clip((t[m] - 90) / 260, 0, 0.55)[:, None]
    c = c * (1 - fog) + sky * fog
    col[m] = c
    gl = glass > 0
    col[gl] = col[gl] * 0.55 + np.array([0.45, 0.85, 0.95]) * 0.45
    img = (np.clip(col, 0, 1) * 255).astype(np.uint8).reshape(h, w, 3)
    Image.fromarray(img).save(out)


def main():
    texdir, outdir = sys.argv[1], Path(sys.argv[2])
    seed = int(sys.argv[3]) if len(sys.argv) > 3 else 20261221
    outdir.mkdir(parents=True, exist_ok=True)
    blocks = dump(seed)
    g, side, top, flags = build_world(blocks, texdir)
    sun = (0.45, 0.8, 0.35)
    views = {
        "thornkeep_aerial": ((58, 120, 78), (0, 40, 0), 52),
        "thornkeep_gate": ((14, 9, 74), (0, 30, 10), 62),
        "thornkeep_east": ((95, 40, -18), (0, 42, 0), 55),
        "thornkeep_crown": ((24, 92, 30), (0, 64, -2), 70),
    }
    for name, (eye, tgt, fov) in views.items():
        render(g, side, top, flags, eye, tgt, 1000, 1000, fov, sun, outdir / f"{name}.png")
        print("wrote", outdir / f"{name}.png")


if __name__ == "__main__":
    main()
