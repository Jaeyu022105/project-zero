package com.projectzero.gates.hidden;

import com.projectzero.gates.GateDungeonArena;
import com.projectzero.gates.GateRank;
import com.projectzero.gates.GateSize;
import com.projectzero.gates.hidden.rules.HiddenRuleRoom;
import com.projectzero.gates.hidden.rules.HiddenRuleRoomRegistry;
import com.projectzero.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.UUID;

/**
 * Builds the physical Hidden Dungeon section directly behind the Great Stone Door in the boss
 * cavern wall of a gate dungeon inside {@code projectzero:dungeon} (DESIGN-DOCUMENT.md §9).
 *
 * <p>No teleport, no mirror, no portal: the entire descending passage, rule rooms, trial hall,
 * and sealed side return corridor are carved in real blocks along {@code +Z} beyond the boss cave,
 * wrapped in an unbreakable {@link ModBlocks#RIFT_SEAL} outer shell so nobody can dig in early.
 */
public final class HiddenSectionBuilder {
    private HiddenSectionBuilder() {}

    private static final int BULK_FLAGS = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;

    /**
     * Constructs the Great Stone Door, descending passage, 3 rule rooms, Trial Room (with Kneeling
     * Court rows when {@code kneelingCourt} is true), and sealed side return corridor.
     */
    public static HiddenDungeonSavedData.HiddenSection build(ServerLevel level, int slot, GateRank rank,
                                                             GateSize size, boolean sea,
                                                             boolean kneelingCourt, @Nullable UUID storyOwner) {
        GateDungeonArena.BossCaveInfo boss = GateDungeonArena.bossCaveInfo(slot, size, sea);
        int cx = boss.x();
        int doorY = boss.floor();
        int doorZ = boss.z() + boss.rz() - 1;

        RandomSource random = RandomSource.create(slot * 99991L + (kneelingCourt ? 777L : 19L));
        List<HiddenRuleRoom> chosenRooms = HiddenRuleRoomRegistry.pickRooms(random, kneelingCourt);

        Palette pal = kneelingCourt ? Palette.kneelingCourt() : Palette.ancientStone();

        // Clear a clean recessed threshold in front of the Great Stone Door inside the boss cavern.
        BlockPos doorCenter = new BlockPos(cx, doorY, doorZ);
        clearFrontApproach(level, doorCenter, pal);

        // Build the huge two-leaf stone door & carved frame (starts closed = step 0).
        buildGreatDoorFrame(level, doorCenter, pal);

        // Descending passage from doorZ + 2 -> doorZ + 1 + PASSAGE_LENGTH, stepping down PASSAGE_DROP blocks.
        int passageLen = HiddenDungeonRules.PASSAGE_LENGTH;
        int drop = HiddenDungeonRules.PASSAGE_DROP;
        int hallFloorY = doorY - drop;
        buildDescendingPassage(level, cx, doorY, doorZ + 2, passageLen, drop, pal);

        int cursorZ = doorZ + 2 + passageLen;
        BlockPos passageEntry = new BlockPos(cx, hallFloorY + 1, doorZ + 5);

        // Build the 3 pluggable rule rooms connected by short corridors.
        int halfW = HiddenDungeonRules.ROOM_HALF_WIDTH;
        int roomH = HiddenDungeonRules.ROOM_HEIGHT;
        int corrLen = HiddenDungeonRules.CORRIDOR_LENGTH;

        java.util.ArrayList<HiddenDungeonSavedData.RoomInstance> roomInstances = new java.util.ArrayList<>();
        for (int i = 0; i < chosenRooms.size(); i++) {
            HiddenRuleRoom rule = chosenRooms.get(i);
            int rLen = rule.length();
            BlockPos entryFloor = new BlockPos(cx, hallFloorY, cursorZ);
            buildShelledChamber(level, cx, hallFloorY, cursorZ, rLen, halfW, roomH, pal, true);
            rule.buildInterior(level, entryFloor, halfW, roomH, kneelingCourt);

            BlockPos minPos = new BlockPos(cx - halfW, hallFloorY, cursorZ);
            BlockPos maxPos = new BlockPos(cx + halfW, hallFloorY + roomH, cursorZ + rLen - 1);
            BlockPos exitFloor = new BlockPos(cx, hallFloorY, cursorZ + rLen);
            roomInstances.add(new HiddenDungeonSavedData.RoomInstance(rule.id(), minPos, maxPos, entryFloor, exitFloor));

            cursorZ += rLen;
            // Short connecting corridor to next room or Trial Room.
            buildCorridor(level, cx, hallFloorY, cursorZ, corrLen, 3, 5, pal);
            cursorZ += corrLen;
        }

        // Build the Trial Room at the far end.
        int trialLen = HiddenDungeonRules.TRIAL_LENGTH;
        int trialHalfW = HiddenDungeonRules.TRIAL_HALF_WIDTH;
        int trialH = HiddenDungeonRules.TRIAL_HEIGHT;
        BlockPos trialMin = new BlockPos(cx - trialHalfW, hallFloorY, cursorZ);
        BlockPos trialMax = new BlockPos(cx + trialHalfW, hallFloorY + trialH, cursorZ + trialLen - 1);
        BlockPos trialEntry = new BlockPos(cx, hallFloorY + 1, cursorZ + 2);
        buildTrialRoom(level, cx, hallFloorY, cursorZ, trialLen, trialHalfW, trialH, pal, kneelingCourt);

        // Side return corridor on the right (+X) flank running from the Trial Room back to the boss cavern.
        BlockPos returnSpot = new BlockPos(cx + 8, doorY + 1, doorZ - 5);
        buildSideReturnCorridor(level, cx + trialHalfW + 1, hallFloorY, doorY, cursorZ + 4, doorZ - 3, returnSpot, pal);

        HiddenDungeonSavedData.HiddenSection section = new HiddenDungeonSavedData.HiddenSection(
                slot, rank, kneelingCourt, storyOwner,
                doorCenter, passageEntry, trialEntry, trialMin, trialMax, returnSpot);
        section.rooms.addAll(roomInstances);

        // Seal the Great Door (step 0) and side return passage at build time.
        setGreatDoorOpenStep(level, section, 0);
        setSidePassageOpen(level, section, false);
        setTrialEntranceSealed(level, section, false);

        // Expand the dungeon slot's authoritative instance bounds to enclose the entire Hidden Section.
        com.projectzero.instance.InstanceProtectionService.expandDungeonBounds(
                level, slot,
                new net.minecraft.world.level.levelgen.structure.BoundingBox(
                        cx - trialHalfW - 2, hallFloorY - 3, doorZ - 6,
                        cx + trialHalfW + 8, doorY + HiddenDungeonRules.DOOR_HEIGHT + 3, cursorZ + trialLen + 2));

        return section;
    }

    /** TODO(claude-art): restyle the boss-cavern stone threshold & ancient carvings framing the Great Door. */
    private static void clearFrontApproach(ServerLevel level, BlockPos doorCenter, Palette pal) {
        int cx = doorCenter.getX();
        int fy = doorCenter.getY();
        int dz = doorCenter.getZ();
        int topClear = HiddenDungeonRules.DOOR_HEIGHT + 1;
        for (int dx = -5; dx <= 5; dx++) {
            for (int z = dz - 5; z <= dz - 1; z++) {
                boolean rimX = Math.abs(dx) == 5;
                boolean rimZ = z == dz - 5;
                if (!rimX && !rimZ) {
                    level.setBlock(new BlockPos(cx + dx, fy, z), pal.floor, BULK_FLAGS);
                    level.setBlock(new BlockPos(cx + dx, fy - 1, z), pal.shell, BULK_FLAGS);
                    for (int dy = 1; dy <= topClear; dy++) {
                        level.setBlock(new BlockPos(cx + dx, fy + dy, z), Blocks.AIR.defaultBlockState(), BULK_FLAGS);
                    }
                    // Seal ceiling seam if the curved boss dome sloped below topClear here.
                    BlockPos ceilPos = new BlockPos(cx + dx, fy + topClear + 1, z);
                    if (level.getBlockState(ceilPos).isAir() || level.getBlockState(ceilPos.above()).isAir()) {
                        level.setBlock(ceilPos, pal.shell, BULK_FLAGS);
                    }
                } else if (!rimZ) {
                    // Wrap sides of recessed threshold with unbreakable skin if cave wall is thin or void.
                    for (int dy = -1; dy <= topClear + 1; dy++) {
                        BlockPos sidePos = new BlockPos(cx + dx, fy + dy, z);
                        BlockPos outerSide = new BlockPos(cx + dx + Integer.signum(dx), fy + dy, z);
                        if (level.getBlockState(sidePos).isAir() || level.getBlockState(outerSide).isAir()) {
                            level.setBlock(sidePos, pal.shell, BULK_FLAGS);
                        }
                    }
                }
            }
        }
    }

    /** TODO(claude-art): restyle the huge two-leaf Great Stone Door frame, lintel, and seam carvings. */
    private static void buildGreatDoorFrame(ServerLevel level, BlockPos doorCenter, Palette pal) {
        int cx = doorCenter.getX();
        int fy = doorCenter.getY();
        int dz = doorCenter.getZ();
        int halfW = HiddenDungeonRules.DOOR_WIDTH / 2; // 3 -> 6 wide (-3..+2)
        int h = HiddenDungeonRules.DOOR_HEIGHT;        // 8 tall (1..8)

        // Outer unbreakable shell + carved inner frame surrounding the 6x8 doorway.
        for (int z = dz; z <= dz + 1; z++) {
            for (int dx = -halfW - 2; dx <= halfW + 1; dx++) {
                for (int dy = -1; dy <= h + 2; dy++) {
                    boolean inDoor = dx >= -halfW && dx <= halfW - 1 && dy >= 1 && dy <= h;
                    if (inDoor) continue;
                    boolean outer = dx == -halfW - 2 || dx == halfW + 1 || dy == -1 || dy == h + 2;
                    BlockState st = outer ? pal.shell : (dy == 0 ? pal.floor : pal.trim);
                    level.setBlock(new BlockPos(cx + dx, fy + dy, z), st, BULK_FLAGS);
                }
            }
        }
    }

    /**
     * Animates the two-leaf Great Stone Door opening or grinding shut by replacing columns outward
     * from the center seam. {@code step = 0} is fully sealed; {@code step = 4} is fully open.
     *
     * <p>TODO(claude-art): optional custom door leaf block/entity renderer to replace block-step doors.
     */
    public static void setGreatDoorOpenStep(ServerLevel level, HiddenDungeonSavedData.HiddenSection section, int step) {
        int cx = section.doorCenter.getX();
        int fy = section.doorCenter.getY();
        int dz = section.doorCenter.getZ();
        int h = HiddenDungeonRules.DOOR_HEIGHT;
        BlockState doorBlock = section.kneelingCourt
                ? Blocks.POLISHED_DIORITE.defaultBlockState()
                : Blocks.POLISHED_DEEPSLATE.defaultBlockState();
        BlockState seamBlock = section.kneelingCourt
                ? Blocks.CHISELED_QUARTZ_BLOCK.defaultBlockState()
                : Blocks.CHISELED_DEEPSLATE.defaultBlockState();

        // Columns: -3, -2, -1 (left leaf) and 0, 1, 2 (right leaf).
        // step 0: all solid; step 1: center seam (-1, 0) cracked open in middle; step 2: -1, 0 open;
        // step 3: -2..1 open; step 4: -3..2 fully open.
        for (int dx = -3; dx <= 2; dx++) {
            int distFromCenter = dx < 0 ? (-1 - dx) : dx; // 0 for (-1,0), 1 for (-2,1), 2 for (-3,2)
            for (int dy = 1; dy <= h; dy++) {
                boolean open;
                if (step <= 0) open = false;
                else if (step == 1) open = distFromCenter == 0 && dy >= 2 && dy <= h - 1;
                else if (step == 2) open = distFromCenter == 0;
                else if (step == 3) open = distFromCenter <= 1;
                else open = true;

                BlockState st = open ? Blocks.AIR.defaultBlockState()
                        : (distFromCenter == 0 || dy == 1 || dy == h ? seamBlock : doorBlock);
                level.setBlock(new BlockPos(cx + dx, fy + dy, dz), st, 3);
                level.setBlock(new BlockPos(cx + dx, fy + dy, dz + 1), st, 3);
            }
        }
    }

    /** TODO(claude-art): restyle the descending older-stone stair passage behind the Great Door. */
    private static void buildDescendingPassage(ServerLevel level, int cx, int topFloorY, int startZ,
                                               int length, int drop, Palette pal) {
        int halfW = 3;
        int ceilH = 6;
        int doorTopY = topFloorY + HiddenDungeonRules.DOOR_HEIGHT + 2;
        // Solid unbreakable collar at startZ - 1 (z = doorZ + 1) outside the doorway opening so door meets passage cleanly.
        for (int dx = -5; dx <= 5; dx++) {
            for (int y = topFloorY - 2; y <= doorTopY; y++) {
                boolean inDoor = dx >= -3 && dx <= 2 && y >= topFloorY + 1 && y <= topFloorY + HiddenDungeonRules.DOOR_HEIGHT;
                if (!inDoor) {
                    BlockPos p = new BlockPos(cx + dx, y, startZ - 1);
                    if (level.getBlockState(p).isAir()) {
                        level.setBlock(p, pal.shell, BULK_FLAGS);
                    }
                }
            }
        }
        int prevFy = topFloorY;
        for (int dz = 0; dz < length; dz++) {
            int stepDown = Math.min(drop, (dz * (drop + 1)) / Math.max(1, length - 2));
            int fy = topFloorY - stepDown;
            int minY = Math.min(fy, prevFy) - 2;
            int maxY = (dz == 0 ? doorTopY : topFloorY + ceilH + 1);
            int z = startZ + dz;
            // Shell & walls (full vertical overlap at step-downs so zero diagonal/step gaps exist)
            for (int dx = -halfW - 1; dx <= halfW + 1; dx++) {
                for (int y = minY; y <= maxY; y++) {
                    boolean isShell = Math.abs(dx) == halfW + 1 || y <= fy - 1 || y == maxY;
                    boolean isInterior = Math.abs(dx) <= halfW - 1 && y >= fy + 1 && y <= (dz == 0 ? topFloorY + HiddenDungeonRules.DOOR_HEIGHT : fy + ceilH);
                    BlockPos p = new BlockPos(cx + dx, y, z);
                    if (isShell) {
                        level.setBlock(p, pal.shell, BULK_FLAGS);
                    } else if (isInterior) {
                        level.setBlock(p, Blocks.AIR.defaultBlockState(), BULK_FLAGS);
                    } else if (y == fy) {
                        level.setBlock(p, pal.floor, BULK_FLAGS);
                    } else {
                        level.setBlock(p, Math.abs(dx) == halfW ? pal.wall : pal.ceiling, BULK_FLAGS);
                    }
                }
            }
            // Extra collar around dz == 0 where the wider Great Door frame (dx=-5..4) narrows into the passage.
            if (dz == 0) {
                for (int dx = -5; dx <= 5; dx++) {
                    if (Math.abs(dx) <= halfW + 1) continue;
                    for (int y = minY; y <= doorTopY; y++) {
                        level.setBlock(new BlockPos(cx + dx, y, z), pal.shell, BULK_FLAGS);
                    }
                }
            }
            if (dz % 4 == 2) {
                level.setBlock(new BlockPos(cx - halfW + 1, fy + 4, z), Blocks.SOUL_LANTERN.defaultBlockState(), BULK_FLAGS);
                level.setBlock(new BlockPos(cx + halfW - 1, fy + 4, z), Blocks.SOUL_LANTERN.defaultBlockState(), BULK_FLAGS);
            }
            prevFy = fy;
        }
    }

    private static void buildShelledChamber(ServerLevel level, int cx, int fy, int startZ,
                                            int length, int halfW, int height, Palette pal, boolean openEnds) {
        for (int dz = -1; dz <= length; dz++) {
            int z = startZ + dz;
            boolean endCap = dz == -1 || dz == length;
            for (int dx = -halfW - 1; dx <= halfW + 1; dx++) {
                for (int dy = -2; dy <= height + 1; dy++) {
                    boolean shell = Math.abs(dx) == halfW + 1 || dy == -2 || dy == height + 1 || endCap;
                    boolean wall = Math.abs(dx) == halfW || dy == height;
                    boolean doorway = openEnds && endCap && Math.abs(dx) <= 2 && dy >= 1 && dy <= 5;
                    BlockPos p = new BlockPos(cx + dx, fy + dy, z);
                    if (doorway) {
                        level.setBlock(p, Blocks.AIR.defaultBlockState(), BULK_FLAGS);
                    } else if (shell) {
                        if (!endCap || Math.abs(dx) > 2 || dy > 5 || dy <= 0) {
                            level.setBlock(p, pal.shell, BULK_FLAGS);
                        }
                    } else if (dy == -1) {
                        level.setBlock(p, pal.shell, BULK_FLAGS);
                    } else if (dy == 0) {
                        level.setBlock(p, pal.floor, BULK_FLAGS);
                    } else if (wall) {
                        level.setBlock(p, dy == height ? pal.ceiling : (dz % 4 == 0 ? pal.trim : pal.wall), BULK_FLAGS);
                    } else {
                        level.setBlock(p, Blocks.AIR.defaultBlockState(), BULK_FLAGS);
                    }
                }
            }
        }
    }

    private static void buildCorridor(ServerLevel level, int cx, int fy, int startZ,
                                      int length, int halfW, int height, Palette pal) {
        for (int dz = 0; dz < length; dz++) {
            int z = startZ + dz;
            for (int dx = -halfW - 1; dx <= halfW + 1; dx++) {
                for (int dy = -1; dy <= height + 1; dy++) {
                    boolean shell = Math.abs(dx) == halfW + 1 || dy == -1 || dy == height + 1;
                    boolean wall = Math.abs(dx) == halfW || dy == height;
                    BlockPos p = new BlockPos(cx + dx, fy + dy, z);
                    if (shell) {
                        level.setBlock(p, pal.shell, BULK_FLAGS);
                    } else if (dy == 0) {
                        level.setBlock(p, pal.floor, BULK_FLAGS);
                    } else if (wall) {
                        level.setBlock(p, dy == height ? pal.ceiling : pal.wall, BULK_FLAGS);
                    } else {
                        level.setBlock(p, Blocks.AIR.defaultBlockState(), BULK_FLAGS);
                    }
                }
            }
            if (dz == length / 2) {
                level.setBlock(new BlockPos(cx, fy + height - 1, z), Blocks.SOUL_LANTERN.defaultBlockState(), BULK_FLAGS);
            }
        }
    }

    /**
     * Builds the final Trial Room.
     *
     * <p>TODO(claude-art): restyle the Trial Room and the Kneeling Court (sunken grey-marble court,
     * rows of carved kneeling stone figures facing an empty stone throne, subtle flank water troughs).
     */
    private static void buildTrialRoom(ServerLevel level, int cx, int fy, int startZ,
                                       int length, int halfW, int height, Palette pal, boolean kneelingCourt) {
        buildShelledChamber(level, cx, fy, startZ, length, halfW, height, pal, false);

        // Open entrance arch from the last corridor into the Trial Room (sealable when trial starts).
        for (int dx = -2; dx <= 2; dx++) {
            for (int dy = 1; dy <= 5; dy++) {
                level.setBlock(new BlockPos(cx + dx, fy + dy, startZ - 1), Blocks.AIR.defaultBlockState(), BULK_FLAGS);
            }
        }

        // Shallow flanking water strips so the combined Still Water trial rule applies cleanly during combat.
        for (int dz = 5; dz <= length - 7; dz++) {
            for (int side : new int[]{-1, 1}) {
                for (int w = 0; w < 2; w++) {
                    int wx = cx + side * (halfW - 2 - w);
                    level.setBlock(new BlockPos(wx, fy - 1, startZ + dz), pal.trim, BULK_FLAGS);
                    level.setBlock(new BlockPos(wx, fy, startZ + dz), Blocks.WATER.defaultBlockState(), BULK_FLAGS);
                }
            }
        }

        // Tall perimeter pillars & cool soul lanterns.
        for (int dz = 4; dz < length - 2; dz += 6) {
            for (int side : new int[]{-1, 1}) {
                int px = cx + side * (halfW - 1);
                for (int dy = 1; dy <= height - 1; dy++) {
                    level.setBlock(new BlockPos(px, fy + dy, startZ + dz), pal.trim, BULK_FLAGS);
                }
                level.setBlock(new BlockPos(cx + side * (halfW - 2), fy + height - 2, startZ + dz),
                        Blocks.SOUL_LANTERN.defaultBlockState(), BULK_FLAGS);
            }
        }

        if (kneelingCourt) {
            // Sunken grey-marble dais & empty stone throne at the far (+Z) end of the Kneeling Court.
            int throneZ = startZ + length - 4;
            for (int dx = -4; dx <= 4; dx++) {
                for (int dz = -2; dz <= 2; dz++) {
                    level.setBlock(new BlockPos(cx + dx, fy + 1, throneZ + dz), Blocks.POLISHED_DIORITE.defaultBlockState(), BULK_FLAGS);
                }
            }
            // Empty stone throne (our own design — no smiling statue or inscriptions).
            BlockState seat = Blocks.POLISHED_ANDESITE_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.SOUTH);
            level.setBlock(new BlockPos(cx, fy + 2, throneZ), seat, BULK_FLAGS);
            for (int dy = 2; dy <= 5; dy++) {
                level.setBlock(new BlockPos(cx, fy + dy, throneZ + 1), Blocks.POLISHED_DIORITE.defaultBlockState(), BULK_FLAGS);
                level.setBlock(new BlockPos(cx - 1, fy + Math.min(dy, 4), throneZ + 1), Blocks.POLISHED_ANDESITE.defaultBlockState(), BULK_FLAGS);
                level.setBlock(new BlockPos(cx + 1, fy + Math.min(dy, 4), throneZ + 1), Blocks.POLISHED_ANDESITE.defaultBlockState(), BULK_FLAGS);
            }
            level.setBlock(new BlockPos(cx - 1, fy + 2, throneZ), Blocks.POLISHED_ANDESITE_SLAB.defaultBlockState(), BULK_FLAGS);
            level.setBlock(new BlockPos(cx + 1, fy + 2, throneZ), Blocks.POLISHED_ANDESITE_SLAB.defaultBlockState(), BULK_FLAGS);

            // Rows of kneeling stone figures along left & right aisles facing the empty throne (+Z).
            BlockState kneelingBase = Blocks.POLISHED_ANDESITE_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.NORTH);
            BlockState kneelingTorso = Blocks.DIORITE_WALL.defaultBlockState();
            for (int rowZ = startZ + 6; rowZ <= startZ + length - 9; rowZ += 4) {
                for (int side : new int[]{-1, 1}) {
                    for (int col : new int[]{4, 6}) {
                        int fx = cx + side * col;
                        level.setBlock(new BlockPos(fx, fy + 1, rowZ), kneelingBase, BULK_FLAGS);
                        level.setBlock(new BlockPos(fx, fy + 2, rowZ), kneelingTorso, BULK_FLAGS);
                    }
                }
            }
        } else {
            // Standard hidden dungeon judgement dais at the far end.
            int daisZ = startZ + length - 4;
            for (int dx = -3; dx <= 3; dx++) {
                for (int dz = -1; dz <= 1; dz++) {
                    level.setBlock(new BlockPos(cx + dx, fy + 1, daisZ + dz), pal.trim, BULK_FLAGS);
                }
            }
        }
    }

    /**
     * Builds the sealed side return corridor running along the right flank of the Trial Room
     * back to the boss cavern so players who choose "Leave with your life" can walk back out.
     *
     * <p>TODO(claude-art): restyle the side return passage doorway and wall markers.
     */
    private static void buildSideReturnCorridor(ServerLevel level, int startX, int trialFloorY, int bossFloorY,
                                                int trialDoorZ, int bossExitZ, BlockPos returnSpot, Palette pal) {
        int corridorX = startX + 3;
        // Short branch east out of Trial Room (+X) into corridorX
        for (int x = startX - 1; x <= corridorX + 1; x++) {
            for (int dz = -2; dz <= 2; dz++) {
                for (int dy = -1; dy <= 5; dy++) {
                    boolean shell = Math.abs(dz) == 2 || dy == -1 || dy == 5 || x == corridorX + 1;
                    BlockPos p = new BlockPos(x, trialFloorY + dy, trialDoorZ + dz);
                    if (shell) level.setBlock(p, pal.shell, BULK_FLAGS);
                    else if (dy == 0) level.setBlock(p, pal.floor, BULK_FLAGS);
                    else level.setBlock(p, Blocks.AIR.defaultBlockState(), BULK_FLAGS);
                }
            }
        }

        // Long return passage running north (-Z) from trialDoorZ back to bossExitZ, climbing back to bossFloorY.
        int totalZ = Math.max(1, trialDoorZ - bossExitZ);
        int prevFy = bossFloorY;
        for (int z = bossExitZ - 2; z <= trialDoorZ + 2; z++) {
            int clampedZ = Math.max(bossExitZ, Math.min(trialDoorZ, z));
            int distFromTrial = trialDoorZ - clampedZ;
            int climb = (int) Math.round(((double) distFromTrial / totalZ) * (bossFloorY - trialFloorY));
            int fy = trialFloorY + climb;
            boolean endCap = z == bossExitZ - 2 || z == trialDoorZ + 2;
            int minY = Math.min(fy, prevFy) - 2;
            int maxY = Math.max(fy, prevFy) + 5;
            for (int dx = -2; dx <= 2; dx++) {
                for (int y = minY; y <= maxY; y++) {
                    boolean shell = endCap || Math.abs(dx) == 2 || y <= fy - 1 || y >= fy + 5;
                    BlockPos p = new BlockPos(corridorX + dx, y, z);
                    if (shell) {
                        level.setBlock(p, pal.shell, BULK_FLAGS);
                    } else if (y == fy) {
                        level.setBlock(p, pal.floor, BULK_FLAGS);
                    } else {
                        level.setBlock(p, Blocks.AIR.defaultBlockState(), BULK_FLAGS);
                    }
                }
            }
            if (!endCap && z >= bossExitZ && z <= trialDoorZ && z % 12 == 0) {
                level.setBlock(new BlockPos(corridorX, fy + 4, z), Blocks.SOUL_LANTERN.defaultBlockState(), BULK_FLAGS);
            }
            prevFy = fy;
        }

        // Re-open the east entry mouth from the Trial Room branch into the north-south shaft cleanly.
        for (int dz = -1; dz <= 1; dz++) {
            for (int dy = 1; dy <= 4; dy++) {
                level.setBlock(new BlockPos(corridorX - 2, trialFloorY + dy, trialDoorZ + dz), Blocks.AIR.defaultBlockState(), BULK_FLAGS);
            }
            level.setBlock(new BlockPos(corridorX - 2, trialFloorY, trialDoorZ + dz), pal.floor, BULK_FLAGS);
        }

        // Short west branch (-X) opening cleanly into the boss cavern near returnSpot, FULLY wrapped in unbreakable shell!
        int minX = Math.min(returnSpot.getX(), corridorX);
        int maxX = Math.max(returnSpot.getX(), corridorX);
        for (int x = minX; x <= maxX; x++) {
            for (int dz = -2; dz <= 2; dz++) {
                for (int dy = -1; dy <= 5; dy++) {
                    boolean shell = Math.abs(dz) == 2 || dy == -1 || dy == 5;
                    BlockPos p = new BlockPos(x, bossFloorY + dy, bossExitZ + dz);
                    if (shell) {
                        // Keep the north-south return shaft open where the west branch joins it.
                        if (x >= corridorX - 1 && x <= corridorX + 1 && dz == 2 && dy >= 0 && dy <= 4) continue;
                        level.setBlock(p, pal.shell, BULK_FLAGS);
                    } else if (dy == 0) {
                        level.setBlock(p, pal.floor, BULK_FLAGS);
                    } else {
                        level.setBlock(p, Blocks.AIR.defaultBlockState(), BULK_FLAGS);
                    }
                }
            }
        }
    }

    /** Opens or seals the Trial Room's side return doorway on the right (+X) wall. */
    public static void setSidePassageOpen(ServerLevel level, HiddenDungeonSavedData.HiddenSection section, boolean open) {
        int wallX = section.trialMax.getX();
        int fy = section.trialMin.getY();
        int doorZ = section.trialMin.getZ() + 4;
        BlockState fill = open ? Blocks.AIR.defaultBlockState()
                : (section.kneelingCourt ? Blocks.POLISHED_DIORITE.defaultBlockState() : Blocks.POLISHED_DEEPSLATE.defaultBlockState());
        for (int x = wallX; x <= wallX + 1; x++) {
            for (int dz = -1; dz <= 1; dz++) {
                for (int dy = 1; dy <= 4; dy++) {
                    level.setBlock(new BlockPos(x, fy + dy, doorZ + dz), fill, 3);
                }
            }
        }
        section.sidePassageOpen = open;
    }

    /** Seals or unseals the Trial Room main entrance doorway during active combat. */
    public static void setTrialEntranceSealed(ServerLevel level, HiddenDungeonSavedData.HiddenSection section, boolean sealed) {
        int cx = section.doorCenter.getX();
        int fy = section.trialMin.getY();
        int z = section.trialMin.getZ() - 1;
        BlockState st = sealed ? ModBlocks.RIFT_SEAL.get().defaultBlockState() : Blocks.AIR.defaultBlockState();
        for (int dx = -2; dx <= 2; dx++) {
            for (int dy = 1; dy <= 5; dy++) {
                level.setBlock(new BlockPos(cx + dx, fy + dy, z), st, 3);
            }
        }
    }

    private record Palette(BlockState shell, BlockState wall, BlockState floor, BlockState ceiling, BlockState trim) {
        static Palette ancientStone() {
            return new Palette(
                    ModBlocks.BOUND_DEEPSLATE.get().defaultBlockState(),
                    Blocks.DEEPSLATE_BRICKS.defaultBlockState(),
                    Blocks.POLISHED_DEEPSLATE.defaultBlockState(),
                    Blocks.DEEPSLATE_TILES.defaultBlockState(),
                    Blocks.CHISELED_STONE_BRICKS.defaultBlockState()
            );
        }

        static Palette kneelingCourt() {
            return new Palette(
                    ModBlocks.BOUND_DEEPSLATE.get().defaultBlockState(),
                    Blocks.POLISHED_ANDESITE.defaultBlockState(),
                    Blocks.POLISHED_DIORITE.defaultBlockState(),
                    Blocks.SMOOTH_QUARTZ.defaultBlockState(),
                    Blocks.CHISELED_QUARTZ_BLOCK.defaultBlockState()
            );
        }
    }
}
