package com.projectzero.gates.red.world;

import com.projectzero.ProjectZero;
import com.projectzero.gates.GateRank;
import com.projectzero.gates.MobScaling;
import com.projectzero.gates.red.RedGateRules;
import com.projectzero.gates.red.RedGateSavedData;
import com.projectzero.gates.red.RedWorldDefinition;
import com.projectzero.gates.red.mob.BrineLancerEntity;
import com.projectzero.gates.red.mob.GullWraithEntity;
import com.projectzero.gates.red.mob.HollowChoristerEntity;
import com.projectzero.gates.red.mob.LastMagistrateEntity;
import com.projectzero.registry.ModEntities;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.ChunkPos;

import java.util.List;

/**
 * Orchestrates **The Drowned Colonnade v2** (~1000 blocks across, 8 districts, chunk-by-chunk
 * streaming &amp; lazy proximity mob/vault/boss spawning; DESIGN-DOCUMENT.md §9).
 */
public final class DrownedColonnadeBuilder {
    private DrownedColonnadeBuilder() {}

    /**
     * Initializes a new Drowned Colonnade v2 region without freezing the server:
     * computes the cached {@link DrownedColonnadePlan}, builds ONLY the local 5×5 arrival chunks,
     * sets landmark positions, and registers circular instance bounds.
     */
    public static void buildAndPopulate(ServerLevel level, RedGateSavedData.RedGateRecord rec, RedWorldDefinition def) {
        long startNs = System.nanoTime();
        BlockPos origin = rec.regionOrigin();
        int radius = Math.max(360, Math.min(540, def.radius()));
        RedWorldPalette pal = RedWorldPalette.byId(def.palette());

        DrownedColonnadePlan plan = DrownedColonnadePlan.getOrCreate(rec.slot, origin, radius);
        rec.v2Chunked = true;
        rec.worldRadius = plan.radius;
        rec.arrivalPos = plan.arrivalPos;
        rec.wardensCampPos = plan.wardensCampPos;
        rec.vaultPos = plan.vaults.get(0).pos();
        rec.bossHallPos = plan.bossHallPos;
        rec.builtChunks.clear();
        rec.spawnedMobZonesMask = 0L;
        rec.spawnedVaultsMask = 0;
        rec.magistrateSpawned = false;

        // Register authoritative Red World circular bounds (solid floor, perimeter wall, sky ceiling, build cap)
        com.projectzero.instance.InstanceProtectionService.registerRedWorldBounds(
                level, rec.slot, origin, plan.radius, rec.arrivalPos);

        // Build ONLY the immediate arrival neighborhood (5x5 chunks) synchronously so entry is instant!
        int built = ensureChunksAround(level, rec, plan, pal, rec.arrivalPos, RedGateRules.ENTRY_SYNC_CHUNK_RADIUS, 25);
        long elapsedMs = (System.nanoTime() - startNs) / 1_000_000L;
        ProjectZero.LOGGER.info("Initialized Drowned Colonnade v2 (slot {}, diameter={}, plan={}ms, {} arrival chunks built in {}ms)",
                rec.slot, plan.radius * 2, plan.planTimeMs, built, elapsedMs);
    }

    /**
     * Streams up to {@code maxChunksToBuild} unbuilt chunks within {@code chunkRadius} of {@code focus}
     * (building nearest chunks first!). Returns how many chunks were built in this call.
     */
    public static int ensureChunksAround(ServerLevel level, RedGateSavedData.RedGateRecord rec,
                                         DrownedColonnadePlan plan, RedWorldPalette pal,
                                         BlockPos focus, int chunkRadius, int maxChunksToBuild) {
        int centerCx = focus.getX() >> 4;
        int centerCz = focus.getZ() >> 4;
        int built = 0;

        for (int r = 0; r <= chunkRadius && built < maxChunksToBuild; r++) {
            for (int dx = -r; dx <= r && built < maxChunksToBuild; dx++) {
                for (int dz = -r; dz <= r && built < maxChunksToBuild; dz++) {
                    if (r > 0 && Math.abs(dx) != r && Math.abs(dz) != r) continue;
                    int cx = centerCx + dx;
                    int cz = centerCz + dz;
                    long key = ChunkPos.asLong(cx, cz);
                    if (rec.builtChunks.contains(key)) continue;

                    // Skip chunks completely outside the circular disc
                    int wx = (cx << 4) + 8;
                    int wz = (cz << 4) + 8;
                    long d2 = (long) (wx - plan.origin.getX()) * (wx - plan.origin.getX())
                            + (long) (wz - plan.origin.getZ()) * (wz - plan.origin.getZ());
                    long maxR = plan.radius + 24L;
                    if (d2 > maxR * maxR) {
                        rec.builtChunks.add(key);
                        continue;
                    }

                    DrownedColonnadeChunkBuilder.buildChunk(level, plan, rec.rank, pal, cx, cz);
                    rec.builtChunks.add(key);
                    built++;
                }
            }
        }
        return built;
    }

    /**
     * Streams chunks ahead of exploring players and lazily spawns district mobs, 3 Vault mini-bosses,
     * ambient lagoon fish/glow squid, and The Last Magistrate only as players approach!
     */
    public static void tickStreamingAndSpawns(ServerLevel level, RedGateSavedData data,
                                              RedGateSavedData.RedGateRecord rec,
                                              RedWorldDefinition def, List<ServerPlayer> players) {
        if (!rec.v2Chunked || players.isEmpty()) return;
        DrownedColonnadePlan plan = DrownedColonnadePlan.getOrCreate(rec.slot, rec.regionOrigin(), rec.worldRadius);
        RedWorldPalette pal = RedWorldPalette.byId(def != null ? def.palette() : "aurelline_marble");

        int totalBuilt = 0;
        int budget = RedGateRules.CHUNKS_PER_TICK_BUDGET;
        for (ServerPlayer sp : players) {
            if (totalBuilt >= budget) break;
            totalBuilt += ensureChunksAround(level, rec, plan, pal, sp.blockPosition(),
                    RedGateRules.STREAM_CHUNK_RADIUS, budget - totalBuilt);
        }
        // Landmarks must read from anywhere (owner ask: the temple tree towers over everything, the floating
        // fragments hang where you can see them). Building only around players left them invisible until you
        // were ~100 blocks away, so spare budget pre-builds the landmark chunks in the background, nearest first.
        if (totalBuilt < budget) {
            List<BlockPos> landmarks = new java.util.ArrayList<>();
            landmarks.add(plan.templeTreeCenter);
            landmarks.add(plan.bossHallPos);
            landmarks.add(plan.cliffCityBase);
            for (DrownedColonnadePlan.SkyFragment f : plan.skyFragments) landmarks.add(f.center());
            BlockPos ref = players.get(0).blockPosition();
            landmarks.sort(java.util.Comparator.comparingDouble(p -> p.distSqr(ref)));
            for (BlockPos lm : landmarks) {
                if (totalBuilt >= budget) break;
                totalBuilt += ensureChunksAround(level, rec, plan, pal, lm,
                        RedGateRules.LANDMARK_CHUNK_RADIUS, budget - totalBuilt);
            }
        }
        if (totalBuilt > 0) {
            data.setDirty();
        }

        // Check proximity mob zones every 20 ticks
        if (level.getGameTime() % 20L != 0L) return;

        RandomSource rng = level.getRandom();
        double wakeSq = RedGateRules.MOB_ZONE_WAKE_RADIUS * RedGateRules.MOB_ZONE_WAKE_RADIUS;
        GateRank mobRank = rec.rank;
        int mobLv = mobRank.minLevel() + Math.max(1, (mobRank.maxLevel() - mobRank.minLevel()) / 2);
        boolean dirty = false;

        // 1. District mob zones (Brine Lancers, Hollow Choristers, Gull-wraiths + ambient lagoon life)
        for (DrownedColonnadePlan.MobZone zone : plan.mobZones) {
            long bit = 1L << zone.bitIndex();
            if ((rec.spawnedMobZonesMask & bit) != 0L) continue;
            if (!anyPlayerNear(players, zone.center(), wakeSq)) continue;
            if (!rec.builtChunks.contains(ChunkPos.asLong(zone.center().getX() >> 4, zone.center().getZ() >> 4))) continue;

            rec.spawnedMobZonesMask |= bit;
            dirty = true;
            for (int i = 0; i < zone.count(); i++) {
                String type = (i % 3 == 2) ? zone.secondaryMob() : zone.primaryMob();
                int ox = rng.nextInt(15) - 7;
                int oz = rng.nextInt(15) - 7;
                BlockPos p = zone.center().offset(ox, 0, oz);
                spawnDistrictMob(level, type, p, mobRank, mobLv, rng);
            }
            // Scattered ambient life (tropical fish / glow squid) in lagoon districts
            if (zone.district() == DrownedColonnadePlan.DistrictId.LAGOON_GATE
                    || zone.district() == DrownedColonnadePlan.DistrictId.COLONNADE_WARD
                    || zone.district() == DrownedColonnadePlan.DistrictId.AQUEDUCT_TERRACES) {
                spawnAmbientLagoonLife(level, new BlockPos(zone.center().getX(), plan.origin.getY() - 1, zone.center().getZ()), rng);
            }
        }

        // 2. Three Sealed Vault mini-bosses (one per vault mini-boss type!)
        for (DrownedColonnadePlan.VaultSpot v : plan.vaults) {
            int bit = 1 << v.index();
            if ((rec.spawnedVaultsMask & bit) != 0) continue;
            if (!anyPlayerNear(players, v.pos(), wakeSq)) continue;
            if (!rec.builtChunks.contains(ChunkPos.asLong(v.pos().getX() >> 4, v.pos().getZ() >> 4))) continue;

            rec.spawnedVaultsMask |= bit;
            dirty = true;
            spawnVaultMiniBoss(level, v, mobRank, mobLv, rng);
        }

        // 3. The Last Magistrate when a player nears the High Court summit!
        if (!rec.magistrateSpawned && !rec.bossDefeated && anyPlayerNear(players, rec.bossHallPos, 118.0 * 118.0)) {
            if (rec.builtChunks.contains(ChunkPos.asLong(rec.bossHallPos.getX() >> 4, rec.bossHallPos.getZ() >> 4))) {
                spawnMagistrate(level, rec, rec.bossHallPos);
                rec.magistrateSpawned = true;
                dirty = true;
            }
        }

        if (dirty) data.setDirty();
    }

    private static boolean anyPlayerNear(List<ServerPlayer> players, BlockPos target, double distSq) {
        for (ServerPlayer sp : players) {
            double dx = sp.getX() - target.getX();
            double dz = sp.getZ() - target.getZ();
            if (dx * dx + dz * dz <= distSq) return true;
        }
        return false;
    }

    private static void spawnDistrictMob(ServerLevel level, String kind, BlockPos pos,
                                         GateRank rank, int mobLv, RandomSource rng) {
        Mob mob = switch (kind) {
            case "hollow_chorister" -> ModEntities.HOLLOW_CHORISTER.get().create(level);
            case "gull_wraith" -> ModEntities.GULL_WRAITH.get().create(level);
            default -> ModEntities.BRINE_LANCER.get().create(level);
        };
        if (mob == null) return;
        int y = "gull_wraith".equals(kind) ? pos.getY() + 10 : pos.getY();
        mob.moveTo(pos.getX() + 0.5, y, pos.getZ() + 0.5, rng.nextFloat() * 360F, 0F);
        mob.setPersistenceRequired();
        mob.finalizeSpawn(level, level.getCurrentDifficultyAt(pos), MobSpawnType.EVENT, null);
        MobScaling.apply(mob, rank, mobLv);
        level.addFreshEntity(mob);
    }

    private static void spawnVaultMiniBoss(ServerLevel level, DrownedColonnadePlan.VaultSpot v,
                                           GateRank mobRank, int mobLv, RandomSource rng) {
        Mob boss = switch (v.bossType()) {
            case CHORISTER_WARDEN -> ModEntities.HOLLOW_CHORISTER.get().create(level);
            case LANCER_TIDEBREAKER -> ModEntities.BRINE_LANCER.get().create(level);
            case GULL_WINDREAVER -> ModEntities.GULL_WRAITH.get().create(level);
        };
        BlockPos guardPos = v.pos().offset(0, 1, 5);
        if (boss != null) {
            int y = v.bossType() == DrownedColonnadePlan.VaultBossType.GULL_WINDREAVER ? guardPos.getY() + 5 : guardPos.getY();
            boss.moveTo(guardPos.getX() + 0.5, y, guardPos.getZ() + 0.5, 0F, 0F);
            boss.setPersistenceRequired();
            boss.finalizeSpawn(level, level.getCurrentDifficultyAt(guardPos), MobSpawnType.EVENT, null);
            MobScaling.apply(boss, RedGateRules.bossRankFor(mobRank), mobLv + 6);
            AttributeInstance hp = boss.getAttribute(Attributes.MAX_HEALTH);
            if (hp != null) {
                hp.setBaseValue(hp.getBaseValue() * 2.2);
                boss.setHealth(boss.getMaxHealth());
            }
            boss.setCustomName(Component.literal(v.title()).withStyle(ChatFormatting.GOLD));
            boss.setCustomNameVisible(true);
            level.addFreshEntity(boss);
        }
        // Two flanking guards
        for (int sx : new int[]{-3, 3}) {
            BrineLancerEntity guard = ModEntities.BRINE_LANCER.get().create(level);
            if (guard != null) {
                BlockPos gp = guardPos.offset(sx, 0, 1);
                guard.moveTo(gp.getX() + 0.5, gp.getY(), gp.getZ() + 0.5, rng.nextFloat() * 360F, 0F);
                guard.setPersistenceRequired();
                guard.finalizeSpawn(level, level.getCurrentDifficultyAt(gp), MobSpawnType.EVENT, null);
                MobScaling.apply(guard, mobRank, mobLv + 2);
                level.addFreshEntity(guard);
            }
        }
    }

    private static void spawnAmbientLagoonLife(ServerLevel level, BlockPos waterPos, RandomSource rng) {
        for (int i = 0; i < 2; i++) {
            var fish = EntityType.TROPICAL_FISH.create(level);
            if (fish != null) {
                fish.moveTo(waterPos.getX() + rng.nextInt(11) - 5.5, waterPos.getY(), waterPos.getZ() + rng.nextInt(11) - 5.5, 0F, 0F);
                level.addFreshEntity(fish);
            }
        }
        if (rng.nextBoolean()) {
            var squid = EntityType.GLOW_SQUID.create(level);
            if (squid != null) {
                squid.moveTo(waterPos.getX() + 0.5, waterPos.getY() - 1, waterPos.getZ() + 0.5, 0F, 0F);
                level.addFreshEntity(squid);
            }
        }
    }

    public static void spawnMagistrate(ServerLevel level, RedGateSavedData.RedGateRecord rec, BlockPos hallCenter) {
        LastMagistrateEntity boss = ModEntities.LAST_MAGISTRATE.get().create(level);
        if (boss == null) return;
        BlockPos thronePos = hallCenter.offset(0, 1, -8);
        boss.moveTo(thronePos.getX() + 0.5, thronePos.getY(), thronePos.getZ() + 0.5, 0F, 0F);
        boss.setPersistenceRequired();
        boss.finalizeSpawn(level, level.getCurrentDifficultyAt(thronePos), MobSpawnType.EVENT, null);
        boss.configureForRedGate(rec.slot, hallCenter, rec.rank);
        level.addFreshEntity(boss);
        rec.bossUuid = boss.getUUID();
    }
}
