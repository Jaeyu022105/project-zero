"""Live-train stations (DESIGN-DOCUMENT §16f, 2026-12-19): several tracks and platforms, trains that really
arrive and leave, and big-city stations after Tokyo's (island platforms, a footbridge over the tracks, platform
screen doors, LED boards), all our own build.

The station buildings are the earlier looks from stations.py (town side kept, rows z < track_z). Behind them
this script lays a whole yard instead of one parked train: side platform, tracks, island platforms and a
footbridge. Trains are NOT part of the template any more: they are consists (tools/worldgen/trains.py) that
StationTraffic.java brings in through the tunnel at one end, stops at the platform (placed as blocks, so people
walk through them), and sends out through the tunnel at the other end. The tunnel's black back wall is where a
train appears and disappears, so nobody ever sees one spawn.

  halt_v2         Tier 1   country halt: platform track (to the Tier 2 town) + a through line
  station_v2      Tier 2   brick terminal: side platform + island, up and down trains, a through express line
  station_tokyo   Tier 3   modern station: side platform + 2 islands, 4 tracks, footbridge, screen doors
  station_grand   Tier 4   grand central: side platform + 3 islands, 6 tracks, long covered footbridge

Each comes as <id> (short tunnel ends) and <id>_long (the line runs on 20 blocks past the platforms first).

Markers added for the live trains:
  tracks  [{z, role: up|down|stop|through, consist, dir: west|east, stop: head x, doors: [north|south],
            seat_from, seat_to}]   (seat numbers 1-based into "seats")
  clip    [x_west, x_east]   trains are only drawn between these columns (the tunnels' black back walls)
  zone_top                   highest y of the ticket-only platform zone (the footbridge is inside it)

Run:  python tools/worldgen/stations_v2.py [--preview OUT_DIR]
"""
import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))
from stationkit import Template, st, AIR, preview  # noqa: E402
import stations as S  # noqa: E402
import trains as T  # noqa: E402
import temples as G  # noqa: E402

OUT = S.OUT
B = st
slab, stairs, lantern = S.slab, S.stairs, S.lantern

STYLE = {
    "country": dict(ballast="gravel", face="cobblestone", plat=("spruce_planks", "spruce_planks"),
                    edge=("stripped_spruce_log", {"axis": "x"}), fence="spruce_fence", portal="mossy_stone_bricks",
                    bore_top=6, modern=False, deck="spruce_planks", rail_side="spruce_fence",
                    canopy="dark_oak", post="spruce_fence"),
    "old": dict(ballast="gravel", face="stone_bricks", plat=("polished_andesite", "andesite"),
                edge=("smooth_stone", {}), fence="dark_oak_fence", portal="bricks", bore_top=6, modern=False,
                deck="dark_oak_planks", rail_side="iron_bars", canopy="dark_oak", post="dark_oak_fence"),
    "tokyo": dict(ballast="gravel", face="light_gray_concrete", plat=("light_gray_concrete", "smooth_stone"),
                  edge=("white_concrete", {}), fence="iron_bars", portal="smooth_stone", bore_top=8, modern=True,
                  deck="smooth_stone", rail_side="white_stained_glass_pane", canopy="smooth_quartz",
                  post="white_concrete"),
}


def opp(d):
    return {"north": "south", "south": "north", "east": "west", "west": "east"}[d]


# ======================================================================== reuse the town side of a look
def town_side(base, cut_z, width):
    """Copies the base look's rows z < cut_z into a template `width` wide (the building stays centred; the
    added margins repeat the base's outer columns)."""
    off = (width - base.w) // 2
    t = Template(base.id, width, cut_z, base.ymin, base.ymax)
    for (x, y, z), v in base.c.items():
        if z < cut_z:
            t.c[(x + off, y, z)] = v
    for x in range(width):
        src = x - off
        if 0 <= src < base.w:
            continue
        sx = 0 if src < 0 else base.w - 1
        for (bx, y, z), v in base.c.items():
            if bx == sx and z < cut_z:
                t.c[(x, y, z)] = v
    t.gate = []
    for g in base.gate:
        g = dict(g)
        g["pos"] = [g["pos"][0] + off] + g["pos"][1:]
        t.gate.append(g)
    for k, v in base.markers.items():
        if k in ("guard", "gate_town", "gate_platform", "arrival"):
            t.markers[k] = [v[0] + off] + list(v[1:])
        elif k in ("ticket_masters", "machines"):
            t.markers[k] = [[e[0] + off] + list(e[1:]) for e in v]
    return t, off


def regrow(t, depth, ymax=None):
    """A copy of t with more rows at the back (and optionally more headroom)."""
    n = Template(t.id, t.w, depth, t.ymin, ymax if ymax is not None else t.ymax)
    n.c = dict(t.c)
    n.gate = t.gate
    n.markers = dict(t.markers)
    return n


# ======================================================================== the yard
def lay_rails(t, z0, x, sty):
    """The two halves of the railway's own track (TrackBlock): each draws the rail and sleeper ends on its side."""
    for off, left in ((1, "false"), (3, "true")):
        t.set(x, -1, z0 + off, B("projectzero:track", concrete=sty["modern"], facing="west", left=left, part="rail", step=12))


def lay_track(t, z0, x0, x1, sty):
    for x in range(x0, x1 + 1):
        for z in range(z0, z0 + 5):
            t.set(x, -3, z, B("stone"))
            t.set(x, -2, z, B(sty["ballast"]))
            for y in range(-1, t.ymax + 1):
                t.set(x, y, z, AIR)
        lay_rails(t, z0, x, sty)


def lay_platform(t, z0, w, x0, x1, sty, faces):
    """A platform w rows wide from z0; faces = rows that are track edges (get the edge stone / tactile line)."""
    a, b = sty["plat"]
    for x in range(x0, x1 + 1):
        for z in range(z0, z0 + w):
            for y in (-3, -2, -1):
                t.set(x, y, z, B(sty["face"]))
            t.set(x, 0, z, B(a) if (x + z) % 3 else B(b))
            for y in range(1, t.ymax + 1):
                t.set(x, y, z, AIR)
        for z in faces:
            e, p = sty["edge"]
            t.set(x, 0, z, st(e, **p))
            if sty["modern"]:
                inner = z + 1 if z == z0 else z - 1
                t.set(x, 0, inner, S.pz("tactile_stop", facing="north"))   # tactile warning line


def lay_gap(t, z, x0, x1, sty):
    for x in range(x0, x1 + 1):
        t.set(x, -3, z, B("stone"))
        t.set(x, -2, z, B(sty["ballast"]))
        for y in range(-1, t.ymax + 1):
            t.set(x, y, z, AIR)


def back_fence(t, z, x0, x1, sty):
    for x in range(x0, x1 + 1):
        t.set(x, -3, z, B("stone"))
        t.set(x, -2, z, B("dirt"))
        t.set(x, -1, z, B(sty["face"]))
        t.set(x, 0, z, B(sty["face"]))
        t.set(x, 1, z, st(sty["fence"]))
        for y in range(2, t.ymax + 1):
            t.set(x, y, z, AIR)


def place_consist(t, cons, zt, stop, direction):
    """Where each consist cell stands when the train has stopped (mirrors TrainConsist.java)."""
    out = {}
    for (lx, ly, lz), v in cons.c.items():
        if direction == "west":
            out[(stop + lx, ly, zt + lz)] = v
        else:
            out[(stop - lx, ly, zt + 4 - lz)] = v
    return out


def consist_seats(cons, zt, stop, direction):
    seats = []
    for lx, ly, lz, look in cons.markers["seats"]:
        if direction == "west":
            seats.append([stop + lx, ly, zt + lz, look])
        else:
            seats.append([stop - lx, ly, zt + 4 - lz, opp(look)])
    return seats


def door_columns(cons, zt, stop, direction, side):
    """Station x of every consist door leaf on the given station side (north = row zt, south = zt + 4)."""
    xs = set()
    for (x, y, z), v in place_consist(None, cons, zt, stop, direction).items():
        if "door" in v[0] and y == 1 and z == (zt if side == "north" else zt + 4):
            xs.add(x)
    return xs


def screen_doors(t, z, x0, x1, gaps):
    """Waist-high platform screen doors along the edge row z, open where the train's doors stop."""
    for x in range(x0, x1 + 1):
        if x in gaps:
            continue
        if x - 1 in gaps or x + 1 in gaps or (x - x0) % 4 == 0:
            t.set(x, 1, z, B("white_concrete"))
            t.set(x, 2, z, slab("smooth_quartz"))
        else:
            t.set(x, 1, z, st("white_stained_glass_pane"))


def island_canopy(t, z0, w, x0, x1, sty, skip):
    zc = z0 + w // 2
    for x in range(x0, x1 + 1):
        for z in range(z0, z0 + w):
            if (x, z) in getattr(t, "bridge_wells", ()):
                continue    # the stair, escalators and elevator of the footbridge come up through the canopy here
            if sty["modern"]:
                lit = x % 5 == 2 and z == zc
                t.set(x, 5, z, B("sea_lantern") if lit else slab(sty["canopy"], "top"))
            else:
                t.set(x, 4, z, slab(sty["canopy"], "top") if z in (z0, z0 + w - 1) else B(sty["canopy"] + "_planks"))
        if (x - x0) % 9 == 4 and x not in skip:
            for y in range(1, 5 if sty["modern"] else 4):
                t.set(x, y, zc, B(sty["post"]) if sty["modern"] else st(sty["post"]))
            if not sty["modern"]:
                t.set(x, 3, zc - 1, lantern(True)) if False else None
    if not sty["modern"]:
        for x in range(x0 + 2, x1, 6):
            if x not in skip:
                t.set(x, 3, zc, lantern(True))


def led_board(t, x, y, z):
    """A hanging departure board: black panel, amber LED rows."""
    for dx in (0, 1, 2):
        t.set(x + dx, y, z, B("black_concrete"))
    t.set(x + 1, y, z, B("ochre_froglight"))
    t.set(x, y + 1, z, st("chain", axis="y", waterlogged="false"))
    t.set(x + 2, y + 1, z, st("chain", axis="y", waterlogged="false"))


def escalator_x(t, x_top, deck_y, zs, up, fill):
    """One escalator lane (rows zs) that climbs toward -x from the platform (y 0) to the deck: head plate at x_top."""
    lo, hi = min(zs), max(zs)
    for z in zs:
        p = dict(facing="west", up=up, left=z == hi, right=z == lo)
        t.set(x_top, deck_y, z, S.pz("escalator_landing", top=True, **p))
        t.set(x_top + deck_y + 1, 0, z, S.pz("escalator_landing", top=False, **p))
        for k in range(deck_y):
            x, y = x_top + 1 + k, deck_y - k
            for yy in range(1, y):
                t.set(x, yy, z, fill)
            t.set(x, y, z, S.pz("escalator", **p))
            for yy in range(y + 1, deck_y + 4):
                t.set(x, yy, z, AIR)


def elevator_x(t, x0, z0, stops, top):
    """An elevator with its doors toward +x: a glass shaft of 4 by 4 columns from (x0, z0), closed at level top."""
    for y in range(0, top + 1):
        for x in range(x0, x0 + 4):
            for z in range(z0, z0 + 4):
                inside = x0 < x < x0 + 3 and z0 < z < z0 + 3
                corner = x in (x0, x0 + 3) and z in (z0, z0 + 3)
                if inside and y == 0:
                    part = (1 if z == z0 + 2 else 0) + (2 if x == x0 + 1 else 0)
                    t.set(x, y, z, S.pz("elevator_base", facing="east", part=part, basements=0))
                elif inside and y < top:
                    t.set(x, y, z, S.pz("elevator_shaft", facing="north" if z == z0 + 1 else "south"))
                elif y == top or corner or x == x0 + 3:
                    if y > 0:
                        t.set(x, y, z, B("white_concrete"))
                elif y > 0:
                    t.set(x, y, z, B("light_blue_stained_glass"))
    for s in stops:
        for z in (z0 + 1, z0 + 2):
            for half, dy in (("lower", 1), ("upper", 2)):
                t.set(x0 + 3, s + dy, z, S.pz("elevator_door", facing="east", half=half, open=False, right=z == z0 + 2))
        for z in range(z0 + 1, z0 + 4):
            for y in range(s + 1, s + 4):
                t.set(x0 + 4, y, z, AIR)
        t.set(x0 + 4, s + 2, z0 + 3, S.pz("elevator_panel", facing="east"))


def machine(t, x, y, z, facing, name):
    t.set(x, y, z, S.pz(name, facing=facing, half="lower"))
    t.set(x, y + 1, z, S.pz(name, facing=facing, half="upper"))


def bridge_ways(t, bx, lz, deck_y):
    """A modern footbridge's ways up from one platform (DESIGN-DOCUMENT §37c), in the rows lz..lz+3: an escalator down
    and one up on one side of the deck, an elevator on the other with drinks machines behind it."""
    for z in range(lz, lz + 4):
        for x in range(bx, bx + 4):
            for y in range(1, 4):
                t.set(x, y, z, AIR)
        for y in range(deck_y + 1, deck_y + 4):
            t.set(bx + 3, y, z, AIR)
    escalator_x(t, bx + 3, deck_y, (lz, lz + 1), False, B("white_concrete"))
    escalator_x(t, bx + 3, deck_y, (lz + 2, lz + 3), True, B("white_concrete"))
    elevator_x(t, bx - 4, lz, (0, deck_y), deck_y + 4)
    for z, name in ((lz, "vending_machine"), (lz + 1, "tea_vending_machine"), (lz + 2, "snack_vending_machine")):
        machine(t, bx - 5, 1, z, "west", name)
    t.set(bx - 5, 1, lz + 3, S.pz("recycling_bin", facing="west"))
    for x in (bx + 1, bx + 2):
        t.set(x, deck_y - 1, lz + 3, S.pz("exit_sign" if x == bx + 1 else "line_sign", facing="south"))


def footbridge(t, bx, z_from, z_to, landings, sty, deck_y=7):
    """A covered footbridge 4 wide (x bx..bx+3) over the tracks from z_from to z_to. landings = (z, run_dir) where
    a 2-wide stair runs down from the deck onto a platform starting at row z (stairs go toward +x)."""
    modern = sty["modern"]
    if modern:
        z_to += 1       # one more row for the rail, past the last escalator
    for z in range(z_from, z_to + 1):
        for x in range(bx, bx + 4):
            t.set(x, deck_y, z, B(sty["deck"]))
            for y in range(deck_y + 1, deck_y + 4):
                t.set(x, y, z, AIR)
            t.set(x, deck_y + 4, z, slab("smooth_quartz" if modern else "dark_oak", "bottom"))
        for x in (bx, bx + 3):
            t.set(x, deck_y + 1, z, B("white_concrete") if modern else st(sty["rail_side"]))
            t.set(x, deck_y + 2, z, st(sty["rail_side"]))
            t.set(x, deck_y + 3, z, st(sty["rail_side"]) if modern else AIR)
        if modern and z % 4 == 0:
            t.set(bx + 1, deck_y + 3, z, B("sea_lantern"))
        if not modern and z % 5 == 0:
            t.set(bx + 1, deck_y + 3, z, lantern(True))
    # Rails across both ends of the deck, so nobody walks off it.
    if not modern:
        for z in (z_from, z_to):
            for x in (bx + 1, bx + 2):
                t.set(x, deck_y + 1, z, st(sty["rail_side"]))
    t.bridge_wells = {(x, z) for lz, _ in landings for x in range(bx + 4, bx + 4 + deck_y) for z in range(lz + 1, lz + 5)}
    if modern:
        # The side platform's ways up stand against the building; an island's stand in its middle rows.
        rows = [lz if lz == z_from else lz + 2 for lz, _ in landings]
        t.bridge_wells = {(x, z) for lz in rows for x in (*range(bx - 4, bx), *range(bx + 4, bx + 5 + deck_y))
                          for z in range(lz, lz + 4)}
        for lz in rows:
            bridge_ways(t, bx, lz, deck_y)
        for x in (bx + 1, bx + 2):
            t.set(x, deck_y + 1, z_to, B("white_concrete"))
            t.set(x, deck_y + 2, z_to, st(sty["rail_side"]))
        return set(range(bx - 6, bx + 4 + deck_y + 2))
    # deck support columns on the platforms only (never in a track)
    for lz, _ in landings:
        for x in (bx, bx + 3):
            for y in range(1, deck_y):
                t.set(x, y, lz + 1, B("white_concrete") if modern else B("stone_bricks"))
    for lz, _ in landings:
        for k in range(deck_y):
            x = bx + 4 + k
            for z in (lz + 2, lz + 3):
                t.set(x, deck_y - k, z, stairs("quartz" if modern else "stone_brick", "west"))
                for y in range(deck_y - k + 1, deck_y + 4):
                    t.set(x, y, z, AIR)
                for y in range(1, deck_y - k):
                    t.set(x, y, z, B("white_concrete") if modern else B("stone_bricks"))
            # open the deck rail where the stair leaves it
        for z in (lz + 2, lz + 3):
            t.set(bx + 3, deck_y + 1, z, AIR)
            t.set(bx + 3, deck_y + 2, z, AIR)
            t.set(bx + 3, deck_y + 3, z, AIR if not modern else st(sty["rail_side"]))
            t.set(bx + 3, deck_y + 3, z, AIR)
        # a solid balustrade beside the stair: a stepped stone wall on a masonry string, so the rail follows
        # the steps instead of single iron bars hanging in the air (owner playtest 2026-12-19)
        wall = "andesite_wall" if modern else "stone_brick_wall"
        for k in range(deck_y):
            x = bx + 4 + k
            for z in (lz + 1, lz + 4):
                for y in range(1, deck_y - k + 1):
                    t.set(x, y, z, B("white_concrete") if modern else B("stone_bricks"))
                t.set(x, deck_y - k + 1, z, st(wall, up="true"))
                for y in range(deck_y - k + 2, deck_y + 4):
                    if x > bx + 3:
                        t.set(x, y, z, AIR)
    # posts that carry the roof, standing on the deck in line with the rails: at both ends, either side of every
    # stair, and at every lantern (owner 2026-12-25: "isnt this part of the roof on the overpass technically floating")
    gaps = {z for lz, _ in landings for z in (lz + 2, lz + 3)}
    frames = {z_from, z_to} | {z for lz, _ in landings for z in (lz + 1, lz + 4)}
    frames |= {z for z in range(z_from, z_to + 1) if z % 5 == 0 and not frames & {z - 1, z + 1}}
    for z in frames:
        for x in (bx, bx + 3):
            if x == bx + 3 and z in gaps:
                continue
            for y in range(deck_y + 1, deck_y + 4):
                t.set(x, y, z, B(sty["canopy"] + "_log", axis="y"))
    return set(range(bx, bx + 4 + deck_y + 1))


def yard(t, z0, rows, sty, x0, x1, plat_x0, plat_x1):
    """rows: ("track", spec) / ("platform", w) / ("gap",) / ("fence",). Returns (track list, platform list)."""
    z = z0
    tracks, plats = [], []
    layout = []
    for r in rows:
        if r[0] == "track":
            layout.append(("track", z, r[1]))
            z += 5
        elif r[0] == "platform":
            layout.append(("platform", z, r[1]))
            z += r[1]
        elif r[0] == "gap":
            layout.append(("gap", z, None))
            z += 1
        elif r[0] == "fence":
            layout.append(("fence", z, None))
            z += 1
    for i, (kind, zz, spec) in enumerate(layout):
        if kind == "track":
            lay_track(t, zz, x0, x1, sty)
            tracks.append((zz, spec))
        elif kind == "gap":
            lay_gap(t, zz, x0, x1, sty)
        elif kind == "fence":
            back_fence(t, zz, x0, x1, sty)
    for i, (kind, zz, spec) in enumerate(layout):
        if kind != "platform":
            continue
        faces = []
        if i > 0 and layout[i - 1][0] == "track":
            faces.append(zz)
        if i + 1 < len(layout) and layout[i + 1][0] == "track":
            faces.append(zz + spec - 1)
        lay_platform(t, zz, spec, plat_x0, plat_x1, sty, faces)
        # ends of the platform ramp down to the cess, fenced off
        for x in list(range(x0, plat_x0)) + list(range(plat_x1 + 1, x1 + 1)):
            for zr in range(zz, zz + spec):
                lay_gap(t, zr, x, x, sty)
        for zr in range(zz, zz + spec):
            for x in (plat_x0, plat_x1):
                t.set(x, 1, zr, st(sty["fence"]))
        plats.append((zz, spec))
    return tracks, plats, z


def platform_side(tz, plats):
    """Which station sides of the track at tz have a platform."""
    sides = []
    for pz_, w in plats:
        if pz_ + w == tz:
            sides.append("north")
        if pz_ == tz + 5:
            sides.append("south")
    return sides


def finish_tracks(t, tracks, plats, plat_x0, plat_x1, sty, screen=False, side_platform=None):
    """Works out where each train stops, records the markers, seat lists and screen doors."""
    seats, recs = [], []
    plen = plat_x1 - plat_x0 - 1
    for zt, spec in tracks:
        role, cid, direction = spec
        cons = T.build(cid)
        L = cons.w
        if role == "through":
            stop = plat_x0 + (plen - L) // 2 + 1 if direction == "west" else plat_x1 - (plen - L) // 2 - 1
            doors = []
        else:
            off = max(1, (plen - L) // 2 + 1)
            stop = plat_x0 + off if direction == "west" else plat_x1 - off
            doors = platform_side(zt, plats)
        rec = {"z": zt, "role": role, "consist": cid, "dir": direction, "stop": stop, "doors": doors}
        if role in ("up", "down"):
            s = consist_seats(cons, zt, stop, direction)
            rec["seat_from"] = len(seats) + 1
            seats += s
            rec["seat_to"] = len(seats)
        recs.append(rec)
        if screen and role != "through":
            for side in doors:
                gaps = door_columns(cons, zt, stop, direction, side)
                edge_z = zt - 1 if side == "north" else zt + 5
                screen_doors(t, edge_z, plat_x0 + 1, plat_x1 - 1, gaps)
    t.mark("tracks", recs)
    t.mark("seats", seats)
    return recs


# ======================================================================== tunnel ends (multi-track)
def tunnel_ends(t, ext, sty, z_lo, z_hi):
    """The same yard in a lot ext blocks longer at each end; the tracks run on into one tunnel mouth per end.
    z_lo..z_hi = the rows of the tracks (the bore spans them all)."""
    W, D = t.w, t.d
    bore_top = sty["bore_top"]
    portal = sty["portal"]
    L = Template(t.id, W + 2 * ext, D, t.ymin, max(t.ymax, bore_top + 6))
    L.keep_below = t.keep_below
    for (x, y, z), v in t.c.items():
        L.c[(x + ext, y, z)] = v
    for g in t.gate:
        g = dict(g)
        g["pos"] = [g["pos"][0] + ext] + g["pos"][1:]
        L.gate.append(g)

    def sx(v):
        return [v[0] + ext] + list(v[1:])

    for k, v in t.markers.items():
        if k in ("guard", "gate_town", "gate_platform", "arrival"):
            v = sx(v)
        elif k in ("ticket_masters", "seats", "machines"):
            v = [sx(e) for e in v]
        elif k == "platform_zone":
            v = [v[0] + ext, v[1], v[2] + ext, v[3]]
        elif k == "tracks":
            v = [dict(r, stop=r["stop"] + ext) for r in v]
        L.markers[k] = v
    track_rows = [r["z"] for r in t.markers["tracks"]]
    for side in (0, 1):
        def X(d):
            return d if side == 0 else L.w - 1 - d
        for d in range(ext):
            x = X(d)
            for z in range(D):
                L.set(x, 0, z, B("grass_block"))
                for y in range(1, L.ymax + 1):
                    L.set(x, y, z, AIR)
            for z in range(z_lo, z_hi + 1):
                lay_gap(L, z, x, x, sty)
            for zt in track_rows:
                lay_track(L, zt, x, x, sty)
            if d > min(TUNNEL, ext - 2) + 1:
                L.set(x, 1, z_lo - 1, st(sty["fence"]))
                L.set(x, 1, z_hi + 1, st(sty["fence"]))
            if sty["modern"]:
                for zt in track_rows:
                    L.set(x, 7, zt + 2, st("chain", axis="x", waterlogged="false"))
        # signals before the platform ends, one per track, on a gantry for the city stations
        sxp = X(ext - 3)
        for zt in track_rows:
            if sty["modern"]:
                L.set(sxp, 6, zt + 2, B("black_concrete"))
                L.set(sxp, 5, zt + 2, B("verdant_froglight"))
            else:
                pass
        if sty["modern"]:
            for y in range(1, 8):
                L.set(sxp, y, z_lo - 1, st("andesite_wall"))
                L.set(sxp, y, z_hi + 1, st("andesite_wall"))
            for z in range(z_lo - 1, z_hi + 2):
                L.set(sxp, 7, z, B("gray_concrete"))
        else:
            for y in range(1, 5):
                L.set(sxp, y, z_lo - 1, st("dark_oak_fence"))
            L.set(sxp, 5, z_lo - 1, B("black_concrete"))
            L.set(sxp, 6, z_lo - 1, lantern(False))
        # the hill and the tunnel mouth. The bore runs TUNNEL blocks into the hill before the black back wall where
        # trains appear and vanish, so from the platform the line goes on into a dark tunnel instead of stopping at
        # a wall a few blocks in (owner playtest 2026-12-21: "where is the train going?").
        face = min(TUNNEL, ext - 2)
        zc = (z_lo + z_hi) // 2
        half = (z_hi - z_lo) // 2 + 4
        for d in range(face + 1):
            x = X(d)
            for z in range(D):
                # a rounded hill over the bores that falls away to the lot's sides, so it meets the ground around
                # the lot instead of standing as a cut dirt cliff (owner playtest 2026-12-19); it stands highest
                # over the middle of the tunnel and comes down a little toward the portal face and the lot's end
                rise = min(2, d // 3, (face - d) // 3)
                top = bore_top + 3 + rise - max(0, abs(z - zc) - half)
                top = max(1, top)
                for y in range(0, top):
                    L.set(x, y, z, B("dirt"))
                L.set(x, top, z, B("grass_block"))
            for z in range(z_lo - 1, z_hi + 2):
                for y in range(-3, bore_top + 2):
                    lining = z in (z_lo - 1, z_hi + 1) or y == bore_top + 1 or y <= -2
                    if lining:
                        L.set(x, y, z, B("gravel") if y == -2 and z_lo <= z <= z_hi else B(portal))
                    else:
                        L.set(x, y, z, AIR)
            for zt in track_rows:
                lay_rails(L, zt, x, sty)
            if d <= 1:          # darkness at the back: trains appear and vanish here
                for z in range(z_lo, z_hi + 1):
                    for y in range(-1, bore_top + 1):
                        L.set(x, y, z, B("black_concrete") if d == 1 else B("stone"))
        x = X(face)
        for z in range(z_lo - 3, z_hi + 4):
            for y in range(0, bore_top + 4):
                inside = z_lo <= z <= z_hi and y <= bore_top
                corner = z in (z_lo, z_hi) and y == bore_top
                if inside and not corner:
                    continue
                L.set(x, y, z, B(portal))
            L.set(x, bore_top + 4, z, slab(portal if portal != "bricks" else "brick", "bottom"))
        # piers between the bores so it reads as one portal per track
        for zt in track_rows[1:]:
            for y in range(-1, bore_top + 1):
                L.set(x, y, zt - 1, B(portal)) if L.get(x, -2, zt - 1) and False else None
        L.set(x, bore_top + 1, zc, B("chiseled_stone_bricks"))
    L.mark("clip", [2, L.w - 3])
    return L


# ======================================================================== line ends (station on the real line)
# The "_main" lots ("_line" is their first cut, kept as data for older worlds; owner pick 2026-12-22: the track runs on as the real line). The town plan sets the lot on the
# first straight of the town's line out, so at the outer end (local x 0, where the up trains head) the tracks run off the lot onto the real
# track, open, signals and fences; at the inner end (local east, toward the town) they run into a carriage shed, a
# brick and timber building with a dark doorway per track, where trains are stabled (they appear and vanish behind
# its back wall). Trains on the open side are drawn LINE_RUN blocks out along the line (the clip reaches past the
# lot), so they come in from far off on the real track instead of out of a wall.
SHED = 12          # carriage shed length (inner end)
OPEN_EXT = 14      # open track past the platforms at the outer end, inside the lot
LINE_RUN = 160     # how far out along the line trains are drawn (and start / end their runs)


def line_ends(t, sty, z_lo, z_hi):
    W, D = t.w, t.d
    bore_top = sty["bore_top"]
    portal = sty["portal"]
    track_rows0 = [r["z"] for r in t.markers["tracks"]]
    up0 = [r["z"] for r in t.markers["tracks"] if r["role"] == "up"] or track_rows0[:1]
    zu = up0[0]
    # the open end is long enough for every other track to bend over onto the line's track in an easy curve
    # (owner 2026-12-24: the short bends of plain rails were a zigzag that "looks awkward")
    dmax = max(abs(z - zu) for z in track_rows0)
    ease = 3.0 if dmax <= 6 else 2.4 if dmax <= 21 else 2.1
    ext_lo, ext_hi = max(OPEN_EXT, int(ease * dmax) + 4), SHED + 2
    L = Template(t.id, W + ext_lo + ext_hi, D, t.ymin, max(t.ymax, bore_top + 8))
    L.keep_below = t.keep_below
    for (x, y, z), v in t.c.items():
        L.c[(x + ext_lo, y, z)] = v
    for g in t.gate:
        g = dict(g)
        g["pos"] = [g["pos"][0] + ext_lo] + g["pos"][1:]
        L.gate.append(g)

    def sx(v):
        return [v[0] + ext_lo] + list(v[1:])

    for k, v in t.markers.items():
        if k in ("guard", "gate_town", "gate_platform", "arrival"):
            v = sx(v)
        elif k in ("ticket_masters", "seats", "machines"):
            v = [sx(e) for e in v]
        elif k == "platform_zone":
            v = [v[0] + ext_lo, v[1], v[2] + ext_lo, v[3]]
        elif k == "tracks":
            v = [dict(r, stop=r["stop"] + ext_lo) for r in v]
        L.markers[k] = v
    track_rows = [r["z"] for r in t.markers["tracks"]]
    modern = sty["modern"]
    for x in list(range(ext_lo)) + list(range(L.w - ext_hi, L.w)):
        for z in range(D):
            L.set(x, 0, z, B("grass_block"))
            for y in range(1, L.ymax + 1):
                L.set(x, y, z, AIR)
        for z in range(z_lo, z_hi + 1):
            lay_gap(L, z, x, x, sty)
        for zt in track_rows:
            if x >= ext_lo:
                lay_track(L, zt, x, x, sty)
    # the points and bends in the open end are laid by the mod (StationTemplate.layPoints): curves cannot be block states
    x_end, x_done = ext_lo - 1, 3
    for r in L.markers["tracks"]:
        if r["z"] != zu:
            r["merge"] = [x_end, x_done, zu - r["z"]]
    # the open end: fences along the line, a signal per track before the platform end, catenary chains in the city
    for x in range(0, ext_lo):
        L.set(x, 1, z_lo - 1, st(sty["fence"]))
        L.set(x, 1, z_hi + 1, st(sty["fence"]))
        if modern:
            for zt in track_rows:
                L.set(x, 7, zt + 2, st("chain", axis="x", waterlogged="false"))
    sxp = ext_lo - 3
    if modern:
        for y in range(1, 8):
            L.set(sxp, y, z_lo - 1, st("andesite_wall"))
            L.set(sxp, y, z_hi + 1, st("andesite_wall"))
        for z in range(z_lo - 1, z_hi + 2):
            L.set(sxp, 7, z, B("gray_concrete"))
        for zt in track_rows:
            L.set(sxp, 6, zt + 2, B("black_concrete"))
            L.set(sxp, 5, zt + 2, B("verdant_froglight"))
    else:
        for y in range(1, 5):
            L.set(sxp, y, z_lo - 1, st("dark_oak_fence"))
        L.set(sxp, 5, z_lo - 1, B("black_concrete"))
        L.set(sxp, 6, z_lo - 1, lantern(False))
    # the carriage shed over the inner end: walls along both sides and over the back, a pitched roof, one tall
    # doorway per track in the front gable (toward the platforms), dark inside the back so trains stable out of sight
    wall = portal
    roof = "dark_oak" if not modern else "deepslate_tile"
    zs, ze = z_lo - 2, z_hi + 2
    eave = bore_top + 1
    mid = (zs + ze) / 2.0
    for x in range(0, SHED + 1):
        X = L.w - 1 - x            # x counts in from the lot's east end (the shed's back wall)
        for z in range(zs, ze + 1):
            side = z in (zs, ze)
            if side or x == 0:
                for y in range(0, eave + 1):
                    L.set(X, y, z, B(wall))
            # the roof: stairs stepping up to a ridge over the middle of the shed
            rise = int(min(z - zs, ze - z) // 2)
            ry = eave + 1 + rise
            if z < mid - 0.5:
                L.set(X, ry, z, st(f"{roof}_stairs", facing="south", half="bottom", shape="straight", waterlogged="false"))
            elif z > mid + 0.5:
                L.set(X, ry, z, st(f"{roof}_stairs", facing="north", half="bottom", shape="straight", waterlogged="false"))
            else:
                L.set(X, ry, z, slab(roof if roof != "deepslate_tile" else "deepslate_tile", "bottom"))
            for y in range(eave + 1, ry):
                L.set(X, y, z, B(wall) if x in (0, SHED) else B(f"{roof}_planks" if not modern else "deepslate_tiles"))
        # windows high along the side walls
        if 2 <= x <= SHED - 2 and x % 3 == 0:
            for z in (zs, ze):
                L.set(X, eave - 1, z, B("glass"))
        # dark inside: trains appear and vanish behind the back wall
        if x <= 1:
            for z in range(z_lo, z_hi + 1):
                for y in range(-1, eave + 1):
                    L.set(X, y, z, B("black_concrete") if x == 1 else B(wall))
    # the front gable: wall above the doorways, a tall opening over each track
    fx = L.w - 1 - SHED
    for z in range(zs, ze + 1):
        for y in range(0, eave + 1):
            inside = any(zt <= z <= zt + 4 for zt in track_rows) and y <= bore_top
            if not inside:
                L.set(fx, y, z, B(wall))
    L.set(fx, eave, int(mid), B("chiseled_stone_bricks") if not modern else B("chiseled_polished_blackstone"))
    L.mark("clip", [-LINE_RUN, L.w - 3])
    up = [r["z"] for r in L.markers["tracks"] if r["role"] == "up"] or track_rows[:1]
    L.mark("line_end", [0, up[0]])
    return L


# ======================================================================== the looks
def halt_v2():
    sty = STYLE["country"]
    base = S.halt_old()
    W = 32
    t, off = town_side(base, 12, W)
    t = regrow(t, 25)
    rows = [("track", ("up", "steam_country", "west")), ("gap",), ("track", ("through", "steam_express", "east")),
            ("gap",), ("fence",)]
    # the town-side wooden platform z 9..11 comes from the base look; extend it over the margins
    for x in range(W):
        for z in range(9, 12):
            t.set(x, 0, z, st("stripped_spruce_log", axis="x") if z == 11 else B("spruce_planks"))
    tracks, plats, zend = yard(t, 12, rows, sty, 0, W - 1, 0, W - 1)
    plats = [(9, 3)]
    recs = finish_tracks(t, tracks, plats, 0, W - 1, sty)
    t.mark("arrival", [base.markers["gate_platform"][0] + off, 1, 10])
    t.mark("platform_zone", [0, 9, W - 1, t.d - 1])
    t.mark("zone_top", 8)
    for x in (0, W - 1):
        for z in range(9, 12):
            t.set(x, 1, z, st("spruce_fence"))
    return t, sty, (12, 22)


def side_canopy(t, W, gate_x, bridge):
    """The town-side platform's canopy (rows 11..14 in front of the station building), rebuilt whole.

    The one copied from the old look had glass skylights sticking out under a top-slab roof, trapdoors hanging
    off the posts, benches and an old water crane jammed against the posts (owner playtest 2026-12-21). Now: a
    dark oak roof on a stripped-log beam, carried by posts on the platform side with brackets under the beam,
    lanterns between the posts, and benches against the building wall facing the trains. The gate, the name
    board over it and the footbridge stair (bridge = its columns) are kept clear."""
    for x in range(W):
        for z in range(11, 15):
            for y in range(1, 7):
                t.set(x, y, z, AIR)
            t.set(x, 5, z, slab("dark_oak", "bottom"))
        t.set(x, 5, 14, st("stripped_dark_oak_log", axis="x"))
    posts = [x for x in range(3, W - 3, 6) if x not in bridge and abs(x - gate_x) > 2]
    for x in posts:
        for y in range(1, 5):
            t.set(x, y, 14, st("dark_oak_fence"))
        t.set(x, 4, 13, stairs("dark_oak", "south", "top"))     # bracket under the roof
    for x in range(6, W - 3, 6):
        if x not in bridge and abs(x - gate_x) > 2:
            t.set(x, 4, 12, lantern(True))
    # benches against the building, in pairs between posts, never in front of the gate or a door
    for x in range(4, W - 4, 6):
        for bx in (x, x + 1):
            if bx in bridge or abs(bx - gate_x) <= 3 or bx in posts:
                continue
            behind = t.get(bx, 1, 10)
            if behind is None or "door" in behind[0] or behind[0] == "air":
                continue
            t.set(bx, 1, 11, stairs("dark_oak", "north"))        # the sitter looks south, at the trains
    # name board over the gate, hung from the roof
    for x in range(gate_x - 2, gate_x + 3):
        t.set(x, 4, 11, B("dark_oak_planks") if abs(x - gate_x) == 2 else B("smooth_quartz"))


def station_v2():
    sty = STYLE["old"]
    base = S.station_old()
    W = 52
    t, off = town_side(base, 15, W)
    # Roomier than the first cut (owner playtest 2026-12-19: stairs, walkways and rails jammed together): the
    # side platform is 7 deep and the island 10, so each stair lands with a clear walk on both sides of it.
    t = regrow(t, 47, 19)
    for x in range(W):
        for z in range(11, 18):
            edge = z == 17
            t.set(x, 0, z, B("smooth_stone") if edge else B("polished_andesite") if (x // 2 + z) % 3 else B("andesite"))
            if z >= 15:
                for y in range(1, 6):
                    t.set(x, y, z, AIR)
    rows = [("track", ("up", "steam_express", "west")), ("platform", 10),
            ("track", ("down", "steam_express", "east")), ("gap",),
            ("track", ("through", "steam_country", "west")), ("gap",), ("fence",)]
    tracks, plats, zend = yard(t, 18, rows, sty, 0, W - 1, 1, W - 2)
    plats = [(11, 7)] + plats
    bx = base.markers["gate_platform"][0] + off + 5
    side_canopy(t, W, base.markers["gate_platform"][0] + off, set(range(bx - 1, bx + 4 + 7 + 2)))
    skip = footbridge(t, bx, 12, 28, [(12, None), (24, None)], sty)
    island_canopy(t, 23, 10, 2, W - 3, sty, skip)
    recs = finish_tracks(t, tracks, plats, 1, W - 2, sty)
    t.mark("arrival", [base.markers["gate_platform"][0] + off, 1, 12])
    t.mark("platform_zone", [0, 11, W - 1, t.d - 1])
    t.mark("zone_top", 12)
    return t, sty, (18, 43)


def city(tid, n_islands):
    sty = STYLE["tokyo"]
    base = S.station_modern()
    W = 72
    t, off = town_side(base, 20, W)
    # side platform z 14..19: drop the old train's screen panels, keep canopy and benches
    for x in range(W):
        t.set(x, 1, 19, AIR)
        t.set(x, 2, 19, AIR)
    rows = [("track", ("up" if n_islands <= 2 else "down", "emu_azure", "west"))]
    lines = ["emu_ember", "emu_azure", "emu_ember", "emu_azure"]
    roles = ["down" if n_islands <= 2 else "stop", "stop", "stop", "stop", "stop"]
    dirs = ["east", "west", "east", "west", "east"]
    k = 0
    for i in range(n_islands):
        rows.append(("platform", 8))
        rows.append(("track", (roles[k], lines[k % 4], dirs[k])))
        k += 1
        if i < n_islands - 1:
            rows.append(("gap",))
            rows.append(("track", (roles[k], lines[k % 4], dirs[k])))
            k += 1
    rows += [("gap",), ("fence",)]
    depth = 20 + sum(5 if r[0] == "track" else r[1] if r[0] == "platform" else 1 for r in rows)
    t = regrow(t, depth, 14)
    tracks, plats, zend = yard(t, 20, rows, sty, 0, W - 1, 1, W - 2)
    plats = [(14, 6)] + plats
    bx = base.markers["gate_platform"][0] + off + 8
    landings = [(14, None)] + [(p, None) for p, w in plats[1:]]
    last_island = plats[-1]
    skip = footbridge(t, bx, 14, last_island[0] + 5, landings, sty)
    for pz_, w in plats[1:]:
        island_canopy(t, pz_, w, 2, W - 3, sty, skip)
        for lx in (bx - 14, bx + 16):
            led_board(t, lx, 4, pz_ + w // 2)
    for lx in (bx - 14, bx + 16):
        led_board(t, lx, 4, 17)
    for k, v in list(t.c.items()):
        if v[0] == "yellow_concrete" and k[1] == 0:
            t.c[k] = S.pz("tactile_stop", facing="north")
    recs = finish_tracks(t, tracks, plats, 1, W - 2, sty, screen=True)
    t.mark("arrival", [base.markers["gate_platform"][0] + off, 1, 15])
    t.mark("platform_zone", [0, 14, W - 1, t.d - 1])
    t.mark("zone_top", 12)
    # overhead line masts on the back fence and between the paired tracks
    for mx in range(4, W - 2, 12):
        for y in range(1, 8):
            t.set(mx, y, t.d - 2, st("andesite_wall"))
    return t, sty, (20, zend - 3)


def station_tokyo():
    t, sty, zr = city("station_tokyo", 2)
    return t, sty, zr


def station_grand():
    t, sty, zr = city("station_grand", 3)
    t.id = "station_grand"
    return t, sty, zr


def station_metro():
    """Commuter station of the second continent's small towns (DESIGN-DOCUMENT §36): one island, two electric lines."""
    return city("station_metro", 1)


def train_shed(t, a, b, cols, x0, x1, eave=12, rise=5):
    """An iron and glass vault over rows a..b: blackstone ribs every 6 blocks on columns in the rows `cols`, glass
    between them and a slate ridge. It stands clear of the footbridge (its roof is at 11)."""
    import math
    prev = eave
    for z in range(a, b + 1):
        y = eave + round(rise * math.sin(math.pi * (z - a) / (b - a)))
        ridge = abs(z - (a + b) / 2) <= 1
        for x in range(x0, x1 + 1):
            rib = (x - x0) % 6 == 3 or x in (x0, x1)
            # each step of the curve is closed down to the last one
            for yy in range(min(y, prev + 1), y + 1) if y >= prev else range(y, prev):
                t.set(x, yy, z, B("polished_blackstone") if rib or z in (a, b) else B("deepslate_tiles") if ridge and yy == y
                      else B("glass"))
        prev = y
    for z in cols:
        for x in range(x0 + 3, x1, 6):
            for y in range(1, eave):
                if t.get(x, y, z) in (None, AIR):
                    t.set(x, y, z, st("polished_blackstone_wall", up="true"))
            for dx, face in ((-1, "east"), (1, "west")):
                t.set(x + dx, eave - 1, z, stairs("polished_blackstone", face, "top"))


def royal(tid, n_islands, W):
    """The kingdom's city stations (DESIGN-DOCUMENT §36c): the market town's brick hall and clock tower grown into a
    terminus, steam trains on both faces of every island and one glass vault per pair of tracks."""
    sty = STYLE["old"]
    base = S.station_old()
    t, off = town_side(base, 15, W)
    rows = [("track", ("up" if n_islands <= 2 else "down", "steam_express", "west"))]
    roles = ["down" if n_islands <= 2 else "stop", "stop", "stop", "stop", "stop"]
    dirs = ["east", "west", "east", "west", "east"]
    k = 0
    for i in range(n_islands):
        rows += [("platform", 10), ("track", (roles[k], "steam_express" if k % 2 == 0 else "steam_country", dirs[k]))]
        k += 1
        if i < n_islands - 1:
            rows += [("gap",), ("track", (roles[k], "steam_express", dirs[k]))]
            k += 1
    rows += [("gap",), ("fence",)]
    depth = 18 + sum(5 if r[0] == "track" else r[1] if r[0] == "platform" else 1 for r in rows)
    t = regrow(t, depth, 19)
    for x in range(W):
        for z in range(11, 18):
            t.set(x, 0, z, B("smooth_stone") if z == 17 else B("polished_andesite") if (x // 2 + z) % 3 else B("andesite"))
            if z >= 15:
                for y in range(1, 6):
                    t.set(x, y, z, AIR)
    tracks, plats, zend = yard(t, 18, rows, sty, 0, W - 1, 1, W - 2)
    plats = [(11, 7)] + plats
    gate_x = base.markers["gate_platform"][0] + off
    bx = gate_x + 5
    side_canopy(t, W, gate_x, set(range(bx - 1, bx + 13)))
    skip = footbridge(t, bx, 12, plats[-1][0] + 5, [(12, None)] + [(p + 1, None) for p, w in plats[1:]], sty)
    for p, w in plats[1:]:
        island_canopy(t, p, w, 2, W - 3, sty, skip)
    recs = finish_tracks(t, tracks, plats, 1, W - 2, sty)
    # One vault per island: from the platform canopy to the gap between the tracks, then gap to gap.
    a = 14
    for i in range(n_islands):
        b = 18 + 21 * i + 20
        train_shed(t, a, b, [b], 1, W - 2)
        a = b
    t.mark("arrival", [gate_x, 1, 12])
    t.mark("platform_zone", [0, 11, W - 1, t.d - 1])
    t.mark("zone_top", 12)
    return t, sty, (18, depth - 3)


def station_ducal():
    return royal("station_ducal", 2, 60)


def station_royal():
    return royal("station_royal", 3, 64)


# ---------------------------------------------------------------- the third continent (DESIGN-DOCUMENT §36e)
PZ = "projectzero:"
TEMPLE_FAMILIES = {                       # building material -> its counterpart in the temple towns, shape kept
    "deepslate_tile": PZ + "jade_roof_tile", "spruce": "mangrove", "dark_oak": "mangrove", "brick": PZ + "slate_roof_tile",
    "polished_blackstone": "mangrove", "mossy_stone_brick": "stone_brick"}
TEMPLE_BLOCKS = {
    "deepslate_tiles": PZ + "jade_roof_tiles", "bricks": "calcite", "spruce_planks": "calcite", "dark_oak_planks": PZ + "court_lacquer",
    "mossy_stone_bricks": "stone_bricks", "cobblestone": "stone_bricks", "cobblestone_wall": "stone_brick_wall",
    "polished_andesite": PZ + "limestone", "polished_blackstone": PZ + "court_lacquer", "chiseled_stone_bricks": PZ + "limestone",
    "lantern": PZ + "spirit_lantern", "polished_blackstone_wall": "mangrove_fence", "iron_bars": "iron_bars"}


def temple_state(s, y):
    n, p = s
    if ":" in n:
        return s
    if n == "dark_oak_planks" and y < 4:
        return "mangrove_planks", p
    if n in TEMPLE_BLOCKS:
        n = TEMPLE_BLOCKS[n]
        if n == "mangrove_fence":
            p = tuple((k, "true" if v in ("low", "tall") else "false" if v == "none" else v) for k, v in p if k != "up")
        return n, p
    if n.endswith("_log"):
        return "stripped_mangrove_log", p
    if y >= 4 and n in ("dark_oak_stairs", "dark_oak_slab", "spruce_stairs", "spruce_slab"):   # roofs and canopies
        return PZ + "slate_roof_tile" + n[n.rindex("_"):], p
    for shape in ("_stairs", "_slab", "_fence", "_door", "_trapdoor"):
        fam = TEMPLE_FAMILIES.get(n[:-len(shape)]) if n.endswith(shape) else None
        if fam and not (":" in fam and shape not in ("_stairs", "_slab")):
            return fam + shape, p
    return s


def swept_roofs(t):
    """The brick hall's flat pyramid and the tower's cap give way to roofs with raised corners (temples.py)."""
    hall = [(x, z) for (x, y, z), s in t.c.items() if s and y == 8 and s[0].startswith("deepslate_tile")]
    x0, x1 = min(x for x, z in hall), max(x for x, z in hall)
    z0, z1 = min(z for x, z in hall), max(z for x, z in hall)
    cx, cz = (x0 + x1) // 2, 7
    tower = {k: s for k, s in t.c.items() if abs(k[0] - cx) <= 2 and abs(k[2] - cz) <= 2 and 8 <= k[1] <= 16}
    for y in range(8, 20):
        for x in range(x0 - 2, x1 + 3):
            for z in range(z0 - 2, z1 + 1):
                if t.get(x, y, z) is not None:
                    t.set(x, y, z, AIR)
    G.roof(t, x0 - 1, z0 - 2, x1 + 1, z1 + 2, 8, PZ + "jade_roof_tile")
    t.c.update(tower)
    G.roof(t, cx - 5, cz - 5, cx + 5, cz + 5, 17, PZ + "jade_roof_tile")
    t.set(cx, 23, cz, AIR)


def temple(fn, hall=True):
    """A steam station for the temple towns: white walls, red timber, jade roofs, spirit lanterns (see build_all)."""
    def build():
        t, sty, zs = fn()
        if hall:
            swept_roofs(t)
        return t, sty, zs
    return build


BUILDERS = {"halt_v2": halt_v2, "station_v2": station_v2, "station_tokyo": station_tokyo,
            "station_grand": station_grand, "station_metro": station_metro,
            "station_ducal": station_ducal, "station_royal": station_royal,
            "halt_temple": temple(halt_v2, False), "station_temple": temple(station_v2),
            "station_monastery": temple(station_ducal), "station_sky": temple(station_royal)}
TEMPLES = ("halt_temple", "station_temple", "station_monastery", "station_sky")
TITLES = {"halt_v2": "Tier 1 halt: platform + through line", "station_v2": "Tier 2 station: side platform + island",
          "station_tokyo": "Tier 3 city station: 4 tracks, 2 islands, footbridge",
          "station_grand": "Tier 4 grand central: 6 tracks, 3 islands",
          "station_metro": "Continent 2 commuter station: 2 tracks, 1 island",
          "station_ducal": "Kingdom city station: 4 steam tracks, 2 islands",
          "station_royal": "Royal terminus: 6 steam tracks, 3 islands",
          "halt_temple": "Vale hamlet halt", "station_temple": "Temple town station",
          "station_monastery": "Monastery city station: 4 steam tracks", "station_sky": "Sky capital terminus: 6 steam tracks"}
# lot extension at each end: the tunnel (TUNNEL deep) plus an open run past the platforms (short / long lots)
TUNNEL = 10
# Both lots keep their old sizes so every town that fitted a station still does (a short lot 4 blocks longer an
# end lost the spawn halt on seed 42): the long lot gets the full TUNNEL, the short one ext - 2 (6 deep).
EXT_SHORT, EXT_LONG = 8, 20


def build_all():
    out = {}
    for tid, fn in BUILDERS.items():
        t, sty, (z_lo, z_hi) = fn()
        t.id = tid
        first = len(out)
        for ext, suffix in ((EXT_SHORT, ""), (EXT_LONG, "_long")):
            L = tunnel_ends(t, ext, sty, z_lo, z_hi)
            L.id = tid + suffix
            out[L.id] = (L, t)
        L = line_ends(t, sty, z_lo, z_hi)
        L.id = tid + "_main"
        out[L.id] = (L, t)
        if tid in TEMPLES:
            for L, _ in list(out.values())[first:]:
                L.c = {k: s and temple_state(s, k[1]) for k, s in L.c.items()}
    return out


def main():
    prev = None
    if "--preview" in sys.argv:
        prev = Path(sys.argv[sys.argv.index("--preview") + 1])
        prev.mkdir(parents=True, exist_ok=True)
    sizes = {}
    for lid, (L, base) in build_all().items():
        n = L.write(OUT)
        tr = L.markers["tracks"]
        sizes[lid] = (L.w, L.d)
        print(f"{lid}: {L.w}x{L.d}, y {L.ymin}..{L.ymax}, {len(tr)} tracks, {len(L.markers['seats'])} seats, {n} bytes")
        if prev and not lid.endswith("_long"):
            preview(L, prev / f"{lid}.png", title=f"{TITLES[lid.replace('_main', '')]}  ({L.w}x{L.d})")
            # with every stopping train in, as players will see it
            shown = Template(L.id, L.w, L.d, L.ymin, L.ymax)
            shown.c = dict(L.c)
            for r in tr:
                if r["role"] == "through":
                    continue
                cons = T.build(r["consist"])
                shown.c.update(place_consist(None, cons, r["z"], r["stop"], r["dir"]))
            preview(shown, prev / f"{lid}_trains.png", title=f"{TITLES[lid.replace('_main', '')]}, trains in")
    print("SIZES", sizes)


if __name__ == "__main__":
    main()
