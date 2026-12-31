"""Windmill sails and water wheel (DESIGN-DOCUMENT §48): drawings, the still hubs, the parts the game turns, items and data.

Parts are drawn upright with their middle at (8, 8, 8) and the axle along north and south; MillWheelClient puts them together.
Run from the repo root (safe to run again):  python tools/textures/mill_wheels.py
"""
import json
import random

from streetscape_blocks import LANG, NS, TAGS, TEX, add_tag, box, draw, facing_state, item, loot, model, s, save_png, shaped


def axle():
    """A round oak shaft along the picture: long checks, two iron hoops."""
    r = random.Random(4)
    row = [0.62, 0.76, 0.9, 1.0, 1.08, 1.12, 1.1, 1.06, 1.0, 0.98, 0.92, 0.86, 0.8, 0.72, 0.64, 0.56]
    check = {(x, 5) for x in range(5, 11)} | {(x, 10) for x in range(6, 13)} | {(9, 6), (4, 11)}

    def f(x, y):
        if x in (1, 2, 13, 14):
            return s((78, 80, 84), row[y] * (1.15 if x in (1, 13) else 0.85))
        return s((120, 88, 52), row[y] * (0.7 if (x, y) in check else r.choice((0.95, 1.0, 1.04))))
    return draw(f)


def axle_end():
    """The shaft's cut end: rings round a square iron pin."""
    def f(x, y):
        d = max(abs(x - 7.5), abs(y - 7.5)) * 0.55 + ((x - 7.5) ** 2 + (y - 7.5) ** 2) ** 0.5 * 0.45
        if d < 2.2:
            return s((92, 94, 100), 1.25 if x + y < 14 else 0.8)
        return s((158, 122, 76), 0.78 if d > 7.4 else 0.86 if int(d * 1.5) % 2 else 1.05)
    return draw(f)


def spar():
    """Pale, sun-dried larch: straight grain up the picture, a knot, a bolt."""
    r = random.Random(9)
    col = [r.choice((0.88, 0.96, 1.0, 1.05, 1.1)) for _ in range(16)]

    def f(x, y):
        if (x - 11) ** 2 + (y - 4) ** 2 < 3:
            return s((140, 104, 64), 0.72 if (x, y) == (11, 4) else 0.9)
        if (x - 4) ** 2 + (y - 11) ** 2 < 2.2:
            return s((70, 72, 78), 1.3 if (x, y) == (3, 10) else 0.95)
        return s((168, 136, 92), col[x] * (0.93 if (y + x * 5) % 13 == 0 else 1))
    return draw(f)


def cloth():
    """Off-white canvas laced to its frame: slack folds, a sewn seam, a square patch."""
    def f(x, y):
        k = 1.0 + (0.05 if (x + y // 3) % 7 < 2 else -0.05 if (x + y // 3) % 7 == 4 else 0)
        base = (226, 216, 192)
        if 9 <= x <= 13 and 8 <= y <= 12:
            base, k = (204, 184, 148), 0.92 if x in (9, 13) or y in (8, 12) else 1.0
        elif y in (3, 4):
            k *= 0.86 if (x + y) % 3 == 0 else 1.05
        if x == 0 and y % 4 == 1:
            return s((116, 92, 62), 1)
        return s(base, k)
    return draw(f)


def rim():
    """The wheel's side: a wet elm board, dark along its lower edge, with pegs and green in the joints."""
    r = random.Random(21)

    def f(x, y):
        if x in (0, 8):
            return s((62, 74, 40), 0.8 + 0.3 * ((y * 7) % 3 == 0))
        if (x % 8, y) in ((3, 4), (5, 11)):
            return s((168, 134, 88), 1.0)
        k = (1.08 if y < 2 else 0.74 if y > 12 else 0.96) * r.choice((0.94, 1.0, 1.0, 1.06)) * (0.86 if y == 7 and x % 5 else 1)
        return s((112, 78, 48), k)
    return draw(f)


def paddle():
    """A paddle board: three planks across, soaked dark toward the outer edge, slime at the bottom."""
    r = random.Random(33)

    def f(x, y):
        if y in (5, 10):
            return s((44, 32, 24), 1)
        wet = 1.12 - 0.035 * (15 - y)
        if y < 3 and r.random() < 0.45:
            return s((82, 96, 50), 0.95)
        return s((104, 80, 56), wet * r.choice((0.92, 1.0, 1.05)) * (1.1 if y in (4, 9, 15) else 1))
    return draw(f)


def models():
    hub = {"side": "mill_axle", "end": "mill_axle_end", "spar": "windmill_spar"}
    along = dict(e={"rotation": 0}, w={"rotation": 0}, u={"rotation": 90}, d={"rotation": 90})
    shaft = lambda a, b, z0, z1: box([a, a, z0], [b, b, z1], "#side", n={"texture": "#end", "uv": [0, 0, 16, 16]}, s={"texture": "#end", "uv": [0, 0, 16, 16]}, **along)
    model("windmill_sails", hub, [shaft(4, 12, 2, 16), shaft(5.5, 10.5, 0, 2)])
    model("water_wheel", hub, [shaft(4, 12, 0, 16)])
    for n in ("windmill_sails", "water_wheel"):
        facing_state(n)

    # one arm: a bare stock at the hub, then two-block lengths of lattice with cloth behind it
    wood = {"spar": "windmill_spar", "cloth": "windmill_cloth"}
    model("windmill_spar", wood, [box([6, -4, 6.5], [10, 20, 9.5], "#spar")])
    bars = [box([9, y, 7.6], [23, y + 1, 8.4], "#spar") for y in (-4, 3, 10, 17)]
    frame = [box([7, -8, 7], [9, 24, 9], "#spar"), box([22, -8, 7.5], [23, 24, 8.5], "#spar"), box([4, -8, 7.4], [7, 24, 8], "#spar")]
    panel = [box([9, y, 8.4], [22, y + 16, 8.7], "#cloth", "ns", n={"uv": [0, 0, 13, 16]}, s={"uv": [13, 0, 0, 16]}) for y in (-8, 8)]
    model("windmill_cloth", wood, frame + bars + panel)

    wet = {"rim": "water_wheel_rim_board", "paddle": "water_wheel_paddle"}
    side = [box([x0, 4.5, z], [x0 + 17.4, 11, z + 2], "#rim", "nsud") for z in (-1, 15) for x0 in (-9.2, 7.8)]
    sole = [box([x0, 4.5, 1], [x0 + 17.4, 5.5, 15], "#paddle", "ud") for x0 in (-9.2, 7.8)]
    board = [box([7.3, 4, 0.5], [8.7, 17, 15.5], "#paddle")]
    model("water_wheel_rim", wet, side + sole + board)
    model("water_wheel_spoke", {**wet, "rim": "windmill_spar"}, [box([7, -16, z], [9, 32, z + 2], "#rim", "nsew") for z in (-0.5, 14.5)])

    # what is held and shown in the slot: the whole thing small
    d = {"gui": {"rotation": [20, 200, 0], "scale": [0.95, 0.95, 0.95]}, "ground": {"translation": [0, 3, 0], "scale": [0.5, 0.5, 0.5]},
         "fixed": {"rotation": [0, 180, 0], "scale": [1, 1, 1]}, "thirdperson_righthand": {"rotation": [60, 45, 0], "translation": [0, 2.5, 0], "scale": [0.5, 0.5, 0.5]},
         "firstperson_righthand": {"rotation": [0, 45, 0], "scale": [0.55, 0.55, 0.55]}, "firstperson_lefthand": {"rotation": [0, 225, 0], "scale": [0.55, 0.55, 0.55]}}
    arms = [box([7.4, 0, 6.6], [8.6, 16, 7.6], "#spar"), box([0, 7.4, 6.6], [16, 8.6, 7.6], "#spar"),
            box([8.6, 10, 7], [11.5, 15.6, 7.3], "#cloth"), box([4.5, 0.4, 7], [7.4, 6, 7.3], "#cloth"),
            box([10, 4.5, 7], [15.6, 7.4, 7.3], "#cloth"), box([0.4, 8.6, 7], [6, 11.5, 7.3], "#cloth"), shaft(6.8, 9.2, 6, 12)]
    model("windmill_sails_item", {**hub, **wood}, arms, display=d)
    ring = []
    for z in (4.5, 10.5):
        ring += [box([4, 14, z], [12, 15.5, z + 1], "#rim"), box([4, 0.5, z], [12, 2, z + 1], "#rim"), box([0.5, 4, z], [2, 12, z + 1], "#rim"), box([14, 4, z], [15.5, 12, z + 1], "#rim"),
                 box([2, 12, z], [4, 14, z + 1], "#rim"), box([12, 12, z], [14, 14, z + 1], "#rim"), box([2, 2, z], [4, 4, z + 1], "#rim"), box([12, 2, z], [14, 4, z + 1], "#rim"),
                 box([7.4, 2, z], [8.6, 14, z + 1], "#spar"), box([2, 7.4, z], [14, 8.6, z + 1], "#spar")]
    boards = [box(a, b, "#paddle") for a, b in (([7.5, 13, 5.5], [8.5, 16, 10.5]), ([7.5, 0, 5.5], [8.5, 3, 10.5]), ([0, 7.5, 5.5], [3, 8.5, 10.5]), ([13, 7.5, 5.5], [16, 8.5, 10.5]),
                                                ([2.4, 2.4, 5.5], [3.8, 3.8, 10.5]), ([12.2, 2.4, 5.5], [13.6, 3.8, 10.5]), ([2.4, 12.2, 5.5], [3.8, 13.6, 10.5]), ([12.2, 12.2, 5.5], [13.6, 13.6, 10.5]))]
    model("water_wheel_item", {**hub, **wet}, ring + boards + [shaft(6.8, 9.2, 3, 13)], display=d)
    for n in ("windmill_sails", "water_wheel"):
        item(n, n + "_item")


def main():
    for n, im in {"mill_axle": axle(), "mill_axle_end": axle_end(), "windmill_spar": spar(), "windmill_cloth": cloth(), "water_wheel_rim_board": rim(),
                  "water_wheel_paddle": paddle()}.items():
        save_png(im, TEX / f"{n}.png")
    models()
    loot("windmill_sails")
    loot("water_wheel")
    shaped("windmill_sails", ["WSW", "SLS", "WSW"], {"W": "#minecraft:wool", "S": "minecraft:stick", "L": "#minecraft:logs"})
    shaped("water_wheel", ["PSP", "SLS", "PSP"], {"P": "#minecraft:planks", "S": "minecraft:stick", "L": "#minecraft:logs"})
    add_tag(TAGS / "block/mineable/axe.json", ["windmill_sails", "water_wheel"])
    text = LANG.read_text(encoding="utf-8")
    want = {f"block.{NS}.windmill_sails": "Windmill Sails", f"block.{NS}.water_wheel": "Water Wheel"}
    new = [f'  "{k}": {json.dumps(v)}' for k, v in want.items() if k not in json.loads(text)]
    if new:
        anchor = f'  "block.{NS}.asphalt_slab": "Asphalt Slab",\n'
        assert anchor in text
        LANG.write_text(text.replace(anchor, anchor + ",\n".join(new) + ",\n"), encoding="utf-8")


if __name__ == "__main__":
    main()
