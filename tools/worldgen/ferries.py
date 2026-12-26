"""Ferries of the fourth continent (DESIGN-DOCUMENT §36m): broad longships that carry people between its harbours.

y = 0 is the deck the passengers stand on, two blocks over still water. Drawn sailing toward +x, turned round when written.

Run:  python tools/worldgen/ferries.py                          (writes data/projectzero/trains/ferry_*.json)
      python tools/worldgen/ferries.py --functions OUT_DIR      (one .mcfunction each, to look at them in the game)
"""
import math
import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))
from airships import fit_out, turned  # noqa: E402
from stationkit import AIR, Template, st, state_str  # noqa: E402

P = "projectzero:"
LONG, WIDE, MID, CZ, BEAM = 47, 21, 22, 10, 5
KEEL, STRAKE, WALE = st("dark_oak_planks"), st("spruce_planks"), st("stripped_dark_oak_log", axis="x")
DECK, MAST, SPAR = st("spruce_planks"), st("stripped_spruce_log", axis="y"), st("stripped_spruce_log", axis="z")
CARVED, GOLD = st("chiseled_tuff"), st("gold_block")
LAMP = st("lantern", hanging="false", waterlogged="false")


def stair(facing, half="bottom", wood="dark_oak"):
    return st(wood + "_stairs", facing=facing, half=half, shape="straight", waterlogged="false")


def half_beam(x):
    """Half the ship's width at the rail, full amidships and drawn in to a point at both ends."""
    u = abs(x - MID) / 19.0
    return BEAM * math.sqrt(max(0.0, 1 - u ** 2.8)) if u < 1 else -1


def sheer(x):
    """How far the rail has risen toward the ends."""
    return int(round(6 * min(1.0, abs(x - MID) / 19.0) ** 3.4))


def ferry(name, sail, shields):
    t = Template(name, LONG, WIDE, -4, 24)
    for x in range(MID - 19, MID + 20):
        b, up = half_beam(x), sheer(x)
        if b < 0:
            continue
        for y in range(-3, up + 2):
            r = b * (1 - 0.17 * max(0, -y) ** 1.2) if y < 0 else b
            if y == -3 and abs(x - MID) > 15:
                continue
            for z in range(CZ - 6, CZ + 7):
                d = abs(z - CZ)
                if d > r + 0.35:
                    continue
                rim = d + 1 > r + 0.35 or half_beam(x - 1) < d - 0.35 or half_beam(x + 1) < d - 0.35
                if y == up + 1 and rim:
                    t.set(x, y, z, st(shields[(x // 2) % len(shields)] + "_terracotta") if abs(x - MID) < 13 and x % 2 == 0 and y == 1 else WALE)
                elif y > 0 and rim:
                    t.set(x, y, z, STRAKE if y % 2 else KEEL)
                elif y == 0:
                    t.set(x, y, z, WALE if rim else DECK)
                elif y < 0:
                    t.set(x, y, z, KEEL if y % 2 else STRAKE)
        t.set(x, -4, CZ, KEEL) if abs(x - MID) < 16 else None
    # raised decks fore and aft, a step up from the waist
    for x in range(MID - 19, MID + 20):
        if abs(x - MID) >= 14 and half_beam(x) >= 0:
            for z in range(CZ - 5, CZ + 6):
                if abs(z - CZ) + 1 <= half_beam(x) + 0.35 and not t.get(x, 1, z):
                    t.set(x, 1, z, stair("east" if x > MID else "west", wood="spruce") if abs(x - MID) == 14 else DECK)
    # the prow: a neck curving up and forward, a beast's head on it
    for i, (x, y) in enumerate(((41, 7), (41, 8), (42, 8), (42, 9), (42, 10), (42, 11), (41, 12), (41, 13))):
        t.set(x, y, CZ, KEEL if i % 3 else CARVED)
    for x, y in ((41, 5), (41, 6), (41, 4), (41, 3), (40, 7)):
        t.set(x, y, CZ, KEEL)
    for x in (41, 42, 43):
        t.set(x, 14, CZ, KEEL)
    t.set(42, 13, CZ, KEEL)
    t.set(43, 13, CZ, stair("west", "top"))
    t.set(44, 14, CZ, stair("west"))
    t.set(42, 15, CZ, stair("east"))
    t.set(41, 15, CZ, stair("west"))
    for dz in (-1, 1):
        t.set(42, 14, CZ + dz, st("ochre_froglight", axis="y"))
        t.set(41, 15, CZ + dz, st("dark_oak_fence", waterlogged="false"))
        t.set(41, 14, CZ + dz, stair("east"))
    t.set(40, 13, CZ, stair("east"))
    t.set(41, 11, CZ, stair("east"))
    # the stern: a tail that curls over
    for i, (x, y) in enumerate(((3, 3), (3, 4), (3, 5), (3, 6), (3, 7), (4, 7), (2, 8), (3, 8), (2, 9), (2, 10), (2, 11), (3, 12), (4, 12), (5, 11))):
        t.set(x, y, CZ, KEEL if i % 4 else CARVED)
    t.set(5, 12, CZ, stair("west"))
    t.set(5, 10, CZ, GOLD)
    # the steering oar, on the side away from the pier
    for y in range(-3, 5):
        t.set(7, y, CZ - 5, st("stripped_dark_oak_log", axis="y") if y > -1 else KEEL)
    t.set(7, 4, CZ - 4, st("stripped_dark_oak_log", axis="z"))
    # mast, yard and the belly of a square striped sail
    t.box(MID, 1, CZ, MID, 19, CZ, MAST)
    t.set(MID, 20, CZ, GOLD)
    t.set(MID, 21, CZ, st("lightning_rod", facing="up", powered="false", waterlogged="false"))
    t.box(MID + 1, 17, CZ - 9, MID + 1, 17, CZ + 9, SPAR)
    for y in range(6, 17):
        for z in range(CZ - 8, CZ + 9):
            out = 1 + int(round(2.4 * math.sin(math.pi * (17 - y) / 12.5) * (1 - (abs(z - CZ) / 11.0) ** 2)))
            t.set(MID + out, y, z, st(sail[0 if (z - CZ + 9) // 3 % 2 else 1] + "_wool"))
    for k in range(1, 6):       # a pennant
        t.set(MID - k, 19 + (k > 3), CZ, st(sail[0] + "_wool"))
    # a tent of sailcloth over the after benches
    for x in range(MID - 13, MID - 5):
        for d in range(4):
            for s in (-1, 1):
                t.set(x, 6 - d, CZ + s * d, st(sail[0 if x % 2 else 1] + "_wool"))
        if x in (MID - 13, MID - 6):
            for s in (-1, 1):
                for y in range(1, 4):
                    t.set(x, y, CZ + s * 3, st("spruce_fence", waterlogged="false"))
            t.set(x, 5, CZ, st("lantern", hanging="true", waterlogged="false"))
    # cargo before the mast, lamps at the rails
    for x, y, z, s in ((MID + 9, 1, CZ - 1, "barrel"), (MID + 9, 1, CZ, "barrel"), (MID + 9, 2, CZ, "barrel"), (MID + 10, 1, CZ + 1, "hay_block"), (MID + 10, 1, CZ, "hay_block")):
        t.set(x, y, z, st("barrel", facing="up", open="false") if s == "barrel" else st(s, axis="x"))
    for x in (MID - 15, MID + 15):
        for s in (-1, 1):
            t.set(x, 4 if abs(x - MID) > 15 else 3, CZ + s * 4, WALE)
            t.set(x, 5 if abs(x - MID) > 15 else 4, CZ + s * 4, LAMP)
    seats = [(x, z) for x in (MID - 11, MID - 9, MID - 7) for z in (CZ - 2, CZ - 1, CZ + 1, CZ + 2)]
    seats += [(x, z) for x in (MID + 4, MID + 6) for z in (CZ - 3, CZ - 2, CZ + 2, CZ + 3)]
    fit_out(t, MID, CZ, seats, [(MID - 1, 3, CZ, "west"), (MID - 13, 4, CZ, "east")], BEAM)
    return t


def ferry_red():
    return ferry("ferry_red", ("red", "white"), ("yellow", "red", "white"))


def ferry_blue():
    return ferry("ferry_blue", ("blue", "light_gray"), ("cyan", "white", "orange"))


def ferry_gold():
    return ferry("ferry_gold", ("yellow", "black"), ("red", "black", "yellow"))


def main():
    out = Path(sys.argv[sys.argv.index("--functions") + 1]) if "--functions" in sys.argv else None
    for fn in (ferry_red, ferry_blue, ferry_gold):
        t = fn()
        if out:
            t.connect()
            out.mkdir(parents=True, exist_ok=True)
            cells = sorted(((k, s) for k, s in t.c.items() if s and s != AIR), key=lambda e: (e[0][1], e[0]))
            (out / f"{t.id}.mcfunction").write_text("\n".join(
                f"setblock ~{x - t.w // 2} ~{y} ~{z - t.d // 2} {state_str(s)}" for (x, y, z), s in cells) + "\n")
        else:
            print(t.id, turned(t).write("src/main/resources/data/projectzero/trains"), "bytes")


if __name__ == "__main__":
    main()
