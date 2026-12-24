"""Train parts (DESIGN-DOCUMENT §16f): seats, tables, racks, doors, lights, body panels, windows, bogies, wheels.

Writes textures, block models, blockstates, item models and loot tables for every block in PARTS, and prints the
lang lines it added. The Java side is registered by hand in ModBlocks / ModItems (see TRAIN_* there); shapes for
collision live in transport/block/TrainPartBlock.

Run:  python tools/textures/train_parts.py [--preview out.png]
"""
import json
import math
import random
import sys
from pathlib import Path

from PIL import Image, ImageDraw

ROOT = Path("src/main/resources")
TEX = ROOT / "assets/projectzero/textures/block"
MODELS = ROOT / "assets/projectzero/models/block"
ITEM_MODELS = ROOT / "assets/projectzero/models/item"
STATES = ROOT / "assets/projectzero/blockstates"
LOOT = ROOT / "data/projectzero/loot_table/blocks"
LANG = ROOT / "assets/projectzero/lang/en_us.json"


def hexc(h, a=255):
    h = h.lstrip("#")
    return (int(h[0:2], 16), int(h[2:4], 16), int(h[4:6], 16), a)


def mul(c, f):
    return tuple(max(0, min(255, int(v * f))) for v in c[:3]) + (c[3] if len(c) > 3 else 255,)


def mix(a, b, t):
    return tuple(int(a[i] + (b[i] - a[i]) * t) for i in range(3)) + (255,)


def noise(x, y, seed):
    n = (x * 374761393 + y * 668265263 + seed * 2147483647) & 0xFFFFFFFF
    n = (n ^ (n >> 13)) * 1274126177 & 0xFFFFFFFF
    return ((n ^ (n >> 16)) & 0xFFFF) / 65535.0


def canvas(w=16, h=16, fill=(0, 0, 0, 0)):
    return Image.new("RGBA", (w, h), fill)


def grain(im, base, amt, seed, rows=None, streak=True):
    px = im.load()
    w, h = im.size
    for y in range(h):
        if rows and not (rows[0] <= y <= rows[1]):
            continue
        for x in range(w):
            n = noise(x if not streak else x // 1, y // 3 if streak else y, seed)
            px[x, y] = mul(base, 1 - amt / 2 + amt * n)


# ======================================================================== textures
def plush(seed=1, base=hexc("7a1f2a")):
    """Buttoned crimson plush for the old coach seats."""
    im = canvas()
    px = im.load()
    for y in range(16):
        for x in range(16):
            n = noise(x, y, seed)
            px[x, y] = mul(base, 0.9 + 0.16 * n)
    for (bx, by) in ((3, 3), (11, 3), (7, 7), (3, 11), (11, 11), (15, 7), (-1, 7), (7, 15), (7, -1)):
        for dx, dy, f in ((0, 0, 0.55), (1, 0, 0.75), (0, 1, 0.75), (-1, 0, 1.12), (0, -1, 1.12)):
            x, y = bx + dx, by + dy
            if 0 <= x < 16 and 0 <= y < 16:
                px[x, y] = mul(base, f)
    for i in range(16):        # diagonal tuft folds between the buttons
        for (x, y) in ((i, i), (i, 15 - i)):
            if px[x, y][0] > base[0] * 0.8:
                px[x, y] = mul(px[x, y], 0.9)
    return im


def wood(base, seed, rows_dark=()):
    im = canvas()
    px = im.load()
    for y in range(16):
        for x in range(16):
            band = math.sin((x + noise(0, y // 4, seed) * 3) * 1.3) * 0.5 + 0.5
            px[x, y] = mul(base, 0.86 + 0.14 * band + 0.06 * noise(x, y, seed))
    for y in rows_dark:
        for x in range(16):
            px[x, y] = mul(px[x, y], 0.7)
    return im


def teak_panel():
    """Varnished teak coach side: raised panels, beading and a thin gold line."""
    base = hexc("8a4f2a")
    im = wood(base, 21)
    px = im.load()
    for x in range(16):
        px[x, 0] = mul(base, 0.62)
        px[x, 15] = mul(base, 0.6)
        px[x, 1] = mul(base, 1.18)
    for y in range(1, 15):
        px[0, y] = mul(base, 0.7)
        px[15, y] = mul(base, 0.66)
    for (x0, y0, x1, y1) in ((2, 3, 13, 12),):
        for x in range(x0, x1 + 1):
            px[x, y0] = mul(base, 0.72)
            px[x, y1] = mul(base, 1.2)
        for y in range(y0, y1 + 1):
            px[x0, y] = mul(base, 0.72)
            px[x1, y] = mul(base, 1.2)
        for x in range(x0 + 1, x1):
            px[x, y0 + 1] = hexc("c9a24a")          # gold lining
            px[x, y1 - 1] = hexc("a8842e")
        for y in range(y0 + 1, y1):
            px[x0 + 1, y] = hexc("c9a24a")
            px[x1 - 1, y] = hexc("a8842e")
    return im


def window_old():
    """Teak-framed drop light with rounded top corners and a cream blind pulled a little down."""
    im = canvas()
    px = im.load()
    frame = hexc("7a4424")
    glass = hexc("bcd6dc", 96)
    for y in range(16):
        for x in range(16):
            edge = x < 2 or x > 13 or y < 2 or y > 13
            corner = (x in (2, 13) and y == 2)
            if edge or corner:
                px[x, y] = mul(frame, 0.85 + 0.2 * noise(x, y, 5))
            else:
                px[x, y] = glass
    for x in range(2, 14):
        px[x, 3] = hexc("e8dcc0")                   # blind
        px[x, 4] = hexc("d8c8a4")
        px[x, 13] = mul(frame, 1.25)                # sill
    for y in range(5, 13):                          # reflection streak
        x = 4 + (y - 5) // 2
        if 2 < x < 13:
            px[x, y] = hexc("eef8fa", 140)
    for x in range(16):
        px[x, 0] = mul(frame, 0.65)
        px[x, 15] = mul(frame, 0.6)
    return im


def body_white(stripe=False):
    im = canvas()
    px = im.load()
    base = hexc("eceeec")
    for y in range(16):
        for x in range(16):
            px[x, y] = mul(base, 0.95 + 0.05 * noise(x, y, 9))
    for y in range(16):
        px[15, y] = mul(base, 0.84)                 # panel seam
    for y in (4, 11):
        px[1, y] = mul(base, 0.8)                   # rivet heads
        px[13, y] = mul(base, 0.8)
    if stripe:
        for x in range(16):
            for y in range(5, 11):
                px[x, y] = mul(hexc("158494"), 0.94 + 0.08 * noise(x, y, 3))
            px[x, 5] = hexc("1ea2b4")
            px[x, 12] = hexc("d8b458")              # thin gold pinstripe
            px[x, 4] = mul(base, 0.88)
    return im


def window_modern():
    im = canvas()
    px = im.load()
    rubber = hexc("1c1e22")
    for y in range(16):
        for x in range(16):
            if x < 1 or x > 14 or y < 2 or y > 13:
                px[x, y] = hexc("eceeec") if (y < 1 or y > 14) else rubber
            else:
                t = y / 16
                px[x, y] = mix(hexc("2a3a4a"), hexc("12161c"), t)[:3] + (200,)
    for i in range(6):                              # sky reflection
        x, y = 3 + i, 3 + i // 2
        if 0 < x < 15 and 1 < y < 14:
            px[x, y] = hexc("8fb4cc", 170)
    return im


def moquette():
    """Teal commuter seat fabric with a small woven pattern (our own)."""
    im = canvas()
    px = im.load()
    base = hexc("1d6f78")
    for y in range(16):
        for x in range(16):
            px[x, y] = mul(base, 0.9 + 0.12 * noise(x, y, 31))
            if (x + 2 * y) % 8 == 0:
                px[x, y] = hexc("2fa0aa")
            if (x * 3 + y) % 11 == 0:
                px[x, y] = hexc("124a52")
    for x in range(16):
        px[x, 0] = mul(base, 0.7)
    return im


def plastic(base=hexc("9aa2a8"), seed=4):
    im = canvas()
    px = im.load()
    for y in range(16):
        for x in range(16):
            px[x, y] = mul(base, 0.92 + 0.1 * noise(x, y, seed))
    for x in range(16):
        px[x, 0] = mul(base, 1.15)
        px[x, 15] = mul(base, 0.78)
    return im


def table_top():
    base = hexc("6e3a1e")
    im = wood(base, 44)
    px = im.load()
    for i in range(16):
        for (x, y) in ((i, 0), (i, 15), (0, i), (15, i)):
            px[x, y] = hexc("b08a3c")               # brass edge
    for i in range(2, 8):
        px[i + 3, i] = mul(base, 1.25)              # polish highlight
    return im


def brass():
    im = canvas()
    px = im.load()
    base = hexc("b89040")
    for y in range(16):
        for x in range(16):
            px[x, y] = mul(base, 0.85 + 0.25 * ((x + y) % 5 == 0) + 0.06 * noise(x, y, 8))
    return im


def luggage_rack():
    im = canvas()
    px = im.load()
    rod = hexc("c49a44")
    net = hexc("5a4a3a", 220)
    for y in range(16):
        for x in range(16):
            if (x + y) % 4 == 0 or (x - y) % 4 == 0:
                px[x, y] = net
    for x in range(16):
        for y in (0, 1, 14, 15):
            px[x, y] = mul(rod, 1.1 if y in (0, 14) else 0.8)
    for y in range(16):
        for x in (0, 15):
            px[x, y] = rod
    return im


def train_cord():
    """The bell cord's own sheet: red twist (rows 0-5), brass (rows 6-10), turned wood grip (rows 11-15)."""
    im = canvas()
    px = im.load()
    red, dark, brass, grip = hexc("b3242a"), hexc("6e1218"), hexc("c9a24a"), hexc("5a3a22")
    for y in range(16):
        for x in range(16):
            if y < 6:
                twist = (x + y) % 4
                px[x, y] = mul(dark if twist == 0 else red, 1.18 if twist == 2 else 0.95 + 0.08 * noise(x, y, 77))
            elif y < 11:
                px[x, y] = mul(brass, {6: 1.25, 10: 0.7}.get(y, 0.95) + 0.1 * noise(x, y, 78))
            else:
                px[x, y] = mul(grip, {11: 1.35, 13: 0.72, 15: 0.65}.get(y, 1.0) + 0.1 * noise(x, y, 79))
    return im


def cord_elements(handle):
    """Base: wall at the south. A cord along the wall through brass eyes; every few blocks a grip hangs from it."""
    along = {"north": [0, 1, 16, 2], "south": [0, 3, 16, 4], "up": [0, 0, 16, 1], "down": [0, 4, 16, 5],
             "east": [0, 0, 1, 1], "west": [0, 0, 1, 1]}
    down = {f: [1, 0, 2, 5] for f in ("north", "south", "east", "west")}
    els = [el([0, 12, 13], [16, 13, 14], "#c", uvmap=along)]
    for x in ((7,) if not handle else (2, 12)):
        els.append(el([x, 11, 12], [x + 2, 14, 15], "#c", uvmap={f: [2, 7, 4, 10] for f in ("north", "south", "east", "west", "up", "down")}))
        els.append(el([x - 1, 10, 15], [x + 3, 15, 16], "#c", uvmap={f: [6, 6, 10, 11] for f in ("north", "south", "east", "west", "up", "down")}))
    if handle:
        els.append(el([7, 7, 13], [8, 12, 14], "#c", uvmap={**down, "up": [1, 0, 2, 1], "down": [1, 0, 2, 1]}))
        els.append(el([6, 6, 12], [9, 7, 15], "#c", uvmap={f: [11, 7, 14, 8] for f in ("north", "south", "east", "west")} | {"up": [11, 7, 14, 10], "down": [11, 7, 14, 10]}))
        els.append(el([6, 3, 12], [9, 6, 15], "#c", uvmap={f: [4, 12, 7, 15] for f in ("north", "south", "east", "west", "up", "down")}))
    return els


def ceiling_light():
    im = canvas()
    px = im.load()
    for y in range(16):
        for x in range(16):
            px[x, y] = hexc("fbfdf6") if 2 <= y <= 13 else hexc("c8ccd0")
    for x in range(16):
        px[x, 7] = hexc("eef2e8")
    return im


def door(top):
    """Stainless sliding door leaf: brushed metal, black rubber edge, window in the upper half."""
    im = canvas()
    px = im.load()
    steel = hexc("b8bec4")
    for y in range(16):
        for x in range(16):
            px[x, y] = mul(steel, 0.88 + 0.14 * noise(x, y // 4, 12))
        px[0, y] = hexc("1c1e22")
        px[15, y] = mul(steel, 0.7)
    if top:
        for y in range(2, 13):
            for x in range(3, 13):
                px[x, y] = mix(hexc("3a4a5a"), hexc("1a1e24"), y / 16)[:3] + (190,)
        for x in range(3, 13):
            px[x, 1] = hexc("1c1e22")
            px[x, 13] = hexc("1c1e22")
        for y in range(1, 14):
            px[2, y] = hexc("1c1e22")
            px[13, y] = hexc("1c1e22")
        px[5, 4] = px[6, 5] = hexc("9ab8cc", 200)
    else:
        for x in range(16):
            px[x, 15] = hexc("2a2c30")
        for y in range(5, 9):                         # step warning strip
            px[4, y] = hexc("e8c020")
    return im


def bogie():
    """Side of a bogie: two small wheels under a dark frame with a coil spring and axle box."""
    im = canvas()
    px = im.load()
    frame = hexc("2a2c30")
    for y in range(16):
        for x in range(16):
            cx = 4 if x < 8 else 12
            d = math.hypot(x + 0.5 - cx, y + 0.5 - 10)
            if d < 4.2:
                px[x, y] = hexc("3a3c40") if d > 3.2 else (hexc("8a8e94") if d < 1.2 else hexc("232428"))
            if 3 <= y <= 5:
                px[x, y] = mul(frame, 0.9 + 0.2 * noise(x, y, 2))
            if 6 <= y <= 7 and 6 <= x <= 9:
                px[x, y] = hexc("6a5a3a") if (x + y) % 2 else hexc("4a3e2a")   # spring
    for (x, y) in ((4, 10), (12, 10)):
        px[x, y] = hexc("c0c4c8")
    return im


def is_spoke(dx, dy, d):
    """One of 12 straight spokes, a little wider toward the hub, unbroken from hub to rim."""
    half = 0.75 + 0.55 * max(0.0, 1.0 - d / 12.0)
    for k in range(12):
        ang = k * math.pi / 6 + math.pi / 12
        ux, uy = math.cos(ang), math.sin(ang)
        along = dx * ux + dy * uy
        if along > 0 and abs(-dx * uy + dy * ux) < half:
            return True
    return False


def loco_wheel_quarters():
    """32x32 spoked driving wheel in signal red with a black tyre and a brass hub, cut in four 16px quarters."""
    big = Image.new("RGBA", (32, 32), (0, 0, 0, 0))
    px = big.load()
    for y in range(32):
        for x in range(32):
            dx, dy = x + 0.5 - 16, y + 0.5 - 16
            d = math.hypot(dx, dy)
            a = math.atan2(dy, dx)
            if d > 15.6:
                continue
            if d > 13.6:
                px[x, y] = hexc("1e1f22") if d > 14.6 else hexc("4a4c50")          # tyre
            elif d > 12.2:
                px[x, y] = hexc("8a1a1a")                                           # rim
            elif d < 3.2:
                px[x, y] = hexc("c9a24a") if d < 2.0 else hexc("8a6a2a")           # hub
            else:
                if is_spoke(dx, dy, d):
                    px[x, y] = mul(hexc("a82424"), 0.85 + 0.25 * (dx < 0))
            if 5 < d < 9 and abs(math.sin(a - 0.6)) < 0.12 and dx > 0:
                px[x, y] = hexc("5a5c60")                                           # crank pin web
    for y in range(32):                                                             # crank boss (3D: stands proud)
        for x in range(32):
            if math.hypot(x + 0.5 - 21, y + 0.5 - 20) < 2.4:
                px[x, y] = hexc("4a4c50")
    for (cx, cy) in ((21, 20),):
        for yy in range(cy - 1, cy + 2):
            for xx in range(cx - 1, cx + 2):
                px[xx, yy] = hexc("c0c4c8")                                         # crank pin
    q = {}
    q["high_left"] = big.crop((0, 0, 16, 16))
    q["high_right"] = big.crop((16, 0, 32, 16))
    q["low_left"] = big.crop((0, 16, 16, 32))
    q["low_right"] = big.crop((16, 16, 32, 32))
    return q, big


# ======================================================================== 3D driving wheel
# The wheel used to be one flat 2.5px plate with the picture painted on (owner 2026-12-19: "it's flat completely").
# Now each quarter is real geometry built from the same 32x32 picture: a thick tyre with a flange on the rail side,
# a raised rim, spokes set back, a hub boss and axle cap standing proud, a crank boss and pin on the outside.
# z = 0 is the outer face (the FACING side); smaller z stands out from the loco, larger z goes in toward the frame.
WHEEL_LAYERS = (
    # name, test(d, a, dx, dy, x, y), z0, z1
    ("tyre", lambda d, a, dx, dy, x, y: 13.6 < d <= 15.6, 0.5, 4.0),
    ("flange", lambda d, a, dx, dy, x, y: 14.6 < d <= 15.6, 4.0, 5.5),
    ("rim", lambda d, a, dx, dy, x, y: 12.2 < d <= 13.6, 0.0, 3.5),
    ("spokes", lambda d, a, dx, dy, x, y: 3.2 <= d <= 12.2 and (
        is_spoke(dx, dy, d) or (5 < d < 9 and abs(math.sin(a - 0.6)) < 0.12 and dx > 0)), 1.25, 2.75),
    ("hub", lambda d, a, dx, dy, x, y: d < 3.2, -0.5, 4.5),
    ("axle", lambda d, a, dx, dy, x, y: d < 1.6, -1.5, -0.5),
    ("crank_boss", lambda d, a, dx, dy, x, y: math.hypot(x + 0.5 - 21, y + 0.5 - 20) < 2.4, -0.5, 2.0),
    ("crank_pin", lambda d, a, dx, dy, x, y: 20 <= x <= 21 and 19 <= y <= 20, -3.0, -0.5),
)


def _wheel_mask(test, qx, qy):
    """16x16 occupancy of one layer in quarter (qx, qy) of the 32x32 picture, indexed [v][u]."""
    m = [[False] * 16 for _ in range(16)]
    for v in range(16):
        for u in range(16):
            x, y = qx * 16 + u, qy * 16 + v
            dx, dy = x + 0.5 - 16, y + 0.5 - 16
            m[v][u] = test(math.hypot(dx, dy), math.atan2(dy, dx), dx, dy, x, y)
    return m


def _rects(mask):
    """Greedy cover of the True cells by rectangles (u0, v0, u1, v1), u1/v1 exclusive."""
    m = [row[:] for row in mask]
    out = []
    for v in range(16):
        u = 0
        while u < 16:
            if not m[v][u]:
                u += 1
                continue
            u1 = u
            while u1 < 16 and m[v][u1]:
                u1 += 1
            v1 = v + 1
            while v1 < 16 and all(m[v1][k] for k in range(u, u1)):
                v1 += 1
            for vv in range(v, v1):
                for k in range(u, u1):
                    m[vv][k] = False
            out.append((u, v, u1, v1))
            u = u1
    return out


def _bogie_wheel(x, y):
    return min(math.hypot(x + 0.5 - 4, y + 0.5 - 10), math.hypot(x + 0.5 - 12, y + 0.5 - 10))


BOGIE_LAYERS = (
    ("wheels", lambda x, y: _bogie_wheel(x, y) < 4.2, 0.5, 4.0),
    ("flange", lambda x, y: 3.2 < _bogie_wheel(x, y) < 4.2, 4.0, 5.0),
    ("axle_cap", lambda x, y: _bogie_wheel(x, y) < 1.2, -1.0, 0.5),
    ("frame", lambda x, y: 3 <= y <= 5, -0.5, 2.5),
    ("spring", lambda x, y: 6 <= y <= 7 and 6 <= x <= 9, -0.5, 2.0),
)


def bogie_elements(tex):
    """The bogie side as geometry: two thick small wheels with flanges and axle caps under a raised frame."""
    els = []
    for _name, test, z0, z1 in BOGIE_LAYERS:
        mask = [[test(u, v) for u in range(16)] for v in range(16)]
        for (u0, v0, u1, v1) in _rects(mask):
            els.append(el([16 - u1, 16 - v1, z0], [16 - u0, 16 - v0, z1], tex, uvmap={
                "north": [u0, v0, u1, v1], "south": [u1, v0, u0, v1],
                "east": [u0, v0, u0 + 1, v1], "west": [u1 - 1, v0, u1, v1],
                "up": [u0, v0, u1, v0 + 1], "down": [u0, v1 - 1, u1, v1]}))
    return els


def wheel_quarter_elements(qn, tex):
    qx = 0 if qn.endswith("left") else 1
    qy = 0 if qn.startswith("high") else 1
    els = []
    for _name, test, z0, z1 in WHEEL_LAYERS:
        for (u0, v0, u1, v1) in _rects(_wheel_mask(test, qx, qy)):
            # Looking at the north face the picture's u runs toward -x, so pixel column u covers x 16-u-1 .. 16-u.
            fr = [16 - u1, 16 - v1, z0]
            to = [16 - u0, 16 - v0, z1]
            uv = {
                "north": [u0, v0, u1, v1],
                "south": [u1, v0, u0, v1],
                "east": [u0, v0, u0 + 1, v1],
                "west": [u1 - 1, v0, u1, v1],
                "up": [u0, v0, u1, v0 + 1],
                "down": [u0, v1 - 1, u1, v1],
            }
            els.append(el(fr, to, tex, uvmap=uv))
    return els


# ======================================================================== models
def face_all(tex, uv=None, cull=False):
    f = {"texture": tex}
    if uv:
        f["uv"] = uv
    return f


def el(fr, to, tex, faces=("north", "south", "east", "west", "up", "down"), uvmap=None):
    out = {"from": fr, "to": to, "faces": {}}
    for f in faces:
        t = tex[f] if isinstance(tex, dict) else tex
        out["faces"][f] = {"texture": t}
        if uvmap and f in uvmap:
            out["faces"][f]["uv"] = uvmap[f]
    return out


def model(textures, elements, parent="minecraft:block/block", render=None, ao=True):
    m = {"credit": "Project Zero, generated by tools/textures/train_parts.py", "parent": parent,
         "textures": textures, "elements": elements}
    if render:
        m["render_type"] = render
    if not ao:
        m["ambientocclusion"] = False
    return m


def facing_states(name, extra=""):
    v = {}
    for f, r in (("north", 0), ("east", 90), ("south", 180), ("west", 270)):
        e = {"model": f"projectzero:block/{name}"}
        if r:
            e["y"] = r
        v[f"facing={f}" + extra] = e
    return {"variants": v}


PARTS = {}


def part(name, title, tex_files, mdl, states, item_model=None):
    PARTS[name] = (title, tex_files, mdl, states, item_model)


def build_parts():
    T = "projectzero:block/"
    # ---- full blocks
    part("coach_panel_teak", "Teak Coach Panel", {"coach_panel_teak": teak_panel()},
         {"parent": "minecraft:block/cube_all", "textures": {"all": T + "coach_panel_teak"}},
         {"variants": {"": {"model": "projectzero:block/coach_panel_teak"}}})
    part("coach_window", "Coach Window", {"coach_window": window_old()},
         {"parent": "minecraft:block/cube_all", "textures": {"all": T + "coach_window"},
          "render_type": "minecraft:translucent"},
         {"variants": {"": {"model": "projectzero:block/coach_window"}}})
    part("train_body", "Train Body Panel", {"train_body": body_white()},
         {"parent": "minecraft:block/cube_all", "textures": {"all": T + "train_body"}},
         {"variants": {"": {"model": "projectzero:block/train_body"}}})
    part("train_body_stripe", "Train Body Stripe", {"train_body_stripe": body_white(True)},
         {"parent": "minecraft:block/cube_all", "textures": {"all": T + "train_body_stripe"}},
         {"variants": {"": {"model": "projectzero:block/train_body_stripe"}}})
    part("train_window", "Train Window", {"train_window": window_modern()},
         {"parent": "minecraft:block/cube_all", "textures": {"all": T + "train_window"},
          "render_type": "minecraft:translucent"},
         {"variants": {"": {"model": "projectzero:block/train_window"}}})

    # ---- seats (FACING = the way the sitter looks; base model looks north, back at the south)
    def seat(name, title, cushion, frame, back_top, head=False):
        els = [
            el([1, 0, 2], [15, 3, 15], frame),
            el([1, 3, 1], [15, 8, 13], cushion),                         # cushion
            el([1, 3, 12], [15, back_top, 16], cushion),                 # backrest
            el([0, 3, 1], [1.5, 12, 15], frame),                         # armrests / side frames
            el([14.5, 3, 1], [16, 12, 15], frame),
        ]
        if head:
            els.append(el([3, back_top, 13], [13, back_top + 4, 16], cushion))
        return model({"particle": T + cushion[len(T):] if False else cushion, "c": cushion, "f": frame},
                     [dict(e, faces={k: {"texture": "#c" if v["texture"] == cushion else "#f"}
                                     for k, v in e["faces"].items()}) for e in els])

    part("coach_seat", "Plush Coach Seat", {"coach_seat_plush": plush(), "coach_seat_frame": wood(hexc("4a2a16"), 7)},
         seat("coach_seat", "", T + "coach_seat_plush", T + "coach_seat_frame", 24, head=True),
         facing_states("coach_seat"))
    part("train_seat", "Train Bench Seat", {"train_seat_moquette": moquette(), "train_seat_frame": plastic()},
         seat("train_seat", "", T + "train_seat_moquette", T + "train_seat_frame", 20),
         facing_states("train_seat"))

    # ---- table (FACING = from the wall into the aisle; base: wall at the south)
    part("coach_table", "Coach Table", {"coach_table_top": table_top(), "coach_table_leg": brass()},
         model({"particle": T + "coach_table_top", "t": T + "coach_table_top", "l": T + "coach_table_leg"}, [
             el([0, 11, 3], [16, 12.5, 16], "#t"),
             el([7, 0, 9], [9, 11, 11], "#l"),
             el([5, 0, 7], [11, 1, 13], "#l"),
             el([6, 9, 14], [10, 11, 16], "#l"),
         ]), facing_states("coach_table"))
    # ---- luggage rack (FACING = from the wall into the aisle; sits high on the wall)
    part("luggage_rack", "Luggage Rack", {"luggage_rack": luggage_rack()},
         model({"particle": T + "luggage_rack", "r": T + "luggage_rack"}, [
             el([0, 8, 6], [16, 9, 16], "#r"),
             el([0, 9, 6], [16, 11, 6.5], "#r", ("north", "south", "up", "down")),
             el([1, 4, 14], [2, 9, 16], "#r"),
             el([14, 4, 14], [15, 9, 16], "#r"),
         ], render="minecraft:cutout"), facing_states("luggage_rack"))
    # ---- the passengers' bell cord (FACING = from the wall into the aisle; HANDLE = a grip hangs here)
    cord = {n: model({"particle": T + "train_cord", "c": T + "train_cord"}, cord_elements(h))
            for n, h in (("train_cord", False), ("train_cord_handle", True))}
    v = {}
    for f, r in (("north", 0), ("east", 90), ("south", 180), ("west", 270)):
        for h in ("false", "true"):
            e = {"model": "projectzero:block/train_cord" + ("_handle" if h == "true" else "")}
            if r:
                e["y"] = r
            v[f"facing={f},handle={h}"] = e
    part("train_cord", "Bell Cord", {"train_cord": train_cord()}, cord, {"variants": v},
         item_model={"parent": "projectzero:block/train_cord_handle"})
    # ---- ceiling light strip (FACING only sets its length axis)
    part("train_ceiling_light", "Train Ceiling Light", {"train_ceiling_light": ceiling_light()},
         model({"particle": T + "train_ceiling_light", "l": T + "train_ceiling_light"}, [
             el([0, 14.5, 4], [16, 16, 12], "#l"),
         ], ao=False), facing_states("train_ceiling_light"))
    # ---- bogie side frame (FACING = the outer side; plate on that face)
    part("train_bogie", "Bogie", {"train_bogie": bogie()},
         model({"particle": T + "train_bogie", "b": T + "train_bogie"},
               bogie_elements("#b"),   # no loose plate under it: it read as a broken floating texture (owner playtest 2026-12-19)
               render="minecraft:cutout"), facing_states("train_bogie"))
    # ---- driving wheel 2x2 (FACING = outer side; PART = quarter in the base frame looking at the north face)
    quarters, _ = loco_wheel_quarters()
    wheel_models = {}
    for qn, im in quarters.items():
        wheel_models[f"loco_wheel_{qn}"] = model({"particle": T + f"loco_wheel_{qn}", "w": T + f"loco_wheel_{qn}"},
                                                 wheel_quarter_elements(qn, "#w"), render="minecraft:cutout")
    v = {}
    for f, r in (("north", 0), ("east", 90), ("south", 180), ("west", 270)):
        for qn in quarters:
            e = {"model": f"projectzero:block/loco_wheel_{qn}"}
            if r:
                e["y"] = r
            v[f"facing={f},part={qn}"] = e
    part("loco_wheel", "Driving Wheel", {f"loco_wheel_{k}": im for k, im in quarters.items()},
         wheel_models, {"variants": v}, item_model={"parent": "projectzero:block/loco_wheel_low_left"})
    # ---- sliding door (DoorBlock states; base model faces north, leaf spans x in the middle plane)
    door_models = {}
    for half in ("lower", "upper"):
        tex = T + ("train_door_bottom" if half == "lower" else "train_door_top")
        for hinge in ("left", "right"):
            for open_ in (False, True):
                shift = 0 if not open_ else (-13 if hinge == "left" else 13)
                door_models[f"train_sliding_door_{half}_{hinge}{'_open' if open_ else ''}"] = model(
                    {"particle": tex, "d": tex},
                    [el([0 + shift, 0, 7], [16 + shift, 16, 9], "#d")],
                    render="minecraft:cutout")
    v = {}
    for f, r in (("north", 0), ("east", 90), ("south", 180), ("west", 270)):
        for half in ("lower", "upper"):
            for hinge in ("left", "right"):
                for open_ in ("false", "true"):
                    e = {"model": f"projectzero:block/train_sliding_door_{half}_{hinge}{'_open' if open_ == 'true' else ''}"}
                    if r:
                        e["y"] = r
                    v[f"facing={f},half={half},hinge={hinge},open={open_}"] = e
    part("train_sliding_door", "Sliding Train Door", {"train_door_bottom": door(False), "train_door_top": door(True)},
         door_models, {"variants": v},
         item_model={"parent": "minecraft:item/generated", "textures": {"layer0": T + "train_door_top"}})


def write():
    build_parts()
    TEX.mkdir(parents=True, exist_ok=True)
    lang_add = {}
    for name, (title, texs, mdl, states, item_model) in PARTS.items():
        for tn, im in texs.items():
            im.save(TEX / f"{tn}.png")
        if isinstance(mdl, dict) and "parent" in mdl:
            (MODELS / f"{name}.json").write_text(json.dumps(mdl, indent=1))
            first = name
        else:
            for mn, m in mdl.items():
                (MODELS / f"{mn}.json").write_text(json.dumps(m, indent=1))
            first = next(iter(mdl))
        (STATES / f"{name}.json").write_text(json.dumps(states, indent=1))
        im_json = item_model or {"parent": f"projectzero:block/{first}"}
        (ITEM_MODELS / f"{name}.json").write_text(json.dumps(im_json, indent=1))
        loot = {"type": "minecraft:block", "pools": [{"rolls": 1, "entries": [
            {"type": "minecraft:item", "name": f"projectzero:{name}"}],
            "conditions": [{"condition": "minecraft:survives_explosion"}]}]}
        if name == "train_sliding_door":
            loot["pools"][0]["entries"][0]["conditions"] = [{
                "condition": "minecraft:block_state_property", "block": "projectzero:train_sliding_door",
                "properties": {"half": "lower"}}]
        LOOT.mkdir(parents=True, exist_ok=True)
        (LOOT / f"{name}.json").write_text(json.dumps(loot))
        lang_add[f"block.projectzero.{name}"] = title
    lang = json.loads(LANG.read_text())
    changed = False
    for k, v in lang_add.items():
        if lang.get(k) != v:
            lang[k] = v
            changed = True
    if changed:
        txt = LANG.read_text().rstrip().rstrip("}").rstrip().rstrip(",")
        for k, v in lang_add.items():
            if f'"{k}"' not in txt:
                txt += f',\n  "{k}": {json.dumps(v)}'
        LANG.write_text(txt + "\n}\n")
        json.loads(LANG.read_text())
    print(f"wrote {len(PARTS)} train parts")


def preview(path):
    tiles = []
    for name, (title, texs, *_r) in PARTS.items():
        for tn, im in texs.items():
            tiles.append((tn, im))
    _, big = loco_wheel_quarters()
    S = 8
    cols = 6
    rows = math.ceil(len(tiles) / cols)
    out = Image.new("RGBA", (cols * 16 * S + 40, rows * 16 * S + 40 + 300), (40, 44, 52, 255))
    for i, (tn, im) in enumerate(tiles):
        x = 20 + (i % cols) * 16 * S
        y = 20 + (i // cols) * 16 * S
        bg = Image.new("RGBA", (16, 16), (90, 96, 104, 255))
        bg.alpha_composite(im)
        out.paste(bg.resize((16 * S - 6, 16 * S - 6), Image.NEAREST), (x, y))
    out.paste(big.resize((256, 256), Image.NEAREST), (20, rows * 16 * S + 30), big.resize((256, 256), Image.NEAREST))
    out.save(path)


if __name__ == "__main__":
    write()
    if "--preview" in sys.argv:
        preview(sys.argv[sys.argv.index("--preview") + 1])
