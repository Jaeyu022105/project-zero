"""Draw a piece of a real world, or a landmark template, with the game's own block models and textures.

The picture comes from the blockstate, model and texture files the game uses (vanilla from a client jar, ours from
src/main/resources), so what you see is what the block looks like in game, minus shaders. Handy after a headless
`gradlew runServer`: force-load some chunks, `save-all flush`, `stop`, then draw them from the region files.

  python tools/worldgen/world_preview.py region WORLD_DIR X0 Y0 Z0 X1 Y1 Z1 OUT.png --eye X Y Z --look X Y Z
  python tools/worldgen/world_preview.py train TRAIN_ID OUT.png --eye X Y Z --look X Y Z
  python tools/worldgen/world_preview.py template LANDMARK_ID OUT.png --eye X Y Z --look X Y Z

Template coordinates: the landmark's own x and z, y = 0 at the first block above the ground (flat grass around it).
Options: --size W H, --fov DEG, --jar CLIENT_JAR (default: the one ForgeGradle keeps in ~/.gradle).
Needs numpy, Pillow and numba.
"""
import argparse
import io
import json
import math
import struct
import sys
import zipfile
import zlib
from pathlib import Path

import numpy as np
from numba import njit
from PIL import Image

RES = Path("src/main/resources")
JAR = Path.home() / ".gradle/caches/forge_gradle/minecraft_repo/versions/1.21.1/client.jar"
FACES = {"down": (0, -1, 0), "up": (0, 1, 0), "north": (0, 0, -1), "south": (0, 0, 1), "west": (-1, 0, 0), "east": (1, 0, 0)}
GRASS, FOLIAGE, WATER = (0.42, 0.68, 0.27), (0.32, 0.58, 0.19), (0.22, 0.50, 0.72)
TEX = 128          # every texture is brought to this size (the train cabs use 128 px sheets)
FIXED_LEAVES = ("azalea", "cherry", "skywood", "baobab", "bamboo", "thornwood")


# ---------------------------------------------------------------- assets
class Assets:
    def __init__(self, jar):
        self.zip = zipfile.ZipFile(jar)
        self.names = set(self.zip.namelist())
        self.tex, self.tex_id, self.models, self.states = [], {}, {}, {}
        self.quads = {}

    def read(self, kind, rid, ext):
        ns, path = rid.split(":") if ":" in rid else ("minecraft", rid)
        rel = f"assets/{ns}/{kind}/{path}.{ext}"
        if (RES / rel).exists():
            return (RES / rel).read_bytes()
        return self.zip.read(rel) if rel in self.names else None

    def texture(self, rid):
        if rid not in self.tex_id:
            raw = self.read("textures", rid, "png")
            im = Image.open(io.BytesIO(raw)).convert("RGBA") if raw else Image.new("RGBA", (16, 16), (200, 0, 200, 255))
            im = im.crop((0, 0, im.width, im.width)).resize((TEX, TEX), Image.NEAREST)
            self.tex_id[rid] = len(self.tex)
            self.tex.append(np.asarray(im, np.uint8))
        return self.tex_id[rid]

    def model(self, rid):
        if rid in self.models:
            return self.models[rid]
        raw = self.read("models", rid, "json")
        m = json.loads(raw) if raw else {}
        if "parent" in m and not m["parent"].startswith("builtin"):
            up = self.model(m["parent"])
            m = {"textures": {**up.get("textures", {}), **m.get("textures", {})}, "elements": m.get("elements", up.get("elements", []))}
        self.models[rid] = m
        return m

    def variants(self, name, props):
        """[(model id, x rotation, y rotation)] for a block state."""
        if name not in self.states:
            raw = self.read("blockstates", name, "json")
            self.states[name] = json.loads(raw) if raw else {"variants": {}}
        bs, out = self.states[name], []

        def pick(v):
            v = v[0] if isinstance(v, list) else v
            out.append((v["model"], v.get("x", 0), v.get("y", 0)))

        def match(cond):
            return all(str(props.get(k, "false")) in str(v).lower().split("|") for k, v in cond.items())

        if "variants" in bs:
            for key, v in bs["variants"].items():
                if all(props.get(kv.split("=")[0], kv.split("=")[1]) == kv.split("=")[1] for kv in key.split(",") if kv):
                    pick(v)
                    break
        for part in bs.get("multipart", []):
            w = part.get("when")
            if w is None or (any(match(c) for c in w["OR"]) if "OR" in w else all(match(c) for c in w["AND"]) if "AND" in w else match(w)):
                pick(part["apply"])
        return out

    def quads_of(self, state):
        """[(4x3 corners, 4x2 uvs, texture, tint, cull direction or None, normal)] and whether it is a full opaque cube."""
        if state in self.quads:
            return self.quads[state]
        name, props = parse(state)
        out, full = [], False
        short = name.split(":")[-1]
        for mid, rx, ry in self.variants(name, props):
            m = self.model(mid)
            tex = m.get("textures", {})
            for e in m.get("elements", []):
                a, b = np.array(e["from"], float), np.array(e["to"], float)
                full |= bool((a == 0).all() and (b == 16).all()) and "leaves" not in short and "glass" not in short
                for fn, f in e["faces"].items():
                    t = f["texture"]
                    while t.startswith("#"):
                        t = tex.get(t[1:], "minecraft:block/stone")
                    p, uv = face_quad(fn, a, b, f.get("uv"), f.get("rotation", 0))
                    if "rotation" in e:
                        p = turn(p, e["rotation"])
                    n = np.array(FACES[fn], float)
                    if "rotation" in e:
                        n = turn(n[None] + 8, {**e["rotation"], "origin": [8, 8, 8], "rescale": False})[0] - 8
                    p, n = spin(p - 8, rx, ry) + 8, spin(n[None], rx, ry)[0]
                    cull = None
                    if "cullface" in f:
                        c = spin(np.array(FACES[f["cullface"]], float)[None], rx, ry)[0]
                        cull = tuple(int(round(v)) for v in c)
                    out.append((p / 16, uv / 16, self.texture(t), tint(short, f), cull, n))
        self.quads[state] = (out, full)
        return self.quads[state]


def tint(short, face):
    if "tintindex" not in face:
        return (1, 1, 1)
    if short.endswith("leaves") or short == "vine":
        if any(k in short for k in FIXED_LEAVES):
            return (1, 1, 1)
        return (0.38, 0.60, 0.38) if "spruce" in short else (0.50, 0.65, 0.33) if "birch" in short else FOLIAGE
    return GRASS


def parse(state):
    name, _, rest = state.partition("[")
    return name, dict(kv.split("=") for kv in rest.rstrip("]").split(",") if kv)


def face_quad(fn, a, b, uv, rot):
    (x0, y0, z0), (x1, y1, z1) = a, b
    p = {"up": [(x0, y1, z0), (x0, y1, z1), (x1, y1, z1), (x1, y1, z0)], "down": [(x0, y0, z1), (x0, y0, z0), (x1, y0, z0), (x1, y0, z1)],
         "north": [(x1, y1, z0), (x1, y0, z0), (x0, y0, z0), (x0, y1, z0)], "south": [(x0, y1, z1), (x0, y0, z1), (x1, y0, z1), (x1, y1, z1)],
         "west": [(x0, y1, z0), (x0, y0, z0), (x0, y0, z1), (x0, y1, z1)], "east": [(x1, y1, z1), (x1, y0, z1), (x1, y0, z0), (x1, y1, z0)]}[fn]
    if uv is None:
        uv = {"up": (x0, z0, x1, z1), "down": (x0, 16 - z1, x1, 16 - z0), "north": (16 - x1, 16 - y1, 16 - x0, 16 - y0),
              "south": (x0, 16 - y1, x1, 16 - y0), "west": (z0, 16 - y1, z1, 16 - y0), "east": (16 - z1, 16 - y1, 16 - z0, 16 - y0)}[fn]
    u0, v0, u1, v1 = uv
    q = [(u0, v0), (u0, v1), (u1, v1), (u1, v0)]
    k = (rot // 90) % 4
    q = q[k:] + q[:k]
    return np.array(p, float), np.array(q, float)


def turn(p, r):
    o, ax, ang = np.array(r["origin"], float), "xyz".index(r["axis"]), math.radians(r["angle"])
    q = p - o
    i, j = [(1, 2), (2, 0), (0, 1)][ax]
    c, s = math.cos(ang), math.sin(ang)
    out = q.copy()
    out[:, i], out[:, j] = q[:, i] * c - q[:, j] * s, q[:, i] * s + q[:, j] * c
    if r.get("rescale"):
        k = 1 / math.cos(ang)
        out[:, i] *= k
        out[:, j] *= k
    return out + o


def spin(p, rx, ry):
    p = p.copy()
    for _ in range((rx // 90) % 4):
        p = np.stack([p[:, 0], p[:, 2], -p[:, 1]], 1)
    for _ in range((ry // 90) % 4):
        p = np.stack([-p[:, 2], p[:, 1], p[:, 0]], 1)
    return p


# ---------------------------------------------------------------- sources
def from_template(tid, pad=26, folder="landmarks"):
    d = json.loads((RES / f"data/projectzero/{folder}/{tid}.json").read_text())
    w, h, dep = d["size"]
    cells = np.repeat(np.array(d["blocks"][1::2]), np.array(d["blocks"][0::2])).reshape(h, dep, w)
    y0 = min(d["y_min"], -4)
    names = list(d["palette"]) + ["minecraft:grass_block[snowy=false]", "minecraft:dirt"]
    air = names.index("minecraft:air")
    top = max(h + d["y_min"], 1)
    g = np.full((w + 2 * pad, top - y0, dep + 2 * pad), air, np.int32)
    g[:, : -1 - y0] = len(names) - 1
    g[:, -1 - y0] = len(names) - 2
    inner = g[pad:pad + w, d["y_min"] - y0:d["y_min"] - y0 + h, pad:pad + dep]
    c = cells.transpose(2, 0, 1)
    inner[c >= 0] = c[c >= 0]
    return g, names, (-pad, y0, -pad)


class Nbt:
    def __init__(self, b):
        self.b, self.i = b, 0

    def take(self, f):
        v = struct.unpack_from(">" + f, self.b, self.i)
        self.i += struct.calcsize(">" + f)
        return v[0]

    def text(self):
        n = self.take("H")
        self.i += n
        return self.b[self.i - n:self.i].decode("utf8", "replace")

    def value(self, t):
        if t in (1, 2, 3, 4, 5, 6):
            return self.take("bhiqfd"[t - 1])
        if t == 8:
            return self.text()
        if t in (7, 11, 12):
            n, k = self.take("i"), {7: "i1", 11: ">i4", 12: ">u8"}[t]
            a = np.frombuffer(self.b, k, n, self.i)
            self.i += a.nbytes
            return a
        if t == 9:
            k, n = self.take("b"), self.take("i")
            return [self.value(k) for _ in range(n)]
        out = {}
        while (k := self.take("b")) != 0:
            name = self.text()
            out[name] = self.value(k)
        return out


def from_region(world, x0, y0, z0, x1, y1, z1):
    names, index = ["minecraft:air"], {"minecraft:air": 0}
    g = np.zeros((x1 - x0 + 1, y1 - y0 + 1, z1 - z0 + 1), np.int32)
    for cx in range(x0 >> 4, (x1 >> 4) + 1):
        for cz in range(z0 >> 4, (z1 >> 4) + 1):
            f = Path(world) / "region" / f"r.{cx >> 5}.{cz >> 5}.mca"
            if not f.exists():
                continue
            raw = f.read_bytes()
            k = ((cz & 31) * 32 + (cx & 31)) * 4
            off = int.from_bytes(raw[k:k + 3], "big") * 4096
            if not off:
                continue
            n = int.from_bytes(raw[off:off + 4], "big")
            nbt = Nbt(zlib.decompress(raw[off + 5:off + 4 + n]))
            nbt.take("b"), nbt.text()
            for s in nbt.value(10).get("sections", []):
                bs = s.get("block_states")
                sy = s["Y"] * 16
                if not bs or sy > y1 or sy + 15 < y0:
                    continue
                pal = []
                for e in bs["palette"]:
                    p = e.get("Properties", {})
                    key = e["Name"] + ("[" + ",".join(f"{a}={b}" for a, b in sorted(p.items())) + "]" if p else "")
                    if key not in index:
                        index[key] = len(names)
                        names.append(key)
                    pal.append(index[key])
                pal = np.array(pal, np.int32)
                if "data" in bs:
                    bits = max(4, (len(pal) - 1).bit_length())
                    per = 64 // bits
                    d = bs["data"].astype(np.uint64)
                    v = (d[:, None] >> (np.arange(per, dtype=np.uint64) * np.uint64(bits))) & np.uint64((1 << bits) - 1)
                    cells = pal[v.reshape(-1)[:4096].astype(int)].reshape(16, 16, 16)
                else:
                    cells = np.full((16, 16, 16), pal[0], np.int32)
                cells = cells.transpose(2, 0, 1)
                ax, ay, az = cx * 16, sy, cz * 16
                lo = [max(ax, x0), max(ay, y0), max(az, z0)]
                hi = [min(ax + 15, x1), min(ay + 15, y1), min(az + 15, z1)]
                if any(a > b for a, b in zip(lo, hi)):
                    continue
                g[lo[0] - x0:hi[0] - x0 + 1, lo[1] - y0:hi[1] - y0 + 1, lo[2] - z0:hi[2] - z0 + 1] = \
                    cells[lo[0] - ax:hi[0] - ax + 1, lo[1] - ay:hi[1] - ay + 1, lo[2] - az:hi[2] - az + 1]
    return g, names, (x0, y0, z0)


# ---------------------------------------------------------------- drawing
def mesh(g, names, assets, eye):
    """Every visible quad: corners (n,4,3), uvs, texture, colour (tint, side shade and how open the spot is to the sky)."""
    W, H, D = g.shape
    full = np.zeros(len(names), bool)
    data = []
    for i, n in enumerate(names):
        q, f = assets.quads_of(n) if n.split("[")[0] not in ("minecraft:air", "minecraft:cave_air", "minecraft:water") else ([], False)
        full[i] = f
        data.append(q)
    solid = np.zeros((W + 2, H + 2, D + 2), bool)
    solid[1:-1, 1:-1, 1:-1] = full[g]
    solid[:, 0] = True
    water = np.array([n.startswith("minecraft:water") or "waterlogged=true" in n for n in names])[g]
    shut = np.array([full[i] or "leaves" in n for i, n in enumerate(names)])[g]
    light = sky_light(shut)
    P, UV, T, C = [], [], [], []
    for i, quads in enumerate(data):
        if not quads:
            continue
        xs, ys, zs = np.nonzero(g == i)
        for p, uv, tex, col, cull, n in quads:
            step = cull or tuple(int(round(v)) for v in n)
            keep = ~solid[xs + 1 + cull[0], ys + 1 + cull[1], zs + 1 + cull[2]] if cull else ~enclosed(solid, xs, ys, zs)
            if not keep.any():
                continue
            x, y, z = xs[keep], ys[keep], zs[keep]
            base = np.stack([x, y, z], 1).astype(np.float32)
            P.append(base[:, None] + p[None].astype(np.float32))
            UV.append(np.repeat(uv[None].astype(np.float32), len(x), 0))
            T.append(np.full(len(x), tex, np.int32))
            lx, ly, lz = np.clip(x + step[0], 0, W - 1), np.clip(y + step[1], 0, H - 1), np.clip(z + step[2], 0, D - 1)
            side = 0.62 + 0.38 * max(n[1], 0) - 0.12 * max(-n[1], 0) + 0.16 * abs(n[0]) + 0.05 * abs(n[2])
            if cull is None and abs(n[1]) < 0.9:
                side = 0.95      # plants and thin parts take the light around them
            sh = side * (0.24 + 0.76 * np.maximum(light[lx, ly, lz], light[x, y, z] if cull is None else 0))
            C.append(sh[:, None] * np.array(col)[None])
    # water: its surface and open sides
    wt = assets.texture("minecraft:block/water_still")
    W_ = []
    pad = np.pad(water, 1)
    for fn, d in FACES.items():
        near = pad[1 + d[0]:W + 1 + d[0], 1 + d[1]:H + 1 + d[1], 1 + d[2]:D + 1 + d[2]]
        wall = solid[1 + d[0]:W + 1 + d[0], 1 + d[1]:H + 1 + d[1], 1 + d[2]:D + 1 + d[2]]
        xs, ys, zs = np.nonzero(water & ~near & ~wall)
        if len(xs):
            p, uv = face_quad(fn, np.zeros(3), np.array([16, 14.2 if fn == "up" else 16, 16]), None, 0)
            W_.append((np.stack([xs, ys, zs], 1)[:, None] + p[None] / 16, light[xs, ys, zs], fn == "up", np.repeat(uv[None] / 16, len(xs), 0)))
    return (np.concatenate(P), np.concatenate(UV), np.concatenate(T), np.concatenate(C).astype(np.float32)), W_, wt


def enclosed(solid, x, y, z):
    x, y, z = x + 1, y + 1, z + 1
    return solid[x + 1, y, z] & solid[x - 1, y, z] & solid[x, y + 1, z] & solid[x, y - 1, z] & solid[x, y, z + 1] & solid[x, y, z - 1]


@njit(cache=True)
def sky_light(shut):
    """0 to 1: daylight that falls straight down and leaks sideways, like the game's sky light."""
    W, H, D = shut.shape
    L = np.zeros((W, H, D), np.float32)
    for x in range(W):
        for z in range(D):
            v = 1.0
            for y in range(H - 1, -1, -1):
                if shut[x, y, z]:
                    v *= 0.35
                L[x, y, z] = v
    for _ in range(9):
        N = L.copy()
        for x in range(1, W - 1):
            for y in range(1, H - 1):
                for z in range(1, D - 1):
                    if shut[x, y, z]:
                        continue
                    m = max(L[x - 1, y, z], L[x + 1, y, z], L[x, y, z - 1], L[x, y, z + 1], L[x, y - 1, z], L[x, y + 1, z]) - 0.075
                    if m > N[x, y, z]:
                        N[x, y, z] = m
        L = N
    return L


@njit(cache=True)
def raster(P, UV, T, C, tex, img, zb, cam, R, f, water, far):
    h, w = zb.shape
    v = np.zeros((4, 3))
    for i in range(P.shape[0]):
        behind = False
        for k in range(4):
            a, b, c = P[i, k, 0] - cam[0], P[i, k, 1] - cam[1], P[i, k, 2] - cam[2]
            for j in range(3):
                v[k, j] = R[j, 0] * a + R[j, 1] * b + R[j, 2] * c
            if v[k, 2] < 0.15:
                behind = True
        if behind:
            continue
        for tri in range(2):
            ia, ib, ic = 0, 1 + tri, 2 + tri
            ax, ay = w / 2 + v[ia, 0] / v[ia, 2] * f, h / 2 - v[ia, 1] / v[ia, 2] * f
            bx, by = w / 2 + v[ib, 0] / v[ib, 2] * f, h / 2 - v[ib, 1] / v[ib, 2] * f
            cx, cy = w / 2 + v[ic, 0] / v[ic, 2] * f, h / 2 - v[ic, 1] / v[ic, 2] * f
            area = (bx - ax) * (cy - ay) - (by - ay) * (cx - ax)
            if abs(area) < 1e-9:
                continue
            for py in range(max(0, int(min(ay, by, cy))), min(h - 1, int(max(ay, by, cy)) + 1) + 1):
                for px in range(max(0, int(min(ax, bx, cx))), min(w - 1, int(max(ax, bx, cx)) + 1) + 1):
                    qx, qy = px + 0.5, py + 0.5
                    wb = ((qx - ax) * (cy - ay) - (qy - ay) * (cx - ax)) / area
                    wc = ((bx - ax) * (qy - ay) - (by - ay) * (qx - ax)) / area
                    wa = 1 - wb - wc
                    if wa < -1e-6 or wb < -1e-6 or wc < -1e-6:
                        continue
                    iz = wa / v[ia, 2] + wb / v[ib, 2] + wc / v[ic, 2]
                    d = 1 / iz
                    if d >= zb[py, px] - (1e-4 if not water else 0):
                        continue
                    uu = (wa * UV[i, ia, 0] / v[ia, 2] + wb * UV[i, ib, 0] / v[ib, 2] + wc * UV[i, ic, 0] / v[ic, 2]) * d
                    vv = (wa * UV[i, ia, 1] / v[ia, 2] + wb * UV[i, ib, 1] / v[ib, 2] + wc * UV[i, ic, 1] / v[ic, 2]) * d
                    t = tex[T[i], min(TEX - 1, max(0, int(vv * TEX))), min(TEX - 1, max(0, int(uu * TEX)))]
                    haze = min(0.6, max(0.0, (d - far * 0.35) / far))
                    if water:
                        a = 0.72
                        for j in range(3):
                            c = min(1.0, t[j] / 255 * C[i, j] * 1.6)
                            c = c * (1 - haze) + img[0, 0, j] * haze
                            img[py, px, j] = img[py, px, j] * (1 - a) + c * a
                        zb[py, px] = d
                        continue
                    if t[3] < 100:
                        continue
                    zb[py, px] = d
                    for j in range(3):
                        img[py, px, j] = min(1.0, t[j] / 255 * C[i, j] * 1.12) * (1 - haze) + (0.66, 0.79, 0.90)[j] * haze


def draw(g, names, origin, eye, look, out, size=(1200, 800), fov=65, jar=JAR):
    assets = Assets(jar)
    eye, look = np.array(eye, float) - origin, np.array(look, float) - origin
    (P, UV, T, C), water, wt = mesh(g, names, assets, eye)
    fwd = (look - eye) / np.linalg.norm(look - eye)
    right = np.cross(fwd, [0, 1, 0])
    right /= np.linalg.norm(right)
    R = np.stack([right, np.cross(right, fwd), fwd])
    w, h = size
    img = np.ones((h, w, 3), np.float32) * np.array([0.66, 0.79, 0.90], np.float32)
    zb = np.full((h, w), 1e9)
    f = h / 2 / math.tan(math.radians(fov) / 2)
    tex = np.stack(assets.tex)
    far = float(max(g.shape)) * 1.6
    raster(P, UV, T, C, tex, img, zb, eye, R, f, False, far)
    for p, li, up, uv in water:
        c = np.repeat((np.array(WATER)[None] * (0.35 + 0.65 * li[:, None]) * (0.85 if up else 1.15)), 1, 0).astype(np.float32)
        raster(p.astype(np.float32), uv.astype(np.float32), np.full(len(p), wt, np.int32), c, tex, img, zb, eye, R, f, True, far)
    Image.fromarray((np.clip(img, 0, 1) ** 0.9 * 255).astype(np.uint8)).save(out)
    print("wrote", out, f"({len(P)} quads)")


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("mode", choices=["region", "template", "train"])
    ap.add_argument("args", nargs="+")
    ap.add_argument("--eye", nargs=3, type=float, required=True)
    ap.add_argument("--look", nargs=3, type=float, required=True)
    ap.add_argument("--size", nargs=2, type=int, default=(1200, 800))
    ap.add_argument("--fov", type=float, default=65)
    ap.add_argument("--jar", default=JAR)
    a = ap.parse_intermixed_args()
    if a.mode == "template":
        world = from_template(a.args[0])
    elif a.mode == "train":
        world = from_template(a.args[0], 6, "trains")
    else:
        world = from_region(a.args[0], *map(int, a.args[1:7]))
    draw(*world, a.eye, a.look, a.args[-1], tuple(a.size), a.fov, a.jar)


if __name__ == "__main__":
    sys.exit(main())
