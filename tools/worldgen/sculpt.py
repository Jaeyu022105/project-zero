"""Statues and rock out of simple solids, for the landmark templates (shrines.py, dominion.py).

A shape is (solid, material, cut): solids are signed distances over numpy grids, the first shape in the list that holds a
cell gives it its material; a cut shape takes cells away from everything after it. Local axes: x to the figure's left
as you face it, y up, -z its front. sculpt() turns the figure and sets its cells.
"""
import numpy as np


def ball(c, r):
    r = (r, r, r) if np.isscalar(r) else r
    return lambda p: (np.sqrt(sum(((p[i] - c[i]) / r[i]) ** 2 for i in range(3))) - 1) * min(r)


def box(c, h, round_=0.0):
    def f(p):
        q = [np.abs(p[i] - c[i]) - h[i] + round_ for i in range(3)]
        out = np.sqrt(sum(np.maximum(v, 0) ** 2 for v in q))
        return out + np.minimum(np.maximum(q[0], np.maximum(q[1], q[2])), 0) - round_
    return f


def rod(a, b, r0, r1=None):
    """A round bar from a to b, its radius going from r0 to r1."""
    r1 = r0 if r1 is None else r1
    d = [b[i] - a[i] for i in range(3)]
    n = sum(v * v for v in d) or 1e-6

    def f(p):
        k = np.clip(sum((p[i] - a[i]) * d[i] for i in range(3)) / n, 0, 1)
        return np.sqrt(sum((p[i] - a[i] - k * d[i]) ** 2 for i in range(3))) - (r0 + (r1 - r0) * k)
    return f


def tapered(c, h0, h1, y0, y1, round_=0.4):
    """A block whose half sizes go from h0 (x, z) at y0 to h1 at y1: skirts, robes, plinths."""
    def f(p):
        k = np.clip((p[1] - y0) / (y1 - y0), 0, 1)
        hx, hz = h0[0] + (h1[0] - h0[0]) * k, h0[1] + (h1[1] - h0[1]) * k
        q = [np.abs(p[0] - c[0]) - hx + round_, np.abs(p[1] - (y0 + y1) / 2) - (y1 - y0) / 2, np.abs(p[2] - c[1]) - hz + round_]
        return np.sqrt(np.maximum(q[0], 0) ** 2 + np.maximum(q[2], 0) ** 2) - round_ + np.maximum(q[1], 0) * 4 \
            + np.minimum(np.maximum(q[0], q[2]), 0)
    return f


TURN = {"north": lambda x, z: (x, z), "south": lambda x, z: (-x, -z), "east": lambda x, z: (-z, x), "west": lambda x, z: (z, -x)}


def sculpt(t, at, shapes, lo, hi, facing="north", scale=1.0, wobble=None, keep=None):
    """Fills the cells of local box lo..hi (in figure units; one unit = `scale` blocks). wobble(x, y, z) roughens the skin."""
    s = scale
    n = [np.arange(int(np.floor(lo[i] * s)), int(np.ceil(hi[i] * s)) + 1) for i in range(3)]
    X, Y, Z = np.meshgrid(*n, indexing="ij")
    p = [X / s, Y / s, Z / s]
    owner = np.full(X.shape, -1)
    gone = np.zeros(X.shape, bool)
    for i, shape in enumerate(shapes):
        inside = shape[0](p) < 0
        if len(shape) > 2 and shape[2]:
            gone |= inside & (owner < 0)
        else:
            owner[(owner < 0) & inside & ~gone] = i
    done = 0
    for a, b, c in zip(*np.nonzero(owner >= 0)):
        dx, y, dz = int(X[a, b, c]), int(Y[a, b, c]), int(Z[a, b, c])
        wx, wz = TURN[facing](dx, dz)
        x, yy, z = at[0] + wx, at[1] + y, at[2] + wz
        if wobble and wobble(x, yy, z):
            continue
        if keep and not keep(x, yy, z):
            continue
        m = shapes[owner[a, b, c]][1]
        t.set(x, yy, z, m(x, yy, z) if callable(m) else m)
        done += 1
    return done
