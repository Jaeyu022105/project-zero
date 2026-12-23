"""Blocks, monster parts and data of the Pyrehold (DESIGN-DOCUMENT §9h).

Usage from the repo root:  python tools/textures/den_blocks_5.py
Shares its drawing and json helpers with the four files before it; re-running it changes nothing else.
"""
import json
import math
import random

from den_blocks import A, D, P, add_tag, atk, box, canvas, cells, dump, field, icon, model, put, ramp, recipe, save
from den_blocks_2 import facing, held, spun
from den_blocks_3 import clamp, dots, fill


def pyre_brick():
    """The castle's wall: long fired bricks laid in a slant bond, and the mortar between them still warm in places."""
    im, n, r = canvas(), field(161, 4), random.Random(3)
    pal = ramp((96, 74, 78), lo=0.5, hi=1.35)
    tone = {}
    for y in range(16):
        for x in range(16):
            row, off = y // 4, (y // 4) * 5
            col = ((x + off) % 16) // 8
            k = tone.setdefault((row, col), r.choice((1, 2, 2, 3)))
            lx, ly = (x + off) % 8, y % 4
            if ly == 3 or lx == 7:
                c = (232, 104, 36) if n(x, y) > 0.86 else (118, 46, 30) if n(x, y) > 0.74 else (30, 22, 28)
            else: c = pal[clamp(k + (1 if ly == 0 else 0) - (1 if ly == 2 and lx > 4 else 0) + (-1 if n(x, y) < 0.22 else 0))]
            put(im, x, y, c)
    save("pyre_brick", im)


def pyre_tile():
    """Black flags with a horned ring cut into each and gold beaten into the cut."""
    im, n = canvas(), field(163, 4)
    pal = ramp((56, 48, 58), lo=0.55, hi=1.5)
    def c(x, y):
        dx, dy = x - 7.5, y - 8.5
        d = math.hypot(dx, dy)
        if x in (0, 15) or y in (0, 15): return pal[0] if x == 15 or y == 15 else pal[3]
        if 3.4 < d < 4.6: return (190, 142, 62) if dy < 1 else (134, 92, 40)
        for s in (-1, 1):
            if abs(dx * s - (3.0 + (4 - y) * 0.45)) < 0.8 and 1 < y < 6: return (206, 160, 78)
        if d < 1.2: return (232, 98, 40)
        return pal[clamp(2 + (1 if n(x, y) > 0.66 else -1 if n(x, y) < 0.28 else 0))]
    fill(im, c)
    save("pyre_tile", im)


def brand_lamp():
    """An iron cage round a coal the size of a head, with the mark it burns onto things showing in front."""
    im, n = canvas(), field(167, 4)
    def c(x, y):
        if x in (0, 1, 14, 15) or y in (0, 1, 14, 15): return (92, 84, 92) if x == 0 or y == 0 else (30, 26, 32) if x == 15 or y == 15 else (62, 56, 64)
        d = math.hypot(x - 7.5, y - 7.5)
        hot = n(x, y) + (6.5 - d) * 0.07
        return (255, 238, 176) if hot > 0.86 else (255, 178, 70) if hot > 0.6 else (232, 96, 34) if hot > 0.36 else (128, 36, 28)
    fill(im, c)
    for y in range(2, 14):
        if y != 8: put(im, 4, y, (46, 40, 48)); put(im, 11, y, (46, 40, 48))
    dots(im, (74, 22, 24), [(7, y) for y in range(5, 12)] + [(8, y) for y in range(5, 12)] + [(5, 4), (6, 5), (10, 4), (9, 5), (6, 9), (9, 9)])
    save("brand_lamp", im)


def ember_pane():
    """A window: lead came in a pointed net, and behind it a sky that is on fire."""
    im, n = canvas(), field(171, 8)
    def c(x, y):
        a, b = (x + y) % 8, (x - y) % 8
        if a == 0 or b == 0: return (40, 34, 42) if (x + y * 3) % 5 else (84, 76, 86)
        t = y / 15 + (n(x, y) - 0.5) * 0.7
        return (72, 24, 44) if t < 0.2 else (142, 36, 40) if t < 0.42 else (222, 82, 36) if t < 0.68 else (255, 162, 62) if t < 0.9 else (255, 226, 142)
    fill(im, c)
    save("ember_pane", im)


def toll_bars():
    """The bar across a stair: flat iron woven over and under, a spike row low down, a coin slot in the middle."""
    im = canvas()
    iron = ramp((88, 82, 92), lo=0.45, hi=1.5)
    for y in range(16):
        for x in range(16):
            v, h = x % 5 in (1, 2), y % 5 in (1, 2)
            if not (v or h): continue
            over = ((x // 5) + (y // 5)) % 2 == 0
            edge = (x % 5 == 1) if (v and (over or not h)) else (y % 5 == 1)
            k = 3 if edge else 1
            if v and h: k = 4 if over and x % 5 == 1 else 2 if over else 0 if y % 5 == 2 else 3
            put(im, x, y, iron[k])
    for x in range(5, 11):
        for y in range(5, 11): put(im, x, y, (186, 138, 58) if x in (5, 10) or y in (5, 10) else (122, 84, 36))
    for y in (6, 7, 8, 9): put(im, 7, y, (22, 16, 18)); put(im, 8, y, (22, 16, 18))
    put(im, 5, 5, (244, 208, 124)); put(im, 6, 5, (244, 208, 124))
    save("toll_bars", im)


def pyre_banner():
    """Black cloth, an open horned hand in burnt orange, scorch holes along the bottom."""
    im, n = canvas(), field(173, 4)
    pal = ramp((60, 48, 62), lo=0.55, hi=1.5)
    hem = (15, 14, 15, 13, 11, 12, 14, 15, 15, 13, 12, 14, 15, 11, 13, 14)
    for y in range(16):
        for x in range(16):
            if y > hem[x]: continue
            c = pal[clamp((2, 3, 3, 2, 1)[x % 5] + (-1 if n(x, y) < 0.28 else 0))]
            if y >= hem[x] - 1: c = (150, 60, 30) if y == hem[x] else (98, 44, 34)
            if y < 2: c = (190, 142, 62) if y == 0 else (120, 84, 38)
            put(im, x, y, c)
    mark = (222, 108, 44)
    dots(im, mark, [(x, y) for x in range(5, 11) for y in range(8, 11)] + [(5, y) for y in range(4, 8)] + [(10, y) for y in range(4, 8)] + [(7, 6), (7, 7), (8, 6), (8, 7), (4, 4), (11, 4), (6, 11), (9, 11), (7, 11), (8, 11)])
    dots(im, (255, 196, 96), [(7, 9), (8, 9), (5, 4), (10, 4)])
    save("pyre_banner", im)


def debtor_cage():
    """A hanging cage: riveted hoops, and what is left of somebody who could not pay."""
    im = canvas()
    iron, bone = ramp((92, 76, 72), lo=0.45, hi=1.45), ramp((198, 184, 158), lo=0.6)
    def c(x, y):
        if x < 8 and y < 8: return iron[clamp(2 + (1 if y in (0, 4) else -1 if y in (3, 7) else 0) + (1 if x in (1, 6) and y in (1, 5) else 0))]
        if x >= 8 and y < 8: return iron[(3, 4, 2, 1, 3, 2, 1, 0)[x - 8]] if (y * 3 + x) % 9 else (138, 78, 48)
        if x < 8: return (34, 26, 30) if (x in (2, 5) and y in (10, 11)) or (x in (3, 4) and y == 13) else bone[clamp(3 - (1 if x > 5 else 0) - (1 if y > 13 else 0))]
        return bone[clamp((y % 3) + 1)] if y % 3 != 2 else (70, 50, 48)
    fill(im, c)
    save("debtor_cage", im)


def horn_candelabra():
    """Horn, gold ferrules, tallow and flame, one quarter of the sheet each."""
    im = canvas()
    horn, gold, wax = ramp((84, 66, 62), lo=0.5, hi=1.5), ramp((190, 142, 62), lo=0.55), ramp((226, 206, 166), lo=0.65)
    def c(x, y):
        if x < 8 and y < 8: return horn[clamp((3, 4, 3, 2, 2, 1, 1, 0)[x] - (1 if y % 3 == 2 else 0))]
        if y < 8: return gold[clamp((2, 4, 3, 3, 2, 1, 2, 0)[x - 8] + (1 if y == 0 else -1 if y == 7 else 0))]
        if x < 8: return wax[clamp((3, 4, 3, 3, 2, 2, 1, 1)[x] - (1 if (x * 3 + y) % 7 == 0 else 0))]
        d = abs(x - 11.5) / max(0.6, (y - 7.5) * 0.55) if y < 13 else abs(x - 11.5) / 2.6
        return (255, 252, 222) if d < 0.4 and y > 10 else (255, 206, 96) if d < 0.75 else (240, 120, 40) if d <= 1.05 else None
    fill(im, c)
    save("horn_candelabra", im)


def pyre_throne():
    """The seat: black iron worked into ribs, a red-hot seam down the middle, gold on the edges."""
    im, n = canvas(), field(179, 4)
    pal = ramp((66, 58, 68), lo=0.45, hi=1.6)
    def c(x, y):
        d = abs(x - 7.5)
        if d < 1: return (255, 212, 120) if (y * 3 + x) % 7 else (255, 128, 46)
        if d < 2: return (160, 54, 30)
        if x in (0, 15) or y == 0: return (204, 156, 74)
        rib = (y + int(d * 0.9)) % 5
        return pal[clamp((4, 3, 2, 1, 0)[rib] + (-1 if n(x, y) < 0.25 else 0))]
    fill(im, c)
    save("pyre_throne", im)


def parts():
    icon("cinder_horn", lambda x, y: abs(math.hypot(x - 15.5, y - 2.5) - 10.4) < 0.5 + (15 - x) * 0.12 + (y * 0.06) and x < 15 and y < 15 and x > 1, (84, 66, 64),
         lambda im, s: ([put(im, x, y, (214, 196, 166)) for x, y in ((14, 12), (13, 12), (14, 13), (12, 12), (13, 13))], [put(im, x, y, (246, 132, 44)) for x, y in ((5, 4), (5, 7), (7, 10))]))
    icon("toll_key", lambda x, y: 1.4 < math.hypot(x - 4.5, y - 4.5) < 3.9 or (abs((x - y)) <= 1 and 6 <= x <= 13 and 6 <= y <= 13) or (x, y) in ((13, 10), (14, 10), (14, 9), (11, 8), (12, 8), (12, 7)), (186, 138, 58),
         lambda im, s: [put(im, x, y, (255, 226, 150)) for x, y in ((3, 1), (2, 2), (1, 3), (7, 7), (9, 9), (11, 11))])
    icon("pyre_crown", lambda x, y: (2 <= x <= 13 and 9 <= y <= 13) or any(abs(x - cx) <= (y - t) * 0.45 and t <= y < 10 for cx, t in ((2.5, 4), (5, 3), (7.5, 1), (10, 3), (12.5, 4))), (196, 148, 66),
         lambda im, s: ([put(im, x, 12, (70, 58, 66)) for x in range(2, 14)], [put(im, x, y, (255, 120, 40)) for x, y in ((4, 10), (7, 10), (8, 10), (11, 10), (7, 6), (8, 6), (7, 5))], [put(im, x, y, (255, 228, 150)) for x, y in ((7, 3), (5, 5), (10, 5), (7, 9), (8, 9))]))


# ---------------------------------------------------------------- models

CUBES = {"pyre_brick": "Pyre Brick", "pyre_tile": "Pyre Tile", "brand_lamp": "Brand Lamp", "ember_pane": "Ember Pane"}
SHAPED = {"toll_bars": "Toll Bars", "pyre_banner": "Pyre Banner", "debtor_cage": "Debtor's Cage", "horn_candelabra": "Horn Candelabra", "pyre_throne": "Pyre Throne"}


def models():
    for n in CUBES:
        dump(A / f"models/block/{n}.json", {"parent": "minecraft:block/cube_all", "textures": {"all": f"{P}block/{n}"}})
        spun(n, (0,))
        held(n)
    # bars: a heavy grate seen from every side, thick enough to be believed, spikes at the foot
    all_ = [0, 0, 16, 16]
    model("toll_bars", {"t": "toll_bars", "particle": "toll_bars"}, [
        box((0, 0, 5), (16, 16, 5.02), "#t", "ns", all_), box((0, 0, 10.98), (16, 16, 11), "#t", "ns", all_), box((5, 0, 0), (5.02, 16, 16), "#t", "ew", all_), box((10.98, 0, 0), (11, 16, 16), "#t", "ew", all_)]
        + [box((x, 0, z), (x + 2, 16, z + 2), "#t", uv=[1, 0, 3, 16]) for x, z in ((1, 7), (13, 7), (7, 1), (7, 13), (7, 7))], "minecraft:cutout")
    spun("toll_bars", (0,)); held("toll_bars")
    model("pyre_banner", {"t": "pyre_banner", "p": "pyre_brick", "particle": "pyre_banner"}, [
        box((-2, 14, 7), (18, 15.6, 9), "#t", uv=[0, 0, 16, 1]), box((-3, 13.4, 6.4), (-1, 16, 9.6), "#t", uv=[0, 0, 2, 2]), box((17, 13.4, 6.4), (19, 16, 9.6), "#t", uv=[0, 0, 2, 2]),
        box((0, -15, 7.8), (16, 14.4, 8.2), "#t", "ns", all_)], "minecraft:cutout")
    facing("pyre_banner"); held("pyre_banner")
    iron, bar, skull, ribs = [0, 0, 8, 8], [8, 0, 10, 8], [0, 8, 8, 16], [8, 8, 16, 16]
    cage = [box((7.4, 13, 7.4), (8.6, 16, 8.6), "#t", uv=bar), box((3, 12, 3), (13, 13.2, 13), "#t", uv=iron), box((2, 0, 2), (14, 1.4, 14), "#t", uv=iron), box((1.8, 6, 1.8), (14.2, 7, 2.8), "#t", uv=iron), box((1.8, 6, 13.2), (14.2, 7, 14.2), "#t", uv=iron), box((1.8, 6, 2.8), (2.8, 7, 13.2), "#t", uv=iron), box((13.2, 6, 2.8), (14.2, 7, 13.2), "#t", uv=iron)]
    cage += [box((x, 1.4, z), (x + 0.9, 12, z + 0.9), "#t", uv=bar) for x in (2.2, 5.6, 9.4, 12.9) for z in (2.2, 12.9)] + [box((x, 1.4, z), (x + 0.9, 12, z + 0.9), "#t", uv=bar) for x in (2.2, 12.9) for z in (5.6, 9.4)]
    cage += [box((6, 5.6, 6.2), (10, 9.4, 10), "#t", uv=skull), box((6.6, 4.8, 6.0), (9.4, 5.8, 8), "#t", uv=[1, 13, 5, 15]), box((5.4, 1.4, 6), (10.6, 4.6, 9.6), "#t", uv=ribs), box((3.8, 1.4, 4.2), (9, 2.2, 5.2), "#t", uv=[0, 8, 2, 12], rot=[[6, 2, 5], "y", 22.5])]
    model("debtor_cage", {"t": "debtor_cage", "particle": "debtor_cage"}, cage, "minecraft:cutout")
    spun("debtor_cage", (0, 90, 180, 270)); held("debtor_cage")
    horn, gold, wax, fire = [0, 0, 8, 8], [8, 0, 16, 8], [0, 8, 8, 16], [8, 8, 16, 16]
    c = [box((4, 0, 4), (12, 1.6, 12), "#t", uv=gold), box((5.4, 1.6, 5.4), (10.6, 3, 10.6), "#t", uv=horn), box((7, 3, 7), (9, 15, 9), "#t", uv=horn), box((6.4, 8, 6.4), (9.6, 9.4, 9.6), "#t", uv=gold), box((6.2, 15, 6.2), (9.8, 16.2, 9.8), "#t", uv=gold), box((7, 16.2, 7), (9, 20, 9), "#t", uv=wax)]
    fl = [box((6.4, 20, 8), (9.6, 23.6, 8), "#t", "ns", fire, light=15), box((8, 20, 6.4), (8, 23.6, 9.6), "#t", "ew", fire, light=15)]
    for s in (-1, 1):
        x = 8 + s * 5
        c += [box((min(8 + s, x), 10.4, 7.2), (max(8 + s, x), 12, 8.8), "#t", uv=horn), box((x - 0.8, 11, 7.2), (x + 0.8, 16, 8.8), "#t", uv=horn), box((x - 1.6, 16, 6.4), (x + 1.6, 17, 9.6), "#t", uv=gold), box((x - 1, 17, 7), (x + 1, 19.4 + (s > 0), 9), "#t", uv=wax)]
        fl += [box((x - 1.6, 19.4 + (s > 0), 8), (x + 1.6, 23 + (s > 0), 8), "#t", "ns", fire, light=15), box((x, 19.4 + (s > 0), 6.4), (x, 23 + (s > 0), 9.6), "#t", "ew", fire, light=15)]
    model("horn_candelabra", {"t": "horn_candelabra", "particle": "horn_candelabra"}, c + fl, "minecraft:cutout")
    facing("horn_candelabra"); held("horn_candelabra")
    rib, edge = [0, 0, 16, 16], [0, 0, 16, 2]
    th = [box((-4, 0, -2), (20, 3, 16), "#s", uv=[0, 0, 16, 6]), box((-1, 3, 2), (17, 9, 14), "#t", uv=[0, 5, 16, 11]), box((0, 9, 2), (16, 10.6, 13), "#t", uv=rib),
          box((-4, 3, 1), (-1, 14, 14), "#t", uv=[1, 0, 6, 11]), box((17, 3, 1), (20, 14, 14), "#t", uv=[9, 0, 14, 11]), box((-4.6, 14, -1), (-0.4, 16, 14), "#t", uv=edge), box((16.4, 14, -1), (20.6, 16, 14), "#t", uv=edge),
          box((-2, 9, 12), (18, 26, 16), "#t", uv=rib), box((1, 26, 12.4), (15, 30, 15.6), "#t", uv=[0, 0, 16, 5]), box((6, 30, 13), (10, 32, 15), "#t", uv=[5, 0, 11, 3])]
    for s, x in ((1, -4.4), (-1, 17.4)):                                                       # horns off both shoulders of the back
        th += [box((x, 20, 12.6), (x + 3, 31, 15.4), "#t", uv=[1, 0, 5, 12], rot=[[x + 1.5, 20, 14], "z", 22.5 * s])]
        th += [box((x + 0.4, 15, -2.4), (x + 2.6, 17.4, 1), "#s", uv=[0, 0, 4, 4])]
    model("pyre_throne", {"t": "pyre_throne", "s": "pyre_brick", "particle": "pyre_throne"}, th)
    facing("pyre_throne")
    dump(A / "models/item/pyre_throne.json", {"parent": f"{P}block/pyre_throne", "display": {
        "gui": {"rotation": [30, 225, 0], "translation": [0, -2, 0], "scale": [0.4, 0.4, 0.4]}, "fixed": {"rotation": [0, 180, 0], "scale": [0.4, 0.4, 0.4]}, "ground": {"translation": [0, 2, 0], "scale": [0.2, 0.2, 0.2]},
        "thirdperson_righthand": {"rotation": [75, 45, 0], "translation": [0, 2, 0], "scale": [0.26, 0.26, 0.26]}, "firstperson_righthand": {"rotation": [0, 45, 0], "scale": [0.26, 0.26, 0.26]}}})


# ---------------------------------------------------------------- data

PARTS = {
    "cinder_horn": ("Cinder Horn", "Dropped by the demons of the Pyrehold"),
    "toll_key": ("Toll Key", "Dropped by Tollkeepers"),
    "pyre_crown": ("Pyre Crown", "Dropped by Izkarath, King of the Pyre"),
}
MOBS = {   # id: (name, kind, weak, resist)
    "cindling": ("Cindling", "beast", ["frost", "blunt"], ["sun", "blight"]),
    "pyre_bailiff": ("Pyre Bailiff", "beast", ["frost", "storm"], ["sun", "slash"]),
    "pyre_cantor": ("Pyre Cantor", "beast", ["storm", "slash"], ["sun", "blight"]),
    "tollkeeper": ("Tollkeeper", "beast", ["frost", "pierce"], ["sun", "blunt"]),
    "izkarath": ("Izkarath, King of the Pyre", "beast", ["frost", "storm"], ["sun", "blight", "slash"]),
}
LINES = {
    "message.projectzero.izkarath.phase_two": "Izkarath opens his wings. Every debt in the castle falls due.",
    "message.projectzero.izkarath.rise": "So. Somebody paid every toll.",
    "message.projectzero.toll.barred": "Barred. The Tollkeeper of this storey still stands.",
    "message.projectzero.toll.open": "The toll is paid. The way up is open.",
    "tooltip.projectzero.toll_bars": "In the Pyrehold these stay down until the Tollkeeper falls. Anywhere else they are a heavy grate.",
    "tooltip.projectzero.pyre_throne": "It is still warm.",
}
DROPS = (("cindling", "cinder_horn", 0, 1), ("pyre_bailiff", "cinder_horn", 0, 2), ("pyre_cantor", "cinder_horn", 0, 2), ("tollkeeper", "toll_key", 1, 1), ("izkarath", "pyre_crown", 1, 2))


def attacks():
    m = "minecraft:"
    imp = (m + "entity.fox.sniff", m + "entity.fox.aggro", m + "entity.player.attack.weak")
    spit = (m + "entity.magma_cube.squish", m + "block.fire.ambient", m + "entity.blaze.shoot")
    steel = (m + "item.armor.equip_chain", m + "item.armor.equip_iron", m + "entity.player.attack.sweep")
    haul = (m + "block.chain.step", m + "block.chain.break", m + "item.trident.riptide_1")
    hymn = (m + "entity.evoker.ambient", m + "block.bell.resonate", m + "entity.evoker.cast_spell")
    maul = (m + "entity.ravager.ambient", m + "block.anvil.land", m + "entity.generic.explode")
    king = (m + "item.armor.equip_netherite", m + "entity.blaze.burn", m + "entity.player.attack.sweep")
    pyre = (m + "entity.blaze.ambient", m + "item.firecharge.use", m + "entity.generic.explode")
    sky = (m + "entity.warden.sonic_charge", m + "block.respawn_anchor.charge", m + "entity.lightning_bolt.impact")
    atk("cindling", "scratch", 8, 5, 3, 4, 12, 1.9, 110, 0.8, 5, 0.2, (0, 2.1), 40, 26, lunge=0.5, sounds=imp)
    atk("cindling", "cough_ember", 14, 6, 2, 6, 18, 1.5, 40, 0.0, 0, 0.0, (3, 13), 40, 60, sounds=spit)
    atk("cindling", "hop_bite", 11, 6, 5, 5, 18, 2.0, 90, 1.1, 8, 0.4, (2.5, 7), 26, 70, lunge=1.0, sounds=imp)
    atk("pyre_bailiff", "settle", 12, 6, 3, 4, 12, 3.6, 120, 1.0, 12, 0.4, (0, 3.8), 40, 30, lunge=0.45, chain="settle_return", sounds=steel)
    atk("pyre_bailiff", "settle_return", 9, 5, 3, 6, 20, 3.6, 130, 1.1, 14, 0.6, (0, 4), 0, 40, lunge=0.35, sounds=steel)
    atk("pyre_bailiff", "collect", 15, 7, 4, 5, 16, 6.4, 40, 0.6, 10, 0.0, (3.4, 7), 36, 90, sounds=haul)
    atk("pyre_bailiff", "pole_vault", 14, 7, 7, 7, 26, 3.4, 90, 1.35, 20, 0.8, (5, 12), 24, 130, parry=False, lunge=1.2, sounds=steel)
    atk("pyre_cantor", "three_names", 16, 7, 2, 6, 20, 1.5, 40, 0.0, 0, 0.0, (4, 22), 40, 60, sounds=spit)
    atk("pyre_cantor", "censer_swing", 11, 6, 3, 6, 18, 2.9, 170, 0.8, 10, 0.9, (0, 3), 46, 44, sounds=pyre)
    atk("pyre_cantor", "call_the_roll", 24, 8, 4, 10, 24, 1.0, 20, 0.0, 0, 0.0, (0, 24), 26, 260, parry=False, sounds=hymn)
    atk("tollkeeper", "maul_sweep", 15, 7, 3, 5, 14, 4.4, 170, 1.0, 18, 1.0, (0, 4.6), 38, 36, lunge=0.35, chain="maul_fall", sounds=maul)
    atk("tollkeeper", "maul_fall", 14, 7, 3, 10, 28, 4.6, 70, 1.4, 28, 0.9, (0, 5), 14, 60, parry=False, lunge=0.4, sounds=maul)
    atk("tollkeeper", "toll_rush", 18, 8, 9, 7, 30, 3.0, 90, 1.25, 24, 1.6, (6, 18), 28, 140, parry=False, lunge=1.3, sounds=maul)
    atk("tollkeeper", "count_out", 20, 8, 3, 10, 28, 4.8, 360, 1.1, 20, 0.9, (0, 5), 20, 120, parry=False, ground=True, sounds=maul)
    atk("izkarath", "settling_cut", 13, 7, 3, 4, 10, 5.6, 150, 0.95, 16, 0.6, (0, 5.8), 38, 30, lunge=0.6, chain="settling_return", sounds=king)
    atk("izkarath", "settling_return", 10, 5, 3, 5, 12, 5.6, 160, 1.0, 16, 0.6, (0, 6.4), 0, 30, lunge=0.5, chain="settling_fall", sounds=king)
    atk("izkarath", "settling_fall", 15, 8, 3, 11, 30, 5.8, 60, 1.45, 30, 0.9, (0, 8), 0, 44, parry=False, lunge=0.4, sounds=pyre)
    atk("izkarath", "haul_in", 18, 8, 3, 3, 4, 1.0, 20, 0.0, 0, 0.0, (6, 24), 34, 150, chain="settling_fall", sounds=haul)
    atk("izkarath", "brand_the_floor", 22, 8, 3, 14, 34, 1.5, 40, 0.0, 0, 0.0, (0, 20), 26, 190, parry=False, sounds=pyre)
    atk("izkarath", "wing_fall", 18, 8, 10, 10, 30, 4.4, 360, 1.3, 24, 1.1, (6, 22), 28, 140, parry=False, lunge=1.6, ground=True, sounds=pyre)
    atk("izkarath", "call_the_bailiffs", 22, 8, 4, 10, 24, 1.0, 20, 0.0, 0, 0.0, (0, 30), 16, 460, parry=False, sounds=hymn)
    atk("izkarath", "white_judgement", 26, 9, 4, 14, 34, 1.0, 20, 0.0, 0, 0.0, (0, 34), 28, 280, parry=False, sounds=sky)
    atk("izkarath", "all_debts_due", 34, 10, 4, 18, 46, 1.0, 20, 0.0, 0, 0.0, (0, 34), 34, 400, parry=False, phase=2, sounds=sky)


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
    add_tag(D / "projectzero/tags/entity_type/gate_monsters.json", [P + m for m in MOBS])
    add_tag(D / "projectzero/tags/entity_type/bosses.json", [P + "izkarath"])
    add_tag(D / "forge/tags/entity_type/bosses.json", [P + "izkarath"])
    add_tag(D / "minecraft/tags/block/mineable/pickaxe.json", [P + b for b in ("pyre_brick", "pyre_tile", "brand_lamp", "ember_pane", "toll_bars", "debtor_cage", "horn_candelabra", "pyre_throne")])
    p, m = P, "minecraft:"
    recipe("pyre_brick", ["BBB", "BHB", "BBB"], {"B": m + "nether_bricks", "H": p + "cinder_horn"}, p + "pyre_brick", 8)
    recipe("pyre_tile", ["BGB", "GHG", "BGB"], {"B": m + "polished_blackstone", "G": m + "gold_nugget", "H": p + "cinder_horn"}, p + "pyre_tile", 8)
    recipe("brand_lamp", ["IHI", "HMH", "IHI"], {"I": m + "iron_bars", "H": p + "cinder_horn", "M": m + "magma_block"}, p + "brand_lamp", 4)
    recipe("ember_pane", ["GGG", "GHG", "GGG"], {"G": m + "orange_stained_glass", "H": p + "cinder_horn"}, p + "ember_pane", 8)
    recipe("toll_bars", ["BBB", "BKB", "BBB"], {"B": m + "iron_bars", "K": p + "toll_key"}, p + "toll_bars", 8)
    recipe("pyre_banner", ["TTT", "WHW", "W W"], {"T": m + "stick", "W": m + "black_wool", "H": p + "cinder_horn"}, p + "pyre_banner", 2)
    recipe("debtor_cage", [" C ", "BKB", "III"], {"C": m + "chain", "B": m + "iron_bars", "K": m + "bone", "I": m + "iron_ingot"}, p + "debtor_cage", 2)
    recipe("horn_candelabra", ["CCC", "HHH", " G "], {"C": m + "candle", "H": p + "cinder_horn", "G": m + "gold_ingot"}, p + "horn_candelabra", 2)
    recipe("pyre_throne", ["B B", "BCB", "BMB"], {"B": p + "pyre_brick", "C": p + "pyre_crown", "M": m + "magma_block"}, p + "pyre_throne")
    recipe("fire_charge_from_cinder_horn", ["HG", "CC"], {"H": p + "cinder_horn", "G": m + "gunpowder", "C": m + "coal"}, m + "fire_charge", 6)
    recipe("gold_from_toll_key", ["K"], {"K": p + "toll_key"}, m + "gold_ingot", 2)
    recipe("axe_from_pyre_crown", ["DC", "DS", " S"], {"D": m + "diamond", "C": p + "pyre_crown", "S": m + "blaze_rod"}, m + "diamond_axe", 1, {"minecraft:enchantments": {"levels": {"minecraft:sharpness": 5, "minecraft:unbreaking": 3, "minecraft:efficiency": 4}}})


DRAW = (pyre_brick, pyre_tile, brand_lamp, ember_pane, toll_bars, pyre_banner, debtor_cage, horn_candelabra, pyre_throne, parts)

if __name__ == "__main__":
    for f in DRAW + (models, attacks, data): f()
