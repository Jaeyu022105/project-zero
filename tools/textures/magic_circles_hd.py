"""High-res line-art magic circles, one nested set per element (owner exception, 2026-12-06:
high-res line art and screen shaders are allowed for MAGIC ONLY; particles stay pixel art).

Our own procedural designs, drawn from geometry so they are original and reproducible. Each element
has five layers the client turns separately:
  outer   double ring with a band of our own rune glyphs and tick marks
  band    the element's figure: a star polygon and its own ornament ring
  inner   inner ring with small marks
  sigil   the element's sign in the centre
  sub     a small sub-circle (ring + the sign) that orbits between band and inner ring
Thin white lines on transparency (premultiplied, the client draws them additive and tints them),
each with a soft glow. 256 px, plus 512 px "_hi" copies for staff charges, sky circles and sigils.
Run: python tools/textures/magic_circles_hd.py
"""
import math
import os
import random

from PIL import Image, ImageDraw, ImageFilter

OUT = os.path.join(os.path.dirname(__file__), "..", "..", "src", "main", "resources", "assets", "projectzero",
                   "textures", "entity", "magic", "hd")
SS = 4  # supersampling
TAU = math.tau


# Share of the texture's half-width the drawing fills. Below 1 so the soft glow fades out before the
# border: a glow cut off at the edge draws straight lines, a faint square, under additive blending.
FILL = 0.93


class Pen:
    """Draws in unit coordinates: the disc is radius 1 around (0, 0)."""

    def __init__(self, px):
        self.px = px
        self.size = px * SS
        self.im = Image.new("L", (self.size, self.size), 0)
        self.d = ImageDraw.Draw(self.im)

    def p(self, x, y):
        h = self.size / 2
        return (h + x * h * FILL, h - y * h * FILL)

    def w(self, width):
        return max(1, int(round(width * self.px / 256 * SS)))

    def circle(self, r, width=2.0, v=255):
        h = self.size / 2 * FILL
        c = self.size / 2
        self.d.ellipse([c - r * h, c - r * h, c + r * h, c + r * h], outline=v, width=self.w(width))

    def disc(self, x, y, r, v=255):
        h = self.size / 2 * FILL
        cx, cy = self.p(x, y)
        self.d.ellipse([cx - r * h, cy - r * h, cx + r * h, cy + r * h], fill=v)

    def line(self, pts, width=2.0, v=255, closed=False):
        q = [self.p(x, y) for x, y in pts]
        if closed:
            q.append(q[0])
        self.d.line(q, fill=v, width=self.w(width), joint="curve")

    def arc(self, r, a0, a1, width=2.0, v=255, steps=24):
        self.line([(math.cos(a0 + (a1 - a0) * i / steps) * r, math.sin(a0 + (a1 - a0) * i / steps) * r)
                   for i in range(steps + 1)], width, v)

    def star(self, n, k, r, rot=0.0, width=2.0, v=255):
        """Star polygon {n/k}: drawn as separate strokes so every k works."""
        pts = [(math.cos(rot + TAU * i / n) * r, math.sin(rot + TAU * i / n) * r) for i in range(n)]
        for i in range(n):
            self.line([pts[i], pts[(i + k) % n]], width, v)

    def poly(self, n, r, rot=0.0, width=2.0, v=255):
        self.star(n, 1, r, rot, width, v)

    def finish(self):
        lines = self.im.resize((self.px, self.px), Image.LANCZOS)
        glow = lines.filter(ImageFilter.GaussianBlur(self.px / 128 * 2.2))
        glow = glow.point(lambda a: int(a * 0.55))
        a = Image.new("L", lines.size)
        a.paste(Image.eval(Image.merge("L", (lines,)), lambda x: x))
        out = Image.new("RGBA", lines.size)
        lp, gp, op = lines.load(), glow.load(), out.load()
        half = lines.width / 2
        for y in range(lines.height):
            for x in range(lines.width):
                # Round mask: full inside the drawing, fading to nothing just inside the border.
                r = math.hypot(x + 0.5 - half, y + 0.5 - half) / half
                mask = max(0.0, min(1.0, (0.995 - r) / 0.04))
                v = int(min(255, lp[x, y] + gp[x, y]) * mask)
                op[x, y] = (v, v, v, v)  # premultiplied white: drawn additive, tinted at runtime
        return out


# ---- our own rune glyphs ----

def glyph(pen, cx, cy, ang, size, rnd):
    """A small rune: 2-4 strokes on a 3x3 grid, turned to face the centre."""
    grid = [(gx, gy) for gx in (-1, 0, 1) for gy in (-1, 0, 1)]
    ca, sa = math.cos(ang), math.sin(ang)
    for _ in range(rnd.randint(2, 4)):
        a, b = rnd.sample(grid, 2)
        pts = []
        for gx, gy in (a, b):
            lx, ly = gx * size * 0.5, gy * size * 0.5
            pts.append((cx + lx * ca - ly * sa, cy + lx * sa + ly * ca))
        pen.line(pts, 1.4)
    if rnd.random() < 0.3:
        pen.disc(cx, cy, size * 0.12)


def outer(px, seed):
    pen = Pen(px)
    rnd = random.Random(seed)
    pen.circle(1.0, 2.6)
    pen.circle(0.965, 1.2)
    pen.circle(0.845, 1.2)
    pen.circle(0.82, 2.2)
    n = 36
    for i in range(n):
        a = TAU * i / n
        glyph(pen, math.cos(a) * 0.905, math.sin(a) * 0.905, a + math.pi / 2, 0.06, rnd)
        t = a + TAU / n / 2
        pen.line([(math.cos(t) * 0.965, math.sin(t) * 0.965), (math.cos(t) * 0.94, math.sin(t) * 0.94)], 1.2)
    return pen.finish()


def inner(px, marks, seed):
    pen = Pen(px)
    rnd = random.Random(seed)
    pen.circle(0.6, 2.0)
    pen.circle(0.575, 1.0)
    pen.circle(0.47, 1.6)
    for i in range(marks * 4):
        a = TAU * i / (marks * 4)
        if i % 4 == 0:
            pen.disc(math.cos(a) * 0.523, math.sin(a) * 0.523, 0.018)
        else:
            glyph(pen, math.cos(a) * 0.523, math.sin(a) * 0.523, a + math.pi / 2, 0.035, rnd)
    return pen.finish()


# ---- element figures (the band) ----

def band(px, el):
    pen = Pen(px)
    r = 0.8
    if el == "arcane":
        pen.poly(4, r, 0)
        pen.poly(4, r, TAU / 8)
        pen.circle(0.66, 1.4)
        for i in range(8):
            a = TAU * i / 8
            pen.disc(math.cos(a) * r, math.sin(a) * r, 0.02)
    elif el == "sun":
        pen.star(12, 5, r, 0, 1.6)
        for i in range(24):
            a = TAU * i / 24
            w = TAU / 24 * 0.35
            tip = 0.8 if i % 2 == 0 else 0.73
            pen.line([(math.cos(a - w) * 0.64, math.sin(a - w) * 0.64), (math.cos(a) * tip, math.sin(a) * tip),
                      (math.cos(a + w) * 0.64, math.sin(a + w) * 0.64)], 1.6)
        pen.circle(0.64, 1.8)
    elif el == "frost":
        pen.star(6, 2, r, TAU / 4, 1.8)
        pen.poly(6, r * 0.5, TAU / 4, 1.2)
        for i in range(6):
            a = TAU / 4 + TAU * i / 6
            tip = (math.cos(a) * r, math.sin(a) * r)
            for s in (-1, 1):
                b = a + math.pi + s * 0.5
                pen.line([tip, (tip[0] + math.cos(b) * 0.1, tip[1] + math.sin(b) * 0.1)], 1.4)
            pen.line([(math.cos(a) * 0.82, math.sin(a) * 0.82), (math.cos(a) * 0.68, math.sin(a) * 0.68)], 1.2)
    elif el == "storm":
        rnd = random.Random(31)
        for rot in (TAU / 4, TAU / 4 + math.pi):
            pts = [(math.cos(rot + TAU * i / 3) * r, math.sin(rot + TAU * i / 3) * r) for i in range(3)]
            for i in range(3):
                a, b = pts[i], pts[(i + 1) % 3]
                zz = [a]
                for k in range(1, 6):
                    f = k / 6
                    nx, ny = -(b[1] - a[1]), b[0] - a[0]
                    o = (0.03 if k % 2 else -0.03)
                    zz.append((a[0] + (b[0] - a[0]) * f + nx * o, a[1] + (b[1] - a[1]) * f + ny * o))
                zz.append(b)
                pen.line(zz, 1.6)
        steps = 72
        pen.line([(math.cos(TAU * i / steps) * (0.7 + (0.025 if i % 2 else -0.025)),
                   math.sin(TAU * i / steps) * (0.7 + (0.025 if i % 2 else -0.025))) for i in range(steps + 1)], 1.2)
    elif el == "hex":
        pen.star(5, 2, r, TAU / 4, 1.8)
        pen.circle(0.7, 1.2)
        for i in range(20):
            a = TAU * i / 20
            pen.line([(math.cos(a - 0.05) * 0.7, math.sin(a - 0.05) * 0.7), (math.cos(a) * 0.64, math.sin(a) * 0.64),
                      (math.cos(a + 0.05) * 0.7, math.sin(a + 0.05) * 0.7)], 1.2)
        for i in range(5):
            a = TAU / 4 + TAU * i / 5
            pen.circle_at = None
            cx, cy = math.cos(a) * r, math.sin(a) * r
            pen.line([(cx + math.cos(t) * 0.04, cy + math.sin(t) * 0.025) for t in [TAU * k / 16 for k in range(17)]], 1.2)
            pen.disc(cx, cy, 0.012)
    elif el == "soul":
        for i in range(3):
            a = TAU / 4 + TAU * i / 3
            cx, cy = math.cos(a) * 0.38, math.sin(a) * 0.38
            pen.line([(cx + math.cos(t) * 0.42, cy + math.sin(t) * 0.42) for t in [TAU * k / 64 for k in range(65)]], 1.4)
        steps = 120
        pen.line([(math.cos(TAU * i / steps) * (0.72 + 0.04 * math.sin(TAU * i / steps * 9)),
                   math.sin(TAU * i / steps) * (0.72 + 0.04 * math.sin(TAU * i / steps * 9))) for i in range(steps + 1)], 1.4)
    elif el == "blight":
        pen.star(7, 3, r, TAU / 4, 1.6)
        steps = 140
        pen.line([(math.cos(TAU * i / steps) * (0.7 + 0.035 * math.sin(TAU * i / steps * 14)),
                   math.sin(TAU * i / steps) * (0.7 + 0.035 * math.sin(TAU * i / steps * 14))) for i in range(steps + 1)], 1.4)
        for i in range(14):
            a = TAU * (i + 0.25) / 14
            cx, cy = math.cos(a) * 0.74, math.sin(a) * 0.74
            pen.line([(cx + math.cos(a + t) * 0.03, cy + math.sin(a + t) * 0.015) for t in [TAU * k / 12 for k in range(13)]], 1.2)
    elif el == "geomancy":
        pen.poly(4, r, TAU / 8, 2.2)
        pen.poly(4, r * 0.72, 0, 1.6)
        pen.poly(4, r * 0.52, TAU / 8, 1.2)
        for i in range(24):
            a0 = TAU * i / 24 + 0.03
            a1 = TAU * (i + 1) / 24 - 0.03
            rr = 0.7 if i % 2 else 0.68
            pen.arc(rr, a0, a1, 3.0, 255, 4)
    return pen.finish()


# ---- element signs (sigil and sub-circle) ----

def sign(pen, el, s):
    if el == "arcane":
        pen.poly(4, s, TAU / 4, 1.8)
        pen.poly(4, s * 0.55, 0, 1.4)
        pen.circle(s * 0.22, 1.4)
    elif el == "sun":
        pen.circle(s * 0.42, 2.0)
        for i in range(8):
            a = TAU * i / 8
            pen.line([(math.cos(a) * s * 0.55, math.sin(a) * s * 0.55), (math.cos(a) * s, math.sin(a) * s)], 1.8)
        pen.disc(0, 0, s * 0.12)
    elif el == "frost":
        for i in range(6):
            a = TAU * i / 6 + TAU / 4
            tip = (math.cos(a) * s, math.sin(a) * s)
            pen.line([(0, 0), tip], 1.8)
            mid = (math.cos(a) * s * 0.55, math.sin(a) * s * 0.55)
            for sd in (-1, 1):
                b = a + sd * 0.7
                pen.line([mid, (mid[0] + math.cos(b) * s * 0.3, mid[1] + math.sin(b) * s * 0.3)], 1.4)
    elif el == "storm":
        pen.line([(s * 0.25, s), (-s * 0.25, s * 0.05), (s * 0.2, s * 0.05), (-s * 0.3, -s)], 2.2)
        pen.circle(s * 1.05, 1.2)
    elif el == "hex":
        pts = [(math.cos(t) * s, math.sin(t) * s * 0.5 * abs(math.sin(t)) ** 0.2 * (1 if math.sin(t) >= 0 else -1))
               for t in [TAU * k / 48 for k in range(49)]]
        pen.line(pts, 1.8)
        pen.circle(s * 0.22, 1.6)
        pen.disc(0, 0, s * 0.09)
    elif el == "soul":
        pts = []
        for k in range(60):
            t = k / 59
            ang = TAU * 1.6 * t + TAU / 4
            rr = s * (1 - t) * 0.9
            pts.append((math.cos(ang) * rr, math.sin(ang) * rr - s * 0.1 + t * s * 0.2))
        pen.line(pts, 1.8)
        pen.circle(s * 1.0, 1.0)
    elif el == "blight":
        top, bot = (0, s), (0, -s)
        left = [(math.sin(TAU * k / 48) * s * 0.55, s * math.cos(TAU * k / 48)) for k in range(25)]
        pen.line(left, 1.8)
        pen.line([(-x, y) for x, y in left], 1.8)
        pen.line([top, bot], 1.4)
        for k in range(1, 4):
            y = s * (0.6 - k * 0.35)
            pen.line([(0, y), (s * 0.3, y + s * 0.18)], 1.2)
            pen.line([(0, y), (-s * 0.3, y + s * 0.18)], 1.2)
    elif el == "geomancy":
        h = s * 0.9
        pen.line([(0, h), (h * 0.87, h * 0.5), (h * 0.87, -h * 0.5), (0, -h), (-h * 0.87, -h * 0.5), (-h * 0.87, h * 0.5)], 1.8, closed=True)
        pen.line([(-h * 0.87, h * 0.5), (0, 0), (h * 0.87, h * 0.5)], 1.6)
        pen.line([(0, 0), (0, -h)], 1.6)


def sigil(px, el):
    pen = Pen(px)
    pen.circle(0.44, 1.8)
    pen.circle(0.415, 1.0)
    sign(pen, el, 0.3)
    return pen.finish()


def sub(px, el):
    pen = Pen(px)
    pen.circle(1.0, 3.0)
    pen.circle(0.86, 1.6)
    for i in range(12):
        a = TAU * i / 12
        pen.line([(math.cos(a) * 0.86, math.sin(a) * 0.86), (math.cos(a) * 0.76, math.sin(a) * 0.76)], 1.6)
    sign(pen, el, 0.58)
    return pen.finish()


ELEMENTS = ["arcane", "sun", "frost", "storm", "hex", "soul", "blight", "geomancy"]
SUBS = {"storm": 5, "hex": 5, "soul": 5, "blight": 5}

if __name__ == "__main__":
    os.makedirs(OUT, exist_ok=True)
    for i, el in enumerate(ELEMENTS):
        marks = SUBS.get(el, 6)
        for px, tag in ((256, ""), (512, "_hi")):
            outer(px, 100 + i).save(os.path.join(OUT, f"outer_{el}{tag}.png"))
            band(px, el).save(os.path.join(OUT, f"band_{el}{tag}.png"))
            inner(px, marks, 200 + i).save(os.path.join(OUT, f"inner_{el}{tag}.png"))
            sigil(px, el).save(os.path.join(OUT, f"sigil_{el}{tag}.png"))
        sub(128, el).save(os.path.join(OUT, f"sub_{el}.png"))
        print("wrote", el)
