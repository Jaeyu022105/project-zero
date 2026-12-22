package com.projectzero.gates;

import com.projectzero.ProjectZero;
import com.projectzero.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.server.ServerStartedEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Manages boss arenas in two modes:
 * <ul>
 *   <li><b>SEALED</b> (§10): locks and unlocks a dungeon boss cavern's entrance tunnel with
 *       {@code projectzero:rift_seal} blocks persisted in {@link DungeonSavedData}.</li>
 *   <li><b>OPEN</b> (§23a): tracks an open-world arena (centre, radius, boss leash, and 10 s
 *       out-of-arena reset grace) with no walls, domes, or overlays.</li>
 * </ul>
 */
@Mod.EventBusSubscriber(modid = ProjectZero.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class BossArenaLockService {
    private BossArenaLockService() {}

    public enum ArenaMode {
        SEALED,
        OPEN
    }

    /**
     * Non-persistent chunk ticket (~15 s, refreshed while active and explicitly removed when a fight ends/resets)
     * keeping wide open-arena chunks (80–150 blocks) loaded during combat (§26e).
     */
    private static final TicketType<ChunkPos> OPEN_ARENA_TICKET =
            TicketType.create("projectzero_open_arena", Comparator.comparingLong(ChunkPos::toLong), 20 * 15);
    private static final int TICKET_REFRESH_INTERVAL = 100;
    private static final int TICKET_RADIUS = 2;

    /** Runtime state for one active open-world boss arena (§23a, §26e). */
    public static final class OpenArena {
        public final UUID bossId;
        public final ResourceKey<Level> dimension;
        public Vec3 center;
        public double radius;
        public int resetGraceTicks;
        public boolean fightActive = false;
        public int emptyTicks = 0;
        /** How far above the centre the arena still reaches. A lair under the ground sets it, so nobody walking overhead counts. */
        public double headroom = Double.MAX_VALUE;
        public @Nullable ServerBossEvent bossBar;
        final Set<ChunkPos> ticketChunks = new HashSet<>();
        long lastTicketRefreshTick = -1000L;

        OpenArena(UUID bossId, ResourceKey<Level> dimension, Vec3 center, double radius, int resetGraceTicks,
                  @Nullable ServerBossEvent bossBar) {
            this.bossId = bossId;
            this.dimension = dimension;
            this.center = center;
            this.radius = Math.max(12.0, radius);
            this.resetGraceTicks = Math.max(20, resetGraceTicks);
            this.bossBar = bossBar;
        }

        public boolean contains(Vec3 pos) {
            if (pos.y > center.y + headroom) return false;
            double dx = pos.x - center.x;
            double dz = pos.z - center.z;
            return dx * dx + dz * dz <= radius * radius;
        }
    }

    private static final Map<UUID, OpenArena> OPEN_ARENAS = new ConcurrentHashMap<>();
    /** Keyed sealed-mode door locks for non-dungeon boss arenas such as floor towers (§21c). */
    private static final Map<String, List<BlockPos>> SEALED_DOORS = new ConcurrentHashMap<>();

    /**
     * Seals a list of doorway air positions using {@code projectzero:rift_seal} (sealed mode).
     * Never seals a block a player is standing inside.
     */
    public static boolean lockPositions(ServerLevel level, String key, List<BlockPos> candidates) {
        if (key == null || key.isEmpty() || candidates == null || candidates.isEmpty()) return false;
        if (SEALED_DOORS.containsKey(key)) return false;

        for (ServerPlayer player : level.players()) {
            AABB box = player.getBoundingBox();
            for (BlockPos pos : candidates) {
                if (box.intersects(new AABB(pos))) return false;
            }
        }

        BlockState seal = ModBlocks.RIFT_SEAL.get().defaultBlockState();
        List<BlockPos> placed = new ArrayList<>();
        for (BlockPos pos : candidates) {
            if (level.isLoaded(pos) && level.getBlockState(pos).isAir()) {
                level.setBlock(pos, seal, 3);
                placed.add(pos.immutable());
            }
        }
        if (placed.isEmpty()) return false;

        SEALED_DOORS.put(key, List.copyOf(placed));
        BlockPos mid = placed.get(placed.size() / 2);
        level.playSound(null, mid.getX() + 0.5, mid.getY() + 0.5, mid.getZ() + 0.5,
                SoundEvents.RESPAWN_ANCHOR_SET_SPAWN, SoundSource.BLOCKS, 1.0F, 0.7F);
        return true;
    }

    /** Unlocks a previously sealed doorway registered under {@code key}. */
    public static boolean unlockPositions(ServerLevel level, String key) {
        List<BlockPos> placed = SEALED_DOORS.remove(key);
        if (placed == null || placed.isEmpty()) return false;
        BlockPos mid = placed.get(placed.size() / 2);
        for (BlockPos pos : placed) {
            if (level.isLoaded(pos) && level.getBlockState(pos).is(ModBlocks.RIFT_SEAL.get())) {
                level.setBlock(pos, Blocks.AIR.defaultBlockState(), 3);
            }
        }
        level.playSound(null, mid.getX() + 0.5, mid.getY() + 0.5, mid.getZ() + 0.5,
                SoundEvents.GLASS_BREAK, SoundSource.BLOCKS, 0.9F, 0.85F);
        return true;
    }

    public static boolean isKeyLocked(String key) {
        return key != null && SEALED_DOORS.containsKey(key);
    }

    /** Registers or updates an open boss arena (§23a: centre, radius, leash, reset). */
    public static OpenArena registerOpenArena(Mob boss, Vec3 center, double radius, int resetGraceTicks) {
        return registerOpenArena(boss, center, radius, resetGraceTicks, null);
    }

    /** Registers or updates an open boss arena with full-radius boss bar &amp; chunk-ticket management (§26e). */
    public static OpenArena registerOpenArena(Mob boss, Vec3 center, double radius, int resetGraceTicks,
                                              @Nullable ServerBossEvent bossBar) {
        OpenArena existing = OPEN_ARENAS.get(boss.getUUID());
        if (existing != null && boss.level() instanceof ServerLevel sl) {
            releaseArenaTickets(sl, existing);
        }
        OpenArena arena = new OpenArena(boss.getUUID(), boss.level().dimension(), center, radius, resetGraceTicks, bossBar);
        OPEN_ARENAS.put(boss.getUUID(), arena);
        return arena;
    }

    public static OpenArena getOpenArena(UUID bossId) {
        return OPEN_ARENAS.get(bossId);
    }

    public static void unregisterOpenArena(UUID bossId) {
        OpenArena removed = OPEN_ARENAS.remove(bossId);
        if (removed != null && removed.bossBar != null) {
            removed.bossBar.removeAllPlayers();
        }
    }

    public static void unregisterOpenArena(ServerLevel level, UUID bossId) {
        OpenArena removed = OPEN_ARENAS.remove(bossId);
        if (removed != null) {
            releaseArenaTickets(level, removed);
            if (removed.bossBar != null) {
                removed.bossBar.removeAllPlayers();
            }
        }
    }

    /**
     * Ticks an open boss arena (§23a, §26e):
     * <ul>
     *     <li>Shows the boss bar to EVERY player inside {@code arena.radius} and hides it when they leave.</li>
     *     <li>Keeps the arena's chunks loaded with a ticket while the fight is active, releasing it on end/reset.</li>
     *     <li>Leashes the boss inside {@code arena.radius} and resets after {@code resetGraceTicks} (10 s) empty.</li>
     * </ul>
     *
     * @return {@code true} if the arena triggered a reset this tick.
     */
    public static boolean tickOpenArena(ServerLevel level, Mob boss, Runnable onReset) {
        OpenArena arena = OPEN_ARENAS.get(boss.getUUID());
        if (arena == null || !arena.dimension.equals(level.dimension())) return false;

        // 1. Leash boss: never chase outside the open arena radius.
        double dx = boss.getX() - arena.center.x;
        double dz = boss.getZ() - arena.center.z;
        double distSq = dx * dx + dz * dz;
        double leash = Math.max(8.0, arena.radius - 2.0);
        if (distSq > leash * leash) {
            double dist = Math.sqrt(distSq);
            double clampedX = arena.center.x + (dx / dist) * (leash - 1.0);
            double clampedZ = arena.center.z + (dz / dist) * (leash - 1.0);
            boss.getNavigation().moveTo(arena.center.x, arena.center.y, arena.center.z, 1.15);
            if (dist > arena.radius + 4.0) {
                boss.setPos(clampedX, boss.getY(), clampedZ);
                boss.setDeltaMovement(Vec3.ZERO);
            }
        }

        // 2. Scan ALL players in the dimension (not vanilla's nearby entity-tracking range!) for boss bar & participants.
        List<ServerPlayer> insideCombatants = new ArrayList<>();
        for (ServerPlayer sp : level.players()) {
            boolean inRadius = sp.isAlive() && !sp.isSpectator() && arena.contains(sp.position());
            if (arena.bossBar != null) {
                if (inRadius) {
                    arena.bossBar.addPlayer(sp);
                } else {
                    arena.bossBar.removePlayer(sp);
                }
            }
            if (inRadius && !sp.isCreative()) {
                insideCombatants.add(sp);
            }
        }

        if (!arena.fightActive) {
            boolean engaged = (boss.getTarget() instanceof ServerPlayer || boss.getHealth() < boss.getMaxHealth())
                    && !insideCombatants.isEmpty();
            if (engaged) {
                arena.fightActive = true;
                arena.emptyTicks = 0;
                refreshArenaTickets(level, arena, level.getGameTime());
            }
            return false;
        }

        // 3. Keep arena chunks loaded while the fight is on.
        long now = level.getGameTime();
        if (now - arena.lastTicketRefreshTick >= TICKET_REFRESH_INTERVAL) {
            refreshArenaTickets(level, arena, now);
        }

        if (insideCombatants.isEmpty()) {
            arena.emptyTicks++;
            if (arena.emptyTicks >= arena.resetGraceTicks) {
                arena.fightActive = false;
                arena.emptyTicks = 0;
                releaseArenaTickets(level, arena);
                boss.setTarget(null);
                boss.setHealth(boss.getMaxHealth());
                boss.getNavigation().stop();
                boss.moveTo(arena.center.x, arena.center.y, arena.center.z, boss.getYRot(), 0.0F);
                if (onReset != null) onReset.run();
                return true;
            }
        } else {
            arena.emptyTicks = 0;
            // Drop target if current target ran outside the open arena.
            if (boss.getTarget() instanceof ServerPlayer sp && !arena.contains(sp.position())) {
                boss.setTarget(insideCombatants.get(0));
            }
        }
        return false;
    }

    private static void refreshArenaTickets(ServerLevel level, OpenArena arena, long now) {
        arena.lastTicketRefreshTick = now;
        int centerCx = ((int) Math.floor(arena.center.x)) >> 4;
        int centerCz = ((int) Math.floor(arena.center.z)) >> 4;
        int chunkSpan = Math.min(10, (int) Math.ceil(arena.radius / 16.0));
        // Place radius-2 entity-ticking tickets on a 3-chunk grid covering the circular arena footprint.
        for (int dcx = -chunkSpan; dcx <= chunkSpan; dcx += 3) {
            for (int dcz = -chunkSpan; dcz <= chunkSpan; dcz += 3) {
                if (dcx * dcx + dcz * dcz > (chunkSpan + 1) * (chunkSpan + 1)) continue;
                ChunkPos cp = new ChunkPos(centerCx + dcx, centerCz + dcz);
                level.getChunkSource().addRegionTicket(OPEN_ARENA_TICKET, cp, TICKET_RADIUS, cp);
                arena.ticketChunks.add(cp);
            }
        }
        // Always include center chunk directly.
        ChunkPos centerChunk = new ChunkPos(centerCx, centerCz);
        level.getChunkSource().addRegionTicket(OPEN_ARENA_TICKET, centerChunk, TICKET_RADIUS, centerChunk);
        arena.ticketChunks.add(centerChunk);
    }

    private static void releaseArenaTickets(ServerLevel level, OpenArena arena) {
        if (arena.ticketChunks.isEmpty()) return;
        for (ChunkPos cp : arena.ticketChunks) {
            level.getChunkSource().removeRegionTicket(OPEN_ARENA_TICKET, cp, TICKET_RADIUS, cp);
        }
        arena.ticketChunks.clear();
        arena.lastTicketRefreshTick = -1000L;
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        OPEN_ARENAS.clear();
        SEALED_DOORS.clear();
    }

    /**
     * Seals the tunnel mouth into the boss cavern of dungeon {@code slot}.
     * No-op if already sealed, if {@code dungeonLevel} is not the dungeon dimension, or if it is a sea gate.
     */
    public static boolean lockArena(ServerLevel dungeonLevel, int slot) {
        if (!dungeonLevel.dimension().equals(GateService.DUNGEON)) return false;
        DungeonSavedData data = DungeonSavedData.get(dungeonLevel);
        DungeonSavedData.DungeonRecord rec = data.record(slot);
        if (rec == null || rec.cleared || rec.sea) return false;
        if (!rec.sealedBlocks.isEmpty()) return false;

        List<BlockPos> candidates = GateDungeonArena.bossTunnelMouthPositions(slot, rec.size, rec.sea);
        if (candidates.isEmpty()) return false;

        // Never seal a block a player is standing in: they would suffocate inside the plug.
        // Wait (the Sentinel retries every few ticks) until the tunnel mouth is clear.
        for (net.minecraft.server.level.ServerPlayer player : dungeonLevel.players()) {
            net.minecraft.world.phys.AABB box = player.getBoundingBox();
            for (BlockPos pos : candidates) {
                if (box.intersects(new net.minecraft.world.phys.AABB(pos))) return false;
            }
        }

        BlockState seal = ModBlocks.RIFT_SEAL.get().defaultBlockState();
        List<BlockPos> placed = new ArrayList<>();
        for (BlockPos pos : candidates) {
            if (dungeonLevel.getBlockState(pos).isAir()) {
                dungeonLevel.setBlock(pos, seal, 3);
                placed.add(pos.immutable());
            }
        }
        if (placed.isEmpty()) return false;

        data.setSealedBlocks(slot, placed);
        BlockPos mid = placed.get(placed.size() / 2);
        dungeonLevel.playSound(null, mid.getX() + 0.5, mid.getY() + 0.5, mid.getZ() + 0.5,
                SoundEvents.RESPAWN_ANCHOR_SET_SPAWN, SoundSource.BLOCKS, 1.0F, 0.7F);
        return true;
    }

    /** Removes every recorded {@code rift_seal} block for dungeon {@code slot}. */
    public static boolean unlockArena(ServerLevel dungeonLevel, int slot) {
        if (!dungeonLevel.dimension().equals(GateService.DUNGEON)) return false;
        DungeonSavedData data = DungeonSavedData.get(dungeonLevel);
        DungeonSavedData.DungeonRecord rec = data.record(slot);
        if (rec == null || rec.sealedBlocks.isEmpty()) return false;

        BlockPos mid = rec.sealedBlocks.get(rec.sealedBlocks.size() / 2);
        for (BlockPos pos : rec.sealedBlocks) {
            if (dungeonLevel.getBlockState(pos).is(ModBlocks.RIFT_SEAL.get())) {
                dungeonLevel.setBlock(pos, Blocks.AIR.defaultBlockState(), 3);
            }
        }
        data.clearSealedBlocks(slot);
        dungeonLevel.playSound(null, mid.getX() + 0.5, mid.getY() + 0.5, mid.getZ() + 0.5,
                SoundEvents.GLASS_BREAK, SoundSource.BLOCKS, 0.9F, 0.85F);
        return true;
    }

    public static boolean isLocked(ServerLevel dungeonLevel, int slot) {
        if (!dungeonLevel.dimension().equals(GateService.DUNGEON)) return false;
        DungeonSavedData.DungeonRecord rec = DungeonSavedData.get(dungeonLevel).record(slot);
        return rec != null && !rec.sealedBlocks.isEmpty();
    }

    /** Clears any stale seals left over from a cleared dungeon on server startup. */
    @SubscribeEvent
    public static void onServerStarted(ServerStartedEvent event) {
        MinecraftServer server = event.getServer();
        ServerLevel dungeonLevel = server.getLevel(GateService.DUNGEON);
        if (dungeonLevel == null) return;
        DungeonSavedData data = DungeonSavedData.get(dungeonLevel);
        int clearedCount = 0;
        for (DungeonSavedData.DungeonRecord rec : data.records()) {
            if (rec.cleared && !rec.sealedBlocks.isEmpty()) {
                for (BlockPos pos : rec.sealedBlocks) {
                    if (dungeonLevel.getBlockState(pos).is(ModBlocks.RIFT_SEAL.get())) {
                        dungeonLevel.setBlock(pos, Blocks.AIR.defaultBlockState(), 3);
                    }
                }
                data.clearSealedBlocks(rec.slot);
                clearedCount++;
            }
        }
        if (clearedCount > 0) {
            ProjectZero.LOGGER.info("Cleared stale boss arena seals for {} cleared dungeon(s)", clearedCount);
        }
    }
}
