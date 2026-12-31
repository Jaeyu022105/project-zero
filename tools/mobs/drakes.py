"""Drake bodies (DESIGN-DOCUMENT §26d, §26h): four legs, two separate wings on the back. Used by wyrms.py.

The first drakes (2026-12-14) were built on the wyverns' torso: one big box on posts. This is their own anatomy at the
detail the owner set on 2026-12-24 ("C always"): a deep chest that narrows to the waist, rounded limbs with muscle, paws
flat on the ground, a skull with eyes seen from the front, lips, rows of teeth and a tongue, and one strong idea per kind:

  Cragback    a walking cliff: stacked rock ledges on the back, curled ram horns, a boulder for a tail.
  Cinderhorn  a high ridge of blades with hot edges, a crown of swept-back horns, a forked tail blade.
  Suncowl     long-legged runner of the dry lands; a hood on the neck that snaps open, banded like the mesas.
  Bellmane    stocky temple guardian with a short broad face, a mane in curls and a bronze bell at the throat.
  Hailwing    walks on its wing-arms with a second pair on the back; ice splits its crest and stands along its spine.
  Skerryfin   sea drake, dark above and white below; a sail down the back, webbed feet, a tail fluke, a prow of a nose horn.
  Kilnheart   low and heavy, a flat wedge of a head; a crust of ash over a furnace that shows between the ribs.

Part names are the ones WyrmModel moves (body, hips, neckN, head, jaw, tailN, *_front_leg, *_thigh ...), plus optional
ones it looks for: left_cowl/right_cowl, sail, saddle. Coordinates as in mobmodel.py: y down, front is -z.
"""
from __future__ import annotations

import math

import anatomy as A
from mobmodel import Part


def oval(p, mat, w, h, z, d, y=0.0, x=0.0):
    """A rounded length of body along z: three crossed boxes."""
    for a, c, e in ((1, 0.60, 0.25), (0.60, 1, 0.25), (0.83, 0.83, 0.0)):
        p.box(mat, x - w * a / 2, y - h * c / 2, z + e, w * a, h * c, d - 2 * e)


def post(p, mat, w, d, y, h, z=0.0, x=0.0):
    """A rounded length of limb along y."""
    for a, c, e in ((1, 0.62, 0.2), (0.62, 1, 0.2), (0.84, 0.84, 0.0)):
        p.box(mat, x - w * a / 2, y + e, z - d * c / 2, w * a, h - 2 * e, d * c)


# ------------------------------------------------------------------------------------------- torso

def section(c, t):
    """(half width, top, bottom) of the torso at t = 0 (breast) .. 1 (waist)."""
    bw, bh, _ = c["body"]
    top, bot = -bh / 2 - 1, bh / 2 + 1.2
    keys = ((0.0, 0.76, 1.2, -1.4), (0.22, 0.98, 0.1, 1.0), (0.45, 1.0, 0.0, 1.2), (0.72, 0.92, 0.3, 0.0), (1.0, 0.80, 0.8, -1.8))
    for a, b in zip(keys, keys[1:]):
        if t <= b[0]:
            f = (t - a[0]) / (b[0] - a[0])
            w, dt, db = (a[i] + (b[i] - a[i]) * f for i in (1, 2, 3))
            return bw / 2 * w, top + dt, bot + db
    return bw / 2 * 0.8, top + 0.8, bot - 1.8


def torso(body, c):
    bw, bh, bd = c["body"]
    z0 = -bd + 6
    n = 7
    for i in range(n):
        hw, y0, y1 = section(c, (i + 0.5) / n)
        z, d = z0 + i * bd / n, bd / n + 1.4
        oval(body, "hide", 2 * hw, y1 - y0, z - 0.7, d, (y0 + y1) / 2)
    for i in range(9):                                                   # belly scutes, each over the next
        hw, y0, y1 = section(c, i / 8)
        q = A.kid(body, (0, y1 - 0.5, z0 + i * (bd - 1.5) / 9), (0.07, 0, 0))
        w = hw * 1.15
        q.box("belly", -w / 2, -0.4, 0, w, 1.2, bd / 9 + 1.0)
        for s in (1, -1):
            A.sb(A.kid(q, (s * w / 2, 0.1, 0), (0, 0, s * -0.75)), "belly", s, -0.3, -0.4, 0.2, 2.6, 1.0, bd / 9 + 0.7)
    if c["back"] != "furnace":
        for r in range(3):                                                   # flank scales, lifting at the rear edge
            m = 6 if r < 2 else 5
            for i in range(m):
                t = 0.30 + 0.66 * (i + 0.5 * (r % 2)) / m
                hw, y0, y1 = section(c, t)
                y = y0 + (y1 - y0) * (0.26 + 0.17 * r)
                x = hw * (0.93, 1.0, 0.99)[r]
                for s in (1, -1):
                    q = A.kid(body, (s * x, y, z0 + t * bd), (0, s * 0.10, s * (0.42, 0.05, -0.25)[r]))
                    A.sb(q, "scale" if (i + r) % 3 else "hide", s, -0.5, -1.1, -1.4, 0.9, 2.3, 3.4)
    for side, s in A.sides():                                             # shoulder: a slab of muscle down to the elbow
        q = A.kid(body, (s * (bw / 2 - 0.9), -bh * 0.12, z0 + 4.4), (0.16, 0, s * -0.10))
        post(q, "hide", 3.6, 8.4, -bh * 0.30, bh * 0.82)
        q.box("hide", -1.4, -bh * 0.36, -2.2, 2.8, bh * 0.4, 5.4)


def haunches(hips, c):
    bw, bh, _ = c["body"]
    oval(hips, "hide", bw * 0.84, bh * 0.98, -1.4, 6.4, 0.2)
    oval(hips, "hide", bw * 0.74, bh * 0.84, 4.2, 4.6, -0.6)
    hips.box("belly", -bw * 0.26, bh * 0.30, -0.6, bw * 0.52, 1.8, 7.4)
    for i in range(4):
        for s in (1, -1):
            q = A.kid(hips, (s * bw * (0.40 - 0.02 * i), -bh * 0.22, -0.4 + i * 2.1), (0, s * -0.1, s * 0.35))
            A.sb(q, "scale" if i % 2 else "hide", s, -0.4, -1.0, -0.6, 0.8, 2.2, 2.8)


# ------------------------------------------------------------------------------------------- back ornaments

def ornament(p, c, tag, y, z0, z1, n, size, w):
    """The ridge of one part along its back, from z0 to z1. Named *_spine so an animal's genes can size it."""
    if size <= 0.12 or n < 1:
        return
    sp = p.add(Part(f"{tag}_spine", (0, y, 0), (0, 0, 0)))
    kind = c["back"]
    for i in range(n):
        z = z0 + (z1 - z0) * (i + 0.5) / n
        L = (z1 - z0) / n
        k = size * (0.86 + 0.28 * ((i * 5 + len(tag)) % 3) / 2)
        if kind == "ledges":
            # a ledge is three uneven courses of stone, the top one overhanging at the back
            q = A.kid(sp, (0.25 * (-1) ** i, 0.7, z), (-0.10, 0.08 * (-1) ** i, 0.05 * (-1) ** i))
            A.rock(q, "plate", -w * 0.40, -1.5 * k, -L * 0.52, w * 0.80, 1.9 * k, L * 1.12, 0.12)
            A.rock(q, "rock", -w * 0.30, -2.7 * k, -L * 0.36, w * 0.56, 1.5 * k, L * 0.98, 0.12)
            A.rock(q, "plate", -w * 0.18, -3.9 * k, -L * 0.14, w * 0.40, 1.5 * k, L * 0.80, 0.14)
            for s in (1, -1):
                A.rock(A.kid(q, (s * w * 0.40, 0.2, 0.2), (0, s * 0.2, s * 0.5)), "rock", -1.0 * k, -1.1 * k, -L * 0.3, 2.0 * k, 1.5 * k, L * 0.7, 0.16)
        elif kind == "blades":
            q = A.kid(sp, (0, 0.5, z), (-0.62, 0, 0))
            q.box("plate", -0.75, -1.8 * k, -1.7, 1.5, 2.2 * k, 3.4)
            q.box("plate", -0.5, -4.4 * k, -1.3, 1.0, 2.9 * k, 2.6)
            q.box("plate", -0.32, -6.4 * k, -0.7, 0.64, 2.3 * k, 1.6)
            q.box("seam", -0.2, -5.6 * k, 0.8, 0.4, 5.0 * k, 0.55)
            for s in (1, -1):
                b = A.kid(sp, (s * w * 0.26, 0.9, z + L * 0.4), (-0.75, 0, s * 0.55))
                b.box("plate", -0.4, -2.3 * k, -0.9, 0.8, 2.6 * k, 1.8)
        elif kind == "quills":
            for j, (dx, r) in enumerate(((0, 0), (0.9, 0.34), (-0.9, -0.34))):
                q = A.kid(sp, (dx, 0.4 + abs(dx) * 0.3, z + 0.3 * j), (-0.95, 0, r))
                q.box("horn", -0.32, -2.6 * k, -0.32, 0.64, 2.8 * k, 0.64)
                q.box("cowl", -0.24, -4.6 * k, -0.24, 0.48, 2.2 * k, 0.48)
        elif kind == "curls":
            for s in (1, -1):
                curl(sp, s, (s * 1.15 * size, 0.2, z), 1.45 * k, i % 2)
            curl(sp, 1 if i % 2 else -1, (0, -0.7 * k, z + L * 0.45), 1.5 * k, 1)
        elif kind == "sail":
            h = 5.6 * k
            q = A.kid(sp, (0, 0.6, z), (-0.5, 0, 0))
            q.box("horn", -0.36, -h * 0.6, -0.36, 0.72, h * 0.6 + 0.4, 0.72)
            q.box("horn", -0.24, -h, -0.24, 0.48, h * 0.45, 0.48)
            q.box("sail", -0.12, -h * 0.90, 0.1, 0.24, h * 0.92, L * 0.62)
            q.box("sail", -0.11, -h * 0.72, L * 0.55, 0.22, h * 0.78, L * 0.62)
        elif kind == "ice":                                                # a leaning crystal with two splinters at its foot
            A.shard(sp, "crystal", (0, 0.6, z), (-0.62, 0, 0.05 * (-1) ** i), 1.7 * k, 5.6 * k)
            for s in (1, -1):
                A.shard(sp, "crystal", (s * w * 0.20, 0.8, z + L * 0.35), (-0.75, 0, s * 0.5), 1.1 * k, 2.8 * k)
            A.rock(sp, "plate", -w * 0.26, 0.0, z - L * 0.35, w * 0.52, 1.2, L * 0.9, 0.2)
        elif kind == "furnace":
            q = A.kid(sp, (0, 0.6, z), (-0.35, 0, 0))                       # a cinder cone with a hot throat
            r = 1.5 * k
            A.rock(q, "plate", -r * 1.5, -1.6 * k, -r * 1.3, r * 3.0, 2.0 * k, r * 2.6, 0.18)
            A.rock(q, "rock", -r, -2.9 * k, -r * 0.9, r * 2.0, 1.6 * k, r * 1.8, 0.18)
            q.box("seam", -r * 0.55, -3.05 * k, -r * 0.5, r * 1.1, 0.5, r)
            for s in (1, -1):
                g = A.kid(sp, (s * w * 0.33, 0.9, z + L * 0.35), (-0.2, 0, s * 0.4))
                A.rock(g, "rock", -1.1, -0.9 * k, -1.2, 2.2, 1.4 * k, 2.6, 0.2)


def curl(p, s, at, r, flip=0):
    """One spiral lock of a guardian lion's mane: a stepped snail of small cubes with a pale heart."""
    q = A.kid(p, at, (0.1, 0, s * (0.5 if flip else 0.25)))
    A.blob(q, "mane", 0, 0, 0, r, 1.0)
    f = A.kid(q, (s * r * 0.45, 0, 0), (0, 0, 0))
    f.box("mane2", -0.32 * r, -0.5 * r, -0.5 * r, 0.75 * r, r, r)
    f.box("mane", 0.02 * r, -0.28 * r, -0.28 * r, 0.62 * r, 0.56 * r, 0.56 * r)


# ------------------------------------------------------------------------------------------- neck and head

NECK_REST = {3: (-0.50, 0.16, 0.26), 4: (-0.62, 0.02, 0.20, 0.26), 5: (-0.72, -0.10, 0.18, 0.26, 0.26)}


def neck_and_head(body, c, front_z, top):
    n, w0, ln = c["neck"], c["neck_w"], c.get("neck_l", 6.4)
    rest = c.get("neck_rest", NECK_REST[n])
    bh = c["body"][1]
    parent, pivot = body, (0, top + bh * 0.42, front_z + 1.6)
    for i in range(n):
        f = i / max(1, n - 1)
        w = w0 * (1.22 - 0.42 * f)                                       # thick where it leaves the chest
        nk = parent.add(Part(f"neck{i + 1}", pivot, (rest[i], 0, 0)))
        oval(nk, "hide", w, w * 1.08, -ln - 0.9, ln + 2.6)
        for k in range(3):                                               # throat scutes
            q = A.kid(nk, (0, w * 0.50, -ln + k * ln / 3), (0.12, 0, 0))
            q.box("belly", -w * 0.33, -0.5, -0.2, w * 0.66, 1.2, ln / 3 + 0.9)
        for k in range(2):
            for s in (1, -1):
                q = A.kid(nk, (s * w * 0.46, -w * 0.12, -ln + 0.4 + k * ln / 2), (0, s * 0.12, s * 0.2))
                A.sb(q, "scale" if (i + k) % 2 else "hide", s, -0.4, -1.1, 0, 0.8, 2.3, ln / 2 + 0.7)
        if c["back"] == "curls":
            for k in range(2):
                for a in (-1.9, -1.25, -0.62, 0.0, 0.62, 1.25, 1.9):
                    a2 = a + (0.3 if k else 0)
                    curl(nk, 1 if a2 >= 0 else -1, (math.sin(a2) * w * 0.55, -math.cos(a2) * w * 0.55, -ln * 0.85 + k * ln * 0.5),
                         1.65 - 0.18 * abs(a) * 0.6, k)
        else:
            ornament(nk, c, f"neck{i + 1}", -w * 0.52, -ln, 0.0, 2, c["ridge"] * (0.9 - 0.12 * i), w * 0.8)
        if c.get("cowl") and i in (n - 2, n - 1):
            cowl(nk, w, ln, i == n - 1)
        parent, pivot = nk, (0, 0, -ln)
    head = parent.add(Part("head", (0, -0.2, -ln * 0.28), (c.get("head_rest", 0.28), 0, 0)))
    skull(head, c)
    return head


def cowl(nk, w, ln, front):
    """The Suncowl's hood: three ribs a side with skin between them, folded back along the neck; WyrmModel opens it."""
    for side, s in A.sides():
        h = nk.add(Part(f"{side}_cowl" if front else f"{side}_cowl_back", (s * w * 0.42, 0.2, -ln * 0.55), (0, s * 0.30, 0)))
        for k, (ry, l, rz) in enumerate(((0.10, 9.6, -0.62), (0.0, 11.2, -0.08), (0.10, 9.6, 0.50))):
            r = A.kid(h, (0, (k - 1) * 1.7, 0), (rz, s * ry, 0))
            r.box("horn", -0.35, -0.35, 0, 0.7, 0.7, l * 0.6)
            r.box("horn", -0.24, -0.24, l * 0.55, 0.48, 0.48, l * 0.45)
            r.box("cowl", -0.11, -2.4, 0.4, 0.22, 4.8, l * 0.52)
            r.box("cowl2", -0.10, -2.9, l * 0.50, 0.20, 5.8, l * 0.26)
            r.box("cowl", -0.09, -2.3, l * 0.74, 0.18, 4.6, l * 0.18)


def skull(head, c):
    """Skull, muzzle, lower jaw, eyes and the kind's crown. h: w, h, d of the skull; l, w0, w1, h0, h1 of the muzzle."""
    h = c["skull"]
    w, hh, d, l, w0, w1, h0, h1 = (h[k] for k in ("w", "h", "d", "l", "w0", "w1", "h0", "h1"))
    head.box("hide", -w / 2, -hh * 0.46, -d, w, hh * 0.72, d + 0.6)
    head.box("hide", -w * 0.37, -hh * 0.62, -d + 0.4, w * 0.74, hh * 0.96, d + 0.5)
    head.box("hide", -w * 0.30, -hh * 0.40, -0.4, w * 0.60, hh * 0.76, 2.6)
    for s in (1, -1):                                                      # jaw muscle and cheek scales
        q = A.kid(head, (s * w * 0.46, hh * 0.02, -d * 0.40), (0, s * 0.12, s * -0.08))
        A.sb(q, "hide", s, -0.8, -hh * 0.26, -d * 0.34, 1.5, hh * 0.56, d * 0.68)
        for k in range(3):
            A.sb(A.kid(q, (s * 0.7, -hh * 0.16 + k * hh * 0.17, -d * 0.24 + k * 0.5), (0, s * 0.14, 0)), "plate" if k % 2 else "scale",
                 s, -0.3, -0.7, 0, 0.7, 1.4, d * 0.42)
    m = dict(fur="hide", dark="plate", nose="plate", socket="skin_dark", lip="lip", tooth="tooth", mouth="tongue", tongue="tongue")
    y = -h0 * h.get("drop", 0.42)
    tip = A.muzzle(head, m, -d + 0.4, l, w0, w1, h0, h1, y, nose=h.get("nose", 1.0), steps=4, tooth_n=5, fang_h=h.get("fang", 2.2), snarl=3)
    for k in range(4):                                                     # plates down the bridge
        q = A.kid(head, (0, y - 0.1 + (h0 - h1) * 0.35 * (1 - k / 3), tip + 0.8 + k * l * 0.25), (-0.16, 0, 0))
        q.box("plate", -w1 * (0.20 + 0.035 * k), -0.5, 0, w1 * (0.40 + 0.07 * k), 0.8, l * 0.27)
    ew, eh = h.get("eye", (2.2, 1.5))
    for s in (1, -1):
        A.eye(head, s, (w * 0.40, -hh * 0.24, -d - 0.05), ew, eh, ("skin_dark", "eye"), yaw=h.get("yaw", 0.62), tilt=0.30,
              brow="plate", slit="slit", deep=1.0, blink="hide")
    jaw = head.add(Part("jaw", (0, y + (h0 - h1) * 0.35 + h1 - 0.15, -d * 0.55), (0.0, 0, 0)))
    jl = -tip - d * 0.55 - 0.9
    A.lower_jaw(jaw, m, jl, w0 * 0.92, w1 * 0.84, h=1.7 + 0.1 * (w0 - 5), tooth_n=4, fang_h=1.3, z=0.0)
    jaw.box("hide", -w * 0.42, -0.6, -2.8, w * 0.84, 2.6, 4.2)
    for k in range(3):
        A.kid(jaw, (0, 1.6, -jl * 0.75 + k * jl * 0.28), (0.12, 0, 0)).box("belly", -w1 * 0.30 - 0.2 * k, -0.2, 0, w1 * 0.60 + 0.4 * k, 0.9, jl * 0.34)
    CROWNS[c["crown"]](head, jaw, c, w, hh, d, tip, y)


def horned(head, side, s, name, at, rot, segs, **kw):
    """A named holder (genes size it by name) with a curved horn on it."""
    p = head.add(Part(f"{side}_{name}", (s * at[0], at[1], at[2]), (0, 0, 0)))
    return A.horn(p, s, "horn", (0, 0, 0), rot, segs, tip="horntip", bands=kw.get("bands", "hornband"))


def crown_ram(head, jaw, c, w, hh, d, tip, y):
    for side, s in A.sides():
        horned(head, side, s, "horn", (w * 0.36, -hh * 0.48, -d * 0.42), (-1.05, 0, 0.75),
               ((3.4, 3.2, 0, 0), (3.2, 2.9, -0.62, 0.20), (3.0, 2.5, -0.72, 0.16), (2.8, 2.1, -0.76, 0.10), (2.6, 1.6, -0.76, 0.0), (2.4, 1.0, -0.62, -0.10)))
        for k in range(3):                                                 # stone barbs along the jaw
            A.shard(head, "plate", (s * w * 0.50, hh * 0.18, -d * 0.7 + k * 2.0), (-1.2, 0, s * 1.2), 1.3, 2.6 - 0.3 * k)
    q = head.add(Part("nape_frill", (0, -hh * 0.5, -d * 0.55), (-0.18, 0, 0)))
    for i in range(3):
        A.rock(q, "plate" if i % 2 == 0 else "rock", -w * (0.34 - 0.05 * i), -1.0 - 0.5 * i, i * 2.0, w * (0.68 - 0.1 * i), 1.8, 2.7, 0.14)
    A.rock(head, "rock", -1.1, y - 1.5, tip + 0.2, 2.2, 1.7, 2.2, 0.2)       # a knuckle of stone on the nose


def crown_swept(head, jaw, c, w, hh, d, tip, y):
    for side, s in A.sides():
        for k, (dx, dy, dz, rx, rz, ln, t) in enumerate(((0.30, -0.52, -0.55, -1.12, 0.26, 1.0, 1.9), (0.44, -0.34, -0.45, -1.28, 0.66, 0.78, 1.6),
                                                         (0.50, -0.04, -0.36, -1.42, 1.10, 0.58, 1.3))):
            horned(head, side, s, f"horn_{k}", (w * dx, hh * dy, d * dz), (rx, 0, rz),
                   ((4.2 * ln, t, 0, 0), (4.0 * ln, t * 0.82, 0.14, -0.05), (3.8 * ln, t * 0.62, 0.20, -0.06), (3.0 * ln, t * 0.38, 0.24, 0)))
        A.shard(head, "horn", (s * 1.2, y - 0.2, tip + 1.6), (-0.7, 0, s * 0.25), 0.9, 2.4)
        for k in range(3):
            A.shard(jaw, "horn", (s * (w * 0.30), 1.2, -3.0 - 2.2 * k), (-2.0, 0, s * 0.7), 0.8, 1.9)
    q = head.add(Part("nape_frill", (0, -hh * 0.55, -0.6), (0, 0, 0)))
    for x in (-1.6, 0.0, 1.6):
        b = A.kid(q, (x, 0, 0), (-0.9, 0, x * 0.16))
        b.box("plate", -0.7, -3.6 + abs(x) * 0.5, -0.5, 1.4, 4.0 - abs(x) * 0.5, 1.0)
        b.box("seam", -0.25, -3.2 + abs(x) * 0.5, -0.65, 0.5, 2.8, 0.3)


def crown_lyre(head, jaw, c, w, hh, d, tip, y):
    for side, s in A.sides():                                              # two long thin horns, out and then up, like an oryx
        horned(head, side, s, "horn", (w * 0.28, -hh * 0.52, -d * 0.45), (-1.05, 0, 0.34),
               ((4.0, 1.5, 0, 0), (4.0, 1.25, -0.10, 0.10), (4.0, 1.0, 0.18, -0.06), (3.8, 0.75, 0.26, -0.08), (3.2, 0.45, 0.22, 0)))
        A.shard(head, "horn", (s * w * 0.46, -hh * 0.02, -d * 0.30), (-1.5, 0, s * 1.0), 0.9, 2.8)
    for k in range(3):
        A.shard(head, "plate", (0, y - 0.1, tip + 1.6 + k * 1.9), (-0.8, 0, 0), 0.9, 1.7 + 0.2 * k)


def crown_guardian(head, jaw, c, w, hh, d, tip, y):
    q = head.add(Part("nape_frill", (0, 0, 0), (0, 0, 0)))                 # curls wreathe the face from cheek to cheek
    for ring, (z, r0, sz) in enumerate(((-d * 0.52, 0.58, 1.6), (-d * 0.12, 0.66, 1.9))):
        for i in range(9):
            a = -2.2 + i * 0.55
            curl(q, 1 if a >= 0 else -1, (math.sin(a) * w * r0, -math.cos(a) * hh * (r0 + 0.02), z), sz, (i + ring) % 2)
    for side, s in A.sides():
        horned(head, side, s, "horn", (w * 0.24, -hh * 0.62, -d * 0.62), (-0.62, 0, 0.42), ((2.4, 1.7, 0, 0), (2.4, 1.3, -0.35, 0.05), (2.0, 0.8, 0.45, 0)))
        e = A.kid(head, (s * w * 0.54, -hh * 0.36, -d * 0.55), (-0.5, 0, s * 1.05))
        A.ear(e, s, "hide", "ear", 2.6, 3.6)
        for k in range(2):                                                  # brow tufts
            curl(head, s, (s * (1.2 + 1.5 * k), -hh * 0.50, -d - 0.2), 0.95, k)
    b = jaw.add(Part("beard", (0, 1.9, -6.0), (0.25, 0, 0)))
    for k in (-1, 0, 1):
        curl(b, 1 if k >= 0 else -1, (k * 1.5, 0.7, abs(k) * 0.8), 1.25, k == 0)


def crown_prow(head, jaw, c, w, hh, d, tip, y):
    p = head.add(Part("crest", (0, y - 0.2, tip + 1.0), (0, 0, 0)))          # a nose horn curling back like a ship's prow
    A.horn(p, 1, "horn", (0, 0, 0), (0.35, 0, 0), ((2.6, 1.6, 0, 0), (2.4, 1.3, -0.55, 0), (2.2, 1.0, -0.62, 0), (1.8, 0.7, -0.66, 0)), tip="horntip", bands="hornband")
    for side, s in A.sides():
        horned(head, side, s, "horn", (w * 0.30, -hh * 0.50, -d * 0.35), (-1.35, 0, 0.30), ((3.2, 1.6, 0, 0), (3.0, 1.2, -0.10, 0), (2.8, 0.7, 0.15, 0)))
        f = head.add(Part(f"{side}_frill", (s * w * 0.48, hh * 0.02, -d * 0.28), (0, s * 0.55, 0)))      # cheek fins
        for k in range(4):
            r = A.kid(f, (0, (k - 1.5) * 1.2, 0), (-0.42 + 0.28 * k, 0, 0))
            r.box("horn", -0.26, -0.26, 0, 0.52, 0.52, 5.6 - 0.7 * abs(k - 1.4))
            r.box("sail", -0.1, -0.9, 0.3, 0.2, 1.9, 4.8 - 0.7 * abs(k - 1.4))
        for k in range(3):                                                  # gill slits
            A.sb(A.kid(head, (s * w * 0.47, hh * 0.12, 0.2 + k * 0.9), (0, s * 0.1, s * -0.1)), "lip", s, -0.1, -1.4, 0, 0.5, 2.8, 0.45)


def crown_anvil(head, jaw, c, w, hh, d, tip, y):
    for side, s in A.sides():                                              # blunt side horns like an anvil's, low and wide
        horned(head, side, s, "horn", (w * 0.46, -hh * 0.18, -d * 0.40), (-0.55, 0, 1.28), ((3.4, 2.8, 0, 0), (3.0, 2.2, 0, -0.38), (2.6, 1.4, 0, -0.46)))
        for k in range(4):                                                  # lip plates like coarse tongs
            A.rock(A.kid(head, (s * (w * 0.40 - 0.22 * k), y + 0.8, -d - 0.6 - k * 2.0), (0, s * 0.1, s * -0.2)), "plate" if k % 2 else "rock",
                   -0.7, -1.0, -1.1, 1.6, 2.2, 2.3, 0.18)
            A.sb(jaw, "seam", s, w * 0.30 - 0.2 * k, 0.9, -2.4 - k * 2.0, 0.5, 0.45, 1.3)
    q = head.add(Part("nape_frill", (0, -hh * 0.50, -d * 0.9), (0, 0, 0)))
    for i in range(4):
        A.rock(q, "plate" if i % 2 else "rock", -w * (0.40 - 0.02 * i), -0.9 - 0.35 * i, i * 2.1, w * (0.80 - 0.04 * i), 1.7, 2.7, 0.12)
        if i:
            q.box("seam", -w * 0.30, -0.25 - 0.35 * i, i * 2.1 - 0.2, w * 0.6, 0.5, 0.5)


def crown_ice(head, jaw, c, w, hh, d, tip, y):
    """A crest of ice split down the middle, two pale horns, splinters along the jaw."""
    for side, s in A.sides():
        horned(head, side, s, "horn", (w * 0.38, -hh * 0.36, -d * 0.36), (-1.25, 0, 0.52), ((3.8, 1.6, 0, 0), (3.6, 1.2, 0.10, -0.05), (3.2, 0.7, 0.18, 0)))
        cr = head.add(Part(f"{side}_crystal_0", (s * 0.5, -hh * 0.58, -d * 0.80), (0, 0, 0)))
        for k in range(4):
            A.shard(cr, "crystal", (s * 0.5 * k, 0.4 + 0.1 * k, k * 1.7), (-0.75 - 0.10 * k, 0, s * (0.16 + 0.13 * k)), 1.5 - 0.12 * k, (3.6, 5.4, 6.2, 5.0)[k])
        for k in range(3):
            A.shard(head, "crystal", (s * w * 0.48, hh * 0.10, -d * 0.62 + k * 1.7), (-1.6, 0, s * 0.95), 0.9, 2.8 - 0.4 * k)


CROWNS = dict(ice=crown_ice, ram=crown_ram, swept=crown_swept, lyre=crown_lyre, guardian=crown_guardian, prow=crown_prow, anvil=crown_anvil)


# ------------------------------------------------------------------------------------------- legs

SOLE = 1.5      # from the foot's pivot to the ground


def paw(f, c, s, w):
    """A flat paw: heel, knuckles and separate toes, every sole on the same height."""
    web, dig = c["foot"] == "web", c["foot"] == "dig"
    f.box("hide", -w * 0.42, -1.3, -2.0, w * 0.84, SOLE + 1.3, 3.8)
    f.box("hide", -w * 0.52, -0.5, -2.6, w * 1.04, SOLE + 0.5, 3.4)
    toes = ((-0.36, 0.40, 3.4), (-0.12, 0.13, 4.4), (0.12, -0.13, 4.4), (0.36, -0.40, 3.4))
    for k, (dx, ry, ln) in enumerate(toes):
        t = A.kid(f, (dx * w, 0, -2.3), (0, ry, 0))
        tw = w * 0.27
        t.box("hide", -tw / 2, -0.6, -ln * 0.55, tw, SOLE + 0.6, ln * 0.6)
        t.box("scale", -tw / 2 - 0.12, -0.95, -ln * 0.42, tw + 0.24, 0.9, 1.3)
        t.box("hide", -tw * 0.45, -0.2, -ln, tw * 0.9, SOLE + 0.2, ln * 0.55)
        cl = 2.8 if dig else 1.3 if web else 2.1
        t.box("claw", -0.42, -0.1, -ln - cl * 0.6, 0.84, 1.0, cl * 0.7)
        t.box("claw", -0.28, 0.45, -ln - cl, 0.56, SOLE - 0.45, cl * 0.55)
        if web and k < 3:
            A.kid(f, ((toes[k][0] + toes[k + 1][0]) / 2 * w, SOLE - 0.35, -2.2), (0, (ry + toes[k + 1][1]) / 2, 0)).box("sail", -w * 0.17, 0, -ln * 0.86, w * 0.34, 0.2, ln * 0.9)
    A.sb(A.kid(f, (s * -w * 0.46, 0.2, 0.4), (0, s * 0.9, 0)), "claw", s, -0.3, -0.2, -1.8, 0.6, 1.0, 2.0)      # dew claw


def hind_legs(hips, c, x, y, z):
    L, W = c["legs"], c["leg_w"]
    for side, s in A.sides():
        thigh = hips.add(Part(f"{side}_thigh", (s * x, y, z), (-0.60, 0, 0)))
        post(thigh, "hide", 5.6 * W, 9.2 * W, -4.0, 6.6 * L + 2.0, 0.4)
        post(thigh, "hide", 4.8 * W, 6.6 * W, 1.0, 7.0 * L, -0.6)
        for k in range(3):
            A.sb(A.kid(thigh, (s * 2.5 * W, -1.6 + 2.2 * k, -1.2), (0, 0, s * -0.12)), "scale" if k % 2 else "plate", s, -0.2, -0.9, -1.4, 0.8, 2.1, 3.4)
        shin = thigh.add(Part(f"{side}_shin", (0, 7.6 * L, -0.2), (1.25, 0, 0)))
        post(shin, "hide", 4.4 * W, 5.4 * W, -1.6, 4.4)
        post(shin, "hide", 3.5 * W, 4.0 * W, 0.6, 7.4 * L - 0.6)
        A.kid(shin, (0, -0.2, -2.4 * W), (0.1, 0, 0)).box("plate", -1.4, -1.6, -0.5, 2.8, 3.4, 1.0)
        ank = shin.add(Part(f"{side}_ankle", (0, 7.2 * L, 0.2), (-1.05, 0, 0)))
        post(ank, "hide", 3.4 * W, 3.8 * W, -1.2, 3.2)
        post(ank, "hide", 3.0 * W, 3.0 * W, 0.8, 4.8 * L - 0.6)
        ank.box("scale", -1.0, 0.0, -1.7 * W, 2.0, 3.8 * L, 0.6)
        foot = ank.add(Part(f"{side}_foot", (0, 4.9 * L, 0), (0.60 - 1.25 + 1.05 - c["hip_pitch"], 0, 0)))
        paw(foot, c, s, 5.6 * W)


def front_legs(body, c, x, y, z, drop):
    """drop: from the shoulder joint to the ground; the forearm takes up what is left."""
    W = c["leg_w"]
    a, b = 0.34, -0.52
    up_l = (drop - SOLE) * 0.50
    lo_l = (drop - SOLE - up_l * math.cos(a)) / math.cos(a + b)
    for side, s in A.sides():
        up = body.add(Part(f"{side}_front_leg", (s * x, y, z), (a, 0, 0)))
        post(up, "hide", 5.0 * W, 7.4 * W, -3.6, up_l * 0.62 + 3.6)
        post(up, "hide", 4.2 * W, 5.4 * W, up_l * 0.35, up_l * 0.72)
        for k in range(3):
            A.sb(A.kid(up, (s * 2.2 * W, -1.8 + 2.2 * k, -0.6), (0, 0, s * -0.12)), "scale" if k % 2 else "plate", s, -0.2, -0.9, -1.4, 0.8, 2.1, 3.0)
        sh = up.add(Part(f"{side}_front_shin", (0, up_l, 0), (b, 0, 0)))
        post(sh, "hide", 4.4 * W, 5.0 * W, -1.4, lo_l * 0.40 + 1.4, 0.3)
        post(sh, "hide", 3.7 * W, 4.0 * W, lo_l * 0.25, lo_l * 0.75)
        A.shard(sh, "plate", (0, 0.2, 2.2 * W), (-1.9, 0, 0), 1.3 * W, 3.0)                        # elbow spur
        for k in range(3):
            A.kid(sh, (0, 0.6 + k * lo_l * 0.26, -2.0 * W), (0.12, 0, 0)).box("plate", -1.25 * W, 0, -0.4, 2.5 * W, lo_l * 0.30, 0.8)
        ft = sh.add(Part(f"{side}_front_foot", (0, lo_l, 0), (-a - b, 0, 0)))
        paw(ft, c, s, 5.9 * W)


# ------------------------------------------------------------------------------------------- tail

def tail(hips, c, z0):
    n, w0, ln = c["tail"], c["tail_w"], c.get("tail_l", 8.2)
    seg, z = hips, z0
    for k in range(n):
        w = max(1.7, w0 * (1 - k / (n + 0.4)) ** 0.9)
        w2 = max(1.5, w0 * (1 - (k + 0.6) / (n + 0.4)) ** 0.9)
        t = seg.add(Part(f"tail{k + 1}", (0, -0.8 if k == 0 else 0, z), (c.get("tail_drop", -0.26) if k == 0 else 0.055, 0, 0)))
        oval(t, "hide", w, w * 0.96, -0.9, ln * 0.58 + 0.9)
        oval(t, "hide", w2, w2 * 0.96, ln * 0.46, ln * 0.54 + 0.4)
        for j in range(3):
            ww = w + (w2 - w) * j / 2
            A.kid(t, (0, ww * 0.44, j * ln / 3), (0.08, 0, 0)).box("belly", -ww * 0.33, -0.3, -0.2, ww * 0.66, 0.9, ln / 3 + 0.8)
        if w > 3:
            for j in range(2):
                for s in (1, -1):
                    A.sb(A.kid(t, (s * w * 0.46, -0.6, 0.6 + j * ln * 0.45), (0, s * -0.08, s * 0.2)), "scale" if j else "plate", s, -0.35, -0.7, 0, 0.7, 1.5, ln * 0.42)
        size = c["ridge"] * (0.86 - 0.80 * k / n)
        ornament(t, c, f"tail{k + 1}", -w * 0.47, 0.2, ln, 2 if k < n - 2 else 1, size, w * 0.8)
        seg, z = t, ln - 0.3
    end = seg.add(Part("tail_tip", (0, 0, z), (0, 0, 0)))
    TIPS[c["back"]](end, c)


def tip_boulder(e, c):
    A.rock(e, "plate", -3.4, -3.0, 0.4, 6.8, 6.0, 7.0, 0.16)
    A.rock(e, "rock", -4.0, -1.9, 1.4, 8.0, 3.8, 4.8, 0.2)
    A.rubble(e, ("rock", "plate"), (-3.4, -3.0, 0.4, 6.8, 6.0, 7.0), 14, seed=5, size=(1.6, 2.8), t=1.1, faces=("w", "e", "u", "s"))


def tip_blade(e, c):
    A.kid(e, (0, 0, 0.4), (-1.57, 0, 0)).box("plate", -0.6, -5.4, -0.5, 1.2, 5.6, 1.0)
    for s in (1, -1):
        A.horn(e, s, "horn", (0.4, 0, 0.4), (-1.57, 0, 0.75), ((3.2, 1.6, 0, 0), (3.0, 1.3, 0, -0.45), (2.8, 0.8, 0, -0.45)), tip="horntip")


def tip_rattle(e, c):
    for k in range(5):
        r = 1.7 - 0.2 * k
        A.kid(e, (0, 0, 0.2 + k * 1.5), (0, 0, 0.4 * k)).box("horn" if k % 2 else "cowl2", -r, -r, 0, 2 * r, 2 * r, 1.0)
    for a in range(5):
        q = A.kid(e, (0, 0, 7.2), (-1.35, 0, -0.9 + 0.45 * a))
        q.box("cowl", -0.4, -4.4, -0.2, 0.8, 4.6, 0.4)


def tip_curls(e, c):
    for k in range(4):
        for a in range(5):
            t = a * 2 * math.pi / 5 + 0.6 * k
            curl(e, 1 if math.sin(t) >= 0 else -1, (math.sin(t) * (1.7 - 0.25 * k), -math.cos(t) * (1.7 - 0.25 * k), 0.4 + 2.0 * k), 1.75 - 0.2 * k, k % 2)
    A.lock(e, "mane2", (0, 0, 6.6), (1.57, 0, 0), 2.0, 5.4, 2.0)


def tip_fluke(e, c):
    """A whale's fluke, flat, a half on each side (tail_fan_* are sized by the genes)."""
    f = e.add(Part("tail_fan_side", (0, 0, 0), (0, 0, 0)))
    f.box("hide", -0.9, -0.8, -0.4, 1.8, 1.6, 5.0)
    for s in (1, -1):
        for k, (ry, l) in enumerate(((1.15, 9.0), (0.80, 9.6), (0.45, 7.6))):
            q = A.kid(f, (s * 0.4, 0, 0.6 + 0.6 * k), (0, s * ry, 0))
            q.box("horn", -0.35, -0.35, 0, 0.7, 0.7, l)
            A.sb(q, "sail", s, -3.2, -0.1, 0.4, 3.4, 0.2, l * 0.92)


def tip_slag(e, c):
    A.rock(e, "plate", -2.6, -2.0, -0.4, 5.2, 4.0, 4.6, 0.18)
    for k in range(6):
        a = -1.5 + 0.6 * k
        A.shard(e, "rock", (math.sin(a) * 1.6, -math.cos(a) * 1.4, 2.6), (-1.1, 0, a), 1.5, 4.4, tip="seam")
    e.box("seam", -1.5, -1.1, 3.6, 3.0, 2.2, 0.9)


def tip_ice(e, c):
    for k, a in enumerate((-0.95, -0.5, 0.0, 0.5, 0.95)):
        p = e.add(Part(f"tail_crystal_{k}", (0, 0, 0.4), (0, 0, 0)))
        A.shard(p, "crystal", (0, 0, 0), (-1.57, a, 0), 1.6, 8.4 - 2.2 * abs(a))


TIPS = dict(ice=tip_ice, ledges=tip_boulder, blades=tip_blade, quills=tip_rattle, curls=tip_curls, sail=tip_fluke, furnace=tip_slag)


# ------------------------------------------------------------------------------------------- kind details on the torso

def details(body, hips, c, top, front_z):
    bw, bh, bd = c["body"]
    kind = c["back"]
    if kind == "ledges":
        for side, s in A.sides():                                             # broken stone over the shoulders and hips
            for k in range(4):
                q = A.kid(body, (s * (bw / 2 + 0.4), top + 2.2 + k * 1.9, front_z + 2.6 + (k % 2) * 1.6), (0, s * 0.1, s * (0.5 - 0.2 * k)))
                A.rock(q, "plate" if k % 2 else "rock", -1.0, -1.3, -2.2, 2.0, 2.4, 4.6, 0.16)
            for k in range(3):
                q = A.kid(hips, (s * bw * 0.42, -bh * 0.36 + k * 1.9, 1.2 + (k % 2) * 1.4), (0, 0, s * (0.5 - 0.2 * k)))
                A.rock(q, "rock" if k % 2 else "plate", -0.9, -1.2, -1.8, 1.8, 2.2, 3.8, 0.16)
    elif kind == "blades":
        for side, s in A.sides():
            for k in range(3):                                                 # hot seams where the shoulder and ribs move
                q = A.kid(body, (s * (bw / 2 - 0.1), -bh * 0.10, front_z + 9.4 + k * 3.2), (0.30, 0, s * -0.06))
                A.sb(q, "seam", s, -0.2, -bh * 0.26, 0, 0.5, bh * 0.56, 0.55)
            A.shard(body, "horn", (s * (bw / 2 - 0.2), top + 3.0, front_z + 2.4), (-0.9, 0, s * 0.95), 1.7, 4.8)
    elif kind == "curls":
        bell = body.add(Part("bell", (0, bh / 2 + 0.2, front_z + 0.6), (0, 0, 0)))       # the bronze bell at its breast
        bell.box("bronze", -0.5, -1.6, -0.5, 1.0, 2.2, 1.0)
        for w, y, h in ((2.0, 0.2, 1.0), (3.2, 0.9, 2.2), (4.2, 2.8, 1.2)):
            post(bell, "bronze", w, w, y, h)
        bell.box("skin_dark", -0.55, 3.6, -0.55, 1.1, 1.1, 1.1)
        for side, s in A.sides():
            for a in range(4):                                                 # a flame of curls behind each shoulder
                curl(body, s, (s * (bw / 2 + 0.3), -bh * 0.30 + a * 2.2, front_z + 8.2 + a * 0.5), 1.5 - 0.15 * a, a % 2)
            for a in range(3):
                curl(hips, s, (s * bw * 0.42, -bh * 0.22 + a * 2.1, 5.6), 1.4 - 0.15 * a, a % 2)
    elif kind == "sail":
        for side, s in A.sides():
            for k in range(3):
                A.rock(A.kid(body, (s * (bw / 2 - 0.3), top + 2.4 + k * 1.6, front_z + 13.0 - k * 2.6), (0, 0, s * 0.4)), "horn", -0.8, -0.8, -0.8, 1.6, 1.6, 1.6, 0.25)   # barnacles
    elif kind == "furnace":
        for side, s in A.sides():
            for k in range(5):                                                 # ribs like a grille with the fire behind
                t = 0.34 + 0.13 * k
                hw, y0, y1 = section(c, t)
                z = -bd + 6 + t * bd
                A.sb(body, "seam", s, hw - 0.5, y0 + (y1 - y0) * 0.30, z + 0.9, 0.75, (y1 - y0) * 0.44, 1.3)
                q = A.kid(body, (s * (hw + 0.1), y0 + (y1 - y0) * 0.22, z - 0.5), (0.14, 0, s * -0.02))
                A.rock(q, "plate", -0.7, 0, -0.7, 1.7, (y1 - y0) * 0.60, 1.6, 0.16)
        A.rubble(body, ("rock", "plate"), (-bw * 0.44, top - 0.1, front_z, bw * 0.88, bh * 0.4, bd * 0.9), 26, seed=9, size=(1.8, 3.6), t=1.0, faces=("w", "e", "u"))
        A.rubble(hips, ("rock", "plate"), (-bw * 0.40, -bh * 0.46, -0.5, bw * 0.80, bh * 0.5, 7.5), 14, seed=4, size=(1.8, 3.2), t=1.0, faces=("w", "e", "u"))


def saddle(body, w, top, bot, zc):
    """The riding saddle, shown only when worn (WyrmModel). w, top, bot: the body it is girthed round."""
    sd = body.add(Part("saddle", (0, top, zc), (0, 0, 0)))
    sd.box("leather_dark", -w * 0.40, -0.7, -4.4, w * 0.80, 1.0, 9.0)
    sd.box("leather", -w * 0.31, -2.0, -4.0, w * 0.62, 1.5, 8.2)
    sd.box("leather", -w * 0.25, -2.6, -3.2, w * 0.50, 0.8, 2.2)
    for k in range(3):
        sd.box("leather_dark", -w * 0.28 + 0.35 * k, -2.7 - k * 0.8, 3.2 + 0.3 * k, w * 0.56 - 0.7 * k, 1.0, 1.2)
    sd.box("leather_dark", -1.2, -4.0, -4.6, 2.4, 2.4, 1.4)
    sd.box("metal", -0.8, -4.7, -4.7, 1.6, 0.9, 1.6)
    for side, s in A.sides():
        f = sd.add(Part(f"{side}_saddle_flap", (s * (w * 0.40), 0, 0), (0, 0, s * -0.05)))
        h = bot - top
        x = w * 0.10 + 0.55
        A.sb(f, "leather_dark", s, -0.4, -0.6, -2.6, x + 0.4, 0.9, 5.6)
        A.sb(f, "leather", s, x - 0.35, -0.2, -2.8, 0.6, h * 0.50, 6.0)
        A.sb(f, "leather_dark", s, x - 0.1, 0.4, -2.0, 0.6, h * 0.36, 4.4)
        for z in (-3.2, 3.0):
            A.sb(f, "leather_dark", s, x - 0.35, h * 0.10, z, 0.5, h * 0.86, 1.1)
            A.sb(f, "metal", s, x - 0.25, h * 0.56, z - 0.15, 0.6, 1.3, 1.4)
        st = f.add(Part(f"{side}_stirrup", (s * (x + 0.3), h * 0.40, 0.2), (0, 0, s * 0.06)))
        A.sb(st, "leather_dark", s, -0.2, 0, -0.35, 0.4, 3.0, 0.7)
        for zz in (-1.3, 0.9):
            A.sb(st, "metal", s, -0.3, 2.8, zz, 0.6, 2.4, 0.45)
        A.sb(st, "metal", s, -0.7, 5.0, -1.4, 1.4, 0.5, 2.8)
        A.sb(st, "metal", s, -0.3, 2.6, -1.3, 0.6, 0.45, 2.6)
    for z in (-3.2, 3.0):
        sd.box("leather_dark", -w * 0.50, bot - top + 0.5, z, w, 0.5, 1.1)


def build(c, wings):
    panels = []
    bw, bh, bd = c["body"]
    root = Part("root")
    body = root.add(Part("body", (0, 0, 2.0), (0, 0, 0)))
    top, front_z = -bh / 2 - 1, -bd + 6
    torso(body, c)
    for i in range(4):
        z = front_z + 1.5 + i * (bd - 3) / 4
        ornament(body, c, f"back{i}", section(c, (i + 0.5) / 4)[1], z, z + (bd - 3) / 4, 2, c["ridge"], bw * 0.62)
    hips = body.add(Part("hips", (0, 0, 6.0), (c["hip_pitch"], 0, 0)))
    haunches(hips, c)
    ornament(hips, c, "hip", -bh * 0.48, 0, 8, 2, c["ridge"] * 0.95, bw * 0.55)
    neck_and_head(body, c, front_z, top)
    wyvern = c["plan"] == "wyvern"                                          # the Hailwing walks on its wing-arms
    if wyvern:
        wings(body, c, (bw / 2 + 0.3, top + 2.6, front_z + 4.4), panels)
        r = c["rear_wings"]
        wings(body, dict(c, plan="drake", arm=tuple(a * r["scale"] for a in c["arm"]),
                         fingers=tuple((l * r["scale"], ch * 0.75) for l, ch in c["fingers"])), (bw / 2 - 1.6, top + 1.6, r["z"]), None, pre="_rear")
    else:
        wings(body, c, (bw / 2 - 1.5, top + 1.2, front_z + 7.0), panels)
    L = c["legs"]
    a, b, e = -0.60 + c["hip_pitch"], 0.65 + c["hip_pitch"], -0.40 + c["hip_pitch"]
    hy, hz = bh * 0.10, 3.4
    drop = 7.6 * L * math.cos(a) + 0.2 * math.sin(a) + 7.2 * L * math.cos(b) - 0.2 * math.sin(b) + 4.9 * L * math.cos(e) + SOLE
    ph = c["hip_pitch"]
    hip_h = drop + hy * math.cos(ph) - hz * math.sin(ph)
    hind_legs(hips, c, bw * 0.37, hy, hz)
    fy = bh * 0.14
    if not wyvern:
        front_legs(body, c, bw * 0.40, fy, front_z + 4.6, hip_h - fy)
    tail(hips, c, 7.6)
    details(body, hips, c, top, front_z)
    mid = front_z + bd / 2
    _, y0, y1 = section(c, 0.5)
    saddle(body, bw, y0, y1, mid + 1.0)
    body.pivot = (0, 24.0 - hip_h, 2.0)
    return root, panels
