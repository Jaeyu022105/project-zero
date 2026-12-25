"""The cargo wagon in a town's cart yard (DESIGN-DOCUMENT §16a): bed with sideboards, spoked wheels, shaft and grain
sacks. Everything is built from whole-pixel boxes, the round wheels too, so it still looks like Minecraft.

Run from the repo root: python tools/textures/wagon.py
"""
import json

from streetscape_blocks import (LANG, NS, STATES, TAGS, TEX, add_tag, box, draw, facing_state, item, loot, model, s,
                                shaped, t, write_json)

SIDES = (("north", 0), ("east", 90), ("south", 180), ("west", 270))
BLOCKS = {"wagon_bed": "Wagon Bed", "wagon_wheel": "Wagon Wheel", "small_wagon_wheel": "Small Wagon Wheel",
          "wagon_shaft": "Wagon Shaft", "grain_sacks": "Grain Sacks"}


# ------------------------------------------------------------------ textures
def boards():
    """Weathered elm boards, eight pixels wide, greyed along the edges, an iron nail near each end."""
    def f(x, y):
        b, r = y // 8, y % 8
        if r == 7:
            return (52, 36, 26)
        if x in (2, 13) and r == 3:
            return (62, 60, 62)
        k = 1.0 + (0.09 if r == 0 else 0) + ((x * 3 + b * 5) // 4 % 3 - 1) * 0.03
        if (x + b * 6 + r * 5) % 13 < 4 and r in (2, 5):
            k -= 0.13
        return s((104, 74, 50) if b else (114, 82, 56), k)
    return draw(f)


def felloe():
    """The wheel's ash wood: pale, straight-grained, darker at the joints."""
    def f(x, y):
        k = (1.05, 0.96, 1.0, 0.90)[(x + y // 5) % 4]
        if y % 8 == 7:
            k = 0.74
        return s((178, 137, 88), k)
    return draw(f)


def tyre():
    """The iron tyre: forged and dark, rubbed bright where it meets the road, a little rust."""
    def f(x, y):
        v = 82 + ((x * 5 + y * 3) % 5) * 4 + (30 if y in (7, 8) and x % 5 else 0)
        if (x * 7 + y * 11) % 29 == 0:
            return (118, 80, 58)
        return (v, v + 2, v + 6)
    return draw(f)


def burlap():
    """Sackcloth: a coarse over-and-under weave with a stitched seam and a few loose threads."""
    def f(x, y):
        k = 1.05 if (x + y) % 2 else 0.93
        if x == 12:
            k = 0.72 if y % 3 else 1.18
        if (x * 5 + y * 9) % 31 == 0:
            k = 1.2
        if y > 12:
            k -= 0.10
        return s((190, 158, 106), k)
    return draw(f)


def twine():
    def f(x, y):
        return s((122, 84, 48), (1.15, 0.95, 0.75)[(x + y) % 3])
    return draw(f)


# ------------------------------------------------------------------ models
def el(frm, to, tex, faces="nsewud", **over):
    """box() that keeps the texture at one texel per pixel, wherever the part sits."""
    size = [b - a for a, b in zip(frm, to)]
    dims = {"n": (0, 1), "s": (0, 1), "e": (2, 1), "w": (2, 1), "u": (0, 2), "d": (0, 2)}
    uv = {}
    for f in faces:
        a, b = dims[f]
        w, h = min(16, size[a]), min(16, size[b])
        u0, v0 = min(abs(frm[a]) % 16, 16 - w), min(abs(frm[b]) % 16, 16 - h)
        uv[f] = {"uv": [u0, v0, u0 + w, v0 + h], **over.get(f, {})}
    return box(frm, to, tex, faces, **uv)


def turn(e, axis, angle, origin):
    return {**e, "rotation": {"origin": origin, "axis": axis, "angle": angle}}


def rects(cells):
    """Joins grid cells into as few rectangles as a simple sweep finds."""
    left, out = set(cells), []
    while left:
        x, y = min(left, key=lambda c: (c[1], c[0]))
        w = 1
        while (x + w, y) in left:
            w += 1
        h = 1
        while all((x + i, y + h) in left for i in range(w)):
            h += 1
        left -= {(x + i, y + j) for i in range(w) for j in range(h)}
        out.append((x, y, w, h))
    return out


def wheel(name, n):
    """A wheel {n} cells of two pixels across, standing on the ground, its back three pixels off the bed."""
    c, r = (n - 1) / 2, n / 2
    ring, iron = [], []
    for y in range(n):
        for x in range(n):
            d = ((x - c) ** 2 + (y - c) ** 2) ** 0.5
            if d <= r - 1:
                if d > r - 2.1:
                    ring.append((x, y))
            elif d <= r + 0.05:
                iron.append((x, y))
    parts = []
    for cells, tex, z0, z1 in ((iron, "#iron", 11, 14), (ring, "#wood", 11.5, 13.5)):
        for x, y, w, h in rects(cells):
            x0 = 8 - n + 2 * x
            parts.append(el([x0, 2 * y, z0], [x0 + 2 * w, 2 * (y + h), z1], tex))
    inner = n - 3                                      # spokes run into the wood
    for a in (0, 45, -45):
        parts += [turn(el([7, n - inner, 12], [9, n + inner, 13], "#wood"), "z", a, [8, n, 12.5])]
    parts.append(el([8 - inner, n - 1, 12], [8 + inner, n + 1, 13], "#wood"))
    parts += [el([5, n - 3, 10.5], [11, n + 3, 14.5], "#wood"), el([6, n - 2, 9.5], [10, n + 2, 10.5], "#iron"),
              el([7, n - 1, 14.5], [9, n + 1, 16], "#iron")]
    model(name, {"iron": "wagon_iron", "wood": "wagon_wheel_wood"}, parts, ao=False,
          display=shown(0.42 if n > 11 else 0.5, -n / 2 + 4))
    facing_state(name)
    item(name)


def shown(k, up=0.0, turned=(30, 225, 0)):
    return {"gui": {"rotation": list(turned), "translation": [0, up, 0], "scale": [k] * 3},
            "fixed": {"rotation": [0, 180, 0], "translation": [0, up, 0], "scale": [k] * 3},
            "ground": {"translation": [0, 3, 0], "scale": [k * 0.5] * 3},
            "thirdperson_righthand": {"rotation": [75, 45, 0], "translation": [0, 2.5, 0], "scale": [k * 0.75] * 3},
            "firstperson_righthand": {"rotation": [0, 45, 0], "translation": [0, up / 2, 0], "scale": [k * 0.8] * 3}}


def bed():
    tx = {"board": "wagon_boards", "wood": "wagon_wheel_wood", "iron": "wagon_iron"}
    floor = [el([0, 14, 0], [16, 16, 16], "#board"), el([2, 11, 0], [5, 14, 16], "#wood"),
             el([11, 11, 0], [14, 14, 16], "#wood")]
    side = [el([0, 13, -1.5], [16, 19, 0], "#board"), el([0, 20, -1.5], [16, 26, 0], "#board"),
            el([6.5, 12, -2.5], [9.5, 27, -1.5], "#wood"), el([7, 15, -3], [9, 17, -2.5], "#iron"),
            el([7, 22, -3], [9, 24, -2.5], "#iron")]
    post = [el([15.5, 12, -2.5], [18.5, 28, 0.5], "#wood"), el([15, 18, -3], [19, 20, 1], "#iron")]
    model("wagon_bed_floor", tx, floor, ao=False)      # a multipart block takes its shading from its first part
    model("wagon_bed_side", tx, side, ao=False)
    model("wagon_bed_post", tx, post, ao=False)        # the corner between north and east
    cases = [{"apply": {"model": t("wagon_bed_floor")}}]
    for i, (d, r) in enumerate(SIDES):
        y = {"y": r} if r else {}
        cases.append({"when": {d: "false"}, "apply": {"model": t("wagon_bed_side"), **y}})
        cases.append({"when": {d: "false", SIDES[(i + 1) % 4][0]: "false"}, "apply": {"model": t("wagon_bed_post"), **y}})
    write_json(STATES / "wagon_bed.json", {"multipart": cases})
    around = lambda parts: [quarter(p, k) for p in parts for k in range(4)]
    model("wagon_bed_item", tx, floor + around(side[:3]) + around(post[:1]), ao=False, display=shown(0.5, -3))
    item("wagon_bed", "wagon_bed_item")


def quarter(e, k):
    """The same box turned k quarter turns clockwise, seen from above."""
    a, b, faces = e["from"], e["to"], dict(e["faces"])
    for _ in range(k):
        a, b = [16 - b[2], a[1], a[0]], [16 - a[2], b[1], b[0]]
        faces = {{"north": "east", "east": "south", "south": "west", "west": "north"}.get(f, f): v
                 for f, v in faces.items()}
    return {"from": a, "to": b, "faces": faces}


def shaft():
    pole = [el([6.5, 11, -17 + 1], [9.5, 14, 16], "#wood"), el([6, 10.5, -14], [10, 14.5, -12], "#iron"),
            el([0, 11.5, 8], [16, 13.5, 10], "#wood")]
    # Hinged at the bed and let down until the tip rests on the ground.
    model("wagon_shaft", {"wood": "wagon_wheel_wood", "iron": "wagon_iron"},
          [turn(p, "x", -22.5, [8, 13, 16]) for p in pole], ao=False, display=shown(0.45))
    facing_state("wagon_shaft")
    item("wagon_shaft")


def sacks():
    def sack(x, z, w, d, h):
        return [el([x, 0, z], [x + w, h, z + d], "#cloth"), el([x + 1, h, z + 1], [x + w - 1, h + 1, z + d - 1], "#cloth"),
                el([x + w / 2 - 1.5, h + 1, z + d / 2 - 1.5], [x + w / 2 + 1.5, h + 2, z + d / 2 + 1.5], "#twine"),
                el([x + w / 2 - 2.5, h + 2, z + d / 2 - 2.5], [x + w / 2 + 2.5, h + 4, z + d / 2 + 2.5], "#cloth")]
    parts = sack(1, 5, 7, 8, 9) + sack(8.5, 2, 7, 7, 7) + sack(8, 9.5, 7, 6, 8)
    model("grain_sacks", {"cloth": "sackcloth", "twine": "sack_twine"}, parts)
    facing_state("grain_sacks")
    item("grain_sacks")


def names():
    text = LANG.read_text(encoding="utf-8")
    have = json.loads(text)
    new = [f'  "block.{NS}.{k}": "{v}"' for k, v in BLOCKS.items() if f"block.{NS}.{k}" not in have]
    if new:
        anchor = f'  "block.{NS}.asphalt_slab": "Asphalt Slab",\n'
        assert anchor in text
        LANG.write_text(text.replace(anchor, anchor + ",\n".join(new) + ",\n"), encoding="utf-8")


def main():
    for name, im in {"wagon_boards": boards(), "wagon_wheel_wood": felloe(), "wagon_iron": tyre(),
                     "sackcloth": burlap(), "sack_twine": twine()}.items():
        im.save(TEX / f"{name}.png")
    bed()
    wheel("wagon_wheel", 13)
    wheel("small_wagon_wheel", 11)
    shaft()
    sacks()
    mc, pz = "minecraft:", f"{NS}:"
    shaped("wagon_bed", ["P P", "PPP", "S S"], {"P": "#minecraft:planks", "S": mc + "stick"}, 2)
    shaped("wagon_wheel", ["SNS", "NPN", "SNS"], {"S": mc + "stick", "N": mc + "iron_nugget", "P": "#minecraft:planks"}, 1)
    shaped("small_wagon_wheel", [" S ", "SPS", " N "], {"S": mc + "stick", "N": mc + "iron_nugget", "P": "#minecraft:planks"}, 1)
    shaped("wagon_shaft", ["  S", " S ", "SN "], {"S": mc + "stick", "N": mc + "iron_nugget"}, 1)
    shaped("grain_sacks", ["TWT", "WWW"], {"T": mc + "string", "W": mc + "wheat"}, 1)
    for name in BLOCKS:
        loot(name)
    add_tag(TAGS / "block/mineable/axe.json", ("wagon_bed", "wagon_wheel", "small_wagon_wheel", "wagon_shaft"))
    names()


if __name__ == "__main__":
    main()
