"""Shared helpers for Project Zero mob models built in Python.

A model is a tree of parts. Each part has a pivot offset, a rest rotation and boxes. The same
tree writes the Java LayerDefinition (createBodyLayer), lays out the UVs, paints the texture
through a per-material painter, and renders previews with a software rasterizer that follows
Minecraft's ModelPart.Cube UV rules (y down, front is -z, rotation order Z*Y*X).

Horns, antlers, ears and tusks must spread away from the head. With s = +1 on the left (+x) and -1 on the right:
  a part standing up (-y) leans out with zRot = s * +angle; a part pointing back (+z) with yRot = s * +angle;
  a part pointing forward (-z) with yRot = s * -angle. The opposite sign crosses the pair over the head.
tools/mobs/check_horns.py measures every pair in the generated Java.
"""
from __future__ import annotations

import math
from dataclasses import dataclass, field

import numpy as np
from PIL import Image


@dataclass
class Box:
    mat: str
    x: float; y: float; z: float
    w: float; h: float; d: float
    mirror: bool = False
    u: int = 0
    v: int = 0


@dataclass
class Part:
    name: str
    pivot: tuple = (0.0, 0.0, 0.0)
    rot: tuple = (0.0, 0.0, 0.0)
    boxes: list = field(default_factory=list)
    children: list = field(default_factory=list)

    def add(self, child: "Part") -> "Part":
        self.children.append(child)
        return child

    def box(self, mat, x, y, z, w, h, d, mirror=False):
        self.boxes.append(Box(mat, x, y, z, w, h, d, mirror))
        return self

    def walk(self):
        yield self
        for c in self.children:
            yield from c.walk()


def uv_size(b: Box):
    w, h, d = (math.ceil(b.w - 1e-6), math.ceil(b.h - 1e-6), math.ceil(b.d - 1e-6))
    return max(1, 2 * (w + d)), max(1, d + h)


def name_details(root: Part):
    """Names the detail parts that anatomy.py left unnamed ("?"): d0, d1, ... The animators never look those up."""
    n = 1 + max((int(p.name[1:]) for p in root.walk() if p.name[:1] == "d" and p.name[1:].isdigit()), default=-1)
    for p in root.walk():
        if p.name == "?":
            p.name, n = f"d{n}", n + 1
    n = sum(1 for p in root.walk() if p.name.startswith("blink"))
    for p in root.walk():                       # eyelids (anatomy.eyelid): client/life/CreatureLife finds them by this name
        if p.name == "?lid":
            p.name, n = f"blink{n}", n + 1


def pack(root: Part, tex_w: int, tex_h: int):
    """Shelf-packs every box's UV region. Raises if the texture is too small. Names the unnamed detail parts first."""
    name_details(root)
    boxes = [b for p in root.walk() for b in p.boxes]
    order = sorted(boxes, key=lambda b: -uv_size(b)[1])
    x = y = shelf = 0
    for b in order:
        bw, bh = uv_size(b)
        if x + bw > tex_w:
            x, y, shelf = 0, y + shelf + 1, 0
        if y + bh > tex_h:
            raise SystemExit(f"texture {tex_w}x{tex_h} too small")
        b.u, b.v = x, y
        x += bw + 1
        shelf = max(shelf, bh)
    return y + shelf


def face_regions(b: Box):
    """Texture rectangles for each face, with the axis mapping (Minecraft ModelPart.Cube)."""
    u, v, w, h, d = b.u, b.v, b.w, b.h, b.d
    f6, f7, f8, f9, f10, f11 = u, u + d, u + d + w, u + d + 2 * w, u + 2 * d + w, u + 2 * d + 2 * w
    f12, f13, f14 = v, v + d, v + d + h
    return {
        "top": (f7, f12, f8, f13),      # minY (visual top): u minX->maxX, v maxZ->minZ
        "bottom": (f8, f12, f9, f13),   # maxY (visual bottom): u minX->maxX, v maxZ->minZ
        "west": (f6, f13, f7, f14),     # minX: u maxZ->minZ, v minY->maxY
        "north": (f7, f13, f8, f14),    # minZ (front): u minX->maxX
        "east": (f8, f13, f10, f14),    # maxX: u minZ->maxZ
        "south": (f10, f13, f11, f14),  # maxZ (back): u maxX->minX
    }


# ---------------------------------------------------------------- Java output

def _f(v: float) -> str:
    s = f"{v:.3f}".rstrip("0").rstrip(".")
    if s in ("-0", ""):
        s = "0"
    return s + "F"


SPLIT = 1500   # boxes + parts in one method; well below the 64 KB of byte code Java allows


def java_layer(root: Part, tex_w: int, tex_h: int, indent="        ", name=None) -> str:
    """The body of a layer method. With a name, a model too large for one method continues in name_2(..), name_3(..)
    behind it, which get the parts they hang things on as arguments."""
    chunks, load = [[]], [0]
    lines = [f"{indent}MeshDefinition mesh = new MeshDefinition();",
             f"{indent}PartDefinition root = mesh.getRoot();"]

    def emit(part: Part, parent_var: str):
        var = "p_" + part.name
        cubes = "CubeListBuilder.create()"
        for b in part.boxes:
            cubes += (f"\n{indent}                .texOffs({b.u}, {b.v})"
                      + (".mirror()" if b.mirror else ".mirror(false)")
                      + f".addBox({_f(b.x)}, {_f(b.y)}, {_f(b.z)}, {_f(b.w)}, {_f(b.h)}, {_f(b.d)})")
        px, py, pz = part.pivot
        rx, ry, rz = part.rot
        pose = (f"PartPose.offsetAndRotation({_f(px)}, {_f(py)}, {_f(pz)}, {_f(rx)}, {_f(ry)}, {_f(rz)})")
        decl = f"PartDefinition {var} = " if part.children else ""
        if name and load[0] > SPLIT:
            chunks.append([])
            load[0] = 0
        load[0] += 1 + len(part.boxes)
        chunks[-1].append((var, parent_var, f"{indent}{decl}{parent_var}.addOrReplaceChild(\"{part.name}\", {cubes},\n{indent}        {pose});"))
        for c in part.children:
            emit(c, var)

    for c in root.children:
        emit(c, "root")
    lines += [line for _, _, line in chunks[0]]
    # what each chunk needs from the ones before it, including what it only hands on
    needs = []
    for i, chunk in enumerate(chunks):
        own = {var for var, _, _ in chunk}
        later = needs_after(chunks, i + 1)
        needs.append(sorted(({parent for _, parent, _ in chunk} | later) - own))
    if len(chunks) > 1:
        lines.append(f"{indent}{name}_2({', '.join(needs[1])});")
    lines.append(f"{indent}return LayerDefinition.create(mesh, {tex_w}, {tex_h});")
    for i, chunk in enumerate(chunks[1:], 1):
        lines.append(f"    }}\n\n    private static void {name}_{i + 1}({', '.join('PartDefinition ' + n for n in needs[i])}) {{")
        lines += [line for _, _, line in chunk]
        if i + 1 < len(chunks):
            lines.append(f"{indent}{name}_{i + 2}({', '.join(needs[i + 1])});")
    return "\n".join(lines)


def needs_after(chunks, i):
    """Parts that chunk i and those after it use but do not make themselves."""
    made, used = set(), set()
    for chunk in chunks[i:]:
        for var, parent, _ in chunk:
            if parent not in made:
                used.add(parent)
            made.add(var)
    return used


# ---------------------------------------------------------------- rendering

def rot_matrix(rx, ry, rz):
    cx, sx, cy, sy, cz, sz = math.cos(rx), math.sin(rx), math.cos(ry), math.sin(ry), math.cos(rz), math.sin(rz)
    Rx = np.array([[1, 0, 0], [0, cx, -sx], [0, sx, cx]])
    Ry = np.array([[cy, 0, sy], [0, 1, 0], [-sy, 0, cy]])
    Rz = np.array([[cz, -sz, 0], [sz, cz, 0], [0, 0, 1]])
    return Rz @ Ry @ Rx


def world_transforms(root: Part, pose: dict, root_offset=(0, 0, 0)):
    """Returns {part name: (R, t)} mapping part-local pixels to model pixels. pose[name] = (drx, dry, drz)
    added to the rest rotation, or a dict with 'rot' and/or 'pivot' overrides."""
    out = {}

    def rec(part, R, t):
        p = pose.get(part.name, {})
        if isinstance(p, tuple):
            p = {"drot": p}
        pivot = np.array(p.get("pivot", part.pivot), float)
        rot = list(p.get("rot", part.rot))
        for i, dv in enumerate(p.get("drot", (0, 0, 0))):
            rot[i] += dv
        Rl = rot_matrix(*rot)
        if "scale" in p:   # ModelPart x/y/zScale: applied after the rotation, inherited by children
            Rl = Rl @ np.diag(np.array(p["scale"], float))
        Rw = R @ Rl
        tw = t + R @ pivot
        out[part.name] = (Rw, tw)
        for c in part.children:
            rec(c, Rw, tw)

    for c in root.children:
        rec(c, np.eye(3), np.array(root_offset, float))
    return out


def point(transforms, part_name, local):
    R, t = transforms[part_name]
    return t + R @ np.array(local, float)


def render(root: Part, tex: Image.Image, pose: dict, view=(35, -30), size=(900, 700), scale=7.0,
           root_offset=(0, 0, 0), bg=(150, 170, 190), center=None, ground=True):
    """Orthographic software render. view = (yaw deg, pitch deg). Model pixels, y down."""
    tw_, th_ = tex.size
    texa = np.asarray(tex.convert("RGBA")).astype(np.float32)
    W, H = size
    img = np.zeros((H, W, 3), np.float32)
    img[:] = bg
    zbuf = np.full((H, W), np.inf, np.float32)
    trans = world_transforms(root, pose, root_offset)
    yaw, pitch = math.radians(view[0]), math.radians(view[1])
    # camera: rotate world (x right, y down, z toward viewer is +z... ) -> screen
    Cy = rot_matrix(0, yaw, 0)
    Cx = rot_matrix(pitch, 0, 0)
    C = Cx @ Cy
    if center is None:
        center = np.array([0, 12, 0], float)
    light = np.array([0.3, -1.0, -0.5]); light /= np.linalg.norm(light)

    def proj(P):
        Q = (C @ (P - center).T).T
        sx = W / 2 + Q[:, 0] * scale      # camera sits in front (-z) looking +z, so model +x is screen right
        sy = H / 2 + Q[:, 1] * scale
        return sx, sy, Q[:, 2]

    if ground:
        g = np.mgrid[-60:60:0.25, -60:60:0.25].reshape(2, -1).T
        P = np.c_[g[:, 0], np.full(len(g), 24.0), g[:, 1]]
        sx, sy, sz = proj(P)
        ix, iy = sx.astype(int), sy.astype(int)
        ok = (ix >= 0) & (ix < W) & (iy >= 0) & (iy < H)
        chk = ((np.floor(g[:, 0] / 16) + np.floor(g[:, 1] / 16)) % 2)[ok]
        col = np.where(chk[:, None] > 0, [96, 120, 84], [104, 128, 90])
        zb = sz[ok]
        sel = zb < zbuf[iy[ok], ix[ok]]
        img[iy[ok][sel], ix[ok][sel]] = col[sel]
        zbuf[iy[ok][sel], ix[ok][sel]] = zb[sel]

    for part in root.walk():
        if part.name not in trans or part.name.startswith("blink"):      # eyelids are open at rest
            continue
        R, t = trans[part.name]
        for b in part.boxes:
            x0, y0, z0 = b.x, b.y, b.z
            x1, y1, z1 = x0 + b.w, y0 + b.h, z0 + b.d
            regs = face_regions(b)
            faces = {
                "top": ((x0, y0, z1), (x1 - x0, 0, 0), (0, 0, z0 - z1), (0, -1, 0)),
                "bottom": ((x0, y1, z1), (x1 - x0, 0, 0), (0, 0, z0 - z1), (0, 1, 0)),
                "west": ((x0, y0, z1), (0, 0, z0 - z1), (0, y1 - y0, 0), (-1, 0, 0)),
                "north": ((x0, y0, z0), (x1 - x0, 0, 0), (0, y1 - y0, 0), (0, 0, -1)),
                "east": ((x1, y0, z0), (0, 0, z1 - z0), (0, y1 - y0, 0), (1, 0, 0)),
                "south": ((x1, y0, z1), (x0 - x1, 0, 0), (0, y1 - y0, 0), (0, 0, 1)),
            }
            for fname, (o, du, dv, n) in faces.items():
                lu, lv = np.linalg.norm(du), np.linalg.norm(dv)
                if lu < 1e-6 or lv < 1e-6:
                    continue
                ru0, rv0, ru1, rv1 = regs[fname]
                if b.mirror and fname in ("west", "east"):
                    pass
                nu = max(2, int(lu * scale * 1.6)); nv = max(2, int(lv * scale * 1.6))
                a = (np.arange(nu) + 0.5) / nu
                c = (np.arange(nv) + 0.5) / nv
                A, Cc = np.meshgrid(a, c)
                A, Cc = A.ravel(), Cc.ravel()
                au = 1 - A if b.mirror else A
                if b.mirror and fname in ("west", "east"):
                    # mirrored boxes swap the west/east texture regions
                    other = "east" if fname == "west" else "west"
                    ru0, rv0, ru1, rv1 = regs[other]
                tu = ru0 + au * (ru1 - ru0)
                tv = rv0 + Cc * (rv1 - rv0)
                ti = np.clip(tu.astype(int), 0, tw_ - 1)
                tj = np.clip(tv.astype(int), 0, th_ - 1)
                col = texa[tj, ti]
                keep = col[:, 3] > 25
                if not keep.any():
                    continue
                o_, du_, dv_ = np.array(o, float), np.array(du, float), np.array(dv, float)
                P = o_ + A[:, None] * du_ + Cc[:, None] * dv_
                P = (R @ P.T).T + t
                nw = R @ np.array(n, float)
                shade = 0.55 + 0.45 * abs(float(nw @ -light))
                sx, sy, sz = proj(P[keep])
                cc = col[keep][:, :3] * shade
                for ox in (0, 1):
                    for oy in (0, 1):
                        ix, iy = (sx + ox * 0.5).astype(int), (sy + oy * 0.5).astype(int)
                        ok = (ix >= 0) & (ix < W) & (iy >= 0) & (iy < H)
                        ixo, iyo, zz, cco = ix[ok], iy[ok], sz[ok], cc[ok]
                        order = np.argsort(-zz)
                        ixo, iyo, zz, cco = ixo[order], iyo[order], zz[order], cco[order]
                        sel = zz < zbuf[iyo, ixo] + 1e-3
                        zbuf[iyo[sel], ixo[sel]] = zz[sel]
                        img[iyo[sel], ixo[sel]] = cco[sel]
    return Image.fromarray(np.clip(img, 0, 255).astype(np.uint8))
