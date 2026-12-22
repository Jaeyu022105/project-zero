"""Rope rail: textures and models (DESIGN-DOCUMENT 34). A worn stake with a twisted rope lashed to its head.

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


def models():
    head = {"parent": "minecraft:block/block", "ambientocclusion": False,
            "textures": {"rope": "projectzero:block/rope_rail_rope", "wood": "projectzero:block/rope_rail_stake",
                         "end": "projectzero:block/rope_rail_stake_top", "particle": "projectzero:block/rope_rail_stake"}}
    post = dict(head, elements=[
        box((6.5, 0, 6.5), (9.5, 16, 9.5), "#wood", top="#end"),
        # two turns of lashing and the knot's loose ends
        box((6, 12, 6), (10, 13, 10), "#rope"),
        box((6.1, 13.4, 6.1), (9.9, 14.4, 9.9), "#rope"),
        box((7.2, 8.5, 5.6), (7.9, 12.5, 6.2), "#rope", rot=([7.5, 12.5, 6], "z", 22.5)),
        box((8.2, 9.2, 5.6), (8.9, 12.5, 6.2), "#rope", rot=([8.5, 12.5, 6], "z", -22.5)),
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
    for name, m in (("rope_rail_post", post), ("rope_rail_span", span)):
        (ASSETS / "models/block" / f"{name}.json").write_text(json.dumps(m, indent=2) + "\n")


if __name__ == "__main__":
    tex = ASSETS / "textures/block"
    save(rope(), tex / "rope_rail_rope.png")
    save(stake(), tex / "rope_rail_stake.png")
    save(stake_top(), tex / "rope_rail_stake_top.png")
    models()
