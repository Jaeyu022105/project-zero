"""Small voxel kit for the train station templates (tools/worldgen/stations.py).

A Template is a dict of cells -> block states in lot-local coordinates:
x runs along the track (0..w-1), z runs from the town front (0, local NORTH) to the back (d-1),
y is height above the lot floor (0 = the town's ground level, negative = the track trench).

Templates are written as JSON for StationTemplate.java (src/main/resources/data/projectzero/stations/) and
rendered to isometric previews by preview(). Fences, panes, bars and walls get their connection properties
here, because worldgen placement does not reliably update a block's own shape.
"""
import json
import math
import random
from pathlib import Path

DIRS = {"north": (0, -1), "south": (0, 1), "west": (-1, 0), "east": (1, 0)}
OPP = {"north": "south", "south": "north", "west": "east", "east": "west"}
CW = {"north": "east", "east": "south", "south": "west", "west": "north"}

PARTIAL = ("stairs", "slab", "pane", "iron_bars", "fence", "wall", "door", "trapdoor", "lantern", "button",
           "sign", "rail", "carpet", "pressure_plate", "chain", "rod", "torch", "flower_pot", "candle",
           "banner", "ladder", "light", "air", "potted", "lever", "bell", "head", "skull", "anvil", "hopper",
           "cauldron", "grindstone", "lectern", "scaffolding", "bamboo", "vine", "fern", "short_grass", "seagrass",
           "lichen", "firefly_bush", "water")


# Project Zero train parts (tools/textures/train_parts.py): not full cubes, so they go in the second pass.
PZ_PARTIAL = {"projectzero:rope_rail", "projectzero:bridge_board", "projectzero:coach_seat", "projectzero:train_seat", "projectzero:coach_table",
              "projectzero:luggage_rack", "projectzero:train_cord", "projectzero:train_ceiling_light", "projectzero:train_bogie",
              "projectzero:loco_wheel", "projectzero:train_sliding_door",
              "projectzero:escalator", "projectzero:elevator_shaft", "projectzero:elevator_door", "projectzero:elevator_panel",
              "projectzero:vending_machine", "projectzero:tea_vending_machine", "projectzero:snack_vending_machine",
              "projectzero:recycling_bin", "projectzero:line_sign", "projectzero:exit_sign",
              "projectzero:emu_cab", "projectzero:loco_cab", "projectzero:driver_seat"}


def st(name, **props):
    return (name, tuple(sorted((k, str(v).lower()) for k, v in props.items())))


AIR = st("air")


def name_of(s):
    return s[0]


def props_of(s):
    return dict(s[1])


def with_props(s, **kw):
    p = props_of(s)
    p.update({k: str(v).lower() for k, v in kw.items()})
    return (s[0], tuple(sorted(p.items())))


def state_str(s):
    n, p = s
    ns = "" if ":" in n else "minecraft:"
    if not p:
        return ns + n
    return ns + n + "[" + ",".join(f"{k}={v}" for k, v in p) + "]"


def is_full(s):
    if s is None:
        return False
    n = s[0]
    if n in ("air", "light") or n in PZ_PARTIAL:
        return False
    if n.endswith("_slab"):
        return dict(s[1]).get("type") == "double"
    return not any(k in n for k in PARTIAL)


def family(s):
    if s is None:
        return None
    n = s[0]
    if n.endswith("pane") or n == "iron_bars":
        return "pane"
    if n.endswith("_fence"):
        return "nether_fence" if n == "nether_brick_fence" else "fence"
    if n.endswith("_fence_gate"):
        return "gate"
    if n.endswith("_wall") and "sign" not in n and "torch" not in n and "banner" not in n:
        return "wall"
    return None


class Template:
    def __init__(self, tid, w, d, ymin, ymax):
        self.id, self.w, self.d, self.ymin, self.ymax = tid, w, d, ymin, ymax
        self.c = {}
        self.keep_below = True      # cells below y=0 that were never set keep the world's block
        self.keep_all = False       # landmarks: every cell that was never set keeps the world's block
        self.markers = {}
        self.gate = []

    # ---------------------------------------------------------------- placing
    def inside(self, x, y, z):
        return 0 <= x < self.w and 0 <= z < self.d and self.ymin <= y <= self.ymax

    def set(self, x, y, z, s):
        if self.inside(x, y, z):
            self.c[(x, y, z)] = s

    def get(self, x, y, z):
        return self.c.get((x, y, z))

    def box(self, x0, y0, z0, x1, y1, z1, s):
        for x in range(min(x0, x1), max(x0, x1) + 1):
            for y in range(min(y0, y1), max(y0, y1) + 1):
                for z in range(min(z0, z1), max(z0, z1) + 1):
                    self.set(x, y, z, s)

    def walls(self, x0, y0, z0, x1, y1, z1, s):
        for x in range(x0, x1 + 1):
            for y in range(y0, y1 + 1):
                for z in range(z0, z1 + 1):
                    if x in (x0, x1) or z in (z0, z1):
                        self.set(x, y, z, s)

    def fn(self, x0, y0, z0, x1, y1, z1, f):
        """Calls f(x, y, z) -> state or None for every cell in the box."""
        for x in range(min(x0, x1), max(x0, x1) + 1):
            for y in range(min(y0, y1), max(y0, y1) + 1):
                for z in range(min(z0, z1), max(z0, z1) + 1):
                    v = f(x, y, z)
                    if v is not None:
                        self.set(x, y, z, v)

    def mark(self, key, value):
        self.markers[key] = value

    def add_mark(self, key, value):
        self.markers.setdefault(key, []).append(value)

    def gate_cell(self, x, y, z, closed, opened):
        self.set(x, y, z, closed)
        self.gate.append({"pos": [x, y, z], "closed": state_str(closed), "open": state_str(opened)})

    # ---------------------------------------------------------------- finishing
    def connect(self):
        for (x, y, z), s in list(self.c.items()):
            fam = family(s)
            if fam not in ("pane", "fence", "nether_fence", "wall"):
                continue
            p = props_of(s)
            sides = {}
            for dname, (dx, dz) in DIRS.items():
                n = self.get(x + dx, y, z + dz)
                nf = family(n)
                ok = is_full(n) or (nf is not None and (nf == fam or (fam == "wall" and nf == "pane")
                                                        or (fam == "pane" and nf == "wall")
                                                        or (fam in ("fence", "wall") and nf == "gate")))
                sides[dname] = ok
            if fam == "wall":
                above = self.get(x, y + 1, z)
                tall = is_full(above) or family(above) == "wall"
                for dname, ok in sides.items():
                    p[dname] = ("tall" if tall else "low") if ok else "none"
                straight = (sides["north"] and sides["south"] and not sides["east"] and not sides["west"]) or \
                           (sides["east"] and sides["west"] and not sides["north"] and not sides["south"])
                p["up"] = "false" if straight and not (above and family(above) == "wall") else "true"
                if "waterlogged" not in p:
                    p["waterlogged"] = "false"
            else:
                for dname, ok in sides.items():
                    p[dname] = "true" if ok else "false"
                if "waterlogged" not in p:
                    p["waterlogged"] = "false"
            self.c[(x, y, z)] = (s[0], tuple(sorted(p.items())))

    def to_json(self):
        self.connect()
        palette, index = [], {}

        def idx(s):
            k = state_str(s)
            if k not in index:
                index[k] = len(palette)
                palette.append(k)
            return index[k]

        idx(AIR)
        runs, last, count = [], None, 0
        for y in range(self.ymin, self.ymax + 1):
            for z in range(self.d):
                for x in range(self.w):
                    s = self.c.get((x, y, z))
                    if s is None:
                        v = -1 if (self.keep_all or (y < 0 and self.keep_below)) else 0
                    else:
                        v = idx(s)
                    if v == last:
                        count += 1
                    else:
                        if last is not None:
                            runs += [count, last]
                        last, count = v, 1
        runs += [count, last]
        return {
            "id": self.id,
            "size": [self.w, self.ymax - self.ymin + 1, self.d],
            "y_min": self.ymin,
            "order": "y,z,x run-length pairs [count, palette index]; -1 keeps the world block",
            "palette": palette,
            "blocks": runs,
            "gate": self.gate,
            "markers": self.markers,
        }

    def write(self, folder):
        folder = Path(folder)
        folder.mkdir(parents=True, exist_ok=True)
        data = self.to_json()
        txt = json.dumps(data, separators=(",", ":"))
        (folder / f"{self.id}.json").write_text(txt)
        return len(txt)


# ==================================================================== preview renderer
R = 4  # sub-voxels per block edge

COLORS = {
    "bricks": (150, 74, 58), "stone_bricks": (125, 125, 125), "polished_andesite": (132, 135, 134),
    "andesite": (136, 136, 136), "smooth_stone": (160, 160, 160), "stone": (125, 125, 125),
    "gravel": (128, 120, 116), "cobblestone": (118, 118, 118), "spruce_planks": (114, 84, 48),
    "dark_oak_planks": (66, 43, 20), "oak_planks": (162, 130, 78), "stripped_spruce_log": (116, 90, 52),
    "stripped_dark_oak_log": (96, 76, 49), "spruce_log": (58, 37, 16), "dark_oak_log": (60, 46, 26),
    "black_concrete": (20, 21, 26), "gray_concrete": (54, 57, 61), "light_gray_concrete": (125, 125, 115),
    "white_concrete": (207, 213, 214), "smooth_quartz": (236, 230, 223), "quartz_block": (236, 230, 223),
    "quartz_bricks": (234, 229, 221), "red_concrete": (142, 32, 32), "cyan_concrete": (21, 119, 136),
    "light_blue_concrete": (36, 137, 199), "blue_concrete": (44, 46, 143), "yellow_concrete": (240, 175, 21),
    "green_concrete": (73, 91, 36), "lime_concrete": (94, 168, 24), "orange_concrete": (224, 97, 1),
    "polished_blackstone": (53, 48, 56), "blackstone": (42, 36, 41), "polished_deepslate": (72, 72, 73),
    "deepslate_tiles": (54, 54, 55), "deepslate_bricks": (70, 70, 70), "iron_block": (220, 220, 220),
    "gold_block": (246, 208, 61), "waxed_cut_copper": (191, 106, 80), "waxed_copper_block": (192, 107, 79),
    "red_terracotta": (143, 61, 46), "green_terracotta": (76, 83, 42), "black_terracotta": (37, 22, 16),
    "white_terracotta": (209, 178, 161), "terracotta": (152, 94, 67), "brown_terracotta": (77, 51, 35),
    "mud_bricks": (137, 103, 79), "packed_mud": (142, 106, 79), "glass": (175, 210, 228), "tinted_glass": (44, 38, 46),
    "sea_lantern": (172, 199, 190), "glowstone": (220, 180, 110), "lantern": (210, 160, 70),
    "rail": (150, 130, 110), "chain": (60, 64, 75), "iron_bars": (110, 112, 115), "barrel": (120, 85, 50),
    "chest": (160, 110, 40), "hay_block": (166, 140, 30), "bookshelf": (110, 80, 50), "grass_block": (96, 150, 60),
    "dirt": (134, 96, 67), "coarse_dirt": (119, 85, 59), "dirt_path": (150, 122, 66), "podzol": (91, 63, 24),
    "redstone_lamp": (150, 90, 50), "lightning_rod": (200, 110, 80), "end_rod": (230, 225, 215),
    "nether_bricks": (44, 21, 26), "red_nether_bricks": (69, 7, 9), "polished_granite": (154, 106, 89),
    "granite": (149, 103, 85), "dripstone_block": (134, 107, 92), "smooth_sandstone": (223, 214, 170),
    "cut_sandstone": (217, 206, 159), "chiseled_stone_bricks": (119, 118, 119), "oak_leaves": (60, 120, 40),
    "azalea_leaves": (90, 120, 40), "moss_block": (89, 109, 45), "flowering_azalea_leaves": (110, 120, 70),
    "cyan_terracotta": (86, 91, 91), "light_gray_terracotta": (135, 106, 97), "gray_terracotta": (57, 42, 35),
    "warped_planks": (43, 104, 99), "crimson_planks": (101, 48, 70), "mangrove_planks": (117, 54, 48),
    "cherry_planks": (226, 178, 172), "pale_oak_planks": (227, 217, 216), "birch_planks": (192, 175, 121),
    "smithing_table": (60, 40, 40), "cartography_table": (100, 80, 60), "loom": (140, 110, 80),
    "jukebox": (90, 60, 40), "note_block": (90, 60, 40), "target": (230, 180, 170), "blast_furnace": (80, 80, 82),
    "white_wool": (233, 236, 236), "red_wool": (160, 39, 34), "blue_wool": (53, 57, 157), "cyan_wool": (21, 137, 145),
    "light_gray_wool": (142, 142, 134), "gray_wool": (62, 68, 71), "black_wool": (21, 21, 26), "green_wool": (84, 109, 27),
    "pearlescent_froglight": (245, 230, 235), "verdant_froglight": (230, 245, 220), "ochre_froglight": (250, 240, 200),
    "cauldron": (70, 70, 70), "hopper": (70, 70, 70), "anvil": (68, 68, 68), "flower_pot": (124, 68, 52),
    "bell": (230, 190, 70), "stonecutter": (120, 120, 120), "observer": (100, 100, 100), "dispenser": (110, 110, 110),
    "piston": (150, 130, 100), "crafter": (110, 100, 100), "lodestone": (140, 140, 145), "magma_block": (140, 60, 20),
    "dark_prismarine": (51, 91, 75), "mossy_stone_bricks": (115, 121, 105), "coal_block": (18, 18, 20), "mossy_cobblestone": (100, 118, 92),
    "furnace": (110, 110, 110), "lectern": (150, 115, 70), "white_stained_glass": (240, 245, 248),
    "light_blue_stained_glass": (102, 153, 216), "cyan_stained_glass": (76, 127, 153),
    "black_stained_glass": (25, 25, 25), "gray_stained_glass": (76, 76, 76),
    "projectzero:coach_panel_teak": (128, 70, 34), "projectzero:coach_window": (150, 170, 178),
    "projectzero:train_body": (226, 228, 226), "projectzero:train_body_stripe": (30, 150, 160),
    "projectzero:train_window": (40, 48, 58), "projectzero:coach_seat": (140, 30, 36),
    "projectzero:train_seat": (30, 120, 130), "projectzero:coach_table": (110, 66, 36),
    "projectzero:luggage_rack": (196, 154, 68), "projectzero:train_cord": (179, 36, 42), "projectzero:train_ceiling_light": (250, 250, 235),
    "projectzero:train_bogie": (58, 60, 64), "projectzero:loco_wheel": (150, 28, 30),
    "projectzero:train_sliding_door": (186, 192, 198), "brown_carpet": (114, 72, 41),
    "gray_carpet": (62, 68, 71), "light_gray_carpet": (142, 142, 134), "red_carpet": (160, 39, 34),
    "spruce_door": (114, 84, 48), "dark_oak_door": (66, 43, 20),
}
GLASSY = ("glass", "pane", "_window")
INVISIBLE = ("air", "light", "button", "sign", "lever")


def base_color(n):
    if n in COLORS:
        return COLORS[n]
    for suf in ("_stairs", "_slab", "_wall", "_fence_gate", "_fence", "_trapdoor", "_door", "_pressure_plate",
                "_carpet", "_pane"):
        if n.endswith(suf):
            root = n[: -len(suf)]
            for cand in (root, root + "s", root + "_planks", root + "_block", root.replace("brick", "bricks"),
                         root.replace("_tile", "_tiles"), root + "_wool"):
                if cand in COLORS:
                    return COLORS[cand]
            if root.startswith("waxed_"):
                return base_color(root[6:] + "_block" if not root.endswith("copper") else root[6:] + "_block")
            if "stained_glass" in root:
                return COLORS.get(root.replace("_stained_glass", "_concrete"), (180, 200, 210))
    if n.endswith("stained_glass"):
        return COLORS.get(n.replace("_stained_glass", "_concrete"), (180, 200, 210))
    if "copper" in n:
        return (191, 106, 80)
    if n.endswith("_log") or n.endswith("_wood"):
        return (90, 70, 45)
    if n.endswith("_concrete"):
        return (128, 128, 128)
    return (200, 0, 200)


def _turn(cells, facing):
    """Turns north-based sub-voxels clockwise like a blockstate y rotation."""
    k = {"north": 0, "east": 1, "south": 2, "west": 3}.get(facing, 0)
    out = set()
    for a, b, c in cells:
        for _ in range(k):
            a, c = R - 1 - c, a
        out.add((a, b, c))
    return out


def pz_cells(n, p):
    full = range(R)
    f = p.get("facing", "north")
    if n.endswith("emu_cab"):   # a desk under the windscreen; the switches above are thin
        row = p.get("row", "0")
        return _turn({(a, b, c) for a in full for b in full for c in (0, 1)} if row == "0" else
                     {(a, R - 1, 0) for a in full} if row == "2" else {(R - 1, b, 0) for b in full}, f)
    if n.endswith("loco_cab"):
        return {(a, b, c) for a in full for b in full for c in full}
    if n.endswith("_seat"):     # cushion low, backrest at the south
        cells = {(a, b, c) for a in full for b in (0, 1) for c in range(0, R)}
        cells |= {(a, b, R - 1) for a in full for b in (2, 3)}
        return _turn(cells, f)
    if n.endswith("coach_table"):
        cells = {(a, 2, c) for a in full for c in range(1, R)} | {(1, b, 2) for b in (0, 1)} | {(2, b, 2) for b in (0, 1)}
        return _turn(cells, f)
    if n.endswith("luggage_rack"):
        return _turn({(a, 2, c) for a in full for c in range(2, R)}, f)
    if n.endswith("train_cord"):
        return _turn({(a, 3, R - 1) for a in full}, f)
    if n.endswith("ceiling_light"):
        return {(a, R - 1, c) for a in full for c in (1, 2)} if f in ("north", "south") else \
            {(a, R - 1, c) for a in (1, 2) for c in full}
    if n.endswith("train_bogie") or n.endswith("loco_wheel"):
        cells = {(a, b, 0) for a in full for b in full}
        if n.endswith("loco_wheel"):    # a quarter disc: drop the outer corner
            part = p.get("part", "low_left")
            ca = 0 if part.endswith("left") else R - 1
            cb = R - 1 if part.startswith("high") else 0
            cells.discard((ca, cb, 0))
        return _turn(cells, f)
    if n.endswith("sliding_door"):
        if p.get("open") == "true":
            a0 = 0 if p.get("hinge", "left") == "left" else R - 1
            cells = {(a0, b, c) for b in full for c in (1, 2)}
        else:
            cells = {(a, b, c) for a in full for b in full for c in (1, 2)}
        return _turn(cells, f)
    return None


def subcells(s):
    """Sub-voxel cells (sx, sy, sz in 0..R-1) a block fills in the preview, or None for a full cube."""
    n, p = s[0], dict(s[1])
    full = range(R)
    lo, hi = range(0, R // 2), range(R // 2, R)
    out = set()
    if is_full(s):
        return None
    if n in PZ_PARTIAL:
        return pz_cells(n, p)
    if n.endswith("_slab"):
        ys = lo if p.get("type") == "bottom" else hi
        return {(a, b, c) for a in full for b in ys for c in full}
    if n.endswith("_stairs"):
        f = p.get("facing", "north")
        bottom = p.get("half", "bottom") == "bottom"
        base_y, step_y = (lo, hi) if bottom else (hi, lo)
        for a in full:
            for c in full:
                for b in base_y:
                    out.add((a, b, c))
                inhalf = {"north": c < R // 2, "south": c >= R // 2, "west": a < R // 2, "east": a >= R // 2}[f]
                if inhalf:
                    for b in step_y:
                        out.add((a, b, c))
        return out
    fam = family(s)
    mid = (1, 2)
    if fam in ("fence", "nether_fence", "wall", "pane"):
        post = fam != "pane" or not any(p.get(d) == "true" for d in DIRS)
        if fam == "wall":
            post = p.get("up") == "true"
        if post:
            for b in full:
                for a in mid:
                    for c in mid:
                        out.add((a, b, c))
        for d, (dx, dz) in DIRS.items():
            v = p.get(d, "false")
            if v in ("false", "none"):
                continue
            ys = full if fam == "pane" else ((1, 2) if fam != "wall" else (range(R) if v == "tall" else range(3)))
            arm_a = range(R // 2, R) if dx > 0 else (range(0, R // 2) if dx < 0 else mid)
            arm_c = range(R // 2, R) if dz > 0 else (range(0, R // 2) if dz < 0 else mid)
            for aa in arm_a:
                for bb in ys:
                    for cc in arm_c:
                        out.add((aa, bb, cc))
        return out
    if fam == "gate":
        f = p.get("facing", "north")
        if p.get("open") == "true":
            return set()
        for a in full:
            for b in (1, 2):
                if f in ("north", "south"):
                    out.add((a, b, 1)); out.add((a, b, 2))
                else:
                    out.add((1, b, a)); out.add((2, b, a))
        return out
    if n.endswith("_door"):
        f = p.get("facing", "north")
        if p.get("open") == "true":
            f = CW[f]
        for a in full:
            for b in full:
                c = {"north": (a, b, R - 1), "south": (a, b, 0), "west": (R - 1, b, a), "east": (0, b, a)}[f]
                out.add(c)
        return out
    if n.endswith("_trapdoor"):
        if p.get("open") == "true":
            f = p.get("facing", "north")
            for a in full:
                for b in full:
                    c = {"north": (a, b, R - 1), "south": (a, b, 0), "west": (R - 1, b, a), "east": (0, b, a)}[f]
                    out.add(c)
            return out
        y = 0 if p.get("half") == "bottom" else R - 1
        return {(a, y, c) for a in full for c in full}
    if n.endswith("carpet") or n.endswith("pressure_plate") or n == "rail" or n.endswith("_rail"):
        return {(a, 0, c) for a in full for c in full}
    if n in ("lantern", "soul_lantern"):
        ys = (1, 2) if p.get("hanging") == "true" else (0, 1)
        return {(a, b, c) for a in mid for b in ys for c in mid}
    if n in ("chain", "end_rod", "lightning_rod"):
        ax = p.get("axis", None) or {"up": "y", "down": "y", "north": "z", "south": "z", "east": "x", "west": "x"}.get(
            p.get("facing", "up"), "y")
        if ax == "y":
            return {(a, b, c) for a in mid for b in full for c in mid}
        if ax == "x":
            return {(a, b, c) for a in full for b in mid for c in mid}
        return {(a, b, c) for a in mid for b in mid for c in full}
    if n == "flower_pot" or n.startswith("potted_"):
        return {(a, b, c) for a in mid for b in (0, 1) for c in mid}
    if n == "bell":
        return {(a, b, c) for a in mid for b in (1, 2) for c in mid}
    if any(k in n for k in INVISIBLE) or n.endswith("_torch") or n == "torch":
        return set()
    return None


def preview(t, path, views=("nw", "se"), scale=6, title=None, crop_below=-3, region=None, crop_above=None):
    from PIL import Image, ImageDraw, ImageFont
    import numpy as np
    t.connect()
    W, H, D = t.w * R, (t.ymax - t.ymin + 1) * R, t.d * R
    grid = np.zeros((W, H, D), dtype=np.int32)
    pal = [None]
    pidx = {}
    rnd = random.Random(7)
    for (x, y, z), s in t.c.items():
        if y < crop_below or (crop_above is not None and y > crop_above):
            continue
        if region and not (region[0] <= x <= region[1] and region[2] <= z <= region[3]):
            continue
        n = s[0]
        if n in ("air",):
            continue
        cells = subcells(s)
        col = base_color(n)
        glassy = any(k in n for k in GLASSY)
        key = (n, glassy)
        if key not in pidx:
            pidx[key] = len(pal)
            pal.append((col, glassy))
        ci = pidx[key]
        gy = (y - t.ymin) * R
        if cells is None:
            grid[x * R:(x + 1) * R, gy:gy + R, z * R:(z + 1) * R] = ci
        else:
            for a, b, c in cells:
                grid[x * R + a, gy + b, z * R + c] = ci
    images = []
    for v in views:
        g = grid
        if v == "se":
            g = g[::-1, :, ::-1]
        elif v == "ne":
            g = g[::-1, :, :]
        elif v == "sw":
            g = g[:, :, ::-1]
        img = render_grid(g, pal, scale)
        images.append(img)
    total_w = sum(i.width for i in images) + 20 * (len(images) - 1)
    h = max(i.height for i in images) + (40 if title else 0)
    out = Image.new("RGB", (total_w, h), (34, 38, 46))
    x = 0
    for i in images:
        out.paste(i, (x, 40 if title else 0), i)
        x += i.width + 20
    if title:
        d = ImageDraw.Draw(out)
        try:
            f = ImageFont.truetype("DejaVuSans-Bold.ttf", 22)
        except Exception:
            f = None
        d.text((14, 8), title, fill=(235, 235, 235), font=f)
    out.save(path)
    return out


def render_grid(g, pal, scale):
    """Isometric render looking from -x,-z (north-west) and above; visible faces: top, west, north."""
    from PIL import Image, ImageDraw
    import numpy as np
    W, H, D = g.shape
    a = scale * math.cos(math.radians(30)) / R * 2
    b = scale * 0.5 / R * 2
    c = scale / R * 2.0
    filled = g > 0
    pad = np.zeros((W + 2, H + 2, D + 2), dtype=bool)
    pad[1:-1, 1:-1, 1:-1] = filled
    top = filled & ~pad[1:-1, 2:, 1:-1]
    west = filled & ~pad[:-2, 1:-1, 1:-1]
    north = filled & ~pad[1:-1, 1:-1, :-2]
    glass = np.array([False] + [p[1] for p in pal[1:]])
    gl = glass[g]
    # glass faces show when the neighbour is glass too? keep them simple: only outer faces of glass groups
    xs, ys, zs = np.nonzero(top | west | north)
    order = np.lexsort((ys, -(xs + zs) + ys * 0))  # primary key x+z descending, then y ascending
    key = (xs + zs) * 1.0 - ys * 0.999
    order = np.argsort(-key, kind="stable")

    def proj(x, y, z):
        return ((z - x) * a, -(x + z) * b - y * c)

    corners = [proj(0, 0, 0), proj(W, 0, 0), proj(0, 0, D), proj(W, 0, D), proj(0, H, 0), proj(W, H, D),
               proj(W, H, 0), proj(0, H, D)]
    minu = min(p[0] for p in corners) - 4
    maxu = max(p[0] for p in corners) + 4
    minv = min(p[1] for p in corners) - 4
    maxv = max(p[1] for p in corners) + 4
    img = Image.new("RGBA", (int(maxu - minu) + 1, int(maxv - minv) + 1), (0, 0, 0, 0))
    dr = ImageDraw.Draw(img, "RGBA")

    def P(x, y, z):
        u, v = proj(x, y, z)
        return (u - minu, v - minv)

    def tint(col, f, x, y, z):
        h = ((x // R) * 73856093 ^ (y // R) * 19349663 ^ (z // R) * 83492791) & 0xff
        h2 = ((x * 31 + y * 17 + z * 13) * 2654435761) & 0xff
        n = 1.0 + ((h / 255.0) - 0.5) * 0.06 + ((h2 / 255.0) - 0.5) * 0.08
        return tuple(max(0, min(255, int(ch * f * n))) for ch in col)

    for i in order:
        x, y, z = int(xs[i]), int(ys[i]), int(zs[i])
        col, isg = pal[g[x, y, z]]
        alpha = 165 if isg else 255
        if top[x, y, z]:
            poly = [P(x, y + 1, z), P(x + 1, y + 1, z), P(x + 1, y + 1, z + 1), P(x, y + 1, z + 1)]
            dr.polygon(poly, fill=tint(col, 1.0, x, y, z) + (alpha,))
        if west[x, y, z]:
            poly = [P(x, y, z), P(x, y + 1, z), P(x, y + 1, z + 1), P(x, y, z + 1)]
            dr.polygon(poly, fill=tint(col, 0.78, x, y, z) + (alpha,))
        if north[x, y, z]:
            poly = [P(x, y, z), P(x + 1, y, z), P(x + 1, y + 1, z), P(x, y + 1, z)]
            dr.polygon(poly, fill=tint(col, 0.62, x, y, z) + (alpha,))
    return img
