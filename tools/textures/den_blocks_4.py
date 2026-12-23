"""Blocks, monster parts and data of the fifth pair of den gates (DESIGN-DOCUMENT §9g): the Hoarfrost Hold and the
Vacant Throne. Also Veyrax's two new attacks.

Usage from the repo root:  python tools/textures/den_blocks_4.py
Shares its drawing and json helpers with den_blocks.py, den_blocks_2.py and den_blocks_3.py; re-running it changes nothing else.
"""
import json
import math
import random

from den_blocks import A, D, P, add_tag, atk, box, canvas, cells, dump, field, icon, model, put, ramp, recipe, save
from den_blocks_2 import TURN, ashlar, facing, held, spun
from den_blocks_3 import clamp, cross, dots, fill, ref


# ---------------------------------------------------------------- the Hoarfrost Hold

def rime_stone():
    """Grey-blue rock split by frost: flat plates between cracks, and snow caught on the upper lip of each plate."""
    im, at, n = canvas(), cells(101, 7), field(102, 4)
    pal, r = ramp((112, 132, 156), lo=0.55, hi=1.25), random.Random(5)
    tone = [r.choice((1, 2, 2, 3)) for _ in range(7)]
    for y in range(16):
        for x in range(16):
            i, d1, d2 = at(x, y)
            above = at(x, y - 1)[0]
            c = pal[clamp(tone[i] + (1 if n(x, y) > 0.7 else -1 if n(x, y) < 0.2 else 0))]
            if d2 - d1 < 0.8: c = pal[0]
            elif above != i or at(x, y - 1)[2] - at(x, y - 1)[1] < 0.8: c = (232, 242, 250) if (x * 7 + y) % 4 else (188, 212, 234)
            put(im, x, y, c)
    save("rime_stone", im)


def hoar_bark():
    """The wall of the hold: living birch grown shoulder to shoulder, white bark with dark eyes, blue ice in the furrows."""
    im, n = canvas(), field(105, 4)
    pal = ramp((206, 212, 218), lo=0.6, hi=1.15)
    prof = (0, 2, 3, 4, 4, 3, 2, 1)
    for y in range(16):
        for x in range(16):
            lx = (x + (1 if (y // 5) % 2 else 0)) % 8
            c = pal[clamp(prof[lx] + (-1 if n(x, y) < 0.25 else 0))]
            if lx == 0: c = (96, 152, 204) if (y + x) % 5 else (170, 214, 244)
            put(im, x, y, c)
    for x, y, w in ((2, 2, 3), (11, 4, 4), (4, 9, 2), (10, 12, 3), (3, 13, 3), (12, 8, 2)):
        for k in range(w): put(im, x + k, y, (52, 54, 66))
        put(im, x + w // 2, y + 1, (88, 88, 100))
    save("hoar_bark", im)


def rime_tile():
    """Slabs of old ice laid as a floor, a star of frost grown in the middle of each."""
    im, n = canvas(), field(109, 4)
    pal = ramp((142, 178, 210), lo=0.65, hi=1.25)
    def c(x, y):
        dx, dy = x - 7.5, y - 7.5
        d, a = math.hypot(dx, dy), math.atan2(dy, dx)
        if x in (0, 15) or y in (0, 15): return pal[0] if x == 15 or y == 15 else pal[3]
        arm = abs(math.sin(a * 3)) * d
        if arm < 0.75 and d < 6.6: return (240, 248, 255)
        if 3.4 < d < 4.4 and abs(math.sin(a * 3)) < 0.62: return (206, 228, 246)
        return pal[clamp(2 + (1 if n(x, y) > 0.62 else -1 if n(x, y) < 0.3 else 0))]
    fill(im, c)
    save("rime_tile", im)


def aurora_ice():
    """A block of clear ice with a piece of the northern lights shut inside: hanging folds of green going to violet."""
    im, n = canvas(), field(113, 8)
    def c(x, y):
        fold = 3.2 * math.sin(x * math.pi / 8) + 1.6 * math.sin(x * math.pi / 4 + 1)
        t = (y - 4 - fold) / 9
        if x in (0, 15) and y % 5 != 2 or y in (0, 15) and x % 6 != 3: return (150, 198, 226)
        if t < 0: return (54, 92, 142) if n(x, y) < 0.6 else (72, 118, 166)
        if t < 0.12: return (232, 255, 240)
        k = (x + int(fold)) % 3 == 0
        g, v = (112, 244, 188), (132, 96, 214)
        m = tuple(int(g[i] + (v[i] - g[i]) * min(1, t * 1.15)) for i in range(3))
        return tuple(min(255, q + 34) for q in m) if k else m
    fill(im, c)
    save("aurora_ice", im)


def thaw_brazier():
    """Antler and black iron for the bowl, and its two hearts: cold ash, or a fire with a white middle."""
    im, n = canvas(), field(117, 4)
    pal, bone = ramp((62, 64, 78)), ramp((204, 192, 168), lo=0.6)
    fill(im, lambda x, y: bone[clamp((x % 8) // 2 + (1 if n(x, y) > 0.6 else 0))] if y >= 8 else pal[clamp(2 + (1 if y in (0, 4) else -1 if y in (3, 7) else 0) + (1 if (x + y) % 7 == 0 else 0))])
    save("thaw_brazier", im)
    ash = canvas()
    fill(ash, lambda x, y: (206, 220, 232) if n(x, y) > 0.68 else (74, 70, 78) if n(x, y) < 0.35 else (112, 110, 120))
    dots(ash, (40, 34, 40), ((3, 4), (4, 4), (9, 11), (10, 11), (11, 10), (12, 5), (6, 8)))
    save("thaw_brazier_ash", ash)
    fire, f2 = canvas(), field(119, 4)
    def flame(x, y):
        h = 3 + 9 * abs(math.sin(x * 0.62 + 0.5)) * (0.65 + 0.35 * math.sin(x * 1.7)) - abs(x - 7.5) * 0.45
        up = 15 - y
        if up > h + 1.5: return None
        k = up / max(1.0, h + 1.5)
        return (255, 250, 214) if k < 0.3 else (255, 206, 92) if k < 0.58 else (250, 138, 40) if k < 0.84 else (206, 70, 30)
    fill(fire, flame)
    save("thaw_brazier_fire", fire)
    em = canvas()
    fill(em, lambda x, y: (255, 224, 128) if f2(x, y) > 0.62 else (246, 128, 34) if f2(x, y) > 0.34 else (132, 40, 24))
    save("thaw_brazier_embers", em)


def icicle_fringe():
    """A row of icicles of every length, each lit down its left side."""
    im, r = canvas(), random.Random(23)
    x = 0
    for w, ln in ((3, 11), (2, 6), (4, 15), (2, 8), (3, 12), (2, 5)):
        for y in range(ln):
            t = y / ln
            half = max(0.5, w * (1 - t) / 2)
            for k in range(w):
                if abs(k - (w - 1) / 2) > half: continue
                c = (240, 250, 255) if k == 0 or w - k == 1 and y < 2 else (164, 208, 238) if k < w - 1 else (104, 158, 206)
                put(im, x + k, y, c, 235)
        put(im, x + w // 2, ln, (226, 244, 255), 200)
        x += w
    for x in range(16): put(im, x, 0, (236, 246, 252) if r.random() < 0.7 else (190, 214, 234))
    save("icicle_fringe", im)


def frost_fern():
    """A fern of frost standing up from the floor: curled fronds with leaflets on both sides."""
    im = canvas()
    for bx, lean, ln in ((8, -0.42, 11), (8, 0.36, 12), (8, 0.02, 14), (7, -0.9, 7), (9, 0.85, 7)):
        for k in range(ln):
            t = k / ln
            x, y = bx + lean * k + (2.2 * lean * t * t * 2), 15 - k + (t ** 3) * 2
            put(im, round(x), round(y), (120, 176, 214) if t < 0.4 else (184, 222, 242))
            if k % 2 and 0.15 < t < 0.95:
                for s in (-1, 1):
                    for j in range(1, 1 + max(1, int(3 * (1 - t)))): put(im, round(x + s * j), round(y - j * 0.5), (232, 246, 254) if j == 1 else (150, 200, 230))
    save("frost_fern", im)


# ---------------------------------------------------------------- the Vacant Throne

def vigil_stone():
    """Tall dressed blocks, near black, a thread of tarnished brass run into the joints."""
    im = canvas()
    ashlar(im, ramp((74, 66, 78), lo=0.5, hi=1.4), 131, [(0, 6, (5,)), (7, 15, (12,))])
    for x in range(16):
        if x % 7 != 3: put(im, x, 6, (142, 108, 56) if x % 3 else (188, 150, 84))
    for y in range(16):
        x = 5 if y < 6 else 12 if y > 6 else None
        if x is not None and y % 5: put(im, x, y, (112, 84, 46))
    save("vigil_stone", im)


def oath_tile():
    """Black and oxblood floor laid in kites, a brass stud where they meet."""
    im, n = canvas(), field(137, 4)
    dark, red = ramp((58, 54, 64), lo=0.6), ramp((112, 38, 40), lo=0.6, hi=1.3)
    def c(x, y):
        a, b = x + y, x - y
        pal = dark if (a < 15) == (b < 0) else red
        k = 2 + (1 if n(x, y) > 0.64 else -1 if n(x, y) < 0.28 else 0)
        if a in (15, 16) or b in (0, -1): k = 0
        if x == 0 or y == 0: k = min(4, k + 1)
        return pal[clamp(k)]
    fill(im, c)
    dots(im, (142, 108, 56), [(7, 6), (8, 6), (6, 7), (9, 7), (6, 8), (9, 8), (7, 9), (8, 9)])
    dots(im, (206, 164, 88), [(7, 7), (8, 8)])
    save("oath_tile", im)


def vigil_lamp():
    """A votive niche: three candles burnt to different heights behind a brass grille."""
    im = canvas()
    fill(im, lambda x, y: (150, 112, 56) if x in (0, 15) or y in (0, 15) else (92, 66, 40) if x in (1, 14) or y in (1, 14) else (70, 24, 26) if y > 8 else (112, 44, 30))
    for cx, top in ((4, 8), (8, 5), (12, 9)):
        for y in range(top, 14):
            for k in (-1, 0, 1): put(im, cx + k, y, (250, 232, 196) if k < 1 else (206, 176, 136))
        for dx, dy, col in ((0, -1, (255, 255, 230)), (0, -2, (255, 226, 130)), (0, -3, (255, 170, 62)), (-1, -1, (255, 190, 80)), (1, -1, (255, 190, 80)), (-1, -2, (206, 96, 40)), (1, -2, (206, 96, 40))): put(im, cx + dx, top + dy, col)
    for y in range(2, 14):
        for x in (6, 10):
            if y % 3: put(im, x, y, (176, 134, 70))
    save("vigil_lamp", im)


def torn_standard():
    """Oxblood cloth with an empty chair stitched on it, the hem gone to ribbons."""
    im, n, r = canvas(), field(141, 4), random.Random(8)
    pal = ramp((128, 34, 40), lo=0.55, hi=1.3)
    hem = [r.choice((9, 11, 12, 13, 14, 15)) for _ in range(16)]
    for y in range(16):
        for x in range(16):
            if y > hem[x]: continue
            fold = (3, 4, 3, 2, 1, 2)[x % 6]
            c = pal[clamp(fold + (-1 if n(x, y) < 0.3 else 0))]
            if y < 2: c = (196, 154, 82) if y == 0 else (128, 96, 52)
            put(im, x, y, c)
    gold = (222, 182, 104)
    dots(im, gold, [(5, y) for y in range(3, 11)] + [(10, y) for y in range(7, 11)] + [(x, 7) for x in range(5, 11)] + [(4, 3), (6, 3), (5, 2)])
    save("torn_standard", im)


def empty_armor():
    """Old plate for the stand: blued steel with rivets, a row of mail, and the oxblood of the lining."""
    im, n = canvas(), field(145, 4)
    pal, red = ramp((94, 96, 112), lo=0.5, hi=1.5), ramp((104, 32, 36))
    def c(x, y):
        if y >= 12: return red[clamp(1 + (x % 4))]
        if y >= 9: return pal[(0, 3, 1, 2)[(x + (y % 2) * 2) % 4]]
        k = 4 - abs(x - 5) // 2 if x < 12 else 1
        if y in (0, 4): k = 4
        if y in (3, 8): k = 0
        return pal[clamp(k + (-1 if n(x, y) < 0.28 else 0))]
    fill(im, c)
    dots(im, (206, 164, 88), ((1, 1), (14, 1), (1, 5), (14, 5), (7, 6), (8, 6)))
    save("empty_armor", im)


def vacant_throne():
    """The seat: black stone cut with a sunburst above, a worn red cushion below."""
    im, n = canvas(), field(149, 4)
    pal, red = ramp((62, 56, 68), lo=0.5, hi=1.5), ramp((140, 36, 42), lo=0.55, hi=1.3)
    def c(x, y):
        if y >= 11:
            return red[clamp(2 + (1 if y == 11 else -1 if y == 15 else 0) + (1 if n(x, y) > 0.7 else 0) - (1 if x % 5 == 0 and y % 4 == 1 else 0))]
        a, d = math.degrees(math.atan2(10.5 - y, x - 7.5)) % 360, math.hypot(x - 7.5, 10.5 - y)
        if d < 2.4: return (232, 192, 110)
        if d < 9 and int(a / 12) % 2 == 0: return (176, 134, 70) if d < 6 else (122, 92, 52)
        return pal[clamp(1 + (1 if n(x, y) > 0.55 else 0))]
    fill(im, c)
    save("vacant_throne", im)


def oath_sword():
    """The planted sword: fullered steel, brass guard, wound grip. The lit one has its oath burning in the fuller."""
    for name, hot in (("oath_sword", False), ("oath_sword_lit", True)):
        im = canvas()
        steel = ramp((150, 156, 172), lo=0.5, hi=1.35)
        def c(x, y):
            if x < 6:                                                             # blade, 6 wide
                k = (3, 4, 1, 1, 3, 2)[x]
                if x in (2, 3) and hot: return (255, 214, 140) if (y * 5 + x) % 7 else (255, 120, 70)
                return steel[clamp(k - (1 if (x * 3 + y * 5) % 11 == 0 else 0))]
            if y < 6: return (232, 196, 118) if y == 0 or x == 6 else (178, 134, 70) if (x + y) % 4 else (116, 82, 44)
            return (126, 40, 42) if (x + y) % 4 < 2 else (72, 24, 30)
        fill(im, c)
        save(name, im)


def parts():
    icon("rime_arrowhead", lambda x, y: (y < 11 and abs(x - 7.5) < 0.6 + y * 0.42 and y > 0) or (11 <= y <= 12 and 1.4 < abs(x - 7.5) < 5 - (y - 11)) or (11 <= y <= 14 and abs(x - 7.5) < 1.2), (150, 200, 232),
         lambda im, s: [put(im, x, y, (240, 252, 255)) for x, y in ((7, 2), (7, 3), (7, 4), (7, 5), (6, 7), (6, 8), (7, 6), (5, 10))])
    icon("hoar_crown", lambda x, y: (2 <= x <= 13 and 10 <= y <= 13) or any(abs(x - (c + (10 - y) * l)) < 0.95 and t <= y < 10 for c, l, t in ((3, -0.18, 3), (12, 0.18, 3), (6, 0.0, 1), (9.4, 0.0, 4))) or (y in (5, 6) and x in (4, 11)) or (y == 4 and x in (7, 8)), (212, 214, 214),
         lambda im, s: [put(im, x, y, (112, 206, 250)) for x, y in ((4, 11), (4, 12), (7, 11), (8, 11), (7, 12), (8, 12), (11, 11), (11, 12), (6, 2), (3, 4), (12, 4))])
    icon("hollow_signet", lambda x, y: 2.6 < math.hypot(x - 7.5, y - 9.5) < 5.2 or (4 <= x <= 11 and 1 <= y <= 5), (150, 122, 76),
         lambda im, s: ([put(im, x, y, (72, 34, 40)) for x in range(5, 11) for y in range(2, 5)], [put(im, x, y, (226, 226, 236)) for x, y in ((6, 2), (6, 3), (6, 4), (7, 3), (8, 3), (9, 3), (9, 4))]))
    icon("crimson_crest", lambda x, y: any(abs(math.hypot(x - cx, y - 15) - r) < 0.95 and y < 13 and x > lo for cx, r, lo in ((15, 12.6, 2), (15.5, 10.4, 4), (16, 8.2, 6), (16.5, 6, 8))) or (9 <= x <= 13 and 12 <= y <= 14), (152, 34, 42),
         lambda im, s: ([put(im, x, y, (236, 150, 92)) for x, y in ((3, 9), (4, 7), (6, 5), (6, 10), (8, 7), (8, 11), (10, 9))], [put(im, x, y, (206, 164, 88)) for x in range(9, 14) for y in (12, 14)]))


# ---------------------------------------------------------------- models

CUBES = {"rime_stone": "Rime Stone", "hoar_bark": "Hoar Bark", "rime_tile": "Rime Tile", "aurora_ice": "Aurora Ice",
         "vigil_stone": "Vigil Stone", "oath_tile": "Oath Tile", "vigil_lamp": "Vigil Lamp"}
SHAPED = {"thaw_brazier": "Thaw Brazier", "icicle_fringe": "Icicle Fringe", "frost_fern": "Frost Fern",
          "torn_standard": "Torn Standard", "empty_armor": "Empty Armor", "vacant_throne": "Vacant Throne", "oath_sword": "Oath Sword"}


def models():
    for n in CUBES:
        dump(A / f"models/block/{n}.json", {"parent": "minecraft:block/cube_all", "textures": {"all": f"{P}block/{n}"}})
        spun(n, (0, 90, 180, 270) if n == "oath_tile" else (0,))
        held(n)
    # ---- the Hoarfrost Hold
    iron, bone = [0, 0, 16, 8], [0, 8, 8, 16]
    legs = [box((x, 0, z), (x + 2, 7, z + 2), "#t", uv=bone) for x in (3, 11) for z in (3, 11)]
    horns = [box((x, 8, 7), (x + 1.4, 17, 8.6), "#t", uv=bone, rot=[[8, 8, 8], "z", a]) for x, a in ((0.4, 22.5), (14.2, -22.5))] + [box((7, 8, z), (8.6, 17, z + 1.4), "#t", uv=bone, rot=[[8, 8, 8], "x", a]) for z, a in ((0.4, -22.5), (14.2, 22.5))]
    bowl = [box((2, 6, 2), (14, 8, 14), "#t", uv=iron), box((1, 8, 1), (15, 12, 3), "#t", uv=iron), box((1, 8, 13), (15, 12, 15), "#t", uv=iron), box((1, 8, 3), (3, 12, 13), "#t", uv=iron), box((13, 8, 3), (15, 12, 13), "#t", uv=iron)]
    model("thaw_brazier", {"t": "thaw_brazier", "a": "thaw_brazier_ash", "particle": "thaw_brazier"}, legs + horns + bowl + [box((3, 8, 3), (13, 10, 13), "#a", "u", [3, 3, 13, 13])], "minecraft:cutout")
    fire = [box((2, 10, 8), (14, 22, 8), "#f", "ns", [0, 0, 16, 16], [[8, 8, 8], "y", 45], False, 15), box((8, 10, 2), (8, 22, 14), "#f", "ew", [0, 0, 16, 16], [[8, 8, 8], "y", 45], False, 15)]
    model("thaw_brazier_lit", {"t": "thaw_brazier", "a": "thaw_brazier_embers", "f": "thaw_brazier_fire", "particle": "thaw_brazier"}, legs + horns + bowl + [box((3, 8, 3), (13, 11, 13), "#a", "u", [3, 3, 13, 13], light=15)] + fire, "minecraft:cutout")
    dump(A / "blockstates/thaw_brazier.json", {"variants": {f"lit={l},spent={s}": ref("thaw_brazier_lit" if l == "true" else "thaw_brazier") for l in ("true", "false") for s in ("true", "false")}})
    held("thaw_brazier", "thaw_brazier_lit")
    cross("icicle_fringe"); cross("frost_fern")
    # ---- the Vacant Throne
    model("torn_standard", {"t": "torn_standard", "p": "vigil_stone", "particle": "torn_standard"}, [
        box((-1, 14.4, 7.3), (17, 15.6, 8.7), "#t", uv=[0, 0, 16, 1]), box((7.4, 15.6, 7.4), (8.6, 16, 8.6), "#t", uv=[0, 0, 2, 1]),
        box((0, -14, 7.8), (16, 14.6, 8.2), "#t", "ns", [0, 0, 16, 16])], "minecraft:cutout")
    facing("torn_standard"); held("torn_standard")
    plate, mail, lining = [0, 0, 12, 9], [0, 9, 16, 12], [0, 12, 16, 16]
    model("empty_armor", {"t": "empty_armor", "w": "vigil_stone", "particle": "empty_armor"}, [
        box((3, 0, 3), (13, 2, 13), "#w", uv=[0, 0, 10, 10]), box((7.2, 2, 7.2), (8.8, 11, 8.8), "#w", uv=[0, 0, 2, 9]),
        box((4.6, 2, 6.4), (7.2, 11, 9.6), "#t", uv=plate), box((8.8, 2, 6.4), (11.4, 11, 9.6), "#t", uv=plate), box((4.2, 5.5, 6), (7.4, 7.5, 10), "#t", uv=plate), box((8.6, 5.5, 6), (11.8, 7.5, 10), "#t", uv=plate),
        box((4.4, 11, 6), (11.6, 13, 10), "#t", uv=mail), box((3.8, 13, 5.4), (12.2, 21, 10.6), "#t", uv=plate), box((1.2, 18, 5.8), (4.4, 22, 10.2), "#t", uv=plate), box((11.6, 18, 5.8), (14.8, 22, 10.2), "#t", uv=plate),
        box((1.7, 11, 6.6), (3.7, 18, 9.4), "#t", uv=plate), box((12.3, 11, 6.6), (14.3, 18, 9.4), "#t", uv=plate),
        box((5.8, 22, 5.8), (10.2, 27.4, 10.2), "#t", uv=plate), box((6.4, 24, 5.5), (9.6, 24.8, 5.8), "#t", "n", [0, 3, 4, 4]), box((7.6, 27.4, 6), (8.4, 29.6, 11.4), "#t", uv=lining),
        box((4.4, 3, 10.6), (11.6, 21, 11.2), "#t", uv=lining)])
    facing("empty_armor"); held("empty_armor")
    stone, sun, seat = [0, 0, 16, 3], [0, 0, 16, 11], [0, 11, 16, 16]
    model("vacant_throne", {"t": "vacant_throne", "s": "vigil_stone", "particle": "vigil_stone"}, [
        box((-4, 0, -1), (20, 4, 16), "#s", uv=[0, 0, 16, 7]), box((-1, 4, 2), (17, 9, 14), "#s", uv=[0, 7, 16, 15]), box((1, 9, 2), (15, 11, 12), "#t", uv=seat),
        box((-4, 4, 1), (-1, 15, 14), "#s", uv=[0, 0, 11, 11]), box((17, 4, 1), (20, 15, 14), "#s", uv=[0, 0, 11, 11]), box((-4.6, 15, 0), (-0.4, 17, 14), "#t", uv=stone), box((16.4, 15, 0), (20.6, 17, 14), "#t", uv=stone),
        box((-3, 9, 12), (19, 30, 16), "#s", uv=[0, 0, 16, 16]), box((0, 12, 11.6), (16, 28, 12), "#t", "n", sun), box((1, 11, 11.4), (15, 14, 12), "#t", "nu", seat),
        box((-4.4, 9, 11.4), (-1.6, 32, 16), "#s", uv=[0, 0, 3, 16]), box((17.6, 9, 11.4), (20.4, 32, 16), "#s", uv=[0, 0, 3, 16]), box((4, 30, 12.4), (12, 32, 15.6), "#t", uv=stone)])
    facing("vacant_throne")
    dump(A / "models/item/vacant_throne.json", {"parent": f"{P}block/vacant_throne", "display": {
        "gui": {"rotation": [30, 225, 0], "translation": [0, -2, 0], "scale": [0.4, 0.4, 0.4]}, "fixed": {"rotation": [0, 180, 0], "scale": [0.4, 0.4, 0.4]}, "ground": {"translation": [0, 2, 0], "scale": [0.2, 0.2, 0.2]},
        "thirdperson_righthand": {"rotation": [75, 45, 0], "translation": [0, 2, 0], "scale": [0.26, 0.26, 0.26]}, "firstperson_righthand": {"rotation": [0, 45, 0], "scale": [0.26, 0.26, 0.26]}}})
    for n in ("oath_sword", "oath_sword_lit"):
        g = 12 if n.endswith("lit") else None
        model(n, {"t": n, "s": "vigil_stone", "particle": "vigil_stone"}, [
            box((3, 0, 3), (13, 3, 13), "#s", uv=[0, 0, 10, 10]), box((5, 3, 5), (11, 4.5, 11), "#s", uv=[0, 7, 6, 13]),
            box((6.2, 4, 7.5), (9.8, 19, 8.5), "#t", uv=[0, 0, 6, 16], light=g), box((3.4, 19, 7), (12.6, 20.8, 9), "#t", uv=[6, 0, 16, 3]), box((2.8, 18.4, 7.2), (4, 20.2, 8.8), "#t", uv=[6, 0, 8, 3]), box((12, 18.4, 7.2), (13.2, 20.2, 8.8), "#t", uv=[6, 0, 8, 3]),
            box((7.3, 20.8, 7.4), (8.7, 25.4, 8.6), "#t", uv=[7, 7, 10, 15]), box((6.9, 25.4, 6.9), (9.1, 27.4, 9.1), "#t", uv=[6, 0, 10, 4])])
    dump(A / "blockstates/oath_sword.json", {"variants": {f"facing={f},lit={l}": ref("oath_sword_lit" if l == "true" else "oath_sword", y) for f, y in TURN.items() for l in ("true", "false")}})
    held("oath_sword", "oath_sword_lit")


# ---------------------------------------------------------------- data

PARTS = {
    "rime_arrowhead": ("Rime Arrowhead", "Dropped by the Hoarkin and Snowmaws"),
    "hoar_crown": ("Hoar Crown", "Dropped by Hravane, the First Frost"),
    "hollow_signet": ("Hollow Signet", "Dropped by Oath and Pennant Hollows"),
    "crimson_crest": ("Crimson Crest", "Dropped by Caldrith, the Crimson Vigil"),
}
MOBS = {   # id: (name, kind, weak, resist)
    "hoarkin_archer": ("Hoarkin Bowhand", "beast", ["sun", "slash"], ["frost", "blight"]),
    "hoarkin_blade": ("Hoarkin Knife", "beast", ["sun", "blunt"], ["frost", "blight"]),
    "snowmaw": ("Snowmaw", "beast", ["sun", "pierce"], ["frost", "blunt"]),
    "hravane": ("Hravane, the First Frost", "beast", ["sun", "slash"], ["frost", "blight", "pierce"]),
    "oath_hollow": ("Oath Hollow", "undead", ["sun", "blunt"], ["slash", "blight"]),
    "pennant_hollow": ("Pennant Hollow", "undead", ["sun", "blunt"], ["pierce", "blight"]),
    "caldrith": ("Caldrith, the Crimson Vigil", "undead", ["storm", "blunt"], ["slash", "blight"]),
}
LINES = {
    "message.projectzero.hravane.phase_two": "Hravane breaks open, and the storm comes in. Every fire in the hold goes out.",
    "message.projectzero.caldrith.phase_two": "Caldrith drops the guard. The vigil is over, one way or the other.",
    "message.projectzero.caldrith.salute": "Caldrith salutes. Nobody else will interfere.",
    "message.projectzero.cold.building": "The cold is getting into you. Find a brazier and light it.",
    "message.projectzero.thaw.lit": "The brazier catches. It will not burn for long.",
    "message.projectzero.thaw.spent": "Only wet ash. It needs a while to dry.",
    "message.projectzero.oath.broken": "The oath is broken. They all draw.",
    "message.projectzero.oath.renewed": "You take the hilt, and they step back. One at a time again.",
    "message.projectzero.oath.spent": "The sword has gone cold. The oath must hold on its own for now.",
    "tooltip.projectzero.thaw_brazier": "Light it by hand. Keeps the cold of the Hoarfrost Hold away for a while.",
    "tooltip.projectzero.oath_sword": "Take the hilt and the hollow knights go back to fighting one at a time.",
    "tooltip.projectzero.vacant_throne": "Nobody is coming.",
}
DROPS = (("hoarkin_archer", "rime_arrowhead", 0, 2), ("hoarkin_blade", "rime_arrowhead", 0, 2), ("snowmaw", "rime_arrowhead", 1, 3), ("hravane", "hoar_crown", 1, 2),
         ("oath_hollow", "hollow_signet", 0, 2), ("pennant_hollow", "hollow_signet", 0, 2), ("caldrith", "crimson_crest", 1, 2))


def attacks():
    bow = ("minecraft:item.crossbow.loading_start", "minecraft:item.crossbow.loading_end", "minecraft:entity.arrow.shoot")
    ice = ("minecraft:block.glass.step", "minecraft:block.amethyst_block.chime", "minecraft:entity.player.attack.sweep")
    bear = ("minecraft:entity.polar_bear.warning", "minecraft:entity.polar_bear.step", "minecraft:entity.evoker_fangs.attack")
    stomp = ("minecraft:entity.polar_bear.warning", "minecraft:block.snow.break", "minecraft:entity.generic.explode")
    winter = ("minecraft:entity.breeze.inhale", "minecraft:block.amethyst_block.resonate", "minecraft:entity.player.hurt_freeze")
    horn = ("minecraft:entity.breeze.inhale", "minecraft:block.bell.resonate", "minecraft:entity.evoker.cast_spell")
    steel = ("minecraft:item.armor.equip_chain", "minecraft:item.armor.equip_iron", "minecraft:entity.player.attack.sweep")
    heavy = ("minecraft:item.armor.equip_netherite", "minecraft:block.anvil.land", "minecraft:entity.generic.explode")
    vow = ("minecraft:item.armor.equip_netherite", "minecraft:item.trident.return", "minecraft:entity.player.attack.sweep")
    ant = ("minecraft:entity.ravager.ambient", "minecraft:entity.spider.step", "minecraft:entity.generic.eat")
    screech = ("minecraft:entity.phantom.ambient", "minecraft:entity.evoker.prepare_summon", "minecraft:entity.warden.sonic_boom")
    # ---- the Hoarfrost Hold
    atk("hoarkin_archer", "rime_arrow", 16, 6, 2, 5, 16, 1.5, 40, 0.0, 0, 0.0, (4, 22), 40, 34, sounds=bow)
    atk("hoarkin_archer", "split_draw", 20, 7, 2, 7, 22, 1.5, 40, 0.0, 0, 0.0, (3, 14), 20, 120, sounds=bow)
    atk("hoarkin_archer", "bow_shove", 9, 5, 3, 5, 16, 2.4, 110, 0.7, 8, 0.9, (0, 2.6), 50, 40, sounds=ice)
    atk("hoarkin_blade", "twin_cut", 8, 5, 3, 3, 9, 2.3, 110, 0.8, 6, 0.2, (0, 2.6), 40, 26, lunge=0.55, chain="twin_return", sounds=ice)
    atk("hoarkin_blade", "twin_return", 6, 4, 3, 5, 16, 2.4, 130, 0.95, 8, 0.4, (0, 3), 0, 30, lunge=0.4, sounds=ice)
    atk("hoarkin_blade", "snow_step", 12, 8, 4, 5, 20, 2.4, 110, 1.15, 10, 0.4, (3, 11), 32, 80, lunge=1.1, sounds=ice)
    atk("snowmaw", "maul", 13, 6, 3, 5, 12, 3.2, 110, 1.0, 14, 0.7, (0, 3.4), 40, 32, lunge=0.35, chain="maul_back", sounds=bear)
    atk("snowmaw", "maul_back", 9, 5, 3, 7, 22, 3.2, 120, 1.15, 16, 0.9, (0, 3.6), 0, 40, lunge=0.3, sounds=bear)
    atk("snowmaw", "drift_charge", 18, 8, 9, 7, 30, 2.8, 90, 1.3, 24, 1.5, (5, 16), 28, 130, parry=False, lunge=1.35, sounds=stomp)
    atk("snowmaw", "ice_break", 18, 7, 3, 9, 26, 4.4, 360, 1.2, 20, 0.8, (0, 4), 22, 110, parry=False, ground=True, sounds=stomp)
    atk("hravane", "branch_sweep", 14, 7, 3, 6, 14, 5.6, 170, 1.0, 16, 0.8, (0, 5.8), 36, 32, chain="branch_thrust", sounds=ice)
    atk("hravane", "branch_thrust", 11, 6, 3, 8, 24, 7.0, 46, 1.25, 20, 0.8, (0, 7.2), 12, 44, lunge=0.6, sounds=ice)
    atk("hravane", "frost_lances", 17, 7, 2, 8, 22, 1.5, 40, 0.0, 0, 0.0, (5, 28), 34, 80, sounds=winter)
    atk("hravane", "glacier_line", 18, 8, 3, 9, 24, 1.5, 40, 0.0, 0, 0.0, (4, 26), 30, 110, parry=False, sounds=winter)
    atk("hravane", "white_step", 14, 10, 3, 8, 24, 5.4, 150, 1.2, 18, 0.7, (6, 24), 30, 130, sounds=winter)
    atk("hravane", "permafrost", 22, 8, 3, 10, 30, 1.5, 40, 0.0, 0, 0.0, (0, 9), 26, 170, parry=False, sounds=winter)
    atk("hravane", "call_the_hunt", 22, 8, 4, 10, 24, 1.0, 20, 0.0, 0, 0.0, (0, 30), 18, 420, parry=False, sounds=horn)
    atk("hravane", "whiteout", 26, 9, 4, 12, 34, 1.0, 20, 0.0, 0, 0.0, (0, 30), 28, 340, parry=False, phase=2, sounds=winter)
    # ---- the Vacant Throne
    atk("oath_hollow", "oath_cut", 11, 6, 3, 4, 12, 2.9, 120, 1.0, 11, 0.4, (0, 3.1), 40, 30, lunge=0.45, chain="oath_return", sounds=steel)
    atk("oath_hollow", "oath_return", 9, 5, 3, 6, 20, 2.9, 130, 1.1, 13, 0.6, (0, 3.2), 0, 40, lunge=0.35, sounds=steel)
    atk("oath_hollow", "shield_shove", 12, 6, 4, 6, 20, 2.3, 100, 0.8, 22, 1.4, (0, 2.8), 24, 90, lunge=0.7, sounds=steel)
    atk("pennant_hollow", "lance_thrust", 12, 6, 3, 5, 18, 4.4, 40, 1.1, 13, 0.6, (0, 4.6), 40, 32, lunge=0.4, sounds=steel)
    atk("pennant_hollow", "low_sweep", 14, 6, 3, 6, 20, 3.9, 180, 0.95, 14, 0.8, (0, 3.6), 26, 60, ground=True, sounds=steel)
    atk("pennant_hollow", "riders_charge", 18, 8, 9, 7, 28, 3.2, 60, 1.35, 22, 1.3, (5, 16), 30, 120, parry=False, lunge=1.4, sounds=heavy)
    atk("caldrith", "sworn_cut", 12, 6, 3, 4, 10, 4.8, 130, 0.95, 14, 0.5, (0, 5), 38, 28, lunge=0.6, chain="sworn_return", sounds=vow)
    atk("caldrith", "sworn_return", 9, 5, 3, 4, 10, 4.8, 150, 1.0, 14, 0.5, (0, 6), 0, 30, lunge=0.55, chain="sworn_fall", sounds=vow)
    atk("caldrith", "sworn_fall", 13, 7, 3, 9, 28, 5.2, 60, 1.45, 26, 0.9, (0, 7), 0, 44, lunge=0.5, sounds=heavy)
    atk("caldrith", "crescent_dash", 15, 8, 6, 8, 24, 4.4, 150, 1.2, 18, 0.7, (5, 18), 34, 90, lunge=1.7, sounds=vow)
    atk("caldrith", "closed_guard", 12, 6, 34, 4, 12, 1.0, 20, 0.0, 0, 0.0, (0, 7), 26, 170, parry=False, sounds=steel)
    atk("caldrith", "riposte", 4, 3, 3, 7, 20, 5.6, 80, 1.5, 28, 1.0, (0, 40), 0, 20, parry=False, lunge=1.1, sounds=vow)
    atk("caldrith", "planted_vow", 20, 8, 3, 12, 32, 1.5, 40, 0.0, 0, 0.0, (0, 14), 26, 150, parry=False, sounds=heavy)
    atk("caldrith", "red_storm", 18, 7, 5, 2, 3, 4.6, 140, 0.95, 14, 0.4, (4, 26), 34, 260, phase=2, lunge=1.8, chain="red_storm_2", sounds=vow)
    atk("caldrith", "red_storm_2", 5, 4, 5, 2, 3, 4.6, 140, 0.95, 14, 0.4, (0, 40), 0, 20, phase=2, lunge=1.8, chain="red_storm_3", sounds=vow)
    atk("caldrith", "red_storm_3", 5, 4, 5, 2, 4, 4.6, 140, 0.95, 14, 0.4, (0, 40), 0, 20, phase=2, lunge=1.8, chain="red_storm_4", sounds=vow)
    atk("caldrith", "red_storm_4", 12, 7, 4, 12, 40, 5.4, 70, 1.5, 28, 1.0, (0, 40), 0, 20, phase=2, lunge=1.2, sounds=heavy)
    # ---- Veyrax, Heir of Amber: eats its own to heal, and screams the nest awake
    atk("veyrax", "devour", 24, 8, 4, 14, 26, 1.0, 20, 0.0, 0, 0.0, (0, 30), 40, 300, parry=False, sounds=ant)
    atk("veyrax", "royal_screech", 20, 8, 3, 12, 26, 1.5, 40, 0.0, 0, 0.0, (0, 14), 24, 360, parry=False, sounds=screech)


def data():
    lf = A / "lang/en_us.json"
    lang = json.loads(lf.read_text(encoding="utf-8"))
    before = dict(lang)
    ok = [{"condition": "minecraft:survives_explosion"}]
    for n, label in {**CUBES, **SHAPED}.items():
        lang.setdefault(f"block.projectzero.{n}", label)
        dump(D / f"projectzero/loot_table/blocks/{n}.json", {"type": "minecraft:block", "pools": [{"rolls": 1, "entries": [{"type": "minecraft:item", "name": P + n}], "conditions": ok}]})
    for n, (label, src) in PARTS.items():
        lang.setdefault(f"item.projectzero.{n}", label)
        lang.setdefault(f"tooltip.projectzero.source.{n}", src)
        dump(A / f"models/item/{n}.json", {"parent": "minecraft:item/generated", "textures": {"layer0": f"{P}item/{n}"}})
    for n, (label, kind, weak, resist) in MOBS.items():
        lang.setdefault(f"entity.projectzero.{n}", label)
        lang.setdefault(f"item.projectzero.{n}_spawn_egg", f"{label.split(',')[0]} Spawn Egg")
        dump(A / f"models/item/{n}_spawn_egg.json", {"parent": "minecraft:item/template_spawn_egg"})
        dump(D / f"projectzero/affinities/{n}.json", {"kind": kind, "weak": weak, "resist": resist})
    for k, v in LINES.items(): lang.setdefault(k, v)
    if lang != before: lf.write_text(json.dumps(lang, indent=2, ensure_ascii=False) + "\n", encoding="utf-8")
    for mob, item, lo, hi in DROPS:
        dump(D / f"projectzero/loot_table/entities/{mob}.json", {"type": "minecraft:entity", "pools": [{"rolls": 1, "entries": [{"type": "minecraft:item", "name": P + item, "functions": [
            {"function": "minecraft:set_count", "count": {"type": "minecraft:uniform", "min": lo, "max": hi}},
            {"function": "minecraft:enchanted_count_increase", "enchantment": "minecraft:looting", "count": {"type": "minecraft:uniform", "min": 0, "max": 1}}]}]}]})
    bosses = [P + "hravane", P + "caldrith"]
    add_tag(D / "projectzero/tags/entity_type/gate_monsters.json", [P + m for m in MOBS])
    add_tag(D / "projectzero/tags/entity_type/bosses.json", bosses)
    add_tag(D / "forge/tags/entity_type/bosses.json", bosses)
    add_tag(D / "minecraft/tags/entity_type/freeze_immune_entity_types.json", [P + m for m in ("hoarkin_archer", "hoarkin_blade", "snowmaw", "hravane", "oath_hollow", "pennant_hollow", "caldrith")])
    mine = D / "minecraft/tags/block/mineable"
    add_tag(mine / "pickaxe.json", [P + b for b in ("rime_stone", "rime_tile", "aurora_ice", "thaw_brazier", "icicle_fringe", "vigil_stone", "oath_tile", "vigil_lamp", "empty_armor", "vacant_throne", "oath_sword")])
    add_tag(mine / "axe.json", [P + "hoar_bark"])
    p, m = P, "minecraft:"
    recipe("rime_stone", ["SSS", "SKS", "SSS"], {"S": m + "stone", "K": p + "rime_arrowhead"}, p + "rime_stone", 8)
    recipe("hoar_bark", ["BBB", "BKB", "BBB"], {"B": m + "birch_log", "K": p + "rime_arrowhead"}, p + "hoar_bark", 8)
    recipe("rime_tile", ["IK", "KI"], {"I": m + "packed_ice", "K": p + "rime_arrowhead"}, p + "rime_tile", 8)
    recipe("aurora_ice", ["IGI", "GCG", "IGI"], {"I": m + "packed_ice", "G": m + "glowstone_dust", "C": p + "hoar_crown"}, p + "aurora_ice", 12)
    recipe("thaw_brazier", ["B B", "ICI", "BIB"], {"B": m + "bone", "I": m + "iron_ingot", "C": m + "campfire"}, p + "thaw_brazier")
    recipe("icicle_fringe", ["III", " K "], {"I": m + "ice", "K": p + "rime_arrowhead"}, p + "icicle_fringe", 6)
    recipe("frost_fern", ["F", "K"], {"F": m + "fern", "K": p + "rime_arrowhead"}, p + "frost_fern", 2)
    recipe("spectral_arrow_from_rime", ["A", "K"], {"A": m + "arrow", "K": p + "rime_arrowhead"}, m + "spectral_arrow", 2)
    recipe("blue_ice_from_hoar_crown", ["III", "ICI", "III"], {"I": m + "packed_ice", "C": p + "hoar_crown"}, m + "blue_ice", 32)
    recipe("vigil_stone", ["BBB", "BSB", "BBB"], {"B": m + "polished_blackstone_bricks", "S": p + "hollow_signet"}, p + "vigil_stone", 8)
    recipe("oath_tile", ["BRB", "RSR", "BRB"], {"B": m + "polished_blackstone", "R": m + "red_nether_bricks", "S": p + "hollow_signet"}, p + "oath_tile", 8)
    recipe("vigil_lamp", ["GCG", "CSC", "GCG"], {"G": m + "gold_nugget", "C": m + "candle", "S": p + "hollow_signet"}, p + "vigil_lamp", 4)
    recipe("torn_standard", ["TTT", "RRR", "R R"], {"T": m + "stick", "R": m + "red_wool"}, p + "torn_standard", 2)
    recipe("empty_armor", ["S", "A", "V"], {"S": p + "hollow_signet", "A": m + "armor_stand", "V": p + "vigil_stone"}, p + "empty_armor")
    recipe("vacant_throne", ["V V", "VRV", "VCV"], {"V": p + "vigil_stone", "R": m + "red_wool", "C": p + "crimson_crest"}, p + "vacant_throne")
    recipe("oath_sword", ["S", "W", "V"], {"S": p + "hollow_signet", "W": m + "iron_sword", "V": p + "vigil_stone"}, p + "oath_sword")
    recipe("sword_from_crimson_crest", ["D", "D", "C"], {"D": m + "diamond", "C": p + "crimson_crest"}, m + "diamond_sword", 1, {"minecraft:enchantments": {"levels": {"minecraft:sweeping_edge": 3, "minecraft:sharpness": 4, "minecraft:unbreaking": 3}}})


DRAW = (rime_stone, hoar_bark, rime_tile, aurora_ice, thaw_brazier, icicle_fringe, frost_fern, vigil_stone, oath_tile, vigil_lamp, torn_standard, empty_armor, vacant_throne, oath_sword, parts)

if __name__ == "__main__":
    for f in DRAW + (models, attacks, data): f()
