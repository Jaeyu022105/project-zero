"""The railway's own blocks (DESIGN-DOCUMENT §16f): the cattle guard at the ends of raised bridges
and the slanted beam of truss bridges.

Run from the repo root: python tools/textures/railway_blocks.py
"""
import json

import transit_blocks as tb
from streetscape_blocks import LANG, NS, STATES, TAGS, TEX, add_tag, loot, shaped, write_json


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


def main():
    brace()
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


if __name__ == "__main__":
    main()
