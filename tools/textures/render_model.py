"""Tiny orthographic renderer for Minecraft block models, for texture previews.

Usage from the repo root:
    python tools/textures/render_model.py out.png projectzero:block/awakening_stone@0,0,0 ...

Each argument after the output path is a model id placed at a block position. It supports
`elements` with from/to, per-face uv, element rotation (one axis, any angle), `#texture`
references through `parent` chains inside this mod, animated textures (first frame) and
alpha cutout/translucency. It is a preview tool, not a faithful copy of the game renderer.
"""
from __future__ import annotations

import json
import math
import sys
from pathlib import Path

import numpy as np
from PIL import Image

ASSETS = Path("src/main/resources/assets/projectzero")
FACE_DIRS = {"north": (0, 0, -1), "south": (0, 0, 1), "east": (1, 0, 0),
             "west": (-1, 0, 0), "up": (0, 1, 0), "down": (0, -1, 0)}
SHADE = {"up": 1.0, "down": 0.5, "north": 0.8, "south": 0.8, "east": 0.6, "west": 0.6}

CUBE_ALL = {"elements": [{"from": [0, 0, 0], "to": [16, 16, 16],
                          "faces": {f: {"texture": "#all"} for f in FACE_DIRS}}]}
CUBE_COLUMN = {"elements": [{"from": [0, 0, 0], "to": [16, 16, 16], "faces": {
    "up": {"texture": "#end"}, "down": {"texture": "#end"},
    **{f: {"texture": "#side"} for f in ("north", "south", "east", "west")}}}]}
BUILTIN = {"minecraft:block/cube_all": CUBE_ALL, "minecraft:block/cube_column": CUBE_COLUMN,
           "minecraft:block/block": {}, "minecraft:block/cube": {}}


def load_model(mid):
    if mid in BUILTIN:
        return dict(BUILTIN[mid])
    ns, path = mid.split(":") if ":" in mid else ("minecraft", mid)
    if ns != "projectzero":
        raise SystemExit(f"cannot load {mid}")
    model = json.loads((ASSETS / "models" / f"{path}.json").read_text())
    if "parent" in model:
        parent = load_model(model["parent"])
        tex = {**parent.get("textures", {}), **model.get("textures", {})}
        merged = {**parent, **model, "textures": tex}
        if "elements" not in model and "elements" in parent:
            merged["elements"] = parent["elements"]
        return merged
    return model


_tex_cache = {}


def load_texture(ref, textures):
    seen = 0
    while ref.startswith("#"):
        ref = textures.get(ref[1:], "")
        seen += 1
        if seen > 8:
            break
    if ref in _tex_cache:
        return _tex_cache[ref]
    if ref.startswith("minecraft:") or not ref:
        arr = np.full((16, 16, 4), (128, 128, 128, 255), np.uint8)
    else:
        ns, p = ref.split(":")
        im = Image.open(ASSETS / "textures" / f"{p}.png").convert("RGBA")
        w = im.size[0]
        arr = np.array(im.crop((0, 0, w, w)))
    _tex_cache[ref] = arr
    return arr


def default_uv(face, a, b):
    x0, y0, z0 = a
    x1, y1, z1 = b
    return {"north": [16 - x1, 16 - y1, 16 - x0, 16 - y0], "south": [x0, 16 - y1, x1, 16 - y0],
            "east": [16 - z1, 16 - y1, 16 - z0, 16 - y0], "west": [z0, 16 - y1, z1, 16 - y0],
            "up": [x0, z0, x1, z1], "down": [x0, 16 - z1, x1, 16 - z0]}[face]


def face_quad(face, a, b):
    """Corners in order: top-left, top-right, bottom-left (in texture space)."""
    x0, y0, z0 = a
    x1, y1, z1 = b
    return {
        "north": ((x1, y1, z0), (x0, y1, z0), (x1, y0, z0)),
        "south": ((x0, y1, z1), (x1, y1, z1), (x0, y0, z1)),
        "east": ((x1, y1, z1), (x1, y1, z0), (x1, y0, z1)),
        "west": ((x0, y1, z0), (x0, y1, z1), (x0, y0, z0)),
        "up": ((x0, y1, z0), (x1, y1, z0), (x0, y1, z1)),
        "down": ((x0, y0, z1), (x1, y0, z1), (x0, y0, z0)),
    }[face]


def rotate(p, rot):
    if not rot:
        return p
    o = rot["origin"]
    ang = math.radians(rot["angle"])
    c, s = math.cos(ang), math.sin(ang)
    x, y, z = p[0] - o[0], p[1] - o[1], p[2] - o[2]
    ax = rot["axis"]
    if ax == "x":
        y, z = y * c - z * s, y * s + z * c
    elif ax == "y":
        x, z = x * c + z * s, -x * s + z * c
    else:
        x, y = x * c - y * s, x * s + y * c
    return (x + o[0], y + o[1], z + o[2])


class Camera:
    def __init__(self, yaw=45, pitch=30, scale=6.0, size=(900, 900), center=(0.5, 1.2, 0.5)):
        self.yaw, self.pitch, self.scale = math.radians(yaw), math.radians(pitch), scale
        self.w, self.h = size
        self.center = center
        cy, sy = math.cos(self.yaw), math.sin(self.yaw)
        cp, sp = math.cos(self.pitch), math.sin(self.pitch)
        # camera looks from (+x,+z) side downward
        self.right = np.array([cy, 0, -sy])
        fwd = np.array([-sy * cp, -sp, -cy * cp])
        self.fwd = fwd
        self.up = np.cross(self.right, fwd)
        self.light = np.array([-0.35, 1.0, -0.2])

    def project(self, p):
        q = np.array(p, float) - np.array(self.center) * 16
        sx = q @ self.right * self.scale + self.w / 2
        sy = -(q @ self.up) * self.scale + self.h / 2
        depth = q @ self.fwd
        return sx, sy, depth


def render(placements, out, cam=None, bg=(34, 38, 48)):
    cam = cam or Camera()
    color = np.zeros((cam.h, cam.w, 3), float)
    color[:] = bg
    zbuf = np.full((cam.h, cam.w), np.inf)
    quads = []
    for mid, pos in placements:
        model = load_model(mid)
        textures = model.get("textures", {})
        for el in model.get("elements", []):
            a, b = el["from"], el["to"]
            rot = el.get("rotation")
            for face, fd in el["faces"].items():
                tex = load_texture(fd["texture"], textures)
                uv = fd.get("uv") or default_uv(face, a, b)
                corners = [rotate(c, rot) for c in face_quad(face, a, b)]
                corners = [(c[0] + pos[0] * 16, c[1] + pos[1] * 16, c[2] + pos[2] * 16) for c in corners]
                quads.append((corners, tex, uv, fd.get("rotation", 0), face, el.get("shade", True)))
    render_quads(quads, out, cam, bg)


def render_quads(quads, out, cam, bg=(34, 38, 48)):
    color = np.zeros((cam.h, cam.w, 3), float)
    color[:] = bg
    zbuf = np.full((cam.h, cam.w), np.inf)
    quads.sort(key=lambda q: -sum(cam.project(c)[2] for c in q[0]))
    for corners, tex, uv, urot, face, shade_on in quads:
        p0, p1, p2 = [np.array(cam.project(c)) for c in corners]
        e1, e2 = p1 - p0, p2 - p0
        det = e1[0] * e2[1] - e1[1] * e2[0]
        if abs(det) < 1e-6:
            continue
        # back-face culling via normal vs view
        n = -np.cross(np.array(corners[1]) - corners[0], np.array(corners[2]) - corners[0])
        if n @ cam.fwd >= 0:
            continue
        pts = [p0, p1, p2, p1 + e2]
        xs = [p[0] for p in pts]
        ys = [p[1] for p in pts]
        x0, x1 = max(int(min(xs)), 0), min(int(max(xs)) + 1, cam.w)
        y0, y1 = max(int(min(ys)), 0), min(int(max(ys)) + 1, cam.h)
        if x0 >= x1 or y0 >= y1:
            continue
        gx, gy = np.meshgrid(np.arange(x0, x1) + 0.5, np.arange(y0, y1) + 0.5)
        dx, dy = gx - p0[0], gy - p0[1]
        s = (dx * e2[1] - dy * e2[0]) / det
        t = (e1[0] * dy - e1[1] * dx) / det
        inside = (s >= 0) & (s < 1) & (t >= 0) & (t < 1)
        if not inside.any():
            continue
        depth = p0[2] + s * (p1[2] - p0[2]) + t * (p2[2] - p0[2])
        su, tv = s, t
        for _ in range(int(urot) // 90 % 4):
            su, tv = tv, 1 - su
        th, tw = tex.shape[:2]
        u = uv[0] + su * (uv[2] - uv[0])
        v = uv[1] + tv * (uv[3] - uv[1])
        ui = np.clip((u / 16 * tw).astype(int), 0, tw - 1)
        vi = np.clip((v / 16 * th).astype(int), 0, th - 1)
        rgba = tex[vi, ui].astype(float)
        alpha = rgba[..., 3] / 255
        nn = n / (np.linalg.norm(n) + 1e-9)
        lam = 0.55 + 0.45 * max(0.0, nn @ (cam.light / np.linalg.norm(cam.light)))
        light = lam if shade_on else 1.0
        rgb = rgba[..., :3] * light
        reg = zbuf[y0:y1, x0:x1]
        mask = inside & (alpha > 0.02) & (depth < reg)
        opaque = mask & (alpha > 0.98)
        sub_c = color[y0:y1, x0:x1]
        sub_c[opaque] = rgb[opaque]
        reg[opaque] = depth[opaque]
        trans = mask & ~opaque
        sub_c[trans] = sub_c[trans] * (1 - alpha[trans, None]) + rgb[trans] * alpha[trans, None]
    Image.fromarray(np.clip(color, 0, 255).astype(np.uint8)).save(out)


if __name__ == "__main__":
    out = sys.argv[1]
    places = []
    for arg in sys.argv[2:]:
        mid, _, pos = arg.partition("@")
        places.append((mid, tuple(int(v) for v in pos.split(",")) if pos else (0, 0, 0)))
    render(places, out)
