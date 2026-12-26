package com.projectzero.worldgen.rail;

import com.projectzero.city.FacingPropBlock;
import com.projectzero.city.transit.CattleGuardBlock;
import com.projectzero.transport.track.TrackBlock;
import com.projectzero.transport.track.TrackLayer;
import com.projectzero.worldgen.continent.Continent;
import com.projectzero.registry.ModTransit;
import com.projectzero.worldgen.civ.CivilizationStructure;
import com.projectzero.worldgen.civ.SettlementPlanner;
import com.projectzero.worldgen.path.TreeFeller;
import com.projectzero.worldgen.town.FrontierTownStructure;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FallingBlock;
import net.minecraft.world.level.block.IronBarsBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.WallBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.Structure;

import java.util.ArrayList;
import java.util.List;

/**
 * Builds the part of a {@link RailLine} inside one chunk (DESIGN-DOCUMENT §16f), as its {@link RailPlan} sets out:
 * a gravel bed on a bank or in a cutting with walled sides, lined tunnels with stone portals and open galleries
 * where the hill falls away, and bridges: stone arches in one or more tiers, steel trusses over water, timber
 * trestles, suspension bridges and concrete viaducts. Streams under a bank keep their way through it. Bridges are
 * lit so nothing spawns on them, and cattle guards at their ends keep animals and monsters from walking on.
 * Only this chunk's blocks are written, and every decision comes from the line's cached plan, so neighbouring
 * chunks always agree.
 */
public final class RailLineBuilder {
    /** Widest reach of the bed and its slopes from the centre line. */
    public static final int REACH = 10;

    private final WorldGenLevel level;
    private final RailLine line;
    private final RailPlan plan;
    private final int[] ys;
    private final int n, x0, z0;
    private final boolean live;
    /** Rail level of another line's bed at each column of the chunk (MIN_VALUE for none). */
    private final int[] other = new int[256];
    /** Walls and railings set here, joined up at the end. */
    private final List<BlockPos> joints = new ArrayList<>();

    // the column being built
    private int x, z, i, k, y, g;
    /** Which side of the track: -1 or 1 (0 on the centre line). */
    private int side;
    private final ServerLevel server;
    /** The other lines hereabouts, and the one this line runs into. */
    private final List<RailLine> near;
    private RailPlan.Section sec;
    private RailStyle st;

    private RailLineBuilder(WorldGenLevel level, ServerLevel server, RailLine line, int x0, int z0, boolean live) {
        this.level = level;
        this.line = line;
        this.plan = line.plan(server);
        this.ys = plan.y;
        this.n = line.length();
        this.x0 = x0;
        this.z0 = z0;
        this.live = live;
        java.util.Arrays.fill(other, Integer.MIN_VALUE);
        this.server = server;
        near = new ArrayList<>(RailNetwork.known(server, x0 >> 4, z0 >> 4));
        if (line.joins != null && !near.contains(line.joins)) near.add(line.joins);
        for (RailLine o : near) {
            if (o == line || !o.touches(x0 - 4, z0 - 4, x0 + 19, z0 + 19)) continue;
            int[] oy = null;
            for (int j = 0; j < o.length(); j++) {
                int dx = o.cx[j] - x0, dz = o.cz[j] - z0;
                if (dx < -3 || dx > 18 || dz < -3 || dz > 18) continue;
                if (oy == null) oy = o.heights(server);
                for (int c = 0; c < 256; c++) {
                    if (Math.max(Math.abs((c & 15) - dx), Math.abs((c >> 4) - dz)) <= 3) other[c] = oy[j];
                }
            }
        }
    }

    public static void build(WorldGenLevel level, ServerLevel server, RailLine line, int x0, int z0, boolean live) {
        // A chunk of a town is left alone, but for the station's run out: that leaves the town's "_line" station
        // lot straight onto the line, and the town's plan keeps its buildings off it.
        int townCut = inTown(level, x0, z0, live) ? townEnd(line) : line.length();
        if (townCut == 0) return;
        new RailLineBuilder(level, server, line, x0, z0, live).run(townCut);
    }

    /**
     * Clears the track again in the chunks round a chunk that has just been decorated. Trees, rock pillars and lakes
     * spill over a chunk's edge, and those of a chunk decorated after its neighbour landed on the neighbour's
     * finished track (a lake took fourteen blocks of line away, 2026-12-24).
     */
    static void tidyRound(WorldGenLevel level, ServerLevel server, RailLine line, int chunkX, int chunkZ) {
        for (int dz = -1; dz <= 1; dz++) {
            for (int dx = -1; dx <= 1; dx++) {
                int x0 = (chunkX + dx) << 4, z0 = (chunkZ + dz) << 4;
                if (dx == 0 && dz == 0 || !line.near(x0, z0, 3)) continue;
                if (!level.getChunk(chunkX + dx, chunkZ + dz).getPersistedStatus().isOrAfter(ChunkStatus.FEATURES)) continue;
                int townCut = inTown(level, x0, z0, false) ? townEnd(line) : line.length();
                if (townCut > 0) new RailLineBuilder(level, server, line, x0, z0, false).tidy(townCut);
            }
        }
    }

    /** Puts back what is missing of the bed and takes away what stands in the trains' way. */
    private void tidy(int townCut) {
        boolean mended = false;
        for (int c = 0; c < 256; c++) {
            x = x0 + (c & 15);
            z = z0 + (c >> 4);
            int best = 13;                                  // rounds to 3
            for (int j = 0; j < Math.min(n, townCut); j++) {
                int d = (line.cx[j] - x) * (line.cx[j] - x) + (line.cz[j] - z) * (line.cz[j] - z);
                if (d < best) {
                    best = d;
                    i = j;
                }
            }
            if (best == 13) continue;
            k = (int) Math.round(Math.sqrt(best));
            sec = plan.section(i);
            if (sec.kind == RailPlan.PORTAL || i == 0 || i == n - 1 || line.terminus() && i == n - 2) continue;
            st = sec.style;
            y = ys[i];
            if (gone(y - 1) || gone(y - 2)) {
                g = ground(level, x, z, false);
                for (int yy = y - 3; yy > g && ((i & 7) == 0 && k != 1 || yy == y - 3); yy--) body(yy);
                body(y - 2);
                ballast();
                if (sec.kind == RailPlan.BRIDGE) guard();
                mended = true;
            }
            for (int yy = y; yy <= crown(); yy++) {
                BlockState s = level.getBlockState(new BlockPos(x, yy, z));
                if (s.isAir() || TrackBlock.isTrack(s) || s.is(Blocks.LANTERN) || s.is(Blocks.CHAIN)) continue;
                if (k == 3 && !softOrPlant(s) || k == 3 && s.is(st.log().getBlock())) continue;   // props and walls
                set(yy, Blocks.AIR.defaultBlockState());
                mended = true;
            }
        }
        if (!mended) return;
        placeTrack(townCut);
    }

    private boolean gone(int yy) {
        BlockState s = level.getBlockState(new BlockPos(x, yy, z));
        return s.isAir() || s.canBeReplaced() || !s.getFluidState().isEmpty();
    }

    private void run(int townCut) {
        // nearest centre cell for every column of the chunk
        int[] bestI = new int[256], bestD = new int[256];
        int far = REACH * REACH + REACH;                   // rounds to REACH
        java.util.Arrays.fill(bestD, Integer.MAX_VALUE);
        int lo = -1, hi = -1;
        for (int j = 0; j < Math.min(n, townCut); j++) {
            int cx = line.cx[j] - x0, cz = line.cz[j] - z0;
            if (cx < -REACH || cx > 15 + REACH || cz < -REACH || cz > 15 + REACH) continue;
            if (lo < 0) lo = j;
            hi = j;
            for (int wz = Math.max(0, cz - REACH); wz <= Math.min(15, cz + REACH); wz++) {
                for (int wx = Math.max(0, cx - REACH); wx <= Math.min(15, cx + REACH); wx++) {
                    int d = (wx - cx) * (wx - cx) + (wz - cz) * (wz - cz), c = wz * 16 + wx;
                    if (d <= far && d < bestD[c]) {
                        bestD[c] = d;
                        bestI[c] = j;
                    }
                }
            }
        }
        if (lo < 0) return;
        for (int c = 0; c < 256; c++) {
            if (bestD[c] == Integer.MAX_VALUE) continue;
            x = x0 + (c & 15);
            z = z0 + (c >> 4);
            i = bestI[c];
            k = (int) Math.round(Math.sqrt(bestD[c]));
            int bx = x - line.cx[i], bz = z - line.cz[i];
            // a station on the line: the columns behind the first cell are the station's own lot, leave them
            if (i == 0 && line.stationStart() && bx * line.dirX(0) + bz * line.dirZ(0) < 0) continue;
            // a line running into the parent's line: past its last cell is that line's bed, leave it
            // (and one that ends at buffers stops there)
            if (i == n - 1 && (line.joinsLine() || line.terminus()) && bx * line.dirX(n - 1) + bz * line.dirZ(n - 1) > 0) continue;
            side = Integer.signum(bz * line.dirX(i) - bx * line.dirZ(i));
            y = ys[i];
            sec = plan.section(i);
            st = sec.style;
            g = ground(level, x, z, live);
            switch (sec.kind) {
                case RailPlan.BRIDGE -> bridge();
                case RailPlan.TUNNEL -> tunnel();
                case RailPlan.PORTAL -> townPortal();
                default -> bed();
            }
            if (line.terminus() && i >= n - 2) buffers();
        }
        placeTrack(townCut);
        poles(lo, hi);
        for (RailHalt h : plan.halts) {
            if (Math.max(Math.abs(line.cx[h.cell()] - x0 - 8), Math.abs(line.cz[h.cell()] - z0 - 8)) < h.half() + 20) {
                h.build(level, server, plan.section(h.cell()).style, x0, z0, live);
            }
        }
        for (BlockPos p : joints) join(p, true);
    }

    /** Where a line ends for good: a striped beam on stone blocks across the track, and a wall behind it. */
    private void buffers() {
        if (k > 4) return;
        if (i == n - 1) {
            for (int yy = y - 1; yy <= y + 2; yy++) body(yy);
            set(y + 3, st.cap());
            air(y + 4, y + 14);                             // no bridge truss stands on top of it
        } else if (k <= 2) {
            set(y, Blocks.POLISHED_ANDESITE.defaultBlockState());
            set(y + 1, ((across() & 1) == 0 ? Blocks.RED_CONCRETE : Blocks.WHITE_CONCRETE).defaultBlockState());
            air(y + 2, y + 14);
        } else {
            air(y + 4, y + 14);
        }
    }

    /** How far across the line this column lies, to one side or the other. */
    private int across() {
        return (x - line.cx[i]) * line.dirZ[i] + (z - line.cz[i]) * line.dirX[i];
    }

    /** Telegraph poles along the open line. */
    private void poles(int lo, int hi) {
        for (int j = lo; j <= hi; j++) {
            if (j % 32 != 16 || line.curved(j, 0)) continue;
            boolean halt = false;
            for (RailHalt h : plan.halts) halt |= Math.abs(h.cell() - j) < h.half() + 6;
            if (halt) continue;
            RailPlan.Section s = plan.section(j);
            if (s.kind != RailPlan.FILL || j - s.start < 3 || s.end - j < 3 || plan.ground[j] - ys[j] > 4) continue;
            int px = line.cx[j] - line.dirZ[j] * 5, pz = line.cz[j] + line.dirX[j] * 5;
            if (px < x0 || px > x0 + 15 || pz < z0 || pz > z0 + 15) continue;
            if (other[(pz - z0) * 16 + px - x0] != Integer.MIN_VALUE) continue;
            int base = Math.max(ground(level, px, pz, live), ys[j] - 3);
            for (int yy = base + 1; yy <= base + 6; yy++) level.setBlock(new BlockPos(px, yy, pz), Blocks.SPRUCE_FENCE.defaultBlockState(), 2);
            level.setBlock(new BlockPos(px, base + 7, pz), Blocks.SPRUCE_SLAB.defaultBlockState(), 2);
        }
    }

    // ------------------------------------------------------------------ writing

    /** Sets a block of the column, but never into another line's bed or the room its trains need. */
    private void set(int yy, BlockState s) {
        int oy = other[(z - z0) * 16 + x - x0];
        if (oy != Integer.MIN_VALUE && yy >= oy - 2 && yy <= oy + 7 && (k > 3 || Math.abs(oy - y) > 1)) return;
        BlockPos p = new BlockPos(x, yy, z);
        // another line's rails (where two lines meet) stay
        if (oy != Integer.MIN_VALUE && TrackBlock.isTrack(level.getBlockState(p))) return;
        level.setBlock(p, s, 2);
        if (joins(s)) joints.add(p);
    }

    private void body(int yy) {
        set(yy, st.body(x, yy, z));
    }

    /** Masonry from {@code to} down to {@code from}. */
    private void mass(int from, int to) {
        for (int yy = from; yy <= to; yy++) body(yy);
    }

    private void air(int from, int to) {
        for (int yy = from; yy <= to; yy++) {
            BlockState s = level.getBlockState(new BlockPos(x, yy, z));
            if (s.is(BlockTags.LOGS)) wholeTree(level, new BlockPos(x, yy, z), x0, z0, live);
            if (!s.isAir() && !(TrackBlock.isTrack(s))) set(yy, Blocks.AIR.defaultBlockState());
        }
    }

    /** A tree in the way goes as a whole, or its crown would hang in the air; only as far as a chunk being made may reach. */
    static void wholeTree(WorldGenLevel level, BlockPos log, int x0, int z0, boolean live) {
        TreeFeller.fell(level, log, p -> live ? level.hasChunk(p.getX() >> 4, p.getZ() >> 4)
                : p.getX() >= x0 - 16 && p.getX() < x0 + 32 && p.getZ() >= z0 - 16 && p.getZ() < z0 + 32);
    }

    /** Trunks cut through by the line don't hang in the air over it. */
    private void hangingTrunk(int from) {
        for (int yy = from; yy < from + 60 && level.getBlockState(new BlockPos(x, yy, z)).is(BlockTags.LOGS); yy++) {
            set(yy, Blocks.AIR.defaultBlockState());
        }
    }

    private void lantern(int yy, boolean hanging) {
        set(yy, Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, hanging));
    }

    /** A beam or log lying along the track, or across it. */
    private BlockState lying(BlockState s, boolean along) {
        boolean ew = line.dirX(i) != 0;
        return s.setValue(RotatedPillarBlock.AXIS, ew == along ? Direction.Axis.X : Direction.Axis.Z);
    }

    private static boolean joins(BlockState s) {
        return s.getBlock() instanceof WallBlock || s.getBlock() instanceof IronBarsBlock;
    }

    /** Joins a wall or railing to its neighbours; at the chunk's edge also the one next door to it. */
    private void join(BlockPos p, boolean first) {
        BlockState s = level.getBlockState(p);
        if (!joins(s)) return;
        BlockState now = Block.updateFromNeighbourShapes(s, level, p);
        if (now != s) level.setBlock(p, now, 2 | 16);
        if (!first) return;
        for (Direction d : Direction.Plane.HORIZONTAL) {
            BlockPos q = p.relative(d);
            if (q.getX() < x0 || q.getX() > x0 + 15 || q.getZ() < z0 || q.getZ() > z0 + 15) join(q, false);
        }
    }

    // ------------------------------------------------------------------ the ground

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

    /** Top of the water standing on this column's ground, or the ground itself when it is dry. */
    private int waterTop() {
        int w = g;
        while (w - g < 60 && !level.getBlockState(new BlockPos(x, w + 1, z)).getFluidState().isEmpty()) w++;
        return w;
    }

    /** The land's own top block, for the sides of banks and cuttings: grass, sand, snow, whatever lies here. */
    private BlockState turf() {
        BlockState s = level.getBlockState(new BlockPos(x, g, z));
        if (s.is(Blocks.DIRT) || s.isAir() || s.is(BlockTags.LEAVES)) return Blocks.GRASS_BLOCK.defaultBlockState();
        return s;
    }

    /** What a bank is filled with under its turf: never something that falls. */
    private static BlockState filling(BlockState turf) {
        if (turf.is(Blocks.SAND) || turf.is(Blocks.SANDSTONE)) return Blocks.SANDSTONE.defaultBlockState();
        if (turf.is(Blocks.RED_SAND) || turf.is(Blocks.RED_SANDSTONE)) return Blocks.RED_SANDSTONE.defaultBlockState();
        if (turf.is(Blocks.GRASS_BLOCK) || turf.is(BlockTags.DIRT)) return Blocks.DIRT.defaultBlockState();
        return turf.getBlock() instanceof FallingBlock ? Blocks.STONE.defaultBlockState() : turf;
    }

    private void ballast() {
        set(y - 1, (k <= 2 ? Blocks.GRAVEL : Blocks.COARSE_DIRT).defaultBlockState());
    }

    // ------------------------------------------------------------------ bank and cutting

    /** Cells between two walkways under a bank high enough for one. */
    private static final int WALKWAY = 72;

    private void bed() {
        BlockState turf = turf(), fill = filling(turf);
        int wet = waterTop();
        if (k <= 3) {
            if (wet > g) {
                // a stream or a pond's edge: the water keeps its way under a stone deck
                if (wet >= y - 1) {
                    for (int yy = g + 1; yy <= y - 3; yy++) set(yy, Blocks.STONE.defaultBlockState());
                } else if (k == 0 && (i & 3) == 0) {
                    mass(g + 1, y - 4);
                }
                if (y - 3 > g) body(y - 3);
            } else if (!walkway()) {
                for (int yy = g + 1; yy <= y - 2; yy++) set(yy, y - 2 - yy > 2 ? Blocks.STONE.defaultBlockState() : fill);
            }
            set(y - 2, Blocks.STONE.defaultBlockState());
            ballast();
            int clear = Math.max(g, y + 7) + (g > y ? 2 : 4);
            air(y, clear);
            hangingTrunk(clear + 1);
            return;
        }
        if (wet > g) {
            // below water level the line runs in a walled trough
            if (k == 4 && wet >= y - 1) mass(Math.max(g + 1, y - 3), wet + 1);
            return;
        }
        int top = y - 1 - (k - 3);                          // the bank's slope
        if (top > g) {
            if (walkway()) return;
            for (int yy = g + 1; yy < top; yy++) set(yy, fill);
            set(top, turf);
            return;
        }
        // the cutting: a foot wall where it is deep, then a slope
        boolean deep = plan.ground[i] - y >= 5;
        if (deep && k == 4 && g >= y) {
            int up = Math.min(g, y + 3);
            mass(y - 1, up);
            air(up + 1, g + 8);
            return;
        }
        int bottom = deep ? y + 4 + (k - 5) : y + (k - 4);
        if (g >= bottom) {
            air(bottom, g + 8);
            set(bottom - 1, turf);
        } else if (k <= 5) {
            air(Math.max(g + 1, y), y + 7);                 // trees off the line side
        }
    }

    /** A stone archway through a high bank, so nobody has to climb over the line. True when it built this column. */
    private boolean walkway() {
        int c = Math.floorDiv(i, WALKWAY) * WALKWAY + WALKWAY / 2, d = Math.abs(i - c);
        if (d > 2 || c < sec.start + 4 || c > sec.end - 4 || line.curved(c, 3)) return false;
        int floor = (int) Math.round(plan.ground[c]) - 1, crown = ys[c] - 3;
        if (crown - floor != 3 || ys[c - 3] != ys[c] || ys[c + 3] != ys[c]) return false;
        int top = k <= 3 ? y - 3 : y - 1 - (k - 3);
        if (d == 2) {
            mass(Math.min(g + 1, floor), Math.max(top, k <= 5 ? crown : 0));
            return true;
        }
        if (floor > g) mass(g + 1, floor);
        else set(floor, st.trim());
        air(floor + 1, floor + 2);
        if (k <= 6) set(crown, k == 6 ? st.trim() : st.body(x, crown, z));
        if (k == 0 && d == 0) lantern(crown - 1, true);
        return true;
    }

    // ------------------------------------------------------------------ tunnels

    /** Highest free block over the bed at this distance from the middle: an arched roof over the tallest chimney. */
    private int crown() {
        return y + (k <= 1 ? 7 : k == 2 ? 6 : 5);
    }

    /** A block of the tunnel's lining: the country line leaves sound rock bare. */
    private void lining(int yy, boolean rib) {
        if (rib) {
            set(yy, st.trim());
            return;
        }
        if (st.timber()) {
            BlockState s = level.getBlockState(new BlockPos(x, yy, z));
            if (s.is(BlockTags.BASE_STONE_OVERWORLD) || s.is(BlockTags.TERRACOTTA)) return;
        }
        body(yy);
    }

    private void tunnel() {
        int t = i - sec.start, e = Math.min(t, sec.end - i);
        boolean mouth = e == 0;
        if (k > 4) {
            if (mouth && k <= 7) {                          // the portal's face, stepped down into the hill
                int top = y + 11 - (k - 5) * 2;
                mass(Math.min(g + 1, y - 1), top - 1);
                set(top, st.trim());
                air(top + 1, Math.max(g, top) + 3);
            }
            return;
        }
        boolean rib = mouth || t % 8 == 0 && !st.timber();
        // where the hillside falls away the wall opens in a row of pillars
        boolean open = g < y + 1 && !mouth;
        if (k == 4) {
            for (int yy = y - 2; yy <= y + 6; yy++) {
                if (open && t % 5 != 0 && yy >= y && yy <= y + 4) {
                    if (yy == y) set(yy, st.parapet());
                    else set(yy, Blocks.AIR.defaultBlockState());
                } else if (open) body(yy);
                else lining(yy, rib && yy >= y);
            }
            if (open) mass(g + 1, y - 3);
            if (st.modern() && t % 8 == 4 && !open) set(y + 4, Blocks.SEA_LANTERN.defaultBlockState());
        } else {
            if (g < y - 2) mass(g + 1, y - 3);
            set(y - 2, Blocks.STONE.defaultBlockState());
            ballast();
            int crown = crown();
            air(y, crown);
            for (int yy = crown + 1; yy <= y + 8; yy++) if (yy == crown + 1 || k == 3) lining(yy, rib && yy == crown + 1);
            if (st.timber() && !mouth && t % 6 == 3) {      // pit props
                if (k == 3) for (int yy = y; yy <= y + 4; yy++) set(yy, st.log());
                set(k == 3 ? y + 5 : crown + 1, lying(st.log(), false));
            }
            if (!st.modern() && k == 3 && t % 12 == 6 && side == ((t / 12 & 1) == 0 ? 1 : -1)) lantern(y + 5, true);
        }
        if (mouth) {
            int from = k == 4 ? y + 7 : crown() + 2, top = y + 11;
            mass(from, top - 1);
            if (k == 0) for (int yy = y + 8; yy <= y + 9; yy++) set(yy, Blocks.CHISELED_STONE_BRICKS.defaultBlockState());
            set(top, st.trim());
            if (k == 4 || k == 0) set(top + 1, st.trim());
            else set(top + 1, st.cap());
            air(top + 2, Math.max(g, top) + 3);
        }
    }

    /** The end of a line at a town's edge with no station on it: a mound with a mouth where the line goes under. */
    private void townPortal() {
        int e = Math.min(i, n - 1 - i);                      // 0 at the very end of the line
        if (k <= 4) {
            if (k == 4) {
                for (int yy = y - 1; yy <= y + 6; yy++) body(yy);
            } else {
                mass(g + 1, y - 3);
                set(y - 2, Blocks.STONE.defaultBlockState());
                ballast();
                int crown = crown();
                for (int yy = y; yy <= crown; yy++) {        // the dark at the back: the line goes on underground
                    set(yy, e > 1 ? Blocks.AIR.defaultBlockState() : (e == 1 ? Blocks.BLACK_CONCRETE : Blocks.STONE).defaultBlockState());
                }
                for (int yy = crown + 1; yy <= y + 8; yy++) body(yy);
            }
        }
        if (k <= 9) {
            int top = y + 11 - Math.max(0, k - 4) - Math.max(0, e - (RailLine.PORTAL_LEN - 3)) * 2;
            int from = k <= 4 ? y + (k == 4 ? 7 : 9) : g + 1;
            for (int yy = Math.max(g + 1, from); yy < top; yy++) set(yy, Blocks.DIRT.defaultBlockState());
            if (top > g && (k > 4 || top > y + 8)) set(top, Blocks.GRASS_BLOCK.defaultBlockState());
        }
        if (e == RailLine.PORTAL_LEN - 1 && k <= 6) {        // portal face
            for (int yy = y - 1; yy <= y + 10; yy++) if (k > 3 || yy < y || yy > crown()) set(yy, yy == y + 10 ? st.trim() : st.body(x, yy, z));
        }
    }

    // ------------------------------------------------------------------ bridges

    /** Distance from the nearest pier's middle, and which pier, when a bridge is cut into equal spans. */
    private double pier(double pitch) {
        double t = i - sec.start;
        return Math.abs(t - Math.round(t / pitch) * pitch);
    }

    private double pitch(int wanted) {
        double len = sec.length() - 1;
        return len / Math.max(1, Math.round(len / wanted));
    }

    private void bridge() {
        // trees off the line, and the deck every kind shares
        if (k <= 6) {
            air(Math.max(g + 1, k <= 4 ? y : y - 3), y + 10);
            hangingTrunk(y + 11);
        }
        if (k <= 3) {
            set(y - 2, sec.type == RailPlan.TRESTLE ? Blocks.SPRUCE_PLANKS.defaultBlockState() : st.body(x, y - 2, z));
            ballast();
            guard();
        }
        // where it meets the land: a solid block of masonry, with wings that hold the bank behind it
        int e = Math.min(sec.landStart ? i - sec.start : 99, sec.landEnd ? sec.end - i : 99);
        if (e <= 1) {
            int top = k <= 4 ? y - 1 : y - 1 - (k - 5);
            if (k > 3 && top > g) {
                mass(g + 1, top - 1);
                set(top, st.trim());
            } else if (k <= 3) mass(g + 1, y - 3);
        }
        switch (sec.type) {
            case RailPlan.TRUSS -> truss();
            case RailPlan.TRESTLE -> trestle();
            case RailPlan.SUSPENSION -> suspension();
            case RailPlan.CONCRETE -> concrete();
            default -> arches();
        }
    }

    /** Cattle guard: bars over a pit where a bridge leaves the land. Trains and people cross, beasts turn back. */
    private void guard() {
        if (sec.landStart && i - sec.start >= 2 && i - sec.start <= 4 || sec.landEnd && sec.end - i >= 2 && sec.end - i <= 4) {
            set(y - 1, ModTransit.CATTLE_GUARD.get().defaultBlockState()
                    .setValue(CattleGuardBlock.AXIS, line.dirX(i) != 0 ? Direction.Axis.X : Direction.Axis.Z));
        }
    }

    private void pierBlock(int from, int to) {
        // a wider foot, and a course of trim at its top
        for (int yy = from; yy <= to; yy++) set(yy, yy == to ? st.trim() : st.body(x, yy, z));
    }

    private void lamp(double pitch) {
        double q = pier(pitch);
        if (k != 4 || q > 0.5) return;
        set(y, st.trim());
        set(y + 1, st.parapet());
        lantern(y + 2, false);
    }

    private void arches() {
        double pitch = pitch(sec.drop > 16 ? 17 : 13), q = pier(pitch), m = pitch / 2 - q, half = pitch / 2 - 1.5;
        if (k > 5) return;
        if (k == 5) {                                       // buttresses up the piers
            if (q <= 1) {
                pierBlock(g + 1, y - 4);
            } else if (q <= 2) mass(g + 1, Math.min(g + 2, y - 5));
            return;
        }
        if (q <= 1.5) {
            mass(g + 1, y - 3);
        } else {
            if (q <= 2.5) mass(g + 1, Math.min(g + 2, y - 5));
            double rise = Math.min(half, Math.max(2, sec.drop - 4));
            int fall = (int) Math.round(rise * (1 - Math.sqrt(Math.max(0, 1 - (m / half) * (m / half)))));
            for (int yy = y - 3 - fall; yy <= y - 3; yy++) {
                if (yy <= g) continue;
                set(yy, k == 4 && yy == y - 3 - fall ? st.trim() : st.body(x, yy, z));
            }
            // tall ones stand in tiers, like an aqueduct
            for (int crown = y - 21; crown - fall > g + 7; crown -= 18) {
                if (k <= 3) for (int yy = crown - fall; yy <= crown + 1; yy++) set(yy, yy == crown - fall && k == 3 ? st.trim() : st.body(x, yy, z));
            }
        }
        if (k == 4) {
            set(y - 2, st.trim());
            body(y - 1);
            set(y, st.parapet());
            lamp(pitch);
        }
    }

    private void truss() {
        double pitch = pitch(44), q = pier(pitch);
        int t = i - sec.start, len = sec.length();
        if (q <= 1.5 && k <= 5) pierBlock(g + 1, y - 3);
        else if (q <= 2.5 && k <= 5) mass(g + 1, Math.min(waterTop() + 1, y - 4));
        if (k > 4) return;
        // panels of nine or a little more, so both ends close on a post and the eight-high braces fit between
        int panel = Math.max(1, (len - 1) / 9);
        double p = (len - 1) / (double) panel;
        int n = (int) (t / p);
        if (Math.round((n + 1) * p) <= t) n++;
        if (Math.round(n * p) > t) n--;
        int lo = (int) Math.round(n * p), hi = (int) Math.round((n + 1) * p);
        // each panel has one brace, all of it one way, climbing toward the middle of the bridge from the foot of one
        // post to the head of the next: measured from that foot, so a step in the deck does not break it in two
        boolean post = t == lo, fore = lo + hi <= len - 1;
        int foot = fore ? lo : Math.min(hi, len - 1), run = Math.abs(t - foot) - 1, spare = Math.max(0, hi - lo - 9);
        int from = 1 + spare / 2, rise = run - spare / 2;  // plates at both ends take up what a wide panel has over
        int braceY = ys[sec.start + foot] + Math.max(0, Math.min(7, rise));
        boolean plate = run < from || rise >= 7;
        Direction way = Direction.fromDelta(line.dirX(i), 0, line.dirZ(i));
        BlockState brace = ModTransit.STEEL_BRACE.get().defaultBlockState()
                .setValue(FacingPropBlock.FACING, way == null ? Direction.NORTH : fore ? way : way.getOpposite());
        BlockState along = lying(st.steel(), true);
        if (k == 4) {
            set(y - 2, along);
            set(y - 1, along);
            for (int yy = y; yy <= y + 7; yy++) {
                if (post) set(yy, st.steel());
                else if (plate && (run < from ? yy <= braceY : yy >= braceY)) set(yy, along);
                else if (!plate && yy == braceY) set(yy, brace);
                else if (!plate && (run == from && yy < braceY || rise == 6 && yy > braceY)) set(yy, along);   // seated on its plate
                else if (yy == y) set(yy, Blocks.IRON_BARS.defaultBlockState());
            }
            set(y + 8, along);
            // where the deck steps up the top beam overlaps itself, corner to corner looks cut through
            if (t > 0 && ys[i - 1] > y || t < len - 1 && ys[i + 1] > y) set(y + 9, along);
        } else if (post) {
            set(y + 8, lying(st.steel(), false));
            if (k == 3) lantern(y + 7, true);
        }
        if (k <= 3 && post) set(y - 3, lying(st.steel(), false));
    }

    private void trestle() {
        double pitch = pitch(6), q = pier(pitch);
        int from = y - 4;
        BlockState along = lying(st.log(), true), across = lying(st.log(), false);
        if (k == 1 || k == 3) set(y - 3, along);
        if (k == 4) {
            set(y - 2, Blocks.SPRUCE_PLANKS.defaultBlockState());
            set(y - 1, along);
            set(y, Blocks.COBBLESTONE_WALL.defaultBlockState());
            lamp(pitch * 2);
        }
        if (q <= 0.5) {
            if (k <= 4) set(y - 3, across);
            for (int yy = from; yy > g; yy--) {
                int down = from - yy, leg = 3 + down / 5;       // the outer legs rake outward
                if (k == 1 || k == leg) set(yy, yy <= g + 1 ? st.body(x, yy, z) : st.log());
                else if (k < leg && down % 6 == 5) set(yy, across);
            }
        } else if (k == 3) {
            for (int yy = from - 5; yy > g; yy -= 6) set(yy, along);
        }
    }

    private void suspension() {
        int len = sec.length(), t = i - sec.start, a = (int) Math.round(len * 0.22), b = len - 1 - a;
        int tower = Math.min(a, b), tall = Math.min(34, 10 + len / 7);
        int d = Math.min(Math.abs(t - a), Math.abs(t - b));
        BlockState along = lying(st.steel(), true), across = lying(st.steel(), false);
        if (k <= 4) set(y - 3, k == 4 || t % 4 == 0 ? along : st.body(x, y - 3, z));
        if (k == 4) {
            set(y - 2, along);
            set(y - 1, along);
            set(y, st.modern() ? st.parapet() : Blocks.IRON_BARS.defaultBlockState());
            if (t % 14 == 7) {
                set(y, st.steel());
                lantern(y + 1, false);
            }
        }
        // the towers: two legs outside the deck, tied together over and under it
        if (d <= 1) {
            int yt = ys[sec.start + (Math.abs(t - a) <= 1 ? a : b)];
            if (k == 5 || k == 6) {
                for (int yy = g + 1; yy <= yt + tall; yy++) set(yy, yy > yt + tall - 2 || yy == yt + 10 ? st.trim() : st.body(x, yy, z));
                if (d == 0 && k == 5) lantern(yt + tall + 1, false);
            } else {
                for (int yy : new int[]{yt - 5, yt - 4, yt + 10, yt + 11, yt + (tall + 11) / 2, yt + tall - 2, yt + tall - 1}) {
                    if (yy < y - 3 || yy > y + 8) set(yy, st.body(x, yy, z));
                }
                if (k == 4) for (int yy = y + 1; yy <= yt + 9; yy++) set(yy, st.body(x, yy, z));
                mass(g + 1, Math.min(yt - 6, waterTop() + 3));
            }
            return;
        }
        if (d <= 3 && k <= 7) mass(g + 1, Math.min(waterTop() + 1, y - 5));
        if (k == 5) {
            // the main cable hangs between the towers and runs down to the ends
            double here = cable(t, a, b, len, tall), next = Math.max(
                    cable(t - 1, a, b, len, tall) + (t > 0 ? ys[i - 1] - y : 0),
                    cable(t + 1, a, b, len, tall) + (t < len - 1 ? ys[i + 1] - y : 0));
            int lo = y + (int) Math.round(here), hi = Math.max(lo, y + (int) Math.round(next) - 1);
            for (int yy = lo; yy <= hi; yy++) set(yy, along);
            if (t % 4 == 0) {
                for (int yy = y; yy < lo; yy++) set(yy, Blocks.CHAIN.defaultBlockState());
                set(y - 1, across);
            }
        }
    }

    /** Height of the main cable over the rails at cell {@code t}. */
    private static double cable(int t, int a, int b, int len, int tall) {
        if (t < a) return 1 + (tall - 1) * Math.pow(Math.max(0, t) / (double) a, 1.25);
        if (t > b) return 1 + (tall - 1) * Math.pow(Math.max(0, len - 1 - t) / (double) (len - 1 - b), 1.25);
        double u = (t - (a + b) / 2.0) / ((b - a) / 2.0);
        return 3 + (tall - 3) * u * u;
    }

    private void concrete() {
        double pitch = pitch(20), q = pier(pitch);
        if (q <= 1.5 && k <= 4) {                           // a column with a hammer head
            if (k <= 1) mass(g + 1, y - 4);
            for (int j = 0; j < 3; j++) if (k <= 4 - j && y - 4 - j > g) body(y - 4 - j);
        }
        if (q <= 2.5 && k <= 2) mass(g + 1, Math.min(waterTop() + 1, y - 5));
        if (k <= 3) body(y - 3);
        if (k == 4) {
            set(y - 2, st.trim());
            body(y - 1);
            body(y);
            set(y + 1, st.parapet());
            if (q <= 0.5) {                                 // masts that carry the wires
                for (int yy = y + 1; yy <= y + 9; yy++) set(yy, st.steel());
                lantern(y + 10, false);
            }
        } else if (q <= 0.5 && k <= 3) {
            set(y + 9, lying(st.steel(), false));
            if (k == 1) set(y + 8, Blocks.CHAIN.defaultBlockState());
            if (k == 3) lantern(y + 8, true);
        }
    }

    // ------------------------------------------------------------------ rails

    /** Track of every line that runs through this chunk, worked out together so they join where they meet. */
    private void placeTrack(int townCut) {
        TrackLayer track = new TrackLayer();
        boolean town = townCut < n;
        addTrack(track, line, townCut);
        for (RailLine o : near) if (o != line) addTrack(track, o, town ? townEnd(o) : o.length());
        track.place(level, p -> p.getX() >= x0 && p.getX() <= x0 + 15 && p.getZ() >= z0 && p.getZ() <= z0 + 15);
    }

    private void addTrack(TrackLayer track, RailLine l, int cut) {
        int m = 8;
        if (!l.touches(x0 - m, z0 - m, x0 + 15 + m, z0 + 15 + m)) return;
        double[] e = l.plan(server).edges;
        boolean concrete = l.from.tier() >= 3 || Continent.orFirst(server) == Continent.SECOND;
        // where other lines run into this one
        java.util.BitSet points = new java.util.BitSet();
        for (RailLine c : near) {
            if (c.joins != l) continue;
            int j = c.joinIndex;
            if (j < 0 || j + RailLine.POINTS_LEN >= l.length() || j >= cut) continue;
            points.set(j, j + RailLine.POINTS_LEN);
            if (Math.max(Math.abs(l.cx[j] - x0 - 8), Math.abs(l.cz[j] - z0 - 8)) > 48) continue;
            int dx = l.dirX[j], dz = l.dirZ[j];
            boolean right = c.joinsFrom(-dz, dx);
            int ax = right ? dz : -dz, az = right ? -dx : dx;             // away from the branch
            List<BlockPos> stands = List.of(new BlockPos(l.cx[j + 2] + ax * 3, onBed(e, j + 2), l.cz[j + 2] + az * 3));
            List<BlockPos> signals = List.of(new BlockPos(l.cx[j - 8] + ax * 3, onBed(e, j - 8), l.cz[j - 8] + az * 3));
            track.turnout(new TrackLayer.Turnout(l.cx[j], l.plan(server).y[j], l.cz[j], dx, dz, right, RailLine.POINTS_LEN,
                    List.of(RailLine::off), q -> {
                        int i = Math.max(0, Math.min(e.length - 2, j + (int) q));
                        return e[i] + (e[i + 1] - e[i]) * (j + q - i);
                    }, concrete, stands, signals));
        }
        int from = l.stationStart() ? 0 : 2, to = Math.min(cut, l.joinsLine() ? l.length() : l.length() - 2);
        for (int i = from; i < to; i++) {
            if (points.get(i) || l.curved(i, 0)) continue;
            if (l.cx[i] < x0 - 4 || l.cx[i] > x0 + 19 || l.cz[i] < z0 - 4 || l.cz[i] > z0 + 19) continue;
            track.straight(l.cx[i], l.cz[i], l.dirX[i], l.dirZ[i], e[i], e[i + 1], concrete);
        }
        for (List<double[]> run : l.curves(e, cut)) {
            for (double[] q : run) {
                if (q[0] < x0 - 6 || q[0] > x0 + 22 || q[1] < z0 - 6 || q[1] > z0 + 22) continue;
                track.curve(run, concrete);
                break;
            }
        }
    }

    /** The lowest block that stands clear of the bed at cell {@code i}, slope and all. */
    private static int onBed(double[] edges, int i) {
        return (int) Math.ceil(Math.max(edges[i], edges[i + 1]) - 1e-6);
    }

    /** Where a line's own works stop inside a town: after the run out of its station, or at once. */
    private static int townEnd(RailLine l) {
        return l.stationStart() ? RailLine.STATION_RUN + 24 : 0;
    }

    // ------------------------------------------------------------------ towns

    /** The line goes underground inside towns: nothing is built in a chunk any town covers. */
    private static boolean inTown(WorldGenLevel level, int x0, int z0, boolean live) {
        for (int dx = 0; dx <= 16; dx += 8) {
            for (int dz = 0; dz <= 16; dz += 8) {
                if (SettlementPlanner.findCachedPlanCovering(Continent.orFirst(level.getLevel()), x0 + dx, z0 + dz) != null) return true;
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
