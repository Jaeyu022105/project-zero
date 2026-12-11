package com.projectzero.gates.proving;

import com.projectzero.gates.GateBlock;
import com.projectzero.gates.GateDungeonArena;
import com.projectzero.gates.GateRank;
import com.projectzero.gates.MobScaling;
import com.projectzero.registry.ModBlocks;
import com.projectzero.registry.ModEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * Builds the short solo Proving Gate dungeon inside a dedicated {@code projectzero:dungeon} slot (§5).
 * Palette: a quiet hall of pale stone with tall empty plinths ({@code TODO(claude-art)}).
 * Layout (physical, walkable end-to-end — zero internal teleports):
 * Entrance Vestibule → Combat Hall 1 → Combat Hall 2 → Trial Chamber (Proving Shade).
 */
public final class ProvingArenaBuilder {
    private ProvingArenaBuilder() {}

    private static final BlockState FLOOR = Blocks.SMOOTH_QUARTZ.defaultBlockState();
    private static final BlockState WALL = Blocks.POLISHED_DIORITE.defaultBlockState();
    private static final BlockState PILLAR = Blocks.QUARTZ_PILLAR.defaultBlockState();
    private static final BlockState PLINTH = Blocks.CHISELED_QUARTZ_BLOCK.defaultBlockState();
    private static final BlockState CEIL = Blocks.CALCITE.defaultBlockState();
    private static final BlockState LIGHT = Blocks.SEA_LANTERN.defaultBlockState();
    private static final BlockState SHELL = ModBlocks.BOUND_STONE.get().defaultBlockState();

    public static Vec3 entranceSpawn(int slot) {
        BlockPos o = GateDungeonArena.origin(slot);
        return new Vec3(o.getX() + 0.5, o.getY() + 1.1, o.getZ() + 6.5);
    }

    public static BlockPos trialChamberCenter(int slot) {
        BlockPos o = GateDungeonArena.origin(slot);
        return new BlockPos(o.getX(), o.getY(), o.getZ() + 86);
    }

    public static ProvingShadeEntity buildAndPopulate(ServerLevel dungeonLevel, int slot,
                                                      GateRank rank, ServerPlayer challenger) {
        BlockPos o = GateDungeonArena.origin(slot);
        RandomSource rng = RandomSource.create(slot * 4931L + 0x5010L);

        // Entrance vestibule (z = 2..12, halfW = 6, h = 8)
        carveHall(dungeonLevel, o, 2, 12, 6, 8);
        // Corridor 1 (z = 12..18, halfW = 3, h = 6)
        carveHall(dungeonLevel, o, 12, 18, 3, 6);
        // Combat Room 1 (z = 18..36, halfW = 9, h = 10)
        carveHall(dungeonLevel, o, 18, 36, 9, 10);
        placePlinths(dungeonLevel, o, 21, 33, 7);
        // Corridor 2 (z = 36..42, halfW = 3, h = 6)
        carveHall(dungeonLevel, o, 36, 42, 3, 6);
        // Combat Room 2 (z = 42..60, halfW = 9, h = 10)
        carveHall(dungeonLevel, o, 42, 60, 9, 10);
        placePlinths(dungeonLevel, o, 45, 57, 7);
        // Grand Corridor to Trial Chamber (z = 60..68, halfW = 4, h = 8)
        carveHall(dungeonLevel, o, 60, 68, 4, 8);
        // Trial Chamber (z = 68..104, halfW = 14, h = 14)
        carveHall(dungeonLevel, o, 68, 104, 14, 14);
        placePlinths(dungeonLevel, o, 72, 100, 11);

        // Open connecting doorways cleanly between halls
        clearArch(dungeonLevel, o, 12, 3, 5);
        clearArch(dungeonLevel, o, 18, 3, 5);
        clearArch(dungeonLevel, o, 36, 3, 5);
        clearArch(dungeonLevel, o, 42, 3, 5);
        clearArch(dungeonLevel, o, 60, 4, 7);
        clearArch(dungeonLevel, o, 68, 4, 7);

        // Register authoritative instance bounds for the Proving Gate slot.
        com.projectzero.instance.InstanceProtectionService.registerDungeonBounds(
                dungeonLevel, slot,
                new net.minecraft.world.level.levelgen.structure.BoundingBox(
                        o.getX() - 16, o.getY() - 1, o.getZ() + 1,
                        o.getX() + 16, o.getY() + 15, o.getZ() + 105),
                BlockPos.containing(entranceSpawn(slot)));

        // Populate Room 1 and Room 2 with the player's rank's gate mobs
        spawnRoomMobs(dungeonLevel, o.offset(0, 1, 27), rank, 4, rng);
        spawnRoomMobs(dungeonLevel, o.offset(0, 1, 51), rank, 5, rng);

        // Spawn the Proving Shade on the far plinth of the Trial Chamber
        BlockPos shadeSpot = o.offset(0, 1, 96);
        ProvingShadeEntity shade = ModEntities.PROVING_SHADE.get().create(dungeonLevel);
        if (shade != null) {
            shade.moveTo(shadeSpot.getX() + 0.5, shadeSpot.getY(), shadeSpot.getZ() + 0.5, 180.0F, 0.0F);
            shade.setPersistenceRequired();
            shade.finalizeSpawn(dungeonLevel, dungeonLevel.getCurrentDifficultyAt(shadeSpot), MobSpawnType.EVENT, null);
            shade.configureForChallenger(challenger, slot, trialChamberCenter(slot));
            dungeonLevel.addFreshEntity(shade);
        }
        return shade;
    }

    public static void openExitPortal(ServerLevel dungeonLevel, int slot, GateRank rank) {
        BlockPos center = trialChamberCenter(slot).offset(-1, 1, 12);
        BlockState exit = ModBlocks.GATE_PORTAL.get().defaultBlockState()
                .setValue(GateBlock.RANK, rank)
                .setValue(GateBlock.EXIT, true)
                .setValue(GateBlock.SEA, false)
                .setValue(GateBlock.BROKEN, false)
                .setValue(GateBlock.RED, false)
                .setValue(GateBlock.PROVING, true);
        for (int dx = 0; dx < 2; dx++) {
            for (int dy = 0; dy < 3; dy++) {
                dungeonLevel.setBlock(center.offset(dx, dy, 0), exit, Block.UPDATE_ALL);
            }
        }
    }

    private static void carveHall(ServerLevel level, BlockPos o, int z0, int z1, int halfW, int h) {
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        for (int z = z0 - 1; z <= z1 + 1; z++) {
            for (int x = -halfW - 1; x <= halfW + 1; x++) {
                for (int y = -1; y <= h + 1; y++) {
                    boolean shell = z == z0 - 1 || z == z1 + 1 || Math.abs(x) == halfW + 1 || y == -1 || y == h + 1;
                    boolean boundary = z == z0 || z == z1 || Math.abs(x) == halfW || y == 0 || y == h;
                    m.set(o.getX() + x, o.getY() + y, o.getZ() + z);
                    if (shell) {
                        if (level.getBlockState(m).isAir()) {
                            level.setBlock(m, SHELL, Block.UPDATE_CLIENTS);
                        }
                    } else if (y == 0) {
                        boolean seam = Math.abs(x) == 0 && Math.floorMod(z, 6) == 0;
                        level.setBlock(m, seam ? LIGHT : FLOOR, Block.UPDATE_CLIENTS);
                    } else if (y == h) {
                        level.setBlock(m, CEIL, Block.UPDATE_CLIENTS);
                    } else if (boundary) {
                        boolean trim = y == 1 || y == h - 1;
                        level.setBlock(m, trim ? PLINTH : WALL, Block.UPDATE_CLIENTS);
                    } else {
                        level.setBlock(m, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
                    }
                }
            }
        }
    }

    private static void clearArch(ServerLevel level, BlockPos o, int z, int halfW, int h) {
        for (int dz = -1; dz <= 1; dz++) {
            for (int x = -halfW + 1; x <= halfW - 1; x++) {
                for (int y = 1; y <= h - 1; y++) {
                    level.setBlock(o.offset(x, y, z + dz), Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
                }
            }
        }
    }

    /** Places tall empty pale-stone plinths along both sides of a room (TODO(claude-art)). */
    private static void placePlinths(ServerLevel level, BlockPos o, int zStart, int zEnd, int xOffset) {
        for (int z = zStart; z <= zEnd; z += 6) {
            for (int sx : new int[]{-xOffset, xOffset}) {
                level.setBlock(o.offset(sx, 1, z), PLINTH, Block.UPDATE_CLIENTS);
                level.setBlock(o.offset(sx, 2, z), PILLAR, Block.UPDATE_CLIENTS);
                level.setBlock(o.offset(sx, 3, z), PILLAR, Block.UPDATE_CLIENTS);
                level.setBlock(o.offset(sx, 4, z), PLINTH, Block.UPDATE_CLIENTS);
            }
        }
    }

    private static void spawnRoomMobs(ServerLevel level, BlockPos center, GateRank rank, int count, RandomSource rng) {
        EntityType<?>[] pool = switch (rank) {
            case E, D -> new EntityType<?>[]{ModEntities.RIFT_SCAVENGER.get(), ModEntities.GOBLIN_CUTTER.get()};
            case C -> new EntityType<?>[]{ModEntities.HOBGOBLIN_SPEARMAN.get(), ModEntities.HOBGOBLIN_SHIELDBEARER.get(), ModEntities.RIFT_SCAVENGER.get()};
            case B -> new EntityType<?>[]{ModEntities.ORC_BRUTE.get(), ModEntities.ORC_RAVAGER.get(), ModEntities.DUSK_BLADE.get()};
            case A, S -> new EntityType<?>[]{ModEntities.DUSK_BLADE.get(), ModEntities.DUSK_ARCHER.get(), ModEntities.DUSK_WARDEN.get()};
        };
        int lv = rank.minLevel() + Math.max(1, (rank.maxLevel() - rank.minLevel()) / 2);
        for (int i = 0; i < count; i++) {
            EntityType<?> type = pool[rng.nextInt(pool.length)];
            var ent = type.create(level);
            if (!(ent instanceof Mob mob)) continue;
            double ox = (rng.nextDouble() - 0.5) * 10.0;
            double oz = (rng.nextDouble() - 0.5) * 8.0;
            mob.moveTo(center.getX() + ox, center.getY(), center.getZ() + oz, 180.0F, 0.0F);
            mob.setPersistenceRequired();
            mob.finalizeSpawn(level, level.getCurrentDifficultyAt(center), MobSpawnType.EVENT, null);
            MobScaling.apply(mob, rank, lv);
            level.addFreshEntity(mob);
        }
    }
}
