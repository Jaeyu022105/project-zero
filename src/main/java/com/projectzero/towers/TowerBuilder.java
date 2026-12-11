package com.projectzero.towers;

import com.projectzero.registry.ModBlocks;
import com.projectzero.registry.ModNature;
import com.projectzero.towers.theme.TowerFloorTheme;
import com.projectzero.towers.theme.TowerFloorThemeRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * Physical block-by-block builder for floor towers (DESIGN-DOCUMENT.md §21c).
 *
 * <p>Builds a sealed dark-slate tower with a buttressed base, unbreakable {@code rift_seal}
 * backing shell, alternating North/South stairwell turrets (no teleports between floors),
 * heavy Floor Seals guarding each climb, Raid Doors, per-theme floor interiors via
 * {@link TowerFloorThemeRegistry}, and Thornkeep's spiraling colossal thorned vine.
 *
 * <p>TODO(claude-art): restyle tower exterior masonry, buttresses, floor seals, and the colossal vine.
 */
public final class TowerBuilder {
    private TowerBuilder() {}

    /** Entry direction of floor {@code f} (1-based): odd floors enter from South (+1), even from North (-1). */
    public static int entryZSign(int floor) {
        return (floor % 2 == 1) ? 1 : -1;
    }

    /** Exit / stairwell direction of floor {@code f} (1-based): opposite the entry side. */
    public static int exitZSign(int floor) {
        return -entryZSign(floor);
    }

    /** Base Y of floor {@code floorNumber} (1-based). */
    public static int floorY(BlockPos towerOrigin, TowerDefinition def, int floorNumber) {
        return towerOrigin.getY() + (floorNumber - 1) * def.floorHeight();
    }

    /** Safe spawn/foot position inside the entry vestibule of floor {@code floorNumber}. */
    public static BlockPos floorEntryPos(BlockPos towerOrigin, TowerDefinition def, int floorNumber) {
        int fy = floorY(towerOrigin, def, floorNumber);
        int zSign = entryZSign(floorNumber);
        int zOff = zSign * (def.outerRadius() - 1);
        return new BlockPos(towerOrigin.getX(), fy + 1, towerOrigin.getZ() + zOff);
    }

    /** Center arena boss spawn position for floor {@code floorNumber}. */
    public static BlockPos floorArenaCenter(BlockPos towerOrigin, TowerDefinition def, int floorNumber) {
        int fy = floorY(towerOrigin, def, floorNumber);
        // Floor 2 has a raised central slab at fy + 1, so spawn at fy + 2 safely above floor/water.
        int yOff = "flooded_hall".equals(def.floor(floorNumber) != null ? def.floor(floorNumber).theme() : "") ? 2 : 1;
        return new BlockPos(towerOrigin.getX(), fy + yOff, towerOrigin.getZ());
    }

    /** Doorway positions for the Raid Door (on the entry side) of floor {@code floorNumber}. */
    public static List<BlockPos> raidDoorPositions(BlockPos towerOrigin, TowerDefinition def, int floorNumber) {
        int fy = floorY(towerOrigin, def, floorNumber);
        int zSign = entryZSign(floorNumber);
        int doorZ = towerOrigin.getZ() + zSign * (TowerRules.INTERIOR_RADIUS + 1);
        List<BlockPos> out = new ArrayList<>();
        for (int dx = -TowerRules.DOOR_HALF_WIDTH; dx <= TowerRules.DOOR_HALF_WIDTH; dx++) {
            for (int dy = 1; dy <= TowerRules.DOOR_HEIGHT; dy++) {
                out.add(new BlockPos(towerOrigin.getX() + dx, fy + dy, doorZ));
            }
        }
        return out;
    }

    /** Doorway positions for the Floor Seal (on the exit side) guarding the climb from floor {@code floorNumber} to {@code floorNumber + 1}. */
    public static List<BlockPos> floorSealPositions(BlockPos towerOrigin, TowerDefinition def, int floorNumber) {
        int fy = floorY(towerOrigin, def, floorNumber);
        int zSign = exitZSign(floorNumber);
        int sealZ = towerOrigin.getZ() + zSign * (TowerRules.INTERIOR_RADIUS + 1);
        List<BlockPos> out = new ArrayList<>();
        for (int dx = -TowerRules.DOOR_HALF_WIDTH; dx <= TowerRules.DOOR_HALF_WIDTH; dx++) {
            for (int dy = 1; dy <= TowerRules.DOOR_HEIGHT; dy++) {
                out.add(new BlockPos(towerOrigin.getX() + dx, fy + dy, sealZ));
            }
        }
        return out;
    }

    /** Opens (removes) the Floor Seal blocks on floor {@code floorNumber} in a loaded world. */
    public static void setFloorSealState(ServerLevel level, BlockPos towerOrigin, TowerDefinition def,
                                         int floorNumber, boolean sealed) {
        if (floorNumber < 1 || floorNumber >= def.floorCount()) return;
        BlockState state = sealed ? ModBlocks.RIFT_SEAL.get().defaultBlockState() : Blocks.AIR.defaultBlockState();
        for (BlockPos pos : floorSealPositions(towerOrigin, def, floorNumber)) {
            if (level.isLoaded(pos)) {
                level.setBlock(pos, state, 3);
            }
        }
    }

    /**
     * Places every block of the floor tower, optionally clipped to {@code clip} during worldgen.
     * Always safe across chunk boundaries (only writes blocks inside {@code clip} when non-null).
     */
    public static void placeTowerBlocks(LevelAccessor level, BlockPos origin, @Nullable BoundingBox clip,
                                        TowerDefinition def, long seed, int highestClearedFloor) {
        int cx = origin.getX();
        int baseY = origin.getY();
        int cz = origin.getZ();
        int outerR = def.outerRadius();
        int innerR = TowerRules.INTERIOR_RADIUS;
        int floorH = def.floorHeight();
        int totalFloors = def.floorCount();

        BlockState seal = ModBlocks.RIFT_SEAL.get().defaultBlockState();
        BlockState slateBrick = Blocks.DEEPSLATE_BRICKS.defaultBlockState();
        BlockState slateTile = Blocks.DEEPSLATE_TILES.defaultBlockState();
        BlockState slateCobble = Blocks.COBBLED_DEEPSLATE.defaultBlockState();
        BlockState polishedSlate = Blocks.POLISHED_DEEPSLATE.defaultBlockState();

        // 1. Foundation plinth & buttressed base (extends 12 blocks down to anchor solidly on hillsides).
        int buttressR = outerR + TowerRules.BASE_BUTTRESS_EXTRA;
        for (int dx = -buttressR; dx <= buttressR; dx++) {
            for (int dz = -buttressR; dz <= buttressR; dz++) {
                int distSq = dx * dx + dz * dz;
                if (distSq > buttressR * buttressR) continue;
                boolean isButtressRib = (Math.abs(dx) <= 2 || Math.abs(dz) <= 2
                        || Math.abs(Math.abs(dx) - Math.abs(dz)) <= 2);
                int maxFoundationY = (distSq <= outerR * outerR) ? baseY - 1
                        : (isButtressRib ? baseY + 8 : baseY - 1);
                for (int y = baseY - 12; y <= maxFoundationY; y++) {
                    if (y > baseY - 1 && distSq > (outerR + 3) * (outerR + 3) && y > baseY + 4) continue;
                    BlockState st = (y == baseY - 1 && distSq <= outerR * outerR)
                            ? seal
                            : ((y + dx + dz) % 5 == 0 ? slateCobble : slateBrick);
                    TowerFloorTheme.set(level, new BlockPos(cx + dx, y, cz + dz), clip, st);
                }
            }
        }

        // 2. Build each floor's shell, interior air, floor slab, ceiling slab, and themed interior.
        for (TowerFloorDefinition floor : def.floors()) {
            int f = floor.floor();
            int fy = floorY(origin, def, f);
            TowerFloorTheme theme = TowerFloorThemeRegistry.getOrDefault(floor.theme());
            boolean openSky = theme.openSky();
            int topWallY = openSky ? fy + 6 : fy + floorH - 1;

            // Cylindrical walls + floor/ceiling slabs.
            for (int dx = -outerR; dx <= outerR; dx++) {
                for (int dz = -outerR; dz <= outerR; dz++) {
                    int distSq = dx * dx + dz * dz;
                    if (distSq > outerR * outerR) continue;
                    double dist = Math.sqrt(distSq);

                    // Unbreakable under-slab at fy - 1 (already placed for floor 1, repeated for floors 2..N).
                    if (f > 1) {
                        TowerFloorTheme.set(level, new BlockPos(cx + dx, fy - 1, cz + dz), clip, seal);
                    }
                    // Base floor slab at fy (themes will paint over interiorR).
                    TowerFloorTheme.set(level, new BlockPos(cx + dx, fy, cz + dz), clip, slateTile);

                    if (dist > innerR) {
                        // Wall thickness: inner slate, wide continuous unbreakable rift_seal core (zero diagonal gaps), outer slate.
                        boolean isSealCore = dist >= (outerR - 2.2) && dist <= (outerR - 0.4);
                        for (int y = fy + 1; y <= topWallY; y++) {
                            BlockState wallBlock;
                            if (isSealCore) {
                                wallBlock = seal;
                            } else if (y == fy + 1 || y == topWallY) {
                                wallBlock = polishedSlate;
                            } else {
                                int h = Math.floorMod(TowerFloorTheme.hash(dx, y, dz, seed), 10);
                                wallBlock = h < 2 ? slateCobble : (h < 5 ? slateTile : slateBrick);
                            }
                            TowerFloorTheme.set(level, new BlockPos(cx + dx, y, cz + dz), clip, wallBlock);
                        }
                    } else {
                        // Clear interior air volume cleanly (and clear sky above Floor 5).
                        int airTop = openSky ? fy + floorH + 10 : fy + TowerRules.FLOOR_CLEAR_HEIGHT;
                        for (int y = fy + 1; y <= airTop; y++) {
                            TowerFloorTheme.set(level, new BlockPos(cx + dx, y, cz + dz), clip, Blocks.AIR.defaultBlockState());
                        }
                        if (!openSky) {
                            TowerFloorTheme.set(level, new BlockPos(cx + dx, fy + floorH - 1, cz + dz), clip, seal);
                        }
                    }
                }
            }

            // Apply per-theme interior decoration (one piece class per theme).
            theme.decorateFloor(level, new BlockPos(cx, fy, cz), clip, floor, innerR,
                    TowerRules.FLOOR_CLEAR_HEIGHT, seed ^ (f * 9973L));

            // Carve Floor 1 ground entrance archway on South (+Z).
            if (f == 1) {
                buildGroundEntrance(level, origin, clip, outerR, fy, slateBrick, polishedSlate);
            }

            // Build stairwell turret on the exit side for floors 1 .. totalFloors - 1.
            if (f < totalFloors) {
                int zSign = exitZSign(f);
                boolean isSealed = f > highestClearedFloor;
                buildStairwellTurret(level, origin, clip, outerR, innerR, fy, floorH, zSign, isSealed,
                        seal, slateBrick, polishedSlate);
            }

            // Carve entry vestibule archway connecting incoming stairwell (floors 2..N) into the arena.
            if (f > 1) {
                int zSign = entryZSign(f);
                carveDoorway(level, cx, fy, cz + zSign * (innerR + 1), zSign, outerR - innerR + 1, clip, polishedSlate);
            }
        }

        // 3. Thornkeep signature: colossal thorned vine spiraling up the exterior and breaking into every floor.
        buildColossalVine(level, origin, clip, def, seed);
    }

    /** Ground-floor arched entrance on the South (+Z) side of Floor 1. TODO(claude-art). */
    private static void buildGroundEntrance(LevelAccessor level, BlockPos origin, @Nullable BoundingBox clip,
                                            int outerR, int fy, BlockState masonry, BlockState trim) {
        int cx = origin.getX();
        int cz = origin.getZ();
        int hw = TowerRules.DOOR_HALF_WIDTH;
        int dh = TowerRules.DOOR_HEIGHT;

        // Open doorway straight through South wall & porch.
        for (int z = cz + TowerRules.INTERIOR_RADIUS; z <= cz + outerR + 6; z++) {
            for (int dx = -hw - 1; dx <= hw + 1; dx++) {
                boolean frame = Math.abs(dx) == hw + 1;
                TowerFloorTheme.set(level, new BlockPos(cx + dx, fy, z), clip, trim);
                for (int dy = 1; dy <= dh + 1; dy++) {
                    boolean archTop = dy == dh + 1 || (dy == dh && Math.abs(dx) == hw);
                    if (frame || archTop) {
                        if (z <= cz + outerR + 3) {
                            TowerFloorTheme.set(level, new BlockPos(cx + dx, fy + dy, z), clip, masonry);
                        }
                    } else {
                        TowerFloorTheme.set(level, new BlockPos(cx + dx, fy + dy, z), clip, Blocks.AIR.defaultBlockState());
                    }
                }
            }
        }
        // Porch lanterns flanking the ground door.
        TowerFloorTheme.set(level, new BlockPos(cx - hw - 1, fy + 4, cz + outerR + 4), clip, Blocks.LANTERN.defaultBlockState());
        TowerFloorTheme.set(level, new BlockPos(cx + hw + 1, fy + 4, cz + outerR + 4), clip, Blocks.LANTERN.defaultBlockState());
    }

    /**
     * Builds an enclosed, unbreakable-backed physical switchback stairwell turret on {@code zSign}
     * climbing {@code floorH} blocks from floor {@code fy} to floor {@code fy + floorH}.
     * Places the Floor Seal at the arena exit mouth when {@code sealed} is true.
     * TODO(claude-art): restyle stairwell masonry, bannisters, and Floor Seal gate framing.
     */
    private static void buildStairwellTurret(LevelAccessor level, BlockPos origin, @Nullable BoundingBox clip,
                                             int outerR, int innerR, int fy, int floorH, int zSign, boolean sealed,
                                             BlockState seal, BlockState masonry, BlockState trim) {
        int cx = origin.getX();
        int cz = origin.getZ();

        // Turret footprint in local offsets along zSign:
        // depth d = 1..8 beyond innerR+1 (so z = cz + zSign * (innerR + 1 + d)).
        // width x = cx - 6 .. cx + 6 (outer shell at ±6, rift_seal at ±5, interior at -4..+4).
        int dStart = innerR + 1;
        int dEnd = innerR + TowerRules.STAIRWELL_DEPTH; // innerR + 9
        int yBottom = fy - 1;
        int yTop = fy + floorH + TowerRules.DOOR_HEIGHT + 2;

        // 1. Solid outer shell + rift_seal inner lining + hollow interior.
        for (int x = -6; x <= 6; x++) {
            for (int d = dStart; d <= dEnd; d++) {
                int wz = cz + zSign * d;
                boolean outerWall = Math.abs(x) == 6 || d == dEnd;
                boolean sealWall = !outerWall && (Math.abs(x) == 5 || d == dEnd - 1);
                for (int y = yBottom; y <= yTop; y++) {
                    BlockPos pos = new BlockPos(cx + x, y, wz);
                    if (y == yBottom || y == yTop) {
                        TowerFloorTheme.set(level, pos, clip, seal);
                    } else if (outerWall) {
                        TowerFloorTheme.set(level, pos, clip, masonry);
                    } else if (sealWall) {
                        TowerFloorTheme.set(level, pos, clip, seal);
                    } else {
                        TowerFloorTheme.set(level, pos, clip, Blocks.AIR.defaultBlockState());
                    }
                }
            }
        }

        // 2. Bottom landing at fy (d = dStart .. dStart + 4, x = -4 .. +4).
        for (int x = -4; x <= 4; x++) {
            for (int d = dStart; d <= dStart + 4; d++) {
                TowerFloorTheme.set(level, new BlockPos(cx + x, fy, cz + zSign * d), clip, trim);
            }
        }

        // 3. Flight 1 along far wall (d = dEnd - 3 .. dEnd - 2): climbs +8 from x=+3 down to x=-4 (facing WEST).
        BlockState stairWest = Blocks.DEEPSLATE_BRICK_STAIRS.defaultBlockState()
                .setValue(StairBlock.FACING, Direction.WEST);
        int flight1Steps = floorH / 2; // 8
        for (int s = 1; s <= flight1Steps; s++) {
            int sx = 4 - s; // +3 .. -4
            int sy = fy + s;
            for (int d = dEnd - 3; d <= dEnd - 2; d++) {
                int wz = cz + zSign * d;
                TowerFloorTheme.set(level, new BlockPos(cx + sx, sy, wz), clip, stairWest);
                // Solid under-step support.
                for (int fillY = fy; fillY < sy; fillY++) {
                    TowerFloorTheme.set(level, new BlockPos(cx + sx, fillY, wz), clip, masonry);
                }
            }
        }

        // 4. Mid-landing at fy + 8 on West side (x = -4 .. -3, d = dStart + 1 .. dEnd - 2).
        int midY = fy + flight1Steps;
        for (int x = -4; x <= -3; x++) {
            for (int d = dStart + 1; d <= dEnd - 2; d++) {
                TowerFloorTheme.set(level, new BlockPos(cx + x, midY, cz + zSign * d), clip, trim);
            }
        }
        // Mid-landing lantern.
        TowerFloorTheme.set(level, new BlockPos(cx - 4, midY + 4, cz + zSign * (dStart + 2)), clip,
                Blocks.LANTERN.defaultBlockState());

        // 5. Flight 2 along inner wall (d = dStart + 2 .. dStart + 3): climbs +8 from x=-2 up to x=+4 -> arrives at fy+16!
        BlockState stairEast = Blocks.DEEPSLATE_BRICK_STAIRS.defaultBlockState()
                .setValue(StairBlock.FACING, Direction.EAST);
        int flight2Steps = floorH - flight1Steps; // 8
        for (int s = 1; s <= flight2Steps; s++) {
            int sx = -3 + s; // -2 .. +5 -> cap at +4 with top landing at +3..+4
            int clampedX = Math.min(4, sx);
            int sy = midY + s;
            for (int d = dStart + 2; d <= dStart + 3; d++) {
                int wz = cz + zSign * d;
                TowerFloorTheme.set(level, new BlockPos(cx + clampedX, sy, wz), clip,
                        s == flight2Steps ? trim : stairEast);
            }
        }

        // 6. Top landing at fy + floorH (d = dStart .. dStart + 3, x = -2 .. +4) connecting into Floor f+1 vestibule!
        int topY = fy + floorH;
        for (int x = -2; x <= 4; x++) {
            for (int d = dStart; d <= dStart + 3; d++) {
                TowerFloorTheme.set(level, new BlockPos(cx + x, topY, cz + zSign * d), clip, trim);
                for (int dy = 1; dy <= TowerRules.DOOR_HEIGHT; dy++) {
                    TowerFloorTheme.set(level, new BlockPos(cx + x, topY + dy, cz + zSign * d), clip,
                            Blocks.AIR.defaultBlockState());
                }
            }
        }
        TowerFloorTheme.set(level, new BlockPos(cx, topY + 5, cz + zSign * (dStart + 1)), clip,
                Blocks.LANTERN.defaultBlockState());

        // 7. Carve bottom arena doorway into the stairwell, and plug it with the Floor Seal if not yet cleared.
        carveDoorway(level, cx, fy, cz + zSign * dStart, zSign, outerR - innerR + 1, clip, trim);
        if (sealed) {
            int hw = TowerRules.DOOR_HALF_WIDTH;
            for (int dx = -hw; dx <= hw; dx++) {
                for (int dy = 1; dy <= TowerRules.DOOR_HEIGHT; dy++) {
                    TowerFloorTheme.set(level, new BlockPos(cx + dx, fy + dy, cz + zSign * dStart), clip, seal);
                }
            }
        }
    }

    /** Carves a 5x7 framed archway connecting the tower wall into a vestibule/stairwell. */
    private static void carveDoorway(LevelAccessor level, int cx, int fy, int startZ, int zSign, int depth,
                                     @Nullable BoundingBox clip, BlockState trim) {
        int hw = TowerRules.DOOR_HALF_WIDTH;
        int dh = TowerRules.DOOR_HEIGHT;
        for (int step = -1; step <= depth; step++) {
            int wz = startZ + zSign * step;
            for (int dx = -hw - 1; dx <= hw + 1; dx++) {
                TowerFloorTheme.set(level, new BlockPos(cx + dx, fy, wz), clip, trim);
                for (int dy = 1; dy <= dh + 1; dy++) {
                    boolean frame = Math.abs(dx) == hw + 1 || dy == dh + 1;
                    TowerFloorTheme.set(level, new BlockPos(cx + dx, fy + dy, wz), clip,
                            frame ? trim : Blocks.AIR.defaultBlockState());
                }
            }
        }
    }

    /**
     * Builds Thornkeep's signature colossal thorned vine winding up the outside and punching through
     * the interior walls on every floor, with thorns growing longer on higher floors.
     * TODO(claude-art): sculpt richer organic bark, thorn silhouettes, and sap veins.
     */
    private static void buildColossalVine(LevelAccessor level, BlockPos origin, @Nullable BoundingBox clip,
                                          TowerDefinition def, long seed) {
        int cx = origin.getX();
        int baseY = origin.getY();
        int cz = origin.getZ();
        int outerR = def.outerRadius();
        int totalH = def.floorCount() * def.floorHeight() + 4;

        BlockState vineBark = ModNature.THORNWOOD_LOG.get().defaultBlockState();
        BlockState vineMoss = Blocks.MOSS_BLOCK.defaultBlockState();
        BlockState thornBlock = ModNature.THORNWOOD_THORNS.get().defaultBlockState();

        for (int dy = 0; dy <= totalH; dy++) {
            int y = baseY + dy;
            int floorIdx = Math.min(def.floorCount(), 1 + dy / def.floorHeight());
            double angle = dy * 0.145;
            double cos = Math.cos(angle);
            double sin = Math.sin(angle);

            // Keep the vine slightly clear of North/South stairwell/entrance doorways.
            int vx = cx + (int) Math.round(cos * (outerR + 0.6));
            int vz = cz + (int) Math.round(sin * (outerR + 0.6));
            if (Math.abs(vx - cx) <= 6 && Math.abs(vz - cz) >= outerR - 2) {
                // Bridge over the turret outer wall instead of blocking doorways.
                vz = cz + Integer.signum(vz - cz) * (TowerRules.INTERIOR_RADIUS + TowerRules.STAIRWELL_DEPTH + 1);
            }

            // Main vine trunk (2-block thick ribbon).
            for (int ox = -1; ox <= 1; ox++) {
                for (int oz = -1; oz <= 1; oz++) {
                    if (Math.abs(ox) + Math.abs(oz) > 1) continue;
                    BlockPos vp = new BlockPos(vx + ox, y, vz + oz);
                    if (com.projectzero.instance.InstanceProtectionService.isUnbreakableSkin(level.getBlockState(vp))) continue;
                    BlockState st = ((dy + ox + oz) % 4 == 0) ? vineMoss : vineBark;
                    TowerFloorTheme.set(level, vp, clip, st);
                }
            }

            // Outward thorns growing larger the higher you climb (floor 1 = 2 blocks, floor 5 = 6 blocks).
            if (dy % 6 == 3) {
                int thornLen = 1 + floorIdx;
                for (int t = 1; t <= thornLen; t++) {
                    int tx = vx + (int) Math.round(cos * t);
                    int tz = vz + (int) Math.round(sin * t);
                    int ty = y + (t / 2);
                    TowerFloorTheme.set(level, new BlockPos(tx, ty, tz), clip,
                            t == thornLen ? thornBlock : vineBark);
                }
            }

            // Interior wall breach once per floor (mid-floor height, away from doorways).
            if (dy % def.floorHeight() == 6 && Math.abs(cos) > 0.45) {
                for (int in = 0; in <= 5; in++) {
                    int bx = cx + (int) Math.round(cos * (TowerRules.INTERIOR_RADIUS - in));
                    int bz = cz + (int) Math.round(sin * (TowerRules.INTERIOR_RADIUS - in));
                    TowerFloorTheme.set(level, new BlockPos(bx, y - (in / 3), bz), clip,
                            in == 5 ? thornBlock : vineBark);
                    if (in < 4) {
                        TowerFloorTheme.set(level, new BlockPos(bx, y - (in / 3) - 1, bz), clip, vineMoss);
                    }
                }
            }
        }
    }
}
