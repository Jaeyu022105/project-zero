"""Nithrak, the Root-Gnawer (DESIGN-DOCUMENT §22e): model, textures, drop icon and previews.

Run from the repo root:  python3 tools/mobs/nithrak.py [--preview DIR]

Writes client/mob/NithrakRig.java, textures/entity/nithrak.png, textures/entity/nithrak_glow.png and
textures/item/nithrak_scale.png. NithrakRenderer places the pieces: one head, NithrakRules.LINKS body links
(three kinds in turn), a pair of digging claws and the tail spike.

Every piece is built around its own origin with the nose toward -z, up toward -y and 1 px = NithrakRules.PX
blocks. The look: a wingless wyrm turned to stone by the tree it ate. Basalt columns for scales, amethyst
breaking out along the back, two huge gnawing tusks, a beard of torn roots.
"""
from __future__ import annotations

import math
import random
import sys
from pathlib import Path

import numpy as np
from PIL import Image

sys.path.insert(0, str(Path(__file__).parent))
import anatomy as A  # noqa: E402
from anatomy import kid  # noqa: E402
from mobmodel import Part, face_regions, java_layer, pack, render, rot_matrix, world_transforms  # noqa: E402
from rainmane import bx, face_axes, lerp, noise, sides  # noqa: E402

ROOT = Path(__file__).resolve().parents[2]
JAVA = ROOT / "src/main/java/com/projectzero/client/mob/NithrakRig.java"
TEX = ROOT / "src/main/resources/assets/projectzero/textures"
W, H = 1024, 512
BEARD_LINKS = 3
BEARDS = 5

PAL = {   # base, light, dark
    "stone": ((74, 74, 84), (128, 126, 138), (34, 33, 42)),
    "slab": ((96, 95, 104), (156, 153, 164), (48, 47, 56)),
    "hide": ((46, 38, 56), (78, 64, 92), (22, 17, 29)),
    "belly": ((126, 114, 122), (170, 156, 160), (76, 66, 78)),
    "crystal": ((142, 92, 206), (226, 190, 255), (78, 42, 138)),
    "tooth": ((214, 202, 178), (246, 238, 220), (142, 124, 104)),
    "mouth": ((96, 34, 74), (160, 66, 112), (44, 12, 36)),
    "root": ((92, 78, 74), (134, 116, 106), (48, 38, 38)),
    "eye": ((214, 132, 255), (255, 240, 255), (124, 46, 186)),
}


def shard(parent, name, pivot, rot, length, width):
    """An amethyst crystal: a thick foot, a narrower shaft and a point, growing toward -y."""
    p = parent.add(Part(name, pivot, rot))
    w = width / 2
    p.box("crystal", -w, -length * 0.55, -w, width, length * 0.55 + 1.5, width)
    p.box("crystal", -w * 0.68, -length * 0.85, -w * 0.68, width * 0.68, length * 0.35, width * 0.68)
    p.box("crystal", -w * 0.34, -length, -w * 0.34, width * 0.34, length * 0.2, width * 0.34)
    return p


def build_head():
    root = Part("root")
    h = root.add(Part("head"))
    h.box("hide", -8, -6, -12, 16, 11, 14)
    h.box("hide", -7, -5.5, 0, 14, 11, 7)
    # a wedge of stone plates, each lying over the next, for driving through rock
    h.box("stone", -9, -8.5, -10, 18, 5, 12)
    h.box("slab", -7.2, -9.6, -7, 14.4, 2.2, 9)
    h.box("stone", -7.4, -7.2, -17, 14.8, 5.4, 8)
    h.box("stone", -6.2, -5.8, -24, 12.4, 5.6, 8)
    h.box("slab", -4.6, -6.8, -22, 9.2, 1.8, 12)
    h.box("stone", -5.2, -4.4, -28, 10.4, 5.0, 5)
    h.box("slab", -3.2, -5.6, -29, 6.4, 3.2, 4)
    h.box("hide", -5.6, -1.6, -27, 11.2, 3.4, 18)
    h.box("mouth", -4.6, 1.6, -26, 9.2, 0.9, 20)
    for nm, s, m in sides():
        bx(h, "stone", s, 6.6, -4.8, -13, 4.0, 8.6, 11, m)                         # cheek slabs
        bx(h, "slab", s, 9.2, -3.4, -10, 2.2, 6.0, 9, m)
        bx(h, "slab", s, 4.6, -8.0, -19, 4.6, 3.0, 7.5, m)                         # heavy brow
        A.eye(h, s, (6.9, -4.0, -17.6), 3.6, 2.2, ("hide", "eye"), yaw=0.62, tilt=0.26, brow="slab", slit="hide", deep=1.6)     # two eyes a side
        A.eye(h, s, (5.7, -3.0, -24.2), 2.4, 1.5, ("hide", "eye"), yaw=0.60, tilt=0.20, brow="stone", slit="hide", deep=1.2)
        nb = kid(h, (s * 2.9, -3.2, -28.2), (0.15, s * -0.3, 0))                    # flared nostrils
        nb.box("slab", -1.6, -1.3, -0.9, 3.2, 2.2, 3.0, m)
        nb.box("hide", -0.9, -0.8, -1.15, 1.8, 1.1, 0.6, m)
        for k in range(4):                                                         # broken plates along the muzzle and cheek
            q = kid(h, (s * (5.9 + 0.5 * k), 0.2 + 0.2 * k, -23 + k * 4.2), (0.05, s * -0.10, s * (0.10 - 0.05 * k)))
            bx(q, "slab" if k % 2 else "stone", s, -0.8, -1.6, -1.8, 1.9, 3.0, 3.8, m)
        for k in range(5):                                                         # chipped lip teeth between the great ones
            q = kid(h, (s * 4.9, 1.2, -23.8 + k * 3.4), (0.12, 0, s * -0.16))
            q.box("tooth", -0.7, 0, -0.7, 1.4, 2.6 - 0.2 * k, 1.4, m)
            q.box("tooth", -0.4, 2.0 - 0.2 * k, -0.4, 0.8, 1.6, 0.8, m)
        # the gnawing tusks: broad chisels that hang past the lower jaw
        t = h.add(Part(f"{nm}_tusk", (s * 2.7, 0.6, -26.2), (-0.16, 0, s * -0.08)))
        t.box("tooth", -1.9, 0, -1.7, 3.8, 6.5, 3.2, m)
        t.box("tooth", -1.6, 6, -1.5, 3.2, 4.5, 2.4, m)
        t.box("tooth", -1.3, 10, -1.3, 2.6, 1.8, 1.3, m)
        for k in range(4):
            bx(h, "tooth", s, 4.0, 1.6, -22 + k * 3.6, 1.3, 2.8 - 0.4 * k, 1.7, m)
        # crown of crystal swept back off the skull, longest in the middle
        for k, (px, pz, ln, wd, back, out) in enumerate(((2.6, -2, 17, 4.2, 0.95, 0.12), (6.2, -4, 14, 3.6, 0.85, 0.50),
                                                         (8.8, -7, 10, 3.0, 0.80, 0.95), (4.2, -11, 7, 2.4, 0.60, 0.30))):
            shard(h, f"{nm}_crown{k}", (s * px, -7.6 + max(0, k - 0.5) * 0.8, pz), (-back, 0, s * out), ln, wd)
    jaw = h.add(Part("jaw", (0, 3.0, -7), (0.06, 0, 0)))
    jaw.box("hide", -6.6, -0.6, -6, 13.2, 5.6, 8)
    jaw.box("stone", -5.8, 0.6, -18, 11.6, 4.6, 13)
    jaw.box("slab", -4.4, 1.4, -22, 8.8, 4.4, 6)
    jaw.box("belly", -3.6, 4.8, -17, 7.2, 1.4, 15)
    jaw.box("mouth", -4.4, 0.0, -17.6, 8.8, 0.9, 15)
    for nm, s, m in sides():
        for k in range(4):
            bx(jaw, "tooth", s, 3.8, -2.4 + 0.3 * k, -19.6 + k * 3.6, 1.4, 3.6 - 0.3 * k, 1.8, m)
        bx(jaw, "slab", s, 5.4, -1.0, -11, 2.2, 5.0, 10, m)
    # a beard of torn roots still caught in its teeth
    for b in range(BEARDS):
        x = (b - 2) * 2.3
        parent, piv, rot = jaw, (x, 5.4, -15 + abs(b - 2) * 3.2), (0.5, 0, x * -0.05)
        for k in range(BEARD_LINKS):
            r = 1.05 - 0.28 * k
            q = parent.add(Part(f"beard{b}_{k}", piv, rot))
            q.box("root", -r, -0.4, -r, 2 * r, 5.4 - abs(b - 2) * 0.7, 2 * r)
            parent, piv, rot = q, (0, 4.6 - abs(b - 2) * 0.7, 0), (0.16, 0, 0)
    return root


def build_body(kind):
    """One link: a dark core under basalt columns of uneven height. Kinds differ in columns and crystals."""
    root = Part("root")
    b = root.add(Part("link"))
    for w, h, z, d in ((18, 11, -5.4, 10.8), (12, 16, -5.3, 10.6), (15.6, 14, -5.5, 11.0)):                  # the worm itself, round and muscled
        b.box("hide", -w / 2, -h / 2, z, w, h, d)
    for z in (-3.2, 2.2):
        for w, h in ((18.8, 10.4), (15.8, 14.6)):
            b.box("hide", -w / 2, -h / 2 + 0.3, z, w, h, 1.6)
    for i in range(4):                                                        # belly scutes lapping back, rough for grip
        q = kid(b, (0, 7.2, -5.4 + i * 2.6), (0.12, 0, 0))
        q.box("belly", -5.6, -0.6, 0, 11.2, 2.0, 2.9)
        for s in (1, -1):
            kid(q, (s * 5.2, 0, 0), (0, 0, s * -0.55)).box("belly", -1.8, -0.8, 0.1, 3.6, 1.8, 2.7)
            q.box("tooth", s * 3.2 - 0.6, 1.0, 1.4, 1.2, 0.9, 1.2)
    rng = random.Random(70 + kind)
    # basalt columns ringing the back and flanks: each a hexagonal-looking prism of its own length, broken off uneven
    n = 11
    for i in range(n):
        a = (i - (n - 1) / 2) * 0.36
        lift = rng.uniform(0.0, 1.4) + (0.6 if abs(a) < 0.5 else 0)
        rx, ry = 9.0, 8.2
        q = kid(b, (math.sin(a) * rx, -math.cos(a) * ry, 0), (0, 0, a))
        w = 3.5 - 0.25 * abs(a)
        z0, z1 = -5.2 + rng.uniform(-0.6, 0.9), 5.2 + rng.uniform(-0.6, 0.9)
        m = "slab" if (i + kind) % 3 == 0 else "stone"
        q.box(m, -w / 2, -2.0 - lift, z0, w, 3.6 + lift, z1 - z0)
        q.box(m, -w * 0.32, -2.7 - lift, z0 + 0.5, w * 0.64, 1.0, z1 - z0 - 1.2)
        cut = rng.uniform(-2.5, 2.5)                                             # the column's cross joint, one half standing prouder
        q.box("slab" if m == "stone" else "stone", -w / 2 - 0.2, -2.5 - lift, cut, w + 0.4, 2.2, rng.uniform(2.0, 3.6))
        if i % 3 == kind:
            c = kid(q, (0, -2.6 - lift, rng.uniform(-2, 2)), (-0.6, 0, 0))
            shard(c, "?", (0, 0, 0), (0, 0, 0.35 * (-1) ** i), rng.uniform(2.8, 4.4), 1.4)
    for s in (1, -1):
        for k in range(2):                                                     # stubby gripping hooks low on each side
            q = kid(b, (s * 8.0, 4.8, -3.0 + k * 5.2), (0.5, 0, s * 1.0))
            q.box("tooth", -0.8, 0, -0.8, 1.6, 2.4, 1.6)
            kid(q, (0, 2.2, 0), (0.5, 0, s * 0.4)).box("tooth", -0.5, 0, -0.5, 1.0, 2.0, 1.0)
        for k in range(2):                                                     # torn roots caught between the columns
            q, pv, rt = b, (s * (6.6 + k * 2.2), -7.0 + k * 5.4, 1.0 - 2 * k), (0.9, 0, s * -0.6)
            for j in range(3):
                q = kid(q, pv, rt)
                q.box("root", -0.45 + 0.1 * j, 0, -0.45 + 0.1 * j, 0.9 - 0.2 * j, 3.4, 0.9 - 0.2 * j)
                pv, rt = (0, 3.2, 0), (0.3 * (-1) ** (j + kind), 0, s * 0.25)
    for nm, s, m in sides():
        if kind == 0:
            shard(b, f"{nm}_spine", (s * 4.6, -9.6, 0.5), (-0.62, 0, s * 0.42), 9, 3.0)
            shard(b, f"{nm}_spine2", (s * 6.6, -8.4, 1.4), (-0.8, 0, s * 0.8), 6, 2.0)
        elif kind == 2:
            shard(b, f"{nm}_flank", (s * 9.6, -4.4, 0), (-0.75, 0, s * 1.25), 7, 2.6)
            shard(b, f"{nm}_flank2", (s * 9.2, -1.6, 1.6), (-0.9, 0, s * 1.5), 4.6, 1.8)
    if kind == 0:
        shard(b, "ridge", (0, -10.6, 1.0), (-0.72, 0, 0), 14, 4.0)
        shard(b, "ridge2", (0.6, -10.4, -1.6), (-0.5, 0, 0.15), 7, 2.4)
    elif kind == 1:
        shard(b, "ridge", (0, -11.0, 1.0), (-0.80, 0, 0), 8, 2.8)
        for s in (1, -1):
            shard(b, "?", (s * 1.8, -10.6, 0.2), (-0.7, 0, s * 0.4), 5, 1.8)
    return root


def build_claw():
    """A pair of digging forelegs: a short arm and a broad shovel of four stone claws."""
    root = Part("root")
    for nm, s, m in sides():
        u = root.add(Part(f"{nm}_arm"))
        for w, d, y, h in ((6.4, 5.0, -3.0, 6.0), (5.0, 6.6, -3.0, 6.0), (5.0, 4.4, 2.4, 5.6), (4.0, 5.4, 2.4, 5.6)):
            u.box("hide", -w / 2, y, -d / 2, w, h, d, m)
        for i in range(3):                                                    # shoulder plates lapping down the arm
            q = kid(u, (s * (2.2 - 0.2 * i), -3.4 + i * 3.0, 0), (0, 0, s * -0.16))
            bx(q, "slab" if i % 2 else "stone", s, -1.4, -1.0, -3.8 + 0.3 * i, 3.2, 3.6, 7.6 - 0.6 * i, m)
            bx(q, "stone" if i % 2 else "slab", s, 0.6, -1.7, -2.4 + 0.3 * i, 1.6, 1.4, 4.8 - 0.6 * i, m)
        shard(u, "?", (s * 2.4, -3.6, 1.2), (-0.5, 0, s * 0.7), 5.0, 1.8)
        f = u.add(Part(f"{nm}_fore", (0, 7.4, 0)))
        for a, c in ((1, 0.7), (0.7, 1)):
            f.box("hide", -2.8 * a, -1.8, -2.8 * c, 5.6 * a, 4.4, 5.6 * c, m)
            f.box("hide", -2.3 * a, 1.8, -2.4 * c, 4.6 * a, 5.6, 4.8 * c, m)
        for i in range(3):
            q = kid(f, (s * 1.8, -1.4 + i * 2.6, -0.2), (0, 0, s * -0.12))
            bx(q, "stone" if i % 2 else "slab", s, -1.2, -0.6, -3.2, 2.8, 3.0, 6.2, m)
        kid(f, (0, -0.6, 2.8), (-1.9, 0, 0)).box("tooth", -0.7, -3.4, -0.7, 1.4, 3.6, 1.4, m)       # elbow spur
        p = f.add(Part(f"{nm}_palm", (0, 6.6, 0)))
        p.box("hide", -3.6, -1.0, -3.4, 7.2, 2.8, 6.6, m)
        for i in range(3):                                                    # knuckle plates over the shovel
            kid(p, (0, -1.2, -2.6 + i * 2.2), (0.14, 0, 0)).box("slab" if i % 2 else "stone", -3.8 + 0.3 * i, -0.7, -1.2, 7.6 - 0.6 * i, 1.6, 2.6, m)
        for k in range(4):
            c = p.add(Part(f"{nm}_claw{k}", ((k - 1.5) * 2.1, 0.2, -3.8), (0.20, (1.5 - k) * 0.16, 0)))
            c.box("stone", -1.15, -1.5, -1.6, 2.3, 3.0, 2.6, m)
            c.box("tooth", -1.0, -1.0, -4.4, 2.0, 2.2, 3.6, m)
            q = kid(c, (0, 0, -4.0), (0.16, 0, 0))
            q.box("tooth", -0.8, -0.8, -2.6, 1.6, 1.8, 3.0, m)
            q.box("tooth", -0.3, -1.1, -2.2, 0.6, 0.5, 5.6, m)
            kid(q, (0, 0, -2.3), (0.20, 0, 0)).box("tooth", -0.5, -0.5, -2.2, 1.0, 1.2, 2.5, m)
        kid(p, (s * -3.6, 0.6, -0.4), (0.3, s * 0.7, 0)).box("tooth", -0.7, -0.7, -4.4, 1.4, 1.5, 4.8, m)      # dewclaw
    return root


def build_tail():
    root = Part("root")
    t = root.add(Part("tip"))
    for z, d, w, h in ((-5, 6, 14.4, 13.0), (0, 6, 12.6, 11.4), (5, 6, 10.4, 9.4), (10, 5.6, 8.2, 7.4), (14.4, 4.4, 6.4, 6.0)):
        for a, c in ((1, 0.62), (0.62, 1), (0.84, 0.84)):
            t.box("hide", -w * a / 2, -h * c / 2, z + a * 0.3, w * a, h * c, d)
        rng = random.Random(int(z * 7) + 90)
        n = 7
        for i in range(n):                                                    # columns shrinking toward the end, ring behind ring
            a = (i - 3) * 0.56
            q = kid(t, (math.sin(a) * w * 0.47, -math.cos(a) * h * 0.47, z), (-0.10, 0, 0))
            q.rot = (0, 0, a)
            cw = w * 0.24
            m = "slab" if (i + int(z)) % 3 == 0 else "stone"
            q.box(m, -cw / 2, -1.2 - rng.uniform(0, 0.8), rng.uniform(-0.5, 0.5), cw, 2.4, d - 0.5)
            q.box(m, -cw * 0.3, -2.1, 0.8, cw * 0.6, 1.0, d * 0.55)
            if i % 2 == 0 and z > -5:
                shard(q, "?", (0, -1.4, d * 0.5), (-0.9, 0, 0), 2.6 + rng.uniform(0, 1.6), 1.2)
        q = kid(t, (0, h * 0.46, z), (0.08, 0, 0))
        q.box("belly", -w * 0.32, -0.3, 0, w * 0.64, 1.3, d - 0.4)
    # it ends in a mace of crystal
    for k in range(6):
        a = k * math.pi / 3
        q = t.add(Part(f"mace{k}", (0, 0, 15), (0, 0, a)))
        shard(q, f"mace{k}_s", (0, -2.4, 0), (-0.85 if k % 2 else -0.55, 0, 0), 13 if k % 2 else 10, 3.4)
        shard(q, "?", (0.8, -2.4, 0.6), (-0.7 if k % 2 else -0.95, 0, 0.45), 7, 2.0)
        q.box("stone", -1.6, -3.8, -1.6, 3.2, 2.2, 3.4)                         # the stone setting they grow from
    for k in range(6):
        q = kid(t, (0, 0, 17), (0, 0, k * math.pi / 3 + 0.52))
        shard(q, "?", (0, -1.4, 0), (-1.15, 0, 0), 9, 2.2)
    end = t.add(Part("mace_end", (0, 0, 18), (-math.pi / 2, 0, 0)))
    shard(end, "mace_point", (0, 0, 0), (0, 0, 0), 16, 4.4)
    return root


# ---------------------------------------------------------------------------------------------- texture

def paint(roots):
    rng = np.random.default_rng(23)
    img, glow = np.zeros((H, W, 4), np.uint8), np.zeros((H, W, 4), np.uint8)
    for root in roots:
        tr = world_transforms(root, {})
        for part in root.walk():
            if part.name not in tr:
                continue
            R, t0 = tr[part.name]
            for b in part.boxes:
                base, hi, lo = PAL[b.mat]
                axes = face_axes(b)
                for fname, (u0, v0, u1, v1) in face_regions(b).items():
                    iu0, iv0 = int(math.floor(u0)), int(math.floor(v0))
                    iu1, iv1 = min(max(iu0 + 1, math.ceil(u1)), W), min(max(iv0 + 1, math.ceil(v1)), H)
                    xs, ys = np.meshgrid(np.arange(iu0, iu1), np.arange(iv0, iv1))
                    a = np.clip((xs + 0.5 - u0) / max(1e-6, u1 - u0), 0, 1)
                    v = np.clip((ys + 0.5 - v0) / max(1e-6, v1 - v0), 0, 1)
                    if b.mirror:
                        a = 1 - a
                    o, du, dv, n = (np.array(q, float) for q in axes[fname])
                    L = o + a[..., None] * du + v[..., None] * dv
                    P = L @ R.T + t0
                    shape = a.shape
                    nz, fine = noise(P, 0.30, 3.0), noise(P, 1.1, 9.0)
                    grain = rng.uniform(0, 1, shape)
                    c = np.broadcast_to(np.array(base, float), shape + (3,)).copy()
                    gl = None
                    end = abs(n[2]) > 0.5
                    across = L[..., 0] if abs(n[1]) > 0.5 or end else L[..., 1]
                    if b.mat in ("stone", "slab"):
                        # basalt: columns run along the body, cut by a few cross joints, with veins of violet
                        col = np.mod(across + 40 + np.sin(L[..., 2] * 0.5) * 0.35, 2.6)
                        c = lerp(lerp(lo, base, 0.45 + nz * 0.9), hi, (fine - 0.55) * 1.3)
                        c = lerp(c, hi, 0.34 * (np.abs(col - 0.9) < 0.45))
                        c = lerp(c, lo, 0.80 * (col > 2.0))
                        joint = np.mod(L[..., 2] + np.floor((across + 40) / 2.6) * 2.3 + 40, 6.4)
                        c = lerp(c, lo, 0.55 * (joint < 0.9)) if not end else c
                        if end:
                            c = lerp(c, lo, np.full(shape, 0.35))
                        vein = np.abs(noise(P, 0.42, 17.0) - 0.5) < 0.028
                        vein &= noise(P, 0.17, 31.0) > 0.50
                        c[vein] = PAL["crystal"][0]
                        gl = np.where(vein[..., None], np.array(PAL["crystal"][0], float) * 0.75, 0)
                        c = lerp(c, (104, 112, 92), 0.30 * (noise(P, 0.55, 41.0) > 0.72) * (n[1] < -0.5))   # lichen
                    elif b.mat == "hide":
                        q = np.mod(across + 40, 2.2) + np.mod(L[..., 2] + 40, 2.2)
                        c = lerp(lerp(lo, base, 0.4 + nz * 0.7), hi, 0.5 * (np.abs(q - 2.2) < 0.45))
                    elif b.mat == "belly":
                        c = lerp(lerp(lo, base, 0.5 + nz * 0.7), hi, (fine - 0.4) * 0.8)
                        c = lerp(c, lo, 0.7 * (np.mod(L[..., 2] + 40, 2.4) < 0.6))
                    elif b.mat == "crystal":
                        # facets: a bright edge, a dark face and light gathered toward the point
                        t = 1 - (L[..., 1] - b.y) / b.h if abs(n[1]) < 0.5 else np.full(shape, 0.8)
                        tone = {"west": -0.15, "east": 0.18, "north": 0.30, "south": -0.05}.get(fname, 0.35)
                        c = lerp(lerp(lo, base, 0.30 + t * 0.7 + tone), hi, (t - 0.35) * 0.9 + tone)
                        c = lerp(c, hi, 0.75 * (np.abs(a - 0.30 - 0.2 * v) < 0.10))
                        c = lerp(c, lo, 0.35 * (np.abs(a - 0.72 + 0.15 * v) < 0.09))
                        gl = c * 0.42
                    elif b.mat == "tooth":
                        t = (L[..., 1] - b.y) / b.h if b.h >= b.d else 1 - (L[..., 2] - b.z) / b.d
                        c = lerp(lerp(lo, base, t * 1.5 + 0.15), hi, t - 0.35)
                        c = lerp(c, lo, 0.35 * (np.mod(across + 40 + fine, 1.7) < 0.4))
                    elif b.mat == "root":
                        c = lerp(lerp(lo, base, nz * 1.2), hi, 0.5 * (np.mod(across * 1.0 + 40, 1.4) < 0.5))
                    elif b.mat == "mouth":
                        c = lerp(lo, base, nz + 0.2)
                    elif b.mat == "eye":
                        c = lerp(hi, base, np.abs(a - 0.5) * 2.2)
                        gl = c
                    if b.mat not in ("eye",):
                        fw, fh = iu1 - iu0, iv1 - iv0
                        if fh > 3:
                            c[0], c[-1] = lerp(c[0], hi, np.full(fw, 0.22)), lerp(c[-1], lo, np.full(fw, 0.45))
                        if fw > 3:
                            c[:, 0], c[:, -1] = lerp(c[:, 0], lo, np.full(fh, 0.2)), lerp(c[:, -1], lo, np.full(fh, 0.2))
                    c = np.clip(c + (grain[..., None] - 0.5) * 9, 0, 255)
                    sl = (slice(iv0, iv1), slice(iu0, iu1))
                    img[sl] = np.dstack([c, np.full(shape, 255.0)]).astype(np.uint8)
                    if gl is not None:
                        lit = gl.sum(axis=-1) > 0
                        glow[sl] = np.where(lit[..., None], np.dstack([np.clip(gl, 0, 255), np.full(shape, 255.0)]), 0).astype(np.uint8)
    return Image.fromarray(img, "RGBA"), Image.fromarray(glow, "RGBA")


def scale_icon():
    """The drop: one basalt scale, split down the middle by amethyst."""
    im = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    px = im.load()
    left = {2: 6, 3: 4, 4: 3, 5: 2, 6: 2, 7: 2, 8: 2, 9: 3, 10: 3, 11: 4, 12: 5, 13: 6, 14: 7}
    for y, x0 in left.items():
        x1 = 15 - x0
        for x in range(x0, x1 + 1):
            edge = x in (x0, x1) or y in (2, 14)
            col = (x - x0 // 2) % 3
            px[x, y] = (30, 29, 38, 255) if edge else ((112, 110, 122, 255), (84, 83, 94, 255), (60, 59, 70, 255))[col]
    for (x, y), k in {(8, 3): 1, (8, 4): 2, (7, 5): 2, (7, 6): 1, (8, 6): 2, (8, 7): 2, (9, 8): 1, (8, 8): 2, (7, 9): 2, (7, 10): 1,
                      (8, 10): 0, (7, 11): 1, (8, 12): 0, (9, 7): 0, (6, 6): 0, (10, 9): 0, (6, 10): 0, (5, 7): 0, (11, 10): 0}.items():
        px[x, y] = ((104, 60, 170), (164, 110, 228), (240, 214, 255))[k] + (255,)
    return im


# ---------------------------------------------------------------------------------------------- output

HEADER = '''package com.projectzero.client.mob;

import com.projectzero.ProjectZero;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;

/**
 * GENERATED by tools/mobs/nithrak.py: do not edit by hand. The pieces of Nithrak, the Root-Gnawer
 * (DESIGN-DOCUMENT §22e), each around its own origin; {@link NithrakRenderer} places and animates them.
 */
public final class NithrakRig {
    private NithrakRig() {}

'''


def write_java(layers):
    out = [HEADER, f"    public static final int BEARDS = {BEARDS};\n    public static final int BEARD_LINKS = {BEARD_LINKS};\n\n"]
    for nm in layers:
        out.append(f'    public static final ModelLayerLocation {nm.upper()} = new ModelLayerLocation(ProjectZero.id("nithrak"), "{nm}");\n')
    for nm, root in layers.items():
        out.append(f"\n    public static LayerDefinition create{nm.capitalize()}() {{\n{java_layer(root, W, H)}\n    }}\n")
    out.append("}\n")
    JAVA.write_text("".join(out), encoding="utf-8")


def assemble(layers, n=15, step=9.4):
    root = Part("root")

    def clone(p, tag):
        q = Part(p.name + tag, p.pivot, p.rot, p.boxes)
        q.children = [clone(c, tag) for c in p.children]
        return q

    root.children += [clone(c, "") for c in layers["head"].children]
    pos = np.array([0.0, 0.0, 2.0])
    for i in range(n + 1):
        yaw, pitch = 0.8 * math.sin(i * 0.45), 0.35 * math.sin(i * 0.6)
        pos = pos + rot_matrix(pitch, yaw, 0) @ np.array([0, 0, step])
        holder = Part(f"h{i}", tuple(pos), (pitch, yaw, 0))
        holder.children = [clone(c, f"#{i}") for c in (layers[f"body{i % 3}"] if i < n else layers["tail"]).children]
        if i == 1:
            for c in layers["claw"].children:
                q = clone(c, f"#{i}")
                s = 1 if c.name.startswith("left") else -1
                q.pivot, q.rot = (s * 9.5, 2, 0), (-0.4, 0, s * -0.5)
                holder.children.append(q)
        root.children.append(holder)
    return root


def main():
    prev = Path(sys.argv[sys.argv.index("--preview") + 1]) if "--preview" in sys.argv else None
    layers = {"head": build_head(), "body0": build_body(0), "body1": build_body(1), "body2": build_body(2),
              "claw": build_claw(), "tail": build_tail()}
    everything = Part("root")
    for r in layers.values():
        everything.children += r.children
    print("uv rows", pack(everything, W, H), "of", H)
    tex, glow = paint(layers.values())
    tex.save(TEX / "entity/nithrak.png")
    glow.save(TEX / "entity/nithrak_glow.png")
    scale_icon().save(TEX / "item/nithrak_scale.png")
    write_java(layers)
    if prev:
        prev.mkdir(parents=True, exist_ok=True)
        bg = (150, 170, 190)
        for nm, view, ctr, sc in (("head", (40, 12), (0, -2, -10), 10), ("head", (90, 4), (0, -2, -10), 10), ("head", (5, 8), (0, -2, -6), 11)):
            render(layers[nm], tex, {}, view=view, size=(700, 560), scale=sc, ground=False, bg=bg,
                   center=np.array(ctr, float)).save(prev / f"{nm}_{view[0]}.png")
        render(assemble(layers), tex, {}, view=(62, 16), size=(1500, 700), scale=7, ground=False, bg=bg,
               center=np.array([8, 0, 60], float)).save(prev / "full.png")


if __name__ == "__main__":
    main()
