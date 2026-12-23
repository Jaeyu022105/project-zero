"""Blocks, monster parts and data of the second four den gates (DESIGN-DOCUMENT §9e): the Drafted Halls, the Relic
Tomb, the Last Playhouse and the Swallowed Deep.

Usage from the repo root:  python tools/textures/den_blocks_2.py
Shares its drawing and json helpers with den_blocks.py; re-running it changes nothing else.
"""
import json
import math
import random

import den_blocks as B
from den_blocks import A, D, P, add_tag, atk, box, canvas, cells, dump, field, icon, model, put, ramp, recipe, save

TURN = {"north": 0, "east": 90, "south": 180, "west": 270}


# ---------------------------------------------------------------- the Drafted Halls

STONE = (118, 126, 142)
CHALK = (206, 228, 246)


def ashlar(im, pal, seed, courses, joint=0):
    """Dressed blocks: courses = [(top, bottom, [vertical joints])], lit along the top edge, dark along the foot."""
    n = field(seed, 4)
    for top, bot, cuts in courses:
        for y in range(top, bot + 1):
            for x in range(16):
                k = 2 + (1 if n(x, y) > 0.66 else -1 if n(x, y) < 0.26 else 0)
                if y == top: k = 4 if n(x, y) > 0.4 else 3
                if y == bot: k = joint
                if x in cuts: k = joint if y != top else 1
                if (x - 1) % 16 in cuts and top < y < bot: k = min(4, k + 1)
                put(im, x, y, pal[max(0, min(4, k))])


def draft_stone():
    im, pal = canvas(), ramp(STONE)
    ashlar(im, pal, 21, [(0, 7, [3]), (8, 15, [11])])
    for x, y in ((6, 3), (7, 3), (8, 3), (7, 2), (13, 11), (14, 11), (2, 12), (2, 11), (2, 10)):   # a mason's chalk ticks
        put(im, x, y, (170, 188, 206))
    save("draft_stone", im)


def draft_tile():
    """One big floor slab with a bevel and the ghost of a compass arc scratched into it."""
    im, pal, n = canvas(), ramp((134, 140, 152)), field(22, 8)
    for y in range(16):
        for x in range(16):
            k = 3 if n(x, y) > 0.55 else 2
            if x == 0 or y == 0: k = 4
            if x == 15 or y == 15: k = 0
            if abs(math.hypot(x - 15, y - 15) - 10.5) < 0.6 and x < 15 and y < 15: k = 1
            put(im, x, y, pal[k])
    save("draft_tile", im)


def chalk_tile():
    """A floor slab crossed by a glowing measuring line: laid in a row it reads as a ruler."""
    im, pal = canvas(), ramp((62, 78, 112))
    n = field(23, 4)
    for y in range(16):
        for x in range(16): put(im, x, y, pal[0 if x == 15 or y == 15 else 3 if n(x, y) > 0.6 else 2])
    for i in range(16):
        for a, b in ((i, 7), (i, 8), (7, i), (8, i)): put(im, a, b, CHALK if (i + a) % 5 else (150, 190, 232))
    for i in (3, 12):
        for j in (5, 6, 9, 10): put(im, i, j, (140, 176, 220)); put(im, j, i, (140, 176, 220))
    save("chalk_tile", im)


def plan_lamp():
    """A pane of blueprint, lit from behind: a tiny plan of the halls themselves."""
    im = canvas()
    n = field(24, 8)
    for y in range(16):
        for x in range(16):
            c = (46, 110, 214) if n(x, y) > 0.5 else (38, 94, 194)
            if x % 4 == 0 or y % 4 == 0: c = tuple(v + 18 for v in c)
            if x in (0, 15) or y in (0, 15): c = (196, 164, 96) if (x + y) % 2 else (156, 122, 62)
            put(im, x, y, c)
    for x in range(3, 13): put(im, x, 3, CHALK); put(im, x, 12, CHALK if x not in (7, 8) else (110, 166, 240))
    for y in range(3, 13): put(im, 3, y, CHALK); put(im, 12, y, CHALK if y not in (6,) else (110, 166, 240))
    for y in range(4, 9): put(im, 7, y, CHALK)
    for x in range(8, 11): put(im, x, 8, CHALK)
    save("plan_lamp", im)


def spike_trap():
    im, pal = canvas(), ramp((126, 122, 124))
    n = field(25, 4)
    for y in range(16):
        for x in range(16): put(im, x, y, pal[4 if x == 0 or y == 0 else 0 if x == 15 or y == 15 else 3 if n(x, y) > 0.6 else 2])
    for cx in (3, 8, 13):
        for cy in (3, 8, 13):
            for dx in (-1, 0, 1):
                for dy in (-1, 0, 1):
                    if abs(dx) + abs(dy) < 2: put(im, cx + dx - (cx == 13), cy + dy - (cy == 13), (22, 20, 26) if dy < 1 else (54, 48, 52))
    for x, y in ((5, 9), (10, 4), (10, 12), (6, 12)): put(im, x, y, (112, 44, 38))                    # old blood
    save("spike_trap", im)
    im, pal = canvas(), ramp((168, 172, 184))
    for y in range(16):
        for x in range(16): put(im, x, y, pal[4 if x % 4 == 1 else 1 if x % 4 == 3 else 3 if y < 5 else 2])
    for x in range(16):
        if x % 3: put(im, x, 0, (240, 244, 250)); put(im, x, 1, (222, 228, 238))
    for x, y in ((2, 9), (6, 12), (9, 7), (13, 10), (14, 11), (5, 13)): put(im, x, y, (124, 60, 48))
    save("spike_trap_spike", im)


def trip_tile():
    """The one slab in the floor whose joint is a little too deep."""
    im, pal, n = canvas(), ramp((140, 138, 136)), field(26, 4)
    for y in range(16):
        for x in range(16):
            r = max(abs(x - 7.5), abs(y - 7.5))
            k = 0 if 6 < r < 7 else 3 if n(x, y) > 0.6 else 2
            if r < 6 and (y == 2 or x == 2): k = 4
            if r < 6 and (y == 13 or x == 13): k = 1
            put(im, x, y, pal[k])
    for x, y in ((4, 4), (11, 4), (4, 11), (11, 11)): put(im, x, y, (214, 172, 84)); put(im, x + 1, y + 1, (112, 78, 38))
    save("trip_tile", im)


def dart_wall():
    """A carved face with a dark round mouth."""
    im, pal = canvas(), ramp((104, 110, 124))
    n = field(27, 4)
    for y in range(16):
        for x in range(16):
            k = 3 if n(x, y) > 0.6 else 2
            d = math.hypot(x - 7.5, (y - 7.0) * 0.95)
            if d < 6.6: k = 3 if y < 7 else 2
            if 5.9 < d < 6.9: k = 0 if y > 7 else 4
            if x in (0,) or y == 0: k = 4
            if x == 15 or y == 15: k = 0
            put(im, x, y, pal[k])
    for x in (4, 5, 10, 11):                                                                         # heavy brows and slit eyes
        put(im, x, 4, pal[4]); put(im, x, 5, (20, 20, 28))
    for y in range(8, 13):
        for x in range(5, 11):
            d = math.hypot(x - 7.5, y - 10)
            if d < 2.7: put(im, x, y, (12, 12, 18) if d < 1.9 else (192, 150, 72) if y < 10 else (122, 88, 40))
    save("dart_wall", im)


def drawn_wall():
    """A wall that is still only a drawing: pale lines on blue air."""
    im = canvas()
    for y in range(16):
        for x in range(16):
            edge = y in (0, 7, 8, 15) or (y < 8 and x in (4, 12)) or (y >= 8 and x in (0, 8))
            hatch = (x + y) % 4 == 0
            put(im, x, y, (232, 244, 255) if edge else (142, 190, 244) if hatch else (74, 128, 214), 255 if edge else 190 if hatch else 120)
    save("drawn_wall", im)


# ---------------------------------------------------------------- the Relic Tomb

def burial_stone():
    """Polished black-green slabs with one hair of gold run into the joint."""
    im, pal = canvas(), ramp((52, 72, 74), lo=0.5, hi=1.6)
    ashlar(im, pal, 31, [(0, 4, [8]), (5, 10, [2]), (11, 15, [13])])
    for x in range(16):
        if (x * 7) % 11 > 2: put(im, x, 10, (190, 146, 58) if x % 3 else (236, 200, 104))
    save("burial_stone", im)


def gilt_relief():
    """A gold plate beaten into a sitting figure under a sun."""
    im = canvas()
    pal = ramp((206, 156, 58), lo=0.42, hi=1.3)
    art = ["4444444444444440", "4222222222222210", "4222234443222210", "4222344444322210", "4222233433222210", "4222222222222210", "4212223332221210",
           "4212234443221210", "4211224442211210", "4221334443312210", "4222344444322210", "4222344444422210", "4223444444442210", "4223333333332210",
           "4211111111111110", "0000000000000000"]
    for y, row in enumerate(art):
        for x, ch in enumerate(row): put(im, x, y, pal[int(ch)])
    for x, y in ((3, 8), (12, 8), (3, 9), (12, 9), (6, 11), (9, 11)): put(im, x, y, (44, 96, 100))                # verdigris in the lines
    save("gilt_relief", im)


def votive_lamp():
    im = canvas()
    br = ramp((150, 104, 52))
    for y in range(16):
        for x in range(16):
            d = math.hypot((x - 7.5) * 1.25, y - 8.6)
            c = (255, 244, 196) if d < 2.6 else (255, 206, 104) if d < 4.6 else (238, 150, 48) if d < 7 else (170, 84, 26)
            if (x + y) % 6 == 0 or (x - y) % 6 == 0: c = br[1] if d < 7 else br[0]
            if x in (0, 15) or y in (0, 15): c = br[4] if (x == 0 or y == 0) else br[1]
            if x in (1, 14) or y in (1, 14): c = br[2]
            put(im, x, y, c)
    save("votive_lamp", im)


def burial_urn():
    """Fired clay with a painted band: a boat, and eyes above it."""
    im, pal, n = canvas(), ramp((168, 92, 58)), field(33, 4)
    for y in range(16):
        for x in range(16):
            k = 3 if n(x, y) > 0.62 else 1 if n(x, y) < 0.25 else 2
            if y in (0, 1): k += 1
            if y > 13: k -= 1
            put(im, x, y, pal[max(0, min(4, k))])
    for x in range(16):
        put(im, x, 4, (38, 52, 58)); put(im, x, 11, (38, 52, 58))
        put(im, x, 5, (222, 180, 98)); put(im, x, 10, (222, 180, 98))
        if x % 8 in (2, 3, 4, 5): put(im, x, 8, (38, 52, 58))
        if x % 8 in (1, 6): put(im, x, 7, (38, 52, 58))
        if x % 8 == 3: put(im, x, 6, (38, 52, 58)); put(im, x, 7, (38, 52, 58))
    save("burial_urn", im)


def relic():
    """What lies on the pedestal: a sun disc in white gold round a blue stone."""
    im = canvas()
    for y in range(16):
        for x in range(16):
            d = math.hypot(x - 7.5, y - 7.5)
            c = (120, 232, 255) if d < 1.8 else (34, 128, 196) if d < 3.1 else (255, 246, 206) if d < 4.4 else (244, 204, 104) if (math.degrees(math.atan2(y - 7.5, x - 7.5)) % 45) < 22 else (184, 128, 48)
            put(im, x, y, c)
    save("relic_disc", im)


# ---------------------------------------------------------------- the Last Playhouse

def stage_boards():
    im, n = canvas(), field(41, 4)
    pal = ramp((168, 112, 62))
    for y in range(16):
        b = y // 4
        for x in range(16):
            grain = math.sin((x + b * 5) * 0.55 + math.sin(y * 1.7 + b) * 1.4)
            k = 3 if grain > 0.55 else 1 if grain < -0.75 else 2
            if y % 4 == 0: k = 4 if k > 1 else 3
            if y % 4 == 3: k = 0
            if x == (3, 11, 6, 14)[b]: k = 0
            put(im, x, y, pal[k])
    for b in range(4):
        x = (3, 11, 6, 14)[b]
        put(im, (x + 1) % 16, b * 4 + 1, (66, 58, 60)); put(im, (x - 1) % 16, b * 4 + 1, (66, 58, 60))
    for x, y in ((8, 5), (9, 5), (10, 6), (1, 13), (2, 13), (3, 14)): put(im, x, y, (206, 154, 98))                 # scuffs from shoes
    save("stage_boards", im)


def velvet_drape():
    im = canvas()
    pal = [(54, 8, 20), (92, 14, 30), (134, 22, 40), (172, 36, 52), (208, 70, 78)]
    for x in range(16):
        f = (math.sin(x / 16 * math.pi * 6) + 0.35 * math.sin(x / 16 * math.pi * 2 + 1)) / 1.35
        for y in range(16):
            k = 2 + f * 2 + (0.5 if (x * 3 + y * 5) % 7 == 0 else 0) - (0.4 if (x + y * 3) % 5 == 0 else 0)
            put(im, x, y, pal[max(0, min(4, int(round(k))))])
    save("velvet_drape", im)


def playhouse_panel():
    """Bottle-green wainscot in a gilt frame."""
    im, pal, g, n = canvas(), ramp((38, 78, 66)), ramp((190, 144, 66)), field(43, 4)
    for y in range(16):
        for x in range(16):
            r = max(abs(x - 7.5), abs(y - 7.5))
            c = pal[3 if n(x, y) > 0.62 else 2]
            if r > 7: c = pal[4 if x == 0 or y == 0 else 0]
            elif 5 < r < 6: c = g[4 if x < 8 and y < 8 else 2 if (x + y) % 3 else 1]
            elif 4 < r < 5: c = pal[0 if x == 3 or y == 3 else 3]
            put(im, x, y, c)
    for x, y in ((7, 6), (8, 6), (6, 7), (9, 7), (7, 8), (8, 8), (7, 9), (8, 9), (7, 7), (8, 7)): put(im, x, y, g[3 if y < 8 else 1])
    save("playhouse_panel", im)


def limelight():
    im, g = canvas(), ramp((176, 128, 60))
    for y in range(16):
        for x in range(16):
            d = math.hypot(x - 7.5, y - 7.5)
            c = (255, 255, 236) if d < 3 else (255, 244, 190) if d < 4.8 else (250, 214, 126) if d < 6.2 else g[4 if x + y < 14 else 1] if d < 7.4 else (96, 24, 34)
            if 3 < d < 6.2 and (x - 7.5) * (y - 7.5) != 0 and abs(abs(x - 7.5) - abs(y - 7.5)) < 0.6: c = (230, 180, 92)
            if x in (0, 15) or y in (0, 15): c = (70, 16, 26)
            put(im, x, y, c)
    save("limelight", im)


def footlight():
    im, g = canvas(), ramp((186, 136, 66))
    for y in range(16):
        for x in range(16):
            rib = int((x + 0.5) / 16 * 8)
            put(im, x, y, g[(4 if x % 2 == 0 else 2) if y < 10 else (3 if y == 10 else 1)] if rib % 2 else g[(3 if x % 2 == 0 else 1) if y < 10 else 1])
    save("footlight", im)
    im = canvas()
    for y in range(16):
        for x in range(16):
            d = math.hypot(x - 7.5, y - 7.5)
            put(im, x, y, (255, 255, 240) if d < 4 else (255, 238, 168) if d < 7 else (252, 206, 112))
    save("footlight_glow", im)


def theatre_seat():
    im = canvas()
    pal = [(66, 14, 30), (98, 22, 40), (128, 34, 52), (156, 52, 66), (188, 84, 90)]
    for y in range(16):
        for x in range(16):
            u, v = (x + (y // 4 % 2) * 2) % 4, y % 4
            k = 4 if (u, v) == (1, 1) else 0 if (u, v) == (3, 3) else 3 if v < 2 else 2
            if (x * 5 + y * 3) % 17 == 0: k = 1                                                             # moth holes
            put(im, x, y, pal[k])
    save("theatre_seat", im)


def hung_puppet():
    im, pal, n = canvas(), ramp((198, 154, 108)), field(47, 4)
    for y in range(16):
        for x in range(16):
            k = 3 if math.sin(y * 0.9 + n(x, y) * 4) > 0.3 else 2
            put(im, x, y, pal[k])
    for x in range(16): put(im, x, 0, pal[4]); put(im, x, 15, pal[0])
    for x, y in ((1, 2), (2, 2), (5, 2), (6, 2)): put(im, x, y, (34, 26, 30))                                # face, drawn in the corner
    for x, y in ((1, 5), (2, 6), (3, 6), (4, 6), (5, 6), (6, 5)): put(im, x, y, (150, 34, 40))
    for x, y in ((1, 4), (6, 4)): put(im, x, y, (226, 120, 112))
    for x in range(8, 16):                                                                                  # motley cloth
        for y in range(1, 15): put(im, x, y, ((58, 92, 130), (206, 176, 96))[((x - 8) // 2 + y // 3) % 2])
    save("hung_puppet", im)


# ---------------------------------------------------------------- the Swallowed Deep

def gullet_flesh():
    im = canvas()
    pal = [(96, 30, 40), (134, 46, 54), (168, 66, 70), (198, 92, 90), (232, 142, 132)]
    for y in range(16):
        for x in range(16):
            w = math.sin((y + 2.2 * math.sin(x / 16 * 2 * math.pi) + 1.1 * math.sin(x / 16 * 4 * math.pi + 2)) / 16 * 2 * math.pi * 3)
            k = 4 if w > 0.92 else 3 if w > 0.35 else 2 if w > -0.4 else 1 if w > -0.85 else 0
            put(im, x, y, pal[k])
    for x, y in ((3, 2), (11, 7), (6, 12), (14, 13)): put(im, x, y, (255, 206, 194))                          # wet shine
    save("gullet_flesh", im)


def pulse_vein():
    """Four frames: a beat of light running through a knot of vessels."""
    from PIL import Image
    sheet = Image.new("RGBA", (16, 64))
    path = [(x, 8 + int(round(2.6 * math.sin(x / 16 * 2 * math.pi)))) for x in range(16)] + [(5 + int(round(1.6 * math.sin(y / 16 * 4 * math.pi))), y) for y in range(16)] \
        + [(12, y) for y in range(16) if y < 7]
    flesh = [(104, 34, 46), (128, 44, 54), (146, 56, 62)]
    at = field(52, 4)
    for f in range(4):
        im = canvas()
        for y in range(16):
            for x in range(16): put(im, x, y, flesh[2 if at(x, y) > 0.6 else 0 if at(x, y) < 0.3 else 1])
        for i, (x, y) in enumerate(path):
            t = 0.5 + 0.5 * math.cos((i / 8.0 - f / 4) * 2 * math.pi)
            c = B.mix((206, 40, 58), (255, 178, 128), t)
            put(im, x, y, c)
            put(im, (x + 1) % 16 if i >= 16 else x, y if i >= 16 else (y + 1) % 16, B.mix((150, 20, 44), (236, 96, 84), t))
        sheet.paste(im, (0, f * 16))
    save("pulse_vein", sheet)
    dump(A / "textures/block/pulse_vein.png.mcmeta", {"animation": {"frametime": 6, "interpolate": True}})


def rib_bone():
    im, pal, n = canvas(), ramp((214, 196, 164)), field(53, 4)
    for y in range(16):
        for x in range(16):
            k = (1, 2, 3, 4, 4, 3, 3, 2, 3, 3, 2, 2, 3, 2, 1, 0)[x] + (-1 if n(x, y) < 0.25 else 0)
            put(im, x, y, pal[max(0, min(4, k))])
    for x, y0, h in ((5, 1, 6), (10, 8, 6), (12, 2, 3), (3, 11, 4)):
        for y in range(y0, y0 + h): put(im, x, y, (126, 88, 74))
    save("rib_bone", im)
    im = canvas()
    for y in range(16):
        for x in range(16):
            d = max(abs(x - 7.5), abs(y - 7.5)) * 0.6 + math.hypot(x - 7.5, y - 7.5) * 0.5
            put(im, x, y, pal[4] if 6 < d < 8 else pal[2] if d >= 8 else (150, 70, 64) if (x * 3 + y * 5) % 4 else (196, 112, 92))
    save("rib_bone_end", im)


def bile_sac():
    im, at = canvas(), cells(54, 5)
    for y in range(16):
        for x in range(16):
            i, d1, d2 = at(x, y)
            e = d2 - d1
            c = (112, 58, 44) if e < 0.6 else (176, 142, 42) if e < 1.5 else (214, 214, 66) if d1 > 2 else (240, 250, 130)
            put(im, x, y, c)
    save("bile_sac", im)


def bile_pool():
    im, r = canvas(), random.Random(55)
    for y in range(16):
        for x in range(16):
            v = math.sin(x / 16 * 2 * math.pi * 2 + 1.3 * math.sin(y / 16 * 2 * math.pi)) + math.sin(y / 16 * 2 * math.pi * 2 + 0.7)
            put(im, x, y, (196, 206, 58) if v > 0.9 else (164, 178, 40) if v > -0.6 else (128, 142, 30), 214)
    for x, y in ((4, 4), (11, 9), (7, 13)):
        for dx, dy in ((0, -1), (1, 0), (0, 1), (-1, 0)): put(im, x + dx, y + dy, (240, 248, 150), 235)
    save("bile_pool", im)


def villi():
    im, r = canvas(), random.Random(56)
    pal = [(122, 40, 54), (170, 68, 76), (214, 110, 106), (250, 176, 160)]
    for x0, h, lean in ((1, 8, 0.1), (4, 12, -0.12), (7, 9, 0.16), (10, 14, 0.04), (13, 7, -0.1)):
        for i in range(h):
            x = int(round(x0 + lean * i + 0.5 * math.sin(i * 0.8)))
            put(im, x, 15 - i, pal[1 if i < 3 else 2]); put(im, x + 1, 15 - i, pal[0 if i < 3 else 1])
        put(im, int(round(x0 + lean * h)), 15 - h, pal[3]); put(im, int(round(x0 + lean * h)) + 1, 15 - h, pal[3])
    save("villi", im)


# ---------------------------------------------------------------- monster parts (icons)

def parts():
    def dots(col, pts): return lambda im, s: [put(im, x, y, col) for x, y in pts]
    icon("draft_brass", lambda x, y: (3.3 < math.hypot(x - 7.5, y - 7.5) < 5.6 or (math.hypot(x - 7.5, y - 7.5) <= 3.3 and (x in (7, 8) or y in (7, 8))))
         or (5.6 <= math.hypot(x - 7.5, y - 7.5) < 7.2 and int(math.degrees(math.atan2(y - 7.5, x - 7.5)) % 45) < 21), (200, 154, 74))
    icon("drafters_compass", lambda x, y: (abs(x - (7.5 - (y - 3) * 0.42)) < 1.1 or abs(x - (7.5 + (y - 3) * 0.42)) < 1.1) and 3 <= y <= 14 or math.hypot(x - 7.5, y - 2.5) < 2.2,
         (176, 184, 200), lambda im, s: ([put(im, x, y, (92, 170, 255)) for x, y in ((7, 2), (8, 2), (7, 3), (8, 3))], [put(im, x, 9, (214, 170, 86)) for x in range(6, 10)]))
    icon("gilt_shard", lambda x, y: (x - 3) * 0.9 + 1 < y < 14 - (x - 4) * 0.35 and 3 <= x <= 12 and x + y > 8, (222, 172, 70),
         dots((40, 108, 112), [(6, 9), (7, 9), (7, 10), (8, 11), (5, 11), (9, 11)]))
    icon("kings_seal", lambda x, y: math.hypot(x - 7.5, y - 5) < 4.4 or (abs(x - 7.5) < 3.4 and 8 < y < 12) or (abs(x - 7.5) < 5 and 12 <= y <= 13), (212, 160, 62),
         lambda im, s: [put(im, x, y, (72, 206, 236) if math.hypot(x - 7.5, y - 5) < 1.3 else (30, 104, 150)) for x, y in s if math.hypot(x - 7.5, y - 5) < 2.4])
    icon("puppet_string", lambda x, y: (2 <= y <= 4 and 2 <= x <= 13) or (abs(x - 7.5) < 1.2 and 1 <= y <= 7), (156, 104, 60),
         lambda im, s: [put(im, x + int(round(math.sin(y * 0.7 + x))), y, (232, 232, 240) if y % 3 else (178, 180, 196)) for x in (3, 7, 12) for y in range(5, 15)])
    icon("maestra_mask", lambda x, y: (x - 7.5) ** 2 / 27 + (y - 7) ** 2 / 38 < 1, (232, 226, 218),
         lambda im, s: ([put(im, x, y, (26, 20, 30)) for x, y in ((4, 6), (5, 5), (6, 6), (9, 6), (10, 5), (11, 6), (5, 6), (10, 6))],
                        [put(im, x, y, (168, 30, 44)) for x, y in ((5, 9), (6, 10), (7, 11), (8, 11), (9, 10), (10, 9), (7, 10), (8, 10))],
                        [put(im, 10, y, (90, 150, 220)) for y in (7, 8)], [put(im, x, 2, (212, 166, 78)) for x in range(6, 10)]))
    icon("pale_jelly", lambda x, y: (x - 7.5) ** 2 / 34 + (y - 9) ** 2 / 24 < 1 and not (y > 12 and x % 4 == 1), (214, 206, 226),
         dots((150, 120, 196), [(7, 9), (8, 9), (7, 10), (8, 10), (9, 9), (8, 8)]))
    icon("heart_valve", lambda x, y: (math.hypot(x - 5.2, y - 6) < 3.6 or math.hypot(x - 9.8, y - 6) < 3.6 or (6 <= y <= 13 and abs(x - 7.5) < 7.2 - (y - 6) * 0.95)) or (abs(x - 9) < 1.2 and 0 < y < 4),
         (176, 38, 52), lambda im, s: [put(im, x, y, (255, 150, 110)) for x, y in ((5, 6), (6, 7), (7, 8), (7, 9), (8, 7), (9, 6), (10, 5), (7, 10))])


# ---------------------------------------------------------------- models

CUBES = {"draft_stone": "Drafted Stone", "draft_tile": "Drafted Tile", "chalk_tile": "Chalkline Tile", "plan_lamp": "Blueprint Lamp",
         "burial_stone": "Burial Stone", "gilt_relief": "Gilt Relief", "votive_lamp": "Votive Lamp", "stage_boards": "Stage Boards",
         "velvet_drape": "Velvet Drape", "playhouse_panel": "Playhouse Panel", "limelight": "Limelight", "gullet_flesh": "Gullet Flesh",
         "pulse_vein": "Pulse Vein", "bile_sac": "Bile Sac"}
SHAPED = {"spike_trap": "Spike Trap", "trip_tile": "Trip Tile", "dart_wall": "Dart Wall", "drawn_wall": "Drawn Wall", "burial_urn": "Burial Urn",
          "relic_pedestal": "Relic Pedestal", "footlight": "Footlight", "theatre_seat": "Theatre Seat", "hung_puppet": "Hung Puppet",
          "rib_bone": "Rib Bone", "bile_pool": "Bile Pool", "villi": "Villi"}


def spun(name, ys=(0, 90, 180, 270)):
    dump(A / f"blockstates/{name}.json", {"variants": {"": [{"model": f"{P}block/{name}", **({"y": y} if y else {})} for y in ys]}})


def held(name, parent=None): dump(A / f"models/item/{name}.json", {"parent": f"{P}block/{parent or name}"})


def flat(name): dump(A / f"models/item/{name}.json", {"parent": "minecraft:item/generated", "textures": {"layer0": f"{P}block/{name}"}})


def facing(name): dump(A / f"blockstates/{name}.json", {"variants": {f"facing={f}": {"model": f"{P}block/{name}", **({"y": y} if y else {})} for f, y in TURN.items()}})


def models():
    for n in CUBES:
        dump(A / f"models/block/{n}.json", {"parent": "minecraft:block/cube_all", "textures": {"all": f"{P}block/{n}"}})
        spun(n, (0, 90, 180, 270) if n in ("bile_sac", "draft_tile") else (0,))
        held(n)
    # floor plates: their own top, dressed stone below
    for n, tex in (("trip_tile", "trip_tile"), ("spike_trap", "spike_trap")):
        dump(A / f"models/block/{n}.json", {"parent": "minecraft:block/cube_bottom_top", "textures": {"top": f"{P}block/{tex}", "side": f"{P}block/draft_stone", "bottom": f"{P}block/draft_stone"}})
        held(n)
    spun("trip_tile")
    full = {**box((0, 0, 0), (16, 16, 16), "#s", uv=[0, 0, 16, 16])}
    full["faces"]["up"] = {"texture": "#t", "uv": [0, 0, 16, 16]}
    spikes = [full]
    for cx in (3.5, 8.5, 12.5):
        for cz in (3.5, 8.5, 12.5):
            for w, y0, y1 in ((1.0, 16, 22), (0.6, 22, 27), (0.25, 27, 30)):
                spikes.append(box((cx - w, y0, cz - w), (cx + w, y1, cz + w), "#p", "nsewu", [0, 16 - (y1 - 16), 2, 16 - (y0 - 16)]))
    model("spike_trap_out", {"t": "spike_trap", "s": "draft_stone", "p": "spike_trap_spike", "particle": "spike_trap"}, spikes)
    dump(A / "blockstates/spike_trap.json", {"variants": {"out=false": {"model": f"{P}block/spike_trap"}, "out=true": {"model": f"{P}block/spike_trap_out"}}})
    dump(A / "models/block/dart_wall.json", {"parent": "minecraft:block/orientable", "textures": {"front": f"{P}block/dart_wall", "side": f"{P}block/draft_stone", "top": f"{P}block/draft_stone"}})
    dump(A / "blockstates/dart_wall.json", {"variants": {f"facing={f},powered={p}": {"model": f"{P}block/dart_wall", **({"y": y} if y else {})} for f, y in TURN.items() for p in ("true", "false")}})
    held("dart_wall")
    dump(A / "models/block/drawn_wall.json", {"parent": "minecraft:block/cube_all", "render_type": "minecraft:translucent", "textures": {"all": f"{P}block/drawn_wall"}})
    spun("drawn_wall", (0,)); held("drawn_wall")
    model("burial_urn", {"t": "burial_urn", "particle": "burial_urn"}, [
        box((5, 0, 5), (11, 1.5, 11), "#t"), box((3.5, 1.5, 3.5), (12.5, 4, 12.5), "#t"), box((2.5, 4, 2.5), (13.5, 10, 13.5), "#t"), box((3.5, 10, 3.5), (12.5, 12, 12.5), "#t"),
        box((5.5, 12, 5.5), (10.5, 13.5, 10.5), "#t"), box((4.5, 13.5, 4.5), (11.5, 14.5, 11.5), "#t"), box((6.5, 14.5, 6.5), (9.5, 16, 9.5), "#t"),
        box((1, 6, 7), (2.5, 10, 9), "#t"), box((13.5, 6, 7), (15, 10, 9), "#t")])
    spun("burial_urn"); held("burial_urn")
    stand = [box((1, 0, 1), (15, 2, 15), "#s"), box((2.5, 2, 2.5), (13.5, 3.5, 13.5), "#g"), box((4, 3.5, 4), (12, 11, 12), "#s"), box((2.5, 11, 2.5), (13.5, 12.5, 13.5), "#g"),
             box((1.5, 12.5, 1.5), (14.5, 14, 14.5), "#s"), box((4, 14, 4), (12, 14.6, 12), "#v")]
    disc = [box((3.5, 16.5, 7.2), (12.5, 25.5, 8.8), "#r", "ns", [3, 3, 13, 13], light=12), box((3.5, 16.5, 7.2), (12.5, 25.5, 8.8), "#r", "ewud", [3, 1, 13, 2], light=12)]
    tx = {"s": "burial_stone", "g": "gilt_relief", "v": "velvet_drape", "r": "relic_disc", "particle": "burial_stone"}
    model("relic_pedestal", tx, stand + disc, "minecraft:cutout")
    model("relic_pedestal_empty", tx, stand)
    dump(A / "blockstates/relic_pedestal.json", {"variants": {"taken=false": {"model": f"{P}block/relic_pedestal"}, "taken=true": {"model": f"{P}block/relic_pedestal_empty"}}})
    held("relic_pedestal")
    # a scallop of brass with the flame on the side that faces the stage (south at 0)
    model("footlight", {"t": "footlight", "g": "footlight_glow", "particle": "footlight"}, [
        box((3, 0, 4), (13, 1.5, 12), "#t"), box((2, 1.5, 4), (14, 6, 5.5), "#t"), box((3, 6, 4), (13, 8, 5.5), "#t"), box((5, 8, 4), (11, 9.5, 5.5), "#t"),
        box((2, 1.5, 5.5), (3.5, 5, 8), "#t"), box((12.5, 1.5, 5.5), (14, 5, 8), "#t"), box((3.5, 1.5, 5.5), (12.5, 6, 5.8), "#g", "s", [2, 2, 14, 14], light=15),
        box((6.5, 1.5, 7), (9.5, 5, 10), "#g", uv=[4, 4, 12, 12], light=15)])
    facing("footlight"); held("footlight")
    model("theatre_seat", {"t": "theatre_seat", "w": "stage_boards", "particle": "theatre_seat"}, [
        box((1.5, 6, 2), (14.5, 9, 13), "#t"), box((1.5, 7, 12), (14.5, 17, 14.5), "#t"), box((3, 17, 12.4), (13, 18.5, 14.2), "#t"),
        box((0, 0, 3), (1.5, 11, 14), "#w"), box((14.5, 0, 3), (16, 11, 14), "#w"), box((-0.3, 11, 2), (1.8, 12.2, 14.4), "#w"), box((14.2, 11, 2), (16.3, 12.2, 14.4), "#w")])
    facing("theatre_seat"); held("theatre_seat")
    cloth, wood, face = [8, 1, 16, 9], [0, 8, 7, 15], [0, 0, 8, 8]
    head = box((6, 9.5, 6), (10, 13.5, 10), "#t", uv=wood)
    head["faces"]["north"] = {"texture": "#t", "uv": face}
    string = lambda x, z, y0: box((x, y0, z), (x + 0.3, 16, z + 0.3), "#w", "nsew", [8, 1, 9, 9])
    model("hung_puppet", {"t": "hung_puppet", "w": "silk_drape", "particle": "hung_puppet"}, [
        head, box((5.8, 4, 6.4), (10.2, 9.3, 9.6), "#t", uv=cloth), box((4.2, 5.4, 7.2), (5.6, 9.4, 8.6), "#t", uv=wood), box((10.4, 7.6, 7.2), (14, 9, 8.6), "#t", uv=wood),
        box((6, -1, 7.2), (7.5, 4, 8.7), "#t", uv=wood), box((8.6, 0, 6.2), (10.1, 4, 7.7), "#t", uv=wood),
        box((4.7, 9.4, 7.7), (5, 16, 8), "#t", "nsew", [0, 0, 1, 8]), box((13.4, 9, 7.7), (13.7, 16, 8), "#t", "nsew", [0, 0, 1, 8]), box((7.85, 13.5, 7.85), (8.15, 16, 8.15), "#t", "nsew", [0, 0, 1, 3])])
    spun("hung_puppet"); held("hung_puppet")
    for n, par in (("rib_bone", "cube_column"), ("rib_bone_horizontal", "cube_column_horizontal")):
        dump(A / f"models/block/{n}.json", {"parent": f"minecraft:block/{par}", "textures": {"side": f"{P}block/rib_bone", "end": f"{P}block/rib_bone_end"}})
    dump(A / "blockstates/rib_bone.json", {"variants": {"axis=y": {"model": f"{P}block/rib_bone"}, "axis=x": {"model": f"{P}block/rib_bone_horizontal", "x": 90, "y": 90}, "axis=z": {"model": f"{P}block/rib_bone_horizontal", "x": 90}}})
    held("rib_bone")
    model("bile_pool", {"t": "bile_pool", "particle": "bile_pool"}, [box((0, 0.5, 0), (16, 0.5, 16), "#t", "ud", [0, 0, 16, 16], light=9)], "minecraft:translucent")
    spun("bile_pool"); flat("bile_pool")
    dump(A / "models/block/villi.json", {"parent": "minecraft:block/cross", "render_type": "minecraft:cutout", "textures": {"cross": f"{P}block/villi"}})
    spun("villi", (0,)); flat("villi")


# ---------------------------------------------------------------- data

PARTS = {
    "draft_brass": ("Drafting Brass", "Dropped by Plinthguards and Callipers"),
    "drafters_compass": ("Draftsman's Compass", "Dropped by Orvane, the Last Draftsman"),
    "gilt_shard": ("Gilt Shard", "Dropped by Gilt Wardens and Urnlings"),
    "kings_seal": ("Walled King's Seal", "Dropped by Merrakhen, the Walled King"),
    "puppet_string": ("Puppet Strings", "Dropped by Stringlings and Understudies"),
    "maestra_mask": ("Maestra's Mask", "Dropped by Corvelle, the Maestra"),
    "pale_jelly": ("Pale Jelly", "Dropped by Palecells and Lashworms"),
    "heart_valve": ("Heart Valve", "Dropped by Ghorrum, the Buried Heart"),
}
MOBS = {   # id: (name, kind, weak, resist)
    "plinthguard": ("Plinthguard", "construct", ["blunt", "storm"], ["slash", "pierce", "blight"]),
    "calliper": ("Calliper", "construct", ["blunt", "storm"], ["blight", "pierce"]),
    "orvane": ("Orvane, the Last Draftsman", "construct", ["blunt", "storm"], ["slash", "blight"]),
    "urnling": ("Urnling", "construct", ["blunt"], ["blight", "sun"]),
    "gilt_warden": ("Gilt Warden", "undead", ["blunt", "sun"], ["pierce", "blight"]),
    "merrakhen": ("Merrakhen, the Walled King", "undead", ["blunt", "sun"], ["pierce", "blight"]),
    "stringling": ("Stringling", "construct", ["sun", "slash"], ["pierce", "blight"]),
    "understudy": ("Understudy", "construct", ["sun", "slash"], ["blight"]),
    "corvelle": ("Corvelle, the Maestra", "construct", ["sun", "slash"], ["blight", "pierce"]),
    "palecell": ("Palecell", "ooze", ["storm", "sun"], ["blunt", "blight"]),
    "lashworm": ("Lashworm", "beast", ["slash", "sun"], ["blight"]),
    "ghorrum": ("Ghorrum, the Buried Heart", "beast", ["pierce", "frost"], ["blight", "sun"]),
}
LINES = {
    "message.projectzero.orvane.phase_two": "Orvane tears up the plan. He is redrawing the room with you in it.",
    "message.projectzero.merrakhen.phase_two": "Merrakhen throws off his lid. His treasures rise to defend him.",
    "message.projectzero.corvelle.phase_two": "Corvelle turns her mask around. The comedy is over.",
    "message.projectzero.ghorrum.phase_two": "Ghorrum's pulse doubles. The walls are closing like a fist.",
    "message.projectzero.relic.taken": "You took what was left for the dead. Its guards are awake.",
    "tooltip.projectzero.spike_trap": "Springs when someone steps on it without sneaking.",
    "tooltip.projectzero.trip_tile": "Fires every Dart Wall within 10 blocks. Sneaking is safe.",
    "tooltip.projectzero.dart_wall": "Shoots when a Trip Tile or redstone sets it off.",
}


def attacks():
    stone = ("minecraft:block.grindstone.use", "minecraft:block.stone.place", "minecraft:entity.player.attack.sweep")
    heavy = ("minecraft:entity.iron_golem.repair", "minecraft:block.anvil.land", "minecraft:entity.generic.explode")
    tick = ("minecraft:block.copper_bulb.turn_on", "minecraft:block.iron_trapdoor.open", "minecraft:entity.player.attack.sweep")
    chalk = ("minecraft:block.calcite.step", "minecraft:ui.cartography_table.take_result", "minecraft:entity.evoker.cast_spell")
    tomb = ("minecraft:entity.husk.ambient", "minecraft:item.armor.equip_gold", "minecraft:entity.player.attack.sweep")
    pot = ("minecraft:block.decorated_pot.step", "minecraft:block.decorated_pot.insert", "minecraft:block.decorated_pot.shatter")
    wood = ("minecraft:block.wood.step", "minecraft:block.wooden_button.click_on", "minecraft:entity.player.attack.sweep")
    song = ("minecraft:block.note_block.harp", "minecraft:block.note_block.chime", "minecraft:entity.evoker.cast_spell")
    wet = ("minecraft:entity.slime.squish", "minecraft:block.honey_block.slide", "minecraft:entity.slime.attack")
    beat = ("minecraft:entity.warden.heartbeat", "minecraft:entity.warden.heartbeat", "minecraft:entity.warden.sonic_boom")
    spit = ("minecraft:entity.llama.ambient", "minecraft:entity.slime.squish_small", "minecraft:entity.llama.spit")
    # ---- the Drafted Halls
    atk("plinthguard", "block_fist", 15, 6, 3, 6, 20, 3.0, 100, 1.2, 18, 0.9, (0, 3.2), 40, 34, sounds=stone)
    atk("plinthguard", "foundation_stomp", 20, 7, 3, 8, 28, 4.0, 360, 1.3, 24, 1.1, (0, 3.6), 22, 110, parry=False, ground=True, sounds=heavy)
    atk("calliper", "point_jab", 8, 5, 3, 4, 12, 2.8, 50, 0.9, 7, 0.2, (0, 3), 40, 24, lunge=0.5, chain="point_cross", sounds=tick)
    atk("calliper", "point_cross", 6, 4, 3, 5, 18, 2.8, 100, 1.0, 9, 0.3, (0, 3), 0, 24, lunge=0.4, sounds=tick)
    atk("calliper", "measured_leap", 13, 7, 7, 5, 22, 2.4, 110, 1.2, 14, 0.5, (4, 10), 30, 80, sounds=tick)
    atk("orvane", "compass_sweep", 14, 6, 3, 6, 14, 5.2, 150, 1.0, 15, 0.8, (0, 5.4), 38, 32, chain="ruler_fall", sounds=stone)
    atk("orvane", "ruler_fall", 11, 6, 3, 8, 26, 5.6, 60, 1.35, 22, 0.8, (0, 5.6), 0, 50, sounds=heavy)
    atk("orvane", "straight_line", 16, 7, 3, 7, 22, 1.5, 40, 0.0, 0, 0.0, (4, 24), 34, 80, parry=False, sounds=chalk)
    atk("orvane", "drawn_circle", 18, 8, 3, 8, 26, 1.5, 40, 0.0, 0, 0.0, (0, 20), 26, 150, parry=False, sounds=chalk)
    atk("orvane", "raise_walls", 18, 8, 3, 8, 22, 1.5, 40, 0.0, 0, 0.0, (3, 24), 22, 240, parry=False, sounds=chalk)
    atk("orvane", "redraft", 24, 8, 4, 10, 30, 1.0, 20, 0.0, 0, 0.0, (0, 30), 30, 260, parry=False, phase=2, sounds=chalk)
    # ---- the Relic Tomb
    atk("urnling", "lid_bite", 9, 5, 3, 4, 14, 2.0, 90, 0.9, 7, 0.3, (0, 2.4), 40, 26, lunge=0.5, sounds=pot)
    atk("gilt_warden", "halberd_sweep", 14, 6, 3, 6, 16, 3.8, 130, 1.0, 14, 0.6, (0, 4), 40, 32, chain="halberd_fall", sounds=tomb)
    atk("gilt_warden", "halberd_fall", 11, 6, 3, 7, 24, 4.0, 50, 1.3, 18, 0.7, (0, 4.2), 0, 40, sounds=tomb)
    atk("gilt_warden", "tomb_thrust", 13, 7, 4, 6, 22, 4.2, 40, 1.15, 14, 0.8, (3, 7), 26, 70, lunge=1.3, sounds=tomb)
    atk("merrakhen", "sceptre_sweep", 14, 6, 3, 6, 14, 5.0, 140, 1.0, 14, 0.8, (0, 5.2), 36, 34, chain="sceptre_back", sounds=tomb)
    atk("merrakhen", "sceptre_back", 9, 5, 3, 7, 22, 5.0, 140, 1.05, 15, 0.8, (0, 5.2), 0, 40, sounds=tomb)
    atk("merrakhen", "lid_slam", 19, 7, 3, 8, 28, 5.4, 360, 1.3, 24, 1.2, (0, 5), 24, 110, parry=False, ground=True, sounds=heavy)
    atk("merrakhen", "relic_volley", 15, 7, 2, 7, 20, 1.5, 40, 0.0, 0, 0.0, (5, 24), 32, 80, sounds=song)
    atk("merrakhen", "wake_the_court", 22, 8, 4, 10, 24, 1.0, 20, 0.0, 0, 0.0, (0, 30), 18, 420, parry=False, sounds=tomb)
    atk("merrakhen", "falling_treasure", 20, 8, 4, 10, 26, 1.0, 20, 0.0, 0, 0.0, (0, 26), 30, 220, parry=False, phase=2, sounds=song)
    # ---- the Last Playhouse
    atk("stringling", "wooden_flail", 9, 5, 3, 4, 14, 2.3, 110, 0.9, 7, 0.3, (0, 2.6), 40, 26, lunge=0.4, sounds=wood)
    atk("stringling", "jerked_lunge", 12, 6, 6, 5, 20, 2.0, 100, 1.1, 10, 0.5, (3, 8), 26, 70, sounds=wood)
    atk("understudy", "stage_rapier", 7, 5, 3, 3, 9, 3.0, 45, 0.8, 7, 0.2, (0, 3.2), 40, 22, lunge=0.7, chain="stage_flourish", sounds=wood)
    atk("understudy", "stage_flourish", 7, 4, 3, 5, 18, 2.8, 140, 0.95, 9, 0.4, (0, 3.2), 0, 24, lunge=0.3, sounds=wood)
    atk("understudy", "false_bow", 16, 9, 5, 6, 22, 3.0, 70, 1.4, 16, 0.6, (3, 9), 24, 110, lunge=1.8, sounds=wood)
    atk("corvelle", "finger_rake", 12, 6, 3, 5, 12, 4.6, 130, 0.9, 12, 0.5, (0, 4.8), 38, 32, chain="finger_rake_back", sounds=wood)
    atk("corvelle", "finger_rake_back", 9, 5, 3, 7, 22, 4.6, 130, 1.0, 13, 0.6, (0, 4.8), 0, 40, sounds=wood)
    atk("corvelle", "string_pull", 16, 8, 4, 8, 24, 1.5, 40, 0.0, 0, 0.0, (5, 20), 28, 150, parry=False, sounds=song)
    atk("corvelle", "spotlight", 14, 8, 3, 8, 22, 1.5, 40, 0.0, 0, 0.0, (3, 24), 34, 100, parry=False, sounds=song)
    atk("corvelle", "enter_the_cast", 22, 8, 4, 10, 24, 1.0, 20, 0.0, 0, 0.0, (0, 30), 20, 380, parry=False, sounds=song)
    atk("corvelle", "curtain_fall", 22, 8, 4, 10, 28, 1.0, 20, 0.0, 0, 0.0, (0, 26), 32, 240, parry=False, phase=2, sounds=song)
    # ---- the Swallowed Deep
    atk("palecell", "engulf", 11, 5, 6, 4, 18, 1.8, 140, 0.9, 6, 0.0, (0, 4), 40, 34, sounds=wet)
    atk("lashworm", "whip", 13, 6, 3, 5, 16, 5.0, 100, 1.05, 10, 0.7, (0, 5.2), 40, 32, sounds=wet)
    atk("lashworm", "bile_spit", 15, 7, 2, 6, 22, 1.5, 40, 0.0, 0, 0.0, (5, 16), 30, 70, sounds=spit)
    atk("ghorrum", "artery_lash", 14, 6, 3, 6, 14, 8.6, 130, 1.0, 15, 0.9, (0, 8.8), 40, 32, chain="artery_crush", sounds=wet)
    atk("ghorrum", "artery_crush", 12, 6, 3, 8, 24, 8.8, 70, 1.35, 22, 0.8, (0, 9), 0, 50, sounds=heavy)
    atk("ghorrum", "heartbeat", 18, 8, 3, 8, 26, 1.0, 20, 0.0, 0, 0.0, (0, 40), 26, 130, parry=False, sounds=beat)
    atk("ghorrum", "bile_volley", 16, 7, 2, 8, 22, 1.5, 40, 0.0, 0, 0.0, (7, 44), 34, 70, sounds=spit)
    atk("ghorrum", "white_tide", 22, 8, 4, 10, 24, 1.0, 20, 0.0, 0, 0.0, (0, 44), 18, 360, parry=False, sounds=wet)
    atk("ghorrum", "vein_burst", 20, 8, 4, 10, 26, 1.0, 20, 0.0, 0, 0.0, (4, 44), 32, 180, parry=False, sounds=wet)


def data():
    lf = A / "lang/en_us.json"
    lang = json.loads(lf.read_text(encoding="utf-8"))
    before = dict(lang)
    ok = [{"condition": "minecraft:survives_explosion"}]
    for n, label in {**CUBES, **SHAPED}.items():
        lang.setdefault(f"block.projectzero.{n}", label)
        if n in ("burial_urn", "drawn_wall"): continue
        dump(D / f"projectzero/loot_table/blocks/{n}.json", {"type": "minecraft:block", "pools": [{"rolls": 1, "entries": [{"type": "minecraft:item", "name": P + n}], "conditions": ok}]})
    silk = {"condition": "minecraft:match_tool", "predicate": {"predicates": {"minecraft:enchantments": [{"enchantments": "minecraft:silk_touch", "levels": {"min": 1}}]}}}
    entries = [{"type": "minecraft:item", "name": i, "weight": w, "functions": [{"function": "minecraft:set_count", "count": {"type": "minecraft:uniform", "min": a, "max": b}}]}
               for i, w, a, b in (("minecraft:gold_nugget", 6, 2, 7), ("minecraft:bone", 4, 1, 2), (P + "gilt_shard", 2, 1, 1), (P + "mana_crystal_shard", 2, 1, 1), ("minecraft:lapis_lazuli", 2, 1, 4), ("minecraft:emerald", 1, 1, 1))]
    entries.append({"type": "minecraft:empty", "weight": 6})
    dump(D / "projectzero/loot_table/blocks/burial_urn.json", {"type": "minecraft:block", "pools": [
        {"rolls": 1, "entries": [{"type": "minecraft:item", "name": P + "burial_urn"}], "conditions": [silk]},
        {"rolls": 1, "entries": entries, "conditions": [{"condition": "minecraft:inverted", "term": silk}]}]})
    dump(D / "projectzero/loot_table/blocks/drawn_wall.json", {"type": "minecraft:block"})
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
    for mob, item, lo, hi in (("plinthguard", "draft_brass", 1, 2), ("calliper", "draft_brass", 0, 2), ("orvane", "drafters_compass", 1, 2), ("urnling", "gilt_shard", 0, 1),
                              ("gilt_warden", "gilt_shard", 1, 2), ("merrakhen", "kings_seal", 1, 2), ("stringling", "puppet_string", 0, 1), ("understudy", "puppet_string", 1, 2),
                              ("corvelle", "maestra_mask", 1, 2), ("palecell", "pale_jelly", 0, 1), ("lashworm", "pale_jelly", 1, 2), ("ghorrum", "heart_valve", 2, 3)):
        dump(D / f"projectzero/loot_table/entities/{mob}.json", {"type": "minecraft:entity", "pools": [{"rolls": 1, "entries": [{"type": "minecraft:item", "name": P + item, "functions": [
            {"function": "minecraft:set_count", "count": {"type": "minecraft:uniform", "min": lo, "max": hi}},
            {"function": "minecraft:enchanted_count_increase", "enchantment": "minecraft:looting", "count": {"type": "minecraft:uniform", "min": 0, "max": 1}}]}]}]})
    bosses = [P + m for m in ("orvane", "merrakhen", "corvelle", "ghorrum")]
    add_tag(D / "projectzero/tags/entity_type/gate_monsters.json", [P + m for m in MOBS])
    add_tag(D / "projectzero/tags/entity_type/bosses.json", bosses)
    add_tag(D / "forge/tags/entity_type/bosses.json", bosses)
    add_tag(D / "minecraft/tags/entity_type/fall_damage_immune.json", [P + m for m in ("calliper", "corvelle", "palecell")])
    # Loot that is meant to be broken open inside a gate.
    add_tag(D / "projectzero/tags/block/instance_breakable.json", [P + b for b in ("burial_urn", "drawn_wall", "silk_cocoon", "brood_egg")])
    mine = D / "minecraft/tags/block/mineable"
    add_tag(mine / "pickaxe.json", [P + b for b in ("draft_stone", "draft_tile", "chalk_tile", "plan_lamp", "spike_trap", "trip_tile", "dart_wall", "burial_stone", "gilt_relief", "votive_lamp",
                                                    "relic_pedestal", "limelight", "footlight", "rib_bone")])
    add_tag(mine / "axe.json", [P + b for b in ("stage_boards", "velvet_drape", "playhouse_panel", "theatre_seat", "hung_puppet")])
    add_tag(mine / "hoe.json", [P + b for b in ("gullet_flesh", "pulse_vein", "bile_sac")])
    p = P
    recipe("compass_from_draft_brass", [" B ", "BRB", " B "], {"B": p + "draft_brass", "R": "minecraft:redstone"}, "minecraft:compass")
    recipe("draft_stone", ["SSS", "SBS", "SSS"], {"S": "minecraft:stone_bricks", "B": p + "draft_brass"}, p + "draft_stone", 16)
    recipe("draft_tile", ["SS", "SS"], {"S": p + "draft_stone"}, p + "draft_tile", 4)
    recipe("spike_trap", ["III", "BTB"], {"I": "minecraft:iron_ingot", "B": p + "draft_brass", "T": p + "draft_tile"}, p + "spike_trap", 2)
    recipe("trip_tile", ["T", "B", "R"], {"T": p + "draft_tile", "B": p + "draft_brass", "R": "minecraft:redstone"}, p + "trip_tile", 2)
    recipe("dart_wall", ["SSS", "SDS", "SBS"], {"S": p + "draft_stone", "D": "minecraft:dispenser", "B": p + "draft_brass"}, p + "dart_wall")
    recipe("plan_lamp", ["GLG", "LCL", "GLG"], {"G": "minecraft:glowstone_dust", "L": "minecraft:blue_stained_glass", "C": p + "drafters_compass"}, p + "plan_lamp", 12)
    recipe("chalk_tile", ["T", "G"], {"T": p + "draft_tile", "G": "minecraft:glow_ink_sac"}, p + "chalk_tile")
    recipe("lodestone_from_drafters_compass", ["SSS", "SCS", "SSS"], {"S": "minecraft:chiseled_stone_bricks", "C": p + "drafters_compass"}, "minecraft:lodestone")
    recipe("golden_apple_from_gilt_shards", ["SSS", "SAS", "SSS"], {"S": p + "gilt_shard", "A": "minecraft:apple"}, "minecraft:golden_apple")
    recipe("burial_stone", ["SDS", "DGD", "SDS"], {"S": "minecraft:deepslate_bricks", "D": "minecraft:dark_prismarine", "G": p + "gilt_shard"}, p + "burial_stone", 16)
    recipe("gilt_relief", ["GSG", "SBS", "GSG"], {"G": "minecraft:gold_nugget", "S": p + "gilt_shard", "B": p + "burial_stone"}, p + "gilt_relief", 4)
    recipe("votive_lamp", ["NTN", "TST", "NTN"], {"N": "minecraft:gold_nugget", "T": "minecraft:torch", "S": p + "kings_seal"}, p + "votive_lamp", 12)
    recipe("helmet_from_kings_seal", ["GSG", "G G"], {"G": "minecraft:gold_ingot", "S": p + "kings_seal"}, "minecraft:golden_helmet", 1, {"minecraft:enchantments": {"levels": {"minecraft:protection": 5, "minecraft:unbreaking": 4}}})
    recipe("lead_from_puppet_string", ["SS ", "SS ", "  S"], {"S": p + "puppet_string"}, "minecraft:lead", 3)
    recipe("hung_puppet", ["S", "P", "W"], {"S": p + "puppet_string", "P": "minecraft:armor_stand", "W": "minecraft:yellow_wool"}, p + "hung_puppet")
    recipe("velvet_drape", ["WWW", "WSW", "WWW"], {"W": "minecraft:red_wool", "S": p + "puppet_string"}, p + "velvet_drape", 8)
    recipe("theatre_seat", ["V  ", "VVV", "P P"], {"V": p + "velvet_drape", "P": "minecraft:dark_oak_planks"}, p + "theatre_seat", 2)
    recipe("limelight", ["GNG", "NMN", "GNG"], {"G": "minecraft:glowstone", "N": "minecraft:gold_nugget", "M": p + "maestra_mask"}, p + "limelight", 12)
    recipe("footlight", ["NNN", "NLN"], {"N": "minecraft:copper_ingot", "L": "minecraft:lantern"}, p + "footlight", 2)
    recipe("stage_boards", ["PP", "PP"], {"P": "minecraft:stripped_jungle_log"}, p + "stage_boards", 8)
    recipe("playhouse_panel", ["NPN", "PGP", "NPN"], {"N": "minecraft:gold_nugget", "P": "minecraft:dark_oak_planks", "G": "minecraft:green_dye"}, p + "playhouse_panel", 8)
    recipe("slime_ball_from_pale_jelly", ["J"], {"J": p + "pale_jelly"}, "minecraft:slime_ball", 2)
    recipe("healing_splash_from_heart_valve", ["GVG", " B "], {"G": "minecraft:gunpowder", "V": p + "heart_valve", "B": "minecraft:glass_bottle"}, "minecraft:splash_potion", 1, {"minecraft:potion_contents": {"potion": "minecraft:strong_healing"}})
    recipe("pulse_vein", ["FFF", "FVF", "FFF"], {"F": p + "gullet_flesh", "V": p + "heart_valve"}, p + "pulse_vein", 8)
    recipe("gullet_flesh", ["RJR", "JRJ", "RJR"], {"R": "minecraft:rotten_flesh", "J": p + "pale_jelly"}, p + "gullet_flesh", 8)


if __name__ == "__main__":
    for f in (draft_stone, draft_tile, chalk_tile, plan_lamp, spike_trap, trip_tile, dart_wall, drawn_wall, burial_stone, gilt_relief, votive_lamp, burial_urn, relic,
              stage_boards, velvet_drape, playhouse_panel, limelight, footlight, theatre_seat, hung_puppet, gullet_flesh, pulse_vein, rib_bone, bile_sac, bile_pool, villi,
              parts, models, attacks, data): f()
