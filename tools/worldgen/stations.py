"""Train station templates (DESIGN-DOCUMENT §16f), written as data for StationTemplate.java.

Three looks, picked by civilization tier (TrainStationLayout / BuildingRecipes):
  halt_old        Tier 1   country halt: timber depot, one ticket window, wooden platform, tank engine + 1 coach
  station_old     Tier 2   old film-era brick terminal: clock tower, booking hall with two ticket windows,
                           iron-and-glass platform canopy, steam locomotive + tender + 2 coaches
  station_modern  Tier 3-4 modern station: glass concourse, ticket machines + staffed ticket office,
                           automatic fare gates, platform screen panels, overhead wires, a two-car electric train

Every look keeps the seat counts the ticket code expects (8 halt, 16 station). Markers carry the NPC posts,
gate, seats and platform zone, so the Java side never hard-codes a coordinate.

Run:  python tools/worldgen/stations.py [--preview OUT_DIR]
"""
import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))
from stationkit import Template, st, AIR, preview  # noqa: E402

OUT = Path("src/main/resources/data/projectzero/stations")


# Block families whose stairs and slabs are not named "<block>_stairs" / "<block>_slab" in vanilla, and blocks
# with no stairs or slab at all (the full block stands in). The game logged "block not found" for these and
# placed air, which left holes in portals and engines (owner playtest 2026-12-21).
_PARTIAL_NAME = {"mossy_stone_bricks": "mossy_stone_brick", "stone_bricks": "stone_brick", "bricks": "brick",
                 "end_stone_bricks": "end_stone_brick", "nether_bricks": "nether_brick", "mud_bricks": "mud_brick",
                 "polished_blackstone_bricks": "polished_blackstone_brick", "deepslate_bricks": "deepslate_brick",
                 "deepslate_tiles": "deepslate_tile", "quartz_block": "quartz", "purpur_block": "purpur"}
_NO_PARTIAL = ("_terracotta", "_concrete", "_wool")


def _partial(mat):
    return _PARTIAL_NAME.get(mat, mat)


def stairs(mat, facing, half="bottom", shape="straight"):
    if mat.endswith(_NO_PARTIAL) or mat == "terracotta":
        return st(mat)
    return st(_partial(mat) + "_stairs", facing=facing, half=half, shape=shape, waterlogged="false")


def slab(mat, typ="bottom"):
    if mat.endswith(_NO_PARTIAL) or mat == "terracotta":
        return st(mat)
    return st(_partial(mat) + "_slab", type=typ, waterlogged="false")


def lantern(hanging=True):
    return st("lantern", hanging=hanging, waterlogged="false")


def light(level=13):
    return st("light", level=level, waterlogged="false")


def rail():
    return st("rail", shape="east_west", waterlogged="false")


def door(mat, facing, half, open_=False, hinge="left"):
    return st(mat + "_door", facing=facing, half=half, hinge=hinge, open=open_, powered="false")


def trapdoor(mat, facing, half="top", open_=False):
    return st(mat + "_trapdoor", facing=facing, half=half, open=open_, powered="false", waterlogged="false")


B = st  # plain block shorthand: B("bricks")


# ======================================================================== shared track pieces
def trench(t, x0, x1, zt, ballast="gravel", wall="stone_bricks", back=None):
    """5-wide track bed z = zt..zt+4, rails at y-1 on zt+1 and zt+3, ballast at y-2; open on the far side (zt+5, zt+6)."""
    for x in range(x0, x1 + 1):
        for z in range(zt, zt + 5):
            t.set(x, -2, z, B(ballast))
            t.set(x, -1, z, AIR)
            t.set(x, 0, z, AIR)
            t.set(x, -3, z, B("stone"))
        t.set(x, -1, zt + 1, rail())
        t.set(x, -1, zt + 3, rail())
        for y in (-3, -2, -1):
            t.set(x, y, zt - 1, B(wall))      # platform face
        # far side stays open, so the train stands on its rails in plain view instead of in a slot:
        # a gravel cess at track level, one grassy step, then ground level (zt + 7)
        t.set(x, -3, zt + 5, B("stone"))
        t.set(x, -2, zt + 5, B(ballast))
        t.set(x, -1, zt + 5, AIR)
        t.set(x, 0, zt + 5, AIR)
        t.set(x, -3, zt + 6, B("stone"))
        t.set(x, -2, zt + 6, B("dirt"))
        t.set(x, -1, zt + 6, B("grass_block"))
        t.set(x, 0, zt + 6, AIR)


def buffer_stop(t, x, zt, beam="red_concrete", frame="polished_blackstone", inward="east"):
    zc = zt + 2
    for z in (zc - 1, zc, zc + 1):
        t.set(x, -1, z, B(frame))
        t.set(x, 0, z, B(beam))
    t.set(x, 1, zc, lantern(False))


def wheel_pair(t, x, y, z, mat, facing_east_first=True):
    """A 2x2 round wheel seen from the side, lower-left cell at (x, y)."""
    t.set(x, y + 1, z, stairs(mat, "east", "bottom"))
    t.set(x + 1, y + 1, z, stairs(mat, "west", "bottom"))
    t.set(x, y, z, stairs(mat, "east", "top"))
    t.set(x + 1, y, z, stairs(mat, "west", "top"))


# ======================================================================== old rolling stock
def steam_loco(t, x0, zt, body="dark_prismarine", band="waxed_cut_copper", big=True):
    """Tender steam locomotive, smokebox at x0+1 facing local west. 12 long (big) or 9 long (tank engine)."""
    zc = zt + 2
    zs = range(zt, zt + 5)
    n = 12 if big else 9
    xe = x0 + n - 1
    # frame & buffer beam
    # the engine's front, facing west: column 0 is the left as seen from the track ahead, which is z = zt
    for c in range(5):
        t.set(x0, 0, zt + c, pz("loco_front", col=c, row=0, facing="west"))
    for c in (0, 4):
        t.set(x0, 1, zt + c, pz("loco_front", col=c, row=1, facing="west"))
    for x in range(x0 + 1, xe + 1):
        t.set(x, -1, zc, B("polished_blackstone"))
        for z in (zt + 1, zc, zt + 3):
            t.set(x, 0, z, B("polished_blackstone"))
    # wheels on both sides
    drivers = [x0 + 3, x0 + 5, x0 + 7] if big else [x0 + 2, x0 + 4]
    for z, outer in ((zt, "north"), (zt + 4, "south")):
        bogie(t, x0 + 1, z, outer)                                  # leading truck
        for dx in drivers:
            driving_wheel(t, dx, -1, z, outer)
        for dx in ((10,) if big else (6, 7)):                       # trailing truck under the cab
            bogie(t, x0 + dx, z, outer)
    for z in (zt, zt + 4):
        for x in range(x0 + 1, xe + 1):
            if t.get(x, 0, z) is None:
                # a full frame block, so the bogies and wheels below meet the engine (a top slab left them
                # floating half a block under it, owner playtest 2026-12-19)
                t.set(x, 0, z, B("polished_blackstone"))
            if x <= (x0 + 8 if big else x0 + 4):
                t.set(x, 1, z, slab("polished_blackstone", "bottom"))    # running board
    # boiler
    bx1 = x0 + 7 if big else x0 + 4
    for x in range(x0 + 1, bx1 + 1):
        smoke = x == x0 + 1
        m = "polished_blackstone" if smoke else body
        for z in (zt + 1, zc, zt + 3):
            for y in (1, 2, 3):
                t.set(x, y, z, B(m))
        t.set(x, 3, zt + 1, stairs(m, "south", "bottom"))
        t.set(x, 3, zt + 3, stairs(m, "north", "bottom"))
        t.set(x, 1, zt + 1, stairs(m, "south", "top"))
        t.set(x, 1, zt + 3, stairs(m, "north", "top"))
    for bx in ((x0 + 4, x0 + 7) if big else (x0 + 3,)):          # brass boiler bands
        for z in (zt + 1, zc, zt + 3):
            for y in (1, 2, 3):
                corner = z != zc and y != 2
                t.set(bx, y, z, stairs(band, "south" if z == zt + 1 else "north", "bottom" if y == 3 else "top")
                      if corner else B(band))
    for c in (1, 2, 3):                                             # smokebox door, headlamp on top
        for y in (1, 2, 3):
            t.set(x0 + 1, y, zt + c, pz("loco_front", col=c, row=y, facing="west"))
    t.set(x0 + 2, 4, zc, B("polished_blackstone_wall"))         # chimney
    t.set(x0 + 2, 5, zc, B("polished_blackstone"))
    t.set(x0 + 2, 6, zc, slab("polished_blackstone", "bottom"))
    t.set(x0 + 5 if big else x0 + 4, 4, zc, slab(band, "bottom"))  # brass dome
    t.set(x0 + 7 if big else x0 + 3, 4, zc, st("lightning_rod", facing="up", powered="false", waterlogged="false"))
    if not big:  # side tanks of the tank engine
        for x in range(x0 + 2, x0 + 5):
            for z in (zt, zt + 4):
                t.set(x, 1, z, B(body))
                t.set(x, 2, z, slab(body, "bottom"))
    # cab: its front wall is the boiler's end with everything the crew works (loco_cab), two blocks of floor to stand
    # on, a doorway on both sides at platform height, and behind it the coal (tender, or the tank engine's bunker)
    cx0 = xe - 3
    step = cx0 + 2                                                  # the column with the side doorways
    for x in range(cx0, xe + 1):
        inner = cx0 < x < xe
        for z in zs:
            side = z in (zt, zt + 4)
            # the cab floor stops at the last driving wheel: its top quarters stand in this row, and covering
            # them drew that wheel half missing (owner playtest 2026-12-21)
            below = t.get(x, 0, z)
            if not (below and "loco_wheel" in below[0]):
                t.set(x, 0, z, B("spruce_planks") if inner and not side else B("polished_blackstone"))
            for y in (1, 2, 3, 4):
                if side:
                    gap = inner and (y in (2, 3) or y == 1 and x == step)
                    t.set(x, y, z, AIR if gap else B(body))
                elif inner:
                    t.set(x, y, z, slab("spruce", "top") if y == 4 else AIR)      # boarded ceiling
                elif x == cx0 and y <= 3:
                    # the crew looks west: column 0 of the controls, the driver's left, is the +z side
                    t.set(x, y, z, pz("loco_cab", col=zt + 3 - z, row=y - 1, facing="west", on="false"))
                elif x == xe and y in (2, 3):
                    t.set(x, y, z, AIR if big else st("glass_pane") if y == 3 else B(body))
                else:
                    t.set(x, y, z, B(body))
            t.set(x, 5, z, slab(body, "bottom") if side else B(body))
        t.set(x, 5, zc, B(body))
        t.set(x, 6, zc, slab(body, "bottom"))
    t.set(step, 4, zc, lantern(True))
    t.set(xe, 1, zc, B("coal_block"))
    for z in zs:
        t.set(xe, 0, z, B("red_concrete") if not big else t.get(xe, 0, z))
    return xe


def tender(t, x0, zt, body="dark_prismarine", band="waxed_cut_copper"):
    zc = zt + 2
    for x in range(x0, x0 + 5):
        for z in range(zt, zt + 5):
            t.set(x, 0, z, B("polished_blackstone"))
            t.set(x, 1, z, B(body))
            t.set(x, 2, z, (B(band) if z in (zt, zt + 4) and x in (x0, x0 + 4) else B(body))
                  if z in (zt, zt + 4) or x in (x0, x0 + 4) else B("coal_block"))
            t.set(x, 3, z, slab(body, "bottom") if z in (zt, zt + 4) or x in (x0, x0 + 4) else slab("blackstone"))
        for z, outer in ((zt, "north"), (zt + 4, "south")):
            if x in (x0 + 1, x0 + 3):
                bogie(t, x, z, outer)
            else:
                t.set(x, -1, z, AIR)
        t.set(x, -1, zc, B("polished_blackstone"))
    t.set(x0 + 2, 3, zc, B("coal_block"))
    return x0 + 4


def pz(name, **props):
    """A Project Zero train part (tools/textures/train_parts.py)."""
    return st("projectzero:" + name, **props)


def bogie(t, x, z, outer):
    t.set(x, -1, z, pz("train_bogie", facing=outer))


def driving_wheel(t, x, y, z, outer):
    """2x2 spoked driving wheel (loco_wheel quarters), lower cells at y, columns x and x+1.
    The quarter names are as seen from outside, so 'left' is east on the north side and west on the south side."""
    west, east = ("right", "left") if outer == "north" else ("left", "right")
    t.set(x, y + 1, z, pz("loco_wheel", facing=outer, part="high_" + west))
    t.set(x + 1, y + 1, z, pz("loco_wheel", facing=outer, part="high_" + east))
    t.set(x, y, z, pz("loco_wheel", facing=outer, part="low_" + west))
    t.set(x + 1, y, z, pz("loco_wheel", facing=outer, part="low_" + east))


def old_coach(t, x0, zt, n, seat_xs, seats_a, seats_b, door_dx,
              lower="mangrove_planks", upper="birch_planks", trim="stripped_dark_oak_log",
              roof="polished_deepslate", seat_mat="dark_oak"):
    """Teak-panelled saloon coach, n long (12 or 14), drawn after old film-era carriages but our own.

    x0 / xe   end walls with a window over the gangway
    x0+1/xe-1 vestibules: hinged doors on both sides
    x0+2/xe-2 glazed partitions with an open doorway on the aisle
    x0+3..    the saloon: two bays per side, plush seats facing each other over a table by the window,
              brass luggage racks above, lamps over the tables, carpet down the aisle.
    A 14-long coach has a luggage corner after the saloon. Always 4 seats per side (8 per coach).
    seat_xs, door_dx and the colour arguments are kept for older callers; the layout no longer uses them.
    """
    zc = zt + 2
    xe = x0 + n - 1
    vest = (x0 + 1, xe - 1)
    parts = (x0 + 2, xe - 2)
    for x in range(x0, xe + 1):
        # under-frame: bogies under each end, a dark solebar between, centre sill
        bog = x in (x0 + 1, x0 + 2, xe - 2, xe - 1)
        for z, outer in ((zt, "north"), (zt + 4, "south")):
            if bog:
                bogie(t, x, z, outer)
            else:
                t.set(x, -1, z, slab("dark_oak", "top"))
        t.set(x, -1, zc, B("polished_deepslate"))
        for z in range(zt, zt + 5):
            t.set(x, 0, z, B("dark_oak_planks") if z in (zt, zt + 4) or x in (x0, xe) else B("spruce_planks"))
        end = x in (x0, xe)
        for z in range(zt, zt + 5):
            side = z in (zt, zt + 4)
            if not (side or end):
                for y in (1, 2, 3):
                    t.set(x, y, z, AIR)
                continue
            t.set(x, 1, z, pz("coach_panel_teak"))
            solid = x in parts or (end and z != zc)
            t.set(x, 2, z, pz("coach_panel_teak") if solid else pz("coach_window"))
            t.set(x, 3, z, pz("coach_panel_teak"))
        # roof: curved sides and a raised clerestory with its own little lights
        t.set(x, 4, zt, slab(roof, "bottom"))
        t.set(x, 4, zt + 4, slab(roof, "bottom"))
        for z in (zt + 1, zc, zt + 3):
            t.set(x, 4, z, B(roof))
        t.set(x, 5, zc, slab(roof, "bottom"))
    # vestibule doors (closed; a hunter opens them like any door)
    for vx in vest:
        for y, half in ((1, "lower"), (2, "upper")):
            t.set(vx, y, zt, door("spruce", "south", half))
            t.set(vx, y, zt + 4, door("spruce", "north", half))
        t.set(vx, 3, zc, lantern(True))
    # partitions between the vestibules and the saloon
    for px in parts:
        for z in (zt + 1, zt + 3):
            t.set(px, 1, z, pz("coach_panel_teak"))
            t.set(px, 2, z, pz("coach_window"))
            t.set(px, 3, z, pz("coach_panel_teak"))
        t.set(px, 3, zc, pz("coach_panel_teak"))
    # saloon: two facing bays per side (seat looking east, table, seat looking west)
    for x in range(x0 + 1, xe):
        t.set(x, 1, zc, st("red_carpet"))
    for bay in (x0 + 3, x0 + 6):
        for z, look_in, sl in ((zt + 1, "south", seats_a), (zt + 3, "north", seats_b)):
            t.set(bay, 1, z, pz("coach_seat", facing="east"))
            t.set(bay + 1, 1, z, pz("coach_table", facing=look_in))
            t.set(bay + 2, 1, z, pz("coach_seat", facing="west"))
            sl.append([bay, 1, z, "east"])
            sl.append([bay + 2, 1, z, "west"])
            for rx in (bay, bay + 1, bay + 2):
                t.set(rx, 3, z, pz("luggage_rack", facing=look_in))
        t.set(bay + 1, 3, zc, lantern(True))
    # a 14-long coach keeps a luggage corner after the saloon
    for x in range(x0 + 9, xe - 2):
        t.set(x, 1, zt + 1, st("barrel", facing="up", open="false"))
        t.set(x, 1, zt + 3, st("chest", facing="north", type="single", waterlogged="false"))
        t.set(x, 3, zt + 1, pz("luggage_rack", facing="south"))
        t.set(x, 3, zt + 3, pz("luggage_rack", facing="north"))
    # gangway bellows on the end walls
    for x, dx in ((x0, -1), (xe, 1)):
        t.set(x, 1, zc, B("black_wool"))
    return xe


def coupling(t, x, zt):
    t.set(x, 0, zt + 2, st("chain", axis="x", waterlogged="false"))


# ======================================================================== Tier 2: old film-era station
def station_old():
    W, D = 47, 24
    t = Template("station_old", W, D, -3, 19)
    ZT = 15                     # trench z 15..19
    # ---- ground everywhere
    for x in range(W):
        for z in range(D):
            t.set(x, 0, z, B("grass_block"))
    # forecourt: cobbles with a granite border
    for x in range(W):
        for z in range(0, 11):
            border = z == 0 or x in (0, W - 1)
            t.set(x, 0, z, B("polished_andesite") if border else
                  B("stone_bricks") if (x + z) % 5 else B("cobblestone"))
    # platform
    for x in range(W):
        for z in range(11, ZT):
            edge = z == ZT - 1
            t.set(x, 0, z, B("smooth_stone") if edge else B("polished_andesite") if (x // 2 + z) % 3 else B("andesite"))
    trench(t, 0, W - 1, ZT)
    # back retaining wall + hedge
    for x in range(W):
        t.set(x, 0, ZT + 7, B("stone_bricks"))
        t.set(x, 1, ZT + 7, B("stone_brick_wall"))
        t.set(x, 0, ZT + 8, B("grass_block"))
        t.set(x, 1, ZT + 8, st("azalea_leaves", persistent="true", distance=1, waterlogged="false")
              if x % 7 else st("flowering_azalea_leaves", persistent="true", distance=1, waterlogged="false"))
    for x in (0, W - 1):
        buffer_stop(t, x, ZT)

    # ---- station building x 11..35, z 3..10
    X0, X1, Z0, Z1 = 11, 35, 3, 10
    TOP = 6
    for x in range(X0, X1 + 1):
        for z in range(Z0, Z1 + 1):
            t.set(x, 0, z, B("polished_andesite") if (x + z) % 2 else B("polished_deepslate"))
            wall = x in (X0, X1) or z in (Z0, Z1)
            for y in range(1, TOP + 1):
                if wall:
                    quoin = x in (X0, X1, 19, 27) and z in (Z0, Z1)
                    m = "stone_bricks" if (y == 1 or quoin or y == TOP) else "bricks"
                    t.set(x, y, z, B(m))
                else:
                    t.set(x, y, z, AIR)
            t.set(x, TOP + 1, z, B("dark_oak_planks") if not wall else B("stone_bricks"))
    # cornice ring
    for x in range(X0 - 1, X1 + 2):
        t.set(x, TOP + 1, Z0 - 1, stairs("stone_brick", "south", "top"))
        t.set(x, TOP + 1, Z1 + 1, stairs("stone_brick", "north", "top"))
    for z in range(Z0, Z1 + 1):
        t.set(X0 - 1, TOP + 1, z, stairs("stone_brick", "east", "top"))
        t.set(X1 + 1, TOP + 1, z, stairs("stone_brick", "west", "top"))
    # hipped slate roof
    for k in range(0, 4):
        y = TOP + 2 + k
        xa, xb, za, zb = X0 + k, X1 - k, Z0 + k, Z1 - k
        if za > zb:
            break
        for x in range(xa, xb + 1):
            for z in range(za, zb + 1):
                if z == za:
                    t.set(x, y, z, stairs("deepslate_tile", "south"))
                elif z == zb:
                    t.set(x, y, z, stairs("deepslate_tile", "north"))
                elif x == xa:
                    t.set(x, y, z, stairs("deepslate_tile", "east"))
                elif x == xb:
                    t.set(x, y, z, stairs("deepslate_tile", "west"))
                else:
                    t.set(x, y, z, B("deepslate_tiles"))
    # windows: tall arched, front and back
    for z in (Z0, Z1):
        for wx in (13, 15, 17, 29, 31, 33):
            for y in (2, 3, 4):
                t.set(wx, y, z, st("glass_pane"))
            t.set(wx, 5, z, stairs("stone_brick", "south" if z == Z0 else "north", "top"))
            t.set(wx, 1, z, B("stone_bricks"))
    # central pavilion + clock tower x 20..26
    PX0, PX1 = 20, 26
    for x in range(PX0, PX1 + 1):
        for y in range(TOP + 1, TOP + 4):
            t.set(x, y, Z0 - 1, B("bricks") if x not in (PX0, PX1) else B("stone_bricks"))
    for x in range(PX0, PX1 + 1):
        t.set(x, TOP + 4, Z0 - 1, stairs("stone_brick", "south", "bottom"))
    # pediment over the entrance
    for k, x in enumerate(range(PX0, PX1 + 1)):
        h = min(k, PX1 - x)
        for y in range(TOP + 4, TOP + 5 + h):
            t.set(x, y, Z0 - 1, B("stone_bricks"))
        t.set(x, TOP + 5 + h, Z0 - 1, stairs("stone_brick", "east" if x < 23 else "west" if x > 23 else "south"))
    # tower 5x5 at x 21..25, z 5..9
    TX0, TX1, TZ0, TZ1 = 21, 25, 5, 9
    for y in range(TOP + 2, TOP + 11):
        for x in range(TX0, TX1 + 1):
            for z in range(TZ0, TZ1 + 1):
                edge = x in (TX0, TX1) or z in (TZ0, TZ1)
                corner = x in (TX0, TX1) and z in (TZ0, TZ1)
                t.set(x, y, z, B("stone_bricks" if corner else "bricks") if edge else AIR)
    CY = TOP + 7
    for (fx, fz, fac) in ((23, TZ0, "north"), (23, TZ1, "south"), (TX0, 7, "west"), (TX1, 7, "east")):
        # clock face 3x3: cream dial, dark hands
        for a in (-1, 0, 1):
            for b in (-1, 0, 1):
                if fac in ("north", "south"):
                    p = (fx + a, CY + b, fz)
                else:
                    p = (fx, CY + b, fz + a)
                t.set(*p, B("smooth_quartz") if (a, b) != (0, 0) else B("gold_block"))
        if fac in ("north", "south"):
            t.set(fx, CY + 1, fz, B("black_concrete"))
            t.set(fx + 1, CY, fz, B("black_concrete"))
        else:
            t.set(fx, CY + 1, fz, B("black_concrete"))
            t.set(fx, CY, fz + 1, B("black_concrete"))
    # belfry openings + cornice + pyramid roof + finial
    for y in (TOP + 9,):
        for x in (22, 24):
            t.set(x, y, TZ0, st("iron_bars"))
            t.set(x, y, TZ1, st("iron_bars"))
        for z in (6, 8):
            t.set(TX0, y, z, st("iron_bars"))
            t.set(TX1, y, z, st("iron_bars"))
    t.set(23, TOP + 8, 7, st("bell", attachment="ceiling", facing="north", powered="false"))
    t.set(23, TOP + 9, 7, B("dark_oak_planks"))
    yT = TOP + 11
    for x in range(TX0 - 1, TX1 + 2):
        t.set(x, yT, TZ0 - 1, stairs("stone_brick", "south", "top"))
        t.set(x, yT, TZ1 + 1, stairs("stone_brick", "north", "top"))
    for z in range(TZ0, TZ1 + 1):
        t.set(TX0 - 1, yT, z, stairs("stone_brick", "east", "top"))
        t.set(TX1 + 1, yT, z, stairs("stone_brick", "west", "top"))
    for k in range(3):
        y = yT + k
        for x in range(TX0 + k, TX1 - k + 1):
            for z in range(TZ0 + k, TZ1 - k + 1):
                f = ("south" if z == TZ0 + k else "north" if z == TZ1 - k else "east" if x == TX0 + k
                     else "west" if x == TX1 - k else None)
                t.set(x, y, z, stairs("deepslate_tile", f) if f else B("deepslate_tiles"))
    t.set(23, yT + 3, 7, B("deepslate_tiles"))
    t.set(23, yT + 4, 7, st("lightning_rod", facing="up", powered="false", waterlogged="false"))
    # entrance arch x 22..24
    for x in (22, 23, 24):
        for y in (1, 2, 3):
            t.set(x, y, Z0, AIR)
    t.set(22, 3, Z0, stairs("stone_brick", "east", "top"))
    t.set(24, 3, Z0, stairs("stone_brick", "west", "top"))
    t.set(21, 1, Z0, B("chiseled_stone_bricks"))
    t.set(25, 1, Z0, B("chiseled_stone_bricks"))
    # iron-and-glass porte-cochere over the forecourt
    for x in range(20, 27):
        for z in range(0, 3):
            t.set(x, 4, z, slab("dark_oak", "top") if (x + z) % 3 else B("glass"))
        t.set(x, 4, Z0 - 1, slab("dark_oak", "top"))
    for x in (20, 26):
        for y in (1, 2, 3):
            t.set(x, y, 0, B("polished_blackstone_wall"))
        t.set(x, 3, 1, stairs("polished_blackstone", "north", "top"))
    t.set(23, 3, 1, lantern(True))

    # ---- interior: booking office (west), hall, waiting room (east)
    OFF = 17                       # office partition x
    for z in range(Z0 + 1, Z1):
        for y in range(1, 5):
            t.set(OFF, y, z, B("dark_oak_planks"))
        t.set(OFF, 5, z, stairs("dark_oak", "east", "top"))
    sellers = []
    for wz in (5, 8):
        t.set(OFF, 1, wz, slab("dark_oak", "top"))            # counter
        t.set(OFF, 2, wz, AIR)                                # the window
        t.set(OFF, 3, wz, B("stripped_dark_oak_log") if False else st("iron_bars"))
        t.set(OFF, 2, wz - 1, st("iron_bars"))
        t.set(OFF, 2, wz + 1, st("iron_bars"))
        t.set(OFF + 1, 1, wz, slab("dark_oak", "top") if False else AIR)
        t.set(OFF - 1, 1, wz, AIR)
        sellers.append([OFF - 1, 1, wz])
        t.set(OFF, 4, wz, B("gold_block") if False else st("lantern", hanging="false", waterlogged="false")) if False else None
    # office door (staff) at the back corner
    t.set(OFF, 1, 9, door("dark_oak", "east", "lower"))
    t.set(OFF, 2, 9, door("dark_oak", "east", "upper"))
    # office furniture
    for z in (4, 6, 7, 9):
        t.set(X0 + 1, 1, z, B("bookshelf"))
        t.set(X0 + 1, 2, z, B("bookshelf"))
    t.set(X0 + 1, 1, 5, B("barrel") if False else st("barrel", facing="up", open="false"))
    t.set(X0 + 3, 1, 4, B("iron_block"))                   # the safe
    t.set(X0 + 3, 1, 7, st("lectern", facing="east", has_book="false", powered="false"))
    t.set(14, 5, 6, lantern(True))
    # hall chandeliers + benches
    for cx in (21, 25):
        t.set(cx, 6, 6, st("chain", axis="y", waterlogged="false"))
        t.set(cx, 5, 6, lantern(True))
    for bx in (20, 21, 25, 26):
        t.set(bx, 1, 8, stairs("dark_oak", "south"))
    t.set(23, 6, 8, lantern(True))
    t.set(19, 4, 4, light(12))
    t.set(27, 4, 8, light(12))
    # waiting room partition x 29 with an open arch
    for z in range(Z0 + 1, Z1):
        for y in range(1, 5):
            t.set(29, y, z, B("dark_oak_planks") if z not in (6, 7) or y > 3 else AIR)
    for bx in range(31, 35):
        t.set(bx, 1, 4, stairs("dark_oak", "north"))
        t.set(bx, 1, 9, stairs("dark_oak", "south"))
    t.set(33, 1, 6, st("barrel", facing="up", open="false"))
    t.set(33, 2, 6, st("potted_fern"))
    t.set(32, 5, 6, lantern(True))
    # newsstand in the hall
    t.set(28, 1, 4, st("barrel", facing="north", open="false"))
    t.set(28, 2, 4, trapdoor("spruce", "south", "bottom"))

    # ---- back wall: the ticket barrier
    GX = 23
    t.set(GX, 3, Z1, B("chiseled_stone_bricks"))
    for y in (1, 2):
        t.set(GX - 1, y, Z1, B("stone_bricks"))
        t.set(GX + 1, y, Z1, B("stone_bricks"))
    t.gate_cell(GX, 1, Z1, door("iron", "south", "lower"), door("iron", "south", "lower", True))
    t.gate_cell(GX, 2, Z1, door("iron", "south", "upper"), door("iron", "south", "upper", True))
    # inspector's lectern + rope rail inside
    t.set(GX + 1, 1, Z1 - 1, st("lectern", facing="west", has_book="false", powered="false"))
    t.mark("guard", [GX - 1, 1, Z1 - 1])
    t.mark("gate_town", [GX, 1, Z1 - 1])
    t.mark("gate_platform", [GX, 1, Z1 + 1])

    # ---- side yards (beside the building) fenced from the platform
    for x in list(range(0, X0)) + list(range(X1 + 1, W)):
        t.set(x, 1, Z1, B("bricks"))
        t.set(x, 2, Z1, st("iron_bars"))
        t.set(x, 3, Z1, st("iron_bars"))
    for x in (0, W - 1):
        for z in range(Z1 + 1, ZT):
            t.set(x, 1, z, st("iron_bars"))
            t.set(x, 2, z, st("iron_bars"))
    for (lx, lz) in ((3, 2), (8, 2), (38, 2), (43, 2), (13, 1), (33, 1)):
        t.set(lx, 1, lz, B("polished_blackstone_wall"))
        t.set(lx, 2, lz, B("polished_blackstone_wall"))
        t.set(lx, 3, lz, lantern(False))
    # cab stand: a waiting carriage cart and horse trough
    for x in (4, 5, 6):
        t.set(x, 1, 6, st("hay_block", axis="x"))
    t.set(4, 1, 8, st("cauldron"))
    t.set(41, 1, 6, st("barrel", facing="up", open="false"))
    t.set(42, 1, 6, st("barrel", facing="up", open="false"))
    t.set(41, 2, 6, st("chest", facing="north", type="single", waterlogged="false"))
    for (px, pz) in ((2, 5), (9, 8), (37, 8), (44, 5)):
        t.set(px, 1, pz, st("azalea_leaves", persistent="true", distance=1, waterlogged="false"))

    # ---- platform canopy z 11..14
    for x in range(1, W - 1):
        for z in range(11, ZT):
            t.set(x, 5, z, B("glass") if (x % 4 == 0 and z in (12, 13)) else slab("dark_oak", "top"))
        t.set(x, 4, ZT - 1, trapdoor("dark_oak", "north", "top", True) if x % 2 else AIR)
    for cx in (5, 11, 17, 29, 35, 41):
        for y in range(1, 5):
            t.set(cx, y, 13, B("polished_blackstone_wall"))
        t.set(cx, 4, 12, stairs("polished_blackstone", "south", "top"))
        t.set(cx, 4, 14, stairs("polished_blackstone", "north", "top"))
    for lx in (8, 14, 20, 26, 32, 38):
        t.set(lx, 4, 12, lantern(True))
    # platform furniture
    for bx in (7, 8, 26, 27, 38, 39):
        t.set(bx, 1, 12, stairs("dark_oak", "north"))       # sitter looks south at the train
    t.set(31, 1, 12, st("barrel", facing="up", open="false"))
    t.set(32, 1, 12, st("barrel", facing="up", open="false"))
    t.set(31, 2, 12, st("chest", facing="south", type="single", waterlogged="false"))
    t.set(32, 2, 12, trapdoor("spruce", "north", "bottom"))
    # water crane by the tender
    for y in (1, 2, 3):
        t.set(16, y, 12, B("polished_blackstone_wall"))
    t.set(16, 4, 12, B("polished_blackstone"))
    t.set(16, 4, 13, B("polished_blackstone_wall"))
    t.set(16, 4, 14, B("polished_blackstone_wall"))
    # name board hanging over the gate
    for x in (21, 22, 23, 24, 25):
        t.set(x, 4, 11, B("dark_oak_planks") if x in (21, 25) else B("smooth_quartz"))

    # ---- the train: steam locomotive + tender + two coaches (16 seats)
    sa, sb = [], []
    xe = steam_loco(t, 1, ZT)
    coupling(t, xe + 1, ZT)
    xe = tender(t, xe + 2, ZT)
    coupling(t, xe + 1, ZT)
    xe = old_coach(t, xe + 2, ZT, 12, (2, 3, 7, 8), sa, sb, door_dx=5)
    coupling(t, xe + 1, ZT)
    xe = old_coach(t, xe + 2, ZT, 12, (2, 3, 7, 8), sa, sb, door_dx=5)
    assert xe < W - 1, xe

    t.mark("track_z", ZT)
    t.mark("ticket_masters", sellers)
    t.mark("seats", sa + sb)
    t.mark("arrival", [GX, 1, 12])
    t.mark("platform_zone", [0, Z1 + 1, W - 1, D - 1])
    t.mark("machines", [])
    return t


# ======================================================================== Tier 1: country halt
def halt_old():
    W, D = 27, 20
    t = Template("halt_old", W, D, -3, 10)
    ZT = 12
    for x in range(W):
        for z in range(D):
            t.set(x, 0, z, B("grass_block"))
        for z in (0, 1):
            t.set(x, 0, z, B("dirt_path") if (x * 7 + z) % 5 else B("coarse_dirt"))
    # wooden platform z 9..11
    for x in range(W):
        for z in range(9, ZT):
            t.set(x, 0, z, st("stripped_spruce_log", axis="x") if z == ZT - 1 else B("spruce_planks"))
    trench(t, 0, W - 1, ZT, wall="cobblestone", back="mossy_cobblestone")
    for x in range(W):
        t.set(x, 0, ZT + 7, B("mossy_cobblestone"))
        t.set(x, 1, ZT + 7, st("spruce_fence"))
    for x in (0, W - 1):
        buffer_stop(t, x, ZT, beam="spruce_planks", frame="spruce_log")

    # depot building x 7..17, z 2..8
    X0, X1, Z0, Z1 = 7, 17, 2, 8
    for x in range(X0, X1 + 1):
        for z in range(Z0, Z1 + 1):
            t.set(x, 0, z, B("spruce_planks"))
            wall = x in (X0, X1) or z in (Z0, Z1)
            post = x in (X0, X1, 10, 14) and z in (Z0, Z1) or (x in (X0, X1) and z == 5)
            for y in range(1, 5):
                if wall:
                    t.set(x, y, z, B("cobblestone") if y == 1 else
                          st("stripped_spruce_log", axis="y") if post else B("spruce_planks"))
                else:
                    t.set(x, y, z, AIR)
            if wall:
                t.set(x, 4, z, st("stripped_spruce_log", axis="x" if z in (Z0, Z1) else "z") if not post else
                      st("stripped_spruce_log", axis="y"))
    # gable roof along x, ridge at z 5. The eave course hangs at the wall top (y 4) so the next course sits
    # straight on the wall plate; starting it at y 5 left a one-block gap above the walls (owner playtest 2026-12-19).
    for x in range(X0 - 1, X1 + 2):
        for k in range(0, 5):
            y = 4 + k
            zn, zs = Z0 - 1 + k, Z1 + 1 - k
            if zn < zs:
                t.set(x, y, zn, stairs("dark_oak", "south"))
                t.set(x, y, zs, stairs("dark_oak", "north"))
            elif zn == zs:
                t.set(x, y, zn, slab("dark_oak", "bottom"))
        if x in (X0, X1):
            for k in range(1, 4):
                for z in range(Z0 + k, Z1 - k + 1):
                    t.set(x, 4 + k, z, B("spruce_planks"))
    # chimney
    for y in range(5, 11):
        t.set(15, y, 4, B("cobblestone") if y < 10 else B("cobblestone_wall"))
    # windows
    for wx in (9, 15):              # x 12 sat right beside the door (x 13) (owner playtest 2026-12-19)
        for z in (Z0, Z1):
            if True:
                t.set(wx, 2, z, st("glass_pane"))
                t.set(wx, 3, z, st("glass_pane"))
    for z in (4, 6):
        t.set(X1, 2, z, st("glass_pane"))
        t.set(X1, 3, z, st("glass_pane"))
    # front door (town side)
    t.set(13, 1, Z0, door("spruce", "north", "lower"))
    t.set(13, 2, Z0, door("spruce", "north", "upper"))
    # ticket office x 8..10 behind a counter partition at x 11
    for z in range(Z0 + 1, Z1):
        for y in (1, 2, 3):
            t.set(11, y, z, B("spruce_planks"))
    t.set(11, 1, 5, slab("spruce", "top"))
    t.set(11, 2, 5, AIR)
    t.set(11, 2, 4, st("iron_bars"))
    t.set(11, 2, 6, st("iron_bars"))
    t.set(11, 1, 7, door("spruce", "east", "lower"))
    t.set(11, 2, 7, door("spruce", "east", "upper"))
    t.set(8, 1, 3, B("bookshelf"))
    t.set(8, 1, 7, st("barrel", facing="up", open="false"))
    t.set(9, 1, 3, B("iron_block"))
    t.set(9, 3, 5, lantern(True))
    sellers = [[10, 1, 5]]
    # waiting room benches + stove
    t.set(15, 1, 3, stairs("spruce", "north"))
    t.set(16, 1, 3, stairs("spruce", "north"))
    t.set(16, 1, 5, B("furnace") if False else st("furnace", facing="west", lit="true"))
    t.set(14, 3, 5, lantern(True))
    # back door = the platform gate, guard beside it
    GX = 13
    t.gate_cell(GX, 1, Z1, door("iron", "south", "lower"), door("iron", "south", "lower", True))
    t.gate_cell(GX, 2, Z1, door("iron", "south", "upper"), door("iron", "south", "upper", True))
    t.mark("guard", [GX - 1, 1, Z1 - 1])
    t.mark("gate_town", [GX, 1, Z1 - 1])
    t.mark("gate_platform", [GX, 1, Z1 + 1])
    # fence line between town and platform
    for x in list(range(0, X0)) + list(range(X1 + 1, W)):
        t.set(x, 1, Z1, st("spruce_fence"))
    for x in (0, W - 1):
        for z in range(Z1 + 1, ZT):
            t.set(x, 1, z, st("spruce_fence"))
    # awning over the platform z 9..10
    for x in range(X0 - 3, X1 + 4):
        t.set(x, 4, 9, slab("dark_oak", "top"))
        t.set(x, 4, 10, slab("dark_oak", "bottom"))
    for px in (X0 - 3, 10, 16, X1 + 3):
        for y in (1, 2, 3):
            t.set(px, y, 10, st("spruce_fence"))
    for lx in (9, 17):
        t.set(lx, 3, 10, lantern(True))
    t.set(5, 1, 9, stairs("spruce", "north"))
    t.set(6, 1, 9, stairs("spruce", "north"))
    t.set(20, 1, 9, st("barrel", facing="up", open="false"))
    t.set(21, 1, 9, st("barrel", facing="up", open="false"))
    # yard: lamp, signpost, trough
    t.set(4, 1, 1, st("spruce_fence"))
    t.set(4, 2, 1, st("spruce_fence"))
    t.set(4, 3, 1, lantern(False))
    t.set(20, 1, 3, st("cauldron"))
    t.set(22, 1, 3, st("hay_block", axis="y"))

    # train: tank engine + one coach (8 seats)
    sa, sb = [], []
    xe = steam_loco(t, 1, ZT, body="green_terracotta", band="waxed_cut_copper", big=False)
    coupling(t, xe + 1, ZT)
    xe = old_coach(t, xe + 2, ZT, 14, (2, 3, 9, 10), sa, sb, door_dx=6,
                   lower="spruce_planks", upper="birch_planks", trim="stripped_spruce_log")
    assert xe < W - 1, xe
    t.mark("track_z", ZT)
    t.mark("ticket_masters", sellers)
    t.mark("seats", sa + sb)
    t.mark("arrival", [GX, 1, 10])
    t.mark("platform_zone", [0, Z1 + 1, W - 1, D - 1])
    t.mark("machines", [])
    return t


# ======================================================================== Tier 3-4: modern station
def emu_car(t, x0, zt, n, nose, seats_a, seats_b, door_dxs, seat_dxs, panto=False):
    """One electric car, n long. nose: 'west', 'east' or None. Stripe colours are our own line livery."""
    zc = zt + 2
    xe = x0 + n - 1
    body, stripe, skirt = pz("train_body"), pz("train_body_stripe"), B("light_gray_concrete")
    win = pz("train_window")

    def k_of(x):
        if nose == "west":
            return x - x0
        if nose == "east":
            return xe - x
        return 99

    for x in range(x0, xe + 1):
        k = k_of(x)
        noseside = "east" if nose == "west" else "west"
        bog = (x - x0) in (2, 3, 4) or (xe - x) in (2, 3, 4)
        for z in range(zt, zt + 5):
            side = z in (zt, zt + 4)
            # underbody
            if bog and side:
                bogie(t, x, z, "north" if z == zt else "south")
            elif side and k >= 1:
                t.set(x, -1, z, B("gray_concrete"))
            if z == zc and k >= 1:
                t.set(x, -1, z, B("gray_concrete"))
            if k <= 5:
                prof = (1, 3, 5, 7, 8, 9)[k]
                h = prof - (2 if side else 0)
                for y in range(0, 5):
                    halves = h - 2 * y
                    if halves >= 2:
                        glassy = (not side) and k >= 3 and y in (2, 3) and halves >= 2
                        m = win if glassy else (stripe if y == 1 and k >= 2 else body)
                        if side and k == 2 and y == 0:
                            m = B("ochre_froglight")
                        t.set(x, y, z, m)
                    elif halves == 1:
                        t.set(x, y, z, slab("smooth_quartz"))
                    else:
                        t.set(x, y, z, AIR)
                if not side:
                    t.set(x, -1, z, slab("polished_andesite", "top") if k <= 1 else B("gray_concrete"))
                continue
            # full body
            end = x in (x0, xe) and k > 5
            t.set(x, 0, z, skirt if side or end else B("light_gray_concrete"))
            if side or end or k == 6:
                t.set(x, 1, z, stripe)
                t.set(x, 2, z, win if not (end and z == zc) else AIR)
                t.set(x, 3, z, body)
            else:
                for y in (1, 2, 3):
                    t.set(x, y, z, AIR)
            t.set(x, 4, z, slab("smooth_quartz") if side else body)
        if k > 6:
            # LED strip lights down the ceiling and overhead racks above both bench rows
            if (x - x0) % 2 == 0:
                t.set(x, 3, zc, pz("train_ceiling_light", facing="north"))
            t.set(x, 3, zt + 1, pz("luggage_rack", facing="south"))
            t.set(x, 3, zt + 3, pz("luggage_rack", facing="north"))
    # gangway opening at the non-nose end(s)
    for x in ((xe,) if nose == "west" else (x0,) if nose == "east" else (x0, xe)):
        t.set(x, 1, zc, AIR)
        t.set(x, 2, zc, AIR)
    # double sliding doors: open on the platform side (they part to each side), shut on the far side
    for dd in door_dxs:
        dx = x0 + dd
        for y, half in ((1, "lower"), (2, "upper")):
            t.set(dx, y, zt, pz("train_sliding_door", facing="south", half=half, hinge="right", open="true",
                                powered="false"))
            t.set(dx + 1, y, zt, pz("train_sliding_door", facing="south", half=half, hinge="left", open="true",
                                    powered="false"))
            t.set(dx, y, zt + 4, pz("train_sliding_door", facing="north", half=half, hinge="left", open="false",
                                    powered="false"))
            t.set(dx + 1, y, zt + 4, pz("train_sliding_door", facing="north", half=half, hinge="right",
                                        open="false", powered="false"))
        for zz in (zt, zt + 4):
            t.set(dx, 3, zz, B("cyan_concrete"))
            t.set(dx + 1, 3, zz, B("cyan_concrete"))
        for zz in (zt + 1, zt + 3):       # no racks over the doorways
            t.set(dx, 3, zz, AIR)
            t.set(dx + 1, 3, zz, AIR)
    # long moquette bench seats along the windows, facing across the aisle
    for sd in seat_dxs:
        xa = x0 + sd
        t.set(xa, 1, zt + 1, pz("train_seat", facing="south"))   # back to the window, sitter looks south
        t.set(xa, 1, zt + 3, pz("train_seat", facing="north"))   # sitter looks north
        seats_a.append([xa, 1, zt + 1, "south"])
        seats_b.append([xa, 1, zt + 3, "north"])
    for sd in (min(seat_dxs) - 1, max(seat_dxs) + 1):
        t.set(x0 + sd, 1, zt + 1, slab("smooth_quartz", "bottom"))
        t.set(x0 + sd, 1, zt + 3, slab("smooth_quartz", "bottom"))
        t.set(x0 + sd, 2, zt + 1, st("iron_bars"))
        t.set(x0 + sd, 2, zt + 3, st("iron_bars"))
    if panto:
        mx = (x0 + xe) // 2
        t.set(mx - 1, 5, zc, st("lightning_rod", facing="up", powered="false", waterlogged="false"))
        t.set(mx + 1, 5, zc, st("lightning_rod", facing="up", powered="false", waterlogged="false"))
        t.set(mx, 5, zc, B("polished_blackstone_wall") if False else st("chain", axis="x", waterlogged="false"))
    return xe


def station_modern():
    W, D = 51, 29
    t = Template("station_modern", W, D, -3, 12)
    ZT = 20
    Z0, Z1 = 4, 13
    X0, X1 = 5, 45
    for x in range(W):
        for z in range(D):
            t.set(x, 0, z, B("grass_block"))
    # plaza
    for x in range(W):
        for z in range(0, Z0):
            t.set(x, 0, z, B("light_gray_concrete") if (x % 4 == 0 or z % 4 == 0) else B("smooth_stone"))
        t.set(x, 0, 0, B("polished_andesite"))
    for z in range(0, Z0 + 1):
        t.set(25, 0, z, B("yellow_concrete"))               # tactile guide line to the doors
    for px in (3, 12, 38, 47):
        t.set(px, 0, 2, B("moss_block"))
        t.set(px, 1, 2, st("flowering_azalea_leaves", persistent="true", distance=1, waterlogged="false"))
        for (dx, dz) in ((-1, 0), (1, 0), (0, -1), (0, 1)):
            t.set(px + dx, 1, 2 + dz, slab("smooth_quartz"))
    for bx in range(16, 35, 3):
        if bx not in (22, 25, 28):
            t.set(bx, 1, 1, st("andesite_wall"))         # bollards
    # side yards beside the building
    for x in list(range(0, X0)) + list(range(X1 + 1, W)):
        for z in range(Z0, Z1 + 1):
            t.set(x, 0, z, B("smooth_stone"))
    # ---- concourse building
    TOPY = 9
    for x in range(X0, X1 + 1):
        for z in range(Z0, Z1 + 1):
            grid = (x % 4 == 1) or (z % 4 == 1)
            t.set(x, 0, z, B("light_gray_concrete") if grid else B("smooth_quartz"))
            wall = x in (X0, X1) or z in (Z0, Z1)
            if not wall:
                for y in range(1, TOPY + 1):
                    t.set(x, y, z, AIR)
            t.set(x, TOPY + 1, z, B("light_gray_concrete"))
            if (x - X0) % 4 == 2 and (z - Z0) % 3 == 1 and not wall:
                t.set(x, TOPY, z, B("sea_lantern"))
    for x in range(X0, X1 + 1):
        t.set(x, TOPY + 2, Z0, B("light_gray_concrete") if x % 2 else slab("smooth_quartz"))
        t.set(x, TOPY + 2, Z1, B("light_gray_concrete"))
    for z in range(Z0, Z1 + 1):
        t.set(X0, TOPY + 2, z, B("light_gray_concrete"))
        t.set(X1, TOPY + 2, z, B("light_gray_concrete"))
    # front curtain wall
    for x in range(X0, X1 + 1):
        mull = (x - X0) % 4 == 0
        for y in range(1, TOPY + 1):
            if mull:
                t.set(x, y, Z0, B("light_gray_concrete"))
            elif y == 5:
                t.set(x, y, Z0, B("gray_concrete"))
            elif y in (7, 8) and 15 <= x <= 35:
                t.set(x, y, Z0, B("black_concrete"))
            else:
                t.set(x, y, Z0, st("glass_pane"))
    # big sign: line roundel + bands
    for x in range(15, 36):
        t.set(x, 6, Z0, B("smooth_quartz"))
        t.set(x, 9, Z0, B("smooth_quartz"))
    for (dx, dy) in ((0, 0), (1, 0), (0, 1), (1, 1)):
        t.set(17 + dx, 7 + dy, Z0, B("cyan_concrete"))
    for x in range(20, 34, 2):
        t.set(x, 7, Z0, B("white_concrete"))
        t.set(x + (x // 2) % 2, 8, Z0, B("white_concrete"))
    # automatic doors x 23..27
    for x in range(23, 28):
        for y in (1, 2, 3):
            t.set(x, y, Z0, AIR)
        t.set(x, 4, Z0, B("gray_concrete"))
    # entrance canopy
    for x in range(19, 32):
        for z in range(1, Z0):
            t.set(x, 5, z, slab("smooth_quartz", "top"))
        t.set(x, 4, 1, B("cyan_concrete") if x % 2 else B("smooth_quartz"))
    # side walls + back wall
    for z in range(Z0, Z1 + 1):
        for y in range(1, TOPY + 1):
            for x in (X0, X1):
                t.set(x, y, z, B("light_gray_concrete") if z in (Z0, Z1) or y in (1, 5, TOPY) or z % 3 == 0
                      else st("glass_pane"))
    for x in range(X0, X1 + 1):
        for y in range(1, TOPY + 1):
            if y >= 5:
                t.set(x, y, Z1, B("light_gray_concrete") if y != 5 else B("gray_concrete"))
            elif (x - X0) % 4 == 0:
                t.set(x, y, Z1, B("light_gray_concrete"))
            else:
                t.set(x, y, Z1, st("glass_pane"))
    # ---- ticket machines + fare map (west)
    machines = []
    for mx in range(8, 14):
        if mx == 11:
            continue
        t.set(mx, 1, Z1 - 1, B("light_gray_concrete"))
        t.set(mx, 2, Z1 - 1, B("light_blue_stained_glass"))
        t.set(mx, 3, Z1 - 1, B("gray_concrete"))
        machines.append([mx, 1, Z1 - 1])
        machines.append([mx, 2, Z1 - 1])
    t.set(11, 1, Z1 - 1, B("light_gray_concrete"))
    t.set(11, 2, Z1 - 1, B("light_gray_concrete"))
    t.set(11, 3, Z1 - 1, B("gray_concrete"))
    MAP = ["wwwwww", "ccccww", "wwocll", "wwowww"]
    cols = {"w": "white_concrete", "c": "cyan_concrete", "o": "orange_concrete", "l": "lime_concrete"}
    for r, row in enumerate(MAP):
        for i, ch in enumerate(row):
            t.set(8 + i, 7 - r, Z1 - 1, B(cols[ch]))
    # staffed ticket office x 15..19, z 9..12 (window faces north)
    for x in range(15, 20):
        for z in range(9, Z1):
            edge = x in (15, 19) or z == 9
            for y in range(1, 5):
                if edge:
                    t.set(x, y, z, B("white_concrete") if (y == 1 or x in (15, 19) and z == 9 or y == 4)
                          else st("glass_pane"))
                else:
                    t.set(x, y, z, AIR)
            t.set(x, 5, z, B("white_concrete"))
        t.set(x, 4, 9, B("cyan_concrete"))
    t.set(17, 1, 9, slab("smooth_quartz", "top"))
    t.set(17, 2, 9, AIR)
    t.set(16, 1, 11, st("smooth_quartz_slab", type="top", waterlogged="false"))
    t.set(18, 1, 11, st("smooth_quartz_slab", type="top", waterlogged="false"))
    t.set(15, 1, 11, door("iron", "east", "lower") if False else B("white_concrete"))
    sellers = [[17, 1, 10]]
    # ---- fare gates at the back wall, x 21..29
    GZ = Z1
    for x in range(20, 31):
        for y in range(1, 5):
            t.set(x, y, GZ, AIR)
    for cx in (21, 23, 25, 27, 29):
        t.set(cx, 1, GZ, B("white_concrete"))
        t.set(cx, 2, GZ, st("light_gray_carpet"))
        t.set(cx, 1, GZ - 1, slab("smooth_quartz"))
        t.set(cx, 1, GZ + 1, slab("smooth_quartz"))
    t.set(20, 1, GZ, B("light_gray_concrete"))
    t.set(30, 1, GZ, B("light_gray_concrete"))
    for y in (2, 3, 4):
        t.set(20, y, GZ, st("glass_pane"))
        t.set(30, y, GZ, st("glass_pane"))
    for lx in (22, 24, 26, 28):
        t.gate_cell(lx, 1, GZ, st("cyan_stained_glass_pane"), AIR)
    # departure board over the gates
    for x in range(21, 30):
        for y in (6, 7):
            t.set(x, y, GZ - 1, B("black_concrete"))
        if x % 3 != 0:
            t.set(x, 7, GZ - 1, B("orange_concrete"))
        if x % 2 == 0:
            t.set(x, 6, GZ - 1, B("lime_concrete"))
    # attendant booth x 31..33 (guard stands at the lane end)
    for x in (31, 32, 33):
        t.set(x, 1, GZ - 1, B("white_concrete") if x != 31 else AIR)
        t.set(x, 2, GZ - 1, st("glass_pane") if x != 31 else AIR)
    t.mark("guard", [31, 1, GZ - 1])
    t.mark("gate_town", [25, 1, GZ - 1])
    t.mark("gate_platform", [25, 1, GZ + 1])
    # kiosk + vending + benches (east)
    for x in range(37, 43):
        t.set(x, 1, 6, slab("smooth_quartz", "top"))
        t.set(x, 1, 5, B("barrel") if False else st("barrel", facing="north", open="false"))
        t.set(x, 2, 5, st("barrel", facing="north", open="false") if x % 2 else B("bookshelf"))
    for x in range(37, 43):
        t.set(x, 4, 6, B("cyan_concrete") if x % 2 else B("white_concrete"))
    for vx in (43, 44):
        t.set(vx, 1, 12, B("white_concrete"))
        t.set(vx, 2, 12, B("light_blue_stained_glass"))
        t.set(vx, 3, 12, B("blue_concrete"))
    for bx in range(35, 41):
        t.set(bx, 1, 10, stairs("quartz", "south"))
    for cx in (9, 41):
        for y in range(1, TOPY):
            t.set(cx, y, 8, B("white_concrete"))
    # ---- platform z 14..19
    for x in range(W):
        for z in range(Z1 + 1, ZT):
            t.set(x, 0, z, B("light_gray_concrete") if (x + z) % 2 else B("smooth_stone"))
        t.set(x, 0, ZT - 2, B("yellow_concrete"))
        t.set(x, 0, ZT - 1, B("white_concrete"))
    trench(t, 0, W - 1, ZT, ballast="gravel", wall="light_gray_concrete", back="light_gray_concrete")
    # screen panels on the edge, gaps line up with the train doors
    sa, sb = [], []
    door_dxs_a, door_dxs_b = (8, 17), (8, 17)
    CAR_A, CAR_B = 1, 26
    gaps = set()
    for base, dds in ((CAR_A, door_dxs_a), (CAR_B, [22 - 1 - d for d in door_dxs_b])):
        for d in dds:
            gaps.update({base + d, base + d + 1})
    for x in range(1, W - 1):
        if x in gaps:
            continue
        if (x - 1) % 3 == 0 or x + 1 in gaps or x - 1 in gaps:
            t.set(x, 1, ZT - 1, st("polished_andesite_wall") if False else B("white_concrete"))
            t.set(x, 2, ZT - 1, slab("smooth_quartz"))
        else:
            t.set(x, 1, ZT - 1, st("white_stained_glass_pane"))
    # canopy
    for x in range(W):
        for z in range(Z1 + 1, ZT):
            t.set(x, 6, z, B("sea_lantern") if (x % 5 == 2 and z == 16) else B("light_gray_concrete"))
        t.set(x, 6, ZT, slab("smooth_quartz", "top"))
        t.set(x, 5, ZT, B("cyan_concrete") if False else AIR)
    for cx in (4, 12, 20, 30, 38, 46):
        for y in range(1, 6):
            t.set(cx, y, 16, B("white_concrete"))
    for (sx0, sx1) in ((7, 9), (15, 17), (33, 35), (41, 43)):
        for x in range(sx0, sx1 + 1):
            t.set(x, 5, 17, B("black_concrete") if x in (sx0, sx1) else B("white_concrete"))
            t.set(x, 4, 17, B("cyan_concrete") if x == (sx0 + sx1) // 2 else AIR)
    for bx in (8, 9, 16, 17, 34, 35, 42, 43):
        t.set(bx, 1, 15, stairs("quartz", "north"))
    for vx in (46, 47):
        t.set(vx, 1, 14, B("white_concrete"))
        t.set(vx, 2, 14, B("light_blue_stained_glass"))
        t.set(vx, 3, 14, B("red_concrete"))
    for x in (0, W - 1):
        for z in range(Z1 + 1, ZT):
            t.set(x, 1, z, st("iron_bars"))
            t.set(x, 2, z, st("iron_bars"))
    # side yards closed off from the platform
    for x in list(range(0, X0)) + list(range(X1 + 1, W)):
        t.set(x, 1, Z1, B("light_gray_concrete"))
        for y in (2, 3):
            t.set(x, y, Z1, st("glass_pane"))
    # back sound wall + overhead line masts
    for x in range(W):
        t.set(x, 0, ZT + 7, B("light_gray_concrete"))
        t.set(x, 1, ZT + 7, B("light_gray_concrete"))
        t.set(x, 2, ZT + 7, st("glass_pane"))
        t.set(x, 3, ZT + 7, st("glass_pane"))
        t.set(x, 0, ZT + 8, B("grass_block"))
        t.set(x, 1, ZT + 8, st("azalea_leaves", persistent="true", distance=1, waterlogged="false"))
        t.set(x, 7, ZT + 2, st("chain", axis="x", waterlogged="false"))
    for mx in (2, 14, 25, 36, 48):
        for y in range(1, 8):
            t.set(mx, y, ZT + 7, st("andesite_wall"))
        for z in range(ZT + 2, ZT + 7):
            t.set(mx, 8, z, st("iron_bars"))
        t.set(mx, 8, ZT + 7, st("andesite_wall"))
    for x in (0, W - 1):
        zc = ZT + 2
        for z in (zc - 1, zc, zc + 1):
            t.set(x, -1, z, B("light_gray_concrete"))
            t.set(x, 0, z, B("yellow_concrete") if z == zc else B("light_gray_concrete"))
    # ---- the train: two cars, 16 seats
    xa = emu_car(t, CAR_A, ZT, 24, "west", sa, sb, door_dxs_a, (11, 12, 13, 14))
    for y in (1, 2, 3):
        t.set(CAR_A + 24, y, ZT + 2, B("black_wool"))
    t.set(CAR_A + 24, 0, ZT + 2, st("chain", axis="x", waterlogged="false"))
    emu_car(t, CAR_B, ZT, 24, "east", sa, sb, [22 - 1 - d for d in door_dxs_b], (9, 10, 11, 12), panto=True)
    # gangway: open the car ends and connect them through the bellows cell
    for y in (1, 2):
        t.set(CAR_A + 24, y, ZT + 2, AIR)
    t.set(CAR_A + 24, 3, ZT + 2, B("black_wool"))
    for z in (ZT + 1, ZT + 3):
        for y in (1, 2, 3):
            t.set(CAR_A + 24, y, z, B("black_wool"))
    t.set(CAR_A + 24, 0, ZT + 2, B("gray_concrete"))

    t.mark("track_z", ZT)
    t.mark("ticket_masters", sellers)
    t.mark("seats", sa + sb)
    t.mark("arrival", [25, 1, 15])
    t.mark("platform_zone", [0, Z1 + 1, W - 1, D - 1])
    t.mark("machines", machines)
    return t


BUILDERS = {"halt_old": halt_old, "station_old": station_old, "station_modern": station_modern}
TITLES = {"halt_old": "Tier 1 country halt", "station_old": "Tier 2 old station",
          "station_modern": "Tier 3-4 modern station"}


# ======================================================================== long lots: the line runs on into tunnels
# Long variants (DESIGN-DOCUMENT §16f) put the station in the middle of a lot EXT blocks longer at each end.
# The track runs on past the platform, between lineside fences and signals, into a tunnel mouth cut into a
# grassy hill at each end of the lot, so the line visibly carries on to the next town.
LONG = {
    #  id               EXT  trench wall / back                          portal           bore top  fence
    "halt_old":       (16, ("cobblestone", "mossy_cobblestone"), "mossy_stone_bricks", 4, "spruce_fence"),
    "station_old":    (20, ("stone_bricks", "stone_bricks"), "bricks", 4, "dark_oak_fence"),
    "station_modern": (20, ("light_gray_concrete", "light_gray_concrete"), "smooth_stone", 7, "iron_bars"),
}


def extend(t, ext, walls, portal, bore_top, fence):
    W, D = t.w, t.d
    L = Template(t.id + "_long", W + 2 * ext, D, t.ymin, max(t.ymax, bore_top + 6))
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
        L.markers[k] = v
    zt = t.markers["track_z"]
    zc = zt + 2
    wall, back = walls
    # the old buffer stops go: the line runs straight through
    for x in (ext, ext + W - 1):
        trench(L, x, x, zt, wall=wall, back=back)
        L.set(x, 1, zc, AIR)
    modern = bore_top > 4
    for side in (0, 1):
        def X(d):                       # d = distance from the lot's outer end
            return d if side == 0 else L.w - 1 - d
        for d in range(ext):
            x = X(d)
            for z in range(D):
                L.set(x, 0, z, B("grass_block"))
                for y in range(1, L.ymax + 1):
                    L.set(x, y, z, AIR)
            trench(L, x, x, zt, wall=wall, back=back)
            if modern:
                L.set(x, 7, zc, st("chain", axis="x", waterlogged="false"))
            if d > 6:                   # lineside fences
                L.set(x, 1, zt - 2, st(fence))
                L.set(x, 1, zt + 7, st(fence))
        # a signal a few blocks before the platform end, on the driver's side
        sxp = X(ext - 4)
        for y in range(1, 5):
            L.set(sxp, y, zt - 2, B("polished_blackstone_wall") if modern else st("dark_oak_fence"))
        L.set(sxp, 5, zt - 2, B("black_concrete"))
        L.set(sxp, 6, zt - 2, B("verdant_froglight") if modern else lantern(False))
        if modern:                      # one more overhead-line mast out on the open line
            mx = X(ext - 10)
            for y in range(1, 8):
                L.set(mx, y, zt + 7, st("andesite_wall"))
            for z in range(zt + 2, zt + 7):
                L.set(mx, 8, z, st("iron_bars"))
            L.set(mx, 8, zt + 7, st("andesite_wall"))
        # the hill and the tunnel mouth (face at d = 5)
        face = 5
        for d in range(face + 1):
            x = X(d)
            for z in range(D):
                # A rounded mound over the bore that falls away to the lot's sides and outer end, so it meets
                # the ground around the lot instead of standing as a cut dirt cliff (owner playtest 2026-12-19).
                top = bore_top + 3 - max(0, abs(z - zc) - 4)
                if d < 3:
                    top = min(top, bore_top + 2)
                top = max(1, top)
                for y in range(0, top):
                    L.set(x, y, z, B("dirt"))
                L.set(x, top, z, B("grass_block"))
            # the bore, lined in the portal stone
            for z in range(zt - 1, zt + 8):
                for y in range(-3, bore_top + 2):
                    lining = z in (zt - 1, zt + 7) or y == bore_top + 1 or y <= -2
                    if lining:
                        L.set(x, y, z, B("gravel") if y == -2 and zt <= z <= zt + 6 else B(portal))
                    else:
                        L.set(x, y, z, AIR)
                if zt <= z <= zt + 4:
                    L.set(x, -1, z, rail() if z in (zt + 1, zt + 3) else AIR)
                    if modern:
                        L.set(x, 7, zc, st("chain", axis="x", waterlogged="false"))
            if d <= 1:                  # darkness at the back so the tunnel reads as going on,
                for z in range(zt, zt + 7):     # sealed with rock at the lot edge
                    for y in range(-1, bore_top + 1):
                        L.set(x, y, z, B("black_concrete") if d == 1 else B("stone"))
        # portal face: a stone wall around the arch with a keystone and coping
        x = X(face)
        for z in range(zt - 3, zt + 10):
            for y in range(0, bore_top + 4):
                inside = zt <= z <= zt + 6 and y <= bore_top
                corner = z in (zt, zt + 6) and y == bore_top
                if inside and not corner:
                    continue
                L.set(x, y, z, B(portal))
            L.set(x, bore_top + 4, z, slab(portal if portal != "bricks" else "brick", "bottom"))
        L.set(x, bore_top + 1, zc, B("chiseled_stone_bricks"))
    return L


def main():
    prev = None
    if "--preview" in sys.argv:
        prev = Path(sys.argv[sys.argv.index("--preview") + 1])
        prev.mkdir(parents=True, exist_ok=True)
    for tid, fn in BUILDERS.items():
        t = fn()
        seats = t.markers["seats"]
        want = 8 if tid.startswith("halt") else 16
        assert len(seats) == want, (tid, len(seats))
        size = t.write(OUT)
        print(f"{tid}: {t.w}x{t.d}, y {t.ymin}..{t.ymax}, {len(seats)} seats, {len(t.gate)} gate cells, {size} bytes")
        L = extend(t, *LONG[tid])
        size_l = L.write(OUT)
        print(f"{L.id}: {L.w}x{L.d}, y {L.ymin}..{L.ymax}, {size_l} bytes")
        if prev:
            preview(L, prev / f"{L.id}.png", title=f"{TITLES[tid]}, long lot: the line runs into tunnels  ({L.w}x{L.d})")
        if prev:
            preview(t, prev / f"{tid}.png", title=f"{TITLES[tid]}  ({t.w}x{t.d})")
            zt = t.markers["track_z"]
            preview(t, prev / f"{tid}_train.png", views=("nw", "sw"), scale=10, title=f"{TITLES[tid]}: the train",
                    region=(1, t.w - 2, zt, zt + 4))
            preview(t, prev / f"{tid}_interior.png", views=("nw",), scale=12,
                    title=f"{TITLES[tid]}: inside (roof and platform-side wall cut away)",
                    crop_below=-1, crop_above=3, region=(1, t.w - 2, zt + 1, zt + 4))


if __name__ == "__main__":
    main()
