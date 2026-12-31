"""Render any set of blocks with their real blockstates, models and textures (vanilla and ours), sun and shadows.

Input is text, one block per line: "x y z namespace:block[prop=value,...]" (vanilla needs no namespace), as
tools/scene/CityDump.java prints. Output is one PNG per camera.

    python tools/scene/scene_preview.py BLOCKS.txt OUT_DIR CLIENT_JAR THREE_DIR name:ex,ey,ez:tx,ty,tz[:fov] ...

CLIENT_JAR holds assets/minecraft (Forge keeps one at ~/.gradle/caches/forge_gradle/minecraft_repo/versions/1.21.1/
client-extra.jar). THREE_DIR is a folder where `npm i three@0.170` ran. Needs node with Playwright, numpy, Pillow.
"""
import base64
import io
import json
import math
import subprocess
import sys
import zipfile
from collections import defaultdict
from pathlib import Path

import numpy as np
from PIL import Image

PZ = Path("src/main/resources")
DIRS = {"north": (0, 0, -1), "south": (0, 0, 1), "west": (-1, 0, 0), "east": (1, 0, 0), "up": (0, 1, 0), "down": (0, -1, 0)}
TINT = {"grass_block": (0.52, 0.76, 0.36), "short_grass": (0.52, 0.76, 0.36), "fern": (0.52, 0.76, 0.36),
        "oak_leaves": (0.42, 0.68, 0.28), "water": (0.25, 0.46, 0.80), "vine": (0.42, 0.66, 0.28), "potted_fern": (0.5, 0.7, 0.35)}
TILES = 64  # atlas is TILES x TILES textures of 16 px


class Assets:
    def __init__(self, jar):
        self.zip = zipfile.ZipFile(jar)
        self.names = set(self.zip.namelist())
        self.models, self.atlas, self.index = {}, Image.new("RGBA", (TILES * 16, TILES * 16)), {}
        self.alpha = {}

    def read(self, path):
        p = PZ / path
        if p.exists():
            return p.read_bytes()
        return self.zip.read(path) if path in self.names else None

    @staticmethod
    def split(rid):
        return rid.split(":", 1) if ":" in rid else ("minecraft", rid)

    def model(self, rid):
        if rid not in self.models:
            ns, path = self.split(rid)
            raw = self.read(f"assets/{ns}/models/{path}.json")
            m = json.loads(raw) if raw else {}
            if m.get("parent") and "builtin" not in m["parent"]:
                par = self.model(m["parent"])
                m = {**par, **m, "textures": {**par.get("textures", {}), **m.get("textures", {})}}
            self.models[rid] = m
        return self.models[rid]

    def texture(self, ref, textures):
        for _ in range(9):
            if not ref.startswith("#"):
                break
            ref = textures.get(ref[1:], "minecraft:block/stone")
            if isinstance(ref, dict):
                ref = ref["sprite"]
        if ref not in self.index:
            ns, path = self.split(ref)
            raw = self.read(f"assets/{ns}/textures/{path}.png")
            im = Image.open(io.BytesIO(raw)).convert("RGBA") if raw else Image.new("RGBA", (16, 16), (255, 0, 255, 255))
            im = im.crop((0, 0, im.width, im.width)).resize((16, 16), Image.NEAREST)
            i = self.index[ref] = len(self.index)
            self.atlas.paste(im, (i % TILES * 16, i // TILES * 16))
            lo = np.asarray(im)[..., 3]
            self.alpha[ref] = "opaque" if lo.min() == 255 else "glass" if ((lo > 0) & (lo < 250)).any() else "cutout"
        return self.index[ref], self.alpha[ref]


def matches(when, props):
    if "OR" in when:
        return any(matches(w, props) for w in when["OR"])
    if "AND" in when:
        return all(matches(w, props) for w in when["AND"])
    return all(props.get(k, "false") in str(v).lower().split("|") for k, v in when.items())


def variants(assets, name, props):
    if name.startswith("@"):  # a model by itself
        return [{"model": name[1:]}]
    ns, path = assets.split(name)
    raw = assets.read(f"assets/{ns}/blockstates/{path}.json")
    if not raw:
        return []
    st = json.loads(raw)
    pick = lambda a: a[0] if isinstance(a, list) else a
    if "multipart" in st:
        return [pick(p["apply"]) for p in st["multipart"] if "when" not in p or matches(p["when"], props)]
    for key, a in st["variants"].items():
        if all(props.get(k.split("=")[0]) == k.split("=")[1] for k in key.split(",") if k):
            return [pick(a)]
    return [pick(next(iter(st["variants"].values())))]


def turn(p, x, y):
    for _ in range(x // 90 % 4):
        p = np.stack([p[:, 0], p[:, 2], -p[:, 1]], 1)
    for _ in range(y // 90 % 4):
        p = np.stack([-p[:, 2], p[:, 1], p[:, 0]], 1)
    return p


def face_corners(f, a, b):
    (x0, y0, z0), (x1, y1, z1) = a, b
    return {"north": [(x1, y1, z0), (x0, y1, z0), (x0, y0, z0), (x1, y0, z0)],
            "south": [(x0, y1, z1), (x1, y1, z1), (x1, y0, z1), (x0, y0, z1)],
            "west": [(x0, y1, z0), (x0, y1, z1), (x0, y0, z1), (x0, y0, z0)],
            "east": [(x1, y1, z1), (x1, y1, z0), (x1, y0, z0), (x1, y0, z1)],
            "up": [(x0, y1, z0), (x1, y1, z0), (x1, y1, z1), (x0, y1, z1)],
            "down": [(x0, y0, z1), (x1, y0, z1), (x1, y0, z0), (x0, y0, z0)]}[f]


def default_uv(f, a, b):
    return {"north": [16 - b[0], 16 - b[1], 16 - a[0], 16 - a[1]], "south": [a[0], 16 - b[1], b[0], 16 - a[1]],
            "west": [a[2], 16 - b[1], b[2], 16 - a[1]], "east": [16 - b[2], 16 - b[1], 16 - a[2], 16 - a[1]],
            "up": [a[0], a[2], b[0], b[2]], "down": [a[0], 16 - b[2], b[0], 16 - a[2]]}[f]


def bake(assets, state):
    """-> (faces, full): faces = [corners(4,3) in blocks, uv(4,2) in atlas, layer, cull direction, tint, glow]."""
    name, _, rest = state.partition("[")
    props = dict(kv.split("=") for kv in rest.rstrip("]").split(",") if kv)
    short = name.split(":")[-1]
    if short == "water" or props.get("waterlogged") == "true" and short == "water":
        ti, _ = assets.texture("minecraft:block/water_still", {})
        c = np.array(face_corners("up", (0, 0, 0), (16, 14, 16))) / 16
        return [(c, atlas_uv(ti, [(0, 0), (16, 0), (16, 16), (0, 16)]), "glass", None, TINT["water"], 0)], False
    faces, solid = [], set()
    for v in variants(assets, name, props):
        m = assets.model(v["model"])
        for e in m.get("elements", []):
            a, b = e["from"], e["to"]
            for f, d in e["faces"].items():
                c = np.array(face_corners(f, a, b), float)
                r = e.get("rotation")
                if r and r.get("angle"):
                    o, ang = np.array(r["origin"], float), math.radians(r["angle"])
                    i, j = {"x": (1, 2), "y": (2, 0), "z": (0, 1)}[r["axis"]]
                    q = c - o
                    qi, qj = q[:, i].copy(), q[:, j].copy()
                    q[:, i], q[:, j] = qi * math.cos(ang) - qj * math.sin(ang), qi * math.sin(ang) + qj * math.cos(ang)
                    c = q + o
                c = turn(c - 8, v.get("x", 0), v.get("y", 0)) / 16 + 0.5
                u = d.get("uv") or default_uv(f, a, b)
                quad = [(u[0], u[1]), (u[2], u[1]), (u[2], u[3]), (u[0], u[3])]
                k = d.get("rotation", 0) // 90
                quad = quad[-k:] + quad[:-k] if k else quad
                ti, layer = assets.texture(d["texture"], m.get("textures", {}))
                world = turn(np.array([DIRS[f]], float), v.get("x", 0), v.get("y", 0))[0].round().astype(int)
                full = a == [0, 0, 0] and b == [16, 16, 16]
                if full and layer == "opaque":
                    solid.add(f)
                cull = tuple(world) if full or "cullface" in d else None
                tint = TINT.get(short) if "tintindex" in d else None
                glow = 1 if ("lantern" in short or "froglight" in short or short.startswith("neon")) and layer != "cutout" else 0
                faces.append((c, atlas_uv(ti, quad), layer, cull, tint, glow))
    return faces, len(solid) == 6


def atlas_uv(i, quad):
    e = 0.02
    fix = lambda q: min(16 - e, max(e, q))
    return np.array([((i % TILES * 16 + fix(u)) / (TILES * 16), 1 - (i // TILES * 16 + fix(v)) / (TILES * 16)) for u, v in quad])


def main():
    src, out, jar, three = sys.argv[1:5]
    assets = Assets(jar)
    world = {}
    turning = []
    for ln in Path(src).read_text().splitlines():
        if ln.startswith("@"):
            turning.append(ln[1:].split(" "))
            continue
        x, y, z, st = ln.split(" ", 3)
        world[(int(x), int(y), int(z))] = st
    baked = {st: bake(assets, st) for st in set(world.values())}
    buf = defaultdict(lambda: ([], [], [], []))
    for (x, y, z), st in world.items():
        for c, uv, layer, cull, tint, glow in baked[st][0]:
            if cull:
                n = world.get((x + cull[0], y + cull[1], z + cull[2]))
                if n and (baked[n][1] or n == st and layer == "glass"):
                    continue
            if st.startswith("minecraft:water") and world.get((x, y + 1, z), "").startswith("minecraft:water"):
                continue
            pos, uvs, col, _ = buf["glow" if glow else layer]
            for i in (0, 3, 2, 0, 2, 1):
                pos.append(c[i] + (x, y, z))
                uvs.append(uv[i])
                col.append(tint or (1, 1, 1))
    # "@x y z yaw roll slant forward up model": a model drawn round its middle by a block entity renderer
    for *nums, m in turning:
        x, y, z, yaw, roll, slant, fwd, up = map(float, nums)
        rot = lambda i, j, a: np.array([[math.cos(math.radians(a)) if p == q and p in (i, j) else 1.0 if p == q else -math.sin(math.radians(a)) if (p, q) == (i, j)
                                         else math.sin(math.radians(a)) if (p, q) == (j, i) else 0.0 for q in range(3)] for p in range(3)])
        for c, uv, layer, _, _, _ in bake(assets, "@" + m)[0]:
            q = (c - 0.5 + (0, up, 0)) @ rot(2, 0, slant).T @ rot(0, 1, roll).T + (0, 0, fwd)
            q = q @ rot(2, 0, yaw).T + (x + 0.5, y + 0.5, z + 0.5)
            pos, uvs, col, _ = buf[layer]
            for i in (0, 3, 2, 0, 2, 1):
                pos.append(q[i])
                uvs.append(uv[i])
                col.append((1, 1, 1))
    img = io.BytesIO()
    assets.atlas.save(img, "PNG")
    enc = lambda a: base64.b64encode(np.asarray(a, np.float32).tobytes()).decode()
    cams = []
    for c in sys.argv[5:]:
        p = c.split(":")
        cams.append({"name": p[0], "eye": list(map(float, p[1].split(","))), "at": list(map(float, p[2].split(","))),
                     "fov": float(p[3]) if len(p) > 3 else 50})
    Path(out).mkdir(parents=True, exist_ok=True)
    data = {"atlas": "data:image/png;base64," + base64.b64encode(img.getvalue()).decode(), "cams": cams,
            "layers": {k: [enc(v[0]), enc(v[1]), enc(v[2])] for k, v in buf.items()}}
    (Path(out) / "scene.json").write_text(json.dumps(data))
    subprocess.run(["node", str(Path(__file__).with_name("render.js")), str(Path(out).resolve()), str(Path(three).resolve())], check=True)
    (Path(out) / "scene.json").unlink()


if __name__ == "__main__":
    main()
