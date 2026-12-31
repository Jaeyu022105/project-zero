"""Blocks, monster parts and data of the later red gate worlds (DESIGN-DOCUMENT §28b, §29f): the Underside and the Quiet After.

Usage from the repo root:  python tools/textures/red_world_blocks.py   then  python tools/textures/items_3d.py
Shares its drawing and json helpers with the den_blocks scripts; re-running it changes nothing else.
"""
import json
import math
import random

import den_blocks as B
from den_blocks import A, D, P, add_tag, atk, box, canvas, cells, dump, field, icon, model, put, ramp, recipe, save
from den_blocks_2 import TURN, facing, flat, held, spun
from den_blocks_3 import clamp, cross, dots, fill

# ---------------------------------------------------------------- the Underside


def lattice_plate():
    """Dark plate riveted over a girder lattice: four sunk triangles round a crossed brace."""
    im, n = canvas(), field(301, 4)
    pal = ramp((88, 90, 98))

    def c(x, y):
        if x == 0 or y == 0: return pal[3]
        if x == 15 or y == 15: return pal[0]
        a, b = x - y, x + y - 15
        if abs(a) <= 1 or abs(b) <= 1: return pal[4 if a == 1 or b == -1 else 1 if a == -1 or b == 1 else 3]
        if abs(a) == 2 or abs(b) == 2: return pal[0]
        if 1 < x < 14 and 1 < y < 14: return (30, 31, 37) if n(x, y) > 0.35 else (38, 39, 46)
        return pal[2]
    fill(im, c)
    for x, y in ((2, 2), (12, 2), (2, 12), (12, 12), (7, 7)):
        put(im, x, y, (170, 170, 176)); put(im, x + 1, y, pal[2]); put(im, x, y + 1, pal[2]); put(im, x + 1, y + 1, (24, 24, 28))
    for x, y in ((13, 4), (13, 5), (3, 9), (3, 10), (3, 11)): put(im, x, y, (112, 74, 52))              # rust runs under the rivets
    save("lattice_plate", im)


def hung_cable():
    """Twisted steel rope, tar in the grooves; the right half of the sheet is the cut end."""
    im, pal = canvas(), ramp((74, 76, 86))
    for y in range(16):
        for x in range(16):
            if x < 8: put(im, x, y, pal[(4, 3, 2, 0)[(x + y) % 4]] if (x * 3 + y * 5) % 23 else (134, 88, 60))
            else:
                d = math.hypot((x - 8) % 4 - 1.5, y % 4 - 1.5)
                put(im, x, y, pal[4 if d < 0.8 else 2 if d < 1.8 else 0])
    save("hung_cable", im)


def cable_coil():
    im, pal = canvas(), ramp((66, 68, 78))
    for y in range(16):
        for x in range(16):
            row = y % 4
            k = (4, 2, 1, 0)[row]
            if row < 3 and (x + row * 2 + (y // 4) * 3) % 5 == 0: k = max(0, k - 1)
            put(im, x, y, pal[k])
    dots(im, (150, 98, 62), [(3, 1), (4, 1), (11, 9), (12, 9), (7, 14)])
    save("cable_coil", im)
    im = canvas()
    for y in range(16):
        for x in range(16):
            d = math.hypot(x - 7.5, y - 7.5)
            k = (4, 2, 0)[int(d * 1.4 + math.atan2(y - 7.5, x - 7.5) / math.pi / 2 * 3) % 3]
            c = pal[k] if d > 2.4 else (20, 20, 24)
            if d > 7.8: c = pal[1]
            put(im, x, y, c)
    save("cable_coil_end", im)


def cable_winch():
    """Left: ochre warning paint on cast iron. Right: the oiled drum teeth."""
    im, n = canvas(), field(304, 4)
    iron, paint = ramp((82, 84, 92)), ramp((190, 140, 52))

    def c(x, y):
        if x < 8:
            s = (x + y) % 8 < 4
            col = paint[3 if n(x, y) > 0.5 else 2] if s else iron[1]
            if n(x + 5, y + 2) > 0.74: col = (108, 72, 52)
            return iron[4] if y == 0 else iron[0] if y == 15 else col
        return iron[(4, 3, 1, 0)[y % 4] if x not in (8, 15) else 2]
    fill(im, c)
    save("cable_winch", im)


# ---------------------------------------------------------------- the Quiet After

def pale_wheat():
    im, r = canvas(), random.Random(305)
    for i, x0 in enumerate((1, 3, 5, 7, 9, 11, 13, 15)):
        top, lean = r.choice((2, 3, 4, 5)), r.choice((-1, 0, 0, 1))
        for y in range(15, top, -1):
            x = x0 + (lean if y < 8 else 0)
            put(im, x, y, (198, 188, 160) if y % 3 else (170, 162, 142))
            if y < top + 6:                                                          # the ear, two grains wide, with awns
                put(im, x - (y % 2), y, (232, 220, 184) if (y + i) % 3 else (214, 198, 156))
                if y % 2 == 0: put(im, x + 1, y - 1, (240, 234, 212))
    save("pale_wheat", im)


def faded_turf():
    """What a field or a road turns into: paper-coloured crumbs with only the ghost of a pattern."""
    im, n, m = canvas(), field(306, 4), field(307, 8)
    pal = [(182, 180, 176), (194, 192, 188), (204, 202, 197), (213, 211, 206), (222, 220, 215)]
    fill(im, lambda x, y: pal[clamp(n(x, y) * 3 + m(x, y) * 1.8 + ((x * 7 + y * 13) % 5 == 0) * 0.8)])
    for x, y in ((2, 3), (3, 3), (9, 6), (12, 11), (5, 13), (13, 2)): put(im, x, y, (166, 166, 166))
    save("faded_turf", im)


def faded_plaster():
    im, n = canvas(), field(308, 8)
    pal = ramp((214, 208, 200), lo=0.82, hi=1.14)
    fill(im, lambda x, y: pal[4 if n(x, y) > 0.72 else 3 if n(x, y) > 0.45 else 2])
    for x, y in ((4, 0), (4, 1), (5, 2), (5, 3), (6, 4), (6, 5), (5, 6), (7, 6), (8, 7), (8, 8), (9, 9), (11, 14), (12, 13), (12, 12)): put(im, x, y, pal[0])
    for y in range(10, 14):                                                          # a patch down to the lath
        for x in range(1, 6 - (y == 13)): put(im, x, y, (176, 162, 146) if y % 2 else (150, 138, 126))
    save("faded_plaster", im)


def faded_shingles():
    im, n = canvas(), field(309, 4)
    pal = ramp((150, 168, 180), lo=0.72, hi=1.2)
    for y in range(16):
        row, yy = y // 4, y % 4
        for x in range(16):
            xx = (x + (3 if row % 2 else 0)) % 6 if row % 2 else (x + 1) % 5
            k = 0 if yy == 3 else 1 if xx == 0 else 4 if yy == 0 else 3 if n(x, y) > 0.5 else 2
            put(im, x, y, pal[k])
    dots(im, (196, 190, 178), [(3, 5), (4, 5), (10, 9), (11, 9), (11, 10), (7, 1)])
    save("faded_shingles", im)


def keepsake():
    """One sheet, four corners: rosewood and brass, painted boat, glazed china, gilt frame and its picture."""
    im = canvas()
    wood, brass, boat, china, gilt = ramp((128, 72, 54)), ramp((206, 168, 92)), ramp((92, 146, 178)), ramp((228, 230, 232), lo=0.75, hi=1.1), ramp((176, 142, 88))
    for y in range(8):
        for x in range(8):
            put(im, x, y, brass[4 if y == 3 else 1] if y in (3, 4) else wood[4 if y == 0 else 1 if (x + y) % 4 == 0 else 2])
            put(im, x + 8, y, (236, 232, 220) if y < 3 else boat[3 if y == 3 else 1 if y == 7 else 2])
            put(im, x, y + 8, (98, 130, 186) if y in (2, 3) and (x + y) % 2 else china[4 if y == 0 else 2 if y > 5 else 3])
            edge = x in (0, 7) or y in (0, 7)
            put(im, x + 8, y + 8, gilt[4 if x == 0 or y == 0 else 1] if edge else (186, 204, 214) if y < 4 else (164, 176, 138))
    for x, y in ((11, 11), (13, 11), (11, 12), (13, 12), (11, 13), (13, 13)): put(im, x, y, (74, 66, 74) if y > 11 else (224, 194, 172))
    save("keepsake", im)


# ---------------------------------------------------------------- monster parts

def parts():
    def dt(col, pts): return lambda im, s: [put(im, x, y, col) for x, y in pts]
    icon("husk_wire", lambda x, y: 2.4 < math.hypot(x - 7, y - 8) < 5.8 or (abs(x - 12 - (4 - y) * 0.5) < 1.2 and y < 7), (120, 120, 126),
         lambda im, s: [put(im, x, y, (52, 54, 62)) for x, y in s if int(math.degrees(math.atan2(y - 8, x - 7)) / 24) % 2])
    icon("lens_shard", lambda x, y: x + y > 7 and x - y < 7 and y < 14 and x > 2 and (x * 2 + y) < 31 and not (x < 5 and y > 11), (236, 222, 176),
         dt((255, 255, 246), [(6, 5), (7, 4), (6, 6), (5, 7), (10, 9), (9, 10)]))
    icon("saint_halo", lambda x, y: (4.0 < math.hypot(x - 7.5, y - 7.5) < 6.3 and not (x > 10 and y > 9)) or (abs(x - 7.5) < 0.9 and y < 4) or (abs(y - 7.5) < 0.9 and x < 4), (212, 182, 118),
         lambda im, s: [put(im, x, y, (255, 250, 224)) for x, y in s if 4.6 < math.hypot(x - 7.5, y - 7.5) < 5.5 and (x + y) % 3])
    icon("pale_straw", lambda x, y: abs(x - 7.5) < 2 + abs(y - 9) * 0.55 and 2 <= y <= 14 and not (y in (2, 3, 14) and x % 2), (220, 206, 164),
         lambda im, s: [put(im, x, y, (150, 84, 72) if y in (9, 10) else (184, 168, 126)) for x, y in s if y in (9, 10) or (x + y // 3) % 3 == 0])
    icon("wire_feather", lambda x, y: 0 <= x - 2 <= 11 and abs((14 - y) - (x - 1)) < 1.2 + 2.6 * math.sin(max(0, min(1, (x - 3) / 10)) * math.pi) and (x + y * 2) % 7 != 0, (206, 208, 216),
         lambda im, s: [put(im, x, y, (92, 96, 112)) for x, y in s if abs((14 - y) - (x - 1)) < 1])
    icon("faded_photo", lambda x, y: 2 <= x <= 13 and 3 <= y <= 13 and not (x > 11 and y < 5), (232, 226, 212),
         lambda im, s: ([put(im, x, y, (186, 196, 202) if y < 8 else (170, 172, 158)) for x in range(4, 12) for y in range(5, 11)],
                        [put(im, x, y, (112, 108, 116)) for x, y in ((6, 7), (6, 8), (6, 9), (9, 8), (9, 9), (10, 9))], [put(im, x, y, (214, 196, 184)) for x, y in ((6, 6), (9, 7))]))
    icon("keepers_bell", lambda x, y: (abs(x - 7.5) < 2.4 + max(0, y - 4) * 0.42 and 4 <= y <= 11) or (12 == y and 1 < x < 14) or (abs(x - 7.5) < 1.6 and 1 <= y <= 3) or (abs(x - 7.5) < 1.2 and y <= 14 and y > 12), (128, 146, 158),
         lambda im, s: ([put(im, x, y, (214, 240, 255)) for x, y in ((5, 6), (5, 7), (5, 8), (6, 5))], [put(im, x, 9, (206, 170, 98)) for x, y in s if y == 9]))


# ---------------------------------------------------------------- models

CUBES = {"lattice_plate": "Lattice Plate", "faded_turf": "Faded Ground", "faded_plaster": "Faded Plaster", "faded_shingles": "Faded Shingles"}
SHAPED = {"hung_cable": "Hung Cable", "cable_coil": "Cable Coil", "cable_winch": "Cable Winch", "pale_wheat": "Pale Wheat", "keepsake": "Keepsake"}


def ref(name, **kw): return {"model": f"{P}block/{name}", **{k: v for k, v in kw.items() if v}}


def models():
    for n in CUBES:
        dump(A / f"models/block/{n}.json", {"parent": "minecraft:block/cube_all", "textures": {"all": f"{P}block/{n}"}})
        spun(n, (0, 90, 180, 270) if n == "faded_turf" else (0,)); held(n)
    axes = lambda n: dump(A / f"blockstates/{n}.json", {"variants": {"axis=y": ref(n), "axis=x": ref(n, x=90, y=90), "axis=z": ref(n, x=90)}})
    rope = lambda a, b, c, d: [box((a, 0, b), (c, 16, d), "#t", "nsew", [0, 0, 3, 16]), box((a, 0, b), (c, 16, d), "#t", "ud", [8, 0, 12, 4])]
    model("hung_cable", {"t": "hung_cable", "particle": "hung_cable"}, rope(6.6, 7.2, 9.4, 8.8) + rope(7.2, 6.6, 8.8, 9.4) + [box((6.2, 7, 6.2), (9.8, 8.6, 9.8), "#t", uv=[1, 4, 6, 7])])
    axes("hung_cable"); held("hung_cable")
    dump(A / "models/block/cable_coil.json", {"parent": "minecraft:block/cube_column", "textures": {"side": f"{P}block/cable_coil", "end": f"{P}block/cable_coil_end"}})
    axes("cable_coil"); held("cable_coil")
    drum = [box((2.6, 4.5, 4.5), (13.4, 11.5, 11.5), "#c", uv=[0, 0, 16, 8]), box((2.6, 8, 8), (13.4, 13.2, 13.2), "#c", uv=[0, 0, 16, 7], rot=((8, 8, 8), "x", 45)) if False else box((2.7, 4.7, 4.7), (13.3, 11.3, 11.3), "#c", uv=[0, 0, 16, 8], rot=((8, 8, 8), "x", 45))]
    cheeks = [box((x, 2, 3.5), (x + 1.4, 13, 12.5), "#w", uv=[0, 0, 8, 11]) for x in (1.2, 13.4)]
    wheel = [box((14.8, 7.4, 3), (15.6, 8.6, 13), "#w", uv=[9, 0, 10, 10]), box((14.8, 3, 7.4), (15.6, 13, 8.6), "#w", uv=[9, 0, 10, 10]), box((14.8, 6.6, 6.6), (16, 9.4, 9.4), "#w", uv=[8, 4, 11, 7])]
    model("cable_winch", {"t": "lattice_plate", "w": "cable_winch", "c": "cable_coil", "r": "hung_cable", "particle": "cable_winch"},
          [box((0.5, 0, 1), (15.5, 2, 15), "#t", uv=[0, 0, 16, 14])] + cheeks + drum + wheel +
          [box((6.6, 11, 6.6), (9.4, 16, 9.4), "#r", uv=[0, 0, 3, 5])] + [box((x, 2, z), (x + 1, 2.8, z + 1), "#w", uv=[12, 0, 13, 1]) for x in (1.5, 13.5) for z in (1.6, 13.4)])
    facing("cable_winch"); held("cable_winch")
    cross("pale_wheat")
    keep = {
        0: [box((4, 0, 5), (12, 4, 11), "#t", uv=[0, 0, 8, 5]), box((4, 4, 10.4), (12, 9, 11.2), "#t", uv=[0, 0, 8, 5], rot=((8, 4, 11), "x", 22.5)), box((12, 1.6, 7.6), (13.4, 2.2, 8.4), "#t", uv=[1, 3, 3, 4]), box((13.2, 1.6, 7.6), (13.8, 3.6, 8.4), "#t", uv=[1, 3, 2, 5]),
            box((7.4, 4, 7.4), (8.6, 7, 8.6), "#t", uv=[1, 9, 2, 12], light=8), box((6.4, 4.6, 7.2), (9.6, 5.4, 8.8), "#t", uv=[1, 8, 4, 9])],
        1: [box((5.6, 0, 3), (10.4, 2.6, 13), "#t", uv=[8, 3, 16, 6]), box((6.6, 0.4, 1.6), (9.4, 2.8, 3), "#t", uv=[9, 3, 12, 5]), box((6.4, 2.6, 8.6), (9.6, 4.4, 11.6), "#t", uv=[1, 0, 4, 2]), box((7.7, 2.6, 6.6), (8.3, 10, 7.2), "#t", uv=[1, 1, 2, 7]), box((7.8, 4, 7.2), (8.2, 9.4, 11.4), "#t", uv=[9, 0, 13, 3])],
        2: [box((4.4, 0, 4.4), (11.6, 0.8, 11.6), "#t", uv=[0, 8, 7, 15]), box((6, 0.8, 6), (10, 4.6, 10), "#t", "nsewd", uv=[0, 8, 4, 12]), box((6, 0.8, 6), (10, 4.0, 10), "#t", "u", uv=[1, 0, 4, 3]), box((10, 1.8, 7.7), (11.4, 2.4, 8.3), "#t", uv=[0, 8, 2, 9]), box((10.9, 2.4, 7.7), (11.5, 3.8, 8.3), "#t", uv=[0, 8, 1, 10])],
        3: [box((3.6, 0.4, 7), (12.4, 9.4, 8), "#t", uv=[8, 8, 16, 16], rot=((8, 0, 8), "x", -22.5)), box((7.4, 0, 8.4), (8.6, 5.4, 9.2), "#t", uv=[8, 9, 9, 14], rot=((8, 5.4, 9), "x", -22.5))],
    }
    for k, els in keep.items(): model(f"keepsake_{k}", {"t": "keepsake", "particle": "keepsake"}, els)
    dump(A / "blockstates/keepsake.json", {"variants": {f"facing={f},kind={k}": ref(f"keepsake_{k}", y=y) for f, y in TURN.items() for k in keep}})
    held("keepsake", "keepsake_0")


# ---------------------------------------------------------------- data

PARTS = {
    "husk_wire": ("Husk Wire", "Dropped by Lattice Husks and Wire Crawlers"),
    "lens_shard": ("Lens Shard", "Dropped by Lamp Husks"),
    "saint_halo": ("Halo of the Saint", "Dropped by the Suspended Saint"),
    "pale_straw": ("Pale Straw", "Dropped by Pale Walkers"),
    "wire_feather": ("Wire Feather", "Dropped by Wire Shrikes"),
    "faded_photo": ("Faded Photograph", "Found among the keepsakes of the Quiet After"),
    "keepers_bell": ("Keeper's Bell", "Dropped by the Last Keeper"),
}
MOBS = {   # id: (name, kind, weak, resist)
    "lattice_husk": ("Lattice Husk", "construct", ["storm", "blunt"], ["blight", "pierce"]),
    "lamp_husk": ("Lamp Husk", "construct", ["storm", "pierce"], ["sun", "blight"]),
    "wire_crawler": ("Wire Crawler", "construct", ["storm", "blunt"], ["slash", "blight"]),
    "suspended_saint": ("The Suspended Saint", "construct", ["storm", "blunt"], ["blight", "frost"]),
    "pale_walker": ("Pale Walker", "undead", ["sun", "slash"], ["frost", "blight"]),
    "wire_shrike": ("Wire Shrike", "beast", ["pierce", "storm"], ["frost"]),
    "last_keeper": ("The Last Keeper", "undead", ["sun", "blunt"], ["frost", "blight"]),
}
R = "red_world.projectzero."
LINES = {
    "itemGroup.projectzero.red_worlds": "Project Zero: Red Worlds",
    "entity.projectzero.lingering": "The Lingering",
    "hazard.projectzero.gaze": "SEEN",
    "hazard.projectzero.fade": "FADING",
    "system.projectzero.glitch.title": "SYSTEM",
    "system.projectzero.glitch.line": "This place is already cleared.",
    "system.projectzero.glitch.last": "This place is already ... whose is this place?",
    "tooltip.projectzero.hung_cable": "Hangs, leans or lies. You can climb it where it hangs.",
    # ---- the Underside
    R + "underside.name": "The Underside",
    R + "underside.civilization": "The Praying City",
    R + "underside.cleared": "The Suspended Saint has stopped praying.",
    R + "underside.edge": "Past this street there is only the dark between the cables.",
    R + "underside.noticed": "The lamps have found you. Get out of the light.",
    R + "underside.place.gate_square": "Gate Square",
    R + "underside.place.gate_square.lore": "Above you hangs another city, upside down. Its lamps are looking for something.",
    R + "underside.place.last_light": "The Last Light",
    R + "underside.place.last_light.lore": "Somebody kept this one window lit. No lamp ever looked under this roof.",
    R + "underside.place.hollow_market": "Hollow Market",
    R + "underside.place.hollow_market.lore": "They sold wire here by the prayer. The scales still have some on them.",
    R + "underside.place.cable_yard": "Cable Yard",
    R + "underside.place.cable_yard.lore": "Every family gave a hand to pull. Then the machine did not need the families.",
    R + "underside.place.leaning_tower": "The Leaning Tower",
    R + "underside.place.leaning_tower.lore": "It was moved to make room for the Saint, and nobody was told to move out.",
    R + "underside.place.fallen_block": "The Fallen Block",
    R + "underside.place.fallen_block.lore": "One piece of the city above came down. The people in it were already kneeling.",
    R + "underside.place.the_loom": "The Loom",
    R + "underside.place.the_loom.lore": "Four winches hold up the thing they built to pray for them. It has never once stopped.",
    # ---- the Quiet After
    R + "quiet_after.name": "The Quiet After",
    R + "quiet_after.civilization": "People like you",
    R + "quiet_after.cleared": "The lamp goes out, and the quiet is only quiet again.",
    R + "quiet_after.edge": "There is nothing further that way. There is not even a further.",
    R + "quiet_after.keepsake": "Someone was here. The colours come back a little. (%s of %s)",
    R + "quiet_after.lamp": "A light has come on in the old lighthouse.",
    R + "quiet_after.lingering.0": "\"You stopped. Nobody stops any more.\"",
    R + "quiet_after.lingering.1": "\"I didn't go away. It's only that there was nobody left to look.\"",
    R + "quiet_after.lingering.2": "\"The gate opened on a Tuesday. We still went to school on Wednesday.\"",
    R + "quiet_after.lingering.3": "\"Pick up what we left. It remembers us better than we do.\"",
    R + "quiet_after.lingering.4": "\"He keeps the lamp for ships. There's no sea. Nobody has told him.\"",
    R + "quiet_after.lingering.5": "\"When he stops, you'll wake up somewhere loud. Say something to them for me.\"",
    R + "quiet_after.place.crossing": "The Crossing",
    R + "quiet_after.place.crossing.lore": "Wheat has grown up through the road. The signals still change for nobody.",
    R + "quiet_after.place.farm": "Pale Farm",
    R + "quiet_after.place.farm.lore": "The table is laid for four. The dust on the plates is even.",
    R + "quiet_after.place.chapel": "The White Chapel",
    R + "quiet_after.place.chapel.lore": "Flowers up to the door, and every name on the stones worn smooth.",
    R + "quiet_after.place.halt": "The Halt",
    R + "quiet_after.place.halt.lore": "The timetable lists a train for today. It has listed it for a long time.",
    R + "quiet_after.place.fair": "The Fairground",
    R + "quiet_after.place.fair.lore": "The wheel turns a little when the wind remembers to.",
    R + "quiet_after.place.harbour": "The Dry Harbour",
    R + "quiet_after.place.harbour.lore": "The boats lie where the sea put them down when it left.",
    R + "quiet_after.place.lighthouse": "The Leaning Lighthouse",
    R + "quiet_after.place.lighthouse.lore": "Someone climbs those stairs every night and lights the lamp for ships that will not come.",
    "message.projectzero.suspended_saint.hangs": "While the cables hold it, blows hardly reach it. Break the four winches.",
    "message.projectzero.suspended_saint.cut": "A cable tears loose. %s still hold.",
    "message.projectzero.suspended_saint.fallen": "The last cable is gone. The Saint is standing on its own feet.",
    "message.projectzero.suspended_saint.phase_two": "The Saint pulls its own strings out, and goes on praying.",
    "message.projectzero.last_keeper.phase_two": "Fog comes in from a sea that is not there.",
}
DROPS = (("lattice_husk", "husk_wire", 0, 2), ("wire_crawler", "husk_wire", 1, 2), ("lamp_husk", "lens_shard", 0, 2), ("suspended_saint", "saint_halo", 1, 2),
         ("pale_walker", "pale_straw", 1, 2), ("wire_shrike", "wire_feather", 0, 2), ("last_keeper", "keepers_bell", 1, 2))
BOSSES = ("suspended_saint", "last_keeper")


def attacks():
    wire = ("minecraft:block.chain.step", "minecraft:block.chain.place", "minecraft:entity.player.attack.sweep")
    lamp = ("minecraft:block.respawn_anchor.charge", "minecraft:block.beacon.activate", "minecraft:entity.evoker.cast_spell")
    jaw = ("minecraft:entity.spider.ambient", "minecraft:block.chain.step", "minecraft:entity.evoker_fangs.attack")
    heavy = ("minecraft:block.piston.extend", "minecraft:block.anvil.land", "minecraft:entity.generic.explode")
    choir = ("minecraft:block.beacon.ambient", "minecraft:block.bell.resonate", "minecraft:entity.evoker.cast_spell")
    straw = ("minecraft:block.grass.break", "minecraft:item.armor.equip_leather", "minecraft:entity.player.attack.sweep")
    bird = ("minecraft:entity.parrot.ambient", "minecraft:entity.phantom.swoop", "minecraft:entity.player.attack.crit")
    bell = ("minecraft:block.bell.use", "minecraft:block.bell.resonate", "minecraft:entity.player.attack.sweep")
    # ---- the Underside
    atk("lattice_husk", "hook_swipe", 11, 6, 3, 5, 16, 2.7, 110, 1.0, 9, 0.35, (0, 3), 40, 26, lunge=0.4, sounds=wire)
    atk("lattice_husk", "hook_pull", 14, 7, 3, 6, 22, 7.5, 24, 0.7, 8, 0.0, (3.2, 7.5), 26, 100, sounds=wire)
    atk("lattice_husk", "drop_slam", 14, 7, 6, 7, 24, 2.6, 160, 1.3, 16, 0.7, (2.4, 7), 24, 90, parry=False, sounds=heavy)
    atk("lamp_husk", "light_shot", 16, 8, 2, 7, 24, 1.5, 40, 0.0, 0, 0.0, (4, 18), 40, 56, sounds=lamp)
    atk("lamp_husk", "open_glare", 24, 10, 4, 12, 30, 1.5, 40, 0.0, 0, 0.0, (0, 10), 24, 170, parry=False, sounds=lamp)
    atk("lamp_husk", "post_claw", 11, 6, 3, 5, 18, 2.8, 100, 0.95, 9, 0.5, (0, 3.1), 34, 32, sounds=wire)
    atk("wire_crawler", "cutter_bite", 8, 5, 3, 4, 13, 2.2, 90, 1.0, 7, 0.2, (0, 2.8), 40, 24, lunge=0.5, sounds=jaw)
    atk("wire_crawler", "wire_leap", 13, 7, 7, 5, 22, 2.1, 120, 1.2, 13, 0.5, (3, 9), 32, 76, sounds=jaw)
    atk("wire_crawler", "cable_loop", 16, 8, 2, 7, 24, 1.5, 40, 0.0, 0, 0.0, (4, 12), 24, 130, sounds=wire)
    s = "suspended_saint"
    atk(s, "hand_sweep", 15, 7, 3, 7, 18, 6.4, 170, 1.05, 18, 1.0, (0, 6.6), 36, 36, sounds=wire)
    atk(s, "reach_down", 17, 8, 3, 9, 28, 6.6, 70, 1.4, 26, 0.7, (0, 7), 32, 60, sounds=heavy)
    atk(s, "lamp_gaze", 20, 10, 3, 32, 22, 1.5, 40, 0.0, 0, 0.0, (4, 30), 30, 170, parry=False, sounds=lamp)
    atk(s, "cable_lash", 18, 8, 3, 9, 26, 1.5, 40, 0.0, 0, 0.0, (5, 24), 30, 100, parry=False, sounds=wire)
    atk(s, "great_drop", 22, 10, 10, 12, 36, 1.5, 40, 0.0, 0, 0.0, (4, 20), 24, 200, parry=False, sounds=heavy)
    atk(s, "call_down", 22, 8, 4, 10, 24, 1.0, 20, 0.0, 0, 0.0, (0, 34), 18, 420, parry=False, sounds=choir)
    atk(s, "falling_sparks", 20, 8, 4, 10, 22, 1.0, 20, 0.0, 0, 0.0, (0, 34), 26, 220, parry=False, sounds=choir)
    atk(s, "unspool", 26, 10, 4, 40, 34, 1.0, 20, 0.0, 0, 0.0, (0, 24), 34, 280, parry=False, phase=2, sounds=wire)
    # ---- the Quiet After
    atk("pale_walker", "reap", 14, 7, 3, 7, 22, 3.4, 170, 1.05, 13, 0.4, (0, 3.6), 40, 36, sounds=straw)
    atk("pale_walker", "long_cut", 18, 8, 3, 9, 28, 3.8, 60, 1.35, 18, 0.5, (0, 4), 28, 70, sounds=straw)
    atk("wire_shrike", "dive", 9, 6, 5, 4, 18, 1.8, 100, 1.0, 5, 0.2, (0, 5), 40, 34, lunge=0.7, sounds=bird)
    k = "last_keeper"
    atk(k, "hook_sweep", 13, 7, 3, 6, 15, 4.8, 160, 1.0, 15, 0.7, (0, 5), 38, 32, chain="hook_fall", sounds=wire)
    atk(k, "hook_fall", 12, 7, 3, 9, 26, 5.0, 60, 1.35, 22, 0.5, (0, 5.2), 0, 46, sounds=heavy)
    atk(k, "hook_haul", 16, 8, 3, 8, 24, 11, 22, 0.8, 10, 0.0, (5, 11), 30, 110, sounds=wire)
    atk(k, "toll", 22, 9, 4, 12, 30, 1.0, 20, 0.0, 0, 0.0, (0, 22), 26, 190, parry=False, sounds=bell)
    atk(k, "turning_light", 20, 9, 4, 14, 24, 1.0, 20, 0.0, 0, 0.0, (0, 20), 28, 260, parry=False, sounds=lamp)
    atk(k, "lamp_flare", 15, 7, 2, 8, 22, 1.5, 40, 0.0, 0, 0.0, (4, 24), 32, 80, sounds=lamp)
    atk(k, "call_shrikes", 20, 8, 4, 10, 24, 1.0, 20, 0.0, 0, 0.0, (0, 30), 16, 420, parry=False, sounds=bell)
    atk(k, "into_the_fog", 13, 12, 3, 8, 26, 4.8, 130, 1.2, 18, 0.6, (3, 20), 34, 120, phase=2, sounds=bell)


def world(name, radius, ruins, mobs, boss, tier, lo, hi, hazard, strength):
    dump(D / f"projectzero/red_worlds/{name}.json", {"id": name, "name_key": f"{R}{name}.name", "civilization_key": f"{R}{name}.civilization", "palette": name, "terrain_style": name, "radius": radius,
         "ruin_set": ruins, "mob_set": [P + m for m in mobs], "boss": P + boss, "loot_tier": tier, "min_rank": lo, "max_rank": hi, "hazard": {"type": hazard, "active": "always", "strength": strength}})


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
        f = A / f"models/item/{n}.json"
        if not f.exists(): dump(f, {"parent": "minecraft:item/generated", "textures": {"layer0": f"{P}item/{n}"}})
    for n, (label, kind, weak, resist) in MOBS.items():
        lang.setdefault(f"entity.projectzero.{n}", label)
        lang.setdefault(f"item.projectzero.{n}_spawn_egg", f"{label.removeprefix('The ')} Spawn Egg")
        f = A / f"models/item/{n}_spawn_egg.json"
        if not f.exists(): dump(f, {"parent": "minecraft:item/template_spawn_egg"})
        dump(D / f"projectzero/affinities/{n}.json", {"kind": kind, "weak": weak, "resist": resist})
    for k, v in LINES.items(): lang.setdefault(k, v)
    if lang != before: lf.write_text(json.dumps(lang, indent=2, ensure_ascii=False) + "\n", encoding="utf-8")
    for mob, item, lo, hi in DROPS:
        dump(D / f"projectzero/loot_table/entities/{mob}.json", {"type": "minecraft:entity", "pools": [{"rolls": 1, "entries": [{"type": "minecraft:item", "name": P + item, "functions": [
            {"function": "minecraft:set_count", "count": {"type": "minecraft:uniform", "min": lo, "max": hi}},
            {"function": "minecraft:enchanted_count_increase", "enchantment": "minecraft:looting", "count": {"type": "minecraft:uniform", "min": 0, "max": 1}}]}]}]})
    tags = D / "projectzero/tags/entity_type"
    add_tag(tags / "gate_monsters.json", [P + m for m in MOBS])
    add_tag(tags / "bosses.json", [P + m for m in BOSSES])
    add_tag(D / "forge/tags/entity_type/bosses.json", [P + m for m in BOSSES])
    add_tag(D / "minecraft/tags/entity_type/fall_damage_immune.json", [P + m for m in ("lattice_husk", "wire_crawler", "suspended_saint", "wire_shrike", "last_keeper", "lingering")])
    add_tag(tags / "sounds_like/plate.json", [P + m for m in ("lattice_husk", "lamp_husk", "wire_crawler", "suspended_saint")])
    add_tag(tags / "sounds_like/spirit.json", [P + "last_keeper"])
    add_tag(tags / "sounds_like/soft.json", [P + m for m in ("pale_walker", "wire_shrike")])
    mine = D / "minecraft/tags/block/mineable"
    add_tag(mine / "pickaxe.json", [P + b for b in ("lattice_plate", "hung_cable", "cable_coil", "cable_winch", "faded_plaster")])
    add_tag(mine / "axe.json", [P + b for b in ("faded_shingles", "keepsake")])
    add_tag(mine / "shovel.json", [P + "faded_turf"])
    # ---- the two worlds
    world("underside", 320, ["gate_square", "last_light", "hollow_market", "cable_yard", "leaning_tower", "fallen_block", "the_loom"], ("lattice_husk", "lamp_husk", "wire_crawler"), "suspended_saint", "S", "S", "S", "gaze", 1.0)
    world("quiet_after", 320, ["crossing", "farm", "chapel", "halt", "fair", "harbour", "lighthouse"], ("pale_walker", "wire_shrike"), "last_keeper", "A", "A", "A", "fade", 1.0)
    for name, rain, sky, fog, water, grass, leaf in (("underside", False, 0x15181F, 0x23262E, 0x2A3A44, 0x565A50, 0x4E5248), ("quiet_after", False, 0xCBD6DC, 0xE2E2DC, 0x9DB6BE, 0xBFC2A4, 0xB6BC9E)):
        dump(D / f"projectzero/worldgen/biome/{name}.json", {"has_precipitation": rain, "temperature": 0.6, "downfall": 0.3,
             "effects": {"sky_color": sky, "fog_color": fog, "water_color": water, "water_fog_color": water, "grass_color": grass, "foliage_color": leaf}, "spawners": {}, "spawn_costs": {}, "carvers": {}, "features": []})
    p, m = P, "minecraft:"
    recipe("lattice_plate", ["IWI", "WIW", "IWI"], {"I": m + "iron_ingot", "W": p + "husk_wire"}, p + "lattice_plate", 16)
    recipe("hung_cable", ["W", "C", "W"], {"W": p + "husk_wire", "C": m + "chain"}, p + "hung_cable", 6)
    recipe("cable_coil", ["CC", "CC"], {"C": p + "hung_cable"}, p + "cable_coil")
    recipe("cable_winch", ["ICI", "PPP"], {"I": m + "iron_ingot", "C": p + "cable_coil", "P": p + "lattice_plate"}, p + "cable_winch")
    recipe("lead_from_husk_wire", ["WW ", "WS ", "  W"], {"W": p + "husk_wire", "S": m + "string"}, m + "lead", 3)
    recipe("sea_lantern_from_lens_shards", ["LGL", "GLG", "LGL"], {"L": p + "lens_shard", "G": m + "glowstone_dust"}, m + "sea_lantern", 6)
    recipe("spyglass_from_lens_shard", ["L", "C", "C"], {"L": p + "lens_shard", "C": m + "copper_ingot"}, m + "spyglass")
    recipe("beacon_from_saint_halo", ["GGG", "GHG", "OOO"], {"G": m + "glass", "H": p + "saint_halo", "O": m + "obsidian"}, m + "beacon")
    recipe("pale_wheat", ["S", "S"], {"S": p + "pale_straw"}, p + "pale_wheat", 6)
    recipe("hay_block_from_pale_straw", ["SSS", "SSS", "SSS"], {"S": p + "pale_straw"}, m + "hay_block", 3)
    recipe("faded_turf", ["DDD", "DSD", "DDD"], {"D": m + "coarse_dirt", "S": p + "pale_straw"}, p + "faded_turf", 8)
    recipe("faded_plaster", ["CCC", "CSC", "CCC"], {"C": m + "calcite", "S": p + "pale_straw"}, p + "faded_plaster", 8)
    recipe("faded_shingles", ["SSS", "PWP"], {"S": m + "birch_slab", "P": p + "pale_straw", "W": m + "light_blue_dye"}, p + "faded_shingles", 6)
    recipe("arrows_from_wire_feathers", ["F", "S", "W"], {"F": m + "flint", "S": m + "stick", "W": p + "wire_feather"}, m + "arrow", 10)
    recipe("keepsake", ["WPW", "WWW"], {"W": m + "birch_planks", "P": p + "faded_photo"}, p + "keepsake")
    recipe("bell_from_keepers_bell", ["SSS", "SKS"], {"S": m + "stone", "K": p + "keepers_bell"}, m + "bell", 2)
    recipe("lodestone_from_keepers_bell", ["BBB", "BKB", "BBB"], {"B": m + "chiseled_stone_bricks", "K": p + "keepers_bell"}, m + "lodestone", 2)


if __name__ == "__main__":
    for f in (lattice_plate, hung_cable, cable_coil, cable_winch, pale_wheat, faded_turf, faded_plaster, faded_shingles, keepsake, parts, models, attacks, data): f()
