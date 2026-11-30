"""Preview an Awakening Stone crystal formation (CrystalFormation.java ported to Python).

Run from the repo root: python tools/textures/render_formation.py out.png [small|large|colossal] [seed]
Only exposed faces are drawn. Shared crystal faces are skipped like AwakeningCrystalBlock.skipRendering.
"""
import math
import random
import sys

import numpy as np

import render_model as R

SIZES = {  # minH maxH mainR minSp maxSp minLen maxLen spikeR core
    "small": (6, 8, 1.6, 3, 4, 3, 5, 1.1, 0.10),
    "large": (14, 18, 3.0, 5, 7, 7, 11, 1.8, 0.07),
    "colossal": (26, 32, 5.0, 8, 11, 12, 20, 2.8, 0.05),
}


def build(size, seed, spire=True):
    rnd = random.Random(seed)
    minH, maxH, mainR, minSp, maxSp, minLen, maxLen, spikeR, core = SIZES[size]
    blocks = {}

    def crystal(progress):
        return "awakening_core" if progress < 0.5 and rnd.random() < core else "awakening_crystal"

    def fill(start, d, length, radius):
        ox, oy, oz = start[0] + .5, start[1] + .5, start[2] + .5
        t = 0.0
        while t <= length:
            pr = t / length
            r = radius * (1 - pr) ** 0.85
            if r < 0.35:
                r = 0.35 if pr < 1 else 0
            cx, cy, cz = ox + d[0] * t, oy + d[1] * t, oz + d[2] * t
            ir = math.ceil(r)
            for dx in range(-ir, ir + 1):
                for dy in range(-ir, ir + 1):
                    for dz in range(-ir, ir + 1):
                        if dx * dx + dy * dy + dz * dz > r * r + .25:
                            continue
                        p = (math.floor(cx + dx), math.floor(cy + dy), math.floor(cz + dz))
                        if blocks.get(p) != "awakening_core":
                            blocks[p] = crystal(pr)
            t += 0.5

    def norm(v):
        l = math.sqrt(sum(c * c for c in v))
        return tuple(c / l for c in v)

    def cross(a, b):
        return (a[1] * b[2] - a[2] * b[1], a[2] * b[0] - a[0] * b[2], a[0] * b[1] - a[1] * b[0])

    def spike(start, d, length, radius, needles=True):
        fill(start, d, length, radius)
        if length < 5 or not needles:
            return
        for _ in range(max(1, length // 5) + rnd.randrange(2)):
            along = length * (0.25 + rnd.random() * 0.5)
            helper = (0, 1, 0) if abs(d[1]) < 0.9 else (1, 0, 0)
            s1 = norm(cross(d, helper)); s2 = norm(cross(d, s1))
            a = rnd.random() * math.tau
            out = tuple(s1[i] * math.cos(a) + s2[i] * math.sin(a) for i in range(3))
            tilt = math.radians(45 + rnd.random() * 25)
            bd = norm(tuple(d[i] * math.cos(tilt) + out[i] * math.sin(tilt) for i in range(3)))
            if bd[1] < 0.1:
                bd = norm((bd[0], 0.1, bd[2]))
            pr = radius * (1 - along / length) ** 0.85
            f = [start[i] + .5 + d[i] * along + bd[i] * max(0, pr - .5) for i in range(3)]
            bl = max(3, round(length * (0.25 + rnd.random() * 0.2)))
            fill(tuple(math.floor(c) for c in f), bd, bl, max(0.6, radius * 0.3))

    base = (0, -2, 0)
    height = rnd.randint(minH, maxH) + 2
    if spire:
        # proposed shape: one taller, thicker spire, a few steep leaning spikes hugging it
        height = round(height * 1.3)
        spike(base, norm(((rnd.random() - .5) * .12, 1, (rnd.random() - .5) * .12)), height, mainR * 1.25, needles=False)
        n = max(3, (minSp + maxSp) // 2 - 2)
        step = math.tau / n
        for i in range(n):
            ang = i * step + (rnd.random() - .5) * step * .5
            tilt = math.radians(12 + rnd.random() * 18)
            d = (math.cos(ang) * math.sin(tilt), math.cos(tilt), math.sin(ang) * math.sin(tilt))
            off = mainR * (0.7 + rnd.random() * .4)
            st = (base[0] + round(math.cos(ang) * off), base[1], base[2] + round(math.sin(ang) * off))
            spike(st, d, round(height * (0.35 + rnd.random() * 0.3)), mainR * (0.55 + rnd.random() * 0.25), needles=False)
        for _ in range(n + 2):
            ang = rnd.random() * math.tau
            dist = mainR * (1.6 + rnd.random() * 1.2)
            st = (round(math.cos(ang) * dist), base[1] + 1, round(math.sin(ang) * dist))
            fill(st, norm((math.cos(ang) * .5, 1, math.sin(ang) * .5)), rnd.randint(3, 7), 1.0 + rnd.random() * 0.6)
        n = 0
    else:
        spike(base, norm(((rnd.random() - .5) * .25, 1, (rnd.random() - .5) * .25)), height, mainR)
        n = rnd.randint(minSp, maxSp)
    step = math.tau / max(n, 1)
    for i in range(n):
        ang = i * step + (rnd.random() - .5) * step * .6
        tilt = math.radians(20 + rnd.random() * 30)
        d = (math.cos(ang) * math.sin(tilt), math.cos(tilt), math.sin(ang) * math.sin(tilt))
        off = mainR * (0.4 + rnd.random() * .5)
        st = (base[0] + round(math.cos(ang) * off), base[1] + rnd.randrange(2), base[2] + round(math.sin(ang) * off))
        spike(st, d, rnd.randint(minLen, maxLen), spikeR * (0.75 + rnd.random() * .5))
    if size == "colossal" and not spire:
        foot = math.ceil(mainR + maxLen * 0.6)
        for _ in range(6):
            ang = rnd.random() * math.tau
            dist = foot * (0.8 + rnd.random() * .4)
            st = (int(math.cos(ang) * dist), base[1] + 1, int(math.sin(ang) * dist))
            fill(st, norm((math.cos(ang) * .4, 1, math.sin(ang) * .4)), rnd.randint(3, 6), 1.0)
    # underground part is hidden by the ground
    blocks = {p: b for p, b in blocks.items() if p[1] >= 0}
    clusters = {}
    for p, b in list(blocks.items()):
        if b != "awakening_crystal":
            continue
        exposed = False
        for dvec, face in (((0, 1, 0), "up"), ((1, 0, 0), "east"), ((-1, 0, 0), "west"),
                           ((0, 0, 1), "south"), ((0, 0, -1), "north"), ((0, -1, 0), "down")):
            q = (p[0] + dvec[0], p[1] + dvec[1], p[2] + dvec[2])
            if q not in blocks and q[1] >= 0:
                exposed = True
                if face != "down" and rnd.random() < 0.08:
                    clusters[q] = face
        if not exposed:
            blocks[p] = "awakening_crystal_deep"
    return blocks, {q: f for q, f in clusters.items() if q not in blocks}


ROT = {"up": (0, 0), "north": (90, 0), "south": (90, 180), "east": (90, 90), "west": (90, 270), "down": (180, 0)}


def _rot_point(p, xr, yr):
    x, y, z = p[0] - 8, p[1] - 8, p[2] - 8
    for _ in range(xr // 90):   # up -> north
        y, z = z, -y
    for _ in range(yr // 90):   # north -> east
        x, z = -z, x
    return (x + 8, y + 8, z + 8)


def quads_for(blocks, clusters):
    quads = []
    faces = {"up": (0, 1, 0), "down": (0, -1, 0), "north": (0, 0, -1), "south": (0, 0, 1),
             "east": (1, 0, 0), "west": (-1, 0, 0)}
    for p, b in blocks.items():
        tex = R.load_texture(f"projectzero:block/{b}", {})
        for f, d in faces.items():
            q = (p[0] + d[0], p[1] + d[1], p[2] + d[2])
            nb = blocks.get(q)
            if nb is not None and (nb != "awakening_crystal" or b == "awakening_crystal"):
                if not (b != "awakening_crystal" and nb == "awakening_crystal"):
                    continue
            if f == "down" and p[1] == 0:
                continue
            a, bb = (0, 0, 0), (16, 16, 16)
            corners = [(c[0] + p[0] * 16, c[1] + p[1] * 16, c[2] + p[2] * 16) for c in R.face_quad(f, a, bb)]
            quads.append((corners, tex, R.default_uv(f, a, bb), 0, f, True))
    model = R.load_model("projectzero:block/awakening_cluster")
    tex_map = model.get("textures", {})
    for p, facing in clusters.items():
        xr, yr = ROT[facing]
        for el in model["elements"]:
            for f, fd in el["faces"].items():
                tex = R.load_texture(fd["texture"], tex_map)
                uv = fd.get("uv") or R.default_uv(f, el["from"], el["to"])
                cs = [_rot_point(R.rotate(c, el.get("rotation")), xr, yr) for c in R.face_quad(f, el["from"], el["to"])]
                cs = [(c[0] + p[0] * 16, c[1] + p[1] * 16, c[2] + p[2] * 16) for c in cs]
                quads.append((cs, tex, uv, fd.get("rotation", 0), f, True))
    return quads


def ground_quads(radius):
    tex = R.load_texture("projectzero:block/crystal_moss", {})
    out = []
    for x in range(-radius, radius + 1):
        for z in range(-radius, radius + 1):
            a, b = (0, 0, 0), (16, 16, 16)
            cs = [(c[0] + x * 16, c[1] - 16, c[2] + z * 16) for c in R.face_quad("up", a, b)]
            out.append((cs, tex, R.default_uv("up", a, b), 0, "up", True))
    return out


if __name__ == "__main__":
    out = sys.argv[1]
    size = sys.argv[2] if len(sys.argv) > 2 else "colossal"
    seed = int(sys.argv[3]) if len(sys.argv) > 3 else 7
    blocks, clusters = build(size, seed)
    ys = [p[1] for p in blocks]
    h = max(ys) + 1
    rad = max(max(abs(p[0]), abs(p[2])) for p in blocks) + 2
    scale = min(1100 / (h * 16 * 1.05 + rad * 16), 1000 / (rad * 2 * 16 * 1.45))
    cam = R.Camera(yaw=35, pitch=22, scale=scale, size=(1000, 1100), center=(0.5, h * 0.45, 0.5))
    R.render_quads(ground_quads(rad) + quads_for(blocks, clusters), out, cam)
    print(len(blocks), "blocks", len(clusters), "clusters, height", h)
