"""Rolling stock for the live trains (DESIGN-DOCUMENT §16f), written as data for TrainConsist.java.

A consist is one whole train, built head first: x = 0 is the front buffer / cab nose, the train faces local
west (-x) and runs that way; z = 0..4 is the 5-wide track bed (rails under z = 1 and z = 3); y = 0 is the car
floor level, which is the platform height, and y = -1 holds bogies and wheels down between the rails.

The same JSON is read on both sides: the server places it block for block when a train stands at a platform
(so people walk through it like any building) and the client draws it as one moving entity while it pulls in
or out (TrainEntity / TrainEntityRenderer).

  steam_country   Tier 1   tank engine + one teak saloon coach (8 seats)
  steam_express   Tier 2   tender locomotive + two saloon coaches (16 seats)
  emu_azure       Tier 3-4 three-car stainless commuter train, azure line band, four door pairs a side per car
  emu_ember       Tier 3-4 the same train in the ember line livery (the second city line)

Run:  python tools/worldgen/trains.py [--preview OUT_DIR]
"""
import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))
from stationkit import Template, st, AIR, preview  # noqa: E402
import stations as S  # noqa: E402

OUT = Path("src/main/resources/data/projectzero/trains")
B = st
pz = S.pz


def new(tid, length):
    t = Template(tid, length, 5, -1, 7)
    t.keep_below = False
    return t


def strip_unrenderable(t):
    """Chests are drawn by a block entity renderer, which a moving train does not run: use barrels."""
    for k, s in list(t.c.items()):
        if s[0] in ("chest", "trapped_chest"):
            t.c[k] = st("barrel", facing="up", open="false")


# Where the engine crew stands: [x, y, z, look, what they do] (TrainCrew.java). The conductor needs no marker, he
# walks the aisle the carriages leave free.
CREW = {
    # the driver on the left, the stoker before the fire door; the right side stays free for a visitor
    "steam_country": [[7, 1, 3, "west", "drive"], [7, 1, 2, "west", "stoke"]],
    "steam_express": [[10, 1, 3, "west", "drive"], [10, 1, 2, "west", "stoke"]],
    "emu_azure": [[2, 1, 3, "west", "drive_seated"]],
    "emu_ember": [[2, 1, 3, "west", "drive_seated"]],
}


def bell_cord(t, seats):
    """The red cord along both walls over the seats: pull it and the bell rings (TrainCordBlock)."""
    for z, into in ((1, "south"), (3, "north")):
        xs = sorted({s[0] for s in seats if s[2] == z})
        run = []
        for x in range(xs[0], xs[-1] + 2):
            # over a table between two seats it carries on; a grab pole, a door or a wall ends it
            on = any(abs(x - s) <= 1 for s in xs) and t.get(x, 2, z) in (None, AIR) and \
                (x in xs or (x - 1 in xs and x + 1 in xs))
            if on:
                run.append(x)
                continue
            for i, cx in enumerate(run):
                t.set(cx, 2, z, pz("train_cord", facing=into, handle="true" if i % 3 == 1 else "false"))
            run = []


def finish(t, seats):
    strip_unrenderable(t)
    bell_cord(t, seats)
    t.mark("crew", CREW[t.id])
    t.mark("seats", seats)
    t.mark("length", t.w)
    return t


# ======================================================================== old steam trains
def steam_country():
    probe = new("probe", 64)
    sa, sb = [], []
    xe = S.steam_loco(probe, 0, 0, body="green_terracotta", band="waxed_cut_copper", big=False)
    S.coupling(probe, xe + 1, 0)
    xe = S.old_coach(probe, xe + 2, 0, 14, (2, 3, 9, 10), sa, sb, door_dx=6,
                     lower="spruce_planks", upper="birch_planks", trim="stripped_spruce_log")
    t = new("steam_country", xe + 1)
    t.c = {k: v for k, v in probe.c.items() if k[0] <= xe}
    return finish(t, sa + sb)


def steam_express():
    probe = new("probe", 80)
    sa, sb = [], []
    xe = S.steam_loco(probe, 0, 0)
    S.coupling(probe, xe + 1, 0)
    xe = S.tender(probe, xe + 2, 0)
    S.coupling(probe, xe + 1, 0)
    xe = S.old_coach(probe, xe + 2, 0, 12, (2, 3, 7, 8), sa, sb, door_dx=5)
    S.coupling(probe, xe + 1, 0)
    xe = S.old_coach(probe, xe + 2, 0, 12, (2, 3, 7, 8), sa, sb, door_dx=5)
    t = new("steam_express", xe + 1)
    t.c = {k: v for k, v in probe.c.items() if k[0] <= xe}
    return finish(t, sa + sb)


# ======================================================================== Tokyo-style commuter train
# Drawn after big-city commuter trains (flat stainless sides, a coloured band, black-glass cab front, four
# double sliding doors a side, long bench seats down both walls, grab rails and racks), but our own build:
# the band colours, the cab face and the roof gear are Project Zero's.
CAR = 20
LIVERIES = {
    "emu_azure": {"band": pz("train_body_stripe"), "front": "emu_front_azure"},
    "emu_ember": {"band": B("orange_concrete"), "front": "emu_front_ember"},
}


def sliding_pair(t, x, z, open_=False):
    """Double sliding door in the side wall z (0 or 4), leaves at x and x + 1."""
    facing = "south" if z == 0 else "north"
    h0, h1 = ("right", "left") if z == 0 else ("left", "right")
    for y, half in ((1, "lower"), (2, "upper")):
        t.set(x, y, z, pz("train_sliding_door", facing=facing, half=half, hinge=h0, open=open_, powered="false"))
        t.set(x + 1, y, z, pz("train_sliding_door", facing=facing, half=half, hinge=h1, open=open_, powered="false"))


def commuter_car(t, x0, kind, liv, seats, panto=False):
    """kind: 'cab_west' (driving car, cab at x0), 'cab_east' (cab at the far end) or 'mid'."""
    body = pz("train_body")
    band = liv["band"]
    win = pz("train_window")
    xe = x0 + CAR - 1
    cab_w = kind == "cab_west"
    cab_e = kind == "cab_east"

    def d(x):          # distance from the car's own front end (the cab end for cab cars)
        return xe - x if cab_e else x - x0

    if kind == "mid":
        door_d, seat_runs = (3, 9, 15), ((5, 8), (11, 14), (1, 2), (17, 18))
    else:
        door_d, seat_runs = (5, 11, 16), ((7, 10), (13, 15))
    door_cells = set()
    for dd in door_d:
        door_cells |= {dd, dd + 1}

    for x in range(x0, xe + 1):
        k = d(x)
        cab = (cab_w or cab_e) and k <= 3
        bog = (x - x0) in (2, 3) or (xe - x) in (2, 3)
        # running gear and the under-floor equipment boxes
        for z in range(5):
            side = z in (0, 4)
            if bog and side:
                S.bogie(t, x, z, "north" if z == 0 else "south")
            elif side:
                t.set(x, -1, z, B("gray_concrete") if (x - x0) in (6, 7, 8, 12, 13) else AIR)
            else:
                t.set(x, -1, z, B("polished_deepslate") if z == 2 else B("gray_concrete"))
        # floor, skirt, walls
        for z in range(5):
            side = z in (0, 4)
            t.set(x, 0, z, body if side else B("light_gray_concrete"))
            if side:
                if k in door_cells and not cab:
                    t.set(x, 3, z, body)
                    continue
                t.set(x, 1, z, band)
                t.set(x, 2, z, win)
                t.set(x, 3, z, body)
            else:
                for y in (1, 2, 3):
                    t.set(x, y, z, AIR)
            # roof: a rounded edge and a flat stainless top
            t.set(x, 4, z, S.slab("smooth_quartz") if side else body)
        # interior: LED ceiling lights, racks over the benches
        if not cab:
            if (x - x0) % 2 == 0:
                t.set(x, 3, 2, pz("train_ceiling_light", facing="north"))
            if k not in door_cells:
                t.set(x, 3, 1, pz("luggage_rack", facing="south"))
                t.set(x, 3, 3, pz("luggage_rack", facing="north"))
            t.set(x, 0, 2, B("gray_concrete") if k in door_cells else B("light_gray_concrete"))
    # door pairs, both sides (the station opens the platform side)
    for dd in door_d:
        x = (xe - dd - 1) if cab_e else (x0 + dd)
        for z in (0, 4):
            sliding_pair(t, x, z)
            for xx in (x, x + 1):
                t.set(xx, 0, z, B("yellow_concrete") if False else body)
        for xx in (x, x + 1):          # door-way floor: grey with the yellow step edge
            t.set(xx, 0, 1, B("gray_concrete"))
            t.set(xx, 0, 3, B("gray_concrete"))
    # long bench seats down both walls, with grab poles at their ends
    for a, b in seat_runs:
        for dd in range(a, b + 1):
            x = (xe - dd) if cab_e else (x0 + dd)
            t.set(x, 1, 1, pz("train_seat", facing="south"))
            t.set(x, 1, 3, pz("train_seat", facing="north"))
            seats.append([x, 1, 1, "south"])
            seats.append([x, 1, 3, "north"])
        for dd in (a - 1, b + 1):
            if dd in door_cells or dd < 0 or dd >= CAR:
                continue
            x = (xe - dd) if cab_e else (x0 + dd)
            for z in (1, 3):
                if t.get(x, 1, z) in (None, AIR):
                    t.set(x, 1, z, st("iron_bars"))
                    t.set(x, 2, z, st("iron_bars"))
    # end walls with the gangway door in the middle
    for x in (x0, xe):
        if (cab_w and x == x0) or (cab_e and x == xe):
            continue
        for z in (1, 3):
            for y in (1, 2, 3):
                t.set(x, y, z, body)
        t.set(x, 3, 2, body)
        t.set(x, 1, 2, AIR)
        t.set(x, 2, 2, AIR)
    # the cab: the face of the train (emu_front), the driver's desk right behind the windscreen, his seat on the left,
    # the switches over the glass, a door switch on each side wall
    if cab_w or cab_e:
        fx = x0 if cab_w else xe
        inward = 1 if cab_w else -1
        out, back = ("west", "east") if cab_w else ("east", "west")
        for z in range(5):
            for y in range(5):
                t.set(fx, y, z, pz(liv["front"], col=z if cab_w else 4 - z, row=y, facing=out))
        t.set(fx, -1, 2, B("polished_deepslate"))
        t.set(fx, -1, 1, B("polished_blackstone"))
        t.set(fx, -1, 3, B("polished_blackstone"))
        left = 3 if cab_w else 1                                    # the driver's left
        for z in (1, 2, 3):
            c = abs(z - left)
            t.set(fx + inward, 1, z, pz("emu_cab", col=c, row=0, facing=out, on="false"))
            t.set(fx + inward, 2, z, AIR)
            t.set(fx + inward, 3, z, pz("emu_cab", col=c, row=2, facing=out, on="false"))
            for y in (1, 2, 3):
                t.set(fx + 2 * inward, y, z, AIR)
        t.set(fx + 2 * inward, 1, left, pz("driver_seat", facing=out))
        t.set(fx + 2 * inward, 2, 1, pz("emu_cab", col=0, row=1, facing="north", on="false"))
        t.set(fx + 2 * inward, 2, 3, pz("emu_cab", col=0, row=1, facing="south", on="false"))
        t.set(fx + 2 * inward, 3, 2, pz("train_ceiling_light", facing="north"))
        # partition behind the cab with a window and a sliding door
        px = fx + 3 * inward
        for z in (1, 3):
            t.set(px, 1, z, body)
            t.set(px, 2, z, win)
            t.set(px, 3, z, body)
        for y, half in ((1, "lower"), (2, "upper")):
            t.set(px, y, 2, pz("train_sliding_door", facing=back, half=half, hinge="left", open="false", powered="false"))
        t.set(px, 3, 2, body)
        # cab side windows
        for z in (0, 4):
            t.set(fx + inward, 2, z, win)
            t.set(fx + 2 * inward, 2, z, win)
            t.set(fx + inward, 1, z, band)
    # roof gear: two air-conditioning units, a pantograph on the middle car
    for cx in (x0 + 5, x0 + 13):
        for x in range(cx, cx + 3):
            for z in (1, 2, 3):
                t.set(x, 5, z, S.slab("smooth_stone"))
    if panto:
        mx = x0 + CAR // 2
        for x in (mx - 1, mx + 1):
            t.set(x, 5, 2, st("lightning_rod", facing="up", powered="false", waterlogged="false"))
        t.set(mx, 6, 2, st("chain", axis="x", waterlogged="false"))
    return xe


def gangway(t, x):
    """The flexible bellows between two cars, walkable."""
    for z in (1, 2, 3):
        t.set(x, 0, z, B("gray_concrete"))
    for y in (1, 2, 3):
        t.set(x, y, 1, B("black_wool"))
        t.set(x, y, 3, B("black_wool"))
    t.set(x, 3, 2, B("black_wool"))
    t.set(x, 1, 2, AIR)
    t.set(x, 2, 2, AIR)


def commuter(tid):
    liv = LIVERIES[tid]
    n = 3 * CAR + 2
    t = new(tid, n)
    seats = []
    x = 0
    commuter_car(t, x, "cab_west", liv, seats)
    gangway(t, x + CAR)
    commuter_car(t, x + CAR + 1, "mid", liv, seats, panto=True)
    gangway(t, x + 2 * CAR + 1)
    commuter_car(t, x + 2 * CAR + 2, "cab_east", liv, seats)
    return finish(t, seats)


BUILDERS = {
    "steam_country": steam_country,
    "steam_express": steam_express,
    "emu_azure": lambda: commuter("emu_azure"),
    "emu_ember": lambda: commuter("emu_ember"),
}


def build(tid):
    return BUILDERS[tid]()


def main():
    prev = None
    if "--preview" in sys.argv:
        prev = Path(sys.argv[sys.argv.index("--preview") + 1])
        prev.mkdir(parents=True, exist_ok=True)
    for tid in BUILDERS:
        t = build(tid)
        size = t.write(OUT)
        print(f"{tid}: {t.w} long, {len(t.markers['seats'])} seats, {size} bytes")
        if prev:
            preview(t, prev / f"train_{tid}.png", views=("nw", "se"), scale=9, title=f"{tid}  ({t.w} long)",
                    crop_below=-1)
            preview(t, prev / f"train_{tid}_inside.png", views=("nw",), scale=10, crop_below=-1, crop_above=3,
                    title=f"{tid}: inside (roof cut away)")


if __name__ == "__main__":
    main()
