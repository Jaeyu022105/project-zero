"""The railway's own blocks (DESIGN-DOCUMENT §16f): the track with its points, levers and signals, the cattle guard at
the ends of raised bridges and the slanted beam of truss bridges.

Run from the repo root: python tools/textures/railway_blocks.py
"""
import json

import transit_blocks as tb
from streetscape_blocks import LANG, LOOT, NS, STATES, TAGS, TEX, add_tag, loot, shaped, write_json


def bar_art():
    """A worn steel bar, its top edge rubbed bright by hooves and boots, rivets where it is bolted down."""
    base = [(92, 98, 104), (122, 129, 135), (148, 155, 160), (108, 114, 120)]

    def px(x, y):
        c = base[y % 4]
        d = ((x * 7 + (y // 4) * 5) % 11 == 0) * -14 + ((x + y // 4 * 3) % 8 == 2) * 10
        if x in (1, 14) and y % 4 in (1, 2):
            return (70, 72, 76)
        if (x * 5 + y * 3) % 23 == 0:
            return (133, 98, 74)                       # a fleck of rust
        return tuple(max(0, min(255, v + d)) for v in c)
    return tb.paint(px)


def pit_art():
    """The pit under the bars: tarred sleepers' ends round a dark hollow."""
    def px(x, y):
        edge = min(x, y, 15 - x, 15 - y)
        if edge == 0:
            return (74, 72, 70) if (x + y) % 5 else (62, 60, 59)
        if edge == 1:
            return (48, 46, 46)
        return (24, 23, 25) if (x * 3 + y * 7) % 9 else (33, 31, 32)
    return tb.paint(px)


def brace_art():
    """A riveted steel strut: bright rolled edges, a darker web and a row of rivets, streaked where rain runs down it."""
    def px(x, y):
        if x in (0, 15):
            return (126, 134, 142)
        if x in (1, 14):
            return (72, 78, 85)
        v = 98 + ((x * 5 + (y // 5) * 3) % 7) - 3
        if x in (4, 11) and y % 4 == 1:
            return (146, 153, 160)                     # a rivet and the shade under it
        if x in (4, 11) and y % 4 == 2:
            return (66, 71, 77)
        if x == 8 and y % 9 < 5 or (x, y % 11) == (6, 7):
            return (112, 92, 78)
        return (v, v + 7, v + 14)
    return tb.paint(px)


def brace():
    brace_art().save(TEX / "steel_brace.png")
    parts = [tb.slope(tb.flat([7, 5, 0], [9, 11, 16], "#steel", "nsewud"))]
    for y0 in (4, 11):                                 # the two flanges of an I-beam
        parts.append(tb.slope(tb.flat([5, y0, 0], [11, y0 + 1, 16], "#steel", "nsewud")))
    tb.model("steel_brace", {"steel": f"{NS}:block/steel_brace"}, parts)
    write_json(STATES / "steel_brace.json", {"variants": {
        f"facing={d}": {"model": f"{NS}:block/steel_brace", **({"y": r} if r else {})}
        for d, r in (("north", 0), ("east", 90), ("south", 180), ("west", 270))}})
    tb.item("steel_brace")
    shaped("steel_brace", ["  B", " B ", "B  "], {"B": f"{NS}:steel_beam"}, 6)
    loot("steel_brace")
    add_tag(TAGS / "block/mineable/pickaxe.json", ("steel_brace",))


def rail_art():
    """Rolled steel, in rows: 0-3 the running surface, worn bright; 5-7 the web; 9-11 the foot, brown with rust."""
    def px(x, y):
        n = (x * 7 + y * 13) % 5
        if y < 5:
            c = (206, 212, 216) if y in (1, 2) else (158, 164, 170)
            return tuple(v - n * 3 for v in c)
        if y < 9:
            return tuple(v - n * 4 for v in ((92, 82, 78) if (x * 3 + y) % 11 else (120, 84, 62)))
        if x % 8 in (3, 4) and y in (10, 11):
            return (58, 56, 58)                        # a spike's head
        return tuple(v - n * 5 for v in (112, 84, 68))
    return tb.paint(px)


def sleeper_art():
    """Tarred oak, its grain along the sleeper; the ends a little greyer."""
    grain = (0, -9, 6, -4, 3, -12, 0, 8, -6, 2, -10, 5, -3, 0, -8, 4)

    def px(x, y):
        v = grain[y] + ((x // 3 * 5 + y * 3) % 7) - 3
        if (x * 5 + y * 11) % 37 == 0:
            v -= 22                                    # a crack
        return (92 + v, 70 + v, 50 + v)
    return tb.paint(px)


def concrete_sleeper_art():
    def px(x, y):
        v = ((x * 7 + y * 5) % 9) - 4 - (10 if (x * 3 + y * 7) % 41 == 0 else 0)
        return (166 + v, 166 + v, 160 + v)
    return tb.paint(px)


def lamp_art(lit, shape):
    """A signal's glass, 16 across: an arrow of bright bulbs, or the same bulbs dark."""
    rows = {"up": ("...##...", "..####..", ".######.", "##.##.##", "...##...", "...##...", "...##...", "...##..."),
            "left": ("...#....", "..##....", ".###....", "########", "########", ".###....", "..##....", "...#....")}
    rows["right"] = tuple(r[::-1] for r in rows["left"])

    def px(x, y):
        on = rows[shape][y // 2][x // 2] == "#"
        if not on:
            return (22, 24, 27) if (x + y) % 7 else (30, 32, 36)
        core = x % 2 == 0 and y % 2 == 0
        if lit:
            return (236, 255, 240) if core else (120, 255, 160)
        return (56, 70, 62) if core else (40, 50, 46)
    return tb.paint(px)


def disc_art(lit):
    """The lever's target: a round plate, green for the line itself, amber for a branch."""
    def px(x, y):
        d = ((x - 7.5) ** 2 + (y - 7.5) ** 2) ** 0.5
        if d > 7.4:
            return None
        if d > 5.8:
            return (232, 232, 226)
        base = (250, 176, 52) if lit else (70, 206, 116)
        return tuple(min(255, int(c + (40 if d < 2.6 else 0))) for c in base)
    return tb.paint(px)


def painted_art(base):
    def px(x, y):
        v = ((x * 5 + y * 3) % 7) - 3 + (14 if x in (0, 15) else 0)
        return tuple(max(0, min(255, c + v)) for c in base)
    return tb.paint(px)


def faced(d0):
    return (("north", d0), ("east", (d0 + 90) % 360), ("south", (d0 + 180) % 360), ("west", (d0 + 270) % 360))


def track():
    """Track itself is drawn by the mod (client/transit/TrackModel); these are its pictures and the item."""
    for name, im in (("track_rail", rail_art()), ("track_sleeper", sleeper_art()), ("track_sleeper_concrete", concrete_sleeper_art())):
        im.convert("RGB").save(TEX / f"{name}.png")
    parts = []
    for z in (1, 9):
        parts.append(tb.flat([0, 0, z], [16, 2, z + 5], "#wood", "nsewud", (0, 0, 16, 5)))
    for x in (3, 11):
        parts.append(tb.flat([x, 2, 0], [x + 2, 4, 16], "#rail", "nsewu", (0, 5, 16, 7),
                             u={"uv": [0, 0, 16, 2], "rotation": 90}))
    tb.model("track", {"wood": f"{NS}:block/track_sleeper", "rail": f"{NS}:block/track_rail",
                       "particle": f"{NS}:block/track_sleeper"}, parts)
    for name in ("track", "track_bend"):
        write_json(STATES / f"{name}.json", {"variants": {"": {"model": f"{NS}:block/track"}}})
    tb.item("track")
    shaped("track", ["I I", "WGW", "I I"], {"I": "minecraft:iron_ingot", "W": "minecraft:stick", "G": "minecraft:gravel"}, 16)
    loot("track")
    write_json(LOOT / "track_bend.json", {"type": "minecraft:block", "pools": [{"rolls": 1, "entries": [
        {"type": "minecraft:item", "name": f"{NS}:track"}], "conditions": [{"condition": "minecraft:survives_explosion"}]}]})
    add_tag(TAGS / "block/mineable/pickaxe.json", ("track", "track_bend"))


def switch_stand():
    """A cast-iron ground frame, a long lever with a white grip, and the target on its post: it turns with the lever.
    Faces north, toward the one who works it."""
    for name, im in (("switch_target_line", disc_art(False)), ("switch_target_branch", disc_art(True)),
                     ("switch_iron", painted_art((58, 62, 68))), ("switch_grip", painted_art((214, 210, 200)))):
        im.save(TEX / f"{name}.png")
    for thrown in (False, True):
        el = [tb.flat([2, 0, 3], [14, 2, 13], "#iron", "nsewud"),
              tb.flat([4, 2, 6], [7, 6, 10], "#iron", "nsewud"),              # the quadrant the lever moves in
              tb.flat([10.2, 2, 7.2], [11.8, 12, 8.8], "#iron", "nsewud")]     # the target's post
        lever = tb.flat([5, 3, 7.4], [6.2, 15, 8.6], "#iron", "nsewud"), tb.flat([4.7, 12, 7.1], [6.5, 16, 8.9], "#grip", "nsewud")
        for part in lever:
            part["rotation"] = {"origin": [5.6, 3, 8], "axis": "x", "angle": 22.5 if thrown else -22.5}
            el.append(part)
        target = "#branch" if thrown else "#line"
        # across the track for the branch, along it for the line, as the old ones turn
        if thrown:
            disc = tb.flat([7, 11, 7.7], [15, 19, 8.3], target, "ns")
        else:
            disc = tb.flat([10.7, 11, 4], [11.3, 19, 12], target, "ew")
        tb.glow(disc)["shade"] = False
        el.append(disc)
        tb.model("switch_stand_thrown" if thrown else "switch_stand", {
            "iron": f"{NS}:block/switch_iron", "grip": f"{NS}:block/switch_grip", "line": f"{NS}:block/switch_target_line",
            "branch": f"{NS}:block/switch_target_branch", "particle": f"{NS}:block/switch_iron"}, el, ao=False)
    write_json(STATES / "switch_stand.json", {"variants": {
        f"facing={d},thrown={t}": {"model": f"{NS}:block/switch_stand" + ("_thrown" if t == "true" else ""), **({"y": a} if a else {})}
        for d, a in faced(0) for t in ("false", "true")}})
    tb.item("switch_stand", display=tb.tall_display(0.55))
    shaped("switch_stand", ["L ", "II"], {"L": "minecraft:lever", "I": "minecraft:iron_ingot"}, 1)
    loot("switch_stand")
    add_tag(TAGS / "block/mineable/pickaxe.json", ("switch_stand",))


def track_signal():
    """A post with a hooded head of three arrows, two and a half blocks tall; the one for the way ahead is lit."""
    for shape in ("up", "left", "right"):
        for lit in (False, True):
            lamp_art(lit, shape).save(TEX / f"track_signal_{shape}{'_lit' if lit else ''}.png")
    painted_art((38, 40, 45)).save(TEX / "track_signal_case.png")
    for way, on in (("straight", "up"), ("left", "left"), ("right", "right")):
        el = [tb.flat([5, 0, 5], [11, 2, 11], "#iron", "nsewud"), tb.flat([7, 2, 7], [9, 17, 9], "#iron", "nsew"),
              tb.flat([0, 16, 6.5], [16, 32, 9.5], "#case", "nsewud")]
        for shape, x0, y0 in (("left", 8.6, 17), ("up", 4.6, 24.2), ("right", 0.6, 17)):       # as seen from the north
            lit = shape == on
            lens = tb.flat([x0, y0, 6.3], [x0 + 6.8, y0 + 6.8, 6.5], f"#{shape}", "n")
            if lit:
                tb.glow(lens)["shade"] = False
            el.append(lens)
            el.append(tb.flat([x0 - 0.2, y0 + 6.8, 4.2], [x0 + 7, y0 + 7.2, 6.5], "#case", "nsewud"))   # its hood
        tb.model(f"track_signal_{way}", {
            "iron": f"{NS}:block/switch_iron", "case": f"{NS}:block/track_signal_case", "particle": f"{NS}:block/switch_iron",
            **{s: f"{NS}:block/track_signal_{s}{'_lit' if s == on else ''}" for s in ("up", "left", "right")}}, el, ao=False)
    write_json(STATES / "track_signal.json", {"variants": {
        f"facing={d},way={w}": {"model": f"{NS}:block/track_signal_{w}", **({"y": a} if a else {})}
        for d, a in faced(0) for w in ("straight", "left", "right")}})
    tb.item("track_signal", "track_signal_straight", tb.tall_display(0.36))
    shaped("track_signal", ["R", "G", "I"], {"R": "minecraft:redstone_lamp", "G": "minecraft:green_dye", "I": "minecraft:iron_ingot"}, 1)
    loot("track_signal")
    add_tag(TAGS / "block/mineable/pickaxe.json", ("track_signal",))


def words():
    text = LANG.read_text(encoding="utf-8")
    last = f'  "block.{NS}.cattle_guard": "Cattle Guard",\n'
    for key, name in ((f"block.{NS}.track", "Railway Track"), (f"block.{NS}.track_bend", "Railway Track"),
                      (f"block.{NS}.switch_stand", "Points Lever"), (f"block.{NS}.track_signal", "Points Signal"),
                      (f"message.{NS}.points_branch", "The points are set for the side track"),
                      (f"message.{NS}.points_straight", "The points are set straight on"),
                      (f"message.{NS}.points_locked", "The lever is locked: a train is coming over the points"),
                      (f"message.{NS}.points_diverted", "Someone pulled the lever: this train is going to %s now.")):
        if f'"{key}"' not in text:
            text = text.replace(last, last + f'  "{key}": "{name}",\n')
    LANG.write_text(text, encoding="utf-8")
    json.loads(text)


def main():
    brace()
    track()
    switch_stand()
    track_signal()
    for name, im in (("cattle_guard_bar", bar_art()), ("cattle_guard_pit", pit_art())):
        im.save(TEX / f"{name}.png")
    parts = [tb.flat([0, 0, 0], [16, 8, 16], "#pit", "nsewud", (0, 0, 16, 16))]
    for z0, z1 in ((0, 2), (14, 16)):                  # the frame the bars are bolted to
        parts.append(tb.flat([0, 8, z0], [16, 13, z1], "#bar", "nsewu", (0, 0, 16, 5)))
    for n, x0 in enumerate((0.5, 4.5, 8.5, 12.5)):     # four bars across the way
        parts.append(tb.flat([x0, 13, 0], [x0 + 3, 16, 16], "#bar", "nsewud", (0, 4 * n, 16, 4 * n + 4),
                             u={"uv": [0, 4 * n, 16, 4 * n + 4], "rotation": 90}))
    tb.model("cattle_guard", {"bar": f"{NS}:block/cattle_guard_bar", "pit": f"{NS}:block/cattle_guard_pit",
                              "particle": f"{NS}:block/cattle_guard_bar"}, parts)
    write_json(STATES / "cattle_guard.json", {"variants": {
        "axis=x": {"model": f"{NS}:block/cattle_guard"}, "axis=z": {"model": f"{NS}:block/cattle_guard", "y": 90}}})
    tb.item("cattle_guard")
    shaped("cattle_guard", ["BBB", "S S"], {"B": "minecraft:iron_bars", "S": "minecraft:stone_bricks"}, 4)
    loot("cattle_guard")
    add_tag(TAGS / "block/mineable/pickaxe.json", ("cattle_guard",))
    text = LANG.read_text(encoding="utf-8")
    if "cattle_guard" not in text:
        anchor = f'  "block.{NS}.asphalt_slab": "Asphalt Slab",\n'
        assert anchor in text
        text = text.replace(anchor, anchor + f'  "block.{NS}.cattle_guard": "Cattle Guard",\n')
        LANG.write_text(text, encoding="utf-8")
    if "steel_brace" not in text:
        anchor = f'  "block.{NS}.cattle_guard": "Cattle Guard",\n'
        text = text.replace(anchor, anchor + f'  "block.{NS}.steel_brace": "Steel Brace",\n')
        LANG.write_text(text, encoding="utf-8")
    json.loads(text)
    words()


if __name__ == "__main__":
    main()
