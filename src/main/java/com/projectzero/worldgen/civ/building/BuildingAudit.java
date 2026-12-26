package com.projectzero.worldgen.civ.building;

import com.projectzero.worldgen.civ.BiomeCivPalette;
import com.projectzero.worldgen.civ.SettlementPlan;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CrossCollisionBlock;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.FenceBlock;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.IronBarsBlock;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

/**
 * Builds every town building type, in each size the planner can roll, the way worldgen does (one chunk piece at a
 * time with no shape updates) on a flat test pad, then looks for the details a player notices: a blocked door,
 * a window beside a door, floating or unsupported blocks, lone panes or fences, half beds and doors, and a door that
 * opens into a dead end. {@code /pz town audit} runs it; the report goes to {@code logs/building_audit.txt}.
 *
 * <p>Station, halt, subway and airport lots are left out: they have their own owner.
 */
public final class BuildingAudit {
    private BuildingAudit() {}

    private static final BiomeCivPalette[] PALETTES = {
            BiomeCivPalette.PLAINS_MEADOW, BiomeCivPalette.FOREST_EDGE, BiomeCivPalette.SAVANNA, BiomeCivPalette.TAIGA};

    /** One finding, in the lot's local coordinates so it reads against the recipe. */
    public record Finding(BuildingType type, int w, int d, Direction facing, String palette, String kind,
                          int lx, int ly, int lz, String detail) {}

    public static List<Finding> run(ServerLevel level, BlockPos origin, int seedsPerSize) {
        BiomeCivPalette[] palettes = switch (com.projectzero.worldgen.continent.Continent.orFirst(level).number()) {
            case 3 -> new BiomeCivPalette[]{BiomeCivPalette.byId("temple_vale"), BiomeCivPalette.byId("temple_court")};
            case 4 -> new BiomeCivPalette[]{BiomeCivPalette.byId("nordic_holm"), BiomeCivPalette.byId("nordic_hall")};
            default -> PALETTES;
        };
        List<Finding> out = new ArrayList<>();
        int floorY = Math.min(level.getMaxBuildHeight() - 56, 262);
        int cx = (origin.getX() >> 4 << 4) + 8;
        int cz = (origin.getZ() >> 4 << 4) + 8;
        long seedBase = 0x5EEDL;
        for (BuildingType type : BuildingType.values()) {
            if (type.isTransportLot()) continue;
            for (int[] size : sizes(type)) {
                for (Direction facing : new Direction[]{Direction.NORTH, Direction.EAST}) {
                    for (int s = 0; s < seedsPerSize; s++) {
                        for (Slope slope : Slope.values()) {
                            long seed = seedBase++ * 0x9E3779B97F4A7C15L;
                            BiomeCivPalette pal = palettes[(int) Math.floorMod(seedBase, palettes.length)];
                            SettlementPlan.BuildingLot flat = new SettlementPlan.BuildingLot(0, type, type.defaultDistrict(),
                                    cx, floorY, cz, size[0], size[1], facing, seed);
                            SettlementPlan.BuildingLot lot = new SettlementPlan.BuildingLot(0, type, type.defaultDistrict(),
                                    cx, seatFloor(flat, slope, floorY), cz, size[0], size[1], facing, seed);
                            out.addAll(buildAndCheck(level, lot, pal, palName(pal) + "/" + slope.name().toLowerCase(),
                                    slope, floorY));
                        }
                    }
                }
            }
        }
        return out;
    }

    private static String palName(BiomeCivPalette p) {
        if (p == BiomeCivPalette.FOREST_EDGE) return "forest_edge";
        if (p == BiomeCivPalette.SAVANNA) return "savanna";
        if (p == BiomeCivPalette.TAIGA) return "taiga";
        return p.id();
    }

    /** The sizes the planner rolls for each type (SettlementPlanner), or the base size. */
    static List<int[]> sizes(BuildingType t) {
        List<int[]> l = new ArrayList<>();
        int[][] ranges = switch (t) {
            case TWO_STOREY_HOUSE -> new int[][]{{7, 12}, {7, 10}};
            case COTTAGE -> new int[][]{{7, 10}, {7, 9}};
            case TOWNHOUSE -> new int[][]{{7, 10}, {8, 10}};
            case TENEMENT -> new int[][]{{10, 13}, {9, 11}};
            case DEPARTMENT_STORE -> new int[][]{{19, 23}, {15, 18}};
            case OFFICE_BLOCK -> new int[][]{{11, 15}, {11, 14}};
            case SHOP_ROW -> new int[][]{{15, 18}, {9, 10}};
            case APARTMENT_BLOCK -> new int[][]{{11, 16}, {10, 13}};
            default -> new int[][]{{t.baseWidth(), t.baseWidth()}, {t.baseDepth(), t.baseDepth()}};
        };
        for (int w = ranges[0][0]; w <= ranges[0][1]; w++) {
            // Every width with the low and high depth keeps the run short but hits each odd/even case.
            l.add(new int[]{w, ranges[1][0]});
            if (ranges[1][1] != ranges[1][0]) l.add(new int[]{w, ranges[1][1]});
        }
        return l;
    }

    /** Test ground: flat, or rising 5 blocks across the lot toward the door side, the back or one side. */
    enum Slope { FLAT, UP_FRONT, UP_BACK, UP_SIDE }

    /** Ground height (relative to {@code base}) at a local column on the test pad. */
    private static int ground(SettlementPlan.BuildingLot lot, Slope slope, int lx, int lz) {
        int w = lot.width(), d = lot.depth();
        double t = switch (slope) {
            case FLAT -> 0;
            case UP_FRONT -> (double) (d - 1 - lz) / Math.max(1, d - 1);
            case UP_BACK -> (double) lz / Math.max(1, d - 1);
            case UP_SIDE -> (double) lx / Math.max(1, w - 1);
        };
        return (int) Math.round(t * 5.0);
    }

    /** The floor height SettlementPlanner picks for this ground: near the downhill side, never below the door. */
    private static int seatFloor(SettlementPlan.BuildingLot lot, Slope slope, int base) {
        int w = lot.width(), d = lot.depth();
        int[] hs = {ground(lot, slope, w / 2, d / 2), ground(lot, slope, 0, 0), ground(lot, slope, w - 1, 0),
                ground(lot, slope, 0, d - 1), ground(lot, slope, w - 1, d - 1), ground(lot, slope, w / 2, 0),
                ground(lot, slope, w / 2, d - 1), ground(lot, slope, 0, d / 2), ground(lot, slope, w - 1, d / 2)};
        java.util.Arrays.sort(hs);
        int floor = Math.max(hs[0], Math.min(hs[4], hs[0] + 3));
        int[] dl = lot.type().doorOutsideLocal(w, d);
        int door = ground(lot, slope, Math.max(0, Math.min(w - 1, dl[0])), dl[1] < 0 ? -2 : dl[1] + 1);
        if (door - 1 > floor) floor = Math.min(door - 1, hs[8]);
        return base + floor;
    }

    private static final int MARGIN = 7;
    private static final int BELOW = 13;
    private static final int ABOVE = 46;

    private static List<Finding> buildAndCheck(ServerLevel level, SettlementPlan.BuildingLot lot, BiomeCivPalette pal,
                                               String palName, Slope slope, int base) {
        int w = lot.width(), d = lot.depth();
        // Test pad: grass on top, dirt and stone under it, air above; flat or a hillside running on past the lot.
        int x0 = -MARGIN - 4, x1 = w - 1 + MARGIN + 4, z0 = -MARGIN - 4, z1 = d - 1 + MARGIN + 4;
        for (int lz = z0; lz <= z1; lz++) {
            for (int lx = x0; lx <= x1; lx++) {
                int top = base + Math.max(-3, Math.min(8, ground(lot, slope,
                        slope == Slope.UP_SIDE ? lx : Math.max(0, Math.min(w - 1, lx)),
                        slope == Slope.UP_SIDE ? Math.max(0, Math.min(d - 1, lz)) : lz)));
                BlockPos col = lot.toWorld(lx, 0, lz);
                for (int y = base - BELOW - 4; y <= base + ABOVE + 6; y++) {
                    BlockState s = y > top ? Blocks.AIR.defaultBlockState()
                            : y == top ? Blocks.GRASS_BLOCK.defaultBlockState()
                            : y > top - 4 ? Blocks.DIRT.defaultBlockState() : Blocks.STONE.defaultBlockState();
                    level.setBlock(new BlockPos(col.getX(), y, col.getZ()), s, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
                }
            }
        }
        // Build one chunk piece at a time, like SettlementStructurePieces.BuildingPiece.
        BoundingBox lb = lot.worldBounds();
        List<String> overwrites = new ArrayList<>();
        BuildingKit.AUDIT_OVERWRITES.set(overwrites);
        // The pad's ground, for the foundation's cellar decision (the generator's ground is far below the pad).
        java.util.Map<Long, Integer> padTop = new java.util.HashMap<>();
        for (int lz = z0; lz <= z1; lz++) {
            for (int lx = x0; lx <= x1; lx++) {
                BlockPos col = lot.toWorld(lx, 0, lz);
                padTop.put(BlockPos.asLong(col.getX(), 0, col.getZ()), base + Math.max(-3, Math.min(8, ground(lot, slope,
                        slope == Slope.UP_SIDE ? lx : Math.max(0, Math.min(w - 1, lx)),
                        slope == Slope.UP_SIDE ? Math.max(0, Math.min(d - 1, lz)) : lz))));
            }
        }
        BuildingKit.AUDIT_GROUND.set((x, z) -> padTop.getOrDefault(BlockPos.asLong(x, 0, z), base));
        for (int chx = lb.minX() >> 4; chx <= lb.maxX() >> 4; chx++) {
            for (int chz = lb.minZ() >> 4; chz <= lb.maxZ() >> 4; chz++) {
                BoundingBox clip = new BoundingBox(chx << 4, lb.minY(), chz << 4, (chx << 4) + 15, lb.maxY(), (chz << 4) + 15);
                BuildingRecipes.build(level, lot, pal, clip);
            }
        }
        BuildingKit.AUDIT_OVERWRITES.remove();
        BuildingKit.AUDIT_GROUND.remove();
        List<Finding> out = check(level, lot, palName);
        for (String o : overwrites) {
            // A post the recipe tops with its lantern or swaps for a log is meant.
            if (o.matches("\\w+_fence -> (lantern|\\w+_log|\\w+_wood) @.*")) continue;
            out.add(new Finding(lot.type(), lot.width(), lot.depth(), lot.facing(), palName, "overwritten", 0, 0, 0, o));
        }
        return out;
    }

    // ------------------------------------------------------------------ checks

    private static List<Finding> check(ServerLevel level, SettlementPlan.BuildingLot lot, String pal) {
        List<Finding> f = new ArrayList<>();
        int w = lot.width(), d = lot.depth();
        int x0 = -MARGIN + 2, x1 = w - 1 + MARGIN - 2, z0 = -MARGIN + 2, z1 = d - 1 + MARGIN - 2;
        int y0 = -BELOW + 1, y1 = ABOVE - 1;
        Map<BlockPos, int[]> local = new LinkedHashMap<>();
        for (int ly = y0; ly <= y1; ly++) {
            for (int lz = z0; lz <= z1; lz++) {
                for (int lx = x0; lx <= x1; lx++) {
                    local.put(lot.toWorld(lx, ly, lz).immutable(), new int[]{lx, ly, lz});
                }
            }
        }
        java.util.function.BiConsumer<BlockPos, String[]> add = (p, kd) -> {
            int[] l = local.getOrDefault(p, new int[]{999, 999, 999});
            f.add(new Finding(lot.type(), w, d, lot.facing(), pal, kd[0], l[0], l[1], l[2], kd[1]));
        };

        // 1. Floating islands: everything not joined to the ground below the floor. Edges and corners count, the way
        // the steps of a stair roof touch each other.
        Set<BlockPos> reached = new HashSet<>();
        ArrayDeque<BlockPos> q = new ArrayDeque<>();
        for (Map.Entry<BlockPos, int[]> e : local.entrySet()) {
            if (e.getValue()[1] == y0) {
                BlockPos p = e.getKey();
                if (!level.getBlockState(p).isAir()) {
                    reached.add(p);
                    q.add(p);
                }
            }
        }
        while (!q.isEmpty()) {
            BlockPos p = q.poll();
            for (int dx = -1; dx <= 1; dx++) for (int dy = -1; dy <= 1; dy++) for (int dz = -1; dz <= 1; dz++) {
                BlockPos n = p.offset(dx, dy, dz);
                if (!local.containsKey(n) || reached.contains(n)) continue;
                if (level.getBlockState(n).isAir()) continue;
                reached.add(n);
                q.add(n);
            }
        }

        for (Map.Entry<BlockPos, int[]> e : local.entrySet()) {
            BlockPos p = e.getKey();
            BlockState s = level.getBlockState(p);
            if (s.isAir()) continue;
            Block b = s.getBlock();
            String name = net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(b).getPath();
            if (!reached.contains(p)) add.accept(p, new String[]{"floating", name});
            else if (!s.canSurvive(level, p)) add.accept(p, new String[]{"unsupported", name});
            else if (needsFloor(s) && !level.getBlockState(p.above()).is(Blocks.CHAIN)
                    && level.getBlockState(p.below()).getCollisionShape(level, p.below()).isEmpty()
                    && !(level.getBlockState(p.below()).getBlock() instanceof FenceBlock)) {
                add.accept(p, new String[]{"unsupported", name + " over " + blockName(level.getBlockState(p.below()))});
            }

            if (b instanceof DoorBlock) {
                if (s.getValue(DoorBlock.HALF) == DoubleBlockHalf.LOWER) {
                    checkDoor(level, p, s, add, local, lot);
                } else if (!(level.getBlockState(p.below()).getBlock() instanceof DoorBlock)) {
                    add.accept(p, new String[]{"half door", name});
                }
            }
            if (b instanceof BedBlock) {
                Direction to = s.getValue(BedBlock.PART) == BedPart.FOOT ? s.getValue(BedBlock.FACING)
                        : s.getValue(BedBlock.FACING).getOpposite();
                if (!(level.getBlockState(p.relative(to)).getBlock() instanceof BedBlock)) {
                    add.accept(p, new String[]{"half bed", name});
                }
            }
            if (b instanceof IronBarsBlock || b instanceof FenceBlock) {
                checkJoin(level, p, s, add);
            }
            if (b instanceof IronBarsBlock) {
                for (Direction dir : Direction.Plane.HORIZONTAL) {
                    for (int dy = -1; dy <= 1; dy++) {
                        if (level.getBlockState(p.relative(dir).above(dy)).getBlock() instanceof DoorBlock
                                && BuildingKit.isOldStyle(lot.type())) {
                            add.accept(p, new String[]{"window beside door", name});
                        }
                    }
                }
            }
            if (b instanceof LadderBlock) {
                BlockPos top = p.above();
                if (!(level.getBlockState(top).getBlock() instanceof LadderBlock)) {
                    // Top rung: climbing lifts the feet one block above it at most, so the player must be able to
                    // step off onto a floor at the rung's level or one above. A ladder that stops under a floor hole
                    // leaves them stuck under it.
                    boolean exit = false;
                    for (int dy = 0; dy <= 1 && !exit; dy++) {
                        for (Direction dir : Direction.Plane.HORIZONTAL) {
                            BlockPos st = p.relative(dir).above(dy);
                            if (standable(level, st) && passable(level, p.above(dy)) && passable(level, p.above(dy + 1))) {
                                exit = true;
                                break;
                            }
                        }
                    }
                    if (!exit) add.accept(p, new String[]{"ladder dead end", name});
                }
            }
        }
        return f;
    }

    private static String blockName(BlockState s) {
        return net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(s.getBlock()).getPath();
    }

    /** Small things that sit on a floor: they look wrong standing on air even where vanilla lets them. */
    private static boolean needsFloor(BlockState s) {
        Block b = s.getBlock();
        return b instanceof net.minecraft.world.level.block.FlowerPotBlock
                || b instanceof net.minecraft.world.level.block.BarrelBlock
                || b instanceof net.minecraft.world.level.block.ChestBlock
                || b instanceof net.minecraft.world.level.block.CraftingTableBlock
                || b instanceof net.minecraft.world.level.block.AnvilBlock
                || b instanceof net.minecraft.world.level.block.CauldronBlock
                || b instanceof net.minecraft.world.level.block.LayeredCauldronBlock
                || b instanceof com.projectzero.furniture.SeatBlock
                || b instanceof com.projectzero.furniture.TableBlock
                || b instanceof com.projectzero.furniture.DeskBlock
                || (b instanceof net.minecraft.world.level.block.LanternBlock
                        && !s.getValue(net.minecraft.world.level.block.LanternBlock.HANGING));
    }

    private static boolean isStep(BlockState s) {
        return s.getBlock() instanceof StairBlock && s.getValue(StairBlock.HALF) == net.minecraft.world.level.block.state.properties.Half.BOTTOM
                || s.getBlock() instanceof SlabBlock && s.getValue(SlabBlock.TYPE) == net.minecraft.world.level.block.state.properties.SlabType.BOTTOM;
    }

    private static boolean passable(ServerLevel level, BlockPos p) {
        BlockState s = level.getBlockState(p);
        return s.getBlock() instanceof DoorBlock || s.getCollisionShape(level, p).isEmpty();
    }

    /** Feet and head free and something to stand on (a full floor, slab, stair, or a block one lower). */
    private static boolean standable(ServerLevel level, BlockPos feet) {
        if (!passable(level, feet) || !passable(level, feet.above())) return false;
        BlockState below = level.getBlockState(feet.below());
        return !below.getCollisionShape(level, feet.below()).isEmpty()
                || !level.getBlockState(feet.below(2)).getCollisionShape(level, feet.below(2)).isEmpty();
    }

    private static void checkDoor(ServerLevel level, BlockPos p, BlockState s,
                                  java.util.function.BiConsumer<BlockPos, String[]> add,
                                  Map<BlockPos, int[]> local, SettlementPlan.BuildingLot lot) {
        if (!(level.getBlockState(p.above()).getBlock() instanceof DoorBlock)) add.accept(p, new String[]{"half door", "no upper"});
        Direction f = s.getValue(DoorBlock.FACING);
        for (Direction side : new Direction[]{f, f.getOpposite()}) {
            BlockPos n = p.relative(side);
            // A door's FACING points into the room it was placed from; recipes face it inward.
            String where = side == f ? "inside" : "outside";
            for (int dy = 0; dy <= 1; dy++) {
                BlockPos c = n.above(dy);
                // A bottom stair or slab at foot height is a step up, walkable while the two blocks above it are open.
                if (dy == 0 && isStep(level.getBlockState(c)) && passable(level, c.above()) && passable(level, c.above(2))) {
                    dy = 2;
                    continue;
                }
                if (!passable(level, c)) {
                    add.accept(p, new String[]{"door blocked", where + " " + (dy == 0 ? "feet" : "head") + ": "
                            + blockName(level.getBlockState(c))});
                }
            }
            // Something must stand under the doorway on each side (a gap of one is a step down).
            if (passable(level, n) && level.getBlockState(n.below()).getCollisionShape(level, n.below()).isEmpty()
                    && level.getBlockState(n.below(2)).getCollisionShape(level, n.below(2)).isEmpty()) {
                add.accept(p, new String[]{"door drop", where});
            }
            // A door that opens into a pocket of one or two cells is a dead end.
            int room = walkable(level, n, local, 40);
            if (room < 4) add.accept(p, new String[]{"door dead end", where + " reaches " + room});
        }
    }

    /** Counts standable cells reachable on foot from {@code start} (one-block steps), capped at {@code cap}. */
    private static int walkable(ServerLevel level, BlockPos start, Map<BlockPos, int[]> local, int cap) {
        BlockPos s0 = start;
        if (!standable(level, s0)) {
            if (isStep(level.getBlockState(s0)) && standable(level, s0.above())) s0 = s0.above();
            else if (standable(level, s0.below())) s0 = s0.below();
            else return 0;
        }
        Set<BlockPos> seen = new HashSet<>();
        ArrayDeque<BlockPos> q = new ArrayDeque<>();
        seen.add(s0);
        q.add(s0);
        while (!q.isEmpty() && seen.size() < cap) {
            BlockPos p = q.poll();
            for (Direction dir : Direction.Plane.HORIZONTAL) {
                for (int dy = -1; dy <= 1; dy++) {
                    BlockPos n = p.relative(dir).above(dy);
                    if (seen.contains(n) || !local.containsKey(n)) continue;
                    if (level.getBlockState(p.relative(dir)).getBlock() instanceof DoorBlock && dy != 0) continue;
                    if (dy == 1 && !passable(level, p.above(2))) continue;
                    if (!standable(level, n)) continue;
                    seen.add(n);
                    q.add(n);
                }
            }
        }
        return seen.size();
    }

    private static void checkJoin(ServerLevel level, BlockPos p, BlockState s,
                                  java.util.function.BiConsumer<BlockPos, String[]> add) {
        Block b = s.getBlock();
        int sides = 0;
        StringBuilder wrong = new StringBuilder();
        for (Direction dir : Direction.Plane.HORIZONTAL) {
            BlockPos n = p.relative(dir);
            BlockState ns = level.getBlockState(n);
            boolean sturdy = ns.isFaceSturdy(level, n, dir.getOpposite());
            boolean want = b instanceof IronBarsBlock bars ? bars.attachsTo(ns, sturdy)
                    : ((FenceBlock) b).connectsTo(ns, sturdy, dir.getOpposite());
            BooleanProperty prop = switch (dir) {
                case NORTH -> CrossCollisionBlock.NORTH;
                case SOUTH -> CrossCollisionBlock.SOUTH;
                case EAST -> CrossCollisionBlock.EAST;
                default -> CrossCollisionBlock.WEST;
            };
            boolean has = s.getValue(prop);
            if (has != want) wrong.append(dir.getName()).append(want ? "+" : "-").append(' ');
            if (want) sides++;
        }
        String name = blockName(s);
        if (!wrong.isEmpty()) add.accept(p, new String[]{"unjoined", name + " " + wrong.toString().trim()});
        if (sides == 0) {
            boolean post = b instanceof FenceBlock && (level.getBlockState(p.above()).getBlock() instanceof FenceBlock
                    || level.getBlockState(p.below()).getBlock() instanceof FenceBlock
                    || !level.getBlockState(p.above()).isAir());
            boolean spire = b instanceof IronBarsBlock && level.getBlockState(p.above()).getBlock()
                    instanceof net.minecraft.world.level.block.LanternBlock;
            if (!post && !spire) add.accept(p, new String[]{"lone " + (b instanceof FenceBlock ? "fence" : "pane"), name});
        }
    }

    /** Groups findings by type and kind, with a few sample spots each. */
    public static String report(List<Finding> findings) {
        Map<String, List<Finding>> by = new TreeMap<>();
        for (Finding x : findings) by.computeIfAbsent(x.type().id() + " | " + x.kind(), k -> new ArrayList<>()).add(x);
        StringBuilder sb = new StringBuilder();
        sb.append("Building audit: ").append(findings.size()).append(" findings in ").append(by.size()).append(" groups\n");
        for (Map.Entry<String, List<Finding>> e : by.entrySet()) {
            sb.append("\n== ").append(e.getKey()).append(" (").append(e.getValue().size()).append(")\n");
            Set<String> seen = new HashSet<>();
            int shown = 0;
            for (Finding x : e.getValue()) {
                String line = String.format("  %dx%d %s %s @ (%d,%d,%d) %s", x.w(), x.d(), x.facing().getName(),
                        x.palette(), x.lx(), x.ly(), x.lz(), x.detail());
                String key = x.kind().equals("overwritten") ? x.w() + "x" + x.d() + x.detail().replaceAll(" @.*", "")
                        : x.lx() + "," + x.ly() + "," + x.lz() + x.detail();
                if (!seen.add(key)) continue;
                sb.append(line).append('\n');
                if (++shown >= 12) { sb.append("  ...\n"); break; }
            }
        }
        return sb.toString();
    }
}
