"""Slot icons for what the System hands out (DESIGN-DOCUMENT.md §51): six Rift Keys and the two caskets, shut, ajar and open.

A Rift Key's bow is a small rift in a gold ring; the higher the rank, the more teeth, collars and points it has.
The 3D models are in items_3d.py. Run from the repo root:  python tools/textures/system_icons.py
"""
from pathlib import Path

from PIL import Image

OUT = Path(__file__).resolve().parents[2] / "src/main/resources/assets/projectzero/textures/item"
RANKS = {"e": 0x4CA8FF, "d": 0x55E075, "c": 0xFFE04D, "b": 0xFF9A3C, "a": 0xC060FF, "s": 0xFF4545}   # as GateRank

# o outline  g gold  h light  d dark gold  1 rift dark  2 rift  3 rift light  x point (from B up)
KEY = {
    "low": """
................
..oooo..........
.ohhggo.........
ohg11ggo........
ohg121go........
og1231go........
ogg12gdo........
.oggggdo........
..ooodgho.......
......odgho.....
.......odgho....
........odgho...
.........odghoo.
..........odgggo
...........oodo.
............oo..""",
    "mid": """
................
..oooo..........
.ohhggo.........
ohg12ggo........
ohg123go........
og1232go........
ogg21gdo........
.oggggdhoo......
..ooodghgo......
.....ohdgho.....
......oodgho....
........odghoo..
.........odgggo.
........ogggdgho
.........oodoodo
...........o..o.""",
    "high": """
..x..x..........
.oxooxoo........
.xohhggo........
xohg12ggox......
.ohg123gox......
.og1232go.......
xogg21gdo.......
xoxggggdhoo.....
..oxxoodghgo....
.......ohdgho...
........oodgho..
..........odghoo
.........oodgggo
........ohggdgdo
.........odgoogo
..........oo..o.""",
}

CASKET = {
    "": """
................
................
................
...oooooooooo...
..ohhhhhhhhhho..
.ohaaaaggaaaaho.
.oaaaaaggaaaaao.
.oaaaagffgaaaao.
.oggggffffggggo.
.odddddffdddddo.
.obbbbbggbbbbdo.
.obcbbbbbbbbcdo.
.obbbbbbbbbbbdo.
.ogdddddddddggo.
..oooooooooooo..
................""",
    "_ajar": """
................
....oooooooo....
...ohhhhhhhho...
..ohaaaaaaaaho..
.oaaaaaggaaaaao.
.oaaaaaggaaaaao.
.oggggggggggggo.
.off22333322ffo.
.o222333333222o.
.odddddggdddddo.
.obbbbbggbbbbdo.
.obcbbbbbbbbcdo.
.obbbbbbbbbbbdo.
.ogdddddddddggo.
..oooooooooooo..
................""",
    "_open": """
..oooooooooooo..
.ohhhhhhhhhhhho.
.oaaaaaggaaaaao.
.oaaaaaggaaaaao.
.oggggggggggggo.
.oo..2.33.2..oo.
.o.2..3333..2.o.
.of2233333322fo.
.o223333333322o.
.odddddggdddddo.
.obbbbbggbbbbdo.
.obcbbbbbbbbcdo.
.obbbbbbbbbbbdo.
.ogdddddddddggo.
..oooooooooooo..
................""",
}


def rgb(v, k=1.0):
    return tuple(max(0, min(255, round(((v >> s) & 255) * k + (255 * (k - 1) * 0.35 if k > 1 else 0)))) for s in (16, 8, 0)) + (255,)


def draw(rows, pal, name):
    img = Image.new("RGBA", (16, 16))
    lines = rows.strip("\n").split("\n")
    assert len(lines) == 16 and all(len(r) == 16 for r in lines), (name, [len(r) for r in lines])
    for y, r in enumerate(lines):
        for x, c in enumerate(r):
            if c != ".":
                img.putpixel((x, y), pal[c])
    img.save(OUT / f"{name}.png")


def main():
    for i, (r, c) in enumerate(RANKS.items()):
        metal = (0xB9A27A, 0xC9A050, 0xD8A83C, 0xE0A834, 0xF0B030, 0xF6BC38)[i]
        pal = {"o": rgb(0x2E1E14), "g": rgb(metal), "h": rgb(metal, 1.3), "d": rgb(metal, 0.66), "1": rgb(c, 0.42), "2": rgb(c), "3": rgb(c, 1.45), "x": rgb(c, 0.9)}
        draw(KEY["low" if i < 2 else "mid" if i < 4 else "high"], pal, f"rift_key_{r}")
    kind = {"o": 0x16302E, "h": 0xC8F4E4, "a": 0x5FB8A4, "b": 0x3E8C82, "c": 0x9FE8D4, "d": 0x2A625E, "g": 0xE8D9A0, "f": 0xFFFFF0, "2": 0x8CF0D4, "3": 0xEFFFF8}
    grim = {"o": 0x120A18, "h": 0x7A4A96, "a": 0x4A2A60, "b": 0x33203F, "c": 0xC04AE8, "d": 0x20122A, "g": 0x8A8494, "f": 0xE08AFF, "2": 0xA030D8, "3": 0xF0B8FF}
    for lid, rows in CASKET.items():
        draw(rows, {k: rgb(v) for k, v in kind.items()}, "kind_casket" + lid)
        # the Grim Casket is no recolour: spikes on the lid, chains over it and a seal that looks back
        g = [list(r) for r in rows.strip("\n").split("\n")]
        top = next(y for y, r in enumerate(g) if "o" in r)
        for x in (2, 13) if lid == "_open" else (4, 11):
            g[max(0, top - 1)][x] = "g"
            g[top][x] = "h"
        body = 9
        for x, y in ((4, 1), (5, 2), (6, 3), (11, 1), (10, 2), (9, 3), (3, 0), (12, 0)):
            g[body + y][x] = "g"
        for x, y, c in ((7, 1, "f"), (8, 1, "f"), (7, 2, "c"), (8, 2, "c"), (7, 3, "o"), (8, 3, "o"), (2, 2, "b"), (12, 2, "b"), (11, 2, "b")):
            g[body + y][x] = c
        for x in (3, 6, 9, 12):
            g[body + 4][x] = "o"
        draw("\n".join("".join(r) for r in g), {k: rgb(v) for k, v in grim.items()}, "grim_casket" + lid)


if __name__ == "__main__":
    main()
