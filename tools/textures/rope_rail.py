"""Rope rail and bridge boards: textures and models (DESIGN-DOCUMENT 35). A worn stake with a twisted rope lashed to its head.

Run from the repo root:  python tools/textures/rope_rail.py
"""
import json
import random
from pathlib import Path

from PIL import Image

from pz_art import ramp, save

ASSETS = Path("src/main/resources/assets/projectzero")
ROPE = [(104, 78, 46, 255), (122, 93, 56, 255), (138, 107, 66, 255), (153, 120, 75, 255), (166, 132, 84, 255), (178, 144, 94, 255)]
WOOD = ramp((104, 74, 46), 6, 8)


def rope():
    """Two strands twisted together, lit from above: each strand is a slanted band with a dark seam. Tiles both ways."""
    im = Image.new("RGBA", (16, 16))
    for x in range(16):
        for y in range(16):
            k = (x + y) % 4
            c = ROPE[(4, 5, 3, 1)[k]]
            if (x * 7 + y * 3) % 23 == 0:
                c = ROPE[2]                 # a stray fibre
            im.putpixel((x, y), c)
    return im


def stake():
    """Grey-brown split wood: long vertical grain, two checks (cracks), and a paler worn edge."""
    rnd = random.Random(34)
    im = Image.new("RGBA", (16, 16))
    for x in range(16):
        tone = (2, 3, 3, 2, 4, 3, 2, 3)[x % 8]
        for y in range(16):
            t = tone + (1 if rnd.random() < 0.12 else 0) - (1 if rnd.random() < 0.12 else 0)
            if x % 4 == 0:
                t += 1
            im.putpixel((x, y), WOOD[max(0, min(5, t))])
    for x, y0, n in ((2, 3, 8), (9, 7, 7), (13, 1, 5)):
        for y in range(y0, y0 + n):
            im.putpixel((x, y), WOOD[0])
    return im


def stake_top():
    im = Image.new("RGBA", (16, 16))
    for x in range(16):
        for y in range(16):
            d = max(abs((x % 4) - 1.5), abs((y % 4) - 1.5))
            im.putpixel((x, y), WOOD[2 if d > 1 else 4])
    im.putpixel((5, 6), WOOD[1])
    im.putpixel((9, 9), WOOD[1])
    return im


def box(a, b, tex, rot=None, top=None, along=None):
    """One model element. ``along`` = 'x': the rope texture runs down its length on every side."""
    (x0, y0, z0), (x1, y1, z1) = a, b
    faces = {}
    for f in ("north", "south", "east", "west", "up", "down"):
        w, h = {"north": (x1 - x0, y1 - y0), "south": (x1 - x0, y1 - y0), "east": (z1 - z0, y1 - y0),
                "west": (z1 - z0, y1 - y0), "up": (x1 - x0, z1 - z0), "down": (x1 - x0, z1 - z0)}[f]
        t = top if top and f in ("up", "down") else tex
        faces[f] = {"uv": [0, 0, min(16, w), min(16, h)], "texture": t}
    e = {"from": list(a), "to": list(b), "faces": faces}
    if rot:
        e["rotation"] = {"origin": rot[0], "axis": rot[1], "angle": rot[2]}
    return e


def board(tone):
    """Two weathered planks side by side, grain running up the texture: a hairline crack, pale worn middles."""
    base = [(96, 70, 44), (118, 88, 54), (74, 52, 34), (124, 103, 74)][tone]
    pal, rnd = ramp(base, 7, 9), random.Random(350 + tone)
    im = Image.new("RGBA", (16, 16))
    for plank in (0, 8):
        shift, wander = rnd.choice((-1, 0, 0, 1)), 0
        streak = [rnd.choice((2, 3, 3, 4, 4)) for _ in range(8)]
        for y in range(16):
            if rnd.random() < 0.3:
                wander = max(-1, min(1, wander + rnd.choice((-1, 1))))
            for x in range(8):
                t = streak[(x + wander) % 8] + shift + (1 if 2 <= x <= 5 and rnd.random() < 0.35 else 0)
                if x in (0, 7):
                    t = 1 if (y + x) % 5 else 2
                if rnd.random() < 0.06:
                    t -= 1
                im.putpixel((plank + x, y), pal[max(0, min(6, t))])
        # one hairline crack a plank, barely darker: this repeats five times across a deck
        cx, cy, n = plank + rnd.randint(2, 5), rnd.randint(0, 6), rnd.randint(6, 9)
        for k in range(n):
            im.putpixel((cx, cy + k), pal[1])
    return im


def plank(x0, y0, z0, x1, y1, z1, u):
    """A plank lying along z. Its long faces take the grain, its ends a dark strip of it."""
    w, t = x1 - x0, y1 - y0
    f = {"up": {"uv": [u, z0, u + w, z1]}, "down": {"uv": [u + w, z0, u, z1]},
         "west": {"uv": [u, z0, u + t, z1], "rotation": 90}, "east": {"uv": [u + w - t, z0, u + w, z1], "rotation": 90},
         "north": {"uv": [u, 0, u + w, t]}, "south": {"uv": [u, 16 - t, u + w, 16]}}
    return {"from": [x0, y0, z0], "to": [x1, y1, z1], "faces": {k: dict(v, texture="#board") for k, v in f.items()}}


def boards():
    states = {}
    for tone in range(4):
        for top in (False, True):
            y = 12 if top else 4
            name = f"bridge_board_{tone}" + ("_top" if top else "")
            # one plank sits a hair lower, so the pair never looks like a slab
            m = {"parent": "minecraft:block/block", "textures": {"board": f"projectzero:block/bridge_board_{tone}",
                                                               "particle": f"projectzero:block/bridge_board_{tone}"},
                 "elements": [plank(0.4, y + 0.6, 0, 7.7, y + 3.9, 16, 0.4), plank(8.3, y + 0.3, 0, 15.6, y + 3.5, 16, 8.3)]}
            (ASSETS / "models/block" / f"{name}.json").write_text(json.dumps(m, indent=2) + "\n")
            for axis in "xz":
                v = {"model": f"projectzero:block/{name}"}
                if axis == "z":
                    v["y"] = 90
                states[f"axis={axis},tone={tone},top={str(top).lower()}"] = v
    (ASSETS / "blockstates/bridge_board.json").write_text(json.dumps({"variants": states}, indent=2) + "\n")
    (ASSETS / "models/item/bridge_board.json").write_text(json.dumps({"parent": "projectzero:block/bridge_board_0"}, indent=2) + "\n")


def models():
    head = {"parent": "minecraft:block/block", "ambientocclusion": False,
            "textures": {"rope": "projectzero:block/rope_rail_rope", "wood": "projectzero:block/rope_rail_stake",
                         "end": "projectzero:block/rope_rail_stake_top", "particle": "projectzero:block/rope_rail_stake"}}
    bare = dict(head, elements=[
        box((6.5, 0, 6.5), (9.5, 16, 9.5), "#wood", top="#end"),
        # two turns of lashing and the knot's loose ends
        box((6, 12, 6), (10, 13, 10), "#rope"),
        box((6.1, 13.4, 6.1), (9.9, 14.4, 9.9), "#rope"),
        box((7.2, 8.5, 5.6), (7.9, 12.5, 6.2), "#rope", rot=([7.5, 12.5, 6], "z", 22.5)),
        box((8.2, 9.2, 5.6), (8.9, 12.5, 6.2), "#rope", rot=([8.5, 12.5, 6], "z", -22.5)),
    ])
    post = dict(head, elements=bare["elements"] + [
        # the hand rope droops away to both sides (13 at the stake, 9.7 at the block edge)
        box((8, 12.3, 7.3), (16.7, 13.8, 8.7), "#rope", rot=([8, 13, 8], "z", -22.5)),
        box((-0.7, 12.3, 7.3), (8, 13.8, 8.7), "#rope", rot=([8, 13, 8], "z", 22.5)),
        # a thinner foot rope
        box((0, 4.4, 7.5), (16, 5.4, 8.5), "#rope"),
    ])
    span = dict(head, elements=[
        box((-0.2, 8.7, 7.3), (4.4, 10.2, 8.7), "#rope", rot=([4, 9, 8], "z", -22.5)),
        box((3.6, 7.0, 7.3), (12.4, 8.5, 8.7), "#rope"),
        box((11.6, 8.7, 7.3), (16.2, 10.2, 8.7), "#rope", rot=([12, 9, 8], "z", 22.5)),
        box((0, 4.4, 7.5), (16, 5.4, 8.5), "#rope"),
    ])
    for name, m in (("rope_rail_post", post), ("rope_rail_span", span), ("rope_rail_stake", bare)):
        (ASSETS / "models/block" / f"{name}.json").write_text(json.dumps(m, indent=2) + "\n")
    # live = drawn moving by client.RopeBridges, which adds the ropes itself
    states = {}
    for axis in "xz":
        for part in ("post", "span"):
            for live in (False, True):
                v = {"model": "projectzero:block/rope_rail_" + ("stake" if live and part == "post" else part)}
                if axis == "z":
                    v["y"] = 90
                states[f"axis={axis},live={str(live).lower()},post={str(part == 'post').lower()}"] = v
    (ASSETS / "blockstates/rope_rail.json").write_text(json.dumps({"variants": states}, indent=2) + "\n")


if __name__ == "__main__":
    tex = ASSETS / "textures/block"
    save(rope(), tex / "rope_rail_rope.png")
    save(stake(), tex / "rope_rail_stake.png")
    save(stake_top(), tex / "rope_rail_stake_top.png")
    models()
    for i in range(4):
        save(board(i), tex / f"bridge_board_{i}.png")
    boards()
