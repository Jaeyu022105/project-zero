package com.projectzero.gates.red.world;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

/**
 * Chunk-clipped intricate architectural detail primitives for **The Drowned Colonnade v2** (§9):
 * fluted columns with stair bases &amp; capitals, cornices &amp; trapdoor friezes, glazed mosaic floors,
 * multi-size block statues (standing &amp; toppled), fountains, half-sunk boats, collapsed shelves,
 * suspended scale-pans, waterwheels, and rubble-sealed hidden chambers.
 *
 * <p>Every placement is strictly clipped to {@code chunkBox} so calling across chunks is fast and exact.
 * TODO(claude-art): restyle Aurelline marble relief blocks, bronze fittings, and statue carvings.
 */
public final class DrownedColonnadeDetail {
    private DrownedColonnadeDetail() {}

    public static void set(ServerLevelAccessor level, BoundingBox box, int x, int y, int z, BlockState state) {
        if (!box.isInside(x, y, z)) return;
        level.setBlock(new BlockPos(x, y, z), state, Block.UPDATE_CLIENTS);
    }

    /** Fluted marble column with stair-ring base, weathered shaft, flared capital (or jagged snapped top). */
    public static void placeColumn(ServerLevelAccessor level, BoundingBox box, RedWorldPalette pal,
                                   int x, int baseY, int z, int height, boolean snapped, boolean addCapital) {
        if (x + 1 < box.minX() || x - 1 > box.maxX() || z + 1 < box.minZ() || z - 1 > box.maxZ()) return;
        // Base plinth & flared stair ring
        set(level, box, x, baseY, z, pal.marbleTrim());
        for (Direction d : Direction.Plane.HORIZONTAL) {
            set(level, box, x + d.getStepX(), baseY, z + d.getStepZ(),
                    pal.marbleStairsBlock().defaultBlockState()
                            .setValue(StairBlock.FACING, d.getOpposite())
                            .setValue(StairBlock.HALF, Half.BOTTOM));
        }
        int actualH = snapped ? Math.max(3, height / 2 + Math.floorMod(x * 7 + z * 13, Math.max(2, height / 3))) : height;
        for (int dy = 1; dy < actualH; dy++) {
            set(level, box, x, baseY + dy, z, dy % 4 == 0 ? pal.marbleTrim() : pal.marblePillar());
        }
        if (!snapped && addCapital) {
            int topY = baseY + actualH;
            set(level, box, x, topY, z, pal.verdigrisAccent());
            for (Direction d : Direction.Plane.HORIZONTAL) {
                set(level, box, x + d.getStepX(), topY, z + d.getStepZ(),
                        pal.marbleStairsBlock().defaultBlockState()
                                .setValue(StairBlock.FACING, d.getOpposite())
                                .setValue(StairBlock.HALF, Half.TOP));
            }
        } else if (snapped) {
            set(level, box, x, baseY + actualH, z, pal.marbleSlab());
            // Fallen column drum resting nearby
            int ox = ((x + z) & 1) == 0 ? 2 : -2;
            set(level, box, x + ox, baseY, z + 1, pal.marblePillar());
            set(level, box, x + ox + (ox > 0 ? 1 : -1), baseY, z + 1, pal.marbleTrim());
        }
    }

    /** Decorative cornice &amp; oxidized-copper frieze band along a wall edge (never a flat wall!). */
    public static void placeCorniceEdge(ServerLevelAccessor level, BoundingBox box, RedWorldPalette pal,
                                        int x, int y, int z, Direction outward) {
        if (!box.isInside(x, y, z)) return;
        set(level, box, x, y, z, pal.marbleStairsBlock().defaultBlockState()
                .setValue(StairBlock.FACING, outward.getOpposite())
                .setValue(StairBlock.HALF, Half.TOP));
        set(level, box, x, y + 1, z, pal.weatheredVerdigris(x, y + 1, z));
        if (((x + z) & 1) == 0) {
            set(level, box, x + outward.getStepX(), y, z + outward.getStepZ(),
                    pal.trimTrapdoorBlock().defaultBlockState()
                            .setValue(TrapDoorBlock.FACING, outward)
                            .setValue(TrapDoorBlock.OPEN, true));
        }
    }

    /** Glazed terracotta floor mosaic tile pattern (cyan + light-blue geometric medallion). */
    public static BlockState mosaicFloorAt(RedWorldPalette pal, int x, int z, int cx, int cz) {
        int dx = x - cx;
        int dz = z - cz;
        int ring = (int) Math.round(Math.hypot(dx, dz));
        if (ring == 0) return pal.goldInlay();
        if (ring % 4 == 0) return pal.verdigrisAccent();
        Direction face = ((dx + dz) & 1) == 0
                ? (dx >= 0 ? Direction.EAST : Direction.WEST)
                : (dz >= 0 ? Direction.SOUTH : Direction.NORTH);
        BlockState base = (ring % 2 == 0) ? pal.mosaicTileA() : pal.mosaicTileB();
        return base.setValue(HorizontalDirectionalBlock.FACING, face);
    }

    /** Multi-size marble statue on a pedestal (standing, headless, or toppled). */
    public static void placeStatue(ServerLevelAccessor level, BoundingBox box, RedWorldPalette pal,
                                   int x, int y, int z, Direction facing, boolean tall, boolean headless) {
        if (x + 2 < box.minX() || x - 2 > box.maxX() || z + 2 < box.minZ() || z - 2 > box.maxZ()) return;
        // Pedestal
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                boolean corner = Math.abs(dx) == 1 && Math.abs(dz) == 1;
                set(level, box, x + dx, y, z + dz, corner ? pal.marbleSlab() : pal.marbleTrim());
            }
        }
        set(level, box, x, y + 1, z, pal.weatheredMarble(x, y + 1, z));
        // Legs & torso
        int bodyH = tall ? 4 : 2;
        for (int dy = 2; dy <= 1 + bodyH; dy++) {
            set(level, box, x, y + dy, z, dy == 2 ? pal.marblePillar() : pal.marble());
        }
        // Outstretched arms holding scales/staff
        Direction left = facing.getCounterClockWise();
        Direction right = facing.getClockWise();
        int armY = y + 1 + bodyH;
        set(level, box, x + left.getStepX(), armY, z + left.getStepZ(), pal.marbleWallBlock().defaultBlockState());
        set(level, box, x + right.getStepX(), armY, z + right.getStepZ(), pal.marbleWallBlock().defaultBlockState());
        set(level, box, x + right.getStepX(), armY + 1, z + right.getStepZ(), pal.verdigrisAccent());
        if (!headless) {
            set(level, box, x, armY + 1, z, pal.marbleTrim());
        }
    }

    /** Running tiered marble fountain with cyan water spilling into a mosaic basin. */
    public static void placeFountain(ServerLevelAccessor level, BoundingBox box, RedWorldPalette pal,
                                     int cx, int baseY, int cz, int radius) {
        if (cx + radius + 1 < box.minX() || cx - radius - 1 > box.maxX()
                || cz + radius + 1 < box.minZ() || cz - radius - 1 > box.maxZ()) return;
        for (int dz = -radius; dz <= radius; dz++) {
            for (int dx = -radius; dx <= radius; dx++) {
                double d = Math.hypot(dx, dz);
                if (d > radius + 0.4) continue;
                int x = cx + dx, z = cz + dz;
                set(level, box, x, baseY, z, mosaicFloorAt(pal, x, z, cx, cz));
                if (d >= radius - 0.8) {
                    set(level, box, x, baseY + 1, z, pal.marbleWallBlock().defaultBlockState());
                } else {
                    set(level, box, x, baseY + 1, z, Blocks.WATER.defaultBlockState());
                }
            }
        }
        // Center spire spilling water
        for (int dy = 1; dy <= 5; dy++) {
            set(level, box, cx, baseY + dy, cz, dy == 5 ? pal.verdigris() : pal.marblePillar());
        }
        set(level, box, cx, baseY + 6, cz, Blocks.WATER.defaultBlockState());
        set(level, box, cx, baseY + 4, cz, pal.lightBlock());
    }

    /** Half-sunk ancient wooden/marble harbour boat tilted in the lagoon shallows. */
    public static void placeSunkenBoat(ServerLevelAccessor level, BoundingBox box, RedWorldPalette pal,
                                       int cx, int waterY, int cz, boolean alongX) {
        if (cx + 7 < box.minX() || cx - 7 > box.maxX() || cz + 7 < box.minZ() || cz - 7 > box.maxZ()) return;
        for (int i = -5; i <= 5; i++) {
            int halfW = Math.abs(i) >= 4 ? 1 : 2;
            int tilt = i / 2; // Stern sunk under water, prow poking above!
            for (int j = -halfW; j <= halfW; j++) {
                int x = alongX ? cx + i : cx + j;
                int z = alongX ? cz + j : cz + i;
                int y = waterY - 1 + Math.max(-2, Math.min(2, tilt));
                boolean hullRim = Math.abs(j) == halfW || Math.abs(i) == 5;
                set(level, box, x, y, z, Blocks.DARK_OAK_PLANKS.defaultBlockState());
                if (hullRim) {
                    set(level, box, x, y + 1, z, Blocks.SPRUCE_STAIRS.defaultBlockState());
                }
            }
        }
        // Broken mast
        for (int dy = 0; dy <= 5; dy++) {
            set(level, box, cx, waterY + dy, cz, Blocks.SPRUCE_LOG.defaultBlockState());
        }
        set(level, box, cx, waterY + 4, cz + 1, Blocks.WHITE_WOOL.defaultBlockState());
        set(level, box, cx, waterY + 3, cz + 1, Blocks.COBWEB.defaultBlockState());
    }

    /** Overgrown colossal stone &amp; verdigris waterwheel spanning a channel (includes thick rim, hub disc &amp; vines). */
    public static void placeWaterWheel(ServerLevelAccessor level, BoundingBox box, RedWorldPalette pal,
                                       int cx, int cy, int cz, int radius, boolean alongX) {
        if (cx + radius + 3 < box.minX() || cx - radius - 3 > box.maxX()
                || cz + radius + 3 < box.minZ() || cz - radius - 3 > box.maxZ()) return;
        for (int a = -radius; a <= radius; a++) {
            for (int dy = -radius; dy <= radius; dy++) {
                double d = Math.hypot(a, dy);
                boolean rim = d >= radius - 1.5 && d <= radius + 0.3;
                boolean hub = d <= 2.2;
                boolean spoke = d < radius && (Math.abs(a) <= 1 || Math.abs(dy) <= 1 || Math.abs(Math.abs(a) - Math.abs(dy)) <= 1);
                if (!rim && !hub && !spoke) continue;
                int x = alongX ? cx + a : cx;
                int z = alongX ? cz : cz + a;
                BlockState st = hub ? pal.verdigris() : (rim ? pal.weatheredMarble(x, cy + dy, z) : pal.verdigrisAccent());
                if (rim && Math.floorMod(a * 5 + dy * 7, 5) == 0) st = pal.moss();
                // 3-block-thick rim & hub, 1-block-thick spokes
                int tMin = (rim || hub) ? -1 : 0;
                int tMax = (rim || hub) ? 1 : 0;
                for (int t = tMin; t <= tMax; t++) {
                    int wx = alongX ? x : x + t;
                    int wz = alongX ? z + t : z;
                    set(level, box, wx, cy + dy, wz, st);
                }
                if (rim && dy > 3 && Math.floorMod(a * 5 + dy * 11, 7) == 0) {
                    int vx = alongX ? x : x + 2;
                    int vz = alongX ? z + 2 : z;
                    set(level, box, vx, cy + dy - 1, vz, Blocks.VINE.defaultBlockState());
                }
            }
        }
        // Hub axle
        for (int w = -2; w <= 2; w++) {
            set(level, box, alongX ? cx : cx + w, cy, alongX ? cz + w : cz, pal.verdigris());
        }
    }

    /** Suspended giant Aurelline balance scale-pan inside the Archive of Weights. */
    public static void placeBalanceScale(ServerLevelAccessor level, BoundingBox box, RedWorldPalette pal,
                                         int cx, int yBase, int cz) {
        if (cx + 8 < box.minX() || cx - 8 > box.maxX() || cz + 4 < box.minZ() || cz - 4 > box.maxZ()) return;
        // Central bronze-tipped fulcrum pillar
        for (int dy = 0; dy <= 10; dy++) {
            set(level, box, cx, yBase + dy, cz, dy == 10 ? pal.goldInlay() : pal.marblePillar());
        }
        // Tilted cross-beam
        for (int dx = -6; dx <= 6; dx++) {
            int tiltY = yBase + 9 + (dx / 3);
            set(level, box, cx + dx, tiltY, cz, pal.verdigris());
        }
        // Two hanging scale-pans on chains
        int[] panX = {cx - 6, cx + 6};
        int[] panY = {yBase + 3, yBase + 6};
        for (int i = 0; i < 2; i++) {
            int px = panX[i], py = panY[i];
            int beamY = yBase + 9 + (i == 0 ? -2 : 2);
            for (int y = py + 1; y < beamY; y++) {
                set(level, box, px, y, cz, Blocks.CHAIN.defaultBlockState());
            }
            for (int dx = -2; dx <= 2; dx++) {
                for (int dz = -2; dz <= 2; dz++) {
                    if (dx * dx + dz * dz <= 5) {
                        set(level, box, px + dx, py, cz + dz,
                                Math.abs(dx) == 2 || Math.abs(dz) == 2 ? pal.verdigrisSlabBlock().defaultBlockState()
                                        .setValue(SlabBlock.TYPE, SlabType.BOTTOM) : pal.verdigris());
                    }
                }
            }
        }
    }

    /**
     * Hidden treasure/lore chamber tucked behind a diggable pile of {@code minecraft:gravel}
     * (in {@code #projectzero:instance_breakable}), so survival players can spot and dig through!
     */
    public static void placeRubbleHiddenRoom(ServerLevelAccessor level, BoundingBox box, RedWorldPalette pal,
                                             int cx, int baseY, int cz, int dirSignZ) {
        if (cx + 5 < box.minX() || cx - 5 > box.maxX() || cz + 5 < box.minZ() || cz - 5 > box.maxZ()) return;
        for (int dx = -3; dx <= 3; dx++) {
            for (int dz = -3; dz <= 3; dz++) {
                for (int dy = 0; dy <= 4; dy++) {
                    int x = cx + dx, y = baseY + dy, z = cz + dz;
                    boolean wall = Math.abs(dx) == 3 || Math.abs(dz) == 3 || dy == 0 || dy == 4;
                    boolean doorway = (dz == dirSignZ * 3) && Math.abs(dx) <= 1 && dy >= 1 && dy <= 3;
                    if (doorway) {
                        // Packed breakable gravel rubble blocking the ruined archway!
                        set(level, box, x, y, z, pal.breakableRubble());
                    } else if (wall) {
                        set(level, box, x, y, z, pal.weatheredMarble(x, y, z));
                    } else {
                        set(level, box, x, y, z, Blocks.AIR.defaultBlockState());
                    }
                }
            }
        }
        // Archway stone frame outside the gravel plug so observant explorers notice the hidden door!
        int frontZ = cz + dirSignZ * 4;
        for (int dy = 1; dy <= 3; dy++) {
            set(level, box, cx - 2, baseY + dy, frontZ, pal.marblePillar());
            set(level, box, cx + 2, baseY + dy, frontZ, pal.marblePillar());
        }
        for (int dx = -2; dx <= 2; dx++) {
            set(level, box, cx + dx, baseY + 4, frontZ, pal.verdigrisAccent());
        }
        // Soft sea lantern glow inside peeking out once gravel is dug
        set(level, box, cx, baseY + 3, cz, pal.lightBlock());
        set(level, box, cx - 2, baseY + 1, cz, Blocks.BOOKSHELF.defaultBlockState());
        set(level, box, cx + 2, baseY + 1, cz, Blocks.BOOKSHELF.defaultBlockState());
    }
}
