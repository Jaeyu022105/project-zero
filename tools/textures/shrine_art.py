"""Blocks, item icons, hermit skins, texts and data of the shrines, sealed blades and hidden guardians (DESIGN-DOCUMENT §28, §32e, §32f).

Usage from the repo root:  python tools/textures/shrine_art.py [--preview out.png]     then  python tools/textures/items_3d.py
The two swords themselves are in blades_3d.py, the 3D items in items_3d.py, the creatures in tools/mobs/shrine_beasts.py.
"""
import json
import math
import random
import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).parent))
from den_blocks import A, D, P, add_tag, box, canvas, dump, field, mix, model, put, ramp, save  # noqa: E402
from den_blocks_2 import held, spun  # noqa: E402
from shrine_texts import LINES  # noqa: E402

TURN = {"north": 0, "east": 90, "south": 180, "west": 270}


def clamp(v, lo=0, hi=4): return max(lo, min(hi, int(v)))


def every(fn):
    im = canvas()
    for y in range(16):
        for x in range(16):
            c = fn(x, y)
            if c is not None: put(im, x, y, c)
    return im


# ---------------------------------------------------------------- block pictures

def heart_moss():
    """The Sleeper's stone: river rock with moss creeping from above and a rune cut like a shell's rings."""
    n, m, st, ms = field(601, 4), field(602, 8), ramp((118, 124, 112)), ramp((86, 128, 62))
    def px(x, y):
        r = math.hypot(x - 7.5, (y - 9) * 1.15)
        if abs(r - 5) < 0.55 or abs(r - 2.4) < 0.5: return (150, 236, 190) if n(y, x) > 0.4 else (92, 190, 150)
        if y < 3 + m(x, 0) * 6 and n(x, y) > 0.25: return ms[clamp(1 + n(x, y) * 4)]
        return st[clamp(1 + n(x, y) * 3 - (y == 15) + (x == 0))]
    save("heart_moss", every(px))


def heart_moss_top():
    n, ms = field(603, 4), ramp((92, 136, 66))
    im = every(lambda x, y: ms[clamp(n(x, y) * 5)])
    for x, y in ((3, 4), (10, 2), (12, 11), (5, 12), (8, 7)):
        put(im, x, y, (232, 226, 180)); put(im, x + 1, y, (214, 190, 120)); put(im, x, y + 1, (70, 104, 50))
    save("heart_moss_top", im)


def heart_whale():
    """Sea-worn pale stone with a slow wave pattern and lantern spots along it, like the whale's own flank."""
    n, st = field(604, 8), ramp((86, 120, 142))
    def px(x, y):
        w = (y + 2.2 * math.sin(x / 16 * math.tau)) % 5.333
        return st[clamp((3.4 if w < 1 else 1.0 if w > 4.4 else 2) + (n(x, y) - 0.5) * 1.6)]
    im = every(px)
    for x, y in ((2, 3), (6, 5), (10, 3), (14, 2), (4, 9), (8, 11), (12, 9), (1, 14), (11, 14)):
        put(im, x, y, (190, 255, 240)); put(im, x + 1, y, (96, 206, 206))
    save("heart_whale", im)


def heart_whale_top():
    n, st = field(605, 4), ramp((102, 138, 156))
    def px(x, y):
        a = math.atan2(y - 7.5, x - 7.5); r = math.hypot(x - 7.5, y - 7.5)
        s = (r - a / math.tau * 5) % 5
        return (150, 240, 232) if s < 0.8 and r < 7.4 else st[clamp(1 + n(x, y) * 3 + (r > 7.4))]
    save("heart_whale_top", every(px))


def heart_cloud():
    """White marble with cloud scrolls, and four claw strokes of pale blue light across it."""
    n, st = field(606, 8), ramp((206, 210, 220), lo=0.72, hi=1.16)
    def px(x, y):
        for k in range(4):
            c = 2.2 + k * 3.4 + (15 - y) * 0.22
            if 3 <= y <= 13 and abs(x - c) < 0.62: return (196, 240, 255) if 5 < y < 11 else (120, 186, 232)
        v = abs(((x * 0.6 + y + n(x, y) * 7) % 8) - 4)
        return st[clamp(1.6 + (v < 0.7) * -1.2 + n(x, y) * 2 + (y == 0) - (y == 15))]
    save("heart_cloud", every(px))


def heart_cloud_top():
    st = ramp((214, 218, 228), lo=0.74, hi=1.14)
    def px(x, y):
        d = max(abs(x - 7.5), abs(y - 7.5))
        if 5 < d < 6: return (128, 192, 236)
        return st[clamp(3 - (d > 7) * 2 + ((x + y) % 5 == 0) * -1 + (x < 3))]
    save("heart_cloud_top", every(px))


def blight_cap():
    """The skin of the bloom: bruise-violet with raised pustules, each with a sick yellow head."""
    n, pal = field(607, 4), ramp((112, 62, 128))
    im = every(lambda x, y: pal[clamp(n(x, y) * 5)])
    for x, y in ((3, 3), (9, 2), (13, 6), (5, 8), (10, 10), (2, 12), (7, 14)):
        for dx, dy in ((0, -1), (-1, 0), (1, 0), (0, 1)): put(im, x + dx, y + dy, pal[4] if dy < 0 or dx < 0 else pal[0])
        put(im, x, y, (216, 214, 96))
    save("blight_cap", im)


def blight_stem():
    n = field(608, 4)
    pal = ramp((150, 134, 110))
    save("blight_stem", every(lambda x, y: (96, 52, 112) if (x * 3 + int(n(0, y) * 4)) % 11 == 0 else pal[clamp(1 + ((x + int(n(x, y) * 3)) % 4) * 0.8 + (y < 2))]))


def blight_gill():
    pal = ramp((166, 92, 150))
    def px(x, y):
        a = math.atan2(y - 7.5, x - 7.5)
        r = math.hypot(x - 7.5, y - 7.5)
        return (218, 214, 110) if r < 1.6 else pal[clamp((math.sin(a * 14) + 1) * 1.6 + (r > 6))]
    save("blight_gill", every(px))


def stake_iron():
    n, pal = field(609, 4), ramp((82, 82, 92))
    rust = ramp((132, 80, 52))
    def px(x, y):
        if y % 6 == 5: return pal[0]
        if n(x, y) > 0.68: return rust[clamp(n(y, x) * 5)]
        return pal[clamp(2 + (x % 8 == 0) * 2 - (x % 8 == 7) * 2 + (y % 6 == 0))]
    save("stake_iron", every(px))


def sun_orb():
    """A small sun: bright grains turning round two darker spots, brightest in a ring."""
    n, m = field(610, 4), field(611, 8)
    pal = [(214, 118, 28), (240, 158, 44), (255, 198, 76), (255, 228, 136), (255, 250, 214)]
    def px(x, y):
        k = 1.2 + n(x, y) * 2.4 + m(x, y) * 1.4
        for cx, cy in ((4, 11), (11, 4)):
            if math.hypot(x - cx, y - cy) < 1.7: k = 0
        return pal[clamp(k)]
    save("sun_orb", every(px))


def record_page():
    """A stone page ruled in close lines of small square writing; the last line stops half way."""
    pal, r = ramp((196, 172, 132)), random.Random(612)
    im = every(lambda x, y: pal[4 if x == 0 or y == 0 else 1 if x == 15 or y == 15 else 3 if (x * 7 + y * 5) % 9 else 2])
    for row, y in enumerate(range(2, 14, 2)):
        for x in range(2, 14 if row < 5 else 7):
            if r.random() < 0.72: put(im, x, y, (86, 66, 46))
    put(im, 8, 12, (224, 176, 74))
    save("record_page", im)


def record_side():
    pal, n = ramp((168, 140, 102)), field(613, 4)
    def px(x, y):
        if y in (2, 13): return (208, 164, 72) if x % 4 else (150, 110, 46)
        if 5 <= y <= 10 and (x + (y - 5) // 2 * 3) % 8 in (0, 1, 2) and y % 2: return pal[0]
        return pal[clamp(1 + n(x, y) * 3)]
    save("record_side", every(px))


def seed_shell():
    """Dark violet glass, split by a crooked crack that shows the small gate light inside."""
    n, pal = field(614, 4), ramp((50, 34, 74), lo=0.5, hi=1.9)
    crack = {(8, 0), (7, 1), (7, 2), (8, 3), (9, 4), (9, 5), (8, 6), (6, 7), (5, 8), (7, 7), (6, 9), (7, 10), (8, 11), (9, 12), (8, 13), (8, 14), (7, 15), (10, 5), (11, 6), (12, 6), (4, 9), (3, 10)}
    def px(x, y):
        if (x, y) in crack: return (214, 160, 255)
        if any((x + dx, y + dy) in crack for dx, dy in ((1, 0), (-1, 0))): return (134, 70, 206)
        return pal[clamp(n(x, y) * 4 + ((x + y) % 7 == 0) * 1.4)]
    save("seed_shell", every(px))


def moon_reflection():
    """The full moon broken into bands by the water, see-through round its edge."""
    im, n = canvas(), field(615, 4)
    for y in range(16):
        slip = round(math.sin(y * 1.35) * 1.3)
        for x in range(16):
            r = math.hypot(x - 7.5 - slip, y - 7.5)
            if r > 7.3 or (y in (4, 9, 13) and abs(x - 7.5) > 2.5 and n(x, y) > 0.35): continue
            c = mix((250, 250, 232), (176, 204, 238), n(x, y) * 0.9 + (r > 6) * 0.4)
            put(im, x, y, c, 235 if r < 5.5 else 150)
    save("moon_reflection", im)


# ---------------------------------------------------------------- block models

def blocks():
    for fn in (heart_moss, heart_moss_top, heart_whale, heart_whale_top, heart_cloud, heart_cloud_top, blight_cap, blight_stem, blight_gill,
               stake_iron, sun_orb, record_page, record_side, seed_shell, moon_reflection): fn()
    kinds = {"moss_shell_sleeper": "moss", "lanternwhale": "whale", "hoarfang": "cloud"}
    # each heart has its own cut: a domed shell, a curling wave, a stepped altar with four claws
    shapes = {
        "moss": [box((0, 0, 0), (16, 5, 16), "#side"), box((1.5, 5, 1.5), (14.5, 9, 14.5), "#side"), box((3.5, 9, 3.5), (12.5, 12, 12.5), "#side"),
                 box((0, 5, 0), (16, 5.6, 16), "#top", "nsewu"), box((1.4, 9, 1.4), (14.6, 9.6, 14.6), "#top", "nsewu"), box((3.4, 12, 3.4), (12.6, 12.7, 12.6), "#top"),
                 box((6.5, 12.7, 6.5), (9.5, 13.6, 9.5), "#side", light=9)],
        "whale": [box((1, 0, 1), (15, 4, 15), "#side"), box((2, 4, 3), (14, 9, 14), "#side"), box((3, 9, 6), (13, 13, 14), "#side"),
                  box((4, 13, 4), (12, 15, 13), "#side"), box((4.5, 11.5, 2), (11.5, 14, 5), "#side"), box((5, 9.5, 1), (11, 12, 3), "#top"),
                  box((1, 4, 1), (15, 4.5, 15), "#top", "nsewu"), box((4, 15, 4), (12, 15.4, 13), "#top", light=9)],
        "cloud": [box((0, 0, 0), (16, 3, 16), "#side"), box((2, 3, 2), (14, 6, 14), "#side"), box((3.5, 6, 3.5), (12.5, 12, 12.5), "#side", light=5),
                  box((2, 12, 2), (14, 14, 14), "#side"), box((2, 14, 2), (14, 14.1, 14), "#top", "u")]
                 + [box((x, 14, 1), (x + 1.4, 17, 3), "#top", rot=((x + 0.7, 14, 2), "x", 22.5), light=9) for x in (2.6, 5.4, 8.6, 11.6)],
    }
    for kind, t in kinds.items():
        model(f"guardian_heart_{t}", {"side": f"heart_{t}", "top": f"heart_{t}_top", "particle": f"heart_{t}"}, shapes[t])
    dump(A / "blockstates/guardian_heart.json", {"variants": {f"facing={f},guardian={k}": {"model": f"{P}block/guardian_heart_{t}", **({"y": y} if y else {})}
         for k, t in kinds.items() for f, y in TURN.items()}})
    held("guardian_heart", "guardian_heart_moss")

    cap = lambda x, y, z, r, h: [box((x - r, y, z - r), (x + r, y + h, z + r), "#cap", "nsewu"), box((x - r, y - 0.02, z - r), (x + r, y, z + r), "#gill", "d", light=8),
                                 box((x - r * 0.62, y + h, z - r * 0.62), (x + r * 0.62, y + h * 1.7, z + r * 0.62), "#cap", "nsewu")]
    model("blight_bloom", {"cap": "blight_cap", "stem": "blight_stem", "gill": "blight_gill", "particle": "blight_cap"},
          [box((6, 0, 6), (10, 8, 10), "#stem", "nsew"), box((5, 0, 5), (11, 1.5, 11), "#stem")] + cap(8, 8, 8, 6, 3)
          + [box((2.2, 0, 10.2), (4.2, 4, 12.2), "#stem", "nsew")] + cap(3.2, 4, 11.2, 2.4, 1.4)
          + [box((11.4, 0, 2.6), (13, 5.4, 4.2), "#stem", "nsew")] + cap(12.2, 5.4, 3.4, 2.6, 1.3)
          + [box((11, 0, 11.6), (12.4, 2.6, 13), "#stem", "nsew")] + cap(11.7, 2.6, 12.3, 1.7, 1.1))
    spun("blight_bloom"); held("blight_bloom")

    model("calf_stake", {"iron": "stake_iron", "particle": "stake_iron", "chain": "minecraft_chain"},
          [box((6, 0, 6), (10, 13, 10), "#iron"), box((5, 13, 5), (11, 15, 11), "#iron"), box((6.8, 0, 4.6), (9.2, 1.6, 11.4), "#iron"), box((4.6, 0, 6.8), (11.4, 1.6, 9.2), "#iron"),
           box((5.4, 8, 5.4), (10.6, 9.4, 10.6), "#iron"), box((10.4, 7.6, 7.4), (13.4, 8.6, 8.6), "#iron"), box((12.6, 5.4, 7.4), (13.6, 8.6, 8.6), "#iron"),
           box((10.4, 5.4, 7.4), (11.2, 7.6, 8.6), "#iron"), box((10.4, 4.6, 7.4), (13.6, 5.4, 8.6), "#iron")])
    f = A / "models/block/calf_stake.json"; d = json.loads(f.read_text()); d["textures"].pop("chain"); dump(f, d)
    spun("calf_stake"); held("calf_stake")

    model("sun_orb", {"all": "sun_orb", "particle": "sun_orb"},
          [box((3, 3, 3), (13, 13, 13), "#all", light=15), box((2, 4.5, 4.5), (14, 11.5, 11.5), "#all", light=15), box((4.5, 2, 4.5), (11.5, 14, 11.5), "#all", light=15),
           box((4.5, 4.5, 2), (11.5, 11.5, 14), "#all", light=15)])
    spun("sun_orb", (0,)); held("sun_orb")

    model("dominion_record", {"page": "record_page", "side": "record_side", "particle": "record_side"},
          [box((2, 0, 4), (14, 3, 12), "#side"), box((3, 3, 5), (13, 5, 11), "#side"),
           {**box((2.5, 5, 7), (13.5, 14, 9), "#side", rot=((8, 5, 8), "x", -22.5)), "faces": {**box((0, 0, 0), (1, 1, 1), "#side")["faces"],
            "north": {"texture": "#page", "uv": [0, 0, 16, 16]}}},
           box((2, 3, 5.4), (3, 9, 10.6), "#side"), box((13, 3, 5.4), (14, 9, 10.6), "#side")])
    spun("dominion_record", (0,)); held("dominion_record")

    model("gate_seed", {"all": "seed_shell", "particle": "seed_shell"},
          [box((5, 0, 5), (11, 9, 11), "#all", light=8), box((3.6, 1.5, 6), (12.4, 6.5, 10), "#all", light=8), box((6, 1.5, 3.6), (10, 6.5, 12.4), "#all", light=8),
           box((6.5, 9, 6.5), (9.5, 10.5, 9.5), "#all", light=12), box((3, 0, 3), (5, 2.4, 5), "#all", rot=((4, 0, 4), "y", 45)), box((11, 0, 10.6), (12.8, 1.8, 12.4), "#all", rot=((12, 0, 12), "y", 22.5))])
    spun("gate_seed"); held("gate_seed")

    model("moon_reflection", {"all": "moon_reflection", "particle": "moon_reflection"},
          [box((0, 0.25, 0), (16, 0.25, 16), "#all", "ud", uv=[0, 0, 16, 16], light=12)], "minecraft:translucent")
    spun("moon_reflection", (0,))
    dump(A / "models/item/moon_reflection.json", {"parent": "minecraft:item/generated", "textures": {"layer0": P + "block/moon_reflection"}})

    # the standing swords are drawn by StandingBladeRenderer; the block model only names what flies off when it is hit
    for name in ("sealed_blade", "unclaimed_blade"):
        dump(A / f"models/block/{name}.json", {"textures": {"particle": P + "block/" + ("stake_iron" if name == "sealed_blade" else "record_side")}})
        dump(A / f"blockstates/{name}.json", {"variants": {"": {"model": f"{P}block/{name}"}}})
    dump(A / "models/item/sealed_blade.json", {"parent": P + "item/graveborn_edge"})


# ---------------------------------------------------------------- item icons

def art(rows, pal):
    im = canvas()
    for y, row in enumerate(rows):
        for x, ch in enumerate(row):
            if ch in pal: put(im, x, y, pal[ch])
    return im


def rim(im, c):
    src = im.copy()
    for y in range(16):
        for x in range(16):
            if src.getpixel((x, y))[3] == 0 and any(0 <= x + a < 16 and 0 <= y + b < 16 and src.getpixel((x + a, y + b))[3] for a, b in ((1, 0), (-1, 0), (0, 1), (0, -1))): put(im, x, y, c)
    return im


def shell_scale():
    st, ms, n = ramp((120, 126, 112)), ramp((90, 136, 62)), field(621, 4)
    def px(x, y):
        w = 6.2 - abs(y - 6) * 0.35 if y < 11 else 6.2 - (y - 10) * 1.35 - 1.4
        if not 1 < y < 15 or abs(x - 7.5) > w: return None
        r = math.hypot(x - 7.5, (y - 9))
        if abs(r - 3) < 0.6: return (150, 240, 196)
        if y < 4 + n(x, 3) * 3: return ms[clamp(1 + n(x, y) * 4)]
        return st[clamp(2 - (x - 7.5) * 0.35 + n(x, y))]
    return rim(every(px), (38, 44, 34))


def whale_song():
    """A spiral shell the colour of deep water with a lantern light in its mouth."""
    pal = ramp((70, 122, 152))
    def px(x, y):
        dx, dy = x - 8.5, y - 7
        r, a = math.hypot(dx, dy), math.atan2(dy, dx)
        lim = 5.6 + (1.4 if dx < 0 and dy > 0 else 0)
        if r > lim: return None
        s = (r - (a + math.pi) / math.tau * 3) % 3
        if x < 6 and y > 8: return (206, 255, 238) if r < 5.2 else (120, 226, 214)
        return pal[clamp(0 if s < 0.7 else 4 if s < 1.4 else 2.5)]
    im = every(px)
    for x, y in ((10, 4), (12, 7), (10, 11), (7, 3)): put(im, x, y, (160, 246, 232))
    for x, y in ((2, 13), (1, 14), (3, 14)): put(im, x, y, (206, 255, 238))
    return rim(im, (18, 34, 52))


def cloud_fang():
    pal = ramp((224, 230, 240), lo=0.62, hi=1.12)
    def px(x, y):
        t = (y - 2) / 12
        if not 0 <= t <= 1: return None
        c, w = 5 + 6.4 * t * t, 3.4 * (1 - t) ** 0.7 + 0.3
        if abs(x - c) > w: return None
        if y < 5: return (122, 178, 226) if (x + y) % 3 else (190, 230, 255)
        return pal[clamp(3.4 - (x - c + w) / (2 * w) * 3)]
    im = every(px)
    for x, y in ((2, 11), (3, 12), (4, 12), (5, 13), (3, 13), (13, 4), (12, 3), (13, 3)): put(im, x, y, (210, 226, 244), 190)
    return rim(im, (52, 66, 98))


def aurieth_wing_blade():
    """One of her wing blades: a long feather beaten out of gold, its edge ground sharp."""
    pal = ramp((222, 176, 74))
    im = canvas()
    for i in range(14):
        x, y = 1.5 + i * 0.95, 14 - i * 0.95 - math.sin(i / 13 * math.pi) * 1.6
        w = 2.4 * math.sin(min(1, (i + 1.5) / 6) * math.pi / 2) * (1 if i < 9 else (14 - i) / 5)
        for k in range(-3, 4):
            if abs(k) <= w: put(im, round(x + k * 0.7), round(y + k * 0.7), (255, 246, 206) if k <= -w + 0.8 else pal[clamp(3 - k + (i % 3 == 0) * -1)])
    for i in range(12): put(im, round(2 + i * 0.95), round(13.6 - i * 0.95 - math.sin(i / 13 * math.pi) * 1.6), pal[0] if i % 2 else pal[1])
    return rim(im, (74, 46, 18))


def legion_core():
    """The heart stone of a Warden Legion golem: a sandstone cube with a square lamp set in it."""
    st, n = ramp((186, 150, 104)), field(625, 4)
    def px(x, y):
        if not (2 <= x <= 13 and 2 <= y <= 13) or (x in (2, 13) and y in (2, 13)): return None
        d = max(abs(x - 7.5), abs(y - 7.5))
        if d < 2: return (206, 246, 255) if d < 1 else (92, 196, 240)
        if d < 3: return (44, 58, 76)
        if d < 4 and (x + y) % 2: return (214, 168, 74)
        return st[clamp(2 + (y < 4) * 2 - (y > 11) - (x > 11) + (n(x, y) > 0.6) - (n(x, y) < 0.3))]
    return rim(every(px), (56, 38, 26))


def crag_horn():
    pal = ramp((176, 144, 104))
    im = canvas()
    for i in range(40):
        t = i / 39
        a = math.pi * (0.9 + 0.95 * t)
        x, y, r = 6.6 + 5 * math.cos(a), 10.2 + 6 * math.sin(a), 0.4 + 2.5 * t
        for dy in range(-3, 4):
            for dx in range(-3, 4):
                if math.hypot(dx, dy) <= r: put(im, round(x + dx), round(y + dy), pal[clamp(3 - (dx + dy) * 0.6 - (i % 7 < 2) * 1.4)])
    for x, y in ((9, 11), (10, 11), (11, 11), (12, 11), (13, 11), (9, 12), (10, 12), (11, 12), (12, 12), (13, 12)): put(im, x, y, (196, 156, 74) if y == 11 else (124, 90, 38))
    for x, y in ((2, 12), (3, 13), (4, 14), (5, 14), (6, 14), (7, 13), (8, 13)): put(im, x, y, (150, 60, 46))
    return rim(im, (48, 34, 24))


def cliffroot_tonic():
    clay = ramp((164, 100, 68))
    def px(x, y):
        if 6 <= x <= 9 and 1 <= y <= 2: return (120, 84, 50) if y == 1 else (92, 62, 38)
        if 6 <= x <= 9 and 3 <= y <= 4: return clay[clamp(4 - (x - 6))]
        r = math.hypot((x - 7.5) / 1.05, y - 9.6)
        if r > 5: return None
        if 8 <= y <= 10: return (222, 208, 162) if (x + y) % 5 else (112, 140, 72)
        return clay[clamp(3.6 - (x - 3) * 0.32 - (y > 12))]
    im = every(px)
    for x, y in ((11, 2), (12, 1), (12, 3), (13, 2), (10, 4), (11, 5)): put(im, x, y, (110, 160, 74) if x > 11 else (142, 112, 74))
    return rim(im, (50, 28, 24))


ICONS = dict(shell_scale=shell_scale, whale_song=whale_song, cloud_fang=cloud_fang, aurieth_wing_blade=aurieth_wing_blade, legion_core=legion_core,
             crag_horn=crag_horn, cliffroot_tonic=cliffroot_tonic)


def icons():
    for n, fn in ICONS.items():
        save(n, fn(), item=True)
        f = A / f"models/item/{n}.json"
        if not f.exists(): dump(f, {"parent": "minecraft:item/generated", "textures": {"layer0": f"{P}item/{n}"}})
    for n in ("aurieth", "legion_warden", "legion_captain", "crag_hermit"): dump(A / f"models/item/{n}_spawn_egg.json", {"parent": "minecraft:item/template_spawn_egg"})
    # the blessing: an open palm with a small sun over it (18x18 like every effect icon)
    from PIL import Image
    im = Image.new("RGBA", (18, 18), (0, 0, 0, 0))
    def p(x, y, c): im.putpixel((x, y), (*c, 255))
    for y in range(18):
        for x in range(18):
            r = math.hypot(x - 8.5, y - 5.5)
            if r < 3.2: p(x, y, (255, 250, 210) if r < 1.8 else (255, 204, 84))
    for x, y in ((8, 0), (9, 0), (3, 5), (14, 5), (4, 1), (13, 1), (5, 2), (12, 2)): p(x, y, (255, 182, 60))
    for y, a, b in ((11, 2, 3), (11, 14, 15), (12, 2, 4), (12, 13, 15), (13, 3, 14), (14, 4, 13), (15, 5, 12), (16, 7, 10)):
        for x in range(a, b + 1): p(x, y, (214, 178, 130) if y < 14 else (168, 126, 88))
    f = A / "textures/mob_effect/sun_blessing.png"; f.parent.mkdir(parents=True, exist_ok=True); im.save(f)


# ---------------------------------------------------------------- the hermits

def hermits():
    from pz_art import save as keep
    from townsfolk_skins import SKIN_TONES, Npc, belt, gloves, head, hexc, person, ramp3, shirt, tone, trousers, vest
    out = {}

    def base(seed, age, skin, look):
        _, _, _, _, _, l = person(seed, slim=False, age=age)
        l.update(look)
        return Npc(False, seed), tone(SKIN_TONES[skin]), l
    # the hunter: a goat-hide coat with the hair out, a bone toggle row, a red cord across the chest
    s, sk, l = base(8101, 2, 3, dict(style="crop", beard="full", mouth="flat", brow="heavy", scar=True))
    shirt(s, hexc("6d5a45"), "full", sk); vest(s, hexc("a8957a"), trim=hexc("d8ccb4"), buttons=hexc("efe6d0"))
    s.sprinkle("jacket", ("front", "back", "left", "right"), hexc("cbbca0"), 0.24)
    for i in range(8): s.rect("jacket", "front", i, 1 + i, i, 1 + i, hexc("8e2f26"))
    for a in ("rarm", "larm"): s.bands(a, 7, 10, hexc("4b3a2b")); s.bands(a, 0, 2, hexc("bcae92"))
    belt(s, hexc("3a2a1e"), row=9, buckle=hexc("d8ccb4")); gloves(s, hexc("4a3626"), 11); trousers(s, hexc("4a4034"), hexc("2c2018"), 7)
    head(s, sk, ramp3(hexc("6a4a30")), hexc("4a5a3a"), l); out["hunter"] = s
    # the herbalist: a moss-green robe with a sash of drying roots, stained hands, white hair
    s, sk, l = base(8202, 2, 5, dict(style="long", beard="none", mouth="smile", brow="arched", scar=False))
    shirt(s, hexc("d6cbb0"), "full", sk); vest(s, hexc("55683c"), trim=hexc("33401f"), buttons=hexc("c9a24a"))
    for y, c in ((3, "8a5a34"), (4, "c9b27a"), (5, "7c9a4a")): s.bands("jacket", y, y, hexc(c), faces=("front", "back"))
    s.sprinkle("jacket", ("front", "back"), hexc("9fb86a"), 0.12, rows=(6, 11))
    for a in ("rarm", "larm"): s.bands(a, 5, 8, hexc("61754a")); s.bands(a, 9, 9, hexc("33401f"))
    belt(s, hexc("6a4a2c"), row=8, buckle=hexc("7c9a4a")); trousers(s, hexc("4d5a38"), hexc("3a2c20"), 8)
    head(s, sk, ramp3(hexc("d6d2c8")), hexc("5a4632"), l); out["herbalist"] = s
    # the cartographer: a long blue-grey coat with a map strap, ink on the cuffs, brass on the lapel
    s, sk, l = base(8303, 1, 1, dict(style="side", beard="goatee", mouth="flat", brow="thin", scar=False))
    shirt(s, hexc("e6dfcc"), "full", sk); vest(s, hexc("3f4f66"), trim=hexc("c9a24a"), buttons=hexc("e0c070"))
    for i in range(8): s.rect("jacket", "front", 7 - i, 1 + i, 7 - i, 1 + i, hexc("9a7a4c")); s.rect("jacket", "back", i, 1 + i, i, 1 + i, hexc("9a7a4c"))
    s.rect("jacket", "back", 1, 6, 6, 9, hexc("e2d6b4")); s.rect("jacket", "back", 1, 7, 6, 7, hexc("a88a5a"))
    for a in ("rarm", "larm"): s.bands(a, 0, 9, hexc("465872")); s.bands(a, 9, 9, hexc("1f2430"))
    belt(s, hexc("54402c"), row=9, buckle=hexc("c9a24a")); trousers(s, hexc("35312c"), hexc("241c16"), 6)
    head(s, sk, ramp3(hexc("2c2420")), hexc("35608a"), l); out["cartographer"] = s
    pics = {}
    for k, s in out.items():
        im = s.finish(); pics["hermit_" + k] = (im, False)
        keep(im, A / f"textures/entity/shrine/hermit_{k}.png")
    return pics


# ---------------------------------------------------------------- data

def atk(mob, name, windup, signal, strike, end, recover, reach, arc, damage, poise, kb, rng, weight, cd, parry=True, lunge=0.0, ground=False, phase=1, ripple=None, sounds=None):
    o = {"type": "melee", "windup": windup, "signal": signal, "strike": strike, "end_pose": end, "recover": recover, "reach": reach, "arc": arc,
         "damage": damage, "poise_damage": poise, "knockback": kb, "parryable": parry, "ground_only": ground, "lunge": lunge,
         "min_range": rng[0], "max_range": rng[1], "weight": weight, "cooldown": cd, "min_phase": phase}
    if ripple: o["ripple"] = ripple
    m = "minecraft:"
    s = [m + x for x in sounds]
    o["sounds"] = {"windup": s[0], "signal": s[1], "strike": s[2], "impact": m + (sounds[3] if len(sounds) > 3 else "entity.player.attack.strong")}
    dump(D / f"projectzero/enemy_attacks/{mob}/{name}.json", o)


def attacks():
    wing = ("entity.ender_dragon.flap", "block.amethyst_block.chime", "entity.player.attack.sweep")
    light = ("block.beacon.ambient", "block.amethyst_block.resonate", "item.trident.throw")
    hands = ("block.deepslate.step", "block.anvil.land", "entity.generic.explode")
    a = "aurieth"
    atk(a, "low_wing", 18, 7, 4, 9, 22, 8.6, 190, 0.9, 16, 1.0, (0, 8), 30, 60, parry=False, ground=True, sounds=wing)       # jump it
    atk(a, "high_wing", 16, 7, 4, 8, 20, 8.2, 170, 1.0, 16, 0.8, (0, 7.6), 30, 50, sounds=wing)                              # parry it
    atk(a, "step_breaker", 24, 9, 4, 12, 30, 5.4, 360, 1.4, 26, 1.1, (5, 18), 22, 170, parry=False, lunge=1.4, ripple=7.0, sounds=("entity.phantom.swoop", "block.bell.use", "entity.generic.explode"))
    atk(a, "light_lances", 20, 8, 6, 8, 18, 0.1, 10, 0.0, 0, 0.0, (6, 30), 24, 110, parry=False, sounds=light)
    atk(a, "feather_fan", 18, 7, 6, 8, 18, 0.1, 10, 0.0, 0, 0.0, (4, 24), 20, 130, parry=False, sounds=("entity.ender_dragon.flap", "block.amethyst_block.resonate", "entity.evoker_fangs.attack"))
    atk(a, "halo_rain", 30, 10, 8, 14, 26, 0.1, 10, 0.0, 0, 0.0, (0, 34), 14, 340, parry=False, sounds=("block.beacon.activate", "block.bell.resonate", "block.amethyst_block.break"))
    atk(a, "blade_raised", 26, 9, 4, 14, 34, 11.0, 34, 1.7, 34, 1.2, (0, 13), 34, 120, parry=False, phase=2, ripple=9.0, sounds=hands)
    atk(a, "blade_turned", 24, 9, 6, 12, 30, 11.0, 210, 1.4, 28, 1.6, (0, 10), 30, 130, parry=False, phase=2, sounds=("block.deepslate.step", "block.anvil.land", "entity.player.attack.sweep"))
    atk(a, "closing_hands", 22, 8, 10, 12, 30, 0.1, 10, 0.0, 0, 0.0, (3, 18), 26, 170, parry=False, phase=2, sounds=hands)
    stone = ("block.deepslate.step", "block.anvil.land", "entity.player.attack.sweep")
    w = "legion_warden"
    atk(w, "rank_thrust", 16, 6, 3, 7, 18, 4.3, 40, 0.95, 14, 0.7, (0, 4.6), 34, 34, lunge=0.6, sounds=stone)
    atk(w, "halberd_sweep", 18, 7, 4, 8, 22, 3.9, 180, 0.9, 14, 0.9, (0, 3.6), 26, 60, sounds=stone)
    atk(w, "halberd_fall", 22, 8, 3, 10, 28, 4.2, 50, 1.35, 22, 0.8, (0, 4), 22, 90, parry=False, ripple=3.0, sounds=("block.deepslate.step", "block.anvil.land", "entity.generic.explode"))
    c = "legion_captain"
    atk(c, "halberd_thrust", 16, 6, 3, 7, 18, 5.2, 40, 1.0, 16, 0.8, (0, 5.4), 30, 34, lunge=0.7, sounds=stone)
    atk(c, "halberd_sweep", 18, 7, 4, 8, 22, 4.8, 200, 0.95, 16, 1.0, (0, 4.4), 26, 60, sounds=stone)
    atk(c, "shield_ram", 14, 6, 5, 7, 22, 3.0, 90, 0.8, 26, 1.8, (2, 8), 24, 100, lunge=1.6, sounds=("block.deepslate.step", "block.anvil.land", "item.shield.block"))
    atk(c, "ground_order", 26, 9, 3, 12, 32, 5.6, 360, 1.3, 26, 1.0, (0, 6), 18, 180, parry=False, ground=True, ripple=6.0, sounds=("block.bell.use", "block.anvil.land", "entity.generic.explode"))


def drops(mob, item, lo, hi, chance=None):
    e = {"type": "minecraft:item", "name": P + item, "functions": [{"function": "minecraft:set_count", "count": {"type": "minecraft:uniform", "min": lo, "max": hi}},
         {"function": "minecraft:enchanted_count_increase", "enchantment": "minecraft:looting", "count": {"type": "minecraft:uniform", "min": 0, "max": 1}}]}
    pool = {"rolls": 1, "entries": [e]}
    if chance: pool["conditions"] = [{"condition": "minecraft:random_chance", "chance": chance}]
    dump(D / f"projectzero/loot_table/entities/{mob}.json", {"type": "minecraft:entity", "pools": [pool]})


def data():
    lf = A / "lang/en_us.json"
    lang = json.loads(lf.read_text(encoding="utf-8"))
    if any(lang.get(k) != v for k, v in LINES.items()):
        lang.update(LINES)
        lf.write_text(json.dumps(lang, indent=2, ensure_ascii=False) + "\n", encoding="utf-8")
    dump(D / "projectzero/affinities/aurieth.json", {"kind": "spirit", "weak": ["hex", "blunt"], "resist": ["sun", "slash"]})
    for w in ("legion_warden", "legion_captain"):
        dump(D / f"projectzero/affinities/{w}.json", {"kind": "construct", "weak": ["blunt", "storm"], "resist": ["slash", "pierce", "blight"]})
    dump(D / "projectzero/enemy_glyphs/aurieth.json", {"style": "starchart", "core": "FFF6D8", "edge": "F0B848", "attacks": {
        "light_lances": [{"at": "fan", "radius": 0.9, "count": 3, "dist": 3.4}],
        "feather_fan": [{"at": "back", "radius": 3.0}],
        "halo_rain": [{"at": "overhead", "radius": 5.4, "height": 3.0, "hold": 60}, {"at": "feet", "radius": 3.6}],
        "closing_hands": [{"at": "feet", "radius": 4.0}]}})
    drops("aurieth", "aurieth_wing_blade", 2, 4); drops("legion_warden", "legion_core", 1, 1, 0.55); drops("legion_captain", "legion_core", 1, 2)
    T = D / "projectzero/tags/entity_type"
    for f in (D / "forge/tags/entity_type/bosses.json", T / "bosses.json"): add_tag(f, [P + "aurieth"])
    add_tag(T / "cannot_be_raised.json", [P + "aurieth"])
    add_tag(D / "minecraft/tags/entity_type/fall_damage_immune.json", [P + x for x in ("aurieth", "legion_warden", "legion_captain", "moss_shell_sleeper", "lanternwhale", "lanternwhale_calf", "hoarfang")])
    add_tag(T / "sounds_like/stone.json", [P + "legion_warden", P + "legion_captain", P + "moss_shell_sleeper"])
    add_tag(T / "sounds_like/spirit.json", [P + "aurieth"])
    add_tag(T / "sounds_like/hide.json", [P + "hoarfang", P + "lanternwhale", P + "lanternwhale_calf"])
    add_tag(D / "projectzero/tags/item/weapon_class/greatsword.json", [P + "graveborn_edge", P + "unclaimed_blade"])
    dump(D / "projectzero/tags/worldgen/structure/hermit_knows.json", {"values": [P + s for s in ("sleepers_spring", "whale_grove", "white_causeway", "chained_edge", "upturned_palms",
         "moon_gate", "spirewreck", "hollowpine_manor", "unfinished_spire")]})


def main():
    blocks(); icons(); attacks(); data()
    pics = hermits()
    if "--preview" in sys.argv:
        from townsfolk_skins import preview
        preview(pics, sys.argv[sys.argv.index("--preview") + 1])


if __name__ == "__main__":
    main()
