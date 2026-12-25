"""Train fronts and driver's cabs (DESIGN-DOCUMENT §16f): the face of the city train, the smokebox front of the steam
engines, and what the crew works with inside.

Drawn after the real things (a Japanese commuter train's glass cockpit with its T-shaped power and brake handle, a
steam engine's backhead with fire door, regulator, gauges and water glasses), but the shapes, colours and signs are our
own. Everything is small cubes on Minecraft's pixel grid.

  emu_front_azure / _ember   5x5 cells, FACING = out of the train, COL 0 = the left as seen from the track in front
  loco_front                 the same grid: buffer beam (row 0), side lamps (row 1, cols 0 and 4), smokebox (3x3)
  emu_cab                    COL 0..2 from the driver's left; ROW 0 desk, 1 door switch on the side wall, 2 overhead
  loco_cab                   COL 0..2 from the driver's left; ROW 0..2 the backhead from the floor up
  driver_seat                the city driver's chair

FACING of the cab blocks is the way the driver looks. Java: transport/block/TrainFrontBlock, TrainControlsBlock.

Run:  python tools/textures/train_cabs.py
"""
import json
import math
import sys
from pathlib import Path

from PIL import Image, ImageDraw

sys.path.insert(0, str(Path(__file__).resolve().parent))
from train_parts import ITEM_MODELS, LANG, LOOT, MODELS, STATES, TEX, hexc, mix, mul, noise  # noqa: E402

A = 128                       # atlas side; one texture pixel is one model pixel unless a picture says otherwise
T = "projectzero:block/"
RECIPES = Path("src/main/resources/data/projectzero/recipe")
TURN = (("north", 0), ("east", 90), ("south", 180), ("west", 270))
SIDES = ("north", "south", "east", "west", "up", "down")

FONT = {
    "A": "010101111101101", "C": "011100100100011", "D": "110101101101110", "E": "111100110100111", "K": "101101110101101",
    "L": "100100100100111", "N": "110101101101101", "O": "111101101101111", "P": "110101110100100", "R": "110101110101101",
    "S": "011100010001110", "T": "111010010010010", "X": "101101010101101", "Z": "111001010100111", "0": "010101101101010",
    "1": "010110010010111", "2": "110001010100111", "3": "110001010001110", "4": "101101111001001", "5": "111100110001110",
    "6": "011100111101111", "7": "111001010010010", "8": "111101111101111", "9": "111101111001110", ":": "000010000010000",
    " ": "000000000000000", "-": "000000111000000",
}


def text(px, x, y, s, col):
    for ch in s:
        for i, b in enumerate(FONT[ch]):
            if b == "1":
                px[x + i % 3, y + i // 3] = col
        x += 4


# ======================================================================== an atlas: material swatches and pictures
class Sheet:
    """One 128x128 texture. The bottom half holds 16x16 material swatches, the top is free for pictures."""

    def __init__(self, name, mats, seed):
        self.name, self.im = name, Image.new("RGBA", (A, A), (0, 0, 0, 0))
        self.mats, self.pics, px = {}, {}, self.im.load()
        for i, (m, spec) in enumerate(mats.items()):
            x0, y0 = i % 8 * 16, A - 16 - i // 8 * 16
            self.mats[m] = (x0, y0)
            base, grain, kind = hexc(spec[0]), spec[1], spec[2] if len(spec) > 2 else ""
            for y in range(16):
                for x in range(16):
                    n = noise(x + 31 * i, y // (4 if kind == "brushed" else 1), seed + i)
                    c = mul(base, 1 - grain / 2 + grain * n)
                    if kind == "rib" and x % 3 == 0:
                        c = mul(base, 0.62)
                    if kind == "check" and (x + y) % 4 == 0:
                        c = mul(base, 1.35)
                    if kind == "hazard":
                        c = hexc("e2b81c") if (x + y) % 6 < 3 else hexc("202124")
                    if kind == "coal" and n > 0.8:
                        c = mul(base, 2.0)
                    if kind == "glass":
                        c = base[:3] + (int(spec[3] + 40 * ((x - y) % 16 in (3, 4, 9))),)
                    px[x0 + x, y0 + y] = c

    def pic(self, name, x, y, im):
        self.im.paste(im, (x, y))
        self.pics[name] = (x, y, x + im.width, y + im.height)

    def uv(self, m, w, h, k=0):
        if m in self.pics:
            x0, y0, x1, y1 = self.pics[m]
        else:
            x, y = self.mats[m]
            w, h = max(0.5, min(16, w)), max(0.5, min(16, h))
            x0 = x + int(k * 5 % max(1, 17 - math.ceil(w)))
            y0 = y + int(k * 7 % max(1, 17 - math.ceil(h)))
            x1, y1 = x0 + w, y0 + h
        return [round(v * 16 / A, 4) for v in (x0, y0, x1, y1)]


class Model:
    def __init__(self, sheet):
        self.s, self.els, self.n = sheet, [], 0

    def box(self, x0, y0, z0, x1, y1, z1, m, glow=False, rot=None, only=SIDES, **faces):
        """A cube of material m; keyword faces (south="screen") take another material or a picture."""
        self.n += 1
        size = {"north": (x1 - x0, y1 - y0), "south": (x1 - x0, y1 - y0), "east": (z1 - z0, y1 - y0),
                "west": (z1 - z0, y1 - y0), "up": (x1 - x0, z1 - z0), "down": (x1 - x0, z1 - z0)}
        e = {"from": [x0, y0, z0], "to": [x1, y1, z1], "faces": {}}
        for f in SIDES:
            if f in only:
                e["faces"][f] = {"texture": "#a", "uv": self.s.uv(faces.get(f, m), *size[f], self.n)}
        if rot:
            axis, angle, origin = rot
            e["rotation"] = {"axis": axis, "angle": angle, "origin": list(origin)}
        if glow:
            light(e)
        self.els.append(e)
        return self

    def json(self, render="minecraft:cutout"):
        return {"credit": "Project Zero, generated by tools/textures/train_cabs.py", "parent": "minecraft:block/block",
                "textures": {"particle": T + self.s.name + "_dust", "a": T + self.s.name}, "render_type": render,
                "elements": self.els}


def light(e):
    e["shade"] = False
    e["forge_data"] = {"block_light": 15, "sky_light": 15, "ambient_occlusion": False}


# ======================================================================== a picture with a depth: the fronts
class Relief:
    """A picture w x h (u from the viewer's left, v down) whose every pixel is a bar from depth z0 to z1.

    z = 0 is the block's outer face, smaller stands out toward the viewer. Cut into 16x16 cells as block models.
    """

    def __init__(self, sheet, w, h, back):
        self.s, self.w, self.h, self.back = sheet, w, h, back
        self.im = Image.new("RGBA", (w, h), (0, 0, 0, 0))
        self.px = self.im.load()
        self.layers = [[[] for _ in range(w)] for _ in range(h)]

    def put(self, u, v, col, z0, z1, glow=False, add=False):
        if not (0 <= u < self.w and 0 <= v < self.h):
            return
        if col is not None:
            self.px[u, v] = col
        if not add:
            self.layers[v][u] = []
        self.layers[v][u].append((z0, z1, glow))

    def rect(self, u0, v0, u1, v1, col, z0, z1, glow=False, add=False, grain=0.06):
        for v in range(v0, v1):
            for u in range(u0, u1):
                self.put(u, v, mul(col, 1 - grain / 2 + grain * noise(u, v, 77)) if col else None, z0, z1, glow, add)

    def cell(self, col, row):
        """Block model elements of one cell; col from the viewer's left, row from the bottom."""
        rows = self.h // 16
        U, V = col * 16, (rows - 1 - row) * 16
        k, out = 16 / A, []
        left = {(u, v): list(self.layers[V + v][U + u]) for v in range(16) for u in range(16)}
        while True:
            start = next(((u, v) for v in range(16) for u in range(16) if left[u, v]), None)
            if start is None:
                return out
            u0, v0 = start
            z = left[u0, v0][0]
            u1 = u0
            while u1 < 16 and z in left[u1, v0]:
                u1 += 1
            v1 = v0 + 1
            while v1 < 16 and all(z in left[u, v1] for u in range(u0, u1)):
                v1 += 1
            for v in range(v0, v1):
                for u in range(u0, u1):
                    left[u, v].remove(z)
            a, b, c, d = (U + u0) * k, (V + v0) * k, (U + u1) * k, (V + v1) * k
            z0, z1, glow = z
            deep = z1 >= 15
            bu = self.s.uv(self.back, u1 - u0, v1 - v0, u0 + v0)
            e = {"from": [16 - u1, 16 - v1, z0], "to": [16 - u0, 16 - v0, z1], "faces": {
                "north": {"texture": "#a", "uv": [a, b, c, d]},
                "south": {"texture": "#a", "uv": bu if deep else [c, b, a, d]},
                "east": {"texture": "#a", "uv": [a, b, a + k, d]}, "west": {"texture": "#a", "uv": [c - k, b, c, d]},
                "up": {"texture": "#a", "uv": [a, b, c, b + k]}, "down": {"texture": "#a", "uv": [a, d - k, c, d]}}}
            if glow:
                light(e)
            out.append(e)


def disc(r, cx, cy, rad, fn):
    for v in range(int(cy - rad) - 1, int(cy + rad) + 2):
        for u in range(int(cx - rad) - 1, int(cx + rad) + 2):
            d = math.hypot(u + 0.5 - cx, v + 0.5 - cy)
            if d <= rad:
                fn(u, v, d)


def emu_front(name, band, dark, line, number):
    """Flat stainless face, one wide windscreen in black glass, LED lamps, line band, coupler."""
    s = Sheet(name, {"inner": ("8f969b", 0.06), "steel": ("8b9196", 0.12, "brushed"), "dark": ("2a2c30", 0.12),
                     "rubber": ("191a1d", 0.1), "body": ("eceeec", 0.05)}, 5)
    r = Relief(s, 80, 80, "inner")
    white, black, trim = hexc("eceeec"), hexc("14161a"), hexc("b9bec2")
    r.rect(0, 0, 80, 80, white, 2, 16)
    r.rect(0, 0, 80, 1, trim, 5, 16)
    r.rect(0, 1, 80, 3, white, 3.5, 16)
    for v in range(80):                     # the corners are turned back a little
        for u, z in ((0, 5), (1, 3.5), (78, 3.5), (79, 5)):
            r.put(u, v, mul(r.px[u, v], 0.93), z, 16)
    # the black glass panel, standing proud, with the windscreen let into it
    r.rect(4, 4, 76, 50, black, 1.5, 16, grain=0.03)
    for (u, v) in ((4, 4), (75, 4), (4, 49), (75, 49)):
        r.put(u, v, white, 2, 16)
    r.rect(4, 16, 76, 48, black, 1.5, 5.5, grain=0.03)
    for v in range(16, 48):                 # the corner posts stay solid beside it
        for u in list(range(0, 4)) + list(range(76, 80)):
            z = r.layers[v][u][0][0]
            r.layers[v][u] = [(z, 16, False)]
    for v in range(17, 47):
        for u in range(8, 72):
            streak = (u - v) % 46 in (0, 1, 2, 5)
            c = mix(hexc("8fb2c4"), hexc("4a6474"), (v - 17) / 30)[:3] + (74 if streak else 38,)
            r.put(u, v, c, 3, 3.5)
    # wipers: two arms resting along the bottom of the glass
    for (u0, step) in ((24, 1), (55, -1)):
        for i in range(15):
            r.put(u0 + step * i, 46 - i // 3, hexc("0c0d0f"), 1.8, 3.5)
        r.rect(u0 - 1, 46, u0 + 2, 49, hexc("3a3d42"), 0.8, 5.5)
    # the signs above the glass: line letter, destination, train number
    r.rect(8, 6, 19, 15, band, 1.2, 16)
    text(r.px, 12, 8, line, hexc("ffffff"))
    r.rect(23, 6, 57, 15, hexc("1c1408"), 1.2, 16, glow=True, grain=0)
    text(r.px, 24, 8, "ZERO", hexc("ffb43c"))
    text(r.px, 41, 8, "LOOP", hexc("7ee06a"))
    r.rect(60, 6, 73, 15, hexc("0d1a12"), 1.2, 16, glow=True, grain=0)
    text(r.px, 61, 8, number, hexc("ffb43c"))
    # line band round the front, level with the one along the sides
    for v in range(52, 60):
        for u in range(2, 78):
            c = band if v < 58 else dark
            if v < 58 and (u + v) % 8 < 2 and 8 < u < 72:
                c = mul(band, 1.22)
            r.put(u, v, mul(c, 0.96 + 0.08 * noise(u, v, 3)), 1.8, 16)
    # LED lamps: two white rows and a red block at each side
    for flip in (False, True):
        def U(u):
            return 79 - u if flip else u
        for v in range(60, 67):
            for u in range(4, 23):
                edge = v in (60, 66) or u in (4, 17, 22)
                if edge:
                    r.put(U(u), v, hexc("24262a"), 1, 16)
                elif u < 17:
                    lens = (u - 5) % 4 != 3 and v != 63
                    r.put(U(u), v, hexc("fffdf0") if lens else hexc("c8ccc8"), 1.4, 16, glow=True)
                else:
                    r.put(U(u), v, hexc("d8281e") if (u + v) % 2 else hexc("8e1712"), 1.4, 16)
    text(r.px, 34, 61, number, hexc("6a7076"))
    # anti-climber ribs and the dark skirt with its coupler pocket
    for v in range(68, 73):
        r.rect(3, v, 77, v + 1, hexc("5c6167") if v % 2 == 0 else hexc("2c2e32"), 0.2 if v % 2 == 0 else 1.6, 16)
    r.rect(1, 73, 79, 80, hexc("34373c"), 2.5, 16)
    for u in range(8, 72, 6):
        r.rect(u, 75, u + 3, 78, hexc("202226"), 3.2, 16)
    r.rect(32, 73, 48, 80, hexc("121316"), 7, 16)
    s.pic("front", 0, 0, r.im)
    models = {}
    for c in range(5):
        for w in range(5):
            m = Model(s)
            m.els = r.cell(c, w)
            if (c, w) == (2, 0):            # the coupler: draft box, square head, cone and pocket
                m.box(5, -5, 2, 11, 1, 16, "dark").box(3.5, -6.5, -5, 12.5, 2.5, 2, "steel")
                m.box(4.5, -3.5, -8, 7, -1, -5, "steel").box(9, -4, -5.2, 11.5, -1, -5, "rubber")
                m.box(5, 2.5, -4, 11, 4, 1, "dark")
            if w == 0 and c in (0, 4):      # guard irons ahead of the wheels
                x = 4 if c == 0 else 9
                m.box(x, -9, 6, x + 3, 0, 9, "dark").box(x - 1, -11, 5, x + 4, -9, 10, "dark")
            models[c, w] = m
    return s, models, "minecraft:translucent"


def loco_front():
    """Round smokebox door with its dart, straps and number plate, headlamp, red buffer beam, side lamps."""
    s = Sheet("loco_front", {"iron": ("2b2c30", 0.14), "steel": ("8f9499", 0.12, "brushed"), "brass": ("c49a42", 0.14),
                             "red": ("9c2420", 0.1), "lens": ("fff2c4", 0.05), "ember": ("ffcf6a", 0.1),
                             "wood": ("5a3a22", 0.2)}, 11)
    r = Relief(s, 80, 80, "iron")
    iron, steel, brass, red, cream = hexc("2e3034"), hexc("8f9499"), hexc("c49a42"), hexc("a32722"), hexc("e8dcc0")
    # the beam
    r.rect(0, 64, 80, 80, red, 3, 16, grain=0.1)
    for u in range(1, 79):
        for v in (65, 78):
            r.put(u, v, cream, 3, 16)
    for v in range(65, 79):
        for u in (1, 78):
            r.put(u, v, cream, 3, 16)
    for u in (4, 24, 55, 75):
        for v in (67, 76):
            r.put(u, v, hexc("5c1613"), 2.5, 16)
    text(r.px, 29, 69, "C", brass)
    text(r.px, 47, 69, "07", brass)
    # smokebox: ring, door, straps, dart
    def ring(u, v, d):
        r.put(u, v, mul(iron, 0.78 + 0.1 * noise(u, v, 4)) if d < 22 else mul(iron, 1.25), 2.5 if d > 22 else 3, 16)

    def door(u, v, d):
        z = 1.4 if d > 17 else 0.8 if d > 12 else 0.2
        c = mul(iron, (1.45 if d > 18 else 1.12 if d > 12 else 1.2) + 0.12 * noise(u, v, 9) - 0.012 * (v - 40))
        r.put(u, v, c, z, 16)
    disc(r, 40, 40, 24, ring)
    disc(r, 40, 40, 19.5, door)
    for i in range(12):
        a = i * math.pi / 6 + math.pi / 12
        u, v = int(40 + 21 * math.cos(a)), int(40 + 21 * math.sin(a))
        r.rect(u, v, u + 1, v + 1, steel, 2, 16)
    for v in (33, 45):                      # hinge straps, to the hinge at the viewer's right
        r.rect(38, v, 62, v + 2, mul(steel, 0.75), -0.3, 16)
    r.rect(60, 31, 63, 49, mul(steel, 0.6), 0, 16)
    r.rect(30, 24, 50, 31, hexc("6a1a16"), -0.4, 16)          # number plate
    for u in range(30, 50):
        for v in (24, 30):
            r.put(u, v, brass, -0.7, 16)
    for v in range(24, 31):
        for u in (30, 49):
            r.put(u, v, brass, -0.7, 16)
    text(r.px, 33, 25, "C-07", hexc("f0d48a"))
    disc(r, 40, 40, 3.2, lambda u, v, d: r.put(u, v, brass if d > 1.5 else steel, -1, 16))
    s.pic("front", 0, 0, r.im)
    models = {}
    for c in range(5):
        for w in range(4):
            if w == 0 or 1 <= c <= 3:
                m = Model(s)
                m.els = r.cell(c, w)
                models[c, w] = m
    # buffers, hook, brake hoses, guard irons
    for c in (0, 4):
        m, x = models[c, 0], 4 if c == 0 else 3
        m.box(x + 1, 4, 0, x + 8, 11, 3, "iron").box(x + 2, 5, -5, x + 7, 10, 0, "steel")
        m.box(x, 4, -7, x + 9, 11, -5, "steel").box(x + 1, 3, -7, x + 8, 12, -5, "steel")
        lamp = models[c, 1] = Model(s)      # oil lamp on the beam
        lamp.box(4, 0, 4, 12, 1, 12, "iron").box(4.5, 1, 4.5, 11.5, 8, 11.5, "iron").box(5.5, 8, 5.5, 10.5, 10, 10.5, "iron")
        lamp.box(6.5, 10, 6.5, 9.5, 11, 9.5, "brass").box(5, 1.5, 3.5, 11, 7.5, 4.5, "brass")
        lamp.box(6, 2.5, 3.2, 10, 6.5, 3.6, "lens", glow=True)
        lamp.box(7, 11, 7.5, 7.5, 13, 8.5, "steel").box(8.5, 11, 7.5, 9, 13, 8.5, "steel").box(7, 13, 7.5, 9, 13.5, 8.5, "wood")
    m = models[2, 0]
    m.box(6.5, 6, -1, 9.5, 10, 3, "steel").box(7, 4, -4, 9, 8, -1, "steel").box(7, 8, -4, 9, 9.5, -2.5, "steel")
    for x in (2, 13):
        m.box(x, 0, 1.5, x + 1.5, 9, 3, "iron").box(x, -3, 0.5, x + 1.5, 0, 2, "iron").box(x - 0.5, 9, 1, x + 2, 11, 3, "brass")
    for c in (1, 3):
        models[c, 0].box(6, -10, 7, 9, 0, 10, "iron").box(5, -12, 6, 10, -10, 11, "iron")
    m = models[2, 3]                        # headlamp on top of the smokebox
    m.box(4, 16, 3, 12, 17, 11, "iron").box(3.5, 17, 1.5, 12.5, 25, 10, "iron").box(4.5, 25, 3, 11.5, 26, 9, "iron")
    m.box(4, 17.5, 0.8, 12, 24.5, 1.6, "brass").box(5, 18.5, 0.5, 11, 23.5, 1, "lens", glow=True)
    m.box(7, 20, 0.2, 9, 22, 0.6, "ember", glow=True)
    return s, models, "minecraft:cutout"


# ======================================================================== the city train's cab
def screen_speed():
    im = Image.new("RGBA", (22, 18), hexc("0b1420"))
    px = im.load()
    for v in range(18):
        for u in range(18):
            d, a = math.hypot(u - 8.5, v - 9), math.degrees(math.atan2(v - 9, u - 8.5))
            if 7 <= d < 8.2 and not 50 < a < 130:
                px[u, v] = hexc("e8f0f4") if int(a + 360) % 30 < 14 else hexc("4a6a80")
            if d < 1.3:
                px[u, v] = hexc("ffffff")
    for i in range(24):
        px[int(8.5 - i * 0.19), int(9 - i * 0.2)] = hexc("ff5a3c")
    text(px, 5, 12, "0", hexc("8fe4ff"))
    for v in range(2, 16):
        for u in (19, 20):
            px[u, v] = hexc("38d47a") if v > 9 else hexc("e8c23c") if v > 5 else hexc("d8402c")
    return im


def screen_status():
    """The train's own diagram, doors shut, and the brake cylinder bars."""
    im = Image.new("RGBA", (26, 18), hexc("10202c"))
    px, d = im.load(), ImageDraw.Draw(im)
    d.rectangle([0, 0, 25, 3], fill=hexc("1e7f94"))
    for i in range(3):
        d.rectangle([2 + i * 8, 6, 7 + i * 8, 9], fill=hexc("d6e4ea"))
        for u in (3, 5):
            px[u + i * 8 + 0, 8] = hexc("38d47a")
        d.rectangle([2 + i * 8, 16 - (3 + i), 4 + i * 8, 16], fill=hexc("48a8ff"))
        d.rectangle([5 + i * 8, 14 - i % 2, 6 + i * 8, 16], fill=hexc("e8c23c"))
    for u in range(2, 20, 3):
        px[u, 1] = px[u + 1, 1] = hexc("ffffff")
    return im


def screen_doors():
    """Four little pictures of the platform side."""
    im = Image.new("RGBA", (24, 16), hexc("0a0c10"))
    d = ImageDraw.Draw(im)
    for i, (x, y) in enumerate(((1, 1), (13, 1), (1, 9), (13, 9))):
        d.rectangle([x, y, x + 9, y + 5], fill=hexc("7c8c94"))
        d.rectangle([x, y + 4, x + 9, y + 5], fill=hexc("d8b43c"))
        d.rectangle([x + 2 + i, y + 1, x + 4 + i, y + 4], fill=hexc("35506a"))
        d.point((x + 9, y), fill=hexc("ff4a3a"))
    return im


def timetable():
    im = Image.new("RGBA", (10, 16), hexc("f2ecd8"))
    px = im.load()
    for v in range(2, 15, 2):
        for u in range(1, 9):
            if noise(u, v, 8) > 0.35 and u != 5:
                px[u, v] = hexc("4a4a52")
    for v in range(16):
        px[5, v] = hexc("c4705a")
    return im


def notches():
    """Scale beside the handle: brake steps (amber to red) away from the driver, power steps (blue) toward."""
    im = Image.new("RGBA", (4, 16), hexc("24272b"))
    px = im.load()
    for i in range(8):
        c = hexc("e04030") if i == 0 else hexc("e8b43c") if i < 4 else hexc("e8ecec") if i == 4 else hexc("48a8ff")
        px[1, i * 2] = px[2, i * 2] = c
    return im


def emu_cab():
    s = Sheet("emu_cab", {
        "shell": ("5d666c", 0.08), "desk": ("33383d", 0.1), "black": ("17191c", 0.12), "grey": ("a9b0b3", 0.07),
        "steel": ("a4aaae", 0.12, "brushed"), "red": ("cc2f24", 0.1), "green": ("2fae5c", 0.1), "yellow": ("e6bb2c", 0.08),
        "blue": ("3f8fe0", 0.08), "white": ("f0f2ee", 0.05), "amber": ("ffa82e", 0.08), "hazard": ("e2b81c", 0, "hazard"),
        "rib": ("3c4146", 0.08, "rib"), "brass": ("c49a42", 0.12), "lamp": ("fbfdf4", 0.03), "tread": ("4a4f54", 0.1, "check"),
    }, 23)
    s.pic("speed", 0, 0, screen_speed())
    s.pic("status", 24, 0, screen_status())
    s.pic("doors", 52, 0, screen_doors())
    s.pic("timetable", 78, 0, timetable())
    s.pic("notches", 90, 0, notches())
    led = Image.new("RGBA", (28, 7), hexc("120d06"))
    text(led.load(), 1, 1, "NEXT 02", hexc("ffb43c"))
    s.pic("led", 96, 0, led)
    models = {}

    def desk():
        m = Model(s)
        m.box(0, 0, 0, 16, 12, 5, "shell").box(0, 0, 5, 16, 2, 6, "black")             # front panel, kick strip
        m.box(0, 11, 5, 16, 12, 11, "black").box(0, 12, 0, 16, 13, 12, "desk")         # desk with a dark edge
        m.box(0, 11.5, 12, 16, 13, 12.6, "black")
        m.box(0, 13, 0, 16, 21, 3, "desk").box(0, 21, 0, 16, 22, 4.5, "black")         # instrument panel and its brow
        return m

    def screen(m, x0, x1, pic, y0=13.8, y1=20.4):
        m.box(x0 - 0.6, y0 - 0.6, 3, x1 + 0.6, y1 + 0.6, 3.8, "black")
        m.box(x0, y0, 3.6, x1, y1, 4.1, "black", glow=True, south=pic)

    def button(m, x, z, mat, y=13.0, lit=False):
        m.box(x, y, z, x + 1, y + 0.6, z + 1, mat, glow=lit)

    # ---- the driver's place: speed, one handle for power and brake, horn, emergency stop
    for on in (False, True):
        m = desk()
        screen(m, 1, 9.5, "speed")
        m.box(11, 14, 3, 15, 20.5, 3.8, "black").box(11.4, 14.4, 3.7, 14.6, 20.1, 4.1, "white", south="timetable")
        m.box(4, 13, 5.5, 11, 13.8, 11.5, "black")                                     # handle housing
        m.box(2.6, 13, 5.5, 4, 13.3, 11.5, "black", up="notches")
        z = 9.4 if on else 6.2
        m.box(7, 13.8, z, 8, 17, z + 1, "steel").box(4.5, 17, z - 0.3, 10.5, 18.2, z + 1.3, "black")
        m.box(4.2, 17, z - 0.3, 4.6, 18.2, z + 1.3, "red").box(10.4, 17, z - 0.3, 10.8, 18.2, z + 1.3, "red")
        m.box(12, 13, 9, 15, 13.4, 12, "hazard").box(12.6, 13.4, 9.6, 14.4, 14.4, 11.4, "red")   # emergency stop
        m.box(12, 13, 5.4, 15, 13.3, 8.2, "yellow").box(12.6, 13.3, 6, 14.4, 14, 7.6, "black")   # horn button
        m.box(0.6, 13, 9.4, 2.1, 13.6, 10.9, "brass").box(1.1, 13.6, 9.9, 1.6, 15, 10.4, "brass")   # the driver's key
        for i, c in enumerate(("green", "amber", "white")):
            button(m, 0.8, 4.6 + i * 1.5, c, lit=on or c == "green")
        m.box(9.5, 0, 7, 13.5, 1, 12, "steel").box(9.8, 1, 7.2, 13.2, 1.8, 11.4, "tread",
                                                    rot=("x", -22.5, (11, 1, 12))).box(9.5, 0, 6.4, 13.5, 3, 7, "yellow")
        models[0, 0, on] = m
    # ---- the middle: train monitor, buttons, radio telephone
    for on in (False, True):
        m = desk()
        screen(m, 1.5, 12.5, "status")
        for i, c in enumerate(("green", "amber", "red", "blue", "white")):              # lamps down the side
            m.box(13.8, 14.2 + i * 1.3, 3, 14.8, 15 + i * 1.3, 3.7, c, glow=True)
        m.box(0.8, 13, 5, 9.2, 13.4, 11.4, "black")
        cols = ("white", "blue", "white", "green", "yellow", "white", "red", "white", "white", "blue", "white", "amber")
        for i, c in enumerate(cols):
            button(m, 1.4 + i % 4 * 1.9, 5.7 + i // 4 * 1.9, c, y=13.4, lit=on and c in ("green", "blue", "amber"))
        y = 1.2 if on else 0                                                             # handset on its cradle
        m.box(10.6, 13, 5, 15, 14, 11.5, "grey").box(11.6, 14 + y, 5, 13.8, 15.4 + y, 11.5, "black")
        m.box(11.4, 13.6 + y, 5, 14, 14.6 + y, 6.8, "black").box(11.4, 13.6 + y, 9.7, 14, 14.6 + y, 11.5, "black")
        for i in range(5):
            m.box(12.2 + i % 2 * 0.5, 7 + i, 12.2, 13.2 + i % 2 * 0.5, 8 + i, 13, "black")
        m.box(2, 3, 5, 14, 9, 5.4, "rib")                                               # heater grille
        models[1, 0, on] = m
    # ---- the other side: door pictures, breakers, fire extinguisher
    for on in (False, True):
        m = desk()
        screen(m, 1.2, 11.2, "doors")
        m.box(12.6, 14, 3, 15.2, 20.4, 3.8, "black")
        for i in range(3):                                                               # rotary switches
            m.box(13.2, 14.6 + i * 2, 3.8, 14.6, 16 + i * 2, 4.8, "grey").box(13.7, 14.6 + i * 2, 4.8, 14.1, 16 + i * 2, 5.2, "red")
        for row in range(2):
            m.box(0.8, 13, 5 + row * 3.4, 13.2, 13.5, 7.6 + row * 3.4, "grey")
            for i in range(6):
                up = (i + row) % 3 != 0 or on
                c = "green" if up else "red"
                m.box(1.6 + i * 2, 13.5, (5.6 if up else 6.2) + row * 3.4, 2.6 + i * 2, 14.5, (6.4 if up else 7) + row * 3.4, "black")
                m.box(1.6 + i * 2, 13.5, 7.1 + row * 3.4, 2.6 + i * 2, 13.7, 7.4 + row * 3.4, c, glow=True)
        m.box(11, 0, 6, 15, 9, 10, "red").box(11.5, 9, 6.5, 14.5, 10, 9.5, "red").box(12.5, 10, 7, 13.5, 11, 9, "black")
        m.box(11, 4, 5.9, 15, 6.5, 10.1, "white").box(10.4, 3, 7, 11, 10.5, 8, "black").box(10.8, 2, 5, 15.2, 3, 10.3, "steel")
        m.box(2, 3, 5, 9, 9, 5.4, "rib")
        models[2, 0, on] = m
    # ---- the door switch the conductor and driver use, on the side wall
    for on in (False, True):
        m = Model(s)
        m.box(9, 0, 0, 15, 13, 2, "grey").box(9.6, 0.6, 2, 14.4, 12.4, 2.5, "black")
        m.box(10, 8.6, 2.5, 14, 11.8, 3, "hazard")
        m.box(11, 9.2, 3, 13, 11.2, 4 if on else 3.6, "red").box(11, 5.4, 2.5, 13, 7.4, 3.6 if on else 4, "green")
        m.box(10.2, 3.4, 2.5, 11.6, 4.6, 3, "amber", glow=on).box(12.4, 3.4, 2.5, 13.8, 4.6, 3, "white", glow=not on)
        m.box(10.4, 1.2, 2.5, 13.6, 2.6, 2.8, "rib").box(11.4, 13, 0.5, 12.6, 16, 1.7, "steel")
        for c in range(3):
            models[c, 1, on] = m
    # ---- over the windscreen: switches, sign, sun blind, lamp
    for c in range(3):
        for on in (False, True):
            m = Model(s)
            m.box(0, 9, 0, 16, 16, 5, "shell").box(0, 8.5, 0, 16, 9, 5.5, "black")
            if c == 0:
                m.box(1, 1.5, 1, 15, 8.5, 1.5, "blue", south="black", north="black").box(1, 1, 0.8, 15, 1.6, 1.7, "steel")
                for i in range(6):
                    m.box(1.5 + i * 2.3, 11, 5, 3 + i * 2.3, 14.5, 5.4, "black")
                    y = 12.8 if (i % 2 == 0) != on else 11.4
                    m.box(1.9 + i * 2.3, y, 5.4, 2.6 + i * 2.3, y + 1.3, 6.3, "steel")
                    m.box(1.9 + i * 2.3, 14.7, 5, 2.6 + i * 2.3, 15.3, 5.3, "green" if (i % 2 == 0) != on else "red", glow=True)
            elif c == 1:
                m.box(0.8, 10.4, 5, 15.2, 14.6, 5.6, "black").box(1.2, 10.8, 5.5, 14.8, 14.2, 5.8, "black", glow=True, south="led")
                m.box(7, 6, 1, 9, 8.5, 2, "black").box(3, 3.5, 1, 13, 6.5, 1.6, "steel")          # mirror
            else:
                m.box(2, 9.8, 5, 14, 15.2, 5.4, "rib")
                m.box(10, 4, 1.5, 11, 8.5, 2.5, "steel").box(7.5, 1, 1, 13.5, 6, 2, "black")       # a small fan
                m.box(8, 3.2, 2, 13, 3.8, 2.4, "grey").box(10.2, 1.5, 2, 10.8, 5.5, 2.4, "grey").box(9.8, 2.8, 2.4, 11.2, 4.2, 3, "steel")
            m.box(1, 15.2, 5.5, 15, 16, 9, "grey", glow=on, down="lamp")
            models[c, 2, on] = m
    return s, models


def driver_seat():
    s = Sheet("driver_seat", {"cloth": ("2c4a66", 0.14), "piping": ("1b2f42", 0.1), "steel": ("8f959a", 0.12, "brushed"),
                              "black": ("1a1c1f", 0.12)}, 41)
    m = Model(s)
    m.box(3, 0, 3, 13, 1, 13, "black").box(6, 1, 6, 10, 5, 10, "steel").box(4, 5, 4, 12, 6, 12, "black")
    m.box(2, 6, 1.5, 14, 8, 13, "cloth").box(1.6, 5.6, 1.2, 14.4, 6.6, 13, "piping")
    m.box(2.5, 8, 12, 13.5, 20, 14.5, "cloth").box(2, 9, 12.6, 14, 19, 15, "piping").box(5, 20.5, 12.4, 11, 24, 14.4, "cloth")
    m.box(7, 19, 13, 9, 21, 14, "steel")
    for x in (0.4, 14):
        m.box(x, 11, 4.5, x + 1.6, 12.4, 13, "black").box(x + 0.3, 6, 11, x + 1.3, 11, 12.5, "steel")
    m.box(13.8, 5, 6, 15.4, 5.8, 7, "steel")
    return s, m


# ======================================================================== the steam engine's cab
def dial(r, needle, face="f4eedc"):
    n = 2 * r
    im = Image.new("RGBA", (n, n), hexc(face))
    px = im.load()
    for v in range(n):
        for u in range(n):
            d, a = math.hypot(u + 0.5 - r, v + 0.5 - r), math.degrees(math.atan2(v + 0.5 - r, u + 0.5 - r)) % 360
            if r - 2.6 < d < r - 1 and not 60 < a < 120 and int(a) % 40 < 16:
                px[u, v] = hexc("c02a20") if 0 <= a < 60 else hexc("33302c")
    for i in range(int(r * 3)):
        px[int(r + i / 4 * math.cos(needle)), int(r + i / 4 * math.sin(needle))] = hexc("1a1a1c")
    px[r, r] = px[r - 1, r - 1] = px[r, r - 1] = px[r - 1, r] = hexc("8a6a2a")
    return im


def loco_cab():
    s = Sheet("loco_cab", {
        "iron": ("34343a", 0.16), "plate": ("27282c", 0.16), "steel": ("9a9fa3", 0.12, "brushed"), "brass": ("c9a045", 0.14),
        "copper": ("b5673e", 0.14), "red": ("b02a22", 0.1), "wood": ("6b4426", 0.2), "wall": ("d9cba4", 0.06),
        "fire": ("ff9a2c", 0.5), "ember": ("ffd76a", 0.3), "coal": ("17171a", 0.4, "coal"), "water": ("7fb8d8", 0.1),
        "cord": ("a3222a", 0.25, "check"), "glass": ("cfe4ea", 0, "glass", 40), "tin": ("4b6b4a", 0.12), "soot": ("1b1b1e", 0.2),
    }, 57)
    s.pic("dial_big", 0, 0, dial(10, -2.2))
    s.pic("dial_a", 22, 0, dial(7, -1.2))
    s.pic("dial_b", 38, 0, dial(7, 2.6, "e8eef0"))
    s.pic("dial_c", 54, 0, dial(7, -2.7))
    flame = Image.new("RGBA", (28, 16))
    fp = flame.load()
    for v in range(16):
        for u in range(28):
            h = 4 + 9 * noise(u // 2, 0, 3) + 2 * math.sin(u * 0.9)
            c = mix(hexc("fff0a0"), hexc("ff7a1c"), max(0, min(1, (15 - v) / h)))
            fp[u, v] = c if 15 - v < h else mix(hexc("8a1f0c"), hexc("3a0f0a"), noise(u, v, 6))
    s.pic("flame", 70, 0, flame)
    plate = Image.new("RGBA", (22, 9), hexc("8a1f1a"))
    d = ImageDraw.Draw(plate)
    d.rectangle([0, 0, 21, 8], outline=hexc("d8b458"))
    text(plate.load(), 4, 2, "C-07", hexc("f0d48a"))
    s.pic("plate_no", 70, 18, plate)
    models = {}

    def wheel(m, x, y, z, mat, r=2):
        """A small hand wheel facing the crew, on its stem."""
        m.box(x - 0.5, y - 0.5, z - 3, x + 0.5, y + 0.5, z + 1, "brass")
        m.box(x - r, y + r - 1, z, x + r, y + r, z + 1, mat).box(x - r, y - r, z, x + r, y - r + 1, z + 1, mat)
        m.box(x - r, y - r + 1, z, x - r + 1, y + r - 1, z + 1, mat).box(x + r - 1, y - r + 1, z, x + r, y + r - 1, z + 1, mat)

    def gauge(m, x, y, pic, r, z=18):
        m.box(x - r - 0.6, y - r + 0.6, z, x + r + 0.6, y + r - 0.6, z + 1.6, "brass")
        m.box(x - r + 0.6, y - r - 0.6, z, x + r - 0.6, y + r + 0.6, z + 1.6, "brass")
        m.box(x - r, y - r, z + 1, x + r, y + r, z + 1.9, "brass", south=pic)

    # the boiler's end: an iron plate with a rounded top, 2 px proud of the cab's front wall, rivets along its edge
    def inside(X, Y):
        return Y < 26 or math.hypot(X - 24, Y - 26) < 22.5

    for c in range(3):
        for w in range(3):
            for on in (False, True):
                m = Model(s)
                win = w == 2 and c != 1
                if win:                                              # the crew's lookout beside the boiler
                    x0, x1 = (1, 11) if c == 0 else (5, 15)
                    m.box(0, 0, 0, 16, 5, 16, "wall", north="soot").box(0, 14, 0, 16, 16, 16, "wall", north="soot")
                    m.box(0, 5, 0, x0, 14, 16, "wall", north="soot").box(x1, 5, 0, 16, 14, 16, "wall", north="soot")
                    for (a, b, cc, dd) in ((x0, 5, x1, 6), (x0, 13, x1, 14), (x0, 6, x0 + 1, 13), (x1 - 1, 6, x1, 13)):
                        m.box(a, b, -0.6, cc, dd, 16.6, "brass")
                    m.box(x0 + 1, 6, 7.6, x1 - 1, 13, 8.4, "glass")
                else:
                    m.box(0, 0, 0, 16, 16, 16, "wall", north="soot")
                # the plate, in strips of one pixel height joined where they are alike
                runs, last = [], None
                for y in range(16):
                    xs = [x for x in range(16) if inside(c * 16 + x + 0.5, w * 16 + y + 0.5)]
                    span = (xs[0], xs[-1] + 1) if xs else None
                    if span == last and runs:
                        runs[-1][1] = y + 1
                    else:
                        runs.append([y, y + 1, span])
                    last = span
                for y0, y1, span in runs:
                    if span:
                        m.box(span[0], y0, 16, span[1], y1, 17.5, "iron")
                for i in range(40):
                    a = i * math.pi / 14
                    pts = [(24 + 20.8 * math.cos(a), 26 + 20.8 * math.sin(a))] if i <= 14 else \
                        [(3.2 if i % 2 else 44.8, 2 + (i - 15) * 1.9)] if i < 28 else []
                    for X, Y in pts:
                        x, y = X - c * 16, Y - w * 16
                        if 0.5 <= x < 15.5 and 0.5 <= y < 15.5 and not win:
                            m.box(round(x - 0.5), round(y - 0.5), 17.5, round(x + 0.5), round(y + 0.5), 18, "steel")
                models[c, w, on] = m

    for on in (False, True):
        # ---- fire hole: two leaves on a rail; open shows the fire
        m = models[1, 0, on]
        m.box(1, 2, 17.5, 15, 14, 18.5, "plate")
        m.box(3, 4, 18, 13, 12, 18.7, "soot", glow=on, south="flame" if on else "soot")
        for y in (3, 12):
            m.box(0, y, 18.5, 16, y + 1, 20, "steel")
        for x0, x1 in (((-1, 3), (13, 17)) if on else ((3, 8), (8, 13))):
            m.box(x0, 4, 18.7, x1, 12, 19.7, "iron").box(x0 + 0.8, 5, 19.7, x1 - 0.8, 6, 20.1, "plate")
            m.box(x0 + 0.8, 10, 19.7, x1 - 0.8, 11, 20.1, "plate")
            hx = x1 - 1.6 if (x0 < 8) != on else x0 + 0.6
            m.box(hx, 7, 19.7, hx + 1, 9.2, 21, "steel")
        m.box(2, 0, 17.5, 14, 1.5, 21, "steel").box(5, 14.4, 17.5, 11, 15.6, 18.4, "brass")
        # ---- driver's low side: reverser wheel, brake pipe
        m = models[0, 0, on]
        m.box(5, 0, 17.5, 9, 10, 20, "plate").box(6, 8.5, 20, 8, 10.5, 24, "steel")
        for (x0, y0, x1, y1) in ((4, 14, 10, 15.2), (4, 3.8, 10, 5), (1.4, 6.5, 2.6, 12.5), (11.4, 6.5, 12.6, 12.5),
                                 (2.4, 12.4, 4.4, 14.2), (9.6, 12.4, 11.6, 14.2), (2.4, 4.8, 4.4, 6.6), (9.6, 4.8, 11.6, 6.6)):
            m.box(x0, y0, 22, x1, y1, 23.2, "steel")
        m.box(2.4, 9, 22.2, 11.6, 10, 23, "red").box(6.5, 4.6, 22.2, 7.5, 14.4, 23, "red")
        m.box(10, 14, 22.8, 11.4, 15.4, 26, "wood")
        m.box(13.6, 0, 17.5, 15, 16, 19, "copper").box(13.2, 6, 17.4, 15.4, 7.2, 19.4, "brass")
        # ---- fireman's low side: injector valves, oil cans, coal scoop
        m = models[2, 0, on]
        m.box(1, 0, 17.5, 2.4, 16, 19, "copper").box(0.6, 9, 17.4, 2.8, 10.2, 19.4, "brass")
        m.box(4, 11, 17.5, 15, 12, 19, "copper")
        wheel(m, 7, 11.5, 20, "red")
        wheel(m, 12, 11.5, 20, "red")
        m.box(4, 5, 17.5, 15, 6, 22, "wood")
        m.box(5, 6, 18.4, 8, 9, 21.4, "tin").box(6, 9, 19.4, 7, 10, 20.4, "tin").box(8, 7.5, 19.5, 10, 8.2, 20.2, "tin")
        m.box(11, 6, 18.6, 13.6, 8.4, 21.2, "copper").box(11.8, 8.4, 19.4, 12.8, 9.4, 20.4, "copper")
        m.box(4, 0, 17.5, 15, 3, 24, "plate").box(5, 2.6, 18.5, 14, 4, 23, "coal")
        # ---- driver's middle: brake handle and gauges
        m = models[0, 1, on]
        gauge(m, 5.5, 11, "dial_a", 3.4)
        m.box(12, 0, 17.5, 13.4, 16, 19, "copper").box(3, 1.4, 17.5, 9, 4.2, 20, "brass").box(5.2, 2.2, 20, 6.8, 3.8, 22, "brass")
        m.box(5.4, 2.4, 21.5, 12.4, 3.6, 22.6, "steel", rot=("z", 22.5 if on else -22.5, (6, 3, 22)))
        m.box(10.6, 2.2, 21.3, 13.6, 3.8, 22.8, "wood", rot=("z", 22.5 if on else -22.5, (6, 3, 22)))
        # ---- middle: the two water glasses and the regulator across the plate
        m = models[1, 1, on]
        for x in (2, 12):
            m.box(x - 0.6, 0.5, 17.5, x + 2.6, 2, 19.6, "brass").box(x - 0.6, 8.5, 17.5, x + 2.6, 10, 19.6, "brass")
            m.box(x + 0.2, 2, 18, x + 1.8, 5.4, 19.2, "water", glow=True).box(x + 0.2, 5.4, 18, x + 1.8, 8.5, 19.2, "glass")
        m.box(6, 11, 17.5, 10, 15, 20, "brass").box(7.2, 12.2, 20, 8.8, 13.8, 23, "steel")
        a = -22.5 if on else 0
        m.box(-9, 12.4, 21.4, 9, 13.6, 22.6, "steel", rot=("z", a, (8, 13, 22)))
        m.box(-12, 12, 21, -8, 14, 23, "red", rot=("z", a, (8, 13, 22)))
        m.box(5, 3, 17.5, 11, 5.5, 18, "brass", south="plate_no")
        # ---- fireman's middle: steam chest gauge, two valves
        m = models[2, 1, on]
        gauge(m, 10.5, 11, "dial_c", 3.4)
        m.box(2.6, 0, 17.5, 4, 16, 19, "copper").box(4, 3, 17.5, 14, 4, 19, "copper")
        wheel(m, 7, 3.5, 20, "red")
        wheel(m, 12, 3.5, 20, "steel")
        # ---- top: pressure gauge, steam fountain
        m = models[1, 2, on]
        gauge(m, 8, 9, "dial_big", 5)
        m.box(-6, 0, 17.5, 22, 2, 20, "brass")
        for x in (-4, 3, 13, 20):
            wheel(m, x, 1, 21.5, "red" if x in (-4, 13) else "steel", 1.6)
        # ---- the whistle cord, hanging from the roof on the driver's side
        m = models[0, 2, on]
        y = -2 if on else 0
        m.box(12, 15, 12, 13, 16, 24, "brass").box(12.1, 4 + y, 22, 12.9, 15.5, 22.8, "cord").box(11.4, 1 + y, 21.4, 13.6, 4 + y, 23.4, "wood")
    return s, models


# ======================================================================== files
def dust(sheet, mat):
    x, y = sheet.mats[mat]
    return sheet.im.crop((x, y, x + 16, y + 16))


def variants(name, models, cols, rows, on):
    """Blockstate variants; a place in the grid that nothing is drawn for shows the nearest one that is."""
    v = {}
    for f, r in TURN:
        for c in range(cols):
            for w in range(rows):
                keys = {k[:2] for k in models}
                kc, kw = min(keys, key=lambda k: (abs(k[0] - c) + abs(k[1] - w), k))
                for o in ((False, True) if on else (None,)):
                    e = {"model": T + f"{name}_{kc}{kw}" + ("_on" if o else "")}
                    if r:
                        e["y"] = r
                    v[f"col={c},facing={f}" + ("" if o is None else f",on={str(o).lower()}") + f",row={w}"] = e
    return {"variants": v}


def main():
    lang = {}

    def save(name, title, sheet, mat, models, states, item, recipe):
        sheet.im.save(TEX / f"{sheet.name}.png")
        dust(sheet, mat).save(TEX / f"{sheet.name}_dust.png")
        for mn, m in models.items():
            (MODELS / f"{mn}.json").write_text(json.dumps(m, separators=(",", ":")))
        (STATES / f"{name}.json").write_text(json.dumps(states, indent=1))
        (ITEM_MODELS / f"{name}.json").write_text(json.dumps({"parent": T + item}, indent=1))
        (LOOT / f"{name}.json").write_text(json.dumps({"type": "minecraft:block", "pools": [{
            "rolls": 1, "entries": [{"type": "minecraft:item", "name": f"projectzero:{name}"}],
            "conditions": [{"condition": "minecraft:survives_explosion"}]}]}))
        pattern, key = recipe
        (RECIPES / f"{name}.json").write_text(json.dumps({
            "type": "minecraft:crafting_shaped", "category": "building", "pattern": pattern,
            "key": {k: {"item": i if ":" in i else "minecraft:" + i} for k, i in key.items()},
            "result": {"id": f"projectzero:{name}", "count": 1}}, indent=2) + "\n")
        lang[f"block.projectzero.{name}"] = title

    dye = {"azure": "cyan_dye", "ember": "orange_dye"}
    for col, title, band, dark, line, num in (("azure", "Azure", "158494", "d8b458", "A", "02K"), ("ember", "Ember", "d8641c", "7a3a1e", "E", "05K")):
        name = f"emu_front_{col}"
        s, models, rt = emu_front(name, hexc(band), hexc(dark), line, num)
        save(name, f"City Train Front ({title})", s, "body", {f"{name}_{c}{w}": m.json(rt) for (c, w), m in models.items()},
             variants(name, models, 5, 5, False), f"{name}_01",
             (["GGG", "BDB", " B "], {"G": "black_stained_glass", "B": "projectzero:train_body", "D": dye[col]}))
    s, models, rt = loco_front()
    save("loco_front", "Steam Engine Front", s, "iron", {f"loco_front_{c}{w}": m.json(rt) for (c, w), m in models.items()},
         variants("loco_front", models, 5, 5, False), "loco_front_00",
         ([" I ", "IRI", " L "], {"I": "iron_ingot", "R": "red_dye", "L": "lantern"}))
    s, models = emu_cab()
    save("emu_cab", "City Train Controls", s, "shell",
         {f"emu_cab_{c}{w}" + ("_on" if o else ""): m.json() for (c, w, o), m in models.items()},
         variants("emu_cab", models, 3, 3, True), "emu_cab_00",
         (["GRG", "ILI", "III"], {"G": "glass_pane", "R": "redstone", "I": "iron_ingot", "L": "lever"}))
    s, models = loco_cab()
    save("loco_cab", "Steam Engine Controls", s, "iron",
         {f"loco_cab_{c}{w}" + ("_on" if o else ""): m.json("minecraft:translucent" if w == 2 or (c, w) == (1, 1) else "minecraft:cutout")
          for (c, w, o), m in models.items()},
         variants("loco_cab", models, 3, 3, True), "loco_cab_10",
         (["CLC", "IBI", "III"], {"C": "copper_ingot", "L": "lever", "I": "iron_ingot", "B": "blast_furnace"}))
    s, m = driver_seat()
    save("driver_seat", "Driver's Seat", s, "cloth", {"driver_seat": m.json()},
         {"variants": {f"facing={f}": ({"model": T + "driver_seat", "y": r} if r else {"model": T + "driver_seat"}) for f, r in TURN}},
         "driver_seat", (["W  ", "WW ", " I "], {"W": "blue_wool", "I": "iron_ingot"}))

    have = json.loads(LANG.read_text())
    txt = LANG.read_text().rstrip().rstrip("}").rstrip()
    for k, v in lang.items():
        if k not in have:
            txt += f',\n  "{k}": {json.dumps(v)}'
    LANG.write_text(txt + "\n}\n")
    print("wrote", ", ".join(lang))


if __name__ == "__main__":
    main()
