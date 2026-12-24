"""Building kit for the detailed 3D item models (tools/textures/items_3d.py).

Owner 2026-12-24: "full detail for items and weapons too". Owner the same day, about a round, smooth whip: "it looks
too 3d for minecraft". So everything here is cubes: square and plus-shaped sections, steps of half a pixel or more,
and a pixel texture at one density (two texels per model pixel) on every face. No rounded tubes.

Rings of tilted cubes still read as round, and the owner said the same about the first ring and crown. Such items go
through blocky(), which snaps the sketch to whole-pixel cubes with nothing tilted, like a vanilla block model.

An item is a Kit: a palette of materials plus cubes. Each material is an 8x8 swatch drawn for what it is (bone grain,
fur strands, crystal facets, metal sheen...) on the item's own 32x32 sheet.
"""
from __future__ import annotations

import math
import random

import numpy as np
from PIL import Image

FACES = ("north", "south", "east", "west", "up", "down")


def rgb(v):
    return ((v >> 16) & 255, (v >> 8) & 255, v & 255)


def _swatch(px, ox, oy, color, mat, rnd):
    """One 8x8 material swatch. Highlights lean warm, shadows lean cool."""
    base = rgb(color)
    streak = [rnd.uniform(-1, 1) for _ in range(8)]
    blot = [[rnd.uniform(-1, 1) for _ in range(4)] for _ in range(4)]
    for y in range(8):
        for x in range(8):
            b = blot[y // 2][x // 2]
            n = rnd.uniform(-1, 1)
            k, a = 0.0, 255
            if mat == "bone":
                k = 0.07 * streak[x] + 0.04 * b + (-0.20 if (x, y) in ((2, 1), (2, 2), (3, 3), (6, 5), (6, 6)) else 0)
            elif mat == "metal":
                k = 0.14 - 0.035 * ((x + y) % 8) + (0.16 if (x + y) in (3, 11) else 0) + 0.02 * n
            elif mat == "steel":            # the calm metal of forged blades: a soft sheen and one faint scratch
                k = 0.05 - 0.014 * ((x + y) % 8) + (0.07 if (x + y) == 3 else 0) - (0.05 if (x, y) in ((5, 2), (6, 1)) else 0)
            elif mat == "worn":
                k = 0.08 * b + 0.05 * n + (0.20 if (x + 2 * y) % 13 == 0 else 0) + (-0.18 if (3 * x + y) % 11 == 0 else 0)
            elif mat == "fur":
                k = 0.17 * streak[x] + (0.15 if (y + int(streak[x] * 9)) % 5 == 0 else 0) - (0.14 if (y + x * 3) % 7 == 0 else 0)
            elif mat == "gem":
                d = (x - y) % 8
                k = 0.28 if d in (0, 1) else 0.08 if d in (2, 3, 4) else -0.16
                k += 0.25 if (x, y) in ((1, 1), (5, 5)) else 0
            elif mat == "skin":
                k = 0.11 * b + 0.05 * n
            elif mat == "wood":
                k = 0.13 * streak[x] + 0.03 * n - (0.18 if (x, y) in ((5, 2), (5, 3), (4, 4), (1, 6)) else 0)
            elif mat == "stone":
                k = 0.10 * b + 0.06 * n - (0.22 if (x, y) in ((1, 2), (2, 3), (3, 3), (4, 4), (6, 6)) else 0)
            elif mat == "cloth":
                k = (0.07 if (x + y) % 2 else -0.07) + 0.05 * b
            elif mat == "scale":
                yy, xx = y % 4, (x + (2 if y >= 4 else 0)) % 4
                k = (-0.24 if yy == 3 or (yy == 2 and xx in (0, 3)) else 0.16 if yy == 0 and xx in (1, 2) else 0.02)
            elif mat == "flesh":
                k = 0.10 * b + (0.24 if (x + y * 2 + int(blot[y // 4][0] * 3)) % 9 == 0 else 0) + 0.03 * n
            elif mat == "glow":
                r = max(abs(x - 3.5), abs(y - 3.5))
                k = 0.34 if r < 1 else 0.18 if r < 2 else 0.04 if r < 3 else -0.10
            elif mat == "chitin":
                k = (0.32 if x == 2 and y < 6 else 0.14 if x in (1, 3) else -0.05) + 0.03 * n - (0.16 if y == 7 else 0)
            elif mat == "paper":
                k = 0.03 * n + 0.04 * b
            elif mat == "leaf":
                k = (0.18 if x == 4 else 0.10 if (x + y) % 4 == 0 else -0.04) + 0.03 * n
            elif mat == "wrap":
                k = 0.14 if (x + y) % 4 < 2 else -0.12
            elif mat == "jelly":
                k, a = 0.08 * b + (0.35 if (x, y) in ((1, 1), (2, 1), (1, 2)) else 0), 190
            elif mat == "glass":
                k, a = (0.30 if x in (1, 2) else 0.0), 96
            elif mat == "ink":
                k = 0.0
            if mat not in ("ink",):
                k += 0.05 if y == 0 else -0.05 if y == 7 else 0
            c = [v * (1 + k) for v in base]
            if k > 0:
                c = [c[0] + 26 * k, c[1] + 16 * k, c[2]]
            else:
                c = [c[0], c[1] - 4 * k, c[2] - 34 * k]
            px[ox + x, oy + y] = tuple(max(0, min(255, int(v))) for v in c) + (a,)


def _turn(p, rot, back=False):
    """Turns points about an element's rotation, or back into its own frame."""
    t = math.radians(-rot["angle"] if back else rot["angle"])
    c, s = math.cos(t), math.sin(t)
    o = np.array(rot["origin"])
    x, y, z = np.moveaxis(np.asarray(p, float) - o, -1, 0)
    q = {"x": (x, y * c - z * s, y * s + z * c), "y": (x * c + z * s, y, -x * s + z * c),
         "z": (x * c - y * s, x * s + y * c, z)}[rot["axis"]]
    return np.stack(q, -1) + o


class Kit:
    """name -> palette {key: (0xRRGGBB, material)}. Keys used with glow=True shine in the dark."""

    def __init__(self, name, **pal):
        assert len(pal) <= 16, name
        self.name, self.pal, self.els = name, pal, []
        self.slot = {k: (i % 4 * 8, i // 4 * 8) for i, k in enumerate(pal)}
        self.density = 2          # texels per model pixel: 2 in the sketch, 1 once snapped
        self.alpha = any(m in ("jelly", "glass") for _, m in pal.values())

    def sheet(self):
        img = Image.new("RGBA", (32, 32), (0, 0, 0, 0))
        px = img.load()
        rnd = random.Random(sum(ord(c) * (i + 3) for i, c in enumerate(self.name)))
        for k, (color, mat) in self.pal.items():
            _swatch(px, *self.slot[k], color, mat, rnd)
        return img

    # ------------------------------------------------------------ cubes
    def _uv(self, part, u0, u1, v0, v1):
        """Placed by position, so stacked cubes carry one pattern on."""
        ox, oy = self.slot[part]
        k = self.density

        def span(a, b):
            n = max(1.0, min(8.0, abs(b - a) * k))
            s = (min(a, b) * k) % 8
            if s + n > 8:
                s = 8 - n
            return s, s + n
        a, b = span(u0, u1)
        c, d = span(v0, v1)
        return [round((ox + a) / 2, 3), round((oy + c) / 2, 3), round((ox + b) / 2, 3), round((oy + d) / 2, 3)]

    def box(self, x0, y0, z0, x1, y1, z1, part, rot=None, glow=False):
        x0, x1 = sorted((x0, x1)); y0, y1 = sorted((y0, y1)); z0, z1 = sorted((z0, z1))
        uv = {"north": (-x1, -x0, -y1, -y0), "south": (x0, x1, -y1, -y0), "east": (-z1, -z0, -y1, -y0),
              "west": (z0, z1, -y1, -y0), "up": (x0, x1, z0, z1), "down": (x0, x1, -z1, -z0)}
        e = {"from": [round(v, 3) for v in (x0, y0, z0)], "to": [round(v, 3) for v in (x1, y1, z1)],
             "faces": {f: {"uv": self._uv(part, *uv[f]), "texture": "#parts"} for f in FACES}, "_p": part}
        if rot:
            axis, angle, origin = rot
            assert angle in (-45, -22.5, 0, 22.5, 45), (self.name, angle)
            if angle:
                e["rotation"] = {"angle": angle, "axis": axis, "origin": [round(v, 3) for v in origin]}
        if glow:
            for f in e["faces"].values():
                f["forge_data"] = {"block_light": 15, "sky_light": 15}
            e["shade"] = False
        self.els.append(e)
        return self

    def c(self, x, y, z, w, h, d, part, rot=None, glow=False):
        """A cube by centre and full size; rot = (axis, angle) turns it about its own centre."""
        r = (rot[0], rot[1], rot[2] if len(rot) > 2 else (x, y, z)) if rot else None
        return self.box(x - w / 2, y - h / 2, z - d / 2, x + w / 2, y + h / 2, z + d / 2, part, r, glow)

    def ball(self, x, y, z, rx, ry, rz, part, step=1.0, glow=False):
        """A stepped cube ball: layers with a plus-shaped section. part may be a function of height 0..1."""
        n = max(3, round(2 * ry / step))
        h = 2 * ry / n
        for i in range(n):
            f = (i + 0.5) / n
            s = math.sqrt(max(0.05, 1 - (2 * f - 1) ** 2))
            p = part(f) if callable(part) else part
            y0 = y - ry + i * h
            for a, b in ((1.0, 0.62), (0.62, 1.0)):
                w, d = max(0.25, round(rx * s * a * 4) / 4), max(0.25, round(rz * s * b * 4) / 4)
                self.box(x - w, y0, z - d, x + w, y0 + h, z + d, p, glow=glow)
        return self

    def tube(self, pts, radii, part, step=1.0, flat=1.0, glow=False):
        """Cubes stepped along a bent line (list of points, one radius per point). flat < 1 thins it in z."""
        segs = list(zip(pts, pts[1:], radii, radii[1:]))
        total = sum(math.dist(a, b) for a, b, *_ in segs)
        run = 0.0
        for a, b, r0, r1 in segs:
            d = [b[i] - a[i] for i in range(3)]
            ax = max(range(3), key=lambda i: abs(d[i]))
            n = max(1, round(abs(d[ax]) / step))
            L = math.dist(a, b)
            for i in range(n):
                t = (i + 0.5) / n
                f = (run + L * t) / total
                r = max(0.2, r0 + (r1 - r0) * t)
                c = [a[j] + d[j] * t for j in range(3)]
                half = [r, r, r * flat]
                half[ax] = abs(d[ax]) / n / 2 + 0.05
                p = part(f) if callable(part) else part
                if r > 1.1:     # thick parts get their corners cut, thin ones stay square
                    o = [j for j in range(3) if j != ax]
                    for q in o:
                        h2 = list(half); h2[q] *= 0.66
                        self.box(*[c[j] - h2[j] for j in range(3)], *[c[j] + h2[j] for j in range(3)], p, glow=glow)
                else:
                    self.box(*[c[j] - half[j] for j in range(3)], *[c[j] + half[j] for j in range(3)], p, glow=glow)
            run += L
        return self

    def arc(self, p0, p1, p2, r0, r1, part, n=6, **kw):
        """A tube along a bend from p0 to p2 pulled towards p1."""
        pts, rad = [], []
        for i in range(n + 1):
            t = i / n
            pts.append([(1 - t) ** 2 * p0[j] + 2 * t * (1 - t) * p1[j] + t * t * p2[j] for j in range(3)])
            rad.append(r0 + (r1 - r0) * t)
        return self.tube(pts, rad, part, **kw)

    def ring(self, x, y, z, R, w, d, part, axis="z", n=16, a0=0.0, a1=360.0, glow=False):
        """A ring of cubes: R to the middle of the band, w thick outwards, d deep along the axis."""
        n = max(1, round(n * (a1 - a0) / 360))
        L = 2 * R * math.tan(math.pi * (a1 - a0) / 360 / n) + w * 0.35
        for i in range(n):
            deg = a0 + (i + 0.5) * (a1 - a0) / n
            deg = round(deg / 22.5 - 0.5 * (n == 16)) * 22.5 if n in (8, 16) and a1 - a0 == 360 else deg
            t = math.radians(deg)
            u, v = math.cos(t) * R, math.sin(t) * R
            turn = (deg + 45) % 90 - 45                         # nearest square direction
            turn = round(turn / 22.5) * 22.5
            flat_ = round((deg - turn) / 90) % 2 == 0            # radial axis lies along u, else along v
            su, sv = (w, L) if flat_ else (L, w)
            p = part(i) if callable(part) else part
            if axis == "z":
                self.c(x + u, y + v, z, su, sv, d, p, ("z", turn), glow)
            elif axis == "y":
                self.c(x + u, y, z + v, su, d, sv, p, ("y", -turn), glow)
            else:
                self.c(x, y + v, z + u, d, sv, su, p, ("x", -turn), glow)
        return self

    def crystal(self, x, y, z, h, r, part, tip=None, lean=None, core=None, glow=True):
        """A square crystal standing at (x, y, z), turned 45 degrees, stepping in to its point."""
        rows = ((0.0, 0.55, 0.8), (0.12, 0.6, 1.0), (0.6, 0.18, 0.72), (0.76, 0.14, 0.45), (0.89, 0.11, 0.2))
        for i, (f, l, k) in enumerate(rows):
            top = y + h * min(1.0, f + l) if i > 1 else y + h * (0.12 if i == 0 else 0.62)
            p = tip if tip and i >= 3 else part
            rot = (lean[0], lean[1], (x, y, z)) if lean else ("y", 45, (x, y, z))
            self.box(x - r * k, y + h * f, z - r * k, x + r * k, top, z + r * k, p, rot, glow)
        if core:
            rot = (lean[0], lean[1], (x, y, z)) if lean else None
            self.box(x - r * 0.75, y + h * 0.1, z - r * 0.75, x + r * 0.75, y + h * 0.66, z + r * 0.75, core, rot, glow)
        return self

    def plate(self, rows, part, z=8.0, th=1.0, bulge=0.0, x=8.0, top=None, rh=1.0, cw=1.0, dip=None, glow=False):
        """A shaped sheet: rows = [(left, right), ...] from the top down, offsets from x. bulge pushes the middle
        forward (+z); dip(x, y) adds depth; part may be a function (col, row) -> part."""
        n = len(rows)
        top = 8 + n * rh / 2 if top is None else top
        lo, hi = min(a for a, _ in rows), max(b for _, b in rows)
        for j, (a, b) in enumerate(rows):
            y1 = top - j * rh
            cells, u = [], a
            while u < b - 1e-6:
                v = min(b, u + cw)
                m = (u + v) / 2
                fx = (m - (lo + hi) / 2) / max(0.5, (hi - lo) / 2)
                fy = (j + 0.5) / n * 2 - 1
                zz = bulge * max(0.0, 1 - fx * fx) * max(0.0, 1 - 0.7 * fy * fy) + (dip(m, y1) if dip else 0)
                zz = round(zz * 2) / 2
                p = part(m, j) if callable(part) else part
                if cells and cells[-1][2:] == [zz, p]:
                    cells[-1][1] = v
                else:
                    cells.append([u, v, zz, p])
                u = v
            for u, v, zz, p in cells:
                self.box(x + u, y1 - rh, z + zz - th / 2, x + v, y1, z + zz + th / 2, p, glow=glow)
        return self

    # ------------------------------------------------------------ snapping
    def blocky(self, cover=0.34):
        """The same item in whole-pixel cubes: every pixel of the grid takes the material that fills it most."""
        lo, n, ss = -8, 32, 4
        g = n * ss
        at = lo + (np.arange(g) + 0.5) / ss
        parts = list(self.pal)
        lab = np.full((g, g, g), -1, np.int8)
        shine = {e["_p"]: e.get("shade", True) is False for e in self.els}
        size = {k: 0.0 for k in parts}
        touched = []
        # Big cubes first, so what sits on them ends up on top.
        for e in sorted(self.els, key=lambda e: -math.prod(b - a for a, b in zip(e["from"], e["to"]))):
            a, b, rot = np.array(e["from"]), np.array(e["to"]), e.get("rotation")
            mid, half = (a + b) / 2, (b - a) / 2
            if rot:
                mid, half = _turn(mid, rot), np.full(3, np.linalg.norm(half))
            cut = tuple(slice(max(0, int((m - h - lo) * ss) - 1), min(g, int((m + h - lo) * ss) + 2)) for m, h in zip(mid, half))
            pts = np.stack(np.meshgrid(*(at[c] for c in cut), indexing="ij"), -1)
            if rot:
                pts = _turn(pts, rot, back=True)
            lab[cut][((pts >= a) & (pts <= b)).all(-1)] = parts.index(e["_p"])
            size[e["_p"]] = max(size[e["_p"]], float(np.prod(b - a)))
            touched.append((mid, parts.index(e["_p"])))
        cells = lab.reshape(n, ss, n, ss, n, ss).transpose(0, 2, 4, 1, 3, 5).reshape(n, n, n, -1)
        count = np.stack([(cells == i).sum(-1) for i in range(len(parts))], -1)
        # A material made of small cubes (straps, teeth, brows) wins a shared pixel sooner than the bulk behind it.
        vol = np.array([size[k] for k in parts])
        solid = (count * np.where(vol < 6, 1.9, 1.0)).sum(-1) >= cover * ss ** 3
        grid = np.where(solid, (count * np.where(vol < 6, 2.6, np.where(vol < 16, 1.6, 1.0))).argmax(-1), -1)
        # Thin cords and loose bits would fall through the grid: each keeps at least the pixel at its middle.
        for mid, i in touched:
            x, y, z = (int(v) for v in np.clip(np.floor(mid - lo + 1e-6), 1, n - 2))
            if (grid[x - 1:x + 2, y - 1:y + 2, z - 1:z + 2] >= 0).sum() < 3 or not solid[x, y, z]:
                if grid[x, y, z] < 0:
                    grid[x, y, z] = i
        out = Kit(self.name, **self.pal)
        out.density = 1
        done = grid < 0
        for x, y, z in np.argwhere(~done):
            if done[x, y, z]:
                continue
            i, w, h, d = grid[x, y, z], 1, 1, 1
            free = (grid == i) & ~done
            while w < 8 and x + w < n and free[x + w, y, z]:
                w += 1
            while h < 8 and y + h < n and free[x:x + w, y + h, z].all():
                h += 1
            while d < 8 and z + d < n and free[x:x + w, y:y + h, z + d].all():
                d += 1
            done[x:x + w, y:y + h, z:z + d] = True
            k = parts[i]
            out.box(*(int(v) + lo for v in (x, y, z)), *(int(v) + lo for v in (x + w, y + h, z + d)), k, glow=shine[k])
        return out

    # ------------------------------------------------------------ output
    def finish(self):
        """Drops faces buried in a neighbour and nudges cubes apart so no two faces fight."""
        solid = [e for e in self.els if "rotation" not in e and self.pal[e["_p"]][1] not in ("jelly", "glass")]
        axis = {"west": (0, 0), "east": (0, 1), "down": (1, 0), "up": (1, 1), "north": (2, 0), "south": (2, 1)}
        flush = 0.01 if self.density == 1 else -0.01       # snapped cubes meet edge to edge
        out = []
        for i, e in enumerate(self.els):
            faces = dict(e["faces"])
            if "rotation" not in e:
                for f, (a, hi) in axis.items():
                    v = e["to" if hi else "from"][a]
                    for o in solid:
                        if o is e or not (o["from"][a] - flush < v < o["to"][a] + flush):
                            continue
                        if all(o["from"][b] <= e["from"][b] + 1e-6 and o["to"][b] >= e["to"][b] - 1e-6
                               for b in range(3) if b != a):
                            faces.pop(f, None)
                            break
            if not faces:
                continue
            g = (i % 6) * 0.004 if self.density != 1 else 0.0
            n = {k: v for k, v in e.items() if k not in ("_p", "faces")}
            n["from"] = [round(v - g, 3) for v in e["from"]]
            n["to"] = [round(v + g, 3) for v in e["to"]]
            n["faces"] = faces
            assert all(-16 <= v <= 32 for v in n["from"] + n["to"]), self.name
            out.append(n)
        return out
