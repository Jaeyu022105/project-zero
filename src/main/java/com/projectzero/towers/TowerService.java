package com.projectzero.towers;

import com.projectzero.ProjectZero;
import com.projectzero.economy.WalletService;
import com.projectzero.gates.BossArenaLockService;
import com.projectzero.leveling.LevelingService;
import com.projectzero.towers.boss.FloorBossController;
import com.projectzero.ui.NoticeType;
import com.projectzero.ui.SystemNotices;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.QuartPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.ForgeRegistries;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Server-authoritative manager for floor towers (DESIGN-DOCUMENT.md §21c):
 * active floor fights, Raid Door sealing via {@link BossArenaLockService}, multi-bar
 * {@link FloorBossController} orchestration, server-wide floor clears, 2-minute empty
 * floor resets, and guaranteed story Thornkeep placement north of the spawn town.
 */
public final class TowerService {
    private TowerService() {}

    /** Runtime state for one floor inside one tower instance. */
    private static final class FloorRuntime {
        enum State { IDLE, ACTIVE, CLEARED_COOLDOWN }

        final String key;
        final String instanceId;
        final String towerId;
        final int floorNumber;
        State state = State.IDLE;
        @Nullable FloorBossController controller;
        int emptyTicks = 0;

        FloorRuntime(String instanceId, String towerId, int floorNumber) {
            this.key = instanceId + "#f" + floorNumber;
            this.instanceId = instanceId;
            this.towerId = towerId;
            this.floorNumber = floorNumber;
        }
    }

    private static final Map<String, FloorRuntime> FLOOR_RUNTIMES = new ConcurrentHashMap<>();
    /** Fast lookup from boss entity UUID -> active FloorBossController for LivingHurtEvent interception. */
    private static final Map<UUID, FloorBossController> CONTROLLERS_BY_BOSS = new ConcurrentHashMap<>();
    /** Tracks which players already heard floor-entry hooks per (playerUUID + ":" + towerId + ":" + floor). */
    private static final Map<String, Boolean> ENTERED_FLOOR_SESSION = new ConcurrentHashMap<>();

    public static void clearRuntimeCaches() {
        FLOOR_RUNTIMES.clear();
        CONTROLLERS_BY_BOSS.clear();
        ENTERED_FLOOR_SESSION.clear();
    }

    public static @Nullable FloorBossController controllerForBoss(UUID bossId) {
        return CONTROLLERS_BY_BOSS.get(bossId);
    }

    /** Builds a tower live at {@code origin} and registers it in {@link TowerSavedData}. */
    public static @Nullable TowerSavedData.TowerInstance buildLive(ServerLevel level, String towerId, BlockPos origin) {
        TowerDefinition def = TowerRegistry.get(towerId);
        if (def == null) return null;
        TowerSavedData data = TowerSavedData.get(level);
        long seed = level.getSeed() ^ origin.asLong();
        int cleared = data.serverClearedFloor(towerId);
        TowerBuilder.placeTowerBlocks(level, origin, null, def, seed, cleared);
        TowerSavedData.TowerInstance inst = data.registerInstance(towerId, level.dimension().location(), origin, seed);
        ProjectZero.LOGGER.info("Built floor tower '{}' at {}", towerId, origin.toShortString());
        return inst;
    }

    /**
     * Ensures at least one Thornkeep exists within ~1500 blocks north of the spawn Frontier Town
     * without forcing chunk loads during world creation (AGENTS.md worldgen rule).
     */
    public static void planStoryThornkeep(ServerLevel overworld, BlockPos spawnTownCenter) {
        TowerSavedData data = TowerSavedData.get(overworld);
        // The flag is the first continent's; a starter town elsewhere is built once and plans its own (§16i).
        if (overworld.dimension().equals(Level.OVERWORLD)) {
            if (data.storyThornkeepPlanned()) return;
            boolean built = !data.instancesOf("thornkeep").isEmpty();
            data.setStoryThornkeepPlanned(true);
            if (built) return;
        }

        ChunkGenerator gen = overworld.getChunkSource().getGenerator();
        RandomState rs = overworld.getChunkSource().randomState();

        BlockPos bestPos = null;
        int bestScore = Integer.MAX_VALUE;
        for (int dz = TowerRules.STORY_NORTH_MIN_Z; dz <= TowerRules.STORY_NORTH_MAX_Z; dz += TowerRules.STORY_SEARCH_STEP) {
            for (int dx = -TowerRules.STORY_NORTH_MAX_X_OFFSET; dx <= TowerRules.STORY_NORTH_MAX_X_OFFSET; dx += TowerRules.STORY_SEARCH_STEP) {
                int x = spawnTownCenter.getX() + dx;
                int z = spawnTownCenter.getZ() - dz; // north = -Z
                int sy = com.projectzero.worldgen.GroundHeights.top(gen, x, z, Heightmap.Types.WORLD_SURFACE_WG, overworld, rs);
                if (sy < TowerRules.MIN_SURFACE_Y || sy > TowerRules.MAX_SURFACE_Y) continue;

                Holder<Biome> biome = gen.getBiomeSource().getNoiseBiome(
                        QuartPos.fromBlock(x), QuartPos.fromBlock(sy), QuartPos.fromBlock(z), rs.sampler());
                ResourceKey<Biome> key = biome.unwrapKey().orElse(null);
                String path = key != null ? key.location().getPath() : "";
                boolean wet = path.contains("ocean") || path.contains("river") || path.contains("beach");
                boolean highland = path.contains("hills") || path.contains("meadow") || path.contains("taiga")
                        || path.contains("grove") || path.contains("peaks") || path.contains("cloud_forest")
                        || path.contains("elderwood") || path.contains("capwood") || path.contains("forest");

                int minY = sy, maxY = sy;
                int[][] off = {{16, 0}, {-16, 0}, {0, 16}, {0, -16}};
                for (int[] o : off) {
                    int oy = com.projectzero.worldgen.GroundHeights.top(gen, x + o[0], z + o[1], Heightmap.Types.WORLD_SURFACE_WG, overworld, rs);
                    minY = Math.min(minY, oy);
                    maxY = Math.max(maxY, oy);
                }
                int delta = maxY - minY;
                int score = (wet ? 2000 : 0) + (highland ? 0 : 400) + delta * 15 + Math.abs(sy - 96) + (dz - TowerRules.STORY_NORTH_MIN_Z) / 8;
                if (score < bestScore) {
                    bestScore = score;
                    bestPos = new BlockPos(x, sy, z);
                }
            }
        }
        if (bestPos == null) {
            int x = spawnTownCenter.getX();
            int z = spawnTownCenter.getZ() - 800;
            int sy = Math.max(TowerRules.MIN_SURFACE_Y,
                    com.projectzero.worldgen.GroundHeights.top(gen, x, z, Heightmap.Types.WORLD_SURFACE_WG, overworld, rs));
            bestPos = new BlockPos(x, sy, z);
        }
        long seed = overworld.getSeed() ^ 0x54484F524E4B4550L;
        data.addPending(new TowerSavedData.PendingTower("thornkeep", overworld.dimension().location(), bestPos, seed));
        ProjectZero.LOGGER.info("Planned story Thornkeep north of frontier at {}", bestPos.toShortString());
    }

    /** Main server-level tick for floor towers. */
    public static void tickLevel(ServerLevel level) {
        if (level.players().isEmpty()) return;

        TowerSavedData data = TowerSavedData.get(level);
        ResourceLocation dim = level.dimension().location();

        // 1. Materialize pending story Thornkeep once any player gets within trigger range.
        if (level.getGameTime() % 20L == 0L) {
            for (TowerSavedData.PendingTower p : data.pendingTowers()) {
                if (!p.dimension().equals(dim)) continue;
                boolean near = false;
                double rSq = (double) TowerRules.PENDING_BUILD_TRIGGER_RADIUS * TowerRules.PENDING_BUILD_TRIGGER_RADIUS;
                for (ServerPlayer sp : level.players()) {
                    if (sp.blockPosition().distSqr(p.origin()) <= rSq) {
                        near = true;
                        break;
                    }
                }
                if (near) {
                    data.removePending(p);
                    if (!data.hasInstanceNear(dim, p.origin(), 96)) {
                        com.projectzero.worldgen.QuietBuild.run(() -> buildLive(level, p.towerId(), p.origin()));
                    }
                }
            }
        }

        // 2. Tick every loaded tower instance in this dimension.
        for (TowerSavedData.TowerInstance inst : data.instances()) {
            if (!inst.dimension.equals(dim)) continue;
            if (!level.isLoaded(inst.origin)) continue;
            TowerDefinition def = TowerRegistry.get(inst.towerId);
            if (def == null) continue;
            tickTowerInstance(level, data, inst, def);
        }
    }

    private static void tickTowerInstance(ServerLevel level, TowerSavedData data,
                                          TowerSavedData.TowerInstance inst, TowerDefinition def) {
        int outerR = def.outerRadius() + TowerRules.STAIRWELL_DEPTH + 4;
        double checkRangeSq = (double) (outerR + 24) * (outerR + 24);

        // Quick collect nearby players.
        List<ServerPlayer> nearby = new ArrayList<>();
        for (ServerPlayer sp : level.players()) {
            if (!sp.isAlive() || sp.isSpectator()) continue;
            double dx = sp.getX() - (inst.origin.getX() + 0.5);
            double dz = sp.getZ() - (inst.origin.getZ() + 0.5);
            if (dx * dx + dz * dz <= checkRangeSq) {
                nearby.add(sp);
            }
        }

        // Sync Floor Seals with server-wide progress (every 40t in case another instance cleared a floor).
        if (level.getGameTime() % 40L == 0L) {
            int serverCleared = data.serverClearedFloor(inst.towerId);
            if (serverCleared > inst.highestClearedFloor) {
                for (int f = inst.highestClearedFloor + 1; f <= serverCleared && f < def.floorCount(); f++) {
                    TowerBuilder.setFloorSealState(level, inst.origin, def, f, false);
                }
                inst.highestClearedFloor = serverCleared;
                data.setDirty();
            }
        }

        // Enforce floor-skip prevention (cannot fly/ender-pearl onto locked upper floors in survival).
        int maxAllowedFloor = Math.min(def.floorCount(), inst.highestClearedFloor + 1);
        for (ServerPlayer sp : nearby) {
            if (sp.isCreative() || sp.isSpectator()) continue;
            double dx = sp.getX() - (inst.origin.getX() + 0.5);
            double dz = sp.getZ() - (inst.origin.getZ() + 0.5);
            if (dx * dx + dz * dz <= (def.outerRadius() + 1) * (def.outerRadius() + 1)) {
                int relY = (int) Math.floor(sp.getY()) - inst.origin.getY();
                if (relY >= 0) {
                    int f = 1 + (relY / def.floorHeight());
                    if (f > maxAllowedFloor && f <= def.floorCount() + 1) {
                        BlockPos safe = TowerBuilder.floorEntryPos(inst.origin, def, maxAllowedFloor);
                        sp.teleportTo(level, safe.getX() + 0.5, safe.getY(), safe.getZ() + 0.5, sp.getYRot(), sp.getXRot());
                        sp.setDeltaMovement(Vec3.ZERO);
                        SystemNotices.system(sp, NoticeType.GATE,
                                Component.translatable("message.projectzero.tower.floor_sealed", f));
                    }
                }
            }
        }

        // Tick each floor's raid state.
        for (TowerFloorDefinition floor : def.floors()) {
            int f = floor.floor();
            int fy = TowerBuilder.floorY(inst.origin, def, f);
            int fyTop = fy + def.floorHeight() - 1;
            double arenaR = TowerRules.INTERIOR_RADIUS - 0.8;

            List<ServerPlayer> inArena = new ArrayList<>();
            List<ServerPlayer> survivalInArena = new ArrayList<>();
            for (ServerPlayer sp : nearby) {
                double dx = sp.getX() - (inst.origin.getX() + 0.5);
                double dz = sp.getZ() - (inst.origin.getZ() + 0.5);
                if (dx * dx + dz * dz <= arenaR * arenaR && sp.getY() >= fy - 0.5 && sp.getY() < fyTop) {
                    inArena.add(sp);
                    if (!sp.isCreative()) {
                        survivalInArena.add(sp);
                    }
                }
            }

            // Emit subtle floor mood particles when players are present.
            if (!inArena.isEmpty() && level.getGameTime() % 8L == 0L) {
                emitFloorMoodParticles(level, inst.origin, fy, floor);
            }

            // Story / floor-entry callback (e.g. entering Thornkeep floor 5).
            for (ServerPlayer sp : inArena) {
                String sessionKey = sp.getUUID() + ":" + inst.towerId + ":" + f;
                if (ENTERED_FLOOR_SESSION.putIfAbsent(sessionKey, Boolean.TRUE) == null) {
                    com.projectzero.story.StoryService.onEnterTowerFloor(sp, inst.towerId, f);
                }
            }

            String runtimeKey = inst.instanceId + "#f" + f;
            FloorRuntime rt = FLOOR_RUNTIMES.get(runtimeKey);

            if (rt == null || rt.state == FloorRuntime.State.IDLE) {
                // Start the floor boss encounter as soon as a player steps deep enough inside the arena.
                boolean triggered = false;
                for (ServerPlayer sp : survivalInArena) {
                    double dx = sp.getX() - (inst.origin.getX() + 0.5);
                    double dz = sp.getZ() - (inst.origin.getZ() + 0.5);
                    if (dx * dx + dz * dz <= (arenaR - 2.2) * (arenaR - 2.2)) {
                        triggered = true;
                        break;
                    }
                }
                if (triggered) {
                    startFloorFight(level, inst, def, floor, survivalInArena);
                }
            } else if (rt.state == FloorRuntime.State.ACTIVE) {
                FloorBossController ctrl = rt.controller;
                if (ctrl == null) {
                    resetFloorRuntime(level, rt);
                    continue;
                }
                // Try locking Raid Door if not yet locked (retries cleanly once players step clear of the threshold).
                if (!BossArenaLockService.isKeyLocked(rt.key)) {
                    BossArenaLockService.lockPositions(level, rt.key,
                            TowerBuilder.raidDoorPositions(inst.origin, def, f));
                }

                ctrl.tick(level, inArena);

                if (ctrl.isBossDefeated()) {
                    onFloorCleared(level, data, inst, def, floor, rt, ctrl, inArena);
                } else if (survivalInArena.isEmpty()) {
                    rt.emptyTicks++;
                    if (rt.emptyTicks >= TowerRules.WIPE_RESET_TICKS) {
                        resetFloorRuntime(level, rt);
                    }
                } else {
                    rt.emptyTicks = 0;
                }
            } else if (rt.state == FloorRuntime.State.CLEARED_COOLDOWN) {
                if (inArena.isEmpty()) {
                    rt.emptyTicks++;
                    if (rt.emptyTicks >= TowerRules.FLOOR_RESET_EMPTY_TICKS) {
                        // 2 minutes empty: boss & guardians reset for later parties (Floor Seal stays open!).
                        FLOOR_RUNTIMES.remove(runtimeKey);
                    }
                } else {
                    rt.emptyTicks = 0;
                }
            }
        }
    }

    private static void startFloorFight(ServerLevel level, TowerSavedData.TowerInstance inst,
                                        TowerDefinition def, TowerFloorDefinition floor,
                                        List<ServerPlayer> triggers) {
        Mob boss = FloorBossController.spawnFloorBoss(level, inst.instanceId, def, floor, inst.origin);
        if (boss == null) return;

        FloorRuntime rt = new FloorRuntime(inst.instanceId, inst.towerId, floor.floor());
        FloorBossController ctrl = new FloorBossController(level, inst.instanceId, def, floor, inst.origin, boss);
        for (ServerPlayer sp : triggers) {
            ctrl.recordParticipant(sp);
        }
        rt.state = FloorRuntime.State.ACTIVE;
        rt.controller = ctrl;
        rt.emptyTicks = 0;

        FLOOR_RUNTIMES.put(rt.key, rt);
        CONTROLLERS_BY_BOSS.put(boss.getUUID(), ctrl);
        BossArenaLockService.lockPositions(level, rt.key,
                TowerBuilder.raidDoorPositions(inst.origin, def, floor.floor()));

        Component floorTitle = Component.translatable(floor.nameKey());
        for (ServerPlayer sp : triggers) {
            SystemNotices.system(sp, NoticeType.GATE,
                    Component.translatable("message.projectzero.tower.floor_begin", floor.floor(), floorTitle));
        }
    }

    private static void onFloorCleared(ServerLevel level, TowerSavedData data,
                                       TowerSavedData.TowerInstance inst, TowerDefinition def,
                                       TowerFloorDefinition floor, FloorRuntime rt,
                                       FloorBossController ctrl, List<ServerPlayer> inArena) {
        CONTROLLERS_BY_BOSS.remove(ctrl.bossId());
        BossArenaLockService.unlockPositions(level, rt.key);

        // Collect all participating players (currently on floor or credited participants online).
        Map<UUID, ServerPlayer> partyMap = new HashMap<>();
        for (ServerPlayer sp : inArena) {
            partyMap.put(sp.getUUID(), sp);
        }
        for (UUID pid : ctrl.participants()) {
            ServerPlayer sp = level.getServer().getPlayerList().getPlayer(pid);
            if (sp != null) partyMap.put(pid, sp);
        }
        List<ServerPlayer> party = new ArrayList<>(partyMap.values());

        boolean firstServerClear = data.markServerFloorCleared(inst.towerId, floor.floor());
        if (firstServerClear) {
            // Permanently dissolve this floor's stairwell Floor Seal for everyone on the server!
            if (floor.floor() < def.floorCount()) {
                for (TowerSavedData.TowerInstance anyInst : data.instancesOf(inst.towerId)) {
                    ServerLevel dimLevel = level.getServer().getLevel(
                            ResourceKey.create(net.minecraft.core.registries.Registries.DIMENSION, anyInst.dimension));
                    if (dimLevel != null && dimLevel.isLoaded(anyInst.origin)) {
                        TowerBuilder.setFloorSealState(dimLevel, anyInst.origin, def, floor.floor(), false);
                        List<BlockPos> sealBlocks = TowerBuilder.floorSealPositions(anyInst.origin, def, floor.floor());
                        if (!sealBlocks.isEmpty()) {
                            BlockPos mid = sealBlocks.get(sealBlocks.size() / 2);
                            dimLevel.playSound(null, mid, SoundEvents.END_PORTAL_SPAWN, SoundSource.BLOCKS, 0.9F, 1.15F);
                            dimLevel.sendParticles(ParticleTypes.END_ROD,
                                    mid.getX() + 0.5, mid.getY() + 0.5, mid.getZ() + 0.5, 40, 1.8, 2.2, 1.8, 0.08);
                        }
                    }
                }
            }

            // Server-wide [System] notice: "Thornkeep, floor N: cleared by <party>."
            String partyNames = party.isEmpty() ? "unknown"
                    : party.stream().map(p -> p.getGameProfile().getName()).reduce((a, b) -> a + ", " + b).orElse("unknown");
            Component towerName = Component.translatable(def.nameKey());
            Component broadcast = Component.translatable("message.projectzero.tower.server_clear",
                    towerName, floor.floor(), partyNames);
            for (ServerPlayer all : level.getServer().getPlayerList().getPlayers()) {
                SystemNotices.system(all, NoticeType.GATE, broadcast);
            }
        }

        // Grant per-floor rewards & notify main story (TOWER_FLOOR).
        TowerFloorDefinition.Rewards rewards = floor.rewards();
        for (ServerPlayer sp : party) {
            com.projectzero.guilds.GuildService.onFloorBossCleared(sp);
            if (rewards.xp() > 0) LevelingService.grantXp(sp, rewards.xp());
            if (rewards.marks() > 0L) WalletService.pay(sp, rewards.marks());
            for (TowerFloorDefinition.ItemDrop drop : rewards.items()) {
                Item item = ForgeRegistries.ITEMS.getValue(drop.itemId());
                if (item != null) {
                    ItemStack st = new ItemStack(item, drop.count());
                    if (!sp.getInventory().add(st)) sp.drop(st, false);
                }
            }
            boolean firstForPlayer = data.markPlayerFloorCleared(sp.getUUID(), inst.towerId, floor.floor());
            com.projectzero.story.StoryService.onTowerFloorCleared(sp, inst.towerId, floor.floor(), firstForPlayer);
        }

        rt.controller = null;
        rt.state = FloorRuntime.State.CLEARED_COOLDOWN;
        rt.emptyTicks = 0;
    }

    private static void resetFloorRuntime(ServerLevel level, FloorRuntime rt) {
        if (rt.controller != null) {
            CONTROLLERS_BY_BOSS.remove(rt.controller.bossId());
            rt.controller.cleanupAll(level);
        }
        BossArenaLockService.unlockPositions(level, rt.key);
        FLOOR_RUNTIMES.remove(rt.key);
    }

    /** Resets all server-wide progress and re-seals every loaded instance of {@code towerId}. */
    public static int resetTower(ServerLevel level, String towerId) {
        TowerDefinition def = TowerRegistry.get(towerId);
        if (def == null) return 0;

        // Clean up active runtime fights for this tower.
        for (FloorRuntime rt : new ArrayList<>(FLOOR_RUNTIMES.values())) {
            if (rt.towerId.equals(towerId)) {
                resetFloorRuntime(level, rt);
            }
        }

        TowerSavedData data = TowerSavedData.get(level);
        data.resetTowerProgress(towerId);

        int count = 0;
        for (TowerSavedData.TowerInstance inst : data.instancesOf(towerId)) {
            ServerLevel dimLevel = level.getServer().getLevel(
                    ResourceKey.create(net.minecraft.core.registries.Registries.DIMENSION, inst.dimension));
            if (dimLevel != null && dimLevel.isLoaded(inst.origin)) {
                for (int f = 1; f < def.floorCount(); f++) {
                    TowerBuilder.setFloorSealState(dimLevel, inst.origin, def, f, true);
                }
            }
            count++;
        }
        return count;
    }

    /** Checks whether {@code pos} lies inside the protected shell/interior of any floor tower. */
    public static boolean isInsideTowerProtection(ServerLevel level, BlockPos pos) {
        TowerSavedData data = TowerSavedData.get(level);
        ResourceLocation dim = level.dimension().location();
        for (TowerSavedData.TowerInstance inst : data.instances()) {
            if (!inst.dimension.equals(dim)) continue;
            TowerDefinition def = TowerRegistry.get(inst.towerId);
            if (def == null) continue;
            int r = def.outerRadius() + TowerRules.STAIRWELL_DEPTH + 2;
            int dx = pos.getX() - inst.origin.getX();
            int dz = pos.getZ() - inst.origin.getZ();
            if (Math.abs(dx) <= r && Math.abs(dz) <= r
                    && pos.getY() >= inst.origin.getY() - 12
                    && pos.getY() <= inst.origin.getY() + def.totalHeight() + 8) {
                return true;
            }
        }
        return false;
    }

    private static void emitFloorMoodParticles(ServerLevel level, BlockPos origin, int fy, TowerFloorDefinition floor) {
        ParticleOptions particle = switch (floor.mood()) {
            case "flooded" -> ParticleTypes.FALLING_WATER;
            case "cramped" -> ParticleTypes.SMOKE;
            case "frozen" -> ParticleTypes.SNOWFLAKE;
            case "open_crown" -> ParticleTypes.SPORE_BLOSSOM_AIR;
            default -> ParticleTypes.MYCELIUM;
        };
        if (floor.ambientParticle() != null) {
            var type = BuiltInRegistries.PARTICLE_TYPE.get(floor.ambientParticle());
            if (type instanceof ParticleOptions opts) {
                particle = opts;
            }
        }
        double px = origin.getX() + 0.5 + (level.random.nextDouble() - 0.5) * 26.0;
        double py = fy + 2.0 + level.random.nextDouble() * 8.0;
        double pz = origin.getZ() + 0.5 + (level.random.nextDouble() - 0.5) * 26.0;
        level.sendParticles(particle, px, py, pz, 3, 1.5, 1.0, 1.5, 0.01);
    }
}
