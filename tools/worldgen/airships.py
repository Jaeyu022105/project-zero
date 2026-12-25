"""Airships of the third continent (DESIGN-DOCUMENT §36e): the craft that carry people between its cities.

  airship_lantern  a giant paper lantern laid on its side, a pavilion with a deck hanging below it
  airship_junk     a junk with a stern hall and ribbed sails, carried by a sailcloth gas bag
  airship_dragon   a long dragon of jade silk with a boat for its passengers

y = 0 is the deck the passengers stand on. They fly toward +x.

Run:  python tools/worldgen/airships.py                          (writes data/projectzero/trains/airship_*.json)
      python tools/worldgen/airships.py --functions OUT_DIR      (one .mcfunction each, to look at them in the game)
"""
import math
import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))
from stationkit import AIR, Template, st, state_str  # noqa: E402
import temples as G  # noqa: E402

P = "projectzero:"
LAC, POST, GOLD = st(P + "court_lacquer"), G.POST, st("gold_block")
CHAIN = st("chain", axis="y", waterlogged="false")
GLOW = st("ochre_froglight", axis="y")


def wool(c):
    return st(c + "_wool")


def sausage(t, x0, x1, cy, cz, r, skin, blunt=0.30, tall=1.0):
    """The skin of a long gas bag along x: r at its middle, rounded off over the share `blunt` of its length at each end."""
    def radius(x):
        if not x0 <= x <= x1:
            return -1
        u = (x - x0) / (x1 - x0)
        e = min(1.0, min(u, 1 - u) / blunt)
        return r * math.sqrt(max(0.06, 1 - (1 - e) ** 2))

    def within(x, y, z):
        return math.hypot((y - cy) / tall, z - cz) <= radius(x) + 0.3
    for x in range(x0, x1 + 1):
        for y in range(int(cy - r * tall) - 1, int(cy + r * tall) + 2):
            for z in range(cz - int(r) - 1, cz + int(r) + 2):
                if within(x, y, z) and not all(within(x + a, y + b, z + d) for a, b, d in
                                               ((1, 0, 0), (-1, 0, 0), (0, 1, 0), (0, -1, 0), (0, 0, 1), (0, 0, -1))):
                    t.set(x, y, z, skin(x, (y - cy) / max(1, radius(x) * tall), math.atan2(z - cz, y - cy)))


def fit_out(t, x, z, seats, cords, side):
    """
    What makes a ship one that carries people: the middle of its gangway side (x, with the deck's middle row z and its
    edge `side` rows from it), seats that look ahead, and the bell cord on the posts.
    """
    for k in (-1, 0, 1):
        for y in (1, 2):
            t.c.pop((x + k, y, z + side), None)
    for sx, sz in seats:
        t.set(sx, 1, sz, st(P + "train_seat", facing="east"))
    for cx, cy, cz, facing in cords:
        t.set(cx, cy, cz, st(P + "train_cord", facing=facing, handle="true"))
    t.markers = {"seats": [[sx, 1, sz, "east"] for sx, sz in seats], "anchor": [x, z, side]}


def turned(t):
    """The whole ship turned half round: a consist's head is at x = 0 (TrainConsist.java)."""
    opposite = {"north": "south", "south": "north", "east": "west", "west": "east"}
    out = Template(t.id, t.w, t.d, t.ymin, t.ymax)
    for (x, y, z), s in t.c.items():
        if s and s != AIR:
            name, props = s
            out.set(t.w - 1 - x, y, t.d - 1 - z, (name, tuple((k, opposite[v] if k == "facing" and v in opposite else v) for k, v in props)))
    out.keep_all = True
    x, z, side = t.markers["anchor"]
    out.markers = {"seats": [[t.w - 1 - a, b, t.d - 1 - c, opposite[f]] for a, b, c, f in t.markers["seats"]],
                   "anchor": [t.w - 1 - x, t.d - 1 - z, side]}
    return out


def propeller(t, x, y, z, r=3):
    """A slow wooden screw, its shaft along x."""
    t.set(x, y, z, GOLD)
    for k in range(1, r + 1):
        for s in (-k, k):
            t.set(x, y + s, z, st("stripped_spruce_wood", axis="y"))
            t.set(x, y, z + s, st("stripped_spruce_wood", axis="z"))


def lowest(t, x, z, above):
    """The lowest block set over a column's height `above`, or None."""
    return min((b for (a, b, c), s in t.c.items() if s and a == x and c == z and b >= above), default=None)


def airship_lantern():
    t = Template("airship_lantern", 61, 27, -5, 34)
    cz, m = 13, 30
    # the cabin: a long red pavilion under a jade roof, a railed deck all round it
    for x in range(m - 13, m + 14):
        for z in range(cz - 4, cz + 5):
            if abs(x - m) == 13 and abs(z - cz) == 4:
                continue
            edge = abs(x - m) == 13 or abs(z - cz) == 4
            t.set(x, 0, z, LAC if edge else st("spruce_planks"))
            if edge:
                t.set(x, 1, z, G.RAIL)
            elif abs(z - cz) <= 3 and abs(x - m) <= 12:
                t.set(x, -1, z, LAC if abs(z - cz) == 3 or abs(x - m) == 12 else st("dark_oak_planks"))
            if abs(z - cz) <= 1 and abs(x - m) <= 10:
                t.set(x, -2, z, st("dark_oak_planks"))
    for x in range(m - 8, m + 9):
        for z in (cz - 2, cz + 2):
            if (x - m) % 4 == 0:
                t.box(x, 1, z, x, 4, z, POST)
            elif abs(x - m) not in (1, 2, 3):
                t.set(x, 1, z, LAC)
                t.set(x, 2, z, G.LATTICE)
                t.set(x, 3, z, G.LATTICE)
            t.set(x, 5, z, LAC)
    for x in (m - 8, m + 8):
        for z in range(cz - 1, cz + 2):
            t.set(x, 5, z, LAC)
    G.roof(t, m - 11, cz - 5, m + 11, cz + 5, 6, G.JADE)
    for x in (m - 6, m, m + 6):
        t.set(x, 5, cz, G.GLOW_DOWN)
        t.set(x, -3, cz, G.GLOW_DOWN)
    # the bag: a paper lantern laid on its side, with ribs, gold ends and light in it
    cy, x0, x1 = 21, 3, 57

    def skin(x, up, ang):
        if x - x0 <= 1 or x1 - x <= 1:
            return GOLD
        if x - x0 <= 4 or x1 - x <= 4:
            return wool("yellow")
        if (x - m) % 6 == 0:
            return wool("orange")
        if (x - m) % 6 == 3 and abs(abs(ang) - math.pi / 2) < 0.12:
            return st("shroomlight")
        return st("red_concrete") if (x - m) % 2 else wool("red")
    sausage(t, x0, x1, cy, cz, 8, skin, blunt=0.26)
    for x in (m - 12, m - 6, m + 6, m + 12):                            # cables
        for s in (-4, 4):
            t.box(x, 1, cz + s, x, lowest(t, x, cz + s, 12) - 1, cz + s, CHAIN)
    # tail: red fins like a fan and one screw
    for k in range(8):
        cloth = wool("orange" if k == 7 else "red")
        for s in (-1, 1):
            t.box(4 + k // 2, cy + s * (4 + k), cz, 11 - k // 2, cy + s * (4 + k), cz, cloth)
            t.box(4 + k // 2, cy, cz + s * (4 + k), 11 - k // 2, cy, cz + s * (4 + k), cloth)
    propeller(t, 2, cy, cz, 4)
    for x in (m - 18, m + 18):                                          # tassels
        for s in (-3, 3):
            y1 = lowest(t, x, cz + s, 10)
            t.set(x, y1 - 1, cz + s, wool("yellow"))
            for k in range(2, 5):
                t.set(x, y1 - k, cz + s, st("crimson_fence"))
    fit_out(t, m, cz, [(m + a, cz + b) for a in (-7, -5, 5, 7) for b in (-1, 1)],
            [(m - 4, 3, cz - 1, "south"), (m + 4, 3, cz + 1, "north")], 4)
    return t


def airship_junk():
    t = Template("airship_junk", 65, 37, -8, 40)
    cz, m = 18, 32
    hull, trim = st("dark_oak_planks"), LAC
    # a junk's hull: flat in front, a high stern with the captain's hall
    for x in range(m - 17, m + 18):
        u = (x - m) / 17
        w = 4 if u < -0.8 else 5 if u < 0.45 else max(2, round(5 - 4.5 * (u - 0.45) / 0.55))
        sheer = round(4.2 * max(0, u - 0.35) ** 1.4) + (3 if u < -0.45 else 0)
        depth = 5 if abs(u) < 0.6 else 4 if abs(u) < 0.8 else 2
        for z in range(cz - w, cz + w + 1):
            a = abs(z - cz)
            t.set(x, sheer, z, trim if a == w else st("spruce_planks"))
            if a == w:
                t.set(x, sheer + 1, z, hull)
                if x % 4 == 0:
                    t.set(x, sheer + 2, z, G.RAIL)
            for k in range(1, depth + sheer + 1):
                half = w - max(0, k - sheer) * 0.9
                if a <= half and (a > half - 1.3 or k == depth + sheer or abs(x - m) == 17):
                    t.set(x, sheer - k, z, GOLD if k - sheer == 1 and x % 6 == 0 else trim if k - sheer == 1 else hull)
    for s in (-1, 1):                                                   # a pair of eyes at the prow
        t.set(m + 12, 1, cz + s * 4, wool("white"))
        t.set(m + 13, 1, cz + s * 4, st("black_concrete"))
    # the hall on the stern
    for x in range(m - 15, m - 7):
        for z in (cz - 3, cz + 3):
            post = (x - m + 15) % 7 == 0
            for y in range(4, 8):
                t.set(x, y, z, POST if post else LAC if y in (4, 7) else G.LATTICE)
    for x in (m - 15, m - 8):
        for z in range(cz - 2, cz + 3):
            for y in range(4, 8):
                if not (x == m - 8 and abs(z - cz) <= 1 and y < 7):
                    t.set(x, y, z, LAC if y in (4, 7) else G.LATTICE)
    G.roof(t, m - 18, cz - 6, m - 5, cz + 6, 8, G.VERMILION)
    t.set(m - 11, 7, cz, G.GLOW_DOWN)
    # masts carry the bag; ribbed sails stand out to the sides like fins
    for x in (m - 4, m + 9):
        t.box(x, 1, cz, x, 19, cz, st("stripped_dark_oak_log", axis="y"))
    for x, big in ((m - 4, 12), (m + 9, 9)):
        for s in (-1, 1):
            for k in range(big):
                for i in range(8 - k // 3):
                    t.set(x + 1 - i, 6 + k // 3 + (i + k) // 5, cz + s * (6 + k),
                          st("dark_oak_planks") if k % 4 == 3 else wool("orange") if i in (0, 7 - k // 3) else wool("red"))
            for k in range(1, 6):
                t.set(x, 6, cz + s * k, st("dark_oak_fence"))
    # the bag: sailcloth over bamboo ribs with a jade line of tiles on its back
    cy, x0, x1 = 26, 4, 60

    def skin(x, up, ang):
        if x - x0 <= 1 or x1 - x <= 1:
            return GOLD
        if (x - m) % 7 == 0:
            return st("stripped_bamboo_block", axis="x")
        if up > 0.86:
            return st(P + "jade_roof_tiles")
        if -0.12 < up < 0.12:
            return wool("red")
        return wool("white") if up > -0.55 else wool("yellow")
    sausage(t, x0, x1, cy, cz, 8, skin, blunt=0.34)
    for x in (m - 14, m - 7, m + 2, m + 13):
        for s in (-4, 4):
            y0 = max((b for (a, b, c), q in t.c.items() if q and a == x and c == cz + s and b < 15), default=0)
            t.box(x, y0 + 1, cz + s, x, lowest(t, x, cz + s, 16) - 1, cz + s, CHAIN)
    for k in range(9):                                                  # tail fins of the bag, and the screw
        cloth = wool("orange" if k % 4 == 3 else "red")
        t.box(3 + k // 2, cy + 4 + k, cz, 11 - k // 3, cy + 4 + k, cz, cloth)
        for s in (-1, 1):
            t.box(3 + k // 2, cy, cz + s * (4 + k), 11 - k // 3, cy, cz + s * (4 + k), cloth)
    propeller(t, m - 18, 0, cz, 3)
    fit_out(t, m, cz, [(m + a, cz + b) for a in (2, 4, 6) for b in (-3, 3)] + [(m - 2, cz + b) for b in (-3, 3)],
            [(m - 3, 2, cz, "east"), (m + 8, 2, cz, "west")], 5)
    return t


def airship_dragon():
    L = 58
    t = Template("airship_dragon", L, 25, -6, 28)
    cz, x0, x1 = 12, 9, 41
    # the boat
    bx = 25
    for x in range(bx - 9, bx + 10):
        w = 3 if abs(x - bx) <= 6 else 2 if abs(x - bx) <= 8 else 1
        for z in range(cz - w, cz + w + 1):
            t.set(x, 0, z, st("spruce_planks") if abs(z - cz) < w else LAC)
            if abs(z - cz) < w or w == 1:
                t.set(x, -1, z, st("dark_oak_planks"))
            if abs(z - cz) <= w - 2:
                t.set(x, -2, z, st("dark_oak_planks"))
            if abs(z - cz) == w or abs(x - bx) == 9 or (w == 2 and False):
                t.set(x, 1, z, LAC if abs(x - bx) >= 7 else G.RAIL)
    t.set(bx + 10, 1, cz, GOLD)
    t.set(bx - 10, 1, cz, GOLD)
    for x in (bx - 6, bx, bx + 6):
        for s in (-3, 3):
            t.box(x, 1, cz + s, x, 6, cz + s, POST)
            t.box(x, 7, cz + s, x, 9, cz + s, CHAIN)
            t.set(x + (1 if x < bx else -1), 6, cz + s, G.GLOW_DOWN)
    t.box(bx - 6, 6, cz, bx + 6, 6, cz, st("dark_oak_fence"))
    for x in (bx - 6, bx, bx + 6):
        t.box(x, 6, cz - 2, x, 6, cz + 2, LAC)
    # the body: long, a little arched, jade with a cream belly and scales
    greens = [wool("green"), st("green_concrete"), st(P + "jade_roof_tiles")]

    def body(x):
        u = (x - x0) / (x1 - x0)
        r = 6.3 * min(1.0, 0.42 + 0.9 * math.sin(min(1, u * 1.25) * math.pi / 2)) if u < 0.8 else 6.3 - 1.8 * ((u - 0.8) / 0.2)
        return 15 + 1.6 * math.sin(u * math.pi * 1.6 - 0.4), r

    def within(x, y, z):
        if not x0 <= x <= x1:
            return False
        cy, r = body(x)
        return math.hypot((y - cy), (z - cz) * 1.05) <= r + 0.3
    for x in range(x0, x1 + 1):
        for y in range(5, 25):
            for z in range(cz - 9, cz + 10):
                if not within(x, y, z) or all(within(x + a, y + b, z + d) for a, b, d in
                                              ((1, 0, 0), (-1, 0, 0), (0, 1, 0), (0, -1, 0), (0, 0, 1), (0, 0, -1))):
                    continue
                cy, r = body(x)
                low = (y - cy) / r
                if low < -0.62:
                    s = wool("yellow") if x % 3 == 0 else st("white_wool")
                else:
                    s = greens[2] if (x + 2 * y) % 4 == 0 else greens[(x // 2 + y) % 2]
                t.set(x, y, z, s)
        cy, r = body(x)
        top = max(y for (a, y, z) in t.c if a == x and z == cz and t.c[(a, y, z)])
        t.set(x, top + 1, cz, wool("red"))                              # the mane along its back
        if x % 3 == 0:
            t.set(x, top + 2, cz, wool("red"))
            t.set(x - 1, top + 3, cz, wool("orange"))
            t.set(x - 1, top + 2, cz, wool("orange"))
    # tail: thins out, sweeps up and ends in a red and gold fan
    for k in range(9):
        x, y, r = x0 - 1 - k, 13.8 + 0.085 * k * k, 2.6 - 0.24 * k
        for dy in range(-3, 4):
            for dz in range(-3, 4):
                if math.hypot(dy, dz) <= r + 0.2:
                    t.set(x, round(y) + dy, cz + dz, greens[(x + dy) % 2] if dy > -r + 0.8 else wool("white"))
    for k in range(6):
        for dy in (-k // 2 - 1, 0, k // 2 + 2, k + 1):
            t.set(x0 - 8 - k // 2, 20 + dy, cz, wool("red") if dy % 2 else wool("orange"))
    # side fins to steer with
    for s in (-1, 1):
        for k in range(5):
            for x in range(13 + k, 20 - k // 2):
                t.set(x - k, 15 + k // 2, cz + s * (7 + k), wool("orange") if x % 2 else wool("red"))
    # the head
    hx, hy = x1 + 1, 15

    def block(x, y, z, s):
        t.set(hx + x, hy + y, cz + z, s)
        t.set(hx + x, hy + y, cz - z, s)
    g, d, cream = wool("green"), st(P + "jade_roof_tiles"), wool("white")
    for x in range(0, 6):                                               # skull
        for y in range(-3, 5):
            for z in range(0, 5):
                if (z / 4.6) ** 2 + ((y - 0.5) / 4.2) ** 2 <= 1.05:
                    block(x, y, z, d if (x + y + z) % 4 == 0 else g)
    for x in range(6, 13):                                              # upper jaw and nose
        for z in range(0, 4 if x < 11 else 3):
            for y in range(0, 3 if x < 10 else 4 if x > 10 else 3):
                block(x, y, z, d if (x + z) % 4 == 0 and y > 0 else g)
    block(12, 3, 1, st("black_concrete"))
    block(12, 3, 2, wool("orange"))
    for x in range(5, 12):                                              # lower jaw, mouth open
        drop = -3 - (x - 5) // 3
        for z in range(0, 3):
            block(x, drop, z, cream)
            block(x, drop + 1, z, wool("red") if z < 2 else cream)
    for x in (7, 9, 11):                                                # teeth
        block(x, -1, 3 if x < 11 else 2, st("quartz_block"))
    block(11, -2, 2, st("quartz_block"))
    block(12, -1, 1, st("quartz_block"))
    for x in (5, 6):                                                    # eyes under heavy brows
        block(x, 3, 4, st("shroomlight") if x == 6 else st("black_concrete"))
        block(x, 4, 4, wool("orange"))
    block(7, 3, 3, wool("orange"))
    block(4, 4, 4, wool("orange"))
    for k in range(5):                                                  # antlers
        block(2 - k, 5 + k // 2 + (k > 2), 3, st("birch_planks"))
        if k in (1, 3):
            block(2 - k, 6 + k // 2 + (k > 2), 4, st("birch_planks"))
            block(2 - k, 7 + k // 2 + (k > 2), 4, st("birch_planks"))
    for y in range(-4, 5):                                              # ruff
        for z in range(3, 7):
            r = math.hypot(z, y)
            if 4.6 < r < 6.9:
                block(-1 if r > 5.6 else 0, y, z, wool("red") if (y + z) % 3 else wool("orange"))
                if r > 5.6 and (y + z) % 2 == 0:
                    block(-2, y, z + (1 if z < 6 else 0), wool("red"))
    for k in range(7):                                                  # whiskers and beard
        block(12 - k // 2, 1 - (k > 1) - (k > 3) - (k > 5), 4 + k // 2 + (k > 3), wool("yellow"))
    for k in range(3):
        block(6 + k, -5 - (2 - k) // 1, 0, wool("orange"))
    fit_out(t, bx - 3, cz, [(bx + a, cz + b) for a in (-7, 1, 3, 5) for b in (-1, 1)],
            [(bx - 1, 5, cz, "west"), (bx - 5, 5, cz, "east")], 3)
    return t


def cable_car():
    """A cable car, the same from both ends: head at x = 0 already. It hangs from its rope at y = 8.5."""
    t = Template("cable_car", 9, 5, 0, 8)
    glass = st("glass")
    for x in range(9):
        for z in range(5):
            edge, end = z in (0, 4), x in (0, 8)
            t.set(x, 0, z, LAC if edge or end else st("spruce_planks"))
            t.set(x, 4, z, st(P + "jade_roof_tile_slab", type="bottom", waterlogged="false") if edge or end else st(P + "jade_roof_tiles"))
            if not (edge or end) or (edge and 3 <= x <= 5):
                continue
            for y in (1, 2, 3):
                t.set(x, y, z, POST if edge and x in (0, 2, 6, 8) else LAC if y == 1 else glass)
    for x in (3, 4, 5):
        t.set(x, 4, 2, GOLD)
    for y in (5, 6, 7):
        t.set(4, y, 2, st("mangrove_fence"))
    t.set(4, 8, 2, LAC)
    for x in (2, 6):
        t.set(x, 3, 2, G.GLOW_DOWN)
    fit_out(t, 4, 2, [(a, b) for a in (2, 6) for b in (1, 3)], [(1, 3, 2, "east"), (7, 3, 2, "west")], 2)
    for sx, _, sz, _ in t.markers["seats"]:
        t.set(sx, 1, sz, st(P + "train_seat", facing="west"))
    t.markers["seats"] = [[a, b, c, "west"] for a, b, c, _ in t.markers["seats"]]
    t.keep_all = True
    return t


BUILDERS = {f.__name__: f for f in (airship_lantern, airship_junk, airship_dragon, cable_car)}


def main():
    out = Path(sys.argv[sys.argv.index("--functions") + 1]) if "--functions" in sys.argv else None
    for name, fn in BUILDERS.items():
        t = fn()
        if out:
            t.connect()
            out.mkdir(parents=True, exist_ok=True)
            cells = sorted(((k, s) for k, s in t.c.items() if s and s != AIR), key=lambda e: (e[0][1], e[0]))
            (out / f"{name}.mcfunction").write_text("\n".join(
                f"setblock ~{x - t.w // 2} ~{y} ~{z - t.d // 2} {state_str(s)}" for (x, y, z), s in cells) + "\n")
        else:
            print(name, (t if name == "cable_car" else turned(t)).write("src/main/resources/data/projectzero/trains"), "bytes")


if __name__ == "__main__":
    main()
