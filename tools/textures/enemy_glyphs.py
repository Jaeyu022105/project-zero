"""Magic circles of the monsters (DESIGN-DOCUMENT §38): one design per kind of caster, in the line art of the players'
circles (magic_circles_hd.py, whose Pen draws them) but never the players' own figures.

Each design has four white, premultiplied masks the client tints and turns on its own:
  <style>_outer  512 px  the outer band, radius 0.70 to 1
  <style>_inner  512 px  the figure inside it
  <style>_sign   128 px  a small whole circle, for fans, orbits, trails and the roof edge
  <style>_wall   512x64  letters that stand upright on the rim
plus ring, cone and hand, which every design shares.
Run: python3 tools/textures/enemy_glyphs.py [style ...]
"""
import math
import os
import random
import sys

import numpy as np
from PIL import Image, ImageDraw, ImageFilter

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from magic_circles_hd import Pen, SS, TAU, glyph  # noqa: E402

OUT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "..", "src", "main", "resources", "assets", "projectzero",
                   "textures", "entity", "magic", "enemy")
C, S = math.cos, math.sin
UP = TAU / 4


def at(r, a):
    return C(a) * r, S(a) * r


def finish(im, w, h, round_mask):
    lines = im.resize((w, h), Image.LANCZOS)
    glow = np.asarray(lines.filter(ImageFilter.GaussianBlur(max(w, h) / 128 * 1.8)), np.uint16)
    v = np.minimum(255, np.asarray(lines, np.uint16) + glow * 5 // 9).astype(np.float32)
    if round_mask:
        y, x = np.mgrid[0:h, 0:w]
        r = np.hypot(x + 0.5 - w / 2, y + 0.5 - h / 2) / (w / 2)
        v *= np.clip((0.995 - r) / 0.04, 0, 1)
    else:
        v[0] = v[-1] = 0
    v = v.astype(np.uint8)
    return Image.fromarray(np.dstack([v] * 4), "RGBA")


class P(Pen):
    """The players' pen plus the shapes the monsters' circles are made of."""

    def path(self, pts, width=2.0, closed=False, fill=None):
        if fill is not None:
            self.d.polygon([self.p(*q) for q in pts], fill=fill)
        self.line(pts, width, closed=closed)

    def ring_of(self, n, r, fn, rot=UP):
        for i in range(n):
            fn(i, rot + TAU * i / n)

    def local(self, x, y, a, pts):
        """Points given with +y outward at angle a, moved to (x, y)."""
        ca, sa = C(a - UP), S(a - UP)
        return [(x + px * ca - py * sa, y + px * sa + py * ca) for px, py in pts]

    def stamp(self, r, a, pts, width=1.8, closed=False, fill=None):
        self.path(self.local(*at(r, a), a, pts), width, closed, fill)

    def oval(self, x, y, rx, ry, a=0.0, width=1.8, fill=None):
        ca, sa = C(a), S(a)
        self.path([(x + C(t) * rx * ca - S(t) * ry * sa, y + C(t) * rx * sa + S(t) * ry * ca)
                   for t in (TAU * k / 28 for k in range(28))], width, True, fill)

    def wave(self, r, amp, n, width=1.8, phase=0.0, steps=360):
        self.path([at(r + amp * S(n * TAU * i / steps + phase), TAU * i / steps) for i in range(steps)], width, True)


def brush(pen, r, a0, a1, w0, w1, seed):
    """A brush stroke along a circle: fat where it starts, split and dry where it ends."""
    rnd = random.Random(seed)
    n = 90
    for hair in range(9):
        off = (hair / 8 - 0.5)
        end = 1.0 - abs(rnd.random()) * 0.22
        pts = []
        for i in range(int(n * end)):
            f = i / n
            pts.append(at(r + off * (w0 + (w1 - w0) * f), a0 + (a1 - a0) * f))
        pen.line(pts, 3.4 if hair % 2 else 2.4)


# ------------------------------------------------------------------ the letters each caster writes with
def seal_letter(pen, x, y, a, s, rnd):
    """A square seal-script letter of our own: bars in a frame and a small ring. It spells nothing."""
    bars = [[(-1, 1), (1, 1)], [(-1, 0), (1, 0)], [(-1, -1), (1, -1)], [(-1, 1), (-1, -1)], [(1, 1), (1, -1)],
            [(0, 1), (0, -1)], [(-0.5, 0.5), (0.5, 0.5)], [(-0.5, -0.5), (0.5, -0.5)], [(0, 0), (1, -1)], [(0, 0), (-1, -1)]]
    for b in rnd.sample(bars, rnd.randint(4, 6)):
        pen.line(pen.local(x, y, a, [(px * s, py * s) for px, py in b]), 1.9)
    q = rnd.choice(((-1.0, 0.5), (1.0, -0.5), (0.5, 1.0), (-0.5, -1.0)))   # a ring no real letter has
    pen.oval(*pen.local(x, y, a, [(q[0] * s, q[1] * s)])[0], 0.26 * s, 0.26 * s, 0, 1.4)


def picture(pen, x, y, a, s, k):
    """Tomb pictures: eye, bird, reed, water, jar, sun, beetle, snake."""
    L = lambda pts, c=False: pen.path(pen.local(x, y, a, [(px * s, py * s) for px, py in pts]), 1.8, c)
    circ = lambda cx, cy, r: L([(cx + C(TAU * i / 14) * r, cy + S(TAU * i / 14) * r) for i in range(14)], True)
    k %= 8
    if k == 0:
        L([(-1, 0), (-0.4, 0.5), (0.4, 0.5), (1, 0), (0.4, -0.35), (-0.4, -0.35)], True); circ(0, 0.05, 0.28); L([(-0.2, -0.35), (-0.5, -1)])
    elif k == 1:
        L([(-1, 0.6), (-0.4, 0.9), (0, 0.4), (0.9, -0.3), (0.2, -0.4), (-0.4, 0.1), (-0.5, 0.6)], True); L([(0, -0.4), (0, -1), (0.4, -1)])
    elif k == 2:
        L([(0, -1), (0, 0.9)]); L([(0, 0.9), (0.6, 0.5), (0.5, -0.1), (0, 0.1)])
    elif k == 3:
        for yy in (0.5, 0, -0.5): L([(-1, yy), (-0.6, yy + 0.3), (-0.2, yy), (0.2, yy + 0.3), (0.6, yy), (1, yy + 0.3)])
    elif k == 4:
        L([(-0.4, 0.9), (0.4, 0.9), (0.3, 0.5), (0.6, 0), (0.3, -0.9), (-0.3, -0.9), (-0.6, 0), (-0.3, 0.5)], True)
    elif k == 5:
        circ(0, 0.2, 0.55); L([(-0.9, -0.7), (0.9, -0.7)])
    elif k == 6:
        circ(0, -0.1, 0.5); L([(0, 0.4), (0, -0.6)]); L([(-0.5, 0), (-1, 0.5)]); L([(0.5, 0), (1, 0.5)]); circ(0, 0.7, 0.2)
    else:
        L([(-1, -0.6), (-0.5, 0.1), (0, -0.6), (0.5, 0.1), (0.8, 0.8), (0.4, 0.6)])


def bone(pen, x, y, a, s):
    pen.path(pen.local(x, y, a, [(-0.12 * s, -0.7 * s), (-0.12 * s, 0.7 * s)]), 1.8)
    pen.path(pen.local(x, y, a, [(0.12 * s, -0.7 * s), (0.12 * s, 0.7 * s)]), 1.8)
    for sx in (-1, 1):
        for sy in (-1, 1):
            cx, cy = pen.local(x, y, a, [(0.17 * s * sx, 0.82 * s * sy)])[0]
            pen.oval(cx, cy, 0.17 * s, 0.17 * s)


def note(pen, x, y, a, s, k):
    """Square notes on a stem, the way the drowned choir wrote them."""
    pen.path(pen.local(x, y, a, [(-0.4 * s, 0), (0, 0.4 * s), (0.4 * s, 0), (0, -0.4 * s)]), 1.6, True, 255 if k % 2 else None)
    if k % 3:
        pen.path(pen.local(x, y, a, [(0.4 * s, 0), (0.4 * s, 1.5 * s if k % 3 == 1 else -1.5 * s)]), 1.6)


def star4(pen, x, y, s, a=0.0, fill=255):
    pen.path([(x + C(a + TAU * i / 8) * (s if i % 2 == 0 else s * 0.28), y + S(a + TAU * i / 8) * (s if i % 2 == 0 else s * 0.28))
              for i in range(8)], 1.2, True, fill)


# ------------------------------------------------------------------ the designs: (outer, inner, sign, wall letter)
def rims(pen, lo=0.78, hi=1.0):
    pen.circle(hi, 3.0); pen.circle(hi - 0.03, 1.2); pen.circle(lo, 2.4)


# Halvorn: a station clock inside a loop of track, the line map in the middle.
def timetable(o, i, g):
    o.circle(1.0, 3.0); o.circle(0.955, 1.6); o.circle(0.865, 1.6); o.circle(0.72, 2.4)
    o.ring_of(60, 0, lambda k, a: o.stamp(0.91, a, [(-0.012, -0.062), (-0.012, 0.062), (0.012, 0.062), (0.012, -0.062)], 1.2, True))
    for k in range(12):
        a = UP - TAU * k / 12
        n = [3, 1, 2, 3, 2, 1, 2, 3, 4, 2, 1, 2][k]
        for b in range(n):
            o.stamp(0.79, a, [((b - (n - 1) / 2) * 0.028, -0.045), ((b - (n - 1) / 2) * 0.028, 0.045)], 3.4 if k % 3 == 0 else 2.0)
    i.circle(0.66, 1.6)
    lines = [[(-0.6, -0.2), (-0.3, -0.2), (0.0, 0.1), (0.3, 0.1), (0.6, 0.22)], [(-0.45, 0.45), (-0.2, 0.2), (-0.2, -0.3), (0.1, -0.6)],
             [(0.15, 0.62), (0.15, 0.25), (0.42, -0.02), (0.42, -0.48)], [(-0.5, 0.05), (-0.2, 0.05), (0.15, -0.3), (0.55, -0.3)]]
    for l in lines:
        i.line(l, 5.0)
        for q in l[1:-1]:
            i.disc(*q, 0.045); i.disc(*q, 0.024, 0)
        for q in (l[0], l[-1]):
            i.line([(q[0] - 0.035, q[1]), (q[0] + 0.035, q[1])], 7)
    g.circle(0.95, 7); g.circle(0.7, 3); g.line([(0, 0), (0, 0.6)], 8); g.line([(0, 0), (0.42, -0.2)], 8); g.disc(0, 0, 0.1)


# Brondt: a cogwheel with rivets, the anvil and crossed hammers.
def forge(o, i, g):
    n = 24
    pts = []
    for k in range(n):
        for f, r in ((0.0, 0.92), (0.22, 0.92), (0.30, 1.0), (0.70, 1.0), (0.78, 0.92)):
            pts.append(at(r, TAU * (k + f) / n))
    o.path(pts, 3.0, True)
    o.circle(0.87, 1.6); o.circle(0.72, 3.0)
    o.ring_of(24, 0, lambda k, a: (o.disc(*at(0.795, a), 0.022), o.oval(*at(0.795, a), 0.036, 0.036, 0, 1.2)) if k % 2 == 0
              else o.stamp(0.795, a, [(-0.045, 0), (0, 0.04), (0.045, 0), (0, -0.04)], 1.8, True))
    i.circle(0.66, 2.0)
    for s in (-1, 1):
        a = UP + s * 0.75
        x, y = at(0.02, a)
        i.path(i.local(0, 0, a, [(-0.03, -0.5), (-0.03, 0.36), (0.03, 0.36), (0.03, -0.5)]), 2.2, True)
        i.path(i.local(0, 0, a, [(-0.16, 0.36), (0.16, 0.36), (0.16, 0.56), (-0.16, 0.56)]), 2.4, True, 90)
    i.path([(-0.34, 0.04), (0.2, 0.04), (0.42, -0.04), (0.2, -0.1), (0.1, -0.1), (0.1, -0.24), (0.22, -0.34), (-0.22, -0.34), (-0.1, -0.24),
            (-0.1, -0.1), (-0.26, -0.1)], 2.6, True, 150)
    g.circle(0.9, 7); g.path([(-0.5, 0.35), (0.3, 0.35), (0.62, 0.18), (0.25, 0.05), (0.15, -0.2), (0.35, -0.45), (-0.35, -0.45), (-0.15, -0.2), (-0.3, 0.05)], 5, True, 140)
    g.ring_of(8, 0, lambda k, a: g.disc(*at(0.9, a), 0.08))


# Haesol and the reapers: one stroke of the brush round a page of seals.
def ledger(o, i, g):
    brush(o, 0.93, UP + 0.25, UP + 0.25 + TAU * 0.955, 0.12, 0.05, 7)
    o.circle(0.84, 1.4); o.circle(0.70, 2.2)
    rnd = random.Random(12)
    o.ring_of(20, 0, lambda k, a: seal_letter(o, *at(0.77, a), a, 0.042, rnd))
    for h in (0.56, 0.52):
        i.path([(-h, -h * 0.9), (h, -h * 0.9), (h, h * 0.9), (-h, h * 0.9)], 2.6 if h > 0.54 else 1.2, True)
    for c in range(1, 5):
        x = 0.52 - c * 0.208
        i.line([(x, -0.46), (x, 0.46)], 1.2)
    rnd = random.Random(5)
    for c in range(5):
        for r in range(4 if c else 3):
            seal_letter(i, 0.416 - c * 0.208, 0.35 - r * 0.235, UP, 0.066, rnd)
    i.path([(0.3, -0.27), (0.49, -0.27), (0.49, -0.45), (0.3, -0.45)], 3.2, True, 120)
    g.path([(-0.62, -0.62), (0.62, -0.62), (0.62, 0.62), (-0.62, 0.62)], 9, True); g.circle(0.94, 4)
    seal_letter(g, 0, 0, UP, 0.36, random.Random(3)); seal_letter(g, 0, 0, UP, 0.36, random.Random(8))


# Aurelith: a star chart, degree marks on the rim and constellations that are nobody's.
def starchart(o, i, g):
    rims(o, 0.74)
    o.circle(0.885, 1.0)
    o.ring_of(180, 0, lambda k, a: o.line([at(0.97, a), at(0.93 if k % 15 == 0 else 0.945 if k % 5 == 0 else 0.957, a)], 1.8 if k % 15 == 0 else 1.0))
    o.ring_of(12, 0, lambda k, a: star4(o, *at(0.815, a), 0.06 if k % 3 == 0 else 0.035, a))
    o.ring_of(12, 0, lambda k, a: [o.disc(*at(0.815 + 0.03 * S(k * 2.3 + j), a + 0.13 * (j - 0.5) + TAU / 24), 0.009) for j in range(3)])
    rnd = random.Random(41)
    i.circle(0.68, 1.2)
    i.star(8, 3, 0.68, UP, 1.0)
    for k in range(4):
        base, pts = UP + TAU * k / 4 + 0.35, []
        for j in range(5):
            pts.append(at(0.2 + 0.1 * j + rnd.random() * 0.05, base + (rnd.random() - 0.5) * 0.9))
        i.line(pts, 1.6)
        for q in pts: star4(i, *q, 0.045 if q == pts[2] else 0.026)
    star4(i, 0, 0, 0.22, UP); star4(i, 0, 0, 0.13, UP + TAU / 8)
    g.circle(0.93, 5); star4(g, 0, 0, 0.8, UP); star4(g, 0, 0, 0.42, UP + TAU / 8); g.circle(0.6, 2)


# Starhusks and voidhounds: the moon going out, phase by phase.
def eclipse(o, i, g):
    rims(o, 0.76)

    def moon(k, a):
        x, y = at(0.865, a)
        o.disc(x, y, 0.062)
        if k != 6:
            o.disc(x + C(a - UP) * 0.02 * (k - 6), y + S(a - UP) * 0.02 * (k - 6), 0.062 if k else 0.05, 0)
        o.oval(x, y, 0.062, 0.062, 0, 1.4)
    o.ring_of(12, 0, moon)
    i.disc(0, 0, 0.5); i.disc(0.07, 0.05, 0.47, 0); i.circle(0.5, 2.0)
    i.ring_of(48, 0, lambda k, a: i.line([at(0.54, a), at(0.70 if k % 4 == 0 else 0.62 if k % 2 == 0 else 0.58, a)], 1.6))
    i.star(7, 3, 0.42, UP, 1.6)
    g.disc(0, 0, 0.85); g.disc(0.18, 0.1, 0.75, 0); g.circle(0.93, 4); star4(g, 0.2, 0.1, 0.36)


# Merrakhen: the sun over the tomb, a rim of pictures nobody can read any more.
def tomb(o, i, g):
    rims(o, 0.75)
    o.circle(0.77, 1.0)
    o.ring_of(20, 0, lambda k, a: picture(o, *at(0.87, a), a, 0.058, k * 5 + k // 8))
    o.ring_of(20, 0, lambda k, a: o.line([at(0.97, a + TAU / 40), at(0.77, a + TAU / 40)], 1.4))
    i.ring_of(16, 0, lambda k, a: i.stamp(0.0, a, [(-0.05, 0.34), (0, 0.69 if k % 2 == 0 else 0.55), (0.05, 0.34)], 2.0, True, 80 if k % 2 == 0 else None))
    i.disc(0, 0, 0.32, 0); i.circle(0.32, 3.0); i.circle(0.28, 1.2)
    picture(i, 0, 0.02, UP, 0.2, 0)
    g.circle(0.93, 5); picture(g, 0, 0.1, UP, 0.55, 0)


# Orvane: a drawing sheet, protractor on the rim, measured and dimensioned.
def draft(o, i, g):
    o.circle(1.0, 2.0); o.circle(0.88, 1.2); o.circle(0.74, 2.0)
    o.ring_of(120, 0, lambda k, a: o.line([at(1.0, a), at(0.92 if k % 10 == 0 else 0.955 if k % 5 == 0 else 0.975, a)], 1.6 if k % 10 == 0 else 1.0))
    for k in range(4):
        a0, a1 = UP + TAU * k / 4 + 0.12, UP + TAU * (k + 1) / 4 - 0.12
        o.arc(0.81, a0, a0 + 0.52, 1.4); o.arc(0.81, a1 - 0.52, a1, 1.4)
        for a, s in ((a0, 1), (a1, -1)):
            o.line([at(0.83, a + s * 0.05), at(0.81, a), at(0.79, a + s * 0.05)], 1.8)
        rnd = random.Random(k + 90)
        for j in range(3): glyph(o, *at(0.81, (a0 + a1) / 2 + (j - 1) * 0.07), (a0 + a1) / 2, 0.05, rnd)
    for k in range(-3, 4):
        h = math.sqrt(max(0, 0.7 ** 2 - (k * 0.18) ** 2))
        i.line([(k * 0.18, -h), (k * 0.18, h)], 0.8, 110); i.line([(-h, k * 0.18), (h, k * 0.18)], 0.8, 110)
    i.poly(4, 0.68, 0, 2.0); i.poly(4, 0.48, TAU / 8, 1.4); i.circle(0.68, 1.4)
    i.line([(-0.72, 0), (0.72, 0)], 1.4); i.line([(0, -0.72), (0, 0.72)], 1.4)
    i.path([(-0.02, 0.52), (-0.24, -0.3), (-0.2, -0.3), (0.0, 0.42), (0.2, -0.3), (0.24, -0.3), (0.02, 0.52)], 1.8, True, 120)
    i.oval(0, 0.54, 0.06, 0.06, 0, 2.2)
    g.circle(0.92, 5); g.line([(-1, 0), (1, 0)], 3); g.line([(0, -1), (0, 1)], 3); g.path([(-0.42, -0.5), (0, 0.6), (0.42, -0.5)], 8); g.disc(0, 0.6, 0.13)


# Corvelle: a curtain hung in scallops, strings running to the control bar.
def strings(o, i, g):
    rims(o, 0.80)
    n = 18

    def swag(k, a):
        for d in (0.0, 0.035, 0.07):
            o.path([at(0.965 - d - (0.115 - d) * S(math.pi * j / 10), a + TAU / n * (j / 10 - 0.5)) for j in range(11)], 1.8)
        x, y = at(0.93, a + TAU / n / 2); o.disc(x, y, 0.02)
        o.line([at(0.93, a + TAU / n / 2), at(0.81, a + TAU / n / 2)], 2.0)
    o.ring_of(n, 0, swag)
    for k in range(7):
        x = (k - 3) * 0.13
        end = at(0.76, -UP + (k - 3) * 0.33)
        i.line([(x, 0.2 + 0.03 * abs(k - 3)), (x * 1.2, 0), end], 1.4); i.oval(*end, 0.03, 0.03)
    for y, w in ((0.24, 0.46), (0.42, 0.26)):
        i.path([(-w, y - 0.03), (w, y - 0.03), (w, y + 0.03), (-w, y + 0.03)], 2.4, True, 140)
    i.path([(-0.035, 0.1), (0.035, 0.1), (0.035, 0.6), (-0.035, 0.6)], 2.4, True, 140)
    # the mask that smiles on one side
    i.path([(-0.19, -0.08), (0.19, -0.08), (0.17, -0.34), (0, -0.48), (-0.17, -0.34)], 2.2, True)
    i.oval(-0.08, -0.2, 0.045, 0.025, 0.3, 1.8); i.oval(0.08, -0.2, 0.045, 0.025, -0.3, 1.8)
    i.path([(-0.1, -0.31), (0, -0.37), (0.1, -0.29)], 2.2)
    g.circle(0.93, 5); g.line([(-0.6, 0.3), (0.6, 0.3)], 9); g.line([(0, 0.6), (0, -0.1)], 9)
    for x in (-0.55, -0.2, 0.2, 0.55): g.line([(x, 0.3), (x * 0.8, -0.7)], 3)


# Urzhak: daubed on with fingers, tusks round a burning hand.
def warpaint(o, i, g):
    for r, w, s in ((0.97, 0.05, 3), (0.74, 0.05, 4)):
        for part in range(3): brush(o, r, TAU * part / 3 + s, TAU * part / 3 + s + 1.9, w, w * 0.5, s * 7 + part)
    o.ring_of(14, 0, lambda k, a: o.stamp(0.78, a, [(-0.055, 0), (-0.05, 0.08), (0.02, 0.17), (0.035, 0.06), (0.055, 0)], 2.4, True, 170 if k % 2 == 0 else None))
    rnd = random.Random(2)
    i.oval(0, -0.12, 0.22, 0.25, 0, 3, 210)
    for k, (a, l) in enumerate(((2.45, 0.42), (1.95, 0.6), (1.57, 0.66), (1.2, 0.6), (0.62, 0.44))):
        for j in range(7):
            f = 0.22 + (l - 0.2) * j / 6
            i.disc(C(a) * f, S(a) * f - 0.08, 0.062 - 0.004 * j + rnd.random() * 0.01, 220)
    i.path([at(0.09 * (1 - t / 40) + 0.01, t * 0.45) for t in range(40)], 3, False)
    i.disc(0, -0.12, 0.09, 0); i.oval(0, -0.12, 0.09, 0.09, 0, 3)
    brush(i, 0.68, 0.4, 2.7, 0.05, 0.02, 9); brush(i, 0.68, 3.6, 5.8, 0.05, 0.02, 10)
    brush(g, 0.86, 0.5, 0.5 + TAU * 0.9, 0.16, 0.06, 1)
    for s in (-1, 1): g.path([(s * 0.1, -0.5), (s * 0.5, -0.3), (s * 0.5, 0.5), (s * 0.25, 0.0)], 5, True, 200)


# The Last Magistrate: tide lines and the scales.
def tide(o, i, g):
    rims(o, 0.74)
    for k in range(3): o.wave(0.915 - k * 0.055, 0.02, 24, 2.0, k * 1.3)
    o.ring_of(24, 0, lambda k, a: o.disc(*at(0.955, a), 0.012))
    i.circle(0.68, 1.4)
    i.line([(0, -0.5), (0, 0.5)], 4.0); i.line([(-0.42, 0.32), (0.42, 0.42)], 4.0); i.oval(0, 0.54, 0.05, 0.05, 0, 2.6)
    i.path([(-0.2, -0.5), (0.2, -0.5), (0.12, -0.42), (-0.12, -0.42)], 2.4, True, 150)
    for x, y in ((-0.42, 0.32), (0.42, 0.42)):
        i.line([(x - 0.17, y - 0.42), (x, y), (x + 0.17, y - 0.42)], 1.6)
        i.path([(x + C(t) * 0.19, y - 0.42 + S(t) * 0.12) for t in (math.pi + math.pi * j / 12 for j in range(13))], 2.6, True, 120)
    g.circle(0.93, 5); g.line([(0, -0.5), (0, 0.5)], 7); g.line([(-0.6, 0.35), (0.6, 0.35)], 7)
    for s in (-1, 1): g.path([(s * 0.6 + C(t) * 0.25, -0.05 + S(t) * 0.22) for t in (math.pi + math.pi * j / 8 for j in range(9))], 5, True)


# The drowned choir: four lines of a song bent into a ring.
def hymn(o, i, g):
    for r in (1.0, 0.955, 0.91, 0.865, 0.82): o.circle(r, 1.6)
    o.circle(0.74, 2.6)
    rnd = random.Random(77)
    o.ring_of(30, 0, lambda k, a: note(o, *at(rnd.choice((0.843, 0.888, 0.933, 0.978 - 0.02)), a), a, 0.045, k))
    for k in range(3): i.path([at(0.66 * (0.55 + 0.45 * abs(S(t * 3 + k * TAU / 9))), t) for t in (TAU * j / 240 for j in range(240))], 1.4, True)
    i.circle(0.3, 2.0)
    i.path([(-0.12, 0.14), (0.12, 0.14), (0.17, -0.06), (0.0, -0.2), (-0.17, -0.06)], 2.2, True); i.oval(0, -0.06, 0.055, 0.085, 0, 2.2, 200)
    i.line([(-0.09, 0.07), (-0.03, 0.05)], 2.6); i.line([(0.09, 0.07), (0.03, 0.05)], 2.6)
    g.circle(0.93, 4); g.circle(0.78, 3); note(g, -0.15, -0.2, UP, 0.5, 1); note(g, 0.3, 0.1, UP, 0.3, 1)


# Bonecaller: knuckles and long bones round a skull.
def bones(o, i, g):
    o.circle(1.0, 2.4); o.circle(0.74, 2.4)
    o.ring_of(18, 0, lambda k, a: bone(o, *at(0.87, a), a + (UP if k % 3 else 0), 0.095))
    i.ring_of(8, 0, lambda k, a: i.stamp(0.46, a, [(-0.05, 0), (0, 0.24), (0.05, 0)], 2.0, True))
    i.circle(0.46, 1.6)
    i.path([(-0.14, -0.3), (-0.16, -0.12), (-0.3, -0.02), (-0.3, 0.2), (-0.15, 0.36), (0.15, 0.36), (0.3, 0.2), (0.3, -0.02), (0.16, -0.12), (0.14, -0.3)], 2.8, True)
    for s in (-1, 1): i.oval(s * 0.13, 0.06, 0.07, 0.085, s * 0.3, 2.0, 200)
    i.path([(0, -0.04), (-0.035, -0.12), (0.035, -0.12)], 1.6, True, 200)
    for x in (-0.07, 0, 0.07): i.line([(x, -0.3), (x, -0.2)], 2.0)
    g.circle(0.93, 5); g.path([(-0.28, -0.6), (-0.3, -0.2), (-0.55, 0), (-0.5, 0.4), (-0.2, 0.62), (0.2, 0.62), (0.5, 0.4), (0.55, 0), (0.3, -0.2), (0.28, -0.6)], 6, True)
    for s in (-1, 1): g.disc(s * 0.23, 0.1, 0.15)


# Hexweaver: a web with something waiting in it.
def web(o, i, g):
    n = 16
    for r in (1.0, 0.9, 0.8, 0.7):
        o.path([at(r - 0.035 * abs(S(n / 2 * t)), t) for t in (TAU * j / 320 for j in range(320))], 2.6 if r == 1.0 else 1.5, True)
    o.ring_of(n, 0, lambda k, a: o.line([at(0.66, a), at(1.0, a)], 1.6), 0)
    o.ring_of(n, 0, lambda k, a: o.disc(*at(0.965, a), 0.02), 0)
    for r in (0.6, 0.48, 0.36): i.path([at(r - 0.03 * abs(S(n / 2 * t)), t) for t in (TAU * j / 240 for j in range(240))], 1.3, True)
    i.ring_of(n, 0, lambda k, a: i.line([at(0.3, a), at(0.68, a)], 1.2), 0)
    i.oval(0, -0.1, 0.12, 0.17, 0, 2.4, 170); i.oval(0, 0.12, 0.08, 0.08, 0, 2.4, 170)
    for s in (-1, 1):
        for k, (e, f) in enumerate((((0.22, 0.3), (0.16, 0.5)), ((0.3, 0.16), (0.4, 0.3)), ((0.3, -0.04), (0.42, -0.2)), ((0.22, -0.16), (0.24, -0.44)))):
            i.line([(s * 0.06, 0.1 - 0.04 * k), (s * e[0], e[1]), (s * f[0], f[1])], 2.6)
    for r in (0.93, 0.62, 0.32): g.path([at(r - 0.06 * abs(S(4 * t)), t) for t in (TAU * j / 120 for j in range(120))], 4, True)
    g.ring_of(8, 0, lambda k, a: g.line([(0, 0), at(0.93, a)], 3), 0)


# Hravane and the Hoarkin: a snowflake whose arms are antlers.
def hoar(o, i, g):
    o.circle(1.0, 2.0); o.circle(0.74, 1.4)
    for k in range(36):                                                   # frost creeping in from the rim
        a, r = UP + TAU * k / 36, 0.80 + 0.09 * abs(S(k * 1.7))
        o.line([at(1.0, a), at(r, a + 0.02)], 2.2)
        for q in (0.35, 0.65):
            m = 1.0 + (r - 1.0) * q
            for s in (-1, 1): o.line([at(m, a), at(m - 0.045, a + s * 0.055)], 1.3)

    def antler(k, a):
        i.line([at(0.08, a), at(0.68, a)], 3.4)
        for r, l in ((0.24, 0.13), (0.38, 0.19), (0.53, 0.13)):
            for s in (-1, 1):                                             # tines curve outward like horn, not like a crystal
                p0, th = at(r, a), a + s * 0.95
                pts = [(p0[0] + C(th - s * 0.55 * f) * l * f, p0[1] + S(th - s * 0.55 * f) * l * f) for f in (0, 0.34, 0.67, 1)]
                i.line(pts, 2.6)
        star4(i, *at(0.70, a + TAU / 12), 0.04, a)
    i.ring_of(6, 0, antler)
    i.path([at(0.17, UP + TAU * k / 6 + TAU / 12) for k in range(6)], 2.2, True)
    g.ring_of(6, 0, lambda k, a: (g.line([(0, 0), at(0.86, a)], 7), [g.line([at(0.45, a), at(0.72, a + s * 0.42)], 5) for s in (-1, 1)]))
    g.circle(0.95, 3)


# Caldrith and the hollow knights: swords standing guard round a chair nobody sits in.
def vigil(o, i, g):
    o.circle(1.0, 3.0); o.circle(0.965, 1.2); o.circle(0.70, 2.0)
    sword = [(0, -0.115), (0.013, -0.09), (0.013, 0.035), (0.05, 0.035), (0.05, 0.05), (0.010, 0.05), (0.010, 0.10), (-0.010, 0.10), (-0.010, 0.05),
             (-0.05, 0.05), (-0.05, 0.035), (-0.013, 0.035), (-0.013, -0.09)]
    o.ring_of(16, 0, lambda k, a: o.stamp(0.835, a, sword, 1.6, True, 200 if k % 2 == 0 else None))
    o.ring_of(16, 0, lambda k, a: o.disc(*at(0.9, a), 0.012), UP + TAU / 32)
    i.circle(0.62, 1.2)
    i.ring_of(4, 0, lambda k, a: i.path([at(0.62, a - 0.5), at(0.48, a), at(0.62, a + 0.5)], 1.6))
    i.path([(-0.2, -0.42), (-0.2, 0.3), (0, 0.46), (0.2, 0.3), (0.2, -0.42)], 2.8)          # the back
    i.path([(-0.13, 0.0), (-0.13, 0.26), (0, 0.36), (0.13, 0.26), (0.13, 0.0)], 1.4, True)
    i.path([(-0.27, -0.12), (0.27, -0.12), (0.27, -0.2), (-0.27, -0.2)], 2.4, True, 110)    # the seat
    i.line([(-0.27, 0.08), (-0.27, -0.42)], 2.4); i.line([(0.27, 0.08), (0.27, -0.42)], 2.4)
    i.line([(-0.33, 0.08), (-0.2, 0.08)], 3.2); i.line([(0.2, 0.08), (0.33, 0.08)], 3.2)
    g.circle(0.94, 5)
    g.path([(x * 6.5, -y * 6.5) for x, y in sword], 5, True, 160)


# Izkarath and his cantors: a chain with a tally on every link, and a brand of seven points with fire between them.
def pyre(o, i, g):
    o.circle(1.0, 2.6); o.circle(0.72, 1.6)
    n = 28
    for k in range(n):
        a = UP + TAU * k / n
        if k % 2 == 0:                                                    # a link lying flat, the next one on its edge
            pts = [at(0.86 + 0.055 * S(TAU * q / 16), a + 0.135 * C(TAU * q / 16)) for q in range(16)]
            o.path(pts, 2.6, True)
            for q in range(-1, 2): o.line([at(0.835, a + q * 0.035), at(0.885, a + q * 0.035)], 1.4)
        else: o.line([at(0.86, a - 0.12), at(0.86, a + 0.12)], 4.2)
    pts = [at(0.60, UP + TAU * k * 3 / 7) for k in range(7)]
    i.path(pts, 2.8, True)
    i.path([at(0.55, UP + TAU * k * 3 / 7) for k in range(7)], 1.2, True)

    def flame(k, a):                                                      # leans one way, so the turning circle seems to burn
        i.path([at(0.42, a - 0.16), at(0.54, a - 0.10), at(0.70, a + 0.10), at(0.57, a + 0.07), at(0.52, a + 0.17), at(0.42, a + 0.15)], 1.8, True, 90)
    i.ring_of(7, 0, flame, UP + TAU / 14)
    i.circle(0.17, 2.4)
    i.path([at(0.11, UP + TAU * k / 3) for k in range(3)], 1.6, True, 150)
    g.circle(0.94, 5)
    g.path([at(0.8, UP + TAU * k * 3 / 7) for k in range(7)], 5, True)


STYLES = {f.__name__: f for f in (timetable, forge, ledger, starchart, eclipse, tomb, draft, strings, warpaint, tide, hymn, bones, web, hoar, vigil, pyre)}


class Strip(P):
    """A strip 512x64 drawn with the same shapes: x runs 0..16, y -1..1."""

    def __init__(self):
        super().__init__(64)
        self.im = Image.new("L", (512 * SS, 64 * SS), 0)
        self.d = ImageDraw.Draw(self.im)

    def p(self, x, y):
        return ((x + 0.5) * 32 * SS, (32 - y * 26) * SS)

    def w(self, width):
        return max(1, int(round(width * SS * 0.8)))

    def disc(self, x, y, r, v=255):
        cx, cy = self.p(x, y)
        self.d.ellipse([cx - r * 26 * SS, cy - r * 26 * SS, cx + r * 26 * SS, cy + r * 26 * SS], fill=v)


def wall(name):
    p = Strip()
    rnd = random.Random(sum(map(ord, name)))
    p.line([(-0.5, -0.95), (15.5, -0.95)], 2.6)
    for k in range(16):
        x = float(k)
        if name == "ledger": seal_letter(p, x, 0, UP, 0.34, rnd); seal_letter(p, x, 0, UP, 0.34, rnd)
        elif name == "tomb": picture(p, x, 0, UP, 0.42, k * 3)
        elif name == "bones": bone(p, x, 0, UP, 0.7)
        elif name == "hymn": note(p, x, rnd.choice((-0.4, 0, 0.4)), UP, 0.3, k)
        elif name in ("starchart", "eclipse"): star4(p, x, rnd.uniform(-0.5, 0.6), 0.36 if k % 3 == 0 else 0.2, UP)
        elif name == "timetable": p.line([(x - 0.3, -0.95), (x - 0.3, 0.5 if k % 4 == 0 else -0.1)], 3); p.line([(x + 0.2, -0.95), (x + 0.2, -0.5)], 2)
        elif name == "forge": p.path([(x - 0.3, -0.95), (x - 0.12, 0.6 * rnd.uniform(0.5, 1.4)), (x + 0.05, -0.2), (x + 0.2, 0.4), (x + 0.32, -0.95)], 2.6)
        elif name == "warpaint": p.path([(x - 0.35, -0.9), (x - 0.2, 0.1), (x + 0.15, 0.8), (x + 0.1, -0.1), (x + 0.3, -0.9)], 3, True, 120)
        elif name == "tide": p.path([(x - 0.5 + j / 10, -0.2 + 0.55 * S(TAU * j / 10)) for j in range(11)], 2.6); p.path([(x - 0.5 + j / 10, -0.6 + 0.3 * S(TAU * j / 10 + 1)) for j in range(11)], 1.6)
        elif name == "strings": p.line([(x, -0.95), (x, 0.9)], 1.8); p.path([(x - 0.5 + j / 10, 0.9 - 0.5 * S(math.pi * j / 10)) for j in range(11)], 2)
        elif name == "draft": p.line([(x - 0.4, -0.95), (x - 0.4, 0.7 if k % 4 == 0 else -0.3)], 2); glyph(p, x + 0.1, 0, UP, 0.6, rnd)
        elif name == "web": p.path([(x - 0.5, 0.6), (x, 0.2), (x + 0.5, 0.6)], 1.8); p.line([(x, -0.95), (x, 0.2)], 1.6); p.path([(x - 0.5, -0.1), (x, -0.4), (x + 0.5, -0.1)], 1.4)
        elif name == "hoar": h = rnd.uniform(0.2, 0.9); p.line([(x, -0.95), (x + 0.05, h)], 2.6); [p.line([(x, h * f - 0.5), (x + s * 0.28, h * f - 0.15)], 1.8) for f in (0.3, 0.9) for s in (-1, 1)]
        elif name == "pyre": p.path([(x - 0.3, -0.1), (x - 0.22, 0.5), (x - 0.05, 0.2), (x + 0.05, 0.85), (x + 0.2, 0.15), (x + 0.3, 0.45), (x + 0.28, -0.3), (x, -0.8)], 2, True, 120 if k % 2 else None)
        elif name == "vigil": p.path([(x - 0.07, -0.9), (x - 0.07, 0.25), (x - 0.28, 0.25), (x - 0.28, 0.38), (x - 0.05, 0.38), (x - 0.05, 0.85), (x + 0.05, 0.85), (x + 0.05, 0.38), (x + 0.28, 0.38), (x + 0.28, 0.25), (x + 0.07, 0.25), (x + 0.07, -0.9)], 2, True, 130 if k % 2 else None)
        else: glyph(p, x, 0, UP, 0.9, rnd); glyph(p, x, 0, UP, 0.9, rnd)
    return finish(p.im, 512, 64, False)


def shared():
    """What every design uses: a bare ring, a cone of light and a clock hand."""
    p = P(256)
    p.circle(1.0, 5)
    finish(p.im, 256, 256, True).save(os.path.join(OUT, "ring.png"))
    y, x = np.mgrid[0:64, 0:64]
    v = (np.clip(1 - y / 63, 0, 1) ** 1.6 * (150 + 60 * np.sin(x / 64 * TAU * 5) * np.sin(x / 64 * TAU * 2))).clip(0, 255).astype(np.uint8)
    Image.fromarray(np.dstack([v] * 4), "RGBA").save(os.path.join(OUT, "cone.png"))
    im = Image.new("L", (32 * SS, 128 * SS), 0)
    d = ImageDraw.Draw(im)
    d.polygon([(16 * SS, 4 * SS), (26 * SS, 30 * SS), (19 * SS, 26 * SS), (20 * SS, 122 * SS), (12 * SS, 122 * SS), (13 * SS, 26 * SS), (6 * SS, 30 * SS)], fill=255)
    finish(im, 32, 128, False).save(os.path.join(OUT, "hand.png"))


# Shards: 16x32 pixel art wrapped round the solid models of GlyphShardRenderer, butt at the top, point at the bottom.
SHARDS = {
    "star": (["#3a2f7a", "#6d5cc8", "#b9a8ff", "#ffffff"], "facet"), "nail": (["#1c1518", "#3a2a2c", "#6b4c46", "#a07a6a"], "slip"),
    "blade": (["#2a2624", "#6e6660", "#b8b0a8", "#ff9a3c"], "edge"), "spear": (["#5a3a12", "#a8741e", "#e8b848", "#fff0a8"], "band"),
    "chalk": (["#24507a", "#9ec4e0", "#e8f4ff", "#ffffff"], "tick"), "needle": (["#6a2434", "#b8a8b0", "#e8dce0", "#ffffff"], "plain"),
    "icicle": (["#4a8ab8", "#8ecae6", "#c8ecfa", "#ffffff"], "frozen"), "sword": (["#16121a", "#3a323c", "#8c8490", "#e03848"], "fuller"),
}


def shard(name):
    cols, kind = SHARDS[name]
    c = [tuple(int(h[i:i + 2], 16) for i in (1, 3, 5)) for h in cols]
    rnd = random.Random(name)
    im = Image.new("RGBA", (16, 32))
    for y in range(32):
        for x in range(16):
            k = 1 if x in (0, 15) else 2
            if rnd.random() < 0.12: k = max(0, k - 1)
            if kind == "facet": k = 3 if (x + y) % 9 < 2 or y > 27 else 2 if x > 7 else 1
            elif kind == "edge": k = 0 if y < 10 and y % 3 == 0 else 3 if y > 13 and x in (7, 8) and rnd.random() < 0.8 else 2 if x in (0, 1, 14, 15) and y > 11 else 1
            elif kind == "band": k = 0 if y in (4, 9, 14, 19) else 3 if y > 21 and x in (6, 7, 8, 9) else k
            elif kind == "tick": k = 0 if y in (5, 6) or y > 12 and y % 4 == 0 and x < 6 else 3 if x in (4, 5) else k
            elif kind == "slip" and 11 <= y <= 21 and 2 <= x <= 13:
                im.putpixel((x, y), (232, 214, 170, 255) if (x * 7 + y * 5) % 6 or y in (11, 21) else (176, 30, 34, 255))
                continue
            elif kind == "frozen": k = 3 if x in (3, 11) and (y + x) % 7 < 5 or y > 28 else 0 if (y + (x * x) // 9) % 8 == 0 else 2 if x > 8 else 1
            elif kind == "fuller": k = 0 if y < 7 and (x + y) % 4 == 0 else 1 if y < 8 else 3 if x in (7, 8) else 2 if x < 2 or x > 13 or (x in (5, 10) and y > 10) else 0
            elif kind == "plain": k = 3 if x in (5, 6) else k
            im.putpixel((x, y), c[k] + (255,))
    os.makedirs(os.path.join(OUT, "shard"), exist_ok=True)
    im.save(os.path.join(OUT, "shard", name + ".png"))


def main():
    os.makedirs(OUT, exist_ok=True)
    shared()
    for name in SHARDS:
        shard(name)
    for name in sys.argv[1:] or [*STYLES, "runes"]:
        wall(name).save(os.path.join(OUT, f"{name}_wall.png"))
        if name == "runes":
            continue
        o, i, g = P(512), P(512), P(128)
        STYLES[name](o, i, g)
        for pen, tag in ((o, "outer"), (i, "inner"), (g, "sign")):
            finish(pen.im, pen.px, pen.px, True).save(os.path.join(OUT, f"{name}_{tag}.png"))


    for f in os.listdir(OUT):
        if f.endswith(".png"):
            with open(os.path.join(OUT, f + ".mcmeta"), "w") as m:
                m.write('{"texture": {"blur": true, "clamp": true}}\n')


if __name__ == "__main__":
    main()
