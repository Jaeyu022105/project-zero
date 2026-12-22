package com.projectzero.worldgen.rail;

import com.projectzero.worldgen.civ.CivilizationStructure;
import com.projectzero.worldgen.civ.SettlementPlanner;
import com.projectzero.worldgen.town.FrontierTownStructure;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RailBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.RailShape;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.structure.Structure;

import java.util.List;

/**
 * Builds the part of a {@link RailLine} inside one chunk (DESIGN-DOCUMENT §16f): a gravel bed with two rails,
 * raised on an embankment with grassy slopes, sunk into a cutting, carried over water and deep valleys on a stone
 * viaduct with piers, or bored through high ground in a lined tunnel. Each end runs into a portal in a grassy
 * mound at the town's edge, where the line goes underground to the station. Only this chunk's blocks are written,
 * and every decision comes from the line's cached height profile and the noise terrain, so neighbouring chunks
 * always agree.
 */
public final class RailLineBuilder {
    private RailLineBuilder() {}

    /** Widest reach of the bed and its slopes from the centre line. */
    public static final int REACH = 10;

    private static final byte NORMAL = 1, BRIDGE = 2, TUNNEL = 3, PORTAL = 4;

    public static void build(WorldGenLevel level, ServerLevel server, RailLine line, int x0, int z0, boolean live) {
        int[] ys = line.heights(server);
        int n = line.length();
        // A chunk of a town is left alone, but for the station's run out: that leaves the town's "_line" station
        // lot straight onto the line, and the town's plan keeps its buildings off it.
        int townCut = inTown(level, x0, z0, live) ? (line.stationStart() ? RailLine.STATION_RUN + 24 : 0) : n;
        if (townCut == 0) return;
        ChunkGenerator gen = server.getChunkSource().getGenerator();
        RandomState rs = server.getChunkSource().randomState();
        // nearest centre cell for every column of the chunk (Chebyshev distance = distance across the bed)
        int[] bestI = new int[256];
        int[] bestK = new int[256];
        java.util.Arrays.fill(bestK, Integer.MAX_VALUE);
        int lo = -1, hi = -1;
        for (int i = 0; i < n; i++) {
            if (i >= townCut) break;
            int x = line.cx[i], z = line.cz[i];
            if (x < x0 - REACH || x > x0 + 15 + REACH || z < z0 - REACH || z > z0 + 15 + REACH) continue;
            if (lo < 0) lo = i;
            hi = i;
            for (int dz = -REACH; dz <= REACH; dz++) {
                int wz = z + dz - z0;
                if (wz < 0 || wz > 15) continue;
                for (int dx = -REACH; dx <= REACH; dx++) {
                    int wx = x + dx - x0;
                    if (wx < 0 || wx > 15) continue;
                    int k = Math.max(Math.abs(dx), Math.abs(dz));
                    int c = wz * 16 + wx;
                    if (k < bestK[c]) {
                        bestK[c] = k;
                        bestI[c] = i;
                    }
                }
            }
        }
        if (lo < 0) return;
        // one decision per centre cell (the noise lookups are the slow part)
        byte[] modes = new byte[hi - lo + 1];
        for (int c = 0; c < 256; c++) {
            if (bestK[c] == Integer.MAX_VALUE) continue;
            int i = bestI[c];
            // a station on the line: the columns behind the first cell are the station's own lot, leave them
            if (i == 0 && line.stationStart()) {
                int bx = x0 + (c & 15) - line.cx[0], bz = z0 + (c >> 4) - line.cz[0];
                if (bx * line.dirX(0) + bz * line.dirZ(0) < 0) continue;
            }
            // a line running into the parent's line: past its last cell is that line's bed, leave it
            if (i == n - 1 && line.joinsLine()) {
                int bx = x0 + (c & 15) - line.cx[n - 1], bz = z0 + (c >> 4) - line.cz[n - 1];
                if (bx * line.dirX(n - 1) + bz * line.dirZ(n - 1) > 0) continue;
            }
            if (modes[i - lo] == 0) modes[i - lo] = mode(line, ys, gen, server, rs, i, n);
            byte mode = modes[i - lo];
            buildColumn(level, line, ys, x0 + (c & 15), z0 + (c >> 4), i, bestK[c], mode, live, n);
        }
        placeRails(level, line.railA, ys, x0, z0, townCut, line.stationStart());
        placeRails(level, line.railB, ys, x0, z0, townCut, line.stationStart());
        // telegraph poles along the open line
        for (int i = Math.max(lo, 0); i <= hi; i++) {
            if (i % 32 != 16 || i < RailLine.PORTAL_LEN + 4 || i > n - RailLine.PORTAL_LEN - 4) continue;
            if (i >= line.arcStart && i <= line.arcEnd) continue;
            byte m = modes[i - lo] != 0 ? modes[i - lo] : mode(line, ys, gen, server, rs, i, n);
            if (m != NORMAL) continue;
            int px = line.cx[i] - line.dirZ[i] * 5, pz = line.cz[i] + line.dirX[i] * 5;
            if (px < x0 || px > x0 + 15 || pz < z0 || pz > z0 + 15) continue;
            int g = ground(level, px, pz, live);
            int base = Math.max(g, ys[i] - 3);
            for (int y = base + 1; y <= base + 6; y++) level.setBlock(new BlockPos(px, y, pz), Blocks.SPRUCE_FENCE.defaultBlockState(), 2);
            level.setBlock(new BlockPos(px, base + 7, pz), Blocks.SPRUCE_SLAB.defaultBlockState(), 2);
        }
    }

    // ------------------------------------------------------------------ what kind of bed

    private static byte mode(RailLine line, int[] ys, ChunkGenerator gen, ServerLevel server, RandomState rs, int i, int n) {
        if ((i < RailLine.PORTAL_LEN && !line.stationStart()) || (i >= n - RailLine.PORTAL_LEN && !line.joinsLine())) return PORTAL;
        // a short look either side, so the bed doesn't flicker between kinds from block to block
        int tunnel = 0, bridge = 0, samples = 0;
        for (int k = -6; k <= 6; k += 3) {
            int j = Math.max(0, Math.min(n - 1, i + k));
            int[] g = RailNetwork.noiseGround(gen, server, rs, line.cx[j], line.cz[j]);
            int surface = g[0], floor = g[1];
            samples++;
            if (surface > floor + 1 || ys[j] - floor > 8) bridge++;
            else if (surface - ys[j] > 10) tunnel++;
        }
        if (bridge * 2 > samples) return BRIDGE;
        if (tunnel * 2 > samples) return TUNNEL;
        return NORMAL;
    }

    // ------------------------------------------------------------------ one column

    private static void set(WorldGenLevel level, int x, int y, int z, BlockState s) {
        level.setBlock(new BlockPos(x, y, z), s, 2);
    }

    private static boolean softOrPlant(BlockState s) {
        return s.isAir() || s.is(BlockTags.LOGS) || s.is(BlockTags.LEAVES) || s.canBeReplaced()
                || s.is(BlockTags.FLOWERS) || s.is(Blocks.BAMBOO) || s.is(Blocks.VINE) || !s.getFluidState().isEmpty();
    }

    /** Top solid ground block of a column (trees, plants and water skipped). */
    private static int ground(WorldGenLevel level, int x, int z, boolean live) {
        int y = level.getHeight(live ? Heightmap.Types.WORLD_SURFACE : Heightmap.Types.WORLD_SURFACE_WG, x, z) - 1;
        int min = level.getMinBuildHeight();
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos(x, y, z);
        while (y > min && softOrPlant(level.getBlockState(p))) {
            y--;
            p.setY(y);
        }
        return y;
    }

    private static void clearAbove(WorldGenLevel level, int x, int z, int from, int to) {
        for (int y = from; y <= to; y++) {
            BlockPos p = new BlockPos(x, y, z);
            BlockState s = level.getBlockState(p);
            // another line's rails (where two lines meet) stay
            if (!s.isAir() && !(s.getBlock() instanceof net.minecraft.world.level.block.BaseRailBlock))
                level.setBlock(p, Blocks.AIR.defaultBlockState(), 2);
        }
    }

    private static void buildColumn(WorldGenLevel level, RailLine line, int[] ys, int x, int z, int i, int k,
                                    byte mode, boolean live, int n) {
        int y = ys[i];
        int g = ground(level, x, z, live);
        BlockState gravel = Blocks.GRAVEL.defaultBlockState();
        BlockState stone = Blocks.STONE.defaultBlockState();
        BlockState dirt = Blocks.DIRT.defaultBlockState();
        BlockState bricks = Blocks.STONE_BRICKS.defaultBlockState();
        switch (mode) {
            case NORMAL -> {
                if (k <= 3) {
                    for (int yy = g + 1; yy <= y - 2; yy++) set(level, x, yy, z, y - 2 - yy > 2 ? stone : dirt);
                    set(level, x, y - 2, z, stone);
                    set(level, x, y - 1, z, k <= 2 ? gravel : Blocks.COARSE_DIRT.defaultBlockState());
                    clearAbove(level, x, z, y, Math.max(g, y + 5) + (g > y ? 0 : 6));
                } else {
                    int top = y - 1 - (k - 3);            // embankment slope
                    if (top > g) {
                        for (int yy = g + 1; yy < top; yy++) set(level, x, yy, z, dirt);
                        set(level, x, top, z, Blocks.GRASS_BLOCK.defaultBlockState());
                    }
                    int bottom = y + (k - 4);             // cutting slope
                    if (g >= bottom) {
                        clearAbove(level, x, z, bottom, g + 8);
                        set(level, x, bottom - 1, z, Blocks.GRASS_BLOCK.defaultBlockState());
                    } else if (k <= 5) {
                        clearAbove(level, x, z, Math.max(g + 1, y), y + 7);   // trees off the line side
                    }
                }
            }
            case BRIDGE -> {
                if (k > 3) return;
                set(level, x, y - 2, z, bricks);
                set(level, x, y - 1, z, k <= 2 ? gravel : bricks);
                clearAbove(level, x, z, y, y + 6);
                if (k == 3 && !(level.getBlockState(new BlockPos(x, y, z)).getBlock() instanceof net.minecraft.world.level.block.BaseRailBlock))
                    set(level, x, y, z, Blocks.STONE_BRICK_WALL.defaultBlockState());
                if (i % 16 == 0 && k <= 2) {               // a pier down to the ground or the river bed
                    int floor = g;
                    for (int yy = y - 3; yy > floor && yy > level.getMinBuildHeight(); yy--) set(level, x, yy, z, bricks);
                }
            }
            case TUNNEL -> tunnelColumn(level, x, z, y, k, i, false, 0);
            case PORTAL -> {
                int e = Math.min(i, n - 1 - i);        // 0 at the very end of the line
                tunnelColumn(level, x, z, y, k, i, true, e);
                if (k <= 9) {                           // the mound the portal is cut into
                    int top = y + 9 - Math.max(0, k - 4) - Math.max(0, e - (RailLine.PORTAL_LEN - 3)) * 2;
                    for (int yy = Math.max(g + 1, k <= 4 ? y + 7 : y - 1); yy < top; yy++) set(level, x, yy, z, dirt);
                    if (top > g && (k > 4 || top > y + 7)) set(level, x, top, z, Blocks.GRASS_BLOCK.defaultBlockState());
                    if (k > 4) for (int yy = g + 1; yy < Math.min(top, y - 1); yy++) set(level, x, yy, z, dirt);
                }
                if (e == RailLine.PORTAL_LEN - 1 && k <= 6) {     // portal face
                    for (int yy = y - 1; yy <= y + 8; yy++) {
                        boolean bore = k <= 3 && yy >= y && yy <= y + 5;
                        if (!bore) set(level, x, yy, z, bricks);
                    }
                    if (k == 0) set(level, x, y + 6, z, Blocks.CHISELED_STONE_BRICKS.defaultBlockState());
                }
            }
            default -> { }
        }
    }

    private static void tunnelColumn(WorldGenLevel level, int x, int z, int y, int k, int i, boolean portal, int e) {
        BlockState bricks = Blocks.STONE_BRICKS.defaultBlockState();
        if (k > 4) return;
        if (k == 4) {
            for (int yy = y - 1; yy <= y + 6; yy++) set(level, x, yy, z, bricks);
            return;
        }
        set(level, x, y - 2, z, Blocks.STONE.defaultBlockState());
        set(level, x, y - 1, z, k <= 2 ? Blocks.GRAVEL.defaultBlockState() : Blocks.COARSE_DIRT.defaultBlockState());
        boolean plug = portal && e <= 1;          // the dark at the back: the line goes on underground
        for (int yy = y; yy <= y + 5; yy++) {
            set(level, x, yy, z, plug ? (e == 1 ? Blocks.BLACK_CONCRETE : Blocks.STONE).defaultBlockState()
                    : Blocks.AIR.defaultBlockState());
        }
        set(level, x, y + 6, z, bricks);
        if (!portal && k == 0 && i % 20 == 0) {
            set(level, x, y + 5, z, Blocks.LANTERN.defaultBlockState()
                    .setValue(net.minecraft.world.level.block.LanternBlock.HANGING, true));
        }
    }

    // ------------------------------------------------------------------ rails

    private static void placeRails(WorldGenLevel level, List<int[]> rail, int[] ys, int x0, int z0, int townCut,
                                   boolean stationStart) {
        int n = rail.size();
        for (int j = 0; j < n; j++) {
            int[] c = rail.get(j);
            if (c[0] < x0 || c[0] > x0 + 15 || c[1] < z0 || c[1] > z0 + 15) continue;
            int y = ys[c[2]];
            int[] prev = j > 0 ? rail.get(j - 1) : null;
            int[] next = j + 1 < n ? rail.get(j + 1) : null;
            // the rails stop short of the plugged tunnel end
            // (at a station end they run from the first cell, straight on from the station's own rails)
            if (c[2] >= townCut || (c[2] < 2 && !stationStart) || c[2] > ys.length - 3) continue;
            RailShape shape = shape(c, prev, next, y, prev != null ? ys[prev[2]] : y, next != null ? ys[next[2]] : y);
            level.setBlock(new BlockPos(c[0], y, c[1]), Blocks.RAIL.defaultBlockState().setValue(RailBlock.SHAPE, shape), 2);
        }
    }

    private static String dir(int[] from, int[] to) {
        int dx = Integer.signum(to[0] - from[0]), dz = Integer.signum(to[1] - from[1]);
        if (dx > 0) return "E";
        if (dx < 0) return "W";
        return dz > 0 ? "S" : "N";
    }

    private static RailShape shape(int[] c, int[] prev, int[] next, int y, int yPrev, int yNext) {
        String a = prev != null ? dir(c, prev) : null;
        String b = next != null ? dir(c, next) : null;
        if (b != null && yNext > y) return ascending(b);
        if (a != null && yPrev > y) return ascending(a);
        if (a == null) a = opposite(b);
        if (b == null) b = opposite(a);
        if (a == null) return RailShape.EAST_WEST;
        String pair = a.compareTo(b) < 0 ? a + b : b + a;
        return switch (pair) {
            case "EW" -> RailShape.EAST_WEST;
            case "NS" -> RailShape.NORTH_SOUTH;
            case "ES" -> RailShape.SOUTH_EAST;
            case "SW" -> RailShape.SOUTH_WEST;
            case "NW" -> RailShape.NORTH_WEST;
            case "EN" -> RailShape.NORTH_EAST;
            default -> (a.equals("E") || a.equals("W")) ? RailShape.EAST_WEST : RailShape.NORTH_SOUTH;
        };
    }

    private static String opposite(String d) {
        if (d == null) return null;
        return switch (d) {
            case "E" -> "W";
            case "W" -> "E";
            case "N" -> "S";
            default -> "N";
        };
    }

    private static RailShape ascending(String d) {
        return switch (d) {
            case "E" -> RailShape.ASCENDING_EAST;
            case "W" -> RailShape.ASCENDING_WEST;
            case "N" -> RailShape.ASCENDING_NORTH;
            default -> RailShape.ASCENDING_SOUTH;
        };
    }

    // ------------------------------------------------------------------ towns

    /** The line goes underground inside towns: nothing is built in a chunk any town covers. */
    private static boolean inTown(WorldGenLevel level, int x0, int z0, boolean live) {
        for (int dx = 0; dx <= 16; dx += 8) {
            for (int dz = 0; dz <= 16; dz += 8) {
                if (SettlementPlanner.findCachedPlanCovering(com.projectzero.worldgen.continent.Continent.orFirst(level.getLevel()), x0 + dx, z0 + dz) != null) return true;
            }
        }
        if (!live) {
            ChunkAccess chunk = level.getChunk(x0 >> 4, z0 >> 4);
            for (Structure s : chunk.getAllReferences().keySet()) {
                if (s instanceof FrontierTownStructure || s instanceof CivilizationStructure) return true;
            }
        }
        return false;
    }
}
