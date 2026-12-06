package com.projectzero.gates;

import com.projectzero.ProjectZero;
import com.projectzero.equipment.EquipmentRules;
import com.projectzero.network.ModNetwork;
import com.projectzero.network.SealedZoneSyncPacket;
import com.projectzero.registry.ModItems;
import com.projectzero.skills.Skill;
import com.projectzero.skills.SkillRegistry;
import com.projectzero.skills.SkillbookItem;
import com.projectzero.titles.MilestoneTracker;
import com.projectzero.ui.NoticeType;
import com.projectzero.ui.SystemNotices;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Container;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Server-authoritative manager for Sealed Zones (open-world domes, DESIGN-DOCUMENT.md §9).
 * Handles limits, warning shimmer, dome sealing, pushback/teleport containment, and client sync.
 */
public final class SealedZoneService {
    private SealedZoneService() {}

    public static final String SEALED_ZONE_ID_KEY = ProjectZero.MOD_ID + ":sealed_zone_id";
    public static final TagKey<EntityType<?>> SEALED_ZONE_IMMUNE =
            TagKey.create(Registries.ENTITY_TYPE, ProjectZero.id("sealed_zone_immune"));

    private static final int BOSS_CHECK_INTERVAL_TICKS = 100;
    private static final int BOSS_UNLOADED_TIMEOUT_TICKS = 1200;

    private static final Map<UUID, Long> PUSH_NOTICE_COOLDOWN = new ConcurrentHashMap<>();
    private static final Map<UUID, Long> DIM_NOTICE_COOLDOWN = new ConcurrentHashMap<>();
    private static final Map<UUID, BlockPos> BOSS_LAST_POS = new ConcurrentHashMap<>();
    private static final Map<UUID, Integer> BOSS_MISSING_TICKS = new ConcurrentHashMap<>();

    public static void notifyDimensionBlocked(ServerPlayer player) {
        long now = player.serverLevel().getGameTime();
        Long last = DIM_NOTICE_COOLDOWN.get(player.getUUID());
        if (last != null && now - last < 40L) return;
        DIM_NOTICE_COOLDOWN.put(player.getUUID(), now);
        SystemNotices.system(player, NoticeType.WARNING, Component.literal("SEALED ZONE"),
                Component.literal("You cannot leave this dimension while trapped inside a Sealed Zone.")
                        .withStyle(ChatFormatting.WHITE), null);
    }

    /**
     * Future hook for civilization centers (§16a) and player claimed land plots (§16e).
     * Returns false until those systems exist.
     */
    public static boolean isProtected(ServerLevel level, BlockPos center, int radius) {
        return false;
    }

    /** Full spawn safety check: protected areas, world spawn buffer, player respawn buffer, and overlap. */
    public static @Nullable String checkPlacementBlocked(ServerLevel level, BlockPos center, int radius, boolean skipRespawns) {
        if (isProtected(level, center, radius)) {
            return "Protected area (civilization center or claimed land plot).";
        }
        BlockPos worldSpawn = level.getSharedSpawnPos();
        if (SealedZoneRules.horizontalDistance(center, worldSpawn.getX() + 0.5, worldSpawn.getZ() + 0.5)
                < radius + SealedZoneRules.PROTECTED_SPAWN_MARGIN) {
            return "Too close to world spawn (needs " + (radius + SealedZoneRules.PROTECTED_SPAWN_MARGIN) + " blocks clearance).";
        }
        if (!skipRespawns) {
            for (ServerPlayer p : level.players()) {
                BlockPos respawn = p.getRespawnPosition();
                if (respawn != null && level.dimension().equals(p.getRespawnDimension())) {
                    if (SealedZoneRules.horizontalDistance(center, respawn.getX() + 0.5, respawn.getZ() + 0.5)
                            < radius + SealedZoneRules.PROTECTED_SPAWN_MARGIN) {
                        return "Too close to a player's respawn point.";
                    }
                }
            }
        }
        for (SealedZoneSavedData.SealedZone existing : SealedZoneSavedData.get(level).zones()) {
            double dist = SealedZoneRules.horizontalDistance(center, existing.center.getX() + 0.5, existing.center.getZ() + 0.5);
            if (dist < radius + existing.radius + 16) {
                return "Overlaps an existing Sealed Zone.";
            }
        }
        return null;
    }

    /** Starts a Sealed Zone in WARNING state at {@code center}. Returns null if blocked. */
    public static @Nullable SealedZoneSavedData.SealedZone startZone(
            ServerLevel level, BlockPos center, GateRank rank, boolean fromCommand) {
        if (!fromCommand && !SealedZoneRules.isEnabled(level)) return null;
        int radius = SealedZoneRules.radiusFor(rank);
        String blocked = checkPlacementBlocked(level, center, radius, fromCommand);
        if (blocked != null) return null;

        SealedZoneSavedData data = SealedZoneSavedData.get(level);
        int themeSeed = level.getRandom().nextInt(100_000);
        SealedZoneSavedData.SealedZone zone = new SealedZoneSavedData.SealedZone(
                UUID.randomUUID(), center, radius, rank, themeSeed,
                SealedZoneSavedData.State.WARNING, level.getGameTime());
        data.put(zone);

        Component body = Component.literal("A ")
                .withStyle(ChatFormatting.WHITE)
                .append(Component.literal(rank.name() + "-Rank Sealed Zone").withStyle(rank.chatColor(), ChatFormatting.BOLD))
                .append(Component.literal(" is closing in " + (SealedZoneRules.WARNING_TICKS / 20) + "s! Leave the dome now or be trapped inside.")
                        .withStyle(ChatFormatting.WHITE));
        for (ServerPlayer p : level.players()) {
            if (SealedZoneRules.horizontalDistance(center, p.getX(), p.getZ()) <= radius + SealedZoneRules.WARNING_NOTIFY_MARGIN) {
                SystemNotices.system(p, NoticeType.WARNING, Component.literal("SEALED ZONE WARNING"), body, body);
                p.level().playSound(null, p.blockPosition(), SoundEvents.BEACON_DEACTIVATE, SoundSource.AMBIENT, 0.8F, 0.65F);
            }
        }
        syncDimension(level);
        return zone;
    }

    /** True if {@code player} is currently trapped inside any SEALED zone in their current dimension. */
    public static boolean isTrappedInSealedZone(ServerPlayer player) {
        return trappedZoneOf(player) != null;
    }

    public static @Nullable SealedZoneSavedData.SealedZone trappedZoneOf(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        for (SealedZoneSavedData.SealedZone z : SealedZoneSavedData.get(level).zones()) {
            if (z.state == SealedZoneSavedData.State.SEALED && z.playersInside.contains(player.getUUID())) {
                return z;
            }
        }
        return null;
    }

    public static @Nullable SealedZoneSavedData.SealedZone nearestZone(ServerLevel level, BlockPos pos) {
        SealedZoneSavedData.SealedZone best = null;
        double bestDist = Double.MAX_VALUE;
        for (SealedZoneSavedData.SealedZone z : SealedZoneSavedData.get(level).zones()) {
            double d = SealedZoneRules.horizontalDistance(z.center, pos.getX() + 0.5, pos.getZ() + 0.5);
            if (d < bestDist) {
                bestDist = d;
                best = z;
            }
        }
        return best;
    }

    /** Aborts a zone immediately, lifts the dome, clears zone mobs, and restores any corrupted land. */
    public static boolean abortZone(ServerLevel level, SealedZoneSavedData.SealedZone zone) {
        discardZoneMobs(level, zone);
        BOSS_LAST_POS.remove(zone.id);
        BOSS_MISSING_TICKS.remove(zone.id);
        CorruptionService.clearImmediate(level, zone.center);
        SealedZoneSavedData.get(level).remove(zone.id);
        syncDimension(level);
        return true;
    }

    /** Handles death of a Sealed Zone boss: drops rewards, places bonus chest, lifts dome, and starts ~45s heal. */
    public static void onZoneBossDeath(ServerLevel level, String zoneIdStr, Mob boss, @Nullable ServerPlayer killer) {
        UUID zoneId;
        try {
            zoneId = UUID.fromString(zoneIdStr);
        } catch (IllegalArgumentException ignored) {
            return;
        }
        SealedZoneSavedData.SealedZone zone = SealedZoneSavedData.get(level).get(zoneId);
        if (zone == null || zone.state == SealedZoneSavedData.State.CLEARED) return;
        clearZone(level, zone, killer, boss.blockPosition());
    }

    /** Clears a zone (from boss death or {@code /pz zone clear}). */
    public static boolean clearZone(ServerLevel level, SealedZoneSavedData.SealedZone zone, @Nullable ServerPlayer killer) {
        BlockPos rewardPos = killer != null ? killer.blockPosition() : zone.center;
        return clearZone(level, zone, killer, rewardPos);
    }

    public static boolean clearZone(ServerLevel level, SealedZoneSavedData.SealedZone zone,
                                    @Nullable ServerPlayer killer, BlockPos rewardPos) {
        zone.state = SealedZoneSavedData.State.CLEARED;

        // Collect participants before clearing playersInside.
        java.util.Set<UUID> credited = new java.util.HashSet<>(zone.playersInside);
        if (killer != null) credited.add(killer.getUUID());
        zone.playersInside.clear();

        // Guaranteed Awakening Shard drop (matches normal gate boss clear).
        ItemEntity shardDrop = new ItemEntity(level, rewardPos.getX() + 0.5, rewardPos.getY() + 0.5, rewardPos.getZ() + 0.5,
                new ItemStack(ModItems.AWAKENING_SHARD.get()));
        shardDrop.setDefaultPickUpDelay();
        level.addFreshEntity(shardDrop);

        // Place Sealed Zone bonus chest at the boss's spot (protected from receding land heal).
        BlockPos chestPos = placeBonusChest(level, rewardPos, zone.rank);
        if (chestPos != null) {
            CorruptionService.dropPositions(level, List.of(chestPos));
        }

        // Lift dome and begin outer-ring-first ~45s terrain restoration.
        BOSS_LAST_POS.remove(zone.id);
        BOSS_MISSING_TICKS.remove(zone.id);
        CorruptionService.startRecede(level, zone.center, SealedZoneRules.HEAL_TICKS);
        SealedZoneSavedData.get(level).remove(zone.id);
        syncDimension(level);

        Component title = Component.literal("SEALED ZONE CLEARED").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD);
        Component body = Component.literal("The " + zone.rank.name() + "-Rank dome has lifted. The land is healing.")
                .withStyle(ChatFormatting.WHITE);
        for (ServerPlayer p : level.players()) {
            boolean near = SealedZoneRules.horizontalDistance(zone.center, p.getX(), p.getZ()) <= zone.radius + 64;
            if (credited.contains(p.getUUID()) || near) {
                MilestoneTracker.recordGateCleared(p);
                p.connection.send(new ClientboundSetTitleTextPacket(title));
                p.connection.send(new ClientboundSetSubtitleTextPacket(body));
                SystemNotices.system(p, NoticeType.GATE, Component.literal("ZONE CLEARED"), body, body);
                p.level().playSound(null, p.blockPosition(), SoundEvents.UI_TOAST_CHALLENGE_COMPLETE,
                        SoundSource.PLAYERS, 1.0F, 1.0F);
            }
        }
        return true;
    }

    private static @Nullable BlockPos placeBonusChest(ServerLevel level, BlockPos origin, GateRank rank) {
        if (!level.isLoaded(origin)) return null;
        BlockPos target = origin;
        for (int dy = 0; dy <= 3; dy++) {
            BlockPos candidate = origin.above(dy);
            BlockState st = level.getBlockState(candidate);
            if (!st.hasBlockEntity() && (st.isAir() || st.canBeReplaced())) {
                target = candidate;
                break;
            }
        }
        if (level.getBlockState(target).hasBlockEntity()) return null;

        RandomSource random = level.getRandom();
        level.setBlock(target, Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, Direction.NORTH), Block.UPDATE_ALL);
        if (level.getBlockEntity(target) instanceof ChestBlockEntity chest) {
            ResourceKey<LootTable> table = ResourceKey.create(Registries.LOOT_TABLE,
                    ResourceLocation.withDefaultNamespace(rank == GateRank.S
                            ? "chests/end_city_treasure" : "chests/stronghold_corridor"));
            chest.setLootTable(table, random.nextLong());
            Container box = chest;

            // Guaranteed rank-rolled boss accessory.
            box.setItem(4, EquipmentRules.rollItem(random, EquipmentRules.randomDroppableSlot(random),
                    EquipmentRules.rollStandardRarity(random, true), rank));
            // Mana Crystal Shards scaled by rank.
            box.setItem(12, new ItemStack(ModItems.MANA_CRYSTAL_SHARD.get(), 3 + rank.ordinal() * 2));

            // Bonus Awakening Shard chance by rank.
            float extraShardChance = switch (rank) {
                case S -> 0.60F;
                case A -> 0.40F;
                default -> 0.25F;
            };
            if (random.nextFloat() < extraShardChance) {
                box.setItem(14, new ItemStack(ModItems.AWAKENING_SHARD.get()));
            }

            // Rank-weighted Skillbook roll (B 50%, A 75%, S 100%).
            float bookChance = switch (rank) {
                case S -> 1.0F;
                case A -> 0.75F;
                default -> 0.50F;
            };
            // Ultimates and weather rituals never drop; spells stay within the rank's tier band (§10a0).
            int maxTier = com.projectzero.magic.MagicLessons.maxTierFor(rank);
            List<Skill> allSkills = new ArrayList<>(SkillRegistry.all().stream()
                    .filter(s -> com.projectzero.magic.MagicLessons.droppable(s, maxTier)).toList());
            if (!allSkills.isEmpty() && random.nextFloat() < bookChance) {
                Skill pick = allSkills.get(random.nextInt(allSkills.size()));
                box.setItem(22, SkillbookItem.createFor(pick.id()));
            }
        }
        return target;
    }

    public static void onPlayerDeath(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        SealedZoneSavedData data = SealedZoneSavedData.get(level);
        boolean changed = false;
        for (SealedZoneSavedData.SealedZone z : data.zones()) {
            if (z.playersInside.remove(player.getUUID())) changed = true;
        }
        if (changed) data.setDirty();
    }

    public static void tickServerLevel(ServerLevel level) {
        SealedZoneSavedData data = SealedZoneSavedData.get(level);
        if (data.zones().isEmpty()) return;

        long now = level.getGameTime();
        boolean dirty = false;
        boolean needSync = false;

        for (SealedZoneSavedData.SealedZone z : new ArrayList<>(data.zones())) {
            if (z.state == SealedZoneSavedData.State.WARNING) {
                if (now % 5L == 0L) {
                    emitWarningShimmer(level, z);
                }
                if (now >= z.stateStartTick + SealedZoneRules.WARNING_TICKS) {
                    z.state = SealedZoneSavedData.State.SEALED;
                    z.stateStartTick = now;
                    z.nextWaveTick = now + 40L;
                    for (ServerPlayer p : level.players()) {
                        if (!p.isSpectator() && SealedZoneRules.isInsideDome(z.center, z.radius, p.getX(), p.getY(), p.getZ())) {
                            z.playersInside.add(p.getUUID());
                        }
                        if (SealedZoneRules.horizontalDistance(z.center, p.getX(), p.getZ()) <= z.radius + SealedZoneRules.WARNING_NOTIFY_MARGIN) {
                            p.connection.send(new ClientboundSetTitleTextPacket(
                                    Component.literal("SEALED ZONE").withStyle(z.rank.chatColor(), ChatFormatting.BOLD)));
                            p.connection.send(new ClientboundSetSubtitleTextPacket(
                                    Component.literal("The dome has closed — slay the boss to escape").withStyle(ChatFormatting.GRAY)));
                            p.level().playSound(null, p.blockPosition(), SoundEvents.END_PORTAL_SPAWN, SoundSource.AMBIENT, 0.9F, 0.7F);
                        }
                    }
                    dirty = true;
                    needSync = true;
                }
            } else if (z.state == SealedZoneSavedData.State.SEALED) {
                for (ServerPlayer p : level.players()) {
                    if (!p.isAlive() || p.isSpectator()) continue;
                    boolean inside = SealedZoneRules.isInsideDome(z.center, z.radius, p.getX(), p.getY(), p.getZ());
                    if (inside) {
                        if (z.playersInside.add(p.getUUID())) {
                            dirty = true;
                            SystemNotices.system(p, NoticeType.WARNING, Component.literal("SEALED ZONE"),
                                    Component.literal("You crossed into a Sealed Zone. The dome will not let you leave.").withStyle(ChatFormatting.WHITE), null);
                        }
                    } else if (z.playersInside.contains(p.getUUID())) {
                        pushPlayerInside(level, z, p, now);
                    }
                }

                // Wave progression & boss spawn only while a player is inside or within 64 blocks of the dome edge.
                if (now % 10L == 0L && hasActivePlayer(level, z)) {
                    if (tickSealedWaves(level, z, now)) {
                        dirty = true;
                    }
                }

                // Every 100 ticks while sealed and a player is inside, verify the boss hasn't vanished without dying.
                if (now % BOSS_CHECK_INTERVAL_TICKS == 0L && z.bossId != null && !z.playersInside.isEmpty()) {
                    if (checkLostBoss(level, z, now)) {
                        dirty = true;
                    }
                }
            }
        }

        if (dirty) data.setDirty();
        if (needSync) syncDimension(level);
    }

    private static void emitWarningShimmer(ServerLevel level, SealedZoneSavedData.SealedZone z) {
        // Only emit along the edge near loaded chunks where a player is nearby.
        for (ServerPlayer p : level.players()) {
            double dist = SealedZoneRules.horizontalDistance(z.center, p.getX(), p.getZ());
            if (Math.abs(dist - z.radius) > 48.0) continue;
            double baseAngle = Math.atan2(p.getZ() - (z.center.getZ() + 0.5), p.getX() - (z.center.getX() + 0.5));
            for (int k = -4; k <= 4; k++) {
                double a = baseAngle + k * 0.08;
                double x = z.center.getX() + 0.5 + Math.cos(a) * z.radius;
                double zc = z.center.getZ() + 0.5 + Math.sin(a) * z.radius;
                BlockPos col = BlockPos.containing(x, p.getY(), zc);
                if (!level.isLoaded(col)) continue;
                level.sendParticles(ParticleTypes.REVERSE_PORTAL, x, p.getY() + 1.5, zc, 3, 0.15, 2.0, 0.15, 0.02);
            }
        }
    }

    private static void pushPlayerInside(ServerLevel level, SealedZoneSavedData.SealedZone z, ServerPlayer p, long now) {
        double cx = z.center.getX() + 0.5;
        double cz = z.center.getZ() + 0.5;
        double capY = z.center.getY() + SealedZoneRules.DOME_CYLINDER_HEIGHT;
        double dx = p.getX() - cx;
        double dz = p.getZ() - cz;
        double dy = Math.max(0.0, p.getY() - capY);
        double dist3d = Math.sqrt(dx * dx + dy * dy + dz * dz);
        double horizDist = Math.sqrt(dx * dx + dz * dz);

        double targetR = Math.max(2.0, z.radius - 1.75);
        Vec3 inward;
        double clampedX, clampedY, clampedZ;

        if (p.getY() <= capY) {
            double len = Math.max(1.0E-4, horizDist);
            inward = new Vec3(-dx / len, 0.15, -dz / len);
            clampedX = cx + (dx / len) * targetR;
            clampedY = p.getY();
            clampedZ = cz + (dz / len) * targetR;
        } else {
            double len = Math.max(1.0E-4, dist3d);
            inward = new Vec3(-dx / len, -dy / len, -dz / len);
            clampedX = cx + (dx / len) * targetR;
            clampedY = capY + (dy / len) * targetR;
            clampedZ = cz + (dz / len) * targetR;
        }

        // Apply inward pushback velocity + teleport fallback if more than 1 block past the wall.
        p.setDeltaMovement(inward.scale(0.65));
        p.hurtMarked = true;
        double overshoot = (p.getY() <= capY ? horizDist : dist3d) - z.radius;
        if (overshoot > 0.75) {
            p.teleportTo(level, clampedX, clampedY, clampedZ, p.getYRot(), p.getXRot());
        }

        Long lastNotice = PUSH_NOTICE_COOLDOWN.get(p.getUUID());
        if (lastNotice == null || now - lastNotice >= 40L) {
            PUSH_NOTICE_COOLDOWN.put(p.getUUID(), now);
            p.displayClientMessage(Component.literal("The Sealed Zone dome bars your exit.").withStyle(ChatFormatting.RED), true);
            level.playSound(null, p.blockPosition(), SoundEvents.GLASS_HIT, SoundSource.BLOCKS, 0.6F, 0.65F);
        }
    }

    private static boolean hasActivePlayer(ServerLevel level, SealedZoneSavedData.SealedZone z) {
        double activeRange = z.radius + SealedZoneRules.ACTIVE_PLAYER_MARGIN;
        for (ServerPlayer p : level.players()) {
            if (p.isSpectator()) continue;
            if (z.playersInside.contains(p.getUUID())) return true;
            if (SealedZoneRules.horizontalDistance(z.center, p.getX(), p.getZ()) <= activeRange) {
                return true;
            }
        }
        return false;
    }

    private static boolean tickSealedWaves(ServerLevel level, SealedZoneSavedData.SealedZone z, long now) {
        if (z.bossId != null) return false;

        int liveMobs = countLiveZoneMobs(level, z);
        if (z.wave < SealedZoneRules.WAVES) {
            boolean timerReady = now >= z.nextWaveTick;
            boolean clearedEarly = z.wave > 0 && liveMobs == 0 && now >= z.stateStartTick + 60L;
            if (!timerReady && !clearedEarly) return false;

            z.wave++;
            z.nextWaveTick = now + SealedZoneRules.WAVE_INTERVAL_TICKS;

            // Spread terrain corruption ring-by-ring across the dome.
            CorruptionService.onSealedZoneWave(
                    level, z.center, z.themeSeed, z.rank, false, z.radius, z.wave, SealedZoneRules.WAVES);

            int cap = SealedZoneRules.maxLiveMobs(z.rank);
            int toSpawn = Math.min(SealedZoneRules.waveSize(z.rank), Math.max(0, cap - liveMobs));
            spawnWaveMonsters(level, z, toSpawn);

            Component body = Component.literal("Wave " + z.wave + " / " + SealedZoneRules.WAVES + " has emerged inside the ")
                    .withStyle(ChatFormatting.WHITE)
                    .append(Component.literal(z.rank.name() + "-Rank Sealed Zone").withStyle(z.rank.chatColor(), ChatFormatting.BOLD))
                    .append(Component.literal(".").withStyle(ChatFormatting.WHITE));
            for (ServerPlayer p : level.players()) {
                if (SealedZoneRules.horizontalDistance(z.center, p.getX(), p.getZ()) <= z.radius + SealedZoneRules.ACTIVE_PLAYER_MARGIN) {
                    SystemNotices.system(p, NoticeType.WARNING,
                            Component.literal("WAVE " + z.wave + " / " + SealedZoneRules.WAVES), body, null);
                }
            }
            return true;
        }

        // All waves spawned: bring out the boss once the last wave is cleared or the wave timer expires.
        if (liveMobs == 0 || now >= z.nextWaveTick) {
            Mob boss = spawnZoneBoss(level, z);
            if (boss != null) {
                z.bossId = boss.getUUID();
                Component title = Component.literal("ZONE BOSS EMERGED").withStyle(ChatFormatting.RED, ChatFormatting.BOLD);
                Component sub = boss.getDisplayName().copy();
                for (ServerPlayer p : level.players()) {
                    if (SealedZoneRules.horizontalDistance(z.center, p.getX(), p.getZ()) <= z.radius + SealedZoneRules.ACTIVE_PLAYER_MARGIN) {
                        p.connection.send(new ClientboundSetTitleTextPacket(title));
                        p.connection.send(new ClientboundSetSubtitleTextPacket(sub));
                        SystemNotices.system(p, NoticeType.WARNING, title, sub, sub);
                        level.playSound(null, p.blockPosition(), SoundEvents.WITHER_SPAWN, SoundSource.HOSTILE, 0.9F, 0.85F);
                    }
                }
                return true;
            }
        }
        return false;
    }

    public static int countLiveZoneMobs(ServerLevel level, SealedZoneSavedData.SealedZone z) {
        String idStr = z.id.toString();
        AABB box = new AABB(z.center).inflate(z.radius + 32.0, 256.0, z.radius + 32.0);
        return level.getEntitiesOfClass(Mob.class, box,
                m -> m.isAlive()
                        && idStr.equals(m.getPersistentData().getString(SEALED_ZONE_ID_KEY))
                        && !m.getPersistentData().getBoolean(MobScaling.GATE_BOSS_KEY)).size();
    }

    private static int spawnWaveMonsters(ServerLevel level, SealedZoneSavedData.SealedZone z, int count) {
        if (count <= 0) return 0;
        RandomSource random = level.getRandom();
        String idStr = z.id.toString();
        int spawned = 0;
        for (int i = 0; i < count; i++) {
            BlockPos spot = findSafeGroundSpot(level, z, SealedZoneRules.MIN_SPAWN_PLAYER_DIST, random);
            if (spot == null) continue;
            Vec3 pos = new Vec3(spot.getX() + 0.5, spot.getY(), spot.getZ() + 0.5);
            Mob mob = GateDungeonArena.createGateMonster(level, z.themeSeed, z.rank, 0, false, pos, random);
            if (mob == null || mob.getType().is(SEALED_ZONE_IMMUNE)) continue;
            mob.getPersistentData().putString(SEALED_ZONE_ID_KEY, idStr);
            if (level.addFreshEntity(mob)) {
                spawned++;
            }
        }
        return spawned;
    }

    private static @Nullable Mob spawnZoneBoss(ServerLevel level, SealedZoneSavedData.SealedZone z) {
        RandomSource random = level.getRandom();
        BlockPos spot = findSafeGroundSpot(level, z, 24.0, random);
        if (spot == null) {
            spot = findSafeGroundSpot(level, z, SealedZoneRules.MIN_SPAWN_PLAYER_DIST, random);
        }
        if (spot == null) return null;
        Vec3 pos = new Vec3(spot.getX() + 0.5, spot.getY(), spot.getZ() + 0.5);
        Mob boss = GateDungeonArena.createGateBoss(level, z.themeSeed, z.rank, false, pos);
        if (boss == null || boss.getType().is(SEALED_ZONE_IMMUNE)) return null;
        boss.getPersistentData().remove(GateDungeonArena.DUNGEON_SLOT_KEY);
        boss.getPersistentData().putString(SEALED_ZONE_ID_KEY, z.id.toString());
        if (!level.addFreshEntity(boss)) return null;
        BOSS_LAST_POS.put(z.id, boss.blockPosition());
        BOSS_MISSING_TICKS.remove(z.id);
        return boss;
    }

    private static boolean checkLostBoss(ServerLevel level, SealedZoneSavedData.SealedZone z, long now) {
        if (z.bossId == null) return false;
        Entity boss = level.getEntity(z.bossId);
        if (boss != null && boss.isAlive()) {
            BOSS_LAST_POS.put(z.id, boss.blockPosition());
            BOSS_MISSING_TICKS.remove(z.id);
            return false;
        }
        BlockPos checkPos = BOSS_LAST_POS.getOrDefault(z.id, z.center);
        if (level.isLoaded(checkPos)) {
            ProjectZero.LOGGER.info("Sealed Zone {} boss {} vanished in loaded chunk at {}; clearing bossId to respawn.",
                    z.id, z.bossId, checkPos);
            z.bossId = null;
            z.nextWaveTick = now;
            BOSS_LAST_POS.remove(z.id);
            BOSS_MISSING_TICKS.remove(z.id);
            return true;
        }
        int missing = BOSS_MISSING_TICKS.merge(z.id, BOSS_CHECK_INTERVAL_TICKS, Integer::sum);
        if (missing >= BOSS_UNLOADED_TIMEOUT_TICKS) {
            ProjectZero.LOGGER.info("Sealed Zone {} boss {} missing in unloaded chunk for {}t; clearing bossId to respawn.",
                    z.id, z.bossId, missing);
            z.bossId = null;
            z.nextWaveTick = now;
            BOSS_LAST_POS.remove(z.id);
            BOSS_MISSING_TICKS.remove(z.id);
            return true;
        }
        return false;
    }

    /** Finds a valid ground spot inside {@code z.radius} in a loaded chunk at least {@code minPlayerDist} from all players. */
    private static @Nullable BlockPos findSafeGroundSpot(ServerLevel level, SealedZoneSavedData.SealedZone z,
                                                         double minPlayerDist, RandomSource random) {
        double minDistSq = minPlayerDist * minPlayerDist;
        double maxR = Math.max(8.0, z.radius - 6.0);
        BlockPos.MutableBlockPos mpos = new BlockPos.MutableBlockPos();

        for (int attempt = 0; attempt < 40; attempt++) {
            double angle = random.nextDouble() * Math.PI * 2.0;
            double frac = 0.12 + 0.88 * Math.sqrt(random.nextDouble());
            int x = z.center.getX() + (int) Math.round(Math.cos(angle) * maxR * frac);
            int zc = z.center.getZ() + (int) Math.round(Math.sin(angle) * maxR * frac);
            mpos.set(x, z.center.getY(), zc);
            if (!level.isLoaded(mpos)) continue;

            int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, zc);
            if (y <= level.getMinBuildHeight() + 2 || y >= level.getMaxBuildHeight() - 3) continue;
            if (SealedZoneRules.horizontalDistance(z.center, x + 0.5, zc + 0.5) > z.radius - 3.0) continue;

            BlockPos floorPos = new BlockPos(x, y - 1, zc);
            BlockState floor = level.getBlockState(floorPos);
            if (!floor.blocksMotion() || !floor.getFluidState().isEmpty() || floor.is(Blocks.MAGMA_BLOCK)) continue;

            BlockPos feet = new BlockPos(x, y, zc);
            BlockState s1 = level.getBlockState(feet);
            BlockState s2 = level.getBlockState(feet.above());
            if (s1.blocksMotion() || !s1.getFluidState().isEmpty() || s2.blocksMotion()) continue;

            boolean tooClose = false;
            for (ServerPlayer p : level.players()) {
                if (p.isSpectator()) continue;
                double dx = (x + 0.5) - p.getX();
                double dz = (zc + 0.5) - p.getZ();
                if (dx * dx + dz * dz < minDistSq) {
                    tooClose = true;
                    break;
                }
            }
            if (tooClose) continue;

            return feet;
        }
        return null;
    }

    private static void discardZoneMobs(ServerLevel level, SealedZoneSavedData.SealedZone z) {
        String idStr = z.id.toString();
        AABB box = new AABB(z.center).inflate(z.radius + 48.0, 256.0, z.radius + 48.0);
        for (Mob m : level.getEntitiesOfClass(Mob.class, box,
                mob -> idStr.equals(mob.getPersistentData().getString(SEALED_ZONE_ID_KEY)))) {
            m.discard();
        }
    }

    public static void syncPlayer(ServerPlayer player) {
        ModNetwork.sendToPlayer(player, buildSyncPacket(player.serverLevel()));
    }

    public static void syncDimension(ServerLevel level) {
        SealedZoneSyncPacket packet = buildSyncPacket(level);
        for (ServerPlayer p : level.players()) {
            ModNetwork.sendToPlayer(p, packet);
        }
    }

    private static SealedZoneSyncPacket buildSyncPacket(ServerLevel level) {
        List<SealedZoneSyncPacket.ZoneView> list = new ArrayList<>();
        for (SealedZoneSavedData.SealedZone z : SealedZoneSavedData.get(level).zones()) {
            list.add(new SealedZoneSyncPacket.ZoneView(z.id, z.center, z.radius, z.rank, z.state.ordinal()));
        }
        return new SealedZoneSyncPacket(list);
    }

    public static void clearServerCaches() {
        PUSH_NOTICE_COOLDOWN.clear();
        DIM_NOTICE_COOLDOWN.clear();
        BOSS_LAST_POS.clear();
        BOSS_MISSING_TICKS.clear();
    }
}
